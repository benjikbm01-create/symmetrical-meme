#!/usr/bin/env python3
"""Writes the Stage 6G datapack: the Nyx system. Nyx orbit and three worlds (Noctis, Glacius, Umbra) with their
dimension types, noises, noise settings (terrain from the Java density function starhaven:nyx_terrain in
com.starhaven.nyx.NyxTerrain), surface rules, biomes, ores and features; block tags, block loot tables and the station
cache loot tables. All English text is in generate_stage6_nyx_data.py.

Run: python3 tools/data/generate_stage6_nyx_worlds.py      (idempotent; only writes Nyx files and adds Nyx tag values)

Feature order: all Nyx biomes list their features in ONE global order (FEATURE_ORDER): the worlds' everyday ores, then
the world's growth feature, then Umbra's gravity wells, then the station. Every id is used by one world only except
nyx_site (always last), so the biome source never sees a feature-order cycle (NyxGameTests.nyxFeatureOrder checks all
Starhaven biomes together, like HalcyonGameTests).

Music: no new audio (Stage 6 rule); each biome borrows an existing Starhaven music pool (MUSIC below).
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

NOCTIS_SEA = 46          # NyxTerrain.NOCTIS_SEA
NOCTIS_TIME = 13300      # Noctis' fixed time of day: eternal dusk


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# ------------------------------------------------------------------ surface-rule helpers (as generate_stage5_worlds)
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
SURFACE = {'type': 'minecraft:above_preliminary_surface'}
BEDROCK = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
               block('minecraft:bedrock'))


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': R + name, 'xz_scale': xz, 'y_scale': y}


def cave_noise(name):
    """A 3D cave noise, interpolated by the noise chunk (cell corners only: cheap)."""
    return {'type': 'minecraft:interpolated', 'argument': noise(name, 1.0, 0.75)}


NOISES = {
    'noctis_a': (-9, [1.0, 1.0, 0.5]), 'noctis_b': (-8, [1.0, 0.5]), 'noctis_c': (-8, [1.0, 0.4]),
    'noctis_detail': (-5, [1.0, 0.5, 0.25]), 'noctis_veg': (-7, [1.0, 0.5]),
    'noctis_cave_a': (-6, [1.0, 0.5]), 'noctis_cave_b': (-6, [1.0, 0.5]),
    'glacius_a': (-9, [1.0, 1.0, 0.5]), 'glacius_b': (-9, [1.0, 0.5]), 'glacius_c': (-8, [1.0, 0.5]),
    'glacius_detail': (-5, [1.0, 0.5, 0.25]), 'glacius_patch': (-5, [1.0, 0.5]),
    'glacius_cave_a': (-6, [1.0, 0.5]), 'glacius_cave_b': (-6, [1.0, 0.5]),
    'umbra_a': (-9, [1.0, 1.0, 0.5]), 'umbra_b': (-8, [1.0, 0.5]), 'umbra_c': (-8, [1.0, 0.4]),
    'umbra_detail': (-5, [1.0, 0.5, 0.25]), 'umbra_veg': (-7, [1.0, 0.5]),
}


def terrain(shape, caves=True):
    return {'type': 'starhaven:nyx_terrain', 'shape': shape, 'a': noise(f'{shape}_a'), 'b': noise(f'{shape}_b'),
            'c': noise(f'{shape}_c'), 'detail': noise(f'{shape}_detail'),
            'cave_a': cave_noise(f'{shape}_cave_a') if caves else 0.0,
            'cave_b': cave_noise(f'{shape}_cave_b') if caves else 0.0}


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


def dim_type(name, ambient=0.0, ultrawarm=False, fixed_time=None):
    extra = {'fixed_time': fixed_time} if fixed_time is not None else {}
    return {**extra, 'ultrawarm': ultrawarm, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False,
            'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
            'ambient_light': ambient, 'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld',
            'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
            'effects': R + name}


WORLDS = ('noctis', 'glacius', 'umbra')

# One global order for every Nyx biome (see the module docstring).
FEATURE_ORDER = {
    6: [i for w in WORLDS for i in vanilla_ores.feature_ids(w)],
    9: ['noctis_growth', 'glacius_growth', 'umbra_growth', 'umbra_gravity_well'],
    10: ['nyx_site'],
}

# Borrowed music pools (no new music in Stage 6 workstreams).
MUSIC = {'noctis': 'music.europa', 'glacius': 'music.enceladus', 'umbra': 'music.titan', 'nyx_orbit': 'music.orbit'}
AMBIENT = {'noctis': 'ambient.viridia', 'glacius': 'ambient.titan_wind'}


def biome(world, features, temp=0.5, water=0x3F76E4, water_fog=0x050533, downfall=0.0):
    feats = [[] for _ in range(11)]
    for step, order in FEATURE_ORDER.items():
        feats[step] = [R + f for f in order if f in features]
    unknown = set(features) - {f for o in FEATURE_ORDER.values() for f in o}
    assert not unknown, unknown
    effects = {'sky_color': 0, 'fog_color': 0, 'water_color': water, 'water_fog_color': water_fog,
               'music': {'sound': R + MUSIC[world], 'min_delay': 300, 'max_delay': 1200, 'replace_current_music': True}}
    if world in AMBIENT:
        effects['ambient_sound'] = R + AMBIENT[world]
    # wildlife is added by Fabric biome modification (CreatureSpawning), not listed here
    return {'has_precipitation': False, 'temperature': temp, 'downfall': downfall, 'effects': effects,
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': feats}


def params(continents=(-2.0, 2.0), humidity=(-2.0, 2.0)):
    full = [-2.0, 2.0]
    return {'temperature': full, 'humidity': list(humidity), 'continentalness': list(continents), 'erosion': full,
            'weirdness': full, 'depth': full, 'offset': 0.0}


def simple_feature(name):
    write(f'worldgen/configured_feature/{name}.json', {'type': R + name, 'config': {}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': R + name, 'placement': []})


def dimension(name, settings_name, biome_source):
    write(f'dimension/{name}.json', {'type': R + name, 'generator': {
        'type': 'minecraft:noise', 'settings': settings_name, 'biome_source': biome_source}})


def worlds():
    for n, (octave, amps) in NOISES.items():
        write(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

    # ---------------------------------------------------------------- Noctis
    noctis_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(NOCTIS_SEA - 1)), block(R + 'noctis_soil')),      # the lake beds
            cond(STEEP, block(R + 'noctis_stone')),
            block(R + 'noctis_moss'))),
        cond(depth(3), cond(not_(STEEP), block(R + 'noctis_soil'))),
    )
    write('worldgen/noise_settings/noctis.json', settings(terrain('noctis'), R + 'noctis_stone', noctis_rule,
                                                          sea_level=NOCTIS_SEA, fluid='minecraft:water',
                                                          continents=noise('noctis_c'), vegetation=noise('noctis_veg')))
    simple_feature('noctis_growth')
    vanilla_ores.write_features('noctis', write)
    nf = ['noctis_growth', 'nyx_site'] + vanilla_ores.feature_ids('noctis')
    lake = dict(water=0x2FD6C0, water_fog=0x06302E)
    write('worldgen/biome/noctis_gloomwood.json', biome('noctis', nf, temp=0.5, downfall=0.6, **lake))
    write('worldgen/biome/noctis_lumen_valley.json', biome('noctis', nf, temp=0.5, downfall=0.7, **lake))
    write('worldgen/biome/noctis_fungal_reach.json', biome('noctis', nf, temp=0.45, downfall=0.6, **lake))
    # Noctis is tidally locked: its habitable band lies on the terminator in an eternal late dusk (fixed time 13300:
    # the sun just below the horizon, a lingering glow, night-dark light levels), so its life makes the light.
    write('dimension_type/noctis.json', dim_type('noctis', ambient=0.06, fixed_time=NOCTIS_TIME))
    v = 0.09
    dimension('noctis', R + 'noctis', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'noctis_lumen_valley', 'parameters': params(continents=(-v, v))},
        {'biome': R + 'noctis_gloomwood', 'parameters': params(continents=(-2.0, -v), humidity=(-2.0, 0.25))},
        {'biome': R + 'noctis_gloomwood', 'parameters': params(continents=(v, 2.0), humidity=(-2.0, 0.25))},
        {'biome': R + 'noctis_fungal_reach', 'parameters': params(continents=(-2.0, -v), humidity=(0.25, 2.0))},
        {'biome': R + 'noctis_fungal_reach', 'parameters': params(continents=(v, 2.0), humidity=(0.25, 2.0))}]})

    # ---------------------------------------------------------------- Glacius
    glacius_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(biome_is('glacius_geothermal_vale'), cond(noise_at('glacius_patch', 0.2), block(R + 'geothermal_rock'))),
            cond(SURFACE, seq(
                cond(STEEP, block(R + 'glacial_ice')),
                cond(y_above(150), block(R + 'glacial_ice')),
                cond(noise_at('glacius_patch', 0.55), block(R + 'glacial_ice')),
                block(R + 'rime_snow'))))),
        cond(depth(16), cond(y_above(30), block(R + 'glacial_ice'))),
        cond(y_above(30), block(R + 'deep_ice')),
    )
    write('worldgen/noise_settings/glacius.json', settings(terrain('glacius'), R + 'glacius_rock', glacius_rule,
                                                           continents=noise('glacius_b'), vegetation=noise('glacius_a')))
    simple_feature('glacius_growth')
    vanilla_ores.write_features('glacius', write)
    gf = ['glacius_growth', 'nyx_site'] + vanilla_ores.feature_ids('glacius')
    ice = dict(water=0x8FC8E8, water_fog=0x1A3A55)
    write('worldgen/biome/glacius_frozen_plains.json', biome('glacius', gf, temp=-0.7, **ice))
    write('worldgen/biome/glacius_ice_peaks.json', biome('glacius', gf, temp=-1.0, **ice))
    write('worldgen/biome/glacius_geothermal_vale.json', biome('glacius', gf, temp=-0.2, **ice))
    write('dimension_type/glacius.json', dim_type('glacius', ambient=0.02))
    dimension('glacius', R + 'glacius', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'glacius_ice_peaks', 'parameters': params(continents=(0.35, 2.0))},
        {'biome': R + 'glacius_geothermal_vale', 'parameters': params(continents=(-2.0, 0.35), humidity=(-2.0, -0.27))},
        {'biome': R + 'glacius_frozen_plains', 'parameters': params(continents=(-2.0, 0.35), humidity=(-0.27, 2.0))}]})

    # ---------------------------------------------------------------- Umbra
    umbra_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(STEEP, block(R + 'umbra_stone')),
            cond(biome_is('umbra_rift_valleys'), cond(not_(y_above(40)), cond(noise_at('umbra_veg', 0.2), block(R + 'umbra_stone')))),
            block(R + 'umbra_regolith'))),
        cond(depth(2), cond(not_(STEEP), block(R + 'umbra_regolith'))),
    )
    write('worldgen/noise_settings/umbra.json', settings(terrain('umbra', caves=False), R + 'umbra_stone', umbra_rule,
                                                         continents=noise('umbra_c'), vegetation=noise('umbra_veg')))
    simple_feature('umbra_growth')
    simple_feature('umbra_gravity_well')
    vanilla_ores.write_features('umbra', write)
    uf = ['umbra_growth', 'umbra_gravity_well', 'nyx_site'] + vanilla_ores.feature_ids('umbra')
    write('worldgen/biome/umbra_shadow_plains.json', biome('umbra', uf, temp=0.2))
    write('worldgen/biome/umbra_rift_valleys.json', biome('umbra', uf, temp=0.2))
    write('worldgen/biome/umbra_drift_fields.json', biome('umbra', uf, temp=0.2))
    write('dimension_type/umbra.json', dim_type('umbra', ambient=0.03))
    r = 0.088
    dimension('umbra', R + 'umbra', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'umbra_rift_valleys', 'parameters': params(continents=(-r, r))},
        {'biome': R + 'umbra_shadow_plains', 'parameters': params(continents=(-2.0, -r), humidity=(-2.0, 0.3))},
        {'biome': R + 'umbra_shadow_plains', 'parameters': params(continents=(r, 2.0), humidity=(-2.0, 0.3))},
        {'biome': R + 'umbra_drift_fields', 'parameters': params(continents=(-2.0, -r), humidity=(0.3, 2.0))},
        {'biome': R + 'umbra_drift_fields', 'parameters': params(continents=(r, 2.0), humidity=(0.3, 2.0))}]})

    # ---------------------------------------------------------------- Nyx orbit (empty space, like halcyon_orbit)
    simple_feature('nyx_site')
    write('worldgen/biome/nyx_orbit.json', biome('nyx_orbit', ['nyx_site'], temp=0.5))
    dimension('nyx_orbit', R + 'orbit_void', {'type': 'minecraft:fixed', 'biome': R + 'nyx_orbit'})
    write('dimension_type/nyx_orbit.json', dim_type('nyx_orbit'))


# ================================================================== blocks: tags and loot
SELF_DROP = ['noctis_moss', 'noctis_soil', 'noctis_stone', 'gloomwood_log', 'gloomwood_planks', 'lumicap_stem',
             'duskfern', 'shadebloom', 'glimmershroom', 'veilgrass', 'lantern_pod', 'starwort', 'lumicap_lantern',
             'rime_snow', 'glacial_ice', 'deep_ice', 'glacius_rock', 'geothermal_rock', 'frostbloom', 'rime_lichen', 'thermal_moss',
             'umbra_regolith', 'umbra_stone', 'gravity_well_core', 'voidbloom', 'umbral_thistle', 'drift_moss',
             'deep_cryo_plant', 'gravimetric_generator']
# canopy: drops itself only with shears or silk touch (see canopy_drop)
SILK_ONLY = []
# block -> (item, min, max) with silk touch for the block, fortune bonus (ore-style)
ORE_STYLE = {'rime_crystal': ('cryo_crystal', 1, 2), 'graviton_crystal': ('graviton_shard', 1, 2), 'lumicap': ('lumicap_gel', 1, 3)}
PICKAXE = ['noctis_stone', 'glacial_ice', 'deep_ice', 'glacius_rock', 'rime_crystal', 'geothermal_rock', 'umbra_stone',
           'graviton_crystal', 'gravity_well_core', 'deep_cryo_plant', 'gravimetric_generator', 'lumicap_lantern']
SHOVEL = ['noctis_moss', 'noctis_soil', 'rime_snow', 'umbra_regolith']
AXE = ['gloomwood_log', 'gloomwood_planks', 'lumicap', 'lumicap_stem']
HOE = ['gloomwood_canopy', 'lumicap']
NEEDS_IRON = ['rime_crystal', 'graviton_crystal', 'gravity_well_core']
NEEDS_STONE = []
PLANTABLE = ['noctis_moss', 'noctis_soil', 'rime_snow', 'glacial_ice', 'deep_ice', 'glacius_rock', 'geothermal_rock', 'umbra_regolith', 'umbra_stone']
POWER = ['deep_cryo_plant', 'gravimetric_generator']

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
SHEARS = {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}


def self_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def silk_only(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [SILK]}]}


def ore_drop(block, item, lo, hi):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + block, 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': R + item, 'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]}


def canopy_drop():
    """Gloomwood canopy: the block with shears or silk touch, otherwise now and then a stick."""
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': R + 'gloomwood_canopy',
             'conditions': [{'condition': 'minecraft:any_of', 'terms': [SHEARS, SILK]}]},
            {'type': 'minecraft:item', 'name': 'minecraft:stick',
             'conditions': [{'condition': 'minecraft:random_chance', 'chance': 0.15}]}]}]}]}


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
    for b in SELF_DROP:
        write(f'loot_table/blocks/{b}.json', self_drop(b))
    for b in SILK_ONLY:
        write(f'loot_table/blocks/{b}.json', silk_only(b))
    for b, (item, lo, hi) in ORE_STYLE.items():
        write(f'loot_table/blocks/{b}.json', ore_drop(b, item, lo, hi))
    write('loot_table/blocks/gloomwood_canopy.json', canopy_drop())
    add_tag('tags/block/power_conductors.json', [R + b for b in POWER], DATA)
    add_tag('tags/block/nyx_plantable.json', [R + b for b in PLANTABLE] + ['#minecraft:dirt'], DATA)
    add_tag('tags/block/mineable/pickaxe.json', [R + b for b in PICKAXE])
    add_tag('tags/block/mineable/shovel.json', [R + b for b in SHOVEL])
    add_tag('tags/block/mineable/axe.json', [R + b for b in AXE])
    add_tag('tags/block/mineable/hoe.json', [R + b for b in HOE])
    add_tag('tags/block/needs_iron_tool.json', [R + b for b in NEEDS_IRON])
    add_tag('tags/block/needs_stone_tool.json', [R + b for b in NEEDS_STONE])
    add_tag('tags/block/planks.json', [R + 'gloomwood_planks'])
    add_tag('tags/item/planks.json', [R + 'gloomwood_planks'])
    for t in ('logs', 'logs_that_burn'):
        add_tag(f'tags/block/{t}.json', [R + 'gloomwood_log'])
        add_tag(f'tags/item/{t}.json', [R + 'gloomwood_log'])
    add_tag('tags/block/ice.json', [R + 'glacial_ice', R + 'deep_ice'])
    add_tag('tags/block/snow.json', [R + 'rime_snow'])
    add_tag('tags/block/crystal_sound_blocks.json', [R + 'rime_crystal', R + 'graviton_crystal'])


# ================================================================== station caches
def entry(item, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


SAMPLES = {'noctis': 'noctis_specimen', 'glacius': 'ice_core_sample', 'umbra': 'gravimetric_log'}
CACHES = {   # world -> supplies useful there (the research sample is always in the first pool)
    'noctis': [entry(R + 'lumicap_gel', 10, 2, 5), entry(R + 'photophore_extract', 6, 1, 2), entry(R + 'suit_helmet_lamp', 2),
               entry(R + 'oxygen_candle', 6), entry(R + 'circuit_board', 6, 1, 2), entry(R + 'battery', 4)],
    'glacius': [entry(R + 'cryo_crystal', 10, 2, 4), entry(R + 'suit_thermal_lining', 3), entry(R + 'oxygen_candle', 8),
                entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'superconductor', 3), entry(R + 'circuit_board', 5, 1, 2)],
    'umbra': [entry(R + 'graviton_shard', 8, 1, 3), entry(R + 'oxygen_candle', 8), entry(R + 'energy_cell', 3),
              entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'jetpack', 1), entry(R + 'circuit_board', 5, 1, 2)],
    'orbit': [entry(R + 'circuit_board', 8, 1, 3), entry(R + 'structural_panel', 8, 2, 4), entry(R + 'oxygen_candle', 6),
              entry(R + 'energy_cell', 3), entry(R + 'lumicap_gel', 4, 1, 3), entry(R + 'cryo_crystal', 4, 1, 2)],
}


def caches():
    for world, supplies in CACHES.items():
        first = ([entry(R + SAMPLES[world], 1)] if world in SAMPLES
                 else [entry(R + s, 1) for s in SAMPLES.values()])
        write(f'loot_table/chests/nyx_site_{world}.json', {'type': 'minecraft:chest', 'pools': [
            {'rolls': 1, 'bonus_rolls': 0, 'entries': first},
            {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 5}, 'bonus_rolls': 0, 'entries': supplies}]})


# ================================================================== recipes (vanilla crafting)
def shapeless(name, ingredients, result, count=1, category='misc'):
    write(f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': category,
                                  'ingredients': [{'item': i} for i in ingredients],
                                  'result': {'id': result, 'count': count}})


def shaped(name, pattern, key, result, count=1, category='building'):
    write(f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
                                  'key': {k: {'item': v} for k, v in key.items()}, 'result': {'id': result, 'count': count}})


DYES = {'duskfern': 'cyan', 'shadebloom': 'magenta', 'glimmershroom': 'light_blue', 'frostbloom': 'white',
        'voidbloom': 'purple', 'umbral_thistle': 'gray'}


def recipes():
    shapeless('gloomwood_planks_from_log', [R + 'gloomwood_log'], R + 'gloomwood_planks', 4, 'building')
    shapeless('photophore_extract', [R + 'glimmershroom', R + 'glimmershroom', R + 'shadebloom', 'minecraft:glass_bottle'],
              R + 'photophore_extract')
    shaped('lumicap_lantern', [' g ', 'gGg', ' g '], {'g': R + 'lumicap_gel', 'G': 'minecraft:glass'}, R + 'lumicap_lantern', 2)
    for plant, dye in DYES.items():
        shapeless(f'{dye}_dye_from_{plant}', [R + plant], f'minecraft:{dye}_dye')


def main():
    worlds()
    blocks()
    caches()
    recipes()
    print(f'Nyx: 4 dimensions, 10 biomes, {len(NOISES)} noises, {len(CACHES)} cache tables')


if __name__ == '__main__':
    main()
