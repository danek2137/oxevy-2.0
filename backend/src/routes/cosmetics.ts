import { authenticate, type Env } from '../auth';

const unauthorized = () => Response.json({ error: 'unauthorized' }, { status: 401 });
const iso = (ms: number) => new Date(ms).toISOString();
const LIMIT = 128;
// 1x1 transparent PNG used as a placeholder cover for the seeded catalogue.
const PNG = 'iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII=';
const ZIP = 'UEsDBBQAAAAIAHW6fF28s9cdRAAAAEQAAAAmAAAAYXNzZXRzL294ZXZ5L2Nvc21ldGljcy9wbGFjZWhvbGRlci5wbmfrDPBz5+WS4mJgYOD19HAJYmBgYARhDjYGBgZ50SOdDAwM3J4ujiEVt5JTEhgYGNgYmAwaL+gzMDAweLr6uaxzSmgCAFBLAQIUAxQAAAAIAHW6fF28s9cdRAAAAEQAAAAmAAAAAAAAAAAAAACAAQAAAABhc3NldHMvb3hldnkvY29zbWV0aWNzL3BsYWNlaG9sZGVyLnBuZ1BLBQYAAAAAAQABAFQAAACIAAAAAAA=';

async function jsonBody(request: Request): Promise<any> {
  try {
    return await request.json();
  } catch {
    return {};
  }
}

async function catalog<T>(env: Env, key: string): Promise<T> {
  return JSON.parse((await env.KV.get(key)) ?? 'null') as T;
}

async function collection<T>(env: Env, key: string): Promise<T[]> {
  return (await env.KV.get<T[]>(key, 'json')) ?? [];
}

async function store<T>(env: Env, key: string, value: T): Promise<void> {
  await env.KV.put(key, JSON.stringify(value));
}

function seedGroups(): any[] {
  const slots: Record<string, string[]> = {
    hat: ['hat'], glasses: ['glasses'], cape: ['cape'], backpack: ['backpack'],
  };
  return [
    { id: 1, type: 'hat', name: 'Poly Cap', allowed_slots: slots.hat, variants: [{ id: 101, name: 'Default', model: null, allowed_slots: slots.hat, url: 'https://assets.polyfrost.org/cosmetics/poly-cap.zip', hash: 'seed-hat', cover_url: null }] },
    { id: 2, type: 'glasses', name: 'Shades', allowed_slots: slots.glasses, variants: [{ id: 102, name: 'Black', model: null, allowed_slots: slots.glasses, url: 'https://assets.polyfrost.org/cosmetics/shades.zip', hash: 'seed-glasses', cover_url: null }] },
    { id: 3, type: 'cape', name: 'Star Cape', allowed_slots: slots.cape, variants: [{ id: 103, name: 'Default', model: null, allowed_slots: slots.cape, url: 'https://assets.polyfrost.org/cosmetics/star-cape.zip', hash: 'seed-cape', cover_url: null }] },
    { id: 4, type: 'backpack', name: 'Explorer Pack', allowed_slots: slots.backpack, variants: [{ id: 104, name: 'Default', model: null, allowed_slots: slots.backpack, url: 'https://assets.polyfrost.org/cosmetics/explorer-pack.zip', hash: 'seed-backpack', cover_url: null }] },
  ];
}

function seedStore(): any[] {
  const groups = seedGroups();
  return groups.map((g, i) => ({
    id: g.id,
    name: g.name,
    description: `A ${g.type} cosmetic from the starter collection.`,
    collection: 1,
    type: g.type,
    base_price: 100 + i * 50,
    sale: null,
    asset_id: 100 + i,
    cover_asset_id: 100 + i,
    preview_url: null,
    created_at: iso(Date.now() - (groups.length - i) * 86400000),
    tags: { colors: [], custom: ['starter'], category: [g.type] },
    variants: [{
      id: g.variants[0].id,
      variant_name: g.variants[0].name,
      model_variant: null,
      variant_order: 0,
      asset_id: 100 + i,
      cover_asset_id: 100 + i,
      preview_url: null,
    }],
    store_product_id: `cosmetic_${g.id}`,
  }));
}

