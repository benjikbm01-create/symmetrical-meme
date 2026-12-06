#!/usr/bin/env python3
"""Stage 6G data: every English text of the Nyx system (places, biomes, blocks, items, tooltips, machines, research,
scan targets, wildlife, hints, messages, advancements), the advancement JSON of the `nyx` branch and the PDA handbook
chapters (merged into tools/data/handbook_en.json and assets/starhaven/handbook.json).

Run: python3 tools/data/generate_stage6_nyx_data.py      (idempotent; only adds/updates Nyx keys; existing key order kept,
new keys appended)

Then run tools/data/generate_ore_data.py (ore names and tooltips need the host block names written here).
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


LANG_KEYS = {
    'itemGroup.starhaven.nyx': 'Starhaven: Nyx',
    # ---- places
    'planet.starhaven.nyx_orbit': 'Nyx Orbit',
    'planet.starhaven.nyx_orbit.desc': 'Above Noctis, a dark globe veined with glowing valleys, in the faint light of Nyx, a dim violet star. The staging point of the Nyx system: Noctis, Glacius and Umbra are short hops away. Solar panels give little here.',
    'planet.starhaven.noctis': 'Noctis',
    'planet.starhaven.noctis.desc': 'A tidally locked world: you live on its twilight band, in an eternal dusk. Dark forests, giant glowing fungi, luminous lakes in deep valleys. 0.85 g, unbreathable air. Life makes the light here. Biolume gel, photophores, optics; coal and lapis.',
    'planet.starhaven.glacius': 'Glacius',
    'planet.starhaven.glacius.desc': 'An enormous frozen world: ice mountains, snowfields, deep ice caves and rare geothermal vales. 1.05 g, thin, bitterly cold air. Deep cold for advanced cryogenics; iron and emerald under the ice.',
    'planet.starhaven.umbra': 'Umbra',
    'planet.starhaven.umbra.desc': 'An airless dark world of rift valleys, floating rocks and gravity wells: glowing columns of weak gravity. 0.55 g. Graviton crystals for propulsion research; diamonds and redstone.',
    # ---- biomes
    'biome.starhaven.noctis_gloomwood': 'Gloomwood',
    'biome.starhaven.noctis_lumen_valley': 'Lumen Valley',
    'biome.starhaven.noctis_fungal_reach': 'Fungal Reach',
    'biome.starhaven.glacius_frozen_plains': 'Frozen Plains',
    'biome.starhaven.glacius_ice_peaks': 'Ice Peaks',
    'biome.starhaven.glacius_geothermal_vale': 'Geothermal Vale',
    'biome.starhaven.umbra_shadow_plains': 'Shadow Plains',
    'biome.starhaven.umbra_rift_valleys': 'Rift Valleys',
    'biome.starhaven.umbra_drift_fields': 'Drift Fields',
    'biome.starhaven.nyx_orbit': 'Nyx Orbit',
    # ---- arrival and safety hints
    'hint.starhaven.arrive_nyx_orbit.title': 'Nyx',
    'hint.starhaven.arrive_nyx_orbit.text': 'A dim violet star and three dark worlds: Noctis (glowing forests), Glacius (ice, deep cold) and Umbra (gravity wells). Sunlight is weak everywhere: bring batteries, and plan power on each world (PDA → Manual → Nyx).',
    'hint.starhaven.arrive_noctis.title': 'Noctis',
    'hint.starhaven.arrive_noctis.text': 'Eternal dusk: Noctis is tidally locked, its star always just below the horizon, so the light here comes from life. A Helmet Lamp or a light in hand keeps the Gloomstalkers away. Solar panels do not work: Wind Turbines on the hills and in the valleys do.',
    'hint.starhaven.arrive_glacius.title': 'Glacius',
    'hint.starhaven.arrive_glacius.text': 'Cold: without Thermal Lining your suit burns twice the air, and the deep ice caves freeze you. Power: a Geothermal Generator over a lava pool (Geothermal Vales, and one beside every ice-core drill station). The deep cold below y 56 runs the Deep Cryo Plant.',
    'hint.starhaven.arrive_umbra.title': 'Umbra',
    'hint.starhaven.arrive_umbra.text': 'No air, little light. Glowing violet columns are gravity wells: inside you jump high, fall softly, and a jump becomes a lift (sneak to drop out). A Gravimetric Generator inside a well is Umbra\'s power.',
    'hint.starhaven.glacius_deep_cold.title': 'Deep cold',
    'hint.starhaven.glacius_deep_cold.text': 'Below y 56 inside the ice the cold goes through an ordinary suit: you start to freeze after 10 seconds. Thermal Lining stops it, and so do a habitat, a vehicle or a bright light source (a lamp, a fire) right where you stand.',
    'hint.starhaven.gravity_well.title': 'Gravity well',
    'hint.starhaven.gravity_well.text': 'Inside the glowing column above a gravity well core gravity is weak: you jump high and fall softly. Jump and keep rising (a slow lift); sneak to drop out. Step off at the top onto a floating rock, or leave the column and drift down.',
    'message.starhaven.gravity_well': 'Gravity well: weak gravity. Jump to ride the lift up, sneak to drop out.',
    'message.starhaven.deep_cold': 'Deep cold: your suit is freezing. Thermal Lining, a habitat or a strong light protects you.',
    'message.starhaven.gravimeter_in_well': 'Gravimeter: %s g outside; you are in a gravity well (top in %s blocks).',
    'message.starhaven.gravimeter_none': 'Gravimeter: %s g. No gravity well within 96 blocks.',
    'message.starhaven.gravimeter_well': 'Gravimeter: %s g. Gravity well %s blocks %s.',
    'direction.starhaven.n': 'north', 'direction.starhaven.ne': 'north-east', 'direction.starhaven.e': 'east',
    'direction.starhaven.se': 'south-east', 'direction.starhaven.s': 'south', 'direction.starhaven.sw': 'south-west',
    'direction.starhaven.w': 'west', 'direction.starhaven.nw': 'north-west',
    # ---- research
    'research.starhaven.research_noctis_ecology': 'Noctis Ecology',
    'research.starhaven.research_noctis_ecology.desc': 'Bioluminescence and the dark food web of Noctis, from an observatory\'s specimens.',
    'research.starhaven.research_noctis_ecology.unlocks': 'Unlocks: Biolens; bulk Lumicap Lanterns; a Helmet Lamp and a Telescope from biolenses.',
    'research.starhaven.research_glacial_cryogeology': 'Glacial Cryogeology',
    'research.starhaven.research_glacial_cryogeology.desc': 'A million years of Glacius\' ice in one core: how the deep cold holds.',
    'research.starhaven.research_glacial_cryogeology.unlocks': 'Unlocks: Deep Cryo Plant; Thermal Lining and Habitat Insulation from cryo crystals; an Interstellar Drive with cryogenic cores.',
    'research.starhaven.research_umbra_gravimetry': 'Umbra Gravimetry',
    'research.starhaven.research_umbra_gravimetry.desc': 'The array\'s record of Umbra\'s gravity wells: gravity that bends.',
    'research.starhaven.research_umbra_gravimetry.unlocks': 'Unlocks: Gravimeter, Gravimetric Generator, Graviton Lattice, an Ion Drive from graviton lattice.',
    # ---- scan targets
    'discovery.starhaven.noctis_lumicap': 'Lumicap',
    'discovery.starhaven.noctis_lumicap.text': 'A giant fungus whose cap glows with its own light. Break the cap for Lumicap Gel: lamps, lenses. The Fungal Reach is full of them.',
    'discovery.starhaven.noctis_starwort': 'Starwort',
    'discovery.starhaven.noctis_starwort.text': 'A water plant that carpets the lake beds of the Lumen Valleys: the reason Noctis\' lakes glow. The rare Nocturne drifts above them.',
    'discovery.starhaven.noctis_gloomwood': 'Gloomwood',
    'discovery.starhaven.noctis_gloomwood.text': 'Noctis\' dark tree: a broad flat crown with glowing seed pods; lantern pods hang from its rim. Wood and planks like any other.',
    'discovery.starhaven.glacius_rime_crystal': 'Rime Crystal',
    'discovery.starhaven.glacius_rime_crystal.text': 'Crystals that grow only in the deep cold of Glacius\' ice caves. They give Cryo Crystals: the Deep Cryo Plant makes them into Cryogenic Cores.',
    'discovery.starhaven.glacius_deep_ice': 'Deep Ice',
    'discovery.starhaven.glacius_deep_ice.text': 'Ancient blue ice under Glacius\' snow, from y 30 to the glacial ice. A Deep Cryo Plant packed in it below y 56 sheds its heat into it.',
    'discovery.starhaven.glacius_geothermal': 'Geothermal Rock',
    'discovery.starhaven.glacius_geothermal.text': 'Warm rock around the lava pools of the Geothermal Vales: Glacius\' power. A Geothermal Generator over the lava gives up to 75 E/t.',
    'discovery.starhaven.umbra_graviton': 'Graviton Crystal',
    'discovery.starhaven.umbra_graviton.text': 'Violet crystals that grow where Umbra\'s gravity bends: in the rift valleys, around gravity wells, under floating rocks. Exotic science material.',
    'discovery.starhaven.umbra_gravity_well': 'Gravity Well',
    'discovery.starhaven.umbra_gravity_well.text': 'A core of folded matter: in a column 3.5 blocks around it and 24 high, gravity is weak. Only Umbra\'s field makes it work.',
    # ---- machines
    'block.starhaven.deep_cryo_plant': 'Deep Cryo Plant',
    'tooltip.starhaven.deep_cryo_plant': 'Advanced cryogenics. Only works on Glacius at or below y 56, packed in by 6+ blocks of glacial or deep ice. 3 Cryo Crystals → Cryogenic Core; 2 Conductive Alloy → 2 Superconductors. 120 E/t.',
    'fabricator.starhaven.desc.deep_cryo_plant': 'Advanced cryogenics in Glacius\' deep cold (y 56 or lower, 6+ ice blocks around): Cryogenic Cores from cryo crystals, and twice the Cryo Condenser\'s superconductors. 120 E/t.',
    'screen.starhaven.deep_cryo_plant.in': 'Cryo crystals ×3 / alloy ×2',
    'screen.starhaven.deep_cryo_plant.out': 'Output',
    'screen.starhaven.deep_cryo_plant.extra': 'Draws %s E/t while working',
    'status.starhaven.deep_cryo_plant.idle': 'Idle.',
    'status.starhaven.deep_cryo_plant.working': 'Deep-cooling (%s E/t).',
    'status.starhaven.deep_cryo_plant.no_power': 'No power (needs %s E/t).',
    'status.starhaven.deep_cryo_plant.full': 'Output full: take it out.',
    'status.starhaven.deep_cryo_plant.no_input': 'Needs 3 Cryo Crystals or 2 Conductive Alloy.',
    'status.starhaven.deep_cryo_plant.wrong_place': 'Too warm: only Glacius\' deep cold is cold enough.',
    'status.starhaven.deep_cryo_plant.not_deep': 'Too high: it needs the deep cold, at or below y 56.',
    'status.starhaven.deep_cryo_plant.no_ice': 'Needs to be packed in ice: 6+ blocks of glacial or deep ice within 2 blocks.',
    'block.starhaven.gravimetric_generator': 'Gravimetric Generator',
    'tooltip.starhaven.gravimetric_generator': 'Power from a gravity well on Umbra: inside the glowing column, up to 45 E/t (less the higher above the core, never below 20).',
    'fabricator.starhaven.desc.gravimetric_generator': 'Umbra\'s power: inside a gravity well\'s column its proof masses swing in the flux. Up to 45 E/t (−1 per block above the core, at least 20).',
    'status.starhaven.env_gen.grav_on': 'Gravity well flux: +%s E/t (%s blocks above the core).',
    'status.starhaven.env_gen.grav_none': 'Not in a gravity well: place it inside a glowing column.',
    'status.starhaven.env_gen.grav_inert': 'No distorted gravity here: it works in Umbra\'s gravity wells.',
    # ---- Fabricator alternatives
    'fabricator.starhaven.desc.biolens': 'An optical lens grown from photophore extract and lumicap gel: Noctis\' optical technology. Telescopes, helmet lamps; observatories later.',
    'fabricator.starhaven.desc.lumicap_lantern_bulk': 'Eight Lumicap Lanterns (light 15) from lumicap gel.',
    'fabricator.starhaven.desc.suit_helmet_lamp_bio': 'A Helmet Lamp from a biolens: no glowstone needed.',
    'fabricator.starhaven.desc.telescope_biolens': 'A Telescope with biolens optics.',
    'fabricator.starhaven.desc.suit_thermal_lining_cryo': 'Thermal Lining from cryo crystals: protects in the deep cold.',
    'fabricator.starhaven.desc.habitat_insulation_cryo': 'Four Habitat Insulation plates from cryo crystals.',
    'fabricator.starhaven.desc.upgrade_interstellar_drive_cryo': 'An Interstellar Drive cooled by Cryogenic Cores: half the superconductors and iridium.',
    'fabricator.starhaven.desc.gravimeter': 'Reads local gravity and points to the nearest gravity well within 96 blocks.',
    'fabricator.starhaven.desc.graviton_lattice': 'Graviton shards set in a superconducting lattice: an interstellar-drive component material.',
    'fabricator.starhaven.desc.upgrade_ion_drive_graviton': 'An Ion Drive with a graviton lattice instead of superconductors.',
    # ---- blocks
    'block.starhaven.noctis_moss': 'Noctis Moss',
    'block.starhaven.noctis_soil': 'Noctis Soil',
    'block.starhaven.noctis_stone': 'Noctis Stone',
    'block.starhaven.gloomwood_log': 'Gloomwood Log',
    'block.starhaven.gloomwood_planks': 'Gloomwood Planks',
    'block.starhaven.gloomwood_canopy': 'Gloomwood Canopy',
    'block.starhaven.lumicap': 'Lumicap',
    'block.starhaven.lumicap_stem': 'Lumicap Stem',
    'block.starhaven.duskfern': 'Duskfern',
    'block.starhaven.shadebloom': 'Shadebloom',
    'block.starhaven.glimmershroom': 'Glimmershroom',
    'block.starhaven.veilgrass': 'Veilgrass',
    'block.starhaven.lantern_pod': 'Lantern Pod',
    'block.starhaven.starwort': 'Starwort',
    'block.starhaven.lumicap_lantern': 'Lumicap Lantern',
    'block.starhaven.rime_snow': 'Rime Snow',
    'block.starhaven.glacial_ice': 'Glacial Ice',
    'block.starhaven.deep_ice': 'Deep Ice',
    'block.starhaven.glacius_rock': 'Glacius Rock',
    'block.starhaven.rime_crystal': 'Rime Crystal',
    'block.starhaven.geothermal_rock': 'Geothermal Rock',
    'block.starhaven.frostbloom': 'Frostbloom',
    'block.starhaven.rime_lichen': 'Rime Lichen',
    'block.starhaven.thermal_moss': 'Thermal Moss',
    'block.starhaven.umbra_regolith': 'Umbra Regolith',
    'block.starhaven.umbra_stone': 'Umbra Stone',
    'block.starhaven.graviton_crystal': 'Graviton Crystal',
    'block.starhaven.gravity_well_core': 'Gravity Well Core',
    'block.starhaven.voidbloom': 'Voidbloom',
    'block.starhaven.umbral_thistle': 'Umbral Thistle',
    'block.starhaven.drift_moss': 'Drift Moss',
    # ---- items
    'item.starhaven.lumicap_gel': 'Lumicap Gel',
    'item.starhaven.photophore_extract': 'Photophore Extract',
    'item.starhaven.biolens': 'Biolens',
    'item.starhaven.noctis_specimen': 'Noctis Specimen Case',
    'item.starhaven.cryo_crystal': 'Cryo Crystal',
    'item.starhaven.cryogenic_core': 'Cryogenic Core',
    'item.starhaven.ice_core_sample': 'Ice Core Sample',
    'item.starhaven.graviton_shard': 'Graviton Shard',
    'item.starhaven.graviton_lattice': 'Graviton Lattice',
    'item.starhaven.gravimeter': 'Gravimeter',
    'item.starhaven.gravimetric_log': 'Gravimetric Log',
    # ---- tooltips
    'tooltip.starhaven.noctis_moss': 'Dark moss of Noctis\' forest floor. Noctis plants grow on it.',
    'tooltip.starhaven.gloomwood_log': 'The dark wood of Noctis\' trees. 4 planks; burns like wood.',
    'tooltip.starhaven.gloomwood_planks': 'Deep violet boards: work like any planks.',
    'tooltip.starhaven.gloomwood_canopy': 'The crown of a gloomwood with faintly glowing seed pods (light 4). Drops itself with shears or silk touch.',
    'tooltip.starhaven.lumicap': 'The glowing cap of a giant fungus (light 12). Break it for 1-3 Lumicap Gel; silk touch keeps the block.',
    'tooltip.starhaven.duskfern': 'A glowing fern (light 7) of the forest floor. Cyan dye.',
    'tooltip.starhaven.shadebloom': 'A dark flower with a magenta glow (light 5). With two glimmershrooms and a bottle: Photophore Extract.',
    'tooltip.starhaven.glimmershroom': 'A small glowing mushroom (light 9); grows on bare stone too, so Noctis\' caves glow.',
    'tooltip.starhaven.veilgrass': 'Tall dark grass of the gloomwood.',
    'tooltip.starhaven.lantern_pod': 'A glowing seed pod (light 13) hanging under a solid block.',
    'tooltip.starhaven.starwort': 'Glowing water plant (light 11) of Noctis\' lake beds. Plant it under water.',
    'tooltip.starhaven.lumicap_lantern': 'A cool, steady living light (15). 4 Lumicap Gel + glass → 2 lamps.',
    'tooltip.starhaven.lumicap_gel': 'Glowing gel from lumicap caps. Lamps; with photophore extract, Biolenses.',
    'tooltip.starhaven.photophore_extract': 'Light-making proteins of Noctis\' fungi and flowers: 2 glimmershrooms + 1 shadebloom + a bottle. Fabricator: Biolens.',
    'tooltip.starhaven.biolens': 'A grown optical lens. Fabricator: telescopes, helmet lamps. Intended for observatories (Stage 6).',
    'tooltip.starhaven.noctis_specimen': 'Preserved specimens from a bioluminescence observatory. Research: Noctis Ecology.',
    'tooltip.starhaven.rime_snow': 'Glacius\' snow cover.',
    'tooltip.starhaven.glacial_ice': 'Hard glacial ice, a little slippery. Needs a pickaxe.',
    'tooltip.starhaven.deep_ice': 'Ancient blue ice from y 30 up under the glacial ice. The Deep Cryo Plant needs it around.',
    'tooltip.starhaven.rime_crystal': 'Crystals of the deep cold (light 6). Drop 1-2 Cryo Crystals; needs an iron pickaxe.',
    'tooltip.starhaven.geothermal_rock': 'Warm rock around the Geothermal Vales\' lava pools. Steams in the cold.',
    'tooltip.starhaven.frostbloom': 'A hardy glowing flower on the snow (light 3). White dye.',
    'tooltip.starhaven.thermal_moss': 'Glowing moss (light 5) that only grows by Glacius\' warm vents.',
    'tooltip.starhaven.cryo_crystal': 'Holds the deep cold. Deep Cryo Plant: 3 → Cryogenic Core. Fabricator: Thermal Lining, insulation.',
    'tooltip.starhaven.cryogenic_core': 'Advanced cooling component, only made in Glacius\' deep cold. Fabricator: Interstellar Drive. Intended for advanced drives and observatory sensors (Stage 6).',
    'tooltip.starhaven.ice_core_sample': 'An ice core from a drill station. Research: Glacial Cryogeology.',
    'tooltip.starhaven.umbra_regolith': 'Umbra\'s dark dust.',
    'tooltip.starhaven.graviton_crystal': 'Violet crystal grown in bent gravity (light 9). Drops 1-2 Graviton Shards; needs an iron pickaxe.',
    'tooltip.starhaven.gravity_well_core': 'The source of a gravity well (light 15). On Umbra: weak gravity in a column 3.5 blocks around it, 24 high. Elsewhere inert. Needs an iron pickaxe; can be moved.',
    'tooltip.starhaven.voidbloom': 'A violet flower (light 6) that sheds rising motes. Purple dye.',
    'tooltip.starhaven.umbral_thistle': 'A spiny grey plant of Umbra\'s dust. Gray dye.',
    'tooltip.starhaven.drift_moss': 'Faintly glowing moss on floating rocks (light 2).',
    'tooltip.starhaven.graviton_shard': 'Exotic matter from bent gravity. Fabricator: Gravimeter, Gravimetric Generator, Graviton Lattice.',
    'tooltip.starhaven.graviton_lattice': 'Interstellar-drive component material. Fabricator: an Ion Drive. Intended for advanced interstellar drives (Stage 6).',
    'tooltip.starhaven.gravimeter': 'Use it: shows the gravity here and the distance and direction of the nearest gravity well (96 blocks).',
    'tooltip.starhaven.gravimetric_log': 'The record of a gravimetric array. Research: Umbra Gravimetry.',
    # ---- advancements (the nyx branch)
    'advancements.starhaven.nyx.title': 'Under a Violet Star',
    'advancements.starhaven.nyx.description': 'Reach the Nyx system.',
    'advancements.starhaven.noctis.title': 'Where Life Makes the Light',
    'advancements.starhaven.noctis.description': 'Land on Noctis.',
    'advancements.starhaven.glacius.title': 'Ten Thousand Winters',
    'advancements.starhaven.glacius.description': 'Land on Glacius.',
    'advancements.starhaven.umbra.title': 'Bent Gravity',
    'advancements.starhaven.umbra.description': 'Land on Umbra.',
    'advancements.starhaven.nyx_gravity_well.title': 'Going Up',
    'advancements.starhaven.nyx_gravity_well.description': 'Step into one of Umbra\'s gravity wells.',
    'advancements.starhaven.nyx_deep_cryo.title': 'Deep Cold',
    'advancements.starhaven.nyx_deep_cryo.description': 'Make something in a Deep Cryo Plant.',
    'advancements.starhaven.nyx_survey.title': 'The Deep Survey',
    'advancements.starhaven.nyx_survey.description': 'Complete Noctis Ecology, Glacial Cryogeology and Umbra Gravimetry.',
    # ---- wildlife
    'message.starhaven.creature.gloomstalker_warning': 'A Gloomstalker is flaring its frill at you - back away, or raise a light.',
}

# Wildlife: name and four PDA lines (behaviour, habitat, adaptations, materials)
SPECIES = {
    'lumenfly': ('Lumenfly', (
        'Behaviour: drifts in glowing swarms over duskferns and shadeblooms; gathers around lamps and lights in hand.',
        'Habitat: Noctis, a few blocks over the forest and valley floor.',
        'Adaptations: a lit abdomen and glowing wing veins: the swarm signals with light.',
        'Materials: none. Harmless.')),
    'duskhorn': ('Duskhorn', (
        'Behaviour: comes out at night in small herds to crop the moss. Light-shy: backs away from lamps and helmet lamps.',
        'Habitat: Noctis, Gloomwood and Lumen Valleys, at night.',
        'Adaptations: huge dark eyes, swept horns with glowing tips, long legs.',
        'Materials: none. Harmless; runs when hurt.')),
    'gloomstalker': ('Gloomstalker', (
        'Behaviour: guards its patch of forest. Come close and it raises its glowing frill and rattles: back away. Linger in the dark and it nips once (1 heart). A light keeps it off.',
        'Habitat: Noctis, Gloomwood and Fungal Reach, on the ground.',
        'Adaptations: a frill of photophores, six legs, eyes for near-darkness.',
        'Materials: none. Carry a light.')),
    'nocturne': ('Nocturne', (
        'Behaviour: a rare, house-sized drifter that pulses slowly over the luminous lakes. Curious; utterly harmless.',
        'Habitat: Noctis, over the starwort lakes of the Lumen Valleys.',
        'Adaptations: a translucent bell full of light, trailing veils.',
        'Materials: none. A rare sight: few see one.')),
    'rimeback': ('Rimeback', (
        'Behaviour: herds that scrape the snow for lichen and frostblooms, keeping together.',
        'Habitat: Glacius, Frozen Plains and Geothermal Vales.',
        'Adaptations: shaggy white coat, crystal spines along the back, broad hooves.',
        'Materials: none. Calm; runs when hurt.')),
    'icewisp': ('Icewisp', (
        'Behaviour: small glowing fliers that dance around cryo crystals and the warm vents, and come to lamps.',
        'Habitat: Glacius, near rime crystals, thermal moss and frostblooms.',
        'Adaptations: a glowing ice-blue core in a frosted shell.',
        'Materials: none. Harmless.')),
    'voidskate': ('Voidskate', (
        'Behaviour: glides on the currents around gravity wells and rests under floating rocks; skittish.',
        'Habitat: Umbra, near graviton crystals and gravity wells.',
        'Adaptations: a flat dark wing with glowing violet seams, a whip tail.',
        'Materials: none. Harmless.')),
}

ADVANCEMENTS = {   # id -> (icon, frame, parent)
    'nyx': ('starhaven:lumicap', 'goal', 'starhaven:interstellar_route'),
    'noctis': ('starhaven:duskfern', 'task', 'starhaven:nyx'),
    'glacius': ('starhaven:rime_crystal', 'task', 'starhaven:nyx'),
    'umbra': ('starhaven:graviton_crystal', 'task', 'starhaven:nyx'),
    'nyx_gravity_well': ('starhaven:gravity_well_core', 'task', 'starhaven:umbra'),
    'nyx_deep_cryo': ('starhaven:cryogenic_core', 'task', 'starhaven:glacius'),
    'nyx_survey': ('starhaven:biolens', 'challenge', 'starhaven:nyx'),
}

HINT_IDS = ['arrive_nyx_orbit', 'arrive_noctis', 'arrive_glacius', 'arrive_umbra', 'glacius_deep_cold', 'gravity_well']

# PDA handbook chapters (Manual tab). No spoilers: what each place is like, what it is for, how to stay alive.
CHAPTERS = {
    'nyx_system': ('The Nyx system', [
        'Nyx is a dim violet star about 110 light years from the Sun, with three dark, cold worlds and a staging orbit. Reaching it needs a Wayfarer with an Interstellar Drive and a pilot who knows the charted route to Nyx.',
        'Light: the star is faint. Solar panels give 40 % of Earth\'s output in orbit and far less on the surfaces (Umbra 15 %, Glacius 20 %, and nothing on Noctis, where the star never rises). Every world has its own power answer: wind on Noctis, geothermal pools on Glacius, gravity wells on Umbra. Bring batteries.',
        'Science: each world has Deep Survey stations, automated outposts that went quiet. Each holds a research sample (Noctis Ecology, Glacial Cryogeology, Umbra Gravimetry) and supplies. One lies 96-160 blocks from where ships land, then one in each 320-block region.',
        'Everyday ores: coal and lapis on Noctis, iron and emerald on Glacius, diamond and redstone on Umbra.']),
    'place_nyx_orbit': ('Nyx orbit', [
        'Above Noctis\' dark globe, its valleys traced in light; Glacius and Umbra hang nearby, the violet star small and dim. A dense starfield and a great nebula fill the sky.',
        'Found a station with a Station Kit as in any orbit. An Orbital Survey Scanner here maps the Deep Survey stations on Noctis below.',
        'A drifting relay buoy lies out here too, one in each 512-block region: its cache holds supplies and one of the three research samples.']),
    'place_noctis': ('Noctis', [
        'Environment: Noctis is tidally locked; its habitable band lies on the terminator in an eternal dusk, the star just below the horizon. Little light reaches it, but its life glows. Dark gloomwood forests with glowing pods, giant lumicap fungi in the Fungal Reach, luminous starwort lakes in the deep Lumen Valleys, needle spires, glowing caverns. 0.85 g, unbreathable air.',
        'Hazards: darkness, and the Gloomstalker, which warns before it nips: back away or raise a light. A Helmet Lamp gives you night vision in the dark and keeps light-shy animals away.',
        'Resources: Lumicap Gel from lumicap caps (Lumicap Lanterns, light 15), Photophore Extract (2 glimmershrooms, a shadebloom, a bottle), Biolens (Fabricator, after Noctis Ecology); gloomwood; coal and lapis in Noctis stone.',
        'Base advantages: building materials and light everywhere; the best place for optics. Power: Wind Turbines on the hills and in the valleys (Noctis has air); solar panels do not work (the star never rises).',
        'Science: Noctis Ecology from the bioluminescence observatories (a cracked glass dome over a lab). Scan the lumicaps, the starwort, the gloomwoods and four species of wildlife.']),
    'place_glacius': ('Glacius', [
        'Environment: an enormous frozen world: snowfields, ice mountains up to y 200, ancient deep ice under the snow (from y 30 up), ice caves through it, and rare Geothermal Vales with steaming lava pools. 1.05 g, thin cold air.',
        'Hazards: cold (without Thermal Lining your suit uses twice the air) and the deep cold: in the ice caves below y 56 an ordinary suit freezes after 10 seconds. Thermal Lining, a habitat, a vehicle or a strong light where you stand protects you. Landing and leaving cost more fuel (heavy, thin air).',
        'Resources: Cryo Crystals from rime crystals in the deep caves; deep and glacial ice; iron and rare emerald in Glacius rock under the ice.',
        'Base advantages: the Deep Cryo Plant works only here (y 56 or lower, packed in ice): Cryogenic Cores, and twice the superconductors of a Cryo Condenser. The ordinary Cryo Condenser works too (a frozen world).',
        'Power: Geothermal Generators over the lava pools of the vales and of the drill stations (25 E/t per lava block below, up to 75); wind is weak in the thin air.',
        'Science: Glacial Cryogeology from the ice-core drill stations (a derrick over a shaft, a hut, a rack of cores, and the steaming geothermal pool that powered it).']),
    'place_umbra': ('Umbra', [
        'Environment: an airless dark world of shadow plains, rift valleys 60 blocks deep, twisted ridges, floating rocks and violet graviton crystals. 0.55 g.',
        'Gravity wells: a glowing core in the ground and a column of rising violet motes 3.5 blocks around it, 24 high. Inside you jump high and fall softly; a jump turns into a slow lift; sneak to drop out. Nothing else changes: building, items and the ground are ordinary. Floating rocks often stand beside a well\'s column.',
        'Hazards: vacuum and darkness (Helmet Lamp), falls in the rifts.',
        'Resources: Graviton Shards (iron pickaxe), diamond and redstone in Umbra stone. A Gravimeter finds wells.',
        'Base advantages and power: a Gravimetric Generator inside a well makes up to 45 E/t; cores can be mined and placed elsewhere on Umbra to make your own lift well.',
        'Science: Umbra Gravimetry from the gravimetric arrays (six pylons around a gravity well, an instrument hut).']),
    'nyx_equipment': ('Nyx: equipment and research', [
        'Bring: Thermal Lining (Glacius), a Helmet Lamp (Noctis, Umbra), batteries and a way to make power, a Jetpack for Umbra\'s rifts.',
        'Noctis Ecology: Biolens; 8 Lumicap Lanterns at once; Helmet Lamp and Telescope from biolenses.',
        'Glacial Cryogeology: Deep Cryo Plant; Thermal Lining and Habitat Insulation from cryo crystals; Interstellar Drive with Cryogenic Cores.',
        'Umbra Gravimetry: Gravimeter, Gravimetric Generator, Graviton Lattice, Ion Drive from a graviton lattice.',
        'What comes later: biolenses for observatories, cryogenic cores and graviton lattice for advanced interstellar drives.']),
}


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    data.update(LANG_KEYS)
    for sid, (name, lines) in SPECIES.items():
        data[f'entity.starhaven.{sid}'] = name
        data[f'discovery.starhaven.creature_{sid}'] = name
        data[f'discovery.starhaven.creature_{sid}.text'] = '\n'.join(lines)
    # handbook
    with open(HANDBOOK, encoding='utf-8') as f:
        book = json.load(f)
    for cid, (title, paras) in CHAPTERS.items():
        if cid not in book['chapters']:
            book['chapters'].append(cid)
        book['text'][f'handbook.starhaven.{cid}.title'] = title
        book['text'][f'handbook.starhaven.{cid}.text'] = '\n'.join(paras)
    write(HANDBOOK, book)
    write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
    data.update(book['text'])
    write(LANG, data)
    return len(LANG_KEYS) + 3 * len(SPECIES) + 2 * len(CHAPTERS)


def advancements():
    for aid, (icon, frame, parent) in ADVANCEMENTS.items():
        write(os.path.join(DATA, 'advancement', f'{aid}.json'), {
            'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                        'description': {'translate': f'advancements.starhaven.{aid}.description'},
                        'frame': frame, 'show_toast': True, 'announce_to_chat': frame != 'task'},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': parent})


def main():
    n = lang()
    advancements()
    for h in HINT_IDS:
        assert f'hint.starhaven.{h}.title' in LANG_KEYS and f'hint.starhaven.{h}.text' in LANG_KEYS, h
    print(f'Nyx: {n} text entries, {len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} handbook chapters')


if __name__ == '__main__':
    main()
