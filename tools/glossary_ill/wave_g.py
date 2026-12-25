"""Wave 7 (2026-12-24): remaining transmission, chassis, safety, electrics, service, moto and boat terms. Own drawings."""
import math

from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, cylinder, engine_box, dash, gauge, person, seated, chassis, water, boat, wheel_side
from wave_c import front_view, strut
from wave_e import hull, river, top_boat
from wave_f import PALE, chain, ground, rail, steering_small

OILC = AMBER


def panes(t, *items):
    """Two side-by-side cards for a comparison: items = [(caption, colour, svg)]."""
    o = bg(t)
    for i, (s, c, inner) in enumerate(items):
        x = 8 + i * 150
        o += rct(x, 10, 146, 126, t.card, 10, .55) + inner + label(t, x + 73, 152, s, c, "#2B2416" if c in (AMBER, ORANGE) else "#FFFFFF", 9)
    return o


def tw(x, y, ang, col):
    """Top-down wheel turned by ang."""
    return at(x, y, rct(-14, -6, 28, 12, col, 4), 1, ang)


# ---------- transmission ----------
def p_transm(t):
    ex = engine_box(t, 230, 85, 34, 40) + rct(203, 68, 8, 34, HI, 2) + rct(170, 72, 32, 26, HI, 5) + ln("M170 85 L112 85", HI, 6) + dot(104, 85, 13, HI) + ln("M104 54 L104 116", HI, 5)
    return chassis(t, "R", ex, name="від двигуна до коліс") + note(t, 190, 20, "зчеплення і коробка", 8) + note(t, 142, 72, "вал", 8) + note(t, 62, 20, "диференціал", 8)


def p_gidrotr(t):
    o = bg(t) + rct(28, 76, 70, 16, t.ink2, 2) + rct(214, 76, 70, 16, t.ink2, 2)
    o += shp("M152 26 Q96 26 96 84 Q96 142 152 142 Z", BLUE) + shp("M160 26 Q216 26 216 84 Q216 142 160 142 Z", HI)
    o += "".join(ln(f"M150 {y} L{x} {y2}", "#FFFFFF", 2, None, .6) + ln(f"M162 {y} L{312-x} {y2}", "#FFFFFF", 2, None, .6) for y, x, y2 in ((38, 124, 44), (52, 108, 62), (116, 108, 106), (130, 124, 124)))
    o += arrow("M126 58 Q156 34 186 58", AMBER, False, 3) + arrow("M186 110 Q156 134 126 110", AMBER, False, 3)
    return o + note(t, 52, 60, "від двигуна", 8) + note(t, 262, 60, "до коробки", 8) + cap(t, "обертання передає рідина", AMBER, 156, 157, 9)


def axle(t, l, r, mid, name, col=HI):
    """Driven axle seen from behind: l, r = arrow strengths on the wheels."""
    o = bg(t) + rct(0, 134, 156, 36, t.ground, 0, .5) + rct(156, 134, 156, 36, "#7C5F43", 0, .8)
    o += rct(66, 78, 180, 12, t.ink2, 3) + "".join(rct(x, 36, 30, 98, t.ink, 9) for x in (38, 244)) + mid
    for x, k in ((53, l), (259, r)):
        o += arrow(f"M{x} {84+k/2} L{x} {84-k/2}", GREEN if k > 20 else RED, False, 4) if k else ""
    return o + cap(t, name, col, 156, 24, 9) + note(t, 78, 152, "асфальт", 8) + note(t, 234, 152, "бруд", 8)


def p_lsd(t):
    return axle(t, 46, 30, dot(156, 84, 27, grey(t)) + "".join(rct(x, 66, 4, 36, HI, 1) for x in (138, 145, 163, 170)) + hub(t, 156, 84, 7, t.ink, 8), "фрикціони стримують різницю обертів")


def p_blok(t):
    return axle(t, 44, 44, dot(156, 84, 27, HI) + rct(147, 80, 18, 15, "#FFFFFF", 3) + ln("M150 80 L150 75 A6 6 0 0 1 162 75 L162 80", "#FFFFFF", 3), "обидва колеса крутяться разом")


def p_reduktor(t):
    o = bg(t) + rct(54, 26, 204, 112, grey(t), 16, .35) + hub(t, 104, 84, 17, t.ink2, 8) + hub(t, 176, 84, 46, HI, 20) + ln("M20 84 L96 84", t.ink2, 6) + ln("M184 84 L292 84", t.ink2, 6)
    return o + note(t, 42, 66, "швидко", 8) + note(t, 276, 66, "сильно", 8) + cap(t, "мала шестерня крутить велику", HI, 156, 154, 9)


def gearbox(t, mid=None, hi=None):
    g = grey(t)
    o = bg(t) + rct(56, 24, 200, 118, g, 14, .35) + rct(20, 50, 90, 8, t.ink2, 2) + rct(126, 50, 166, 8, HI if hi == "out" else t.ink2, 2) + rct(70, 108, 174, 8, mid or t.ink2, 2)
    for x, a in ((84, 14), (134, 32), (166, 26), (198, 19), (228, 12)):
        o += rct(x, 54 - a, 14, 2 * a, HI if hi == "gears" else g, 3) + rct(x, 112 - (56 - a), 14, 2 * (56 - a) if 56 - a < 30 else 56, mid or t.ink2, 3)
    return o


def p_korobka(t):
    return gearbox(t, None, "gears") + note(t, 40, 38, "двигун", 8) + note(t, 280, 38, "колеса", 8) + cap(t, "пари шестерень = передачі", HI, 156, 157, 9)


def p_promizh(t):
    return gearbox(t, HI) + note(t, 38, 38, "первинний", 8) + note(t, 276, 38, "вторинний", 8) + cap(t, "проміжний вал", HI, 156, 157, 9)


def p_synkhr(t):
    o = bg(t) + rct(24, 80, 264, 10, t.ink2, 2)
    for x, c, w, h in ((74, grey(t), 34, 104), (156, t.ink2, 26, 84), (222, grey(t), 34, 84)):
        o += rct(x - w / 2, 85 - h / 2, w, h, c, 4) + "".join(ln(f"M{x-w/2+3} {y} L{x+w/2-3} {y}", "#00000033", 1.5) for y in range(int(85 - h / 2 + 7), int(85 + h / 2), 9))
    o += shp("M104 48 L118 54 L118 116 L104 122 Z", HI) + shp("M198 54 L184 60 L184 110 L198 116 Z", HI) + arrow("M144 30 L112 30", t.ink, False, 2.5)
    return o + cap(t, "кільце вирівнює швидкість", HI, 156, 154, 9) + note(t, 222, 28, "шестерня", 8) + note(t, 184, 132, "муфта", 8)


def p_overdr(t):
    o = bg(t) + hub(t, 112, 82, 42, grey(t), 18) + hub(t, 190, 82, 28, HI, 12) + arrow("M66 58 A54 54 0 0 1 92 30", t.ink, False, 2.5) + arrow("M214 46 A46 46 0 0 1 234 88", HI, False, 3.5)
    return o + note(t, 74, 146, "двигун 2000 об/хв", 9) + cap(t, "вал 3000 об/хв", HI, 234, 146, 9) + note(t, 246, 24, "нижчі оберти на трасі", 8)


def p_ved_dysk(t):
    o = bg(t) + dot(156, 82, 62, HI) + dot(156, 82, 36, metal(t)) + "".join(ln(f"M156 {21} L156 {45}", "#00000055", 2.5).replace("<path", f'<path transform="rotate({a} 156 82)"') for a in range(0, 360, 30))
    o += "".join(rct(149, 51, 14, 9, GREEN, 3).replace("<rect", f'<rect transform="rotate({a} 156 82)"') for a in range(0, 360, 60)) + hub(t, 156, 82, 12, t.ink, 10)
    return o + cap(t, "накладки", HI, 50, 44, 9) + label(t, 262, 60, "пружини", GREEN, "#FFFFFF", 9) + ln("M236 62 L180 68", t.ink2, 1.2) + note(t, 256, 118, "маточина", 9) + ln("M232 114 L170 88", t.ink2, 1.2)


def clutch(t, bearing, fork=True):
    o = rct(70, 26, 20, 116, grey(t), 4) + rct(92, 34, 9, 100, "#A26B3C", 2) + rct(103, 38, 12, 92, metal(t), 3) + ln("M118 42 Q136 74 134 78 M118 126 Q136 94 134 90", t.ink, 4) + rct(20, 79, 50, 10, t.ink2, 2) + rct(92, 80, 200, 8, t.ink2, 2)
    o += rct(138, 66, 14, 36, bearing, 4)
    return o + (ln("M152 92 L176 138", t.ink, 6) if fork else "")


def p_vyzhym(t):
    o = bg(t) + clutch(t, HI) + arrow("M188 84 L158 84", RED, False, 3) + dot(145, 74, 3.5, "#FFFFFF") + dot(145, 94, 3.5, "#FFFFFF")
    return o + cap(t, "підшипник", HI, 190, 54, 9) + note(t, 180, 26, "пелюстки кошика", 8) + ln("M150 32 L130 62", t.ink2, 1.2) + note(t, 220, 146, "вилка", 8)


