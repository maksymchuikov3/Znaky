/* ------------------------------------------------------------------ */
/* The car: a five-door estate. Lofted lower body, painted roof with  */
/* real windows, wheels. Every detail is laid on the body analytically.  */
/* Units ≈ 2 cm. Length 4.4 m, width 1.8 m, height 1.45 m, wheelbase 2.66 m */
/* ------------------------------------------------------------------ */
const WR=16.8,WCY=GROUND+WR,AXLES=[67,-66],TRACK=38.5,RA=19.6,XF=108,XR=-110;
function sampled(s){return x=>{if(x<=s[0].x)return s[0].y;if(x>=s[s.length-1].x)return s[s.length-1].y;let lo=0,hi=s.length-1;while(hi-lo>1){const m=(lo+hi)>>1;if(s[m].x<=x)lo=m;else hi=m}const a=s[lo],b=s[hi];return a.y+(b.y-a.y)*((x-a.x)/((b.x-a.x)||1))}}
/** Smooth curve y(x) through the points. */
function fnX(pts){return sampled(new THREE.CatmullRomCurve3(pts.map(p=>V(p[0],p[1],0)),false,'centripetal').getPoints(400).sort((a,b)=>a.x-b.x))}
const HW=fnX([[108,36.5],[104,40.2],[97,42.8],[84,44.2],[40,45],[-40,45],[-86,44.6],[-102,42.6],[-107,40.4],[-110,37]]);
const YB=fnX([[108,-31],[101,-33.5],[90,-34.5],[60,-35],[-80,-35],[-98,-33.5],[-110,-30]]);
const YT=fnX([[108,-3.4],[105,-1.2],[100,0.6],[92,2.4],[70,5.4],[44,7.8],[0,8.6],[-60,9.8],[-90,10.2],[-104,9.4],[-110,7.6]]);
const ROOF=fnX([[45,5.2],[42,7.2],[34,13],[24,19.8],[14,25.6],[2,29],[-18,30.4],[-42,29.8],[-62,27.6],[-76,24.8],[-83,21.8],[-91,15.6],[-99,9.8],[-105,6.4]]);
const endK=x=>{const df=Math.max(0,x-(XF-8))/8,dr=Math.max(0,(XR+7)-x)/7,d=Math.min(1,Math.max(df,dr));return Math.pow(1-Math.pow(d,2.7),1/2.7)};
const sgnPow=(v,e)=>Math.sign(v)*Math.pow(Math.abs(v),e);
// Half of the cross-section, floor centre → sill → waist → shoulder crease → bonnet centre: [width, height], both 0…1.
const PROFILE=new THREE.CatmullRomCurve3([[0,0],[.76,0],[.9,.035],[.945,.13],[.972,.32],[.968,.5],[.985,.64],[1,.755],[.99,.80],[.95,.875],[.84,.935],[.5,.98],[0,1]].map(p=>V(p[0]*45,p[1]*42,0)),false,'centripetal').getPoints(500).map(p=>({x:p.x/45,y:p.y/42}));
const NV=72,RING=(()=>{const s=PROFILE,len=[0];for(let i=1;i<s.length;i++)len.push(len[i-1]+Math.hypot((s[i].x-s[i-1].x)*45,(s[i].y-s[i-1].y)*42));
 const floor=len[s.findIndex(p=>p.x>.76)],total=len[len.length-1],out=[];
 for(let j=0;j<=NV/2;j++){const want=j<4?floor*j/4:floor+(total-floor)*(j-4)/(NV/2-4);let i=len.findIndex(l=>l>=want-1e-6);if(i<0)i=s.length-1;out.push(s[i])}return out})();
