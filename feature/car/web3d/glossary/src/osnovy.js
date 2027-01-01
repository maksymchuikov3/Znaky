// Scenes of the guide «Основи керування ТЗ» (own text, not ПДР).
import {smooth} from './kit.js';
import {TAU} from './bench.js';
const PI = Math.PI, wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);

/** Round badge with a number, always faces the viewer; the text under the picture explains the same number. */
function badge(THREE, parent, text, x, y, z, s, color, ink = '#FFFFFF', wide = 1) {
  const c = document.createElement('canvas'); c.width = 128 * wide; c.height = 128; const g = c.getContext('2d'); g.fillStyle = '#FFFFFF'; g.beginPath(); g.roundRect(2, 2, 128 * wide - 4, 124, 62); g.fill(); g.fillStyle = color; g.beginPath(); g.roundRect(10, 10, 128 * wide - 20, 108, 54); g.fill();
  g.fillStyle = ink; g.font = '700 74px Roboto, Arial, sans-serif'; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(text, 64 * wide, 69); const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; t.anisotropy = 4;
  const m = new THREE.Sprite(new THREE.SpriteMaterial({map: t, transparent: true, depthTest: false, depthWrite: false, toneMapped: false})); m.scale.set(s * wide, s, 1); m.position.set(x, y, z); m.renderOrder = 20; parent.add(m);
  m.on = a => { m.visible = a > .01; m.material.opacity = a; }; m.pop = a => m.scale.set(s * wide * a, s * a, 1); return m;
}

/** Limb of two rounded parts: joints a → b → c. */
const V = (k, p) => new k.THREE.Vector3(...p);
function bone(k, a, b, r0, r1, mat, parent) { const A = V(k, a), B = V(k, b), d = B.clone().sub(A), l = d.length(), g = k.group(parent, ...A.clone().add(B).multiplyScalar(.5).toArray()); g.quaternion.setFromUnitVectors(new k.THREE.Vector3(0, 1, 0), d.normalize());
  k.rod(r0, l, mat, 0, 0, 0, g, 'y', r1); k.add(new k.THREE.SphereGeometry(r0, 24, 18), mat, 0, -l / 2, 0, g); k.add(new k.THREE.SphereGeometry(r1, 24, 18), mat, 0, l / 2, 0, g); return g; }

