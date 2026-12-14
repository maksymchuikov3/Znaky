"""Shared drawing kit for the later waves of glossary pictures (2026-12-14).

All pictures are drawn here from scratch in the textbook style of gen.py: flat shapes, one highlighted
part in orange, short captions that only name what is shown. Imported by wave_*.py.
"""
from gen import W, H, RED, GREEN, BLUE, AMBER, ORANGE, TEAL, car, ped, label, arrow, dim, road, side_scene, side_car, wheel, bus, truck, tram, lamps, cross_base, two_wheeler, tri  # noqa: F401

HI = ORANGE
VIOLET = "#8B6FD6"


def bg(t, fill=None):
    return f'<rect width="{W}" height="{H}" rx="14" fill="{fill or t.sky}"/>'


def cap(t, text, col=None, x=156, y=22, size=10):
    """Caption pill naming the highlighted thing."""
    col = col or HI
    ink = "#2B2416" if col in (AMBER, ORANGE) else "#FFFFFF"
    return label(t, x, y, text, col, ink, size)


def grey(t):
    return "#6E727B" if t.dark else "#B9BDC5"


def metal(t):
    return "#8A8F99" if t.dark else "#C9CCD2"


def flow(t, nodes, edges, title=None):
    """Process scheme: nodes = [(x, y, w, h, text, colour, icon_svg)], edges = [(path_d, colour)]."""
    o = bg(t)
    for x, y, w, h, text, col, icon in nodes:
        o += f'<rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" rx="10" fill="{col}" opacity=".9"/>' + (icon or "")
        if text:
            o += label(t, x, y + h / 2 + 14, text, t.card, t.ink, 9)
    for d, col in edges:
        o += arrow(d, col, True, 2.5)
    if title:
        o += cap(t, title, BLUE)
    return o


# ---------- side view of the sedan from gen.side_car: rear x56 … front x258, roof y62, wheels 92/222 ----------
def side_hi(t, overlay, name, kind="sedan", col=None):
    return side_scene(t) + side_car(t, kind, col or ("#5A6E9A" if t.dark else "#9DB0D8")) + overlay + cap(t, name)


# ---------- top-down chassis: body outline, four wheels, axles ----------
def chassis(t, driven=(), extra="", body=True, name=None, col=None):
    o = bg(t)
    if body:
        o += f'<rect x="70" y="40" width="172" height="90" rx="30" fill="{t.body}" opacity=".18" stroke="{t.body}" stroke-opacity=".5"/>'
    o += f'<line x1="104" y1="52" x2="104" y2="118" stroke="{grey(t)}" stroke-width="4"/><line x1="208" y1="52" x2="208" y2="118" stroke="{grey(t)}" stroke-width="4"/>'
    for name_w, x, y in (("RL", 104, 46), ("RR", 104, 124), ("FL", 208, 46), ("FR", 208, 124)):
        on = name_w[0] in driven
        o += f'<rect x="{x-15}" y="{y-7}" width="30" height="14" rx="5" fill="{HI if on else t.ink}"/>'
    o += extra
    o += f'<path d="M262 85 L250 77 L250 93 Z" fill="{t.ink2}"/>'
    if name:
        o += cap(t, name, col or HI, 156, 158)
    return o


def engine_box(t, x, y, w=50, h=40, col=None):
    col = col or grey(t)
    return f'<rect x="{x-w/2}" y="{y-h/2}" width="{w}" height="{h}" rx="6" fill="{col}"/>' + "".join(
        f'<circle cx="{x-w/2+10+i*(w-20)/3}" cy="{y}" r="4" fill="#FFFFFF" opacity=".8"/>' for i in range(4))


