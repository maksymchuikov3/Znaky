const {chromium}=require('playwright');const fs=require('fs');const http=require('http');const path=require('path');
const srv=http.createServer((q,r)=>{const f=path.join(__dirname,q.url.split('?')[0]);try{const b=fs.readFileSync(f);r.setHeader('content-type',f.endsWith('.js')?'text/javascript':'text/html');r.end(b);}catch{r.statusCode=404;r.end();}}).listen(+process.argv[5]||8765,async()=>{
const b=await chromium.launch({args:['--use-gl=angle','--use-angle=swiftshader','--enable-unsafe-swiftshader']});const p=await b.newPage();p.on('console',m=>m.type()=='error'&&console.log(m.text()));p.on('pageerror',e=>console.log('ERR',e.message));
await p.goto(`http://localhost:${+process.argv[5]||8765}/page.html`);await p.waitForFunction('window.ready',null,{timeout:60000});fs.mkdirSync('out',{recursive:true});
const want=process.argv[2]==='all'?null:process.argv[2].split(',');const ths=(process.argv[3]||'L,D').split(',');
for(const [id,fl] of await p.evaluate('ids()')){if(want&&!want.includes(id))continue;for(const t of ths)for(const ph of fl?['on','off']:['on']){const u=await p.evaluate(a=>draw(...a),[id,t,ph,+process.argv[4]||1]);fs.writeFileSync(`out/${id}_${t}${ph=='off'?'_off':''}.png`,Buffer.from(u.split(',')[1],'base64'));}}
await b.close();srv.close();});
