# Implementation contract (all agents must follow)

Runtime: Cloudflare Workers, TypeScript, ES modules. We do NOT use external npm deps at runtime except `wrangler` for dev.

## Env bindings (wrangler.jsonc)
- `DB`: D1Database
- `KV`: KVNamespace (catalogue/cache/config)
- `PARTY`: DurableObjectNamespace (party rooms)
- `HUB`: DurableObjectNamespace (global WebSocket hub for friend/party events)
- `JWT_SECRET`: string secret (HMAC key)

## Shared module `src/auth.ts` (owned by agent A)
```ts
export interface AuthUser { uuid: string; name: string; }
export async function authenticate(request: Request, env: Env): Promise<AuthUser | null>;
export function signToken(user: AuthUser, env: Env): Promise<string>;
export interface Env { DB: D1Database; KV: KVNamespace; PARTY: DurableObjectNamespace; HUB: DurableObjectNamespace; JWT_SECRET: string; }
```
- `authenticate` reads `Authorization: Bearer <token>` first, then `?token=`, then `X-Minecraft-*`. Tokens are HMAC-signed payloads `{uuid,name,iat,exp}` verified with `JWT_SECRET`. For login endpoints, verify Minecraft session via `https://sessionserver.mojang.com/session/minecraft/join` and issue a token via `signToken`.
- Return `null` on failure. Route handlers return 401 JSON `{"error":"unauthorized"}` when null.

## Response helpers
Use plain `Response.json(body, {status})` (Workers runtime supports it). Errors: `{"error":"..."}` with appropriate status.

## D1 tables (`src/db.sql`, owned by agent A)
users(uuid TEXT PRIMARY KEY, name TEXT, created_at INTEGER)
friends(a_uuid TEXT, b_uuid TEXT, status TEXT, created_at INTEGER, PRIMARY KEY(a_uuid,b_uuid))
groups(id INTEGER PRIMARY KEY AUTOINCREMENT, name TEXT, owner_uuid TEXT, created_at INTEGER)
group_members(group_id INTEGER, uuid TEXT, PRIMARY KEY(group_id,uuid))
messages(id INTEGER PRIMARY KEY AUTOINCREMENT, group_id INTEGER, sender_uuid TEXT, content TEXT, created_at INTEGER, session_invite_id INTEGER, session_invite_status TEXT)
party_invites(id TEXT PRIMARY KEY, party_id TEXT, sender TEXT, recipient TEXT, status TEXT, created_at INTEGER, expires_at INTEGER)
cosmetics(id TEXT PRIMARY KEY, name TEXT, slot TEXT, rarity TEXT, price INTEGER, asset TEXT, metadata TEXT)
purchases(uuid TEXT, cosmetic_id TEXT, created_at INTEGER, PRIMARY KEY(uuid,cosmetic_id))
equipped(uuid TEXT, slot TEXT, cosmetic_id TEXT, PRIMARY KEY(uuid,slot))
sessions(id TEXT PRIMARY KEY, host_uuid TEXT, world TEXT, created_at INTEGER, expires_at INTEGER)
session_invites(id INTEGER PRIMARY KEY AUTOINCREMENT, session_id TEXT, recipient TEXT, status TEXT)

## Routing
`src/index.ts` dispatches by path prefix to route modules. Each route module exports:
```ts
export async function handle(request: Request, env: Env, ctx: ExecutionContext, path: string): Promise<Response | null>;
```
Return `null` if the path is not owned by that module.

## WebSocket
- `HUB` Durable Object holds sets of connected user UUIDs and broadcasts JSON packets. Client connects to `/websocket?token=...`.
- Party WebSocket is handled by the `PARTY` Durable Object at `/v1/party/:id/ws`.

## Client base URL
`BackendUrl.kt` gains a configurable base URL (system property `oxevy.backend.url`, env `OXEVY_BACKEND_URL`, default `https://oxevybundle-backend.<account>.workers.dev`). All existing paths remain unchanged.
