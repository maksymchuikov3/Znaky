// Engine: one cylinder cut open, a four-cylinder crank train, a boxer engine. Crank axis = z, cylinder = y.
import {TAU, clamp} from './bench.js';
import {smooth} from './kit.js';
const PI = Math.PI, R = .85, L = 2.75, PIN = .42, DECK = 4.32, ROOF = 4.62;
const pinY = a => R * Math.cos(a) + Math.sqrt(L * L - R * R * Math.sin(a) ** 2), bump = (a, b, x) => x > a && x < b ? Math.sin((x - a) / (b - a) * PI) ** 2 : 0;
const mix = (k, a, b, t) => new k.THREE.Color(a).lerp(new k.THREE.Color(b), clamp(t));

function piston(k, mat, parent) {
  const g = k.group(parent), V = k.THREE.Vector2, h = [[0, .4], [.9, .4], [.97, .36], [.97, .27], [.92, .27], [.92, .21], [.97, .21], [.97, .13], [.92, .13], [.92, .07], [.97, .07], [.97, -.6], [.9, -.62], [.84, -.6], [.84, .1], [0, .16]].map(p => new V(...p));
  const m = k.add(new k.THREE.LatheGeometry(h, 48), mat, 0, 0, 0, g); m.material.side = k.THREE.DoubleSide; k.rod(.2, 1.5, k.steel, 0, 0, 0, g, 'z'); return g;
}
function conrod(k, mat, parent) {
  const g = k.group(parent), s = new k.THREE.Shape(); s.moveTo(-.2, .3); s.lineTo(-.13, L - .24); s.lineTo(.13, L - .24); s.lineTo(.2, .3); s.closePath();
  k.plate(s, .2, mat, 0, 0, .1, g, .03); k.plate([[-.09, .5], [-.05, L - .45], [.05, L - .45], [.09, .5]], .26, mat, 0, 0, .13, g, .03); k.ring(.24, .42, .34, mat, 0, 0, 0, g); k.ring(.17, .3, .34, mat, 0, L, 0, g); for (const x of [-.4, .4]) k.box(.14, .34, .24, mat, x, 0, 0, g); return k.bake(g);
}
function web(k, mat, z, w, parent) {
  const s = new k.THREE.Shape(); s.absarc(0, 0, 1.12, PI * 1.12, PI * 1.88); s.lineTo(.36, R + .05); s.absarc(0, R, .37, 0, PI); s.closePath(); return k.plate(s, w, mat, 0, 0, z, parent, .04);
}
function cam(k, mat, parent, w = .34) { const s = new k.THREE.Shape(); s.absarc(0, 0, .3, PI * .1, PI * .9, true); s.quadraticCurveTo(-.2, .62, 0, .62); s.quadraticCurveTo(.2, .62, .3 * Math.cos(PI * .1), .3 * Math.sin(PI * .1)); return k.plate(s, w, mat, 0, 0, w / 2, parent, .03); }

