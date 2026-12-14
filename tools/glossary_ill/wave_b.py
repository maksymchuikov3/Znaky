"""Wave 3a (2026-12-14): engine, fuel, exhaust, cooling, transmission. Own schemes, captions only name parts."""
from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, flow, cylinder, chassis, engine_box, side_hi


def cyl(hi, name, **kw):
    return lambda t: cylinder(t, hi, name=name, **kw)


def tank(t, x, y, col=None):
    col = col or BLUE
    return f'<rect x="{x-34}" y="{y-22}" width="68" height="44" rx="10" fill="{col}"/><rect x="{x-34}" y="{y}" width="68" height="22" rx="10" fill="{AMBER}" opacity=".85"/>'


def box(x, y, w, h, col, inner=""):
    return f'<rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" rx="8" fill="{col}"/>' + inner


def p_dvz(t):
    o = cylinder(t, None, name=None)
    o += f'<circle cx="156" cy="56" r="12" fill="{AMBER}" opacity=".8"/><circle cx="156" cy="56" r="6" fill="{RED}"/>'
    return o + cap(t, "згоряння в циліндрі", HI, 48, 90, 8)


def p_4takt(t):
    o = bg(t)
    names = ("впуск", "стиск", "робочий хід", "випуск")
    for i, n in enumerate(names):
        x = 12 + i * 74
        py = (100, 56, 100, 56)[i]
        o += f'<rect x="{x+10}" y="30" width="50" height="96" rx="4" fill="{grey(t)}" opacity=".45"/><rect x="{x+16}" y="{py}" width="38" height="20" rx="3" fill="{metal(t)}"/>'
        o += f'<line x1="{x+35}" y1="{py+10}" x2="{x+35}" y2="140" stroke="{t.ink}" stroke-width="5"/>'
        if i == 2:
            o += f'<circle cx="{x+35}" cy="44" r="9" fill="{AMBER}"/>'
        o += arrow(f"M{x+35} {py-6 if i % 2 == 0 else py+26} L{x+35} {py-22 if i % 2 == 1 else py+36}", HI, False, 2)[:0]
        o += label(t, x + 35, 152, n, HI if i == 2 else t.card, "#2B2416" if i == 2 else t.ink, 8)
    return o + cap(t, "чотири такти", BLUE, 156, 16, 9)


def p_robobiem(t):
    o = cylinder(t, None, piston_y=110)
    o += f'<rect x="122" y="42" width="68" height="54" fill="{HI}" opacity=".55"/>'
    return o + cap(t, "робочий об'єм", HI, 48, 90, 9)


def p_stysk(t):
    o = bg(t)
    for x, py, n in ((84, 120, "до стиску"), (228, 58, "після стиску")):
        o += f'<rect x="{x-36}" y="30" width="72" height="110" rx="4" fill="{grey(t)}" opacity=".45"/><rect x="{x-30}" y="34" width="60" height="{py-34}" fill="{HI}" opacity=".55"/><rect x="{x-30}" y="{py}" width="60" height="22" rx="3" fill="{metal(t)}"/>'
        o += label(t, x, 156, n, t.card, t.ink, 9)
    return o + arrow("M136 84 L176 84", BLUE, False, 3) + cap(t, "ступінь стиснення", BLUE, 156, 16, 9)


def p_turbo(t):
    snail = lambda x, col: f'<circle cx="{x}" cy="86" r="30" fill="{col}"/><circle cx="{x}" cy="86" r="12" fill="#FFFFFF" opacity=".6"/>'  # noqa: E731
    o = bg(t) + f'<rect x="120" y="80" width="72" height="12" fill="{t.ink2}"/>' + snail(96, GREY_A(t)) + snail(216, HI)
    o += arrow("M300 40 L246 70", RED, True, 2.5) + arrow("M10 40 L66 70", BLUE, True, 2.5) + arrow("M96 120 L96 156", BLUE, False, 2.5)
    return o + label(t, 276, 28, "вихлоп", RED, "#FFFFFF", 9) + label(t, 40, 28, "повітря", BLUE, "#FFFFFF", 9) + label(t, 160, 156, "до двигуна під тиском", t.card, t.ink, 9) + label(t, 216, 132, "турбіна", HI, "#2B2416", 9)


def GREY_A(t):
    return BLUE if not t.dark else "#6F8CC8"


def p_turbina(t):
    import math
    o = bg(t) + f'<circle cx="156" cy="86" r="58" fill="{grey(t)}"/>' + "".join(
        f'<path d="M156 86 Q {156+40*math.cos(a+.5)} {86+40*math.sin(a+.5)} {156+50*math.cos(a)} {86+50*math.sin(a)}" stroke="{HI}" stroke-width="6" fill="none"/>' for a in [i * 0.785 for i in range(8)])
    return o + f'<circle cx="156" cy="86" r="10" fill="{t.ink}"/>' + cap(t, "колесо турбіни", HI, 156, 160, 9)


