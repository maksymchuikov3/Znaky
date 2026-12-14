"""Adds ПДР references checked by hand (manual_refs.txt) to official questions that have none.

Each line of manual_refs.txt is «<question id> <key>[;<key>…]». A key is a point («4.1»), a sub-item
(«15.9 г)», quoted as «<head of the point> … г) <item>»), a term of 1.10 («1.10 «тротуар»») or a sign /
marking («Знак 3.35», «Розмітка 1.1»), all word for word from pdr.json. A clause already in the pack
keeps its stored text. Keys never contain a comma. Questions and answers are not changed.
Idempotent. Run from the repository root before verify_refs.py:  python3 tools/content/manual_refs.py
"""
import json, pathlib, re

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
P = pathlib.Path("feature/learn/src/main/assets/pdr/pdr.json")
LIST = pathlib.Path(__file__).with_name("manual_refs.txt")
# Stored as an excerpt that leaves out the sentence the listed questions rely on (nonregulated
# intersection, reversing on one-way roads, switched-off reversible lights, hand signals to the right
# and for braking, where limits are set): quoted as the whole point instead, still word for word.
WHOLE = {"16.1", "10.10", "8.7.4", "9.3", "12.10"}


def accepted():
    out = {}
    for line in LIST.read_text().splitlines():
        line = line.strip()
        if line and not line.startswith("#"):
            qid, keys = line.split(" ", 1)
            out[qid] = [k.strip() for k in keys.split(";")]
    return out


def clauses(p):
    """Every quotable key of the Rules with its verbatim text."""
    out = {}
    for s in p["sections"]:
        for pt in s["points"]:
            n, blocks = pt["n"], pt["blocks"]
            if s["n"] in (33, 34):
                out[("Знак " if s["n"] == 33 else "Розмітка ") + n] = " ".join(b.get("text", "") for b in blocks).strip()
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
                out[n] = " ".join(
                    (b["mark"] + " " if b["t"] == "li" and b.get("mark") else "") + b.get("text", "") for b in blocks
                ).strip()
                head = next((b["text"] for b in blocks if b["t"] != "li"), "")
                for b in blocks:
                    if b["t"] == "li" and b.get("mark"):
                        out[f"{n} {b['mark']}"] = f"{head} … {b['mark']} {b['text']}"
    return out


def main():
    source = Q.read_text()
    d = json.loads(source)
    text = clauses(json.loads(P.read_text()))
    rules = d["rules"]
    qs = {q["id"]: q for q in d["questions"]}
    added = 0
    for qid, keys in accepted().items():
        q = qs[qid]
        assert all("," not in k for k in keys), (qid, keys)
        for k in keys:
            if k in WHOLE:
                assert rules.get(k, "").rstrip("…") in text[k], k
                rules[k] = text[k]
            if k not in rules:
                rules[k] = text[k]  # KeyError: the key is not in pdr.json
        if not q.get("ruleRefs"):
            q["ruleRefs"] = keys
            added += 1
    print("added:", added, "| questions with a reference:", sum(1 for q in d["questions"] if q.get("ruleRefs")))
    if json.loads(source) == d:
        print("no changes")
        return
    d["version"] += 1
    Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")


if __name__ == "__main__":
    main()
