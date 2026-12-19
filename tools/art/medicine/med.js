import * as THREE from 'three';
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js';
const D2R=Math.PI/180;
const TH={
 L:{hemi:['#ffffff','#c9cbe0',1.6],sun:['#fff4e6',2.3],fill:['#dfe6ff',.5],plinth:'#DDE3F6',side:'#C3CBEA',mat:'#F7F3EC',asph:'#8C929D',dash:'#FFFFFF',grass:'#BFDDB0'},
 D:{hemi:['#c4c8d4','#3a3a40',1.25],sun:['#e4e6f0',1.5],fill:['#9aa3c0',.35],plinth:'#5A5E6A',side:'#474A55',mat:'#6A6D78',asph:'#4A505B',dash:'#C9CED6',grass:'#41583F'},
};
let T,scene,night;
const M=(c,o={})=>new THREE.MeshStandardMaterial({color:c,roughness:.8,...o});
function mesh(geo,mat,p=[0,0,0],parent){const m=new THREE.Mesh(geo,mat);m.position.set(...p);m.castShadow=true;m.receiveShadow=true;(parent||scene).add(m);return m;}
const rbox=(w,h,d,r,c,p,parent,o)=>mesh(new RoundedBoxGeometry(w,h,d,3,r),M(c,o),p,parent);
const cap=(r,l)=>new THREE.CapsuleGeometry(r,l,6,12);
function grp(parent,p=[0,0,0],rot=[0,0,0]){const g=new THREE.Group();g.position.set(...p);g.rotation.set(...rot);(parent||scene).add(g);return g;}
const SKIN=['#EFC7A6','#D2A07C','#F5D7BE'],HAIR=['#4A3326','#2B2523','#A8743F'];
/* articulated figure; origin = hip joint centre; +z = facing */
function fig(parent,o={}){
 const P=Object.assign({shirt:'#6FB7A0',pants:'#4C5D7A',skin:0,hair:0,torso:0,head:0,headTilt:0,
  armL:[0,0,0],armR:[0,0,0],legL:[0,0],legR:[0,0],vest:false,helmet:false,shoes:'#3A3D44'},o);
 const sk=M(SKIN[P.skin]),sh=M(P.shirt),pa=M(P.pants),root=new THREE.Group();parent.add(root);
 mesh(new THREE.SphereGeometry(.16,16,12),pa,[0,0,0],root).scale.set(1.25,.8,.8);
 const tor=grp(root,[0,.02,0],[P.torso*D2R,0,0]);
 const t=mesh(cap(.165,.36),sh,[0,.3,0],tor);t.scale.set(1.2,1,.72);
 if(P.vest){const v=mesh(cap(.175,.3),M('#D7F24A',{roughness:.6}),[0,.33,0],tor);v.scale.set(1.21,1,.76);
  for(const y of[.24,.4]){const s=mesh(new THREE.CylinderGeometry(.183,.183,.035,20,1,true),M('#E8EDF2',{roughness:.3,metalness:.4}),[0,y,0],tor);s.scale.set(1.22,1,.78);}}
 const hd=grp(tor,[0,.6,0],[P.head*D2R,0,P.headTilt*D2R]);
 mesh(new THREE.CylinderGeometry(.055,.065,.12,10),sk,[0,.02,0],hd);
 const h=mesh(new THREE.SphereGeometry(.12,20,16),sk,[0,.16,.01],hd);h.scale.set(1,1.12,1.05);
 if(P.helmet){const hm=mesh(new THREE.SphereGeometry(.165,22,16),M('#E46A5E',{roughness:.35}),[0,.18,0],hd);hm.scale.set(1,1.05,1.08);
  const vz=mesh(new THREE.SphereGeometry(.168,22,10,-.9,1.8,1.25,.75),M('#2C3442',{roughness:.1,metalness:.5}),[0,.17,.01],hd);vz.scale.set(1,1.05,1.08);}
 else{const hr=mesh(new THREE.SphereGeometry(.13,20,14,0,Math.PI*2,0,Math.PI*.55),M(HAIR[P.hair],{roughness:.95}),[0,.18,-.005],hd);hr.rotation.x=-.35;hr.scale.set(1,1.1,1.07);}
 for(const [s,a] of [[1,P.armL],[-1,P.armR]]){
  const sg=grp(tor,[s*.235,.5,0],[-a[0]*D2R,0,s*a[2]*D2R]);
  mesh(cap(.058,.22),sh,[0,-.14,0],sg);
  const el=grp(sg,[0,-.29,0],[-a[1]*D2R,0,0]);
  mesh(cap(.05,.2),sk,[0,-.13,0],el);mesh(new THREE.SphereGeometry(.06,12,10),sk,[0,-.28,0],el);}
 for(const [s,l] of [[1,P.legL],[-1,P.legR]]){
  const hg=grp(root,[s*.1,0,0],[-l[0]*D2R,0,0]);
  mesh(cap(.078,.34),pa,[0,-.22,0],hg);
  const kn=grp(hg,[0,-.44,0],[l[1]*D2R,0,0]);
  mesh(cap(.066,.32),pa,[0,-.21,0],kn);
  rbox(.12,.08,.24,.035,P.shoes,[0,-.43,.05],kn);}
 return root;}
