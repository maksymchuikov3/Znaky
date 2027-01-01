# Traffic lights of ПДР 8.7

Own 3D pictures: one parametric model (`svit.js`, `PICS` lists every signal), light and evening versions.

    npm i --no-save three@0.170.0        # Playwright with Chromium is also needed
    bash par.sh L,D 2 8.7,8.7.1 8.7.4    # themes, pixel ratio, groups of ids (one browser each) → out/*.png
    python3 ins.py                       # lights in the callouts of road scenes (covers the old boxes one to one)
    python3 assets.py                    # webp + pdr/ill/index.json + captions + glossary pictures

`after` in index.json is the block of the point (from 0) the picture follows; `blink` pictures have a second `_off` frame.
