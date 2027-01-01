"""Signs whose artwork must follow the official table of road signs (Додаток 1 до ПДР, КМУ № 1091).

Second step after convert.py: rewrites ua-signs.txt in place. The Commons vectors lack some signs
of the 2021 edition or show another example, so here they are composed to match the pictures of the
annex, from the official pictograms wherever one exists.

    python3 tools/signs/pdr_annex.py <dir with overpass-{latin,cyrillic}-{600,700}-normal.woff2>

Needs `pip install fonttools brotli`; the font is npm `@fontsource/overpass` (OFL). Always run it on a fresh convert.py result.

Left as the Commons vectors although the annex shows another example, because the ГСЦ question bank
uses exactly these: 3.43 («НЕБЕЗПЕКА» in capitals), 5.57 (М-03 Київ), 7.2.1 (100 м).
"""
import math, os, re, sys
from fontTools.ttLib import TTFont
from fontTools.pens.recordingPen import DecomposingRecordingPen

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../core/art/src/main/resources/com/znaky/core/art/ua-signs.txt")
RED, BLUE, GREEN, YEL, ORANGE = "FFDA251D", "FF005DA2", "FF00913A", "FFFFF500", "FFE6771D"
GOLD, BLACK, WHITE, GAS = "FFF8D731", "FF000000", "FFFFFFFF", "FF79C3EA"
CAPK = 0.5523


def num(v):
    s = f"{v:.2f}".rstrip("0").rstrip(".")
    return "0" if s in ("-0", "") else s


def xf(d, fn):
    out = []
    for cmd, args in re.findall(r"([MLCQZ])([^MLCQZ]*)", d):
        v = [float(q) for q in re.findall(r"-?\d*\.?\d+", args)]
        out.append(cmd + " ".join(f"{num(x)} {num(y)}" for x, y in (fn(v[i], v[i + 1]) for i in range(0, len(v), 2))))
    return "".join(out)


def subs(d): return ["M" + q for q in d.split("M") if q.strip()]


def bbox(ds):
    n = [float(q) for d in ds for q in re.findall(r"-?\d*\.?\d+", d)]
    return min(n[::2]), min(n[1::2]), max(n[::2]), max(n[1::2])


def load():
    b, cur = {}, None
    for line in open(SRC, encoding="utf-8"):
        line = line.rstrip("\n")
        if line.startswith("# "): cur = b.setdefault(line.split()[1], [line])
        elif line: cur.append(line)
    return b


def split(line):
    """[head fields], path, clip"""
    body, _, clip = line.partition(" | ")
    p = body.split(" ", 4 if body[0] == "S" else 3)
    return p[:-1], p[-1], clip


SIGNS = load()
DON = {k: [split(l) for l in v[1:]] for k, v in SIGNS.items()}
NEW = {}

# ---- text as outlines ----
_f = {}


def glyph(ch, w):
    for s in ("latin", "cyrillic"):
        k = (s, w)
        if k not in _f:
            t = TTFont(os.path.join(sys.argv[1], f"overpass-{s}-{w}-normal.woff2"))
            _f[k] = t, t.getGlyphSet(), t.getBestCmap()
        t, gs, cm = _f[k]
        if ord(ch) in cm:
            pen = DecomposingRecordingPen(gs); g = gs[cm[ord(ch)]]; g.draw(pen)
            return pen.value, g.width, t["head"].unitsPerEm
    raise KeyError(ch)


def outline(ch, w):
    val, adv, upm = glyph(ch, w); o = []; cur = None
    for op, a in val:
        if op == "moveTo": o.append("M%g %g" % a[0]); cur = a[0]
        elif op == "lineTo": o.append("L%g %g" % a[0]); cur = a[0]
        elif op == "qCurveTo":
            pts = list(a)
            for i, c in enumerate(pts[:-1]):
                e = pts[-1] if i == len(pts) - 2 else ((c[0] + pts[i + 1][0]) / 2, (c[1] + pts[i + 1][1]) / 2)
                o.append("Q%g %g %g %g" % (*c, *e))
        elif op == "curveTo": o.append("C%g %g %g %g %g %g" % (*a[0], *a[1], *a[2]))
        elif op == "closePath": o.append("Z")
    return "".join(o), adv / upm, upm


def text_d(s, w=700, track=0.0):
    """Path with baseline at y 0, cap height 1, left edge at x 0."""
    x, out = 0.0, []
    capb = bbox([outline("H", w)[0]]); cap = capb[3]
    for ch in s:
        d, adv, upm = outline(ch, w) if ch != " " else ("", 0.42, 1000)
        if d: out.append(xf(d, lambda a, b: (x + a / cap, -b / cap)) if False else _num(d, x, cap))
        x += adv * (upm if ch != " " else 1000) / cap + track
    return "".join(out)


def _num(d, x, cap):
    out = []
    for cmd, args in re.findall(r"([MLCQZ])([^MLCQZ]*)", d):
        v = [float(q) for q in re.findall(r"-?\d*\.?\d+(?:e-?\d+)?", args)]
        out.append(cmd + " ".join("%.5f %.5f" % (x + v[i] / cap, -v[i + 1] / cap) for i in range(0, len(v), 2)))
    return "".join(out)


