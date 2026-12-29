/* ------------------------------------------------------------------ */
/* «Огляд ТЗ»: x-ray with group colours, exploded view, group focus.    */
/* Driven from the app through window.rz; reports taps to Android.      */
/* ------------------------------------------------------------------ */
const KIND=(location.hash.slice(1)||'car'),EV=KIND==='ev';
const carGroup=new THREE.Group();scene.add(carGroup);
let shell;
if(KIND==='moto'||KIND==='boat'){const b=KIND==='moto'?buildMoto():buildBoat();shell=b;carGroup.add(b.group,b.parts);if(KIND==='boat')carGroup.position.y=-6}
else{shell=buildCar(EV);carGroup.add(shell.group);
 for(const wx of AXLES)for(const side of [1,-1]){const w=realWheel();w.position.set(wx,WCY,side*TRACK);if(side<0)w.rotation.y=Math.PI;carGroup.add(w);tag(w,'wheels')}
 buildParts();buildExtras(shell,EV);carGroup.add(EV?kindGroups.ev:kindGroups.ice,kindGroups.shared)}
// Frame the assembled model around its actual geometry on every vehicle.
const bounds = new THREE.Box3().setFromObject(carGroup);
const center3 = bounds.getCenter(new THREE.Vector3());
const extent = bounds.getSize(new THREE.Vector3());



// Which overview group (by its hue) each part belongs to.
const GROUP=KIND==='moto'?{motoEngine:'orange',motoRadiator:'orange',motoTank:'orange',motoExhaust:'orange',chain:'purple',wetClutch:'purple',seqBox:'purple',
   motoBrakes:'red',fork:'red',rearShock:'red',motoTyres:'red',controls:'green',helmet:'green',motoMirrors:'green'}
 :KIND==='boat'?{outboard:'blue',propeller:'blue',transom:'blue',navlights:'green',console:'green',throttle:'green',killcord:'green',vests:'green',lifebuoy:'green',
   fueltank:'green',anchor:'green',fireext:'green',paddles:'green',bilge:'green',boatHorn:'green'}
 :EV?{evbattery:'green',port:'green',cooling:'green',hvcables:'green',motor:'blue',inverter:'blue',reducer:'blue',regen:'blue',cv:'blue'}
 :{engine:'orange',radiator:'orange',tank:'orange',exhaust:'orange',airfilter:'orange',oil:'orange',clutch:'purple',gearbox:'purple',cv:'purple',
   suspension:'blue',steering:'blue',wheels:'blue',brakefluid:'red',safety:'red',battery12:'yellow',electric:'yellow',lights:'yellow',horn:'yellow',wipers:'yellow',dash:'yellow',pedals:'green',kit:'green'};
const HUE={light:{orange:0xF2A673,purple:0xA894E6,blue:0x7FA4EA,red:0xEE8F98,yellow:0xEAC766,green:0x84CDA2,body:0x8FA6EA,none:0xC9CFDA},
 dark:{orange:0xE79A68,purple:0x9D8BE0,blue:0x7499E0,red:0xE2848E,yellow:0xDDBB5C,green:0x78C196,body:0x6C80B8,none:0x6B7383}};
