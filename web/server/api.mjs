import { DEFAULT_CONFIG, validateApps, validateConfig, launcherConfig } from './config.mjs';
import { pairingDetails } from './pairing.mjs';
import { validatePrivacyReport } from './privacy.mjs';

const encoder = new TextEncoder();
const SESSION_TTL = 180 * 24 * 60 * 60 * 1000;
const PAIR_TTL = 10 * 60 * 1000;
const MAX_BODY = 64 * 1024;
const random = (bytes = 32) => [...crypto.getRandomValues(new Uint8Array(bytes))].map(b => b.toString(16).padStart(2, '0')).join('');
const hash = async value => [...new Uint8Array(await crypto.subtle.digest('SHA-256', encoder.encode(value)))].map(b => b.toString(16).padStart(2, '0')).join('');
const code = () => {
  const alphabet = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  return [...crypto.getRandomValues(new Uint8Array(8))].map(b => alphabet[b % 32]).join('');
};
const json = (data, status = 200, headers = {}) => new Response(JSON.stringify(data), { status, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff', ...headers } });
class ApiError extends Error { constructor(status, message) { super(message); this.status = status; } }
async function body(request) {
  if (!request.headers.get('content-type')?.startsWith('application/json')) throw new ApiError(415, 'Send JSON data.');
  if (Number(request.headers.get('content-length')) > MAX_BODY) throw new ApiError(413, 'The request is too large.');
  const reader = request.body?.getReader();
  if (!reader) throw new ApiError(400, 'The request is empty.');
  let length = 0; const chunks = [];
  while (true) {
    const { done, value } = await reader.read();
    if (done) break;
    length += value.length;
    if (length > MAX_BODY) { await reader.cancel(); throw new ApiError(413, 'The request is too large.'); }
    chunks.push(value);
  }
  const bytes = new Uint8Array(length); let offset = 0;
  for (const chunk of chunks) { bytes.set(chunk, offset); offset += chunk.length; }
  try { const parsed = JSON.parse(new TextDecoder().decode(bytes)); if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) throw new Error(); return parsed; }
  catch { throw new ApiError(400, 'The request could not be read.'); }
}
function name(value) {
  if (typeof value !== 'string' || !value.trim() || value.length > 48 || /[\u0000-\u001f]/.test(value)) throw new ApiError(400, 'Use a TV name of up to 48 characters.');
  return value.trim();
}
const publicSelect = 'SELECT devices.*, device_privacy.report AS privacy_report, device_privacy.reported_at AS privacy_seen FROM devices LEFT JOIN device_privacy ON device_privacy.device_id = devices.id';
const publicDevice = d => ({ id: d.id, name: d.name, config: { ...DEFAULT_CONFIG, ...JSON.parse(d.config) }, revision: d.revision, appliedRevision: d.applied_revision, apps: JSON.parse(d.apps), lastSeen: d.last_seen, privacy: d.privacy_report ? JSON.parse(d.privacy_report) : null, privacySeen: d.privacy_seen == null ? null : Number(d.privacy_seen) });
async function limit(db, key, maximum, windowMs = 60000) {
  const now = Date.now();
  await db.prepare('INSERT INTO rate_limits (key, count, expires_at) VALUES (?, 1, ?) ON CONFLICT(key) DO UPDATE SET count = CASE WHEN rate_limits.expires_at < ? THEN 1 ELSE rate_limits.count + 1 END, expires_at = CASE WHEN rate_limits.expires_at < ? THEN excluded.expires_at ELSE rate_limits.expires_at END').bind(key, now + windowMs, now, now).run();
  const row = await db.prepare('SELECT count FROM rate_limits WHERE key = ?').bind(key).first();
  if (row.count > maximum) throw new ApiError(429, 'Too many attempts. Please try again in a minute.');
}
async function browserSession(request, db) {
  const cookie = request.headers.get('cookie')?.match(/(?:^|;\s*)room_session=([a-f0-9]{64})(?:;|$)/)?.[1];
  if (!cookie) throw new ApiError(401, 'Refresh this page to start your session.');
  const tokenHash = await hash(cookie);
  const row = await db.prepare('SELECT token_hash FROM sessions WHERE token_hash = ? AND expires_at > ?').bind(tokenHash, Date.now()).first();
  if (!row) throw new ApiError(401, 'Your session expired. Refresh this page.');
  return tokenHash;
}
async function deviceSession(request, db) {
  const token = request.headers.get('authorization')?.match(/^Bearer ([a-f0-9]{64})$/)?.[1];
  if (!token) throw new ApiError(401, 'The TV needs to be paired again.');
  const device = await db.prepare('SELECT * FROM devices WHERE token_hash = ?').bind(await hash(token)).first();
  if (!device) throw new ApiError(401, 'This TV has been unlinked. Pair it again.');
  return device;
}

export async function handleApi(request, env) {
  const url = new URL(request.url), path = url.pathname, db = env.DB;
  if (!path.startsWith('/api/')) return null;
  if (path === '/api/health') return json({ ok: true, storage: !!db });
  if (!db) return json({ error: 'Device pairing is not configured on this preview. Run the local server to connect a real TV.' }, 503);
  try {
    if (['POST', 'PUT', 'PATCH', 'DELETE'].includes(request.method) && !['/api/devices/register', '/api/device/poll', '/api/device/pairing', '/api/device/disconnect'].includes(path)) {
      if (request.headers.get('origin') !== url.origin) throw new ApiError(403, 'Open the editor on its own website to make changes.');
    }
    if (request.method === 'GET' && path === '/api/session') {
      let owner, headers = {};
      try { owner = await browserSession(request, db); }
      catch {
        const token = random(); owner = await hash(token);
        await db.prepare('INSERT INTO sessions (token_hash, created_at, expires_at) VALUES (?, ?, ?)').bind(owner, Date.now(), Date.now() + SESSION_TTL).run();
        headers['Set-Cookie'] = `room_session=${token}; Path=/; HttpOnly; SameSite=Strict; Max-Age=${SESSION_TTL / 1000}${url.protocol === 'https:' ? '; Secure' : ''}`;
      }
      const result = await db.prepare(`${publicSelect} WHERE devices.owner_hash = ? ORDER BY devices.created_at`).bind(owner).all();
      return json({ devices: result.results.map(publicDevice), serverUrl: url.origin, sessionScope: 'this-browser' }, 200, headers);
    }
    if (request.method === 'POST' && path === '/api/devices/register') {
      const ip = request.headers.get('CF-Connecting-IP') || env.CLIENT_IP || 'local';
      await limit(db, `register:${await hash(ip)}`, 10);
      const input = await body(request), deviceName = name(input.name), apps = validateApps(input.apps ?? []);
      const id = crypto.randomUUID(), token = random(), pairingCode = code(), now = Date.now();
      await db.prepare('INSERT INTO devices (id, name, token_hash, pairing_hash, pairing_expires, config, apps, created_at, last_seen) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)').bind(id, deviceName, await hash(token), await hash(pairingCode), now + PAIR_TTL, JSON.stringify(DEFAULT_CONFIG), JSON.stringify(apps), now, now).run();
      return json({ id, token, code: pairingCode, expiresAt: now + PAIR_TTL, ...pairingDetails(url.origin, pairingCode) }, 201);
    }
    if (request.method === 'POST' && path === '/api/device/pairing') {
      const device = await deviceSession(request, db);
      if (device.owner_hash) throw new ApiError(409, 'This TV is already paired.');
      await limit(db, `renew:${device.id}`, 5);
      const pairingCode = code(), expiresAt = Date.now() + PAIR_TTL;
      await db.prepare('UPDATE devices SET pairing_hash = ?, pairing_expires = ? WHERE id = ? AND owner_hash IS NULL').bind(await hash(pairingCode), expiresAt, device.id).run();
      return json({ code: pairingCode, expiresAt, ...pairingDetails(url.origin, pairingCode) });
    }
    if (request.method === 'POST' && path === '/api/device/poll') {
      const device = await deviceSession(request, db), input = await body(request);
      await limit(db, `poll:${device.id}`, 40);
      const ack = input.appliedRevision;
      if (!Number.isInteger(ack) || ack < 0 || ack > device.revision) throw new ApiError(400, 'The TV revision is invalid.');
      const apps = input.apps === undefined ? JSON.parse(device.apps) : validateApps(input.apps);
      const privacy = input.privacy === undefined ? null : validatePrivacyReport(input.privacy);
      await db.prepare('UPDATE devices SET last_seen = ?, applied_revision = MAX(applied_revision, ?), apps = ? WHERE id = ?').bind(Date.now(), ack, JSON.stringify(apps), device.id).run();
      if (privacy) await db.prepare('INSERT INTO device_privacy (device_id, report, reported_at) VALUES (?, ?, ?) ON CONFLICT(device_id) DO UPDATE SET report = excluded.report, reported_at = excluded.reported_at').bind(device.id, JSON.stringify(privacy), Date.now()).run();
      const config = { ...DEFAULT_CONFIG, ...JSON.parse(device.config) };
      return json({ paired: !!device.owner_hash, revision: device.revision, config, launcher: launcherConfig(config) });
    }
    if (request.method === 'POST' && path === '/api/device/disconnect') {
      const device = await deviceSession(request, db);
      await db.prepare('DELETE FROM devices WHERE id = ?').bind(device.id).run();
      return json({ ok: true });
    }
    const owner = await browserSession(request, db);
    if (request.method === 'POST' && path === '/api/pair') {
      await limit(db, `pair:${owner}`, 8);
      // Also limit by the source address so opening a new browser session cannot bypass code limits.
      await limit(db, `pair-ip:${await hash(request.headers.get('CF-Connecting-IP') || env.CLIENT_IP || 'local')}`, 20);
      const input = await body(request), pairingCode = String(input.code || '').toUpperCase().replace(/[\s-]/g, '');
      if (!/^[A-HJ-NP-Z2-9]{8}$/.test(pairingCode)) throw new ApiError(400, 'Enter the 8 character code shown on your TV.');
      const now = Date.now();
      const row = await db.prepare('SELECT id FROM devices WHERE pairing_hash = ? AND pairing_expires > ? AND owner_hash IS NULL').bind(await hash(pairingCode), now).first();
      if (!row) throw new ApiError(404, 'That code is incorrect or expired. Get a fresh code on your TV.');
      const result = await db.prepare('UPDATE devices SET owner_hash = ?, pairing_hash = NULL, pairing_expires = NULL WHERE id = ? AND owner_hash IS NULL AND pairing_expires > ?').bind(owner, row.id, now).run();
      if (!result.meta.changes) throw new ApiError(409, 'That code has already been used.');
      const device = await db.prepare(`${publicSelect} WHERE devices.id = ? AND devices.owner_hash = ?`).bind(row.id, owner).first();
      return json({ device: publicDevice(device) });
    }
    const match = path.match(/^\/api\/devices\/([a-f0-9-]{36})(\/config)?$/);
    if (match) {
      const device = await db.prepare(`${publicSelect} WHERE devices.id = ? AND devices.owner_hash = ?`).bind(match[1], owner).first();
      if (!device) throw new ApiError(404, 'This TV is not linked to this browser.');
      if (request.method === 'GET' && !match[2]) return json({ device: publicDevice(device) });
      if (request.method === 'PUT' && match[2]) {
        const input = await body(request), config = validateConfig(input.config);
        if (!Number.isInteger(input.revision)) throw new ApiError(400, 'The layout revision is missing.');
        // Optimistic concurrency prevents a second tab overwriting newer edits.
        const result = await db.prepare('UPDATE devices SET config = ?, revision = revision + 1 WHERE id = ? AND owner_hash = ? AND revision = ?').bind(JSON.stringify(config), device.id, owner, input.revision).run();
        if (!result.meta.changes) throw new ApiError(409, 'This TV was edited elsewhere. Reload its saved layout before applying.');
        const updated = await db.prepare(`${publicSelect} WHERE devices.id = ?`).bind(device.id).first();
        return json({ device: publicDevice(updated) });
      }
      if (request.method === 'PATCH' && !match[2]) {
        const input = await body(request);
        await db.prepare('UPDATE devices SET name = ? WHERE id = ? AND owner_hash = ?').bind(name(input.name), device.id, owner).run();
        return json({ ok: true });
      }
      if (request.method === 'DELETE' && !match[2]) {
        await db.prepare('DELETE FROM devices WHERE id = ? AND owner_hash = ?').bind(device.id, owner).run();
        return json({ ok: true });
      }
    }
    return json({ error: 'This action is not available.' }, 404);
  } catch (error) {
    if (error instanceof ApiError) return json({ error: error.message }, error.status);
    if (error.message?.startsWith('Choose ') || error.message?.startsWith('Use ') || error.message?.startsWith('The privacy') || error.message?.startsWith('The installed') || error.message?.startsWith('The app list') || error.message?.startsWith('The layout') || error.message?.startsWith('Your favourites') || error.message?.startsWith('A favourite')) return json({ error: error.message }, 400);
    console.error('Room API failed:', error.message);
    return json({ error: 'Room could not complete that action. Please try again.' }, 500);
  }
}
