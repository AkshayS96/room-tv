// Retirement endpoint for older website bundles. Never accepts or stores TV addresses.
export const dynamic='force-dynamic';
const retired=()=>Response.json({error:'Room discovery stays on your local network.'},{status:410,headers:{'Cache-Control':'no-store'}});
export const GET=retired;
export const POST=retired;