const NAME={motoEngine:'Двигун',motoRadiator:'Радіатор',motoTank:'Паливний бак',motoExhaust:'Вихлоп',chain:'Ланцюг',wetClutch:'Зчеплення',seqBox:'Коробка передач',
 motoBrakes:'Гальма',fork:'Вилка',rearShock:'Задній амортизатор',motoTyres:'Шини',controls:'Органи керування',helmet:'Шолом',motoMirrors:'Дзеркала',motoLights:'Фара',
 motoBattery:'Акумулятор',stand:'Підніжка',pillion:'Місце пасажира',
 transom:'Транець',outboard:'Підвісний мотор',propeller:'Гребний гвинт',killcord:'Чека аварійної зупинки',console:'Пульт і кермо',throttle:'Ручка газу',fueltank:'Паливний бак',
 boatBattery:'Акумулятор',bilge:'Трюмна помпа',vests:'Рятувальні жилети',lifebuoy:'Рятувальний круг',navlights:'Ходові вогні',boatHorn:'Звуковий сигнал',anchor:'Якір',
 paddles:'Весла',fireext:'Вогнегасник',idnumber:'Бортовий номер',engine:'Двигун',radiator:'Радіатор',tank:'Паливний бак',exhaust:'Випуск',airfilter:'Повітряний фільтр',oil:'Мащення',clutch:'Зчеплення',gearbox:'Коробка передач',cv:'Привід і ШРУСи',
 suspension:'Підвіска',steering:'Рульове керування',wheels:'Колеса й шини',brakefluid:'Гальмівна рідина',safety:'Паски й подушки',battery12:'Акумулятор 12 В',electric:'Генератор і стартер',
 lights:'Фари й ліхтарі',horn:'Звуковий сигнал',wipers:'Склоочисники',dash:'Панель приладів',pedals:'Педалі',kit:'Аптечка, знак',
 evbattery:'Тягова батарея',port:'Порт зарядки',cooling:'Термокерування',hvcables:'Високовольтні кабелі',motor:'Електромотор',inverter:'Інвертор',reducer:'Редуктор',regen:'Рекуперація'};
// Parts named on the model when every node is shown.
const MAIN=KIND==='moto'?['motoTank','motoEngine','motoRadiator','fork','motoBrakes','chain','rearShock','motoExhaust','helmet']
 :KIND==='boat'?['console','navlights','anchor','outboard','propeller','fueltank','vests','lifebuoy','fireext']
 :EV?['evbattery','motor','inverter','reducer','port','cooling','suspension','steering','wheels']
 :['battery12','engine','radiator','steering','gearbox','suspension','wheels','tank','exhaust'];
// How far each part travels when the car is taken apart: [dx,dy,dz], plus 'zs'/'xs' = push out along its own side.
const EX=KIND==='moto'?{motoEngine:[0,-14,0],wetClutch:[0,-14,26],seqBox:[-8,-34,0],chain:[0,-22,22],motoBrakes:[0,0,0,'zs',20],fork:[18,8,0],rearShock:[-4,22,26],
  motoTyres:[0,0,0],controls:[10,40,0],motoTank:[8,44,0],motoLights:[34,16,0],motoMirrors:[4,46,0,'zs',8],motoRadiator:[30,-4,0],motoExhaust:[-6,-26,26],
  motoBattery:[-4,48,-18],stand:[0,-18,-22],pillion:[-18,34,0],helmet:[-14,70,0]}
 :KIND==='boat'?{transom:[-24,0,0],outboard:[-40,14,0],propeller:[-52,-24,0],killcord:[0,70,-30],console:[0,40,-20],throttle:[0,70,24],fueltank:[0,22,0],
  boatBattery:[-6,40,30],bilge:[-12,10,0],vests:[0,46,0,'zs',14],lifebuoy:[0,36,-34],navlights:[16,50,0],boatHorn:[10,64,0],anchor:[30,46,0],paddles:[0,30,30],fireext:[0,48,-30],idnumber:[0,-30,0]}
 :{engine:[22,34,0],radiator:[52,14,0],airfilter:[18,62,0],oil:[30,52,0],electric:[30,40,18],clutch:[10,6,-26],gearbox:[10,-4,-44],cv:[8,-18,0,'zs',16],
 tank:[-14,-36,0],exhaust:[0,-56,0],suspension:[0,12,0,'zs',22],steering:[22,-26,0],wheels:[0,0,0,'zs',40],battery12:[18,58,24],lights:[0,6,0,'xs',26],horn:[60,0,0],
 wipers:[4,52,0],brakefluid:[6,70,-18],safety:[0,40,0],dash:[-6,52,0],pedals:[-2,-14,0],kit:[-40,40,0],
 evbattery:[0,-44,0],motor:[-14,10,-30],reducer:[-14,10,30],inverter:[-10,40,0],port:[-24,44,24],hvcables:[0,-24,0],cooling:[46,16,0],regen:[0,0,0,'zs',30]};

