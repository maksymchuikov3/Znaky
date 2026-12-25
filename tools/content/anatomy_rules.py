"""Clauses of the Rules quoted under the parts of «Будова»: feature/car/src/main/assets/anatomy/rules.json.

«refs» — which clauses belong to a part (only those that speak of that very part), «rules» — their text word for word
from the bundled Rules (feature/learn/src/main/assets/pdr/pdr.json). Keys and texts have the same form as in the
question bank: «31.4.5 а)» → «head … а) item», «19.2 абз. 1» → that paragraph. Run from the repository root.
"""
import json

REFS = {
    "brakes": ["31.4.1 в)"], "motoBrakes": ["31.4.1 в)"], "brakefluid": ["31.4.1 а)"], "pedals": ["31.4.1 е)"],
    "steering": ["31.4.2 б)"], "tyres": ["31.4.5 а)"], "motoTyres": ["31.4.5 а)"],
    "tank": ["31.4.6 б)"], "motoTank": ["31.4.6 б)"], "exhaust": ["31.4.6 в)"], "motoExhaust": ["31.4.6 в)"],
    "lights": ["19.2 абз. 1", "31.6 б)"], "motoLights": ["9.8 абз. 2"], "wipers": ["31.6 в)"],
    "mirrors": ["31.4.7 а)"], "motoMirrors": ["31.4.7 а)"], "safety": ["2.3 в)", "31.4.7 з)"],
    "helmet": ["2.3 г)", "5.2 б)"], "horn": ["9.5", "31.4.7 б)"], "kit": ["9.10 а)", "31.4.7 є)"],
    "stand": ["15.4"], "pillion": ["31.4.7 і)"],
}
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
# A clause that questions already quote looks the same here; BundledContentTest checks those against the Rules.
rules = {ref: bank.get(ref) or clause(ref) for ref in dict.fromkeys(r for refs in REFS.values() for r in refs)}
with open("feature/car/src/main/assets/anatomy/rules.json", "w", encoding="utf-8") as out:
    json.dump({"refs": REFS, "rules": rules}, out, ensure_ascii=False, indent=1)
    out.write("\n")
