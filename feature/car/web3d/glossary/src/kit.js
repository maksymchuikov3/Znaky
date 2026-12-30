import * as THREE from 'three';
import {RoundedBoxGeometry} from 'three/addons/geometries/RoundedBoxGeometry.js';
import {mergeGeometries} from 'three/addons/utils/BufferGeometryUtils.js';

const THEMES = {
  light: {sky: '#E9EEF2', grass: '#B5D3A0', road: '#8C939D', curb: '#F1F2F3', paint: '#FFFFFF', hemi: ['#ffffff', '#b9c7a8', 1.5], sun: ['#fff3e0', 2.4],
    leaf: ['#7FB66A', '#8DC277', '#74AC62'], trunk: '#8B6A4E', blue: '#7C99E6', zone: .55},
  dark: {sky: '#262E39', grass: '#58705A', road: '#565A61', curb: '#6A717A', paint: '#D5DAE0', hemi: ['#E4E4E8', '#565c54', 2.5], sun: ['#EDEAEE', 2.1],
    leaf: ['#527F58', '#5E8F62', '#48744D'], trunk: '#5A4838', blue: '#8099DC', zone: .5},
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

export function kit(dark) {
  const T = THEMES[dark ? 'dark' : 'light'], scene = new THREE.Scene(); scene.background = new THREE.Color(T.sky);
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

  /** Straight two-lane road along x; the scenery repeats every 18 m, so shifting it by 18 m is invisible. */
  function road() {
    const g = new THREE.Group(), box = (w, h, d, c, y, z, x = 0) => mesh(g, new THREE.BoxGeometry(w, h, d), M(c), x, y, z);
    const flat = new THREE.Group(); const f = (w, h, d, c, y, z, x = 0) => mesh(flat, new THREE.BoxGeometry(w, h, d), M(c), x, y, z);
    f(300, .2, 200, T.grass, .1, 0); f(300, .3, .3, T.curb, .17, -4.05); f(300, .3, .3, T.curb, .17, 4.05); f(300, .3, 7.8, T.road, .17, 0);
    for (const s of [-1, 1]) f(300, .02, .14, T.paint, .33, s * 3.4);
    for (let x = -90; x < 90; x += 6) f(3, .02, .16, T.paint, .33, 0, x);
    for (let k = -3; k < 5; k++) { const x = k * 18; tree(g, x, -8.2, 1.05, 0); tree(g, x + 9, -10.4, 1.25, 1); tree(g, x + 4.5, 9.5, .8, 2); bush(g, x + 13, -6.6, 2); bush(g, x + 2, 7.4, 2); }
    const all = new THREE.Group(); all.add(bake(flat, false), bake(g)); scene.add(all); return all;
  }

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
    if (dark) { const beam = glow(3, 7, '#FFF1C8', .3); beam.position.set(0, .03, front - 3); out.add(beam); }
    const lamps = {}; for (const s of [-1, 1]) { const l = new THREE.Group(); for (const z of [-2.1, 2.12]) mesh(l, new RoundedBoxGeometry(.3, .2, .2, 2, .05), new THREE.MeshBasicMaterial({color: '#FF9F1C'}), s * .86, .84, z); l.visible = false; out.add(l); lamps[s] = l; }
    out.signal = side => { lamps[-1].visible = side === -1; lamps[1].visible = side === 1; };
    scene.add(out); return out;
  }

  /** Highlighted lane. */
  function zone(z, w, color = '#F0B45A') {
    const m = new THREE.Mesh(new THREE.PlaneGeometry(300, w), new THREE.MeshBasicMaterial({color, transparent: true, opacity: 0, depthWrite: false})); m.rotation.x = -Math.PI / 2; m.position.set(0, .345, z); scene.add(m);
    return {show: a => { m.visible = a > .01; m.material.opacity = a * T.zone; }};
  }

  /** Arrow on the road along a changing path; its buffers are allocated once. */
  function path(color = '#22B36A', w = .42, max = 160) {
    const layer = (col, y, order) => { const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(new Float32Array(max * 18 + 9), 3).setUsage(THREE.DynamicDrawUsage));
      const m = new THREE.Mesh(g, new THREE.MeshBasicMaterial({color: col, transparent: true, side: THREE.DoubleSide, depthWrite: false})); m.position.y = y; m.renderOrder = order; m.frustumCulled = false; scene.add(m); return m; };
    const edge = layer('#ffffff', .37, 1), core = layer(color, .38, 2);
    return {show(P, alpha) {
      const on = alpha > .01 && P.length > 2; edge.visible = core.visible = on; if (!on) return;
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
  return {T, scene, sun, road, car, zone, path};
}
