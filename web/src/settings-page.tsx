'use client';
import {useState} from 'react';
import {api,type Device,type LayoutConfig,type TVApp} from './model';
import {TVControls,KidsPanel} from './tv-controls';
import PrivacyPanel from './privacy-panel';
import {HomeControls} from './home-controls';
import {Help} from './help';
import {Feedback} from './feedback';
export function SettingsPage({local,device,apps,draft,dirty,busy,onChange,onSave,onReset,onDevice}:{local:boolean;device?:Device;apps:TVApp[];draft:LayoutConfig;dirty:boolean;busy:boolean;onChange:(v:LayoutConfig)=>void;onSave:()=>void;onReset:()=>void;onDevice:(v:Device)=>void}){
  const [tab,setTab]=useState('TV'),[name,setName]=useState(''),[error,setError]=useState(''),[saving,setSaving]=useState(false);
  return <><div className="section-tabs" role="tablist" aria-label="Settings sections">{['TV','Kids','Privacy','General'].map(t=><button role="tab" aria-selected={tab===t} aria-controls="settings-section" key={t} className={tab===t?'active':''} onClick={()=>setTab(t)}>{t}</button>)}</div><div role="tabpanel" id="settings-section" aria-label={tab}>
    {tab==='TV'&&<TVControls local={local}/>}{tab==='Kids'&&<KidsPanel local={local} apps={apps}/>}{tab==='Privacy'&&<PrivacyPanel config={draft} device={device} preview={!local} dirty={dirty} busy={busy} onChange={onChange} onSave={onSave} onReset={onReset}/>}
    {tab==='General'&&<><HomeControls local={local}/><section className="feature-card"><div className="compact-heading"><h2>Your TV</h2><Help title="Connecting to your TV"><p>Each TV has its own QR and editor address. Open another TV’s QR to edit it.</p><p>Anyone on the same network can edit unless you set a parent PIN. Browser editing can also be turned off in Room Studio on the TV.</p></Help></div><label className="field">TV name<input aria-label="TV name" value={name} placeholder={device?.name||'Living room TV'} maxLength={48} onChange={e=>setName(e.target.value)}/></label><Feedback message={error} onDismiss={()=>setError('')}/><button className="button primary" disabled={!local||!name.trim()||saving} onClick={async()=>{setSaving(true);setError('');try{const result=await api<{device:Device}>('/devices/local',{method:'PATCH',body:JSON.stringify({name:name.trim()})});onDevice(result.device);setName('');}catch(e){setError((e as Error).message);}finally{setSaving(false);}}}>Save name</button></section></>}
  </div></>;
}
