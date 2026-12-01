#!/usr/bin/env python3
"""Starhaven Stage 6D data (workstream Galaxy): the Deep-Space Observatory's blockstate, models and loot table, its
tags, the "new star charted" advancement, every English text of the observatory and the galaxy map, and two PDA
handbook chapters ("Deep-Space Observatory", "The galaxy").

Idempotent: it only adds or updates its own entries. en_us.json keeps its order (new keys are appended, existing keys
keep their place); tag values are appended once; handbook chapters are inserted once after "halcyon_survey".

Run: python3 tools/data/generate_stage6_galaxy_data.py
"""
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from generate_stage5_data import machine, add_tag, write, ASSETS, DATA  # noqa: E402

MACHINES = ['deep_space_observatory']

LANG = {
    # ---------------------------------------------------------------- the machine
    'block.starhaven.deep_space_observatory': 'Deep-Space Observatory',
    'tooltip.starhaven.deep_space_observatory': 'Charts routes to further stars. Build it in orbit (or on an airless world) under open sky and give it 120 E/t; each survey takes a calibration sample once.',
    'fabricator.starhaven.desc.deep_space_observatory': 'A large telescope with a cooled detector. In any orbit (or on an airless world) under open sky it surveys a star you can resolve - 15 to 20 minutes at 120 E/t - and charts the route there for everyone nearby and their crews. Needs the Halcyon route first.',
    'screen.starhaven.observatory.map': 'Galaxy map',
    'screen.starhaven.observatory.targets': 'Targets',
    'screen.starhaven.observatory.unresolved': 'Unresolved point',
    'screen.starhaven.observatory.state.charted': 'charted',
    'screen.starhaven.observatory.state.locked': 'cannot resolve yet',
    'screen.starhaven.observatory.state.started': 'survey under way',
    'screen.starhaven.observatory.state.ready': 'ready to survey',
    'screen.starhaven.observatory.pick': 'Pick a target on the left. Targets it cannot resolve yet say what they need when you point at them.',
    'screen.starhaven.observatory.distance': '%s light years from Sol',
    'screen.starhaven.observatory.sample': 'Calibration (used once): %s',
    'screen.starhaven.observatory.sample_done': 'Calibrated: the sample is spent, the survey is paid for.',
    'screen.starhaven.observatory.slots': 'Sample →',
    'screen.starhaven.observatory.progress': '%s%% · %s left',
    'screen.starhaven.observatory.complete': 'Survey complete: the route is charted.',
    'screen.starhaven.observatory.needs': 'Needs %s.',
    'screen.starhaven.observatory.tip_charted': 'Charted here. Anyone who stands near this observatory learns the route.',
    'screen.starhaven.observatory.tip_pick': 'Click to point the telescope at it.',
    'status.starhaven.deep_space_observatory.idle': 'Idle: pick a target.',
    'status.starhaven.deep_space_observatory.working': 'Surveying %s… %s%%',
    'status.starhaven.deep_space_observatory.no_power': 'No power (needs 120 E/t): paused at %2$s%%.',
    'status.starhaven.deep_space_observatory.wrong_place': 'It has to be in orbit, or on a world without air (Moon, Mercury, Europa…).',
    'status.starhaven.deep_space_observatory.no_sky': 'Something blocks its view: it needs open sky above.',
    'status.starhaven.deep_space_observatory.needs_sample': 'Put the calibration sample in the slots to begin.',
    'status.starhaven.deep_space_observatory.charted': 'Route to %s charted. Stand near to learn it.',
    'observatory.starhaven.needs_halcyon': 'the route to Halcyon (from an Interstellar Navigation Array)',
    'observatory.starhaven.needs_second_star': 'another star charted by an observatory survey first',
    'observatory.starhaven.cannot_resolve': 'The observatory cannot resolve that yet: it needs %s.',
    'message.starhaven.star_charted': 'Route charted to %s! A Wayfarer with an Interstellar Drive can make the jump from Navigation. See it on the Galaxy map (PDA).',
    'message.starhaven.survey_done': 'Survey complete: %s.',
    'research.starhaven.research_route_elysian': 'The route to Elysian',
    'research.starhaven.research_route_obsidian': 'The route to Obsidian',
    'research.starhaven.research_route_nyx': 'The route to Nyx',
    'advancements.starhaven.new_star_charted.title': 'Further Than Halcyon',
    'advancements.starhaven.new_star_charted.description': 'Chart the route to a new star with a Deep-Space Observatory.',
    'hint.starhaven.deep_space_observatory.title': 'Deep-Space Observatory',
    'hint.starhaven.deep_space_observatory.text': 'Pick a target the observatory can resolve, put its calibration sample in the two slots and keep 120 E/t flowing. The survey only runs while the observatory is loaded and powered; when it finishes, everyone nearby (and their crew) learns the route. Elysian and Obsidian need the Halcyon route and Aether Crystal; Nyx needs one of them charted first.',
    'hint.starhaven.new_star_charted.title': 'A new star',
    'hint.starhaven.new_star_charted.text': 'You know a new route. A Wayfarer with an Interstellar Drive can now jump there from Navigation (pick a destination around that star). The Galaxy map in your PDA shows the crossing time and base fuel from wherever you are.',
    # the navigation computer's reason now covers both ways of charting a route
    'nav.starhaven.needs_route': 'The course to %s is not charted: Halcyon\'s route comes from an Interstellar Navigation Array, further stars from a Deep-Space Observatory survey.',
    # ---------------------------------------------------------------- the galaxy map
    'pda.starhaven.galaxy_button': 'Galaxy…',
    'galaxy.starhaven.title': 'Galaxy Map',
    'galaxy.starhaven.fit': 'Fit',
    'galaxy.starhaven.here': 'Here',
    'galaxy.starhaven.help': 'Drag to pan · scroll to zoom · click a star',
    'galaxy.starhaven.unknown': 'Unknown star',
    'galaxy.starhaven.status.home': 'Home: the Sun and its planets.',
    'galaxy.starhaven.status.charted': 'Route charted: a Wayfarer with an Interstellar Drive can jump here.',
    'galaxy.starhaven.status.resolvable': 'Not charted yet: survey it with a Deep-Space Observatory.',
    'galaxy.starhaven.status.halcyon': 'Not charted yet: an Interstellar Navigation Array charts the route once a Deep-Space Relay is online.',
    'galaxy.starhaven.status.unknown': 'A faint point of light. To resolve it, an observatory needs %s.',
    'galaxy.starhaven.you_are_here': 'You are here',
    'galaxy.starhaven.you_are_at': 'You are at %s.',
    'galaxy.starhaven.in_transit': 'In transit: shown where your vessel set out from.',
    'galaxy.starhaven.distance': '%s ly from %s',
    'galaxy.starhaven.crossing': 'Standard drive: %s, base fuel %s',
    'galaxy.starhaven.route_label': '%s · %s fuel',
    'galaxy.starhaven.ring': '%s ly',
    'galaxy.starhaven.places': 'Known places (✓ visited)',
    'galaxy.starhaven.no_places': 'No surveyed worlds yet.',
    'galaxy.starhaven.places_count': '%s known places, %s visited',
    'galaxy.starhaven.stations': 'Stations',
    'galaxy.starhaven.docks': 'Landing pads open to you',
    'galaxy.starhaven.none': 'none',
    'galaxy.starhaven.loading': 'Asking the server…',
    'galaxy.starhaven.click': 'Click for details',
    'galaxy.starhaven.legend.charted': 'charted',
    'galaxy.starhaven.legend.uncharted': 'not charted',
    'galaxy.starhaven.legend.unknown': 'unknown',
    'galaxy.starhaven.legend.route': 'route',
    'galaxy.starhaven.legend.visited': 'visited',
    'galaxy.starhaven.legend.here': 'you',
}

