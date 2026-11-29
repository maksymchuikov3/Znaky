#!/usr/bin/env python3
"""Explains the excluded points of the ПДР in pdr.json.

The official text keeps the number of a deleted point with the bare words «Пункт виключено.»,
which reads like a gap. This marks such points `excluded` and replaces the line with what happened
to the point and where its subject is covered now. The notes are ours; the decrees are those
that changed the Rules.

    python3 tools/content/pdr_notes.py [pdr.json ...]
"""
import json
import sys
from pathlib import Path

DEFAULT = Path(__file__).resolve().parents[2] / "feature/learn/src/main/assets/pdr/pdr.json"

NOTES = {
    "14.1": [
        "Пункт виключено постановою Кабміну № 111 від 11.02.2013. Номер у Правилах залишили, щоб не змінювати нумерацію інших пунктів.",
        "Обгін тепер описують пункти 14.2–14.6: що перевірити перед обгоном (14.2), обов'язки водія, якого обганяють (14.3), "
        "обгін повільної техніки поза населеним пунктом (14.4), повернення на свою смугу (14.5) і де обгін заборонено (14.6).",
    ],
    "23.12": [
        "Пункт виключено змінами Кабміну до Правил. Номер залишили, щоб не змінювати нумерацію.",
        "Буксирування описують пункти 23.1–23.10, а експлуатацію составів (автомобіль чи трактор з причепом) — пункт 23.11.",
    ],
    "24.6": [
        "Пункт виключено постановою Кабміну № 1029 від 26.09.2011, як і пункт 24.7. Номер залишили, щоб не змінювати нумерацію.",
        "Вимоги до навчальної їзди тепер у пунктах 24.1–24.5, 24.8 і 24.9: хто і де може навчатися, присутність спеціаліста з підготовки водіїв, "
        "розпізнавальний знак «Навчальний транспортний засіб» і де навчатися заборонено.",
    ],
    "24.7": [
        "Пункт виключено постановою Кабміну № 1029 від 26.09.2011, разом із пунктом 24.6.",
        "Вимоги до навчальної їзди тепер у пунктах 24.1–24.5, 24.8 і 24.9.",
    ],
}


def patch(path: Path) -> int:
    data = json.loads(path.read_text(encoding="utf-8"))
    changed = 0
    for section in data["sections"]:
        for point in section["points"]:
            text = " ".join(b.get("text", "") for b in point.get("blocks", [])).strip()
            if point["n"] in NOTES and (text.startswith("Пункт виключено") or point.get("excluded")):
                point["excluded"] = True
                point["blocks"] = [{"t": "p", "text": t} for t in NOTES[point["n"]]]
                changed += 1
            elif text.lower().startswith("пункт виключено"):
                sys.exit(f"{path}: point {point['n']} is excluded but has no note in NOTES")
    path.write_text(json.dumps(data, ensure_ascii=False, indent=1) + "\n", encoding="utf-8")
    return changed


if __name__ == "__main__":
    for p in [Path(a) for a in sys.argv[1:]] or [DEFAULT]:
        print(p, patch(p), "points explained")
