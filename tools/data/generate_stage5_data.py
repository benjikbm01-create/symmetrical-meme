#!/usr/bin/env python3
"""Starhaven Stage 5 data: blockstates, block/item models, loot tables, tags and English text for the Stage 5 blocks
and items. Idempotent: run it after adding entries below. It only ADDS/updates Stage 5 entries; every other key in
en_us.json and every other tag value is kept.

Run: python3 tools/data/generate_stage5_data.py
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.join(os.path.dirname(__file__), '..', '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'starhaven')
DATA = os.path.join(ROOT, 'data')

# Orientable machine blocks with a lit variant (textures <id>_front, _front_on, _side, _top from the Stage 5 art script)
MACHINES = ['vent_generator', 'geothermal_generator', 'wind_turbine', 'geyser_tap',
            'arc_furnace', 'regolith_processor', 'atmospheric_collector', 'cryo_condenser', 'survey_scanner',
            'deep_space_relay', 'interstellar_nav_array']
# Plain full blocks (one texture on every face) and horizontally facing ones (rotated like the player looked)
SIMPLE = ['landing_pad', 'landing_light']
FACING_SIMPLE = ['landing_pad_marking']
# Plain blocks with a _top and a _side texture (cube_bottom_top, the bottom reuses the side)
TOP_SIDE = ['habitat_elevator']
# Plain items with a generated sprite (textures/item/<id>.png)
ITEMS = ['conductive_alloy', 'photovoltaic_wafer', 'advanced_polymer', 'superconductor', 'energy_cell', 'upgrade_ion_drive', 'upgrade_interstellar_drive', 'space_ration']
OXYGEN_CONDUCTORS = ['regolith_processor']

LANG = {
    # ---------------------------------------------------------------- planetary power
    'block.starhaven.vent_generator': 'Hydrothermal Vent Generator',
    'fabricator.starhaven.desc.vent_generator': 'Power from Europa\'s sea-floor vents: in water, within 3 blocks of a hydrothermal vent. 35 E/t per vent (up to 2).',
    'block.starhaven.geothermal_generator': 'Geothermal Generator',
    'fabricator.starhaven.desc.geothermal_generator': 'Power from lava 1–4 blocks below it (Venus\'s fissures and lava plains). 25 E/t per lava block up to 3; ×1.4 on hot worlds.',
    'block.starhaven.wind_turbine': 'Wind Turbine',
    'fabricator.starhaven.desc.wind_turbine': 'Power from wind: open sky and an atmosphere (Earth, Mars, Titan, Venus; Halcyon\'s worlds, best of all Aetheris). Higher above the ground is better; storms help.',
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
    # ---------------------------------------------------------------- ship upgrades: every effect line exists (fixes raw keys)
    'upgrade.starhaven.thermal_shielding.effect': 'Approach Mercury and Venus',
    'upgrade.starhaven.radiation_shielding.effect': 'Enter Jupiter\'s belts; half crew dose',
    'upgrade.starhaven.pressure_hull.effect': 'Land on Venus',
    'upgrade.starhaven.deep_space_drive.effect': 'Jupiter, Saturn; −25% fuel & time between planets',
    'upgrade.starhaven.ion_drive.effect': 'Every journey takes 45% less time',
    'item.starhaven.upgrade_ion_drive': 'Ship Upgrade: Ion Drive',
    # ---------------------------------------------------------------- journeys and seats
    'nav.starhaven.duration_min': '%s min %s s',
    'nav.starhaven.duration_s': '%s s',
    'message.starhaven.no_free_seat': 'No free seat: this ship carries %s.',
    'message.starhaven.boarded_passenger': 'Aboard as a passenger. %s flies; you travel with the ship.',
    'message.starhaven.transit_started': 'Crossing to %s: about %s. You can look around, open the hold and eat; the journey pauses while nobody aboard is online.',
    'message.starhaven.transit_arriving': 'Arriving at %s.',
    'hud.starhaven.transit_eta': '%s · %s left',
    'cockpit.starhaven.pilot_only': 'Only the pilot (the front seat) can launch.',
    'nav.starhaven.distance_time': '%s · journey %s',
    'nav.starhaven.gas_giant_jupiter': 'Gas giant: no surface to land on. Land on its moon Europa instead (the Jupiter system).',
    'nav.starhaven.gas_giant_saturn': 'Gas giant: no surface to land on. Land on its moons Titan or Enceladus instead.',
    'nav.starhaven.no_station_wayfarer': 'No station here yet. A Wayfarer cannot found one: fly a Kestrel with a Station Kit here first.',
    'nav.starhaven.no_station_kit': 'No station here yet: carry a Station Kit to found one (it becomes a place to dock and refuel).',
    'dock.starhaven.ship_nearby': '%s landed %s blocks away, beside this pad, so the port cannot refuel or charge it. Bring it onto the pad, or fly it here yourself (G, then L near the pad).',
    'dock.starhaven.ship_beside': 'Your ship is beside the pad, not on it. Use "Bring it onto the pad" first.',
    'dock.starhaven.taxi': 'Bring it onto the pad',
    'dock.starhaven.taxi_tip': 'The ship\'s autopilot lifts off, lines up over this pad and lands on it. Costs 5 fuel.',
    'dock.starhaven.taxi_tip_fuel': 'The hop costs 5 fuel and the ship has less: refuel it from a canister first.',
    'dock.starhaven.taxi_tip_blocked': 'The pad is not clear for this ship class: something stands in its footprint.',
    'dock.starhaven.taxi_tip_private': 'This pad is not open to you (ask its owner to change its access).',
    'dock.starhaven.taxi_started': '%s is lifting off to land on the pad.',
    'dock.starhaven.taxi_not_landed': 'The ship has to be landed first.',
    'dock.starhaven.taxi_no_fuel': 'The hop costs %s fuel: refuel the ship first.',
    'dock.starhaven.taxi_blocked': 'The pad is not clear for a %s.',
    'dock.starhaven.taxi_private': 'This pad belongs to %s and is not open to you.',
    # ---------------------------------------------------------------- Condor dropship
    'ship.starhaven.condor': 'Condor',
    'ship.starhaven.condor.role': 'Crew dropship',
    'ship.starhaven.condor.desc': 'Carries a pilot and five passengers: built for crews travelling together. 3,200 fuel, 25% thirstier than a Skylark, 18 cargo slots, 3 upgrade slots, air for six. Needs a 7-wide pad.',
    'entity.starhaven.condor': 'Condor Dropship',
    'hint.starhaven.condor_built.title': 'Condor',
    'hint.starhaven.condor_built.text': 'Your crew dropship: the pilot sits up front, five friends in the cabin (right-click it to take a seat). Only the pilot plots journeys and flies; everyone aboard travels together and nobody can fall out mid-flight.',
    # ---------------------------------------------------------------- corrections (text that no longer matched the game)
    'fabricator.starhaven.desc.oxygen_tank': 'Holds 300 O₂ of extra air. Made empty: fill it at a Suit Refill Station or an oxygen store.',
    'fabricator.starhaven.desc.spacesuit_chestplate': 'Pressure torso with a 300 O₂ reserve. Part of the spacesuit.',
    'fabricator.starhaven.desc.suit_thermal_lining': 'No extra oxygen spent heating or cooling the suit: crater cold, Mercury\'s days, frozen moons.',
    'tooltip.starhaven.suit_thermal_lining': 'Keeps you comfortable in heat and cold: no extra oxygen for heating or cooling.',
    'tooltip.starhaven.station_kit': 'Founds an orbital station. Put it in a shuttle\'s cargo hold, open Navigation and choose "New station" in any orbit without one. It unfolds into a deck with a docking port; you build the rest.',
    'status.starhaven.survey_scanner.wrong_place': 'It has to be in orbit: it looks down at the world below.',
    'hint.starhaven.finite_oxygen.text': 'Breathable rooms, ships and vehicles no longer refill your suit for free. Oxygen comes from generators (water + power), is stored in tanks, and reaches you through distributors, refill stations, docks and charging pads. New ships and vehicles start with empty air: fill them before a long trip.',
    'crew.starhaven.welcome': 'Welcome aboard "%s": the crew shares research, survey finds and crew-access landing pads.',
    'crew.starhaven.explain': 'A crew shares research (study once, all know it), orbital survey finds and crew-access landing pads. Leaving keeps what you learned.',
    'ship.starhaven.kestrel.desc': 'Longer range and lighter on fuel: 2,400 fuel, 20% more efficient than the Skylark, 27 cargo slots, 3 upgrade slots. Seats a pilot and one passenger; lands anywhere.',
    'research.starhaven.research_cryogenics.unlocks': 'Unlocks: Advanced Life Support (20-minute suit), Geyser Tap, Cryo Condenser, Ion Drive.',
    'research.starhaven.research_extreme_environments.unlocks': 'Unlocks: Pressure Layer, Pressure Hull, Habitat Insulation, Arc Furnace, Atmospheric Collector, Energy Cell, wafer Solar Panels.',
    'research.starhaven.research_pressure_engineering.unlocks': 'Unlocks: Pressure Ceramic, Habitat Pressure Plating, the Submersible, Geothermal Generator.',
    'research.starhaven.research_oceanography.unlocks': 'Unlocks: Submersible upgrades, Hydrothermal Vent Generator.',
    'research.starhaven.research_atmospheric_chemistry.unlocks': 'Unlocks: Atmospheric Processor (fuel on Mars), Fuel Cell Generator, Jetpack, Wind Turbine.',
    'research.starhaven.research_orbital_construction.unlocks': 'Unlocks: Orbital Station Kit, Telescope, Suit Maneuvering Unit, Orbital Survey Scanner.',
    'research.starhaven.research_life_support.unlocks': 'Unlocks: Greenhouse, Large Room, Hydroponic Tray, Suit Oxygen Reserve, Helmet Lamp, Regolith Processor.',
    'research.starhaven.research_vehicle_logistics.unlocks': 'Unlocks: packing vehicles for transport (Garage Console), Cargo Rack, Scanner Mast, the Condor dropship.',
    'research.starhaven.research_martian_geology.unlocks': 'Unlocks: Advanced Resource Detector, Battery Bank, Thermal Plating, Thermal Shielding.',
    # ---------------------------------------------------------------- capstones: the road to Halcyon
    'block.starhaven.deep_space_relay': 'Deep-Space Relay',
    'fabricator.starhaven.desc.deep_space_relay': 'Capstone: built on a station in Saturn orbit, it spends 10 minutes at 150 E/t aligning a link to Earth across the whole system. Once aligned, the relay is online for good — the first step towards another star.',
    'screen.starhaven.deep_space_relay.in': 'Aligning the high-gain link',
    'screen.starhaven.deep_space_relay.out': '',
    'screen.starhaven.deep_space_relay.extra': 'Alignment: %s%%',
    'status.starhaven.deep_space_relay.idle': 'Idle.',
    'status.starhaven.deep_space_relay.working': 'Aligning with Earth… %s%%',
    'status.starhaven.deep_space_relay.no_power': 'No power (needs 150 E/t). Alignment paused at %s%%.',
    'status.starhaven.deep_space_relay.wrong_place': 'It has to be in Saturn orbit, the edge of the charted system.',
    'status.starhaven.deep_space_relay.online': 'Relay online: an Interstellar Navigation Array can now chart a course to another star.',
    'message.starhaven.relay_online': 'Deep-Space Relay aligned. Earth hears you from the edge of the system — the relay is online for everyone on this server.',
    'advancements.starhaven.deep_space_relay.title': 'Edge of the System',
    'advancements.starhaven.deep_space_relay.description': 'Align a Deep-Space Relay in Saturn orbit.',
    'block.starhaven.interstellar_nav_array': 'Interstellar Navigation Array',
    'fabricator.starhaven.desc.interstellar_nav_array': 'Capstone: on a station in any orbit, once a Deep-Space Relay is online, it charts the 40-light-year course to the star Halcyon — 20 minutes at 200 E/t. Everyone nearby (and their crew) learns the route; visit it later to learn it too.',
    'screen.starhaven.interstellar_nav_array.in': 'Charting the course to Halcyon',
    'screen.starhaven.interstellar_nav_array.out': '',
    'screen.starhaven.interstellar_nav_array.extra': 'Course charted: %s%%',
    'status.starhaven.interstellar_nav_array.idle': 'Idle.',
    'status.starhaven.interstellar_nav_array.working': 'Charting the route to Halcyon… %s%%',
    'status.starhaven.interstellar_nav_array.no_power': 'No power (needs 200 E/t). Charting paused at %s%%.',
    'status.starhaven.interstellar_nav_array.wrong_place': 'It has to be in orbit, away from a planet\'s glare.',
    'status.starhaven.interstellar_nav_array.no_relay': 'Waiting for a Deep-Space Relay: align one in Saturn orbit first.',
    'status.starhaven.interstellar_nav_array.charted': 'Route charted. Stand near the array to learn it; a Wayfarer with an Interstellar Drive can make the jump.',
    'message.starhaven.route_charted': 'You know the route to Halcyon. A Wayfarer with an Interstellar Drive can make the 40-light-year jump from Navigation.',
    'advancements.starhaven.interstellar_route.title': 'A Course Between Stars',
    'advancements.starhaven.interstellar_route.description': 'Learn the route to Halcyon from an Interstellar Navigation Array.',
    'research.starhaven.research_interstellar_route': 'The route to Halcyon',
    'hint.starhaven.interstellar_route.title': 'The jump to Halcyon',
    'hint.starhaven.interstellar_route.text': 'Fit an Interstellar Drive to a Wayfarer (Shipyard Console), fill its tanks, and pick a Halcyon destination in Navigation. The jump takes 20 minutes (16 with an Ion Drive); walk around inside while it flies. Make sure you can make fuel there, or bring enough for the way home.',
    'item.starhaven.upgrade_interstellar_drive': 'Ship Upgrade: Interstellar Drive',
    'tooltip.starhaven.upgrade_interstellar_drive': 'Wayfarer only. A fold-field coil: the only way to reach another star. The jump also costs 60% less fuel.',
    'upgrade.starhaven.interstellar_drive.effect': 'Wayfarer only: makes the jump to Halcyon, at 40% of the fuel',
    'fabricator.starhaven.desc.upgrade_interstellar_drive': 'Wayfarer upgrade: a fold-field coil for the 40-light-year jump to Halcyon. Without it no ship can reach another star; with it the jump costs 60% less fuel.',
    'nav.starhaven.interstellar_vessel': '%s is another star: only a Wayfarer (with an Interstellar Drive) can make the jump.',
    'nav.starhaven.needs_route': 'The course to %s is not charted: learn the route from an Interstellar Navigation Array.',
    # ---------------------------------------------------------------- habitat living
    'block.starhaven.habitat_elevator': 'Elevator Pad',
    'fabricator.starhaven.desc.habitat_elevator': 'Place pads above each other (up to 32 blocks apart, standing room over each). Stand on one: jump to ride up to the next pad, sneak to ride down. No power needed.',
    'tooltip.starhaven.habitat_elevator': 'Jump on it to ride up to the next pad above; sneak to ride down. Pads up to 32 blocks apart, in one column.',
    'message.starhaven.elevator_none_up': 'No Elevator Pad above (within 32 blocks, with room to stand).',
    'message.starhaven.elevator_none_down': 'No Elevator Pad below (within 32 blocks, with room to stand).',
    'hint.starhaven.elevator.title': 'Elevator Pads',
    'hint.starhaven.elevator.text': 'Jump on a pad to go up to the next one in the column, sneak to go down. Put one at each floor of a Vertical Connector or a tall base.',
    'item.starhaven.space_ration': 'Space Ration',
    'fabricator.starhaven.desc.space_ration': 'A sealed meal from your own harvest (grow the crops in Hydroponic Trays). Very filling; stacks of 16, ideal for long journeys.',
    'tooltip.starhaven.space_ration': 'Restores a lot of hunger and keeps you full for a long time. Grow wheat, potatoes and carrots in Hydroponic Trays to make more.',
    'shipyard.starhaven.does_not_fit': 'This ship class cannot use this module.',
    'message.starhaven.pad_busy_beside': '%s is occupied: landed on clear ground beside it.',
    # ---------------------------------------------------------------- landing pads (docking ports)
    'dock.starhaven.access_button': 'Pad: %s',
    'dock.starhaven.access.public': 'public',
    'dock.starhaven.access.crew': 'crew',
    'dock.starhaven.access.private': 'private',
    'dock.starhaven.access_help': 'Who may see this pad in navigation and land on it. Public: everyone. Crew: your crew (PDA → Crew). Private: only you — others never see it. Owner: %s. Click to change (owner only).',
    'dock.starhaven.access_set': 'Landing access: %s.',
    'dock.starhaven.owner_only': 'Only the pad\'s owner (%s) can change it.',
    # ---------------------------------------------------------------- crews
    'crew.starhaven.already_in': 'You are already in a crew: leave it first (PDA → Crew).',
    'crew.starhaven.no_crew': 'You are not in a crew. Create one in the PDA (Crew tab).',
    'crew.starhaven.created': 'Crew "%s" founded. Invite friends from the PDA\'s Crew tab.',
    'crew.starhaven.target_in_crew': '%s is already in a crew.',
    'crew.starhaven.invited_you': '%s invites you to the crew "%s". Open the PDA → Crew to accept.',
    'crew.starhaven.invite_sent': 'Invitation sent to %s.',
    'crew.starhaven.no_invite': 'That invitation is no longer open.',
    'crew.starhaven.joined': '%s joined the crew "%s". Research is now shared.',
    'crew.starhaven.declined': 'Invitation declined.',
    'crew.starhaven.left': 'You left "%s". You keep everything you learned.',
    'crew.starhaven.removed': '%s is no longer in the crew.',
    'crew.starhaven.founder_only': 'Only the crew\'s founder can do that.',
    'crew.starhaven.renamed': 'The crew is now called "%s".',
    'crew.starhaven.research_shared': 'Crew research shared with you: %s.',
    'crew.starhaven.research_from': '%s finished a study for the crew: %s.',
    'crew.starhaven.title': 'Crew',
    'crew.starhaven.name': 'Crew name',
    'crew.starhaven.name_hint': 'Name your crew…',
    'crew.starhaven.rename': 'Rename',
    'crew.starhaven.leave': 'Leave',
    'crew.starhaven.create': 'Found a crew',
    'crew.starhaven.accept': 'Accept',
    'crew.starhaven.decline': 'Decline',
    'crew.starhaven.invite': 'Invite',
    'crew.starhaven.invited': 'Invited',
    'crew.starhaven.members': 'Members (● online)',
    'crew.starhaven.invite_header': 'Online, without a crew',
    'crew.starhaven.nobody_to_invite': 'Nobody online to invite. Players who are already in another crew are not listed.',
    'crew.starhaven.invitations': 'Invitations',
    'crew.starhaven.no_invitations': 'No invitations. Found your own crew above, or ask a friend to invite you from their PDA.',
    'crew.starhaven.invite_row': '%s (from %s)',
    'crew.starhaven.remove_tip': 'Remove from the crew (founder only)',
    'pda.starhaven.crew_button': 'Crew…',
    # ---------------------------------------------------------------- local flight
    'key.starhaven.takeoff': 'Ship: take off (local flight)',
    'key.starhaven.land': 'Ship: land / auto-land on a pad',
    'hud.starhaven.flight_ready': '[%s] take off and fly here',
    'hud.starhaven.flight_on': 'Local flight · mouse steers · W/S thrust · A/D slide · Space up · Shift down',
    'hud.starhaven.flight_descending': 'Descending…',
    'hud.starhaven.flight_stats': '%s m/s · %s m above ground · fuel %s / %s',
    'hud.starhaven.flight_keys': '[%s] land here, or auto-land on a free pad within 48 blocks',
    'message.starhaven.flight_started': 'Engines on: you are flying. Hovering costs fuel too; land with L.',
    'message.starhaven.flight_landed': 'Landed. %2$s fuel left.',
    'message.starhaven.flight_docked': 'Set down on %s. %s fuel left.',
    'message.starhaven.flight_no_fuel': 'Out of fuel: the ship sets down where it is. Bring fuel canisters (pour them in at the cockpit).',
    'message.starhaven.flight_low_fuel': 'Not enough fuel to take off (%s).',
    'message.starhaven.flight_not_here': 'You cannot fly here.',
    'message.starhaven.autoland': 'Auto-landing on %s…',
    'message.starhaven.autoland_blocked': 'Something is in the way: landing straight down instead.',
    'message.starhaven.landing_here': 'Landing straight down.',
    'hint.starhaven.local_flight.title': 'Flying your ship',
    'hint.starhaven.local_flight.text': 'Mouse steers, W/S thrust, A/D slide sideways, Space climbs, Shift descends (you stay aboard while flying). L lands — or auto-lands on a free registered pad within 48 blocks. Flying and hovering burn fuel; out of fuel the ship sets down by itself. Interplanetary trips still go through Navigation.',
    'advancements.starhaven.local_flight.title': 'Hands on the Stick',
    'advancements.starhaven.local_flight.description': 'Take off and fly your ship over a world.',
    # ---------------------------------------------------------------- orbital survey and landing pads
    'block.starhaven.survey_scanner': 'Orbital Survey Scanner',
    'fabricator.starhaven.desc.survey_scanner': 'On an orbital station: maps the world below (Moon, Mars, Europa, Titan, Viridia) — one abandoned site per minute at 60 E/t, as an approximate PDA map marker for you and your crew.',
    'screen.starhaven.survey_scanner.in': 'Scanning the world below',
    'screen.starhaven.survey_scanner.out': '',
    'screen.starhaven.survey_scanner.extra': 'Sites found: %s (the nearest ones first)',
    'status.starhaven.survey_scanner.idle': 'Idle.',
    'status.starhaven.survey_scanner.working': 'Scanning the surface below…',
    'status.starhaven.survey_scanner.no_power': 'No power (needs 60 E/t).',
    'status.starhaven.survey_scanner.nothing_below': 'Nothing to survey below this orbit (Earth is already charted).',
    'status.starhaven.survey_scanner.done': 'Survey complete: the nearest %s sites are on your map.',
    'message.starhaven.survey_find': 'Orbital survey: an abandoned site on %s near %s, %s (±%s blocks). Added to your PDA map.',
    'advancements.starhaven.orbital_survey.title': 'Eyes in the Sky',
    'advancements.starhaven.orbital_survey.description': 'Find a site on the world below with an Orbital Survey Scanner.',
    # ---------------------------------------------------------------- PDA tabs (seven must fit in one row)
    'pda.starhaven.tab.guide': 'Hints',
    'pda.starhaven.tab.handbook': 'Manual',
    'pda.starhaven.tab.database': 'Scans',
    'pda.starhaven.tab.blueprints': 'Recipes',
    # ---------------------------------------------------------------- dynamic hazards
    'message.starhaven.jovian_storm_warning': 'Radiation storm in 60 s: Jupiter\'s magnetosphere is flaring. Get inside a habitat with Radiation Lining, a ship, or under Europa\'s ice.',
    'message.starhaven.jovian_storm_start': 'Radiation storm: outside, your dose builds four times as fast for about 3 minutes.',
    'message.starhaven.jovian_storm_end': 'The radiation storm is over.',
    'hint.starhaven.jovian_storm.title': 'Radiation storms',
    'hint.starhaven.jovian_storm.text': 'Every 40 minutes Jupiter\'s magnetosphere flares for 3 minutes, with a 60 s warning. Shelter: a habitat with Radiation Lining, a sealed ship or vehicle, Europa\'s ocean or ice caves. The suit\'s Radiation Shielding module helps but does not cancel it.',
    'message.starhaven.venus_pressure_depth': 'Crushing pressure: without the Pressure Layer only the high tessera (above y %s) is survivable.',
    'message.starhaven.venus_pressure_deep': 'Even the Pressure Layer is strained this deep: climb above y %s.',
    'message.starhaven.geyser_warning': 'The ice trembles under you: the geyser is about to erupt — step aside!',
    'message.starhaven.geyser_hit': 'The plume throws you up!',
    'hint.starhaven.geyser_danger.title': 'Geysers',
    'hint.starhaven.geyser_danger.text': 'Enceladus\'s vents erupt every 20 s for 3 s. The ground trembles 3 s before: step off the vent. A Geyser Tap built over a vent turns the eruptions into power.',
    'block.starhaven.landing_pad': 'Landing Pad Deck',
    'fabricator.starhaven.desc.landing_pad': 'Deck plates for a landing pad. Lay them in front of a Docking Port (the port registers the pad).',
    'block.starhaven.landing_pad_marking': 'Landing Pad Marking',
    'fabricator.starhaven.desc.landing_pad_marking': 'Deck plates with an approach arrow (points the way you face when placing it).',
    'block.starhaven.landing_light': 'Landing Light',
    'fabricator.starhaven.desc.landing_light': 'An always-on pad light, visible from far away at night.',
    'fabricator.starhaven.desc.upgrade_ion_drive': 'A superconducting ion engine: every journey takes 45% less time.',
    'tooltip.starhaven.upgrade_ion_drive': 'Superconducting ion engine: journeys take 45% less time (it replaces the Deep-Space Drive\'s time saving; keep that for its range and fuel).',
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
    shaped = name in ('battery_bank', 'oxygen_generator', 'fusion_reactor', 'wind_turbine', 'fabricator')  # Stage 7: see
    if not shaped:                                                    # tools/art/shaped_machines.py
        write(os.path.join(ASSETS, 'blockstates', f'{name}.json'), {'variants': variants})
    for suffix, front in (('', f'{name}_front'), ('_on', f'{name}_front_on')):
        write(os.path.join(ASSETS, 'models', 'block', f'{name}{suffix}.json'), {
            'parent': 'minecraft:block/orientable',
            'textures': {'front': f'starhaven:block/{front}', 'side': f'starhaven:block/{name}_side',
                         'top': f'starhaven:block/{name}_top'}})
    if not shaped:
        write(os.path.join(ASSETS, 'models', 'item', f'{name}.json'), {'parent': f'starhaven:block/{name}'})
    write(os.path.join(DATA, 'starhaven', 'loot_table', 'blocks', f'{name}.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def simple(name, facing=False, top_side=False):
    if top_side:
        write(os.path.join(ASSETS, 'models', 'block', f'{name}.json'),
              {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'top': f'starhaven:block/{name}_top',
               'side': f'starhaven:block/{name}_side', 'bottom': f'starhaven:block/{name}_side'}})
    else:
        write(os.path.join(ASSETS, 'models', 'block', f'{name}.json'),
              {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'starhaven:block/{name}'}})
    if facing:
        variants = {}
        for f, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            v = {'model': f'starhaven:block/{name}'}
            if y:
                v['y'] = y
            variants[f'facing={f}'] = v
        write(os.path.join(ASSETS, 'blockstates', f'{name}.json'), {'variants': variants})
    else:
        write(os.path.join(ASSETS, 'blockstates', f'{name}.json'), {'variants': {'': {'model': f'starhaven:block/{name}'}}})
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
    for b in SIMPLE:
        simple(b)
    for b in FACING_SIMPLE:
        simple(b, True)
    for b in TOP_SIDE:
        simple(b, top_side=True)
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'power_conductors.json'), [f'starhaven:{m}' for m in MACHINES])
    # Stage 5 fix: the Stage 3 power blocks were never conductors, so a row of Battery Banks (or a bank beside a fuel
    # cell) did not form one grid; every other power block conducts
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'power_conductors.json'),
            ['starhaven:battery_bank', 'starhaven:fuel_cell_generator', 'starhaven:water_extractor', 'starhaven:atmospheric_processor'])
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'oxygen_conductors.json'), [f'starhaven:{m}' for m in OXYGEN_CONDUCTORS])
    add_tag(os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'),
            [f'starhaven:{m}' for m in MACHINES + SIMPLE + FACING_SIMPLE + TOP_SIDE])
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path) as f:
        lang = json.load(f)
    lang.update(LANG)
    hb = os.path.join(os.path.dirname(__file__), 'handbook_en.json')
    if os.path.exists(hb):
        with open(hb) as f:
            book = json.load(f)
        lang.update(book['text'])
        write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
        print(f"handbook: {len(book['chapters'])} chapters")
    write(lang_path, lang)
    print(f'{len(MACHINES)} machines, {len(ITEMS)} items, {len(LANG)} text entries')


if __name__ == '__main__':
    main()
