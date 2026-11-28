const {chromium}=require('playwright');
(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:1200,height:520}});
for(const f of process.argv.slice(2)){const svg=require('fs').readFileSync(f,'utf8').replace('<svg ','<svg width="1200" height="520" ');
await p.setContent(`<html><body style="margin:0;background:transparent">${svg}</body></html>`);
await p.screenshot({path:f.replace('.svg','.png'),omitBackground:true,clip:{x:0,y:0,width:1200,height:520}});}
await b.close();})();
