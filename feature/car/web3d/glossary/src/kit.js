import * as THREE from 'three';
import {RoundedBoxGeometry} from 'three/addons/geometries/RoundedBoxGeometry.js';
import {mergeGeometries} from 'three/addons/utils/BufferGeometryUtils.js';

const THEMES = {
  light: {sky: '#E9EEF2', grass: '#B5D3A0', road: '#8C939D', curb: '#F1F2F3', paint: '#FFFFFF', hemi: ['#ffffff', '#b9c7a8', 1.5], sun: ['#fff3e0', 2.4],
    leaf: ['#7FB66A', '#8DC277', '#74AC62'], trunk: '#8B6A4E', blue: '#7C99E6', zone: .55},
  dark: {sky: '#262E39', grass: '#58705A', road: '#565A61', curb: '#6A717A', paint: '#D5DAE0', hemi: ['#E4E4E8', '#565c54', 2.5], sun: ['#EDEAEE', 2.1],
    leaf: ['#527F58', '#5E8F62', '#48744D'], trunk: '#5A4838', blue: '#8099DC', zone: .5},
  // Pictures about headlights are always at night.
  night: {sky: '#2A3340', grass: '#45594C', road: '#4C525B', curb: '#666D77', paint: '#D5DAE0', hemi: ['#C4CCDC', '#3e4842', 1.9], sun: ['#D3DCF4', 1],
    leaf: ['#3A5C42', '#44694C', '#33523B'], trunk: '#46392F', blue: '#8099DC', zone: .5},
};
export const EAST = -Math.PI / 2, WEST = Math.PI / 2; // heading of a car: +x, -x
export const smooth = (a, b, t) => { t = Math.min(1, Math.max(0, (t - a) / (b - a))); return t * t * (3 - 2 * t); };
/** Smooth curve through [time, value] points without overshoot. */
export function curve(K, t) {
  const n = K.length; let i = 0; while (i < n - 2 && t > K[i + 1][0]) i++;
  const d = j => (K[j + 1][1] - K[j][1]) / (K[j + 1][0] - K[j][0]);
  const m = j => j <= 0 ? d(0) : j >= n - 1 ? d(n - 2) : d(j - 1) * d(j) <= 0 ? 0 : 2 * d(j - 1) * d(j) / (d(j - 1) + d(j));
  const h = K[i + 1][0] - K[i][0], u = (t - K[i][0]) / h, u2 = u * u, u3 = u2 * u;
  return (2 * u3 - 3 * u2 + 1) * K[i][1] + (u3 - 2 * u2 + u) * h * m(i) + (3 * u2 - 2 * u3) * K[i + 1][1] + (u3 - u2) * h * m(i + 1);
}

