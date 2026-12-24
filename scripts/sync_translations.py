#!/usr/bin/env python3
"""
Copies translations from an Essentials checkout into island-core.

Only strings with the same name and the same English text are copied, and only once Essentials has translated them.

Usage:
  python3 scripts/sync_translations.py                          # Uses ../essentials
  python3 scripts/sync_translations.py --essentials PATH
  python3 scripts/sync_translations.py --check                  # Reports without writing
"""

import argparse
import glob
import os
import re
import sys

REPO_ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ISLAND_RES = os.path.join(REPO_ROOT, "island-core", "src", "main", "res")
ENTRY = re.compile(r'<(string|plurals|string-array)\s+name="([^"]+)"([^>]*)>(.*?)</\1>', re.DOTALL)


def read(path):
    with open(path, encoding="utf-8", newline="") as f:
        return f.read()


def entries(text):
    text = re.sub(r"<!--.*?-->", "", text, flags=re.DOTALL)
    return {(m[1], m[2]): m[4] for m in ENTRY.finditer(text) if 'translatable="false"' not in m[3]}


def same(a, b):
    return a is not None and b is not None and " ".join(a.split()) == " ".join(b.split())


def put(text, key, value):
    tag, name = key
    pattern = re.compile(rf'(<{tag}\s+name="{re.escape(name)}"[^>]*>)(.*?)(</{tag}>)', re.DOTALL)
    if pattern.search(text):
        return pattern.sub(lambda m: m[1] + value + m[3], text, count=1)
    end = text.rindex("</resources>")
    return f'{text[:end]}    <{tag} name="{name}">{value}</{tag}>\n{text[end:]}'


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--essentials", default=os.path.join(REPO_ROOT, "..", "essentials"))
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()

    essentials_res = os.path.join(args.essentials, "app", "src", "main", "res")
    if not os.path.isfile(os.path.join(essentials_res, "values", "strings.xml")):
        sys.exit(f"No Essentials strings in {essentials_res}")

    source = entries(read(os.path.join(essentials_res, "values", "strings.xml")))
    target = entries(read(os.path.join(ISLAND_RES, "values", "strings.xml")))
    shared = [key for key in target if same(source.get(key), target[key])]

    total = 0
    for path in sorted(glob.glob(os.path.join(essentials_res, "values-*", "strings.xml"))):
        folder = os.path.basename(os.path.dirname(path))
        island_path = os.path.join(ISLAND_RES, folder, "strings.xml")
        if not os.path.isfile(island_path):
            print(f"{folder}: not in Island, skipped")
            continue
        translated = entries(read(path))
        text = read(island_path)
        current = entries(text)
        changed = [
            key for key in shared
            if key in translated and not same(translated[key], source[key]) and not same(translated[key], current.get(key))
        ]
        for key in changed:
            text = put(text, key, translated[key])
        if changed:
            total += len(changed)
            print(f"{folder}: {len(changed)} updated ({', '.join(name for _, name in changed[:5])}{', ...' if len(changed) > 5 else ''})")
            if not args.check:
                with open(island_path, "w", encoding="utf-8", newline="") as f:
                    f.write(text)

    different = sorted(name for tag, name in target if (tag, name) in source and (tag, name) not in shared)
    missing = sorted(name for tag, name in target if (tag, name) not in source)
    print(f"\n{total} translations {'to update' if args.check else 'updated'}, {len(shared)} shared strings")
    if different:
        print(f"Different English text, not synced: {', '.join(different)}")
    if missing:
        print(f"Not in Essentials, so not translatable there: {', '.join(missing)}")


if __name__ == "__main__":
    main()
