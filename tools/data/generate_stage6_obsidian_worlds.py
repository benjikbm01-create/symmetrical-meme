#!/usr/bin/env python3
"""Writes the Stage 6F datapack: the Obsidian system. Obsidian orbit and three worlds (Ferrus, Tempest, Infernum) with
their dimension types, noises, noise settings (column height from the Java density function obsidian_height in
com.starhaven.obsidian.ObsidianTerrain, deep caverns from JSON density combinators), surface rules, biomes, ores and
features; block tags, block loot tables, the salvage sites' cache and recorder loot tables, smelting recipes.

Run: python3 tools/data/generate_stage6_obsidian_worlds.py      (idempotent)
Text (names, tooltips, PDA, hints, advancements) is written by generate_stage6_obsidian_data.py.

Feature order: every Obsidian biome lists its features in ONE global order (FEATURE_ORDER): the worlds' own ores, then
the everyday-resource ores of vanilla_ores.py, then the world's growth feature, then the salvage site (always last).
Each ore and growth id belongs to one world only.

Music: no new music in Stage 6F; each biome borrows an existing track (MUSIC).
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

import vanilla_ores

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
R = 'starhaven:'
WORLDS = ('ferrus', 'tempest', 'infernum')


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# ------------------------------------------------------------------ surface-rule helpers
def block(name):
    return {'type': 'minecraft:block', 'result_state': {'Name': name}}


def cond(test, then):
    return {'type': 'minecraft:condition', 'if_true': test, 'then_run': then}


def seq(*rules):
    return {'type': 'minecraft:sequence', 'sequence': list(rules)}


def depth(offset):
    return {'type': 'minecraft:stone_depth', 'offset': offset, 'surface_type': 'floor', 'add_surface_depth': False,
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
SURFACE = {'type': 'minecraft:above_preliminary_surface'}
BEDROCK = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
               block('minecraft:bedrock'))


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': R + name, 'xz_scale': xz, 'y_scale': y}


NOISES = {
    'ferrus_a': (-9, [1.0, 1.0, 0.5]), 'ferrus_b': (-9, [1.0, 0.5]), 'ferrus_c': (-8, [1.0, 0.4]),
    'ferrus_detail': (-5, [1.0, 0.5, 0.25]), 'ferrus_patch': (-5, [1.0, 0.5]), 'ferrus_cave': (-7, [1.0, 0.5, 0.25]),
    'tempest_a': (-9, [1.0, 1.0, 0.5]), 'tempest_b': (-9, [1.0, 0.4]), 'tempest_c': (-9, [1.0, 0.3]),
    'tempest_detail': (-5, [1.0, 0.5, 0.25]), 'tempest_patch': (-5, [1.0, 0.5]),
    'infernum_a': (-9, [1.0, 1.0, 0.5]), 'infernum_b': (-9, [1.0, 0.5]), 'infernum_c': (-8, [1.0, 0.4]),
    'infernum_detail': (-5, [1.0, 0.5, 0.25]), 'infernum_patch': (-5, [1.0, 0.5]), 'infernum_cave': (-7, [1.0, 0.5, 0.25]),
}


def height(shape):
    return {'type': 'minecraft:cache_2d', 'argument': {
        'type': 'starhaven:obsidian_height', 'shape': shape, 'a': noise(shape + '_a'), 'b': noise(shape + '_b'),
        'c': noise(shape + '_c'), 'detail': noise(shape + '_detail')}}


def solid(h):
    return {'type': 'starhaven:mars_solid', 'height': h}


def grad(y0, y1, v0, v1):
    return {'type': 'minecraft:y_clamped_gradient', 'from_y': y0, 'to_y': y1, 'from_value': v0, 'to_value': v1}


def add(a, b):
    return {'type': 'minecraft:add', 'argument1': a, 'argument2': b}


def caverns(name, top0, top1, threshold=0.42):
    """Big caverns where the 3D noise exceeds the threshold, closed above top1 and near the bottom (interpolated)."""
    raw = add(threshold * 6, {'type': 'minecraft:mul', 'argument1': -6.0, 'argument2': noise(name, 1.0, 1.6)})
    bounded = add(add(raw, grad(top0, top1, 0.0, 9.0)), grad(-62, -52, 9.0, 0.0))
    return {'type': 'minecraft:interpolated', 'argument': bounded}


def router(final, initial, continents=0.0, vegetation=0.0, erosion=0.0):
    return {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0, 'temperature': 0.0,
        'vegetation': vegetation, 'continents': continents, 'erosion': erosion, 'depth': 0.0, 'ridges': 0.0,
        'initial_density_without_jaggedness': initial, 'final_density': final,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0}


def settings(final, initial, default_block, surface_rule, sea_level=-64, fluid='minecraft:air', **params):
    return {
        'sea_level': sea_level, 'disable_mob_generation': True, 'aquifers_enabled': False, 'ore_veins_enabled': False,
        'legacy_random_source': False, 'default_block': {'Name': default_block}, 'default_fluid': {'Name': fluid},
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(final, initial, **params), 'spawn_target': [], 'surface_rule': surface_rule}


def dim_type(name, ambient=0.0, ultrawarm=False):
    return {'ultrawarm': ultrawarm, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False,
            'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
            'ambient_light': ambient, 'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld',
            'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
            'effects': R + name}


FEATURE_ORDER = {
    6: ['ferrite_vein', 'infernite_vein'] + [i for w in WORLDS for i in vanilla_ores.feature_ids(w)],
    9: ['ferrus_growth', 'tempest_growth', 'infernum_growth'],
    10: ['obsidian_salvage_site'],
}

MUSIC = {'ferrus': 'music.mars', 'tempest': 'music.mars_storm', 'infernum': 'music.vulkar', 'obsidian_orbit': 'music.orbit'}
AMBIENT = {'ferrus': 'ambient.mars_wind', 'tempest': 'storm.wind'}


def biome(world, features, temp=0.8, water=0x3F76E4, water_fog=0x050533):
    feats = [[] for _ in range(11)]
    for step, order in FEATURE_ORDER.items():
        feats[step] = [R + f for f in order if f in features]
    unknown = set(features) - {f for o in FEATURE_ORDER.values() for f in o}
    assert not unknown, unknown
    effects = {'sky_color': 0, 'fog_color': 0, 'water_color': water, 'water_fog_color': water_fog,
               'music': {'sound': R + MUSIC[world], 'min_delay': 300, 'max_delay': 1200, 'replace_current_music': True}}
    if world in AMBIENT:
        effects['ambient_sound'] = R + AMBIENT[world]
    # spawners: added by the shared creature code (Fabric biome modification), see ObsidianSpecies
    return {'has_precipitation': False, 'temperature': temp, 'downfall': 0.0, 'effects': effects,
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': feats}


def params(continents=(-2.0, 2.0), humidity=(-2.0, 2.0), erosion=(-2.0, 2.0)):
    full = [-2.0, 2.0]
    return {'temperature': full, 'humidity': list(humidity), 'continentalness': list(continents), 'erosion': list(erosion),
            'weirdness': full, 'depth': full, 'offset': 0.0}


def ore(name, size, targets, count, lo, hi):
    write(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {
        'size': size, 'discard_chance_on_air_exposure': 0.0,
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
    simple_feature('obsidian_salvage_site')

    # ---------------------------------------------------------------- Ferrus
    ferrus_rule = seq(
        BEDROCK,
        cond(SURFACE, seq(
            cond(depth(0), seq(
                cond(biome_is('ferrus_iron_mountains'), seq(
                    cond(noise_at('ferrus_patch', 0.55), block(R + 'rust_sand')),
                    block(R + 'ironstone'))),
                cond(STEEP, block(R + 'ironstone')),
                cond(biome_is('ferrus_rust_dunes'), block(R + 'rust_sand')),
                cond(noise_at('ferrus_patch', 0.35), block(R + 'rust_sand')),
                block(R + 'ferrus_rock'))),
            cond(depth(3), seq(
                cond(biome_is('ferrus_rust_dunes'), cond(not_(STEEP), block(R + 'rust_sand'))),
                cond(biome_is('ferrus_iron_mountains'), block(R + 'ironstone')))))),
    )
    h = height('ferrus')
    final = {'type': 'minecraft:min', 'argument1': solid(h), 'argument2': caverns('ferrus_cave', 34, 66, 0.34)}
    write('worldgen/noise_settings/ferrus.json', settings(final, solid(h), R + 'ferrus_rock', ferrus_rule,
                                                          continents=noise('ferrus_b'), vegetation=noise('ferrus_c')))
    ore('ferrite_vein', 6, [(R + 'ferrus_rock', R + 'ferrite_ore')], 9, -60, 40)
    simple_feature('ferrus_growth')
    vanilla_ores.write_features('ferrus', write)
    ff = ['ferrite_vein', 'ferrus_growth', 'obsidian_salvage_site'] + vanilla_ores.feature_ids('ferrus')
    write('worldgen/biome/ferrus_rust_dunes.json', biome('ferrus', ff, temp=0.3))
    write('worldgen/biome/ferrus_iron_mountains.json', biome('ferrus', ff, temp=0.1))
    write('worldgen/biome/ferrus_dark_plains.json', biome('ferrus', ff, temp=0.2))
    dimension('ferrus', R + 'ferrus', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'ferrus_iron_mountains', 'parameters': params(continents=(0.28, 2.0))},
        {'biome': R + 'ferrus_rust_dunes', 'parameters': params(continents=(-2.0, 0.28), humidity=(0.12, 2.0))},
        {'biome': R + 'ferrus_dark_plains', 'parameters': params(continents=(-2.0, 0.28), humidity=(-2.0, 0.12))}]})
    write('dimension_type/ferrus.json', dim_type('ferrus'))

    # ---------------------------------------------------------------- Tempest
    tempest_rule = seq(
        BEDROCK,
        cond(SURFACE, seq(
            cond(depth(0), seq(
                cond(STEEP, block(R + 'tempest_stone')),
                cond(biome_is('tempest_highlands'), cond(noise_at('tempest_patch', 0.4), block(R + 'tempest_stone'))),
                block(R + 'tempest_turf'))),
            cond(depth(2), cond(not_(STEEP), block(R + 'tempest_turf'))))),
    )
    h = height('tempest')
    write('worldgen/noise_settings/tempest.json', settings(solid(h), solid(h), R + 'tempest_stone', tempest_rule,
                                                           continents=noise('tempest_b'), erosion=noise('tempest_c')))
    simple_feature('tempest_growth')
    vanilla_ores.write_features('tempest', write)
    tf = ['tempest_growth', 'obsidian_salvage_site'] + vanilla_ores.feature_ids('tempest')
    write('worldgen/biome/tempest_storm_plains.json', biome('tempest', tf, temp=0.6))
    write('worldgen/biome/tempest_highlands.json', biome('tempest', tf, temp=0.4))
    write('worldgen/biome/tempest_valleys.json', biome('tempest', tf, temp=0.7))
    valley = (-0.06, 0.06)
    dimension('tempest', R + 'tempest', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'tempest_valleys', 'parameters': params(erosion=valley)},
        {'biome': R + 'tempest_highlands', 'parameters': params(continents=(0.3, 2.0), erosion=(-2.0, -0.06))},
        {'biome': R + 'tempest_highlands', 'parameters': params(continents=(0.3, 2.0), erosion=(0.06, 2.0))},
        {'biome': R + 'tempest_storm_plains', 'parameters': params(continents=(-2.0, 0.3), erosion=(-2.0, -0.06))},
        {'biome': R + 'tempest_storm_plains', 'parameters': params(continents=(-2.0, 0.3), erosion=(0.06, 2.0))}]})
    write('dimension_type/tempest.json', dim_type('tempest', ambient=0.02))

    # ---------------------------------------------------------------- Infernum
    infernum_rule = seq(
        BEDROCK,
        cond(SURFACE, seq(
            cond(depth(0), seq(
                cond(STEEP, block(R + 'infernum_basalt')),
                cond(biome_is('infernum_ash_basins'), block(R + 'pyroclast')),
                cond(biome_is('infernum_volcanic_peaks'), cond(y_above(150), cond(noise_at('infernum_patch', 0.2),
                                                                                    block(R + 'pyroclast')))),
                cond(noise_at('infernum_patch', 0.45), block(R + 'pyroclast')),
                block(R + 'infernum_basalt'))),
            cond(depth(3), cond(biome_is('infernum_ash_basins'), cond(not_(STEEP), block(R + 'pyroclast')))))),
    )
    h = height('infernum')
    final = {'type': 'minecraft:min', 'argument1': solid(h), 'argument2': caverns('infernum_cave', 14, 48, 0.4)}
    write('worldgen/noise_settings/infernum.json', settings(final, solid(h), R + 'infernum_basalt', infernum_rule,
                                                            sea_level=-24, fluid='minecraft:lava',
                                                            continents=noise('infernum_b'), vegetation=noise('infernum_a')))
    ore('infernite_vein', 4, [(R + 'infernum_basalt', R + 'infernite_ore')], 7, -60, 20)
    simple_feature('infernum_growth')
    vanilla_ores.write_features('infernum', write)
    inf = ['infernite_vein', 'infernum_growth', 'obsidian_salvage_site'] + vanilla_ores.feature_ids('infernum')
    write('worldgen/biome/infernum_volcanic_peaks.json', biome('infernum', inf, temp=2.0))
    write('worldgen/biome/infernum_fissure_fields.json', biome('infernum', inf, temp=2.0))
    write('worldgen/biome/infernum_ash_basins.json', biome('infernum', inf, temp=2.0))
    dimension('infernum', R + 'infernum', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'infernum_volcanic_peaks', 'parameters': params(continents=(0.32, 2.0))},
        {'biome': R + 'infernum_ash_basins', 'parameters': params(continents=(-2.0, 0.32), humidity=(-2.0, -0.2))},
        {'biome': R + 'infernum_fissure_fields', 'parameters': params(continents=(-2.0, 0.32), humidity=(-0.2, 2.0))}]})
    write('dimension_type/infernum.json', dim_type('infernum', ambient=0.05, ultrawarm=True))

    # ---------------------------------------------------------------- Obsidian orbit (empty space)
    write('worldgen/biome/obsidian_orbit.json', biome('obsidian_orbit', ['obsidian_salvage_site'], temp=0.8))
    dimension('obsidian_orbit', R + 'orbit_void', {'type': 'minecraft:fixed', 'biome': R + 'obsidian_orbit'})
    write('dimension_type/obsidian_orbit.json', dim_type('obsidian_orbit'))


# ================================================================== blocks: tags and loot
TERRAIN = ['rust_sand', 'ferrus_rock', 'ironstone', 'magnetite', 'ferrite_plating', 'tempest_turf', 'tempest_stone',
           'spire_rock', 'infernum_basalt', 'pyroclast']
PLANTS = ['metal_lichen', 'rustcap', 'wireweed', 'storm_grass', 'static_bloom', 'ion_reed', 'pyre_cap', 'glass_thorn',
          'thermal_bloom']
MACHINES = ['deep_drill', 'lightning_harvester', 'storm_capacitor', 'fissure_tap']
ORES = {'ferrite_ore': ('raw_ferrite', 1, 2), 'infernite_ore': ('raw_infernite', 1, 1), 'fulgurite': ('fulgurite_shard', 2, 4)}
PICKAXE = ['ferrus_rock', 'ironstone', 'magnetite', 'ferrite_plating', 'tempest_stone', 'spire_rock', 'infernum_basalt',
           'ferrite_ore', 'infernite_ore', 'fulgurite', 'ferrus_lode'] + MACHINES
SHOVEL = ['rust_sand', 'tempest_turf', 'pyroclast']
NEEDS_IRON = ['ferrite_ore', 'infernite_ore', 'ferrus_lode', 'ferrite_plating']
NEEDS_STONE = ['ironstone', 'magnetite', 'spire_rock']
PLANTABLE = ['rust_sand', 'ferrus_rock', 'ironstone', 'tempest_turf', 'tempest_stone', 'infernum_basalt', 'pyroclast',
             '#minecraft:dirt']

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}


def self_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def counted(item, lo, hi):
    return [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
            {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
            {'function': 'minecraft:explosion_decay'}]


def ore_drop(block, item, lo, hi):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + block, 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': R + item, 'functions': counted(item, lo, hi)}]}]}]}


def lode_drop():
    """A lode stays where it is: by hand it only gives its ore (never itself, even with silk touch)."""
    return {'type': 'minecraft:block', 'pools': [
        {'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': 'minecraft:raw_iron',
                                                     'functions': counted('raw_iron', 2, 4)}]},
        {'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.3}],
         'entries': [{'type': 'minecraft:item', 'name': R + 'raw_ferrite'}]}]}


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
    for b in TERRAIN + PLANTS + MACHINES:
        write(f'loot_table/blocks/{b}.json', self_drop(b))
    for b, (item, lo, hi) in ORES.items():
        write(f'loot_table/blocks/{b}.json', ore_drop(b, item, lo, hi))
    write('loot_table/blocks/ferrus_lode.json', lode_drop())
    write('loot_table/blocks/magma_fissure.json', {'type': 'minecraft:block', 'pools': []})
    add_tag('tags/block/power_conductors.json', [R + m for m in MACHINES], DATA)
    add_tag('tags/block/obsidian_plantable.json', [v if v.startswith('#') else R + v for v in PLANTABLE], DATA)
    add_tag('tags/block/mineable/pickaxe.json', [R + b for b in PICKAXE])
    add_tag('tags/block/mineable/shovel.json', [R + b for b in SHOVEL])
    add_tag('tags/block/mineable/hoe.json', [R + 'rustcap', R + 'pyre_cap', R + 'metal_lichen'])
    add_tag('tags/block/needs_iron_tool.json', [R + b for b in NEEDS_IRON])
    add_tag('tags/block/needs_stone_tool.json', [R + b for b in NEEDS_STONE])
    add_tag('tags/block/infiniburn_overworld.json', [R + 'magma_fissure'])


# ================================================================== salvage sites
def entry(item, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


CACHES = {   # world -> supplies of the wrecked survey (useful there)
    'ferrus': [entry('minecraft:raw_iron', 10, 4, 9), entry(R + 'raw_ferrite', 8, 1, 3), entry(R + 'titanium_ingot', 6, 2, 4),
               entry(R + 'oxygen_candle', 6), entry(R + 'circuit_board', 6, 1, 2), entry('minecraft:diamond', 2, 1, 2)],
    'tempest': [entry(R + 'fulgurite_shard', 10, 2, 5), entry('minecraft:copper_ingot', 8, 3, 8), entry(R + 'energy_cell', 3),
                entry(R + 'oxygen_candle', 6), entry(R + 'conductive_alloy', 5, 1, 2), entry('minecraft:lightning_rod', 5, 1, 2)],
    'infernum': [entry(R + 'raw_infernite', 8, 1, 3), entry(R + 'ceramic_composite', 8, 2, 4), entry(R + 'suit_thermal_lining', 2),
                 entry(R + 'oxygen_candle', 7), entry('minecraft:gold_ingot', 6, 2, 5), entry(R + 'circuit_board', 5, 1, 2)],
    'orbit': [entry(R + 'structural_panel', 8, 2, 4), entry('minecraft:raw_iron', 8, 4, 8), entry(R + 'circuit_board', 6, 1, 3),
              entry(R + 'oxygen_candle', 6), entry(R + 'energy_cell', 3), entry(R + 'raw_ferrite', 4, 1, 2)],
}
SAMPLES = {'ferrus': 'mining_rig_log', 'tempest': 'storm_station_log', 'infernum': 'thermal_probe_core',
           'orbit': 'mining_rig_log'}


def caches():
    for world, supplies in CACHES.items():
        write(f'loot_table/chests/obsidian_site_{world}.json', {'type': 'minecraft:chest', 'pools': [
            {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 5}, 'bonus_rolls': 0, 'entries': supplies}]})
        write(f'loot_table/chests/obsidian_recorder_{world}.json', {'type': 'minecraft:chest', 'pools': [
            {'rolls': 1, 'bonus_rolls': 0, 'entries': [entry(R + SAMPLES[world], 1)]},
            {'rolls': 1, 'bonus_rolls': 0, 'entries': [entry(R + 'circuit_board', 3, 1, 2), entry(R + 'oxygen_candle', 2)]}]})


# ================================================================== recipes
def cooking(name, kind, ingredient, result, xp, time):
    write(f'recipe/{name}.json', {'type': kind, 'category': 'misc', 'ingredient': {'item': ingredient},
                                  'result': {'id': result, 'count': 1}, 'experience': xp, 'cookingtime': time})


def recipes():
    for src in ('raw_ferrite', 'ferrite_ore'):
        cooking(f'ferrite_ingot_from_smelting_{src}', 'minecraft:smelting', R + src, R + 'ferrite_ingot', 1.0, 200)
        cooking(f'ferrite_ingot_from_blasting_{src}', 'minecraft:blasting', R + src, R + 'ferrite_ingot', 1.0, 100)
    for src in ('raw_infernite', 'infernite_ore'):
        cooking(f'infernite_ingot_from_smelting_{src}', 'minecraft:smelting', R + src, R + 'infernite_ingot', 1.2, 400)
        cooking(f'infernite_ingot_from_blasting_{src}', 'minecraft:blasting', R + src, R + 'infernite_ingot', 1.2, 200)
    cooking('glass_from_rust_sand', 'minecraft:smelting', R + 'rust_sand', 'minecraft:glass', 0.1, 200)
    write('recipe/fulgurite_from_shards.json', {'type': 'minecraft:crafting_shapeless', 'category': 'building',
                                                'ingredients': [{'item': R + 'fulgurite_shard'}] * 4,
                                                'result': {'id': R + 'fulgurite', 'count': 1}})


def main():
    worlds()
    blocks()
    caches()
    recipes()
    print(f'Obsidian: 4 dimensions, 10 biomes, {len(NOISES)} noises, {len(CACHES)} cache + recorder tables')


if __name__ == '__main__':
    main()
