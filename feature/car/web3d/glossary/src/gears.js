// Gears and the gearbox: every pair keeps its true ratio, so teeth stay in mesh.
import {TAU, clamp} from './bench.js';
import {smooth} from './kit.js';
const PI = Math.PI, S = {}, wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);
const dot = (k, r, z, parent, mat) => k.rod(.11, .06, mat || k.accent, 0, r, z, parent, 'z', .11, 20);

S.peredatne = {bench: true, duration: 8, still: 1, camera: {fov: 24, from: [2.5, 4, 14.5], to: [0, .1, 0]}, build(k) {
  k.floor(-2.75); const m = .16, a = k.gear(12, m, .8, k.accent, {bore: .2}), b = k.gear(36, m, .8, k.steel, {bore: .25}); k.scene.add(a, b); a.position.x = -2.88 - .96 + 1.6; b.position.x = 1.6; k.rod(.2, 1.7, k.black, 0, 0, 0, a, 'z'); k.rod(.25, 1.7, k.black, 0, 0, 0, b, 'z'); dot(k, .55, .4, a, k.M('#fff')); dot(k, 2.42, .4, b); k.bake(a); k.bake(b);
  const A = k.turnArrow(1.35, 2.5, -1.7, k.T.accent, .05), B = k.turnArrow(3.15, .75, .7, k.T.blue, .05); A.position.set(-2.24, 0, .2); B.position.set(1.6, 0, .2);
  return t => { const q = -t / 8 * 3 * TAU; a.rotation.z = q; b.rotation.z = k.mate(q, 12, 36, 0); };
}};
S.planet = {bench: true, duration: 12, still: 2, camera: {fov: 24, from: [3.2, 3.6, 14.5], to: [0, .05, 0]}, build(k) {
  // sun 20, planet 16, ring 52: ring held → carrier turns 20/72; carrier held → ring turns back 20/52
  k.floor(-2.95); const root = k.group(); root.rotation.y = -.12; const m = .09, sun = k.gear(20, m, .55, k.accent, {bore: .24}), rg = k.gear(52, m, .6, k.steel, {inner: true, rim: .22}), car = k.group(root), P = []; root.add(sun, rg); k.rod(.24, 1.3, k.black, 0, 0, .1, sun, 'z', .24, 6); k.bake(sun);
  k.ring(1.05, 2.15, .12, k.alu, 0, 0, -.42, car); for (let i = 0; i < 3; i++) { const g = k.gear(16, m, .5, k.M(k.T.blue, {metalness: .3, roughness: .4}), {bore: .2}), a = i * TAU / 3 + PI / 2; k.rod(.19, .95, k.alu, Math.cos(a) * 1.62, Math.sin(a) * 1.62, -.05, car, 'z'); root.add(g); P.push([g, a]); } k.bake(car); k.bake(rg);
  const clamps = k.group(root); for (const a of [-PI * .5, PI * .17, PI * .83]) { const c = k.group(clamps); c.rotation.z = a; k.box(.22, .7, .7, k.M(k.T.red), 0, 0, 0, c); c.userData.k = c.children[0]; }
  const hold = k.group(root); k.ring(.55, .75, .16, k.M(k.T.red), 0, 0, -.6, hold);
  // phase 1 (0–6): the ring is held; phase 2 (6–12): the carrier is held. Sun makes 3.6·n turns so every part meets its start.
  const sunTurns = 72 / 20, half = 6; return t => { const u = t < half ? t / half : 1, v = t < half ? 0 : (t - half) / half, e1 = u, s = -(e1 * sunTurns + v * 2.6) * TAU, c = -e1 * TAU, r = v * 2.6 * 20 / 52 * TAU; sun.rotation.z = s; car.rotation.z = c; rg.rotation.z = r + PI / 52; P.forEach(([g, a]) => { const d = a + c; g.position.set(Math.cos(d) * 1.62, Math.sin(d) * 1.62, 0); g.rotation.z = k.mate(s, 20, 16, d); }); const p = clamp(wave(-1, .3, 5.6, 6.1, t) + smooth(11.6, 12, t)); clamps.children.forEach(cl => { cl.userData.k.position.x = 2.95 - .13 * p + .25 * (1 - p); }); hold.visible = false; };
}};