def p_mech_nag(t):
    o = bg(t) + engine_box(t, 200, 110, 90, 56) + f'<rect x="80" y="40" width="70" height="40" rx="10" fill="{HI}"/>'
    o += f'<circle cx="96" cy="120" r="12" fill="none" stroke="{t.ink}" stroke-width="4"/><circle cx="150" cy="120" r="12" fill="none" stroke="{t.ink}" stroke-width="4"/><path d="M96 108 L150 108 M96 132 L150 132" stroke="{t.ink}" stroke-width="3"/>'
    return o + arrow("M150 60 L188 82", BLUE, True, 2.5) + cap(t, "нагнітач від ременя двигуна", HI, 140, 22, 9)


def p_interkuler(t):
    fins = "".join(f'<line x1="{x}" y1="56" x2="{x}" y2="116" stroke="#FFFFFF" stroke-opacity=".5" stroke-width="2"/>' for x in range(112, 202, 8))
    o = bg(t) + f'<rect x="104" y="52" width="104" height="68" rx="6" fill="{HI}"/>' + fins
    o += arrow("M20 86 L96 86", RED, True, 3) + arrow("M214 86 L292 86", BLUE, True, 3)
    return o + label(t, 54, 70, "гаряче", RED, "#FFFFFF", 9) + label(t, 254, 70, "охолоджене", BLUE, "#FFFFFF", 9) + cap(t, "інтеркулер", HI, 156, 150)


def p_startstop(t):
    o = bg(t) + f'<circle cx="156" cy="80" r="44" fill="{t.card}" stroke="{HI}" stroke-width="5"/><text x="156" y="74" text-anchor="middle" font-size="14" font-weight="800" fill="{t.ink}">ENGINE</text><text x="156" y="94" text-anchor="middle" font-size="11" font-weight="700" fill="{t.ink2}">START STOP</text>'
    return o + cap(t, "мотор глушиться на зупинці", HI, 156, 150, 9)


def p_svichka(t):
    o = bg(t) + f'<g transform="translate(156,0)"><rect x="-10" y="16" width="20" height="16" rx="3" fill="{metal(t)}"/><rect x="-14" y="32" width="28" height="44" rx="4" fill="#EDE7DA"/>'
    o += f'<path d="M-18 76 L18 76 L18 92 L-18 92 Z" fill="{t.ink2}"/><rect x="-12" y="92" width="24" height="28" fill="{metal(t)}"/>' + "".join(f'<line x1="-12" y1="{y}" x2="12" y2="{y+3}" stroke="{t.ink2}" stroke-width="2"/>' for y in range(95, 118, 5))
    o += f'<rect x="-2" y="120" width="4" height="10" fill="{t.ink}"/><path d="M8 120 L8 134 L-2 134" stroke="{t.ink}" stroke-width="3" fill="none"/><path d="M-12 134 L-4 128 L-8 128 L2 120" stroke="{AMBER}" stroke-width="2.5" fill="none"/></g>'
    return o + cap(t, "іскра між електродами", HI, 156, 156, 9)


def p_forsunka(t):
    o = bg(t) + f'<g transform="translate(156,0)"><rect x="-12" y="14" width="24" height="20" rx="4" fill="{t.ink}"/><rect x="-10" y="34" width="20" height="56" rx="3" fill="{HI}"/><path d="M-6 90 L6 90 L2 104 L-2 104 Z" fill="{metal(t)}"/>'
    o += "".join(f'<line x1="0" y1="106" x2="{dx}" y2="150" stroke="{AMBER}" stroke-width="2" stroke-dasharray="2 3"/>' for dx in (-30, -15, 0, 15, 30)) + "</g>"
    return o + cap(t, "розпилює паливо", HI, 156, 160, 9)


def p_karb(t):
    o = bg(t) + f'<rect x="120" y="30" width="72" height="110" rx="8" fill="{grey(t)}"/><path d="M140 30 L140 140 M172 30 L172 140" stroke="{t.sky}" stroke-width="2"/><path d="M146 70 Q156 84 166 70" fill="{t.sky}"/>'
    o += f'<rect x="196" y="76" width="50" height="40" rx="6" fill="{AMBER}" opacity=".8"/><path d="M196 96 L160 96 L156 80" stroke="{AMBER}" stroke-width="3" fill="none"/>'
    o += arrow("M156 16 L156 60", BLUE, True, 2.5) + arrow("M156 110 L156 158", HI, True, 2.5)
    return o + label(t, 222, 132, "поплавкова камера", AMBER, "#2B2416", 8) + label(t, 70, 90, "карбюратор", HI, "#2B2416", 9)


def p_rampa(t):
    o = bg(t) + f'<rect x="56" y="54" width="200" height="16" rx="8" fill="{HI}"/>' + "".join(f'<rect x="{x}" y="70" width="12" height="36" rx="3" fill="{t.ink}"/><rect x="{x-6}" y="106" width="24" height="30" rx="4" fill="{grey(t)}"/>' for x in (80, 124, 168, 212))
    return o + arrow("M14 62 L50 62", AMBER, True, 2.5) + cap(t, "паливна рампа", HI, 156, 30) + label(t, 156, 152, "форсунки", t.card, t.ink, 9)


