#!/usr/bin/env python3
"""Stage 6 shared text: star names (galaxy map, navigation). Merged into en_us.json (idempotent).

Each Stage 6 workstream has its own generator (Odyssey, systems, galaxy map); this one holds what they share."""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')

KEYS = {
    'star.starhaven.sol': 'Sol',
    'star.starhaven.halcyon': 'Halcyon',
    'star.starhaven.elysian': 'Elysian',
    'star.starhaven.obsidian': 'Obsidian',
    'star.starhaven.nyx': 'Nyx',
    # Stage 6: uses for salvaged components
    'fabricator.starhaven.desc.circuit_board_from_salvage': 'Makes two from salvaged wreck electronics.',
    'fabricator.starhaven.desc.upgrade_fusion_drive_infernite': 'Fusion Drive with an Infernum infernite torch lining instead of Halcyon rhenium. Same drive.',
    'fabricator.starhaven.desc.salvage_recycling': 'Strips salvaged components into three iron ingots.',
    'tooltip.starhaven.salvaged_components': 'Parts recovered from wreckage. Fabricator: 3 make two circuit boards, 2 recycle into three iron ingots (scan wreckage first).',
    'discovery.starhaven.wreckage.text': 'Hull panels scoured by decades of micrometeorites. Someone was here before you. Break debris for salvaged components (the Fabricator turns them into circuit boards or iron), and look nearby for a terminal.',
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
