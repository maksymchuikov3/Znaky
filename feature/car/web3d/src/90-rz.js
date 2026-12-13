/* ------------------------------------------------------------------ */
/* «Огляд ТЗ»: x-ray with group colours, exploded view, group focus.    */
/* Driven from the app through window.rz; reports taps to Android.      */
/* ------------------------------------------------------------------ */
const EV=location.hash.includes('ev');
const carGroup=new THREE.Group();scene.add(carGroup);
const shell=buildCar(EV);carGroup.add(shell.group);const interior=buildInterior();carGroup.add(interior);
for(const wx of AXLES)for(const side of [1,-1]){const w=realWheel();w.position.set(wx,WCY,side*TRACK);if(side<0)w.rotation.y=Math.PI;carGroup.add(w);tag(w,'wheels')}
buildParts();buildExtras(shell,EV);carGroup.add(EV?kindGroups.ev:kindGroups.ice,kindGroups.shared);
carGroup.traverse(o=>{if(o.isMesh)o.castShadow=true});

// Which overview group (by its hue) each part belongs to.
const GROUP=EV?{evbattery:'green',port:'green',cooling:'green',hvcables:'green',motor:'blue',inverter:'blue',reducer:'blue',regen:'blue',cv:'blue'}
 :{engine:'orange',radiator:'orange',tank:'orange',exhaust:'orange',airfilter:'orange',oil:'orange',clutch:'purple',gearbox:'purple',cv:'purple',
   suspension:'blue',steering:'blue',wheels:'blue',brakefluid:'red',safety:'red',battery12:'yellow',electric:'yellow',lights:'yellow',horn:'yellow',wipers:'yellow',dash:'yellow',pedals:'green',kit:'green'};
const HUE={light:{orange:0xF2A673,purple:0xA894E6,blue:0x7FA4EA,red:0xEE8F98,yellow:0xEAC766,green:0x84CDA2,body:0xB9C9F2,none:0xC9CFDA},
 dark:{orange:0xE79A68,purple:0x9D8BE0,blue:0x7499E0,red:0xE2848E,yellow:0xDDBB5C,green:0x78C196,body:0x5E6F99,none:0x6B7383}};
const NAME={engine:'Двигун',radiator:'Радіатор',tank:'Паливний бак',exhaust:'Випуск',airfilter:'Повітряний фільтр',oil:'Мащення',clutch:'Зчеплення',gearbox:'Коробка передач',cv:'Привід і ШРУСи',
 suspension:'Підвіска',steering:'Рульове керування',wheels:'Колеса й шини',brakefluid:'Гальмівна рідина',safety:'Паски й подушки',battery12:'Акумулятор 12 В',electric:'Генератор і стартер',
 lights:'Фари й ліхтарі',horn:'Звуковий сигнал',wipers:'Склоочисники',dash:'Панель приладів',pedals:'Педалі',kit:'Аптечка, знак',
 evbattery:'Тягова батарея',port:'Порт зарядки',cooling:'Термокерування',hvcables:'Високовольтні кабелі',motor:'Електромотор',inverter:'Інвертор',reducer:'Редуктор',regen:'Рекуперація'};
// Parts named on the model when every node is shown.
const MAIN=EV?['evbattery','motor','inverter','reducer','port','cooling','suspension','steering','wheels']
 :['battery12','engine','radiator','steering','gearbox','suspension','wheels','tank','exhaust'];
// How far each part travels when the car is taken apart: [dx,dy,dz], plus 'zs'/'xs' = push out along its own side.
const EX={engine:[22,34,0],radiator:[52,14,0],airfilter:[18,62,0],oil:[30,52,0],electric:[30,40,18],clutch:[10,6,-26],gearbox:[10,-4,-44],cv:[8,-18,0,'zs',16],
 tank:[-14,-36,0],exhaust:[0,-56,0],suspension:[0,12,0,'zs',22],steering:[22,-26,0],wheels:[0,0,0,'zs',40],battery12:[18,58,24],lights:[0,6,0,'xs',26],horn:[60,0,0],
 wipers:[4,52,0],brakefluid:[6,70,-18],safety:[0,40,0],dash:[-6,52,0],pedals:[-2,-14,0],kit:[-40,40,0],
 evbattery:[0,-44,0],motor:[-14,10,-30],reducer:[-14,10,30],inverter:[-10,40,0],port:[-24,44,24],hvcables:[0,-24,0],cooling:[46,16,0],regen:[0,0,0,'zs',30]};

const ALL=[];carGroup.traverse(o=>{if(o.isMesh)ALL.push(o)});
for(const id in partMeshes)partMeshes[id].forEach(obj=>{obj.userData.p0=obj.position.clone();obj.traverse(o=>{if(!o.isMesh)return;
 o.material=Array.isArray(o.material)?o.material.map(m=>m.clone()):o.material.clone()})});
