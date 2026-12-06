#!/usr/bin/env python3
"""Stage 7C data (workstream 7C, planetary purposes): every English text of the Orbital Collector, Helium-3, the Plume
Crystal Cluster and Sulfur Concrete; their loot tables and tags; the vanilla recipes that give planetary materials
recurring uses (sulfur concrete, gunpowder from sulfur, fertiliser from vent minerals); the advancement; and the PDA
handbook chapter (merged into tools/data/handbook_en.json and assets/starhaven/handbook.json).

Run: python3 tools/data/generate_stage7_planetary_data.py      (idempotent; only adds/updates Stage 7C keys and files)
Textures and models: tools/art/generate_textures_stage7_planetary.py. World features: generate_stage7_geology.py.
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


CATCH_TEXT = ('Earth orbit: Salvaged Components (debris, 2 min) · lunar orbit: Helium-3 (solar wind, 2 min) · Mars orbit: '
              'Coal (Phobos dust, 1 min) · Jupiter orbit: Sulfur (Io\'s torus, 1.5 min) · Saturn orbit: Lunar Ice Crystal '
              '(ring particles, 1 min) · Halcyon orbit: Helium-3 (1 min) · Elysian orbit: Lunar Ice Crystal (comet ice, '
              '1 min) · Obsidian orbit: Raw Ferrite (debris ring, 2 min) · Nyx orbit: Cryo Crystal (3 min) · Outer Belt '
              'Graveyard: Salvaged Components (1 min).')

LANG_KEYS = {
    'block.starhaven.orbital_collector': 'Orbital Collector',
    'tooltip.starhaven.orbital_collector': 'Catches what drifts through an orbit, under open space, 40 E/t. Every orbit '
        'has its own catch: debris above Earth, Helium-3 from the solar wind in lunar and Halcyon orbit, coal-rich '
        'Phobos dust above Mars, sulfur in Jupiter\'s torus, ice in Saturn\'s rings and Elysian orbit, ferrite in '
        'Obsidian\'s debris ring, cryo crystals at Nyx. Works only while loaded.',
    'fabricator.starhaven.desc.orbital_collector': 'A scoop and sail array for a station: catches what that orbit has '
        'drifting by (each orbit its own). 40 E/t, open space above.',
    'screen.starhaven.orbital_collector.in': 'Catch',
    'screen.starhaven.orbital_collector.out': 'Catch',
    'screen.starhaven.orbital_collector.extra': 'Draws %s E/t while catching; one stack is kept',
    'status.starhaven.orbital_collector.idle': 'Idle.',
    'status.starhaven.orbital_collector.working_debris': 'Catching debris: Salvaged Components.',
    'status.starhaven.orbital_collector.working_helium': 'Catching the solar wind: Helium-3.',
    'status.starhaven.orbital_collector.working_carbon': 'Catching Phobos dust: Coal.',
    'status.starhaven.orbital_collector.working_sulfur': 'Catching Io\'s torus: Sulfur.',
    'status.starhaven.orbital_collector.working_ice': 'Catching ice particles: Lunar Ice Crystals.',
    'status.starhaven.orbital_collector.working_ferrite': 'Catching ring debris: Raw Ferrite.',
    'status.starhaven.orbital_collector.working_cryo': 'Catching frozen Veil ice: Cryo Crystals.',
    'status.starhaven.orbital_collector.no_power': 'Needs %s E/t.',
    'status.starhaven.orbital_collector.full': 'Catch full: take it out.',
    'status.starhaven.orbital_collector.wrong_place': 'Nothing worth catching drifts by here: it works in an orbit '
        '(Earth, Moon, Mars, Jupiter, Saturn, Halcyon, Elysian, Obsidian, Nyx) and the Outer Belt Graveyard.',
    'status.starhaven.orbital_collector.no_sky': 'Needs open space above it (nothing overhead).',
    'block.starhaven.plume_crystal_cluster': 'Plume Crystal Cluster',
    'tooltip.starhaven.plume_crystal_cluster': 'Plume spray frozen onto the ice round an Enceladus geyser, and on the '
        'walls of the sea pockets under it. Breaks into a Plume Crystal (by hand too); silk touch keeps the cluster.',
    'block.starhaven.sulfur_concrete': 'Sulfur Concrete',
    'tooltip.starhaven.sulfur_concrete': 'Cast from sulfur and any world\'s regolith: no water, no kiln. Tougher than '
        'stone (blast resistance 9). The building block of a permanent base on an airless world.',
    'item.starhaven.helium3_cell': 'Helium-3 Cell',
    'tooltip.starhaven.helium3_cell': 'Helium-3 caught from the solar wind (Orbital Collector in lunar or Halcyon '
        'orbit). Fusion pellets without lunar ilmenite; 2 cells cool a Cryogenic Core.',
    'fabricator.starhaven.desc.fusion_fuel_pellet_helium3': 'A fusion pellet from ice and solar-wind helium-3 instead of lunar ilmenite (and a Superconductor).',   # Stage 7G
    'fabricator.starhaven.desc.cryo_fusion_pellet_helium3': 'A cryo fusion pellet from cryo crystals and helium-3 (and a Superconductor).',   # Stage 7G
    'fabricator.starhaven.desc.cryogenic_core_helium3': 'A Cryogenic Core cooled by helium-3 dilution: the home '
        'system\'s way to a core without Glacius.',
    'fabricator.starhaven.desc.cryogenic_core_plume': 'A Cryogenic Core cooled by Enceladus\' plume crystals.',
    # the planetary materials' tooltips name their Stage 7C uses too
    'tooltip.starhaven.sulfur': 'Venus\' yellow crust (also caught in Jupiter orbit). Pressure Ceramic; Sulfur Concrete '
        'with regolith; gunpowder with coal.',
    'tooltip.starhaven.vent_minerals': 'Metal sulfides from Europa\'s hydrothermal vents. Sub sonar, the Genome '
        'Archive; crushes into fertiliser (bone meal).',
    'tooltip.starhaven.plume_crystal': 'Frozen spray from an Enceladus geyser (break a Plume Crystal Cluster). Suit '
        'Life Support, Cryogenic Core; research: Cryogenics.',
    'advancements.starhaven.orbital_catch.title': 'What the Orbit Brings',
    'advancements.starhaven.orbital_catch.description': 'Catch something drifting through an orbit with an Orbital Collector.',
}

CHAPTERS = {
    'planetary_purposes': ('Worlds worth returning to', [
        'Every place has something only it gives. A permanent base is never required (an expedition with full tanks '
        'works everywhere), but a base where the place gives most pays back every visit.',
        'Orbital Collector (blueprint: Orbital Construction): a station machine that catches what drifts through its '
        'orbit, under open space, 40 E/t, only while the station is loaded. ' + CATCH_TEXT,
        'Helium-3 makes fusion pellets without lunar ilmenite and, two at a time, cools a Cryogenic Core. Coal from Mars '
        'orbit goes into a Fuel Refinery there: a station that makes its own fuel for the way home.',
        'Geology (only in land generated from this version on — fly further out than you have been to find it): the '
        'Moon\'s lava tubes (skylight pits; ilmenite and ice in the walls; crater-shadow cold inside) and '
        'ilmenite outcrops; Mars\' hoodoos, arches, hematite beds and glacier caves under the poles; Mercury\'s '
        'impact-glass melt sheets and bright hollows caverns; Venus\' sulfur fumaroles and lava tubes (hot: the Pressure '
        'Layer and Thermal Lining); Titan\'s methane caves, ice spires and arches; Enceladus\' penitente fields, ice '
        'arches, plume crystals round the geysers and sea pockets of liquid water under the ice; Europa\'s penitentes '
        'and chaos rafts; Glacius\' crystal caverns; Umbra\'s graviton vaults; Vulkar\'s basalt columns and lava '
        'rifts with rhenium in the walls. Glacius\' crystal caverns lie in the deep cold, lined with deep ice: '
        'ready-made sites for a Deep Cryo Plant (bring Thermal Lining).',
        'Enceladus\' sea pockets hold liquid water: a Water Extractor or buckets fill an Oxygen Generator without '
        'melting ice. Plume Crystal Clusters break into Plume Crystals (by hand) for suit life support and Cryogenic Cores.',
        'Sulfur Concrete: 2 sulfur and 6 regolith (any world) make 8 blocks tougher than stone. Sulfur and coal make '
        'gunpowder; vent minerals make fertiliser (bone meal).',
        'Small derelict satellites drift in some staging orbits. Once sighted (within about 100 blocks), each is a '
        'destination in Navigation\'s Surface tab there: a short hop parks the ship beside it, then spacewalk across. '
        'A beacon light shows where they are.']),
}

REGOLITH = ['starhaven:lunar_regolith', 'starhaven:mars_dust', 'starhaven:mars_regolith', 'starhaven:mercury_regolith',
            'starhaven:venus_regolith', 'starhaven:umbra_regolith', 'starhaven:titan_pebbles']


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    data.update(LANG_KEYS)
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
    return len(LANG_KEYS) + 2 * len(CHAPTERS)


def merge_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def simple_drop(name):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
            'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}'}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def cluster_drop():
    silk = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
        {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{
        'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': 'starhaven:plume_crystal_cluster', 'conditions': [silk]},
            {'type': 'minecraft:item', 'name': 'starhaven:plume_crystal', 'functions': [
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]}


def data_files():
    write(os.path.join(DATA, 'loot_table/blocks/orbital_collector.json'), simple_drop('orbital_collector'))
    write(os.path.join(DATA, 'loot_table/blocks/sulfur_concrete.json'), simple_drop('sulfur_concrete'))
    write(os.path.join(DATA, 'loot_table/blocks/plume_crystal_cluster.json'), cluster_drop())
    merge_tag(os.path.join(DATA, 'tags/block/power_conductors.json'), ['starhaven:orbital_collector'])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json'),
              ['starhaven:orbital_collector', 'starhaven:sulfur_concrete', 'starhaven:plume_crystal_cluster'])
    write(os.path.join(DATA, 'tags/item/regolith.json'), {'replace': False, 'values': REGOLITH})
    write(os.path.join(DATA, 'recipe/sulfur_concrete.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'building',
        'ingredients': [{'item': 'starhaven:sulfur'}] * 2 + [{'tag': 'starhaven:regolith'}] * 6,
        'result': {'id': 'starhaven:sulfur_concrete', 'count': 8}})
    write(os.path.join(DATA, 'recipe/gunpowder_from_sulfur.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'starhaven:sulfur'}, {'item': 'starhaven:sulfur'}, {'tag': 'minecraft:coals'}],
        'result': {'id': 'minecraft:gunpowder', 'count': 2}})
    write(os.path.join(DATA, 'recipe/bone_meal_from_vent_minerals.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc',
        'ingredients': [{'item': 'starhaven:vent_minerals'}],
        'result': {'id': 'minecraft:bone_meal', 'count': 4}})
    # hematite is red ochre: raw hematite grinds into red dye (Mars' pigment; the iron is still the smelting route)
    write(os.path.join(DATA, 'recipe/red_dye_from_raw_hematite.json'), {
        'type': 'minecraft:crafting_shapeless', 'category': 'misc', 'group': 'red_dye',
        'ingredients': [{'item': 'starhaven:raw_hematite'}],
        'result': {'id': 'minecraft:red_dye', 'count': 2}})
    write(os.path.join(DATA, 'advancement/orbital_catch.json'), {
        'display': {'icon': {'id': 'starhaven:orbital_collector'},
                    'title': {'translate': 'advancements.starhaven.orbital_catch.title'},
                    'description': {'translate': 'advancements.starhaven.orbital_catch.description'},
                    'frame': 'task', 'show_toast': True, 'announce_to_chat': False},
        'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': 'starhaven:station'})


def main():
    n = lang()
    data_files()
    print(f'Stage 7C planetary data: {n} text entries, 3 loot tables, 3 recipes, 1 advancement, {len(CHAPTERS)} handbook chapter')


if __name__ == '__main__':
    main()