class Sign:
    """Drawn in its own w x h units, fitted into the 100 x 100 box like convert.py does (98 on the long side)."""

    def __init__(self, code, w, h, base=None):
        self.code, self.w, self.h, self.k = code, w, h, 98 / max(w, h)
        self.ox, self.oy = (100 - w * self.k) / 2, (100 - h * self.k) / 2
        self.ops = []
        if base: self.raw(*base)

    def T(self, x, y): return self.ox + x * self.k, self.oy + y * self.k

    def raw(self, code, idx, tf=None, color=None):
        """Ops of an official sign, already in box coordinates."""
        for i in idx:
            i, keep = i if isinstance(i, tuple) else (i, None)
            h, d, clip = DON[code][i]; h = list(h)
            if keep: s = subs(d); d = "".join(s[j] for j in keep)
            if color: h[1] = color if isinstance(color, str) else color.get(h[1], h[1])
            if tf: d = xf(d, tf); clip = clip and xf(clip, tf)
            self.ops.append(" ".join(h) + " " + d + (" | " + clip if clip else ""))
        return self

    def put(self, code, idx, x0, y0, x1, y1, color=None, flip=False, rot=0, stretch=False):
        """Official pictogram fitted into the rectangle (own units)."""
        ds = []
        for i in idx:
            i, keep = i if isinstance(i, tuple) else (i, None)
            s = subs(DON[code][i][1]); ds += [s[j] for j in keep] if keep else s
        a = math.radians(rot); R = lambda x, y: (x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a))
        b = bbox([xf(d, R) for d in ds]); (X0, Y0), (X1, Y1) = self.T(x0, y0), self.T(x1, y1)
        kx, ky = (X1 - X0) / (b[2] - b[0]), (Y1 - Y0) / (b[3] - b[1])
        if not stretch: kx = ky = min(kx, ky)
        cx, cy, mx, my = (X0 + X1) / 2, (Y0 + Y1) / 2, (b[0] + b[2]) / 2, (b[1] + b[3]) / 2

        def tf(x, y):
            x, y = R(x, y)
            return cx + (x - mx) * kx * (-1 if flip else 1), cy + (y - my) * ky
        return self.raw(code, idx, tf, color)

    def _clip(self, clip): return " | " + xf(clip, self.T) if clip else ""

    def f(self, color, d, clip=None, eo=0):
        self.ops.append(f"F {color} {eo} {xf(d, self.T)}{self._clip(clip)}"); return self

    def s(self, color, width, d, caps="BM", clip=None):
        self.ops.append(f"S {color} {num(width * self.k)} {caps} {xf(d, self.T)}{self._clip(clip)}"); return self

    def text(self, t, x, y, cap, color=BLACK, w=700, a="l", width=None, track=0.0):
        """[y] is the baseline, [cap] the cap height, [width] squeezes or spreads to that width."""
        d = text_d(t, w, track); b = bbox([d]); kx = width / (b[2] - b[0]) if width else cap
        W = (b[2] - b[0]) * kx; x0 = x - {"l": 0, "c": W / 2, "r": W}[a]
        out = []
        for cmd, args in re.findall(r"([MLCQZ])([^MLCQZ]*)", d):
            v = [float(q) for q in args.split()]
            pts = [self.T(x0 + (v[i] - b[0]) * kx, y + v[i + 1] * cap) for i in range(0, len(v), 2)]
            out.append(cmd + " ".join(f"{num(p)} {num(q)}" for p, q in pts))
        self.ops.append(f"F {color} 0 " + "".join(out)); return self

    def done(self):
        NEW[self.code] = [f"# {self.code} {num(self.w * self.k)} {num(self.h * self.k)}"] + self.ops


def poly(*p, close=True): return "M" + "L".join(f"{x} {y}" for x, y in p) + ("Z" if close else "")


def rect(x0, y0, x1, y1, r=0):
    if not r: return poly((x0, y0), (x1, y0), (x1, y1), (x0, y1))
    c = r * (1 - CAPK)
    return (f"M{x0+r} {y0}L{x1-r} {y0}C{x1-c} {y0} {x1} {y0+c} {x1} {y0+r}L{x1} {y1-r}C{x1} {y1-c} {x1-c} {y1} {x1-r} {y1}"
            f"L{x0+r} {y1}C{x0+c} {y1} {x0} {y1-c} {x0} {y1-r}L{x0} {y0+r}C{x0} {y0+c} {x0+c} {y0} {x0+r} {y0}Z")


def circ(x, y, r): return rect(x - r, y - r, x + r, y + r, r)


def up(x, top, head_w, head_h, shaft, bottom):
    """Solid up arrow."""
    a, b = head_w / 2, shaft / 2; n = top + head_h
    return poly((x, top), (x + a, n), (x + b, n), (x + b, bottom), (x - b, bottom), (x - b, n), (x - a, n))


def turn(d, cx, cy, deg):
    a = math.radians(deg); c, s = math.cos(a), math.sin(a)
    return re.sub(r"(-?\d*\.?\d+) (-?\d*\.?\d+)", lambda m: "%.3f %.3f" % (
        cx + (float(m[1]) - cx) * c - (float(m[2]) - cy) * s, cy + (float(m[1]) - cx) * s + (float(m[2]) - cy) * c), d)


def chev(x, top, size, t, bottom):
    """Up arrow with an open (chevron) head, as on the indicators of 2021."""
    a = size / 2; b = t / 2; k = t * 1.42
    return poly((x, top), (x + a, top + a), (x + a, top + a + k), (x + b, top + k + b), (x + b, bottom),
                (x - b, bottom), (x - b, top + k + b), (x - a, top + a + k), (x - a, top + a))


def board(code, w, h, bg, edge=None, r=None):
    """White-edged board with the thin black outline of the official blanks."""
    s = Sign(code, w, h); m = max(w, h); r = r or m * .03; e = edge or m * .012
    s.f(BLACK, rect(0, 0, w, h, r)).f(WHITE, rect(m * .004, m * .004, w - m * .004, h - m * .004, r))
    return s.f(bg, rect(e, e, w - e, h - e, r * .8))


def slash(s, x0, y0, x1, y1, w): return s.s(RED, w, f"M{x0} {y0}L{x1} {y1}", "RR")


def mirror(src, dst):
    L = lambda l: (lambda h, d, c: " ".join(h) + " " + xf(d, lambda x, y: (100 - x, y)) + (" | " + xf(c, lambda x, y: (100 - x, y)) if c else ""))(*split(l))
    NEW[dst] = [NEW[src][0].replace(src, dst)] + [L(l) for l in NEW[src][1:]]


