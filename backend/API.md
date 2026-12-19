# OxevyBundle Backend API Specification (Cloudflare Workers replacement target)

Derived exclusively from the copied 1.21.11 OxevyBundle client source at
`src/main/kotlin/org/polyfrost/oxevybundle/`. All line references are relative to that tree.

Only endpoints whose URL is built from `OxevyBundleConfig.apiUrl` (the OxevyBundle backend) need to be
implemented by the Worker. Feeds and services on other hosts are listed at the end for completeness
and are **not** on the backend base URL.

---

## 0. Conventions

### Base URL
`OxevyBundleConfig.apiUrl`: `BackendUrl.kt:3-17`, `OxevyBundleConfig.kt:537-543,581-585`.

| Environment | Base URL |
|---|---|
| `PRODUCTION` (default, all release builds) | `https://plus.polyfrost.org` |
| `STAGING` (tester builds) | `https://plus-staging.polyfrost.org` |
| `LOCAL` (dev only) | `http://localhost:8080` |

A JVM system property `oxevybundle.apiUrl` overrides any value (`BackendUrl.kt:15-16`), trailing `/`
trimmed. The Worker must accept all paths below relative to the base, and ideally accept both
`/v1/...` and legacy non-versioned paths (the client uses both; see per-endpoint path).

### Transport / headers
- Default `User-Agent: OxevyBundle/<mod version>` (`OxevyBundleClient.kt:107-110`).
- JSON bodies are `Content-Type: application/json` (`ContentNegotiation` installed with the shared
  `Json` config: `isLenient = true`, `ignoreUnknownKeys = true`, `encodeDefaults = true`, **no**
  naming strategy: `OxevyBundleClient.kt:100-114`). Therefore fields **without** `@SerialName` are sent
  and parsed verbatim in camelCase (e.g. `groupId`, `groupName`, `variantName`), while fields
  annotated `@SerialName` use snake_case (e.g. `linked_at`, `created_at`).
- Enums are strings serialized by their explicit wire name via `ApiEnumSerializer`; unknown values
  decode to `unknown` (`responses/ApiEnumSerializer.kt:10-26`). Known wire values are enumerated
  below.
- Query parameters on GET/DELETE are form-encoded in the URL (`parameter(...)`).

### Authentication
| Kind | Meaning |
|---|---|
| **Bearer** | `Authorization: Bearer <OxevyBundle token>` via `requestAuthorized` (`network/http/utils.kt:37-51`). On **401** the client calls `PolyAuthorization.refresh()` and retries the *identical* request once. Worker should return 401 only when the token must be refreshed. |
| **Session** | Only `POST /account/login`: Minecraft session proof via `joinServer(profileId, accessToken, serverId)` (`PolyAuthorization.kt:141-157,242-256`), no bearer. |
| **None** | Public endpoints (catalog, store, assets, OIDC token exchange, JWKS). |
| **Act-as** | Optional `x-oxevybundle-act-as: <owner UUID>` header on group/chat endpoints when a delegated identity is selected (`social/ChatIdentity.kt:43-45`, applied in `GroupsApi` and `SpecialChatApi`). |

Token lifecycle: cached for ~2h with 5min refresh margin (`PolyAuthorization.kt:48-49,67-97`).
Client will call `POST /account/login` again on expiry.

### Error semantics
- `HttpResponseValidator` throws on any 4xx/5xx **for backend-host requests only**, except **401**
  which is deliberately left for the retry logic (`OxevyBundleClient.kt:136-150`).
- `bodyOrThrow()` rethrows non-2xx with the raw response body as the exception text
  (`network/http/utils.kt:53-63`). Bodies returned with errors matter:
  - Party errors: JSON `{"error": "...", "message": "..."}` (`ApiErrorBody`, `PartyModels.kt:299`).
  - Checkout 409 Conflict: plain-text message body ("You already own this item." fallback)
    (`BillingService.kt:39-54`).
  - 429: `Retry-After` header (seconds) is honored by the paging layer
    (`CursorPaging.kt:30-45`, `social/PagedList.kt:84,99,114`).
- `204 No Content` is meaningful for `GET /v1/party` (means "no party", `PartyApi.kt:65-68`).

### Pagination
Cursor pages use `CursorPage<T> = {"items": [...], "cursor": string|null}`
(`network/http/CursorPaging.kt:11-12`). Query: `limit` (default **50**, `PAGE_LIMIT`) and optional
`cursor` (`CursorPaging.kt:14,19-28`). Used by friends, friend requests, blocked list, groups.
Group messages use `before`/`limit` instead; global chat history also uses `before`/`limit`.

### Enum wire values used by the API
- `PlayerStatus`: `online`, `offline`, `unknown` (`SocialModels.kt:21-33`)
- `RelationshipKind`: `friend`, `best_friend`, `unknown` (`SocialModels.kt:7-19`)
- `GroupKind`: `dm`, `group`, `party`, `unknown` (`GroupModels.kt:7-20`)
- `CosmeticType`: `hat`, `glasses`, `backpack`, `cape`, `wings`, `shoulder`, `glove`, `boots`,
  `aura`, `pet`, `emote`, `unknown` (`CosmeticType.kt:6-19`)
- `BodySlot`: `hat`, `glasses`, `backpack`, `cape`, `wings`, `shoulder`, `left_hand`,
  `right_hand`, `boots`, `aura`, `pet`, `unknown` (`BodySlot.kt:6-19`)
