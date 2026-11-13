import { createHash } from 'node:crypto';
import catalog from '../../../../../public/theme-library/catalog.json';
import site from '../../../../../site.json';
import {publicThemes,publicOrigin} from '../../../../../server/public-themes.mjs';
export function GET(request: Request) {
  const origin = publicOrigin(request.url,request.headers.get('host'),process.env.ROOM_PUBLIC_ORIGIN||(process.env.VERCEL?site.origin:''));
  const body = JSON.stringify(publicThemes(catalog,origin,process.env.ROOM_THEME_ASSET_BASE_URL||origin));
  const etag = `"${createHash('sha256').update(body).digest('hex')}"`;
  const headers = { 'Content-Type':'application/json; charset=utf-8', 'Cache-Control':'public, max-age=300', 'Access-Control-Allow-Origin':'*', ETag:etag };
  return new Response(request.headers.get('if-none-match') === etag ? null : body, { status: request.headers.get('if-none-match') === etag ? 304 : 200, headers });
}
