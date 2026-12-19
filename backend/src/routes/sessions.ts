import { authenticate, type Env } from '../auth';

const unauthorized = () => Response.json({ error: 'unauthorized' }, { status: 401 });
const iso = (ms: number) => new Date(ms).toISOString();

async function jsonBody(request: Request): Promise<any> {
  try {
    return await request.json();
  } catch {
    return {};
  }
}

type SessionMeta = { eos_session_id: string | null; minecraft_version: string | null; loader: string | null };

function parseMeta(world: unknown): SessionMeta {
  try {
    const meta = JSON.parse(String(world ?? '{}'));
    return {
      eos_session_id: meta.eos_session_id ?? null,
      minecraft_version: meta.minecraft_version ?? null,
      loader: meta.loader ?? null,
    };
  } catch {
    return { eos_session_id: null, minecraft_version: null, loader: null };
  }
}

function sessionResponse(row: any) {
  return { id: row.id, eos_session_id: parseMeta(row.world).eos_session_id, expires_at: iso(row.expires_at) };
}

async function inviteResponse(env: Env, row: any) {
  const meta = await env.KV.get<any>(`sessioninvite:${row.id}`, 'json');
  const sessionMeta = parseMeta(row.world);
  return {
    id: Number(row.id),
    session_id: row.session_id,
    sender: meta?.sender ?? row.host_uuid ?? '',
    eos_product_user_id: meta?.eos_product_user_id ?? null,
    eos_session_id: meta?.eos_session_id ?? sessionMeta.eos_session_id,
    created_at: meta?.created_at ?? iso(Date.now()),
    status: row.status ?? 'pending',
    minecraft_version: meta?.minecraft_version ?? sessionMeta.minecraft_version,
    loader: meta?.loader ?? sessionMeta.loader,
  };
}

export async function handle(request: Request, env: Env, ctx: ExecutionContext, path: string): Promise<Response | null> {
  const canonical = path.startsWith('/v1/sessions') ? `/sessions${path.slice('/v1/sessions'.length)}` : path;
  if (!canonical.startsWith('/sessions')) return null;
  const method = request.method;

  const user = await authenticate(request, env);
  if (!user) return unauthorized();

  if (canonical === '/sessions' && method === 'POST') {
    const body = await jsonBody(request);
    const now = Date.now();
    const id = crypto.randomUUID();
    const expiresAt = now + 2 * 60 * 60 * 1000;
    const meta: SessionMeta = {
      eos_session_id: typeof body.eos_session_id === 'string' ? body.eos_session_id : null,
      minecraft_version: typeof body.minecraft_version === 'string' ? body.minecraft_version : null,
      loader: typeof body.loader === 'string' ? body.loader : null,
    };
    await env.DB.prepare('INSERT INTO sessions (id, host_uuid, world, created_at, expires_at) VALUES (?, ?, ?, ?, ?)')
      .bind(id, user.uuid, JSON.stringify(meta), now, expiresAt).run();
    return Response.json(sessionResponse({ id, world: JSON.stringify(meta), expires_at: expiresAt }));
  }

  if (canonical === '/sessions/invites/incoming' && method === 'GET') {
    const rows = await env.DB.prepare(
      `SELECT i.id, i.session_id, i.status, s.host_uuid, s.world
         FROM session_invites i LEFT JOIN sessions s ON s.id = i.session_id
        WHERE i.recipient = ? AND i.status = 'pending' ORDER BY i.id DESC LIMIT 100`,
    ).bind(user.uuid).all<any>();
    const invites = [];
    for (const row of rows.results ?? []) invites.push(await inviteResponse(env, row));
    return Response.json(invites);
  }

  const inviteAction = canonical.match(/^\/sessions\/invites\/(\d+)\/(accept|decline)$/);
  if (inviteAction && method === 'POST') {
    const id = Number(inviteAction[1]);
    const invite = await env.DB.prepare('SELECT recipient FROM session_invites WHERE id = ?').bind(id).first<any>();
    if (!invite) return Response.json({ error: 'not found' }, { status: 404 });
    if (invite.recipient !== user.uuid) return Response.json({ error: 'forbidden' }, { status: 403 });
    await env.DB.prepare('UPDATE session_invites SET status = ? WHERE id = ?')
      .bind(inviteAction[2] === 'accept' ? 'accepted' : 'declined', id).run();
    return new Response(null, { status: 204 });
  }

  const inviteCreate = canonical.match(/^\/sessions\/([^/]+)\/invites\/([^/]+)$/);
  if (inviteCreate && method === 'POST') {
    const sessionId = decodeURIComponent(inviteCreate[1]);
    const recipient = decodeURIComponent(inviteCreate[2]);
    const session = await env.DB.prepare('SELECT id, host_uuid, world FROM sessions WHERE id = ?').bind(sessionId).first<any>();
    if (!session) return Response.json({ error: 'not found' }, { status: 404 });
    if (session.host_uuid !== user.uuid) return Response.json({ error: 'forbidden' }, { status: 403 });
    await env.DB.prepare("INSERT INTO session_invites (session_id, recipient, status) VALUES (?, ?, 'pending')")
      .bind(sessionId, recipient).run();
    const last = await env.DB.prepare('SELECT last_insert_rowid() AS id').first<{ id: number }>();
    const id = Number(last?.id ?? 0);
    await env.KV.put(`sessioninvite:${id}`, JSON.stringify({
      sender: user.uuid,
      created_at: iso(Date.now()),
      eos_product_user_id: await env.KV.get(`puid:${user.uuid}`) ?? null,
      ...parseMeta(session.world),
    }));
    return Response.json(await inviteResponse(env, {
      id,
      session_id: sessionId,
      recipient,
      status: 'pending',
      host_uuid: session.host_uuid,
      world: session.world,
    }));
  }

  const sessionIdMatch = canonical.match(/^\/sessions\/([^/]+)$/);
  if (sessionIdMatch && (method === 'PATCH' || method === 'DELETE')) {
    const sessionId = decodeURIComponent(sessionIdMatch[1]);
    const session = await env.DB.prepare('SELECT id, host_uuid, world, expires_at FROM sessions WHERE id = ?').bind(sessionId).first<any>();
    if (!session) return Response.json({ error: 'not found' }, { status: 404 });
    if (session.host_uuid !== user.uuid) return Response.json({ error: 'forbidden' }, { status: 403 });

    if (method === 'DELETE') {
      await env.DB.prepare('DELETE FROM session_invites WHERE session_id = ?').bind(sessionId).run();
      await env.DB.prepare('DELETE FROM sessions WHERE id = ?').bind(sessionId).run();
      return new Response(null, { status: 204 });
    }

    const body = await jsonBody(request);
    const meta = parseMeta(session.world);
    if (typeof body.eos_session_id === 'string') meta.eos_session_id = body.eos_session_id;
    await env.DB.prepare('UPDATE sessions SET world = ? WHERE id = ?').bind(JSON.stringify(meta), sessionId).run();
    return Response.json(sessionResponse({ id: sessionId, world: JSON.stringify(meta), expires_at: session.expires_at }));
  }

  return null;
}
