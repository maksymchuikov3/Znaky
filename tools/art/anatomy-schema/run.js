// Renders the «Будова» schematics into feature/car/src/main/assets/anatomy/schema:
// <kind>_<look>_<theme>.webp (1080×900, transparent) and <kind>_<look>.json (badge layout).
// Needs node with three@0.160.0, esbuild@0.24.0 and playwright: `node run.js` from this folder.
const fs=require('fs'),path=require('path'),{execSync}=require('child_process'),{chromium}=require('playwright');
const ROOT=path.resolve(__dirname,'../../..'),WEB=path.join(ROOT,'feature/car/web3d'),OUT=path.join(ROOT,'feature/car/src/main/assets/anatomy/schema');
const TMP=path.join(__dirname,'.build');fs.mkdirSync(TMP,{recursive:true});
fs.writeFileSync(path.join(TMP,'entry.js'),[path.join(WEB,'head.js'),...fs.readdirSync(path.join(WEB,'src')).sort().map(f=>path.join(WEB,'src',f)),path.join(__dirname,'schema.js')].map(f=>fs.readFileSync(f,'utf8')).join('\n'));
execSync(`npx esbuild ${TMP}/entry.js --bundle --minify --format=iife --target=chrome90 --outfile=${TMP}/rz.js`,{cwd:__dirname,stdio:'inherit'});
fs.copyFileSync(path.join(WEB,'index.html'),path.join(TMP,'index.html'));
const kinds=JSON.parse(fs.readFileSync(path.join(ROOT,'feature/car/src/main/assets/anatomy/parts.json'),'utf8')).kinds;
const SCENE={ice:'car',ev:'ev',moto:'moto',boat:'boat'};
fs.mkdirSync(OUT,{recursive:true});
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 for(const kind of Object.keys(SCENE))for(const look of ['out','xr','sch'])for(const theme of ['light','dark']){
  const p=await b.newPage({viewport:{width:360,height:300},deviceScaleFactor:3});p.on('pageerror',e=>console.log('ERR',e.message));
  await p.goto('file://'+TMP+'/index.html#'+SCENE[kind]);await p.waitForFunction(()=>window.rz&&rz.schema);
  await p.evaluate(o=>rz.schema(o),{look,theme,list:kinds[kind].parts});await p.waitForFunction(()=>window.__frames>2,null,{timeout:90000});
  const png=path.join(TMP,'shot.png');await p.screenshot({path:png,omitBackground:true});
  execSync(`python3 -c "from PIL import Image;Image.open('${png}').save('${OUT}/${kind}_${look}_${theme}.webp',quality=88,method=6)"`);
  if(theme==='light')fs.writeFileSync(path.join(OUT,`${kind}_${look}.json`),JSON.stringify(await p.evaluate(()=>window.__out)));
  await p.close();console.log('ok',kind,look,theme)}
 await b.close()})();
