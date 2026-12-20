"""Wave 5 (2026-12-20): pictures for the official water terms (ПСВВШУ, model form of boat rules). Own drawings.

The text of these terms is quoted word for word in the glossary; a picture only shows what the term names.
"""
import math

from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, water, boat, person, seated

SEA = BLUE
NIGHT_SKY, NIGHT_SEA = "#1C2230", "#2B3350"


# ---------- helpers ----------
def night(t):
    return bg(t, NIGHT_SKY) + f'<path d="M0 116 Q 78 110 156 116 T 312 116 L312 170 L0 170 Z" fill="{NIGHT_SEA}"/>'


def glow(x, y, col, r=6, halo=14, op=.35):
    return f'<circle cx="{x}" cy="{y}" r="{halo}" fill="{col}" opacity="{op}"/><circle cx="{x}" cy="{y}" r="{r}" fill="{col}"/>'


def hull(t, x, y, ln=120, h=22, col=None, cabin=True, hi=False):
    """Side view of a river vessel: bow to the right, waterline at y."""
    col = HI if hi else (col or ("#DDE3EE" if not t.dark else "#5A6170"))
    o = f'<path d="M{x} {y-h} L{x+ln} {y-h} Q {x+ln-8} {y-4} {x+ln-24} {y+4} L{x+12} {y+4} Q {x+2} {y-6} {x} {y-h} Z" fill="{col}"/>'
    o += f'<rect x="{x}" y="{y-h}" width="{ln}" height="5" fill="{BLUE if not hi else "#C4602E"}"/>'
    if cabin:
        o += f'<rect x="{x+ln*0.18}" y="{y-h-20}" width="{ln*0.26}" height="20" rx="3" fill="{t.ink2}" opacity=".8"/>'
        o += f'<rect x="{x+ln*0.21}" y="{y-h-16}" width="{ln*0.2}" height="8" rx="2" fill="#FFFFFF" opacity=".55"/>'
    return o


def barge(t, x, y, ln=110, h=16, hi=False):
    col = HI if hi else ("#B98B5E" if not t.dark else "#7A5E44")
    return f'<path d="M{x} {y-h} L{x+ln} {y-h} L{x+ln-6} {y+4} L{x+6} {y+4} Z" fill="{col}"/><rect x="{x+8}" y="{y-h-8}" width="{ln-16}" height="8" rx="2" fill="{grey(t)}"/>'


def top_boat(t, x, y, ang=0, ln=56, wd=20, col=None, hi=False):
    """Top view of a small vessel pointing along ang (0 = right)."""
    col = HI if hi else (col or ("#F4F4F6" if not t.dark else "#C9CEDA"))
    return (f'<g transform="translate({x},{y}) rotate({ang})"><path d="M{-ln/2} {-wd/2} L{ln/6} {-wd/2} Q {ln/2} {-wd/3} {ln/2} 0 Q {ln/2} {wd/3} {ln/6} {wd/2} L{-ln/2} {wd/2} Z" fill="{col}" stroke="#00000022"/>'
            f'<rect x="{-ln/6}" y="{-wd/4}" width="{ln/4}" height="{wd/2}" rx="3" fill="{BLUE}" opacity=".6"/></g>')


def river(t):
    """Top view of a river between two banks."""
    g = "#263229" if t.dark else "#DDEBD8"
    return bg(t, g) + f'<rect x="0" y="40" width="{W}" height="90" fill="{SEA}" opacity=".45"/>'


def sound(t, bars, title, unit="с"):
    """Sound timeline: bars = [(start, length)] in seconds, 1 s = 18 px."""
    o = bg(t)
    o += f'<rect x="28" y="82" width="12" height="16" rx="2" fill="{t.ink}"/><path d="M40 82 L56 70 L56 110 L40 98 Z" fill="{t.ink}"/>'
    o += f'<line x1="70" y1="112" x2="292" y2="112" stroke="{t.ink2}" stroke-width="2"/>'
    for s, ln in bars:
        o += f'<rect x="{70+s*18}" y="80" width="{max(ln*18, 3)}" height="20" rx="4" fill="{HI}"/>'
    for i in range(0, 13):
        o += f'<line x1="{70+i*18}" y1="108" x2="{70+i*18}" y2="116" stroke="{t.ink2}" stroke-width="1.5"/>'
    o += f'<text x="292" y="132" text-anchor="end" font-size="10" font-weight="700" fill="{t.ink2}">{unit}</text>'
    return o + cap(t, title, HI)


