#!/usr/bin/env python3
"""Writes `sources` into core/data/src/main/assets/content/questions.json: what «Про базу питань» shows.

Numbers, dates and links come from the texts the app already ships (pdr.json, psvv.json, boat.json,
other_docs.json); the days of the last check are in sources_checked.json, by hand. A check means: the official
site was opened and shows no newer order on the questions (hsc.gov.ua) or no newer change of the Rules
(zakon.rada.gov.ua). Never move a date without that check.

`confirmed` in the same file is the owner's word that nothing has changed. It lets a release through for as long as
a check does, but it is not a check: the app keeps showing the day of the last real one.

    python3 tools/content/sources.py              after a check or a change of any of those files
    python3 tools/content/sources.py --max-age 30 fails when the last check or confirmation is older (the release workflow runs it)
"""
import argparse
import datetime
import json
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[2]
PACK = ROOT / "core/data/src/main/assets/content/questions.json"
PDR = ROOT / "feature/learn/src/main/assets/pdr"
TOOLS = ROOT / "tools/content"

BANK = {
    "name": "Наказ ГСЦ МВС", "number": "№ 225", "date": "2025-10-29",
    "url": "https://hsc.gov.ua/index/poslugi/vidacha-posvidchennya-vodiya/pitannya-ta-ispit-z-pdr/",
}


def load(path):
    return json.loads(path.read_text())


def iso(day):
    return datetime.datetime.strptime(day, "%d.%m.%Y").date().isoformat()


def act(file, name, url=None):
    """A text of the app: its own number and date, and its latest change."""
    d = load(PDR / file)
    date, number = re.search(r"від (\d\d\.\d\d\.\d{4}) (№ \d+)", d["source"]).groups()
    out = {"name": name, "number": number, "date": iso(date), "url": url or d["sourceUrl"].replace("-п", "-%D0%BF")}
    changes = re.findall(r"(№ \d+) від (\d\d\.\d\d\.\d{4})", d["edition"])
    if changes:
        out |= {"change": changes[-1][0], "changeDate": iso(changes[-1][1])}
    return out


def sources():
    checked = load(TOOLS / "sources_checked.json")
    return {
        "bank": BANK | {"checked": checked["bank"]},
        "rules": act("pdr.json", "Постанова КМУ") | {"checked": checked["rules"]},
        "documents": [
            {"name": d["name"], "date": iso(d["edition"]), "url": d["url"]} for d in load(TOOLS / "other_docs.json")["documents"]
        ],
        "boat": [act("psvv.json", "Наказ Мінтрансу"), act("boat.json", "Наказ Мінінфраструктури")],
    }


def main():
    args = argparse.ArgumentParser()
    args.add_argument("--max-age", type=int)
    max_age = args.parse_args().max_age
    pack = load(PACK)
    if max_age is not None:
        today = datetime.date.today()
        confirmed = load(TOOLS / "sources_checked.json").get("confirmed", {})
        # ISO dates: the later one is the greater string.
        last = {k: max(pack["sources"][k]["checked"], confirmed.get(k, {}).get("date", "")) for k in ("bank", "rules")}
        old = [k for k, day in last.items() if (today - datetime.date.fromisoformat(day)).days > max_age]
        for k in old:
            print(f"::error::Last check or confirmation of «{k}» was on {last[k]}, over {max_age} days ago. "
                  f"Open {pack['sources'][k]['url']}, then update tools/content/sources_checked.json and run tools/content/sources.py")
        sys.exit(1 if old else 0)

    s = sources()
    bank, rules = s["bank"], s["rules"]
    day = lambda d: ".".join(reversed(d.split("-")))
    edition = f"Питання: {bank['name']} {bank['number']} від {day(bank['date'])}; ПДР зі змінами {rules['change']} від {day(rules['changeDate'])}"
    if pack.get("sources") == s and pack["rulesEdition"] == edition:
        print("no changes")
        return
    rest = {k: v for k, v in pack.items() if k not in ("version", "rulesEdition", "sources")}
    pack = {"version": pack["version"] + 1, "rulesEdition": edition, "sources": s} | rest
    PACK.write_text(json.dumps(pack, ensure_ascii=False, separators=(",", ":")) + "\n")
    print("version", pack["version"], edition)


if __name__ == "__main__":
    main()
