/* ------------------------------------------------------------------ */
/* «Будова»: flat 2D schematic of the «Огляд ТЗ» model.                 */
/* Appended to the web3d scene bundle by run.js. Renders one look       */
/* (out = solid side view, xr = see-through side view, sch = top view)  */
/* and reports where each listed part is, in 0…1 of the picture.       */
/* ------------------------------------------------------------------ */
const MESH_OF={tyres:'wheels',brakes:EV?'regen':'brakefluid'};
// Parts that are seen from outside even where a ray to their centre hits the body first.
const OUTER=new Set(['tyres','wheels','lights','wipers','exhaust','port','motoTyres','motoLights','motoMirrors','helmet','motoExhaust','stand','transom','outboard','propeller','navlights','anchor','idnumber']);
const pidOf=id=>partMeshes[id]?id:partMeshes[MESH_OF[id]]?MESH_OF[id]:null;
const hueOf=id=>GROUP[pidOf(id)]||GROUP[id]||'none';
const S={look:'xr',list:[],hi:null,hue:null,anim:null,t:0,zoom:false,layer:null};
// «Будова» pictures are built from two layers in the same frame: 'base' — the whole vehicle in greys with strong
// outlines, 'part' — only the parts in S.hi, solid blue, laid over the base when that part is chosen.
const PART=0x6F97E8;
const orth=new THREE.OrthographicCamera(-1,1,1,-1,1,5000);
let edges=null,edgeTheme=null;
// Outline of every mesh; built once per theme, then only moved with its mesh.
function buildEdges(){if(edges&&edgeTheme===theme&&!S.layer){carGroup.updateMatrixWorld(true);edges.children.forEach(e=>{e.matrix.copy(e.userData.src.matrixWorld);e.visible=e.userData.src.visible});return}
 if(edges)scene.remove(edges);edges=new THREE.Group();edgeTheme=theme;const ink=theme==='dark'?0xC9CEDA:0x5A6274;carGroup.updateMatrixWorld(true);
 ALL.forEach(o=>{if(!o.geometry)return;const sh=shellMeshes.has(o),on=S.hi&&S.hi.includes(o.userData.pid),ghost=S.hi&&!sh&&!on,L=S.layer;if(L==='part'&&!isOn(o))return;
  const e=new THREE.LineSegments(new THREE.EdgesGeometry(o.geometry,sh?28:40),new THREE.LineBasicMaterial({color:L==='part'?0x2F4C8F:L?(theme==='dark'?0xDDE3F0:0x3C465C):ink,transparent:true,opacity:L==='part'?0.6:L?(sh?0.85:0.38):on?0.7:ghost?0.12:sh?0.55:0.35}));
  e.userData.src=o;e.matrixAutoUpdate=false;e.matrix.copy(o.matrixWorld);e.visible=o.visible;edges.add(e)});scene.add(edges)}
