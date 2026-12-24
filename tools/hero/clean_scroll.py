"""Paints the things that now scroll in code (trees, pier, reeds) out of the hero backgrounds.

Run once from the repository root on the backgrounds that still have them: python3 tools/hero/clean_scroll.py
"""
import numpy as np
from PIL import Image

DIR = "core/designsystem/src/main/res/drawable-nodpi/hero_bg_%s_%s.webp"


def blend(a, x0, x1, y0, y1):
    """Fills the box row by row with a blend of the columns on both sides of it."""
    k = np.linspace(0, 1, x1 - x0)[None, :, None]
    left = a[y0:y1, x0 - 6:x0].mean(axis=1, keepdims=True)
    right = a[y0:y1, x1:x1 + 6].mean(axis=1, keepdims=True)
    a[y0:y1, x0:x1] = left * (1 - k) + right * k


for kind in ("car", "moto", "boat"):
    for time in ("day", "night"):
        path = DIR % (kind, time)
        a = np.asarray(Image.open(path).convert("RGB")).astype(float)
        blend(a, 86, 200, 268, 364)
        blend(a, 1042, 1180, 268, 364)
        if kind == "boat":
            a[378:445, 928:] = a[378:445, 918:926].mean(axis=1, keepdims=True)
            a[392:, :152] = a[392:, 154:160].mean(axis=1, keepdims=True)
        Image.fromarray(a.round().astype("uint8")).save(path, quality=92, method=6)
