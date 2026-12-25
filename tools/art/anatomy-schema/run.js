// Renders the «Будова» schematics into feature/car/src/main/assets/anatomy/schema:
// <kind>_<look>_<theme>.webp — the whole vehicle in greys (1080×900, transparent);
// parts/<kind>_<look>_<id>.webp — one part in blue, cropped, the same for both themes;
// <kind>_<look>.json — for every part seen in the view: its point and the box of its picture, in 0…1.
// Needs node with three@0.160.0, esbuild@0.24.0 and playwright: `node run.js [kind…]` from this folder.
const fs=require('fs'),path=require('path'),{execFileSync,execSync}=require('child_process'),{chromium}=require('playwright');
const ROOT=path.resolve(__dirname,'../../..'),WEB=path.join(ROOT,'feature/car/web3d'),OUT=path.join(ROOT,'feature/car/src/main/assets/anatomy/schema');
const TMP=path.join(__dirname,'.build');fs.mkdirSync(TMP,{recursive:true});fs.mkdirSync(path.join(OUT,'parts'),{recursive:true});
fs.writeFileSync(path.join(TMP,'entry.js'),[path.join(WEB,'head.js'),...fs.readdirSync(path.join(WEB,'src')).sort().map(f=>path.join(WEB,'src',f)),path.join(__dirname,'schema.js')].map(f=>fs.readFileSync(f,'utf8')).join('\n'));
execSync(`npx esbuild ${TMP}/entry.js --bundle --minify --format=iife --target=chrome90 --outfile=${TMP}/rz.js`,{cwd:__dirname,stdio:'inherit'});
fs.copyFileSync(path.join(WEB,'index.html'),path.join(TMP,'index.html'));
const kinds=JSON.parse(fs.readFileSync(path.join(ROOT,'feature/car/src/main/assets/anatomy/parts.json'),'utf8')).kinds;
const SCENE={ice:'car',ev:'ev',moto:'moto',boat:'boat'},W=1080,H=900;
// Saves the picture as webp; with crop, cuts it to its pixels and prints the box.
const SAVE=`
import sys
from PIL import Image
src,dest,crop=sys.argv[1:4]
im=Image.open(src).convert('RGBA');box=im.getbbox()
if crop=='1' and box: im=im.crop(box)
if crop!='1' or box: im.save(dest,quality=82 if crop=='1' else 88,method=6)
print(*(box or []))`;
const save=(png,dest,crop)=>execFileSync('python3',['-c',SAVE,png,dest,crop?'1':'0']).toString().trim().split(' ').filter(Boolean).map(Number);
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 const todo=[];for(const kind of process.argv.length>2?process.argv.slice(2):Object.keys(SCENE))for(const look of ['out','xr','sch'])todo.push([kind,look]);
 const worker=async w=>{let job;while((job=todo.shift())){const [kind,look]=job,list=kinds[kind].parts,png=path.join(TMP,`shot${w}.png`);
  const p=await b.newPage({viewport:{width:W/3,height:H/3},deviceScaleFactor:3});p.on('pageerror',e=>console.log('ERR',kind,look,e.message));
  await p.goto('file://'+TMP+'/index.html#'+SCENE[kind]);await p.addStyleTag({content:'html,body{background:transparent!important}'});await p.waitForFunction(()=>window.rz&&rz.schema);
  const draw=async o=>{await p.evaluate(o=>rz.schema(o),{look,list,...o});await p.waitForFunction(()=>window.__frames>1,null,{timeout:90000});await p.screenshot({path:png,omitBackground:true})};
  let seen;for(const theme of ['light','dark']){await draw({theme,layer:'base',hi:null});seen=await p.evaluate(()=>window.__out);save(png,`${OUT}/${kind}_${look}_${theme}.webp`)}
  for(const part of seen){const id=await p.evaluate(i=>rz.pid(i),part.id);await draw({theme:'light',layer:'part',hi:[id]});
   const box=save(png,`${OUT}/parts/${kind}_${look}_${part.id}.webp`,true);if(box.length)part.box=box.map((v,i)=>+(v/(i%2?H:W)).toFixed(4))}
  fs.writeFileSync(`${OUT}/${kind}_${look}.json`,JSON.stringify(seen));await p.close();console.log('ok',kind,look,seen.length)}};
 await Promise.all([0,1,2].map(worker));await b.close()})();
