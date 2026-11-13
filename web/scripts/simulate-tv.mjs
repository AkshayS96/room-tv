import { randomUUID } from 'node:crypto';

const origin = (process.env.ROOM_SERVER || 'http://localhost:4317').replace(/\/$/, '');
const request = async (path, data, token) => {
  const response = await fetch(origin + '/api' + path, { method: 'POST', headers: { 'Content-Type': 'application/json', ...(token ? { Authorization: `Bearer ${token}` } : {}) }, body: JSON.stringify(data) });
  const result = await response.json(); if (!response.ok) throw new Error(result.error || 'Request failed'); return result;
};
const apps = [{ package: 'com.google.android.youtube.tv', label: 'YouTube' }, { package: 'com.netflix.ninja', label: 'Netflix' }, { package: 'com.spotify.tv.android', label: 'Spotify' }];
const device = await request('/devices/register', { name: 'Simulated TV', apps });
console.log(`SIMULATOR — not a physical TV.\nOpen ${origin} and enter code: ${device.code.slice(0, 4)}-${device.code.slice(4)}\nThis code expires in 10 minutes. Press Ctrl+C to disconnect.`);
let revision = 0, stopping = false;
const stop = async () => { stopping = true; try { await request('/device/disconnect', {}, device.token); } catch {} process.exit(0); };
process.on('SIGINT', stop); process.on('SIGTERM', stop);
while (!stopping) {
  try {
    const update = await request('/device/poll', { appliedRevision: revision, apps }, device.token);
    if (update.paired && update.revision !== revision) { revision = update.revision; console.log(`Applied revision ${revision}: ${JSON.stringify(update.config)}`); }
  } catch (error) { console.error(error.message); }
  await new Promise(resolve => setTimeout(resolve, 5000));
}