const ALL=[];carGroup.traverse(o=>{if(o.isMesh&&!o.userData.depth)ALL.push(o)});
for(const id in partMeshes)partMeshes[id].forEach(obj=>{obj.userData.p0=obj.position.clone();obj.traverse(o=>{if(!o.isMesh)return;
 o.material=Array.isArray(o.material)?o.material.map(m=>m.clone()):o.material.clone()})});
ALL.forEach(o=>{const ms=Array.isArray(o.material)?o.material:[o.material];o.userData.ms=ms;ms.forEach(m=>{if(m.userData.c0)return;
 m.userData.c0=m.color.clone();m.userData.op0=m.opacity;m.userData.tr0=m.transparent;m.userData.dw0=m.depthWrite;m.userData.e0=m.emissive?m.emissive.clone():null;m.userData.ei0=m.emissiveIntensity})});
const partOf=o=>{let p=o;while(p){if(p.userData.part)return p.userData.part;p=p.parent}return null};
ALL.forEach(o=>{o.userData.pid=partOf(o)});
const shellMeshes=new Set();shell.group.traverse(o=>{if(o.isMesh)shellMeshes.add(o)});

// ---- state: what is shown now (cur) and where it is heading (goal) ----
const DEF=KIND==='moto'?{az:72,el:9,dist:470,tx:0,ty:12,tz:0}:KIND==='boat'?{az:58,el:16,dist:420,tx:0,ty:-14,tz:0}:{az:57,el:15,dist:470,tx:0,ty:-6,tz:0};
const EXP=KIND==='moto'?{az:46,el:20,dist:760,tx:-6,ty:24,tz:0}:KIND==='boat'?{az:46,el:26,dist:620,tx:-20,ty:6,tz:0}:{az:52,el:24,dist:900,tx:4,ty:42,tz:0};
// Big dark parts (tyres) take only a hint of their group colour.
const SOFT=new Set(['wheels','motoTyres','lights','navlights','helmet','lifebuoy']);
Object.assign(DEF,{tx:center3.x,ty:center3.y,tz:center3.z});
const SHELL_OP=KIND==='moto'?0.8:KIND==='boat'?0.45:0.34;
const LIFT=KIND==='moto'?70:KIND==='boat'?-30:95;
// A turn by finger changes only the camera, so the materials are left alone until one of these changes.
let looked='';
const cur={...DEF,explode:0,focusAmt:0};let goal={...cur};let focus=null,theme=document.body.dataset.theme||'light',from=null,t0=0,dur=600;
const col=new THREE.Color(),hue=new THREE.Color();
function applyLook(){
 const key=[cur.explode,cur.focusAmt,focus,theme].join();
 if(key!==looked){looked=key;applyParts()}
 applyCamera();
}
function applyParts(){
 const e=cur.explode,P=HUE[theme];
 for(const id in partMeshes){const ex=EX[id]||[0,0,0];partMeshes[id].forEach(obj=>{const p=obj.userData.p0;let dx=ex[0],dy=ex[1],dz=ex[2];
  if(ex[3]==='zs')dz+=Math.sign(p.z||1)*ex[4];if(ex[3]==='xs')dx+=Math.sign(p.x||1)*ex[4];obj.position.set(p.x+dx*e,p.y+dy*e,p.z+dz*e)})}
 shell.group.position.y=e*LIFT;
 const fa=cur.focusAmt;
 ALL.forEach(o=>{
  if(shellMeshes.has(o)){o.userData.ms.forEach(m=>{const u=m.userData;m.color.copy(u.paint?hue.setHex(P.body):u.c0);if(o.renderOrder!==2)o.renderOrder=2;
   if(!m.transparent){m.transparent=true;m.needsUpdate=true}m.opacity=(u.skin?SHELL_OP:u.show??Math.min(u.op0,SHELL_OP))*(1-0.15*e)*(1-0.7*fa);m.depthWrite=false});return}
  const g=GROUP[o.userData.pid];const inF=!focus||g===focus;
  o.userData.ms.forEach(m=>{const u=m.userData;u.paint?col.setHex(P.body):col.copy(u.c0);col.lerp(hue.setHex(P[g||'none']),g?(SOFT.has(o.userData.pid)?0:0.4+0.2*fa):0.03);
   if(!inF&&fa>0)col.lerp(hue.setHex(theme==='dark'?0x252b38:0xD9DDE6),0.8*fa);m.color.copy(col);
   if(m.emissive){if(inF&&focus&&fa>0){m.emissive.setHex(0xff832c);m.emissiveIntensity=0.38*fa}else{m.emissive.copy(u.e0);m.emissiveIntensity=u.ei0}}
   const ghost=!inF&&fa>0;const transparent=ghost||u.tr0;if(m.transparent!==transparent){m.transparent=transparent;m.needsUpdate=true}m.opacity=ghost?u.op0*(1-0.82*fa):u.op0;m.depthWrite=ghost&&fa>0.5?false:u.dw0})});
}
function applyCamera(){
 const e=cur.explode,fa=cur.focusAmt;
 // Narrow stages (small phones) step the camera back so the whole model and its labels fit.
 // The fit is taken at the opening angle: the model keeps its size while it is being turned.
 const a=cur.az*Math.PI/180,b=cur.el*Math.PI/180,baseDist=cur.dist*Math.max(1,0.95/camera.aspect);
 const a0=DEF.az*Math.PI/180,b0=DEF.el*Math.PI/180;
 const width=Math.abs(Math.sin(a0))*extent.x+Math.abs(Math.cos(a0))*extent.z;
 const depth=Math.abs(Math.cos(a0))*extent.x+Math.abs(Math.sin(a0))*extent.z;
 const height=Math.cos(b0)*extent.y+Math.abs(Math.sin(b0))*depth;
 const fit=Math.max(width/camera.aspect,height)*0.55/Math.tan(camera.fov*Math.PI/360)+depth*0.32;
 const d=baseDist+(Math.max(fit,baseDist*0.68)-baseDist)*(1-e)*(1-fa);
 camera.position.set(cur.tx+d*Math.cos(b)*Math.cos(a),cur.ty+d*Math.sin(b),cur.tz+d*Math.cos(b)*Math.sin(a));camera.lookAt(cur.tx,cur.ty,cur.tz);
 shadow.visible=cur.el>-2;
}
// Crop the camera frustum in normalized coordinates. The canvas and DOM labels stay at native size.
let studio=false,zoom=1,ox=0,oy=0;
function projectView(){
 const w=canvas.clientWidth,h=canvas.clientHeight;
 if(!w||!h)return;
 const limit=1-1/zoom;
 ox=Math.max(0,Math.min(limit,ox));oy=Math.max(0,Math.min(limit,oy));
 camera.setViewOffset(w,h,ox*w,oy*h,w/zoom,h/zoom);
}
function resize(){
 const w=canvas.clientWidth,h=canvas.clientHeight;if(!w||!h)return;
 const ratio=studio?Math.min(devicePixelRatio,3.5,Math.sqrt(2000000/(w*h))):Math.min(devicePixelRatio,1.6);
 if(renderer.getPixelRatio()!==ratio)renderer.setPixelRatio(ratio);
 renderer.setSize(w,h,false);projectView()
}
const ease=t=>t<.5?4*t*t*t:1-Math.pow(-2*t+2,3)/2;
// After any change a few more frames are drawn: a WebView can drop a single frame drawn while it was
// being laid out or scrolled into view, and the model would stay blank until the next change.
let raf=0,extra=0;function kick(){extra=2;if(!raf)raf=requestAnimationFrame(frame)}
function frame(now){raf=0;let moving=false;const turning=glideStep(now);
 if(from){const k=Math.min(1,(now-t0)/dur),q=ease(k);for(const key in goal)cur[key]=from[key]+(goal[key]-from[key])*q;
  if(unzoom){zoom=unzoom.z+(1-unzoom.z)*q;ox=unzoom.x*(1-q);oy=unzoom.y*(1-q);projectView();if(k===1)unzoom=null}
  if(k<1)moving=true;else from=null}
 if(cur.focusAmt<0.01&&goal.focusAmt===0&&!from)focus=null;
 applyLook();renderer.render(scene,camera);labels(moving?0:1,!turning&&extra<=0);if(moving||turning)kick();else if(extra-->0)raf=requestAnimationFrame(frame);
 if(!logged&&window.Android&&Android.log){logged=true;Android.onReady();const gl=renderer.getContext(),r=canvas.getBoundingClientRect();
  Android.log(`first frame ${KIND}: ${Math.round(performance.now())}ms, canvas ${canvas.width}x${canvas.height}, box ${Math.round(r.width)}x${Math.round(r.height)}, dpr ${devicePixelRatio}, gl ${gl.getParameter(gl.VERSION)} / ${gl.getParameter(gl.RENDERER)}`)}}
