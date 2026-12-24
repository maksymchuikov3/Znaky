"""Wave 6 (2026-12-24): remaining ПДР, body and engine terms. Own drawings, captions only name what is shown."""
import math

from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, cylinder, engine_box, dash, gauge, person, seated, side_hi

PALE = lambda t: "#5A6E9A" if t.dark else "#C3CEE6"  # noqa: E731
FUEL, AIR, OIL, HOT, COLD = AMBER, BLUE, "#C98A2B", RED, "#5BA9E0"


def ground(t, y=134):
    return bg(t) + f'<rect x="0" y="{y}" width="{W}" height="{H-y}" fill="{t.ground}" opacity=".35"/>'


def mini_truck(t, x, y, s=.7, load=None):
    return at(x, y, truck(t, 0, None, load), s)


def chain(t, items, y=78, col=AIR, w=44):
    """Process row: items = [(text, svg_fn(x, y) or None, highlighted)]."""
    n = len(items)
    step = W / n
    o = bg(t)
    for i, (text, icon, on) in enumerate(items):
        x = step * (i + .5)
        o += rct(x - w / 2, y - 24, w, 48, HI if on else grey(t), 9)
        o += icon(x, y) if icon else ""
        o += note(t, x, y + 42 + (16 if n > 4 and i % 2 else 0), text, 8)
        if i < n - 1:
            o += arrow(f"M{x+w/2+1} {y} L{x+step-w/2-3} {y}", col, False, 2)
    return o


# ---------- ПДР ----------
def p_dor_derzh(t):
    o = bg(t, t.grass) + shp("M110 170 L146 40 L166 40 L202 170 Z", t.road) + ln("M156 48 L156 170", t.line, 3, "10 9")
    for x, y, n, d in ((62, 40, "М-06", "міжнародна"), (250, 40, "Н-01", "національна"), (62, 106, "Р-01", "регіональна"), (250, 106, "Т-10-01", "територіальна")):
        o += rct(x - 38, y - 16, 76, 28, BLUE, 6, 1, "#FFFFFF", 2) + tx(x, y + 4, n, 14) + note(t, x, y + 28, d)
    return o


def p_bezp_shv(t):
    o = bg(t, t.grass) + rct(0, 22, W, 56, t.road, 0) + rct(0, 94, W, 56, "#5C6470" if not t.dark else "#2B2E36", 0)
    o += car(50, 50, 0, GREEN) + arrow("M76 50 L270 50", GREEN, False, 3) + car(50, 122, 0, ORANGE) + arrow("M76 122 L150 122", ORANGE, False, 3)
    o += "".join(ln(f"M{x} {y} l-4 10", "#BFD6F2", 2) for x, y in [(20 + i * 23, 98 + (i * 17) % 38) for i in range(13)])
    return o + note(t, 240, 32, "сухо й далеко видно") + note(t, 246, 104, "дощ, слизько: повільніше")


def p_vydym(t):
    o = road(t, 40, 130) + shp("M70 108 L286 62 L286 128 Z", "#FFF3B0", .45) + car(50, 108)
    o += rct(284, 40, 28, 90, "#9AA3B2", 0, .75)
    return o + dim(76, 146, 282, 146, AMBER) + label(t, 178, 160, "видно межі дороги й учасників руху", AMBER, "#2B2416", 8) + note(t, 262, 28, "далі не видно", 8)


def p_gab_vag(t):
    o = ground(t) + truck(t, 60) + rct(52, 134, 220, 8, HI, 2) + "".join(rct(x, 142, 10, 8, t.ink2, 1) for x in (64, 158, 250))
    o += dim(60, 46, 272, 46, AMBER) + dim(40, 58, 40, 132, AMBER)
    return o + label(t, 166, 32, "довжина", AMBER, "#2B2416", 9) + label(t, 34, 48, "висота", AMBER, "#2B2416", 8) + cap(t, "ваги: маса й навантаження на вісь", HI, 162, 160, 8)


def p_dozv_masa(t):
    o = ground(t, 104) + mini_truck(t, 92, 20, .7) + rct(60, 104, 190, 7, t.ink2, 2)
    for x, s, c in ((52, "авто", BLUE), (130, "вантаж", ORANGE), (232, "водій і пасажири", GREEN)):
        o += label(t, x, 132, s, c, "#FFFFFF" if c != ORANGE else "#2B2416", 9)
    return o + tx(88, 136, "+", 14, t.ink) + tx(170, 136, "+", 14, t.ink) + note(t, 156, 154, "разом не більше, ніж дозволив виробник", 8)


def p_navant_vis(t):
    o = ground(t) + truck(t, 46)
    o += "".join(arrow(f"M{x} 84 L{x} 112", RED, False, 2.5) for x in (80, 110, 230))
    return o + label(t, 156, 24, "одинарна вісь: 11,5 т на державних дорогах,", RED, "#FFFFFF", 8) + label(t, 156, 42, "7 т на місцевих", RED, "#FFFFFF", 8) + note(t, 156, 154, "вага, що припадає на одну вісь")


def p_dor_umovy(t):
    o = bg(t)
    tiles = ((44, "пора доби", "#2B3350"), (119, "опади", "#7F93B5"), (193, "видимість", "#A8AFBB"), (268, "покриття", t.road))
    for x, s, c in tiles:
        o += rct(x - 33, 34, 66, 84, c, 10) + note(t, x, 136, s)
    o += shp("M50 54 A17 17 0 1 0 58 82 A20 20 0 0 1 50 54 Z", "#FFE9A8") + "".join(dot(x, y, 1.5, "#FFFFFF") for x, y in ((24, 50), (64, 60), (30, 100)))
    o += shp("M99 74 Q97 60 111 61 Q117 50 128 57 Q141 56 140 74 Z", "#FFFFFF") + "".join(ln(f"M{x} 84 l-4 12", "#DCE8FA", 3) for x in (106, 118, 130))
    o += "".join(ln(f"M168 {y} Q180 {y-6} 193 {y} T218 {y}", "#FFFFFF", 4, None, .8) for y in (58, 74, 90))
    return o + shp("M248 78 L262 66 L280 72 L290 88 L270 98 L252 92 Z", "#1E2026", .75) + ln("M242 48 L294 48 M242 108 L294 108", t.line, 2, "8 6")


def p_obstanovka(t):
    o = cross_base(t) + car(50, 100, 0, GREEN) + car(260, 70, 180) + car(170, 150, -90, ORANGE) + ped(112, 34, RED) + ped(200, 128, RED)
    o += rct(196, 26, 12, 30, "#1E2026", 3) + dot(202, 32, 3.5, RED) + dot(202, 41, 3.5, "#55585F") + dot(202, 50, 3.5, "#55585F")
    o += "".join(shp(f"M{x} 112 l6 -14 l6 14 Z", ORANGE) for x in (228, 246))
    return o + dot(50, 100, 34, "none", 1, HI, 2.5) + cap(t, "усе, що водій враховує", HI, 78, 150, 8)


def p_stantsia(t):
    o = ground(t, 122) + rct(0, 134, W, 36, t.road, 0) + ln("M0 152 L312 152", t.line, 2.5, "14 10")
    o += rct(110, 56, 130, 68, t.card, 4, 1, t.ink2, 1.5) + rct(102, 46, 146, 13, "#2F5FB0", 3) + "".join(rct(x, 72, 24, 20, "#9CC3EC", 2) for x in (122, 204)) + rct(160, 78, 28, 46, "#2F5FB0", 2)
    o += at(36, 100, rct(0, 10, 62, 15, "#F4F4F6", 5) + shp("M12 11 L20 0 L42 0 L50 11 Z", "#2F5FB0") + rct(0, 16, 62, 4, "#2F5FB0", 0) + rct(26, -5, 12, 5, RED, 1) + dot(14, 26, 6, t.ink) + dot(48, 26, 6, t.ink))
    return o + label(t, 175, 28, "станція патрульної поліції · знак 6.10", BLUE, "#FFFFFF", 9)


