'use client';
import { useCallback, useEffect, useRef, useState } from 'react';
import { ArrowRight, Check, Download, Info, LoaderCircle, Monitor, RefreshCw, RotateCcw, ShieldCheck, Smartphone, Trash2, Upload, X } from 'lucide-react';
import { api, wallpaperUrl, type Device, type LayoutConfig, type ThemePack } from './model';
import { validateThemePack } from '../server/themes.mjs';
import { TVPreview } from './tv-preview';
import {jobResult} from './wallpaper-upload';
import {Help} from './help';
import {Feedback} from './feedback';
import {notify} from './notifications';
import type { TVApp } from './model';

type Job = { id?: string; kind?: string; status?: string; message?: string };
type Candidate = { package: string; name: string; detail: string; recommended: boolean; available: boolean; alreadyOff: boolean; installed: boolean; state: number };
type CleanupRun = { id: string; createdAt: number; status: string; entries: { package: string; name: string; before: number; phase: string }[] };
type Maintenance = { model: string; accessReady: boolean; accessMessage: string; verifiedAt: number; candidates: Candidate[]; history: CleanupRun[]; job: Job };
const post = <T,>(path: string, data: unknown = {}) => api<T>(path, { method: 'POST', body: JSON.stringify(data) });
const when = (time: number) => time ? new Date(time).toLocaleString([], { dateStyle: 'medium', timeStyle: 'short' }) : 'Earlier connection';

function useMaintenance(local: boolean) {
  const [state, setState] = useState<Maintenance | null>(null), [error, setError] = useState(''), [sending, setSending] = useState(false);
  const [pending, setPending] = useState<string>();
  const refresh = useCallback(async () => { if (!local) return; try { setState(await api<Maintenance>('/maintenance')); } catch { /* Connection status lives in the top bar. */ } }, [local]);
  useEffect(() => { void refresh(); const t = setInterval(() => { if (!document.hidden) void refresh(); }, 2500); return () => clearInterval(t); }, [refresh]);
  useEffect(() => {
    const job=state?.job;if(!pending||job?.id!==pending||job.status==='running')return;
    if(job.status==='failed')setError(job.message||'The app could not be updated.');
    setPending(undefined);
  }, [state?.job,pending]);
  async function act(path: string, data: unknown = {}) { setSending(true); setError(''); try { const result = await post<{ job?: Job }>(path, data); if (result.job) {setPending(result.job.id);setState(s => s ? { ...s, job: result.job! } : s);} if(path==='/access/setup')notify('Setup opened on your TV');await refresh(); } catch (e) { setError((e as Error).message); } finally { setSending(false); } }
  return { state, error, setError, running: sending || !!pending, act };
}
function Notice({error,busy}:{error:string;busy?:string}){return <Feedback message={error} busy={busy}/>;}
function PreviewOnly() { return <div className="feature-card feature-empty"><Monitor size={30} /><h2>Open your TV’s editor.</h2><p>These controls run directly on the TV. Open Room and scan its QR to manage apps.</p></div>; }

