#!/usr/bin/env python3
"""Parse the official «Правила судноплавства на внутрішніх водних шляхах України» (ПСВВШУ) into
the book JSON the app reads for ПДР (assets/pdr/<key>.json, see feature/learn PdrText.kt).

Source: the .docx of наказ Мінтрансу № 91 від 16.02.2004 (зареєстровано в Мін'юсті 12.07.2004
за № 872/9471) with changes up to наказ Мінінфраструктури № 767 від 10.10.2022.

Output, in the source order and wording:
  * sections 1–8 split into numbered points (1.2.1, 3.8.1 …); the «1.2. Судноводій» headings
    become the heading of the first point under them; «а)», «б)» … and «-» lines become list items;
    the «{…}» editorial notes of the official text become notes;
  * appendices 1–5 as sections 9–13 (labels Д1–Д5). Tables with pictures (signal figures, signs,
    buoys) are kept as pictures of the original table, made by psvv_figs.py from the same .docx,
    so nothing in them is redrawn or retold; every other table stays text.

    python3 tools/content/psvv_parse.py psvvshu.docx feature/learn/src/main/assets/pdr/psvv.json work/
    python3 tools/content/psvv_figs.py psvvshu.docx work/ feature/learn/src/main/assets/pdr/psvv/

The second argument writes the JSON; the third gets figs.json, the list of picture jobs for psvv_figs.py.
"""
import json
import re
import sys
import zipfile
from xml.etree import ElementTree as ET

W = "{http://schemas.openxmlformats.org/wordprocessingml/2006/main}"
A = "{http://schemas.openxmlformats.org/drawingml/2006/main}"
R = "{http://schemas.openxmlformats.org/officeDocument/2006/relationships}"
V = "{urn:schemas-microsoft-com:vml}"

SUP = str.maketrans("0123456789-–+", "⁰¹²³⁴⁵⁶⁷⁸⁹⁻⁻⁺")
SUB = str.maketrans("0123456789", "₀₁₂₃₄₅₆₇₈₉")

SECTION_RE = re.compile(r"^Розділ (\d+)\.\s*(.+)$")
APPENDIX_RE = re.compile(r"^Додаток (\d)\s*до Правил")
POINT_RE = re.compile(r"^(\d{1,2}(?:\.\d{1,2}){1,3})\.?\s+(.*)$")
APP_POINT_RE = re.compile(r"^(\d{1,2}(?:\.\d{1,2}){0,3})\.\s+(.*)$")
LI_RE = re.compile(r"^([а-яєіїґ])\)\s*(.*)$")
DASH_RE = re.compile(r"^[-–—]\s*(.+)$")
ENTRY_RE = re.compile(r"^(?:([А-ЕЄ])\.\s?(\d{1,2})\.?|(\d{2})\s)")
FIGNO_RE = re.compile(r"^(\d{1,3})(?:\s*[а-я]\))?$")


def run_text(r) -> str:
    out = []
    va = r.find(f"{W}rPr/{W}vertAlign")
    mode = va.get(f"{W}val") if va is not None else None
    for el in r:
        if el.tag == f"{W}t":
            t = el.text or ""
            out.append(t.translate(SUP) if mode == "superscript" else t.translate(SUB) if mode == "subscript" else t)
        elif el.tag == f"{W}tab":
            out.append(" ")
        elif el.tag in (f"{W}br", f"{W}cr"):
            out.append(" ")
    return "".join(out)


def para(p, rels):
    text = "".join(run_text(r) for r in p.iter(f"{W}r"))
    imgs = [rels[b.get(f"{R}embed")] for b in p.iter(f"{A}blip") if b.get(f"{R}embed") in rels]
    imgs += [rels[b.get(f"{R}id")] for b in p.iter(f"{V}imagedata") if b.get(f"{R}id") in rels]
    return re.sub(r"\s+", " ", text.replace("\u00a0", " ")).strip(), imgs


def cells(tr, rels):
    out = []
    for tc in tr.findall(f"{W}tc"):
        texts, imgs = [], []
        for p in tc.iter(f"{W}p"):
            t, i = para(p, rels)
            if t:
                texts.append(t)
            imgs += i
        out.append({"text": " ".join(texts), "imgs": imgs})
    return out