def p_expl_sost(t):
    o = ground(t) + at(120, 24, truck(t, 0), .8) + rct(12, 62, 92, 52, BLUE, 4) + wheel(t, 36, 120) + wheel(t, 82, 120)
    o += ln("M104 112 L124 112", HI, 5) + ln("M104 100 Q114 118 124 98", RED, 2.5) + ln("M104 90 Q114 104 124 86", AMBER, 2)
    return o + label(t, 62, 30, "світло й сигнали", AMBER, "#2B2416", 8) + label(t, 60, 48, "страхове з'єднання", RED, "#FFFFFF", 8) + cap(t, "зчіпка", HI, 114, 152, 9)


def p_konteiner(t):
    body = rct(46, 52, 150, 62, HI, 3) + "".join(ln(f"M{x} 58 L{x} 108", "#00000033", 3) for x in range(56, 194, 10))
    o = ground(t) + truck(t, 46, BLUE, t.ink2) + body + rct(46, 113, 156, 6, t.ink2, 1)
    return o + cap(t, "контейнер не розвантажують у дорозі", HI, 156, 28, 9)


def p_krislo_kol(t):
    o = ground(t, 128) + rct(0, 128, W, 14, t.walk, 0)
    return o + wheelchair(t, 150, 128, HI, 1.45) + arrow("M206 100 L262 100", GREEN, True, 3)


def p_tz(t):
    o = ground(t)
    o += at(-14, 62, side_car(t), .42) + at(104, 60, bus(t, 0, 180, 74, GREEN), .5) + at(216, 63, truck(t, 0), .4)
    o += at(-14, 98, two_wheeler(t, RED), .42) + at(92, 98, two_wheeler(t, TEAL, False), .42) + at(224, 98, rct(0, 40, 110, 50, VIOLET, 5) + wheel(t, 30, 98) + wheel(t, 78, 98) + ln("M110 86 L136 86", t.ink2, 5), .5)
    return o + cap(t, "перевозить людей або вантаж", BLUE, 156, 24, 9)


def p_uchasnyk(t):
    o = ground(t, 120) + person(t, 30, 116, BLUE)
    o += rct(64, 76, 54, 42, grey(t), 8, .6) + seated(t, 80, 112, HI) + steering_small(t, 102, 92)
    o += seated(t, 142, 112, GREEN) + rct(130, 106, 34, 6, t.ink2, 2)
    o += at(148, 76, two_wheeler(t, TEAL, False), .36) + dot(205, 78, 6, TEAL) + ln("M204 86 L202 101 L207 112 M204 90 L216 98", TEAL, 5)
    o += wheelchair(t, 276, 118, VIOLET, .9)
    for x, s in ((30, "пішохід"), (90, "водій"), (146, "пасажир"), (208, "велосипедист")):
        o += note(t, x, 142, s, 8)
    return o + note(t, 262, 48, "у кріслі колісному", 8)


def steering_small(t, x, y):
    return ln(f"M{x-4} {y-8} L{x+4} {y+8} M{x} {y} L{x+10} {y+12}", t.ink, 3)


def p_fakt_masa(t):
    boxes = "".join(rct(x, y, 26, 22, "#C99A62", 2, 1, "#00000033", 1) for x, y in ((60, 92), (88, 92), (116, 92), (74, 69)))
    o = ground(t) + truck(t, 46) + rct(52, 64, 138, 50, t.card, 3) + boxes + rct(40, 134, 226, 7, t.ink2, 2)
    return o + rct(108, 142, 96, 24, "#1E2026", 6) + tx(156, 159, "8 400 кг", 13, "#7BE0A8") + cap(t, "скільки важить просто зараз", HI, 156, 28, 9)


def p_fakt_poizd(t):
    o = ground(t, 104) + at(126, 20, truck(t, 0), .7) + rct(18, 54, 98, 40, BLUE, 4) + wheel(t, 40, 97, 9) + wheel(t, 92, 97, 9) + ln("M116 90 L130 90", HI, 4)
    for x, w, s in ((14, 104, "3 500 кг"), (126, 156, "8 400 кг")):
        o += rct(x, 107, w, 5, t.ink2, 2) + rct(x + w / 2 - 34, 114, 68, 18, "#1E2026", 5) + tx(x + w / 2, 127, s, 10, "#7BE0A8")
    return o + tx(122, 129, "+", 15, t.ink) + cap(t, "разом 11 900 кг", HI, 156, 152, 10) + note(t, 66, 34, "причіп", 8) + note(t, 200, 14, "тягач", 8)


# ---------- body ----------
def p_lfp(t):
    o = bg(t)
    for y, h, c, s in ((34, 18, "#CFE6F7", "лак"), (54, 24, HI, "фарба"), (80, 20, "#B7B0A2", "ґрунт"), (102, 40, metal(t), "метал кузова")):
        o += shp(f"M40 {y} L190 {y} L190 {y+h} L40 {y+h} Z", c) + ln(f"M192 {y+h/2} L212 {y+h/2}", t.ink2, 1.5) + note(t, 212 + (len(s) * 5 + 14) / 2, y + h / 2, s)
    return o + "".join(drop(x, 22, BLUE, .6) for x in (70, 110, 150))


def p_faeton(t):
    o = side_scene(t) + shp("M54 108 Q52 92 66 90 L206 90 Q250 92 258 106 L258 118 L54 118 Z", t.body)
    o += ln("M186 90 L200 66", t.ink, 3.5) + shp("M58 90 Q56 74 76 76 L92 90 Z", HI) + ln("M64 80 L86 88 M72 77 L90 88", "#00000044", 2)
    o += ln("M108 92 L108 116 M148 92 L148 116 M188 92 L188 116", "#00000033", 2) + "".join(dot(x, 80, 6, t.ink2) + rct(x - 7, 82, 14, 12, t.ink2, 4) for x in (124, 164))
    o += shp("M54 100 L258 100 L258 118 L54 118 Z", t.body) + wheel(t, 92, 120, 16) + wheel(t, 222, 120, 16)
    return o + cap(t, "м'який складаний дах, четверо дверей", HI, 156, 30, 8)


def p_bolid(t):
    o = side_scene(t) + shp("M40 112 L52 92 L112 90 Q124 72 140 70 L148 88 L186 92 L282 112 L282 120 L40 120 Z", t.body) + dot(150, 84, 9, HI)
    o += rct(32, 70, 30, 7, t.ink, 2) + rct(42, 72, 5, 30, t.ink, 1) + rct(262, 118, 34, 5, t.ink, 1) + ln("M150 74 Q166 70 178 88", t.ink, 3)
    return o + wheel(t, 82, 114, 21) + wheel(t, 232, 115, 19) + cap(t, "колеса відкриті, поза кузовом", HI, 156, 34, 9)


