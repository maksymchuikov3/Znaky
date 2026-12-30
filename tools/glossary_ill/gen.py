"""Own illustrations for «Словник водія» (textbook style, light + dark).

python3 tools/glossary_ill/gen.py out.html  → one <svg id=…_L/_D> per picture;
node tools/glossary_ill/shot.js out.html feature/car/src/main/assets/glossary  → PNG → WebP.
Everything is drawn here from scratch; no third-party images.
"""
import sys

W, H = 312, 170


class T:
    def __init__(s, dark):
        s.dark = dark
        s.grass = "#263229" if dark else "#DDEBD8"
        s.road = "#3B3E45" if dark else "#A3A8B0"
        s.walk = "#5A5650" if dark else "#E4DDD1"
        s.line = "#ECECEC"
        s.card = "#222428" if dark else "#FFFFFF"
        s.ink = "#EEEEF0" if dark else "#2B2D33"
        s.ink2 = "#A9ACB3" if dark else "#5A5E66"
        s.sky = "#1E2430" if dark else "#E9F0F8"
        s.ground = "#4A4D55" if dark else "#8E939B"
        s.body = "#8FA6D6" if dark else "#5B7BC0"


RED, GREEN, BLUE, AMBER, ORANGE, TEAL = "#E0566A", "#3FA08A", "#5B7BC0", "#E0A54E", "#E5793D", "#22A3A3"


def svg(t, inner):
    defs = "".join(
        f'<marker id="m{c[1:]}" markerWidth="8" markerHeight="8" refX="6" refY="4" orient="auto"><path d="M0,0 L8,4 L0,8z" fill="{c}"/></marker>'
        for c in (RED, GREEN, BLUE, AMBER, ORANGE, TEAL, t.line, t.ink)
    )
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W*3}" height="{H*3}" font-family="Inter,Roboto,sans-serif"><defs>{defs}</defs>{inner}</svg>'


def car(x, y, ang=0, col=BLUE, ln=40, wd=20):
    """Top-down car centred at x,y, pointing along ang (0 = to the right)."""
    return (f'<g transform="translate({x},{y}) rotate({ang})"><rect x="{-ln/2}" y="{-wd/2}" width="{ln}" height="{wd}" rx="5" fill="#F4F4F6" stroke="#00000022"/>'
            f'<rect x="{ln/2-15}" y="{-wd/2+3}" width="8" height="{wd-6}" rx="2" fill="{col}" opacity=".85"/>'
            f'<rect x="{-ln/2+4}" y="{-wd/2+4}" width="5" height="{wd-8}" rx="2" fill="{col}" opacity=".5"/></g>')


def tram(x, y):
    return f'<g transform="translate({x},{y})"><rect x="-40" y="-11" width="80" height="22" rx="6" fill="{AMBER}"/><rect x="-34" y="-6" width="68" height="12" rx="3" fill="#FFF4DF" opacity=".7"/></g>'


def ped(x, y, col=BLUE):
    return f'<g transform="translate({x},{y})"><circle r="4.5" fill="{col}"/><rect x="-4" y="5" width="8" height="12" rx="4" fill="{col}"/></g>'


def label(t, x, y, text, fill=None, ink=None, size=10):
    w = len(text) * size * 0.56 + 14
    fill = fill or t.card
    ink = ink or t.ink
    return (f'<rect x="{x-w/2}" y="{y-size*0.95}" width="{w}" height="{size*1.7}" rx="{size*0.85}" fill="{fill}" opacity=".95"/>'
            f'<text x="{x}" y="{y+size*0.3}" text-anchor="middle" font-size="{size}" font-weight="700" fill="{ink}">{text}</text>')


def arrow(d, col, dash=True, w=3):
    return f'<path d="{d}" stroke="{col}" stroke-width="{w}" fill="none" {"stroke-dasharray=\"6 4\"" if dash else ""} stroke-linecap="round" marker-end="url(#m{col[1:]})"/>'


