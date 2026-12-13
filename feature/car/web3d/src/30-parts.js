/* ------------------------------------------------------------------ */
/* Parts inside the car, at their real places (1 unit ≈ 2 cm).          */
/* +x forward, +y up, +z to the right. The driver sits on the left.      */
/* ------------------------------------------------------------------ */
const partMeshes={};
const mats=o=>Array.isArray(o.material)?o.material:[o.material];
function tag(obj,id){obj.traverse(o=>{if(o.isMesh){o.material=Array.isArray(o.material)?o.material.map(m=>m.clone()):o.material.clone();o.userData.part=id;o.userData.baseE=mats(o).map(m=>m.emissive.getHex());o.userData.baseEI=mats(o).map(m=>m.emissiveIntensity)}});(partMeshes[id]??=[]).push(obj);return obj}
const kindGroups={ice:new THREE.Group(),ev:new THREE.Group(),shared:new THREE.Group()};
function place(group,id,obj,x=0,y=0,z=0){obj.position.set(x,y,z);group.add(tag(obj,id));return obj}
const grp=(...a)=>{const g=new THREE.Group();a.forEach(o=>g.add(o));return g};
const at=(o,x,y,z)=>{o.position.set(x,y,z);return o};
/** Finned shape: a row of thin plates along x. */
function fins(n,len,h,w,gap,mat){const g=new THREE.Group();for(let i=0;i<n;i++)g.add(at(box(len,h,w,mat),0,0,(i-(n-1)/2)*gap));return g}

/* ---- inline-4 petrol engine, mounted across the bay ---- */
function mkEngine(){const g=new THREE.Group();const blockM=MAT.cast(),headM=MAT.alu(),coverM=PM(0x15171B,{r:.35,cc:.6}),blackP=MAT.matte();
 g.add(at(rb(19,15,34,1.4,blockM),0,-4,0));                       // cylinder block
 g.add(at(rb(17,4,32,1,headM),0,5.5,0));                          // head
 g.add(at(rb(15,4,30,1.6,coverM),0,9.4,0));                       // cam cover
 for(let i=0;i<4;i++){g.add(at(cyl(1.6,3.4,PM(0x22252A,{r:.4}),16),0,12,-10.5+i*7))}// coil packs
 const oil=at(cyl(1.3,2,PM(0xE8B931,{r:.4}),16),4,11.8,9);g.add(oil);
 g.add(at(rb(17,6,30,1.4,PM(0x2B2F35,{m:.6,r:.5})),0,-14,0));     // oil sump
 // intake: plenum + 4 runners at the front of the head
 g.add(at(rb(6,7,30,2.6,PM(0x2A2D33,{r:.55})),11.5,4,0));
 for(let i=0;i<4;i++){const z=-10.5+i*7;g.add(tube([[8.5,4,z],[11,2,z],[11.5,-1,z]],1.4,PM(0x2A2D33,{r:.55}),false,16))}
 g.add(tube([[11.5,6,12],[10,8,10],[7,8,8]],1.8,PM(0x1E2025,{r:.7}),false,16));// intake hose
 // exhaust manifold at the back, glowing a little
 const exM=PM(0x6A5A50,{m:.9,r:.55});for(let i=0;i<4;i++){const z=-10.5+i*7;g.add(tube([[-8.5,4,z],[-11,1,z*0.7],[-12,-4,z*0.3],[-12,-9,0]],1.1,exM,false,20))}
 g.add(at(rb(5,7,20,1.2,PM(0xB9BEC4,{m:1,r:.35})),-12.5,1,0));   // heat shield
 // timing side: belt cover, pulleys and the belt
 g.add(at(rb(15,20,1.6,1,blackP),1,0,17.6));
 for(const [y,x,r] of [[-12,0,4.2],[-2,6,2.4],[3,-5,2.2]]){const p=cyl(r,2,MAT.steel(),32);p.rotation.x=Math.PI/2;g.add(at(p,x,y,19))}
 return g}
