import * as THREE from 'three';
import {kit} from './kit.js';
import obgin from './obgin.js';

const SCENES = {obgin};
const app = window.Android, fail = why => { gl.failed = true; if (app) app.onFail(String(why)); };
const gl = window.gl = {failed: false, play: () => {}, at: () => {}};
try {
  const def = SCENES[location.hash.slice(1)], dark = location.search === '?dark', canvas = document.getElementById('c');
  const R = new THREE.WebGLRenderer({canvas, antialias: true, powerPreference: 'low-power', preserveDrawingBuffer: !app});
  R.shadowMap.enabled = true; R.shadowMap.type = THREE.PCFSoftShadowMap; R.toneMapping = THREE.ACESFilmicToneMapping;
  const k = kit(dark), draw = def.build(k), cam = new THREE.PerspectiveCamera(def.camera.fov, 312 / 170, .5, 400);
  cam.position.set(...def.camera.from); cam.lookAt(...def.camera.to);
  let ratio = Math.min(devicePixelRatio || 1, app ? 2 : 3), w = 0, h = 0, playing = false, dead = false, t = 0, last = 0, slow = 0, step = 0, told = false, raf = 0;
  const render = () => {
    const W = innerWidth, H = innerHeight; if (!W || !H) return false;
    if (W !== w || H !== h) { w = W; h = H; R.setPixelRatio(ratio); R.setSize(w, h, false); cam.aspect = w / h; cam.updateProjectionMatrix(); }
    draw(t); R.render(k.scene, cam); return true;
  };
  // A phone that cannot keep about 18 fps gets a coarser picture, then no cast shadows, then the still one.
  const ease = () => {
    if (++step === 1 && ratio > 1.25) { ratio = 1.25; w = 0; } else if (step <= 2) { step = 2; k.sun.castShadow = false; } else { dead = true; fail('slow'); }
  };
  const loop = now => {
    if (!playing || dead) return; raf = requestAnimationFrame(loop);
    const dt = now - last; if (dt < 30) return; last = now; // 30 fps is enough and spares the battery
    if (dt < 400) { t = (t + dt / 1000) % def.duration; slow = Math.max(0, slow + (dt > 55 ? 1 : -1)); if (slow > 40) { slow = 0; ease(); } }
    if (!dead && render() && !told) { told = true; if (app) app.onReady(); }
  };
  gl.play = on => { if (on === playing) return; playing = on; cancelAnimationFrame(raf); if (on) { last = 0; raf = requestAnimationFrame(loop); } };
  gl.at = time => { t = time; return render(); };
  gl.still = def.still; gl.duration = def.duration; gl.calls = () => R.info.render.calls;
  canvas.addEventListener('webglcontextlost', () => { dead = true; fail('context lost'); });
  t = def.start || 0; if (app) gl.play(true);
} catch (e) { fail(e); }