- `PartyVoiceMode`: `party`, `proximity`, `unknown` (`PartyModels.kt:7-19`)
- `PartyInvitePolicy`: `leader`, `members`, `unknown` (`PartyModels.kt:21-33`)
- `VoiceTransport`: `rtc`, `p2p`, `unknown` (`PartyModels.kt:35-47`)
- `LocationKind`: `menu`, `singleplayer`, `server`, `hosted_world`, `unknown` (`PartyModels.kt:49-63`)
- `PartyLeftReason`: `left`, `kicked`, `disbanded`, `expired`, `unknown` (`PartyModels.kt:65-79`)
- `PartyInviteStatus`: `pending`, `accepted`, `declined`, `cancelled`, `expired`, `unknown` (`PartyModels.kt:81-96`)
- `SceneKind`: `bundled`, `capture`, `unknown` (`PartyModels.kt:115-127`)
- `PlayDestinationKind`: `server`, `world`, `unknown` (`PartyModels.kt:145-157`)
- `PlayResponse`: `joining`, `cancelled`, `busy`, `incompatible`, `joined`, `failed`, `unknown` (`PartyModels.kt:159-175`)
- `PlayReason`: `version`, `unreachable`, `mods`, `full`, `kicked`, `other`, `unknown` (`PartyModels.kt:177-193`)
- `PlayEndReason`: `replaced`, `expired`, `leader_left`, `cancelled`, `unknown` (`PartyModels.kt:195-209`)
- `HostedJoinResult`: `allowed`, `denied`, `expired`, `cancelled`, `unknown` (`PartyModels.kt:301-315`)
- `TransactionProvider`: `stripe`, `paynow`, `ingame`, `admin_grant`, `unknown` (`Transaction.kt:7-21`)
- `TransactionStatus`: `pending`, `completed`, `failed`, `refunded`, `partially_refunded`,
  `chargeback`, `unknown` (`Transaction.kt:23-39`)

---

## 1. Account / authentication

### 1.1 `POST /account/login`
- **Auth:** Minecraft **session** token (Mojang `joinServer`), no bearer.
- **Query:** `server_id` (random 32-letter string), `username` (player name), `client_version`,
  `minecraft_version`, `loader` (`fabric`), `os`, `os_version`, `java_version`.
  On `LOCAL` backend **only**, also `player` = profile UUID. (`PolyAuthorization.kt:189-204`)
- **Before request:** client calls Mojang `joinServer(profileId, accessToken, serverId)` unless
  backend is `LOCAL` (`PolyAuthorization.kt:141-157,242-256`). A Mojang rejection is fatal until a
  new session exists.
- **Response:** `{"token": "<oxevybundle bearer token>"}` (`AuthResponse`, `responses/AuthResponse.kt:5-6`).
- **Feature:** global sign-in / token acquisition. Refreshed on 401 and ~2h expiry.

### 1.2 `PUT /account/mods`
- **Auth:** Bearer (direct `bearerAuth`, no automatic 401 retry).
- **Body:** `{"mods": {"<mod id>": "<version>", ...}}` (only top-level path mods, `ModsReport`,
  `PolyAuthorization.kt:214-229`). Sent once per sign-in.
- **Response:** ignored (any 2xx).
- **Feature:** installed-mod inventory reporting.

### 1.3 `POST /account/link-puid`
- **Auth:** Bearer.
- **Body:** `{"product_user_id": "<EOS PUID>"}` (`LinkPuidRequest`, `AccountApi.kt:22-32`).
- **Response:** no body.
- **Feature:** link EOS product user id to the account.

### 1.4 `GET /account/status`
- **Auth:** Bearer.
- **Response:** `{"status": "<online|offline|unknown>"}` (`PlayerStatusBody`, `AccountApi.kt:34-35`).
- **Feature:** player status setting.

### 1.5 `PUT /account/status`
- **Auth:** Bearer.
- **Body:** `{"status": "<online|offline|unknown>"}` (`AccountApi.kt:37-43`).
- **Response:** any 2xx.
- **Feature:** player status setting.

### 1.6 `GET /account/links`
- **Auth:** Bearer.
- **Response:** array of
  `{"provider": string, "provider_user_id": string, "username": string|null, "linked_at": string}`
  (`LinkedAccountInfo`, `SocialModels.kt:38-44`; call `AccountApi.kt:45-46`).
- **Feature:** account linking UI.

### 1.7 `POST /account/links/discord`
- **Auth:** Bearer.
- **Body:** none.
- **Response:** `{"url": "<OAuth URL>"}` (`StartLinkResponse`, `AccountApi.kt:48-49`).
- **Feature:** start Discord account link.

### 1.8 `DELETE /account/links/{provider}`
- **Auth:** Bearer.
- **Response:** no body; **404 is treated as success** (`AccountApi.kt:51-57`).
- **Feature:** unlink a provider.

### 1.9 `GET /.well-known/jwks.json`
- **Auth:** None. Issuer is the backend base URL (`party/VoicePassVerifier.kt:41,75-77`).
- **Response:** `{"keys": [{"kid": string?, "kty": "RSA", "n": string, "e": string}]}`
  (`Jwk`/`Jwks`, `VoicePassVerifier.kt:29-33,78-83`). `n`/`e` are base64url BigInteger.
- **Feature:** verify signed party voice passes (RS256, `aud = "oxevybundle-party-voice"`,
  `iss = backend base URL`, claims `party`, `puid`, `exp`, `kid`; `VoicePassVerifier.kt:26,43-66`).

### 1.10 `POST /oidc/authorize`
- **Auth:** Bearer.
- **Body:** `{"client_id": string, "redirect_uri": string, "code_challenge": string,
  "code_challenge_method": "S256"}` (`OidcAuthorizeRequest`, `OidcApi.kt:16-20`,
  `responses/OidcModels.kt:6-12`).
- **Response:** `{"code": string}` (`OidcAuthorizeResponse`, `OidcModels.kt:14-17`).
- **Feature:** third-party OIDC authorization code flow.

### 1.11 `POST /oidc/token`
- **Auth:** None.
- **Body:** `{"grant_type": "authorization_code", "code": string, "client_id": string,
  "redirect_uri": string, "code_verifier": string}` (`OidcTokenRequest`, `OidcApi.kt:22-27`,
  `OidcModels.kt:19-26`).