/** Two-shaft gearbox (shafts along x). Gears on the lower shaft spin freely until a sliding sleeve locks them. */
function box(k, {focus = 'sleeve', lever = true} = {}) {
  const root = k.group(), D = 2.7, m = D * 2 / 48, pairs = [[14, 34], [20, 28], [26, 22], [31, 17]], X = [-2.55, -1.25, 1.05, 2.35], up = k.group(root, 0, 1.45, 0), low = k.group(root, 0, 1.45 - D, 0), G = []; T = [], on = new k.THREE.Color(k.T.blue); up.rotation.y = low.rotation.y = PI / 2;
  const U = k.group(up), O = k.group(low); k.rod(.24, 7.4, k.steel, 0, 0, -.35, U, 'z'); k.rod(.3, 7.6, k.steel, 0, 0, .45, O, 'z'); const hot = k.M(k.T.blue, {metalness: .3, roughness: .4});
  pairs.forEach(([a, b], i) => { const mt = k.steel.clone(); mt.userData.base = mt.color.clone(); T.push(mt); const p = k.gear(a, m, .62, mt, {web: false, bore: .2}); p.position.z = X[i]; U.add(p); const g = k.gear(b, m, .62, mt, {bore: .32}); g.position.z = X[i]; low.add(g); const s = i % 2 ? -1 : 1; const dg = k.gear(28, .04, .16, k.cast, {web: false, bore: .33}); dg.position.z = s * .4; g.add(dg); k.bake(g); G.push(g); });
  k.bake(U); const sl = [0, 2].map(i => { const c = (X[i] + X[i + 1]) / 2, g = k.group(low, 0, 0, c); const h = k.gear(28, .04, .3, k.cast, {web: false, bore: .3}); g.add(h); k.bake(g); const s = k.group(low, 0, 0, c); k.ring(.62, .86, .26, k.accent, 0, 0, .13 + .02, s); k.ring(.62, .78, .1, k.accent, 0, 0, 0, s); k.ring(.62, .86, .16, k.accent, 0, 0, -.1, s); k.bake(s); return {hub: g, s, c}; });
  k.bake(O); const forks = sl.map(o => { const g = k.group(root, o.c, 1.45 - D, 0); const h = new k.THREE.Shape(); h.absarc(0, 0, 1.06, PI * .12, PI * .88); h.absarc(0, 0, .84, PI * .88, PI * .12, true); h.closePath(); const p = k.plate(h, .1, k.alu, .05, 0, 0, g, .02); p.rotation.y = PI / 2; return g; }); forks.forEach(f => { f.visible = false; });
  /** `u` = angle of the input, `o` = angle of the output, `sel` = [sleeve A, sleeve B] in −1…1. */
  return {root, up, low, G, sl, X, set(u, o, sel) { T.forEach((q, i) => q.color.copy(q.userData.base).lerp(on, clamp((sel[i >> 1] * (i % 2 ? 1 : -1) - .6) * 3))); U.rotation.z = u; O.rotation.z = o; pairs.forEach(([a, b], i) => { G[i].rotation.z = k.mate(u, a, b, -PI / 2); }); sl.forEach((h, i) => { h.hub.rotation.z = h.s.rotation.z = o; h.s.position.z = h.c + sel[i] * .4; }); }};
}
S.mkpp = {bench: true, duration: 12, still: 2.2, camera: {fov: 24, from: [-4.5, 6.8, 16.5], to: [0, .1, 0]}, build(k) {
  const b = box(k); b.root.position.x = -.4; k.floor(-3.05); const lv = k.group(undefined, 0, 1.1, 0), R = [14 / 34, 20 / 28, 26 / 22, 31 / 17];
  const gate = k.group(undefined, 4.6, -.9, 2.2); gate.rotation.x = .5; k.box(1.7, 1.9, .16, k.M(k.dark ? '#2B3340' : '#FFFFFF', {roughness: .7}), 0, 0, 0, gate, .12); for (const x of [-.45, .45]) k.box(.14, 1.2, .05, k.black, x, 0, .08, gate, .02); k.box(1.04, .14, .05, k.black, 0, 0, .08, gate, .02); const knob = k.group(gate, 0, 0, 0); k.rod(.07, .5, k.steel, 0, 0, .3, knob, 'z'); k.add(new k.THREE.SphereGeometry(.24, 24, 16), k.accent, 0, 0, .62, knob); lv.visible = false;
  // [time, column, row]: 1 → 2 → 3 → 4 → neutral
  const K = [[0, 0, 0], [.4, -1, 0], [.8, -1, 1], [2.9, -1, 1], [3.5, -1, -1], [5.6, -1, -1], [5.9, -1, 0], [6.2, 1, 0], [6.5, 1, 1], [8.6, 1, 1], [9.2, 1, -1], [11.2, 1, -1], [11.6, 1, 0], [12, 0, 0]], at = (t, c) => { let i = 0; while (i < K.length - 2 && K[i + 1][0] <= t) i++; const a = K[i], q = K[i + 1]; return a[c] + (q[c] - a[c]) * smooth(a[0], q[0], t); };
  const SP = [[0, 0], [.8, .25], [2.9, .41], [3.5, .5], [5.6, .71], [6.5, .85], [8.6, 1.18], [9.2, 1.35], [11.2, 1.6], [12, 0]], N = 960, ou = [0], ins = [0], sp = t => { let i = 0; while (i < SP.length - 2 && SP[i + 1][0] <= t) i++; const a = SP[i], q = SP[i + 1]; return a[1] + (q[1] - a[1]) * (t - a[0]) / (q[0] - a[0]); };
  const eng = [[0, .8], [.8, .8], [2.9, 1], [3.5, .7], [5.6, 1], [6.5, .72], [8.6, 1], [9.2, .74], [11.2, .9], [12, .8]], es = t => { let i = 0; while (i < eng.length - 2 && eng[i + 1][0] <= t) i++; const a = eng[i], q = eng[i + 1]; return a[1] + (q[1] - a[1]) * (t - a[0]) / (q[0] - a[0]); };
  for (let i = 0; i < N; i++) { const t = (i + .5) / N * 12, row = at(t, 2), col = at(t, 1), g = Math.abs(row) > .85 ? (col < 0 ? (row > 0 ? 0 : 1) : (row > 0 ? 2 : 3)) : -1, w = es(t); ins.push(ins[i] + w); ou.push(ou[i] + (g < 0 ? sp(t) * .85 : w * R[g])); }
  const nI = Math.round(ins[N] / N * 12 * .5) * TAU, scale = nI / ins[N], oE = Math.round(ou[N] * scale / TAU * 28) / 28 * TAU, get = (A, t) => { const u = t / 12 * N, i = Math.min(N - 1, u | 0); return A[i] + (A[i + 1] - A[i]) * (u - i); };
  return t => { const row = at(t, 2), col = at(t, 1); b.set(get(ins, t) * scale, -get(ou, t) * scale - (oE - ou[N] * scale) * smooth(11.2, 12, t), [col < 0 ? -row : 0, col > 0 ? -row : 0]); knob.position.set(col * .45, row * .46, 0); };
}};
S.neitral = {bench: true, duration: 6, still: 1, camera: {fov: 24, from: [-4.5, 6.8, 15.5], to: [0, .1, 0]}, build(k) {
  const b = box(k); k.floor(-3.05); const A = k.turnArrow(.75, PI * .85, -1.5, k.T.accent, .05); A.position.set(-4.25, 1.45, 0); A.rotation.y = -PI / 2 + .5; return t => { b.set(t / 6 * 17 * TAU / 17 * 2, 0, [0, 0]); };
}};
S.synkhr = {bench: true, duration: 8, still: 3.2, camera: {fov: 24, from: [-5.5, 3.6, 10.5], to: [0, 0, 0]}, build(k) {
  // sleeve pushes the ring onto the cone, speeds become equal, then the sleeve slides over the dogs of the gear
  const root = k.group(); k.floor(-2.35); root.rotation.y = PI / 2; const sh = k.group(root), g = k.group(root, 0, 0, 1.55), r = k.group(root), sl = k.group(root), steel = k.steel, brass = k.M(k.T.accent, {metalness: .55, roughness: .35});
  k.rod(.42, 7, k.black, 0, 0, 0, sh, 'z'); const hub = k.gear(36, .062, .7, k.cast, {web: false, bore: .4}); hub.position.z = -1.1; sh.add(hub); k.bake(sh);
  const big = k.gear(34, .115, .75, k.M(k.T.blue, {metalness: .35, roughness: .4}), {bore: .45}); g.add(big); const dg = k.gear(36, .062, .2, k.M(k.T.blue, {metalness: .35, roughness: .4}), {web: false, bore: .45}); dg.position.z = -.55; g.add(dg); k.rod(.78, .5, steel, 0, 0, -.9, g, 'z', .98); k.bake(g);
  const rt = k.gear(36, .062, .16, brass, {web: false, bore: .92}); r.add(rt); k.ring(.9, 1.04, .34, brass, 0, 0, .05, r); k.bake(r); k.ring(1.17, 1.5, .3, k.alu, 0, 0, .28, sl); k.ring(1.17, 1.36, .22, k.alu, 0, 0, .02, sl); k.ring(1.17, 1.5, .3, k.alu, 0, 0, -.24, sl); k.bake(sl);
  const N = 480, gs = [0], w = t => 1 + 1.6 * (1 - smooth(2.4, 4, t)) * 1 + 1.6 * smooth(6.6, 7.8, t); for (let i = 0; i < N; i++) gs.push(gs[i] + w((i + .5) / N * 8)); const T1 = 2 * TAU, q = Math.round((gs[N] / N * T1) / (TAU / 34)) * TAU / 34 / gs[N], G = t => { const u = t / 8 * N, i = Math.min(N - 1, u | 0); return (gs[i] + (gs[i + 1] - gs[i]) * (u - i)) * q; };
  const off = (T1 * 4.4 / 8 - G(4.4)) % (TAU / 36); return t => { const a = t / 8 * T1, push = wave(1.2, 2.2, 6.2, 6.7, t), lock = wave(4.1, 4.7, 5.8, 6.3, t); sh.rotation.z = r.rotation.z = sl.rotation.z = a; g.rotation.z = G(t) + off; r.position.z = .12 + .2 * push; sl.position.z = -1.1 + .42 * push + 1.0 * lock; };
}};

