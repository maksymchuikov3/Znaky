"""Wave 3b (2026-12-14): chassis, brakes, tyres, safety and driver assists, electrics. Own drawings."""
import math

from kit import *  # noqa: F401,F403
from kit import HI, VIOLET, bg, cap, grey, metal, wheel_side, dash, lamp_icon, beam, side_hi, steering, seated, seat, chassis


def ws(hi, name, **kw):
    return lambda t: wheel_side(t, hi, name, **kw)


def strut(t, x, top, bottom, hi=None):
    """Spring + damper, side view."""
    c = lambda p, b: HI if hi == p else b  # noqa: E731
    coils = "".join(f'<path d="M{x-16} {y} L{x+16} {y+6}" stroke="{c("spring", GREEN)}" stroke-width="5" stroke-linecap="round"/>' for y in range(top + 14, bottom - 20, 10))
    return (f'<rect x="{x-6}" y="{top}" width="12" height="{bottom-top}" rx="3" fill="{c("damper", t.ink2)}"/>' + coils
            + f'<rect x="{x-20}" y="{top}" width="40" height="8" rx="3" fill="{c("mount", t.ink)}"/>')


def front_view(t, extra="", body=True, roll=0):
    o = bg(t) + f'<rect x="0" y="140" width="{W}" height="30" fill="{t.ground}" opacity=".35"/>'
    if body:
        o += f'<g transform="rotate({roll} 156 80)"><path d="M70 100 L70 64 Q74 40 100 36 L212 36 Q238 40 242 64 L242 100 Z" fill="{t.body}" opacity=".4"/></g>'
    o += f'<rect x="56" y="98" width="28" height="44" rx="8" fill="{t.ink}"/><rect x="228" y="98" width="28" height="44" rx="8" fill="{t.ink}"/>'
    return o + extra


# ---------- suspension ----------
def p_pidviska(t):
    return front_view(t, strut(t, 96, 52, 116) + strut(t, 216, 52, 116) + f'<path d="M84 120 L130 118 M228 120 L182 118" stroke="{t.ink2}" stroke-width="5"/>') + cap(t, "підвіска", HI, 156, 160, 9)[:0] + cap(t, "пружина й амортизатор", GREEN, 156, 22, 9)


def p_makfer(t):
    return front_view(t, strut(t, 96, 40, 118, "damper") + f'<path d="M84 128 L140 124" stroke="{t.ink2}" stroke-width="6"/>') + cap(t, "стійка Макферсон", HI, 200, 22, 9)


def p_bahatovazh(t):
    o = f'<path d="M84 104 L140 96 M84 134 L140 130 M84 118 L140 112" stroke="{HI}" stroke-width="5"/>' + strut(t, 110, 44, 104)
    return front_view(t, o) + cap(t, "кілька важелів", HI, 220, 22, 9)


def p_torsion_balka(t):
    o = bg(t) + f'<rect x="40" y="76" width="232" height="16" rx="6" fill="{HI}"/>' + "".join(f'<rect x="{x}" y="56" width="22" height="56" rx="6" fill="{t.ink}"/>' for x in (22, 268))
    return o + cap(t, "балка між задніми колесами", HI, 156, 140, 9)


def p_pnevmo(t):
    o = front_view(t, "".join(f'<rect x="{x-18}" y="70" width="36" height="40" rx="16" fill="{HI}"/><rect x="{x-14}" y="80" width="28" height="4" fill="#FFFFFF" opacity=".5"/>' for x in (96, 216)))
    return o + cap(t, "пневмоподушки", HI, 156, 22, 9)


def p_amort(t):
    return bg(t) + strut(t, 156, 20, 150, "damper") + cap(t, "амортизатор", HI, 236, 86)


def p_pruzhyna(t):
    return bg(t) + strut(t, 156, 20, 150, "spring") + cap(t, "пружина", HI, 236, 86)


def p_stab(t):
    o = bg(t) + f'<path d="M50 120 L70 70 L242 70 L262 120" stroke="{HI}" stroke-width="8" fill="none" stroke-linejoin="round"/>' + "".join(f'<rect x="{x}" y="100" width="24" height="50" rx="7" fill="{t.ink}"/>' for x in (36, 252))
    return o + cap(t, "стабілізатор", HI, 156, 40)


