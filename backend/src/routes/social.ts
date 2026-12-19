import { authenticate, type AuthUser, type Env } from '../auth';

/*
 * Social routes: friends/blocks, groups & DMs, group/global chat, special chat.
 *
 * Event delivery: live packets go to the global HUB DO via its internal
 * `POST /broadcast {type, targets, payload}` (src/ws.ts), so connected clients get
 * real-time updates. The same event is also stored in KV under
 * `hub:event:<scope>:<ts>-<uuid>` (24h TTL) as a durable, inspectable fallback.
 */

type Row = Record<string, any>;

const json = (body: unknown, status = 200): Response => Response.json(body as any, { status });
const noContent = (): Response => new Response(null, { status: 204 });
const unauthorized = (): Response => json({ error: 'unauthorized' }, 401);
const iso = (ms: number): string => new Date(ms).toISOString();
const decode = (s: string): string => {
  try { return decodeURIComponent(s); } catch { return s; }
};

interface HubEvent { type: string; [key: string]: unknown }

function emit(env: Env, ctx: ExecutionContext, event: HubEvent, targets: string[]): void {
  try {
    // '*' means every connected socket (HUB treats an empty targets list as broadcast-all)
    const all = targets.includes('*');
    const scopes = all || !targets.length ? ['global'] : Array.from(new Set(targets));
    const body = JSON.stringify(event);
    const writes: Promise<unknown>[] = scopes.map((s) =>
      env.KV.put(`hub:event:${s}:${Date.now()}-${crypto.randomUUID()}`, body, { expirationTtl: 86400 }));
    writes.push((async () => {
      const { type, ...payload } = event;
      const stub = env.HUB.get(env.HUB.idFromName('global'));
      await stub.fetch('https://hub/broadcast', {
        method: 'POST',
        headers: { 'content-type': 'application/json' },
        body: JSON.stringify({ type, targets: all ? [] : scopes, payload }),
      });
    })());
    ctx.waitUntil(Promise.allSettled(writes).then(() => undefined));
  } catch {
    // event delivery must never break the REST response
  }
}

/* ------------------------------- pagination ------------------------------ */

interface Pos { t: number; id: number }

function decodeCursor(cursor: string | null): Pos | null {
  if (!cursor) return null;
  try {
    const [t, id] = atob(cursor).split(':').map(Number);
    return Number.isFinite(t) && Number.isFinite(id) ? { t, id } : null;
  } catch { return null; }
}
const encodeCursor = (t: number, id: number): string => btoa(`${t}:${id}`);

function paging(url: URL, defaultLimit = 50): { limit: number; pos: Pos | null } {
  const raw = Number(url.searchParams.get('limit'));
  const limit = Number.isFinite(raw) && raw > 0 ? Math.min(Math.floor(raw), 200) : defaultLimit;
  return { limit, pos: decodeCursor(url.searchParams.get('cursor')) };
}

function page<T extends Row>(rows: T[], limit: number, key: (r: T) => Pos) {
  const more = rows.length > limit;
  const items = more ? rows.slice(0, limit) : rows;
  const last = items.length ? key(items[items.length - 1]) : null;
  return { items, cursor: more && last ? encodeCursor(last.t, last.id) : null };
}

function olderClause(pos: Pos | null, idColumn: string, createdColumn = 'created_at'): { sql: string; binds: number[] } {
  return pos
    ? {
        sql: ` AND (${createdColumn} < ? OR (${createdColumn} = ? AND ${idColumn} < ?))`,
        binds: [pos.t, pos.t, pos.id],
      }
    : { sql: '', binds: [] };
}

/* ------------------------------- identity -------------------------------- */