def p_replikar(t):
    o = side_scene(t) + shp("M48 112 Q50 92 74 88 Q96 86 112 90 L128 68 Q134 62 148 62 L162 62 L176 88 L222 90 Q246 88 262 112 Z", "#B5544F")
    o += shp("M132 88 L142 70 L160 70 L168 88 Z", "#FFFFFF", .5) + ln("M60 110 Q70 86 98 92 Q112 100 116 112 M196 112 Q206 90 232 92 Q250 98 258 112", "#00000033", 3)
    o += dot(248, 96, 6, "#FFF3B0") + rct(76, 112, 162, 9, HI, 3) + wheel(t, 90, 120, 17) + wheel(t, 226, 120, 17)
    return o + note(t, 156, 40, "вигляд класичного авто") + cap(t, "нова база", HI, 156, 152, 9)


# ---------- engine ----------
def p_atmo(t):
    o = cylinder(t, None, piston_y=108) + arrow("M34 30 L128 30 Q140 32 140 56", AIR, True, 3) + arrow("M156 72 L156 90", t.ink, False, 2.5)
    return o + label(t, 46, 52, "засмоктує сам", AIR, "#FFFFFF", 9) + note(t, 264, 90, "без турбіни")


def p_kompres(t):
    o = cylinder(t, None, piston_y=66, spark=False) + rct(122, 42, 68, 11, RED, 2, .6)
    o += ln("M156 40 L156 26 L246 26", t.ink, 4) + gauge(t, 256, 60, 32, .72)
    return o + cap(t, "тиск стиснення", RED, 254, 112, 9) + note(t, 48, 90, "поршень угорі", 8)


def p_grm(t):
    o = cylinder(t, "cam") + ln("M232 26 L232 148 M256 26 L254 148", t.ink2, 5) + dot(244, 26, 13, "none", 1, HI, 5) + dot(244, 148, 10, "none", 1, t.ink2, 5)
    o += "".join(ln(f"M{x} 12 L{x} 40 M{x-9} 42 L{x+9} 42", HI, 3.5) for x in (136, 176)) + ln("M168 146 L234 148", t.ink2, 2, "4 4")
    return o + cap(t, "вали й клапани", HI, 48, 26, 9) + note(t, 50, 146, "колінвал", 9)


def lift(t, c1, c2, l1, l2):
    o = bg(t) + ln("M36 26 L36 126 L288 126", t.ink2, 2) + ln(c1, grey(t), 4, "7 5") + ln(c2, HI, 5)
    return o + note(t, 62, 18, "підйом клапана", 8) + note(t, 250, 142, "оберт вала", 8) + l1 + l2


def p_vvt(t):
    return lift(t, "M50 126 Q80 126 110 70 Q130 34 150 70 Q180 126 210 126", "M100 126 Q130 126 160 70 Q180 34 200 70 Q230 126 260 126",
                cap(t, "момент зсувається", HI, 156, 158, 9), arrow("M136 42 L172 42", BLUE, False, 3))


def p_vvl(t):
    return lift(t, "M70 126 Q110 126 136 100 Q156 82 176 100 Q202 126 242 126", "M70 126 Q110 126 136 62 Q156 24 176 62 Q202 126 242 126",
                cap(t, "висота змінюється", HI, 156, 158, 9), arrow("M156 84 L156 52", BLUE, False, 3))


def p_potuzh(t):
    o = bg(t) + ln("M36 26 L36 126 L200 126", t.ink2, 2) + ln("M40 122 Q100 100 140 54 Q160 36 188 52", HI, 5) + dot(162, 43, 6, RED)
    return o + note(t, 156, 146, "оберти", 8) + note(t, 62, 18, "потужність", 8) + rct(212, 50, 90, 60, t.card, 10) + tx(257, 76, "1 кВт ≈", 13, t.ink) + tx(257, 97, "1,36 к. с.", 14, HI)


def p_moment(t):
    o = bg(t) + dot(96, 104, 34, grey(t)) + dot(96, 104, 11, t.ink) + rct(92, 97, 156, 14, HI, 7)
    o += arrow("M238 40 L238 92", RED, False, 3) + arrow("M66 66 A48 48 0 0 1 134 72", GREEN, False, 3.5) + dim(98, 132, 238, 132, AMBER)
    return o + label(t, 272, 60, "сила", RED, "#FFFFFF") + label(t, 168, 150, "плече", AMBER, "#2B2416", 9) + note(t, 70, 24, "сила × плече = Н·м")


def p_oberty(t):
    o = bg(t) + dot(94, 84, 44, "none", 1, grey(t), 12) + dot(94, 84, 11, t.ink) + rct(88, 40, 12, 44, HI, 5) + dot(94, 44, 11, HI)
    o += arrow("M134 40 A60 60 0 0 1 150 104", HI, False, 4) + gauge(t, 236, 80, 46, .38, text="×1000")
    return o + note(t, 94, 152, "колінвал") + note(t, 236, 152, "обертів за хвилину")


def rail(t, x, y, n=4, gap=28, col=None):
    o = rct(x, y, n * gap + 6, 12, col or HI, 6)
    return o + "".join(rct(x + 10 + i * gap, y + 12, 8, 20, t.ink, 2) + shp(f"M{x+8+i*gap} {y+32} l12 0 l-4 12 l-4 0 Z", grey(t)) for i in range(n))


def p_tnvd(t):
    o = bg(t) + rct(18, 70, 56, 40, BLUE, 8) + rct(18, 90, 56, 20, FUEL, 8) + rct(112, 60, 64, 58, HI, 10) + dot(144, 89, 18, "#FFFFFF", .5) + ln("M144 89 L144 60 M132 60 L156 60", t.ink, 5)
    o += arrow("M76 92 L108 92", FUEL, False, 3) + ln("M176 74 L192 74", RED, 5) + rail(t, 190, 68, 4, 27, RED)
    return o + note(t, 46, 126, "бак") + cap(t, "ТНВД", HI, 144, 42) + note(t, 246, 48, "високий тиск") + note(t, 246, 132, "форсунки")


def p_crail(t):
    o = bg(t) + rail(t, 90, 70, 4, 44) + rct(122, 14, 68, 26, grey(t), 6) + tx(156, 32, "ECU", 12, t.ink)
    o += "".join(ln(f"M156 40 L{104+i*44} 84", GREEN, 1.8, "4 3") + "".join(ln(f"M{104+i*44} 116 l{d} 16", FUEL, 1.6, "2 3") for d in (-9, 0, 9)) for i in range(4))
    return o + arrow("M20 76 L84 76", FUEL, False, 3) + cap(t, "спільна рампа високого тиску", HI, 156, 154, 9) + note(t, 46, 58, "від насоса", 8)


def pipe(t, y=86, h=52):
    return rct(24, y - h / 2, 264, h, grey(t), 4, .4) + rct(24, y - h / 2 - 5, 264, 5, t.ink2, 1) + rct(24, y + h / 2, 264, 5, t.ink2, 1)


def p_maf(t):
    o = bg(t) + pipe(t) + rct(140, 34, 34, 24, t.ink, 5) + rct(150, 58, 14, 30, HI, 3) + ln("M154 92 L160 92", RED, 4)
    o += "".join(arrow(f"M36 {y} L{e} {y}", AIR, True, 2.5) for y, e in ((72, 128), (98, 128))) + "".join(arrow(f"M186 {y} L276 {y}", AIR, True, 2.5) for y in (72, 98))
    return o + cap(t, "датчик рахує повітря", HI, 156, 142, 9) + note(t, 60, 40, "від фільтра", 8) + note(t, 252, 40, "у двигун", 8)


