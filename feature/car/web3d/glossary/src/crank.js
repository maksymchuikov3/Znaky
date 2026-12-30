// Four cylinders in a row with the timing drive, a boxer engine, and the terms shown on them. Crank axis = z, its front end looks at +z.
import {TAU, clamp} from './bench.js';
import {smooth} from './kit.js';
import {cylinder, piston, conrod, web, cam, pinY, R, L} from './engine.js';
const PI = Math.PI, GAP = 2.2, PH = [0, PI, PI, 0], FIRE = [0, 3 * PI, PI, 2 * PI], FRONT = 1.75, CX = .95, CY = 6.75, PITCH = TAU * .42 / 14;

/** Closed path round pulleys [x, y, r] (clockwise): points, length and `at(s)` → [x, y, angle]. */
function wrap(W) {
  const seg = [], n = W.length, T = W.map((a, i) => { const b = W[(i + 1) % n], dx = b[0] - a[0], dy = b[1] - a[1], d = Math.hypot(dx, dy), q = Math.atan2(dy, dx) + Math.acos((a[2] - b[2]) / d); return q; });
  W.forEach((w, i) => { const from = T[(i + n - 1) % n], to = T[i]; let sw = from - to; while (sw < 0) sw += TAU; while (sw >= TAU) sw -= TAU; seg.push({w, from, sw, len: sw * w[2]}); const b = W[(i + 1) % n], c = Math.cos(to), s = Math.sin(to), p = [w[0] + w[2] * c, w[1] + w[2] * s], q = [b[0] + b[2] * c, b[1] + b[2] * s]; seg.push({p, q, len: Math.hypot(q[0] - p[0], q[1] - p[1])}); });
  const length = seg.reduce((a, s) => a + s.len, 0);
  return {length, at(s) { s = (s % length + length) % length; for (const g of seg) { if (s <= g.len) { if (g.w) { const a = g.from - s / g.w[2]; return [g.w[0] + g.w[2] * Math.cos(a), g.w[1] + g.w[2] * Math.sin(a), a - PI / 2]; } const u = s / g.len; return [g.p[0] + (g.q[0] - g.p[0]) * u, g.p[1] + (g.q[1] - g.p[1]) * u, Math.atan2(g.q[1] - g.p[1], g.q[0] - g.p[0])]; } s -= g.len; } return this.at(0); }};
}
function drive(k, belt, mat, parent, W, inner = mat) {
  const P = wrap(W), n = Math.round(P.length / PITCH), step = P.length / n, q = new k.THREE.Object3D(), sets = [];
  const inst = (geo, count, offset, every, lift, z = 0, mt = mat) => { const m = new k.THREE.InstancedMesh(geo, mt, count); m.frustumCulled = false; m.castShadow = true; parent.add(m); sets.push({m, count, offset, every, lift, z}); };
  const B = k.THREE.BoxGeometry;
  if (belt) {
    const N = 220, pos = [], idx = [], h = .24; for (let i = 0; i <= N; i++) { const [x, y, a] = P.at(P.length * i / N), nx = -Math.sin(a), ny = Math.cos(a); for (const [l, z] of [[.01, h], [.075, h], [.075, -h], [.01, -h]]) pos.push(x + nx * l, y + ny * l, z); }
    for (let i = 0; i < N; i++) for (let j = 0; j < 4; j++) { const a = i * 4 + j, b = i * 4 + (j + 1) % 4; idx.push(a, a + 4, b, b, a + 4, b + 4); }
    let g = new k.THREE.BufferGeometry(); g.setAttribute('position', new k.THREE.Float32BufferAttribute(pos, 3)); g.setIndex(idx); g = g.toNonIndexed(); g.computeVertexNormals(); const m = k.add(g, mat.clone(), 0, 0, 0, parent); m.material.side = k.THREE.DoubleSide; inst(new B(.085, .09, .46), n, 0, 1, -.02);
  } else { const l = Math.ceil(n / 2); for (const z of [-.13, .13]) inst(new B(PITCH * 1.35, .13, .045), l, 0, 2, 0, z); for (const z of [-.075, .075]) inst(new B(PITCH * 1.35, .13, .045), l, 1, 2, 0, z, inner); inst(new k.THREE.CylinderGeometry(.04, .04, .34, 8).rotateX(PI / 2), n, .5, 1, 0, 0, inner); }
  return s => { for (const {m, count, offset, every, lift, z} of sets) { for (let i = 0; i < count; i++) { const [x, y, a] = P.at(s + (i * every + offset) * step); q.position.set(x - Math.sin(a) * lift, y + Math.cos(a) * lift, z); q.rotation.z = a; q.updateMatrix(); m.setMatrixAt(i, q.matrix); } m.instanceMatrix.needsUpdate = true; } };
}