PLATE, SQ, TALL, WIDE = ("7.1.1", [0, 1]), ("5.18", [0, 1, 2]), ("5.71", [0, 1, 2]), ("5.16", [0, 1, 2])

# ---- 1. Warning ----
s = Sign("1.4.4", 322, 133).f(BLACK, rect(0, 0, 322, 133)).f(WHITE, rect(3, 3, 319, 130))
for p in (((10, 11), (37, 11), (92, 67), (37, 123), (10, 123)), ((88, 11), (202, 11), (256, 67), (202, 123), (88, 123), (143, 67)),
          ((253, 11), (313, 11), (313, 123), (253, 123), (309, 67))): s.f(RED, poly(*p))
s.done(); mirror("1.4.4", "1.4.5")
s = Sign("1.4.6", 322, 276).f(BLACK, rect(0, 0, 322, 276)).f(WHITE, rect(4, 4, 318, 272))
for p in (((22, 21), (72, 21), (187, 138), (72, 255), (22, 255)), ((180, 21), (300, 21), (300, 255), (180, 255), (293, 138))): s.f(RED, poly(*p))
s.done(); mirror("1.4.6", "1.4.7")

# ---- 3, 4. Dangerous goods: a large orange square in a thin black frame (the Commons file shows a small one) ----
for code, box in (("3.12", 5), ("4.20.1", 3), ("4.20.2", 3), ("4.20.3", 3)):
    o = DON[code]; b = bbox([subs(o[box][1])[0]]); e = 1.5 if code == "3.12" else 1.1
    sq = " ".join(["F", ORANGE, "0"]) + " " + rect(round(b[0] + e, 2), round(b[1] + e, 2), round(b[2] - e, 2), round(b[3] - e, 2))
    L = SIGNS[code][1:]
    if code == "3.12": L = L[:6] + [sq]
    else:
        small = lambda d: [q for q in subs(d) if not (bbox([q])[1] < 30 and bbox([q])[3] < 34)]
        L[4] = sq; h, d, c = split(L[5]); L[5] = " ".join(h) + " " + "".join(small(d))
    NEW[code] = [SIGNS[code][0]] + L

s = Sign("3.45", 322, 322, ("3.6", [0, 1, 2]))
for a in (0, 120, 240): s.f(RED, turn(rect(154, 30, 168, 161), 161, 161, a))
s.put("3.11", list(range(3, len(DON["3.11"]))), 58, 94, 148, 144).put("3.5", [3, 4], 180, 88, 262, 150).put("3.6", [3, 4], 110, 200, 214, 256).done()

Sign("4.10", 322, 322, ("4.14", [0, 1, 2])).put("1.19", [3], 52, 38, 291, 274, color=WHITE).done()

# ---- 5. Information ----
B2 = [0, 1, 2]
Sign("5.10.3", 1, 1, ("5.10.2", B2)).raw("5.10.2", [(3, (1, 2, 3, 4)), 4]).raw("5.10.1", [(3, (0,))], lambda x, y: (x, y - 45.6)).done()
Sign("5.10.4", 1, 1, ("5.10.1", B2)).raw("5.10.1", [(3, (1, 2, 3, 4)), 4]).raw("5.10.2", [(3, (0,))], lambda x, y: (x, y + 45.6)).done()
Sign("5.17.2", 2, 1, WIDE).raw("5.17.1", [3], lambda x, y: (100 - x, 100 - y)).done()
Sign("5.19.1", 2, 1, WIDE).raw("5.16", [3]).raw("5.19.2", [4]).put("3.3", range(2, len(DON["3.3"])), .847 , .46, 1.153, .766).done()
s = Sign("5.19.3", 322, 322); s.raw("5.18", range(len(DON["5.18"]))).put("3.3", range(0, len(DON["3.3"])), 111, 150, 211, 250).done()

s = Sign("5.21.1", 322, 322, SQ).f(WHITE, up(90, 20, 94, 90, 31, 312))
s.s(WHITE, 32, "M236.5 312L236.5 150Q236.5 128 222 112L185 74").f(WHITE, poly((139, 28), (229, 52), (166, 117)))
for a, b in ((183, 218), (230, 265), (278, 312)): s.f(WHITE, rect(158, a, 167, b))
s.done(); mirror("5.21.1", "5.21.2")


def dash(s, x, y0, y1, w=4, on=15, off=6):
    while y0 < y1: s.f(WHITE, rect(x - w / 2, y0, x + w / 2, min(y0 + on, y1))); y0 += on + off


def ring(s, x, y, r, t, n, red):
    s.f(WHITE, circ(x, y, r)); s.f(RED if red else BLUE, circ(x, y, r - t * (.3 if red else 1)))
    if red: s.f(WHITE, circ(x, y, r - t))
    s.text(n, x, y + r * (.31 if len(n) < 3 else .27), r * (.62 if len(n) < 3 else .54), BLACK if red else WHITE, a="c", w=600)