/* ---- manual gearbox with bell housing ---- */
function mkGearbox(){const g=new THREE.Group();const m=PM(0xB4B9BF,{m:.85,r:.48});
 const bell=lathe([[0,0],[11,0],[12.5,1],[12,4],[8,9],[7,11],[0,11]],m,48);bell.rotation.x=Math.PI/2;g.add(bell);
 g.add(at(rb(17,15,13,3,m),-1,-2,-16));
 for(let i=0;i<7;i++)g.add(at(box(14,0.5,11,m),-1,-8+i*2.4,-23.2));// ribs
 const sel=cyl(1.6,6,MAT.steel(),16);g.add(at(sel,-6,8,-14));
 return g}
function mkClutch(){const g=new THREE.Group();const fly=cyl(9.6,1.6,MAT.steel(),64);fly.rotation.x=Math.PI/2;g.add(fly);
 const ring=new THREE.Mesh(new THREE.TorusGeometry(9.7,0.5,8,96),MAT.steel());g.add(ring);
 const plate=cyl(8.2,0.8,PM(0x6E4A2C,{r:.9}),48);plate.rotation.x=Math.PI/2;plate.position.z=-1.4;g.add(plate);
 const press=cyl(9,2.2,PM(0x7C838B,{m:.9,r:.35}),48);press.rotation.x=Math.PI/2;press.position.z=-3.2;g.add(press);return g}
function mkRadiator(withFan=true){const g=new THREE.Group();g.add(rb(2.6,24,60,0.8,PM(0x1B1D21,{m:.4,r:.5})));
 const core=box(2.8,21,54,PM(0x8A9099,{m:.9,r:.55,map:canvasTex(256,64,(c,w,h)=>{c.fillStyle='#8b919a';c.fillRect(0,0,w,h);c.fillStyle='#5c6168';for(let x=0;x<w;x+=4)c.fillRect(x,0,1.5,h);for(let y=0;y<h;y+=10)c.fillRect(0,y,w,1)})}));g.add(core);
 for(const z of [-28.5,28.5])g.add(at(rb(3.6,24,3,0.9,PM(0x15171A,{r:.5})),0,0,z));
 if(withFan){const sh=rb(3,20,44,3,MAT.matte());g.add(at(sh,-3,0,0));for(const z of [-11,11]){const hub=cyl(1.6,2,MAT.matte(),16);hub.rotation.z=Math.PI/2;g.add(at(hub,-4.8,0,z));for(let i=0;i<7;i++){const b=box(0.5,1.8,8.2,PM(0x1A1B1E,{r:.6}));b.position.set(-4.7,Math.cos(i/7*6.28)*4.6,z+Math.sin(i/7*6.28)*4.6);b.rotation.x=-i/7*6.28;b.rotation.y=0.35;g.add(b)}}}
 return g}
function mkBattery12(){const g=new THREE.Group();g.add(rb(12,9.5,8.6,0.9,PM(0x1C1E22,{r:.5})));g.add(at(rb(12.2,1.6,8.8,0.6,PM(0x2A2D33,{r:.4})),0,5.3,0));
 const pos=cyl(0.9,1.8,PM(0xC2402F,{r:.4}),16);g.add(at(pos,4,6.8,2.4));const neg=cyl(0.9,1.8,PM(0x30343A,{r:.4}),16);g.add(at(neg,-4,6.8,2.4));
 g.add(at(box(6,2.2,0.1,PM(0xffffff,{map:canvasTex(128,48,(c,w,h)=>{c.fillStyle='#111';c.fillRect(0,0,w,h);c.fillStyle='#fff';c.font='bold 26px Arial';c.fillText('12V 60Ah',8,32)})})),0,0,4.35));return g}
