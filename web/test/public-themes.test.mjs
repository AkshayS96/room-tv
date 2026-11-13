import test from 'node:test';
import assert from 'node:assert/strict';
import {publicThemes,publicOrigin} from '../server/public-themes.mjs';
const theme={version:1,id:'alpine',name:'Alpine',description:'A landscape',colors:['#101c2c','#14283c','#080f19'],glow:false,dockOpacity:70,wallpaper:'alpine'};
test('public catalog can serve image URLs from a configured R2 custom domain',()=>{
  const result=publicThemes({themes:[theme]},'https://room.example','https://themes.example/v1/');
  assert.equal(result.themes[0].wallpaper,'https://themes.example/v1/wallpapers/alpine.jpg');
  assert.equal(result.themes[0].downloadUrl,'https://themes.example/v1/theme-library/alpine.room-theme.json');
  assert.equal(theme.wallpaper,'alpine');
});
test('catalog asset configuration rejects credentials and executable protocols',()=>{
  for(const base of ['javascript:alert(1)','https://user:secret@themes.example','https://themes.example/?token=secret'])assert.throws(()=>publicThemes({themes:[theme]},'https://room.example',base));
});

test('public theme links use the requesting LAN host instead of the listen address',()=>{
 assert.equal(publicOrigin('http://0.0.0.0:4317/api/public/themes','192.168.1.73:4317'),'http://192.168.1.73:4317');
 assert.equal(publicOrigin('http://0.0.0.0:4317/api/public/themes','internal:4317','https://room.example'),'https://room.example');
});
test('public origin rejects credentials and paths in host configuration',()=>{
 for(const host of ['user:secret@evil.example','evil.example/path'])assert.throws(()=>publicOrigin('http://localhost/api/public/themes',host));
});