s = Sign("5.24", 322, 161, WIDE)
for x in (57, 162): s.f(WHITE, up(x, 15, 34, 36, 15, 156))
s.f(WHITE, poly((266, 15), (283, 51), (249, 51))).s(WHITE, 15, "M161 150L256 96Q266 89 266 79L266 50")
dash(s, 114, 6, 156); dash(s, 218, 6, 68); ring(s, 57, 99, 25, 3, "90", 0); ring(s, 162, 99, 25, 3, "50", 0); s.done()
s = board("5.25", 322, 232, BLUE)
for x in (84, 239): s.f(WHITE, up(x, 24, 66, 56, 22, 227))
dash(s, 168, 8, 226, 6, 20, 8); ring(s, 84, 147, 37, 4, "50", 0); s.done()
s = Sign("5.26", 322, 161, WIDE)
for x, n in ((57, "100"), (162, "80"), (266, "50")): s.f(WHITE, up(x, 15, 34, 36, 15, 156)); ring(s, x, 99, 25, 7, n, 1)
dash(s, 110, 6, 156); dash(s, 214, 6, 156); s.done()
BEND = "M170 314L170 221L97 143"
HEAD = poly((85, 129), (132, 129), (121, 143), (99, 143), (99, 164), (85, 176))
s = Sign("5.27.1", 210, 318, ("5.27.2", [0, 1, 2])); s.raw("5.27.2", [3], lambda x, y: (100 - x, y)).s(BLACK, 13, BEND).f(BLACK, HEAD)
s.f(BLACK, turn(chev(44, 76, 52, 13, 314), 44, 159, 180)).f(RED, circ(162, 52, 37)).f(WHITE, circ(162, 52, 31)).done()
MX = lambda d: re.sub(r"(-?\d*\.?\d+) (-?\d*\.?\d+)", lambda m: f"{210 - float(m[1])} {m[2]}", d)
Sign("5.27.2", 210, 318, ("5.27.2", [0, 1, 2, 3])).s(BLACK, 13, MX(BEND)).f(BLACK, MX(HEAD)).raw("5.27.2", [5, 6]).done()

for code, tr, ar in (("5.31.1", (41, 3.2, 89.5, 32.5), (6, 12, 19, 33)), ("5.31.2", (6, 4.5, 52, 31.5), (71, 11, 94, 24))):
    s = Sign(code, 100, 35, ("5.31.1", B2)); q = (1, 2, 3, 4)
    (s.f(WHITE, up(12.7, 12, 13, 12, 5, 33.5)) if code == "5.31.1" else s.put(code, [(3, (0,))], *ar)).put(code, [(3, q), 4, 5], *tr).done()

for code in ("5.36", "5.37"):
    n = len(DON[code]); ppl = [i for i in range(n) if DON[code][i][0][1] == WHITE and bbox(subs(DON[code][i][1]))[0] > 30 and bbox(subs(DON[code][i][1]))[2] < 70]
    lo, hi = min(ppl), max(ppl) + 1
    Sign(code, 100, 100, (code, range(lo))).put(code, ppl, 33, 15, 71, 63).raw(code, [i for i in range(lo, n) if i not in ppl]).done()

s = Sign("5.42.2", 100, 100, SQ).s(WHITE, 5, "M13 29.5L50 13.5L87 29.5").put("5.42.1", [n for n in range(3, len(DON["5.42.1"]))], 31, 30, 69, 86).done()
s = board("5.42.3", 281, 322, BLUE); s.put("5.42.3", [(3, (0, 1))], 74, 24, 206, 174, stretch=True)
s.put("5.42.3", [(3, (2, 3)), 4, 5, 6, 7, 8, 9], 20, 216, 262, 294).done()
for code in ("5.50", "5.52"):
    s = Sign(code, 322, 136); s.raw(code, range(len(DON[code]) - 1)); slash(s, 13, 125, 309, 11, 15).done()


def shield(s, x, y, w, h, t, bg): s.f(WHITE, rect(x, y, x + w, y + h, 3)).f(bg, rect(x + 2, y + 2, x + w - 2, y + h - 2, 2)).text(t, x + w / 2, y + h * .73, h * .46, WHITE, w=600, a="c")


def town(s, x, y, ua, en, cap, color=WHITE, a="l"): s.text(ua, x, y, cap, color, a=a).text(en, x, y + cap * 1.55, cap * .74, color, w=600, a=a)


s = board("5.58", 226, 197, BLUE)
shield(s, 14, 33, 60, 30, "М-05", RED); shield(s, 14, 64, 60, 30, "Е 95", GREEN); s.f(WHITE, chev(45, 113, 32, 9, 161))
for y, p, q in ((34, "Жашків", "Zhashkiv"), (97, "Умань", "Uman"), (156, "Одеса", "Odesa")): town(s, 97, y, p, q, 19)
s.done()

s = board("5.59", 332, 60, GREEN); s.f(WHITE, rect(10, 10, 48, 50, 3)).put("5.71", [4], 13, 14, 45, 46, flip=True)
town(s, 67, 26, "аерп. Бориспіль", "Boryspil Airport", 14); s.text("3", 251, 37, 15, WHITE).f(WHITE, turn(chev(295, 12, 28, 7, 49), 295, 30, 90)).done()


def train(s, x, y, k):
    """Pictogram of sign 5.72 inside a white panel of its own units (x 9..63, y 12..68 there)."""
    P = lambda d: xf2(d, x, y, k)
    s.f(BLACK, P(poly((11, 17.5), (60, 17.5), (60, 26), (11, 21)))); s.s(BLACK, 1.2 * k, P(circ(17, 30.5, 6.2)))
    s.s(BLACK, 1.2 * k, P("M17 26L17 30.5L14.3 28.6"), "RR")


def xf2(d, x, y, k): return re.sub(r"(-?\d*\.?\d+) (-?\d*\.?\d+)", lambda m: "%.3f %.3f" % (x + float(m[1]) * k, y + float(m[2]) * k), d)


def loco(s, x, y, k):
    P = lambda d: xf2(d, x, y, k)
    s.s(BLACK, 1.5 * k, P("M46.5 30.5L36.5 35.5L47 40.5"), "BM")
    s.f(BLACK, P("M28.5 40.5L60 40.5L60 60L25 60Q19 58.5 16 54.5Q16.5 51 20 48Q24 42.5 28.5 40.5Z"))
    s.f(WHITE, P("M20.8 49Q24 43.5 28.5 42Q30.5 41.8 29.6 43.8L26.6 49Z"))
    for c in (44.5, 50, 55.5): s.f(WHITE, P(circ(c, 46, 2.5)))
    for c in (42.5, 53): s.f(WHITE, P(circ(c, 60, 3.9))); s.f(BLACK, P(circ(c, 60, 3.1)))
    s.f(BLACK, P(rect(11, 62.8, 60, 64)))


