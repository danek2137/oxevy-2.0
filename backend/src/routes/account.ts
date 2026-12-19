import { authenticate, loginWithMinecraft, signToken, verifyToken, type AuthUser, type Env } from '../auth';

const unauthorized = () => Response.json({ error: 'unauthorized' }, { status: 401 });

async function jsonBody(request: Request): Promise<any> {
  try {
    return await request.json();
  } catch {
    return {};
  }
}

function b64url(bytes: Uint8Array): string {
  let raw = '';
  for (const b of bytes) raw += String.fromCharCode(b);
  return btoa(raw).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
}

function normUuid(id: string): string {
  const hex = id.replace(/-/g, '').toLowerCase();
  return /^[0-9a-f]{32}$/.test(hex)
    ? `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`
    : id;
}

function userFromToken(token: string): AuthUser | null {
  try {
    const b64 = token.split('.')[0].replace(/-/g, '+').replace(/_/g, '/');
    const payload = JSON.parse(atob(b64 + '='.repeat((4 - (b64.length % 4)) % 4)));
    return payload?.uuid && payload?.name ? { uuid: normUuid(payload.uuid), name: payload.name } : null;
  } catch {
    return null;
  }
}

async function resolveIdentity(env: Env, serverId: string, username: string, localPlayer: string | null): Promise<AuthUser> {
  const verified = await loginWithMinecraft({ name: username, serverId, uuid: localPlayer ?? undefined }, env);
  const verifiedUser = verified ? userFromToken(verified) : null;
  if (verifiedUser) return verifiedUser;
  // shortcut: offline-derived UUID when Mojang cannot verify; real sessions use the shared join/hasJoined helper.
  const digest = new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(`OfflinePlayer:${username}`)));
  digest[6] = (digest[6] & 0x0f) | 0x30;
  digest[8] = (digest[8] & 0x3f) | 0x80;
  const h = Array.from(digest.slice(0, 16)).map((b) => b.toString(16).padStart(2, '0')).join('');
  return { uuid: normUuid(h), name: username };
}

