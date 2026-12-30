import * as THREE from 'three';
import {RoundedBoxGeometry} from 'three/addons/geometries/RoundedBoxGeometry.js';
import {RoomEnvironment} from 'three/addons/environments/RoomEnvironment.js';
import {mergeGeometries} from 'three/addons/utils/BufferGeometryUtils.js';

// Studio for mechanisms: soft backdrop, metal with reflections, one accent colour per picture.
const LOOK = {
  light: {top: '#F3F6FB', low: '#DDE5F0', steel: '#AEB8C6', alu: '#D3DAE3', cast: '#93A0B2', dark: '#596271', cut: '#EBA98D', accent: '#EE8557', blue: '#5F8BE0', green: '#3FAF86', oil: '#E5A93C', red: '#E05A52', shade: .2, env: .75, hemi: 1.1, sun: 1.9},
  dark: {top: '#384252', low: '#232A35', steel: '#AEB6C2', alu: '#B8C0CB', cast: '#8791A0', dark: '#687284', cut: '#D79C82', accent: '#F0905F', blue: '#7BA2F0', green: '#55C49A', oil: '#E8B04A', red: '#EC6A60', shade: .42, env: .5, hemi: .7, sun: 1.7},
};
export const TAU = Math.PI * 2, clamp = (x, a = 0, b = 1) => Math.min(b, Math.max(a, x));

