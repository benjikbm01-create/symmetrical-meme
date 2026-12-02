#!/usr/bin/env python3
"""Checks that no registry id of an earlier release disappeared (CLAUDE.md: never rename or remove a registry id).

    python3 tools/check/check_ids.py build/gametest/registry-ids.txt release/starhaven-0.5.1-stage5.jar [older JARs ...]

`registry-ids.txt` is written by the GameTest `progressiongametests.registryidsarelisted` (every Starhaven block, item,
entity, block entity, menu, sound, data component, creative tab, feature and dimension of this build). Each older JAR is
read for the ids it shipped: blocks, items and entities from its translation keys (`block.starhaven.*`, `item.starhaven.*`,
`entity.starhaven.*`), sounds from `sounds.json`, dimensions from `data/starhaven/dimension/*.json`. Prints what is new
since the newest JAR given and fails (exit 1) if anything shipped before is missing now.
"""
import json
import sys
import zipfile


def ids_now(path):
    out = {}
    with open(path, encoding='utf-8') as f:
        for line in f:
            kind, _, ident = line.strip().partition(' ')
            out.setdefault(kind, set()).add(ident)
    return out


def ids_in_jar(path):
    out = {'block': set(), 'item': set(), 'entity': set(), 'sound': set(), 'dimension': set()}
    with zipfile.ZipFile(path) as z:
        lang = json.loads(z.read('assets/starhaven/lang/en_us.json').decode('utf-8'))
        for key in lang:
            parts = key.split('.')
            if len(parts) == 3 and parts[1] == 'starhaven' and parts[0] in ('block', 'item', 'entity'):
                out[parts[0]].add(parts[2])
        try:
            out['sound'] = set(json.loads(z.read('assets/starhaven/sounds.json').decode('utf-8')).keys())
        except KeyError:
            pass
        for n in z.namelist():
            if n.startswith('data/starhaven/dimension/') and n.endswith('.json'):
                out['dimension'].add(n[len('data/starhaven/dimension/'):-5])
    return out


def main():
    if len(sys.argv) < 3:
        print(__doc__)
        return 2
    now = ids_now(sys.argv[1])
    missing = []
    for jar in sys.argv[2:]:
        old = ids_in_jar(jar)
        for kind, ids in old.items():
            have = now.get(kind, set())
            if kind == 'block':
                # a lang key block.starhaven.x can belong to a block or to an item that names itself like a block
                have = have | now.get('item', set())
            if kind == 'item':
                have = have | now.get('block', set())
            for i in sorted(ids - have):
                missing.append('%s %s (shipped in %s)' % (kind, i, jar))
        print('%s: %s' % (jar, ', '.join('%d %ss' % (len(v), k) for k, v in old.items())))
    newest = ids_in_jar(sys.argv[2])
    print('new since %s:' % sys.argv[2])
    for kind in ('block', 'item', 'entity', 'sound', 'dimension'):
        before = newest[kind] | (newest['block'] if kind == 'item' else set())   # block items use block.* keys
        new = sorted(now.get(kind, set()) - before)
        print('  %d new %ss' % (len(new), kind))
    for kind in ('block_entity', 'menu', 'data_component', 'creative_tab', 'feature', 'chunk_generator'):
        print('  %d %ss in total' % (len(now.get(kind, set())), kind))
    if missing:
        print('MISSING (an id that shipped before is gone):')
        for m in missing:
            print('  ' + m)
        return 1
    print('OK: every id shipped before is still registered')
    return 0


if __name__ == '__main__':
    sys.exit(main())