s = board("5.60", 332, 189, BLUE); s.f(WHITE, rect(4, 67, 328, 69)).f(WHITE, rect(3, 133, 329, 186, 6))
s.f(WHITE, chev(35, 15, 28, 8, 53)).f(WHITE, turn(chev(32, 83, 28, 8, 123), 32, 103, 270)).f(BLACK, turn(chev(32, 140, 28, 8, 180), 32, 160, 270))
shield(s, 70, 9, 50, 26, "М-06", RED); shield(s, 70, 36, 50, 26, "Е 417", GREEN); shield(s, 68, 88, 75, 27, "Т-14-18", BLUE)
town(s, 151, 32, "Львів", "Lviv", 17); town(s, 153, 98, "Дрогобич", "Drohobych", 17); s.text("ст. Стрий", 149, 166, 17)
for y, n, c in ((43, "73", WHITE), (108, "40", WHITE), (166, "2", BLACK)): s.text(n, 314, y, 18, c, a="r")
s.f(BLACK, rect(72, 142, 109, 178, 3)).f(WHITE, rect(73, 143, 108, 177, 2)); train(s, 67.5, 133.5, .64); loco(s, 67.5, 133.5, .64); s.done()

s = board("5.66", 332, 158, RED, 9, 14); s.put("5.67.1", [(4, (1, 2, 3, 4, 5))], 48, 38, 284, 120).done()
s = Sign("5.67.2", 1, 1); s.raw("5.67.1", [0, 1, 2, 3, (4, (1, 2, 3, 4, 5))]).raw("5.67.1", [(4, (0,))], lambda x, y: (
    17 + ((x - 16.9) + (y - 50)) * .7071, 50 + ((y - 50) - (x - 16.9)) * .7071)).done()
s = board("5.67.3", 356, 84, BLUE, 5); s.f(WHITE, rect(270, 2, 276, 82)).text("Т-25-01", 138, 60, 36, WHITE, a="c", width=216)
s.f(WHITE, turn(chev(312, 18, 42, 11, 66), 312, 42, 90)).done()

R = lambda l: l.replace("FFD42C06", RED)
NEW["5.70"] = [R(l) for l in SIGNS["5.70"]]

s = Sign("5.72", 70, 100, TALL); s.f(WHITE, rect(8.5, 12, 62.5, 68, 4.5)); train(s, 0, 0, 1); loco(s, 0, 0, 1); s.done()
s = Sign("5.73", 70, 100, TALL); s.f(WHITE, rect(8.5, 12, 62.5, 68, 4.5)); train(s, 0, 0, 1); s.put("5.45.1", [4, 5], 10.8, 42, 60.4, 64).done()

for code in ("5.74", "5.75"):
    s = Sign(code, 70, 100, TALL).f(WHITE, rect(6.5, 15, 64, 68, 2))
    arc = lambda r: f"M{35.5-r} 64.5L{35.5-r} 42C{35.5-r} {42-r*CAPK} {35.5-r*CAPK} {42-r} 35.5 {42-r}C{35.5+r*CAPK} {42-r} {35.5+r} {42-r*CAPK} {35.5+r} 42L{35.5+r} 64.5Z"
    out = poly((12.5, 64.5), (12.5, 29), (21.5, 19.5), (49.5, 19.5), (58.5, 29), (58.5, 64.5)); s.f(WHITE, out)
    for y in (42, 47.6, 53.2, 58.8): s.s(BLACK, .55, f"M12.5 {y}L58.5 {y}")
    for a in (14, 34, 52, 70, 83, 97, 110, 128, 146, 166):
        q = math.radians(a); s.s(BLACK, .55, f"M35.5 42L{35.5-40*math.cos(q):.2f} {42-40*math.sin(q):.2f}", clip=out)
    s.f(WHITE, arc(17.4)).s(BLACK, .7, out).s(BLACK, .55, arc(17.4)).f(BLACK, arc(15))
    if code == "5.75": slash(s, 5.5, 95, 65, 5.5, 5.5)
    s.done()

s = Sign("5.76", 70, 100, TALL).f(WHITE, rect(8.5, 12, 62.5, 68, 4.5)).f(BLACK, rect(15, 22.5, 40.5, 58, 2.2))
s.s(WHITE, 1.3, circ(33.5, 29, 4)).s(WHITE, 1.7, circ(26, 46, 6.2))
for x, a, b, w in ((42.6, 28.5, 50, 1.5), (45.6, 31, 47.5, 1.3), (48.8, 32, 49, 1.9)): s.f(BLACK, rect(x, a, x + w, b))
s.f(BLACK, rect(42.6, 50, 50.7, 51.6)).f(BLACK, rect(49.5, 35, 56.5, 47.5)).done()

s = Sign("5.78", 70, 100, TALL).f(WHITE, rect(8, 15, 62, 68, 2)).text("РАДІО", 35, 40, 11, a="c", width=44).text("RADIO", 35, 53.5, 8.6, a="c", width=37)
s.text("68.0", 35, 80, 10.5, WHITE, w=600, a="c", width=25).text("МГц", 35, 94, 10, WHITE, w=600, a="c", width=25).done()