HANDBOOK = {
    'deep_space_observatory': ('Deep-Space Observatory',
        'A large telescope with a cooled detector. It charts the routes to stars beyond Halcyon.\n'
        'Where: in any orbit, or on a world without air (the Moon, Mercury, Europa, Enceladus, the asteroid belt), with '
        'open sky above. Power: 120 E/t while it surveys. Recipe: Deep-Space Propulsion research (like the Interstellar '
        'Navigation Array).\n'
        'How: open it and pick a target on the left. A target it cannot resolve yet says what it needs. Put the '
        'calibration sample in the two slots: it is used once, when that survey begins, and never again. Switching '
        'targets keeps each survey\'s progress.\n'
        'The chain: Elysian and Obsidian need the route to Halcyon and 2 Aether Crystal (Aetheris). Nyx needs Elysian or '
        'Obsidian charted first, and 2 Superconductor + 2 Photonic Crystal. A survey takes 15 minutes (Nyx 20) and only '
        'runs while the observatory is loaded and powered - nothing happens while nobody is there.\n'
        'When a survey finishes, everyone near the observatory learns the route, and so does their crew. Anyone who visits '
        'later learns it too. A Wayfarer with an Interstellar Drive can then make the jump, if its pilot knows the route.'),
    'galaxy': ('The galaxy',
        'Open the Galaxy map from the PDA (the Galaxy button) or from a Deep-Space Observatory. Drag to pan, scroll to '
        'zoom, Fit shows everything, Here centres on you.\n'
        'Stars glow in their own colour once their route is charted. Stars an observatory can resolve are dimmer, with '
        'their name. Unknown stars are faint "?" points. Rings around your star mark every 25 light years.\n'
        'Dashed lines run from your star to every charted star, with the crossing time on a standard drive and the base '
        'fuel (before your ship\'s efficiency and its Interstellar Drive saving).\n'
        'Point at a star for a summary; click it for details: its known places (ticked where you have been), the stations '
        'founded there, and the landing pads you may use (private pads stay private).\n'
        'Distances from Sol: Halcyon 40 ly, Elysian 85 ly, Obsidian 87 ly, Nyx 113 ly. From Halcyon, Elysian is only 48 ly '
        'and Obsidian 62 ly.'),
}


