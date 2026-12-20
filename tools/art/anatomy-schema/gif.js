// Card-motion samples: node gif.js → .gif/<variant>-<id>-<theme>-<frame>.png
const fs=require('fs'),path=require('path'),{execSync}=require('child_process'),{chromium}=require('playwright');
const ROOT=path.resolve(__dirname,'../../..'),WEB=path.join(ROOT,'feature/car/web3d');
const TMP=path.join(__dirname,'.build-gif');fs.mkdirSync(TMP,{recursive:true});const OUT=path.join(__dirname,'.gif');fs.mkdirSync(OUT,{recursive:true});
fs.writeFileSync(path.join(TMP,'entry.js'),[path.join(WEB,'head.js'),...fs.readdirSync(path.join(WEB,'src')).sort().map(f=>path.join(WEB,'src',f)),path.join(__dirname,'schema.js')].map(f=>fs.readFileSync(f,'utf8')).join('\n'));
execSync(`npx esbuild ${TMP}/entry.js --bundle --minify --format=iife --target=chrome90 --outfile=${TMP}/rz.js`,{cwd:__dirname,stdio:'inherit'});
fs.copyFileSync(path.join(WEB,'index.html'),path.join(TMP,'index.html'));
const N={'car-3-2':{scene:'car',hi:['wheels','suspension'],look:'sch',hue:'blue',motion:'toe'},'ev-0-0':{scene:'ev',hi:['evbattery'],look:'xr',hue:'green',motion:'glow'},'moto-1-2':{scene:'moto',hi:['fork','rearShock'],look:'xr',hue:'red',motion:'squeeze'}};
const V={A:n=>({anim:'pulse',zoom:false}),B:n=>({anim:'lift',zoom:false,look:'xr'}),C:n=>({anim:n.motion,zoom:true})};
const [part,of]=[+(process.argv[2]||0),+(process.argv[3]||1)];const jobs=[];
for(const v in V)for(const id in N)for(const theme of ['light','dark'])jobs.push([v,id,theme]);
(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});
 for(const [v,id,theme] of jobs.filter((_,i)=>i%of===part)){const n=N[id];
  const p=await b.newPage({viewport:{width:360,height:220},deviceScaleFactor:1.5});p.on('pageerror',e=>console.log('ERR',e.message));
  await p.goto('file://'+TMP+'/index.html#'+n.scene);await p.waitForFunction(()=>window.rz&&rz.schema);
  await p.evaluate(o=>rz.schema(o),{look:n.look,theme,list:[],hi:n.hi,hue:n.hue,t:0,...V[v](n)});await p.waitForFunction(()=>window.__frames>2,null,{timeout:90000});
  for(let f=0;f<12;f++){await p.evaluate(t=>rz.frame(t),f/12);await p.waitForFunction(()=>window.__frames>1,null,{timeout:90000});
   await p.screenshot({path:`${OUT}/${v}-${id}-${theme}-${String(f).padStart(2,'0')}.png`,omitBackground:true})}
  await p.close();console.log('ok',v,id,theme)}
 await b.close()})();
