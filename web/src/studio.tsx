'use client';

import { useEffect, useRef, useState, type CSSProperties, type ReactNode } from 'react';
import { ArrowDown, ArrowLeft, ArrowRight, ArrowUp, Check, ChevronDown, CircleHelp, Clock3, Download, ExternalLink, Eye, GripVertical, House, ImagePlus, Info, LayoutGrid, Link2, LoaderCircle, Monitor, MoreHorizontal, Palette, Plus, Radio, RotateCcw, Settings2, ShieldCheck, SlidersHorizontal, Smartphone, Sparkles, Tv, Unplug, Wifi, X } from 'lucide-react';
import { api, defaults, sampleApps, themes, wallpaperUrl, type Device, type LayoutConfig, type TVApp } from './model';
import {SettingsPage} from './settings-page';
import {Feedback} from './feedback';
import {Help} from './help';
import {ParentAccess} from './tv-controls';
import {WallpaperUpload,jobResult} from './wallpaper-upload';
import { AppMark, TVPreview } from './tv-preview';
import { CleanupPanel, ThemeLibrary } from './maintenance-panels';
import { validateConfig } from '../server/config.mjs';

type Page = 'studio' | 'settings' | 'themes' | 'cleanup';
type Modal = 'pair' | 'apps' | 'about' | null;
const same = (a: LayoutConfig, b: LayoutConfig) => JSON.stringify(a) === JSON.stringify(b);
const storageKey = 'room-preview-layout-v1';