def runner(s, x, y, k, flip=False):
    """Emergency-exit figure of 5.79.1 (runs to the left); (x, y) is its centre, units of that sign."""
    P = lambda d: re.sub(r"(-?\d*\.?\d+) (-?\d*\.?\d+)", lambda m: "%.3f %.3f" % (x + (float(m[1]) - 65) * k * (-1 if flip else 1), y + (float(m[2]) - 57) * k), d)
    s.f(WHITE, P(circ(52.5, 31, 5.4)))
    s.f(WHITE, P("M55 39Q57.5 34.5 62 34.5L74 34.5Q76 34.5 77.3 36L84.5 45.5Q85.5 48.5 82.5 49.2Q80.5 49.3 79.5 48L72.5 40.5L66.5 40.5L72 54.5Q72.5 58 69 60.5L56.5 67.5L56.5 85Q56 88 53 88Q50.5 88 50.3 85L50.3 65.5Q50.5 63 52.5 61.8L61.5 56.5Z"))
    s.s(WHITE, 5.4 * k, P("M42.6 49.4L51.8 55.6L56 46.5"), "RM").s(WHITE, 5.4 * k, P("M68 65L74.5 72L88 62"), "RM")


def exit_board(code, w, h, left, right):
    """Green board with pointed white ends; [left], [right]: length of the point or 0."""
    s = Sign(code, w, h); m = .5
    o = [(left, 0), (w - right, 0)] + ([(w, h / 2)] if right else []) + [(w - right, h), (left, h)] + ([(0, h / 2)] if left else [])
    s.f(WHITE, poly(*o)).s(BLACK, .45, poly(*[(min(max(a, .2), w - .2), min(max(b, .2), h - .2)) for a, b in o]), "BR")
    g = [(left or 1.3, 1.3), (w - (right or 1.3), 1.3)] + ([(w - 13 * right / 33, h / 2)] if right else []) + [(w - (right or 1.3), h - 1.3), (left or 1.3, h - 1.3)] + ([(13 * left / 33, h / 2)] if left else [])
    return s.f(GREEN, poly(*g))


s = Sign("5.79.1", 100, 100, ("5.18", [0, 1])).f(GREEN, rect(4, 4, 96, 96, 4)).f(WHITE, rect(9, 12, 35, 88)); runner(s, 65, 57, 1); s.done(); mirror("5.79.1", "5.79.2")
for code, t in (("5.80.1", "100м"), ("5.80.2", "150м")):
    L = code == "5.80.1"; X = (lambda a: a) if L else (lambda a: 100 - a)
    s = exit_board(code, 100, 32.5, 33 * L, 33 * (not L)); s.f(WHITE, rect(min(X(35), X(45)), 5, max(X(35), X(45)), 27.5)); runner(s, X(86.5), 17, .33, not L)
    a = chev(61, 6, 5.6, 1.6, 27); s.f(WHITE, turn(a, 61, 16.5, -90)) if L else s.f(WHITE, turn(chev(39, 6, 5.6, 1.6, 27), 39, 16.5, 90))
    s.text(t, X(61), 27.5, 5.6, WHITE, w=600, a="c", width=20).done()
s = exit_board("5.81", 179, 45, 33, 33)
for a in (36, 132): s.f(WHITE, rect(a, 7.5, a + 11, 38))
runner(s, 89, 21.5, .48); s.f(WHITE, turn(chev(64, 11, 9, 2.3, 33), 64, 22, -90)).f(WHITE, turn(chev(115, 11, 9, 2.3, 33), 115, 22, 90))
s.text("100м", 64, 37, 7.4, WHITE, w=600, a="c", width=22).text("50м", 115, 37, 7.4, WHITE, w=600, a="c", width=18).done()

for code in ("5.83.1", "5.83.2"):
    s = board(code, 100, 27, BLUE, 1); s.f(WHITE, rect(6.3, 3.5, 26, 23.3, 1)).f(BLACK, poly((11, 4.7), (21, 4.7), (25, 22.3), (7.5, 22.3)))
    for a, b in ((5, 8.5), (9.5, 13), (18.5, 22.3)): s.f(WHITE, rect(15.7, a, 16.5, b))
    for x, y, n, r in ((12.2, 18, "5", 3.1), (20.2, 15.5, "10", 3.1)): s.f(WHITE, circ(x, y, r)).text(n, x, y + 1.35, 2.7, a="c")
    s.text("ПЛАТНА ДОРОГА", 62.5, 11.5, 5.2, WHITE, w=600, a="c", width=62).text("TOLL ROAD", 62.5, 21, 5.2, WHITE, w=600, a="c", width=40)
    if code == "5.83.2": slash(s, 2, 25.5, 98, 1.6, 1.6)
    s.done()
for code, h, rows in (("5.84", 19.3, [("ПРИКОРДОННА СМУГА", 12.4, 87)]), ("5.85", 19.3, [("ПРИКОРДОННА СМУГА", 12.4, 87)]),
                      ("5.86", 28.5, [("КОНТРОЛЬОВАНИЙ", 12.2, 70), ("ПРИКОРДОННИЙ РАЙОН", 22.5, 88)]), ("5.87", 28.5, [("КОНТРОЛЬОВАНИЙ", 12.2, 70), ("ПРИКОРДОННИЙ РАЙОН", 22.5, 88)])):
    s = board(code, 100, h, BLUE, 1)
    for t, y, w in rows: s.text(t, 50, y, 6, WHITE, w=600, a="c", width=w)
    if code in ("5.85", "5.87"): slash(s, 2, h - 1.7, 98, 1.7, 1.6)
    s.done()

Sign("5.88", 322, 322, SQ).put("4.14", [3], 47, 168, 272, 300, color=WHITE).f(WHITE, chev(160, 33, 106, 16, 150)).done()
slash(Sign("5.89", 322, 322, SQ).put("4.14", [3], 44, 94, 272, 228, color=WHITE), 24, 298, 298, 24, 30).done()
for code in ("5.94.1", "5.94.2"):
    s = board(code, 322, 288, BLUE, 12, 18).f(WHITE, rect(159, 10, 166, 278)).put("4.14", [3], 20, 54, 146, 124, color=WHITE)
    s.f(WHITE, turn(chev(85, 156, 82, 21, 256), 85, 206, 180)).f(WHITE, up(239, 105, 126, 92, 43, 276))
    if code == "5.94.2": slash(s, 28, 258, 294, 30, 31)
    s.done()

