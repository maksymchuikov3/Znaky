"""Adds references to official documents other than the Rules (first aid, КУпАП, working time of drivers…).

other_docs.json holds the documents (name, url, edition the text was taken from), the quoted clauses word
for word («head … item» as in manual_refs.py) and the questions each clause was checked by hand against.
A question gets these references only when it cites nothing from the Rules. Questions whose answer differs
from the current text of the document, or has no clause at all, are not listed and show no explanation.
Keys start with the name of the document and never contain a comma. Questions and answers are not changed.
Idempotent. Run from the repository root after manual_refs.py:  python3 tools/content/other_refs.py
"""
import json, pathlib

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
DOCS = pathlib.Path(__file__).with_name("other_docs.json")


def main():
    source = Q.read_text()
    d = json.loads(source)
    other = json.loads(DOCS.read_text())
    names = {doc["name"] for doc in other["documents"]}
    for key in other["rules"]:
        assert key.split(" · ")[0] in names and "," not in key, key
    qs = {q["id"]: q for q in d["questions"]}
    for qid, keys in other["refs"].items():
        current = qs[qid].get("ruleRefs") or []
        assert all(k in other["rules"] for k in current), (qid, current, "already cites the Rules")
        qs[qid]["ruleRefs"] = keys
    # Clauses that are no longer listed go away, the rest get their current text.
    d["rules"] = {k: v for k, v in d["rules"].items() if k.split(" · ")[0] not in names} | other["rules"]
    print("questions with a reference:", sum(1 for q in d["questions"] if q.get("ruleRefs")), "of", len(qs))
    if json.loads(source) == d:
        print("no changes")
        return
    d["version"] += 1
    Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    main()
