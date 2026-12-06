#!/usr/bin/env python3
"""Writes the Stage 4 datapack: eight dimensions (Mercury, Venus, the asteroid belt, Jupiter orbit, Europa, Saturn
orbit, Titan, Enceladus) with their dimension types, noises, noise settings (terrain from the Java density functions
in com.starhaven.destination.WorldShapes), surface rules, biomes (each with its own music), ores and features.

Run: python3 tools/data/generate_stage4_worlds.py

Feature order: every world lists its features in ONE order (FEATURE_ORDER below) across all its biomes, so the biome
source never sees a feature-order cycle (the lesson of Mars' ORE_ORDER; GameTest stage4FeatureOrder guards it)."""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

import vanilla_ores

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src/main/resources/data/starhaven')
MC = os.path.join(ROOT, 'src/main/resources/data/minecraft')


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def block(name):
    return {'type': 'minecraft:block', 'result_state': {'Name': name}}


def cond(test, then):
    return {'type': 'minecraft:condition', 'if_true': test, 'then_run': then}


def seq(*rules):
    return {'type': 'minecraft:sequence', 'sequence': list(rules)}


def depth(offset, kind='floor', add_surface=False):
    return {'type': 'minecraft:stone_depth', 'offset': offset, 'surface_type': kind,
            'add_surface_depth': add_surface, 'secondary_depth_range': 0}


def y_above(y):
    return {'type': 'minecraft:y_above', 'anchor': {'absolute': y}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}


def not_(c):
    return {'type': 'minecraft:not', 'invert': c}


def noise_at(name, lo, hi=10.0):
    return {'type': 'minecraft:noise_threshold', 'noise': f'starhaven:{name}', 'min_threshold': lo, 'max_threshold': hi}


def biome_is(*names):
    return {'type': 'minecraft:biome', 'biome_is': [f'starhaven:{n}' for n in names]}


STEEP = {'type': 'minecraft:steep'}
BEDROCK = cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
                'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}},
               block('minecraft:bedrock'))


def noise(name, xz=1.0, y=0.0):
    return {'type': 'minecraft:noise', 'noise': f'starhaven:{name}', 'xz_scale': xz, 'y_scale': y}


# ------------------------------------------------------------------ noises
NOISES = {
    'mercury_a': (-9, [1.0, 1.0, 0.5]), 'mercury_b': (-10, [1.0, 0.5]), 'mercury_c': (-9, [1.0, 0.5]),
    'mercury_detail': (-5, [1.0, 0.5, 0.25]), 'mercury_hollows': (-6, [1.0, 0.5]),
    'venus_a': (-10, [1.0, 1.0, 0.5]), 'venus_b': (-9, [1.0, 0.5]), 'venus_c': (-9, [1.0, 0.4]),
    'venus_detail': (-5, [1.0, 0.5, 0.25]), 'venus_sulfur': (-5, [1.0, 0.5]),
    'europa_a': (-9, [1.0, 0.5]), 'europa_b': (-8, [1.0, 0.35]), 'europa_c': (-9, [1.0, 0.5]),
    'europa_detail': (-4, [1.0, 0.5]), 'europa_cracks': (-9, [1.0, 0.3]), 'europa_caves': (-5, [1.0, 0.6, 0.3]),
    'europa_seabed': (-7, [1.0, 0.5, 0.25]),
    'titan_a': (-9, [1.0, 1.0, 0.5]), 'titan_b': (-7, [1.0]), 'titan_c': (-9, [1.0, 0.5]),
    'titan_detail': (-5, [1.0, 0.5]), 'titan_pebbles': (-5, [1.0, 0.5]),
    'enceladus_a': (-9, [1.0, 0.5]), 'enceladus_b': (-9, [1.0, 0.25]), 'enceladus_c': (-10, [1.0, 0.5]),
    'enceladus_detail': (-5, [1.0, 0.5, 0.25]),
    'belt_lumps': (-4, [1.0, 0.5, 0.25]), 'belt_seed': (-3, [1.0]),
}


def height(shape, w):
    return {'type': 'minecraft:cache_2d', 'argument': {
        'type': 'starhaven:world_height', 'shape': shape,
        'a': noise(f'{w}_a'), 'b': noise(f'{w}_b'), 'c': noise(f'{w}_c'), 'detail': noise(f'{w}_detail')}}


def solid(h):
    return {'type': 'starhaven:mars_solid', 'height': h}


