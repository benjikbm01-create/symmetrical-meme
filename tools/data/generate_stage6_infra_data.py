#!/usr/bin/env python3
"""Stage 6I data (workstream Infrastructure): every English text of the Fusion Reactor, the transportation hubs, the
science projects and their rewards; loot tables of the three machines; the block tags (fusion coolant, hub seats,
power conductors, pickaxe); the advancements; and the PDA handbook chapters (merged into tools/data/handbook_en.json
and assets/starhaven/handbook.json).

Run: python3 tools/data/generate_stage6_infra_data.py      (idempotent; only adds/updates Stage 6I keys and files)
Textures and models: tools/art/generate_textures_stage6_infra.py.
"""
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
RES = os.path.join(ROOT, 'src/main/resources')
ASSETS = os.path.join(RES, 'assets/starhaven')
DATA = os.path.join(RES, 'data/starhaven')
LANG = os.path.join(ASSETS, 'lang/en_us.json')
HANDBOOK = os.path.join(os.path.dirname(__file__), 'handbook_en.json')

MACHINES = ['fusion_reactor', 'hub_console', 'project_console']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


PROJECTS = {
    # id: (name, reward, stage names)
    'comms_array': ('Deep-Space Communication Array',
                    'Deep-Space Observatory surveys run twice as fast for you and your crew',
                    {'dish': 'Dish', 'receivers': 'Receivers', 'signal_core': 'Signal core'}),
    'gravity_observatory': ('Gravitational Observatory',
                            'Orbital Survey Scanners map sites twice as fast and chart up to 40 (instead of 24) for you and your crew',
                            {'foundation': 'Foundation', 'arms': 'Interferometer arms', 'detectors': 'Detectors'}),
    'genome_archive': ('Bio-Genome Archive',
                       'the Gene-Therapy Kit blueprint (heals, regenerates, clears harmful effects and radiation dose)',
                       {'vault': 'Cold vault', 'sol_halcyon_samples': 'Samples: Sol and Halcyon',
                        'elysian_nyx_samples': 'Samples: Elysian and Nyx'}),
    'propulsion_lab': ('Advanced Propulsion Lab',
                       'the Fuel Recycler blueprint (a ship upgrade: every journey takes 15 % less fuel)',
                       {'test_stand': 'Test stand', 'injectors': 'Injectors', 'field_coils': 'Field coils'}),
}

