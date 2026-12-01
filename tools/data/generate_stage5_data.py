#!/usr/bin/env python3
"""Starhaven Stage 5 data: blockstates, block/item models, loot tables, tags and English text for the Stage 5 blocks
and items. Idempotent: run it after adding entries below. It only ADDS/updates Stage 5 entries; every other key in
en_us.json and every other tag value is kept.

Run: python3 tools/data/generate_stage5_data.py
"""
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'starhaven')
DATA = os.path.join(ROOT, 'data')

# Orientable machine blocks with a lit variant (textures <id>_front, _front_on, _side, _top from the Stage 5 art script)
MACHINES = ['vent_generator', 'geothermal_generator', 'wind_turbine', 'geyser_tap',
            'arc_furnace', 'regolith_processor', 'atmospheric_collector', 'cryo_condenser']
# Plain items with a generated sprite (textures/item/<id>.png)
ITEMS = ['conductive_alloy', 'photovoltaic_wafer', 'advanced_polymer', 'superconductor', 'energy_cell']
OXYGEN_CONDUCTORS = ['regolith_processor']

LANG = {
    # ---------------------------------------------------------------- planetary power
    'block.starhaven.vent_generator': 'Hydrothermal Vent Generator',
    'fabricator.starhaven.desc.vent_generator': 'Power from Europa\'s sea-floor vents: in water, within 3 blocks of a hydrothermal vent. 35 E/t per vent (up to 2).',
    'block.starhaven.geothermal_generator': 'Geothermal Generator',
    'fabricator.starhaven.desc.geothermal_generator': 'Power from lava 1–4 blocks below it (Venus\'s fissures and lava plains). 25 E/t per lava block up to 3; ×1.4 on hot worlds.',
    'block.starhaven.wind_turbine': 'Wind Turbine',
    'fabricator.starhaven.desc.wind_turbine': 'Power from wind: open sky and an atmosphere (Earth, Mars, Titan, Venus). Higher above the ground is better; storms help.',
    'block.starhaven.geyser_tap': 'Geyser Tap',
    'fabricator.starhaven.desc.geyser_tap': 'Place it on or beside an Enceladus geyser vent: it captures each eruption and releases the power evenly (about 30 E/t per vent).',
    'status.starhaven.env_gen.starting': 'Checking its surroundings…',
    'status.starhaven.env_gen.vent_dry': 'Needs water around it: it cools against the ocean.',
    'status.starhaven.env_gen.vent_none': 'No hydrothermal vent within 3 blocks.',
    'status.starhaven.env_gen.vent_on': 'Vent heat: +%s E/t from %s vent.',
    'status.starhaven.env_gen.vent_max': 'Two vents: +%s E/t (the most it can use).',
    'status.starhaven.env_gen.geo_none': 'No lava 1–4 blocks below it.',
    'status.starhaven.env_gen.geo_on': 'Geothermal: +%s E/t from %s lava blocks below.',
    'status.starhaven.env_gen.geo_hot': 'Geothermal on a hot world: +%s E/t from %s lava blocks below.',
    'status.starhaven.env_gen.wind_vacuum': 'No air here: nothing to turn the blades.',
    'status.starhaven.env_gen.wind_sheltered': 'Sheltered: it needs open sky above.',
    'status.starhaven.env_gen.wind_low': 'Low and sheltered: +%s E/t (height factor %s%%; mount it higher).',
    'status.starhaven.env_gen.wind_on': 'Wind: +%s E/t (height factor %s%%).',
    'status.starhaven.env_gen.wind_storm': 'Storm winds: +%s E/t (height factor %s%%).',
    'status.starhaven.env_gen.geyser_none': 'No geyser vent under or beside it.',
    'status.starhaven.env_gen.geyser_on': 'Releasing eruption energy: +%s E/t.',
    'status.starhaven.env_gen.geyser_wait': 'Waiting for the next eruption…',
    # ---------------------------------------------------------------- industry
    'block.starhaven.arc_furnace': 'Arc Furnace',
    'fabricator.starhaven.desc.arc_furnace': 'Energy-hungry smelter (160 E/t): Iridium Ingot → 3 Conductive Alloy; 2 Impact Glass → Photovoltaic Wafer. Mercury\'s sunlight makes it cheap to run.',
    'screen.starhaven.arc_furnace.in': 'Iridium / impact glass',
    'screen.starhaven.arc_furnace.out': 'Output',
    'screen.starhaven.arc_furnace.extra': 'Draws %s E/t while working',
    'status.starhaven.arc_furnace.idle': 'Idle.',
    'status.starhaven.arc_furnace.working': 'Arc lit: refining (%s E/t).',
    'status.starhaven.arc_furnace.no_power': 'Not enough power: it needs %s E/t (a Mercury solar field or a large grid).',
    'status.starhaven.arc_furnace.full': 'Output full: take it out.',
    'status.starhaven.arc_furnace.no_input': 'Needs an Iridium Ingot or 2 Impact Glass.',
    'status.starhaven.arc_furnace.wrong_place': 'Cannot work here.',
    'status.starhaven.arc_furnace.no_sky': 'Cannot work here.',
    'status.starhaven.arc_furnace.no_network': 'Cannot work here.',
    'block.starhaven.regolith_processor': 'Regolith Processor',
    'fabricator.starhaven.desc.regolith_processor': 'Lunar regolith + 40 E/t → 60 O₂ into its oxygen network (no water needed), and a Raw Ilmenite every 8 loads.',
    'screen.starhaven.regolith_processor.in': 'Lunar regolith',
    'screen.starhaven.regolith_processor.out': 'Ilmenite',
    'screen.starhaven.regolith_processor.extra': 'O₂ waiting for the network: %s',
    'status.starhaven.regolith_processor.idle': 'Idle.',
    'status.starhaven.regolith_processor.working': 'Baking oxygen out of regolith (%s O₂ waiting).',
    'status.starhaven.regolith_processor.no_power': 'No power (needs 40 E/t).',
    'status.starhaven.regolith_processor.full': 'Full: connect a storage tank or distributor so the oxygen can leave, or take the ilmenite out.',
    'status.starhaven.regolith_processor.no_input': 'Needs Lunar Regolith.',
    'status.starhaven.regolith_processor.wrong_place': 'Cannot work here.',
    'status.starhaven.regolith_processor.no_sky': 'Cannot work here.',
    'status.starhaven.regolith_processor.no_network': 'Not on an oxygen network.',
    'block.starhaven.atmospheric_collector': 'Atmospheric Collector',
    'fabricator.starhaven.desc.atmospheric_collector': 'Draws chemistry from dense air (Venus, Titan) under open sky: Advanced Polymer; on Venus every other cycle gives Sulfur. 30 E/t.',
    'screen.starhaven.atmospheric_collector.in': 'Collected',
    'screen.starhaven.atmospheric_collector.out': 'Output',
    'screen.starhaven.atmospheric_collector.extra': 'Draws %s E/t while working',
    'status.starhaven.atmospheric_collector.idle': 'Idle.',
    'status.starhaven.atmospheric_collector.working': 'Collecting from the atmosphere (%s E/t).',
    'status.starhaven.atmospheric_collector.no_power': 'No power (needs %s E/t).',
    'status.starhaven.atmospheric_collector.full': 'Output full: take it out.',
    'status.starhaven.atmospheric_collector.no_input': 'Idle.',
    'status.starhaven.atmospheric_collector.wrong_place': 'The air here is too thin (or absent): it works in Venus\'s and Titan\'s dense atmospheres.',
    'status.starhaven.atmospheric_collector.no_sky': 'Needs open sky above it.',
    'status.starhaven.atmospheric_collector.no_network': 'Idle.',
    'block.starhaven.cryo_condenser': 'Cryo Condenser',
    'fabricator.starhaven.desc.cryo_condenser': 'On a frozen world: 2 Conductive Alloy + 80 E/t → Superconductor. Twice as fast beside an Enceladus geyser vent.',
    'screen.starhaven.cryo_condenser.in': 'Conductive alloy ×2',
    'screen.starhaven.cryo_condenser.out': 'Output',
    'screen.starhaven.cryo_condenser.extra': 'Draws %s E/t while working',
    'status.starhaven.cryo_condenser.idle': 'Idle.',
    'status.starhaven.cryo_condenser.working': 'Cooling the alloy to superconduction (%s E/t).',
    'status.starhaven.cryo_condenser.no_power': 'No power (needs %s E/t).',
    'status.starhaven.cryo_condenser.full': 'Output full: take it out.',
    'status.starhaven.cryo_condenser.no_input': 'Needs 2 Conductive Alloy.',
    'status.starhaven.cryo_condenser.wrong_place': 'Too warm here: it needs a frozen world (Europa, Enceladus, Titan, the Moon).',
    'status.starhaven.cryo_condenser.no_sky': 'Cannot work here.',
    'status.starhaven.cryo_condenser.no_network': 'Cannot work here.',
    'item.starhaven.conductive_alloy': 'Conductive Alloy',
    'item.starhaven.photovoltaic_wafer': 'Photovoltaic Wafer',
    'item.starhaven.advanced_polymer': 'Advanced Polymer',
    'item.starhaven.superconductor': 'Superconductor',
    'item.starhaven.energy_cell': 'Energy Cell',
    'fabricator.starhaven.desc.energy_cell': 'A high-density power cell: Battery + 2 Conductive Alloy + Photovoltaic Wafer.',
    'fabricator.starhaven.desc.advanced_solar_panel_wafer': 'Two Advanced Solar Panels from Mercury-made photovoltaic wafers.',
    'fabricator.starhaven.desc.habitat_pressure_plating_polymer': 'Pressure plating from Venus/Titan polymer: 4 plates instead of 2.',
    'fabricator.starhaven.desc.battery_bank_cells': 'A Battery Bank from two Energy Cells.',
}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def machine(name):
    variants = {}
    for lit in (False, True):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v = {'model': f'starhaven:block/{name}' + ('_on' if lit else '')}
            if y:
                v['y'] = y
            variants[f'facing={facing},lit={str(lit).lower()}'] = v
    write(os.path.join(ASSETS, 'blockstates', f'{name}.json'), {'variants': variants})
    for suffix, front in (('', f'{name}_front'), ('_on', f'{name}_front_on')):
        write(os.path.join(ASSETS, 'models', 'block', f'{name}{suffix}.json'), {
            'parent': 'minecraft:block/orientable',
            'textures': {'front': f'starhaven:block/{front}', 'side': f'starhaven:block/{name}_side',
                         'top': f'starhaven:block/{name}_top'}})
    write(os.path.join(ASSETS, 'models', 'item', f'{name}.json'), {'parent': f'starhaven:block/{name}'})
    write(os.path.join(DATA, 'starhaven', 'loot_table', 'blocks', f'{name}.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def item(name):
    write(os.path.join(ASSETS, 'models', 'item', f'{name}.json'),
          {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{name}'}})


def add_tag(path, values):
    with open(path) as f:
        tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def main():
    for m in MACHINES:
        machine(m)
    for i in ITEMS:
        item(i)
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'power_conductors.json'), [f'starhaven:{m}' for m in MACHINES])
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'oxygen_conductors.json'), [f'starhaven:{m}' for m in OXYGEN_CONDUCTORS])
    add_tag(os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), [f'starhaven:{m}' for m in MACHINES])
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path) as f:
        lang = json.load(f)
    lang.update(LANG)
    write(lang_path, lang)
    print(f'{len(MACHINES)} machines, {len(ITEMS)} items, {len(LANG)} text entries')


if __name__ == '__main__':
    main()
