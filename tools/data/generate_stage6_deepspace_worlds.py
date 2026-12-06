#!/usr/bin/env python3
"""Writes the Stage 6H datapack: the deep-space places. Five void dimensions (orbit-like: the orbit_void noise settings,
one biome each, fixed time), their biomes with the single site feature (starhaven:deep_space_site, built by
com.starhaven.deepspace.DeepSpaceSites), block loot tables, block tags and the site loot tables
(starhaven:chests/deep_space/<name>). All English text is in generate_stage6_deepspace_data.py.

Run: python3 tools/data/generate_stage6_deepspace_worlds.py      (idempotent; only writes deep-space files and adds
deep-space tag values)

Feature order: every deep-space biome lists only deep_space_site (step 10), used by no other biome, so no feature-order
cycle is possible. Music: the Stage 6 audio pools music.derelict (wrecks, the station) and music.deep_space (nebula, black
hole); the site ambience comes from client.audio.AudioHooks (keywords in the dimension ids).
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
R = 'starhaven:'

# place -> (fixed time, ambient light, music)
PLACES = {
    'derelict_field': (6000, 0.0, 'music.derelict'),
    'abandoned_station': (6000, 0.0, 'music.derelict'),
    'elysian_derelict': (6000, 0.0, 'music.derelict'),
    'ember_nebula': (6000, 0.04, 'music.deep_space'),
    'erebus_black_hole': (6000, 0.0, 'music.deep_space'),
}


def write(rel, obj, base=DATA):
    path = os.path.join(base, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def dim_type(name, fixed_time, ambient):
    return {'fixed_time': fixed_time, 'ultrawarm': False, 'natural': False, 'piglin_safe': False,
            'respawn_anchor_works': False, 'bed_works': True, 'has_raids': False, 'has_skylight': True, 'has_ceiling': False,
            'coordinate_scale': 1.0, 'ambient_light': ambient, 'logical_height': 384,
            'infiniburn': '#minecraft:infiniburn_overworld', 'min_y': -64, 'height': 384, 'monster_spawn_light_level': 0,
            'monster_spawn_block_light_limit': 0, 'effects': R + name}


def biome(music):
    feats = [[] for _ in range(11)]
    feats[10] = [R + 'deep_space_site']
    return {'has_precipitation': False, 'temperature': 0.5, 'downfall': 0.0,
            'effects': {'sky_color': 0, 'fog_color': 0, 'water_color': 4159204, 'water_fog_color': 329011,
                        'music': {'sound': R + music, 'min_delay': 300, 'max_delay': 1200, 'replace_current_music': True}},
            'spawners': {}, 'spawn_costs': {}, 'carvers': {}, 'features': feats}


def worlds():
    write('worldgen/configured_feature/deep_space_site.json', {'type': R + 'deep_space_site', 'config': {}})
    write('worldgen/placed_feature/deep_space_site.json', {'feature': R + 'deep_space_site', 'placement': []})
    for name, (time, ambient, music) in PLACES.items():
        write(f'worldgen/biome/{name}.json', biome(music))
        write(f'dimension_type/{name}.json', dim_type(name, time, ambient))
        write(f'dimension/{name}.json', {'type': R + name, 'generator': {
            'type': 'minecraft:noise', 'settings': R + 'orbit_void',
            'biome_source': {'type': 'minecraft:fixed', 'biome': R + name}}})


# ================================================================== blocks
SELF_DROP = ['derelict_hull', 'scorched_hull', 'livery_hull', 'rusted_grating', 'emergency_light', 'dead_console',
             'broken_machinery', 'cryo_pod', 'weathered_panel', 'weathered_floor', 'ember_rock', 'nebula_gas_collector',
             'horizon_array']
SILK_ONLY = ['cracked_viewport']
PICKAXE = SELF_DROP + ['arc_conduit']
NEEDS_STONE = ['ember_rock']
POWER = ['nebula_gas_collector', 'horizon_array']

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}


def self_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def silk_only(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + name}], 'conditions': [SILK]}]}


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
    # a broken conduit taken apart: salvage
    write('loot_table/blocks/arc_conduit.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': R + 'salvaged_components', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': 1, 'max': 3}}]}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    add_tag('tags/block/mineable/pickaxe.json', [R + b for b in PICKAXE])
    add_tag('tags/block/needs_stone_tool.json', [R + b for b in NEEDS_STONE])
    add_tag('tags/block/power_conductors.json', [R + b for b in POWER], DATA)


# ================================================================== site loot
def entry(item, weight, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': item if ':' in item else R + item, 'weight': weight}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


def table(first, rolls, supplies):
    pools = []
    if first:
        pools.append({'rolls': 1, 'bonus_rolls': 0, 'entries': first})
    pools.append({'rolls': {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'bonus_rolls': 0, 'entries': supplies})
    return {'type': 'minecraft:chest', 'pools': pools}


LOOT = {
    # the freighter's bridge: its flight recorder (research: Derelict Salvage), and what the crew left
    'derelict_bridge': table([entry('flight_recorder', 1)], (2, 4), [
        entry('oxygen_candle', 6), entry('circuit_board', 6, 1, 3), entry('salvaged_components', 8, 2, 5),
        entry('photonic_crystal', 2), entry('energy_cell', 2)]),
    'derelict_crew': table(None, (3, 5), [
        entry('space_ration', 8, 1, 3), entry('oxygen_candle', 6), entry('salvaged_components', 6, 1, 3),
        entry('suit_helmet_lamp', 1), entry('repair_kit', 2), entry('jetpack', 1)]),
    # bulk cargo: metals, the line's trade
    'derelict_cargo': table(None, (3, 6), [
        entry('titanium_ingot', 10, 2, 6), entry('minecraft:iron_ingot', 8, 4, 10), entry('minecraft:copper_ingot', 8, 4, 10),
        entry('iridium_ingot', 3, 1, 2), entry('raw_iridium', 3, 1, 3), entry('structural_panel', 6, 2, 4),
        entry('salvaged_components', 8, 2, 6), entry('fuel_canister', 3, 1, 2), entry('conductive_alloy', 4, 1, 3),
        entry('minecraft:gold_ingot', 3, 1, 3)]),
    'derelict_engineering': table(None, (3, 5), [
        entry('salvaged_components', 10, 3, 8), entry('energy_cell', 4), entry('circuit_board', 6, 1, 3),
        entry('superconductor', 3, 1, 2), entry('rocket_engine', 1), entry('conductive_alloy', 5, 1, 2), entry('repair_kit', 3)]),
    # the survey ship's labs: its flight recorder and instruments
    'derelict_science': table([entry('flight_recorder', 1)], (2, 4), [
        entry('photonic_crystal', 5, 1, 2), entry('sample_canister', 6, 1, 3), entry('circuit_board', 5, 1, 2),
        entry('superconductor', 2), entry('advanced_polymer', 2), entry('oxygen_candle', 4)]),
    # the ark's vault: its core sample and every crop of Earth
    'ark_seed_vault': table([entry('ark_seed_core', 1)], (4, 6), [
        entry('minecraft:wheat_seeds', 8, 4, 12), entry('minecraft:carrot', 6, 2, 6), entry('minecraft:potato', 6, 2, 6),
        entry('minecraft:beetroot_seeds', 6, 4, 10), entry('minecraft:melon_seeds', 4, 2, 6), entry('minecraft:pumpkin_seeds', 4, 2, 6),
        entry('minecraft:sweet_berries', 4, 2, 5), entry('minecraft:cocoa_beans', 2, 2, 4), entry('minecraft:sugar_cane', 3, 2, 4),
        entry('minecraft:bone_meal', 5, 3, 8), entry('minecraft:oak_sapling', 3, 1, 3), entry('minecraft:bamboo', 2, 1, 3)]),
    'ark_stores': table(None, (3, 5), [
        entry('space_ration', 8, 2, 4), entry('oxygen_candle', 6), entry('water_canister', 3), entry('minecraft:bone_meal', 5, 2, 6),
        entry('salvaged_components', 5, 2, 4), entry('hydroponic_tray', 2)]),
    # Threshold Station
    'station_archive': table([entry('station_archive', 1)], (2, 4), [
        entry('photonic_crystal', 5, 1, 2), entry('circuit_board', 6, 2, 4), entry('superconductor', 3), entry('energy_cell', 3),
        entry('sample_canister', 4, 1, 2)]),
    'station_reactor': table(None, (3, 5), [
        entry('iridium_ingot', 6, 1, 3), entry('superconductor', 5, 1, 2), entry('energy_cell', 5, 1, 2),
        entry('conductive_alloy', 6, 2, 4), entry('salvaged_components', 6, 2, 6)]),
    'station_engineering': table(None, (3, 5), [
        entry('salvaged_components', 8, 3, 8), entry('circuit_board', 6, 1, 3), entry('battery', 4), entry('energy_cell', 3),
        entry('power_cable', 5, 4, 12), entry('conductive_alloy', 5, 1, 3)]),
    'station_stores': table(None, (3, 5), [
        entry('oxygen_candle', 8, 1, 2), entry('space_ration', 8, 2, 4), entry('structural_panel', 6, 2, 4), entry('repair_kit', 3),
        entry('suit_helmet_lamp', 1), entry('water_canister', 3)]),
    # Erebus Watch: two crystals so the Horizon Array can start on the first visit
    'erebus_watch': table([entry('photonic_crystal', 1, 2, 2)], (3, 5), [
        entry('photonic_crystal', 6, 1, 2), entry('oxygen_candle', 8, 1, 2), entry('energy_cell', 4), entry('space_ration', 6, 2, 4),
        entry('superconductor', 3), entry('circuit_board', 5, 1, 2)]),
    # the Cinder Rig: empty canisters for the collector
    'nebula_rig': table([entry('sample_canister', 1, 4, 4)], (2, 4), [
        entry('nebular_gas', 4, 1, 2), entry('superconductor', 3), entry('oxygen_candle', 6), entry('titanium_ingot', 6, 2, 4),
        entry('salvaged_components', 6, 2, 4), entry('fuel_canister', 2)]),
}


def loot():
    for name, t in LOOT.items():
        write(f'loot_table/chests/deep_space/{name}.json', t)


def main():
    worlds()
    blocks()
    loot()
    print(f'Deep space: {len(PLACES)} dimensions and biomes, {len(SELF_DROP) + len(SILK_ONLY) + 1} block loot tables, '
          f'{len(LOOT)} site loot tables')


if __name__ == '__main__':
    main()