const _shoulder=PROFILE.reduce((m,p,i)=>p.x>PROFILE[m].x?i:m,0);
const widthAt=sampled(PROFILE.map(p=>({x:p.y,y:p.x})).sort((a,b)=>a.x-b.x));
const heightAt=sampled(PROFILE.slice(_shoulder).map(p=>({x:p.x,y:p.y})).sort((a,b)=>a.x-b.x));
/** Size of the section at station x: floor, top and half-width. */
function section(x){const k=0.2+0.8*endK(x),yb=YB(x),yt=YT(x),c=(yb+yt)/2,h=(yt-yb)/2*k;return{lo:c-h,hi:c+h,hw:HW(x)*k}}
/** The wings swell a little round the wheel arches. */
function flare(x,y){let f=0;for(const wx of AXLES){const d=Math.hypot(x-wx,y-WCY)-RA;f=Math.max(f,1.3*Math.exp(-d*d/42))}return f}
function bodyPoint(x,j,out){const s=section(x),q=RING[j<=NV/2?j:NV-j],side=j<=NV/2?1:-1;let y=s.lo+(s.hi-s.lo)*q.y,z=s.hw*q.x;
 if(q.x>.8)z+=flare(x,y)*Math.min(1,(q.x-.8)*8);
 for(const wx of AXLES){const dx=x-wx;if(Math.abs(dx)<RA&&z>HW(x)*0.52){const ya=WCY+Math.sqrt(RA*RA-dx*dx);if(y<ya)y=ya}}
 return out.set(x,y,side*z)}
/** Skin over sections at [xs] (a list, or a count between xa and xb). */
function loft(nx,nv,xa,xb,fn,{closeV=true,caps=false,cosSpacing=true,xs=null}={}){
 const pos=[],uv=[],idx=[],p=V(0,0,0);const cols=closeV?nv:nv+1;if(xs)nx=xs.length-1;
 for(let i=0;i<=nx;i++){const u=i/nx;const x=xs?xs[i]:xa+(xb-xa)*(cosSpacing?0.5-0.5*Math.cos(Math.PI*u):u);
  for(let j=0;j<cols;j++){fn(x,j/nv,p);pos.push(p.x,p.y,p.z);uv.push((x-xa)/(xb-xa),j/nv)}}
 for(let i=0;i<nx;i++)for(let j=0;j<nv;j++){const a=i*cols+j,b=i*cols+(j+1)%cols,c=(i+1)*cols+j,d=(i+1)*cols+(j+1)%cols;idx.push(a,c,b,b,c,d)}
 if(caps){for(const [i,sgn] of [[0,1],[nx,-1]]){let cx=0,cy=0,cz=0;for(let j=0;j<cols;j++){cx+=pos[(i*cols+j)*3];cy+=pos[(i*cols+j)*3+1];cz+=pos[(i*cols+j)*3+2]}
  const ci=pos.length/3;pos.push(cx/cols,cy/cols,cz/cols);uv.push(0,0);for(let j=0;j<cols;j++){const a=i*cols+j,b=i*cols+(j+1)%cols;sgn>0?idx.push(ci,a,b):idx.push(ci,b,a)}}}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setAttribute('uv',new THREE.Float32BufferAttribute(uv,2));g.setIndex(idx);g.computeVertexNormals();return g}
/** A closed smooth volume along x: top, bottom and half-width are curves of x, [e] is the squareness of its section. */
function volume(xa,xb,top,bot,hw,e,mat,nx=36,nv=32){const T=fnX(top),B=fnX(bot),W=fnX(hw);
 return new THREE.Mesh(loft(nx,nv,xa,xb,(x,u,p)=>{const a=u*Math.PI*2,c=sgnPow(Math.cos(a),2/e),s=sgnPow(Math.sin(a),2/e),t=T(x),b=B(x);p.set(x,(t+b)/2+(t-b)/2*s,W(x)*c)},{caps:true}),mat)}

