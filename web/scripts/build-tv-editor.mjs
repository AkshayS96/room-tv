import { createRequire } from 'node:module';
import { mkdir, copyFile, writeFile, readFile, readdir } from 'node:fs/promises';
import { fileURLToPath } from 'node:url';
import path from 'node:path';
import { gzipSync } from 'node:zlib';
import { createHash } from 'node:crypto';
const require = createRequire(import.meta.url);
const { webpack } = require('next/dist/compiled/webpack/webpack');
const root = fileURLToPath(new URL('..', import.meta.url));
const output = path.resolve(root, '../launcher/app/src/main/assets/studio');
await mkdir(path.join(output, 'fonts'), { recursive: true });
await new Promise((resolve, reject) => {
  const compiler = webpack({ mode: 'production', context: root, target: ['web', 'es2020'],
    entry: { editor: './src/local-entry.tsx', qr: './local/qr.js' },
    output: { path: output, filename: '[name].js' },
    resolve: { extensions: ['.tsx', '.ts', '.js', '.mjs'] },
    module: { rules: [{ test: /\.tsx?$/, exclude: /node_modules/, use: path.join(root, 'scripts/typescript-loader.cjs') }] },
    optimization: { minimize: false, splitChunks: false, runtimeChunk: false },
    devtool: false, performance: { hints: false },
  });
  compiler.run((error, stats) => compiler.close(() => {
    if (error || stats.hasErrors()) reject(error || new Error(stats.toString({ all: false, errors: true })));
    else { console.log(stats.toString({ all: false, assets: true })); resolve(); }
  }));
});
// Next's bundled webpack has no standalone default minimizer. Use its bundled Terser explicitly.
const { minify } = require('next/dist/compiled/terser');
for (const name of ['editor.js', 'qr.js']) {
  const file = path.join(output, name), source = await readFile(file, 'utf8');
  const result = await minify(source, { ecma: 2020, compress: { passes: 2 }, mangle: true, format: { comments: /^!/ } });
  await writeFile(file, result.code);
}
await mkdir(path.join(output, 'wallpapers'), {recursive:true});
for (const name of await readdir(path.join(root,'public/wallpapers'))) await copyFile(path.join(root,'public/wallpapers',name),path.join(output,'wallpapers',name));
await copyFile(path.join(root, 'public/theme-library/catalog.json'), path.join(output, 'theme-catalog.json'));
await copyFile(path.join(root, 'src/app/globals.css'), path.join(output, 'editor.css'));
await copyFile(path.join(root, 'public/fonts/outfit.ttf'), path.join(output, 'fonts/outfit.ttf'));
await copyFile(path.join(root, 'public/fonts/LICENSE.txt'), path.join(output, 'fonts/LICENSE.txt'));
for(const file of ['favicon.svg','favicon.ico','apple-touch-icon.png'])await copyFile(path.join(root,'public',file),path.join(output,file));
const head = '<!doctype html><html lang="en"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="referrer" content="no-referrer"><link rel="icon" type="image/svg+xml" href="/favicon.svg?v=1"><link rel="alternate icon" type="image/x-icon" href="/favicon.ico?v=1"><link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png?v=1">';
const version = createHash('sha256').update(await readFile(path.join(output, 'editor.js'))).update(await readFile(path.join(output, 'editor.css'))).digest('hex').slice(0,12);
await writeFile(path.join(output, 'index.html'), `${head}<title>Room TV editor</title><link rel="stylesheet" href="/editor.css?v=${version}"><body><div id="root"></div><script src="/editor.js?v=${version}" defer></script></body></html>`);
await writeFile(path.join(output, 'qr.html'), `${head}<title>Connect to Room</title><body style="margin:0;background:white"><div id="qr"></div><script src="qr.js"></script></body></html>`);
console.log('Offline editor packaged in launcher assets. No Next.js server is needed on the TV.');

for (const file of ['editor.js','editor.css','fonts/outfit.ttf']) await writeFile(path.join(output, file+'.gz'), gzipSync(await readFile(path.join(output,file)), {level:9}));
console.log('Minified editor:', (await readFile(path.join(output,'editor.js'))).length, 'bytes; gzip:', (await readFile(path.join(output,'editor.js.gz'))).length, 'bytes.');