def router(final, continents=0.0, depth_fn=0.0, temperature=0.0):
    return {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0,
        'temperature': temperature, 'vegetation': 0.0, 'continents': continents, 'erosion': 0.0, 'depth': depth_fn,
        'ridges': 0.0, 'initial_density_without_jaggedness': final, 'final_density': final,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0}


def settings(final, default_block, surface_rule, sea_level=-64, fluid='minecraft:air', continents=0.0, depth_fn=0.0,
             min_y=-64, height_=384):
    return {
        'sea_level': sea_level, 'disable_mob_generation': True, 'aquifers_enabled': False, 'ore_veins_enabled': False,
        'legacy_random_source': False, 'default_block': {'Name': default_block}, 'default_fluid': {'Name': fluid},
        'noise': {'min_y': min_y, 'height': height_, 'size_horizontal': 1, 'size_vertical': 2},
        'noise_router': router(final, continents, depth_fn),
        'spawn_target': [], 'surface_rule': surface_rule}


def dim_type(name, ambient=0.0):
    return {'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
            'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0,
            'ambient_light': ambient, 'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld',
            'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
            'effects': f'starhaven:{name}'}


def biome(music, features, sky=0, fog=0, water=0x3F76E4, water_fog=0x050533, temp=0.2, delay=(200, 900), ambient=None, additions=None):
    feats = [[] for _ in range(11)]
    for step, ids in features.items():
        feats[step] = [f'starhaven:{i}' for i in ids]
    effects = {'sky_color': sky, 'fog_color': fog, 'water_color': water, 'water_fog_color': water_fog,
               'music': {'sound': f'starhaven:{music}', 'min_delay': delay[0], 'max_delay': delay[1],
                         'replace_current_music': True}}
    if ambient:
        effects['ambient_sound'] = f'starhaven:{ambient}'
    if additions:
        effects['additions_sound'] = {'sound': f'starhaven:{additions[0]}', 'tick_chance': additions[1]}
    return {'has_precipitation': False, 'temperature': temp, 'downfall': 0.0,
            'effects': effects,
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': feats}


def ore(name, size, targets, count, lo, hi, air_discard=0.0):
    write(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {
        'size': size, 'discard_chance_on_air_exposure': air_discard,
        'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': t}, 'state': {'Name': s}}
                    for t, s in targets]}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': f'starhaven:{name}', 'placement': [
        {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
        {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo},
                                                      'max_inclusive': {'absolute': hi}}},
        {'type': 'minecraft:biome'}]})


def vores(world):
    """A world's everyday-resource ores (vanilla_ores.py): written here, listed after the world's own ores."""
    vanilla_ores.write_features(world, write)
    return vanilla_ores.feature_ids(world)


def simple_feature(name, ftype=None):
    write(f'worldgen/configured_feature/{name}.json', {'type': ftype or f'starhaven:{name}', 'config': {}})
    write(f'worldgen/placed_feature/{name}.json', {'feature': f'starhaven:{name}', 'placement': []})


def surface_dim(name, settings_name, biome_source):
    write(f'dimension/{name}.json', {'type': f'starhaven:{name}', 'generator': {
        'type': 'minecraft:noise', 'settings': f'starhaven:{settings_name}', 'biome_source': biome_source}})


def fixed(b):
    return {'type': 'minecraft:fixed', 'biome': f'starhaven:{b}'}


def orbit_dim(name, biome_name):
    """Empty space. A noise generator with no solid anywhere (not the flat generator, which would skip the biome's
    features: the orbit's derelict site and ring debris are features)."""
    surface_dim(name, 'orbit_void', fixed(biome_name))