def dim(x1, y1, x2, y2, col=AMBER, text=None, t=None, off=(0, -8)):
    out = f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{col}" stroke-width="2" marker-start="url(#m{col[1:]})" marker-end="url(#m{col[1:]})"/>'
    out = out.replace('marker-start', 'marker-start', 1)
    if text and t:
        out += label(t, (x1 + x2) / 2 + off[0], (y1 + y2) / 2 + off[1], text, fill=col, ink="#2B2416")
    return out


# ---------- top-down road (horizontal, right-hand traffic: lower half drives →) ----------
def road(t, top=40, bottom=130, lanes=2, centre="dash", edge=True, walks=False):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/>'
    if walks:
        out += f'<rect x="0" y="{top-18}" width="{W}" height="16" fill="{t.walk}"/><rect x="0" y="{bottom+2}" width="{W}" height="16" fill="{t.walk}"/>'
    out += f'<rect x="0" y="{top}" width="{W}" height="{bottom-top}" fill="{t.road}"/>'
    mid = (top + bottom) / 2
    if centre == "dash":
        out += f'<line x1="0" y1="{mid}" x2="{W}" y2="{mid}" stroke="{t.line}" stroke-width="2" stroke-dasharray="14 10"/>'
    elif centre == "solid":
        out += f'<line x1="0" y1="{mid}" x2="{W}" y2="{mid}" stroke="{t.line}" stroke-width="2.5"/>'
    if lanes == 4:
        for yy in ((top + mid) / 2, (mid + bottom) / 2):
            out += f'<line x1="0" y1="{yy}" x2="{W}" y2="{yy}" stroke="{t.line}" stroke-width="1.6" stroke-dasharray="10 12"/>'
    if edge:
        out += f'<line x1="0" y1="{top+3}" x2="{W}" y2="{top+3}" stroke="{t.line}" stroke-width="2"/><line x1="0" y1="{bottom-3}" x2="{W}" y2="{bottom-3}" stroke="{t.line}" stroke-width="2"/>'
    return out


def hatch(t, x, y, w, h, col):
    pid = f"h{col[1:]}{int(x)}{int(y)}"
    return (f'<defs><pattern id="{pid}" width="8" height="8" patternUnits="userSpaceOnUse" patternTransform="rotate(45)"><rect width="8" height="8" fill="{col}" opacity=".25"/><line x1="0" y1="0" x2="0" y2="8" stroke="{col}" stroke-width="2.4" opacity=".55"/></pattern></defs>'
            f'<rect x="{x}" y="{y}" width="{w}" height="{h}" fill="url(#{pid})" stroke="{col}" stroke-width="1.5"/>')


def p_uzbichchia(t):
    return (f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/>'
            f'<polygon points="70,10 242,10 300,160 12,160" fill="{t.road}"/>' + hatch(t, 0, 0, 0, 0, AMBER)[:0]
            + f'<defs><pattern id="hs" width="8" height="8" patternUnits="userSpaceOnUse" patternTransform="rotate(45)"><rect width="8" height="8" fill="{AMBER}" opacity=".28"/><line x1="0" y1="0" x2="0" y2="8" stroke="{AMBER}" stroke-width="2" opacity=".5"/></pattern></defs>'
            f'<polygon points="40,10 70,10 12,160 -20,160" fill="url(#hs)"/><polygon points="242,10 272,10 332,160 300,160" fill="url(#hs)"/>'
            f'<line x1="70" y1="10" x2="12" y2="160" stroke="{t.line}" stroke-width="3"/><line x1="242" y1="10" x2="300" y2="160" stroke="{t.line}" stroke-width="3"/>'
            f'<line x1="156" y1="10" x2="156" y2="160" stroke="{t.line}" stroke-width="2.5" stroke-dasharray="12 10"/>'
            + car(273, 112, -69, GREEN) + ped(36, 100) + car(127, 80, -90)
            + label(t, 156, 140, "Проїзна частина") + label(t, 37, 28, "Узбіччя", AMBER, "#2B2416") + label(t, 275, 28, "Узбіччя", AMBER, "#2B2416"))


def p_proizna(t):
    return road(t, 30, 140, walks=False) + hatch(t, 0, 30, W, 110, BLUE)[:0] + f'<rect x="0" y="30" width="{W}" height="110" fill="{BLUE}" opacity=".18"/>' + car(80, 110) + car(220, 60, 180, GREEN) + label(t, 156, 86, "Проїзна частина", BLUE, "#FFFFFF")


def p_smuga(t):
    return road(t, 25, 145, lanes=4) + f'<rect x="0" y="115" width="{W}" height="30" fill="{AMBER}" opacity=".3"/>' + car(110, 130) + car(200, 100, 0, GREEN) + car(80, 40, 180, ORANGE) + label(t, 250, 130, "Смуга руху", AMBER, "#2B2416")


def p_rozdil(t):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="0" y="18" width="{W}" height="54" fill="{t.road}"/><rect x="0" y="98" width="{W}" height="54" fill="{t.road}"/>'
    out += f'<line x1="0" y1="45" x2="{W}" y2="45" stroke="{t.line}" stroke-width="2" stroke-dasharray="14 10"/><line x1="0" y1="125" x2="{W}" y2="125" stroke="{t.line}" stroke-width="2" stroke-dasharray="14 10"/>'
    out += f'<rect x="0" y="72" width="{W}" height="26" fill="{GREEN}" opacity=".35"/>' + car(90, 58, 180, ORANGE) + car(200, 112) + label(t, 156, 85, "Розділювальна смуга", GREEN, "#FFFFFF")
    return out


def cross_base(t):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="0" y="55" width="{W}" height="60" fill="{t.road}"/><rect x="126" y="0" width="60" height="{H}" fill="{t.road}"/>'
    out += f'<line x1="0" y1="85" x2="118" y2="85" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/><line x1="194" y1="85" x2="{W}" y2="85" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/>'
    out += f'<line x1="156" y1="0" x2="156" y2="48" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/><line x1="156" y1="122" x2="156" y2="{H}" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/>'
    return out


def p_perekhrestia(t):
    return cross_base(t) + f'<rect x="126" y="55" width="60" height="60" fill="{AMBER}" opacity=".35"/>' + car(60, 100) + car(170, 145, -90, GREEN) + arrow("M82 100 L112 100", BLUE) + label(t, 156, 30, "Перехрестя", AMBER, "#2B2416")


def p_obgin(t):
    return road(t, 45, 125, centre="dash") + car(140, 105, 0, ORANGE) + car(250, 66, 180, t.ink2)[:0] + arrow("M50 105 C 95 105, 105 66, 150 66 S 210 105, 240 105", GREEN) + car(40, 105) + label(t, 156, 30, "виїзд на зустрічну смугу", GREEN, "#FFFFFF") + label(t, 140, 140, "обганяють", ORANGE, "#2B2416")


def p_vyperedzhennia(t):
    return road(t, 25, 145, lanes=4, centre="solid") + car(150, 100, 0, ORANGE) + arrow("M40 130 L 250 130", GREEN) + car(60, 130) + label(t, 156, 160 - 2, "швидше за попутного, без виїзду на зустрічну", GREEN, "#FFFFFF", 9)


def p_dystantsia(t):
    return road(t, 45, 125) + car(70, 105) + car(230, 105, 0, ORANGE) + dim(92, 88, 208, 88, AMBER, "безпечна дистанція", t, (0, -16))


def p_interval(t):
    return road(t, 25, 145, lanes=4) + car(150, 130) + car(150, 100, 0, ORANGE) + dim(200, 120, 200, 110, AMBER) + label(t, 252, 115, "інтервал", AMBER, "#2B2416")


def p_perekhid(t):
    zebra = "".join(f'<rect x="136" y="{y}" width="40" height="7" fill="{t.line}"/>' for y in range(46, 126, 13))
    return road(t, 40, 130, walks=True) + zebra + ped(156, 70) + car(70, 108) + label(t, 156, 158, "Пішохідний перехід", BLUE, "#FFFFFF")


def p_ostrivets(t):
    zebra = "".join(f'<rect x="136" y="{y}" width="40" height="7" fill="{t.line}"/>' for y in list(range(34, 74, 13)) + list(range(100, 140, 13)))
    return road(t, 30, 140, centre=None, walks=True) + zebra + f'<rect x="126" y="76" width="60" height="18" rx="9" fill="{GREEN}" opacity=".8"/>' + ped(156, 74, "#FFFFFF") + car(60, 120) + car(250, 50, 180, ORANGE) + label(t, 240, 85, "острівець безпеки", GREEN, "#FFFFFF", 9)


def p_trotuar(t):
    return road(t, 40, 130, walks=True) + f'<rect x="0" y="132" width="{W}" height="16" fill="{AMBER}" opacity=".45"/>' + ped(90, 128) + ped(200, 128, GREEN) + car(150, 108) + label(t, 156, 160, "Тротуар", AMBER, "#2B2416")


def p_kraine(t):
    return road(t, 25, 145, lanes=4) + f'<rect x="0" y="115" width="{W}" height="27" fill="{GREEN}" opacity=".25"/>' + car(150, 129) + label(t, 156, 160, "крайнє праве положення", GREEN, "#FFFFFF") + label(t, 156, 12, "крайнє ліве — біля осьової", BLUE, "#FFFFFF")[:0]


def p_perestr(t):
    return road(t, 25, 145, lanes=4) + arrow("M60 129 C 120 129, 130 101, 190 101", GREEN) + car(48, 129) + car(240, 129, 0, ORANGE) + car(210, 101, 0, t.ink2)[:0] + label(t, 156, 160, "зі смуги на сусідню смугу", GREEN, "#FFFFFF")


def p_halm(t):
    marks = f'<path d="M100 98 L210 98 M100 112 L210 112" stroke="#16171A" stroke-opacity=".5" stroke-width="4"/>'
    return road(t, 45, 125) + marks + car(232, 105) + f'<line x1="100" y1="80" x2="100" y2="130" stroke="{RED}" stroke-width="2" stroke-dasharray="3 3"/>' + dim(100, 140, 212, 140, RED, None) + label(t, 156, 155, "гальмовий шлях", RED, "#FFFFFF") + label(t, 100, 30, "натиснув гальмо", t.card, t.ink, 9)


def p_tramvai(t):
    rails = "".join(f'<line x1="0" y1="{y}" x2="{W}" y2="{y}" stroke="#9A8F7A" stroke-width="2.5"/>' for y in (77, 93))
    return road(t, 30, 140, centre=None) + f'<rect x="0" y="72" width="{W}" height="26" fill="{AMBER}" opacity=".25"/>' + rails + tram(200, 85) + car(70, 120) + car(250, 48, 180, GREEN) + label(t, 80, 85, "трамвайна колія", AMBER, "#2B2416", 9)


def p_velosmuga(t):
    bike = f'<g transform="translate(150,128)"><circle cx="-8" cy="0" r="5" fill="none" stroke="{GREEN}" stroke-width="2"/><circle cx="8" cy="0" r="5" fill="none" stroke="{GREEN}" stroke-width="2"/><path d="M-8 0 L0 -7 L8 0 M0 -7 L-2 -12" stroke="{GREEN}" stroke-width="2" fill="none"/></g>'
    return road(t, 25, 145) + f'<rect x="0" y="118" width="{W}" height="24" fill="{GREEN}" opacity=".3"/><line x1="0" y1="117" x2="{W}" y2="117" stroke="{t.line}" stroke-width="2"/>' + bike + car(70, 98) + label(t, 250, 130, "велосмуга", GREEN, "#FFFFFF")


def p_pereizd(t):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="126" y="0" width="60" height="{H}" fill="{t.road}"/><rect x="0" y="70" width="{W}" height="30" fill="#8A7F6C" opacity=".55"/>'
    out += "".join(f'<rect x="{x}" y="70" width="6" height="30" fill="#6B5E49"/>' for x in range(4, W, 16))
    out += f'<line x1="0" y1="78" x2="{W}" y2="78" stroke="#C9C9C9" stroke-width="2.5"/><line x1="0" y1="92" x2="{W}" y2="92" stroke="#C9C9C9" stroke-width="2.5"/>'
    out += f'<rect x="132" y="118" width="54" height="5" rx="2" fill="{RED}"/><rect x="146" y="118" width="8" height="5" fill="#FFFFFF"/><rect x="162" y="118" width="8" height="5" fill="#FFFFFF"/>'
    out += car(156, 148, -90) + label(t, 60, 40, "залізничний переїзд", AMBER, "#2B2416", 9) + label(t, 245, 122, "шлагбаум", RED, "#FFFFFF", 9)
    return out


def p_avtomag(t):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="0" y="14" width="{W}" height="60" fill="{t.road}"/><rect x="0" y="96" width="{W}" height="60" fill="{t.road}"/><rect x="0" y="74" width="{W}" height="22" fill="{GREEN}" opacity=".35"/>'
    out += f'<line x1="0" y1="44" x2="{W}" y2="44" stroke="{t.line}" stroke-width="1.8" stroke-dasharray="12 10"/><line x1="0" y1="126" x2="{W}" y2="126" stroke="{t.line}" stroke-width="1.8" stroke-dasharray="12 10"/>'
    out += f'<line x1="0" y1="85" x2="{W}" y2="85" stroke="#C9CCD2" stroke-width="3"/>'
    out += car(70, 111) + car(190, 141, 0, GREEN) + car(240, 29, 180, ORANGE) + car(110, 59, 180)
    out += f'<g transform="translate(276,85)"><rect x="-17" y="-12" width="34" height="24" rx="4" fill="#2E8B57"/><path d="M-9 8 Q0 -14 9 8" stroke="#FFF" stroke-width="2.2" fill="none"/><line x1="0" y1="8" x2="0" y2="-4" stroke="#FFF" stroke-width="2"/></g>'
    return out + label(t, 130, 85, "окремі проїзні частини, без перехресть", t.card, t.ink, 9)


# ---------- side view kit ----------
def side_scene(t):
    return f'<rect width="{W}" height="{H}" rx="14" fill="{t.sky}"/><rect x="0" y="134" width="{W}" height="36" fill="{t.ground}" opacity=".35"/><line x1="0" y1="134" x2="{W}" y2="134" stroke="{t.ink2}" stroke-width="1.5"/>'


BODIES = {
    # outline from rear (x=56) to front (x=256), ground at 134, wheels at 92 and 222
    "sedan": "M56 108 Q56 96 70 94 L104 92 L132 68 Q140 62 156 62 L196 62 Q206 62 214 70 L234 90 Q256 94 258 106 L258 118 L56 118 Z",
    "hatch": "M72 106 L76 76 Q80 64 96 64 L172 64 Q184 64 194 72 L220 90 Q250 94 252 106 L252 118 L70 118 Z",
    "wagon": "M54 106 L56 72 Q58 62 72 62 L190 62 Q200 62 208 70 L230 90 Q256 94 258 106 L258 118 L54 118 Z",
    "lift": "M56 106 Q58 98 70 94 L92 86 L132 66 Q140 62 156 62 L196 62 Q206 62 214 70 L234 90 Q256 94 258 106 L258 118 L56 118 Z",
    "coupe": "M56 108 Q56 98 72 95 L112 90 L144 68 Q152 64 166 64 L192 66 L226 90 Q256 94 258 106 L258 118 L56 118 Z",
    "fast": "M56 106 Q58 99 72 96 L132 66 Q142 62 160 62 L190 64 L226 90 Q256 94 258 106 L258 118 L56 118 Z",
    "pickup": "M48 92 L134 92 L136 64 Q138 58 148 58 L190 58 Q200 58 206 66 L226 88 Q256 92 258 106 L258 118 L48 118 Z",
    "minivan": "M58 106 L60 64 Q62 52 80 52 L188 52 Q200 52 212 64 L240 92 Q258 96 258 108 L258 118 L58 118 Z",
    "suv": "M54 104 L56 66 Q58 56 72 56 L188 56 Q200 56 208 64 L232 86 Q258 90 258 104 L258 120 L54 120 Z",
}


def side_car(t, kind="sedan", col=None, wy=120, rear=92, front=222, r=15, ghost=False):
    col = col or t.body
    op = ' opacity=".35"' if ghost else ""
    d = BODIES[kind]
    wins = {
        "hatch": "M84 70 L170 70 Q180 70 188 77 L206 90 L84 90 Z",
        "wagon": "M64 68 L186 68 Q194 68 200 75 L216 90 L64 90 Z",
        "minivan": "M68 58 L186 58 Q196 58 204 66 L226 90 L68 90 Z",
        "suv": "M64 62 L186 62 Q194 62 200 68 L222 88 L64 88 Z",
    }
    win = f'<path d="{wins.get(kind, "M140 68 L196 68 Q204 68 210 74 L226 90 L134 90 Z")}" fill="#FFFFFF" opacity=".45"/>'
    win += '<line x1="140" y1="66" x2="140" y2="116" stroke="#000" stroke-opacity=".12" stroke-width="2"/>'
    if kind == "pickup":
        win = '<path d="M142 64 L192 64 L214 88 L142 88 Z" fill="#FFFFFF" opacity=".45"/><rect x="50" y="92" width="84" height="6" fill="#000" opacity=".15"/>'
    wheels = "".join(f'<circle cx="{x}" cy="{wy}" r="{r}" fill="{t.ink}"/><circle cx="{x}" cy="{wy}" r="{r*0.45}" fill="#C9CCD2"/>' for x in (rear, front))
    return f'<g{op}><path d="{d}" fill="{col}"/>{win}{wheels}</g>'


def p_body(kind, name):
    def f(t):
        return side_scene(t) + side_car(t, kind) + label(t, 156, 24, name, t.card, t.ink, 11)
    return f


def p_klirens(t):
    return side_scene(t) + side_car(t, "suv", wy=118) + dim(156, 134, 156, 122, AMBER) + label(t, 156, 152, "кліренс", AMBER, "#2B2416")


def p_baza(t):
    return side_scene(t) + side_car(t) + f'<line x1="92" y1="96" x2="92" y2="150" stroke="{AMBER}" stroke-dasharray="3 3"/><line x1="222" y1="96" x2="222" y2="150" stroke="{AMBER}" stroke-dasharray="3 3"/>' + dim(92, 148, 222, 148, AMBER) + label(t, 156, 30, "колісна база", AMBER, "#2B2416")


def p_zvys(front):
    def f(t):
        x1, x2 = (222, 258) if front else (56, 92)
        name = "передній звис" if front else "задній звис"
        return side_scene(t) + side_car(t) + f'<line x1="{x1}" y1="100" x2="{x1}" y2="152" stroke="{AMBER}" stroke-dasharray="3 3"/><line x1="{x2}" y1="100" x2="{x2}" y2="152" stroke="{AMBER}" stroke-dasharray="3 3"/>' + dim(x1, 148, x2, 148, AMBER) + label(t, 156, 30, name, AMBER, "#2B2416")
    return f


def p_kut(front):
    def f(t):
        if front:
            line = f'<line x1="222" y1="134" x2="290" y2="106" stroke="{RED}" stroke-width="2.5"/>'
            arc = f'<path d="M270 134 A48 48 0 0 0 266 116" stroke="{RED}" fill="none" stroke-width="2"/>'
            name = "кут в'їзду"
        else:
            line = f'<line x1="92" y1="134" x2="24" y2="106" stroke="{RED}" stroke-width="2.5"/>'
            arc = f'<path d="M44 134 A48 48 0 0 1 48 116" stroke="{RED}" fill="none" stroke-width="2"/>'
            name = "кут з'їзду"
        return side_scene(t) + side_car(t, "suv", wy=118) + line + arc + label(t, 156, 30, name, RED, "#FFFFFF")
    return f


# ---------- systems ----------
def p_abs(t):
    return (f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="10" y="22" width="140" height="126" rx="6" fill="{t.road}"/><rect x="162" y="22" width="140" height="126" rx="6" fill="{t.road}"/>'
            f'<line x1="80" y1="26" x2="80" y2="144" stroke="{t.line}" stroke-width="2" stroke-dasharray="9 8"/><line x1="232" y1="26" x2="232" y2="144" stroke="{t.line}" stroke-width="2" stroke-dasharray="9 8"/>'
            f'<rect x="34" y="34" width="22" height="14" rx="3" fill="{ORANGE}"/><rect x="186" y="34" width="22" height="14" rx="3" fill="{ORANGE}"/>'
            f'<path d="M41 132 L41 70 M53 132 L53 70" stroke="#16171A" stroke-opacity=".55" stroke-width="3"/>'
            + arrow("M47 128 L47 58", RED) + car(47, 78, -90) + f'<text x="62" y="62" font-size="18" fill="{RED}" font-weight="700">✕</text>'
            + arrow("M197 134 C197 100, 228 92, 226 52", GREEN) + car(219, 82, -80)
            + label(t, 80, 160, "без ABS: колеса в юзі", RED, "#FFFFFF", 9) + label(t, 232, 160, "з ABS: авто кермується", GREEN, "#FFFFFF", 9))


def p_slipa(t):
    zone = f'<path d="M150 70 L120 36 L60 36 L60 66 Z" fill="{RED}" opacity=".35"/><path d="M150 100 L120 134 L60 134 L60 104 Z" fill="{RED}" opacity=".35"/>'
    mir = f'<path d="M150 70 L40 54 L40 70 Z" fill="{GREEN}" opacity=".25"/><path d="M150 100 L40 116 L40 100 Z" fill="{GREEN}" opacity=".25"/>'
    return road(t, 20, 150, lanes=4, centre="dash") + mir + zone + car(172, 85, 0, BLUE, 44, 22) + car(95, 120, 0, ORANGE) + label(t, 90, 160, "сліпа зона", RED, "#FFFFFF") + label(t, 230, 160, "видно в дзеркалі", GREEN, "#FFFFFF", 9)


def p_povert(over):
    def f(t):
        out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><path d="M20 160 Q 40 40 300 30" stroke="{t.road}" stroke-width="54" fill="none"/><path d="M20 160 Q 40 40 300 30" stroke="{t.line}" stroke-width="2" stroke-dasharray="10 9" fill="none"/>'
        out += arrow("M70 78 Q 120 40 230 32", GREEN, True, 2.5)
        if over:
            out += arrow("M70 78 Q 90 50 70 30", RED) + car(64, 88, -40) + label(t, 210, 120, "заносить задню вісь", RED, "#FFFFFF")
        else:
            out += arrow("M70 78 Q 140 70 200 100", RED) + car(64, 88, -40) + label(t, 210, 130, "авто «виносить» назовні", RED, "#FFFFFF")
        return out
    return f


def p_akva(t):
    out = side_scene(t) + f'<path d="M0 128 Q 80 122 160 126 T {W} 126 L {W} 134 L 0 134 Z" fill="{BLUE}" opacity=".5"/>'
    out += f'<circle cx="156" cy="96" r="34" fill="{t.ink}"/><circle cx="156" cy="96" r="15" fill="#C9CCD2"/>'
    out += f'<path d="M110 134 L124 124 Q 150 130 186 132 L186 134 Z" fill="{BLUE}"/>' + arrow("M60 112 L114 128", BLUE, False, 2.5)
    out += label(t, 156, 24, "шина «спливає» на клині води", BLUE, "#FFFFFF") + label(t, 250, 152, "немає контакту", RED, "#FFFFFF", 9)
    return out


def p_rozval(t):
    out = side_scene(t) + f'<rect x="96" y="72" width="120" height="10" rx="5" fill="{t.ink2}"/>'
    for cx, a in ((86, -8), (226, 8)):
        out += f'<g transform="translate({cx},100) rotate({a})"><rect x="-10" y="-34" width="20" height="68" rx="7" fill="{t.ink}"/></g>'
    out += f'<line x1="86" y1="60" x2="86" y2="140" stroke="{AMBER}" stroke-dasharray="3 3"/><line x1="226" y1="60" x2="226" y2="140" stroke="{AMBER}" stroke-dasharray="3 3"/>'
    return out + label(t, 156, 24, "розвал: нахил коліс, вид спереду", AMBER, "#2B2416")


def p_skhodzh(t):
    out = f'<rect width="{W}" height="{H}" rx="14" fill="{t.sky}"/><rect x="96" y="30" width="120" height="110" rx="20" fill="{t.body}" opacity=".25"/>'
    for cx, cy, a in ((90, 52, 6), (222, 52, -6), (90, 118, 0), (222, 118, 0)):
        out += f'<g transform="translate({cx},{cy}) rotate({a+90})"><rect x="-17" y="-7" width="34" height="14" rx="5" fill="{t.ink}"/></g>'
    out += arrow("M156 152 L156 118", t.ink, False, 2) + label(t, 196, 140, "напрям руху", t.card, t.ink, 8) + label(t, 156, 18, "сходження: передні колеса злегка «досередини»", AMBER, "#2B2416", 9)
    return out


def p_dvi_sec(t):
    post = f'<rect x="200" y="20" width="6" height="40" fill="{t.ink2}"/><rect x="194" y="14" width="18" height="10" rx="3" fill="{AMBER}"/>'
    return road(t, 60, 140) + post + car(230, 120, 0, ORANGE) + car(120, 120) + arrow("M230 46 L230 90", AMBER, True, 2)[:0] + label(t, 203, 46, "1", t.card, t.ink)[:0] + label(t, 156, 44, "орієнтир: «раз-два» між машинами", AMBER, "#2B2416", 9) + dim(142, 100, 208, 100, GREEN, None) + label(t, 175, 158, "≥ 2 секунди", GREEN, "#FFFFFF")


# ---------- wave 1: ПДР terms (labels only repeat what the verbatim definition says) ----------
def sign_yield(x, y, s=24):
    """Sign 2.1 «Дати дорогу» on a post."""
    h = s * 0.87
    return (f'<g transform="translate({x},{y})"><line x1="0" y1="0" x2="0" y2="24" stroke="#8E939B" stroke-width="2.5"/>'
            f'<polygon points="{-s/2},{-h} {s/2},{-h} 0,0" fill="#FFFFFF" stroke="#D2343F" stroke-width="4" stroke-linejoin="round"/></g>')


def sign_main(x, y, s=13):
    """Sign 2.3 «Головна дорога» on a post."""
    return (f'<g transform="translate({x},{y})"><line x1="0" y1="{s}" x2="0" y2="{s+22}" stroke="#8E939B" stroke-width="2.5"/>'
            f'<rect x="{-s}" y="{-s}" width="{2*s}" height="{2*s}" transform="rotate(45)" fill="#FFFFFF" stroke="#2B2D33" stroke-width="1"/>'
            f'<rect x="{-s*0.62}" y="{-s*0.62}" width="{1.24*s}" height="{1.24*s}" transform="rotate(45)" fill="#F2C230"/></g>')


def t_junction(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="0" y="30" width="{W}" height="62" fill="{t.road}"/><rect x="128" y="92" width="56" height="{H}" fill="{t.road}"/>'
    o += f'<line x1="0" y1="61" x2="{W}" y2="61" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/><line x1="156" y1="96" x2="156" y2="{H}" stroke="{t.line}" stroke-width="2" stroke-dasharray="10 8"/>'
    return o + f'<line x1="156" y1="98" x2="184" y2="98" stroke="{t.line}" stroke-width="3" stroke-dasharray="5 4"/>'


def p_daty(t):
    return (t_junction(t) + car(170, 124, -90) + car(70, 77, 0, GREEN) + arrow("M94 77 L 250 77", GREEN) + sign_yield(204, 118)
            + label(t, 252, 142, "дати дорогу", BLUE, "#FFFFFF") + label(t, 64, 108, "має перевагу", GREEN, "#FFFFFF"))


def p_holovna(t):
    return (t_junction(t) + f'<rect x="0" y="30" width="{W}" height="62" fill="{AMBER}" opacity=".16"/>' + car(170, 128, -90) + car(80, 77, 0, GREEN)
            + sign_main(40, 112) + label(t, 236, 18, "головна дорога", AMBER, "#2B2416") + label(t, 250, 140, "другорядна", t.card, t.ink))


def p_perevaha(t):
    return (cross_base(t) + car(60, 100, 0, GREEN) + arrow("M84 100 L 280 100", GREEN) + car(170, 150, -90) + f'<line x1="132" y1="122" x2="184" y2="122" stroke="{RED}" stroke-width="3"/>'
            + label(t, 66, 132, "перевага", GREEN, "#FFFFFF") + label(t, 250, 140, "чекає", t.card, t.ink))


def wheel(t, x, y=120, r=13):
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="{t.ink}"/><circle cx="{x}" cy="{y}" r="{r*0.45}" fill="#C9CCD2"/>'


def bus(t, x0=40, ln=230, h=74, col=None, seats=None):
    col = col or t.body
    o = f'<rect x="{x0}" y="{120-h}" width="{ln}" height="{h-6}" rx="10" fill="{col}"/>'
    o += "".join(f'<rect x="{x}" y="{126-h}" width="{30 if ln > 150 else 22}" height="22" rx="3" fill="#FFFFFF" opacity=".5"/>' for x in range(x0 + 12, x0 + ln - 40, 38 if ln > 150 else 30))
    o += f'<rect x="{x0+ln-30}" y="{126-h}" width="24" height="{h-20}" rx="3" fill="#FFFFFF" opacity=".55"/>'
    return o + wheel(t, x0 + 40) + wheel(t, x0 + ln - 42)


def p_lehkovyi(t):
    return side_scene(t) + side_car(t) + label(t, 156, 26, "до 9 місць з водієм", BLUE, "#FFFFFF")


def p_avtobus(t):
    return side_scene(t) + bus(t) + label(t, 156, 24, "понад 9 місць з водієм", BLUE, "#FFFFFF")


def p_mikroavtobus(t):
    return side_scene(t) + bus(t, 76, 160, 62, GREEN) + label(t, 156, 30, "до 17 місць з водієм", GREEN, "#FFFFFF")


def truck(t, x0=40, cab=None, body=None):
    cab, body = cab or ORANGE, body or t.ground
    o = f'<rect x="{x0}" y="58" width="150" height="60" rx="5" fill="{body}"/>'
    o += f'<path d="M{x0+156} 118 L{x0+156} 66 Q{x0+156} 60 {x0+164} 60 L{x0+190} 60 Q{x0+200} 60 {x0+204} 72 L{x0+212} 92 L{x0+212} 118 Z" fill="{cab}"/>'
    o += f'<path d="M{x0+170} 66 L{x0+192} 66 L{x0+200} 86 L{x0+170} 86 Z" fill="#FFFFFF" opacity=".55"/>'
    return o + wheel(t, x0 + 34) + wheel(t, x0 + 64) + wheel(t, x0 + 184)


def p_vantazhnyi(t):
    return side_scene(t) + truck(t, 46) + label(t, 156, 30, "перевезення вантажів", ORANGE, "#2B2416")


def p_avtopoizd(t):
    o = side_scene(t) + truck(t, 96)
    o += f'<rect x="6" y="64" width="80" height="54" rx="5" fill="{t.body}"/>' + wheel(t, 30) + wheel(t, 60)
    o += f'<line x1="86" y1="110" x2="98" y2="110" stroke="{t.ink}" stroke-width="4"/>'
    return o + label(t, 46, 46, "причіп", BLUE, "#FFFFFF") + label(t, 92, 152, "зчіпний пристрій", AMBER, "#2B2416")


def p_prychip(t):
    o = side_scene(t) + f'<g transform="translate(70,0)">{side_car(t)}</g>'
    o += f'<rect x="20" y="92" width="74" height="22" rx="4" fill="{GREEN}"/><line x1="94" y1="110" x2="128" y2="112" stroke="{t.ink}" stroke-width="3"/>' + wheel(t, 56, 120, 12)
    return o + label(t, 56, 70, "причіп", GREEN, "#FFFFFF")


def p_buksyr(t):
    o = side_scene(t) + f'<g transform="translate(-20,52) scale(.6)">{side_car(t, "hatch", GREEN)}</g>' + f'<g transform="translate(132,52) scale(.6)">{side_car(t, "suv")}</g>'
    o += f'<path d="M136 116 Q 150 126 166 116" stroke="{AMBER}" stroke-width="3" fill="none"/>'
    return o + label(t, 156, 26, "буксирування", AMBER, "#2B2416") + label(t, 152, 152, "гнучке зчеплення", t.card, t.ink, 9)


def two_wheeler(t, col, moto=True):
    o = wheel(t, 96, 116, 18) + wheel(t, 214, 116, 18)
    if moto:
        o += f'<path d="M96 116 L130 90 L190 88 L214 116" stroke="{t.ink2}" stroke-width="5" fill="none"/>'
        o += f'<path d="M122 92 Q150 70 186 80 L196 92 L124 96 Z" fill="{col}"/><rect x="130" y="96" width="44" height="18" rx="5" fill="{t.ground}"/>'
        o += f'<path d="M214 116 L204 64 L216 62" stroke="{t.ink}" stroke-width="4" fill="none"/>'
    else:
        o += f'<path d="M96 116 L140 78 L196 78 L214 116 M140 78 L156 116 L196 78 M134 70 L148 70 M196 78 L192 62 L204 60" stroke="{col}" stroke-width="4" fill="none" stroke-linejoin="round"/>'
    return o


def p_motocykl(t):
    return side_scene(t) + two_wheeler(t, BLUE) + label(t, 156, 30, "двигун від 50 см³", BLUE, "#FFFFFF")


def p_moped(t):
    return side_scene(t) + two_wheeler(t, GREEN) + label(t, 156, 30, "до 50 см³ або електро до 4 кВт", GREEN, "#FFFFFF", 9)


def p_velosyped(t):
    return side_scene(t) + two_wheeler(t, GREEN, False) + label(t, 156, 30, "рух мускульною силою людини", GREEN, "#FFFFFF", 9)


def bike_icon(x, y, col):
    return f'<g transform="translate({x},{y})"><circle cx="-8" cy="0" r="5" fill="none" stroke="{col}" stroke-width="2"/><circle cx="8" cy="0" r="5" fill="none" stroke="{col}" stroke-width="2"/><path d="M-8 0 L0 -7 L8 0 M0 -7 L-2 -12" stroke="{col}" stroke-width="2" fill="none"/></g>'


def p_velodorizhka(t):
    o = road(t, 22, 92) + f'<rect x="0" y="96" width="{W}" height="22" fill="{t.walk}"/><rect x="0" y="124" width="{W}" height="24" fill="{GREEN}" opacity=".45"/>'
    o += car(80, 74) + ped(240, 100) + bike_icon(150, 140, "#FFFFFF")
    return o + label(t, 250, 136, "велодоріжка", GREEN, "#FFFFFF") + label(t, 60, 108, "тротуар", t.card, t.ink, 9)


def p_velopereizd(t):
    sq = "".join(f'<rect x="{x}" y="{y}" width="7" height="7" fill="{t.line}"/>' for x in (130, 176) for y in range(42, 128, 12))
    return road(t, 40, 130, walks=True) + sq + bike_icon(156, 70, GREEN) + car(66, 108) + label(t, 156, 158, "велосипедний переїзд", GREEN, "#FFFFFF")


def p_pishdorizhka(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><path d="M-10 120 Q 120 60 330 90" stroke="{t.walk}" stroke-width="24" fill="none"/>'
    return o + ped(120, 74) + ped(200, 70, GREEN) + label(t, 156, 150, "пішохідна доріжка", AMBER, "#2B2416")


def clock(x, y, col, t):
    return f'<g transform="translate({x},{y})"><circle r="16" fill="{t.card}" stroke="{col}" stroke-width="3"/><path d="M0 -9 L0 0 L7 4" stroke="{t.ink}" stroke-width="2.5" fill="none" stroke-linecap="round"/></g>'


def p_zupynka(t):
    return road(t, 40, 130, walks=True) + car(150, 112) + clock(150, 70, GREEN, t) + label(t, 156, 158, "зупинка: до 5 хв", GREEN, "#FFFFFF")


def p_stoianka(t):
    return road(t, 40, 130, walks=True) + car(150, 112) + clock(150, 70, BLUE, t) + label(t, 156, 158, "стоянка: понад 5 хв", BLUE, "#FFFFFF")


def lamps(x, y, ang, sides):
    """Amber turn signals on a top-down car (sides: 'L', 'R' or 'LR')."""
    o = ""
    for s in sides:
        dy = -11 if s == "L" else 11
        for dx in (-19, 19):
            o += f'<circle cx="{dx}" cy="{dy}" r="4.5" fill="#F2A23A"/><circle cx="{dx}" cy="{dy}" r="8" fill="#F2A23A" opacity=".3"/>'
    return f'<g transform="translate({x},{y}) rotate({ang})">{o}</g>'


def p_avariyka(t):
    return road(t, 40, 130) + car(150, 108) + lamps(150, 108, 0, "LR") + label(t, 156, 24, "усі покажчики блимають разом", AMBER, "#2B2416", 9)


def p_pokazhchyky(t):
    return road(t, 25, 145, lanes=4) + car(70, 129) + lamps(70, 129, 0, "L") + arrow("M96 129 C 150 129, 160 101, 220 101", GREEN) + label(t, 200, 160, "сигнал перед перестроюванням", AMBER, "#2B2416", 9)


def tri(x, y, s=16):
    return f'<polygon points="{x-s/2},{y} {x+s/2},{y} {x},{y-s*0.9}" fill="none" stroke="{RED}" stroke-width="3" stroke-linejoin="round"/>'


def p_znak_avar(t):
    return (road(t, 40, 130) + car(250, 108) + lamps(250, 108, 0, "LR") + tri(80, 116) + dim(84, 92, 228, 92, RED)
            + label(t, 156, 24, "не ближче 20 м у населеному пункті, 40 м — поза ним", RED, "#FFFFFF", 8))


def p_vymush(t):
    o = road(t, 30, 120) + f'<rect x="0" y="120" width="{W}" height="36" fill="{t.walk}"/>'
    return o + car(200, 132, 0) + lamps(200, 132, 0, "LR") + tri(90, 140) + car(80, 96, 0, GREEN) + label(t, 200, 18, "технічна несправність", RED, "#FFFFFF", 9)


def p_povorot(t):
    return (cross_base(t) + f'<rect x="0" y="85" width="126" height="30" fill="{GREEN}" opacity=".25"/>' + car(70, 100) + lamps(70, 100, 0, "R")
            + arrow("M94 100 Q 140 100, 140 150", GREEN) + label(t, 66, 34, "крайнє праве положення", GREEN, "#FFFFFF", 9))


def p_rozvorot(t):
    return road(t, 40, 130) + car(70, 108) + arrow("M94 108 L 200 108 Q 250 108, 250 85 Q 250 62, 200 62 L 120 62", GREEN) + label(t, 156, 152, "розворот", GREEN, "#FFFFFF")


def p_krai(t):
    o = road(t, 40, 130, walks=True) + f'<line x1="0" y1="127" x2="{W}" y2="127" stroke="{AMBER}" stroke-width="5"/>'
    return o + car(150, 108) + label(t, 156, 158, "край проїзної частини", AMBER, "#2B2416")


def headlights(x, y, col="#FFF3B0"):
    return f'<path d="M{x+20} {y-8} L{x+60} {y-16} L{x+60} {y+16} L{x+20} {y+8} Z" fill="{col}" opacity=".4"/>'


def p_kolona_tz(t):
    o = road(t, 40, 130)
    for x in (50, 110, 170):
        o += headlights(x, 108) + car(x, 108, 0, GREEN)
    return o + label(t, 156, 24, "3 і більше ТЗ, ближнє світло", GREEN, "#FFFFFF")


def p_kolona_ped(t):
    o = road(t, 40, 130, walks=True) + "".join(ped(x, y) for x in (70, 90, 110, 130, 150) for y in (100, 118))
    return o + arrow("M170 110 L 240 110", BLUE) + label(t, 156, 158, "колона пішоходів", BLUE, "#FFFFFF")


def p_estakada(t):
    o = side_scene(t) + f'<rect x="0" y="66" width="{W}" height="10" fill="{t.ground}"/>' + "".join(f'<rect x="{x}" y="76" width="12" height="58" fill="{t.ground}" opacity=".8"/>' for x in (40, 150, 260))
    o += f'<g transform="translate(40,-2) scale(.5)">{side_car(t)}</g>' + f'<g transform="translate(140,66) scale(.5)">{side_car(t, "hatch", GREEN)}</g>'
    return o + label(t, 156, 26, "дорога на висоті", BLUE, "#FFFFFF")


def p_mist(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.sky}"/><path d="M0 110 Q 70 110 90 150 L 222 150 Q 242 110 {W} 110 L {W} {H} L 0 {H} Z" fill="{t.ground}" opacity=".45"/>'
    o += f'<rect x="90" y="138" width="132" height="18" fill="{BLUE}" opacity=".6"/><rect x="0" y="100" width="{W}" height="10" fill="{t.ink2}"/><path d="M90 110 Q 156 70 222 110" stroke="{t.ink2}" stroke-width="5" fill="none"/>'
    o += f'<g transform="translate(100,46) scale(.4)">{side_car(t)}</g>'
    return o + label(t, 156, 26, "міст через перешкоду", BLUE, "#FFFFFF")


def p_shliakhoprovid(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="0" y="64" width="{W}" height="42" fill="{t.road}"/><line x1="0" y1="85" x2="{W}" y2="85" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/>'
    o += f'<rect x="126" y="0" width="60" height="{H}" fill="{t.road}" stroke="#00000044" stroke-width="3"/><line x1="156" y1="0" x2="156" y2="{H}" stroke="{t.line}" stroke-width="2" stroke-dasharray="12 9"/>'
    o += f'<path d="M186 64 Q 230 40 250 0" stroke="{t.road}" stroke-width="18" fill="none"/>'
    o += car(60, 96) + car(170, 40, -90, GREEN)
    return o + label(t, 64, 40, "дороги на різних рівнях", t.card, t.ink, 9) + label(t, 255, 130, "з'їзд", AMBER, "#2B2416")


def p_shlahbaum(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><rect x="126" y="0" width="60" height="{H}" fill="{t.road}"/><rect x="0" y="40" width="{W}" height="30" fill="#8A7F6C" opacity=".55"/>'
    o += f'<line x1="0" y1="48" x2="{W}" y2="48" stroke="#C9C9C9" stroke-width="2.5"/><line x1="0" y1="62" x2="{W}" y2="62" stroke="#C9C9C9" stroke-width="2.5"/>'
    o += f'<rect x="114" y="96" width="78" height="6" rx="3" fill="{RED}"/>' + "".join(f'<rect x="{x}" y="96" width="10" height="6" fill="#FFFFFF"/>' for x in (128, 150, 172))
    o += f'<circle cx="108" cy="99" r="5" fill="{t.ink}"/>' + car(156, 136, -90)
    return o + label(t, 250, 118, "шлагбаум опущений:", RED, "#FFFFFF", 9) + label(t, 250, 138, "рух заборонено", RED, "#FFFFFF", 9)


def p_svitlofor(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.sky}"/><rect x="130" y="12" width="52" height="146" rx="14" fill="#2B2D33"/>'
    for i, (col, on) in enumerate((("#E0566A", False), ("#E0A54E", False), ("#3FC08A", True))):
        o += f'<circle cx="156" cy="{40+i*46}" r="17" fill="{col}" opacity="{1 if on else .22}"/>'
    return o + label(t, 246, 132, "зелений дозволяє рух", GREEN, "#FFFFFF", 9)


def p_nedostvyd(t):
    o = road(t, 40, 130) + car(50, 108) + car(270, 108, 0, ORANGE)
    o += f'<rect x="120" y="0" width="{W-120}" height="{H}" fill="{t.sky}" opacity=".78"/>'
    return o + dim(72, 90, 170, 90, AMBER) + label(t, 120, 24, "видимість менше 300 м", AMBER, "#2B2416")


def p_zaslipl(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="#1C2230"/><rect x="0" y="40" width="{W}" height="90" fill="#3B3E45"/><line x1="0" y1="85" x2="{W}" y2="85" stroke="#ECECEC" stroke-width="2" stroke-dasharray="12 9"/>'
    o += f'<path d="M226 62 L 60 30 L 60 120 Z" fill="#FFF6C8" opacity=".55"/>' + car(250, 62, 180, ORANGE) + car(70, 108)
    return o + label(t, 120, 150, "засліплення світлом фар", AMBER, "#2B2416")


def p_temna(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="#2B3350"/><rect x="0" y="118" width="{W}" height="52" fill="#1C2230"/>'
    o += f'<circle cx="40" cy="118" r="18" fill="#F2877A"/><circle cx="272" cy="118" r="18" fill="#F2C230"/><path d="M58 116 Q 156 20 254 116" stroke="#FFFFFF" stroke-width="2" stroke-dasharray="5 5" fill="none"/>'
    o += f'<circle cx="156" cy="56" r="12" fill="#ECECEC"/><circle cx="162" cy="52" r="11" fill="#2B3350"/>'
    return o + f'<text x="40" y="154" text-anchor="middle" font-size="9" font-weight="700" fill="#ECECEC">захід</text><text x="272" y="154" text-anchor="middle" font-size="9" font-weight="700" fill="#ECECEC">схід</text>' + label(t, 156, 100, "темна пора доби", "#8B6FD6", "#FFFFFF")


def p_prylehla(t):
    o = road(t, 20, 90) + f'<rect x="0" y="92" width="{W}" height="14" fill="{t.walk}"/><rect x="40" y="106" width="232" height="64" fill="{AMBER}" opacity=".3"/><rect x="128" y="90" width="44" height="18" fill="{t.road}"/>'
    o += "".join(f'<line x1="{x}" y1="130" x2="{x}" y2="160" stroke="{t.line}" stroke-width="2"/>' for x in (70, 100, 200, 230, 260))
    return o + car(150, 128, -90, GREEN) + car(85, 145, -90) + arrow("M150 108 L 150 82 Q 150 72 170 72 L 210 72", GREEN) + label(t, 230, 118, "прилегла територія", AMBER, "#2B2416", 9)


def p_pereshkoda(t):
    return road(t, 25, 145, lanes=4) + car(170, 129, 0, ORANGE) + lamps(170, 129, 0, "LR") + car(60, 129) + arrow("M86 129 C 120 129, 120 101, 160 101 L 250 101", GREEN) + label(t, 170, 160, "перешкода в смузі", ORANGE, "#2B2416")


def p_obmezh(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.grass}"/><path d="M0 140 Q 200 140 220 0" stroke="{t.road}" stroke-width="50" fill="none"/><path d="M0 140 Q 200 140 220 0" stroke="{t.line}" stroke-width="2" stroke-dasharray="10 9" fill="none"/>'
    o += "".join(f'<circle cx="{x}" cy="{y}" r="{r}" fill="{GREEN}" opacity=".85"/>' for x, y, r in ((150, 80, 22), (176, 96, 18), (126, 96, 16)))
    o += car(60, 152) + car(212, 40, 100, ORANGE) + f'<path d="M80 150 L 150 70" stroke="{RED}" stroke-width="2" stroke-dasharray="4 4"/>'
    return o + label(t, 80, 30, "огляд закривають насадження", RED, "#FFFFFF", 9)


def p_dhv(t):
    o = f'<rect width="{W}" height="{H}" rx="14" fill="{t.sky}"/><rect x="0" y="134" width="{W}" height="36" fill="{t.ground}" opacity=".35"/>'
    o += f'<path d="M86 120 L86 88 Q88 74 104 70 L124 46 Q130 38 144 38 L168 38 Q182 38 188 46 L208 70 Q224 74 226 88 L226 120 Z" fill="{t.body}"/>'
    o += f'<path d="M128 50 L184 50 L198 70 L114 70 Z" fill="#FFFFFF" opacity=".45"/><rect x="92" y="122" width="22" height="14" rx="4" fill="{t.ink}"/><rect x="198" y="122" width="22" height="14" rx="4" fill="{t.ink}"/>'
    o += f'<rect x="96" y="84" width="28" height="6" rx="3" fill="#FFFFFF"/><rect x="188" y="84" width="28" height="6" rx="3" fill="#FFFFFF"/>'
    o += f'<rect x="96" y="84" width="28" height="6" rx="3" fill="#FFFFFF" opacity=".5" filter="blur(3px)"/>'
    return o + label(t, 156, 18, "білі вогні спереду, у світлий час", BLUE, "#FFFFFF", 9)


PICS = {
    # ПДР п. 1.10 (top-down road kit)
    "uzbichchia": ("Узбіччя", p_uzbichchia),
    "proizna": ("Проїзна частина", p_proizna),
    "smuga": ("Смуга руху", p_smuga),
    "rozdil": ("Розділювальна смуга", p_rozdil),
    "perekhrestia": ("Перехрестя", p_perekhrestia),
    "obgin": ("Обгін", p_obgin),
    "vyperedzhennia": ("Випередження", p_vyperedzhennia),
    "dystantsia": ("Безпечна дистанція", p_dystantsia),
    "interval": ("Безпечний інтервал", p_interval),
    "perekhid": ("Пішохідний перехід", p_perekhid),
    "ostrivets": ("Острівець безпеки", p_ostrivets),
    "trotuar": ("Тротуар", p_trotuar),
    "kraine": ("Крайнє положення на проїзній частині", p_kraine),
    "halmovyi": ("Гальмовий шлях", p_halm),
    "tramvai": ("Трамвайна колія", p_tramvai),
    "velosmuga": ("Велосипедна смуга", p_velosmuga),
    "pereizd": ("Залізничний переїзд", p_pereizd),
    "avtomag": ("Автомагістраль", p_avtomag),
    # Wave 1 (2026-12-13): more ПДР terms
    "daty": ("Дати дорогу", p_daty),
    "holovna": ("Головна дорога", p_holovna),
    "perevaha": ("Перевага", p_perevaha),
    "lehkovyi": ("Легковий автомобіль", p_lehkovyi),
    "avtobus": ("Автобус", p_avtobus),
    "mikroavtobus": ("Мікроавтобус", p_mikroavtobus),
    "vantazhnyi": ("Вантажний автомобіль", p_vantazhnyi),
    "avtopoizd": ("Автопоїзд", p_avtopoizd),
    "prychip": ("Причіп", p_prychip),
    "buksyr": ("Буксирування", p_buksyr),
    "motocykl": ("Мотоцикл", p_motocykl),
    "moped": ("Мопед", p_moped),
    "velosyped": ("Велосипед", p_velosyped),
    "velodorizhka": ("Велосипедна доріжка", p_velodorizhka),
    "velopereizd": ("Велосипедний переїзд", p_velopereizd),
    "pishdorizhka": ("Пішохідна доріжка", p_pishdorizhka),
    "zupynka": ("Зупинка", p_zupynka),
    "stoianka": ("Стоянка", p_stoianka),
    "vymush": ("Вимушена зупинка", p_vymush),
    "znak_avar": ("Знак аварійної зупинки", p_znak_avar),
    "avariyka": ("Аварійна світлова сигналізація", p_avariyka),
    "pokazhchyky": ("Покажчики повороту", p_pokazhchyky),
    "povorot": ("Поворот", p_povorot),
    "rozvorot": ("Розворот", p_rozvorot),
    "krai": ("Край проїзної частини", p_krai),
    "kolona_tz": ("Колона транспортних засобів", p_kolona_tz),
    "kolona_ped": ("Колона пішоходів", p_kolona_ped),
    "estakada": ("Естакада", p_estakada),
    "mist": ("Міст", p_mist),
    "shliakhoprovid": ("Шляхопровід", p_shliakhoprovid),
    "shlahbaum": ("Шлагбаум", p_shlahbaum),
    "svitlofor": ("Сигнали світлофора", p_svitlofor),
    "nedostvyd": ("Недостатня видимість", p_nedostvyd),
    "zaslipl": ("Засліплення", p_zaslipl),
    "temna": ("Темна пора доби", p_temna),
    "prylehla": ("Прилегла територія", p_prylehla),
    "pereshkoda": ("Перешкода для руху", p_pereshkoda),
    "obmezh": ("Обмежена оглядовість", p_obmezh),
    "dhv": ("Денні ходові вогні", p_dhv),
    "perestr": ("Перестроювання", p_perestr),
    # Кузов
    "klirens": ("Кліренс", p_klirens),
    "baza": ("Колісна база", p_baza),
    "zvys_p": ("Передній звис", p_zvys(True)),
    "zvys_z": ("Задній звис", p_zvys(False)),
    "sedan": ("Седан", p_body("sedan", "Седан")),
    "hatch": ("Хетчбек", p_body("hatch", "Хетчбек")),
    "wagon": ("Універсал", p_body("wagon", "Універсал")),
    "lift": ("Ліфтбек", p_body("lift", "Ліфтбек")),
    "coupe": ("Купе", p_body("coupe", "Купе")),
    "fast": ("Фастбек", p_body("fast", "Фастбек")),
    "pickup": ("Пікап", p_body("pickup", "Пікап")),
    "minivan": ("Мінівен", p_body("minivan", "Мінівен")),
    "kut_vizd": ("Кут в'їзду", p_kut(True)),
    "kut_zizd": ("Кут з'їзду", p_kut(False)),
    # Системи й водіння
    "abs": ("ABS", p_abs),
    "slipa": ("Сліпа зона", p_slipa),
    "nedost": ("Недостатня повертальність", p_povert(False)),
    "nadl": ("Надлишкова повертальність", p_povert(True)),
    "akva": ("Аквапланування", p_akva),
    "rozval": ("Розвал", p_rozval),
    "skhodzh": ("Сходження", p_skhodzh),
    "dvi_sec": ("Правило двох секунд", p_dvi_sec),
}

# Drawn by the 3D scenes of feature/car/web3d/glossary (stills.js), not here; the entry above only keeps the term → id pair.
SCENES = {
    "obgin", "vyperedzhennia", "perestr", "dystantsia", "interval", "halmovyi", "zup_shliakh", "chas_reak", "dvi_sec",
    "zupynka", "avariyka", "vymush", "znak_avar", "pokazhchyky", "slipa", "bsm", "buksyr", "zanos",
    "esp", "acc", "aeb", "fcw", "lka", "ldw", "ess", "pereshkoda", "nebezpeka",
    "kolona_tz", "vykhid", "park", "parktronik", "rcta", "daty", "perevaha", "perekhrestia", "povorot",
    "rozvorot", "perekhid", "pereizd", "shlahbaum", "svitlofor", "blyzhne", "dalne", "auto_dalne", "zaslipl",
    "chotyrytakt", "tsylindr", "porshen", "shatun", "kryvoship", "klapan", "rozpodval", "svichka", "forsunka",
    "dyzel", "stysk", "robobiem", "detonatsia", "dvz", "kolinval", "grm", "remin_grm", "lantsiug_grm", "dohc",
    "makhovyk", "balans_val", "oberty", "opozyt", "vvt", "kompresia", "peredatne", "planet", "mkpp", "neitral",
    "synkhr", "dyfer", "golovna_per", "lsd", "blok_dyf", "masl_nasos", "zcheplennia", "vyzhym", "dvomas", "dsg",
    "gidrotr", "variator", "kardan", "shrus", "turbo", "turbina", "westgate", "termostat", "pompa", "radiator",
    "pidviska", "makfer", "bahatovazh", "pruzhyna", "amort", "kren", "stab", "pnevmo", "torsion_balka", "halm_dysk",
    "suport", "kolodky", "barab", "gol_tsyl", "vak", "reika", "rozval", "skhodzh", "kaster", "perednii", "zadnii",
    "auto_4wd", "pidkl_4wd", "rekup", "hybrid", "halm_sys", "rws", "starter", "generator", "dvirnyky", "nedost",
    "nadl", "abs",
    "vylka", "maiatnyk", "dempfer", "stoika", "koliaska", "kontrrul", "shimi", "lantsiug", "mokre_zch", "sekv",
    "vitryl", "hidro", "khid_v", "stoianka_v", "shvart", "zustrich", "obgin_v", "kursy", "hals", "navitrianyi",
    "khvylia", "porom", "sklad_buks", "sklad_shtovkh", "zchal", "buksyruvalnyk", "sud_khid", "motor", "hvynt",
    "yakir", "tryum", "cheka", "mob", "topovyi", "bortovi", "kormovyi", "zvidusil", "navvogni", "postiinyi", "rytm",
    "chastyi", "korot_zv", "tryv_zv", "seria_zv", "tryton",
    "dross", "el_pedal", "mech_nag", "interkuler", "ventyl_rad", "pryvid_remin", "vkladysh", "reduk_klapan",
    "kataliz", "dpf", "pov_filtr", "masl_filtr", "crail", "trambler", "startstop", "benzyn", "kulova", "sailent",
    "torsion", "vent_dysk", "dysbal", "akva", "solenoid", "zapobizh", "spidometr", "tachometr", "remin", "perednat",
    "obmezh_rem", "podushka", "soc", "artik", "protytum", "korektor", "kolona_ped", "yuz",
}

# Waves 2–4 (2026-12-14): the rest of the plan from the variant A mockup, drawn with kit.py.
def _all_pics():
    import wave_a, wave_b, wave_c, wave_d, wave_e, wave_f, wave_g
    pics = dict(PICS)
    for w in (wave_a, wave_b, wave_c, wave_d, wave_e, wave_f, wave_g):
        for pid, v in w.PICS.items():
            assert pid not in pics, pid
            pics[pid] = v
    return pics


if __name__ == "__main__":
    PICS = _all_pics()
    parts = []
    for pid, (_, fn) in PICS.items():
        if pid in SCENES:
            continue
        for suf, dark in (("L", False), ("D", True)):
            parts.append(f'<div id="{pid}_{suf}" style="display:inline-block;line-height:0">{svg(T(dark), fn(T(dark)))}</div>')
    open(sys.argv[1], "w").write('<!DOCTYPE html><html><body style="margin:0">' + "".join(parts) + "</body></html>")
    if len(sys.argv) > 2:  # python dict term → id for glossary_pictures.py
        open(sys.argv[2], "w").write('"""Term → illustration id (assets glossary/<id>_L.webp / _D.webp). Generated by tools/glossary_ill/gen.py."""\n\nPICTURES = {\n' + "".join(f'    "{term}": "{pid}",\n' for pid, (term, _) in PICS.items()) + "}\n")