def p_map(t):
    o = bg(t) + rct(80, 60, 150, 34, grey(t), 10) + "".join(ln(f"M{x} 92 L{x} 126", grey(t), 14) for x in (104, 138, 172, 206)) + rct(68, 124, 174, 18, t.ink2, 4)
    o += arrow("M20 77 L74 77", AIR, True, 3) + rct(140, 36, 30, 26, HI, 5) + ln("M170 48 L222 40", t.ink, 2.5) + gauge(t, 258, 42, 28, .3)
    return o + cap(t, "датчик тиску", HI, 154, 22, 9) + note(t, 156, 156, "впускний колектор", 8)


def p_gpf(t):
    o = bg(t) + shp("M30 74 L70 74 L92 44 L220 44 L242 74 L282 74 L282 98 L242 98 L220 128 L92 128 L70 98 L30 98 Z", grey(t))
    o += "".join(rct(96, y, 120, 7, HI, 1) for y in range(50, 122, 14)) + "".join(rct(96 if i % 2 else 212, 57 + i * 14, 4, 7, t.ink, 0) for i in range(5))
    o += "".join(dot(x, y, 3.2, "#1E2026") for x, y in ((38, 80), (48, 92), (58, 82), (72, 90), (76, 76))) + arrow("M250 86 L300 86", GREEN, False, 3)
    return o + note(t, 46, 118, "сажа", 8) + note(t, 268, 118, "чистіше", 8) + cap(t, "пористі канали тримають частинки", HI, 156, 152, 9)


def atom(x, y, s, col, r=15):
    return dot(x, y, r, col) + tx(x, y + 5, s, 14)


def gas(t, mol, name):
    o = ground(t) + at(210, 0, f'<g transform="scale(-1,1)">{side_car(t, "hatch", PALE(t))}</g>') + rct(146, 114, 16, 6, t.ink2, 2)
    o += "".join(dot(x, y, r, t.ink2, .22) for x, y, r in ((178, 112, 10), (198, 100, 15), (228, 86, 24), (262, 72, 32)))
    return o + mol + cap(t, name, RED, 220, 154, 9)


def p_nox(t):
    return gas(t, ln("M196 82 L222 82", t.ink, 5) + atom(194, 82, "N", BLUE) + atom(222, 82, "O", RED) + ln("M236 46 L262 34 L288 46", t.ink, 5) + atom(236, 46, "O", RED, 13) + atom(262, 34, "N", BLUE, 14) + atom(288, 46, "O", RED, 13), "оксиди азоту: NO і NO₂")


def p_co2(t):
    return gas(t, ln("M204 64 L272 64", t.ink, 9) + ln("M204 64 L272 64", t.sky, 3) + atom(204, 64, "O", RED) + atom(238, 64, "C", "#4A4D55", 17) + atom(272, 64, "O", RED), "вуглекислий газ CO₂")


def p_kryvoship(t):
    o = bg(t) + rct(126, 20, 60, 32, metal(t), 4) + ln("M156 38 L190 104", t.ink, 10) + dot(156, 112, 44, "none", 1, t.ink2, 2)
    o += ln("M156 112 L190 104", HI, 22) + dot(156, 112, 13, t.ink) + dot(190, 104, 8, "#FFFFFF")
    o += arrow("M108 24 L108 56", BLUE, False, 3) + arrow("M108 94 A54 54 0 0 0 128 156", GREEN, False, 2.5)
    return o + cap(t, "кривошип", HI, 246, 112) + note(t, 232, 36, "поршень") + note(t, 212, 68, "шатун", 8)


def p_balans(t):
    o = bg(t) + rct(66, 24, 180, 64, grey(t), 8, .6) + "".join(dot(x, 50, 14, t.sky) for x in (94, 135, 177, 218)) + rct(56, 72, 200, 8, t.ink2, 3)
    o += rct(50, 112, 212, 8, HI, 4) + "".join(shp(f"M{x} 116 l0 18 a14 14 0 0 0 28 0 l0 -18 Z", HI) for x in (90, 194)) + arrow("M274 100 A18 18 0 0 1 274 132", HI, False, 3)
    return o + note(t, 156, 16, "колінвал і поршні", 8) + cap(t, "вал із противагами", HI, 156, 158, 9)


def p_vkladysh(t):
    o = bg(t) + dot(156, 84, 34, metal(t)) + ln("M114 74 A44 44 0 0 1 198 74", HI, 9) + ln("M114 94 A44 44 0 0 0 198 94", HI, 9)
    o += dot(156, 84, 62, "none", 1, grey(t), 14) + arrow("M140 84 A16 16 0 1 1 156 100", t.ink, False, 2.5) + drop(156, 32, OIL, .8)
    return o + cap(t, "вкладиші", HI, 44, 84, 9) + note(t, 266, 84, "вал") + ln("M246 84 L194 84", t.ink2, 1.5) + note(t, 156, 160, "між ними плівка оливи", 8)


def p_sapun(t):
    o = cylinder(t, None) + ln("M216 126 L246 126 L246 26 L222 26", HI, 8) + rct(236, 66, 20, 26, HI, 5)
    o += arrow("M228 126 L240 126", RED, False, 2) + "".join(ln(f"M{x} 112 q-5 8 0 14", RED, 2.5) for x in (112, 200))
    return o + cap(t, "сапун", HI, 284, 80, 9) + note(t, 266, 152, "гази з картера", 8) + note(t, 270, 14, "у впуск", 8)


def p_dohc(t):
    o = bg(t) + shp("M76 128 L88 40 L224 40 L236 128 Z", grey(t), .6) + shp("M110 128 L156 88 L202 128 Z", AMBER, .5)
    for x, a, c in ((118, 24, BLUE), (194, -24, RED)):
        o += at(x, 46, dot(0, 0, 17, HI) + shp("M-10 8 L0 30 L10 8 Z", HI) + dot(0, 0, 5, t.ink) + ln("M0 34 L0 72 M-15 74 L15 74", c, 4.5), 1, -a)
    return o + label(t, 56, 100, "впускні", BLUE, "#FFFFFF", 9) + label(t, 256, 100, "випускні", RED, "#FFFFFF", 9) + cap(t, "два розподільні вали", HI, 156, 152, 9) + rct(150, 62, 12, 30, "#EDE7DA", 2)


def p_desmo(t):
    o = bg(t) + dot(128, 60, 19, t.ink2) + shp("M112 68 L124 94 L142 70 Z", t.ink2) + dot(128, 60, 5, t.sky)
    o += ln("M196 40 L196 134 M174 138 L218 138", metal(t), 7) + ln("M150 98 L196 92", BLUE, 8) + ln("M110 104 L128 98", BLUE, 8) + ln("M150 48 L196 60", HI, 8)
    o += arrow("M232 70 L232 112", BLUE, False, 3) + arrow("M256 112 L256 70", HI, False, 3) + ln("M182 56 L210 56 M182 92 L210 92", t.ink, 4)
    return o + label(t, 74, 118, "відкриває", BLUE, "#FFFFFF", 9) + cap(t, "закриває", HI, 92, 24, 9) + note(t, 156, 158, "без пружин")


def p_ks(t):
    o = bg(t) + ln("M30 26 L200 26", t.ink2, 6) + dot(100, 40, 13, grey(t)) + ln("M100 54 L100 82", t.ink, 2.5) + shp("M78 82 L122 82 L130 122 L70 122 Z", HI) + tx(100, 108, "75 кг", 13, "#2B2416")
    o += ln("M60 140 L140 140", t.ink2, 2, "5 4") + dim(152, 138, 152, 84, AMBER) + ln("M113 40 L186 100", t.ink, 2) + label(t, 178, 112, "1 м за 1 с", AMBER, "#2B2416", 9)
    return o + rct(212, 44, 90, 46, t.card, 9) + tx(257, 64, "1 к. с. ≈", 12, t.ink) + tx(257, 82, "0,735 кВт", 13, HI)