let logged=false;
window.addEventListener('error',e=>{if(window.Android&&Android.log)Android.log('error: '+e.message+' @'+e.lineno)});
function go(next,ms=600){spin=null;sway=0;cur.az-=360*Math.round((cur.az-(next.az??cur.az))/360);from={...cur};goal={...cur,...next};t0=performance.now();dur=reduceMotion?1:ms;kick()}
const reduceMotion=matchMedia('(prefers-reduced-motion: reduce)').matches;

// ---- turning by finger: any side, from below to above, with a glide after the finger is lifted ----
const EL=[-25,85];
let turned=false,spin=null,sway=0,unzoom=null,told=null;
function turn(az,el){el=Math.max(EL[0],Math.min(EL[1],el));for(const s of [cur,goal,from])if(s){s.az=az;s.el=el}}
/** One step of the glide or of the opening sway; true while there is more to come. */
function glideStep(now){
 if(spin){const dt=Math.min(50,now-spin.t);spin.t=now;turn(cur.az+spin.x*dt,cur.el+spin.y*dt);
  const f=Math.exp(-dt/330);spin.x*=f;spin.y*=f;if(Math.hypot(spin.x,spin.y)<0.004)spin=null}
 if(sway&&!from){const k=Math.max(0,Math.min(1,(now-sway)/2600));cur.az=goal.az+30*Math.sin(2*Math.PI*k)*(1-k*0.4);if(k===1){cur.az=goal.az;sway=0}}
 return !!(spin||sway)}
