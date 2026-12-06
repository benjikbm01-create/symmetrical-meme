#!/usr/bin/env python3
"""Stage 7 GUI (workstream 7B-gui-pilot): every English text of the shared screen framework (narration words) and of
the redesigned pilot screens (Oxygen Generator, Fabricator, Navigation), merged into assets/starhaven/lang/en_us.json.

Keys ending in ``.short`` are the shorter variants the framework uses when the full text does not fit its box
(docs/STAGE7_GUI.md, fit order: wrap -> short variant -> "…" + tooltip).

Run: python3 tools/data/generate_stage7_gui_data.py      (idempotent; only adds/updates these keys)
Sprites: tools/art/generate_gui.py.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')

N = 'narration.starhaven.ui.'
O = 'screen.starhaven.ui.oxygen.'
F = 'screen.starhaven.ui.fabricator.'
V = 'screen.starhaven.ui.nav.'

KEYS = {
    # ---- framework narration (read by the narrator for every widget)
    N + 'activate': 'Press Enter to use it',
    N + 'unavailable': 'Not available right now',
    N + 'button': '%s button',
    N + 'tab': '%s tab, %s',
    N + 'selected': 'selected',
    N + 'not_selected': 'not selected',
    N + 'disabled': 'unavailable',
    N + 'list': 'List of %s',
    N + 'list_item': '%s, %s of %s',
    N + 'slot_full': '%s: %s × %s',
    N + 'slot_empty': '%s: empty',
    N + 'ok': 'done',
    N + 'missing': 'missing',

    # ---- Oxygen Generator
    O + 'chip.running': 'RUNNING',
    O + 'chip.no_water': 'NO WATER',
    O + 'chip.no_power': 'NO POWER',
    O + 'chip.full': 'FULL',
    O + 'chip.disabled': 'OFF',
    O + 'turn_off': 'Turn off',
    O + 'turn_on': 'Turn on',
    O + 'water_in': 'WATER',
    O + 'air_in': 'AIR INTAKE',
    O + 'air_in.short': 'AIR',
    O + 'water_slot': 'Water slot',
    O + 'water_left': '%s / %s',
    O + 'no_water_needed': 'Earth air',
    O + 'electrolysis': 'ELECTROLYSIS',
    O + 'electrolysis.short': 'SPLITTING',
    O + 'compressor': 'AIR COMPRESSOR',
    O + 'compressor.short': 'COMPRESSOR',
    O + 'rate': '%s/s',
    O + 'o2_out': 'O₂ OUT',
    O + 'dial_says': 'Oxygen output: %s O₂ per second',
    O + 'tank_slot': 'TANK',
    O + 'tank_slot_says': 'Tank to fill',
    O + 'tank_hint': 'fill a tank',
    O + 'tank_hint.short': 'tank',
    O + 'power': 'Power',
    O + 'buffer': 'Buffer',
    O + 'water': 'Water',
    O + 'storage': 'Storage',
    O + 'power_value': '%s E/t',
    O + 'amount': '%s / %s',
    O + 'none': 'none',
    O + 'buffer_says': 'Oxygen buffer %s of %s, making %s per second',
    O + 'inventory': 'Inventory',

    # ---- Fabricator
    F + 'count': '%s of %s blueprints known · %s',
    F + 'count.short': '%s / %s known',
    F + 'count_name': '%s× %s',
    F + 'empty': 'Nothing to make in this category yet.',
    F + 'row_says': '%s, %s',
    F + 'state_locked': 'locked',
    F + 'state_ready': 'can be made now',
    F + 'state_missing': 'missing parts',
    F + 'part_says': '%s: have %s, need %s',
    F + 'have_need': '%s / %s',
    F + 'ready': 'Ready to fabricate',
    F + 'ready.short': 'Ready',

    # ---- Navigation
    V + 'title': 'Navigation',
    V + 'subtitle': '%s · %s',
    V + 'tab.sol': 'Sol',
    V + 'tab.galaxy': 'Galaxy',
    V + 'tab.plan': 'Plan',
    V + 'legend_open': 'reachable',
    V + 'legend_needs': 'needs…',
    V + 'legend_visited': 'visited',
    V + 'fuel_head': 'Fuel',
    V + 'dest_says': '%s, fuel %s, %s',
    V + 'route_open': 'Route open',
    V + 'journey': 'Journey',
    V + 'distance': 'Distance',
    V + 'fuel': 'Fuel',
    V + 'air': 'Air',
    V + 'depot': 'Depot',
    V + 'km': '%s km',
    V + 'fuel_value': '%s of %s',
    V + 'depot_value': '%s fuel in tanks',
    V + 'after': 'left after the trip: %s',
    V + 'after.short': 'after: %s',
    V + 'short_by': 'short by %s fuel',
    V + 'check_fuel': 'Fuel for the trip',
    V + 'check_seated': 'Seated at the controls',
    V + 'check_landed': 'Landed, ready to launch',
    V + 'not_landed': 'Land first: journeys start from the ground or a pad.',
    V + 'launch': 'LAUNCH',
    V + 'reach_open': 'A route is open.',
    V + 'reach_needs': 'Known, but something is missing: pick it to see what.',
    V + 'reach_none': 'Nowhere to go there yet.',
    V + 'map_says': 'Map. Chosen: %s. %s Arrow keys choose another place.',
    V + 'galaxy_help': '"+" adds a stop to the plan; "Go" sends a place to the Sol tab.',
    V + 'galaxy_help.short': '"Go" sends a place to Sol.',
    V + 'plan_help': 'Add stops with + in the Galaxy tab; "Go first" sends the first stop to the Sol tab.',
    V + 'plan_help.short': 'Add stops with + in the Galaxy tab.',
    V + 'galaxy_says': 'Galaxy map for this ship. Arrow keys pan the map.',
    V + 'plan_says': 'Route plan for this ship.',
}


def main():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    data.update(KEYS)
    with open(LANG, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print('stage 7 gui keys:', len(KEYS))


if __name__ == '__main__':
    main()
