"""Wave 4 (2026-12-14): electric cars, specs and service, motorcycle, small craft. Own drawings."""
from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, dash, lamp_icon, side_hi, chassis, engine_box, water, boat, moto, person, seated, steering, beam

EV = "#4DB384"


def battery_pack(t, x=80, y=110, w=150, h=18, level=1.0):
    o = f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="4" fill="{t.ink2}"/>'
    return o + f'<rect x="{x+2}" y="{y+2}" width="{(w-4)*level}" height="{h-4}" rx="3" fill="{EV}"/>'


def ev_side(t, extra="", name=None, col=None):
    o = side_scene(t) + side_car(t, "hatch", col or ("#5A6E9A" if t.dark else "#C3CEE6")) + extra
    return o + (cap(t, name, EV) if name else "")


def p_ev(t):
    return ev_side(t, battery_pack(t, 96, 106, 120, 10) + f'<rect x="206" y="94" width="22" height="12" rx="3" fill="{EV}"/>', "батарея й електромотор")


def p_hybrid(t):
    return ev_side(t, battery_pack(t, 96, 106, 70, 10) + engine_box(t, 226, 100, 36, 18, HI), "двигун + електромотор")


def p_phev(t):
    o = ev_side(t, battery_pack(t, 96, 106, 90, 10) + engine_box(t, 226, 100, 36, 18, HI))
    o += f'<path d="M58 96 Q 30 96 30 130 L30 150" stroke="{t.ink}" stroke-width="4" fill="none"/><rect x="22" y="146" width="18" height="12" rx="3" fill="{EV}"/>'
    return o + cap(t, "заряджається від розетки", EV)


def p_mhev(t):
    return ev_side(t, engine_box(t, 226, 100, 36, 18, HI) + f'<rect x="196" y="96" width="12" height="12" rx="3" fill="{EV}"/>', "48 В стартер-генератор")


def batt_icon(t, level, col=None):
    col = col or EV
    o = f'<rect x="96" y="52" width="110" height="60" rx="10" fill="none" stroke="{t.ink}" stroke-width="5"/><rect x="206" y="70" width="10" height="24" rx="3" fill="{t.ink}"/>'
    return o + f'<rect x="104" y="60" width="{94*level}" height="44" rx="5" fill="{col}"/>'


def p_soc(t):
    return bg(t) + batt_icon(t, .8) + f'<text x="156" y="90" text-anchor="middle" font-size="18" font-weight="800" fill="#FFFFFF">80%</text>' + cap(t, "рівень заряду", EV, 156, 146)


def p_soh(t):
    return bg(t) + batt_icon(t, .92, BLUE) + f'<text x="156" y="90" text-anchor="middle" font-size="16" font-weight="800" fill="#FFFFFF">SOH 92%</text>' + cap(t, "стан батареї", BLUE, 156, 146)


def p_tiagova(t):
    o = bg(t) + "".join(f'<rect x="{60+i*40}" y="{56+j*36}" width="34" height="30" rx="4" fill="{EV}"/>' for i in range(5) for j in range(2))
    return o + f'<rect x="54" y="50" width="206" height="78" rx="8" fill="none" stroke="{t.ink}" stroke-width="3"/>' + cap(t, "модулі тягової батареї", EV, 156, 150, 9)


def p_kvtgod(t):
    return bg(t) + batt_icon(t, 1) + f'<text x="156" y="90" text-anchor="middle" font-size="18" font-weight="800" fill="#FFFFFF">60 кВт·год</text>' + cap(t, "ємність батареї", EV, 156, 146, 9)


def p_zapas(t):
    o = road(t, 60, 120) + car(50, 90) + dim(74, 48, 290, 48, EV)
    return o + label(t, 182, 30, "≈ 400 км", EV, "#FFFFFF", 10) + cap(t, "запас ходу", EV, 156, 150, 9)


def p_rekup(t):
    o = ev_side(t, battery_pack(t, 96, 106, 120, 10)) + arrow("M222 120 Q 200 140 170 118", EV, True, 2.5) + f'<path d="M250 40 L238 60 L248 60 L236 80" stroke="{EV}" stroke-width="4" fill="none" stroke-linejoin="round"/>'
    return o + cap(t, "гальмування заряджає батарею", EV, 140, 22, 9)


