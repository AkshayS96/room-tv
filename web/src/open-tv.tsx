'use client';
import {useEffect,useRef,useState} from 'react';
import {ArrowRight,LoaderCircle,QrCode,Search,Tv,Wifi,X} from 'lucide-react';
import {tvAddress} from '../server/tv-address.mjs';
import {searchTargets,foundTV,peerTargets} from '../server/browser-discovery.mjs';
import {connectionTarget,fetchDiscovery,localNetworkPermission} from '../server/local-network.mjs';
type TV={url:string;name:string;id?:string;online?:boolean};
const key='room-saved-tvs';
const introKey='room-connection-intro';
const targetKey='room-pending-tv';
function validTV(value:TV):TV{return {url:tvAddress(value.url),name:typeof value.name==='string'?value.name.slice(0,48):'My TV',id:typeof value.id==='string'?value.id.slice(0,64):undefined};}
export default function OpenTV(){
  const [saved,setSaved]=useState<TV[]>([]),[found,setFound]=useState<TV[]>([]),[busy,setBusy]=useState(false),[checked,setChecked]=useState(false),[message,setMessage]=useState(''),[qr,setQr]=useState(false);
  const [intro,setIntro]=useState(false),[android,setAndroid]=useState(false),[permission,setPermission]=useState('unknown'),[target,setTarget]=useState<string|null>(null);
  const permissionRef=useRef('unknown'),targetRef=useRef<string|null>(null);
  const explicitTarget=useRef(false);
  const lock=useRef(false),mounted=useRef(true),searchAbort=useRef<AbortController|null>(null);
  async function refreshPermission(){
    const state=await localNetworkPermission({secure:window.isSecureContext,permissions:navigator.permissions});
    if(mounted.current){permissionRef.current=state;setPermission(state);}return state;
  }
  useEffect(()=>{
    let active=true;
    const isAndroid=/Android/i.test(navigator.userAgent);setAndroid(isAndroid);
    const incoming=connectionTarget(window.location.hash);
    if(incoming)explicitTarget.current=true;
    let pending:string|null=null;try{pending=connectionTarget('#tv='+encodeURIComponent(sessionStorage.getItem(targetKey)||''));}catch{}
    const address=incoming||targetRef.current||pending;targetRef.current=address;setTarget(address);
    if(address)try{sessionStorage.setItem(targetKey,address);}catch{}
    if(address)history.replaceState(null,'',window.location.pathname+window.location.search+'#connect');
    void refreshPermission().then(state=>{
      if(!active)return;
      let seen=false;try{seen=sessionStorage.getItem(introKey)==='1';}catch{}
      // Android's app permission cannot be read from JavaScript, even when the
      // website permission is granted. Explain access on the first Android visit.
      if(explicitTarget.current||(address&&!seen)||(isAndroid&&!seen))setIntro(true);
    });
    const linked=()=>{
      const next=connectionTarget(window.location.hash);if(!next)return;
      targetRef.current=next;explicitTarget.current=true;setTarget(next);
      try{sessionStorage.setItem(targetKey,next);}catch{}
      history.replaceState(null,'',window.location.pathname+window.location.search+'#connect');setIntro(true);
    };
    const returned=()=>{if(document.visibilityState==='visible')void refreshPermission();};
    window.addEventListener('hashchange',linked);
    window.addEventListener('focus',returned);document.addEventListener('visibilitychange',returned);
    return()=>{active=false;window.removeEventListener('hashchange',linked);window.removeEventListener('focus',returned);document.removeEventListener('visibilitychange',returned);};
  },[]);
  useEffect(()=>{mounted.current=true;try{const data=JSON.parse(localStorage.getItem(key)||'[]'),old=JSON.parse(localStorage.getItem('room-recent-tv-addresses')||'[]');const items=[...(Array.isArray(data)?data:[]),...(Array.isArray(old)?old.map(url=>({url,name:'My TV'})):[])].flatMap(item=>{try{return[validTV(item)];}catch{return[];}});setSaved([...new Map(items.map(item=>[item.url,item])).values()].slice(0,8));}catch{}return()=>{mounted.current=false;searchAbort.current?.abort();};},[]);
  function remember(tv:TV){const next=[validTV(tv),...saved.filter(item=>item.url!==tv.url&&(!tv.id||item.id!==tv.id))].slice(0,8);try{localStorage.setItem(key,JSON.stringify(next));}catch{}setSaved(next);}
  function dismissIntro(){explicitTarget.current=false;setIntro(false);try{sessionStorage.setItem(introKey,'1');}catch{}}
  function connect(){dismissIntro();setQr(false);if(permissionRef.current==='denied')void refreshPermission().then(()=>find());else void find();}
  function open(tv:TV){if(tv.id&&!tv.online){void find(false,tv.id);return;}try{const item=validTV(tv);remember(item);try{sessionStorage.removeItem(targetKey);}catch{}window.location.assign(item.url);}catch{setMessage('Check the address shown in Room Studio on your TV.');}}
  async function find(wide=false,requestedId?:string){
    if(lock.current)return;lock.current=true;setBusy(true);setChecked(false);setMessage('');setFound([]);
    const controller=new AbortController();searchAbort.current=controller;let timedOut=false,denied=false;
    const deadline=setTimeout(()=>{timedOut=true;controller.abort();},30000);
    const results:TV[]=[],peers:string[]=[];const probed=new Set<string>();
    async function probe(url:string,timeout:number){if(probed.has(url)||controller.signal.aborted)return;probed.add(url);try{
      const data=await fetchDiscovery(url,{signal:controller.signal,timeout}),tv=foundTV(data,url);if(!tv)return;peers.push(...peerTargets(data));
      if(!results.some(item=>item.id===tv.id)){results.push({...tv,online:true});if(mounted.current)setFound([...results]);}
    }catch{}}
    try{
      const access=permissionRef.current;if(access==='denied'){denied=true;return;}
      const targets=searchTargets(window.location.origin,[...(targetRef.current?[targetRef.current]:[]),...saved.map(tv=>tv.url)]);
      const primary=[...targets.known];
      if(primary.length&&(targetRef.current||access!=='granted')){await probe(primary.shift()!,access==='granted'?2200:25000);}
      if((await refreshPermission())==='denied'){denied=true;return;}
      if(targetRef.current&&results.some(tv=>tv.url===targetRef.current))return;
      async function group(urls:string[],timeout:number){let index=0;async function worker(){while(index<urls.length&&!controller.signal.aborted)await probe(urls[index++],timeout);}await Promise.all(Array.from({length:8},worker));}
      await group(primary,2200);
      if(!results.length)await group(targets.aliases,1000);
      if(wide&&!results.length)await group(targets.fallback,850);
      // One reachable TV can describe other Room TVs it hears through Bonjour.
      let count=0;while(peers.length&&count<32&&!controller.signal.aborted){const batch=peers.splice(0,8);count+=batch.length;await group(batch,1800);}

    }finally{
      clearTimeout(deadline);searchAbort.current=null;lock.current=false;
      if(mounted.current){setBusy(false);setChecked(true);
        const chosen=requestedId?results.find(tv=>tv.id===requestedId):targetRef.current?results.find(tv=>tv.url===targetRef.current):null;
        if(chosen){open(chosen);}
        else if(denied){setMessage('Local network access is blocked for this website. Allow it in your browser’s site settings, then try again.');setQr(true);}
        else if(!results.length&&(!controller.signal.aborted||timedOut)){setMessage('We couldn’t reach your TV. Check that it’s on the same WiFi, then check access below.');setQr(true);}
        else if(requestedId){setMessage('That saved TV wasn’t found. Scan the QR on its screen to open the right one.');setQr(true);}

      }
    }
  }
  const remaining=saved.filter(tv=>!found.some(item=>item.url===tv.url||item.id&&item.id===tv.id));
  return <section id="connect" className="public-connect public-section"><div className="connect-intro"><span className="public-kicker"><Wifi size={17}/>ALREADY HAVE ROOM?</span><h2>Your TV.<br/><em>Right here.</em></h2><p>Same WiFi? Let’s find your TV and make it yours.</p><div className="connect-doodle" aria-hidden="true"><span>you</span><span>•••</span><Tv size={46}/></div></div><div className="connect-card"><div className="connect-card-heading"><span className="connect-icon"><Tv size={26}/></span><div><h3>Open my TV</h3><p>Room needs to be installed on your TV.</p></div></div><button className="button primary find-tv" onClick={()=>{if(busy)searchAbort.current?.abort();else void find();}}>{busy?<LoaderCircle size={20} className="public-spin"/>:<Search size={20}/>} {busy?'Stop searching':checked?'Look again':'Find my TV'}{!busy&&<ArrowRight size={19}/>}</button><p className="permission-hint">{busy?'Choose Allow if your browser asks for local network access.':permission==='denied'?'Local network access is blocked. Open connection help to allow it.':'Same WiFi. No code or sign in.'}</p><div aria-live="polite" aria-busy={busy}>{found.map(tv=><button className="found-tv" key={tv.id} onClick={()=>open(tv)}><span className="found-tv-icon"><Tv size={23}/></span><span><strong>{tv.name}</strong><small><i/>Found on your network{found.length>1?' · '+new URL(tv.url).hostname:''}</small></span><ArrowRight size={20}/></button>)}</div>{remaining.length>0&&<div className="saved-tvs"><h4>Your saved TVs</h4>{remaining.map(tv=><div key={tv.url}><button onClick={()=>open(tv)}><Tv size={18}/><span>{tv.name}<small>Last opened · {tv.url.replace('http://','')}</small></span><ArrowRight size={17}/></button><button className="forget-tv" aria-label={`Forget ${tv.name}`} onClick={()=>{const next=saved.filter(item=>item.url!==tv.url);setSaved(next);try{localStorage.setItem(key,JSON.stringify(next));localStorage.removeItem('room-recent-tv-addresses');}catch{}}}><X size={17}/></button></div>)}</div>}<button className="connect-help" onClick={()=>{setMessage('');setQr(true);}}>Need help connecting?</button></div>{intro&&<ConnectionIntro android={android} blocked={permission==='denied'} target={Boolean(target)} close={dismissIntro} connect={connect}/>} {qr&&<QRHelp android={android} blocked={permission==='denied'} retry={connect} close={()=>setQr(false)} open={value=>open({url:value,name:'My TV'})} message={message} wider={()=>{setQr(false);void find(true);}}/>}</section>;
}