def elements(path):
    z = zipfile.ZipFile(path)
    rels = {}
    for rel in ET.fromstring(z.read("word/_rels/document.xml.rels")):
        rels[rel.get("Id")] = rel.get("Target").split("/")[-1]
    body = ET.fromstring(z.read("word/document.xml")).find(f"{W}body")
    out = []
    tbl = 0
    for el in body:
        if el.tag == f"{W}p":
            t, i = para(el, rels)
            if t or i:
                out.append({"k": "p", "text": t, "imgs": i})
        elif el.tag == f"{W}tbl":
            rows = [cells(tr, rels) for tr in el.findall(f"{W}tr")]
            out.append({"k": "t", "rows": rows, "index": tbl})
            tbl += 1
    return out


def tidy(s: str) -> str:
    s = s.replace("“", "«").replace("”", "»").replace("„", "«").replace("'", "’")
    out, open_ = [], True
    for ch in s:
        if ch == '"':
            out.append("«" if open_ else "»")
            open_ = not open_
        else:
            out.append(ch)
    return re.sub(r"\s+([,.;:])", r"\1", "".join(out)).strip()


def sentence(s: str) -> str:
    """«ВІЗУАЛЬНА СИГНАЛІЗАЦІЯ СУДЕН» → «Візуальна сигналізація суден»."""
    return s[:1].upper() + s[1:].lower() if s.isupper() else s


def is_caps(s: str) -> bool:
    letters = [c for c in s if c.isalpha()]
    return len(letters) >= 4 and sum(c.isupper() for c in letters) / len(letters) > 0.8


def text_block(t: str):
    t = tidy(t)
    if t.startswith("{") and t.endswith("}"):
        return {"t": "note", "text": t}
    m = LI_RE.match(t)
    if m:
        return {"t": "li", "text": m.group(2), "mark": m.group(1) + ")"}
    m = DASH_RE.match(t)
    if m:
        return {"t": "li", "text": m.group(1), "mark": "–"}
    return {"t": "p", "text": t}


def table_block(rows):
    rs = [[tidy(c["text"]) for c in r] for r in rows]
    rs = [r for r in rs if any(r)]
    return {"t": "table", "rows": rs}


def has_imgs(rows) -> bool:
    return any(c["imgs"] for r in rows for c in r)


class Book:
    def __init__(self):
        self.sections = []
        self.sec = None
        self.point = None
        self.heading = None
        self.heading_intro = []
        self.appendix = False

    def section(self, n, title, label=None):
        self.sec = {"n": n, "title": title, "intro": [], "points": []}
        if label:
            self.sec["label"] = label
        self.sections.append(self.sec)
        self.point, self.heading, self.heading_intro = None, None, []

    def new_point(self, n, first=None, note=False):
        self.point = {"n": n, "blocks": []}
        if note:
            self.point["note"] = True
        if self.heading:
            self.point["heading"] = self.heading
            if self.heading_intro:
                self.point["headingIntro"] = self.heading_intro
        self.heading, self.heading_intro = None, []
        self.sec["points"].append(self.point)
        if first:
            self.point["blocks"].append(text_block(first))

    def add(self, block):
        if self.heading is not None and self.appendix:
            # Appendix headings without numbered points under them open an unnumbered point.
            self.new_point("", note=True)
        if self.heading is not None:
            self.heading_intro.append(block)
        elif self.point is None:
            self.sec["intro"].append(block)
        else:
            self.point["blocks"].append(block)