def p_invertor(t):
    o = bg(t) + f'<rect x="120" y="50" width="72" height="64" rx="8" fill="{HI}"/>' + f'<text x="60" y="88" text-anchor="middle" font-size="18" font-weight="800" fill="{t.ink}">=</text><path d="M232 84 q 10 -16 20 0 t 20 0" stroke="{t.ink}" stroke-width="3" fill="none"/>'
    return o + arrow("M80 82 L114 82", EV, False, 2.5) + arrow("M198 82 L226 82", EV, False, 2.5) + cap(t, "інвертор: постійний → змінний", HI, 156, 146, 9)


def p_bms(t):
    o = bg(t) + "".join(f'<rect x="{60+i*40}" y="80" width="34" height="40" rx="4" fill="{EV}"/>' for i in range(5)) + f'<rect x="116" y="28" width="80" height="30" rx="6" fill="{HI}"/>'
    o += "".join(f'<path d="M156 58 L{77+i*40} 80" stroke="{t.ink2}" stroke-width="1.5"/>' for i in range(5))
    return o + label(t, 156, 43, "BMS", HI, "#2B2416", 11) + cap(t, "стежить за кожною коміркою", EV, 156, 148, 9)


def connector(t, kind):
    o = bg(t) + f'<circle cx="156" cy="80" r="56" fill="{t.ink}"/>'
    if kind == "t2":
        o += f'<path d="M110 60 L202 60 Q206 110 156 126 Q106 110 110 60 Z" fill="{t.sky}"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="7" fill="{t.ink2}"/>' for x, y in ((136, 76), (156, 76), (176, 76), (126, 96), (156, 96), (186, 96), (156, 112)))
    elif kind == "ccs":
        o += f'<path d="M116 40 L196 40 Q200 80 156 92 Q112 80 116 40 Z" fill="{t.sky}"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="5" fill="{t.ink2}"/>' for x, y in ((140, 52), (156, 52), (172, 52), (148, 68), (164, 68)))
        o += f'<rect x="124" y="98" width="64" height="30" rx="10" fill="{t.sky}"/><circle cx="140" cy="113" r="8" fill="{t.ink2}"/><circle cx="172" cy="113" r="8" fill="{t.ink2}"/>'
    else:
        o += f'<circle cx="156" cy="80" r="42" fill="{t.sky}"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{t.ink2}"/>' for x, y, r in ((136, 66, 10), (176, 66, 10), (156, 98, 5), (140, 96, 4), (172, 96, 4)))
    return o


def p_type2(t):
    return connector(t, "t2") + cap(t, "Type 2", EV, 156, 156)


def p_ccs2(t):
    return connector(t, "ccs") + cap(t, "CCS2", EV, 156, 156)


def p_chademo(t):
    return connector(t, "chademo") + cap(t, "CHAdeMO", EV, 156, 156)


def p_acdc(t):
    o = bg(t) + f'<rect x="40" y="40" width="80" height="90" rx="10" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><rect x="186" y="24" width="90" height="116" rx="10" fill="{EV}"/>'
    o += f'<text x="80" y="92" text-anchor="middle" font-size="22" font-weight="800" fill="{t.ink}">AC</text><text x="231" y="92" text-anchor="middle" font-size="22" font-weight="800" fill="#FFFFFF">DC</text>'
    return o + label(t, 80, 150, "повільно", t.card, t.ink, 9) + label(t, 231, 156, "швидко", EV, "#FFFFFF", 9)


def p_obc(t):
    return ev_side(t, battery_pack(t, 96, 106, 120, 10) + f'<rect x="70" y="92" width="24" height="16" rx="3" fill="{HI}"/>', "бортовий зарядний пристрій")


def p_hv(t):
    return ev_side(t, battery_pack(t, 96, 106, 120, 10) + f'<path d="M216 111 L230 104 L230 96" stroke="{HI}" stroke-width="5" fill="none"/>', "помаранчеві високовольтні кабелі")


def p_teplonasos(t):
    o = bg(t) + f'<rect x="110" y="50" width="92" height="64" rx="10" fill="{HI}"/>' + arrow("M30 82 L104 82", BLUE, True, 3) + arrow("M208 82 L282 82", RED, True, 3)
    return o + label(t, 64, 64, "холод зовні", BLUE, "#FFFFFF", 8) + label(t, 246, 64, "тепло в салон", RED, "#FFFFFF", 8) + cap(t, "тепловий насос", HI, 156, 146, 9)


