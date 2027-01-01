// Scenes on a straight road. x = along the road (our direction), z = across; the lane next to the middle is z = 1.75.
import {EAST, WEST, curve, run, smooth} from './kit.js';
export const VIEW = {fov: 33, from: [-13, 15, 20], to: [1.5, 0, -.6]}, WIDE = {fov: 37, from: [-14, 18, 24], to: [0, 0, 0]}, CLOSE = {fov: 30, from: [-9, 9, 14], to: [.6, 0, .6]};
const AMBER = '#F0A63C', RED = '#E5534B', GREEN = '#22B36A', V = 54 / 7;
const blink = (t, hz = 1.5) => t * hz % 1 < .55;
const wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);

/** Stop from `v` m/s: starts at x0, brakes at `t0` with deceleration `a` → {x(t), stop, end}. */
function braking(x0, v, t0, a) { const T = v / a; return {start: x0 + v * t0, end: x0 + v * t0 + v * T / 2, stop: t0 + T, x: t => t < t0 ? x0 + v * t : x0 + v * t0 + (u => v * u - a * u * u / 2)(Math.min(t - t0, T))}; }
function child(k, x, from, to, t0, t1) { const p = k.person('#E8835B', 1.15); return t => { const u = smooth(t0, t1, t); p.at(x, from + (to - from) * u, 0, to > from ? 1 : -1); p.walk(u > 0 && u < 1 ? t * 11 : 0); }; }

