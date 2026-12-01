#!/usr/bin/env python3
"""Stage 6 shared text: star names (galaxy map, navigation). Merged into en_us.json (idempotent).

Each Stage 6 workstream has its own generator (Odyssey, systems, galaxy map); this one holds what they share."""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')

KEYS = {
    'star.starhaven.sol': 'Sol',
    'star.starhaven.halcyon': 'Halcyon',
    'star.starhaven.elysian': 'Elysian',
    'star.starhaven.obsidian': 'Obsidian',
    'star.starhaven.nyx': 'Nyx',
}


def merge(keys):
    with open(LANG, encoding='utf-8') as f:
        lang = json.load(f)
    lang.update(keys)
    with open(LANG, 'w', encoding='utf-8') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    merge(KEYS)
    print(f'merged {len(KEYS)} keys')
