/* ------------------------------------------------------------------ */
/* Motorcycle (category A): naked road bike, same units as the car      */
/* (+x forward, y up, ground at GROUND). Body = fairing, seat, fenders. */
/* ------------------------------------------------------------------ */
const MR=31,MWY=GROUND+MR,MX=[72,-68];
function zAxis(o){o.rotation.x=Math.PI/2;return o}
function motoWheel(front){const g=new THREE.Group();
 const tyre=new THREE.Mesh(new THREE.TorusGeometry(MR-5.4,5.4,28,112),PM(0x1A1C1F,{r:.86}));tyre.scale.z=front?1:1.25;g.add(tyre);
 const rim=new THREE.Mesh(new THREE.TorusGeometry(MR-10.6,1.3,14,96),PM(0x2B2F35,{m:.7,r:.35}));g.add(rim);
 for(let i=0;i<5;i++){const a=i/5*Math.PI*2;for(const d of [-0.12,0.12]){const s=box(MR-12,1.6,1.4,PM(0x2B2F35,{m:.7,r:.35}));s.position.set(Math.cos(a+d)*(MR-12)/2,Math.sin(a+d)*(MR-12)/2,0);s.rotation.z=a+d;g.add(s)}}
 g.add(zAxis(cyl(4.4,10,MAT.alu(),24)));return g}
function motoDisc(r){const g=new THREE.Group();g.add(zAxis(cyl(r,0.8,PM(0xBFC5CC,{m:1,r:.3}),48)));g.add(zAxis(cyl(r*0.55,1,PM(0xD9822B,{m:.6,r:.4}),24)));
 for(const side of [-1,1]){
  const ring=new THREE.Mesh(new THREE.TorusGeometry(r*.94,.11,6,64),MAT.steel());ring.position.z=side*.41;g.add(ring);
  for(let n=0;n<5;n++){
   const a=n*Math.PI*.4;
   g.add(at(zAxis(cyl(.76,.5,MAT.steel(),6)),r*.43*Math.cos(a),r*.43*Math.sin(a),side*.57))
  }
 }
 for(let i=0;i<18;i++){const a=i/18*Math.PI*2;const h=zAxis(cyl(0.48,1.2,PM(0x2B2F35),8));h.position.set(Math.cos(a)*r*0.78,Math.sin(a)*r*0.78,0);g.add(h)}return g}