# ---------- one cylinder in section ----------
def cylinder(t, hi=None, piston_y=96, valves=True, spark=True, name=None):
    """hi: one of block, head, cyl, piston, rod, crank, valve, cam, plug, glow, injector, liner, gasket, sump, belt, chain."""
    g, m = grey(t), metal(t)
    c = lambda part, base: HI if hi == part else base  # noqa: E731
    o = bg(t)
    o += f'<rect x="96" y="40" width="120" height="96" rx="6" fill="{c("block", g)}" opacity="{1 if hi == "block" else .55}"/>'
    o += f'<rect x="120" y="40" width="72" height="88" fill="{t.sky}"/>'
    o += f'<rect x="116" y="40" width="4" height="88" fill="{c("liner", m)}"/><rect x="192" y="40" width="4" height="88" fill="{c("liner", m)}"/>'
    o += f'<rect x="90" y="16" width="132" height="24" rx="6" fill="{c("head", g)}"/>'
    o += f'<rect x="90" y="38" width="132" height="4" fill="{c("gasket", t.ink2)}"/>'
    if valves:
        for vx in (136, 176):
            o += f'<path d="M{vx} 10 L{vx} 40 M{vx-9} 42 L{vx+9} 42" stroke="{c("valve", t.ink)}" stroke-width="3.5"/>'
        o += "".join(f'<ellipse cx="{vx}" cy="8" rx="8" ry="6" fill="{c("cam", t.ink2)}"/>' for vx in (136, 176))
    if spark:
        o += f'<rect x="153" y="6" width="6" height="34" rx="2" fill="{c("plug", "#EDE7DA" if not t.dark else "#9C978C")}"/>'
    if hi == "glow":
        o += f'<rect x="153" y="6" width="6" height="36" rx="2" fill="{HI}"/><circle cx="156" cy="44" r="5" fill="{RED}" opacity=".6"/>'
    if hi == "injector":
        o += f'<path d="M150 4 L162 4 L159 40 L153 40 Z" fill="{HI}"/><path d="M156 42 L146 58 M156 42 L166 58 M156 42 L156 60" stroke="{HI}" stroke-width="1.5" opacity=".8"/>'
    o += f'<rect x="122" y="{piston_y-14}" width="68" height="28" rx="4" fill="{c("piston", m)}"/>'
    o += "".join(f'<line x1="122" y1="{piston_y-10+i*5}" x2="190" y2="{piston_y-10+i*5}" stroke="#00000033" stroke-width="1"/>' for i in range(3))
    o += f'<line x1="156" y1="{piston_y}" x2="168" y2="146" stroke="{c("rod", t.ink)}" stroke-width="9" stroke-linecap="round"/>'
    o += f'<circle cx="156" cy="146" r="18" fill="none" stroke="{c("crank", t.ink2)}" stroke-width="6"/><circle cx="156" cy="146" r="5" fill="{c("crank", t.ink2)}"/>'
    o += f'<path d="M96 136 L216 136 L210 166 L102 166 Z" fill="{c("sump", g)}" opacity="{1 if hi == "sump" else .35}"/>'
    if hi == "belt":
        o += f'<path d="M232 30 L232 150" stroke="{HI}" stroke-width="5"/><circle cx="244" cy="28" r="14" fill="none" stroke="{HI}" stroke-width="5"/><circle cx="244" cy="148" r="10" fill="none" stroke="{HI}" stroke-width="5"/><path d="M256 30 L254 148" stroke="{HI}" stroke-width="5"/>'
    if hi == "chain":
        o += f'<path d="M232 30 L232 150 M256 30 L254 148" stroke="{HI}" stroke-width="5" stroke-dasharray="3 2"/><circle cx="244" cy="28" r="14" fill="none" stroke="{HI}" stroke-width="5" stroke-dasharray="3 2"/><circle cx="244" cy="148" r="10" fill="none" stroke="{HI}" stroke-width="5" stroke-dasharray="3 2"/>'
    if name:
        o += cap(t, name, HI, 48, 90, 9)
    return o


# ---------- wheel from the side with the brake inside ----------
def wheel_side(t, hi=None, name=None, drum=False):
    g = grey(t)
    c = lambda part, base: HI if hi == part else base  # noqa: E731
    o = bg(t)
    o += f'<circle cx="150" cy="86" r="66" fill="{c("tyre", t.ink)}"/>'
    if hi == "tread":
        o += "".join(f'<rect x="146" y="18" width="8" height="12" rx="2" fill="{HI}" transform="rotate({a} 150 86)"/>' for a in range(0, 360, 20))
    if hi == "sidewall":
        o += f'<circle cx="150" cy="86" r="56" fill="none" stroke="{HI}" stroke-width="12"/>'
    o += f'<circle cx="150" cy="86" r="46" fill="{c("rim", metal(t))}"/>'
    if drum:
        o += f'<circle cx="150" cy="86" r="34" fill="{c("drum", g)}"/>'
    else:
        o += f'<circle cx="150" cy="86" r="36" fill="{c("disc", g)}"/>'
        if hi == "vent":
            o += "".join(f'<line x1="150" y1="52" x2="150" y2="60" stroke="{t.sky}" stroke-width="2" transform="rotate({a} 150 86)"/>' for a in range(0, 360, 15))
        o += f'<path d="M188 60 Q 204 86 188 112 L176 106 Q 188 86 176 66 Z" fill="{c("caliper", RED)}"/>'
        if hi == "pads":
            o += f'<path d="M180 68 Q 190 86 180 104" stroke="{HI}" stroke-width="6" fill="none"/>'
    o += f'<circle cx="150" cy="86" r="14" fill="{c("hub", t.ink2)}"/>' + "".join(
        f'<circle cx="{150+9*__import__("math").cos(a)}" cy="{86+9*__import__("math").sin(a)}" r="2.2" fill="{t.sky}"/>' for a in [i * 1.2566 for i in range(5)])
    if hi == "valve":
        o += f'<rect x="146" y="36" width="8" height="12" rx="2" fill="{HI}"/>'
    if name:
        o += cap(t, name, HI, 66, 20, 9)
    return o