def p_dross(t):
    o = bg(t) + f'<rect x="40" y="56" width="232" height="60" fill="{grey(t)}" opacity=".5"/><rect x="40" y="52" width="232" height="6" fill="{t.ink2}"/><rect x="40" y="114" width="232" height="6" fill="{t.ink2}"/>'
    o += f'<line x1="140" y1="110" x2="172" y2="62" stroke="{HI}" stroke-width="7" stroke-linecap="round"/><circle cx="156" cy="86" r="5" fill="{t.ink}"/>' + arrow("M50 86 L120 86", BLUE, True, 2.5) + arrow("M190 86 L262 86", BLUE, True, 2.5)
    return o + cap(t, "заслінка дозує повітря", HI, 156, 150, 9)


def p_lambda(t):
    o = bg(t) + f'<rect x="20" y="70" width="272" height="34" rx="17" fill="{grey(t)}"/>' + "".join(f'<circle cx="{x}" cy="87" r="5" fill="{t.ink2}" opacity=".5"/>' for x in range(60, 300, 30))
    o += f'<rect x="146" y="30" width="20" height="44" rx="4" fill="{HI}"/><path d="M156 30 Q 156 10 186 10 L 260 10" stroke="{t.ink}" stroke-width="3" fill="none"/>'
    return o + arrow("M30 140 L290 140", RED, True, 2.5) + cap(t, "кисень у вихлопі", HI, 156, 160, 9)[:0] + label(t, 86, 50, "лямбда-зонд", HI, "#2B2416", 9)


def p_egr(t):
    return flow(t, [(70, 70, 80, 60, "двигун", grey(t), ""), (240, 70, 60, 34, "вихлоп", RED, ""), (156, 132, 70, 26, "клапан EGR", HI, "")],
                [("M110 70 L206 70", RED), ("M240 90 Q 240 132 196 132", RED), ("M120 132 Q 70 132 70 106", HI)])


def p_absorber(t):
    o = bg(t) + tank(t, 60, 108)
    o += f'<rect x="126" y="76" width="60" height="64" rx="8" fill="{t.card}" stroke="{t.ink}" stroke-width="3"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="3.2" fill="{t.ink}"/>' for x, y in ((140, 90), (160, 96), (172, 86), (146, 112), (168, 118), (150, 128), (138, 102), (176, 106), (158, 108)))
    o += engine_box(t, 252, 108, 64, 44)
    o += arrow("M66 82 Q 80 52 118 74", GREEN, True, 2.5) + arrow("M192 86 Q 214 56 244 80", HI, True, 2.5)
    return o + label(t, 60, 146, "бак", t.card, t.ink, 9) + label(t, 156, 156, "абсорбер (вугілля)", GREEN, "#FFFFFF", 9) + label(t, 252, 146, "двигун", t.card, t.ink, 9) + label(t, 92, 40, "пари бензину", t.card, t.ink, 8) + label(t, 222, 40, "на спалення", t.card, t.ink, 8)


def p_kataliz(t):
    o = bg(t) + f'<rect x="20" y="72" width="70" height="26" rx="13" fill="{grey(t)}"/><rect x="222" y="72" width="70" height="26" rx="13" fill="{grey(t)}"/><rect x="90" y="54" width="132" height="62" rx="20" fill="{HI}"/>'
    o += "".join(f'<rect x="{x}" y="{y}" width="8" height="8" fill="#FFFFFF" opacity=".5"/>' for x in range(104, 210, 12) for y in range(66, 106, 12))
    return o + arrow("M10 140 L100 140", RED, True, 2.5) + arrow("M212 140 L302 140", GREEN, True, 2.5) + cap(t, "каталізатор", HI, 156, 28) + label(t, 54, 156, "токсичні гази", RED, "#FFFFFF", 8) + label(t, 258, 156, "менш шкідливі", GREEN, "#FFFFFF", 8)


def p_dpf(t):
    o = bg(t) + f'<rect x="20" y="72" width="70" height="26" rx="13" fill="{grey(t)}"/><rect x="222" y="72" width="70" height="26" rx="13" fill="{grey(t)}"/><rect x="90" y="54" width="132" height="62" rx="20" fill="{HI}"/>'
    o += "".join(f'<line x1="{x}" y1="60" x2="{x}" y2="110" stroke="#FFFFFF" stroke-width="3" opacity=".55"/>' for x in range(106, 210, 10))
    o += "".join(f'<circle cx="{x}" cy="{y}" r="3" fill="#2B2D33"/>' for x, y in ((30, 86), (44, 80), (58, 90), (100, 74), (100, 96), (100, 86)))
    return o + arrow("M212 140 L302 140", GREEN, True, 2.5) + cap(t, "фільтр затримує сажу", HI, 156, 28, 9)


def p_scr(t):
    o = bg(t) + f'<rect x="20" y="80" width="272" height="26" rx="13" fill="{grey(t)}"/><rect x="170" y="66" width="100" height="54" rx="18" fill="{HI}"/>'
    o += f'<rect x="80" y="22" width="44" height="40" rx="8" fill="#5BA9E0"/><text x="102" y="47" text-anchor="middle" font-size="9" font-weight="800" fill="#FFFFFF">AdBlue</text><path d="M102 62 L102 80" stroke="#5BA9E0" stroke-width="3"/>'
    o += "".join(f'<circle cx="{102+dx}" cy="{90+dy}" r="2" fill="#5BA9E0"/>' for dx, dy in ((-6, 2), (4, 6), (10, 0), (-2, 10)))
    return o + arrow("M10 140 L300 140", RED, True, 2)[:0] + cap(t, "SCR-нейтралізатор", HI, 220, 140, 9)