def p_gidropryv(t):
    o = bg(t) + ln("M42 26 L52 96", t.ink2, 6) + rct(36, 90, 30, 40, t.ink, 6) + rct(80, 60, 52, 24, HI, 5) + rct(92, 44, 24, 16, "#E8D98A", 3) + ln("M48 72 L80 72", t.ink, 4)
    o += ln("M132 72 L168 72 L168 116 L196 116", AMBER, 6) + rct(196, 104, 46, 24, HI, 5) + ln("M242 116 L262 116 L262 70", t.ink, 5) + rct(270, 34, 10, 84, "#A26B3C", 2) + rct(284, 28, 14, 96, grey(t), 3)
    return o + note(t, 110, 30, "головний циліндр", 8) + label(t, 142, 134, "рідина", AMBER, "#2B2416", 9) + note(t, 218, 144, "робочий циліндр", 8) + note(t, 238, 22, "зчеплення", 8)


def p_aktuator(t):
    o = bg(t) + at(8, 0, clutch(t, t.ink2)) + rct(196, 114, 76, 36, HI, 8) + ln("M196 134 L186 134", t.ink, 6) + arrow("M196 134 L180 122", RED, False, 1.6) + tx(234, 137, "привід", 12, "#2B2416")
    o += rct(208, 54, 52, 30, grey(t), 6) + tx(234, 73, "ECU", 12, t.ink) + arrow("M234 84 L234 110", GREEN, True, 2.5)
    o += at(284, 40, ln("M0 -22 L-6 10", t.ink2, 5) + rct(-14, 6, 16, 22, t.ink2, 4)) + ln("M264 18 L300 72", RED, 4)
    return o + note(t, 212, 22, "без педалі", 8) + note(t, 44, 152, "зчеплення", 8)


def p_pidvis(t):
    o = side_scene(t) + side_car(t, "pickup", PALE(t)) + engine_box(t, 224, 98, 38, 20) + ln("M204 106 L92 112", t.ink, 6) + dot(92, 114, 9, t.ink2) + rct(142, 99, 18, 20, HI, 5) + dot(151, 109, 4, "#FFFFFF")
    return o + cap(t, "опора посередині вала", HI, 156, 34, 9) + ln("M151 42 L151 98", HI, 1.5, "3 3") + note(t, 156, 152, "карданний вал", 8)


def p_vektor(t):
    o = bg(t, t.grass) + f'<path d="M20 190 Q30 40 312 34" stroke="{t.road}" stroke-width="86" fill="none"/>'
    o += at(150, 72, rct(-36, -18, 72, 36, "#F4F4F6", 9) + rct(8, -13, 12, 26, BLUE, 3, .8) + "".join(rct(x, y, 18, 8, t.ink if not t.dark else "#15161A", 3) for x in (-32, 14) for y in (-24, 16)), 1, -30)
    o += arrow("M164 40 L206 16", HI, False, 3.5) + arrow("M186 76 L204 66", BLUE, False, 2)
    return o + cap(t, "зовнішньому більше тяги", HI, 88, 20, 9) + label(t, 210, 130, "внутрішньому менше", BLUE, "#FFFFFF", 9)


# ---------- chassis ----------
def p_khodova(t):
    o = side_scene(t) + side_car(t, "sedan", PALE(t), ghost=True) + "".join(at(x, 38, strut(t, 0, 36, 78, "damper"), .8) for x in (92, 222)) + wheel(t, 92, 120, 16) + wheel(t, 222, 120, 16)
    o += "".join(dot(x, 120, 16, "none", 1, HI, 3) for x in (92, 222)) + dot(192, 82, 9, "none", 1, HI, 4) + ln("M196 88 L212 114", HI, 4)
    return o + cap(t, "підвіска, кермо, колеса", HI, 156, 34, 9)


def p_adapt(t):
    def side(x, soft):
        n, a = (3, 10) if soft else (6, 4)
        wave = "M%d 118" % (x - 52) + "".join(f" q{52/n/2*1} {-a*(1 if i % 2 else -1)} {104/n/1} 0" for i in range(n))
        return at(x, 16, strut(t, 0, 0, 74, "damper")) + ln(wave, GREEN if soft else RED, 3)
    return panes(t, ("у місті м'якше", GREEN, side(81, 1)), ("на швидкості щільніше", RED, side(231, 0)))


def rack(t):
    return rct(60, 104, 192, 14, grey(t), 6) + ln("M156 104 L156 56", t.ink2, 6) + steering(t, 156, 40, 22) + ln("M60 111 L34 111 M252 111 L278 111", t.ink2, 5) + rct(16, 90, 18, 42, t.ink, 6) + rct(278, 90, 18, 42, t.ink, 6)


def p_pidsyl(t):
    return bg(t) + rack(t) + rct(166, 66, 48, 26, HI, 7) + bolt(190, 79, "#FFFFFF", .8) + arrow("M196 26 A44 44 0 0 1 204 52", GREEN, False, 3) + cap(t, "електромотор допомагає крутити", HI, 156, 150, 9)


def p_gur(t):
    o = bg(t) + rack(t) + rct(88, 100, 136, 22, HI, 6) + rct(236, 26, 34, 34, "#E8D98A", 5) + dot(253, 78, 14, t.ink2) + ln("M253 60 L253 66 M242 84 L206 100", OILC, 5)
    return o + note(t, 268, 18, "бачок", 8) + note(t, 288, 78, "насос", 8) + cap(t, "тиск рідини штовхає рейку", HI, 156, 150, 9)


def p_liuft(t):
    o = bg(t) + shp("M156 88 L143 24 A66 66 0 0 1 169 24 Z", RED, .55) + steering(t, 156, 88, 48) + ln("M156 88 L156 22", t.ink2, 2, "4 3") + arrow("M136 18 Q156 8 178 18", RED, False, 2.5)
    return o + label(t, 246, 34, "понад 10°", RED, "#FFFFFF", 11) + note(t, 58, 60, "кермо рухається,", 8) + note(t, 58, 78, "колеса ще ні", 8) + note(t, 156, 156, "для легковика це несправність", 8)


def p_bas(t):
    o = bg(t) + ln("M40 24 L40 128 L286 128", t.ink2, 2) + ln("M42 126 Q110 110 150 84 T276 62", grey(t), 4, "7 5") + ln("M42 126 Q64 120 78 50 Q82 40 100 40 L276 40", HI, 5)
    return o + cap(t, "з асистентом", HI, 220, 24, 9) + note(t, 224, 90, "без асистента", 9) + note(t, 66, 14, "сила гальмування", 8) + note(t, 250, 146, "час", 8)


def p_shasi(t):
    ex = rct(96, 60, 122, 8, HI, 2) + rct(96, 102, 122, 8, HI, 2) + "".join(rct(x, 60, 8, 50, HI, 2) for x in (126, 156, 186)) + "".join(dot(x, y, 5, RED) for x in (104, 208) for y in (57, 113)) + ln("M222 70 L236 76", t.ink2, 4) + dot(240, 78, 7, "none", 1, t.ink2, 3)
    return chassis(t, "", ex, body=False, name="рама, підвіска, колеса, кермо") + note(t, 156, 20, "без кузова й двигуна", 8)


def p_mist_a(t):
    o = bg(t) + rct(60, 76, 192, 18, HI, 6) + dot(156, 85, 30, HI) + dot(156, 85, 19, "#FFFFFF", .35) + hub(t, 156, 85, 10, t.ink, 9) + "".join(rct(x, 36, 32, 98, t.ink, 9) for x in (28, 252))
    return o + cap(t, "балка моста", HI, 100, 58, 9) + note(t, 156, 136, "головна передача й диференціал", 8)


def p_torsion(t):
    o = bg(t) + rct(36, 56, 14, 60, t.ink2, 3) + rct(50, 76, 190, 20, HI, 8) + "".join(ln(f"M{x} 95 q8 -10 14 -18", "#FFFFFF", 2.5, None, .7) for x in range(66, 222, 18))
    o += ln("M236 86 L276 122", t.ink, 10) + dot(236, 86, 14, t.ink2) + arrow("M252 60 A30 30 0 0 1 270 92", RED, False, 3)
    return o + cap(t, "стрижень скручується", HI, 146, 48, 9) + note(t, 48, 134, "закріплений", 8) + note(t, 254, 146, "важіль колеса", 8)


def p_gidropn(t):
    o = bg(t) + dot(156, 54, 38, grey(t)) + shp("M122 54 A34 34 0 0 1 190 54 Q156 66 122 54 Z", COL_GAS) + shp("M122 54 A34 34 0 0 0 190 54 Q156 66 122 54 Z", OILC) + rct(146, 90, 20, 40, grey(t), 2) + rct(150, 88, 12, 30, OILC, 1) + ln("M156 118 L156 146", t.ink, 7)
    return o + label(t, 236, 36, "газ пружинить", BLUE, "#FFFFFF", 9) + label(t, 238, 76, "рідина тисне", OILC, "#2B2416", 9) + note(t, 218, 140, "до колеса", 8) + cap(t, "сфера", HI, 74, 54, 10)