ALL.forEach(o=>{const ms=Array.isArray(o.material)?o.material:[o.material];o.userData.ms=ms;ms.forEach(m=>{if(m.userData.c0)return;
 m.userData.c0=m.color.clone();m.userData.op0=m.opacity;m.userData.tr0=m.transparent;m.userData.dw0=m.depthWrite;m.userData.e0=m.emissive?m.emissive.clone():null;m.userData.ei0=m.emissiveIntensity})});
const partOf=o=>{let p=o;while(p){if(p.userData.part)return p.userData.part;p=p.parent}return null};
ALL.forEach(o=>{o.userData.pid=partOf(o)});
const shellMeshes=new Set();shell.group.traverse(o=>{if(o.isMesh)shellMeshes.add(o)});

// ---- state: what is shown now (cur) and where it is heading (goal) ----
const DEF={az:38,el:18,dist:470,tx:0,ty:-6,tz:0};
const EXP={az:52,el:24,dist:860,tx:4,ty:34,tz:0};
const cur={...DEF,explode:0,focusAmt:0};let goal={...cur};let focus=null,theme='light',from=null,t0=0,dur=600;
const col=new THREE.Color(),hue=new THREE.Color();
function applyLook(){
 const e=cur.explode,P=HUE[theme];
 for(const id in partMeshes){const ex=EX[id]||[0,0,0];partMeshes[id].forEach(obj=>{const p=obj.userData.p0;let dx=ex[0],dy=ex[1],dz=ex[2];
  if(ex[3]==='zs')dz+=Math.sign(p.z||1)*ex[4];if(ex[3]==='xs')dx+=Math.sign(p.x||1)*ex[4];obj.position.set(p.x+dx*e,p.y+dy*e,p.z+dz*e)})}
 shell.group.position.y=e*95;interior.visible=false;
 const fa=cur.focusAmt;
 ALL.forEach(o=>{
  if(shellMeshes.has(o)){o.userData.ms.forEach(m=>{const u=m.userData,paint=m===shell.paint;m.color.copy(paint?hue.setHex(P.body):u.c0);
   m.transparent=true;m.opacity=(paint?0.10:Math.min(u.op0,0.12))*(1-0.15*e)*(1-0.7*fa);m.depthWrite=false;m.needsUpdate=true});return}
  const g=GROUP[o.userData.pid];const inF=!focus||g===focus;
  o.userData.ms.forEach(m=>{const u=m.userData;col.copy(u.c0);col.lerp(hue.setHex(P[g||'none']),g?0.85:0.55);
   if(!inF&&fa>0)col.lerp(hue.setHex(theme==='dark'?0x3A3F4A:0xD9DDE6),0.8*fa);m.color.copy(col);
   if(m.emissive){if(inF&&focus&&fa>0){m.emissive.setHex(P[g]);m.emissiveIntensity=0.28*fa}else{m.emissive.copy(u.e0);m.emissiveIntensity=u.ei0}}
   const ghost=!inF&&fa>0;m.transparent=ghost||u.tr0;m.opacity=ghost?u.op0*(1-0.82*fa):u.op0;m.depthWrite=ghost&&fa>0.5?false:u.dw0;m.needsUpdate=true})});
 const a=cur.az*Math.PI/180,b=cur.el*Math.PI/180;
 camera.position.set(cur.tx+cur.dist*Math.cos(b)*Math.cos(a),cur.ty+cur.dist*Math.sin(b),cur.tz+cur.dist*Math.cos(b)*Math.sin(a));camera.lookAt(cur.tx,cur.ty,cur.tz);
 ground.visible=shadow.visible=cur.el>-2;
}
function resize(){const r=canvas.getBoundingClientRect();if(!r.width)return;renderer.setSize(r.width,r.height,false);camera.aspect=r.width/r.height;camera.updateProjectionMatrix()}
const ease=t=>t<.5?4*t*t*t:1-Math.pow(-2*t+2,3)/2;
let raf=0;function kick(){if(!raf)raf=requestAnimationFrame(frame)}
function frame(now){raf=0;let moving=false;
 if(from){const k=Math.min(1,(now-t0)/dur),q=ease(k);for(const key in goal)cur[key]=from[key]+(goal[key]-from[key])*q;if(k<1)moving=true;else from=null}
 if(cur.focusAmt<0.01&&goal.focusAmt===0&&!from)focus=null;
 applyLook();renderer.render(scene,camera);labels(moving?0:1);if(moving)kick()}
function go(next,ms=600){from={...cur};goal={...cur,...next};t0=performance.now();dur=reduceMotion?1:ms;kick()}
const reduceMotion=matchMedia('(prefers-reduced-motion: reduce)').matches;

// ---- camera for a group: look at the parts of the group where they are when apart ----
const bb=new THREE.Box3(),v3=new THREE.Vector3();
function groupView(g){const keep={...cur};cur.explode=1;applyLook();bb.makeEmpty();
 for(const id in partMeshes)if(GROUP[id]===g)partMeshes[id].forEach(o=>bb.expandByObject(o));Object.assign(cur,keep);applyLook();
 if(bb.isEmpty())return EXP;const c=bb.getCenter(new THREE.Vector3()),s=bb.getSize(new THREE.Vector3());
 return{az:c.z<-6?-34:42,el:16,dist:Math.max(260,Math.max(s.x,s.y,s.z)*2.6),tx:c.x,ty:c.y,tz:c.z}}

