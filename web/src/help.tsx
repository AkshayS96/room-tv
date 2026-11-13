'use client';
import {useRef,type ReactNode} from 'react';
import {CircleHelp,X} from 'lucide-react';
export function Help({title,children}:{title:string;children:ReactNode}){
  const dialog=useRef<HTMLDialogElement>(null);
  return <><button type="button" className="help-button" aria-label={title} title={title} onClick={()=>dialog.current?.showModal()}><CircleHelp size={21}/></button><dialog className="help-dialog" ref={dialog} onClick={e=>{if(e.target===e.currentTarget)dialog.current?.close();}}><div><header><h2>{title}</h2><button type="button" className="icon-button" aria-label="Close help" onClick={()=>dialog.current?.close()}><X size={24}/></button></header><div className="help-body">{children}</div><button type="button" className="button primary" onClick={()=>dialog.current?.close()}>Got it</button></div></dialog></>;
}