/* lying: head toward -x by default. roll 0 = face up */
function lying(parent,x,z,o={},roll=0,yaw=0){const a=grp(parent,[x,.17,z],[0,yaw,0]);const b=grp(a,[0,0,0],[0,Math.PI/2,0]);
 const r=grp(b,[0,0,0],[0,0,roll]);const p=grp(r,[0,0,0],[-Math.PI/2,0,0]);fig(p,o);return a;}
function kneel(parent,x,z,yaw,o={}){const g=grp(parent,[x,.53,z],[0,yaw,0]);fig(g,Object.assign({legL:[0,90],legR:[0,90]},o));return g;}
function stand(parent,x,z,yaw,o={}){const g=grp(parent,[x,.97,z],[0,yaw,0]);fig(g,o);return g;}
function plinth(kind){const g=grp();
 rbox(3.6,.2,2.6,.09,T.side,[0,-.1,0],g);
 if(kind==='road'){rbox(3.6,.06,2.6,.05,T.asph,[0,.02,0],g,{roughness:.95});
  for(const x of[-1.3,-.1,1.1])rbox(.6,.02,.07,.01,T.dash,[x,.055,.45],g);}
 else{rbox(3.6,.06,2.6,.05,T.plinth,[0,.02,0],g);rbox(2.5,.03,1.3,.04,T.mat,[0,.06,0],g,{roughness:1});}
 return g;}
function car(parent,p,yaw,col){const g=grp(parent,p,[0,yaw,0]);
 rbox(4,.8,1.8,.3,col,[0,.75,0],g,{roughness:.35,metalness:.1});
 rbox(2.2,.7,1.6,.28,col,[-.25,1.35,0],g,{roughness:.35,metalness:.1});
 rbox(2.24,.48,1.5,.2,night?'#1D2530':'#3A4B5E',[-.25,1.38,0],g,{roughness:.1,metalness:.4});
 for(const x of[-1.3,1.3])for(const z of[-.85,.85]){const w=mesh(new THREE.CylinderGeometry(.36,.36,.26,22),M('#23262C'),[x,.36,z],g);w.rotation.x=Math.PI/2;
  const hb=mesh(new THREE.CylinderGeometry(.18,.18,.28,16),M('#C9CED6',{metalness:.6,roughness:.3}),[x,.36,z],g);hb.rotation.x=Math.PI/2;}
 for(const z of[-.7,.7])for(const x of[-2.01,2.01]){mesh(new RoundedBoxGeometry(.06,.16,.34,2,.03),new THREE.MeshStandardMaterial({color:'#FFB347',emissive:'#FF9A1F',emissiveIntensity:night?3:1.6}),[x,.9,z],g);
  const l=new THREE.PointLight('#FFA53A',night?2.2:.8,2.2);l.position.set(x*1.08,.9,z);g.add(l);}
 return g;}
function triangle(parent,p,yaw){const g=grp(parent,p,[0,yaw,0]);const s=new THREE.Shape();const R=.42;
 for(let i=0;i<3;i++){const a=Math.PI/2+i*2*Math.PI/3;i?s.lineTo(Math.cos(a)*R,Math.sin(a)*R):s.moveTo(Math.cos(a)*R,Math.sin(a)*R);}
 const hole=new THREE.Path();const r=.22;for(let i=0;i<3;i++){const a=Math.PI/2+i*2*Math.PI/3;i?hole.lineTo(Math.cos(a)*r,Math.sin(a)*r):hole.moveTo(Math.cos(a)*r,Math.sin(a)*r);}s.holes.push(hole);
 const tri=mesh(new THREE.ExtrudeGeometry(s,{depth:.05,bevelEnabled:true,bevelSize:.015,bevelThickness:.015}),M('#E2463F',{roughness:.4,emissive:'#7a1410',emissiveIntensity:night?.6:0}),[0,.27,0],g);tri.rotation.x=-.18;
 rbox(.5,.04,.12,.02,'#555',[0,.03,0],g);return g;}
