#!/usr/bin/env python3
"""Stage 7D equipment data: every English text of the equipment families and the Suit Seal Kit, item models, the
crafting recipes and their recipe-book unlock advancements (granted when the player picks up the family's material),
the sealing smithing recipe, item tags (vanilla tool/armour tags for enchanting, trims and repair; sealable armour;
powder-snow-proof armour), the damage-type tags the armour protects against, and the PDA handbook chapters (merged into
tools/data/handbook_en.json and assets/starhaven/handbook.json; each chapter is hidden until the player knows one of
the family's recipes: assets/starhaven/handbook_gates.json).

SPOILER NOTE: the names, abilities and numbers below are discovered in game. Public docs must not repeat them; the
balance table lives in docs/spoilers/STAGE7_SPOILERS.md (equipment section).

Run: python3 tools/data/generate_stage7_equipment_data.py      (idempotent; only adds/updates Stage 7D keys and files)
Textures: tools/art/generate_stage7_equipment.py.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
MC = os.path.join(RES, 'data/minecraft')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


# family: (material item, handle item, display prefix, {piece: display name override})
FAMILIES = {
    'titanium': ('starhaven:titanium_ingot', 'minecraft:stick',
                 ['sword', 'pickaxe', 'axe', 'shovel', 'hoe', 'helmet', 'chestplate', 'leggings', 'boots'],
                 {}),
    'infernite': ('starhaven:infernite_ingot', 'minecraft:stick',
                  ['pickaxe', 'axe', 'shovel', 'helmet', 'chestplate', 'leggings', 'boots'],
                  {'pickaxe': 'Infernite Forge Pickaxe', 'axe': 'Infernite Forge Axe', 'shovel': 'Infernite Forge Shovel'}),
    'ferrite': ('starhaven:ferrite_ingot', 'minecraft:stick',
                ['pickaxe', 'shovel', 'helmet', 'chestplate', 'leggings', 'boots'],
                {'pickaxe': 'Ferrite Excavator', 'shovel': 'Ferrite Trench Shovel', 'helmet': 'Ferrite Hard Hat'}),
    'abyssal': ('starhaven:abyssal_nodule', 'minecraft:stick',
                ['pickaxe', 'shovel', 'helmet', 'chestplate', 'leggings', 'boots'],
                {'helmet': 'Abyssal Diving Helmet', 'boots': 'Abyssal Fin Boots'}),
    'cryo': ('starhaven:cryo_crystal', 'minecraft:stick',
             ['sword', 'helmet', 'chestplate', 'leggings', 'boots'],
             {'sword': 'Rimeglass Sword', 'helmet': 'Cryo-Crystal Helmet', 'chestplate': 'Cryo-Crystal Chestplate',
              'leggings': 'Cryo-Crystal Leggings', 'boots': 'Cryo-Crystal Boots'}),
    'verdant': ('starhaven:vitalis_root', 'minecraft:stick', ['hoe', 'boots'],
                {'hoe': 'Verdant Hoe', 'boots': 'Verdant Garden Boots'}),
}
TOOLS = {'sword', 'pickaxe', 'axe', 'shovel', 'hoe'}
ARMOR = {'helmet', 'chestplate', 'leggings', 'boots'}
PATTERNS = {
    'sword': ['X', 'X', '#'],
    'pickaxe': ['XXX', ' # ', ' # '],
    'axe': ['XX', 'X#', ' #'],
    'shovel': ['X', '#', '#'],
    'hoe': ['XX', ' #', ' #'],
    'helmet': ['XXX', 'X X'],
    'chestplate': ['X X', 'XXX', 'XXX'],
    'leggings': ['XXX', 'X X', 'X X'],
    'boots': ['X X', 'X X'],
}
TAG_FOR = {'sword': 'swords', 'pickaxe': 'pickaxes', 'axe': 'axes', 'shovel': 'shovels', 'hoe': 'hoes',
           'helmet': 'head_armor', 'chestplate': 'chest_armor', 'leggings': 'leg_armor', 'boots': 'foot_armor'}


def items():
    for fam, (_m, _h, pieces, _n) in FAMILIES.items():
        for p in pieces:
            yield fam, p, f'{fam}_{p}'


def display(fam, piece):
    names = FAMILIES[fam][3]
    if piece in names:
        return names[piece]
    return fam.capitalize() + ' ' + piece.capitalize()


TOOLTIPS = {
    # purpose and where the family belongs
    'titanium': 'Light lunar titanium, easy to enchant: an explorer\'s kit for any world.',
    'infernite': ('Forged from Infernum\'s infernite for lava caves and volcanic worlds.', 'Does not burn in lava.'),
    'ferrite': 'Heavy Ferrus ferrite for big digs and long shifts underground.',
    'abyssal': ('Grown from Neridia\'s abyssal nodules for oceans and flooded caves.', 'You still cannot breathe under water.'),
    'cryo': ('Cut from Glacius\' cryo crystals for frozen worlds and icy caves.', 'Powder snow cannot freeze you.'),
    'verdant': 'Vitalis-grown bio-composite from Aurora, for fields and gardens.',
    # tool and boot abilities
    'ability.auto_smelt': ('Mined drops come out smelted (after Fortune, one for one).', 'Never with Silk Touch; sneak to keep them raw.'),
    'ability.excavate': ('Digs a 3×3 face at a slower pace (nothing harder than the block you mine).', 'Sneak to mine a single block at full speed.'),
    'ability.water_mining': 'Mines as fast under water, swimming or floating as on dry ground.',
    'ability.frostbite': ('Hits slow the target for 2 s', 'and bite harder into heat-born (fire-immune) creatures.'),
    'ability.harvest': ('Use on a ripe crop: harvest it and replant it from its own seeds.', 'Tills 3×3 (sneak for one block).'),
    'ability.garden_step': 'Never tramples farmland; berry bushes neither scratch nor slow you.',
    # armour per piece and full set
    'titanium.piece': 'Each piece: softer landings (protection against falls).',
    'titanium.set': 'Full set: 5% faster on foot.',
    'infernite.piece': 'Each piece: protection against fire and lava, shorter burning; 2% slower.',
    'infernite.set': 'Full set: burning ends much sooner.',
    'ferrite.piece': ('Each piece: protection against blasts, falling blocks and dripstone,', 'steadier in blasts; 2% slower.'),
    'ferrite.set': 'Full set: much harder to knock back.',
    'abyssal.piece': 'Each piece: faster swimming and wading.',
    'abyssal.set': 'Full set: any tool mines under water at full speed.',
    'cryo.piece': 'Each piece: protection against freezing.',
    'cryo.set': 'Full set: melee attackers are slowed.',
    # vacuum
    'sealed': ('Suit-sealed: counts as your spacesuit piece in vacuum.', 'Air still comes only from the suit\'s supply and your tanks.'),
    'unsealed': ('Breathable air only: not sealed against vacuum.', 'Seal it at a Smithing Table: Suit Seal Kit + the matching spacesuit piece.'),
}

LANG_KEYS = {
    'itemGroup.starhaven.equipment': 'Starhaven Equipment',
    'item.starhaven.suit_seal_kit': 'Suit Seal Kit',
    'item.starhaven.suit_seal_kit.title': 'Suit Sealing',
    'item.starhaven.suit_seal_kit.applies_to': 'Family armour (not spacesuit pieces)',
    'item.starhaven.suit_seal_kit.ingredients': 'The matching spacesuit piece',
    'item.starhaven.suit_seal_kit.base_slot': 'Add a piece of family armour',
    'item.starhaven.suit_seal_kit.additions_slot': 'Add the matching spacesuit piece (it is used up)',
    'fabricator.starhaven.desc.suit_seal_kit': 'Gaskets and a titanium seal ring. At a Smithing Table it fuses a piece of family armour with the '
        'matching spacesuit piece: the armour keeps its protection, enchantments and abilities and from then on seals '
        'against vacuum like the suit piece (a chestplate takes over the suit\'s modules). It adds no oxygen of its own.',
}

CHAPTERS = {
    'equipment_titanium': ('Equipment: titanium', [
        'Lunar titanium (smelted from ilmenite) makes a full set of tools and armour at an ordinary crafting table, in the '
        'usual shapes: ingots where iron would go, sticks for handles. The recipes appear in your recipe book the '
        'moment you hold a titanium ingot.',
        'What it is for: light, easy-to-enchant explorer gear (enchantability 18, more than diamond or netherite). Tools '
        'sit between iron and diamond in speed and durability. Armour protects like iron, softens falls on each piece '
        'and, as a full set, makes you 5% faster on foot.',
        'Repair: titanium ingots at an anvil; Mending works. Netherite stays the stronger all-round choice.',
        'In vacuum it needs sealing: see "Sealing armour for vacuum".']),
    'equipment_infernite': ('Equipment: infernite forge gear', [
        'Infernite ingots from Infernum make a pickaxe, an axe, a shovel and a full set of armour at a crafting table '
        '(the usual shapes). The recipes unlock when you hold an infernite ingot.',
        'Forge tools: whatever they mine comes out already smelted, one for one, after Fortune has done its work: raw '
        'iron becomes iron ingots, sand glass, logs charcoal. Silk Touch keeps blocks whole instead, and sneaking keeps '
        'drops raw. Nothing is duplicated and no smelting experience is given.',
        'Forge armour: protection against fire and lava on every piece, shorter burning, and a full set that puts '
        'flames out much sooner; each piece is a little heavy (2% slower). Neither tools nor armour burn in lava. '
        'Infernum\'s radiant heat still needs the Radiant Heat Shield suit module.',
        'Low enchantability (9). Repair with infernite ingots; Mending works.']),
    'equipment_ferrite': ('Equipment: ferrite excavation gear', [
        'Ferrite ingots from Ferrus make the Excavator, the Trench Shovel and a full set of armour at a crafting table '
        '(the usual shapes). The recipes unlock when you hold a ferrite ingot.',
        'Excavation tools dig a 3×3 face around the block you mine, at a slower pace, taking only blocks their kind of '
        'tool is right for and that are not much harder (a stone face never eats obsidian; chests and machines are never '
        'taken). Each block costs durability, and the tools stop before they would break. Sneak to mine a single block '
        'at full speed. Fortune and Silk Touch apply to every block. Very durable, slow, hard to enchant.',
        'Mining armour: protection against blasts, falling blocks and dripstone on every piece, steadier in explosions, '
        'and a full set that is hard to knock back; each piece is a little heavy (2% slower).',
        'Repair with ferrite ingots; Mending works.']),
    'equipment_abyssal': ('Equipment: abyssal diving gear', [
        'Abyssal nodules from Neridia\'s sea floor make a pickaxe, a shovel and a full set of armour at a crafting table '
        '(the usual shapes). The recipes unlock when you hold an abyssal nodule.',
        'The tools mine as fast under water, swimming or floating as on dry ground. The armour speeds up swimming and '
        'wading on every piece; a full set lets any tool mine under water at full speed.',
        'It does not let you breathe: under water you still need air (on Earth) or your sealed suit and its oxygen, and '
        'deep oceans still need the Pressure Layer module. Lighter protection than iron, good enchantability.',
        'Repair with abyssal nodules; Mending works.']),
    'equipment_cryo': ('Equipment: cryo-crystal gear', [
        'Cryo crystals from Glacius make the Rimeglass Sword and a full set of armour at a crafting table (the usual '
        'shapes, a stick for the hilt). The recipes unlock when you hold a cryo crystal.',
        'The sword is quick, slows what it hits for two seconds and bites harder into heat-born creatures that fire '
        'cannot hurt. Crystal is brittle: less durable than diamond.',
        'The armour keeps powder snow from freezing you, protects against freezing on every piece, and as a full set '
        'slows anyone who strikes you in melee. Glacius\' deep cold and the cold of airless worlds are still answered '
        'by the Thermal Lining suit module.',
        'Repair with cryo crystals; Mending works.']),
    'equipment_verdant': ('Equipment: verdant gardening gear', [
        'Vitalis roots from Aurora grow into the Verdant Hoe and Verdant Garden Boots at a crafting table (the usual '
        'shapes). The recipes unlock when you hold a vitalis root.',
        'The hoe harvests a ripe crop with one use and replants it from one of its own seeds (no seed in the harvest, no '
        'replanting; Fortune works as usual). On soil it tills a 3×3 patch; sneak to till one block.',
        'The boots never trample farmland and walk through berry bushes unscathed. Light protection only.',
        'Repair with vitalis roots; Mending works.']),
    'equipment_sealing': ('Sealing armour for vacuum', [
        'Family armour is ordinary armour: on an airless world it does not seal, and no armour ever supplies oxygen. To '
        'take a piece into vacuum, seal it: put a Suit Seal Kit (Fabricator, Equipment), the armour piece and the '
        'matching spacesuit piece into a Smithing Table. The spacesuit piece is used up; the armour keeps its '
        'protection, enchantments, damage and abilities and is from then on also that spacesuit piece.',
        'Any mix works: a sealed helmet with the rest of your spacesuit, or a fully sealed set. A sealed chestplate '
        'takes over the suit chestplate\'s modules (install more as usual, three at most) and its jetpack propellant.',
        'Nothing else changes: your air is still the suit\'s supply plus your tanks, refilled from real sources; '
        'heat, cold, pressure, radiation and radiant heat still need their suit modules. The tooltip of every piece says '
        'whether it is sealed.']),
}
GATES = {f'equipment_{fam}': [f'starhaven:{fam}_{FAMILIES[fam][2][0]}'] for fam in FAMILIES}
GATES['equipment_sealing'] = [f'starhaven:{fam}_{p}' for fam, p, _ in items() if p in ARMOR]


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    for fam, p, iid in items():
        LANG_KEYS[f'item.starhaven.{iid}'] = display(fam, p)
    for k, v in TOOLTIPS.items():
        # a long entry is two lines (<key> and <key>.2) so no tooltip runs off a 640-wide GUI
        first, second = (v, None) if isinstance(v, str) else v
        LANG_KEYS[f'tooltip.starhaven.equipment.{k}'] = first
        if second:
            LANG_KEYS[f'tooltip.starhaven.equipment.{k}.2'] = second
        assert len(first) <= 80 and (second is None or len(second) <= 80), k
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
    write(os.path.join(ASSETS, 'handbook_gates.json'), GATES)
    data.update(book['text'])
    write(LANG, data)
    return len(LANG_KEYS)


def models():
    for fam, p, iid in items():
        parent = 'minecraft:item/handheld' if p in TOOLS else 'minecraft:item/generated'
        write(os.path.join(ASSETS, 'models/item', iid + '.json'), {'parent': parent, 'textures': {'layer0': f'starhaven:item/{iid}'}})
    write(os.path.join(ASSETS, 'models/item/suit_seal_kit.json'),
          {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'starhaven:item/suit_seal_kit'}})


def recipes():
    for fam, (material, handle, pieces, _n) in FAMILIES.items():
        unlocked = []
        for p in pieces:
            iid = f'{fam}_{p}'
            pattern = PATTERNS[p]
            key = {'X': {'item': material}}
            if any('#' in row for row in pattern):
                key['#'] = {'item': handle}
            write(os.path.join(DATA, 'recipe', iid + '.json'), {
                'type': 'minecraft:crafting_shaped', 'category': 'equipment', 'key': key, 'pattern': pattern,
                'result': {'count': 1, 'id': f'starhaven:{iid}'}})
            unlocked.append(f'starhaven:{iid}')
        # recipe-book unlock: holding the material teaches every recipe of the family (vanilla mechanism)
        write(os.path.join(DATA, 'advancement/recipes/equipment', fam + '.json'), {
            'parent': 'minecraft:recipes/root',
            'criteria': {
                'has_material': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': material}]}},
                'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipe': unlocked[0]}},
            },
            'requirements': [['has_the_recipe', 'has_material']],
            'rewards': {'recipes': unlocked}})
    write(os.path.join(DATA, 'recipe', 'suit_seal.json'), {'type': 'starhaven:suit_seal'})


def merge_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def tags():
    by_tag = {}
    armor = []
    for fam, p, iid in items():
        by_tag.setdefault(TAG_FOR[p], []).append(f'starhaven:{iid}')
        if p in ARMOR:
            armor.append(f'starhaven:{iid}')
        if p == 'pickaxe':
            by_tag.setdefault('cluster_max_harvestables', []).append(f'starhaven:{iid}')
    for tag, values in by_tag.items():
        merge_tag(os.path.join(MC, 'tags/item', tag + '.json'), values)
    merge_tag(os.path.join(MC, 'tags/item/trimmable_armor.json'), armor)
    merge_tag(os.path.join(MC, 'tags/item/freeze_immune_wearables.json'), [a for a in armor if a.startswith('starhaven:cryo_')])
    write(os.path.join(DATA, 'tags/item/sealable_armor.json'), {'replace': False, 'values': armor})
    # what each family's armour protects against (protection points, under the vanilla cap)
    dmg = os.path.join(DATA, 'tags/damage_type')
    write(os.path.join(dmg, 'equipment_fall.json'), {'replace': False, 'values': ['#minecraft:is_fall']})
    write(os.path.join(dmg, 'equipment_heat.json'), {'replace': False, 'values': ['#minecraft:is_fire']})
    write(os.path.join(dmg, 'equipment_cold.json'), {'replace': False, 'values': ['#minecraft:is_freezing']})
    write(os.path.join(dmg, 'equipment_mining.json'), {'replace': False, 'values': [
        '#minecraft:is_explosion', 'minecraft:falling_block', 'minecraft:falling_anvil', 'minecraft:falling_stalactite',
        'minecraft:stalagmite']})
    return len(armor)


def main():
    n = lang()
    models()
    recipes()
    a = tags()
    count = sum(1 for _ in items())
    print(f'Stage 7D equipment: {count} family items + Suit Seal Kit, {n} text entries, {len(CHAPTERS)} handbook chapters, '
          f'{a} armour pieces, {len(FAMILIES)} recipe-unlock advancements')


if __name__ == '__main__':
    main()
