#!/usr/bin/env python3
"""Lists every recipe of the 26.3 server jar that takes one of this mod's results or ingredients, and what it makes.

  python3 -I scripts/scan-vanilla-recipes.py [server-26.3.jar]

The jar is the inner one: <arbor-dl>/inner/META-INF/versions/26.3/server-26.3.jar. Used to build the conversion table
in Loops.java (see docs/loop-scan.md). Prints "<item> -> <recipe file> <what it makes>". Game files are only read."""
import json
import re
import sys
import zipfile

JAR = sys.argv[1] if len(sys.argv) > 1 else "/root/scratch/arbor-dl/inner/META-INF/versions/26.3/server-26.3.jar"
SRC = open(__file__.replace("scripts/scan-vanilla-recipes.py", "src/dev/danielstephenson/arbor/recipes/Catalog.java")).read()
ITEMS = sorted(set(re.findall(r'"minecraft:([a-z0-9_]+)"', SRC)))


def ingredients(o):
    if isinstance(o, str):
        yield o
    elif isinstance(o, list):
        for x in o:
            yield from ingredients(x)
    elif isinstance(o, dict):
        for k, v in o.items():
            if k not in ("result", "category", "group", "type"):
                yield from ingredients(v)


with zipfile.ZipFile(JAR) as z:
    for name in sorted(z.namelist()):
        if not (name.startswith("data/minecraft/recipe/") and name.endswith(".json")):
            continue
        d = json.loads(z.read(name))
        made = d.get("result")
        made = made.get("id") if isinstance(made, dict) else made
        used = set(ingredients({k: v for k, v in d.items() if k != "result"}))
        for item in ITEMS:
            if "minecraft:" + item in used:
                print(item, "->", name.split("/")[-1], made)