function kit(parent,p,yaw,open){const g=grp(parent,p,[0,yaw,0]);
 rbox(1.0,.42,.6,.07,'#E2504A',[0,.21,0],g,{roughness:.45});
 rbox(1.02,.08,.62,.04,'#C63F3A',[0,.43,0],g,{roughness:.45});
 rbox(.12,.36,.02,.01,'#fff',[0,.22,.305],g);rbox(.36,.12,.02,.01,'#fff',[0,.22,.305],g);
 rbox(.36,.06,.06,.03,'#8E2B27',[0,.5,0],g);return g;}
function bandage(parent,p,rot=[0,0,0],r=.12,l=.16){const m=mesh(new THREE.CylinderGeometry(r,r,l,20),M('#F7F5F0',{roughness:.95}),p,parent);m.rotation.set(...rot);return m;}
function phone(parent,p,rot,hand){const g=grp(parent,p,rot);rbox(.09,.17,.015,.01,'#2B2F38',[0,0,0],g);
 mesh(new THREE.PlaneGeometry(.075,.15),new THREE.MeshStandardMaterial({color:'#8FD6A8',emissive:'#5BC98A',emissiveIntensity:night?1.4:.5}),[0,0,.009],g);return g;}
function moto(parent,p,yaw){const g=grp(parent,p,[0,yaw,0]);const k=grp(g,[0,0,0],[Math.PI/2-.05,0,0]);
 for(const x of[-.6,.6]){const w=mesh(new THREE.TorusGeometry(.28,.09,10,24),M('#23262C'),[x,0,0],k);}
 rbox(1.0,.24,.3,.1,'#5E8FD9',[0,.0,-.32],k,{roughness:.35});rbox(.45,.1,.32,.05,'#2B2F38',[-.15,0,-.46],k);
 return g;}
function blanket(parent,p){const geo=new THREE.PlaneGeometry(1.9,1.0,40,20);const pos=geo.attributes.position;
 for(let i=0;i<pos.count;i++){const x=pos.getX(i),y=pos.getY(i);const body=Math.max(0,1-(y/.42)**2);pos.setZ(i,.22*Math.sqrt(body)+.02*Math.sin(x*9)*Math.cos(y*7));}
 geo.computeVertexNormals();const m=mesh(geo,new THREE.MeshStandardMaterial({color:'#E8C46A',metalness:.55,roughness:.38,side:THREE.DoubleSide}),p,parent);m.rotation.x=-Math.PI/2;return m;}