async function seed(env: Env): Promise<void> {
  if (await env.KV.get('catalog:groups') === null) await store(env, 'catalog:groups', seedGroups());
  if (await env.KV.get('catalog:store') === null) await store(env, 'catalog:store', seedStore());
  if (await env.KV.get('catalog:emotes') === null) {
    await store(env, 'catalog:emotes', [{ id: 1, name: 'Wave', url: 'https://assets.polyfrost.org/emotes/wave.zip', hash: 'seed-wave' }]);
  }
  if (await env.KV.get('catalog:bundles') === null) {
    await store(env, 'catalog:bundles', [{
      id: 1, name: 'Starter Bundle', description: 'A bundle of starter cosmetics.', created_at: iso(Date.now() - 86400000),
      asset_id: 200, base_price: 250, sale: null, store_product_id: 'bundle_1',
      cosmetics: [1, 2], emotes: [],
    }]);
  }
}

function paging(url: URL) {
  const page = Math.max(1, Number.parseInt(url.searchParams.get('page') ?? '1', 10) || 1);
  const rawNb = Number.parseInt(url.searchParams.get('nb') ?? '50', 10) || 50;
  const nb = Math.min(100, Math.max(1, rawNb));
  return { page, nb, offset: (page - 1) * nb };
}

function pagination(page: number, nb: number, total: number) {
  return { count: Math.min(nb, Math.max(0, total - (page - 1) * nb)), page, total_items: total, total_pages: Math.ceil(total / nb) };
}

function sorts(items: any[], sort: string | null): any[] {
  const copy = [...items];
  switch (sort) {
    case 'oldest': return copy.sort((a, b) => String(a.created_at).localeCompare(String(b.created_at)));
    case 'ascending': return copy.sort((a, b) => String(a.name).localeCompare(String(b.name)));
    case 'descending': return copy.sort((a, b) => String(b.name).localeCompare(String(a.name)));
    case 'popularity': return copy.sort((a, b) => Number(b.id) - Number(a.id));
    default: return copy.sort((a, b) => String(b.created_at).localeCompare(String(a.created_at)));
  }
}

async function equippedFor(env: Env, uuid: string): Promise<Record<string, number>> {
  const rows = await env.DB.prepare('SELECT slot, cosmetic_id FROM equipped WHERE uuid = ?').bind(uuid).all<any>();
  const equipped: Record<string, number> = {};
  for (const row of rows.results ?? []) equipped[row.slot] = Number(row.cosmetic_id);
  return equipped;
}

