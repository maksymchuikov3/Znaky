// «Будова»: climate, horn, emergency kit; boat: trim, inboard engine, rescue gear, bilge ventilation.
import {TAU} from './bench.js';
import {smooth} from './kit.js';
import {car, beads} from './drive.js';
import {decal, pill} from './budova.js';
import {sea, hull, motorboat} from './water.js';
const PI = Math.PI, S = {}, wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);
const note = k => pill(k.dark ? '#434C70' : '#CBD2F4', k.dark ? '#D3DAFB' : '#434F9F');

// Heater, then air conditioning: warm and cool air from the dashboard.
S.bd_klimat = {bench: true, duration: 10, still: 2.6, camera: {fov: 24, from: [0, 7.6, 15.5], to: [0, .2, 0]}, build(k) {
  const {root} = car(k), on = m => { m.depthTest = false; }; k.box(.9, .6, 1.1, k.cast, 0, .2, 2.3, root, .08); const core = k.box(1.5, .34, .34, k.accent.clone(), 0, .75, 1.25, root, .08); core.material.transparent = true; on(core.material); core.renderOrder = 5;
  const paths = [-.55, 0, .55].map(x => [[[x, .85, 1.1], [x, 1.25, .9], [x, 1.55, .45]], [[x, .8, 1.0], [x, .95, .2], [x * 1.1, .8, -.9]]]).flat(), flows = c => paths.map(P => { const b = beads(k, root, P, 5, c); on(b.mat); return b; }), W = flows(k.T.accent), C = flows(k.T.blue);
  const lab = decal(k, 2.9, .66, 0, 2.75, 0, root, note(k)); lab.material.depthTest = false; lab.rotation.y = -1.02; const warm = new k.THREE.Color(k.T.accent), cold = new k.THREE.Color(k.T.blue);
  return t => { const a = wave(.2, .7, 4.3, 4.9, t), b = wave(5.1, 5.6, 9.3, 9.9, t); W.forEach(f => f.set(t * 1.6, a)); C.forEach(f => f.set(t * 1.6, b)); core.material.color.copy(warm).lerp(cold, smooth(4.6, 5.3, t) - smooth(9.7, 10, t)); lab.draw(t < 5 ? 'Пічка' : 'Кондиціонер'); };
}};

// Horn: the pad of the steering wheel is pressed, sound waves spread.
S.bd_sygnal = {bench: true, duration: 6, still: 1.5, camera: {fov: 24, from: [3.4, 2.2, 14.5], to: [.5, 0, 0]}, build(k) {
  const root = k.group(undefined, -1.1), {THREE} = k; k.floor(-2.5); k.add(new THREE.TorusGeometry(1.85, .2, 20, 72), k.black, 0, 0, 0, root); for (const a of [0, PI, -PI / 2]) { const g = k.group(root); g.rotation.z = a; k.box(1.3, .3, .16, k.cast, 1.15, 0, -.05, g, .06); } k.rod(.3, 1.6, k.cast, 0, 0, -.9, root, 'z'); const pad = k.group(root); k.rod(.78, .34, k.accent, 0, 0, .1, pad, 'z'); k.tube([[-.28, .1, .3], [-.05, .1, .3], [.2, .32, .3], [.2, -.32, .3], [-.05, -.1, .3], [-.28, -.1, .3], [-.28, .1, .3]], .045, k.alu, pad);
  const W = [0, 1, 2].map(() => { const m = k.M(k.T.accent, {transparent: true}).clone(), g = k.add(new THREE.TorusGeometry(1, .06, 12, 40, 1.5), m, 1.0, .9, .3, root); g.castShadow = false; g.rotation.z = -.1; return [g, m]; });
  return t => { const p = Math.max(wave(.5, .7, 2.0, 2.2, t), wave(3.2, 3.4, 4.7, 4.9, t)); pad.position.z = -.16 * p; W.forEach(([g, m], i) => { const u = (t * 1.1 + i / 3) % 1; g.scale.setScalar(1.0 + u * 2.2); m.opacity = p * (1 - u); g.visible = m.opacity > .02; }); };
}};

