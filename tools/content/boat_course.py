"""Builds the boat course from the official texts: eight lessons of verbatim clauses and the catalogue of signs.

Only the titles of the lessons and cards are ours. Every quote is copied from boat.json (Типова форма місцевих правил,
order № 493) and psvv.json (Правила судноплавства на ВВШ, order № 91), the texts the reader shows; «…» marks skipped
paragraphs. The pictures of the signs are the vector copies of the scans of annexes 4 and 5 (water_vec.py).
Run from the repository root:  python3 tools/content/boat_course.py
"""
import io, json, pathlib, shutil

import cairosvg
from PIL import Image

import water_rows
import water_vec

from boat_questions import FORM, ROMAN, WATER, blocks

PDR = pathlib.Path("feature/learn/src/main/assets")
OUT = pathlib.Path("feature/car/src/main/assets/courses")
SIGNS = PDR / "water"
FORM_URL = "https://zakon.rada.gov.ua/laws/show/z0913-22"
WATER_URL = "https://zakon.rada.gov.ua/laws/show/z0872-04"

# (id, title, icon, cards); a card: title, scene, clauses «f:<section>.<point>#<paragraphs>» or «w:<point>#…».
LESSONS = [
    ("docs", "Судно, документи і посвідчення", "badge", [
        ("Мале судно", "boat_sizes", ["w:1.1#0,10"]),
        ("Водний мотоцикл", None, ["w:1.1#0,4"]),
        ("Реєстрація й суднові документи", None, ["f:2.3#0"]),
        ("Документ на право управління", None, ["f:2.6"]),
    ]),
    ("launch", "Вихід у плавання і жилети", "lifebuoy", [
        ("Коли дозволено вихід", "boat_checklist", ["f:5.3"]),
        ("Перевірка перед виходом", None, ["f:2.9#1"]),
        ("Жилети на борту", "boat_vest", ["f:2.8#0"]),
        ("Діти, холодна вода, гідроцикл", "boat_vest", ["f:2.8#1,2,3,4"]),
        ("Погода й сезон", None, ["f:2.7#0"]),
    ]),
    ("rightofway", "Розходження та обгін", "swap", [
        ("Зустрічні курси", "boat_headon", ["f:2.24#0,1"]),
        ("Курси, що перетинаються", "boat_crossing", ["f:2.24#0,2"]),
        ("Два вітрильні судна", None, ["f:2.24#0,3,4,5,6"]),
        ("Мотор і вітрило", "boat_sail", ["f:2.24#0,7"]),
        ("Обгін", "boat_overtake", ["f:2.13#0,1"]),
        ("Де обгін заборонено", None, ["f:2.13#2,3,4,5"]),
    ]),
    ("speed", "Швидкість, стоянка і судновий хід", "speed", [
        ("Хвиля біля інших суден", "boat_wake", ["f:2.12"]),
        ("Межа 15 км/год", None, ["f:2.16#0,3,4,5"]),
        ("Поза судновим ходом", "boat_channel", ["f:2.17#0"]),
        ("Перетин суднового ходу", None, ["f:2.17#1"]),
        ("Де не можна зупинятися", None, ["f:2.16#0,6,7,8,9"]),
    ]),
    ("jetski", "Гідроцикл і розваги на воді", "jetski", [
        ("Коли дозволено гідроцикл", None, ["f:2.23"]),
        ("Перехід до зони розваг", "boat_jetski_zone", ["f:2.20#0,1"]),
        ("Заборони під час переходу", None, ["f:2.20#2,3,4,5,6,7"]),
        ("Буксирування", "boat_tow", ["f:3.7", "f:3.8#1"]),
        ("Прокат", None, ["f:2.21#0"]),
    ]),
    ("anatomy", "Човен, мотор і вогні", "engine", [
        ("Підвісний двигун", "boat_parts", ["f:1.2#0,6"]),
        ("Запуск мотора", "boat_motor", ["f:5.5#0,13"]),
        ("Вогні вночі", None, ["w:3.13.1.1", "w:3.13.1.2", "w:3.13.1.3"]),
        ("Судно до 7 метрів", None, ["w:3.13.2"]),
        ("Вогонь на стоянці", None, ["w:3.20.4"]),
    ]),
    ("rescue", "Аварія, допомога і рятування", "sos", [
        ("Аварійна подія", None, ["f:5.4#9,10,11,12"]),
        ("Сигнали лиха", None, ["w:3.30.1"]),
        ("Людина у воді", "boat_mob", ["f:5.4#0,7"]),
        ("Допомога іншому судну", None, ["w:1.17.2"]),
        ("Погода погіршилась", None, ["f:5.4#0,8"]),
    ]),
    ("forbidden", "Заборони і довкілля", "block", [
        ("Без документів", None, ["f:5.5#0,1,2,3,4"]),
        ("Стан судноводія", None, ["f:5.5#0,6,7"]),
        ("На ходу", None, ["f:5.5#0,10,11"]),
        ("Саморобні засоби", None, ["f:5.5#0,12"]),
        ("Заборонені місця", None, ["f:2.14#0"]),
        ("Сміття й пальне", None, ["f:6.2"]),
    ]),
]