/** Differential: pinion, crown wheel, cage with two satellites, two side gears. Axle = x. `set(l, r)` are wheel angles. */
function differ(k, {focus = 'sat', wheels = true, plates = false, lock = false, cross = false} = {}) {
  const m = (n, d) => [].concat(focus).includes(n) ? k.accent : d, root = k.group(), {THREE} = k, crown = k.group(root), cage = k.group(root), ax = [], sat = [], M = .125, bev = (n, w, mat, tp, o = {}) => k.gear(n, M, w, mat, {taper: tp, web: false, bore: .25, ...o});
  const cr = k.gear(40, .118, .42, m('main', k.steel), {web: false, bore: 1.25, taper: .9}); cr.rotation.y = PI / 2; cr.position.x = -1.42; crown.add(cr); k.ring(.45, 1.5, .16, m('main', k.cast), -1.52, 0, 0, crown, 'x'); k.bake(crown);
  const pin = k.group(root, -.95, 0, 2.62), pg = k.gear(11, .118, .85, m('main', k.steel), {web: false, bore: .15, taper: .82}); pg.rotation.y = PI; pg.position.z = -.1; pin.add(pg); k.rod(.26, 2.1, m('main', k.steel), 0, 0, 1.3, pin, 'z'); k.bake(pin);
  for (const s of [-1, 1]) { k.box(2.5, .16, .5, k.cast, -.1, s * 1.36, 0, cage, .05); k.rod(.13, .7, k.steel, 0, s * 1.15, 0, cage); } k.rod(.12, 2.4, k.steel, 0, 0, 0, cage); k.ring(.42, 1.42, .16, k.cast, 1.18, 0, 0, cage, 'x'); k.ring(.4, .66, .5, k.cast, 1.45, 0, 0, cage, 'x'); k.bake(cage);
  for (const s of [-1, 1]) { const g = k.group(root), sg = bev(14, .36, m('side', k.M(k.T.blue, {metalness: .35, roughness: .4})), .74); sg.rotation.y = -s * PI / 2; sg.position.x = s * .72; g.add(sg); k.rod(.22, 3.4, k.steel, s * 2.4, 0, 0, g, 'x'); if (plates) for (let i = 0; i < 3; i++) k.ring(.24, .84 + (i % 2) * .16, .06, i % 2 ? k.alu : m('plates', k.steel), s * (.93 + i * .075), 0, 0, g, 'x', .01); if (wheels) wheel(k, g, s * 4.35, .95); k.bake(g); ax.push(g); }
  for (const s of [-1, 1]) { const g = k.group(cage), q = bev(10, .3, m('sat', k.steel), .74, {bore: .14}); q.rotation.x = s * PI / 2; q.position.y = s * .92; g.add(q); k.bake(g); sat.push([g, s]); }
  return {root, crown, cage, pin, ax, set(l, r) { const c = (l + r) / 2, d = (r - l) / 2; crown.rotation.x = cage.rotation.x = c; ax[0].rotation.x = l; ax[1].rotation.x = r; sat.forEach(([g, s]) => { g.rotation.y = s * d * 1.4; }); pin.rotation.z = c * 40 / 11; }};
}
/** Wheel with tyre, five-spoke rim. */
function wheel(k, parent, x, r = 1, w = .55, axis = 'x') {
  const g = k.group(parent, x, 0, 0), V = k.THREE.Vector2, h = w / 2, t = k.add(new k.THREE.LatheGeometry([[.68, -h], [.92, -h], [.985, -h * .8], [1, -h * .45], [1, h * .45], [.985, h * .8], [.92, h], [.68, h]].map(([a, b]) => new V(a * r, b)), 56), k.rubber, 0, 0, 0, g); t.rotation.z = -PI / 2; k.ring(r * .62, r * .7, w * .9, k.alu, 0, 0, 0, g, 'x', .02); for (let i = 0; i < 5; i++) { const s = k.group(g); s.rotation.x = i * TAU / 5; k.box(w * .28, r * .56, r * .15, k.alu, w * .22, r * .38, 0, s, .03); k.box(w * .28, r * .56, r * .15, k.alu, -w * .22, r * .38, 0, s, .03); } k.ring(.02, r * .19, w * .8, k.alu, 0, 0, 0, g, 'x', .03);
  for (let i = 0; i < 36; i++) { const a = i / 36 * TAU, b = k.box(w * .9, .035, .05, k.M(k.dark ? '#2A3038' : '#272B32', {roughness: .95}), 0, Math.cos(a) * r, Math.sin(a) * r, g, .005); b.rotation.x = a; } return g;
}
/** Asphalt under the left wheel, mud under the right one. */
function ground(k, parent) { for (const s of [-1, 1]) { k.box(1.5, 1.62, 2.6, k.M(s < 0 ? (k.dark ? '#4A525F' : '#8C95A3') : '#8B6B50', {roughness: .92}), s * 4.35, -1.79, 0, parent, .1); } for (let i = 0; i < 9; i++) { const m = k.add(new k.THREE.SphereGeometry(.16 + i % 3 * .05, 14, 8), k.M('#76583F', {roughness: .95}), 3.85 + (i * .37) % 1, -.97, -1 + (i * .53) % 2, parent); m.scale.y = .35; } }
const DIF = {fov: 24, from: [3.2, 6.4, 15], to: [0, -.05, .5]};
S.dyfer = {bench: true, duration: 10, still: 6, camera: DIF, build(k) {
  const d = differ(k); d.root.rotation.y = .25; k.floor(-2.6); const A = [-1, 1].map(s => { const a = k.turnArrow(1.2, .6, 1.5, s < 0 ? k.T.blue : k.T.accent, .05); a.position.x = s * 4.8; a.rotation.y = PI / 2; d.root.add(a); return a; }); return t => { const u = t / 10, x = smooth(0, 1, 0), dl = smooth(3, 9.4, t); d.set(u * 2 * TAU + dl * -TAU, u * 2 * TAU + dl * TAU); };
}};
S.golovna_per = {bench: true, duration: 8, still: 1, camera: {fov: 24, from: [5.2, 5.2, 12.5], to: [-.2, .05, .9]}, build(k) { const d = differ(k, {focus: 'main', wheels: false}); d.root.rotation.y = .35; k.floor(-2.6); return t => { const a = t / 8 * TAU; d.set(a, a); }; }};
S.lsd = {bench: true, duration: 10, still: 5, camera: DIF, build(k) {
  // the right wheel starts to spin; the friction plates pull both wheels together again
  const d = differ(k, {focus: 'plates', plates: true}); d.root.rotation.y = .25; k.floor(-2.6); ground(k, d.root); return t => { const u = t / 10, x = smooth(1.5, 4, t) * TAU; d.set(u * TAU, u * TAU + x); };
}};
S.blok_dyf = {bench: true, duration: 8, still: 4.4, camera: DIF, build(k) {
  const d = differ(k, {focus: ''}); d.root.rotation.y = .25; k.floor(-2.6); ground(k, d.root); const s = k.group(d.root), c = k.gear(16, .085, .3, k.accent, {web: false, bore: .24}); c.rotation.y = PI / 2; s.add(c); k.ring(.3, .92, .16, k.accent, .24, 0, 0, s, 'x'); k.bake(s); const f = k.group(d.root), a = k.box(.12, 1.5, .3, k.black, 0, 1.55, 0, f); k.rod(.12, 1.9, k.steel, .6, 2.25, 0, f, 'x'); const N = 320, L = [0], w = t => 1.6 * (1 - wave(3, 3.4, 6.8, 7.6, t)); for (let i = 0; i < N; i++) L.push(L[i] + w((i + .5) / N * 8)); const g = t => { const u = t / 8 * N, i = Math.min(N - 1, u | 0); return (L[i] + (L[i + 1] - L[i]) * (u - i)) / L[N] * TAU; };
  return t => { const u = t / 8 * TAU * 1, on = wave(2.6, 3.4, 6.8, 7.4, t); d.set(u, u + g(t)); s.position.x = 2.5 - .48 * on; f.position.x = s.position.x + .24; s.rotation.x = d.ax[1].rotation.x; };
}};
S.masl_nasos = {bench: true, duration: 6, still: 1, camera: {fov: 24, from: [2, 2.6, 13], to: [0, 0, 0]}, build(k) {
  k.floor(-2.8); return pump(k);
}};
function pump(k) {
  // housing = plate with a figure-of-eight hole and two channels; oil runs round the outside, never through the mesh
  const {THREE} = k, m = .2, n = 12, C = m * n, r = C / 2 + .23, y = C / 2, s = new THREE.Shape(), W = 3.1, H = 2.75, h = new THREE.Path(), q = .5, b = Math.asin(q / r); s.moveTo(-W, -H); s.lineTo(W, -H); s.lineTo(W, H); s.lineTo(-W, H); s.closePath();
  h.moveTo(-W + .25, -q); const th = Math.asin((y - q) / r); h.lineTo(-Math.cos(th) * r, -q); h.absarc(0, -y, r, PI - th, TAU + th, false); h.lineTo(W - .25, -q); h.lineTo(W - .25, q); h.absarc(0, y, r, -th, PI + th, false); h.lineTo(-W + .25, q); h.closePath(); s.holes.push(h); const root = k.group(); k.plate(s, 1, k.alu, 0, 0, .55, root, .05, k.cutFace); k.box(W * 2, H * 2, .15, k.cast, 0, 0, -.5, root, .05);
  const oil = k.add(new THREE.ShapeGeometry(new THREE.Shape(h.getPoints(40)), 20), k.M(k.T.oil, {roughness: .3, transparent: true, opacity: .55}), 0, 0, -.38, root); const G = [1, -1].map(q => { const g = k.gear(n, m, .7, q > 0 ? k.accent : k.steel, {bore: .22}); g.position.set(0, q * y, .05); root.add(g); k.rod(.24, .95, k.black, 0, 0, .05, g, 'z'); k.bake(g); return g; });
  const R2 = r - .12, arc = q => { const P = [[-W + .1, q * .2, .45], [-1.9, q * .3, .45]]; for (let i = 0; i <= 10; i++) { const a = PI - .55 - i / 10 * (PI - 1.1) + 0; P.push([Math.cos(PI - (.62 - PI / 2 + 0) * 0 - 0) * 0 + Math.cos(PI + .62 - i / 10 * (PI + 1.24)) * R2, q * (y + Math.sin(PI + .62 - i / 10 * (PI + 1.24)) * R2), .45]); } P.push([1.9, q * .3, .45], [W - .1, q * .2, .45]); return P; };
  const F = [1, -1].map(q => k.flow(arc(q), 22, k.dark ? '#FFD27A' : '#B9770E', .075, root)); return t => { const a = -t / 6 * TAU; G[0].rotation.z = a; G[1].rotation.z = k.mate(a, n, n, -PI / 2); F.forEach(f => f.set(t / 6 * 12, 1)); };
}
export {differ, wheel, box};
export default S;
