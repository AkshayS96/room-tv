import {loadRelease} from '../../../../../server/public-release.mjs';
export const runtime='nodejs';
export const dynamic='force-dynamic';
export async function GET(request:Request){
  const origin=new URL(request.url).origin;
  try {
    const release=await loadRelease();
    if(!release)throw new Error('No public release configured.');
    return Response.json({...release.metadata,apkUrl:`${origin}/downloads/room.apk`},{headers:{'Cache-Control':'no-store','Access-Control-Allow-Origin':'*'}});
  }catch{return Response.json({error:'A verified Room build is not available.'},{status:404});}
}