- **Response:** `{"access_token": string}` (`OidcTokenResponse`, `OidcModels.kt:28-31`).
- **Feature:** OIDC code exchange.

---

## 2. Social — friends, blocking, groups, chat

### 2.1 Friends / blocks

| Method & path | Auth | Request | Response | Source | Feature |
|---|---|---|---|---|---|
| `GET /v1/social/friends` | Bearer | `limit=50`, `cursor?` | `CursorPage<Friend>` | `SocialApi.kt:11-12` | Friends list |
| `DELETE /social/friends/{player}` | Bearer | — | no body | `SocialApi.kt:14-17` | Remove friend |
| `GET /v1/social/requests/incoming` | Bearer | `limit=50`, `cursor?` | `CursorPage<FriendRequest>` | `SocialApi.kt:19-20` | Incoming requests |
| `GET /v1/social/requests/outgoing` | Bearer | `limit=50`, `cursor?` | `CursorPage<FriendRequest>` | `SocialApi.kt:22-23` | Outgoing requests |
| `POST /social/requests/{player}` | Bearer | — | `FriendRequest` or `null` (JSON `null` accepted) | `SocialApi.kt:25-26` | Send friend request |
| `POST /social/requests/{id}/accept` | Bearer | — | no body | `SocialApi.kt:28-31` | Accept request |
| `POST /social/requests/{id}/decline` | Bearer | — | no body | `SocialApi.kt:33-36` | Decline request |
| `DELETE /social/requests/{id}` | Bearer | — | no body | `SocialApi.kt:38-41` | Cancel request |
| `GET /v1/social/blocked` | Bearer | `limit=50`, `cursor?` | `CursorPage<BlockedPlayer>` | `SocialApi.kt:43-44` | Blocked list |
| `POST /social/blocked/{player}` | Bearer | — | no body | `SocialApi.kt:46-49` | Block player |
| `DELETE /social/blocked/{player}` | Bearer | — | no body | `SocialApi.kt:51-54` | Unblock player |

Models (`responses/SocialModels.kt:49-69`):
- `Friend = {"player": string, "kind": RelationshipKind, "since": string, "online": bool=false,
  "status": PlayerStatus="unknown"}`
- `FriendRequest = {"id": int, "player": string, "created_at": string}`
- `BlockedPlayer = {"player": string, "since": string}`

### 2.2 Groups / direct messages
All group endpoints are Bearer. Those marked **act-as** also send `x-oxevybundle-act-as`.

| Method & path | act-as | Request | Response | Source |
|---|---|---|---|---|
| `GET /v1/groups` | yes | `limit=50`, `cursor?` | `CursorPage<GroupSummary>` | `GroupsApi.kt:18-19` |
| `GET /groups/delegations` | no | — | `[string]` (owner UUIDs) | `GroupsApi.kt:21-22` |
| `POST /groups/dm/{player}` | no | — | `GroupSummary` | `GroupsApi.kt:24-25` |
| `POST /groups` | no | `{"name": string, "members": [string]}` | `GroupSummary` | `GroupsApi.kt:27-31` |
| `POST /groups/{groupId}/members/{player}` | no | — | no body | `GroupsApi.kt:33-36` |
| `DELETE /groups/{groupId}/members/{player}` | no | — | no body | `GroupsApi.kt:38-41` |
| `GET /groups/{groupId}/messages` | yes | `before?: long`, `limit?: long` | `[GroupMessage]` | `GroupsApi.kt:43-48` |
| `POST /groups/{groupId}/messages` | yes | `{"content": string, "idempotency_key": string?}` | `GroupMessage` | `GroupsApi.kt:50-55` |
| `PATCH /groups/{groupId}/messages/{messageId}` | yes | `{"content": string}` | `GroupMessage` | `GroupsApi.kt:57-62` |
| `DELETE /groups/{groupId}/messages/{messageId}` | yes | — | no body | `GroupsApi.kt:64-67` |
| `POST /groups/{groupId}/read/{messageId}` | yes | — | no body | `GroupsApi.kt:69-72` |
| `POST /groups/{groupId}/claim` | yes | — | `GroupSummary` | `GroupsApi.kt:74-75` |

Models (`responses/GroupModels.kt:22-72`):
- `GroupSummary = {"id": int, "kind": GroupKind, "name": string|null, "members": [string],
  "last_message": {"content": string, "sender": string, "sent_at": string}|null,
  "unread": bool=false, "special": bool=false}`
- `GroupMessage = {"id": long, "sender": string, "content": string, "sent_at": string,
  "edited_at": string|null, "session_invite": {"id": int, "session_id": string,
  "status": string}|null}` — session invite id is an **int** (REST) vs invite id in WS messages.

### 2.3 Global chat / special chat

| Method & path | Auth | Request | Response | Source |
|---|---|---|---|---|
| `GET /chat/global` | Bearer | `before?: long`, `limit?: long` | `[GlobalChatMessage]` | `GlobalChatApi.kt:13-17` |
| `POST /chat/global` | Bearer | `{"content": string}` | `GlobalChatMessage` | `GlobalChatApi.kt:19-23` |
| `GET /special-chat` | Bearer + act-as | — | `SpecialChatStatus` | `SpecialChatApi.kt:9-10` |

- `GlobalChatMessage = {"id": long, "sender": string, "content": string, "sent_at": string}`
  (`GlobalChatModels.kt:6-12`).
- `SpecialChatStatus = {"group_id": int|null, "cooldown_until": string|null,
  "is_special_chat_target": bool=false}` (`SpecialChatModels.kt:6-11`).

### 2.4 Player lookup

| Method & path | Auth | Request | Response | Source |
|---|---|---|---|---|
| `POST /players/resolve` | Bearer | `{"ids": [string]}` | `{"players": [{"id": string, "username": string}]}` | `PlayersApi.kt:15-19` |
| `GET /players/by-username/{username}` | Bearer | — | `{"id": string, "username": string}`; **404 → null** | `PlayersApi.kt:21-30` |

