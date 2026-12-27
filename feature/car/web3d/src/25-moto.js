/* ------------------------------------------------------------------ */
/* Motorcycle (category A): naked road bike, same units as the car      */
/* (+x forward, y up, ground at GROUND). Body = seat, tail, fenders, cowl.*/
/* ------------------------------------------------------------------ */
const MR=31,MWY=GROUND+MR,MX=[72,-68];
function zAxis(o){o.rotation.x=Math.PI/2;return o}
function motoWheel(front){const g=new THREE.Group();
 const tyre=new THREE.Mesh(new THREE.TorusGeometry(MR-5.4,5.4,20,88),PM(0x1A1C1F,{r:.86}));tyre.scale.z=front?1.05:1.5;g.add(tyre);
 const rim=new THREE.Mesh(new THREE.TorusGeometry(MR-10.6,1.5,10,72),PM(0x2B2F35,{m:.7,r:.35}));rim.scale.z=front?2.6:3.6;g.add(rim);
 for(let i=0;i<5;i++){const a=i/5*Math.PI*2;for(const d of [-0.12,0.12]){const s=box(MR-12,1.6,1.4,PM(0x2B2F35,{m:.7,r:.35}));s.position.set(Math.cos(a+d)*(MR-12)/2,Math.sin(a+d)*(MR-12)/2,0);s.rotation.z=a+d;g.add(s)}}
 g.add(zAxis(cyl(4.4,10,MAT.alu(),24)));return g}
function motoDisc(r){const g=new THREE.Group();g.add(zAxis(cyl(r,0.8,PM(0xBFC5CC,{m:1,r:.3}),48)));g.add(zAxis(cyl(r*0.55,1,PM(0x4A515C,{m:.6,r:.4}),24)));
 for(const side of [-1,1]){
  const ring=new THREE.Mesh(new THREE.TorusGeometry(r*.94,.11,6,64),MAT.steel());ring.position.z=side*.41;g.add(ring);
  for(let n=0;n<5;n++){
   const a=n*Math.PI*.4;
   g.add(at(zAxis(cyl(.76,.5,MAT.steel(),6)),r*.43*Math.cos(a),r*.43*Math.sin(a),side*.57))
  }
 }
 for(let i=0;i<18;i++){const a=i/18*Math.PI*2;const h=zAxis(cyl(0.48,1.2,PM(0x2B2F35),8));h.position.set(Math.cos(a)*r*0.78,Math.sin(a)*r*0.78,0);g.add(h)}return g}
/** A mudguard that follows the tyre: an arc from [a0] to [a1] with its edges turned down. */
function fender(r,w,a0,a1,mat){const pos=[],idx=[],N=26,K=10;for(let i=0;i<=N;i++){const u=i/N,a=a0+(a1-a0)*u,taper=.72+.28*Math.sin(Math.PI*u);for(let j=0;j<=K;j++){const c=j/K*2-1,rr=r-5*Math.pow(Math.abs(c),3);pos.push(Math.cos(a)*rr,Math.sin(a)*rr,c*w*taper)}}
 for(let i=0;i<N;i++)for(let j=0;j<K;j++){const a=i*(K+1)+j,b=a+K+1;idx.push(a,a+1,b,b,a+1,b+1)}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();return new THREE.Mesh(g,mat)}
/** A flat panel in the side plane with soft edges. */
function panel(pts,depth,mat,bevel=1){const c=new THREE.CatmullRomCurve3(pts.map(p=>V(p[0],p[1],0)),true,'catmullrom',.35).getPoints(48),s=new THREE.Shape(c.slice(0,-1).map(p=>new THREE.Vector2(p.x,p.y)));
 const g=new THREE.ExtrudeGeometry(s,{depth,bevelEnabled:true,bevelThickness:bevel,bevelSize:bevel,bevelSegments:3});g.translate(0,0,-depth/2);return new THREE.Mesh(g,mat)}