/** Heading of a model for a direction on the ground. */
export const heading = (dx, dz) => Math.atan2(-dx, -dz);
/** [[time, speed], …], speed linear in between → t => distance. */
export function run(K) {
  const S = [0]; for (let i = 1; i < K.length; i++) S.push(S[i - 1] + (K[i][1] + K[i - 1][1]) / 2 * (K[i][0] - K[i - 1][0]));
  return t => { let i = 0; while (i < K.length - 2 && t > K[i + 1][0]) i++; const d = Math.min(t, K[K.length - 1][0]) - K[i][0], a = (K[i + 1][1] - K[i][1]) / (K[i + 1][0] - K[i][0]);
    return S[i] + K[i][1] * d + a * d * d / 2 + Math.max(0, t - K[K.length - 1][0]) * K[K.length - 1][1]; };
}
/** Broken line with rounded corners → {length, at(s): [x, z, dx, dz], part(a, b)}. */
export function route(P, radius = 5) {
  const L = [P[0]]; for (let i = 1; i < P.length - 1; i++) { const [a, b, c] = [P[i - 1], P[i], P[i + 1]], u = Math.hypot(a[0] - b[0], a[1] - b[1]), v = Math.hypot(c[0] - b[0], c[1] - b[1]), q = Math.min(radius, u / 2, v / 2);
    const p0 = [b[0] + (a[0] - b[0]) / u * q, b[1] + (a[1] - b[1]) / u * q], p1 = [b[0] + (c[0] - b[0]) / v * q, b[1] + (c[1] - b[1]) / v * q];
    for (let n = 0; n <= 14; n++) { const t = n / 14, m = 1 - t; L.push([m * m * p0[0] + 2 * m * t * b[0] + t * t * p1[0], m * m * p0[1] + 2 * m * t * b[1] + t * t * p1[1]]); } }
  L.push(P[P.length - 1]); const C = [0]; for (let i = 1; i < L.length; i++) C.push(C[i - 1] + Math.hypot(L[i][0] - L[i - 1][0], L[i][1] - L[i - 1][1]));
  const point = s => { let i = 0; while (i < L.length - 2 && s > C[i + 1]) i++; const d = C[i + 1] - C[i] || 1, u = (s - C[i]) / d; return [L[i][0] + (L[i + 1][0] - L[i][0]) * u, L[i][1] + (L[i + 1][1] - L[i][1]) * u]; };
  return {length: C[C.length - 1], at(s) { const p = point(s), a = point(s - 1.3), b = point(s + 1.3), l = Math.hypot(b[0] - a[0], b[1] - a[1]) || 1; return [p[0], p[1], (b[0] - a[0]) / l, (b[1] - a[1]) / l]; },
    part(a, b) { const out = [], n = Math.max(3, Math.min(150, Math.ceil((b - a) / .3))); if (b - a > .8) for (let i = 0; i <= n; i++) out.push(point(a + (b - a) * i / n)); return out; }};
}

