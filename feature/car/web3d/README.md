# «Огляд ТЗ» 3D scene

Source of `../src/main/assets/overview3d/` (the WebView page on top of «Огляд ТЗ» for the car, EV, motorcycle and boat).

- `src/10–35` — the detailed models (own work), three.js 0.160 (MIT, © three.js authors): `20-car` car and EV body, `25-moto`, `26-boat`, `30`/`35` parts inside the car.
- `skin()` in `20-car` is the x-ray material of a body: see-through where it faces the eye, denser at the outline; `addSkin()` draws only its nearest layer.
- `src/90-rz.js` — x-ray with group colours, exploded view, group focus, numbered labels; the app drives it with `rz.set({...})` and gets taps through `Android.onPick(hue)`. One finger turns the model to any side (full-screen viewer: also up and down), two fingers zoom; `rz.set({reset:true})` returns the opening view, `Android.onTurned(bool)` says when it is needed. Dots of parts covered by other parts are hidden, the chosen one is dashed.

Rebuild after any change: `./build.sh` (needs node), then `node posters.js` for the still previews, and commit the updated assets.