def parse_rules(els, book):
    """Sections 1–8 (elements up to the first appendix)."""
    nums = [POINT_RE.match(e["text"]).group(1) if e["k"] == "p" and POINT_RE.match(e["text"]) else None for e in els]
    for i, e in enumerate(els):
        if e["k"] == "t":
            if book.sec is not None and not (len(e["rows"]) == 1 and "Директор" in e["rows"][0][0]["text"]):
                book.add(table_block(e["rows"]))
            continue
        t = e["text"]
        m = SECTION_RE.match(t)
        if m:
            book.section(int(m.group(1)), tidy(m.group(2)))
            continue
        if book.sec is None:
            continue
        m = POINT_RE.match(t)
        if m:
            n, rest = m.group(1), m.group(2)
            nxt = next((x for x in nums[i + 1:] if x), None)
            if nxt and nxt.startswith(n + ".") and not rest.rstrip().endswith((".", ";", ":")):
                # «3.8. Ходова сигналізація …» with 3.8.1, 3.8.2 … under it: a heading.
                book.heading, book.heading_intro = f"{n}. {tidy(rest)}", []
            elif len(rest) < 90 and not rest.rstrip().endswith((".", ";", ":")) and n.count(".") == 1:
                # «1.1. Визначення термінів» followed by unnumbered text: the point's own title.
                book.heading = None
                book.new_point(n)
                book.point["heading"] = tidy(rest)
            else:
                book.new_point(n, rest)
            continue
        book.add(text_block(t))


def chunk_table(rows, figures=False):
    """Split a picture table into entries (one sign / one figure each).

    Returns (headings, header_rows, chunks) where chunks are (label, row indices, alt text)."""
    heading_rows, entries = {}, []
    for i, r in enumerate(rows):
        texts = [c["text"] for c in r if c["text"]]
        imgs = any(c["imgs"] for c in r)
        if not imgs and len(texts) == 1 and "РИСУНОК" not in texts[0] and (is_caps(texts[0]) or re.match(r"^\d+\. [А-ЯІЇЄҐ][а-яіїєґ’ ]+$", texts[0])) and not ENTRY_RE.match(texts[0]):
            heading_rows[i] = texts[0]
            continue
        first = texts[0] if texts else ""
        m = None if figures else ENTRY_RE.match(first)
        if m:
            label = f"{m.group(1)}.{m.group(2)}" if m.group(1) else m.group(3)
            entries.append((i, label))
            continue
        fig = next((FIGNO_RE.match(c["text"]).group(1) for c in r if FIGNO_RE.match(c["text"] or "")), None)
        if figures and fig and imgs and not (entries and entries[-1][1] == f"Рис. {fig}"):
            entries.append((i, f"Рис. {fig}"))
    if not entries:
        # No sign or figure numbers (sound signals): one picture per run between headings, and
        # long runs cut again where a one-cell row («Перший випадок») starts a new group.
        chunks, cur = [], []
        for i in range(len(rows)):
            if i in heading_rows:
                if cur:
                    chunks.append((None, cur))
                cur = []
                continue
            lone = len([c for c in rows[i] if c["text"]]) == 1 and not any(c["imgs"] for c in rows[i])
            if lone and len(cur) >= 4:
                chunks.append((None, cur))
                cur = []
            cur.append(i)
        if cur:
            chunks.append((None, cur))
        return heading_rows, [], chunks
    header = [i for i in range(entries[0][0]) if i not in heading_rows]
    chunks = []
    for k, (start, label) in enumerate(entries):
        end = entries[k + 1][0] if k + 1 < len(entries) else len(rows)
        body = [i for i in range(start, end) if i not in heading_rows]
        # A figure number row that carries the pictures is preceded by nothing; signs carry their
        # pictures in the rows after the title row: both are covered by [start, end).
        chunks.append((label, body))
    # Headings that sit inside the table go before the entry that follows them.
    return heading_rows, header, chunks