def p_sailent(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="54" fill="{metal(t)}"/><circle cx="156" cy="84" r="40" fill="{HI}"/><circle cx="156" cy="84" r="16" fill="{metal(t)}"/><circle cx="156" cy="84" r="8" fill="{t.sky}"/>'
    return o + cap(t, "гумова втулка", HI, 156, 160, 9)


def p_kulova(t):
    o = bg(t) + f'<circle cx="156" cy="70" r="24" fill="{HI}"/><path d="M120 76 Q156 120 192 76 L192 110 L120 110 Z" fill="{grey(t)}"/><rect x="148" y="20" width="16" height="30" fill="{metal(t)}"/>'
    return o + cap(t, "кульова опора", HI, 156, 146, 9)


def p_reika(t):
    o = bg(t) + f'<rect x="60" y="100" width="192" height="16" rx="6" fill="{HI}"/>' + "".join(f'<rect x="{x}" y="96" width="4" height="6" fill="{t.ink}"/>' for x in range(100, 210, 8))
    o += f'<path d="M156 100 L156 50" stroke="{t.ink2}" stroke-width="6"/>' + steering(t, 156, 40, 22) + f'<path d="M60 108 L30 108 M252 108 L282 108" stroke="{t.ink2}" stroke-width="5"/>'
    return o + cap(t, "кермова рейка", HI, 156, 146, 9)


def p_kaster(t):
    o = bg(t) + f'<rect x="0" y="140" width="{W}" height="30" fill="{t.ground}" opacity=".35"/><circle cx="156" cy="110" r="30" fill="{t.ink}"/><line x1="140" y1="20" x2="172" y2="140" stroke="{HI}" stroke-width="5"/><line x1="156" y1="20" x2="156" y2="140" stroke="{t.ink2}" stroke-dasharray="4 4"/>'
    return o + cap(t, "кастер: нахил осі повороту", HI, 156, 160 - 2, 9)


def p_kren(t):
    return front_view(t, "", True, 7) + arrow("M60 30 Q 156 0 252 30", RED, False, 2.5) + cap(t, "крен у повороті", RED, 156, 158, 9)


# ---------- tyres & wheels ----------
def p_shyna(t):
    return ws("tyre", "шина")(t)


def p_markuv(t):
    o = bg(t) + f'<path d="M20 150 A 150 150 0 0 1 292 150" stroke="{t.ink}" stroke-width="56" fill="none"/>'
    o += f'<text x="156" y="72" text-anchor="middle" font-size="22" font-weight="800" fill="#FFFFFF" letter-spacing="1">225/55 R17 91V</text>'
    return o + label(t, 92, 112, "ширина/профіль", AMBER, "#2B2416", 8) + label(t, 224, 112, "діаметр, індекси", AMBER, "#2B2416", 8)


def p_profil(t):
    o = bg(t) + f'<rect x="96" y="30" width="120" height="110" rx="30" fill="{t.ink}"/><rect x="110" y="84" width="92" height="56" fill="{metal(t)}"/>'
    o += dim(240, 34, 240, 84, AMBER) + dim(96, 152, 216, 152, AMBER)
    return o + cap(t, "висота", AMBER, 276, 60, 9) + cap(t, "ширина", AMBER, 156, 18, 9)


def p_indeks(name, txt):
    def f(t):
        o = bg(t) + f'<path d="M20 150 A 150 150 0 0 1 292 150" stroke="{t.ink}" stroke-width="56" fill="none"/>'
        o += f'<text x="156" y="72" text-anchor="middle" font-size="22" font-weight="800" fill="#FFFFFF">225/55 R17 <tspan fill="{HI}">{txt}</tspan></text>'
        return o + cap(t, name, HI, 156, 128, 9)
    return f


def p_zymovi(t):
    o = ws("tread", None)(t) + f'<g transform="translate(262,130)"><path d="M-14 16 L0 -12 L14 16 Z" fill="none" stroke="{BLUE}" stroke-width="3"/><path d="M0 2 L0 12 M-5 7 L5 7" stroke="{BLUE}" stroke-width="2.5"/></g>'
    return o + cap(t, "зимова шина", BLUE, 66, 20, 9)


def p_tysk(t):
    return dash(t, lamp=lamp_icon("tyre", "#F2C230"), name="низький тиск у шині")


def p_nypel(t):
    return ws("valve", "ніпель")(t)


def p_stupytsia(t):
    return ws("hub", "ступиця")(t)


def p_dysk_kolesa(t):
    return ws("rim", "диск колеса")(t)


def p_param_dysk(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="64" fill="{metal(t)}"/><circle cx="156" cy="84" r="22" fill="{t.ink2}"/>' + "".join(f'<circle cx="{156+38*math.cos(a)}" cy="{84+38*math.sin(a)}" r="6" fill="{t.sky}"/>' for a in [i * 1.2566 - 1.57 for i in range(5)])
    o += f'<circle cx="156" cy="84" r="38" fill="none" stroke="{HI}" stroke-width="2" stroke-dasharray="4 3"/>'
    return o + cap(t, "PCD, ET, DIA", HI, 156, 160, 9)


def p_runflat(t):
    o = bg(t) + f'<path d="M96 120 Q 96 30 156 30 Q 216 30 216 120 Z" fill="{t.ink}"/><path d="M106 120 Q 106 46 156 46 Q 206 46 206 120" stroke="{HI}" stroke-width="10" fill="none"/>'
    o += f'<rect x="90" y="120" width="132" height="20" fill="{t.ground}" opacity=".5"/>'
    return o + cap(t, "посилені боковини", HI, 156, 158, 9)


def p_dysbal(t):
    o = ws(None, None)(t) + f'<rect x="196" y="78" width="10" height="16" rx="2" fill="{HI}"/>' + "".join(f'<path d="M{x} 40 q 4 -6 8 0" stroke="{RED}" stroke-width="2" fill="none"/>' for x in (60, 70, 230, 240))
    return o + cap(t, "грузик балансування", HI, 66, 20, 9)


# ---------- brakes ----------
def p_halm_sys(t):
    o = chassis(t, "", "".join(f'<circle cx="{x}" cy="{y}" r="6" fill="{RED}"/>' for x in (104, 208) for y in (46, 124)))
    o += f'<path d="M232 85 L208 52 M232 85 L208 118 M232 85 L104 85 M104 85 L104 52 M104 85 L104 118" stroke="{RED}" stroke-width="2.5" fill="none"/><rect x="222" y="75" width="22" height="20" rx="4" fill="{HI}"/>'
    return o + cap(t, "гальмівна система", RED, 156, 158, 9)


def p_vak(t):
    o = bg(t) + f'<circle cx="150" cy="86" r="50" fill="{HI}"/><rect x="200" y="74" width="80" height="24" rx="6" fill="{grey(t)}"/><path d="M100 86 L40 86 L30 60" stroke="{t.ink2}" stroke-width="5" fill="none"/>'
    return o + label(t, 238, 112, "циліндр", t.card, t.ink, 8) + cap(t, "вакуумний підсилювач", HI, 150, 160 - 2, 9)


def p_gol_tsyl(t):
    o = bg(t) + f'<circle cx="100" cy="86" r="44" fill="{grey(t)}"/><rect x="144" y="70" width="110" height="32" rx="6" fill="{HI}"/><rect x="170" y="44" width="50" height="26" rx="4" fill="#E8D98A"/>'
    return o + cap(t, "головний гальмівний циліндр", HI, 190, 140, 9)


def p_rid(t):
    o = bg(t) + f'<path d="M120 56 L176 56 L200 80 L200 144 L120 144 Z" fill="#E8D98A"/><rect x="168" y="36" width="18" height="20" rx="3" fill="{t.ink}"/><text x="160" y="110" text-anchor="middle" font-size="14" font-weight="800" fill="#2B2416">DOT 4</text>'
    return o + cap(t, "гальмівна рідина", AMBER, 156, 22)


def p_bar(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="62" fill="{grey(t)}"/><circle cx="156" cy="84" r="52" fill="{t.sky}"/>'
    o += f'<path d="M110 60 A 50 50 0 0 1 202 60" stroke="{HI}" stroke-width="10" fill="none"/><path d="M110 108 A 50 50 0 0 0 202 108" stroke="{HI}" stroke-width="10" fill="none"/><rect x="146" y="74" width="20" height="20" rx="3" fill="{RED}"/>'
    return o + cap(t, "колодки тиснуть на барабан", HI, 156, 160, 9)


def p_perehriv(t):
    o = ws("disc", None)(t) + "".join(f'<path d="M{x} 20 q -8 -10 0 -18" stroke="{RED}" stroke-width="3" fill="none" transform="translate(0,6)"/>' for x in (130, 150, 170))
    return o + cap(t, "гальма перегріті", RED, 66, 20, 9)


def p_stoianka_halm(t):
    o = bg(t) + f'<path d="M80 130 L220 50" stroke="{HI}" stroke-width="16" stroke-linecap="round"/><rect x="60" y="120" width="60" height="24" rx="6" fill="{t.ink2}"/><circle cx="220" cy="50" r="12" fill="{t.ink}"/>'
    return o + cap(t, "ручник", HI, 250, 120)


def p_ehalm(t):
    o = bg(t) + f'<rect x="116" y="40" width="80" height="80" rx="14" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><text x="156" y="88" text-anchor="middle" font-size="22" font-weight="800" fill="{HI}">(P)</text>'
    return o + cap(t, "кнопка стоянкового гальма", HI, 156, 150, 9)


def p_autohold(t):
    o = bg(t) + f'<rect x="96" y="40" width="120" height="70" rx="14" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><text x="156" y="72" text-anchor="middle" font-size="15" font-weight="800" fill="{GREEN}">AUTO</text><text x="156" y="94" text-anchor="middle" font-size="15" font-weight="800" fill="{GREEN}">HOLD</text>'
    return o + cap(t, "тримає авто на місці", GREEN, 156, 146, 9)


def p_ebd(t):
    o = chassis(t, "", "".join(f'<rect x="{x-8}" y="{y-8}" width="16" height="16" fill="none"/>' for x in (104, 208) for y in (46, 124)))
    o += "".join(label(t, x, y, txt, RED, "#FFFFFF", 9) for x, y, txt in ((208, 22, "70%"), (104, 22, "30%")))
    return o + cap(t, "сила гальмування по осях", RED, 156, 158, 9)


def p_yuz(t):
    o = road(t, 45, 125) + f'<path d="M30 96 L150 96 M30 114 L150 114" stroke="#16171A" stroke-opacity=".6" stroke-width="5"/>' + car(170, 105) + arrow("M190 105 L260 105", RED, False, 2.5)
    return o + cap(t, "колеса заблоковані, авто ковзає", RED, 156, 150, 9)


def p_shimi(t):
    o = road(t, 45, 125) + car(156, 85)
    o += f'<path d="M80 85 q 10 -12 20 0 t 20 0 t 20 0" stroke="{RED}" stroke-width="3" fill="none"/>'
    return o + cap(t, "вібрація керма на швидкості", RED, 156, 150, 9)


def p_supp_reika(t):
    o = bg(t) + steering(t, 156, 80, 46, t.ink) + f'<path d="M110 80 Q 156 20 202 80" stroke="{HI}" stroke-width="6" fill="none"/>'
    return o + cap(t, "кермо крутиться легше", HI, 156, 150, 9)


def p_multikermo(t):
    o = bg(t) + steering(t, 156, 84, 56, t.ink) + "".join(f'<circle cx="{x}" cy="{y}" r="6" fill="{HI}"/>' for x, y in ((120, 92), (132, 92), (180, 92), (192, 92), (120, 104), (192, 104)))
    return o + cap(t, "кнопки на кермі", HI, 156, 160 - 2, 9)


def p_kerm_tyaha(t):
    o = bg(t) + f'<rect x="80" y="100" width="152" height="14" rx="6" fill="{grey(t)}"/><path d="M80 107 L36 96 M232 107 L276 96" stroke="{HI}" stroke-width="7" stroke-linecap="round"/>' + "".join(f'<rect x="{x}" y="70" width="22" height="52" rx="6" fill="{t.ink}"/>' for x in (18, 272))
    return o + cap(t, "кермові тяги", HI, 156, 150, 9)


def p_vidb(t):
    o = bg(t) + strut(t, 156, 20, 150)
    o += f'<path d="M146 96 L166 96 L170 120 L142 120 Z" fill="{HI}"/>'
    return o + cap(t, "відбійник", HI, 236, 108)


def p_zalezh(dep):
    def f(t):
        if dep:
            o = front_view(t, f'<rect x="70" y="114" width="172" height="12" rx="5" fill="{HI}"/>', roll=0)
            return o + cap(t, "колеса на одній балці", HI, 156, 22, 9)
        o = front_view(t, f'<path d="M84 120 L140 116 M228 120 L172 116" stroke="{HI}" stroke-width="8" stroke-linecap="round"/>')
        return o + cap(t, "кожне колесо окремо", HI, 156, 22, 9)
    return f


# ---------- safety & assists ----------
def p_esp(t):
    o = bg(t, t.grass) + f'<path d="M0 150 Q 160 150 200 0" stroke="{t.road}" stroke-width="56" fill="none"/>'
    o += arrow("M90 140 Q 200 130 260 90", RED, True, 2) + arrow("M90 140 Q 170 126 184 40", GREEN, True, 2.5) + car(110, 136, -10)
    return o + label(t, 262, 70, "без ESP", RED, "#FFFFFF", 9) + label(t, 246, 24, "з ESP", GREEN, "#FFFFFF", 9)


def p_pbs(t):
    return dash(t, lamp=f'<path d="M-14 8 Q -10 -12 0 -12 Q 10 -12 14 8 Z" fill="none" stroke="#F2C230" stroke-width="2.5"/><path d="M-12 14 q 4 -4 8 0 t 8 0 t 8 0" stroke="#F2C230" stroke-width="2.5" fill="none"/>', name="протибуксувальна система")


def p_zup_shliakh(t):
    o = road(t, 45, 125) + car(270, 105, 0, ORANGE) + f'<rect x="40" y="94" width="90" height="22" fill="{AMBER}" opacity=".4"/><rect x="130" y="94" width="110" height="22" fill="{RED}" opacity=".35"/>'
    return o + car(30, 105) + label(t, 85, 140, "реакція", AMBER, "#2B2416", 9) + label(t, 185, 140, "гальмування", RED, "#FFFFFF", 9) + cap(t, "зупинний шлях", BLUE, 156, 28)


def p_chas_reak(t):
    o = bg(t) + f'<circle cx="156" cy="86" r="50" fill="{t.card}" stroke="{HI}" stroke-width="5"/><path d="M156 86 L156 46 A 40 40 0 0 1 190 66 Z" fill="{HI}" opacity=".5"/><path d="M156 86 L156 50" stroke="{t.ink}" stroke-width="3"/>'
    return o + cap(t, "від помітив до натиснув", HI, 156, 158, 9)


def p_zanos(t):
    o = bg(t, t.grass) + f'<path d="M0 140 Q 160 140 200 0" stroke="{t.road}" stroke-width="56" fill="none"/>' + car(140, 112, 40) + arrow("M120 96 Q 100 70 120 50", RED, True, 2)
    return o + cap(t, "занос: задню вісь зносить", RED, 230, 150, 9)


def p_zchep_shyn(t):
    o = bg(t) + f'<rect x="0" y="120" width="{W}" height="50" fill="{t.road}"/><circle cx="156" cy="82" r="40" fill="{t.ink}"/><rect x="128" y="118" width="56" height="6" fill="{HI}"/>'
    return o + arrow("M200 132 L260 132", GREEN, False, 2.5) + cap(t, "контакт шини з дорогою", HI, 156, 22, 9)


def p_vtoma(t):
    o = bg(t) + f'<circle cx="156" cy="80" r="44" fill="#FFE1CC"/><path d="M134 76 q 8 6 16 0 M162 76 q 8 6 16 0" stroke="{t.ink}" stroke-width="3" fill="none"/><path d="M146 104 q 10 -4 20 0" stroke="{t.ink}" stroke-width="3" fill="none"/>'
    o += "".join(f'<text x="{x}" y="{y}" font-size="{s}" font-weight="800" fill="{BLUE}">z</text>' for x, y, s in ((206, 50, 14), (220, 36, 18), (238, 20, 22)))
    return o + cap(t, "втома водія", BLUE, 156, 150)


def p_remin(t):
    o = bg(t) + seat(t, 140, 120, t.ink2) + seated(t, 142, 120, BLUE) + f'<path d="M130 76 L160 112 M128 112 L162 112" stroke="{HI}" stroke-width="6" stroke-linecap="round"/>'
    return o + cap(t, "ремінь безпеки", HI, 236, 86)


def p_podushka(t):
    o = bg(t) + seat(t, 100, 120, t.ink2) + seated(t, 102, 120, BLUE) + steering(t, 176, 90, 18) + f'<ellipse cx="150" cy="80" rx="26" ry="30" fill="#FFFFFF" stroke="{HI}" stroke-width="3"/>'
    return o + cap(t, "подушка безпеки", HI, 236, 30)


def p_avtokrislo(t):
    o = bg(t) + f'<path d="M110 140 L110 50 Q110 30 130 30 L176 30" stroke="{t.ink2}" stroke-width="10" fill="none" stroke-linecap="round"/>'
    o += f'<path d="M126 52 Q120 36 140 36 L180 36 Q198 36 198 56 L198 124 L126 124 Z" fill="{HI}" opacity=".9"/><circle cx="160" cy="58" r="12" fill="#FFE1CC"/><rect x="146" y="72" width="28" height="36" rx="10" fill="{BLUE}"/>'
    return o + cap(t, "дитяче автокрісло", HI, 156, 152)


def p_isofix(t):
    o = bg(t) + f'<path d="M80 30 L80 120 L250 120" stroke="{t.ink2}" stroke-width="18" fill="none"/>' + "".join(f'<path d="M{x} 112 l 0 -10 l 10 0 l 0 10" stroke="{HI}" stroke-width="4" fill="none"/>' for x in (130, 190))
    return o + cap(t, "скоби ISOFIX між подушкою і спинкою", HI, 156, 152, 8)


def adas(t, extra, name, col=None):
    return road(t, 25, 145, lanes=4) + extra + cap(t, name, col or GREEN, 156, 160, 9)


def p_aeb(t):
    return adas(t, car(60, 129) + beam(80, 129, 120, 14, GREEN) + car(220, 129, 0, ORANGE) + label(t, 150, 100, "STOP", RED, "#FFFFFF", 9), "авто гальмує саме")


def p_poper_zit(t):
    return adas(t, car(80, 129) + beam(100, 129, 100, 12, AMBER) + car(200, 129, 0, ORANGE) + f'<polygon points="80,96 92,116 68,116" fill="{AMBER}"/><text x="80" y="114" text-anchor="middle" font-size="12" font-weight="800" fill="#2B2416">!</text>', "сигнал про загрозу зіткнення", AMBER)


def p_acc(t):
    return adas(t, car(80, 129) + car(220, 129, 0, ORANGE) + dim(102, 112, 198, 112, GREEN), "тримає дистанцію")


def p_ldw(t):
    return adas(t, car(120, 118, -8) + f'<line x1="0" y1="115" x2="{W}" y2="115" stroke="{AMBER}" stroke-width="3" stroke-dasharray="10 12"/>' + label(t, 200, 102, "!", AMBER, "#2B2416", 10), "попередження про виїзд зі смуги", AMBER)


def p_lka(t):
    return adas(t, car(120, 128) + arrow("M140 122 Q 170 118 200 128", GREEN, True, 2), "утримання в смузі")


def p_bsm(t):
    return adas(t, car(170, 101) + f'<path d="M150 112 L110 112 L80 145 L150 145 Z" fill="{AMBER}" opacity=".35"/>' + car(110, 129, 0, ORANGE) + f'<circle cx="168" cy="114" r="4" fill="{AMBER}"/>', "авто в сліпій зоні", AMBER)


def p_rcta(t):
    o = road(t, 40, 130) + f'<rect x="120" y="130" width="70" height="40" fill="{t.walk}"/>' + car(156, 150, -90) + beam(156, 140, 80, 30, AMBER, 200) + beam(156, 140, 80, 30, AMBER, -20)
    return o + car(60, 108, 0, ORANGE) + cap(t, "рух позаду", AMBER, 250, 150, 9)


def p_tsr(t):
    o = road(t, 40, 130) + car(70, 108) + f'<circle cx="230" cy="30" r="18" fill="#FFFFFF" stroke="{RED}" stroke-width="5"/><text x="230" y="36" text-anchor="middle" font-size="15" font-weight="800" fill="#1B1B1B">50</text>' + beam(90, 108, 130, 40, GREEN, -30, .2)
    return o + cap(t, "розпізнавання знаків", GREEN, 156, 152, 9)


def p_ddm(t):
    o = bg(t) + steering(t, 156, 110, 36) + f'<rect x="140" y="20" width="32" height="16" rx="4" fill="{t.ink}"/><circle cx="156" cy="28" r="5" fill="{GREEN}"/>' + beam(156, 36, 40, 20, GREEN, 90, .25)
    return o + cap(t, "камера стежить за водієм", GREEN, 156, 160, 9)


def p_vykhid(t):
    o = road(t, 40, 130, walks=True) + car(150, 108) + f'<path d="M140 118 L150 136" stroke="{HI}" stroke-width="4"/>' + f'<g transform="translate(60,121)"><rect x="-14" y="-3" width="28" height="6" rx="3" fill="{t.ink}"/><circle r="6" fill="{GREEN}"/></g>'
    return o + label(t, 220, 140, "двері не відчиняти!", AMBER, "#2B2416", 9)


def p_park(t):
    o = road(t, 20, 90, centre="none") + f'<rect x="0" y="90" width="{W}" height="50" fill="{t.walk}"/>' + car(60, 110, 0, t.ink2) + car(250, 110, 0, t.ink2)
    return o + arrow("M200 60 Q 150 60 156 110", GREEN, True, 2.5) + car(200, 60) + cap(t, "кермує саме", GREEN, 156, 158, 9)


def p_ecall(t):
    o = bg(t) + f'<rect x="116" y="40" width="80" height="80" rx="14" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><text x="156" y="88" text-anchor="middle" font-size="20" font-weight="800" fill="{RED}">SOS</text>'
    return o + cap(t, "виклик 112 після аварії", RED, 156, 150, 9)


def p_ncap(t):
    o = bg(t) + "".join(f'<text x="{90+i*34}" y="100" text-anchor="middle" font-size="34" fill="{AMBER}">★</text>' for i in range(5))
    return o + cap(t, "оцінка безпеки в зірках", AMBER, 156, 140, 9)


def p_aptechka(t):
    o = bg(t) + f'<rect x="96" y="50" width="120" height="84" rx="12" fill="{GREEN}"/><rect x="140" y="38" width="32" height="14" rx="4" fill="{t.ink2}"/><path d="M156 70 L156 114 M134 92 L178 92" stroke="#FFFFFF" stroke-width="10"/>'
    return o + cap(t, "аптечка", GREEN, 156, 22)


def p_vohneg(t):
    o = bg(t) + f'<rect x="130" y="46" width="52" height="104" rx="18" fill="{RED}"/><rect x="146" y="30" width="20" height="18" fill="{t.ink}"/><path d="M166 36 L200 30 L204 40" stroke="{t.ink}" stroke-width="4" fill="none"/><rect x="138" y="80" width="36" height="34" rx="4" fill="#FFFFFF" opacity=".7"/>'
    return o + cap(t, "вогнегасник", RED, 240, 100)


def p_parktronik(t):
    o = road(t, 20, 150, centre="none") + car(110, 86, 0) + f'<rect x="20" y="60" width="16" height="50" rx="4" fill="{t.ink2}"/>' + "".join(f'<path d="M{88-i*10} {66-i*2} Q {78-i*10} 86 {88-i*10} {106+i*2}" stroke="{AMBER}" stroke-width="2.5" fill="none"/>' for i in range(3))
    return o + cap(t, "датчики міряють відстань", AMBER, 200, 150, 9)


def p_kamera(t):
    o = bg(t) + f'<rect x="76" y="30" width="160" height="104" rx="10" fill="#15161A"/><path d="M110 130 L140 60 M202 130 L172 60" stroke="{AMBER}" stroke-width="3"/><path d="M118 112 L194 112" stroke="{RED}" stroke-width="3"/><path d="M126 92 L186 92" stroke="{AMBER}" stroke-width="3"/><path d="M134 74 L178 74" stroke="{GREEN}" stroke-width="3"/>'
    return o + cap(t, "камера заднього виду", BLUE, 156, 152, 9)


def p_evakuator(t):
    o = side_scene(t) + f'<path d="M20 108 L200 92 L200 104 L20 120 Z" fill="{grey(t)}"/><path d="M206 118 L206 66 Q206 58 216 58 L246 58 Q256 58 262 70 L274 96 L274 118 Z" fill="{ORANGE}"/>' + wheel(t, 60) + wheel(t, 236)
    o += f'<g transform="translate(-12,-30) scale(.75) rotate(-5 156 100)">{side_car(t, "hatch")}</g>'
    return o + cap(t, "евакуатор", ORANGE, 156, 152)


def p_kruiz(t):
    return dash(t, lamp=f'<circle r="12" fill="none" stroke="{GREEN}" stroke-width="2.5"/><path d="M0 0 L6 -8" stroke="{GREEN}" stroke-width="2.5"/>', name="тримає задану швидкість")


def p_ess(t):
    o = road(t, 45, 125) + car(200, 105, 0, ORANGE) + "".join(f'<circle cx="{180}" cy="{y}" r="5" fill="{RED}"/><circle cx="180" cy="{y}" r="10" fill="{RED}" opacity=".35"/>' for y in (96, 114)) + car(60, 105)
    return o + cap(t, "стоп-сигнали блимають", RED, 156, 150, 9)


def p_auto_dalne(t):
    o = road(t, 40, 130) + car(60, 108) + beam(80, 108, 200, 30, "#FFF3B0", 0, .5) + car(260, 66, 180, ORANGE)
    return o + cap(t, "дальнє вимикається саме", AMBER, 156, 152, 9)


def p_navi(t):
    o = bg(t) + f'<rect x="80" y="24" width="152" height="116" rx="12" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><path d="M100 120 L130 80 L180 90 L210 44" stroke="{BLUE}" stroke-width="5" fill="none" stroke-linejoin="round"/><circle cx="210" cy="44" r="7" fill="{RED}"/>'
    return o + cap(t, "маршрут на карті", BLUE, 156, 156, 9)


def p_gps(t):
    o = bg(t) + "".join(f'<g transform="translate({x},{y})"><rect x="-10" y="-6" width="20" height="12" fill="{t.ink2}"/><rect x="-26" y="-4" width="14" height="8" fill="{BLUE}"/><rect x="12" y="-4" width="14" height="8" fill="{BLUE}"/></g>' for x, y in ((60, 30), (156, 20), (252, 30)))
    o += "".join(f'<path d="M{x} {y+8} L156 120" stroke="{GREEN}" stroke-width="2" stroke-dasharray="4 4"/>' for x, y in ((60, 30), (156, 20), (252, 30))) + car(156, 130, -90)
    return o + cap(t, "супутники визначають місце", GREEN, 156, 160 - 2, 9)


# ---------- electrics ----------
def p_akum(t):
    o = bg(t) + f'<rect x="90" y="54" width="132" height="86" rx="8" fill="{t.ink}"/><rect x="90" y="54" width="132" height="18" rx="6" fill="{grey(t)}"/>'
    o += f'<rect x="110" y="42" width="18" height="14" rx="3" fill="{RED}"/><rect x="184" y="42" width="18" height="14" rx="3" fill="{t.ink2}"/><text x="119" y="38" text-anchor="middle" font-size="14" font-weight="800" fill="{RED}">+</text><text x="193" y="38" text-anchor="middle" font-size="14" font-weight="800" fill="{t.ink2}">−</text>'
    return o + f'<text x="156" y="112" text-anchor="middle" font-size="18" font-weight="800" fill="#FFFFFF">12 V</text>' + cap(t, "акумулятор", HI, 156, 156, 9)


def p_generator(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="50" fill="{HI}"/>' + "".join(f'<rect x="{x}" y="44" width="6" height="80" rx="2" fill="#FFFFFF" opacity=".35"/>' for x in range(124, 190, 12))
    o += f'<circle cx="236" cy="84" r="16" fill="{t.ink}"/><path d="M206 84 L222 84" stroke="{t.ink}" stroke-width="6"/>'
    return o + cap(t, "генератор заряджає акумулятор", HI, 156, 156, 9)


def p_starter(t):
    o = bg(t) + f'<rect x="90" y="60" width="110" height="50" rx="20" fill="{HI}"/><rect x="200" y="74" width="30" height="22" fill="{t.ink2}"/><circle cx="244" cy="85" r="12" fill="{metal(t)}"/><rect x="110" y="38" width="60" height="24" rx="10" fill="{t.ink2}"/>'
    return o + cap(t, "стартер крутить двигун", HI, 156, 150, 9)


def p_zapobizh(t):
    o = bg(t) + f'<rect x="126" y="30" width="60" height="80" rx="8" fill="{HI}" opacity=".85"/><path d="M146 110 L146 140 M166 110 L166 140" stroke="{metal(t)}" stroke-width="8"/><text x="156" y="80" text-anchor="middle" font-size="20" font-weight="800" fill="#FFFFFF">15</text>'
    return o + cap(t, "запобіжник", HI, 156, 158, 9)


def p_ecu(t):
    o = bg(t) + f'<rect x="96" y="40" width="120" height="80" rx="8" fill="{grey(t)}"/><rect x="116" y="58" width="80" height="44" rx="4" fill="{HI}"/>' + "".join(f'<line x1="{x}" y1="120" x2="{x}" y2="136" stroke="{t.ink2}" stroke-width="3"/>' for x in range(110, 210, 10))
    return o + cap(t, "блок керування", HI, 156, 22, 9)


def p_obd(t):
    o = bg(t) + f'<path d="M86 60 L226 60 L210 116 L102 116 Z" fill="{t.ink}"/>' + "".join(f'<rect x="{x}" y="72" width="8" height="12" rx="2" fill="{metal(t)}"/><rect x="{x+6}" y="94" width="8" height="12" rx="2" fill="{metal(t)}"/>' for x in range(104, 206, 14))
    return o + cap(t, "роз'єм OBD-II", HI, 156, 150, 9)


def p_check(t):
    return dash(t, lamp=lamp_icon("engine", "#F2C230"), name="Check Engine")


def p_kod(t):
    o = bg(t) + f'<rect x="80" y="40" width="152" height="80" rx="10" fill="#15161A"/><text x="156" y="90" text-anchor="middle" font-size="26" font-weight="800" font-family="monospace" fill="#F2C230">P0300</text>'
    return o + cap(t, "код помилки", AMBER, 156, 150, 9)


def side_light(t, beams, name, col="#FFF3B0"):
    return side_scene(t) + side_car(t) + beams + cap(t, name, AMBER)


def p_habar(t):
    return side_light(t, f'<circle cx="252" cy="100" r="5" fill="#FFF3B0"/><circle cx="252" cy="100" r="10" fill="#FFF3B0" opacity=".4"/><circle cx="58" cy="100" r="5" fill="{RED}"/><circle cx="58" cy="100" r="10" fill="{RED}" opacity=".4"/>', "габаритні вогні")


def p_blyzhne(t):
    return side_light(t, f'<path d="M256 100 L312 112 L312 134 L290 134 Z" fill="#F2C230" opacity=".45"/>', "ближнє світло")


def p_dalne(t):
    return side_light(t, f'<path d="M256 98 L312 70 L312 128 Z" fill="#F2C230" opacity=".45"/>', "дальнє світло")


def p_protytum(t):
    return side_light(t, f'<rect x="248" y="110" width="10" height="5" rx="2" fill="#FFF3B0"/><path d="M256 112 L312 118 L312 134 L290 134 Z" fill="#F2C230" opacity=".45"/>' + "".join(f'<circle cx="{x}" cy="{y}" r="14" fill="#FFFFFF" opacity=".25"/>' for x, y in ((40, 40), (90, 30), (200, 34), (290, 50))), "протитуманні фари")


def p_kseon(t):
    return side_light(t, f'<path d="M256 100 L312 112 L312 134 L290 134 Z" fill="#DCEBFF" opacity=".7"/>', "ксенон")


def p_led(t):
    return side_light(t, f'<path d="M240 96 L254 98" stroke="#FFFFFF" stroke-width="3"/><path d="M256 100 L312 112 L312 134 L290 134 Z" fill="#FFFFFF" opacity=".55"/>', "світлодіодні фари")


def p_korektor(t):
    o = side_light(t, f'<path d="M256 100 L312 104 L312 126 Z" fill="#F2C230" opacity=".45"/><path d="M256 100 L312 118 L312 134 Z" fill="#FFF3B0" opacity=".3"/>', "коректор фар")
    return o + "".join(f'<rect x="40" y="{30+i*12}" width="14" height="8" rx="2" fill="{t.ink2 if i else HI}"/>' for i in range(4))


def p_dvirnyky(t):
    o = bg(t) + f'<path d="M30 140 L60 30 L252 30 L282 140 Z" fill="#B5D3F2" opacity=".6"/><path d="M90 136 L170 70" stroke="{t.ink}" stroke-width="5" stroke-linecap="round"/><path d="M190 136 L270 70" stroke="{t.ink}" stroke-width="5" stroke-linecap="round"/>'
    o += f'<path d="M70 120 A 80 80 0 0 1 150 50" stroke="{HI}" stroke-width="2" stroke-dasharray="4 4" fill="none"/>'
    return o + cap(t, "склоочисники", HI, 156, 158, 9)


def p_omyvach(t):
    o = bg(t) + f'<path d="M30 140 L60 30 L252 30 L282 140 Z" fill="#B5D3F2" opacity=".6"/>' + "".join(f'<path d="M{x} 150 L{x+dx} 80" stroke="#5BA9E0" stroke-width="2" stroke-dasharray="3 3"/>' for x, dx in ((120, -20), (120, 10), (192, -10), (192, 20)))
    return o + cap(t, "омивач скла", BLUE, 156, 158, 9)


def p_bachok_om(t):
    o = bg(t) + f'<rect x="112" y="40" width="88" height="100" rx="12" fill="#5BA9E0"/><rect x="138" y="26" width="36" height="16" rx="4" fill="#5BA9E0"/>'
    o += f'<path d="M140 90 L156 74 L172 90 M136 104 q 6 -6 12 0 t 12 0 t 12 0" stroke="#FFFFFF" stroke-width="3" fill="none"/>'
    return o + cap(t, "бачок омивача", BLUE, 156, 158, 9)


def p_dzerkala(t):
    return side_hi(t, f'<path d="M206 76 L212 70 L222 72 L220 82 L208 82 Z" fill="{HI}"/>', "дзеркало заднього виду")


def p_sygnal(t):
    o = bg(t) + steering(t, 156, 90, 46) + "".join(f'<path d="M{200+i*12} {50-i*6} q 10 10 0 24" stroke="{HI}" stroke-width="3" fill="none"/>' for i in range(3))
    return o + cap(t, "звуковий сигнал", HI, 156, 158, 9)


def p_panel(t):
    return dash(t, name="панель приладів")


def p_spidometr(t):
    return dash(t, "speedo", name="спідометр")


def p_tachometr(t):
    return dash(t, "tacho", name="тахометр")


def p_odometr(t):
    return dash(t, "odo", name="одометр: пробіг")


def p_konder(t):
    o = bg(t) + f'<rect x="76" y="50" width="160" height="64" rx="10" fill="{t.card}" stroke="{t.ink2}" stroke-width="2"/><text x="156" y="92" text-anchor="middle" font-size="22" font-weight="800" fill="{BLUE}">A/C</text>'
    o += "".join(f'<path d="M{x} 130 q 6 8 0 16" stroke="{BLUE}" stroke-width="3" fill="none"/>' for x in (130, 156, 182))
    return o + cap(t, "кондиціонер", BLUE, 156, 24, 9)


def p_klimat(t):
    o = bg(t) + f'<rect x="56" y="50" width="200" height="64" rx="10" fill="#15161A"/><text x="110" y="92" text-anchor="middle" font-size="22" font-weight="800" fill="{AMBER}">21.5°</text><text x="206" y="92" text-anchor="middle" font-size="18" font-weight="800" fill="{BLUE}">AUTO</text>'
    return o + cap(t, "задана температура в салоні", BLUE, 156, 146, 9)


def p_zamok(t):
    o = bg(t) + f'<rect x="110" y="36" width="92" height="110" rx="30" fill="{t.ink}"/>' + "".join(f'<circle cx="156" cy="{y}" r="12" fill="{grey(t)}"/>' for y in (66, 98, 128))
    o += f'<path d="M150 60 L150 56 Q156 50 162 56 L162 60 M148 60 L164 60 L164 72 L148 72 Z" stroke="{HI}" stroke-width="2" fill="{HI}"/>'
    return o + cap(t, "центральний замок", HI, 156, 20, 9)


def p_immob(t):
    o = bg(t) + f'<rect x="60" y="64" width="80" height="40" rx="20" fill="{t.ink}"/><rect x="140" y="78" width="70" height="12" rx="4" fill="{metal(t)}"/><circle cx="250" cy="84" r="24" fill="none" stroke="{GREEN}" stroke-width="3" stroke-dasharray="4 4"/>'
    return o + cap(t, "чип у ключі", GREEN, 100, 130, 9)


def p_zamok_zap(t):
    o = bg(t) + f'<circle cx="156" cy="84" r="46" fill="{grey(t)}"/><rect x="150" y="54" width="12" height="60" rx="4" fill="{t.ink}"/>'
    o += "".join(f'<text x="{156+64*math.cos(a)}" y="{88+64*math.sin(a)}" text-anchor="middle" font-size="11" font-weight="800" fill="{t.ink}">{n}</text>' for a, n in ((-2.4, "LOCK"), (-1.57, "ACC"), (-0.7, "ON"), (0.2, "START")))
    return o + cap(t, "замок запалювання", HI, 156, 160 - 2, 9)


def p_dat_doshch(t):
    o = bg(t) + f'<path d="M30 140 L60 30 L252 30 L282 140 Z" fill="#B5D3F2" opacity=".6"/><rect x="140" y="34" width="32" height="20" rx="6" fill="{HI}"/>' + "".join(f'<path d="M{x} {y} l -3 8" stroke="#5BA9E0" stroke-width="2.5"/>' for x, y in ((90, 70), (120, 100), (200, 80), (230, 110), (160, 120)))
    return o + cap(t, "датчик дощу і світла", HI, 156, 158, 9)


def p_vymykach(t):
    o = bg(t) + f'<rect x="120" y="40" width="72" height="90" rx="10" fill="{RED}"/><circle cx="156" cy="85" r="24" fill="#FFFFFF" opacity=".8"/><rect x="152" y="66" width="8" height="38" rx="3" fill="{t.ink}"/>'
    return o + cap(t, "вимикач маси", RED, 156, 156, 9)


def p_peredpusk(t):
    o = bg(t) + engine_box(t, 156, 80, 120, 70) + "".join(f'<path d="M{x} 46 q -8 -10 0 -18" stroke="{RED}" stroke-width="3" fill="none"/>' for x in (120, 150, 180))
    return o + f'<g transform="translate(262,40)" stroke="{BLUE}" stroke-width="3" stroke-linecap="round"><path d="M0 -14 L0 14 M-12 -7 L12 7 M-12 7 L12 -7"/></g>' + cap(t, "гріє двигун до пуску", RED, 156, 150, 9)


PICS = {
    "pidviska": ("Підвіска", p_pidviska),
    "makfer": ("Стійка Макферсон", p_makfer),
    "bahatovazh": ("Багатоважільна підвіска", p_bahatovazh),
    "torsion_balka": ("Торсіонна балка", p_torsion_balka),
    "pnevmo": ("Пневмопідвіска", p_pnevmo),
    "amort": ("Амортизатор", p_amort),
    "pruzhyna": ("Пружина", p_pruzhyna),
    "stab": ("Стабілізатор поперечної стійкості", p_stab),
    "sailent": ("Сайлентблок", p_sailent),
    "kulova": ("Кульова опора", p_kulova),
    "reika": ("Кермова рейка", p_reika),
    "kaster": ("Кастер", p_kaster),
    "kren": ("Крен кузова", p_kren),
    "shyna": ("Шина", p_shyna),
    "markuv": ("Маркування шини", p_markuv),
    "profil": ("Профіль шини", p_profil),
    "ind_nav": ("Індекс навантаження", p_indeks("індекс навантаження", "91")),
    "ind_shv": ("Індекс швидкості", p_indeks("індекс швидкості", "V")),
    "protektor": ("Протектор", ws("tread", "протектор")),
    "bokovyna": ("Боковина шини", ws("sidewall", "боковина")),
    "runflat": ("Шини RunFlat", p_runflat),
    "dysk": ("Диск колеса", p_dysk_kolesa),
    "param_dysk": ("Параметри диска", p_param_dysk),
    "tysk": ("Контроль тиску в шинах", p_tysk),
    "zymovi": ("Зимові шини", p_zymovi),
    "nypel": ("Ніпель", p_nypel),
    "stupytsia": ("Ступиця колеса", p_stupytsia),
    "dysbal": ("Дисбаланс коліс", p_dysbal),
    "halm_sys": ("Гальмівна система", p_halm_sys),
    "vak": ("Вакуумний підсилювач гальм", p_vak),
    "gol_tsyl": ("Головний гальмівний циліндр", p_gol_tsyl),
    "halm_rid": ("Гальмівна рідина", p_rid),
    "halm_dysk": ("Гальмівний диск", ws("disc", "гальмівний диск")),
    "vent_dysk": ("Вентильований диск", ws("vent", "вентильований диск")),
    "suport": ("Супорт", ws("caliper", "супорт")),
    "kolodky": ("Гальмівні колодки", ws("pads", "колодки")),
    "barab": ("Барабанне гальмо", p_bar),
    "barab_d": ("Гальмівний барабан", ws("drum", "барабан", drum=True)),
    "perehriv": ("Перегрів гальм", p_perehriv),
    "stoian_halm": ("Стоянкове гальмо", p_ehalm),
    "ruchne": ("Ручне гальмо", p_stoianka_halm),
    "autohold": ("Auto Hold", p_autohold),
    "ebd": ("EBD", p_ebd),
    "yuz": ("Юз", p_yuz),
    "shimi": ("Шимі", p_shimi),
    "eps": ("Електропідсилювач керма", p_supp_reika),
    "multikermo": ("Мультикермо", p_multikermo),
    "kerm_tyaha": ("Кермова тяга", p_kerm_tyaha),
    "vidbiinyk": ("Відбійник", p_vidb),
    "zalezhna": ("Залежна підвіска", p_zalezh(True)),
    "nezalezhna": ("Незалежна підвіска", p_zalezh(False)),
    # safety
    "esp": ("ESP", p_esp),
    "pbs": ("Протибуксувальна система", p_pbs),
    "zup_shliakh": ("Зупинний шлях", p_zup_shliakh),
    "chas_reak": ("Час реакції", p_chas_reak),
    "zanos": ("Занос", p_zanos),
    "zchep_shyn": ("Зчеплення шин з дорогою", p_zchep_shyn),
    "vtoma": ("Втома водія", p_vtoma),
    "remin": ("Ремінь безпеки", p_remin),
    "podushka": ("Подушка безпеки", p_podushka),
    "avtokrislo": ("Дитяче автокрісло", p_avtokrislo),
    "isofix": ("ISOFIX", p_isofix),
    "aeb": ("Автоматичне екстрене гальмування", p_aeb),
    "fcw": ("Попередження про зіткнення", p_poper_zit),
    "acc": ("Адаптивний круїз-контроль", p_acc),
    "ldw": ("Попередження про виїзд зі смуги", p_ldw),
    "lka": ("Утримання в смузі", p_lka),
    "bsm": ("Контроль сліпих зон", p_bsm),
    "rcta": ("Попередження про рух позаду", p_rcta),
    "tsr": ("Розпізнавання знаків", p_tsr),
    "ddm": ("Контроль уваги водія", p_ddm),
    "vykhid": ("Безпечний вихід", p_vykhid),
    "park": ("Асистент паркування", p_park),
    "ecall": ("eCall", p_ecall),
    "ncap": ("Euro NCAP", p_ncap),
    "aptechka": ("Аптечка", p_aptechka),
    "vohneg": ("Вогнегасник", p_vohneg),
    "parktronik": ("Парктронік", p_parktronik),
    "kamera": ("Камера заднього виду", p_kamera),
    "evakuator": ("Евакуатор", p_evakuator),
    "kruiz": ("Круїз-контроль", p_kruiz),
    "ess": ("Сигнал екстреного гальмування", p_ess),
    "auto_dalne": ("Автоматичне дальнє світло", p_auto_dalne),
    "navi": ("Супутникова навігація", p_navi),
    "gps": ("GPS", p_gps),
    # electrics
    "akum": ("Акумулятор", p_akum),
    "generator": ("Генератор", p_generator),
    "starter": ("Стартер", p_starter),
    "zapobizh": ("Запобіжник", p_zapobizh),
    "ecu": ("Блок керування двигуном", p_ecu),
    "obd": ("OBD-II", p_obd),
    "check": ("Check Engine", p_check),
    "kod": ("Код помилки", p_kod),
    "habar": ("Габаритні вогні", p_habar),
    "blyzhne": ("Ближнє світло", p_blyzhne),
    "dalne": ("Дальнє світло", p_dalne),
    "protytum": ("Протитуманні фари", p_protytum),
    "kseon": ("Ксенон", p_kseon),
    "led": ("Світлодіодні фари", p_led),
    "korektor": ("Коректор фар", p_korektor),
    "dvirnyky": ("Склоочисники", p_dvirnyky),
    "omyvach": ("Омивач лобового скла", p_omyvach),
    "bachok_om": ("Бачок омивача", p_bachok_om),
    "dzerkala": ("Дзеркала заднього виду", p_dzerkala),
    "sygnal": ("Звуковий сигнал", p_sygnal),
    "panel": ("Панель приладів", p_panel),
    "spidometr": ("Спідометр", p_spidometr),
    "tachometr": ("Тахометр", p_tachometr),
    "odometr": ("Одометр", p_odometr),
    "konder": ("Кондиціонер", p_konder),
    "klimat": ("Клімат-контроль", p_klimat),
    "zamok": ("Центральний замок", p_zamok),
    "immob": ("Іммобілайзер", p_immob),
    "zamok_zap": ("Замок запалювання", p_zamok_zap),
    "dat_doshch": ("Датчик дощу і світла", p_dat_doshch),
    "vymykach": ("Вимикач маси", p_vymykach),
    "peredpusk": ("Передпусковий підігрівач", p_peredpusk),
}
