"""Signs and devices of the ГСЦ question pictures that core:art has no exact vector for: other numbers («8т», «500 м»),
identification signs of vehicles, traffic lights, older drawings. Each is drawn by hand as SVG over the original (same
layout, text and colours; the numbers in the code are per cent of the width of the original), with the official
ДСТУ 4100 paths (tools/signs/official_svg.py) wherever the original uses them. Nothing is traced and nothing is added.

    python3 tools/content/redraw/custom.py /tmp/allsigns /tmp/fonts   # → /tmp/allsigns/K_<name>.png

/tmp/fonts holds the woff2 files of npm @fontsource/overpass (OFL); needs node + playwright.
"""
import json
import math
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, "../../signs"))
import official_svg as off  # noqa: E402

RED, BLUE, OLD_BLUE, GREEN, YEL = "#da251d", "#005da2", "#0f6fb0", "#04ae67", "#ffed00"
BLACK = "#0b0b0b"
K = {}


def path_of(code, i):
    body = off.OPS[code][i].partition(" | ")[0]
    return body.split(" ", 3)[3]


def bbox(d):
    n = [float(x) for x in re.findall(r"-?\d+\.?\d*", d)]
    return min(n[::2]), min(n[1::2]), max(n[::2]), max(n[1::2])


def put(code, idx, x0, y0, x1=None, y1=None, fill=None, subs=None):
    """Official paths [idx] of [code] moved so that their common box starts at x0, y0 and ends at x1 (or y1)."""
    ds = [path_of(code, i) for i in idx]
    if subs is not None:
        ds = ["M" + "M".join([s for s in ds[0].split("M") if s][a] for a in subs)]
    bs = [bbox(d) for d in ds]
    a, b, c, e = min(q[0] for q in bs), min(q[1] for q in bs), max(q[2] for q in bs), max(q[3] for q in bs)
    k = (x1 - x0) / (c - a) if x1 is not None else (y1 - y0) / (e - b)
    cols = [fill or off._color(off.OPS[code][i].split(" ")[1])[0] for i in idx]
    return f'<g transform="translate({x0 - a * k:.3f} {y0 - b * k:.3f}) scale({k:.4f})">' + "".join(
        f'<path d="{d}" fill="{f}"/>' for d, f in zip(ds, cols)) + "</g>"


def sign(code, idx=None):
    """The official sign in its 100 × 100 box; idx picks some of its layers."""
    ops = off.OPS[code]
    if idx is None:
        return off.fragment(code)
    keep = [ops[i] for i in idx]
    off.OPS["tmp"] = keep
    return off.fragment("tmp")


