"""Adds ПДР references checked by hand (manual_refs.txt) to official questions that have none.

Each line of manual_refs.txt is «<question id> <key>[;<key>…]»; «!<question id> …» replaces the references
the question already has. A row of the
size table of 22.5 а) has a key in SIZES. A key is a point («4.1»), a sub-item
(«15.9 г)», quoted as «<head of the point> … г) <item>»), a paragraph («16.12 абз. 3»), a term of 1.10 («1.10 «тротуар»») or a sign /
marking («Знак 3.35», «Розмітка 1.1»), its paragraph («Знак 5.11 абз. 2») or a general
paragraph of the sign group (GENERAL), all word for word from pdr.json. A clause already in the pack
gets its text from pdr.json again, so every quote is complete and current. Keys never contain a comma. Questions and answers are not changed.
Idempotent. Run from the repository root before verify_refs.py:  python3 tools/content/manual_refs.py
"""
import json, pathlib, re

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
P = pathlib.Path("feature/learn/src/main/assets/pdr/pdr.json")
LIST = pathlib.Path(__file__).with_name("manual_refs.txt")
# Items whose meaning is in the paragraphs under them (hand signals of the controller, number plates).
WITH_PARAGRAPHS = {"8.8", "2.9", "31.4.7"}
# The general paragraphs of a sign group are printed under its last sign (marking): (code of that sign,
# first words of the excerpt, first words after it or None for the end of the paragraph).
NOT_COVERED = "Не поширюється дія знаків:"  # head of the exceptions listed under sign 3.45
GENERAL = {
    "33.1 (відстань встановлення)": ("Знак 1.40", "Попереджувальні знаки, крім", None),
    "33.1 (знаки 1.6 і 1.7)": ("Знак 1.41", "Знаки 1.6 і 1.7", None),
    "33.1 (знаки 1.29 і 1.30)": ("Знак 1.41", "Знаки 1.29 і 1.30", None),
    "33.1 (знаки 1.31.1-1.31.6)": ("Знак 1.41", "Знак 1.31.1 установлюється", None),
    "33.1 (знак 1.37)": ("Знак 1.41", "Знак 1.37 може", None),
    "33.1 (повторення знаків)": ("Знак 1.41", "Поза населеними пунктами знаки 1.8", None),
    "33.1 (тимчасові знаки)": ("Знак 1.41", "Знаки 1.10, 1.12", None),
    "33.2 (повторення знака 2.1)": ("Знак 2.6", "Поза населеними пунктами на дорогах", None),
    "33.2 (знак 2.1 перед знаком 2.2)": ("Знак 2.6", "Якщо безпосередньо перед перехрестям", None),
    "33.3 (маршрутні транспортні засоби)": ("Знак 3.45", "3.1, 3.2, 3.21-3.24, 3.34 -", None),
    "33.3 (особи з інвалідністю)": ("Знак 3.45", "3.1, 3.2, 3.35-3.38, а також", None),
    "33.3 (обслуговування громадян і підприємств)": ("Знак 3.45", "3.1-3.8, 3.11 -", None),
    "33.3 (вантажні автомобілі)": ("Знак 3.45", "3.3 - на вантажні", None),
    "33.3 (таксі)": ("Знак 3.45", "3.35-3.38 - на таксі", None),
    "33.3 (знаки 3.22-3.24)": ("Знак 3.45", "Дія знаків 3.22-3.24", None),
    "33.3 (бік дороги)": ("Знак 3.45", "Дія знаків 3.9, 3.10", None),
    "33.3 (знаки 3.36 і 3.37)": ("Знак 3.45", "У разі одночасного застосування знаків 3.36", None),
    "33.3 (розмітка 1.4 і 1.10.1)": ("Знак 3.45", "Знак 3.34 може застосовуватися", None),
    "33.4 (напрямки руху)": ("Знак 4.6", "Рух лише у напрямках", None),
    "33.4 (розворот)": ("Знак 4.24", "Знаки 4.3, 4.5 і 4.6", " Дія знаків 4.1-4.6 не"),
    "33.4 (маршрутні транспортні засоби)": ("Знак 4.24", "Дія знаків 4.1-4.6 не", " Дія знаків 4.1-4.6 поширюється"),
    "33.4 (перехрещення)": ("Знак 4.24", "Дія знаків 4.1-4.6 поширюється", " Дія знака 4.1,"),
    "33.4 (знак 4.1)": ("Знак 4.24", "Дія знака 4.1,", None),
    "33.4 (знак 4.11)": ("Знак 4.24", "Дія знака 4.11", None),
    "33.5 (знаки 5.57-5.60)": ("Знак 5.82.2", "Знаки 5.57-5.60", None),
    "34.1 (лінії 1.1 і 1.3)": ("Розмітка 1.40", "Лінії 1.1 і 1.3", " Лінію розмітки 1.11"),
    "34.1 (лінія 1.2)": ("Розмітка 1.40", "Лінію 1.2, якою", None),
    "34.1 (лінії 1.5-1.8)": ("Розмітка 1.40", "Лінії 1.5-1.8", None),
    "34.1 (вимкнені реверсивні світлофори)": ("Розмітка 1.40", "У разі вимкнення реверсивних", None),
    "34.1 (лінія 1.9 ліворуч)": ("Розмітка 1.40", "Лінію 1.9, що розміщена ліворуч", " Лінію 1.11"),
    "34.1 (лінія 1.11)": ("Розмітка 1.40", "Лінію 1.11 дозволяється", None),
}
# Rows of the size table of 22.5 а): key → (heading row or None, row), read as «Довжина: автопоїзда - 22».
SIZES = {
    "22.5 а) (висота)": (None, "Висота від поверхні дороги:"),
    "22.5 а) (довжина автопоїзда)": ("Довжина:", "автопоїзда"),
    "22.5 а) (виступ вантажу)": (None, "Виступ вантажу за задній габарит транспортного засобу"),
}
GENERAL_UNDER = {code for code, _, _ in GENERAL.values()} - {"Знак 4.6"} | {"Знак 7.30"}