Models: `responses/PlayerModels.kt:5-25`.

---

## 3. Party

All endpoints below are Bearer and based at `/v1/party` (`PartyApi.kt:34`). Error body is
`{"error": string, "message": string?}` → `PartyApiException(status, code, message)`
(`PartyApi.kt:31-52`).

| Method & path | Request body | Response | Source |
|---|---|---|---|
| `GET /v1/party` | — | `Party` **or 204 No Content** | `PartyApi.kt:65-68` |
| `POST /v1/party` | `{"voice_mode"?: PartyVoiceMode, "invite_policy"?: PartyInvitePolicy}` | `Party` | `PartyApi.kt:70-71` |
| `PUT /v1/party/settings` | same as above | `Party` | `PartyApi.kt:73-74` |
| `POST /v1/party/leave` | — | no body | `PartyApi.kt:76` |
| `DELETE /v1/party` | — | no body | `PartyApi.kt:78` |
| `POST /v1/party/leader` | `{"player": string}` | `Party` | `PartyApi.kt:80-81` |
| `DELETE /v1/party/members/{player}` | — | no body | `PartyApi.kt:83` |
| `PUT /v1/party/members/{player}/voice` | `{"hard_muted": bool}` | no body | `PartyApi.kt:85-86` |
| `POST /v1/party/invites` | `{"player": string}` | `PartyInvite` | `PartyApi.kt:88-89` |
| `GET /v1/party/invites/incoming` | — | `[PartyInvite]` | `PartyApi.kt:91` |
| `GET /v1/party/invites/outgoing` | — | `[PartyInvite]` | `PartyApi.kt:93` |
| `POST /v1/party/invites/{id}/accept` | `{"leave_current": bool=false}` | `Party` | `PartyApi.kt:95-96` |
| `POST /v1/party/invites/{id}/decline` | — | no body | `PartyApi.kt:98` |
| `DELETE /v1/party/invites/{id}` | — | no body | `PartyApi.kt:100` |
| `POST /v1/party/voice/token` | — | `VoiceToken` | `PartyApi.kt:102` |
| `POST /v1/party/voice/pass` | — | `VoicePass` | `PartyApi.kt:104` |
| `POST /v1/party/sessions/{sessionId}/invite` | — | `[SessionInvite]` | `PartyApi.kt:106` |
| `POST /v1/party/sessions/{sessionId}/join-requests` | — | `HostedJoinRequest` | `PartyApi.kt:108` |
| `POST /v1/party/join-requests/{requestId}/allow` | — | no body | `PartyApi.kt:110` |
| `POST /v1/party/join-requests/{requestId}/deny` | — | no body | `PartyApi.kt:112` |

Models (`responses/PartyModels.kt:98-324`):
- `Party = {"id": string, "leader": string, "created_at": string|null,
  "settings": {"voice_mode": PartyVoiceMode, "invite_policy": PartyInvitePolicy},
  "chat_group_id": int|null,
  "voice": {"room_name": string|null, "transport": VoiceTransport, "rtc_available": bool},
  "members": [PartyMember]}` (`PartyModels.kt:211-255`)
- `PartyMember = {"player": string, "joined_at": string|null, "online": bool,
  "eos_product_user_id": string|null, "voice_hard_muted": bool, "state": MemberState|null}`
  (`PartyModels.kt:234-242`)
- `MemberState = {"location": {"kind": LocationKind, "key": string|null, "display": string|null},
  "voice": {"in_voice": bool, "muted": bool, "deafened": bool, "mic_blocked": bool,
  "capabilities": [VoiceTransport], "transport": VoiceTransport|null},
  "scene": {"kind": SceneKind, "id": string, "fallback": string, "clock": int,
  "mc_version": string}|null}` (`PartyModels.kt:98-143`)
- `PartyInvite = {"id": string, "party_id": string, "sender": string, "recipient": string,
  "status": PartyInviteStatus, "created_at": string|null, "expires_at": string|null,
  "party_size": int=1}` (`PartyModels.kt:257-267`)
- `VoiceToken = {"room_name": string, "client_base_url": string, "participant_token": string,
  "issued_at": string|null}` (`PartyModels.kt:269-275`) — used for LiveKit RTC voice.
- `VoicePass = {"pass": "<RS256 JWT>", "expires_at": string}` (`PartyModels.kt:277-281`) — verified
  against `/.well-known/jwks.json` (§1.9).
- `HostedJoinRequest = {"id": string, "session_id": string, "host": string, "player": string,
  "expires_at": string}` (`PartyModels.kt:317-324`).

---

## 4. Sessions / hosted worlds

All Bearer. `SessionsApi.kt`.

| Method & path | Request body | Response | Source |
|---|---|---|---|
| `POST /sessions` | `{"eos_session_id": string?, "minecraft_version": string, "loader": "fabric"}` | `SessionResponse` | `SessionsApi.kt:16-20` |
| `PATCH /sessions/{sessionId}` | `{"eos_session_id": string}` | `SessionResponse` | `SessionsApi.kt:22-26` |
| `DELETE /sessions/{sessionId}` | — | no body | `SessionsApi.kt:28-31` |
| `POST /sessions/{sessionId}/invites/{player}` | — | `SessionInvite` | `SessionsApi.kt:33-34` |
| `GET /sessions/invites/incoming` | — | `[SessionInvite]` | `SessionsApi.kt:36-37` |
| `POST /sessions/invites/{inviteId}/accept` | — | no body | `SessionsApi.kt:39-42` |
| `POST /sessions/invites/{inviteId}/decline` | — | no body | `SessionsApi.kt:44-47` |

- `SessionResponse = {"id": string, "eos_session_id": string|null, "expires_at": string}`
  (`SessionModels.kt:18-23`).