/** Half-width of the body at (x, y), or -1 outside it. */
function sideZ(x,y){const s=section(x),h=(y-s.lo)/(s.hi-s.lo);return h<0||h>1?-1:s.hw*widthAt(h)+(widthAt(h)>.8?flare(x,y)*Math.min(1,(widthAt(h)-.8)*8):0)}
const topY=(x,z)=>{const s=section(x);return s.lo+(s.hi-s.lo)*heightAt(Math.min(1,Math.abs(z)/s.hw))};
function endX(y,z,end){let lo=0,hi=end>0?XF:XR;for(let i=0;i<22;i++){const m=(lo+hi)/2;if(sideZ(m,y)>=Math.abs(z))lo=m;else hi=m}return lo}
const onSide=(x,y,side)=>{const z=sideZ(x,y);if(z<0)return null;const e=.4;return{p:V(x,y,side*z),n:V(-(sideZ(x+e,y)-sideZ(x-e,y))/(2*e),-(sideZ(x,y+e)-sideZ(x,y-e))/(2*e),side).normalize()}};
const onEnd=(y,z,end)=>{const e=.4,most=sideZ(end>0?XF-13:XR+11,y)-.5;z=Math.max(-most,Math.min(most,z));const x=endX(y,z,end);return{p:V(x,y,z),n:V(end,-end*(endX(y+e,z,end)-endX(y-e,z,end))/(2*e),-end*(endX(y,z+e,end)-endX(y,z-e,end))/(2*e)).normalize()}};
const onTop=(x,z)=>{const e=.4;return{p:V(x,topY(x,z),z),n:V(-(topY(x+e,z)-topY(x-e,z))/(2*e),1,-(topY(x,z+e)-topY(x,z-e))/(2*e)).normalize()}};
/** A thin panel lying on the body: [fn] maps (u, v) in 0…1 to a surface point. */
function patch(fn,nu,nv,mat,lift=.25){const pos=[],idx=[];for(let i=0;i<=nu;i++)for(let j=0;j<=nv;j++){const h=fn(i/nu,j/nv),p=h.p.addScaledVector(h.n,lift);pos.push(p.x,p.y,p.z)}
 for(let i=0;i<nu;i++)for(let j=0;j<nv;j++){const a=i*(nv+1)+j,b=a+nv+1;idx.push(a,b,a+1,b,b+1,a+1)}
 const g=new THREE.BufferGeometry();g.setAttribute('position',new THREE.Float32BufferAttribute(pos,3));g.setIndex(idx);g.computeVertexNormals();
 const m=mat.clone();m.side=THREE.DoubleSide;return new THREE.Mesh(g,m)}

const BELT=x=>YT(x)-3.4;
const ghWidth=x=>Math.max(0,sideZ(x,BELT(x))-0.3);
/** Cabin (roof, pillars, windows) at station x; t runs over the roof from the right waist to the left one. */
const ghPoint=(x,t,out,grow=0)=>{const v=Math.PI*t,c=Math.cos(v),s=Math.sin(v);const cz=sgnPow(c,2/3.5),cy=Math.pow(Math.abs(s),2/3.5);
 const belt=BELT(x),hwB=ghWidth(x),hwT=Math.min(hwB,HW(x)*0.72),z=cz*(hwB+(hwT-hwB)*cy)*(1+grow*0.02);
 // The windscreen and the tailgate glass are bowed in plan.
 const bow=(z/45)*(z/45)*(x>14?7*Math.min(1,(x-14)/24):x<-80?-4*Math.min(1,(-80-x)/16):0);
 return out.set(x-bow,belt+(ROOF(x)-belt)*cy+grow,z)};

function surfLine(hits,r,mat,lift=0.15,seg=64){const pts=hits.filter(Boolean).map(h=>h.p.clone().addScaledVector(h.n,lift));return pts.length>1?tube(pts,r,mat,false,seg):new THREE.Group()}
function onSurface(obj,h,lift=0){obj.position.copy(h.p).addScaledVector(h.n,lift);obj.quaternion.setFromUnitVectors(V(0,0,1),h.n);return obj}

// ---- x-ray skin: see-through where it faces the eye, denser towards its outline, so the shape stays readable ----
function skin(mat){mat.userData.skin=true;mat.onBeforeCompile=s=>{s.fragmentShader=s.fragmentShader.replace('#include <opaque_fragment>',
 'float edge=1.0-abs(dot(normal,normalize(vViewPosition)));diffuseColor.a=min(1.0,diffuseColor.a*(1.0+2.4*edge*edge));\n#include <opaque_fragment>')};mat.customProgramCacheKey=()=>'skin';return mat}