COL_GAS = "#8FC4EE"


def p_opora(t):
    o = bg(t) + shp("M70 46 L112 46 L126 32 L186 32 L200 46 L242 46 L242 54 L70 54 Z", t.ink2) + shp("M116 60 Q120 44 156 44 Q192 44 196 60 Z", HI) + rct(130, 60, 52, 8, metal(t), 4) + "".join(dot(x, 64, 3, t.ink) for x in (138, 150, 162, 174)) + at(156, 68, strut(t, 0, 0, 78))
    return o + cap(t, "гумова опора з підшипником", HI, 156, 18, 9) + ln("M156 26 L156 48", HI, 1.5) + note(t, 58, 70, "кузов", 8)


def p_kulak(t):
    o = bg(t) + rct(206, 28, 46, 112, t.ink, 12) + rct(178, 62, 30, 44, metal(t), 5) + shp("M150 32 L168 32 L184 66 L184 102 L166 138 L148 138 L156 84 Z", HI) + dot(158, 32, 8, t.ink2) + dot(156, 138, 8, t.ink2) + ln("M150 84 L84 84", t.ink2, 7) + arrow("M250 18 Q230 6 206 16", GREEN, False, 2.5)
    return o + cap(t, "поворотний кулак", HI, 92, 44, 9) + note(t, 66, 104, "кермова тяга", 8) + note(t, 272, 152, "колесо", 8) + note(t, 196, 122, "маточина", 8)


def p_kolonka(t):
    o = bg(t) + at(80, 48, ln("M-8 -34 L8 34", t.ink, 8)) + ln("M84 48 L150 80", t.ink2, 9) + ln("M108 60 L160 85", HI, 20) + ln("M164 87 L210 110", t.ink2, 8) + dot(212, 111, 8, t.ink) + ln("M212 111 L240 134", t.ink2, 7) + rct(214, 132, 70, 14, grey(t), 5)
    o += "".join(ln(f"M{x} {y} l6 -12", "#FFFFFF", 2, None, .7) for x, y in ((118, 74), (128, 79), (138, 84), (148, 89))) + arrow("M34 52 L62 52", RED, False, 3)
    return o + cap(t, "складається при ударі", HI, 196, 48, 9) + note(t, 250, 156, "рейка", 8) + note(t, 52, 106, "кермо", 8)


def p_rws(t):
    def top(x, f, r):
        c = t.ink
        return rct(x - 22, 24, 44, 98, t.body, 14, .35) + "".join(tw(x + d, 44, -90 + f, c) + tw(x + d, 102, -90 + r, HI) for d in (-22, 22)) + arrow(f"M{x} 82 Q{x} 50 {x+(26 if f*r<0 else 14)} {26 if f*r<0 else 20}", GREEN, True, 2.5)
    return panes(t, ("мала швидкість: навстріч", AMBER, top(81, 24, -14)), ("велика: в один бік", GREEN, top(231, 14, 9)))


def p_kuty(t):
    o = bg(t)
    for x, s in ((54, "розвал"), (156, "сходження"), (258, "кастер")):
        o += rct(x - 47, 26, 94, 96, t.card, 10, .55) + cap(t, s, HI, x, 142, 9)
    o += at(54, 76, rct(-11, -32, 22, 64, t.ink, 7), 1, 12) + ln("M54 34 L54 116", HI, 2.5, "5 4")
    o += at(138, 74, rct(-8, -24, 16, 48, t.ink, 6), 1, 12) + at(174, 74, rct(-8, -24, 16, 48, t.ink, 6), 1, -12) + ln("M136 38 L136 112 M176 38 L176 112", HI, 2.5, "5 4") + arrow("M156 112 L156 92", t.ink2, False, 1.6)
    return o + dot(258, 82, 26, t.ink) + dot(258, 82, 11, "#C9CCD2") + ln("M246 34 L268 114", HI, 4) + ln("M258 34 L258 114", "#8E939B", 2, "4 3")


def p_dokatka(t):
    def w(x, wd, h, c):
        return rct(x - wd / 2, 78 - h / 2, wd, h, c, 9) + "".join(ln(f"M{x-wd/2+5} {y} L{x+wd/2-5} {y-4}", "#FFFFFF", 2, None, .3) for y in range(int(78 - h / 2 + 14), int(78 + h / 2 - 4), 11))
    o = bg(t) + w(70, 50, 112, t.ink if not t.dark else "#4A4D55") + w(150, 24, 100, HI) + dot(246, 74, 34, "#FFFFFF", 1, RED, 7) + tx(246, 83, "80", 26, "#2B2D33")
    return o + note(t, 70, 152, "звичайне", 9) + cap(t, "докатка", HI, 150, 152, 9) + note(t, 246, 128, "зазвичай до 80 км/год", 8)


def p_shlang(t):
    o = bg(t) + ln("M20 40 L98 40", metal(t), 7) + rct(92, 30, 16, 20, t.ink2, 3) + ln("M108 40 Q156 36 150 84 Q148 112 176 108", HI, 12) + rct(170, 98, 14, 20, t.ink2, 3)
    o += dot(248, 88, 54, metal(t)) + dot(248, 88, 18, t.ink2) + shp("M184 78 Q184 120 206 134 L222 118 Q208 106 208 78 Z", RED)
    return o + cap(t, "гнучкий шланг", HI, 92, 92, 9) + note(t, 56, 22, "жорстка трубка", 8) + label(t, 178, 152, "супорт", RED, "#FFFFFF", 9)


def p_ehb(t):
    return chain(t, [("педаль", lambda x, y: ln(f"M{x+6} {y-16} L{x} {y+2}", "#FFFFFF", 4) + rct(x - 8, y, 14, 16, "#FFFFFF", 3), 0), ("датчик", lambda x, y: "".join(ln(f"M{x-10+i*5} {y+8} a{8-i*2} {8-i*2} 0 0 1 {20-i*10} 0", "#FFFFFF", 2.5) for i in range(2)) + dot(x, y + 8, 2.5, "#FFFFFF"), 0),
                     ("насос", lambda x, y: dot(x, y, 14, "#FFFFFF", .85) + shp(f"M{x-5} {y-8} L{x+9} {y} L{x-5} {y+8} Z", "#2B2D33"), 1), ("гальма", lambda x, y: dot(x, y, 16, "#FFFFFF", .85) + shp(f"M{x+6} {y-14} A16 16 0 0 1 {x+6} {y+14} L{x+2} {y+8} L{x+2} {y-8} Z", RED), 0)], 70, GREEN, 50) + label(t, 156, 22, "електричний сигнал замість прямого тиску", GREEN, "#FFFFFF", 9)


# ---------- safety ----------
def p_spian(t):
    o = bg(t) + shp("M64 34 L116 34 L108 104 Q90 114 72 104 Z", "#FFFFFF", .75) + shp("M67 58 L113 58 L108 104 Q90 114 72 104 Z", AMBER) + rct(86, 108, 8, 20, "#C9CCD2", 1) + rct(70, 126, 40, 6, "#C9CCD2", 3)
    o += dot(206, 62, 18, "none", 1, t.ink, 8) + ln("M206 82 L206 128 M206 112 L220 112 M206 126 L222 126", t.ink, 8)
    return o + ln("M128 82 L166 82", t.ink2, 4) + ln("M36 146 L272 22", RED, 7) + label(t, 246, 152, "за кермо не можна", RED, "#FFFFFF", 9)


def p_pasyv(t):
    o = side_scene(t) + side_car(t, "sedan", PALE(t)) + ln("M112 90 L138 66 L200 66 L228 90 L228 114 L112 114 Z", HI, 5) + at(158, 113, seated(t, 0, 0, BLUE), .9) + seat(t, 152, 104, t.ink2)
    o += ln("M150 86 L166 106", RED, 3) + f'<ellipse cx="188" cy="86" rx="11" ry="13" fill="#FFFFFF"/>'
    return o + cap(t, "міцний каркас", HI, 78, 44, 9) + label(t, 164, 28, "ремінь", RED, "#FFFFFF", 9) + note(t, 246, 44, "подушка", 9)


def belted(t, x=120):
    return seat(t, x, 118, t.ink2).replace("<path", f'<path transform="translate({-x*.8},{-118*.8}) scale(1.8)"') + at(x + 6, 118, seated(t, 0, 0, BLUE), 1.8)


def p_perednat(t):
    o = bg(t) + belted(t) + ln("M112 74 L142 108", RED, 6) + ln("M112 74 L78 34", RED, 4) + rct(60, 20, 26, 24, HI, 5) + arrow("M104 52 L88 36", HI, False, 3.5)
    return o + cap(t, "ремінь підтягнуто", HI, 214, 44, 9) + shp("M262 74 l8 16 l18 -6 l-8 16 l14 12 l-19 2 l-2 18 l-13 -13 l-17 7 l6 -17 l-13 -13 l18 -1 Z", RED) + label(t, 252, 152, "мить удару", RED, "#FFFFFF", 9)