def p_adblue(t):
    o = bg(t) + f'<path d="M110 40 L190 40 L196 52 L196 140 Q196 148 188 148 L118 148 Q110 148 110 140 Z" fill="#5BA9E0"/><rect x="132" y="24" width="36" height="16" rx="3" fill="{t.ink}"/>'
    o += f'<text x="153" y="100" text-anchor="middle" font-size="16" font-weight="800" fill="#FFFFFF">AdBlue</text>'
    return o + cap(t, "розчин сечовини", BLUE, 156, 164 - 4, 9)


def p_hbo(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6")
    o += f'<rect x="64" y="96" width="40" height="18" rx="9" fill="{HI}"/><path d="M104 106 L200 106" stroke="{HI}" stroke-width="3" stroke-dasharray="5 3"/><rect x="200" y="96" width="20" height="14" rx="3" fill="{HI}"/>'
    return o + cap(t, "балон, магістраль, редуктор", HI, 156, 22, 9)


def p_oliva(t):
    o = bg(t) + f'<path d="M120 56 L176 56 L200 80 L200 144 L120 144 Z" fill="{AMBER}"/><rect x="168" y="36" width="18" height="20" rx="3" fill="{t.ink}"/><rect x="128" y="90" width="64" height="30" rx="4" fill="#FFFFFF" opacity=".7"/>'
    o += f'<text x="160" y="110" text-anchor="middle" font-size="12" font-weight="800" fill="#2B2416">5W-30</text>'
    return o + cap(t, "моторна олива", AMBER, 156, 22)


def p_okholod(t):
    o = bg(t) + engine_box(t, 96, 86, 80, 60) + f'<rect x="210" y="46" width="70" height="80" rx="6" fill="{BLUE}" opacity=".6"/>' + "".join(f'<line x1="214" y1="{y}" x2="276" y2="{y}" stroke="#FFFFFF" stroke-opacity=".5"/>' for y in range(52, 124, 7))
    o += arrow("M138 60 Q 174 36 206 56", RED, True, 3) + arrow("M208 118 Q 174 140 138 112", "#5BA9E0", True, 3)
    return o + cap(t, "рідина циркулює по колу", BLUE, 156, 156, 9)


def p_termostat(t):
    o = bg(t) + f'<circle cx="156" cy="80" r="40" fill="{metal(t)}"/><circle cx="156" cy="80" r="22" fill="{HI}"/><path d="M156 40 L156 120" stroke="{t.ink}" stroke-width="3"/><path d="M118 80 L194 80" stroke="{t.ink2}" stroke-width="5"/>'
    o += arrow("M40 80 L108 80", RED, True, 3)
    return o + cap(t, "відкривається, коли рідина гаряча", HI, 156, 150, 9)


def p_radiator(t):
    o = bg(t) + f'<rect x="76" y="30" width="160" height="100" rx="6" fill="{HI}"/>' + "".join(f'<line x1="84" y1="{y}" x2="228" y2="{y}" stroke="#FFFFFF" stroke-opacity=".45" stroke-width="2"/>' for y in range(38, 126, 7))
    o += f'<rect x="70" y="24" width="172" height="10" rx="4" fill="{t.ink2}"/><rect x="70" y="126" width="172" height="10" rx="4" fill="{t.ink2}"/>' + "".join(arrow(f"M{x} 160 L{x} 140", BLUE, False, 2) for x in (110, 156, 202))
    return o + cap(t, "радіатор", HI, 156, 14 + 2, 9)


def p_pompa(t):
    import math
    o = bg(t) + f'<circle cx="156" cy="84" r="50" fill="{grey(t)}"/>' + "".join(f'<path d="M156 84 L{156+40*math.cos(a)} {84+40*math.sin(a)}" stroke="{HI}" stroke-width="7" stroke-linecap="round"/>' for a in [i * 1.047 for i in range(6)])
    return o + f'<circle cx="156" cy="84" r="9" fill="{t.ink}"/>' + arrow("M220 60 Q 250 84 220 112", BLUE, True, 3) + cap(t, "крильчатка помпи", HI, 156, 156, 9)


def p_bachok(t):
    o = bg(t) + f'<rect x="112" y="40" width="88" height="100" rx="12" fill="#FFFFFF" opacity=".75" stroke="{t.ink2}" stroke-width="2"/><rect x="114" y="90" width="84" height="48" rx="10" fill="#F28CB0"/>'
    o += f'<line x1="204" y1="74" x2="220" y2="74" stroke="{t.ink}" stroke-width="2"/><line x1="204" y1="112" x2="220" y2="112" stroke="{t.ink}" stroke-width="2"/><rect x="138" y="26" width="36" height="16" rx="4" fill="{t.ink}"/>'
    return o + label(t, 248, 74, "MAX", t.card, t.ink, 9) + label(t, 248, 112, "MIN", t.card, t.ink, 9) + cap(t, "розширювальний бачок", HI, 156, 158, 9)


def p_antifriz(t):
    o = bg(t) + f'<path d="M120 56 L176 56 L200 80 L200 144 L120 144 Z" fill="#F28CB0"/><rect x="168" y="36" width="18" height="20" rx="3" fill="{t.ink}"/>'
    o += f'<g transform="translate(160,100)" stroke="#FFFFFF" stroke-width="3" stroke-linecap="round"><path d="M0 -18 L0 18 M-16 -9 L16 9 M-16 9 L16 -9"/></g>'
    return o + cap(t, "не замерзає взимку", BLUE, 156, 22, 9)


def p_benz_vs_dyz(diesel):
    def f(t):
        return cylinder(t, "glow" if diesel else "plug", name=None, spark=not diesel) + cap(t, "займання від стиску" if diesel else "іскра від свічки", HI, 48, 90, 8)
    return f


def p_opozyt(t):
    o = bg(t) + f'<rect x="126" y="40" width="60" height="96" rx="8" fill="{grey(t)}"/>'
    for side in (-1, 1):
        x0 = 156 + side * 30
        o += "".join(f'<rect x="{x0 if side > 0 else x0-90}" y="{y}" width="90" height="34" rx="6" fill="{HI}" opacity=".85"/>' for y in (44, 98))
        o += "".join(arrow(f"M{x0+side*80} {y+17} L{x0+side*20} {y+17}", t.ink, False, 2) for y in (44, 98))
    return o + cap(t, "циліндри лежать один напроти одного", HI, 156, 158, 9)


def p_vr6(t):
    o = bg(t) + f'<path d="M100 150 L156 60 L212 150 Z" fill="{grey(t)}" opacity=".5"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="15" fill="{HI}"/>' for x, y in ((120, 70), (156, 70), (192, 70), (138, 98), (174, 98), (210, 98)))
    return o + cap(t, "6 циліндрів, вузький кут V", HI, 156, 22, 9)