const skinPaint=(o={})=>{const m=skin(PM(0x2B5797,{m:.5,r:.32,cc:1,...o}));m.userData.paint=true;return m};
/** Only the nearest layer of the skin is drawn: its depth goes first, without colour. */
const depthMat=new THREE.MeshBasicMaterial({colorWrite:false,transparent:true,side:THREE.DoubleSide,polygonOffset:true,polygonOffsetFactor:1.5,polygonOffsetUnits:2});
function addSkin(group,geo,mat){const d=new THREE.Mesh(geo,depthMat);d.renderOrder=1;d.userData.depth=true;const m=new THREE.Mesh(geo,mat);group.add(d,m);return m}
/** Roof and pillars in body colour, windows cut out: a map over (x, t) of the cabin. */
const CAB=[-103,44];
const cabinTex=()=>{const t=canvasTex(1024,512,(c,w,h)=>{const X=x=>(x-CAB[0])/(CAB[1]-CAB[0])*w,Y=v=>v*h;
 c.fillStyle='#fff';c.fillRect(0,0,w,h);
 const cut=(pts,r)=>{const p=pts.map(([x,v])=>[X(x),Y(v)]),n=p.length;c.beginPath();c.moveTo((p[0][0]+p[n-1][0])/2,(p[0][1]+p[n-1][1])/2);for(let i=0;i<n;i++){const q=p[(i+1)%n];c.arcTo(p[i][0],p[i][1],q[0],q[1],r)}c.closePath();
  c.globalCompositeOperation='destination-out';c.fill();c.globalCompositeOperation='source-over';c.fillStyle='rgba(58,72,104,.62)';c.fill();c.strokeStyle='#1b1f29';c.lineWidth=5;c.stroke()};
 for(const m of [v=>v,v=>1-v]){
  cut([[37,.03],[14,.172],[-20.5,.176],[-20.5,.03]],9);cut([[-24.5,.03],[-24.5,.176],[-62,.172],[-64,.03]],9);cut([[-67.5,.032],[-65.5,.166],[-72,.155],[-83,.036]],8);
  c.fillStyle='#1b1f29';const y0=Y(m(.03)),y1=Y(m(.176));c.fillRect(X(-24.5),Math.min(y0,y1),X(-20.5)-X(-24.5),Math.abs(y1-y0));
  c.translate(0,h);c.scale(1,-1)}
 cut([[40.5,.2],[15,.262],[15,.738],[40.5,.8]],16);
 cut([[-82.5,.26],[-98,.2],[-98,.8],[-82.5,.74]],12)});t.flipY=false;t.anisotropy=4;return t};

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

