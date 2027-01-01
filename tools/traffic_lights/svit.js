// Own 3D traffic lights for «Старт ПДР»: one parametric model, every signal of ПДР 8.7. No third-party art.
import * as THREE from 'three';
import {RoundedBoxGeometry} from 'three/addons/geometries/RoundedBoxGeometry.js';
import {RoomEnvironment} from 'three/addons/environments/RoomEnvironment.js';
const C={r:['#FF4D43','#FFB3A6','#4A2224'],y:['#FFB72E','#FFE9AE','#4A3A1C'],g:['#1FCB82','#B9FFDD','#173D30'],w:['#EAF0FF','#FFFFFF','#3A404B']};
const TH={L:{body:'#333B46',plate:'#FBFCFD',pole:'#9AA5B1',env:.75,key:2.6,fill:1.1,sky:['#DDE6F0','#F3F1EC'],lay:['#CBD7E3','#B9CAD3','#A9C0BF'],win:null},
 D:{body:'#3B4452',plate:'#AEB8C6',pole:'#6B7686',env:.3,key:1.25,fill:.5,sky:['#171C26','#2B3240'],lay:['#262E3B','#212A35','#1B242C'],win:'#FFD58A'}};
let T,night,phase,VD=20;
const cv=(w,h,f)=>{const c=document.createElement('canvas');c.width=w;c.height=h;f(c.getContext('2d'),w,h);return c;};
const tex=c=>{const t=new THREE.CanvasTexture(c);t.colorSpace=THREE.SRGBColorSpace;t.anisotropy=8;return t;};
// ---- symbols, drawn in a 100x100 box centred at 0 ----
const SYM={
 arrow:(g,a)=>{g.rotate(a);const p=new Path2D('M-9 36 L-9 -4 L-26 -4 L0 -36 L26 -4 L9 -4 L9 36 Z');g.lineJoin='round';g.lineWidth=5;g.stroke(p);g.fill(p);},
 both:(g,a)=>{const s=a<0?-1:1;g.scale(s,1);g.lineWidth=11;g.lineCap='butt';g.lineJoin='round';g.beginPath();g.moveTo(-15,36);g.lineTo(-15,-16);g.moveTo(-15,30);g.quadraticCurveTo(-14,13,4,13);g.lineTo(18,13);g.stroke();g.lineWidth=3;for(const q of['M-31 -14 L-15 -37 L1 -14 Z','M17 -3 L38 13 L17 29 Z']){const p=new Path2D(q);g.fill(p);g.stroke(p);}},
 x:g=>{g.lineWidth=15;g.lineCap='round';g.beginPath();g.moveTo(-28,-28);g.lineTo(28,28);g.moveTo(28,-28);g.lineTo(-28,28);g.stroke();},
 stand:g=>{g.beginPath();g.arc(0,-31,8,0,7);g.fill();g.lineCap=g.lineJoin='round';g.lineWidth=15;g.beginPath();g.moveTo(0,-12);g.lineTo(0,4);g.stroke();g.lineWidth=7;g.beginPath();g.moveTo(-7,-15);g.lineTo(-12,6);g.moveTo(7,-15);g.lineTo(12,6);g.stroke();g.lineWidth=8;g.beginPath();g.moveTo(-4,6);g.lineTo(-4.5,36);g.moveTo(4,6);g.lineTo(4.5,36);g.stroke();},
 walk:g=>{g.beginPath();g.arc(3,-31,8,0,7);g.fill();g.lineCap=g.lineJoin='round';g.lineWidth=13;g.beginPath();g.moveTo(1,-13);g.lineTo(-1,4);g.stroke();g.lineWidth=7;g.beginPath();g.moveTo(3,-15);g.lineTo(14,-4);g.lineTo(21,-6);g.moveTo(-2,-15);g.lineTo(-13,-6);g.lineTo(-14,4);g.stroke();g.lineWidth=8;g.beginPath();g.moveTo(1,6);g.lineTo(11,18);g.lineTo(14,35);g.moveTo(-2,6);g.lineTo(-6,21);g.lineTo(-18,33);g.stroke();},
 num:(g,a)=>{const S={0:'abcdef',1:'bc',2:'abged',3:'abgcd',4:'fgbc',5:'afgcd',6:'afgedc',7:'abc',8:'abcdefg',9:'abcdfg'};const P={a:[2,0,18,0],b:[20,2,20,20],c:[20,24,20,42],d:[2,44,18,44],e:[0,24,0,42],f:[0,2,0,20],g:[2,22,18,22]};g.lineCap='round';g.lineWidth=6.5;[...a].forEach((d,i)=>{for(const s of S[d]){const q=P[s],x=i?6:-27;g.beginPath();g.moveTo(x+q[0],q[1]-22);g.lineTo(x+q[2],q[3]-22);g.stroke();}});},
};
const N=512;
// lit: whole lens glows; sym: glowing symbol on black; over: black contour arrow on the lens
function face(o){const [c,hi,dk]=C[o.c];return cv(N,N,(g)=>{const R=N/2;
  const sym=(col,blur)=>{g.save();g.translate(R,R);g.scale(N/100*(o.sq?.86:1),N/100*(o.sq?.86:1));g.fillStyle=g.strokeStyle=col;if(blur){g.shadowColor=c;g.shadowBlur=blur;}SYM[o.sym||o.over](g,o.a);g.restore();};
  // contour only: the shape spread by the line width, minus the shape itself
  const contour=col=>{const a=cv(N,N,k=>{k.translate(R,R);k.scale(N/100,N/100);k.fillStyle=k.strokeStyle='#000';SYM[o.over](k,o.a);});const b=cv(N,N,k=>{for(let i=0;i<48;i++)k.drawImage(a,Math.cos(i*Math.PI/24)*24,Math.sin(i*Math.PI/24)*24);k.globalCompositeOperation='source-in';k.fillStyle=col;k.fillRect(0,0,N,N);k.globalCompositeOperation='destination-out';k.drawImage(a,0,0);});g.drawImage(b,0,0);};
  if(o.sym){g.fillStyle='#0E1116';g.fillRect(0,0,N,N);if(o.on){sym(c,60);sym(c,22);}else if(!o.sq)sym(dk);}
  else{const q=g.createRadialGradient(R,R*.86,0,R,R,R);if(o.on){q.addColorStop(0,hi);q.addColorStop(.42,c);q.addColorStop(.88,c);q.addColorStop(1,dk);}else{q.addColorStop(0,dk);q.addColorStop(1,'#14181D');}g.fillStyle=q;g.fillRect(0,0,N,N);}
  // LED grid
  g.globalCompositeOperation=o.on?'soft-light':'overlay';g.fillStyle=o.on?'rgba(255,255,255,.55)':'rgba(255,255,255,.13)';for(let y=0;y<30;y++)for(let x=0;x<30;x++){g.beginPath();g.arc((x+(y%2)/2+.25)*N/29,(y+.5)*N/30,N/92,0,7);g.fill();}
  g.globalCompositeOperation='source-over';if(o.over)contour(o.on?'#15181D':'#050607');
  if(!o.sq){const q=g.createLinearGradient(0,N*.04,0,N*.42);const k=o.on?(o.sym?.16:.3):.26;q.addColorStop(0,`rgba(255,255,255,${k})`);q.addColorStop(1,'rgba(255,255,255,0)');g.fillStyle=q;g.beginPath();g.ellipse(R,N*.25,N*.34,N*.2,0,0,7);g.fill();const e=g.createRadialGradient(R,R,N*.36,R,R,R);e.addColorStop(0,'rgba(0,0,0,0)');e.addColorStop(1,'rgba(0,0,0,.32)');g.fillStyle=e;g.fillRect(0,0,N,N);}});}