def p_avas(t):
    o = road(t, 40, 130, walks=True) + car(110, 108) + "".join(f'<path d="M{140+i*12} {96-i*4} q 8 12 0 24" stroke="{EV}" stroke-width="3" fill="none"/>' for i in range(3)) + ped(220, 140)
    return o + cap(t, "звук для пішоходів", EV, 156, 22, 9)


def p_ready(t):
    return dash(t, lamp=lamp_icon("ready", EV), name="авто готове до руху")


# ---------- specs & service ----------
def p_sporiad(t):
    o = side_scene(t) + side_car(t) + f'<rect x="136" y="134" width="40" height="8" fill="{t.ink2}"/>' + label(t, 156, 152, "1 350 кг", AMBER, "#2B2416", 10)
    return o + cap(t, "маса з пальним, без пасажирів", AMBER, 156, 22, 9)


def p_vantazh(t):
    o = side_scene(t) + side_car(t, "pickup") + "".join(f'<rect x="{x}" y="72" width="22" height="20" rx="2" fill="#B8915E"/>' for x in (56, 82, 108))
    return o + cap(t, "вантажопідйомність", AMBER, 156, 22)


def p_rozhin(t):
    return dash(t, "speedo", name="0–100 км/год за секунди")


def p_maxshv(t):
    return dash(t, "speedo", name="максимальна швидкість")


def p_vytrata(t):
    o = bg(t) + f'<rect x="120" y="40" width="72" height="96" rx="8" fill="{HI}"/><rect x="132" y="52" width="48" height="26" rx="3" fill="#FFFFFF" opacity=".8"/><path d="M192 60 Q 220 60 220 90 L220 120" stroke="{t.ink}" stroke-width="4" fill="none"/>'
    return o + label(t, 156, 66, "л/100 км", t.card, t.ink, 8) + cap(t, "витрата пального", HI, 156, 156, 9)


def p_rampa_kut(t):
    o = bg(t) + f'<path d="M0 140 L156 96 L312 140 L312 170 L0 170 Z" fill="{t.ground}" opacity=".5"/>' + f'<g transform="translate(0,-4)">{side_car(t, "suv", wy=118)}</g>'
    return o + f'<path d="M92 118 L156 102 L222 118" stroke="{RED}" stroke-width="2.5" fill="none"/>' + cap(t, "кут рампи", RED, 156, 22)


def p_artik(t):
    o = bg(t) + f'<rect x="0" y="140" width="{W}" height="30" fill="{t.ground}" opacity=".35"/><path d="M40 140 Q 100 80 150 140" fill="{t.ground}"/>'
    o += f'<g transform="rotate(-6 156 100)">{side_car(t, "suv", wy=114)}</g>'
    return o + cap(t, "колеса тримають контакт на нерівностях", HI, 156, 22, 8)


def p_pidiom(t):
    o = bg(t) + f'<path d="M0 170 L312 60 L312 170 Z" fill="{t.ground}" opacity=".5"/>' + f'<g transform="rotate(-19 156 120) translate(0,0)">{side_car(t, "suv", wy=118)}</g>'
    return o + cap(t, "авто не котиться назад", GREEN, 100, 22, 9)


def p_spusk(t):
    o = bg(t) + f'<path d="M0 60 L312 170 L0 170 Z" fill="{t.ground}" opacity=".5"/>' + f'<g transform="rotate(19 156 120)">{side_car(t, "suv", wy=118)}</g>'
    return o + cap(t, "тримає малу швидкість на спуску", GREEN, 200, 22, 9)


def p_brid(t):
    o = side_scene(t) + side_car(t, "suv", wy=118) + f'<rect x="0" y="96" width="{W}" height="38" fill="{BLUE}" opacity=".45"/>'
    return o + dim(286, 96, 286, 134, AMBER) + cap(t, "глибина броду", AMBER, 156, 22)


