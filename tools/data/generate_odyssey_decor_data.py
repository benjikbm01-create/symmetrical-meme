#!/usr/bin/env python3
"""Odyssey decor (Stage 6, workstream O-art): loot tables, block tags and all English text.

Run:  python3 tools/data/generate_odyssey_decor_data.py

Merges into the shared files idempotently: en_us.json keeps its existing order (new keys are appended, existing keys
updated in place) and tags only gain values. Room names come from tools/art/generate_odyssey.py (the deck plan) so the
deck map and the signs use the same words as the docs.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'art'))
import generate_odyssey  # noqa: E402

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
DATA = os.path.join(ROOT, 'src/main/resources/data')

# id -> (name, tooltip, fabricator description); None description = not made in the Fabricator (protected structure)
BLOCKS = {
    'odyssey_hull': ('Odyssey Hull', 'The flagship\'s pressure hull. Part of the ship: it cannot be broken.', None),
    'odyssey_deck': ('Odyssey Deck', 'The flagship\'s deck. It carries the ship\'s power and air: any machine standing on '
                     'it joins the ship\'s grids. Part of the ship: it cannot be broken.', None),
    'odyssey_hangar_field': ('Hangar Field', 'A containment field over the hangar bays. Spacecraft pass through it; people on '
                             'foot cannot. Part of the ship: it cannot be broken.', None),
    'odyssey_viewport': ('Odyssey Viewport', 'The flagship\'s window glass. Part of the ship: it cannot be broken.', None),
    'odyssey_wall_panel': ('Odyssey Wall Panel', 'Clean white wall panelling in the flagship\'s style.',
                           'White wall panelling, eight at a time.'),
    'odyssey_wall_panel_dark': ('Odyssey Service Panel', 'Graphite panelling for workshops and machine rooms.',
                                'Graphite service panelling, eight at a time.'),
    'odyssey_wainscot': ('Odyssey Wainscot', 'Wall panel with the flagship\'s navy band and teal pinstripe: use it as the '
                         'bottom row of a wall.', 'The corridor wainscot, eight at a time.'),
    'odyssey_floor_tile': ('Odyssey Floor Tile', 'Warm pale tiles for living areas.', 'Living-area floor tiles, eight at a time.'),
    'odyssey_floor_grate': ('Odyssey Floor Grate', 'Industrial grating for engine rooms and stores.', 'Steel grating, eight at a time.'),
    'odyssey_carpet': ('Odyssey Carpet', 'Navy carpet with a woven teal pattern, as in the crew quarters.', 'Four blocks of carpet.'),
    'odyssey_vent': ('Odyssey Vent', 'A ventilation grille (decorative).', 'Wall vents, four at a time.'),
    'odyssey_frame': ('Odyssey Door Frame', 'White trim with a teal edge: frame doorways and screens with it.', 'Door-frame trim, four at a time.'),
    'odyssey_ceiling_light': ('Odyssey Light Panel', 'A bright flush light panel for ceilings and walls.', 'Four flush light panels.'),
    'odyssey_light_strip': ('Odyssey Light Strip', 'A warm wall light. Place it against a wall.', 'Four warm wall light strips.'),
    'odyssey_tank': ('Odyssey Reservoir', 'A water reservoir with a sight glass (decorative: it stores nothing).', 'A decorative reservoir tank.'),
    'odyssey_beam': ('Odyssey Beam', 'A structural beam. Place it upright, or along a wall or ceiling.', 'Four structural beams.'),
    'odyssey_conduit': ('Odyssey Conduit', 'A bundle of coolant, power and air lines. It carries power and oxygen like a '
                        'cable and a pipe: use it to join machines to the ship\'s deck.', 'Four conduit sections (carry power and oxygen).'),
    'odyssey_counter': ('Odyssey Counter', 'A galley or workshop counter with drawers (decorative).', 'A counter with drawers.'),
    'odyssey_console': ('Station Console', 'A crew station display. Right-click for a status line.', 'A crew station console.'),
    'odyssey_sofa': ('Odyssey Sofa', 'Right-click to sit. Place several side by side for a long sofa.', 'One sofa seat.'),
    'odyssey_captain_chair': ('Captain\'s Chair', 'The command chair. Right-click to sit.', 'A command chair with armrest controls.'),
    'odyssey_railing': ('Odyssey Railing', 'A safety rail along the far edge of its block: nobody walks off a catwalk.',
                        'Six safety railings.'),
    'odyssey_sign': ('Room Sign', 'Right-click to read the room\'s name; sneak + right-click to change the symbol.',
                     'Four room signs (eighteen symbols).'),
    'odyssey_arrow_sign': ('Direction Sign', 'An arrow. Sneak + right-click to turn it.', 'Four direction signs.'),
    'deck_map_terminal': ('Deck-Map Terminal', 'Right-click to see the ship\'s deck plan with a "you are here" marker. Aboard '
                          'the Odyssey it shows both decks.', 'A deck-map terminal.'),
}

SIGNS = {
    'bridge': 'Bridge', 'navigation': 'Navigation', 'comms': 'Communications', 'lab': 'Science Lab', 'medical': 'Medical Bay',
    'quarters': 'Crew Quarters', 'galley': 'Common Room & Galley', 'observation': 'Observation Lounge',
    'engineering': 'Engineering', 'reactor': 'Reactor & Main Power', 'life_support': 'Life Support', 'fuel': 'Fuel Storage',
    'cargo': 'Cargo Bay', 'workshop': 'Fabrication Workshop', 'hydroponics': 'Hydroponics', 'hangar': 'Hangar',
    'airlock': 'Airlock', 'elevator': 'Lift (Elevator Pads)',
}

ROOM_INFO = {
    'embarkation': 'Board here. Airlock hatches on both sides; suit racks and refill stations.',
    'cargo': 'Lockers in aisles and crates: the ship\'s hold.',
    'central_hall': 'Stairs and a lift to the upper deck.',
    'workshop': 'Fabricators, lab benches and spare-part lockers.',
    'hydroponics': 'Hydroponic trays under grow lights: food for the crew.',
    'corridor_lower': 'Main corridor, lower deck.',
    'life_support': 'Oxygen generators, reservoirs and the ship\'s air.',
    'vehicle_bay': 'Charging pads for rover, exosuit and submersible; garage console.',
    'fuel': 'Fuel tanks; they also feed Bay 1.',
    'hangar_prep': 'Suit racks, refill stations, battery banks and stores.',
    'hangar': 'Three bays under the open hangar field: one large (up to the Condor), two small.',
    'reactor': 'The reactor core and the main battery banks.',
    'engineering': 'Drive cores, conduits and the engineering catwalk.',
    'bridge': 'Helm, navigation and communications positions, the captain\'s chair.',
    'navigation': 'The holo table and chart consoles.',
    'forward_hall': 'Stairs and a lift to the lower deck.',
    'comms': 'Communications consoles.',
    'lab': 'Research stations and lab benches.',
    'corridor_upper': 'Main corridor, upper deck.',
    'medical': 'Medical beds, a refill station and supplies.',
    'observation': 'Panoramic windows, a glass dome and a view down into the hangar.',
    'quarters_starboard': 'Six crew berths, each with a bunk, a locker and a window.',
    'quarters_port': 'Six crew berths, each with a bunk, a locker and a window.',
    'gallery_starboard': 'The starboard gallery overlooks the hangar.',
    'gallery_port': 'The port gallery overlooks the hangar.',
    'galley': 'Kitchen, dining tables and a lounge corner.',
}

TEXT = {
    'message.starhaven.odyssey_console': 'Station console: all systems nominal. (Decorative; the helm and engineering consoles run the ship.)',
    'message.starhaven.odyssey_sign': '%s',
    'message.starhaven.odyssey_sign_changed': 'Sign now shows: %s',
    'message.starhaven.odyssey_arrow_sign': 'Sneak + right-click to turn the arrow.',
    'gui.starhaven.deck_map.title': 'Deck Map',
    'gui.starhaven.deck_map.lower': 'Lower deck',
    'gui.starhaven.deck_map.upper': 'Upper deck',
    'gui.starhaven.deck_map.you_are_here': 'You are here',
    'gui.starhaven.deck_map.hint': 'Bow at the top. Click a deck to switch; hover a room for what it holds.',
    'gui.starhaven.deck_map.legend': 'Green rings: lifts (jump to go up, sneak to go down). Grey ramps: stairs.',
    'gui.starhaven.deck_map.not_aboard': 'You are not aboard an Odyssey: this is the flagship\'s standard plan.',
}


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2, ensure_ascii=False)
        f.write('\n')


def add_tag(path, values):
    tag = {'replace': False, 'values': []}
    if os.path.exists(path):
        with open(path) as f:
            tag = json.load(f)
    for v in values:
        if v not in tag['values']:
            tag['values'].append(v)
    write(path, tag)


def main():
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path) as f:
        lang = json.load(f)
    entries = {}
    for bid, (name, tip, desc) in BLOCKS.items():
        entries[f'block.starhaven.{bid}'] = name
        entries[f'tooltip.starhaven.{bid}'] = tip
        if desc:
            entries[f'fabricator.starhaven.desc.{bid}'] = desc
            write(os.path.join(DATA, 'starhaven', 'loot_table', 'blocks', bid + '.json'), {
                'type': 'minecraft:block',
                'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [{'type': 'minecraft:item', 'name': f'starhaven:{bid}'}],
                           'conditions': [{'condition': 'minecraft:survives_explosion'}]}]})
    for sid, name in SIGNS.items():
        entries[f'odyssey.starhaven.sign.{sid}'] = name
    for rid, name in generate_odyssey.ROOM_NAMES.items():
        entries[f'odyssey.starhaven.room.{rid}'] = name
        entries[f'odyssey.starhaven.room.{rid}.info'] = ROOM_INFO[rid]
    entries.update(TEXT)
    lang.update(entries)
    write(lang_path, lang)
    obtainable = [f'starhaven:{b}' for b, v in BLOCKS.items() if v[2]]
    add_tag(os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), obtainable)
    for tag in ('power_conductors', 'oxygen_conductors'):
        add_tag(os.path.join(DATA, 'starhaven', 'tags', 'block', tag + '.json'), ['starhaven:odyssey_deck', 'starhaven:odyssey_conduit'])
    print(f'{len(entries)} text entries, {len(obtainable)} loot tables')


if __name__ == '__main__':
    main()
