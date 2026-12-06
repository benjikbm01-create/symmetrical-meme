#!/usr/bin/env python3
"""Stage 7E data (workstream 7E, ancient exploration): where ruins stand (structures, structure sets, biome tags), what
they hold (chest, reliquary, block and creature loot tables), the ancient building set's recipes and tags, the damage
types of the guardians, the advancements, and every English text of 7E (merged into lang/en_us.json).

Run: python3 tools/data/generate_stage7_ruins.py      (idempotent; only adds/updates Stage 7E keys and files)
Textures, models, blockstates: tools/art/generate_textures_stage7_ruins.py; guardian models: generate_ancients.py;
sounds: tools/audio/generate_audio_stage7_ancient.py. What the designs contain: docs/spoilers/STAGE7_SPOILERS.md.

Density is per world and tier (spacing / separation in chunks): a small ruin every ~16-24 chunks, complexes 44, vaults
64, sunken temples 28, orbital fragments 32, and the three great sites rarely (112; the citadel 80), one world each. A ruin keeps clear of
its world's larger ruins (placement arithmetic, RuinStructure.nearLarger).
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
NS = 'starhaven'


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# ----------------------------------------------------------------------------------------------------------- worlds
MARS_BIOMES = ['mars_plains', 'mars_canyons', 'mars_highlands', 'mars_polar', 'mars_volcanic', 'mars_dust_basin']


def biomes_of(world):
    if world == 'mars':
        return [f'{NS}:{b}' for b in MARS_BIOMES]
    d = json.load(open(os.path.join(DATA, 'dimension', world + '.json')))
    bs = d['generator']['biome_source']
    if bs['type'] == 'minecraft:multi_noise':
        return sorted({b['biome'] for b in bs['biomes']})
    return [bs['biome']]


SMALL_ALL = ['shrine', 'tower', 'dome', 'monoliths', 'engine']
# world: small designs (None = no small ruins), complex?, vault?, sunken?
WORLDS = {
    'moon': (SMALL_ALL, True, True, False),
    'mars': (SMALL_ALL, True, False, False),
    'mercury': (SMALL_ALL, True, False, False),
    'venus': (['shrine', 'tower', 'monoliths', 'engine'], False, False, False),
    'europa': (['shrine', 'monoliths', 'dome', 'engine'], False, False, False),
    'titan': (SMALL_ALL, True, False, False),
    'enceladus': (['shrine', 'monoliths', 'dome'], False, False, False),
    'viridia': (SMALL_ALL, True, False, False),
    'neridia': (None, False, False, True),
    'aetheris': (['shrine', 'monoliths', 'tower'], False, False, False),
    'vulkar': (SMALL_ALL, False, True, False),
    'zephyria': (['shrine', 'monoliths', 'tower', 'dome'], False, False, False),
    'aurora': (SMALL_ALL, True, False, False),
    'pelagia': (None, False, False, True),
    'ferrus': (SMALL_ALL, True, False, False),
    'tempest': (SMALL_ALL, False, True, False),
    'infernum': (['shrine', 'tower', 'monoliths', 'engine'], False, False, False),
    'noctis': (SMALL_ALL, False, True, False),
    'glacius': (SMALL_ALL, True, False, False),
    'umbra': (SMALL_ALL, False, True, False),
}
ORBITS = ['lunar_orbit', 'mars_orbit', 'jupiter_orbit', 'saturn_orbit', 'halcyon_orbit', 'elysian_orbit', 'obsidian_orbit', 'nyx_orbit']
GREAT = {'bastion': 'mars', 'hollow_temple': 'viridia', 'citadel': 'jupiter_orbit'}
# spacing, separation (chunks) per tier; a few worlds tuned (open plains see further: fewer; cluttered: a little more)
# (tuned on the first runRuinsCheck census: 9/3 gave 30-45 small ruins per km², which is spam; these give ~5-9)
SPACING = {'small': (20, 6), 'complex': (44, 14), 'vault': (64, 20), 'sunken': (28, 9), 'orbital': (32, 10), 'great': (144, 48)}
SMALL_TUNED = {'moon': (18, 6), 'mars': (18, 6), 'enceladus': (24, 8), 'aetheris': (16, 5), 'infernum': (24, 8)}
GREAT_SPACING = {'citadel': (96, 32)}

# what the world itself adds to its ruins' loot: (item, min, max)
WORLD_LOOT = {
    'moon': [('raw_ilmenite', 2, 5), ('lunar_ice_crystal', 1, 3), ('titanium_ingot', 1, 2)],
    'mars': [('raw_hematite', 2, 5), ('ceramic_composite', 1, 3), ('hematite_concretion', 1, 1)],
    'mercury': [('impact_glass', 2, 4), ('photovoltaic_wafer', 1, 2)],
    'venus': [('sulfur', 3, 6), ('pressure_ceramic', 1, 2)],
    'europa': [('vent_minerals', 2, 4), ('ocean_samples', 1, 1)],
    'titan': [('hydrocarbon_samples', 1, 1), ('lunar_ice_crystal', 2, 4)],
    'enceladus': [('plume_crystal', 1, 3), ('lunar_ice_crystal', 2, 4)],
    'viridia': [('sunpod', 2, 5), ('glowfrond', 1, 3)],
    'neridia': [('abyssal_nodule', 1, 3)],
    'aetheris': [('aether_crystal', 1, 3)],
    'vulkar': [('raw_rhenium', 1, 3), ('rhenium_ingot', 1, 1)],
    'zephyria': [('windglass_shard', 2, 4)],
    'aurora': [('vitalis_root', 1, 3), ('sweetglow_berry', 2, 4)],
    'pelagia': [('seagrape', 2, 4), ('abyssal_nodule', 1, 2)],
    'ferrus': [('raw_ferrite', 2, 4), ('ferrite_ingot', 1, 1)],
    'tempest': [('fulgurite_shard', 2, 4), ('storm_cell', 1, 1)],
    'infernum': [('raw_infernite', 1, 3), ('infernite_ingot', 1, 1)],
    'noctis': [('lumicap_gel', 2, 4), ('biolens', 1, 1)],
    'glacius': [('cryo_crystal', 1, 3)],
    'umbra': [('graviton_shard', 1, 3)],
    'lunar_orbit': [('helium3_cell', 1, 2)], 'mars_orbit': [('salvaged_components', 2, 4)],
    'jupiter_orbit': [('sulfur', 2, 4), ('helium3_cell', 1, 1)], 'saturn_orbit': [('lunar_ice_crystal', 2, 5)],
    'halcyon_orbit': [('helium3_cell', 1, 2), ('aether_crystal', 1, 1)], 'elysian_orbit': [('windglass_shard', 1, 3)],
    'obsidian_orbit': [('raw_ferrite', 2, 4)], 'nyx_orbit': [('cryo_crystal', 1, 2)],
}


def sid(name):
    return name if ':' in name else f'{NS}:{name}'


# ----------------------------------------------------------------------------------------------------------- structures
def structures():
    """Returns {structure id: (structure json, set json, biome tag)}; tiers keep clear of their world's larger tiers."""
    out = {}
    salt = 7_700_000
    worlds_all = list(WORLDS) + ORBITS
    for w in worlds_all:
        great = [g for g, gw in GREAT.items() if gw == w]
        small, complex_, vault, sunken = WORLDS.get(w, (None, False, False, False))
        tiers = []
        if great:
            tiers.append(('great', great))
        if vault:
            tiers.append(('vault', ['vault']))
        if complex_:
            tiers.append(('complex', ['complex', 'facility']))
        if sunken:
            tiers.append(('sunken', ['sunken']))
        if w in ORBITS:
            tiers.append(('orbital', ['fragment']))
        elif small:
            tiers.append(('small', small))
        larger = []
        for tier, designs in tiers:
            name = f'ruin_{tier}_{w}'
            sp, sep = SPACING[tier]
            if tier == 'small' and w in SMALL_TUNED:
                sp, sep = SMALL_TUNED[w]
            if tier == 'great':
                sp, sep = GREAT_SPACING.get(designs[0], (sp, sep))
            salt += 1
            st = {
                'type': f'{NS}:ancient_ruin',
                'biomes': f'#{NS}:has_ruin/{w}',
                'step': 'surface_structures',
                'spawn_overrides': {},
                'terrain_adaptation': 'none',
                'designs': designs,
                'palette': w,
                'avoid': [f'{NS}:{n}' for n in larger],
                # a larger ruin reaches up to ~7 chunks from its start chunk (its plan turned any way): keep that far off
                'avoid_chunks': {'great': 0, 'vault': 10, 'complex': 9, 'sunken': 6, 'small': 7, 'orbital': 4}[tier],
            }
            ss = {'structures': [{'structure': f'{NS}:{name}', 'weight': 1}],
                  'placement': {'type': 'minecraft:random_spread', 'spacing': sp, 'separation': sep, 'salt': salt}}
            out[name] = (st, ss, w, tier, designs, (sp, sep))
            larger.append(name)
    return out


