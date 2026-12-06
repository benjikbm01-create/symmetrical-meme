#!/usr/bin/env python3
"""Stage 6H data: every English text of the deep-space places (places, biomes, blocks, items, tooltips, machines,
research, anomalies, observatory surveys, hints, messages, the ship's logs, advancements), the advancement JSON of the
`deep_space` branch and the PDA handbook chapters (merged into tools/data/handbook_en.json and
assets/starhaven/handbook.json).

Run: python3 tools/data/generate_stage6_deepspace_data.py      (idempotent; only adds/updates deep-space keys; existing key
order kept, new keys appended)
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


PLACES = {
    'derelict_field': ('Outer Belt Graveyard',
                       'Eleven astronomical units out, beyond Saturn, a knot of bent space has gathered two lost ships: '
                       'the freighter Brightwater and the survey ship Lantern. The Sun is only a bright star here. Salvage, '
                       'flight recorders and a gravitational anomaly. Found by a Deep-Space Observatory survey.'),
    'abandoned_station': ('Threshold Station',
                          'An abandoned research station of the Long Survey above Tarrow, the banded giant at the edge of the '
                          'Halcyon system. Its comms mast still repeats a signal nobody sent. Hazards inside: a hull breach, a '
                          'radiation leak, arcing conduits. Found by a Deep-Space Observatory survey.'),
    'elysian_derelict': ('The Ark Amaranth',
                         'The seed ark Amaranth, adrift above the ice giant Corvane at the edge of the Elysian system: empty '
                         'cryo pods, glass garden drums, the seed vault. Something strange drifts nearby. Found by a '
                         'Deep-Space Observatory survey.'),
    'ember_nebula': ('Ember Nebula',
                     'Glowing gas around young stars, a short hop from Obsidian. Only here can a Nebula Gas Collector skim '
                     'nebular gas. A gas-skimming rig was left here, and a plasma lattice sparks in the dark. Found by a '
                     'Deep-Space Observatory survey.'),
    'erebus_black_hole': ('Erebus',
                          'A black hole a short hop from Nyx: its accretion disk lights the sky, its photon ring bends the '
                          'stars. The observation post Erebus Watch stands at a safe distance; past the red buoys lies the '
                          'tidal zone. Found by a Deep-Space Observatory survey.'),
}

BLOCKS = {   # block -> (name, tooltip or None for fixtures without an item)
    'derelict_hull': ('Derelict Hull', 'Dark plating from a derelict ship. Salvaged by pickaxe.'),
    'scorched_hull': ('Scorched Hull', 'Plating blackened by a fire long ago.'),
    'livery_hull': ('Livery Hull', 'Freighter plating with the faded orange stripe of its line.'),
    'rusted_grating': ('Rusted Grating', 'Deck grating from a derelict, red with old corrosion.'),
    'cracked_viewport': ('Cracked Viewport', 'Viewport glass with a spider-web crack. Only silk touch saves it.'),
    'emergency_light': ('Emergency Light', 'A dim red light that still runs on its own cell (light 6).'),
    'dead_console': ('Dead Console', 'A console whose screen went dark long ago.'),
    'broken_machinery': ('Broken Machinery', 'Pipes, valves and gears torn out of a wreck.'),
    'cryo_pod': ('Cryo Pod', 'An open, empty cryo pod from the ark Amaranth. Frost still clings to it.'),
    'weathered_panel': ('Weathered Station Panel', 'A station wall panel gone grey with age.'),
    'weathered_floor': ('Weathered Station Floor', 'Worn station decking.'),
    'ember_rock': ('Ember Rock', 'Dark rock of the Ember Nebula, veined with faintly glowing minerals (light 3).'),
    'nebula_gas_collector': ('Nebula Gas Collector',
                             'Works only in the Ember Nebula, under open space: 140 E/t, 30 s per Sample Canister → 1 Nebular Gas.'),
    'horizon_array': ('Horizon Array',
                      'Works only at Erebus, under open space, outside the tidal zone: 2 Photonic Crystals and 200 E/t for 15 '
                      'minutes → 1 Singularity Dataset.'),
    'ship_log': ('Log Terminal', None),
    'tidal_buoy': ('Tidal Warning Buoy', None),
    'hull_breach': ('Hull Breach', None),
    'leaking_reactor_core': ('Leaking Reactor Core', None),
    'arc_conduit': ('Arcing Conduit', None),
    'gravity_eddy': ('Gravity Eddy', None),
    'plasma_lattice': ('Plasma Lattice', None),
    'signal_source': ('Signal Source', None),
    'strange_object': ('Strange Object', None),
}

ITEMS = {
    'flight_recorder': ('Flight Recorder', 'A ship\'s black box. Research sample: Derelict Salvage. Its beacon log calibrates a survey.'),
    'station_archive': ('Station Archive', 'Threshold Station\'s science archive. Research sample: Station Archives. Calibrates a survey.'),
    'ark_seed_core': ('Ark Seed Core', 'The genome library of the ark\'s seed vault. Research sample: Ark Genetics.'),
    'nebular_gas': ('Nebular Gas', 'Ionised gas of the Ember Nebula, compressed in a canister. Research sample (×4): Nebular Chemistry.'),
    'singularity_dataset': ('Singularity Dataset', 'A quarter hour of Erebus\' photon ring, recorded. Research sample: Singularity Physics.'),
}

STATUS = {
    'nebula_gas_collector': {
        'idle': 'Idle.', 'working': 'Collecting nebular gas.', 'no_power': 'Needs %s E/t.', 'full': 'Output full: take the gas.',
        'no_input': 'Needs an empty Sample Canister.', 'wrong_place': 'Works only in the Ember Nebula.',
        'no_sky': 'Needs open space above it (nothing overhead).'},
    'horizon_array': {
        'idle': 'Idle.', 'working': 'Observing Erebus.', 'no_power': 'Needs %s E/t (steady, for 15 minutes).',
        'full': 'A dataset is ready: take it.', 'no_input': 'Needs 2 Photonic Crystals (the detector).',
        'wrong_place': 'Works only at Erebus.', 'no_sky': 'Needs open space above it.',
        'tidal': 'Inside the tidal zone the shear spoils the detector: build it closer to the station.'},
}
SCREENS = {
    'nebula_gas_collector': ('Empty Sample Canister', 'Nebular Gas', 'Draws %s E/t while working'),
    'horizon_array': ('Photonic Crystal ×2', 'Dataset', 'Draws %s E/t for 15 minutes'),
}

RESEARCH = {
    'research_derelict_salvage': ('Derelict Salvage', 'The flight recorders of the outer-belt wrecks: how they were built, and where they had been.',
                                  'Unlocks: Energy Cell and Fuel Pod from salvage, a Station Kit from salvage; the Threshold Station survey.'),
    'research_station_archives': ('Station Archives', 'Threshold Station\'s science archive: the instruments of deep space.',
                                  'Unlocks: Nebula Gas Collector, Horizon Array, Radiation Shielding from salvage; the Amaranth and Ember Nebula surveys.'),
    'research_ark_genetics': ('Ark Genetics', 'The genome library of the ark\'s seed vault: every crop of Earth.',
                              'Unlocks: Hydroponic Trays and Space Rations at a better rate.'),
    'research_nebular_chemistry': ('Nebular Chemistry', 'Four canisters of the Ember Nebula\'s gas, analysed.',
                                   'Unlocks: Energy Cells from nebular gas; Singularity Physics can begin.'),
    'research_singularity_physics': ('Singularity Physics', 'The Horizon Array\'s record of Erebus: how space folds near a horizon.',
                                     'Unlocks: an Interstellar Drive and an Ion Drive from nebular gas; the late propulsion research.'),
}

DISCOVERIES = {
    'anomaly_gravity_eddy': ('Gravity Eddy',
                             'A knot of bent space beyond Saturn. Everything loose within 12 blocks slowly circles it, harder in its '
                             'surges. It gathered the wrecks. Understanding it makes engines more efficient.'),
    'anomaly_plasma_lattice': ('Plasma Lattice',
                               'A frame of ionised filaments in the Ember Nebula that discharges every 12 seconds. Its structure shows '
                               'only in a discharge. It suggests a cheap way to make superconductors from nebular gas.'),
    'anomaly_signal_source': ('The Signal',
                              'Threshold Station\'s comms mast repeats a signal nobody sent: three short tones and a long one, every '
                              'fifteen seconds. Decoded, it points at a gravitational lens near Nyx — Erebus.'),
    'anomaly_strange_object': ('Strange Object',
                               'A smooth, lightless ovoid near the ark Amaranth. When it wakes, time runs slow around it. Its light, '
                               'scanned, shows how to grow photonic crystals without an orbital crystallizer.'),
}

SURVEYS = {
    'derelict_field': ('Transponder echoes (outer belt)', 'nothing more: the observatory alone'),
    'abandoned_station': ('Old beacon (Halcyon)', 'Derelict Salvage research (a flight recorder from the outer belt)'),
    'elysian_derelict': ('Lost ark (Elysian)', 'Station Archives research (the archive of Threshold Station)'),
    'ember_nebula': ('Emission nebula (Obsidian)', 'Station Archives research (the archive of Threshold Station)'),
    'erebus_black_hole': ('Gravitational lens (Nyx)', 'the decoded signal (scan the signal source at Threshold Station)'),
}

FABRICATOR = {
    'energy_cell_salvage': 'An energy cell rebuilt from salvaged components.',
    'upgrade_fuel_pod_salvage': 'A Fuel Pod from salvaged tankage.',
    'station_kit_salvage': 'An Orbital Station Kit from salvage: found an outpost beside a wreck.',
    'nebula_gas_collector': 'Skims nebular gas into Sample Canisters. Works only in the Ember Nebula.',
    'horizon_array': 'Observes Erebus for 15 minutes to record a Singularity Dataset. Works only at Erebus.',
    'suit_radiation_shielding_archive': 'Radiation Shielding for the suit, from the station\'s salvage.',
    'hydroponic_tray_ark': 'Two hydroponic trays, the ark\'s way.',
    'space_ration_ark': 'Four rations from the ark\'s recipes.',
    'energy_cell_nebular': 'Two energy cells charged with nebular gas.',
    'upgrade_efficient_engine_eddy': 'An Efficient Engine tuned with what the gravity eddy taught.',
    'superconductor_plasma': 'Three superconductors grown in nebular plasma.',
    'photonic_crystal_object': 'A photonic crystal grown the strange object\'s way, without an orbital crystallizer.',
    'upgrade_interstellar_drive_singularity': 'An Interstellar Drive built with singularity physics and nebular gas.',
    'upgrade_ion_drive_singularity': 'An Ion Drive with a nebular-gas plasma stage.',
}

HINTS = {
    'deep_space_survey': ('A place in deep space',
                          'The survey found a place that is no planet. It is now in your navigation list as an orbit: an Odyssey '
                          'parks there, a shuttle founds an outpost station with a Station Kit. Bring air, a Helmet Lamp and a '
                          'pickaxe (PDA → Manual → Deep space).'),
    'arrive_derelict_field': ('Outer Belt Graveyard',
                              'Two derelict ships drift here, the freighter Brightwater and the survey ship Lantern. Inside they '
                              'are dark and airless: a Helmet Lamp helps. Near the wrecks your suit tether holds. Read the log '
                              'terminals; look for the flight recorders.'),
    'arrive_abandoned_station': ('Threshold Station',
                                 'An abandoned station: watch for its hazards. A hull breach drags you (sneak to hold on), the '
                                 'reactor leaks radiation (stay outside the inner ring), broken conduits arc (keep 3 blocks away '
                                 'when they crackle). Each warns you first.'),
    'arrive_elysian_derelict': ('The ark Amaranth',
                                'The seed ark that never reached Aurora. Its garden drums are glass; its seed vault is at the stern. '
                                'Something drifts nearby that is not part of the ark.'),
    'arrive_ember_nebula': ('Ember Nebula',
                            'The only place a Nebula Gas Collector works: open space above it, power, and empty Sample Canisters. '
                            'The old rig here still has one.'),
    'arrive_erebus_black_hole': ('Erebus',
                                 'The black hole lies far out toward the east (+X). Red buoys mark the tidal zone: the HUD warns you '
                                 'well before it, and inside the shear pushes you back and hurts. Erebus Watch has a Horizon Array: '
                                 'bring power.'),
    'ship_log': ('Log terminals', 'Wrecks and stations keep their records. Read them: they tell what happened, and often what to '
                                  'look for. Reading ten counts for an advancement; none is required.'),
    'hull_breach': ('Hull breach', 'Air still bleeds through this tear and drags you toward it. Sneak to hold the handrails. A '
                                   'Structural Panel used on the tear seals it for good.'),
    'radiation_leak': ('Radiation leak', 'Within 7 blocks of the cracked core your dose rises fast (Radiation Shielding cuts it). '
                                         'It falls again outside. Get in, get out.'),
    'power_arcs': ('Arcing conduits', 'A broken conduit crackles and glows for a second and a half, then arcs into anyone within 2.5 '
                                      'blocks. Wait at a distance, or take it apart with a pickaxe between arcs.'),
    'anomaly': ('Anomalies', 'Deep space holds phenomena no one has catalogued. Each shows itself in its own way, some only in '
                             'cycles: scan it while it is active. Each one teaches something.'),
    'tidal_zone': ('Tidal zone', 'Beyond the red buoys Erebus\' tides tear at everything: you (or your craft) are pushed back, and '
                                 'on foot it hurts after a few seconds. The HUD tells you how far the line is.'),
}

MESSAGES = {
    'breach_warn': 'Hull breach ahead: air venting.',
    'breach_pull': 'The outflow drags you toward the breach: sneak to hold on.',
    'breach_sealed': 'Breach sealed.',
    'breach_how': 'A Structural Panel would seal this breach.',
    'leak_warn': 'Radiation leak ahead: your dose rises within %s blocks of the core.',
    'leak_dose': 'Radiation leak: your dose is rising. Get clear of the core.',
    'arc_warn': 'The conduit is about to arc: keep %s blocks away.',
    'arc_hit': 'An arc from the conduit hit you.',
    'eddy': 'Something pulls you around in a slow circle.',
    'lattice': 'The plasma lattice is discharging.',
    'lattice_static': 'Static from the lattice makes your suit glow. Harmless.',
    'signal': 'Your suit radio picks up a signal: three short tones, one long.',
    'object': 'Time runs slow around the object.',
    'tidal_warn': 'Tidal stress rising: the tidal zone begins %s blocks ahead (red buoys). Turn back.',
    'tidal_zone': 'TIDAL ZONE: turn back!',
}

LOGS = [
    ('Brightwater — captain\'s log', 'Day 212 out of Saturn. Our course bends and nothing aboard explains it. Navigation says we '
                                     'are being pulled around a point where there is nothing. I have ordered a full burn.'),
    ('Brightwater — crew deck', 'Lifeboat at the port lock. Take only what you can carry. Leave the cargo — the Line can bill us. '
                                'See you on Titan. — B.'),
    ('Brightwater — cargo master', 'Hold B lost its starboard plating in the surge. Three containers went out through the tear. '
                                   'The rest are strapped. Titanium and iridium for the Survey outposts, if anyone still wants it.'),
    ('Lantern — sensor log', 'The gravimeters confirm it: an eddy in spacetime, slow and patient, about a hundred metres across. '
                             'Brightwater did not drift here by accident. Neither, I fear, did we.'),
    ('Lantern — chief scientist', 'Everything we measured is on the flight recorder, with the beacon code of Threshold Station. '
                                  'Whoever finds this: an observatory can follow that code.'),
    ('Lantern — engineer', 'The surge broke our keel. The stern is drifting off. We take the probe tender and go home with '
                           'Brightwater\'s crew. Leave the lights on for them.'),
    ('Amaranth — automated log', 'Drive failure. Course: Elysian, Aurora. Distance remaining: 4 light-hours. Waking the gardeners.'),
    ('Amaranth — sleeper bay', 'Revival complete. Twelve of twelve. The shuttle holds us all. We will go down to the green world '
                               'and wait for the next ship. The vault stays sealed.'),
    ('Amaranth — garden three', 'I kept bay three running on the last cells. If you are reading this, it still grows. Water it '
                                'for me.'),
    ('Amaranth — seed vault', 'Inventory: every crop of Earth, in duplicate. The core holds the genome library. Whoever opens '
                              'this: plant.'),
    ('Threshold — director', 'The Long Survey is over: funding ends with this quarter. We mothball the station. The mast stays '
                             'on; someone should keep listening.'),
    ('Threshold — comms', 'The signal again. Three short, one long, every fifteen seconds, from the direction of Nyx. Nobody sent '
                          'it. Scanning it while it transmits gives a clean decode.'),
    ('Threshold — observatory', 'Spectra of the Ember Nebula beside Obsidian: rich, ionised, collectible. And the ark Amaranth\'s '
                                'last position: adrift above Corvane at Elysian. Both are in the archive.'),
    ('Threshold — reactor', 'Coolant loss, core cracked. The leak is bounded: stay outside the hazard ring, or go in shielded and '
                            'quick. Do not try to move the core.'),
    ('Threshold — power room', 'The conduits still hold charge and arc every few seconds. They warn you — they crackle and glow. '
                               'A pickaxe takes them apart between arcs.'),
    ('Threshold — habitation', 'The ring\'s reserve tank is bleeding through the south wall. Hold the rails going past. A '
                               'structural panel over the tear would seal it.'),
    ('Erebus Watch — first light', 'First light on the photon ring. The disk is brighter than any of us expected. Everything we '
                                   'see from here is bent at least once.'),
    ('Erebus Watch — safety', 'Drone lost past the buoys. The shear starts at the red line and it does not forgive. Stay on this '
                              'side of it — the array works fine from here.'),
    ('Erebus Watch — last log', 'The Horizon Array needs a quarter hour of steady power per reading and two good crystals. We '
                                'leave it for whoever comes next. The batteries are flat. Bring your own.'),
    ('Cinder Rig — foreman', 'The collector skims the nebula\'s gas into canisters: power it, feed it empties, keep its top '
                             'clear. Only works out here.'),
    ('Cinder Rig — deck note', 'The lattice out there sparks every few minutes. The scanner only reads it mid-flash. Do not stand '
                               'inside it when it goes.'),
]

ADVANCEMENTS = {   # id -> (title, description, icon, frame, parent)
    'deep_space': ('Something Out There', 'Complete a deep-space survey with a Deep-Space Observatory, or reach a place in deep space.',
                   'starhaven:flight_recorder', 'task', 'starhaven:saturn'),
    'deep_space_derelict': ('Ghost Ships', 'Reach the Outer Belt Graveyard.', 'starhaven:derelict_hull', 'task', 'starhaven:deep_space'),
    'deep_space_station': ('Threshold', 'Reach the abandoned Threshold Station.', 'starhaven:weathered_panel', 'task', 'starhaven:deep_space'),
    'deep_space_ark': ('The Last Garden', 'Reach the seed ark Amaranth.', 'starhaven:cryo_pod', 'task', 'starhaven:deep_space'),
    'deep_space_nebula': ('Inside the Glow', 'Reach the Ember Nebula.', 'starhaven:ember_rock', 'task', 'starhaven:deep_space'),
    'deep_space_black_hole': ('Event Horizon', 'Reach Erebus, the black hole beside Nyx.', 'starhaven:horizon_array', 'goal',
                              'starhaven:deep_space'),
    'deep_space_logs': ('Ship\'s Records', 'Read ten log terminals in derelicts and stations.', 'starhaven:dead_console', 'goal',
                        'starhaven:deep_space'),
    'deep_space_patch': ('Patch Job', 'Seal a hull breach with a Structural Panel.', 'starhaven:structural_panel', 'task',
                         'starhaven:deep_space_station'),
    'deep_space_gas': ('Harvest of Light', 'Collect nebular gas with a Nebula Gas Collector.', 'starhaven:nebular_gas', 'task',
                       'starhaven:deep_space_nebula'),
    'deep_space_anomalies': ('Uncatalogued', 'Scan all four deep-space anomalies.', 'starhaven:station_archive', 'challenge',
                             'starhaven:deep_space'),
    'deep_space_horizon': ('Staring Into the Dark', 'Complete a Horizon Array observation of Erebus.', 'starhaven:singularity_dataset',
                           'challenge', 'starhaven:deep_space_black_hole'),
}

CHAPTERS = {
    'deep_space': ('Deep space', [
        'Not every place worth reaching is a planet. Deep-Space Observatory surveys find places in open space: derelict ships, an '
        'abandoned station, a nebula, a black hole. None is listed anywhere until you (or your crew) have surveyed it or been '
        'there.',
        'How to find them: build a Deep-Space Observatory in any orbit (or on an airless world) and pick a survey. The first '
        'needs only the observatory and two Photonic Crystals; each later one is unlocked by what you found before — research '
        'samples from the sites and one decoded signal. Surveys need 120 E/t and run only while the observatory is loaded.',
        'How to get there: each place is an orbit in its star system. An Odyssey parks beside the sites; a shuttle founds an '
        'outpost station with a Station Kit (salvage can make one). Within a star system the hop is short.',
        'What to bring: air (everything is vacuum), a Helmet Lamp (the wrecks are dark), a pickaxe (jammed bulkheads, salvage), '
        'Radiation Shielding for the station, power for the machines. Near a site your suit tether holds, as near a station.',
        'Log terminals in the wrecks and stations tell what happened — reading them is never required.']),
    'place_derelict_field': ('Outer Belt Graveyard', [
        'Where: the Sun\'s outer belt, 11 au out (an interplanetary journey from Saturn). Dim sunlight, the dark dwarf world '
        'Morrow below.',
        'What: the bulk freighter Brightwater (bridge, crew deck, two cargo holds — one torn open — engineering) and the survey '
        'ship Lantern (sensor dome, labs; its stern broke off and drifts nearby). Ice and rock drift between them.',
        'Why go: metals and salvage in the cargo holds, the flight recorders (research: Derelict Salvage), and the gravity eddy '
        'that gathered the wrecks — an anomaly to scan.']),
    'place_abandoned_station': ('Threshold Station', [
        'Where: the edge of the Halcyon system, above the banded giant Tarrow.',
        'What: a hub with a comms mast and four arms — an observatory with the station\'s archive, a reactor, a power room and '
        'the habitation ring. The arm to the observatory broke: cross the gap on a spacewalk.',
        'Hazards (each bounded and announced before it acts): a hull breach that drags you (sneak to hold on; a Structural Panel '
        'seals it), a radiation leak around the reactor core (7 blocks), conduits that arc into anyone within 2.5 blocks after '
        'they crackle.',
        'Why go: the Station Archive (research: Station Archives — the deep-space instruments), stores, and the signal on the '
        'mast: scan it while it transmits.']),
    'place_elysian_derelict': ('The ark Amaranth', [
        'Where: the edge of the Elysian system, above the ice giant Corvane.',
        'What: a seed ark that never reached Aurora — the bridge, a sleeper bay of empty cryo pods, three glass garden drums (one '
        'shattered, one still green) and the seed vault at the stern.',
        'Why go: the vault\'s seeds (every crop of Earth) and its core (research: Ark Genetics), and the strange object drifting '
        'nearby.']),
    'place_ember_nebula': ('Ember Nebula', [
        'Where: a short hop from Obsidian. The sky glows ember and rose; dark rock veined with glowing minerals drifts '
        'everywhere.',
        'Why go: nebular gas. A Nebula Gas Collector works only here, under open space: 140 E/t, 30 seconds per empty Sample '
        'Canister. The abandoned Cinder Rig has one, and canisters. Four canisters of gas are the sample of Nebular Chemistry; '
        'two calibrate the survey of Erebus.',
        'The plasma lattice nearby discharges every 12 seconds: scan it mid-flash.']),
    'place_erebus': ('Erebus', [
        'Where: a short hop from Nyx. The black hole fills the eastern sky (+X): an accretion disk, a photon ring, bent stars.',
        'Danger: the tidal zone beyond the line of red buoys (x 320). From x 260 the HUD warns you; inside, the shear pushes you '
        'or your craft back and, on foot, hurts after three seconds. Nothing else here can hurt you.',
        'Why go: the long observation. Erebus Watch has a Horizon Array on its platform, batteries flat: bring 200 E/t and two '
        'Photonic Crystals, and keep it powered and loaded for 15 minutes. The Singularity Dataset is the sample of Singularity '
        'Physics, the late propulsion research.']),
    'deep_space_science': ('Deep space: research and anomalies', [
        'Derelict Salvage (Flight Recorder): energy cells, fuel pods and station kits from salvage; leads to Threshold Station.',
        'Station Archives (Station Archive): Nebula Gas Collector, Horizon Array, Radiation Shielding; leads to the ark and the '
        'nebula.',
        'Ark Genetics (Ark Seed Core): hydroponics and rations at a better rate.',
        'Nebular Chemistry (4 Nebular Gas): energy cells from gas. Singularity Physics (Singularity Dataset): the late drives.',
        'Anomalies (scan them): the gravity eddy (always), the plasma lattice (mid-discharge), the signal (while it transmits), the '
        'strange object (while awake). Each unlocks something; the signal unlocks the survey of Erebus.']),
}


def lang():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    keys = {'itemGroup.starhaven.deep_space': 'Starhaven: Deep Space'}
    for pid, (name, desc) in PLACES.items():
        keys[f'planet.starhaven.{pid}'] = name
        keys[f'planet.starhaven.{pid}.desc'] = desc
        keys[f'biome.starhaven.{pid}'] = name
    for b, (name, tip) in BLOCKS.items():
        keys[f'block.starhaven.{b}'] = name
        if tip:
            keys[f'tooltip.starhaven.{b}'] = tip
    for i, (name, tip) in ITEMS.items():
        keys[f'item.starhaven.{i}'] = name
        keys[f'tooltip.starhaven.{i}'] = tip
    for m, sts in STATUS.items():
        for s, t in sts.items():
            keys[f'status.starhaven.{m}.{s}'] = t
        i, o, e = SCREENS[m]
        keys[f'screen.starhaven.{m}.in'] = i
        keys[f'screen.starhaven.{m}.out'] = o
        keys[f'screen.starhaven.{m}.extra'] = e
    for r, (name, desc, unlocks) in RESEARCH.items():
        keys[f'research.starhaven.{r}'] = name
        keys[f'research.starhaven.{r}.desc'] = desc
        keys[f'research.starhaven.{r}.unlocks'] = unlocks
    for d, (name, text) in DISCOVERIES.items():
        keys[f'discovery.starhaven.{d}'] = name
        keys[f'discovery.starhaven.{d}.text'] = text
    for sid, (title, needs) in SURVEYS.items():
        keys[f'survey.starhaven.{sid}'] = title
        keys[f'survey.starhaven.needs.{sid}'] = needs
    for rid, desc in FABRICATOR.items():
        keys[f'fabricator.starhaven.desc.{rid}'] = desc
    for h, (title, text) in HINTS.items():
        keys[f'hint.starhaven.{h}.title'] = title
        keys[f'hint.starhaven.{h}.text'] = text
    for m, t in MESSAGES.items():
        keys[f'message.starhaven.deep.{m}'] = t
    for n, (title, text) in enumerate(LOGS):
        keys[f'log.starhaven.deep.{n}.title'] = title
        keys[f'log.starhaven.deep.{n}.text'] = text
    for a, (title, desc, *_rest) in ADVANCEMENTS.items():
        keys[f'advancements.starhaven.{a}.title'] = title
        keys[f'advancements.starhaven.{a}.description'] = desc
    data.update(keys)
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
    return len(keys) + 2 * len(CHAPTERS)


def advancements():
    for aid, (_t, _d, icon, frame, parent) in ADVANCEMENTS.items():
        write(os.path.join(DATA, 'advancement', f'{aid}.json'), {
            'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{aid}.title'},
                        'description': {'translate': f'advancements.starhaven.{aid}.description'},
                        'frame': frame, 'show_toast': True, 'announce_to_chat': frame != 'task'},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': parent})


def main():
    assert len(LOGS) == 21, len(LOGS)
    n = lang()
    advancements()
    print(f'Deep space: {n} text entries, {len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} handbook chapters, {len(LOGS)} logs')


if __name__ == '__main__':
    main()
