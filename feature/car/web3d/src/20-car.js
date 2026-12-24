/* ------------------------------------------------------------------ */
/* The car: lofted body sections, glass house, real wheels              */
/* Units ≈ 2 cm. Length 4.4 m, width 1.8 m, height 1.45 m, wheelbase 2.66 m */
/* ------------------------------------------------------------------ */
const WR=16.8,WCY=GROUND+WR,AXLES=[67,-66],TRACK=38.5,RA=20.6,XF=108,XR=-110;
function fnX(pts){const c=new THREE.CatmullRomCurve3(pts.map(p=>V(p[0],p[1],0)),false,'centripetal');const s=c.getPoints(800).sort((a,b)=>a.x-b.x);
 return x=>{if(x<=s[0].x)return s[0].y;if(x>=s[s.length-1].x)return s[s.length-1].y;let lo=0,hi=s.length-1;while(hi-lo>1){const m=(lo+hi)>>1;if(s[m].x<=x)lo=m;else hi=m}const a=s[lo],b=s[hi];return a.y+(b.y-a.y)*((x-a.x)/((b.x-a.x)||1))}}
const HW=fnX([[108,30],[104,38.5],[96,42.6],[80,44.4],[40,45],[-40,45],[-88,44.6],[-102,42],[-110,35]]);
const YB=fnX([[108,-24],[101,-30.5],[90,-33.5],[60,-35],[-80,-35],[-98,-32.5],[-110,-24]]);
const YT=fnX([[108,-8],[105,-3.2],[100,-0.6],[94,1.0],[70,4.0],[42,6.4],[0,7.6],[-60,9.2],[-90,9.4],[-104,7.4],[-110,2.5]]);
const ROOF=fnX([[43,4.2],[42,5.4],[34,10.5],[22,19],[10,25.8],[0,28.4],[-20,29.6],[-45,29.3],[-62,27.6],[-78,22.4],[-92,14.6],[-101,9.4]]);
const endK=x=>{const df=Math.max(0,x-(XF-7))/7,dr=Math.max(0,(XR+7)-x)/7,d=Math.min(1,Math.max(df,dr));return Math.sqrt(1-d*d)};
const sgnPow=(v,e)=>Math.sign(v)*Math.pow(Math.abs(v),e);

function bodyPoint(x,v,out){
 const k=0.16+0.84*endK(x);let hw=HW(x)*k;const yb=YB(x),yt=YT(x);const yc=(yb+yt)/2,hh=(yt-yb)/2*k;
 const c=Math.cos(v),s=Math.sin(v);const cz=sgnPow(c,2/4.2);const cy=s<0?-Math.pow(-s,2/7):Math.pow(s,2/4.4);
 let z=hw*cz*(1-0.07*(cy+1)/2)*(1+0.018*(1-cy*cy));let y=yc+hh*cy;
 for(const wx of AXLES){const dx=x-wx;if(Math.abs(dx)<RA&&Math.abs(z)>HW(x)*0.52){const ya=WCY+Math.sqrt(RA*RA-dx*dx);if(y<ya)y=ya}}
 return out.set(x,y,z)}
function loft(nx,nv,xa,xb,fn,{closeV=true,caps=false,cosSpacing=true}={}){
 const pos=[],idx=[],p=V(0,0,0);const cols=closeV?nv:nv+1;
 for(let i=0;i<=nx;i++){const u=i/nx;const x=xa+(xb-xa)*(cosSpacing?0.5-0.5*Math.cos(Math.PI*u):u);
  for(let j=0;j<cols;j++){fn(x,j/nv,p);pos.push(p.x,p.y,p.z)}}
 for(let i=0;i<nx;i++)for(let j=0;j<(closeV?nv:nv);j++){const a=i*cols+j,b=i*cols+(j+1)%cols,c=(i+1)*cols+j,d=(i+1)*cols+(j+1)%cols;idx.push(a,c,b,b,c,d)}
 if(caps){for(const [i,sgn] of [[0,1],[nx,-1]]){let cx=0,cy=0,cz=0;for(let j=0;j<cols;j++){cx+=pos[(i*cols+j)*3];cy+=pos[(i*cols+j)*3+1];cz+=pos[(i*cols+j)*3+2]}
  const ci=pos.length/3;pos.push(cx/cols,cy/cols,cz/cols);for(let j=0;j<cols;j++){const a=i*cols+j,b=i*cols+(j+1)%cols;sgn>0?idx.push(ci,a,b):idx.push(ci,b,a)}}}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();return g}

