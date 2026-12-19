import type { Env } from "./auth";
import * as account from "./routes/account";
import * as social from "./routes/social";
import * as players from "./routes/players";
import * as party from "./routes/party";
import * as sessions from "./routes/sessions";
import * as cosmetics from "./routes/cosmetics";

// Class names must match wrangler.jsonc migrations: ["PartyRoom", "HubRoom"].
export { HubRoom } from "./ws";
export { PartyRoom } from "./party";

const CORS_HEADERS: Record<string, string> = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Methods": "GET, POST, PUT, PATCH, DELETE, OPTIONS",
  "Access-Control-Allow-Headers":
    "Authorization, Content-Type, X-Minecraft-Username, X-Minecraft-UUID, X-Minecraft-Access-Token, x-polyplus-act-as",
  "Access-Control-Max-Age": "86400",
};

function withCors(response: Response): Response {
  const headers = new Headers(response.headers);
  for (const [name, value] of Object.entries(CORS_HEADERS)) headers.set(name, value);
  return new Response(response.body, {
    status: response.status,
    statusText: response.statusText,
    headers,
  });
}

async function localizeAssets(response: Response, request: Request): Promise<Response> {
  const type = response.headers.get("content-type") ?? "";
  if (!type.includes("json")) return response;
  const origin = new URL(request.url).origin;
  const text = await response.text();
  const patched = text
    .replaceAll("https://assets.polyfrost.org/cosmetics/", `${origin}/cosmetic-asset/`)
    .replaceAll("https://assets.polyfrost.org/emotes/", `${origin}/cosmetic-asset/`);
  return new Response(patched, { status: response.status, statusText: response.statusText, headers: response.headers });
}

const HUB_NAME = "global";

export default {
  async fetch(request: Request, env: Env, ctx: ExecutionContext): Promise<Response> {
    const path = new URL(request.url).pathname;

    if (request.method === "OPTIONS") {
      return new Response(null, { status: 204, headers: CORS_HEADERS });
    }

    if (path === "/health") {
      return withCors(Response.json({ ok: true, status: "healthy" }));
    }

    // WebSocket upgrades are returned untouched: 101 responses carry the
    // `webSocket` property, which a re-wrapped Response would lose.
    if (path === "/websocket") {
      return env.HUB.get(env.HUB.idFromName(HUB_NAME)).fetch(request);
    }
    const partyWs = path.match(/^\/v1\/party\/([^/]+)\/ws\/?$/);
    if (partyWs) {
      return env.PARTY.get(env.PARTY.idFromName(decodeURIComponent(partyWs[1]))).fetch(request);
    }

    try {
      for (const module of [account, social, players, party, sessions, cosmetics]) {
        const response = await module.handle(request, env, ctx, path);
        if (response) return withCors(await localizeAssets(response, request));
      }
      return withCors(Response.json({ error: "not found" }, { status: 404 }));
    } catch (error) {
      console.error(error);
      return withCors(Response.json({ error: "internal server error" }, { status: 500 }));
    }
  },
};