def p_pedal(t):
    o = bg(t) + f'<path d="M190 20 L176 120" stroke="{t.ink2}" stroke-width="6" stroke-linecap="round"/><rect x="150" y="100" width="44" height="56" rx="8" fill="{HI}" transform="rotate(-12 172 128)"/>'
    o += f'<path d="M60 150 Q 90 112 140 120" stroke="{t.ink}" stroke-width="14" fill="none" stroke-linecap="round"/>'
    return o + cap(t, "педаль газу", HI, 156, 22)


def p_kotushka(t):
    o = bg(t) + f'<rect x="130" y="24" width="52" height="96" rx="8" fill="{HI}"/>' + "".join(f'<line x1="136" y1="{y}" x2="176" y2="{y}" stroke="#FFFFFF" stroke-opacity=".5" stroke-width="2"/>' for y in range(36, 110, 6))
    o += f'<rect x="146" y="120" width="20" height="30" fill="{t.ink}"/><path d="M182 40 L240 40" stroke="{t.ink}" stroke-width="3"/>'
    return o + cap(t, "котушка дає високу напругу", HI, 156, 160, 9)


def p_pryvid_remin(t):
    o = bg(t) + f'<path d="M92 40 L220 56 M92 128 L220 112 M92 40 A44 44 0 0 0 92 128 M220 56 A28 28 0 0 1 220 112" stroke="{HI}" stroke-width="7" fill="none"/>'
    o += f'<circle cx="92" cy="84" r="38" fill="{grey(t)}"/><circle cx="220" cy="84" r="22" fill="{grey(t)}"/><circle cx="160" cy="26" r="12" fill="{grey(t)}"/>'
    return o + label(t, 92, 84, "колінвал", t.card, t.ink, 8) + label(t, 220, 84, "генератор", t.card, t.ink, 8) + cap(t, "привідний ремінь", HI, 156, 156, 9)


def p_filtr(name, col=None):
    def f(t):
        o = bg(t) + f'<rect x="110" y="34" width="92" height="104" rx="14" fill="{col or HI}"/>' + "".join(f'<line x1="{x}" y1="44" x2="{x}" y2="128" stroke="#FFFFFF" stroke-opacity=".5" stroke-width="3"/>' for x in range(122, 196, 9))
        return o + cap(t, name, col or HI, 156, 156, 9)
    return f