const S = {};
S.vyperedzhennia = {duration: 7, still: 3.6, camera: VIEW, build(k) {
  const r = k.road({lanes: 2}), slow = k.car('#E99A6C'), blue = k.car(k.T.blue), p = k.path();
  const X = [[0, -26], [2.5, -7], [4.6, 7], [7, 29]], x = t => curve(X, t);
  return t => { r.shift(V * t); slow.at(0, 5.25); blue.at(x(t), 1.75); const P = [], e = x(t) + 7.5, b = Math.max(-40, x(t) - 14); for (let q = b; q <= e; q += .5) P.push([q, 1.75]); p.show(P, wave(.8, 1.4, 5.4, 6.2, t)); };
}};
S.perestr = {duration: 8, still: 3.1, camera: VIEW, build(k) {
  const r = k.road({lanes: 2}), blue = k.car(k.T.blue), p = k.path(), v = 72 / 8, z = t => 5.25 - 3.5 * (smooth(2.2, 3.9, t) - smooth(6, 7.7, t));
  return t => { r.shift(v * t); const dz = (z(t + .03) - z(t - .03)) / .06; blue.at(0, z(t), v, dz * 1.2); blue.signal(!blink(t) ? 0 : t > .8 && t < 3.8 ? -1 : t > 4.7 && t < 7.6 ? 1 : 0);
    const P = [], go = t < 4.6 ? 2 : 5.8; for (let q = go; q <= t + 1; q += .04) P.push([v * (q - t), z(q)]); p.show(P, t < 4.6 ? wave(2, 2.3, 4, 4.5, t) : wave(5.8, 6.1, 7.4, 7.9, t)); };
}};
S.dystantsia = {duration: 7, still: 1, camera: VIEW, build(k) {
  const r = k.road(), lead = k.car('#E99A6C'), blue = k.car(k.T.blue), a = k.area(GREEN), g = t => 13 - 3.6 * wave(1.8, 3.6, 4.6, 6.6, t);
  return t => { r.shift(V * t); const c = -2; blue.at(c - 5, 1.75); lead.at(c - 5 + g(t) + 1.2, 1.75); lead.brake(t > 1.6 && t < 3.4); blue.brake(t > 2.4 && t < 3.9); a.set(c - 5 + 2.3, c - 5 + g(t) - 1.1, .5, 3, 1); };
}};
S.interval = {duration: 7, still: 3.4, camera: VIEW, build(k) {
  const r = k.road({lanes: 2}), b = k.bike(), blue = k.car(k.T.blue), a = k.area(GREEN), x = t => curve([[0, -26], [2.6, -4], [4.4, 4], [7, 28]], t);
  return t => { r.shift(36 / 7 * t); b.at(0, 6.2); blue.at(x(t), 1.9); a.set(x(t) - 2, x(t) + 2, 2.95, 5.85, wave(1.9, 2.6, 4.3, 5, t)); };
}};
S.halmovyi = {duration: 7, cut: true, still: 4.8, camera: WIDE, build(k) {
  k.road(); const blue = k.car(k.T.blue), a = k.area(RED), b = braking(-24, 11, 1.5, 4.8);
  return t => { const x = b.x(t), on = t > 1.5; blue.at(x, 1.75); blue.brake(on); a.set(b.start + 2.1, x + 2.1, .4, 3.1, on ? 1 : 0); };
}};
const stopping = both => ({duration: 8, cut: true, still: both ? 5.8 : 3.1, camera: WIDE, build(k) {
  k.road({near: false}); const blue = k.car(k.T.blue), a = k.area(AMBER), r = k.area(RED), b = braking(-25, 10, 2.2, 4.4), kid = child(k, 14, 6, -6.5, 1, 6), seen = b.x(1.2) + 2.1;
  return t => { const x = b.x(t); kid(t); blue.at(x, 1.75); blue.brake(t > 2.2); a.set(seen, Math.min(x, b.start) + 2.1, .4, 3.1, t > 1.2 ? 1 : 0); r.set(b.start + 2.1, x + 2.1, .4, 3.1, both && t > 2.2 ? 1 : 0); };
}});
S.zup_shliakh = stopping(true); S.chas_reak = stopping(false);
S.dvi_sec = {duration: 7, cut: true, still: 3.2, camera: {fov: 37, from: [-15, 17, 23], to: [-1, 0, 0]}, build(k) {
  k.road({near: false}); const lead = k.car('#E99A6C'), blue = k.car(k.T.blue), a = k.area(GREEN), post = k.solid([[.35, 2.6, .35, '#F4F4F0', 0, 1.6, 0], [.4, .5, .4, '#E5534B', 0, 2.3, 0]]), v = 7.5, X = 5, n = [0, 1].map(i => { const b = k.ball(GREEN, .6); b.position.set(X - .8 + i * 1.6, 4, 4.9); return b; });
  post.at(X, 4.9);
  return t => { const f = X - 2.1 + v * (t - 1.7); lead.at(f, 1.75); blue.at(f - 2 * v, 1.75); const u = t - 1.45; a.set(X, X + Math.min(2, Math.max(0, u)) * v, .4, 3.1, u > 0 ? wave(-1, 0, 2.4, 3, u) * .8 : 0); n[0].on(u > 1 ? 1 : .18); n[1].on(u > 2 ? 1 : .18); };
}};
S.zupynka = {duration: 10, cut: true, still: 4.6, camera: CLOSE, build(k) {
  k.road(); const blue = k.car(k.T.blue), p = k.person(), s = run([[0, 8], [1, 8], [3, 0], [7, 0], [9, 7], [10, 9]]);
  return t => { const x = -15.5 + s(t), z = 1.75 + .75 * (smooth(.8, 2.8, t) - smooth(7.2, 9, t)); blue.at(x, z, 1, .09 * wave(.8, 1.6, 2.2, 2.9, t) - .09 * wave(7.2, 7.8, 8.4, 9, t)); blue.brake(t > 1 && t < 7); blue.signal(!blink(t) ? 0 : t < 3 ? 1 : t > 5.8 && t < 9 ? -1 : 0);
    const u = Math.max(0, t - 3.8), d = Math.min(1, u / 2.4); p.visible = t > 3.8; p.at(.7 + d * .2, 3.9 + d * 3.6, .05, 1); p.walk(d < 1 ? t * 8 : 0); };
}};
S.avariyka = {duration: 6, still: 2.1, camera: VIEW, build(k) {
  k.road({lanes: 2}); const blue = k.car(k.T.blue), o = k.car('#E8C75F', true), q = k.car('#8CC3A8');
  return t => { blue.at(0, 5.7); blue.signal(blink(t, 1.5) ? 2 : 0); o.at(-30 + 11.5 * t, 1.75); q.at(38 - 13 * t, -1.75, -1, 0); };
}};
S.vymush = {duration: 8, cut: true, still: 5.2, camera: CLOSE, build(k) {
  k.road({lanes: 2}); const blue = k.car(k.T.blue), s = run([[0, 8], [1.4, 8], [4, 0], [8, 0]]), puffs = [0, 1, 2, 3, 4].map(() => k.ball(k.dark ? '#AEB4BC' : '#FFFFFF', .3));
  return t => { const x = -21 + s(t); blue.at(x, 5.25 + .4 * smooth(1.6, 3.8, t), 1, .05 * wave(1.6, 2.4, 3, 3.8, t)); blue.brake(t > 1.6 && t < 4.2); blue.signal(t > 1.8 && blink(t) ? 2 : 0);
    puffs.forEach((b, i) => { const u = (t * .7 + i / 5) % 1; b.position.set(x + 1.5 - u * .8, 1.45 + u * 2.3, 5.55); b.scale.setScalar(.5 + u * 1.5); b.on(t > 1.2 ? (1 - u) * .75 : 0); }); };
}};
S.znak_avar = {duration: 6, still: 1.2, camera: {fov: 38, from: [-19, 14, 21], to: [-2, 0, 1]}, build(k) {
  k.road({lanes: 2, near: false}); const blue = k.car(k.T.blue), o = k.car('#E8C75F', true), a = k.area(AMBER), {THREE} = k, g = new THREE.Group();
  const tri = (r, c, z) => { const m = new THREE.Mesh(new THREE.CircleGeometry(r, 3, Math.PI / 2), new THREE.MeshBasicMaterial({color: c, side: THREE.DoubleSide})); m.position.z = z; g.add(m); };
  tri(1.05, '#D93A35', 0); tri(.56, k.T.road, .02); tri(.56, k.T.road, -.02); g.position.set(-12.6, .95, 5.6); g.rotation.y = -Math.PI / 2; k.scene.add(g);
  return t => { blue.at(9.5, 5.7); blue.signal(blink(t) ? 2 : 0); a.set(-12.5, 7.3, 5.2, 6, .8); o.at(-34 + 12.5 * t, 1.75); };
}};
S.pokazhchyky = {duration: 6, still: 1.05, camera: {fov: 28, from: [-9, 7, 10], to: [0, .4, 1.6]}, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), p = k.path('#F0A63C');
  return t => { r.shift(6 * t); const left = t < 3, u = t % 3; blue.at(0, 1.75); blue.signal(u > .35 && u < 2.7 && blink(u - .35) ? (left ? -1 : 1) : 0);
    const s = left ? -1 : 1, P = []; for (let q = 0; q <= 1.001; q += .05) P.push([3 + q * 3.6, 1.75 + s * 1.5 * q * q]); p.show(P, wave(.3, .6, 2.3, 2.7, u)); };
}};
const blind = lamp => ({duration: 8, still: 4, camera: {fov: 33, from: [-14, 15, 18], to: [-1, 0, .6]}, build(k) {
  const r = k.road({lanes: 2}), blue = k.car(k.T.blue), m = k.moto(), a = k.area(AMBER), b = k.area(AMBER), l = k.ball('#FF9F1C', .24), x = t => curve([[0, -24], [2.4, -6], [5.4, -3.6], [8, 24]], t);
  return t => { r.shift(9 * t); blue.at(0, 5.25); m.at(x(t), 2); const d = x(t), inside = smooth(-9, -7, d) - smooth(-1.6, 0, d); a.set(-7.8, -.9, .4, 3.3, lamp ? .25 + .6 * inside : .5 + .4 * inside); b.set(-7.8, -.9, 7.1, 9.2, lamp ? 0 : .5); l.position.set(1, 1.42, 4.25); l.on(lamp ? inside : 0); };
}});
S.slipa = blind(false); S.bsm = blind(true);
S.buksyr = {duration: 6, still: 2, camera: VIEW, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), o = k.car('#E99A6C'), L = 5, rope = k.solid([[L, .07, .07, '#F4E3B5', 0, .8, 0], [.04, .3, .3, '#E5534B', -1.2, .68, 0], [.04, .3, .3, '#E5534B', 1.2, .68, 0]], .01); rope.rotation.y = 0;
  return t => { r.shift(6 * t); blue.at(5, 1.75); o.at(5 - 4.15 - L, 1.75); o.signal(blink(t) ? 2 : 0); rope.position.set(5 - 2.05 - L / 2, 0, 1.75); };
}};
const slide = esp => ({duration: 7, cut: true, still: esp ? 3 : 3.3, camera: VIEW, build(k) {
  const r = k.road({lanes: 2}), blue = k.car(k.T.blue), c = k.dark ? '#1E2126' : '#4A4F57', L = k.path(c, .2, false), R = k.path(c, .2, false), hot = k.ball(RED, .5, blue); hot.position.set(-1.05, .4, -1.3); hot.scale.set(.35, 1, 1);
  const yaw = t => esp ? -.3 * wave(1.6, 2.6, 2.8, 3.7, t) : -.78 * wave(1.6, 3.2, 3.6, 5, t) + .3 * wave(4, 4.9, 5, 6.1, t), z = t => 3.5 + (esp ? .5 : 1.6) * wave(1.8, 3.4, 4, 6, t), v = 9;
  return t => { r.shift(v * t); const y = yaw(t); blue.at(0, z(t), Math.cos(y), Math.sin(y)); hot.on(esp ? wave(2, 2.3, 3.4, 3.8, t) * .85 : 0);
    [[L, -.85], [R, .85]].forEach(([p, s]) => { const P = []; for (let q = 1.9; q <= Math.min(t, esp ? 3.6 : 5.6); q += .04) { const a = yaw(q); P.push([v * (q - t) - 1.35 * Math.cos(a) - s * Math.sin(a), z(q) - 1.35 * Math.sin(a) + s * Math.cos(a)]); } p.show(P, .7); }); };
}});
S.zanos = slide(false); S.esp = slide(true);
S.acc = {duration: 8, still: 3.4, camera: VIEW, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), lead = k.car('#E99A6C'), f = k.fan(blue, '#4F9BE8', .3), g = t => 15 - 5 * wave(.8, 3, 4.4, 7.4, t);
  return t => { r.shift(9 * t); blue.at(-7, 1.75); lead.at(-7 + g(t), 1.75); lead.brake(t > .8 && t < 2.4); blue.brake(t > 1.6 && t < 2.8); f.len(g(t) - 4.4, .8 + .15 * Math.sin(t * Math.PI * 2)); };
}};
const crashless = own => ({duration: 7, cut: true, still: own ? 3.2 : 2, camera: WIDE, build(k) {
  k.road(); const blue = k.car(k.T.blue), lead = k.car('#E99A6C'), f = k.fan(blue, '#4F9BE8', .36), b = own ? braking(-25, 10, 2.15, 6.4) : braking(-25, 10, 2, 5.4), warn = k.ball(RED, .4);
  lead.at(b.end + (own ? 5.6 : 6), 1.75); lead.brake(true);
  return t => { const x = b.x(t), gap = lead.position.x - x - 4.2, near = t > 1.1; blue.at(x, 1.75); blue.brake(t > (own ? 2.15 : 2)); f.mat.color.set(near ? RED : '#4F9BE8'); f.len(Math.min(16, gap), near && t < 3.6 && !own ? (blink(t, 4) ? 1 : .25) : .85); warn.position.set(x, 2.9, 1.75); warn.on(!own && near && t < 3.4 && blink(t, 4) ? 1 : 0); };
}});
S.aeb = crashless(true); S.fcw = crashless(false);
const lane = keep => ({duration: 7, still: 3.1, camera: CLOSE, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), a = k.area(keep ? GREEN : RED, .35), z = t => 1.75 - (keep ? .75 : 1.25) * wave(.8, 3, keep ? 3.1 : 3.6, keep ? 4.8 : 5.2, t), v = 72 / 7;
  return t => { r.shift(v * t); blue.at(0, z(t), v, (z(t + .03) - z(t - .03)) / .06 * 1.4); const near = wave(1.7, 2.3, 4.2, 4.8, t); a.set(-40, 60, -.2, .2, keep ? near * 1.5 : near > .3 && blink(t, 4) ? 1.5 : 0); };
}});
S.lka = lane(true); S.ldw = lane(false);
S.ess = {duration: 7, cut: true, still: 2.35, camera: {fov: 35, from: [-17, 11, 16], to: [-2, 0, .5]}, build(k) {
  k.road(); const lead = k.car('#E99A6C'), blue = k.car(k.T.blue), b = braking(-16, 11, 1.5, 6), c = braking(-31, 11, 2.1, 5.4);
  return t => { lead.at(b.x(t), 1.75); const on = t > 1.5 && t < 5.4; lead.brake(t > 1.5); lead.signal(on && blink(t, 4) ? 2 : 0); blue.at(c.x(t), 1.75); blue.brake(t > 2.1); };
}};
S.pereshkoda = {duration: 8, cut: true, still: 4.1, camera: WIDE, build(k) {
  k.road(); const blue = k.car(k.T.blue), p = k.path(), box = k.solid([[1.5, 1.1, 1.5, '#C99A63', 0, .9, 0], [1.52, .14, 1.52, '#A87A4E', 0, .9, 0]]), s = run([[0, 9], [1.4, 5], [8, 8]]), Z = x => 1.75 - 3.3 * (smooth(-7, 1, x) - smooth(8, 16, x)); box.at(4.5, 2.2);
  return t => { const x = -20 + s(t), dz = Z(x + .3) - Z(x - .3); blue.at(x, Z(x), .6, dz); blue.brake(t < 1.4 && t > .3); blue.signal(!blink(t) ? 0 : x > -14 && x < 0 ? -1 : x > 6 && x < 15 ? 1 : 0);
    const P = []; for (let q = -9; q <= Math.min(x + 6.5, 19); q += .4) P.push([q, Z(q)]); p.show(P, wave(1.6, 2.1, 6.8, 7.4, t)); };
}};
S.nebezpeka = {duration: 7, cut: true, still: 3, camera: WIDE, build(k) {
  k.road({near: false}); const blue = k.car(k.T.blue), b = braking(-24, 10, 1.9, 5.2), kid = child(k, 7.5, 6.5, -6.5, 1.1, 5.4), a = k.area(RED);
  return t => { kid(t); blue.at(b.x(t), 1.75); blue.brake(t > 1.9); a.set(5.4, 9.6, .2, 3.3, wave(1.2, 1.7, 5, 5.6, t) * (blink(t, 2) ? 1 : .55)); };
}};
S.kolona_tz = {duration: 6, still: 1, camera: {fov: 35, from: [-19, 16, 22], to: [0, 0, 0]}, build(k) {
  const r = k.road(), T = ['#7BBF8E', '#7FA4D8', '#7BBF8E'].map(c => k.truck(c)); return t => { r.shift(9 * t); T.forEach((q, i) => q.at(12 - i * 12.5, 1.75)); };
}};
S.vykhid = {duration: 8, cut: true, still: 2.7, camera: {fov: 30, from: [-10, 10, -13], to: [-1, 0, 1]}, build(k) {
  k.road({far: false}); const blue = k.car(k.T.blue), b = k.bike(), a = k.area(RED), hinge = new k.THREE.Group(), d = k.mesh(hinge, new k.THREE.BoxGeometry(.08, .75, 1.05), k.M(k.T.blue), 0, 0, .52); d.castShadow = true; hinge.position.set(-.93, .78, .42); blue.add(hinge); blue.at(1, 2.3);
  return t => { const x = -17 + 5.2 * t; b.at(x, .35); hinge.rotation.y = -.18 * smooth(1, 1.5, t) - .95 * smooth(5, 6, t); const w = wave(1.3, 1.6, 4, 4.4, t); a.set(-7, 1.6, -.4, 1.2, w * (blink(t, 3) ? 1 : .5)); };
}};
S.park = {duration: 8, cut: true, still: 4.2, camera: {fov: 35, from: [-10, 12, 17], to: [.5, 0, 3]}, build(k) {
  k.road({lanes: 2, near: false}); const A = k.car('#E8C75F'), B = k.car('#8CC3A8'), blue = k.car(k.T.blue), p = k.path(), Z = u => 3.2 + 2.6 * smooth(0, 1, u), X = u => 6.1 - 6.1 * u; A.at(-6.1, 5.8); B.at(6.1, 5.8);
  return t => { const x0 = t < 1.6 ? 6.1 - 14 * (1 - t / 1.6) ** 2 : 0, u = smooth(2, 6.2, t), dz = (Z(u + .01) - Z(u - .01)) / .02; if (t < 1.6) blue.at(x0, 3.2); else blue.at(X(u), Z(u), 6.1, -dz); blue.signal(t > .6 && t < 6.2 && blink(t) ? 1 : 0); blue.brake(t > 1 && t < 2 || t > 6);
    const P = []; for (let q = 0; q <= 1.001; q += .03) P.push([X(q), Z(q)]); p.show(P, wave(1.7, 2, 5.4, 6, t)); };
}};
S.parktronik = {duration: 7, cut: true, still: 4.4, camera: {fov: 30, from: [-14, 9, 11], to: [-3, 0, 1.2]}, build(k) {
  k.road({near: false}); const blue = k.car(k.T.blue), wall = k.solid([[.5, 1.1, 4, k.dark ? '#8C929B' : '#D9D3C8', 0, .85, 0]]), arcs = [0, 1, 2].map(i => { const m = new k.THREE.Mesh(new k.THREE.RingGeometry(1.1 + i * .75, 1.5 + i * .75, 24, 1, Math.PI * 1.25, Math.PI / 2), new k.THREE.MeshBasicMaterial({transparent: true, side: k.THREE.DoubleSide, depthWrite: false})); m.rotation.x = -Math.PI / 2; m.position.set(0, .06, 1.4); blue.add(m); return m; });
  wall.at(-8.6, 1.75, 0, 1); wall.rotation.y = 0;
  return t => { const u = smooth(.6, 5, t), x = 3.5 - 9.1 * u, gap = x - 2.1 + 8.35; blue.at(x, 1.75); blue.brake(t > 4.4); const n = gap > 4 ? 0 : gap > 2.2 ? 1 : 2; arcs.forEach((m, i) => { m.material.color.set([GREEN, AMBER, RED][n]); m.visible = i <= 2 - n && gap < 7.5; m.material.opacity = n === 2 || blink(t, 1.5 + n * 2) ? .9 : .25; }); };
}};
S.rcta = {duration: 8, cut: true, still: 2.7, camera: {fov: 35, from: [-15, 17, 20], to: [-1, 0, 2.5]}, build(k) {
  k.road({near: false}); k.solid([[15, .3, 8, k.T.road, 0, .18, 7.6], ...[-6, -3, 0, 3, 6].map(x => [.12, .02, 4.8, k.T.paint, x - 1.5 + 1.5, .335, 8.8])], .01); const A = k.car('#E8C75F'), B = k.car('#8CC3A8'), blue = k.car(k.T.blue), o = k.car('#E99A6C'), f = k.fan(blue, RED, .7, 2, -Math.PI * .62, 0), s = run([[0, 0], [.8, 1.6], [1.6, 1.6], [2.1, 0], [4.6, 0], [5.6, 2.2], [8, 2.2]]);
  A.at(-4.5, 8.6, 0, 1); B.at(4.5, 8.6, 0, 1);
  return t => { const z = 8.6 - s(t); blue.at(-1.5, z, 0, 1); blue.brake(t > 1.6 && t < 4.7); o.at(-26 + 7.6 * t, 1.75); f.len(9, wave(1.2, 1.5, 3.6, 4.1, t) * (blink(t, 3) ? 1 : .45)); };
}};
export default S;