def p_prednat2(t):
    o = bg(t) + rct(44, 40, 96, 92, grey(t), 14, .6) + dot(92, 86, 32, RED) + dot(92, 86, 20, "none", 1, "#FFFFFF", 2) + dot(92, 86, 9, t.ink) + ln("M122 76 L286 34", RED, 9) + arrow("M260 62 L190 80", HI, False, 4)
    o += rct(126, 104, 64, 20, HI, 6) + bolt(174, 114, "#FFFFFF", .7) + arrow("M62 60 A40 40 0 0 1 104 46", t.ink, False, 2.5)
    return o + cap(t, "заряд крутить котушку", HI, 214, 142, 9) + label(t, 256, 22, "ремінь", RED, "#FFFFFF", 9) + note(t, 92, 28, "котушка", 8)


def p_obmezh(t):
    o = bg(t) + ln("M40 24 L40 128 L286 128", t.ink2, 2) + ln("M42 126 Q96 118 132 54 Q152 22 174 54 Q204 118 262 126", RED, 4, "7 5") + ln("M42 126 Q90 118 116 74 L196 74 Q220 118 262 126", HI, 5)
    return o + label(t, 234, 40, "без обмежувача", RED, "#FFFFFF", 9) + cap(t, "ремінь трохи відпускає", HI, 156, 104, 9) + note(t, 84, 14, "сила на груди", 8) + note(t, 262, 146, "час удару", 8)


def p_adas(t):
    o = road(t, 20, 150, lanes=4)
    o += beam(180, 85, 118, 22, BLUE, 0, .4) + beam(180, 85, 74, 44, GREEN, 0, .35) + beam(134, 74, 62, 26, AMBER, 200, .45) + beam(134, 96, 62, 26, AMBER, 160, .45) + car(156, 85, 0, BLUE, 52, 26) + car(286, 85, 0, ORANGE, 36, 18)
    return o + label(t, 254, 34, "радар: дистанція", BLUE, "#FFFFFF", 8) + label(t, 232, 138, "камера: смуга", GREEN, "#FFFFFF", 8) + label(t, 66, 34, "сліпі зони", AMBER, "#2B2416", 8)


def p_domed(t):
    o = bg(t)
    for i, (s, c) in enumerate((("безпека", AMBER), ("виклик", BLUE), ("кровотеча", RED), ("СЛР", GREEN))):
        x = 43 + i * 75
        o += rct(x - 32, 34, 64, 78, c, 12) + dot(x - 24, 34, 9, t.card) + tx(x - 24, 38, str(i + 1), 10, t.ink) + note(t, x, 132, s, 9)
    o += ln("M43 52 L63 90 L23 90 Z", "#FFFFFF", 5) + ln("M43 66 L43 76 M43 83 L43 84", "#FFFFFF", 4) + tx(118, 72, "103", 17) + tx(118, 94, "112", 17)
    o += drop(193, 72, "#FFFFFF", 1.7) + shp("M268 96 Q240 76 250 60 Q260 50 268 62 Q276 50 286 60 Q296 76 268 96 Z", "#FFFFFF")
    return o + ln("M252 76 L262 76 L266 68 L272 84 L276 76 L286 76", GREEN, 2.5)


def p_slr(t):
    o = ground(t, 128) + dot(52, 114, 11, BLUE) + rct(64, 104, 96, 20, BLUE, 9) + ln("M158 114 L222 118", BLUE, 13) + dot(118, 34, 12, HI) + ln("M130 48 L158 84", HI, 20) + ln("M130 54 L104 78 L102 102", HI, 9) + ln("M158 88 L150 124 L186 124", HI, 12) + arrow("M78 62 L78 96", RED, False, 3.5)
    return o + rct(206, 24, 92, 52, t.card, 10) + tx(252, 58, "30 : 2", 24, RED) + note(t, 248, 92, "натискання і вдихи", 8) + label(t, 156, 152, "центр грудної клітки, 100–120 за хвилину", RED, "#FFFFFF", 9)


def p_dzhut(t):
    o = bg(t) + ln("M34 74 L176 80 L278 88", "#E2B08E", 34) + rct(96, 54, 22, 48, t.ink, 4) + ln("M86 50 L128 42", RED, 7) + drop(206, 72, RED, 1.2) + shp("M190 78 Q206 70 220 82 Q206 90 190 78 Z", RED)
    return o + rct(132, 112, 84, 30, "#FFFFFF", 5, 1, "#8E939B", 1.5) + tx(174, 132, "14:35", 16, "#2B2D33") + ln("M112 100 L134 118", t.ink2, 1.5) + cap(t, "джгут вище рани", HI, 108, 22, 9) + note(t, 264, 128, "час накладання", 8)


def p_stiikist(t):
    o = bg(t, t.grass) + f'<path d="M-10 128 Q170 132 262 -20" stroke="{t.road}" stroke-width="62" fill="none"/><path d="M-10 128 Q170 132 262 -20" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9" fill="none"/>'
    return o + car(70, 138, -4, GREEN) + arrow("M94 136 Q200 118 248 38", GREEN, False, 3) + arrow("M94 142 Q170 144 268 126", RED, True, 2.5) + label(t, 92, 78, "куди спрямовує водій", GREEN, "#FFFFFF", 8) + label(t, 252, 146, "занос", RED, "#FFFFFF", 9)


def p_vtoma_s(t):
    cup = shp("M-20 -8 L14 -8 L11 18 Q-3 24 -17 18 Z", HI) + ln("M14 -2 Q28 0 12 12", HI, 4) + ln("M-11 -26 q6 6 0 12 M3 -26 q6 6 0 12", "#FFFFFF", 2.5)
    o = bg(t, "#1E2026" if t.dark else "#2E3138") + rct(26, 18, 260, 90, "#15161A", 24) + at(96, 66, cup, 1.2) + tx(200, 58, "Час", 15) + tx(200, 80, "відпочити", 15)
    return o + ln("M40 134 q10 -12 20 0 t14 6 t22 -14 t10 12 t24 -10 t16 12 t14 -6", RED, 3) + label(t, 238, 134, "різкі рухи керма", RED, "#FFFFFF", 9)


# ---------- electrics ----------
def ecu(t, x, y, s="", w=64, h=44, col=None):
    return rct(x - w / 2, y - h / 2, w, h, col or HI, 7) + "".join(rct(x - w / 2 + 8 + i * 9, y + h / 2, 4, 7, t.ink2, 0) for i in range(int((w - 12) / 9))) + (tx(x, y + 5, s, 12, "#2B2416") if s else "")


def p_tcu(t):
    o = bg(t) + ecu(t, 70, 78, "TCU") + rct(180, 34, 100, 90, grey(t), 14) + "".join(hub(t, x, 80, r, t.ink2, n) for x, r, n in ((208, 17, 8), (246, 14, 8))) + arrow("M108 78 L172 78", GREEN, True, 3)
    return o + tx(230, 54, "2 → 3", 13, t.ink) + label(t, 140, 58, "команда", GREEN, "#FFFFFF", 8) + note(t, 230, 142, "автоматична коробка", 8) + cap(t, "блок керування", HI, 70, 142, 9)


def p_bcm(t):
    o = bg(t)
    pts = ((50, 40, "світло"), (262, 40, "склопідйомник"), (50, 118, "замок"), (262, 118, "двірник"))
    o += "".join(ln(f"M156 80 L{x} {y}", GREEN, 2.5, "5 4") for x, y, _ in pts) + ecu(t, 156, 80, "BCM", 70)
    o += "".join(dot(x, y, 20, t.card) + note(t, x, y + 32, s, 8) for x, y, s in pts)
    o += shp("M52 30 A10 10 0 0 0 52 50 Z", AMBER) + ln("M57 34 L64 32 M57 40 L65 40 M57 46 L64 48", AMBER, 2.5) + rct(251, 33, 22, 16, BLUE, 2, .7) + arrow("M262 52 L262 34", t.ink, False, 1.5)
    return o + rct(42, 114, 16, 13, t.ink2, 3) + ln("M45 114 L45 109 A5 5 0 0 1 55 109 L55 114", t.ink2, 2.5) + ln("M250 124 A16 16 0 0 1 274 124 M262 128 L270 108", t.ink, 2.5)


def p_can(t):
    o = bg(t) + ln("M20 84 q17 -14 34 0 t34 0 t34 0 t34 0 t34 0 t34 0 t34 0 t34 0", HI, 4) + ln("M20 84 q17 14 34 0 t34 0 t34 0 t34 0 t34 0 t34 0 t34 0 t34 0", GREEN, 4)
    for x, y, s in ((70, 34, "двигун"), (156, 34, "гальма"), (242, 34, "панель"), (112, 134, "коробка"), (200, 134, "кермо")):
        o += ln(f"M{x} {y} L{x} 84", t.ink2, 2.5) + rct(x - 32, y - 14, 64, 28, grey(t), 6) + tx(x, y + 4, s, 11, t.ink)
    return o + cap(t, "два дроти", HI, 272, 110, 8)


