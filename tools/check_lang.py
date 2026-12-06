"""Checks each translation of AgriCraft's lang files against en_us.

For every lang file next to an en_us.json (the mod's own and the crop packs' in src/main/resources), it reports
keys missing from the translation, keys that en_us does not have, duplicate keys, and values whose format
placeholders (%s, %d, %1$s, %%) or trailing space differ from the English. The crop packs' en_us files are generated,
so run datagen first for those to be checked; a pack translation only needs the keys whose English is literal text.

usage: python tools/check_lang.py        exit code 1 when something is wrong
"""
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PLACEHOLDER = re.compile(r"%(?:\d+\$)?[sd%]")
# a value that is only another translation key, such as "item.croptopia.corn", names the crop through its mod
POINTER = re.compile(r"^(?:item|block)\.[a-z0-9_]+\.[a-z0-9_./]+$")


def load(path):
    pairs = json.loads(path.read_text(encoding="utf-8"), object_pairs_hook=lambda kv: kv)
    keys = [k for k, _ in pairs]
    duplicates = sorted({k for k in keys if keys.count(k) > 1})
    return dict(pairs), duplicates


def check(english_path, translation_path, partial):
    problems = []
    english, _ = load(english_path)
    translation, duplicates = load(translation_path)
    problems += [f"duplicate key {k}" for k in duplicates]
    wanted = {k for k, v in english.items() if not (partial and POINTER.match(v))}
    problems += [f"missing {k}" for k in sorted(wanted - translation.keys())]
    problems += [f"not in en_us: {k}" for k in sorted(translation.keys() - english.keys())]
    for key in sorted(wanted & translation.keys()):
        a, b = english[key], translation[key]
        if PLACEHOLDER.findall(a) != PLACEHOLDER.findall(b):
            problems.append(f"placeholders differ in {key}: {PLACEHOLDER.findall(a)} vs {PLACEHOLDER.findall(b)}")
        if a.endswith(" ") != b.endswith(" "):
            problems.append(f"trailing space differs in {key}")
    return problems


def main():
    failed = False
    main_lang = ROOT / "src/main/resources/assets/agricraft/lang"
    pairs = [(main_lang / "en_us.json", p, False) for p in sorted(main_lang.glob("*.json"))
             if p.name not in ("en_us.json", "en_us_old.json")]
    for translation in sorted((ROOT / "src/main/resources/resourcepacks").glob("*/assets/*/lang/*.json")):
        mod = translation.parts[-3]
        english = ROOT / f"src/generated/resources/resourcepacks/{mod}/assets/{mod}/lang/en_us.json"
        if english.exists():
            pairs.append((english, translation, True))
        else:
            print(f"skipped {translation.relative_to(ROOT)}: no generated en_us (run datagen)")
    for english, translation, partial in pairs:
        problems = check(english, translation, partial)
        name = translation.relative_to(ROOT).as_posix()
        print(f"{name}: {'ok' if not problems else str(len(problems)) + ' problem(s)'}")
        for problem in problems:
            print("  " + problem)
        failed |= bool(problems)
    sys.exit(1 if failed else 0)


if __name__ == "__main__":
    main()
