#!/usr/bin/env python3
"""Stage 7I data (progression and usability):

* **recipe-book unlocks** — one vanilla-style advancement per Starhaven recipe that nothing else teaches
  (``advancement/recipes/unlock/<recipe>.json``): the recipe is added to the player's recipe book the first time an
  ingredient is in their inventory (Starhaven ingredients when the recipe has any, otherwise every ingredient). The 7D
  equipment families keep their own (``recipes/equipment/``, taught by the family's material). Rewritten on every run.
* **advancements** for the Stage 7 systems that had none (7C landforms, 7D equipment, 7E vaults/fragments/surveyor,
  7F cooking/brewing/farming at home, 7H room purposes, 7I the Discovery Log), the tags they read, their English text;
* the **hint cards** of the systems that had none (7C, 7D, 7F potions, 7G automation);
* the Discovery Log's **Ruins** page text and one PDA handbook chapter ("Recipes and progress").

Spoiler policy (docs/STAGE7_PLAN.md): no text here names an equipment family, a guardian, a secret or a location.

Run: python3 tools/data/generate_stage7_progression_data.py   (idempotent)
Checked by: ProgressionUsabilityGameTests (every recipe has an unlock path, the advancement tree is sound, the tags
match the game's own lists) and tools/check/check_lang.py.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import glob
import json
import os
import shutil

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')
UNLOCK_DIR = os.path.join(DATA, 'advancement/recipes/unlock')

# recipe types with no recipe book and nothing to teach (the Smithing Table's suit sealing)
NO_BOOK = {'starhaven:suit_seal', 'minecraft:smithing_transform', 'minecraft:smithing_trim'}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def load(path):
    with open(path, encoding='utf-8') as f:
        return json.load(f)


# ---------------------------------------------------------------------------------------------- recipe-book unlocks

def ingredient_options(ing):
    """Every alternative of one ingredient as ('item', id) / ('tag', id)."""
    if isinstance(ing, list):
        out = []
        for alt in ing:
            out += ingredient_options(alt)
        return out
    if isinstance(ing, dict):
        if 'item' in ing:
            return [('item', ing['item'])]
        if 'tag' in ing:
            return [('tag', ing['tag'])]
    if isinstance(ing, str):   # 1.21 also accepts a bare id / #tag string
        return [('tag', ing[1:])] if ing.startswith('#') else [('item', ing)]
    return []


def ingredients(recipe):
    raw = []
    if 'key' in recipe:
        raw += list(recipe['key'].values())
    if 'ingredients' in recipe:
        raw += recipe['ingredients']
    if 'ingredient' in recipe:
        raw.append(recipe['ingredient'])
    opts = []
    for ing in raw:
        for o in ingredient_options(ing):
            if o not in opts:
                opts.append(o)
    return opts


def taught_elsewhere():
    """Recipes some advancement outside recipes/unlock already rewards (7D equipment)."""
    taught = set()
    for f in glob.glob(os.path.join(DATA, 'advancement', '**', '*.json'), recursive=True):
        if os.path.abspath(f).startswith(os.path.abspath(UNLOCK_DIR) + os.sep):
            continue
        taught.update(load(f).get('rewards', {}).get('recipes', []))
    return taught


def recipe_unlocks():
    taught = taught_elsewhere()
    if os.path.isdir(UNLOCK_DIR):
        shutil.rmtree(UNLOCK_DIR)
    n = 0
    for f in sorted(glob.glob(os.path.join(DATA, 'recipe', '*.json'))):
        rid = 'starhaven:' + os.path.basename(f)[:-5]
        recipe = load(f)
        if recipe['type'] in NO_BOOK or rid in taught:
            continue
        opts = ingredients(recipe)
        mine = [o for o in opts if o[1].startswith('starhaven:')]
        chosen = mine or opts
        assert chosen, f'{rid}: no ingredient to unlock it by'
        criteria = {'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipe': rid}}}
        for kind, ident in chosen:
            name = 'has_' + ident.split(':', 1)[1].replace('/', '_')
            criteria[name] = {'trigger': 'minecraft:inventory_changed', 'conditions': {
                'items': [{'items': ('#' + ident) if kind == 'tag' else ident}]}}
        write(os.path.join(UNLOCK_DIR, os.path.basename(f)), {
            'parent': 'minecraft:recipes/root',
            'criteria': criteria,
            'requirements': [list(criteria.keys())],
            'rewards': {'recipes': [rid]},
        })
        n += 1
    return n


# ---------------------------------------------------------------------------------------------- advancements

def equipment_items():
    items = []
    for f in sorted(glob.glob(os.path.join(DATA, 'advancement/recipes/equipment/*.json'))):
        items += load(f)['rewards']['recipes']
    return items


# the Discovery Log's plant list (DiscoveryLog.plantItems: AlienFlora.plants + crops, cuttings, saplings); the GameTest
# alienPlantTagMatchesTheLog keeps this list equal to the game's own
ALIEN_PLANTS = ['glowfrond', 'sporebell', 'lantern_kelp', 'tidefan', 'brinebloom', 'windreed', 'skybell', 'driftvine',
                'aether_moss', 'emberbloom', 'cinderbrush', 'ashcap', 'ember_moss', 'zephyr_grass', 'skyblossom',
                'gossamer_puff', 'cascade_fern', 'cliffbell', 'prism_grass', 'aurora_lily', 'lumen_fern', 'mistreed',
                'glowcap', 'sunfrond', 'tidebloom', 'brightkelp', 'rustcap', 'wireweed', 'metal_lichen', 'storm_grass',
                'static_bloom', 'ion_reed', 'pyre_cap', 'glass_thorn', 'thermal_bloom', 'duskfern', 'shadebloom',
                'glimmershroom', 'veilgrass', 'lantern_pod', 'starwort', 'frostbloom', 'rime_lichen', 'thermal_moss',
                'voidbloom', 'umbral_thistle', 'drift_moss',
                'sunpod_seeds', 'threadleaf_seeds', 'spirecane', 'gossamer_seeds', 'vitalis_seeds', 'sweetglow_seeds',
                'seagrape_cutting', 'parasol_sprout', 'cloudwood_sapling', 'glowwood_sapling', 'spiralpalm_sprout',
                'gloomwood_sapling', 'lumicap_spore']

# the Galley's dishes (GalleyRecipes; only the Galley makes them)
GALLEY_MEALS = ['grazer_stew', 'reef_chowder', 'frontier_chili', 'vitalis_broth', 'sweetglow_tart', 'stuffed_sunpod',
                'trail_ration', 'diver_jerky']

# the six alien potions (WildPotions.bases)
POTIONS = ['skystride', 'tidecurrent', 'delving', 'quillguard', 'radiation_ward', 'hushed']


def impossible():
    return {'done': {'trigger': 'minecraft:impossible'}}


def advancements():
    """id -> (icon, parent, frame, criteria). 'impossible' criteria are granted by code (named in the docstring of
    the class that grants them; the GameTest checks the code names each id)."""
    return {
        # 7C: RuinLog's sibling for the land: Discoveries.discover after 5 landforms
        'landform_survey': ('starhaven:scanner', 'starhaven:moon', 'task', impossible()),
        # 7D: any item of an equipment family (no family named)
        'planetary_equipment': ('starhaven:titanium_ingot', 'starhaven:moon', 'task', {
            'crafted': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': equipment_items()}]}}}),
        # 7E: the tiers by walking in (vanilla location trigger, like ancient/discover), and five worlds (RuinLog)
        'ancient/vault': ('starhaven:ancient_coffer', 'starhaven:ancient/discover', 'task', {
            'entered': {'trigger': 'minecraft:location', 'conditions': {'player': [{'condition': 'minecraft:entity_properties',
                'entity': 'this', 'predicate': {'location': {'structures': '#starhaven:ruins/vault'}}}]}}}),
        'ancient/orbital_fragment': ('starhaven:ancient_alloy_grate', 'starhaven:ancient/discover', 'task', {
            'entered': {'trigger': 'minecraft:location', 'conditions': {'player': [{'condition': 'minecraft:entity_properties',
                'entity': 'this', 'predicate': {'location': {'structures': '#starhaven:ruins/orbital'}}}]}}}),
        'ancient/surveyor': ('starhaven:ancient_glyph_stone', 'starhaven:ancient/discover', 'goal', impossible()),
        # 7F: planting an alien plant at home, a Galley dish, an alien potion
        'alien_farming': ('starhaven:glowwood_sapling', 'starhaven:interstellar_route', 'task', {
            'planted': {'trigger': 'minecraft:placed_block', 'conditions': {'location': [
                {'condition': 'minecraft:location_check', 'predicate': {'dimension': 'minecraft:overworld'}},
                {'condition': 'minecraft:match_tool', 'predicate': {'items': '#starhaven:alien_plantables'}}]}}}),
        'galley_meal': ('starhaven:grazer_stew', 'starhaven:interstellar_route', 'task', {
            'cooked': {'trigger': 'minecraft:inventory_changed', 'conditions': {
                'items': [{'items': ['starhaven:' + m for m in GALLEY_MEALS]}]}}}),
        'wild_potion': ('minecraft:brewing_stand', 'starhaven:galley_meal', 'task',
                        {p: {'trigger': 'minecraft:brewed_potion', 'conditions': {'potion': 'starhaven:' + p}} for p in POTIONS}),
        # 7H: HabitatPanels, a sealed base room with a purpose
        'room_purpose': ('starhaven:science_desk', 'starhaven:ls_sealed', 'task', impossible()),
        # 7I: ProgressHints, 25 entries in the Discovery Log
        'discovery_log': ('minecraft:writable_book', 'starhaven:root', 'task', impossible()),
    }


def advancement_files():
    advs = advancements()
    for aid, (icon, parent, frame, criteria) in advs.items():
        key = aid.replace('/', '_')
        obj = {'parent': parent,
               'display': {'icon': {'id': icon},
                           'title': {'translate': f'advancements.starhaven.{key}.title'},
                           'description': {'translate': f'advancements.starhaven.{key}.description'},
                           'frame': frame, 'show_toast': True, 'announce_to_chat': frame != 'task', 'hidden': False},
               'criteria': criteria}
        if len(criteria) > 1:
            obj['requirements'] = [list(criteria.keys())]
        write(os.path.join(DATA, 'advancement', aid + '.json'), obj)
    return len(advs)


def tags():
    write(os.path.join(DATA, 'tags/item/alien_plantables.json'),
          {'replace': False, 'values': ['starhaven:' + p for p in ALIEN_PLANTS]})
    structures = sorted(os.path.basename(f)[:-5] for f in glob.glob(os.path.join(DATA, 'worldgen/structure/ruin_*.json')))
    for tier in ('vault', 'orbital'):
        write(os.path.join(DATA, f'tags/worldgen/structure/ruins/{tier}.json'),
              {'replace': False, 'values': ['starhaven:' + s for s in structures if s.startswith(f'ruin_{tier}_')]})


# ---------------------------------------------------------------------------------------------- text

LANG_KEYS = {
    # advancements
    'advancements.starhaven.landform_survey.title': 'Reading the Land',
    'advancements.starhaven.landform_survey.description': 'Catalogue five landforms with the Scanner: caverns, spires, '
        'arches, fissures or outcrops where they stand.',
    'advancements.starhaven.planetary_equipment.title': 'Made Out There',
    'advancements.starhaven.planetary_equipment.description': 'Craft a tool or a piece of armour from a planetary material.',
    'advancements.starhaven.ancient_vault.title': 'Below the Dust',
    'advancements.starhaven.ancient_vault.description': 'Find your way into an ancient vault.',
    'advancements.starhaven.ancient_orbital_fragment.title': 'Adrift Since Before',
    'advancements.starhaven.ancient_orbital_fragment.description': 'Set foot on an ancient fragment drifting in orbit.',
    'advancements.starhaven.ancient_surveyor.title': 'The Same Hands Everywhere',
    'advancements.starhaven.ancient_surveyor.description': 'Find ancient ruins on five different worlds or orbits.',
    'advancements.starhaven.alien_farming.title': 'A Garden from Elsewhere',
    'advancements.starhaven.alien_farming.description': 'Plant an alien plant, seed or sapling on Earth.',
    'advancements.starhaven.galley_meal.title': 'Home Cooking',
    'advancements.starhaven.galley_meal.description': 'Cook a meal at a Galley.',
    'advancements.starhaven.wild_potion.title': 'Strange Brew',
    'advancements.starhaven.wild_potion.description': 'Brew a potion from an alien ingredient.',
    'advancements.starhaven.room_purpose.title': 'A Room with a Purpose',
    'advancements.starhaven.room_purpose.description': 'Give a sealed room in a base a purpose (living quarters, laboratory, '
        'workshop, greenhouse or observation deck) and read it on its Atmosphere Controller or a Science Desk.',
    'advancements.starhaven.discovery_log.title': 'Field Notes',
    'advancements.starhaven.discovery_log.description': 'Have 25 entries in the Discovery Log (PDA, Log).',
    # hint cards
    'hint.starhaven.landforms.title': 'Landforms',
    'hint.starhaven.landforms.text': 'You catalogued a landform. Caverns, spires, arches, fissures and outcrops are '
        'recognised by the Scanner where they stand. Each one is kept in the Discovery Log under Geology.',
    'hint.starhaven.planetary_equipment.title': 'Planetary equipment',
    'hint.starhaven.planetary_equipment.text': 'You picked up a material that can be worked into tools and armour. Open '
        'the recipe book at a crafting table to see what it makes; the PDA handbook gains a chapter about it.',
    'hint.starhaven.wild_potions.title': 'Alien brewing',
    'hint.starhaven.wild_potions.text': 'This alien ingredient brews like a vanilla one: add it to an Awkward Potion in a '
        'Brewing Stand. Redstone makes it last longer and gunpowder makes it a splash potion.',
    'hint.starhaven.automation.title': 'Automation',
    'hint.starhaven.automation.text': 'Automation machines work by themselves while their area is loaded and powered, and '
        'pause when nobody is near. They reach only the blocks and inventories that touch them or their visible work area.',
    'hint.starhaven.excavator.title': 'Excavator',
    'hint.starhaven.excavator.text': 'The Excavator digs a square pit behind it once you press Start. It digs only natural '
        'ground: never a block someone placed, never next to a build, never ancient ruins, never into water or lava.',
    'hint.starhaven.auto_fabricator.title': 'Auto-Fabricator',
    'hint.starhaven.auto_fabricator.text': 'Choose a blueprint you have unlocked at a Fabricator; the Auto-Fabricator repeats '
        'it from its input slots and the inventories touching its top, back and sides. Results come out of the bottom.',
    # the Discovery Log's Ruins page
    'log.starhaven.tab.ruins': 'Ruins',
    'log.starhaven.unknown_ruin': 'Not found yet. Nothing points the way to ancient ruins: look for odd stone breaking '
        'the ground, silhouettes on the horizon and old lamps burning in the dark.',
    'log.starhaven.ruin.found_on': 'Found on: %s',
    'log.starhaven.ruin.separator': ', ',
    'log.starhaven.ruin.small': 'Small surface ruins',
    'log.starhaven.ruin.small.text': 'Broken walls, pillars and single rooms standing in the open.',
    'log.starhaven.ruin.complex': 'Buried complexes',
    'log.starhaven.ruin.complex.text': 'Halls under the ground, reached from a ruined entrance on the surface.',
    'log.starhaven.ruin.sunken': 'Sunken temples',
    'log.starhaven.ruin.sunken.text': 'Temples on deep sea floors, crusted with reef stone.',
    'log.starhaven.ruin.vault': 'Vaults',
    'log.starhaven.ruin.vault.text': 'Larger buried complexes, rarer than the halls.',
    'log.starhaven.ruin.great': 'Great sites',
    'log.starhaven.ruin.great.text': 'The largest of the old places, each one guarded.',
    'log.starhaven.ruin.orbital': 'Orbital fragments',
    'log.starhaven.ruin.orbital.text': 'Pieces of ancient structure drifting in orbit.',
}

CHAPTERS = {
    'recipes_progress': ('Recipes and progress', [
        'Crafting: Starhaven recipes for the crafting table, furnaces and stonecutter appear in your recipe book the '
        'first time you hold one of their ingredients. Crafting works without the book too.',
        'Fabricator: its blueprints are listed in the Fabricator itself (and in the PDA under Blueprints). A padlock '
        'means a blueprint waits for a discovery: scan the right rock or wreckage, or finish research at a Research '
        'Station. The card says what is missing. The Auto-Fabricator repeats any blueprint you have unlocked.',
        'Galley: its recipe list shows every dish, with a tick when you carry everything for it. Alien potions are '
        'brewed in an ordinary Brewing Stand.',
        'Advancements (press L) point to every system without forcing an order: nothing in Starhaven is required, and '
        'any world can be visited once you can reach it.',
        'Discovery Log (PDA, Log): lifeforms, plants, geology, worlds, research and the kinds of ancient ruin you have '
        'found, with the worlds you found them on. Show missing lists what is still to find without saying where '
        'ruins are.']),
}


def lang():
    data = load(LANG)
    data.update(LANG_KEYS)
    book = load(HANDBOOK)
    for cid, (title, paras) in CHAPTERS.items():
        if cid not in book['chapters']:
            book['chapters'].append(cid)
        book['text'][f'handbook.starhaven.{cid}.title'] = title
        book['text'][f'handbook.starhaven.{cid}.text'] = '\n'.join(paras)
    write(HANDBOOK, book)
    write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
    # only this chapter's keys: handbook_en.json can lag behind en_us.json for other chapters
    for cid in CHAPTERS:
        for part in ('title', 'text'):
            data[f'handbook.starhaven.{cid}.{part}'] = book['text'][f'handbook.starhaven.{cid}.{part}']
    write(LANG, data)
    return len(LANG_KEYS) + 2 * len(CHAPTERS)


def main():
    n = recipe_unlocks()
    a = advancement_files()
    tags()
    t = lang()
    print(f'Stage 7I progression data: {n} recipe-book unlocks, {a} advancements, 3 tags, {t} text entries')


if __name__ == '__main__':
    main()