def sector(x, y, r, a0, a1, col, op=.35):
    """Light sector from angle a0 to a1 (degrees, 0 = right, clockwise in SVG)."""
    x0, y0 = x + r * math.cos(math.radians(a0)), y + r * math.sin(math.radians(a0))
    x1, y1 = x + r * math.cos(math.radians(a1)), y + r * math.sin(math.radians(a1))
    large = 1 if (a1 - a0) % 360 > 180 else 0
    return f'<path d="M{x} {y} L{x0:.1f} {y0:.1f} A {r} {r} 0 {large} 1 {x1:.1f} {y1:.1f} Z" fill="{col}" opacity="{op}"/>'


def lights_top(t, sectors, title, col=AMBER):
    o = bg(t, NIGHT_SKY if t.dark else None)
    for a0, a1, c in sectors:
        o += sector(156, 92, 66, a0, a1, c)
    o += top_boat(t, 156, 92, 0, 64, 22)
    return o + cap(t, title, col)


# ---------- pictures ----------
def p_barzha(t):
    o = water(t) + barge(t, 128, 112, 140, hi=True) + hull(t, 50, 112, 74, 20)
    return o + arrow("M200 70 L270 70", t.ink, False, 3) + cap(t, "баржа, що штовхається", HI)


def p_kolory(t):
    o = night(t)
    for i, c in enumerate(("#FFFFFF", RED, GREEN, AMBER, "#4C7DFF")):
        o += glow(76 + i * 40, 80, c, 9, 18)
    return o + cap(t, "білий, червоний, зелений, жовтий, синій", AMBER, 156, 22, 9)


def p_vitryl(t):
    o = water(t) + hull(t, 90, 112, 130, 18, cabin=False)
    o += f'<line x1="160" y1="94" x2="160" y2="30" stroke="{t.ink}" stroke-width="4"/>'
    o += f'<path d="M164 32 L164 90 L214 90 Z" fill="{HI}"/><path d="M156 38 L156 90 L116 90 Z" fill="#FFFFFF" opacity=".85" stroke="#00000022"/>'
    return o + cap(t, "вітрильне судно", HI, 156, 22)


def p_den(t):
    o = water(t) + glow(240, 52, AMBER, 18, 30, .3) + hull(t, 60, 112, 120, 20)
    return o + cap(t, "від сходу до заходу сонця", AMBER)


def p_nich(t):
    o = night(t) + f'<circle cx="244" cy="46" r="16" fill="#E9E4D0"/><circle cx="252" cy="40" r="14" fill="{NIGHT_SKY}"/>'
    o += hull(t, 60, 112, 120, 20, "#5A6170") + glow(170, 98, GREEN, 4, 9) + glow(110, 60, "#FFFFFF", 4, 9)
    return o + cap(t, "від заходу до сходу сонця", BLUE)


def p_plit(t):
    o = water(t)
    for i in range(6):
        o += f'<rect x="{96+i*20}" y="96" width="18" height="20" rx="8" fill="{HI if i % 2 else "#C4602E"}"/>'
    o += f'<rect x="92" y="100" width="128" height="4" fill="{t.ink2}"/><rect x="92" y="108" width="128" height="4" fill="{t.ink2}"/>'
    return o + cap(t, "пліт", HI)


def p_zchal(t):
    o = river(t) + top_boat(t, 140, 70, 0, 110, 30) + top_boat(t, 140, 102, 0, 110, 30, hi=True)
    o += "".join(f'<line x1="{x}" y1="80" x2="{x}" y2="92" stroke="{t.ink}" stroke-width="4"/>' for x in (110, 170))
    return o + arrow("M210 86 L280 86", t.ink, False, 3) + cap(t, "борт до борту", HI, 156, 22)


def p_korotkyi(t):
    return sound(t, [(1, 1)], "короткий звук ≈ 1 с")


def p_lichter(t):
    o = water(t) + hull(t, 30, 112, 250, 30, cabin=False)
    o += barge(t, 70, 76, 80, 14, hi=True) + barge(t, 170, 76, 80, 14)
    return o + cap(t, "ліхтер", HI, 156, 22)


