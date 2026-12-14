"""Adds «Знак X» references to sign questions that have none, from the signs identified in their
pictures (tools/content/redraw/vector.txt, every sign checked by eye against the ГСЦ original).

A picture with one sign → that sign. A picture with numbered signs ①②③ → the signs whose numbers
the correct answer names («2», «1 і 3», «Тільки 2»…). The reference is added only when the quote of
the sign (section 33 of the Rules, word for word from pdr.json) shares enough words with the question
and its correct answer and contains every number of the answer — the same test as verify_refs.py.
Questions and answers are not changed. Run from the repository root, then verify_refs.py.
"""
import json, pathlib, re, sys

MIN_COVER = 0.3  # as in verify_refs.py
STOP = set("""що це як чи на в у з із до від за при по про та і й або не він вона воно вони його їх має мають може можуть
цей ця ці яка який які якщо коли де для під над між через також повинен повинні водій водія водієві транспортного засобу
засоби засобів руху дороги""".split())


def toks(s):
    return {w[:5] for w in re.findall(r"[а-яіїєґ]+|\d+", s.lower()) if (len(w) > 2 or w.isdigit()) and w not in STOP}


def numbers(s):
    return {n for n in re.findall(r"\d+", s) if len(n) > 1 or n not in "12345"}

Q = pathlib.Path("core/data/src/main/assets/content/questions.json")
P = pathlib.Path("feature/learn/src/main/assets/pdr/pdr.json")
V = pathlib.Path("tools/content/redraw/vector.txt")

def main():
    d = json.loads(Q.read_text()); p = json.loads(P.read_text())
    pts = {pt["n"]: pt for s in p["sections"] if s["n"] == 33 for pt in s["points"]}
    def resolve(c):
        # Signs described together («5.42.1-5.42.3 …», «1.3.1, 1.3.2 …») are one point keyed by the first code.
        if c in pts: return c
        for k, pt in pts.items():
            head = pt["blocks"][0].get("text", "")[:40] if pt["blocks"] else ""
            m = re.match(r"(\d+(?:\.\d+)+)\s*[-–,і]\s*(\d+(?:\.\d+)+)", head)
            if m and m.group(1) == k:
                a, b = k.split("."), m.group(2).split(".")
                x = c.split(".")
                if len(a) == len(b) == len(x) and a[:-1] == x[:-1] == b[:-1] and int(a[-1]) <= int(x[-1]) <= int(b[-1]):
                    return k
        return None
    pics = {}
    for line in V.read_text().splitlines():
        n, _, *items = line.split()
        signs = [i.split("@")[0] for i in items if not i.startswith("L")]
        labels = sorted((int(i.split("@")[0][1:]), list(map(int, i.split("@")[1].split(",")))) for i in items if i.startswith("L"))
        boxes = [(i.split("@")[0], list(map(int, i.split("@")[1].split(",")))) for i in items if not i.startswith("L")]
        # the sign of label k is the one right above it (nearest centre horizontally, above it)
        bylab = {}
        for k, (x0, y0, x1, y1) in labels:
            cx = (x0 + x1) / 2
            above = [(abs((b[0] + b[2]) / 2 - cx), c) for c, b in boxes if b[3] <= y0 + 3]
            if above: bylab[k] = min(above)[1]
        pics[n] = (signs, bylab)
    added = 0
    for q in d["questions"]:
        if q.get("ruleRefs") or not q.get("image"): continue
        name = q["image"].rsplit("/", 1)[1].rsplit(".", 1)[0]
        if name not in pics: continue
        signs, bylab = pics[name]
        answer = next(a["text"] for a in q["answers"] if a["id"] == q["correctAnswerId"])
        if len(signs) == 1 and not bylab:
            codes = signs
        else:
            nums = [int(x) for x in re.findall(r"\b([1-6])\b", answer)]
            if not nums or re.sub(r"[\d\s,іта]|тільки|лише|знаки|знак|усі|всі", "", answer.lower()).strip(" .:–-"): continue
            codes = [bylab[k] for k in nums if k in bylab]
            if len(codes) != len(nums): continue
        refs = []
        qa = toks(q["text"] + " " + answer)
        for c in dict.fromkeys(filter(None, map(resolve, codes))):
            pt = pts.get(c)
            if not pt: continue
            text = " ".join(b.get("text", "") for b in pt["blocks"]).strip()
            if len(signs) == 1 and not bylab:
                cover = len(qa & toks(text)) / max(1, len(qa))
                if cover < MIN_COVER or (numbers(answer) - numbers(text)): continue
            d["rules"].setdefault(f"Знак {c}", text); refs.append(f"Знак {c}")
        if refs:
            q["ruleRefs"] = refs; added += 1
    if added:
        d["version"] += 1
        Q.write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")) + "\n")
    print("questions given a sign reference:", added)

if __name__ == "__main__":
    main()
