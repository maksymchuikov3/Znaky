"""Adds «ПОЯСНЕННЯ» with a road-rules reference to official questions that have none.

For every question without an `explanation` the script looks for the clause of the road rules (pdr.json) that
best matches the question and its correct answer (idf-weighted word overlap, searching the question's own
section first). Only confident matches get a reference; the rest keep the plain «Правильна відповідь».
Run from the repository root after build_pack.py:  python3 tools/content/add_explanations.py
"""
import collections, json, math, pathlib, re, sys

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
P = pathlib.Path("feature/learn/src/main/assets/pdr/pdr.json")
MIN_SCORE = float(sys.argv[1]) if len(sys.argv) > 1 else 0.0
DRY = "--dry" in sys.argv

STOP = set("що це як чи на в у з із до від за при по про та і й або не він вона воно вони його їх має мають може можуть цей ця ці яка який які якщо коли де для під над між через також повинен повинні дозволяється забороняється водій водію водієві".split())


def toks(s):
    return [w[:5] for w in re.findall(r"[а-яіїєґ]+", s.lower()) if len(w) > 2 and w not in STOP]


def units(pt):
    units.items = {}
    """Sentences and list items of a point, each a separate retrievable unit."""
    out, head = [], ""
    items = units.items
    for b in pt["blocks"]:
        t = b.get("text", "").strip()
        if not t:
            continue
        if b["t"] == "li":
            out.append((head + " " + b.get("mark", "") + " " + t).strip())
            items[out[-1]] = (head, b.get("mark", ""), t)
        else:
            head = t
            out.extend(s.strip() for s in re.split(r"(?<=[.;:])\s+(?=[А-ЯІЇЄҐ«])", t) if s.strip())
    return out or [" ".join(b.get("text", "") for b in pt["blocks"])]


def sentence_end(t, limit):
    if len(t) <= limit:
        return t
    cut = t[:limit]
    k = max(cut.rfind(". "), cut.rfind("; "))
    return (cut[: k + 1] if k > 80 else cut.rsplit(" ", 1)[0] + "…")


def main():
    d = json.loads(Q.read_text())
    p = json.loads(P.read_text())
    item_of = {}
    rows = []  # (section, point, unit text, token counter)
    pt_text, pt_title = {}, {}
    for s in p["sections"]:
        for pt in s["points"]:
            full = " ".join(b.get("text", "") for b in pt["blocks"])
            pt_text[pt["n"]] = full
            pt_title[pt["n"]] = s["title"]
            for u in units(pt):
                item_of[u] = units.items.get(u, (None, "", None))
                rows.append((str(s["n"]), pt["n"], u, collections.Counter(toks(u))))
    df = collections.Counter()
    for *_, c in rows:
        df.update(set(c))
    idf = {w: math.log(len(rows) / (1 + n)) for w, n in df.items()}
    topics = {t["id"]: t for t in d["topics"]}
    done = skipped = 0
    stats = []
    for q in d["questions"]:
        if q.get("explanation"):
            continue
        ans = next(a["text"] for a in q["answers"] if a["id"] == q["correctAnswerId"])
        if re.fullmatch(r"Знак\s*\d+\.?|Усім переліченим.*|Жодного.*", ans.strip(), re.I) and not re.search(r"[а-я]{4,}", q["text"].replace("знак", "")):
            continue
        qt = collections.Counter(toks(q["text"] + " " + ans))
        if sum(idf.get(w, 0) for w in qt) < 6:
            continue
        if topics[q["topicId"]].get("block") in ("VEHICLE", "FIRST_AID"):
            continue  # not covered by the road rules: no citation rather than a wrong one
        num = topics[q["topicId"]]["number"] if q["topicId"].startswith("tr-") else None
        sect = num.split(".")[0] if num else None
        best = (0, None)
        for s, n, u, c in rows:
            sc = sum(idf.get(w, 0) * min(qt[w], c[w]) for w in qt if w in c)
            sc /= (1 + 0.12 * math.log(1 + len(u))) * (sum(idf.get(w, 0) for w in qt) ** 0.5)
            if sect and s != sect:
                continue
            if sc > best[0]:
                best = (sc, (s, n, u))
        if best[1] is None or best[0] < MIN_SCORE:
            continue
        stats.append((best[0], q["id"], q["text"], ans, best[1]))
        if DRY:
            continue
        s, n, u = best[1]
        key, clause = n, sentence_end(pt_text[n], 420)
        if u in item_of and u not in clause and item_of[u][1]:
            head, mark, t = item_of[u]
            key = f"{n} {mark}"
            clause = f"{sentence_end(head, 200)} … {mark} {t}"
        q["ruleRefs"] = [key]
        d["rules"].setdefault(key, clause)
        a = ans.strip().rstrip(".")
        q["explanation"] = f"Правильна відповідь: «{a}». Підстава — пункт {n} Правил дорожнього руху (розділ «{pt_title[n]}»)."
        done += 1
    if DRY:
        stats.sort()
        import random
        random.seed(1)
        for sc, i, t, a, (s, n, u) in random.sample(stats, min(40, len(stats))):
            print(round(sc, 2), i, "|", t[:90], "|", a[:50], "\n    ->", n, u[:130])
        print(len(stats), "matched")
        return
    Q.write_text(json.dumps(d, ensure_ascii=False, indent=1) + "\n")
    print("explained", done)


main()
