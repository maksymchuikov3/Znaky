# Redrawn question pictures (content/img-hd)

Flat official pictures (signs, plates, dashboard icons) traced 1:1 from the original ГСЦ files:
palette taken from the original, every colour region traced with potrace, rendered at ≤1080 px.
Photos and 3D scenes are never redrawn. The app shows `img-hd/<name>.webp` when it exists and keeps
the untouched original one tap away (zoom → «Оригінал ГСЦ»).

    pip install potracer numpy pillow
    python3 run.py <file names from content/img>      # → /tmp/hd/svg
    node render.js                                  # → /tmp/hd/png (Playwright)
    python3 qa.py                                   # mean difference vs the original
Every picture in accepted.txt was compared with its original by eye before it was added.

Small signs (<150 px): `match.py` finds the same official drawing in a larger ГСЦ picture (template match),
and the redrawn copy is that region of the larger picture's vector. Each match was checked by eye
(similar-looking but different signs were rejected).
