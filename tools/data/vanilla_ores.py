"""The everyday-resource ores of the Starhaven worlds: one shared table, imported by the world generators
(generate_mars_data.py, generate_stage4_worlds.py, generate_stage5_worlds.py), by generate_ore_data.py (blocks'
loot, tags, recipes, text and the Moon's features) and by tools/art/generate_textures_ores.py (textures).

Each world has one to three ore blocks (three only on the industrial worlds Ferrus and Infernum) set in its own host stone that drop the ordinary vanilla item. Ids are
<prefix>_<mineral>_ore and are a contract (never rename). The Java side (com.starhaven.world.WorldOres) lists the
same ids in the same order; GameTest OreGameTests checks that both agree with the datapack.

Vein sizes and counts follow vanilla's overworld (coal/iron/copper common, gold/redstone/lapis less so, diamond and
emerald rare; runOreCheck measures the blocks per chunk on a real server), with heights chosen for each world's terrain: Europa's only in the vent rock of the sea floor (below
y 24), the belt's inside the asteroids, Aetheris' inside the floating islands. Features only run in newly generated
chunks; existing worlds need no migration.
"""

# mineral -> (vanilla drop, min count, max count, xp min, xp max, tool tier, loot formula)
MINERALS = {
    'iron': ('minecraft:raw_iron', 1, 1, 0, 0, 'stone', 'ore_drops'),
    'copper': ('minecraft:raw_copper', 2, 5, 0, 0, 'stone', 'ore_drops'),
    'gold': ('minecraft:raw_gold', 1, 1, 0, 0, 'iron', 'ore_drops'),
    'redstone': ('minecraft:redstone', 4, 5, 1, 5, 'iron', 'uniform_bonus_count'),
    'lapis': ('minecraft:lapis_lazuli', 4, 9, 2, 5, 'stone', 'ore_drops'),
    'coal': ('minecraft:coal', 1, 1, 0, 2, 'wood', 'ore_drops'),
    'diamond': ('minecraft:diamond', 1, 1, 3, 7, 'iron', 'ore_drops'),
    'emerald': ('minecraft:emerald', 1, 1, 3, 7, 'iron', 'ore_drops'),
}

# vanilla smelting results of the ore blocks (silk-touched ores smelt like vanilla's own)
SMELT = {
    'iron': ('minecraft:iron_ingot', 0.7), 'copper': ('minecraft:copper_ingot', 0.7), 'gold': ('minecraft:gold_ingot', 1.0),
    'redstone': ('minecraft:redstone', 0.7), 'lapis': ('minecraft:lapis_lazuli', 0.2), 'coal': ('minecraft:coal', 0.1),
    'diamond': ('minecraft:diamond', 1.0), 'emerald': ('minecraft:emerald', 1.0),
}

# world (dimension id) -> block id prefix, display name, host block, [(mineral, vein size, count, min y, max y)]
WORLDS = {
    'moon': ('moon', 'Moon', 'lunar_rock', [('iron', 9, 12, -48, 64), ('copper', 10, 10, -32, 72)]),
    'mars': ('mars', 'Mars', 'mars_rock', [('copper', 10, 12, -32, 96), ('redstone', 8, 6, -60, 20)]),
    'mercury': ('mercury', 'Mercury', 'mercury_rock', [('gold', 9, 3, -60, 32), ('iron', 9, 12, -40, 80)]),
    'venus': ('venus', 'Venus', 'venus_basalt', [('gold', 9, 3, -60, 40), ('redstone', 8, 5, -60, 24)]),
    'asteroid_belt': ('asteroid', 'Asteroid', None, [('diamond', 5, 12, 10, 230), ('gold', 9, 30, 10, 230)]),
    'europa': ('europa', 'Europa', 'vent_rock', [('lapis', 7, 3, -60, 22), ('copper', 10, 12, -60, 22)]),
    'titan': ('titan', 'Titan', 'titan_bedrock_ice', [('coal', 17, 10, -40, 100)]),
    'enceladus': ('enceladus', 'Enceladus', 'enceladus_ice', [('emerald', 3, 5, -40, 90)]),
    'viridia': ('viridia', 'Viridia', 'viridia_stone', [('coal', 17, 10, -20, 128), ('emerald', 3, 8, -16, 160)]),
    'neridia': ('neridia', 'Neridia', 'neridia_basalt', [('lapis', 7, 3, -60, 32), ('copper', 10, 12, -60, 60)]),
    'aetheris': ('aetheris', 'Aetheris', 'skystone', [('diamond', 5, 10, 40, 170)]),
    'vulkar': ('vulkar', 'Vulkar', 'vulkar_basalt', [('gold', 9, 3, -60, 40), ('redstone', 8, 5, -60, 24)]),
    # Stage 6E: Elysian. Zephyria's veins run through the ground and the floating landmasses alike (most attempts
    # land in the open air between the levels, hence the many); Aurora's lapis lies deep, its emeralds in the hills;
    # Pelagia's copper and gold are in the volcanic tuff under the reefs and inside the islands.
    'zephyria': ('zephyria', 'Zephyria', 'zephyr_stone', [('coal', 17, 14, -20, 170), ('copper', 10, 16, -40, 160)]),
    'aurora': ('aurora', 'Aurora', 'aurora_stone', [('emerald', 3, 8, -16, 140), ('lapis', 7, 4, -60, 48)]),
    'pelagia': ('pelagia', 'Pelagia', 'pelagia_tuff', [('copper', 10, 12, -60, 70), ('gold', 9, 4, -60, 60)]),
    # ---- Stage 6F: the Obsidian system (industrial worlds: richer veins than anywhere at home) ----
    # Ferrus, the metallic world: iron everywhere (the most of any world), copper, and gold deep in the caverns
    'ferrus': ('ferrus', 'Ferrus', 'ferrus_rock', [('iron', 10, 22, -60, 140), ('copper', 10, 14, -40, 110),
                                                   ('gold', 9, 6, -60, 30)]),
    # Tempest, the storm world: redstone in quantity (the conductive crust), and copper
    'tempest': ('tempest', 'Tempest', 'tempest_stone', [('redstone', 8, 12, -60, 60), ('copper', 10, 14, -40, 100)]),
    # Infernum, the furnace world: gold, diamonds (deep, near the magma) and redstone
    'infernum': ('infernum', 'Infernum', 'infernum_basalt', [('gold', 9, 6, -60, 60), ('diamond', 5, 6, -60, 0),
                                                            ('redstone', 8, 7, -60, 30)]),
    # ---- Stage 6G: Nyx (generate_stage6_nyx_worlds.py). Noctis: a forest world rich in coal, lapis in the deep rock;
    # Glacius: iron under the ice (the rock begins below y 30), rare emerald deep down; Umbra: diamonds and redstone in
    # the dark stone, diamond rarer than in the asteroid belt.
    'noctis': ('noctis', 'Noctis', 'noctis_stone', [('lapis', 7, 3, -60, 50), ('coal', 17, 12, 0, 128)]),
    'glacius': ('glacius', 'Glacius', 'glacius_rock', [('iron', 9, 14, -60, 60), ('emerald', 3, 6, -50, 30)]),
    'umbra': ('umbra', 'Umbra', 'umbra_stone', [('diamond', 5, 2, -60, 30), ('redstone', 8, 5, -60, 40)]),
}
# The belt's two ores sit in different rock: diamonds in the dark carbonaceous asteroid rock, gold in the
# nickel-iron of the metallic asteroids (sparse, hence the many attempts: most land in rock or empty space).
BELT_HOSTS = {'diamond': 'asteroid_rock', 'gold': 'metallic_asteroid'}

