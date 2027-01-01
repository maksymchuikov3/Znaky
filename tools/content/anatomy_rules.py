"""Clauses of the Rules, word for word, in the form of the question bank; used by budova.py.

«31.4.5 а)» is the head of the clause … and its item, «19.2 абз. 1» is that paragraph. Run from the repository root.
"""
import json

POINTS = {}
for section in json.load(open("feature/learn/src/main/assets/pdr/pdr.json", encoding="utf-8"))["sections"]:
    for p in section["points"]:
        # Signs of section 33 have numbers like «2.3» too; the points of the Rules come first.
        POINTS.setdefault(p["n"], p["blocks"])


def clause(ref):
    point, _, tail = ref.partition(" ")
    blocks = POINTS[point]
    paragraphs = [b["text"] for b in blocks if b["t"] == "p"]
    if not tail:
        return "\n".join(b.get("mark", "") + (" " if b.get("mark") else "") + b["text"] for b in blocks)
    if tail.startswith("абз."):
        return paragraphs[int(tail.split()[1]) - 1]
    start = next((i for i, b in enumerate(blocks) if b.get("mark") == tail), None)
    if start is None:
        raise SystemExit(f"{ref}: no such item, there are {[b.get('mark') for b in blocks]}")
    text = [f'{tail} {blocks[start]["text"]}']
    # Paragraphs after an item that ends with a colon are its own list.
    if blocks[start]["text"].endswith(":"):
        for b in blocks[start + 1:]:
            if b["t"] != "p":
                break
            text.append(b["text"])
    return f'{blocks[0]["text"]} … ' + "\n".join(text)


bank = json.load(open("core/data/src/main/assets/content/questions.json", encoding="utf-8"))["rules"]
