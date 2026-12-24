# Home hero scene layers

The animated picture on the home screen (`feature/home/HeroScene.kt`) is drawn from layers:

* `hero_bg_<vehicle>_night.webp` — the sunset scene without the vehicle, clouds, guard-rail posts,
  road dashes and waves (those are drawn and moved in code);
* `hero_bg_<vehicle>_day.webp` — the same, repainted to the sunny day palette with the day script
  of the light-theme scenes (`day.py`, variant B);
* `hero_veh_<vehicle>.webp` — the vehicle body without its wheels, cropped; the wheels are drawn in code.

To rebuild: put the `C_car.svg`, `C_moto.svg`, `C_boat.svg` scene sources in this folder, then

```
python3 split_layers.py          # writes out/bg_*.svg and out/veh_*.svg
node render.js out/*.svg         # renders them at 1200×520 (needs Playwright)
python3 day_layers.py            # day repaint (needs day.py next to it)
```

and crop / convert the PNGs to WebP as described in `HeroScene.kt` (vehicle offsets are listed there).

Trees, the pier and the reeds were painted out of the backgrounds with `clean_scroll.py` (2026-12-24):
the trees run past in code (`drawTrees`), the vehicle stays in the middle. The motorcyclist is drawn
in code too (`MotoRider.kt`).

## Car (variant F, 2026-12-05)

The car body is drawn in `car/cars2.js` (own SVG, variant F «Кросовер LED»). `node car/layer.js` in
`car/` renders it without wheels at scene scale into `veh_d.png` (day) and `veh_n.png` (night, headlight
beam on); crop each to its bounding box (453, 313) and save as `hero_veh_car.webp` /
`hero_veh_car_night.webp`. The wheels are drawn in code (`drawCarWheel`).