export function kit(mode) {
  const dark = mode !== 'light', T = THEMES[mode], scene = new THREE.Scene(); scene.background = new THREE.Color(T.sky);
  scene.add(new THREE.HemisphereLight(...T.hemi));
  const sun = new THREE.DirectionalLight(...T.sun); sun.position.set(-14, 38, 20); sun.castShadow = true; sun.shadow.mapSize.set(1536, 1536);
  Object.assign(sun.shadow.camera, {left: -32, right: 45, top: 26, bottom: -26, near: 1, far: 90}); sun.shadow.bias = -.0006; sun.shadow.normalBias = .04; scene.add(sun);

  const mats = new Map();
  const M = (color, o = {}) => { const k = color + JSON.stringify(o); if (!mats.has(k)) mats.set(k, new THREE.MeshStandardMaterial({color, roughness: .85, ...o})); return mats.get(k); };
  const mesh = (parent, geo, mat, x = 0, y = 0, z = 0) => { const m = new THREE.Mesh(geo, mat); m.position.set(x, y, z); parent.add(m); return m; };

  /** One mesh per material instead of dozens of small ones. */
  function bake(group, cast = true) {
    group.updateMatrixWorld(true); const by = new Map(), inv = group.matrixWorld.clone().invert();
    group.traverse(o => { if (!o.isMesh) return;
      let g = o.geometry.index ? o.geometry.toNonIndexed() : o.geometry.clone();
      for (const a of Object.keys(g.attributes)) if (a !== 'position' && a !== 'normal') g.deleteAttribute(a);
      g.clearGroups(); g.applyMatrix4(inv.clone().multiply(o.matrixWorld)); if (!by.has(o.material)) by.set(o.material, []); by.get(o.material).push(g); });
    const out = new THREE.Group();
    for (const [mat, gs] of by) { const m = new THREE.Mesh(mergeGeometries(gs), mat); m.castShadow = cast; m.receiveShadow = true; m.frustumCulled = false; out.add(m); gs.forEach(g => g.dispose()); }
    return out;
  }

  function tree(parent, x, z, s, seed) {
    mesh(parent, new THREE.CylinderGeometry(.2 * s, .28 * s, 2 * s, 8), M(T.trunk), x, s, z);
    [[0, 3, 0, 1.5], [.7, 2.6, .4, 1], [-.6, 2.8, -.3, 1.05], [.1, 3.7, -.2, .95]].forEach(([dx, dy, dz, r], i) =>
      mesh(parent, new THREE.IcosahedronGeometry(r * s, 1), M(T.leaf[(seed + i) % 3], {flatShading: true}), x + dx * s, dy * s, z + dz * s));
  }
  const bush = (parent, x, z, n) => { for (let i = 0; i < n; i++) mesh(parent, new THREE.IcosahedronGeometry(.6, 1), M(T.leaf[i % 3], {flatShading: true}), x + i * .9, .55, z); };

  const flatBox = (g, w, h, d, c, y, z, x = 0) => mesh(g, new THREE.BoxGeometry(w, h, d), M(c), x, y, z);
  /**
   * Straight road along x, `lanes` in each direction (3.5 m wide, first lane centre at z = ±1.75). The scenery repeats every
   * 18 m: `shift(x)` moves the viewer along the road. `near: false` leaves the near side free of trees.
   */
  function road({lanes = 1, near = true, far = true} = {}) {
    const g = new THREE.Group(), flat = new THREE.Group(), f = (...a) => flatBox(flat, ...a), H = lanes * 3.5;
    f(300, .2, 200, T.grass, .1, 0); f(300, .3, .3, T.curb, .17, -H - .55); f(300, .3, .3, T.curb, .17, H + .55); f(300, .3, H * 2 + .8, T.road, .17, 0);
    for (const s of [-1, 1]) f(300, .02, .14, T.paint, .33, s * (H - .1));
    if (lanes > 1) for (const s of [-1, 1]) f(300, .02, .14, T.paint, .33, s * .14);
    for (let x = -90; x < 90; x += 6) { if (lanes === 1) f(3, .02, .16, T.paint, .33, 0, x); for (let l = 1; l < lanes; l++) for (const s of [-1, 1]) f(3, .02, .14, T.paint, .33, s * l * 3.5, x); }
    const e = H - 3.5;
    for (let k = -3; k < 5; k++) { const x = k * 18;
      if (far) { tree(g, x, -8.2 - e, 1.05, 0); tree(g, x + 9, -10.4 - e, 1.25, 1); bush(g, x + 13, -6.6 - e, 2); }
      if (near) { tree(g, x + 4.5, 9.5 + e, .8, 2); bush(g, x + 2, 7.4 + e, 2); } }
    const all = new THREE.Group(); all.add(bake(flat, false)); if (near || far) all.add(bake(g)); scene.add(all); all.shift = x => { all.position.x = -(x % 18); }; return all;
  }

  /** Crossroads of two equal roads, `lanes` in each direction. */
  function cross({lanes = 1, zebra = false} = {}) {
    const g = new THREE.Group(), flat = new THREE.Group(), f = (...a) => flatBox(flat, ...a), H = lanes * 3.5, A = H + .4;
    f(300, .2, 300, T.grass, .1, 0); f(300, .28, A * 2, T.road, .17, 0); f(A * 2, .281, 300, T.road, .17, 0);
    for (const sx of [-1, 1]) for (const sz of [-1, 1]) {
      f(140, .3, .3, T.curb, .17, sz * (A + .15), sx * (A + 73)); f(.3, .3, 140, T.curb, .17, sz * (A + 73), sx * (A + .15));
      // rounded corner of the carriageway
      const V = [], O = [sx * A, .325, sz * A], q = u => [sx * (A + 3 * (1 - u) * (1 - u)), .325, sz * (A + 3 * u * u)];
      for (let n = 0; n < 10; n++) { const a = q(n / 10), b = q((n + 1) / 10); V.push(...O, ...(sx * sz > 0 ? [...b, ...a] : [...a, ...b])); }
      const cg = new THREE.BufferGeometry(); cg.setAttribute('position', new THREE.Float32BufferAttribute(V, 3)); cg.setAttribute('normal', new THREE.Float32BufferAttribute(V.map((_, n) => n % 3 === 1 ? 1 : 0), 3)); mesh(flat, cg, M(T.road));
      tree(g, sx * (A + 7), sz * (A + 6), 1, sx + 2); tree(g, sx * (A + 16), sz * (A + 5), 1.15, sz + 2); tree(g, sx * (A + 5), sz * (A + 17), 1.1, 1); bush(g, sx * (A + 5) - .5, sz * (A + 3.2), 2); }
    const stop = A + (zebra ? 6.5 : 3);
    for (const s of [-1, 1]) for (let d = stop + 2; d < 70; d += 6) { f(3, .02, .16, T.paint, .33, 0, s * d + s * 1.5); f(.16, .02, 3, T.paint, .33, s * d + s * 1.5); for (let l = 1; l < lanes; l++) for (const q of [-1, 1]) { f(3, .02, .14, T.paint, .33, q * l * 3.5, s * d + s * 1.5); f(.14, .02, 3, T.paint, .33, s * d + s * 1.5, q * l * 3.5); } }
    scene.add(bake(flat, false), bake(g)); return {half: A, stop};
  }

  /** Zebra across the road along x. */
  function zebra(x, H = 3.5, w = 3.2) { const g = new THREE.Group(); for (let z = -H + .5; z < H; z += 1) flatBox(g, w, .02, .5, T.paint, .335, z, x); const b = bake(g, false); scene.add(b); return b; }

  function glow(w, d, color, opacity) {
    const c = document.createElement('canvas'); c.width = c.height = 64; const x = c.getContext('2d'), r = x.createRadialGradient(32, 32, 2, 32, 32, 32);
    r.addColorStop(0, color); r.addColorStop(1, color + '00'); x.fillStyle = r; x.fillRect(0, 0, 64, 64);
    const m = new THREE.Mesh(new THREE.PlaneGeometry(w, d), new THREE.MeshBasicMaterial({map: new THREE.CanvasTexture(c), transparent: true, opacity, depthWrite: false})); m.rotation.x = -Math.PI / 2; return m;
  }

  /** Own low-poly car, front to -z. `signal(side)` lights the turn lamps: -1 left, 1 right, 0 off. */
  function car(color, sedan = false) {
    const g = new THREE.Group(), paint = M(color, {roughness: .38, metalness: .1}), glass = M(dark ? '#1E2733' : '#2E3D4E', {roughness: .15, metalness: .3});
    const slab = (pts, mat, bevel, size) => { const s = new THREE.Shape(); pts.forEach((p, i) => i ? s.lineTo(...p) : s.moveTo(...p)); s.closePath();
      const e = new THREE.ExtrudeGeometry(s, {depth: 1.52, bevelEnabled: true, bevelThickness: bevel, bevelSize: size, bevelSegments: 4, curveSegments: 6}); e.translate(0, 0, -.76); mesh(g, e, mat).rotation.y = -Math.PI / 2; };
    const body = sedan ? [[-2.25, .38], [-2.3, .72], [-2.05, .88], [-1, .98], [-.25, 1.42], [1, 1.44], [1.65, 1], [2.25, .95], [2.3, .4]]
      : [[-2.05, .38], [-2.12, .72], [-1.9, .88], [-1, 1], [-.3, 1.44], [1.45, 1.46], [1.98, 1.05], [2.05, .4]];
    const win = sedan ? [[-.95, 1], [-.28, 1.38], [.98, 1.4], [1.6, 1]] : [[-.95, 1.02], [-.32, 1.4], [1.42, 1.42], [1.93, 1.06]];
    slab(body, paint, .14, .1); slab(win, glass, .16, .115);
    const rounded = (w, h, d, r, mat, x, y, z) => mesh(g, new RoundedBoxGeometry(w, h, d, 2, r), mat, x, y, z);
    rounded(1.62, .08, win[2][0] - win[1][0] - .25, .04, paint, 0, (win[1][1] + win[2][1]) / 2 + .13, (win[1][0] + win[2][0]) / 2);
    mesh(g, new THREE.BoxGeometry(1.86, .42, .1), paint, 0, 1.2, .38);
    const front = body[0][0], rear = body[body.length - 1][0];
    for (const s of [-1, 1]) {
      rounded(.42, .16, .12, .05, M('#FFFBEA', {emissive: '#FFF1B8', emissiveIntensity: dark ? 2 : .25}), s * .62, .8, front - .02);
      rounded(.4, .14, .12, .05, M('#D83A3F', {emissive: '#E4474F', emissiveIntensity: dark ? 1.4 : .15}), s * .62, .85, rear + .04);
      rounded(.22, .13, .12, .04, paint, s * .98, 1.02, -.98);
      for (const z of sedan ? [-1.4, 1.45] : [-1.3, 1.3]) {
        mesh(g, new THREE.CylinderGeometry(.36, .36, .26, 20), M('#22262C'), s * .86, .37, z).rotation.z = Math.PI / 2;
        mesh(g, new THREE.CylinderGeometry(.22, .22, .28, 14), M('#C9CED6', {metalness: .4, roughness: .35}), s * .86, .37, z).rotation.z = Math.PI / 2;
      }
    }
    for (const z of [front - .05, rear + .06]) rounded(1.8, .2, .2, .08, M('#3A3F47'), 0, .45, z);
    mesh(g, new THREE.BoxGeometry(.5, .12, .03), M('#F4F4F0'), 0, .5, rear + .17);
    const out = bake(g); out.position.y = .32;
    const under = glow(2.9, 5.4, '#000000', dark ? .5 : .38); under.position.y = .02; out.add(under); // soft contact shadow
    if (dark && mode !== 'night') { const beam = glow(3, 7, '#FFF1C8', .3); beam.position.set(0, .03, front - 3); out.add(beam); }
    const lamps = {}; for (const s of [-1, 1]) { const l = new THREE.Group(); for (const z of [-2.1, 2.12]) mesh(l, new RoundedBoxGeometry(.3, .2, .2, 2, .05), new THREE.MeshBasicMaterial({color: '#FF9F1C'}), s * .86, .84, z); l.visible = false; out.add(l); lamps[s] = l; }
    out.signal = side => { lamps[-1].visible = side === -1 || side === 2; lamps[1].visible = side === 1 || side === 2; };
    const stop = new THREE.Group(); for (const s of [-1, 1]) mesh(stop, new RoundedBoxGeometry(.44, .18, .14, 2, .05), new THREE.MeshBasicMaterial({color: '#FF2B2B'}), s * .62, .85, rear + .06);
    const red = glow(3, 2.4, '#FF3A30', .6); red.position.set(0, .04, rear + 1.1); stop.add(red); stop.visible = false; out.add(stop); out.brake = on => { stop.visible = !!on; };
    out.front = -front; out.rear = rear; return place(out);
  }

  /** Adds `at(x, z, dx, dz)` (position and direction on the ground) to a model and puts it on the scene. */
  function place(o) { o.at = (x, z, dx = 1, dz = 0) => { o.position.x = x; o.position.z = z; o.rotation.y = heading(dx, dz); return o; }; scene.add(o); return o; }
  const lampPair = (g, z, y, w, color, k) => { for (const s of [-1, 1]) mesh(g, new RoundedBoxGeometry(.32, .2, .12, 2, .05), M(color, {emissive: color, emissiveIntensity: k}), s * w, y, z); };

  function truck(cab = '#7BBF8E') {
    const g = new THREE.Group(), b = (w, h, d, c, y, z) => mesh(g, new RoundedBoxGeometry(w, h, d, 2, .1), M(c), 0, y, z);
    b(2.3, 2.3, 2, cab, 1.6, -2.6); b(2.4, 2.7, 4.8, dark ? '#B9BDC4' : '#EFEAE0', 1.95, 1.1); b(2, .35, 7, '#2A2E34', .55, 0); mesh(g, new THREE.BoxGeometry(2.05, .8, .08), M('#2E3D4E', {roughness: .2}), 0, 2.05, -3.6);
    for (const z of [-2.5, 1.9, 2.9]) for (const s of [-1, 1]) mesh(g, new THREE.CylinderGeometry(.48, .48, .36, 18), M('#22262C'), s, .48, z).rotation.z = Math.PI / 2;
    lampPair(g, -3.62, .9, .8, '#FFF1B8', 1.2); lampPair(g, 3.52, .75, .8, '#E4474F', .6);
    const out = bake(g); out.position.y = .32; const u = glow(3.4, 8.6, '#000000', .4); u.position.y = .02; out.add(u); const beam = glow(3, 6, '#FFF1C8', .45); beam.position.set(0, .03, -6.2); out.add(beam); return place(out);
  }
  const SKIN = '#E8C3A3';
  function rider(g, shirt, y, z) {
    mesh(g, new THREE.CapsuleGeometry(.2, .5, 4, 10), M(shirt), 0, y + .35, z).rotation.x = -.35; mesh(g, new THREE.SphereGeometry(.19, 14, 10), M('#F4F4F6'), 0, y + .92, z - .24);
    for (const s of [-1, 1]) { mesh(g, new THREE.CapsuleGeometry(.07, .5, 4, 8), M(shirt), s * .24, y + .42, z - .38).rotation.x = 1.1; mesh(g, new THREE.CapsuleGeometry(.09, .6, 4, 8), M('#3E4A5C'), s * .17, y - .1, z - .12).rotation.x = .7; }
  }
  function wheels(g, R, w, zs) { for (const z of zs) { mesh(g, new THREE.TorusGeometry(R, w, 8, 22), M('#22262C'), 0, R + w, z).rotation.y = Math.PI / 2; mesh(g, new THREE.CylinderGeometry(R * .3, R * .3, .1, 10), M('#C9CED6'), 0, R + w, z).rotation.z = Math.PI / 2; } }
  function moto(color = '#C95F6B') {
    const g = new THREE.Group(); wheels(g, .27, .08, [-.75, .75]); mesh(g, new RoundedBoxGeometry(.34, .36, 1.1, 2, .12), M(color, {roughness: .4}), 0, .78, -.1); mesh(g, new RoundedBoxGeometry(.28, .14, .8, 2, .06), M('#2A2E34'), 0, .92, .5);
    mesh(g, new THREE.CylinderGeometry(.03, .03, .8, 6), M('#8A919A'), 0, 1.12, -.6).rotation.z = Math.PI / 2; mesh(g, new THREE.CylinderGeometry(.04, .04, .8, 6), M('#8A919A'), 0, .72, -.68).rotation.x = -.35;
    mesh(g, new THREE.SphereGeometry(.12, 10, 8), M('#FFFBEA', {emissive: '#FFF1B8', emissiveIntensity: 1}), 0, .98, -.76); rider(g, '#4E7FA8', .92, .15);
    const out = bake(g); out.position.y = .33; return place(out);
  }
  function bike(shirt = '#5FA88F') {
    const g = new THREE.Group(); wheels(g, .31, .035, [-.52, .52]); const t = (l, x, y, z, r) => { mesh(g, new THREE.CylinderGeometry(.025, .025, l, 6), M('#C95F6B'), x, y, z).rotation.x = r; };
    t(.75, 0, .72, .02, 1.45); t(.7, 0, .55, .2, .3); t(.65, 0, .55, -.42, -.3); mesh(g, new THREE.CylinderGeometry(.02, .02, .5, 6), M('#2A2E34'), 0, .98, -.42).rotation.z = Math.PI / 2; rider(g, shirt, .92, .2);
    const out = bake(g); out.position.y = .33; return place(out);
  }
  /** `walk(phase)` swings the legs. */
  function person(shirt = '#E8835B', s = 1) {
    const g = new THREE.Group(); mesh(g, new THREE.CapsuleGeometry(.2, .42, 4, 10), M(shirt), 0, 1.2, 0); mesh(g, new THREE.SphereGeometry(.15, 14, 10), M(SKIN), 0, 1.76, 0); mesh(g, new THREE.SphereGeometry(.165, 14, 8, 0, 7, 0, 1.6), M('#4A3326'), 0, 1.79, .02);
    const out = bake(g), legs = [-1, 1].map(q => { const l = new THREE.Group(); l.position.set(q * .1, .9, 0); const m = mesh(l, new THREE.CapsuleGeometry(.085, .66, 4, 8), M('#3E4A5C'), 0, -.42, 0); m.castShadow = true; out.add(l); return l; });
    const arms = [-1, 1].map(q => { const l = new THREE.Group(); l.position.set(q * .27, 1.45, 0); const m = mesh(l, new THREE.CapsuleGeometry(.055, .5, 4, 8), M(shirt), 0, -.28, 0); m.castShadow = true; out.add(l); return l; });
    out.walk = p => { legs.forEach((l, i) => { l.rotation.x = Math.sin(p + i * Math.PI) * .5; }); arms.forEach((l, i) => { l.rotation.x = -Math.sin(p + i * Math.PI) * .45; }); };
    out.scale.setScalar(s * 1.1); out.position.y = .33; return place(out);
  }
  /** Any simple solid: list of [w, h, d, colour, x, y, z]. */
  function solid(parts, radius = .04) { const g = new THREE.Group(); for (const [w, h, d, c, x, y, z] of parts) mesh(g, new RoundedBoxGeometry(w, h, d, 2, Math.min(radius, w / 2.1, h / 2.1, d / 2.1)), M(c), x, y, z); return place(bake(g)); }
  /** Coloured rectangle on the road: set(x0, x1, z0, z1, alpha). */
  function area(color = '#F0A63C', y = .346) {
    const m = new THREE.Mesh(new THREE.PlaneGeometry(1, 1), new THREE.MeshBasicMaterial({color, transparent: true, opacity: 0, depthWrite: false, side: THREE.DoubleSide})); m.rotation.x = -Math.PI / 2; m.position.y = y; scene.add(m);
    return {mat: m.material, set(x0, x1, z0, z1, a = 1) { m.visible = a > .01 && x1 - x0 > .02; m.scale.set(x1 - x0, z1 - z0, 1); m.position.x = (x0 + x1) / 2; m.position.z = (z0 + z1) / 2; m.material.opacity = a * .62; }};
  }
  /** Flat sector attached to a car, forward by default; `len(l)` changes its reach. */
  function fan(parent, color, angle, z = -2, turn = 0, x = 0) {
    const g = new THREE.CircleGeometry(1, 24, Math.PI / 2 - angle / 2, angle), n = g.attributes.position.count, c = new Float32Array(n * 4); for (let i = 0; i < n; i++) c.set([1, 1, 1, i ? .12 : .95], i * 4); g.setAttribute('color', new THREE.BufferAttribute(c, 4));
    const m = new THREE.Mesh(g, new THREE.MeshBasicMaterial({color, transparent: true, vertexColors: true, depthWrite: false, side: THREE.DoubleSide})), h = new THREE.Group(); m.rotation.x = -Math.PI / 2; h.add(m); h.position.set(x, .05, z); h.rotation.y = turn; parent.add(h);
    return {mat: m.material, len(l, a = 1) { h.visible = l > .05 && a > .01; m.scale.setScalar(Math.max(.01, l)); m.material.opacity = a; }};
  }
  /** Bright ball, e.g. a lamp or a counter; `on(a)`. */
  function ball(color, r = .2, parent = scene) { const m = new THREE.Mesh(new THREE.SphereGeometry(r, 16, 12), new THREE.MeshBasicMaterial({color, transparent: true})); parent.add(m); m.on = a => { m.visible = a > .01; m.material.opacity = a; }; return m; }
  function glare(parent, size, color = '#FFF6DC') { const t = glow(1, 1, color, 1).material.map, m = new THREE.Sprite(new THREE.SpriteMaterial({map: t, transparent: true, depthWrite: false, depthTest: false, blending: THREE.AdditiveBlending})); m.scale.setScalar(size); parent.add(m); return m; }

  /** Highlighted lane. */
  function zone(z, w, color = '#F0B45A') {
    const m = new THREE.Mesh(new THREE.PlaneGeometry(300, w), new THREE.MeshBasicMaterial({color, transparent: true, opacity: 0, depthWrite: false})); m.rotation.x = -Math.PI / 2; m.position.set(0, .345, z); scene.add(m);
    return {show: a => { m.visible = a > .01; m.material.opacity = a * T.zone; }};
  }

  /** Arrow on the road along a changing path; its buffers are allocated once. */
  function path(color = '#22B36A', w = .42, edged = true, max = 160) {
    const layer = (col, y, order) => { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(max * 18 + 9), 3).setUsage(THREE.DynamicDrawUsage));
      const m = new THREE.Mesh(g, new THREE.MeshBasicMaterial({color: col, transparent: true, side: THREE.DoubleSide, depthWrite: false})); m.position.y = y; m.renderOrder = order; m.frustumCulled = false; scene.add(m); return m; };
    const edge = layer('#ffffff', .37, 1), core = layer(color, .38, 2);
    return {show(P, alpha) {
      const on = alpha > .01 && P.length > 2; core.visible = on; edge.visible = on && edged; if (!on) return;
      const cum = [0]; for (let i = 1; i < P.length; i++) cum.push(cum[i - 1] + Math.hypot(P[i][0] - P[i - 1][0], P[i][1] - P[i - 1][1]));
      const total = cum[cum.length - 1], cut = Math.max(0, total - w * 2.2); let j = P.length - 1; while (j > 0 && cum[j] > cut) j--;
      const side = i => { const a = P[Math.max(0, i - 1)], b = P[Math.min(P.length - 1, i + 1)], l = Math.hypot(b[0] - a[0], b[1] - a[1]) || 1; return [-(b[1] - a[1]) / l, (b[0] - a[0]) / l]; };
      for (const [m, extra] of [[edge, .18], [core, 0]]) {
        const h = w / 2 + extra, at = m.geometry.attributes.position, A = at.array; let n = 0; const put = (x, z) => { A[n++] = x; A[n++] = 0; A[n++] = z; };
        for (let i = 0; i < Math.min(j, max); i++) { const a = P[i], b = P[i + 1], p = side(i), q = side(i + 1);
          put(a[0] + p[0] * h, a[1] + p[1] * h); put(a[0] - p[0] * h, a[1] - p[1] * h); put(b[0] + q[0] * h, b[1] + q[1] * h);
          put(b[0] + q[0] * h, b[1] + q[1] * h); put(a[0] - p[0] * h, a[1] - p[1] * h); put(b[0] - q[0] * h, b[1] - q[1] * h); }
        const a = P[j], e = P[P.length - 1], p = side(j), hw = w * 1.25 + extra * 1.5, l = Math.hypot(e[0] - a[0], e[1] - a[1]) || 1;
        put(a[0] + p[0] * hw, a[1] + p[1] * hw); put(a[0] - p[0] * hw, a[1] - p[1] * hw); put(e[0] + (e[0] - a[0]) / l * extra * 2, e[1] + (e[1] - a[1]) / l * extra * 2);
        m.geometry.setDrawRange(0, n / 3); at.needsUpdate = true; m.material.opacity = alpha;
      }
    }};
  }
  /** Loose trees: [x, z, size]. */
  const trees = L => { const g = new THREE.Group(); L.forEach(([x, z, s], i) => tree(g, x, z, s, i)); const b = bake(g); scene.add(b); return b; };
  return {trees, T, dark, scene, sun, road, cross, zebra, car, truck, moto, bike, person, solid, area, fan, ball, glare, zone, path, mesh, M, THREE};
}
