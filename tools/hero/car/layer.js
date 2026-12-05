const {chromium}=require('playwright');(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:1200,height:520}});
for(const h of ['d','n']){await p.goto('file://'+process.cwd()+'/layer.html?'+h);await p.waitForTimeout(200);await p.screenshot({path:'veh_'+h+'.png',omitBackground:true});}await b.close()})()
