const {chromium}=require('playwright');const fs=require('fs');
(async()=>{const b=await chromium.launch();const p=await b.newPage();
const dir='/tmp/hd/svg';fs.mkdirSync('/tmp/hd/png',{recursive:true});
const only=process.argv.slice(2);
for(const f of fs.readdirSync(dir)){ if(!f.endsWith('.svg'))continue; const stem=f.slice(0,-4); if(only.length&&!only.includes(stem))continue;
 const svg=fs.readFileSync(dir+'/'+f,'utf8');
 await p.setContent(`<html><body style="margin:0">${svg}</body></html>`);
 await (await p.$('svg')).screenshot({path:`/tmp/hd/png/${stem}.png`});}
await b.close()})()