/** Cutaway cylinder. `focus` paints one part in the accent colour; `cycle(a)` puts it at crank angle a of 0…4π (0 = start of intake). */
function cylinder(k, focus, {diesel = false, gas = true, head = true, gauge = false, port = false} = {}) {
  const m = (n, d) => focus === n ? k.accent : d, root = k.group(), body = k.group(root), {THREE} = k;
  // block: walls, coolant between them, liner, crankcase
  for (const s of [-1, 1]) {
    const f = P => { const q = P.map(([x, y]) => [x * s, y]); return s < 0 ? q.reverse() : q; };
    k.plate(f([[1.75, 1.5], [2.1, 1.5], [2.1, DECK], [1.22, DECK], [1.22, DECK - .22], [1.75, DECK - .22]]), 1.7, k.alu, 0, 0, 0, body, 0, k.cutFace);
    k.plate(f([[1.22, 1.2], [1.75, 1.5], [2.1, 1.5], [2.35, .9], [2.35, -1.3], [2.1, -1.3], [2.1, .8], [1.85, 1.1]]), 1.7, k.alu, 0, 0, 0, body, 0, k.cutFace);
    k.plate(f([[1.02, 1.2], [1.22, 1.2], [1.22, DECK], [1.02, DECK]]), .16, m('liner', k.steel), 0, 0, 0, body, 0, focus === 'liner' ? k.accent : k.cutFace);
    const w = k.add(new THREE.BoxGeometry(.53, DECK - 1.85, 1.5), k.glass(k.T.blue, .42), s * 1.485, (DECK + 1.4) / 2, -.78, body); w.renderOrder = 1;
  }
  const liner = k.add(new THREE.CylinderGeometry(1.02, 1.02, DECK - 1.2, 40, 1, true, PI / 2, PI), k.M(focus === 'liner' ? k.T.accent : k.T.steel, {metalness: .5, roughness: .4, side: THREE.DoubleSide, name: 'in'}), 0, (DECK + 1.2) / 2, 0, body); liner.castShadow = false;
  k.plate([[-2.35, -1.3], [2.35, -1.3], [1.9, -1.95], [-1.9, -1.95]], 1.7, k.cast, 0, 0, 0, body, 0, k.cast); k.box(4.2, 3.4, .12, k.cast, 0, -.4, -1.75, body);
  let parts = {};
  if (head) {
    const lo = [[1.02, DECK + .02], [2.1, DECK + .02], [2.1, 5.02], [1.35, 4.98], [.94, 4.88], [.85, ROOF], [1.02, ROOF - .02]];
    for (const s of [-1, 1]) k.plate(s > 0 ? lo : lo.map(([x, y]) => [-x, y]).reverse(), 1.6, k.alu, 0, 0, 0, body, 0, k.cutFace);
    k.plate([[-2.1, 5.62], [-1.25, 5.58], [-.55, 5.5], [-.2, 5.2], [-.13, ROOF], [.13, ROOF], [.2, 5.2], [.55, 5.5], [1.25, 5.58], [2.1, 5.62], [2.1, 5.95], [-2.1, 5.95]], 1.6, k.alu, 0, 0, 0, body, 0, k.cutFace);
    k.box(1.75, .75, .08, k.M(k.T.blue, {roughness: .7}), -1.2, 5.2, -.75, body, .01); k.box(1.75, .75, .08, k.M(k.T.dark, {roughness: .7}), 1.2, 5.2, -.75, body, .01);
    parts.valves = [-1, 1].map(s => { const g = k.group(root, s * .5), v = m('valve', k.steel), V = THREE.Vector2; k.add(new THREE.LatheGeometry([[0, 0], [.4, 0], [.42, .05], [.3, .14], [.1, .34], [.055, .5], [.055, 2.02], [0, 2.02]].map(p => new V(...p)), 32), v, 0, ROOF - .05, 0, g); k.rod(.24, .09, k.steel, 0, ROOF + 1.86, 0, g); k.rod(.27, .16, k.steel, 0, ROOF + 1.99, 0, g); return g; });
    parts.springs = [-1, 1].map(s => { const q = k.spring(.2, .032, 5, .5, m('valve', k.black), root); q.position.set(s * .5, 5.96, 0); return q; });
    parts.cams = [-1, 1].map(s => { const g = k.group(root, s * .5, 7, 0); cam(k, m('cam', k.steel), g); k.rod(.17, 1.5, m('cam', k.steel), 0, 0, -.6, g, 'z'); return g; });
    if (diesel) { const g = k.group(root); k.rod(.13, 1.5, m('inj', k.black), 0, 5.5, .02, g); k.rod(.06, .3, k.steel, 0, 4.66, .02, g); k.rod(.2, .3, k.black, 0, 6.2, .02, g); }
    else if (!gauge) { const g = k.group(root); k.rod(.085, .5, m('spark', k.steel), 0, 4.82, .02, g); k.rod(.14, .22, m('spark', k.steel), 0, 5.2, .02, g); k.rod(.1, .95, k.M('#F4F1EA', {roughness: .3}), 0, 5.78, .02, g); k.rod(.05, .16, k.steel, 0, 6.32, .02, g); k.box(.03, .14, .05, k.steel, .07, 4.5, .02, g, .01); k.box(.1, .03, .05, k.steel, .03, 4.43, .02, g, .01); }
  }
  if (port) { const g = k.group(root, -1.55, 5.42, .06); g.rotation.z = -.62; g.rotation.order = 'ZXY'; g.scale.setScalar(1); k.rod(.1, .7, k.accent, -.0, .5, 0, g); k.rod(.055, .3, k.steel, 0, .08, 0, g); k.rod(.17, .55, k.accent, 0, 1.0, 0, g); k.ring(.1, .2, .1, k.black, 0, .68, 0, g, 'y'); k.box(.42, .24, .26, k.black, -.24, 1.1, 0, g); k.rod(.11, .3, k.steel, 0, 1.4, 0, g); }
  k.bake(body);
  const P = piston(k, m('piston', k.alu), root), C = conrod(k, m('rod', k.steel), root), K = k.group(root); web(k, m('crank', k.cast), -.24, .34, K); k.rod(.24, .7, m('crank', k.steel), 0, R, 0, K, 'z'); k.rod(.36, 1.6, m('crank', k.steel), 0, 0, -.95, K, 'z'); k.bake(K);
  const G = k.add(new THREE.CylinderGeometry(.99, .99, 1, 40), k.glass(k.T.blue, .5)), fire = k.add(new THREE.SphereGeometry(1, 24, 16), k.lit('#FFD27A')), core = k.add(new THREE.SphereGeometry(1, 20, 12), k.lit('#FFF6DC')); [G, fire, core].forEach(o => { root.add(o); o.renderOrder = 2; }); G.visible = gas;
  const inF = head && k.flow([[-3.2, 5.3, .1], [-1.7, 5.3, .1], [-.95, 5.2, .1], [-.62, 4.8, .1], [-.75, 4.3, .2], [-.4, 3.3, .3]], 11, k.T.blue, .075, root), out = head && k.flow([[.3, 3.4, .3], [.75, 4.3, .2], [.62, 4.8, .1], [.95, 5.2, .1], [1.7, 5.3, .1], [3.2, 5.3, .1]], 11, k.dark ? '#A9B0BB' : '#7D8694', .075, root);
  const spray = [0, 1, 2, 3, 4].map(i => { const a = (i - 2) * (port ? .16 : .42); if (port) { const b = .72 + a, l = .95 - Math.abs(a) * .4; return k.flow([[-1.5, 5.36, .08], [-1.5 + Math.sin(b) * l * .5, 5.36 - Math.cos(b) * l * .3, .1], [-1.5 + Math.sin(b) * l, 5.36 - Math.cos(b) * l * .75, .12]], 6, k.T.oil, .038, root); } return k.flow([[0, 4.5, .02], [Math.sin(a) * .45, 4.5 - Math.cos(a) * .4, .1], [Math.sin(a) * .9, 4.5 - Math.cos(a) * .85, .2]], 5, k.T.oil, .04, root); }); spray.forEach(s => s.set(0, 0));
  function cycle(a, t = 0) {
    a = (a % (2 * TAU) + 2 * TAU) % (2 * TAU); const y = pinY(a), crown = y + PIN - .02, q = a / PI;
    P.position.y = y; K.rotation.z = -a; C.position.set(R * Math.sin(a), R * Math.cos(a), 0); C.rotation.z = Math.asin(R * Math.sin(a) / L);
    if (head) { const li = Math.max(bump(-.1, 1.15, q), bump(3.9, 5.15, q)) * .3, lo = Math.max(bump(2.85, 4.1, q), bump(-1.15, .1, q)) * .3; [li, lo].forEach((l, i) => { parts.valves[i].position.y = -l; parts.springs[i].len(.48 - l); }); parts.cams[0].rotation.z = -(a - .525 * PI) / 2 + PI; parts.cams[1].rotation.z = -(a - 3.475 * PI) / 2 + PI; inF.set(t * 3, clamp(li * 9)); out.set(t * 3.4, clamp(lo * 9)); }
    const top = head ? ROOF - .04 : DECK, h = Math.max(.02, top - crown); G.scale.y = h; G.position.y = crown + h / 2;
    const pw = q >= 2 && q < 3 ? q - 2 : -1, col = q < 1 ? mix(k, k.T.blue, k.T.blue, 0) : q < 2 ? mix(k, k.T.blue, diesel ? '#E9764F' : '#9A7FE0', (q - 1) ** 2) : q < 3 ? mix(k, '#FFB347', '#E8775A', pw * 1.4) : mix(k, '#A79A98', k.dark ? '#8C94A0' : '#9AA2AE', q - 3); G.material.color.copy(col); G.material.opacity = q < 1 ? .3 : q < 2 ? .3 + .3 * (q - 1) : q < 3 ? .72 - .25 * pw : .42; G.material.emissive.set(pw >= 0 ? '#FF8A3C' : '#000000'); G.material.emissiveIntensity = pw >= 0 ? .8 * (1 - pw) : 0;
    const f = pw >= 0 ? clamp(1 - pw * 3) : 0, e = clamp((pw + .02) * 9) ; fire.visible = core.visible = gas && f > .01; fire.position.set(0, top - .12, .1); core.position.copy(fire.position); fire.scale.set(.25 + e * .65, Math.min(h * .5, .14 + e * .4), .3 + e * .55); core.scale.copy(fire.scale).multiplyScalar(.5); fire.material.opacity = f * .85; core.material.opacity = f;
    const sp = diesel ? bump(1.9, 2.25, q) : port ? bump(.05, .95, q) : 0; spray.forEach(s => s.set(t * 6, clamp(sp * 2)));
  }
  return {root, cycle, parts, G, P, fire, spray, top: head ? ROOF - .04 : DECK};
}
const FULL = {fov: 25, from: [6, 5.4, 21], to: [0, 2.85, 0]}, HEAD = {fov: 24, from: [3.6, 6.8, 10.5], to: [0, 5.35, 0]}, LOW = {fov: 25, from: [5.5, 2.6, 13], to: [0, 1.2, 0]};
const one = (focus, camera, still, o = {}, turn = 0) => ({bench: true, duration: 8, still, camera, build(k) { const c = cylinder(k, focus, o); k.floor(-1.98); c.root.rotation.y = turn; return t => c.cycle(t / 8 * 2 * TAU * (o.rounds || 1), t); }});
const S = {};
S.chotyrytakt = one('', FULL, 4.35); S.tsylindr = one('liner', FULL, 1.5); S.porshen = one('piston', {fov: 25, from: [5.5, 4.4, 14], to: [0, 2.9, 0]}, 4.8); S.shatun = one('rod', {fov: 25, from: [5.5, 3.2, 14], to: [0, 1.9, 0]}, 5); S.kryvoship = one('crank', LOW, 5.1);
S.klapan = one('valve', HEAD, 1.05); S.rozpodval = one('cam', {fov: 24, from: [4.6, 8.4, 10], to: [0, 5.9, 0]}, 1.05); S.svichka = one('spark', {fov: 22, from: [2.6, 5.4, 9], to: [0, 4.95, 0]}, 4.12); S.forsunka = one('', {fov: 22, from: [1.6, 6.4, 11], to: [-.7, 5.35, 0]}, .95, {port: true}); S.dyzel = one('inj', FULL, 4.25, {diesel: true});
/** Two marks of the piston crown and the gas squeezed between: volume before and after. */
S.stysk = {bench: true, duration: 6, still: 2.6, camera: FULL, build(k) { const c = cylinder(k, ''); k.floor(-1.98); return t => { const u = smooth(.6, 2.4, t) - smooth(3.6, 5.4, t); c.cycle(PI + u * PI * .9999, 0); c.G.material.color.copy(mix(k, k.T.blue, k.T.accent, u)); c.G.material.opacity = .35 + .45 * u; }; }};
S.robobiem = {bench: true, duration: 6, still: 3, camera: FULL, build(k) { const c = cylinder(k, '', {gas: false}); k.floor(-1.98); const top = pinY(0) + PIN - .02, v = k.add(new k.THREE.CylinderGeometry(.995, .995, 1, 40), k.glass(k.T.accent, .62)); v.renderOrder = 3; const L2 = [0, 1].map(i => { const r = k.ring(1.0, 1.05, .03, k.lit(k.T.accent), 0, i ? top : top - 2 * R, 0, undefined, 'y', 0); return r; }); return t => { const a = t / 6 * TAU; c.cycle(a + 4 * PI, 0); c.parts.valves.forEach(q => { q.position.y = 0; }); const h = Math.max(.02, top - (pinY(a) + PIN - .02)); v.scale.y = h; v.position.y = top - h / 2; }; }};
S.detonatsia = {bench: true, duration: 8, still: 4.2, camera: {fov: 25, from: [4.5, 5, 14], to: [0, 3.6, 0]}, build(k) { const c = cylinder(k, 'piston'); k.floor(-1.98); const B = [[-.72, 0, .3], [.7, .02, .2], [-.3, -.05, .72], [.4, 0, .66]].map(p => { const r = k.add(new k.THREE.SphereGeometry(1, 18, 12), k.lit('#FFB347')), w = k.add(new k.THREE.TorusGeometry(1, .05, 8, 28), k.lit(k.T.red)); r.renderOrder = w.renderOrder = 4; r.position.set(p[0], c.top - .14 + p[1], p[2]); w.position.copy(r.position); w.position.z += .1; return [r, w]; }); return t => { const a = t / 8 * 2 * TAU; c.cycle(a, t); B.forEach(([r, w], i) => { const u = (t - 3.9 - i * .07) / .55, v = u > 0 && u < 1; r.visible = w.visible = v; if (v) { r.scale.setScalar(.1 + u * .22); r.material.opacity = 1 - u; w.scale.setScalar(.1 + u * .5); w.material.opacity = 1 - u; } }); if (t > 3.9 && t < 4.6) { c.root.position.x = Math.sin(t * 95) * .025 * (4.6 - t); } else c.root.position.x = 0; }; }};
export {cylinder, piston, conrod, web, cam, pinY, R, L, PIN};
export default S;