const _bp=V(0,0,0);
/** Body half-width at height y for station x (the side surface, ignoring wheel arches). */
function bodyHalfWidth(x,y){let lo=0,hi=Math.PI/2;for(let i=0;i<26;i++){const m=(lo+hi)/2;bodyPoint(x,m,_bp);if(_bp.y<y)lo=m;else hi=m}bodyPoint(x,lo,_bp);return Math.abs(_bp.z)}
const BELT=x=>YT(x)-2.6;
const _ghw=new Map();const ghWidth=x=>{const k=Math.round(x*4);if(!_ghw.has(k))_ghw.set(k,bodyHalfWidth(x,BELT(x))-0.15);return _ghw.get(k)};
const ghPoint=(x,t,out,grow=0)=>{const v=Math.PI*t,c=Math.cos(v),s=Math.sin(v);const cz=sgnPow(c,2/3.4),cy=Math.pow(Math.abs(s),2/3.4);
 const belt=BELT(x),hwB=ghWidth(x),hwT=Math.min(hwB,HW(x)*0.70);return out.set(x,belt+(ROOF(x)-belt)*cy+grow,cz*(hwB+(hwT-hwB)*cy)*(1+grow*0.02))};

const _rc=new THREE.Raycaster();
// The loft index buffer is ordered by longitudinal rings. For a side or
// overhead probe only the two adjacent spans can contain the intersection.
function hit(mesh,o,d){
 const geo=mesh.geometry, ring=geo.userData.ringSize;
 if(ring && !d.x){
  const pos=geo.attributes.position;
  let lo=0,hi=geo.userData.spans;
  while(hi-lo>1){const mid=(lo+hi)>>1;if(pos.getX(mid*ring)<o.x)lo=mid;else hi=mid}
  geo.setDrawRange(Math.max(0,lo-1)*ring*6,3*ring*6);
 }
 try{return surfaceHit(mesh,o,d)}finally{if(ring&&!d.x)geo.setDrawRange(0,Infinity)}
}
function surfaceHit(mesh,o,d){_rc.set(o,d.clone().normalize());const h=_rc.intersectObject(mesh,false)[0];if(!h)return null;const n=h.face.normal.clone();if(n.dot(d)>0)n.negate();return{p:h.point.clone(),n}}
const onSide=(m,x,y,side)=>hit(m,V(x,y,side*200),V(0,0,-side));
const onEnd=(m,y,z,end)=>hit(m,V(end*300,y,z),V(-end,0,0));
const onTop=(m,x,z)=>hit(m,V(x,200,z),V(0,-1,0));
function surfLine(hits,r,mat,lift=0.15,seg=64){const pts=hits.filter(Boolean).map(h=>h.p.clone().addScaledVector(h.n,lift));return pts.length>1?tube(pts,r,mat,false,seg):new THREE.Group()}
function onSurface(obj,h,lift=0){obj.position.copy(h.p).addScaledVector(h.n,lift);obj.quaternion.setFromUnitVectors(V(0,0,1),h.n);return obj}

