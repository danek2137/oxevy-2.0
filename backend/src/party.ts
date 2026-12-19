import { authenticate, type AuthUser, type Env } from "./auth";

// Party state shapes. The REST layer speaks API.md's wire format (player/eos_*),
// the room keeps the human name as well so invites and presence have something
// useful to show before the name repository resolves the UUID.
export interface PartySettings {
  voice_mode: string;
  invite_policy: string;
}

export interface MemberState {
  [key: string]: unknown;
}

export interface StoredMember {
  uuid: string;
  name: string;
  online: boolean;
  state: MemberState | null;
  joined_at: string | null;
  eos_product_user_id: string | null;
  voice_hard_muted: boolean;
}

export interface StoredParty {
  id: string;
  leader: string;
  created_at: string | null;
  settings: PartySettings;
  chat_group_id: number | null;
  members: StoredMember[];
}

export interface SerializedParty {
  id: string;
  leader: string;
  created_at: string | null;
  settings: PartySettings;
  chat_group_id: number | null;
  voice: { room_name: string | null; transport: string; rtc_available: boolean };
  members: Array<{
    player: string;
    joined_at: string | null;
    online: boolean;
    eos_product_user_id: string | null;
    voice_hard_muted: boolean;
    state: MemberState | null;
  }>;
}

export interface ActionResult {
  party?: SerializedParty | null;
  error?: { code: string; message?: string };
  removed?: string[];
  remaining?: string[];
  invite?: unknown;
  token?: { room_name: string; client_base_url: string; participant_token: string; issued_at: string };
}

const MAX_MEMBERS = 8;
const DEFAULT_SETTINGS: PartySettings = { voice_mode: "party", invite_policy: "leader" };
const INVITE_POLICIES = new Set(["leader", "members"]);
const VOICE_MODES = new Set(["party", "proximity"]);

export function serializeParty(party: StoredParty): SerializedParty {
  return {
    id: party.id,
    leader: party.leader,
    created_at: party.created_at,
    settings: { ...party.settings },
    chat_group_id: party.chat_group_id ?? null,
    voice: { room_name: party.id, transport: "p2p", rtc_available: false },
    members: party.members.map((m) => ({
      player: m.uuid,
      joined_at: m.joined_at ?? null,
      online: !!m.online,
      eos_product_user_id: m.eos_product_user_id ?? null,
      voice_hard_muted: !!m.voice_hard_muted,
      state: m.state ?? null,
    })),
  };
}

/** Send a clientbound packet through the global hub. All failures are swallowed:
 * a notification is best-effort, the authoritative state always lives in the room. */
export async function hubBroadcast(
  env: Env,
  type: string,
  targets: string[] | undefined,
  payload: Record<string, unknown>,
): Promise<void> {
  try {
    const hub = env.HUB.get(env.HUB.idFromName("global"));
    await hub.fetch(new Request("https://hub/broadcast", {
      method: "POST",
      headers: { "content-type": "application/json" },
      body: JSON.stringify({ type, targets, payload }),
    }));
  } catch {
    // hub absent or temporarily unavailable
  }
}

const b64url = (data: string | Uint8Array): string => {
  const bytes = typeof data === "string" ? new TextEncoder().encode(data) : data;
  let binary = "";
  for (const b of bytes) binary += String.fromCharCode(b);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};

/** Short-lived HMAC token. The voice service is external, so the room only
 * mints the claims; see the report for the HS256 vs RS256 note. */