LANG_KEYS = {
    # ---- blocks and items
    'block.starhaven.fusion_reactor': 'Fusion Reactor',
    'tooltip.starhaven.fusion_reactor': 'Up to 800 E/t from fusion pellets, following the load (no fuel burnt for nothing). Needs 2+ faces against water or ice. Store its power in batteries or capacitors. Never explodes: without coolant or fuel it shuts down.',
    'block.starhaven.hub_console': 'Hub Console',
    'tooltip.starhaven.hub_console': 'Makes an orbital station a transportation hub: an Odyssey mooring 40 blocks out from its front, service of the moored ship from the station\'s own tanks and grid, and a facilities checklist.',
    'block.starhaven.project_console': 'Project Console',
    'tooltip.starhaven.project_console': 'Builds one long-term science project: deliveries in three stages, then a long powered run while loaded. Each project belongs on one world.',
    'item.starhaven.fusion_fuel_pellet': 'Fusion Fuel Pellet',
    'tooltip.starhaven.fusion_fuel_pellet': 'Deuterium from ice and helium-3 from lunar ilmenite: 4,000,000 E in a Fusion Reactor.',
    'item.starhaven.cryo_fusion_pellet': 'Cryo Fusion Pellet',
    'tooltip.starhaven.cryo_fusion_pellet': 'Deuterium-rich ancient ice from Glacius\' cryo crystals: 10,000,000 E in a Fusion Reactor (2.5 standard pellets).',
    'item.starhaven.gene_therapy_kit': 'Gene-Therapy Kit',
    'tooltip.starhaven.gene_therapy_kit': 'From the Bio-Genome Archive: heals 8 hearts, Regeneration II 20 s, Resistance 60 s, clears every harmful effect and repairs radiation damage (dose to zero).',
    'item.starhaven.upgrade_fuel_recycler': 'Fuel Recycler',
    'upgrade.starhaven.fuel_recycler.effect': '−15% fuel on every journey',
    # ---- Fabricator
    'fabricator.starhaven.desc.fusion_reactor': 'Fusion power for big habitats, stations and shipyards: up to 800 E/t from fusion pellets. Needs cooling (2+ faces against water or ice).',
    'fabricator.starhaven.desc.fusion_fuel_pellet': 'Two pellets: deuterium from ice crystals, helium-3 from lunar ilmenite. 4,000,000 E each.',
    'fabricator.starhaven.desc.cryo_fusion_pellet': 'Two dense pellets from Glacius\' cryo crystals: 10,000,000 E each.',
    'fabricator.starhaven.desc.hub_console': 'Turns your orbital station into a transportation hub: Odyssey mooring, service from the station\'s tanks, facilities.',
    'fabricator.starhaven.desc.project_console': 'A long-term science project: deliveries from many worlds, a long powered run, a lasting reward.',
    'fabricator.starhaven.desc.gene_therapy_kit': 'A medical injector from the Bio-Genome Archive\'s compounds: heals, regenerates, clears harmful effects and radiation.',
    'fabricator.starhaven.desc.upgrade_fuel_recycler': 'Ship upgrade from the Advanced Propulsion Lab: recovers unburnt propellant; every journey takes 15 % less fuel. Any craft.',
    # ---- research (project rewards: knowledge, shared in a crew)
    'research.starhaven.research_project_comms_array': 'Deep-Space Communication Array',
    'research.starhaven.research_project_gravity_observatory': 'Gravitational Observatory',
    'research.starhaven.research_project_genome_archive': 'Bio-Genome Archive',
    'research.starhaven.research_project_propulsion_lab': 'Advanced Propulsion Lab',
    # ---- fusion reactor panel
    'infra.starhaven.fusion_status.off': 'Switched off.',
    'infra.starhaven.fusion_status.no_coolant': 'Shut down: needs coolant (%2$s of %3$s faces against water or ice).',
    'infra.starhaven.fusion_status.no_fuel': 'Shut down: no fusion pellets.',
    'infra.starhaven.fusion_status.standby': 'Standby: the grid needs nothing (batteries full).',
    'infra.starhaven.fusion_status.running': 'Fusing: %s E/t.',
    'infra.starhaven.fusion_state.off': 'Switched off.',
    'infra.starhaven.fusion_state.no_coolant': 'Shut down: not enough coolant. Put water or ice against at least two faces.',
    'infra.starhaven.fusion_state.no_fuel': 'Shut down: out of fuel. Load fusion pellets (or feed them with a hopper).',
    'infra.starhaven.fusion_state.standby': 'Standby: the grid needs nothing and its batteries are full. No fuel is used.',
    'infra.starhaven.fusion_state.running': 'Fusing, following the load.',
    'infra.starhaven.fusion_output': 'Output: %s / %s E/t',
    'infra.starhaven.fusion_coolant': 'Coolant: %s of 6 faces against water or ice (needs %s)',
    'infra.starhaven.fusion_fuel_head': 'Fuel',
    'infra.starhaven.fusion_bay': 'Fuel bay: %s × %s (%s E each)',
    'infra.starhaven.fusion_bay_none': 'Fuel bay empty.',
    'infra.starhaven.fusion_left': 'Energy left: %s E',
    'infra.starhaven.fusion_lasts': 'Lasts %s at this output · %s at full output',
    'infra.starhaven.fusion_produced': 'Made so far: %s E from %s pellets',
    'infra.starhaven.fusion_note_load': 'It makes what the grid uses plus what its batteries can still take, less your other generators: no fuel is burnt for nothing.',
    'infra.starhaven.fusion_note_safe': 'It never explodes or wears out: without coolant or fuel it simply shuts down. Pauses while its area is unloaded.',
    'infra.starhaven.fusion_load': 'Load pellets',
    'infra.starhaven.fusion_unload': 'Take pellets out',
    'infra.starhaven.switch_off': 'Switch off',
    'infra.starhaven.switch_on': 'Switch on',
    'infra.starhaven.fusion_loaded': 'Loaded %s pellets.',
    'infra.starhaven.fusion_no_pellets': 'You carry no fusion pellets (or another kind is in the bay).',
    'infra.starhaven.fusion_bay_empty': 'The fuel bay is empty.',
    'infra.starhaven.fusion_unloaded': 'Took %s pellets out.',
    'infra.starhaven.fusion_on': 'Fusion Reactor switched on.',
    'infra.starhaven.fusion_off': 'Fusion Reactor switched off.',
    'infra.starhaven.time_idle': 'indefinitely (not running)',
    'infra.starhaven.time_long': 'more than 99 h',
    'infra.starhaven.time_hm': '%s h %s min',
    'infra.starhaven.time_m': '%s min',
    # ---- hub console
    'infra.starhaven.hub_status.starting': 'Starting up…',
    'infra.starhaven.hub_status.not_orbit': 'Not a hub: a Hub Console works on an orbital station.',
    'infra.starhaven.hub_status.no_station': 'Not a hub: no station of yours here (found one with an Orbital Station Kit, within 96 blocks).',
    'infra.starhaven.hub_status.duplicate': 'Not a hub: this station already has a Hub Console.',
    'infra.starhaven.hub_status.recognised': 'Transportation hub: every facility ready.',
    'infra.starhaven.hub_status.incomplete': 'Hub: some facilities missing (see the console).',
    'infra.starhaven.hub_status_line': '%s: %s',
    'infra.starhaven.hub_how': 'Place the Hub Console on an orbital station, its front facing open space: a moored Odyssey lies 40 blocks out from the front, alongside the station.',
    'infra.starhaven.hub_station': 'Station: %s · owner %s · %s',
    'infra.starhaven.hub_open': 'open to every Odyssey',
    'infra.starhaven.hub_crew': 'for its owner\'s crew',
    'infra.starhaven.hub_recognised_head': 'Transportation hub: all facilities',
    'infra.starhaven.hub_facilities_head': 'Facilities',
    'infra.starhaven.fac_mooring': 'Mooring point: clear (%s blocks out from the console\'s front)',
    'infra.starhaven.fac_mooring_used': 'Mooring point: a flagship is moored (%s blocks out)',
    'infra.starhaven.fac_mooring_blocked': 'Mooring point: blocked — keep 110 × 30 blocks clear, %s blocks out from the console\'s front',
    'infra.starhaven.fac_depot': 'Fuel depot: %s Fuel Storage Tanks within 8 blocks, %s fuel',
    'infra.starhaven.fac_air': 'Air store: %s Oxygen Storage Tanks within 8 blocks, %s O₂',
    'infra.starhaven.fac_cargo': 'Cargo preparation: %s of %s slots (chests, barrels, lockers within 12 blocks)',
    'infra.starhaven.fac_meeting': 'Meeting area: %s of %s seats (chairs, sofas within 12 blocks)',
    'infra.starhaven.fac_docks': 'Shuttle docks on the station: %s',
    'infra.starhaven.hub_missing': 'With every facility the station becomes a recognised transportation hub (shown on bridges and in route plans).',
    'infra.starhaven.hub_moored': 'Moored: %s (owner %s)',
    'infra.starhaven.ship_air': 'Air: %s / %s O₂',
    'infra.starhaven.hub_crew_only': 'This hub serves only its owner\'s crew.',
    'infra.starhaven.service_running': 'Service ON — last second: +%s fuel, +%s O₂, +%s E (up to %s fuel, %s O₂, %s E a second)',
    'infra.starhaven.service_stopped': 'Service off (would move up to %4$s fuel, %5$s O₂ and %6$s E a second from the station).',
    'infra.starhaven.service_note': 'Service moves fuel, air and power from this station\'s own tanks and grid into the ship. Nothing is made; it stops while the station is unloaded.',
    'infra.starhaven.service_on': 'Start service',
    'infra.starhaven.service_off': 'Stop service',
    'infra.starhaven.service_started': 'Servicing %s from the station\'s tanks.',
    'infra.starhaven.service_ended': 'Service of %s stopped.',
    'infra.starhaven.board': 'Board %s',
    'infra.starhaven.hub_no_ship': 'No flagship moored',
    'infra.starhaven.moor_line': '%s (parked in this orbit, %s fuel)',
    'infra.starhaven.moor': 'Moor here (%s fuel)',
    'infra.starhaven.moor_note': 'A short station-keeping hop inside this orbit (owner, captain or pilot). People, shuttles and cargo aboard stay aboard.',
    'infra.starhaven.moor_arrive': 'An Odyssey arriving in this orbit moors here by itself when its owner may use the hub and the mooring is clear.',
    'infra.starhaven.moored': '%s moored at %s.',
    'infra.starhaven.moor_elsewhere': '%s is not in this orbit.',
    'infra.starhaven.moor_taken': 'Another flagship is moored here.',
    'infra.starhaven.moor_fuel': 'The hop needs %s fuel.',
    'infra.starhaven.moor_blocked': 'The mooring point is not clear.',
    'infra.starhaven.hub_name': 'Hub name',
    'infra.starhaven.rename': 'Rename',
    'infra.starhaven.make_crew': 'Crew only',
    'infra.starhaven.make_open': 'Open to all',
    'infra.starhaven.renamed': 'Hub renamed %s.',
    'infra.starhaven.now_open': 'The hub is open to every Odyssey.',
    'infra.starhaven.now_crew': 'The hub serves only your crew.',
    'infra.starhaven.hub_recognised': '%s is now a recognised transportation hub.',
    'infra.starhaven.arrive_hub': 'Mooring at %s.',
    'infra.starhaven.route_hub': 'Hub %s: moors here, fuel %s, air %s O₂ (as last seen)',
    'infra.starhaven.route_mooring': 'Mooring at %s (fuel %s, air %s O₂; not every facility yet)',
    'infra.starhaven.plan_hub': 'hub %s (%s fuel, %s O₂; moors the Odyssey)',
    # ---- projects
    'infra.starhaven.projects_intro': 'Optional long-term projects. Each belongs on one world; start one where it belongs. Anyone may deliver; then a long powered run while the console is loaded.',
    'infra.starhaven.project_begin': 'Start',
    'infra.starhaven.project_where': 'Built on %s · run %2$s E/t for %3$s min',
    'infra.starhaven.project_reward': 'Reward: %s',
    'infra.starhaven.project_by': 'Started by %s · on %s',
    'infra.starhaven.stage_done': '✔ %s',
    'infra.starhaven.stage_now': '▶ %s: deliver',
    'infra.starhaven.stage_later': '· %s',
    'infra.starhaven.project_part': '  %s: %s / %s (you carry %s)',
    'infra.starhaven.project_complete_head': 'Complete',
    'infra.starhaven.project_complete': '%s is complete.',
    'infra.starhaven.project_visit': 'Anyone who comes within %s blocks learns its result.',
    'infra.starhaven.project_progress': 'Run: %s%% · %s left',
    'infra.starhaven.project_status.idle': 'Project Console: no project yet.',
    'infra.starhaven.project_status.delivering': '%s: waiting for deliveries.',
    'infra.starhaven.project_status.working': '%s: running, %2$s%% (%3$s E/t).',
    'infra.starhaven.project_status.no_power': '%s: paused, no power (needs %3$s E/t).',
    'infra.starhaven.project_status.wrong_place': '%s cannot be built here.',
    'infra.starhaven.project_status.complete': '%s: complete.',
    'infra.starhaven.project_loaded': 'The run only advances while this console is loaded and powered.',
    'infra.starhaven.project_run_plan': 'After the last stage: a %s-minute run at %s E/t.',
    'infra.starhaven.deliver': 'Deliver',
    'infra.starhaven.abandon': 'Abandon',
    'infra.starhaven.contributors': 'Contributors: %s',
    'infra.starhaven.project_busy': 'This console already holds a project.',
    'infra.starhaven.project_wrong_place': '%s must be built on %s.',
    'infra.starhaven.project_started': 'Project started: %s. Deliver the first stage.',
    'infra.starhaven.project_none': 'No project here yet.',
    'infra.starhaven.project_all_delivered': 'Everything is delivered: the run is under way.',
    'infra.starhaven.project_nothing': 'You carry nothing %s still needs.',
    'infra.starhaven.project_delivered': 'Delivered %s items to %s.',
    'infra.starhaven.project_run_started': '%s: every stage delivered. The run begins (%s E/t while loaded).',
    'infra.starhaven.project_stage_done': '%s done. Next: %s.',
    'infra.starhaven.project_owner_only': 'Only %s, who started it, can abandon this project.',
    'infra.starhaven.project_running': 'The run has begun; it can no longer be abandoned.',
    'infra.starhaven.project_abandoned': 'Project abandoned; every delivered item dropped back.',
    'infra.starhaven.project_learned': '%s complete: %s.',
    'infra.starhaven.gene_therapy_used': 'Gene therapy: healing, regeneration, radiation damage repaired.',
    # ---- the Odyssey's name
    'infra.starhaven.ship_name': 'New name for the ship',
    'infra.starhaven.rename_ship': 'Rename ship',
    'infra.starhaven.owner_only': 'Only the owner can rename the ship.',
    'infra.starhaven.ship_renamed': '%s is now called %s.',
    # ---- hints
    'hint.starhaven.fusion_reactor.title': 'Fusion Reactor',
    'hint.starhaven.fusion_reactor.text': 'Load fusion pellets (or feed them with a hopper) and put water or ice against two faces. It makes up to 800 E/t, only as much as your grid uses or its batteries can store, so pellets last. Add Battery Banks or Storm Capacitors for storage.',
    'hint.starhaven.transport_hub.title': 'Transportation hub',
    'hint.starhaven.transport_hub.text': 'A Hub Console on your station gives an Odyssey a mooring 40 blocks out from its front. Arriving flagships moor there; the console tops them up from the station\'s own Fuel Storage and Oxygen Storage Tanks. Add cargo chests and seats for a full hub.',
    'hint.starhaven.hub_mooring.title': 'Moored at a hub',
    'hint.starhaven.hub_mooring.text': 'Your Odyssey moored beside a transportation hub. Its Hub Console can top up fuel, air and power from the station\'s tanks (crew switch it on) and has a Board button.',
    'hint.starhaven.science_project.title': 'Science projects',
    'hint.starhaven.science_project.text': 'Long-term projects reward a network of bases: each belongs on one world and takes materials from many. Deliver the stages (anyone can help), then keep the console powered and loaded for the run. The result is shared with your crew.',
}
for pid, (name, reward, stages) in PROJECTS.items():
    LANG_KEYS[f'infra.starhaven.project.{pid}'] = name
    LANG_KEYS[f'infra.starhaven.reward.{pid}'] = reward
    for sid, sname in stages.items():
        LANG_KEYS[f'infra.starhaven.stage.{sid}'] = sname

