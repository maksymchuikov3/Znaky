/* ------------------------------------------------------------------ */
/* Three.js setup: physically based rendering with studio reflections   */
/* ------------------------------------------------------------------ */
const canvas=document.getElementById('c');
const renderer=new THREE.WebGLRenderer({canvas,antialias:true,alpha:true,preserveDrawingBuffer:true});
renderer.setPixelRatio(Math.min(devicePixelRatio,2));
renderer.outputColorSpace=THREE.SRGBColorSpace;
renderer.toneMapping=THREE.ACESFilmicToneMapping;renderer.toneMappingExposure=1.0;
renderer.shadowMap.enabled=true;renderer.shadowMap.type=THREE.PCFSoftShadowMap;
const scene=new THREE.Scene();
{const pm=new THREE.PMREMGenerator(renderer);scene.environment=pm.fromScene(new RoomEnvironment(renderer),0.04).texture;pm.dispose()}
const camera=new THREE.PerspectiveCamera(30,4/3,1,5000);
camera.position.set(270,140,330);
scene.add(new THREE.HemisphereLight(0xffffff,0x6b7686,0.55));
const sun=new THREE.DirectionalLight(0xffffff,1.8);sun.position.set(140,320,180);sun.castShadow=true;
sun.shadow.mapSize.set(1024,1024);Object.assign(sun.shadow.camera,{left:-190,right:190,top:190,bottom:-190,near:50,far:900});sun.shadow.bias=-0.0004;sun.shadow.radius=6;scene.add(sun);
const rim=new THREE.DirectionalLight(0xdfe8ff,0.7);rim.position.set(-260,120,-200);scene.add(rim);
const GROUND=-42.5;
const ground=new THREE.Mesh(new THREE.PlaneGeometry(2000,2000),new THREE.ShadowMaterial({opacity:0.16}));
ground.rotation.x=-Math.PI/2;ground.position.y=GROUND;ground.receiveShadow=true;scene.add(ground);
function shadowTex(){const c=document.createElement('canvas');c.width=c.height=256;const g=c.getContext('2d');const r=g.createRadialGradient(128,128,10,128,128,128);r.addColorStop(0,'rgba(0,0,0,.55)');r.addColorStop(.55,'rgba(0,0,0,.25)');r.addColorStop(1,'rgba(0,0,0,0)');g.fillStyle=r;g.fillRect(0,0,256,256);return new THREE.CanvasTexture(c)}
const shadow=new THREE.Mesh(new THREE.PlaneGeometry(300,150),new THREE.MeshBasicMaterial({map:shadowTex(),transparent:true,depthWrite:false}));
shadow.rotation.x=-Math.PI/2;shadow.position.y=GROUND+0.05;scene.add(shadow);