/** A road wheel: 215/55 R17 tyre with tread, ten-spoke alloy, ventilated disc and caliper. Axis = local z, outer face at +z. */
function realWheel({caliper=0xC8262C,spokeColor=null}={}){
 const g=new THREE.Group(),spin=new THREE.Group();g.add(spin);g.userData.spin=spin;
 const axis=new THREE.Group();axis.rotation.x=-Math.PI/2;g.scale.setScalar(1.04);spin.add(axis);// lathe axis (y) → z… flipped so outer face is +z
 const tyreP=[[10.9,4.6],[12.5,5.25],[14.4,5.45],[15.8,5.1],[16.5,4.4],[16.75,3.6],[16.8,3.0],[16.2,2.9],[16.2,2.3],[16.8,2.2],[16.8,0.6],[16.2,0.5],[16.2,-0.5],[16.8,-0.6],[16.8,-2.2],[16.2,-2.3],[16.2,-2.9],[16.8,-3.0],[16.75,-3.6],[16.5,-4.4],[15.8,-5.1],[14.4,-5.45],[12.5,-5.25],[10.9,-4.6],[10.9,4.6]];
 const tyre=lathe(tyreP,PM(0x1A1C1F,{r:.86,ds:true}),96);axis.add(tyre);
 // Tread blocks: sipes across each rib.
 const sipe=new THREE.InstancedMesh(new THREE.BoxGeometry(0.32,0.5,1.25),PM(0x0C0D0F,{r:.95}),96*4);let n=0;const m4=new THREE.Matrix4(),q=new THREE.Quaternion();
 for(let i=0;i<96;i++){const a=i/96*Math.PI*2+(i%2)*0.02;for(const ay of [-3.9,-1.4,1.4,3.9]){q.setFromAxisAngle(V(0,1,0),-a);m4.compose(V(Math.cos(a)*16.7,ay,Math.sin(a)*16.7),q,V(1,1,1));sipe.setMatrixAt(n++,m4)}}
 axis.add(sipe);
 const alu=spokeColor?PM(spokeColor,{m:.9,r:.3,cc:.6}):PM(0xD3D7DC,{m:1,r:.22,cc:.5});
 const barrel=lathe([[10.7,-4.6],[10.95,-4.1],[10.1,-3.7],[9.7,-2.2],[9.7,2.4],[10.3,3.5],[10.95,3.95],[10.75,4.6],[10.1,4.7]],PM(0xB8BEC5,{m:1,r:.3,ds:true}),72);
 axis.add(barrel);
 const spokeShape=new THREE.Shape();spokeShape.moveTo(2.6,-0.85);spokeShape.lineTo(10.0,-0.62);spokeShape.quadraticCurveTo(10.25,0,10.0,0.62);spokeShape.lineTo(2.6,0.85);spokeShape.closePath();
 const sg=new THREE.ExtrudeGeometry(spokeShape,{depth:1.1,bevelEnabled:true,bevelThickness:0.35,bevelSize:0.3,bevelSegments:3,curveSegments:6});
 sg.rotateX(Math.PI/2);{const p=sg.attributes.position;for(let i=0;i<p.count;i++){const r=Math.hypot(p.getX(i),p.getZ(i));p.setY(i,p.getY(i)-4.1+(r-2.6)*0.2)}sg.computeVertexNormals()}
 for(let i=0;i<5;i++)for(const o of [-0.17,0.17]){const s=new THREE.Mesh(sg,alu);s.rotation.y=i/5*Math.PI*2+o;axis.add(s)}
 const hub=cyl(3.3,1.6,alu,40);hub.position.y=-3.6;axis.add(hub);
 const cap=cyl(1.7,0.6,MAT.gloss(),32);cap.position.y=-4.45;axis.add(cap);
 const capRing=new THREE.Mesh(new THREE.TorusGeometry(1.75,0.14,8,40),MAT.chrome());capRing.rotation.x=Math.PI/2;capRing.position.y=-4.6;axis.add(capRing);
 for(let i=0;i<5;i++){const a=i/5*Math.PI*2+0.31;const nut=cyl(0.42,0.9,MAT.chrome(),6);nut.position.set(Math.cos(a)*2.45,-4.5,Math.sin(a)*2.45);axis.add(nut)}
 // Ventilated, drilled disc.
 const discTex=canvasTex(256,256,(c,w)=>{c.fillStyle='#9aa1a9';c.fillRect(0,0,w,w);for(let r=0;r<3;r++)for(let i=0;i<24;i++){const a=i/24*Math.PI*2+r*0.12;const rr=(0.62+r*0.11)*w/2;c.fillStyle='#2b2f34';c.beginPath();c.arc(w/2+Math.cos(a)*rr,w/2+Math.sin(a)*rr,3.4,0,7);c.fill()}
  const gr=c.createRadialGradient(w/2,w/2,w*0.2,w/2,w/2,w/2);gr.addColorStop(0,'rgba(60,64,70,.9)');gr.addColorStop(.46,'rgba(60,64,70,.9)');gr.addColorStop(.48,'rgba(0,0,0,0)');c.fillStyle=gr;c.fillRect(0,0,w,w)});
 const disc=new THREE.Mesh(new THREE.CylinderGeometry(9.1,9.1,1.6,64),[PM(0x6E757D,{m:1,r:.5}),PM(0xffffff,{m:1,r:.42,map:discTex}),PM(0xffffff,{m:1,r:.42,map:discTex})]);disc.position.y=0.6;axis.add(disc);
 const hat=cyl(4.6,2.6,MAT.dark(),36);hat.position.y=-0.9;axis.add(hat);
 // Caliper sits still at the back of the disc.
 const cal=new THREE.Group();const body=rb(4.2,7.4,4.6,1.2,PM(caliper,{r:.35,cc:1}));cal.add(body);
 const br=cyl(0.5,4.8,MAT.steel(),10);br.rotation.x=Math.PI/2;br.position.set(1.2,2.6,0);cal.add(br);
 const ca=Math.PI*0.78;cal.position.set(Math.cos(ca)*7.6,Math.sin(ca)*7.6,-0.2);cal.rotation.z=ca-Math.PI/2;g.add(cal);
 return g}

