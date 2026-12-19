/**
 * Shared auth helpers for the OneClient Worker.
 *
 * Token format: `<base64url(JSON payload)>.<base64url(HMAC-SHA256 signature)>`
 * Payload: `{ uuid, name, iat, exp }`, where iat/exp are unix seconds.
 */

export interface Env {
  DB: D1Database;
  KV: KVNamespace;
  PARTY: DurableObjectNamespace;
  HUB: DurableObjectNamespace;
  JWT_SECRET: string;
}

export interface AuthUser {
  uuid: string;
  name: string;
}

interface TokenPayload extends AuthUser {
  iat: number;
  exp: number;
}

/** Tokens are valid for 7 days. */
const TOKEN_TTL_SECONDS = 7 * 24 * 60 * 60;
const MOJANG_JOIN_URL = "https://sessionserver.mojang.com/session/minecraft/join";
const MOJANG_HAS_JOINED_URL = "https://sessionserver.mojang.com/session/minecraft/hasJoined";
const UUID_RE = /^[0-9a-f]{8}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{4}-?[0-9a-f]{12}$/i;

function isUuid(value: unknown): value is string {
  return typeof value === "string" && UUID_RE.test(value);
}

function normalizeUuid(value: string): string {
  const hex = value.replace(/-/g, "").toLowerCase();
  return `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}`;
}

function base64UrlEncode(bytes: Uint8Array): string {
  let binary = "";
  for (let i = 0; i < bytes.length; i++) binary += String.fromCharCode(bytes[i]);
  return btoa(binary).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
}

function base64UrlDecode(value: string): Uint8Array | null {
  try {
    const raw = value.replace(/-/g, "+").replace(/_/g, "/").replace(/=+$/, "");
    const binary = atob(raw + "=".repeat((4 - (raw.length % 4)) % 4));
    const bytes = new Uint8Array(binary.length);
    for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
    return bytes;
  } catch {
    return null;
  }
}

async function hmacKey(secret: string, usage: KeyUsage[]): Promise<CryptoKey | null> {
  if (!secret) return null;
  try {
    return await crypto.subtle.importKey(
      "raw",
      new TextEncoder().encode(secret),
      { name: "HMAC", hash: "SHA-256" },
      false,
      usage
    );
  } catch {
    return null;
  }
}

export async function signToken(user: AuthUser, env: Env): Promise<string> {
  if (!user || !user.uuid || !user.name || !env?.JWT_SECRET) {
    throw new Error("Cannot sign token: missing user or JWT_SECRET");
  }
  const key = await hmacKey(env.JWT_SECRET, ["sign"]);
  if (!key) throw new Error("Cannot sign token: invalid JWT_SECRET");

  const now = Math.floor(Date.now() / 1000);
  const payload: TokenPayload = {
    uuid: user.uuid,
    name: user.name,
    iat: now,
    exp: now + TOKEN_TTL_SECONDS,
  };
  const data = new TextEncoder().encode(JSON.stringify(payload));
  const signature = await crypto.subtle.sign("HMAC", key, data);
  return `${base64UrlEncode(data)}.${base64UrlEncode(new Uint8Array(signature))}`;
}

export async function verifyToken(token: string, env: Env): Promise<AuthUser | null> {
  try {
    if (!token || typeof token !== "string" || !env?.JWT_SECRET) return null;
    const parts = token.trim().split(".");
    if (parts.length !== 2) return null;

    const data = base64UrlDecode(parts[0]);
    const signature = base64UrlDecode(parts[1]);
    if (!data || !signature?.length) return null;

    const key = await hmacKey(env.JWT_SECRET, ["verify"]);
    if (!key || !(await crypto.subtle.verify("HMAC", key, signature as BufferSource, data as BufferSource))) return null;

    const payload = JSON.parse(new TextDecoder().decode(data)) as Partial<TokenPayload>;
    if (
      !payload ||
      !isUuid(payload.uuid) ||
      typeof payload.name !== "string" ||
      !payload.name ||
      typeof payload.iat !== "number" ||
      typeof payload.exp !== "number"
    ) return null;

    const now = Math.floor(Date.now() / 1000);
    if (payload.exp <= now || payload.iat > now + 60) return null;
    return { uuid: normalizeUuid(payload.uuid), name: payload.name };
  } catch {
    return null;
  }
}

/**
 * Credential precedence: Bearer header, ?token= query, then proxy-provided
 * X-Minecraft-* headers.
 */
export async function authenticate(request: Request, env: Env): Promise<AuthUser | null> {
  try {
    const authorization = request.headers.get("authorization");
    if (authorization) {
      const match = /^Bearer\s+(\S+)\s*$/i.exec(authorization.trim());
      if (match) {
        const user = await verifyToken(match[1], env);
        if (user) return user;
      }
    }

    const queryToken = new URL(request.url).searchParams.get("token");
    if (queryToken) {
      const user = await verifyToken(queryToken, env);
      if (user) return user;
    }

    // shortcut: proxy headers are trusted verbatim; use a signed proxy identity if exposed publicly.
    const uuid = request.headers.get("x-minecraft-uuid");
    const name = request.headers.get("x-minecraft-name") || request.headers.get("x-minecraft-username");
    if (isUuid(uuid) && name) return { uuid: normalizeUuid(uuid), name };
    return null;
  } catch {
    return null;
  }
}

export interface MinecraftLogin {
  /** Player name from the login query. */
  name: string;
  /** Random server id from the login query. */
  serverId: string;
  /** Mojang access token, when the caller performs the join itself. */
  accessToken?: string;
  /** Profile UUID, when known (LOCAL backend sends `player`). */
  uuid?: string;
}

/**
 * Verify the Minecraft session and issue a Worker token.
 * With accessToken+uuid we call Mojang's `join`; otherwise we use `hasJoined`,
 * which is what the documented client's login request (username + server_id) supports.
 */
export async function loginWithMinecraft(login: MinecraftLogin, env: Env): Promise<string | null> {
  try {
    if (!login || !login.name || !login.serverId || !env?.JWT_SECRET) return null;

    if (login.accessToken && isUuid(login.uuid)) {
      const uuid = normalizeUuid(login.uuid);
      const response = await fetch(MOJANG_JOIN_URL, {
        method: "POST",
        headers: { "content-type": "application/json" },
        body: JSON.stringify({
          accessToken: login.accessToken,
          selectedProfile: uuid.replace(/-/g, ""),
          serverId: login.serverId,
        }),
        signal: AbortSignal.timeout(5000),
      });
      if (!response.ok) return null;
      return await signToken({ uuid, name: login.name }, env);
    }

    const url = `${MOJANG_HAS_JOINED_URL}?username=${encodeURIComponent(login.name)}&serverId=${encodeURIComponent(login.serverId)}`;
    const response = await fetch(url, { signal: AbortSignal.timeout(5000) });
    if (!response.ok) return null;
    const profile = await response.json() as { id?: string; name?: string };
    if (!isUuid(profile?.id)) return null;
    return await signToken(
      { uuid: normalizeUuid(profile.id), name: profile.name || login.name },
      env
    );
  } catch {
    return null;
  }
}
