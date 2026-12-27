#!/usr/bin/env python3
"""Own short explanations: checks explanations.txt and writes the expert-checked ones to questions.json.

  python3 tools/content/explanations.py                 check, then update questions.json (nothing changes without checked texts)
  python3 tools/content/explanations.py --review x.docx  a file for the expert: question, picture, answers, texts, room for remarks

Drafts never reach the app. Right answers, questions and cited clauses are left as they are.
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
ASSETS = ROOT / "core/data/src/main/assets"
PACK = ASSETS / "content/questions.json"
SOURCE = Path(__file__).with_name("explanations.txt")
MAX = 170

# Left out on purpose: the bank answer differs from the current law or first-aid order, or its source was not read.
# A text of our own must not argue for such an answer.
SKIPPED = {
    "o-14-52", "o-36-8", "o-39-5", "o-46-3",  # disputed, see DISPUTED in RuleQuote.kt
    "o-37-2", "o-37-20", "o-37-22", "o-37-26",  # first aid not in МОЗ order № 441: needs a doctor
    "o-44-4",  # the driver training programme was not read
}
SECOND_PERSON = re.compile(r"\b(ти|тебе|тобі|ви|вас|вам|ваш\w*|твій|твоя|твоє|твої)\b", re.I)


def parse(text):
    items, cur = {}, None
    for n, line in enumerate(text.splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        tag, body = line.split(" ", 1)
        if tag == "@":
            qid, status = body.split(" ", 1)
            if qid in items:
                sys.exit(f"line {n}: {qid} is there twice")
            if status != "чернетка" and not re.fullmatch(r"перевірено: \S.+", status):
                sys.exit(f"line {n}: unknown status «{status}»")
            cur = items[qid] = {"status": status, "why": "", "wrong": {}, "rule": ""}
        elif tag == "+":
            cur["why"] = body
        elif tag == "=":
            cur["rule"] = body
        elif re.fullmatch("[a-e]", tag):
            cur["wrong"][tag] = body
        else:
            sys.exit(f"line {n}: unknown tag {tag}")
    return items


def problems(items, questions):
    for qid, e in items.items():
        q = questions.get(qid)
        if q is None:
            yield f"{qid}: no such question"
            continue
        others = {a["id"] for a in q["answers"]} - {q["correctAnswerId"]}
        if set(e["wrong"]) != others:
            yield f"{qid}: reasons for {sorted(e['wrong'])}, wrong answers are {sorted(others)}"
        if qid in SKIPPED:
            yield f"{qid}: is in SKIPPED"
        for t in (e["why"], e["rule"], *e["wrong"].values()):
            if not t:
                yield f"{qid}: an empty text"
            if len(t) > MAX:
                yield f"{qid}: {len(t)} characters: {t}"
            if SECOND_PERSON.search(t):
                yield f"{qid}: addresses the reader: {t}"
            if "'" in t:
                yield f"{qid}: straight apostrophe: {t}"
            if t and not t.endswith("."):
                yield f"{qid}: no full stop: {t}"


def review(items, questions, target):
    from docx import Document
    from docx.shared import Cm, Pt
    doc = Document()
    doc.styles["Normal"].font.name = "Arial"
    doc.styles["Normal"].font.size = Pt(10)
    doc.add_heading("Старт ПДР: пояснення до питань на перевірку", 0)
    drafts = {k: v for k, v in items.items() if v["status"] == "чернетка"}
    doc.add_paragraph(
        f"{len(drafts)} питань категорії B, до яких немає норми в ПДР. Питання й відповіді — з офіційної бази ГСЦ МВС, вони не змінюються. "
        "Перевірити потрібно лише пояснення: чи вони правильні, зрозумілі й не суперечать ПДР. Зауваження — у рядок під питанням."
    )
    doc.add_paragraph("Перевірив (ім’я, посада, дата): ______________________________")
    for i, (qid, e) in enumerate(drafts.items(), 1):
        q = questions[qid]
        doc.add_heading(f"{i}. {q['text']}", 3)
        p = doc.add_paragraph()
        p.add_run(f"Номер у базі: {qid}").italic = True
        if q.get("image"):
            from io import BytesIO
            from PIL import Image
            buf = BytesIO()
            Image.open(ASSETS / q["image"]).convert("RGB").save(buf, "JPEG", quality=85)
            buf.seek(0)
            doc.add_picture(buf, width=Cm(7))
        for a in q["answers"]:
            right = a["id"] == q["correctAnswerId"]
            p = doc.add_paragraph(style="List Bullet")
            p.add_run(("Правильно: " if right else "Хибно: ") + a["text"]).bold = True
            p.add_run("\n" + (e["why"] if right else e["wrong"][a["id"]]))
        p = doc.add_paragraph()
        p.add_run("Правило: ").bold = True
        p.add_run(e["rule"])
        doc.add_paragraph("☐ Правильно     ☐ Виправити: ______________________________________________")
    doc.save(target)
    print(f"{len(drafts)} drafts → {target}")


def main():
    raw = PACK.read_text(encoding="utf-8")
    pack = json.loads(raw)
    questions = {q["id"]: q for q in pack["questions"]}
    items = parse(SOURCE.read_text(encoding="utf-8"))
    bad = list(problems(items, questions))
    missing = [q["id"] for q in pack["questions"] if "B" in q["categories"] and not q.get("ruleRefs") and q["id"] not in items and q["id"] not in SKIPPED]
    bad += [f"{m}: category B, no clause and no text" for m in missing]
    if bad:
        sys.exit("\n".join(bad))
    checked = {k: {"why": e["why"], "wrong": dict(sorted(e["wrong"].items())), "rule": e["rule"]} for k, e in items.items() if e["status"] != "чернетка"}
    print(f"{len(items)} texts, {len(checked)} checked, {len(SKIPPED)} left out")
    if len(sys.argv) == 3 and sys.argv[1] == "--review":
        return review(items, questions, sys.argv[2])
    changed = False
    for q in pack["questions"]:
        if q.get("explanation") != checked.get(q["id"]):
            changed = True
            q.pop("explanation", None)
            if q["id"] in checked:
                q["explanation"] = checked[q["id"]]
    if changed:
        pack["version"] += 1
        PACK.write_text(json.dumps(pack, ensure_ascii=False, **FORMAT) + ("\n" if raw.endswith("\n") else ""), encoding="utf-8")
        print(f"questions.json → version {pack['version']}")


FORMAT = {"separators": (",", ":")}

if __name__ == "__main__":
    main()