/** Driver in profile, looks to +x. All sizes: 1 unit = 0.25 m. */
function driver(k, root) {
  const {THREE} = k, seatM = k.M(k.dark ? '#4E5868' : '#75818F', {roughness: .9}), trim = k.M(k.dark ? '#626E80' : '#8D98A6', {roughness: .9}), skin = k.M('#E9B796', {roughness: .7}), shirt = k.M(k.T.blue, {roughness: .8}), pants = k.M(k.dark ? '#66748A' : '#465268', {roughness: .85}), shoe = k.M(k.dark ? '#2A303A' : '#2E343D', {roughness: .7});
  const body = k.group(root), limbs = k.group(root);
  // seat: rails, cushion, back with side bolsters, head restraint
  const seat = k.group(root); k.box(2.3, .16, 1.5, k.black, -.1, -1.62, 0, seat, .05); k.box(1.9, .35, 1.3, k.black, -.1, -1.36, 0, seat, .1);
  const cu = k.group(seat, .05, -1.02, 0); cu.rotation.z = .09; k.box(2.35, .46, 1.3, seatM, 0, 0, 0, cu, .2); for (const s of [-1, 1]) k.box(2.25, .56, .34, trim, 0, .06, s * .74, cu, .16);
  const bk = k.group(seat, -1.02, -.9, 0); bk.rotation.z = .2; k.box(.46, 2.95, 1.25, seatM, -.12, 1.42, 0, bk, .2); for (const s of [-1, 1]) k.box(.6, 2.5, .32, trim, -.02, 1.3, s * .72, bk, .15);
  const hr = k.group(bk, -.1, 3.12, 0); for (const s of [-1, 1]) k.rod(.045, .6, k.steel, 0, -.12, s * .22, hr); k.box(.36, .66, .92, k.accent, .1, .3, 0, hr, .16);
  // body
  const hip = [-.55, -.55, 0], trunk = [[-.5, -.5], [-.66, .2], [-.82, .95], [-.98, 1.55]];
  const torso = k.add(new THREE.CapsuleGeometry(.5, 1.25, 12, 28), shirt, -.72, .48, 0, body); torso.rotation.z = .21; torso.scale.set(.86, 1, 1.12); const sh = k.add(new THREE.CapsuleGeometry(.3, .82, 10, 20), shirt, -.9, 1.25, 0, body); sh.rotation.x = PI / 2;
  const pel = k.add(new THREE.SphereGeometry(.5, 28, 20), pants, hip[0], hip[1] + .05, 0, body); pel.scale.set(1, .82, 1.1);
  k.rod(.17, .45, skin, -.97, 1.72, 0, body); const head = k.add(new THREE.SphereGeometry(.42, 32, 24), skin, -.88, 2.2, 0, body); head.scale.set(.96, 1.12, .88);
  const nose = k.add(new THREE.SphereGeometry(.075, 14, 10), skin, -.46, 2.16, 0, body); nose.scale.set(1, 1.1, .8); const hair = k.add(new THREE.SphereGeometry(.45, 32, 20, 0, TAU, 0, PI * .52), k.M('#5E4133', {roughness: .95}), -.93, 2.26, 0, body); hair.rotation.z = .42; hair.scale.set(.98, 1.12, .92);
  for (const s of [-1, 1]) { k.add(new THREE.SphereGeometry(.08, 12, 10), skin, -.9, 2.15, s * .38, body); k.add(new THREE.SphereGeometry(.04, 10, 8), shoe, -.5, 2.27, s * .16, body); }
  // wheel with the column, its plane tilts to the driver
  const wh = k.group(root, 1.12, .62, 0); wh.rotation.z = .38; const rim = k.add(new THREE.TorusGeometry(.74, .075, 16, 60), k.black, 0, 0, 0, wh); rim.rotation.y = PI / 2; const pad = k.rod(.27, .2, k.black, 0, 0, 0, wh, 'x'); for (const a of [PI / 2, -PI / 2, PI]) { const q = k.group(wh); q.rotation.x = a; k.box(.06, .56, .14, k.black, 0, .44, 0, q, .03); }
  k.rod(.11, .8, k.black, .5, 0, 0, wh, 'x'); { const d = k.box(1.1, .95, 2.3, trim, 2.35, .98, 0, root, .3); d.rotation.z = -.12; k.box(.5, .4, .9, k.black, 1.85, 1.38, 0, root, .15); }
  // pedals and floor panel
  const fp = k.group(root, 3.05, -1.12, 0); fp.rotation.z = -.62; k.box(.1, 1.5, 1.9, trim, .32, -.05, 0, fp, .04); for (const [z, h] of [[.5, .5], [0, .34], [-.5, .34]]) { k.box(.07, .46, h === .5 ? .2 : .32, k.steel, -.02, 0, z, fp, .03); k.rod(.035, .6, k.black, .12, .45, z, fp); }
  // arms: hands lie at 9 and 3 o'clock
  for (const s of [-1, 1]) { const S = [-.88, 1.25, s * .64], E = [-.02, .42, s * .86], H = [1.02, .64, s * .74]; bone(k, S, E, .2, .16, shirt, limbs); bone(k, E, H, .15, .1, skin, limbs); const h = k.add(new THREE.SphereGeometry(.15, 20, 14), skin, 1.1, .64, s * .74, limbs); h.scale.set(1.15, 1.2, .9); }
  // legs: the right one on the brake pedal, the left one on the clutch pedal
  const legs = [-1, 1].map(s => { const g = k.group(limbs); const P = [-.45, -.5, s * .3], K = [1.2, -.06, s * .36], A = [2.35, -1.32, s > 0 ? .1 : -.5]; bone(k, P, K, .32, .24, pants, g); bone(k, K, A, .23, .14, pants, g); const f = k.group(g, A[0] + .22, A[1] + .02, A[2]); f.rotation.z = .72; k.box(.78, .24, .3, shoe, .1, -.05, 0, f, .11); return g; });
  const strap = (P, w) => { const c = k.curve3(P), N = 40, pos = [], idx = []; const e = new THREE.Vector3(), tn = new THREE.Vector3(), o = new THREE.Vector3(); for (let i = 0; i <= N; i++) { c.getPointAt(i / N, e); c.getTangentAt(i / N, tn); o.set(1, .25, 0).cross(tn).normalize().multiplyScalar(w); pos.push(e.x - o.x / 2, e.y - o.y / 2, e.z - o.z / 2, e.x + o.x / 2, e.y + o.y / 2, e.z + o.z / 2); if (i < N) { const a = i * 2; idx.push(a, a + 1, a + 2, a + 1, a + 3, a + 2); } } const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.Float32BufferAttribute(pos, 3)); g.setIndex(idx); g.computeVertexNormals(); const m = k.M(k.dark ? '#D5DCE6' : '#37404D', {roughness: .7}).clone(); m.side = THREE.DoubleSide; return k.add(g, m, 0, 0, 0, root); };
  strap([[-1.35, 1.75, .78], [-.82, 1.58, .5], [-.48, 1.15, .22], [-.2, .5, -.14], [-.08, -.1, -.5], [-.35, -.42, -.74]], .2); strap([[-.55, -.55, .68], [-.1, -.22, .5], [.02, -.12, 0], [-.1, -.22, -.5], [-.4, -.5, -.7]], .18);
  return {seat, bk, hr, wh, pad};
}

