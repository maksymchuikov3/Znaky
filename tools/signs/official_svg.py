"""Official road-sign artwork (core:art ua-signs.txt, ДСТУ 4100:2021) as SVG fragments in a 100 x 100 box."""
import os

SRC = os.path.join(os.path.dirname(os.path.abspath(__file__)),
                   "../../core/art/src/main/resources/com/znaky/core/art/ua-signs.txt")
CAP = {"R": "round", "S": "square", "B": "butt"}


def _ops():
    out, cur = {}, None
    for line in open(SRC, encoding="utf-8"):
        line = line.rstrip("\n")
        if line.startswith("# "):
            cur = out.setdefault(line[2:].split(" ")[0], [])
        elif line.strip():
            cur.append(line)
    return out


OPS = _ops()


def _color(argb):
    a = int(argb[:2], 16)
    return f"#{argb[2:]}", "" if a == 255 else f"{a / 255:.3f}"


def fragment(code, uid=""):
    """SVG elements of [code]; [uid] keeps clip ids unique when a page holds several copies."""
    o = ""
    for k, line in enumerate(OPS[code]):
        body, _, clip = line.partition(" | ")
        p = body.split(" ", 4)
        attr = ""
        if clip:
            cid = f"c{uid}_{code.replace('.', '_')}_{k}"
            o += f'<clipPath id="{cid}"><path d="{clip}"/></clipPath>'
            attr = f' clip-path="url(#{cid})"'
        col, op = _color(p[1])
        if p[0] == "F":
            d = body.split(" ", 3)[3]
            o += f'<path d="{d}" fill="{col}"' + (f' fill-opacity="{op}"' if op else "")
            o += (' fill-rule="evenodd"' if p[2] == "1" else "") + attr + "/>"
        else:
            o += f'<path d="{p[4]}" fill="none" stroke="{col}"' + (f' stroke-opacity="{op}"' if op else "")
            o += f' stroke-width="{p[2]}" stroke-linecap="{CAP.get(p[3][0], "butt")}"'
            o += f' stroke-linejoin="{"round" if p[3][1] == "R" else "miter"}"' + attr + "/>"
    return o


def svg(code):
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="512" height="512">{fragment(code)}</svg>'