# texture used as the background of each host (vulkar_basalt has separate top/side faces)
HOST_TEXTURE = {'vulkar_basalt': 'vulkar_basalt_side', 'infernum_basalt': 'infernum_basalt_side'}

# Halcyon worlds (their ores go into the Halcyon creative tab)
HALCYON = {'viridia', 'neridia', 'aetheris', 'vulkar'}
# Elysian worlds (their ores go into the Elysian creative tab)
ELYSIAN = {'zephyria', 'aurora', 'pelagia'}
# Obsidian worlds (Stage 6F: their ores go into the Obsidian creative tab)
OBSIDIAN = {'ferrus', 'tempest', 'infernum'}
# Stage 6G: Nyx worlds (their ores go into the Nyx creative tab)
NYX = {'noctis', 'glacius', 'umbra'}

MINERAL_NAMES = {'iron': 'Iron', 'copper': 'Copper', 'gold': 'Gold', 'redstone': 'Redstone', 'lapis': 'Lapis',
                 'coal': 'Coal', 'diamond': 'Diamond', 'emerald': 'Emerald'}


def host_of(world, mineral):
    host = WORLDS[world][2]
    return BELT_HOSTS[mineral] if host is None else host


def ores(world=None):
    """[(world, block id, mineral, host, size, count, lo, hi)] in the one global order (world order, then table order)."""
    out = []
    for w, (prefix, _, _, veins) in WORLDS.items():
        if world is not None and w != world:
            continue
        for mineral, size, count, lo, hi in veins:
            out.append((w, f'{prefix}_{mineral}_ore', mineral, host_of(w, mineral), size, count, lo, hi))
    return out


def feature_ids(world):
    """The placed-feature ids of a world's ores, in order (each id is used by that world only)."""
    return [o[1] for o in ores(world)]


def write_features(world, write):
    """Writes the configured + placed ore features of one world with the given write(rel_path, obj) function."""
    for _, name, mineral, host, size, count, lo, hi in ores(world):
        write(f'worldgen/configured_feature/{name}.json', {'type': 'minecraft:ore', 'config': {
            'size': size, 'discard_chance_on_air_exposure': 0.0,
            'targets': [{'target': {'predicate_type': 'minecraft:block_match', 'block': f'starhaven:{host}'},
                         'state': {'Name': f'starhaven:{name}'}}]}})
        write(f'worldgen/placed_feature/{name}.json', {'feature': f'starhaven:{name}', 'placement': [
            {'type': 'minecraft:count', 'count': count}, {'type': 'minecraft:in_square'},
            {'type': 'minecraft:height_range', 'height': {'type': 'minecraft:uniform',
                                                          'min_inclusive': {'absolute': lo},
                                                          'max_inclusive': {'absolute': hi}}},
            {'type': 'minecraft:biome'}]})