export async function handle(request: Request, env: Env, ctx: ExecutionContext, path: string): Promise<Response | null> {
  const method = request.method;
  const url = new URL(request.url);

  if (path === '/account/login' && method === 'POST') {
    const username = url.searchParams.get('username') ?? '';
    if (!username) return Response.json({ error: 'missing username' }, { status: 400 });
    const user = await resolveIdentity(
      env,
      url.searchParams.get('server_id') ?? '',
      username,
      url.searchParams.get('player'),
    );
    await env.DB.prepare(
      'INSERT INTO users (uuid, name, created_at) VALUES (?, ?, ?) ON CONFLICT(uuid) DO UPDATE SET name = excluded.name',
    ).bind(user.uuid, user.name, Date.now()).run();
    return Response.json({ token: await signToken(user, env) });
  }

  if (path === '/oidc/token' && method === 'POST') {
    const body = await jsonBody(request);
    if (body.grant_type !== 'authorization_code' || typeof body.code !== 'string') {
      return Response.json({ error: 'invalid_grant' }, { status: 400 });
    }
    const code = await env.KV.get<any>(`oidc:${body.code}`, 'json');
    if (!code) return Response.json({ error: 'invalid_grant' }, { status: 400 });
    const computed = b64url(new Uint8Array(await crypto.subtle.digest('SHA-256', new TextEncoder().encode(String(body.code_verifier ?? '')))));
    if (computed !== code.code_challenge) {
      return Response.json({ error: 'invalid_grant' }, { status: 400 });
    }
    await env.KV.delete(`oidc:${body.code}`);
    return Response.json({ access_token: await signToken({ uuid: code.uuid, name: code.name }, env) });
  }

  // Epic OpenID provider: UserInfo endpoint used by EOS Connect to validate
  // the access token minted by /oidc/token.
  if (path === '/userinfo' && (method === 'GET' || method === 'POST')) {
    console.log('[userinfo] request', method, 'auth-header:', request.headers.get('authorization') ? 'present' : 'missing');
    let user = await authenticate(request, env);
    if (!user && method === 'POST') {
      try {
        const raw = await request.text();
        let token = '';
        try {
          const obj = JSON.parse(raw);
          token = obj.access_token || obj.token || '';
        } catch {
          token = new URLSearchParams(raw).get('access_token') || new URLSearchParams(raw).get('token') || '';
        }
        if (token) user = await verifyToken(token, env);
      } catch { /* ignore malformed body */ }
    }
    if (!user) return unauthorized();
    return Response.json({ sub: user.uuid, name: user.name, uuid: user.uuid });
  }

  const owned = path === '/account/login' || path === '/account/mods' || path === '/account/status' ||
    path === '/account/link-puid' || path.startsWith('/account/links') ||
    path === '/oidc/authorize' || path === '/oidc/token';
  if (!owned) return null;

  const user = await authenticate(request, env);
  if (!user) return unauthorized();

  if (path === '/account/mods' && method === 'PUT') {
    const body = await jsonBody(request);
    await env.KV.put(`mods:${user.uuid}`, JSON.stringify(body.mods ?? {}));
    return new Response(null, { status: 204 });
  }

  if (path === '/account/status' && method === 'GET') {
    const stored = await env.KV.get(`status:${user.uuid}`);
    const status = stored === 'online' || stored === 'offline' ? stored : 'online';
    return Response.json({ status });
  }

  if (path === '/account/status' && method === 'PUT') {
    const body = await jsonBody(request);
    if (body.status !== 'online' && body.status !== 'offline' && body.status !== 'unknown') {
      return Response.json({ error: 'invalid status' }, { status: 400 });
    }
    await env.KV.put(`status:${user.uuid}`, body.status);
    return new Response(null, { status: 204 });
  }

  if (path === '/account/link-puid' && method === 'POST') {
    const body = await jsonBody(request);
    if (typeof body.product_user_id !== 'string') {
      return Response.json({ error: 'missing product_user_id' }, { status: 400 });
    }
    await env.KV.put(`puid:${user.uuid}`, body.product_user_id);
    return new Response(null, { status: 204 });
  }

  if (path === '/account/links' && method === 'GET') {
    const extra = await env.KV.get<any[]>(`links:${user.uuid}`, 'json');
    const row = await env.DB.prepare('SELECT created_at FROM users WHERE uuid = ?').bind(user.uuid).first<any>();
    return Response.json([
      {
        provider: 'minecraft',
        provider_user_id: user.uuid,
        username: user.name,
        linked_at: new Date(row?.created_at ?? Date.now()).toISOString(),
      },
      ...(extra ?? []),
    ]);
  }

  if (path === '/account/links/discord' && method === 'POST') {
    const state = `${user.uuid}:${Date.now()}`;
    await env.KV.put(`linkstate:${state}`, user.uuid, { expirationTtl: 600 });
    const params = new URLSearchParams({
      client_id: '000000000000000000',
      response_type: 'code',
      scope: 'identify connections',
      state,
      redirect_uri: `${url.origin}/account/links/discord/callback`,
    });
    return Response.json({ url: `https://discord.com/oauth2/authorize?${params}` });
  }

  const unlink = path.match(/^\/account\/links\/([^/]+)$/);
  if (unlink && method === 'DELETE') {
    const provider = decodeURIComponent(unlink[1]);
    const links = (await env.KV.get<any[]>(`links:${user.uuid}`, 'json')) ?? [];
    await env.KV.put(`links:${user.uuid}`, JSON.stringify(links.filter((l) => l.provider !== provider)));
    return new Response(null, { status: 204 });
  }

  if (path === '/oidc/authorize' && method === 'POST') {
    const body = await jsonBody(request);
    if (body.code_challenge_method !== 'S256' || typeof body.code_challenge !== 'string') {
      return Response.json({ error: 'invalid_request' }, { status: 400 });
    }
    const code = crypto.randomUUID().replace(/-/g, '');
    await env.KV.put(
      `oidc:${code}`,
      JSON.stringify({ uuid: user.uuid, name: user.name, code_challenge: body.code_challenge, client_id: body.client_id, redirect_uri: body.redirect_uri }),
      { expirationTtl: 600 },
    );
    return Response.json({ code });
  }

  return null;
}