def p_motorne(t):
    o = water(t) + hull(t, 70, 112, 160, 24, hi=False)
    o += f'<rect x="96" y="54" width="12" height="20" fill="{t.ink}"/>' + "".join(f'<circle cx="{102+i*6}" cy="{46-i*8}" r="{4+i*2}" fill="{grey(t)}" opacity=".6"/>' for i in range(3))
    o += f'<path d="M70 120 L58 124 M64 114 L64 130" stroke="{HI}" stroke-width="5" stroke-linecap="round"/>'
    return o + cap(t, "моторне судно", BLUE, 220, 22)


def p_stoianka(t):
    o = water(t) + hull(t, 70, 112, 150, 22)
    o += f'<path d="M200 96 L230 150" stroke="{t.ink2}" stroke-width="3" stroke-dasharray="4 3"/>'
    o += f'<path d="M230 140 L230 158 M220 152 Q 230 162 240 152" stroke="{HI}" stroke-width="5" fill="none" stroke-linecap="round"/>'
    return o + cap(t, "на якорі", HI)


def p_khid(t):
    o = water(t) + hull(t, 90, 112, 150, 22)
    o += "".join(f'<path d="M{86-i*22} {110+i*6} q 14 -10 28 0" stroke="#FFFFFF" stroke-width="3" fill="none"/>' for i in range(3))
    return o + arrow("M250 70 L296 70", HI, False, 3) + cap(t, "на ходу", HI)


def p_sporuda(t):
    o = water(t) + f'<rect x="70" y="96" width="170" height="20" rx="4" fill="{grey(t)}"/><rect x="96" y="62" width="110" height="34" rx="4" fill="{HI}"/>'
    o += "".join(f'<rect x="{106+i*26}" y="70" width="16" height="12" rx="2" fill="#FFFFFF" opacity=".7"/>' for i in range(4))
    o += f'<path d="M60 90 L40 70 M250 90 L270 70" stroke="{t.ink2}" stroke-width="3"/>'
    return o + cap(t, "плавуча споруда", HI, 156, 22)


def p_zasib(t):
    o = water(t) + f'<rect x="80" y="96" width="160" height="20" rx="4" fill="{grey(t)}"/>'
    o += f'<path d="M130 96 L130 50 L250 30" stroke="{HI}" stroke-width="7" fill="none" stroke-linejoin="round"/><path d="M250 30 L250 80" stroke="{t.ink}" stroke-width="2"/><rect x="242" y="80" width="16" height="10" fill="{t.ink}"/>'
    o += f'<rect x="110" y="74" width="40" height="22" rx="3" fill="{t.ink2}"/>'
    return o + cap(t, "плавучий засіб", HI, 120, 22)


def p_porom(t):
    g = "#263229" if t.dark else "#DDEBD8"
    o = bg(t, g) + f'<rect x="60" y="0" width="192" height="{H}" fill="{SEA}" opacity=".45"/>'
    o += top_boat(t, 156, 96, 0, 100, 40, hi=True) + car(140, 96, 0, BLUE, 26, 14) + car(172, 96, 0, AMBER, 26, 14)
    o += arrow("M80 60 L232 60", t.ink, True, 2.5)
    return o + cap(t, "пором", HI, 156, 22)


def p_seria(t):
    return sound(t, [(1 + i * 0.5, 0.25) for i in range(6)], "щонайменше 6 звуків по ¼ с")


def p_sklad(t):
    o = water(t) + hull(t, 40, 112, 90, 20) + barge(t, 140, 112, 90)
    o += f'<rect x="128" y="96" width="14" height="6" fill="{HI}"/><rect x="128" y="104" width="14" height="6" fill="{HI}"/>'
    return o + cap(t, "склад суден", HI)


def p_buksyr(t):
    o = water(t) + hull(t, 190, 112, 90, 20) + barge(t, 30, 112, 100)
    o += f'<path d="M130 100 Q 160 110 190 100" stroke="{HI}" stroke-width="3" fill="none"/>'
    return o + arrow("M230 66 L290 66", t.ink, False, 3) + cap(t, "склад, що буксирується", HI)


def p_shtovkh(t):
    o = water(t) + barge(t, 120, 112, 90) + barge(t, 212, 112, 80) + hull(t, 40, 112, 78, 20, hi=True)
    return o + arrow("M200 66 L280 66", t.ink, False, 3) + cap(t, "склад, що штовхається", HI)


def p_utoma(t):
    o = water(t) + boat(t) + seated(t, 150, 92, BLUE)
    o += "".join(f'<text x="{170+i*14}" y="{56-i*10}" font-size="{12+i*3}" font-weight="800" fill="{HI}">z</text>' for i in range(3))
    return o + cap(t, "стан утоми", HI)


