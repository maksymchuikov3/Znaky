/* ------------------------------------------------------------------ */
/* More parts: lights, wipers, mirrors, safety, pedals, dashboard, etc. */
/* ------------------------------------------------------------------ */
const bootGeo=()=>new THREE.LatheGeometry([[0.9,-3],[2.6,-2.6],[2.2,-1.6],[2.7,-0.8],[2.1,0],[2.5,0.8],[1.7,1.8],[1,2.6],[0.9,3]].map(p=>new THREE.Vector2(p[0],p[1])),32);
/** Drive shaft with a CV joint and rubber boot at each end. */
function mkCV(a,b){const g=new THREE.Group();g.add(rod(a,b,0.8,MAT.steel()));const d=b.clone().sub(a).normalize();
 for(const [p,k] of [[a,0.12],[b,0.88]]){const q=a.clone().lerp(b,k);const boot=new THREE.Mesh(bootGeo(),MAT.rubber());orient(boot,q,d);g.add(boot)}
 const hubJ=cyl(2.4,2.2,MAT.cast(),24);orient(hubJ,b.clone().addScaledVector(d,-0.5),d);g.add(hubJ);return g}
function mkWiper(len){const g=new THREE.Group();const m=PM(0x15161A,{r:.45});
 g.add(cyl(1.3,1.6,m,20));const arm=box(1,0.7,len*0.92,m);arm.position.set(0,0.9,len*0.46);g.add(arm);
 const blade=rb(1.2,1.2,len,0.4,PM(0x0E0F11,{r:.6}));blade.position.set(-0.6,1.1,len*0.5);g.add(blade);return g}
function mkWasher(){const g=new THREE.Group();g.add(rb(8,10,6,1.6,PM(0xE8E4D8,{r:.35,op:.88})));g.add(at(rb(7.6,6,5.6,1.4,PM(0x2F8FE0,{r:.2,op:.85})),0,-1.8,0));
 g.add(at(cyl(1.6,1.4,PM(0x2F6FD0,{r:.4}),20),2,5.6,0));return g}
function mkBrakeMaster(){const g=new THREE.Group();const servo=lathe([[0,-4],[9,-3.2],[9.6,-1],[9.6,1],[9,3.2],[0,4]],PM(0x2B2E33,{m:.6,r:.4}),48);servo.rotation.z=Math.PI/2;g.add(servo);
 const mc=cyl(1.9,9,MAT.cast(),24);mc.rotation.z=Math.PI/2;g.add(at(mc,8.5,0,0));
 g.add(at(rb(6,4,5,1.2,PM(0xF2EFE6,{r:.3,op:.9})),8.5,3.6,0));g.add(at(rb(6,2.6,5,1,PM(0xC59A2A,{r:.3,op:.75})),8.5,2.8,0));// fluid at MAX
 g.add(at(cyl(1.5,1.2,PM(0xE9C21C,{r:.4}),20),8.5,6.1,0));return g}
function mkAirFilter(){const g=new THREE.Group();const m=PM(0x232529,{r:.6});g.add(rb(9,6,15,1.6,m));
 for(let i=0;i<4;i++)g.add(at(box(9.2,0.4,0.4,PM(0x3A3D42,{r:.5})),0,3,-6+i*4));
 for(const z of [-7,7])g.add(at(cyl(0.6,1,MAT.steel(),8),4.8,0,z));return g}
function mkAlternator(){const g=new THREE.Group();const b=cyl(4.2,5,PM(0xA9AFB6,{m:.9,r:.45}),32);b.rotation.x=Math.PI/2;g.add(b);
 for(let i=0;i<10;i++){const f=box(0.5,8,0.8,PM(0x8E959D,{m:.9,r:.4}));f.rotation.z=i/10*Math.PI;f.position.z=2.6;g.add(f)}
 const p=cyl(2,1.4,MAT.steel(),24);p.rotation.x=Math.PI/2;g.add(at(p,0,0,3.8));return g}
function mkStarter(){const g=new THREE.Group();const m=cyl(2.8,9,PM(0x3A3E44,{m:.7,r:.45}),24);m.rotation.z=Math.PI/2;g.add(m);
 const sol=cyl(1.8,7,PM(0xB0B6BD,{m:.9,r:.4}),20);sol.rotation.z=Math.PI/2;g.add(at(sol,1,3.8,0));return g}
