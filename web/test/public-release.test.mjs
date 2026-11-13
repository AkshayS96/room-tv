import test from 'node:test';
import assert from 'node:assert/strict';
import {mkdtemp,mkdir,writeFile,rm} from 'node:fs/promises';
import {tmpdir} from 'node:os';
import {join} from 'node:path';
import {createHash} from 'node:crypto';
import {loadRelease,releaseUrl} from '../server/public-release.mjs';

const metadata={applicationId:'com.room.tv',version:'0.9.4',versionCode:16,channel:'release',signing:'distribution',minAndroid:8,size:3,sha256:'a'.repeat(64),apkUrl:'https://downloads.example.com/releases/16/room.apk'};
test('production without a hosted release never reads local development artifacts',async()=>{
  assert.equal(await loadRelease({env:{NODE_ENV:'production'},cwd:'/missing'}),null);
  assert.equal(await loadRelease({env:{VERCEL:'1',NODE_ENV:'development'},cwd:'/missing'}),null);
});
test('hosted releases expose a bounded validated public schema and immutable download URL',async()=>{
  const release=await loadRelease({env:{ROOM_RELEASE_MANIFEST_URL:'https://downloads.example.com/releases/16/release.json'},fetcher:async(url,options)=>{
    assert.equal(options.redirect,'error');
    return Response.json({...metadata,internal:'not public'});
  }});
  assert.equal(release.downloadUrl,metadata.apkUrl);
  assert.equal(release.metadata.internal,undefined);
  assert.equal(release.metadata.apkUrl,undefined);
});
test('development signatures, invalid identity and non-public URLs cannot become public downloads',async()=>{
  for(const patch of [{signing:'development'},{channel:'local-release'},{applicationId:'other.app'},{size:-1},{sha256:'bad'},{versionCode:0},{apkUrl:'http://192.168.1.5/room.apk'}]) {
    await assert.rejects(loadRelease({env:{ROOM_RELEASE_MANIFEST_URL:'https://cdn.example.com/release.json'},fetcher:async()=>Response.json({...metadata,...patch})}));
  }
  for(const url of ['http://cdn.example.com/release.json','https://127.0.0.1/x','https://room.local/x','https://user:password@cdn.example.com/x','https://cdn.example.com/x?token=secret'])assert.throws(()=>releaseUrl(url));
});
test('hosted manifest failures and oversized responses are rejected',async()=>{
  for(const response of [new Response('',{status:404}),new Response('x'.repeat(16385))]) {
    await assert.rejects(loadRelease({env:{ROOM_RELEASE_MANIFEST_URL:'https://cdn.example.com/release.json'},fetcher:async()=>response}));
  }
});
test('local development verifies the actual APK bytes against metadata',async()=>{
  const root=await mkdtemp(join(tmpdir(),'room-release-'));
  try {
    await mkdir(join(root,'artifacts'));await mkdir(join(root,'web'));
    const bytes=Buffer.from('apk');
    await writeFile(join(root,'artifacts/room.apk'),bytes);
    await writeFile(join(root,'artifacts/release.json'),JSON.stringify({...metadata,signing:'development',channel:'local-release',sha256:createHash('sha256').update(bytes).digest('hex')}));
    const options={env:{NODE_ENV:'development'},cwd:join(root,'web')};
    assert.deepEqual((await loadRelease(options)).bytes,bytes);
    await writeFile(join(root,'artifacts/room.apk'),'changed');
    await assert.rejects(loadRelease(options));
  } finally {await rm(root,{recursive:true,force:true});}
});
