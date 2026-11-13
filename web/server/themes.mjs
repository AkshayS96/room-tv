export function validateThemePack(value) {
  const keys = ['version', 'id', 'name', 'description', 'colors', 'glow', 'dockOpacity', 'wallpaper', 'wallpapers', 'wallpaperInterval','layout','font','dockStyle','iconOnlyHeader'];
  if (!value || typeof value !== 'object' || Array.isArray(value) || Object.keys(value).some(k => !keys.includes(k)) || value.version !== 1) throw new Error('Use a version 1 Room theme without scripts or unsupported features.');
  for (const [key, max] of [['id', 40], ['name', 40], ['description', 140]]) if (typeof value[key] !== 'string' || value[key].length > max || /[\u0000-\u001f]/.test(value[key])) throw new Error('The theme text is invalid.');
  if (!/^[a-z][a-z0-9-]{2,39}$/.test(value.id) || !value.name.trim()) throw new Error('The theme name is invalid.');
  if (!Array.isArray(value.colors) || value.colors.length !== 3 || value.colors.some(c => typeof c !== 'string' || !/^#[0-9a-f]{6}$/i.test(c))) throw new Error('A theme needs three six-digit hex colors.');
  if (typeof value.glow !== 'boolean' || !Number.isInteger(value.dockOpacity) || value.dockOpacity < 30 || value.dockOpacity > 100) throw new Error('The theme surface settings are invalid.');
  if (value.wallpaper !== undefined) {
    if (typeof value.wallpaper !== 'string' || value.wallpaper.length > 1024) throw new Error('The wallpaper address is invalid.');
    if (!['alpine','dunes'].includes(value.wallpaper) && !/^upload:[a-f0-9]{64}$/.test(value.wallpaper)) {
      let url; try { url = new URL(value.wallpaper); } catch { throw new Error('Use a public HTTPS wallpaper URL.'); }
      const local = url.protocol === 'http:' && /^(10\.|192\.168\.|172\.(1[6-9]|2[0-9]|3[01])\.)/.test(url.hostname);
      if (!(url.protocol === 'https:' || local) || url.username || url.password || url.search || url.hash || !/\.(jpg|jpeg|png|webp)$/i.test(url.pathname)) throw new Error('Use a direct HTTPS image URL without credentials or a query.');
    }
  }
  let album={};
  if(value.wallpapers!==undefined){
    if(!Array.isArray(value.wallpapers)||value.wallpapers.length<1||value.wallpapers.length>12||new Set(value.wallpapers).size!==value.wallpapers.length)throw new Error('Choose 1 to 12 different photos.');
    const {wallpapers,wallpaperInterval,...base}=value;
    for(const image of wallpapers)validateThemePack({...base,wallpaper:image});
    const interval=wallpaperInterval??300;
    if(!Number.isInteger(interval)||interval<30||interval>3600)throw new Error('Choose a photo interval between 30 seconds and an hour.');
    if(value.wallpaper!==undefined&&value.wallpaper!==wallpapers[0])throw new Error('The album cover must be its first photo.');
    album={wallpaper:wallpapers[0],wallpapers,wallpaperInterval:interval};
  }else if(value.wallpaperInterval!==undefined)throw new Error('Choose photos before setting an interval.');
  const style={};
  for(const [key,choices] of Object.entries({layout:['dock','grid','minimal'],font:['rounded','clean','serif'],dockStyle:['glass','none']}))if(value[key]!==undefined){if(!choices.includes(value[key]))throw new Error('Choose a supported theme style.');style[key]=value[key];}
  if(value.iconOnlyHeader!==undefined){if(typeof value.iconOnlyHeader!=='boolean')throw new Error('Choose a header style.');style.iconOnlyHeader=value.iconOnlyHeader;}
  return { ...(value.wallpaper !== undefined ? {wallpaper: value.wallpaper} : {}), ...album,...style, version: 1, id: value.id, name: value.name.trim(), description: value.description, colors: value.colors.map(c => c.toLowerCase()), glow: value.glow, dockOpacity: value.dockOpacity };
}
