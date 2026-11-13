import {readFile,writeFile,mkdir,copyFile} from 'node:fs/promises';
import path from 'node:path';
import {publicThemes} from '../web/server/public-themes.mjs';
const base=process.argv[2];if(!base?.startsWith('https://'))throw new Error('Pass the HTTPS R2 custom domain, optionally with a version path.');
const root=process.cwd(),target=path.join(root,'artifacts/public-themes');
const catalog=JSON.parse(await readFile(path.join(root,'web/public/theme-library/catalog.json'),'utf8'));
const result=publicThemes(catalog,base,base);await mkdir(path.join(target,'theme-library'),{recursive:true});await mkdir(path.join(target,'wallpapers'),{recursive:true});
for(const pack of result.themes){const {downloadUrl,previewUrl,...spec}=pack;await writeFile(path.join(target,'theme-library',pack.id+'.room-theme.json'),JSON.stringify(spec,null,2));}
for(const name of ['alpine','dunes'])await copyFile(path.join(root,'web/public/wallpapers',name+'.jpg'),path.join(target,'wallpapers',name+'.jpg'));
await writeFile(path.join(target,'catalog.json'),JSON.stringify(result,null,2));console.log('Prepared public catalog and assets in '+target+'. Nothing uploaded.');