async function actingAs(env: Env, user: AuthUser, request: Request): Promise<AuthUser> {
  const actAs = request.headers.get('x-polyplus-act-as');
  if (!actAs || actAs === user.uuid) return user;
  let owners: string[] = [];
  try {
    const raw = await env.KV.get(`delegations:${user.uuid}`);
    owners = raw ? JSON.parse(raw) as string[] : [];
  } catch { /* ignore malformed delegation data */ }
  if (!owners.includes(actAs)) return user;
  const owner = await env.DB.prepare('SELECT name FROM users WHERE uuid=?').bind(actAs).first<Row>();
  return { uuid: actAs, name: owner?.name ?? actAs };
}

/* --------------------------------- friends ------------------------------- */

async function friendsPage(env: Env, user: AuthUser, url: URL): Promise<Response> {
  const { limit, pos } = paging(url);
  const older = olderClause(pos, 'rowid');
  const res = await env.DB.prepare(
    `SELECT rowid AS rid, a_uuid, b_uuid, created_at FROM friends
     WHERE (a_uuid=? OR b_uuid=?) AND status='accepted'${older.sql}
     ORDER BY created_at DESC, rowid DESC LIMIT ?`,
  ).bind(user.uuid, user.uuid, ...older.binds, limit + 1).all();

  const rows = res.results as Row[];
  const paged = page(rows, limit, (r) => ({ t: r.created_at, id: r.rid }));
  const items = await Promise.all(paged.items.map(async (r) => {
    const player = r.a_uuid === user.uuid ? r.b_uuid : r.a_uuid;
    let online = false;
    let status = 'unknown';
    try {
      const presenceRaw = await env.KV.get(`presence:${player}`);
      if (presenceRaw) {
        const presence = JSON.parse(presenceRaw) as Row;
        online = !!presence.online;
        status = presence.status ?? status;
      }
    } catch { /* presence is optional */ }
    return { player, kind: 'friend', since: iso(r.created_at), online, status };
  }));
  return json({ items, cursor: paged.cursor });
}

async function requestPage(env: Env, user: AuthUser, url: URL, incoming: boolean): Promise<Response> {
  const { limit, pos } = paging(url);
  const older = olderClause(pos, 'rowid');
  const col = incoming ? 'b_uuid' : 'a_uuid';
  const res = await env.DB.prepare(
    `SELECT rowid AS rid, a_uuid, b_uuid, created_at FROM friends
     WHERE ${col}=? AND status='pending'${older.sql}
     ORDER BY created_at DESC, rowid DESC LIMIT ?`,
  ).bind(user.uuid, ...older.binds, limit + 1).all();

  const paged = page(res.results as Row[], limit, (r) => ({ t: r.created_at, id: r.rid }));
  return json({
    items: paged.items.map((r) => ({
      id: Number(r.rid),
      player: incoming ? r.a_uuid : r.b_uuid,
      created_at: iso(r.created_at),
    })),
    cursor: paged.cursor,
  });
}

async function blockedPage(env: Env, user: AuthUser, url: URL): Promise<Response> {
  const { limit, pos } = paging(url);
  const older = olderClause(pos, 'rowid');
  const res = await env.DB.prepare(
    `SELECT rowid AS rid, b_uuid, created_at FROM friends
     WHERE a_uuid=? AND status='blocked'${older.sql}
     ORDER BY created_at DESC, rowid DESC LIMIT ?`,
  ).bind(user.uuid, ...older.binds, limit + 1).all();

  const paged = page(res.results as Row[], limit, (r) => ({ t: r.created_at, id: r.rid }));
  return json({
    items: paged.items.map((r) => ({ player: r.b_uuid, since: iso(r.created_at) })),
    cursor: paged.cursor,
  });
}

