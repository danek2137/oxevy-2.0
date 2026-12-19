import { authenticate, type AuthUser, type Env } from '../auth';

type Row = Record<string, any>;

const json = (body: unknown, status = 200): Response => Response.json(body as any, { status });
const unauthorized = (): Response => json({ error: 'unauthorized' }, 401);
const decode = (s: string): string => {
  try { return decodeURIComponent(s); } catch { return s; }
};

async function resolve(env: Env, request: Request): Promise<Response> {
  let body: Row = {};
  try { body = await request.json() as Row; } catch { /* empty body */ }
  const ids = Array.from(new Set(
    (Array.isArray(body.ids) ? body.ids : []).filter((id): id is string => typeof id === 'string' && !!id),
  ));
  if (!ids.length) return json({ players: [] });

  const placeholders = ids.map(() => '?').join(',');
  const res = await env.DB.prepare(`SELECT uuid,name FROM users WHERE uuid IN (${placeholders})`)
    .bind(...ids).all();
  return json({
    players: (res.results as Row[]).map((row) => ({ id: row.uuid, username: row.name })),
  });
}

async function byUsername(env: Env, rawName: string): Promise<Response> {
  const name = decode(rawName);
  const row = await env.DB.prepare('SELECT uuid,name FROM users WHERE name=? COLLATE NOCASE LIMIT 1')
    .bind(name).first<Row>();
  if (!row) return json({ error: 'not_found' }, 404); // client maps 404 -> null
  return json({ id: row.uuid, username: row.name });
}

export async function handle(
  request: Request,
  env: Env,
  ctx: ExecutionContext,
  path: string,
): Promise<Response | null> {
  const pathname = (path.startsWith('http') ? new URL(path).pathname : path.split('?')[0]).replace(/\/+$/, '');
  const p = pathname.replace(/^\/v1(?=\/|$)/, '') || '/';
  if (!/^\/players(\/|$)/.test(p)) return null;

  const user: AuthUser | null = await authenticate(request, env);
  if (!user) return unauthorized();

  const parts = p.split('/').filter(Boolean);
  const method = request.method.toUpperCase();

  if (method === 'POST' && parts.length === 2 && parts[1] === 'resolve') {
    return resolve(env, request);
  }
  if (method === 'GET' && parts.length === 3 && parts[1] === 'by-username') {
    return byUsername(env, parts[2]);
  }
  return json({ error: 'not_found' }, 404);
}