# ----------------------------------------------------------------------------------------------------------- loot
def item_entry(item, lo, hi, weight=1, enchanted_book=False):
    e = {'type': 'minecraft:item', 'name': sid(item), 'weight': weight}
    fns = []
    if hi > 1 or lo != 1:
        fns.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if enchanted_book:
        fns.append({'function': 'minecraft:enchant_randomly'})
    if fns:
        e['functions'] = fns
    return e


def pool(entries, lo, hi):
    return {'rolls': {'type': 'minecraft:uniform', 'min': lo, 'max': hi} if lo != hi else lo, 'entries': entries}


def chest_table(pools):
    return {'type': 'minecraft:chest', 'pools': pools}


def world_pool(w, lo=1, hi=1):
    return pool([item_entry(i, a, b) for i, a, b in WORLD_LOOT[w]], lo, hi)


def tables():
    t = {}
    for w in list(WORLDS) + ORBITS:
        common_small = [item_entry('ancient_alloy_scrap', 1, 2, 10), item_entry('minecraft:iron_ingot', 1, 3, 8),
                        item_entry('minecraft:gold_nugget', 2, 6, 6), item_entry('ancient_power_cell', 1, 1, 2),
                        item_entry('minecraft:experience_bottle', 1, 2, 3), item_entry('salvaged_components', 1, 2, 5)]
        t[f'small_{w}'] = chest_table([pool(common_small, 2, 4), world_pool(w)])
        t[f'engine_{w}'] = chest_table([pool([item_entry('ancient_alloy_scrap', 2, 4, 10), item_entry('ancient_power_cell', 1, 1, 5),
                                              item_entry('circuit_board', 1, 2, 6), item_entry('salvaged_components', 2, 4, 8),
                                              item_entry('minecraft:copper_ingot', 2, 6, 5)], 3, 5)])
        t[f'complex_{w}'] = chest_table([pool([item_entry('ancient_alloy_scrap', 2, 4, 10), item_entry('ancient_alloy_ingot', 1, 1, 3),
                                               item_entry('ancient_power_cell', 1, 1, 4), item_entry('minecraft:diamond', 1, 2, 2),
                                               item_entry('minecraft:book', 1, 1, 3, enchanted_book=True), item_entry('circuit_board', 1, 3, 6),
                                               item_entry('superconductor', 1, 2, 3), item_entry('minecraft:gold_ingot', 1, 4, 6)], 3, 5),
                                          world_pool(w, 1, 2)])
        t[f'facility_{w}'] = chest_table([pool([item_entry('ancient_alloy_scrap', 1, 3, 8), item_entry('sample_canister', 1, 2, 6),
                                                item_entry('photonic_crystal', 1, 2, 4), item_entry('superconductor', 1, 2, 5),
                                                item_entry('ancient_power_cell', 1, 1, 4), item_entry('minecraft:book', 1, 1, 3, enchanted_book=True),
                                                item_entry('minecraft:glass_bottle', 1, 3, 4)], 3, 5), world_pool(w, 1, 2)])
        t[f'vault_{w}'] = chest_table([pool([item_entry('ancient_alloy_ingot', 1, 2, 6), item_entry('ancient_alloy_scrap', 3, 6, 8),
                                             item_entry('ancient_power_cell', 1, 2, 5), item_entry('minecraft:diamond', 1, 3, 4),
                                             item_entry('minecraft:book', 1, 1, 4, enchanted_book=True), item_entry('iridium_ingot', 1, 2, 3),
                                             item_entry('minecraft:emerald', 2, 5, 4), item_entry('minecraft:golden_apple', 1, 1, 2)], 4, 6),
                                        world_pool(w, 1, 2)])
        t[f'sunken_{w}'] = chest_table([pool([item_entry('ancient_alloy_scrap', 2, 4, 10), item_entry('ancient_power_cell', 1, 1, 4),
                                              item_entry('minecraft:prismarine_shard', 2, 5, 6), item_entry('minecraft:gold_ingot', 1, 4, 6),
                                              item_entry('minecraft:diamond', 1, 2, 2), item_entry('minecraft:nautilus_shell', 1, 1, 3)], 3, 5),
                                         world_pool(w, 1, 2)])
        t[f'orbital_{w}'] = chest_table([pool([item_entry('ancient_alloy_scrap', 2, 4, 10), item_entry('ancient_power_cell', 1, 1, 6),
                                               item_entry('photonic_crystal', 1, 2, 4), item_entry('salvaged_components', 2, 4, 8),
                                               item_entry('helium3_cell', 1, 1, 3)], 3, 4), world_pool(w)])
        # reliquaries: one share per player (the whole table is rolled for each)
        t[f'reliquary_complex_{w}'] = chest_table([pool([item_entry('ancient_alloy_ingot', 1, 1)], 1, 1),
                                                   pool([item_entry('ancient_power_cell', 1, 2, 4), item_entry('minecraft:diamond', 1, 2, 3),
                                                         item_entry('minecraft:book', 1, 1, 4, enchanted_book=True),
                                                         item_entry('ancient_glyph_stone', 4, 8, 2), item_entry('ancient_lamp', 2, 4, 3)], 2, 3),
                                                   world_pool(w, 1, 1)])
        t[f'reliquary_vault_{w}'] = chest_table([pool([item_entry('ancient_alloy_ingot', 2, 3)], 1, 1),
                                                 pool([item_entry('ancient_power_cell', 2, 3, 4), item_entry('minecraft:diamond', 2, 4, 4),
                                                       item_entry('minecraft:book', 1, 1, 4, enchanted_book=True),
                                                       item_entry('minecraft:enchanted_golden_apple', 1, 1, 1),
                                                       item_entry('iridium_ingot', 1, 3, 3)], 2, 4),
                                                 world_pool(w, 1, 2)])
        t[f'reliquary_sunken_{w}'] = chest_table([pool([item_entry('ancient_alloy_ingot', 1, 2)], 1, 1),
                                                  pool([item_entry('minecraft:heart_of_the_sea', 1, 1, 1), item_entry('minecraft:diamond', 1, 3, 4),
                                                        item_entry('minecraft:book', 1, 1, 4, enchanted_book=True),
                                                        item_entry('ancient_power_cell', 1, 2, 4)], 2, 3), world_pool(w, 1, 2)])
    t['cell_cradle'] = chest_table([pool([item_entry('ancient_power_cell', 1, 1)], 1, 1),
                                    pool([item_entry('ancient_alloy_scrap', 1, 2, 3), item_entry('minecraft:gold_nugget', 2, 5, 2)], 0, 2)])
    boss_common = [pool([item_entry('ancient_alloy_ingot', 3, 5)], 1, 1),
                   pool([item_entry('minecraft:diamond', 2, 5, 4), item_entry('minecraft:book', 1, 1, 4, enchanted_book=True),
                         item_entry('minecraft:enchanted_golden_apple', 1, 1, 1), item_entry('ancient_power_cell', 2, 4, 3)], 2, 3)]
    t['reliquary_bastion'] = chest_table([pool([item_entry('engine_hammer', 1, 1)], 1, 1)] + boss_common + [world_pool('mars', 1, 2)])
    t['reliquary_hollowmaw'] = chest_table([pool([item_entry('hollowmaw_carapace', 1, 1)], 1, 1)] + boss_common + [world_pool('viridia', 1, 2)])
    t['reliquary_gyre'] = chest_table([pool([item_entry('gyre_bow', 1, 1)], 1, 1)] + boss_common + [world_pool('jupiter_orbit', 1, 2)])
    return t


