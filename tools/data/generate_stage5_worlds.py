#!/usr/bin/env python3
"""Writes the Stage 5D datapack: the Halcyon system. Halcyon orbit and four worlds (Viridia, Neridia, Aetheris,
Vulkar) with their dimension types, noises, noise settings (terrain from the Java density functions in
com.starhaven.halcyon.HalcyonTerrain), surface rules, biomes, ores and features; block tags, block loot tables, the
probe-cache loot tables, crafting/smelting recipes and every English text of the Halcyon content.

Run: python3 tools/data/generate_stage5_worlds.py      (idempotent; only adds/updates Halcyon keys in en_us.json)

Feature order: all Halcyon biomes list their features in ONE global order (FEATURE_ORDER below): ores, then the
world's growth feature, then the probe site. Every id is used by one world only except halcyon_probe_site, which is
always last, so the biome source never sees a feature-order cycle (GameTests marsBiomeFeatureOrder and
HalcyonGameTests.halcyonFeatureOrder check all Starhaven biomes together).

Music: no new audio in this checkpoint (Stage 4.5 is a separate workstream); each biome borrows an existing Starhaven
track (listed in MUSIC) until the Halcyon music exists.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

import vanilla_ores

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
ASSETS = os.path.join(RES, 'assets/starhaven')
R = 'starhaven:'


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# ------------------------------------------------------------------ surface-rule helpers (as generate_stage4_worlds)
def block(name):
    return {'type': 'minecraft:block', 'result_state': {'Name': name}}


def cond(test, then):
    return {'type': 'minecraft:condition', 'if_true': test, 'then_run': then}


def seq(*rules):
    return {'type': 'minecraft:sequence', 'sequence': list(rules)}


def depth(offset, kind='floor'):
    return {'type': 'minecraft:stone_depth', 'offset': offset, 'surface_type': kind, 'add_surface_depth': False,
            'secondary_depth_range': 0}


def y_above(y):
    return {'type': 'minecraft:y_above', 'anchor': {'absolute': y}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}


def not_(c):
    return {'type': 'minecraft:not', 'invert': c}


def noise_at(name, lo, hi=10.0):
    return {'type': 'minecraft:noise_threshold', 'noise': R + name, 'min_threshold': lo, 'max_threshold': hi}


def biome_is(*names):
    return {'type': 'minecraft:biome', 'biome_is': [R + n for n in names]}


STEEP = {'type': 'minecraft:steep'}
BEDROCK = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
               block('minecraft:bedrock'))


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': R + name, 'xz_scale': xz, 'y_scale': y}


NOISES = {
    'viridia_a': (-9, [1.0, 1.0, 0.5]), 'viridia_b': (-9, [1.0, 0.5]), 'viridia_c': (-8, [1.0, 0.4]),
    'viridia_detail': (-5, [1.0, 0.5, 0.25]), 'viridia_spores': (-7, [1.0, 0.5]), 'viridia_stone': (-5, [1.0, 0.5]),
    'neridia_a': (-9, [1.0, 1.0, 0.5]), 'neridia_b': (-9, [1.0, 0.3]), 'neridia_detail': (-5, [1.0, 0.5, 0.25]),
    'neridia_reef': (-5, [1.0, 0.5]),
    'vulkar_a': (-9, [1.0, 1.0, 0.5]), 'vulkar_b': (-8, [1.0, 0.5]), 'vulkar_c': (-8, [1.0, 0.4]),
    'vulkar_detail': (-5, [1.0, 0.5, 0.25]), 'vulkar_ash': (-6, [1.0, 0.5]),
    'aetheris_lumps': (-4, [1.0, 0.5, 0.25]), 'aetheris_seed': (-3, [1.0]), 'aetheris_crystal': (-7, [1.0, 0.5]),
}


def height(shape, a, b, c, d):
    return {'type': 'minecraft:cache_2d', 'argument': {
        'type': 'starhaven:halcyon_height', 'shape': shape, 'a': noise(a), 'b': noise(b), 'c': noise(c), 'detail': noise(d)}}


def solid(h):
    return {'type': 'starhaven:mars_solid', 'height': h}


def router(final, continents=0.0, vegetation=0.0):
    return {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0, 'temperature': 0.0,
        'vegetation': vegetation, 'continents': continents, 'erosion': 0.0, 'depth': 0.0, 'ridges': 0.0,
        'initial_density_without_jaggedness': final, 'final_density': final,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0}


def settings(final, default_block, surface_rule, sea_level=-64, fluid='minecraft:air', continents=0.0, vegetation=0.0):
    return {
        'sea_level': sea_level, 'disable_mob_generation': True, 'aquifers_enabled': False, 'ore_veins_enabled': False,
        'legacy_random_source': False, 'default_block': {'Name': default_block}, 'default_fluid': {'Name': fluid},
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(final, continents, vegetation), 'spawn_target': [], 'surface_rule': surface_rule}


def dim_type(name, ambient=0.0, ultrawarm=False):
    return {'ultrawarm': ultrawarm, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False,
            'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
            'ambient_light': ambient, 'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld',
            'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
            'effects': R + name}


# One global order for every Halcyon biome (see the module docstring).
FEATURE_ORDER = {
    # the worlds' own ores, then the everyday-resource ores of vanilla_ores.py (each id belongs to one world)
    6: ['abyssal_nodules_ore', 'aether_crystal_vein', 'rhenium_vein'] + [i for w in ('viridia', 'neridia', 'aetheris', 'vulkar')
                                                                          for i in vanilla_ores.feature_ids(w)],
    9: ['viridia_growth', 'neridia_growth', 'aetheris_growth', 'vulkar_growth'],
    10: ['halcyon_probe_site'],
}

# Borrowed tracks until Halcyon has its own music (Stage 4.5 audio is a separate workstream).
MUSIC = {'viridia': 'music.mars_habitat', 'neridia': 'music.europa_ocean', 'aetheris': 'music.saturn',
         'vulkar': 'music.venus', 'halcyon_orbit': 'music.orbit'}


def biome(world, features, temp=0.8, water=0x3F76E4, water_fog=0x050533, ambient=None, downfall=0.0):
    feats = [[] for _ in range(11)]
    for step, order in FEATURE_ORDER.items():
        feats[step] = [R + f for f in order if f in features]
    unknown = set(features) - {f for o in FEATURE_ORDER.values() for f in o}
    assert not unknown, unknown
    effects = {'sky_color': 0, 'fog_color': 0, 'water_color': water, 'water_fog_color': water_fog,
               'music': {'sound': R + MUSIC[world], 'min_delay': 300, 'max_delay': 1200, 'replace_current_music': True}}
    if ambient:
        effects['ambient_sound'] = R + ambient
    # creature spawn lists stay empty: wildlife is a separate workstream (spawn spots are listed in the Stage 5D report)
    return {'has_precipitation': False, 'temperature': temp, 'downfall': downfall, 'effects': effects,
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': feats}


def params(continents=(-2.0, 2.0), humidity=(-2.0, 2.0)):
    full = [-2.0, 2.0]
    return {'temperature': full, 'humidity': list(humidity), 'continentalness': list(continents), 'erosion': full,
            'weirdness': full, 'depth': full, 'offset': 0.0}


def ore(name, size, targets, count, lo, hi, air_discard=0.0):
    write(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {
        'size': size, 'discard_chance_on_air_exposure': air_discard,
        'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': t}, 'state': {'Name': s}}
                    for t, s in targets]}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': R + name, 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo},
                                                      'max_inclusive': {'absolute': hi}}},
        {'type': 'minecraft:biome'}]})


def simple_feature(name):
    write(f'worldgen/configured_feature/{name}.json', {'type': R + name, 'config': {}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': R + name, 'placement': []})


def dimension(name, settings_name, biome_source):
    write(f'dimension/{name}.json', {'type': R + name, 'generator': {
        'type': 'minecraft:noise', 'settings': settings_name, 'biome_source': biome_source}})


def worlds():
    for n, (octave, amps) in NOISES.items():
        write(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

    # ---------------------------------------------------------------- Viridia
    viridia_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(61)), block(R + 'viridia_loam')),            # river and sea beds: dark loam
            cond(STEEP, block(R + 'viridia_stone')),
            cond(biome_is('viridia_highlands'), cond(noise_at('viridia_stone', 0.45), block(R + 'viridia_stone'))),
            block(R + 'viridia_soil'))),
        cond(depth(3), cond(not_(STEEP), block(R + 'viridia_loam'))),
    )
    v_height = height('viridia', 'viridia_a', 'viridia_b', 'viridia_c', 'viridia_detail')
    write('worldgen/noise_settings/viridia.json', settings(solid(v_height), R + 'viridia_stone', viridia_rule, sea_level=62,
                                                           fluid='minecraft:water', continents=noise('viridia_b'),
                                                           vegetation=noise('viridia_spores')))
    simple_feature('viridia_growth')
    vanilla_ores.write_features('viridia', write)
    vf = ['viridia_growth', 'halcyon_probe_site'] + vanilla_ores.feature_ids('viridia')
    teal_water = dict(water=0x2FB5A8, water_fog=0x0A3A3A)
    write('worldgen/biome/viridia_jungle.json', biome('viridia', vf, temp=0.95, downfall=0.9, **teal_water))
    write('worldgen/biome/viridia_spore_hollows.json', biome('viridia', vf, temp=0.9, downfall=0.9, **teal_water))
    write('worldgen/biome/viridia_highlands.json', biome('viridia', vf, temp=0.7, downfall=0.6, **teal_water))
    dimension('viridia', R + 'viridia', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'viridia_jungle', 'parameters': params(continents=(-2.0, 0.25), humidity=(-2.0, 0.3))},
        {'biome': R + 'viridia_spore_hollows', 'parameters': params(continents=(-2.0, 0.25), humidity=(0.3, 2.0))},
        {'biome': R + 'viridia_highlands', 'parameters': params(continents=(0.25, 2.0))}]})
    write('dimension_type/viridia.json', dim_type('viridia'))

    # ---------------------------------------------------------------- Neridia
    neridia_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(34)), block(R + 'neridia_basalt')),          # the deep floor and the trenches
            cond(STEEP, block(R + 'neridia_basalt')),
            cond(biome_is('neridia_reefs'), cond(not_(y_above(61)), cond(noise_at('neridia_reef', 0.25),
                                                                          block(R + 'reefstone')))),
            cond(y_above(80), cond(noise_at('neridia_reef', -0.1, 0.3), block(R + 'neridia_basalt'))),
            block(R + 'neridia_sand'))),
        cond(depth(3), cond(y_above(34), cond(not_(STEEP), block(R + 'neridia_sand')))),
    )
    n_height = height('neridia', 'neridia_a', 'neridia_b', 'neridia_a', 'neridia_detail')
    n_cont = {'type': 'minecraft:mul', 'argument1': {'type': 'minecraft:add', 'argument1': n_height, 'argument2': -55.0},
              'argument2': 0.05}
    write('worldgen/noise_settings/neridia.json', settings(solid(n_height), R + 'neridia_basalt', neridia_rule, sea_level=64,
                                                           fluid='minecraft:water', continents=n_cont))
    ore('abyssal_nodules_ore', 6, [(R + 'neridia_basalt', R + 'abyssal_nodules')], 9, -60, 24)
    simple_feature('neridia_growth')
    vanilla_ores.write_features('neridia', write)
    nf = ['abyssal_nodules_ore', 'neridia_growth', 'halcyon_probe_site'] + vanilla_ores.feature_ids('neridia')
    ocean = dict(water=0x1F6FB8, water_fog=0x04223F)
    write('worldgen/biome/neridia_isles.json', biome('neridia', nf, temp=1.0, **ocean))
    write('worldgen/biome/neridia_reefs.json', biome('neridia', nf, temp=1.0, water=0x2A9FC2, water_fog=0x063A4A))
    write('worldgen/biome/neridia_deep.json', biome('neridia', nf, temp=0.9, water=0x15457A, water_fog=0x020A1C))
    dimension('neridia', R + 'neridia', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'neridia_deep', 'parameters': params(continents=(-2.0, -0.55))},
        {'biome': R + 'neridia_reefs', 'parameters': params(continents=(-0.55, 0.45))},
        {'biome': R + 'neridia_isles', 'parameters': params(continents=(0.45, 2.0))}]})
    write('dimension_type/neridia.json', dim_type('neridia'))

    # ---------------------------------------------------------------- Aetheris
    aetheris_rule = seq(
        cond(depth(0), seq(cond(STEEP, block(R + 'skystone')), block(R + 'aether_turf'))),
    )
    islands = {'type': 'starhaven:aetheris_islands', 'lumps': noise('aetheris_lumps', 1.0, 1.0), 'seed': noise('aetheris_seed')}
    write('worldgen/noise_settings/aetheris.json', settings(islands, R + 'skystone', aetheris_rule,
                                                            vegetation=noise('aetheris_crystal')))
    ore('aether_crystal_vein', 5, [(R + 'skystone', R + 'aether_crystal_ore')], 10, 40, 170)
    simple_feature('aetheris_growth')
    vanilla_ores.write_features('aetheris', write)
    af = ['aether_crystal_vein', 'aetheris_growth', 'halcyon_probe_site'] + vanilla_ores.feature_ids('aetheris')
    write('worldgen/biome/aetheris_skyreach.json', biome('aetheris', af, temp=0.3, ambient='venus.wind'))
    write('worldgen/biome/aetheris_crystal_drifts.json', biome('aetheris', af, temp=0.25, ambient='venus.wind'))
    dimension('aetheris', R + 'aetheris', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'aetheris_skyreach', 'parameters': params(humidity=(-2.0, 0.35))},
        {'biome': R + 'aetheris_crystal_drifts', 'parameters': params(humidity=(0.35, 2.0))}]})
    write('dimension_type/aetheris.json', dim_type('aetheris'))

    # ---------------------------------------------------------------- Vulkar
    vulkar_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(52)), block('minecraft:magma_block')),        # lava river and lake beds
            cond(not_(y_above(56)), block('minecraft:obsidian')),           # quenched lava shores
            cond(STEEP, block(R + 'vulkar_basalt')),
            cond(biome_is('vulkar_ash_wastes'), block(R + 'vulkar_ash')),
            cond(noise_at('vulkar_ash', 0.45), block(R + 'vulkar_ash')),
            block(R + 'vulkar_basalt'))),
        cond(depth(2), cond(biome_is('vulkar_ash_wastes'), cond(not_(STEEP), block(R + 'vulkar_ash')))),
    )
    k_height = height('vulkar', 'vulkar_a', 'vulkar_b', 'vulkar_c', 'vulkar_detail')
    write('worldgen/noise_settings/vulkar.json', settings(solid(k_height), R + 'vulkar_basalt', vulkar_rule, sea_level=54,
                                                          fluid='minecraft:lava', vegetation=noise('vulkar_ash')))
    ore('rhenium_vein', 4, [(R + 'vulkar_basalt', R + 'rhenium_ore')], 6, -60, 48)
    simple_feature('vulkar_growth')
    vanilla_ores.write_features('vulkar', write)
    kf = ['rhenium_vein', 'vulkar_growth', 'halcyon_probe_site'] + vanilla_ores.feature_ids('vulkar')
    write('worldgen/biome/vulkar_basalt_plains.json', biome('vulkar', kf, temp=2.0))
    write('worldgen/biome/vulkar_ash_wastes.json', biome('vulkar', kf, temp=2.0))
    dimension('vulkar', R + 'vulkar', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'vulkar_basalt_plains', 'parameters': params(humidity=(-2.0, 0.25))},
        {'biome': R + 'vulkar_ash_wastes', 'parameters': params(humidity=(0.25, 2.0))}]})
    write('dimension_type/vulkar.json', dim_type('vulkar', ambient=0.06, ultrawarm=True))

    # ---------------------------------------------------------------- Halcyon orbit (empty space, like saturn_orbit)
    simple_feature('halcyon_probe_site')
    write('worldgen/biome/halcyon_orbit.json', biome('halcyon_orbit', ['halcyon_probe_site'], temp=0.8))
    dimension('halcyon_orbit', R + 'orbit_void', {'type': 'minecraft:fixed', 'biome': R + 'halcyon_orbit'})
    write('dimension_type/halcyon_orbit.json', dim_type('halcyon_orbit'))


# ================================================================== blocks: tags and loot
TERRAIN = ['viridia_soil', 'viridia_loam', 'viridia_stone', 'sporewood', 'halcyon_planks', 'parasol_cap',
           'neridia_sand', 'neridia_basalt', 'reefstone', 'glowcoral', 'skystone', 'aether_turf', 'vulkar_basalt',
           'vulkar_ash']
PLANTS = ['glowfrond', 'sporebell', 'spirecane', 'brinebloom', 'lantern_kelp', 'tidefan', 'windreed', 'skybell',
          'driftvine', 'aether_moss', 'emberbloom', 'cinderbrush', 'ashcap', 'ember_moss']
ORES = {'abyssal_nodules': ('abyssal_nodule', 1, 2), 'aether_crystal_ore': ('aether_crystal', 1, 2),
        'rhenium_ore': ('raw_rhenium', 1, 1)}
PICKAXE = ['viridia_stone', 'neridia_basalt', 'reefstone', 'glowcoral', 'skystone', 'vulkar_basalt',
           'abyssal_nodules', 'aether_crystal_ore', 'rhenium_ore', 'tidal_generator', 'methane_seep']
SHOVEL = ['viridia_soil', 'viridia_loam', 'neridia_sand', 'aether_turf', 'vulkar_ash']
AXE = ['sporewood', 'halcyon_planks', 'parasol_cap', 'spirecane']
NEEDS_IRON = ['abyssal_nodules', 'aether_crystal_ore', 'rhenium_ore']
PLANTABLE = ['viridia_soil', 'viridia_loam', 'neridia_sand', 'aether_turf', 'vulkar_ash', 'vulkar_basalt',
             '#minecraft:dirt', '#minecraft:sand']

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
SHEARS = {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}


def self_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def ore_drop(block, item, lo, hi):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + block, 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': R + item, 'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]}


def crop_drop(crop, produce, seeds, lo, hi):
    """Vanilla wheat-style: ripe -> produce (lo..hi) and 1-3 seeds; unripe -> its seed back."""
    ripe = {'condition': 'minecraft:block_state_property', 'block': R + crop, 'properties': {'age': '7'}}
    return {'type': 'minecraft:block', 'functions': [{'function': 'minecraft:explosion_decay'}], 'pools': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + produce, 'conditions': [ripe],
             'functions': [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]},
            {'type': 'minecraft:item', 'name': R + seeds}]}]},
        {'rolls': 1, 'bonus_rolls': 0, 'conditions': [ripe], 'entries': [{'type': 'minecraft:item', 'name': R + seeds,
            'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune',
                           'formula': 'minecraft:binomial_with_bonus_count', 'parameters': {'extra': 2, 'probability': 0.57}}]}]}]}


def add_tag(rel, values, base=MC):
    path = os.path.join(base, rel)
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path) as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(rel, tag, base)


def blocks():
    for b in TERRAIN + PLANTS + ['tidal_generator']:
        write(f'loot_table/blocks/{b}.json', self_drop(b))
    for b, (item, lo, hi) in ORES.items():
        write(f'loot_table/blocks/{b}.json', ore_drop(b, item, lo, hi))
    write('loot_table/blocks/methane_seep.json', {'type': 'minecraft:block', 'pools': []})   # the gas escapes
    write('loot_table/blocks/sunpod_crop.json', crop_drop('sunpod_crop', 'sunpod', 'sunpod_seeds', 1, 3))
    write('loot_table/blocks/threadleaf_crop.json', crop_drop('threadleaf_crop', 'threadleaf_fibre', 'threadleaf_seeds', 2, 4))
    # the tidal generator joins power grids like every generator
    add_tag('tags/block/power_conductors.json', [R + 'tidal_generator'], DATA)
    add_tag('tags/block/halcyon_plantable.json', [v if v.startswith('#') else R + v for v in PLANTABLE], DATA)
    add_tag('tags/block/mineable/pickaxe.json', [R + b for b in PICKAXE])
    add_tag('tags/block/mineable/shovel.json', [R + b for b in SHOVEL])
    add_tag('tags/block/mineable/axe.json', [R + b for b in AXE])
    add_tag('tags/block/mineable/hoe.json', [R + 'parasol_cap'])
    add_tag('tags/block/needs_iron_tool.json', [R + b for b in NEEDS_IRON])
    add_tag('tags/block/planks.json', [R + 'halcyon_planks'])
    add_tag('tags/item/planks.json', [R + 'halcyon_planks'])
    add_tag('tags/block/logs.json', [R + 'sporewood'])
    add_tag('tags/item/logs.json', [R + 'sporewood'])
    add_tag('tags/block/logs_that_burn.json', [R + 'sporewood'])
    add_tag('tags/item/logs_that_burn.json', [R + 'sporewood'])
    add_tag('tags/block/crops.json', [R + 'sunpod_crop', R + 'threadleaf_crop'])
    add_tag('tags/block/maintains_farmland.json', [R + 'sunpod_crop', R + 'threadleaf_crop'])
    add_tag('tags/item/villager_plantable_seeds.json', [R + 'sunpod_seeds', R + 'threadleaf_seeds'])


# ================================================================== probe caches
def entry(item, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


CACHES = {   # world -> supplies useful there (the survey log is always in the first pool)
    'viridia': [entry(R + 'sunpod_seeds', 10, 2, 4), entry(R + 'threadleaf_seeds', 10, 2, 4), entry(R + 'spirecane', 8, 2, 5),
                entry(R + 'water_canister', 4), entry(R + 'circuit_board', 6, 1, 2), entry(R + 'hydroponic_tray', 3, 1, 2)],
    'neridia': [entry(R + 'abyssal_nodule', 10, 1, 3), entry(R + 'fuel_canister', 6), entry(R + 'titanium_ingot', 8, 2, 4),
                entry(R + 'oxygen_candle', 6), entry(R + 'pressure_ceramic', 5, 1, 2), entry(R + 'circuit_board', 5, 1, 2)],
    'aetheris': [entry(R + 'aether_crystal', 8, 1, 2), entry(R + 'oxygen_candle', 8), entry(R + 'jetpack', 2),
                 entry(R + 'photovoltaic_wafer', 6, 1, 2), entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'circuit_board', 5, 1, 2)],
    'vulkar': [entry(R + 'raw_rhenium', 8, 1, 3), entry(R + 'suit_thermal_lining', 3), entry(R + 'ceramic_composite', 8, 2, 4),
               entry(R + 'oxygen_candle', 6), entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'circuit_board', 5, 1, 2)],
    'orbit': [entry(R + 'circuit_board', 8, 1, 3), entry(R + 'structural_panel', 8, 2, 4), entry(R + 'oxygen_candle', 6),
              entry(R + 'photovoltaic_wafer', 5, 1, 2), entry(R + 'energy_cell', 3)],
}


def caches():
    for world, supplies in CACHES.items():
        write(f'loot_table/chests/halcyon_probe_{world}.json', {'type': 'minecraft:chest', 'pools': [
            {'rolls': 1, 'bonus_rolls': 0, 'entries': [entry(R + 'survey_probe_log', 1)]},
            {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 5}, 'bonus_rolls': 0, 'entries': supplies}]})


# ================================================================== recipes (vanilla crafting/smelting)
def shapeless(name, ingredients, result, count=1, category='misc'):
    write(f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': category,
                                  'ingredients': [{'item': i} for i in ingredients],
                                  'result': {'id': result, 'count': count}})


def cooking(name, kind, ingredient, result, xp, time):
    write(f'recipe/{name}.json', {'type': kind, 'category': 'misc', 'ingredient': {'item': ingredient},
                                  'result': {'id': result, 'count': 1}, 'experience': xp, 'cookingtime': time})


DYES = {'glowfrond': 'cyan', 'sporebell': 'magenta', 'brinebloom': 'red', 'tidefan': 'purple', 'lantern_kelp': 'lime',
        'windreed': 'white', 'skybell': 'light_blue', 'driftvine': 'blue', 'emberbloom': 'orange', 'ashcap': 'gray',
        'cinderbrush': 'black'}


def recipes():
    shapeless('halcyon_planks_from_sporewood', [R + 'sporewood'], R + 'halcyon_planks', 4, 'building')
    shapeless('halcyon_planks_from_spirecane', [R + 'spirecane'] * 3, R + 'halcyon_planks', 2, 'building')
    shapeless('white_wool_from_threadleaf', [R + 'threadleaf_fibre'] * 4, 'minecraft:white_wool', 1, 'building')
    shapeless('string_from_threadleaf', [R + 'threadleaf_fibre'], 'minecraft:string', 2)
    for plant, dye in DYES.items():
        shapeless(f'{dye}_dye_from_{plant}', [R + plant], f'minecraft:{dye}_dye')
    cooking('rhenium_ingot_from_smelting', 'minecraft:smelting', R + 'raw_rhenium', R + 'rhenium_ingot', 1.0, 200)
    cooking('rhenium_ingot_from_blasting', 'minecraft:blasting', R + 'raw_rhenium', R + 'rhenium_ingot', 1.0, 100)
    cooking('glass_from_neridia_sand', 'minecraft:smelting', R + 'neridia_sand', 'minecraft:glass', 0.1, 200)
    cooking('glass_from_vulkar_ash', 'minecraft:smelting', R + 'vulkar_ash', 'minecraft:glass', 0.1, 200)


# ================================================================== English text
LANG = {
    'itemGroup.starhaven.halcyon': 'Starhaven: Halcyon',
    # ---- places
    'planet.starhaven.halcyon_orbit': 'Halcyon Orbit',
    'planet.starhaven.halcyon_orbit.desc': 'High above Viridia\'s green crescent, in the light of an orange-white star 40 light years from home. The staging point of the Halcyon system: every world here is a short hop away.',
    'planet.starhaven.viridia': 'Viridia',
    'planet.starhaven.viridia.desc': 'Breathable air! 0.9 g, a warm jungle of giant parasol fungi in teal, violet and gold, rivers, and undergrowth that glows at night. Food, fibre and fast-growing cane.',
    'planet.starhaven.neridia': 'Neridia',
    'planet.starhaven.neridia.desc': 'A warm ocean world of volcanic archipelagos, glowing reefs and deep trenches. 1.1 g; the air is thick with carbon dioxide (not breathable). Tidal power, deep-sea nodules, and methane seeps on the shores: Halcyon\'s fuel stop.',
    'planet.starhaven.aetheris': 'Aetheris',
    'planet.starhaven.aetheris.desc': 'Floating islands above a luminous cloud sea, 0.3 g, cold, thin unbreathable air and constant strong winds. There is no ground below the islands: a fall is the end. The best wind power anywhere, and Aether Crystals.',
    'planet.starhaven.vulkar': 'Vulkar',
    'planet.starhaven.vulkar.desc': 'A volcanic world close to Halcyon: basalt plains, ash, rivers and lakes of lava under an ember-red haze. Scorching (suit coolers work hard without Thermal Lining). Geothermal power and rhenium, the system\'s rare heavy metal.',
    # ---- biomes
    'biome.starhaven.viridia_jungle': 'Viridian Jungle',
    'biome.starhaven.viridia_spore_hollows': 'Spore Hollows',
    'biome.starhaven.viridia_highlands': 'Teal Highlands',
    'biome.starhaven.neridia_isles': 'Neridian Isles',
    'biome.starhaven.neridia_reefs': 'Glow Reefs',
    'biome.starhaven.neridia_deep': 'Neridian Deep',
    'biome.starhaven.aetheris_skyreach': 'Skyreach Islands',
    'biome.starhaven.aetheris_crystal_drifts': 'Crystal Drifts',
    'biome.starhaven.vulkar_basalt_plains': 'Basalt Plains',
    'biome.starhaven.vulkar_ash_wastes': 'Ash Wastes',
    'biome.starhaven.halcyon_orbit': 'Halcyon Orbit',
    # ---- arrival and safety hints
    'hint.starhaven.arrive_halcyon_orbit.title': 'Halcyon',
    'hint.starhaven.arrive_halcyon_orbit.text': 'An orange-white star, 40 light years from home, and four worlds: Viridia (breathable!), Neridia (ocean, fuel), Aetheris (sky islands, wind) and Vulkar (lava, heat). Fuel for the way home: a Methane Harvester beside Neridia\'s methane seeps.',
    'hint.starhaven.arrive_viridia.title': 'Viridia',
    'hint.starhaven.arrive_viridia.text': 'You can breathe here: the first world beyond Earth with air. Your suit and tanks still only refill from your oxygen network. Sunpod and threadleaf seeds grow in trays anywhere; spirecane grows fast by the rivers.',
    'hint.starhaven.arrive_neridia.title': 'Neridia',
    'hint.starhaven.arrive_neridia.text': 'Warm, but the air is carbon dioxide: keep your helmet on. The fizzing crusts on the shores are methane seeps: a Methane Harvester within 3 blocks makes rocket fuel. The trenches hold abyssal nodules and vents (bring the Selkie).',
    'hint.starhaven.arrive_aetheris.title': 'Aetheris',
    'hint.starhaven.arrive_aetheris.text': 'Low gravity and floating islands. Beneath the islands there is nothing but cloud: if you fall off, nothing stops you and you will not come back. Build railings, carry a Jetpack. The constant wind makes Wind Turbines here the best anywhere.',
    'hint.starhaven.arrive_vulkar.title': 'Vulkar',
    'hint.starhaven.arrive_vulkar.text': 'Scorching: without Thermal Lining your suit uses air twice as fast. Lava rivers and lakes: a Geothermal Generator above lava gives strong power here. Rhenium ore lies deep in the basalt.',
    'hint.starhaven.viridia_spores.title': 'Spores',
    'hint.starhaven.viridia_spores.text': 'The sporebells of the Spore Hollows shed clouds of spores. They are harmless but allergenic: without a closed helmet you sneeze and feel weak for a few seconds. Wear your spacesuit helmet here.',
    'hint.starhaven.aetheris_void.title': 'Falling!',
    'hint.starhaven.aetheris_void.text': 'Below Aetheris\' islands there is only the cloud sea and no ground at all. A Jetpack can still carry you back up; otherwise the fall is fatal and what you carry is lost.',
    'message.starhaven.spores': 'Achoo! Spores. A closed helmet filters them.',
    'message.starhaven.aetheris_falling': 'You are falling into the cloud sea: there is no ground below!',
    # ---- research
    'research.starhaven.research_halcyon_survey': 'Halcyon Survey',
    'research.starhaven.research_halcyon_survey.desc': 'Decades of measurements by Earth\'s uncrewed survey probes.',
    'research.starhaven.research_halcyon_survey.unlocks': 'Unlocks: Tidal Generator; Aether Crystal solar panels and energy cells; rhenium Thermal Shielding and rocket engines.',
    # ---- the machine and the fuel stop
    'block.starhaven.tidal_generator': 'Tidal Generator',
    'tooltip.starhaven.tidal_generator': 'Place it in the sea (12+ water blocks around it). Neridia\'s two moons raise the strongest tides: up to 48 E/t, following the tide. Earth: about a third.',
    'fabricator.starhaven.desc.tidal_generator': 'Power from the tides: in the sea, with at least 12 water blocks around it. Up to 48 E/t on Neridia (strongest between high and low water), a third of that on Earth.',
    'status.starhaven.env_gen.tidal_dry': 'Needs to stand in the sea: %2$s water blocks around it (12 needed).',
    'status.starhaven.env_gen.tidal_none': 'No tides here: this sea has no moon to pull it.',
    'status.starhaven.env_gen.tidal_flood': 'Flood tide: +%s E/t (tide %s%%).',
    'status.starhaven.env_gen.tidal_ebb': 'Ebb tide: +%s E/t (tide %s%%).',
    'fabricator.starhaven.desc.methane_harvester': 'Turns Titan\'s methane lakes, or Neridia\'s methane seeps, into Fuel Canisters. 15 E/t.',
    'status.starhaven.methane_harvester.no_methane': 'No liquid methane or methane seep within 3 blocks: build it on a Titan lake shore or beside a Neridia seep.',
    'fabricator.starhaven.desc.wind_turbine': 'Power from wind: open sky and an atmosphere (Earth, Mars, Titan, Venus; Halcyon\'s worlds, best of all Aetheris). Higher above the ground is better; storms help.',
    # ---- Fabricator alternatives
    'fabricator.starhaven.desc.advanced_solar_panel_aether': 'Aether Crystals focus light: three Advanced Solar Panels from two crystals.',
    'fabricator.starhaven.desc.energy_cell_aether': 'Two Energy Cells from an Aether Crystal lattice and cobalt-manganese from abyssal nodules.',
    'fabricator.starhaven.desc.upgrade_thermal_shielding_rhenium': 'Thermal Shielding from rhenium superalloy: no gold needed.',
    'fabricator.starhaven.desc.rocket_engine_rhenium': 'Two Rocket Engines with rhenium-alloy nozzles.',
    'fabricator.starhaven.desc.habitat_insulation_fibre': 'Habitat Insulation woven from threadleaf fibre: no gold or wool needed.',
    # ---- blocks
    'block.starhaven.viridia_soil': 'Viridia Soil',
    'block.starhaven.viridia_loam': 'Viridia Loam',
    'block.starhaven.viridia_stone': 'Viridia Stone',
    'block.starhaven.sporewood': 'Sporewood',
    'block.starhaven.halcyon_planks': 'Halcyon Planks',
    'block.starhaven.parasol_cap': 'Parasol Cap',
    'block.starhaven.glowfrond': 'Glowfrond',
    'block.starhaven.sporebell': 'Sporebell',
    'block.starhaven.spirecane': 'Spirecane',
    'block.starhaven.sunpod_crop': 'Sunpod',
    'block.starhaven.threadleaf_crop': 'Threadleaf',
    'block.starhaven.neridia_sand': 'Neridia Sand',
    'block.starhaven.neridia_basalt': 'Neridia Basalt',
    'block.starhaven.reefstone': 'Reefstone',
    'block.starhaven.abyssal_nodules': 'Abyssal Nodules',
    'block.starhaven.methane_seep': 'Methane Seep',
    'block.starhaven.glowcoral': 'Glowcoral',
    'block.starhaven.lantern_kelp': 'Lantern Kelp',
    'block.starhaven.tidefan': 'Tidefan',
    'block.starhaven.brinebloom': 'Brinebloom',
    'block.starhaven.skystone': 'Skystone',
    'block.starhaven.aether_turf': 'Aether Turf',
    'block.starhaven.aether_crystal_ore': 'Aether Crystal Ore',
    'block.starhaven.windreed': 'Windreed',
    'block.starhaven.skybell': 'Skybell',
    'block.starhaven.driftvine': 'Driftvine',
    'block.starhaven.aether_moss': 'Aether Moss',
    'block.starhaven.vulkar_basalt': 'Vulkar Basalt',
    'block.starhaven.vulkar_ash': 'Vulkar Ash',
    'block.starhaven.rhenium_ore': 'Rhenium Ore',
    'block.starhaven.emberbloom': 'Emberbloom',
    'block.starhaven.cinderbrush': 'Cinderbrush',
    'block.starhaven.ashcap': 'Ashcap',
    'block.starhaven.ember_moss': 'Ember Moss',
    # ---- items
    'item.starhaven.sunpod_seeds': 'Sunpod Seeds',
    'item.starhaven.sunpod': 'Sunpod',
    'item.starhaven.threadleaf_seeds': 'Threadleaf Seeds',
    'item.starhaven.threadleaf_fibre': 'Threadleaf Fibre',
    'item.starhaven.abyssal_nodule': 'Abyssal Nodule',
    'item.starhaven.aether_crystal': 'Aether Crystal',
    'item.starhaven.raw_rhenium': 'Raw Rhenium',
    'item.starhaven.rhenium_ingot': 'Rhenium Ingot',
    'item.starhaven.survey_probe_log': 'Survey Probe Log',
    # ---- tooltips
    'tooltip.starhaven.viridia_soil': 'Viridia\'s mossy topsoil. Sunpod and threadleaf seeds and spirecane grow on it.',
    'tooltip.starhaven.sporewood': 'The fibrous stem of a parasol fungus. Makes 4 Halcyon Planks; burns like wood.',
    'tooltip.starhaven.halcyon_planks': 'Light boards from sporewood or pressed spirecane. Work like any planks (sticks, chests, tools).',
    'tooltip.starhaven.parasol_cap': 'The cap of a giant parasol fungus; its gills glow faintly.',
    'tooltip.starhaven.glowfrond': 'Glowing undergrowth of Viridia. Gives light; crafts into cyan dye.',
    'tooltip.starhaven.sporebell': 'Sheds clouds of harmless but allergenic spores. Crafts into magenta dye.',
    'tooltip.starhaven.spirecane': 'Halcyon\'s fast wood: grows a joint every few minutes up to six high on Viridia soil, dirt or a Hydroponic Tray (needs breathable air). Cut above the bottom joint and it regrows. 3 → 2 Halcyon Planks.',
    'tooltip.starhaven.sunpod_seeds': 'Plant on farmland, a Hydroponic Tray or Viridia soil; grows wherever the air is breathable (a habitat greenhouse anywhere).',
    'tooltip.starhaven.sunpod': 'A sweet golden pod: filling food (6 hunger).',
    'tooltip.starhaven.threadleaf_seeds': 'Plant on farmland, a Hydroponic Tray or Viridia soil; grows wherever the air is breathable. Harvest for fibre.',
    'tooltip.starhaven.threadleaf_fibre': 'Strong plant fibre. 4 → White Wool, 1 → 2 String; Fabricator: Habitat Insulation without gold.',
    'tooltip.starhaven.neridia_sand': 'Pale lilac shore sand. Smelts into glass.',
    'tooltip.starhaven.abyssal_nodules': 'Cobalt-manganese nodules on Neridia\'s deep floor and trenches. Needs an iron pickaxe.',
    'tooltip.starhaven.abyssal_nodule': 'Cobalt-manganese from the deep sea. Fabricator: Tidal Generator, Energy Cells.',
    'tooltip.starhaven.methane_seep': 'Fizzing methane hydrate on Neridia\'s shores. A Methane Harvester within 3 blocks makes rocket fuel from it. Breaking it lets the gas escape (no drop).',
    'tooltip.starhaven.glowcoral': 'Bioluminescent coral of Neridia\'s reefs. A light that works under water.',
    'tooltip.starhaven.lantern_kelp': 'Glowing sea plant; grows under water. Crafts into lime dye.',
    'tooltip.starhaven.tidefan': 'A violet sea fan; grows under water. Crafts into purple dye.',
    'tooltip.starhaven.brinebloom': 'A salt-loving beach flower. Crafts into red dye.',
    'tooltip.starhaven.aether_crystal_ore': 'Light-focusing crystal in Aetheris\' skystone (often at the islands\' undersides). Needs an iron pickaxe.',
    'tooltip.starhaven.aether_crystal': 'Focuses light and stores charge. Fabricator: Advanced Solar Panels (3 for 2 crystals), Energy Cells.',
    'tooltip.starhaven.skybell': 'A glowing gas bladder hanging under Aetheris\' islands. Light; light blue dye.',
    'tooltip.starhaven.driftvine': 'Hangs from the underside of a block. Crafts into blue dye.',
    'tooltip.starhaven.windreed': 'A silver reed combed flat by the wind. Crafts into white dye.',
    'tooltip.starhaven.rhenium_ore': 'Rhenium, the rare heavy metal of the Halcyon system, deep in Vulkar\'s basalt. Needs an iron pickaxe.',
    'tooltip.starhaven.raw_rhenium': 'Smelt into a Rhenium Ingot.',
    'tooltip.starhaven.rhenium_ingot': 'A heat-proof superalloy metal. Fabricator: Thermal Shielding without gold, two Rocket Engines at a time.',
    'tooltip.starhaven.emberbloom': 'Glows by the lava. Crafts into orange dye.',
    'tooltip.starhaven.cinderbrush': 'A charred-looking shrub that sheds ash. Crafts into black dye.',
    'tooltip.starhaven.ashcap': 'A grey fungus of the ash wastes. Crafts into gray dye.',
    'tooltip.starhaven.ember_moss': 'Faintly glowing moss that grows near lava.',
    'tooltip.starhaven.survey_probe_log': 'From an uncrewed Earth survey probe\'s sample cache. Research: Halcyon Survey.',
}


def lang():
    path = os.path.join(ASSETS, 'lang/en_us.json')
    with open(path) as f:
        data = json.load(f)
    data.update(LANG)
    with open(path, 'w') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')
    return len(LANG)


def main():
    worlds()
    blocks()
    caches()
    recipes()
    n = lang()
    print(f'Halcyon: 5 dimensions, 11 biomes, {len(NOISES)} noises, {len(CACHES)} cache tables, {n} text entries')


if __name__ == '__main__':
    main()
