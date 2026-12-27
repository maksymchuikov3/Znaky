"""Imports the official ГСЦ МВС question bank into core/data/src/main/assets/content/questions.json.

Source: «Екзаменаційні питання та відповіді для складення іспиту з теоретичної підготовки /
перепідготовки водіїв транспортних засобів», наказ ГСЦ МВС № 225 від 29.10.2025
(https://hsc.gov.ua → «Питання та іспит з ПДР»): 2 332 questions in 63 sections, 1 168 pictures.

The official files are a PDF with a text layer (questions) and a scanned answer table, and hsc.gov.ua
is not reachable from CI, so the import reads a machine-readable extraction of those files:

    --bank  a folder with data/questions.json + images/ in the format of github.com/Brut322/pdr-test
            ({"questions": [{"id", "section", "number", "text", "options", "correctNumber", "images"}]})
    --check one or more other independent extractions of the same order, used only to cross-check the
            correct answers: github.com/punjet/PDRAnkiDeck (data/questions.json) and
            github.com/Emf1k/pdr-test-2026 (data/questions.json). Questions are matched by their text
            and answer options; the import stops if a question's answer disagrees with the majority.

Only the official material is taken (question text, options, the correct option, the pictures);
explanations and other work of those projects are not copied.

Run from the repository root:
    python3 tools/content/official_bank.py --bank <pdr-test> --check <PDRAnkiDeck> <pdr-test-2026>
then python3 tools/content/build_pack.py for the extra courses (moto, boat, officer).

Topics and questions of the road programme are replaced; the «mo-», «bt-» and «of-» ones are kept.
Pictures are copied unchanged (the original JPEG/PNG from the official file) into core/data/src/main/assets/content/img/.
"""
import argparse
import collections
import json
import pathlib
import re
import sys

from PIL import Image

PACK = pathlib.Path("core/data/src/main/assets/content/questions.json")
IMG = pathlib.Path("core/data/src/main/assets/content/img")
KEEP = ()  # own questions removed 2026-12-03: only the official bank

ROAD = ["A1", "A", "B1", "B", "C1", "C", "D1", "D", "BE", "C1E", "CE", "D1E", "DE", "T"]
GROUPS = {  # sections 40–63: extra questions for one group of categories
    "a": (["A1", "A"], "A1, A"),
    "b": (["B1", "B"], "B1, B"),
    "c": (["C1", "C"], "C1, C"),
    "d": (["D1", "D"], "D1, D"),
    "e": (["BE", "C1E", "CE", "D1E", "DE"], "BE, C1E, CE, D1E, DE"),
    "t": (["T"], "T"),
}
PARTS = [  # the four parts of every group, in order
    ("Загальні питання", "TRAFFIC_RULES"),
    ("Будова і терміни", "VEHICLE"),
    ("Юридична відповідальність", "TRAFFIC_RULES"),
    ("Безпека", "ROAD_SAFETY"),
]

# ПДР section titles as the rules print them (the bank's headings are upper case and sometimes split).
PDR_TITLES = [
    "Загальні положення", "Обов'язки і права водіїв механічних транспортних засобів",
    "Рух транспортних засобів із спеціальними сигналами", "Обов'язки і права пішоходів", "Обов'язки і права пасажирів",
    "Вимоги до велосипедистів", "Вимоги до осіб, які керують гужовим транспортом, і погоничів тварин",
    "Регулювання дорожнього руху", "Попереджувальні сигнали", "Початок руху та зміна його напрямку",
    "Розташування транспортних засобів на дорозі", "Швидкість руху", "Дистанція, інтервал, зустрічний роз'їзд", "Обгін",
    "Зупинка і стоянка", "Проїзд перехресть", "Переваги маршрутних транспортних засобів",
    "Проїзд пішохідних переходів і зупинок транспортних засобів", "Користування зовнішніми світловими приладами",
    "Рух через залізничні переїзди", "Перевезення пасажирів", "Перевезення вантажу",
    "Буксирування та експлуатація транспортних составів", "Навчальна їзда", "Рух транспортних засобів у колонах",
    "Рух у житловій та пішохідній зоні", "Рух по автомагістралях і дорогах для автомобілів",
    "Рух по гірських дорогах і на крутих спусках", "Міжнародний рух", "Номерні, розпізнавальні знаки, написи і позначення",
    "Технічний стан транспортних засобів та їх обладнання", "Окремі питання дорожнього руху, що потребують узгодження",
    "Дорожні знаки", "Дорожня розмітка",
]
SIGN_GROUPS = ["Попереджувальні знаки", "Знаки пріоритету", "Заборонні знаки", "Наказові знаки",
               "Інформаційно-вказівні знаки", "Знаки сервісу", "Таблички до дорожніх знаків"]
OTHER = {  # sections 35–39
    35: ("rs-35", "Основи безпечного водіння", "ROAD_SAFETY"),
    36: ("tr-36", "Основи права в галузі дорожнього руху", "TRAFFIC_RULES"),
    37: ("fa-37", "Надання домедичної допомоги", "FIRST_AID"),
    38: ("rs-38", "Етика водіння, культура та відпочинок водія", "ROAD_SAFETY"),
    39: ("tr-39", "Європротокол", "TRAFFIC_RULES"),
}


