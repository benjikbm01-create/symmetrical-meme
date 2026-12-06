#!/usr/bin/env python3
"""Stage 3 data: block loot, site chest loot, tool tags, smelting, advancements and English text.
Run: python3 tools/data/generate_stage3_data.py (merges into en_us.json; existing keys are kept unless listed here)."""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src/main/resources/data')
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def self_drop(block):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{block}'}],
                                                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}


def ore_drop(block, item, lo, hi, extra=None):
    pools = [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:alternatives', 'children': [
        {'type': 'minecraft:item', 'name': f'starhaven:{block}', 'conditions': [SILK]},
        {'type': 'minecraft:item', 'name': f'starhaven:{item}', 'functions': [
            {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
            {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune', 'formula': 'minecraft:ore_drops'},
            {'function': 'minecraft:explosion_decay'}]}]}]}]
    if extra:
        pools.append({'rolls': 1, 'bonus_rolls': 0, 'conditions': [{'condition': 'minecraft:inverted', 'term': SILK},
                                                                     {'condition': 'minecraft:random_chance', 'chance': extra[1]}],
                      'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{extra[0]}'}]})
    return {'type': 'minecraft:block', 'pools': pools}


# ------------------------------------------------------------------ block loot
for b in ['mars_regolith', 'mars_dust', 'mars_rock', 'layered_sediment', 'mars_basalt', 'volcanic_cinder', 'ferric_clay',
          'water_extractor', 'atmospheric_processor', 'fuel_cell_generator', 'vehicle_charging_pad', 'garage_console',
          'survey_beacon', 'lab_bench', 'equipment_rack']:
    write(f'starhaven/loot_table/blocks/{b}.json', self_drop(b))
