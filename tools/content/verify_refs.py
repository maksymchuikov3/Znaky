"""Checks every ПДР reference of the question bank and fixes or drops the wrong ones.

The «Пояснення» card quotes the clause a question cites, so a wrong reference shows a wrong quote.
References were matched automatically (add_explanations.py); this pass keeps a reference only when
the quoted text really supports the correct answer:

1. Kind: a question on signs (tr-33-*) cites «Знак X», on markings (tr-34) «Розмітка X».
2. Sub-items («12.6 б)»): when the numbers of the correct answer (speeds, distances) are not in the
   cited item but are in another item of the same point, that item is cited, word for word from
   pdr.json (130 km/h for cars on a motorway is 12.6 ґ), not б)).
3. Relevance: the quote must share enough words with the question and its correct answer, and every
   number of the correct answer (speeds, distances, times) must appear in the quote. Otherwise the
   reference is dropped: the card then shows only the correct answer and a link to the ПДР section.
   KEEP lists references checked by hand that pass although the words differ.

Idempotent. Run from the repository root:  python3 tools/content/verify_refs.py [--dry]
"""
import collections, json, pathlib, re, sys

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
P = pathlib.Path("feature/learn/src/main/assets/pdr/pdr.json")
DRY = "--dry" in sys.argv
MIN_COVER = 0.3

# Checked by hand: the clause is the right one although few words repeat.
KEEP = {
    ("o-9-38", "9.4"),  # «подавання попереджувального сигналу не дає водієві переваги»
    ("o-48-48", "Знак 3.3"),  # the sign shows the mass (8 т): «якщо на знаку не зазначена маса»
}
# Checked by hand in tools/content/manual_refs.txt: every listed reference is kept.
KEEP |= {(line.split(" ", 1)[0].lstrip("!"), k.strip())
         for line in (pathlib.Path(__file__).with_name("manual_refs.txt").read_text().splitlines())
         if line.strip() and not line.startswith("#") for k in line.split(" ", 1)[1].split(";")}
# Checked by hand: wrong clause although words repeat.
DROP = {
    # The answer is in the general paragraph printed after these signs, not in the sign itself.
    ("o-33.1-336", "Знак 1.40"), ("o-33.1-337", "Знак 1.40"), ("o-33.3-272", "Знак 3.45"),
}
# Checked by hand: the right clause (picture: ordinary road outside a settlement → 90 km/h for cars).
OVERRIDE = {
    "o-12-6": ["12.6 ґ)"], "o-12-8": ["12.6 ґ)"],
    "o-2-4": ["2.10 в)", "2.10 г)"],  # the answer joins both items: не переміщати… + домедична допомога
    "o-52-38": ["12.6 г)"], "o-52-39": ["12.6 г)"],  # buses: 90 km/h
}

STOP = set("""що це як чи на в у з із до від за при по про та і й або не він вона воно вони його їх має мають може можуть
цей ця ці яка який які якщо коли де для під над між через також повинен повинні водій водія водієві транспортного засобу
засоби засобів руху дороги""".split())


def toks(s):
    return {w[:5] for w in re.findall(r"[а-яіїєґ]+|\d+", s.lower()) if (len(w) > 2 or w.isdigit()) and w not in STOP}


def numbers(s):
    return {n for n in re.findall(r"\d+", s) if len(n) > 1 or n not in "12345"}