- `SessionInvite = {"id": int, "session_id": string, "sender": string,
  "eos_product_user_id": string|null, "eos_session_id": string|null, "created_at": string,
  "status": string="pending", "minecraft_version": string|null, "loader": string|null}`
  (`SessionModels.kt:25-36`).
- **Routing note:** `GET /sessions/invites/incoming` is a static path that must not be captured by
  `PATCH/DELETE /sessions/{sessionId}`.

---

## 5. Cosmetics / store / billing

### 5.1 Catalog & player locker

| Method & path | Auth | Request | Response | Source |
|---|---|---|---|---|
| `GET /cosmetics` | None | — | `CosmeticList` | `CosmeticCatalog.kt:102-106` |
| `GET /cosmetics/player` | Bearer | — | `PlayerCosmetics` | `CosmeticCatalog.kt:174-178` |
| `PUT /cosmetics/player` | Bearer | `{"equipped": {<BodySlot>: int\|null}}` | no body | `CosmeticCatalog.kt:229-237` |

- `CosmeticList = {"cosmetics": [CosmeticGroupResponse]}` (`responses/CosmeticList.kt:6`).
- `CosmeticGroupResponse = {"id": int, "type": CosmeticType, "name": string,
  "allowed_slots": [BodySlot], "variants": [CosmeticVariant]}` (`CosmeticGroupResponse.kt:18-25`).
- `CosmeticVariant = {"id": int, "name": string, "model": string|null,
  "allowed_slots": [BodySlot], "url": string|null, "hash": string, "cover_url": string|null}`
  (`CosmeticGroupResponse.kt:6-16`). `model` is `slim`/`wide` or null.
- `PlayerCosmetics = {"cosmetics": [CosmeticGroupResponse], "emotes": [EmoteDefinition],
  "equipped": {BodySlot: int}, "particle_color": int|null}` (`PlayerCosmetics.kt:6-12`).
- `EmoteDefinition = {"id": int, "name": string, "url": string|null, "hash": string}`
  (`CosmeticDefinition.kt:33-39`).
- PUT body model `SetEquippedCosmeticsRequest = {"equipped": {BodySlot: int|null}}`
  (`SetActiveCosmeticsRequest.kt:5-8`). `null` unequips a slot.

### 5.2 Store search & view (public)

| Method & path | Auth | Query | Response | Source |
|---|---|---|---|---|
| `GET /cosmetics/search` | None | `page` (≥1), `nb` (1..100), `sort` (`newest`\|`oldest`\|`ascending`\|`descending`\|`popularity`), `text?`, `types?` (comma list of CosmeticType wire names), `tags?` (comma list), `collection?` (int) | `CosmeticSearchResponse` | `CosmeticStore.kt:24-51` |
| `GET /cosmetics/view/{id}` | None | — | `CosmeticStoreView` | `CosmeticStore.kt:82-84` |
| `GET /bundles/search` | None | `page` (≥1), `nb` (1..100), `text?` | `BundleSearchResponse` | `BundleCatalog.kt:21-31` |
| `GET /bundles/view/{id}` | None | — | `BundleViewResponse` | `BundleCatalog.kt:33-35` |

- `CosmeticSearchResponse = {"results": [CosmeticStoreInfo], "pagination": Pagination}`
  (`CosmeticStore.kt:66-70`).
- `CosmeticStoreInfo = {"id": int, "name": string, "description": string|null,
  "collection": int|null, "type": CosmeticType, "base_price": float|null,
  "sale": SaleInfo|null, "asset_id": int|null, "cover_asset_id": int|null,
  "preview_url": string|null, "created_at": string, "tags": CosmeticTags,
  "variants": [StoreVariant]|null}` (`CosmeticStore.kt:35-64`).
- `CosmeticStoreView` = same fields plus `store_product_id`: string|null (`CosmeticStore.kt:72-95`).
- `SaleInfo = {"price": float, "discount": float, "percent": int, "name": string,
  "ends_at": string|null}` (`CosmeticStore.kt:6-13`).
- `CosmeticTags = {"colors": [string], "custom": [string], "category": [string]}` (`CosmeticStore.kt:15-22`).
- `StoreVariant = {"id": int, "variant_name": string|null, "model_variant": string|null,
  "variant_order": int, "asset_id": int|null, "cover_asset_id": int|null,
  "preview_url": string|null}` (`CosmeticStore.kt:24-33`).
- `Pagination = {"count": long, "page": long, "total_items": long, "total_pages": long}`
  (`Bundle.kt:28-34`).
- `BundleInfo = {"id": int, "name": string, "description": string|null, "created_at": string,
  "asset_id": int|null, "base_price": float|null, "sale": SaleInfo|null,
  "store_product_id": string|null}` (`Bundle.kt:6-26`).
- `BundleSearchResponse = {"bundles": [BundleInfo], "pagination": Pagination}` (`Bundle.kt:36-40`).
- `BundleViewResponse = {"bundle": BundleInfo, "cosmetics": [int], "emotes": [int]}` (`Bundle.kt:42-47`).

### 5.3 Checkout & transactions

| Method & path | Auth | Request | Response | Source |
|---|---|---|---|---|
| `POST /v1/checkout/create` | Bearer | `{"player": "<UUID string>", "products": [string], "buyer": string?}` (`buyer` omitted by client) | `{"url": string, "completed": bool=false}`; **409 Conflict** body = message ("already owned") | `BillingService.kt:26-46`, `Checkout.kt:5-16` |
| `GET /transactions/player` | Bearer | — | `{"transactions": [TransactionInfo]}` | `BillingService.kt:67-71` |

- `TransactionInfo = {"id": int, "provider": TransactionProvider, "status": TransactionStatus,
  "amount_minor": long|null, "currency": string|null, "buyer": string|null,
  "discount_rate": int|null}` (`Transaction.kt:41-52`).

---

## 6. Outfits & skins (cosmetic sub-feature)

