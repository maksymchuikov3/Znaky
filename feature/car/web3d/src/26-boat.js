/* ------------------------------------------------------------------ */
/* Small motor boat with an outboard, centre console and the kit the   */
/* rules ask for. Stern at x = -96, stem at x = 108; hull = the body.   */
/* ------------------------------------------------------------------ */
function boatStation(x){const t=Math.min(1,Math.max(0,(x+96)/204)),bow=Math.max(0,(t-0.36)/0.64),b2=Math.pow(bow,2.5);
 const beam=36*(0.93+0.07*Math.min(1,t/0.3))*Math.pow(Math.max(0,1-b2),0.72);
 return{beam,bow,chineZ:beam*(0.86-0.34*bow*bow),chineY:-17+15*Math.pow(bow,2.4),keel:-31+27*Math.pow(bow,3.6),sheer:9+3*t+6*bow*bow}}
/** Point on one side of the hull at station x; s runs keel (0) → chine (0.45) → gunwale (1). The stem is raked, the bow flares. */
function hullPoint(x,s,side){const st=boatStation(x);let y,z;
 if(s<=0.45){const k=s/0.45;y=st.keel+(st.chineY-st.keel)*k;z=st.chineZ*k}
 else{const k=(s-0.45)/0.55;y=st.chineY+(st.sheer-st.chineY)*k;z=st.chineZ+(st.beam-st.chineZ)*(Math.sin(k*Math.PI/2)*(1-st.bow)+Math.pow(k,1.5)*st.bow)}
 return V(x+14*Math.pow(st.bow,3)*Math.max(0,(y+8)/26),y,side*z)}