def parse_appendices(els, book, figs):
    app = 0
    pending_title = False
    last_header = None
    for e in els:
        if e["k"] == "p":
            t = e["text"]
            m = APPENDIX_RE.match(t)
            if m:
                app = int(m.group(1))
                book.section(8 + app, "", label=f"Д{app}")
                pending_title, last_header = True, None
                continue
            if not app:
                continue
            if pending_title and t:
                book.sec["title"] = f"{sentence(tidy(t))}"
                pending_title = False
                continue
            if e["imgs"] and not t:
                for img in e["imgs"]:
                    name = f"d{app}_{img.rsplit('.', 1)[0]}"
                    figs.append({"name": name, "copy": img})
                    if book.point is None:
                        book.new_point("", note=True)
                    book.add({"t": "img", "src": f"pdr/psvv/{name}.webp", "text": ""})
                continue
            m = APP_POINT_RE.match(t)
            if m and len(m.group(2)) > 0:
                n, rest = m.group(1), m.group(2)
                if is_caps(rest) or (len(rest) < 90 and not rest.rstrip().endswith((".", ";", ":", ","))):
                    # «1.1. Частота», «2. БЕРЕГОВІ НАВІГАЦІЙНІ ЗНАКИ …»: a titled point, text follows.
                    book.heading = None
                    book.new_point(n)
                    book.point["heading"] = sentence(tidy(rest))
                else:
                    book.new_point(n, rest)
                continue
            if is_caps(t) and len(t) < 120:
                book.heading, book.heading_intro = sentence(tidy(t)), []
                continue
            if book.point is None and book.heading is None:
                book.new_point("", note=True)
            book.add(text_block(t))
            continue
        if not app:
            continue
        rows = e["rows"]
        if not has_imgs(rows):
            if book.point is None and book.heading is None:
                book.new_point("", note=True)
            book.add(table_block(rows))
            continue
        headings, header, chunks = chunk_table(rows, figures=app == 1)
        if header:
            last_header = header and (e["index"], header)
        for label, body in chunks:
            for i in sorted(h for h in headings if not body or h < body[0]):
                book.heading, book.heading_intro = sentence(tidy(headings.pop(i))), []
            hdr = None
            if label and label.startswith("Рис.") and last_header:
                hdr = last_header
            elif header:
                hdr = (e["index"], header)
            name = f"d{app}_t{e['index']}" + (f"_{len(figs)}" if len(chunks) > 1 else "")
            figs.append({"name": name, "table": e["index"], "rows": body, "header": hdr})
            alt = " ".join(tidy(c["text"]) for i in body for c in rows[i] if c["text"])
            if label:
                book.new_point(label)
            elif book.point is None:
                book.new_point("", note=True)
            book.add({"t": "img", "src": f"pdr/psvv/{name}.webp", "text": alt})
            if not (label and label.startswith("Рис.")):
                # The words of the table under its picture, row by row as printed (cells joined by « · »),
                # so the explanation can be read and searched, not only seen in the picture.
                for i in body:
                    cells = []
                    for cell in rows[i]:
                        t = tidy(cell["text"])
                        if t and t not in cells:
                            cells.append(t)
                    if cells:
                        book.add({"t": "p", "text": " · ".join(cells)})
        for i in sorted(headings):
            book.heading, book.heading_intro = sentence(tidy(headings[i])), []


def main(src, out_json, work):
    els = elements(src)
    first_app = next(i for i, e in enumerate(els) if e["k"] == "p" and APPENDIX_RE.match(e["text"]))
    book = Book()
    parse_rules(els[:first_app], book)
    figs = []
    book.appendix = True
    parse_appendices(els[first_app:], book, figs)
    for s in book.sections:
        s["points"] = [p for p in s["points"] if p["blocks"] or p.get("heading")]
    data = {
        "title": "Правила судноплавства на ВВШ",
        "subtitle": "Правила судноплавства на внутрішніх водних шляхах України: повний текст і додатки",
        "source": "Правила судноплавства на внутрішніх водних шляхах України, затв. наказом Мінтрансу від 16.02.2004 № 91",
        "sourceUrl": "https://zakon.rada.gov.ua/laws/show/z0872-04",
        "edition": "зареєстровано в Мін’юсті 12.07.2004 за № 872/9471; зі змінами, внесеними наказами Мінінфраструктури № 463 від 23.12.2016, № 354 від 06.08.2018, № 767 від 10.10.2022",
        "sectionLabels": {str(s["n"]): s["label"] for s in book.sections if "label" in s},
        "sections": [{k: v for k, v in s.items() if k != "label" and (v or k in ("points", "title"))} for s in book.sections],
    }
    with open(out_json, "w", encoding="utf-8") as f:
        json.dump(data, f, ensure_ascii=False, indent=1)
        f.write("\n")
    with open(f"{work}/figs.json", "w", encoding="utf-8") as f:
        json.dump(figs, f, ensure_ascii=False, indent=1)
    pts = sum(len(s["points"]) for s in book.sections)
    print(f"{len(book.sections)} sections, {pts} points, {len(figs)} pictures")


if __name__ == "__main__":
    main(*sys.argv[1:4])
