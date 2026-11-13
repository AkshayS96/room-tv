'use client';
import { useEffect, useState } from 'react';
import { Monitor, Play, Square, ArrowLeft, LoaderCircle } from 'lucide-react';
import { api, defaults, sampleApps, type LayoutConfig } from './model';
import { TVPreview } from './tv-preview';
import PairingQR, { type QRMatrix } from './qr';

interface Simulated { id: string; token: string; code: string; expiresAt: number; pairingUrl: string; qr: QRMatrix }
export default function Simulator() {
  const [device, setDevice] = useState<Simulated | null>(null);
  const [config, setConfig] = useState<LayoutConfig>(defaults);
  const [revision, setRevision] = useState(0);
  const [paired, setPaired] = useState(false);
  const [error, setError] = useState('');
  const [busy, setBusy] = useState(false);
  useEffect(() => {
    if (!device) return;
    let alive = true;
    let applied = 0;
    const poll = async () => {
      try {
        const response = await api<{ paired: boolean; revision: number; config: LayoutConfig }>('/device/poll', { method: 'POST', headers: { Authorization: `Bearer ${device.token}` }, body: JSON.stringify({ appliedRevision: applied, apps: sampleApps }) });
        if (!alive) return;
        setPaired(response.paired); setError('');
        if (response.paired) { setConfig(response.config); setRevision(response.revision); applied = response.revision; }
      } catch (e) { if (alive) setError((e as Error).message); }
    };
    poll(); const timer = setInterval(poll, 3000);
    return () => { alive = false; clearInterval(timer); };
  }, [device]);
  async function start() {
    setBusy(true); setError('');
    try { const result = await api<Simulated>('/devices/register', { method: 'POST', body: JSON.stringify({ name: 'Simulated TV', apps: sampleApps }) }); setDevice(result); }
    catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }
  async function stop() {
    setBusy(true);
    try { if (device) await api('/device/disconnect', { method: 'POST', headers: { Authorization: `Bearer ${device.token}` }, body: '{}' }); setDevice(null); setPaired(false); setRevision(0); }
    catch (e) { setError((e as Error).message); }
    finally { setBusy(false); }
  }
  return <main className="simulator"><a className="text-button" href="/"><ArrowLeft size={15} />Back to Room Studio</a><div className="page-heading"><div><div className="eyebrow">LOCAL DEVELOPMENT TOOL</div><h1>A TV, without the TV.</h1><p>This simulator uses the real pairing and configuration API. It is not a physical device.</p></div></div>{error && <div className="error-banner" role="alert">{error}</div>}
    <div className="simulator-controls">{!device ? <button className="button primary" disabled={busy} onClick={start}>{busy ? <LoaderCircle size={16} /> : <Play size={16} />}Start simulated TV</button> : <><span className={`status-pill ${paired ? 'online' : 'preview'}`}><span />{paired ? `Connected · applied revision ${revision}` : 'Waiting for pairing'}</span>{!paired && <div><label>Enter this code in Room Studio</label><PairingQR qr={device.qr} /><a className="sim-pair-link" href={device.pairingUrl} target="_blank" rel="noreferrer">Open pairing on this device →</a><strong className="sim-code">{device.code.slice(0, 4)}-{device.code.slice(4)}</strong><small>Expires in 10 minutes. Keep this tab open.</small></div>}<button className="button secondary" disabled={busy} onClick={stop}><Square size={15} />Stop and unlink simulator</button></>}</div>
    <div className="tv-frame"><TVPreview config={config} apps={sampleApps} /></div><p className="field-hint">After pairing in another tab, apply a theme in the editor. This screen should update and confirm its revision. Stop the simulator when finished to remove its test device.</p>
  </main>;
}