async function sendRequest(env: Env, ctx: ExecutionContext, user: AuthUser, rawPlayer: string): Promise<Response> {
  const player = decode(rawPlayer);
  if (!player || player === user.uuid) return json({ error: 'invalid_player' }, 400);
  const blocked = await env.DB.prepare(
    `SELECT 1 FROM friends WHERE status='blocked'
     AND ((a_uuid=? AND b_uuid=?) OR (a_uuid=? AND b_uuid=?))`,
  ).bind(user.uuid, player, player, user.uuid).first();
  if (blocked) return json({ error: 'blocked' }, 403);

  const existing = await env.DB.prepare(
    `SELECT rowid AS rid, status, created_at FROM friends
     WHERE ((a_uuid=? AND b_uuid=?) OR (a_uuid=? AND b_uuid=?))`,
  ).bind(user.uuid, player, player, user.uuid).first<Row>();
  if (existing?.status === 'accepted') return json({ error: 'already_friends' }, 409);
  if (existing?.status === 'pending') {
    return json({ id: Number(existing.rid), player, created_at: iso(existing.created_at) });
  }

  const createdAt = Date.now();
  let id = 0;
  try {
    const result = await env.DB.prepare(
      'INSERT INTO friends (a_uuid,b_uuid,status,created_at) VALUES (?,?,?,?)',
    ).bind(user.uuid, player, 'pending', createdAt).run();
    id = Number(result.meta?.last_row_id ?? 0);
  } catch {
    // concurrent request won the unique-key race; reuse its row
    const row = await env.DB.prepare(
      'SELECT rowid AS rid, created_at FROM friends WHERE a_uuid=? AND b_uuid=? AND status=?',
    ).bind(user.uuid, player, 'pending').first<Row>();
    if (!row) return json(null);
    return json({ id: Number(row.rid), player, created_at: iso(row.created_at) });
  }

  emit(env, ctx, { type: 'FriendRequestReceived', request_id: id, sender: user.uuid }, [player]);
  emit(env, ctx, { type: 'PlayerPresence', player: user.uuid, online: true, status: 'online' }, [player]);
  return json({ id, player, created_at: iso(createdAt) });
}

async function resolveRequest(env: Env, ctx: ExecutionContext, user: AuthUser, rawId: string, action: 'accept' | 'decline' | 'cancel'): Promise<Response> {
  const id = Number(rawId);
  if (!Number.isInteger(id)) return json({ error: 'invalid_id' }, 400);
  const row = await env.DB.prepare('SELECT rowid AS rid, a_uuid, b_uuid, status FROM friends WHERE rowid=?').bind(id).first<Row>();
  if (!row || row.status !== 'pending') return json({ error: 'not_found' }, 404);

  const sender = row.a_uuid;
  const recipient = row.b_uuid;
  if (action === 'cancel' ? sender !== user.uuid : recipient !== user.uuid) {
    return json({ error: 'forbidden' }, 403);
  }

  const status = action === 'accept' ? 'accepted' : action === 'decline' ? 'declined' : 'cancelled';
  if (action === 'accept') {
    await env.DB.prepare('UPDATE friends SET status=? WHERE rowid=?').bind(status, id).run();
  } else {
    await env.DB.prepare('DELETE FROM friends WHERE rowid=?').bind(id).run();
  }
  emit(env, ctx, { type: 'FriendRequestUpdated', request_id: id, status }, [sender, recipient]);
  return noContent();
}

async function removeFriend(env: Env, ctx: ExecutionContext, user: AuthUser, rawPlayer: string): Promise<Response> {
  const player = decode(rawPlayer);
  const result = await env.DB.prepare(
    `DELETE FROM friends WHERE status='accepted'
     AND ((a_uuid=? AND b_uuid=?) OR (a_uuid=? AND b_uuid=?))`,
  ).bind(user.uuid, player, player, user.uuid).run();
  if (result.meta?.changes) {
    emit(env, ctx, { type: 'FriendRemoved', player: user.uuid }, [player]);
    emit(env, ctx, { type: 'FriendRemoved', player }, [user.uuid]);
  }
  return noContent();
}

