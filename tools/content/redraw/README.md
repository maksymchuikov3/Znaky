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

## Signs replaced by official vectors (2026-12-14)

Traced signs looked ragged, so in 184 pictures every road sign that could be identified with
certainty is now the app's own official vector (core:art RoadSigns, ДСТУ 4100) placed exactly in
the original sign's box; labels ①②③ and anything not matched stay as traced. `signs_match.py`
finds the sign boxes and the best candidates, `signs_compose.py` pastes 1000 px renders of the
signs into the traced picture. Every pair was checked by eye; signs whose numbers or text vary
(speeds, masses, place names, 7.8 shapes, 3.3 with «8т») were left as traced.
`signs_vector.txt` lists picture, sign box and sign code.