# ---------- dashboard ----------
def gauge(t, x, y, r, needle, ticks=9, col=None, text=None):
    o = f'<circle cx="{x}" cy="{y}" r="{r}" fill="{t.card}" stroke="{col or t.ink2}" stroke-width="3"/>'
    import math
    for i in range(ticks):
        a = math.radians(140 + i * 260 / (ticks - 1))
        o += f'<line x1="{x+math.cos(a)*(r-4)}" y1="{y+math.sin(a)*(r-4)}" x2="{x+math.cos(a)*(r-10)}" y2="{y+math.sin(a)*(r-10)}" stroke="{t.ink2}" stroke-width="2"/>'
    a = math.radians(140 + needle * 260)
    o += f'<line x1="{x}" y1="{y}" x2="{x+math.cos(a)*(r-12)}" y2="{y+math.sin(a)*(r-12)}" stroke="{RED}" stroke-width="3" stroke-linecap="round"/><circle cx="{x}" cy="{y}" r="4" fill="{t.ink}"/>'
    if text:
        o += f'<text x="{x}" y="{y+r*0.55}" text-anchor="middle" font-size="9" font-weight="700" fill="{t.ink2}">{text}</text>'
    return o


def dash(t, hi=None, lamp=None, name=None):
    o = bg(t, "#1E2026" if t.dark else "#2E3138")
    o += f'<rect x="20" y="20" width="272" height="122" rx="40" fill="#15161A"/>'
    o += gauge(t, 96, 82, 46, .55, col=HI if hi == "tacho" else None, text="×1000") + gauge(t, 216, 82, 46, .4, col=HI if hi == "speedo" else None, text="км/год")
    if hi == "odo":
        o += f'<rect x="186" y="106" width="60" height="16" rx="4" fill="{HI}"/><text x="216" y="118" text-anchor="middle" font-size="10" font-weight="700" fill="#2B2416">086 412</text>'
    if lamp:
        o += f'<g transform="translate(156,82)">{lamp}</g>'
    if name:
        o += cap(t, name, HI, 156, 156)
    return o


def lamp_icon(kind, col):
    """Small dashboard symbols, own simplified drawings."""
    if kind == "engine":
        return f'<path d="M-14 -6 L-6 -6 L-6 -10 L6 -10 L6 -6 L12 -6 L16 -2 L16 8 L-10 8 L-14 4 Z M-18 -2 L-14 -2 M-18 4 L-14 4" stroke="{col}" stroke-width="2.5" fill="none" stroke-linejoin="round"/>'
    if kind == "battery":
        return f'<rect x="-14" y="-8" width="28" height="18" rx="2" stroke="{col}" stroke-width="2.5" fill="none"/><path d="M-9 -12 L-9 -8 M9 -12 L9 -8 M-9 1 L-3 1 M3 1 L9 1 M6 -2 L6 4" stroke="{col}" stroke-width="2.5"/>'
    if kind == "tyre":
        return f'<path d="M-12 -10 Q-16 0 -12 10 L12 10 Q16 0 12 -10" stroke="{col}" stroke-width="2.5" fill="none"/><path d="M0 -6 L0 3 M0 6 L0 8" stroke="{col}" stroke-width="2.5"/>'
    if kind == "ready":
        return f'<text x="0" y="5" text-anchor="middle" font-size="14" font-weight="800" fill="{col}">READY</text>'
    return ""


# ---------- top-down road scenes for driver assists ----------
def assist_road(t):
    return road(t, 25, 145, lanes=4)


def beam(x, y, ln, spread, col, ang=0, op=.3):
    return f'<g transform="translate({x},{y}) rotate({ang})"><path d="M0 0 L{ln} {-spread} L{ln} {spread} Z" fill="{col}" opacity="{op}"/></g>'


def person(t, x, y, col=BLUE, s=1.0):
    """Standing person seen from the side."""
    return (f'<g transform="translate({x},{y}) scale({s})"><circle cx="0" cy="-46" r="8" fill="{col}"/><rect x="-7" y="-36" width="14" height="24" rx="6" fill="{col}"/>'
            f'<path d="M-4 -13 L-6 4 M4 -13 L6 4" stroke="{col}" stroke-width="6" stroke-linecap="round"/></g>')