// First-aid kit, extinguisher and the warning triangle.
S.bd_aptechka = {bench: true, duration: 7.5, still: .2, camera: {fov: 24, from: [1.4, 3.4, 15], to: [0, -.1, 0]}, build(k) {
  const {THREE} = k; k.floor(-1.9); const G = [-3.1, 0, 3.0].map(x => k.group(undefined, x)), green = k.M(k.T.green, {roughness: .55}), red = k.M(k.T.red, {roughness: .35}), white = k.M(k.dark ? '#E3E8EF' : '#FFFFFF', {roughness: .5});
  k.box(2.5, 1.9, .95, green, 0, -.9, 0, G[0], .16); k.box(1.1, .32, .08, white, 0, -.9, .5, G[0], .03); k.box(.32, 1.1, .08, white, 0, -.9, .5, G[0], .03); k.tube([[-.5, .05, 0], [-.42, .42, 0], [.42, .42, 0], [.5, .05, 0]], .09, k.black, G[0]);
  k.rod(.62, 2.4, red, 0, -.68, 0, G[1]); const cap = k.add(new THREE.SphereGeometry(.62, 30, 16, 0, TAU, 0, PI / 2), red, 0, .52, 0, G[1]); cap.scale.y = .6; k.rod(.64, .7, white, 0, -.7, 0, G[1]); k.rod(.17, .5, k.black, 0, 1.05, 0, G[1]); k.box(.95, .12, .2, k.black, .3, 1.38, 0, G[1], .05); k.box(.85, .1, .2, k.black, .26, 1.16, 0, G[1], .05); k.tube([[-.15, 1.1, 0], [-.75, .9, .1], [-.85, 0, .2], [-.72, -.75, .25]], .08, k.black, G[1]); k.ring(.1, .2, .06, k.accent, -.05, 1.1, .2, G[1]);
  const tri = (r, q) => { const s = new THREE.Shape(), P = a => [Math.cos(a) * r, Math.sin(a) * r]; for (let i = 0; i < 3; i++) s[i ? 'lineTo' : 'moveTo'](...P(PI / 2 + i * TAU / 3)); s.closePath(); if (q) { const h = new THREE.Path(); for (let i = 0; i < 3; i++) h[i ? 'lineTo' : 'moveTo'](Math.cos(PI / 2 - i * TAU / 3) * q, Math.sin(PI / 2 - i * TAU / 3) * q); h.closePath(); s.holes.push(h); } return s; }; k.plate(tri(1.75, .95), .14, red, 0, -.85, .1, G[2], .03); k.plate(tri(.9, .5), .1, k.accent, 0, -.85, .06, G[2], .02); for (const s of [-1, 1]) k.box(1.1, .1, .6, k.black, s * .9, -1.82, 0, G[2], .03);
  return t => G.forEach((g, i) => { const u = wave(.3 + i * 2.4, .8 + i * 2.4, 1.8 + i * 2.4, 2.5 + i * 2.4, t); g.position.y = .35 * u; g.scale.setScalar(1 + .08 * u); g.rotation.y = .45 * Math.sin(u * PI) * (t < 1.8 + i * 2.4 ? 1 : -1); });
}};

