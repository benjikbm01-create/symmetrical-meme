#!/usr/bin/env python3
"""Stage 7G data (workstream 7G, industry and automation): every English text of the seven automation machines and their
screens, loot tables, block tags (power conductors, pickaxe, the Excavator's natural-ground tag, the Crop Harvester's
plant tags), the advancement and the PDA handbook chapter (merged into tools/data/handbook_en.json and
assets/starhaven/handbook.json).

Run: python3 tools/data/generate_stage7_automation_data.py      (idempotent; only adds/updates Stage 7G keys and files)
Models and textures: tools/art/generate_automation_models.py.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import glob
import json
import os
import re

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')

MACHINES = ['crop_harvester', 'excavator', 'transfer_node', 'sorting_hub', 'storage_vault', 'induction_furnace', 'auto_fabricator']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


K = 'screen.starhaven.auto.'

LANG_KEYS = {
    # ---- names, tooltips, blueprint descriptions
    'block.starhaven.crop_harvester': 'Crop Harvester',
    'tooltip.starhaven.crop_harvester': 'Watches a 9 × 9 field behind it (where you faced when placing it): picks ripe '
        'crops, berries, melons and pumpkins, sugar cane and cactus, replants from the harvest\'s own seeds, and keeps the '
        'produce or puts it into a chest touching it. 2 E/t + 60 E per plant. Crops grow at their normal pace.',
    'fabricator.starhaven.desc.crop_harvester': 'Harvests and replants a 9 × 9 field behind it while loaded: any ripe crop '
        '(modded ones too), berries, melons, pumpkins, cane and cactus. 2 E/t + 60 E per plant.',
    'block.starhaven.excavator': 'Excavator',
    'tooltip.starhaven.excavator': 'Digs a square pit (3 × 3 to 9 × 9) behind it, layer by layer down to bedrock, '
        'shown as an outline until you start it. Only natural ground: never placed blocks, anything next to them, '
        'containers, machines, protected ruins or blocks touching water or lava. 40 E/t; stone takes half a second.',
    'fabricator.starhaven.desc.excavator': 'A powered quarry for natural ground: a visible square pit, layer by layer '
        'down to bedrock. Never digs anything built. 40 E/t.',
    'block.starhaven.transfer_node': 'Transfer Node',
    'tooltip.starhaven.transfer_node': 'Place it against an inventory: it takes items from that one and pushes them into '
        'the one in front of it (any direction), up to 10 items a second, through each inventory\'s own sides. Filter: '
        '9 example items, allow or block. Needs power (2 E per item batch).',
    'fabricator.starhaven.desc.transfer_node': 'Two nodes that move items from the inventory behind them to the one in '
        'front, in any direction, with a filter. Neighbours only.',
    'block.starhaven.sorting_hub': 'Sorting Hub',
    'tooltip.starhaven.sorting_hub': 'Sends what is put into it out through its six faces: each face Off, a Filter (4 '
        'kinds of item) or The rest. Up to 80 items a second into the inventories touching it. Faces start Off.',
    'fabricator.starhaven.desc.sorting_hub': 'Sorts items into the inventories touching its six faces by filter, with '
        'one face for everything else.',
    'block.starhaven.storage_vault': 'Storage Vault',
    'tooltip.starhaven.storage_vault': '108 slots (two large chests) in one block, with search and a Sort button '
        '(200 E from its grid). Storing and taking never need power. Its filter decides what hoppers and nodes may put in.',
    'fabricator.starhaven.desc.storage_vault': 'Two large chests of storage in one block: search, sort, an automation '
        'filter. No remote access.',
    'block.starhaven.induction_furnace': 'Induction Furnace',
    'tooltip.starhaven.induction_furnace': 'Smelts anything a furnace smelts with power instead of fuel, twice as fast '
        '(30 E/t). Feed it from the top or sides, take results from the bottom. Keeps the experience for you.',
    'fabricator.starhaven.desc.induction_furnace': 'A powered furnace: every furnace recipe, twice as fast, no fuel, '
        'hopper-friendly. 30 E/t.',
    'block.starhaven.auto_fabricator': 'Auto-Fabricator',
    'tooltip.starhaven.auto_fabricator': 'Makes one Fabricator blueprint you have unlocked again and again from its '
        'input slots and the inventories touching its top, back and sides. 8 s and 6,400 E per run; results come out of '
        'the bottom. Oxygen tanks come out empty.',
    'fabricator.starhaven.desc.auto_fabricator': 'Repeats one unlocked blueprint from what it is given and what touches '
        'it. 40 E/t, 8 s per run.',

    # ---- status sentences (right-click and the screens); %s = this machine's power draw
    'status.starhaven.crop_harvester.off': 'Switched off.',
    'status.starhaven.crop_harvester.working': 'Watching the field: nothing ripe right now.',
    'status.starhaven.crop_harvester.working_harvest': 'Harvesting and replanting.',
    'status.starhaven.crop_harvester.no_power': 'No power: needs %s E/t (and 60 E per plant). Connect a cable or a generator.',
    'status.starhaven.crop_harvester.full': 'Full: take the produce out, or put a chest against it.',
    'status.starhaven.excavator.off': 'Stopped. Check the outline, then press Start.',
    'status.starhaven.excavator.working': 'Digging.',
    'status.starhaven.excavator.no_power': 'No power: needs %s E/t.',
    'status.starhaven.excavator.full': 'Full: empty it, or put a chest or Storage Vault against it.',
    'status.starhaven.excavator.finished': 'Finished: dug down to the bottom of the world. Restart to look again.',
    'status.starhaven.excavator.scanning': 'Looking for natural ground to dig.',
    'status.starhaven.transfer_node.off': 'Switched off.',
    'status.starhaven.transfer_node.working': 'Moving items.',
    'status.starhaven.transfer_node.waiting': 'Waiting: nothing to move that the filter allows, or the target is full.',
    'status.starhaven.transfer_node.no_source': 'Nothing to take from: place it against an inventory (it takes from behind).',
    'status.starhaven.transfer_node.no_target': 'Nothing to put into: the inventory goes in front of it.',
    'status.starhaven.transfer_node.no_power': 'No power: it needs a cable or a powered machine touching it.',
    'status.starhaven.sorting_hub.off': 'Switched off.',
    'status.starhaven.sorting_hub.working': 'Sorting.',
    'status.starhaven.sorting_hub.waiting': 'Waiting for items.',
    'status.starhaven.sorting_hub.no_route': 'Every face is Off: set a face to Filter or The rest.',
    'status.starhaven.sorting_hub.jammed': 'Stuck: no face takes what is waiting (full, or no inventory there).',
    'status.starhaven.sorting_hub.no_power': 'No power: connect a cable or a powered machine.',
    'status.starhaven.storage_vault.ready': 'Ready.',
    'status.starhaven.storage_vault.sorted': 'Sorted.',
    'status.starhaven.storage_vault.no_power': 'Sorting needs %s E from a power grid (storing never does).',
    'status.starhaven.induction_furnace.idle': 'Empty: put something to smelt in.',
    'status.starhaven.induction_furnace.working': 'Smelting.',
    'status.starhaven.induction_furnace.no_power': 'No power: needs %s E/t.',
    'status.starhaven.induction_furnace.full': 'Output full: take the result out.',
    'status.starhaven.induction_furnace.no_recipe': 'That does not smelt.',
    'status.starhaven.induction_furnace.off': 'Switched off.',
    'status.starhaven.auto_fabricator.no_blueprint': 'No blueprint: choose one under Blueprints.',
    'status.starhaven.auto_fabricator.working': 'Fabricating.',
    'status.starhaven.auto_fabricator.missing': 'Missing ingredients: put them in, or in a chest touching it.',
    'status.starhaven.auto_fabricator.no_power': 'No power: needs %s E/t.',
    'status.starhaven.auto_fabricator.full': 'Output full: empty it (a hopper below works).',
    'status.starhaven.auto_fabricator.off': 'Switched off.',

    # ---- shared screen words
    K + 'inventory': 'Inventory',
    K + 'power': 'Power',
    K + 'power_value': '%s E/t',
    K + 'power_says': 'Asks for %s E/t; the grid makes %s E/t and uses %s E/t.',
    K + 'start': 'Start',
    K + 'stop': 'Stop',
    K + 'show_area': 'Show area',
    K + 'show_area.short': 'Area',
    K + 'hide_area': 'Hide area',
    K + 'hide_area.short': 'Area',
    K + 'input': 'Input',
    K + 'output': 'Output',
    K + 'ticks': '%s / %s',
    K + 'filter': 'Filter',
    K + 'filter.allow': 'Allow listed',
    K + 'filter.allow.short': 'Allow',
    K + 'filter.deny': 'Block listed',
    K + 'filter.deny.short': 'Block',
    K + 'filter.clear': 'Clear',
    K + 'filter.mode_tip': 'Allow: only the listed kinds move. Block: everything except them. An empty filter lets everything through.',
    K + 'filter.hint': 'Click a filter slot with an item to list its kind (nothing is taken); click empty-handed to remove it.',
    # status chips (icon + word)
    K + 'chip.off': 'OFF',
    K + 'chip.working': 'WORKING',
    K + 'chip.working_harvest': 'HARVESTING',
    K + 'chip.working_harvest.short': 'PICKING',
    K + 'chip.no_power': 'NO POWER',
    K + 'chip.full': 'FULL',
    K + 'chip.finished': 'FINISHED',
    K + 'chip.finished.short': 'DONE',
    K + 'chip.scanning': 'LOOKING',
    K + 'chip.waiting': 'WAITING',
    K + 'chip.no_source': 'NO SOURCE',
    K + 'chip.no_target': 'NO TARGET',
    K + 'chip.no_route': 'NO ROUTE',
    K + 'chip.jammed': 'STUCK',
    K + 'chip.ready': 'READY',
    K + 'chip.sorted': 'SORTED',
    K + 'chip.idle': 'IDLE',
    K + 'chip.no_recipe': 'CANNOT SMELT',
    K + 'chip.no_recipe.short': 'NO RECIPE',
    K + 'chip.no_blueprint': 'NO BLUEPRINT',
    K + 'chip.no_blueprint.short': 'NONE SET',
    K + 'chip.missing': 'MISSING',
    # harvester
    K + 'harvester.field': 'Field (9 × 9)',
    K + 'harvester.field_says': 'The field, 9 by 9 blocks behind the machine; checking spot %s of %s.',
    K + 'harvester.produce': 'Produce',
    K + 'harvester.picked': 'Picked',
    K + 'harvester.picked_value': '%s plants (%s E each)',
    # excavator
    K + 'excavator.pit_says': 'The pit, %s by %s blocks, being dug at height %s, %s layers down.',
    K + 'excavator.area': 'Area %s × %s',
    K + 'excavator.layer': 'Layer y %s (%s down)',
    K + 'excavator.mined': 'Dug: %s blocks',
    K + 'excavator.left': 'Left: %s built or not natural, %s by water or lava, %s protected',
    K + 'excavator.left.short': 'Left: %s built, %s by fluids, %s protected',
    K + 'excavator.size': 'Size %s × %s',
    K + 'excavator.size_tip': 'Change the area (3, 5, 7, 9). The pit starts again from the top.',
    K + 'excavator.restart': 'Restart',
    K + 'excavator.restart_tip': 'Start again from the top layer (blocks it left are looked at again).',
    # node
    K + 'node.from': 'Behind',
    K + 'node.to': 'In front',
    K + 'node.moved': 'Moved',
    K + 'node.moved_value': '%s items (up to %s / s)',
    # hub
    K + 'hub.buffer': 'Waiting',
    K + 'hub.sorted': 'Sorted %s (up to %s / s)',
    K + 'hub.connected': 'An inventory is here',
    K + 'hub.nothing': 'Nothing to sort into here',
    K + 'hub.mode.off': 'Off',
    K + 'hub.mode.filter': 'Filter',
    K + 'hub.mode.rest': 'The rest',
    K + 'hub.mode.rest.short': 'Rest',
    K + 'hub.mode_tip.off': 'Nothing goes out of this face. Click: Filter.',
    K + 'hub.mode_tip.filter': 'The kinds listed here go out of this face. Click: The rest.',
    K + 'hub.mode_tip.rest': 'Whatever no filter face lists goes out of this face. Click: Off.',
    K + 'face.down': 'Down',
    K + 'face.up': 'Up',
    K + 'face.north': 'North',
    K + 'face.north.short': 'N',
    K + 'face.south': 'South',
    K + 'face.south.short': 'S',
    K + 'face.west': 'West',
    K + 'face.west.short': 'W',
    K + 'face.east': 'East',
    K + 'face.east.short': 'E',
    # vault
    K + 'vault.sort': 'Sort',
    K + 'vault.sort_tip': 'Merge part stacks and order everything by kind (200 E).',
    K + 'vault.sort_no_power': 'Sorting needs 200 E from a power grid; storing and taking never do.',
    K + 'vault.search': 'Search…',
    K + 'vault.used': '%s / %s slots',
    K + 'vault.found': '%s found',
    K + 'vault.filter': 'Automation filter',
    K + 'vault.filter_tip': 'What hoppers, nodes and machines may put in. You can always put anything in by hand.',
    K + 'vault.filter_on': 'Hoppers and nodes may only put in what the filter allows.',
    K + 'vault.filter_off': 'No filter: hoppers and nodes may put anything in.',
    # furnace
    K + 'furnace.coil': 'Induction coil',
    K + 'furnace.coil_says': 'Smelting, %s percent done.',
    K + 'furnace.progress': 'Progress',
    K + 'furnace.smelted': 'Smelted',
    K + 'furnace.smelted_value': '%s items (%s XP kept)',
    # auto-fabricator
    K + 'fab.tab_machine': 'Machine',
    K + 'fab.tab_blueprints': 'Blueprints',
    K + 'fab.none': 'No blueprint chosen. Open Blueprints and pick one you have unlocked.',
    K + 'fab.count_name': '%s × %s',
    K + 'fab.part_says': '%s: %s here, %s needed',
    K + 'fab.have_need': '%s / %s',
    K + 'fab.progress': 'Progress',
    K + 'fab.made': '%s made',
    K + 'fab.ingredients': 'Ingredients (also from chests touching it)',
    K + 'fab.ingredients.short': 'Ingredients',
    K + 'fab.search': 'Search blueprints…',
    K + 'fab.pick': 'Pick a blueprint',
    K + 'fab.pick_hint': 'Only blueprints you have unlocked are listed.',
    K + 'fab.needs': 'Each run takes %s.',
    K + 'fab.only_unlocked':'It makes only blueprints its chooser has unlocked; the server checks.',
    K + 'fab.make': 'Make this',
    K + 'fab.clear': 'None',
    'narration.starhaven.auto.search': 'Search box: %s',
    'narration.starhaven.auto.vault_rows': 'Rows %s to %s of %s, %s slots shown',

    'advancements.starhaven.automation.title': 'Let the Machines Work',
    'advancements.starhaven.automation.description': 'Have an automation machine harvest, dig, smelt or fabricate for you.',
}

CHAPTERS = {
    'automation': ('Automation', [
        'Moderate local automation for a base on Earth or anywhere else: machines that take repetitive work off your '
        'hands after you have been to the Moon (titanium). Every one needs power, works only while its chunk is loaded '
        '(no catching up later), reaches only what touches it or its visible work area, and never makes anything from '
        'nothing.',
        'Crop Harvester: place it at the edge of a field facing away from it — it watches the 9 × 9 behind it. Ripe crops '
        '(Starhaven\'s, vanilla and other mods\' crops with a growth age), berries, melons and pumpkins from a stem, '
        'sugar cane and cactus are picked; one seed from each harvest goes back in the ground. Produce stays in its 18 '
        'slots or goes into a chest touching it. 2 E/t + 60 E per plant; crops still grow at their own pace.',
        'Excavator (Lunar Geology): a square pit behind it, 3 × 3 to 9 × 9, down to bedrock. Show area draws the outline; '
        'it only starts when you press Start. It digs natural ground only: never a block someone placed, anything touching '
        'one, a chest or machine, a protected ruin, or ground touching water or lava (left as walls). 40 E/t, half a '
        'second for stone. Drops as a diamond pickaxe would (no fortune); a chest or Storage Vault touching it catches them.',
        'Transfer Node: place it against the inventory to take from; it pushes into the inventory in front of it, any '
        'direction, up to 10 items a second, through each inventory\'s own sides (a furnace gives only its result from '
        'below). Filter: click a slot with an item to list its kind, Allow or Block.',
        'Sorting Hub: everything put into it goes out through its six faces into the inventories touching them. Set each '
        'face Off, Filter (four kinds) or The rest. An item with a filter face waits for that face rather than spilling.',
        'Storage Vault: 108 slots, a search box and Sort (200 E). Storing and taking never need power. Its filter limits '
        'what automation may put in.',
        'Induction Furnace: every furnace recipe with power instead of fuel, twice as fast, 30 E/t. Top and sides in, '
        'bottom out; the experience waits for you.',
        'Auto-Fabricator (Orbital Construction): choose a blueprint you have unlocked; it makes it again and again from '
        'its input slots and chests touching its top, back and sides (8 s, 6,400 E per run). It takes every ingredient '
        'at once at the end of a run or none at all. Results come out of the bottom.']),
}

# ---- Excavator: natural ground (vanilla tags + every Starhaven world's own rock, soil, ice and ores)
EXCAVATABLE_VANILLA = [
    '#minecraft:base_stone_overworld', '#minecraft:base_stone_nether', '#minecraft:dirt', '#minecraft:sand',
    'minecraft:gravel', 'minecraft:clay', 'minecraft:calcite', 'minecraft:dripstone_block', 'minecraft:smooth_basalt',
    'minecraft:soul_sand', 'minecraft:soul_soil', 'minecraft:end_stone', 'minecraft:snow_block',
    '#minecraft:coal_ores', '#minecraft:iron_ores', '#minecraft:copper_ores', '#minecraft:gold_ores', '#minecraft:redstone_ores',
    '#minecraft:lapis_ores', '#minecraft:diamond_ores', '#minecraft:emerald_ores', 'minecraft:nether_quartz_ore',
    'minecraft:nether_gold_ore', '#c:ores']
CLEARS = ['minecraft:short_grass', 'minecraft:tall_grass', 'minecraft:fern', 'minecraft:large_fern', 'minecraft:dead_bush',
          'minecraft:snow', '#minecraft:small_flowers', 'minecraft:moss_carpet']
# made blocks that also appear in worldgen (wreck hulls, panels) and fluids are never "ground"
NOT_GROUND = re.compile(r'(hull|panel|liquid|methane|crystal_cluster|plume_frost|growth|flora|veg|spores|moss$|_site$)')


def starhaven_ground():
    """Every Starhaven block the world generators place as ground (rock, soil, sand, ice, ores)."""
    names = set()
    for f in glob.glob(os.path.join(DATA, 'worldgen/noise_settings/*.json')) + glob.glob(os.path.join(DATA, 'worldgen/configured_feature/*.json')):
        with open(f, encoding='utf-8') as fh:
            s = fh.read()
        for m in re.finditer(r'"Name"\s*:\s*"(starhaven:[a-z0-9_]+)"', s):
            names.add(m.group(1))
    out = []
    for n in sorted(names):
        path = n.split(':')[1]
        if NOT_GROUND.search(path):
            continue
        if not os.path.exists(os.path.join(ASSETS, 'blockstates', path + '.json')):
            continue
        out.append(n)
    return out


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


def optional(values):
    """Tag entries for other mods' and convention tags are optional (a missing one never breaks loading)."""
    return [{'id': v, 'required': False} if v.startswith('#c:') else v for v in values]