export function bench(mode, renderer) {
  const dark = mode !== 'light', T = {...LOOK[dark ? 'dark' : 'light']}; T.grass = T.low;
  const scene = new THREE.Scene();
  { const c = document.createElement('canvas'); c.width = 4; c.height = 128; const g = c.getContext('2d'), l = g.createLinearGradient(0, 0, 0, 128); l.addColorStop(0, T.top); l.addColorStop(1, T.low); g.fillStyle = l; g.fillRect(0, 0, 4, 128); const t = new THREE.CanvasTexture(c); t.colorSpace = THREE.SRGBColorSpace; scene.background = t; }
  const pm = new THREE.PMREMGenerator(renderer); scene.environment = pm.fromScene(new RoomEnvironment(renderer), .04).texture; pm.dispose();
  scene.add(new THREE.HemisphereLight('#ffffff', dark ? '#5a6270' : '#c9d2de', T.hemi));
  const sun = new THREE.DirectionalLight('#fff4e6', T.sun); sun.position.set(-5, 10, 9); sun.castShadow = true; sun.shadow.mapSize.set(1536, 1536); Object.assign(sun.shadow.camera, {left: -9, right: 9, top: 9, bottom: -9, near: 1, far: 30}); sun.shadow.bias = -.0006; sun.shadow.normalBias = .03; sun.shadow.radius = 5; scene.add(sun);

  const mats = new Map();
  const M = (color, o = {}) => { const k = color + JSON.stringify(o); if (!mats.has(k)) mats.set(k, new THREE.MeshStandardMaterial({color, roughness: .5, metalness: .1, envMapIntensity: T.env, ...o})); return mats.get(k); };
  const metal = (c, r = .34) => M(c, {metalness: .72, roughness: r}), steel = metal(T.steel), alu = metal(T.alu, .5), cast = M(T.cast, {metalness: .35, roughness: .62}), black = M(T.dark, {metalness: .3, roughness: .55}), rubber = M(dark ? '#3B424E' : '#363B44', {roughness: .88}), accent = M(T.accent, {metalness: .25, roughness: .38}), cutFace = M(T.cut, {roughness: .8, metalness: 0});
  const glass = (color, opacity = .2, side = THREE.FrontSide) => new THREE.MeshStandardMaterial({color, transparent: true, opacity, roughness: .15, metalness: 0, depthWrite: false, side, envMapIntensity: T.env});
  const lit = (color, opacity = 1) => new THREE.MeshBasicMaterial({color, transparent: true, opacity, depthWrite: false, toneMapped: false});
  const add = (geo, mat, x = 0, y = 0, z = 0, parent = scene) => { const m = new THREE.Mesh(geo, mat); m.position.set(x, y, z); const t = Array.isArray(mat) ? mat[0] : mat; m.castShadow = m.receiveShadow = !t.transparent; parent.add(m); return m; };
  const group = (parent = scene, x = 0, y = 0, z = 0) => { const g = new THREE.Group(); g.position.set(x, y, z); parent.add(g); return g; };
  const box = (w, h, d, mat, x, y, z, parent, r = .06) => add(new RoundedBoxGeometry(w, h, d, 3, Math.min(r, w / 2.1, h / 2.1, d / 2.1)), mat, x, y, z, parent);
  /** Cylinder along `axis`. */
  const rod = (r, l, mat, x = 0, y = 0, z = 0, parent, axis = 'y', r2 = r, seg = 40) => { const m = add(new THREE.CylinderGeometry(r2, r, l, seg), mat, x, y, z, parent); if (axis === 'x') m.rotation.z = -Math.PI / 2; if (axis === 'z') m.rotation.x = Math.PI / 2; return m; };
  /** Ring with a rectangular section and bevelled edges, along `axis`. */
  function ring(ri, ro, l, mat, x = 0, y = 0, z = 0, parent, axis = 'z', b = .03, seg = 64) {
    const h = l / 2, p = [[ri, -h + b], [ri + b, -h], [ro - b, -h], [ro, -h + b], [ro, h - b], [ro - b, h], [ri + b, h], [ri, h - b], [ri, -h + b]].map(a => new THREE.Vector2(...a));
    const m = add(new THREE.LatheGeometry(p, seg), mat, x, y, z, parent); m.material.side = THREE.FrontSide; if (axis === 'z') m.rotation.x = Math.PI / 2; if (axis === 'x') m.rotation.z = -Math.PI / 2; return m;
  }
  const shape = P => { const s = new THREE.Shape(); P.forEach((p, i) => i ? s.lineTo(...p) : s.moveTo(...p)); s.closePath(); return s; };
  /** Flat outline with thickness `d` (its front face at z = 0 → goes back); caps may have another material. */
  function plate(P, d, mat, x = 0, y = 0, z = 0, parent, bevel = .03, caps = mat, holes = []) {
    const s = P instanceof THREE.Shape ? P : shape(P); for (const [hx, hy, hr] of holes) { const h = new THREE.Path(); h.absarc(hx, hy, hr, 0, TAU, true); s.holes.push(h); }
    const g = new THREE.ExtrudeGeometry(s, {depth: d - bevel * 2, bevelEnabled: bevel > 0, bevelThickness: bevel, bevelSize: bevel, bevelOffset: -bevel, bevelSegments: 2, curveSegments: 28}); g.translate(0, 0, -d + bevel);
    return add(g, caps === mat ? mat : [caps, mat], x, y, z, parent);
  }
  /** Spur gear in the xy plane, centred on z. `m` is the module: pitch radius = m * teeth / 2; `taper` < 1 makes a bevel gear. */
  function gear(teeth, m, width, mat, {bore = .18, web = true, taper = 1, inner = false, rim = .35} = {}) {
    const r = m * teeth / 2, a = TAU / teeth, s = new THREE.Shape(), at = (rr, q) => [rr * Math.cos(q), rr * Math.sin(q)], g = new THREE.Group();
    const root = inner ? r + 1.2 * m : r - 1.2 * m, tip = inner ? r - .95 * m : r + .95 * m, w = [[root, -.36], [r, -.245], [tip, -.13], [tip, .13], [r, .245], [root, .36]];
    const outline = inner ? new THREE.Path() : s; let first = true; for (let i = 0; i < teeth; i++) for (const [rr, f] of w) { const p = at(rr, a * (i + f)); first ? outline.moveTo(...p) : outline.lineTo(...p); first = false; } outline.closePath();
    if (inner) { s.absarc(0, 0, root + rim, 0, TAU); s.holes.push(outline); } else { const h = new THREE.Path(); h.absarc(0, 0, web && r > .75 ? r * .74 : bore, 0, TAU, true); s.holes.push(h); }
    const e = new THREE.ExtrudeGeometry(s, {depth: width - .06, bevelEnabled: true, bevelThickness: .03, bevelSize: .025, bevelOffset: -.025, bevelSegments: 2, curveSegments: 36}); e.translate(0, 0, -width / 2 + .03);
    if (taper !== 1) { const p = e.attributes.position; for (let i = 0; i < p.count; i++) { const f = 1 + (taper - 1) * (p.getZ(i) / width + .5); p.setXY(i, p.getX(i) * f, p.getY(i) * f); } e.computeVertexNormals(); }
    add(e, mat, 0, 0, 0, g);
    if (!inner && web && r > .75) { ring(bore, r * .76, width * .42, mat, 0, 0, 0, g); ring(bore, bore + .16, width * 1.02, mat, 0, 0, 0, g); }
    g.teeth = teeth; g.r = r; return g;
  }
  /** Angle of a gear that meshes with one of `za` teeth turned by `a`; `dir` is the direction from the first centre to the second. */
  const mate = (a, za, zb, dir, inner = false) => { const p = (dir - a) * za / TAU; return inner ? dir - (p - .5) * TAU / zb : dir + Math.PI - (.5 - p) * TAU / zb; };
  const curve3 = P => new THREE.CatmullRomCurve3(P.map(p => new THREE.Vector3(...p)), false, 'centripetal');
  const tube = (P, r, mat, parent, seg = 60) => add(new THREE.TubeGeometry(curve3(P), seg, r, 16), mat, 0, 0, 0, parent);
  /** Coil along y from 0 to 1 (set scale.y to its length). */
  function spring(r, wire, turns, len, mat, parent) {
    const seg = turns * 18, P = i => { const u = i / seg, a = u * turns * TAU; return [Math.cos(a) * r, u, Math.sin(a) * r]; }, N = 8, pos = new Float32Array((seg + 1) * N * 3), nor = new Float32Array(pos.length), idx = [];
    for (let i = 0; i < seg; i++) for (let j = 0; j < N; j++) { const a = i * N + j, b = i * N + (j + 1) % N; idx.push(a, b, a + N, b, b + N, a + N); }
    const g = new THREE.BufferGeometry(); g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.BufferAttribute(nor, 3)); g.setIndex(idx); const m = add(g, mat, 0, 0, 0, parent); m.frustumCulled = false; let was = 0;
    m.len = l => { if (Math.abs(l - was) < 1e-4) return; was = l; for (let i = 0; i <= seg; i++) { const [x, u, z] = P(i), c = x / r, s = z / r; for (let j = 0; j < N; j++) { const q = j / N * TAU, h = Math.cos(q), v = Math.sin(q), k = (i * N + j) * 3; nor[k] = c * h; nor[k + 1] = v; nor[k + 2] = s * h; pos[k] = x + c * h * wire; pos[k + 1] = u * l + v * wire; pos[k + 2] = z + s * h * wire; } } g.attributes.position.needsUpdate = g.attributes.normal.needsUpdate = true; };
    m.len(len); return m;
  }
  /** Beads running along a path: `set(phase, alpha)`, phase 0…1 moves them by one gap. */
  function flow(P, n, color, r = .07, parent = scene) {
    const c = curve3(P), m = new THREE.InstancedMesh(new THREE.SphereGeometry(r, 12, 8), lit(color), n), q = new THREE.Object3D(); m.frustumCulled = false; m.renderOrder = 3; parent.add(m);
    return {mesh: m, mat: m.material, set(u, a = 1) { m.visible = a > .01; if (!m.visible) return; m.material.opacity = a; for (let i = 0; i < n; i++) { const s = (((i + u) / n) % 1 + 1) % 1; q.position.copy(c.getPointAt(s)); q.scale.setScalar(Math.min(1, s * 7, (1 - s) * 7) + .001); q.updateMatrix(); m.setMatrixAt(i, q.matrix); } m.instanceMatrix.needsUpdate = true; }};
  }
  /** Flat turning arrow around z: radius r, from angle a over `sweep`. */
  function turnArrow(r, a, sweep, color = T.accent, w = .055, parent = scene) {
    const g = new THREE.Group(), mat = lit(color); parent.add(g); const t = new THREE.Mesh(new THREE.TorusGeometry(r, w, 8, 40, Math.abs(sweep)), mat); t.rotation.z = sweep > 0 ? a : a + sweep; g.add(t);
    const e = a + sweep, c = new THREE.Mesh(new THREE.ConeGeometry(w * 3, w * 7, 16), mat); c.position.set(r * Math.cos(e), r * Math.sin(e), 0); c.rotation.z = e + (sweep > 0 ? 0 : Math.PI); g.add(c); g.on = v => { g.visible = v > .01; mat.opacity = v; }; return g;
  }
  /** Straight arrow; `on(alpha)`. */
  function arrow(from, to, color = T.accent, w = .06, parent = scene) {
    const a = new THREE.Vector3(...from), b = new THREE.Vector3(...to), d = b.clone().sub(a), l = d.length(), g = new THREE.Group(), mat = lit(color), h = w * 6; const s = new THREE.Mesh(new THREE.CylinderGeometry(w, w, l - h, 12), mat); s.position.y = (l - h) / 2; const c = new THREE.Mesh(new THREE.ConeGeometry(w * 2.8, h, 18), mat); c.position.y = l - h / 2; g.add(s, c); g.position.copy(a); g.quaternion.setFromUnitVectors(new THREE.Vector3(0, 1, 0), d.normalize()); parent.add(g); g.on = v => { g.visible = v > .01; mat.opacity = v; }; return g;
  }
  /** Link between two moving points: `set([x, y, z], [x, y, z])`. */
  function bar(r, mat, parent = scene, ends = 0) {
    const g = group(parent), c = rod(r, 1, mat, 0, 0, 0, g), e = ends ? [0, 1].map(() => rod(ends, ends * 1.5, mat, 0, 0, 0, g, 'z', ends, 24)) : [], A = new THREE.Vector3(), B = new THREE.Vector3(), Y = new THREE.Vector3(0, 1, 0);
    g.set = (a, b) => { A.set(...a); B.set(...b); g.position.copy(A).add(B).multiplyScalar(.5); B.sub(A); const l = B.length(); g.quaternion.setFromUnitVectors(Y, B.multiplyScalar(1 / l)); c.scale.y = l; e.forEach((m, i) => { m.position.y = (i - .5) * l; }); return l; }; return g;
  }
  /** Tube along y, its near half cut away; the cut is shown in the section colour. */
  function halfTube(ri, ro, l, mat, y = 0, parent = scene, face = cutFace) { const g = group(parent, 0, y), P = [[ri, -l / 2], [ro, -l / 2], [ro, l / 2], [ri, l / 2], [ri, -l / 2]].map(p => new THREE.Vector2(...p)), m = mat.clone(); m.side = THREE.DoubleSide; add(new THREE.LatheGeometry(P, 40, Math.PI / 2, Math.PI), m, 0, 0, 0, g); for (const s of [-1, 1]) add(new THREE.BoxGeometry(ro - ri, l, .012), face, s * (ri + ro) / 2, 0, .004, g); return g; }
  function floor(y = 0) { const m = new THREE.Mesh(new THREE.PlaneGeometry(60, 60), new THREE.ShadowMaterial({opacity: T.shade})); m.rotation.x = -Math.PI / 2; m.position.y = y; m.receiveShadow = true; scene.add(m); return m; }
  /** One mesh per material; for parts that never move inside `g`. */
  function bake(g) {
    g.updateMatrixWorld(true); const by = new Map(), inv = g.matrixWorld.clone().invert(), keep = [];
    g.traverse(o => { if (!o.isMesh) return; if (Array.isArray(o.material) || o.material.transparent || o.isInstancedMesh) { keep.push(o); return; } const q = o.geometry.index ? o.geometry.toNonIndexed() : o.geometry.clone(); for (const a of Object.keys(q.attributes)) if (a !== 'position' && a !== 'normal') q.deleteAttribute(a); q.clearGroups(); q.applyMatrix4(inv.clone().multiply(o.matrixWorld)); by.has(o.material) ? by.get(o.material).push(q) : by.set(o.material, [q]); });
    const rest = keep.map(o => { const c = o.clone(); c.matrix.copy(inv.clone().multiply(o.matrixWorld)); c.matrix.decompose(c.position, c.quaternion, c.scale); return c; }); g.clear(); for (const [m, L] of by) add(mergeGeometries(L), m, 0, 0, 0, g); rest.forEach(c => g.add(c)); return g;
  }
  return {T, dark, THREE, scene, sun, M, metal, steel, alu, cast, black, rubber, accent, cutFace, glass, lit, add, group, box, rod, ring, plate, shape, gear, mate, tube, curve3, spring, flow, turnArrow, arrow, floor, bake, bar, halfTube};
}