def svg(name, w, h, body, x=0, y=0):
    K[name] = (w, h, f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="{x} {y} {w} {h}" width="{800 if w >= h else 800 * w / h:.1f}">{body}</svg>')


def rect(x, y, w, h, fill="none", rx=0.0, stroke=None, sw=0.0, extra=""):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{rx}" fill="{fill}"{s} {extra}/>'


def circ(x, y, r, fill="none", stroke=None, sw=0.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}"{s}/>'


def poly(pts, fill=BLACK, stroke=None, sw=0.0):
    s = f' stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="round"' if stroke else ""
    return f'<polygon points="{pts}" fill="{fill}"{s}/>'


def line(d, stroke=BLACK, sw=1.0, cap="butt", join="miter", fill="none", extra=""):
    return f'<path d="{d}" fill="{fill}" stroke="{stroke}" stroke-width="{sw}" stroke-linecap="{cap}" stroke-linejoin="{join}" {extra}/>'


def text(x, y, s, size, fill=BLACK, weight=700, anchor="middle", length=None, font="Ovp"):
    ln = f' textLength="{length}" lengthAdjust="spacingAndGlyphs"' if length else ""
    return f'<text x="{x}" y="{y}" font-family="{font}" font-size="{size}" font-weight="{weight}" fill="{fill}" text-anchor="{anchor}"{ln}>{s}</text>'


def board(w, h, fill, r=6.0, edge=BLACK, rim="#fff"):
    """Coloured board with the white rim and the thin black outer line of a blue or green sign."""
    return rect(.4, .4, w - .8, h - .8, rim, r, edge, .8) + rect(2.2, 2.2, w - 4.4, h - 4.4, fill, r - 1.6)


def plate(w, h, r=6.0, sw=2.0):
    return rect(sw / 2, sw / 2, w - sw, h - sw, "#fff", r, BLACK, sw)


# --- warning triangles, prohibitory circles -------------------------------------------------------------------------
TRI = sign("1.6", [0, 1, 2])
svg("shypy", 100, 88, TRI + line("M36.5 55V77H64.5V55M50.5 55V77", sw=6.2), 0, 6)
svg("novice", 100, 88, TRI + line("M39.5 50V77M58.5 50V77M39.5 63.5H58.5", sw=6.4), 0, 6)


# 5.27.2 as the bank shows it: lemon field, solid arrow
svg("narrow", 65.6, 98, sign("5.27.2", [0, 1, 2, 3, 6, 7]).replace("#F8D731", "#FFF500")
    + '<path d="M42.43 40.95L45.87 44.19L41.14 48.78L36.58 53.33L30.35 59.43C29.34 60.42 28.46 61.54 27.77 62.76C27.1 63.93 26.47 65.32 26.47 66.38L26.47 68.24L26.54 96.97L32.27 96.97L32.27 68.19C32.27 68.19 32.27 67.2 32.81 65.98C33.21 65.06 33.96 64.04 35.01 63.04C35.77 62.31 36.55 61.4 37.37 60.56C39.16 58.71 40.84 57.03 40.84 57.03L49.67 47.78L49.75 47.86L52.98 51.39L57.17 36.92Z" fill="#000"/>', 17.2, 1)
svg("lim70", 100, 100, sign("3.29", [0, 1, 2, 3]) + text(50, 67.6, "70", 50, weight=700, length=54))
svg("truck8", 100, 100, sign("3.3") + text(55, 53, "8", 17, "#fff", 600) + text(64.5, 53, "т", 12.5, "#fff", 600))
svg("yellow50", 100, 103, rect(.8, .8, 98.4, 101.4, "#fff200", 7, BLACK, 1.6)
    + f'<g transform="translate(5.5 6.5) scale(.89)">{sign("3.29")}</g>')
svg("yellowzone50", 100, 155, rect(.8, .8, 98.4, 153.4, "#fff200", 7, BLACK, 1.6)
    + put("3.31", [3], 23, 12, 77) + f'<g transform="translate(5.5 45) scale(.89)">{sign("3.29")}</g>')

# --- single red-white chevrons, reflective boards --------------------------------------------------------------------
CHEV = rect(.4, .4, 99.2, 80.2, "#fff", 0, "#777", .8) + "".join(
    poly(p, RED) for p in ("5,4 16,4 51,40.5 16,76.5 5,76.5", "57,4 94.5,4 94.5,40.5 92,40.5", "94.5,40.5 94.5,76.5 52,76.5 92,40.5"))
svg("chevron_r", 100, 81, CHEV)
svg("chevron_l", 100, 81, f'<g transform="matrix(-1 0 0 1 100 0)">{CHEV}</g>')


def stripes(w, h, step, thick, slope=1):
    o = f'<clipPath id="s"><rect width="{w}" height="{h}"/></clipPath><g clip-path="url(#s)">'
    x = -h
    while x < w + h:
        a, b = (x, x + h) if slope > 0 else (x + h, x)
        o += poly(f"{b},0 {b + thick},0 {a + thick},{h} {a},{h}", "#dd1f26")
        x += step
    return o + "</g>"


svg("stripes", 100, 100, rect(0, 0, 100, 100, "#fff") + stripes(100, 100, 24.4, 12.6))
for side, slope in (("l", 1), ("r", -1)):
    svg(f"stripes_{side}", 100, 19, rect(0, 0, 100, 19, "#fff") + stripes(100, 19, 28.500, 13, slope) + rect(.5, .5, 99, 18, "none", 0, "#111", 1))
svg("orange", 100, 45, rect(1.2, 1.2, 97.6, 42.6, "#f08019", 0, "#2b1e10", 2.4))
svg("taxi", 100, 40, "".join(rect(x, y, 20, 20, "#000") for x, y in ((0, 0), (40, 0), (80, 0), (20, 20), (60, 20))))

# --- identification signs of vehicles ----------------------------------------------------------------------------------
svg("deaf", 100, 100, circ(50, 50, 49, "#fff200", "#111", 2) + circ(29, 35, 14, "#000") + circ(71, 35, 14, "#000") + circ(50.5, 72, 14, "#000"))
svg("doctor", 100, 100, rect(0, 0, 100, 100, "#22a7e0") + circ(50, 50, 41.5, "#1fa04b", "#fff", 1.6)
    + rect(41, 23, 18, 54, "#fff") + rect(23, 41, 54, 18, "#fff"))
svg("k", 100, 100, rect(0, 0, 100, 100, RED) + rect(11, 11, 78, 78, "#fff200")
    + rect(30, 22, 12, 56, "#111") + poly("42,48 59,22 73.5,22 55,49.5 75,78 60,78 42,53.5", "#111"))
svg("kids", 100, 100, rect(0, 0, 100, 100, RED) + rect(11, 11, 78, 78, "#fff200") + put("1.33", [3, 4, 5, 6], 15.5, 22, 85))
svg("invalid", 100, 100, board(100, 100, BLUE, 7) + circ(38.5, 15.5, 7.6, "#fff")
    + line("M39.5 22V54H63L76.5 78L84 74.5", "#fff", 7.4, join="round") + line("M40 38.5H58", "#fff", 5.6)
    + line("M33.5 41.5A23.5 23.5 0 1 0 63 71", "#fff", 5.6))

# --- dangerous goods -----------------------------------------------------------------------------------------------------
FLAME = ('<path d="M41 47.5C34.5 44.5 33 38.500 35.5 31C36.6 33.2 38 34.200 39.300 34.4C38.600 29.500 40.500 26 42.500 23C43.2 25.500 44.300 27 45.700 27.600'
         'C45.800 21.500 48.300 17.500 52 14.500C51.600 19 54.200 21.200 55.600 25.400C57 24.500 57.700 23 57.800 21.500C60.800 25.500 61.500 29.500 60.800 34'
         'C62.200 33.600 63.400 32.500 64 30.500C66.800 38 65.500 44.500 59.500 47.500C60.500 44 59.500 41 57.500 38.500C56.900 40.500 56 41.300 55 41.500'
         'C55 37.500 53 34.500 50.500 32.500C50.500 36.500 47.500 38 46.600 41.300C45.500 41 44.800 40.200 44.500 38.800C41.500 41.500 40.600 44.500 41 47.500Z" fill="#111"/>')
svg("flame", 100, 100, poly("50,.5 99.5,50 50,99.5 .5,50", "#c8202a") + poly("50,8 92,50 50,92 8,50", "#e8202c", "#3a0b0d", 1.2)
    + FLAME + rect(37, 47.8, 26, 2, "#111"))
svg("adr", 100, 75, rect(1.8, 1.8, 96.4, 71.4, "#ee7f22", 0, "#1c140c", 3.6) + rect(0, 36, 100, 3.4, "#1c140c")
    + text(50, 30.7, "33", 31.5, "#1c140c", 700, length=33) + text(50, 66.500, "1203", 31.5, "#1c140c", 700, length=66))

# --- lanes ------------------------------------------------------------------------------------------------------------------


def up(x, top, bottom, head=9.5, hh=16.0, w=7.0):
    return poly(f"{x},{top} {x + head},{top + hh} {x + w / 2},{top + hh} {x + w / 2},{bottom} {x - w / 2},{bottom} {x - w / 2},{top + hh} {x - head},{top + hh}", "#fff")


def dashes(x, y0, y1, on, gap, w=1.9):
    o, y = "", y0
    while y < y1:
        o += rect(x - w / 2, y, w, min(on, y1 - y), "#fff")
        y += on + gap
    return o


def speed(x, y, r, s, ring):
    return circ(x, y, r, "#fff" if ring else BLUE, RED if ring else "#fff", 1.5) + text(
        x, y + r * .5, s, r * 1.38, "#111" if ring else "#fff", 700 if ring else 600, length=r * (1.55 if len(s) == 3 else 1.2))


svg("lane50", 100, 71, board(100, 71, BLUE, 5) + up(25, 6, 68.8) + up(75, 6, 68.8) + dashes(52, 2.2, 68.8, 5.6, 2.2) + speed(26, 44.5, 11.2, "50", False))
svg("lanes9050", 100, 59, board(100, 59, BLUE, 4) + up(17.5, 7, 56.8, 7.2, 12, 5) + up(49.5, 7, 56.8, 7.2, 12, 5)
    + line("M49.5 56.500L82.5 34.500V18", "#fff", 5) + poly("82.500,7 89.700,19 75.300,19", "#fff")
    + dashes(33.5, 2.2, 56.8, 4.4, 1.8, 1.1) + dashes(66, 2.2, 24, 4.4, 1.8, 1.1)
    + speed(17.5, 36, 8.6, "90", False) + speed(49.5, 36, 8.6, "50", False))
svg("lanes1008050", 100, 50, board(100, 50, BLUE, 4) + "".join(
    up(x, 5, 47.8, 6.4, 11.5, 5) + speed(x, 30.5, 7, s, True) for x, s in ((16.5, "100"), (50, "80"), (83.5, "50")))
    + dashes(33.4, 2.2, 47.8, 4.4, 1.8, 1.2) + dashes(66.8, 2.2, 47.8, 4.4, 1.8, 1.2))
MERGE = (poly("28,8 43,36.500 34,36.500 34,97.500 21.500,97.500 21.500,36.500 13,36.500", "#fff")
         + '<path d="M42 8.500L72.500 16L66.700 22.500L78 34.500Q82 38.500 82 44V97.500H69.500V47Q69.500 44.500 67.500 42.500L58 32L51.500 37.500Z" fill="#fff"/>'
         + rect(47.8, 56, 5, 13, "#fff") + rect(47.8, 74, 5, 13, "#fff") + rect(47.8, 91.500, 5, 6.300, "#fff"))
svg("merge_l", 100, 100, board(100, 100, BLUE, 7) + MERGE)
svg("merge_r", 100, 100, board(100, 100, BLUE, 7) + f'<g transform="matrix(-1 0 0 1 100 0)">{MERGE}</g>')
svg("roadworks", 100, 149, rect(.8, .8, 98.4, 147.4, "#ffdf00", 5, BLACK, 1.6) + rect(43.5, 4, 12, 45, "#000") + rect(43.5, 101, 12, 44.5, "#000")
    + line("M22.500 4V108", "#000", 6.500) + poly("10,95 22.500,103 35,95 35,99 22.500,116.500 10,99", "#000")
    + line("M77 145.500V98L46 67", "#000", 6.500) + poly("39.500,60 62.500,60 57,66 48,66 46,68.500 46,77 39.500,83.500", "#000")
    + circ(75.5, 26, 14.8, "#fff", RED, 3.2))

BUS = "".join(poly(p, "#fff") for p in ("4,23 65,23 65,13 91,26 65,39 65,29 4,29", "61,72 79,72 79,64.500 94.500,75 79,85.500 79,78 61,78"))
svg("bus_r", 100, 100, board(100, 100, BLUE, 7) + rect(2.200, 48.5, 95.600, 3, "#fff") + BUS
    + '<path d="M2.200 59.500H42Q46 59.500 47.500 63L51.500 72.500Q52 74 52 76V84.500H44A7.500 7.500 0 0 0 29 84.500H2.200Z" fill="#fff"/>'
    + "".join(rect(x, 63, w, 9, BLUE) for x, w in ((3.500, 7), (13, 9), (24.500, 9))) + poly("36.500,63 42.500,63 46.500,72 36.500,72", BLUE)
    + circ(36.500, 85, 5, BLUE, "#fff", 2.600))

# Two lanes down, one up: 5.17.1 turned upside down.
svg("lanes_ddu", 100, 52, f'<g transform="rotate(180 50 50)">{sign("5.17.1")}</g>', 0, 24)

# --- plates and service signs --------------------------------------------------------------------------------------------------
svg("m500", 100, 50, sign("7.1.1", [0, 1]) + text(43, 58.4, "500", 25, weight=600, length=44) + text(77, 58.4, "м", 21, weight=600), 0, 25)


svg("hours1730", 100, 50, sign("7.1.1", [0, 1]) + text(14, 58, "8.", 25, length=15, anchor="start") + text(29.500, 52.500, "00", 15.5, length=17, anchor="start")
    + rect(48, 49, 6, 2.700, "#000") + text(55, 58, "17.", 25, length=20, anchor="start") + text(72.500, 52.500, "30", 15.5, length=16.5, anchor="start"), 0, 25)
svg("hours830", 100, 50, sign("7.1.1", [0, 1]) + put("7.4.7", [7], 20, 30, 80) + text(11, 67.500, "8.", 25, length=15, anchor="start")
    + text(26.500, 62, "30", 15.5, length=17, anchor="start") + rect(47, 58.500, 6, 2.700, "#000") + text(56, 67.500, "9.", 25, length=15, anchor="start")
    + text(72, 62, "30", 15.5, length=17, anchor="start"), 0, 25)
svg("plusbus", 100, 50, sign("7.1.1", [0, 1]) + rect(8, 48, 17, 4.6, "#000") + rect(14.2, 41.8, 4.6, 17, "#000") + put("7.5.4", [2, 3], 31, 34.5, 93), 0, 25)


def curb(edge, car):
    """7.6.x of the bank: the car of 7.5.3 from the side, before the kerb, on it, or partly on it."""
    x0, y0, x1 = car
    return (sign("7.1.1", [0, 1]) + f'<path d="M2 66.500H{edge}V62.800H98V69Q98 73.500 93.500 73.500H6.500Q2 73.500 2 69Z" fill="#000"/>'
            + put("7.5.3", [2, 3], x0, y0, x1))


svg("curb_low", 100, 50, curb(67, (6.5, 37.6, 65)), 0, 25)
svg("curb_up", 100, 50, curb(36.5, (36.5, 33.7, 95)), 0, 25)

CAM = rect(18, 21, 34, 46, "#000", 3) + circ(41.7, 29.5, 5, "#000", "#fff", 1.8) + circ(32, 52, 8.4, "#000", "#fff", 2.4)
svg("camera", 100, 141, board(100, 141, BLUE, 7) + rect(11.500, 16, 78, 80, "#fff", 6)
    + f'<g transform="translate(3 11)">{CAM}' + rect(55, 31, 4, 30, "#000") + rect(60.500, 32.500, 3.200, 27, "#000") + rect(65, 34, 2.600, 24, "#000")
    + poly("67.500,40 71,40 71,36.500 77,36.500 77,55.500 71,55.500 71,52 67.500,52", "#000") + "</g>")


def tunnel():
    cx, cy, r0, r1 = 50, 66.5, 21.5, 32.5
    o = f'<path d="M{cx - r1} 95.500V56L31 35L38 26H62L69 35L{cx + r1} 56V95.500Z" fill="#fff" stroke="#000" stroke-width="1.500"/>'
    o = f'<path d="M{cx - r1} 95.500V{cy - 8}Q{cx - r1} 26 {cx} 26Q{cx + r1} 26 {cx + r1} {cy - 8}V95.500Z" fill="#fff" stroke="#000" stroke-width="1.600"/>'
    for a in range(-80, 81, 20):
        t = math.radians(a - 90)
        o += line(f"M{cx + r0 * math.cos(t):.1f} {59 + r0 * math.sin(t):.1f}L{cx + r1 * math.cos(t):.1f} {59 + r1 * math.sin(t):.1f}", "#000", 1.4)
    for y in (68.500, 75.500, 82.500, 89.500):
        o += line(f"M{cx - r1} {y}H{cx - r0}M{cx + r0} {y}H{cx + r1}", "#000", 1.4)
    return o + f'<path d="M{cx - r0} 95.500V58.500A{r0} 21 0 0 1 {cx + r0} 58.500V95.500Z" fill="#000" stroke="#fff" stroke-width="1.200"/>'


svg("tunnel", 100, 148, board(100, 148, OLD_BLUE, 6) + rect(11, 18, 78, 84, "#fff", 2) + tunnel())
svg("busstation", 100, 141, board(100, 141, BLUE, 7) + rect(11.500, 16, 78, 80, "#fff", 6)
    + poly("15.500,25 85.500,25 85.500,36.500 15.500,28.500", "#000") + circ(24, 43, 8.6, "#fff", "#000", 1.6)
    + line("M24 37.500V43.500H20", "#000", 1.6) + put("7.5.4", [2, 3], 15.5, 59.5, 85.5))
svg("tow", 100, 50, sign("7.1.1", [0, 1]) + rect(8, 63.500, 84, 2.800, "#000")
    + line("M2 49L24.500 35L40 53.500H50" , "#000", 2.2) + line("M25 33V48", "#000", 3) + poly("2,46 19,45 19,47.500 32,47.500 32,53 29,57.500 2,57.500", "#000")
    + circ(20.5, 57, 5.4, "#000", "#fff", 1.6) + circ(20.5, 57, 2.6, "#fff")
    + '<g transform="rotate(16 62 45)">' + put("7.5.3", [2, 3], 40, 34, 85) + "</g>", 0, 25)

# --- direction signs ------------------------------------------------------------------------------------------------------------
ARROW = "M0 -2.500H11V-7L21 0L11 7V2.500H0Z"
svg("rudnia_r", 100, 42, board(100, 42, BLUE, 4) + put("5.51", [4], 13.5, 7, 64) + f'<path d="{ARROW}" fill="#fff" transform="translate(70.500 20.500)"/>')
svg("kharkiv", 100, 70, board(100, 70, BLUE, 4) + text(9, 17.500, "Харків", 14, "#fff", 700, "start", 41.5) + text(9, 27.500, "Kharkiv", 9.6, "#fff", 700, "start", 35.5)
    + text(9, 48, "Суми", 14, "#fff", 700, "start", 34) + text(9, 59.300, "Sumy", 9.6, "#fff", 700, "start", 27)
    + rect(62.500, 9.500, 28, 13, RED, 1.2, "#fff", .8) + text(76.500, 19.700, "М-03", 10, "#fff", 700, length=23)
    + rect(62.500, 24, 28, 13, "#1f9a4b", 1.2, "#fff", .8) + text(76.500, 34.200, "Е 40", 10, "#fff", 700, length=20)
    + f'<path d="{ARROW}" fill="#fff" transform="translate(68.500 60) rotate(-45) scale(1.080)"/>')
svg("church", 100, 34, rect(.4, .4, 99.2, 33.2, "#fff", 3, "#7b4a44", .8) + rect(1.5, 1.5, 97, 31, "#b5524c", 2.4)
    + text(18, 9.300, "БОРИСОГЛІБСЬКА", 6, "#fff", 700, "start", 60) + text(18, 16.600, "ЦЕРКВА", 6, "#fff", 700, "start", 27)
    + text(18, 23.300, "BORYSOGLIBSKA", 4.500, "#fff", 700, "start", 41.5) + text(18, 29.200, "CHURCH", 4.500, "#fff", 700, "start", 20.5)
    + text(80.500, 19.200, "7", 6, "#fff") + f'<path d="{ARROW}" fill="#fff" transform="translate(85 17) scale(.500)"/>'
    + '<path d="M9.700 9.500V12M8.700 10.500H10.700" stroke="#fff" stroke-width=".700"/><path d="M5.500 22V17C5.500 14.500 7.500 13.500 9.700 12C11.900 13.500 13.900 14.500 13.900 17V22H11.200V19A1.500 1.500 0 0 0 8.200 19V22Z" fill="#fff"/>')

# --- traffic lights ---------------------------------------------------------------------------------------------------------------
LR, LY, LG = "#ed1c24", "#ffe600", "#0a9c52"


def lamp(x, y, r, fill, ink="#4a4548"):
    """A lamp under its visor, as in the pictures of the bank."""
    v = r * 1.24
    return (f'<path d="M{x - r * .8:.2f} {y + r * .42:.2f}C{x - v * 1.12:.2f} {y + r * .3:.2f} {x - v * 1.05:.2f} {y - r * .45:.2f} {x - r * .85:.2f} {y - r * .55:.2f}'
            f'C{x - r * .6:.2f} {y - r * 1.42:.2f} {x + r * .6:.2f} {y - r * 1.42:.2f} {x + r * .85:.2f} {y - r * .55:.2f}'
            f'C{x + v * 1.05:.2f} {y - r * .45:.2f} {x + v * 1.12:.2f} {y + r * .3:.2f} {x + r * .8:.2f} {y + r * .42:.2f}" fill="#fff" stroke="{ink}" stroke-width="{r * .11:.2f}"/>'
            f'<path d="M{x - r * .93:.2f} {y - r * .37:.2f}Q{x} {y - r * .95:.2f} {x + r * .93:.2f} {y - r * .37:.2f}A{r} {r} 0 1 1 {x - r * .93:.2f} {y - r * .37:.2f}Z" '
            f'fill="{fill}" stroke="{ink}" stroke-width="{r * .11:.2f}" stroke-linejoin="round"/>')


def star(x, y, r):
    """The red rays of a flashing lamp."""
    o = ""
    for a in (45, 135, 225, 315):
        o += f'<g transform="translate({x} {y}) rotate({a})">' + poly(f"{r * .98},{-r * .62} {r * 2.62},0 {r * .98},{r * .62}", LR) + "</g>"
    return o


TRAM = '<path d="M5 1.2H95Q98.800 1.200 98.800 5V36L67 62H33L1.200 36V5Q1.200 1.200 5 1.200Z" fill="#bdbec0" stroke="#222" stroke-width="1.500" stroke-linejoin="round"/>'
DARK = "#58585a"


def tram(name, a, b, c, d):
    """White-moon lamps of the tram signal: three above, one below; dark ones are off."""
    svg(name, 100, 63.2, TRAM + "".join(lamp(x, y, 11.7, "#fff" if on else DARK) for x, y, on in ((19, 18.5, a), (50, 18.5, b), (81, 18.5, c), (50, 46.5, d))))


tram("tram1111", 1, 1, 1, 1)
tram("tram0101", 0, 1, 0, 1)
tram("tram0111", 0, 1, 1, 1)
tram("tram1101", 1, 1, 0, 1)
tram("tram1110", 1, 1, 1, 0)
svg("rail2", 100, 51.5, rect(1, 1, 98, 49.5, "#bdbec0", 4, "#222", 1.7) + lamp(26, 28, 17.5, LR) + lamp(74, 28, 17.5, LR))
svg("rail2white", 100, 52.5, rect(1, 1, 98, 50.5, "#fff", 5, "#222", 1.9) + lamp(26, 28, 17.5, LR) + lamp(74, 28, 17.5, LR))
svg("rail3", 100, 103, rect(1, 1, 98, 101, "#bdbec0", 4, "#222", 1.7) + lamp(50, 28, 17.5, "#fff") + lamp(26, 77, 17.5, LR) + lamp(74, 77, 17.5, LR))
svg("rail3flash", 100, 99, rect(16, 1, 83, 86, "#bdbec0", 4, "#222", 1.5) + star(36, 66.500, 15) + lamp(57, 23.500, 14.5, "#fff")
    + lamp(36, 66.500, 15, LR) + lamp(75.5, 66.500, 15, LR))
svg("hor3flash", 100, 45.5, rect(9.5, 6.5, 89.5, 30.5, "#fff", 3.5, "#222", 1.2) + star(24, 22.500, 11) + lamp(24, 22.500, 11, LR) + lamp(54, 22.500, 11, LY) + lamp(83.5, 22.500, 11, LG))
svg("ver2", 100, 196, rect(2, 2, 96, 192, "#fff", 9, "#222", 4) + lamp(50, 54, 33, LR) + lamp(50, 147, 33, LG))


def walker(x, y, s, col, code_flip, stand):
    if stand:
        d = "M-1.800 -4H1.800Q3.500 -3.500 3.600 -1.500L4 4.500H2.800L2.300 0V13H.400V5H-.400V13H-2.300V0L-2.800 4.500H-4L-3.600 -1.500Q-3.500 -3.500 -1.800 -4Z"
        d = "M-1.500 -5H1.500L4.800 2L3.700 2.700L1.600 -.8V3.500L4 13H1.900L0 5.500L-1.900 13H-4L-1.600 3.500V-.8L-3.700 2.700L-4.800 2Z"
    else:
        d = "M-1.200 -5H1.600L4.900 1L3.900 1.700L1.600 -1.500L1.900 3.800L4.700 13H2.600L.200 5.500L-2.900 13H-5L-1.500 3.800L-1.300 -1L-3.600 2.500L-4.700 1.800Z"
    return f'<g transform="translate({x} {y}) scale({s})" fill="{col}"><circle cx="0" cy="-7.800" r="2.300"/><path d="{d}"/></g>'


svg("ped2", 100, 194, rect(2, 2, 96, 190, "#fff", 9, "#222", 4) + lamp(50, 53, 33, "#231f20") + lamp(50, 147, 33, "#231f20")
    + walker(50, 51, 2.1, LR, 0, True) + walker(50, 145, 2.1, LG, 0, False))


def arrow_up(x, y, s):
    return f'<path transform="translate({x} {y}) scale({s})" d="M0 -10L9 0H4V10H-4V0H-9Z" fill="none" stroke="#222" stroke-width="1.800" stroke-linejoin="miter"/>'


svg("ver3arrows", 100, 292, rect(2, 2, 96, 288, "#fff", 9, "#222", 4) + "".join(
    lamp(50, y, 33, c) + arrow_up(50, y + 2, 1.6) for y, c in ((54, LR), (147, LY), (240, LG))))
svg("lane_xv", 100, 50, rect(0, 0, 49.6, 50, "#1c1c1c", 3) + rect(50.400, 0, 49.6, 50, "#1c1c1c", 3) + line("M10 8L40 43M40 8L10 43", "#ee3124", 2.4)
    + line("M75 8V41M63.500 29.500L75 42L86.500 29.500", "#22a84a", 2.8, join="miter"))
svg("t31", 100, 52, text(50, 44, "3.1", 58, length=88))
svg("t321", 100, 38, text(50, 33, "3.21", 43, length=90))

# --- water signs (annex 4 of the ПСВВШУ, tools/content/water_vec.py) -----------------------------------------------------------------
sys.path.insert(0, os.path.join(HERE, ".."))
import water_vec  # noqa: E402

for name, n in (("water_a2", 160), ("water_b2", 174), ("water_a5", 163)):
    w, h, s = water_vec.PICS[n]
    if n == 163:  # in the bank the bar lies over the anchor and the red is brighter
        s = s.replace(water_vec.SIGN_RED, "#ff0012")
        head, bar = s.split("<path", 1)
        bar, rest = bar.split("/>", 1)
        s = head + rest.replace("</svg>", f"<path{bar}/></svg>")
    K[name] = (w, h, s.replace(f'width="{w}" height="{h}"', 'width="800"', 1).replace('<rect width="100%" height="100%" fill="#fff"/>', ""))


def main(out, fonts):
    faces = "".join(
        f"@font-face{{font-family:Ovp;font-weight:{w};src:url('file://{fonts}/overpass-{sub}-{w}-normal.woff2');unicode-range:{rng}}}"
        for w in (600, 700) for sub, rng in (("latin", "U+0000-00FF"), ("cyrillic", "U+0400-045F,U+0490-0491")))
    html = f"<style>{faces}body{{margin:0;background:transparent}}div{{margin:8px;width:max-content}}svg{{display:block}}</style>"
    html += "".join(f'<div id="K_{n}">{s.replace(chr(34) + "s" + chr(34), chr(34) + "s_" + n + chr(34)).replace("url(#s)", "url(#s_" + n + ")")}</div>' for n, (_, _, s) in K.items())
    page = os.path.join(out, "custom.html")
    open(page, "w", encoding="utf-8").write('<!doctype html><meta charset="utf-8">' + html)
    js = """const {chromium}=require('playwright');(async()=>{const b=await chromium.launch();const p=await b.newPage({viewport:{width:900,height:900}});
await p.goto('file://'+process.argv[1]);await p.evaluate(()=>document.fonts.ready);
for(const n of JSON.parse(process.argv[2]))await p.locator('[id="'+n+'"] svg').screenshot({path:process.argv[3]+'/'+n+'.png',omitBackground:true});await b.close()})()"""
    subprocess.run(["node", "-e", js, page, json.dumps([f"K_{n}" for n in K]), out], check=True)


if __name__ == "__main__":
    main(*sys.argv[1:3])