export function CleanupPanel({local}:{local:boolean}){
  const m=useMaintenance(local),[plan,setPlan]=useState<{id:string;entries:{name:string;after?:number}[]}|null>(null);
  const review=useRef<HTMLDialogElement>(null),history=useRef<HTMLDialogElement>(null);
  useEffect(()=>{if(plan)review.current?.showModal();else review.current?.close();},[plan]);
  const changes=m.state?.history.filter(run=>!['restored','rolled_back'].includes(run.status))||[];
  if(!local)return <PreviewOnly/>;
  return <><Feedback message={m.error} busy={m.running?'Updating your TV':undefined} onDismiss={()=>m.setError('')}/>
  <section className="feature-card"><div className="compact-heading"><h2>Background apps</h2><Help title="App controls"><p>Disable optional advertising, reporting and promotional apps on your TV. Enable turns them back on. Nothing is uninstalled.</p><p>Only apps reviewed for your TV model appear here. Streaming, casting, updates and core Android services are protected.</p><p>Recent changes lets you undo a change and restore its previous state.</p></Help></div>
  {m.state&&!m.state.accessReady&&<div className="access-setup"><span>Enable app controls for this TV.</span><button className="button primary" disabled={!!m.running} onClick={()=>void m.act('/access/enable')}>Connect</button><button className="text-button" onClick={()=>void m.act('/access/setup')}>Open setup on TV</button></div>}
  {m.state?.candidates.filter(c=>c.installed).map(c=><div className="app-control-row" key={c.package}><span><strong>{c.name}</strong><small>{c.detail}</small></span><span className={`feature-pill ${c.alreadyOff?'':'good'}`}>{c.alreadyOff?'Off':'On'}</span><button className="button secondary" disabled={!m.state?.accessReady||!!m.running||!!plan} onClick={async()=>{m.setError('');try{const result=await post<{plan:typeof plan}>('/apps/plan',{package:c.package,enabled:c.alreadyOff});setPlan(result.plan);}catch(e){m.setError((e as Error).message);}}}>{c.alreadyOff?'Enable':'Disable'}</button></div>)}
  {m.state?.candidates.length===0&&<p>No reviewed app list for this TV yet.</p>}
  {changes.length>0&&<div className="feature-actions"><button className="text-button" onClick={()=>history.current?.showModal()}><RotateCcw size={17}/>Recent changes</button></div>}
  </section>
  <dialog className="help-dialog" ref={review} onCancel={()=>setPlan(null)}><header><h2>{plan?.entries[0]?.after===1?'Enable':'Disable'} {plan?.entries[0]?.name}?</h2><button className="icon-button" aria-label="Close confirmation" onClick={()=>setPlan(null)}><X size={22}/></button></header><div className="feature-actions"><button className="button secondary" onClick={()=>setPlan(null)}>Cancel</button><button className="button primary" disabled={!!m.running} onClick={async()=>{if(!plan)return;const id=plan.id;setPlan(null);await m.act('/cleanup/apply',{planId:id});}}>Confirm</button></div></dialog>
  <dialog className="help-dialog" ref={history}><header><h2>Recent changes</h2><button className="icon-button" aria-label="Close recent changes" onClick={()=>history.current?.close()}><X size={22}/></button></header>{changes.slice().reverse().map(run=><div className="app-control-row" key={run.id}><span><strong>{run.entries.map(e=>e.name).join(', ')}</strong><small>{when(run.createdAt)}</small></span><button className="button secondary" disabled={!!m.running} onClick={()=>{history.current?.close();void m.act(`/cleanup/history/${run.id}`);}}>Undo</button></div>)}</dialog></>;
}