function mkDipstick(){const g=new THREE.Group();g.add(tube([[0,0,0],[0.5,-6,0.5],[0,-14,1]],0.35,MAT.steel(),false,20));
 const h=new THREE.Mesh(new THREE.TorusGeometry(1.4,0.45,10,24),PM(0xF2B705,{r:.4}));h.position.y=1.6;g.add(h);
 const flt=cyl(2.4,4.8,PM(0x2563EB,{r:.35,cc:.5}),28);flt.rotation.z=Math.PI/2;g.add(at(flt,2,-17,6));return g}
function mkHorn(){const g=new THREE.Group();const m=PM(0x161719,{r:.4});const s=new THREE.Mesh(new THREE.TorusGeometry(2.4,0.9,10,32,Math.PI*1.6),m);g.add(s);
 const bell=lathe([[0.6,0],[1.4,1.4],[2.4,2.2]],m,24);bell.rotation.x=Math.PI/2;g.add(at(bell,2.4,0,0));g.add(at(cyl(2.2,1.2,PM(0xB22222,{r:.4}),24),0,0,-0.8).rotateX(Math.PI/2));return g}
function mkPedal(){const g=new THREE.Group();g.add(tube([[4,13,0],[2,6,0],[-0.6,0,0]],0.5,MAT.steel(),false,12));
 const pad=rb(1,5,3.6,0.4,PM(0x1C1D20,{r:.7}));pad.rotation.z=-0.35;g.add(pad);return g}
function mkHandbrake(){const g=new THREE.Group();const lev=rb(12,1.6,2.4,0.8,PM(0x1C1D20,{r:.6}));lev.rotation.z=0.35;g.add(lev);
 g.add(at(cyl(0.6,1.2,MAT.chrome(),12),5.8,2.8,0).rotateZ(Math.PI/2));return g}
function clusterTex(ev){return canvasTex(512,256,(c,w,h)=>{c.fillStyle='#05070B';c.fillRect(0,0,w,h);
 const dial=(x,lab,val,max)=>{c.strokeStyle='#2B3442';c.lineWidth=10;c.beginPath();c.arc(x,140,82,Math.PI*0.75,Math.PI*2.25);c.stroke();c.strokeStyle='#4FA3FF';c.beginPath();c.arc(x,140,82,Math.PI*0.75,Math.PI*(0.75+1.5*val/max));c.stroke();
  c.fillStyle='#fff';c.font='bold 46px Arial';c.textAlign='center';c.fillText(String(val),x,150);c.fillStyle='#8B97A8';c.font='20px Arial';c.fillText(lab,x,182)};
 dial(120,'км/год',60,200);if(ev)dial(392,'кВт',18,150);else dial(392,'×1000 об/хв',2,7);
 const lamps=[['#E0A400',256,50],['#D9443A',230,90],['#2E9E5B',282,90]];lamps.forEach(([col,x,y])=>{c.fillStyle=col;c.beginPath();c.arc(x,y,9,0,7);c.fill()})})}
function mkCluster(ev){const g=new THREE.Group();g.add(rb(3,8,16,1.2,PM(0x101215,{r:.5})));
 const scr=new THREE.Mesh(new THREE.PlaneGeometry(14,7),PM(0xffffff,{map:clusterTex(ev),e:0xffffff,ei:.55,r:.15}));scr.material.emissiveMap=scr.material.map;scr.rotation.y=-Math.PI/2;scr.position.x=-1.6;g.add(scr);return g}
function mkTriangle(){const g=new THREE.Group();const s=new THREE.Shape();s.moveTo(-5,0);s.lineTo(5,0);s.lineTo(0,8.6);s.closePath();const h=new THREE.Path();h.moveTo(-3,1.2);h.lineTo(0,6.4);h.lineTo(3,1.2);h.closePath();s.holes.push(h);
 const m=new THREE.Mesh(new THREE.ExtrudeGeometry(s,{depth:0.4,bevelEnabled:false}),PM(0xE02424,{r:.25,cc:.6,e:0x550000,ei:.4}));g.add(m);g.add(at(box(6,0.3,3,PM(0x222,{r:.6})),0,0,0.2));return g}
