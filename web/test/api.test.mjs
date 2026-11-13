import test from 'node:test';
import assert from 'node:assert/strict';
import { handleApi } from '../server/api.mjs';
import { openDatabase } from '../server/sqlite.mjs';
import { DEFAULT_CONFIG, launcherConfig, validateConfig } from '../server/config.mjs';
import { postgresQuery } from '../server/neon.mjs';
import { discoveryReply, privateAddress } from '../server/discovery.mjs';
import { requestedDnsHostname, validatePrivacyReport } from '../server/privacy.mjs';

function fixture(t) {
  const db = openDatabase(); t.after(() => db.close());
  async function request(path, method = 'GET', data, cookie, token, origin = 'http://room.test') {
    const headers = new Headers();
    if (origin) headers.set('Origin', origin);
    if (cookie) headers.set('Cookie', cookie);
    if (token) headers.set('Authorization', `Bearer ${token}`);
    if (data !== undefined) headers.set('Content-Type', 'application/json');
    return handleApi(new Request(`http://room.test/api${path}`, { method, headers, ...(data !== undefined ? { body: JSON.stringify(data) } : {}) }), { DB: db });
  }
  async function session() { const r = await request('/session'); return r.headers.get('set-cookie').split(';')[0]; }
  async function register() { const r = await request('/devices/register', 'POST', { name: 'Living room', apps: [{ package: 'com.example.video', label: 'Video' }] }); assert.equal(r.status, 201); return r.json(); }
  async function paired() { const cookie = await session(), device = await register(); const r = await request('/pair', 'POST', { code: device.code }, cookie); assert.equal(r.status, 200); return { cookie, device, owned: (await r.json()).device }; }
  return { db, request, session, register, paired };
}
test('pairing, config delivery and acknowledgement complete an actual round trip', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  const config = { ...DEFAULT_CONFIG, theme: 'aurora', greeting: 'Sam', dockApps: ['com.example.video'], clockFormat: '24' };
  let r = await request(`/devices/${device.id}/config`, 'PUT', { config, revision: 1 }, cookie);
  assert.equal(r.status, 200); assert.equal((await r.json()).device.revision, 2);
  r = await request('/device/poll', 'POST', { appliedRevision: 0 }, undefined, device.token);
  const update = await r.json(); assert.equal(update.paired, true); assert.deepEqual(update.config, config); assert.equal(update.launcher.clock_format, '24');
  await request('/device/poll', 'POST', { appliedRevision: 2 }, undefined, device.token);
  r = await request(`/devices/${device.id}`, 'GET', undefined, cookie);
  assert.equal((await r.json()).device.appliedRevision, 2);
});
test('browser session uses an HttpOnly SameSite cookie and survives a reload', async t => {
  const { request } = fixture(t), r = await request('/session');
  const cookie = r.headers.get('set-cookie'); assert.match(cookie, /HttpOnly/); assert.match(cookie, /SameSite=Strict/);
  const reload = await request('/session', 'GET', undefined, cookie.split(';')[0]);
  assert.equal(reload.status, 200); assert.equal(reload.headers.has('set-cookie'), false);
});
test('pairing codes are one-use and cannot transfer an owned device', async t => {
  const { request, paired, session } = fixture(t), { device } = await paired();
  const r = await request('/pair', 'POST', { code: device.code }, await session()); assert.equal(r.status, 404);
  const renew = await request('/device/pairing', 'POST', undefined, undefined, device.token); assert.equal(renew.status, 409);
});
test('expired pairing codes cannot claim a TV', async t => {
  const { request, db, register, session } = fixture(t), device = await register();
  await db.prepare('UPDATE devices SET pairing_expires = 0 WHERE id = ?').bind(device.id).run();
  const r = await request('/pair', 'POST', { code: device.code }, await session()); assert.equal(r.status, 404);
});
test('a device can renew an expired code with its own credential', async t => {
  const { request, register, session } = fixture(t), device = await register();
  const renewed = await request('/device/pairing', 'POST', undefined, undefined, device.token); assert.equal(renewed.status, 200);
  const fresh = await renewed.json(); assert.notEqual(fresh.code, device.code);
  const r = await request('/pair', 'POST', { code: fresh.code.toLowerCase().replace(/(.{4})/, '$1-') }, await session()); assert.equal(r.status, 200);
});
test('another browser cannot read, rename, unlink or configure an owned TV', async t => {
  const { request, paired, session } = fixture(t), { device } = await paired(), attacker = await session();
  for (const [method, suffix, body] of [['GET', '', undefined], ['PATCH', '', { name: 'Other' }], ['DELETE', '', undefined], ['PUT', '/config', { config: DEFAULT_CONFIG, revision: 1 }]]) {
    const r = await request(`/devices/${device.id}${suffix}`, method, body, attacker); assert.equal(r.status, 404);
  }
});
test('mutations reject cross-site and missing-origin requests', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  for (const origin of ['http://attacker.test', null]) {
    const r = await request(`/devices/${device.id}`, 'DELETE', undefined, cookie, undefined, origin); assert.equal(r.status, 403);
  }
});
test('stale tabs cannot overwrite newer configuration', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  let r = await request(`/devices/${device.id}/config`, 'PUT', { config: DEFAULT_CONFIG, revision: 1 }, cookie); assert.equal(r.status, 200);
  r = await request(`/devices/${device.id}/config`, 'PUT', { config: { ...DEFAULT_CONFIG, theme: 'dusk' }, revision: 1 }, cookie); assert.equal(r.status, 409);
});
test('unlinking revokes the native device credential', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  const r = await request(`/devices/${device.id}`, 'DELETE', undefined, cookie); assert.equal(r.status, 200);
  const poll = await request('/device/poll', 'POST', { appliedRevision: 1 }, undefined, device.token); assert.equal(poll.status, 401);
});
test('native and browser credentials cannot be used interchangeably', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  assert.equal((await request('/device/poll', 'POST', { appliedRevision: 0 }, cookie)).status, 401);
  assert.equal((await request(`/devices/${device.id}`, 'GET', undefined, undefined, device.token)).status, 401);
});
test('acknowledgement cannot claim a revision that has not been delivered', async t => {
  const { request, paired } = fixture(t), { device } = await paired();
  assert.equal((await request('/device/poll', 'POST', { appliedRevision: 999 }, undefined, device.token)).status, 400);
});
test('pairing attempts are rate-limited across browser sessions', async t => {
  const { request, session } = fixture(t); let r;
  for (let i = 0; i < 21; i++) r = await request('/pair', 'POST', { code: 'AAAAAAAA' }, await session());
  assert.equal(r.status, 429);
});
test('invalid configurations are rejected and unsupported keys never reach Android', () => {
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, theme: '__proto__' }));
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, columns: 999 }));
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, dockApps: ['a; shell command'] }));
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, greeting: 'a'.repeat(41) }));
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, showStats: 'true' }));
  const config = validateConfig({ ...DEFAULT_CONFIG, launch_actions: ['untrusted'] }); assert.equal(config.launch_actions, undefined);
  assert.equal(launcherConfig(config).launch_actions, undefined);
});
test('Neon adapter parameterizes queries and translates SQLite scalar MAX', () => {
  assert.equal(postgresQuery('UPDATE devices SET applied_revision = MAX(applied_revision, ?) WHERE id = ?'), 'UPDATE devices SET applied_revision = GREATEST(applied_revision, $1) WHERE id = $2');
});
test('QR onboarding includes a one-use pairing link, never the native credential', async t => {
  const { register } = fixture(t), device = await register();
  const url = new URL(device.pairingUrl);
  assert.equal(url.origin, 'http://room.test'); assert.equal(url.pathname, '/pair');
  assert.equal(url.searchParams.get('code'), device.code);
  assert.equal(device.pairingUrl.includes(device.token), false);
  assert.equal(device.qr.modules.length, device.qr.size ** 2);
  assert.match(device.qr.modules, /^[01]+$/);
  assert.ok(device.qr.size >= 21 && device.qr.size <= 177);
});
test('LAN discovery only responds to bounded matching requests from private addresses', () => {
  const message = Buffer.from(JSON.stringify({ type: 'room-discover-v1', nonce: 'a'.repeat(32) }));
  const reply = JSON.parse(discoveryReply(message, '192.168.1.10', 4317));
  assert.equal(reply.nonce, 'a'.repeat(32)); assert.equal(reply.port, 4317);
  assert.equal(reply.type, 'room-studio-v1');
  for (const address of ['8.8.8.8', '10.evil.example', '192.168.999.1']) assert.equal(discoveryReply(message, address, 4317), null);
  assert.equal(discoveryReply(Buffer.alloc(513), '192.168.1.10', 4317), null);
  assert.equal(discoveryReply(Buffer.from('{'), '192.168.1.10', 4317), null);
  assert.equal(discoveryReply(Buffer.from('{"type":"room-discover-v1","nonce":"wrong"}'), '192.168.1.10', 4317), null);
  assert.equal(privateAddress('172.31.2.3'), true); assert.equal(privateAddress('172.32.2.3'), false);
});
test('DNS preferences accept safe provider hostnames and reject URLs, IPs and shell input', () => {
  for (const dnsHostname of ['https://dns.example.com', 'dns.example.com:853', '94.140.14.14', 'dns.example.com/path', 'dns.example.com;reboot', '-dns.example.com']) {
    assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, dnsMode: 'custom', dnsHostname }));
  }
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, dnsMode: '__proto__' }));
  assert.throws(() => validateConfig({ ...DEFAULT_CONFIG, dnsMode: 'custom', dnsHostname: '' }));
  const custom = validateConfig({ ...DEFAULT_CONFIG, dnsMode: 'custom', dnsHostname: 'DNS.Example.COM' });
  assert.equal(custom.dnsHostname, 'dns.example.com');
  assert.equal(requestedDnsHostname(custom), 'dns.example.com');
  assert.equal(requestedDnsHostname({ dnsMode: 'standard' }), 'dns.adguard-dns.com');
  assert.equal(requestedDnsHostname({ dnsMode: 'family' }), 'family.adguard-dns.com');
});
test('saving a DNS choice never marks filtering active or changes reported DNS state', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  const config = { ...DEFAULT_CONFIG, dnsMode: 'standard', privacy: { active: true } };
  const r = await request(`/devices/${device.id}/config`, 'PUT', { config, revision: 1, privacy: { active: true } }, cookie);
  assert.equal(r.status, 200);
  const state = (await r.json()).device;
  assert.equal(state.config.dnsMode, 'standard'); assert.equal(state.config.privacy, undefined);
  assert.equal(state.privacy, null); assert.equal(state.privacySeen, null);
});
test('only a device report updates observed DNS, independently of the requested profile', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  const privacy = { supported: true, active: true, hostname: 'dns.adguard-dns.com', settingsAvailable: true };
  let r = await request('/device/poll', 'POST', { appliedRevision: 1, privacy }, undefined, device.token);
  assert.equal(r.status, 200);
  r = await request(`/devices/${device.id}/config`, 'PUT', { config: { ...DEFAULT_CONFIG, dnsMode: 'family' }, revision: 1 }, cookie);
  const state = (await r.json()).device;
  assert.equal(state.config.dnsMode, 'family');
  assert.equal(state.privacy.hostname, 'dns.adguard-dns.com'); assert.equal(state.privacy.active, true);
  assert.ok(state.privacySeen > 0);
  const unauthorized = await request('/device/poll', 'POST', { appliedRevision: 1, privacy }, cookie);
  assert.equal(unauthorized.status, 401);
});
test('invalid DNS reports are rejected without fabricating counters or modifying status', async t => {
  const { request, paired } = fixture(t), { cookie, device } = await paired();
  for (const privacy of [
    { supported: true, active: 'true', hostname: '', settingsAvailable: false },
    { supported: false, active: true, hostname: '', settingsAvailable: false },
    { supported: true, active: true, hostname: 'https://dns.example.com', settingsAvailable: true },
  ]) assert.equal((await request('/device/poll', 'POST', { appliedRevision: 1, privacy }, undefined, device.token)).status, 400);
  const state = await (await request(`/devices/${device.id}`, 'GET', undefined, cookie)).json();
  assert.equal(state.device.privacy, null);
  const report = validatePrivacyReport({ supported: true, active: false, hostname: '', settingsAvailable: true, adsBlocked: 999999 });
  assert.equal(report.adsBlocked, undefined);
});
test('older layouts without privacy fields still sync with no DNS preference', async t => {
  const { request, paired, db } = fixture(t), { cookie, device } = await paired();
  const legacy = { ...DEFAULT_CONFIG }; delete legacy.dnsMode; delete legacy.dnsHostname;
  await db.prepare('UPDATE devices SET config = ? WHERE id = ?').bind(JSON.stringify(legacy), device.id).run();
  const poll = await (await request('/device/poll', 'POST', { appliedRevision: 1 }, undefined, device.token)).json();
  assert.equal(poll.config.dnsMode, 'off'); assert.equal(poll.config.dnsHostname, '');
  const session = await (await request('/session', 'GET', undefined, cookie)).json();
  assert.equal(session.devices[0].config.dnsMode, 'off');
});
test('unlinking also removes the TV DNS report', async t => {
  const { request, paired, db } = fixture(t), { cookie, device } = await paired();
  await request('/device/poll', 'POST', { appliedRevision: 1, privacy: { supported: true, active: false, hostname: '', settingsAvailable: true } }, undefined, device.token);
  await request(`/devices/${device.id}`, 'DELETE', undefined, cookie);
  assert.equal((await db.prepare('SELECT COUNT(*) AS total FROM device_privacy').first()).total, 0);
});
