"""Будує «Словник водія» у feature/car/.../GlossaryTerms.kt і terms.json.

Розділ «Терміни Правил» береться ДОСЛІВНО з п. 1.10 ПДР (feature/learn assets pdr/pdr.json),
розділ «Поняття з інших розділів ПДР» — дослівні пункти Правил. У розділі «Мале судно» терміни
ПСВВШУ і типової форми правил плавання теж дослівні (glossary_boat.py, з psvv.json і boat.json).
Решта — довідка застосунку своїми словами.

Запуск: python3 tools/content/build_glossary.py [шлях_до_terms.json]
"""
import json, re, sys, pathlib
sys.path.insert(0, str(pathlib.Path(__file__).parent))
from glossary_pdr import PDR_OFFICIAL, PDR_OTHER
from glossary_more import ELECTRIC, MOTO, WATER
from glossary_texts import EXPANDED, EXTRA
from glossary_car import BODY, ENGINE, TRANSMISSION, CHASSIS, BRAKES, SAFETY, ELECTRICS, SPECS, SERVICE
from glossary_new import NEW
from glossary_pictures import PICTURES
from glossary_boat import official_water

ROOT = pathlib.Path(__file__).resolve().parents[2]
OUT = ROOT / "feature/car/src/main/kotlin/com/znaky/feature/car/GlossaryTerms.kt"
PDR_JSON = ROOT / "feature/learn/src/main/assets/pdr/pdr.json"

_pdr = json.loads(PDR_JSON.read_text())
_points = {p["n"]: p for sec in _pdr["sections"] for p in sec["points"] if p["n"].split(".")[0] == str(sec["n"])}


def _p110():
    """All terms of п. 1.10 with their verbatim text (sub-items kept on their own lines)."""
    blocks = _points["1.10"]["blocks"]
    out, cur = [], None
    for b in blocks[1:]:
        t = b["text"]
        m = re.match(r"^([а-яіїєґ'’ ,()«»\-]+?) [-–—] (.+)$", t)
        if m and len(m[1]) < 70 and not re.match(r"^[а-яґєії]\)", t):
            cur = [m[1].strip(), m[2].strip()]
            out.append(cur)
        else:
            cur[1] += "\n" + t
    return out


def _official_pdr():
    """Chapter 1: verbatim п. 1.10; display names, «see» and synonyms reuse our old entries."""
    old = {t.lower(): (t, see, syn) for t, _, see, syn in PDR_OFFICIAL}
    rows = []
    for head, text in _p110():
        hit = next((v for k, v in old.items() if head == k or head.startswith(k + " (") or head.startswith(k + ",")), None)
        if hit is None and head.startswith("залишення місця"):
            hit = old["залишення місця дтп"]
        name = hit[0] if hit else head[0].upper() + head[1:]
        syn = hit[2] if hit else None
        if head.lower() != name.lower():
            syn = head if syn is None else syn + ", " + head
        rows.append((name, text, hit[1] if hit else None, syn))
    return rows


# Other ПДР notions: the text is the whole verbatim point of the Rules named next to it.
RULES_POINTS = [
    ("Перестроювання", ["10.1", "10.3"], "Смуга руху", None),
    ("Поворот", ["10.4"], "Перехрестя", None),
    ("Розворот", ["10.7"], "Маневрування", None),
    ("Покажчики повороту", ["9.2"], "Перестроювання", "поворотники"),
    ("Аварійна світлова сигналізація", ["9.9"], "Знак аварійної зупинки", "аварійка"),
    ("Знак аварійної зупинки", ["9.10"], "Аварійна світлова сигналізація", "аварійний трикутник"),
    ("Навчальна їзда", ["24.5"], None, None),
    ("Гужовий віз", ["7.2"], None, "гужовий транспорт"),
    ("Сигнали світлофора", ["8.7.3"], None, "світлофор"),
    ("Додаткова секція світлофора", ["8.7.2"], "Сигнали світлофора", "стрілка світлофора"),
    ("Табличка із зеленою стрілкою", ["8.7.3#12"], "Сигнали світлофора", "стрілка на табличці"),  # one block of the point
    ("Реверсивний світлофор", ["8.7.4"], "Сигнали світлофора", "реверсивна смуга"),
    ("Трамвайний світлофор", ["8.7.5"], "Сигнали світлофора", "біло-місячний сигнал"),
    ("Світлофор на залізничному переїзді", ["8.7.6"], "Залізничний переїзд", None),
    ("Пішохідний світлофор", ["8.7.7"], "Сигнали світлофора", "силует пішохода"),
    ("Шлагбаум", ["20.5"], "Залізничний переїзд", None),
    ("Перевезення пасажирів", ["21.1"], "Пасажир", None),
]


def _blocks(ref):
    """«8.7.3» → every block of the point, «8.7.3#12» → only its block 12 (from 0)."""
    n, _, i = ref.partition("#")
    blocks = _points[n]["blocks"]
    return [blocks[int(i)]] if i else blocks


def _rules():
    rows = []
    for name, pts, see, syn in RULES_POINTS:
        text = "\n\n".join((n + ". " if len(pts) > 1 else "") + "\n".join(b["text"] for b in _blocks(n)) for n in pts)
        rows.append((name, text, see, syn, "ПДР п. " + ", ".join(n.split("#")[0] for n in pts)))
    return rows

