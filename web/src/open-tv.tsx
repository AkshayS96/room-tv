'use client';
import {useEffect,useRef,useState} from 'react';
import {ArrowRight,LoaderCircle,QrCode,Search,Tv,Wifi,X} from 'lucide-react';
import {tvAddress} from '../server/tv-address.mjs';
import {searchTargets,foundTV,peerTargets} from '../server/browser-discovery.mjs';
type TV={url:string;name:string;id?:string;online?:boolean};
const key='room-saved-tvs';
function validTV(value:TV):TV{return {url:tvAddress(value.url),name:typeof value.name==='string'?value.name.slice(0,48):'My TV',id:typeof value.id==='string'?value.id.slice(0,64):undefined};}
export default function OpenTV(){
  const [saved,setSaved]=useState<TV[]>([]),[found,setFound]=useState<TV[]>([]),[busy,setBusy]=useState(false),[checked,setChecked]=useState(false),[message,setMessage]=useState(''),[qr,setQr]=useState(false);
  const lock=useRef(false),mounted=useRef(true),searchAbort=useRef<AbortController|null>(null);
  useEffect(()=>{mounted.current=true;try{const data=JSON.parse(localStorage.getItem(key)||'[]'),old=JSON.parse(localStorage.getItem('room-recent-tv-addresses')||'[]');const items=[...(Array.isArray(data)?data:[]),...(Array.isArray(old)?old.map(url=>({url,name:'My TV'})):[])].flatMap(item=>{try{return[validTV(item)];}catch{return[];}});setSaved([...new Map(items.map(item=>[item.url,item])).values()].slice(0,8));}catch{}return()=>{mounted.current=false;searchAbort.current?.abort();};},[]);
  function remember(tv:TV){const next=[validTV(tv),...saved.filter(item=>item.url!==tv.url&&(!tv.id||item.id!==tv.id))].slice(0,8);try{localStorage.setItem(key,JSON.stringify(next));}catch{}setSaved(next);}
  function open(tv:TV){if(tv.id&&!tv.online){void find(false,tv.id);return;}try{const item=validTV(tv);remember(item);window.location.assign(item.url);}catch{setMessage('Check the address shown in Room Studio on your TV.');}}
  async function find(wide=false,requestedId?:string){
    if(lock.current)return;lock.current=true;setBusy(true);setChecked(false);setMessage('');setFound([]);
    const controller=new AbortController();searchAbort.current=controller;let timedOut=false,denied=false;
    const deadline=setTimeout(()=>{timedOut=true;controller.abort();},30000);
    const results:TV[]=[],peers:string[]=[];const probed=new Set<string>();
    async function networkPermission(){if(window.location.protocol!=='https:')return 'unknown';try{return (await navigator.permissions.query({name:'local-network' as PermissionName})).state;}catch{return 'unknown';}}
    async function probe(url:string,timeout:number){if(probed.has(url)||controller.signal.aborted)return;probed.add(url);try{
      const response=await fetch(`${url}/api/discovery`,{mode:'cors',credentials:'omit',cache:'no-store',redirect:'error',signal:AbortSignal.any([controller.signal,AbortSignal.timeout(timeout)]),targetAddressSpace:'local'} as RequestInit);
      if(!response.ok)return;const data=await response.json(),tv=foundTV(data,url);if(!tv)return;peers.push(...peerTargets(data));
      if(!results.some(item=>item.id===tv.id)){results.push({...tv,online:true});if(mounted.current)setFound([...results]);}
    }catch{}}
    try{
      const permission=await networkPermission();if(permission==='denied'){denied=true;return;}
      const targets=searchTargets(window.location.origin,saved.map(tv=>tv.url));
      const primary=[...targets.known];
      if(primary.length&&permission==='prompt'){await probe(primary.shift()!,25000);}
      if((await networkPermission())==='denied'){denied=true;return;}
      async function group(urls:string[],timeout:number){let index=0;async function worker(){while(index<urls.length&&!controller.signal.aborted)await probe(urls[index++],timeout);}await Promise.all(Array.from({length:8},worker));}
      await group(primary,2200);
      if(!results.length)await group(targets.aliases,1000);
      if(wide&&!results.length)await group(targets.fallback,850);
      // One reachable TV can describe other Room TVs it hears through Bonjour.
      let count=0;while(peers.length&&count<32&&!controller.signal.aborted){const batch=peers.splice(0,8);count+=batch.length;await group(batch,1800);}

    }finally{
      clearTimeout(deadline);searchAbort.current=null;lock.current=false;
      if(mounted.current){setBusy(false);setChecked(true);
        const chosen=requestedId?results.find(tv=>tv.id===requestedId):null;
        if(chosen){open(chosen);}
        else if(denied){setMessage('Allow local network access in your browser’s site settings, or scan the QR on your TV.');setQr(true);}
        else if(!results.length&&(!controller.signal.aborted||timedOut)){setMessage('We couldn’t find your TV automatically. Let’s connect from the TV screen.');setQr(true);}
        else if(requestedId){setMessage('That saved TV wasn’t found. Scan the QR on its screen to open the right one.');setQr(true);}

      }
    }
  }
  const remaining=saved.filter(tv=>!found.some(item=>item.url===tv.url||item.id&&item.id===tv.id));
  return <section id="connect" className="public-connect public-section"><div className="connect-intro"><span className="public-kicker"><Wifi size={17}/>ALREADY HAVE ROOM?</span><h2>Your TV.<br/><em>Right here.</em></h2><p>Same WiFi? Let’s find your TV and make it yours.</p><div className="connect-doodle" aria-hidden="true"><span>you</span><span>•••</span><Tv size={46}/></div></div><div className="connect-card"><div className="connect-card-heading"><span className="connect-icon"><Tv size={26}/></span><div><h3>Open my TV</h3><p>Room needs to be installed on your TV.</p></div></div><button className="button primary find-tv" onClick={()=>{if(busy)searchAbort.current?.abort();else void find();}}>{busy?<LoaderCircle size={20} className="public-spin"/>:<Search size={20}/>} {busy?'Stop searching':checked?'Look again':'Find my TV'}{!busy&&<ArrowRight size={19}/>}</button><p className="permission-hint">{busy&&typeof window!=='undefined'&&window.location.protocol==='https:'?'Allow local network access if your browser asks.':'Same WiFi. No code or sign in.'}</p><div aria-live="polite" aria-busy={busy}>{found.map(tv=><button className="found-tv" key={tv.id} onClick={()=>open(tv)}><span className="found-tv-icon"><Tv size={23}/></span><span><strong>{tv.name}</strong><small><i/>Found on your network{found.length>1?' · '+new URL(tv.url).hostname:''}</small></span><ArrowRight size={20}/></button>)}</div>{remaining.length>0&&<div className="saved-tvs"><h4>Your saved TVs</h4>{remaining.map(tv=><div key={tv.url}><button onClick={()=>open(tv)}><Tv size={18}/><span>{tv.name}<small>Last opened · {tv.url.replace('http://','')}</small></span><ArrowRight size={17}/></button><button className="forget-tv" aria-label={`Forget ${tv.name}`} onClick={()=>{const next=saved.filter(item=>item.url!==tv.url);setSaved(next);try{localStorage.setItem(key,JSON.stringify(next));localStorage.removeItem('room-recent-tv-addresses');}catch{}}}><X size={17}/></button></div>)}</div>}<button className="connect-help" onClick={()=>{setMessage('');setQr(true);}}>Need help connecting?</button></div>{qr&&<QRHelp close={()=>setQr(false)} open={value=>open({url:value,name:'My TV'})} message={message} wider={()=>{setQr(false);void find(true);}}/>}</section>;
}