def p_litrova(t):
    o = bg(t)
    for x, w, h, v, r in ((84, 96, 56, "2,0 л", "50 кВт/л"), (228, 60, 38, "1,0 л", "100 кВт/л")):
        o += engine_box(t, x, 78, w, h) + tx(x, 98 if w > 80 else 92, v, 11, t.ink) + label(t, x, 34, "100 кВт", BLUE, "#FFFFFF", 9) + cap(t, r, HI, x, 128, 11)
    return o + note(t, 156, 156, "та сама потужність, різний об'єм", 8)


def p_masl_nasos(t):
    o = bg(t) + rct(92, 34, 128, 98, grey(t), 40, .7) + hub(t, 134, 84, 23, HI, 10) + hub(t, 182, 84, 19, t.ink2, 9)
    o += arrow("M158 164 L158 126", AMBER, False, 3) + arrow("M158 42 L158 10", AMBER, False, 3)
    return o + cap(t, "шестерні качають оливу", HI, 70, 24, 8) + note(t, 238, 18, "до двигуна", 8) + note(t, 226, 154, "з піддона", 8)


def p_masl_rad(t):
    o = bg(t) + rct(126, 36, 110, 84, HI, 6) + "".join(ln(f"M132 {y} L230 {y}", "#FFFFFF", 2, None, .5) for y in range(44, 116, 7)) + engine_box(t, 48, 78, 64, 52)
    o += arrow("M80 60 L122 50", RED, False, 3.5) + arrow("M124 108 L84 96", AMBER, False, 3.5) + "".join(arrow(f"M296 {y} L244 {y}", BLUE, True, 2.5) for y in (54, 78, 102))
    return o + cap(t, "радіатор для оливи", HI, 180, 140, 9) + note(t, 272, 34, "повітря", 8) + drop(102, 34, RED, .8)


def p_reduk(t):
    o = bg(t) + rct(30, 84, 252, 34, grey(t), 3, .6) + rct(132, 28, 48, 58, grey(t), 3, .6) + arrow("M38 101 L270 101", AMBER, False, 4)
    o += dot(156, 76, 13, HI) + ln("M144 34 L168 39 L144 44 L168 49 L144 54 L168 59", t.ink, 3) + arrow("M184 66 L238 50", RED, False, 3.5)
    return o + cap(t, "кулька й пружина", HI, 72, 44, 9) + label(t, 258, 34, "зайвий тиск", RED, "#FFFFFF", 9) + note(t, 156, 138, "масляний канал")


def p_ventyl(t):
    o = bg(t) + rct(40, 28, 22, 108, BLUE, 4, .7) + "".join(ln(f"M43 {y} L59 {y}", "#FFFFFF", 1.5, None, .6) for y in range(34, 132, 7)) + dot(156, 82, 56, "none", 1, t.ink2, 5)
    o += "".join(f'<ellipse cx="156" cy="56" rx="11" ry="25" fill="{HI}" transform="rotate({a} 156 82)"/>' for a in range(0, 360, 60)) + dot(156, 82, 12, t.ink)
    return o + "".join(arrow(f"M222 {y} L282 {y}", AIR, True, 3) for y in (58, 82, 106)) + note(t, 52, 152, "радіатор", 8) + cap(t, "електровентилятор", HI, 156, 156, 9)


def p_2kontury(t):
    o = bg(t) + engine_box(t, 74, 86, 76, 56) + rct(236, 44, 48, 84, BLUE, 5, .7) + "".join(ln(f"M240 {y} L280 {y}", "#FFFFFF", 1.5, None, .5) for y in range(50, 126, 7))
    o += ln("M112 68 L148 68 L148 104 L114 104", RED, 5) + arrow("M124 104 L116 104", RED, False, 3) + ln("M148 60 L236 52 M236 120 L112 112", COLD, 5, "8 6") + dot(148, 64, 9, HI)
    return o + label(t, 178, 88, "малий", RED, "#FFFFFF", 9) + label(t, 192, 138, "великий", BLUE, "#FFFFFF", 9) + cap(t, "термостат", HI, 150, 34, 9)


def p_pal_syst(t):
    o = chain(t, [("бак", lambda x, y: rct(x - 14, y - 10, 28, 20, FUEL, 4), 0), ("насос", lambda x, y: dot(x, y, 12, "#FFFFFF", .8) + shp(f"M{x-5} {y-7} L{x+8} {y} L{x-5} {y+7} Z", t.ink if not t.dark else "#2B2D33"), 0),
                  ("фільтр", lambda x, y: "".join(ln(f"M{x+d} {y-12} L{x+d} {y+12}", "#FFFFFF", 3) for d in (-9, -3, 3, 9)), 0), ("рампа", lambda x, y: rct(x - 17, y - 5, 34, 10, "#FFFFFF", 5), 1),
                  ("форсунки", lambda x, y: "".join(shp(f"M{x+d-4} {y-12} l8 0 l-2 18 l-4 0 Z", "#FFFFFF") + ln(f"M{x+d} {y+9} l0 7", FUEL, 2) for d in (-11, 0, 11)), 1)], 66, FUEL, 42)
    return o + cap(t, "шлях пального до двигуна", FUEL, 156, 22, 9)


def p_mono(t):
    o = bg(t) + rct(132, 16, 48, 42, grey(t), 5) + ln("M140 54 L172 40", t.ink, 4) + "".join(ln(f"M156 58 Q{x} 66 {x} 108", grey(t), 12) for x in (60, 124, 188, 252)) + rct(36, 108, 240, 30, t.ink2, 5) + "".join(dot(x, 123, 9, t.sky) for x in (60, 124, 188, 252))
    o += rct(150, 6, 12, 24, HI, 3) + "".join(ln(f"M156 32 l{d} 16", FUEL, 2, "2 3") for d in (-10, 0, 10))
    return o + cap(t, "одна форсунка", HI, 232, 24, 9) + note(t, 156, 154, "на всі циліндри")


def p_direct(t):
    o = cylinder(t, None, piston_y=106) + at(118, 46, rct(-34, -6, 34, 12, HI, 3), 1, 20)
    o += "".join(ln(f"M124 50 L{x} {y}", FUEL, 2, "3 3") for x, y in ((176, 62), (166, 76), (150, 84))) + arrow("M36 14 L124 14", AIR, True, 2.5)
    return o + cap(t, "форсунка в циліндрі", HI, 56, 66, 8) + note(t, 40, 30, "повітря", 8)


def p_dyz_rampa(t):
    o = bg(t) + rail(t, 92, 54, 4, 32) + arrow("M24 60 L86 60", RED, False, 3) + note(t, 52, 42, "високий тиск", 8)
    o += "".join(label(t, x, 124, s, BLUE, "#FFFFFF", 11) for x, s in ((48, "CDI"), (112, "CRDi"), (182, "HDi"), (252, "TDCi")))
    return o + cap(t, "одна рампа, різні позначки", HI, 156, 28, 9) + note(t, 156, 152, "дизельні двигуни")


def p_zhykler(t):
    o = bg(t) + shp("M106 46 L206 46 L206 66 L194 66 L194 128 L118 128 L118 66 L106 66 Z", "#D8A63E") + shp("M144 46 L168 46 L159 74 L159 104 L168 128 L144 128 L153 104 L153 74 Z", t.sky)
    o += "".join(ln(f"M118 {y} L146 {y+4} M166 {y+4} L194 {y}", "#00000033", 2) for y in range(76, 122, 9)) + arrow("M156 16 L156 78", RED, True, 2.5) + ln("M156 100 L156 150", RED, 2, "2 4")
    return o + cap(t, "точний отвір", HI, 248, 92, 9) + ln("M210 92 L162 90", t.ink2, 1.5) + note(t, 58, 92, "латунна деталь", 8)