/** Tells the app when the view differs from the opening one, so that it offers the way back. */
function report(){const now=turned||zoom>1.02;if(now!==told){told=now;if(window.Android&&Android.onTurned)Android.onTurned(now)}}
const home=()=>focus&&goal.focusAmt?groupView(focus):goal.explode>0.5?EXP:DEF;

// ---- camera for a group: look at the parts of the group where they are when apart ----
// Dots of the parts on the screen now; a tap near one picks its part.
let dotsNow=[];
// Which parts are covered by other parts from here: rays to the middle of the part and around it.
const sight=new THREE.Raycaster(),solid=ALL.filter(o=>!shellMeshes.has(o)&&o.userData.pid),seen=new Map();let seenAt=0;
function visible(id,box){
 const c=box.getCenter(new THREE.Vector3()),s=box.getSize(new THREE.Vector3()).multiplyScalar(0.3),up=Math.hypot(s.y,0),side=Math.max(s.x,s.z);
 const X=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,0),Y=new THREE.Vector3().setFromMatrixColumn(camera.matrixWorld,1),q=new THREE.Vector3();
 return [[0,0],[0,up],[0,-up],[side,0],[-side,0]].some(([x,y])=>{q.copy(c).addScaledVector(X,x).addScaledVector(Y,y).sub(camera.position);
  const far=q.length();sight.set(camera.position,q.normalize());sight.far=far;const h=sight.intersectObjects(solid,false)[0];return !h||h.object.userData.pid===id})}
const bb=new THREE.Box3(),v3=new THREE.Vector3();
function groupView(g){const keep={...cur};cur.explode=1;applyLook();bb.makeEmpty();
 for(const id in partMeshes)if(GROUP[id]===g)partMeshes[id].forEach(o=>bb.expandByObject(o));Object.assign(cur,keep);applyLook();
 if(bb.isEmpty())return EXP;const c=bb.getCenter(new THREE.Vector3()),s=bb.getSize(new THREE.Vector3());
 return{az:c.z<-6?-34:42,el:16,dist:Math.max(260,Math.max(s.x,s.y,s.z)*2.6),tx:c.x,ty:c.y,tz:c.z}}