function mkFirstAid(){const g=new THREE.Group();g.add(rb(9,5,6,1,PM(0xF4F5F7,{r:.4})));const cr=new THREE.Group();cr.add(box(0.1,3,1),box(0.1,1,3));cr.children.forEach(m=>m.material=PM(0x16A34A,{r:.4}));cr.position.x=4.55;g.add(cr);return g}
function mkExtinguisher(){const g=new THREE.Group();g.add(lathe([[0,-6],[2.2,-6],[2.4,-5.2],[2.4,4],[1.6,5.6],[0.7,6.2],[0,6.2]],PM(0xC8102E,{r:.3,cc:.8}),32));
 g.add(at(rb(2.6,1.2,1.2,0.4,PM(0x222428,{r:.5})),0.6,6.8,0));g.add(at(box(0.1,3.4,3.4,PM(0xffffff,{r:.5})),2.4,0,0));return g}

function buildExtras(shell,ev,withShared=true){const I=kindGroups.ice,E=kindGroups.ev,K=ev?E:I;const S=withShared?kindGroups.shared:new THREE.Group();
 // Lights and mirrors live on the body; move them into the part layer so x-ray keeps them solid.
 for(const o of shell.refs.lights){shell.group.remove(o);K.add(tag(o,'lights'))}
 for(const o of shell.refs.mirrors){shell.group.remove(o);K.add(tag(o,'mirrors'))}
 for(const s of [1,-1]){const fog=new THREE.Mesh(new THREE.SphereGeometry(1.4,20,12),PM(0xF4F8FF,{e:0xDDE8FF,ei:.6,m:1,r:.05}));fog.scale.x=0.5;place(S,'lights',fog,XF-6.5,-25.5,s*31)}
 // Wipers on the cowl, washer bottle in the bay.
 for(const z of [-25,3]){const w=mkWiper(z<0?26:22);w.rotation.z=0.5;place(S,'wipers',w,43.5,6.6,z)}
 place(S,'wipers',mkWasher(),96,-6,-36);
 // Brake booster + master cylinder on the driver side of the firewall.
 place(S,'brakefluid',mkBrakeMaster(),48,-5,-23);
 place(S,'horn',mkHorn(),105,-23,-24);
 // Cabin: pedals, handbrake, cluster, belts and airbags.
 const pedZ=ev?[-16,-9]:[-21,-15,-9];pedZ.forEach(z=>place(K,'pedals',mkPedal(),33,-27,z));
 place(S,'pedals',mkHandbrake(),-4,-19,0);
 place(K,'dash',mkCluster(ev),23,7,-14);
 {const web=PM(0x26282C,{r:.85});for(const s of [1,-1]){const top=ghPoint(-22,s>0?0.08:0.92,V(),-2).add(V(0,-1,-s*1.2)),buck=V(-7,-16,s*5);
   S.add(tag(tube([top,V(-10,8,s*24),V(-6,-6,s*12),buck],0.32,web,false,40),'safety'));
   S.add(tag(tube([V(-6,-15,s*26),V(-2,-13,s*15),buck],0.32,web,false,20),'safety'));
   place(S,'safety',rb(2.2,3.4,1.6,0.5,PM(0x1A1B1E,{r:.4})),-7,-17,s*5);
   S.add(tag(tube([30,10,-10,-30,-50,-70].map(x=>ghPoint(x,s>0?0.2:0.8,V(),-1.8)),1.1,PM(0xF3F1EA,{r:.8,op:.92}),false,60),'safety'))}// curtain airbags
  place(S,'safety',rb(4,3,12,1.2,PM(0xF3F1EA,{r:.8})),29,7.5,15)}// passenger airbag module
 // Trunk kit: warning triangle, first-aid kit, extinguisher.
 {const t=mkTriangle();t.rotation.y=Math.PI/2;place(S,'kit',t,-94,-24,-20);place(S,'kit',mkFirstAid(),-92,-20,4);const ex=mkExtinguisher();ex.rotation.z=Math.PI/2;place(S,'kit',ex,-90,-22,24)}
 // ICE-only engine-bay items.
 if(!ev){place(I,'airfilter',mkAirFilter(),92,-6,16);I.add(tag(tube([[87,-6,11],[84,-4,6],[83,-3,2]],1.8,PM(0x1E2025,{r:.7}),false,16),'airfilter'));
  const alt=mkAlternator();place(I,'electric',alt,87,-23,20);const st=mkStarter();place(I,'electric',st,70,-24,-12);
  place(I,'oil',mkDipstick(),87,-1,-2)}
}
