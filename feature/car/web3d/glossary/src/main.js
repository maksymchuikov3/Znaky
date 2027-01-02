import * as THREE from 'three';
import {kit} from './kit.js';
import obgin from './obgin.js';
import road from './road.js';
import junction from './junction.js';
import lights from './lights.js';
import {bench} from './bench.js';
import engine from './engine.js';
import crank from './crank.js';
import gears from './gears.js';
import clutch from './clutch.js';
import air from './air.js';
import chassis from './chassis.js';
import drive from './drive.js';
import parts from './parts.js';
import parts2 from './parts2.js';
import moto from './moto.js';
import water from './water.js';
import osnovy from './osnovy.js';
import sudno from './sudno.js';
import sytuatsii from './sytuatsii.js';
import budova from './budova.js';
import budova2 from './budova2.js';
import budova3 from './budova3.js';

const SCENES = {obgin, ...road, ...junction, ...lights, ...engine, ...crank, ...gears, ...clutch, ...air, ...chassis, ...drive, ...moto, ...water, ...parts, ...parts2, ...osnovy, ...sudno, ...sytuatsii, ...budova, ...budova2, ...budova3};

/** Starts scene `id` on `canvas`; `ready()` comes with the first frame, `fail(reason)` when the still picture has to stay. */
function start({canvas, id, dark, sharp = 2, keep = false, ready = () => {}, fail = () => {}}) {
  const def = SCENES[id], R = new THREE.WebGLRenderer({canvas, antialias: true, powerPreference: 'low-power', preserveDrawingBuffer: keep}); R.localClippingEnabled = true;
  R.shadowMap.enabled = true; R.shadowMap.type = THREE.PCFSoftShadowMap; R.toneMapping = THREE.ACESFilmicToneMapping;
  const k = def.bench ? bench(dark ? 'dark' : 'light', R) : kit(def.night ? 'night' : dark ? 'dark' : 'light'), draw = def.build(k), cam = new THREE.PerspectiveCamera(def.camera.fov, 312 / 170, .5, 400);
  cam.position.set(...def.camera.from); cam.lookAt(...def.camera.to);
  let ratio = Math.min(devicePixelRatio || 1, sharp), w = 0, h = 0, playing = false, dead = false, t = 0, last = 0, slow = 0, step = 0, told = false, raf = 0;
  // Scenes whose end differs from their start (`cut`) dip into the background colour between two rounds.
  const cover = new THREE.Scene(), flatCam = new THREE.Camera(), veil = def.cut ? new THREE.Mesh(new THREE.PlaneGeometry(2, 2), new THREE.MeshBasicMaterial({color: k.T.grass, transparent: true, depthTest: false, toneMapped: false})) : null;
  if (veil) cover.add(veil);
  const render = () => {
    const W = canvas.clientWidth, H = canvas.clientHeight; if (!W || !H) return false;
    if (W !== w || H !== h) { w = W; h = H; R.setPixelRatio(ratio); R.setSize(w, h, false); cam.aspect = w / h; cam.updateProjectionMatrix(); }
    draw(t); R.render(k.scene, cam);
    if (veil) { veil.material.opacity = Math.max(0, 1 - t / .3, 1 - (def.duration - t) / .3); if (veil.material.opacity > 0) { R.autoClear = false; R.render(cover, flatCam); R.autoClear = true; } }
    return true;
  };
  const end = why => { dead = true; fail(String(why)); };
  // A phone that cannot keep about 18 fps gets a coarser picture, then no cast shadows, then the still one.
  const ease = () => { if (++step === 1 && ratio > 1.25) { ratio = 1.25; w = 0; } else if (step <= 2) { step = 2; k.sun.castShadow = false; } else end('slow'); };
  const loop = now => {
    if (!playing || dead) return; raf = requestAnimationFrame(loop);
    const dt = now - last; if (dt < 30) return; last = now; // 30 fps is enough and spares the battery
    if (dt < 400) { t = (t + dt / 1000) % def.duration; slow = Math.max(0, slow + (dt > 55 ? 1 : -1)); if (slow > 40) { slow = 0; ease(); } }
    if (!dead && render() && !told) { told = true; ready(); }
  };
  canvas.addEventListener('webglcontextlost', () => { if (!dead) end('context lost'); });
  return {
    still: def.still, duration: def.duration, calls: () => R.info.render.calls,
    play(on) { if (on === playing) return; playing = on; cancelAnimationFrame(raf); if (on) { last = 0; raf = requestAnimationFrame(loop); } },
    at(time) { t = time; return render(); },
    stop() { dead = true; playing = false; cancelAnimationFrame(raf); R.dispose(); R.forceContextLoss(); },
  };
}
window.glossary = {ids: Object.keys(SCENES), start};

// The page inside the app: index.html[?dark]#<picture>.
const canvas = document.getElementById('c'), app = window.Android;
if (canvas) {
  window.gl = {failed: false, play() {}};
  const fail = why => { window.gl.failed = true; if (app) app.onFail(why); else console.log(why); };
  try {
    window.gl = Object.assign(start({canvas, id: location.hash.slice(1), dark: location.search === '?dark', sharp: app ? 2 : 3, keep: !app, ready: () => app && app.onReady(), fail}), {failed: false, ids: window.glossary.ids});
    if (app) window.gl.play(true);
  } catch (e) { fail(String(e && e.stack || e)); }
}
