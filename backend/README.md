# Oxevy backend (Cloudflare Worker)

Replacement backend for the OxevyBundle-derived client. It implements the paths in
[`API.md`](API.md) against D1, KV and two Durable Objects (`HubRoom` for the global
WebSocket hub, `PartyRoom` for party state).

## Setup

1. Create the resources (once per account):

   ```bash
   npx wrangler d1 create oxevy
   npx wrangler kv namespace create OXEVY_CACHE
   ```

   Put the returned `database_id` and KV `id` into `wrangler.jsonc` as the `DB` and
   `KV` bindings. Apply the schema:

   ```bash
   npx wrangler d1 execute oxevy --file=src/db.sql --remote
   ```

2. Set the signing secret (used for bearer tokens and WS handshake):

   ```bash
   npx wrangler secret put JWT_SECRET
   ```

3. `wrangler.jsonc` must bind `PARTY` and `HUB` namespaces and declare both classes,
   with names exactly matching the exports in `src/index.ts`:

   ```jsonc
   "durable_objects": { "bindings": [
     { "name": "PARTY", "class_name": "PartyRoom" },
     { "name": "HUB",   "class_name": "HubRoom" }
   ]},
   "migrations": [{ "tag": "v1", "new_classes": ["PartyRoom", "HubRoom"] }]
   ```

4. Deploy:

   ```bash
   npx wrangler deploy
   ```

   `wrangler dev` works locally; note that Mojang session verification is skipped
   only for the client's `LOCAL` environment.

## Client base URL

Point the client at the deployed Worker (no trailing slash):

```bash
-Doxevy.backend.url=https://oxevybundle-backend.<account>.workers.dev
```

or set `OXEVY_BACKEND_URL` in the environment. The default is that
`workers.dev` URL. Existing endpoint paths are unchanged.

The global hub is keyed as `env.HUB.idFromName("global")`; route modules emit events
by POSTing `{type, targets?, payload}` to that stub's `/broadcast` endpoint.

## Endpoint coverage checklist

- [ ] `POST /account/login` + Bearer auth on all protected routes
- [ ] `/account/*`, `/oidc/*`, `/.well-known/jwks.json`
- [ ] `/v1/social/*`, `/social/*`, `/v1/groups`, `/groups/*`, `/chat/global`, `/special-chat`
- [ ] `/players/*`
- [ ] `/v1/party/*` REST and `/v1/party/:id/ws`
- [ ] `/sessions/*` (including `GET /sessions/invites/incoming`)
- [ ] `/cosmetics/*`, `/bundles/*`, `/outfits/*`, `/skins/*`, `/asset/:id`, `/v1/checkout/create`, `/transactions/player`
- [ ] `GET /health` and `/websocket` upgrade, CORS + `OPTIONS` preflight

## Shortcuts

- `shortcut: /broadcast is trusted internal-only (reachable through the Worker stub), upgrade if exposed publicly`

## Deployed instance (this build)

- Worker: `https://oxevy-backend.daneq.workers.dev` (deployed name; `wrangler.jsonc` now uses the oxevybundle name for the next deploy)
- D1 database: `oxevybundle-backend-db` (`1338490d-bd41-41c9-9b7b-a06b2361192e`), schema applied from `src/db.sql`
- KV namespace: `KV` (`9d7631a94e124c4ca408c7c7943619b5`)
- Durable Objects: `PartyRoom`, `HubRoom` (SQLite-backed migrations)
- `JWT_SECRET` is stored as a Worker secret, not in the config file
- Client override: `-Doxevy.backend.url=https://oxevybundle-backend.daneq.workers.dev` (default already points here)
- Health check: `GET /health` → `{"ok":true,"status":"healthy"}`
