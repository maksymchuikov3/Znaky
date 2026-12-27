"""Adds the official questions for boat skippers to the content pack.

boat_questions.json holds the wording of the list (order № 144 of 14.04.2023) word for word, boat_questions.txt the
right option of each question and the clauses that prove it, both checked by hand. Only these questions are bundled:
the list itself has no key. The clauses are copied from psvv.json and boat.json, the texts the reader shows.
Idempotent. Run from the repository root:  python3 tools/content/boat_questions.py
"""
import json, pathlib, re

HERE = pathlib.Path(__file__).parent
Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
IMG = pathlib.Path("core/data/src/main/assets/content/img")
PDR = pathlib.Path("feature/learn/src/main/assets/pdr")
ROMAN = ["", "I", "II", "III", "IV", "V", "VI", "VII"]
TOPICS = [
    ("bt-rozkhodzhennia", "1", "Човен: розходження й обгін"),
    ("bt-ruh", "2", "Човен: рух, документи, рятувальні засоби"),
    ("bt-vohni", "3", "Човен: вогні, аварії й сигнали лиха"),
    ("bt-znaky", "4", "Човен: знаки й мости"),
]
WATER, FORM = (json.loads((PDR / f"{n}.json").read_text())["sections"] for n in ("psvv", "boat"))


def blocks(point):
    return [b for b in point["blocks"] if b["t"] != "note"]


def clause(ref):
    """Key and text of a clause: the quoted paragraphs joined with « … », word for word."""
    ref, _, picked = ref.partition("#")
    book, name = ref.split(":", 1)
    if book == "f":
        s, n = name.split(".")
        key, point = f"Типова форма розд. {ROMAN[int(s)]} п. {n}", next(p for p in FORM[int(s) - 1]["points"] if p["n"] == n)
    elif name.startswith("Д"):
        annex, i = name[1:].split(":")
        points = WATER[7 + int(annex)]["points"]
        if i == "t3":  # the names of the floating signs
            rows = [blocks(p)[1]["text"].split(" Для позначення")[0] for p in points[17:24]]
            return "Правила судноплавства Д5 табл. 3", " … ".join(rows)
        point = points[int(i)]
        key = f"Правила судноплавства Д{annex} " + ("табл. 3 " if annex == "5" else "п. " if annex == "1" else "") + point["n"]
        if annex in "45":
            texts = [b["text"].split(" · ")[0] for b in blocks(point) if b["t"] == "p"]
            if annex == "5":
                texts = texts[:1]
            return key, " … ".join(t for t in texts if t not in ("Жовтий", "–"))
    else:
        key, point = f"Правила судноплавства п. {name}", next(p for p in WATER[int(name.split(".")[0]) - 1]["points"] if p["n"] == name)
    all_blocks = blocks(point)
    chosen = [int(i) for i in picked.split(",")] if picked else range(len(all_blocks))
    parts = [all_blocks[i] for i in chosen]
    if picked:
        marks = [b.get("mark", "") for b in parts if b["t"] == "li"]
        letters = marks and all(re.fullmatch(r"\w\)", m) for m in marks)
        key += " " + (" ".join(marks) if letters else "абз. " + " і ".join(str(i + 1) for i in chosen if i or len(parts) == 1))
    text = " … ".join(" ".join(filter(None, [b.get("mark", "").strip("–"), b["text"]])) for b in parts if b.get("text", "").strip())
    return key, text


def tidy(text):
    return re.sub(r"[;.\s]+$", "", text)


def topic(number, refs):
    if any(r.startswith(("w:Д4", "w:Д5", "w:6.24")) for r in refs):
        return "bt-znaky"
    if any(r.startswith(("w:3.", "w:Д1", "w:1.1")) for r in refs) and not any(r.startswith("w:6.") for r in refs):
        return "bt-vohni"
    if any(r.startswith(("w:6.", "f:2.24", "f:2.13")) for r in refs):
        return "bt-rozkhodzhennia"
    return "bt-ruh"


def main():
    source = Q.read_text()
    d = json.loads(source)
    wording = json.loads((HERE / "boat_questions.json").read_text())
    rules, questions = {}, []
    for line in (HERE / "boat_questions.txt").read_text().splitlines():
        if line.startswith("#"):
            continue
        head, refs = line.split(" | ")
        number, right = head.split(" > ")
        refs = refs.split()
        text, options = wording[number]
        cited = [clause(r) for r in refs]
        for key, value in cited:
            assert "," not in key and value and rules.setdefault(key, value) == value, key
        image = f"o_w_{number}.jpg"
        questions.append({
            "id": f"o-w-{number}", "topicId": topic(number, refs), "text": text,
            "answers": [{"id": i, "text": tidy(o)} for i, o in zip("abc", options)],
            "correctAnswerId": "abc"[int(right) - 1], "categories": ["BOAT"],
            **({"image": f"content/img/{image}"} if (IMG / image).exists() else {}),
            "ruleRefs": [k for k, _ in cited],
        })
    ours = ("Правила судноплавства ", "Типова форма ")
    d["rules"] = {k: v for k, v in d["rules"].items() if not k.startswith(ours)} | rules
    d["topics"] = [t for t in d["topics"] if not t["id"].startswith("bt-")] + [
        {"id": i, "number": n, "title": t, "block": "TRAFFIC_RULES"} for i, n, t in TOPICS
    ]
    d["questions"] = [q for q in d["questions"] if not q["id"].startswith("o-w-")] + questions
    print(len(questions), "questions", {t[0]: sum(q["topicId"] == t[0] for q in questions) for t in TOPICS}, len(rules), "clauses")
    if json.loads(source) == d:
        print("no changes")
        return
    d["version"] += 1
    Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    main()
