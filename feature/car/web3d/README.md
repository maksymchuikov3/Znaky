# «Огляд ТЗ» 3D scene

Source of `../src/main/assets/overview3d/` (the WebView page on top of «Огляд ТЗ» for the car and the EV).

- `src/10–35` — the detailed car model (own work, same as the «Будова авто 3D» prototype), three.js 0.160 (MIT, © three.js authors).
- `src/90-rz.js` — x-ray with group colours, exploded view, group focus, numbered labels; the app drives it with `rz.set({...})` and gets taps through `Android.onPick(hue)`.

Rebuild after any change: `./build.sh` (needs node), then commit the updated assets.