HINT_IDS = ['fusion_reactor', 'transport_hub', 'hub_mooring', 'science_project']

ADVANCEMENTS = {   # id: (icon, frame, parent, title, description)
    'fusion_power': ('starhaven:fusion_reactor', 'goal', 'starhaven:obsidian_arrival', 'A Star on the Station',
                     'Run a Fusion Reactor.'),
    'transport_hub': ('starhaven:hub_console', 'goal', 'starhaven:odyssey_commissioned', 'Crossroads of the Stars',
                      'Make an orbital station a recognised transportation hub.'),
    'project_comms_array': ('starhaven:project_console', 'challenge', 'starhaven:jupiter', 'Listening to the Deep',
                            'Complete the Deep-Space Communication Array in Jupiter orbit.'),
    'project_gravity_observatory': ('starhaven:project_console', 'challenge', 'starhaven:mercury', 'Where Space Bends',
                                    'Complete the Gravitational Observatory on Mercury.'),
    'project_genome_archive': ('starhaven:project_console', 'challenge', 'starhaven:europa', 'Seeds of Many Worlds',
                               'Complete the Bio-Genome Archive on Europa.'),
    'project_propulsion_lab': ('starhaven:project_console', 'challenge', 'starhaven:titan', 'Every Drop Counts',
                               'Complete the Advanced Propulsion Lab on Titan.'),
    'gene_therapy': ('starhaven:gene_therapy_kit', 'task', 'starhaven:project_genome_archive', 'Good as New',
                     'Use a Gene-Therapy Kit.'),
}