// ---- numbered labels in two columns with leader lines ----
const ov=document.getElementById('ov'),svg=document.getElementById('lines');
function labels(alpha){const r=canvas.getBoundingClientRect();
 const ids=cur.explode<0.95?[]:focus?Object.keys(partMeshes).filter(id=>GROUP[id]===focus&&NAME[id]):MAIN.filter(id=>partMeshes[id]);
 let html='',lines='';const pts=[];
 ids.forEach(id=>{bb.makeEmpty();const objs=partMeshes[id];
  // Symmetric parts (wheels, struts): point at the one nearest the viewer.
  let best=objs[0],bd=1e9;objs.forEach(o=>{o.getWorldPosition(v3);const d=v3.distanceTo(camera.position);if(d<bd){bd=d;best=o}});
  bb.expandByObject(best);bb.getCenter(v3);v3.project(camera);pts.push({id,x:(v3.x+1)/2*r.width,y:(1-v3.y)/2*r.height})});
 const L=pts.filter(p=>p.x<r.width/2).sort((a,b)=>a.y-b.y),R=pts.filter(p=>p.x>=r.width/2).sort((a,b)=>a.y-b.y);
 let n=0;const place=(arr,left)=>{let y=18;arr.forEach(p=>{y=Math.max(y,Math.min(p.y,r.height-18-(arr.length-1-arr.indexOf(p))*34));p.ly=y;y+=34;p.left=left;p.n=++n})};
 place(L,true);place(R,false);
 [...L,...R].forEach(p=>{const name=NAME[p.id];const w=30+name.length*6.6;const lx=p.left?10:r.width-10;const ex=p.left?lx+w:lx-w;const kx=p.left?ex+8:ex-8;
  lines+=`<path d="M${ex} ${p.ly}H${kx}L${p.x} ${p.y}"/><circle cx="${p.x}" cy="${p.y}" r="4" class="${GROUP[p.id]||'none'}"/>`;
  html+=`<div class="call ${p.left?'l':'r'}" style="top:${p.ly}px;${p.left?'left':'right'}:10px"><span class="num ${GROUP[p.id]||'none'}">${p.n}</span>${name}</div>`});
 svg.innerHTML=lines;ov.innerHTML=html;svg.style.opacity=ov.style.opacity=alpha}

// ---- taps on a part focus its group; drags turn the car ----
const ray=new THREE.Raycaster(),ndc=new THREE.Vector2();let down=null;
canvas.addEventListener('pointerdown',e=>{down={x:e.clientX,y:e.clientY,az:cur.az,moved:false}});
canvas.addEventListener('pointermove',e=>{if(!down)return;const dx=e.clientX-down.x;if(Math.abs(dx)>8)down.moved=true;if(down.moved&&!from){cur.az=down.az+dx*0.35;goal.az=cur.az;kick()}});
canvas.addEventListener('pointerup',e=>{if(!down)return;const d=down;down=null;if(d.moved)return;const r=canvas.getBoundingClientRect();
 ndc.set((e.clientX-r.left)/r.width*2-1,-(e.clientY-r.top)/r.height*2+1);ray.setFromCamera(ndc,camera);
 const hit=ray.intersectObjects(ALL.filter(o=>!shellMeshes.has(o)&&o.visible),false).find(h=>GROUP[h.object.userData.pid]);
 const g=hit?GROUP[hit.object.userData.pid]:'';if(window.Android)Android.onPick(g);else rz.set({focus:g||null})});
canvas.addEventListener('pointercancel',()=>{down=null});

window.rz={
 /** {explode: 0…1, animate: bool, focus: hue|null, theme: 'light'|'dark'} */
 set(o){if(o.theme&&o.theme!==theme){theme=o.theme;document.body.dataset.theme=theme}
  if('focus' in o){const f=o.focus||null;if(f){focus=f;go({...groupView(f),explode:1,focusAmt:1})}else if(focus){go({...(cur.explode>0.5?EXP:DEF),focusAmt:0})}}
  if('explode' in o&&!o.focus){const e=Math.max(0,Math.min(1,o.explode));const view=e>0?{az:DEF.az+(EXP.az-DEF.az)*e,el:DEF.el+(EXP.el-DEF.el)*e,dist:DEF.dist+(EXP.dist-DEF.dist)*e,tx:DEF.tx+(EXP.tx-DEF.tx)*e,ty:DEF.ty+(EXP.ty-DEF.ty)*e,tz:0}:DEF;
   if(o.animate)go({...view,explode:e,focusAmt:0},900);else{from=null;Object.assign(cur,view,{explode:e,focusAmt:0});goal={...cur};focus=null;kick()}}
  kick()}};
new ResizeObserver(()=>{resize();kick()}).observe(canvas);resize();kick();
if(window.Android)Android.onReady();