// ---- numbered labels in two columns with leader lines ----
const ov=document.getElementById('ov'),svg=document.getElementById('lines');
// Step-by-step viewer: one callout with the name of the chosen part; the other parts stay as plain dots.
let part=null,partName='';
const ALIAS={tyres:'wheels'},appId=id=>id==='wheels'?'tyres':id;
const centreOf=(id,r)=>{let best=null,bd=1e9;partMeshes[id].forEach(o=>{o.getWorldPosition(v3);const d=v3.distanceTo(camera.position);if(d<bd){bd=d;best=o}});
 bb.makeEmpty().expandByObject(best);
 if(!seen.has(id))seen.set(id,visible(id,bb));
 bb.getCenter(v3).project(camera);return{id,seen:seen.get(id),x:(v3.x+1)/2*r.width,y:(1-v3.y)/2*r.height}};
// Screen y of the assembled model's highest corner: the callout sits above it.
const modelTop=h=>{let y=1e9;for(let i=0;i<8;i++){v3.set(i&1?bounds.max.x:bounds.min.x,i&2?bounds.max.y:bounds.min.y,i&4?bounds.max.z:bounds.min.z).project(camera);y=Math.min(y,(1-v3.y)/2*h)}return y};
function callout(alpha,anchors,still){
 // Rays are costlier than drawing: a few times a second in motion and once more at rest.
 const now=performance.now();if(still||now-seenAt>120){seen.clear();seenAt=now}
 const r=canvas.getBoundingClientRect(),id=ALIAS[part]||part,assembled=cur.explode<0.05;ov.textContent='';
 const inside=p=>p.x>0&&p.x<r.width&&p.y>0&&p.y<r.height;
 const dots=(assembled?anchors:cur.explode<0.95?[]:focus?Object.keys(partMeshes).filter(k=>GROUP[k]===focus):MAIN).filter(k=>k!==id&&partMeshes[k]).map(k=>centreOf(k,r)).filter(p=>p.seen&&inside(p));dotsNow=dots;
 let lines='';dots.forEach(p=>{lines+=`<circle cx="${p.x}" cy="${p.y}" r="5" class="${GROUP[p.id]||'none'}"/>`});
 const p=partMeshes[id]?centreOf(id,r):null;
 if(p&&inside(p)){const y=Math.max(22,Math.min((assembled?modelTop(r.height):0)-14,p.y-44));
  const tag=document.createElement('div');tag.className='tag';tag.textContent=partName;tag.style.top=y+'px';ov.append(tag);
  const w=tag.offsetWidth/2+10;tag.style.left=Math.max(w,Math.min(r.width-w,p.x))+'px';
  const back=p.seen?'':' back';
  lines+=`<path class="lead${back}" d="M${p.x} ${y}V${p.y}"/><circle cx="${p.x}" cy="${p.y}" r="8" class="sel${back}"/>`}
 svg.innerHTML=lines;svg.style.opacity=ov.style.opacity=alpha}