async function setBlock(env: Env, ctx: ExecutionContext, user: AuthUser, rawPlayer: string, block: boolean): Promise<Response> {
  const player = decode(rawPlayer);
  if (!player || player === user.uuid) return json({ error: 'invalid_player' }, 400);
  await env.DB.prepare(
    `DELETE FROM friends WHERE ((a_uuid=? AND b_uuid=?) OR (a_uuid=? AND b_uuid=?))`,
  ).bind(user.uuid, player, player, user.uuid).run();
  if (block) {
    await env.DB.prepare('INSERT INTO friends (a_uuid,b_uuid,status,created_at) VALUES (?,?,?,?)')
      .bind(user.uuid, player, 'blocked', Date.now()).run();
  }
  emit(env, ctx, { type: 'FriendRemoved', player: user.uuid }, [player]);
  emit(env, ctx, { type: 'FriendRemoved', player }, [user.uuid]);
  return noContent();
}

/* --------------------------------- groups -------------------------------- */

async function groupRow(env: Env, id: number): Promise<Row | null> {
  return env.DB.prepare('SELECT id,name,owner_uuid,created_at FROM groups WHERE id=?').bind(id).first<Row>();
}
async function groupMembers(env: Env, id: number): Promise<string[]> {
  const res = await env.DB.prepare('SELECT uuid FROM group_members WHERE group_id=?').bind(id).all();
  return (res.results as Row[]).map((m) => m.uuid);
}
async function isMember(env: Env, id: number, uuid: string): Promise<boolean> {
  return !!(await env.DB.prepare('SELECT 1 FROM group_members WHERE group_id=? AND uuid=?').bind(id, uuid).first());
}

async function summary(env: Env, group: Row, viewer: string): Promise<Row> {
  const [members, last, readRaw, special] = await Promise.all([
    groupMembers(env, group.id),
    env.DB.prepare('SELECT id,content,sender_uuid,created_at FROM messages WHERE group_id=? ORDER BY id DESC LIMIT 1')
      .bind(group.id).first<Row>(),
    env.KV.get(`read:${group.id}:${viewer}`),
    env.KV.get(`special:group:${group.id}`),
  ]);
  const readThrough = Number(readRaw ?? 0) || 0;
  return {
    id: group.id,
    kind: group.name === null || group.name === undefined ? 'dm' : 'group',
    name: group.name ?? null,
    members,
    last_message: last
      ? { content: last.content, sender: last.sender_uuid, sent_at: iso(last.created_at) }
      : null,
    unread: !!last && last.sender_uuid !== viewer && last.id > readThrough,
    special: special === '1',
  };
}

async function groupsPage(env: Env, user: AuthUser, request: Request, url: URL): Promise<Response> {
  const identity = await actingAs(env, user, request);
  const { limit, pos } = paging(url);
  const older = olderClause(pos, 'g.id', 'g.created_at').sql;
  const binds = pos
    ? [identity.uuid, pos.t, pos.t, pos.id, limit + 1]
    : [identity.uuid, limit + 1];
  const res = await env.DB.prepare(
    `SELECT g.id,g.name,g.owner_uuid,g.created_at FROM groups g
     JOIN group_members m ON m.group_id=g.id
     WHERE m.uuid=?${older}
     ORDER BY g.created_at DESC, g.id DESC LIMIT ?`,
  ).bind(...binds).all();
  const paged = page(res.results as Row[], limit, (r) => ({ t: r.created_at, id: r.id }));
  const items = await Promise.all(paged.items.map((g) => summary(env, g, identity.uuid)));
  return json({ items, cursor: paged.cursor });
}

async function delegations(env: Env, user: AuthUser): Promise<Response> {
  try {
    const raw = await env.KV.get(`delegations:${user.uuid}`);
    const owners = raw ? JSON.parse(raw) as string[] : [];
    return json(Array.isArray(owners) ? owners : []);
  } catch { return json([]); }
}

