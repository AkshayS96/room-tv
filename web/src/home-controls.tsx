'use client';
import {useEffect,useRef,useState} from 'react';
import {Home,ChevronRight,X} from 'lucide-react';
import {api} from './model';
import {Feedback} from './feedback';
import {jobResult} from './wallpaper-upload';
type HomeApp={id:string;name:string;current:boolean;previous:boolean;system:boolean;enabled:boolean};
type HomeState={currentName:string;current:string;choices:HomeApp[]};
export function HomeControls({local}:{local:boolean}){
  const [state,setState]=useState<HomeState>(),[choice,setChoice]=useState<HomeApp>(),[error,setError]=useState(''),[busy,setBusy]=useState(false);
  const dialog=useRef<HTMLDialogElement>(null);
  const refresh=async()=>{const data=await api<HomeState>('/home');setState(data);return data;};
  useEffect(()=>{if(local)void refresh().catch(()=>{});},[local]);
  async function open(){setError('');try{await refresh();setChoice(undefined);dialog.current?.showModal();}catch(e){setError((e as Error).message);}}
  async function useHome(){if(!choice)return;dialog.current?.close();setBusy(true);setError('');try{const result=await api<{job:{id:string}}>('/home/select',{method:'POST',body:JSON.stringify({id:choice.id})});await jobResult(result.job.id,new AbortController().signal);await refresh();}catch(e){setError((e as Error).message);}finally{setBusy(false);}}
  const choices=(state?.choices||[]).filter(c=>!c.current).sort((a,b)=>Number(b.previous)-Number(a.previous));
  return <section className="feature-card"><div className="compact-heading"><h2>Home screen</h2><Home size={24}/></div><p>{state?`${state.currentName} is your current Home screen.`:'Choose which launcher opens when you press Home.'}</p><div className="feature-actions"><button className="button secondary" disabled={!local||busy} onClick={()=>void open()}>Switch Home screen</button></div><Feedback message={error} busy={busy?'Switching Home screen':undefined} onDismiss={()=>setError('')}/>
  <dialog className="help-dialog home-choice-dialog" ref={dialog} onClose={()=>setChoice(undefined)}><header><h2>{choice?`Use ${choice.name}?`:'Switch Home screen'}</h2><button className="icon-button" aria-label="Close Home selection" onClick={()=>dialog.current?.close()}><X size={22}/></button></header>{choice?<><div className="help-body"><p>{!choice.enabled?'This turns the launcher back on and makes it your Home screen.':'This launcher will open when you press Home.'} Room stays installed, with your layout saved.</p></div><div className="feature-actions"><button className="button secondary" onClick={()=>setChoice(undefined)}>Back</button><button className="button primary" onClick={()=>void useHome()}>Use Home screen</button></div></>:<div className="home-choice-list">{choices.map(c=><button key={c.id} onClick={()=>setChoice(c)}><span><strong>{c.name}</strong><small>{[c.previous?'Previous launcher':c.system?'System launcher':'Installed launcher',!c.enabled?'Currently off':''].filter(Boolean).join(' · ')}</small></span><ChevronRight size={20}/></button>)}{!choices.length&&<p>No other Home app is installed on this TV.</p>}</div>}</dialog></section>;
}