// Trim: the angle of the motor lifts or lowers the bow.
S.bd_trym = {bench: true, duration: 9, still: 2.5, camera: {fov: 24, from: [-3.2, 3.2, 12.5], to: [-.3, .25, 0]}, build(k) {
  const w = sea(k, 9, {scroll: 4, amp: .5}), b = motorboat(k, null, {motor: true}); w.mesh.material.transparent = true; w.mesh.material.opacity = .72; const up = k.arrow([2.6, .5, 1.3], [2.6, 1.7, 1.3], k.T.accent, .08), dn = k.arrow([2.6, 1.9, 1.3], [2.6, .8, 1.3], k.T.blue, .08);
  return t => { const u = wave(.8, 2, 3.4, 4.6, t) - wave(5, 6.1, 7.4, 8.6, t); w.set(t); b.motor.s.rotation.z = -.34 * u; b.motor.p.rotation.x = t / 9 * TAU * 30; b.position.y = .08 + .1 * Math.max(0, u); b.rotation.z = .03 + .1 * u; up.on(Math.max(0, u)); dn.on(Math.max(0, -u)); };
}};

/** A hull cut along the middle, so that the bilge is seen. */
const cutHull = k => { const {THREE} = k, g = k.group(), h = k.group(g), cut = new THREE.Plane(new THREE.Vector3(0, 0, -1), .3); hull(k, h, 6.6, 2.5, 1.0, .75, k.M(k.T.blue, {roughness: .35})); h.traverse(o => { if (o.isMesh) { o.material = o.material.clone(); o.material.clippingPlanes = [cut]; o.material.side = THREE.DoubleSide; } }); return g; };
const section = {fov: 24, from: [-3.4, 4.4, 12.4], to: [-.2, .1, 0]};

// Inboard engine: the shaft goes through the bottom to the propeller, the rudder turns the stream.
S.bd_statsionar = {bench: true, duration: 8, still: 1.3, camera: {...section, to: [-.5, 0, 0]}, build(k) {
  const g = cutHull(k); k.floor(-1.9); k.box(1.5, .7, .8, k.cast, .1, .0, .2, g, .1); k.box(1.2, .28, .6, k.accent, .1, .46, .2, g, .08); for (let i = 0; i < 4; i++) k.rod(.09, .16, k.alu, -.35 + i * .3, .66, .2, g); const sh = k.group(g, -.65, -.12, .2); sh.rotation.z = .17; const sp = k.group(sh); k.rod(.08, 3.1, k.steel, -1.55, 0, 0, sp, 'x'); k.rod(.17, .4, k.accent, -3.15, 0, 0, sp, 'x'); for (let i = 0; i < 3; i++) { const q = k.group(sp, -3.15); q.rotation.x = i / 3 * TAU; const l = k.add(new k.THREE.SphereGeometry(.34, 20, 14), k.accent, 0, .42, 0, q); l.scale.set(.16, 1, .62); l.rotation.y = .6; } k.rod(.2, .2, k.black, .0, 0, 0, sp, 'x');
  const r = k.group(g, -4.25, -.35, .2); k.rod(.07, 1.3, k.steel, 0, .35, 0, r); k.box(.62, .95, .1, k.M(k.T.green, {roughness: .5}), -.25, -.35, 0, r, .04); const f = k.flow([[-3.95, -.72, .2], [-4.6, -.75, .2], [-5.6, -.75, .2]], 7, k.dark ? '#BFE0FF' : '#2F73D0', .09, g);
  return t => { sp.rotation.x = t / 8 * TAU * 7; r.rotation.y = .5 * Math.sin(t / 8 * TAU); f.set(t * 3, .9); };
}};

