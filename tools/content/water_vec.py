#!/usr/bin/env python3
"""The signs, lights and buoys of annexes 4 and 5 of the ПСВВШУ as clean vectors.

The official .docx holds these pictures only as tiny scans (about 100 × 100 px, some 30 × 30), blurred on a phone.
Here every one of them is drawn again by hand, 1:1 over its scan: the same shapes, places, colours and inscriptions,
nothing added or left out. The coordinates are read off the scan, enlarged k times (k = first number of pic()).
psvv_figs.py puts the PNG files in place of the scans before the tables are laid out.

    python3 tools/content/water_vec.py out/      # out/image158.png …
"""
import math
import os
import sys

import cairosvg

RED, SIGN_RED, GREEN, DKGREEN, YELLOW = "#ff0a14", "#d2443a", "#1faf0f", "#109020", "#f0f000"
K = "#000"
PICS = {}


def pic(n, w, h, body, k=1.0):
    """Picture n of the .docx, w × h px there; body in units of 1/k px."""
    PICS[n] = (w, h, f'<svg xmlns="http://www.w3.org/2000/svg" width="{w}" height="{h}" viewBox="0 0 {w * k:.3f} {h * k:.3f}">'
                     f'<rect width="100%" height="100%" fill="#fff"/>{body}</svg>')


def P(pts, fill=K, stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}" stroke-linejoin="miter"' if stroke else ""
    return f'<polygon points="{" ".join(f"{x:.2f},{y:.2f}" for x, y in pts)}" fill="{fill}"{s}/>'


