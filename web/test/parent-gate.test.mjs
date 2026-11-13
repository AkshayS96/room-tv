import {test} from 'node:test';
import assert from 'node:assert/strict';
import {createParentGate} from '../server/parent-gate.mjs';
test('concurrent protected actions share one parent prompt and resume together',async()=>{
 let prompts=0,accept;const unlock=createParentGate(({resolve})=>{prompts++;accept=resolve;});
 const first=unlock(),second=unlock();assert.equal(first,second);assert.equal(prompts,1);accept();await Promise.all([first,second]);
 const third=unlock();assert.equal(prompts,2);accept();await third;
});
test('cancelling a parent prompt releases pending actions and permits a later retry',async()=>{
 let stop,accept;const unlock=createParentGate(({resolve,reject})=>{stop=reject;accept=resolve;});
 const first=unlock(),second=unlock();stop(new Error('cancelled'));await assert.rejects(first,/cancelled/);await assert.rejects(second,/cancelled/);
 const retry=unlock();accept();await retry;
});
test('a failed prompt dispatch does not leave later actions waiting forever',async()=>{
 let fail=true;const unlock=createParentGate(({resolve})=>{if(fail)throw new Error('no prompt');resolve();});
 await assert.rejects(unlock(),/no prompt/);fail=false;await unlock();
});