/** The whole car shell. [ev] switches to the electric version (closed nose, light bars, charge flap, no tailpipe). */
function buildCar(ev){
 const g=new THREE.Group(),black=MAT.gloss(),matte=MAT.matte(),chrome=MAT.chrome();
 const refs={lights:[],mirrors:[]};const L=o=>{refs.lights.push(o);return o};
 // Stations are closer together at the ends and round the wheel arches.
 const xs=[];for(let i=0;i<=14;i++)xs.push(XR+10*(1-Math.cos(Math.PI/2*i/14)),XF-10*(1-Math.cos(Math.PI/2*i/14)));
 for(const wx of AXLES)for(let i=0;i<=24;i++)xs.push(wx-RA*Math.cos(Math.PI*i/24));for(let x=-99;x<98;x+=5)if(AXLES.every(w=>Math.abs(x-w)>RA+1.5))xs.push(x);
 xs.sort((a,b)=>a-b);
 const paint=skinPaint();addSkin(g,loft(0,NV,XR,XF,(x,u,p)=>bodyPoint(x,Math.round(u*NV),p),{caps:true,xs}),paint);
 const cabin=skinPaint();cabin.map=cabinTex();cabin.transparent=true;
 const cx=[];for(let i=0;i<=10;i++)cx.push(CAB[0]+22*i/10);for(let i=1;i<=30;i++)cx.push(CAB[0]+22+(CAB[1]-CAB[0]-22)*i/30);
 addSkin(g,loft(0,56,CAB[0],CAB[1],(x,u,p)=>ghPoint(x,u,p),{closeV:false,xs:cx}),cabin);
 // Roof spoiler over the tailgate.
 {const sp=[],roofPaint=skinPaint({ds:true});const geo=loft(4,24,0,1,(k,u,p)=>{const t=.22+.56*u;ghPoint(-72,t,p,.35);p.x-=13*k;p.y-=.9*k+1.2*k*k;p.z*=1-.03*k},{closeV:false,cosSpacing:false});addSkin(g,geo,roofPaint);
  for(let u=0;u<=1.001;u+=.1){const p=ghPoint(-72,.22+.56*u,V(),.35);p.x-=13;p.y-=2.1;p.z*=.97;sp.push(p)}g.add(tube(sp,.5,black,false,24))}
 // Panel gaps: bonnet, doors, tailgate.
 const seam=PM(0x2A3042,{r:.6});
 for(const side of [1,-1]){
  const ln=pts=>g.add(surfLine(pts.map(([x,y])=>onSide(x,y,side)),0.2,seam,0.02,28));
  ln([[40,5.4],[39.4,-4],[38.6,-18],[38,-30]]);
  ln([[-22,6.4],[-22.5,-10],[-22.5,-30]]);
  const rr=[];for(let a=78;a>=22;a-=8){const r=RA+3.2;rr.push([-66+Math.cos(a*Math.PI/180)*r,WCY+Math.sin(a*Math.PI/180)*r])}
  ln([[-62.5,7],[-62.5,1.5],...rr,[-43.5,-30]]);
  ln([[38,-29.6],[0,-29.8],[-43.5,-29.6]]);
  {const bp=[];for(let x=99;x>=43;x-=4)bp.push(onTop(x,side*(34.5-Math.max(0,x-82)*0.32)));g.add(surfLine(bp,0.18,seam,0.05,32))}
  for(const x of [-14,-54]){const h=onSide(x,-0.6,side);const hd=rb(8,1.5,0.9,0.4,chrome);onSurface(hd,h,0.3);g.add(hd)}
  // Door mirror on a short arm.
  {const h=onSide(33,6.2,side),mg=new THREE.Group(),shellM=skinPaint();const cap=rb(5,5.4,9.4,2.3,shellM,3);cap.position.set(0,3.6,side*6.6);cap.rotation.y=side*.16;mg.add(cap);
   const gl=rb(.6,4,7.6,.3,PM(0x8fa3b8,{m:1,r:.05}));gl.position.set(-2.4,3.6,side*6.9);gl.rotation.y=side*.16;mg.add(gl);
   const arm=rb(3,1.2,4,0.5,black);arm.position.set(0,1,side*1.8);mg.add(arm);mg.position.copy(h.p);g.add(mg);refs.mirrors.push(mg)}
  // Dark arch lips and sill.
  for(const wx of AXLES){const lip=[];for(let a=-4;a<=184;a+=6){const r=RA+.3,x=wx+Math.cos(a*Math.PI/180)*r,y=WCY+Math.sin(a*Math.PI/180)*r;const z=sideZ(x,Math.max(y,-32));lip.push(V(x,y,side*(z-.2)))}g.add(tube(lip,0.75,matte,false,40))}
  g.add(patch((u,v)=>onSide(45-u*89,-33.4+v*3.2,side),24,3,matte,.3));
 }
 // Headlights: swept dark lens with an LED blade and two projectors.
 const lensM=PM(0xEAF2FF,{m:1,r:.04}),ledM=PM(0xF4F9FF,{e:0xE6F0FF,ei:1.6}),houseM=PM(0x2A3240,{r:.04,cc:1});
 const front=[ev?22:18,41.5];
 for(const side of [1,-1]){const Z=u=>side*(front[0]+(front[1]-front[0])*u),hi=u=>-3.6+1.5*u,lo=u=>hi(u)-(ev?3.4:5)-1.2*Math.sin(u*Math.PI*.6);
  g.add(L(patch((u,v)=>onEnd(lo(u)+(hi(u)-lo(u))*v,Z(u),1),14,4,houseM,.25)));
  const blade=[];for(let i=0;i<=10;i++)blade.push(onEnd(hi(i/10)-.8,Z(i/10),1));g.add(L(surfLine(blade,.42,ledM,.45,24)));
  for(const u of ev?[.35,.6]:[.3,.58]){const h=onEnd((lo(u)+hi(u))/2-.5,Z(u),1),l=new THREE.Mesh(new THREE.SphereGeometry(ev?1:1.5,18,12),lensM);onSurface(l,h,.3);l.scale.z=.5;g.add(L(l))}}
 // Nose: grille (a closed panel on the electric car), lower intake, lip.
 const noseY=(y0,y1,z0,z1,m,l)=>patch((u,v)=>{const w=z0+(z1-z0)*v;return onEnd(y0+(y1-y0)*v,-w+2*w*u,1)},20,3,m,l);
 if(!ev){g.add(noseY(-9.2,-3.8,14.5,17,black,.2));for(const y of [-7.8,-6.2,-4.7])g.add(surfLine([-15,-8,0,8,15].map(z=>onEnd(y,z,1)),.24,chrome,.45,16))}
 else g.add(L(surfLine([-22,-11,0,11,22].map(z=>onEnd(-4.4,z,1)),.4,ledM,.4,20)));
 g.add(noseY(-27.5,ev?-23:-19.5,30,ev?26:23,matte,.2));
 for(const y of ev?[-25.4]:[-25.6,-23.6,-21.6])g.add(surfLine([-25,-12,0,12,25].map(z=>onEnd(y,z,1)),.3,black,.4,16));
 // Number plates: white with the blue UA band.
 const plateTex=canvasTex(520,112,(c,w,h)=>{c.fillStyle='#fff';c.fillRect(0,0,w,h);c.fillStyle='#1E4FA8';c.fillRect(0,0,64,h);c.fillStyle='#FFD200';c.fillRect(16,70,32,20);c.fillStyle='#111';c.font='bold 74px Arial';c.textAlign='center';c.fillText('AA 0000 AA',w/2+30,86);c.strokeStyle='#111';c.lineWidth=5;c.strokeRect(3,3,w-6,h-6)});
 const plateM=PM(0xffffff,{r:.4,map:plateTex});
 for(const [end,y] of [[1,-14.6],[-1,-6]])g.add(onSurface(new THREE.Mesh(new THREE.PlaneGeometry(24,5.2),plateM),onEnd(y,0,end),0.6));
 // Rear lamps wrap round the corners; the electric car joins them with a light bar.
 const lampM=PM(0x8E1A22,{r:.05,cc:1}),glowM=PM(0xFF4A4A,{e:0xFF1A1A,ei:1.1});
 for(const side of [1,-1]){const Z=u=>side*(19+22.6*u);g.add(L(patch((u,v)=>onEnd(-.4+(5.2+1*u)*v,Z(u),-1),12,4,lampM,.25)));
  const gl=[];for(let i=0;i<=8;i++)gl.push(onEnd(3+.7*i/8,Z(i/8),-1));g.add(L(surfLine(gl,.5,glowM,.45,20)))}
 if(ev)g.add(L(surfLine([-19,-9,0,9,19].map(z=>onEnd(3,z,-1)),.5,glowM,.4,20)));
 g.add(patch((u,v)=>onEnd(-28.5+7.5*v,-33+66*u,-1),20,3,matte,.2));
 {const gap=[];for(let i=0;i<=20;i++)gap.push(onEnd(-12.5,-35+3.5*i,-1));g.add(surfLine(gap,.2,seam,.03,32))}
 if(!ev){const tip=cyl(1.7,6,chrome,20);tip.rotation.z=Math.PI/2;tip.position.set(XR+2,-29,22);g.add(tip)}
 // Fuel or charging flap on the right rear wing.
 {const pts=[];for(let a=0;a<=Math.PI*2+0.01;a+=Math.PI/10)pts.push(onSide(-88+Math.cos(a)*3.8,0.5+Math.sin(a)*3.4,1));g.add(surfLine(pts,0.18,seam,0.03,24))}
 {const fin=volume(-5,4,[[-5,3.4],[-3,3.2],[4,.2]],[[-5,-.4],[4,-.4]],[[-5,.7],[4,.2]],2,black,8,12);fin.position.copy(ghPoint(-60,0.5,V()));g.add(fin)}
 for(const [m,o] of [[seam,.55],[black,.8],[matte,.6],[chrome,.8],[plateM,.92]])m.userData.show=o;
 g.traverse(o=>{if(o.isMesh&&o.material.userData.show==null&&!o.material.userData.skin&&!o.userData.depth)o.material.userData.show=.75});
 return{group:g,paint,refs}}

/** Cabin: seats, dashboard and centre screen, seen through the glass. */
function buildInterior(){const g=new THREE.Group();const leather=PM(0x2A2D33,{r:.65}),trim=PM(0x18191C,{r:.5});
 for(const [x,z] of [[-4,-15],[-4,15],[-46,-15],[-46,15]]){const s=new THREE.Group();const base=rb(18,5,15,2.2,leather);base.position.y=-16;s.add(base);const back=rb(4.5,22,15,2.2,leather);back.position.set(-9,-3,0);back.rotation.z=0.22;s.add(back);const hr=rb(4,6,9,2,leather);hr.position.set(-11.5,11,0);hr.rotation.z=0.22;s.add(hr);s.position.set(x,0,z);g.add(s)}
 const dash=rb(14,9,80,3.5,trim);dash.position.set(30,1,0);g.add(dash);
 const scr=rb(1,8,16,0.6,PM(0x0A1220,{r:.1,e:0x15325A,ei:.6}));scr.position.set(24,6.5,0);scr.rotation.z=-0.25;g.add(scr);
 return g}