# ---- 6. Service ----
Sign("6.7.6", 1, 1, ("6.7.5", range(6))).raw("6.7.5", range(6, 10), color={BLACK: GAS}).done()
s = Sign("6.7.7", 70, 100, ("6.7.5", [0, 1, 2, 3, 7]))
s.put("6.7.5", [4, 5], 45, 21, 61, 53.5).f(WHITE, rect(34, 25, 52.6, 60)).put("6.7.2", [4, 5], 35, 26.5, 51, 59, color={"FF4FB2FD": GAS})
s.f(WHITE, rect(24, 30, 42.4, 64)).put("6.7.5", [6, 8, 9], 9, 31, 41.4, 64).done()


def caravan(s, x, y, k):
    """Caravan of 6.19; its own units: x 12..53, y 29..55."""
    P = lambda d: xf2(d, x, y, k)
    s.f(BLACK, P("M21 29.5L44 29.5Q53 31 53 39L53 46Q53 50.5 48.5 50.5L17 50.5Q12.5 50 12.5 46L12.5 40Q13 31 21 29.5Z"))
    s.s(WHITE, .7 * k, P("M21 50.5L21 36Q21 33.5 23.5 33.5L25 33.5Q27.5 33.5 27.5 36L27.5 50.5")).f(WHITE, P(rect(22, 35, 26.5, 39.5, .8))).f(WHITE, P(rect(34.5, 35, 45.5, 39.5, .8)))
    s.f(WHITE, P(circ(33, 51, 3.9))).f(BLACK, P(circ(33, 51.3, 3.2)))
    for a in (16, 48.5): s.f(BLACK, P(rect(a, 50, a + .9, 54.5)))
    s.f(BLACK, P(rect(12.5, 53.8, 53, 55)))


s = Sign("6.19", 65, 100, ("6.19", [0, 1, 2, 3])); caravan(s, 0, -1.5, 1); s.done()
s = Sign("6.20", 66, 100, ("6.20", [0, 1, 2, 3])); s.put("6.18", [4], 16, 16, 50, 41.5); caravan(s, 33 - 32.75 * .83, 19, .83); s.done()

# ---- 7. Plates ----
P = lambda code: Sign(code, 100, 51, PLATE)
s = P("7.2.7").f(BLACK, rect(49.7, 1, 50.4, 50)).f(BLACK, poly((5, 34.5), (18, 28), (18, 31), (82, 31), (82, 28), (95, 34.5), (82, 41), (82, 38), (18, 38), (18, 41)))
for x in (30, 71): s.text("10м", x, 24.5, 13, a="c", width=28)
s.done()
P("7.5.9").f(BLACK, "M13 9L40.5 9L40.5 15L30.5 15L30.5 44.5L23 44.5L23 15L13 15Z").f(BLACK, rect(46, 9, 53.5, 44.5)).f(BLACK,
    "M59 9L72 9Q82.5 9.5 82.5 18.5Q82.5 25.5 75.5 28Q78 29.5 80 33L87 44.5L78.5 44.5L72.5 34Q70.5 30.5 67.5 30.5L66.5 30.5L66.5 44.5L59 44.5ZM66.5 14.8L66.5 24.8L70 24.8Q75 24.3 75 19.7Q75 15 70 14.8Z", eo=1).done()
