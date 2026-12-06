#!/usr/bin/env python3
"""Writes the Stage 6E datapack: the Elysian system. Elysian orbit and three worlds (Zephyria, Aurora, Pelagia) with
their dimension types, noises, noise settings (terrain from the Java density functions in
com.starhaven.elysian.ElysianTerrain), surface rules, biomes, Aurora's cave carver, ores and features; block tags, block
loot tables, the Pathfinder caches' loot tables and the vanilla crafting/smelting recipes of the Elysian content.
English text, advancements and the PDA chapters: generate_stage6_elysian_data.py.

Run: python3 tools/data/generate_stage6_elysian_worlds.py      (idempotent; tags are merged, never replaced)

Feature order: every Elysian biome lists its features in ONE global order (FEATURE_ORDER below): the worlds' ores
(vanilla_ores.py), Aurora's cave life, the world's growth feature, then the Pathfinder site. Every id is used by one
world only except elysian_site (always last), so no biome source sees a feature-order cycle (GameTests
marsBiomeFeatureOrder / HalcyonGameTests.halcyonFeatureOrder check all Starhaven biomes together).

Music: no new audio in this checkpoint; each biome borrows an existing Starhaven track (MUSIC) until the audio pass.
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
BEDROCK = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
               block('minecraft:bedrock'))


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': R + name, 'xz_scale': xz, 'y_scale': y}


NOISES = {
    'zephyria_a': (-9, [1.0, 1.0, 0.5]), 'zephyria_b': (-8, [1.0, 0.5]), 'zephyria_c': (-8, [1.0, 0.4]),
    'zephyria_detail': (-5, [1.0, 0.5, 0.25]), 'zephyria_lumps': (-5, [1.0, 0.5, 0.25]),
    'zephyria_caves': (-6, [1.0, 0.5]), 'zephyria_caves2': (-6, [1.0, 0.5]), 'zephyria_veil': (-8, [1.0, 0.5]),
    'zephyria_aero': (-4, [1.0, 0.5]),
    'aurora_a': (-9, [1.0, 1.0, 0.5]), 'aurora_b': (-8, [1.0, 0.5]), 'aurora_c': (-9, [1.0, 0.5, 0.25]),
    'aurora_detail': (-5, [1.0, 0.5, 0.25]), 'aurora_flora': (-7, [1.0, 0.5]),
    'pelagia_a': (-9, [1.0, 1.0, 0.5]), 'pelagia_detail': (-5, [1.0, 0.5, 0.25]), 'pelagia_reef': (-5, [1.0, 0.5]),
    'pelagia_flora': (-7, [1.0, 0.5]),
}


def height(shape, a, b, c, d):
    return {'type': 'minecraft:cache_2d', 'argument': {
        'type': 'starhaven:elysian_height', 'shape': shape, 'a': noise(a), 'b': noise(b), 'c': noise(c), 'detail': noise(d)}}


def solid(h):
    return {'type': 'starhaven:mars_solid', 'height': h}


def router(final, continents=0.0, vegetation=0.0, depth_fn=0.0):
    return {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0, 'temperature': 0.0,
        'vegetation': vegetation, 'continents': continents, 'erosion': 0.0, 'depth': depth_fn, 'ridges': 0.0,
        'initial_density_without_jaggedness': final, 'final_density': final,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0}


def settings(final, default_block, surface_rule, sea_level=-64, fluid='minecraft:air', continents=0.0, vegetation=0.0, depth_fn=0.0):
    return {
        'sea_level': sea_level, 'disable_mob_generation': True, 'aquifers_enabled': False, 'ore_veins_enabled': False,
        'legacy_random_source': False, 'default_block': {'Name': default_block}, 'default_fluid': {'Name': fluid},
        'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(final, continents, vegetation, depth_fn), 'spawn_target': [], 'surface_rule': surface_rule}


def dim_type(name, ambient=0.0):
    return {'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False,
            'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
            'ambient_light': ambient, 'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld',
            'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
            'effects': R + name}


WORLDS = ('zephyria', 'aurora', 'pelagia')

# One global order for every Elysian biome (see the module docstring).
FEATURE_ORDER = {
    6: [i for w in WORLDS for i in vanilla_ores.feature_ids(w)],
    7: ['aurora_cave_life'],
    9: ['zephyria_growth', 'aurora_growth', 'pelagia_growth'],
    10: ['elysian_site'],
}

# Borrowed tracks until Elysian has its own music (the audio pass comes later).
MUSIC = {'zephyria': 'music.saturn', 'aurora': 'music.mars_habitat', 'pelagia': 'music.europa_ocean',
         'elysian_orbit': 'music.orbit'}


def biome(world, features, temp=0.8, water=0x3F76E4, water_fog=0x050533, ambient=None, downfall=0.0, carvers=()):
    feats = [[] for _ in range(11)]
    for step, order in FEATURE_ORDER.items():
        feats[step] = [R + f for f in order if f in features]
    unknown = set(features) - {f for o in FEATURE_ORDER.values() for f in o}
    assert not unknown, unknown
    effects = {'sky_color': 0, 'fog_color': 0, 'water_color': water, 'water_fog_color': water_fog,
               'music': {'sound': R + MUSIC[world], 'min_delay': 300, 'max_delay': 1200, 'replace_current_music': True}}
    if ambient:
        effects['ambient_sound'] = R + ambient
    # creature spawners are added by the Fabric biome modification (CreatureSpawning), as for Halcyon
    return {'has_precipitation': False, 'temperature': temp, 'downfall': downfall, 'effects': effects,
            'spawners': {}, 'spawn_costs': {}, 'carvers': {'air': [R + c for c in carvers]} if carvers else {}, 'features': feats}


def params(continents=(-2.0, 2.0), humidity=(-2.0, 2.0), depth_range=(-2.0, 2.0)):
    full = [-2.0, 2.0]
    return {'temperature': full, 'humidity': list(humidity), 'continentalness': list(continents), 'erosion': full,
            'weirdness': full, 'depth': list(depth_range), 'offset': 0.0}


def simple_feature(name):
    write(f'worldgen/configured_feature/{name}.json', {'type': R + name, 'config': {}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': R + name, 'placement': []})


def dimension(name, settings_name, biome_source):
    write(f'dimension/{name}.json', {'type': R + name, 'generator': {
        'type': 'minecraft:noise', 'settings': settings_name, 'biome_source': biome_source}})


def uniform_f(lo, hi):
    return {'type': 'minecraft:uniform', 'min_inclusive': lo, 'max_exclusive': hi}


def worlds():
    for n, (octave, amps) in NOISES.items():
        write(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

    # ---------------------------------------------------------------- Zephyria: three levels
    zephyria_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(35)), block(R + 'zephyr_soil')),             # canyon lake beds
            cond(STEEP, block(R + 'zephyr_stone')),
            block(R + 'zephyr_turf'))),
        cond(depth(3), cond(not_(STEEP), block(R + 'zephyr_soil'))),
        cond(y_above(84), cond(depth(5, 'ceiling'), block(R + 'aerolith'))),          # the landmasses' undersides
        cond(y_above(84), cond(noise_at('zephyria_aero', 0.5), block(R + 'aerolith'))),   # seams of it inside them
    )
    layers = {'type': 'starhaven:zephyria_layers', 'a': noise('zephyria_a'), 'b': noise('zephyria_b'),
              'c': noise('zephyria_c'), 'detail': noise('zephyria_detail'), 'lumps': noise('zephyria_lumps', 1.0, 1.0),
              'caves': noise('zephyria_caves', 1.0, 1.6), 'caves2': noise('zephyria_caves2', 1.0, 1.6)}
    levels = {'type': 'minecraft:y_clamped_gradient', 'from_y': 88, 'to_y': 104, 'from_value': -1.0, 'to_value': 1.0}
    write('worldgen/noise_settings/zephyria.json', settings(layers, R + 'zephyr_stone', zephyria_rule, sea_level=34,
                                                            fluid='minecraft:water', vegetation=noise('zephyria_veil'),
                                                            depth_fn=levels))
    simple_feature('zephyria_growth')
    vanilla_ores.write_features('zephyria', write)
    zf = ['zephyria_growth', 'elysian_site'] + vanilla_ores.feature_ids('zephyria')
    clear = dict(water=0x56D8E6, water_fog=0x0E4A5A)
    write('worldgen/biome/zephyria_highmeadows.json', biome('zephyria', zf, temp=0.5, downfall=0.4, ambient='venus.wind', **clear))
    write('worldgen/biome/zephyria_cascade_vales.json', biome('zephyria', zf, temp=0.65, downfall=0.8, **clear))
    write('worldgen/biome/zephyria_cloudveil.json', biome('zephyria', zf, temp=0.6, downfall=0.9, **clear))
    dimension('zephyria', R + 'zephyria', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'zephyria_highmeadows', 'parameters': params(depth_range=(0.0, 2.0))},
        {'biome': R + 'zephyria_cascade_vales', 'parameters': params(humidity=(-2.0, 0.1), depth_range=(-2.0, 0.0))},
        {'biome': R + 'zephyria_cloudveil', 'parameters': params(humidity=(0.1, 2.0), depth_range=(-2.0, 0.0))}]})
    write('dimension_type/zephyria.json', dim_type('zephyria'))

    # ---------------------------------------------------------------- Aurora: forests, meadows, misty vales, caves
    aurora_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(57)), block(R + 'aurora_soil')),             # river and lake beds
            cond(STEEP, block(R + 'aurora_stone')),
            block(R + 'aurora_turf'))),
        cond(depth(3), cond(not_(STEEP), block(R + 'aurora_soil'))),
    )
    a_height = height('aurora', 'aurora_a', 'aurora_b', 'aurora_c', 'aurora_detail')
    a_cont = {'type': 'minecraft:mul', 'argument1': {'type': 'minecraft:add', 'argument1': a_height, 'argument2': -66.0},
              'argument2': 0.05}
    write('worldgen/noise_settings/aurora.json', settings(solid(a_height), R + 'aurora_stone', aurora_rule, sea_level=58,
                                                          fluid='minecraft:water', continents=a_cont,
                                                          vegetation=noise('aurora_flora')))
    write('worldgen/configured_carver/aurora_cave.json', {'type': 'minecraft:cave', 'config': {
        'probability': 0.2,
        'y': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': 50}, 'max_inclusive': {'absolute': 100}},
        'yScale': uniform_f(0.2, 0.9),
        'lava_level': {'absolute': -64},
        'replaceable': '#starhaven:aurora_carver_replaceables',
        'horizontal_radius_multiplier': uniform_f(0.8, 1.6),
        'vertical_radius_multiplier': uniform_f(0.9, 1.4),
        'floor_level': uniform_f(-1.0, -0.4)}})
    simple_feature('aurora_growth')
    simple_feature('aurora_cave_life')
    vanilla_ores.write_features('aurora', write)
    af = ['aurora_growth', 'aurora_cave_life', 'elysian_site'] + vanilla_ores.feature_ids('aurora')
    teal = dict(water=0x3FC0B0, water_fog=0x0B3A36)
    cave = ('aurora_cave',)
    write('worldgen/biome/aurora_glowwood.json', biome('aurora', af, temp=0.8, downfall=0.9, carvers=cave, **teal))
    write('worldgen/biome/aurora_prism_meadows.json', biome('aurora', af, temp=0.85, downfall=0.7, carvers=cave, **teal))
    write('worldgen/biome/aurora_mistvales.json', biome('aurora', af, temp=0.7, downfall=1.0, carvers=cave, **teal))
    dimension('aurora', R + 'aurora', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'aurora_mistvales', 'parameters': params(continents=(-2.0, -0.1))},
        {'biome': R + 'aurora_glowwood', 'parameters': params(continents=(-0.1, 2.0), humidity=(-2.0, 0.12))},
        {'biome': R + 'aurora_prism_meadows', 'parameters': params(continents=(-0.1, 2.0), humidity=(0.12, 2.0))}]})
    write('dimension_type/aurora.json', dim_type('aurora'))

    # ---------------------------------------------------------------- Pelagia: archipelagos and reefs
    pelagia_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(44)), block(R + 'pelagia_tuff')),             # the deep floor
            cond(STEEP, cond(not_(y_above(62)), block(R + 'coralstone'))),   # reef walls and underwater cliffs
            cond(STEEP, block(R + 'pelagia_tuff')),                          # island crags
            cond(not_(y_above(63)), cond(noise_at('pelagia_reef', 0.15), block(R + 'coralstone'))),
            cond(y_above(68), block(R + 'pelagia_soil')),
            block(R + 'pelagia_sand'))),
        cond(depth(3), cond(y_above(44), cond(not_(STEEP), block(R + 'pelagia_sand')))),
    )
    p_height = height('pelagia', 'pelagia_a', 'pelagia_a', 'pelagia_a', 'pelagia_detail')
    p_cont = {'type': 'minecraft:mul', 'argument1': {'type': 'minecraft:add', 'argument1': p_height, 'argument2': -52.0},
              'argument2': 0.05}
    write('worldgen/noise_settings/pelagia.json', settings(solid(p_height), R + 'pelagia_tuff', pelagia_rule, sea_level=64,
                                                           fluid='minecraft:water', continents=p_cont,
                                                           vegetation=noise('pelagia_flora')))
    simple_feature('pelagia_growth')
    vanilla_ores.write_features('pelagia', write)
    pf = ['pelagia_growth', 'elysian_site'] + vanilla_ores.feature_ids('pelagia')
    write('worldgen/biome/pelagia_isles.json', biome('pelagia', pf, temp=1.0, downfall=0.8, water=0x2ED8D0, water_fog=0x0A4A5E))
    write('worldgen/biome/pelagia_shallows.json', biome('pelagia', pf, temp=1.0, downfall=0.8, water=0x3AE6D6, water_fog=0x0E5A6A))
    write('worldgen/biome/pelagia_deep.json', biome('pelagia', pf, temp=0.95, downfall=0.6, water=0x1C86C8, water_fog=0x05304E))
    dimension('pelagia', R + 'pelagia', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': R + 'pelagia_deep', 'parameters': params(continents=(-2.0, -0.3))},
        {'biome': R + 'pelagia_shallows', 'parameters': params(continents=(-0.3, 0.6))},
        {'biome': R + 'pelagia_isles', 'parameters': params(continents=(0.6, 2.0))}]})
    write('dimension_type/pelagia.json', dim_type('pelagia'))

    # ---------------------------------------------------------------- Elysian orbit (empty space)
    simple_feature('elysian_site')
    write('worldgen/biome/elysian_orbit.json', biome('elysian_orbit', ['elysian_site'], temp=0.8))
    dimension('elysian_orbit', R + 'orbit_void', {'type': 'minecraft:fixed', 'biome': R + 'elysian_orbit'})
    write('dimension_type/elysian_orbit.json', dim_type('elysian_orbit'))


# ================================================================== blocks: tags and loot
SELF = ['zephyr_stone', 'aerolith', 'zephyr_soil', 'cloudwood', 'cloudwood_planks', 'skyblossom', 'cascade_fern',
        'cliffbell', 'updraft_turbine',
        'aurora_stone', 'aurora_soil', 'glowwood', 'glowwood_planks', 'biolume_lamp', 'aurora_lily', 'lumen_fern',
        'mistreed',
        'pelagia_tuff', 'pelagia_sand', 'pelagia_soil', 'coralstone', 'coralstone_bricks', 'sunreef_coral', 'spiralpalm',
        'sunfrond', 'tidebloom', 'brightkelp', 'wave_generator']
LEAVES = ['plume_leaves', 'glowwood_leaves', 'duskbloom_leaves', 'spiralpalm_fronds']
PICKAXE = ['zephyr_stone', 'aerolith', 'windglass', 'aurora_stone', 'pelagia_tuff', 'coralstone', 'coralstone_bricks',
           'sunreef_coral', 'updraft_turbine', 'wave_generator']
SHOVEL = ['zephyr_turf', 'zephyr_soil', 'aurora_turf', 'aurora_soil', 'pelagia_sand', 'pelagia_soil']
AXE = ['cloudwood', 'cloudwood_planks', 'glowwood', 'glowwood_planks', 'spiralpalm']
HOE = LEAVES + ['biolume_lamp', 'glowcap']
PLANTABLE = ['zephyr_turf', 'zephyr_soil', 'aurora_turf', 'aurora_soil', 'pelagia_sand', 'pelagia_soil', '#minecraft:sand']
CROPS = ['gossamer_crop', 'vitalis_crop', 'sweetglow_crop']
SEEDS = ['gossamer_seeds', 'vitalis_seeds', 'sweetglow_seeds']

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
SHEARS = {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}}
SILK_OR_SHEARS = {'condition': 'minecraft:any_of', 'terms': [SILK, SHEARS]}
SURVIVES = {'condition': 'minecraft:survives_explosion'}


def item(name, lo=1, hi=1, fortune=False, conditions=None):
    e = {'type': 'minecraft:item', 'name': name}
    fns = []
    if (lo, hi) != (1, 1):
        fns.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
    if fortune:
        fns.append({'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'})
    if fns:
        e['functions'] = fns
    if conditions:
        e['conditions'] = conditions
    return e


def table(*pools):
    return {'type': 'minecraft:block', 'pools': list(pools)}


def pool(*entries, conditions=None):
    p = {'rolls': 1, 'bonus_rolls': 0, 'entries': list(entries)}
    if conditions:
        p['conditions'] = conditions
    return p


def self_drop(name):
    return table(pool(item(R + name), conditions=[SURVIVES]))


def alt(*children):
    return {'type': 'minecraft:alternatives', 'children': list(children)}


def crop_drop(crop, produce, seeds, lo, hi):
    """Vanilla wheat-style: ripe -> produce (lo..hi) and 1-3 seeds; unripe -> its seed back."""
    ripe = {'condition': 'minecraft:block_state_property', 'block': R + crop, 'properties': {'age': '7'}}
    return {'type': 'minecraft:block', 'functions': [{'function': 'minecraft:explosion_decay'}], 'pools': [
        pool(alt(item(R + produce, lo, hi, conditions=[ripe]), item(R + seeds))),
        {'rolls': 1, 'bonus_rolls': 0, 'conditions': [ripe], 'entries': [{'type': 'minecraft:item', 'name': R + seeds,
            'functions': [{'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune',
                           'formula': 'minecraft:binomial_with_bonus_count', 'parameters': {'extra': 2, 'probability': 0.57}}]}]}]}


def chance(p):
    return {'condition': 'minecraft:random_chance', 'chance': p}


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
    for b in SELF:
        write(f'loot_table/blocks/{b}.json', self_drop(b))
    # turf drops its soil unless silk-touched (like grass)
    for turf, soil in (('zephyr_turf', 'zephyr_soil'), ('aurora_turf', 'aurora_soil')):
        write(f'loot_table/blocks/{turf}.json', table(pool(alt(item(R + turf, conditions=[SILK]), item(R + soil)), conditions=[SURVIVES])))
    # windglass shatters into shards (fortune), silk touch keeps the block
    write('loot_table/blocks/windglass.json', table(pool(alt(item(R + 'windglass', conditions=[SILK]),
                                                             item(R + 'windglass_shard', 1, 3, fortune=True)))))
    # leaves: themselves with shears or silk touch, otherwise now and then a seed of their world
    seed_of = {'plume_leaves': ('gossamer_seeds', 0.05), 'glowwood_leaves': ('sweetglow_seeds', 0.04),
               'duskbloom_leaves': ('vitalis_seeds', 0.04), 'spiralpalm_fronds': ('seagrape_cutting', 0.03)}
    for b in LEAVES:
        s, p = seed_of[b]
        write(f'loot_table/blocks/{b}.json', table(pool(alt(item(R + b, conditions=[SILK_OR_SHEARS]),
                                                            item(R + s, conditions=[SURVIVES, chance(p)])))))
    # grasses: themselves with shears, otherwise a seed now and then
    write('loot_table/blocks/zephyr_grass.json', table(pool(alt(item(R + 'zephyr_grass', conditions=[SHEARS]),
                                                                item(R + 'gossamer_seeds', conditions=[chance(0.125)])))))
    write('loot_table/blocks/prism_grass.json', table(pool(alt(item(R + 'prism_grass', conditions=[SHEARS]),
                                                               item(R + 'vitalis_seeds', conditions=[chance(0.07)]),
                                                               item(R + 'sweetglow_seeds', conditions=[chance(0.07)])))))
    # gossamer puffs scatter their seeds; glowcaps give biolume (the cap itself only with shears or silk)
    write('loot_table/blocks/gossamer_puff.json', table(pool(alt(item(R + 'gossamer_puff', conditions=[SHEARS]),
                                                                 item(R + 'gossamer_seeds', 1, 2)))))
    write('loot_table/blocks/glowcap.json', table(pool(alt(item(R + 'glowcap', conditions=[SILK_OR_SHEARS]),
                                                           item(R + 'biolume', 1, 2)))))
    write('loot_table/blocks/gossamer_crop.json', crop_drop('gossamer_crop', 'gossamer_silk', 'gossamer_seeds', 1, 3))
    write('loot_table/blocks/vitalis_crop.json', crop_drop('vitalis_crop', 'vitalis_root', 'vitalis_seeds', 1, 3))
    write('loot_table/blocks/sweetglow_crop.json', crop_drop('sweetglow_crop', 'sweetglow_berry', 'sweetglow_seeds', 2, 4))
    ripe = {'condition': 'minecraft:block_state_property', 'block': R + 'seagrape_crop', 'properties': {'age': '3'}}
    write('loot_table/blocks/seagrape_crop.json', {'type': 'minecraft:block', 'pools': [
        pool(alt(item(R + 'seagrape', 2, 4, conditions=[ripe]), item(R + 'seagrape_cutting'))),
        pool(item(R + 'seagrape_cutting', 1, 2), conditions=[ripe])]})

    add_tag('tags/block/power_conductors.json', [R + 'updraft_turbine', R + 'wave_generator'], DATA)
    add_tag('tags/block/elysian_plantable.json', [v if v.startswith('#') else R + v for v in PLANTABLE], DATA)
    add_tag('tags/block/aurora_carver_replaceables.json', [R + 'aurora_stone', R + 'aurora_soil', R + 'aurora_turf'], DATA)
    add_tag('tags/block/mineable/pickaxe.json', [R + b for b in PICKAXE])
    add_tag('tags/block/mineable/shovel.json', [R + b for b in SHOVEL])
    add_tag('tags/block/mineable/axe.json', [R + b for b in AXE])
    add_tag('tags/block/mineable/hoe.json', [R + b for b in HOE])
    add_tag('tags/block/needs_stone_tool.json', [R + 'windglass'])
    add_tag('tags/block/planks.json', [R + 'cloudwood_planks', R + 'glowwood_planks'])
    add_tag('tags/item/planks.json', [R + 'cloudwood_planks', R + 'glowwood_planks'])
    for kind in ('block', 'item'):
        add_tag(f'tags/{kind}/logs.json', [R + 'cloudwood', R + 'glowwood', R + 'spiralpalm'])
        add_tag(f'tags/{kind}/logs_that_burn.json', [R + 'cloudwood', R + 'glowwood', R + 'spiralpalm'])
        add_tag(f'tags/{kind}/leaves.json', [R + b for b in LEAVES])
        add_tag(f'tags/{kind}/sand.json', [R + 'pelagia_sand'])
    add_tag('tags/block/crops.json', [R + c for c in CROPS])
    add_tag('tags/block/maintains_farmland.json', [R + c for c in CROPS])
    add_tag('tags/item/villager_plantable_seeds.json', [R + s for s in SEEDS])


# ================================================================== Pathfinder caches
def entry(name, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': name, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


SAMPLES = {'zephyria': 'aerostat_log', 'aurora': 'biosurvey_sample', 'pelagia': 'reef_survey_core'}
CACHES = {   # world -> supplies useful there (the world's research sample is always in the first pool)
    'zephyria': [entry(R + 'gossamer_seeds', 10, 2, 4), entry(R + 'gossamer_silk', 8, 2, 5), entry(R + 'windglass_shard', 8, 1, 3),
                 entry(R + 'oxygen_candle', 6), entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'circuit_board', 5, 1, 2),
                 entry(R + 'jetpack', 1)],
    'aurora': [entry(R + 'vitalis_seeds', 10, 2, 4), entry(R + 'sweetglow_seeds', 10, 2, 4), entry(R + 'biolume', 8, 2, 4),
               entry(R + 'water_canister', 4), entry(R + 'hydroponic_tray', 4, 1, 2), entry(R + 'circuit_board', 5, 1, 2)],
    'pelagia': [entry(R + 'seagrape_cutting', 10, 2, 4), entry(R + 'brightkelp', 8, 2, 4), entry(R + 'oxygen_candle', 6),
                entry(R + 'titanium_ingot', 8, 2, 4), entry(R + 'pressure_ceramic', 5, 1, 2), entry(R + 'circuit_board', 5, 1, 2)],
    'orbit': [entry(R + 'circuit_board', 8, 1, 3), entry(R + 'structural_panel', 8, 2, 4), entry(R + 'oxygen_candle', 6),
              entry(R + 'photovoltaic_wafer', 5, 1, 2), entry(R + 'energy_cell', 3)],
}


def caches():
    for world, supplies in CACHES.items():
        first = [entry(R + SAMPLES[world], 1)] if world in SAMPLES else [entry(R + s, 1) for s in SAMPLES.values()]
        write(f'loot_table/chests/elysian_site_{world}.json', {'type': 'minecraft:chest', 'pools': [
            {'rolls': 1, 'bonus_rolls': 0, 'entries': first},
            {'rolls': {'type': 'minecraft:uniform', 'min': 3, 'max': 5}, 'bonus_rolls': 0, 'entries': supplies}]})


# ================================================================== recipes (vanilla crafting/smelting)
def shapeless(name, ingredients, result, count=1, category='misc'):
    write(f'recipe/{name}.json', {'type': 'minecraft:crafting_shapeless', 'category': category,
                                  'ingredients': [{'item': i} for i in ingredients],
                                  'result': {'id': result, 'count': count}})


def shaped(name, pattern, key, result, count=1, category='building'):
    write(f'recipe/{name}.json', {'type': 'minecraft:crafting_shaped', 'category': category, 'pattern': pattern,
                                  'key': {k: {'item': v} for k, v in key.items()}, 'result': {'id': result, 'count': count}})


def cooking(name, kind, ingredient, result, xp, time):
    write(f'recipe/{name}.json', {'type': kind, 'category': 'misc', 'ingredient': {'item': ingredient},
                                  'result': {'id': result, 'count': 1}, 'experience': xp, 'cookingtime': time})


DYES = {'skyblossom': 'pink', 'gossamer_puff': 'white', 'cascade_fern': 'cyan', 'cliffbell': 'purple',
        'aurora_lily': 'light_blue', 'lumen_fern': 'lime', 'prism_grass': 'green', 'mistreed': 'light_gray',
        'sunfrond': 'yellow', 'tidebloom': 'magenta'}


def recipes():
    shapeless('cloudwood_planks_from_cloudwood', [R + 'cloudwood'], R + 'cloudwood_planks', 4, 'building')
    shapeless('cloudwood_planks_from_spiralpalm', [R + 'spiralpalm'], R + 'cloudwood_planks', 4, 'building')
    shapeless('glowwood_planks_from_glowwood', [R + 'glowwood'], R + 'glowwood_planks', 4, 'building')
    shaped('coralstone_bricks', ['##', '##'], {'#': R + 'coralstone'}, R + 'coralstone_bricks', 4)
    shaped('biolume_lamp', [' # ', '#G#', ' # '], {'#': R + 'biolume', 'G': 'minecraft:glass'}, R + 'biolume_lamp', 1)
    shapeless('string_from_gossamer_silk', [R + 'gossamer_silk'], 'minecraft:string', 3)
    shapeless('white_wool_from_gossamer_silk', [R + 'gossamer_silk'] * 3, 'minecraft:white_wool', 1, 'building')
    for plant, dye in DYES.items():
        shapeless(f'{dye}_dye_from_{plant}', [R + plant], f'minecraft:{dye}_dye')
    cooking('glass_from_pelagia_sand', 'minecraft:smelting', R + 'pelagia_sand', 'minecraft:glass', 0.1, 200)
    cooking('glass_from_windglass_shard', 'minecraft:smelting', R + 'windglass_shard', 'minecraft:glass', 0.1, 200)


def main():
    worlds()
    blocks()
    caches()
    recipes()
    print(f'Elysian: 4 dimensions, 10 biomes, {len(NOISES)} noises, {len(CACHES)} cache tables, 1 carver')


if __name__ == '__main__':
    main()
