// «Будова»: care and checks. Dipstick, tread depth, warning lamps.
import {smooth} from './kit.js';
const S = {}, wave = (a, b, c, d, t) => smooth(a, b, t) - smooth(c, d, t);

/** Flat picture drawn on a canvas; `paint(g, w, h)` can run again for a new value. */
function decal(k, w, h, x, y, z, parent, paint, px = 128) {
  const {THREE} = k, c = document.createElement('canvas'); c.width = w * px; c.height = h * px; const g = c.getContext('2d'), tex = new THREE.CanvasTexture(c); tex.colorSpace = THREE.SRGBColorSpace; tex.anisotropy = 4;
  const m = new THREE.Mesh(new THREE.PlaneGeometry(w, h), new THREE.MeshBasicMaterial({map: tex, transparent: true, depthWrite: false, toneMapped: false})); m.position.set(x, y, z); m.renderOrder = 4; (parent || k.scene).add(m);
  let was; m.draw = v => { if (v === was) return; was = v; g.clearRect(0, 0, c.width, c.height); paint(g, c.width, c.height, v); tex.needsUpdate = true; }; m.draw(''); return m;
}
const pill = (fill, ink) => (g, w, h, v) => { if (!v) return; g.fillStyle = fill; g.beginPath(); g.roundRect(2, 2, w - 4, h - 4, h / 2); g.fill(); g.fillStyle = ink; g.font = `700 ${h * .56}px Inter, Roboto, sans-serif`; g.textAlign = 'center'; g.textBaseline = 'middle'; g.fillText(v, w / 2, h * .54); };

// Oil level: the stick comes out of the sump, the film of oil ends between MIN and MAX.
S.shchup = {bench: true, duration: 9, still: 4.2, camera: {fov: 24, from: [2.6, 3.8, 19.5], to: [.1, .85, 0]}, build(k) {
  const {T} = k, root = k.group(), LOW = -2.2, LEVEL = -.95; k.floor(-2.62);
  k.box(5.2, .3, 2.6, k.alu, 0, -2.42, 0, root, .1); k.box(5.2, 2.1, .25, k.alu, 0, -1.3, -1.2, root, .05); for (const s of [-1, 1]) { k.box(.3, 2.1, 2.6, k.alu, s * 2.45, -1.3, 0, root, .05); k.box(.3, 2.08, .02, k.cutFace, s * 2.45, -1.3, 1.31, root, .005); } k.box(5.2, .3, .02, k.cutFace, 0, -2.42, 1.31, root, .005);
  k.box(5.5, .3, .9, k.cast, 0, -.15, -.85, root, .08); k.ring(.3, .46, .9, k.black, 0, .2, 0, root, 'y'); k.box(.5, .2, .9, k.cast, 0, -.1, -.35, root, .04); k.bake(root);
  const oil = k.add(new k.THREE.BoxGeometry(4.58, LEVEL + 2.27, 2.3), k.glass(T.oil, .78), 0, (LEVEL - 2.27) / 2, .08); oil.castShadow = false; oil.renderOrder = 1;
  const g = k.group(), L = 1.9; k.box(.5, L, .1, k.steel, 0, L / 2, 0, g, .04); k.rod(.07, 1.1, k.steel, 0, L + .5, 0, g); k.ring(.24, .4, .16, k.accent, 0, L + 1.35, 0, g, 'z'); const film = k.box(.52, LEVEL - LOW, .12, k.M(T.oil, {roughness: .15, metalness: .1}), 0, (LEVEL - LOW) / 2, 0, g, .04);
  for (const y of [.55, 1.65]) k.box(.56, .07, .14, k.black, 0, y, 0, g, .02);
  const a = decal(k, 1.25, .46, 1.05, 1.65, .1, g, pill(k.dark ? '#434C70' : '#CBD2F4', k.dark ? '#D3DAFB' : '#434F9F')), b = decal(k, 1.25, .46, 1.05, .55, .1, g, pill(k.dark ? '#434C70' : '#CBD2F4', k.dark ? '#D3DAFB' : '#434F9F')); a.draw('MAX'); b.draw('MIN');
  return t => { const u = wave(.8, 2.4, 6.4, 8, t), s = wave(2.3, 2.8, 6, 6.5, t); g.position.y = LOW + u * 2.95; g.scale.setScalar(1); a.material.opacity = b.material.opacity = s; a.visible = b.visible = s > .01; film.visible = true; };
}};