const baseLook=applyLook;
applyLook=function(){baseLook();const P=HUE[theme],solid=S.look==='out';shadow.visible=false;if(S.layer){layerLook(solid);return}
 ALL.forEach(o=>{const sh=shellMeshes.has(o),g=hueOf(o.userData.pid);o.userData.ms.forEach(m=>{const u=m.userData;
  if(sh){if(solid){m.color.setHex(m===shell.paint?P.body:(theme==='dark'?0x39404D:0xDCE2EC));m.opacity=m===shell.paint?1:Math.max(u.op0,0.6);m.transparent=m.opacity<1;m.depthWrite=u.dw0}
   else{m.color.setHex(theme==='dark'?0x2C3340:0xEEF2FA);m.opacity=m===shell.paint?0.10:0;m.transparent=true;m.depthWrite=false}}
  else if(S.hi&&!S.hi.includes(o.userData.pid)){m.color.setHex(theme==='dark'?0x4A515E:0xD3D8E2);if(m.emissive){m.emissive.setHex(0);m.emissiveIntensity=0}m.metalness=0;m.roughness=1;m.transparent=true;m.opacity=0.32;m.depthWrite=false}
  else{const h=S.hi?(theme==='dark'?P[S.hue]:new THREE.Color(P[S.hue]).lerp(new THREE.Color(0x2E3A55),0.18).getHex()):P[g];m.color.setHex(h);if(m.emissive){m.emissive.setHex(h);m.emissiveIntensity=0.55}m.metalness=0;m.roughness=1;if(S.hi){m.transparent=false;m.opacity=1;m.depthWrite=true}}
  m.needsUpdate=true})});
 if(S.hi&&S.anim){const t=S.t,w=Math.sin(Math.PI*t)**2;S.hi.forEach(id=>(partMeshes[id]||[]).forEach(obj=>{const u=obj.userData;if(!u.r0){u.r0=obj.rotation.clone();u.s0=obj.scale.clone()}
  obj.rotation.copy(u.r0);obj.scale.copy(u.s0);
  if(S.anim==='lift'){obj.position.y+=(KIND==='boat'?50:60)*w;obj.rotation.y=u.r0.y+0.6*Math.sin(2*Math.PI*t)}
  if(S.anim==='toe')obj.rotation.y=u.r0.y+0.16*Math.sin(2*Math.PI*t);
  if(S.anim==='squeeze')obj.scale.y=u.s0.y*(1-0.16*w);
  if(S.anim==='spin')obj.rotation.z=u.r0.z-2*Math.PI*t;
  if(S.anim==='glow'){const k=1+0.05*w;obj.scale.set(u.s0.x*k,u.s0.y*k,u.s0.z*k)}
  obj.traverse(o=>{if(!o.isMesh)return;(o.userData.ms||[]).forEach(m=>{if(m.emissive&&(S.anim==='glow'||S.anim==='pulse'))m.emissiveIntensity=0.4+0.9*w})})}))}
};
function layerLook(solid){const dark=theme==='dark',P=HUE[theme];
 ALL.forEach(o=>{const sh=shellMeshes.has(o),on=isOn(o);
  if(S.layer==='part'){o.visible=on;if(on)o.userData.ms.forEach(m=>{m.color.setHex(PART);if(m.emissive){m.emissive.setHex(PART);m.emissiveIntensity=0.45}m.metalness=0;m.roughness=1;m.transparent=false;m.opacity=1;m.depthWrite=true;m.needsUpdate=true});return}
  o.userData.ms.forEach(m=>{const u=m.userData,paint=m===shell.paint;
   if(sh&&solid){m.color.setHex(paint?P.body:dark?0x39404D:0xDCE2EC);m.opacity=paint?1:Math.max(u.op0,0.6);m.transparent=m.opacity<1;m.depthWrite=u.dw0}
   else if(sh){m.color.setHex(dark?0x2C3340:0xBCC8E2);m.opacity=paint?0.22:0.05;m.transparent=true;m.depthWrite=false}
   else{m.color.setHex(dark?0x7C869B:0xAEB8CC);if(m.emissive){m.emissive.setHex(0);m.emissiveIntensity=0}m.metalness=0;m.roughness=1;m.transparent=true;m.opacity=0.55;m.depthWrite=false}
   m.needsUpdate=true})})}