function inline4(k, focus, {belt = false, timing = true, head = true, balance = false, sleeves = true, turn = -.95} = {}) {
  const m = (n, d) => [].concat(focus).includes(n) ? k.accent : d, root = k.group(), {THREE} = k, Pi = [], Co = [], glow = []; root.rotation.y = turn; root.position.set(3.4 * Math.sin(turn), 0, 3.4 * Math.cos(turn)); const mid = k.group(root, 0, 0, 0), K = k.group(root), crank = m('crank', k.cast), jour = m('crank', k.steel);
  PH.forEach((ph, i) => {
    const z = -i * GAP, g = k.group(K, 0, 0, z); g.rotation.z = -ph; web(k, crank, .56, .3, g); web(k, crank, -.26, .3, g); k.rod(.25, .62, jour, 0, R, 0, g, 'z'); k.rod(.36, .75, jour, 0, 0, .9, g, 'z');
    const p = piston(k, m('piston', k.alu), root); p.position.z = z; Pi.push(p); Co.push(conrod(k, m('rod', k.steel), root)); Co[i].position.z = z;
    if (sleeves) { const s = k.add(new THREE.CylinderGeometry(1.03, 1.03, 3.1, 40, 1, true), k.glass(k.T.blue, k.dark ? .16 : .13, THREE.DoubleSide), 0, 2.9, z, mid); s.renderOrder = 2; for (const y of [1.35, 4.45]) k.ring(1.0, 1.1, .1, k.alu, 0, y, z, mid, 'y'); }
    const f = k.add(new THREE.CylinderGeometry(.97, .97, 1, 32), k.lit('#FFA552'), 0, 0, z, root); f.renderOrder = 3; glow.push(f);
  });
  k.rod(.36, .9, jour, 0, 0, -3 * GAP - .9, K, 'z'); k.rod(.22, 1.1, jour, 0, 0, 1.6, K, 'z'); const fz = -3 * GAP - 1.5;
  const fly = k.group(K, 0, 0, fz); k.ring(.36, 1.75, .3, m('fly', k.steel), 0, 0, 0, fly, 'z', .05); const rg = k.gear(72, 1.82 * 2 / 72, .16, m('fly', k.cast), {web: false, bore: 1.7}); rg.position.z = .02; fly.add(rg); k.ring(.2, .62, .4, m('fly', k.cast), 0, 0, 0, fly); for (let i = 0; i < 6; i++) k.rod(.075, .5, k.black, Math.cos(i * TAU / 6) * .46, Math.sin(i * TAU / 6) * .46, 0, fly, 'z', .075, 12); for (let i = 0; i < 6; i++) k.rod(.09, .36, k.black, Math.cos(i * TAU / 6 + .3) * 1.45, Math.sin(i * TAU / 6 + .3) * 1.45, 0, fly, 'z', .09, 12);
  const cams = [], valves = [], spr = []; let run = () => {};
  if (head) {
    for (const s of [-1, 1]) {
      const g = k.group(root, s * CX, CY, 0), cm = m(s < 0 ? 'camIn' : 'camEx', m('cam', k.steel)); k.rod(.16, 3 * GAP + 2.7, cm, 0, 0, -3 * GAP / 2 + .45, g, 'z'); cams.push(g); const lean = -s * .2;
      PH.forEach((ph, i) => { const lob = k.group(g, 0, 0, -i * GAP); cam(k, cm, lob, .36); const peak = s < 0 ? .525 * PI : 3.475 * PI; lob.rotation.z = (FIRE[i] + peak) / 2 + PI + (-lean); k.rod(.24, .16, cm, 0, 0, .55 - i * GAP, g, 'z');
        const v = k.group(root, s * (CX - .46), 4.52, -i * GAP); v.rotation.z = lean; const in1 = k.group(v), vm = m('valve', k.steel), V = THREE.Vector2; k.add(new THREE.LatheGeometry([[0, 0], [.4, 0], [.42, .05], [.3, .14], [.1, .34], [.055, .5], [.055, 1.8], [0, 1.8]].map(p => new V(...p)), 24), vm, 0, 0, 0, in1); k.rod(.26, .2, vm, 0, 1.87, 0, in1); k.bake(in1); valves.push([in1, i, s]); const q = k.spring(.19, .032, 5, .5, m('valve', k.black), v); q.position.y = 1.22; spr.push(q); });
      k.bake(g);
    }
    if (timing) {
      const w = m('wheel', k.steel), bm = belt ? (focus.includes('belt') ? k.M(k.T.accent, {roughness: .8}) : k.rubber) : m('chain', k.black), wheel = (n, r, parent) => { const g = k.gear(n, r * 2 / n, belt ? .4 : .13, w, {bore: .16, web: r > .75}); g.position.z = FRONT - (parent === K ? 0 : 0); parent.add(g); return g; };
      wheel(14, .42, K); cams.forEach(g => wheel(28, .84, g)); const T = k.group(root, 0, 0, FRONT); run = drive(k, belt, bm, T, [[0, 0, .42], [-CX, CY, .84], [CX, CY, .84]]);
    }
  }
  k.bake(K); let bal = [];
  if (balance) bal = [-1, 1].map(s => { const g = k.group(root, s * 1.25, -1.75, 0), a = m('bal', k.steel); k.rod(.2, 3 * GAP + 1.6, a, 0, 0, -3 * GAP / 2, g, 'z'); for (const z of [-GAP * .5, -GAP * 2.5]) { const h = new THREE.Shape(); h.absarc(0, 0, .58, PI, TAU); h.closePath(); k.plate(h, 1.9, a, 0, .06, z + .95, g, .05); } const e = k.gear(20, .06, .22, a, {web: false}); e.position.z = .6; g.add(e); return g; });
  const O = [0, 0, 0, 0];
  function set(a, fire = 0) {
    a = (a % (4 * PI) + 4 * PI) % (4 * PI); K.rotation.z = -a;
    PH.forEach((ph, i) => { const b = a + ph, y = pinY(b); Pi[i].position.y = y; Co[i].position.set(R * Math.sin(b), R * Math.cos(b), -i * GAP); Co[i].rotation.z = Math.asin(R * Math.sin(b) / L); const q = ((a + FIRE[i]) / PI) % 4, pw = q >= 2 && q < 3 ? q - 2 : -1, f = glow[i], on = pw >= 0 && fire > 0; f.visible = on; if (on) { const top = 4.45, c = y + .4, h = Math.max(.05, top - c); f.scale.y = h; f.position.y = c + h / 2; f.material.opacity = fire * .75 * (1 - pw) ** 1.3 * clamp(pw * 12); } O[i] = q; });
    cams.forEach(g => { g.rotation.z = -a / 2; }); valves.forEach(([v, i, s], j) => { const q = O[i], c = s < 0 ? .525 : 3.475; let d = Math.abs(q - c); d = Math.min(d, 4 - d); const l = d < .62 ? Math.cos(d / .62 * PI / 2) ** 2 * .3 : 0; v.position.y = -l; spr[j].len(.55 - l); }); run(a * .42); bal.forEach((g, i) => { g.rotation.z = (i ? 2 : -2) * a; });
  }
  return {root, set, K, cams, fly, mid};
}
const spin = (focus, camera, o = {}, dur = 6, turns = 2, fire = .9) => ({bench: true, duration: dur, still: dur * .31, camera, build(k) { const e = inline4(k, focus, o); k.floor(o.balance ? -2.75 : -1.98); return t => e.set(t / dur * turns * TAU, fire); }});
const FULL = {fov: 24, from: [0, 8.2, 25], to: [0, 2.75, 0]}, S = {};
S.dvz = spin('piston', FULL); S.kolinval = spin('crank', {fov: 24, from: [0, 7, 19], to: [0, 1.25, 0]}, {head: false, sleeves: false}, 6, 2, 0);
S.grm = spin(['chain', 'cam', 'wheel'], {fov: 24, from: [0, 8.6, 24.5], to: [0, 2.9, 0]}, {turn: -.8}, 8, 2, .5);
S.remin_grm = spin(['belt'], {fov: 24, from: [1.5, 6.5, 24], to: [0, 2.95, 0]}, {belt: true, turn: -.42}, 8, 2, 0); S.lantsiug_grm = spin(['chain'], {fov: 24, from: [1.5, 6.5, 24], to: [0, 2.95, 0]}, {turn: -.42}, 8, 2, 0);
S.dohc = spin(['camIn', 'camEx'], {fov: 24, from: [0, 13, 15.5], to: [0, 5.2, 0]}, {}, 8, 2, 0);
S.makhovyk = spin('fly', {fov: 24, from: [0, 7, 19], to: [0, 1.1, 0]}, {head: false, sleeves: false, turn: PI + .85}, 6, 2, 0);
S.balans_val = spin('bal', {fov: 24, from: [0, 6.5, 21], to: [0, .6, 0]}, {head: false, sleeves: false, balance: true}, 8, 2, 0);
S.oberty = {bench: true, duration: 8, still: 4, camera: {fov: 24, from: [0, 5.5, 21], to: [0, 1.6, 0]}, build(k) {
  const e = inline4(k, 'crank', {head: false, sleeves: false, turn: -1.05}); e.root.scale.setScalar(.82); e.root.position.multiplyScalar(.82); e.root.position.x -= 2.3; e.root.position.z -= 1; k.floor(-1.6);
  const d = k.group(undefined, 3.3, 1.35, 1.2); d.rotation.y = -.12; k.ring(2.05, 2.25, .4, k.alu, 0, 0, 0, d); k.rod(2.08, .2, k.M(k.dark ? '#262D38' : '#FFFFFF', {roughness: .7}), 0, 0, 0, d, 'z'); const A = v => PI * 1.22 - v * PI * 1.44;
  for (let i = 0; i <= 16; i++) { const a = A(i / 16), big = i % 2 === 0, b = k.box(big ? .34 : .2, big ? .08 : .05, .05, i > 12 ? k.M(k.T.red) : k.M(k.dark ? '#D5DCE6' : '#6A7484'), Math.cos(a) * 1.72, Math.sin(a) * 1.72, .12, d, .01); b.rotation.z = a; }
  const n = k.group(d, 0, 0, .2); k.plate([[-.35, -.07], [1.55, -.025], [1.55, .025], [-.35, .07]], .07, k.accent, 0, 0, .04, n, .01); k.rod(.2, .16, k.black, 0, 0, .04, d, 'z').position.z = .24;
  const up = t => smooth(1, 3.6, t) - smooth(5, 7.6, t), N = 480, sum = [0]; for (let i = 0; i < N; i++) sum.push(sum[i] + .7 + 4.6 * up((i + .5) / N * 8)); const turns = Math.round(sum[N] / N * 8 / 2) * 2;
  return t => { const u = t / 8 * N, i = Math.min(N - 1, u | 0); e.set((sum[i] + (sum[i + 1] - sum[i]) * (u - i)) / sum[N] * turns * TAU / 2, 0); n.rotation.z = A(.11 + .58 * up(t) + Math.sin(t * PI * 5) * .004); };
}};
S.opozyt = {bench: true, duration: 6, still: 1.2, camera: {fov: 24, from: [2.5, 8.5, 19], to: [0, .1, -.8]}, build(k) {
  const root = k.group(), {THREE} = k, K = k.group(root), side = [], G2 = 2.5; k.floor(-1.75); root.rotation.y = .12;
  for (let i = 0; i < 4; i++) { const s = i % 2 ? 1 : -1, z = -(i >> 1) * G2 - (i % 2) * .75 + .8, ph = (i >> 1) * PI, w = k.group(K); w.rotation.z = -s * PI / 2 - ph; web(k, k.cast, z + .37, .16, w); if (i % 2) web(k, k.cast, z - .22, .16, w); k.rod(.25, .5, k.steel, 0, R, z, w, 'z');
    const h = k.group(root, 0, 0, z); h.rotation.z = -s * PI / 2; const p = piston(k, k.accent, h), c = conrod(k, k.steel, h); c.scale.z = .75; const g = k.add(new THREE.CylinderGeometry(1.03, 1.03, 2.9, 40, 1, true), k.glass(k.T.blue, .15, THREE.DoubleSide), 0, 3, 0, h); g.renderOrder = 2; for (const y of [1.55, 4.45]) k.ring(1.0, 1.12, .1, k.alu, 0, y, 0, h, 'y'); k.ring(.4, 1.12, .3, k.alu, 0, 4.7, 0, h, 'y');
    const f = k.add(new THREE.CylinderGeometry(.97, .97, 1, 32), k.lit('#FFA552'), 0, 0, 0, h); f.renderOrder = 3; side.push({p, c, f, ph, fire: [0, 2, 1, 3][i] * PI}); }
  k.rod(.34, 5.2, k.steel, 0, 0, -1, K, 'z'); k.ring(.3, 1.35, .22, k.steel, 0, 0, -3.5, K); k.bake(K);
  return t => { const a = t / 6 * 2 * TAU; K.rotation.z = -a; side.forEach(o => { const b = a + o.ph, y = pinY(b); o.p.position.y = y; o.c.position.set(R * Math.sin(b), R * Math.cos(b), 0); o.c.rotation.z = Math.asin(R * Math.sin(b) / L); const q = ((b + o.fire * 0) / PI) % 4, pw = q < 1 && ((Math.floor((b) / TAU) + (o.fire > PI ? 1 : 0)) % 2 === 0) ? q : -1; o.f.visible = pw >= 0; if (pw >= 0) { const c = y + .4, h = 4.5 - c; o.f.scale.y = h; o.f.position.y = c + h / 2; o.f.material.opacity = .7 * (1 - pw) ** 1.3 * clamp(pw * 12); } }); };
}};
S.vvt = {bench: true, duration: 8, still: 3.4, camera: {fov: 24, from: [3.5, 2.6, 11], to: [.35, .1, -.4]}, build(k) {
  const root = k.group(), {THREE} = k, out = k.group(root), rot = k.group(root), W = .5; k.floor(-2.3); root.rotation.y = -.35;
  const g = k.gear(40, 1.98 * 2 / 40, .2, k.steel, {web: false, bore: 1.7}); g.position.z = -.12; out.add(g); const s = new THREE.Shape(); s.absarc(0, 0, 1.78, 0, TAU); const h = new THREE.Path(); for (let i = 0; i < 4; i++) { const a = i * PI / 2; h.absarc(0, 0, 1.45, a + .2, a + PI / 2 - .2, false); h.absarc(0, 0, .72, a + PI / 2 - .2, a + PI / 2 + .2, false); } h.closePath(); s.holes.push(h); k.plate(s, W, k.alu, 0, 0, W / 2, out, .03, k.cutFace); k.bake(out);
  const oil = k.rod(1.44, W * .7, k.glass(k.T.oil, .5), 0, 0, 0, out, 'z'); oil.renderOrder = 1; k.rod(.7, W, k.accent, 0, 0, 0, rot, 'z'); for (let i = 0; i < 4; i++) { const v = k.group(rot); v.rotation.z = i * PI / 2 + PI / 4; k.box(.8, .24, W * .94, k.accent, 1.03, 0, 0, v, .04); } k.rod(.2, .7, k.steel, 0, 0, .1, rot, 'z', .2, 6); k.rod(.2, 3.8, k.steel, 0, 0, -2, rot, 'z'); for (const z of [-1.3, -2.6]) { const c = k.group(rot, 0, 0, z); c.scale.setScalar(1.6); cam(k, k.accent, c, .26); } k.bake(rot);
  const ar = k.turnArrow(2.35, PI * .72, -.62), al = k.turnArrow(2.35, PI * .53, .62, k.T.blue);
  return t => { const a = -t / 8 * 2 * TAU, u = smooth(1.4, 3, t) - smooth(5, 6.6, t); out.rotation.z = a; rot.rotation.z = a - (u * 2 - 1) * .36; ar.on(smooth(1.2, 1.5, t) * (1 - smooth(3, 3.4, t))); al.on(smooth(4.8, 5.1, t) * (1 - smooth(6.6, 7, t))); };
}};
S.kompresia = {bench: true, duration: 8, still: 4, camera: {fov: 25, from: [4.5, 5.6, 21], to: [1, 3.1, 0]}, build(k) {
  const c = cylinder(k, '', {gauge: true}); k.floor(-1.98); const d = k.group(undefined, 4.1, 5.4, .5); d.scale.setScalar(1.45); k.tube([[0, 4.75, .02], [0, 6.8, .02], [.4, 7.75, .3], [1.6, 7.9, .4], [2.8, 7.3, .3], [3.9, 6.2, .2]], .09, k.rubber); k.ring(1.0, 1.14, .35, k.alu, 0, 0, 0, d); k.rod(1.02, .2, k.M(k.dark ? '#262D38' : '#FFFFFF', {roughness: .7}), 0, 0, 0, d, 'z');
  const A = v => PI * 1.22 - v * PI * 1.44; for (let i = 0; i <= 10; i++) { const a = A(i / 10), b = k.box(.2, .05, .05, i > 6 ? k.M(k.T.green) : k.M(k.dark ? '#D5DCE6' : '#6A7484'), Math.cos(a) * .82, Math.sin(a) * .82, .12, d, .01); b.rotation.z = a; } const n = k.group(d, 0, 0, .18); k.plate([[-.2, -.05], [.75, -.02], [.75, .02], [-.2, .05]], .05, k.accent, 0, 0, .03, n, .01); k.rod(.1, .1, k.black, 0, 0, .22, d, 'z');
  return t => { const u = smooth(.8, 3.2, t) - smooth(5.2, 7.4, t); c.cycle(PI + u * PI * .9999); c.G.material.color.set(k.T.blue).lerp(new THREE_C(k, k.T.accent), u); c.G.material.opacity = .35 + .45 * u; n.rotation.z = A(.04 + .78 * u ** 2.2); };
}};
function THREE_C(k, c) { return new k.THREE.Color(c); }
export {inline4, wrap, drive};
export default S;