def p_sudno(t):
    o = water(t) + hull(t, 50, 112, 210, 26)
    return o + cap(t, "судно", BLUE)


def p_rybal(t):
    o = water(t) + hull(t, 70, 112, 140, 22)
    o += f'<path d="M190 90 L250 40 L250 124" stroke="{t.ink}" stroke-width="3" fill="none"/>'
    o += f'<path d="M236 124 L276 124 L268 150 L244 150 Z" fill="none" stroke="{HI}" stroke-width="2" stroke-dasharray="3 3"/>'
    return o + cap(t, "судно риболовне", HI, 140, 22)


def p_tryvalyi(t):
    return sound(t, [(1, 4)], "тривалий звук ≈ 4 с")


def p_tryton(t):
    o = bg(t) + f'<line x1="40" y1="120" x2="292" y2="120" stroke="{t.ink2}" stroke-width="2"/>'
    for k in range(3):
        for j, hgt in enumerate((40, 26, 14)):
            o += f'<rect x="{46+k*84+j*22}" y="{116-hgt}" width="18" height="{hgt}" rx="3" fill="{(HI, AMBER, BLUE)[j]}"/>'
    return o + cap(t, "3 тони × 3 рази", HI)


def p_chastyi(t):
    o = night(t) + glow(156, 70, AMBER, 9, 20)
    o += "".join(f'<rect x="{60+i*16}" y="132" width="6" height="12" rx="2" fill="{AMBER}"/>' for i in range(13))
    return o + cap(t, "50–60 проблисків за хвилину", AMBER)


def p_yaskr(t):
    o = night(t)
    for i, (r, h) in enumerate(((10, 30), (8, 20), (6, 12))):
        o += glow(86 + i * 70, 76, "#FFFFFF", r, h, .3)
    o += "".join(label(t, 86 + i * 70, 124, s, t.card, t.ink, 9) for i, s in enumerate(("яскравий", "ясний", "звичайний")))
    return o + cap(t, "сила світла вогнів", AMBER)


def p_zustrich(t):
    o = river(t) + top_boat(t, 96, 72, 0, 70, 24) + top_boat(t, 216, 104, 180, 70, 24, hi=True)
    return o + arrow("M140 72 L176 72", t.ink, False, 3) + arrow("M172 104 L136 104", HI, False, 3) + cap(t, "зустрічне плавання", HI, 156, 22)


def p_obgin(t):
    o = river(t) + top_boat(t, 120, 104, 0, 70, 24) + top_boat(t, 170, 70, 0, 70, 24, hi=True)
    return o + arrow("M90 70 L126 70", HI, True, 2.5) + arrow("M214 70 L262 70", HI, False, 3) + cap(t, "обгін", HI, 156, 22)


def p_kursy(t):
    o = river(t) + top_boat(t, 90, 72, 20, 60, 22) + top_boat(t, 222, 72, 160, 60, 22, hi=True)
    return o + arrow("M120 84 L150 96", t.ink, True, 2.5) + arrow("M192 84 L162 96", HI, True, 2.5) + cap(t, "курси, що перетинаються", HI, 156, 22)


def p_topovyi(t):
    return lights_top(t, [(-112.5, 112.5, "#FFFFFF" if t.dark else AMBER)], "топовий вогонь · 225°")


def p_bortovi(t):
    return lights_top(t, [(0, 112.5, GREEN), (-112.5, 0, RED)], "бортові вогні", GREEN)


def p_kormovyi(t):
    return lights_top(t, [(112.5, 247.5, "#FFFFFF" if t.dark else AMBER)], "кормовий вогонь · 135°")


def p_zvidusil(t):
    return lights_top(t, [(0, 359.9, "#FFFFFF" if t.dark else AMBER)], "видний звідусіль · 360°")


def p_bik(t):
    o = river(t) + arrow("M80 86 L270 86", t.line, False, 3) + person(t, 50, 100, HI, 0.6)
    o += label(t, 156, 30, "лівий бік", t.card, t.ink, 9) + label(t, 156, 146, "правий бік", t.card, t.ink, 9)
    return o + cap(t, "обличчям за течією", HI, 236, 152, 9)