function mkTank(){const g=new THREE.Group();const m=PM(0x2C2F34,{m:.3,r:.6});
 const s=new THREE.Shape();s.moveTo(-14,-5);s.lineTo(14,-5);s.quadraticCurveTo(16,-5,16,-2);s.lineTo(16,3);s.quadraticCurveTo(16,5,13,5);s.lineTo(-13,5);s.quadraticCurveTo(-16,5,-16,3);s.lineTo(-16,-2);s.quadraticCurveTo(-16,-5,-14,-5);
 const geo=new THREE.ExtrudeGeometry(s,{depth:56,bevelEnabled:true,bevelThickness:1.5,bevelSize:1.5,bevelSegments:4});geo.translate(0,0,-28);
 {const p=geo.attributes.position;for(let i=0;i<p.count;i++){const z=p.getZ(i),y=p.getY(i);if(Math.abs(z)<8&&y<0)p.setY(i,y+(8-Math.abs(z))*0.45)}geo.computeVertexNormals()}// saddle over the tunnel
 g.add(new THREE.Mesh(geo,m));for(const z of [-14,14])g.add(at(box(34,0.6,2.4,MAT.steel()),0,-5.4,z));// straps
 g.add(at(cyl(3.4,1.2,PM(0x3B4048,{r:.5}),24),2,5.8,14));// pump flange
 g.add(tube([[-10,4,24],[-22,10,34],[-34,24,40],[-36,29.5,43]],1.4,MAT.matte(),false,40));// filler neck to the flap
 return g}
function mkExhaust(){const g=new THREE.Group();const pipe=PM(0xA7ADB3,{m:1,r:.4}),hot=PM(0x8B7B70,{m:.9,r:.5});
 const path=[[67,-22,0],[60,-34,1],[48,-36.5,2],[20,-37,3],[-20,-37,4],[-58,-37,6],[-80,-35,14],[-94,-32,20],[-107,-29,22]];
 g.add(tube(path,1.3,pipe,false,160));
 const cat=lathe([[0,-6],[3.4,-4.5],[3.6,4.5],[0,6]],hot,32);cat.rotation.z=Math.PI/2;g.add(at(cat,46,-36.5,2));
 const res=lathe([[0,-7],[2.8,-5.5],[2.8,5.5],[0,7]],pipe,32);res.rotation.z=Math.PI/2;g.add(at(res,0,-37,3.5));
 const muf=rb(20,7,18,3,pipe);g.add(at(muf,-90,-32,16));
 for(const x of [40,-10])g.add(at(box(4,0.4,7,MAT.steel()),x,-35.2,2+(x<0?1.5:0)));// heat shields
 return g}
/* ---- shared chassis: McPherson front, twist beam rear, steering rack ---- */
function mkStrut(side){const g=new THREE.Group();const s=spring(4.6,16,6,0.6,PM(0x2B6CB0,{m:.4,r:.35,cc:.6}));s.position.y=2;g.add(s);
 g.add(at(cyl(1.6,22,PM(0x2A2C30,{m:.7,r:.4}),20),0,0,0));g.add(at(cyl(5.4,0.8,MAT.steel(),32),0,10.4,0));g.add(at(cyl(5.4,0.8,MAT.steel(),32),0,-6.4,0));
 g.add(at(cyl(2,4,MAT.rubber(),16),0,13,0));return g}
function mkFrontArm(){const g=new THREE.Group();const m=PM(0x30343A,{m:.7,r:.45});g.add(tube([[6,0,0],[0,0.6,-11],[-7,0,-13]],1.1,m,false,24));g.add(tube([[0,0.6,-11],[-1,0.2,-14]],1.6,MAT.rubber(),false,6));return g}
function mkSteering(){const g=new THREE.Group();const rackM=PM(0xA5ABB2,{m:.9,r:.35});
 const rack=cyl(1.5,46,rackM,24);rack.rotation.x=Math.PI/2;g.add(at(rack,0,0,0));
 for(const z of [-23,23]){const boot=lathe([[0,-2],[1.9,-2],[2.3,-1],[1.9,0],[2.3,1],[1.9,2],[0,2]],MAT.rubber(),24);boot.rotation.x=Math.PI/2;g.add(at(boot,0,0,z*0.95))}
 for(const s of [-1,1])g.add(rod([0,0,s*25],[-3,1,s*32],0.6,MAT.steel()));
 g.add(at(rb(5,5,6,1.4,rackM),0,0,-14));// pinion housing (left: driver side)
 // column and wheel at the driver seat
 g.add(tube([[0,2,-14],[-10,8,-14],[-26,22,-14],[-42,27,-14]],0.9,MAT.steel(),false,40));
 const wheel=new THREE.Group();const rim=new THREE.Mesh(new THREE.TorusGeometry(7.4,0.95,16,64),PM(0x17181B,{r:.6}));wheel.add(rim);
 const hub=cyl(2.8,1.6,PM(0x1E2024,{r:.4}),32);hub.rotation.x=Math.PI/2;wheel.add(hub);
 for(const a of [Math.PI/2,Math.PI*1.17,Math.PI*1.83])wheel.add(rod([Math.cos(a)*2.4,Math.sin(a)*2.4,0],[Math.cos(a)*6.8,Math.sin(a)*6.8,0],0.7,PM(0x22252A,{r:.5})));
 wheel.rotation.y=Math.PI/2;wheel.rotation.x=0;const wPivot=new THREE.Group();wPivot.add(wheel);wPivot.rotation.z=-0.42;g.add(at(wPivot,-43,27.5,-14));
 g.userData.wheel=wheel;return g}
