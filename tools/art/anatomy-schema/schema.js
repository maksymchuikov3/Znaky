/* ------------------------------------------------------------------ */
/* «Будова»: flat 2D schematic of the «Огляд ТЗ» model.                 */
/* Appended to the web3d scene bundle by run.js. Renders one look       */
/* (out = solid side view, xr = see-through side view, sch = top view)  */
/* and reports where each listed part is, in 0…1 of the picture.       */
/* ------------------------------------------------------------------ */
const ALIAS={tyres:'wheels',brakes:EV?'regen':'brakefluid'};
// Parts that are seen from outside even where a ray to their centre hits the body first.
const OUTER=new Set(['tyres','wheels','lights','wipers','exhaust','port','motoTyres','motoLights','motoMirrors','helmet','motoExhaust','stand','transom','outboard','propeller','navlights','anchor','idnumber']);
const pidOf=id=>partMeshes[id]?id:partMeshes[ALIAS[id]]?ALIAS[id]:null;
const hueOf=id=>GROUP[pidOf(id)]||GROUP[id]||'none';
const S={look:'xr',list:[],hi:null,hue:null};
const orth=new THREE.OrthographicCamera(-1,1,1,-1,1,5000);
let edges=null;
function buildEdges(){if(edges)scene.remove(edges);edges=new THREE.Group();const ink=theme==='dark'?0xC9CEDA:0x5A6274;
 ALL.forEach(o=>{if(!o.geometry||!o.visible)return;const sh=shellMeshes.has(o),on=S.hi&&S.hi.includes(o.userData.pid),ghost=S.hi&&!sh&&!on;
  const e=new THREE.LineSegments(new THREE.EdgesGeometry(o.geometry,sh?28:40),new THREE.LineBasicMaterial({color:ink,transparent:true,opacity:on?0.7:ghost?0.12:sh?0.55:0.35}));
  o.updateWorldMatrix(true,false);e.matrixAutoUpdate=false;e.matrix.copy(o.matrixWorld);edges.add(e)});scene.add(edges)}
const baseLook=applyLook;
applyLook=function(){baseLook();const P=HUE[theme],solid=S.look==='out';ground.visible=shadow.visible=false;
 ALL.forEach(o=>{const sh=shellMeshes.has(o),g=hueOf(o.userData.pid);o.userData.ms.forEach(m=>{const u=m.userData;
  if(sh){if(solid){m.color.setHex(m===shell.paint?P.body:(theme==='dark'?0x39404D:0xDCE2EC));m.opacity=m===shell.paint?1:Math.max(u.op0,0.6);m.transparent=m.opacity<1;m.depthWrite=u.dw0}
   else{m.color.setHex(theme==='dark'?0x2C3340:0xEEF2FA);m.opacity=m===shell.paint?0.10:0;m.transparent=true;m.depthWrite=false}}
  else if(S.hi&&!S.hi.includes(o.userData.pid)){m.color.setHex(theme==='dark'?0x4A515E:0xD3D8E2);if(m.emissive){m.emissive.setHex(0);m.emissiveIntensity=0}m.metalness=0;m.roughness=1;m.transparent=true;m.opacity=0.32;m.depthWrite=false}
  else{const h=S.hi?(theme==='dark'?P[S.hue]:new THREE.Color(P[S.hue]).lerp(new THREE.Color(0x2E3A55),0.18).getHex()):P[g];m.color.setHex(h);if(m.emissive){m.emissive.setHex(h);m.emissiveIntensity=0.55}m.metalness=0;m.roughness=1;if(S.hi){m.transparent=false;m.opacity=1;m.depthWrite=true}}
  m.needsUpdate=true})})};
