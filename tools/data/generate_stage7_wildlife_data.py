#!/usr/bin/env python3
"""Stage 7F data (workstream 7F: wildlife, farming, cooking): every English text of the new items, blocks, potions,
effects, the two hunters, the Galley and Discovery Log screens and the PDA chapter; the creature PDA entries brought up
to date (temperament and what each species drops); the entity loot tables (from the same drop table as
com.starhaven.wildlife.CreatureDrops — the GameTest compares them); the block loot tables (Galley, saplings, and a sapling
chance on the alien leaves and caps); the vanilla recipes (Galley, cooking the catch, gel and fangs); item tags.

Run AFTER the older generators (it updates the creature texts they write):
    python3 tools/data/generate_stage7_wildlife_data.py
Textures and models: tools/art/generate_textures_stage7_wildlife.py; hunter models: tools/art/generate_creatures_stage7.py.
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


# ------------------------------------------------------------------ drops (mirror of CreatureDrops.java)
def d(item, lo, hi):
    return (item if ':' in item else 'starhaven:' + item, lo, hi, 1.0)


def c(item, chance):
    return (item if ':' in item else 'starhaven:' + item, 1, 1, chance)


DROPS = {
    'frostglint': [d('raw_alien_fillet', 0, 1), c('shimmer_scale', 0.15)],
    'ventshell': [d('raw_shellmeat', 1, 2)],
    'lantern_bell': [d('buoyant_gel', 0, 1), d('minecraft:glow_ink_sac', 0, 1)],
    'ribbonjaw': [d('raw_alien_fillet', 1, 2), d('predator_fang', 1, 1)],
    'veilwhale': [],
    'mossback': [d('raw_grazer_meat', 1, 3), d('minecraft:leather', 0, 2)],
    'spore_crawler': [],
    'parasol_glider': [],
    'glowmoth': [d('minecraft:glowstone_dust', 0, 1)],
    'reefdart': [d('raw_alien_fillet', 0, 1), c('shimmer_scale', 0.2)],
    'lantern_slug': [d('minecraft:glow_ink_sac', 0, 1)],
    'deepwing': [],
    'seep_crab': [d('raw_shellmeat', 1, 1)],
    'cloudbell': [d('buoyant_gel', 1, 2)],
    'shardwing': [],
    'cinder_skink': [c('ember_gland', 0.35)],
    'ash_delver': [d('delver_claw', 1, 1)],
    'ore_grazer': [d('raw_grazer_meat', 1, 2), d('minecraft:iron_nugget', 1, 3)],
    'ferrowing': [d('minecraft:iron_nugget', 0, 2)],
    'storm_skimmer': [],
    'coil_snail': [d('raw_shellmeat', 1, 1)],
    'slag_beetle': [c('ember_gland', 0.5)],
    'ember_ray': [d('ember_gland', 1, 1)],
    'windray': [],
    'puffkin': [d('buoyant_gel', 0, 1)],
    'plumehorn': [d('raw_grazer_meat', 1, 2), d('minecraft:feather', 0, 2)],
    'shimmerhorn': [d('raw_grazer_meat', 1, 3), d('minecraft:leather', 0, 2)],
    'glimmerkit': [],
    'nightwisp': [d('minecraft:glowstone_dust', 0, 1)],
    'thornmaw': [d('predator_fang', 1, 2)],
    'pearlback': [d('raw_shellmeat', 1, 2)],
    'sunskipper': [d('raw_alien_fillet', 0, 1), c('shimmer_scale', 0.25)],
    'shore_strider': [d('minecraft:feather', 0, 2)],
    'lumenfly': [d('minecraft:glowstone_dust', 0, 1)],
    'duskhorn': [d('raw_grazer_meat', 1, 2), d('minecraft:leather', 0, 1)],
    'gloomstalker': [d('predator_fang', 1, 1)],
    'nocturne': [],
    'rimeback': [d('raw_grazer_meat', 1, 3), d('minecraft:white_wool', 0, 2)],
    'icewisp': [],
    'voidskate': [],
    'scorchback': [d('predator_fang', 1, 1), c('ember_gland', 0.5)],
    'riftcrawler': [d('predator_fang', 1, 1)],
}
RARE = {'veilwhale', 'deepwing', 'nocturne'}
COOKED = {'starhaven:raw_grazer_meat': 'starhaven:grazer_steak', 'starhaven:raw_alien_fillet': 'starhaven:seared_fillet',
          'starhaven:raw_shellmeat': 'starhaven:steamed_shellmeat'}

NAMES = {
    'starhaven:raw_grazer_meat': 'Raw Grazer Meat', 'starhaven:grazer_steak': 'Grazer Steak',
    'starhaven:raw_alien_fillet': 'Raw Alien Fillet', 'starhaven:seared_fillet': 'Seared Fillet',
    'starhaven:raw_shellmeat': 'Raw Shellmeat', 'starhaven:steamed_shellmeat': 'Steamed Shellmeat',
    'starhaven:buoyant_gel': 'Buoyant Gel', 'starhaven:ember_gland': 'Ember Gland', 'starhaven:shimmer_scale': 'Shimmer Scale',
    'starhaven:delver_claw': 'Delver Claw', 'starhaven:predator_fang': 'Predator Fang',
    'minecraft:leather': 'Leather', 'minecraft:feather': 'Feathers', 'minecraft:iron_nugget': 'Iron Nuggets',
    'minecraft:glowstone_dust': 'Glowstone Dust', 'minecraft:glow_ink_sac': 'Glow Ink Sacs', 'minecraft:white_wool': 'White Wool',
}

# ------------------------------------------------------------------ temperament and behaviour text
TEMPER_LINE = {
    'ventshell': 'Behaviour: walks from vent to vent, grazing the warm rock; shy of bright lamps. Neutral: strike it and it pinches back (1 heart).',
    'mossback': 'Behaviour: grazes moss in small herds that keep together and drop their heads to feed as one. Neutral: hurt one and the herd turns on you (1.5 hearts a butt) until you back off.',
    'seep_crab': 'Behaviour: picks at methane seeps on the shore and scuttles sideways from anyone close. Neutral: a cornered crab pinches (half a heart).',
    'ore_grazer': 'Behaviour: grazes in small herds, licking metal lichen off the rock. Neutral and armoured: hurt one and the herd charges (2 hearts).',
    'slag_beetle': 'Behaviour: keeps a patch beside its fissure. Come close and it rears, clicks its mandibles and its glowing seam flickers: back away. Linger and it bites once (1 heart) - and the bite burns.',
    'ember_ray': 'Behaviour: soars in the hot updrafts above the fissures. Neutral: strike one and it sweeps at you with burning wings (1 heart, sets you alight).',
    'plumehorn': 'Behaviour: grazes the high meadows in small herds right up to the rim; shies away from people. Neutral: hurt one and the herd butts back (1 heart).',
    'shimmerhorn': 'Behaviour: a gentle herd grazer that drifts across the meadows and down to the rivers. Neutral: hurt one and the herd defends it (1.5 hearts).',
    'duskhorn': 'Behaviour: comes out at night in small herds to crop the moss; backs away from lamps. Neutral: hurt one and the herd defends it (1 heart).',
    'rimeback': 'Behaviour: herds that scrape the snow for lichen and frostblooms, keeping together. Neutral: hurt one and the herd charges (1.5 hearts).',
    'gloomstalker': 'Behaviour: a hunter of the dark. It comes for anyone on foot it sees within 10 blocks without a light, frill raised and rattling, and bites (1.5 hearts). A lamp in hand or a helmet lamp keeps it away entirely.',
}

HUNTERS = {
    'scorchback': ('Scorchback', [
        'Behaviour: hunts the fissure fields in pairs. It comes for anyone it sees within 12 blocks and bites (2 hearts); the bite burns. It gives up beyond its range or after a while. None on Peaceful.',
        "Habitat: Infernum's fissure fields and ash basins, near the magma fissures.",
        'Adaptations: basalt plates split by glowing slag seams; unhurt by heat and fire.',
    ], 'A Scorchback has seen you - its seams flare and it charges!'),
    'riftcrawler': ('Riftcrawler', [
        'Behaviour: an ambusher of the rift valleys. It waits in the dark stone and rushes anyone it sees within 10 blocks, raking with its forelimbs (1.5 hearts). It gives up beyond its range. None on Peaceful.',
        "Habitat: Umbra's rift valleys and shadow plains, on the dark stone.",
        'Adaptations: long jointed legs for the low-gravity rifts; raptorial forelimbs; violet eyes for near-darkness.',
    ], 'A Riftcrawler unfolds from the stone and rushes you!'),
}


def materials(sp):
    drops = DROPS[sp]
    if not drops:
        return 'Materials: none.' + (' A rare sight: nothing is worth hunting it for.' if sp in RARE else '')
    names = ', '.join(NAMES[i] for i, *_ in drops)
    return f'Materials: {names}.'


def creature_texts(lang):
    out = {}
    for sp in DROPS:
        key = f'discovery.starhaven.creature_{sp}.text'
        if sp in HUNTERS:
            title, lines, msg = HUNTERS[sp]
            out[f'entity.starhaven.{sp}'] = title
            out[f'discovery.starhaven.creature_{sp}'] = title
            out[key] = '\n'.join(lines + [materials(sp)])
            out[f'message.starhaven.creature.hostile_{sp}'] = msg
            continue
        lines = lang[key].split('\n')
        if sp in TEMPER_LINE:
            lines[0] = TEMPER_LINE[sp]
        lines[-1] = materials(sp)
        out[key] = '\n'.join(lines)
    out['message.starhaven.creature.hostile_gloomstalker'] = 'A Gloomstalker is coming for you in the dark - raise a light!'
    out['message.starhaven.creature.slag_beetle_warning'] = 'A Slag Beetle rears and clicks at you - back away from its fissure.'
    return out


# ------------------------------------------------------------------ items, blocks, potions, effects
ITEMS = {
    'raw_grazer_meat': ('Raw Grazer Meat', 'Meat of an alien herd grazer. Cook it (furnace, smoker, campfire or Galley) or stew it.'),
    'grazer_steak': ('Grazer Steak', 'Seared grazer meat: as filling as a steak.'),
    'raw_alien_fillet': ('Raw Alien Fillet', 'A fillet from an alien fish. Better cooked; the Galley makes chowder and jerky of it.'),
    'seared_fillet': ('Seared Fillet', 'A cooked alien fish fillet.'),
    'raw_shellmeat': ('Raw Shellmeat', 'From alien crabs, snails and shell-grazers. Cook it, or use it in Galley meals.'),
    'steamed_shellmeat': ('Steamed Shellmeat', 'Tender cooked shellmeat.'),
    'buoyant_gel': ('Buoyant Gel', "From Cloudbells, Puffkins and Lantern Bells. Brewing: Awkward Potion + gel = Skystride (jump and slow fall). Two make a slime ball."),
    'ember_gland': ('Ember Gland', 'The heat organ of lava-world animals. Brewing: Awkward Potion + gland = Fire Resistance. The Galley puts it in a chili.'),
    'shimmer_scale': ('Shimmer Scale', 'A bright scale from schooling fish (Sunskippers, Reefdarts, Frostglints). Brewing: Awkward Potion + scale = Tidecurrent (swim fast).'),
    'delver_claw': ('Delver Claw', "An Ash Delver's digging claw. Brewing: Awkward Potion + claw = Delving (Haste)."),
    'predator_fang': ('Predator Fang', 'From the hunters and the territorial predators. Brewing: Awkward Potion + fang = Quillguard. Grinds into bone meal.'),
    'grazer_stew': ('Grazer Stew', 'Galley: grazer meat, a sunpod, a carrot, potato or beetroot, a bowl. Very filling.'),
    'reef_chowder': ('Reef Chowder', 'Galley: a fillet, shellmeat, seagrape or kelp, a bowl.'),
    'frontier_chili': ('Frontier Chili', 'Galley: grazer meat, an ember gland, a sunpod, a bowl. Fire Resistance for a minute: for the edge of a lava field.'),
    'vitalis_broth': ('Vitalis Broth', 'Galley: a vitalis root and shellmeat in a bowl. Regeneration for 10 seconds.'),
    'sweetglow_tart': ('Sweetglow Tart', 'Galley: two sweetglow berries, wheat and an egg (makes two). Night Vision for 2 minutes.'),
    'stuffed_sunpod': ('Stuffed Sunpod', 'Galley: a sunpod, shellmeat and wheat or bread.'),
    'trail_ration': ('Trail Ration', 'Galley: a grazer steak, a sunpod and seagrape or berries (makes three). Quick to eat, stacks to 64: expedition food.'),
    'diver_jerky': ('Diver\'s Jerky', 'Galley: a fillet and kelp (makes two). Quick to eat; Dolphin\'s Grace for 30 seconds.'),
}
BLOCKS = {
    'galley': ('Galley', 'A cooking station for any base, habitat or the Odyssey: put ingredients in (any order) and it cooks the meal they make. No fuel or power needed. The recipe list is on its screen.'),
    'parasol_sprout': ('Parasol Sprout', 'Grows into a parasol tree (sporewood). Plant on dirt or grass in light; bone meal helps.'),
    'cloudwood_sapling': ('Cloudwood Sapling', 'Grows into a plume tree (cloudwood). Wants open sky. Bone meal helps.'),
    'glowwood_sapling': ('Glowwood Sapling', 'Grows into a small glowwood with a duskbloom crown; four in a 2x2 square grow a giant glowwood.'),
    'spiralpalm_sprout': ('Spiral Palm Sprout', 'Grows into a spiral palm. Wants open sky. Bone meal helps.'),
    'gloomwood_sapling': ('Gloomwood Sapling', 'Grows into a gloomwood. A shade-lover: it grows only out of bright light (at night, under a roof).'),
    'lumicap_spore': ('Lumicap Spore', 'Grows into a giant glowing lumicap, in the dark like a mushroom.'),
}
POTIONS = {
    'skystride': 'Skystride', 'tidecurrent': 'Tidecurrent', 'delving': 'Delving', 'quillguard': 'Quillguard',
    'radiation_ward': 'Radiation Ward', 'hushed': 'Hushed Step',
}
EFFECTS = {
    'radiation_ward': ('Radiation Ward', 'Radiation builds half as fast (shielding still does the real work).'),
    'hushed': ('Hushed Step', 'Wildlife does not notice you unless you hurt it.'),
    'quillguard': ('Quillguard', 'Whatever strikes you in melee is pricked back.'),
}

LIKING = {
    'any': 'Grows at home: on dirt or grass; bone meal spreads it.',
    'sun': 'Grows at home: on dirt or grass under open sky; bone meal spreads it.',
    'shade': 'Grows at home: a shade-lover - bone meal spreads it only out of bright light (at night, indoors, in a cave).',
    'warm': 'Grows at home: bone meal spreads it only near something hot (lava, magma, fire, a lit campfire).',
    'cold': 'Grows at home: bone meal spreads it only near snow or ice, or in a cold biome.',
    'wet': 'Grows at home: bone meal spreads it only near water.',
    'underwater': 'Grows at home: under water on a solid floor; bone meal spreads it to free water beside it.',
    'hanging': 'Grows at home: hangs under a ceiling; bone meal lengthens it (up to 4 blocks).',
}

FLORA_MESSAGES = {
    'message.starhaven.flora.needs_sun': '%s needs open sky above it to spread.',
    'message.starhaven.flora.needs_shade': '%s is a shade-lover: it grows only out of bright light (at night, indoors, in a cave).',
    'message.starhaven.flora.needs_warm': '%s needs warmth: lava, magma, fire or a lit campfire within 4 blocks.',
    'message.starhaven.flora.needs_cold': '%s needs the cold: snow or ice within 3 blocks, or a cold biome.',
    'message.starhaven.flora.needs_wet': '%s needs water within 3 blocks.',
    'message.starhaven.flora.needs_light': '%s needs more light to grow (like a sapling: light 9 or more).',
    'message.starhaven.flora.needs_any': '%s cannot grow here.',
    'message.starhaven.flora.no_air': '%s needs breathable air to grow (a sealed habitat on an airless world).',
    'message.starhaven.flora.no_room': 'No free spot around %s to spread to.',
}

LANDFORMS = {
    'moon_lava_tube': ('Lunar Lava Tube', 'Moon', 'A tunnel left by an ancient lava river under the maria, roofed with basalt. Its skylight pits open onto the surface; ilmenite and ice line some walls.'),
    'moon_ilmenite_outcrop': ('Ilmenite Outcrop', 'Moon', 'A dark seam of ilmenite breaking the surface: titanium ore you can see from a rover.'),
    'mars_hoodoos': ('Hoodoos', 'Mars', 'Banded rock pillars left standing by wind erosion: harder caps protected the soft sediment below.'),
    'mars_arch': ('Martian Arch', 'Mars', 'A natural arch of layered rock, carved by wind through a weaker band.'),
    'mars_hematite_bed': ('Hematite Bed', 'Mars', 'Hematite concentrated by ancient water: iron ore exposed on the surface.'),
    'mars_glacier_cave': ('Glacier Cave', 'Mars', 'A hollow in the polar ice cap: water ice in every wall.'),
    'mercury_melt_sheet': ('Impact Melt Sheet', 'Mercury', 'Rock melted by an impact and frozen to glass: a field of impact glass.'),
    'mercury_hollows_cavern': ('Hollows Cavern', 'Mercury', 'A cavern under the bright hollows, where volatiles sublimed away from the rock.'),
    'venus_fumarole': ('Sulfur Fumarole', 'Venus', 'A crack over live lava, crusted with sulfur by the gases that escape it.'),
    'venus_lava_tube': ('Venusian Lava Tube', 'Venus', 'A lava tube under the plains, some with lava still pooling in them.'),
    'titan_methane_cave': ('Methane Cave', 'Titan', 'A karst cavern dissolved in the ice bedrock, with an underground lake of liquid methane.'),
    'titan_ice_spires': ('Ice Spires', 'Titan', 'Spires of bedrock ice sculpted by methane rain.'),
    'titan_arch': ('Titan Arch', 'Titan', 'An arch of bedrock ice over the tholin dunes.'),
    'enceladus_sea_pocket': ('Sea Pocket', 'Enceladus', 'A pocket of liquid water under the ice, its walls frosted with plume crystals.'),
    'enceladus_penitentes': ('Enceladus Penitentes', 'Enceladus', 'Blades of ice sublimed into rows by sunlight.'),
    'enceladus_ice_arch': ('Ice Arch', 'Enceladus', 'An arch of ice near the tiger stripes.'),
    'europa_penitentes': ('Europa Penitentes', 'Europa', 'Ice blades standing in rows on the surface.'),
    'europa_chaos_rafts': ('Chaos Rafts', 'Europa', 'Tilted rafts of ice that broke away and refroze: chaos terrain.'),
    'glacius_crystal_cavern': ('Crystal Cavern', 'Glacius', 'A cavern lined with deep ice and rime crystals: a ready-made site for a Deep Cryo Plant.'),
    'umbra_graviton_vault': ('Graviton Vault', 'Umbra', 'A sealed chamber deep in the dark stone, glittering with graviton crystals.'),
    'vulkar_basalt_columns': ('Basalt Columns', 'Vulkar', 'Columns of basalt cracked into prisms as a lava flow cooled.'),
    'vulkar_rift': ('Lava Rift', 'Vulkar', 'A rift down to live lava, with rhenium in its walls.'),
}

LOG = {
    'log.starhaven.title': 'Discovery Log',
    'log.starhaven.subtitle': 'Everything you have met out there',
    'log.starhaven.tab.creatures': 'Lifeforms',
    'log.starhaven.tab.plants': 'Plants',
    'log.starhaven.tab.geology': 'Geology',
    'log.starhaven.tab.worlds': 'Worlds',
    'log.starhaven.tab.science': 'Science',
    'log.starhaven.progress': '%s / %s',
    'log.starhaven.show_all': 'Show missing',
    'log.starhaven.show_all.short': 'Missing',
    'log.starhaven.hide_all': 'Hide missing',
    'log.starhaven.hide_all.short': 'Hide',
    'log.starhaven.all_tip': 'Completionist view: also list what you have not found yet (as "???", with the world to look on).',
    'log.starhaven.empty': 'Nothing here yet. Explore, scan what you meet, bring plants home.',
    'log.starhaven.unknown': '???',
    'log.starhaven.state.known': 'Catalogued',
    'log.starhaven.state.seen': 'Seen',
    'log.starhaven.state.unknown': 'Not found',
    'log.starhaven.world': 'World: %s',
    'log.starhaven.seen': 'Met on %s, but not studied yet. Aim the scanner at one for 1.5 seconds to catalogue it.',
    'log.starhaven.unknown_creature': 'A lifeform of %s you have not met yet.',
    'log.starhaven.unknown_plant': 'A plant of %s you have not gathered yet.',
    'log.starhaven.unknown_rock': 'Something on %s you have not scanned yet.',
    'log.starhaven.unknown_landform': 'A landform of %s you have not scanned yet. Aim the scanner at its rock where it stands.',
    'log.starhaven.not_visited': 'Not visited yet.',
    'log.starhaven.temperament': 'Temperament: %s',
    'log.starhaven.temperament.passive': 'passive - never fights; flees if hurt',
    'log.starhaven.temperament.neutral': 'neutral - fights back if you hurt it, and its group joins in',
    'log.starhaven.temperament.territorial': 'territorial - warns you off its patch, strikes those who stay',
    'log.starhaven.temperament.hostile': 'hostile - hunts people it sees nearby',
    'log.starhaven.drops': 'Drops: %s',
    'log.starhaven.drops_none': 'nothing',
    'log.starhaven.plant': 'From %s.\n%s',
    'log.starhaven.grow.crop': 'Grows at home: a crop - plant it on farmland by water (or a Hydroponic Tray); bone meal helps.',
    'log.starhaven.grow.cane': 'Grows at home: plant it on dirt; it grows taller by itself.',
    'log.starhaven.grow.sapling.any': 'Grows at home: a sapling - plant it on dirt or grass in light; bone meal helps.',
    'log.starhaven.grow.sapling.sun': 'Grows at home: a sapling that wants open sky; bone meal helps.',
    'log.starhaven.grow.sapling.shade': 'Grows at home: a shade-loving sapling - it grows only out of bright light.',
    'pda.starhaven.log_button': 'Log…',
}
for k, v in LIKING.items():
    LOG[f'log.starhaven.grow.{k}'] = v

GALLEY_SCREEN = {
    'screen.starhaven.galley.ingredients': 'Ingredients',
    'screen.starhaven.galley.bowl': 'Bowl',
    'screen.starhaven.galley.dish': 'Dish',
    'screen.starhaven.galley.recipes': 'Recipes',
    'screen.starhaven.galley.inventory': 'Inventory',
    'screen.starhaven.galley.chip.cooking': 'COOKING',
    'screen.starhaven.galley.chip.idle': 'READY',
    'screen.starhaven.galley.chip.full': 'DISH FULL',
    'screen.starhaven.galley.status.cooking': 'Cooking %s - %s%%.',
    'screen.starhaven.galley.status.idle': 'Put the ingredients of a recipe in (any order; a bowl for soups and stews).',
    'screen.starhaven.galley.status.full': 'Take the dish out: there is no room for %s.',
    'screen.starhaven.galley.needs_bowl': 'needs a bowl',
    'screen.starhaven.galley.makes': 'makes %s',
    'screen.starhaven.galley.or': ' or ',
    'screen.starhaven.galley.ingredient_slot': 'Ingredient slot',
    'screen.starhaven.galley.bowl_slot': 'Bowl slot (soups and stews)',
    'screen.starhaven.galley.dish_slot': 'The cooked dish',
    'screen.starhaven.galley.progress': 'Cooking progress',
    'screen.starhaven.galley.have': 'You have everything for this',
    'screen.starhaven.galley.missing': 'Missing an ingredient',
}

HINTS = {
    'galley': ('The Galley', 'Put a recipe\'s ingredients into the four slots in any order (and a bowl for soups and stews): the Galley cooks it by itself in a few seconds. The recipe list on the right shows what you can make; a tick means you carry everything for it.'),
    'wildlife_temper': ('Wildlife has moods', 'Most alien animals are passive and flee. Some are neutral: hurt one and it - and its herd - fights back. Territorial ones warn you off their patch first. A few hunters on the harshest worlds attack on sight. The PDA\'s Discovery Log lists each one you have scanned with its temperament and drops.'),
    'alien_farming': ('Alien plants at home', 'Alien plants grow on ordinary dirt and grass at home. Bone meal spreads them - each to its liking: shade-lovers out of bright light, fire plants near something hot, frost plants near snow or ice. Crop seeds go on farmland as usual; tree saplings drop from alien leaves now and then.'),
    'discovery_log': ('Discovery Log', 'The PDA keeps a Discovery Log (the Log button): lifeforms you have met and scanned, plants you have gathered, the geology you have scanned, the worlds you have been to and your science. "Show missing" lists what is still out there.'),
}

CHAPTERS = {
    'stage7_wildlife': ('Wildlife, food and potions', [
        'TEMPERAMENTS. Most alien animals are passive: they flee what hurts them. Neutral ones (the herd grazers, shell-'
        'grazers, crabs, the Ember Ray) fight back when hurt, and the rest of the herd joins in; badly hurt, they break off. '
        'Territorial ones (Ribbonjaw, Thornmaw, Slag Beetle) warn you off their patch before they strike. Hunters (the '
        'Gloomstalker on Noctis, the Scorchback on Infernum, the Riftcrawler on Umbra) attack on sight within their range - '
        'carry a light on Noctis. Nothing attacks on Peaceful.',
        'DROPS. Herd grazers give meat (and leather, feathers or wool), fish give fillets, shell-grazers shellmeat. A few '
        'species give brewing ingredients: Buoyant Gel, Ember Glands, Shimmer Scales, Delver Claws, Predator Fangs. The rare '
        'giants give nothing - leave them be.',
        'COOKING. Cook the catch in a furnace, smoker or campfire, or in a Galley (crafted from iron, copper and a furnace; '
        'new Odysseys have one in the galley). The Galley takes a recipe\'s ingredients in any order: Grazer Stew, Reef '
        'Chowder, Frontier Chili (fire resistance), Vitalis Broth (regeneration), Sweetglow Tart (night vision), Stuffed '
        'Sunpod, Trail Ration and Diver\'s Jerky (expedition food).',
        'POTIONS (Brewing Stand, Awkward Potion +): Buoyant Gel - Skystride; Shimmer Scale - Tidecurrent; Delver Claw - '
        'Delving; Predator Fang - Quillguard; Vitalis Root - Radiation Ward; Shadebloom - Hushed Step; Ember Gland - Fire '
        'Resistance. Redstone lengthens them; gunpowder (from sulfur) makes them splash. No potion replaces oxygen or a suit '
        'module.',
        'FARMING AT HOME. Alien plants grow on dirt and grass; bone meal spreads them to their liking (shade, warmth, cold, '
        'water, open sky). Crop seeds go on farmland. Alien leaves and caps drop saplings now and then.',
    ]),
}


def potion_lang():
    out = {}
    for k, name in POTIONS.items():
        out[f'item.minecraft.potion.effect.starhaven_{k}'] = f'Potion of {name}'
        out[f'item.minecraft.splash_potion.effect.starhaven_{k}'] = f'Splash Potion of {name}'
        out[f'item.minecraft.lingering_potion.effect.starhaven_{k}'] = f'Lingering Potion of {name}'
        out[f'item.minecraft.tipped_arrow.effect.starhaven_{k}'] = f'Arrow of {name}'
    for k, (name, desc) in EFFECTS.items():
        out[f'effect.starhaven.{k}'] = name
        out[f'effect.starhaven.{k}.description'] = desc
    return out


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    keys = {}
    for k, (name, tip) in ITEMS.items():
        keys[f'item.starhaven.{k}'] = name
        keys[f'tooltip.starhaven.{k}'] = tip
    for k, (name, tip) in BLOCKS.items():
        keys[f'block.starhaven.{k}'] = name
        keys[f'tooltip.starhaven.{k}'] = tip
    keys.update(potion_lang())
    keys.update(FLORA_MESSAGES)
    for k, v in LIKING.items():
        keys[f'tooltip.starhaven.liking.{k}'] = v
    keys.update(LOG)
    keys.update(GALLEY_SCREEN)
    for k, (title, world, text) in LANDFORMS.items():
        keys[f'discovery.starhaven.landform_{k}'] = title
        keys[f'discovery.starhaven.landform_{k}.text'] = f'{text}\nWhere: {world} (a 7C landform; scanned where it stands).'
    for k, (title, text) in HINTS.items():
        keys[f'hint.starhaven.{k}.title'] = title
        keys[f'hint.starhaven.{k}.text'] = text
    keys.update(creature_texts(data))
    data.update(keys)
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
    return len(keys)


# ------------------------------------------------------------------ loot tables
def entity_loot(sp):
    pools = []
    for item, lo, hi, chance in DROPS[sp]:
        fn = []
        if lo != 1 or hi != 1:
            fn.append({'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}})
        if item in COOKED:
            fn.append({'function': 'minecraft:furnace_smelt', 'conditions': [{'condition': 'minecraft:entity_properties',
                       'entity': 'this', 'predicate': {'flags': {'is_on_fire': True}}}]})
        if chance >= 1:
            fn.append({'function': 'minecraft:enchanted_count_increase', 'enchantment': 'minecraft:looting',
                       'count': {'type': 'minecraft:uniform', 'min': 0, 'max': 1}})
        entry = {'type': 'minecraft:item', 'name': item}
        if fn:
            entry['functions'] = fn
        pool = {'rolls': 1, 'bonus_rolls': 0, 'entries': [entry]}
        if chance < 1:
            pool['conditions'] = [{'condition': 'minecraft:random_chance_with_enchanted_bonus', 'enchantment': 'minecraft:looting',
                                   'unenchanted_chance': chance, 'enchanted_chance': {'type': 'minecraft:linear',
                                                                                     'base': min(1.0, chance + 0.1), 'per_level_above_first': 0.05}}]
        pools.append(pool)
    return {'type': 'minecraft:entity', 'pools': pools, 'random_sequence': f'starhaven:entities/{sp}'}


def simple_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
            'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}'}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


NOT_SHEARS_OR_SILK = {'condition': 'minecraft:inverted', 'term': {'condition': 'minecraft:any_of', 'terms': [
    {'condition': 'minecraft:match_tool', 'predicate': {'items': 'minecraft:shears'}},
    {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}]}}

# the leaves and caps that drop a sapling now and then (vanilla sapling odds: 5 %, more with Fortune)
SAPLING_SOURCES = {
    'plume_leaves': 'cloudwood_sapling', 'glowwood_leaves': 'glowwood_sapling', 'duskbloom_leaves': 'glowwood_sapling',
    'spiralpalm_fronds': 'spiralpalm_sprout', 'gloomwood_canopy': 'gloomwood_sapling', 'parasol_cap': 'parasol_sprout',
    'lumicap': 'lumicap_spore',
}


def add_sapling_pool(block, sapling):
    path = os.path.join(DATA, f'loot_table/blocks/{block}.json')
    with open(path, encoding='utf-8') as f:
        table = json.load(f)
    pools = [p for p in table['pools'] if not any(e.get('name') == f'starhaven:{sapling}' for e in p.get('entries', []))]
    chances = [0.05, 0.0625, 0.083333336, 0.1] if block != 'parasol_cap' and block != 'lumicap' else [0.1, 0.125, 0.15, 0.2]
    pools.append({'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{sapling}'}],
                  'conditions': [NOT_SHEARS_OR_SILK, {'condition': 'minecraft:survives_explosion'},
                                 {'condition': 'minecraft:table_bonus', 'enchantment': 'minecraft:fortune', 'chances': chances}]})
    table['pools'] = pools
    write(path, table)


def merge_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def cooking(name, raw, cooked):
    for kind, t, xp in (('smelting', 200, 0.35), ('smoking', 100, 0.35), ('campfire_cooking', 600, 0.35)):
        write(os.path.join(DATA, f'recipe/{cooked}_from_{kind}.json'), {
            'type': f'minecraft:{kind}', 'category': 'food', 'ingredient': {'item': f'starhaven:{raw}'},
            'result': {'id': f'starhaven:{cooked}'}, 'experience': xp, 'cookingtime': t})


def data_files():
    for sp in DROPS:
        write(os.path.join(DATA, f'loot_table/entities/{sp}.json'), entity_loot(sp))
    for b in list(BLOCKS):
        write(os.path.join(DATA, f'loot_table/blocks/{b}.json'), simple_drop(b))
    for block, sapling in SAPLING_SOURCES.items():
        add_sapling_pool(block, sapling)
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json'), ['starhaven:galley'])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/item/meat.json'), ['starhaven:raw_grazer_meat', 'starhaven:grazer_steak'])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/item/fishes.json'), ['starhaven:raw_alien_fillet', 'starhaven:seared_fillet'])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/item/saplings.json'),
              [f'starhaven:{s}' for s in BLOCKS if s != 'galley'])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/saplings.json'),
              [f'starhaven:{s}' for s in BLOCKS if s != 'galley'])
    cooking('grazer', 'raw_grazer_meat', 'grazer_steak')
    cooking('fillet', 'raw_alien_fillet', 'seared_fillet')
    cooking('shell', 'raw_shellmeat', 'steamed_shellmeat')
    write(os.path.join(DATA, 'recipe/galley.json'), {
        'type': 'minecraft:crafting_shaped', 'category': 'misc', 'pattern': ['III', 'IFI', 'CCC'],
        'key': {'I': {'item': 'minecraft:iron_ingot'}, 'F': {'item': 'minecraft:furnace'}, 'C': {'item': 'minecraft:copper_ingot'}},
        'result': {'id': 'starhaven:galley', 'count': 1}})
    write(os.path.join(DATA, 'recipe/slime_ball_from_buoyant_gel.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'starhaven:buoyant_gel'}, {'item': 'starhaven:buoyant_gel'}],
        'result': {'id': 'minecraft:slime_ball', 'count': 1}})
    write(os.path.join(DATA, 'recipe/bone_meal_from_predator_fang.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'bonemeal',
        'ingredients': [{'item': 'starhaven:predator_fang'}],
        'result': {'id': 'minecraft:bone_meal', 'count': 3}})


def main():
    n = lang()
    data_files()
    print(f'Stage 7F wildlife data: {n} text entries, {len(DROPS)} entity loot tables, {len(BLOCKS)} block loot tables, '
          f'{len(SAPLING_SOURCES)} sapling sources, 12 recipes')


if __name__ == '__main__':
    main()
