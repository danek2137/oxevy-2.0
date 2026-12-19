import { authenticate, type Env } from "./auth";

interface BroadcastRequest {
  type: string;
  targets?: string[];
  payload?: Record<string, unknown>;
}

/**
 * Global hub Durable Object. One instance holds every connected user socket and
 * fans out clientbound JSON packets emitted by the REST route modules.
 */
export class HubRoom {
  private state: DurableObjectState;
  private env: Env;
  private sockets = new Map<string, Set<WebSocket>>();

  constructor(state: DurableObjectState, env: Env) {
    this.state = state;
    this.env = env;
    this.refreshSockets();
  }

  async fetch(request: Request): Promise<Response> {
    const url = new URL(request.url);

    // Internal event bus for route modules: POST /broadcast {type, targets?, payload}.
    if (url.pathname === "/broadcast") {
      if (request.method !== "POST") {
        return Response.json({ error: "method not allowed" }, { status: 405 });
      }
      let body: BroadcastRequest;
      try {
        body = (await request.json()) as BroadcastRequest;
      } catch {
        return Response.json({ error: "invalid json" }, { status: 400 });
      }
      if (!body || typeof body.type !== "string") {
        return Response.json({ error: "invalid broadcast" }, { status: 400 });
      }
      this.broadcast(body.type, body.targets, body.payload ?? {});
      return Response.json({ ok: true });
    }

    if (request.method !== "GET") {
      return new Response("method not allowed", { status: 405 });
    }
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") {
      return new Response("expected websocket upgrade", { status: 400 });
    }

    const user = await authenticate(request, this.env);
    if (!user) {
      return Response.json({ error: "unauthorized" }, { status: 401 });
    }

    const pair = new WebSocketPair();
    const [client, server] = Object.values(pair);
    this.state.acceptWebSocket(server);
    server.serializeAttachment({ uuid: user.uuid });
    this.refreshSockets();

    return new Response(null, { status: 101, webSocket: client });
  }

  async webSocketMessage(ws: WebSocket, message: string | ArrayBuffer): Promise<void> {
    if (typeof message !== "string") return;
    let packet: { type?: string; id?: string };
    try {
      packet = JSON.parse(message);
    } catch {
      return; // ignore malformed / unknown frames (client caps these at 64)
    }
    // Protocol-level pings are answered by the runtime; this handles a JSON ping too.
    if (packet.type === "Ping" || packet.type === "ping") {
      ws.send(JSON.stringify({ type: "Pong", id: packet.id }));
    }
  }

  async webSocketClose(_ws: WebSocket, _code: number, _reason: string, _wasClean: boolean): Promise<void> {
    this.refreshSockets();
  }

  async webSocketError(_ws: WebSocket, _error: unknown): Promise<void> {
    this.refreshSockets();
  }

  private refreshSockets(): void {
    // Rebuild from hibernation-safe attachments so the map stays correct after a wake.
    const map = new Map<string, Set<WebSocket>>();
    for (const ws of this.state.getWebSockets()) {
      const meta = ws.deserializeAttachment() as { uuid?: string } | null;
      if (!meta?.uuid) continue;
      let set = map.get(meta.uuid);
      if (!set) {
        set = new Set();
        map.set(meta.uuid, set);
      }
      set.add(ws);
    }
    this.sockets = map;
  }

  private broadcast(type: string, targets: string[] | undefined, payload: Record<string, unknown>): void {
    this.refreshSockets();
    const map = this.sockets;
    const ids = targets && targets.length > 0 ? targets : [...map.keys()];
    const text = JSON.stringify({ ...payload, type });
    for (const id of ids) {
      const set = map.get(id);
      if (!set) continue;
      for (const ws of set) {
        try {
          ws.send(text);
        } catch {
          // closed socket; next refresh drops it
        }
      }
    }
  }
}
