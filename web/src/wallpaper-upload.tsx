'use client';
import {useEffect,useRef,useState} from 'react';
import {ImagePlus,Trash2,LoaderCircle} from 'lucide-react';
import {api,type ThemePack} from './model';
import {Feedback} from './feedback';
type Photo={url:string;data:string;name:string};
async function prepare(file:File):Promise<Photo>{
  if(!['image/jpeg','image/png','image/webp'].includes(file.type)||file.size>20*1024*1024)throw new Error('Choose JPEG, PNG or WebP photos under 20 MB each.');
  const bitmap=await createImageBitmap(file);try{
    if(bitmap.width<320||bitmap.height<180||bitmap.width*bitmap.height>60000000)throw new Error('Choose photos at least 320 × 180, up to 60 megapixels.');
    const canvas=document.createElement('canvas');canvas.width=1920;canvas.height=1080;const ctx=canvas.getContext('2d');if(!ctx)throw new Error('This browser cannot prepare photos.');
    const scale=Math.max(1920/bitmap.width,1080/bitmap.height);ctx.fillStyle='#101c2c';ctx.fillRect(0,0,1920,1080);ctx.drawImage(bitmap,(1920-bitmap.width*scale)/2,(1080-bitmap.height*scale)/2,bitmap.width*scale,bitmap.height*scale);
    let data='';for(const quality of [.85,.7,.55,.4]){data=canvas.toDataURL('image/jpeg',quality).split(',')[1];if(data.length<=1048576)break;}if(data.length>1048576)throw new Error('Choose a smaller photo.');
    const raw=atob(data),bytes=new Uint8Array(raw.length);for(let i=0;i<raw.length;i++)bytes[i]=raw.charCodeAt(i);
    return {data,url:URL.createObjectURL(new Blob([bytes],{type:'image/jpeg'})),name:file.name};
  }finally{bitmap.close();}
}
export async function jobResult(id:string,signal:AbortSignal):Promise<{wallpaper?:string;pack?:ThemePack}>{
  const deadline=Date.now()+60000;
  while(Date.now()<deadline){if(signal.aborted)throw new Error('Upload cancelled.');const result=await api<{job:{id:string;status:string;message:string;result?:{wallpaper?:string;pack?:ThemePack}}}>('/maintenance',{signal});if(result.job.id!==id)throw new Error('Another TV action started. Try again.');if(result.job.status==='succeeded')return result.job.result||{};if(result.job.status==='failed')throw new Error(result.job.message);await new Promise(resolve=>setTimeout(resolve,800));}
  throw new Error('The upload is taking longer than expected. Check your TV.');
}
export function WallpaperUpload({local,onUploaded,onUse}:{local:boolean;onUploaded:()=>Promise<void>;onUse:(pack:ThemePack)=>Promise<boolean>}){
  const [photos,setPhotos]=useState<Photo[]>([]),[name,setName]=useState('My photos'),[interval,setIntervalValue]=useState(300),[busy,setBusy]=useState(false),[progress,setProgress]=useState(''),[error,setError]=useState('');
  const input=useRef<HTMLInputElement>(null),kept=useRef<Photo[]>([]),controller=useRef<AbortController|null>(null);
  useEffect(()=>()=>{controller.current?.abort();kept.current.forEach(p=>URL.revokeObjectURL(p.url));},[]);
  async function choose(files:FileList|null){if(!files)return;setBusy(true);setError('');const added:Photo[]=[];try{if(files.length+photos.length>12)throw new Error('Choose up to 12 photos per album.');for(const file of Array.from(files)){const photo=await prepare(file);if([...photos,...added].some(p=>p.data===photo.data)){URL.revokeObjectURL(photo.url);continue;}added.push(photo);}const next=[...photos,...added];kept.current=next;setPhotos(next);}catch(e){added.forEach(p=>URL.revokeObjectURL(p.url));setError((e as Error).message);}finally{setBusy(false);}}
  async function usePhotos(){setBusy(true);setError('');controller.current=new AbortController();const signal=controller.current.signal;try{
    const wallpapers:string[]=[];for(let i=0;i<photos.length;i++){setProgress(`Saving photo ${i+1} of ${photos.length}`);const result=await api<{job:{id:string}}>('/wallpapers/upload',{method:'POST',body:JSON.stringify({data:photos[i].data,imageOnly:true}),signal});const uploaded=await jobResult(result.job.id,signal);if(!uploaded.wallpaper)throw new Error('That photo did not finish uploading.');wallpapers.push(uploaded.wallpaper);}
    setProgress('Saving album');const result=await api<{job:{id:string}}>('/themes/album',{method:'POST',body:JSON.stringify({name,wallpapers,wallpaperInterval:interval}),signal});const album=await jobResult(result.job.id,signal);if(!album.pack)throw new Error('The album was not saved.');await onUploaded();await onUse(album.pack);
  }catch(e){if(!signal.aborted)setError((e as Error).message);}finally{setBusy(false);setProgress('');}}
  return <section className="feature-card wallpaper-upload"><button className="button primary" disabled={!local||busy||photos.length>=12} onClick={()=>input.current?.click()}><ImagePlus size={20}/>{photos.length?'Add photos':'Choose photos'}</button><input ref={input} type="file" accept="image/jpeg,image/png,image/webp" multiple hidden onChange={e=>{void choose(e.target.files);e.target.value='';}}/>
  {photos.length>0&&<><div className="album-photos">{photos.map((photo,i)=><figure key={photo.url}><img src={photo.url} alt={`Photo ${i+1}`}/><button className="icon-button" disabled={busy} aria-label={`Remove photo ${i+1}`} onClick={()=>{URL.revokeObjectURL(photo.url);const next=photos.filter((_,n)=>n!==i);kept.current=next;setPhotos(next);}}><Trash2 size={17}/></button></figure>)}</div><div className="album-options">{photos.length>1&&<label>Change photo every<select aria-label="Photo interval" value={interval} disabled={busy} onChange={e=>setIntervalValue(Number(e.target.value))}>{[[30,'30 seconds'],[60,'1 minute'],[300,'5 minutes'],[900,'15 minutes'],[1800,'30 minutes'],[3600,'1 hour']].map(([value,label])=><option key={value} value={value}>{label}</option>)}</select></label>}</div><button className="button primary" disabled={busy||!name.trim()} onClick={()=>void usePhotos()}>{busy?<LoaderCircle size={20} className="spin"/>:<ImagePlus size={20}/>}Use {photos.length===1?'photo':'album'}</button></>}<Feedback message={error} busy={busy?(progress||'Preparing your photos'):undefined} onDismiss={()=>setError('')} onCancel={progress?()=>controller.current?.abort():undefined}/></section>;
}