function ConnectionIntro({android,blocked,target,close,connect}:{android:boolean;blocked:boolean;target:boolean;close:()=>void;connect:()=>void}){
  const dialog=useRef<HTMLDialogElement>(null);
  useEffect(()=>{const element=dialog.current;element?.showModal();return()=>element?.close();},[]);
  return <dialog className="public-modal connection-intro" ref={dialog} aria-labelledby="connection-title" onCancel={close}>
    <button className="public-modal-close" onClick={close} aria-label="Close connection setup"><X size={23}/></button>
    <span className="connect-icon"><Wifi size={30}/></span>
    <h3 id="connection-title">{blocked?'Let Room reach your TV.':'Your TV is one tap away.'}</h3>
    <p>{target?'We have the address from your TV’s QR.':'Keep your phone and TV on the same WiFi.'} Tap Continue, then choose <strong>Allow</strong> if your browser asks to access devices on your local network.</p>
    {blocked?<NetworkAccessSteps android={android} blocked/>:<details className="connection-access-details"><summary>No permission prompt?</summary><NetworkAccessSteps android={android} blocked={false}/></details>}
    <button className="button primary" onClick={connect} autoFocus>{blocked?'Try again':'Continue'}<ArrowRight size={19}/></button>
    <button className="connection-not-now" onClick={close}>Not now</button>
  </dialog>;
}