// Petrol vapour gathers at the bottom; the fan blows it out before the start.
S.bd_vidsik = {bench: true, duration: 9, still: 1.9, camera: section, build(k) {
  const g = cutHull(k); k.floor(-1.9); k.box(1.5, .62, .8, k.M(k.T.red, {roughness: .45}), 1.0, -.12, .15, g, .12); k.rod(.13, .14, k.black, 1.0, .25, .15, g); k.box(1.1, .6, .7, k.cast, -1.7, -.15, .15, g, .1); k.tube([[.3, -.2, .3], [-.4, -.3, .35], [-1.15, -.2, .3]], .05, k.black, g);
  const P = [[-.3, -.5, .3], [-.35, .3, .3], [-.35, 1.0, .3], [-.9, 1.25, .3]]; k.tube(P, .16, k.glass(k.dark ? '#FFFFFF' : '#7F8EA3', .4), g); const fan = k.group(g, -.33, .15, .3); for (let i = 0; i < 4; i++) { const b = k.box(.2, .03, .09, k.accent, .1, 0, 0, k.group(fan), .01); b.parent.rotation.y = i * PI / 2; }
  const V = Array.from({length: 26}, (_, i) => { const m = k.M(k.T.oil, {transparent: true}).clone(), a = k.add(new k.THREE.SphereGeometry(.13, 14, 10), m, 0, 0, 0, g); a.castShadow = false; return [a, m, ((i * 37) % 26) / 26, ((i * 11) % 7) / 7]; }), out = k.flow([...P, [-2.0, 1.55, .3]], 9, k.T.oil, .08, g);
  return t => { const on = wave(2.4, 3, 7.2, 7.8, t), amount = smooth(0, 1.4, t) - smooth(3, 7, t); V.forEach(([a, m, x, y], i) => { a.position.set(-2.1 + 4.2 * x + .1 * Math.sin(t * 1.3 + i), -.58 + .22 * y + .03 * Math.sin(t * 2 + i), .3); m.opacity = .8 * amount; a.visible = amount > .02; }); fan.rotation.y = 9 * Math.max(0, t - 2.4); out.set(t * 2, on); };
}};

// Life jacket, ring and paddle.
S.bd_zasoby = {bench: true, duration: 7.5, still: .2, camera: {fov: 24, from: [1.2, 3.2, 15], to: [0, -.1, 0]}, build(k) {
  const {THREE} = k; k.floor(-2.0); const G = [-2.9, .5, 3.4].map(x => k.group(undefined, x)), or = k.M(k.T.accent, {roughness: .75}), white = k.M(k.dark ? '#E3E8EF' : '#FFFFFF', {roughness: .5}), red = k.M(k.T.red, {roughness: .5});
  for (const s of [-1, 1]) { k.box(.95, 2.5, .6, or, s * .56, -.7, 0, G[0], .2); k.box(.55, .7, .55, or, s * .72, .75, -.05, G[0], .18); k.box(.9, .14, .06, white, s * .56, -.1, .32, G[0], .02); } k.tube([[-.95, .95, -.1], [-.6, 1.35, -.25], [.6, 1.35, -.25], [.95, .95, -.1]], .2, or, G[0]); for (const y of [-.65, -1.35]) { k.box(2.15, .16, .08, k.black, 0, y, .33, G[0], .02); k.box(.34, .28, .12, k.alu, 0, y, .38, G[0], .04); }
  const ring = k.group(G[1], 0, -.6); k.add(new THREE.TorusGeometry(1.05, .34, 20, 60), white, 0, 0, 0, ring); for (let i = 0; i < 4; i++) { const h = k.group(ring); h.rotation.z = i * PI / 2; k.add(new THREE.TorusGeometry(1.05, .355, 20, 16, .55), red, 0, 0, 0, h); }
  const p = k.group(G[2], 0, -.2); p.rotation.z = -.16; k.rod(.09, 3.0, k.M(k.dark ? '#A98B6A' : '#C9A27A', {roughness: .8}), 0, .4, 0, p); k.box(.62, 1.15, .1, or, 0, -1.3, 0, p, .05); k.box(.5, .14, .16, k.black, 0, 1.95, 0, p, .06);
  return t => G.forEach((g, i) => { const u = wave(.3 + i * 2.4, .8 + i * 2.4, 1.8 + i * 2.4, 2.5 + i * 2.4, t); g.position.y = .3 * u; g.scale.setScalar(1 + .07 * u); g.rotation.y = .4 * Math.sin(u * PI) * (t < 1.8 + i * 2.4 ? 1 : -1); });
}};
export default S;
