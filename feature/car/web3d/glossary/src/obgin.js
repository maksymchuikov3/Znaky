// «Обгін» (ПДР п. 1.10): lets the oncoming car pass, signals, leaves for the oncoming lane, passes, returns.
import {EAST, WEST, curve, smooth} from './kit.js';
const LANE = 1.75, SPEED = 54 / 7; // the slower car, m/s; 54 m = 3 repeats of the scenery → seamless loop
const AHEAD = [[0, -27], [1.7, -9.5], [2.6, -8.2], [3.3, -5], [4.9, 8], [5.6, 13.5], [7, 30]]; // blue car relative to the slower one, m
const x = t => curve(AHEAD, t), z = t => LANE - 2 * LANE * (smooth(2.55, 3.55, t) - smooth(4.75, 5.75, t));
export default {
  duration: 7, still: 4.1, camera: {fov: 33, from: [-13, 15, 20], to: [1.5, 0, -.6]},
  build(k) {
    const road = k.road(), slow = k.car('#E99A6C'), blue = k.car(k.T.blue), oncoming = k.car('#E8C75F', true), zone = k.zone(-1.72, 3.2), path = k.path();
    slow.position.z = LANE; slow.rotation.y = EAST; oncoming.position.z = -LANE; oncoming.rotation.y = WEST;
    return t => {
      road.position.x = -(SPEED * t % 18);
      const e = .02, dx = (x(t + e) - x(t - e)) / (2 * e) + SPEED, dz = (z(t + e) - z(t - e)) / (2 * e);
      blue.position.x = x(t); blue.position.z = z(t); blue.rotation.y = EAST - Math.atan2(dz, dx) * 1.25;
      oncoming.position.x = 34 - 21 * t; oncoming.visible = oncoming.position.x > -40;
      const blink = t * 1.5 % 1 < .55; blue.signal(!blink ? 0 : t > 1.9 && t < 3.4 ? -1 : t > 4.5 && t < 5.75 ? 1 : 0);
      zone.show(smooth(2.5, 3, t) - smooth(5.2, 5.8, t));
      const P = [], end = Math.min(t + .62, 6.25); for (let q = 2.45; q <= end; q += .03) P.push([x(q) + SPEED * (q - t), z(q)]);
      path.show(P, smooth(2.45, 2.8, t) - smooth(6, 6.6, t));
    };
  },
};