All use `OutfitApi.send` = Bearer with optional JSON body (`cosmetics/outfits/OutfitApi.kt:23-38`).
These are on the same backend base URL; note they are **unversioned** paths (`/outfits`, `/skins`).

| Method & path | Request body | Response | Source |
|---|---|---|---|
| `POST /outfits` | `{"skin_id": int?, "mojang_cape_id": string?, "particle_color": int?}` (nulls included) | `OutfitResponse` | `OutfitLibrary.kt:76-116` |
| `GET /outfits` | — | `OutfitListResponse` | `OutfitLibrary.kt:236` |
| `PATCH /outfits/{id}` | partial JSON: `name`, `favorite`, `mojang_cape_id`, `skin_id`, `blank`, singular or combined | `OutfitResponse` | `OutfitLibrary.kt:132-139,174,215-217,334-337` |
| `DELETE /outfits/{id}` | — | no body | `OutfitLibrary.kt:141-143` |
| `POST /outfits/{id}/apply` | — | `ApplyOutfitResponse` | `OutfitLibrary.kt:267` |
| `POST /skins` | `{"texture_hash": string, "model": "classic"\|"slim", "name": string?}` | `SkinResponse` | `SkinLibrary.kt:398-417` |
| `GET /skins` | — | `SkinListResponse` | `SkinLibrary.kt:435-441` |
| `PATCH /skins/{id}` | partial JSON: `name`, `favorite`, `model` | `SkinResponse` | `SkinLibrary.kt:215-224,452-454` |
| `DELETE /skins/{id}` | — | no body | `SkinLibrary.kt:241-243` |

Models (`cosmetics/outfits/OutfitModels.kt:49-115`):
- `SkinResponse = {"id": int, "name": string, "model": string, "url": string, "hash": string,
  "favorite": bool=false, "created_at": string}`
- `OutfitResponse = {"id": int, "name": string, "favorite": bool, "skin_id": int|null,
  "mojang_cape_id": string|null, "particle_color": int|null, "blank": bool,
  "equipped": {BodySlot: int}, "created_at": string, "updated_at": string}`
- `OutfitListResponse = {"outfits": [OutfitResponse], "active_outfit_id": int|null, "limit": int}`
- `SkinListResponse = {"skins": [SkinResponse], "limit": int}`
- `ApplyOutfitResponse = {"outfit": OutfitResponse, "skin": SkinResponse|null, "adopted": bool}`

Status codes interpreted by the client (`OutfitApi.kt:40-55`): 400 (bad request, body text shown),
401/403 (sign-in), 404 (not found), 409 (library full / conflict), 429 (rate limited), 5xx (server
error). Library limit constant is 128 (`OutfitModels.kt:117`).

---

## 7. Asset downloads

| Method & path | Auth | Response | Source | Feature |
|---|---|---|---|---|
| `GET /asset/{assetId}` | None | Raw image bytes (decoded by `PolyBitmap`) | `gui/CoverImageCache.kt:42-57` | Store cover thumbnails |
| `<def.url>` (absolute URL returned in catalog) | None | `.zip` bedrock model / emote / pet bundle, max size per type | `CosmeticAssetCache.kt:266-302`; `network/http/utils.kt:23-32` | Cosmetic + emote asset loading |

Cosmetic asset URLs are supplied by the backend (`CosmeticVariant.url`, `EmoteDefinition.url`) and
may point at a CDN rather than the backend host; the Worker only needs to serve them if those URLs
are on its own origin. Cover assets can also be referenced by integer `asset_id`, resolved via
`GET /asset/{assetId}`.

---

## 8. WebSocket protocol

### 8.1 Connection
- Path: `<apiUrl with http→ws, trailing / removed>/websocket` (`network/websocket/PolyConnection.kt:228-238`).
  - Production: `wss://plus.polyfrost.org/websocket`; Staging: `wss://plus-staging.polyfrost.org/websocket`;
    Local dev: `ws://localhost:8080/websocket`.
- Upgrade: standard HTTP 101, with `Authorization: Bearer <token>` header (same token as REST;
  obtained via `POST /account/login`) (`PolyConnection.kt:232-237`). Ktor webSocket plugin
  installed with **15s ping interval** (`OxevyBundleClient.kt:130-132`); client sets 60s socket timeout.
- 401 at handshake triggers token refresh and reconnect; 5xx/network failures are retried with
  backoff (`PolyConnection.kt:163-224,278-299`). Handshake must return **101**.
- Frames: **text** frames containing JSON objects with a `"type"` discriminator matching the
  `@SerialName` below. Outgoing packets are encoded with `encodeToString(ServerboundPacket.serializer(), this)`
  (`PolyConnection.kt:359-361`); incoming decoded with `decodeFromString<ClientboundPacket>`
  (`PolyConnection.kt:326-336`). Unknown `type` values are ignored gracefully; use a stable string
  discriminator and tolerate extra fields (`Json.ignoreUnknownKeys = true`).
- On connect the client sends `GetActiveCosmetics([self UUID])` (`OxevyBundleClient.kt:225`), then
  `SubscribePlayers` in chunks as needed (`CosmeticSync.kt:500,515,537`).

### 8.2 Serverbound packets (client → Worker) — `ServerboundPacket.kt:14-101`
All wrapped as `{"type": "<name>", ...fields}`.