CHAPTERS = {
    'fusion_power': ('Fusion power', [
        'The Fusion Reactor is the power plant of big habitats, stations and shipyards: up to 800 E/t, more than any planetary generator.',
        'Fuel: Fusion Fuel Pellets (two from 3 ice crystals and 1 raw ilmenite: deuterium from ice, helium-3 from the Moon\'s ilmenite) hold 4,000,000 E each, about 4 minutes at full output. Cryo Fusion Pellets from Glacius cryo crystals hold 10,000,000 E. Load them on the panel or feed them with a hopper; the bay holds a stack.',
        'Cooling: at least two of its six faces against water or ice (any world\'s ice, glacial or deep ice). Without it the reactor shuts down; it never explodes or breaks.',
        'It follows the load: it makes what the grid used last tick plus the room left in its batteries, less your other generators. With full batteries and nothing running it waits on standby and burns nothing. The panel shows how long the fuel lasts at the current and at full output.',
        'It stores nothing: put Battery Banks or Storm Capacitors on the grid. Like every machine it pauses while its area is unloaded.',
        'Blueprint: Thermal Engineering (Infernum): ferrite (Ferrus), cryogenic cores (Glacius), superconductors, infernite (Infernum), circuit boards.']),
    'transport_hubs': ('Transportation hubs', [
        'A Hub Console on your orbital station makes it a transportation hub. Its front decides where a flagship moors: 40 blocks out, lying alongside the station. Keep that space clear (110 × 30 blocks and a margin).',
        'An Odyssey arriving in that orbit moors at the hub by itself when its owner may use it (hubs are open to everyone unless their owner makes them crew-only) and the mooring is clear; otherwise it parks in its own lane as before. An Odyssey already in the orbit can make the short hop to the mooring from the console (25 fuel).',
        'Service: switched on by the ship\'s crew, the console moves up to 50 fuel and 300 O₂ a second from the station\'s Fuel Storage and Oxygen Storage Tanks within 8 blocks, and up to 2,000 E a second from the station\'s power grid, into the moored ship. Nothing is made: fill the tanks yourself (a refinery, shuttles unloading, oxygen generators). It works only while the station is loaded.',
        'Facilities: a fuel depot, an air store, cargo preparation (54 slots of chests, barrels or lockers within 12 blocks), a meeting area (4 chairs or sofas) and a shuttle dock. With all of them the station is a recognised hub: the bridge and the route planner list it as a place to moor and refuel.',
        'Hubs never move anything by themselves: people carry supplies, fly shuttles and walk aboard. The Board button takes you into the moored ship\'s boarding hall.']),
    'science_projects': ('Science projects', [
        'Four optional long-term projects reward a network of bases. Each is built at a Project Console on the world that suits it, from materials of many worlds, in three delivery stages (anyone may deliver; items count the moment they are delivered and drop back if the console is broken before the end). Then a long powered run that advances only while the console is loaded and powered.',
        'Deep-Space Communication Array (Jupiter orbit): iridium, titanium, biolenses, photonic crystals, storm cells, aether crystals; 30 min at 300 E/t. Your Deep-Space Observatory surveys run twice as fast.',
        'Gravitational Observatory (Mercury): impact glass, ferrite, graviton lattice, iridium, cryogenic cores, photovoltaic wafers; 30 min at 400 E/t. Orbital Survey Scanners map twice as fast and chart up to 40 sites.',
        'Bio-Genome Archive (Europa): pressure ceramic, insulation, wheat, vent minerals, sunpods, threadleaf, vitalis, seagrapes, lumicap gel, photophores; 20 min at 200 E/t. Unlocks the Gene-Therapy Kit.',
        'Advanced Propulsion Lab (Titan): ferrite, infernite, thermal nozzles, sulfur, pressure ceramic, graviton lattice, fuel canisters; 30 min at 300 E/t. Unlocks the Fuel Recycler upgrade (−15 % journey fuel, any craft).',
        'The result is knowledge: everyone near when it completes learns it, crews share it, and anyone who visits the console later learns it too.']),
}


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    for k, (icon, frame, parent, title, desc) in ADVANCEMENTS.items():
        LANG_KEYS[f'advancements.starhaven.{k}.title'] = title
        LANG_KEYS[f'advancements.starhaven.{k}.description'] = desc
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


