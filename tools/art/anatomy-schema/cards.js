// Renders the «Огляд ТЗ» card pictures into feature/car/src/main/assets/overview/art:
// <system id>_<theme>.webp (1080×660, transparent): the whole vehicle as a flat schematic with the
// system's parts in its group colour. Which parts and which view: cards.json. Usage: node cards.js [part N of M]
const fs=require('fs'),path=require('path'),{execSync}=require('child_process'),{chromium}=require('playwright');
const ROOT=path.resolve(__dirname,'../../..'),WEB=path.join(ROOT,'feature/car/web3d'),OUT=path.join(ROOT,'feature/car/src/main/assets/overview/art');
const [part,of]=[+(process.argv[2]||0),+(process.argv[3]||1)];
const TMP=path.join(__dirname,'.build-cards'+part);fs.mkdirSync(TMP,{recursive:true});
fs.writeFileSync(path.join(TMP,'entry.js'),[path.join(WEB,'head.js'),...fs.readdirSync(path.join(WEB,'src')).sort().map(f=>path.join(WEB,'src',f)),path.join(__dirname,'schema.js')].map(f=>fs.readFileSync(f,'utf8')).join('\n'));
execSync(`npx esbuild ${TMP}/entry.js --bundle --minify --format=iife --target=chrome90 --outfile=${TMP}/rz.js`,{cwd:__dirname,stdio:'inherit'});
fs.copyFileSync(path.join(WEB,'index.html'),path.join(TMP,'index.html'));
const cards=JSON.parse(fs.readFileSync(path.join(__dirname,'cards.json'),'utf8'));
const groups={};for(const v of JSON.parse(fs.readFileSync(path.join(ROOT,'feature/car/src/main/assets/overview/overview.json'),'utf8')).vehicles)for(const g of v.groups)for(const s of g.systems)groups[s.id]=g.hue;
fs.mkdirSync(OUT,{recursive:true});
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 Object.entries(cards).forEach(([id,v],i)=>{if(i%of===part)todo.push([id,v])});
 for(const [id,v] of todo)for(const theme of ['light','dark']){
  const look=['out','sch'].find(l=>v.includes(l))||'xr',hi=v.filter(x=>x!=='out'&&x!=='sch'),scene=id.split('-')[0]==='car'?'car':id.split('-')[0];
  const p=await b.newPage({viewport:{width:360,height:220},deviceScaleFactor:3});p.on('pageerror',e=>console.log('ERR',e.message));
  await p.goto('file://'+TMP+'/index.html#'+scene);await p.waitForFunction(()=>window.rz&&rz.schema);
  await p.evaluate(o=>rz.schema(o),{look,theme,list:[],hi,hue:groups[id]});await p.waitForFunction(()=>window.__frames>2,null,{timeout:90000});
  const png=path.join(TMP,'shot.png');await p.screenshot({path:png,omitBackground:true});
  execSync(`python3 -c "from PIL import Image;Image.open('${png}').save('${OUT}/${id}_${theme}.webp',quality=88,method=6)"`);
  await p.close();console.log('ok',id,theme)}
 await b.close()})();
const todo=[];
