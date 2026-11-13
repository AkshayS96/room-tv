import {tvAddress} from './tv-address.mjs';
const editorAddress=value=>{try{const url=tvAddress(value),port=Number(new URL(url).port);return port>=4317&&port<=4327?url:null;}catch{return null;}};
// Known Bonjour bootstrap names let the browser reach a TV without a cloud directory.
export function searchTargets(origin,saved=[]) {
  const remembered=[...new Set(saved.map(editorAddress).filter(value=>value!==null))].slice(0,16);
  const known=[...new Set([...remembered,'http://room.local:4317'])];
  const aliases=[...Array.from({length:7},(_,i)=>`http://room-${i+1}.local:4317`),...Array.from({length:10},(_,i)=>`http://room.local:${4318+i}`)].filter(url=>!known.includes(url));
  let localHost='';try{const host=new URL(tvAddress(new URL(origin).origin)).hostname;if(/^\d+\./.test(host))localHost=host;}catch{}
  const savedIP=remembered.map(url=>new URL(url).hostname).find(host=>/^\d+\./.test(host));
  const seed=localHost||savedIP;
  const prefixes=seed?[seed.split('.').slice(0,3).join('.')]:['192.168.1','192.168.0'];
  const fallback=[];
  for(const prefix of prefixes)for(let n=1;n<=254;n++){
    const ip=`${prefix}.${n}`,url=`http://${ip}:4317`;
    if(ip!==localHost&&!known.includes(url))fallback.push(url);
  }
  return {known,aliases,fallback};
}
export function foundTV(data,url) {
  if(!data||data.type!=='room-tv'||data.version!==1||typeof data.name!=='string'||!data.name.trim()||data.name.length>48||/[\x00-\x1f\x7f]/.test(data.name)||typeof data.id!=='string'||!/^[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}$/.test(data.id))return null;
  const checked=editorAddress(url);return checked?{url:checked,name:data.name,id:data.id}:null;
}
// Peer addresses are hints from the local TV's Bonjour listener, verified directly before display.
export function peerTargets(data) {
  if(!Array.isArray(data?.peers))return [];
  return [...new Set(data.peers.slice(0,32).map(peer=>editorAddress(peer?.url)).filter(value=>value!==null))];
}
