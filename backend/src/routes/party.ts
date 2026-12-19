import { authenticate, type AuthUser, type Env } from "../auth";
import { hubBroadcast, signPartyToken, type SerializedParty } from "../party";

const USER_PREFIX = "party:user:";
const JOIN_PREFIX = "party:joinreq:";
const MAX_MEMBERS = 8;
const INVITE_TTL_SECONDS = 24 * 60 * 60;
const JOIN_TTL_SECONDS = 10 * 60;

interface PartyInviteRow {
  id: string;
  party_id: string;
  sender: string;
  recipient: string;
  status: string;
  created_at: number;
  expires_at: number;
}

interface ActionData {
  party?: SerializedParty | null;
  error?: { code: string; message?: string };
  removed?: string[];
  remaining?: string[];
  token?: Record<string, unknown>;
}

/** Return the party path relative to /v1/party (also accepting legacy /party). */
function partyPath(path: string): string | null {
  for (const base of ["/v1/party", "/party"]) {
    if (path === base) return "/";
    if (path.startsWith(`${base}/`)) return path.slice(base.length);
  }
  return null;
}

function normId(value: string): string {
  const hex = String(value ?? "").replace(/-/g, "").toLowerCase();
  if (hex.length !== 32) return String(value ?? "");
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function userKey(uuid: string): string {
  return USER_PREFIX + normId(uuid);
}

function json(body: unknown, status = 200): Response {
  return Response.json(body, { status });
}

function fail(status: number, code: string, message?: string): Response {
  return json({ error: code, message: message ?? code }, status);
}

const noContent = (): Response => new Response(null, { status: 204 });
const iso = (ms: number | null | undefined): string | null => (ms ? new Date(ms).toISOString() : null);

async function bodyOf(request: Request): Promise<Record<string, any>> {
  try {
    const body = await request.json();
    return body && typeof body === "object" ? (body as Record<string, any>) : {};
  } catch {
    return {};
  }
}

async function room(env: Env, id: string, subpath: string, method: string, body?: unknown): Promise<{ status: number; data: ActionData }> {
  const stub = env.PARTY.get(env.PARTY.idFromName(id));
  const response = await stub.fetch(new Request(`https://party${subpath}`, {
    method,
    headers: body === undefined ? {} : { "content-type": "application/json" },
    body: body === undefined ? undefined : JSON.stringify(body),
  }));
  let data: ActionData = {};
  try {
    data = (await response.json()) as ActionData;
  } catch {
    // empty response
  }
  return { status: response.status, data };
}

async function action(env: Env, id: string, name: string, user: AuthUser, extra: Record<string, unknown> = {}): Promise<ActionData | Response> {
  const { data } = await room(env, id, "/action", "POST", { action: name, uuid: user.uuid, name: user.name, ...extra });
  if (data.error) return actionError(data);
  return data;
}

function actionError(data: ActionData): Response {
  const code = data.error?.code ?? "party_error";
  const status = code === "not_leader" ? 403
    : code === "not_in_party" || code === "party_not_found" || code === "member_not_found" || code === "invite_not_found" ? 404
    : code === "already_in_party" || code === "party_full" ? 409
    : code === "invite_expired" ? 410
    : 400;
  return fail(status, code, data.error?.message);
}

async function current(env: Env, uuid: string): Promise<{ id: string; party: SerializedParty } | null> {
  const id = await env.KV.get(userKey(uuid));
  if (!id) return null;
  const { status, data } = await room(env, id, "/state", "GET");
  if (status !== 200 || !data.party) {
    await env.KV.delete(userKey(uuid));
    return null;
  }
  return { id, party: data.party };
}

function members(party: SerializedParty): string[] {
  return party.members.map((m) => m.player);
}

async function notifyParty(env: Env, party: SerializedParty): Promise<void> {
  await hubBroadcast(env, "PartyUpdated", members(party), { party });
}

async function notifyLeft(env: Env, partyId: string, users: string[], reason: string): Promise<void> {
  await hubBroadcast(env, "PartyLeft", users, { party_id: partyId, reason });
}

async function serializeInvite(env: Env, row: PartyInviteRow): Promise<Record<string, unknown>> {
  let partySize = 1;
  if (row.party_id) {
    const { data } = await room(env, row.party_id, "/state", "GET");
    partySize = data.party?.members.length ?? 1;
  }
  return {
    id: row.id,
    party_id: row.party_id,
    sender: row.sender,
    recipient: row.recipient,
    status: row.status,
    created_at: iso(row.created_at),
    expires_at: iso(row.expires_at),
    party_size: partySize,
  };
}

interface SessionRow { id: string; host_uuid: string; world?: string }

function parseSessionMeta(world: unknown): Record<string, any> {
  try {
    const meta = JSON.parse(String(world ?? "{}"));
    return meta && typeof meta === "object" ? meta : {};
  } catch {
    return {};
  }
}

/** Mirrors the sessions module's invite record so /sessions/invites/incoming can
 * render the full SessionInvite (sender, eos ids, versions) later. */
async function insertSessionInvite(env: Env, session: SessionRow, recipient: string, sender: string): Promise<Record<string, unknown>> {
  const db = env.DB;
  await db.prepare("INSERT INTO session_invites (session_id, recipient, status) VALUES (?, ?, 'pending')")
    .bind(session.id, recipient).run();
  const last = await db.prepare("SELECT last_insert_rowid() AS id").first<{ id: number }>();
  const id = Number(last?.id ?? 0);
  const meta = parseSessionMeta(session.world);
  const createdAt = new Date().toISOString();
  const puid = await env.KV.get(`puid:${sender}`) ?? null;
  await env.KV.put(`sessioninvite:${id}`, JSON.stringify({
    sender,
    created_at: createdAt,
    eos_product_user_id: puid,
    eos_session_id: meta.eos_session_id ?? null,
    minecraft_version: meta.minecraft_version ?? null,
    loader: meta.loader ?? null,
  }));
  return {
    id,
    session_id: session.id,
    sender,
    eos_product_user_id: puid,
    eos_session_id: meta.eos_session_id ?? null,
    created_at: createdAt,
    status: "pending",
    minecraft_version: meta.minecraft_version ?? null,
    loader: meta.loader ?? null,
  };
}

export async function handle(request: Request, env: Env, _ctx: ExecutionContext, path: string): Promise<Response | null> {
  const sub = partyPath(path);
  if (sub === null) return null;
  const user = await authenticate(request, env);
  if (!user) return fail(401, "unauthorized");

  const method = request.method;
  const db = env.DB;

  // GET current party / POST create / DELETE disband
  if (sub === "/") {
    if (method === "GET") {
      const found = await current(env, user.uuid);
      return found ? json(found.party) : noContent();
    }
    if (method === "POST") {
      if (await current(env, user.uuid)) return fail(409, "already_in_party", "You're already in a party");
      const body = await bodyOf(request);
      const id = crypto.randomUUID();
      const { status, data } = await room(env, id, "/init", "POST", {
        id,
        leader: user.uuid,
        name: user.name,
        voice_mode: body.voice_mode,
        invite_policy: body.invite_policy,
      });
      if (status !== 200 || !data.party) return fail(500, "party_create_failed");
      await env.KV.put(userKey(user.uuid), id);
      return json(data.party);
    }
    if (method === "DELETE") {
      const found = await current(env, user.uuid);
      if (!found) return fail(404, "not_in_party", "You're not in a party");
      const result = await action(env, found.id, "disband", user);
      if (result instanceof Response) return result;
      for (const uuid of members(found.party)) await env.KV.delete(userKey(uuid));
      await notifyLeft(env, found.id, members(found.party), "disbanded");
      return noContent();
    }
    return fail(405, "method_not_allowed");
  }

  if (sub === "/settings" && method === "PUT") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const body = await bodyOf(request);
    const result = await action(env, found.id, "settings", user, { voice_mode: body.voice_mode, invite_policy: body.invite_policy });
    if (result instanceof Response) return result;
    const party = result.party ?? found.party;
    await notifyParty(env, party);
    return json(party);
  }

  if (sub === "/leave" && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const result = await action(env, found.id, "leave", user);
    if (result instanceof Response) return result;
    await env.KV.delete(userKey(user.uuid));
    await notifyLeft(env, found.id, [user.uuid], "left");
    if (result.party) await notifyParty(env, result.party);
    return noContent();
  }

  if (sub === "/leader" && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const body = await bodyOf(request);
    const result = await action(env, found.id, "promote", user, { player: body.player });
    if (result instanceof Response) return result;
    const party = result.party ?? found.party;
    await notifyParty(env, party);
    return json(party);
  }

  const voiceMember = /^\/members\/([^/]+)\/voice$/.exec(sub);
  if (voiceMember && method === "PUT") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const body = await bodyOf(request);
    const result = await action(env, found.id, "mute", user, { player: normId(decodeURIComponent(voiceMember[1])), hard_muted: !!body.hard_muted });
    if (result instanceof Response) return result;
    await notifyParty(env, result.party ?? found.party);
    return noContent();
  }

  const kickMember = /^\/members\/([^/]+)$/.exec(sub);
  if (kickMember && method === "DELETE") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const player = normId(decodeURIComponent(kickMember[1]));
    const result = await action(env, found.id, "kick", user, { player });
    if (result instanceof Response) return result;
    await env.KV.delete(`${USER_PREFIX}${player.toLowerCase()}`);
    await notifyLeft(env, found.id, [player], "kicked");
    if (result.party) await notifyParty(env, result.party);
    return noContent();
  }

  if (sub === "/invites" && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const body = await bodyOf(request);
    const recipient = normId(String(body.player ?? ""));
    if (!recipient) return fail(400, "invalid_player");
    if (found.party.members.length >= MAX_MEMBERS) return fail(409, "party_full", "The party is full");
    if (found.party.members.some((m) => m.player.toLowerCase() === recipient.toLowerCase())) return fail(409, "already_member", "They're already in your party");
    if (found.party.leader !== user.uuid && found.party.settings.invite_policy !== "members") return fail(403, "not_allowed_to_invite", "Only the party leader can invite");
    const existing = await db.prepare("SELECT id FROM party_invites WHERE party_id = ? AND recipient = ? AND status = 'pending' AND expires_at > ?")
      .bind(found.id, recipient, Date.now()).first();
    if (existing) return fail(409, "already_invited", "You already invited them");

    const now = Date.now();
    const invite: PartyInviteRow = {
      id: crypto.randomUUID(),
      party_id: found.id,
      sender: user.uuid,
      recipient,
      status: "pending",
      created_at: now,
      expires_at: now + INVITE_TTL_SECONDS * 1000,
    };
    await db.prepare("INSERT INTO party_invites (id, party_id, sender, recipient, status, created_at, expires_at) VALUES (?, ?, ?, ?, ?, ?, ?)")
      .bind(invite.id, invite.party_id, invite.sender, invite.recipient, invite.status, invite.created_at, invite.expires_at).run();
    const wire = await serializeInvite(env, invite);
    await hubBroadcast(env, "PartyInviteReceived", [recipient], { invite: wire });
    return json(wire);
  }

  if ((sub === "/invites/incoming" || sub === "/invites/outgoing") && method === "GET") {
    const column = sub === "/invites/incoming" ? "recipient" : "sender";
    const results = await db.prepare(`SELECT * FROM party_invites WHERE ${column} = ? AND status = 'pending' AND expires_at > ? ORDER BY created_at DESC`)
      .bind(user.uuid, Date.now()).all();
    const rows = (results.results ?? []) as unknown as PartyInviteRow[];
    const invites = await Promise.all(rows.map((row) => serializeInvite(env, row)));
    return json(invites);
  }

  const acceptInvite = /^\/invites\/([^/]+)\/accept$/.exec(sub);
  if (acceptInvite && method === "POST") {
    const id = decodeURIComponent(acceptInvite[1]);
    const row = await db.prepare("SELECT * FROM party_invites WHERE id = ?").bind(id).first() as PartyInviteRow | null;
    if (!row || row.status !== "pending") return fail(404, "invite_not_found", "That invite is gone");
    if (row.recipient !== user.uuid) return fail(403, "not_invitee", "That invite isn't for you");
    if (row.expires_at <= Date.now()) {
      await db.prepare("UPDATE party_invites SET status = 'expired' WHERE id = ?").bind(id).run();
      return fail(410, "invite_expired", "That invite has expired");
    }
    const body = await bodyOf(request);
    const currentParty = await current(env, user.uuid);
    if (currentParty) {
      if (!body.leave_current) return fail(409, "already_in_party", "You're already in a party");
      const left = await action(env, currentParty.id, "leave", user);
      if (left instanceof Response) return left;
      await env.KV.delete(userKey(user.uuid));
      await notifyLeft(env, currentParty.id, [user.uuid], "left");
      if (left.party) await notifyParty(env, left.party);
    }
    const result = await action(env, row.party_id, "join", user);
    if (result instanceof Response) return result;
    await env.KV.put(userKey(user.uuid), row.party_id);
    await db.prepare("UPDATE party_invites SET status = 'accepted' WHERE id = ?").bind(id).run();
    await hubBroadcast(env, "PartyInviteUpdated", [row.sender], { invite_id: id, status: "accepted" });
    const party = result.party ?? null;
    if (party) await notifyParty(env, party);
    return party ? json(party) : fail(404, "invite_not_found");
  }

  const declineInvite = /^\/invites\/([^/]+)\/decline$/.exec(sub);
  if (declineInvite && method === "POST") {
    const id = decodeURIComponent(declineInvite[1]);
    const row = await db.prepare("SELECT * FROM party_invites WHERE id = ?").bind(id).first() as PartyInviteRow | null;
    if (!row) return fail(404, "invite_not_found", "That invite is gone");
    if (row.recipient !== user.uuid) return fail(403, "not_invitee", "That invite isn't for you");
    if (row.status === "pending") {
      await db.prepare("UPDATE party_invites SET status = 'declined' WHERE id = ?").bind(id).run();
      await hubBroadcast(env, "PartyInviteUpdated", [row.sender], { invite_id: id, status: "declined" });
    }
    return noContent();
  }

  const cancelInvite = /^\/invites\/([^/]+)$/.exec(sub);
  if (cancelInvite && method === "DELETE") {
    const id = decodeURIComponent(cancelInvite[1]);
    const row = await db.prepare("SELECT * FROM party_invites WHERE id = ?").bind(id).first() as PartyInviteRow | null;
    if (!row) return fail(404, "invite_not_found", "That invite is gone");
    if (row.sender !== user.uuid && row.recipient !== user.uuid) return fail(403, "not_allowed", "You can't cancel that invite");
    if (row.status === "pending") {
      await db.prepare("UPDATE party_invites SET status = 'cancelled' WHERE id = ?").bind(id).run();
      await hubBroadcast(env, "PartyInviteUpdated", [row.recipient], { invite_id: id, status: "cancelled" });
    }
    return noContent();
  }

  if (sub === "/voice/token" && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const signed = await signPartyToken(env, { party: found.id, puid: user.uuid, aud: "polyplus-party-voice" }, 15 * 60);
    return json({
      room_name: found.id,
      client_base_url: new URL(request.url).origin,
      participant_token: signed.token,
      issued_at: new Date((signed.exp - 15 * 60) * 1000).toISOString(),
    });
  }

  if (sub === "/voice/pass" && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const origin = new URL(request.url).origin;
    const signed = await signPartyToken(env, {
      party: found.id,
      puid: user.uuid,
      aud: "polyplus-party-voice",
      iss: origin,
      kid: "default",
    }, 10 * 60);
    return json({ pass: signed.token, expires_at: new Date(signed.exp * 1000).toISOString() });
  }

  const sessionInvite = /^\/sessions\/([^/]+)\/invite$/.exec(sub);
  if (sessionInvite && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const sessionId = decodeURIComponent(sessionInvite[1]);
    const session = await db.prepare("SELECT id, host_uuid, world FROM sessions WHERE id = ?").bind(sessionId).first() as SessionRow | null;
    if (!session) return fail(404, "session_not_found", "That world has closed");
    const invites: Record<string, unknown>[] = [];
    for (const member of members(found.party)) {
      if (member === session.host_uuid) continue;
      const existing = await db.prepare("SELECT id FROM session_invites WHERE session_id = ? AND recipient = ? AND status = 'pending'")
        .bind(sessionId, member).first();
      if (existing) continue;
      const invite = await insertSessionInvite(env, session, member, user.uuid);
      invites.push(invite);
      await hubBroadcast(env, "SessionInviteReceived", [member], { invite_id: invite.id, session_id: sessionId, sender: user.uuid });
    }
    return json(invites);
  }

  const joinRequest = /^\/sessions\/([^/]+)\/join-requests$/.exec(sub);
  if (joinRequest && method === "POST") {
    const found = await current(env, user.uuid);
    if (!found) return fail(404, "not_in_party", "You're not in a party");
    const sessionId = decodeURIComponent(joinRequest[1]);
    const session = await db.prepare("SELECT id, host_uuid FROM sessions WHERE id = ?").bind(sessionId).first() as { id: string; host_uuid: string } | null;
    if (!session) return fail(404, "session_not_found", "That world has closed");
    if (session.host_uuid === user.uuid) return fail(400, "own_session", "That's your own world");
    if (!members(found.party).includes(session.host_uuid)) return fail(403, "host_not_in_party", "The host isn't in your party");
    const id = crypto.randomUUID();
    const expiresAt = new Date(Date.now() + JOIN_TTL_SECONDS * 1000).toISOString();
    await env.KV.put(`${JOIN_PREFIX}${id}`, JSON.stringify({ id, session_id: sessionId, host: session.host_uuid, player: user.uuid, expires_at: expiresAt }), { expirationTtl: JOIN_TTL_SECONDS });
    await hubBroadcast(env, "HostedJoinRequested", [session.host_uuid], { request_id: id, session_id: sessionId, player: user.uuid, expires_at: expiresAt });
    return json({ id, session_id: sessionId, host: session.host_uuid, player: user.uuid, expires_at: expiresAt });
  }

  const resolveJoin = /^\/join-requests\/([^/]+)\/(allow|deny)$/.exec(sub);
  if (resolveJoin && method === "POST") {
    const id = decodeURIComponent(resolveJoin[1]);
    const raw = await env.KV.get(`${JOIN_PREFIX}${id}`);
    if (!raw) return fail(404, "join_request_not_found", "That join request is gone");
    const request = JSON.parse(raw) as { session_id: string; host: string; player: string };
    if (request.host !== user.uuid) return fail(403, "not_host", "Only the host can do that");
    let inviteId: number | undefined;
    if (resolveJoin[2] === "allow") {
      const session = await db.prepare("SELECT id, host_uuid, world FROM sessions WHERE id = ?").bind(request.session_id).first() as SessionRow | null;
      if (!session) return fail(404, "session_not_found", "That world has closed");
      const invite = await insertSessionInvite(env, session, request.player, user.uuid);
      inviteId = Number(invite.id);
      await hubBroadcast(env, "SessionInviteReceived", [request.player], {
        invite_id: inviteId, session_id: request.session_id, sender: user.uuid,
      });
    }
    await env.KV.delete(`${JOIN_PREFIX}${id}`);
    await hubBroadcast(env, "HostedJoinResolved", [request.player], {
      request_id: id,
      session_id: request.session_id,
      result: resolveJoin[2] === "allow" ? "allowed" : "denied",
      ...(inviteId !== undefined ? { invite_id: inviteId } : {}),
    });
    return noContent();
  }

  return fail(404, "not_found");
}