const S = {};
/** Seating position: five numbered points, one lights up after another. */
S.posadka = {bench: true, duration: 12, still: 11.2, camera: {fov: 19, from: [2.6, 2.7, 15.2], to: [.62, .42, 0]}, build(k) {
  const {THREE} = k, root = k.group(); k.floor(-1.72); driver(k, root); const C = k.T.accent;
  const gap = k.group(root); const a1 = k.arrow([.3, 1.22, .95], [-.28, 1.22, .95], C, .035, gap), a2 = k.arrow([.2, 1.22, .95], [.86, 1.22, .95], C, .035, gap);
  const arc = (c, r, a, b) => { const m = new THREE.Mesh(new THREE.RingGeometry(r - .035, r + .035, 40, 1, a, b - a), new THREE.MeshBasicMaterial({color: C, transparent: true, side: THREE.DoubleSide, depthTest: false, toneMapped: false})); m.position.set(...c); m.renderOrder = 15; root.add(m); m.on = v => { m.visible = v > .01; m.material.opacity = v; }; return m; };
  const elbow = arc([-.02, .42, 1.05], .36, .2, 2.37), knee = arc([1.2, -.06, .68], .56, PI + .26, PI * 2 - .83);
  const P = [['1', -1.95, .55, .3], ['2', 1.55, -.95, .68], ['3', .28, 1.6, 1.05], ['4', -.02, -.12, 1.1], ['5', -1.98, 2.35, .3]].map(([n, x, y, z]) => badge(THREE, root, n, x, y, z, .5, C));
  const marks = [[], [knee], [a1, a2], [elbow], []];
  return t => { root.rotation.y = -.1 + .1 * Math.sin(t / 12 * TAU); P.forEach((b, i) => { const s = .5 + i * 1.9, u = smooth(s, s + .35, t) * (1 - smooth(11.5, 12, t)); b.on(u); b.pop(1 + .28 * wave(s, s + .25, s + .5, s + .9, t)); marks[i].forEach(m => m.on(u)); }); };
}};

/** Hands on the wheel; the upper view of the dash stays dark, the hands turn the wheel and come back. */
S.kermo = {bench: true, duration: 8, still: .2, camera: {fov: 24, from: [0, 2.6, 12.5], to: [0, .12, 0]}, build(k) {
  const {THREE} = k, root = k.group(), skin = k.M('#E9B796', {roughness: .7}), shirt = k.M(k.T.blue, {roughness: .8}), dash = k.M(k.dark ? '#3A4352' : '#8D99A8', {roughness: .9});
  k.box(9, 1.5, 1.6, dash, 0, .55, -2.4, root, .5); k.box(3.4, 1.0, 1.1, k.M(k.dark ? '#2C3440' : '#6F7B8B', {roughness: .9}), 0, 1.35, -1.9, root, .45); for (const s of [-1, 1]) { k.rod(.42, .08, k.M(k.dark ? '#1B2028' : '#2E3640'), s * .62, 1.42, -1.36, root, 'z'); k.ring(.4, .46, .08, k.steel, s * .62, 1.42, -1.33, root); const n = k.box(.05, .34, .03, k.accent, s * .62 - .1, 1.5, -1.28, root, .01); n.rotation.z = .6; }
  const w = k.group(root); w.rotation.x = -.34; const r = k.group(w), R = 1.72; k.add(new THREE.TorusGeometry(R, .155, 20, 90), k.black, 0, 0, 0, r); const hub = k.box(1.35, .9, .34, k.black, 0, -.04, -.02, r, .3); hub.scale.z = 1; for (const s of [-1, 1]) { k.box(1.05, .3, .16, k.steel, s * 1.1, .02, -.05, r, .07); k.box(.3, .2, .08, k.cast, s * .95, .02, .07, r, .05); } k.box(.34, 1.15, .16, k.steel, 0, -1.05, -.05, r, .07); k.add(new THREE.TorusGeometry(.17, .035, 10, 30), k.alu, 0, 0, .17, r);
  const hands = [-1, 1].map(s => { const h = k.group(r, s * R, 0, .04); const palm = k.add(new THREE.SphereGeometry(.3, 26, 20), skin, s * .1, 0, .1, h); palm.scale.set(.85, 1.15, .8); for (let i = 0; i < 4; i++) { const f = k.add(new THREE.CapsuleGeometry(.082, .2, 6, 14), skin, -s * .09, .27 - i * .17, .2, h); f.rotation.z = PI / 2; } const th = k.add(new THREE.CapsuleGeometry(.085, .28, 6, 14), skin, -s * .1, .36, .1, h); th.rotation.z = s * .9; return h; });
  const arms = hands.map(() => [k.bar(.2, skin, root), k.bar(.3, shirt, root)]);
  const zone = [-1, 1].map(s => { const a = s > 0 ? -.3 : PI - .3, m = new THREE.Mesh(new THREE.TorusGeometry(R, .2, 16, 30, .6), k.lit(k.T.green, .5)); m.rotation.z = a; w.add(m); return m; });
  const N = [['9', -2.45], ['3', 2.45]].map(([n, x]) => badge(THREE, w, n, x, .28, .3, .62, k.T.green)), p = new THREE.Vector3();
  return t => { const u = wave(1.2, 2.6, 3.2, 4.4, t) - wave(4.4, 5.6, 6.2, 7.6, t); r.rotation.z = u * .62; root.updateMatrixWorld(true); hands.forEach((h, i) => { const s = i ? 1 : -1; p.set(s * .2, -.16, .05); h.localToWorld(p); const q = p.toArray(), e = [s * 2.35, -2.1, 3.0], m = q.map((v, j) => v + (e[j] - v) * .42); arms[i][0].set(q, m); arms[i][1].set(m, e); }); zone.forEach(z => { z.material.opacity = .55 * (1 - Math.min(1, Math.abs(u) * 2)); }); N.forEach(b => b.on(1)); };
}};

