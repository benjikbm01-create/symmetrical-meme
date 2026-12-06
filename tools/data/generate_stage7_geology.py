#!/usr/bin/env python3
"""Stage 7C geology (workstream 7C, planetary purposes): the per-world landforms built by the five data-configured
features of com.starhaven.geology.GeologyFeatures (mineral chambers, spire clusters, natural arches, fissures, mineral
deposits), Enceladus' plume frost and the small derelict satellites of the staging orbits.

Writes, for every entry of FEATURES below:
  data/starhaven/worldgen/configured_feature/<id>.json   the feature and its world's blocks
  data/starhaven/worldgen/placed_feature/<id>.json       rarity_filter (1 in N chunks), in_square, biome
and the Java table src/main/java/com/starhaven/geology/GeologyTable.java (which biomes carry which feature, in which
generation step, in one global order: com.starhaven.geology.GeologyWorldgen adds them through Fabric's biome API, so the
biome JSON files written by the older generators stay untouched and the feature order stays the same in every biome).

Rules kept here:
  * a feature only replaces the world's own rock, ice and soil (the 'rock' lists): vanilla-resource ores and the older
    special ores are never cut, so their counts do not change (runOreCheck);
  * fissures run in LOCAL_MODIFICATIONS (before any ore), deposits at the end of UNDERGROUND_ORES (after the older ores,
    replacing only rock), chambers in UNDERGROUND_DECORATION (after the ores: a vein inside one is kept with a coat of
    rock, so no ore is cut), spires/arches/frost at the end of VEGETAL_DECORATION (on top);
  * ordinary orbits get no ore: only a rare small wreck (salvage in a barrel), never floating veins;
  * features run only in newly generated chunks: nothing existing is changed and no migration is needed.

Run: python3 tools/data/generate_stage7_geology.py   (idempotent)
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src/main/resources/data/starhaven')
JAVA = os.path.join(ROOT, 'src/main/java/com/starhaven/geology/GeologyTable.java')

LOCAL, ORES, VEGETAL = 'LOCAL_MODIFICATIONS', 'UNDERGROUND_ORES', 'VEGETAL_DECORATION'
CAVES = 'UNDERGROUND_DECORATION'   # chambers: after the ores, which they keep (see GeologyFeatures.chamber)


def s(name, **props):
    """A block state."""
    st = {'Name': name if ':' in name else f'starhaven:{name}'}
    if props:
        st['Properties'] = {k: str(v).lower() for k, v in props.items()}
    return st


AIR = {'Name': 'minecraft:air'}
WATER = {'Name': 'minecraft:water', 'Properties': {'level': '0'}}
LAVA = {'Name': 'minecraft:lava', 'Properties': {'level': '0'}}


def ids(*names):
    return [n if ':' in n else f'starhaven:{n}' for n in names]


# the world's own rock, ice and soil (what a feature may replace); vanilla-resource ores and special ores are absent
ROCK = {
    'moon': ids('lunar_rock', 'lunar_basalt', 'lunar_regolith', 'anorthosite'),
    'mars': ids('mars_rock', 'layered_sediment', 'mars_basalt', 'mars_dust', 'mars_regolith', 'volcanic_cinder'),
    'mars_polar': ids('mars_rock', 'layered_sediment', 'mars_regolith', 'mars_dust', 'polar_ice'),
    'mercury': ids('mercury_rock', 'mercury_regolith', 'mercury_hollows'),
    'venus': ids('venus_basalt', 'venus_regolith', 'venus_tessera'),
    'titan': ids('titan_bedrock_ice', 'titan_pebbles', 'tholin_sand'),
    'enceladus': ids('enceladus_ice', 'enceladus_snow', 'tiger_stripe_ice'),
    'europa': ids('europa_ice', 'europa_chaos_ice', 'europa_frost'),
    'glacius': ids('glacius_rock', 'glacial_ice', 'deep_ice', 'rime_snow'),
    'umbra': ids('umbra_stone', 'umbra_regolith'),
    'vulkar': ids('vulkar_basalt', 'vulkar_ash'),
}
GROUND = {
    'mars': ids('mars_dust', 'mars_regolith', 'mars_rock', 'layered_sediment', 'mars_basalt'),
    'titan': ids('tholin_sand', 'titan_pebbles', 'titan_bedrock_ice'),
    'enceladus': ids('enceladus_snow', 'enceladus_ice'),
    'europa': ids('europa_ice', 'europa_chaos_ice', 'europa_frost'),
    'vulkar': ids('vulkar_basalt', 'vulkar_ash'),
}

MARS_ALL = ['mars_canyons', 'mars_dust_basin', 'mars_highlands', 'mars_plains', 'mars_polar', 'mars_volcanic']
GLACIUS = ['glacius_frozen_plains', 'glacius_geothermal_vale', 'glacius_ice_peaks']
UMBRA = ['umbra_drift_fields', 'umbra_rift_valleys', 'umbra_shadow_plains']
VULKAR = ['vulkar_ash_wastes', 'vulkar_basalt_plains']


def chamber(world, lining, crystal, ore, fluid, r, y, elongation, skylight, crystal_chance, ore_chance):
    return ('mineral_chamber', {
        'replace': ROCK[world], 'lining': lining, 'crystal': crystal, 'ore': ore, 'fluid': fluid,
        'min_radius': r[0], 'max_radius': r[1], 'min_y': y[0], 'max_y': y[1], 'elongation': elongation,
        'skylight': skylight, 'crystal_chance': crystal_chance, 'ore_chance': ore_chance})


def spires(world, body, band, cap, h, count, spread, taper, base, band_every=0, cap_radius=0, lean=0.0):
    return ('spire_cluster', {
        'ground': GROUND[world], 'body': body, 'band': band, 'cap': cap, 'min_height': h[0], 'max_height': h[1],
        'count': count, 'spread': spread, 'taper': taper, 'base_radius': base, 'band_every': band_every,
        'cap_radius': cap_radius, 'lean': lean})


def arch(world, body, band, span, thickness):
    return ('natural_arch', {'ground': GROUND[world], 'body': body, 'band': band, 'min_span': span[0],
                             'max_span': span[1], 'thickness': thickness})


def fissure(world, wall, crust, fluid, mineral, length, depth, mineral_chance, crust_chance):
    return ('fissure', {'ground': ROCK[world], 'wall': wall, 'crust': crust, 'fluid': fluid, 'mineral': mineral,
                        'min_length': length[0], 'max_length': length[1], 'depth': depth,
                        'mineral_chance': mineral_chance, 'crust_chance': crust_chance})


def deposit(world, ore, accent, size, outcrop, density, y=(0, 0)):
    return ('mineral_deposit', {'replace': ROCK[world], 'ore': ore, 'accent': accent, 'min_size': size[0],
                                'max_size': size[1], 'min_y': y[0], 'max_y': y[1], 'outcrop': outcrop, 'density': density})


def wreck(orbit, accent):
    return ('orbital_wreck', {'loot_table': f'starhaven:chests/orbital_wreck_{orbit}', 'accent': accent})


# id -> (world, step, biomes, 1-in-N chunks, (feature type, config), description for the docs)
FEATURES = {
    # ---- the Moon: lava tubes with skylight pits (shelter from radiation; ilmenite and ice in the walls) and mare outcrops
    'geo_moon_lava_tube': ('moon', CAVES, ['lunar_surface'], 8, chamber(   # player feedback: titanium in caves, not on the surface
        'moon', s('lunar_basalt'), s('lunar_ice'), s('ilmenite_ore'), AIR, (6, 9), (0, 55), 2.2, 0.6, 0.035, 0.12),
        'lava tube: a long basalt tunnel, often with a skylight pit; lunar ice and ilmenite in its walls'),
    'geo_moon_ilmenite_outcrop': ('moon', ORES, ['lunar_surface'], 48, deposit(   # rare: surface titanium is a lucky find
        'moon', s('ilmenite_ore'), s('lunar_basalt'), (2, 4), True, 0.3), 'ilmenite outcrop: a mare basalt mound rich in ilmenite'),
    # ---- Mars: hoodoos and arches in the sediments, hematite beds, glacier caves under the poles
    'geo_mars_hoodoos': ('mars', VEGETAL, ['mars_dust_basin', 'mars_canyons', 'mars_plains'], 5, spires(
        'mars', s('layered_sediment'), s('mars_rock'), s('mars_basalt'), (4, 12), 6, 5, 0.3, 1.3, band_every=2,
        cap_radius=1, lean=0.15), 'hoodoos: banded sediment pillars under basalt caprock'),
    'geo_mars_arch': ('mars', VEGETAL, ['mars_canyons', 'mars_plains', 'mars_highlands'], 16, arch(
        'mars', s('mars_rock'), s('layered_sediment'), (10, 20), 2.0), 'natural arch of banded rock'),
    'geo_mars_hematite_bed': ('mars', ORES, ['mars_highlands', 'mars_plains', 'mars_canyons'], 8, deposit(
        'mars', s('hematite_ore'), s('layered_sediment'), (3, 5), True, 0.45), 'hematite bed: a concretion-rich outcrop'),
    'geo_mars_glacier_cave': ('mars_polar', CAVES, ['mars_polar'], 6, chamber(
        'mars_polar', s('polar_ice'), s('polar_ice'), s('subsurface_ice'), AIR, (6, 10), (30, 85), 1.6, 0.5, 0.04, 0.08),
        'glacier cave under the polar cap: icicles and subsurface ice'),
    # ---- Mercury: impact-melt glass sheets and bright hollows caverns
    'geo_mercury_melt_sheet': ('mercury', ORES, ['mercury'], 6, deposit(
        'mercury', s('impact_glass'), s('mercury_hollows'), (4, 6), True, 0.6), 'impact-melt sheet: a field of impact glass'),
    'geo_mercury_hollows_cavern': ('mercury', CAVES, ['mercury'], 12, chamber(
        'mercury', s('mercury_hollows'), s('impact_glass'), s('impact_glass'), AIR, (6, 10), (-10, 50), 1.3, 0.45, 0.04, 0.05),
        'hollows cavern: bright volatile-rich rock and impact glass, out of the sun'),
    # ---- Venus: sulfur fumaroles over lava, lava tubes
    'geo_venus_fumarole': ('venus', LOCAL, ['venus_plains', 'venus_tessera'], 5, fissure(
        'venus', s('venus_basalt'), s('sulfur_crust'), LAVA, s('sulfur_crust'), (12, 24), 9, 0.2, 0.3),
        'fumarole fissure: a lava-floored crack crusted with sulfur'),
    'geo_venus_lava_tube': ('venus', CAVES, ['venus_plains', 'venus_tessera'], 14, chamber(
        'venus', s('venus_basalt'), s('sulfur_crust'), s('sulfur_crust'), LAVA, (6, 9), (0, 45), 2.0, 0.35, 0.03, 0.08),
        'lava tube with a live lava pool and sulfur in the walls'),
    # ---- Titan: methane caves, wind-cut ice spires and arches
    'geo_titan_methane_cave': ('titan', CAVES, ['titan'], 10, chamber(
        'titan', s('titan_bedrock_ice'), s('titan_bedrock_ice'), AIR, s('liquid_methane'), (7, 10), (10, 50), 1.5, 0.5, 0.04, 0.0),
        'karst cave in the ice bedrock with an underground methane lake'),
    'geo_titan_ice_spires': ('titan', VEGETAL, ['titan'], 8, spires(
        'titan', s('titan_bedrock_ice'), s('titan_pebbles'), s('titan_bedrock_ice'), (6, 16), 7, 5, 0.55, 1.8,
        band_every=3, lean=0.3), 'wind-cut ice spires'),
    'geo_titan_arch': ('titan', VEGETAL, ['titan'], 18, arch('titan', s('titan_bedrock_ice'), s('titan_pebbles'), (10, 18), 1.8),
                       'ice-bedrock arch'),
    # ---- Enceladus: the subsurface sea in pockets under the ice, penitente fields, ice arches, plume frost
    'geo_enceladus_sea_pocket': ('enceladus', CAVES, ['enceladus'], 7, chamber(
        'enceladus', s('tiger_stripe_ice'), s('plume_crystal_cluster', facing='up'), AIR, WATER, (7, 10), (15, 60), 1.4,
        0.45, 0.05, 0.0), 'subsurface sea pocket: liquid water under the ice, plume crystals on the walls'),
    'geo_enceladus_penitentes': ('enceladus', VEGETAL, ['enceladus'], 3, spires(
        'enceladus', s('enceladus_ice'), s('enceladus_ice'), s('enceladus_snow'), (3, 9), 16, 6, 0.85, 0.8, lean=0.25),
        'penitente field: blades of ice'),
    'geo_enceladus_ice_arch': ('enceladus', VEGETAL, ['enceladus'], 12, arch(
        'enceladus', s('enceladus_ice'), s('tiger_stripe_ice'), (9, 18), 1.7), 'ice arch'),
    'plume_frost': ('enceladus', VEGETAL, ['enceladus'], 1, ('plume_frost', None),
                    'plume frost: plume crystal clusters round each geyser vent'),
    # ---- Europa: penitentes and tilted chaos rafts on the ice shell
    'geo_europa_penitentes': ('europa', VEGETAL, ['europa_surface'], 4, spires(
        'europa', s('europa_ice'), s('europa_ice'), s('europa_frost'), (3, 8), 14, 6, 0.85, 0.8, lean=0.25),
        'penitente field'),
    'geo_europa_chaos_rafts': ('europa', VEGETAL, ['europa_surface'], 6, spires(
        'europa', s('europa_chaos_ice'), s('europa_chaos_ice'), s('europa_frost'), (2, 4), 4, 6, 0.1, 2.5,
        lean=0.6), 'chaos rafts: tilted blocks of stained ice'),
    # ---- Glacius: rime-crystal caverns; Umbra: graviton vaults in the dark stone
    'geo_glacius_crystal_cavern': ('glacius', CAVES, GLACIUS, 12, chamber(
        'glacius', s('deep_ice'), s('rime_crystal'), AIR, AIR, (6, 10), (-30, 40), 1.2, 0.25, 0.04, 0.0),
        'crystal cavern lined with deep ice and rime crystals'),
    'geo_umbra_graviton_vault': ('umbra', CAVES, UMBRA, 16, chamber(
        'umbra', s('umbra_stone'), s('graviton_crystal'), AIR, AIR, (5, 8), (-50, 20), 1.2, 0.0, 0.03, 0.0),
        'graviton vault: a sealed chamber deep in the dark stone, graviton crystals on its walls'),
    # ---- Vulkar: basalt column fields and lava rifts with rhenium in the walls
    'geo_vulkar_basalt_columns': ('vulkar', VEGETAL, VULKAR, 4, spires(
        'vulkar', s('vulkar_basalt'), s('vulkar_basalt'), s('vulkar_basalt'), (3, 10), 12, 3, 0.0, 0.8),
        'basalt columns'),
    'geo_vulkar_rift': ('vulkar', LOCAL, VULKAR, 8, fissure(
        'vulkar', s('vulkar_basalt'), s('vulkar_ash'), LAVA, s('rhenium_ore'), (12, 24), 8, 0.04, 0.35),
        'lava rift with rhenium in its walls'),
    # ---- staging orbits: a rare small derelict satellite (no ore: orbits stay ore-free)
    'wreck_lunar_orbit': ('lunar_orbit', VEGETAL, ['lunar_orbit'], 48, wreck('lunar_orbit', s('weathered_panel')), 'derelict satellite'),
    'wreck_mars_orbit': ('mars_orbit', VEGETAL, ['mars_orbit'], 48, wreck('mars_orbit', s('scorched_hull')), 'derelict satellite'),
    'wreck_halcyon_orbit': ('halcyon_orbit', VEGETAL, ['halcyon_orbit'], 48, wreck('halcyon_orbit', s('weathered_panel')), 'derelict satellite'),
    'wreck_elysian_orbit': ('elysian_orbit', VEGETAL, ['elysian_orbit'], 48, wreck('elysian_orbit', s('livery_hull')), 'derelict satellite'),
    'wreck_obsidian_orbit': ('obsidian_orbit', VEGETAL, ['obsidian_orbit'], 48, wreck('obsidian_orbit', s('scorched_hull')), 'derelict satellite'),
    'wreck_nyx_orbit': ('nyx_orbit', VEGETAL, ['nyx_orbit'], 48, wreck('nyx_orbit', s('derelict_hull')), 'derelict satellite'),
}

# what each orbit's wreck holds besides the common salvage (see docs/spoilers/STAGE7_SPOILERS.md)
WRECK_EXTRA = {
    'lunar_orbit': 'starhaven:raw_ilmenite', 'mars_orbit': 'starhaven:raw_hematite', 'halcyon_orbit': 'starhaven:aether_crystal',
    'elysian_orbit': 'starhaven:windglass_shard', 'obsidian_orbit': 'starhaven:raw_ferrite', 'nyx_orbit': 'starhaven:cryo_crystal',
}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def loot(orbit):
    def item(name, lo, hi, weight=1):
        e = {'type': 'minecraft:item', 'name': name, 'weight': weight}
        if hi > 1 or lo != 1:
            e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
        return e
    return {'type': 'minecraft:chest', 'pools': [
        {'rolls': {'type': 'minecraft:uniform', 'min': 2, 'max': 3}, 'entries': [
            item('starhaven:salvaged_components', 2, 5, 4), item('starhaven:circuit_board', 1, 2, 2),
            item('starhaven:lunar_ice_crystal', 1, 3, 2), item('starhaven:titanium_ingot', 1, 2, 2),
            item('starhaven:photovoltaic_wafer', 1, 1, 1)]},
        {'rolls': 1, 'entries': [item(WRECK_EXTRA[orbit], 1, 3, 3), item('starhaven:helium3_cell', 1, 2, 1)]},
    ]}


def java_table():
    lines = []
    for fid, (world, step, biomes, _n, _f, _d) in FEATURES.items():
        bl = ', '.join(f'"{b}"' for b in biomes)
        dim = 'mars' if world == 'mars_polar' else world
        lines.append(f'        new Entry("{fid}", "{dim}", GenerationStep.Decoration.{step}, List.of({bl})),')
    body = '\n'.join(lines)
    return f'''package com.starhaven.geology;

import net.minecraft.world.level.levelgen.GenerationStep;

import java.util.List;

/**
 * GENERATED by tools/data/generate_stage7_geology.py — do not edit by hand. Which biomes carry which Stage 7C feature,
 * in which generation step, in the one global order every biome uses ({{@link GeologyWorldgen}}).
 */
public final class GeologyTable {{

    /** A placed feature {{@code starhaven:<id>}} of a dimension, added to the listed {{@code starhaven:<biome>}} biomes. */
    public record Entry(String id, String dimension, GenerationStep.Decoration step, List<String> biomes) {{}}

    public static final List<Entry> ALL = List.of(
{body[:-1]}
    );

    private GeologyTable() {{}}
}}
'''


def main():
    for fid, (world, step, biomes, n, (ftype, cfg), _d) in FEATURES.items():
        conf = {'type': f'starhaven:{ftype}', 'config': cfg if cfg is not None else {}}
        write(os.path.join(DATA, 'worldgen/configured_feature', fid + '.json'), conf)
        placement = []
        if n > 1:
            placement.append({'type': 'minecraft:rarity_filter', 'chance': n})
        placement.append({'type': 'minecraft:in_square'})
        # surface features check the biome at the surface (Europa's biomes are layered: the ocean lies under the shell)
        if ftype in ('spire_cluster', 'natural_arch', 'plume_frost') or (ftype == 'mineral_deposit' and cfg['outcrop']):
            placement.append({'type': 'minecraft:heightmap', 'heightmap': 'WORLD_SURFACE_WG'})
        placement.append({'type': 'minecraft:biome'})
        write(os.path.join(DATA, 'worldgen/placed_feature', fid + '.json'), {'feature': f'starhaven:{fid}', 'placement': placement})
    for orbit in WRECK_EXTRA:
        write(os.path.join(DATA, 'loot_table/chests', f'orbital_wreck_{orbit}.json'), loot(orbit))
    with open(JAVA, 'w', encoding='utf-8') as f:
        f.write(java_table())
    worlds = sorted({w for w, *_ in FEATURES.values()})
    print(f'Stage 7C geology: {len(FEATURES)} features on {len(worlds)} worlds/orbits, {len(WRECK_EXTRA)} wreck loot tables, GeologyTable.java')


if __name__ == '__main__':
    main()