function buildMoto(){
 const body=new THREE.Group(),parts=new THREE.Group();
 const paint=skinPaint({ds:true}),black=MAT.gloss(),frameM=PM(0x30343A,{m:.7,r:.4});
 // frame: twin spars from the steering head to the swingarm pivot, plus the subframe
 for(const z of [-1,1]){parts.add(tube([[50,43,z*2.4],[38,36,z*9],[16,27,z*11],[-6,18,z*11],[-15,8,z*10.5],[-15,-10,z*9.5]],2.5,frameM));
  parts.add(tube([[-8,20,z*8],[-34,31,z*7.5],[-66,38,z*5]],1.5,frameM));parts.add(tube([[-15,2,z*9],[-34,20,z*7.8],[-46,34,z*7]],1.3,frameM));
  parts.add(tube([[47,38,z*4],[34,14,z*10],[27,-14,z*10],[14,-22,z*9]],1.5,frameM))}
 {const h=cyl(3.4,13,frameM,20);h.rotation.z=.38;parts.add(at(h,50,43,0))}
 // wheels, brakes, fork and swingarm
 MX.forEach((x,i)=>{const w=motoWheel(i===0);w.position.set(x,MWY,0);place(parts,'motoTyres',w,x,MWY,0);
  const zs=i===0?[-7,7]:[7];zs.forEach(z=>{const d=motoDisc(i===0?15:11.5);place(parts,'motoBrakes',d,x,MWY,z);
   const cal=rb(6,9,3.4,1.2,PM(0xC8262C,{r:.35,cc:.6}));place(parts,'motoBrakes',cal,x+(i===0?-10:9),MWY+8,z+Math.sign(z)*1.6)})});
 for(const z of [-8,8]){const f=grp(rod([50,46,0],[72,MWY,0],1.9,PM(0xD7A22A,{m:.9,r:.25})),rod([50,46,0],[58,28,0],2.6,MAT.chrome()));place(parts,'fork',f,0,0,z)}
 place(parts,'fork',grp(at(rb(8,2.4,22,1,MAT.alu()),49,48,0),at(rb(8,2.4,22,1,MAT.alu()),53,36,0)),0,0,0);
 for(const z of [-9.6,9.6])parts.add(panel([[-12,-3],[-12,-10],[-34,-12.6],[MX[1]-3,MWY-2.6],[MX[1]-4,MWY+2.6],[-36,-5]],2.2,PM(0x9BA3AD,{m:.8,r:.35}),.6).translateZ(z));
 parts.add(at(rb(7,7,18,2,PM(0x9BA3AD,{m:.8,r:.35})),-24,-8,0));
 {const s=spring(4,20,6,0.75,PM(0xD8442E,{m:.4,r:.35,cc:.6})),g=grp(s,rod([0,-15,0],[0,15,0],1.5,MAT.chrome()),at(cyl(4.4,1,MAT.dark(),24),0,-10.5,0),at(cyl(4.4,1,MAT.dark(),24),0,10.5,0));g.rotation.z=.22;place(parts,'rearShock',g,-25,10,0)}
 // engine: crankcase, two cylinders leaning forward, head, cover
 {const e=new THREE.Group(),cast=MAT.cast(),alu=MAT.alu(),cover=PM(0x3A4049,{m:.6,r:.35,cc:.5});
  // crankcase and gearbox in one casting, with a sump below
  e.add(panel([[-19,4],[-22,-8],[-14,-18],[8,-19],[18,-12],[19,-1],[8,5]],19,cast,2.2));e.add(at(rb(20,6,15,2,cast),0,-20.5,0));
  // twin-cylinder block leaning forward: barrel with fins, head, cam cover
  const top=new THREE.Group();top.add(at(rb(15,15,24,1.6,cast),0,7,0));for(let k=0;k<6;k++)top.add(at(rb(18,.9,27,.4,alu),0,1.6+k*2.3,0));
  top.add(at(rb(17,6,26,1.6,alu),0,17.6,0));top.add(at(rb(14,5,25,2.2,cover,2),0,22.6,0));
  for(const z of [-6,6])top.add(at(cyl(1.5,2.4,MAT.dark(),12),0,25.8,z));top.position.set(8,2,0);top.rotation.z=-.3;e.add(top);
  for(const side of [-1,1]){e.add(at(zAxis(cyl(8.6,2.4,cover,40)),side>0?-6:8,-8,side*13));e.add(at(zAxis(cyl(6.4,1.4,alu,40)),side>0?-6:8,-8,side*14.4));
   for(let n=0;n<8;n++){const a=n*Math.PI/4;e.add(at(zAxis(cyl(.55,.7,MAT.chrome(),6)),(side>0?-6:8)+7.5*Math.cos(a),-8+7.5*Math.sin(a),side*14.4))}}
  // throttle bodies and the airbox behind the head
  for(const z of [-6,6]){const t=cyl(2.6,9,MAT.dark(),18);t.rotation.z=Math.PI/2-.3;e.add(at(t,-1,17,z))}
  place(parts,'motoEngine',e,4,0,0)}
 parts.add(at(rb(20,13,15,4,PM(0x2B2F37,{r:.7})),-14,22,0));
 {const cl=zAxis(cyl(6.2,2,PM(0x9AA3AD,{m:.85,r:.3}),36));place(parts,'wetClutch',cl,-2,-8,18.6)}
 {const gb=grp(at(rb(12,13,21,3,MAT.cast()),0,0,0),rod([0,-5,-10],[8,-11,-15],0.8,MAT.steel()),at(zAxis(cyl(.9,5,MAT.rubber(),12)),8,-11,-17));place(parts,'seqBox',gb,-15,-5,0)}
 // chain: a loop round the two sprockets
 {const a=V(-8,-8,11),b=V(MX[0+1],MWY,11),pts=[];const r1=4.5,r2=10;const dir=b.clone().sub(a).normalize(),n=V(-dir.y,dir.x,0);
  for(let i=0;i<=16;i++){const t=Math.PI/2+i/16*Math.PI;pts.push(b.clone().add(dir.clone().multiplyScalar(Math.cos(t)*-r2)).add(n.clone().multiplyScalar(Math.sin(t)*r2)))}
  for(let i=0;i<=16;i++){const t=-Math.PI/2+i/16*Math.PI;pts.push(a.clone().add(dir.clone().multiplyScalar(Math.cos(t)*-r1)).add(n.clone().multiplyScalar(Math.sin(t)*r1)))}
  const ch=new THREE.Mesh(new THREE.TubeGeometry(new THREE.CatmullRomCurve3(pts,true),160,0.7,6,true),PM(0x3A3F46,{m:.9,r:.4}));
  const g=grp(ch,at(zAxis(gear(r2-0.6,36,1.2,PM(0x9AA3AD,{m:.9,r:.3}))),b.x,b.y,11),at(zAxis(gear(r1-0.4,14,1.2,PM(0x9AA3AD,{m:.9,r:.3}))),a.x,a.y,11));place(parts,'chain',g,0,0,0)}
 // radiator in front of the engine
 {const rad=grp(rb(3,24,30,1,MAT.dark()),at(box(.5,22,27,PM(0x14171B)),1.4,0,0));
  for(let i=-10;i<=10;i++)rad.add(at(box(.36,.29,27,MAT.steel()),1.75,i,0));
  for(const z of [-13,-6,6,13])rad.add(at(box(.4,22,.55,MAT.alu()),1.98,0,z));
  place(parts,'motoRadiator',rad,36,10,0)}
 // fuel tank: a rounded teardrop on top of the frame
 {const t=grp(volume(-22,26,[[-22,-1],[-12,3],[0,10.5],[12,14.5],[20,12.5],[26,4]],[[-22,-7],[-8,-8],[10,-6],[20,-4],[26,0]],[[-22,5.5],[-12,8.4],[-2,11],[8,15.6],[16,15.4],[22,12],[26,5]],2.7,PM(0xF1F3F7,{r:.25,cc:1}),44,40),
   at(cyl(3.2,1,MAT.chrome(),32),8,14,0),at(cyl(2.2,1.2,MAT.dark(),24),8,14.4,0));place(parts,'motoTank',t,20,39,0)}
 // exhaust: headers under the engine to a silencer on the right
 {const m=PM(0xA7ADB3,{m:1,r:.35});const g=grp(tube([[23,17,6],[31,10,7],[31,-8,8],[24,-23,8],[4,-27,11],[-16,-24,15],[-30,-17,17]],1.9,m),tube([[23,17,-6],[31,10,-6],[31,-8,-3],[24,-23,3],[6,-27,9]],1.9,m));
  const can=lathe([[0,-17],[2.6,-17],[4.4,-13],[5.2,-6],[5.2,13],[4.6,16],[3.2,17],[2.6,15],[0,15]],PM(0x4A515C,{m:.8,r:.3}),32);can.add(at(cyl(5.4,1.2,MAT.chrome(),32),0,11,0),at(cyl(5.4,1.2,MAT.chrome(),32),0,-5,0));can.rotation.z=Math.PI/2-.34;can.position.set(-46,-11,18);g.add(can);place(parts,'motoExhaust',g,0,0,0)}
 place(parts,'motoBattery',grp(rb(10,8,8,1,PM(0x1C1E22,{r:.5})),at(cyl(0.9,1.5,PM(0xD8442E)),3,4.6,2),at(cyl(0.9,1.5,MAT.dark()),-3,4.6,2)),-22,22,0);
 // handlebar, grips, levers, clocks
 {const g=grp(rod([49,48,0],[52,60,0],2.1,MAT.steel()),tube([[48,58,-28],[52,60,-12],[52,60,12],[48,58,28]],1.2,MAT.steel()));
  for(const z of [-29,29]){g.add(at(zAxis(cyl(1.8,9,PM(0x15161A,{r:.8}),16)),48,58,z));const lv=rb(1.4,1.2,13,0.5,MAT.alu());lv.position.set(53,58,Math.sign(z)*22);lv.rotation.y=Math.sign(z)*0.25;g.add(lv)}
  g.add(at(rb(5,7,12,1.6,PM(0x101215,{r:.5})),56,62,0));place(parts,'controls',g,0,0,0)}
 for(const z of [-23,23]){const s=Math.sign(z),m=rb(1.8,6,11,1.7,PM(0x23262C,{r:.4}),3);m.rotation.x=-s*.12;const g=grp(tube([[50,59,z],[48,64,z+s*3],[45,68,z+s*8]],0.6,MAT.steel(),false,12),at(m,44.5,69.5,z+s*10));place(parts,'motoMirrors',g,0,0,0)}
 {const hl=grp(at(lathe([[0,0],[8,0],[8.6,1.2],[8,4],[0,4.4]],PM(0x15171B,{r:.4}),40),0,0,0),at(cyl(7.2,0.6,PM(0xFFF3B0,{e:0xFFE680,ei:.6}),40),0,4.4,0));hl.add(at(cyl(7.45,.4,MAT.chrome(),64),0,4.18,0));
  hl.add(at(cyl(6.35,.28,PM(0xBCCBD2,{m:.65,r:.22}),64),0,4.73,0));
  for(const y of [-2.3,2.3])hl.add(at(rb(10,.65,2.7,.3,PM(0xFFF4DC,{e:0xFFF4DD,ei:1})),0,5,y));
  hl.rotation.z=-Math.PI/2;place(parts,'motoLights',hl,61,45,0);
  place(parts,'motoLights',rb(3,2.6,11,1,PM(0xFF5A5F,{e:0xFF2020,ei:.4})),-85,46.5,0)}
 place(parts,'stand',grp(rod([0,0,0],[-8,-24,-6],1,MAT.steel()),at(rb(5,1,3,0.4,MAT.steel()),-8,-24.5,-6)),-4,-16,-12);
 {const g=grp(volume(-17,13,[[-17,3],[-8,4.4],[6,4],[13,.6]],[[-17,-1.6],[13,-3]],[[-17,6],[-6,8.6],[13,9.6]],3,PM(0x2A2D34,{r:.8}),20,24));for(const z of [-13,13]){g.add(rod([10,-26,z],[20,-14,z*.7],.8,MAT.steel()));g.add(at(rb(3,1.6,7,0.6,PM(0x15161A,{r:.7})),10,-26.5,z*1.15))}place(parts,'pillion',g,-56,44,0)}
 {// full-face helmet: shell with a chin bar, dark visor, trim at the neck
  const h=new THREE.Group(),sh=PM(0xF4F5F7,{r:.25,cc:.8});
  const form=g=>{const q=g.attributes.position;for(let i=0;i<q.count;i++){const x=q.getX(i),y=q.getY(i),chin=x>0?Math.min(1,Math.max(0,(3-y)/8)):0;q.setXYZ(i,x*(1.1+.2*chin),y*(y<0?1.1:1),q.getZ(i)*(.92-.05*chin))}g.computeVertexNormals();return g};
  sh.side=THREE.DoubleSide;h.add(new THREE.Mesh(form(new THREE.SphereGeometry(11,44,30,0,Math.PI*2,0,Math.PI*.78)),sh));
  const vg=form(new THREE.SphereGeometry(11.3,36,12,Math.PI-1.35,2.7,Math.PI*.33,Math.PI*.2));
  h.add(new THREE.Mesh(vg,PM(0x26303F,{r:.05,cc:1,ds:true})));for(const z of [-10.4,10.4])h.add(at(zAxis(cyl(1.5,.9,PM(0xD5DAE2,{r:.4}),20)),2.6,1.6,z));
  place(parts,'helmet',h,-57,57,0)}
 // body: seat, tail, fenders, headlight cowl and belly pan (lifts away in the exploded view)
 body.add(volume(-42,6,[[-42,46],[-36,43.4],[-22,41],[-8,41.6],[6,43]],[[-42,40],[-20,35.4],[6,35]],[[-42,9],[-26,12.4],[-10,11],[6,7]],3,PM(0x2A2D34,{r:.8,op:.95}),28,28));
 body.add(volume(-86,-18,[[-86,48.4],[-74,46],[-46,40],[-18,36]],[[-86,45.4],[-66,38],[-40,30],[-18,26]],[[-86,5],[-70,8.4],[-44,10.6],[-18,9.6]],3,paint,34,28));
 // side covers under the seat, tank shrouds down to the radiator, belly pan
 for(const z of [-1,1]){const sc=panel([[-6,27],[-14,12],[-30,20],[-42,33],[-20,35]],1,paint,.8);sc.position.z=z*11.4;body.add(sc);
  const sh=panel([[46,40],[45,30],[38,12],[33,14],[30,28],[24,36],[34,42]],1,paint,.9);sh.position.z=z*15.6;sh.rotation.y=z*.05;body.add(sh);
  const bp=panel([[26,-20],[22,-29],[-10,-30],[-16,-25],[4,-22]],1,paint,.8);bp.position.z=z*11.6;parts.add(bp)}
 // mudguards; the rear one hugs the tyre, a bracket behind it holds the number plate
 {const f=fender(MR+2.4,8.4,.62,2.5,paint);f.position.set(MX[0],MWY,0);body.add(f);for(const z of [-8,8])body.add(rod([MX[0]-2,MWY+MR-3,z*.95],[MX[0]-8,MWY+18,z],.9,black))}
 {const f=fender(MR+2.2,10.5,1.5,2.35,black);f.position.set(MX[1],MWY,0);body.add(f)}
 body.add(rod([-78,42,0],[-90,27,0],1.3,black));{const pl=rb(1,11,15,.4,PM(0xF4F5F7,{r:.4}));pl.position.set(-91,24,0);pl.rotation.z=-.35;body.add(pl)}
 // lamp cowl with a small fly screen
 {const c=new THREE.Mesh(new THREE.SphereGeometry(1,32,16,0,Math.PI*2,0,Math.PI*.55),paint);c.scale.set(10,9,10);c.rotation.z=Math.PI/2;c.position.set(63,45,0);body.add(c);
  const w=new THREE.Mesh(new THREE.SphereGeometry(15,24,10,Math.PI-.75,1.5,.45,.75),PM(0x33425E,{op:.55,ds:true,cc:1}));w.position.set(50,46,0);w.rotation.z=.12;body.add(w)}
 body.traverse(o=>{if(o.isMesh&&!o.material.userData.skin)o.material.userData.show=.94});
 return{group:body,parts,paint}}