# Where the sign itself is in the picture of its table row; several boxes stand side by side.
# The boxes are in units of 1 / ZOOM px (psvv_figs.CRISP_ZOOM).
ZOOM = 2
SIGNALS = [
    [(288, 84, 484, 264)], [(288, 84, 484, 264)], [(288, 84, 484, 264)], [(286, 50, 482, 232)], [(290, 83, 484, 264)],
    [(495, 152, 1172, 746)], [(763, 12, 1168, 158)], [(272, 49, 464, 230)], [(272, 49, 464, 232)], [(272, 49, 464, 230)],
    [(272, 50, 464, 232)], [(80, 148, 425, 350)], [(296, 84, 520, 294)], [(299, 50, 520, 268)], [(320, 48, 504, 142)],
    [(244, 50, 578, 236)], [(870, 12, 1112, 48)],
]
SHORE = [
    [(207, 262, 640, 425)], [(207, 262, 640, 480)], [(207, 262, 640, 436)], [(207, 250, 640, 590)],
    [(285, 245, 350, 302), (280, 676, 372, 770), (280, 885, 372, 945)],
    [(270, 238, 362, 302), (270, 930, 362, 1062), (270, 1062, 362, 1268), (270, 1268, 362, 1550)],
    [(690, 312, 1180, 790)], [(207, 246, 640, 497)], [(207, 250, 640, 357)], [(207, 250, 640, 422)],
    [(690, 250, 1182, 425)], [(690, 290, 1182, 640)],
]
FLOATING = [
    [(290, 845, 430, 965), (590, 838, 725, 965), (340, 1175, 410, 1248), (620, 1175, 690, 1252)],
    [(258, 210, 350, 308), (566, 255, 634, 340)], [(320, 206, 420, 302), (562, 240, 632, 336)], [(316, 214, 412, 308), (564, 244, 636, 344)],
    [(236, 212, 362, 332), (582, 212, 706, 332)], [(400, 210, 542, 348), (430, 350, 510, 494), (438, 496, 520, 668)],
    [(262, 214, 408, 360), (536, 214, 682, 360)],
]

# Signs shown by their own pictures: rows of numbers of water_vec.PICS; (n, from, to) is a part of a picture that holds
# both variants of a mark («… або …»). The others are the boxes above, cut out of the table (they need its words).
DRAWN = {
    "s01": [[158]], "s02": [[160]], "s03": [[161]], "s04": [[162]], "s05": [[163]], "s08": [[172]], "s09": [[174]], "s10": [[175]], "s11": [[176]],
    "s12": [[178]], "s13": [[179]], "s14": [[181]], "s15": [[182]], "s16": [[183], [184]], "s17": [[171]],
    "b01": [[194, 195]], "b02": [[208, 209]], "b03": [[210, 211]], "b04": [[214, 215], [216, 217], [219, 220]], "b05": [[221, 224, 226]],
    "b06": [[228, 231, 234, 237]], "b07": [[240]], "b08": [[241, 242]], "b09": [[245, 246]], "b10": [[247, 248], [251, 252]],
    "p01": [[255, 256, 259, 260]], "p02": [[(261, 0, .39), (262, .03, .29)]], "p03": [[268, (269, 0, .27)]], "p04": [[272, (273, 0, .33)]],
    "p05": [[(276, 0, .26), (276, .74, 1)]], "p06": [[280, 281, 282]], "p07": [[(283, 0, .34), (283, .66, 1)]],
}
PX = 5  # px of the picture for one px of the scan