function NetworkAccessSteps({android,blocked}:{android:boolean;blocked:boolean}){
  return <div className="connection-access-steps">
    {blocked&&<><h4>Allow this website</h4><p>Open the menu beside the website address, then Site settings. Allow local network access and return here.</p></>}
    {android&&<><h4>Check Android access</h4><ol><li>Open your phone’s <strong>Settings → Apps</strong> and select the browser you’re using.</li><li>In <strong>Permissions</strong>, allow <strong>Nearby devices</strong> or <strong>Local network</strong>, if listed.</li><li>Return to Room and try again.</li></ol><p>This can help with ERR_TOO_MANY_RETRIES. That error can also have other causes.</p></>}
    {!android&&!blocked&&<p>Your browser may already allow access. If you can’t connect, check the local network permission in its site settings.</p>}
  </div>;
}

function QRHelp({close,open,message,wider,android,blocked,retry}:{close:()=>void;open:(address:string)=>void;message:string;wider:()=>void;android:boolean;blocked:boolean;retry:()=>void}){
  const dialog=useRef<HTMLDialogElement>(null),[address,setAddress]=useState('');
  useEffect(()=>{const element=dialog.current;element?.showModal();return()=>element?.close();},[]);
  return <dialog ref={dialog} className="public-modal" aria-labelledby="qr-title" onCancel={close} onClick={e=>{if(e.target===e.currentTarget){const bounds=e.currentTarget.getBoundingClientRect();if(e.clientX<bounds.left||e.clientX>bounds.right||e.clientY<bounds.top||e.clientY>bounds.bottom)close();}}}><button className="public-modal-close" onClick={close} aria-label="Close connection help" autoFocus><X size={23}/></button><span className="connect-icon"><QrCode size={30}/></span><h3 id="qr-title">Let’s get connected.</h3>{message&&<p className="connection-help-message">{message}</p>}<ol><li>Open <strong>Room Studio</strong> from your TV’s apps.</li><li>Scan the QR on the TV with your phone’s camera.</li><li>Tap the link to open your TV’s editor.</li></ol><p>Keep your phone on the same WiFi as your TV.</p>{(android||blocked)&&<NetworkAccessSteps android={android} blocked={blocked}/>}<details className="connection-help-manual"><summary>Enter your TV address</summary><form onSubmit={e=>{e.preventDefault();open(address);}}><label htmlFor="tv-address">Enter the address shown on your TV</label><div><input id="tv-address" type="text" inputMode="url" autoCapitalize="none" autoCorrect="off" spellCheck={false} value={address} onChange={e=>setAddress(e.target.value)} placeholder="Address from Room Studio" required/><button type="submit" aria-label="Open TV address"><ArrowRight size={21}/></button></div></form><button className="connect-wide-search" onClick={wider}>Search more addresses<ArrowRight size={15}/></button></details><button className="button primary" onClick={retry}>Try again<ArrowRight size={18}/></button></dialog>;
}