def accepted():
    out = {}
    for line in LIST.read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            qid, keys = line.split(" ", 1)
            out[qid.lstrip("!")] = ([k.strip() for k in keys.split(";")], qid.startswith("!"))
    return out


def numbered(out, key, texts):
    """«<key> абз. K» for each paragraph; an item of a list («… може бути надано:») keeps the head of the list."""
    if len(texts) < 2:
        return
    head = None
    for i, t in enumerate(texts, 1):
        out[f"{key} абз. {i}"] = f"{head} … {t}" if head else t
        if t.endswith(":"):
            head = t
        elif not t.endswith(";"):
            head = None


def paragraphs(out, n, blocks):
    """Parts of a point, word for word: «N а)» (with the paragraphs printed under the item) and «N абз. K».

    K counts the paragraphs outside the lettered items. A point numbered inside another («12.10-1.»)
    also gets a key of its own with everything printed under it.
    """
    head = next((b["text"] for b in blocks if b["t"] != "li"), "")
    plain = [b["text"] for b in blocks if b["t"] == "p"]
    numbered(out, n, plain)
    sub = None
    for b in blocks:
        m = re.match(r"^(\d+(?:\.\d+)*-\d+)\. ", b["text"]) if b["t"] == "p" else None
        if m:
            sub, out[m.group(1)] = m.group(1), b["text"][m.end():]
        elif sub:
            out[sub] += "\n" + (b["mark"] + " " if b.get("mark") else "") + b["text"]
    for i, b in enumerate(blocks):
        if b["t"] != "li" or not b.get("mark"):
            continue
        text = b["text"]
        out[f"{n} {b['mark']}"] = f"{head} … {b['mark']} {text}"
        if n in WITH_PARAGRAPHS and text.endswith(":"):
            for nxt in blocks[i + 1:]:
                if nxt["t"] != "p" or nxt["text"][0].isupper():
                    break
                text += "\n" + nxt["text"]
            out[f"{n} {b['mark']}"] = f"{b['mark']} {text}" if n == "8.8" else f"{head} … {b['mark']} {text}"


def sizes(out, blocks):
    head, item, rows = blocks[0]["text"], blocks[1], blocks[2]["rows"]
    for key, (group, name) in SIZES.items():
        row = next(r for r in rows if name in r)
        value = row[-1].rstrip(";")
        label = " ".join(x for x in (group, name) if x)
        out[key] = f"{head} … {item['mark']} {item['text']} … {' - '.join(rows[0])} … {label}{'' if label.endswith(':') else ' -'} {value}"


def clauses(p):
    """Every quotable key of the Rules with its verbatim text."""
    out, coded = {}, {}
    for s in p["sections"]:
        for pt in s["points"]:
            n, blocks = pt["n"], pt["blocks"]
            if s["n"] in (33, 34):
                # Some codes are printed as several points in a row: their paragraphs are joined.
                coded.setdefault(("Знак " if s["n"] == 33 else "Розмітка ") + n, []).extend(
                    b["text"] for b in blocks if b.get("text"))
            elif n == "1.10":
                cur = None
                for b in blocks[1:]:
                    t = b.get("text", "")
                    m = re.match(r"^([^-–]{2,80}?) [-–] ", t)
                    if m and (cur is None or not cur[1].endswith(":") or not t.startswith("-")):
                        if cur:
                            out[cur[0]] = cur[1]
                        cur = [f"1.10 «{m.group(1).strip()}»", t]
                    elif cur:
                        cur[1] += "\n" + t
                if cur:
                    out[cur[0]] = cur[1]
            else:
                out[n] = "\n".join(
                    (b["mark"] + " " if b["t"] == "li" and b.get("mark") else "") + b.get("text", "") for b in blocks
                ).strip()
                paragraphs(out, n, blocks)
                if n == "22.5":
                    sizes(out, blocks)
    for key, texts in coded.items():
        out[key] = texts[0] if key in GENERAL_UNDER else "\n".join(texts)
        numbered(out, key, texts)
    for key, (code, start, end) in GENERAL.items():
        t = next(t[t.index(start):] for t in coded[code] if start in t)
        t = t[:t.index(end)] if end else t
        # The exceptions are items of one list («3.35-3.38 - на таксі…»): quoted with the head of the list.
        out[key] = f"{NOT_COVERED} … {t}" if start[0].isdigit() else t
    return out


def main():
    source = Q.read_text()
    d = json.loads(source)
    text = clauses(json.loads(P.read_text()))
    rules = d["rules"]
    qs = {q["id"]: q for q in d["questions"]}
    added = 0
    for qid, (keys, replace) in accepted().items():
        q = qs[qid]
        assert all("," not in k for k in keys), (qid, keys)
        if replace or not q.get("ruleRefs"):
            q["ruleRefs"] = keys
            added += 1
        for k in q["ruleRefs"]:
            if k not in text:
                assert k in rules, (qid, k, "not in pdr.json")
    for q in d["questions"]:
        for k in q.get("ruleRefs") or []:
            rules[k] = text.get(k) or rules[k]
    print("added:", added, "| questions with a reference:", sum(1 for q in d["questions"] if q.get("ruleRefs")))
    if json.loads(source) == d:
        print("no changes")
        return
    d["version"] += 1
    Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    main()
