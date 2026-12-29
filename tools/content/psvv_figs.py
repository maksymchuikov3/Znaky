#!/usr/bin/env python3
"""Pictures for the ПСВВШУ appendices (see psvv_parse.py), made from the official .docx itself.

Each job of figs.json is either a picture copied byte for byte from the .docx («copy») or a part
of one of its tables (signal figures, signs, buoys). A table part is cut out into its own .docx
(the same page setup and styles, only those rows), laid out by LibreOffice exactly as Word would
print it, and trimmed to the ink. The tiny scans of annexes 4 and 5 (signs, lights, buoys) are replaced
by their clean 1:1 vector copies from water_vec.py and these tables are rendered twice as large.

    python3 tools/content/psvv_figs.py psvvshu.docx work/ feature/learn/src/main/assets/pdr/psvv/ \
        feature/learn/src/main/assets/pdr/psvv.json [only-prefix,…]

With the last argument (d4_,d5_) only those pictures are made again, the others stay as they are.

Pictures taller than MAX_RATIO × their width (a sign table over several pages) are cut into parts
at table row borders, so each part fits a phone screen; the book JSON then gets one picture block
per part, with its pixel size (w, h) for the layout.

Needs soffice (LibreOffice), pypdfium2, Pillow, lxml, cairosvg.
"""
import copy
import io
import json
import os
import re
import shutil
import subprocess
import sys
import zipfile

import pypdfium2 as pdfium
from lxml import etree
from PIL import Image, ImageChops

import water_vec

W = "http://schemas.openxmlformats.org/wordprocessingml/2006/main"
MAX_RATIO = 1.35  # height / width of one picture part
SCALE = 2.4  # 72 dpi points → ~173 dpi: crisp on a phone, small files
CRISP = ("d4_", "d5_")  # tables whose pictures are vectors: rendered at CRISP_ZOOM × SCALE
CRISP_ZOOM = 2


def q(tag):
    return f"{{{W}}}{tag}"


class Source:
    """The .docx entries, read with `unzip`: some copies of the official file have zip headers
    that Python's zipfile rejects (bad CRC / magic), while the content itself is fine."""

    def __init__(self, path, tmp):
        d = os.path.join(tmp, "src")
        subprocess.run(["unzip", "-o", "-q", path, "-d", d], check=False)
        self.dir = d
        self.vec = os.path.join(tmp, "vec")
        water_vec.main(self.vec)
        self.names = sorted(os.path.relpath(os.path.join(r, f), d) for r, _, fs in os.walk(d) for f in fs)

    def read(self, name):
        vector = os.path.join(self.vec, os.path.basename(name))
        if name.startswith("word/media/") and os.path.exists(vector):
            with open(vector, "rb") as f:
                return f.read()
        with open(os.path.join(self.dir, name), "rb") as f:
            return f.read()


def part_docx(src_zip, doc_root, tables, job, out):
    root = copy.deepcopy(doc_root)
    body = root.find(q("body"))
    sect = body.find(q("sectPr"))
    for el in list(body):
        body.remove(el)
    tbl = copy.deepcopy(tables[job["table"]])
    rows = tbl.findall(q("tr"))
    keep = []
    if job.get("header"):
        htbl, hrows = job["header"]
        hsrc = tables[htbl].findall(q("tr"))
        keep += [copy.deepcopy(hsrc[i]) for i in hrows]
    keep += [rows[i] for i in job["rows"]]
    for r in rows:
        tbl.remove(r)
    for k, r in enumerate(keep):
        if k == 0 or (job.get("header") and k == len(job["header"][1])):
            # A row cut from the middle of a merged column starts the merge again.
            for vm in r.iter(q("vMerge")):
                vm.set(q("val"), "restart")
        tbl.append(r)
    for tr in tbl.findall(q("tr")):
        # Repeated header rows and «can't split» flags only matter across pages.
        for th in tr.iter(q("tblHeader")):
            th.getparent().remove(th)
    body.append(tbl)
    etree.SubElement(body, q("p"))
    if sect is not None:
        body.append(sect)
    with zipfile.ZipFile(out, "w", zipfile.ZIP_DEFLATED) as z:
        for name in src_zip.names:
            data = src_zip.read(name)
            if name == "word/document.xml":
                data = etree.tostring(root, xml_declaration=True, encoding="UTF-8", standalone=True)
            z.writestr(name, data)


def trim(im, pad=12):
    bg = Image.new("RGB", im.size, (255, 255, 255))
    box = ImageChops.difference(im.convert("RGB"), bg).point(lambda v: 255 if v > 24 else 0).getbbox()
    if not box:
        return im
    l, t, r, b = box
    return im.crop((max(0, l - pad), max(0, t - pad), min(im.width, r + pad), min(im.height, b + pad)))


