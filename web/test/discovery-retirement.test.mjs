import {test} from 'node:test';
import assert from 'node:assert/strict';
import {openDatabase} from '../server/sqlite.mjs';
import {GET,POST} from '../src/app/api/discovery/route.js';
test('the retired public address directory cannot register or list TVs',async()=>{
 for(const method of [GET,POST]){const response=method();assert.equal(response.status,410);assert(!('candidates'in await response.json()));}
});
test('database migration removes the retired address table',async()=>{
 const db=openDatabase();try{assert.equal(await db.prepare("SELECT name FROM sqlite_master WHERE type = 'table' AND name = 'tv_presence'").first(),null);}finally{db.close();}
});