const RC=new THREE.Raycaster(),c3=new THREE.Vector3();
function anchor(id){const objs=partMeshes[pidOf(id)];if(!objs)return null;let best=objs[0],bd=1e9;
 objs.forEach(o=>{o.getWorldPosition(c3);const d=S.look==='sch'?-c3.y:-c3.z;if(d<bd){bd=d;best=o}});
 bb.makeEmpty();bb.expandByObject(best);bb.getCenter(c3);const p=c3.clone().project(orth);
 if(S.look==='out'&&!OUTER.has(id)){RC.setFromCamera(new THREE.Vector2(p.x,p.y),orth);
  const h=RC.intersectObjects(ALL.filter(x=>x.visible&&x.userData.ms&&x.userData.ms.some(m=>m.opacity>0.5)),false)[0];if(h&&h.object.userData.pid!==pidOf(id))return null}
 return p}
// Badges sit in a row above and a row below the picture, each with an elbow leader to its part.
function layout(W,H){const out=[];
 const pts=S.list.map((id,i)=>{const p=anchor(id);return p&&{id,n:i+1,hue:hueOf(id),x:(p.x+1)/2*W,y:(1-p.y)/2*H}}).filter(Boolean);
 const sy=[...pts].sort((a,b)=>a.y-b.y),half=Math.floor(sy.length/2);
 const row=(arr,y)=>{if(!arr.length)return;arr.sort((a,b)=>a.x-b.x);const gap=Math.min(24,(W-24)/arr.length);
  const x0=Math.max(14,Math.min(W-14-(arr.length-1)*gap,arr.reduce((a,p)=>a+p.x,0)/arr.length-(arr.length-1)*gap/2));
  arr.forEach((p,i)=>out.push({id:p.id,n:p.n,hue:p.hue,ax:+(p.x/W).toFixed(4),ay:+(p.y/H).toFixed(4),bx:+((x0+i*gap)/W).toFixed(4),by:+(y/H).toFixed(4)}))};
 row(sy.slice(0,half),14);row(sy.slice(half),H-14);return out}
labels=function(){const r=canvas.getBoundingClientRect(),W=r.width,H=r.height;svg.innerHTML='';ov.innerHTML='';
 buildEdges();const box=new THREE.Box3().setFromObject(carGroup),c=box.getCenter(new THREE.Vector3()),sz=box.getSize(new THREE.Vector3());
 const top=S.look==='sch',fill=S.hi?0.86:0.5,half=top?Math.max(sz.x/2*(S.hi?1.1:1.04),sz.z/2*W/(H*fill)):Math.max(sz.x/2*(S.hi?1.1:1.04),sz.y/2*W/(H*fill));
 Object.assign(orth,{left:-half,right:half,top:half*H/W,bottom:-half*H/W});
 if(top){orth.up.set(0,0,-1);orth.position.set(c.x,c.y+1500,c.z)}else{orth.up.set(0,1,0);orth.position.set(c.x,c.y,c.z+1500)}
 if(S.hi&&(KIND==='car'||KIND==='ev')){const hb=new THREE.Box3();S.hi.forEach(id=>(partMeshes[id]||[]).forEach(o=>hb.expandByObject(o)));
  if(!hb.isEmpty()){const hc=hb.getCenter(new THREE.Vector3()),hs=hb.getSize(new THREE.Vector3());
   const span=top?Math.max(hs.x,hs.z*W/H):Math.max(hs.x,hs.y*W/H),h2=Math.min(half,Math.max(sz.x*0.36,span*0.95));
   Object.assign(orth,{left:-h2,right:h2,top:h2*H/W,bottom:-h2*H/W});
   const cx=Math.max(box.min.x+h2*0.9,Math.min(box.max.x-h2*0.9,hc.x)),vy=top?c.z:c.y;
   if(top){orth.position.set(cx,c.y+1500,vy);c.set(cx,c.y,vy)}else{orth.position.set(cx,vy,c.z+1500);c.set(cx,vy,c.z)}}}
 orth.lookAt(c);orth.updateProjectionMatrix();renderer.render(scene,orth);
 window.__out=S.hi?[]:layout(W,H);window.__frames=(window.__frames||0)+1};
rz.schema=o=>{Object.assign(S,o);theme=o.theme;document.body.dataset.theme=theme;document.getElementById('grid').style.display='none';
 from=null;Object.assign(cur,{...DEF,explode:0,focusAmt:0});goal={...cur};focus=null;window.__frames=0;kick()};
