#!/usr/bin/env python3
"""Stage 4 data: tool tags, smelting, advancements and all English text (finite oxygen, destinations, research,
upgrades, machines, hints). Merges into the existing files; safe to re-run.

Run: python3 tools/data/generate_stage4_data.py   (after tools/data/generate_stage4_worlds.py)"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import collections
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
DATA = os.path.join(ROOT, 'src/main/resources/data')
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')
SUBTITLES = os.path.join(ROOT, 'docs/audio/stage4_subtitles.json')


def write(rel, obj):
    path = os.path.join(DATA, rel)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def merge_tag(rel, values):
    path = os.path.join(DATA, rel)
    data = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path) as f:
            data = json.load(f)
    for v in values:
        if v not in data['values']:
            data['values'].append(v)
    write(rel, data)


S = 'starhaven:'
PICKAXE = ['mercury_rock', 'mercury_hollows', 'impact_glass', 'venus_basalt', 'sulfur_crust', 'venus_tessera', 'asteroid_rock',
           'metallic_asteroid', 'iridium_ore', 'asteroid_ice', 'europa_ice', 'europa_chaos_ice', 'vent_rock', 'hydrothermal_vent',
           'vent_sulfide_ore', 'ring_ice', 'titan_bedrock_ice', 'enceladus_ice', 'tiger_stripe_ice', 'geyser_vent',
           'asteroid_drill', 'methane_harvester']
SHOVEL = ['mercury_regolith', 'venus_regolith', 'europa_frost', 'europa_silt', 'tholin_sand', 'titan_pebbles', 'enceladus_snow']

merge_tag('minecraft/tags/block/mineable/pickaxe.json', [S + b for b in PICKAXE])
merge_tag('minecraft/tags/block/mineable/shovel.json', [S + b for b in SHOVEL])
merge_tag('minecraft/tags/block/needs_iron_tool.json', [S + 'iridium_ore'])
merge_tag('minecraft/tags/block/needs_stone_tool.json', [S + b for b in ['vent_sulfide_ore', 'metallic_asteroid']])
merge_tag('starhaven/tags/block/power_conductors.json', [S + 'asteroid_drill', S + 'methane_harvester'])

for kind, time in (('smelting', 200), ('blasting', 100)):
    write(f'starhaven/recipe/iridium_ingot_from_{kind}.json', {'type': f'minecraft:{kind}', 'category': 'misc',
          'ingredient': {'item': 'starhaven:raw_iridium'}, 'result': {'id': 'starhaven:iridium_ingot', 'count': 1},
          'experience': 1.0, 'cookingtime': time})
write('starhaven/recipe/glass_from_tholin_sand.json', {'type': 'minecraft:smelting', 'category': 'blocks',
      'ingredient': {'item': 'starhaven:tholin_sand'}, 'result': {'id': 'minecraft:glass', 'count': 1}, 'experience': 0.1,
      'cookingtime': 200})

# ------------------------------------------------------------------ advancements
ADV = [
    ('finite_oxygen', 'moon', 'starhaven:oxygen_refill_station', 'Every Breath Counts', 'Refill your suit at a Suit Refill Station.'),
    ('mercury', 'mars', 'starhaven:mercury_hollows', 'Closest to the Fire', 'Land on Mercury.'),
    ('venus', 'mercury', 'starhaven:sulfur_crust', 'Under the Amber Sky', 'Land on Venus.'),
    ('asteroid_belt', 'mars', 'starhaven:iridium_ore', 'Rock Hopper', 'Moor among the asteroids.'),
    ('jupiter', 'asteroid_belt', 'starhaven:magnetosphere_data', 'King of Planets', 'Reach Jupiter orbit.'),
    ('europa', 'jupiter', 'starhaven:europa_ice', 'The Ice Shell', 'Land on Europa.'),
    ('europa_ocean', 'europa', 'starhaven:hydrothermal_vent', 'Beneath the Ice', 'Reach Europa\'s ocean floor.'),
    ('saturn', 'asteroid_belt', 'starhaven:ring_ice', 'Lord of the Rings', 'Reach Saturn orbit.'),
    ('titan', 'saturn', 'starhaven:tholin_sand', 'Amber Haze', 'Land on Titan.'),
    ('enceladus', 'saturn', 'starhaven:geyser_vent', 'Plumes', 'Land on Enceladus.'),
    ('stage4_site', 'mercury', 'starhaven:thermal_survey_data', 'Long Gone, Not Forgotten', 'Recover data from an abandoned site beyond Mars\' orbit or inside Venus\'.'),
]
for aid, parent, icon, title, desc in ADV:
    write(f'starhaven/advancement/{aid}.json', {
        'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                    'description': {'translate': f'advancements.starhaven.{aid}.description'},
                    'frame': 'goal' if aid in ('jupiter', 'europa_ocean', 'saturn', 'venus') else 'task',
                    'show_toast': True, 'announce_to_chat': False},
        'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': f'starhaven:{parent}'})

# ------------------------------------------------------------------ English text
T = {}
for aid, _p, _i, title, desc in ADV:
    T[f'advancements.starhaven.{aid}.title'] = title
    T[f'advancements.starhaven.{aid}.description'] = desc

BLOCKS = {
    'mercury_regolith': 'Mercurian Regolith', 'mercury_rock': 'Mercurian Rock', 'mercury_hollows': 'Hollows Crust',
    'impact_glass': 'Impact Glass', 'venus_regolith': 'Venusian Regolith', 'venus_basalt': 'Venusian Basalt',
    'sulfur_crust': 'Sulfur Crust', 'venus_tessera': 'Tessera Rock', 'asteroid_rock': 'Carbonaceous Rock',
    'metallic_asteroid': 'Nickel-Iron', 'iridium_ore': 'Iridium Ore', 'asteroid_ice': 'Asteroid Ice',
    'europa_ice': 'Europan Ice', 'europa_chaos_ice': 'Chaos Ice', 'europa_frost': 'Europan Frost', 'europa_silt': 'Ocean Silt',
    'vent_rock': 'Vent Rock', 'hydrothermal_vent': 'Hydrothermal Vent', 'vent_sulfide_ore': 'Vent Sulfide Ore',
    'ring_ice': 'Ring Ice', 'tholin_sand': 'Tholin Sand', 'titan_bedrock_ice': 'Titan Bedrock Ice', 'titan_pebbles': 'Ice Pebbles',
    'liquid_methane': 'Liquid Methane', 'enceladus_snow': 'Enceladus Snow', 'enceladus_ice': 'Enceladus Ice',
    'tiger_stripe_ice': 'Tiger-Stripe Ice', 'geyser_vent': 'Geyser Vent', 'asteroid_drill': 'Asteroid Drill',
    'methane_harvester': 'Methane Harvester',
}
for b, n in BLOCKS.items():
    T[f'block.starhaven.{b}'] = n
ITEMS = {
    'raw_iridium': 'Raw Iridium', 'iridium_ingot': 'Iridium Ingot', 'sulfur': 'Sulfur', 'pressure_ceramic': 'Pressure Ceramic',
    'vent_minerals': 'Vent Minerals', 'thermal_survey_data': 'Thermal Survey Data', 'probe_telemetry': 'Probe Telemetry',
    'mining_survey_log': 'Mining Survey Log', 'magnetosphere_data': 'Magnetosphere Data', 'ocean_samples': 'Ocean Samples',
    'ring_particle_data': 'Ring Particle Data', 'hydrocarbon_samples': 'Hydrocarbon Samples', 'plume_crystal': 'Plume Crystal',
    'suit_pressure_layer': 'Suit Module: Pressure Layer', 'habitat_insulation': 'Habitat Insulation Panel',
    'habitat_radiation_lining': 'Habitat Radiation Lining', 'habitat_pressure_plating': 'Habitat Pressure Plating',
    'upgrade_thermal_shielding': 'Ship Upgrade: Thermal Shielding', 'upgrade_radiation_shielding': 'Ship Upgrade: Radiation Shielding',
    'upgrade_pressure_hull': 'Ship Upgrade: Pressure Hull', 'upgrade_deep_space_drive': 'Ship Upgrade: Deep-Space Drive',
}
for i, n in ITEMS.items():
    T[f'item.starhaven.{i}'] = n

TOOLTIPS = {
    'raw_iridium': 'From metallic asteroids. Smelt into Iridium Ingots. Two samples start Deep-Space Propulsion research.',
    'iridium_ingot': 'The hardest metal you can get: drives, pressure hulls, energy cells.',
    'sulfur': 'Venus\' yellow crust. Used in Pressure Ceramic.',
    'pressure_ceramic': 'Takes crushing pressure: Venus surface, the deep ocean.',
    'vent_minerals': 'Metal sulfides from Europa\'s hydrothermal vents.',
    'thermal_survey_data': 'From a survey bunker on Mercury. Research: Extreme Environments.',
    'probe_telemetry': 'From a lander wrecked on Venus. Research: Pressure Engineering.',
    'mining_survey_log': 'From a prospector\'s camp in the asteroid belt. Research: Asteroid Mining.',
    'magnetosphere_data': 'From a derelict station in Jupiter orbit. Research: Jovian Magnetosphere.',
    'ocean_samples': 'From a flooded lab on Europa\'s sea floor. Research: Oceanography.',
    'ring_particle_data': 'From a survey buoy in Saturn\'s rings. Research: Ring Dynamics.',
    'hydrocarbon_samples': 'From a methane rig on Titan. Research: Hydrocarbon Chemistry.',
    'plume_crystal': 'Frozen spray from an Enceladus geyser. Research: Cryogenics.',
    'suit_pressure_layer': 'Ceramic plates against crushing pressure and acid: Venus\' surface, Europa\'s deep ocean.',
    'upgrade_thermal_shielding': 'Reflective tiles: needed to approach Mercury and Venus.',
    # radiation removed (DECISIONS 111): the retired gear keeps its name and says it is retired
    'upgrade_radiation_shielding': 'Retired: radiation no longer exists in Starhaven, so this is not needed.',
    'suit_radiation_shielding': 'Retired: radiation no longer exists in Starhaven, so this is not needed.',
    'radiation_retired': 'Retired: radiation no longer exists in Starhaven, so this is not needed.',
    'radiation_retired_use': 'Use it (right-click) to salvage it into the materials it was made of.',
    'upgrade_pressure_hull': 'Reinforced hull: needed to land on Venus.',
    'upgrade_deep_space_drive': 'Long-range engine: needed for Jupiter and Saturn; a quarter less fuel between planets.',
}
for i, t in TOOLTIPS.items():
    T[f'tooltip.starhaven.{i}'] = t
T['tooltip.starhaven.plating.insulation'] = 'On Mercury, Venus, Europa, Titan and Enceladus an uninsulated habitat uses twice the air.'
T['tooltip.starhaven.plating.pressure'] = 'On Venus and under Europa\'s ocean, keeps a module from being crushed.'
T['tooltip.starhaven.plating.use'] = 'Right-click a module\'s hull to fit it to the whole module (one per module).'
T['message.starhaven.plating_no_module'] = 'Right-click the hull of a habitat module.'
T['message.starhaven.plating_already'] = 'This %s already has it.'
T['message.starhaven.plating_fitted'] = '%s fitted to the %s.'
# radiation removed (DECISIONS 110-114): what a player sees when old radiation gear is converted or salvaged
T['message.starhaven.radiation_retired_salvaged'] = '%s is no longer needed (radiation was removed): salvaged into its materials.'
T['message.starhaven.radiation_module_removed'] = ('Radiation was removed: your suit\'s Radiation Shielding module came out and its '
                                                   'materials are back in your bag. The module slot is free.')
T['message.starhaven.radiation_ward_converted'] = ('Radiation was removed: %s Radiation Ward item(s) converted (bottles to Awkward '
                                                   'Potions with their Vitalis Root back, arrows to plain arrows).')
T['message.starhaven.radiation_removed'] = ('Radiation has been removed from Starhaven: no dose, no sickness, and no shielding '
                                            'needed anywhere. Old radiation gear can be used to salvage it.')
T['message.starhaven.module_retired'] = ('Radiation Shielding is no longer needed (radiation was removed): use the module to '
                                         'salvage it instead.')
T['message.starhaven.habitat_crushed'] = 'A habitat module is being crushed! Fit Habitat Pressure Plating, then repair it with the Habitat Builder.'
T['message.starhaven.venus_pressure'] = 'Crushing pressure! You need the Pressure Layer suit module on Venus.'
T['message.starhaven.ocean_pressure'] = 'The deep ocean is crushing your suit: fit the Pressure Layer module or go up.'

# fabricator descriptions (shown in the blueprint list)
FAB = {
    'upgrade_thermal_shielding': 'Reflective ceramic tiles: approach Mercury and Venus.',
    'upgrade_pressure_hull': 'Land on Venus. Needs Extreme Environments research.',
    'upgrade_deep_space_drive': 'Reach Jupiter and Saturn; −25% fuel between planets.',
    'suit_pressure_layer': 'Suit module: crushing pressure and acid (Venus, the deep ocean).',
    'pressure_ceramic': 'Pressure-proof ceramic for plating and hulls.',
    'habitat_insulation': 'Insulates one habitat module (hot and frozen worlds).',
    'habitat_pressure_plating': 'Pressure-proofs one habitat module (Venus, underwater).',
    'asteroid_drill': 'Drills raw iridium (or iron) from metallic asteroids. 30 E/t.',
    'methane_harvester': 'Turns Titan\'s methane lakes, or Neridia\'s methane seeps, into Fuel Canisters. 15 E/t.',
    'large_oxygen_storage_tank_iridium': 'Two Large Oxygen Storage Tanks, iridium-wound.',
    'energy_cell_jovian': 'Two Energy Cells wound with iridium, the way Jupiter\'s magnetosphere drives its currents: Iridium Ingot + 2 Sulfur + Battery.',
}
for r, d in FAB.items():
    T[f'fabricator.starhaven.desc.{r}'] = d
T['fabricator.starhaven.desc.suit_life_support'] = 'Advanced suit: 20 minutes of oxygen. Needs Cryogenics research (Enceladus).'

# research
RESEARCH = {
    'extreme_environments': ('Extreme Environments', 'How equipment survived the heat of Mercury\'s day.',
                             'Unlocks: Pressure Layer suit module, Pressure Hull, Habitat Insulation.'),
    'pressure_engineering': ('Pressure Engineering', 'What the Venus lander learned before the pressure won.',
                             'Unlocks: Pressure Ceramic, Habitat Pressure Plating, the Submersible.'),
    'asteroid_mining': ('Asteroid Mining', 'The prospector\'s notes on drilling metal asteroids.', 'Unlocks: Asteroid Drill.'),
    'deep_space_propulsion': ('Deep-Space Propulsion', 'Iridium makes engines that last the long crossings.',
                              'Unlocks: Deep-Space Drive.'),
    'jovian_radiation': ('Jovian Magnetosphere', 'Years of magnetometer readings from Jupiter orbit.',
                         'Unlocks: Jovian Energy Cells (two Energy Cells from an iridium winding, Jupiter\'s sulfur and a Battery).'),
    'oceanography': ('Oceanography', 'Samples from the vents of an alien ocean.', 'Unlocks: Submersible upgrades.'),
    'ring_dynamics': ('Ring Dynamics', 'How Saturn\'s rings sort their ice.', 'Unlocks: iridium-wound Large Oxygen Storage Tanks.'),
    'hydrocarbon_chemistry': ('Hydrocarbon Chemistry', 'Titan\'s methane, measured and pumped.', 'Unlocks: Methane Harvester.'),
    'cryogenics': ('Cryogenics', 'Ice that left the moon at hundreds of metres a second.', 'Unlocks: Advanced Life Support (20-minute suit).'),
}
for rid, (title, desc, unlocks) in RESEARCH.items():
    T[f'research.starhaven.research_{rid}'] = title
    T[f'research.starhaven.research_{rid}.desc'] = desc
    T[f'research.starhaven.research_{rid}.unlocks'] = unlocks

# places
PLANETS = {
    'mercury': ('Mercury', 'Crater on crater under a Sun three times wider than Earth\'s. Scorching by day, frozen in the shadowed valleys where ice survives. Long cliffs where the shrinking planet cracked. Solar panels work wonders here.'),
    'venus': ('Venus', 'A volcanic world under an amber overcast: crushing, scorching, acidic air. Glowing fissures, sulfur crusts, folded highlands. Bring a pressure hull, the Pressure Layer and insulated, pressure-plated habitats.'),
    'asteroid_belt': ('Asteroid Belt', 'Rock, nickel-iron and ice drifting in near-zero gravity. Ships moor beside the asteroids. Iridium for the long journeys lies in the metal ones.'),
    'jupiter_orbit': ('Jupiter Orbit', 'No surface, only stations above the cloud bands of the giant. The staging point for Europa.'),
    'europa': ('Europa', 'An ice shell over a dark ocean, Jupiter filling the sky. Cracks and ice caves lead down to the water; vents glow on the sea floor.'),
    'saturn_orbit': ('Saturn Orbit', 'The rings spread out below. The staging point of the outer system: Titan and Enceladus are short hops from here.'),
    'titan': ('Titan', 'Amber haze over dark dunes and lakes of liquid methane. Thick, cold, unbreathable air. A Methane Harvester turns the lakes into fuel.'),
    'enceladus': ('Enceladus', 'Blinding white ice, almost no gravity, and geysers erupting from the blue tiger-stripe fissures.'),
}
for pid, (name, desc) in PLANETS.items():
    T[f'planet.starhaven.{pid}'] = name
    T[f'planet.starhaven.{pid}.desc'] = desc

# navigation
T['nav.starhaven.view_solar'] = 'Solar system'
T['nav.starhaven.view_inner'] = 'Earth · Mars'
T['nav.starhaven.legend_open'] = 'route open'
T['nav.starhaven.legend_needs'] = 'needs…'
T['nav.starhaven.legend_visited'] = 'visited'
T['nav.starhaven.needs_research'] = 'Plotting a course to %s needs Deep-Space Navigation research.'
T['nav.starhaven.needs_upgrade'] = '%s needs the ship upgrade: %s (Shipyard Console).'
T['nav.starhaven.needs_heat_shield'] = 'Landing through %s\'s atmosphere needs a Heat Shield (Shipyard Console).'
T['nav.starhaven.out_of_range'] = 'Needs %s fuel; this spacecraft holds only %s. Stage through an orbit, fit a Fuel Pod or the Deep-Space Drive.'
T['nav.starhaven.return_cost'] = 'The way home from %2$s costs %1$s fuel: bring it, or make it out there.'

# machines
for key, statuses in {
    'asteroid_drill': {'idle': 'Idle.', 'working': 'Drilling: %s iridium ore in reach.', 'no_ore': 'No metal here: place it on a metallic asteroid (4 around, 6 down).',
                       'no_power': 'No power (needs 30 E/t).', 'full': 'Output full: take the ore out.'},
    'methane_harvester': {'idle': 'Idle.', 'working': 'Pumping methane: %s canisters ready.', 'no_methane': 'No liquid methane or methane seep within 3 blocks: build it on a Titan lake shore or beside a Neridia seep.',
                          'no_power': 'No power (needs 15 E/t).', 'full': 'Output full: take the canisters out.'},
}.items():
    for st, text in statuses.items():
        T[f'status.starhaven.{key}.{st}'] = text
T['screen.starhaven.asteroid_drill.extra'] = 'Iridium ore in reach: %s'
T['screen.starhaven.methane_harvester.extra'] = 'Fuel Canisters ready: %s'

# terminals
TERM = {'helios': 'The survey bunker\'s console still holds its thermal surveys.',
        'venera': 'The lander\'s recorder survived. Its telemetry stops mid-sentence.',
        'prospector': 'The prospector\'s mining logs, every seam charted.',
        'magnetosphere': 'Years of magnetometer data, still stored.',
        'abyssal': 'Sealed sample tubes, still cold.',
        'ring_buoy': 'The buoy\'s particle counts, ring by ring.',
        'methane_rig': 'The rig\'s hydrocarbon assays.',
        'plume': 'A sample case of frozen plume crystals.'}
for k, t in TERM.items():
    T[f'message.starhaven.terminal_{k}'] = t

# hints
HINTS = {
    'heat': ('Heat', 'Your suit\'s coolers are working hard: oxygen use doubles without the Thermal Lining module.'),
    'venus_surface': ('Venus', 'The air would crush an ordinary suit and its acid eats armour. Fit the Pressure Layer module before you step out.'),
    'ocean_pressure': ('The deep', 'Below 20 blocks of Europa\'s ocean the pressure needs the Pressure Layer suit module — or a Submersible.'),
}
ARRIVE = {
    'mercury': 'Mercury: the Sun is enormous and the ground scorching. Thermal Lining halves your oxygen use; solar panels give four times Earth\'s power. Ice hides in the deep shadowed valleys. Find the old Helios survey bunker for its data.',
    'venus': 'Venus: never step out without the Pressure Layer module. Lava fills the fissures. Habitats need Pressure Plating and Insulation. A wrecked lander lies somewhere near.',
    'asteroid_belt': 'The asteroid belt: almost no gravity — jumps carry far. Metal asteroids hold iridium; an Asteroid Drill brings it up. A prospector\'s camp is anchored nearby.',
    'jupiter_orbit': 'Jupiter orbit: no surface, only the giant and its moons. Found a station here: it is the staging point for Europa. A derelict station drifts somewhere out there.',
    'europa': 'Europa: the ocean is under the ice. Cracks and ice caves lead down; the deep needs the Pressure Layer. A flooded lab sits on the sea floor beside the vents.',
    'saturn_orbit': 'Saturn orbit: the staging point for Titan and Enceladus (short hops from here). A survey buoy floats among ring ice.',
    'titan': 'Titan: thick, cold haze. The lakes are liquid methane: a Methane Harvester on the shore makes rocket fuel. A methane rig stands by a lake.',
    'enceladus': 'Enceladus: almost no gravity. The blue tiger stripes erupt every few seconds. A plume observatory stands at a fissure.',
}
for pid, text in ARRIVE.items():
    T[f'hint.starhaven.arrive_{pid}.title'] = PLANETS[pid][0]
    T[f'hint.starhaven.arrive_{pid}.text'] = text
for h, (title, text) in HINTS.items():
    T[f'hint.starhaven.{h}.title'] = title
    T[f'hint.starhaven.{h}.text'] = text

# HUD air labels for the new worlds (vacuum label is reused; thick atmospheres get their own)
T['hud.starhaven.air.venus'] = 'Crushing CO₂ — unbreathable'
T['hud.starhaven.air.titan'] = 'Cold nitrogen haze — unbreathable'

# the Selkie Submersible
T['entity.starhaven.selkie_submersible'] = 'Selkie Submersible'
T['item.starhaven.selkie_submersible_kit'] = 'Selkie Submersible Kit'
T['item.starhaven.packed_submersible'] = 'Packed Selkie Submersible'
SUB = {
    'sub_battery_cell': ('Sub Battery Cell', '+50% battery'),
    'sub_oxygen_tank': ('Sub Oxygen Tank', '+50% cabin air'),
    'sub_pressure_hull': ('Sub Pressure Hull', 'Dives to any depth'),
    'sub_cargo_pod': ('Sub Cargo Pod', '+9 cargo slots'),
    'sub_floodlights': ('Sub Floodlights', 'Clear sight in the dark ocean'),
    'sub_sonar': ('Sub Sonar', 'Pings vents, sites and ore'),
    'sub_efficient_thrusters': ('Efficient Thrusters', 'A third less power, a little faster'),
}
for sid, (name, effect) in SUB.items():
    T[f'item.starhaven.{sid}'] = name
    T[f'vehicle_upgrade.starhaven.{sid}'] = effect
    T[f'fabricator.starhaven.desc.{sid}'] = 'Submersible upgrade: ' + effect.lower() + '.'
T['fabricator.starhaven.desc.selkie_submersible_kit'] = 'A one-person submersible for Europa\'s ocean. Place it in water.'
T['tooltip.starhaven.submersible_upgrade'] = 'Fit at a Garage Console to a Selkie Submersible.'
T['hud.starhaven.submersible_keys'] = 'W/S where you look · A/D slide · Space up · E screen · Shift leave'
T['message.starhaven.sub_depth_limit'] = 'Hull at its rated depth: fit the Sub Pressure Hull to go deeper.'
T['message.starhaven.sonar_nothing'] = 'Sonar: nothing within 48 m.'
T['message.starhaven.sonar_vent'] = 'Sonar: hydrothermal vent %s m (%s)'
T['message.starhaven.sonar_terminal'] = 'Sonar: an abandoned site %s m (%s)'
T['message.starhaven.sonar_ore'] = 'Sonar: sulfide ore %s m (%s)'
HINTS['submersible_kit'] = ('Selkie Submersible', 'Put it in water deep enough to float. Right-click to climb in.')
HINTS['submersible'] = ('Diving', 'W/S go where you look (up and down too), A/D slide sideways, Space rises. E: the sub\'s screen (lights, battery, air, cargo). Sneak to climb out. The plain hull stops 30 blocks below Europa\'s ocean surface.')
HINTS['submersible_out_of_water'] = ('Out of water', 'The Selkie only moves in water. Pack it at a Garage Console to move it over land.')
for h, (title, text) in list(HINTS.items())[-3:]:
    T[f'hint.starhaven.{h}.title'] = title
    T[f'hint.starhaven.{h}.text'] = text

# subtitles from the audio script
if os.path.exists(SUBTITLES):
    with open(SUBTITLES) as f:
        T.update(json.load(f))

with open(LANG) as f:
    lang = json.load(f, object_pairs_hook=collections.OrderedDict)
lang.update(T)
lang = collections.OrderedDict(sorted(lang.items()))
with open(LANG, 'w') as f:
    json.dump(lang, f, ensure_ascii=False, indent=2)
    f.write('\n')
print(f'Stage 4 data written ({len(T)} text entries)')