CAR = [2, 3]
CLIP = rect(1.6, 1.6, 98.4, 49.4, 3.6)
P("7.6.4").put("7.5.3", CAR, 5.5, 18, 47.5, 38.5, flip=True).f(BLACK, poly((0, 38.5), (52, 38.5), (52, 32.5), (100, 32.5), (100, 51), (0, 51)), CLIP).done()
P("7.6.6").put("7.5.3", CAR, 53.5, 12, 95.5, 32.5, flip=True).f(BLACK, poly((0, 38.5), (52, 38.5), (52, 32.5), (100, 32.5), (100, 51), (0, 51)), CLIP).done()
s = P("7.6.5"); c = s.T(48, 27.5); i0 = len(s.ops); s.put("7.5.3", CAR, 25, 15.5, 71, 38, flip=True)
a = math.radians(-7.5)
s.ops[i0:] = [(lambda h, d, _: " ".join(h) + " " + xf(d, lambda x, y: (c[0] + (x - c[0]) * math.cos(a) - (y - c[1]) * math.sin(a), c[1] + 1 + (x - c[0]) * math.sin(a) + (y - c[1]) * math.cos(a))))(*split(l)) for l in s.ops[i0:]]
s.f(BLACK, poly((0, 41), (50, 41), (50, 37), (100, 37), (100, 51), (0, 51)), CLIP).done()
s = Sign("7.18", 100, 51); s.raw("7.18", [0, 1, 2, 3, 4, 5]).s(RED, 7.4, "M0 50.5L100 1", clip=CLIP).done()
s = P("7.23").put("7.5.3", CAR, 7, 11, 69, 40.5)
s.s(BLACK, 1.8, "M67 30.3L72.3 30.3L72.3 22.5L77 22.5", "BM").f(BLACK, "M76 20Q78 17 84 16.8L84 28.8Q78 28.5 76 25.5Z").f(BLACK, rect(84, 18.2, 93, 20)).f(BLACK, rect(84, 25.4, 93, 27.2)).done()
s = P("7.24").f(BLACK, rect(7, 38.5, 92.5, 41.8))
s.f(BLACK, "M0 23.5L30 23.5L30 34L0 34Z", CLIP).f(WHITE, circ(21, 34, 5.9)).f(BLACK, circ(21, 34, 5)).f(WHITE, circ(21, 34, 3.4))
s.s(BLACK, 2, "M26 24L26 9").s(BLACK, 1.2, "M3 24L26 12.5").s(BLACK, 1.8, "M26 12L42.5 29.5L51 29.5", "BM")
c = s.T(63, 25); i0 = len(s.ops); s.put("7.5.3", CAR, 40.5, 14.2, 85.5, 35.8); a = math.radians(15)
s.ops[i0:] = [(lambda h, d, _: " ".join(h) + " " + xf(d, lambda x, y: (c[0] + (x - c[0]) * math.cos(a) - (y - c[1]) * math.sin(a), c[1] + (x - c[0]) * math.sin(a) + (y - c[1]) * math.cos(a))))(*split(l)) for l in s.ops[i0:]]
s.done()
s = P("7.26").text("01.10 – 01.05", 51.5, 16, 9.6, a="c", width=66)
s.f(BLACK, "M4.5 43.5L4.5 34.5L6.5 33L10 36L10 28L15 21L19.5 28L19.5 36L25 36L25 33L29 30L32.5 34L34.5 24L37.5 31L37.5 33.5L41.5 33L41.5 43.5Z").f(RED, poly((5, 43.5), (13, 43.5), (41.5, 20.8), (33.5, 20.8)))
s.f(BLACK, rect(46.5, 41.8, 98, 43.5), CLIP).f("FFFFF500", poly((49.5, 41.6), (78.5, 31), (78, 37.5), (72.5, 41.6))).s(BLACK, .4, poly((49.5, 41.6), (78.5, 31), (78, 37.5), (72.5, 41.6)))
s.s(BLACK, 1.3, "M54.5 22Q62.5 22 62.5 27Q62.5 32 54.5 32Q52.3 27 54.5 22Z")
for q in range(4): s.s(BLACK, .9, f"M46.5 {24+q*2.9}L52 {22.8+q*2.9}")
s.f(BLACK, "M78.5 32.5Q80 29.5 89 28.8L98 21.5L98 39.5L79.5 39.5Q78 38 78.5 32.5Z", CLIP).f(WHITE, "M92.5 28.5L98 24L98 28.5Z").f(WHITE, circ(86.5, 37.5, 5)).f(BLACK, circ(86.5, 37.5, 4.2)).f(WHITE, circ(86.5, 37.5, 2.6)).done()
s = P("7.28.1").f(BLACK, rect(4.5, 23, 18, 27)).f(BLACK, rect(9.2, 18, 13.3, 32)).text("METRO", 21, 34, 17.5, width=75).done()
for code, src, idx, box in (("7.28.2", "7.5.4", [2, 3], (29.5, 9.5, 93.5, 41.5)), ("7.28.4", "5.46.1", [4, 5, 6, 7, 8, 9], (30.5, 3, 93, 44.5))):
    P(code).f(BLACK, rect(7, 22.5, 25.5, 28.3)).f(BLACK, rect(13.3, 15.5, 19.2, 35)).put(src, idx, *box).done()
P("7.28.3").f(BLACK, rect(7, 23, 25.5, 28.8)).f(BLACK, rect(13.3, 16, 19.2, 35.5)).put("7.5.4", [2, 3], 30.5, 12, 94.5, 43.5).put("5.47.1", [(5, (5,))], 40, 3.5, 58, 13.5).done()
BIKE = [(2, (1, 2, 3, 4, 5, 6))]
CH = lambda x, y0, y1: chev(x, y0, 17, 3.6, y1)
DN = lambda x, y0, y1: turn(chev(x, y0, 17, 3.6, y1), x, (y0 + y1) / 2, 180)
P("7.29.2").put("7.29.1", BIKE, 26, 11, 75, 42).f(BLACK, DN(14.5, 5, 46.5)).f(BLACK, CH(86, 5, 46.5)).done()
s = P("7.29.3").put("7.29.1", BIKE, 26, 11, 75, 42).f(BLACK, DN(14.5, 5, 46.5)).f(BLACK, CH(86, 5, 46.5))
s.s(RED, 2, "M77.5 22L94.5 38.5M94.5 22L77.5 38.5").done()
H = lambda y, left: turn(chev(50, 20, 8, 1.7, 80), 50, 50, -90 if left else 90).replace("", "")
HA = lambda y, left: re.sub(r"(-?\d*\.?\d+) (-?\d*\.?\d+)", lambda m: "%s %.3f" % (m[1], float(m[2]) - 50 + y), H(y, left))
P("7.29.4").put("7.29.1", BIKE, 25.5, 6, 75, 36.5).f(BLACK, HA(42.8, 0)).done()
P("7.29.5").put("7.29.1", BIKE, 25.5, 6, 75, 36.5).f(BLACK, HA(42.8, 1)).done()
P("7.29.6").put("7.29.1", BIKE, 25.5, 4, 75, 33).f(BLACK, HA(36, 0)).f(BLACK, HA(43.5, 1)).done()

# ---- shared colours of the annex ----
SIGNS.update(NEW)
key = lambda c: [int(q) for q in c.split(".")]
for c, L in SIGNS.items():
    L = [l.replace(" FF04AE67 ", f" {GREEN} ").replace(" FF4FB2FD ", f" {GAS} ") for l in L]
    if c[0] == "1" or c == "7.27": L = [l.replace(" FFFFDF00 ", f" {YEL} ").replace(" FFFFCC00 ", f" {YEL} ") for l in L]
    if c in ("5.27.1", "5.27.2", "5.63"): L = [l.replace(" FFFFF500 ", f" {GOLD} ").replace(" FFFFDF00 ", f" {GOLD} ") for l in L]
    if c.startswith("5.64"): L = [l.replace(" FFFFDF00 ", f" {YEL} ") for l in L]
    SIGNS[c] = L
open(SRC, "w", encoding="utf-8").write("\n".join(l for c in sorted(SIGNS, key=key) for l in SIGNS[c]) + "\n")
print(len(NEW), "signs rewritten,", len(SIGNS), "in all")
