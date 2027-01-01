// Scenes about headlights: always at night.
import {smooth} from './kit.js';
const wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t), VIEW = {fov: 34, from: [-15, 13, 18], to: [3, 0, 0]}, WARM = '#FFE9A8', S = {};
const beam = (reach, low) => ({duration: 6, night: true, still: 2, camera: VIEW, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), f = k.fan(blue, WARM, low ? .62 : .4);
  return t => { r.shift(9 * t); blue.at(-6, 1.75); f.len(reach, .8); };
}});
S.blyzhne = beam(12, true); S.dalne = beam(34, false);
S.auto_dalne = {duration: 8, night: true, still: 5.2, camera: VIEW, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), o = k.car('#E8C75F', true), f = k.fan(blue, WARM, .46), g = k.fan(o, WARM, .6), X = t => 62 - 17 * t;
  return t => { r.shift(9 * t); blue.at(-6, 1.75); o.at(X(t), -1.75, -1, 0); g.len(11, .7); f.len(34 - 23 * wave(1, 1.7, 4.4, 5.2, t), .8); };
}};
S.zaslipl = {duration: 7, night: true, cut: true, still: 2.9, camera: {fov: 34, from: [-15, 5.5, 5.5], to: [4, .6, -.4]}, build(k) {
  const r = k.road(), blue = k.car(k.T.blue), o = k.car('#E8C75F', true), f = k.fan(o, '#FFF6DC', .5), L = [-.62, .62].map(x => { const g = k.glare(o, 1); g.position.set(x, .8, -2.3); return g; }), v = t => 6 - 4 * smooth(2.4, 4, t);
  return t => { r.shift(6 * t); blue.at(-5, 1.75); blue.brake(t > 2.4); const x = 46 - 11.5 * t; o.at(x, -1.75, -1, 0); const n = smooth(40, 8, x) || 0, k2 = Math.max(0, Math.min(1, (46 - x) / 36)); f.len(26, .85); L.forEach(g => g.scale.setScalar(x > -5 ? 1.6 + 5 * k2 * k2 : 1)); };
}};
export default S;
