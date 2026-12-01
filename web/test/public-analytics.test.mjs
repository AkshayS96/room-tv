import test from 'node:test';
import assert from 'node:assert/strict';
import {publicAnalyticsEvent} from '../server/public-analytics.mjs';
const origin='https://www.useroom.app';
test('public analytics strips TV QR targets and query parameters',()=>{
  const event={type:'pageview',url:origin+'/?tv=192.168.1.5:4317#tv=http%3A%2F%2F192.168.1.5%3A4317'};
  assert.deepEqual(publicAnalyticsEvent(event,origin),{type:'pageview',url:origin+'/'});
  assert.ok(event.url.includes('192.168.1.5'));
});
test('TV editors, previews, private routes and custom events do not produce analytics',()=>{
  for(const url of ['http://192.168.1.5:4317/','http://room.local:4317/','https://preview.vercel.app/',origin+'/api/session',origin+'/studio',origin+'/pair','not a URL'])assert.equal(publicAnalyticsEvent({type:'pageview',url},origin),null);
  assert.equal(publicAnalyticsEvent({type:'event',url:origin+'/'},origin),null);
});
test('public installation and help counts never include query strings or TV targets',()=>{
  for(const path of ['/install','/install/complete','/guides','/guides/customise-android-tv','/guides/change-default-launcher','/guides/phone-cannot-find-tv','/compatibility']){
    assert.deepEqual(publicAnalyticsEvent({type:'pageview',url:origin+path+'?email=private%40example.com#tv=http://192.168.1.5:4317'},origin),{type:'pageview',url:origin+path});
  }
  for(const path of ['/install/not-a-step','/guides/private','/install/complete/anything'])assert.equal(publicAnalyticsEvent({type:'pageview',url:origin+path},origin),null);
});