function lensGeo(r){const g=new THREE.RingGeometry(0.0001,r,72,14);const p=g.attributes.position;for(let i=0;i<p.count;i++){const d=Math.hypot(p.getX(i),p.getY(i))/r;p.setZ(i,.13*r*(1-d*d));}g.computeVertexNormals();return g;}
function rrect(w,h,r){const s=new THREE.Shape();const x=-w/2,y=-h/2;s.moveTo(x+r,y);s.lineTo(x+w-r,y);s.absarc(x+w-r,y+r,r,-Math.PI/2,0);s.lineTo(x+w,y+h-r);s.absarc(x+w-r,y+h-r,r,0,Math.PI/2);s.lineTo(x+r,y+h);s.absarc(x+r,y+h-r,r,Math.PI/2,Math.PI);s.lineTo(x,y+r);s.absarc(x+r,y+r,r,Math.PI,Math.PI*1.5);return s;}
const halo=c=>tex(cv(256,256,g=>{const q=g.createRadialGradient(128,128,20,128,128,128);q.addColorStop(0,c+'CC');q.addColorStop(.35,c+'55');q.addColorStop(1,c+'00');g.fillStyle=q;g.fillRect(0,0,256,256);}));
const M=(c,o={})=>new THREE.MeshPhysicalMaterial({color:c,roughness:.48,clearcoat:.25,clearcoatRoughness:.4,...o});
const S=1.16,GAP=1.2; // section size and pitch
function visor(r){ // hood with real thickness, longer at the top
  const g=new THREE.CylinderGeometry(r*1.1,r*1.13,.62,64,10,true,0,Math.PI*1.3);const p=g.attributes.position;
  for(let i=0;i<p.count;i++){const a=Math.atan2(p.getX(i),p.getZ(i));let t=(p.getY(i)+.31)/.62;let k=(g.attributes.uv.getX(i)-.5)*2;const len=.62*(1-.72*k*k);p.setY(i,t*len);}
  g.rotateY(Math.PI*.35);g.rotateX(Math.PI/2);g.computeVertexNormals();return g;}