def p_ekonom(t):
    o = bg(t)
    for x, s, c, f in ((82, "рівна їзда", GREEN, 16), (230, "велике навантаження", RED, 40)):
        o += rct(x - 34, 34, 68, 84, AIR, 8, .45) + rct(x - 34, 118 - f, 68, f, FUEL, 6) + label(t, x, 142, s, c, "#FFFFFF", 9)
    return o + tx(82, 72, "повітря", 11, t.ink) + tx(230, 60, "повітря", 11, t.ink) + tx(82, 114, "пальне", 10, "#2B2416") + tx(230, 102, "пальне", 12, "#2B2416") + arrow("M128 90 L182 76", HI, False, 3) + note(t, 156, 18, "суміш під режим їзди", 8)


def p_el_pedal(t):
    o = bg(t) + ln("M60 30 L50 92", t.ink2, 6) + rct(30, 78, 32, 44, HI, 6) + rct(124, 58, 64, 44, grey(t), 7) + tx(156, 85, "ECU", 14, t.ink)
    o += rct(232, 50, 62, 60, grey(t), 5, .4) + ln("M248 104 L278 58", HI, 6) + dot(263, 81, 5, t.ink) + rct(252, 32, 24, 18, t.ink, 4)
    o += arrow("M68 80 L120 80", GREEN, True, 3) + arrow("M190 80 L228 80", GREEN, True, 3)
    return o + note(t, 48, 140, "педаль з датчиком", 8) + note(t, 250, 130, "дросель з моторчиком", 8) + label(t, 156, 40, "сигнал, без троса", GREEN, "#FFFFFF", 8)


def p_rhh(t):
    o = bg(t) + rct(24, 84, 264, 48, grey(t), 3, .5) + ln("M150 88 L158 128", t.ink, 7) + ln("M92 84 L92 46 L220 46 L220 84", grey(t), 18) + rct(140, 24, 32, 32, HI, 5)
    o += arrow("M34 108 L88 108 Q92 106 92 46 L128 46", AIR, True, 2.5) + arrow("M178 46 L220 46 L220 104 L274 104", AIR, True, 2.5)
    return o + cap(t, "регулятор", HI, 214, 20, 9) + note(t, 156, 150, "дросель закритий, повітря йде в обхід", 8)


def p_sumish(t):
    o = bg(t) + ln("M60 96 L252 96", t.ink, 5) + shp("M156 96 L140 136 L172 136 Z", t.ink2)
    o += rct(66, 30, 78, 62, AIR, 8, .75) + tx(105, 58, "повітря", 12) + tx(105, 78, "14,7 кг", 15) + rct(208, 66, 38, 26, FUEL, 5) + tx(227, 83, "1 кг", 12, "#2B2416")
    return o + label(t, 227, 50, "бензин", FUEL, "#2B2416", 9) + note(t, 156, 154, "повне згоряння")


def p_oktan(t):
    o = bg(t)
    for x, s, c, h in ((70, "92", GREEN, 30), (156, "95", HI, 48), (242, "98", RED, 66)):
        o += rct(x - 27, 126 - h, 54, h, c, 7) + tx(x, 118, s, 20)
    return o + arrow("M48 78 L250 28", t.ink, True, 2.5) + note(t, 92, 36, "стійкіший до детонації", 8) + note(t, 156, 146, "октанове число")


def p_deton(t):
    o = bg(t)
    for x, bad in ((84, 0), (228, 1)):
        o += rct(x - 40, 26, 80, 104, grey(t), 4, .4) + rct(x - 36, 88, 72, 26, metal(t), 3) + rct(x - 3, 18, 6, 20, t.ink, 1)
        if bad:
            o += shp(f"M{x} 32 l7 14 l16 -6 l-6 14 l16 8 l-17 5 l5 15 l-15 -8 l-7 12 l-6 -13 l-16 6 l6 -14 l-15 -9 l17 -4 l-4 -14 l13 6 Z", RED)
        else:
            o += shp(f"M{x-24} 40 Q{x} 84 {x+24} 40 Q{x} 32 {x-24} 40 Z", AMBER) + arrow(f"M{x} 62 L{x} 84", t.ink, False, 2.5)
    return o + label(t, 84, 148, "плавне згоряння", GREEN, "#FFFFFF", 9) + label(t, 228, 148, "детонація: вибух", RED, "#FFFFFF", 9)


def p_pidigriv(t):
    o = bg(t) + rct(118, 34, 76, 96, grey(t), 14) + rct(126, 66, 60, 56, FUEL, 8, .8) + ln("M134 78 L178 78 L134 90 L178 90 L134 102 L178 102", RED, 5)
    return o + ln("M194 90 L250 90", t.ink, 3) + bolt(258, 88) + snow(56, 62, BLUE, 1.6) + snow(82, 104, BLUE, 1) + note(t, 62, 134, "мороз") + cap(t, "нагрівач у фільтрі", RED, 156, 152, 9)


def p_vpuskna(t):
    o = chain(t, [("забірник", lambda x, y: shp(f"M{x-14} {y-14} L{x+12} {y-6} L{x+12} {y+6} L{x-14} {y+14} Z", "#FFFFFF"), 0), ("фільтр", lambda x, y: "".join(ln(f"M{x+d} {y-12} L{x+d} {y+12}", "#FFFFFF", 3) for d in (-9, -3, 3, 9)), 0),
                  ("датчик", lambda x, y: rct(x - 5, y - 16, 10, 22, "#FFFFFF", 2) + dot(x, y + 8, 5, RED), 0), ("дросель", lambda x, y: dot(x, y, 15, "none", 1, "#FFFFFF", 3) + ln(f"M{x-7} {y+11} L{x+7} {y-11}", "#FFFFFF", 4), 0),
                  ("колектор", lambda x, y: "".join(ln(f"M{x-14} {y} Q{x} {y} {x+13} {y+d}", "#FFFFFF", 4) for d in (-13, -4, 5, 14)), 1)], 66, AIR, 42)
    return o + label(t, 156, 22, "шлях повітря до двигуна", AIR, "#FFFFFF", 9)


def p_rezonator(t):
    o = bg(t) + pipe(t, 104, 36) + rct(116, 28, 84, 50, HI, 12) + rct(148, 74, 20, 14, HI, 0) + ln("M36 104 q8 -14 16 0 t16 0 t16 0 t16 0", RED, 3) + ln("M196 104 q9 -5 18 0 t18 0 t18 0 t18 0", GREEN, 3)
    return o + tx(158, 58, "порожнина", 11, "#2B2416") + note(t, 66, 146, "гучний гул", 8) + note(t, 238, 146, "тихіше", 8)


def p_povitrozab(t):
    o = side_scene(t) + side_car(t, "sedan", PALE(t)) + shp("M258 100 L240 98 L240 110 L258 112 Z", HI) + ln("M240 104 L214 100 L206 88", HI, 6)
    return o + "".join(arrow(f"M302 {y} L264 {y2}", AIR, True, 2.5) for y, y2 in ((88, 102), (106, 106), (122, 110))) + cap(t, "повітрозабірник", HI, 210, 40, 9)