def p_pon_per(t):
    o = bg(t) + f'<rect x="116" y="40" width="80" height="80" rx="14" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><text x="156" y="90" text-anchor="middle" font-size="22" font-weight="800" fill="{HI}">4L</text>'
    return o + cap(t, "понижена передача", HI, 156, 150, 9)


def p_to(t):
    o = bg(t) + f'<path d="M110 120 L180 50" stroke="{t.ink2}" stroke-width="14" stroke-linecap="round"/><circle cx="186" cy="44" r="20" fill="{t.ink2}"/><circle cx="194" cy="36" r="9" fill="{t.sky}"/>'
    o += f'<rect x="196" y="96" width="70" height="50" rx="6" fill="{t.card}" stroke="{t.ink2}"/><path d="M206 110 L216 120 L232 104 M206 130 L256 130" stroke="{GREEN}" stroke-width="3" fill="none"/>'
    return o + cap(t, "планове обслуговування", HI, 110, 150, 9)


def p_viazk(t):
    o = bg(t) + f'<path d="M120 56 L176 56 L200 80 L200 144 L120 144 Z" fill="{AMBER}"/><rect x="168" y="36" width="18" height="20" rx="3" fill="{t.ink}"/>'
    o += f'<text x="160" y="110" text-anchor="middle" font-size="15" font-weight="800" fill="#2B2416"><tspan fill="{BLUE}">5W</tspan>-<tspan fill="{RED}">30</tspan></text>'
    return o + label(t, 60, 70, "зима", BLUE, "#FFFFFF", 9) + label(t, 256, 70, "спека", RED, "#FFFFFF", 9) + cap(t, "в'язкість оливи", AMBER, 156, 22)


def p_tovshch(t):
    o = side_scene(t) + side_car(t) + f'<rect x="150" y="70" width="26" height="40" rx="6" fill="{t.ink}"/><rect x="154" y="76" width="18" height="12" fill="{GREEN}"/><rect x="160" y="110" width="6" height="6" fill="{t.ink}"/>'
    return o + cap(t, "товщина фарби в мікронах", GREEN, 156, 22, 9)


def p_domkrat(t):
    o = side_scene(t) + f'<g transform="translate(0,-12)">{side_car(t)}</g>' + f'<path d="M120 134 L140 112 L160 134 M120 110 L160 110 M140 112 L140 106" stroke="{HI}" stroke-width="5" fill="none"/>'
    return o + cap(t, "домкрат", HI, 156, 22)


def p_dynamo(t):
    o = bg(t) + f'<rect x="40" y="76" width="200" height="16" rx="6" fill="{t.ink2}"/><circle cx="250" cy="84" r="20" fill="{HI}"/><rect x="100" y="70" width="40" height="28" rx="4" fill="{t.card}" stroke="{t.ink2}"/>'
    return o + label(t, 120, 84, "Нм", t.card, t.ink, 9) + cap(t, "затягує із заданим моментом", HI, 156, 140, 9)


def p_manometr(t):
    o = bg(t) + f'<circle cx="140" cy="80" r="44" fill="{t.card}" stroke="{t.ink2}" stroke-width="4"/><path d="M140 80 L168 60" stroke="{RED}" stroke-width="3"/><path d="M184 80 L250 80 L260 92" stroke="{t.ink}" stroke-width="6" fill="none"/>'
    return o + label(t, 140, 104, "2,2 бар", t.card, t.ink, 9) + cap(t, "манометр: тиск у шинах", BLUE, 156, 152, 9)


def p_areometr(t):
    o = bg(t) + f'<rect x="146" y="20" width="20" height="130" rx="10" fill="#B5D3F2" opacity=".7" stroke="{t.ink2}" stroke-width="2"/><rect x="150" y="80" width="12" height="60" rx="6" fill="{HI}"/>' + "".join(f'<line x1="166" y1="{y}" x2="174" y2="{y}" stroke="{t.ink2}" stroke-width="2"/>' for y in range(40, 140, 12))
    return o + cap(t, "густина електроліту чи антифризу", HI, 156, 160, 8)