async function openDm(env: Env, user: AuthUser, rawPlayer: string): Promise<Response> {
  const player = decode(rawPlayer);
  if (!player || player === user.uuid) return json({ error: 'invalid_player' }, 400);
  const existing = await env.DB.prepare(
    `SELECT g.id FROM groups g
     JOIN group_members a ON a.group_id=g.id AND a.uuid=?
     JOIN group_members b ON b.group_id=g.id AND b.uuid=?
     WHERE g.name IS NULL LIMIT 1`,
  ).bind(user.uuid, player).first<Row>();
  if (existing) return json(await summary(env, (await groupRow(env, existing.id))!, user.uuid));

  const result = await env.DB.prepare('INSERT INTO groups (name,owner_uuid,created_at) VALUES (?,?,?)')
    .bind(null, user.uuid, Date.now()).run();
  const id = Number(result.meta?.last_row_id ?? 0);
  await env.DB.prepare('INSERT OR IGNORE INTO group_members (group_id,uuid) VALUES (?,?)').bind(id, user.uuid).run();
  await env.DB.prepare('INSERT OR IGNORE INTO group_members (group_id,uuid) VALUES (?,?)').bind(id, player).run();
  return json(await summary(env, (await groupRow(env, id))!, user.uuid));
}

async function createGroup(env: Env, user: AuthUser, request: Request): Promise<Response> {
  let body: Row = {};
  try { body = await request.json() as Row; } catch { /* empty body */ }
  const name = typeof body.name === 'string' ? body.name : '';
  const requested = Array.isArray(body.members) ? body.members.filter((m): m is string => typeof m === 'string') : [];
  const result = await env.DB.prepare('INSERT INTO groups (name,owner_uuid,created_at) VALUES (?,?,?)')
    .bind(name, user.uuid, Date.now()).run();
  const id = Number(result.meta?.last_row_id ?? 0);
  for (const uuid of Array.from(new Set([user.uuid, ...requested]))) {
    await env.DB.prepare('INSERT OR IGNORE INTO group_members (group_id,uuid) VALUES (?,?)').bind(id, uuid).run();
  }
  return json(await summary(env, (await groupRow(env, id))!, user.uuid));
}

async function changeMember(env: Env, user: AuthUser, id: number, rawPlayer: string, add: boolean): Promise<Response> {
  const group = await groupRow(env, id);
  if (!group) return json({ error: 'not_found' }, 404);
  if (!(await isMember(env, id, user.uuid))) return json({ error: 'forbidden' }, 403);
  if (!add && group.owner_uuid !== user.uuid && decode(rawPlayer) !== user.uuid) {
    return json({ error: 'forbidden' }, 403);
  }
  const player = decode(rawPlayer);
  if (add) {
    await env.DB.prepare('INSERT OR IGNORE INTO group_members (group_id,uuid) VALUES (?,?)').bind(id, player).run();
  } else {
    await env.DB.prepare('DELETE FROM group_members WHERE group_id=? AND uuid=?').bind(id, player).run();
  }
  return noContent();
}

function messageRow(env: Env, m: Row): Promise<Row> {
  return (async () => {
    let invite: Row | null = null;
    if (m.session_invite_id) {
      invite = await env.DB.prepare('SELECT session_id,status FROM session_invites WHERE id=?')
        .bind(m.session_invite_id).first<Row>();
    }
    const editedRaw = await env.KV.get(`message:edited:${m.id}`);
    return {
      id: Number(m.id),
      sender: m.sender_uuid,
      content: m.content,
      sent_at: iso(m.created_at),
      edited_at: editedRaw ?? null,
      session_invite: m.session_invite_id
        ? { id: Number(m.session_invite_id), session_id: invite?.session_id ?? '', status: m.session_invite_status ?? invite?.status ?? 'pending' }
        : null,
    };
  })();
}

async function getMessages(env: Env, user: AuthUser, request: Request, url: URL, id: number): Promise<Response> {
  const identity = await actingAs(env, user, request);
  if (!(await isMember(env, id, identity.uuid))) return json({ error: 'forbidden' }, 403);
  const before = Number(url.searchParams.get('before'));
  const rawLimit = Number(url.searchParams.get('limit'));
  const limit = Number.isFinite(rawLimit) && rawLimit > 0 ? Math.min(Math.floor(rawLimit), 200) : 50;
  const hasBefore = Number.isFinite(before) && before > 0;
  const res = await env.DB.prepare(
    `SELECT * FROM messages WHERE group_id=?${hasBefore ? ' AND id < ?' : ''}
     ORDER BY id DESC LIMIT ?`,
  ).bind(...(hasBefore ? [id, before, limit] : [id, limit])).all();
  const messages = await Promise.all((res.results as Row[]).map((m) => messageRow(env, m)));
  return json(messages.reverse());
}

