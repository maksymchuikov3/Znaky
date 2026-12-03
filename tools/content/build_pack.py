"""Merges the extra courses (boat, moto) into core/data/src/main/assets/content/questions.json.

Run from the repo root: python3 tools/content/build_pack.py
Topics and questions with the «bt-»/«mo-» prefixes are replaced; everything else is kept as is.
"""
import json
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).parent))
import boat_questions  # noqa: E402

PACK = pathlib.Path("core/data/src/main/assets/content/questions.json")
EXTRA = [("bt", boat_questions, ["BOAT"])]
try:
    import moto_questions  # noqa: E402

    EXTRA.append(("mo", moto_questions, ["A", "A1"]))
except ImportError:
    pass
import officer_questions  # noqa: E402

EXTRA.append(("of", officer_questions, officer_questions.ALL))



def clean_answer(t):
    """Answers carry no full stop at the end (Maks, 2026-12-03); «ін.», «т. д.» and ellipses keep theirs."""
    t = t.strip()
    if t.endswith("»."):
        t = t[:-2]
    while t.endswith("..") and not t.endswith("..."):
        t = t[:-1]
    if t.endswith(".") and not t.endswith((" ін.", " д.", "т.д.", "т.п.", "...")):
        t = t[:-1]
    return t


pack = json.loads(PACK.read_text())
prefixes = tuple(f"{p}-" for p, _, _ in EXTRA)
pack["topics"] = [t for t in pack["topics"] if not t["id"].startswith(prefixes)]
pack["questions"] = [q for q in pack["questions"] if not q["topicId"].startswith(prefixes)]
for prefix, mod, cats in EXTRA:
    pack["rules"].update(mod.RULES)
    pack["topics"] += [{"id": i, "number": n, "title": t, "block": b} for i, n, t, b in mod.TOPICS]
    for k, (topic, text, answers, correct, refs, expl, *rest) in enumerate(mod.Q, start=1):
        q = {
            "id": f"{prefix}-q-{k:03d}",
            "topicId": topic,
            "text": text,
            "answers": [{"id": "abcdef"[i], "text": clean_answer(a)} for i, a in enumerate(answers)],
            "correctAnswerId": "abcdef"[correct],
            "ruleRefs": refs,
            "explanation": expl,
            "categories": (rest[0] if rest else None) or cats,
        }
        if len(rest) > 1 and rest[1]:
            q["image"] = rest[1]
        pack["questions"].append(q)
pack["version"] = max(pack["version"], 5)
PACK.write_text(json.dumps(pack, ensure_ascii=False, indent=1) + "\n")
print(len(pack["topics"]), "topics,", len(pack["questions"]), "questions")
