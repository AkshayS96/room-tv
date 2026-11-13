import {tvAddress} from './tv-address.mjs';

// Unsupported and OS-level permission failures are not evidence of browser denial.
export async function localNetworkPermission({secure,permissions}={}) {
  if(!secure||!permissions?.query)return 'unknown';
  try {return (await permissions.query({name:'local-network'})).state;}
  catch {return 'unknown';}
}

// A QR can carry its TV address in the fragment without sending it to the website server.
export function connectionTarget(hash) {
  try {
    const value=new URLSearchParams(hash.replace(/^#/, '')).get('tv');
    if(!value)return null;
    const address=tvAddress(value),port=Number(new URL(address).port);
    return port>=4317&&port<=4327?address:null;
  }catch{return null;}
}

// Keep the first fetch synchronous with the user's click, and support browsers
// without AbortSignal.any/timeout. The deadline also covers reading the body.
/** @param {string} url @param {{signal?:AbortSignal,timeout?:number,fetcher?:typeof fetch}} [options] */
export async function fetchDiscovery(url,{signal,timeout=2200,fetcher=fetch}={}) {
  const address=tvAddress(url),controller=new AbortController();
  if(signal?.aborted)throw new DOMException('Search stopped','AbortError');
  const cancel=()=>controller.abort();
  signal?.addEventListener('abort',cancel,{once:true});
  const timer=setTimeout(cancel,timeout);
  try {
    const response=await fetcher(`${address}/api/discovery`,{
      mode:'cors',credentials:'omit',cache:'no-store',redirect:'error',
      signal:controller.signal,targetAddressSpace:'local',
    });
    if(!response.ok)throw new Error('TV discovery is unavailable.');
    return await response.json();
  }finally{
    clearTimeout(timer);signal?.removeEventListener('abort',cancel);
  }
}