function section(G,o){const r=o.r||.47,x=o.x*GAP,y=o.y*GAP,s=o.r?o.r*2.45:S;
  const on=o.on&&!(o.fl&&phase==='off')&&!(o.alt===1&&phase==='off')&&!(o.alt===2&&phase!=='off');
  const bx=new THREE.Mesh(new RoundedBoxGeometry(s,s,.62,5,.13),M(T.body));bx.position.set(x,y,0);bx.castShadow=bx.receiveShadow=true;G.add(bx);
  const q={...o,on};const f=tex(face(q));let lens;
  const mat=new THREE.MeshBasicMaterial({map:f,toneMapped:false});
  if(o.sq){const sh=rrect(s*.84,s*.84,.1);const g=new THREE.ShapeGeometry(sh,10);const p=g.attributes.position,u=g.attributes.uv;for(let i=0;i<p.count;i++)u.setXY(i,p.getX(i)/(s*.84)+.5,p.getY(i)/(s*.84)+.5);lens=new THREE.Mesh(g,mat);lens.position.set(x,y,.325);}
  else{lens=new THREE.Mesh(lensGeo(r),mat);lens.position.set(x,y,.315);
    const ring=new THREE.Mesh(new THREE.TorusGeometry(r*1.03,r*.055,14,72),M('#1E242C',{roughness:.35}));ring.position.set(x,y,.32);G.add(ring);
    if(!o.nov){const v=new THREE.Mesh(visor(r),M(night?'#2E3642':'#262D36',{side:THREE.DoubleSide,roughness:.55}));v.position.set(x,y,.3);v.castShadow=true;G.add(v);}}
  G.add(lens);
  if(on){const c=C[o.c][0];const h=new THREE.Mesh(new THREE.PlaneGeometry(r*(o.sym?3.6:4.6),r*(o.sym?3.6:4.6)),new THREE.MeshBasicMaterial({map:halo(c),transparent:true,depthTest:false,depthWrite:false,opacity:night?(o.sym?.34:.48):(o.sym?.2:.34),blending:night?THREE.AdditiveBlending:THREE.NormalBlending,toneMapped:false}));h.position.set(x,y,.75);h.renderOrder=5;G.add(h);
    const l=new THREE.PointLight(c,night?2.6:1.1,2.6,1.6);l.position.set(x,y-.12,.95);G.add(l);}
  if(o.fl||o.alt){ // flashing mark: short rays beside the section
    const c=C[o.c][0]==='#EAF0FF'?(night?'#EAF0FF':'#7D8CA6'):C[o.c][0];const m=new THREE.MeshBasicMaterial({color:c,toneMapped:false,transparent:true,opacity:on?1:.28});
    for(const a of (o.rays||[-.42,0,.42,Math.PI-.42,Math.PI,Math.PI+.42])){const b=new THREE.Mesh(new THREE.ShapeGeometry(rrect(.2,.062,.031),6),m);const R=s*.5+.34;b.position.set(x+Math.cos(a)*R,y+Math.sin(a)*R,.1);b.rotation.z=a;G.add(b);}}
}
// h: {at:[x,y], s:[sections], pole:'down'|'top'|'none', scale, yaw}
function head(scene,h){const G=new THREE.Group();
  const pm=M(T.plate,{roughness:.6});for(const o of h.s){const s=(o.r?o.r*2.45:S)+.3;const b=new THREE.Mesh(new RoundedBoxGeometry(s,s,.07,4,.034),pm);const e=new THREE.ExtrudeGeometry(rrect(s,s,.24),{depth:.05,bevelEnabled:true,bevelSize:.015,bevelThickness:.015,bevelSegments:3,curveSegments:16});b.geometry=e;b.position.set(o.x*GAP,o.y*GAP,-.3);b.castShadow=b.receiveShadow=true;G.add(b);}
  for(const o of h.s)section(G,o);
  if(h.plate){const c=tex(cv(512,512,(g,w)=>{g.fillStyle='#fff';g.fillRect(0,0,w,w);g.strokeStyle='#5C6876';g.lineWidth=14;g.strokeRect(24,24,w-48,w-48);g.translate(w/2,w/2);g.scale(w/112,w/112);g.fillStyle=g.strokeStyle='#14A265';SYM.arrow(g,Math.PI/2*(h.plate.a||1));}));
    const b=new THREE.Mesh(new RoundedBoxGeometry(1.12,1.12,.07,4,.034),[M('#E9EDF1'),M('#E9EDF1'),M('#E9EDF1'),M('#E9EDF1'),new THREE.MeshBasicMaterial({map:c,color:night?'#DDE3EC':'#fff',toneMapped:false}),M('#ccc')]);b.position.set(h.plate.x*GAP,h.plate.y*GAP,.12);b.castShadow=true;G.add(b);
    const br=new THREE.Mesh(new THREE.BoxGeometry(.5,.1,.06),M(T.pole));br.position.set(h.plate.x*GAP-.6*Math.sign(h.plate.x),h.plate.y*GAP,-.1);G.add(br);}
  const pol=(x,y0,y1,stripe)=>{const L=y1-y0;const m=stripe?new THREE.MeshStandardMaterial({map:tex(cv(8,256,(g)=>{for(let i=0;i<8;i++){g.fillStyle=i%2?'#2A3038':'#F4F6F8';g.fillRect(0,i*32,8,32);}})),roughness:.6}):M(T.pole,{metalness:.35,roughness:.4});const p=new THREE.Mesh(new THREE.CylinderGeometry(.13,.13,L,28),m);p.position.set(x,(y0+y1)/2,-.5);p.castShadow=p.receiveShadow=true;G.add(p);};
  if(h.pole==='down')pol((h.px||0)*GAP,-9,h.top??1.5,h.stripe);
  if(h.pole==='top'){pol(0,0,9);}
  if(h.cross){const t=tex(cv(512,64,(g)=>{g.fillStyle='#fff';g.fillRect(0,0,512,64);g.fillStyle='#E0433C';for(const x of[0,176,288,464])g.fillRect(x,0,48,64);g.strokeStyle='#E0433C';g.lineWidth=8;g.strokeRect(0,0,512,64);}));for(const a of[.5,-.5]){const b=new THREE.Mesh(new RoundedBoxGeometry(2.5,.34,.05,3,.02),new THREE.MeshStandardMaterial({map:t,roughness:.55,emissive:'#fff',emissiveMap:t,emissiveIntensity:night?.25:.05}));b.position.set(0,h.cross,-.32+a*.08);b.rotation.z=a;b.castShadow=true;G.add(b);}}
  G.position.set(h.at[0],h.at[1],0);G.rotation.y=(h.yaw??-.22)-Math.atan(h.at[0]/VD)*.8;G.scale.setScalar(h.scale||1);scene.add(G);return G;}