def data_files():
    for m in MACHINES:
        write(os.path.join(DATA, 'loot_table/blocks', m + '.json'), simple_drop(m))
    merge_tag(os.path.join(DATA, 'tags/block/power_conductors.json'), ['starhaven:' + m for m in MACHINES])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json'), ['starhaven:' + m for m in MACHINES])
    ground = starhaven_ground()
    write(os.path.join(DATA, 'tags/block/excavatable.json'), {'replace': False, 'values': optional(EXCAVATABLE_VANILLA) + ground})
    write(os.path.join(DATA, 'tags/block/excavator_clears.json'), {'replace': False, 'values': CLEARS})
    write(os.path.join(DATA, 'tags/block/harvestable_aged.json'), {'replace': False, 'values': ['minecraft:nether_wart', 'minecraft:cocoa']})
    write(os.path.join(DATA, 'tags/block/harvestable_fruit.json'), {'replace': False, 'values': ['minecraft:melon', 'minecraft:pumpkin']})
    write(os.path.join(DATA, 'tags/block/harvestable_column.json'), {'replace': False,
          'values': ['minecraft:sugar_cane', 'minecraft:cactus', 'minecraft:bamboo']})
    write(os.path.join(DATA, 'advancement/automation.json'), {
        'display': {'icon': {'id': 'starhaven:crop_harvester'},
                    'title': {'translate': 'advancements.starhaven.automation.title'},
                    'description': {'translate': 'advancements.starhaven.automation.description'},
                    'frame': 'task', 'show_toast': True, 'announce_to_chat': False},
        'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': 'starhaven:fabricator'})
    return len(ground)


def main():
    n = lang()
    g = data_files()
    print(f'Stage 7G automation data: {n} text entries, {len(MACHINES)} loot tables, 5 tags ({g} Starhaven ground blocks), '
          f'1 advancement, {len(CHAPTERS)} handbook chapter')


if __name__ == '__main__':
    main()
