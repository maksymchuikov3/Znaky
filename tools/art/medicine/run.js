const {chromium}=require('playwright');const fs=require('fs');(async()=>{const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});const p=await b.newPage();
p.on('pageerror',e=>console.log('ERR',e.message));p.on('console',m=>console.log(m.text()));
await p.goto('http://localhost:8766/page.html');await p.waitForFunction('window.ready',null,{timeout:60000});
fs.mkdirSync("/tmp/med/hi",{recursive:true});
for(const id of process.argv[2].split(','))for(const th of (process.argv[3]||'L').split(',')){const u=await p.evaluate(([i,t])=>window.renderIll(i,t,1200,900),[id,th]);fs.writeFileSync(`/tmp/med/hi/${id}_${th}.png`,Buffer.from(u.split(',')[1],'base64'));}
await b.close()})();
