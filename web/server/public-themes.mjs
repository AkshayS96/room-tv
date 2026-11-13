import {validateThemePack} from './themes.mjs';
/** The catalog is public; private paid assets must never be included here. */
export function publicThemes(catalog,origin,assetBase=origin){
  const base=new URL(assetBase);
  if(!['https:','http:'].includes(base.protocol)||base.username||base.password||base.search||base.hash)throw new Error('Use an HTTP(S) theme asset base without credentials or query parameters.');
  const prefix=base.toString().replace(/\/$/,'');
  return {version:1,themes:catalog.themes.map(input=>{
    const pack=validateThemePack(input);
    const image=value=>['alpine','dunes'].includes(value)?`${prefix}/wallpapers/${value}.jpg`:value;
    if(pack.wallpapers)pack.wallpapers=pack.wallpapers.map(image);
    if(pack.wallpaper)pack.wallpaper=image(pack.wallpaper);
    return {...pack,downloadUrl:`${prefix}/theme-library/${pack.id}.room-theme.json`,previewUrl:pack.wallpaper||null};
  })};
}

// Next can construct request.url from its listen address; image links need the caller's host.
export function publicOrigin(requestUrl,host,configured=''){
  const incoming=new URL(requestUrl);
  const result=new URL(configured||`${incoming.protocol}//${host||incoming.host}`);
  if(!['http:','https:'].includes(result.protocol)||result.username||result.password||result.pathname!=='/'||result.search||result.hash)throw new Error('Use a plain public website origin.');
  return result.origin;
}