/* ---- EV ---- */
function mkEvPack(){const g=new THREE.Group();const tray=rb(118,5,70,1.6,PM(0x40464E,{m:.8,r:.45}));g.add(tray);
 const lid=rb(116,1.2,68,1,PM(0x5B626B,{m:.7,r:.5}));g.add(at(lid,0,3,0));
 for(let i=0;i<5;i++)g.add(at(box(112,0.4,1.4,PM(0x707780,{m:.8,r:.4})),0,3.7,-26+i*13));
 g.add(at(rb(10,4,16,1,PM(0xF27A10,{r:.5})),50,4,0));// HV junction
 const lab=box(18,0.1,9,PM(0xffffff,{map:canvasTex(256,128,(c,w,h)=>{c.fillStyle='#F2C200';c.fillRect(0,0,w,h);c.fillStyle='#111';c.beginPath();c.moveTo(40,100);c.lineTo(70,20);c.lineTo(100,100);c.closePath();c.fill();c.fillStyle='#F2C200';c.font='bold 52px Arial';c.fillText('!',62,92);c.fillStyle='#111';c.font='bold 40px Arial';c.fillText('400 V',118,80)})}));g.add(at(lab,30,3.8,22));
 return g}
function mkDriveUnit(){const g=new THREE.Group();const m=PM(0xB2B8BF,{m:.9,r:.42});
 const motor=cyl(10,22,m,48);motor.rotation.x=Math.PI/2;g.add(at(motor,0,0,-6));
 for(let i=0;i<14;i++){const f=new THREE.Mesh(new THREE.TorusGeometry(10.2,0.45,6,48),m);f.position.z=-15+i*1.4;g.add(f)}
 g.add(at(rb(16,18,8,3,m),2,-1,10));// reducer housing
 g.add(at(rb(16,8,24,1.6,PM(0x5B626B,{m:.7,r:.45})),0,13,-4));// inverter on top
 for(let i=0;i<3;i++)g.add(at(cyl(1.1,4,PM(0xF27A10,{r:.5}),12),-6+i*6,18,-14));
 return g}
function mkPort(){const g=new THREE.Group();g.add(rb(1.6,10,10,1.2,PM(0x1A1C20,{r:.5})));
 const ac=cyl(2.9,1.2,PM(0x2A2D33,{r:.4}),32);ac.rotation.z=Math.PI/2;g.add(at(ac,0.9,1.8,0));const dc=box(1.2,3.2,6.4,PM(0x2A2D33,{r:.4}));g.add(at(dc,0.9,-3,0));
 for(let i=0;i<7;i++){const a=i/6*Math.PI*2;const p=cyl(0.45,1.4,MAT.copper(),8);p.rotation.z=Math.PI/2;g.add(at(p,1.2,1.8+(i<6?Math.sin(a)*1.6:0),i<6?Math.cos(a)*1.6:0))}
 const ring=new THREE.Mesh(new THREE.TorusGeometry(3.6,0.35,8,32),PM(0x22C55E,{e:0x22C55E,ei:1.4}));ring.rotation.y=Math.PI/2;g.add(at(ring,0.9,1.8,0));return g}