function Toggle({ label, description, value, onChange }: { label: string; description?: string; value: boolean; onChange: (value: boolean) => void }) {
  return <div className="toggle-row"><div><span>{label}</span>{description && <p>{description}</p>}</div><button type="button" className={`toggle ${value ? 'on' : ''}`} role="switch" aria-checked={value} aria-label={label} onClick={() => onChange(!value)}><span /></button></div>;
}
function Dialog({ title, subtitle, children, close,wide=false }: { title: ReactNode; subtitle?: string; children: ReactNode; close: () => void;wide?:boolean }) {
  const ref = useRef<HTMLDivElement>(null);
  const closeRef = useRef(close);
  closeRef.current = close;
  useEffect(() => {
    const previous = document.activeElement as HTMLElement;
    const dialog = ref.current;
    const focusable = () => [...(dialog?.querySelectorAll<HTMLElement>('button:not([disabled]), input, select, a[href], [tabindex="0"]') || [])];
    focusable()[0]?.focus();
    const key = (e: KeyboardEvent) => {
      if(document.querySelector('dialog[open]'))return;
      if (e.key === 'Escape') closeRef.current();
      if (e.key === 'Tab') {
        const items = focusable();
        if (e.shiftKey && document.activeElement === items[0]) { e.preventDefault(); items.at(-1)?.focus(); }
        if (!e.shiftKey && document.activeElement === items.at(-1)) { e.preventDefault(); items[0]?.focus(); }
      }
    };
    document.addEventListener('keydown', key); document.body.style.overflow = 'hidden';
    return () => { document.removeEventListener('keydown', key); document.body.style.overflow = ''; previous?.focus(); };
  }, []);
  return <div className="modal-backdrop" onMouseDown={e => { if (e.target === e.currentTarget) close(); }}><div className={`dialog ${wide?'dialog-wide':''}`} role="dialog" aria-modal="true" aria-labelledby="dialog-title" ref={ref}><button className="icon-button close" onClick={close} aria-label="Close dialog"><X size={20} /></button><div className="dialog-icon"><Tv size={26} /></div><h2 id="dialog-title">{title}</h2>{subtitle && <p className="dialog-subtitle">{subtitle}</p>}{children}</div></div>;
}
export default function Studio({ local = false }: { local?: boolean }) {
  const [page, setPage] = useState<Page>('studio');
  const [device, setDevice] = useState<Device>();
  const [draft, setDraft] = useState<LayoutConfig>({ ...defaults });
  const [saved, setSaved] = useState<LayoutConfig>({ ...defaults });
  const [revision, setRevision] = useState(1);
  const [ready, setReady] = useState(!local);
  const [connected,setConnected]=useState(!local);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [toast, setToast] = useState('');
  const [activeTab, setActiveTab] = useState('Appearance');
  const [modal, setModal] = useState<'apps'|'wallpaper' | null>(null);
  const [fullPreview, setFullPreview] = useState(false);
  const [connectionOpen,setConnectionOpen]=useState(false);
  const [appSearch, setAppSearch] = useState('');
  const [rename, setRename] = useState('');
  const preview = !local, apps = preview ? sampleApps : device?.apps || [], dirty = !same(draft, saved);
  const unsaved=useRef(false);unsaved.current=dirty;const interacting=useRef(false);interacting.current=dirty||modal!==null||busy;const editorVersion=useRef<number|null>(null);
  const current = device;
  const previewDraft=device?.kids?.enabled?{...draft,dockApps:[...device.kids.apps,'com.room.tv'].slice(0,draft.columns),hiddenApps:[]}:draft;
  function accept(next: Device) { if(editorVersion.current===null)editorVersion.current=next.editorVersion??null;setDevice(next); setDraft(next.config); setSaved(next.config); setRevision(next.revision); }
  async function load() {
    try { const data = await api<{ devices: Device[] }>('/session'); if (!data.devices[0]) throw new Error('Open Room on your TV, then reload this page.'); accept(data.devices[0]); setConnected(true); setError(''); setReady(true); }
    catch (e) { setError((e as Error).message); setReady(true); }
  }
  useEffect(() => {
    if (local) { void load(); return; }
    try { const stored = localStorage.getItem(storageKey); if (stored) { const config = validateConfig(JSON.parse(stored)) as LayoutConfig; setDraft(config); setSaved(config); } } catch {}
  }, []);
  useEffect(() => {
    if (!local || !ready) return;
    let alive = true;
    let missed=0;
    const refresh = () => { if (!document.hidden) api<{devices: Device[]}>('/session').then(data => { if (alive && data.devices[0]) {if(editorVersion.current&&data.devices[0].editorVersion&&editorVersion.current!==data.devices[0].editorVersion&&!interacting.current){window.location.reload();return;}setDevice(data.devices[0]);if(!interacting.current)accept(data.devices[0]);missed=0;setConnected(true);} }).catch(() => {if(alive&&++missed>=3)setConnected(false);}); };
    const timer = setInterval(refresh, 12000); window.addEventListener('focus', refresh);window.addEventListener('room-parent-updated',refresh);
    return () => { alive = false; clearInterval(timer); window.removeEventListener('focus', refresh);window.removeEventListener('room-parent-updated',refresh); };
  }, [local, ready]);
  useEffect(()=>{const show=(event:Event)=>setToast((event as CustomEvent<string>).detail);window.addEventListener('room-notice',show);return()=>window.removeEventListener('room-notice',show);},[]);
  useEffect(() => { if (!toast) return; const timer = setTimeout(() => setToast(''), 3000); return () => clearTimeout(timer); }, [toast]);
  function change<K extends keyof LayoutConfig>(key: K, value: LayoutConfig[K]) { setDraft(d => ({...d, [key]: value})); setError(''); }
  async function apply(only?: (keyof LayoutConfig)[]) {
    setBusy(true); setError('');
    try {
      const config = validateConfig(draft) as LayoutConfig;
      if (preview) { localStorage.setItem(storageKey, JSON.stringify(config)); setSaved(config); setToast('Preview saved in this browser.'); }
      else { const latest=(await api<{device:Device}>('/devices/local')).device;const merged={...latest.config};for(const key of only||Object.keys(draft) as (keyof LayoutConfig)[])if(JSON.stringify(draft[key])!==JSON.stringify(saved[key]))(merged as unknown as Record<string,unknown>)[key]=draft[key];const nextConfig=validateConfig(merged); const result = await api<{device: Device}>('/devices/local/config', {method:'PUT', body: JSON.stringify({config:nextConfig, revision:latest.revision})}); setDevice(result.device); setSaved(result.device.config); setDraft(latest => {if(!only)return same(latest,draft)?result.device.config:latest;const next={...latest};for(const key of only)(next as unknown as Record<string,unknown>)[key]=result.device.config[key];return next;}); setRevision(result.device.revision); setToast('Saved on your TV.'); }
    } catch (e) { setError((e as Error).message); } finally { setBusy(false); }
  }
  async function useTheme(pack:import('./model').ThemePack|null,theme=draft.theme):Promise<boolean>{
    setBusy(true);setError('');
    try{
      if(preview){const config={...saved,theme,themePack:pack};localStorage.setItem(storageKey,JSON.stringify(config));setSaved(config);setDraft(previous=>({...previous,theme,themePack:pack}));setToast('Theme saved');return true;}
      const latest=(await api<{device:Device}>('/devices/local')).device;
      const config=validateConfig({...latest.config,theme,themePack:pack});
      const result=await api<{device:Device}>('/devices/local/config',{method:'PUT',body:JSON.stringify({config,revision:latest.revision})});
      const hadEdits=unsaved.current;setDevice(result.device);setSaved(result.device.config);setRevision(result.device.revision);setDraft(previous=>hadEdits?{...previous,theme,themePack:pack}:result.device.config);setToast('On your TV');return true;
    }catch(e){setError((e as Error).message);return false;}finally{setBusy(false);}
  }
  async function useWallpaper(photo:import('./model').ThemePack|null):Promise<boolean>{
    setBusy(true);setError('');try{
      const latest=preview?{config:saved,revision}:(await api<{device:Device}>('/devices/local')).device;
      if((latest.config.themePack?.id||latest.config.theme)!==(saved.themePack?.id||saved.theme))throw new Error('The theme changed. Open its wallpaper editor again.');
      const base=latest.config.themePack||{version:1 as const,id:latest.config.theme,name:themes.find(t=>t.id===latest.config.theme)!.name,description:'',colors:themes.find(t=>t.id===latest.config.theme)!.colors,glow:false,dockOpacity:70};
      const pack={...base};delete pack.wallpaper;delete pack.wallpapers;delete pack.wallpaperInterval;
      if(photo?.wallpaper)pack.wallpaper=photo.wallpaper;if(photo?.wallpapers)pack.wallpapers=photo.wallpapers;if(photo?.wallpaperInterval)pack.wallpaperInterval=photo.wallpaperInterval;
      if(preview){const config={...saved,themePack:pack};setSaved(config);setDraft(previous=>({...previous,themePack:pack}));setModal(null);return true;}
      const imported=await api<{job:{id:string}}>('/themes/import',{method:'POST',body:JSON.stringify({pack})});await jobResult(imported.job.id,new AbortController().signal);
      const result=await api<{device:Device}>('/devices/local/config',{method:'PUT',body:JSON.stringify({config:{...latest.config,themePack:pack},revision:latest.revision})});
      const hadEdits=unsaved.current;setDevice(result.device);setSaved(result.device.config);setRevision(result.device.revision);setDraft(previous=>hadEdits?{...previous,themePack:pack}:result.device.config);setToast('Wallpaper changed');setModal(null);return true;
    }catch(e){setError((e as Error).message);return false;}finally{setBusy(false);}
  }
  function styleChange(key:'font'|'layout'|'dockStyle',value:string){const base=draft.themePack||{version:1 as const,id:draft.theme,name:themes.find(t=>t.id===draft.theme)!.name,description:'',colors:themes.find(t=>t.id===draft.theme)!.colors,glow:false,dockOpacity:70};change('themePack',{...base,[key]:value});}
  function reorder(index: number, delta: number) {
    const dock = draft.dockApps.length ? [...draft.dockApps] : apps.filter(a => !draft.hiddenApps.includes(a.package)).slice(0,draft.columns).map(a=>a.package);
    if (index+delta<0 || index+delta>=dock.length) return;
    [dock[index],dock[index+delta]]=[dock[index+delta],dock[index]]; change('dockApps',dock);
  }
  const dockApps = draft.dockApps.length ? draft.dockApps.map(p=>apps.find(a=>a.package===p)).filter((a):a is TVApp=>!!a) : apps.filter(a=>!draft.hiddenApps.includes(a.package)).slice(0,draft.columns);
  const labels: Record<Page,string> = {studio:'Home',themes:'Themes',cleanup:'Apps',settings:'Settings'};
  const titles: Record<Page,string> = {studio:'Make it yours',themes:'Themes',cleanup:'Manage apps',settings:'Settings'};
  if (local && !ready) return <main className="local-pair-page"><LoaderCircle className="spin"/> Opening your TV…</main>;
  if (local && !device) return <main className="local-pair-page"><section className="local-pair-card"><h1>Open Room on your TV.</h1><p>{error || 'Keep browser editing enabled in Room Studio.'}</p><button className="button primary" onClick={()=>void load()}>Try again</button></section></main>;
  return <div className="app-shell"><aside className="sidebar"><a href={local?'/':'/'} className="wordmark" aria-label="Room home"><span className="brand-icon"><Tv size={23}/></span>room<span className="brand-dot">.</span></a><nav aria-label="Main navigation">{([{id:'studio',icon:SlidersHorizontal},{id:'themes',icon:Palette},{id:'cleanup',icon:Sparkles},{id:'settings',icon:Settings2}] as const).map(item=><button key={item.id} className={page===item.id?'active':''} onClick={()=>setPage(item.id)}><item.icon size={18}/>{labels[item.id]}</button>)}</nav></aside>
    <div className="workspace"><header className="topbar"><div className="breadcrumb"><Tv size={16}/><strong>{device?.name || 'Preview TV'}</strong><span>/</span>{labels[page]}</div><div className="topbar-status"><ParentAccess local={local}/><button className={`connection-icon ${connected?'online':'offline'}`} aria-label={local?(connected?'TV connected':'TV unavailable'):'Preview mode'} title={local?(connected?'TV connected':'TV unavailable'):'Preview mode'} onClick={()=>setConnectionOpen(true)}><Wifi size={22}/><i/></button></div></header><main>
    <div className="page-heading"><div><h1>{titles[page]}</h1></div></div>
    <Feedback message={error||device?.applyError} onDismiss={()=>{setError('');if(device?.applyError)setDevice({...device,applyError:''});}} busy={busy&&page==='studio'&&modal===null?'Updating your TV':undefined}/>
    {page==='studio'&&<>{dirty&&<div className="editor-toolbar"><button className="text-button" onClick={()=>setDraft(saved)}><RotateCcw size={16}/>Reset changes</button></div>}
      <div className="editor-grid"><section className="preview-panel"><div className="section-head"><span>{draft.themePack?.name||themes.find(t=>t.id===draft.theme)?.name}</span><button className="text-button" onClick={()=>setFullPreview(true)}><Eye size={15}/>Expand preview</button></div><div className="tv-frame"><TVPreview config={previewDraft} apps={device?.kids?.enabled?apps.filter(a=>a.package==='com.room.tv'||device.kids!.apps.includes(a.package)):apps} local={local} focusedApp={device?.focusedApp}/><div className="tv-chin"><span/></div></div><div className="preview-caption"><span>Layout preview · 16:9</span><span>Made for the big screen</span></div></section>
      <section className="settings-panel"><div className="settings-title"><span className="settings-title-icon"><Settings2 size={18}/></span><div><h2>Home settings</h2></div></div><div className="tabs" role="tablist" aria-label="Customization options">{['Appearance','Apps','Clock'].map(tab=><button key={tab} role="tab" aria-selected={activeTab===tab} className={activeTab===tab?'selected':''} onClick={()=>setActiveTab(tab)}>{tab}</button>)}</div><div className="settings-content" role="tabpanel" aria-label={activeTab}>
      {activeTab==='Appearance'&&<><div className="wallpaper-setting"><label>Wallpaper</label><div className="wallpaper-thumb"><button className="wallpaper-cover" aria-label="Change wallpaper" onClick={()=>setModal('wallpaper')} style={{background:`linear-gradient(135deg,${(draft.themePack?.colors||themes.find(t=>t.id===draft.theme)!.colors).join(',')})`}}>{draft.themePack?.wallpaper?<img src={wallpaperUrl(draft.themePack,local)} alt="Current wallpaper"/>:<span>Color background</span>}</button><div className="wallpaper-hover"><button onClick={()=>setModal('wallpaper')}>Change</button>{draft.themePack?.wallpaper&&<button aria-label="Remove wallpaper" onClick={()=>void useWallpaper(null)}><X size={17}/></button>}</div></div></div>{!draft.themePack?.wallpaper&&<div className="field"><label>Background color</label><div className="color-options" role="group" aria-label="Background colors">{themes.map(color=><button key={color.id} title={color.name} aria-label={color.name} aria-pressed={JSON.stringify(draft.themePack?.colors||themes.find(t=>t.id===draft.theme)!.colors)===JSON.stringify(color.colors)} style={{background:`linear-gradient(135deg,${color.colors.join(',')})`}} onClick={()=>{const base=draft.themePack||{version:1 as const,id:draft.theme,name:themes.find(t=>t.id===draft.theme)!.name,description:'',colors:color.colors,glow:false,dockOpacity:70};change('themePack',{...base,colors:color.colors});}}/>)}</div></div>}<div className="field inline-field"><label htmlFor="home-layout">Layout</label><select id="home-layout" value={draft.themePack?.layout||'dock'} onChange={e=>styleChange('layout',e.target.value)}><option value="dock">Dock</option><option value="grid">Grid</option><option value="minimal">Minimal</option></select></div><div className="field inline-field"><label htmlFor="home-font">Font</label><select id="home-font" value={draft.themePack?.font||'rounded'} onChange={e=>styleChange('font',e.target.value)}><option value="rounded">Rounded</option><option value="clean">Clean</option><option value="serif">Serif</option></select></div><div className="field inline-field"><label htmlFor="dock-style">Dock style</label><select id="dock-style" value={draft.themePack?.dockStyle||'glass'} onChange={e=>styleChange('dockStyle',e.target.value)}><option value="glass">Glass</option><option value="none">Floating tiles</option></select></div><div className="field"><label>Apps in a row</label><div className="segmented" role="group" aria-label="Apps per row">{[4,5,6,7].map(n=><button key={n} className={draft.columns===n?'selected':''} aria-pressed={draft.columns===n} onClick={()=>setDraft(d=>({...d,columns:n,dockApps:d.dockApps.slice(0,n)}))}>{n}</button>)}</div></div></>}
      {activeTab==='Apps'&&<><div className="apps-label"><h3>Your favourites</h3><button className="text-button" onClick={()=>{setModal('apps');setAppSearch('');}}><Plus size={14}/>Choose</button></div><div className="app-list">{dockApps.map((app,index)=><div className="app-list-row" key={app.package}><GripVertical size={15}/><AppMark app={app} small/><span>{app.label}</span><button className="icon-button" aria-label={`Move ${app.label} earlier`} disabled={index===0} onClick={()=>reorder(index,-1)}><ArrowUp size={14}/></button><button className="icon-button" aria-label={`Move ${app.label} later`} disabled={index===dockApps.length-1} onClick={()=>reorder(index,1)}><ArrowDown size={14}/></button></div>)}</div><p className="field-hint">Shortcuts use apps installed on this TV.</p></>}
      {activeTab==='Clock'&&<><div className="field"><label htmlFor="greeting">Your greeting <span>OPTIONAL</span></label><input id="greeting" maxLength={40} value={draft.greeting} onChange={e=>change('greeting',e.target.value)} placeholder="Your name or a welcome"/></div><Toggle label="Greeting" value={draft.showGreeting} onChange={v=>change('showGreeting',v)}/><Toggle label="Clock" value={draft.showClock} onChange={v=>change('showClock',v)}/><Toggle label="Date" value={draft.showDate} onChange={v=>change('showDate',v)}/><div className="settings-divider"/><div className="field inline-field"><label htmlFor="clock-format">Clock format</label><select id="clock-format" value={draft.clockFormat} onChange={e=>change('clockFormat',e.target.value as '12'|'24')}><option value="12">12 hour</option><option value="24">24 hour</option></select></div></>}
      </div><div className="settings-footer"><span className={`change-state ${dirty?'unsaved':''}`}><span/>{dirty?'Unapplied changes':preview?'Saved in this browser':device?.applyError?'Display needs attention':device&&device.appliedRevision>=device.revision?'Applied on TV':'Saved, waiting for TV'}</span><button className="button primary" disabled={busy||!dirty||(local&&!connected)} onClick={()=>void apply()}>{busy?<LoaderCircle className="spin" size={16}/>:<Check size={16}/>}Apply changes</button></div></section></div></>}
    {page==='themes'&&<ThemeLibrary local={local} config={previewDraft} apps={apps} focusedApp={device?.focusedApp} active={saved.themePack} onUse={pack=>useTheme(pack)}/>}
    {page==='cleanup'&&<CleanupPanel local={local} apps={apps}/>}
    {page==='settings'&&<SettingsPage local={local} device={device} apps={apps} draft={draft} dirty={dirty} busy={busy} onChange={setDraft} onSave={()=>void apply(['dnsMode','dnsHostname'])} onReset={()=>setDraft(saved)} onDevice={next=>setDevice(next)}/>}
    </main><footer className="page-footer"><span>Made for your TV.</span></footer></div>
    {connectionOpen&&<Dialog title={local?(connected?'TV connected':'TV unavailable'):'Preview mode'} close={()=>setConnectionOpen(false)}><p className="dialog-subtitle">{local?(connected?`You’re editing ${device?.name||'your TV'}.`:'Open Room on your TV and check that you’re on the same WiFi. Your unapplied edits are kept here.'):'Changes here stay in this browser.'}</p><button className="button primary modal-submit" onClick={()=>{if(local)void api<{devices:Device[]}>('/session').then(data=>{if(data.devices[0]){setDevice(data.devices[0]);setConnected(true);setConnectionOpen(false);}}).catch(e=>setError((e as Error).message));else setConnectionOpen(false);}}>{local?'Check connection':'Got it'}</button></Dialog>}
    {toast&&<div className="toast" role="status"><Check size={16}/>{toast}</div>}
    {modal==='apps'&&<Dialog title="Choose your favourites" close={()=>setModal(null)}><div className="field"><input aria-label="Search installed apps" placeholder="Search apps" value={appSearch} onChange={e=>setAppSearch(e.target.value)}/></div><div className="app-picker">{apps.filter(a=>a.label.toLowerCase().includes(appSearch.toLowerCase())).map(app=>{const chosen=dockApps.some(a=>a.package===app.package);return <button key={app.package} className={`app-picker-row ${chosen?'chosen':''}`} disabled={!chosen&&dockApps.length>=draft.columns} onClick={()=>change('dockApps',chosen?dockApps.filter(a=>a.package!==app.package).map(a=>a.package):[...dockApps.map(a=>a.package),app.package])}><AppMark app={app} small/><span>{app.label}</span>{chosen?<Check size={17}/>:<Plus size={17}/>}</button>;})}</div><button className="button primary modal-submit" onClick={()=>setModal(null)}>Done</button></Dialog>}
    {modal==='wallpaper'&&<Dialog wide title={<span className="photo-dialog-title">Photos for {saved.themePack?.name||themes.find(t=>t.id===saved.theme)?.name}<Help title="Photo tips"><p>Choose up to 12 JPEG, PNG or WebP photos. Room crops them to fill the TV and stores them on this TV.</p><p>Albums rotate while the home screen is visible and work offline.</p></Help></span>} close={()=>setModal(null)}><WallpaperUpload local={local} onUploaded={async()=>{}} onUse={photo=>useWallpaper(photo)}/></Dialog>}
    {fullPreview&&<div className="full-preview"><button className="button secondary" onClick={()=>setFullPreview(false)}><ArrowLeft size={16}/>Back to editor</button><TVPreview config={previewDraft} apps={device?.kids?.enabled?apps.filter(a=>a.package==='com.room.tv'||device.kids!.apps.includes(a.package)):apps} local={local} focusedApp={device?.focusedApp} full/></div>}
  </div>;
}