function buildMoto(){
 const body=new THREE.Group(),parts=new THREE.Group();
 const paint=MATP(0x2B5797),black=MAT.gloss(),frameM=PM(0x30343A,{m:.7,r:.4});
 // frame: twin spars from the steering head to the swingarm pivot, plus the subframe
 for(const z of [-8,8]){parts.add(tube([[50,44,z*0.4],[34,34,z],[10,22,z*1.15],[-10,10,z*1.1],[-12,-6,z]],2.2,frameM));
  parts.add(tube([[-8,20,z*0.9],[-40,32,z*0.8],[-74,36,z*0.6]],1.4,frameM))}
 parts.add(at(zAxis(cyl(3.4,10,frameM,20)),50,44,0));
 // wheels, brakes, fork and swingarm
 MX.forEach((x,i)=>{const w=motoWheel(i===0);w.position.set(x,MWY,0);place(parts,'motoTyres',w,x,MWY,0);
  const zs=i===0?[-7,7]:[7];zs.forEach(z=>{const d=motoDisc(i===0?15:11.5);place(parts,'motoBrakes',d,x,MWY,z);
   const cal=rb(6,9,3.4,1.2,PM(0xC8262C,{r:.35,cc:.6}));place(parts,'motoBrakes',cal,x+(i===0?-10:9),MWY+8,z+Math.sign(z)*1.6)})});
 for(const z of [-8,8]){const f=grp(rod([50,46,0],[72,MWY,0],1.9,PM(0xD7A22A,{m:.9,r:.25})),rod([50,46,0],[58,28,0],2.6,MAT.chrome()));place(parts,'fork',f,0,0,z)}
 place(parts,'fork',grp(at(rb(8,2.4,22,1,MAT.alu()),49,48,0),at(rb(8,2.4,22,1,MAT.alu()),53,36,0)),0,0,0);
 for(const z of [-9,9])parts.add(rod([-12,-6,z],[MX[1],MWY,z],1.8,PM(0x8E959D,{m:.9,r:.35})));
 {const s=spring(3.6,22,7,0.6,PM(0xD8442E,{m:.4,r:.35,cc:.6}));s.rotation.z=0.55;place(parts,'rearShock',grp(s,rod([0,-13,0],[0,13,0],1.2,MAT.chrome())).rotateZ(0.55),-26,14,0)}
 // engine: crankcase, two cylinders leaning forward, head, cover
 {const e=new THREE.Group();e.add(at(rb(30,18,24,4,MAT.cast()),0,-8,0));
  for(const z of [-5.5,5.5]){const c=cyl(5.6,18,MAT.cast(),24);c.rotation.z=-0.45;c.position.set(10,8,z);e.add(c);
   for(let k=0;k<5;k++){const fin=cyl(8,0.9,MAT.alu(),24);fin.rotation.z=-0.45;fin.position.set(7+k*1.9,2+k*3.8,z);e.add(fin)}}
  e.add(at(rb(16,8,24,2.4,PM(0x15171B,{r:.35,cc:.6})),18,20,0).rotateZ(-0.45));e.children[e.children.length-1].position.set(17,20,0);
  e.add(at(rb(22,5,16,2,MAT.cast()),0,-19,0));for(const side of [-1,1]){
   e.add(at(zAxis(cyl(7,1.6,MAT.steel(),48)),1,-8,side*12));
   e.add(at(zAxis(cyl(5.6,1.1,MAT.dark(),48)),1,-8,side*12.5));
   for(let n=0;n<6;n++){
    const a=n*Math.PI/3;
    e.add(at(zAxis(cyl(.53,.65,MAT.chrome(),6)),1+6.25*Math.cos(a),-8+6.25*Math.sin(a),side*13))
   }
  }
  place(parts,'motoEngine',e,4,0,0)}
 {const cl=zAxis(cyl(8.5,3,PM(0x9AA3AD,{m:.85,r:.3}),36));place(parts,'wetClutch',cl,2,-6,13.5)}
 {const gb=grp(at(rb(16,14,18,3,MAT.cast()),0,0,0),at(rod([0,0,-10],[6,-8,-16],0.8,MAT.steel()),0,0,0));place(parts,'seqBox',gb,-16,-8,0)}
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
 {const t=new THREE.Mesh(new THREE.SphereGeometry(1,64,36),MATP(0x2B5797));t.scale.set(20,10,13);t.rotation.z=-0.12;place(parts,'motoTank',t,20,40,0)}
 // exhaust: headers under the engine to a silencer on the right
 {const m=PM(0xA7ADB3,{m:1,r:.35});const g=grp(tube([[20,12,4],[28,0,8],[22,-24,8],[-6,-26,12],[-30,-14,16]],1.6,m),tube([[20,12,-4],[30,-2,-2],[24,-25,4],[-6,-26,10]],1.6,m));
  const can=new THREE.Mesh(new THREE.CapsuleGeometry(4.6,22,8,20),PM(0x2B2F35,{m:.8,r:.3}));can.rotation.z=Math.PI/2+0.35;can.position.set(-44,-6,17);g.add(can);place(parts,'motoExhaust',g,0,0,0)}
 place(parts,'motoBattery',grp(rb(10,8,8,1,PM(0x1C1E22,{r:.5})),at(cyl(0.9,1.5,PM(0xD8442E)),3,4.6,2),at(cyl(0.9,1.5,MAT.dark()),-3,4.6,2)),-22,22,0);
 // handlebar, grips, levers, clocks
 {const g=grp(rod([49,48,0],[52,60,0],2.1,MAT.steel()),tube([[48,58,-28],[52,60,-12],[52,60,12],[48,58,28]],1.2,MAT.steel()));
  for(const z of [-29,29]){g.add(at(zAxis(cyl(1.8,9,PM(0x15161A,{r:.8}),16)),48,58,z));const lv=rb(1.4,1.2,13,0.5,MAT.alu());lv.position.set(53,58,Math.sign(z)*22);lv.rotation.y=Math.sign(z)*0.25;g.add(lv)}
  g.add(at(rb(5,7,12,1.6,PM(0x101215,{r:.5})),56,62,0));place(parts,'controls',g,0,0,0)}
 for(const z of [-24,24]){const g=grp(rod([50,59,z],[47,72,z*1.2],0.6,MAT.steel()),at(rb(2,6,9,1.4,PM(0x15161A,{r:.4})),47,73,z*1.22));place(parts,'motoMirrors',g,0,0,0)}
 {const hl=grp(at(lathe([[0,0],[8,0],[8.6,1.2],[8,4],[0,4.4]],PM(0x15171B,{r:.4}),40),0,0,0),at(cyl(7.2,0.6,PM(0xFFF3B0,{e:0xFFE680,ei:.6}),40),0,4.4,0));hl.add(at(cyl(7.45,.4,MAT.chrome(),64),0,4.18,0));
  hl.add(at(cyl(6.35,.28,PM(0xBCCBD2,{m:.65,r:.22}),64),0,4.73,0));
  for(const y of [-2.3,2.3])hl.add(at(rb(10,.65,2.7,.3,PM(0xFFF4DC,{e:0xFFF4DD,ei:1})),0,5,y));
  hl.rotation.z=-Math.PI/2;place(parts,'motoLights',hl,60,46,0);
  place(parts,'motoLights',rb(3,3,10,1,PM(0xFF5A5F,{e:0xFF2020,ei:.4})),-80,38,0)}
 place(parts,'stand',grp(rod([0,0,0],[-8,-24,-6],1,MAT.steel()),at(rb(5,1,3,0.4,MAT.steel()),-8,-24.5,-6)),-4,-16,-12);
 {const g=grp(at(rb(26,5,18,2.4,PM(0x1C1E22,{r:.8})),0,0,0));for(const z of [-13,13])g.add(at(rb(5,1.6,5,0.6,PM(0x15161A,{r:.7})),12,-28,z));place(parts,'pillion',g,-56,40,0)}
 {const h=new THREE.Group();h.add(new THREE.Mesh(new THREE.SphereGeometry(11,56,32,0,Math.PI*2,0,Math.PI*0.6),PM(0xF4F5F7,{r:.25,cc:.8})));
  const v=new THREE.Mesh(new THREE.SphereGeometry(11.3,48,20,-0.9,1.8,Math.PI*0.3,Math.PI*0.25),PM(0x0B121B,{r:.05,op:.85,cc:1,ds:true}));v.rotation.y=Math.PI/2;h.add(v);
  h.rotation.z=0.04;place(parts,'helmet',h,-58,46,0)}
 // body: seat, tail, fenders, headlight cowl and belly pan (lifts away in the exploded view)
 body.add(at(rb(34,6,22,2.8,PM(0x1C1E22,{r:.8})),-26,36,0));
 {const tail=new THREE.Mesh(new THREE.SphereGeometry(1,32,16),paint);tail.scale.set(22,6,11);tail.position.set(-68,36,0);tail.rotation.z=0.15;body.add(tail)}
 {const ff=new THREE.Mesh(new THREE.TorusGeometry(MR+2,1.6,8,30,1.4),paint);ff.scale.z=4;ff.position.set(MX[0],MWY,0);ff.rotation.z=0.5;body.add(ff)}
 {const rf=new THREE.Mesh(new THREE.TorusGeometry(MR+2,1.4,8,30,1.1),black);rf.scale.z=4;rf.position.set(MX[1],MWY,0);rf.rotation.z=1.3;body.add(rf)}
 {const cowl=new THREE.Mesh(new THREE.SphereGeometry(1,32,16,0,Math.PI*2,0,Math.PI*0.62),paint);cowl.scale.set(10,7,10);cowl.rotation.z=Math.PI/2;cowl.position.set(60,46,0);body.add(cowl)}
 {const side=new THREE.Mesh(new THREE.SphereGeometry(1,32,16),paint);side.scale.set(16,9,15);side.position.set(34,30,0);side.rotation.z=-0.5;body.add(side)}
 body.add(at(rb(30,4,22,2,black),6,-28,0));
 return{group:body,parts,paint}}