def advancement():
    write(os.path.join(DATA, 'starhaven', 'advancement', 'new_star_charted.json'), {
        'display': {
            'icon': {'id': 'starhaven:deep_space_observatory'},
            'title': {'translate': 'advancements.starhaven.new_star_charted.title'},
            'description': {'translate': 'advancements.starhaven.new_star_charted.description'},
            'frame': 'challenge',
            'show_toast': True,
            'announce_to_chat': True,
        },
        'criteria': {'done': {'trigger': 'minecraft:impossible'}},
        'parent': 'starhaven:interstellar_route',
    })


def handbook(lang):
    src = os.path.join(HERE, 'handbook_en.json')
    with open(src, encoding='utf-8') as f:
        book = json.load(f)
    chapters = book['chapters']
    anchor = 'halcyon_survey'
    for cid in HANDBOOK:
        if cid in chapters:
            continue
        at = chapters.index(anchor) + 1 if anchor in chapters else len(chapters)
        chapters.insert(at, cid)
        anchor = cid
    for cid, (title, text) in HANDBOOK.items():
        book['text'][f'handbook.starhaven.{cid}.title'] = title
        book['text'][f'handbook.starhaven.{cid}.text'] = text
        lang[f'handbook.starhaven.{cid}.title'] = title
        lang[f'handbook.starhaven.{cid}.text'] = text
    write(src, book)
    # the asset the PDA reads: same chapter list as the source (the Stage 5 script also writes it from the source)
    out = os.path.join(ASSETS, 'handbook.json')
    with open(out, encoding='utf-8') as f:
        asset = json.load(f)
    for cid in chapters:
        if cid not in asset['chapters']:
            before = chapters[chapters.index(cid) - 1]
            asset['chapters'].insert(asset['chapters'].index(before) + 1 if before in asset['chapters'] else len(asset['chapters']), cid)
    write(out, asset)


def main():
    for m in MACHINES:
        machine(m)
    tags = os.path.join(DATA, 'starhaven', 'tags', 'block')
    add_tag(os.path.join(tags, 'power_conductors.json'), [f'starhaven:{m}' for m in MACHINES])
    add_tag(os.path.join(DATA, 'minecraft', 'tags', 'block', 'mineable', 'pickaxe.json'), [f'starhaven:{m}' for m in MACHINES])
    advancement()
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path, encoding='utf-8') as f:
        lang = json.load(f)
    lang.update(LANG)
    handbook(lang)
    write(lang_path, lang)
    print(f'{len(MACHINES)} machine, {len(LANG)} text entries, {len(HANDBOOK)} handbook chapters')


if __name__ == '__main__':
    main()