def main():
    source = Q.read_text()
    d = json.loads(source)
    p = json.loads(P.read_text())
    rules = d["rules"]
    points = {(s["n"], pt["n"]): pt for s in p["sections"] for pt in s["points"]}
    report = collections.defaultdict(list)
    for q in d["questions"]:
        refs = q.get("ruleRefs") or []
        if not refs:
            continue
        topic = q["topicId"]
        answer = next(a["text"] for a in q["answers"] if a["id"] == q["correctAnswerId"])
        if q["id"] in OVERRIDE and refs != OVERRIDE[q["id"]]:
            report["set by hand"].append((q["id"], refs, OVERRIDE[q["id"]]))
            refs = OVERRIDE[q["id"]]
            for r in refs:
                if r not in rules:
                    n, mark = r.split(" ")
                    pt = points[(int(n.split(".")[0]), n)]
                    head = next(b["text"] for b in pt["blocks"] if b["t"] != "li")
                    rules[r] = f"{head} … {mark} " + next(b["text"] for b in pt["blocks"] if b.get("mark") == mark)
        kept = []
        for ref in refs:
            new = ref
            # 1. Kind of the cited code.
            # Clauses of other official documents (other_docs.json) are all checked by hand.
            by_hand = q["id"] in OVERRIDE or (q["id"], ref) in KEEP or not re.match(r"\d|Знак |Розмітка ", ref)
            if by_hand:
                kept.append(ref)
                continue
            if topic.startswith("tr-33") and new.startswith("Розмітка "):
                new = "Знак " + new.removeprefix("Розмітка ")
            elif topic == "tr-34" and new.startswith("Знак "):
                new = "Розмітка " + new.removeprefix("Знак ")
            if new != ref and new not in rules:
                # The sign text word for word from section 33 (34 for markings) of the Rules.
                code = new.split(" ", 1)[1]
                pt = points.get((33 if new.startswith("Знак ") else 34, code))
                if pt:
                    rules[new] = " ".join(b.get("text", "") for b in pt["blocks"]).strip()
            if new != ref and new not in rules:
                report["dropped (no such sign/marking)"].append((q["id"], ref))
                continue
            # 2. The sub-item that matches the answer.
            m = re.fullmatch(r"(\d+(?:\.\d+)+) ([а-яіїєґ]\))", new)
            if m and new in rules:
                n = m.group(1)
                pt = points.get((int(n.split(".")[0]), n))
                items = [b for b in (pt or {}).get("blocks", []) if b["t"] == "li"]
                if items:
                    ta = toks(q["text"] + " " + answer)
                    score = lambda b: len(ta & toks(b["text"])) + 5 * len(numbers(answer) & numbers(b["text"]))
                    best = max(items, key=score)
                    cur = next((b for b in items if b.get("mark") == m.group(2)), None)
                    need = numbers(answer)
                    # Only a number of the answer (a speed, a distance) can prove another item is meant.
                    wrong_item = cur is None or bool(need - numbers(cur["text"]))
                    if best.get("mark") != m.group(2) and wrong_item and need <= numbers(best["text"]):
                        key = f"{n} {best['mark']}"
                        head = rules[new].split(" … ")[0]
                        if key not in rules:
                            rules[key] = f"{head} … {best['mark']} {best['text']}"
                        report["switched sub-item"].append((q["id"], new, key))
                        new = key
            text = rules.get(new, "")
            qa = toks(q["text"] + " " + answer)
            cover = len(qa & toks(text)) / max(1, len(qa))
            missing = numbers(answer) - numbers(text)
            if (q["id"], new) in DROP or cover < MIN_COVER or missing:
                report["dropped (quote does not support the answer)"].append((q["id"], new, round(cover, 2), sorted(missing)))
                continue
            if new != ref and not new[0].isdigit():
                report["renamed"].append((q["id"], ref, new))
            kept.append(new)
        if kept:
            q["ruleRefs"] = kept
        else:
            q.pop("ruleRefs", None)
    used = {r for q in d["questions"] for r in q.get("ruleRefs", [])}
    for k, v in report.items():
        print(f"{k}: {len(v)}")
        for row in v:
            print("   ", *row)
    print("questions with a reference:", sum(1 for q in d["questions"] if q.get("ruleRefs")), "| clauses used:", len(used))
    d["rules"] = {k: v for k, v in rules.items() if k in used or not re.match(r"^(\d|Знак |Розмітка )", k)}
    before = json.loads(source)
    if DRY or (d["questions"], d["rules"]) == (before["questions"], before["rules"]):
        print("no changes")
        return
    d["version"] += 1
    Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")


main()