function labels(alpha,still){
 if(!part&&zoom>1.02){ov.innerHTML=svg.innerHTML='';return}
const r=canvas.getBoundingClientRect();
 const assembled=cur.explode<0.05;
 const anchors=KIND==='moto'?['motoEngine','chain','motoBrakes']:KIND==='boat'?['outboard','console','anchor']:EV?['motor','evbattery','port']:['engine','wheels','tank'];
 if(part)return callout(alpha,anchors,still);
 const ids=assembled?anchors.filter(id=>partMeshes[id]):cur.explode<0.95?[]:focus?Object.keys(partMeshes).filter(id=>GROUP[id]===focus&&NAME[id]).slice(0,7):MAIN.filter(id=>partMeshes[id]);
 let html='',lines='';const pts=[];
 ids.forEach(id=>{bb.makeEmpty();const objs=partMeshes[id];
  // Symmetric parts (wheels, struts): point at the one nearest the viewer.
  let best=objs[0],bd=1e9;objs.forEach(o=>{o.getWorldPosition(v3);const d=v3.distanceTo(camera.position);if(d<bd){bd=d;best=o}});
  bb.expandByObject(best);bb.getCenter(v3);v3.project(camera);pts.push({id,x:(v3.x+1)/2*r.width,y:(1-v3.y)/2*r.height})});
 const L=pts.filter(p=>p.x<r.width/2).sort((a,b)=>a.y-b.y),R=pts.filter(p=>p.x>=r.width/2).sort((a,b)=>a.y-b.y);
 let n=0;const place=(arr,left)=>{let y=18;arr.forEach(p=>{y=Math.max(y,Math.min(p.y,r.height-18-(arr.length-1-arr.indexOf(p))*34));p.ly=y;y+=34;p.left=left;p.n=++n})};
 place(L,true);place(R,false);
 [...L,...R].forEach(p=>{const name=NAME[p.id];const w=assembled?26:30+name.length*6.6;const lx=p.left?10:r.width-10;const ex=p.left?lx+w:lx-w;const kx=p.left?ex+8:ex-8;
  lines+=`<path d="M${ex} ${p.ly}H${kx}L${p.x} ${p.y}"/><circle cx="${p.x}" cy="${p.y}" r="4" class="${GROUP[p.id]||'none'}"/>`;
  html+=`<div data-pick="${GROUP[p.id]||''}" class="call ${assembled?'pin':''} ${p.left?'l':'r'}" style="top:${p.ly}px;${p.left?'left':'right'}:10px"><span class="num ${GROUP[p.id]||'none'}">${p.n}</span>${assembled?'':name}</div>`});
 svg.innerHTML=lines;ov.innerHTML=html;svg.style.opacity=ov.style.opacity=alpha}

ov.addEventListener('click',e=>{
 const target=e.target.closest('[data-pick]');
 if(target && target.dataset.pick && window.Android)Android.onPick(target.dataset.pick)
});
// ---- taps on a part focus its group; drags turn the car ----
const ray=new THREE.Raycaster(),ndc=new THREE.Vector2();let down=null;
const fingers=new Map();
let pinch=null;
function pair(){
 const [a,b]=fingers.values(),r=canvas.getBoundingClientRect();
 return{x:((a.x+b.x)/2-r.left)/r.width,y:((a.y+b.y)/2-r.top)/r.height,d:Math.max(1,Math.hypot(a.x-b.x,a.y-b.y))}
}
canvas.addEventListener('pointerdown',e=>{
 spin=null;if(sway){sway=0;goal.az=cur.az}
 if(studio){
  canvas.setPointerCapture(e.pointerId);
  fingers.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(fingers.size>=2){
   down=null;const p=pair();pinch={x:ox+p.x/zoom,y:oy+p.y/zoom,scale:zoom/p.d};return
  }
 }
 down={x:e.clientX,y:e.clientY,moved:false}
});
canvas.addEventListener('pointermove',e=>{
 if(studio&&fingers.has(e.pointerId)){
  fingers.set(e.pointerId,{x:e.clientX,y:e.clientY});
  if(pinch&&fingers.size===2){
   const p=pair();zoom=Math.min(4,Math.max(1,p.d*pinch.scale));
   ox=pinch.x-p.x/zoom;oy=pinch.y-p.y/zoom;projectView();report();kick();return
  }
 }
 if(!down)return;
 if(!down.moved){if(Math.hypot(e.clientX-down.x,e.clientY-down.y)<=8)return;grab(e)}
 const now=performance.now(),dt=Math.max(1,now-down.t),x=(e.clientX-down.x)*0.42/zoom,y=studio?(e.clientY-down.y)*0.32/zoom:0,k=Math.min(1,dt/40);
 down.vx+=(x/dt-down.vx)*k;down.vy+=(y/dt-down.vy)*k;down.x=e.clientX;down.y=e.clientY;down.t=now;
 turn(cur.az+x,cur.el+y);turned=true;report();kick()
});
/** From here on the finger turns the model; the slack before it is not turned into a jump. */
function grab(p){down={x:p.clientX??p.x,y:p.clientY??p.y,moved:true,t:performance.now(),vx:0,vy:0}}
function release(e){fingers.delete(e.pointerId);const pinched=pinch;pinch=null;const d=down;down=null;
 // One finger left after a pinch goes on turning the model.
 if(pinched&&fingers.size===1)grab(fingers.values().next().value);
 return d}