async function postMessage(env: Env, ctx: ExecutionContext, user: AuthUser, request: Request, id: number): Promise<Response> {
  const identity = await actingAs(env, user, request);
  if (!(await isMember(env, id, identity.uuid))) return json({ error: 'forbidden' }, 403);
  let body: Row = {};
  try { body = await request.json() as Row; } catch { /* empty body */ }
  const content = typeof body.content === 'string' ? body.content : '';
  const idem = typeof body.idempotency_key === 'string' ? body.idempotency_key : null;
  if (idem) {
    const cached = await env.KV.get(`message:idem:${id}:${identity.uuid}:${idem}`);
    if (cached) {
      const existing = await env.DB.prepare('SELECT * FROM messages WHERE id=?').bind(Number(cached)).first<Row>();
      if (existing) return json(await messageRow(env, existing));
    }
  }
  const createdAt = Date.now();
  const result = await env.DB.prepare('INSERT INTO messages (group_id,sender_uuid,content,created_at) VALUES (?,?,?,?)')
    .bind(id, identity.uuid, content, createdAt).run();
  const messageId = Number(result.meta?.last_row_id ?? 0);
  if (idem) {
    await env.KV.put(`message:idem:${id}:${identity.uuid}:${idem}`, String(messageId), { expirationTtl: 86400 });
  }
  const message = await messageRow(env, {
    id: messageId, sender_uuid: identity.uuid, content, created_at: createdAt,
  });
  emit(env, ctx, {
    type: 'GroupMessageReceived', group_id: id, message_id: messageId,
    sender: identity.uuid, content,
  }, await groupMembers(env, id));
  return json(message);
}

async function editMessage(env: Env, ctx: ExecutionContext, user: AuthUser, request: Request, groupId: number, rawMessageId: string): Promise<Response> {
  const identity = await actingAs(env, user, request);
  const messageId = Number(rawMessageId);
  if (!(await isMember(env, groupId, identity.uuid))) return json({ error: 'forbidden' }, 403);
  const existing = await env.DB.prepare('SELECT * FROM messages WHERE id=? AND group_id=?').bind(messageId, groupId).first<Row>();
  if (!existing) return json({ error: 'not_found' }, 404);
  if (existing.sender_uuid !== identity.uuid) return json({ error: 'forbidden' }, 403);
  let body: Row = {};
  try { body = await request.json() as Row; } catch { /* empty body */ }
  const content = typeof body.content === 'string' ? body.content : existing.content;
  const editedAt = iso(Date.now());
  await env.DB.prepare('UPDATE messages SET content=? WHERE id=?').bind(content, messageId).run();
  await env.KV.put(`message:edited:${messageId}`, editedAt);
  emit(env, ctx, { type: 'GroupMessageEdited', group_id: groupId, message_id: messageId, content }, await groupMembers(env, groupId));
  return json(await messageRow(env, { ...existing, content, edited_at: editedAt }));
}

async function deleteMessage(env: Env, ctx: ExecutionContext, user: AuthUser, request: Request, groupId: number, rawMessageId: string): Promise<Response> {
  const identity = await actingAs(env, user, request);
  const messageId = Number(rawMessageId);
  if (!(await isMember(env, groupId, identity.uuid))) return json({ error: 'forbidden' }, 403);
  const existing = await env.DB.prepare('SELECT sender_uuid FROM messages WHERE id=? AND group_id=?').bind(messageId, groupId).first<Row>();
  if (!existing) return json({ error: 'not_found' }, 404);
  if (existing.sender_uuid !== identity.uuid) return json({ error: 'forbidden' }, 403);
  await env.DB.prepare('DELETE FROM messages WHERE id=?').bind(messageId).run();
  emit(env, ctx, { type: 'GroupMessageDeleted', group_id: groupId, message_id: messageId }, await groupMembers(env, groupId));
  return noContent();
}