def seated(t, x, y, col=BLUE):
    """Person sitting, side view (facing right)."""
    return (f'<g transform="translate({x},{y})"><circle cx="2" cy="-34" r="7" fill="{col}"/><rect x="-6" y="-26" width="12" height="22" rx="5" fill="{col}"/>'
            f'<path d="M0 -6 L18 -6 L18 10" stroke="{col}" stroke-width="6" fill="none" stroke-linecap="round" stroke-linejoin="round"/></g>')


def seat(t, x, y, col=None):
    col = col or t.ink2
    return f'<path d="M{x-10} {y} L{x+16} {y} L{x+16} {y+8} L{x-12} {y+8} Z M{x-12} {y+6} L{x-18} {y-34} L{x-10} {y-36} L{x-4} {y}" fill="{col}"/>'


def steering(t, x, y, r=22, col=None):
    col = col or t.ink
    return f'<circle cx="{x}" cy="{y}" r="{r}" fill="none" stroke="{col}" stroke-width="5"/><path d="M{x-r} {y} L{x+r} {y} M{x} {y} L{x} {y+r}" stroke="{col}" stroke-width="4"/><circle cx="{x}" cy="{y}" r="6" fill="{col}"/>'


# ---------- boat & moto side views ----------
def water(t):
    return bg(t) + f'<path d="M0 116 Q 39 110 78 116 T 156 116 T 234 116 T 312 116 L312 170 L0 170 Z" fill="{BLUE}" opacity=".35"/>'


def boat(t, x=0, col=None, motor=True, hi=None):
    col = col or ("#DDE3EE" if not t.dark else "#5A6170")
    c = lambda part, base: HI if hi == part else base  # noqa: E731
    o = f'<g transform="translate({x},0)">'
    o += f'<path d="M60 92 L262 92 Q 252 116 230 124 L78 124 Q 64 112 60 92 Z" fill="{col}"/>'
    o += f'<path d="M60 92 L262 92 L258 100 L62 100 Z" fill="{c("bort", BLUE)}"/>'
    if hi == "nose":
        o += f'<path d="M200 92 L262 92 Q 252 116 230 124 L200 124 Z" fill="{HI}" opacity=".85"/>'
    if hi == "stern":
        o += f'<path d="M60 92 L110 92 L110 124 L78 124 Q 64 112 60 92 Z" fill="{HI}" opacity=".85"/>'
    o += f'<rect x="56" y="88" width="6" height="36" fill="{c("transom", t.ink2)}"/>'
    o += f'<path d="M150 92 L170 70 L200 70 L206 92 Z" fill="{t.ink2}" opacity=".7"/><path d="M174 74 L196 74 L200 88 L168 88 Z" fill="#FFFFFF" opacity=".5"/>'
    if motor:
        o += f'<rect x="38" y="74" width="20" height="24" rx="5" fill="{c("motor", t.ink)}"/><rect x="44" y="98" width="8" height="34" fill="{c("motor", t.ink)}"/>'
        o += f'<path d="M42 132 L54 132 M48 126 L48 138" stroke="{c("prop", t.ink2)}" stroke-width="5" stroke-linecap="round"/>'
    return o + "</g>"


def moto(t, hi=None, col=None):
    col = col or BLUE
    c = lambda part, base: HI if hi == part else base  # noqa: E731
    o = side_scene(t) + wheel(t, 96, 116, 18) + wheel(t, 214, 116, 18)
    o += f'<path d="M96 116 L150 106" stroke="{c("swingarm", t.ink2)}" stroke-width="6" stroke-linecap="round"/>'
    if hi == "chain":
        o += f'<path d="M96 108 L150 100 M96 124 L150 112" stroke="{HI}" stroke-width="3" stroke-dasharray="3 2"/><circle cx="150" cy="106" r="6" fill="none" stroke="{HI}" stroke-width="3"/>'
    o += f'<path d="M130 90 L190 88" stroke="{t.ink2}" stroke-width="5"/>'
    o += f'<path d="M122 92 Q150 70 186 80 L196 92 L124 96 Z" fill="{col}"/><rect x="130" y="96" width="44" height="18" rx="5" fill="{t.ground}"/>'
    o += f'<path d="M100 84 L140 80 L140 88 L104 90 Z" fill="{t.ink}"/>'
    o += f'<path d="M214 116 L200 66" stroke="{c("fork", t.ink)}" stroke-width="5"/><path d="M196 64 L214 60" stroke="{t.ink}" stroke-width="4"/>'
    return o