def snail(t, x, y, col, r=22):
    return dot(x, y, r, col) + rct(x, y - r, r + 8, r * .6, col, 2) + "".join(ln(f"M{x} {y} L{x+r*.7*math.cos(a)} {y+r*.7*math.sin(a)}", "#FFFFFF", 2.5) for a in [i * .785 for i in range(8)]) + dot(x, y, 4, "#FFFFFF")


def p_biturbo(t):
    o = bg(t) + engine_box(t, 156, 84, 96, 62) + snail(t, 48, 84, HI, 21) + snail(t, 256, 84, HI, 29)
    o += arrow("M80 72 L104 76", AIR, True, 2.5) + arrow("M224 92 L208 90", AIR, True, 2.5)
    return o + note(t, 50, 126, "мала", 9) + note(t, 256, 132, "велика", 9) + cap(t, "дві турбіни", HI, 156, 28, 10)


def p_westgate(t):
    o = bg(t) + rct(20, 96, 272, 30, grey(t), 4, .6) + ln("M96 98 L96 46 L222 46 L222 98", grey(t), 22, None, 1) + dot(158, 110, 24, t.ink2)
    o += "".join(ln(f"M158 110 L{158+18*math.cos(a)} {110+18*math.sin(a)}", "#FFFFFF", 3) for a in [i * 1.047 for i in range(6)])
    o += arrow("M26 111 L122 111", RED, False, 3) + arrow("M96 92 L96 46 L146 46", RED, True, 3) + ln("M160 36 L176 58", HI, 8) + arrow("M186 46 L222 46 L222 92", RED, True, 3)
    return o + cap(t, "перепускний клапан", HI, 174, 22, 9) + note(t, 158, 150, "турбіна")


def p_antylag(t):
    o = bg(t) + engine_box(t, 62, 80, 76, 56) + ln("M100 80 L146 80", grey(t), 18) + snail(t, 176, 84, HI, 29) + ln("M206 96 L236 96", grey(t), 14)
    o += shp("M238 82 Q262 72 296 92 Q276 94 290 106 Q262 118 238 110 Z", RED) + shp("M238 88 Q256 84 272 95 Q258 106 238 104 Z", AMBER) + arrow("M146 50 A42 42 0 0 1 206 50", HI, False, 3)
    return o + shp("M108 74 l5 -8 l4 7 l8 -2 l-4 8 l6 6 l-9 0 l-3 8 l-4 -8 l-8 1 l5 -6 Z", AMBER) + note(t, 62, 128, "газ відпущено", 8) + cap(t, "турбіна й далі крутиться", HI, 176, 144, 9)


def p_zapal(t):
    def plug(x, y):
        return rct(x - 4, y - 18, 8, 14, "#FFFFFF", 2) + rct(x - 6, y - 4, 12, 8, "#D5D8DE", 1) + ln(f"M{x} {y+4} L{x} {y+8} M{x+6} {y+4} L{x+6} {y+16} L{x-2} {y+16}", "#FFFFFF", 2.5) + bolt(x - 11, y + 12, "#FFF3B0", .6)
    return chain(t, [("акумулятор", lambda x, y: rct(x - 15, y - 9, 30, 20, "#FFFFFF", 3) + tx(x, y + 6, "+ −", 12, "#2B2D33"), 0), ("котушка", lambda x, y: "".join(ln(f"M{x-10} {y+d} L{x+10} {y+d+3}", "#FFFFFF", 3) for d in (-13, -5, 3, 11)), 0),
                     ("свічка дає іскру", plug, 1)], 78, AMBER, 56)


def dist_cap(t):
    return "".join(ln(f"M{x} 62 Q{x} {40} {x2} 20", t.ink, 5) for x, x2 in ((124, 40), (144, 110), (168, 202), (188, 272))) + "".join(rct(x - 6, 54, 12, 18, t.ink2, 3) for x in (124, 144, 168, 188))


def p_trambler(t):
    o = bg(t) + dist_cap(t) + shp("M112 100 L116 76 Q118 70 126 70 L186 70 Q194 70 196 76 L200 100 Z", HI) + rct(120, 100, 72, 30, grey(t), 4) + rct(148, 130, 16, 26, t.ink2, 2)
    return o + "".join(bolt(x, 26, AMBER, .7) for x in (40, 272)) + cap(t, "розподільник", HI, 252, 96, 9) + note(t, 60, 96, "до свічок", 9)


def p_bihunok(t):
    o = bg(t) + dot(156, 84, 62, grey(t), .55) + "".join(dot(156 + 52 * c, 84 + 52 * s, 9, "#D8A63E") for c, s in ((1, 0), (0, 1), (-1, 0), (0, -1)))
    o += shp("M144 76 L196 78 L196 90 L144 92 Z", HI) + dot(150, 84, 14, HI) + dot(150, 84, 6, t.ink) + bolt(200, 84, RED, .8) + arrow("M116 60 A46 46 0 0 1 140 44", t.ink, False, 2.5)
    return o + cap(t, "бігунок", HI, 50, 84) + note(t, 266, 84, "контакт") + note(t, 156, 160, "вигляд згори, без кришки", 8)


def p_komut(t):
    return chain(t, [("датчик", lambda x, y: rct(x - 6, y - 16, 12, 24, "#FFFFFF", 3) + dot(x, y + 14, 4, RED), 0), ("комутатор", lambda x, y: ln(f"M{x-18} {y+4} L{x-7} {y+4} L{x+9} {y-10} M{x+10} {y+4} L{x+18} {y+4}", "#FFFFFF", 4), 1),
                     ("котушка", lambda x, y: "".join(ln(f"M{x-10} {y+d} L{x+10} {y+d+3}", "#FFFFFF", 3) for d in (-13, -5, 3, 11)), 0)], 74, GREEN, 56) + note(t, 156, 150, "вмикає і перериває струм", 8)


def p_vypered(t):
    o = bg(t) + dot(104, 88, 50, "none", 1, grey(t), 8) + ln("M104 88 L104 30", t.ink2, 3, "5 4") + shp("M104 88 L104 38 A50 50 0 0 0 75 47 Z", HI, .6) + ln("M104 88 L75 47", HI, 6) + dot(104, 88, 8, t.ink)
    o += bolt(66, 34, RED, 1.1) + arrow("M160 56 A62 62 0 0 1 160 122", t.ink, False, 2.5) + note(t, 128, 20, "верхня точка", 8)
    for y, w, s in ((66, 30, "малі оберти"), (112, 62, "великі оберти")):
        o += rct(200, y, w, 12, HI, 4) + note(t, 240, y - 10, s, 8)
    return o + cap(t, "іскра раніше", HI, 104, 156, 9)


def p_twin(t):
    o = cylinder(t, None, spark=False) + "".join(at(x, 24, rct(-4, -20, 8, 34, HI, 2), 1, a) + dot(x + d, 45, 7, AMBER) + dot(x + d, 45, 3, RED) for x, a, d in ((150, 12, -3), (164, -12, 3)))
    return o + cap(t, "дві свічки", HI, 48, 28, 9)


def balon(t, x, y, w=92, h=44, col=None):
    return rct(x - w / 2, y - h / 2, w, h, col or GREEN, h / 2)