export async function handle(request: Request, env: Env, ctx: ExecutionContext, path: string): Promise<Response | null> {
  const owned = path.startsWith('/cosmetic-asset/') || path === '/cosmetics' || path.startsWith('/cosmetics/') ||
    path.startsWith('/bundles/') || path === '/asset' || path.startsWith('/asset/') ||
    path === '/outfits' || path.startsWith('/outfits/') || path === '/skins' || path.startsWith('/skins/') ||
    path === '/v1/checkout/create' || path === '/transactions/player';
  if (!owned) return null;
  await seed(env);
  const method = request.method;
  const url = new URL(request.url);

  if (path.startsWith('/cosmetic-asset/') && method === 'GET') {
    const bytes = Uint8Array.from(atob(ZIP), (c) => c.charCodeAt(0));
    return new Response(bytes, { headers: { 'Content-Type': 'application/zip', 'Cache-Control': 'public, max-age=3600' } });
  }

  if (path === '/asset' || path.startsWith('/asset/')) {
    if (method !== 'GET') return null;
    const bytes = Uint8Array.from(atob(PNG), (c) => c.charCodeAt(0));
    return new Response(bytes, { headers: { 'Content-Type': 'image/png', 'Cache-Control': 'public, max-age=86400' } });
  }

  if (path === '/cosmetics' && method === 'GET') {
    const groups = await catalog<any[]>(env, 'catalog:groups');
    const origin = new URL(request.url).origin;
    const mapped = groups.map((g: any) => ({
      ...g,
      variants: (g.variants ?? []).map((v: any) => ({
        ...v,
        url: `${origin}/cosmetic-asset/${v.id}`,
        cover_url: v.cover_url ? `${origin}/asset/${v.id}` : null,
      })),
    }));
    return Response.json({ cosmetics: mapped });
  }

  if (path === '/cosmetics/search' && method === 'GET') {
    const { page, nb, offset } = paging(url);
    const types = (url.searchParams.get('types') ?? '').split(',').filter(Boolean);
    const tags = (url.searchParams.get('tags') ?? '').split(',').filter(Boolean);
    const collection = url.searchParams.get('collection');
    const text = (url.searchParams.get('text') ?? '').toLowerCase();
    let items = await catalog<any[]>(env, 'catalog:store');
    items = items.filter((item) => {
      if (text && !`${item.name} ${item.description ?? ''}`.toLowerCase().includes(text)) return false;
      if (types.length && !types.includes(item.type)) return false;
      if (collection !== null && String(item.collection) !== collection) return false;
      if (tags.length) {
        const all = [...(item.tags?.colors ?? []), ...(item.tags?.custom ?? []), ...(item.tags?.category ?? [])];
        if (!tags.some((tag) => all.includes(tag))) return false;
      }
      return true;
    });
    const total = items.length;
    return Response.json({ results: sorts(items, url.searchParams.get('sort')).slice(offset, offset + nb), pagination: pagination(page, nb, total) });
  }

  const cosmeticView = path.match(/^\/cosmetics\/view\/([^/]+)$/);
  if (cosmeticView && method === 'GET') {
    const items = await catalog<any[]>(env, 'catalog:store');
    const item = items.find((i) => String(i.id) === decodeURIComponent(cosmeticView[1]) || i.store_product_id === decodeURIComponent(cosmeticView[1]));
    if (!item) return Response.json({ error: 'not found' }, { status: 404 });
    return Response.json(item);
  }

  if (path === '/bundles/search' && method === 'GET') {
    const { page, nb, offset } = paging(url);
    const text = (url.searchParams.get('text') ?? '').toLowerCase();
    let bundles = await catalog<any[]>(env, 'catalog:bundles');
    if (text) bundles = bundles.filter((b) => b.name.toLowerCase().includes(text) || (b.description ?? '').toLowerCase().includes(text));
    const total = bundles.length;
    const infos = sorts(bundles, url.searchParams.get('sort')).slice(offset, offset + nb)
      .map(({ cosmetics, emotes, ...info }) => info);
    return Response.json({ bundles: infos, pagination: pagination(page, nb, total) });
  }

  const bundleView = path.match(/^\/bundles\/view\/([^/]+)$/);
  if (bundleView && method === 'GET') {
    const bundles = await catalog<any[]>(env, 'catalog:bundles');
    const bundle = bundles.find((b) => String(b.id) === decodeURIComponent(bundleView[1]) || b.store_product_id === decodeURIComponent(bundleView[1]));
    if (!bundle) return Response.json({ error: 'not found' }, { status: 404 });
    const { cosmetics = [], emotes = [], ...info } = bundle;
    return Response.json({ bundle: info, cosmetics, emotes });
  }

  // Everything below requires a bearer token.
  const user = await authenticate(request, env);
  if (!user) return unauthorized();

  if (path === '/cosmetics/player' && method === 'GET') {
    const particle = await env.KV.get(`particle:${user.uuid}`);
    return Response.json({
      cosmetics: await catalog<any[]>(env, 'catalog:groups'),
      emotes: await catalog<any[]>(env, 'catalog:emotes'),
      equipped: await equippedFor(env, user.uuid),
      particle_color: particle === null ? null : Number(particle),
    });
  }

  if (path === '/cosmetics/player' && method === 'PUT') {
    const body = await jsonBody(request);
    const equipped = body.equipped ?? {};
    for (const [slot, cosmeticId] of Object.entries(equipped)) {
      if (cosmeticId === null || cosmeticId === undefined) {
        await env.DB.prepare('DELETE FROM equipped WHERE uuid = ? AND slot = ?').bind(user.uuid, slot).run();
      } else {
        await env.DB.prepare('INSERT OR REPLACE INTO equipped (uuid, slot, cosmetic_id) VALUES (?, ?, ?)')
          .bind(user.uuid, slot, String(cosmeticId)).run();
      }
    }
    return new Response(null, { status: 204 });
  }

  if (path === '/v1/checkout/create' && method === 'POST') {
    const body = await jsonBody(request);
    const player = typeof body.player === 'string' ? body.player : user.uuid;
    const products: string[] = Array.isArray(body.products) ? body.products.map(String) : [];
    if (!products.length) return Response.json({ error: 'no products' }, { status: 400 });
    const marks = products.map(() => '?').join(',');
    const owned = await env.DB.prepare(`SELECT cosmetic_id FROM purchases WHERE uuid = ? AND cosmetic_id IN (${marks})`)
      .bind(player, ...products).all<any>();
    if ((owned.results ?? []).length) {
      return new Response('You already own this item.', { status: 409, headers: { 'Content-Type': 'text/plain' } });
    }
    // shortcut: mock checkout grants items immediately; a real deployment would await a payment webhook.
    for (const product of products) {
      await env.DB.prepare('INSERT OR IGNORE INTO purchases (uuid, cosmetic_id, created_at) VALUES (?, ?, ?)')
        .bind(player, product, Date.now()).run();
    }
    const params = new URLSearchParams({ player, products: products.join(',') });
    return Response.json({ url: `${url.origin}/mock-checkout?${params}`, completed: false });
  }

  if (path === '/transactions/player' && method === 'GET') {
    const rows = await env.DB.prepare('SELECT cosmetic_id FROM purchases WHERE uuid = ? ORDER BY created_at DESC').bind(user.uuid).all<any>();
    const items = await catalog<any[]>(env, 'catalog:store');
    const transactions = (rows.results ?? []).map((row, i) => {
      const item = items.find((x) => String(x.id) === String(row.cosmetic_id) || x.store_product_id === row.cosmetic_id);
      return {
        id: i + 1, provider: 'stripe', status: 'completed',
        amount_minor: item ? Math.round(Number(item.base_price ?? 0) * 100) : null,
        currency: item ? 'USD' : null, buyer: null, discount_rate: null,
      };
    });
    return Response.json({ transactions });
  }

  if (path === '/outfits' && method === 'POST') {
    const outfits = await collection<any>(env, `outfits:${user.uuid}`);
    if (outfits.length >= LIMIT) return Response.json({ error: 'library full' }, { status: 409 });
    const body = await jsonBody(request);
    const now = Date.now();
    const outfit = {
      id: outfits.reduce((max, o) => Math.max(max, Number(o.id) || 0), 0) + 1,
      name: `Outfit ${outfits.length + 1}`, favorite: false,
      skin_id: body.skin_id ?? null, mojang_cape_id: body.mojang_cape_id ?? null,
      particle_color: body.particle_color ?? null, blank: false,
      equipped: await equippedFor(env, user.uuid), created_at: iso(now), updated_at: iso(now),
    };
    outfits.push(outfit);
    await store(env, `outfits:${user.uuid}`, outfits);
    return Response.json(outfit);
  }

  if (path === '/outfits' && method === 'GET') {
    return Response.json({ outfits: await collection<any>(env, `outfits:${user.uuid}`), active_outfit_id: Number(await env.KV.get(`active_outfit:${user.uuid}`)) || null, limit: LIMIT });
  }

  const outfitPatch = path.match(/^\/outfits\/(\d+)$/);
  if (outfitPatch && method === 'PATCH') {
    const outfits = await collection<any>(env, `outfits:${user.uuid}`);
    const outfit = outfits.find((o) => Number(o.id) === Number(outfitPatch[1]));
    if (!outfit) return Response.json({ error: 'not found' }, { status: 404 });
    const body = await jsonBody(request);
    for (const field of ['name', 'favorite', 'mojang_cape_id', 'skin_id', 'blank']) {
      if (body[field] !== undefined) outfit[field] = body[field];
    }
    outfit.updated_at = iso(Date.now());
    await store(env, `outfits:${user.uuid}`, outfits);
    return Response.json(outfit);
  }

  const outfitDelete = path.match(/^\/outfits\/(\d+)$/);
  if (outfitDelete && method === 'DELETE') {
    const outfits = await collection<any>(env, `outfits:${user.uuid}`);
    await store(env, `outfits:${user.uuid}`, outfits.filter((o) => Number(o.id) !== Number(outfitDelete[1])));
    return new Response(null, { status: 204 });
  }

  const outfitApply = path.match(/^\/outfits\/(\d+)\/apply$/);
  if (outfitApply && method === 'POST') {
    const outfits = await collection<any>(env, `outfits:${user.uuid}`);
    const outfit = outfits.find((o) => Number(o.id) === Number(outfitApply[1]));
    if (!outfit) return Response.json({ error: 'not found' }, { status: 404 });
    await env.KV.put(`active_outfit:${user.uuid}`, String(outfit.id));
    for (const [slot, cosmeticId] of Object.entries(outfit.equipped ?? {})) {
      await env.DB.prepare('INSERT OR REPLACE INTO equipped (uuid, slot, cosmetic_id) VALUES (?, ?, ?)')
        .bind(user.uuid, slot, String(cosmeticId)).run();
    }
    if (outfit.particle_color === null) await env.KV.delete(`particle:${user.uuid}`);
    else await env.KV.put(`particle:${user.uuid}`, String(outfit.particle_color));
    const skins = await collection<any>(env, `skins:${user.uuid}`);
    const skin = skins.find((s) => Number(s.id) === Number(outfit.skin_id)) ?? null;
    return Response.json({ outfit, skin, adopted: false });
  }

  if (path === '/skins' && method === 'POST') {
    const skins = await collection<any>(env, `skins:${user.uuid}`);
    if (skins.length >= LIMIT) return Response.json({ error: 'library full' }, { status: 409 });
    const body = await jsonBody(request);
    const id = skins.reduce((max, s) => Math.max(max, Number(s.id) || 0), 0) + 1;
    const skin = {
      id,
      name: typeof body.name === 'string' ? body.name : `Skin ${id}`,
      model: body.model === 'slim' ? 'slim' : 'classic',
      url: `${url.origin}/asset/${id}`,
      hash: typeof body.texture_hash === 'string' ? body.texture_hash : '',
      favorite: false, created_at: iso(Date.now()),
    };
    skins.push(skin);
    await store(env, `skins:${user.uuid}`, skins);
    return Response.json(skin);
  }

  if (path === '/skins' && method === 'GET') {
    return Response.json({ skins: await collection<any>(env, `skins:${user.uuid}`), limit: LIMIT });
  }

  const skinPatch = path.match(/^\/skins\/(\d+)$/);
  if (skinPatch && method === 'PATCH') {
    const skins = await collection<any>(env, `skins:${user.uuid}`);
    const skin = skins.find((s) => Number(s.id) === Number(skinPatch[1]));
    if (!skin) return Response.json({ error: 'not found' }, { status: 404 });
    const body = await jsonBody(request);
    for (const field of ['name', 'favorite', 'model']) {
      if (body[field] !== undefined) skin[field] = body[field];
    }
    await store(env, `skins:${user.uuid}`, skins);
    return Response.json(skin);
  }

  const skinDelete = path.match(/^\/skins\/(\d+)$/);
  if (skinDelete && method === 'DELETE') {
    const skins = await collection<any>(env, `skins:${user.uuid}`);
    await store(env, `skins:${user.uuid}`, skins.filter((s) => Number(s.id) !== Number(skinDelete[1])));
    return new Response(null, { status: 204 });
  }

  return null;
}