CHAPTERS = [
    ("PDR", "Терміни Правил", "Усі терміни з пункту 1.10 Правил дорожнього руху — дослівно, як у Правилах.", "ПДР п. 1.10", _official_pdr()),
    ("RULES", "Поняття з інших розділів ПДР", "Слова, яких немає в п. 1.10, з дослівним текстом пункту Правил, де про них сказано.", "ПДР", _rules()),
    ("BODY", "Кузов і типи кузовів", "Геометрія авто, силові елементи кузова і чим седан відрізняється від ліфтбека.", "Будова авто", BODY),
    ("ENGINE", "Двигун, паливо й вихлоп", "Як працює двигун, наддув, впорскування, охолодження і системи очищення вихлопу.", "Будова авто", ENGINE),
    ("TRANSMISSION", "Трансмісія і привід", "Зчеплення, коробки передач, диференціали і види приводу.", "Будова авто", TRANSMISSION),
    ("CHASSIS", "Ходова, колеса й гальма", "Підвіска, кермо, шини, диски і гальмівна система.", "Будова авто", CHASSIS + BRAKES),
    ("SAFETY", "Безпека і системи допомоги", "Безпечне водіння, пасивна безпека, електронні помічники водія і домедична допомога.", "Безпека руху", SAFETY),
    ("ELECTRICS", "Електрика й діагностика", "Акумулятор, світло, блоки керування і що означають помилки на панелі.", "Будова авто", ELECTRICS),
    ("ELECTRIC", "Електромобілі та гібриди", "Гібриди, батарея, зарядка, роз’єми та особливості електроавто.", "Електромобіль", ELECTRIC),
    ("SERVICE", "Характеристики, ТО і купівля", "Цифри з техпаспорта, бездоріжжя, обслуговування, перевірка вживаного авто і трохи гаражного сленгу.", "Експлуатація авто", SPECS + SERVICE),
    ("MOTO", "Мотоцикл", "Будова мотоцикла, екіпірування і правила для категорій A1 та A.", "Мотоцикл", MOTO),
    # Official terms first (verbatim); a retold entry with the same name gives way to the official one.
    ("WATER", "Мале судно", "Човни, гідроцикли й правила плавання для судноводія.", "Мале судно",
     official_water() + [w for w in WATER if w[0].lower() not in {r[0].lower() for r in official_water()}]),
]

# Our own texts use one apostrophe, ’; the quoted Rules keep the one their source has.
_APOSTROPHE = re.compile("(?<=[а-яіїєґ])'(?=[а-яіїєґ])", re.I)
_official_names = {r[0] for c in CHAPTERS[:2] for r in c[4]} | {r[0] for r in official_water()}

def own(s):
    return s and _APOSTROPHE.sub("’", s)

def own_see(s):
    return s and ", ".join(x if x in _official_names else own(x) for x in s.split(", "))

def kstr(s):
    return "null" if s is None else '"' + s.replace("\\", "\\\\").replace('"', '\\"').replace("$", "\\$").replace("\n", "\\n") + '"'

seen = set()
rows, js = [], []
used_pics = set()
for cid, title, intro, default_src, items in CHAPTERS:
    for item in list(items) + EXTRA.get(cid, []) + NEW.get(cid, []):
        term, text, see, syn = item[:4]
        src = item[4] if len(item) > 4 else default_src
        water_official = cid == "WATER" and src.startswith(("ПСВВШУ", "Типова форма"))
        if water_official and any(t.lower() == term.lower() for t, _ in seen):
            # «Обгін» on the water is not the ПДР «Обгін»: the two entries are told apart by name.
            syn = term if syn is None else syn + ", " + term
            term = term + " (судноплавство)"
        key = (term, cid)
        if any(t == term for t, _ in seen) and (term, text, see, syn) in EXTRA.get(cid, []):
            print('skip duplicate', term); continue
        assert key not in seen, key
        official = cid in ("PDR", "RULES") or water_official
        if not official:
            text = EXPANDED.get(term, text)
            assert text.endswith((".", "»", ")")), term
        assert not any(t.lower() == term.lower() for t, _ in seen), term
        seen.add(key)
        if not official:
            src = "Довідка застосунку · " + src
        if cid in ("PDR", "RULES") and see and see.split()[0] in ("Розділ", "Розділи", "П.", "Знак", "Знаки"):
            # «Розділ 27» here means a section of the Rules, not a chapter of this book.
            see = "ПДР " + see[0].lower() + see[1:]
        pic = PICTURES.get(term)
        if pic:
            used_pics.add(term)
        if not official:
            term, text, see, syn = own(term), own(text), own_see(see), own(syn)
        rows.append(f"    GlossaryTerm({kstr(term)}, TermCategory.{cid}, {kstr(text)}, {kstr(src)}, {kstr(see)}, {kstr(syn)}, {kstr(pic)}),")
        js.append({"term": term, "chapter": cid, "chapterTitle": title, "text": text, "source": src, "see": see, "synonyms": syn, "picture": pic})

chapters_kt = "\n".join(
    f"    {cid}({kstr(title)}, {kstr(intro)}, {i + 1}),"
    for i, (cid, title, intro, _, _) in enumerate(CHAPTERS)
)

OUT.write_text(f"""package com.znaky.feature.car

// Generated by tools/content/build_glossary.py — edit the data there, not here.
// Chapters PDR and RULES quote the Rules verbatim (from pdr.json), and so do the WATER terms whose source is
// ПСВВШУ or the model form of boat rules (from psvv.json / boat.json); the rest is the app's own reference text.

/** Chapters of the «Словник водія» book, in reading order. */
internal enum class TermCategory(val title: String, val intro: String, val number: Int) {{
{chapters_kt}
}}

internal val GlossaryTerms: List<GlossaryTerm> = listOf(
{chr(10).join(rows)}
)
""")
assert used_pics == set(PICTURES), set(PICTURES) - used_pics
print(len(rows), "terms;", {c[0]: len(c[4]) for c in CHAPTERS})
if len(sys.argv) > 1:
    pathlib.Path(sys.argv[1]).write_text(json.dumps(js, ensure_ascii=False, indent=1))
