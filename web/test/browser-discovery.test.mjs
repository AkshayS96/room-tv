import {test} from 'node:test';
import assert from 'node:assert/strict';
import {foundTV,searchTargets,peerTargets} from '../server/browser-discovery.mjs';
const id='c069376b-7542-488f-8ab4-b7a20a3b3628';
test('Bonjour bootstrapping works without a backend or a known IP',()=>{
 const result=searchTargets('https://room.example');
 assert.deepEqual(result.known,['http://room.local:4317']);
 assert(result.aliases.includes('http://room-1.local:4317'));assert(result.aliases.includes('http://room.local:4327'));
 assert.equal(result.aliases.length,17);
});
test('local fallback uses its subnet and remembers nondefault editor ports',()=>{
 const result=searchTargets('http://192.168.1.73:4317',['http://192.168.1.5:4320','https://evil.example','http://8.8.8.8:4317']);
 assert.deepEqual(result.known,['http://192.168.1.5:4320','http://room.local:4317']);assert.equal(result.fallback.length,253);
 assert(result.fallback.includes('http://192.168.1.5:4317'));assert(!result.fallback.includes('http://192.168.1.73:4317'));
 assert(result.fallback.every(url=>url.startsWith('http://192.168.1.')));
});
test('public fallback is bounded and local aliases are never mistaken for subnets',()=>{
 assert.equal(searchTargets('https://room.example').fallback.length,508);
 const remembered=searchTargets('https://room.example',['http://10.0.4.8:4317']);assert.equal(remembered.fallback.length,253);assert(remembered.fallback.every(url=>url.startsWith('http://10.0.4.')));
 assert.equal(searchTargets('https://room.example',['http://room.local:4317']).fallback.length,508);
});
test('responders must identify Room and cannot redirect navigation with their payload',()=>{
 assert.deepEqual(foundTV({type:'room-tv',version:1,id,name:'My TV',editorUrl:'https://evil.example'},'http://room.local:4317'),{id,name:'My TV',url:'http://room.local:4317'});
 for(const data of [null,{type:'router',version:1,id,name:'Router'},{type:'room-tv',version:1,id,name:''},{type:'room-tv',version:1,id:'invalid',name:'TV'}])assert.equal(foundTV(data,'http://192.168.1.5:4317'),null);
 assert.equal(foundTV({type:'room-tv',version:1,id,name:'TV'},'http://router.local:4317'),null);
});
test('nearby TVs are only bounded local hints and must be probed separately',()=>{
 assert.deepEqual(peerTargets({peers:[{url:'http://192.168.1.5:4320'},{url:'http://8.8.8.8:4317'},{url:'http://evil.example'},{url:'http://192.168.1.5:9000'},{url:'http://192.168.1.5:4320'}]}),['http://192.168.1.5:4320']);
 assert.equal(peerTargets({peers:Array.from({length:80},(_,n)=>({url:`http://192.168.1.${n+1}:4317`}))}).length,32);
});
