import test from 'node:test';
import assert from 'node:assert/strict';
import {connectionTarget,fetchDiscovery,localNetworkPermission} from '../server/local-network.mjs';

test('permission checks never prompt or mistake unavailable APIs for denial',async()=>{
  let queries=0;
  const permissions={query:async({name})=>{queries++;assert.equal(name,'local-network');return {state:'denied'};}};
  assert.equal(await localNetworkPermission({secure:false,permissions}),'unknown');
  assert.equal(queries,0);
  assert.equal(await localNetworkPermission({secure:true,permissions}),'denied');
  assert.equal(await localNetworkPermission({secure:true,permissions:{query:async()=>{throw new TypeError('unsupported');}}}),'unknown');
  assert.equal(await localNetworkPermission({secure:true}),'unknown');
});

test('QR fragment accepts only Room local addresses and editor ports',()=>{
  assert.equal(connectionTarget('#tv=http%3A%2F%2F192.168.1.5%3A4317'),'http://192.168.1.5:4317');
  for(const value of ['https://evil.example','http://8.8.8.8:4317','http://192.168.1.5:9000','http://user:password@192.168.1.5:4317','http://192.168.1.5:4317/api/session'])assert.equal(connectionTarget('#tv='+encodeURIComponent(value)),null);
  assert.equal(connectionTarget('#connect'),null);
});

test('the first discovery fetch starts before yielding and carries local request options',async()=>{
  let started=false;
  const result=fetchDiscovery('http://192.168.1.5:4317',{fetcher:async(url,options)=>{
    started=true;assert.equal(url,'http://192.168.1.5:4317/api/discovery');
    assert.equal(options.targetAddressSpace,'local');assert.equal(options.credentials,'omit');assert.equal(options.redirect,'error');
    return Response.json({type:'room-tv'});
  }});
  assert.equal(started,true);
  assert.deepEqual(await result,{type:'room-tv'});
});

test('cancellation and timeout stop discovery without AbortSignal.any or timeout',async()=>{
  const fetcher=async(url,{signal})=>new Promise((resolve,reject)=>{
    signal.addEventListener('abort',()=>reject(new DOMException('Stopped','AbortError')),{once:true});
  });
  await assert.rejects(fetchDiscovery('http://192.168.1.5:4317',{timeout:10,fetcher}),{name:'AbortError'});
  const parent=new AbortController();
  const result=fetchDiscovery('http://192.168.1.5:4317',{signal:parent.signal,fetcher});
  parent.abort();await assert.rejects(result,{name:'AbortError'});
  let requested=false;
  await assert.rejects(fetchDiscovery('http://192.168.1.5:4317',{signal:parent.signal,fetcher:()=>{requested=true;}}),{name:'AbortError'});
  assert.equal(requested,false);
});

test('a failed HTTP response is not treated as a discovered TV',async()=>{
  await assert.rejects(fetchDiscovery('http://192.168.1.5:4317',{fetcher:async()=>new Response('',{status:403})}));
});
