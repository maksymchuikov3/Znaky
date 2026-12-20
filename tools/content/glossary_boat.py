"""Official water terms for the «Мале судно» chapter of «Словник водія», word for word.

Sources (both shipped with the app as books, so the text here is read from them, never typed in):
  * ПСВВШУ — Правила судноплавства на внутрішніх водних шляхах України (assets/pdr/psvv.json):
    п. 1.1 «Визначення термінів», п. 6.1.4, додаток 1 пп. 1.4.1–1.4.4, додаток 5 п. 1.1;
  * Типова форма правил плавання для малих, спортивних суден і водних мотоциклів (assets/pdr/boat.json), п. 2.

Each row: (term, verbatim definition, see, synonyms, source). The term is the one the rules define,
with a capital first letter. In п. 1.1, п. 6.1.4 and the model form the definition is the rest of the
sentence after « - » (the app shows «term — definition», as for ПДР п. 1.10); in the appendices it is
the whole sentence or table row as printed.
"""
import json
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parents[2]
ASSETS = ROOT / "feature/learn/src/main/assets/pdr"

# Display extras only (the text is never changed): synonyms people search for and «Див. також».
EXTRAS = {
    "Водний мотоцикл": (None, "Гідроцикл"),
    "Мале судно": ("Водний мотоцикл", None),
    "Обгін": ("Зустрічне плавання", None),
    "Топовий вогонь": ("Бортові вогні", None),
    "Бортові вогні": ("Кормовий вогонь", None),
    "Двигун підвісний": (None, "Підвісний мотор"),
}

# The same notion defined twice: ПСВВШУ «судно риболовне» is kept, the model form's wording is left out.
SKIP = {"риболовне судно", "інші терміни вживаються в цих правилах відповідно до визначень, що наведені у водному кодексі україни, законах україни «про внутрішній водний транспорт» (далі"}

DEF_RE = re.compile(r"^(.+?)\s+[-–—]\s+(.+)$", re.S)


def _name(head: str) -> str:
    head = head.strip().rstrip(",").strip()
    return head[0].upper() + head[1:]


def _row(head, text, src):
    name = _name(head)
    see, syn = EXTRAS.get(name, (None, None))
    return (name, text.strip(), see, syn, src)


def _points(book):
    data = json.loads((ASSETS / f"{book}.json").read_text(encoding="utf-8"))
    return data["sections"]


def _psvv():
    rows = []
    secs = {s["n"]: s for s in _points("psvv")}
    p11 = next(p for p in secs[1]["points"] if p["n"] == "1.1")
    for b in p11["blocks"][1:]:
        m = DEF_RE.match(b["text"])
        rows.append(_row(m[1], m[2], "ПСВВШУ п. 1.1"))
    p614 = next(p for p in secs[6]["points"] if p["n"] == "6.1.4")
    for b in p614["blocks"][1:]:
        m = DEF_RE.match(b["text"])
        rows.append(_row(m[1], m[2], "ПСВВШУ п. 6.1.4"))
    for p in secs[9]["points"]:
        if p["n"] in ("1.4.1", "1.4.2", "1.4.3", "1.4.4"):
            # «Термін "топовий вогонь" означає …»: the whole sentence is the definition.
            m = re.match(r"^Термін «(.+?)» означає (.+)$", p["blocks"][0]["text"])
            rows.append(_row(m[1], p["blocks"][0]["text"], f"ПСВВШУ, додаток 1, п. {p['n']}"))
    p51 = next(p for p in secs[13]["points"] if p["n"] == "1.1")
    for r in p51["blocks"][0]["rows"]:
        head, text = r[0].rstrip(":").strip(), r[1]
        if "/" in head:
            head = "Правий бік і лівий бік"
        # A two-column table in the source: «Вогонь:» | «спеціальний вогонь, …»; both cells are kept.
        rows.append(_row(head, f"{r[0].strip()} {text}", "ПСВВШУ, додаток 5, п. 1.1"))
    return rows


def _model_form():
    p2 = next(p for p in _points("boat")[0]["points"] if p["n"] == "2")
    rows, cur = [], None
    for b in p2["blocks"][1:]:
        t = b["text"].lstrip("– ").strip()
        m = DEF_RE.match(t)
        if m and len(m[1]) < 70 and not t.startswith(("загибелі", "забруднення")):
            cur = [m[1], m[2]]
            if m[1].lower() not in SKIP and not t.lower().startswith("інші терміни"):
                rows.append(cur)
        elif cur is not None:
            cur[1] += "\n" + t
    return [_row(h, t, "Типова форма правил плавання, п. 2") for h, t in rows]


def official_water():
    out, seen = [], set()
    for row in _psvv() + _model_form():
        if row[0].lower() in seen:
            continue
        seen.add(row[0].lower())
        out.append(row)
    return out


if __name__ == "__main__":
    for r in official_water():
        print(r[4], "|", r[0], "|", r[1][:80].replace("\n", " / "))