def p_vulkan(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="58" fill="{t.ink}"/><circle cx="156" cy="84" r="30" fill="{metal(t)}"/><rect x="200" y="56" width="20" height="12" rx="3" fill="{HI}"/>'
    return o + cap(t, "ремонт шини", HI, 156, 160, 9)


def p_tdrive(t):
    o = road(t, 40, 130) + car(110, 108) + steering(t, 230, 60, 22)
    return o + cap(t, "пробна поїздка", BLUE, 156, 152, 9)


def p_khol_zap(t):
    o = bg(t) + engine_box(t, 140, 90, 100, 60) + f'<g transform="translate(250,50)" stroke="{BLUE}" stroke-width="3" stroke-linecap="round"><path d="M0 -16 L0 16 M-14 -8 L14 8 M-14 8 L14 -8"/></g>'
    return o + label(t, 250, 90, "−10 °C", BLUE, "#FFFFFF", 9) + cap(t, "пуск холодного двигуна", BLUE, 156, 150, 9)


def p_svidotstvo(t):
    o = bg(t) + f'<rect x="76" y="34" width="160" height="100" rx="8" fill="#DFE7D2" stroke="{t.ink2}"/><rect x="88" y="46" width="40" height="30" rx="3" fill="#2F6FD0" opacity=".6"/>'
    o += "".join(f'<line x1="140" y1="{y}" x2="224" y2="{y}" stroke="{t.ink2}" stroke-width="3"/>' for y in (52, 64, 76, 96, 108, 120))
    return o + cap(t, "техпаспорт", BLUE, 156, 154, 9)


def p_obkatka(t):
    return dash(t, "tacho", name="без високих обертів перші км")


# ---------- moto ----------
def p_shlem(t):
    o = bg(t) + f'<path d="M96 110 Q 96 40 160 40 Q 220 40 222 100 L222 120 L110 120 Z" fill="{HI}"/><path d="M150 70 L216 70 L216 100 L160 100 Q 150 90 150 70 Z" fill="#2B2D33" opacity=".8"/>'
    return o + cap(t, "мотошолом", HI, 156, 148)


def p_skuter(t):
    o = side_scene(t) + wheel(t, 96, 120, 14) + wheel(t, 214, 120, 14) + f'<path d="M86 112 L150 112 L170 110 L196 60 L212 58" stroke="{t.ink2}" stroke-width="5" fill="none"/><path d="M80 100 Q 84 80 120 82 L150 92 L150 112 L84 112 Z" fill="{BLUE}"/>'
    return o + cap(t, "платформа для ніг", BLUE, 156, 22, 9)


def p_lantsiug(t):
    return moto(t, "chain") + cap(t, "ланцюг", HI)


def p_vylka(t):
    return moto(t, "fork") + cap(t, "телескопічна вилка", HI)


def p_maiatnyk(t):
    return moto(t, "swingarm") + cap(t, "маятник", HI)


def p_kontrrul(t):
    o = road(t, 40, 130) + f'<g transform="translate(120,100) rotate(-14)"><rect x="-18" y="-4" width="36" height="8" rx="4" fill="{t.ink}"/><circle cx="0" cy="0" r="7" fill="{BLUE}"/></g>'
    o += arrow("M140 100 Q 200 96 240 60", GREEN, True, 2.5) + f'<path d="M126 82 l 12 -4" stroke="{HI}" stroke-width="4"/>'
    return o + cap(t, "кермо на мить у протилежний бік", HI, 156, 152, 9)


def p_ekip(t):
    o = bg(t) + person(t, 156, 150, "#2B2D33", 1.8) + f'<circle cx="156" cy="66" r="16" fill="{HI}"/><rect x="140" y="88" width="32" height="12" fill="{HI}" opacity=".7"/>'
    return o + cap(t, "шолом, куртка, рукавиці, взуття", HI, 156, 20, 9)


def p_kvadro(t):
    o = side_scene(t) + wheel(t, 96, 116, 20) + wheel(t, 216, 116, 20) + f'<path d="M76 96 L236 96 L230 80 L86 80 Z" fill="{GREEN}"/><path d="M200 80 L210 56 L226 54" stroke="{t.ink}" stroke-width="4" fill="none"/>'
    return o + cap(t, "квадроцикл: чотири колеса", GREEN, 156, 22, 9)


def p_kat(cat, name):
    def f(t):
        o = bg(t) + f'<rect x="66" y="30" width="180" height="110" rx="12" fill="#F4E3F0" stroke="{t.ink2}"/><text x="156" y="104" text-anchor="middle" font-size="56" font-weight="800" fill="#7A3D6E">{cat}</text>'
        return o + cap(t, name, BLUE, 156, 158, 9)
    return f


def p_koliaska(t):
    o = moto(t) + f'<path d="M206 96 Q 230 76 280 90 L290 112 L220 116 Z" fill="{HI}" opacity=".85"/>' + wheel(t, 262, 124, 10)
    return o + cap(t, "боковий причіп", HI)


def p_pidnizhky(t):
    return moto(t) + f'<rect x="114" y="112" width="20" height="5" rx="2" fill="{HI}"/>' + cap(t, "підніжки пасажира", HI)


def p_duhy(t):
    return moto(t) + f'<path d="M150 112 Q 140 136 176 136 Q 196 132 190 108" stroke="{HI}" stroke-width="5" fill="none"/>' + cap(t, "дуги безпеки", HI)


def p_dempfer(t):
    return moto(t) + f'<rect x="192" y="64" width="26" height="7" rx="3" fill="{HI}"/>' + cap(t, "рульовий демпфер", HI)


def p_stoika(t):
    return moto(t) + f'<path d="M140 110 L124 140" stroke="{HI}" stroke-width="5" stroke-linecap="round"/>' + cap(t, "підніжка-стійка", HI)


def p_pas_moto(t):
    return moto(t) + f'<g transform="translate(-10,0)">{seated(t, 130, 84, HI)}</g>{seated(t, 160, 84, BLUE)}' + cap(t, "пасажир позаду водія", HI)


def p_sekv(t):
    o = bg(t) + "".join(f'<text x="{60+i*40}" y="100" text-anchor="middle" font-size="22" font-weight="800" fill="{HI if i == 2 else t.ink2}">{n}</text>' for i, n in enumerate(["1", "N", "2", "3", "4", "5"]))
    return o + arrow("M60 120 L260 120", t.ink2, False, 2) + cap(t, "передачі лише по черзі", HI, 156, 40, 9)


# ---------- water ----------
def p_male(t):
    return water(t) + boat(t) + cap(t, "мале судно", BLUE)


def p_hidro(t):
    o = water(t) + f'<path d="M90 100 L230 96 Q 240 106 226 118 L100 118 Q 90 110 90 100 Z" fill="{HI}"/><path d="M150 96 L170 78 L182 78" stroke="{t.ink}" stroke-width="4" fill="none"/><rect x="120" y="88" width="34" height="10" rx="4" fill="{t.ink}"/>'
    return o + cap(t, "водний мотоцикл", HI)


def p_prohul(t):
    return water(t) + boat(t, 0, "#FFFFFF" if not t.dark else "#7A8190") + cap(t, "прогулянкове судно", BLUE)


def p_nis(t):
    o = water(t) + boat(t, hi="nose") + f'<path d="M60 92 L110 92 L110 124 L78 124 Q 64 112 60 92 Z" fill="{BLUE}" opacity=".7"/>'
    return o + label(t, 238, 60, "ніс", HI, "#2B2416", 10) + label(t, 84, 60, "корма", BLUE, "#FFFFFF", 10)


def p_bort(t):
    o = water(t) + f'<path d="M156 20 Q 206 60 196 140 L116 140 Q 106 60 156 20 Z" fill="#DDE3EE"/><path d="M156 20 Q 106 60 116 140" stroke="{RED}" stroke-width="7" fill="none"/><path d="M156 20 Q 206 60 196 140" stroke="{GREEN}" stroke-width="7" fill="none"/>'
    return o + label(t, 70, 80, "лівий", RED, "#FFFFFF", 10) + label(t, 244, 80, "правий", GREEN, "#FFFFFF", 10)


def p_tranets(t):
    return water(t) + boat(t, hi="transom") + cap(t, "транець", HI)


def p_motor(t):
    return water(t) + boat(t, hi="motor") + cap(t, "підвісний мотор", HI)


def p_hvynt(t):
    return water(t) + boat(t, hi="prop") + cap(t, "гребний гвинт", HI)


def p_cheka(t):
    o = water(t) + boat(t) + f'<path d="M120 80 Q 110 50 150 40" stroke="{RED}" stroke-width="3" fill="none"/>' + seated(t, 150, 92, BLUE)
    return o + cap(t, "шнур чеки на руці", RED, 240, 40, 9)


def p_zhylet(t):
    o = bg(t) + f'<path d="M110 40 L140 40 L156 70 L172 40 L202 40 L210 140 L102 140 Z" fill="{HI}"/><path d="M110 100 L202 100" stroke="#FFFFFF" stroke-width="5"/><path d="M156 70 L156 140" stroke="{t.ink}" stroke-width="2"/>'
    return o + cap(t, "рятувальний жилет", HI, 156, 158, 9)


def p_krug(t):
    o = water(t) + f'<circle cx="156" cy="84" r="50" fill="none" stroke="{HI}" stroke-width="22"/>' + "".join(f'<path d="M{156+50*__import__("math").cos(a)-8} {84+50*__import__("math").sin(a)} l 16 0" stroke="#FFFFFF" stroke-width="22" transform="rotate({__import__("math").degrees(a)+90} {156+50*__import__("math").cos(a)} {84+50*__import__("math").sin(a)})"/>' for a in (0, 1.57, 3.14, 4.71))
    return o + cap(t, "рятувальний круг", HI, 156, 22)


def p_mob(t):
    o = water(t) + boat(t, 30) + f'<circle cx="60" cy="112" r="8" fill="#FFE1CC"/><path d="M48 104 l -6 -10 M72 104 l 6 -10" stroke="#FFE1CC" stroke-width="4"/>'
    return o + cap(t, "людина за бортом", RED, 120, 22)


def p_yakir(t):
    o = water(t) + f'<path d="M156 30 L156 140 M120 120 Q 156 160 192 120 M136 50 L176 50" stroke="{t.ink}" stroke-width="7" fill="none" stroke-linecap="round"/><circle cx="156" cy="26" r="8" fill="none" stroke="{t.ink}" stroke-width="5"/>'
    return o + cap(t, "якір", HI, 240, 40)


def p_navvogni(t):
    o = bg(t, "#1C2230") + f'<path d="M0 116 Q 78 110 156 116 T 312 116 L312 170 L0 170 Z" fill="#2B3350"/>' + boat(t, 0, "#5A6170")
    o += f'<circle cx="250" cy="96" r="6" fill="{GREEN}"/><circle cx="250" cy="96" r="12" fill="{GREEN}" opacity=".35"/><circle cx="56" cy="90" r="6" fill="#FFFFFF"/><circle cx="182" cy="62" r="6" fill="#FFFFFF"/>'
    return o + cap(t, "навігаційні вогні", AMBER, 156, 22)


def p_shvart(t):
    o = water(t) + f'<rect x="0" y="60" width="{W}" height="30" fill="#A8794E"/>' + boat(t, 20) + f'<path d="M230 96 L260 72 M90 96 L60 72" stroke="{HI}" stroke-width="3"/><rect x="254" y="62" width="10" height="12" fill="{t.ink}"/><rect x="54" y="62" width="10" height="12" fill="{t.ink}"/>'
    return o + cap(t, "швартування до причалу", HI, 156, 22, 9)


def p_khvylia(t):
    o = water(t) + boat(t, 30) + "".join(f'<path d="M{60-i*20} {110+i*8} q 20 -14 40 0" stroke="#FFFFFF" stroke-width="3" fill="none"/>' for i in range(3))
    return o + cap(t, "хвиля від судна", BLUE, 156, 22)


def p_tryum(t):
    return water(t) + boat(t) + f'<rect x="120" y="112" width="24" height="10" rx="3" fill="{HI}"/>' + arrow("M132 112 L132 84", BLUE, False, 2) + cap(t, "трюмна помпа", HI)


PICS = {
    "ev": ("Електромобіль", p_ev),
    "hybrid": ("Гібрид", p_hybrid),
    "phev": ("Підзаряджуваний гібрид", p_phev),
    "mhev": ("М'який гібрид", p_mhev),
    "soc": ("Рівень заряду", p_soc),
    "soh": ("Стан батареї", p_soh),
    "tiagova": ("Тягова батарея", p_tiagova),
    "kvtgod": ("кВт·год", p_kvtgod),
    "zapas": ("Запас ходу", p_zapas),
    "rekup": ("Рекуперація", p_rekup),
    "invertor": ("Інвертор", p_invertor),
    "bms": ("BMS", p_bms),
    "obc": ("Бортовий зарядний пристрій", p_obc),
    "type2": ("Type 2", p_type2),
    "ccs2": ("CCS2", p_ccs2),
    "chademo": ("CHAdeMO", p_chademo),
    "acdc": ("Зарядка AC і DC", p_acdc),
    "hv": ("Високовольтні кабелі", p_hv),
    "teplonasos": ("Тепловий насос", p_teplonasos),
    "avas": ("AVAS", p_avas),
    "ready": ("READY", p_ready),
    "sporiad": ("Споряджена маса", p_sporiad),
    "vantazhopid": ("Вантажопідйомність", p_vantazh),
    "rozhin": ("Розгін 0–100 км/год", p_rozhin),
    "maxshv": ("Максимальна швидкість", p_maxshv),
    "vytrata": ("Витрата пального", p_vytrata),
    "kut_rampy": ("Кут рампи", p_rampa_kut),
    "artik": ("Артикуляція підвіски", p_artik),
    "pon_per": ("Понижена передача", p_pon_per),
    "spusk": ("Контроль спуску", p_spusk),
    "pidiom": ("Допомога під час рушання на підйомі", p_pidiom),
    "brid": ("Подолання броду", p_brid),
    "to": ("Технічне обслуговування", p_to),
    "viazk": ("В'язкість оливи", p_viazk),
    "tovshch": ("Товщиномір", p_tovshch),
    "domkrat": ("Домкрат", p_domkrat),
    "dynamo": ("Динамометричний ключ", p_dynamo),
    "manometr": ("Манометр", p_manometr),
    "areometr": ("Ареометр", p_areometr),
    "vulkan": ("Вулканізація", p_vulkan),
    "tdrive": ("Тест-драйв", p_tdrive),
    "khol_zap": ("Холодний запуск", p_khol_zap),
    "svidotstvo": ("Свідоцтво про реєстрацію", p_svidotstvo),
    "obkatka": ("Обкатка", p_obkatka),
    "shlem": ("Мотошолом", p_shlem),
    "skuter": ("Моторолер", p_skuter),
    "sekv": ("Секвентальна коробка", p_sekv),
    "lantsiug": ("Ланцюгова передача", p_lantsiug),
    "kontrrul": ("Контрруління", p_kontrrul),
    "vylka": ("Телескопічна вилка", p_vylka),
    "maiatnyk": ("Маятник", p_maiatnyk),
    "ekip": ("Мотоекіпірування", p_ekip),
    "kvadro": ("Квадроцикл", p_kvadro),
    "kat_a1": ("Категорія A1", p_kat("A1", "мопеди, моторолери до 50 см³")),
    "kat_a": ("Категорія A", p_kat("A", "мотоцикли від 50 см³")),
    "koliaska": ("Боковий причіп", p_koliaska),
    "pidnizhky": ("Пасажирські підніжки", p_pidnizhky),
    "duhy": ("Дуги безпеки", p_duhy),
    "dempfer": ("Рульовий демпфер", p_dempfer),
    "stoika": ("Підніжка-стійка", p_stoika),
    "pas_moto": ("Пасажир мотоцикла", p_pas_moto),
    "male": ("Мале судно", p_male),
    "hidro": ("Водний мотоцикл", p_hidro),
    "prohul": ("Прогулянкове судно", p_prohul),
    "nis": ("Ніс і корма", p_nis),
    "bort": ("Лівий і правий борт", p_bort),
    "tranets": ("Транець", p_tranets),
    "motor": ("Підвісний мотор", p_motor),
    "hvynt": ("Гребний гвинт", p_hvynt),
    "cheka": ("Чека аварійної зупинки", p_cheka),
    "zhylet": ("Рятувальний жилет", p_zhylet),
    "krug": ("Рятувальний круг", p_krug),
    "mob": ("Людина за бортом", p_mob),
    "yakir": ("Якір", p_yakir),
    "navvogni": ("Навігаційні вогні", p_navvogni),
    "shvart": ("Швартування", p_shvart),
    "khvylia": ("Хвиля від судна", p_khvylia),
    "tryum": ("Трюмна помпа", p_tryum),
}