def screen(t, rows, title, col=GREEN):
    o = bg(t) + rct(66, 12, 180, 124, "#1E2026", 12) + rct(74, 20, 164, 108, "#2B2F39", 6) + tx(156, 38, title, 10, "#A9ACB3")
    return o + "".join(tx(84, 58 + i * 20, a, 10, "#FFFFFF", "start") + tx(228, 58 + i * 20, b, 11, col, "end") for i, (a, b) in enumerate(rows))


def p_live(t):
    return screen(t, (("Температура", "88 °C"), ("Оберти", "820"), ("Тиск у впуску", "34 кПа"), ("Корекція", "+2,3 %")), "ЗАРАЗ") + ln("M246 74 L262 74 L268 60 L276 90 L282 74 L300 74", GREEN, 3) + cap(t, "датчики в реальному часі", GREEN, 156, 153, 9)


def p_freeze(t):
    o = screen(t, (("Код", "P0301"), ("Оберти", "2 450"), ("Швидкість", "64 км/год"), ("Температура", "91 °C")), "МОМЕНТ ПОМИЛКИ", "#8FC4EE")
    return o + "".join(ln(d, HI, 4) for d in ("M54 26 L54 8 L72 8", "M240 8 L258 8 L258 26", "M54 120 L54 140 L72 140", "M240 140 L258 140 L258 120")) + snow(284, 74, BLUE, 1.4) + cap(t, "параметри збережено", HI, 156, 157, 9)


