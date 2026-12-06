#!/usr/bin/env python3
"""Stage 6E text and data of the Elysian system: every English text (places, biomes, blocks, items, tooltips, hints,
messages, machine status lines, Fabricator blueprints, research, scanner discoveries, wildlife names and PDA
entries, advancements), the advancement JSONs of the `elysian` branch, and the PDA handbook chapters (appended to
assets/starhaven/handbook.json and to tools/data/handbook_en.json so later Stage 5 runs keep them).

Run: python3 tools/data/generate_stage6_elysian_data.py      (idempotent: keys are updated in place, new keys appended,
the file's existing order is kept; chapters are appended once)
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import collections
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(ASSETS, 'handbook.json')
HANDBOOK_SRC = os.path.join(os.path.dirname(__file__), 'handbook_en.json')

T = {}


def put(**kv):
    T.update(kv)


# ================================================================== places and biomes
T.update({
    'itemGroup.starhaven.elysian': 'Starhaven: Elysian',
    'planet.starhaven.elysian_orbit': 'Elysian Orbit',
    'planet.starhaven.elysian_orbit.desc': 'High over Aurora\'s green-and-violet globe, under a blue-white star and a sky full of colour. The staging point of the Elysian system: Zephyria, Aurora and Pelagia are short hops away.',
    'planet.starhaven.zephyria': 'Zephyria',
    'planet.starhaven.zephyria.desc': 'Great floating landmasses over deep valleys, waterfalls spilling between the levels, cloud banks drifting below. 0.55 g; thin, oxygen-poor air (keep your helmet on). Updraft power, aerolith, windglass and gossamer.',
    'planet.starhaven.aurora': 'Aurora',
    'planet.starhaven.aurora.desc': 'Breathable air! Glowing forests of enormous trees, colourful meadows, misty valleys with rivers and lakes, and auroras every night. 0.85 g. Medicine, food and wood; one shy predator to respect.',
    'planet.starhaven.pelagia': 'Pelagia',
    'planet.starhaven.pelagia.desc': 'A warm tropical ocean of atolls, lagoons, sunlit reefs and steep underwater cliffs. 0.95 g; humid, oxygen-poor air. Wave power, marine farming, the reef\'s medicine and coralstone.',
    'biome.starhaven.zephyria_highmeadows': 'High Meadows',
    'biome.starhaven.zephyria_cascade_vales': 'Cascade Vales',
    'biome.starhaven.zephyria_cloudveil': 'Cloudveil',
    'biome.starhaven.aurora_glowwood': 'Glowwood',
    'biome.starhaven.aurora_prism_meadows': 'Prism Meadows',
    'biome.starhaven.aurora_mistvales': 'Mistvales',
    'biome.starhaven.pelagia_isles': 'Pelagian Isles',
    'biome.starhaven.pelagia_shallows': 'Lagoons and Reefs',
    'biome.starhaven.pelagia_deep': 'Pelagian Deep',
    'biome.starhaven.elysian_orbit': 'Elysian Orbit',
})

# ================================================================== hints and messages
T.update({
    'hint.starhaven.arrive_elysian_orbit.title': 'Elysian',
    'hint.starhaven.arrive_elysian_orbit.text': 'A blue-white star and three living worlds: Zephyria (floating landmasses, updrafts), Aurora (breathable! forests, medicine) and Pelagia (tropical ocean, waves, reefs). Every world has an old Pathfinder research site near where ships come in.',
    'hint.starhaven.arrive_zephyria.title': 'Zephyria',
    'hint.starhaven.arrive_zephyria.text': 'Thin, oxygen-poor air: keep your helmet on. Low gravity, but the drops between the levels are long. Cloud banks soften a fall; a Gossamer Glider lets you float down. An Updraft Turbine over a deep drop makes strong power by day.',
    'hint.starhaven.arrive_aurora.title': 'Aurora',
    'hint.starhaven.arrive_aurora.text': 'You can breathe here. Crops grow outdoors; vitalis (medicine) and sweetglow (night-sight food) grow wild in the meadows. Glowcaps in the caves give biolume. If a quilled Thornmaw rattles at you, back away: it only bites those who stay.',
    'hint.starhaven.arrive_pelagia.title': 'Pelagia',
    'hint.starhaven.arrive_pelagia.text': 'Warm but oxygen-poor air: keep your helmet on. Islands, lagoons and reefs; beyond the reef edge the sea floor drops away in cliffs. Tideblooms sting bare skin (a suit chestplate protects). A Wave Generator on the open sea makes steady power.',
    'hint.starhaven.zephyria_drop.title': 'A long drop',
    'hint.starhaven.zephyria_drop.text': 'Zephyria\'s landmasses float high above the valleys. Low gravity helps, but a fall from the rim can still kill. Aim for a cloud bank (it cushions you), hold a Gossamer Glider (it opens while you fall; sneak to fold it), or carry a Jetpack.',
    'hint.starhaven.pelagia_sting.title': 'Tidebloom sting',
    'hint.starhaven.pelagia_sting.text': 'The glowing tideblooms on Pelagia\'s reefs sting bare skin (a short poisoning). Wearing the spacesuit chestplate protects you. Brightkelp and seagrape beside them are harmless.',
    'message.starhaven.zephyria_falling': 'A long drop below: aim for a cloud bank or open a Gossamer Glider!',
    'message.starhaven.tidebloom_sting': 'A tidebloom stings you: a suit chestplate keeps the tentacles off.',
    'message.starhaven.creature.thornmaw_warning': 'A Thornmaw is rattling its quills at you - back away, or it will lunge.',
})

# ================================================================== machines
T.update({
    'block.starhaven.updraft_turbine': 'Updraft Turbine',
    'tooltip.starhaven.updraft_turbine': 'Mount it over a deep drop (16+ blocks of open air straight below) with open sky above. The rising thermals give up to 60 E/t on Zephyria by day, a third at night; a fraction elsewhere.',
    'fabricator.starhaven.desc.updraft_turbine': 'Power from rising air: over a deep drop (16+ blocks of air below) under open sky. Up to 60 E/t on Zephyria by day (deeper drops give more), a third at night.',
    'status.starhaven.env_gen.updraft_vacuum': 'No air here: nothing rises.',
    'status.starhaven.env_gen.updraft_sheltered': 'Sheltered: it needs open sky above.',
    'status.starhaven.env_gen.updraft_no_drop': 'Only %2$s blocks of air below it: it needs a drop of 16 or more (a cliff edge or a bridge over a valley).',
    'status.starhaven.env_gen.updraft_on': 'Thermals: +%s E/t (%s-block drop below).',
    'status.starhaven.env_gen.updraft_night': 'Night thermals (weaker): +%s E/t (%s-block drop below).',
    'block.starhaven.wave_generator': 'Wave Generator',
    'tooltip.starhaven.wave_generator': 'Set it on the sea surface (water right below, sky above) with open sea in at least two directions for 24 blocks. About 40 E/t on Pelagia, rising and falling with the swell; less on other windy seas.',
    'fabricator.starhaven.desc.wave_generator': 'Power from the swell: on the sea surface with a long open fetch (open water two or more ways for 24 blocks). About 40 E/t on Pelagia; Neridia half, Earth a third.',
    'status.starhaven.env_gen.wave_dry': 'Needs water right below it: set it on the sea surface.',
    'status.starhaven.env_gen.wave_sheltered': 'Sheltered: it needs open sky above.',
    'status.starhaven.env_gen.wave_calm': 'No wind on this sea: no waves.',
    'status.starhaven.env_gen.wave_no_fetch': 'Open sea in only %2$s direction(s): it needs two or more with 24 blocks of open water.',
    'status.starhaven.env_gen.wave_on': 'Swell: +%s E/t (open sea %s ways).',
})

# ================================================================== Fabricator blueprints and research
T.update({
    'fabricator.starhaven.desc.gossamer_glider': 'A gossamer canopy on a windglass frame. Hold it while falling to float down; sneak to fold it.',
    'fabricator.starhaven.desc.structural_panel_aerolith': 'Six Structural Panels from light, foamy aerolith.',
    'fabricator.starhaven.desc.rocket_engine_windglass': 'Two Rocket Engines with heat-proof windglass nozzle liners.',
    'fabricator.starhaven.desc.vitalis_salve': 'Two Vitalis Salves: heals 3 hearts, then regenerates; clears poison, weakness, nausea, hunger and fatigue.',
    'fabricator.starhaven.desc.hydroponic_tray_biolume': 'Three Hydroponic Trays from glowwood and biolume gel.',
    'fabricator.starhaven.desc.reef_tonic': 'Two Reef Tonics: heals 2 hearts and gives Resistance for 90 seconds; clears poison and nausea.',
    'fabricator.starhaven.desc.habitat_pressure_plating_coralstone': 'Four plates of Habitat Pressure Plating from sea-hardened coralstone: underwater bases.',
    'research.starhaven.research_zephyrian_aerology': 'Zephyrian Aerology',
    'research.starhaven.research_zephyrian_aerology.desc': 'The Pathfinder aerostat\'s record of Zephyria\'s winds, thermals and floating rock.',
    'research.starhaven.research_zephyrian_aerology.unlocks': 'Unlocks: Updraft Turbine; Gossamer Glider; Structural Panels from aerolith; windglass Rocket Engines.',
    'research.starhaven.research_aurora_biology': 'Aurora Biology',
    'research.starhaven.research_aurora_biology.desc': 'The Pathfinder greenhouse\'s study of Aurora\'s living chemistry.',
    'research.starhaven.research_aurora_biology.unlocks': 'Unlocks: Vitalis Salve; Hydroponic Trays from glowwood and biolume.',
    'research.starhaven.research_pelagic_ecology': 'Pelagic Ecology',
    'research.starhaven.research_pelagic_ecology.desc': 'The Pathfinder reef platform\'s survey of Pelagia\'s seas.',
    'research.starhaven.research_pelagic_ecology.unlocks': 'Unlocks: Wave Generator; Reef Tonic; Habitat Pressure Plating from coralstone.',
})

# ================================================================== blocks and items: names and tooltips
NAMES = {
    # Zephyria
    'zephyr_stone': ('Zephyr Stone', 'Pale banded stone of Zephyria\'s ground and landmasses.'),
    'aerolith': ('Aerolith', 'Foamy, gas-filled rock: the reason Zephyria\'s landmasses float. Light and easy to cut. Fabricator: 6 Structural Panels from 4.'),
    'zephyr_turf': ('Zephyr Turf', 'Mint-and-gold meadow turf. Gossamer seeds grow on it under the open sky.'),
    'zephyr_soil': ('Zephyr Soil', 'Rosy, loose soil under Zephyria\'s meadows.'),
    'cloudwood': ('Cloudwood', 'The pale, light trunk of a plume tree. 4 Cloudwood Planks; burns like wood.'),
    'cloudwood_planks': ('Cloudwood Planks', 'Pale, light boards. Work like any planks.'),
    'plume_leaves': ('Plume Leaves', 'Coral-pink foliage of a plume tree. Never withers.'),
    'windglass': ('Windglass', 'Glass fused by lightning on the high meadows. Breaks into windglass shards (a stone pickaxe or better).'),
    'zephyr_grass': ('Zephyr Grass', 'Feathery meadow grass. Now and then holds a gossamer seed; shears keep it whole.'),
    'skyblossom': ('Skyblossom', 'A coral-pink meadow flower of Zephyria. Pink dye.'),
    'gossamer_puff': ('Gossamer Puff', 'A white seed puff that sheds drifting threads. Breaks into gossamer seeds.'),
    'cascade_fern': ('Cascade Fern', 'A teal fern of the spray by the waterfalls and canyon lakes. Cyan dye.'),
    'cliffbell': ('Cliffbell', 'Glowing lavender bells hanging under the landmasses\' overhangs. Light; purple dye.'),
    'gossamer_crop': ('Gossamer', None),
    'updraft_turbine': ('Updraft Turbine', None),
    'gossamer_seeds': ('Gossamer Seeds', 'Plant on farmland, a Hydroponic Tray or Zephyr turf. Needs daylight from the open sky (a glass roof is fine) and breathable air. Harvest for gossamer silk.'),
    'gossamer_silk': ('Gossamer Silk', 'Zephyria\'s unique fibre: light as air, stronger than wire. 1 → 3 String, 3 → White Wool; Fabricator: Gossamer Glider, Updraft Turbine.'),
    'windglass_shard': ('Windglass Shard', 'Lightning-fused glass-ceramic: heat-proof and light. Fabricator: Rocket Engines, the Gossamer Glider.'),
    'aerostat_log': ('Aerostat Log', 'From a Pathfinder aerostat station\'s cache. Research: Zephyrian Aerology.'),
    'gossamer_glider': ('Gossamer Glider', 'Hold it (either hand) while falling: the canopy opens and you float down. Sneak to fold it. Wears a little each second it is open.'),
    # Aurora
    'aurora_stone': ('Aurora Stone', 'Dark green-grey stone veined with pale minerals, under Aurora\'s forests.'),
    'aurora_turf': ('Aurora Turf', 'Deep green turf flecked with light. Crops grow on it in Aurora\'s open air.'),
    'aurora_soil': ('Aurora Soil', 'Rich dark soil of Aurora.'),
    'glowwood': ('Glowwood', 'The trunk of Aurora\'s giant trees: blue-violet bark with glowing seams. 4 Glowwood Planks.'),
    'glowwood_planks': ('Glowwood Planks', 'Deep blue boards. Work like any planks.'),
    'glowwood_leaves': ('Glowwood Leaves', 'The luminous teal canopy of a giant glowwood. Gives light; never withers.'),
    'duskbloom_leaves': ('Duskbloom Blossom', 'Magenta blossom of a duskbloom tree. Gives a soft light.'),
    'biolume_lamp': ('Biolume Lamp', 'A living lamp of biolume gel in glass. Bright, warm light.'),
    'prism_grass': ('Prism Grass', 'Many-coloured meadow grass of Aurora. Now and then holds a seed; shears keep it whole.'),
    'aurora_lily': ('Aurora Lily', 'A pale blue lily that glows faintly at night. Light blue dye.'),
    'lumen_fern': ('Lumen Fern', 'A glowing fern of the forest floor. Light; lime dye.'),
    'mistreed': ('Mistreed', 'A tall silver reed of Aurora\'s riverbanks. Light gray dye.'),
    'glowcap': ('Glowcap', 'A glowing cave fungus. Out of the sun (caves, deep shade, a habitat) it slowly spreads to free spots nearby. Breaks into biolume; shears or silk touch take the cap itself.'),
    'vitalis_crop': ('Vitalis', None),
    'sweetglow_crop': ('Sweetglow', None),
    'vitalis_seeds': ('Vitalis Seeds', 'Plant on farmland, a Hydroponic Tray or Aurora turf; grows wherever the air is breathable. Harvest for vitalis root.'),
    'vitalis_root': ('Vitalis Root', 'A medicinal red root. Fabricator: the Vitalis Salve.'),
    'sweetglow_seeds': ('Sweetglow Seeds', 'Plant on farmland, a Hydroponic Tray or Aurora turf. Ripens only at night or in shade (and needs breathable air).'),
    'sweetglow_berry': ('Sweetglow Berry', 'A glowing golden berry: food (4) and Night Vision for 45 seconds.'),
    'biolume': ('Biolume', 'Luminous gel from glowcaps. Crafts the Biolume Lamp; Fabricator: Vitalis Salve, Hydroponic Trays.'),
    'vitalis_salve': ('Vitalis Salve', 'Drink: heals 3 hearts and regenerates for 10 seconds; clears poison, weakness, nausea, hunger and mining fatigue. The bottle comes back.'),
    'biosurvey_sample': ('Biosurvey Sample', 'From a Pathfinder greenhouse\'s cache. Research: Aurora Biology.'),
    # Pelagia
    'pelagia_tuff': ('Pelagia Tuff', 'Green-grey volcanic tuff: the bedrock of Pelagia\'s islands and sea floor.'),
    'pelagia_sand': ('Pelagia Sand', 'Warm coral-white beach sand. Smelts into glass.'),
    'pelagia_soil': ('Pelagia Soil', 'Dark volcanic island soil.'),
    'coralstone': ('Coralstone', 'Porous pale limestone of Pelagia\'s reefs. 4 → 4 Coralstone Bricks.'),
    'coralstone_bricks': ('Coralstone Bricks', 'Reef limestone, cut and set: it hardens in sea water (resists blasts). Fabricator: Habitat Pressure Plating for underwater bases.'),
    'sunreef_coral': ('Sunreef Coral', 'Branching orange-gold coral of the sunlit reefs.'),
    'spiralpalm': ('Spiralpalm', 'The ringed trunk of a spiral palm. 4 Cloudwood Planks.'),
    'spiralpalm_fronds': ('Spiralpalm Fronds', 'Long green fronds of a spiral palm. Never wither.'),
    'sunfrond': ('Sunfrond', 'A golden beach shrub of Pelagia\'s islands. Yellow dye.'),
    'tidebloom': ('Tidebloom', 'A glowing reef anemone. It stings bare skin (a suit chestplate protects). Magenta dye.'),
    'brightkelp': ('Brightkelp', 'A sunlit reef plant that slowly spreads over the sea floor. Fabricator: the Reef Tonic.'),
    'seagrape_crop': ('Seagrape', None),
    'wave_generator': ('Wave Generator', None),
    'seagrape_cutting': ('Seagrape Cutting', 'Plant under water on any solid floor: Pelagia\'s marine crop grows in four stages with no air needed, only water. Harvest for seagrapes and more cuttings.'),
    'seagrape': ('Seagrape', 'Salty, juicy sea grapes: quick food (3).'),
    'reef_tonic': ('Reef Tonic', 'Drink: heals 2 hearts and gives Resistance for 90 seconds; clears poison, nausea and hunger. The bottle comes back.'),
    'reef_survey_core': ('Reef Survey Core', 'From a Pathfinder reef platform\'s cache. Research: Pelagic Ecology.'),
}
for key, (name, tip) in NAMES.items():
    kind = 'item' if key in ('gossamer_seeds', 'gossamer_silk', 'windglass_shard', 'aerostat_log', 'gossamer_glider',
                             'vitalis_seeds', 'vitalis_root', 'sweetglow_seeds', 'sweetglow_berry', 'biolume',
                             'vitalis_salve', 'biosurvey_sample', 'seagrape_cutting', 'seagrape', 'reef_tonic',
                             'reef_survey_core') else 'block'
    T[f'{kind}.starhaven.{key}'] = name
    if tip:
        T[f'tooltip.starhaven.{key}'] = tip
T['block.starhaven.zephyr_cloud'] = 'Cloud Bank'

# ================================================================== scanner discoveries
DISCOVERIES = {
    'zephyria_aerolith': ('Aerolith', 'Rock riddled with sealed bubbles of light gas: why the landmasses float. Light enough to build with.'),
    'zephyria_windglass': ('Windglass Spires', 'Glass fused where lightning strikes the high meadows; heat-proof and light.'),
    'zephyria_gossamer': ('Gossamer', 'A plant that spins its seeds into silk threads the wind carries off: Zephyria\'s strongest fibre.'),
    'aurora_glowwood': ('Glowwood', 'Giant trees with glowing sap: their light feeds the forest floor at night.'),
    'aurora_glowcap': ('Glowcaps', 'A cave fungus that spreads in the dark and makes biolume, a living light.'),
    'aurora_vitalis': ('Vitalis', 'A meadow root rich in healing compounds: the base of the Vitalis Salve.'),
    'pelagia_sunreef': ('Sunreef', 'Branching coral on porous coralstone, which hardens in sea water.'),
    'pelagia_tidebloom': ('Tidebloom', 'A glowing anemone. Its stinging threads hold the reef\'s defence chemistry.'),
    'pelagia_seagrape': ('Seagrape', 'A marine crop that grows under water from cuttings: Pelagia\'s farm plant.'),
}
for key, (name, text) in DISCOVERIES.items():
    T[f'discovery.starhaven.{key}'] = name
    T[f'discovery.starhaven.{key}.text'] = text

# ================================================================== wildlife (four short lines each, as generate_creature_data.py)
SPECIES = {
    'windray': ('Windray', (
        'Behaviour: sails slowly between the levels on the updrafts, wings rippling. Curious about lights.',
        'Habitat: Zephyria, under the landmasses and high over the valleys.',
        'Adaptations: a wing-wide gas bladder; feathered wing edges that read the thermals.',
        'Materials: none. Harmless.')),
    'puffkin': ('Puffkin', (
        'Behaviour: bobs in flocks over flowers and through the cloud banks; scatters when you come close.',
        'Habitat: Zephyria, near skyblossoms, gossamer and clouds.',
        'Adaptations: a buoyant gas sac; four fanning feelers to steer.',
        'Materials: none. Harmless.')),
    'plumehorn': ('Plumehorn', (
        'Behaviour: grazes the high meadows in small herds right up to the rim; shies away from people.',
        'Habitat: Zephyria, on turf of the landmasses and vales.',
        'Adaptations: ringed horns with feather tufts; wide hooves for soft turf.',
        'Materials: none. Harmless.')),
    'shimmerhorn': ('Shimmerhorn', (
        'Behaviour: a gentle herd grazer that drifts across the meadows and down to the rivers, heads low together.',
        'Habitat: Aurora, the prism meadows and misty vales.',
        'Adaptations: glowing antler-fronds that signal to the herd at night.',
        'Materials: none. Harmless.')),
    'glimmerkit': ('Glimmerkit', (
        'Behaviour: curious; comes to sit and look at anyone carrying a light, then trots off.',
        'Habitat: Aurora, forest floors and meadows.',
        'Adaptations: huge reflective eyes; a glowing tail tip.',
        'Materials: none. Harmless.')),
    'nightwisp': ('Nightwisp', (
        'Behaviour: glides from fern to fern after dark; by day it hangs folded in the canopy.',
        'Habitat: Aurora, near lumen ferns and lilies, at night.',
        'Adaptations: veil wings lit along their ribs.',
        'Materials: none. Harmless.')),
    'thornmaw': ('Thornmaw', (
        'Behaviour: keeps a territory. Come close and it raises and rattles its glowing quills: back away. Linger and it lunges once (1 heart), then leaves.',
        'Habitat: Aurora, forest edges and misty vales. Rare.',
        'Adaptations: a quill crest that warns; a wide, low jaw.',
        'Materials: none. Give it room.')),
    'pearlback': ('Pearlback', (
        'Behaviour: grazes the lagoons and reef flats, unhurried and curious about subs and lights.',
        'Habitat: Pelagia, shallow water near reef plants.',
        'Adaptations: a pearly domed shell; paddle flippers.',
        'Materials: none. Harmless.')),
    'sunskipper': ('Sunskipper', (
        'Behaviour: shoals just under the surface over the reefs; scatters in flashes from swimmers.',
        'Habitat: Pelagia, the sunlit shallows.',
        'Adaptations: mirror-bright scales; wing-like fins.',
        'Materials: none. Harmless.')),
    'shore_strider': ('Shore Strider', (
        'Behaviour: picks along the water\'s edge on stilt legs; steps away from anyone close.',
        'Habitat: Pelagia, beaches near the water.',
        'Adaptations: long legs and a probing bill; wades and swims.',
        'Materials: none. Harmless.')),
}
for sid, (name, lines) in SPECIES.items():
    T[f'entity.starhaven.{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}.text'] = '\n'.join(lines)

# ================================================================== advancements (the `elysian` branch)
ADVANCEMENTS = [   # id, parent, icon, frame, title, description
    ('elysian', 'starhaven:interstellar_route', 'starhaven:lumen_fern', 'goal', 'Elysian', 'Reach the Elysian system'),
    ('zephyria', 'starhaven:elysian', 'starhaven:aerolith', 'task', 'Above the Clouds', 'Set foot on Zephyria'),
    ('aurora', 'starhaven:elysian', 'starhaven:glowwood_leaves', 'task', 'Under the Lights', 'Set foot on Aurora'),
    ('pelagia', 'starhaven:elysian', 'starhaven:sunreef_coral', 'task', 'Tropic of Elysian', 'Set foot on Pelagia'),
    ('elysian_glider', 'starhaven:zephyria', 'starhaven:gossamer_glider', 'task', 'Gossamer Wings', 'Float down on a Gossamer Glider'),
    ('elysian_updraft', 'starhaven:zephyria', 'starhaven:updraft_turbine', 'task', 'Riding the Thermals', 'Run an Updraft Turbine over a deep drop'),
    ('elysian_medicine', 'starhaven:aurora', 'starhaven:vitalis_salve', 'task', 'Living Medicine', 'Drink a Vitalis Salve or a Reef Tonic'),
    ('elysian_wave', 'starhaven:pelagia', 'starhaven:wave_generator', 'task', 'Catch a Wave', 'Run a Wave Generator on the open sea'),
    ('elysian_survey', 'starhaven:elysian', 'starhaven:biosurvey_sample', 'task', 'Pathfinder', 'Recover a research sample from a Pathfinder site'),
]


def advancements():
    for aid, parent, icon, frame, title, desc in ADVANCEMENTS:
        path = os.path.join(DATA, 'advancement', aid + '.json')
        obj = {'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                           'description': {'translate': f'advancements.starhaven.{aid}.description'}, 'frame': frame,
                           'show_toast': True, 'announce_to_chat': frame != 'task'},
               'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': parent}
        with open(path, 'w') as f:
            json.dump(obj, f, indent=2)
        T[f'advancements.starhaven.{aid}.title'] = title
        T[f'advancements.starhaven.{aid}.description'] = desc


# ================================================================== PDA handbook chapters
CHAPTERS = collections.OrderedDict([
    ('elysian_system', ('The Elysian system',
        'A blue-white star about 85 light years from home with three living worlds and a staging orbit. Getting there: '
        'a Wayfarer with the Interstellar Drive, flown by a pilot who knows the Elysian route (its own route research), '
        'and fuel for the longer crossing. Plan the way home before you leave.\n'
        'Zephyria: floating landmasses and waterfalls; updraft power, aerolith, windglass, gossamer.\n'
        'Aurora: breathable forests and meadows; medicine, food, wood.\n'
        'Pelagia: a tropical ocean; wave power, marine farming, reef medicine, coralstone.\n'
        'On each world an old Pathfinder research site lies 96-160 blocks from where ships come in; its cache holds '
        'that world\'s research sample.')),
    ('place_elysian_orbit', ('Elysian Orbit',
        'The system\'s staging point, high over Aurora. Stations work here as in any orbit, and the Survey Scanner '
        'finds the Pathfinder sites on the world below.\n'
        'The sky is the show: a vivid nebula, the blue-white star, and the three worlds close by.\n'
        'The Pathfinder relay drifts somewhere out here; its cache holds one of the three research samples.')),
    ('place_zephyria', ('Zephyria',
        'Environment: three levels - a ground of ridges and deep canyons with lakes, islets in the middle air, and '
        'great floating landmasses above, joined by waterfalls. Cloud banks drift between them. 0.55 g; the air is '
        'thin and oxygen-poor: keep your helmet on.\n'
        'Hazards: the drops. A fall from a rim can still kill despite the low gravity. Cloud banks cushion a fall; '
        'the Gossamer Glider floats you down; a Jetpack lifts you.\n'
        'Resources: aerolith (light building rock, Structural Panels), windglass shards (aerospace parts), gossamer '
        'silk (crop and wild puffs), cloudwood; coal and copper ore in zephyr stone.\n'
        'Base advantages and power: build on a landmass rim and hang an Updraft Turbine over the drop - up to 60 E/t '
        'by day. Gossamer needs open sky; grow it under glass.\n'
        'Science: the Pathfinder aerostat station (Zephyrian Aerology). Wildlife: Windrays, Puffkins, Plumehorns.')),
    ('place_aurora', ('Aurora',
        'Environment: breathable air, 0.85 g. Glowing forests of enormous glowwood trees, colourful prism meadows, '
        'misty vales with rivers and lakes, and caves lit by glowcaps. Auroras fill the sky every night.\n'
        'Hazards: few. The rare Thornmaw keeps a territory: when it rattles its quills, back away and it lets you '
        'go. Nights are dark under the canopy.\n'
        'Resources: vitalis root (medicine) and sweetglow berries (food with night vision) - both crops; biolume from '
        'glowcaps, which spread in the dark (farm them in a cave or a habitat); glowwood; emerald and lapis ore in '
        'aurora stone.\n'
        'Base advantages: crops grow outdoors in the open air; trays and greenhouses still double growth. Power: '
        'solar is weak (a dim, distant star) - wind works, or bring fuel cells.\n'
        'Science: the Pathfinder greenhouse (Aurora Biology). Wildlife: Shimmerhorns, Glimmerkits, Nightwisps, '
        'Thornmaws.')),
    ('place_pelagia', ('Pelagia',
        'Environment: a warm tropical ocean. Volcanic islands with spiral palms, atolls around shallow lagoons, '
        'sunlit reefs, and steep underwater cliffs down to the deep. 0.95 g; the humid air is oxygen-poor: keep your '
        'helmet on.\n'
        'Hazards: tideblooms on the reefs sting bare skin (a suit chestplate protects); the reef edge drops away '
        'into deep water.\n'
        'Resources: seagrape (an underwater crop from cuttings), brightkelp (spreads by itself; the Reef Tonic), '
        'coralstone (bricks that harden in sea water; pressure plating), copper and gold ore in pelagia tuff.\n'
        'Base advantages and power: a Wave Generator on the open sea gives about 40 E/t day and night. The Selkie '
        'and underwater habitats suit the lagoons.\n'
        'Science: the Pathfinder reef platform (Pelagic Ecology). Wildlife: Pearlbacks, Sunskippers, Shore Striders.')),
    ('elysian_power', ('Updrafts and waves',
        'Two generators use what the Elysian worlds have in abundance; both need research from their world\'s '
        'Pathfinder site and work only while their chunk is loaded, like every generator.\n'
        'Updraft Turbine: over a drop of 16+ blocks of open air with open sky above. Deeper is better; by day up to '
        '60 E/t on Zephyria, a third at night; elsewhere only a fraction.\n'
        'Wave Generator: on the sea surface (water right below), open sky above, and open sea in two or more '
        'directions for 24 blocks. About 40 E/t on Pelagia, half on Neridia, a third on Earth.')),
    ('elysian_biotech', ('Elysian biotechnology',
        'Medicine: the Vitalis Salve (vitalis root and biolume) heals 3 hearts and regenerates, clearing poison, '
        'weakness, nausea, hunger and fatigue. The Reef Tonic (brightkelp and seagrape) heals 2 hearts and gives '
        'Resistance. Both are Fabricator blueprints from research; the bottles come back.\n'
        'Crops: gossamer (Zephyria; open sky), vitalis and sweetglow (Aurora; sweetglow ripens only in shade or at '
        'night), all on farmland, Hydroponic Trays or their world\'s turf, in breathable air. Seagrape grows under '
        'water from cuttings, no air needed.\n'
        'Glowcaps spread on their own in the dark; brightkelp spreads over the reef floor.')),
])


def handbook():
    for cid, (title, text) in CHAPTERS.items():
        T[f'handbook.starhaven.{cid}.title'] = title
        T[f'handbook.starhaven.{cid}.text'] = text
    with open(HANDBOOK) as f:
        book = json.load(f)
    for cid in CHAPTERS:
        if cid not in book['chapters']:
            book['chapters'].append(cid)
    with open(HANDBOOK, 'w') as f:
        json.dump(book, f, indent=2, ensure_ascii=False)
        f.write('\n')
    # keep the Stage 5 handbook source in step, so generate_stage5_data.py does not drop these chapters
    if os.path.exists(HANDBOOK_SRC):
        with open(HANDBOOK_SRC) as f:
            src = json.load(f, object_pairs_hook=collections.OrderedDict)
        for cid, (title, text) in CHAPTERS.items():
            if cid not in src['chapters']:
                src['chapters'].append(cid)
            src['text'][f'handbook.starhaven.{cid}.title'] = title
            src['text'][f'handbook.starhaven.{cid}.text'] = text
        with open(HANDBOOK_SRC, 'w') as f:
            json.dump(src, f, indent=2, ensure_ascii=False)
            f.write('\n')


def lang():
    with open(LANG) as f:
        data = json.load(f, object_pairs_hook=collections.OrderedDict)
    data.update(T)
    with open(LANG, 'w') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')


def main():
    advancements()
    handbook()
    lang()
    print(f'Elysian text: {len(T)} entries, {len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} handbook chapters')


if __name__ == '__main__':
    main()
