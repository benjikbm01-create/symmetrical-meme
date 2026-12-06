#!/usr/bin/env python3
"""Writes the Mars and Mars-orbit datapack (dimensions, noises, noise settings with surface rules, region biomes,
ores, boulders, sites, carvers). Run: python3 tools/data/generate_mars_data.py"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

import vanilla_ores

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src/main/resources/data/starhaven')


def write(rel, obj):
    path = os.path.join(DATA, rel)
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


def depth(offset, add_surface=False, kind='floor'):
    return {'type': 'minecraft:stone_depth', 'offset': offset, 'surface_type': kind,
            'add_surface_depth': add_surface, 'secondary_depth_range': 0}


def biome_is(*names):
    return {'type': 'minecraft:biome', 'biome_is': [f'starhaven:{n}' for n in names]}


STEEP = {'type': 'minecraft:steep'}


def noise(name):
    return {'type': 'minecraft:noise', 'noise': f'starhaven:{name}', 'xz_scale': 1.0, 'y_scale': 0.0}


# ------------------------------------------------------------------ noises
NOISES = {
    'mars_continents': (-10, [1.0, 1.0, 0.5, 0.25]),
    'mars_erosion': (-9, [1.0, 0.6, 0.3]),
    'mars_canyon': (-9, [1.0, 0.45]),
    'mars_latitude': (-11, [1.0, 0.4]),
    'mars_volcanism': (-10, [1.0, 0.5]),
    'mars_detail': (-6, [1.0, 0.5, 0.25]),
}
for n, (octave, amps) in NOISES.items():
    write(f'worldgen/noise/{n}.json', {'firstOctave': octave, 'amplitudes': amps})

height = {
    'type': 'minecraft:cache_2d',
    'argument': {
        'type': 'starhaven:mars_height',
        'continents': noise('mars_continents'), 'erosion': noise('mars_erosion'), 'ridges': noise('mars_canyon'),
        'temperature': noise('mars_latitude'), 'volcanism': noise('mars_volcanism'), 'detail': noise('mars_detail'),
    },
}
solid = {'type': 'starhaven:mars_solid', 'height': height}

# ------------------------------------------------------------------ surface rules (per region)
def y_band(lo, hi, rule):
    """rule between absolute heights lo (inclusive) and hi (exclusive)."""
    above = {'type': 'minecraft:y_above', 'anchor': {'absolute': lo}, 'surface_depth_multiplier': 0, 'add_stone_depth': False}
    below = {'type': 'minecraft:not', 'invert': {'type': 'minecraft:y_above', 'anchor': {'absolute': hi},
                                                 'surface_depth_multiplier': 0, 'add_stone_depth': False}}
    return cond(above, cond(below, rule))


def strata():
    """Canyon-wall strata: thick beds of uneven height instead of a 16-pixel repeat."""
    rock, clay, sed = block('starhaven:mars_rock'), block('starhaven:ferric_clay'), block('starhaven:layered_sediment')
    set_a = seq(y_band(24, 31, rock), y_band(38, 41, clay), y_band(47, 55, rock), y_band(61, 63, clay),
                y_band(70, 76, rock), y_band(83, 86, clay), y_band(93, 101, rock), sed)
    set_b = seq(y_band(27, 30, clay), y_band(34, 43, rock), y_band(52, 54, clay), y_band(58, 66, rock),
                y_band(74, 77, clay), y_band(80, 89, rock), y_band(97, 99, clay), sed)
    return seq(cond({'type': 'minecraft:noise_threshold', 'noise': 'starhaven:mars_continents', 'min_threshold': 0.0,
                     'max_threshold': 10.0}, set_a), set_b)


top = depth(0, add_surface=True)      # the surface layer (thicker where the surface depth noise says so)
near = depth(3)                       # the first few blocks below the surface
deep = depth(10)                      # down to ~10 blocks (canyon walls show bands)
surface = seq(
    cond({'type': 'minecraft:vertical_gradient', 'random_name': 'minecraft:bedrock_floor',
          'true_at_and_below': {'above_bottom': 0}, 'false_at_and_above': {'above_bottom': 5}}, block('minecraft:bedrock')),
    # polar caps: ice layers over dusty layered deposits
    cond(biome_is('mars_polar'), seq(
        cond(STEEP, cond(near, strata())),
        cond(top, block('starhaven:polar_ice')),
        cond(near, block('starhaven:polar_ice')),
        cond(deep, block('starhaven:layered_sediment')))),
    # canyons: dust on the floors; walls show thick strata of uneven height (sediment, dark rock, red clay), with
    # two band sets chosen by a broad noise so neighbouring canyons do not repeat each other
    cond(biome_is('mars_canyons'), seq(
        cond(STEEP, cond(deep, strata())),
        cond(top, block('starhaven:mars_dust')),
        cond(depth(14), block('starhaven:layered_sediment')))),
    # volcanic provinces: cinder over basalt
    cond(biome_is('mars_volcanic'), seq(
        cond(STEEP, cond(deep, block('starhaven:mars_basalt'))),
        cond(top, block('starhaven:volcanic_cinder')),
        cond(depth(8), block('starhaven:mars_basalt')))),
    # dust basins: deep drifts over an old clay lakebed
    cond(biome_is('mars_dust_basin'), seq(
        cond(top, block('starhaven:mars_dust')),
        cond(near, block('starhaven:mars_dust')),
        cond(depth(5), block('starhaven:ferric_clay')))),
    # highlands: bare rock on slopes, regolith on the flats
    cond(biome_is('mars_highlands'), seq(
        cond(STEEP, cond(near, block('starhaven:mars_rock'))),
        cond(top, block('starhaven:mars_regolith')),
        cond(near, block('starhaven:mars_regolith')))),
    # rust plains (default)
    seq(cond(STEEP, cond(top, block('starhaven:mars_rock'))),
        cond(top, block('starhaven:mars_regolith')),
        cond(near, block('starhaven:mars_regolith'))),
)

write('worldgen/noise_settings/mars.json', {
    'sea_level': -64,
    'disable_mob_generation': True,
    'aquifers_enabled': False,
    'ore_veins_enabled': False,
    'legacy_random_source': False,
    'default_block': {'Name': 'starhaven:mars_rock'},
    'default_fluid': {'Name': 'minecraft:air'},
    'noise': {'min_y': -64, 'height': 384, 'size_horizontal': 1, 'size_vertical': 2},
    'noise_router': {
        'barrier': 0.0, 'fluid_level_floodedness': 0.0, 'fluid_level_spread': 0.0, 'lava': 0.0,
        'temperature': noise('mars_latitude'), 'vegetation': noise('mars_volcanism'),
        'continents': noise('mars_continents'), 'erosion': noise('mars_erosion'), 'depth': 0.0,
        'ridges': noise('mars_canyon'),
        'initial_density_without_jaggedness': solid, 'final_density': solid,
        'vein_toggle': 0.0, 'vein_ridged': 0.0, 'vein_gap': 0.0,
    },
    'spawn_target': [],
    'surface_rule': surface,
})

# ------------------------------------------------------------------ dimension types and dimensions
dim_type = {
    'ultrawarm': False, 'natural': False, 'piglin_safe': False, 'respawn_anchor_works': False, 'bed_works': True,
    'has_raids': False, 'has_skylight': True, 'has_ceiling': False, 'coordinate_scale': 1.0, 'ambient_light': 0.0,
    'logical_height': 384, 'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': -64, 'height': 384,
    'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0,
}
write('dimension_type/mars.json', dict(dim_type, effects='starhaven:mars'))
write('dimension_type/mars_orbit.json', dict(dim_type, effects='starhaven:mars_orbit'))
write('dimension/mars.json', {
    'type': 'starhaven:mars',
    'generator': {'type': 'minecraft:noise', 'settings': 'starhaven:mars', 'biome_source': {
        'type': 'starhaven:mars', 'plains': 'starhaven:mars_plains', 'canyons': 'starhaven:mars_canyons',
        'highlands': 'starhaven:mars_highlands', 'polar': 'starhaven:mars_polar',
        'volcanic': 'starhaven:mars_volcanic', 'basin': 'starhaven:mars_dust_basin'}},
})
write('dimension/mars_orbit.json', {
    'type': 'starhaven:mars_orbit',
    # Stage 7C: the void noise generator of the other staging orbits (a flat void never decorates, and the orbit's small
    # derelict satellites are a feature); an existing world's level.dat takes this definition on loading
    'generator': {'type': 'minecraft:noise', 'settings': 'starhaven:orbit_void',
                  'biome_source': {'type': 'minecraft:fixed', 'biome': 'starhaven:mars_orbit'}},
})


# ------------------------------------------------------------------ ores and features
def ore(name, targets, state, size, air=0.0):
    write(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {
        'size': size, 'discard_chance_on_air_exposure': air,
        'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': t}, 'state': {'Name': state}}
                    for t in targets]}})


def placed(name, feature, count, lo, hi, rarity=None):
    pl = [{'type': 'minecraft:count', 'count': count}] if count else []
    if rarity:
        pl = [{'type': 'minecraft:rarity_filter', 'chance': rarity}]
    pl += [{'type': 'minecraft:in_square'},
           {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': lo},
                                                         'max_inclusive': {'absolute': hi}}},
           {'type': 'minecraft:biome'}]
    write(f'worldgen/placed_feature/{name}.json', {'feature': f'starhaven:{feature}', 'placement': pl})


ROCK = ['starhaven:mars_rock', 'starhaven:layered_sediment', 'starhaven:mars_basalt']
ore('hematite_ore', ROCK, 'starhaven:hematite_ore', 9)
placed('hematite_ore', 'hematite_ore', 10, -20, 110)
placed('hematite_ore_rich', 'hematite_ore', 14, 20, 140)              # highlands: exposed in the slopes
ore('subsurface_ice', ROCK + ['starhaven:mars_regolith'], 'starhaven:subsurface_ice', 14)
placed('subsurface_ice', 'subsurface_ice', 5, 10, 70)
placed('subsurface_ice_rich', 'subsurface_ice', 12, 20, 90)           # polar and canyon regions
ore('ferric_clay', ['starhaven:mars_dust', 'starhaven:mars_regolith', 'starhaven:layered_sediment'],
    'starhaven:ferric_clay', 24)
placed('ferric_clay', 'ferric_clay', 3, 30, 100)
placed('ferric_clay_rich', 'ferric_clay', 7, 20, 100)
ORE_ORDER = ['hematite_ore', 'hematite_ore_rich', 'subsurface_ice', 'subsurface_ice_rich', 'ferric_clay', 'ferric_clay_rich']
# everyday-resource ores (copper, redstone in mars_rock; table in vanilla_ores.py): every region, after Mars' own
vanilla_ores.write_features('mars', write)
ORE_ORDER += vanilla_ores.feature_ids('mars')
write('worldgen/configured_feature/mars_boulders.json', {'type': 'starhaven:mars_boulders', 'config': {}})
write('worldgen/placed_feature/mars_boulders.json', {'feature': 'starhaven:mars_boulders', 'placement': [
    {'type': 'minecraft:count', 'count': 2}, {'type': 'minecraft:in_square'},
    {'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'}, {'type': 'minecraft:biome'}]})
write('worldgen/configured_feature/mars_site.json', {'type': 'starhaven:mars_site', 'config': {}})
write('worldgen/placed_feature/mars_site.json', {'feature': 'starhaven:mars_site', 'placement': []})


# ------------------------------------------------------------------ carvers (caves, ravines, lava tubes)
def carver(name, kind, probability, y_lo, y_hi, h_mult=(0.7, 1.4), v_mult=(0.8, 1.3), extra=None):
    cfg = {
        'probability': probability,
        'y': {'type': 'minecraft:uniform', 'min_inclusive': {'absolute': y_lo}, 'max_inclusive': {'absolute': y_hi}},
        'lava_level': {'above_bottom': 0},
        'replaceable': '#starhaven:mars_carver_replaceables',
    }
    if kind == 'minecraft:cave':
        cfg.update({'yScale': {'type': 'minecraft:uniform', 'min_inclusive': 0.1, 'max_exclusive': 0.9},
                    'horizontal_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': h_mult[0], 'max_exclusive': h_mult[1]},
                    'vertical_radius_multiplier': {'type': 'minecraft:uniform', 'min_inclusive': v_mult[0], 'max_exclusive': v_mult[1]},
                    'floor_level': {'type': 'minecraft:uniform', 'min_inclusive': -1.0, 'max_exclusive': -0.4}})
    if extra:
        cfg.update(extra)
    write(f'worldgen/configured_carver/{name}.json', {'type': kind, 'config': cfg})


carver('mars_cave', 'minecraft:cave', 0.12, -40, 90)
carver('mars_lava_tube', 'minecraft:cave', 0.22, 30, 90, h_mult=(1.6, 2.6), v_mult=(1.0, 1.6))
carver('mars_ravine', 'minecraft:canyon', 0.015, 20, 70, extra={
    'yScale': 3.0, 'vertical_rotation': {'type': 'minecraft:uniform', 'min_inclusive': -0.125, 'max_exclusive': 0.125},
    'shape': {'distance_factor': {'type': 'minecraft:uniform', 'min_inclusive': 0.75, 'max_exclusive': 1.0},
              'thickness': {'type': 'minecraft:trapezoid', 'min': 0.0, 'max': 6.0, 'plateau': 2.0},
              'width_smoothness': 3,
              'horizontal_radius_factor': {'type': 'minecraft:uniform', 'min_inclusive': 0.75, 'max_exclusive': 1.0},
              'vertical_radius_default_factor': 1.0, 'vertical_radius_center_factor': 0.0}})

os.makedirs(os.path.join(DATA, 'tags/block'), exist_ok=True)
write('tags/block/mars_carver_replaceables.json', {'values': [
    'starhaven:mars_rock', 'starhaven:mars_regolith', 'starhaven:mars_dust', 'starhaven:layered_sediment',
    'starhaven:mars_basalt', 'starhaven:volcanic_cinder', 'starhaven:ferric_clay', 'starhaven:hematite_ore',
    'starhaven:subsurface_ice', 'starhaven:polar_ice']})

# ------------------------------------------------------------------ biomes
REGIONS = {
    # id: (fog colour, sky colour, ores, decorations, carvers)
    'mars_plains': (0xD49A6A, 0xC9895A, ['hematite_ore', 'subsurface_ice', 'ferric_clay'], ['mars_boulders'],
                    ['mars_cave', 'mars_ravine']),
    'mars_canyons': (0xCC9466, 0xC08254, ['hematite_ore', 'subsurface_ice_rich', 'ferric_clay_rich'], [],
                     ['mars_cave']),
    'mars_highlands': (0xC98F62, 0xBF8558, ['hematite_ore', 'hematite_ore_rich', 'subsurface_ice'], ['mars_boulders'],
                       ['mars_cave', 'mars_ravine']),
    'mars_polar': (0xE3CDB8, 0xD2AE8E, ['subsurface_ice_rich', 'hematite_ore'], [], ['mars_cave']),
    'mars_volcanic': (0xA87556, 0xA86F4E, ['hematite_ore'], ['mars_boulders'], ['mars_cave', 'mars_lava_tube']),
    'mars_dust_basin': (0xDDA67A, 0xD09566, ['ferric_clay_rich', 'subsurface_ice'], [], ['mars_cave']),
}
for name, (fog, sky, ores, deco, carvers) in REGIONS.items():
    features = [[] for _ in range(11)]
    # One global order for every biome: Minecraft refuses feature lists that disagree between biomes
    # ("Feature order cycle") when it generates the first chunk.
    ores = ores + vanilla_ores.feature_ids('mars')
    features[6] = [f'starhaven:{o}' for o in sorted(ores, key=ORE_ORDER.index)]
    features[9] = [f'starhaven:{d}' for d in deco]
    features[10] = ['starhaven:mars_site']
    write(f'worldgen/biome/{name}.json', {
        'has_precipitation': False, 'temperature': 0.2, 'downfall': 0.0,
        'effects': {'sky_color': sky, 'fog_color': fog, 'water_color': 4159204, 'water_fog_color': 329011,
                    'music': {'sound': 'starhaven:music.mars', 'min_delay': 200, 'max_delay': 900,
                              'replace_current_music': True}},
        'spawners': {}, 'spawn_costs': {},
        'carvers': {'air': [f'starhaven:{c}' for c in carvers]},
        'features': features,
    })
write('worldgen/biome/mars_orbit.json', {
    'has_precipitation': False, 'temperature': 0.8, 'downfall': 0.0,
    'effects': {'sky_color': 0, 'fog_color': 0, 'water_color': 4159204, 'water_fog_color': 329011,
                'music': {'sound': 'starhaven:music.orbit', 'min_delay': 200, 'max_delay': 900,
                          'replace_current_music': True}},
    'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': [[] for _ in range(11)],
})
print('Mars datapack written')
