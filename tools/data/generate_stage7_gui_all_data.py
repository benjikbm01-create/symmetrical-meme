#!/usr/bin/env python3
"""Stage 7 GUI, every screen (workstream 7B-gui-all): the English texts of the converted screens, the HUD, the HUD editor
and the Starhaven settings screen, merged into assets/starhaven/lang/en_us.json (the pilot's keys come from
generate_stage7_gui_data.py).

Keys ending in ``.short`` are the shorter variants the framework uses when the full text does not fit its box
(docs/STAGE7_GUI.md, fit order: wrap -> short variant -> "…" + tooltip).

It also checks itself: every ``K + "literal"`` used by a Java file whose ``K`` is a ``screen.starhaven.ui.*`` prefix, and
the keys the screens build from enums and status lists, must exist after the merge (exit code 1 otherwise).

Run: python3 tools/data/generate_stage7_gui_all_data.py      (idempotent; only adds/updates these keys)
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import re
import sys

import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')
SRC = os.path.join(ROOT, 'src/main/java')

N = 'narration.starhaven.ui.'
M = 'screen.starhaven.ui.machine.'
CK = 'screen.starhaven.ui.cockpit.'
VH = 'screen.starhaven.ui.vehicle.'
OB = 'screen.starhaven.ui.observatory.'
DK = 'screen.starhaven.ui.dock.'
EN = 'screen.starhaven.ui.engineering.'
CR = 'screen.starhaven.ui.crew.'
SY = 'screen.starhaven.ui.shipyard.'
OD = 'screen.starhaven.ui.odyssey.'
BE = 'screen.starhaven.ui.beacon.'
MO = 'screen.starhaven.ui.modules.'
DM = 'screen.starhaven.ui.deckmap.'
GA = 'screen.starhaven.ui.galaxy.'
PD = 'screen.starhaven.ui.pda.'
HU = 'screen.starhaven.ui.hud.'
HE = 'screen.starhaven.ui.hudeditor.'
ST = 'screen.starhaven.ui.settings.'

KEYS = {
    N + 'field': '%s text box: %s',
    N + 'slider': '%s: %s',

    # ---- machine template
    M + 'progress': 'Progress',
    M + 'power': 'Power',
    M + 'progress_says': 'Progress %s percent',
    M + 'percent': '%s%%',
    M + 'power_value': '%s / %s E/t',
    M + 'no_grid': 'no grid',
    M + 'power_tip': 'The grid makes %s E/t; the machines on it ask for %s E/t. Below that the machine waits.',
    M + 'inventory': 'Inventory',
    M + 'in': 'IN',
    M + 'out': 'OUT',
    M + 'from': 'FROM',
    M + 'makes': 'MAKES',
    M + 'in_slot': 'Input slot',
    M + 'out_slot': 'Output slot',
    M + 'times': '×%s',
    M + 'more': '+%s more',
    M + 'project': 'Project: %s · %s',
    M + 'refinery_buffer': 'Next can',
    M + 'refinery_buffer_says': 'Fuel for the next canister: %s of %s',
    M + 'chip.check': 'CHECK',
    M + 'process.drill': 'DRILLING',
    M + 'process.arc': 'ARC REFINING',
    M + 'process.arc.short': 'ARC',
    M + 'process.oven': 'BAKING O₂ OUT',
    M + 'process.oven.short': 'BAKING',
    M + 'process.pump': 'PUMPING',
    M + 'process.chemistry': 'REFINING FUEL',
    M + 'process.chemistry.short': 'REFINING',
    M + 'process.fuel_cell': 'FUEL CELL',
    M + 'process.cooler': 'DEEP COOLING',
    M + 'process.cooler.short': 'COOLING',
    M + 'process.collector': 'COLLECTING',
    M + 'process.crystal': 'CRYSTAL GROWTH',
    M + 'process.crystal.short': 'GROWTH',
    M + 'process.lab': 'ANALYSIS',
    M + 'process.dish': 'SIGNAL',
    M + 'process.scanner': 'SURVEY SCAN',
    M + 'process.scanner.short': 'SCAN',
    M + 'process.chart': 'COURSE PLOT',
    M + 'process.chart.short': 'PLOT',
    M + 'product.research': 'Research',
    M + 'product.water_extractor': 'Water in the canister',
    M + 'product.water_extractor.short': 'Water',
    M + 'product.fuel_cell_generator': 'Power for the grid',
    M + 'product.fuel_cell_generator.short': 'Power',
    M + 'product.survey_scanner': 'Sites on your map',
    M + 'product.survey_scanner.short': 'Map sites',
    M + 'product.deep_space_relay': 'A link to Earth',
    M + 'product.deep_space_relay.short': 'Link',
    M + 'product.interstellar_nav_array': 'A route to Halcyon',
    M + 'product.interstellar_nav_array.short': 'Route',
    M + 'from.asteroid_drill': 'Metal rock below',
    M + 'from.methane_harvester': 'Liquid methane',
    M + 'from.deep_drill': 'A Ferrus lode',
    M + 'from.water_extractor': 'Ice around it',
    M + 'from.deep_cryo_plant': 'Glacial ice',

    # ---- cockpit
    CK + 'fuel': 'Fuel',
    CK + 'hull': 'Hull',
    CK + 'amount': '%s / %s',
    CK + 'percent': '%s%%',
    CK + 'upgrades': 'Upgrades',
    CK + 'fuel_in': 'FUEL IN',
    CK + 'fuel_slot': 'Fuel canister slot',
    CK + 'fuel_hint': 'Fuel Canisters pour into the tank',
    CK + 'fuel_hint.short': 'Canisters',
    CK + 'nav_ready': 'Choose a destination and launch:',
    CK + 'nav_ready.short': 'Destination:',

    # ---- vehicle
    VH + 'battery': 'Battery',
    VH + 'energy': '%s / %s E',
    VH + 'air_on': 'CAB AIR',
    VH + 'air_off': 'NO CAB AIR',
    VH + 'chip_charging': 'CHARGING %s%%',
    VH + 'chip_flat': 'FLAT',
    VH + 'chip_battery': 'BATTERY %s%%',
    VH + 'no_upgrades': 'No upgrades installed.',
    VH + 'upgrades_garage_only': 'Upgrades are fitted at a Garage Console.',

    # ---- observatory
    OB + 'none': 'No survey chosen',
    OB + 'part': '%s× %s',
    OB + 'row_says': '%s, %s',
    OB + 'samples': 'Calibration samples',

    # ---- docking port
    DK + 'chip_docked': 'DOCKED',
    DK + 'chip_free': 'PAD FREE',
    DK + 'fuel': 'Fuel',
    DK + 'hull': 'Hull',
    DK + 'energy': 'Battery',
    DK + 'oxygen': 'Oxygen',
    DK + 'amount': '%s / %s',
    DK + 'percent': '%s%%',
    DK + 'fits': '%s fits',
    DK + 'blocked': '%s does not fit',
    DK + 'why_no_ship': 'No ship is docked here.',
    DK + 'why_no_depot_fuel': 'The connected tanks hold no fuel.',
    DK + 'why_ship_empty': 'The ship has no fuel to return.',
    DK + 'why_no_room': 'The tanks are full: no room for the ship\'s fuel.',

    # ---- engineering
    EN + 'fuel': 'Fuel',
    EN + 'battery': 'Battery',
    EN + 'hull': 'Hull',
    EN + 'air': 'Air',
    EN + 'water': 'Water',
    EN + 'amount': '%s / %s',
    EN + 'percent': '%s%%',
    EN + 'air_value': '%s · %s',
    EN + 'sys_fuel': 'Fuel',
    EN + 'sys_generator': 'Generator',
    EN + 'sys_generator.short': 'Gen.',
    EN + 'sys_battery': 'Battery',
    EN + 'sys_water': 'Water',
    EN + 'sys_life': 'Life support',
    EN + 'sys_life.short': 'Life',
    EN + 'sys_air': 'Air',
    EN + 'life_on': 'LIFE SUPPORT',
    EN + 'life_off': 'LIFE SUPPORT OFF',
    EN + 'generator_tip': 'Burns 50 fuel to charge the battery, for when no dock can.',
    EN + 'why_low_fuel': 'Needs at least 50 fuel.',
    EN + 'why_battery_full': 'The battery is full.',
    EN + 'why_water_full': 'The water tank is full.',
    EN + 'why_no_kits': 'You carry no Repair Kit.',
    EN + 'why_hull_full': 'The hull is undamaged.',

    # ---- crew
    CR + 'founder': 'founder',
    CR + 'online': 'online',
    CR + 'offline': 'offline',
    CR + 'remove': 'Remove from the crew',
    CR + 'founder_only': 'Only the crew\'s founder can rename it.',
    CR + 'shares_research': 'Research',
    CR + 'shares_pads': 'Crew landing pads',
    CR + 'shares_ships': 'Crew spacecraft',

    # ---- shipyard
    SY + 'amount': '%s / %s',
    SY + 'percent': '%s%%',
    SY + 'fuel': 'Fuel',
    SY + 'hull': 'Hull',
    SY + 'have_need': '%s / %s',
    SY + 'parts': 'Parts',
    SY + 'carried': '×%s',
    SY + 'no_blueprints': 'No spacecraft can be built here yet: research unlocks them.',
    SY + 'no_modules': 'You carry no ship modules.',
    SY + 'row_says': '%s, %s',
    SY + 'why_fitted': 'Already installed.',
    SY + 'why_none_carried': 'You do not carry this module.',
    SY + 'why_hull_full': 'The hull is undamaged.',
    SY + 'engine_installed': 'Installed in this ship.',
    SY + 'engine_carried': 'You carry it: install it on the Docked ship tab.',
    SY + 'engine_not_carried': 'Not carried: fabricate it first.',
    SY + 'engine_no_fit': 'Does not fit this hull.',

    # ---- Odyssey / 6I consoles
    OD + 'empty': 'Nothing on this page yet.',
    OD + 'unavailable': 'Not available right now: the line above says why.',

    # ---- survey beacon
    BE + 'lamp': 'Lamp',
    BE + 'preview': 'Preview: the beacon with a %s lamp, and its mark on the compass',
    BE + 'unnamed': 'Survey Beacon',
    BE + 'swatch': '%s lamp, %s',
    BE + 'colour.0': 'Teal',
    BE + 'colour.1': 'Orange',
    BE + 'colour.2': 'Sky blue',
    BE + 'colour.3': 'Yellow',
    BE + 'colour.4': 'Rose',
    BE + 'colour.5': 'Violet',
    BE + 'colour.6': 'Green',
    BE + 'colour.7': 'White',

    # ---- module picker
    MO + 'row_says': '%s, %s',
    MO + 'locked': 'needs research',
    MO + 'ready': 'you carry every part',
    MO + 'missing': 'parts missing',
    MO + 'size': '%s × %s floor, %s high · %s',
    MO + 'sealed': 'sealed',
    MO + 'air': 'Holds %s O₂ of air',
    MO + 'parts': 'Parts',
    MO + 'have_need': '%s / %s',
    MO + 'use': 'Use this module',
    MO + 'use.short': 'Use',

    # ---- deck map
    DM + 'map_says': 'Deck plan, %s. Bow at the top.',
    DM + 'room_here': '%s, you are here',
    DM + 'pick_room': 'Hover a room on the plan, or choose one in the list, to see what it holds.',
    DM + 'legend_lifts': 'Lifts: jump up, sneak down',
    DM + 'legend_stairs': 'Stairs',

    # ---- galaxy map frame
    GA + 'plan': 'Plan',
    GA + 'help': 'Drag to pan, wheel to zoom; click a star for its places.',
    GA + 'help.short': 'Drag, wheel, click a star.',
    GA + 'says': 'Galaxy map. Arrow keys pan the map.',

    # ---- PDA
    PD + 'settings': 'Settings',
    PD + 'search': 'Search the handbook',
    PD + 'search_hint': 'Search…',
    PD + 'found': '%s of %s chapters',
    PD + 'no_match': 'No chapter mentions that. Try a shorter word, or "All" sections.',
    PD + 'empty': 'Nothing here yet.',
    PD + 'map_says': 'Chart of the places you know here, north up.',
    PD + 'air': 'Air',
    PD + 'radiation': 'Radiation',
    PD + 'radiation_says': 'Radiation dose %s percent',
    PD + 'percent': '%s%%',
    PD + 'section.all': 'All',
    PD + 'section.basics': 'Basics',
    PD + 'section.habitats': 'Habitats',
    PD + 'section.power': 'Power & resources',
    PD + 'section.power.short': 'Power',
    PD + 'section.travel': 'Ships & travel',
    PD + 'section.travel.short': 'Travel',
    PD + 'section.odyssey': 'Odyssey',
    PD + 'section.places': 'Places',
    PD + 'section.science': 'Science',

    # ---- HUD
    HU + 'rate': 'Breathing ×%s',
    HU + 'element.oxygen': 'Oxygen',
    HU + 'element.hazards': 'Hazards',
    HU + 'element.jetpack': 'Jetpack',
    HU + 'element.vehicle': 'Vehicle panel',
    HU + 'element.vessel': 'Vessel panel',
    HU + 'element.hints': 'Hints',
    HU + 'element.flight': 'Flight read-out',
    HU + 'element.compass': 'Compass',
    HU + 'element.transit': 'Journey panel',
    HU + 'element.storm': 'Storm banner',
    HU + 'element.event': 'Event banner (flares, meteors)',
    HU + 'element.waypoint': 'Telescope target',
    HU + 'element.builder': 'Habitat builder',
    HU + 'element.scanner': 'Scanner',
    HU + 'element.detector': 'Resource detector',

    # ---- HUD editor
    HE + 'title': 'HUD editor',
    HE + 'none': 'Click an element to choose it.',
    HE + 'selected': '%s · %s%% · %s · %s',
    HE + 'visible': 'shown',
    HE + 'hidden': 'hidden',
    HE + 'hidden_tag': 'hidden',
    HE + 'pinned': 'pinned',
    HE + 'auto_place': 'auto',
    HE + 'show': 'Show',
    HE + 'hide': 'Hide',
    HE + 'auto': 'Auto place',
    HE + 'auto.short': 'Auto',
    HE + 'smaller': 'Smaller',
    HE + 'bigger': 'Bigger',
    HE + 'reset_all': 'Reset all',
    HE + 'help': 'Drag an element to move it. Wheel or +/- to resize, H to hide or show, A for its automatic place, arrow keys to nudge (Shift: 10).',

    # ---- settings
    ST + 'title': 'Starhaven settings',
    ST + 'tab.accessibility': 'Accessibility',
    ST + 'tab.accessibility.short': 'Access',
    ST + 'tab.hud': 'HUD',
    ST + 'tab.display': 'Display',
    ST + 'tab.audio': 'Audio',
    ST + 'tab.server': 'Server rules',
    ST + 'tab.server.short': 'Server',
    ST + 'on': 'On',
    ST + 'off': 'Off',
    ST + 'percent': '%s%%',
    ST + 'access.heading': 'Reading and seeing',
    ST + 'larger_text': 'Larger text',
    ST + 'larger_text.desc': 'Draws Starhaven screens one or two steps larger than the rest of the game; they lay themselves out again in the space that leaves. Now: %s%% (big enough windows only).',
    ST + 'text_size.0': 'Normal',
    ST + 'text_size.1': 'Larger',
    ST + 'text_size.2': 'Largest',
    ST + 'high_contrast': 'High contrast',
    ST + 'high_contrast.desc': 'Near-black text on the light panels, white on the displays, darker HUD plates.',
    ST + 'colour_blind': 'Colour-blind-safe colours',
    ST + 'colour_blind.desc': 'Blue for "good", orange for "low", vermilion for "bad" (instead of green and red). Every status also has an icon and a word.',
    ST + 'reduced_motion': 'Reduced motion and flashes',
    ST + 'reduced_motion.desc': 'Tones down lightning flashes, storm static, warp and journey streaks, the fusion plasma\'s pulse, power arcs and blinking warnings; the hint card no longer slides.',
    ST + 'narrator': 'Narrator',
    ST + 'narrator.desc': 'Every Starhaven screen reads its labels, values and buttons (and why a button is unavailable). Turn the narrator on in Minecraft\'s Accessibility settings; Tab and the arrow keys move between controls.',
    ST + 'preview': 'Preview',
    ST + 'sample.ok': 'RUNNING',
    ST + 'sample.low': 'LOW',
    ST + 'sample.off': 'NO POWER',
    ST + 'sample.bar': 'Sample gauge',
    ST + 'sample.check_ok': 'Fuel for the trip',
    ST + 'sample.check_missing': 'Seated at the controls',
    ST + 'sample.text': 'Text on a display.',
    ST + 'hud.desc': 'Move, resize or hide each part of the HUD. "Auto" keeps it in Starhaven\'s own place.',
    ST + 'hud.editor': 'HUD editor',
    ST + 'hud.editor.desc': 'Drag the HUD elements where you want them, over your world.',
    ST + 'hud.editor.no_world': 'Join a world to move the HUD.',
    ST + 'hud.reset': 'Reset all',
    ST + 'hud.auto': 'Back to its automatic place',
    ST + 'display.heading': 'Sky',
    ST + 'sky': 'Sky detail',
    ST + 'sky.desc': 'Low keeps every planet and moon but draws fewer stars, simpler spheres and no nebulae, auroras or meteors.',
    ST + 'sky.high': 'High',
    ST + 'sky.medium': 'Medium',
    ST + 'sky.low': 'Low',
    ST + 'shaders': 'Shader packs',
    ST + 'shaders.desc': 'Optional: Starhaven looks right without shaders. With Iris, the Starhaven Shaders pack (release folder) is the tested one.',
    ST + 'audio.heading': 'Starhaven sound',
    ST + 'server.no_world': 'Join a world to see its rules.',
    ST + 'server.operator': 'You can change the settings marked with buttons: they apply to everyone on this server at once and are saved in config/starhaven.properties.',
    ST + 'server.read_only': 'These are this server\'s rules, shown so you know them. Only an operator can change them.',
    ST + 'server.op_only': 'An operator can change this here.',
    ST + 'server.file_only': 'Changed in config/starhaven.properties (then restart).',
    ST + 'less': 'Less',
    ST + 'more': 'More',
    ST + 'default': 'Back to the default',

    'message.starhaven.settings.not_operator': 'Only an operator can change the server\'s rules.',
    'message.starhaven.settings.changed': '%s is now %s for everyone on this server.',
}

# chip words for every machine status (the machine template shows status as icon + word)
CHIPS = {
    'working': 'RUNNING', 'standby': 'STANDBY', 'idle': 'IDLE', 'no_power': 'NO POWER', 'full': 'FULL', 'output_full': 'FULL',
    'no_input': 'NEEDS INPUT', 'no_water': 'NO WATER', 'no_ice': 'NO ICE', 'no_ore': 'NO ORE', 'no_methane': 'NO METHANE',
    'no_lode': 'NO LODE', 'wrong_place': 'WRONG PLACE', 'no_sky': 'NO SKY', 'no_network': 'NO NETWORK', 'not_on_mars': 'MARS ONLY',
    'not_in_orbit': 'ORBIT ONLY', 'not_deep': 'TOO HIGH', 'tidal': 'TIDAL ZONE', 'nothing_below': 'NOTHING BELOW', 'done': 'DONE',
    'online': 'ONLINE', 'charted': 'CHARTED', 'no_relay': 'NO RELAY', 'no_researcher': 'NOBODY HERE', 'blocked': 'BLOCKED',
    'need_more': 'MORE SAMPLES', 'needs_sample': 'NEEDS SAMPLE',
}
for st, word in CHIPS.items():
    KEYS[M + 'chip.' + st] = word
    KEYS[OB + 'chip.' + st] = word

# cockpit: the ship's state
for st, word in {'landed': 'LANDED', 'launching': 'LAUNCHING', 'transit': 'IN TRANSIT', 'arriving': 'ARRIVING',
                 'flying': 'FLYING', 'descending': 'DESCENDING'}.items():
    KEYS[CK + 'state.' + st] = word


def config_texts():
    """config.starhaven.<key> (short label) and .desc (the file's comment, default value) from StarhavenConfig.java."""
    src = open(os.path.join(SRC, 'com/starhaven/config/StarhavenConfig.java'), encoding='utf-8').read()
    out = {}
    labels = {
        'oxygen.suit.basic': 'Suit air (no module)', 'oxygen.suit.improved': 'Suit air (Oxygen Reserve)',
        'oxygen.suit.advanced': 'Suit air (Advanced Life Support)', 'oxygen.tank.portable': 'Oxygen Tank',
        'oxygen.tank.portable_large': 'High-Capacity Oxygen Tank', 'oxygen.shelter_pack': 'Shelter Pack reserve',
        'oxygen.candle': 'Oxygen Candle', 'travel.time_percent': 'Journey time (%%)',
        'oxygen.habitat.breathable_percent': 'Habitat breathable at (%%)', 'oxygen.rover': 'Rover cabin air',
        'oxygen.exosuit': 'Exosuit air', 'oxygen.submarine': 'Submersible air', 'oxygen.ship.skylark': 'Skylark air',
        'oxygen.ship.kestrel': 'Kestrel air', 'client.overworld_sky': 'Starhaven Overworld sky',
        'capstone.time_percent': 'Capstone project time (%%)', 'oxygen.ship.condor': 'Condor air', 'oxygen.ship.wayfarer': 'Wayfarer air',
        'oxygen.ship.odyssey': 'Odyssey air', 'client.reduced_motion': 'No launch/landing camera shake', 'odyssey.build_seconds': 'Odyssey build time (s)', 'oxygen.ship.long_range': 'Long-range ship air',
        'oxygen.generator.per_second': 'Oxygen Generator output (O₂/s)', 'oxygen.generator.power_per_tick': 'Oxygen Generator power (E/t)',
        'oxygen.generator.per_water': 'O₂ per unit of water', 'oxygen.storage.tank': 'Oxygen Storage Tank',
        'oxygen.storage.tank_large': 'Large Oxygen Storage Tank', 'oxygen.distributor.per_second': 'Distributor rate (O₂/s)',
        'oxygen.refill.per_second': 'Refill rate (O₂/s)', 'oxygen.dock.per_second': 'Dock refill rate (O₂/s)',
    }
    for m in re.finditer(r'entry\("([a-z0-9_.]+)",\s*(\d+),\s*((?:"[^"]*"\s*\+?\s*)+)\)', src, re.S):
        key, comment = m.group(1), ''.join(re.findall(r'"([^"]*)"', m.group(3)))
        out['config.starhaven.' + key] = labels.get(key, key)
        out['config.starhaven.' + key + '.desc'] = comment.replace('%', '%%') + ' Default %s.'
    return out


def check(lang):
    """Every K + "literal" in a screen whose K is a screen.starhaven.ui.* prefix, and the enum-built keys, exist."""
    missing = []
    for dirpath, _, files in os.walk(os.path.join(SRC, 'com/starhaven/client')):
        for f in files:
            if not f.endswith('.java'):
                continue
            text = open(os.path.join(dirpath, f), encoding='utf-8').read()
            m = re.search(r'String K = "([a-z0-9_.]+)"', text)
            if not m or not m.group(1).startswith('screen.starhaven.ui.'):
                continue
            prefix = m.group(1)
            for lit in re.findall(r'K \+ "([a-z0-9_.]+)"', text):
                if lit.endswith('.'):
                    continue
                if prefix + lit not in lang:
                    missing.append((f, prefix + lit))
    for e in ['oxygen', 'hazards', 'jetpack', 'vehicle', 'vessel', 'hints', 'flight', 'compass', 'transit', 'storm', 'waypoint',
              'builder', 'scanner', 'detector']:
        if HU + 'element.' + e not in lang:
            missing.append(('HudElement', HU + 'element.' + e))
    for p in ['drill', 'arc', 'oven', 'pump', 'chemistry', 'fuel_cell', 'cooler', 'collector', 'crystal', 'lab', 'dish', 'scanner', 'chart']:
        if M + 'process.' + p not in lang:
            missing.append(('MachineSpecs.Picture', M + 'process.' + p))
    return missing


def main():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    data.update(KEYS)
    data.update(config_texts())
    with open(LANG, 'w', encoding='utf-8') as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write('\n')
    print('stage 7 gui (all screens) keys:', len(KEYS) + len(config_texts()))
    missing = check(data)
    for where, k in missing:
        print('MISSING', k, '(' + where + ')')
    sys.exit(1 if missing else 0)


if __name__ == '__main__':
    main()
