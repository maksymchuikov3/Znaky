// Renders the «Огляд ТЗ» card animations into feature/car/src/main/assets/overview/art:
// <system id>_<theme>.webp = 8 frames of 540×330 in a 4×2 sheet (transparent). Close-up of the system's parts
// in the flat «схема» style, moving as they do in life (cards.json: parts, view, motion).
// Usage: node cards.js [part N of M] — several copies in parallel split the work.
const fs=require('fs'),path=require('path'),{execSync}=require('child_process'),{chromium}=require('playwright');
const ROOT=path.resolve(__dirname,'../../..'),WEB=path.join(ROOT,'feature/car/web3d'),OUT=path.join(ROOT,'feature/car/src/main/assets/overview/art');
const FRAMES=8,[part,of]=[+(process.argv[2]||0),+(process.argv[3]||1)];
const TMP=path.join(__dirname,'.build-cards'+part);fs.mkdirSync(TMP,{recursive:true});
fs.writeFileSync(path.join(TMP,'entry.js'),[path.join(WEB,'head.js'),...fs.readdirSync(path.join(WEB,'src')).sort().map(f=>path.join(WEB,'src',f)),path.join(__dirname,'schema.js')].map(f=>fs.readFileSync(f,'utf8')).join('\n'));
execSync(`npx esbuild ${TMP}/entry.js --bundle --minify --format=iife --target=chrome90 --outfile=${TMP}/rz.js`,{cwd:__dirname,stdio:'inherit'});
fs.copyFileSync(path.join(WEB,'index.html'),path.join(TMP,'index.html'));
const cards=JSON.parse(fs.readFileSync(path.join(__dirname,'cards.json'),'utf8'));
const groups={};for(const v of JSON.parse(fs.readFileSync(path.join(ROOT,'feature/car/src/main/assets/overview/overview.json'),'utf8')).vehicles)for(const g of v.groups)for(const s of g.systems)groups[s.id]=g.hue;
fs.mkdirSync(OUT,{recursive:true});
const jobs=[];Object.entries(cards).forEach(([id,c])=>['light','dark'].forEach(theme=>jobs.push([id,c,theme])));
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 for(const [id,c,theme] of jobs.filter((_,i)=>i%of===part)){
  const dest=`${OUT}/${id}_${theme}.webp`;if(fs.existsSync(dest)&&!process.env.FORCE)continue;
  try{const scene=id.split('-')[0];const p=await b.newPage({viewport:{width:360,height:220},deviceScaleFactor:1.5});p.on('pageerror',e=>console.log('ERR',id,e.message));
  await p.goto('file://'+TMP+'/index.html#'+scene);await p.waitForFunction(()=>window.rz&&rz.schema);
  await p.evaluate(o=>rz.schema(o),{look:c.look,theme,list:[],hi:c.parts,hue:groups[id],anim:c.motion,zoom:true,t:0});await p.waitForFunction(()=>window.__frames>2,null,{timeout:90000});
  const shots=[];for(let f=0;f<FRAMES;f++){await p.evaluate(t=>rz.frame(t),f/FRAMES);await p.waitForFunction(()=>window.__frames>1,null,{timeout:90000});
   const png=path.join(TMP,`f${f}.png`);await p.screenshot({path:png,omitBackground:true});shots.push(png)}
  execSync(`python3 -c "
from PIL import Image
fs='${shots.join(',')}'.split(',');s=Image.new('RGBA',(540*4,330*2))
for i,f in enumerate(fs): s.paste(Image.open(f).convert('RGBA').resize((540,330)),((i%4)*540,(i//4)*330))
s.save('${dest}',quality=86,method=4)"`);
  await p.close();console.log('ok',id,theme)}catch(e){console.log('FAIL',id,theme,e.message.split('\n')[0])}}
 await b.close()})();