def topic_of(section: str):
    """(id, number, title, block, categories) of an official section «1», «8.1», «33.4», «45»."""
    major, _, minor = section.partition(".")
    n = int(major)
    if n <= 34:
        if n == 33:
            g = int(minor)
            return f"tr-33-{g}", f"33.{g}", SIGN_GROUPS[g - 1], "TRAFFIC_RULES", ROAD
        # 8.1/8.2 and 16.1/16.2 split one ПДР section by regulated and unregulated crossings: one topic each.
        return f"tr-{n:02d}", str(n), PDR_TITLES[n - 1], "TRAFFIC_RULES", ROAD
    if n in OTHER:
        tid, title, block = OTHER[n]
        return tid, str(n), title, block, ROAD
    group = "abcdet"[(n - 40) // 4]
    title, block = PARTS[(n - 40) % 4]
    cats, label = GROUPS[group]
    return f"cat-{group}-{n}", str(n), f"Категорії {label}: {title[0].lower()}{title[1:]}", block, cats


def norm(s: str) -> str:
    return re.sub(r"[^0-9a-zа-яіїєґ']+", "", s.lower().replace("’", "'"))


def load_checks(paths):
    """Other extractions: question text → list of (normalised options, correct option text)."""
    out = []
    for p in paths:
        data = json.loads((pathlib.Path(p) / "data/questions.json").read_text())
        rows = data["questions"] if isinstance(data, dict) else data
        index = collections.defaultdict(list)
        for q in rows:
            text = q.get("text") or q.get("question")
            n = q.get("correctNumber") or q.get("correct_answer")
            opts = q["options"]
            if text and n and 1 <= n <= len(opts):
                index[norm(text)].append((sorted(map(norm, opts)), norm(opts[n - 1])))
        out.append((p, index))
    return out


def picture(bank: pathlib.Path, files, qid: str) -> str:
    """Copies the question's official picture byte for byte (no resizing, denoising or re-encoding,
    so it looks exactly as in the ГСЦ file); two pictures are placed side by side in a lossless PNG."""
    stem = re.sub(r"[^0-9a-z]+", "_", qid.lower()).strip("_")
    if len(files) == 1:
        src = bank / files[0]
        name = stem + src.suffix.lower()
        (IMG / name).write_bytes(src.read_bytes())
        return f"content/img/{name}"
    ims = []
    for f in files:
        im = Image.open(bank / f)
        ims.append(im.convert("RGBA") if im.mode in ("RGBA", "LA", "P") else im.convert("RGB"))
    h = max(i.height for i in ims)
    sheet = Image.new("RGB", (sum(i.width for i in ims) + 24 * (len(ims) - 1), h), "white")
    x = 0
    for i in ims:
        sheet.paste(i, (x, (h - i.height) // 2), i if i.mode == "RGBA" else None)
        x += i.width + 24
    name = stem + ".png"
    sheet.save(IMG / name, "PNG", optimize=True)
    return f"content/img/{name}"


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--bank", required=True)
    ap.add_argument("--check", nargs="*", default=[])
    args = ap.parse_args()
    bank = pathlib.Path(args.bank)
    rows = json.loads((bank / "data/questions.json").read_text())["questions"]
    checks = load_checks(args.check)

    IMG.mkdir(parents=True, exist_ok=True)
    for old in [*IMG.glob("*.webp"), *IMG.glob("*.jpeg"), *IMG.glob("*.png")]:
        old.unlink()

    topics, questions, problems = {}, [], []
    agree = collections.Counter()
    for q in rows:
        tid, number, title, block, cats = topic_of(q["section"])
        topics.setdefault(tid, {"id": tid, "number": number, "title": title, "block": block})
        opts = [o.strip() for o in q["options"]]
        correct = q["correctNumber"]
        assert 1 <= correct <= len(opts), q["id"]
        # Cross-check: every other extraction that has this question must name the same option.
        mine = norm(opts[correct - 1])
        votes, against = 1, []
        for name, index in checks:
            same = [c for o, c in index.get(norm(q["text"]), []) if o == sorted(map(norm, opts))]
            if not same:
                continue
            if mine in same:
                votes += 1
            else:
                against.append(name)
        agree[votes] += 1
        if against:
            problems.append((q["id"], votes, len(against), *against))
        qid = "o-" + q["id"]
        item = {
            "id": qid,
            "topicId": tid,
            "text": re.sub(r"\s+", " ", q["text"]).strip(),
            "answers": [{"id": "abcdef"[i], "text": re.sub(r"\s+", " ", o)} for i, o in enumerate(opts)],
            "correctAnswerId": "abcdef"[correct - 1],
            "categories": cats,
        }
        files = q.get("images") or ([q["image"]] if q.get("image") else [])
        if files:
            item["image"] = picture(bank, files, qid)
        questions.append(item)

    # A disagreement is settled by the majority; without a majority for the bank's answer the import stops.
    print("answer checks (number of extractions that agree):", dict(sorted(agree.items())))
    if problems:
        print(f"{len(problems)} answers differ in a check (the majority is kept):")
        for p in problems:
            print("  ", *p)
        unsettled = [p for p in problems if p[1] <= p[2]]
        if unsettled:
            sys.exit(f"{len(unsettled)} answers have no majority: check them by the official answer table")

    pack = json.loads(PACK.read_text())
    pack["topics"] = sorted(topics.values(), key=lambda t: [int(x) for x in t["number"].split(".")]) + \
        [t for t in pack["topics"] if t["id"].startswith(KEEP)]
    pack["questions"] = questions + [q for q in pack["questions"] if q["topicId"].startswith(KEEP)]
    # The order, its date and the day of the last check: tools/content/sources.py, to run after this import.
    pack["version"] = max(pack["version"], 4)
    PACK.write_text(json.dumps(pack, ensure_ascii=False, indent=1) + "\n")
    print(len(topics), "official topics,", len(questions), "official questions,",
          sum(1 for q in questions if "image" in q), "pictures")


if __name__ == "__main__":
    main()
