// Scenes of the guide «Основи керування ТЗ» (own text, not ПДР).
import {curve, route, smooth} from './kit.js';
import {wheel} from './gears.js';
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

const AMBER = '#F0A63C', RED = '#E5534B', GREEN = '#22B36A', blink = (t, hz = 1.5) => t * hz % 1 < .55;
/** Three lanes in one direction along x without scenery on them, 3.5 wide, and a row of trees that can be moved. */
function strip(k, tint = []) {
  const {THREE} = k, H = 5.25, g = new THREE.Group(), f = (w, h, d, c, y, z, x = 0) => k.mesh(g, new THREE.BoxGeometry(w, h, d), k.M(c), x, y, z); f(300, .2, 200, k.T.grass, .1, 0); f(300, .3, H * 2 + .8, k.T.road, .17, 0);
  for (const s of [-1, 1]) { f(300, .3, .3, k.T.curb, .17, s * (H + .55)); f(300, .02, .14, k.T.paint, .345, s * (H - .1)); f(300, .02, .14, k.T.paint, .345, s * 1.75); } tint.forEach((c, i) => c && f(300, .02, 3.3, c, .33, (i - 1) * 3.5));
  g.traverse(o => { o.receiveShadow = true; }); k.scene.add(g); const L = []; for (let x = -36; x <= 54; x += 18) L.push([x, -9, 1.1], [x + 9, -10.6, 1.25]); return k.trees(L);
}
/** Stopping distances side by side: 1 s of reaction, then a constant deceleration; 1 unit = 1.55 m. `rows`: [speed, deceleration, label, metres]. */
const stops = (rows, tint, still) => ({duration: still + 2.4, cut: true, still, camera: {fov: 41, from: [-12, 23, 27], to: [2.6, 0, .6]}, build(k) {
  const {THREE} = k, H = 5.25, U = 1.55, X0 = -19; strip(k, tint(k)); k.mesh(k.scene, new THREE.BoxGeometry(.3, .03, H * 2), k.M('#FFFFFF'), X0, .35, 0);
  const L = rows.map(([v, a, label, metres], i) => { const z = (i - 1) * 3.5, c = [k.T.blue, '#E8C75F', '#E99A6C'][i], tag = badge(THREE, k.scene, label, X0 + 4.2, 1.5, z, 1.8, c, i ? '#2B2622' : '#FFFFFF', label.length * .52 + .4); tag.on(1); return {v: v / 3.6, dec: a, z, car: k.car(c), a: k.area(AMBER, .356), b: k.area(RED, .356), chip: badge(THREE, k.scene, metres + ' м', 0, 3.1, z, 2.3, '#FFFFFF', '#2B2622', 2.3)}; });
  return t => { const s = Math.max(0, t - .5); for (const o of L) { const r = Math.min(1, s) * o.v, T = o.v / o.dec, u = Math.min(T, Math.max(0, s - 1)), d = r + o.v * u - o.dec / 2 * u * u, x = X0 + d / U, xr = X0 + o.v / U; const pre = s > 0 ? 0 : (t - .5) * o.v / U; o.car.at(x - 2.1 + pre, o.z); o.car.brake(s > 1); o.a.set(X0, Math.min(x, xr), o.z - 1.35, o.z + 1.35, 1); o.b.set(xr, x, o.z - 1.35, o.z + 1.35, s > 1 ? 1 : 0); o.chip.position.x = x - 2.1; o.chip.on(smooth(1 + T, 1.3 + T, s)); } };
}});
S.zup_shvydkist = stops([[50, 7, '50 км/год', '28'], [70, 7, '70 км/год', '46'], [90, 7, '90 км/год', '70']], () => [], 6.6);
S.pokryttia = stops([[50, 7, 'сухо', '28'], [50, 5, 'мокро', '33'], [50, 2.5, 'сніг', '53']], k => [null, k.dark ? '#3F4A5C' : '#6F7F96', k.dark ? '#AEB9C6' : '#EEF3F8'], 8.4);