/* materials and shape helpers */
const M=(color,o={})=>new THREE.MeshStandardMaterial({color,roughness:o.r??0.55,metalness:o.m??0.15,transparent:o.op!=null,opacity:o.op??1,depthWrite:o.op==null||o.op>0.6,emissive:o.e??0x000000,emissiveIntensity:o.ei??1,side:o.ds?THREE.DoubleSide:THREE.FrontSide});
const PM=(color,o={})=>new THREE.MeshPhysicalMaterial({color,roughness:o.r??0.45,metalness:o.m??0,clearcoat:o.cc??0,clearcoatRoughness:o.ccr??0.06,transparent:o.op!=null,opacity:o.op??1,depthWrite:o.op==null||o.op>0.6,emissive:o.e??0x000000,emissiveIntensity:o.ei??1,side:o.ds?THREE.DoubleSide:THREE.FrontSide,envMapIntensity:o.env??1,map:o.map??null,bumpMap:o.bump??null,bumpScale:o.bs??1});
const MAT={
 chrome:()=>PM(0xF2F4F7,{m:1,r:.06}),
 alu:()=>PM(0xC9CED4,{m:1,r:.28}),
 cast:()=>PM(0xA9AFB6,{m:.85,r:.55}),
 steel:()=>PM(0x8E959D,{m:1,r:.38}),
 dark:()=>PM(0x3A3F46,{m:.85,r:.42}),
 rubber:()=>PM(0x17191C,{r:.9}),
 gloss:()=>PM(0x0B0D10,{r:.18,cc:1}),
 matte:()=>PM(0x1C1E22,{r:.78}),
 plastic:c=>PM(c,{r:.55}),
 copper:()=>PM(0xC97A40,{m:1,r:.3}),
 hv:()=>PM(0xF27A10,{r:.42,cc:.4}),
 paint:c=>PM(c,{m:.5,r:.32,cc:1,ccr:.03}),
 glass:()=>PM(0x0B121B,{r:.02,op:.86,cc:1,ds:true,env:1.4}),
 clear:()=>PM(0xffffff,{r:.02,op:.18,ds:true,env:1.5}),
};
const V=(x,y,z)=>new THREE.Vector3(x,y,z);
const box=(l,h,w,mat)=>new THREE.Mesh(new THREE.BoxGeometry(l,h,w),mat);
const rb=(l,h,w,r,mat,seg=3)=>new THREE.Mesh(new RoundedBoxGeometry(l,h,w,seg,Math.min(r,l/2-0.01,h/2-0.01,w/2-0.01)),mat);
const cyl=(r,h,mat,seg=32,r2)=>new THREE.Mesh(new THREE.CylinderGeometry(r2??r,r,h,seg),mat);
const lathe=(pts,mat,seg=64)=>new THREE.Mesh(new THREE.LatheGeometry(pts.map(p=>new THREE.Vector2(p[0],p[1])),seg),mat);
function tube(points,r,mat,closed=false,seg=64){return new THREE.Mesh(new THREE.TubeGeometry(new THREE.CatmullRomCurve3(points.map(p=>p.isVector3?p:new THREE.Vector3(...p)),closed,'catmullrom',0.2),seg,r,12,closed),mat)}
/** Puts [obj] at [p] with its local +y axis along [dir]. */
function orient(obj,p,dir){obj.position.copy(p);obj.quaternion.setFromUnitVectors(V(0,1,0),dir.clone().normalize());return obj}
/** A rod (cylinder) from a to b. */
function rod(a,b,r,mat,seg=16){const A=a.isVector3?a:V(...a),B=b.isVector3?b:V(...b);const m=cyl(r,A.distanceTo(B),mat,seg);return orient(m,A.clone().add(B).multiplyScalar(.5),B.clone().sub(A))}
function gear(r,teeth,w,mat,helix=0){const g=new THREE.Group();const s=new THREE.Shape();const n=teeth*4;
 for(let i=0;i<=n;i++){const a=i/n*Math.PI*2;const ph=(i%4);const rr=ph===0||ph===3?r*0.9:r*1.04;const x=Math.cos(a)*rr,y=Math.sin(a)*rr;i?s.lineTo(x,y):s.moveTo(x,y)}
 const hole=new THREE.Path();hole.absarc(0,0,r*0.22,0,Math.PI*2,true);s.holes.push(hole);
 const geo=new THREE.ExtrudeGeometry(s,{depth:w,bevelEnabled:true,bevelThickness:w*0.06,bevelSize:r*0.02,bevelSegments:1,curveSegments:2});geo.translate(0,0,-w/2);
 if(helix){const p=geo.attributes.position;for(let i=0;i<p.count;i++){const z=p.getZ(i),a=z/w*helix,x=p.getX(i),y=p.getY(i);p.setXY(i,x*Math.cos(a)-y*Math.sin(a),x*Math.sin(a)+y*Math.cos(a))}geo.computeVertexNormals()}
 g.add(new THREE.Mesh(geo,mat));const hub=cyl(r*0.34,w*1.25,MAT.steel(),24);hub.rotation.x=Math.PI/2;g.add(hub);return g}
class Helix extends THREE.Curve{constructor(r,h,turns){super();this.r=r;this.h=h;this.t=turns}getPoint(u,o=new THREE.Vector3()){const a=u*Math.PI*2*this.t;return o.set(Math.cos(a)*this.r,u*this.h-this.h/2,Math.sin(a)*this.r)}}
const spring=(r,h,turns,wire,mat)=>new THREE.Mesh(new THREE.TubeGeometry(new Helix(r,h,turns),turns*24,wire,8),mat);
const flowDots=(curve,n,color,size=2.4)=>{const g=new THREE.Group();for(let i=0;i<n;i++){const d=new THREE.Mesh(new THREE.SphereGeometry(size,12,8),PM(color,{e:color,ei:1.2}));d.userData.u=i/n;g.add(d)}g.userData.curve=curve;return g};
const moveDots=(g,t,speed=0.25)=>g.children.forEach(d=>{const u=(d.userData.u+t*speed)%1;d.position.copy(g.userData.curve.getPoint(u))});
const edgeMat=new THREE.LineBasicMaterial({color:0x7E8BA3,transparent:true,opacity:.55});
function canvasTex(w,h,draw){const c=document.createElement('canvas');c.width=w;c.height=h;draw(c.getContext('2d'),w,h);const t=new THREE.CanvasTexture(c);t.colorSpace=THREE.SRGBColorSpace;t.anisotropy=8;return t}
/** Old stylised wheel, still used by the motorcycle. */
function wheelMesh(r=23,w=18){const g=new THREE.Group();const tyre=new THREE.Mesh(new THREE.TorusGeometry(r*0.78,r*0.26,18,48),MAT.rubber());tyre.scale.z=w/(r*0.52);g.add(tyre);
 const rimM=cyl(r*0.6,w*0.7,MAT.alu(),36);rimM.rotation.x=Math.PI/2;g.add(rimM);
 for(let s=0;s<5;s++){const sp=box(r*0.5,3,3,MAT.alu());const a=s/5*Math.PI*2;sp.position.set(Math.cos(a)*r*0.28,Math.sin(a)*r*0.28,w*0.38);sp.rotation.z=a;g.add(sp)}return g}
