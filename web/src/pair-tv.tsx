'use client';
import { useEffect, useState } from 'react';
import { ArrowRight, Check, Link2, LoaderCircle, ShieldCheck, Tv } from 'lucide-react';
import { api, type Device } from './model';

export default function PairTV() {
  const [code, setCode] = useState('');
  const [ready, setReady] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [device, setDevice] = useState<Device | null>(null);
  useEffect(() => {
    const value = new URLSearchParams(window.location.search).get('code') || '';
    if (value) setCode(value.toUpperCase().replace(/[\s-]/g, ''));
    window.history.replaceState(null, '', '/pair');
    api('/session').then(() => setReady(true)).catch(() => setError('We could not reach Room. Keep your phone on the same WiFi as your TV and try again.'));
  }, []);
  async function connect() {
    setBusy(true); setError('');
    try {
      const result = await api<{ device: Device }>('/pair', { method: 'POST', body: JSON.stringify({ code }) });
      setDevice(result.device);
    } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  }
  return <div className="quick-pair-shell"><a href="/" className="wordmark"><span className="brand-icon"><Tv size={23} /></span>room<span className="brand-dot">.</span></a><main className="quick-pair-card"><div className="dialog-icon">{device ? <Check size={27} /> : <Tv size={27} />}</div><div className="eyebrow">{device ? 'MAKE YOURSELF AT HOME' : 'ONE LITTLE CONNECTION'}</div><h1>{device ? 'You’re connected.' : 'Hello, big screen.'}</h1><p>{device ? `${device.name} is ready. Your browser is now its remote for themes, favourites and the little details.` : 'Connect this TV to your browser, then make its home screen yours.'}</p>{!device && <div className="quick-pair-explainer"><ShieldCheck size={20} /><span>No account needed. Only connect if you just scanned this QR code from your own TV.</span></div>}{error && <div className="inline-error" role="alert">{error}</div>}{device ? <a className="button primary modal-submit" href={`/?tv=${encodeURIComponent(device.id)}`}>Make it mine<ArrowRight size={17} /></a> : <button className="button primary modal-submit" disabled={!ready || busy || !/^[A-HJ-NP-Z2-9]{8}$/.test(code)} onClick={connect}>{busy || !ready ? <LoaderCircle className="spin" size={17} /> : <Link2 size={17} />}Connect this TV<ArrowRight size={17} /></button>}{!device && !code && <p className="pair-hint">Scan the QR code on your TV again, or enter its code from the editor.</p>}<p className="quick-pair-footer">One scan. No passwords. Your kind of TV.</p></main></div>;
}
