# Moving pictures of «Словник водія»

Source of `../../src/main/assets/glossary3d/`: small three.js 0.160 (MIT, © three.js authors) scenes drawn live in the
term's card, so a moving picture costs a few kilobytes instead of a video. All scenes are own work.

- `src/kit.js`: palette, road, trees, cars, path arrow; `bake()` merges a model into a few meshes (few draw calls).
- `src/obgin.js`, `road.js`, `junction.js`, `lights.js`: scenes, each `{duration, still, camera, build(kit)}` → `t => {…}`; `cut: true` hides the jump
- `src/bench.js`: studio for mechanisms (`bench: true` in a scene): metal with reflections, one accent colour, gears that mesh, springs, flows, cutaways;
  `engine.js`, `crank.js`, `gears.js`, `clutch.js`, `air.js`, `chassis.js`, `drive.js`, `parts.js`, `parts2.js`, `moto.js`, `water.js` (waves, hulls, sails, lights with their official sectors, sound signals): master models, each used by several terms
- `src/budova.js`, `budova2.js`, `budova3.js`: scenes of «Будова» (text in `tools/content/budova.py`); no glossary terms either
- `src/osnovy.js`: scenes of the guide «Основи керування ТЗ» (feature:learn, text in `tools/content/osnovy.py`); they are no glossary terms, so not in `GlossaryScenes`
- `src/main.js`: `glossary.start({canvas, id, dark})`, 30 fps loop, quality steps for slow phones. The app calls `gl.play(bool)` and gets
  `Android.onReady()` (first frame is drawn) or `Android.onFail(reason)` (the still picture stays).

A new scene: add `src/<picture>.js`, list it in `src/main.js` and in `GlossaryScenes` (GlossaryScene.kt),
run `./build.sh`, then `node stills.js <picture>` for `assets/glossary/<picture>_L|D.webp`, the still picture shown in
the list, until the scene is ready, with animations switched off and where WebGL is missing.
