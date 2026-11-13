import { validateConfig } from '../server/config.mjs';
import { writeFile } from 'node:fs/promises';
const cases = [
  ...[
    ['bundled wallpaper','alpine'], ['uploaded wallpaper','upload:'+'a'.repeat(64)], ['invalid uploaded wallpaper','upload:../private'], ['remote wallpaper','https://images.example/alpine.jpg'], ['debug local wallpaper','http://192.168.1.73:4317/wallpapers/alpine.jpg'], ['wallpaper script','javascript:alert(1)'], ['wallpaper file path','../../private.jpg'], ['wallpaper credentials','https://user:pass@images.example/image.jpg'], ['wallpaper tracking query','https://images.example/image.jpg?token=secret'], ['insecure wallpaper','http://images.example/image.jpg'], ['wallpaper type','https://images.example/image.svg']
  ].map(([name,wallpaper])=>[name,{themePack:{version:1,id:'photo',name:'Photo',description:'Wallpaper theme',colors:['#112233','#223344','#334455'],glow:false,dockOpacity:85,wallpaper}}]),

  ...[['album',{wallpapers:['alpine','dunes'],wallpaperInterval:30}],['empty album',{wallpapers:[]}],['duplicate photos',{wallpapers:['alpine','alpine']}],['fast album',{wallpapers:['alpine','dunes'],wallpaperInterval:1}],['album with code',{wallpapers:['alpine','javascript:alert(1)']}]].map(([name,extra])=>[name,{themePack:{version:1,id:'album',name:'Album',description:'',colors:['#112233','#223344','#334455'],glow:false,dockOpacity:70,...extra}}]),
  ...[['styled theme',{layout:'grid',font:'serif',dockStyle:'none',iconOnlyHeader:true}],['unsupported font',{font:'https://evil/font.ttf'}],['invalid layout',{layout:'overlay'}],['invalid header',{iconOnlyHeader:1}]].map(([name,extra])=>[name,{themePack:{version:1,id:'style',name:'Style',description:'',colors:['#112233','#223344','#334455'],glow:false,dockOpacity:70,...extra}}]),
  ['theme pack', {themePack:{version:1,id:'ocean',name:'Ocean',description:'Calm',colors:['#AABBCC','#112233','#223344'],glow:true,dockOpacity:60}}], ['theme script rejected',{themePack:{version:1,id:'unsafe',script:'bad'}}],
  ['defaults', {}], ['forest', { theme: 'forest', greeting: 'Home', showClock: false, columns: 7 }],
  ['custom DNS', { dnsMode: 'custom', dnsHostname: 'Personal.DNS.example' }],
  ['extra fields ignored', { shell: 'no', privacy: { active: true } }],
  ['favorites', { dockApps: ['com.netflix.ninja'] }], ['family', { dnsMode: 'family' }],
  ['unknown theme', { theme: 'unknown' }], ['fractional columns', { columns: 4.5 }],
  ['not a boolean', { showClock: 'true' }], ['long greeting', { greeting: 'a'.repeat(41) }],
  ['control characters', { greeting: 'a\nb' }], ['overfull dock', { columns: 4, dockApps: ['a.b', 'c.d', 'e.f', 'g.h', 'i.j'] }],
  ['duplicate apps', { dockApps: ['a.b', 'a.b'] }], ['hidden favorite', { dockApps: ['a.b'], hiddenApps: ['a.b'] }],
  ['invalid package', { hiddenApps: ['../bad'] }], ['DNS URL', { dnsHostname: 'https://dns.example' }],
  ['DNS IP', { dnsHostname: '1.2.3.4' }], ['empty custom DNS', { dnsMode: 'custom' }], ['unknown DNS mode', { dnsMode: 'unknown' }],
];
const fixtures = cases.map(([name, input]) => { try { return { name, input, valid: true, expected: validateConfig(input) }; } catch { return { name, input, valid: false }; } });
await writeFile(process.argv[2], JSON.stringify(fixtures));