def buoy(t, x, y, col, light=None):
    o = f'<path d="M{x-14} {y} L{x+14} {y} L{x+8} {y-30} L{x-8} {y-30} Z" fill="{col}"/><rect x="{x-2}" y="{y-44}" width="4" height="14" fill="{t.ink}"/>'
    return o + (glow(x, y - 48, light, 5, 12) if light else "")


def p_vogon(t):
    return night(t) + buoy(t, 156, 118, GREEN, "#FFFFFF") + cap(t, "вогонь навігаційного знака", AMBER)


def timeline(t, on):
    o = f'<line x1="40" y1="140" x2="280" y2="140" stroke="{t.ink2}" stroke-width="2"/>'
    return o + "".join(f'<rect x="{40+s*20}" y="128" width="{ln*20}" height="10" rx="3" fill="{AMBER}"/>' for s, ln in on)


def p_postiinyi(t):
    return night(t) + glow(156, 66, AMBER, 9, 20) + timeline(t, [(0, 12)]) + cap(t, "постійний вогонь", AMBER)


def p_rytm(t):
    return night(t) + glow(156, 66, AMBER, 9, 20) + timeline(t, [(0, 1), (3, 1), (6, 1), (9, 1)]) + cap(t, "ритмічний вогонь", AMBER)


def p_bezpeka(t):
    o = water(t) + boat(t) + f'<circle cx="260" cy="60" r="22" fill="none" stroke="{HI}" stroke-width="9"/>'
    o += f'<path d="M248 60 L257 69 L274 50" stroke="{GREEN}" stroke-width="5" fill="none" stroke-linecap="round"/>'
    return o + cap(t, "безпека плавання", GREEN, 120, 22)


def p_dvyhun(t):
    return water(t) + boat(t, hi="motor") + cap(t, "двигун підвісний", HI)


def p_dokument(t):
    o = bg(t) + f'<rect x="86" y="40" width="140" height="90" rx="10" fill="{t.card}" stroke="{BLUE}" stroke-width="3"/>'
    o += f'<rect x="98" y="54" width="34" height="42" rx="4" fill="{grey(t)}"/>' + top_boat(t, 186, 66, 0, 50, 16, hi=True)
    o += "".join(f'<rect x="144" y="{88+i*10}" width="{70-i*14}" height="5" rx="2" fill="{t.ink2}"/>' for i in range(3))
    return o + cap(t, "посвідчення судноводія", BLUE, 156, 152)


def p_nadvod(t):
    o = water(t) + f'<path d="M20 40 L40 140 M292 40 L272 140" stroke="{t.ink}" stroke-width="5"/>'
    o += f'<path d="M30 46 Q 156 86 282 46" stroke="{HI}" stroke-width="3" fill="none"/><path d="M30 56 Q 156 96 282 56" stroke="{HI}" stroke-width="3" fill="none"/>'
    o += hull(t, 110, 120, 90, 16)
    return o + cap(t, "надводний перехід", HI, 156, 22)


def p_postanova(t):
    o = bg(t) + f'<rect x="100" y="34" width="112" height="112" rx="8" fill="{t.card}" stroke="{grey(t)}" stroke-width="2"/>'
    o += f'<path d="M130 60 L130 100 M130 62 L176 62 L176 76" stroke="{HI}" stroke-width="5" fill="none"/><rect x="170" y="76" width="12" height="10" fill="{HI}"/>'
    o += "".join(f'<rect x="114" y="{108+i*10}" width="{84-i*18}" height="5" rx="2" fill="{t.ink2}"/>' for i in range(3))
    return o + cap(t, "постанова по порту", BLUE, 156, 22)


def p_pidvod(t):
    o = water(t) + f'<rect x="0" y="140" width="{W}" height="30" fill="#A8794E" opacity=".8"/>'
    o += f'<rect x="0" y="146" width="{W}" height="9" rx="4" fill="{HI}"/>' + hull(t, 110, 116, 90, 16)
    return o + cap(t, "підводний перехід", HI, 156, 22)


def p_prokat(t):
    o = water(t) + f'<rect x="30" y="92" width="252" height="10" fill="#A8794E"/>'
    o += "".join(top_boat(t, 70 + i * 60, 120, 0, 44, 16, hi=(i == 1)) for i in range(4))
    o += f'<rect x="40" y="56" width="4" height="36" fill="{t.ink}"/><rect x="30" y="44" width="40" height="16" rx="3" fill="{HI}"/>'
    return o + cap(t, "прокатний пункт", HI, 180, 22)