// misty street behind the lights: own painted backdrop, out of focus
function backdrop(g,w,h,seed){let s=seed*9301+49297;const rnd=()=>(s=(s*9301+49297)%233280)/233280;
  const q=g.createLinearGradient(0,0,0,h);q.addColorStop(0,T.sky[0]);q.addColorStop(1,T.sky[1]);g.fillStyle=q;g.fillRect(0,0,w,h);
  const sx=w*(.2+.6*rnd()),sun=g.createRadialGradient(sx,h*.34,0,sx,h*.34,h*.75);sun.addColorStop(0,night?'rgba(120,138,178,.34)':'rgba(255,255,255,.95)');sun.addColorStop(1,'rgba(255,255,255,0)');g.fillStyle=sun;g.fillRect(0,0,w,h);
  T.lay.forEach((c,i)=>{g.save();g.filter=`blur(${(13-i*3)*w/1140}px)`;g.fillStyle=c;const base=h*(.66+i*.13);g.fillRect(-50,base,w+100,h);
    for(let x=-40;x<w+40;){const k=rnd();if(i<2&&k<.6){const bw=w*(.06+.07*rnd()),bh=h*(.12+.26*rnd())*(1-i*.25);g.fillRect(x,base-bh,bw,bh+4);if(rnd()>.5){g.beginPath();g.moveTo(x-6,base-bh);g.lineTo(x+bw/2,base-bh-h*.07);g.lineTo(x+bw+6,base-bh);g.fill();}
      if(T.win){g.fillStyle=T.win;g.globalAlpha=.5;for(let a=0;a<3;a++)for(let b=0;b<3;b++)if(rnd()>.55)g.fillRect(x+bw*(.16+.27*a),base-bh+h*(.03+.06*b),bw*.13,h*.028);g.globalAlpha=1;g.fillStyle=c;}x+=bw+w*.015;}
     else{const r=h*(.06+.06*rnd());g.beginPath();g.ellipse(x+r,base-r*.7,r,r*1.25,0,0,7);g.fill();x+=r*1.45;}}
    g.restore();const f=g.createLinearGradient(0,base-h*.1,0,base+h*.25);f.addColorStop(0,'rgba(255,255,255,0)');f.addColorStop(1,night?'rgba(70,84,108,.16)':'rgba(255,255,255,.4)');g.fillStyle=f;g.fillRect(0,base-h*.1,w,h);});
}
const v3=(a,b,c)=>[{x:0,y:1,c:'r',...a},{x:0,y:0,c:'y',...b},{x:0,y:-1,c:'g',...c}];
const on={on:1},U=-Math.PI/2,RR=Math.PI/2;
const dn={pole:'down'};
const sec=(x,o)=>({x:x*1.0,y:-1,c:'g',sym:'arrow',a:x*RR,...o});
const PICS={
 '8.7':{seed:3,w:10.6,h:[{at:[-4.05,.3],s:[...v3(on),sec(1,on)],...dn},{at:[-.5,1.45],s:[{x:-1,y:0,c:'r'},{x:0,y:0,c:'y'},{x:1,y:0,c:'g',on:1}],pole:'top',scale:.88},{at:[-.5,-.95],s:[-.62,.62].map((x,i)=>({x,y:0,sq:1,nov:1,c:i?'g':'r',sym:i?'arrow':'x',a:Math.PI,on:1})),pole:'none',scale:.88},{at:[2.05,-.2],s:[{x:0,y:.5,c:'r',sym:'stand'},{x:0,y:-.5,c:'g',sym:'walk',on:1}],...dn,top:.6,scale:.9},{at:[4.0,.75],s:[[-.72,.36,1],[0,.36],[.72,.36],[0,-.38,1]].map(([x,y,o])=>({x,y,r:.34,nov:1,c:'w',on:o})),...dn,top:.5,scale:.84}]},
 '8.7.1':{seed:7,w:8.2,h:[{at:[-2,0],s:v3(on),...dn},{at:[1.7,.3],s:[{x:-1,y:0,c:'r',on:1},{x:0,y:0,c:'y'},{x:1,y:0,c:'g'}],pole:'top'}]},
 '8.7.2':{seed:12,w:8.2,h:[{at:[-2.5,0],s:[...v3({},{},on),sec(1,on)],...dn},{at:[1.95,0],s:[...v3({},{},on),sec(-1,on),sec(1,on)],...dn}]},
 '8.7.3-1':{seed:21,w:8.6,h:[v3({},{},on),v3({},on),v3(on),v3(on,on)].map((s,i)=>({at:[-3.05+i*2.05,0],s,...dn}))},
 '8.7.3-b':{seed:5,w:8.2,h:[[U,'arrow'],[0,'arrow'],[1,'both']].map(([a,n],i)=>({at:[-2.6+i*2.6,0],s:v3({sym:n,a},{sym:n,a},{sym:n,a,on:1}),...dn}))},
 '8.7.3-b2':{seed:33,w:8.2,h:[{at:[-1.4,0],s:[...v3({},{},on),sec(-1,on)],...dn},{at:[1.75,0],s:[...v3({},{},on),sec(1,on)],...dn}]},
 '8.7.3-v':{seed:14,fl:1,w:8.2,h:[{at:[-1.7,0],s:v3({},{},{on:1,fl:1}),...dn},{at:[1.7,0],s:v3({},{c:'g',sym:'num',a:'03',on:1},{on:1,fl:1}),...dn}]},
 '8.7.3-h':{seed:41,w:8.8,h:[{at:[-2.75,0],s:[...v3({},{},{on:1,over:'arrow',a:0}),sec(1)],...dn},{at:[2.3,0],s:[...v3({},{},{on:1,over:'both',a:1}),sec(-1)],...dn}]},
 '8.7.3-d':{seed:9,fl:1,w:8.2,h:[{at:[-2.3,0],s:v3({},{on:1,fl:1}),...dn},{at:[1.7,.45],s:[{x:-.55,y:0,c:'y',on:1,fl:1,rays:[Math.PI-.42,Math.PI,Math.PI+.42]},{x:.55,y:0,c:'y',on:1,fl:1,rays:[-.42,0,.42]}],...dn,top:.4}]},
 '8.7.3-e':{seed:17,fl:1,w:8.2,h:[{at:[-2.3,0],s:v3({on:1,fl:1}),...dn},{at:[1.7,.45],s:[{x:-.55,y:0,c:'r',on:1,fl:1,rays:[Math.PI-.42,Math.PI,Math.PI+.42]},{x:.55,y:0,c:'r',on:1,fl:1,rays:[-.42,0,.42]}],...dn,top:.4}]},
 '8.7.3-e2':{seed:26,w:8.2,h:[{at:[-2.3,0],s:[...v3(on),sec(1,on)],...dn},{at:[1.5,0],s:[...v3({},on),sec(1,on)],...dn}]},
 '8.7.3-e3':{seed:38,w:8.2,h:[{at:[-2.3,0],s:v3(on),plate:{x:1.17,y:1,a:1},...dn},{at:[2.3,0],s:v3(on),plate:{x:-1.17,y:1,a:-1},...dn}]},
 '8.7.3-zh':{seed:45,w:8.2,h:[{at:[-1.7,0],s:v3({on:1,over:'both',a:1},{over:'both',a:1},{sym:'both',a:1}),...dn},{at:[1.7,0],s:v3({over:'both',a:1},{on:1,over:'both',a:1},{sym:'both',a:1}),...dn}]},
 '8.7.3-z':{seed:29,w:8.2,h:[{at:[-2.3,0],s:[...v3(on),sec(1)],...dn},{at:[1.5,0],s:[...v3({},{},on),sec(1)],...dn}]},
 '8.7.4':{seed:50,w:8.9,beam:1,h:[['r','x',0,1],['g','arrow',Math.PI,1],['y','arrow',Math.PI*.75,1],['r','x',0,0]].map(([c,sym,a,o],i)=>({at:[-3.2+i*2.13,-.35],s:[{x:0,y:0,c,sym,a,on:o,sq:1,nov:1,r:.7}],pole:'none',yaw:-.2}))},
 '8.7.5':{seed:55,w:9.4,h:['1111','1101','0101','0111','0011','1001','1011','1110'].map((b,i)=>({at:[-3.3+(i%4)*2.2,1.1-(i>>2)*2.25],s:[[-.68,.34],[0,.34],[.68,.34],[0,-.36]].map(([x,y],k)=>({x,y,r:.33,nov:1,c:'w',on:+b[k]})),pole:'none',scale:.8,yaw:-.22}))},
 '8.7.6':{seed:60,fl:1,w:8.8,h:[0,1].map(k=>({at:[-2.2+k*4.4,-.55],s:[{x:0,y:.55,r:.36,c:'w',on:k,...(k?{fl:1,rays:[-.1,.35,Math.PI+.1,Math.PI-.35]}:{})},{x:-.6,y:-.45,c:'r',on:!k,...(k?{}:{alt:1,rays:[Math.PI-.42,Math.PI,Math.PI+.42]})},{x:.6,y:-.45,c:'r',on:!k,...(k?{}:{alt:2,rays:[-.42,0,.42]})}],cross:2.05,top:2.2,stripe:1,...dn}))},
 '8.7.7':{seed:66,w:8.2,h:[0,1].map(k=>({at:[-1.6+k*3.2,.1],s:[{x:0,y:.5,c:'r',sym:'stand',on:!k},{x:0,y:-.5,c:'g',sym:'walk',on:k}],...dn,top:.8,scale:1.3}))},
};
// insets of road scenes: exactly the old callout boxes, so the leader line still fits
const inset=(k,bw,bh,w,cx,h,o={})=>{PICS['i-'+k]={seed:70,w,cx,box:[bw,bh],h:[{at:[0,0],yaw:-.12,...dn,...h}],...o};};
for(const [k,q] of Object.entries({r:v3(on),g:v3({},{},on),y:v3({},on),gl:v3({sym:'arrow',a:U},{sym:'arrow',a:U},{sym:'arrow',a:U,on:1})}))inset(k,74,176,2,0,{s:q});
inset('rs',120,176,3.05,.6,{s:[...v3(on),sec(1,on)]});
inset('rt',120,176,3.1,.62,{s:v3(on),plate:{x:1.14,y:1,a:1}});
inset('ped',74,150,2,0,{s:[{x:0,y:.5,c:'r',sym:'stand'},{x:0,y:-.5,c:'g',sym:'walk',on:1}],top:.6});
inset('rail',150,120,3.5,0,{s:[{x:0,y:.55,r:.36,c:'w'},{x:-.5,y:-.4,c:'r',on:1},{x:.5,y:-.4,c:'r',on:1}],top:0});
inset('rev',190,96,3.9,0,{s:[{x:-.8,y:0,c:'r',sym:'x',on:1,sq:1,nov:1,r:.6},{x:.8,y:0,c:'g',sym:'arrow',a:Math.PI,on:1,sq:1,nov:1,r:.6}],pole:'none'});
// «Словник»: one picture per kind of light
const G=(k,src,o={})=>{PICS['g-'+k]={...PICS[src],fl:0,gl:1,...o};};
G('sektsiia','8.7.3-e2');G('revers','8.7.4');G('tramsvitlo','8.7.5');G('pishsvitlo','8.7.7');G('pereizdsvitlo','8.7.6');G('tablychka','8.7.3-e3');
window.ids=()=>Object.keys(PICS).map(k=>[k,!!PICS[k].fl]);
let R,envT;
window.draw=(id,th,ph='on',pr=2,W=1140,H=660)=>{T=TH[th];night=th==='D';phase=ph;const P=PICS[id];if(P.box){W=P.box[0]*1.5;H=P.box[1]*1.5;pr=3;}let pw=P.w;if(P.gl){W=936;H=510;pw=P.w*1.063;}
  if(!R){R=new THREE.WebGLRenderer({antialias:true,alpha:true,preserveDrawingBuffer:true});R.shadowMap.enabled=true;R.shadowMap.type=THREE.PCFSoftShadowMap;R.toneMapping=THREE.NeutralToneMapping;envT=new THREE.PMREMGenerator(R).fromScene(new RoomEnvironment(),.04).texture;}
  R.setPixelRatio(pr);R.setSize(W,H,false);R.setClearColor(0,0);
  const sc=new THREE.Scene();sc.environment=envT;sc.environmentIntensity=T.env;
  const k=new THREE.DirectionalLight(night?'#C9D8FF':'#FFF6E8',T.key);k.position.set(-5,8,9);k.castShadow=true;k.shadow.mapSize.set(2048,2048);Object.assign(k.shadow.camera,{left:-7,right:7,top:6,bottom:-6,near:1,far:30});k.shadow.bias=-.0006;k.shadow.normalBias=.03;k.shadow.radius=5;sc.add(k);
  const f=new THREE.DirectionalLight(night?'#8FA6E0':'#DCE8FF',T.fill);f.position.set(8,1,4);sc.add(f);const rim=new THREE.DirectionalLight(night?'#A9BEFF':'#fff',night?1.6:1);rim.position.set(6,5,-7);sc.add(rim);
  VD=pw*H/W/2/Math.tan(11*Math.PI/180);P.h.forEach(h=>head(sc,h));
  if(P.beam){for(const y of[.95,1.45]){const b=new THREE.Mesh(new THREE.CylinderGeometry(.09,.09,20,20),M(T.pole,{metalness:.35,roughness:.4}));b.rotation.z=Math.PI/2;b.position.set(0,y,-.55);b.castShadow=true;sc.add(b);}for(let x=-9;x<9;x+=.9){const b=new THREE.Mesh(new THREE.CylinderGeometry(.045,.045,1.03,10),M(T.pole));b.position.set(x+.45,1.2,-.55);b.rotation.z=(Math.round(x/.9)%2?1:-1)*1.06;sc.add(b);}
    for(const h of P.h){const b=new THREE.Mesh(new THREE.BoxGeometry(.16,.9,.12),M(T.pole));b.position.set(h.at[0],.85,-.42);sc.add(b);}}
  const fov=22,dist=VD,cs=Math.min(1,H/W*pw/4.6);const cam=new THREE.PerspectiveCamera(fov,W/H,.5,80);cam.position.set(P.cx||0,-1.6*cs,dist);cam.lookAt(P.cx||0,0,0);
  R.render(sc,cam);
  const out=cv(W*pr,H*pr,(g,w,h)=>{backdrop(g,w,h,P.seed);g.drawImage(R.domElement,0,0);});
  sc.traverse(o=>{if(o.geometry)o.geometry.dispose();if(o.material)[].concat(o.material).forEach(m=>{for(const k of['map','emissiveMap'])m[k]&&m[k].dispose();m.dispose();});});
  return out.toDataURL('image/png');};
window.ready=true;