def p_pal_bak(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6") + f'<rect x="110" y="110" width="50" height="14" rx="6" fill="{HI}"/><rect x="110" y="117" width="50" height="7" rx="3" fill="{AMBER}"/>'
    return o + cap(t, "паливний бак")


def p_kryshka(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6") + f'<circle cx="114" cy="100" r="7" fill="{HI}"/>'
    return o + cap(t, "кришка паливного бака")


def p_glushnyk(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6") + f'<path d="M230 118 L120 120 L60 120" stroke="{t.ink2}" stroke-width="4" fill="none"/><rect x="66" y="114" width="40" height="12" rx="6" fill="{HI}"/>'
    return o + cap(t, "глушник")


def p_vypusk(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6") + f'<path d="M232 110 L226 120 L60 120 L46 118" stroke="{HI}" stroke-width="5" fill="none"/><rect x="150" y="115" width="26" height="10" rx="5" fill="{HI}"/><rect x="72" y="115" width="34" height="10" rx="5" fill="{HI}"/>'
    return o + cap(t, "випускна система")


def p_kolektor(inlet):
    def f(t):
        o = bg(t) + f'<rect x="90" y="96" width="140" height="50" rx="6" fill="{grey(t)}"/>' + "".join(f'<circle cx="{x}" cy="121" r="10" fill="{t.sky}"/>' for x in (114, 146, 178, 210))
        col = BLUE if inlet else RED
        o += "".join(f'<path d="M{x} 96 Q {x} 60 {160} 40" stroke="{HI}" stroke-width="12" fill="none" stroke-linecap="round"/>' for x in (114, 146, 178, 210))
        o += arrow("M200 26 L170 38", col, False, 2.5) if inlet else arrow("M170 34 L240 24", col, False, 2.5)
        return o + cap(t, "впускний колектор" if inlet else "випускний колектор", HI, 70, 40, 9)
    return f


# ---------- transmission ----------
def p_zcheplennia(t):
    o = bg(t) + f'<rect x="86" y="30" width="22" height="110" rx="4" fill="{grey(t)}"/><rect x="118" y="36" width="10" height="98" rx="3" fill="{HI}"/><rect x="138" y="40" width="16" height="90" rx="3" fill="{metal(t)}"/>'
    o += f'<rect x="20" y="78" width="66" height="14" fill="{t.ink2}"/><rect x="154" y="78" width="140" height="14" fill="{t.ink2}"/>'
    return o + label(t, 96, 18, "маховик", t.card, t.ink, 8) + label(t, 124, 156, "диск зчеплення", HI, "#2B2416", 8) + label(t, 210, 50, "кошик", t.card, t.ink, 8)


def p_makhovyk(t):
    import math
    o = bg(t) + f'<circle cx="156" cy="84" r="62" fill="{HI}"/>' + "".join(f'<rect x="153" y="20" width="6" height="8" fill="{t.ink}" transform="rotate({a} 156 84)"/>' for a in range(0, 360, 10))
    return o + f'<circle cx="156" cy="84" r="16" fill="{t.ink2}"/>' + cap(t, "маховик", HI, 156, 160 - 2, 9)


def p_dvomas(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="62" fill="{HI}" opacity=".6"/><circle cx="156" cy="84" r="46" fill="{grey(t)}"/>' + "".join(f'<path d="M{156+30*math.cos(a)} {84+30*math.sin(a)} q 4 -6 8 0 t 8 0" stroke="{HI}" stroke-width="3" fill="none" transform="rotate({math.degrees(a)} {156+30*math.cos(a)} {84+30*math.sin(a)})"/>' for a in [i * 1.57 for i in range(4)])
    return o + f'<circle cx="156" cy="84" r="12" fill="{t.ink2}"/>' + cap(t, "дві маси і пружини між ними", HI, 156, 160, 9)


import math  # noqa: E402


def shifter(t, pattern, hi_pos=None):
    o = bg(t) + f'<rect x="96" y="24" width="120" height="122" rx="16" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/>'
    o += pattern
    return o


def p_mkpp(t):
    pat = f'<path d="M124 50 L124 120 M156 50 L156 120 M188 50 L188 120 M124 85 L188 85" stroke="{t.ink2}" stroke-width="4" fill="none"/>'
    pat += "".join(f'<text x="{x}" y="{y}" text-anchor="middle" font-size="13" font-weight="800" fill="{t.ink}">{n}</text>' for x, y, n in ((124, 44, "1"), (124, 136, "2"), (156, 44, "3"), (156, 136, "4"), (188, 44, "5"), (188, 136, "R")))
    pat += f'<circle cx="156" cy="85" r="12" fill="{HI}"/>'
    return shifter(t, pat) + cap(t, "ручне перемикання", HI, 156, 160, 9)


def p_akpp(t, hi="D", name="P R N D"):
    pat = "".join(f'<text x="156" y="{48+i*26}" text-anchor="middle" font-size="18" font-weight="800" fill="{HI if n == hi else t.ink2}">{n}</text>' for i, n in enumerate("PRND"))
    pat += f'<rect x="132" y="{30+"PRND".index(hi)*26}" width="48" height="24" rx="8" fill="none" stroke="{HI}" stroke-width="3"/>'
    return shifter(t, pat)


def p_akpp_auto(t):
    return p_akpp(t) + cap(t, "передачі перемикаються самі", HI, 156, 160, 9)


def p_neitral(t):
    return p_akpp(t, "N") + cap(t, "нейтраль: двигун від'єднаний", HI, 156, 160, 9)


def p_manual_akpp(t):
    o = shifter(t, f'<text x="136" y="70" text-anchor="middle" font-size="26" font-weight="800" fill="{HI}">+</text><text x="136" y="120" text-anchor="middle" font-size="26" font-weight="800" fill="{HI}">−</text><rect x="168" y="44" width="24" height="80" rx="10" fill="{t.ink2}"/><text x="180" y="88" text-anchor="middle" font-size="14" font-weight="800" fill="#FFFFFF">M</text>')
    return o + cap(t, "ручний режим", HI, 156, 160, 9)


def p_variator(t):
    o = bg(t)
    for x, r1, r2 in ((96, 46, 22), (220, 26, 40)):
        o += f'<path d="M{x-12} {84-r1} L{x} 84 L{x-12} {84+r1} Z M{x+12} {84-r1} L{x} 84 L{x+12} {84+r1} Z" fill="{grey(t)}"/>'
    o += f'<path d="M96 {84-34} L220 {84-30} M96 {84+34} L220 {84+30}" stroke="{HI}" stroke-width="6"/>'
    return o + cap(t, "ремінь між двома шківами", HI, 156, 156, 9)


def p_robot(t):
    o = p_mkpp(t)
    return o.replace("ручне перемикання", "механіка, яку перемикає привод")


def p_dsg(t):
    o = bg(t) + f'<rect x="70" y="40" width="16" height="90" rx="3" fill="{HI}"/><rect x="96" y="40" width="16" height="90" rx="3" fill="{BLUE}"/>'
    o += f'<rect x="112" y="60" width="160" height="10" fill="{HI}"/><rect x="112" y="100" width="160" height="10" fill="{BLUE}"/>'
    return o + label(t, 214, 46, "непарні передачі", HI, "#2B2416", 8) + label(t, 214, 124, "парні передачі", BLUE, "#FFFFFF", 8) + cap(t, "два зчеплення", HI, 90, 152, 9)


def gears(t, r1=34, r2=20, col1=None, col2=None):
    def g(x, y, r, col):
        teeth = "".join(f'<rect x="{x-3}" y="{y-r-6}" width="6" height="8" fill="{col}" transform="rotate({a} {x} {y})"/>' for a in range(0, 360, int(360 / max(8, r // 2))))
        return teeth + f'<circle cx="{x}" cy="{y}" r="{r}" fill="{col}"/><circle cx="{x}" cy="{y}" r="5" fill="{t.sky}"/>'
    return g(120, 86, r1, col1 or grey(t)) + g(120 + r1 + r2 + 6, 86, r2, col2 or HI)


def p_peredatne(t):
    return bg(t) + gears(t) + cap(t, "передатне число", HI, 156, 158, 9)


def p_planet(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="64" fill="none" stroke="{grey(t)}" stroke-width="10"/><circle cx="156" cy="84" r="18" fill="{HI}"/>'
    o += "".join(f'<circle cx="{156+38*math.cos(a)}" cy="{84+38*math.sin(a)}" r="16" fill="{BLUE}"/>' for a in (0, 2.094, 4.188))
    return o + cap(t, "сонце, сателіти, коронна шестерня", HI, 156, 162, 8)


def drive(name, driven, extra=""):
    def f(t):
        return chassis(t, driven, extra, name=name)
    return f


def p_awd_extra(t):
    return f'<line x1="104" y1="85" x2="208" y2="85" stroke="{HI}" stroke-width="5"/><circle cx="156" cy="85" r="8" fill="{HI}"/>'


def chassis_with(name, overlay, driven="RF"):
    def f(t):
        return chassis(t, driven, overlay(t), name=name)
    return f


PICS = {
    "dvz": ("Двигун внутрішнього згоряння", p_dvz),
    "chotyrytakt": ("Чотиритактний двигун", p_4takt),
    "blok": ("Блок циліндрів", cyl("block", "блок циліндрів")),
    "gbts": ("Головка блока циліндрів", cyl("head", "ГБЦ")),
    "tsylindr": ("Циліндр", cyl("liner", "циліндр")),
    "porshen": ("Поршень", cyl("piston", "поршень")),
    "shatun": ("Шатун", cyl("rod", "шатун")),
    "kolinval": ("Колінчастий вал", cyl("crank", "колінчастий вал")),
    "klapan": ("Клапан", cyl("valve", "клапани")),
    "rozpodval": ("Розподільний вал", cyl("cam", "розподільний вал")),
    "remin_grm": ("Ремінь ГРМ", cyl("belt", "ремінь ГРМ")),
    "lantsiug_grm": ("Ланцюг ГРМ", cyl("chain", "ланцюг ГРМ")),
    "prokladka": ("Прокладка ГБЦ", cyl("gasket", "прокладка ГБЦ")),
    "karter": ("Картер", cyl("sump", "картер")),
    "hilza": ("Гільза циліндра", cyl("liner", "гільза")),
    "robobiem": ("Робочий об'єм", p_robobiem),
    "stysk": ("Ступінь стиснення", p_stysk),
    "turbo": ("Турбонаддув", p_turbo),
    "turbina": ("Турбіна", p_turbina),
    "mech_nag": ("Механічний нагнітач", p_mech_nag),
    "interkuler": ("Інтеркулер", p_interkuler),
    "startstop": ("Старт-стоп", p_startstop),
    "svichka": ("Свічка запалювання", p_svichka),
    "svichka_rozh": ("Свічка розжарювання", lambda t: cylinder(t, "glow", name="свічка розжарювання", spark=False)),
    "forsunka": ("Форсунка", p_forsunka),
    "inzhektor": ("Інжектор", lambda t: cylinder(t, "injector", name="інжектор", spark=False)),
    "karb": ("Карбюратор", p_karb),
    "rampa": ("Паливна рампа", p_rampa),
    "dross": ("Дросельна заслінка", p_dross),
    "lambda": ("Лямбда-зонд", p_lambda),
    "egr": ("Рециркуляція вихлопних газів", p_egr),
    "absorber": ("Абсорбер", p_absorber),
    "uloval": ("Система уловлювання парів бензину", p_absorber),
    "kataliz": ("Каталізатор", p_kataliz),
    "dpf": ("Сажовий фільтр", p_dpf),
    "scr": ("SCR", p_scr),
    "adblue": ("AdBlue", p_adblue),
    "hbo": ("Газобалонне обладнання", p_hbo),
    "oliva": ("Моторна олива", p_oliva),
    "okholod": ("Охолоджувальна рідина", p_okholod),
    "termostat": ("Термостат", p_termostat),
    "radiator": ("Радіатор", p_radiator),
    "pompa": ("Помпа", p_pompa),
    "bachok": ("Розширювальний бачок", p_bachok),
    "antifriz": ("Антифриз", p_antifriz),
    "benzyn": ("Бензиновий двигун", p_benz_vs_dyz(False)),
    "dyzel": ("Дизельний двигун", p_benz_vs_dyz(True)),
    "opozyt": ("Опозитний двигун", p_opozyt),
    "vr6": ("VR6", p_vr6),
    "pedal": ("Педаль газу", p_pedal),
    "kotushka": ("Котушка запалювання", p_kotushka),
    "pryvid_remin": ("Привідний ремінь", p_pryvid_remin),
    "masl_filtr": ("Масляний фільтр", p_filtr("масляний фільтр", AMBER)),
    "pal_filtr": ("Паливний фільтр", p_filtr("паливний фільтр")),
    "pov_filtr": ("Повітряний фільтр", p_filtr("повітряний фільтр", BLUE)),
    "pal_bak": ("Паливний бак", p_pal_bak),
    "kryshka": ("Кришка паливного бака", p_kryshka),
    "glushnyk": ("Глушник", p_glushnyk),
    "vypusk": ("Випускна система", p_vypusk),
    "vpusk_kol": ("Впускний колектор", p_kolektor(True)),
    "vypusk_kol": ("Випускний колектор", p_kolektor(False)),
    # transmission
    "zcheplennia": ("Зчеплення", p_zcheplennia),
    "makhovyk": ("Маховик", p_makhovyk),
    "dvomas": ("Двомасовий маховик", p_dvomas),
    "mkpp": ("Механічна коробка передач", p_mkpp),
    "akpp": ("Автоматична коробка передач", p_akpp_auto),
    "neitral": ("Нейтраль", p_neitral),
    "ruchnyi_akpp": ("Ручний режим АКПП", p_manual_akpp),
    "variator": ("Варіатор", p_variator),
    "robot": ("Роботизована коробка", p_robot),
    "dsg": ("Коробка з двома зчепленнями", p_dsg),
    "peredatne": ("Передатне число", p_peredatne),
    "planet": ("Планетарна передача", p_planet),
    "pryvid": ("Привід", drive("ведучі колеса", "F")),
    "perednii": ("Передній привід", drive("передній привід", "F")),
    "zadnii": ("Задній привід", drive("задній привід", "R")),
    "auto_4wd": ("Автоматичний повний привід", chassis_with("повний привід вмикається сам", lambda t: f'<line x1="104" y1="85" x2="208" y2="85" stroke="{HI}" stroke-width="5"/>' + label(t, 156, 20, "AUTO", GREEN, "#FFFFFF", 10))),
    "pidkl_4wd": ("Підключуваний повний привід", chassis_with("повний привід вмикає водій", lambda t: f'<line x1="104" y1="85" x2="208" y2="85" stroke="{HI}" stroke-width="5"/><rect x="136" y="8" width="40" height="22" rx="6" fill="{t.ink}"/><text x="156" y="23" text-anchor="middle" font-size="10" font-weight="800" fill="#FFFFFF">4WD</text>')),
    "rozdatka": ("Роздавальна коробка", chassis_with("роздавальна коробка", lambda t: f'<line x1="104" y1="85" x2="208" y2="85" stroke="{grey(t)}" stroke-width="5"/><rect x="140" y="74" width="30" height="22" rx="4" fill="{HI}"/>')),
    "dyfer": ("Диференціал", chassis_with("диференціал", lambda t: f'<circle cx="104" cy="85" r="12" fill="{HI}"/>', "R")),
    "kardan": ("Карданний вал", chassis_with("карданний вал", lambda t: f'<line x1="104" y1="85" x2="208" y2="85" stroke="{HI}" stroke-width="6"/>', "R")),
    "pivvis": ("Піввісь", chassis_with("півосі", lambda t: f'<line x1="208" y1="52" x2="208" y2="118" stroke="{HI}" stroke-width="6"/>', "F")),
    "shrus": ("ШРУС", chassis_with("ШРУСи", lambda t: "".join(f'<circle cx="208" cy="{y}" r="7" fill="{HI}"/>' for y in (58, 74, 96, 112)), "F")),
    "golovna_per": ("Головна передача", chassis_with("головна передача", lambda t: f'<line x1="104" y1="85" x2="208" y2="85" stroke="{grey(t)}" stroke-width="5"/><rect x="92" y="73" width="24" height="24" rx="5" fill="{HI}"/>', "R")),
    "veduche": ("Ведуче колесо", drive("ведучі колеса", "R")),
}