async function markRead(env: Env, user: AuthUser, request: Request, groupId: number, rawMessageId: string): Promise<Response> {
  const identity = await actingAs(env, user, request);
  if (!(await isMember(env, groupId, identity.uuid))) return json({ error: 'forbidden' }, 403);
  const id = Number(rawMessageId);
  const key = `read:${groupId}:${identity.uuid}`;
  const current = Number(await env.KV.get(key) ?? 0) || 0;
  if (id > current) await env.KV.put(key, String(id));
  return noContent();
}

async function claimGroup(env: Env, user: AuthUser, request: Request, id: number): Promise<Response> {
  const identity = await actingAs(env, user, request);
  const group = await groupRow(env, id);
  if (!group) return json({ error: 'not_found' }, 404);
  if (!(await isMember(env, id, identity.uuid))) return json({ error: 'forbidden' }, 403);
  if (!group.owner_uuid) await env.DB.prepare('UPDATE groups SET owner_uuid=? WHERE id=?').bind(identity.uuid, id).run();
  return json(await summary(env, group, identity.uuid));
}

/* ------------------------------- global chat ----------------------------- */

const GLOBAL_GROUP_ID = 0; // reserved group_id for global chat rows in `messages`

async function globalHistory(env: Env, url: URL): Promise<Response> {
  const before = Number(url.searchParams.get('before'));
  const rawLimit = Number(url.searchParams.get('limit'));
  const limit = Number.isFinite(rawLimit) && rawLimit > 0 ? Math.min(Math.floor(rawLimit), 200) : 50;
  const hasBefore = Number.isFinite(before) && before > 0;
  const res = await env.DB.prepare(
    `SELECT id,sender_uuid,content,created_at FROM messages WHERE group_id=?${hasBefore ? ' AND id < ?' : ''}
     ORDER BY id DESC LIMIT ?`,
  ).bind(...(hasBefore ? [GLOBAL_GROUP_ID, before, limit] : [GLOBAL_GROUP_ID, limit])).all();
  const items = (res.results as Row[]).map((m) => ({
    id: Number(m.id), sender: m.sender_uuid, content: m.content, sent_at: iso(m.created_at),
  }));
  return json(items.reverse());
}

async function globalSend(env: Env, ctx: ExecutionContext, user: AuthUser, request: Request): Promise<Response> {
  let body: Row = {};
  try { body = await request.json() as Row; } catch { /* empty body */ }
  const content = typeof body.content === 'string' ? body.content : '';
  const createdAt = Date.now();
  const result = await env.DB.prepare('INSERT INTO messages (group_id,sender_uuid,content,created_at) VALUES (?,?,?,?)')
    .bind(GLOBAL_GROUP_ID, user.uuid, content, createdAt).run();
  const id = Number(result.meta?.last_row_id ?? 0);
  emit(env, ctx, { type: 'GlobalChatMessageReceived', message_id: id, sender: user.uuid, content }, ['*']);
  return json({ id, sender: user.uuid, content, sent_at: iso(createdAt) });
}

async function specialStatus(env: Env, user: AuthUser, request: Request): Promise<Response> {
  const identity = await actingAs(env, user, request);
  let cfg: Row = {};
  try {
    const raw = await env.KV.get('special:config');
    cfg = raw ? JSON.parse(raw) as Row : {};
  } catch { /* no special-chat config */ }
  const targets: string[] = Array.isArray(cfg.targets) ? cfg.targets : [];
  return json({
    group_id: cfg.group_id ?? null,
    cooldown_until: cfg.cooldown_until ?? null,
    is_special_chat_target: targets.includes(identity.uuid),
  });
}

/* -------------------------------- dispatcher ------------------------------ */