SELF_DROP = ['ancient_stone', 'ancient_bricks', 'cracked_ancient_bricks', 'ancient_tiles', 'ancient_glyph_stone', 'ancient_pillar',
             'ancient_brick_stairs', 'ancient_brick_wall', 'ancient_stone_stairs', 'ancient_alloy_block', 'ancient_alloy_grate',
             'ancient_lamp', 'ancient_conduit', 'ancient_marker', 'ancient_coffer']
SLABS = ['ancient_brick_slab', 'ancient_stone_slab']
DROPS_AS = {'glyph_dial': ('ancient_alloy_scrap', 1), 'power_socket': ('ancient_alloy_scrap', 1), 'sequence_tile': ('ancient_tiles', 1),
            'ancient_mechanism': ('ancient_alloy_scrap', 2), 'guardian_core': ('ancient_alloy_scrap', 3),
            'ancient_reliquary': ('ancient_alloy_scrap', 2), 'vent_trap': ('ancient_alloy_grate', 1)}


def block_table(name, drop=None, count=1):
    e = {'type': 'minecraft:item', 'name': sid(drop or name)}
    if count != 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': count}]
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [e], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def slab_table(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': sid(name), 'functions': [
        {'function': 'minecraft:set_count', 'count': 2, 'conditions': [{'condition': 'minecraft:block_state_property', 'block': sid(name),
                                                                         'properties': {'type': 'double'}}]},
        {'function': 'minecraft:explosion_decay'}]}]}]}