def p_sport(t):
    o = river(t) + top_boat(t, 120, 70, 0, 50, 18, hi=True) + top_boat(t, 90, 104, 0, 50, 18)
    o += "".join(glow(230 + (i % 2) * 20, 56 + i * 16, AMBER, 4, 0, 0) for i in range(4))
    o += f'<path d="M270 40 L270 130" stroke="{t.ink}" stroke-width="3"/><path d="M270 40 L294 48 L270 56 Z" fill="{RED}"/>'
    return o + cap(t, "спортивні заходи", HI, 156, 22)


def p_vidpoch(t):
    o = water(t) + f'<path d="M0 104 Q 60 96 120 110 L120 170 L0 170 Z" fill="#E8D3A6" opacity="{.6 if t.dark else 1}"/>'
    o += f'<path d="M50 104 L50 60" stroke="{t.ink}" stroke-width="3"/><path d="M20 66 Q 50 40 80 66 Z" fill="{HI}"/>'
    o += "".join(f'<circle cx="{150+i*24}" cy="124" r="5" fill="{RED if i % 2 else "#FFFFFF"}"/>' for i in range(7))
    return o + person(t, 90, 120, BLUE, 0.6) + cap(t, "місце масового відпочинку", HI, 200, 22, 9)


PICS = {
    "barzha": ("Баржа, що штовхається", p_barzha),
    "kolory_vogniv": ("Білий вогонь, червоний вогонь, зелений вогонь, жовтий вогонь і синій вогонь", p_kolory),
    "vitryl": ("Вітрильне судно", p_vitryl),
    "den_v": ("День", p_den),
    "plit": ("З’єднання плавучого матеріалу", p_plit),
    "zchal": ("Зчалена група", p_zchal),
    "korot_zv": ("Короткий звук", p_korotkyi),
    "lichter": ("Ліхтер", p_lichter),
    "motorne": ("Моторне судно", p_motorne),
    "stoianka_v": ("На стоянці", p_stoianka),
    "khid_v": ("На ходу", p_khid),
    "nich_v": ("Ніч", p_nich),
    "sporuda": ("Плавуча споруда", p_sporuda),
    "zasib": ("Плавучий засіб", p_zasib),
    "porom": ("Пором", p_porom),
    "seria_zv": ("Серія дуже коротких звуків", p_seria),
    "sklad": ("Склад суден", p_sklad),
    "sklad_buks": ("Склад суден, що буксирується", p_buksyr),
    "sklad_shtovkh": ("Склад суден, що штовхається", p_shtovkh),
    "utoma": ("Стан утоми", p_utoma),
    "sudno": ("Судно", p_sudno),
    "rybal": ("Судно риболовне", p_rybal),
    "tryv_zv": ("Тривалий звук", p_tryvalyi),
    "tryton": ("Тритональний звуковий сигнал", p_tryton),
    "chastyi": ("Частий проблисковий вогонь", p_chastyi),
    "yaskr": ("Яскравий вогонь, ясний вогонь і звичайний вогонь", p_yaskr),
    "zustrich": ("Зустрічне плавання", p_zustrich),
    "obgin_v": ("Обгін (судноплавство)", p_obgin),
    "kursy": ("Курси, що перетинаються", p_kursy),
    "topovyi": ("Топовий вогонь", p_topovyi),
    "bortovi": ("Бортові вогні", p_bortovi),
    "kormovyi": ("Кормовий вогонь", p_kormovyi),
    "zvidusil": ("Вогонь, видний звідусіль", p_zvidusil),
    "bik": ("Правий бік і лівий бік", p_bik),
    "vogon_nav": ("Вогонь", p_vogon),
    "postiinyi": ("Постійний вогонь", p_postiinyi),
    "rytm": ("Ритмічний вогонь", p_rytm),
    "bezpeka_pl": ("Безпека плавання судна", p_bezpeka),
    "dvyhun_pidv": ("Двигун підвісний", p_dvyhun),
    "dokument": ("Документ на право управління", p_dokument),
    "nadvod": ("Надводний перехід", p_nadvod),
    "postanova": ("Обов’язкова постанова по порту", p_postanova),
    "pidvod": ("Підводний перехід", p_pidvod),
    "prokat": ("Прокатний пункт", p_prokat),
    "sport": ("Спортивні заходи", p_sport),
    "vidpoch": ("Місця масового відпочинку людей на водних об’єктах", p_vidpoch),
}
