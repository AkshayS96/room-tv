import {test} from 'node:test';
import assert from 'node:assert/strict';
import {tvAddress} from '../server/tv-address.mjs';
test('TV links accept private IPv4 addresses and preserve editor ports',()=>{
 assert.equal(tvAddress('192.168.1.50'),'http://192.168.1.50:4317');
 assert.equal(tvAddress(' http://10.0.0.8:4320/ '),'http://10.0.0.8:4320');
 assert.equal(tvAddress('172.16.0.5:4317'),'http://172.16.0.5:4317');
});
test('TV links reject scripts, credentials, public targets and non-editor paths',()=>{
 for(const value of ['javascript:alert(1)','https://example.com','http://8.8.8.8','http://127.0.0.1:4317','http://169.254.1.1','http://user:pass@192.168.1.50:4317','http://192.168.1.50/x','http://192.168.1.50/?redirect=elsewhere','http://192.168.1.50/#fragment','172.32.0.1',null]) assert.throws(()=>tvAddress(value));
});
test('Room Bonjour names are accepted without permitting arbitrary local or public hosts',()=>{
 assert.equal(tvAddress('room.local'),'http://room.local:4317');assert.equal(tvAddress('http://room-1.local:4320/'),'http://room-1.local:4320');
 for(const value of ['http://room.local.evil:4317','http://room.evil:4317','http://router.local:4317','http://room-0.local:4317','http://room.local@8.8.8.8:4317','https://room.local:4317'])assert.throws(()=>tvAddress(value));
});
