'use client';
import { useEffect, useState, type CSSProperties } from 'react';
import { Tv, Settings2, Wifi, ArrowRightToLine } from 'lucide-react';
import { themes, sampleApps, wallpaperUrl, type LayoutConfig, type TVApp } from './model';
export function AppMark({ app, small = false }: { app: TVApp; small?: boolean }) {
  const text = app.label.toLowerCase(), style = text.includes('youtube') ? 'youtube' : text.includes('netflix') ? 'netflix' : text.includes('prime') ? 'prime' : text.includes('spotify') ? 'spotify' : text.includes('disney') ? 'disney' : 'generic';
  return <span className={`app-mark ${style} ${small ? 'small' : ''}`} aria-hidden="true">{style === 'youtube' ? <span className="youtube-play">▶</span> : style === 'netflix' ? 'N' : style === 'prime' ? <span>prime<span className="prime-smile">⌣</span></span> : style === 'spotify' ? <span className="spotify-symbol">≋</span> : style === 'disney' ? 'Disney+' : app.label.slice(0, 2)}</span>;
}

export function TVPreview({config,apps,full=false,local=false,focusedApp,compact=false}:{config:LayoutConfig;apps:TVApp[];full?:boolean;local?:boolean;focusedApp?:string;compact?:boolean}) {
  const theme=config.themePack||themes.find(t=>t.id===config.theme)||themes[0];
  const [now,setNow]=useState<Date|null>(null),[focus,setFocus]=useState<string>();
  useEffect(()=>{setNow(new Date());if(compact)return;const timer=setInterval(()=>setNow(new Date()),10000);return()=>clearInterval(timer);},[compact]);
  useEffect(()=>setFocus(undefined),[focusedApp]);
  const hour=now?.getHours()??20, greeting=hour<5?'Good night':hour<12?'Good morning':hour<17?'Good afternoon':hour<22?'Good evening':'Good night';
  const time=now?.toLocaleTimeString('en',{hour:'numeric',minute:'2-digit',hour12:config.clockFormat==='12'})||'8:24 PM';
  const date=now?`${now.toLocaleDateString('en',{weekday:'long'})} ${now.getDate()} ${now.toLocaleDateString('en',{month:'long'})}`:'Wednesday 11 November';
  const visible=apps.filter(a=>!config.hiddenApps.includes(a.package) && (a.onHome!==false || config.dockApps.includes(a.package)));
  const dock=config.dockApps.length?config.dockApps.map(p=>visible.find(a=>a.package===p)).filter((a):a is TVApp=>!!a):visible.slice(0,config.columns);
  const rest=visible.filter(a=>!dock.some(d=>d.package===a.package)).slice(0,config.columns);
  const selected=visible.find(a=>a.package===(focus||focusedApp))||dock[0];
  const photo=config.themePack;
  const album=photo?.wallpapers,interval=photo?.wallpaperInterval||300;
  const frame=album?.length?Math.floor((now?.getTime()??Date.now())/(interval*1000))%album.length:0;
  const wallpaper=wallpaperUrl(photo,local,frame);
  const style={'--theme-a':theme.colors[0],'--theme-b':theme.colors[1],'--theme-c':theme.colors[2],'--columns':config.columns,'--dock-opacity':(config.themePack?.dockOpacity??100)/100,fontFamily:config.themePack?.font==='serif'?'Georgia,serif':config.themePack?.font==='clean'?'Arial,sans-serif':'Outfit,sans-serif',backgroundImage:wallpaper?`url("${wallpaper}")`:`linear-gradient(135deg,${theme.colors.join(',')})`} as CSSProperties;
  const tile=(app:TVApp)=>{
    const className=`native-tile ${selected?.package===app.package?'focused':''}`;
    const inDock=(!config.themePack?.layout||config.themePack.layout==='dock')&&dock.some(a=>a.package===app.package);
    const content=<><span>{local&&app.artwork?<img src={app.artwork} alt={app.label} loading="lazy" onError={e=>{e.currentTarget.style.display='none';}}/>:<AppMark app={app}/>}</span>{!inDock&&<small className="native-grid-label">{app.label}</small>}</>;
    return compact?<span key={app.package} className={className}>{content}</span>:<button key={app.package} type="button" className={className} aria-label={`Preview focus on ${app.label}`} onClick={()=>setFocus(app.package)}>{content}</button>;
  };
  return <div className={`tv-screen native-preview ${full?'full':''} ${compact?'compact':''} layout-${config.themePack?.layout||'dock'} dock-${config.themePack?.dockStyle||'glass'} ${selected&&!dock.some(a=>a.package===selected.package)?'grid-focus':''}`} style={style} aria-hidden={compact||undefined}>
    <div className="native-header"><div className="native-clock-block">{config.showGreeting&&<div className="native-greeting">{greeting}{config.greeting?`, ${config.greeting}`:''}</div>}<div className="native-time-date">{config.showClock&&<div className="native-time">{time.replace(/\s[AP]M$/,'')}<small>{time.match(/[AP]M$/)?.[0]}</small></div>}{config.showDate&&<div className={`native-date ${config.showClock?'beside-clock':''}`}>{date}</div>}</div></div><div className="native-header-actions"><span><ArrowRightToLine/>{!config.themePack?.iconOnlyHeader&&'Inputs'}</span><span><Wifi/>{!config.themePack?.iconOnlyHeader&&'WiFi'}</span><span><Settings2/>{!config.themePack?.iconOnlyHeader&&'Settings'}</span></div></div>
    {config.showStats&&<div className="native-stats">Device statistics appear here</div>}
    <div className="native-focused-name">{(!config.themePack?.layout||config.themePack.layout==='dock')&&selected&&dock.some(a=>a.package===selected.package)?selected.label:''}</div><div className="native-dock">{dock.map(tile)}</div><div className="native-next-row">{rest.map(tile)}</div>
  </div>;
}