def p_gaz_reduk(t):
    o = bg(t) + balon(t, 56, 80, 76, 42) + tx(56, 84, "LPG", 13) + rct(130, 50, 60, 60, HI, 12) + dot(160, 80, 18, "#FFFFFF", .5) + engine_box(t, 260, 80, 62, 46)
    o += ln("M94 80 L128 80", RED, 7) + arrow("M192 80 L224 80", GREEN, True, 3) + ln("M146 110 L146 130 L174 130 L174 110", COLD, 4)
    return o + label(t, 104, 48, "рідкий, тиск", RED, "#FFFFFF", 8) + label(t, 222, 48, "газ", GREEN, "#FFFFFF", 8) + cap(t, "редуктор", HI, 160, 26, 9) + note(t, 160, 146, "підігрів антифризом", 8)


def p_multyk(t):
    o = bg(t) + dot(140, 88, 60, grey(t)) + f'<clipPath id="mk"><rect x="80" y="64" width="120" height="90"/></clipPath><circle cx="140" cy="88" r="53" fill="{t.card}"/><circle cx="140" cy="88" r="53" fill="{GREEN}" clip-path="url(#mk)"/>'
    o += rct(180, 48, 30, 40, HI, 5) + ln("M186 76 L150 64", t.ink, 3) + dot(146, 64, 7, AMBER) + ln("M210 60 L252 60", t.ink2, 5)
    return o + tx(136, 116, "80 %", 20) + cap(t, "мультиклапан", HI, 240, 34, 9) + note(t, 250, 104, "поплавок рівня", 8) + ln("M212 102 L154 68", t.ink2, 1.2)


def p_bifuel(t):
    o = side_scene(t) + side_car(t, "wagon", PALE(t)) + rct(108, 104, 40, 14, FUEL, 5) + rct(60, 92, 44, 17, GREEN, 8) + engine_box(t, 226, 100, 36, 18, HI)
    return o + ln("M148 110 L206 106", FUEL, 3) + ln("M104 98 L206 98", GREEN, 3) + label(t, 134, 152, "бензин", FUEL, "#2B2416", 9) + label(t, 74, 152, "газ", GREEN, "#FFFFFF", 9) + note(t, 156, 34, "перемикається на ходу")


def p_metan(t):
    o = bg(t)
    for x, s, c, up in ((82, "метан", GREEN, 1), (230, "пропан-бутан", ORANGE, 0)):
        o += balon(t, x, 84, 84, 30, c) + "".join(arrow(f"M{x+d} {62 if up else 106} L{x+d*1.5} {34 if up else 128}", c, True, 2.5) for d in (-22, 0, 22)) + label(t, x, 152, s, c, "#FFFFFF" if up else "#2B2416", 9)
    return o + tx(82, 89, "CH₄", 14) + tx(230, 89, "LPG", 14, "#2B2416") + note(t, 82, 18, "легший за повітря", 8) + note(t, 230, 18, "важчий за повітря", 8)


PICS = {
    "dor_derzh": ("Автомобільні дороги державного значення", p_dor_derzh),
    "bezp_shv": ("Безпечна швидкість", p_bezp_shv),
    "vydym": ("Видимість у напрямку руху", p_vydym),
    "gab_vag": ("Габаритно-ваговий контроль", p_gab_vag),
    "dozv_masa": ("Дозволена максимальна маса", p_dozv_masa),
    "navant_vis": ("Дозволене максимальне навантаження на вісь", p_navant_vis),
    "dor_umovy": ("Дорожні умови", p_dor_umovy),
    "obstanovka": ("Дорожня обстановка", p_obstanovka),
    "stantsia_pp": ("Дорожня станція патрульної поліції", p_stantsia),
    "expl_sost": ("Експлуатація транспортного состава", p_expl_sost),
    "konteiner": ("Контейнерне перевезення", p_konteiner),
    "krislo_kol": ("Особа, яка рухається в кріслі колісному", p_krislo_kol),
    "transp_zasib": ("Транспортний засіб", p_tz),
    "uchasnyk": ("Учасник дорожнього руху", p_uchasnyk),
    "fakt_masa": ("Фактична маса", p_fakt_masa),
    "fakt_poizd": ("Фактична маса автопоїзда", p_fakt_poizd),
    "lfp": ("Лакофарбове покриття", p_lfp),
    "faeton": ("Фаетон", p_faeton),
    "bolid": ("Болід", p_bolid),
    "replikar": ("Реплікар", p_replikar),
    "atmo": ("Атмосферний двигун", p_atmo),
    "kompresia": ("Компресія", p_kompres),
    "grm": ("Газорозподільний механізм", p_grm),
    "vvt": ("Зміна фаз газорозподілу", p_vvt),
    "vvl": ("Зміна висоти підйому клапанів", p_vvl),
    "potuzhnist": ("Потужність", p_potuzh),
    "moment": ("Крутний момент", p_moment),
    "oberty": ("Оберти двигуна", p_oberty),
    "tnvd": ("ТНВД", p_tnvd),
    "crail": ("Common Rail", p_crail),
    "maf": ("Датчик масової витрати повітря", p_maf),
    "map_sensor": ("Датчик тиску у впуску", p_map),
    "gpf": ("Фільтр частинок бензинового двигуна", p_gpf),
    "nox": ("NOx", p_nox),
    "co2": ("CO₂", p_co2),
    "kryvoship": ("Кривошип", p_kryvoship),
    "balans_val": ("Балансирний вал", p_balans),
    "vkladysh": ("Вкладиш", p_vkladysh),
    "sapun": ("Сапун", p_sapun),
    "dohc": ("DOHC", p_dohc),
    "desmo": ("Десмодромний механізм", p_desmo),
    "kinska_syla": ("Кінська сила", p_ks),
    "litrova": ("Літрова потужність", p_litrova),
    "masl_nasos": ("Масляний насос", p_masl_nasos),
    "masl_rad": ("Масляний радіатор", p_masl_rad),
    "reduk_klapan": ("Редукційний клапан", p_reduk),
    "ventyl_rad": ("Вентилятор радіатора", p_ventyl),
    "dva_kontury": ("Два контури охолодження", p_2kontury),
    "pal_systema": ("Паливна система", p_pal_syst),
    "monoinj": ("Моноінжектор", p_mono),
    "bezposer": ("Безпосереднє впорскування", p_direct),
    "dyz_rampa": ("Дизель із загальною рампою", p_dyz_rampa),
    "zhykler": ("Жиклер", p_zhykler),
    "ekonomaizer": ("Економайзер", p_ekonom),
    "el_pedal": ("Електронна педаль газу", p_el_pedal),
    "rhh": ("Регулятор холостого ходу", p_rhh),
    "sumish": ("Склад суміші", p_sumish),
    "oktan": ("Октанове число", p_oktan),
    "detonatsia": ("Детонація", p_deton),
    "pidigr_dyz": ("Підігрівач дизпалива", p_pidigriv),
    "vpuskna": ("Впускна система", p_vpuskna),
    "rezonator": ("Резонатор впуску", p_rezonator),
    "povitrozab": ("Повітрозабірник", p_povitrozab),
    "biturbo": ("Бітурбо", p_biturbo),
    "westgate": ("Вестгейт", p_westgate),
    "antylag": ("Антилаг", p_antylag),
    "zapaliuvannia": ("Система запалювання", p_zapal),
    "trambler": ("Трамблер", p_trambler),
    "bihunok": ("Бігунок трамблера", p_bihunok),
    "komutator": ("Комутатор запалювання", p_komut),
    "vypered_zap": ("Регулятор випередження запалювання", p_vypered),
    "twin_spark": ("Twin Spark", p_twin),
    "gaz_reduk": ("Газовий редуктор", p_gaz_reduk),
    "multyklapan": ("Мультиклапан", p_multyk),
    "bifuel": ("Бі-фюел", p_bifuel),
    "metan": ("Метан", p_metan),
}