const VIC={shirt:'#8EA6CF',pants:'#56637F',skin:2,hair:1};
const RES={shirt:'#6FB7A0',pants:'#3F4A63',skin:0,hair:0};
const SC={
 scene(w){plinth('road');const g=grp(w,[0,.05,0],[0,0,0]);g.scale.setScalar(.42);
  car(g,[1.5,0,-.7],0,'#6E93E0');triangle(g,[-3.1,0,-.6],.25);
  stand(g,-1.0,1.1,.5,Object.assign({},RES,{vest:true,armL:[10,10,8],armR:[10,10,8]}));},
 call(w){plinth('road');const g=grp(w,[0,.05,0]);g.scale.setScalar(.42);car(g,[1.7,0,-.8],0,'#E7A86A');
  stand(g,-1.2,.6,.35,Object.assign({},RES,{vest:true,head:-8,armR:[30,150,-12],armL:[8,10,6]}));
  phone(g,[-1.2+0.12,2.12-.38,.6+.14],[0,.35-.6,0]);},
 breath(w){plinth();lying(w,.35,.15,VIC,0,0);kneel(w,-.45,-.33,0,Object.assign({},RES,{torso:40,head:30,armL:[55,0,-4],armR:[52,0,-8]}));},
 cpr(w){plinth();lying(w,.3,.25,VIC);kneel(w,-.1,-.22,0,Object.assign({},RES,{torso:40,head:25,armL:[56,0,-21],armR:[56,0,-21]}));},
 pressure(w){plinth();lying(w,-.1,.2,VIC);kneel(w,.18,-.27,0,Object.assign({},RES,{torso:40,head:28,armL:[56,0,-21],armR:[56,0,-21]}));
  bandage(w,[.18,.3,.18],[0,0,Math.PI/2],.08,.2);},
 tourniquet(w){plinth();lying(w,-.1,.2,VIC);kneel(w,.25,-.27,0,Object.assign({},RES,{torso:40,head:28,armL:[56,0,-24],armR:[56,0,-14]}));
  const t=mesh(new THREE.TorusGeometry(.1,.035,10,24),M('#D9473F',{roughness:.5}),[.08,.17,.3],w);t.rotation.y=Math.PI/2;
  rbox(.05,.05,.22,.02,'#2B2F38',[.08,.29,.3],w);},
 recovery(w){plinth();lying(w,.2,.1,Object.assign({},VIC,{armL:[100,120,0],armR:[95,40,0],legL:[0,0],legR:[70,95],head:15}),Math.PI/2);},
 spine(w){plinth();lying(w,.5,.1,VIC);kneel(w,-.88,.1,Math.PI/2,Object.assign({},RES,{torso:40,head:25,armL:[59,0,-8],armR:[59,0,-8]}));},
 helmet(w){plinth();lying(w,.5,.25,Object.assign({},VIC,{helmet:true,shirt:'#3E4A5E'}));kneel(w,-.86,.25,Math.PI/2,Object.assign({},RES,{torso:40,head:25,armL:[59,0,-4],armR:[59,0,-4]}));
  const mo=moto(w,[1.0,.15,-.75],.3);mo.scale.setScalar(.75);},
 burn(w){plinth();const v=grp(w,[-.2,.2,.35],[0,.5,0]);fig(v,Object.assign({},VIC,{torso:-8,legL:[88,0],legR:[88,0],armL:[70,0,30],armR:[15,10,8]}));
  const hp=n=>{let a=[];n.updateMatrixWorld(true);n.traverse(o=>{if(o.geometry&&o.geometry.type==='SphereGeometry'&&o.geometry.parameters.radius===.06)a.push(o);});return a.map(o=>o.getWorldPosition(new THREE.Vector3()));};
  const vh=hp(v)[0];
  const r=stand(w,vh.x+.2,vh.z-.7,-.5,Object.assign({},RES,{torso:12,head:30,armL:[55,25,-14],armR:[55,25,-18]}));
  let rh=hp(r);let m=rh[0].clone().add(rh[1]).multiplyScalar(.5);const tgt=new THREE.Vector3(vh.x,0,vh.z);r.position.add(new THREE.Vector3(tgt.x-m.x,0,tgt.z-m.z));rh=hp(r);m=rh[0].clone().add(rh[1]).multiplyScalar(.5);
  const bt=mesh(new THREE.CylinderGeometry(.055,.055,.26,14),new THREE.MeshStandardMaterial({color:'#9ED3F2',roughness:.15,transparent:true,opacity:.9}),[m.x,m.y,m.z],w);bt.rotation.z=-1.1;bt.rotation.y=-1.2;
  const top=new THREE.Vector3(vh.x,m.y-.1,vh.z);const L=top.y-vh.y;
  mesh(new THREE.CylinderGeometry(.014,.024,L,10),new THREE.MeshStandardMaterial({color:'#7EC8F2',transparent:true,opacity:.75,roughness:.1}),[vh.x,(top.y+vh.y)/2,vh.z],w);},
 blanket(w){plinth();lying(w,.0,.2,VIC);blanket(w,[.25,.17,.2]);kit(w,[-1.15,.05,-.75],.3).scale.setScalar(.8);},
 kit(w){plinth();kit(w,[-.2,.05,-.1],.15).scale.setScalar(1.25);bandage(w,[1.0,.18,.45],[0,0,Math.PI/2],.12,.18);bandage(w,[1.2,.13,-.15],[Math.PI/2,0,0],.08,.14);
  rbox(.3,.05,.22,.03,'#7FB9E6',[-1.25,.08,.6],w);
  const g=grp(w,[-1.35,.08,-.2],[0,.6,0]);const tt=mesh(new THREE.TorusGeometry(.18,.035,10,24,Math.PI*1.6),M('#D9473F'),[0,.04,0],g);tt.rotation.x=Math.PI/2;},
};
window.renderIll=(id,th,W,H)=>{T=TH[th];night=th==='D';scene=new THREE.Scene();
 const r=new THREE.WebGLRenderer({antialias:true,alpha:true,preserveDrawingBuffer:true});r.setSize(W,H);r.setPixelRatio(1);
 r.shadowMap.enabled=true;r.shadowMap.type=THREE.PCFSoftShadowMap;r.outputColorSpace=THREE.SRGBColorSpace;r.toneMapping=THREE.ACESFilmicToneMapping;r.toneMappingExposure=1.05;r.setClearColor(0,0);
 scene.add(new THREE.HemisphereLight(...T.hemi));const s=new THREE.DirectionalLight(...T.sun);s.position.set(-4,9,6);s.castShadow=true;s.shadow.mapSize.set(3072,3072);
 Object.assign(s.shadow.camera,{left:-4,right:4,top:4,bottom:-4,near:1,far:25});s.shadow.radius=6;s.shadow.bias=-.0005;scene.add(s);
 const f=new THREE.DirectionalLight(...T.fill);f.position.set(5,4,-3);scene.add(f);
 const w=grp();SC[id](w);
 const cam=new THREE.PerspectiveCamera(26,W/H,.1,100);cam.position.set(2.6,3.9,5.8);cam.lookAt(0,.12,.12);
 r.render(scene,cam);const u=r.domElement.toDataURL('image/png');r.dispose();return u;};
window.ready=true;
