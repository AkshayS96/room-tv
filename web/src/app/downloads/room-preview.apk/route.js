import { readFile } from 'node:fs/promises';
import { resolve } from 'node:path';
export const runtime = 'nodejs';
export const dynamic = 'force-dynamic';
export async function GET() {
  if(process.env.VERCEL || process.env.NODE_ENV==='production') {
    return Response.json({error:'Use the signed public release download.'},{status:410,headers:{'Cache-Control':'no-store'}});
  }
  try {
    const bytes = await readFile(resolve(process.cwd(), '../artifacts/room-preview.apk'));
    return new Response(bytes, { headers: { 'Content-Type': 'application/vnd.android.package-archive', 'Content-Disposition': 'attachment; filename="room-preview.apk"', 'Cache-Control': 'no-store', 'X-Content-Type-Options': 'nosniff' } });
  } catch {
    return Response.json({ error: 'The preview APK has not been built yet. From the repository root, run ./scripts/build-launcher.sh.' }, { status: 404 });
  }
}
