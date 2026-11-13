import { handleApi } from '../../../../server/api.mjs';
import { getDatabase } from '../../../../server/database.mjs';

export const runtime = 'nodejs';
export const dynamic = 'force-dynamic';
async function route(request) {
  // Production Room uses direct browser-to-TV APIs. Never create a cloud account,
  // session or ephemeral SQLite database on the public deployment.
  if(process.env.VERCEL || process.env.NODE_ENV==='production') {
    return Response.json({error:'Connect to your TV on the local network.'},{status:410,headers:{'Cache-Control':'no-store'}});
  }
  // Canonicalize to the actual browser-facing origin so CSRF checks also work on LAN URLs.
  const headers = new Headers(request.headers);
  const host = headers.get('host');
  const source = new URL(request.url);
  const origin = process.env.APP_ORIGIN || `${source.protocol}//${host || source.host}`;
  const forwarded = new Request(new URL(source.pathname + source.search, origin), request);
  return (await handleApi(forwarded, { DB: getDatabase(), CLIENT_IP: 'local-network' })) || Response.json({ error: 'Not found.' }, { status: 404 });
}
export { route as GET, route as POST, route as PUT, route as PATCH, route as DELETE };