def p_kalibr(t):
    o = ground(t) + at(-30, 0, side_car(t, "sedan", PALE(t))) + rct(254, 30, 48, 74, "#FFFFFF", 3, 1, t.ink2, 2) + "".join(rct(258 + (i % 4) * 10, 36 + (i // 4) * 10, 10, 10, "#1E2026", 0) for i in range(24) if (i % 4 + i // 4) % 2 == 0) + ln("M278 104 L278 134 M264 134 L292 134", t.ink2, 4)
    o += at(180, 72, beam(0, 0, 74, 30, HI, 0, .35)) + dot(180, 72, 5, HI)
    return o + cap(t, "камера за склом", HI, 122, 36, 9) + note(t, 262, 154, "мішень", 9)


def p_dvirn(t):
    o = bg(t) + shp("M34 128 L70 28 L242 28 L278 128 Z", "#A9C9E8", .7) + "".join(drop(x, y, BLUE, .55) for x, y in ((76, 58), (68, 92), (240, 50), (256, 96), (250, 74), (82, 40)))
    o += shp("M104 126 L98 48 A78 78 0 0 1 172 92 Z", "#FFFFFF", .4) + shp("M182 126 L176 48 A78 78 0 0 1 250 92 Z", "#FFFFFF", .4) + ln("M104 126 L152 66 M182 126 L230 66", t.ink, 4) + ln("M120 92 L164 66 M198 92 L242 66", HI, 5)
    return o + rct(24, 126, 264, 10, t.ink2, 3) + cap(t, "щітки", HI, 156, 16, 9) + note(t, 156, 152, "переривчасто · постійно · швидко", 8)


def p_rele_n(t):
    o = chain(t, [("блок керування", lambda x, y: tx(x, y + 5, "ECU", 14, t.ink), 0), ("реле", lambda x, y: rct(x - 18, y - 15, 36, 30, "#FFFFFF", 4) + ln(f"M{x-11} {y+4} L{x-4} {y+4} L{x+8} {y-7} M{x+6} {y+4} L{x+12} {y+4}", "#2B2D33", 3), 1), ("паливний насос", lambda x, y: dot(x, y, 14, "#FFFFFF", .85) + shp(f"M{x-5} {y-8} L{x+9} {y} L{x-5} {y+8} Z", "#2B2D33"), 0)], 74, GREEN, 58)
    return o + note(t, 156, 24, "слабка команда вмикає сильний струм", 8) + bolt(208, 50, AMBER, .8)


def p_solenoid(t):
    o = bg(t) + rct(84, 48, 116, 72, grey(t), 6, .5) + rct(120, 76, 150, 16, t.ink2, 3) + "".join(ln(f"M{x} 54 L{x+6} 114", HI, 5) for x in range(94, 190, 12)) + arrow("M264 62 L214 62", GREEN, False, 3)
    return o + ln("M96 48 L96 24 L60 24 M190 48 L190 24 L166 24", AMBER, 3) + bolt(48, 26, AMBER, .9) + cap(t, "котушка втягує стрижень", HI, 156, 144, 9) + note(t, 266, 110, "стрижень", 8)


def p_dat_dv(t):
    o = bg(t) + rct(96, 42, 120, 72, grey(t), 10) + rct(108, 26, 96, 18, grey(t), 5) + rct(104, 114, 104, 16, grey(t), 5, .7) + "".join(dot(x, 62, 9, t.sky) for x in (120, 144, 168, 192)) + ln("M216 60 L250 60 L250 132", t.ink2, 8) + ln("M96 60 L66 60", t.ink2, 8)
    for x, y, lx, ly, s in ((200, 34, 262, 22, "розподільний вал"), (74, 60, 42, 38, "тиск у впуску"), (110, 104, 42, 112, "температура"), (156, 88, 156, 88, None), (204, 122, 206, 150, "колінвал"), (250, 100, 276, 78, "кисень")):
        o += (ln(f"M{x} {y} L{lx} {ly}", HI, 1.5) if s else "") + dot(x, y, 7, HI) + (note(t, lx, ly, s, 8) if s else "")
    return o + ln("M156 88 L122 146", HI, 1.5) + note(t, 116, 150, "детонація", 8)


def p_lazer(t):
    o = bg(t, "#1C2230") + rct(0, 122, W, 48, "#3B3E45", 0) + at(10, 40, side_car(t, "coupe", "#5B7BC0"), .62)
    o += shp("M168 106 L312 92 L312 122 L168 112 Z", "#CFE4FF", .75) + shp("M168 108 L236 100 L236 122 L168 112 Z", "#FFF3B0", .8)
    return o + label(t, 206, 146, "звичайне дальнє", AMBER, "#2B2416", 8) + label(t, 250, 76, "лазерне: значно далі", BLUE, "#FFFFFF", 9) + note(t, 92, 30, "лише на швидкості", 8)


# ---------- specs and service ----------
def p_wltp(t):
    o = bg(t) + "".join(rct(x, 24, w, 100, c, 0, .18) for x, w, c in ((36, 56, GREEN), (92, 50, AMBER), (142, 58, ORANGE), (200, 88, RED))) + ln("M36 22 L36 124 L292 124", t.ink2, 2)
    o += ln("M36 124 L44 106 L52 122 L62 100 L74 112 L84 98 L92 124 L102 88 L116 96 L128 84 L142 124 L156 72 L172 80 L186 66 L200 122 L216 60 L232 44 L252 50 L268 34 L286 124", HI, 3)
    return o + "".join(note(t, x, 140, s, 7) for x, s in ((63, "місто"), (117, "передмістя"), (172, "дорога"), (244, "автомагістраль"))) + cap(t, "випробувальний цикл швидкостей", HI, 156, 14, 9)


def p_crawl(t):
    o = bg(t) + shp("M0 150 L40 132 L70 146 L104 118 L142 128 L176 98 L214 108 L250 84 L312 96 L312 170 L0 170 Z", t.ground) + at(30, 24, side_car(t, "suv", HI), .78, -14)
    return o + rct(18, 22, 96, 32, t.card, 10) + tx(66, 43, "3 км/год", 14, t.ink) + cap(t, "авто саме повзе по камінню", HI, 196, 152, 9)


def p_rehlam(t):
    o = bg(t) + ln("M30 86 L282 86", t.ink2, 6)
    for x, s in ((46, "0"), (120, "15"), (194, "30"), (268, "45")):
        o += dot(x, 86, 9, HI) + tx(x, 118, s, 14, t.ink)
    o += "".join(drop(x, 56, AMBER, 1.1) for x in (120, 194, 268)) + "".join(rct(x, 46, 14, 20, BLUE, 3) + ln(f"M{x+4} 50 L{x+4} 62 M{x+9} 50 L{x+9} 62", "#FFFFFF", 1.5) for x in (202,))
    return o + note(t, 156, 138, "тис. км", 8) + cap(t, "роботи за планом виробника", HI, 156, 22, 9)


def p_dopusk(t):
    o = bg(t) + shp("M70 48 L122 48 L142 68 L142 142 L70 142 Z", HI) + rct(114, 30, 18, 18, t.ink, 3) + rct(78, 74, 56, 56, "#FFFFFF", 4) + tx(106, 98, "5W-30", 13, "#2B2D33") + tx(106, 116, "C3 · SP", 11, "#2B2D33")
    for y, a, b in ((50, "ACEA C3", 1), (82, "API SP", 1), (114, "допуск виробника", 1)):
        o += tick(186, y) + tx(204, y + 4, a, 11 if len(a) < 12 else 10, t.ink, "start")
    return o + cap(t, "мають збігатися з вимогами авто", HI, 180, 154, 9)


def filt(x, y, col, w=44, h=52):
    return rct(x - w / 2, y - h / 2, w, h, col, 7) + "".join(ln(f"M{x-w/2+7+i*(w-14)/4} {y-h/2+8} L{x-w/2+7+i*(w-14)/4} {y+h/2-8}", "#FFFFFF", 2.5, None, .6) for i in range(5))


def p_filtry(t):
    return bg(t) + "".join(filt(x, 78, c, 52, 64) + note(t, x, 130, s, 9) for x, c, s in ((42, HI, "оливний"), (118, BLUE, "повітряний"), (194, AMBER, "паливний"), (270, GREEN, "салонний")))


def p_vytrat(t):
    o = bg(t) + filt(42, 66, BLUE, 38, 46) + shp("M88 50 L112 50 L122 60 L122 90 L88 90 Z", HI) + rct(108, 40, 9, 10, t.ink, 2) + shp("M140 56 Q156 42 172 56 L172 82 Q156 72 140 82 Z", t.ink2) + rct(142, 78, 28, 8, RED, 2)
    o += rct(203, 38, 8, 20, "#EDE7DA" if not t.dark else "#CFCABD", 2) + rct(199, 58, 16, 10, metal(t), 2) + rct(202, 68, 10, 16, t.ink2, 1) + ln("M212 86 L212 94 L204 94", t.ink2, 2.5) + ln("M246 90 L292 44", t.ink, 5) + ln("M250 94 L296 48", BLUE, 3)
    return o + "".join(note(t, x, 116 + (i % 2) * 16, s, 8) for i, (x, s) in enumerate(((42, "фільтр"), (105, "олива"), (156, "колодки"), (208, "свічка"), (270, "щітка")))) + cap(t, "міняють регулярно", HI, 156, 157, 8)


def p_diahn(t):
    o = side_scene(t) + at(-28, 0, side_car(t, "sedan", PALE(t))) + ln("M196 104 Q214 150 238 120", HI, 3.5) + rct(230, 66, 68, 44, "#1E2026", 5) + rct(224, 110, 80, 7, t.ink2, 3) + ln("M236 90 L248 90 L254 76 L262 102 L268 90 L292 90", GREEN, 2.5)
    return o + dot(150, 84, 16, "none", 1, HI, 5) + ln("M162 96 L176 110", HI, 6) + cap(t, "симптоми, вимірювання, коди", HI, 156, 34, 9)


def p_resurs(t):
    o = bg(t)
    for y, k, c, s in ((48, .92, GREEN, "нова"), (82, .5, AMBER, "пробіг росте"), (116, .12, RED, "час міняти")):
        o += rct(116, y - 11, 172, 22, grey(t), 11, .4) + rct(116, y - 11, 172 * k, 22, c, 11) + note(t, 62, y, s, 9)
    return o + cap(t, "запас служби деталі", HI, 156, 148, 9)


def p_kapremont(t):
    def pist(x, worn):
        g = "#7C6A5C" if worn else metal(t)
        o = rct(x - 34, 34, 68, 50, g, 6) + "".join(rct(x - 34, y, 68, 5, "#3A332E" if worn else HI, 1) for y in (42, 52, 62)) + ln(f"M{x} 78 L{x} 122", g, 13)
        return o + (ln(f"M{x-20} 74 l6 -28 M{x+8} 80 l5 -34", RED, 2) if worn else tick(x + 34, 34))
    return panes(t, ("зношене", RED, pist(81, 1)), ("замінено на нове", GREEN, pist(231, 0))) + arrow("M138 76 L176 76", t.ink, False, 2.5)


def p_vin(t):
    o = bg(t) + sheet(t, 26, 22, 116, 116, 0, BLUE) + "".join(dot(42, 58 + i * 18, 4, HI) + tx(52, 62 + i * 18, s, 10, "#2B2D33", "start") for i, s in enumerate(("ДТП", "пробіг", "викрадення", "власники")))
    o += rct(160, 56, 136, 28, "#1E2026", 5) + tx(212, 75, "VIN · 17 знаків", 12, "#FFFFFF") + dot(278, 72, 22, "#FFFFFF", .15, HI, 5) + ln("M292 90 L304 110", HI, 8)
    return o + cap(t, "історія авто за кодом", HI, 218, 146, 9)


def p_istoria(t):
    o = bg(t) + sheet(t, 60, 14, 192, 124, 0, GREEN) + tx(156, 28, "СЕРВІСНА КНИЖКА", 10)
    for i, (a, b) in enumerate((("15 000 км", "олива, фільтри"), ("30 000 км", "свічки, олива"), ("45 000 км", "колодки"), ("60 000 км", "ремінь"))):
        y = 54 + i * 21
        o += tx(72, y, a, 10, "#2B2D33", "start") + tx(140, y, b, 10, "#5A5E66", "start", 500) + tick(238, y - 4, GREEN, .7)
    return o + cap(t, "записи без пропусків", GREEN, 156, 155, 9)


def p_shpak(t):
    o = bg(t) + shp("M24 74 L112 74 Q156 116 200 74 L288 74 L288 92 L206 92 Q156 134 106 92 L24 92 Z", metal(t)) + shp("M108 72 L204 72 Q156 116 108 72 Z", HI) + rct(24, 62, 264, 10, BLUE, 1) + at(214, 44, rct(-4, -4, 60, 7, t.ink2, 2) + rct(50, -9, 34, 16, "#A26B3C", 5), 1, -20)
    return o + cap(t, "шпаклівка у вм'ятині", HI, 156, 144, 9) + label(t, 64, 44, "фарба", BLUE, "#FFFFFF", 9) + note(t, 58, 112, "метал", 9)


def p_heom(t):
    o = bg(t) + rct(58, 34, 196, 96, t.body, 34, .3)
    p = ((84, 50), (84, 114), (156, 46), (156, 118), (228, 50), (228, 114))
    o += "".join(ln(f"M{p[a][0]} {p[a][1]} L{p[b][0]} {p[b][1]}", AMBER, 2, "5 4") for a, b in ((0, 3), (1, 2), (2, 5), (3, 4), (0, 1), (4, 5))) + "".join(dot(x, y, 7, HI) for x, y in p)
    return o + cap(t, "контрольні точки", HI, 156, 18, 9) + note(t, 156, 150, "діагоналі мають бути однакові", 9)


def odo(t, x, y, s, col):
    n = len(s)
    return rct(x - n * 9 - 6, y - 18, n * 18 + 12, 36, "#15161A", 6) + "".join(rct(x - n * 9 + i * 18 + 1, y - 13, 16, 26, "#2E3138", 2) + tx(x - n * 9 + i * 18 + 9, y + 6, ch, 16, col) for i, ch in enumerate(s))


def p_skruch(t):
    return bg(t) + odo(t, 156, 44, "248000", "#FFFFFF") + arrow("M156 66 L156 88", RED, False, 3) + odo(t, 156, 110, "096000", RED) + note(t, 48, 44, "насправді", 9) + label(t, 48, 110, "показує", RED, "#FFFFFF", 9) + cap(t, "пробіг зменшили обманом", RED, 156, 152, 9)


def p_motohod(t):
    o = bg(t) + engine_box(t, 78, 80, 92, 62) + dot(212, 78, 46, t.card, 1, HI, 6) + "".join(ln("M212 38 L212 44", t.ink2, 2.5).replace("<path", f'<path transform="rotate({a} 212 78)"') for a in range(0, 360, 30)) + ln("M212 78 L212 52 M212 78 L230 88", t.ink, 4)
    return o + "".join(dot(x, y, r, t.ink2, .25) for x, y, r in ((24, 52, 6), (18, 40, 8), (28, 26, 10))) + cap(t, "години роботи двигуна", HI, 212, 146, 9) + note(t, 78, 128, "навіть коли стоїть", 8)


def p_maslozh(t):
    o = cylinder(t, None, piston_y=92) + "".join(arrow(f"M{x} 124 L{x} 70", AMBER, False, 2.5) for x in (124, 188)) + "".join(dot(x, y, r, "#7F9BD0", .55) for x, y, r in ((240, 30, 8), (256, 22, 11), (276, 28, 13)))
    return o + "".join(drop(x, 58, AMBER, .6) for x in (134, 156, 178)) + cap(t, "олива повз кільця", AMBER, 258, 104, 8) + label(t, 266, 54, "сизий дим", BLUE, "#FFFFFF", 8) + note(t, 44, 90, "оливи меншає", 8)


def p_troit(t):
    o = bg(t) + rct(28, 34, 256, 84, grey(t), 10, .5)
    for i, x in enumerate((64, 126, 188, 250)):
        bad = i == 2
        o += rct(x - 24, 44, 48, 64, t.card, 5) + rct(x - 21, 84, 42, 18, metal(t), 3) + (cross(x, 64) if bad else shp(f"M{x-13} 52 Q{x} 86 {x+13} 52 Z", AMBER) + dot(x, 58, 5, RED)) + tx(x, 132, str(i + 1), 12, t.ink)
    return o + label(t, 156, 154, "один циліндр не працює", RED, "#FFFFFF", 9)


def p_plav(t):
    o = bg(t) + gauge(t, 78, 80, 48, .15, text="×1000") + arrow("M44 122 A54 54 0 0 1 30 62", RED, False, 2.5) + ln("M150 36 L150 122 L292 122", t.ink2, 2) + ln("M152 92 L290 92", GREEN, 2, "5 4") + ln("M152 92 Q166 46 182 92 T214 92 T246 92 T288 80", RED, 4)
    return o + label(t, 242, 32, "то вгору, то вниз", RED, "#FFFFFF", 9) + label(t, 222, 142, "рівний холостий хід", GREEN, "#FFFFFF", 8)


def p_pidsiv(t):
    o = bg(t) + rct(54, 48, 112, 84, t.ink2, 8) + rct(62, 56, 96, 68, t.card, 4) + rct(62, 110, 96, 14, RED, 3) + rct(70, 38, 16, 12, RED, 2) + rct(134, 38, 16, 12, t.ink, 2) + tx(110, 92, "11,4 В", 19, RED)
    return o + arrow("M170 88 L200 88", RED, True, 2.5) + dot(240, 88, 28, grey(t)) + hub(t, 278, 88, 11, t.ink2, 8) + ln("M222 62 A32 32 0 0 1 256 62", t.ink, 2.5, "4 4") + note(t, 244, 134, "стартер ледь крутить", 8) + label(t, 110, 150, "розряджений", RED, "#FFFFFF", 9)


def p_tehohl(t):
    o = side_scene(t) + side_car(t, "sedan", PALE(t))
    for x, y, lx, ly, s in ((222, 120, 222, 152, "гальма"), (250, 100, 282, 66, "світло"), (92, 120, 92, 152, "шини"), (196, 84, 206, 36, "кермо"), (58, 116, 32, 66, "вихлоп")):
        o += ln(f"M{x} {y} L{lx} {ly}", GREEN, 1.5) + tick(x, y, GREEN, .8) + note(t, lx, ly, s, 9)
    return o + label(t, 100, 24, "перевірка безпеки", GREEN, "#FFFFFF", 9)


def crash(t, own, other):
    o = ground(t) + at(-24, 18, side_car(t, "hatch", BLUE), .68) + f'<g transform="translate(336,18) scale(-.68,.68)">{side_car(t, "sedan", ORANGE)}</g>' + shp("M156 74 l6 10 l12 -4 l-5 11 l10 7 l-12 2 l-1 12 l-10 -8 l-10 8 l-1 -12 l-12 -2 l10 -7 l-5 -11 l12 4 Z", AMBER)
    return o + own + other


def p_oscpv(t):
    return crash(t, cross(84, 44, RED, 1.3), shield(228, 42, GREEN, .9, 1)) + note(t, 74, 146, "своє авто", 9) + label(t, 232, 146, "збитки інших", GREEN, "#FFFFFF", 9)


def p_kasko(t):
    o = ground(t) + side_car(t, "hatch", BLUE) + shield(156, 92, GREEN, 1.3, 1)
    for x, s in ((44, "ДТП"), (112, "крадіжка"), (196, "стихія"), (270, "інше")):
        o += note(t, x, 28, s, 9) + arrow(f"M{x} 40 L{130+(x-44)*.23} 58", RED, True, 1.6)
    return o + label(t, 156, 152, "збитки власного авто", GREEN, "#FFFFFF", 9)


def p_zelena(t):
    o = ground(t) + at(-34, 34, side_car(t, "wagon", BLUE), .74) + rct(196, 66, 8, 68, t.ink2, 2) + ln("M200 82 L306 60", RED, 6) + ln("M216 79 L230 76 M248 72 L262 69 M280 65 L294 63", "#FFFFFF", 6)
    o += at(34, 16, rct(0, 0, 72, 46, "#4FA36C", 5) + "".join(rct(9, 12 + i * 10, w, 4, "#FFFFFF", 2, .85) for i, w in enumerate((54, 40, 48)))) + arrow("M126 118 L184 118", GREEN, True, 3)
    return o + label(t, 156, 30, "поліс", GREEN, "#FFFFFF", 9) + note(t, 254, 40, "кордон", 9) + note(t, 156, 152, "страхування відповідальності за кордоном", 8)


# ---------- moto ----------
def p_mokre(t):
    o = bg(t) + rct(66, 24, 180, 114, grey(t), 16, .4) + rct(74, 92, 164, 40, AMBER, 10, .6) + rct(46, 76, 220, 10, t.ink2, 2) + "".join(rct(108 + i * 11, 38 if i % 2 else 44, 7, 86 if i % 2 else 74, HI if i % 2 else metal(t), 2) for i in range(9))
    return o + cap(t, "пакет дисків", HI, 156, 14, 9) + label(t, 156, 154, "працює в оливі", AMBER, "#2B2416", 9)


def p_motokol(t):
    o = side_scene(t) + shp("M76 116 L80 74 Q84 56 106 54 L170 54 Q186 54 196 72 L206 92 Q232 96 236 116 Z", HI) + shp("M96 64 L132 64 L132 88 L92 88 Z M140 64 L168 64 Q178 64 186 78 L190 88 L140 88 Z", "#FFFFFF", .55)
    o += wheel(t, 113, 118, 14) + wheel(t, 102, 119, 15) + wheel(t, 220, 121, 13)
    return o + cap(t, "до 400 кг", HI, 156, 32, 10) + note(t, 156, 152, "прирівняна до мотоцикла", 9)


def p_prot_moto(t):
    o = bg(t) + shp("M50 140 Q156 24 262 140 L262 170 L50 170 Z", t.ink if not t.dark else "#4A4D55") + "".join(at(x, y, rct(-5, -2, 10, 18, t.sky, 1), 1, a) for x, y, a in ((112, 90, -28), (156, 80, 0), (200, 90, 28)))
    return o + ln("M168 82 L196 50 M168 96 L196 64", AMBER, 1.5) + dim(202, 32, 202, 78, AMBER) + label(t, 248, 54, "0,8 мм", AMBER, "#2B2416", 13) + note(t, 74, 40, "глибина малюнка", 9)


# ---------- boats ----------
def doc_boat(t, name, col, photo):
    o = bg(t) + rct(64, 24, 184, 108, "#F6F2E8" if not t.dark else "#D8D3C6", 9, 1, t.ink2, 1.5) + rct(64, 24, 184, 20, col, 9) + "".join(rct(142, 58 + i * 15, w, 5, "#8E939B", 2) for i, w in enumerate((92, 70, 84, 56)))
    small = shp("M-26 4 L26 4 Q20 16 12 18 L-20 18 Z", col) + shp("M-12 2 L-6 -10 L6 -10 L10 2 Z", col, .6)
    o += rct(76, 56, 52, 62, "#FFFFFF", 5) + (dot(102, 78, 10, col) + shp("M84 114 Q86 92 102 92 Q118 92 120 114 Z", col) if photo else at(102, 82, small, .85))
    return o + (at(218, 116, small, .55) if photo else "") + cap(t, name, col, 156, 152, 9)


def p_sudnovod(t):
    return water(t) + boat(t) + person(t, 156, 90, HI, .95) + steering(t, 176, 58, 9) + cap(t, "керує судном", HI, 156, 22, 9) + note(t, 156, 152, "потрібні посвідчення і вік від 18 років", 8)


def p_posvid(t):
    return doc_boat(t, "право керувати судном", BLUE, True)


def p_bilet(t):
    return doc_boat(t, "реєстрація судна, має бути на борту", GREEN, False)


def p_ident(t):
    return water(t) + at(-46, -44, boat(t, motor=False), 1.35) + rct(66, 86, 92, 24, HI, 4) + tx(112, 103, "№ 0000", 14, "#2B2416") + cap(t, "номер на корпусі", HI, 112, 140, 9)


def p_sud_khid(t):
    o = river(t) + rct(0, 62, W, 44, BLUE, 0, .5) + "".join(dot(x, 62, 5, RED) + dot(x, 106, 5, "#F4F4F6") for x in (30, 110, 200, 284)) + top_boat(t, 84, 84, 0, 110, 28, hi=False) + arrow("M144 84 L186 84", t.ink, False, 2.5)
    o += top_boat(t, 60, 120, 0, 30, 11, hi=True) + top_boat(t, 236, 118, -90, 28, 11, GREEN) + arrow("M236 100 L236 50", GREEN, True, 2.5)
    return o + note(t, 80, 26, "судновий хід для великих суден", 8) + cap(t, "мале — поза ним", HI, 62, 144, 8) + label(t, 240, 144, "перетин під кутом ≈ 90°", GREEN, "#FFFFFF", 8)


def sail(t, x, y, side, col):
    """Sailing boat from above, bow to the right; the sail is carried to the given side (+1 = down the page)."""
    return top_boat(t, x, y, 0, 84, 26, col) + ln(f"M{x+12} {y} Q{x-8} {y+side*16} {x-30} {y+side*20}", "#FFFFFF", 5) + dot(x + 12, y, 3.5, t.ink)


def wind(t, xs, y=10, y2=34):
    return "".join(arrow(f"M{x} {y} L{x} {y2}", AMBER, False, 3) for x in xs)


def sea(t):
    return bg(t) + rct(0, 0, W, H, BLUE, 14, .4)


def p_hals(t):
    o = sea(t) + sail(t, 82, 72, 1, HI) + wind(t, (66, 98)) + sail(t, 232, 78, -1, GREEN) + "".join(arrow(f"M{x} 134 L{x} 108", AMBER, False, 3) for x in (216, 248))
    return o + label(t, 156, 18, "вітер", AMBER, "#2B2416", 9) + cap(t, "лівий галс поступається", HI, 80, 116, 8) + label(t, 236, 150, "правий галс", GREEN, "#FFFFFF", 9)


def p_navitr(t):
    o = sea(t) + wind(t, (60, 156, 252), 8, 30) + sail(t, 120, 60, 1, HI) + sail(t, 190, 116, 1, GREEN)
    return o + cap(t, "навітряний поступається", HI, 236, 60, 8) + label(t, 86, 118, "підвітряний", GREEN, "#FFFFFF", 9) + label(t, 104, 18, "вітер", AMBER, "#2B2416", 9) + note(t, 156, 152, "обидва йдуть одним галсом", 8)


def jet(t, x, y, s=1.0):
    return at(x, y, shp("M-34 0 L30 0 Q38 -8 42 -14 L6 -18 L-6 -10 L-34 -12 Z", HI) + ln("M4 -18 L10 -30 L18 -30", t.ink, 3.5) + dot(-6, -48, 7, BLUE) + ln("M-8 -38 L-12 -14 M-6 -34 L10 -28", BLUE, 7), s)


def p_zona(t):
    o = water(t) + jet(t, 156, 118, 1.15) + "".join(dot(x, 122, 9, RED) + rct(x - 2, 104, 4, 12, RED, 1) for x in (34, 278)) + ln("M34 124 Q156 158 278 124", RED, 2.5, "6 5") + dot(262, 32, 13, AMBER)
    return o + note(t, 60, 26, "лише вдень", 8) + note(t, 60, 46, "вітер до 10 м/с", 8) + note(t, 60, 66, "хвиля до 50 см", 8) + cap(t, "зона, позначена буями", RED, 156, 158, 8)


def p_buksyruv(t):
    o = water(t) + at(110, 22, boat(t), .72) + person(t, 236, 88, HI, .55) + person(t, 188, 87, GREEN, .6)
    o += ln("M156 80 L70 88", t.ink, 2) + person(t, 56, 116, VIOLET, .75) + ln("M58 90 L70 88", VIOLET, 5) + ln("M38 121 L80 117", AMBER, 5)
    return o + cap(t, "судноводій", HI, 258, 46, 8) + label(t, 180, 46, "спостерігач", GREEN, "#FFFFFF", 8) + note(t, 56, 60, "водолижник", 8)


PICS = {
    "transmisia": ("Трансмісія", p_transm),
    "gidrotr": ("Гідротрансформатор", p_gidrotr),
    "lsd": ("Самоблокувальний диференціал", p_lsd),
    "blok_dyf": ("Блокування диференціала", p_blok),
    "reduktor": ("Редуктор", p_reduktor),
    "korobka": ("Коробка передач", p_korobka),
    "synkhr": ("Синхронізатор", p_synkhr),
    "overdrive": ("Овердрайв", p_overdr),
    "ved_dysk": ("Ведучий диск зчеплення", p_ved_dysk),
    "vyzhym": ("Вижимний підшипник", p_vyzhym),
    "gidropryvid": ("Гідропривід зчеплення", p_gidropryv),
    "aktuator": ("Актуатор зчеплення", p_aktuator),
    "pidvis_pidsh": ("Підвісний підшипник", p_pidvis),
    "promizh_val": ("Проміжний вал", p_promizh),
    "vektor_tiahy": ("Векторизація тяги", p_vektor),
    "khodova": ("Ходова частина", p_khodova),
    "adapt_pidv": ("Адаптивна підвіска", p_adapt),
    "pidsyl_kerma": ("Підсилювач керма", p_pidsyl),
    "liuft": ("Люфт керма", p_liuft),
    "bas": ("Асистент екстреного гальмування", p_bas),
    "gur": ("Гідропідсилювач керма", p_gur),
    "shasi": ("Шасі", p_shasi),
    "mist_avto": ("Міст автомобіля", p_mist_a),
    "torsion": ("Торсіон", p_torsion),
    "gidropnevmo": ("Гідропневматична підвіска", p_gidropn),
    "opora_amort": ("Опора амортизатора", p_opora),
    "kulak": ("Поворотний кулак", p_kulak),
    "kolonka": ("Рульова колонка", p_kolonka),
    "rws": ("Підрулювання задніх коліс", p_rws),
    "kuty_kolis": ("Кути установки коліс", p_kuty),
    "dokatka": ("Докатка", p_dokatka),
    "halm_shlanh": ("Гальмівний шланг", p_shlang),
    "ehb": ("Електрогідравлічні гальма", p_ehb),
    "spianinnia": ("Стан сп'яніння", p_spian),
    "pasyvna": ("Пасивна безпека", p_pasyv),
    "perednat": ("Переднатягувач ременя", p_perednat),
    "prednat_kot": ("Переднатягувач ременя безпеки", p_prednat2),
    "obmezh_rem": ("Обмежувач зусилля ременя", p_obmezh),
    "adas": ("Системи допомоги водієві", p_adas),
    "domed": ("Домедична допомога", p_domed),
    "slr": ("Серцево-легенева реанімація", p_slr),
    "dzhut": ("Джгут", p_dzhut),
    "stiikist": ("Стійкість руху", p_stiikist),
    "vtoma_syst": ("Попередження про втому водія", p_vtoma_s),
    "tcu": ("Блок керування коробкою", p_tcu),
    "bcm": ("Блок кузовної електроніки", p_bcm),
    "can": ("CAN-шина", p_can),
    "live_data": ("Поточні параметри", p_live),
    "freeze": ("Стоп-кадр", p_freeze),
    "kalibr": ("Калібрування", p_kalibr),
    "dvirnyky_skl": ("Двірники", p_dvirn),
    "rele_nasosa": ("Реле паливного насоса", p_rele_n),
    "solenoid": ("Соленоїд", p_solenoid),
    "dat_dvyhuna": ("Датчики двигуна", p_dat_dv),
    "lazer_fary": ("Лазерні фари", p_lazer),
    "wltp": ("WLTP", p_wltp),
    "crawl": ("Crawl Control", p_crawl),
    "rehlament": ("Регламент ТО", p_rehlam),
    "dopusky": ("Допуски оливи", p_dopusk),
    "filtry": ("Фільтри", p_filtry),
    "vytratni": ("Витратні матеріали", p_vytrat),
    "diahnostyka": ("Діагностика", p_diahn),
    "resurs": ("Ресурс деталі", p_resurs),
    "kapremont": ("Капітальний ремонт", p_kapremont),
    "vin_perev": ("Перевірка за VIN", p_vin),
    "serv_istoria": ("Сервісна історія", p_istoria),
    "shpaklivka": ("Шпаклівка", p_shpak),
    "heometria": ("Геометрія кузова", p_heom),
    "skruch_probih": ("Скручений пробіг", p_skruch),
    "motohodyny": ("Мотогодини", p_motohod),
    "maslozher": ("Масложер", p_maslozh),
    "troit": ("Троїть", p_troit),
    "plav_oberty": ("Плаваючі оберти", p_plav),
    "pidsiv_akum": ("Підсів акумулятор", p_pidsiv),
    "tehohliad": ("Технічний огляд", p_tehohl),
    "oscpv": ("ОСЦПВ", p_oscpv),
    "kasko": ("КАСКО", p_kasko),
    "zelena_karta": ("Зелена карта", p_zelena),
    "mokre_zch": ("Мокре зчеплення", p_mokre),
    "motokoliaska": ("Мотоколяска", p_motokol),
    "prot_moto": ("Залишковий протектор мото", p_prot_moto),
    "sudnovodii": ("Судноводій", p_sudnovod),
    "posvid_sud": ("Міжнародне посвідчення судноводія", p_posvid),
    "sud_bilet": ("Судновий білет", p_bilet),
    "ident_nomer": ("Ідентифікаційний номер", p_ident),
    "sud_khid": ("Судновий хід", p_sud_khid),
    "hals": ("Галс", p_hals),
    "navitrianyi": ("Навітряний бік", p_navitr),
    "zona_rozvah": ("Зона розваг на воді", p_zona),
    "buksyruvalnyk": ("Буксирувальник", p_buksyruv),
}