/** The whole car shell. [ev] switches to the electric version (closed grille, charge flap, no tailpipe). */
function buildCar(ev){
 const g=new THREE.Group();const paintColor=ev?0xE9ECEF:0x2E5C9E;
 const paint=MATP(ev?0xEDEFF2:0x2B5797);const black=MAT.gloss(),matte=MAT.matte(),chrome=MAT.chrome(),glass=MAT.glass();
 const shellMats=[paint,black,matte,chrome,glass];const refs={lights:[],mirrors:[]};const L=o=>{refs.lights.push(o);return o};
 const bodyGeo=loft(100,72,XR,XF,(x,u,p)=>bodyPoint(x,u*Math.PI*2,p),{caps:true});
 Object.assign(bodyGeo.userData,{ringSize:72,spans:100});
 {const p=bodyGeo.attributes.position,col=new Float32Array(p.count*3);for(let i=0;i<p.count;i++){const x=p.getX(i),y=p.getY(i),z=p.getZ(i);let k=1;
   if(x<40&&x>-100&&y>BELT(x)-0.4&&Math.abs(z)<ghWidth(x)-0.6)k=0.06;col[i*3]=col[i*3+1]=col[i*3+2]=k}bodyGeo.setAttribute('color',new THREE.BufferAttribute(col,3))}
 paint.vertexColors=true;
 const bodyMesh=new THREE.Mesh(bodyGeo,paint);g.add(bodyMesh);bodyMesh.updateMatrixWorld();
 const gh=new THREE.Mesh(loft(80,40,-101,41.5,(x,u,p)=>ghPoint(x,u,p),{closeV:false,cosSpacing:false}),glass);g.add(gh);
 const ev2=ev?black:paint;
 // Window frames: roof rails + A/C pillars along the glass edge, B-pillars, waist chrome.
 for(const t of [0.17,0.83]){const pts=[];for(let x=41;x>=-101;x-=2)pts.push(ghPoint(x,t,V(),0.35));g.add(tube(pts,0.95,black,false,160))}
 for(const t of [0.01,0.99]){const pts=[];for(let x=39;x>=-99;x-=2)pts.push(ghPoint(x,t,V(),0.25));g.add(tube(pts,0.32,chrome,false,160))}
 for(const t of [0.03,0.97]){const a=ghPoint(-23,t,V(),0.3),b=ghPoint(-21,t<0.5?0.17:0.83,V(),0.3);g.add(tube([a,b],1.25,black,false,8))}
 // Panel seams: bonnet, doors, tailgate.
 const seam=PM(0x05070A,{r:.6});
 for(const side of [1,-1]){
  const ln=(pts)=>g.add(surfLine(pts.map(([x,y])=>onSide(bodyMesh,x,y,side)),0.2,seam,0.02));
  ln([[38,5.4],[37,-6],[36.5,-20],[37,-31]]);
  ln([[-22,7.2],[-22.5,-10],[-22.5,-31]]);
  const rr=[];for(let a=90;a>=18;a-=6){const r=RA+2.2;rr.push([-66+Math.cos(a*Math.PI/180)*r,WCY+Math.sin(a*Math.PI/180)*r])}
  ln([[-62,8.6],[-64,2],...rr,[-42,-31]]);
  {const bp=[];for(let x=96;x>=42;x-=1.5)bp.push(onTop(bodyMesh,x,side*(33.5-Math.max(0,x-86)*0.9)));g.add(surfLine(bp,0.18,seam,0.06,120))}
  // Flush door handles.
  for(const x of [16,-40]){const h=onSide(bodyMesh,x,1.5,side);if(h){const hd=rb(7,1.4,0.7,0.35,chrome);onSurface(hd,h,0.25);g.add(hd)}}
  // Mirrors on the door, ahead of the window.
  {const h=onSide(bodyMesh,31,8.6,side);if(h){const mg=new THREE.Group();const shell=new THREE.Mesh(new THREE.SphereGeometry(1,32,20),paint);shell.scale.set(4.2,3.1,6.4);shell.position.set(0,3.4,side*4.2);mg.add(shell);
   const glassM=new THREE.Mesh(new THREE.CircleGeometry(1,32),PM(0x8fa3b8,{m:1,r:.05}));glassM.scale.set(2.9,5.6,1);glassM.rotation.y=-Math.PI/2;glassM.position.set(-3.95,3.4,side*4.2);mg.add(glassM);
   const sig=tube([[1.2,1.2,side*1.2],[2.6,1.0,side*5],[1.6,1.6,side*9.6]],0.35,PM(0xFFB020,{e:0xFF9A00,ei:.6}),false,16);mg.add(sig);
   const arm=rb(3.4,1.1,3.2,0.45,black);arm.position.set(-0.6,1.2,side*1.2);mg.add(arm);mg.position.copy(h.p);g.add(mg);refs.mirrors.push(mg)}}
  // Wheel-arch trims and dark wheel wells.
  for(const wx of AXLES){const z=side*HW(wx)*0.985;const tr=new THREE.Mesh(new THREE.TorusGeometry(RA+0.9,1.6,10,48,Math.PI),matte);tr.position.set(wx,WCY,z);tr.scale.z=0.9;g.add(tr);
   const well=new THREE.Mesh(new THREE.CylinderGeometry(RA,RA,26,40,1,true,-Math.PI/2,Math.PI),PM(0x0B0C0E,{r:.95,ds:true}));well.rotation.x=Math.PI/2;well.position.set(wx,WCY,side*(HW(wx)-13));g.add(well)}
  // Side sill in black.
  g.add(surfLine([46,30,10,-10,-30,-46].map(x=>onSide(bodyMesh,x,-31.5,side)),1.5,matte,0.4));
 }
 // Front: headlight units (dark glass housing, LED strip, two projector lenses) following the corner.
 const lensM=PM(0xEAF2FF,{m:1,r:.04}),ledM=PM(0xF4F9FF,{e:0xE6F0FF,ei:2.4}),houseM=PM(0x0C1117,{r:.04,cc:1});
 for(const side of [1,-1]){
  const pts=[];for(let z=12;z<=37;z+=1)pts.push(onEnd(bodyMesh,-0.8+0.05*(z-12),side*z,1));
  const ok=pts.filter(Boolean);
  // Housing: a band of short dark slabs that follow the surface.
  g.add(L(surfLine(ok,2.3,houseM,-1.2,80)));
  g.add(L(surfLine(ok.map(h=>({p:h.p.clone().add(V(0,1.35,0)),n:h.n})),0.42,ledM,0.75)));
  for(const z of [21,28]){const h=onEnd(bodyMesh,-1.0,side*z,1);if(h){const l=new THREE.Mesh(new THREE.SphereGeometry(1.25,24,16),lensM);onSurface(l,h,0.35);l.scale.z=0.5;g.add(L(l));
   const ring=new THREE.Mesh(new THREE.TorusGeometry(1.35,0.22,8,24),MAT.chrome());onSurface(ring,h,0.55);g.add(L(ring))}}
 }
 g.add(surfLine([-34,-24,-12,0,12,24,34].map(z=>onEnd(bodyMesh,-29.6,z,1)),1.3,matte,0.4));
 if(!ev){const slats=[];for(const y of [-3.4,-5.2])g.add(surfLine([-13,-6,0,6,13].map(z=>onEnd(bodyMesh,y,z,1)),0.55,black,0.25))}
 else g.add(surfLine([-13,-6,0,6,13].map(z=>onEnd(bodyMesh,-4,z,1)),1.6,black,0.1));
 {// Lower intake: gloss-black honeycomb.
  const hex=new THREE.InstancedMesh(new THREE.CylinderGeometry(0.9,0.9,0.5,6),black,400),back=new THREE.InstancedMesh(new THREE.CylinderGeometry(1.25,1.25,0.3,6),matte,400);let k=0;const m4=new THREE.Matrix4(),q=new THREE.Quaternion();
  for(let row=0;row<4;row++)for(let col=-12;col<=12;col++){const z=col*2.1+(row%2)*1.05,y=-27.2+row*1.85;if(Math.abs(z)>25-row*0.6)continue;const h=onEnd(bodyMesh,y,z,1);if(!h)continue;
   q.setFromUnitVectors(V(0,1,0),h.n);m4.compose(h.p.clone().addScaledVector(h.n,0.2),q,V(1,1,1));back.setMatrixAt(k,m4);m4.compose(h.p.clone().addScaledVector(h.n,0.45),q,V(ev?0.6:1,1,ev?0.6:1));hex.setMatrixAt(k,m4);k++}
  hex.count=back.count=k;g.add(back,hex)}
 // Number plates: white with the blue UA band.
 const plateTex=canvasTex(520,112,(c,w,h)=>{c.fillStyle='#fff';c.fillRect(0,0,w,h);c.fillStyle='#1E4FA8';c.fillRect(0,0,64,h);c.fillStyle='#FFD200';c.fillRect(16,70,32,20);c.fillStyle='#111';c.font='bold 74px Arial';c.textAlign='center';c.fillText('AA 0000 AA',w/2+30,86);c.strokeStyle='#111';c.lineWidth=5;c.strokeRect(3,3,w-6,h-6)});
 for(const [end,y] of [[1,-16.5],[-1,-3.5]]){const h=onEnd(bodyMesh,y,0,end);if(h){const pl=new THREE.Mesh(new THREE.PlaneGeometry(26,5.6),PM(0xffffff,{r:.4,map:plateTex}));onSurface(pl,h,0.35);g.add(pl)}}
 // Rear: full-width light bar, reflectors, diffuser.
 const bar=[];for(let z=-40;z<=40;z+=2)bar.push(onEnd(bodyMesh,6.2,z,-1));
 g.add(L(surfLine(bar,2.4,PM(0x3B0A0D,{r:.05,cc:1}),-0.9)));
 g.add(L(surfLine(bar,0.9,PM(0xFF2A2A,{e:0xFF1A1A,ei:1.8}),0.35)));
 g.add(surfLine([-34,-20,0,20,34].map(z=>onEnd(bodyMesh,-25.5,z,-1)),1.8,matte,0.3));
 if(!ev){const tip=cyl(1.6,6,chrome,24);tip.rotation.z=Math.PI/2;tip.position.set(XR+1.5,-28.2,22);g.add(tip);const inner=cyl(1.2,6.2,PM(0x101010,{r:.9}),20);inner.rotation.z=Math.PI/2;inner.position.copy(tip.position);g.add(inner)}
 // Fuel or charging flap on the right rear wing.
 {const h=onSide(bodyMesh,-82,0.5,1);if(h){const pts=[];for(let a=0;a<=Math.PI*2+0.01;a+=Math.PI/16){pts.push(onSide(bodyMesh,-82+Math.cos(a)*4.4,0.5+Math.sin(a)*3.4,1))}g.add(surfLine(pts,0.16,seam,0.03))
   if(ev){const lamp=new THREE.Mesh(new THREE.TorusGeometry(1.2,0.25,8,24),PM(0x22C55E,{e:0x22C55E,ei:1.5}));onSurface(lamp,h,0.25);g.add(lamp)}}}
 // A fin antenna and a little roof spoiler.
 {const a=ghPoint(-74,0.5,V(),0.45);const fin=rb(9,3.2,2,1,black);fin.position.copy(a).add(V(0,1.3,0));g.add(fin)}
 {const pts=[];for(let t=0.2;t<=0.8;t+=0.05)pts.push(ghPoint(-95,t,V(),1));g.add(tube(pts,1.1,black,false,24))}
 g.traverse(o=>{if(o.isMesh){o.castShadow=true;o.receiveShadow=false}});
 return{group:g,bodyMesh,shellMats,paint,glass,refs}}
function MATP(c){return MAT.paint(c)}

/** Cabin: seats, dashboard and centre screen, seen through the glass. */
function buildInterior(){const g=new THREE.Group();const leather=PM(0x2A2D33,{r:.65}),trim=PM(0x18191C,{r:.5});
 for(const [x,z] of [[-4,-15],[-4,15],[-46,-15],[-46,15]]){const s=new THREE.Group();const base=rb(18,5,15,2.2,leather);base.position.y=-16;s.add(base);const back=rb(4.5,22,15,2.2,leather);back.position.set(-9,-3,0);back.rotation.z=0.22;s.add(back);const hr=rb(4,6,9,2,leather);hr.position.set(-11.5,11,0);hr.rotation.z=0.22;s.add(hr);s.position.set(x,0,z);g.add(s)}
 const dash=rb(14,9,80,3.5,trim);dash.position.set(30,1,0);g.add(dash);
 const scr=rb(1,8,16,0.6,PM(0x0A1220,{r:.1,e:0x15325A,ei:.6}));scr.position.set(24,6.5,0);scr.rotation.z=-0.25;g.add(scr);
 return g}