def drawn(rows):
    """The vector pictures side by side, on one base line; every column is centred."""
    def one(item):
        n, a, b = item if isinstance(item, tuple) else (item, 0, 1)
        w, h, svg = water_vec.PICS[n]
        im = Image.open(io.BytesIO(cairosvg.svg2png(bytestring=svg.encode(), output_width=w * PX, output_height=h * PX))).convert("RGB")
        return im.crop((round(a * im.width), 0, round(b * im.width), im.height))

    grid = [[one(i) for i in row] for row in rows]
    cols = [max(r[c].width for r in grid) for c in range(len(grid[0]))]
    gap = 14 * PX
    heights = [max(i.height for i in r) for r in grid]
    sheet = Image.new("RGB", (sum(cols) + gap * (len(cols) - 1), sum(heights) + gap // 2 * (len(grid) - 1)), "white")
    y = 0
    for r, h in zip(grid, heights):
        x = 0
        for i, w in zip(r, cols):
            sheet.paste(i, (x + (w - i.width) // 2, y + h - i.height))
            x += w + gap
        y += h + gap // 2
    return sheet


def quote(ref):
    ref, _, picked = ref.partition("#")
    book, name = ref.split(":")
    if book == "f":
        s, n = name.split(".")
        section, label = int(s), f"Типова форма місцевих правил, розділ {ROMAN[int(s)]}, п. {n}"
        point = next(p for p in FORM[section - 1]["points"] if p["n"] == n)
    else:
        section, n, label = int(name.split(".")[0]), name, f"Правила судноплавства на ВВШ, п. {name}"
        point = next(p for p in WATER[section - 1]["points"] if p["n"] == name)
    all_blocks = blocks(point)
    chosen = [int(i) for i in picked.split(",")] if picked else [i for i, b in enumerate(all_blocks) if b.get("text")]
    paragraphs, before = [], -1
    for i in chosen:
        if i > before + 1:
            paragraphs.append("…")
        b = all_blocks[i]
        paragraphs.append(f"{b['mark']} {b['text']}" if b.get("mark") else b["text"])
        before = i
    if before < max(i for i, b in enumerate(all_blocks) if b.get("text")):
        paragraphs.append("…")
    return {"label": label, "book": "boat" if book == "f" else "psvv", "section": section, "point": n, "text": paragraphs}


def unframed(part):
    """Cuts off the lines of the table left along the upper and the lower edge."""
    grey = part.convert("L")

    def line(y):
        return sum(grey.getpixel((x, y)) < 110 for x in range(part.width)) > part.width * 0.8

    top = max([y + 1 for y in range(8 * ZOOM) if line(y) and not line(12 * ZOOM)], default=0)
    bottom = min([y for y in range(part.height - 8 * ZOOM, part.height) if line(y) and not line(part.height - 12 * ZOOM)], default=part.height)
    return part.crop((0, top, part.width, bottom))


def signs(section, first, boxes, prefix):
    """Signs of annex 4 (section 12) or 5 (section 13) with the looks, lights and remarks of the official table (water_rows.py)."""
    out = []
    for k, crop in enumerate(boxes):
        point = WATER[section - 1]["points"][first + k]
        tables = [b for b in point["blocks"] if b["t"] == "img"]
        texts = [b["text"] for b in point["blocks"] if b["t"] == "p"]
        if section == 12:
            name = texts[0].split(" · ")[0].removeprefix(point["n"] + ".").split(" (див.")[0]
            about = next(t for t in texts if "Для " in t).split(" · ")[0]
        else:
            name = texts[0].split(" · ")[0].removeprefix(point["n"])
            about = name
        name = name.split(" Для ")[0].split(" 1 – ")[0].strip()
        about = about[about.index("Для "):]
        if prefix == "b" and point["n"] == "05":  # one row of the table for each kind of vessel
            about = "\n".join([about] + [t.split(" · ")[0] for t in texts if t.startswith("Для ")])
        picture = Image.open(PDR / tables[0]["src"]).convert("RGB")
        parts = [unframed(picture.crop([v * ZOOM for v in box])) for box in crop]
        gap = 28 * ZOOM
        w, h = sum(p.width for p in parts) + gap * (len(parts) - 1), max(p.height for p in parts)
        sheet, x = Image.new("RGB", (w, h), "white"), 0
        for p in parts:
            sheet.paste(p, (x, h - p.height))
            x += p.width + gap
        if f"{prefix}{k + 1:02}" in DRAWN:
            sheet = drawn(DRAWN[f"{prefix}{k + 1:02}"])
            w, h = sheet.size
        file = f"water/{prefix}{k + 1:02}.webp"
        sheet.save(PDR / file, lossless=True)
        row = water_rows.ROWS[f"{prefix}{k + 1:02}"]
        out.append({
            "id": f"{prefix}{k + 1:02}", "index": point["n"], "name": name, "about": about, "image": file, "w": w, "h": h,
            "top": row.get("top", "looks" not in row), "looks": water_rows.as_json(row.get("looks"), water_vec.PICS),
            "lights": water_rows.as_json(row.get("lights"), water_vec.PICS), "notes": row.get("notes", []),
            "section": section, "at": first + k,
        })
    return out


def main():
    lessons = [
        {"id": i, "title": t, "icon": icon, "cards": [{"title": ct, "scene": s, "quotes": [quote(q) for q in refs]} for ct, s, refs in cards]}
        for i, t, icon, cards in LESSONS
    ]
    (OUT / "boat.json").write_text(json.dumps({
        "id": "boat",
        "lessons": lessons,
        "sources": [
            {"title": "Типова форма місцевих правил плавання, наказ Мінінфраструктури № 493", "url": FORM_URL},
            {"title": "Правила судноплавства на внутрішніх водних шляхах, наказ Мінтрансу № 91", "url": WATER_URL},
        ],
    }, ensure_ascii=False, indent=1) + "\n")
    shutil.rmtree(SIGNS, ignore_errors=True)
    SIGNS.mkdir()
    for n in water_rows.pictures():
        drawn([[n]]).save(SIGNS / f"v{n}.webp", lossless=True)
    groups = [
        {"id": "signals", "title": "Сигнальні знаки", "signs": signs(12, 0, SIGNALS, "s")},
        {"id": "shore", "title": "Берегові знаки", "signs": signs(13, 4, SHORE, "b")},
        {"id": "floating", "title": "Плавучі знаки", "signs": signs(13, 17, FLOATING, "p")},
    ]
    (SIGNS / "signs.json").write_text(json.dumps({"groups": groups}, ensure_ascii=False, indent=1) + "\n")
    print([len(l["cards"]) for l in lessons], [len(g["signs"]) for g in groups])


if __name__ == "__main__":
    main()