SENTINEL_LOOT = {'type': 'minecraft:entity', 'pools': [
    {'rolls': 1, 'entries': [{'type': 'minecraft:item', 'name': f'{NS}:ancient_alloy_scrap', 'functions': [
        {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 2}},
        {'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting', 'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}}]}]},
    {'rolls': 1, 'conditions': [{'condition': 'minecraft:killed_by_player'}, {'condition': 'minecraft:random_chance', 'chance': 0.08}],
     'entries': [{'type': 'minecraft:item', 'name': f'{NS}:ancient_power_cell'}]}]}


# ----------------------------------------------------------------------------------------------------------- recipes
def shaped(pattern, key, result, count=1):
    return {'type': 'minecraft:crafting_shaped', 'category': 'building', 'pattern': pattern,
            'key': {k: {'item': sid(v)} for k, v in key.items()}, 'result': {'id': sid(result), 'count': count}}


def shapeless(items, result, count=1):
    return {'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'ingredients': [{'item': sid(i)} for i in items],
            'result': {'id': sid(result), 'count': count}}


def cutting(src, result, count=1):
    return {'type': 'minecraft:stonecutting', 'ingredient': {'item': sid(src)}, 'result': {'id': sid(result), 'count': count}}


def recipes():
    r = {
        'ancient_alloy_ingot': shapeless(['ancient_alloy_scrap'] * 4 + ['titanium_ingot'] * 2, 'ancient_alloy_ingot'),
        'ancient_alloy_block': shaped([' S ', 'SIS', ' S '], {'S': 'ancient_stone', 'I': 'ancient_alloy_ingot'}, 'ancient_alloy_block', 4),
        'ancient_bricks': shaped(['SS', 'SS'], {'S': 'ancient_stone'}, 'ancient_bricks', 4),
        'ancient_tiles': shaped(['BB', 'BB'], {'B': 'ancient_bricks'}, 'ancient_tiles', 4),
        'ancient_pillar': shaped(['S', 'S'], {'S': 'ancient_stone'}, 'ancient_pillar', 2),
        'ancient_brick_stairs': shaped(['B  ', 'BB ', 'BBB'], {'B': 'ancient_bricks'}, 'ancient_brick_stairs', 4),
        'ancient_brick_slab': shaped(['BBB'], {'B': 'ancient_bricks'}, 'ancient_brick_slab', 6),
        'ancient_brick_wall': shaped(['BBB', 'BBB'], {'B': 'ancient_bricks'}, 'ancient_brick_wall', 6),
        'ancient_stone_stairs': shaped(['S  ', 'SS ', 'SSS'], {'S': 'ancient_stone'}, 'ancient_stone_stairs', 4),
        'ancient_stone_slab': shaped(['SSS'], {'S': 'ancient_stone'}, 'ancient_stone_slab', 6),
        'ancient_lamp': shaped(['BGB', 'GCG', 'BGB'], {'B': 'ancient_bricks', 'G': 'minecraft:glass', 'C': 'ancient_power_cell'}, 'ancient_lamp', 4),
        'ancient_conduit': shaped(['SSS', 'SCS', 'SSS'], {'S': 'ancient_stone', 'C': 'ancient_power_cell'}, 'ancient_conduit', 8),
        'ancient_coffer': shaped(['BBB', 'BCB', 'BBB'], {'B': 'ancient_bricks', 'C': 'minecraft:chest'}, 'ancient_coffer'),
        'cracked_ancient_bricks': {'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': {'item': sid('ancient_bricks')},
                                   'result': {'id': sid('cracked_ancient_bricks')}, 'experience': 0.1, 'cookingtime': 200},
    }
    for src, outs in {'ancient_stone': [('ancient_bricks', 1), ('ancient_tiles', 1), ('ancient_pillar', 1), ('ancient_glyph_stone', 1),
                                        ('ancient_marker', 1), ('ancient_stone_stairs', 1), ('ancient_stone_slab', 2), ('ancient_brick_stairs', 1),
                                        ('ancient_brick_slab', 2), ('ancient_brick_wall', 1)],
                      'ancient_bricks': [('ancient_tiles', 1), ('ancient_brick_stairs', 1), ('ancient_brick_slab', 2), ('ancient_brick_wall', 1)],
                      'ancient_alloy_block': [('ancient_alloy_grate', 1)]}.items():
        for out, n in outs:
            r[f'{out}_from_{src}_stonecutting'] = cutting(src, out, n)
    return r


# ----------------------------------------------------------------------------------------------------------- text
ENGLISH = {
    # the building set
    'block.starhaven.ancient_stone': 'Ancient Stone',
    'tooltip.starhaven.ancient_stone': 'Pale carved stone from the ruins of a people long gone. Builds bricks, tiles, pillars and glyph stones.',
    'block.starhaven.ancient_bricks': 'Ancient Bricks',
    'tooltip.starhaven.ancient_bricks': 'Large, finely fitted bricks of ancient stone.',
    'block.starhaven.cracked_ancient_bricks': 'Cracked Ancient Bricks',
    'tooltip.starhaven.cracked_ancient_bricks': 'Ancient bricks worn by time. In a ruin, a crack can mean something lies behind.',
    'block.starhaven.ancient_tiles': 'Ancient Tiles',
    'tooltip.starhaven.ancient_tiles': 'Square floor tiles of ancient stone.',
    'block.starhaven.ancient_glyph_stone': 'Ancient Glyph Stone',
    'tooltip.starhaven.ancient_glyph_stone': 'Carved with one of six glyphs. Use with an empty hand to turn it to the next glyph.',
    'block.starhaven.ancient_pillar': 'Ancient Pillar',
    'tooltip.starhaven.ancient_pillar': 'A fluted column drum of ancient stone.',
    'block.starhaven.ancient_brick_stairs': 'Ancient Brick Stairs',
    'tooltip.starhaven.ancient_brick_stairs': 'Stairs of ancient bricks.',
    'block.starhaven.ancient_brick_slab': 'Ancient Brick Slab',
    'tooltip.starhaven.ancient_brick_slab': 'A slab of ancient bricks.',
    'block.starhaven.ancient_brick_wall': 'Ancient Brick Wall',
    'tooltip.starhaven.ancient_brick_wall': 'A low wall of ancient bricks.',
    'block.starhaven.ancient_stone_stairs': 'Ancient Stone Stairs',
    'tooltip.starhaven.ancient_stone_stairs': 'Stairs of smooth ancient stone.',
    'block.starhaven.ancient_stone_slab': 'Ancient Stone Slab',
    'tooltip.starhaven.ancient_stone_slab': 'A slab of smooth ancient stone.',
    'block.starhaven.ancient_alloy_block': 'Ancient Alloy Cladding',
    'tooltip.starhaven.ancient_alloy_block': 'Dark bronze-green alloy panelling, the metal of the ruins. Tough (blast resistance 12).',
    'block.starhaven.ancient_alloy_grate': 'Ancient Alloy Grate',
    'tooltip.starhaven.ancient_alloy_grate': 'An open alloy grille: light and sight pass through.',
    'block.starhaven.ancient_lamp': 'Ancient Glyph Lamp',
    'tooltip.starhaven.ancient_lamp': 'A lamp of glowing glyph-glass. Use with an empty hand to put it out or light it again. Most found in ruins are dead.',
    'block.starhaven.ancient_conduit': 'Ancient Conduit',
    'tooltip.starhaven.ancient_conduit': 'Stone with a channel of glyph-metal that glows when powered. Use with an empty hand to switch its glow.',
    'block.starhaven.ancient_marker': 'Ancient Marker',
    'tooltip.starhaven.ancient_marker': 'One, two or three carved marks: the ruins number things with them. Use with an empty hand to change the count.',
    'block.starhaven.ancient_coffer': 'Ancient Coffer',
    'tooltip.starhaven.ancient_coffer': 'A carved stone chest with an alloy lid (27 slots).',
    'container.starhaven.ancient_coffer': 'Ancient Coffer',
    # the mechanisms (no items)
    'block.starhaven.ancient_seal': 'Ancient Seal',
    'block.starhaven.glyph_dial': 'Glyph Dial',
    'block.starhaven.power_socket': 'Ancient Socket',
    'block.starhaven.sequence_tile': 'Glyph Tile',
    'block.starhaven.ancient_mechanism': 'Ancient Mechanism',
    'block.starhaven.guardian_core': 'Guardian Core',
    'block.starhaven.ancient_reliquary': 'Ancient Reliquary',
    'block.starhaven.vent_trap': 'Scorched Vent',
    'block.starhaven.crumbling_tiles': 'Crumbling Tiles',
    # materials and rewards
    'item.starhaven.ancient_alloy_scrap': 'Ancient Alloy Scrap',
    'tooltip.starhaven.ancient_alloy_scrap': 'Corroded alloy from the ruins and their sentinels. 4 scrap and 2 titanium make an Ancient Alloy Ingot.',
    'item.starhaven.ancient_alloy_ingot': 'Ancient Alloy Ingot',
    'tooltip.starhaven.ancient_alloy_ingot': 'Refined ancient alloy. Clads walls (Ancient Alloy Cladding) and mends the rarest finds of the ruins on an anvil.',
    'item.starhaven.ancient_power_cell': 'Ancient Power Cell',
    'tooltip.starhaven.ancient_power_cell': 'Still holds a charge after all this time. Wakes a dead ancient socket; lights glyph lamps and conduits.',
    'item.starhaven.engine_hammer': 'Engine Hammer',
    'tooltip.starhaven.engine_hammer': 'A heavy axe of ancient alloy. A falling (critical) blow sends a quake through the ground: other creatures within 3 blocks take 5 damage and are thrown back (not players). Mend with Ancient Alloy Ingots.',
    'item.starhaven.hollowmaw_carapace': 'Hollowmaw Carapace',
    'tooltip.starhaven.hollowmaw_carapace': 'A chestplate grown, not forged: as strong as diamond, tougher, lets you dig 20 % faster, and fire burns on it half as long. Mend with Ancient Alloy Ingots.',
    'item.starhaven.gyre_bow': 'Gyre Bow',
    'tooltip.starhaven.gyre_bow': 'Its arrows fly 1.35 times as fast and far straighter (and fast arrows hit harder). Mend with Ancient Alloy Ingots.',
    # creatures
    'entity.starhaven.ancient_sentinel': 'Ancient Sentinel',
    'entity.starhaven.bastion_engine': 'The Bastion Engine',
    'entity.starhaven.hollowmaw': 'The Hollowmaw',
    'entity.starhaven.gyre_warden': 'The Gyre Warden',
    'entity.starhaven.ancient_bolt': 'Ancient Bolt',
    # in-game messages
    'ward.starhaven.puzzle': 'An ancient ward holds this chamber: it cannot be altered until its mechanism is solved.',
    'ward.starhaven.arena': 'An ancient ward holds this hall: it cannot be altered while its guardian stands.',
    'ancient.starhaven.seal': 'Sealed. Somewhere in this place, a mechanism holds it shut.',
    'ancient.starhaven.dial_still': 'The dial no longer turns: its work is done.',
    'ancient.starhaven.socket_dark': 'A dead socket. Something with a charge once fitted here.',
    'ancient.starhaven.socket_progress': 'The socket wakes (%s of %s).',
    'ancient.starhaven.solved': 'The mechanism yields. The ward on this chamber fades and a seal opens.',
    'ancient.starhaven.solved_still': 'The mechanism hums quietly. Its seal is open.',
    'ancient.starhaven.examine_dials': 'Its dials wait for the right glyphs. This place numbers things with carved marks.',
    'ancient.starhaven.examine_sequence': 'It plays its tones again. The tiles remember an order.',
    'ancient.starhaven.examine_power': 'Its sockets are dark. Power cells may still lie somewhere in these halls.',
    'ancient.starhaven.guardian_wakes': 'Something ancient stirs.',
    'ancient.starhaven.guardian_rests': 'The guardian returns to its rest.',
    'ancient.starhaven.guardian_defeated': 'The guardian has fallen. The ward lifts and the way to the reliquary opens.',
    'ancient.starhaven.core_dormant': 'A guardian rests here. It wakes when someone steps into its hall.',
    'ancient.starhaven.core_active': 'The core burns: its guardian is awake.',
    'ancient.starhaven.core_claim': 'The core recognises you. The reliquary holds your share.',
    'ancient.starhaven.core_rematch': 'The core stirs: its guardian will rise for you, if you stand in its hall.',
    'ancient.starhaven.reliquary_sealed': 'The reliquary is sealed. Its guardian still stands.',
    'ancient.starhaven.reliquary_not_yours': 'The reliquary does not answer you: only those who stood against its guardian are recognised.',
    'ancient.starhaven.reliquary_claimed': 'You have taken your share of this reliquary.',
    'ancient.starhaven.reliquary_given': 'The reliquary opens for you (%s items).',
    # hints (shown once, kept in the PDA)
    'hint.starhaven.ancient_ruin.title': 'Ancient Ruins',
    'hint.starhaven.ancient_ruin.text': 'Someone was here long before us. Ruins hold coffers, old machines and stranger things. Watch for cracked stones, carved marks and lamps that still burn: the ruins explain themselves to those who look.',
    'hint.starhaven.ancient_ward.title': 'Ancient Wards',
    'hint.starhaven.ancient_ward.text': 'Some chambers of the ruins are warded: nothing can be mined, built or blown up inside until their mechanism is solved or their guardian defeated. The way out is never closed. Wards never cover anything outside the ruins.',
    'hint.starhaven.ancient_guardian.title': 'A Guardian Wakes',
    'hint.starhaven.ancient_guardian.text': 'Watch it: every attack is announced before it lands. Its armour opens after its great attacks. If everyone leaves its hall, it returns to rest and the fight starts over. Everyone who fights in a victory gets their own share of the reliquary.',
    # deaths
    'death.attack.starhaven.ancient_crush': '%1$s was crushed by %2$s',
    'death.attack.starhaven.ancient_crush.player': '%1$s was crushed by %2$s',
    'death.attack.starhaven.ancient_shockwave': '%1$s was struck down by %2$s',
    'death.attack.starhaven.ancient_shockwave.player': '%1$s was struck down by %2$s',
    'death.attack.starhaven.ancient_scald': '%1$s was scalded by an ancient vent',
    'death.attack.starhaven.ancient_scald.player': '%1$s was scalded by an ancient vent while fleeing %2$s',
    # advancements
    'advancements.starhaven.ancient_discover.title': 'Those Who Came Before',
    'advancements.starhaven.ancient_discover.description': 'Walk into an ancient ruin',
    'advancements.starhaven.ancient_solve_puzzle.title': 'The Mechanism Yields',
    'advancements.starhaven.ancient_solve_puzzle.description': 'Solve the puzzle of an ancient mechanism',
    'advancements.starhaven.ancient_reliquary.title': 'A Share of the Past',
    'advancements.starhaven.ancient_reliquary.description': 'Take your share from an ancient reliquary',
    'advancements.starhaven.ancient_defeat_guardian.title': 'The Old Watch Ends',
    'advancements.starhaven.ancient_defeat_guardian.description': 'Defeat one of the great ancient guardians',
}


HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')
CHAPTER = ('ancient_ruins', 'Ancient Ruins', [
    'Someone built across every star system long before us, and vanished. Their ruins stand on many worlds and drift in '
    'some orbits: small shrines, towers and broken machines; buried halls under ruined entrances; sunken temples on deep '
    'sea floors; larger vaults; and a few great sites, rare and guarded.',
    'Nothing points the way to them. Look for silhouettes on the horizon, odd stone breaking the ground, exhaust stacks '
    'of buried halls, a lamp burning in the dark. Ruins only rise in land never seen before: on an old world, travel '
    'past the places you know.',
    'Some chambers are warded: they cannot be mined, built in or blown up until their mechanism is solved or their '
    'guardian defeated. The way out is never closed. The ruins explain their puzzles to those who look: carved marks '
    'number things, tones repeat, dead sockets wait for power.',
    'Reliquaries give every player their own share, once. Ancient stone is building material once mined; 4 Ancient Alloy '
    'Scrap and 2 titanium make an Ancient Alloy Ingot; Ancient Power Cells light glyph lamps and conduits.'])


def handbook(lang):
    book = json.load(open(HANDBOOK, encoding='utf-8'))
    cid, title, paras = CHAPTER
    if cid not in book['chapters']:
        book['chapters'].append(cid)
    book['text'][f'handbook.starhaven.{cid}.title'] = title
    book['text'][f'handbook.starhaven.{cid}.text'] = '\n'.join(paras)
    write(HANDBOOK, book)
    write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
    lang.update(book['text'])


def advancements():
    def adv(name, icon, frame, criteria, parent, hidden=False):
        return {'display': {'icon': {'id': sid(icon)}, 'title': {'translate': f'advancements.starhaven.ancient_{name}.title'},
                            'description': {'translate': f'advancements.starhaven.ancient_{name}.description'}, 'frame': frame,
                            'show_toast': True, 'announce_to_chat': frame != 'task', 'hidden': hidden},
                'criteria': criteria, 'parent': parent}
    impossible = {'done': {'trigger': 'minecraft:impossible'}}
    return {
        'ancient/discover': adv('discover', 'ancient_glyph_stone', 'task', {'entered': {'trigger': 'minecraft:location', 'conditions': {
            'player': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'location': {'structures': f'#{NS}:ancient_ruins'}}}]}}},
            f'{NS}:moon'),
        'ancient/solve_puzzle': adv('solve_puzzle', 'ancient_lamp', 'task', impossible, f'{NS}:ancient/discover'),
        'ancient/reliquary': adv('reliquary', 'ancient_alloy_ingot', 'goal', impossible, f'{NS}:ancient/solve_puzzle'),
        'ancient/defeat_guardian': adv('defeat_guardian', 'ancient_power_cell', 'challenge', impossible, f'{NS}:ancient/discover', hidden=True),
    }


def merge_tag(path, values, replace=False):
    existing = []
    if os.path.exists(path):
        existing = json.load(open(path)).get('values', [])
    vals = existing + [v for v in values if v not in existing]
    write(path, {'replace': replace, 'values': vals})


def main():
    lang = json.load(open(LANG, encoding='utf-8'))
    known = {k.split('.', 2)[2] for k in lang if k.startswith(('item.starhaven.', 'block.starhaven.')) and k.count('.') == 2}
    known |= {k.split('.', 2)[2] for k in ENGLISH if k.startswith(('item.starhaven.', 'block.starhaven.'))}
    # structures, sets, biome tags, the structure tag
    sts = structures()
    for name, (st, ss, w, tier, designs, sp) in sts.items():
        write(os.path.join(DATA, 'worldgen/structure', name + '.json'), st)
        write(os.path.join(DATA, 'worldgen/structure_set', name + '.json'), ss)
    for w in list(WORLDS) + ORBITS:
        write(os.path.join(DATA, 'tags/worldgen/biome/has_ruin', w + '.json'), {'replace': False, 'values': biomes_of(w)})
    write(os.path.join(DATA, 'tags/worldgen/structure/ancient_ruins.json'), {'replace': False, 'values': [f'{NS}:{n}' for n in sts]})
    # loot
    tbl = tables()
    for name, t in tbl.items():
        for p in t['pools']:
            for e in p['entries']:
                n = e['name']
                if n.startswith(NS + ':'):
                    assert n.split(':')[1] in known, f'loot {name} names unknown item {n}'
        write(os.path.join(DATA, 'loot_table/chests/ruins', name + '.json'), t)
    for b in SELF_DROP:
        write(os.path.join(DATA, 'loot_table/blocks', b + '.json'), block_table(b))
    for b in SLABS:
        write(os.path.join(DATA, 'loot_table/blocks', b + '.json'), slab_table(b))
    for b, (drop, n) in DROPS_AS.items():
        write(os.path.join(DATA, 'loot_table/blocks', b + '.json'), block_table(b, drop, n))
    write(os.path.join(DATA, 'loot_table/entities/ancient_sentinel.json'), SENTINEL_LOOT)
    # recipes
    for name, r in recipes().items():
        write(os.path.join(DATA, 'recipe', name + '.json'), r)
    # damage types (no shield stops a crushing blow or a ring along the floor: the counter is to move)
    for dt in ('ancient_crush', 'ancient_shockwave', 'ancient_scald'):
        write(os.path.join(DATA, 'damage_type', dt + '.json'), {'message_id': f'{NS}.{dt}', 'exhaustion': 0.1,
                                                                 'scaling': 'when_caused_by_living_non_player'})
    merge_tag(os.path.join(MC, 'tags/damage_type/bypasses_shield.json'), [f'{NS}:ancient_crush', f'{NS}:ancient_shockwave', f'{NS}:ancient_scald'])
    # block and item tags
    stoneish = [f'{NS}:{b}' for b in SELF_DROP + SLABS + list(DROPS_AS) + ['crumbling_tiles']]
    merge_tag(os.path.join(MC, 'tags/block/mineable/pickaxe.json'), stoneish)
    merge_tag(os.path.join(MC, 'tags/block/stairs.json'), [f'{NS}:ancient_brick_stairs', f'{NS}:ancient_stone_stairs'])
    merge_tag(os.path.join(MC, 'tags/block/slabs.json'), [f'{NS}:ancient_brick_slab', f'{NS}:ancient_stone_slab'])
    merge_tag(os.path.join(MC, 'tags/block/walls.json'), [f'{NS}:ancient_brick_wall'])
    merge_tag(os.path.join(MC, 'tags/item/stairs.json'), [f'{NS}:ancient_brick_stairs', f'{NS}:ancient_stone_stairs'])
    merge_tag(os.path.join(MC, 'tags/item/slabs.json'), [f'{NS}:ancient_brick_slab', f'{NS}:ancient_stone_slab'])
    merge_tag(os.path.join(MC, 'tags/item/walls.json'), [f'{NS}:ancient_brick_wall'])
    merge_tag(os.path.join(MC, 'tags/item/axes.json'), [f'{NS}:engine_hammer'])
    merge_tag(os.path.join(MC, 'tags/item/chest_armor.json'), [f'{NS}:hollowmaw_carapace'])
    merge_tag(os.path.join(MC, 'tags/item/enchantable/bow.json'), [f'{NS}:gyre_bow'])
    # 7D's suit sealing: the carapace can be sealed against vacuum like any family chestplate
    merge_tag(os.path.join(DATA, 'tags/item/sealable_armor.json'), [f'{NS}:hollowmaw_carapace'])
    merge_tag(os.path.join(MC, 'tags/item/enchantable/durability.json'), [f'{NS}:gyre_bow'])
    merge_tag(os.path.join(MC, 'tags/item/enchantable/vanishing.json'), [f'{NS}:gyre_bow'])
    merge_tag(os.path.join(MC, 'tags/entity_type/fall_damage_immune.json'), [f'{NS}:ancient_sentinel', f'{NS}:bastion_engine',
                                                                              f'{NS}:hollowmaw', f'{NS}:gyre_warden'])
    merge_tag(os.path.join(DATA, 'tags/entity_type/ancient_guardians.json'), [f'{NS}:bastion_engine', f'{NS}:hollowmaw', f'{NS}:gyre_warden'])
    # advancements
    for name, a in advancements().items():
        write(os.path.join(DATA, 'advancement', name + '.json'), a)
    # text
    lang.update(ENGLISH)
    handbook(lang)
    with open(LANG, 'w', encoding='utf-8') as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print(f'{len(sts)} ruin structures, {len(tbl)} chest/reliquary tables, {len(recipes())} recipes, {len(ENGLISH)} texts')
    for name, (st, ss, w, tier, designs, sp) in sts.items():
        print(f'  {name}: {designs} spacing {sp[0]}/{sp[1]} avoid {st["avoid"]}')


if __name__ == '__main__':
    main()
