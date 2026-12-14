"""Writes each inline SVG of @road-signs/ua's signs.generated.js to <out>/<code>.svg (no JS is run)."""
import json, os, re, sys

src, out = sys.argv[1], sys.argv[2]
os.makedirs(out, exist_ok=True)
n = 0
for b in re.split(r"\n    \{\n", open(src, encoding="utf-8").read()):
    m = re.search(r'svg: "assets/[^"]*/UA_road_sign_([^"/]+?)\.svg"', b)
    sv = re.search(r'\n        svg: (".*?(?<!\\)")\s*,?\n', b)
    if m and sv:
        open(os.path.join(out, m.group(1) + ".svg"), "w", encoding="utf-8").write(json.loads(sv.group(1)))
        n += 1
print(n, "svg files")