def render(pdf_path, zoom=1):
    pdf = pdfium.PdfDocument(pdf_path)
    pages = [trim(pdf[i].render(scale=SCALE * zoom).to_pil().convert("RGB"), 12 * zoom) for i in range(len(pdf))]
    if len(pages) == 1:
        return pages[0]
    w = max(p.width for p in pages)
    out = Image.new("RGB", (w, sum(p.height for p in pages)), (255, 255, 255))
    y = 0
    for p in pages:
        out.paste(p, (0, y))
        y += p.height
    return out


def cut_rows(im):
    """Row borders to cut a tall picture at: table borders (dark across most of the width) first."""
    g = im.convert("L")
    w, h = g.size
    px = g.load()
    dark = [sum(1 for x in range(0, w, 3) if px[x, y] < 128) / (w / 3) for y in range(h)]
    cuts, top = [], 0
    while h - top > w * MAX_RATIO:
        lo, hi = top + int(w * 0.5), top + int(w * MAX_RATIO)
        border = [y for y in range(lo, hi) if dark[y] > 0.6]
        y = border[-1] if border else min(range(lo, hi), key=lambda r: dark[r])
        cuts.append(y)
        top = y
    return cuts


def split_tall(dest, name):
    path = os.path.join(dest, name + ".webp")
    im = Image.open(path).convert("RGB")
    cuts = cut_rows(im)
    if not cuts:
        return [(name, im.width, im.height)]
    os.remove(path)
    parts, top = [], 0
    for k, y in enumerate(cuts + [im.height]):
        part = im.crop((0, top, im.width, min(im.height, y + 2)))
        n = f"{name}_{chr(ord('a') + k)}"
        part.save(os.path.join(dest, n + ".webp"), quality=88, method=4)
        parts.append((n, part.width, part.height))
        top = y
    return parts


def update_book(book_path, sizes):
    book = json.load(open(book_path, encoding="utf-8"))
    for sec in book["sections"]:
        for p in sec["points"]:
            blocks = []
            for b in p["blocks"]:
                if b.get("t") != "img":
                    blocks.append(b)
                    continue
                name = b["src"].rsplit("/", 1)[-1].rsplit(".", 1)[0]
                for k, (n, w, h) in enumerate(sizes[name]):
                    blocks.append({"t": "img", "src": f"pdr/psvv/{n}.webp", "text": b["text"] if k == 0 else "", "w": w, "h": h})
            p["blocks"] = blocks
    with open(book_path, "w", encoding="utf-8") as f:
        json.dump(book, f, ensure_ascii=False, indent=1)
        f.write("\n")


def main(src, work, dest, book_path, only=""):
    jobs = json.load(open(os.path.join(work, "figs.json"), encoding="utf-8"))
    os.makedirs(dest, exist_ok=True)
    tmp = os.path.join(work, "parts")
    shutil.rmtree(tmp, ignore_errors=True)
    os.makedirs(tmp)
    z = Source(src, work)
    root = etree.fromstring(z.read("word/document.xml"))
    tables = [t for t in root.find(q("body")) if t.tag == q("tbl")]
    todo = []
    for job in jobs:
        if only and not job["name"].startswith(tuple(only.split(","))):
            continue
        if "copy" in job:
            im = Image.open(io.BytesIO(z.read(f"word/media/{job['copy']}"))).convert("RGB")
            im.save(os.path.join(dest, job["name"] + ".webp"), lossless=True, method=4)
        else:
            part_docx(z, root, tables, job, os.path.join(tmp, job["name"] + ".docx"))
            todo.append(job["name"])
    if todo:
        subprocess.run(["soffice", "--headless", "--convert-to", "pdf", "--outdir", tmp]
                       + [os.path.join(tmp, n + ".docx") for n in todo], check=True, capture_output=True)
        for n in todo:
            im = render(os.path.join(tmp, n + ".pdf"), CRISP_ZOOM if n.startswith(CRISP) else 1)
            im.save(os.path.join(dest, n + ".webp"), quality=88, method=4)
    sizes = {job["name"]: split_tall(dest, job["name"]) for job in jobs if os.path.exists(os.path.join(dest, job["name"] + ".webp"))}
    for job in jobs:  # pictures left as they are, already in parts
        if job["name"] not in sizes:
            parts = sorted(f[:-5] for f in os.listdir(dest) if re.fullmatch(re.escape(job["name"]) + r"_[a-z]\.webp", f))
            sizes[job["name"]] = [(n, *Image.open(os.path.join(dest, n + ".webp")).size) for n in parts]
    update_book(book_path, sizes)
    total = sum(os.path.getsize(os.path.join(dest, f)) for f in os.listdir(dest))
    print(f"{len(jobs)} pictures, {total // 1024} KB")


if __name__ == "__main__":
    main(*sys.argv[1:6])