def advancements():
    for aid, (icon, frame, parent, _t, _d) in ADVANCEMENTS.items():
        write(os.path.join(DATA, 'advancement', f'{aid}.json'), {
            'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                        'description': {'translate': f'advancements.starhaven.{aid}.description'},
                        'frame': frame, 'show_toast': True, 'announce_to_chat': frame != 'task'},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': parent})


def merge_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path, encoding='utf-8') as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


COOLANT = ['minecraft:ice', 'minecraft:packed_ice', 'minecraft:blue_ice', 'minecraft:snow_block', 'minecraft:powder_snow',
           'starhaven:lunar_ice', 'starhaven:polar_ice', 'starhaven:subsurface_ice', 'starhaven:asteroid_ice',
           'starhaven:ring_ice', 'starhaven:europa_ice', 'starhaven:europa_chaos_ice', 'starhaven:enceladus_ice',
           'starhaven:tiger_stripe_ice', 'starhaven:titan_bedrock_ice', 'starhaven:glacial_ice', 'starhaven:deep_ice',
           'starhaven:rime_snow', 'starhaven:rime_crystal']
SEATS = ['starhaven:chair', 'starhaven:odyssey_sofa', 'starhaven:odyssey_captain_chair']


def tags_and_loot():
    blocks = os.path.join(RES, 'assets')   # noqa (only for the existence check below)
    for b in COOLANT + SEATS:
        ns, name = b.split(':')
        if ns == 'starhaven':
            assert os.path.exists(os.path.join(ASSETS, 'blockstates', name + '.json')), f'unknown block {b}'
    write(os.path.join(DATA, 'tags/block/fusion_coolant.json'), {'replace': False, 'values': COOLANT})
    write(os.path.join(DATA, 'tags/block/hub_seats.json'), {'replace': False, 'values': SEATS})
    merge_tag(os.path.join(DATA, 'tags/block/power_conductors.json'), [f'starhaven:{m}' for m in MACHINES])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json'), [f'starhaven:{m}' for m in MACHINES])
    for m in MACHINES:
        write(os.path.join(DATA, 'loot_table/blocks', m + '.json'), {
            'type': 'minecraft:block',
            'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{m}'}],
                       'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})


def main():
    n = lang()
    advancements()
    tags_and_loot()
    for h in HINT_IDS:
        assert f'hint.starhaven.{h}.title' in LANG_KEYS and f'hint.starhaven.{h}.text' in LANG_KEYS, h
    print(f'Stage 6I infrastructure: {n} text entries, {len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} handbook chapters, '
          f'{len(COOLANT)} coolant blocks, {len(MACHINES)} loot tables')


if __name__ == '__main__':
    main()