// Tread wear: the ribs get lower until they are level with the wear bars, 1.6 mm.
S.protektor_mm = {bench: true, duration: 9, still: 5.6, camera: {fov: 24, from: [4.2, 4.6, 15], to: [.1, .5, 0]}, build(k) {
  const {T} = k, D = 2.6, H = .2, N = 5, W = .92, gap = .42, step = W + gap, root = k.group(); root.rotation.y = -.12; k.floor(-1.5);
  k.box(N * step + .1, .9, D, k.rubber, 0, -.95, 0, root, .1); k.box(N * step + .08, .1, .02, k.steel, 0, -1.1, D / 2 + .01, root, .004); k.box(N * step + .08, .1, .02, k.cutFace, 0, -.82, D / 2 + .01, root, .004);
  const ribs = []; for (let i = 0; i < N; i++) { const x = (i - (N - 1) / 2) * step, m = k.add(new k.THREE.BoxGeometry(W, 1, D), k.rubber, x, 0, 0, root); ribs.push(m); if (i) k.box(gap + .02, 1.6 * H, .5, k.accent, x - step / 2, -.5 + .8 * H, .25, root, .02); }
  const gauge = k.group(root, -step / 2, 0, D / 2 - .35); k.box(1.9, .22, .5, k.alu, 0, .11, 0, gauge, .05); k.box(.62, 1.5, .4, k.M(T.blue, {roughness: .4}), 0, .95, 0, gauge, .1); const pin = k.rod(.07, 1, k.steel, 0, 0, 0, gauge), lab = decal(k, 2.1, .72, 0, 2.25, .1, gauge, (g, w, h, v) => v && pill(v === '1,6 мм' ? T.red : k.dark ? '#434C70' : '#CBD2F4', v === '1,6 мм' ? '#FFFFFF' : k.dark ? '#D3DAFB' : '#434F9F')(g, w, h, v));
  return t => { const mm = 8 - 6.4 * wave(1, 5, 8.2, 8.9, t), h = mm * H, top = -.5 + h; for (const r of ribs) { r.scale.y = h; r.position.y = -.5 + h / 2; } gauge.position.y = top; pin.scale.y = h + .05; pin.position.y = -h / 2; lab.draw(`${(Math.round(mm * 5) / 5).toFixed(1).replace('.', ',')} мм`); };
}};