export async function handle(
  request: Request,
  env: Env,
  ctx: ExecutionContext,
  path: string,
): Promise<Response | null> {
  const pathname = (path.startsWith('http') ? new URL(path).pathname : path.split('?')[0]).replace(/\/+$/, '');
  const p = pathname.replace(/^\/v1(?=\/|$)/, '') || '/';
  if (!/^\/(social|groups|chat\/global|special-chat)(\/|$)/.test(p)) return null;

  const user = await authenticate(request, env);
  if (!user) return unauthorized();

  const parts = p.split('/').filter(Boolean);
  const url = new URL(request.url);
  const method = request.method.toUpperCase();

  if (parts[0] === 'social') {
    if (parts[1] === 'friends') {
      if (method === 'GET' && parts.length === 2) return friendsPage(env, user, url);
      if (method === 'DELETE' && parts.length === 3) return removeFriend(env, ctx, user, parts[2]);
    }
    if (parts[1] === 'requests') {
      if (method === 'GET' && parts.length === 3 && parts[2] === 'incoming') return requestPage(env, user, url, true);
      if (method === 'GET' && parts.length === 3 && parts[2] === 'outgoing') return requestPage(env, user, url, false);
      if (method === 'POST' && parts.length === 3) return sendRequest(env, ctx, user, parts[2]);
      if (method === 'POST' && parts.length === 4 && (parts[3] === 'accept' || parts[3] === 'decline')) {
        return resolveRequest(env, ctx, user, parts[2], parts[3]);
      }
      if (method === 'DELETE' && parts.length === 3 && /^\d+$/.test(parts[2])) {
        return resolveRequest(env, ctx, user, parts[2], 'cancel');
      }
    }
    if (parts[1] === 'blocked') {
      if (method === 'GET' && parts.length === 2) return blockedPage(env, user, url);
      if (method === 'POST' && parts.length === 3) return setBlock(env, ctx, user, parts[2], true);
      if (method === 'DELETE' && parts.length === 3) return setBlock(env, ctx, user, parts[2], false);
    }
  }

  if (parts[0] === 'groups') {
    if (method === 'GET' && parts.length === 1) return groupsPage(env, user, request, url);
    if (method === 'GET' && parts.length === 2 && parts[1] === 'delegations') return delegations(env, user);
    if (method === 'POST' && parts.length === 3 && parts[1] === 'dm') return openDm(env, user, parts[2]);
    if (method === 'POST' && parts.length === 1) return createGroup(env, user, request);

    if (/^\d+$/.test(parts[1] ?? '')) {
      const id = Number(parts[1]);
      if (parts[2] === 'members' && parts.length === 4) {
        if (method === 'POST') return changeMember(env, user, id, parts[3], true);
        if (method === 'DELETE') return changeMember(env, user, id, parts[3], false);
      }
      if (parts[2] === 'messages') {
        if (method === 'GET' && parts.length === 3) return getMessages(env, user, request, url, id);
        if (method === 'POST' && parts.length === 3) return postMessage(env, ctx, user, request, id);
        if (method === 'PATCH' && parts.length === 4) return editMessage(env, ctx, user, request, id, parts[3]);
        if (method === 'DELETE' && parts.length === 4) return deleteMessage(env, ctx, user, request, id, parts[3]);
      }
      if (method === 'POST' && parts[2] === 'read' && parts.length === 4) return markRead(env, user, request, id, parts[3]);
      if (method === 'POST' && parts[2] === 'claim' && parts.length === 3) return claimGroup(env, user, request, id);
    }
  }

  if (parts[0] === 'chat' && parts[1] === 'global' && parts.length === 2) {
    if (method === 'GET') return globalHistory(env, url);
    if (method === 'POST') return globalSend(env, ctx, user, request);
  }

  if (parts[0] === 'special-chat' && parts.length === 1 && method === 'GET') {
    return specialStatus(env, user, request);
  }

  return json({ error: 'not_found' }, 404);
}
