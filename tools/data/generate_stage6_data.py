#!/usr/bin/env python3
"""Starhaven Stage 6 data (workstream O-sys, the Odyssey's systems): blockstates, block/item models, loot tables,
tags, advancements, the PDA handbook's Odyssey section and all English text for the Odyssey's functional blocks,
items, screens, hints and messages.

Idempotent: it only ADDS/updates its own entries. Every other key in en_us.json keeps its value and its position
(new keys are appended in this file's order); every other tag value is kept; handbook chapters are appended once to
tools/data/handbook_en.json (the handbook's source, also used by generate_stage5_data.py) and to the built
assets/starhaven/handbook.json.

Run: python3 tools/data/generate_stage6_data.py
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import extra_states  # noqa: E402  (Stage 7J: block-state properties added later, e.g. the reactor's lit)

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.join(HERE, '..', '..', 'src', 'main', 'resources')
ASSETS = os.path.join(ROOT, 'assets', 'starhaven')
DATA = os.path.join(ROOT, 'data')

# Orientable machines with a lit variant (<id>_front, _front_on, _side, _top from generate_textures_stage6.py)
MACHINES = ['flagship_yard', 'ship_power_tap', 'ship_oxygen_tap']
# Only the yard is crafted and dropped; the ship's system blocks are placed by the ship and never drop
DROPS = ['flagship_yard']
# Full-cube facing blocks (orientable: front, side, top)
FACING_CUBES = ['odyssey_reactor', 'life_support_core']
# Shaped facing blocks: (id, element from, element to, textures per face)
SHAPED = [
    ('nav_table', [0, 0, 0], [16, 13, 16], {'up': 'nav_table_top', 'side': 'nav_table_side', 'front': 'nav_table_side'}),
    ('comms_console', [0, 0, 0], [16, 14, 16], {'up': 'comms_console_top', 'side': 'comms_console_side', 'front': 'comms_console_front'}),
    ('medical_station', [0, 0, 0], [16, 12, 16], {'up': 'medical_station_top', 'side': 'medical_station_side', 'front': 'medical_station_side'}),
    ('berth_plaque', [3, 4, 14], [13, 12, 16], {'up': 'berth_plaque', 'side': 'berth_plaque', 'front': 'berth_plaque'}),
]
ITEMS = ['structural_truss', 'flagship_hull_plating', 'reactor_core', 'life_support_module', 'flagship_drive_assembly', 'hangar_systems']

ADVANCEMENTS = [
    # id, icon, parent, frame
    ('odyssey_yard', 'starhaven:flagship_yard', 'starhaven:station', 'task'),
    ('odyssey_commissioned', 'starhaven:flagship_drive_assembly', 'starhaven:odyssey_yard', 'goal'),
    ('odyssey_first_voyage', 'starhaven:structural_truss', 'starhaven:odyssey_commissioned', 'task'),
    ('odyssey_shuttle_docked', 'starhaven:hangar_systems', 'starhaven:odyssey_commissioned', 'task'),
    ('odyssey_expedition', 'starhaven:life_support_module', 'starhaven:odyssey_first_voyage', 'challenge'),
]

LANG = {
    # ---------------------------------------------------------------- blocks, items, entity, tab
    'block.starhaven.flagship_yard': 'Flagship Yard',
    'block.starhaven.odyssey_reactor': 'Odyssey Reactor',
    'block.starhaven.life_support_core': 'Life-Support Core',
    'block.starhaven.nav_table': 'Navigation Table',
    'block.starhaven.comms_console': 'Comms Console',
    'block.starhaven.medical_station': 'Medical Station',
    'block.starhaven.berth_plaque': 'Berth Plaque',
    'block.starhaven.ship_power_tap': 'Ship Power Tap',
    'block.starhaven.ship_oxygen_tap': 'Ship Oxygen Tap',
    'item.starhaven.structural_truss': 'Structural Truss',
    'item.starhaven.flagship_hull_plating': 'Flagship Hull Plating',
    'item.starhaven.reactor_core': 'Reactor Core',
    'item.starhaven.life_support_module': 'Life-Support Module',
    'item.starhaven.flagship_drive_assembly': 'Flagship Drive Assembly',
    'item.starhaven.hangar_systems': 'Hangar Systems',
    'entity.starhaven.odyssey': 'Odyssey Expedition Flagship',
    'itemGroup.starhaven.odyssey': 'Starhaven: Odyssey',
    'ship.starhaven.odyssey': 'Odyssey',
    'ship.starhaven.odyssey.role': 'Expedition flagship · live aboard',
    'ship.starhaven.odyssey.desc': 'A mobile home for a whole crew: two decks, twelve berths, a hangar with three bays. Travels orbit to orbit (and between stars with an Interstellar Drive) while its shuttles carry people down. 30,000 fuel, 500,000 E battery, 86,400 O₂ of air, 8 upgrade slots. Built at a Flagship Yard in orbit.',
    # ---------------------------------------------------------------- tooltips
    'tooltip.starhaven.flagship_yard': 'Place in an orbit with open space beside it. Order an Odyssey, then anyone delivers its six stages of components.',
    'tooltip.starhaven.structural_truss': 'Flagship component: the keel (12) and the hull (4).',
    'tooltip.starhaven.flagship_hull_plating': 'Flagship component: the hull (16).',
    'tooltip.starhaven.reactor_core': 'Flagship component: the reactor (2). Burns fuel into the ship\'s battery.',
    'tooltip.starhaven.life_support_module': 'Flagship component: life support (3) and fit-out (1).',
    'tooltip.starhaven.flagship_drive_assembly': 'Flagship component: the drive (2). Needs Halcyon\'s rhenium and aether crystal.',
    'tooltip.starhaven.hangar_systems': 'Flagship component: the fit-out (2): hangar bays and their docking ports.',
    # ---------------------------------------------------------------- fabricator
    'fabricator.starhaven.desc.flagship_yard': 'The orbital construction berth for an Odyssey expedition flagship.',
    'fabricator.starhaven.desc.structural_truss': 'Titanium lattice beams: the Odyssey\'s keel and frame.',
    'fabricator.starhaven.desc.flagship_hull_plating': 'Ceramic-backed titanium plates sealed with polymer: the Odyssey\'s skin.',
    'fabricator.starhaven.desc.reactor_core': 'Energy cells and superconducting coils around an iridium chamber.',
    'fabricator.starhaven.desc.life_support_module': 'An oxygen generator, a storage tank and their controls, ready to install.',
    'fabricator.starhaven.desc.flagship_drive_assembly': 'Two engines in a rhenium nozzle cluster with aether-crystal fold control.',
    'fabricator.starhaven.desc.hangar_systems': 'A bay\'s docking port, clamps and service lines.',
    # ---------------------------------------------------------------- dock screen (hangar bays)
    'dock.starhaven.bay_title': '%s · Bay %s',
    'dock.starhaven.bay_reserves': 'Ship: %s fuel · %s O₂',
    'dock.starhaven.bay_last': 'Last second: +%s fuel, +%s O₂ · ≤%s wide',
    'dock.starhaven.bay_service_on': 'Service: ON',
    'dock.starhaven.bay_service_off': 'Service: OFF',
    'dock.starhaven.bay_service_help': 'While on, this bay moves up to %s fuel and %s O₂ a second from the ship\'s reserves into the craft docked here. Crew and up can switch it. Unload returns a craft\'s fuel to the ship.',
    'shipyard.starhaven.upgrade_energy_over': 'Use %s E first: without the pack the battery could not hold it.',
    'shipyard.starhaven.upgrade_air_over': 'Use some of the air first: without the tanks it would not fit.',
    # ---------------------------------------------------------------- taps
    'status.starhaven.on': 'on',
    'status.starhaven.off': 'off',
    'status.starhaven.tap_no_ship': 'Not inside an Odyssey: this tap has no ship to connect to.',
    'status.starhaven.power_tap': 'Ship battery %s / %s E · out %s, in %s E last tick (at most %s E/t each way)',
    'status.starhaven.oxygen_tap': 'Ship air %s / %s O₂ · out %s, in %s O₂ last second (at most %s) · filling tanks: %s (sneak-click to switch)',
    'status.starhaven.oxygen_tap_fill_on': 'Oxygen tap: now fills this network\'s storage tanks from the ship\'s air.',
    'status.starhaven.oxygen_tap_fill_off': 'Oxygen tap: no longer fills the network\'s tanks.',
    # ---------------------------------------------------------------- roles and stages
    'odyssey.starhaven.role.guest': 'Guest',
    'odyssey.starhaven.role.crew': 'Crew',
    'odyssey.starhaven.role.pilot': 'Pilot',
    'odyssey.starhaven.role.captain': 'Captain',
    'odyssey.starhaven.role.owner': 'Owner',
    'odyssey.starhaven.stage.keel': 'Keel',
    'odyssey.starhaven.stage.hull': 'Hull',
    'odyssey.starhaven.stage.reactor': 'Reactor',
    'odyssey.starhaven.stage.life_support': 'Life support',
    'odyssey.starhaven.stage.drive': 'Drive',
    'odyssey.starhaven.stage.fitout': 'Fit-out',
    # ---------------------------------------------------------------- screen tabs and status
    'odyssey.starhaven.tab.bridge': 'Bridge',
    'odyssey.starhaven.tab.people': 'People',
    'odyssey.starhaven.tab.engineering': 'Engineering',
    'odyssey.starhaven.tab.life': 'Life support',
    'odyssey.starhaven.where': '%s · %s · you: %s',
    'odyssey.starhaven.air_line': 'Air %s / %s O₂ (%s for %s aboard)',
    'odyssey.starhaven.status': '%s in %s: fuel %s/%s, battery %s/%s E, air %s/%s O₂',
    'odyssey.starhaven.toggle': 'Switch',
    'odyssey.starhaven.remove': 'Remove',
    'odyssey.starhaven.install': 'Install',
    'odyssey.starhaven.cancel': 'Cancel',
    'odyssey.starhaven.online': 'online',
    'odyssey.starhaven.offline': 'offline',
    'odyssey.starhaven.in_transit': 'in transit',
    'odyssey.starhaven.another_vessel': 'aboard another ship',
    # ---------------------------------------------------------------- bridge: journeys
    'odyssey.starhaven.destinations': 'Destinations (orbits — shuttles carry you down)',
    'odyssey.starhaven.route': '%s · %s fuel · %s · %s',
    'odyssey.starhaven.route_depots': '%s depots (%s fuel)',
    'odyssey.starhaven.route_no_depot': 'no fuel depot',
    'odyssey.starhaven.plot': 'Plot',
    'odyssey.starhaven.check_head': 'Departure check: %s',
    'odyssey.starhaven.check_cost': 'Fuel %s of %s · %s · %s km',
    'odyssey.starhaven.check_energy': 'Power for the trip: %s E needed, %s E in the battery (reactor %s)',
    'odyssey.starhaven.check_air': 'Air for the trip: %s O₂ needed, %s aboard',
    'odyssey.starhaven.check_aboard': 'Aboard (%s): %s',
    'odyssey.starhaven.check_away': 'Not aboard: %s (%s)',
    'odyssey.starhaven.check_shuttle_away': 'Shuttle away: %s (%s)',
    'odyssey.starhaven.check_docked': 'In the hangar: %s (bay %s) travels with the ship',
    'odyssey.starhaven.check_confirm': 'People or shuttles of this ship are away. They stay where they are; confirm to leave without them.',
    'odyssey.starhaven.check_ready': 'Ready to depart.',
    'odyssey.starhaven.depart': 'Depart',
    'odyssey.starhaven.depart_confirm': 'Depart without them',
    'odyssey.starhaven.confirm_needed': 'Someone of this ship is away: press "Depart without them" to confirm.',
    'odyssey.starhaven.pilots_only': 'Only the owner, a captain or a pilot can start a journey.',
    'odyssey.starhaven.from_bridge': 'Start journeys from aboard the ship.',
    'odyssey.starhaven.short_energy': 'Not enough power for the trip (%s E): switch on the reactor or charge the battery.',
    'odyssey.starhaven.short_oxygen': 'Not enough air for the trip (%s O₂): load water at the Life-Support Core or fill the air.',
    'odyssey.starhaven.bay_busy': '%s is moving in the hangar: wait until it has settled.',
    'odyssey.starhaven.departing': '%s is leaving for %s (%s). Walk freely: the journey is shown at the top of the screen.',
    'odyssey.starhaven.departing_short': 'Departing for %s',
    'odyssey.starhaven.left_without_you': '%s has left for %s without you. Its bays take your shuttle again once it has arrived.',
    'odyssey.starhaven.journey_head': 'Journey %s to %s',
    'odyssey.starhaven.eta': 'Arriving in %s',
    'odyssey.starhaven.burning': 'Main engines burning: leaving orbit…',
    'odyssey.starhaven.approaching': 'Final approach to the parking point…',
    'odyssey.starhaven.participants': 'On this journey: %s',
    'odyssey.starhaven.walk_free': 'Walk freely: the journey advances while anyone aboard is online.',
    'odyssey.starhaven.alternate_point': 'The usual parking point is taken: the Odyssey parks at the nearest clear point instead.',
    'odyssey.starhaven.arrived': '%s has arrived in %s.',
    'odyssey.starhaven.welcome_back': 'Back aboard %s.',
    # ---------------------------------------------------------------- people
    'odyssey.starhaven.owner_line': 'Owner: %s',
    'odyssey.starhaven.boarding_public': 'Boarding: open to anyone (as a guest)',
    'odyssey.starhaven.boarding_invited': 'Boarding: invited people only',
    'odyssey.starhaven.people_head': 'The ship\'s people',
    'odyssey.starhaven.person': '%s · %s · %s%s',
    'odyssey.starhaven.person_berth': ' · berth %s',
    'odyssey.starhaven.invite_head': 'Invite (players online)',
    'odyssey.starhaven.invite_guest': '+ Guest',
    'odyssey.starhaven.invite_crew': '+ Crew',
    'odyssey.starhaven.nobody_to_invite': 'Nobody else online to invite.',
    'odyssey.starhaven.grant_crew': 'Make my crew (%s) the ship\'s crew',
    'odyssey.starhaven.crew_granted': '%s members of %s are now crew.',
    'odyssey.starhaven.no_crew': 'You are not in a crew (form one from the PDA).',
    'odyssey.starhaven.berths_head': 'Berths',
    'odyssey.starhaven.berth_line': 'Berth %s: %s',
    'odyssey.starhaven.berth_free': 'free',
    'odyssey.starhaven.roles_help': 'Crew and up build and break inside the ship; pilots, captains and the owner fly it; captains manage people (only the owner names captains).',
    'odyssey.starhaven.captain_only': 'Only the owner or a captain can do that.',
    'odyssey.starhaven.owner_only': 'Only the owner names or removes captains.',
    'odyssey.starhaven.owner_fixed': 'The owner\'s role cannot change.',
    'odyssey.starhaven.role_set': '%s is now %s.',
    'odyssey.starhaven.role_removed': '%s no longer has a role aboard.',
    'odyssey.starhaven.role_given_you': 'You are now %s of %s.',
    'odyssey.starhaven.role_removed_you': 'Your role aboard %s was removed.',
    'odyssey.starhaven.crew_only': 'Only the ship\'s crew (and up) can do that.',
    'odyssey.starhaven.crew_only_build': 'Only this ship\'s crew can build or break here.',
    'odyssey.starhaven.protected': 'One of the ship\'s systems: it cannot be broken.',
    'odyssey.starhaven.not_invited': '%s takes only its own people aboard. Ask its captain for an invitation.',
    'odyssey.starhaven.not_aboard': 'This only works aboard an Odyssey.',
    'odyssey.starhaven.fitting_out': 'The interior is still being fitted out: try again in a moment.',
    'odyssey.starhaven.boarded': 'Aboard %s (%s)',
    # ---------------------------------------------------------------- berths, lockers, medical, respawn
    'odyssey.starhaven.berth_claimed': 'Berth %s is yours (bunk and locker). Sneak-click its plaque to give it up.',
    'odyssey.starhaven.berth_taken': 'Berth %s belongs to %s.',
    'odyssey.starhaven.berth_one': 'You already have berth %s on this ship.',
    'odyssey.starhaven.berth_guests': 'Only the ship\'s people can claim a berth (ask a captain for a role).',
    'odyssey.starhaven.berth_released': 'You gave up berth %s.',
    'odyssey.starhaven.berth_yours': 'Berth %s is yours. Sneak-click to give it up.',
    'odyssey.starhaven.locker_private': 'Locker %s belongs to %s.',
    'odyssey.starhaven.medical_fine': 'You are in good health.',
    'odyssey.starhaven.medical_healed': 'Healed %s health (%s E from the ship\'s battery).',
    'odyssey.starhaven.medical_no_power': 'Not enough power aboard (%s E per health point).',
    'odyssey.starhaven.respawn_unsafe': 'You could not wake aboard (no berth of your own, or no life support): you are back at the world spawn.',
    # ---------------------------------------------------------------- engineering and life support
    'odyssey.starhaven.reactor_head': 'Reactor',
    'odyssey.starhaven.reactor_on': 'Reactor ON: burning up to %s fuel/s for %s E/s (%s E per fuel)',
    'odyssey.starhaven.reactor_off': 'Reactor OFF: would burn %s fuel/s for %s E/s (%s E per fuel)',
    'odyssey.starhaven.reactor_started': 'Reactor started.',
    'odyssey.starhaven.reactor_stopped': 'Reactor stopped.',
    'odyssey.starhaven.reactor_help': 'The reactor burns fuel only while someone is aboard and the battery has room. Fuel comes from Fuel Canisters, Fuel Storage Tanks near this console, or shuttles unloading in a bay.',
    'odyssey.starhaven.load_line': 'Load now: %s E/s · the battery lasts %s without the reactor',
    'odyssey.starhaven.load_fuel': 'Load fuel',
    'odyssey.starhaven.fuel_loaded': 'Loaded %s fuel (tanks %s / %s).',
    'odyssey.starhaven.no_fuel_to_load': 'No Fuel Canisters in your inventory and no Fuel Storage Tank with fuel near this console.',
    'odyssey.starhaven.upgrades_head': 'Engine and ship upgrades (%s slots)',
    'odyssey.starhaven.upgrade_line': '%s: %s',
    'odyssey.starhaven.upgrade_have': 'In your bag: %s: %s',
    'odyssey.starhaven.upgrades_help': 'Captains install and remove upgrades here (the Odyssey never docks at a Shipyard).',
    'odyssey.starhaven.life_head': 'Life support',
    'odyssey.starhaven.life_hours': 'With %s aboard the air lasts %s h (%s)',
    'odyssey.starhaven.life_draw': 'Life support for %s: %s E a second while anyone is aboard',
    'odyssey.starhaven.water_line': 'Water %s / %s (each unit splits into %s O₂)',
    'odyssey.starhaven.electrolyser': 'Electrolyser: up to %s O₂ a second from water, %s E each (pauses below a tenth of the battery)',
    'odyssey.starhaven.taps_help': 'Ship taps move up to %s E a tick and %s O₂ a second each way between the ship and the networks they touch.',
    # ---------------------------------------------------------------- bays
    'odyssey.starhaven.bay_name': 'Odyssey %s · Bay %s',
    'odyssey.starhaven.bay_sealed': '%s is under way: the hangar stays sealed until it has arrived.',
    'odyssey.starhaven.bay_too_small': 'Too small for a %s (the bay takes ships up to %s blocks wide)',
    'odyssey.starhaven.bay_access': 'A hangar bay is open to everyone who may board the ship: change who that is on the People page of the Comms Console.',
    'odyssey.starhaven.service_on': 'Bay %s service on: docked craft take fuel and air from the ship.',
    'odyssey.starhaven.service_off': 'Bay %s service off.',
    'odyssey.starhaven.unloaded_to_ship': '%s fuel returned to %s\'s tanks.',
    'odyssey.starhaven.life_off_air': 'Life support OFFLINE: no air! Load water or feed a tap.',
    'odyssey.starhaven.electrolyser_paused': 'Electrolyser paused: battery below %s E (run the reactor).',
    'odyssey.starhaven.shuttle_home': '%s is back aboard %s.',
    # ---------------------------------------------------------------- the yard
    'odyssey.starhaven.yard_orbit_only': 'A Flagship Yard works only in an orbit.',
    'odyssey.starhaven.yard_no_space': 'No clear space beside the yard: the Odyssey needs about 46 × 126 blocks free of structures (40 blocks out from the console\'s front). Move the yard or clear the area.',
    'odyssey.starhaven.yard_busy': 'The yard is already building %s for %s.',
    'odyssey.starhaven.yard_ordered': '%s ordered. Anyone can now deliver the components, stage by stage.',
    'odyssey.starhaven.yard_no_order': 'Order a ship first (name it and press Order).',
    'odyssey.starhaven.yard_all_delivered': 'Everything is delivered: the yard is building.',
    'odyssey.starhaven.yard_nothing': 'You carry nothing the %s still needs.',
    'odyssey.starhaven.yard_delivered': 'Delivered %s components for the %s.',
    'odyssey.starhaven.yard_stage_done': '%s complete. Next: %s.',
    'odyssey.starhaven.yard_build_started': 'Every stage delivered: the yard starts building %s. It works while someone is near.',
    'odyssey.starhaven.yard_commissioned': '%s is commissioned! Its owner is %s. Right-click its hull to go aboard.',
    'odyssey.starhaven.yard_status_idle': 'Flagship Yard: ready for an order',
    'odyssey.starhaven.yard_status_building': 'Flagship Yard: building %s (%s%%)',
    'odyssey.starhaven.yard_status_stage': 'Flagship Yard: %s, waiting for the %s',
    'odyssey.starhaven.yard_last': 'Last ship built here: %s',
    'odyssey.starhaven.yard_new': 'A new Odyssey: six stages',
    'odyssey.starhaven.yard_stage_plan': '%s: %s',
    'odyssey.starhaven.yard_time': 'Then about %s min of building while someone is within %s blocks.',
    'odyssey.starhaven.yard_ready': 'Ready for an order. The one who orders names and owns the ship.',
    'odyssey.starhaven.yard_name': 'Name of the new ship',
    'odyssey.starhaven.yard_order': 'Order',
    'odyssey.starhaven.yard_building': 'Building %s for %s',
    'odyssey.starhaven.yard_stage_done_line': '✔ %s',
    'odyssey.starhaven.yard_stage_now': '▶ %s',
    'odyssey.starhaven.yard_stage_later': '· %s',
    'odyssey.starhaven.yard_part': '  %s: %s / %s (you carry %s)',
    'odyssey.starhaven.yard_deliver': 'Deliver',
    'odyssey.starhaven.yard_progress': 'Building: %s%% · %s left',
    'odyssey.starhaven.yard_presence': 'The yard builds only while someone is within %s blocks.',
    'odyssey.starhaven.yard_contributors': 'Delivered by: %s',
    # ---------------------------------------------------------------- hints
    'hint.starhaven.odyssey_yard.title': 'Flagship Yard',
    'hint.starhaven.odyssey_yard.text': 'Order an Odyssey here (you will own it), then anyone delivers the six stages of fabricated components. After the last stage it builds while someone stays near.',
    'hint.starhaven.odyssey_aboard.title': 'Aboard the Odyssey',
    'hint.starhaven.odyssey_aboard.text': 'The helm and Navigation Table (bridge) plan journeys; the Comms Console manages people; the Life-Support Core and Reactor keep you alive. Claim a berth at its plaque.',
    'hint.starhaven.odyssey_life_support.title': 'Air aboard',
    'hint.starhaven.odyssey_life_support.text': 'The ship\'s air is finite: everyone aboard breathes it while there is power. Load water at the Life-Support Core (the electrolyser splits it), or feed an Oxygen Tap from oxygen generators.',
    'hint.starhaven.odyssey_bridge.title': 'The bridge',
    'hint.starhaven.odyssey_bridge.text': 'Plot an orbit, read the departure check (who is aboard, who and which shuttles are away, fuel, power and air), then depart. Nobody away is moved.',
    'hint.starhaven.odyssey_journey.title': 'Under way',
    'hint.starhaven.odyssey_journey.text': 'Walk around freely: the journey runs while anyone aboard is online, and the top of the screen shows the arrival time.',
    'hint.starhaven.odyssey_bays.title': 'Hangar bays',
    'hint.starhaven.odyssey_bays.text': 'Shuttles in a bay travel with the ship. From any orbit nearby a shuttle can choose "Odyssey … · Bay n" and dock automatically. Switch a bay\'s service on to refuel from the ship.',
    'hint.starhaven.odyssey_berth.title': 'Your berth',
    'hint.starhaven.odyssey_berth.text': 'Your bunk and locker are yours alone. Rest on the bunk to wake here after an accident, as long as life support is online.',
    # ---------------------------------------------------------------- advancements
    'advancements.starhaven.odyssey_yard.title': 'A Berth Among the Stars',
    'advancements.starhaven.odyssey_yard.description': 'Place a Flagship Yard in orbit.',
    'advancements.starhaven.odyssey_commissioned.title': 'Commissioned',
    'advancements.starhaven.odyssey_commissioned.description': 'Order an Odyssey or deliver to its yard, and see it commissioned.',
    'advancements.starhaven.odyssey_first_voyage.title': 'All Hands',
    'advancements.starhaven.odyssey_first_voyage.description': 'Arrive somewhere aboard an Odyssey.',
    'advancements.starhaven.odyssey_shuttle_docked.title': 'Coming Home',
    'advancements.starhaven.odyssey_shuttle_docked.description': 'Dock a shuttle in an Odyssey\'s hangar bay.',
    'advancements.starhaven.odyssey_expedition.title': 'Shared Horizons',
    'advancements.starhaven.odyssey_expedition.description': 'Complete an Odyssey journey with at least one other person who departed with you.',
}

# The PDA handbook's Odyssey section (chapter id -> title, text)
HANDBOOK = [
    ('odyssey', 'The Odyssey',
     'The Odyssey is an expedition flagship that a whole crew lives aboard: two decks with a bridge, twelve berths, a lab and a medical bay, an observation lounge, engineering and a hangar with three bays. It never lands. It travels from orbit to orbit (and between stars with an Interstellar Drive), and its shuttles carry people down and back.\n'
     'Everything about the ship lives in one record: where it is, its fuel, battery, air and water, its upgrades and who belongs aboard. The hull outside and the rooms inside show that record; there is only ever one of each ship.'),
    ('odyssey_construction', 'Building an Odyssey',
     '1. Research Deep-Space Propulsion.\n2. Fabricate a Flagship Yard (16 Titanium Ingots, 8 Circuit Boards, 8 Structural Panels, a Docking Port) and place it in an orbit. About 46 × 126 blocks in front of its console must be free of structures: the ship is commissioned 40 blocks out.\n'
     '3. Order the ship at the yard and name it. You will own it.\n4. Anyone delivers the stages: Keel (12 Structural Truss), Hull (16 Flagship Hull Plating, 4 Structural Truss), Reactor (2 Reactor Core), Life support (3 Life-Support Module), Drive (2 Flagship Drive Assembly), Fit-out (2 Hangar Systems, 1 Life-Support Module). Components leave your inventory as the yard counts them; a broken yard gives them all back.\n'
     '5. The yard then builds, but only while someone is within 64 blocks. The ship is commissioned beside it with a quarter-charged battery and empty tanks, air and water.\n'
     'Components (Fabricator): Structural Truss ×2 = 4 Titanium, 4 Iron, 2 Structural Panels. Hull Plating ×2 = 3 Titanium, 2 Ceramic Composite, 1 Advanced Polymer. Reactor Core = 4 Energy Cells, 2 Superconductors, 4 Iridium, 4 Circuit Boards. Life-Support Module = an Oxygen Generator, an Oxygen Storage Tank, 2 Advanced Polymer, 2 Circuit Boards. Flagship Drive Assembly = 2 Rocket Engines, 4 Superconductors, 4 Rhenium Ingots, 2 Aether Crystals. Hangar Systems = a Docking Port, 4 Conductive Alloy, 4 Titanium, 3 Circuit Boards.'),
    ('odyssey_layout', 'Layout and rooms',
     'Board by right-clicking the hull from a spacewalk (sneak-click shows its status) or by docking a shuttle in a bay. You arrive in Embarkation & Airlocks at the bow of the lower deck; its two airlock hatches take you outside whenever the ship is parked, two blocks off the forward docking port and facing it (right-click the hull in front of you to come back in).\n'
     'Upper deck (command and living), bow to stern: the Bridge (the helm under the panoramic windows); Navigation (the Navigation Table), the Forward Hall and Communications (the Comms Console); the Science Lab (a research station), the Main Corridor and the Medical Bay (the Medical Station); the Observation Lounge under the glass dome; Crew Quarters (starboard) and (port), six berths each, along the Starboard and Port Galleries over the hangar; the Common Room & Galley. Engineering (the engineering console) is the catwalk over the drives at the stern.\n'
     'Lower deck (industry): Embarkation & Airlocks; the Cargo Bay, the Central Hall and the Fabrication Workshop; Hydroponics, the Main Corridor and Life Support (the Life-Support Core); the Vehicle Bay; Fuel Storage and Hangar Stores & Prep either side of the two-deck Hangar with its three bays; Reactor & Main Power (the Reactor); Engineering.\n'
     'Getting around: the stairs from the Central Hall up to the Forward Hall, and four lifts (Elevator Pads: jump to go up, sneak to go down) by the Forward Hall, at the aft ends of both galleries and in the Galley. Deck-map terminals show both decks and where you are; status displays show the ship\'s reserves. Each deck is its own power and oxygen network with its own ship taps (three power and two oxygen taps below, one of each above).'),
    ('odyssey_life_support', 'Life support',
     'Everyone aboard breathes the ship\'s air: one O₂ per person a second, while the battery has power. Life support uses 60 E a second plus 20 per person. Air is never made for free: load water at the Life-Support Core (64 units a tank of the canister kind; each unit splits into 240 O₂ at 40 E each, up to 20 O₂ a second, pausing while the battery is below a tenth), or connect Oxygen Generators (water and power) to a Ship Oxygen Tap. The core shows how many hours the air lasts with the people aboard now.'),
    ('odyssey_power', 'Power',
     'The ship\'s battery holds 500,000 E (more with a Battery Pack). The Reactor burns up to 2 fuel a second into 400 E (200 E per unit) while it is switched on, someone is aboard and the battery has room for a whole unit: nothing is wasted.\n'
     'A Ship Power Tap puts the battery on the interior power grid it touches, both ways, up to 400 E a tick: machines aboard draw the ship\'s energy, and solar panels or generators aboard charge it. Vehicle charging pads in the hangar draw from the ship too.'),
    ('odyssey_navigation', 'The bridge and journeys',
     'The helm or the Navigation Table opens the bridge. Destinations are orbits, each with its fuel, travel time and the fuel depots there. Plot one to see the departure check: who is aboard, which of the ship\'s people are elsewhere (and where), shuttles still away, craft in the hangar, and whether fuel, power and air suffice. If anyone of the ship is away you must confirm; nobody is ever moved.\n'
     'Only the owner, a captain or a pilot may depart. Fuel is charged once, at departure. During the journey everyone walks around freely; the top of the screen shows the arrival time. The journey advances only while someone aboard is online, and resumes after a restart. On arrival the ship parks at a free point in the orbit (another point if that one is taken).'),
    ('odyssey_roles', 'Roles and passengers',
     'Owner, captain, pilot, crew and guest. Crew and up may build and break inside the ship; pilots, captains and the owner fly it; captains manage people (only the owner names captains). Guests may walk and use shared rooms. The Comms Console lists everyone, invites online players as guests or crew, and turns your whole crew into the ship\'s crew in one click. Boarding is for the ship\'s people unless a captain makes it public.\n'
     'Berths: right-click a berth\'s plaque or bunk to claim it (one per person per ship); its bunk and locker are then yours alone. Resting on your own bunk sets your respawn point there, used only while life support is online.'),
    ('odyssey_docking', 'Hangar bays and docking',
     'Each bay is a docking port open to space above through the hangar field (craft pass through it, people on foot do not). Bay 1 (starboard) takes craft up to 7 blocks wide (Condor); Bays 2 and 3 (port) up to 4 (Skylark, Kestrel). A shuttle in a bay travels with the ship. From the same orbit or any other place, a shuttle\'s navigation lists "Odyssey name · Bay n" while the ship is parked: choose it and the journey ends on the pad. A busy bay sends you to the ship\'s next free bay; a ship that has left sends you to the orbit\'s own docks. Inside the hangar, Navigation\'s Surface tab moves a shuttle from bay to bay by itself; G maneuvers it on the deck.\n'
     'Nothing lifts off while the ship is under way, and the ship does not depart while a shuttle is moving in the hangar.'),
    ('odyssey_expeditions', 'Shuttle expeditions',
     'Travel to a planet\'s orbit aboard the Odyssey, prepare aboard, board a shuttle in a bay and launch to the surface. Explore, then fly back to the ship\'s bay. Unload the hold, switch on bay service to refuel and refill the shuttle from the ship (10 fuel and 60 O₂ a second), and continue. The bridge shows every shuttle that left a bay and has not come back.'),
    ('odyssey_cargo', 'Cargo and fuel',
     'The ship has no cargo hold of its own: build storage aboard (lockers, chests). Fuel reaches the ship\'s tanks from Fuel Canisters or Fuel Storage Tanks near the engineering console (Load fuel), or from a shuttle that unloads in a bay (into the ship\'s tanks; only what they cannot take goes to the Fuel Storage Tanks beside the bay). The bridge lists fuel depots in each orbit: ferry fuel up with a shuttle.'),
    ('odyssey_engines', 'Engine upgrades',
     # Stage 6D text (the same as ODYSSEY_ENGINES in generate_stage6_propulsion_data.py, which also rewrites it): an
     # older copy here put the pre-6D text back into handbook_en.json and en_us.json on every rerun (Stage 7J bug list)
     'The Odyssey has 8 upgrade slots, fitted by a captain at the engineering console (it never docks at a Shipyard): Fuel Pod, Efficient Engine, Battery Pack, Oxygen Tanks, shielding, Deep-Space Drive, Ion Drive, the Fusion Drive (400 E per second of cruise from its battery) and, for other stars, the Interstellar Drive or the Fold Drive Mk II (3,000 E per light year). It burns three times a shuttle\'s base fuel on each route. The Engines page compares them with real journeys for the flagship.'),
    ('odyssey_emergencies', 'Emergencies',
     'No power: life support stops, the air stays but nobody can breathe it; switch on the reactor or carry power aboard. No air: load water, run oxygen generators into a tap, or pour tanks into the air. Low fuel: ferry fuel with a shuttle. Someone stranded: the ship can wait, or come back; a shuttle away is shown on the bridge. If you die aboard you wake on your own berth only while life support is online; otherwise at the world spawn.'),
    ('odyssey_customising', 'Making it home',
     'Everything inside except the hull, windows, hangar field and the ship\'s systems is ordinary blocks: the crew rebuilds and decorates as they like. Machines aboard (fabricator, research station, hydroponics, oxygen generators, batteries) run on the ship\'s power through the taps.'),
]


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def loot(name):
    write(os.path.join(DATA, 'starhaven', 'loot_table', 'blocks', f'{name}.json'), {
        'type': 'minecraft:block',
        'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}'}],
                   'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def facing_variants(name, lit=None):
    variants = {}
    for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for on in ((False, True) if lit else (None,)):
            v = {'model': f'starhaven:block/{name}' + ('_on' if on else '')}
            if y:
                v['y'] = y
            key = f'facing={facing}' + ('' if on is None else f',lit={str(on).lower()}')
            variants[key] = v
    write(os.path.join(ASSETS, 'blockstates', f'{name}.json'), {'variants': extra_states.expand(name, variants)})


def machine(name):
    facing_variants(name, lit=True)
    for suffix, front in (('', f'{name}_front'), ('_on', f'{name}_front_on')):
        write(os.path.join(ASSETS, 'models', 'block', f'{name}{suffix}.json'), {
            'parent': 'minecraft:block/orientable',
            'textures': {'front': f'starhaven:block/{front}', 'side': f'starhaven:block/{name}_side', 'top': f'starhaven:block/{name}_top'}})
    if name in DROPS:   # only the yard has an item (the ship's system blocks are placed by the ship)
        write(os.path.join(ASSETS, 'models', 'item', f'{name}.json'), {'parent': f'starhaven:block/{name}'})


def facing_cube(name):
    facing_variants(name)
    write(os.path.join(ASSETS, 'models', 'block', f'{name}.json'), {
        'parent': 'minecraft:block/orientable',
        'textures': {'front': f'starhaven:block/{name}_front', 'side': f'starhaven:block/{name}_side', 'top': f'starhaven:block/{name}_top'}})


def shaped(name, frm, to, tex):
    facing_variants(name)
    t = {k: f'starhaven:block/{v}' for k, v in tex.items()}
    t['particle'] = t['side']
    x0, y0, z0 = frm
    x1, y1, z1 = to

    def face(texture, uv):
        return {'texture': f'#{texture}', 'uv': uv}
    write(os.path.join(ASSETS, 'models', 'block', f'{name}.json'), {
        'parent': 'minecraft:block/block',
        'textures': t,
        'elements': [{'from': frm, 'to': to, 'faces': {
            'north': face('front', [x0, 16 - y1, x1, 16 - y0]),
            'south': face('side', [x0, 16 - y1, x1, 16 - y0]),
            'east': face('side', [z0, 16 - y1, z1, 16 - y0]),
            'west': face('side', [z0, 16 - y1, z1, 16 - y0]),
            'up': face('up', [x0, z0, x1, z1]),
            'down': face('side', [x0, z0, x1, z1]),
        }}]})


def item(name):
    write(os.path.join(ASSETS, 'models', 'item', f'{name}.json'),
          {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{name}'}})


def add_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path) as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def advancement(aid, icon, parent, frame):
    write(os.path.join(DATA, 'starhaven', 'advancement', f'{aid}.json'), {
        'display': {
            'icon': {'id': icon},
            'title': {'translate': f'advancements.starhaven.{aid}.title'},
            'description': {'translate': f'advancements.starhaven.{aid}.description'},
            'frame': frame,
            'show_toast': True,
            'announce_to_chat': frame != 'task',
        },
        'criteria': {'done': {'trigger': 'minecraft:impossible'}},
        'parent': parent,
    })


def main():
    for m in MACHINES:
        machine(m)
    for d in DROPS:
        loot(d)
    for f in FACING_CUBES:
        facing_cube(f)
    for name, frm, to, tex in SHAPED:
        shaped(name, frm, to, tex)
    for i in ITEMS:
        item(i)
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'power_conductors.json'), ['starhaven:ship_power_tap', 'starhaven:flagship_yard'])
    add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', 'oxygen_conductors.json'), ['starhaven:ship_oxygen_tap'])
    add_tag(os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), ['starhaven:flagship_yard'])
    for a in ADVANCEMENTS:
        advancement(*a)

    text = dict(LANG)
    for cid, title, body in HANDBOOK:
        text[f'handbook.starhaven.{cid}.title'] = title
        text[f'handbook.starhaven.{cid}.text'] = body
    # en_us.json: existing keys keep their place (updated in place), new ones are appended in this file's order
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path) as f:
        lang = json.load(f)
    added = sum(1 for k in text if k not in lang)
    lang.update(text)
    write(lang_path, lang)
    # handbook: the source the Stage 5 generator rebuilds from, and the built chapter list
    ids = [cid for cid, _, _ in HANDBOOK]
    hb = os.path.join(HERE, 'handbook_en.json')
    if os.path.exists(hb):
        with open(hb) as f:
            book = json.load(f)
        for cid in ids:
            if cid not in book['chapters']:
                book['chapters'].append(cid)
        for cid, title, body in HANDBOOK:
            book['text'][f'handbook.starhaven.{cid}.title'] = title
            book['text'][f'handbook.starhaven.{cid}.text'] = body
        write(hb, book)
    built = os.path.join(ASSETS, 'handbook.json')
    with open(built) as f:
        chapters = json.load(f)
    for cid in ids:
        if cid not in chapters['chapters']:
            chapters['chapters'].append(cid)
    write(built, chapters)
    print(f'{len(MACHINES)} machines, {len(FACING_CUBES) + len(SHAPED)} system blocks, {len(ITEMS)} items, '
          f'{len(ADVANCEMENTS)} advancements, {len(HANDBOOK)} handbook chapters, {len(text)} text entries ({added} new)')


if __name__ == '__main__':
    main()
