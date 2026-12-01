import {loadRelease} from '../../../../server/public-release.mjs';
export const runtime='nodejs';
export const dynamic='force-dynamic';
export async function GET(){
  try {
    const release=await loadRelease();
    if(!release)throw new Error('No public release configured.');
    if(release.downloadUrl)return new Response(null,{status:307,headers:{Location:release.downloadUrl,'Cache-Control':'no-store'}});
    return new Response(release.bytes,{headers:{'Content-Type':'application/vnd.android.package-archive','Content-Disposition':'attachment; filename="room.apk"','Cache-Control':'no-store','X-Content-Type-Options':'nosniff'}});
  }
  catch { return Response.json({error:'A Room build is not available.'},{status:404}); }
}
