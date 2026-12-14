"""Wave 2a (2026-12-14): ПДР people and places, other ПДР notions, body. Captions only name what is shown."""
from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, side_hi, person, seated, seat, steering, beam


# ---------- ПДР 1.10 ----------
def p_vodii(t):
    return bg(t) + seat(t, 120, 120) + seated(t, 122, 120) + steering(t, 176, 88, 20) + f'<rect x="210" y="96" width="60" height="38" rx="6" fill="{t.card}" stroke="{BLUE}" stroke-width="2"/><rect x="216" y="104" width="16" height="20" rx="2" fill="{BLUE}" opacity=".5"/><path d="M238 108 L262 108 M238 116 L258 116 M238 124 L254 124" stroke="{t.ink2}" stroke-width="2"/>' + cap(t, "керує ТЗ і має посвідчення", BLUE, 156, 150, 9)


def p_pasazhyr(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#9DB0D8")
    o += f'<g transform="translate(0,6)">{seated(t, 180, 92, t.ink2)}{seated(t, 118, 92, HI)}</g>'
    return o + cap(t, "пасажир", HI, 118, 22)


def p_pishokhid(t):
    zebra = "".join(f'<rect x="136" y="{y}" width="40" height="7" fill="{t.line}"/>' for y in range(46, 126, 13))
    return road(t, 40, 130, walks=True) + zebra + ped(156, 86, HI) + ped(40, 18) + ped(260, 140) + cap(t, "пішохід", HI, 220, 86)


def p_velosypedyst(t):
    o = side_scene(t) + two_wheeler(t, GREEN, False)
    o += f'<g transform="translate(150,0)"><circle cx="6" cy="34" r="8" fill="{HI}"/><path d="M2 42 L-6 72 M-2 46 L36 58 M-6 72 L6 96" stroke="{HI}" stroke-width="7" stroke-linecap="round" fill="none"/></g>'
    return o + cap(t, "велосипедист", HI, 70, 30)


def p_reguliuv(t):
    o = bg(t) + person(t, 156, 140, "#3C4A66", 1.5)
    o += f'<rect x="146" y="80" width="20" height="24" rx="4" fill="#D8F25A" opacity=".9"/><path d="M146 86 L166 86 M146 96 L166 96" stroke="#FFFFFF" stroke-width="2.5"/>'
    o += f'<g transform="rotate(-35 172 90)"><rect x="170" y="88" width="46" height="6" rx="3" fill="#FFFFFF" stroke="{t.ink}"/><rect x="180" y="88" width="8" height="6" fill="{RED}"/><rect x="196" y="88" width="8" height="6" fill="{RED}"/></g>'
    return o + cap(t, "жезл", RED, 236, 54) + cap(t, "одяг підвищеної видимості", AMBER, 156, 156, 9)


def p_zhytlova(t):
    o = bg(t, t.grass) + f'<rect x="0" y="96" width="{W}" height="40" fill="{t.walk}"/>'
    for x in (30, 200):
        o += f'<rect x="{x}" y="20" width="80" height="66" rx="4" fill="{t.body}" opacity=".55"/>' + "".join(f'<rect x="{x+10+i*22}" y="{30+j*20}" width="12" height="12" fill="#FFFFFF" opacity=".7"/>' for i in range(3) for j in range(2))
    o += ped(140, 106) + ped(170, 112, GREEN) + car(260, 116, 180, ORANGE)
    o += f'<rect x="126" y="22" width="56" height="46" rx="4" fill="#2F6FD0"/><rect x="132" y="28" width="44" height="34" rx="2" fill="#FFFFFF"/><path d="M142 54 L142 42 L154 34 L166 42 L166 54 Z" fill="#2F6FD0"/>'
    return o + cap(t, "знак 5.34", BLUE, 156, 154)


def p_naselenyi(t):
    o = road(t, 100, 150) + f'<rect x="0" y="40" width="{W}" height="56" fill="{t.grass}"/>'
    o += "".join(f'<rect x="{x}" y="{58-h}" width="34" height="{h+36}" fill="{t.body}" opacity=".35"/>' for x, h in ((170, 14), (212, 30), (254, 8)))
    o += f'<rect x="110" y="20" width="4" height="80" fill="{t.ink2}"/><rect x="78" y="22" width="68" height="34" rx="3" fill="#FFFFFF" stroke="{t.ink}" stroke-width="2"/><text x="112" y="44" text-anchor="middle" font-size="11" font-weight="800" fill="#1B1B1B">ОДЕСА</text>'
    return o + car(60, 136) + arrow("M86 136 L 150 136", GREEN, True, 2) + cap(t, "знак 5.49", BLUE, 112, 76, 9)


def p_hazon(t):
    o = bg(t) + f'<rect x="0" y="110" width="{W}" height="60" fill="{t.road}"/><rect x="0" y="66" width="{W}" height="44" fill="#6DBF73" opacity=".85"/>'
    o += "".join(f'<path d="M{x} 70 L{x+3} 60 L{x+6} 70" stroke="#3E9446" stroke-width="2" fill="none"/>' for x in range(6, 312, 14))
    o += f'<rect x="0" y="106" width="{W}" height="6" fill="{t.walk}"/>' + car(220, 140)
    return o + cap(t, "газон: посіяний дерновий покрив", GREEN, 156, 40, 9)


def p_dor_roboty(t):
    o = road(t, 40, 130) + "".join(f'<path d="M{x} 102 L{x+6} 82 L{x+12} 102 Z" fill="{ORANGE}"/><rect x="{x+2}" y="90" width="8" height="3" fill="#FFFFFF"/>' for x in (120, 160, 200, 240))
    o += f'<rect x="210" y="104" width="70" height="22" rx="3" fill="#7A6A52" opacity=".55"/>' + person(t, 258, 126, ORANGE, .7)
    o += f'<polygon points="70,22 90,56 50,56" fill="#FFFFFF" stroke="{RED}" stroke-width="4" stroke-linejoin="round"/>' + person(t, 70, 54, "#1B1B1B", .32)
    return o + car(60, 108, 0, GREEN)[:0] + car(30, 66, 0) + cap(t, "дорожні роботи", AMBER, 200, 152)


def p_manevr(t):
    o = road(t, 25, 145, lanes=4)
    o += car(60, 129) + arrow("M84 129 C 130 129, 130 101, 176 101", GREEN, True, 2.5)
    return o + car(220, 72, 180, t.ink2) + cap(t, "перестроювання — один з маневрів", GREEN, 156, 160, 9)


def p_mtz(t):
    o = side_scene(t) + side_car(t)
    o += f'<rect x="200" y="94" width="46" height="18" rx="4" fill="{HI}"/>' + "".join(f'<circle cx="{208+i*10}" cy="103" r="3" fill="#FFFFFF"/>' for i in range(4))
    return o + cap(t, "рух за допомогою двигуна", HI)


def p_dtp(t):
    o = cross_base(t) + car(140, 100, 20) + car(168, 76, -70, ORANGE)
    o += f'<path d="M150 78 L156 70 L158 80 L168 72 L164 84" stroke="{RED}" stroke-width="3" fill="none" stroke-linejoin="round"/>'
    return o + tri(250, 150, 18)[:0] + cap(t, "ДТП", RED, 60, 30)


def p_nebezpeka(t):
    o = road(t, 40, 130, walks=True) + car(80, 108) + ped(176, 96, HI) + arrow("M176 112 L176 124", HI, False, 2)
    o += arrow("M104 108 L150 108", RED, False, 2.5)
    return o + cap(t, "раптова поява об'єкта на смузі", RED, 156, 158, 9)


def p_dus(t):
    o = bg(t) + f'<path d="M110 140 L110 50 Q110 30 130 30 L176 30" stroke="{t.ink2}" stroke-width="10" fill="none" stroke-linecap="round"/>'
    o += f'<path d="M126 52 Q120 36 140 36 L180 36 Q198 36 198 56 L198 124 L126 124 Z" fill="{HI}" opacity=".9"/><circle cx="160" cy="58" r="12" fill="#FFE1CC"/><rect x="146" y="72" width="28" height="36" rx="10" fill="{BLUE}"/>'
    o += f'<path d="M142 72 L176 104 M178 72 L144 104" stroke="#2B2D33" stroke-width="4" opacity=".7"/>'
    return o + cap(t, "утримує дитину під час гальмування", HI, 156, 152, 9)


def p_krislo(t):
    o = side_scene(t) + f'<circle cx="140" cy="108" r="26" fill="none" stroke="{t.ink}" stroke-width="5"/><circle cx="186" cy="126" r="8" fill="{t.ink}"/>'
    o += f'<path d="M122 60 L126 100 L176 100 L186 118" stroke="{HI}" stroke-width="6" fill="none" stroke-linejoin="round"/>'
    return o + seated(t, 140, 96, BLUE) + cap(t, "крісло колісне", HI)


def p_reikovyi(t):
    o = bg(t, t.grass) + f'<rect x="0" y="50" width="{W}" height="70" fill="{t.road}"/>'
    o += "".join(f'<line x1="0" y1="{y}" x2="{W}" y2="{y}" stroke="{metal(t)}" stroke-width="3"/>' for y in (74, 96))
    return o + tram(160, 85) + cap(t, "трамвай рухається коліями", AMBER, 156, 146)


def p_udoskon(t):
    o = bg(t) + f'<rect x="0" y="74" width="{W}" height="18" fill="#3B3E45"/><rect x="0" y="92" width="{W}" height="18" fill="#7D7466"/><rect x="0" y="110" width="{W}" height="30" fill="#A99B84"/>'
    o += "".join(f'<circle cx="{x}" cy="{y}" r="3" fill="#6A604F"/>' for x in range(10, 312, 22) for y in (100, 120, 132))
    return o + label(t, 156, 54, "асфальтобетон", t.card, t.ink) + cap(t, "основа зі щебеню", AMBER, 156, 156, 9)


def p_ohliad(t):
    o = bg(t) + f'<path d="M30 140 L60 40 L270 40 L290 140" fill="{t.road}" opacity=".5"/>' + f'<path d="M110 100 L60 30 L250 30 L200 100 Z" fill="{GREEN}" opacity=".25"/>'
    o += steering(t, 156, 128, 26) + f'<rect x="56" y="24" width="200" height="8" rx="4" fill="{t.ink2}"/>'
    return o + cap(t, "що видно з місця водія", GREEN, 156, 60, 9)


def p_avtodoroga(t):
    o = road(t, 50, 120, walks=True) + f'<rect x="0" y="0" width="{W}" height="30" fill="{t.grass}"/>'
    o += f'<rect x="260" y="10" width="4" height="40" fill="{t.ink2}"/><rect x="246" y="6" width="32" height="24" rx="3" fill="#2F6FD0"/>'
    o += car(80, 102) + car(200, 68, 180, GREEN) + ped(40, 36)
    return o + cap(t, "для руху ТЗ і пішоходів", BLUE, 156, 152)


def p_kontein(t):
    o = side_scene(t) + f'<rect x="20" y="64" width="190" height="48" rx="3" fill="{HI}"/>' + "".join(f'<line x1="{x}" y1="68" x2="{x}" y2="108" stroke="#00000033" stroke-width="2"/>' for x in range(30, 210, 12))
    o += f'<rect x="20" y="112" width="200" height="6" fill="{t.ink}"/><path d="M226 118 L226 70 Q226 62 236 62 L262 62 Q272 62 276 74 L284 94 L284 118 Z" fill="{t.body}"/>' + wheel(t, 50) + wheel(t, 80) + wheel(t, 256)
    return o + cap(t, "контейнер", HI, 116, 40)


def p_silhosp(t):
    o = side_scene(t) + f'<circle cx="110" cy="104" r="30" fill="{t.ink}"/><circle cx="110" cy="104" r="13" fill="{AMBER}"/><circle cx="220" cy="118" r="16" fill="{t.ink}"/><circle cx="220" cy="118" r="7" fill="{AMBER}"/>'
    o += f'<path d="M100 70 L100 36 L150 36 L156 70 Z" fill="none" stroke="{t.ink}" stroke-width="4"/><path d="M90 72 L240 72 L244 100 L150 100 Z" fill="{GREEN}"/><rect x="200" y="60" width="6" height="14" fill="{t.ink}"/>'
    return o + cap(t, "трактор", GREEN, 236, 30)


def p_rozmiry(t):
    o = side_scene(t) + f'<rect x="40" y="40" width="180" height="76" rx="4" fill="{grey(t)}"/><path d="M226 118 L226 60 Q226 52 236 52 L262 52 Q272 52 276 64 L284 92 L284 118 Z" fill="{HI}"/>' + wheel(t, 70) + wheel(t, 100) + wheel(t, 256)
    o += dim(40, 152, 284, 152, AMBER) + dim(296, 40, 296, 134, AMBER)
    return o + cap(t, "висота", AMBER, 270, 24, 9) + cap(t, "довжина", AMBER, 162, 140, 9)


def p_nepodil(t):
    o = side_scene(t) + f'<rect x="20" y="104" width="230" height="10" fill="{t.ink2}"/>' + wheel(t, 50) + wheel(t, 76) + wheel(t, 102)
    o += f'<path d="M30 104 L30 70 L120 52 L230 70 L230 104 Z" fill="{HI}"/><circle cx="130" cy="78" r="10" fill="#FFFFFF" opacity=".5"/>'
    o += f'<path d="M256 116 L256 74 Q256 66 266 66 L286 66 Q296 66 298 78 L302 116 Z" fill="{t.body}"/>' + wheel(t, 280)
    return o + cap(t, "не ділиться на частини", HI, 140, 28)


def p_dity(t):
    o = side_scene(t) + bus(t, 40, 230, 74, "#F2C230")
    o += f'<rect x="56" y="80" width="30" height="30" fill="#FFFFFF" stroke="{RED}" stroke-width="3"/><g transform="translate(71,96) scale(.45)">{person(t, -6, 20, "#1B1B1B")}{person(t, 8, 22, "#1B1B1B", .8)}</g>'
    return o + cap(t, "10 і більше дітей з керівником", BLUE, 156, 24, 9)


# ---------- other ПДР notions ----------
def p_navch(t):
    o = side_scene(t) + side_car(t)
    o += f'<polygon points="156,40 180,82 132,82" fill="#FFFFFF" stroke="{RED}" stroke-width="5" stroke-linejoin="round"/><text x="156" y="76" text-anchor="middle" font-size="22" font-weight="800" fill="#1B1B1B">У</text>'
    return o + cap(t, "навчальна їзда — зі спеціалістом", BLUE, 156, 18, 9)


def p_huzh(t):
    o = side_scene(t) + f'<path d="M60 100 L170 100 L170 80 L60 80 Z" fill="#A8794E"/><circle cx="84" cy="112" r="20" fill="none" stroke="{t.ink}" stroke-width="4"/><circle cx="150" cy="114" r="18" fill="none" stroke="{t.ink}" stroke-width="4"/>'
    o += f'<path d="M170 92 L206 92" stroke="{t.ink}" stroke-width="3"/><path d="M204 80 Q 232 66 262 80 L262 104 L212 104 Z" fill="#8A5A3B"/><path d="M256 80 L274 52 L284 58 L272 84" fill="#8A5A3B"/>'
    o += "".join(f'<rect x="{x}" y="104" width="5" height="30" fill="#8A5A3B"/>' for x in (216, 228, 246, 256))
    o += f'<rect x="56" y="84" width="6" height="10" rx="2" fill="{RED}"/><rect x="198" y="84" width="6" height="10" rx="2" fill="#FFFFFF" stroke="{t.ink2}"/>'
    return o + cap(t, "світлоповертачі: спереду білий, ззаду червоний", AMBER, 156, 22, 8)


def p_perevez(t):
    o = side_scene(t) + bus(t)
    o += "".join(f'<circle cx="{x+15}" cy="60" r="6" fill="{BLUE if t.dark else "#2E4A86"}"/>' for x in range(52, 230, 38))
    return o + cap(t, "кожному пасажиру — місце для сидіння", BLUE, 156, 22, 9)


# ---------- body ----------
def p_koliia(t):
    o = bg(t) + f'<rect x="0" y="134" width="{W}" height="36" fill="{t.ground}" opacity=".35"/>'
    o += f'<path d="M86 124 L86 70 Q90 46 116 42 L196 42 Q222 46 226 70 L226 124 Z" fill="{t.body}" opacity=".5"/><rect x="74" y="104" width="26" height="32" rx="6" fill="{t.ink}"/><rect x="212" y="104" width="26" height="32" rx="6" fill="{t.ink}"/>'
    o += f'<line x1="87" y1="96" x2="87" y2="150" stroke="{AMBER}" stroke-dasharray="3 3"/><line x1="225" y1="96" x2="225" y2="150" stroke="{AMBER}" stroke-dasharray="3 3"/>' + dim(87, 150, 225, 150, AMBER)
    return o + cap(t, "колія", AMBER, 156, 24)


def p_nesuch(t):
    o = side_scene(t) + side_car(t, "sedan", grey(t))
    o += f'<path d="M70 116 L70 96 L104 92 L132 68 L214 70 L234 90 L256 96 L256 116 Z" fill="none" stroke="{HI}" stroke-width="5" stroke-linejoin="round"/><path d="M140 68 L140 116 M184 66 L184 116" stroke="{HI}" stroke-width="4"/>'
    return o + cap(t, "кузов сам несе навантаження")


def p_rama(t):
    o = side_scene(t) + side_car(t, "pickup", "#5A6E9A" if t.dark else "#C3CEE6")
    o += f'<rect x="44" y="110" width="218" height="10" rx="3" fill="{HI}"/>'
    return o + cap(t, "рама")


def p_lonzh(t):
    o = bg(t) + f'<path d="M60 56 L252 56 M60 114 L252 114" stroke="{HI}" stroke-width="10" stroke-linecap="round"/>'
    o += "".join(f'<line x1="{x}" y1="56" x2="{x}" y2="114" stroke="{grey(t)}" stroke-width="7"/>' for x in (80, 156, 232))
    return o + cap(t, "лонжерони", HI, 156, 30) + cap(t, "поперечини", grey(t) if not t.dark else "#6E727B", 156, 146)


def p_poperech(t):
    o = bg(t) + f'<path d="M60 56 L252 56 M60 114 L252 114" stroke="{grey(t)}" stroke-width="10" stroke-linecap="round"/>'
    o += "".join(f'<line x1="{x}" y1="56" x2="{x}" y2="114" stroke="{HI}" stroke-width="8"/>' for x in (80, 156, 232))
    return o + cap(t, "поперечини", HI, 156, 146)


def p_pidramnyk(t):
    o = side_scene(t) + side_car(t, "sedan", "#5A6E9A" if t.dark else "#C3CEE6") + f'<rect x="196" y="112" width="54" height="8" rx="3" fill="{HI}"/>'
    return o + cap(t, "підрамник під мотором")


def p_porih(t):
    return side_hi(t, f'<rect x="108" y="112" width="98" height="8" rx="3" fill="{HI}"/>', "поріг")


def p_stiiky(t):
    o = f'<path d="M210 70 L230 90 L224 92 L204 72 Z" fill="{HI}"/><rect x="138" y="62" width="6" height="34" fill="{HI}"/><path d="M104 92 L132 68 L136 70 L110 94 Z" fill="{HI}"/>'
    o += label(t, 224, 54, "A", HI, "#2B2416", 9) + label(t, 141, 50, "B", HI, "#2B2416", 9) + label(t, 108, 66, "C", HI, "#2B2416", 9)
    return side_hi(t, o, "стійки кузова")


def p_aero(t):
    o = side_scene(t) + side_car(t, "fast")
    o += "".join(arrow(f"M10 {y} Q 60 {y} {90} {y-6+(y-90)/4}", BLUE, False, 2) for y in (60, 76, 92))
    o += "".join(f'<path d="M262 {y} q 12 -6 24 0 t 24 0" stroke="{BLUE}" stroke-width="2" fill="none" opacity=".6"/>' for y in (84, 100))
    return o + cap(t, "опір повітря", BLUE, 156, 22)


def p_prytysk(t):
    o = side_scene(t) + side_car(t, "coupe") + f'<path d="M50 86 L80 86 L80 92 L50 92 Z" fill="{t.ink}"/><rect x="62" y="92" width="4" height="8" fill="{t.ink}"/>'
    o += "".join(arrow(f"M{x} 40 L{x} 66", GREEN, False, 2.5) for x in (100, 156, 210))
    return o + cap(t, "притискна сила", GREEN, 156, 22)


def p_kabr(t):
    o = side_scene(t) + f'<path d="M56 108 Q56 96 70 94 L234 90 Q256 94 258 106 L258 118 L56 118 Z" fill="{t.body}"/><path d="M196 92 L184 70 L188 68 L202 90 Z" fill="{t.ink2}"/>'
    o += f'<path d="M64 92 Q70 82 86 82 L110 82 Q118 82 118 92 Z" fill="{t.ink}" opacity=".7"/>' + seated(t, 160, 92, "#2E4A86") + wheel(t, 92, 120, 15) + wheel(t, 222, 120, 15)
    return o + cap(t, "кабріолет: дах складається", HI)


def p_body2(kind, name, ov=""):
    def f(t):
        return side_scene(t) + side_car(t, kind) + ov + cap(t, name, BLUE)
    return f


def p_roadster(t):
    o = side_scene(t) + f'<path d="M60 108 Q60 98 76 96 L168 94 L176 80 L182 80 L190 92 L236 92 Q256 96 258 108 L258 118 L60 118 Z" fill="{RED}"/>' + seated(t, 150, 94, "#2E4A86") + wheel(t, 92, 120, 15) + wheel(t, 222, 120, 15)
    return o + cap(t, "родстер: два місця, без даху", RED)


def p_limuz(t):
    o = side_scene(t) + f'<path d="M20 108 Q20 96 34 94 L68 92 L92 68 Q100 62 116 62 L230 62 Q240 62 248 70 L266 90 Q290 94 292 106 L292 118 L20 118 Z" fill="#2B2D33"/>'
    o += "".join(f'<rect x="{x}" y="68" width="34" height="20" rx="3" fill="#FFFFFF" opacity=".4"/>' for x in (104, 146, 188, 226)) + wheel(t, 60, 120, 15) + wheel(t, 252, 120, 15)
    return o + cap(t, "лімузин: подовжена база", BLUE)


def p_refr(t):
    o = side_scene(t) + truck(t, 40, ORANGE, "#EEF4FB" if not t.dark else "#9AA6B8")
    o += f'<g transform="translate(116,88)"><path d="M0 -16 L0 16 M-14 -8 L14 8 M-14 8 L14 -8" stroke="{BLUE}" stroke-width="3.5" stroke-linecap="round"/></g><rect x="40" y="50" width="22" height="10" rx="2" fill="{t.ink2}"/>'
    return o + cap(t, "фургон-холодильник", BLUE, 156, 30)


def p_amfib(t):
    o = water(t)
    o += f'<path d="M70 96 L240 96 Q 252 102 246 120 L90 120 Q 72 112 70 96 Z" fill="{GREEN}"/><path d="M120 96 L134 74 L196 74 L210 96 Z" fill="{GREEN}"/><path d="M140 78 L192 78 L200 92 L132 92 Z" fill="#FFFFFF" opacity=".5"/>'
    o += wheel(t, 112, 118, 13) + wheel(t, 216, 118, 13)
    return o + cap(t, "їде суходолом і пливе", GREEN)


def p_bamper(t):
    return side_hi(t, f'<path d="M244 98 Q258 100 260 110 L260 118 L240 118 Z" fill="{HI}"/><path d="M56 104 L64 104 L64 118 L54 118 Z" fill="{HI}"/>', "бампери")


def p_kenhur(t):
    return side_hi(t, f'<path d="M262 76 L262 118 M258 80 L274 80 L274 116 M262 96 L274 96" stroke="{HI}" stroke-width="5" fill="none"/>', "кенгурятник", "suv")


def p_spoiler(t):
    return side_hi(t, f'<path d="M70 58 L104 60 L102 66 L72 64 Z" fill="{HI}"/>', "спойлер", "hatch")


def p_molding(t):
    return side_hi(t, f'<rect x="72" y="100" width="180" height="4" rx="2" fill="{HI}"/>', "молдинг")


def p_pidkryl(t):
    return side_hi(t, f'<path d="M202 120 A20 20 0 0 1 242 120" stroke="{HI}" stroke-width="6" fill="none"/><path d="M72 120 A20 20 0 0 1 112 120" stroke="{HI}" stroke-width="6" fill="none"/>', "підкрилки")


def p_deflek(t):
    return side_hi(t, f'<path d="M150 66 L196 66 Q204 66 210 72" stroke="{HI}" stroke-width="5" fill="none"/>', "дефлектор вікна")


def p_reiling(t):
    return side_hi(t, f'<path d="M66 58 L192 58 M76 58 L76 64 M180 58 L180 64" stroke="{HI}" stroke-width="5" fill="none" stroke-linecap="round"/>', "рейлінги", "wagon")


def p_farkop(t):
    return side_hi(t, f'<path d="M58 114 L36 114 L36 104" stroke="{HI}" stroke-width="5" fill="none"/><circle cx="36" cy="100" r="6" fill="{HI}"/>', "фаркоп")


def p_liuk(t):
    return side_hi(t, f'<rect x="150" y="56" width="40" height="7" rx="2" fill="{HI}"/><path d="M150 56 L190 50" stroke="{HI}" stroke-width="3"/>', "люк у даху")


def p_torpedo(t):
    o = bg(t) + f'<path d="M0 90 Q 156 54 312 90 L312 170 L0 170 Z" fill="{HI}" opacity=".85"/><path d="M0 90 Q 156 54 312 90" stroke="{t.ink}" stroke-width="3" fill="none"/>'
    o += steering(t, 92, 110, 30) + f'<rect x="170" y="84" width="60" height="34" rx="6" fill="#15161A"/><rect x="246" y="100" width="44" height="22" rx="4" fill="{t.ink}" opacity=".4"/>'
    return o + cap(t, "торпедо — передня панель", HI, 156, 30, 9)


def p_bardach(t):
    o = bg(t) + f'<path d="M0 90 Q 156 54 312 90 L312 170 L0 170 Z" fill="{grey(t)}"/>' + steering(t, 92, 110, 30)
    o += f'<rect x="210" y="104" width="80" height="34" rx="6" fill="{HI}"/><rect x="244" y="112" width="12" height="4" rx="2" fill="#FFFFFF"/>'
    return o + cap(t, "бардачок", HI, 250, 152)


def p_bagazh(t):
    return side_hi(t, f'<path d="M58 96 L104 92 L104 116 L58 116 Z" fill="{HI}" opacity=".85"/>', "багажник")


def p_tonuv(t):
    o = side_scene(t) + side_car(t) + f'<path d="M140 68 L196 68 Q204 68 210 74 L226 90 L134 90 Z" fill="#1B1D22" opacity=".75"/>'
    return o + cap(t, "тоноване скло")


def p_kuzov(t):
    o = side_scene(t) + side_car(t, "sedan", HI)
    return o + wheel(t, 92, 120, 15) + wheel(t, 222, 120, 15) + cap(t, "кузов", HI)


def p_dnyshche(t):
    return side_hi(t, f'<rect x="60" y="116" width="196" height="5" fill="{HI}"/>', "днище")


def p_vin(t):
    o = bg(t) + f'<rect x="40" y="54" width="232" height="62" rx="8" fill="{metal(t)}"/><text x="156" y="92" text-anchor="middle" font-size="16" font-weight="800" letter-spacing="1" font-family="monospace" fill="#1B1B1B">1ABCD23EFGH456789</text>'
    return o + cap(t, "VIN: 17 символів", BLUE, 156, 140)


def p_nomer(t):
    o = bg(t) + f'<rect x="40" y="56" width="232" height="56" rx="6" fill="#FFFFFF" stroke="#1B1B1B" stroke-width="3"/><rect x="43" y="59" width="30" height="50" fill="#2F5CC0"/><rect x="50" y="66" width="16" height="10" fill="#2F5CC0"/>'
    o += f'<rect x="50" y="66" width="16" height="5" fill="#2F6FD0"/><rect x="50" y="71" width="16" height="5" fill="#F2C230"/><text x="58" y="100" text-anchor="middle" font-size="12" font-weight="800" fill="#FFFFFF">UA</text>'
    o += f'<text x="172" y="96" text-anchor="middle" font-size="30" font-weight="800" font-family="monospace" fill="#1B1B1B">АА 0000 АА</text>'
    return o + cap(t, "номерний знак", BLUE, 156, 140)


PICS = {
    "vodii": ("Водій", p_vodii),
    "pasazhyr": ("Пасажир", p_pasazhyr),
    "pishokhid": ("Пішохід", p_pishokhid),
    "velosypedyst": ("Велосипедист", p_velosypedyst),
    "reguliuv": ("Регулювальник", p_reguliuv),
    "zhytlova": ("Житлова зона", p_zhytlova),
    "naselenyi": ("Населений пункт", p_naselenyi),
    "hazon": ("Газон", p_hazon),
    "dor_roboty": ("Дорожні роботи", p_dor_roboty),
    "manevr": ("Маневрування", p_manevr),
    "mtz": ("Механічний транспортний засіб", p_mtz),
    "dtp": ("Дорожньо-транспортна пригода", p_dtp),
    "nebezpeka": ("Небезпека для руху", p_nebezpeka),
    "dus": ("Дитяча утримуюча система", p_dus),
    "krislo": ("Крісло колісне", p_krislo),
    "reikovyi": ("Рейковий транспортний засіб", p_reikovyi),
    "udoskon": ("Удосконалене покриття", p_udoskon),
    "ohliad": ("Оглядовість", p_ohliad),
    "avtodoroga": ("Автомобільна дорога", p_avtodoroga),
    "kontein": ("Контейнеровоз", p_kontein),
    "silhosp": ("Сільськогосподарська техніка", p_silhosp),
    "rozmiry": ("Дозволені максимальні розміри", p_rozmiry),
    "nepodil": ("Неподільний вантаж", p_nepodil),
    "dity": ("Перевезення організованих груп дітей", p_dity),
    "navch": ("Навчальна їзда", p_navch),
    "huzh": ("Гужовий віз", p_huzh),
    "perevez": ("Перевезення пасажирів", p_perevez),
    "koliia": ("Колія", p_koliia),
    "nesuch": ("Несучий кузов", p_nesuch),
    "rama": ("Рама", p_rama),
    "lonzh": ("Лонжерон", p_lonzh),
    "poperech": ("Поперечина", p_poperech),
    "pidramnyk": ("Підрамник", p_pidramnyk),
    "porih": ("Поріг", p_porih),
    "stiiky": ("Стійки кузова", p_stiiky),
    "aero": ("Аеродинамічний опір", p_aero),
    "prytysk": ("Притискна сила", p_prytysk),
    "kabr": ("Кабріолет", p_kabr),
    "krosover": ("Кросовер", p_body2("hatch", "кросовер: високий кліренс")),
    "suv": ("SUV", p_body2("suv", "SUV")),
    "hardtop": ("Хардтоп", p_body2("coupe", "хардтоп: без стійки B")),
    "roadster": ("Родстер", p_roadster),
    "limuz": ("Лімузин", p_limuz),
    "refr": ("Рефрижератор", p_refr),
    "amfib": ("Амфібія", p_amfib),
    "bamper": ("Бампер", p_bamper),
    "kenhur": ("Кенгурятник", p_kenhur),
    "spoiler": ("Спойлер", p_spoiler),
    "molding": ("Молдинг", p_molding),
    "pidkryl": ("Підкрилок", p_pidkryl),
    "deflek": ("Дефлектор", p_deflek),
    "reiling": ("Рейлінги", p_reiling),
    "farkop": ("Фаркоп", p_farkop),
    "liuk": ("Люк", p_liuk),
    "torpedo": ("Торпедо", p_torpedo),
    "bardach": ("Бардачок", p_bardach),
    "bagazh": ("Багажник", p_bagazh),
    "tonuv": ("Тонування скла", p_tonuv),
    "kuzov": ("Кузов", p_kuzov),
    "dnyshche": ("Днище", p_dnyshche),
    "vin": ("VIN-код", p_vin),
    "nomer": ("Номерний знак", p_nomer),
}
