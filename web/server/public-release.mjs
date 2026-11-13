import {readFile} from 'node:fs/promises';
import {resolve} from 'node:path';
import {createHash} from 'node:crypto';
import {isIP} from 'node:net';

export function releaseUrl(value) {
  const url = new URL(value);
  const host = url.hostname.toLowerCase();
  if (url.protocol !== 'https:' || url.username || url.password || url.search || url.hash ||
      host === 'localhost' || host.endsWith('.local') || !host.includes('.') || isIP(host) || host.startsWith('[')) {
    throw new Error('Use a public HTTPS release URL without credentials or query parameters.');
  }
  return url.href;
}

export function validateRelease(input, distribution = true) {
  if (!input || input.applicationId !== 'com.room.tv' ||
      !/^\d+\.\d+\.\d+$/.test(input.version) || !Number.isSafeInteger(input.versionCode) || input.versionCode < 1 ||
      !Number.isSafeInteger(input.size) || input.size < 1 || input.size > 100 * 1024 * 1024 ||
      !/^[a-f0-9]{64}$/.test(input.sha256) || input.minAndroid !== 8 ||
      (distribution && (input.channel !== 'release' || input.signing !== 'distribution'))) {
    throw new Error('A valid distribution release manifest is required.');
  }
  // Return only the public schema, never arbitrary fields from a hosted document.
  return {applicationId:input.applicationId, version:input.version, versionCode:input.versionCode,
    channel:input.channel, signing:input.signing, minAndroid:input.minAndroid, size:input.size,
    sha256:input.sha256, playStoreUrl:null};
}

export async function loadRelease({env=process.env, cwd=process.cwd(), fetcher=fetch} = {}) {
  if (env.ROOM_RELEASE_MANIFEST_URL) {
    const response = await fetcher(releaseUrl(env.ROOM_RELEASE_MANIFEST_URL), {
      signal:AbortSignal.timeout(5000), redirect:'error', cache:'no-store',
    });
    if (!response.ok) throw new Error('Release manifest is unavailable.');
    const reader = response.body?.getReader();
    if (!reader) throw new Error('Release manifest is empty.');
    let length=0; const chunks=[];
    try {
      while (true) {
        const {done,value}=await reader.read(); if(done) break;
        length+=value.byteLength;
        if(length>16384) throw new Error('Release manifest is too large.');
        chunks.push(value);
      }
    } finally { await reader.cancel(); }
    const input=JSON.parse(Buffer.concat(chunks).toString('utf8'));
    return {metadata:validateRelease(input), downloadUrl:releaseUrl(input.apkUrl)};
  }
  // Vercel has no local artifacts, and local development keys must never be served in production.
  if (env.VERCEL || env.NODE_ENV !== 'development') return null;
  const directory=resolve(cwd,'../artifacts');
  const [bytes,raw]=await Promise.all([readFile(resolve(directory,'room.apk')),readFile(resolve(directory,'release.json'),'utf8')]);
  const metadata=validateRelease(JSON.parse(raw),false);
  if(metadata.sha256!==createHash('sha256').update(bytes).digest('hex') || metadata.size!==bytes.length) {
    throw new Error('The APK does not match its release metadata.');
  }
  return {metadata,bytes};
}