def main():
    for n, (octave, amps) in NOISES.items():
        write(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

    # ---------------------------------------------------------------- Mercury
    R = 'starhaven:'
    mercury_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(52)), block(R + 'polar_ice')),                 # shadowed valley floors keep ice
            cond(STEEP, block(R + 'mercury_rock')),
            cond(noise_at('mercury_hollows', 0.62), block(R + 'mercury_hollows')),
            block(R + 'mercury_regolith'))),
        cond(depth(2), cond(not_(STEEP), block(R + 'mercury_regolith'))),
    )
    write('worldgen/noise_settings/mercury.json', settings(solid(height('mercury', 'mercury')), R + 'mercury_rock', mercury_rule))
    ore('impact_glass_ore', 12, [(R + 'mercury_rock', R + 'impact_glass')], 4, 30, 90)
    ore('mercury_ice_ore', 10, [(R + 'mercury_rock', R + 'polar_ice')], 2, -40, 40)
    write('worldgen/biome/mercury.json', biome('music.mercury', {6: ['impact_glass_ore', 'mercury_ice_ore'] + vores('mercury'),
                                                                  10: ['destination_site']}, temp=2.0))
    surface_dim('mercury', 'mercury', fixed('mercury'))
    write('dimension_type/mercury.json', dim_type('mercury'))

    # ---------------------------------------------------------------- Venus
    venus_rule = seq(
        BEDROCK,
        cond(biome_is('venus_tessera'), cond(depth(0), cond(not_(STEEP), block(R + 'venus_tessera')))),
        cond(depth(0), seq(
            cond(not_(y_above(61)), block(R + 'venus_basalt')),             # lava shores are fresh basalt
            cond(STEEP, block(R + 'venus_basalt')),
            cond(noise_at('venus_sulfur', 0.55), block(R + 'sulfur_crust')),
            block(R + 'venus_regolith'))),
        cond(depth(2), cond(not_(STEEP), cond(not_(biome_is('venus_tessera')), block(R + 'venus_regolith')))),
    )
    write('worldgen/noise_settings/venus.json', settings(solid(height('venus', 'venus')), R + 'venus_basalt', venus_rule,
                                                         sea_level=58, fluid='minecraft:lava', continents=noise('venus_a')))
    ore('sulfur_ore', 10, [(R + 'venus_basalt', R + 'sulfur_crust'), (R + 'venus_tessera', R + 'sulfur_crust')], 8, 20, 100)
    venus_feats = {6: ['sulfur_ore'] + vores('venus'), 10: ['destination_site']}
    write('worldgen/biome/venus_plains.json', biome('music.venus', venus_feats, temp=2.0, ambient='venus.wind'))
    write('worldgen/biome/venus_tessera.json', biome('music.venus', venus_feats, temp=2.0, ambient='venus.wind'))
    surface_dim('venus', 'venus', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': 'starhaven:venus_plains', 'parameters': params(continents=(-2.0, 0.3))},
        {'biome': 'starhaven:venus_tessera', 'parameters': params(continents=(0.3, 2.0))}]})
    write('dimension_type/venus.json', dim_type('venus', ambient=0.05))

    # ---------------------------------------------------------------- Asteroid belt
    belt_density = {'type': 'starhaven:asteroid_field', 'lumps': noise('belt_lumps', 1.0, 1.0), 'seed': noise('belt_seed')}
    write('worldgen/noise_settings/asteroid_belt.json', settings(belt_density, R + 'asteroid_rock', seq(BEDROCK)))
    ore('metallic_asteroid_ore', 48, [(R + 'asteroid_rock', R + 'metallic_asteroid')], 10, 10, 230)
    ore('iridium_ore', 7, [(R + 'metallic_asteroid', R + 'iridium_ore')], 30, 10, 230)
    ore('asteroid_ice_ore', 40, [(R + 'asteroid_rock', R + 'asteroid_ice')], 6, 10, 230)
    write('worldgen/biome/asteroid_belt.json', biome('music.asteroid_belt',
                                                     {6: ['metallic_asteroid_ore', 'iridium_ore', 'asteroid_ice_ore'] + vores('asteroid_belt'),
                                                      10: ['destination_site']}))
    surface_dim('asteroid_belt', 'asteroid_belt', fixed('asteroid_belt'))
    write('dimension_type/asteroid_belt.json', dim_type('asteroid_belt'))

    # ---------------------------------------------------------------- Europa
    shell = {'type': 'starhaven:europa_shell', 'surface': height('europa', 'europa'), 'cracks': noise('europa_cracks'),
             'caves': noise('europa_caves', 1.0, 1.4), 'seabed': noise('europa_seabed')}
    europa_rule = seq(
        BEDROCK,
        cond(not_(y_above(24)), seq(                                       # the sea floor
            cond(depth(0), block(R + 'europa_silt')),
            cond(depth(2), block(R + 'europa_silt')),
            block(R + 'vent_rock'))),
        cond(y_above(62), cond(depth(0), seq(
            cond(noise_at('europa_c', 0.42), block(R + 'europa_chaos_ice')),
            cond(noise_at('europa_b', -0.035, 0.035), block(R + 'europa_chaos_ice')),   # the lineae are stained
            block(R + 'europa_frost')))),
    )
    europa_depth = {'type': 'minecraft:y_clamped_gradient', 'from_y': 20, 'to_y': 64, 'from_value': 1.0, 'to_value': -1.0}
    write('worldgen/noise_settings/europa.json', settings(shell, R + 'europa_ice', europa_rule, sea_level=46,
                                                          fluid='minecraft:water', depth_fn=europa_depth))
    ore('vent_sulfide_ore', 8, [(R + 'vent_rock', R + 'vent_sulfide_ore')], 10, -40, 24)
    simple_feature('vent_field')
    europa_feats = {6: ['vent_sulfide_ore'] + vores('europa'), 9: ['vent_field'], 10: ['destination_site']}
    write('worldgen/biome/europa_surface.json', biome('music.europa', europa_feats, water=0x1A3A5C, water_fog=0x020812,
                                                      additions=('europa.ice_creak', 0.0008)))
    write('worldgen/biome/europa_ocean.json', biome('music.europa_ocean', europa_feats, water=0x1A3A5C, water_fog=0x020812,
                                                    delay=(100, 500)))
    surface_dim('europa', 'europa', {'type': 'minecraft:multi_noise', 'biomes': [
        {'biome': 'starhaven:europa_surface', 'parameters': params(depth=(-2.0, 0.2))},
        {'biome': 'starhaven:europa_ocean', 'parameters': params(depth=(0.2, 2.0))}]})
    write('dimension_type/europa.json', dim_type('europa'))

    # ---------------------------------------------------------------- Titan
    titan_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(STEEP, block(R + 'titan_bedrock_ice')),
            cond(not_(y_above(63)), block(R + 'titan_pebbles')),           # lake beds and shores
            cond(noise_at('titan_pebbles', 0.45), block(R + 'titan_pebbles')),
            block(R + 'tholin_sand'))),
        cond(depth(3), cond(not_(STEEP), block(R + 'tholin_sand'))),
    )
    write('worldgen/noise_settings/titan.json', settings(solid(height('titan', 'titan')), R + 'titan_bedrock_ice', titan_rule,
                                                         sea_level=62, fluid=R + 'liquid_methane'))
    write('worldgen/biome/titan.json', biome('music.titan', {6: vores('titan'), 10: ['destination_site']}))
    surface_dim('titan', 'titan', fixed('titan'))
    write('dimension_type/titan.json', dim_type('titan', ambient=0.02))

    # ---------------------------------------------------------------- Enceladus
    enc_rule = seq(
        BEDROCK,
        cond(depth(0), seq(
            cond(not_(y_above(68)), block(R + 'tiger_stripe_ice')),         # inside the tiger stripes
            cond(STEEP, block(R + 'enceladus_ice')),
            block(R + 'enceladus_snow'))),
        cond(depth(2), cond(y_above(68), cond(not_(STEEP), block(R + 'enceladus_snow')))),
    )
    write('worldgen/noise_settings/enceladus.json', settings(solid(height('enceladus', 'enceladus')), R + 'enceladus_ice', enc_rule))
    simple_feature('geyser_field')
    write('worldgen/biome/enceladus.json', biome('music.enceladus', {6: vores('enceladus'), 9: ['geyser_field'], 10: ['destination_site']}))
    surface_dim('enceladus', 'enceladus', fixed('enceladus'))
    write('dimension_type/enceladus.json', dim_type('enceladus'))

    # ---------------------------------------------------------------- orbits
    simple_feature('ring_debris')
    write('worldgen/biome/jupiter_orbit.json', biome('music.jupiter', {10: ['destination_site']}, temp=0.8))
    write('worldgen/biome/saturn_orbit.json', biome('music.saturn', {9: ['ring_debris'], 10: ['destination_site']}, temp=0.8))
    orbit_dim('jupiter_orbit', 'jupiter_orbit')
    orbit_dim('saturn_orbit', 'saturn_orbit')
    write('dimension_type/jupiter_orbit.json', dim_type('jupiter_orbit'))
    write('dimension_type/saturn_orbit.json', dim_type('saturn_orbit'))

    write('worldgen/noise_settings/orbit_void.json', settings(-1.0, 'minecraft:stone', seq()))
    simple_feature('destination_site')
    print('Stage 4 worlds written')


def params(continents=(-2.0, 2.0), depth=(-2.0, 2.0)):
    full = [-2.0, 2.0]
    return {'temperature': full, 'humidity': full, 'continentalness': list(continents), 'erosion': full,
            'weirdness': full, 'depth': list(depth), 'offset': 0.0}


if __name__ == '__main__':
    main()