function QRHelp({close,open,message,wider}:{close:()=>void;open:(address:string)=>void;message:string;wider:()=>void}){
  const dialog=useRef<HTMLDialogElement>(null),[address,setAddress]=useState('');
  useEffect(()=>{const element=dialog.current;element?.showModal();return()=>element?.close();},[]);
  return <dialog ref={dialog} className="public-modal" aria-labelledby="qr-title" onCancel={close} onClick={e=>{if(e.target===e.currentTarget){const bounds=e.currentTarget.getBoundingClientRect();if(e.clientX<bounds.left||e.clientX>bounds.right||e.clientY<bounds.top||e.clientY>bounds.bottom)close();}}}><button className="public-modal-close" onClick={close} aria-label="Close connection help" autoFocus><X size={23}/></button><span className="connect-icon"><QrCode size={30}/></span><h3 id="qr-title">Let’s get connected.</h3>{message&&<p className="connection-help-message">{message}</p>}<ol><li>Open <strong>Room Studio</strong> from your TV’s apps.</li><li>Scan the QR on the TV with your phone’s camera.</li><li>Tap the link to open your TV’s editor.</li></ol><p>Keep your phone on the same WiFi as your TV.</p><details className="connection-help-manual"><summary>Using a laptop?</summary><form onSubmit={e=>{e.preventDefault();open(address);}}><label htmlFor="tv-address">Enter the address shown on your TV</label><div><input id="tv-address" type="text" inputMode="url" autoCapitalize="none" autoCorrect="off" spellCheck={false} value={address} onChange={e=>setAddress(e.target.value)} placeholder="Address from Room Studio" required/><button type="submit" aria-label="Open TV address"><ArrowRight size={21}/></button></div></form><button className="connect-wide-search" onClick={wider}>Search more addresses<ArrowRight size={15}/></button></details><button className="button primary" onClick={close}>Got it<ArrowRight size={18}/></button></dialog>;
}