| `type` | Fields | Feature / source |
|---|---|---|
| `GetActiveCosmetics` | `players: [string]` | Cosmetics (`OxevyBundleClient.kt:225`) |
| `SubscribePlayers` | `players: [string]`, `request_id?: long` | Cosmetics (`CosmeticSync.kt:500`) |
| `UnsubscribePlayers` | `players: [string]` | Cosmetics (`CosmeticSync.kt:537,549`) |
| `SetEquippedCosmetic` | `slot: BodySlot`, `cosmetic_id: int\|null` | Cosmetics (`CosmeticService.kt:129`) |
| `SetParticleColor` | `color: int\|null` | Cosmetics (`ParticleCommands.kt:56,77`) |
| `PlayEmote` | `emote_id: int` | Emotes (`CosmeticService.kt:97`) |
| `StopEmote` | *(none)* | Emotes (`CosmeticService.kt:37,102`) |
| `SetPartyState` | `state: MemberState` (see §3) | Party presence (`PartyPresence.kt:50`) |
| `StartPlayTogether` | `destination: PlayDestination` (see below) | Play together (`PlayTogether.kt:122`) |
| `CancelPlayTogether` | `id: string` | Play together (`PlayTogether.kt:185`) |
| `PlayTogetherResponse` | `id: string`, `response: PlayResponse`, `reason?: PlayReason` | Play together (`PlayTogether.kt:202`) |
| `SendPing` | `id: string`, `server: string`, `dimension: string`, `x: double`, `y: double`, `z: double`, `kind: PingKind`, `target?: PingTarget`, `label?: string` | Party pings (`PartyPings.kt:82`) |
| `ClearPing` | `id: string` | Party pings (`PartyPings.kt:107`) |
| `ReplyPing` | `id: string`, `owner: string`, `reply: PingReply` | Party pings (`PartyPings.kt:126`) |

### 8.3 Clientbound packets (Worker → client) — `ClientboundPacket.kt:21-287`
`@SerialName` values are the `type` strings. `request_id` fields correlate to
`SubscribePlayers.request_id`.

| `type` | Fields | Consumed by |
|---|---|---|
| `Error` | `error_code: string`, `message: string`, `request_id?: long` | `CosmeticSync.kt:515`, `PartyPings.kt:150`, `PolyConnection.kt:329` |
| `CosmeticsInfo` | `cosmetics: {[category: string]: [int]}` | `CosmeticSync.kt:243` |
| `SubscriptionSnapshot` | `equipped: {[player]: {BodySlot: int}}`, `active_emotes: {[player]: int}`, `particle_colors?: {[player]: int}`, `users?: [string]`, `rejected?: [string]`, `request_id?: long` | `CosmeticSync.kt:251` |
| `PlayerPresence` | `player: string`, `online: bool`, `status?: PlayerStatus` | `FriendsRepository.kt:63`, `CosmeticSync.kt:132` |
| `PlayerCosmeticEquipped` | `player: string`, `slot: BodySlot`, `cosmetic_id: int\|null` | `CosmeticSync.kt:276` |
| `PlayerParticleColorChanged` | `player: string`, `color: int\|null` | `CosmeticSync.kt:293` |
| `PlayerEmoteStarted` | `player: string`, `emote_id: int` | `CosmeticSync.kt:138` |
| `PlayerEmoteStopped` | `player: string` | `CosmeticSync.kt:139` |
| `OwnershipUpdated` | `player: string`, `cosmetic_ids: [int]`, `emote_ids: [int]` | `CosmeticSync.kt:302` |
| `EmotePlay` | `player: string`, `emote_id: int`, `start_time: long` | `CosmeticSync.kt:140` |
| `EmoteStop` | `player: string` | `CosmeticSync.kt:141` |
| `FriendRequestReceived` | `request_id: int`, `sender: string` | `FriendsRepository.kt:57` |
| `FriendRequestUpdated` | `request_id: int`, `status: string` | `FriendsRepository.kt:61` |
| `FriendRemoved` | `player: string` | `FriendsRepository.kt:62` |
| `GroupMessageReceived` | `group_id: int`, `message_id: long`, `sender: string`, `content: string`, `session_invite_id?: int`, `session_invite_status?: string` | `GroupsRepository.kt:76,344` |
| `GroupMessageEdited` | `group_id: int`, `message_id: long`, `content: string`, `session_invite_status?: string` | `GroupsRepository.kt:377` |
| `GroupMessageDeleted` | `group_id: int`, `message_id: long` | `GroupsRepository.kt:393` |
| `GlobalChatMessageReceived` | `message_id: long`, `sender: string`, `content: string` | `GlobalChatRepository.kt:25` |
| `SessionInviteReceived` | `invite_id: int`, `session_id: string`, `sender: string` | `SessionsRepository.kt:32`, `PlayTogether.kt:95` |
| `SessionInviteUpdated` | `invite_id: int`, `status: string` | `SessionsRepository.kt:36` |
| `PartyUpdated` | `party: Party` | `PartyRepository.kt:70` |
| `PartyMemberStateChanged` | `party_id: string`, `player: string`, `state: MemberState` | `PartyRepository.kt:71` |
| `PartyLeft` | `party_id: string`, `reason: PartyLeftReason` | `PartyRepository.kt:72` |
| `PartyInviteReceived` | `invite: PartyInvite` | `PartyRepository.kt:73` |
| `PartyInviteUpdated` | `invite_id: string`, `status: PartyInviteStatus` | `PartyRepository.kt:74` |
| `PlayTogetherStarted` | `id: string`, `party_id: string`, `leader: string`, `destination: PlayDestination`, `starts_at: string`, `session_id?: string` | `PlayTogether.kt:92,205` |
| `PlayTogetherUpdated` | `id: string`, `player: string`, `response: PlayResponse`, `reason?: PlayReason`, `session_id?: string` | `PlayTogether.kt:93,329` |
| `PlayTogetherEnded` | `id: string`, `reason: PlayEndReason` | `PlayTogether.kt:94` |
| `HostedJoinRequested` | `request_id: string`, `session_id: string`, `player: string`, `expires_at: string` | `HostJoinRequests.kt:38` |
| `HostedJoinRequestSent` | `request_id: string`, `session_id: string`, `host: string`, `expires_at: string` | `LeaderFollow.kt:98` |
| `HostedJoinResolved` | `request_id: string`, `session_id: string`, `result: HostedJoinResult`, `invite_id?: int` | `HostJoinRequests.kt:39`, `LeaderFollow.kt:99` |
| `PartyPing` | `from: string`, `sent_at: long`, `id: string`, `server: string`, `dimension: string`, `x: double`, `y: double`, `z: double`, `kind: PingKind`, `target?: PingTarget`, `label?: string` | `PartyPings.kt:143,157` |
| `PartyPingCleared` | `id: string`, `from: string` | `PartyPings.kt:144,184` |
| `PartyPingReply` | `id: string`, `owner: string`, `from: string`, `reply: PingReply`, `sent_at: long` | `PartyPings.kt:145,191` |

