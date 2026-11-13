'use client';
import {useEffect,useId,useRef,useState} from 'react';
import {CircleAlert,LoaderCircle,X} from 'lucide-react';
export function Feedback({message,busy,onDismiss,onCancel}:{message?:string;busy?:string;onDismiss?:()=>void;onCancel?:()=>void}){
  const dialog=useRef<HTMLDialogElement>(null),dismissed=useRef(false),previous=useRef('');const id=useId();const [parentPrompt,setParentPrompt]=useState(false);
  useEffect(()=>{const update=(event:Event)=>setParentPrompt((event as CustomEvent<boolean>).detail);window.addEventListener('room-parent-prompt',update);return()=>window.removeEventListener('room-parent-prompt',update);},[]);
  useEffect(()=>{
    if(parentPrompt){dialog.current?.close();return;}
    const key=message?`error:${message}`:busy?'busy':'';if(previous.current!==key){dismissed.current=false;previous.current=key;}
    if(!key){dialog.current?.close();return;}
    if(message){if(!dismissed.current&&!dialog.current?.open)dialog.current?.showModal();return;}
    const timer=setTimeout(()=>{if(!dismissed.current&&!dialog.current?.open)dialog.current?.showModal();},700);return()=>clearTimeout(timer);
  },[message,busy,parentPrompt]);
  function close(){dismissed.current=true;dialog.current?.close();if(message)onDismiss?.();}
  return <dialog className="help-dialog feedback-dialog" ref={dialog} aria-labelledby={id} onCancel={e=>{e.preventDefault();close();}}><div><header><h2 id={id}>{message?'Couldn’t finish that':busy||'Working on your TV'}</h2><button className="icon-button" aria-label="Close popup" onClick={close}><X size={22}/></button></header><div className="help-body">{message?<><CircleAlert size={25}/><p>{message}</p></>:<LoaderCircle size={32} className="spin" aria-label="Working"/>}</div>{message?<button className="button primary" onClick={close}>Got it</button>:onCancel?<button className="button secondary" onClick={onCancel}>Cancel</button>:<button className="button secondary" onClick={close}>Hide</button>}</div></dialog>;
}
