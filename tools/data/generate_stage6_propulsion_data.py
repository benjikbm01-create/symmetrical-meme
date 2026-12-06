#!/usr/bin/env python3
"""Starhaven Stage 6D data (workstream Propulsion): the Fusion Drive and Fold Drive Mk II item models, the
"Star in a Bottle" advancement (first fusion journey), every English text of the engine page, the route planner
and the new engines, the hints, research "unlocks" lines, and the PDA handbook chapter "Propulsion" (engines
compared in a table).

Idempotent: it only adds or updates its own entries. en_us.json keeps its order (new keys are appended, existing keys
keep their place); appended "unlocks" sentences are added once; the handbook chapter is inserted once after "galaxy".
Run after generate_stage6_data.py (it refreshes the Odyssey's "Engine upgrades" chapter text).

Run: python3 tools/data/generate_stage6_propulsion_data.py
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from generate_stage5_data import write, ASSETS, DATA  # noqa: E402

ITEMS = ['upgrade_fusion_drive', 'upgrade_fold_drive']

ENGINES = {
    # id: (type, speed, fuel, best, weak)
    'chemical': ('Type: the hull\'s own chemical rockets (no module)',
                 'Speed: standard (Earth orbit → Mars orbit 3 min)',
                 'Fuel: standard route fuel × the ship\'s factor',
                 'Best for: climbs to orbit and short hops; needs no slot',
                 'Not for: long hauls (slowest between planets and stars)'),
    'efficient': ('Type: tuned chemical engine (advanced chemical)',
                  'Speed: as standard',
                  'Fuel: −20 % on every journey, climbs included',
                  'Best for: frequent surface ↔ orbit runs, tight fuel',
                  'Not for: saving time'),
    'deep_space': ('Type: long-burn chemical drive',
                   'Speed: −25 % between planets',
                   'Fuel: −25 % between planets',
                   'Best for: Jupiter and Saturn (needed to go there)',
                   'Not for: hops inside a planet\'s system (no effect)'),
    'ion': ('Type: superconducting ion engine (electric)',
            'Speed: −45 % on every journey; −20 % between stars',
            'Fuel: as standard (no saving, no running cost)',
            'Best for: many short hops; quick trips at no extra cost',
            'Not for: saving fuel; fusion beats it on long hauls'),
    'fusion': ('Type: fusion torch, lit only in deep space',
               'Speed: cruise between planets ×0.35 (climb and approach unchanged)',
               'Fuel: +250 ignition per trip between planets (× ship factor)',
               'Best for: the outer planets (Saturn in 4.5 min instead of 11.5)',
               'Not for: hops inside a system (never lit), between stars, small craft'),
    'interstellar': ('Type: fold-field coil (Stage 5)',
                     'Speed: makes the jump between stars (Halcyon 20 min)',
                     'Fuel: −60 % between stars',
                     'Best for: the first crossings; needs no charge',
                     'Not for: anything inside a star system (no effect)'),
    'fold': ('Type: rebuilt fold drive with a windglass fold lens',
             'Speed: between stars ×0.65 (Halcyon 13 min)',
             'Fuel: −70 % between stars',
             'Best for: far stars and frequent crossings',
             'Not for: a low battery (fold charge), or inside a system'),
}

LANG = {
    # ---------------------------------------------------------------- the new modules
    'item.starhaven.upgrade_fusion_drive': 'Ship Upgrade: Fusion Drive',
    'item.starhaven.upgrade_fold_drive': 'Ship Upgrade: Fold Drive Mk II',
    'upgrade.starhaven.fusion_drive.effect': 'Cruise between planets ×0.35; ignition fuel + containment energy',
    'upgrade.starhaven.fold_drive.effect': 'Between stars ×0.65 time, ×0.3 fuel; fold charge from the battery',
    # the Interstellar Drive was always for vessels (the Odyssey too, since Stage 6)
    'upgrade.starhaven.interstellar_drive.effect': 'Vessels only: the jump between stars, at 40% of the fuel',
    'fabricator.starhaven.desc.upgrade_fusion_drive': 'A fusion torch for the deep-space cruise between planets (cruise time ×0.35). Each trip between planets burns 250 ignition fuel (× the ship\'s factor) and draws a containment charge from the battery (a Condor pays it as fuel). Wayfarer, Condor and Odyssey only. Halcyon Survey research.',
    'fabricator.starhaven.desc.upgrade_fold_drive': 'Your Interstellar Drive rebuilt around a windglass fold lens: crossings between stars take 65% of the time and 30% of the fuel, for a fold charge from the battery per light year. Vessels only. Zephyrian Aerology research.',
    # ---------------------------------------------------------------- the engine page
    'propulsion.starhaven.tab_engines': 'Engines',
    'propulsion.starhaven.no_ship': 'No ship on this console\'s pad. Bring one in to compare its engines: every engine it can take, what each costs to run, and real example journeys.',
    'propulsion.starhaven.this_ship': 'This ship (fitted)',
    'propulsion.starhaven.pick_engine': 'Pick an engine on the left to compare it. Each part of a journey (climb, cruise) runs on the best installed engine there; engines never multiply.',
    'propulsion.starhaven.odyssey_help': 'Every engine the Odyssey can take is below; install modules on the Engineering page.',
    'propulsion.starhaven.engine.chemical': 'Chemical rockets',
    'propulsion.starhaven.engine.efficient': 'Efficient Engine',
    'propulsion.starhaven.engine.deep_space': 'Deep-Space Drive',
    'propulsion.starhaven.engine.ion': 'Ion Drive',
    'propulsion.starhaven.engine.fusion': 'Fusion Drive',
    'propulsion.starhaven.engine.interstellar': 'Interstellar Drive',
    'propulsion.starhaven.engine.fold': 'Fold Drive Mk II',
    'propulsion.starhaven.title': '%s — %s',
    'propulsion.starhaven.status.always': 'always there',
    'propulsion.starhaven.status.installed': 'installed ✓',
    'propulsion.starhaven.status.carried': 'you carry %s',
    'propulsion.starhaven.status.missing': 'not carried',
    'propulsion.starhaven.status.wrong_ship': 'does not fit a %s',
    'propulsion.starhaven.energy.fusion': 'Energy: %s E per second of cruise, from the battery at ignition',
    'propulsion.starhaven.energy.fusion_fuel': 'Energy: %s E per second of cruise, paid as fuel (1 per %s E): no battery',
    'propulsion.starhaven.energy.fold': 'Energy: %s E per light year from the battery (Halcyon: %s E)',
    'propulsion.starhaven.energy.none': 'Energy: none',
    'propulsion.starhaven.range': 'Range on full tanks (%s fuel): from Earth orbit to %s',
    'propulsion.starhaven.range_stars': 'Between stars on full tanks: up to %s ly',
    'propulsion.starhaven.range_energy': 'On a full battery (%s E): up to %s ly per fold',
    'propulsion.starhaven.fits': 'Fits: %s',
    'propulsion.starhaven.examples': 'Example journeys (%s):',
    'propulsion.starhaven.example': '%s → %s: %s%s · %s fuel%s',
    'propulsion.starhaven.example_energy': ' · %s E',
    'propulsion.starhaven.fitted': 'Fitted: %s',
    'propulsion.starhaven.fitted_none': 'Fitted: no engine modules (chemical rockets)',
    'propulsion.starhaven.fitted_drives': 'Hops: %s · between planets: %s · between stars: %s',
    'propulsion.starhaven.no_star_drive': 'no star drive',
    'propulsion.starhaven.needs_energy': '%s needs %s E in the battery for this journey (it has %s). Charge it at a powered docking port, with the engineering generator or the Odyssey\'s reactor - or take the module out.',
    'propulsion.starhaven.fusion_lit': 'Fusion torch lit: %s ignition fuel, %s E containment from the battery.',
    'propulsion.starhaven.fusion_lit_fuel': 'Fusion torch lit: %s fuel for ignition and containment.',
    'propulsion.starhaven.fold_charged': 'Fold charge: %s E from the battery for %s light years.',
    # ---------------------------------------------------------------- the route planner (galaxy map, planning mode)
    'propulsion.starhaven.galaxy_button': 'Galaxy…',
    'propulsion.starhaven.galaxy_tip': 'The galaxy map for this ship: its real times and fuel to every known place, and a route plan of up to 5 stops.',
    'propulsion.starhaven.planner_title': 'Route Planner',
    'propulsion.starhaven.planner.tab_places': 'Places',
    'propulsion.starhaven.planner.tab_plan': 'Plan %s/%s',
    'propulsion.starhaven.planner.ship_line': '%s · %s',
    'propulsion.starhaven.planner.this_ship': 'This ship: %s · %s fuel%s',
    'propulsion.starhaven.planner.places_help': '+ adds a stop to the plan · Go returns with it selected',
    'propulsion.starhaven.planner.go': 'Go',
    'propulsion.starhaven.planner.go_first': 'Go: leg 1',
    'propulsion.starhaven.planner.remove_last': 'Undo',
    'propulsion.starhaven.planner.clear': 'Clear',
    'propulsion.starhaven.planner.unavailable': 'This ship cannot be planned from here (sit in its cockpit, or be aboard).',
    'propulsion.starhaven.planner.reserves': 'Fuel %s / %s · battery %s / %s E',
    'propulsion.starhaven.planner.fuel_only': 'Fuel %s / %s',
    'propulsion.starhaven.planner.engines': 'Engines: %s',
    'propulsion.starhaven.planner.empty': 'No stops yet. Pick a star on the map, then + beside a place (up to %s stops).',
    'propulsion.starhaven.planner.leg_head': '%s. %s → %s',
    'propulsion.starhaven.planner.leg_figures': '%s · %s fuel%s · %s',
    'propulsion.starhaven.planner.fuel_left': 'Fuel left on arrival: %s',
    'propulsion.starhaven.planner.no_refuel': 'No known fuel there.',
    'propulsion.starhaven.planner.back': 'Way back to %s: %s · %s fuel',
    'propulsion.starhaven.planner.total': 'Plan: %s · %s fuel%s',
    'propulsion.starhaven.plan.none_bridge': 'No route plan. "Galaxy…" plans up to 5 stops with this ship\'s real figures.',
    'propulsion.starhaven.plan.head': 'Route plan: %s legs · %s · %s fuel',
    'propulsion.starhaven.plan.leg': '%s. %s → %s: %s · %s fuel%s',
    'propulsion.starhaven.plan.refuel': 'Refuel: %s',
    'propulsion.starhaven.plan.dangers': 'Dangers: %s',
    'propulsion.starhaven.plan.back': 'Way back to %s: %s fuel, %s (fuel left: %s)',
    'propulsion.starhaven.plan.advisory': 'The plan only advises: launch each leg yourself.',
    'propulsion.starhaven.plan.same_place': 'Already there at this point of the plan.',
    'propulsion.starhaven.plan.refuel_first': 'Refuel at %2$s first: %1$s more fuel needed.',
    'propulsion.starhaven.plan.short_fuel': 'Not enough fuel: %s more, and no known fuel at the stop before.',
    'propulsion.starhaven.plan.odyssey_orbit': 'The Odyssey never lands: plan the orbit; shuttles go down.',
    'propulsion.starhaven.plan.pad_fuel': '%s (%s fuel seen)',
    'propulsion.starhaven.source.earth': 'Fuel Refinery (coal)',
    'propulsion.starhaven.source.moon': 'Fuel Refinery (lunar ice)',
    'propulsion.starhaven.source.titan': 'Methane Harvester (lakes)',
    'propulsion.starhaven.source.neridia': 'Methane Harvester (seeps)',
    'propulsion.starhaven.hazard.heat': 'heat',
    'propulsion.starhaven.hazard.cold': 'deep cold',
    'propulsion.starhaven.hazard.pressure': 'crushing pressure',
    'propulsion.starhaven.hazard.corrosion': 'acid haze',
    # hazard.radiation: removed with radiation (DECISIONS 110)
    'propulsion.starhaven.hazard.dark': 'little sunlight',
    'propulsion.starhaven.hazard.dust_storms': 'dust storms',
    'propulsion.starhaven.hazard.no_air': 'no breathable air',
    'propulsion.starhaven.hazard.vacuum': 'vacuum',
    # ---------------------------------------------------------------- hints, advancement
    'hint.starhaven.route_plan.title': 'Route plan',
    'hint.starhaven.route_plan.text': 'The plan lists each leg with this ship\'s real time, fuel and drive charge, where fuel can be had at each stop, the dangers there, and the fuel for the way back. It only advises: launch every leg yourself from Navigation ("Go" returns there with the destination selected).',
    'hint.starhaven.fusion_journey.title': 'Fusion torch',
    'hint.starhaven.fusion_journey.text': 'The Fusion Drive is only lit for the deep-space cruise between planets: the climb out and the approach still run on rockets (or the Ion Drive). Each lighting burns ignition fuel and takes a containment charge from the battery (a Condor pays it as fuel). Inside a planet\'s system it stays dark - take the Ion Drive for short hops.',
    'hint.starhaven.fold_journey.title': 'Fold Drive Mk II',
    'hint.starhaven.fold_journey.text': 'The Mk II folds the crossing in 65% of the time and 30% of the fuel, but the fold charge comes out of the battery, per light year. Before a long crossing, charge the battery (a powered docking port, the engineering generator or the Odyssey\'s reactor). With a Battery Pack a Wayfarer can fold all the way to Nyx.',
    'advancements.starhaven.first_fusion_journey.title': 'Star in a Bottle',
    'advancements.starhaven.first_fusion_journey.description': 'Cross between planets on a lit Fusion Drive.',
}

for eid, (typ, speed, fuel, best, weak) in ENGINES.items():
    LANG[f'propulsion.starhaven.type.{eid}'] = typ
    LANG[f'propulsion.starhaven.speed.{eid}'] = speed
    LANG[f'propulsion.starhaven.fuel.{eid}'] = fuel
    LANG[f'propulsion.starhaven.best.{eid}'] = best
    LANG[f'propulsion.starhaven.weak.{eid}'] = weak

# sentences appended once to existing texts
APPEND = {
    'research.starhaven.research_halcyon_survey.unlocks': ' Stage 6: the Fusion Drive.',
    'research.starhaven.research_zephyrian_aerology.unlocks': ' Stage 6: the Fold Drive Mk II (rebuilt from an Interstellar Drive).',
}

HANDBOOK = {
    'propulsion': ('Propulsion',
        'Every journey has a climb-out and approach (the phase) and, between planets or stars, a deep-space cruise. Each '
        'part runs on the best engine your ship has for it; engines never multiply. Compare them at a Shipyard Console '
        '(Engines tab) or on the Odyssey\'s Engines page, with real example journeys for your ship.\n'
        'ENGINE · TIME · FUEL · COST TO RUN · SHIPS\n'
        '• Chemical (no module) · standard · standard · nothing, no slot · all\n'
        '• Efficient Engine · — · −20 % everywhere · a slot · all\n'
        '• Deep-Space Drive · −25 % between planets · −25 % between planets · needed for Jupiter and Saturn · all\n'
        '• Ion Drive · −45 % everywhere, −20 % between stars · — · nothing · all\n'
        '• Fusion Drive · cruise between planets ×0.35 · +250 ignition × ship factor · containment energy per second of '
        'cruise (Wayfarer 100 E/s, Odyssey 400 E/s; the Condor pays fuel) · Wayfarer, Condor, Odyssey\n'
        '• Interstellar Drive · makes the jump between stars · −60 % between stars · — · vessels\n'
        '• Fold Drive Mk II · between stars ×0.65 · −70 % between stars · fold charge per light year (Wayfarer 600 E, '
        'Odyssey 3,000 E) · vessels\n'
        'Standard times: surface ↔ orbit 20 s; Earth ↔ Moon 1 min; a giant ↔ its moons 45 s; Earth → Mars 3 min, → Jupiter '
        '8 min, → Saturn 11.5 min; Sol → Halcyon 20 min, → Elysian 28 min. Farther always takes longer.\n'
        'Which to fit: rockets and the Efficient Engine for surface work; the Ion Drive for quick hops everywhere; the '
        'Fusion Drive for the outer planets (Saturn in 4.5 min) if you keep the battery charged; the Fold Drive Mk II for '
        'far stars. Energy is never free: the charges come from the battery, which a powered dock, the engineering '
        'generator or the Odyssey\'s reactor fill.\n'
        'Getting them: the Fusion Drive after Halcyon Survey research (rhenium, abyssal nodules, superconductors); the '
        'Fold Drive Mk II after Zephyrian Aerology research - it rebuilds your Interstellar Drive with Zephyrian windglass, '
        'so you reach Elysian with the standard drive first.\n'
        'Route plans: "Galaxy…" in Navigation (or on the Odyssey\'s bridge) opens the map for your ship. + adds up to 5 '
        'stops; the plan shows each leg\'s time, fuel and charge, where fuel can be had at each stop, the dangers there, '
        'and the way back. It only advises: "Go" returns to Navigation with the destination selected, and you launch.'),
}

ODYSSEY_ENGINES = ('The Odyssey has 8 upgrade slots, fitted by a captain at the engineering console (it never docks at a '
                   'Shipyard): Fuel Pod, Efficient Engine, Battery Pack, Oxygen Tanks, shielding, Deep-Space Drive, Ion '
                   'Drive, the Fusion Drive (400 E per second of cruise from its battery) and, for other stars, the '
                   'Interstellar Drive or the Fold Drive Mk II (3,000 E per light year). It burns three times a shuttle\'s '
                   'base fuel on each route. The Engines page compares them with real journeys for the flagship.')


def models():
    for i in ITEMS:
        write(os.path.join(ASSETS, 'models', 'item', f'{i}.json'),
              {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{i}'}})


def advancement():
    write(os.path.join(DATA, 'starhaven', 'advancement', 'first_fusion_journey.json'), {
        'display': {
            'icon': {'id': 'starhaven:upgrade_fusion_drive'},
            'title': {'translate': 'advancements.starhaven.first_fusion_journey.title'},
            'description': {'translate': 'advancements.starhaven.first_fusion_journey.description'},
            'frame': 'goal',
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
    anchor = 'galaxy'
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
    if 'handbook.starhaven.odyssey_engines.text' in book['text']:
        book['text']['handbook.starhaven.odyssey_engines.text'] = ODYSSEY_ENGINES
    lang['handbook.starhaven.odyssey_engines.text'] = ODYSSEY_ENGINES
    write(src, book)
    out = os.path.join(ASSETS, 'handbook.json')
    with open(out, encoding='utf-8') as f:
        asset = json.load(f)
    for cid in chapters:
        if cid not in asset['chapters']:
            before = chapters[chapters.index(cid) - 1]
            asset['chapters'].insert(asset['chapters'].index(before) + 1 if before in asset['chapters'] else len(asset['chapters']), cid)
    write(out, asset)


def main():
    models()
    advancement()
    lang_path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(lang_path, encoding='utf-8') as f:
        lang = json.load(f)
    lang.update(LANG)
    for key, sentence in APPEND.items():
        if key in lang and sentence.strip() not in lang[key]:
            lang[key] = lang[key] + sentence
    handbook(lang)
    write(lang_path, lang)
    print(f'{len(ITEMS)} item models, 1 advancement, {len(LANG)} text entries, {len(HANDBOOK)} handbook chapter')


if __name__ == '__main__':
    main()
