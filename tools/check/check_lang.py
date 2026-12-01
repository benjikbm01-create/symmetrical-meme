#!/usr/bin/env python3
"""Every literal translation key the code uses must exist in en_us.json (Stage 5 UI audit).

Scans src/main/java for string literals shaped like translation keys ("<kind>.starhaven.<...>") that are complete
(not ending in '.' or '_', i.e. not a prefix that code concatenates onto) and reports those missing from the lang file.
Exit code 1 when something is missing. Run from the repository root:  python3 tools/check/check_lang.py
"""
import json, os, re, sys

ROOT = os.path.join(os.path.dirname(__file__), '..', '..')
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')
SRC = os.path.join(ROOT, 'src/main/java')
KEY = re.compile(r'"((?:[a-z_]+)\.starhaven\.[a-z0-9_.]+)"')
# literal keys built with a suffix elsewhere (e.g. "hint.starhaven." + id + ".title") end with '.'; skip those.
IGNORE_KINDS = {'textures', 'models', 'sounds'}

lang = json.load(open(LANG))
missing = {}
for dirpath, _, files in os.walk(SRC):
    for f in files:
        if not f.endswith('.java'):
            continue
        path = os.path.join(dirpath, f)
        text = open(path, encoding='utf-8').read()
        for m in KEY.finditer(text):
            k = m.group(1)
            if k.endswith('.') or k.endswith('_') or k.split('.')[0] in IGNORE_KINDS:
                continue
            # a literal immediately followed by + is a prefix, not a full key
            after = text[m.end():m.end() + 3].strip()
            if after.startswith('+'):
                continue
            if k not in lang:
                missing.setdefault(k, set()).add(os.path.relpath(path, SRC))

# keys the code builds from enums and lists
def java(rel):
    return open(os.path.join(SRC, rel), encoding='utf-8').read()

def need(k, where):
    if k not in lang:
        missing.setdefault(k, set()).add(where)

up = java('com/starhaven/space/Upgrade.java')
for name in re.findall(r'^    ([A-Z_]+)\(', up, re.M):
    need(f'upgrade.starhaven.{name.lower()}.effect', 'Upgrade enum')
sc = java('com/starhaven/space/ShipClass.java')
for name in re.findall(r'^    ([A-Z_]+)\(', sc, re.M):
    for suffix in ('', '.role', '.desc'):
        need(f'ship.starhaven.{name.lower()}{suffix}', 'ShipClass enum')
hints = java('com/starhaven/guide/Hints.java')
block = hints[hints.index('ALL'):]
block = block[:block.index(';')]
for h in re.findall(r'"([a-z0-9_]+)"', block):
    need(f'hint.starhaven.{h}.title', 'Hints.ALL')
    need(f'hint.starhaven.{h}.text', 'Hints.ALL')
# process machines: status.starhaven.<key>.<status> for every STATUSES entry
for dirpath, _, files in os.walk(SRC):
    for f in files:
        if not f.endswith('.java'):
            continue
        t = open(os.path.join(dirpath, f), encoding='utf-8').read()
        km = re.search(r'protected String key\(\) \{ return "([a-z_]+)"; \}', t)
        sm = re.search(r'STATUSES = \{([^}]*)\}', t)
        if km and sm:
            for st in re.findall(r'"([a-z_]+)"', sm.group(1)):
                need(f'status.starhaven.{km.group(1)}.{st}', f)

for k in sorted(missing):
    print(f'MISSING {k}  ({", ".join(sorted(missing[k]))})')
print(f'{len(missing)} missing translation keys')
sys.exit(1 if missing else 0)