/** A strip between two edge curves, given as lists of points. */
function strip(a,b,mat){const pos=[],idx=[];a.forEach((p,i)=>pos.push(p.x,p.y,p.z,b[i].x,b[i].y,b[i].z));for(let i=0;i<a.length-1;i++){const k=i*2;idx.push(k,k+2,k+1,k+1,k+2,k+3)}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();return addStrip(g,mat)}
const addStrip=(g,mat)=>{const o=new THREE.Group();addSkin(o,g,mat);return o};
function buildBoat(){
 const body=new THREE.Group(),parts=new THREE.Group();
 const paint=skinPaint({ds:true}),bottom=skin(PM(0x3F5C92,{r:.35,cc:.6,ds:true})),inner=skin(PM(0xE9EDF3,{r:.6,ds:true})),deckM=skin(PM(0xF3F5F8,{r:.5,ds:true})),trimM=PM(0x2B2F35,{r:.5}),steel=MAT.chrome();
 const NX=56,X=i=>-96+204*i/NX,line=(s,side,n=NX)=>Array.from({length:n+1},(_,i)=>hullPoint(-96+204*i/n,s,side));
 // hull: bottom and topsides are separate skins, so the chine stays a crisp edge
 const sheet=(s0,s1,ns,mat)=>{for(const side of [1,-1]){const pos=[],idx=[],row=ns+1;for(let i=0;i<=NX;i++)for(let j=0;j<=ns;j++){const p=hullPoint(X(i),s0+(s1-s0)*j/ns+(j===0&&s0>.4?1e-6:0),side);pos.push(p.x,p.y,p.z)}
   for(let i=0;i<NX;i++)for(let j=0;j<ns;j++){const a=i*row+j,b=a+row;side<0?idx.push(a,a+1,b,b,a+1,b+1):idx.push(a,b,a+1,b,b+1,a+1)}
   const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();addSkin(body,g,mat)}};
 sheet(0,.45,4,bottom);sheet(.45,1,12,paint);
 for(const side of [1,-1]){body.add(tube(line(.45,side,30),.8,PM(0xF3F5F8,{r:.4}),false,64));
  body.add(tube(line(.82,side,30).map(p=>p.add(V(0,0,side*.1))),.75,PM(0xF3F5F8,{r:.4}),false,64));
  body.add(tube(line(1,side,30),1.35,trimM,false,64))}
 // gunwales, cockpit lining, floor; the foredeck closes the bow from x = 44
 const FD=44,rim=x=>Math.max(0,boatStation(x).beam-6),cock=Array.from({length:29},(_,i)=>-92+(FD+92)*i/28);
 const edge=side=>cock.map(x=>{const p=hullPoint(x,1,side);return V(p.x,p.y+.8,side*rim(x))}),floorE=side=>cock.map(x=>V(x,-14,side*Math.min(rim(x)-1.5,hullPoint(x,.5,1).z-1)));
 for(const side of [1,-1]){body.add(strip(cock.map(x=>hullPoint(x,1,side).add(V(0,.8,0))),edge(side),deckM));body.add(strip(edge(side),floorE(side),inner))}
 body.add(strip(floorE(1),floorE(-1),inner));
 {const n=20,m=10,pos=[],idx=[];for(let i=0;i<=n;i++){const x=FD+(108-FD)*i/n,p=hullPoint(x,1,1);for(let j=0;j<=m;j++){const c=j/m*2-1;pos.push(p.x,p.y+.8+3.2*(1-c*c)*Math.min(1,boatStation(x).beam/30),p.z*c)}}
  for(let i=0;i<n;i++)for(let j=0;j<m;j++){const a=i*(m+1)+j,b=a+m+1;idx.push(a,a+1,b,b,a+1,b+1)}
  const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();addSkin(body,g,deckM);
  const bulk=[-1,-.5,0,.5,1].map(c=>V(FD,boatStation(FD).sheer+.8+3.2*(1-c*c),c*rim(FD)));body.add(strip(bulk,bulk.map(p=>V(p.x,-14,p.z*.9)),inner))}
 // stainless bow rail
 for(const side of [1,-1]){const top=[50,64,78,92,103].map((x,i)=>{const p=hullPoint(x,1,side);return V(p.x-(i===4?3:0),p.y+(i?10:1.5),p.z*.9)});body.add(tube(top,.65,steel,false,40));
  for(const i of [1,2,3]){const x=[50,64,78,92][i],p=hullPoint(x,1,side);body.add(rod([p.x,p.y+.5,p.z*.9],top[i],.5,steel,10))}}
 {const a=hullPoint(103,1,1),b=V(a.x-3,a.y+10,a.z*.9);body.add(tube([b,V(b.x+4,b.y,0),V(b.x,b.y,-b.z)],.65,steel,false,16))}
 // stern bench and the helm seat, both with cushions
 const cushion=PM(0x7E8FB8,{r:.7});
 body.add(at(rb(17,9,50,2,PM(0xE3E8EF,{r:.6})),-62,-9.5,0));body.add(at(rb(17,3,50,1.4,cushion),-62,-3.6,0));
 body.add(at(rb(12,11,20,2,PM(0xE3E8EF,{r:.6})),-22,-8.5,-8));body.add(at(rb(13,3,21,1.4,cushion),-22,-1.8,-8));{const b=rb(3,12,21,1.4,cushion);b.rotation.z=.18;body.add(at(b,-28.5,6,-8))}
 // transom: the flat stern plate that carries the motor
 {const sh=new THREE.Shape();const ss=[];for(let j=0;j<=12;j++)ss.push(hullPoint(-96,j/12,1));ss.forEach((p,i)=>i?sh.lineTo(p.z,p.y):sh.moveTo(p.z,p.y));ss.slice().reverse().forEach((p,i)=>sh.lineTo(-p.z,p.y));
  const tr=new THREE.Mesh(new THREE.ExtrudeGeometry(sh,{depth:3,bevelEnabled:false}),PM(0xE6EBF0,{r:.4}));tr.rotation.y=-Math.PI/2;place(parts,'transom',tr,-94,0,0)}
 // outboard: cowling with a sloped crown, clamp, midsection, cavitation plate, gearcase with a skeg
 {const g=new THREE.Group(),dark=PM(0x39404C,{r:.35,cc:.6});
  g.add(at(volume(-12,13,[[-12,7],[-9,14],[0,18],[8,16.5],[13,8]],[[-12,0],[-6,-4],[8,-4],[13,0]],[[-12,4.5],[-7,8.4],[4,9],[13,5.5]],3,PM(0x4C5668,{r:.25,cc:1}),32,32),0,15,0));
  g.add(at(volume(-11.6,12.6,[[-11.6,2],[12.6,2]],[[-11.6,.4],[12.6,.4]],[[-11.6,5.2],[-7,8.9],[4,9.5],[12.6,6]],3,PM(0xF3F5F8,{r:.4}),20,24),0,15.4,0));
  g.add(at(volume(-9,10,[[-9,0],[10,0]],[[-9,-5],[10,-7]],[[-9,4.5],[0,7.4],[10,5]],3,dark,16,24),0,12,0));
  g.add(at(panel([[-6,9],[7,9],[5,-10],[4,-26],[-5,-26],[-4,-8]],3.4,dark,1.2),0,0,0));
  g.add(at(panel([[-13,0],[6,0],[8,0],[6,-1.4],[-13,-1.4]],7,dark,.4),0,-22,0));
  g.add(at(volume(-9,11,[[-9,2.2],[0,3],[7,2.4],[11,.3]],[[-9,-2.2],[0,-3],[7,-2.4],[11,-.3]],[[-9,2.2],[0,3],[7,2.4],[11,.3]],2,dark,20,20),0,-30,0));
  g.add(at(panel([[-4,-31],[5,-31],[-2,-38],[-6,-38]],.8,dark,.3),0,0,0));
  g.add(at(rb(8,14,13,2,MAT.cast()),9.5,4,0));place(parts,'outboard',g,-108,0,0)}
 {const g=new THREE.Group(),hub=cyl(2,6,MAT.steel(),20,1.4);hub.rotation.z=Math.PI/2;g.add(hub);
  for(let i=0;i<3;i++){const b=new THREE.Mesh(new THREE.SphereGeometry(1,18,12),PM(0xAEB6C0,{m:1,r:.25}));b.scale.set(.6,4.4,3.1);b.position.y=4.8;b.rotation.y=.55;const w=new THREE.Group();w.add(b);w.rotation.x=i*Math.PI*2/3;g.add(w)}
  place(parts,'propeller',g,-120,-30,0)}
 // centre console with screen, wheel and throttle
 {const g=new THREE.Group(),shell=PM(0xF4F6F8,{r:.35,cc:.5});g.add(panel([[-9,-14],[-10,8],[-4,14],[7,12],[12,-14]],22,shell,1.6));
  const ws=panel([[2,0],[-1,13],[0,13.4],[4,0]],19,PM(0x9FC0E6,{r:.05,op:.5,cc:1,ds:true}),.4);g.add(at(ws,4,12.5,0));g.add(tube([[6.5,13,-10.4],[3.6,25.6,-9.8],[3.6,25.6,9.8],[6.5,13,10.4]],.55,MAT.chrome(),false,40));
  const wh=new THREE.Group();wh.add(new THREE.Mesh(new THREE.TorusGeometry(5.4,0.7,10,36),PM(0x23262C,{r:.5})));for(let i=0;i<3;i++){const a=i*2.09+Math.PI/2;wh.add(rod([0,0,0],[Math.cos(a)*5,Math.sin(a)*5,0],.5,MAT.steel(),8))}
  wh.rotation.order='ZYX';wh.rotation.y=Math.PI/2;wh.rotation.z=-.35;g.add(at(wh,-13,8,-2));g.add(rod([-13,8,-2],[-8,6,-2],1,MAT.steel(),10));
  const sc=rb(1,5,9,.4,PM(0x1C2736,{r:.2,e:0x274B80,ei:.6}));sc.rotation.z=-.75;g.add(at(sc,-7.6,13,2));place(parts,'console',g,6,0,-8)}
 place(parts,'throttle',grp(at(rb(4,6,3,1,PM(0x2B2F35)),0,0,0),rod([0,2,0],[3,9,0],0.6,MAT.chrome()),at(new THREE.Mesh(new THREE.SphereGeometry(1.2,12,8),PM(0x15161A)),3,9.4,0)),-3,13,1);
 place(parts,'killcord',grp(at(new THREE.Mesh(new THREE.TorusGeometry(1.2,0.35,8,16),PM(0xD8442E)),0,0,0),tube([[0,-1,0],[-1,-3,1],[1,-5,2],[-1,-7,3]],0.3,PM(0xD8442E),false,30)),-5.5,9,-15);
 place(parts,'boatHorn',grp(at(lathe([[0,0],[1,0],[2.6,4],[0,4]],MAT.chrome(),24),0,0,0)).rotateZ(-Math.PI/2),16,16,-13);
 place(parts,'fueltank',rb(32,7,30,2.4,PM(0xC8262C,{r:.45})),-34,-20,0);
 place(parts,'boatBattery',grp(rb(12,10,9,1,PM(0x1C1E22,{r:.5})),at(cyl(0.9,1.5,PM(0xD8442E)),3,5.6,2),at(cyl(0.9,1.5,MAT.dark()),-3,5.6,2)),-82,-8,20);
 place(parts,'bilge',zAxis(cyl(2.4,8,PM(0x2B2F35,{r:.5}),20)),-84,-24,0);
 for(const z of [12,-10]){const v=grp(at(rb(12,3,14,1.2,PM(0xF27A10,{r:.6})),0,0,0),at(rb(12.2,0.6,1.4,0.2,PM(0xE8E4D8)),0,1.6,-3),at(rb(12.2,0.6,1.4,0.2,PM(0xE8E4D8)),0,1.6,3));place(parts,'vests',v,-62,-.4,z)}
 {const g=new THREE.Group();const m1=PM(0xF27A10,{r:.5}),m2=PM(0xF4F5F7,{r:.5});for(let i=0;i<8;i++){const a=new THREE.Mesh(new THREE.TorusGeometry(7,1.8,10,10,Math.PI/4),i%2?m2:m1);a.rotation.z=i*Math.PI/4;g.add(a)}
  g.rotation.x=.05;place(parts,'lifebuoy',g,-44,1,27)}
 for(const [x,z,c] of [[100,3.4,0x2FB85A],[100,-3.4,0xD8442E]])place(parts,'navlights',rb(3,2.4,2,0.6,PM(c,{e:c,ei:.6})),x+8,boatStation(100).sheer+4,z);
 place(parts,'navlights',grp(rod([0,0,0],[0,24,0],0.6,MAT.chrome()),at(new THREE.Mesh(new THREE.SphereGeometry(1.8,16,10),PM(0xFFFFFF,{e:0xFFF8D0,ei:.6})),0,25,0)),-88,11,-29);
 {const g=new THREE.Group();const m=PM(0x8E959D,{m:1,r:.35});g.add(rod([0,0,0],[0,14,0],0.7,m));const arc=new THREE.Mesh(new THREE.TorusGeometry(6,0.7,8,24,Math.PI),m);arc.rotation.z=Math.PI;g.add(arc);
  g.add(at(new THREE.Mesh(new THREE.TorusGeometry(1.8,0.5,8,16),m),0,15.6,0));for(const s of [-1,1]){const f=new THREE.Mesh(new THREE.ConeGeometry(1.6,4,8),m);f.position.set(s*6,1,0);f.rotation.z=s*0.6;g.add(f)}
  g.rotation.x=-Math.PI/2;place(parts,'anchor',g,78,boatStation(78).sheer+4.6,0)}
 for(const z of [26,22]){const o=grp(rod([-30,0,0],[22,0,0],0.8,PM(0xC9A27A,{r:.6})),at(rb(14,0.8,5,0.4,PM(0xC9A27A,{r:.6})),26,0,0));place(parts,'paddles',o,4,-12,z)}
 place(parts,'fireext',grp(cyl(2.4,13,PM(0xC8262C,{r:.3,cc:.8}),24),at(rb(3,2,1.6,0.4,PM(0x15161A)),0,7.4,0)),26,-7,-22);
 // hull number painted on both bows
 {const tex=canvasTex(512,96,(c,w,h)=>{c.clearRect(0,0,w,h);c.fillStyle='#26304A';c.font='bold 84px Arial';c.textAlign='center';c.fillText('AA 0000',w/2,78)});
  for(const s of [1,-1]){const a=hullPoint(48,.72,s),b=hullPoint(74,.72,s),up=hullPoint(61,.8,s).sub(hullPoint(61,.62,s)).normalize(),along=b.clone().sub(a).normalize().multiplyScalar(s),n=along.clone().cross(up).normalize();
   const pl=new THREE.Mesh(new THREE.PlaneGeometry(27,5.1),PM(0xffffff,{r:.6,map:tex,op:1}));pl.quaternion.setFromRotationMatrix(new THREE.Matrix4().makeBasis(along,n.clone().cross(along),n));pl.renderOrder=3;
   const p=hullPoint(61,.71,s).addScaledVector(n,.9);place(parts,'idnumber',pl,p.x,p.y,p.z)}}
 for(const m of [trimM,steel,cushion])m.userData.show=.95;
 body.traverse(o=>{const u=o.isMesh&&o.material.userData;if(u&&u.show==null&&!u.skin&&!o.userData.depth)u.show=.85});
 return{group:body,parts,paint}}
