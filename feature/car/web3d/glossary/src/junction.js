// Scenes at crossroads, crossings and lights.
import {run, route, smooth} from './kit.js';
const VIEW = {fov: 35, from: [-15, 21, 21], to: [0, 0, 1]}, blink = t => t * 1.5 % 1 < .55, wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);
const drive = (car, r, s) => car.at(...r.at(s));
const S = {};
/** Equal crossroads: the car coming from the right goes first. `first`: blue has the right of way, else blue gives way. */
const order = first => ({duration: 8, cut: true, still: first ? 2.7 : 3, camera: VIEW, build(k) {
  k.cross(); const blue = k.car(k.T.blue), o = k.car('#E99A6C'), p = k.path(), go = first ? blue : o, wait = first ? o : blue, a = route([[1.75, 26], [1.75, -40]]), b = route([[-30, 1.75], [45, 1.75]]), s = run([[0, 9], [1.2, 9], [3, 0], [4.4, 0], [6, 8], [8, 10]]);
  return t => { drive(go, a, 1 + 8.4 * t); drive(wait, b, 3.2 + s(t)); wait.brake(t > 1.2 && t < 4.4); const f = 1 + 8.4 * t; p.show(a.part(Math.max(8, f - 14), Math.min(f + 7, 48)), wave(.8, 1.4, 4, 4.6, t)); };
}});
S.daty = order(false); S.perevaha = order(true);
S.perekhrestia = {duration: 7, cut: true, still: 3.5, camera: VIEW, build(k) {
  const c = k.cross(), a = [0, 1, 2].map(() => k.area('#F0A63C', .35)), A = c.half, cars = [[k.car(k.T.blue), route([[-34, 1.75], [40, 1.75]]), 8, 0], [k.car('#E8C75F', true), route([[34, -1.75], [-40, -1.75]]), 8, -2], [k.car('#E99A6C'), route([[1.75, 60], [1.75, -40]]), 9.5, 0]], H = c.half + 3;
  return t => { const n = wave(.4, 1, 6, 6.6, t) * (.75 + .15 * Math.sin(t * 4)); a[0].set(-H, H, -A, A, n); a[1].set(-A, A, -H, -A, n); a[2].set(-A, A, A, H, n); cars.forEach(([m, r, v, d]) => drive(m, r, d + v * t)); };
}};
S.povorot = {duration: 9, cut: true, still: 5.4, camera: VIEW, build(k) {
  k.cross(); const blue = k.car(k.T.blue), o = k.car('#E8C75F', true), p = k.path(), r = route([[-30, 1.75], [1.75, 1.75], [1.75, -40]], 6), s = run([[0, 9], [1.6, 7], [3.2, 0], [4, 0], [5.6, 5], [9, 9]]);
  return t => { const d = 7 + s(t); drive(blue, r, d); blue.brake(t > 1.4 && t < 4); blue.signal(t < 7 && blink(t) ? -1 : 0); o.at(27 - 9 * t, -1.75, -1, 0); p.show(r.part(22, Math.min(47, Math.max(d + 6, 37))), wave(1.2, 1.8, 6.6, 7.2, t)); };
}};
S.rozvorot = {duration: 9, cut: true, still: 4.4, camera: {fov: 37, from: [-17, 23, 24], to: [-1, 0, 0]}, build(k) {
  k.cross({lanes: 2}); const blue = k.car(k.T.blue), p = k.path(), r = route([[-34, 1.75], [4, 1.75], [4, -5.25], [-40, -5.25]], 3.5), s = run([[0, 10], [1.8, 5], [3, 4], [5.6, 4], [9, 9]]);
  return t => { const d = 8 + s(t); drive(blue, r, d); blue.signal(t < 6 && blink(t) ? -1 : 0); blue.brake(t > .4 && t < 2.4); p.show(r.part(24, Math.min(62, Math.max(d + 6, 54))), wave(.8, 1.4, 6.6, 7.2, t)); };
}};
S.perekhid = {duration: 9, cut: true, still: 4.2, camera: {fov: 34, from: [-13, 14, 19], to: [0, 0, 0]}, build(k) {
  k.road(); k.zebra(4); const blue = k.car(k.T.blue), p = k.person(), q = k.person('#7FA6E8'), s = run([[0, 8], [1, 8], [3, 0], [6.4, 0], [8, 7], [9, 8]]), a = k.area('#F0A63C', .342);
  return t => { blue.at(-18 + s(t), 1.75); blue.brake(t > 1 && t < 6.4); p.at(3.5, 7.5 - 1.9 * t, 0, -1); p.walk(t * 7); q.at(4.6, -7.5 + 1.9 * t, 0, 1); q.walk(t * 7 + 1); a.set(2.3, 5.7, -3.5, 3.5, wave(1, 1.6, 6.4, 7, t) * .55); };
}};
/** Railway across the road: the barrier goes down, the train passes, the barrier goes up. */
const crossing = (camera, still) => ({duration: 11, cut: true, still, camera, build(k) {
  k.road({near: false, far: false}); const {THREE} = k, blue = k.car(k.T.blue), s = run([[0, 8], [1, 8], [2.8, 0], [8.4, 0], [10, 7], [11, 8]]), X = 5;
  const ties = []; for (let z = -60; z < 60; z += 1.1) ties.push([2.6, .1, .3, '#8A7A68', 0, .3, z]); k.solid([...ties, [.12, .16, 120, '#C3C8CE', -.76, .37, 0], [.12, .16, 120, '#C3C8CE', .76, .37, 0]], .01).at(X, 0, 0, -1);
  const wagon = c => k.solid([[2.9, 3.1, 12, c, 0, 2.5, 0], [2.94, .9, 11, '#2E3D4E', 0, 3, 0], [2.94, .3, 12.02, '#F2C95A', 0, 1.5, 0], [2.2, .7, 11, '#2A2E34', 0, .8, 0]], .16), T = ['#6E97D6', '#6E97D6', '#6E97D6'].map(wagon);
  const arm = (x, z, side) => { const g = new THREE.Group(); for (let i = 0; i < 8; i++) k.mesh(g, new THREE.BoxGeometry(.12, .2, .55), k.M(i % 2 ? '#F4F4F0' : '#E5534B'), 0, 0, -side * (.3 + i * .55)).castShadow = true; g.position.set(x, 1.35, z); k.scene.add(g); k.solid([[.4, 1.3, .4, '#F4F4F0', 0, .9, 0], [.42, .3, .42, '#E5534B', 0, 1, 0]]).at(x, z); return g; };
  const A = arm(X - 5, 4.8, 1), B = arm(X + 5, -4.8, -1), lamps = [-1, 1].map(i => { const b = k.ball('#FF3B30', .24); b.position.set(X - 5.3, 2.7, 5.4 + i * .36); return b; }); k.solid([[.14, 2.4, .14, '#8A919A', 0, 1.4, 0], [.2, .5, 1.3, '#23282E', .12, 2.7, 0]]).at(X - 5, 5.4, 1, 0).rotation.y = 0;
  return t => { const down = smooth(.6, 2, t) - smooth(7, 8.4, t); A.rotation.x = 1.4 * (1 - down); B.rotation.x = -1.4 * (1 - down); lamps.forEach((l, i) => l.on(t < 7.4 && (Math.floor(t * 2) % 2 === i) ? 1 : .15)); T.forEach((w, i) => w.at(X, 66 + i * 12.6 - 21 * (t - .2), 0, -1)); blue.at(-19 + s(t), 1.75); blue.brake(t > 1 && t < 8.4); };
}});
S.pereizd = crossing({fov: 36, from: [-17, 16, 20], to: [1, 0, 0]}, 4.2); S.shlahbaum = crossing({fov: 32, from: [-14, 8, 13], to: [-1, .8, 1.6]}, 2.9);
S.svitlofor = {duration: 11, cut: true, still: 5.6, camera: {fov: 30, from: [-15, 7.5, 12], to: [-1, 1.7, 2]}, build(k) {
  k.road({near: false}); k.solid([[.4, .02, 3.1, k.T.paint, 0, .335, 0]], .01).at(.4, 1.8, 0, -1); const blue = k.car(k.T.blue), o = k.car('#E8C75F', true), s = run([[0, 6], [2.4, 6], [4.6, 0], [8.1, 0], [9.8, 6], [11, 8]]);
  k.solid([[.18, 3, .18, '#4E555E', 0, 1.8, 0], [.5, 2.3, .85, '#23282E', 0, 4, 0], [.06, 2.6, 1.15, '#F2F2F2', .24, 4, 0]]).at(2.6, 4.9).rotation.y = 0;
  const L = ['#FF4B3E', '#FFC43D', '#35D07F'].map((c, i) => { const b = k.ball(c, .29); b.scale.x = .4; b.position.set(2.32, 4.72 - i * .72, 4.9); return b; });
  return t => { const c = t < 2 ? [0, 0, 1] : t < 3.2 ? [0, 0, t * 2 % 1 < .5 ? 1 : 0] : t < 4.4 ? [0, 1, 0] : t < 7 ? [1, 0, 0] : t < 8 ? [1, 1, 0] : [0, 0, 1]; L.forEach((l, i) => l.on(c[i] || .12)); o.at(-9 + 9 * t, 1.75); blue.at(-21.5 + s(t), 1.75); blue.brake(t > 2.4 && t < 8.1); };
}};
export default S;