export function ThemeLibrary({local,active,onUse,config,apps,focusedApp}:{local:boolean;active:ThemePack|null;onUse:(pack:ThemePack)=>Promise<boolean>;config:LayoutConfig;apps:TVApp[];focusedApp?:string}){
  const [tab,setTab]=useState('Themes'),[catalog,setCatalog]=useState<ThemePack[]>([]),[installed,setInstalled]=useState<{pack:ThemePack}[]>([]),[url,setUrl]=useState(''),[error,setError]=useState(''),[busy,setBusy]=useState('');
  useEffect(()=>{let alive=true;let timer:ReturnType<typeof setTimeout>|undefined;
    async function refresh(){try{if(local){const data=await api<{catalog:ThemePack[];installed:{pack:ThemePack}[];catalogRefreshing:boolean}>('/themes');if(!alive)return;setCatalog(data.catalog);setInstalled(data.installed);if(data.catalogRefreshing)timer=setTimeout(refresh,1000);}else{const data=await(await fetch('/api/public/themes')).json();if(alive)setCatalog(data.themes);}}catch(e){if(alive)setError((e as Error).message);}}
    void refresh();return()=>{alive=false;clearTimeout(timer);};
  },[local]);
  const refresh=async()=>{if(local){const data=await api<{catalog:ThemePack[];installed:{pack:ThemePack}[]}>('/themes');setCatalog(data.catalog);setInstalled(data.installed);}};
  const all=[...installed.map(i=>{const base=catalog.find(t=>t.id===i.pack.id);return {...(base?{layout:base.layout,font:base.font,dockStyle:base.dockStyle,iconOnlyHeader:base.iconOnlyHeader}:{}),...i.pack};}),...catalog.filter(p=>!installed.some(i=>i.pack.id===p.id))].sort((a,b)=>Number(!!b.wallpaper)-Number(!!a.wallpaper));
  const current=(pack:ThemePack)=>active?.id===pack.id&&(active?.font||'rounded')===(pack.font||'rounded')&&(active?.layout||'dock')===(pack.layout||'dock')&&(active?.dockStyle||'glass')===(pack.dockStyle||'glass');
  async function work(key:string,action:()=>Promise<void>){setBusy(key);setError('');try{await action();}catch(e){setError((e as Error).message);}finally{setBusy('');}}
  async function use(pack:ThemePack){await work(pack.id,async()=>{let chosen=pack;if(local&&!installed.some(i=>i.pack.id===pack.id)){const result=await post<{job:{id:string}}>('/themes/install',{id:pack.id});const job=await jobResult(result.job.id,new AbortController().signal);if(!job.pack)throw new Error('The theme did not finish downloading.');chosen=job.pack;await refresh();}await onUse(chosen);});}
  return <><div className="section-tabs" role="tablist" aria-label="Wallpaper sections">{['Themes','Import'].map(t=><button role="tab" aria-selected={tab===t} key={t} className={tab===t?'active':''} onClick={()=>setTab(t)}>{t}</button>)}</div><Notice error={error} busy={busy?'Adding your theme':undefined}/>
    {tab==='Themes'&&<div className="theme-library-grid">{all.map(pack=><article className={`theme-library-card ${current(pack)?'current':''}`} key={pack.id}><div className="theme-native-preview"><TVPreview config={{...config,themePack:pack}} apps={apps} local={local&&installed.some(i=>i.pack.id===pack.id)} focusedApp={focusedApp} compact/></div><div className="theme-library-body"><h3>{pack.name}</h3><small className="theme-style-label">{pack.layout||'dock'} · {pack.font||'rounded'}</small><div className="feature-actions"><button className="button primary" disabled={!!busy||current(pack)} onClick={()=>void use(pack)}>{current(pack)?<><Check size={18}/>On your TV</>:busy===pack.id?<><LoaderCircle size={18} className="spin"/>Adding…</>:<>Use theme<ArrowRight size={18}/></>}</button></div></div></article>)}</div>}
    {tab==='Import'&&<section className="feature-card theme-download"><div className="compact-heading"><h2>Add a theme</h2><Help title="Importing themes"><p>Import a Room JSON theme file, paste a direct theme link, or use the themes from Room’s public library. New themes appear automatically when you open Themes.</p></Help></div><label className="button secondary"><Upload size={18}/>Choose theme file<input type="file" accept=".json,application/json" hidden disabled={!local||!!busy} onChange={e=>{const file=e.target.files?.[0];if(!file)return;void work('import',async()=>{if(file.size>24576)throw new Error('Choose a theme file under 24 KB.');const pack=validateThemePack(JSON.parse(await file.text()));const result=await post<{job:{id:string}}>('/themes/import',{pack});await jobResult(result.job.id,new AbortController().signal);await refresh();setTab('Themes');});e.target.value='';}}/></label><form onSubmit={e=>{e.preventDefault();void work('link',async()=>{const result=await post<{job:{id:string}}>('/themes/download',{url});await jobResult(result.job.id,new AbortController().signal);await refresh();setTab('Themes');});}}><input aria-label="Theme link" value={url} onChange={e=>setUrl(e.target.value)} placeholder="Theme link"/><button className="button primary" disabled={!local||!!busy||!url.trim()}>Add theme</button></form></section>}
  </>;
}
