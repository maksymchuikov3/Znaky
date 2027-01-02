"""Builds «Усі питання» and «Вогні суден» of the skipper course (feature/learn assets/water).

questions.json: all 435 questions of the official list (order № 144 of 14.04.2023) word for word, from tools/content/boat_list.json.
The list has no key: an answer is marked only where boat_questions.txt proves it with a clause, or where the same question,
word for word, is proven under another number. lights.json: the 73 figures of annex 1 to «Правила судноплавства на ВВШ»
with their official captions; lights/: the same pictures without the headings of the printed table.
Run from the repository root:  python3 tools/content/boat_catalogue.py   (needs Pillow)
"""
import json, pathlib, re
from PIL import Image
from boat_questions import HERE, IMG, WATER, clause, tidy

ASSETS = pathlib.Path("feature/learn/src/main/assets")
R = lambda *a: {i for x in a for i in (range(x[0], x[1] + 1) if isinstance(x, tuple) else [x])}
TOPICS = [
    ("sail", "Вітрильне судно", R((244, 248), (301, 304), (372, 379), 391, 392, (394, 402), 404)),
    ("engine", "Двигун і обслуговування", R((367, 371), (380, 390))),
    ("hull", "Будова й теорія судна", R((323, 366), 393, 403)),
    ("weather", "Погода, вітер, дрейф", R((120, 144), (181, 183), (205, 210), 217)),
    ("manoeuvre", "Маневрування, якір, шлюзи", R((145, 180), (184, 188), 193, 203, 204, (211, 213))),
    ("rescue", "Аварії та рятування", R((40, 108))),
    ("pilotage", "Лоція й навігаційні знаки", R((1, 39), (109, 119), 268, 405, 406, 407, 409, (411, 435))),
    ("rules", "Правила руху й документи", R((1, 435))),
]
ORDER = ["rules", "pilotage", "rescue", "manoeuvre", "hull", "weather", "sail", "engine"]
# Questions about a picture that the published list does not contain.
NO_PICTURE = {117, 215}
# Figures that share a kind are never offered against each other: their lights or their captions overlap.
KINDS = {
    "motor": R(1, 2, 3, (21, 24), 36, 39, 40, 51, 60, 61, (67, 73)), "tug": R(3, 4, 5, 7, 8, 9, 10, 11, 6), "pushed": R((12, 15), 33, 35, 45, 48),
    "coupled": R((16, 18), 25, 34, 49), "sail": R(19, 20, 26, 27, 28), "white": R(6, 9, 24, 25, 28, 29, 37, 38, 43, 44, 46, 50),
    "cargo": R((30, 35), (47, 49)), "ferry": R((37, 39), 50, 51), "raft": R(42, 52, 59), "moored": R((43, 53)),
    "fishing": R(53, 69, 70), "works": R((54, 59), 61, 62, 67, 68, 71, 72), "helpless": R(41, 63, 67, 68),
}


def proofs():
    found = {}
    for line in (HERE / "boat_questions.txt").read_text().splitlines():
        if not line.startswith("#"):
            head, refs = line.split(" | ")
            number, right = head.split(" > ")
            found[int(number)] = (int(right) - 1, [clause(r) for r in refs.split()])
    return found


def questions():
    wording = json.loads((HERE / "boat_list.json").read_text())
    proven = proofs()
    same = {json.dumps([q["q"], q["o"]], ensure_ascii=False): q["n"] for q in reversed(wording) if q["n"] in proven}
    out, seen = [], set()
    for q in wording:
        n = q["n"]
        item = {"id": f"{n}" if n not in seen else f"{n}b", "n": n}
        seen.add(n)
        item["topic"] = next(i for i, _, numbers in TOPICS if n in numbers)
        item["text"] = q["q"]
        item["options"] = [tidy(o) for o in q["o"]]
        # A second question under the same number is another question.
        source = None if item["id"].endswith("b") else n if n in proven else same.get(json.dumps([q["q"], q["o"]], ensure_ascii=False))
        if source:
            right, cited = proven[source]
            item |= {"right": right, "rules": [{"key": k, "text": t} for k, t in cited]}
        if (IMG / f"o_w_{n}.jpg").exists():
            item["image"] = f"content/img/o_w_{n}.jpg"
        if n in NO_PICTURE:
            item["noPicture"] = True
        out.append(item)
    titles = {i: t for i, t, _ in TOPICS}
    return {"topics": [{"id": i, "title": titles[i]} for i in ORDER], "questions": out}


def longest(flags):
    best = run = 0
    for f in flags:
        run = run + 1 if f else 0
        best = max(best, run)
    return best


def picture(im, x0, x1):
    """The framed picture of a column of the table: from its first to its last long line."""
    part = im.crop((x0, 0, x1, im.height)).convert("L").point(lambda v: v < 225 and 255)
    w, h = part.size
    px = part.load()
    rows = [y for y in range(h) if longest(px[x, y] for x in range(w)) >= 70]
    if not rows:
        return None
    top, bottom = rows[0], rows[-1]
    cols = [x for x in range(w) if longest(px[x, y] for y in range(top, bottom + 1)) >= 50]
    return im.crop((x0 + cols[0], top, x0 + cols[-1] + 1, bottom + 1))


def lights():
    out = []
    folder = ASSETS / "water/lights"
    folder.mkdir(parents=True, exist_ok=True)
    for at, point in enumerate(WATER[8]["points"]):
        if not point["n"].startswith("Рис."):
            continue
        n = int(point["n"][5:])
        source = next(b for b in point["blocks"] if b["t"] == "img")["src"]
        im = Image.open(ASSETS / source).convert("RGB")
        if n == 6:  # the only table printed with its borders
            im = im.crop((60, 82, im.width - 60, im.height - 12))
        item = {"n": n, "at": at, "caption": next(b for b in point["blocks"] if b["t"] == "p")["text"]}
        item["kinds"] = [k for k, numbers in KINDS.items() if n in numbers]
        for name, (x0, x1) in {"night": (0, int(im.width * (.37 if n == 6 else .42))), "day": (int(im.width * .62), im.width)}.items():
            cut = picture(im, x0, x1)
            if cut:
                cut.save(folder / f"{n}_{name}.webp", quality=92, method=6)
                item[name] = {"image": f"water/lights/{n}_{name}.webp", "w": cut.width, "h": cut.height}
        out.append(item)
    return {"section": 9, "figures": out}


def write(name, data):
    (ASSETS / "water" / name).write_text(json.dumps(data, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    q, l = questions(), lights()
    write("questions.json", q)
    write("lights.json", l)
    print(len(q["questions"]), "questions,", sum("right" in x for x in q["questions"]), "proven;", len(l["figures"]), "figures")
    print({t["id"]: sum(x["topic"] == t["id"] for x in q["questions"]) for t in q["topics"]})