// The hull of the boat is its body, not a separate part of the model.
const isOn=o=>!!S.hi&&S.hi.some(id=>id==='hull'?shellMeshes.has(o)&&o.userData.ms.includes(shell.paint):o.userData.pid===id);
const RC=new THREE.Raycaster(),c3=new THREE.Vector3();
function anchor(id){const objs=id==='hull'?ALL.filter(o=>shellMeshes.has(o)&&o.userData.ms.includes(shell.paint)):partMeshes[pidOf(id)];if(!objs)return null;let best=objs[0],bd=1e9;
 objs.forEach(o=>{o.getWorldPosition(c3);const d=S.look==='sch'?-c3.y:-c3.z;if(d<bd){bd=d;best=o}});
 bb.makeEmpty();bb.expandByObject(best);bb.getCenter(c3);const p=c3.clone().project(orth);
 if(S.look==='out'&&!OUTER.has(id)&&id!=='hull'){RC.setFromCamera(new THREE.Vector2(p.x,p.y),orth);
  const h=RC.intersectObjects(ALL.filter(x=>x.visible&&x.userData.ms&&x.userData.ms.some(m=>m.opacity>0.5)),false)[0];if(h&&h.object.userData.pid!==pidOf(id))return null}
 return p}
// Where each listed part is, in 0…1 of the picture; parts that the view does not show are left out.
function layout(){return S.list.map((id,i)=>{const p=anchor(id);return p&&{id,n:i+1,ax:+((p.x+1)/2).toFixed(4),ay:+((1-p.y)/2).toFixed(4)}}).filter(Boolean)}
labels=function(){const r=canvas.getBoundingClientRect(),W=r.width,H=r.height;svg.innerHTML='';ov.innerHTML='';if(S.layer){scene.background=null;carGroup.updateMatrixWorld(true)}
 buildEdges();const box=new THREE.Box3().setFromObject(carGroup),c=box.getCenter(new THREE.Vector3()),sz=box.getSize(new THREE.Vector3());
 const top=S.look==='sch',fill=S.layer?0.7:S.hi?0.86:0.5,half=top?Math.max(sz.x/2*(S.layer||S.hi?1.1:1.04),sz.z/2*W/(H*fill)):Math.max(sz.x/2*(S.layer||S.hi?1.1:1.04),sz.y/2*W/(H*fill));
 Object.assign(orth,{left:-half,right:half,top:half*H/W,bottom:-half*H/W});
 if(top){orth.up.set(0,0,-1);orth.position.set(c.x,c.y+1500,c.z)}else{orth.up.set(0,1,0);orth.position.set(c.x,c.y,c.z+1500)}
 if(!S.layer&&S.hi&&(S.zoom||KIND==='car'||KIND==='ev')){const hb=new THREE.Box3();S.hi.forEach(id=>(partMeshes[id]||[]).forEach(o=>hb.expandByObject(o)));
  if(!hb.isEmpty()){const hc=hb.getCenter(new THREE.Vector3()),hs=hb.getSize(new THREE.Vector3());
   const span=top?Math.max(hs.x,hs.z*W/H):Math.max(hs.x,hs.y*W/H),h2=S.zoom?Math.max(span*0.8,sz.x*0.2):Math.min(half,Math.max(sz.x*0.36,span*0.95));
   Object.assign(orth,{left:-h2,right:h2,top:h2*H/W,bottom:-h2*H/W});
   const cx=S.zoom?hc.x:Math.max(box.min.x+h2*0.9,Math.min(box.max.x-h2*0.9,hc.x)),vy=S.zoom?(top?hc.z:hc.y):(top?c.z:c.y);
   if(top){orth.position.set(cx,c.y+1500,vy);c.set(cx,c.y,vy)}else{orth.position.set(cx,vy,c.z+1500);c.set(cx,vy,c.z)}}}
 orth.lookAt(c);orth.updateProjectionMatrix();renderer.render(scene,orth);
 window.__out=S.layer==='base'?layout():[];window.__frames=(window.__frames||0)+1};
rz.pid=id=>id==='hull'?id:pidOf(id);
rz.frame=t=>{S.t=t;window.__frames=0;kick()};
rz.schema=o=>{Object.assign(S,o);theme=o.theme;document.body.dataset.theme=theme;document.getElementById('grid').style.display='none';
 from=null;Object.assign(cur,{...DEF,explode:0,focusAmt:0});goal={...cur};focus=null;window.__frames=0;kick()};