Supporting WS models:
- `PlayDestination = {"kind": PlayDestinationKind, "address": string|null, "name": string,
  "mc_version": string|null, "loader": string|null, "mods": [string]}` (`PartyModels.kt:211-219`).
- `PingKind`: `go`, `enemy`, `look`, `loot`, `danger` (`ping/PingModels.kt:6-13`).
- `PingReply`: `seen`, `coming`, `cant`, `none` (`PingModels.kt:23-29`).
- `PingTarget = {"type": "block"|"entity"|"player"|"item", "id": string|null,
  "entity": string|null, "entity_id": int|null}` (`PingModels.kt:15-21,37-43`).
- Client caps unknown packet types at 64 and ignores them with a warning
  (`PolyConnection.kt:51,55,340-348`).

---

## 9. Non-backend feeds (do **not** implement in the Worker)

These use different hosts and are deliberately excluded from the Worker scope. Listed because the
client groups them with its content features.

| Feature | Method / URL | Auth | Response / notes | Source |
|---|---|---|---|---|
| Featured servers | `GET https://data-v2.polyfrost.org/oxevybundle/servers.json` (overridable in dev via `oxevybundle.featuredServers.url`, or local file via `oxevybundle.featuredServers.file`) | None | JSON `{"schema_version": 1, "servers": [ServerWire]}` where `ServerWire = {"id", "name", "address", "outline_color" (style discriminator), "featured": CampaignWire|null}`; `CampaignWire = {"campaign_id", "starts_at", "ends_at", "title", "description", "cta_label", "image_url", "dismissible_in_main_menu", "dismissible_in_server_list"}` | `FeaturedServers.kt:27-29,306-319`; `FeaturedServerModels.kt:142-172,215-237` |
| News | `GET https://polyfrost.org/rss.xml` | None | RSS 2.0 XML `<item>` list → title, summary, link, pubDate, image; max 30 | `NewsFeed.kt:34-38,61-70,97-110` |
| Status | `GET https://status.polyfrost.org/index.json` | None | JSON `{"data":{"attributes":{"aggregate_state","announcement"}},"included":[{"type":"status_page_resource","attributes":{"public_name","status"}}]}`; states `operational`/`maintenance`; polls every 5min | `StatusPage.kt:73-81,111-126`; models `StatusPage.kt:22-49` |
| Legal / consent | `GET https://data-v2.polyfrost.org/oxevybundle/tos.json` | None | JSON LegalDocument `{"version":int, "privacy_version"?:int, "updated_at"?:string, "terms":string, "privacy"?:string, "terms_url"?:string, "privacy_url"?:string}`; cached to `oxevybundle/terms.json`; consent versions published locally | `LegalDocuments.kt:20-34,37-40,57-68` |
| Modpack changelog | `GET https://raw.githubusercontent.com/Polyfrost/DataStorageV2/main/data/oxevybundle/MODPACK_CHANGELOG.md` | None | Markdown text | `ModpackChangelog.kt:17,29` |
| Bad mods / data | `https://data-v2.polyfrost.org` + Modrinth `https://api.modrinth.com/v2` | None | JSON lists | `BadMods.kt:38-40,133,196-211`; `ModpackDiff.kt:76,119` |
| Microsoft / Xbox / Mojang login | `login.microsoftonline.com`, `user.auth.xboxlive.com`, `xsts.auth.xboxlive.com`, `api.minecraftservices.com`, `sessionserver.mojang.com` | OAuth/session | Handled by the launcher; not part of OxevyBundle backend | `MicrosoftAuth.kt:55-57,352-417`; `MojangSkinService.kt:52-53`; `MojangAuth.kt:11` |
| Sentry / crash reporting | `https://*.ingest.us.sentry.io/...` | DSN | External | `OxevyBundleSentry.kt:46` |
| Cosmetic model bundles | URLs from `CosmeticDefinition.url` / `EmoteDefinition.url` | None | `.zip` archives | `CosmeticAssetCache.kt:266-302` |
| Shared resource packs | Local placeholder HTTP bridge on `127.0.0.1` | None | Local-only | `PackHttpBridge.kt:32-40` |

---

## 10. Implementation checklist for the Worker

1. `POST /account/login` with Mojang session verification and bearer token issuance (must produce a
   token accepted by every Bearer route and by the WebSocket handshake).
2. All Bearer routes in §1–§6 with the exact snake_case/CamelCase wire shapes and enum values above;
   refresh-friendly 401 behavior (client auto-retries once).
3. Cursor paging with `limit`/`cursor` + `items`/`cursor`; honor `Retry-After` on 429.
4. Unversioned vs `/v1/` paths exactly as listed (e.g. `GET /v1/social/friends` but
   `DELETE /social/friends/{player}`; `POST /v1/checkout/create` but `GET /transactions/player`).
5. `x-oxevybundle-act-as` delegated identity on group and special-chat routes.
6. Public catalog/store/asset routes and JWKS for voice pass verification.
7. WebSocket `/websocket` upgrade with bearer auth, typed JSON text frames per §8, including
   `request_id` correlation for `SubscribePlayers` and `users`/`rejected` for cosmetic subscriptions.
8. Ignore unknown JSON fields/packet types; use string enums with `unknown` fallback so newer
   clients remain compatible.