canvas.addEventListener('pointerup',e=>{const d=release(e);if(!d)return;
 if(d.moved){if(!down&&!reduceMotion&&performance.now()-d.t<70&&Math.hypot(d.vx,d.vy)>0.03){const m=Math.min(1,0.9/Math.hypot(d.vx,d.vy));spin={x:d.vx*m,y:d.vy*m,t:performance.now()};kick()}return}
 const r=canvas.getBoundingClientRect();
 ndc.set((e.clientX-r.left)/r.width*2-1,-(e.clientY-r.top)/r.height*2+1);ray.setFromCamera(ndc,camera);
 if(part&&window.Android){
  const near=dotsNow.map(p=>({id:p.id,d:Math.hypot(p.x-e.clientX+r.left,p.y-e.clientY+r.top)})).sort((a,b)=>a.d-b.d)[0];
  if(near&&near.d<20)return Android.onPart(appId(near.id));
  const h=ray.intersectObjects(ALL.filter(o=>!shellMeshes.has(o)&&o.visible),false).find(h=>h.object.userData.pid);
  return Android.onPart(h?appId(h.object.userData.pid):'')}
 const hit=ray.intersectObjects(ALL.filter(o=>!shellMeshes.has(o)&&o.visible),false).find(h=>GROUP[h.object.userData.pid]);
 const g=hit?GROUP[hit.object.userData.pid]:'';if(window.Android)Android.onPick(g);else rz.set({focus:g||null})});
canvas.addEventListener('pointercancel',release);
canvas.addEventListener('lostpointercapture',e=>{if(fingers.has(e.pointerId))release(e)});

window.rz={
 /** {explode: 0…1, animate: bool, focus: hue|null, theme: 'light'|'dark', part: id, name: part name for the callout,
  *  reset: back to the opening view, sway: a short turn there and back that shows the model can be turned} */
 set(o){
  if(o.studio&&!studio){studio=true;canvas.style.touchAction='none';resize()}
  if(studio&&('focus' in o||'explode' in o)){zoom=1;ox=oy=0;unzoom=null;projectView()}
  if(o.reset){turned=false;go(home());unzoom={z:zoom,x:ox,y:oy};told=false;if(window.Android&&Android.onTurned)Android.onTurned(false)}
  if(o.sway&&!reduceMotion&&!turned){sway=performance.now()+(from?dur:0)}
  if('part' in o){part=o.part||null;partName=o.name||''}
  if(o.theme&&o.theme!==theme){theme=o.theme;document.body.dataset.theme=theme}
  if('focus' in o){const f=o.focus||null;if(f){focus=f;turned=false;go({...groupView(f),explode:1,focusAmt:1})}else if(focus){turned=false;go({...(cur.explode>0.5?EXP:DEF),focusAmt:0})}}
  if('explode' in o&&!o.focus){const e=Math.max(0,Math.min(1,o.explode));const view=e>0?{az:DEF.az+(EXP.az-DEF.az)*e,el:DEF.el+(EXP.el-DEF.el)*e,dist:DEF.dist+(EXP.dist-DEF.dist)*e,tx:DEF.tx+(EXP.tx-DEF.tx)*e,ty:DEF.ty+(EXP.ty-DEF.ty)*e,tz:0}:{...DEF};
   // Taking the model apart keeps the side the user has turned it to.
   if(turned&&(studio||e>0)){view.az=cur.az;if(studio)view.el=cur.el}else turned=false;
   if(o.animate)go({...view,explode:e,focusAmt:0},900);else{from=spin=null;sway=0;Object.assign(cur,view,{explode:e,focusAmt:0});goal={...cur};focus=null;kick()}}
  report();kick()}};
// Review hooks: jump straight to a pose (used for screenshots and previews).
rz.views=()=>({DEF,EXP,group:groupView});
rz.pose=(o,f)=>{from=spin=null;sway=0;Object.assign(cur,o);goal={...cur};focus=f||null;kick()};
new ResizeObserver(()=>{resize();kick()}).observe(canvas);resize();kick();
