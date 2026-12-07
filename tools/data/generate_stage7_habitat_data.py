#!/usr/bin/env python3
"""Stage 7H data (workstream 7H, habitats and orbital stations): every English text of the construction blocks, the
furniture, the room/station screen, environmental events and the Odyssey's lighting; loot tables; block tags (airtight
blocks, the room-purpose tags, power/oxygen conductors, pickaxe); three advancements; four PDA handbook chapters (merged
into tools/data/handbook_en.json and assets/starhaven/handbook.json); the hints.

Run: python3 tools/data/generate_stage7_habitat_data.py      (idempotent; only adds/updates Stage 7H keys and files)
Art and models: tools/art/generate_stage7_habitats.py.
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

CONSTRUCTION = ['hull_panel', 'floor_panel', 'ceiling_panel', 'structural_frame', 'pressure_window', 'airlock_hatch',
                'atmosphere_controller']
FURNITURE = ['storage_cabinet', 'science_desk', 'display_case']
BLOCKS = CONSTRUCTION + FURNITURE
# blocks that join power and oxygen networks like the prefab hull does
CONDUCTORS = ['hull_panel', 'floor_panel', 'ceiling_panel', 'structural_frame', 'pressure_window', 'atmosphere_controller']


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


S = 'screen.starhaven.habitat.'

LANG_KEYS = {
    # ---- names, tooltips, blueprint descriptions
    'block.starhaven.hull_panel': 'Hull Panel',
    'tooltip.starhaven.hull_panel': 'Airtight wall block for rooms you build yourself. Carries power and oxygen between '
        'the machines it touches, like habitat hull.',
    'fabricator.starhaven.desc.hull_panel': 'Airtight white wall panels for hand-built rooms (8). Carry power and oxygen.',
    'block.starhaven.floor_panel': 'Floor Panel',
    'tooltip.starhaven.floor_panel': 'Airtight deck plating. Carries power and oxygen.',
    'fabricator.starhaven.desc.floor_panel': 'Airtight grey deck plating for hand-built rooms (8).',
    'block.starhaven.ceiling_panel': 'Ceiling Panel',
    'tooltip.starhaven.ceiling_panel': 'Airtight ceiling light. Use it empty-handed to switch the light on or off.',
    'fabricator.starhaven.desc.ceiling_panel': 'Airtight ceiling lights (4), switched by hand.',
    'block.starhaven.structural_frame': 'Structural Frame',
    'tooltip.starhaven.structural_frame': 'Airtight beam: stand it upright as a pillar or lay it along a wall or roof. '
        'Carries power and oxygen.',
    'fabricator.starhaven.desc.structural_frame': 'Airtight beams and pillars (4) for corners, supports and roof edges.',
    'block.starhaven.pressure_window': 'Pressure Window',
    'tooltip.starhaven.pressure_window': 'Airtight glass in a steel frame. Windows side by side join into one pane with '
        'the frame around the outside.',
    'fabricator.starhaven.desc.pressure_window': 'Airtight framed windows (4) that join into large panes. Count toward '
        'an observation deck.',
    'block.starhaven.airlock_hatch': 'Airlock Hatch',
    'tooltip.starhaven.airlock_hatch': 'Airtight while closed, open by hand. Two hatches with a small chamber between '
        'them make an airlock: only the room behind an open hatch loses air.',
    'fabricator.starhaven.desc.airlock_hatch': 'A two-block pressure door for hand-built rooms: airtight when closed.',
    'block.starhaven.atmosphere_controller': 'Atmosphere Controller',
    'tooltip.starhaven.atmosphere_controller': 'Build it into the wall of a closed room, screen facing in: it makes the '
        'room a habitat (2 to 2,048 blocks of air, 10 O₂ each) and shows the way to any gap. Air comes from an Oxygen '
        'Distributor or pipes as in any habitat.',
    'fabricator.starhaven.desc.atmosphere_controller': 'Turns any closed room you build into a habitat, finds leaks and '
        'shows what the room is for.',
    'block.starhaven.storage_cabinet': 'Storage Cabinet',
    'tooltip.starhaven.storage_cabinet': '18 slots. Counts as storage for living quarters and workshops.',
    'fabricator.starhaven.desc.storage_cabinet': 'A low steel cabinet with 18 slots and a worktop.',
    'block.starhaven.science_desk': 'Science Desk',
    'tooltip.starhaven.science_desk': 'Use it to see what the room is for, how it is protected and what is in reach. '
        'Beside a Research Station it makes the room a laboratory.',
    'fabricator.starhaven.desc.science_desk': 'A desk console: shows the room\'s purposes and protection; makes a '
        'laboratory with a Research Station.',
    'block.starhaven.display_case': 'Display Case',
    'tooltip.starhaven.display_case': 'Shows one item turning under a light. Use it with an item to put it in, '
        'empty-handed to take it out.',
    'fabricator.starhaven.desc.display_case': 'A lit glass case for one item: a sample, a trophy, a keepsake.',
    'module.starhaven.sealed_room': 'Hand-built Room',

    # ---- the controller's status (use, screen)
    'status.starhaven.room.checking': 'Checking the room…',
    'status.starhaven.room.sealed': 'Sealed: %s blocks of air, %s / %s O₂ (%s).',
    'status.starhaven.room.open': 'Not sealed: the air escapes near %s, %s, %s. Show leak draws the way out.',
    'status.starhaven.room.open_far': 'Not sealed: the room is open to the outside, or bigger than 2,048 blocks of air '
        'or 40 blocks across.',
    'status.starhaven.room.too_small': 'Too small: a room needs at least 2 blocks of air.',
    'status.starhaven.room.blocked': 'Blocked: the screen side must face into the room\'s air, not into a wall or a '
        'prefab module.',
    'status.starhaven.room.unloaded': 'Part of the room is in an area that is not loaded: waiting.',
    'status.starhaven.room.vessel': 'Aboard a vessel: its interior keeps its own air. No controller is needed here.',
    'status.starhaven.room.crushed': 'Crushed: this world\'s pressure needs Habitat Pressure Plating fitted to the '
        'room (use it on a wall) before it holds air.',
    'habitat.starhaven.status.unsealed': 'not sealed',
    'message.starhaven.room_leaking': 'Room losing air! The gap is near %s, %s, %s: close it or shut the hatch.',
    'builder.starhaven.hand_built': 'A hand-built room: change it by building, not with the Habitat Builder.',
    'message.starhaven.quarters_rest': 'Rested in your quarters: fully healed.',

    # ---- the room / station screen (Atmosphere Controller, Science Desk)
    S + 'title': 'Room and Station',
    S + 'air_label': 'Air',
    S + 'show_leak': 'Show leak',
    S + 'purposes': 'What this room is for',
    S + 'purpose_line': '%s — %s',
    S + 'protect': 'Protection',
    S + 'services': 'Services nearby',
    S + 'station': 'Station: %s',
    S + 'in_orbit': 'In orbit',
    S + 'on_surface': 'On the surface',
    S + 'air': '%s / %s O₂ (%s%%)',
    S + 'room_size': '%1$s blocks of air (%3$s × %4$s × %5$s inside); holds %2$s O₂',
    S + 'module': '%s; holds %s O₂',
    S + 'joined': '%s modules and rooms joined into one habitat',
    S + 'people': '%s people inside',
    S + 'people_one': '1 person inside',
    S + 'chip_open': 'NO ROOM',
    S + 'no_air': 'No sealed room here',
    S + 'vessel_rooms': 'Aboard a vessel, rooms give no bonuses: that is what bases and stations are for.',
    S + 'purpose.living': 'Living quarters',
    S + 'purpose.research': 'Laboratory',
    S + 'purpose.workshop': 'Workshop',
    S + 'purpose.greenhouse': 'Greenhouse',
    S + 'purpose.observation': 'Observation deck',
    S + 'need.living': 'bunk or bed %1$s/1 · seat %2$s/1 · cabinet or locker %3$s/1',
    S + 'need.research': 'Research Station %1$s/1 · Science Desk, Lab Bench or Telescope %2$s/1',
    S + 'need.workshop': 'Fabricator or Auto-Fabricator %1$s/1 · storage %2$s/1',
    S + 'need.greenhouse': 'Hydroponic Trays or farmland %1$s/4',
    S + 'need.observation': 'windows %1$s/%2$s (a quarter of the walls)',
    S + 'gives.living': 'Resting on a bunk here heals you fully and gives a short Regeneration.',
    S + 'gives.research': 'Research Stations here work 1.5 × as fast (twice as fast in orbit).',
    S + 'gives.research_orbit': 'Research Stations here work twice as fast (in orbit).',
    S + 'gives.workshop': 'Auto-Fabricators here finish a run in 6 s instead of 8. Within 12 blocks of a Docking Port it '
        'is a repair bay for the craft docked there.',
    S + 'gives.greenhouse': 'Plants on Hydroponic Trays here grow faster.',
    S + 'gives.observation': 'A Telescope here observes through the windows, roof or not.',
    S + 'events_off': 'Environmental events are switched off on this server.',
    S + 'event_now.warning': '%s in %s s: take shelter!',
    S + 'event_now.active': '%s: %s s left. Stay sheltered.',
    S + 'event_next': 'No event due: the next one is at least %s min away (the clock runs only while someone is here).',
    S + 'flare_power': 'Solar flares: harmless to people, but solar panels trip off for 90 s. Keep batteries charged.',
    S + 'meteor_roofed': 'Meteors: a sealed room is a roof. Safe inside.',
    S + 'meteor_open': 'Meteors: no sealed room here. Get under a roof when a shower is announced.',
    S + 'dust_storms': 'Mars dust storms: solar output drops. Keep batteries or a generator.',
    S + 'pressure_ok': 'Crushing pressure: Pressure Plating fitted.',
    S + 'pressure_missing': 'Crushing pressure: fit Habitat Pressure Plating or the room holds no air.',
    # belts_lined / belts_unlined: removed with radiation (DECISIONS 110)
    S + 'backup_power': 'Backup power: %s E stored on this grid.',
    S + 'no_backup_power': 'Little stored power: batteries keep the base running through flares and storms.',
    S + 'o2_reserve': 'Oxygen reserve: %s O₂ in tanks (%s × the habitat\'s air).',
    S + 'no_o2_reserve': 'Oxygen reserve low: %s O₂ in tanks. Aim for half the habitat\'s air or more.',
    S + 'dock': 'Docking Port “%s”: %s fuel in its tanks.',
    S + 'repair_bay': '“%s” is a repair bay: docked craft are slowly mended (2,500 E per 1%%).',
    S + 'no_repair_bay': '“%s”: a workshop room within 12 blocks would make it a repair bay.',
    S + 'no_dock': 'No Docking Port nearby.',
    S + 'orbit_note': 'In orbit, laboratories work twice as fast.',
    'narration.starhaven.ui.info': 'note',

    # ---- environmental events
    'gamerule.starhavenEnvironmentalEvents': 'Starhaven: environmental events (solar flares, meteor showers, Mars dust storms)',
    'event.starhaven.solar_flare': 'Solar flare',
    'event.starhaven.meteor_shower': 'Meteor shower',
    'message.starhaven.event.solar_flare.warning': 'Solar flare in %s seconds: solar panels will trip off while it lasts. '
        'Make sure your batteries are charged.',
    'message.starhaven.event.solar_flare.start': 'Solar flare! Solar panels are off until it passes.',
    'message.starhaven.event.solar_flare.end': 'The solar flare has passed.',
    # solar_flare.exposed: a flare harms nobody since radiation was removed (DECISIONS 113)
    'message.starhaven.event.meteor_shower.warning': 'Meteor shower in %s seconds: get under any roof, into a habitat or '
        'a vehicle.',
    'message.starhaven.event.meteor_shower.start': 'Meteor shower! Keep a roof over your head.',
    'message.starhaven.event.meteor_shower.end': 'The meteor shower has passed.',
    'hud.starhaven.event.solar_flare.warning': 'SOLAR FLARE IN %s s — solar panels will trip off',
    'hud.starhaven.event.solar_flare.active': 'SOLAR FLARE — %s s left, solar panels off',
    'hud.starhaven.event.meteor_shower.warning': 'METEOR SHOWER IN %s s — get under a roof',
    'hud.starhaven.event.meteor_shower.active': 'METEOR SHOWER — %s s left, stay under a roof',

    # ---- the Odyssey's lighting (owner or captain, Roles page)
    'odyssey.starhaven.look.head': 'Ship lighting',
    'odyssey.starhaven.look.line': '%s: %s',
    'odyssey.starhaven.look.next': 'Next colour',
    'odyssey.starhaven.look.set': '%s lighting set to %s.',
    'odyssey.starhaven.look.zone.cabin': 'Decks and bridge',
    'odyssey.starhaven.look.zone.hangar': 'Hangar and bays',
    'odyssey.starhaven.look.zone.berths': 'Crew quarters',
    'odyssey.starhaven.look.theme.white': 'White',
    'odyssey.starhaven.look.theme.warm': 'Warm',
    'odyssey.starhaven.look.theme.cool': 'Cool blue',
    'odyssey.starhaven.look.theme.amber': 'Amber',
    'odyssey.starhaven.look.theme.green': 'Green',
    'odyssey.starhaven.look.theme.violet': 'Violet',

    # ---- hints
    'hint.starhaven.atmosphere_controller.title': 'Rooms of any shape',
    'hint.starhaven.atmosphere_controller.text': 'Close a room on every side: walls, floor and roof (any full block, '
        'glass, Pressure Windows, a closed Airlock Hatch). Put the Atmosphere Controller in a wall, screen facing in. It '
        'checks the room by itself; if air escapes, Show leak draws the way to the gap. Give it air like any habitat: an '
        'Oxygen Distributor on an oxygen network.',
    'hint.starhaven.room_purposes.title': 'Rooms with a purpose',
    'hint.starhaven.room_purposes.text': 'What you put in a sealed room gives it a use: a bunk, a seat and a cabinet make '
        'living quarters; a Research Station with a Science Desk a laboratory; a Fabricator with storage a workshop (a '
        'repair bay beside a Docking Port); four Hydroponic Trays a greenhouse; many windows an observation deck.',
    'hint.starhaven.solar_flare.title': 'Solar flare warning',
    'hint.starhaven.solar_flare.text': 'A solar flare harms nobody, but solar panels trip off for 90 seconds while it '
        'lasts. Keep batteries charged so the base keeps running.',
    'hint.starhaven.meteor_shower.title': 'Meteor shower warning',
    'hint.starhaven.meteor_shower.text': 'Small meteors strike open ground for a minute. Anything with a roof is safe: a '
        'habitat, a vehicle, a cave, a ledge. Meteors never break blocks and sometimes leave iron behind.',

    # ---- advancements
    'advancements.starhaven.hand_built_room.title': 'Four Walls and Air',
    'advancements.starhaven.hand_built_room.description': 'Seal a room you built yourself with an Atmosphere Controller.',
    'advancements.starhaven.weathered_solar_flare.title': 'Behind the Shield',
    'advancements.starhaven.weathered_solar_flare.description': 'Live through a solar flare.',
    'advancements.starhaven.weathered_meteor_shower.title': 'Shooting Stars',
    'advancements.starhaven.weathered_meteor_shower.description': 'Live through a meteor shower.',
}

CHAPTERS = {
    'hand_built_rooms': ('Hand-built rooms', [
        'Besides the Habitat Builder\'s modules, any room you build from blocks can hold air. Close it on every side: '
        'walls, floor and roof of full blocks, glass or Pressure Windows, and Airlock Hatches (airtight while closed; '
        'iron doors and trapdoors also seal). Leaves never seal.',
        'Build the Atmosphere Controller into a wall with its screen facing in. It checks the room every two seconds and '
        'at once when a block nearby changes: up to 2,048 blocks of air and 40 blocks across, 10 O₂ per block. When '
        'the room is open, Show leak on its screen (or using it) draws a trail of dust from the controller to the gap.',
        'The room is then a habitat like any other: an Oxygen Distributor on an oxygen network fills it, it joins prefab '
        'modules whose open ports touch its air, and Habitat Plating fits to it (use the plating on a wall). Hull, '
        'Floor and Ceiling Panels, Structural Frames, Pressure Windows and the controller carry power and oxygen.',
        'An airlock is simply two hatches with a small chamber between them: opening the outer hatch empties only the '
        'chamber. Rooms aboard a vessel need no controller; the ship keeps its own air.']),
    'station_purposes': ('Rooms with a purpose', [
        'A sealed room (hand-built or a prefab module) gets a purpose from what is in it. The Atmosphere Controller and '
        'the Science Desk list each purpose, what is missing and what it gives.',
        'Living quarters (bunk or bed, a seat, a cabinet or locker): resting on the bunk heals you fully. Laboratory '
        '(Research Station with a Science Desk, Lab Bench or Telescope): research 1.5 × as fast, twice as fast in orbit. '
        'Workshop (Fabricator or Auto-Fabricator with storage): Auto-Fabricator runs take 6 s instead of 8.',
        'Repair bay: a workshop within 12 blocks of a Docking Port mends the hull of the Skylark or vessel docked there, '
        '1% every 5 seconds for 2,500 E from the port\'s grid. It only restores flight wear, and nothing needs it: a '
        'Shipyard overhaul still works.',
        'Greenhouse (four Hydroponic Trays or farmland): plants grow faster. Observation deck (windows in a quarter of '
        'the walls, at least 12): a Telescope inside works through the windows even under a roof.',
        'These are why bases and stations are worth building: the same rooms aboard a vessel give no bonus.']),
    'environmental_events': ('Solar flares and meteor showers', [
        'On the Moon, Mercury, in the asteroid belt and in Earth, lunar and Mars orbit (flares also on Mars), now and '
        'then something happens: never before half an hour spent there, then every 45 to 90 minutes of presence. Clocks '
        'only run while someone is in that world.',
        'Solar flare: a banner and a chat warning one minute ahead. For 90 seconds solar panels trip off; the flare '
        'harms nobody, so batteries are all the preparation it needs.',
        'Meteor shower (not on Mars, its air burns them up): 90 seconds\' warning, then a minute of small meteors '
        'striking open ground near anyone under the open sky. Any roof is enough. Meteors never break blocks, never land '
        'on a habitat and sometimes leave iron nuggets.',
        'Mars dust storms are the third weather of the system (see Dust storms). Bases are never damaged by any of '
        'this: preparation is a roof, batteries and an oxygen reserve. The Atmosphere Controller\'s screen shows each '
        'protection. Server operators can switch all three off with the game rule starhavenEnvironmentalEvents.']),
    'odyssey_look': ('Odyssey lighting', [
        'The Odyssey\'s owner or captain can colour its lights: Roles page, Ship lighting. Decks and bridge, the hangar '
        'and the crew quarters each take one of six colours (white, warm, cool blue, amber, green, violet). Everyone '
        'aboard sees the same ship.']),
}

SIMPLE_TAGS = {
    'airtight': ['starhaven:' + b for b in ['hull_panel', 'floor_panel', 'ceiling_panel', 'structural_frame',
                                            'pressure_window', 'atmosphere_controller',
                                            # wall-mounted power blocks that were full cubes before their shaped
                                            # models (b01/b02): a room sealed with one stays sealed
                                            'battery', 'battery_bank', 'fuel_cell_generator',
                                            # the same for the oxygen blocks of batch b03
                                            'oxygen_storage_tank', 'large_oxygen_storage_tank', 'oxygen_distributor',
                                            'oxygen_refill_station']],
    'airtight_when_closed': ['starhaven:airlock_hatch', 'minecraft:iron_door', 'minecraft:iron_trapdoor'],
    'not_airtight': ['#minecraft:leaves'],
    'room/rest': ['starhaven:bunk', '#minecraft:beds'],
    'room/seating': ['starhaven:chair', 'starhaven:odyssey_sofa', 'starhaven:odyssey_captain_chair'],
    'room/storage': ['starhaven:storage_cabinet', 'starhaven:locker', 'starhaven:equipment_rack', 'starhaven:storage_vault',
                     'minecraft:chest', 'minecraft:barrel', 'minecraft:trapped_chest'],
    'room/research_core': ['starhaven:research_station'],
    'room/research_aid': ['starhaven:science_desk', 'starhaven:lab_bench', 'starhaven:telescope'],
    'room/workshop_core': ['starhaven:fabricator', 'starhaven:auto_fabricator'],
    'room/growing': ['starhaven:hydroponic_tray', 'minecraft:farmland'],
    'room/window': ['starhaven:pressure_window', 'starhaven:habitat_window', 'starhaven:habitat_glass', '#minecraft:impermeable'],
}

ADVANCEMENTS = {
    'hand_built_room': ('atmosphere_controller', 'starhaven:ls_sealed'),
    'weathered_solar_flare': ('pressure_window', 'starhaven:moon'),
    'weathered_meteor_shower': ('hull_panel', 'starhaven:moon'),
}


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


def door_drop(name):
    """A two-block door drops from its lower half only."""
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0,
            'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{name}', 'conditions': [
                {'condition': 'minecraft:block_state_property', 'block': f'starhaven:{name}', 'properties': {'half': 'lower'}}]}],
            'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def data_files():
    for b in BLOCKS:
        write(os.path.join(DATA, 'loot_table/blocks', b + '.json'), door_drop(b) if b == 'airlock_hatch' else simple_drop(b))
    merge_tag(os.path.join(DATA, 'tags/block/power_conductors.json'), ['starhaven:' + b for b in CONDUCTORS])
    merge_tag(os.path.join(DATA, 'tags/block/oxygen_conductors.json'), ['starhaven:' + b for b in CONDUCTORS])
    merge_tag(os.path.join(RES, 'data/minecraft/tags/block/mineable/pickaxe.json'), ['starhaven:' + b for b in BLOCKS])
    for name, values in SIMPLE_TAGS.items():
        write(os.path.join(DATA, 'tags/block', name + '.json'), {'replace': False, 'values': values})
    for aid, (icon, parent) in ADVANCEMENTS.items():
        write(os.path.join(DATA, 'advancement', aid + '.json'), {
            'display': {'icon': {'id': 'starhaven:' + icon},
                        'title': {'translate': f'advancements.starhaven.{aid}.title'},
                        'description': {'translate': f'advancements.starhaven.{aid}.description'},
                        'frame': 'task', 'show_toast': True, 'announce_to_chat': False},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}}, 'parent': parent})


def main():
    n = lang()
    data_files()
    print(f'Stage 7H habitat data: {n} text entries, {len(BLOCKS)} loot tables, {len(SIMPLE_TAGS) + 3} tags, '
          f'{len(ADVANCEMENTS)} advancements, {len(CHAPTERS)} handbook chapters')


if __name__ == '__main__':
    main()