function buildParts(){
 const S=kindGroups.shared,I=kindGroups.ice,E=kindGroups.ev;
 // front struts, arms, rear twist beam + coil springs
 for(const s of [1,-1]){const st=mkStrut(s);st.rotation.x=s*0.12;place(S,'suspension',st,AXLES[0]+1,WCY+16,s*(TRACK-11));
  const arm=mkFrontArm();if(s<0)arm.scale.z=-1;arm.rotation.y=Math.PI;place(S,'suspension',arm,AXLES[0]-2,WCY-6,s*(TRACK-8));
  const rs=spring(4.2,10,5,0.6,PM(0x2B6CB0,{m:.4,r:.35,cc:.6}));place(S,'suspension',rs,AXLES[1]-2,WCY-2,s*(TRACK-14));
  const sh=cyl(1.3,16,PM(0x2A2C30,{m:.7,r:.4}),16);sh.rotation.z=0.25;place(S,'suspension',sh,AXLES[1]-9,WCY+2,s*(TRACK-11))}
 {const beam=tube([[0,0,-27],[3,-1,-10],[3,-1,10],[0,0,27]],1.7,PM(0x30343A,{m:.7,r:.45}),false,40);place(S,'suspension',beam,AXLES[1]+6,WCY-4,0)}
 place(S,'steering',mkSteering(),AXLES[0]-9,WCY+4,0);
 place(S,'battery12',mkBattery12(),90,-9,30);
 // ICE
 const eng=mkEngine();place(I,'engine',eng,80,-14,3);
 const cl=mkClutch();place(I,'clutch',cl,80,-18,-16.5);
 const gb=mkGearbox();place(I,'gearbox',gb,80,-18,-17.5);
 for(const s of [1,-1])I.add(tag(mkCV(V(78,-21,s*(s>0?6:23)),V(AXLES[0],WCY,s*(TRACK-5))),'cv'));
 {const r=mkRadiator();r.scale.z=0.85;place(I,'radiator',r,101,-12,0)}
 place(I,'tank',mkTank(),-48,-29,0);
 place(I,'exhaust',mkExhaust());
 // EV
 place(E,'evbattery',mkEvPack(),-6,-33,0);
 const du=mkDriveUnit();place(E,'motor',du,AXLES[1],WCY+2,0);
 // inverter & reducer tags reuse the drive unit sub-parts: add slim highlight shells
 {const inv=rb(16.4,8.4,24.4,1.6,PM(0x6D7580,{m:.7,r:.4}));place(E,'inverter',inv,AXLES[1],WCY+15,-4);
  const red=rb(16.4,18.4,8.4,3,PM(0xB2B8BF,{m:.9,r:.42}));place(E,'reducer',red,AXLES[1]+2,WCY+1,10);
  for(const s of [1,-1])E.add(tag(mkCV(V(AXLES[1]+2,WCY,s*(s>0?14:16)),V(AXLES[1],WCY,s*(TRACK-5))),'cv'))}
 {const pp=mkPort();place(E,'port',pp,-82,0.5,43.4)}
 const hv=MAT.hv();for(const pts of [[[44,-31,-4],[52,-27,-6],[62,-20,-8],[74,-16,-6]],[[-60,-31,-8],[-64,-22,-10],[AXLES[1],-12,-14]],[[-62,-30,16],[-72,-16,28],[-80,-4,38],[-82,0.5,42]]])E.add(tag(tube(pts,0.9,hv,false,40),'hvcables'));
 place(E,'inverter',rb(18,8,26,1.6,PM(0x5B626B,{m:.7,r:.45})),82,-16,0);// front power electronics / charger
 {const r=mkRadiator(false);r.scale.set(1,0.7,0.8);place(E,'cooling',r,103,-20,0);
  E.add(tag(tube([[100,-20,-20],[80,-28,-22],[40,-31,-22],[-40,-31,-22],[-60,-26,-18]],0.7,PM(0x1E6FD9,{r:.4}),false,60),'cooling'));
  E.add(tag(tube([[100,-20,20],[80,-28,24],[40,-31,26]],0.7,PM(0xD8442E,{r:.4}),false,30),'cooling'))}
 for(const s of [1,-1]){const ring=new THREE.Mesh(new THREE.TorusGeometry(10,0.9,10,48),PM(0x34D058,{e:0x34D058,ei:1}));place(E,'regen',ring,AXLES[1],WCY,s*(TRACK-6.5))}
}