def R(x, y, w, h, fill=K, stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<rect x="{x:.2f}" y="{y:.2f}" width="{w:.2f}" height="{h:.2f}" fill="{fill}"{s}/>'


def C(x, y, r, fill=K, stroke=None, sw=1.0):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{fill}"{s}/>'


def L(d, sw=1.0, stroke=K, dash=None, cap="butt"):
    ds = f' stroke-dasharray="{dash}"' if dash else ""
    return f'<path d="{d}" fill="none" stroke="{stroke}" stroke-width="{sw}" stroke-linecap="{cap}"{ds}/>'


def D(d, fill=K):
    return f'<path d="{d}" fill="{fill}"/>'


def T(x, y, s, size, anchor="middle", font="Liberation Serif", extra=""):
    return f'<text x="{x}" y="{y}" font-family="{font}" font-size="{size}" text-anchor="{anchor}" {extra}>{s}</text>'


def trap(top, bottom, fill="#fff", bands=(), sw=2.0, stroke=K, inner=""):
    """A trapezoid (x0, x1, y0), (x2, x3, y1); bands = (colour, from, to) in the same units."""
    (a, b, y0), (c, d, y1) = top, bottom

    def at(y):
        t = (y - y0) / (y1 - y0)
        return a + (c - a) * t, b + (d - b) * t

    pts = [(a, y0), (b, y0), (d, y1), (c, y1)]
    o = P(pts, fill)
    for col, f, t in bands:
        (l0, r0), (l1, r1) = at(f), at(t)
        o += P([(l0, f), (r0, f), (r1, t), (l1, t)], col)
        if stroke and sw:
            o += L(f"M{l0:.2f} {f}H{r0:.2f}M{l1:.2f} {t}H{r1:.2f}", sw * .6, stroke)
    return o + inner + (P(pts, "none", stroke, sw) if stroke else "")


# --- annex 4: prohibition signs -----------------------------------------------------------------------------------------


def ban(cx, cy, r, body):
    a = r * .92 * math.sqrt(.5)
    return (f'<circle cx="{cx}" cy="{cy}" r="{r - 20}" fill="#fff" stroke="{SIGN_RED}" stroke-width="40"/>'
            + L(f"M{cx - a:.1f} {cy - a + 4:.1f}L{cx + a:.1f} {cy + a - 6:.1f}", 29, SIGN_RED) + body)


pic(158, 106, 104, ban(228, 218, 216, R(134, 107, 32, 184) + P([(112, 288), (190, 288), (150, 352)])
    + R(252, 158, 33, 186) + P([(231, 161), (307, 161), (268, 101)])), 4.283)
pic(160, 106, 105, ban(228, 220, 216, P([(207, 184), (363, 184), (285, 103)]) + R(262, 183, 46, 43)
    + P([(77, 270), (234, 270), (157, 348)]) + R(133, 227, 46, 44)), 4.283)
WAVE = "M113 142C140 125 165 119 190 123C232 130 262 163 305 162C330 161 350 150 368 136V168C345 184 325 190 303 190C255 188 226 156 186 151C160 148 137 160 113 175Z"
pic(161, 107, 106, ban(230, 219, 213, D(WAVE) + f'<g transform="translate(0 98)">{D(WAVE)}</g>'), 4.243)
pic(162, 105, 105, ban(226, 222, 217, R(82, 218, 26, 44) + D("M119 206L262 202Q300 199 330 188L377 172L314 248L119 246Z")), 4.324)
pic(163, 103, 102, ban(228, 222, 218, C(234, 110, 23) + R(198, 144, 72, 18) + P([(223, 128), (245, 128), (251, 316), (213, 316)])
    + D("M128 268C145 305 175 313 232 314C290 313 318 305 337 268L355 283C335 328 296 352 232 361C168 352 130 328 111 283Z")
    + P([(98, 253), (149, 268), (111, 303)]) + P([(367, 253), (317, 268), (355, 303)])), 4.408)

# --- annex 4: the semaphore and the traffic light -------------------------------------------------------------------------
pic(164, 35, 35, C(17.5, 17.5, 16.8, "#e6fa00", K, .7))
pic(165, 41, 25, P([(20.5, 1.2), (39.6, 24), (1.4, 24)], "#ff0000", K, .7))
pic(166, 35, 35, C(17.5, 17.5, 16.8, "#ff0010", K, .7))
pic(169, 35, 35, C(17.5, 17.5, 16.8, GREEN, K, .7))
pic(167, 36, 34, R(.3, .3, 35.4, 33.4, K, "#203010", .6))
pic(168, 36, 34, R(.3, .3, 35.4, 33.4, "#fff", "#7f8f6f", .6))
pic(177, 112, 34, C(17.4, 17, 16.4, "#e6fa00", K, .7) + C(94.6, 17, 16.4, "#e6fa00", K, .7))
for n, w, h, col, edge in ((170, 130, 18, "#0f8a2c", None), (171, 130, 18, "#ff0a28", None), (180, 131, 18, "#ffeb00", K), (185, 129, 18, "#fff", K),
                           (200, 126, 18, "#0f8a2c", None), (201, 126, 18, "#ff0a28", None), (207, 125, 17, "#fff", K)):
    pic(n, w, h, R(.5, .5, w - 1, h - 1, col, edge, 1) if edge else R(0, 0, w, h, col))

# --- light characteristics: flashes on a dark strip ---------------------------------------------------------------------------


def flashes(n, w, h, xs, half, col):
    pic(n, w, h, R(0, 0, w, h) + "".join(P([(x * w, h * .07), (x * w + half * w, h * .97), (x * w - half * w, h * .97)], col) for x in xs))


ONE, PAIRS = (.19, .51, .81), (.177, .325, .67, .82)
NINE = tuple(.055 + i * .1113 for i in range(9))
EIGHT = (.055, .147, .24, .335, .665, .757, .85, .945)
LGREEN, SEA = "#209f10", "#17805a"
for n, w, h, xs, half, col in (
        (173, 127, 17, ONE, .066, "#fff000"), (187, 127, 17, ONE, .066, "#fff"), (196, 123, 17, ONE, .062, SEA), (197, 123, 17, ONE, .062, "#ff0f1e"),
        (204, 123, 17, ONE, .068, "#fff"), (218, 127, 17, ONE, .068, "#fff"), (243, 127, 17, ONE, .062, SEA), (244, 127, 17, ONE, .062, "#ff0f1e"),
        (188, 132, 17, (.18, .325, .675, .82), .072, "#fff"), (249, 100, 14, PAIRS, .072, "#fff"), (250, 100, 14, PAIRS, .072, "#fff000"),
        (212, 100, 14, PAIRS, .074, LGREEN), (213, 100, 14, PAIRS, .068, "#ff0f1e"), (270, 119, 18, PAIRS, .072, LGREEN), (271, 133, 21, PAIRS, .07, "#ff0f1e"),
        (189, 131, 15, NINE, .05, "#fff"), (263, 131, 15, NINE, .05, LGREEN), (264, 130, 16, NINE, .05, "#ffef10"), (265, 131, 15, NINE, .05, "#ff0f1e"),
        (190, 131, 17, EIGHT, .045, "#fff"), (274, 131, 17, EIGHT, .045, LGREEN), (275, 131, 17, EIGHT, .045, "#ff0f1e"), (285, 131, 17, EIGHT, .045, "#fff000")):
    flashes(n, w, h, xs, half, col)
pic(186, 31, 31, C(15.5, 15.5, 14.8, "#fff", K, .9))
pic(191, 132, 14, R(0, 0, 132, 14) + "".join(R(2.1 + i * 5.02, 1.2, 3.1, 11.8, "#fff") for i in range(26)))
pic(192, 130, 15, R(0, 0, 130, 15) + "".join(R(x + i * 4.05, 2, 2.9, 11, "#fff") for x in (23, 59, 94.2) for i in range(3)))
for n, w, h, xs, col in ((159, 134, 15, (.24, .49, .76), "#f0e60a"), (193, 134, 15, (.245, .49, .76), "#fff")):
    pic(n, w, h, R(.5, .5, w - 1, h - 1, col, K, 1) + "".join(R(x * w, 0, 2.2, h) for x in xs))

# --- annex 4: information signs -------------------------------------------------------------------------------------------------


def frame(w, h, x0, y0, x1, y1):
    return R(0, 0, w, h, SIGN_RED) + R(x0, y0, x1 - x0, y1 - y0, "#fff")


pic(172, 101, 100, frame(454, 450, 41, 42, 416, 408) + P([(207, 94), (256, 94), (256, 236), (242, 291), (222, 291), (207, 236)]) + R(207, 321, 49, 47), 4.495)
pic(174, 102, 102, frame(454, 454, 43, 42, 410, 407) + P([(183, 138), (230, 95), (276, 138), (276, 366), (183, 366)]) + R(91, 254, 273, 43), 4.451)
pic(175, 103, 100, frame(454, 441, 41, 37, 409, 402) + D("M160 86V354H136V131L111 132L108 117Q133 110 142 86Z")
    + L("M214 171V152C214 118 240 98 272 98C309 98 329 122 329 156C329 184 322 203 304 226L217 341H340", 24), 4.408)
FIFTEEN = "M136 152V360H115V197L99 196L97 180Q114 174 120 152Z"
pic(176, 101, 100, frame(454, 450, 40, 38, 413, 411) + P([(138, 37), (317, 37), (228, 130)]) + D(FIFTEEN)
    + L("M262 164H180V235H214C246 235 260 255 260 293C260 331 250 351 219 351C190 351 180 335 180 306", 20.5) + R(292, 342, 22, 19)
    + f'<g transform="translate(226 0)">{D(FIFTEEN)}</g>', 4.495)
IT = 'font-style="italic" fill="#333"'
pic(178, 190, 111, P([(74, 92), (128, 183), (20, 183)], "#fff", K, 1.8) + R(20, 183, 108, 42, "#fff", K, 2.2)
    + T(75, 165, "3", 46, font="Liberation Sans Narrow") + T(73, 206, "500", 21, font="Liberation Sans", extra='font-weight="bold"')
    + L("M47 215H84", 2) + P([(82, 210), (103, 215), (82, 220)]) + L("M80 115L125 82H157", 1, "#444") + T(143, 75, "1", 26, extra=IT, font="Liberation Sans")
    + P([(337, 2), (443, 2), (391, 95)], "#fff", K, 1.8) + L("M360 17L315 39H284", 1, "#444") + T(297, 33, "2", 26, extra=IT, font="Liberation Sans")
    + L("M5 257L74 228M128 207L391 97L448 72", 1, "#444", "16 4") + L("M130 224L195 244H226", 1, "#444") + T(211, 238, "3", 26, extra=IT, font="Liberation Sans"), 2.389)
pic(179, 150, 148, P([(224, 4), (443, 219), (226, 437), (4, 221)], "#fff", "#222", 2.4) + L("M223 304A84 84 0 1 1 299 188", 15)
    + P([(278, 193), (319, 178), (314, 223)]), 3.027)
ANCHOR = (C(0, 0, 13.5) + R(-23, 32, 46, 11) + P([(-5, 8), (5, 8), (10, 226), (-10, 226)])
          + D("M-66 196Q-52 232 0 243Q52 232 66 196L50 190Q34 212 0 214Q-34 212 -50 190Z")
          + P([(70, 183), (59, 221), (32, 194)]) + P([(-70, 183), (-59, 221), (-32, 194)]))
pic(181, 146, 146, P([(227, 3), (446, 225), (228, 447), (7, 225)], "#fff", "#222", 2.4)
    + f'<g transform="translate(147 143) rotate(-45)">{ANCHOR}</g><g transform="translate(307 143) rotate(45)">{ANCHOR}</g>', 3.11)
pic(182, 122, 61, R(.5, .5, 121, 60, "#fff", K, 1) + T(61, 35, "1275", 31.5, extra='font-weight="bold"'))
pic(183, 182, 49, R(.5, .5, 181, 48, "#fff", K, 1) + T(10, 35, "р. ДЕСНА", 32, "start", extra='textLength="142" lengthAdjust="spacingAndGlyphs"'))
pic(184, 181, 60, R(.5, .5, 180, 59, "#fff", K, 1) + T(12, 35, "м. Чернігів", 31, "start", extra='textLength="150" lengthAdjust="spacingAndGlyphs"'))

# --- annex 5: leading marks on the shore ----------------------------------------------------------------------------------------------


def board(x, y, w, h, foot, col, stripe, sh=None, wide=None, base=None, edge=False):
    """A shield on one post with a stripe down the middle; the black stripe goes on into the post."""
    c, s = x + w / 2, wide or w * .16
    base = base or w * .62
    o = R(c - 2.2, y + h, 4.4, foot - y - h) + R(c - base / 2, foot - 2, base, 4.2)
    return o + R(x, y, w, h, col, K if edge else None, 3) + R(c - s / 2, y, s, sh or h, stripe)


pic(194, 134, 74, L("M12 250L212 22M258 250L455 22", 3.4, K, "26 7") + board(106, 18, 62, 49, 111, RED, "#fff") + board(352, 18, 58, 49, 111, RED, K)
    + board(0, 141, 58, 44, 230, RED, "#fff") + board(243, 141, 61, 44, 230, RED, K)
    + L("M170 48L206 34H312L352 50M60 160L96 182H198L243 156", 2, "#333") + T(265, 26, "2", 32, font="Liberation Sans") + T(148, 175, "1", 32, font="Liberation Sans"), 3.388)
pic(195, 84, 84, L("M80 288L288 48", 3.6, K, "17 7") + board(180, 45, 61, 46, 140, "#fff", K, wide=17, edge=True) + board(66, 176, 60, 43, 270, "#fff", K, wide=15, edge=True)
    + L("M112 40H146L176 66M4 219H26L62 198", 2.4) + T(129, 34, "2", 30, font="Liberation Sans") + T(13, 208, "1", 30, font="Liberation Sans"), 3.571)
pic(198, 139, 74, L("M12 240L186 42M278 240L455 38", 2.6, K, "24 6") + board(94, 3, 56, 78, 117, RED, "#fff", wide=7) + board(3, 107, 52, 76, 222, RED, "#fff", wide=7)
    + board(359, -4, 56, 82, 116, RED, K, wide=8) + board(268, 104, 55, 79, 222, RED, K, wide=8), 3.266)
pic(199, 45, 75, L("M10 292L178 122", 2, "#888", "40 12") + board(109, 2, 70, 112, 156, "#fff", K, wide=18, base=32, edge=True)
    + board(1, 109, 70, 113, 268, "#fff", K, wide=18, base=36, edge=True), 4.0)


def tower(cx, y0, y1, foot, t, b, spread, col, stripe, sw=3.0, cap=None, wide=None, edge=False, lean=3.0):
    """A trapezoid shield on two spread legs with a stripe; cap = (size, y) of the small square above it."""
    fx = b / 2 + spread
    s = wide or b * .15
    o = L(f"M{cx - b / 2 + 2} {y1}L{cx - fx} {foot}M{cx + b / 2 - 2} {y1}L{cx + fx} {foot}", lean) + L(
        f"M{cx - fx - 9} {foot}H{cx - fx + 9}M{cx + fx - 9} {foot}H{cx + fx + 9}", lean)
    o += trap((cx - t / 2, cx + t / 2, y0), (cx - b / 2, cx + b / 2, y1), col, sw=sw if edge else 0, stroke=K if edge else None)
    o += P([(cx - s / 2, y0), (cx + s / 2, y0), (cx + s / 2, y1), (cx - s / 2, y1)], stripe)
    if cap:
        w, h, y = cap
        o += R(cx - w / 2, y, w, h, col, K if edge else None, sw)
    return o


pic(202, 138, 65, L("M4 213L208 22M244 213L446 22", 3, K, "14 6") + tower(168, 8, 67, 93, 36, 52, 8, RED, "#fff") + tower(58, 112, 171, 196, 36, 50, 6, RED, "#fff")
    + tower(405, 8, 67, 93, 36, 52, 8, RED, K) + tower(295, 112, 171, 196, 36, 50, 6, RED, K), 3.29)
pic(203, 69, 69, L("M18 298L300 26", 4.4, K, "17 9") + tower(243, 12, 86, 124, 48, 66, 9, "#fff", K, 4, wide=19, edge=True, lean=4)
    + tower(90, 159, 232, 276, 48, 66, 11, "#fff", K, 4, wide=19, edge=True, lean=4), 4.348)
pic(205, 167, 79, L("M4 210L166 54M284 210L448 54", 2.2, K, "12 5") + tower(133, 42, 86, 110, 27, 40, 7, RED, "#fff", cap=(28, 23, 6)) + tower(44, 129, 174, 196, 27, 38, 6, RED, "#fff", cap=(28, 28, 88))
    + tower(414, 42, 86, 110, 27, 40, 7, RED, K, wide=8, cap=(25, 23, 6)) + tower(325, 129, 174, 196, 27, 38, 6, RED, K, wide=8, cap=(28, 28, 88)), 2.719)
pic(206, 69, 85, L("M12 294L236 78", 4, K, "15 8") + tower(189, 63, 122, 152, 32, 50, 8, "#fff", K, 3.4, wide=17, cap=(36, 34, 10), edge=True)
    + tower(68, 185, 242, 275, 36, 52, 7, "#fff", K, 3.4, wide=17, cap=(37, 33, 129), edge=True), 3.529)


def gate(x, y, w, h, foot, col, stripe, wide=None, edge=False, lean=4.0):
    """A tall shield on two legs."""
    s = wide or w * .14
    o = L(f"M{x + 3} {y + h}V{foot}M{x + w - 3} {y + h}V{foot}", lean) + L(f"M{x - 9} {foot}H{x + 13}M{x + w - 13} {foot}H{x + w + 9}", lean)
    return o + R(x, y, w, h, col, K if edge else None, 3) + (R(x + w / 2 - s / 2, y, s, h, stripe) if stripe else "")


pic(208, 168, 105, L("M168 132L246 20M412 66L446 20M68 280L200 90M268 280L406 86", 2.8, K, "60 14 90 300") + gate(157, 4, 45, 74, 116, RED, "#fff", 5) + gate(358, 4, 47, 74, 116, RED, K, 7)
    + gate(12, 142, 45, 71, 254, RED, "#fff", 5) + gate(100, 142, 48, 74, 254, RED, "#fff", 5) + gate(211, 142, 46, 71, 254, RED, K, 7) + gate(303, 142, 46, 71, 254, RED, K, 7)
    + L("M204 54L224 36H334L356 56M150 182L162 195H196L210 178", 2) + T(284, 30, "2", 28, font="Liberation Sans") + T(180, 186, "1", 28, font="Liberation Sans"), 2.702)
pic(209, 96, 106, L("M84 298L170 166M182 148L262 26", 3, K, "52 12") + gate(171, 8, 48, 77, 129, "#fff", K, 13, True, 3) + gate(13, 159, 48, 78, 281, "#fff", K, 15, True, 3)
    + gate(111, 159, 48, 78, 281, "#fff", K, 15, True, 3) + L("M81 40H98L170 67M160 203L194 229H222", 2.2) + T(90, 34, "2", 32, font="Liberation Sans") + T(210, 218, "1", 32, font="Liberation Sans"), 2.83)


def side(x0, x1, y0, xl, xr, y1, foot, col, fl, fr, edge=False):
    """A shield of the edge leading marks: one side upright, the other slanted."""
    return (L(f"M{xl + 2} {y1}L{fl} {foot}M{xr - 2} {y1}L{fr} {foot}M{fl - 6} {foot}H{fl + 6}M{fr - 6} {foot}H{fr + 6}", 3)
            + P([(x0, y0), (x1, y0), (xr, y1), (xl, y1)], col, K if edge else None, 3))


def edges(col, edge, dy):
    return (L("M12 %d L172 30M190 %d L446 30" % (240 + dy, 240 + dy), 3, K, "30 6") + side(108, 124, 30, 108, 140, 87, 116 + dy / 3, col, 111, 148, edge)
            + side(330, 346, 30, 312, 346, 87, 116 + dy / 3, col, 304, 342, edge) + side(21, 55, 99, 21, 55, 156, 187 + dy / 2, col, 23, 53, edge)
            + side(251, 287, 99, 251, 287, 156, 187 + dy / 2, col, 256, 284, edge)
            + L(f"M142 76L176 62H266L314 76M56 138L110 {213 + dy}H176L250 138", 2.4, "#333") + T(65, 28, "А", 32, font="Liberation Sans") + T(292, 28, "Б", 32, font="Liberation Sans")
            + T(214, 54, "2", 30, font="Liberation Sans") + T(140, 206 + dy, "1", 30, font="Liberation Sans"))


pic(210, 148, 81, edges(RED, False, 0), 3.068)
pic(211, 153, 87, f'<g transform="translate(0 6)">{edges("#fff", True, 3)}</g>', 2.967)

# --- annex 5: other shore marks ----------------------------------------------------------------------------------------------------------
pic(214, 31, 48, L("M46 70V121M40 121H57", 4) + R(13, 4, 64, 65, RED, K, 3), 2.71)
pic(215, 33, 49, L("M48 77V127M39 128H57", 4) + R(14.5, 10.5, 65, 66, "#fff", K, 3.4), 2.65)
for n, w, h, k, col in ((216, 25, 45, 2.89, RED), (217, 26, 46, 2.83, "#fff")):
    pic(n, w, h, L("M12 82V126M57 82V126M5 126H19M50 126H64", 4) + R(12, 4, 45, 79, col, K, 3.4), k)
pic(219, 36, 53, L("M24 94L11 127M65 94L77 127M4 127H18M70 127H84", 3) + R(36, 5, 16, 17, RED, K, 2.6) + trap((36, 52, 29), (23, 66, 94), RED, sw=2.6), 2.45)
pic(220, 34, 55, L("M33 32L10 124M45 32L69 124M31 32H47M18 92H61M3 124H18M61 124H76", 3) + R(29.5, 7, 17, 18, "#fff", K, 3), 2.36)
pic(221, 29, 28, R(.4, .4, 28.2, 27.2, "#ff0000", "#401010", .7))
pic(222, 27, 27, R(.6, .6, 25.8, 25.8, "#fff", "#222", .9))
pic(223, 27, 27, C(13.5, 13.5, 13.2, "#ff0010"))
pic(224, 47, 48, P([(21.500, .8), (46.300, 23), (25.500, 47.300), (.8, 23.500)], "#ff0000", K, .7))
pic(225, 47, 48, P([(23.500, .8), (46.300, 22.500), (23.700, 47.300), (.8, 25)], "#fff", K, .8))
pic(226, 46, 28, P([(.8, .7), (45.200, .7), (23.300, 27.300)], "#ff0000", K, .8))
pic(227, 46, 28, P([(.8, .7), (45.200, .7), (23.300, 27.300)], "#fff", K, .8))
G2, GREY = "#0fbf1f", "#aeb4a2"
pic(228, 35, 33, R(.6, .6, 33.8, 31.8, G2, "#0b7a14", .8))
pic(229, 32, 30, R(.6, .6, 30.8, 28.8, "#fff", GREY, .8))
pic(230, 29, 29, C(14.5, 14.5, 14, GREEN, "#0b6a10", .7))
for n, w, h, cuts, col, edge in ((231, 35, 73, ((0, .44), (.565, 1)), G2, "#0b7a14"), (232, 32, 67, ((0, .44), (.53, 1)), "#fff", GREY),
                                 (234, 35, 113, ((0, .28), (.36, .64), (.72, 1)), G2, "#0b7a14"), (235, 32, 104, ((0, .285), (.355, .645), (.715, 1)), "#fff", GREY),
                                 (237, 35, 153, ((0, .2), (.267, .467), (.533, .733), (.8, 1)), G2, "#0b7a14"),
                                 (238, 32, 141, ((0, .205), (.265, .47), (.53, .735), (.795, 1)), "#fff", GREY)):
    pic(n, w, h, "".join(R(.6, a * h + .5, w - 1.2, (b - a) * h - 1, col, edge, .8) for a, b in cuts))
for n, w, h, q in ((233, 29, 58, 2), (236, 29, 87, 3), (239, 29, 116, 4)):
    pic(n, w, h, "".join(C(14.5, 14.5 + 29 * i, 14.1, GREEN, "#0b6a10", .7) for i in range(q)))
SF = dict(font="Liberation Serif")
pic(240, 363, 197, L("M0 128H474", 1.6, "#302030") + "".join(C(148, y, 20.5, GREEN, "#0b6a10", 1) for y in (22, 65, 107, 151, 193))
    + "".join(C(266, y, 20.5, "#ff0010", "#8a0a10", 1) for y in (64, 106, 150, 192, 234)) + L("M205 170V56", 1.8) + P([(200, 58), (205, 40), (210, 58)])
    + L("M130 34L88 79H20M286 140L360 208H456", 1.1) + "".join(T(x, y, s, 20.5, "start") for x, y, s in (
        (8, 22, "Вогонь на"), (8, 48, "розвідній"), (8, 74, "частині"), (363, 149, "Вогонь на"), (363, 175, "розвідній"), (363, 201, "частині")))
    + T(207, 185, "Напрямок", 15.5) + T(207, 204, "течії", 15.5), 1.3058)
for n, w, h, k, col, dx in ((241, 37, 133, 2.556, "#fff", 0), (242, 34, 134, 2.537, RED, -8)):
    dy = -7 if dx else 0
    pic(n, w, h, f'<g transform="translate({dx} 0)">' + L(f"M51 {92 + dy}V{135 + dy}M37 {135 + dy}H63", 3) + P([(51, 8 + dy), (92, 50 + dy), (51, 92 + dy), (10, 50 + dy)], col, K, 3)
        + L("M45 306V335M32 335H59", 3) + P([(34, 189 + dy / 2), (57, 189 + dy / 2), (77, 247), (58, 308), (34, 308), (13, 247)], col, K, 3) + "</g>", k)
pic(245, 42, 61, L("M48 85V119M36 119H60", 3.4) + trap((30, 62, 4), (10, 86, 85), "#fff", sw=3.4), 2.13)
pic(246, 42, 59, L("M45 84V117M31 117H58", 5) + C(45, 44, 40, "#ff0a14", K, 2.4), 2.2)
for n, col, bg in ((247, K, "#fff"), (248, RED, "#fff")):
    pic(n, 22, 46, L("M31 100V127M17 127H46", 6) + R(1.5, 1.5, 59, 100, bg) + "".join(R(1, y, 60, 20.5, col) for y in (1, 41, 81))
        + "".join(L(f"M1 {y}H61", 1.6) for y in (21.500, 41, 61.500, 81)) + R(1.200, 1.200, 59.600, 100, "none", K, 2.4), 2.83)
pic(251, 36, 49, L("M45 90V122M32 122H58", 5) + trap((34, 56, 2), (11, 77, 91), "#fff", ((K, 2, 20), (K, 37, 55), (K, 73, 91)), 2.6), 2.65)
pic(252, 31, 49, L("M36 90V122M23 122H49", 5) + trap((26, 47, 2), (3, 69, 91), "#fff", ((RED, 2, 20), (RED, 37, 55), (RED, 73, 91)), 2.6), 2.65)

# --- annex 5: floating marks ----------------------------------------------------------------------------------------------------------------


def words(*items):
    return "".join(T(x, y, s, size) for x, y, s, size in items)


pic(253, 231, 112, trap((30, 40, 4), (9, 54, 47), "#fff", sw=.9, stroke="#444") + trap((154, 166, 2), (134, 183, 49), K, sw=0)
    + words((88, 55, "або", 13), (30, 87, "Білий", 14), (159, 87, "Чорний", 14)), .797)
pic(254, 39, 52, R(.6, .6, 37.800, 50.800, "#ff0000", K, .9))
pic(255, 70, 69, trap((62, 90, 14), (7, 114, 118), "#fff", sw=1.8), 1.885)
pic(256, 63, 63, C(31.5, 31.5, 31.2, "#ff0000"))
pic(257, 123, 97, trap((25, 36, 12), (10, 49, 85), "#fff", sw=1.3, stroke="#444") + trap((121, 136, 8), (108, 149, 76), K, sw=0)
    + words((74, 98, "або", 22), (26, 125, "Білий", 21), (131, 125, "Чорний", 21)), 1.34)
pic(258, 36, 54, trap((36, 60, 5), (17, 83, 123), "#f51028", sw=3.4), 2.41)
pic(259, 26, 42, P([(51, 3), (74, 3), (34, 128), (10, 128)], "#fff", K, 4), 3.09)
pic(260, 28, 52, L("M46 24L17 122", 20, "#ff0f1e") + C(48, 20, 15.5, "#ff0f1e"), 2.5)
pic(261, 121, 48, trap((30, 49, 3), (3, 68, 68), "#fff", ((K, 24, 44),), 2) + trap((142, 160, 4), (121, 180, 68), "#fff", ((K, 4, 23), (K, 43, 68)), 2)
    + words((96, 70, "або", 22)), 1.521)


def bars(x, w, y, hs, cols):
    o, t = "", y
    for h, c in zip(hs, cols):
        o += R(x, t, w, h, c, K, 1.6)
        t += h
    return o


pic(262, 118, 51, bars(10, 38, 12, (18, 18, 19), (RED, "#fff", RED)) + bars(127, 38, 12, (18, 18, 19), (RED, K, RED)) + words((93, 76, "або", 23)), 1.559)
pic(266, 86, 52, trap((17, 36, 4), (6, 48, 108), "#fff", ((K, 41, 70),), 2.8) + trap((151, 170, 4), (133, 180, 98), "#fff", ((K, 4, 34), (K, 62, 98)), 2.8)
    + words((88, 110, "або", 32)), 2.14)
pic(267, 109, 53, trap((11, 31, 1), (1, 41, 75), "#fff", ((RED, 1, 26), (RED, 48, 75)), 1.2, RED) + trap((153, 173, 1), (143, 183, 75), "#fff", ((RED, 1, 26), (K, 26, 45), (RED, 45, 75)), 1.2, RED)
    + words((86, 88, "або", 25)), 1.688)
pic(268, 43, 49, trap((37, 75, 3), (4, 110, 121), "#fff", sw=4, inner=R(47, 3, 17, 118) + R(24, 56, 64, 15)), 2.65)
pic(269, 114, 52, "".join(R(x, 1, 47, 73, "#ff0000", K, 1.8) + R(x + 20, 1.8, 8, 71.4, c) + R(x + .8, 34, 45.4, 8, c) for x, c in ((1, "#fff"), (136, K)))
    + words((87, 82, "або", 24)), 1.614)
pic(272, 52, 51, trap((44, 67, 8), (4, 107, 125), "#fff", ((K, 65, 125),), 3), 2.54)
pic(273, 109, 53, "".join(R(x, 1, 55, 41, "#ff0000") + R(x + .8, 42, 53.500, 43, c, "#222", 1.6) for x, c in ((2, "#fff"), (127, K))) + words((93, 88, "або", 26)), 1.688)
pic(276, 255, 81, trap((41, 73, 0), (4, 117, 112), K, sw=0) + trap((400, 424, 6), (358, 468, 115), "#fff", sw=0)
    + P([(400, 6), (411, 6), (385, 113), (440, 113), (418, 6), (424, 6), (468, 115), (358, 115)], "#ff0000") + words((223, 149, "або", 25)), 1.8588)
pic(277, 240, 100, C(26, 36, 24, "#ff0000") + trap((149, 159, 3), (128, 178, 54), "#fff", sw=.9, stroke="#444") + words((26, 74, "Червоний", 12.5), (152, 74, "Білий", 12.5)), .767)
pic(278, 35, 35, C(17.5, 17.5, 16.9, "#fff", K, .7))
pic(279, 238, 97, R(12, 6, 29, 46, "#ff0000") + trap((150, 159, 2), (128, 180, 52), "#fff", sw=.9, stroke="#444") + words((26, 73, "Червоний", 12.5), (151, 73, "Білий", 12.5)), .773)
pic(280, 76, 74, trap((50, 79, 3), (6, 127, 126), "#fff", ((K, 30, 54), (K, 80, 106)), 3), 1.75)
pic(281, 35, 81, trap((34, 98, 6), (4, 130, 331), "#fff", ((K, 78, 146), (K, 215, 280)), 7), 4.2)


def pole(x0, y0, x1, y1, w, cuts, cols, ball, foot, sw):
    """A slanted spar buoy: bands across it from the top, a ball on top."""
    o, dx, dy = "", x1 - x0, y1 - y0
    for a, b, c in zip(cuts, cuts[1:], cols):
        ys = [(x0 + dx * t, y0 + dy * t) for t in (a, b)]
        o += P([(ys[0][0] - w / 2, ys[0][1]), (ys[0][0] + w / 2, ys[0][1]), (ys[1][0] + w / 2, ys[1][1]), (ys[1][0] - w / 2, ys[1][1])], c, K, sw)
    return o + C(*ball) + L(f"M{foot[0]} {foot[2]}H{foot[1]}", sw * 1.6)


pic(282, 40, 95, pole(98, 66, 50, 328, 24, (0, .26, .52, .74, 1), ("#fff", K, "#fff", K), (106, 35, 32), (10, 90, 331), 5), 3.579)
pic(286, 192, 87, "".join(pole(56 + d, 38, 30 + d, 174, 14, (0, .2, .38, .58, .78, 1), (RED, c, RED, c, RED), (60 + d, 22, 17), (8 + d, 51 + d, 175), 2)
                          for d, c in ((0, "#fff"), (393, K))) + words((233, 213, "або", 32)), 2.469)
for n, w, h, k, xs, c in ((283, 228, 82, .807, ((24, 36, 2, 59), (145, 158, 124, 181)), 12.5), (284, 200, 81, .92, ((8, 20, 2, 27), (162, 174, 155, 180)), 15)):
    b = 61 if n == 283 else 70
    cuts = [2 + (b - 2) * i / 5 for i in range(6)]
    pic(n, w, h, "".join(trap((a, e, 2), (f, g, b), m, ((RED, cuts[0], cuts[1]), (RED, cuts[2], cuts[3]), (RED, cuts[4], cuts[5])), 1.2) for (a, e, f, g), m in zip(xs, ("#fff", K)))
        + words((84 if n == 283 else 91, b + 5, "або", c)), k)


def lantern(cx, cy, rx, ry, sw):
    """The yellow two-cone topmark drawn with its edges."""
    return (P([(cx, cy - ry), (cx + rx, cy), (cx, cy + ry), (cx - rx, cy)], "#ffff5f", K, sw)
            + L(f"M{cx} {cy - ry}V{cy + ry}M{cx - rx} {cy}Q{cx} {cy - ry * .55} {cx + rx} {cy}M{cx - rx} {cy}Q{cx} {cy + ry * .12} {cx + rx} {cy}", sw * .8))


pic(287, 235, 58, L("M169 45V66", 2) + lantern(169, 24, 36, 21, 1.8) + P([(77, 66), (390, 66), (420, 87), (398, 99), (65, 99), (46, 87)], "#ffff5f", K, 2)
    + L("M0 99H474", 1.8, "#333") + L("M24 106H78M118 106H172M210 106H262M304 106H358M398 106H470M70 114H126M164 114H218M258 114H312M356 114H410", 1.4, "#444"), 2.017)
pic(288, 95, 60, L("M236 98V143", 7, "#222") + lantern(236, 52, 93, 46, 4.6) + trap((167, 300, 143), (143, 329, 261), "#ffff5f", sw=5)
    + L("M4 262H473", 4.6, "#333") + L("M57 277H201M285 277H429M176 292H318", 4, "#555"), 4.99)


def main(out, scale=8):
    os.makedirs(out, exist_ok=True)
    for n, (w, h, s) in PICS.items():
        cairosvg.svg2png(bytestring=s.encode(), write_to=os.path.join(out, f"image{n}.png"), output_width=w * scale, output_height=h * scale)
    print(len(PICS), "pictures")


if __name__ == "__main__":
    main(sys.argv[1])
