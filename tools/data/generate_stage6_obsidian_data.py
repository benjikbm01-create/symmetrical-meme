#!/usr/bin/env python3
"""Stage 6F Obsidian data: blockstates and block/item models of every Obsidian block and item, advancements (the
"obsidian" branch), the PDA handbook chapters (merged into handbook_en.json, then handbook.json is rewritten) and every
English text of the system (merged into en_us.json; existing keys keep their place, new keys are appended).

Run after generate_stage6_obsidian_worlds.py:  python3 tools/data/generate_stage6_obsidian_data.py   (idempotent)
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import extra_states  # noqa: E402  (Stage 7J: block-state properties added later, e.g. the harvester's charge)

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
HANDBOOK = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'handbook_en.json')
R = 'starhaven:'

CUBE = ['rust_sand', 'ferrus_rock', 'ironstone', 'ferrite_ore', 'ferrus_lode', 'ferrite_plating', 'tempest_stone',
        'fulgurite', 'infernite_ore', 'pyroclast', 'magma_fissure']
TOP_SIDE = {'tempest_turf': 'tempest_stone', 'infernum_basalt': None, 'spire_rock': None, 'magnetite': None}
CROSS = ['rustcap', 'wireweed', 'storm_grass', 'static_bloom', 'ion_reed', 'pyre_cap', 'glass_thorn', 'thermal_bloom']
CARPET = ['metal_lichen']
MACHINES = ['deep_drill', 'lightning_harvester', 'fissure_tap']
ITEMS = ['raw_ferrite', 'ferrite_ingot', 'fulgurite_shard', 'arc_coil', 'storm_cell', 'raw_infernite', 'infernite_ingot',
         'thermal_nozzle', 'suit_radiant_shield', 'mining_rig_log', 'storm_station_log', 'thermal_probe_core']
NO_ITEM = ['magma_fissure']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def model(name, obj):
    write(os.path.join(ASSETS, 'models/block', name + '.json'), obj)


def state(name, variants):
    write(os.path.join(ASSETS, 'blockstates', name + '.json'), {'variants': variants})


def item_model(name, obj):
    write(os.path.join(ASSETS, 'models/item', name + '.json'), obj)


FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def models():
    for b in CUBE:
        model(b, {'parent': 'minecraft:block/cube_all', 'textures': {'all': R + 'block/' + b}})
        state(b, {'': {'model': R + 'block/' + b}})
        if b not in NO_ITEM:
            item_model(b, {'parent': R + 'block/' + b})
    for b, bottom in TOP_SIDE.items():
        model(b, {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
            'top': R + f'block/{b}_top', 'side': R + f'block/{b}_side',
            'bottom': R + f'block/{bottom}' if bottom else R + f'block/{b}_top'}})
        state(b, {'': {'model': R + 'block/' + b}})
        item_model(b, {'parent': R + 'block/' + b})
    for b in CROSS:
        model(b, {'parent': 'minecraft:block/cross', 'textures': {'cross': R + 'block/' + b}})
        state(b, {'': {'model': R + 'block/' + b}})
        item_model(b, {'parent': 'minecraft:item/generated', 'textures': {'layer0': R + 'block/' + b}})
    for b in CARPET:
        model(b, {'parent': 'minecraft:block/carpet', 'textures': {'wool': R + 'block/' + b}})
        state(b, {'': {'model': R + 'block/' + b}})
        item_model(b, {'parent': R + 'block/' + b})
    for m in MACHINES:
        variants = {}
        for lit in (False, True):
            for facing, y in FACINGS:
                v = {'model': R + 'block/' + m + ('_on' if lit else '')}
                if y:
                    v['y'] = y
                variants[f'facing={facing},lit={str(lit).lower()}'] = v
        state(m, extra_states.expand(m, variants))
        for suffix, front in (('', f'{m}_front'), ('_on', f'{m}_front_on')):
            model(m + suffix, {'parent': 'minecraft:block/orientable', 'textures': {
                'front': R + 'block/' + front, 'side': R + f'block/{m}_side', 'top': R + f'block/{m}_top'}})
        item_model(m, {'parent': R + 'block/' + m})
    # the storm capacitor shows its charge in four segments on the front
    variants = {}
    for charge in range(5):
        model(f'storm_capacitor_{charge}', {'parent': 'minecraft:block/orientable', 'textures': {
            'front': R + f'block/storm_capacitor_front_{charge}', 'side': R + 'block/storm_capacitor_side',
            'top': R + 'block/storm_capacitor_top'}})
        for lit in (False, True):
            for facing, y in FACINGS:
                v = {'model': R + f'block/storm_capacitor_{charge}'}
                if y:
                    v['y'] = y
                variants[f'charge={charge},facing={facing},lit={str(lit).lower()}'] = v
    state('storm_capacitor', variants)
    item_model('storm_capacitor', {'parent': R + 'block/storm_capacitor_2'})
    for i in ITEMS:
        item_model(i, {'parent': 'minecraft:item/generated', 'textures': {'layer0': R + 'item/' + i}})


# ================================================================== advancements (branch under interstellar_route)
ADVANCEMENTS = [
    # id, icon, parent, frame, trigger (None = granted by code; else an item for inventory_changed)
    ('obsidian_arrival', 'storm_cell', 'interstellar_route', 'goal', None),
    ('obsidian_ferrus', 'ferrus_rock', 'obsidian_arrival', 'task', None),
    ('obsidian_ferrite', 'ferrite_ingot', 'obsidian_ferrus', 'task', 'ferrite_ingot'),
    ('obsidian_deep_drill', 'deep_drill', 'obsidian_ferrite', 'goal', None),
    ('obsidian_tempest', 'tempest_turf', 'obsidian_arrival', 'task', None),
    ('obsidian_storm', 'fulgurite', 'obsidian_tempest', 'task', None),
    ('obsidian_lightning', 'lightning_harvester', 'obsidian_storm', 'goal', None),
    ('obsidian_infernum', 'infernum_basalt', 'obsidian_arrival', 'task', None),
    ('obsidian_radiant_shield', 'suit_radiant_shield', 'obsidian_infernum', 'task', 'suit_radiant_shield'),
    ('obsidian_fissure_tap', 'fissure_tap', 'obsidian_infernum', 'challenge', None),
]


def advancements():
    for aid, icon, parent, frame, item in ADVANCEMENTS:
        crit = {'done': {'trigger': 'minecraft:impossible'}} if item is None else {
            'done': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': R + item}]}}}
        write(os.path.join(DATA, 'advancement', aid + '.json'), {
            'display': {'icon': {'id': R + icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                        'description': {'translate': f'advancements.starhaven.{aid}.description'}, 'frame': frame,
                        'show_toast': True, 'announce_to_chat': frame != 'task'},
            'criteria': crit, 'parent': R + parent})


# ================================================================== English text
LANG = {
    'itemGroup.starhaven.obsidian': 'Starhaven: Obsidian',
    # ---- places
    'planet.starhaven.obsidian_orbit': 'Obsidian Orbit',
    'planet.starhaven.obsidian_orbit.desc': 'High above Ferrus and its ring of metallic debris, under an ember-orange star 87 light years from home. The staging point of the Obsidian system: three dangerous, rich worlds a short hop away.',
    'planet.starhaven.ferrus': 'Ferrus',
    'planet.starhaven.ferrus.desc': 'A heavy metallic world (1.35 g): iron-red dunes, dark rocky plains, massive metal mountains and deep ore caverns. Thin, cold, unbreathable air. Metal in quantity: ferrite alloy, lodes for a Deep Drill, and rich iron, copper and gold.',
    'planet.starhaven.tempest': 'Tempest',
    'planet.starhaven.tempest.desc': 'Open plains, tall conductive spires, storm highlands and deep sheltered valleys under a permanent storm deck. Lightning storms come every 12 minutes, announced. Lightning power, fulgurite, storm cells; redstone and copper.',
    'planet.starhaven.infernum': 'Infernum',
    'planet.starhaven.infernum.desc': 'A furnace world close to its star: immense volcanoes, glowing magma fissures, magma caverns, dark basalt formations. Scorching (Thermal Lining) and radiant heat near fissures and lava (Radiant Heat Shield). Fissure power, infernite; gold, diamonds, redstone.',
    'star.starhaven.obsidian.desc': 'An ember-orange star 87 light years from the Sun with three hard, rich worlds: Ferrus, Tempest and Infernum.',
    # ---- biomes
    'biome.starhaven.ferrus_rust_dunes': 'Rust Dunes',
    'biome.starhaven.ferrus_iron_mountains': 'Iron Mountains',
    'biome.starhaven.ferrus_dark_plains': 'Dark Plains',
    'biome.starhaven.tempest_storm_plains': 'Storm Plains',
    'biome.starhaven.tempest_highlands': 'Storm Highlands',
    'biome.starhaven.tempest_valleys': 'Sheltered Valleys',
    'biome.starhaven.infernum_volcanic_peaks': 'Volcanic Peaks',
    'biome.starhaven.infernum_fissure_fields': 'Fissure Fields',
    'biome.starhaven.infernum_ash_basins': 'Ash Basins',
    'biome.starhaven.obsidian_orbit': 'Obsidian Orbit',
    # ---- arrival and hazard hints
    'hint.starhaven.arrive_obsidian_orbit.title': 'Obsidian',
    'hint.starhaven.arrive_obsidian_orbit.text': 'An ember-orange star and three hard worlds. Ferrus (metal, heavy gravity) is the gentlest start; Tempest has lightning storms every 12 minutes; Infernum needs Thermal Lining AND a Radiant Heat Shield near its fissures. Each world has a wrecked survey site near where you land.',
    'hint.starhaven.arrive_ferrus.title': 'Ferrus',
    'hint.starhaven.arrive_ferrus.text': 'Gravity is 1.35 g: jumps are short and falls hurt more. The air is thin and cold (Thermal Lining saves oxygen). The black magnetite pillars and the rust-ringed lode outcrops mark rich ground; the deep caverns hold ferrite.',
    'hint.starhaven.arrive_tempest.title': 'Tempest',
    'hint.starhaven.arrive_tempest.text': 'Every 12 minutes a lightning storm sweeps the plains for 4 minutes (a warning comes 45 s before). Out in the open, and worst on the highlands, lightning seeks you: shelter under any roof, in a vehicle or habitat, down in a valley, or near a lightning rod taller than you.',
    'hint.starhaven.arrive_infernum.title': 'Infernum',
    'hint.starhaven.arrive_infernum.text': 'Scorching everywhere (Thermal Lining), and the glowing fissures and lava radiate heat that burns an unshielded suit within 4 blocks. Fit a Radiant Heat Shield module before you walk the fissure fields. Never step on a fissure.',
    'hint.starhaven.tempest_storm.title': 'Lightning storms',
    'hint.starhaven.tempest_storm.text': 'Tempest\'s storms run on a fixed rhythm: 4 minutes of storm every 12, announced 45 seconds before. Lightning strikes conductors first (rods, spires). A Lightning Harvester under a rod stores what hits it.',
    'hint.starhaven.tempest_lightning.title': 'Static!',
    'hint.starhaven.tempest_lightning.text': 'Static builds on your suit when you stand exposed in a storm: within about 2 seconds lightning will strike you. Get under a roof, into a vehicle, down into a valley, or next to a lightning rod taller than you.',
    'hint.starhaven.infernum_radiant.title': 'Radiant heat',
    'hint.starhaven.infernum_radiant.text': 'The glow of open fissures and lava cooks an unshielded suit within 4 blocks. A Radiant Heat Shield suit module (Fabricator, Halcyon Survey: rhenium and ceramic) reflects it completely. Habitats and vehicles shield you too.',
    'hint.starhaven.infernum_shielded.title': 'Shield holding',
    'hint.starhaven.infernum_shielded.text': 'Your Radiant Heat Shield is reflecting the fissure glow. Do not step onto a fissure itself: the crack is hot underfoot (sneak to cross).',
    'message.starhaven.tempest_storm_warning': 'Storm front! Lightning in 45 seconds. Find shelter: a roof, a vehicle, a valley, or a lightning rod taller than you.',
    'message.starhaven.tempest_storm_start': 'The storm breaks. Lightning seeks the high ground for about %s minutes.',
    'message.starhaven.tempest_storm_end': 'The storm passes. The next one comes in about %2$s minutes.',
    'message.starhaven.tempest_static': 'Static is building on your suit — take cover NOW!',
    'message.starhaven.tempest_static_gone': 'The static fades: you are sheltered.',
    'message.starhaven.tempest_struck': 'Lightning strike!',
    'message.starhaven.infernum_radiant': 'Radiant heat! Your suit is cooking: back away, or fit a Radiant Heat Shield.',
    'hud.starhaven.storm_interference': '≈ storm interference ≈',
    # ---- research
    'research.starhaven.research_ferrus_metallurgy': 'Ferrus Metallurgy',
    'research.starhaven.research_ferrus_metallurgy.desc': 'The logs of a wrecked automated mining rig.',
    'research.starhaven.research_ferrus_metallurgy.unlocks': 'Unlocks: Deep Drill; Ferrite Plating; Structural Panels from ferrite.',
    'research.starhaven.research_storm_electrics': 'Storm Electrics',
    'research.starhaven.research_storm_electrics.desc': 'Years of strike records from a storm-recording station.',
    'research.starhaven.research_storm_electrics.unlocks': 'Unlocks: Arc Coil, Lightning Harvester, Storm Cell, Storm Capacitor; Battery Banks from storm cells.',
    'research.starhaven.research_thermal_engineering': 'Thermal Engineering',
    'research.starhaven.research_thermal_engineering.desc': 'The memory core of a thermal survey probe that stood over a fissure.',
    'research.starhaven.research_thermal_engineering.unlocks': 'Unlocks: Fissure Tap; Thermal Nozzle (3 Rocket Engines per nozzle); Thermal Shielding from infernite.',
    'research.starhaven.research_route_obsidian': 'Route to Obsidian',
    # ---- discoveries
    'discovery.starhaven.ferrite_seam': 'Ferrite Seam',
    'discovery.starhaven.ferrite_seam.text': 'Iron-cobalt ferrite in Ferrus\' deep rock: a magnetic alloy ore that smelts into a structural metal far stronger than steel.',
    'discovery.starhaven.magnetite_formation': 'Magnetite Formation',
    'discovery.starhaven.magnetite_formation.text': 'Black pillars of nearly pure magnetite, grown by Ferrus\' magnetic field. Ferrowings cling to them.',
    'discovery.starhaven.ferrus_lode': 'Lode',
    'discovery.starhaven.ferrus_lode.text': 'An exposed seam of iron-rich rock reaching deep down. A Deep Drill over it brings up raw metal for as long as it has power.',
    'discovery.starhaven.fulgurite': 'Fulgurite',
    'discovery.starhaven.fulgurite.text': 'Sand glass fused by lightning: tubes of conductive glass that grow with every storm.',
    'discovery.starhaven.conductive_spire': 'Conductive Spire',
    'discovery.starhaven.conductive_spire.text': 'Copper-veined rock needles that draw Tempest\'s lightning. A strike runs down a spire into whatever stands at its foot.',
    'discovery.starhaven.static_bloom': 'Static Bloom',
    'discovery.starhaven.static_bloom.text': 'A flower that stores static in its petals: it sparks as a storm approaches.',
    'discovery.starhaven.magma_fissure': 'Magma Fissure',
    'discovery.starhaven.magma_fissure.text': 'A crack down to Infernum\'s magma. The heat welling up is the strongest power source of any world — for a Fissure Tap right on top of it.',
    'discovery.starhaven.infernite': 'Infernite',
    'discovery.starhaven.infernite.text': 'A refractory metal ore formed near the magma caverns; its alloys stay hard at temperatures that melt steel.',
    'discovery.starhaven.pyre_cap': 'Pyre Cap',
    'discovery.starhaven.pyre_cap.text': 'A fungus that lives on the heat of the fissures and glows like a coal.',
    # ---- machines
    'block.starhaven.deep_drill': 'Deep Drill',
    'tooltip.starhaven.deep_drill': 'Place it over a Ferrus lode (1–6 blocks below, ≤ 2 sideways): 120 E/t → raw iron every cycle, plus copper, gold and ferrite. More lodes in reach drill faster. Delivers into a touching chest.',
    'fabricator.starhaven.desc.deep_drill': 'High-volume metal extraction over a Ferrus lode: raw iron every 10 s (faster over more lodes), copper, gold and ferrite on the side. 120 E/t. Output into a touching chest or its own slots.',
    'screen.starhaven.deep_drill.in': 'Raw iron',
    'screen.starhaven.deep_drill.out': 'By-products',
    'screen.starhaven.deep_drill.extra': 'Lodes in reach: %s (max 3)',
    'status.starhaven.deep_drill.idle': 'Idle.',
    'status.starhaven.deep_drill.working': 'Drilling: %s lode(s) in reach.',
    'status.starhaven.deep_drill.no_lode': 'No lode below: build it over a Ferrus lode (1–6 blocks down, at most 2 sideways).',
    'status.starhaven.deep_drill.no_power': 'Not enough power: it needs 120 E/t.',
    'status.starhaven.deep_drill.full': 'Full: empty it or put a chest against it.',
    'block.starhaven.lightning_harvester': 'Lightning Harvester',
    'tooltip.starhaven.lightning_harvester': 'Put a lightning rod (or a column of spire rock or iron bars) on top. Each strike stores 100,000 E (up to 300,000); it passes the charge on into your batteries. No strikes, no energy.',
    'fabricator.starhaven.desc.lightning_harvester': 'Stores the energy of lightning that hits the rod or spire column on top of it: 100,000 E a strike, 300,000 E inside. Tempest\'s storms; Earth\'s thunderstorms too.',
    'status.starhaven.lightning_harvester.no_rod': 'Nothing to catch lightning: put a lightning rod on top. %s / %s E.',
    'status.starhaven.lightning_harvester.waiting': 'Waiting for lightning: %s / %s E (%3$s strikes so far).',
    'status.starhaven.lightning_harvester.charged': 'Charged: %s / %s E (%3$s strikes so far).',
    'block.starhaven.storm_capacitor': 'Storm Capacitor',
    'tooltip.starhaven.storm_capacitor': 'Stores 400,000 E — ten Batteries. Enough to bank a storm\'s lightning or carry a big base through the night.',
    'fabricator.starhaven.desc.storm_capacitor': 'A high-capacity battery of storm cells: 400,000 E.',
    'block.starhaven.fissure_tap': 'Fissure Tap',
    'tooltip.starhaven.fissure_tap': 'On or beside an Infernum magma fissure: 90 E/t per fissure block in reach, up to 180 E/t. Only on a fissure.',
    'fabricator.starhaven.desc.fissure_tap': 'Geothermal power straight from a magma fissure: 90 E/t per fissure block under or beside it (max 180). Only Infernum has fissures.',
    'status.starhaven.fissure_tap.none': 'No magma fissure under or beside it: it only works on a fissure.',
    'status.starhaven.fissure_tap.on': 'Fissure heat: +%s E/t from %s fissure block.',
    'status.starhaven.fissure_tap.max': 'Fissure heat: +%s E/t (the most it can take; %s fissure blocks).',
    # ---- materials and recipes
    'fabricator.starhaven.desc.ferrite_plating': 'Eight blocks of Ferrite Plating: blast-resistant structural cladding for large builds.',
    'fabricator.starhaven.desc.structural_panel_ferrite': 'Six Structural Panels from one ferrite ingot.',
    'fabricator.starhaven.desc.arc_coil': 'Two Arc Coils: fulgurite-glass insulated windings for high-current electrics.',
    'fabricator.starhaven.desc.storm_cell': 'A Storm Cell: an Energy Cell rebuilt around fulgurite glass, holding far more charge.',
    'fabricator.starhaven.desc.battery_bank_storm': 'Two Battery Banks from one Storm Cell.',
    'fabricator.starhaven.desc.thermal_nozzle': 'A rocket nozzle of infernite alloy that survives temperatures no other metal does.',
    'fabricator.starhaven.desc.rocket_engine_nozzle': 'Three Rocket Engines around one Thermal Nozzle.',
    'fabricator.starhaven.desc.upgrade_thermal_shielding_infernite': 'Thermal Shielding from infernite.',
    'fabricator.starhaven.desc.suit_radiant_shield': 'A mirrored rhenium-ceramic over-layer for the suit: reflects the radiant heat of Infernum\'s fissures and lava.',
    # ---- blocks
    'block.starhaven.rust_sand': 'Rust Sand',
    'block.starhaven.ferrus_rock': 'Ferrus Rock',
    'block.starhaven.ironstone': 'Ironstone',
    'block.starhaven.magnetite': 'Magnetite',
    'block.starhaven.ferrite_ore': 'Ferrite Ore',
    'block.starhaven.ferrus_lode': 'Ferrus Lode',
    'block.starhaven.ferrite_plating': 'Ferrite Plating',
    'block.starhaven.metal_lichen': 'Metal Lichen',
    'block.starhaven.rustcap': 'Rustcap',
    'block.starhaven.wireweed': 'Wireweed',
    'block.starhaven.tempest_turf': 'Tempest Turf',
    'block.starhaven.tempest_stone': 'Tempest Stone',
    'block.starhaven.spire_rock': 'Spire Rock',
    'block.starhaven.fulgurite': 'Fulgurite',
    'block.starhaven.storm_grass': 'Storm Grass',
    'block.starhaven.static_bloom': 'Static Bloom',
    'block.starhaven.ion_reed': 'Ion Reed',
    'block.starhaven.infernum_basalt': 'Infernum Basalt',
    'block.starhaven.pyroclast': 'Pyroclast',
    'block.starhaven.magma_fissure': 'Magma Fissure',
    'block.starhaven.infernite_ore': 'Infernite Ore',
    'block.starhaven.pyre_cap': 'Pyre Cap',
    'block.starhaven.glass_thorn': 'Glass Thorn',
    'block.starhaven.thermal_bloom': 'Thermal Bloom',
    # ---- items
    'item.starhaven.raw_ferrite': 'Raw Ferrite',
    'item.starhaven.ferrite_ingot': 'Ferrite Ingot',
    'item.starhaven.fulgurite_shard': 'Fulgurite Shard',
    'item.starhaven.arc_coil': 'Arc Coil',
    'item.starhaven.storm_cell': 'Storm Cell',
    'item.starhaven.raw_infernite': 'Raw Infernite',
    'item.starhaven.infernite_ingot': 'Infernite Ingot',
    'item.starhaven.thermal_nozzle': 'Thermal Nozzle',
    'item.starhaven.suit_radiant_shield': 'Suit Module: Radiant Heat Shield',
    'item.starhaven.mining_rig_log': 'Mining Rig Log',
    'item.starhaven.storm_station_log': 'Storm Station Log',
    'item.starhaven.thermal_probe_core': 'Thermal Probe Core',
    # ---- tooltips
    'tooltip.starhaven.rust_sand': 'Iron-red sand of Ferrus\' dunes. Smelts into glass.',
    'tooltip.starhaven.ferrus_rock': 'Ferrus\' dark iron-rich bedrock: host of its iron, copper, gold and ferrite.',
    'tooltip.starhaven.ironstone': 'Banded metallic rock of Ferrus\' mountains. Hard; a fine building stone.',
    'tooltip.starhaven.magnetite': 'Black magnetic mineral from Ferrus\' formations.',
    'tooltip.starhaven.ferrite_ore': 'Ferrite in Ferrus\' deep rock (best in the caverns). Needs an iron pickaxe. Smelts into a Ferrite Ingot.',
    'tooltip.starhaven.ferrus_lode': 'A rich seam: build a Deep Drill over it. By hand it gives only a little raw iron (and maybe ferrite) — and it is gone.',
    'tooltip.starhaven.ferrite_plating': 'Tough, blast-resistant structural cladding (as strong as obsidian). Meant for the big builds of Stage 6.',
    'tooltip.starhaven.metal_lichen': 'A crust that feeds on metal. Ore Grazers lick it off the rock.',
    'tooltip.starhaven.rustcap': 'A rust-coloured fungus of Ferrus\' plains.',
    'tooltip.starhaven.wireweed': 'A wiry plant that draws iron into its stems.',
    'tooltip.starhaven.tempest_turf': 'Tough storm-grass turf of Tempest\'s plains. Lightning can fuse it into fulgurite.',
    'tooltip.starhaven.tempest_stone': 'Tempest\'s grey bedrock: host of its redstone and copper.',
    'tooltip.starhaven.spire_rock': 'Copper-veined conductive rock. A column of it on a Lightning Harvester works like a lightning rod.',
    'tooltip.starhaven.fulgurite': 'Lightning-fused glass. Breaks into Fulgurite Shards (silk touch keeps the block).',
    'tooltip.starhaven.storm_grass': 'Wind-combed blue grass of Tempest. Coil Snails graze it.',
    'tooltip.starhaven.static_bloom': 'Glows softly and sparks while a storm is overhead.',
    'tooltip.starhaven.ion_reed': 'A violet reed of the sheltered valleys.',
    'tooltip.starhaven.infernum_basalt': 'Infernum\'s dark basalt: host of its gold, diamonds, redstone and infernite.',
    'tooltip.starhaven.pyroclast': 'Loose volcanic gravel of Infernum\'s ash basins.',
    'tooltip.starhaven.infernite_ore': 'Infernite, a refractory metal, deep in Infernum\'s basalt near the magma caverns. Needs an iron pickaxe.',
    'tooltip.starhaven.pyre_cap': 'Glows like a coal. Grows only beside magma fissures.',
    'tooltip.starhaven.glass_thorn': 'Spines of volcanic glass: pushing through it scratches.',
    'tooltip.starhaven.thermal_bloom': 'A pale flower that opens in the heat of the fissures.',
    'tooltip.starhaven.raw_ferrite': 'Smelt (or blast) into a Ferrite Ingot.',
    'tooltip.starhaven.ferrite_ingot': 'Ferrus\' structural alloy. Fabricator: Deep Drill, Ferrite Plating, 6 Structural Panels each, Storm Capacitor. Stage 6: flagship hulls and yards.',
    'tooltip.starhaven.fulgurite_shard': 'Conductive lightning glass. Fabricator: Arc Coils, Storm Cells.',
    'tooltip.starhaven.arc_coil': 'An advanced electrical component (Lightning Harvester). Stage 6: high-current ship systems.',
    'tooltip.starhaven.storm_cell': 'High-capacity battery material: Storm Capacitors (400,000 E) and Battery Banks. Stage 6: flagship energy storage.',
    'tooltip.starhaven.raw_infernite': 'Smelt (better: blast) into an Infernite Ingot.',
    'tooltip.starhaven.infernite_ingot': 'A refractory, fusion-resistant metal. Fabricator: Fissure Tap, Thermal Nozzle, Thermal Shielding. Stage 6: fusion propulsion.',
    'tooltip.starhaven.thermal_nozzle': 'A high-temperature propulsion component: 3 Rocket Engines per nozzle. Stage 6: fusion drives.',
    'tooltip.starhaven.suit_radiant_shield': 'Reflects radiant heat from fissures and lava (Infernum). Works with Thermal Lining, which handles the planet-wide heat.',
    'tooltip.starhaven.mining_rig_log': 'From a wrecked mining rig\'s recorder. Research: Ferrus Metallurgy.',
    'tooltip.starhaven.storm_station_log': 'From a storm station\'s recorder. Research: Storm Electrics.',
    'tooltip.starhaven.thermal_probe_core': 'From a thermal probe\'s recorder. Research: Thermal Engineering.',
    # ---- creatures
    'entity.starhaven.ore_grazer': 'Ore Grazer',
    'entity.starhaven.ferrowing': 'Ferrowing',
    'entity.starhaven.storm_skimmer': 'Storm Skimmer',
    'entity.starhaven.coil_snail': 'Coil Snail',
    'entity.starhaven.slag_beetle': 'Slag Beetle',
    'entity.starhaven.ember_ray': 'Ember Ray',
}

CREATURES = {
    'ore_grazer': ('Ore Grazer', [
        'Behaviour: grazes in small herds behind a leader; drops its head to lick metal lichen off the rock. Harmless.',
        'Habitat: Ferrus\' plains, dunes and mountain slopes, never far from metal lichen.',
        'Adaptations: iron back plates and copper-gold nodules grown from the metal it eats.',
        'Materials: none taken. Its herds show where the lichen — and the metal — is rich.']),
    'ferrowing': ('Ferrowing', [
        'Behaviour: clings to the magnetite formations, flits to the next when disturbed. Harmless.',
        'Habitat: Ferrus, around the black magnetite pillars of the plains and mountains.',
        'Adaptations: wings fringed with iron filaments that follow the magnetic field.',
        'Materials: none taken.']),
    'storm_skimmer': ('Storm Skimmer', [
        'Behaviour: rides the wind over the plains in loose flocks; scatters when approached. Harmless.',
        'Habitat: Tempest\'s storm plains and highlands, a few blocks over the grass.',
        'Adaptations: delta wings with veins that store static — they glow brighter in storms.',
        'Materials: none taken.']),
    'coil_snail': ('Coil Snail', [
        'Behaviour: grazes storm grass slowly; pulls into its shell when someone comes close. Harmless.',
        'Habitat: Tempest\'s sheltered valleys and the plains near storm grass.',
        'Adaptations: a coiled copper shell that conducts strikes away from the soft body.',
        'Materials: none taken.']),
    'slag_beetle': ('Slag Beetle', [
        'Behaviour: warms itself at the magma fissures, scuttles off from anyone close. Harmless.',
        'Habitat: Infernum\'s fissure fields and ash basins, within a few blocks of a fissure.',
        'Adaptations: wing cases of volcanic glass; it is unhurt by heat and fire.',
        'Materials: none taken.']),
    'ember_ray': ('Ember Ray', [
        'Behaviour: soars in the hot updrafts above the fissures with slow wingbeats. Harmless.',
        'Habitat: Infernum, 3–18 blocks over the ground near fissures, even over the peaks.',
        'Adaptations: heat-proof hide; the trailing edges of its wings glow like embers.',
        'Materials: none taken.']),
}

# ================================================================== handbook chapters (PDA "Manual")
CHAPTERS = {
    'obsidian_system': ('The Obsidian system', [
        'An ember-orange star about 87 light years from the Sun with three hard but rich worlds and a staging orbit. Reaching it needs a Wayfarer with the Interstellar Drive and a pilot who knows the route (Route to Obsidian).',
        'Ferrus (metal) is the gentlest start; Tempest (lightning) needs shelter discipline; Infernum (heat) needs Thermal Lining and a Radiant Heat Shield. Each world\'s gifts are built for permanent bases: a Deep Drill, a Lightning Harvester, a Fissure Tap.',
        'Bring oxygen reserves, a full power kit and spare suit modules: there is no breathable air anywhere in the system.']),
    'place_obsidian_orbit': ('Obsidian Orbit', [
        'High over Ferrus and its ring of metallic debris. Tempest is the slate-blue disc; Infernum the small glowing world close to the star.',
        'A torn-open ore freighter section drifts near where ships arrive: supplies and a recorder.',
        'Every world is a short hop away. Fuel to leave: Ferrus is the most expensive climb outside Venus (heavy gravity).']),
    'place_ferrus': ('Ferrus', [
        'Environment: iron-red rust dunes, dark rocky plains with black magnetite formations, massive ridged metal mountains, and deep ore caverns below about y 50. 1.35 g; thin cold air (Thermal Lining halves the oxygen cost).',
        'Resources: ferrite ore deep in the caverns (iron pickaxe) smelts into Ferrite Ingots, the structural alloy. Everyday ores: Ferrus Iron Ore (the richest iron anywhere), Ferrus Copper Ore and Ferrus Gold Ore (deep), all in ferrus rock.',
        'Base advantage: lodes — rust-ringed outcrops of rich rock on the surface and on cavern floors. A Deep Drill over a lode brings up raw iron every cycle with copper, gold and ferrite on the side, for as long as it has 120 E/t.',
        'Science: a wrecked mining rig lies near the landing area — its recorder holds a Mining Rig Log (Ferrus Metallurgy).']),
    'place_tempest': ('Tempest', [
        'Environment: open storm plains with tall conductive spires, terraced storm highlands, and deep sheltered valleys (about 28 blocks down). A permanent storm deck: solar panels are poor (35 %). Wind is strong — wind turbines work well.',
        'Hazard: lightning storms every 12 minutes, 4 minutes long, announced 45 s before. Exposed under open sky, lightning seeks you (worst on the highlands): static builds for 2.5 s, then the strike (3 hearts). Safe: a roof, a habitat, a vehicle, a valley floor, or a lightning rod taller than you within 12 blocks. Your HUD shows static during storms.',
        'Resources: fulgurite (lightning glass) on the plains and around spires — more forms with every storm; Tempest Redstone Ore (plentiful) and Tempest Copper Ore in tempest stone.',
        'Base advantage: the Lightning Harvester. Put a lightning rod (or a spire-rock column) on it; each strike stores 100,000 E. Pair it with Storm Capacitors to bank a whole storm. Science: a storm station near the landing area (Storm Station Log: Storm Electrics).']),
    'place_infernum': ('Infernum', [
        'Environment: immense volcanic peaks, fissure fields of glowing cracks, ash basins, dark basalt and obsidian formations, and magma caverns flooded with lava below y -24.',
        'Hazards: the whole world is scorching (Thermal Lining). Within 4 blocks of an open fissure or lava, radiant heat burns an unshielded suit (2 damage a second). The Radiant Heat Shield module reflects it. Fissures are hot underfoot: sneak or go round.',
        'Resources: infernite ore deep in the basalt (iron pickaxe) — a refractory metal for thermal protection and propulsion; Infernum Gold Ore, Infernum Diamond Ore (below y 0) and Infernum Redstone Ore.',
        'Base advantage: the Fissure Tap — on or beside a fissure, 90 E/t per fissure block up to 180 E/t, the strongest power of any world, and only here. Science: a thermal outpost by a fissure near the landing area (Thermal Probe Core: Thermal Engineering).']),
    'obsidian_equipment': ('Preparing for Obsidian', [
        'Suit: three module slots. For Infernum fit Thermal Lining and the Radiant Heat Shield (made before you go: Halcyon Survey research, rhenium ingots, ceramic composite, gold) — that leaves one slot for an oxygen module.',
        'Tempest: carry lightning rods. A rod standing taller than you protects everything within 12 blocks; a shelter or vehicle is safer still.',
        'Ferrus: heavy gravity — falls hurt more, so bring blocks for stairs and a Jetpack if you have one.']),
    'obsidian_materials': ('Obsidian materials and their future', [
        'Ferrite Ingot: structural alloy. Now: Ferrite Plating (blast-resistant), 6 Structural Panels per ingot, the Deep Drill, Storm Capacitors. Stage 6: flagship hulls and construction yards.',
        'Fulgurite, Arc Coils and Storm Cells: conductors and high-capacity storage. Now: Lightning Harvester, Storm Capacitor (400,000 E), Battery Banks. Stage 6: flagship energy systems.',
        'Infernite Ingot and Thermal Nozzle: fusion-resistant metal and high-temperature propulsion. Now: Fissure Tap, Thermal Shielding, 3 Rocket Engines per nozzle. Stage 6: fusion drives.']),
}


def merge_lang(keys):
    path = os.path.join(ASSETS, 'lang/en_us.json')
    with open(path, encoding='utf-8') as f:
        lang = json.load(f)
    lang.update(keys)                       # dict.update keeps existing keys in place, appends new ones
    write(path, lang)


def handbook(text):
    with open(HANDBOOK, encoding='utf-8') as f:
        book = json.load(f)
    for cid, (title, paras) in CHAPTERS.items():
        if cid not in book['chapters']:
            book['chapters'].append(cid)
        book['text'][f'handbook.starhaven.{cid}.title'] = title
        book['text'][f'handbook.starhaven.{cid}.text'] = '\n'.join(paras)
    write(HANDBOOK, book)
    write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
    text.update(book['text'])


def main():
    models()
    advancements()
    text = dict(LANG)
    titles = {
        'obsidian_arrival': ('Ember Star', 'Arrive in the Obsidian system.'),
        'obsidian_ferrus': ('Heavy Metal', 'Set foot on Ferrus.'),
        'obsidian_ferrite': ('Harder Than Steel', 'Smelt a Ferrite Ingot.'),
        'obsidian_deep_drill': ('Bottomless Seam', 'Bring up ore with a Deep Drill over a Ferrus lode.'),
        'obsidian_tempest': ('Eye of the Storm', 'Set foot on Tempest.'),
        'obsidian_storm': ('Weathered', 'Be on Tempest when a lightning storm passes.'),
        'obsidian_lightning': ('Bottled Lightning', 'Catch a lightning strike with a Lightning Harvester.'),
        'obsidian_infernum': ('Into the Furnace', 'Set foot on Infernum.'),
        'obsidian_radiant_shield': ('Mirror Finish', 'Make a Radiant Heat Shield suit module.'),
        'obsidian_fissure_tap': ('Tapping the Furnace', 'Power a Fissure Tap from a magma fissure.'),
    }
    for aid, (t, d) in titles.items():
        text[f'advancements.starhaven.{aid}.title'] = t
        text[f'advancements.starhaven.{aid}.description'] = d
    for cid, (name, lines) in CREATURES.items():
        text[f'discovery.starhaven.creature_{cid}'] = name
        text[f'discovery.starhaven.creature_{cid}.text'] = '\n'.join(lines)
    handbook(text)
    merge_lang(text)
    print(f'Obsidian data: {len(CUBE) + len(TOP_SIDE) + len(CROSS) + len(CARPET) + len(MACHINES) + 1} blocks modelled, '
          f'{len(ITEMS)} items, {len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} chapters, {len(text)} text entries')


if __name__ == '__main__':
    main()