/** Stopping distance at 50, 70 and 90 km/h: 1 s of reaction, then 7 m/s² (dry asphalt); 1 unit = 1.55 m. */
S.zup_shvydkist = {duration: 9, cut: true, still: 6.6, camera: {fov: 41, from: [-12, 23, 27], to: [2.6, 0, .6]}, build(k) {
  const {THREE} = k, H = 5.25; { const g = k.group ? k.group() : new THREE.Group(); const f = (w, h, d, c, y, z, x = 0) => k.mesh(g, new THREE.BoxGeometry(w, h, d), k.M(c), x, y, z); f(300, .2, 200, k.T.grass, .1, 0); f(300, .3, H * 2 + .8, k.T.road, .17, 0); for (const s of [-1, 1]) { f(300, .3, .3, k.T.curb, .17, s * (H + .55)); f(300, .02, .14, k.T.paint, .33, s * (H - .1)); f(300, .02, .14, k.T.paint, .33, s * 1.75); } g.traverse(o => { o.receiveShadow = true; }); k.scene.add(g); }
  k.trees([[-19, -9, 1.1], [-9, -10.5, 1.2], [1, -9, 1.05], [11, -10.5, 1.25], [21, -9, 1.1], [30, -10.5, 1.2]]);
  const U = 1.55, X0 = -19, line = k.mesh(k.scene, new THREE.BoxGeometry(.3, .03, H * 2), k.M('#FFFFFF'), X0, .345, 0);
  const L = [[50, -3.5, k.T.blue, '28'], [70, 0, '#E8C75F', '46'], [90, 3.5, '#E99A6C', '70']].map(([v, z, c, text]) => { const q = v / 3.6, D = q * q / 14; const tag = badge(THREE, k.scene, v + ' км/год', X0 + 4.2, 1.5, z, 1.8, c, v === 50 ? '#FFFFFF' : '#2B2622', 3.9); tag.on(1); return {v: q, z, D, car: k.car(c), a: k.area('#F0A63C'), b: k.area('#E5534B'), chip: badge(THREE, k.scene, text + ' м', 0, 3.1, z, 2.3, '#FFFFFF', '#2B2622', 2.3)}; });
  return t => { const s = Math.max(0, t - .5); for (const o of L) { const r = Math.min(1, s) * o.v, T = o.v / 7, u = Math.min(T, Math.max(0, s - 1)), d = r + o.v * u - 3.5 * u * u, x = X0 + d / U, xr = X0 + o.v / U; const pre = s > 0 ? 0 : (t - .5) * o.v / U; o.car.at(x - 2.1 + pre, o.z); o.car.brake(s > 1); o.a.set(X0, Math.min(x, xr), o.z - 1.35, o.z + 1.35, 1); o.b.set(xr, x, o.z - 1.35, o.z + 1.35, s > 1 ? 1 : 0); o.chip.position.x = x - 2.1; o.chip.on(smooth(1 + T, 1.3 + T, s)); } };
}};
export default S;
