#!/usr/bin/env python3
"""Data of the everyday-resource ores (table in vanilla_ores.py): block loot tables that mirror vanilla's ore loot
(silk touch drops the block, fortune bonus, explosion decay), tags (c:ores, c:ores/<mineral>, minecraft:<mineral>_ores,
mineable/pickaxe and the tool tiers), smelting/blasting recipes for silk-touched ore blocks, English text (names and
tooltips, merged into en_us.json) and the Moon's ore features (the Moon's worldgen JSON is hand-written; this adds
the ores to lunar_surface.json idempotently, after the Moon's own ores).

The other worlds' ore features are written by their own generators (generate_mars_data.py, generate_stage4_worlds.py,
generate_stage5_worlds.py), which import the same table. Textures and models: tools/art/generate_textures_ores.py.

Run: python3 tools/data/generate_ore_data.py      (idempotent)
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

import vanilla_ores as V

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
C = os.path.join(RES, 'data/c')
LANG = os.path.join(RES, 'assets/starhaven/lang/en_us.json')
R = 'starhaven:'


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def add_tag(rel, values, base):
    path = os.path.join(base, rel)
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path) as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(rel, tag, base)


SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}


def ore_loot(block, mineral):
    item, lo, hi, _, _, _, formula = V.MINERALS[mineral]
    functions = []
    if (lo, hi) != (1, 1):
        functions.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': float(lo),
                                                                       'max': float(hi)}, 'add': False})
    bonus = {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': f'minecraft:{formula}'}
    if formula == 'uniform_bonus_count':
        bonus['parameters'] = {'bonusMultiplier': 1}
    functions += [bonus, {'function': 'minecraft:explosion_decay'}]
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1.0, 'bonus_rolls': 0.0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + block, 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': item, 'functions': functions}]}]}],
            'random_sequence': f'starhaven:blocks/{block}'}


def tooltip(world, block, mineral, host, lang):
    item, lo, hi, _, _, tier, _ = V.MINERALS[mineral]
    drop = lang.get(f'item.minecraft.{item.split(":")[1]}', item.split(':')[1].replace('_', ' ').title())
    tool = {'wood': 'Mine with any pickaxe', 'stone': 'Needs a stone pickaxe or better',
            'iron': 'Needs an iron pickaxe or better'}[tier]
    amount = f'{lo}-{hi} ' if (lo, hi) != (1, 1) else ''
    rare = ' Rare.' if mineral in ('diamond', 'emerald') else ''
    return (f'{V.MINERAL_NAMES[mineral]} ore in {lang[f"block.starhaven.{host}"]}: drops {amount}{drop}, just like the '
            f'ore at home. {tool}.{rare}')


VANILLA_NAMES = {   # vanilla item names, for the tooltips (the vanilla lang file is not in this repository)
    'item.minecraft.raw_iron': 'Raw Iron', 'item.minecraft.raw_copper': 'Raw Copper', 'item.minecraft.raw_gold': 'Raw Gold',
    'item.minecraft.redstone': 'Redstone Dust', 'item.minecraft.lapis_lazuli': 'Lapis Lazuli', 'item.minecraft.coal': 'Coal',
    'item.minecraft.diamond': 'Diamond', 'item.minecraft.emerald': 'Emerald',
}


def moon():
    V.write_features('moon', write)
    path = os.path.join(DATA, 'worldgen/biome/lunar_surface.json')
    with open(path) as f:
        biome = json.load(f)
    step = biome['features'][6]
    for fid in V.feature_ids('moon'):
        if R + fid not in step:
            step.append(R + fid)
    write('worldgen/biome/lunar_surface.json', biome)


def main():
    with open(LANG) as f:
        lang = json.load(f)
    names = dict(VANILLA_NAMES, **lang)
    ores = V.ores()
    text = {}
    for world, block, mineral, host, *_ in ores:
        write(f'loot_table/blocks/{block}.json', ore_loot(block, mineral))
        text[f'block.starhaven.{block}'] = f'{V.WORLDS[world][1]} {V.MINERAL_NAMES[mineral]} Ore'
        text[f'tooltip.starhaven.{block}'] = tooltip(world, block, mineral, host, names)

    ids = [R + o[1] for o in ores]
    add_tag('tags/block/mineable/pickaxe.json', ids, MC)
    for tier in ('stone', 'iron'):
        add_tag(f'tags/block/needs_{tier}_tool.json', [R + o[1] for o in ores if V.MINERALS[o[2]][5] == tier], MC)
    for kind in ('block', 'item'):
        add_tag(f'tags/{kind}/ores.json', ids, C)
        for mineral in V.MINERALS:
            mine = [R + o[1] for o in ores if o[2] == mineral]
            add_tag(f'tags/{kind}/ores/{mineral}.json', mine, C)
            add_tag(f'tags/{kind}/{mineral}_ores.json', mine, MC)

    for mineral, (result, xp) in V.SMELT.items():
        blocks = [{'item': R + o[1]} for o in ores if o[2] == mineral]
        for kind, time, suffix in (('smelting', 200, 'smelting'), ('blasting', 100, 'blasting')):
            write(f'recipe/{result.split(":")[1]}_from_{suffix}_{mineral}_world_ores.json', {
                'type': f'minecraft:{kind}', 'category': 'misc', 'group': result.split(':')[1],
                'ingredient': blocks, 'result': {'id': result, 'count': 1}, 'experience': xp, 'cookingtime': time})

    moon()

    lang.update(text)
    with open(LANG, 'w') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(f'{len(ores)} world ores: loot tables, tags, {2 * len(V.SMELT)} recipes, Moon features, {len(text)} text entries')


if __name__ == '__main__':
    main()