/** What the mirrors show and what they do not: a car passes through the blind spot. */
S.ok_dzerkala = {duration: 9, still: 4.3, camera: {fov: 36, from: [-13, 20, 18], to: [-4.2, 0, 3.4]}, build(k) {
  const r = k.road({lanes: 2, near: false}), blue = k.car(k.T.blue), o = k.car('#E8C75F'), F = [k.fan(blue, GREEN, .3, 1.9, Math.PI), k.fan(blue, GREEN, .3, -.95, Math.PI - .17, -1), k.fan(blue, GREEN, .3, -.95, Math.PI + .17, 1)], a = [k.area(AMBER), k.area(AMBER)], x = t => curve([[0, -30], [2.6, -11], [6, -1.5], [9, 26]], t);
  const N = [['1', -8.5, 5.25], ['2', -12.5, 2], ['2', -8.2, 8.3], ['3', -2.8, 1.75], ['3', -2.8, 8.9]].map(([n, X, z]) => { const b = badge(k.THREE, k.scene, n, X, 1.2, z, 1.7, n === '3' ? '#D98312' : '#1E9C5B'); b.on(1); return b; });
  return t => { r.shift(9 * t); blue.at(0, 5.25); o.at(x(t), 1.75); F.forEach((f, i) => f.len(i ? 17 : 15, .8)); const q = smooth(-7, -5, x(t)) - smooth(0, 2, x(t)); a[0].set(-5.2, .2, .3, 3.3, .75 + .5 * q); a[1].set(-5.2, .2, 7.1, 10, .75); N[3].pop(1 + .25 * q); };
}};
/** Walk round the car before a trip. */
S.ok_ohliad = {duration: 11, still: 8.4, camera: {fov: 30, from: [-10, 12, 15], to: [0, .2, 4.4]}, build(k) {
  k.road({lanes: 2, near: false}); const blue = k.car(k.T.blue), p = k.person('#E8835B', 1.1), w = k.path(GREEN, .32), R = route([[-.6, 6.9], [3.6, 6.9], [3.6, 2.9], [-3.7, 2.9], [-3.7, 6.9], [-1.4, 6.9]], 1.3); blue.at(0, 4.9);
  const N = [['1', 1.3, 1.4, 6.3], ['2', 2.5, 2, 4.9], ['3', -2.4, 2, 4.9], ['4', -3.6, .9, 7.4]].map(([n, x, y, z]) => badge(k.THREE, k.scene, n, x, y, z, 1.05, k.dark ? '#F0905F' : '#D9632F'));
  return t => { const u = smooth(.5, 9.6, t), s = u * R.length, [x, z, dx, dz] = R.at(s); p.at(x, z, dx, dz); p.walk(t > .6 && t < 9.5 ? t * 9 : 0); w.show(R.part(0, Math.max(0, s - .9)), .85 * (1 - smooth(10.4, 11, t))); [.06, .3, .68, .9].forEach((q, i) => { const a = smooth(q, q + .05, u) * (1 - smooth(10.4, 11, t)); N[i].on(a); N[i].pop(1 + .25 * (smooth(q, q + .04, u) - smooth(q + .05, q + .12, u))); }); };
}};
/** Automatic gearbox: the lever goes from P to D. */
S.selektor = {bench: true, duration: 9, still: 6.2, camera: {fov: 26, from: [7.4, 10.2, 8.6], to: [.1, -.1, 0]}, build(k) {
  const {THREE} = k, root = k.group(); k.floor(-1.1); k.box(5.4, 1.3, 8.4, k.M(k.dark ? '#3A4352' : '#8D99A8', {roughness: .9}), 0, -.5, 0, root, .5); k.box(4.2, .16, 7.4, k.black, 0, .17, 0, root, .07); const slot = k.box(.34, .05, 5.9, k.M('#171A20'), -.85, .25, 0, root, .02);
  const Z = [-2.55, -.85, .85, 2.55], off = k.dark ? '#5A6474' : '#8D98A6', T = ['P', 'R', 'N', 'D'].map((n, i) => { const a = badge(THREE, root, n, 1.05, .45, Z[i], .95, off), b = badge(THREE, root, n, 1.05, .45, Z[i], 1.2, n === 'D' ? k.T.green : k.T.accent); a.on(1); return b; });
  const L = k.group(root, -.85, .2, 0); k.rod(.13, 1.5, k.steel, 0, .75, 0, L); const kn = k.add(new THREE.CapsuleGeometry(.42, .38, 12, 26), k.black, 0, 1.75, 0, L); kn.scale.set(1, 1, .86); k.box(.14, .34, .3, k.accent, -.42, 1.86, 0, L, .05); k.ring(.2, .5, .2, k.black, 0, .1, 0, L, 'y');
  return t => { const u = smooth(1.5, 2.3, t) + smooth(2.6, 3.2, t) + smooth(3.5, 4.3, t) - 3 * smooth(7.6, 8.7, t), i = Math.max(0, Math.min(3, Math.round(u))); L.position.z = -2.55 + u * 1.7; L.rotation.x = (u - 1.5) * -.045; T.forEach((b, j) => { const d = Math.abs(u - j); b.on(Math.max(0, 1 - d * 2.2)); }); };
}};
/** Hill: everything that lies on the slope goes into the returned group; x is along the slope, up is +x for `a` > 0. */
function hill(k, a) {
  const {THREE} = k, tilt = new THREE.Group(), f = (w, h, d, c, y, z, x = 0) => { const m = k.mesh(tilt, new THREE.BoxGeometry(w, h, d), k.M(c), x, y, z); m.receiveShadow = true; return m; }; k.scene.add(tilt); tilt.rotation.z = a;
  f(160, 20, 60, k.T.grass, -9.9, -20); f(160, .3, 7.8, k.T.road, .17, 0); for (const s of [-1, 1]) { f(160, .3, .3, k.T.curb, .17, s * 4.05); f(160, .02, .14, k.T.paint, .33, s * 3.4); } const dash = new THREE.Group(); for (let x = -66; x < 66; x += 6) k.mesh(dash, new THREE.BoxGeometry(3, .02, .16), k.M(k.T.paint), x, .33, 0); tilt.add(dash);
  f(160, 20, 30, k.T.grass, -9.9, 19); const tr = k.trees([[-24, -8, 1.1], [-13, -10, 1.3], [-4, -7.6, 1], [6, -9.6, 1.25], [16, -7.8, 1.1], [27, -10, 1.2], [38, -8, 1]]); tilt.add(tr); return {tilt, slide(x) { dash.position.x = -(x % 6); tr.position.x = -x; }};
}
S.ok_pidiom = {duration: 8, cut: true, still: 4.9, camera: {fov: 30, from: [-3, 4.6, 24], to: [.6, 1.2, 0]}, build(k) {
  const h = hill(k, .2), blue = k.car(k.T.blue); h.tilt.add(blue); const C = [['1', -3.1, RED], ['2', -1.2, '#D98312'], ['3', .7, '#1E9C5B']].map(([n, x, c]) => badge(k.THREE, h.tilt, n, x, 3.5, 1.75, 1.25, c));
  const ar = k.solid([[2.6, .16, .5, GREEN, 0, 0, 0]], .05), tip = new k.THREE.Mesh(new k.THREE.ConeGeometry(.55, 1.1, 3), k.M(GREEN)); tip.rotation.set(0, Math.PI / 2, -Math.PI / 2); tip.scale.z = .25; tip.position.x = 1.75; ar.add(tip); h.tilt.add(ar);
  return t => { const x = -1.2 + 9 * smooth(4.2, 9.4, t) * 1.5; blue.at(x, 1.75); blue.brake(t < 2); C[0].on(smooth(.3, .6, t) * (1 - smooth(7.2, 7.8, t))); C[1].on(smooth(1.9, 2.2, t) * (1 - smooth(7.2, 7.8, t))); C[2].on(smooth(3.6, 3.9, t) * (1 - smooth(7.2, 7.8, t))); ar.visible = t > 3.9; ar.position.set(x + 4.3, .7, 1.75); };
}};
S.ok_spusk = {duration: 6, still: 1.5, camera: {fov: 30, from: [1, 5, 24], to: [.2, .9, 0]}, build(k) {
  const h = hill(k, -.2), blue = k.car(k.T.blue); h.tilt.add(blue); const c = badge(k.THREE, h.tilt, 'передача 2', -.1, 3.4, 1.75, 1.25, '#1E9C5B', '#FFFFFF', 4.7); c.on(1); blue.at(0, 1.75);
  const rail = new k.THREE.Group(); for (let x = -60; x < 60; x += 3) k.mesh(rail, new k.THREE.BoxGeometry(.2, .9, .2), k.M(k.dark ? '#8A919A' : '#B9C0C8'), x, .7, -4.7); k.mesh(rail, new k.THREE.BoxGeometry(124, .34, .1), k.M(k.dark ? '#A3ABB5' : '#DDE2E8'), 0, 1.05, -4.55); h.tilt.add(rail);
  return t => { const u = t / 6 * 18; rail.position.x = -(u % 3); c.pop(1 + .05 * Math.sin(t / 6 * Math.PI * 4)); h.slide(u); };
}};
/** The faster the car, the narrower the field of view. */
S.pole_zoru = {duration: 6, still: 1.5, camera: {fov: 38, from: [-16, 19, 18], to: [2.6, 0, 0]}, build(k) {
  const tr = strip(k), L = [['50', 1.75, 9, k.T.blue], ['90', 1.02, 14, '#E8C75F'], ['130', .5, 19, '#E99A6C']].map(([v, a, l, c], i) => { const z = (i - 1) * 3.5, car = k.car(c); car.at(-9, z); const b = badge(k.THREE, k.scene, v, -9, 3, z, 1.9, c, i ? '#2B2622' : '#FFFFFF', 1.5); b.on(1); return {f: k.fan(car, GREEN, a), l, i}; });
  return t => { tr.position.x = -(t / 6 * 18); L.forEach(o => o.f.len(o.l + .5 * Math.sin(t / 6 * Math.PI * 4 + o.i), .85)); };
}};
/** Fog: the oncoming car appears late. */
S.tuman = {duration: 8, cut: true, still: 4.4, camera: {fov: 34, from: [-15, 5.5, 6], to: [4, .6, -.4]}, build(k) {
  const c = k.dark ? '#59626E' : '#DCE3E8'; k.scene.background.set(c); k.scene.fog = new k.THREE.Fog(c, 9, 31); const r = k.road(), blue = k.car(k.T.blue), o = k.car('#E8C75F', true), f = k.fan(blue, '#FFF1C8', .9), L = [-.62, .62].map(x => { const g = k.glare(o, 1.2); g.position.set(x, .8, -2.3); return g; }), red = [-.62, .62].map(x => { const g = k.glare(blue, 1.1, '#FF5A4A'); g.position.set(x, .85, 2.2); return g; });
  return t => { r.shift(5.4 * t); blue.at(-5, 1.75); f.len(7, .8); const x = 44 - 8.6 * t; o.at(x, -1.75, -1, 0); L.forEach(g => { g.visible = x < 22; g.material.opacity = Math.min(1, Math.max(0, (22 - x) / 10)); }); red.forEach(g => { g.material.opacity = .8; }); };
}};
/** A front tyre goes flat: straight wheel, no hard braking, then off to the edge. */
S.prokol = {duration: 9, cut: true, still: 3.5, camera: {fov: 30, from: [-9, 12, 18], to: [1.2, 0, 2.4]}, build(k) {
  k.road({lanes: 2}); const blue = k.car(k.T.blue), p = k.path(GREEN, .42), P = [0, 1, 2, 3].map(() => k.ball(k.dark ? '#AEB4BC' : '#FFFFFF', .28)), x = t => curve([[0, -24], [1.4, -12], [3.4, 0], [5.8, 8.2], [7.4, 9.6], [9, 9.7]], t), Z = q => 1.75 + 4.1 * smooth(-3, 8.5, q) + .22 * (smooth(-11, -9.5, q) - smooth(-9, -6.5, q)), hot = k.ball(RED, .42); hot.scale.set(1, .5, .5);
  return t => { const X = x(t), d = (Z(X + .2) - Z(X - .2)) / .4; blue.at(X, Z(X), 1, d); blue.brake(t > 4.8); blue.signal(t > 2 && blink(t) ? 2 : 0); const c = Math.cos(Math.atan(d)), s = Math.sin(Math.atan(d)), wx = X + 1.3 * c - .9 * s, wz = Z(X) + 1.3 * s + .9 * c; hot.position.set(wx, .5, wz + .1); hot.on(t > 1.4 ? .55 + .35 * Math.sin(t * 7) : 0); P.forEach((b, i) => { const u = (t * 1.1 + i / 4) % 1; b.position.set(wx - u * 2.2, .55 + u * .7, wz + .2); b.scale.setScalar(.4 + u); b.on(t > 1.4 && t < 4 ? (1 - u) * .7 : 0); }); const L = []; for (let q = X + 3; q < 12.4; q += .4) L.push([q, Z(q)]); p.show(L, smooth(1.8, 2.3, t) * (1 - smooth(5, 5.8, t))); };
}};
/** Tyre pressure: too low, right, too high, and the print each tyre leaves. */
S.shyny = {bench: true, duration: 8, still: 3, camera: {fov: 24, from: [0, 7.2, 14.6], to: [0, -.35, .9]}, build(k) {
  const {THREE} = k, root = k.group(); k.floor(-1.62); const red = k.T.red, W = [['мало', -3.4, [[-.52, .3], [.52, .3]], red, .9, 1.14], ['норма', 0, [[0, 1.28]], k.T.green, 1, 1], ['забагато', 3.4, [[0, .46]], red, 1.03, .95]].map(([n, x, bands, c, sy, sx]) => {
    const g = k.group(root, x, -1.6 + 1.45 * sy, -.9), q = k.group(g); g.scale.set(sx, sy, 1); wheel(k, q, 0, 1.45, 1.35); k.bake(q); k.box(1.9, .05, 2.6, k.M(k.dark ? '#3A4250' : '#FFFFFF', {roughness: .9}), x, -1.58, 2.5, root, .02); const m = bands.map(([bx, w]) => { const o = k.group(root, x + bx, -1.52, 2.5); for (let i = -4; i <= 4; i++) k.box(w, .03, .17, k.lit(c, .95), 0, 0, i * .24, o, .01); return o; });
    const b = badge(THREE, root, n, x, 1.9, -.9, .62, c, '#FFFFFF', n.length * .5 + .6); b.on(1); return {q, m}; });
  return t => W.forEach(o => { o.q.rotation.x = -t / 8 * TAU * 2; });
}};
/** Two seconds of looking at a phone at 50 km/h. */
S.telefon = {duration: 7, cut: true, still: 3.3, camera: {fov: 36, from: [-13, 16, 21], to: [1.6, 0, .4]}, build(k) {
  k.road({near: false}); const {THREE} = k, blue = k.car(k.T.blue), a = k.area(AMBER), ph = k.solid([[1.15, 2.1, .16, '#2A2F38', 0, 0, 0], [.98, 1.8, .18, '#8FB0F2', 0, .02, 0]], .08), chip = badge(THREE, k.scene, '2 с = 28 м', 0, 1.2, 6.4, 2, '#FFFFFF', '#2B2622', 4.3), kid = k.person('#E8835B', 1.15), U = 1.55, v = 50 / 3.6 / U, X0 = -11, X1 = X0 + 28 / U;
  return t => { const s = Math.min(t, 3.4), d = Math.max(0, t - 3.4), T = Math.min(d, .9), x = X0 - 2.1 + v * (s - 1.4) + v * T - v / 1.8 * T * T; blue.at(x, 1.75); blue.brake(t > 3.4); const on = t > 1.4 && t < 3.4; ph.visible = t > .9 && t < 3.5; ph.position.set(x, 3.6, 1.75); ph.rotation.y = -.55; ph.rotation.x = -.2; a.set(X0, Math.min(X1, x + 2.1), .4, 3.1, t > 1.4 ? 1 : 0); chip.position.x = (X0 + X1) / 2; chip.on(smooth(2.3, 2.7, t)); const u = smooth(1.6, 4, t); kid.at(13.2, 6.4 - 4 * u, 0, -1); kid.walk(u > 0 && u < 1 ? t * 10 : 0); };
}};
/** Right foot: the heel stays opposite the brake, only the toe goes over to the accelerator. */
S.pedali = {bench: true, duration: 7, still: 1.4, camera: {fov: 24, from: [5.6, 7.6, 9.4], to: [.35, .1, -.3]}, build(k) {
  const {THREE} = k, root = k.group(), shoe = k.M(k.dark ? '#5D6B80' : '#3C4658', {roughness: .7}), sole = k.M(k.dark ? '#C9CED6' : '#F2F3F5', {roughness: .8}), pants = k.M(k.T.blue, {roughness: .85}); k.floor(-.62);
  k.box(6.4, .3, 6.4, k.M(k.dark ? '#3A4352' : '#8D99A8', {roughness: .95}), .3, -.45, 0, root, .14); const ped = (x, w, h, m) => { const g = k.group(root, x, .35, -2.15); g.rotation.x = -.45; k.box(w, h, .16, k.black, 0, 0, 0, g, .06); for (let i = -1; i <= 1; i++) k.box(w * .8, .07, .05, m, 0, i * h * .26, .1, g, .02); k.rod(.06, 1.3, k.steel, 0, h / 2 + .5, -.1, g); return g; };
  const br = ped(-.75, 1.35, .85, k.M(RED, {roughness: .6})), gas = ped(1.35, .72, 1.3, k.M(k.T.green, {roughness: .6})), F = k.group(root, -.7, -.3, .75);
  k.box(.78, .14, 2.5, sole, 0, .07, -.95, F, .07); k.box(.74, .5, 1.1, shoe, 0, .36, -.25, F, .22); k.box(.72, .36, 1.5, shoe, 0, .3, -1.3, F, .17); bone(k, [0, .55, -.05], [0, 2.1, 1.5], .33, .42, pants, F); const mark = k.ring(.5, .62, .03, k.accent, -.7, -.28, .75, root, 'y');
  const N = [['1', -1.75, .1, .9, '#D9632F'], ['2', -.75, 1.5, -2.2, RED], ['3', 1.35, 1.75, -2.2, '#1E9C5B']].map(([n, x, y, z, c]) => badge(THREE, root, n, x, y, z, .72, c)); N[0].on(1);
  return t => { const u = smooth(2.3, 3, t) - smooth(5.5, 5.9, t), a = wave(.6, 1, 1.9, 2.2, t) + wave(5.95, 6.2, 6.6, 6.95, t), b = wave(3.2, 3.6, 5, 5.3, t); F.rotation.y = -.72 * u; br.rotation.x = -.45 - .22 * a; br.position.z = -2.15 - .16 * a; gas.rotation.x = -.45 - .2 * b; gas.position.z = -2.15 - .1 * b; N[1].on(1 - .6 * u); N[2].on(.4 + .6 * u); N[1].pop(1 + .2 * a); N[2].pop(1 + .2 * b); mark.scale.setScalar(1); };
}};
/** Narrow place: whoever has the obstacle on their side waits. */
S.rozizd = {duration: 10, cut: true, still: 2.6, camera: {fov: 36, from: [-15, 15, 20], to: [.5, 0, .4]}, build(k) {
  k.road(); const blue = k.car(k.T.blue), o = k.car('#E99A6C', true), st = k.car('#8CC3A8'), a = k.area(AMBER), p = k.path(GREEN, .42), X = t => curve([[0, -19], [1.9, -7.4], [4.1, -7.4], [6.4, 1.5], [10, 25]], t), Z = x => 1.75 - 3.1 * (smooth(-6, -.6, x) - smooth(7, 12.5, x)); st.at(3.2, 2.3);
  return t => { const x = X(t), d = (Z(x + .2) - Z(x - .2)) / .4; blue.at(x, Z(x), 1, d); blue.brake(t > .7 && t < 4.1); blue.signal(blink(t) ? (t > 3.4 && x < 0 ? -1 : x > 5 && x < 13 ? 1 : 0) : 0); o.at(21 - 8.2 * t, -1.75, -1, 0); a.set(-.6, 7, -3.3, -.2, wave(.3, .7, 3.6, 4, t) * .9); const P = []; for (let q = x + 2.6; q < 13; q += .4) P.push([q, Z(q)]); p.show(P, wave(3.7, 4.1, 6.2, 6.8, t)); };
}};
/** Backing into a bay square to the road. */
S.riad = {duration: 9, cut: true, still: 4.5, camera: {fov: 36, from: [-9, 17, -9.5], to: [1.2, 0, 4.9]}, build(k) {
  const {THREE} = k, f = (w, h, d, c, x, y, z) => { const m = k.mesh(k.scene, new THREE.BoxGeometry(w, h, d), k.M(c), x, y, z); m.receiveShadow = true; }; f(200, .2, 160, k.T.grass, 0, .1, 0); f(200, .3, 17.6, k.T.road, 0, .17, 3.2); f(200, .3, .3, k.T.curb, 0, .19, 12.1); f(200, .3, .3, k.T.curb, 0, .19, -5.7); for (let i = -6; i <= 6; i++) f(.13, .02, 5.2, k.T.paint, i * 3.1 + 1.55, .33, 9.2); k.trees([[-13, 15.5, 1.1], [-5, 16.5, 1.25], [4, 15.3, 1], [12, 16.8, 1.2], [20, 15.4, 1.1]]);
  const blue = k.car(k.T.blue), p = k.path(GREEN, .42), E = q => [5.4 * (1 - Math.sin(q)), 2.4 + 6.7 * (1 - Math.cos(q)), q]; ['#E8C75F', null, '#8CC3A8', '#E99A6C'].forEach((c, i) => c && k.car(c).at((i - 1) * 3.1, 9.1, 0, i % 2 ? 1 : -1)); k.car('#B9A7D8').at(-6.2, 9.1, 0, -1);
  return t => { const q = smooth(2.2, 7.2, t) * PI / 2; if (t < 1.8) blue.at(curve([[0, -13], [1.8, 5.4]], t), 2.4); else { const [x, z] = E(q); blue.at(x, z, Math.cos(q), -Math.sin(q)); } blue.brake(t > 1.3 && t < 2.2 || t > 6.9); blue.signal(t > .4 && t < 7 && blink(t) ? 1 : 0); const P = []; for (let a = q + .25; a <= PI / 2; a += .06) P.push(E(a).slice(0, 2)); p.show(P, P.length > 3 ? wave(1.9, 2.3, 5.6, 6.2, t) : 0); };
}};
/** Braking: the heavy box rests against the seat, the loose one flies over it. */
S.vantazh = {bench: true, duration: 6, cut: true, still: 2.75, camera: {fov: 25, from: [2.2, 4.6, 14.5], to: [.3, .45, 0]}, build(k) {
  const {THREE} = k, root = k.group(), seatM = k.M(k.dark ? '#4E5868' : '#75818F', {roughness: .9}), trim = k.M(k.dark ? '#626E80' : '#8D98A6', {roughness: .9}), card = k.M('#C99A63', {roughness: .9}), tape = k.M('#A87A4E', {roughness: .9}); k.floor(-1.5);
  k.box(8.4, .24, 2.9, k.M(k.dark ? '#3A4352' : '#AEB7C2', {roughness: .95}), .2, -1.32, 0, root, .1); k.box(2, .5, 2.3, seatM, 1.55, -.72, 0, root, .2); const bk = k.group(root, .55, -.9, 0); bk.rotation.z = .16; k.box(.5, 2.7, 2.3, seatM, 0, 1.3, 0, bk, .2); for (const z of [-.55, .55]) k.box(.34, .6, .7, trim, .02, 2.95, z, bk, .14);
  k.box(2.5, .12, 2.5, trim, -1.25, 1.02, 0, root, .05); k.box(.25, 2.5, 2.6, trim, -2.75, .05, 0, root, .1); const box = (w, h, d, x, y, g = root) => { const q = k.group(g, x, y, 0); k.box(w, h, d, card, 0, 0, 0, q, .05); k.box(w + .02, h * .99, .22, tape, 0, .01, 0, q, .03); return q; }; box(1.75, 1.5, 1.9, -.75, -.43); const fly = box(.85, .62, .95, -1.3, 1.4);
  const ar = k.group(root, 0, 3.35, 0); k.box(1.7, .13, .13, k.lit(RED, .95), -.2, 0, 0, ar, .03); const tip = k.add(new THREE.ConeGeometry(.22, .5, 20), k.lit(RED, .95), .85, 0, 0, ar); tip.rotation.z = -PI / 2; const A = badge(THREE, root, '1', -.75, -.4, 1.3, .78, '#1E9C5B'), B = badge(THREE, fly, '2', 0, .75, .5, .78, RED); A.on(1); B.on(1);
  return t => { const s = Math.max(0, t - 1.5), q = Math.min(s, 1.02), x = -1.3 + 1.1 * q + 2.5 * q * q, y = s < .45 ? 1.4 : 1.4 + .9 * Math.min(1, (q - .45) * 3) - 1.25 * Math.max(0, q - .6) ** 2 * 5; fly.position.set(x, y + (s < .45 ? 0 : 0), 0); fly.rotation.z = -Math.max(0, q - .35) * 1.5; ar.visible = t > 1.4 && t < 5.2; root.position.x = -.12 * wave(1.4, 1.7, 2.4, 3, t); };
}};
export {badge};
export default S;