export async function signPartyToken(
  env: Env,
  claims: Record<string, unknown>,
  ttlSeconds: number,
): Promise<{ token: string; exp: number }> {
  const exp = Math.floor(Date.now() / 1000) + ttlSeconds;
  const header = b64url(JSON.stringify({ alg: "HS256", typ: "JWT" }));
  const payload = b64url(JSON.stringify({ ...claims, iat: Math.floor(Date.now() / 1000), exp }));
  const key = await crypto.subtle.importKey(
    "raw",
    new TextEncoder().encode(env.JWT_SECRET),
    { name: "HMAC", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(`${header}.${payload}`));
  return { token: `${header}.${payload}.${b64url(new Uint8Array(signature))}`, exp };
}

interface WebSocketMeta {
  uuid?: string;
  name?: string;
}

/** Per-party room. Holds the authoritative party object and all sockets for it.
 * REST routes reach it through a stub at /action; clients connect at /ws. */
export class PartyRoom {
  private state: DurableObjectState;
  private env: Env;
  private party: StoredParty | null = null;

  constructor(state: DurableObjectState, env: Env) {
    this.state = state;
    this.env = env;
  }

  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);
    if (request.headers.get("Upgrade")?.toLowerCase() === "websocket") return this.upgrade(request);

    if (url.pathname === "/init" && request.method === "POST") {
      const body = await readBody(request);
      const id = typeof body.id === "string" && body.id ? body.id : crypto.randomUUID();
      const settings: PartySettings = {
        voice_mode: VOICE_MODES.has(body.voice_mode) ? body.voice_mode : DEFAULT_SETTINGS.voice_mode,
        invite_policy: INVITE_POLICIES.has(body.invite_policy) ? body.invite_policy : DEFAULT_SETTINGS.invite_policy,
      };
      const party: StoredParty = {
        id,
        leader: String(body.leader ?? ""),
        created_at: new Date().toISOString(),
        settings,
        chat_group_id: typeof body.chat_group_id === "number" ? body.chat_group_id : null,
        members: [{
          uuid: String(body.leader ?? ""),
          name: String(body.name ?? ""),
          online: true,
          state: null,
          joined_at: new Date().toISOString(),
          eos_product_user_id: null,
          voice_hard_muted: false,
        }],
      };
      await this.save(party);
      return Response.json({ party: serializeParty(party) });
    }

    if (url.pathname === "/state" && request.method === "GET") {
      const party = await this.load();
      return party ? Response.json({ party: serializeParty(party) }) : Response.json({ error: "party_not_found" }, { status: 404 });
    }

    if (url.pathname === "/action" && request.method === "POST") {
      const body = await readBody(request);
      const actor: AuthUser = { uuid: String(body.uuid ?? ""), name: String(body.name ?? "") };
      const result = await this.performAction(String(body.action ?? ""), actor, body);
      if (result.error) {
        const status = errorStatus(result.error.code);
        return Response.json({ error: result.error.code, message: result.error.message ?? result.error.code }, { status });
      }
      return Response.json(result);
    }

    return Response.json({ error: "not_found" }, { status: 404 });
  }

  private async load(): Promise<StoredParty | null> {
    if (!this.party) this.party = (await this.state.storage.get<StoredParty>("party")) ?? null;
    return this.party;
  }

  private async save(party: StoredParty | null): Promise<void> {
    this.party = party;
    if (party) await this.state.storage.put("party", party);
    else await this.state.storage.delete("party");
  }

  private async upgrade(request: Request): Promise<Response> {
    const user = await authenticate(request, this.env);
    if (!user) return Response.json({ error: "unauthorized" }, { status: 401 });
    const party = await this.load();
    if (!party) return Response.json({ error: "party_not_found" }, { status: 404 });

    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);
    this.state.acceptWebSocket(server);
    server.serializeAttachment({ uuid: user.uuid, name: user.name } satisfies WebSocketMeta);
    server.send(JSON.stringify({ type: "PartyUpdated", party: serializeParty(party) }));

    const member = party.members.find((m) => m.uuid === user.uuid);
    if (member && !member.online) {
      member.online = true;
      await this.save(party);
      this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
    }
    return new Response(null, { status: 101, webSocket: client });
  }

  private broadcast(packet: Record<string, unknown>, targets?: string[]): void {
    const text = JSON.stringify(packet);
    for (const ws of this.state.getWebSockets()) {
      const meta = ws.deserializeAttachment() as WebSocketMeta | null;
      if (targets && (!meta?.uuid || !targets.includes(meta.uuid))) continue;
      try {
        ws.send(text);
      } catch {
        // dead socket; hibernation handler will drop it
      }
    }
  }

  private async performAction(action: string, actor: AuthUser, args: Record<string, any>): Promise<ActionResult> {
    const party = await this.load();
    if (!party) return { error: { code: "party_not_found" } };
    const isLeader = party.leader === actor.uuid;
    const member = party.members.find((m) => m.uuid === actor.uuid);
    const now = () => new Date().toISOString();

    switch (action) {
      case "join": {
        if (member) return { party: serializeParty(party) };
        if (party.members.length >= MAX_MEMBERS) return { error: { code: "party_full" } };
        party.members.push({
          uuid: actor.uuid,
          name: String(args.name ?? actor.name ?? ""),
          online: true,
          state: null,
          joined_at: now(),
          eos_product_user_id: null,
          voice_hard_muted: false,
        });
        await this.save(party);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party) };
      }
      case "leave": {
        if (!member) return { error: { code: "not_in_party" } };
        party.members = party.members.filter((m) => m.uuid !== actor.uuid);
        this.broadcast({ type: "PartyLeft", party_id: party.id, reason: "left" }, [actor.uuid]);
        if (party.members.length === 0) {
          await this.save(null);
          return { party: null, removed: [actor.uuid], remaining: [] };
        }
        if (isLeader) party.leader = party.members[0].uuid;
        await this.save(party);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party), removed: [actor.uuid], remaining: party.members.map((m) => m.uuid) };
      }
      case "kick": {
        if (!isLeader) return { error: { code: "not_leader" } };
        const player = String(args.player ?? "");
        if (player === actor.uuid) return { error: { code: "cannot_kick_self" } };
        const target = party.members.find((m) => m.uuid === player);
        if (!target) return { error: { code: "member_not_found" } };
        party.members = party.members.filter((m) => m.uuid !== player);
        await this.save(party);
        this.broadcast({ type: "PartyLeft", party_id: party.id, reason: "kicked" }, [player]);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party), removed: [player], remaining: party.members.map((m) => m.uuid) };
      }
      case "promote": {
        if (!isLeader) return { error: { code: "not_leader" } };
        const player = String(args.player ?? "");
        if (!party.members.some((m) => m.uuid === player)) return { error: { code: "member_not_found" } };
        party.leader = player;
        await this.save(party);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party) };
      }
      case "mute": {
        if (!isLeader) return { error: { code: "not_leader" } };
        const player = String(args.player ?? "");
        const target = party.members.find((m) => m.uuid === player);
        if (!target) return { error: { code: "member_not_found" } };
        target.voice_hard_muted = !!args.hard_muted;
        await this.save(party);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party) };
      }
      case "settings": {
        if (!isLeader) return { error: { code: "not_leader" } };
        if (VOICE_MODES.has(args.voice_mode)) party.settings.voice_mode = args.voice_mode;
        if (INVITE_POLICIES.has(args.invite_policy)) party.settings.invite_policy = args.invite_policy;
        await this.save(party);
        this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
        return { party: serializeParty(party) };
      }
      case "disband": {
        if (!isLeader) return { error: { code: "not_leader" } };
        const all = party.members.map((m) => m.uuid);
        this.broadcast({ type: "PartyLeft", party_id: party.id, reason: "disbanded" });
        await this.save(null);
        return { party: null, removed: all, remaining: [] };
      }
      case "state": {
        if (!member) return { error: { code: "not_in_party" } };
        member.state = (args.state as MemberState) ?? null;
        await this.save(party);
        this.broadcast({ type: "PartyMemberStateChanged", party_id: party.id, player: actor.uuid, state: member.state });
        return { party: serializeParty(party) };
      }
      case "invite": {
        const player = String(args.player ?? "");
        if (party.leader !== actor.uuid && party.settings.invite_policy !== "members") return { error: { code: "not_allowed_to_invite" } };
        if (party.members.length >= MAX_MEMBERS) return { error: { code: "party_full" } };
        const invite = args.invite ?? {
          id: String(args.invite_id ?? crypto.randomUUID()),
          party_id: party.id,
          sender: actor.uuid,
          recipient: player,
          status: "pending",
          created_at: now(),
          expires_at: null,
          party_size: party.members.length,
        };
        this.broadcast({ type: "PartyInviteReceived", invite }, [player]);
        return { party: serializeParty(party), invite };
      }
      case "accept": {
        const joined = await this.performAction("join", actor, args);
        if (joined.error) return joined;
        this.broadcast({ type: "PartyInviteUpdated", invite_id: String(args.invite_id ?? ""), status: "accepted" });
        return joined;
      }
      case "decline":
      case "cancel": {
        this.broadcast({
          type: "PartyInviteUpdated",
          invite_id: String(args.invite_id ?? ""),
          status: action === "decline" ? "declined" : "cancelled",
        }, [String(args.sender ?? "")]);
        return { party: serializeParty(party) };
      }
      case "voice_token": {
        const signed = await signPartyToken(
          this.env,
          { party: party.id, puid: actor.uuid, aud: "polyplus-party-voice" },
          15 * 60,
        );
        return {
          token: {
            room_name: party.id,
            client_base_url: "",
            participant_token: signed.token,
            issued_at: new Date((signed.exp - 900) * 1000).toISOString(),
          },
        };
      }
      default:
        return { error: { code: "unknown_action" } };
    }
  }

  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer): Promise<void> {
    if (typeof message !== "string") return;
    let packet: Record<string, any>;
    try {
      packet = JSON.parse(message);
    } catch {
      return;
    }
    const meta = ws.deserializeAttachment() as WebSocketMeta | null;
    if (!meta?.uuid || !packet) return;
    const actor: AuthUser = { uuid: meta.uuid, name: meta.name ?? "" };
    const party = await this.load();
    if (!party) return;

    switch (packet.type) {
      case "SetPartyState": {
        await this.performAction("state", actor, { state: packet.state });
        return;
      }
      case "SendPing": {
        this.broadcast({
          type: "PartyPing",
          from: actor.uuid,
          sent_at: Date.now(),
          id: packet.id,
          server: packet.server,
          dimension: packet.dimension,
          x: packet.x,
          y: packet.y,
          z: packet.z,
          kind: packet.kind,
          ...(packet.target ? { target: packet.target } : {}),
          ...(packet.label ? { label: packet.label } : {}),
        });
        return;
      }
      case "ClearPing": {
        this.broadcast({ type: "PartyPingCleared", id: packet.id, from: actor.uuid });
        return;
      }
      case "ReplyPing": {
        this.broadcast({
          type: "PartyPingReply",
          id: packet.id,
          owner: packet.owner,
          from: actor.uuid,
          reply: packet.reply,
          sent_at: Date.now(),
        });
        return;
      }
      case "StartPlayTogether": {
        const startAt = new Date(Date.now() + 5000).toISOString();
        this.broadcast({
          type: "PlayTogetherStarted",
          id: crypto.randomUUID(),
          party_id: party.id,
          leader: actor.uuid,
          destination: packet.destination,
          starts_at: startAt,
        });
        return;
      }
      case "CancelPlayTogether": {
        this.broadcast({ type: "PlayTogetherEnded", id: String(packet.id ?? ""), reason: "cancelled" });
        return;
      }
      case "PlayTogetherResponse": {
        this.broadcast({
          type: "PlayTogetherUpdated",
          id: String(packet.id ?? ""),
          player: actor.uuid,
          response: packet.response ?? "unknown",
          ...(packet.reason ? { reason: packet.reason } : {}),
          ...(packet.session_id ? { session_id: packet.session_id } : {}),
        });
        return;
      }
      default:
        break;
    }

    // Party actions may also arrive as a packet with an `action` field.
    if (typeof packet.action === "string") {
      const result = await this.performAction(packet.action, actor, packet);
      ws.send(JSON.stringify({ type: "PartyActionResult", ...result }));
      if (result.error) return;
      const reason = packet.action === "leave" ? "left" : packet.action === "disband" ? "disbanded" : "kicked";
      for (const uuid of result.removed ?? []) {
        await hubBroadcast(this.env, "PartyLeft", [uuid], { party_id: party.id, reason });
      }
      if (result.party) await hubBroadcast(this.env, "PartyUpdated", result.remaining ?? party.members.map((m) => m.uuid), { party: result.party });
    }
  }

  async webSocketClose(ws: WebSocket): Promise<void> {
    const meta = ws.deserializeAttachment() as WebSocketMeta | null;
    if (!meta?.uuid) return;
    // Keep the member online while any of their sockets is still connected.
    for (const other of this.state.getWebSockets()) {
      if (other !== ws && (other.deserializeAttachment() as WebSocketMeta | null)?.uuid === meta.uuid) return;
    }
    const party = await this.load();
    const member = party?.members.find((m) => m.uuid === meta.uuid);
    if (!party || !member || !member.online) return;
    member.online = false;
    await this.save(party);
    this.broadcast({ type: "PartyUpdated", party: serializeParty(party) });
  }

  async webSocketError(ws: WebSocket): Promise<void> {
    await this.webSocketClose(ws);
  }
}

async function readBody(request: Request): Promise<Record<string, any>> {
  try {
    const body = await request.json();
    return body && typeof body === "object" ? (body as Record<string, any>) : {};
  } catch {
    return {};
  }
}

function errorStatus(code: string): number {
  if (code === "not_leader") return 403;
  if (code === "not_in_party" || code === "party_not_found" || code === "member_not_found" || code === "invite_not_found") return 404;
  if (code === "already_in_party" || code === "party_full" || code === "already_invited" || code === "already_member") return 409;
  if (code === "invite_expired") return 410;
  return 400;
}
