/* ------------------------------------------------------------------ */
/* Small motor boat with an outboard, centre console and the kit the   */
/* rules ask for. Stern at x = -96, stem at x = 108; hull = the body.   */
/* ------------------------------------------------------------------ */
function boatStation(x){const t=Math.min(1,Math.max(0,(x+96)/204)),bow=Math.min(1,Math.max(0,(t-0.55)/0.45));
 const beam=34*(1-bow*bow*0.97);return{beam,chineZ:beam*0.8,chineY:-22+16*bow*bow,keel:-30+22*bow*bow,sheer:4+8*bow*bow}}
/** Point on one side of the hull at station x; s runs keel (0) → chine (0.45) → gunwale (1). */
function hullPoint(x,s,side){const st=boatStation(x);let y,z;
 if(s<0.45){const k=s/0.45;y=st.keel+(st.chineY-st.keel)*k;z=st.chineZ*k}
 else{const k=(s-0.45)/0.55;y=st.chineY+(st.sheer-st.chineY)*Math.pow(k,0.9);z=st.chineZ+(st.beam-st.chineZ)*Math.sin(k*Math.PI/2)}
 return V(x,y,side*z)}
function buildBoat(){
 const body=new THREE.Group(),parts=new THREE.Group();
 const paint=PM(0xF1F4F8,{r:.3,cc:.8});
 // hull skin with vertex colours: antifouling bottom, white topsides, blue stripe at the sheer
 {const NX=64,NS=24,pos=[],colA=[],idx=[];const c=new THREE.Color();
  for(const side of [1,-1])for(let i=0;i<=NX;i++){const x=-96+204*Math.pow(i/NX,1);for(let j=0;j<=NS;j++){const s=j/NS;const p=hullPoint(x,s,side);pos.push(p.x,p.y,p.z);
   c.setHex(s<0.38?0x2F4C6E:s>0.84&&s<0.94?0x2F86B8:0xFFFFFF);colA.push(c.r,c.g,c.b)}}
  const row=NS+1,half=(NX+1)*row;
  for(let sd=0;sd<2;sd++)for(let i=0;i<NX;i++)for(let j=0;j<NS;j++){const a=sd*half+i*row+j,b=a+row;sd?idx.push(a,a+1,b,b,a+1,b+1):idx.push(a,b,a+1,b,b+1,a+1)}
  const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setAttribute('color',new THREE.Float32BufferAttribute(colA,3));g.setIndex(idx);g.computeVertexNormals();
  paint.vertexColors=true;paint.side=THREE.DoubleSide;const hull=new THREE.Mesh(g,paint);body.add(hull)}
 // rub rails along the sheer, foredeck and cockpit floor
 for(const side of [1,-1]){const pts=[];for(let i=0;i<=30;i++){const x=-96+204*i/30;pts.push(hullPoint(x,1,side).add(V(0,0.6,0)))}body.add(tube(pts,1.1,PM(0x2B2F35,{r:.5}),false,120))}
 {const pts=[];for(let i=0;i<=16;i++){const x=60+48*i/16;pts.push(hullPoint(x,1,1))}const sh=new THREE.Shape();pts.forEach((p,i)=>i?sh.lineTo(p.x,p.z):sh.moveTo(p.x,p.z));pts.slice().reverse().forEach(p=>sh.lineTo(p.x,-p.z));
  const deck=new THREE.Mesh(new THREE.ShapeGeometry(sh,24),PM(0xE6EBF0,{r:.5,ds:true}));deck.rotation.x=Math.PI/2;deck.position.y=boatStation(60).sheer+2.6;body.add(deck)}
 body.add(at(rb(140,1.6,52,0.6,PM(0xC9D3DD,{r:.7})),-26,-15,0));
 body.add(at(rb(16,4,50,1.4,PM(0xDDE3EA,{r:.6})),-58,-6,0));
 // transom: the flat stern plate that carries the motor
 {const sh=new THREE.Shape();const ss=[];for(let j=0;j<=12;j++)ss.push(hullPoint(-96,j/12,1));ss.forEach((p,i)=>i?sh.lineTo(p.z,p.y):sh.moveTo(p.z,p.y));ss.slice().reverse().forEach(p=>sh.lineTo(-p.z,p.y));
  const tr=new THREE.Mesh(new THREE.ExtrudeGeometry(sh,{depth:3,bevelEnabled:false}),PM(0xE6EBF0,{r:.4}));tr.rotation.y=-Math.PI/2;place(parts,'transom',tr,-95,0,0)}
 // outboard: cowling, leg, plate; propeller below
 {const g=new THREE.Group();const cw=new THREE.Mesh(new THREE.CapsuleGeometry(8,10,8,20),PM(0x1C1E22,{r:.3,cc:.8}));cw.scale.set(1.2,1,0.95);cw.position.set(0,18,0);g.add(cw);
  g.add(at(rb(10,6,12,2,PM(0x2B2F35,{r:.4})),2,6,0));g.add(at(rb(6,34,5,2,PM(0x2B2F35,{r:.35})),1,-14,0));g.add(at(rb(16,1.4,12,0.6,PM(0x3A3F46,{m:.5})),0,-28,0));
  g.add(at(rb(3,8,3,1,MAT.steel()),6,6,0));place(parts,'outboard',g,-106,0,0)}
 {const g=new THREE.Group();g.add(zAxis(cyl(2.4,7,MAT.steel(),20)).rotateZ(Math.PI/2));for(let i=0;i<3;i++){const b=new THREE.Mesh(new THREE.SphereGeometry(1,16,8),PM(0x9AA3AD,{m:1,r:.25}));b.scale.set(1.2,7,3.4);b.position.set(-3,Math.cos(i*2.09)*6,Math.sin(i*2.09)*6);b.rotation.x=i*2.09;g.add(b)}
  place(parts,'propeller',g,-108,-34,0)}
 // centre console with screen, wheel and throttle
 {const g=new THREE.Group();g.add(at(rb(20,24,22,3,PM(0xF4F6F8,{r:.35,cc:.5})),0,0,0));g.add(at(rb(2,10,18,1,PM(0x9FC7E0,{r:.05,op:.6,ds:true})),9,16,0).rotateZ(0));
  const wh=new THREE.Mesh(new THREE.TorusGeometry(4.4,0.6,10,32),PM(0x15161A,{r:.5}));wh.position.set(6,12,0);wh.rotation.y=Math.PI/2;wh.rotation.x=0.5;g.add(wh);
  g.add(at(rb(6,4,10,1,PM(0x101215,{r:.5})),4,10.5,-6));place(parts,'console',g,6,-2,-8)}
 place(parts,'throttle',grp(at(rb(4,6,3,1,PM(0x2B2F35)),0,0,0),rod([0,2,0],[3,9,0],0.6,MAT.chrome()),at(new THREE.Mesh(new THREE.SphereGeometry(1.2,12,8),PM(0x15161A)),3,9.4,0)),4,10,4);
 place(parts,'killcord',grp(at(new THREE.Mesh(new THREE.TorusGeometry(1.2,0.35,8,16),PM(0xD8442E)),0,0,0),tube([[0,-1,0],[-1,-3,1],[1,-5,2],[-1,-7,3]],0.3,PM(0xD8442E),false,30)),2,14,-1);
 place(parts,'boatHorn',grp(at(lathe([[0,0],[1,0],[2.6,4],[0,4]],MAT.chrome(),24),0,0,0)).rotateZ(-Math.PI/2),12,13,-16);
 place(parts,'fueltank',rb(30,8,30,2,PM(0xC8262C,{r:.45})),-44,-20,0);
 place(parts,'boatBattery',grp(rb(12,10,9,1,PM(0x1C1E22,{r:.5})),at(cyl(0.9,1.5,PM(0xD8442E)),3,5.6,2),at(cyl(0.9,1.5,MAT.dark()),-3,5.6,2)),-78,-10,18);
 place(parts,'bilge',zAxis(cyl(2.4,8,PM(0x2B2F35,{r:.5}),20)),-84,-24,0);
 for(const z of [12,-10]){const v=grp(at(rb(12,3,14,1.2,PM(0xF27A10,{r:.6})),0,0,0),at(rb(12.2,0.6,1.4,0.2,PM(0xE8E4D8)),0,1.6,-3),at(rb(12.2,0.6,1.4,0.2,PM(0xE8E4D8)),0,1.6,3));place(parts,'vests',v,-58,-11,z)}
 {const g=new THREE.Group();const m1=PM(0xF27A10,{r:.5}),m2=PM(0xF4F5F7,{r:.5});for(let i=0;i<8;i++){const a=new THREE.Mesh(new THREE.TorusGeometry(7,1.8,10,10,Math.PI/4),i%2?m2:m1);a.rotation.z=i*Math.PI/4;g.add(a)}
  place(parts,'lifebuoy',g,-34,-2,-31)}
 for(const [x,z,c] of [[103,2.4,0x2FB85A],[103,-2.4,0xD8442E]])place(parts,'navlights',rb(3,2.4,2,0.6,PM(c,{e:c,ei:.6})),x,boatStation(103).sheer+3,z);
 place(parts,'navlights',grp(rod([0,0,0],[0,24,0],0.6,MAT.chrome()),at(new THREE.Mesh(new THREE.SphereGeometry(1.8,16,10),PM(0xFFFFFF,{e:0xFFF8D0,ei:.6})),0,25,0)),-84,4,-26);
 {const g=new THREE.Group();const m=PM(0x8E959D,{m:1,r:.35});g.add(rod([0,0,0],[0,14,0],0.7,m));const arc=new THREE.Mesh(new THREE.TorusGeometry(6,0.7,8,24,Math.PI),m);arc.rotation.z=Math.PI;g.add(arc);
  g.add(at(new THREE.Mesh(new THREE.TorusGeometry(1.8,0.5,8,16),m),0,15.6,0));for(const s of [-1,1]){const f=new THREE.Mesh(new THREE.ConeGeometry(1.6,4,8),m);f.position.set(s*6,1,0);f.rotation.z=s*0.6;g.add(f)}
  g.rotation.x=-Math.PI/2;place(parts,'anchor',g,84,boatStation(84).sheer+3.4,0)}
 for(const z of [26,22]){const o=grp(rod([-30,0,0],[22,0,0],0.8,PM(0xC9A27A,{r:.6})),at(rb(14,0.8,5,0.4,PM(0xC9A27A,{r:.6})),26,0,0));place(parts,'paddles',o,-4,-10,z)}
 place(parts,'fireext',grp(cyl(2.4,13,PM(0xC8262C,{r:.3,cc:.8}),24),at(rb(3,2,1.6,0.4,PM(0x15161A)),0,7.4,0)),20,-6,-20);
 for(const s of [1,-1]){const p=hullPoint(66,0.78,s);const pl=rb(28,5,0.8,0.4,PM(0x15171B,{r:.5}));pl.position.set(66,p.y,p.z+s*0.8);pl.rotation.y=-s*Math.atan2(boatStation(70).beam-boatStation(62).beam,8);place(parts,'idnumber',pl,66,p.y,p.z+s*0.8)}
 return{group:body,parts,paint}}