write('starhaven/loot_table/blocks/polar_ice.json', ore_drop('polar_ice', 'lunar_ice_crystal', 1, 2))
write('starhaven/loot_table/blocks/subsurface_ice.json', ore_drop('subsurface_ice', 'lunar_ice_crystal', 2, 2))
write('starhaven/loot_table/blocks/hematite_ore.json', ore_drop('hematite_ore', 'raw_hematite', 1, 1, ('hematite_concretion', 0.25)))
# battery bank keeps its charge like the battery: reuse the battery's loot style (copy components)
write('starhaven/loot_table/blocks/battery_bank.json', {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
    {'type': 'minecraft:item', 'name': 'starhaven:battery_bank',
     # Stage 6J: the copy was missing since Stage 3, so a broken bank lost its charge (found by the conservation audit)
     'functions': [{'function': 'minecraft:copy_components', 'source': 'block_entity', 'include': ['starhaven:energy']}]}],
    'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


# ------------------------------------------------------------------ site chests
def item(name, w, lo=1, hi=1):
    e = {'type': 'minecraft:item', 'name': name, 'weight': w}
    if hi > 1:
        e['functions'] = [{'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}}]
    return e


def chest(rolls, entries):
    return {'type': 'minecraft:chest', 'pools': [{'rolls': {'type': 'minecraft:uniform', 'min': rolls[0], 'max': rolls[1]}, 'entries': entries}]}


write('starhaven/loot_table/chests/survey_station.json', chest((3, 5), [
    item('starhaven:hematite_concretion', 15, 1, 2), item('starhaven:sample_canister', 10, 1, 3), item('starhaven:circuit_board', 10, 1, 3),
    item('starhaven:titanium_ingot', 10, 2, 4), item('starhaven:salvaged_components', 12, 1, 3), item('minecraft:bread', 6, 2, 4),
    item('starhaven:survey_beacon', 6, 1, 2)]))
write('starhaven/loot_table/chests/mining_rig.json', chest((3, 6), [
    item('starhaven:raw_hematite', 15, 3, 8), item('starhaven:lunar_ice_crystal', 10, 2, 5), item('starhaven:titanium_ingot', 12, 2, 5),
    item('minecraft:diamond', 2), item('starhaven:portable_power_cell', 6), item('starhaven:salvaged_components', 12, 2, 4),
    item('minecraft:piston', 6, 1, 2)]))
write('starhaven/loot_table/chests/cargo_lander.json', chest((4, 7), [
    item('starhaven:fuel_canister', 18, 2, 4), item('starhaven:titanium_ingot', 12, 3, 6), item('starhaven:circuit_board', 10, 2, 4),
    item('starhaven:battery', 4), item('starhaven:oxygen_tank', 5), item('starhaven:salvaged_components', 12, 2, 5),
    item('starhaven:portable_power_cell', 6), item('starhaven:repair_kit', 5)]))
write('starhaven/loot_table/chests/unfinished_habitat.json', chest((3, 5), [
    item('starhaven:structural_panel', 15, 4, 10), item('starhaven:oxygen_tank', 8), item('starhaven:water_canister', 6),
    item('minecraft:wheat_seeds', 8, 3, 8), item('minecraft:potato', 6, 2, 5), item('minecraft:bread', 8, 2, 4),
    item('starhaven:wall_lamp', 6, 1, 3)]))
write('starhaven/loot_table/chests/buried_lab.json', chest((3, 5), [
    item('starhaven:atmospheric_sample', 6), item('starhaven:sample_canister', 10, 2, 4), item('starhaven:circuit_board', 12, 2, 4),
    item('starhaven:photonic_crystal', 4), item('minecraft:gold_ingot', 8, 1, 3), item('starhaven:salvaged_components', 12, 2, 4)]))

# ------------------------------------------------------------------ tags
def merge_tag(rel, values):
    path = os.path.join(DATA, rel)
    cur = {'replace': False, 'values': []}
    if os.path.exists(path):
        cur = json.load(open(path))
    for v in values:
        if v not in cur['values']:
            cur['values'].append(v)
    write(rel, cur)


merge_tag('minecraft/tags/block/mineable/pickaxe.json', [f'starhaven:{b}' for b in [
    'mars_rock', 'layered_sediment', 'mars_basalt', 'polar_ice', 'subsurface_ice', 'hematite_ore', 'water_extractor',
    'atmospheric_processor', 'fuel_cell_generator', 'battery_bank', 'vehicle_charging_pad', 'garage_console', 'survey_beacon',
    'lab_bench', 'equipment_rack']])
merge_tag('minecraft/tags/block/mineable/shovel.json', [f'starhaven:{b}' for b in ['mars_regolith', 'mars_dust', 'volcanic_cinder', 'ferric_clay']])
merge_tag('minecraft/tags/block/needs_stone_tool.json', ['starhaven:hematite_ore', 'starhaven:subsurface_ice'])
merge_tag('starhaven/tags/block/power_conductors.json', ['starhaven:vehicle_charging_pad'])

# ------------------------------------------------------------------ smelting
for kind, time in (('smelting', 200), ('blasting', 100)):
    write(f'starhaven/recipe/iron_ingot_from_hematite_{kind}.json', {'type': f'minecraft:{kind}', 'category': 'misc',
          'ingredient': {'item': 'starhaven:raw_hematite'}, 'result': {'id': 'minecraft:iron_ingot', 'count': 1},
          'experience': 0.7, 'cookingtime': time})
write('starhaven/recipe/ceramic_composite.json', {'type': 'minecraft:smelting', 'category': 'misc',
      'ingredient': {'item': 'starhaven:ferric_clay'}, 'result': {'id': 'starhaven:ceramic_composite', 'count': 1},
      'experience': 0.4, 'cookingtime': 200})
write('starhaven/recipe/glass_from_mars_dust.json', {'type': 'minecraft:smelting', 'category': 'blocks',
      'ingredient': {'item': 'starhaven:mars_dust'}, 'result': {'id': 'minecraft:glass', 'count': 1},
      'experience': 0.1, 'cookingtime': 200})

# ------------------------------------------------------------------ advancements (a gentle path, none required)
ADV = [
    # id, parent, icon, title, description, criterion (None = granted by code)
    ('root', None, 'starhaven:pda', 'Starhaven', 'A lone astronaut, a Fabricator, and the whole sky.',
     {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': 'starhaven:pda'}]}}),
    ('fabricator', 'root', 'starhaven:fabricator', 'Workshop', 'Build a Fabricator.',
     {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': 'starhaven:fabricator'}]}}),
    ('moon', 'fabricator', 'starhaven:lunar_regolith', 'Footprints', 'Land on the Moon.',
     {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': 'starhaven:moon'}}),
    ('station', 'moon', 'starhaven:station_kit', 'A Foothold in Orbit', 'Reach Earth orbit.',
     {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': 'starhaven:earth_orbit'}}),
    ('rover', 'moon', 'starhaven:pathfinder_rover_kit', 'Wheels', 'Drive a Pathfinder Rover.', None),
    ('mars', 'station', 'starhaven:mars_regolith', 'The Red Planet', 'Arrive on Mars.', None),
    ('mars_habitat', 'mars', 'starhaven:habitat_builder', 'Home Under a Butterscotch Sky', 'Breathe inside a habitat on Mars.', None),
    ('water', 'mars_habitat', 'starhaven:water_canister', 'Liquid Assets', 'Extract water from Martian ice.', None),
    ('dust_storm', 'mars', 'starhaven:mars_dust', 'Weathered', 'Sit out a Martian dust storm.', None),
    ('mars_site', 'mars', 'starhaven:survey_records', 'Somebody Was Here', 'Recover data from an abandoned site on Mars.', None),
    ('mars_geologist', 'mars', 'starhaven:hematite_concretion', 'Areologist', 'Scan five kinds of Martian rock and ice.', None),
    ('exosuit', 'mars_site', 'starhaven:strider_exosuit_kit', 'Walking Tall', 'Pilot a Strider Exosuit.', None),
    ('mars_orbit', 'mars', 'starhaven:station_kit', 'Above the Dust', 'Reach Mars orbit.', None),
]
for aid, parent, icon, title, desc, crit in ADV:
    adv = {'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                       'description': {'translate': f'advancements.starhaven.{aid}.description'},
                       'frame': 'goal' if aid in ('mars', 'mars_habitat', 'exosuit') else 'task',
                       'show_toast': True, 'announce_to_chat': False},
           'criteria': {'done': crit or {'trigger': 'minecraft:impossible'}}}
    if parent:
        adv['parent'] = f'starhaven:{parent}'
    else:
        adv['display']['background'] = 'minecraft:textures/gui/advancements/backgrounds/stone.png'
    write(f'starhaven/advancement/{aid}.json', adv)

# ------------------------------------------------------------------ English
T = {}
blocks = {
    'mars_regolith': 'Martian Regolith', 'mars_dust': 'Martian Dust', 'mars_rock': 'Martian Rock', 'layered_sediment': 'Layered Sediment',
    'mars_basalt': 'Martian Basalt', 'volcanic_cinder': 'Volcanic Cinder', 'polar_ice': 'Polar Ice', 'subsurface_ice': 'Subsurface Ice',
    'hematite_ore': 'Hematite Ore', 'ferric_clay': 'Ferric Clay', 'water_extractor': 'Water Extractor',
    'atmospheric_processor': 'Atmospheric Processor', 'fuel_cell_generator': 'Fuel Cell Generator', 'battery_bank': 'Battery Bank',
    'vehicle_charging_pad': 'Vehicle Charging Pad', 'garage_console': 'Garage Console', 'survey_beacon': 'Survey Beacon',
    'lab_bench': 'Lab Bench', 'equipment_rack': 'Equipment Rack', 'shelter_wall': 'Shelter Membrane', 'shelter_core': 'Shelter Core'}
for k, v in blocks.items():
    T[f'block.starhaven.{k}'] = v
items = {
    'raw_hematite': 'Raw Hematite', 'ceramic_composite': 'Ceramic Composite', 'hematite_concretion': 'Hematite Concretion',
    'sample_canister': 'Sample Canister', 'atmospheric_sample': 'Atmospheric Sample', 'survey_records': 'Survey Records',
    'vehicle_bay_schematics': 'Vehicle Bay Schematics', 'exosuit_actuator_data': 'Exosuit Actuator Data', 'water_canister': 'Water Canister',
    'pathfinder_rover_kit': 'Pathfinder Rover Kit', 'strider_exosuit_kit': 'Strider Exosuit Kit', 'packed_rover': 'Packed Pathfinder Rover',
    'packed_exosuit': 'Packed Strider Exosuit', 'rover_battery_cell': 'Rover Battery Cell', 'rover_cargo_rack': 'Cargo Rack',
    'torque_motors': 'Torque Motors', 'rover_floodlights': 'Floodlights', 'scanner_mast': 'Scanner Mast', 'drill_arm': 'Drill Arm',
    'jump_jets': 'Jump Jets', 'storage_pods': 'Storage Pods', 'thermal_plating': 'Thermal Plating', 'exosuit_battery': 'Exosuit Battery',
    'portable_power_cell': 'Portable Power Cell', 'resource_detector': 'Resource Detector',
    'advanced_resource_detector': 'Advanced Resource Detector', 'emergency_shelter_pack': 'Emergency Shelter Pack', 'jetpack': 'Jetpack',
    'lunar_ice_crystal': 'Ice Crystal'}
for k, v in items.items():
    T[f'item.starhaven.{k}'] = v
T['entity.starhaven.rover'] = 'Pathfinder Rover'
T['entity.starhaven.exosuit'] = 'Strider Exosuit'
T['fabricator.starhaven.category.vehicles'] = 'Vehicles'
T['planet.starhaven.mars'] = 'Mars'
T['planet.starhaven.mars.desc'] = ('Red deserts, canyons, volcanoes and polar caps under a dusty sky. Thin CO₂ air you cannot breathe, '
                                    '0.38 g, cold nights and dust storms. Hematite (iron), ferric clay (ceramics) and buried ice '
                                    'everywhere — and the only place an Atmospheric Processor can make fuel.')
T['planet.starhaven.mars_orbit'] = 'Mars Orbit'
T['planet.starhaven.mars_orbit.desc'] = 'Low orbit above Mars: a staging point for the journey home, always in sunlight (weaker than at Earth).'
for b, n in {'mars_plains': 'Rust Plains', 'mars_canyons': 'Canyon Lands', 'mars_highlands': 'Cratered Highlands',
             'mars_polar': 'Polar Ice Cap', 'mars_volcanic': 'Volcanic Province', 'mars_dust_basin': 'Dust Basin', 'mars_orbit': 'Mars Orbit'}.items():
    T[f'biome.starhaven.{b}'] = n
research = {
    'martian_geology': ('Martian Geology', 'Hematite concretions formed in water billions of years ago.',
                        'Unlocks: Advanced Resource Detector, Battery Bank, Thermal Plating.'),
    'water_prospecting': ('Water Prospecting', 'The survey team mapped where the ice lies under the dust.',
                          'Unlocks: Water Extractor.'),
    'atmospheric_chemistry': ('Atmospheric Chemistry', "Mars' carbon dioxide, plus water, makes methane and oxygen.",
                              'Unlocks: Atmospheric Processor (fuel on Mars), Fuel Cell Generator, Jetpack.'),
    'vehicle_logistics': ('Vehicle Logistics', 'How the cargo lander carried its rovers between worlds.',
                          'Unlocks: packing vehicles for transport (Garage Console), Cargo Rack, Scanner Mast.'),
    'exosuit_engineering': ('Exosuit Engineering', 'Actuator data from the mining rig: how to make a walking suit carry you.',
                            'Unlocks: Strider Exosuit, Drill Arm, Jump Jets, Storage Pods, Exosuit Battery.')}
for k, (t, d, u) in research.items():
    T[f'research.starhaven.research_{k}'] = t
    T[f'research.starhaven.research_{k}.desc'] = d
    T[f'research.starhaven.research_{k}.unlocks'] = u
T['nav.starhaven.mars_needs_research'] = 'Plotting a course to Mars needs Deep-Space Navigation research.'
T['nav.starhaven.mars_out_of_range'] = 'Needs %s fuel; this spacecraft holds only %s. Fit a Fuel Pod or use a larger ship.'
T['nav.starhaven.mars_needs_heat_shield'] = "Landing through Mars' atmosphere needs a Heat Shield (Shipyard Console)."
T['nav.starhaven.mars_return'] = 'Coming back from Mars costs %s fuel: bring it, or make it there with an Atmospheric Processor.'
msgs = {
    'storm_warning': 'Dust storm approaching! About %s seconds — get to shelter (a habitat, a vehicle, an emergency shelter).',
    'storm_start': 'The dust storm is here: visibility is low, solar panels are weak and your suit works harder outside.',
    'storm_clearing': 'The dust storm is passing.',
    'power_cell_used': 'Power cell: +%s E (battery %s / %s E).',
    'vehicle_battery_low': 'Vehicle battery low: %s%%. Head for a charging pad.',
    'recover_no_power': 'Recovering needs a tenth of the battery.',
    'recovered': 'Vehicle recovered to open ground.',
    'recover_failed': 'No open ground nearby to move the vehicle to. Dig out some room around it.',
    'vehicle_no_room': 'Not enough room here — the vehicle needs clear space.',
    'vehicle_unpacked': '%s unpacked.',
    'garage_empty': 'No vehicle within %s blocks of this console.',
    'pack_occupied': 'Get out of the vehicle before packing it.',
    'vehicle_packed': 'Packed into a transport crate. Carry it in your spacecraft and right-click the ground to unpack it.',
    'canister_empty': 'The canister is empty. Fill it at a Water Extractor.',
    'detector_tuned': 'Detector tuned to %s.',
    'shelter_no_room': 'Not enough open space here for the shelter (5 × 5, 4 high).',
    'shelter_packed': 'Shelter packed up.',
    'shelter_status': 'Shelter oxygen: %s s. Sneak-right-click to pack it up.',
    'jetpack_full': 'The jetpack tank is full.',
    'jetpack_refuelled': 'Jetpack refuelled: %s s of thrust.',
    'sample_where': 'Fill it outdoors on Mars, in its atmosphere.',
    'sample_taken': 'Atmospheric sample collected. Analyse it at a Research Station.',
    'terminal_survey': '"Survey 14: ice confirmed under the dust everywhere we drilled. Maps attached."',
    'terminal_mining': '"Rig shut down after the suit fell. Actuator logs saved for the next crew."',
    'terminal_cargo': '"Lander down hard. Rovers lost, but the bay plans survived."',
    'terminal_shelter': '"Ran out of panels. Left a shelter pack for whoever comes next."',
    'terminal_lab': '"Atmosphere samples sealed. The processor works — make your own fuel."'}
for k, v in msgs.items():
    T[f'message.starhaven.{k}'] = v
status = {
    'charging_pad.idle': 'Charging pad: park a rover or exosuit on it.', 'charging_pad.charging': 'Charging at up to %s E/t.',
    'charging_pad.full': 'Vehicle fully charged.', 'charging_pad.no_power': 'No power: connect solar panels or a battery.',
    'water_extractor.idle': 'Idle.', 'water_extractor.working': 'Melting ice: %s water stored.',
    'water_extractor.no_ice': 'No ice nearby: place it on or near ice (4 blocks around, 8 down).',
    'water_extractor.no_power': 'No power (needs 20 E/t).', 'water_extractor.full': 'Tank full: %s water. Fill a canister.',
    'atmospheric_processor.idle': 'Add Ice Crystals or a Water Canister.', 'atmospheric_processor.working': 'Making fuel (%s water).',
    'atmospheric_processor.not_on_mars': "Needs Mars' carbon dioxide: works only on Mars.",
    'atmospheric_processor.no_sky': 'The intake needs open sky above it.',
    'atmospheric_processor.no_water': 'Needs water: Ice Crystals, a Water Canister or a touching Water Extractor.',
    'atmospheric_processor.no_power': 'No power (needs 40 E/t).', 'atmospheric_processor.output_full': 'Output full: take the fuel canisters.',
    'fuel_cell_generator.idle': 'Add Fuel Canisters for backup power.', 'fuel_cell_generator.working': 'Generating %s E/t.',
    'fuel_cell_generator.standby': 'Standby: starts when the grid needs power.'}
for k, v in status.items():
    T[f'status.starhaven.{k}'] = v
screens = {
    'water_extractor.in': 'Canister', 'water_extractor.extra': 'Water: %s / 40',
    'atmospheric_processor.in': 'Ice / water', 'atmospheric_processor.out': 'Fuel', 'atmospheric_processor.extra': 'Water: %s / 20',
    'fuel_cell_generator.in': 'Fuel', 'fuel_cell_generator.extra': 'Output: %s E/t'}
for k, v in screens.items():
    T[f'screen.starhaven.{k}'] = v
tips = {
    'rover_upgrade': 'Pathfinder Rover upgrade — install at a Garage Console.',
    'exosuit_upgrade': 'Strider Exosuit upgrade — install at a Garage Console.',
    'power_cell': 'Right-click a rover or exosuit: +%s E (used up).',
    'vehicle_kit': 'Right-click the ground to assemble (arrives half charged).',
    'packed_energy': 'Battery: %s E', 'packed_vehicle': 'Right-click the ground to unpack. Cargo and upgrades are inside.',
    'water': 'Water: %s / %s', 'water_use': 'Right-click a Hydroponic Tray: crops grow twice as fast for a while.',
    'detector_target': 'Tuned to: %s', 'detector': 'Right-click: pulse (%s blocks). Sneak-right-click: tune.',
    'shelter_oxygen': 'Oxygen: %s s', 'shelter': 'Right-click: inflate a shelter around you. Refills in breathable air.',
    'sample_canister': 'Right-click outdoors on Mars to take an atmospheric sample.'}
for k, v in tips.items():
    T[f'tooltip.starhaven.{k}'] = v
upgrades = {
    'rover_battery_cell': '+50% battery (longer expeditions)', 'rover_cargo_rack': '+9 cargo slots',
    'torque_motors': '+30% speed, climbs 1½-block steps', 'rover_floodlights': 'Headlights light the dark for the driver',
    'scanner_mast': 'Pings the nearest ore or ice while you drive', 'drill_arm': 'Mines 5× faster, +3 reach, ore into storage',
    'jump_jets': 'Hold jump in the air to fly up cliffs', 'storage_pods': '+9 storage slots',
    'thermal_plating': 'No extra heating power in the cold', 'exosuit_battery': '+50% battery'}
for k, v in upgrades.items():
    T[f'vehicle_upgrade.starhaven.{k}'] = v
vehicle = {
    'lights': 'Lights', 'lights_on': 'Lights: on', 'lights_off': 'Lights: off', 'recover': 'Recover',
    'recover_help': 'Stuck? Moves the vehicle to the nearest open ground (uses 10% battery).', 'pack': 'Pack',
    'pack_garage': 'Pack for transport at a Garage Console.', 'pack_help': 'Pack into a transport crate (cargo and upgrades stay inside).',
    'pack_research': 'Needs Vehicle Logistics research.', 'battery': 'Battery %s / %s E', 'charging': 'Charging',
    'flat': 'Battery flat — charge on a pad or use a power cell', 'not_charging': 'Not charging', 'air_ok': 'Cab air: on',
    'air_off': 'Cab air: off', 'upgrades': 'Upgrades', 'upgrades_garage': 'Upgrades (garage)', 'cargo': 'Cargo (%s slots)'}
for k, v in vehicle.items():
    T[f'vehicle.starhaven.{k}'] = v
hud = {
    'vehicle_charging': 'Charging · %s%%', 'vehicle_flat': 'Battery flat', 'vehicle_battery': 'Battery %s%%',
    'rover_keys': 'W/S drive · A/D steer · Space brake · E screen · Shift exit',
    'exosuit_keys': 'WASD walk · Space jump · mine as usual · E screen · Shift exit',
    'exosuit_keys_jets': 'WASD walk · hold Space: jets · mine as usual · E screen · Shift exit',
    'storm_warning': 'Dust storm in %s s — find shelter', 'storm_storm': 'Dust storm · %s s left', 'storm_clearing': 'Storm clearing',
    'storm_calm': '', 'detector_none': 'Nothing within %s blocks', 'detector_found': '%s  %s %s m %s', 'jetpack': 'Jetpack %s s',
    'air.vehicle': 'Vehicle cab: air', 'air.shelter': 'Shelter: air', 'air.mars': 'Thin CO₂ — unbreathable'}
for k, v in hud.items():
    T[f'hud.starhaven.{k}'] = v
T['beacon.starhaven.name'] = 'Name'
T['beacon.starhaven.help'] = 'Shows on your compass and PDA map.'
for i, n in enumerate(['Beacon', 'Vehicle', 'Spacecraft', 'Habitat', 'Docking port', 'Explored site']):
    T[f'waypoint.starhaven.{i}'] = n
hints = {
    'mars_prep': ('Preparing for Mars', 'Mars is far: you need Deep-Space Navigation, a ship that can carry the fuel (a Kestrel with nearly full tanks from orbit, or a Wayfarer) and a Heat Shield to land. The way home needs fuel too — bring canisters or research Atmospheric Chemistry and make fuel there.'),
    'mars_arrival': ('Mars', 'Thin, unbreathable air, 0.38 g, cold nights. Dust storms come every so often — when the warning sounds, get inside. Take a Sample Canister outside to start researching how to make fuel here.'),
    'mars_cold': ('Martian cold', 'At night (and always on the polar caps) your suit heats itself and uses oxygen twice as fast. A Thermal Lining suit module stops that. Volcanic ground stays warm.'),
    'dust_storm': ('Dust storm', 'Visibility drops, solar panels lose most of their output and your suit uses more oxygen outside. Wait it out in a habitat, a vehicle or an emergency shelter; batteries and a fuel cell keep the lights on.'),
    'hematite': ('Hematite', 'Iron-rich ore: smelt it to iron. Sometimes you find a concretion — small spheres formed in ancient water. Two of them at the Research Station unlock Martian Geology.'),
    'mars_ice': ('Water on Mars', 'Ice lies under the dust and on the poles. Mine it for Ice Crystals, or build a Water Extractor on top of a deposit for a steady supply.'),
    'detector': ('Resource Detector', 'Right-click to pulse; the nearest deposit shows with an arrow and distance. Sneak-right-click to choose what to look for.'),
    'beacon': ('Survey Beacon', 'Name it and pick a colour. It shows on the compass at the top of the screen and on the PDA map — mark ore, sites and the way home.'),
    'shelter': ('Emergency shelter', '5 minutes of air, protection from storms, cold and radiation. Sneak-right-click the core to pack it up; it refills in breathable air.'),
    'rover_kit': ('Pathfinder Rover', 'Right-click it to get in. W/S drive, A/D steer, Space brakes, Shift gets out, E opens the rover screen. Sneak-right-click from outside for the cargo hold.'),
    'rover': ('Driving', 'The cab is pressurised while the battery has charge. Driving uses power: charge it on a Vehicle Charging Pad connected to solar panels or batteries.'),
    'charging': ('Charging', 'Charging pads draw real power from their grid (up to 60 E/t). No power, no charge.'),
    'garage': ('Garage Console', 'Install or remove upgrades here, and — with Vehicle Logistics research — pack a vehicle into a crate to carry it to another world.'),
    'vehicle_transport': ('Vehicle crates', 'A packed vehicle is the vehicle itself: put the crate in your spacecraft hold, fly, and right-click the ground to unpack it.'),
    'exosuit': ('Strider Exosuit', 'Walk with WASD where you look, jump with Space, mine as usual (much faster, with longer reach). Sealed against vacuum, cold, radiation and dust. E opens its storage.')}
for k, (t, x) in hints.items():
    T[f'hint.starhaven.{k}.title'] = t
    T[f'hint.starhaven.{k}.text'] = x
disc = {
    'mars_regolith': ('Martian Regolith', 'Rusty dust and rock: iron oxide gives Mars its colour.'),
    'layered_sediment': ('Layered Sediment', 'Bands laid down by ancient water and wind, exposed in canyon walls.'),
    'volcanic_rock': ('Volcanic Rock', 'Basalt and cinder from Mars\' great volcanoes. The ground stays warm here.'),
    'hematite': ('Hematite', 'Iron ore. Its concretions formed in water — research them.'),
    'mars_ice': ('Martian Ice', 'Water ice under the dust and on the poles: water, oxygen and fuel.'),
    'ferric_clay': ('Ferric Clay', 'Fine iron-rich clay from old lakebeds. Fire it into Ceramic Composite.')}
for k, (t, x) in disc.items():
    T[f'discovery.starhaven.{k}'] = t
    T[f'discovery.starhaven.{k}.text'] = x
for aid, parent, icon, title, desc, crit in ADV:
    T[f'advancements.starhaven.{aid}.title'] = title
    T[f'advancements.starhaven.{aid}.description'] = desc
subs = {'rover.motor': 'Rover motor', 'rover.start': 'Rover starts', 'rover.charge': 'Vehicle charging',
        'exosuit.step': 'Exosuit footstep', 'exosuit.servo': 'Exosuit servos', 'exosuit.jets': 'Jump jets',
        'exosuit.drill': 'Drill', 'storm.wind': 'Dust storm wind', 'storm.warning': 'Storm warning',
        'detector.ping': 'Detector ping', 'shelter.deploy': 'Shelter inflates', 'machine.extractor': 'Water extractor',
        'beacon.place': 'Beacon placed'}
for k, v in subs.items():
    T[f'subtitles.starhaven.{k}'] = v

lang = json.load(open(LANG))
lang.update(T)
with open(LANG, 'w') as f:
    json.dump(dict(sorted(lang.items())), f, indent=2, ensure_ascii=False)
    f.write('\n')
print(f'Stage 3 data written; {len(T)} lang keys')