// Lamps of the panel: red, yellow, green, one group after another.
const ICON = {
  oil: g => { g.beginPath(); g.moveTo(-38, -6); g.lineTo(-22, -6); g.lineTo(-16, -14); g.lineTo(14, -14); g.lineTo(20, -4); g.lineTo(42, -16); g.lineTo(18, 20); g.lineTo(-22, 20); g.closePath(); g.stroke(); g.beginPath(); g.moveTo(-6, -14); g.lineTo(-6, -24); g.moveTo(-16, -24); g.lineTo(4, -24); g.moveTo(-38, -6); g.lineTo(-38, 8); g.lineTo(-22, 12); g.stroke(); g.beginPath(); g.arc(43, 4, 4.5, 0, 7); g.fill(); },
  bat: g => { g.strokeRect(-36, -18, 72, 42); g.fillRect(-28, -28, 16, 10); g.fillRect(12, -28, 16, 10); g.beginPath(); g.moveTo(-26, 2); g.lineTo(-10, 2); g.moveTo(10, 2); g.lineTo(26, 2); g.moveTo(18, -6); g.lineTo(18, 10); g.stroke(); },
  brake: g => { g.beginPath(); g.arc(0, 0, 22, 0, 7); g.stroke(); g.beginPath(); g.arc(0, 0, 34, 2.3, 3.98); g.stroke(); g.beginPath(); g.arc(0, 0, 34, -.84, .84); g.stroke(); g.beginPath(); g.moveTo(0, -12); g.lineTo(0, 3); g.stroke(); g.beginPath(); g.arc(0, 12, 4, 0, 7); g.fill(); },
  engine: g => { g.beginPath(); [[-22, -14], [-8, -14], [14, -14], [22, -4], [30, -4], [30, -12], [38, -12], [38, 18], [30, 18], [30, 10], [22, 10], [14, 22], [-14, 22], [-22, 12], [-30, 12], [-30, -4], [-22, -4]].forEach((p, i) => i ? g.lineTo(...p) : g.moveTo(...p)); g.closePath(); g.stroke(); g.beginPath(); g.moveTo(-12, -24); g.lineTo(12, -24); g.moveTo(0, -24); g.lineTo(0, -14); g.moveTo(-38, -6); g.lineTo(-38, 14); g.stroke(); },
  tyre: g => { g.beginPath(); g.moveTo(-26, -26); g.bezierCurveTo(-36, 0, -32, 12, -20, 22); g.lineTo(20, 22); g.bezierCurveTo(32, 12, 36, 0, 26, -26); g.stroke(); g.beginPath(); g.moveTo(0, -20); g.lineTo(0, 2); g.stroke(); g.beginPath(); g.arc(0, 12, 4, 0, 7); g.fill(); for (const x of [-15, 0, 15]) { g.beginPath(); g.moveTo(x, 22); g.lineTo(x, 30); g.stroke(); } },
  low: g => { g.beginPath(); g.moveTo(4, -22); g.bezierCurveTo(40, -22, 40, 22, 4, 22); g.closePath(); g.stroke(); for (const y of [-16, -3, 10]) { g.beginPath(); g.moveTo(-6, y); g.lineTo(-34, y + 10); g.stroke(); } },
};
// `only` keeps one group on: 0 red, 1 yellow, 2 green.
const lampy = only => ({bench: true, duration: only === undefined ? 9 : 4, still: 1.6, camera: {fov: 24, from: [1.2, 2.0, 15.5], to: [0, .1, 0]}, build(k) {
  const {T} = k, root = k.group(); root.rotation.x = -.12; k.floor(-2.3); k.box(9, 3.9, .7, k.black, 0, 0, 0, root, .3); k.box(8.5, 3.4, .1, k.M('#171B24', {roughness: .35}), 0, 0, .34, root, .04); k.bake(root);
  const C = [T.red, '#F2B84B', '#4CC38A'], lamps = [['oil', 0, -2.9, .78], ['brake', 0, -2.9, -.78], ['bat', 1, -.97, .78], ['engine', 1, 0, .78], ['tyre', 1, 0, -.78], ['low', 2, 2.9, 0]].map(([n, c, x, y]) => { if (n === 'bat') { c = 0; x = -1.25; y = .78; } if (n === 'oil') x = -3.0; if (n === 'brake') { x = -2.12; } if (n === 'engine' || n === 'tyre') x = .9; const paint = color => g => { g.save(); g.translate(g.canvas.width / 2, g.canvas.height / 2); g.scale(g.canvas.width / 110, g.canvas.width / 110); g.lineWidth = 6; g.lineJoin = g.lineCap = 'round'; g.strokeStyle = g.fillStyle = color; if (color !== '#4A5263') { g.shadowColor = color; g.shadowBlur = 26; } ICON[n](g); g.restore(); }; const off = decal(k, 1.6, 1.3, x, y, .42, root, paint('#4A5263')), on = decal(k, 1.6, 1.3, x, y, .43, root, paint(C[c])); off.draw(1); on.draw(1); return [on, c]; });
  return t => { for (const [m, c] of lamps) { const s = only === undefined ? wave(.3 + 2.9 * c, .6 + 2.9 * c, 2.8 + 2.9 * c, 3.1 + 2.9 * c, t) : c === only ? wave(.2, .6, 3.3, 3.8, t) : 0; m.material.opacity = s; m.visible = s > .01; } };
}});
S.lampy = lampy(); S.lampy_r = lampy(0); S.lampy_y = lampy(1); S.lampy_g = lampy(2);
export {decal, pill};
export default S;
