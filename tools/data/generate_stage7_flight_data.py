#!/usr/bin/env python3
"""Stage 7K flight amendment (docs/STAGE7_AMENDMENT_FLIGHT.md): every English text of ground maneuvering, the launch
countdown, landing-pad trips and orbital repositioning; the Navigation Surface tab and the pad page; the hints and
advancements; and the handbook text that used to describe Stage 5's manual local flight (merged into
tools/data/handbook_en.json and assets/starhaven/handbook.json).

The Stage 5 local-flight keys it rewrites used to live in generate_stage5_data.py; they are owned here now. Other
generators that mentioned local flight (Stage 6 hangar bays, Stage 7C orbital wrecks) carry the new wording too.

Run: python3 tools/data/generate_stage7_flight_data.py      (idempotent)
"""
import json
import os

import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)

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


NAV = 'screen.starhaven.ui.nav.'
PAD = 'screen.starhaven.ui.pad.'

LANG_KEYS = {
    # ---- the ship key (same id as Stage 5's take-off key, so a player's binding is kept)
    'key.starhaven.takeoff': 'Ship: ground maneuver / set down / abort countdown',
    # ---- HUD
    'hud.starhaven.flight_ready': '[%s] ground maneuver · trips and journeys: Navigation',
    'hud.starhaven.flight_descending': 'Setting down…',
    'hud.starhaven.countdown': 'Launch in %s',
    'hud.starhaven.countdown_abort': '[%s] abort the countdown',
    'hud.starhaven.ignition': 'Ignition: thrust building on the clamps',
    'hud.starhaven.liftoff': 'Lift-off',
    'hud.starhaven.maneuver': 'Ground maneuvering',
    'hud.starhaven.maneuver_stats': '%s m up · %s of %s m from the landing spot · fuel %s / %s',
    'hud.starhaven.maneuver_keys': '%1$s/%2$s move · %3$s/%4$s turn · hold %5$s to slide',
    'hud.starhaven.maneuver_setdown': '[%s] set down (docks on a pad within 2 blocks)',
    'hud.starhaven.maneuver_limit.radius': 'Edge of the 24-block area: a pad trip goes further',
    'hud.starhaven.maneuver_limit.cliff': 'Too steep: the ship does not climb cliffs',
    'hud.starhaven.maneuver_limit.drop': 'A drop ahead: the ship does not go over edges',
    'hud.starhaven.maneuver_limit.water': 'Water or lava below: no ground to park over',
    'hud.starhaven.maneuver_limit.obstacle': 'Something is in the way',
    'hud.starhaven.maneuver_limit.band': 'Too far above or below the landing spot',
    # ---- messages
    'message.starhaven.maneuver_started': 'Ground maneuvering: the ship moves slowly near its landing spot. %s sets it down.',
    'message.starhaven.maneuver_not_here': 'No maneuvering here: only on a world, in an orbit or in your Odyssey\'s hangar.',
    'message.starhaven.maneuver_low_fuel': 'Not enough fuel to lift off the ground (%s).',
    'message.starhaven.flight_no_fuel': 'Out of fuel: the ship sets down where it is. Bring fuel canisters (pour them in at the cockpit).',
    'message.starhaven.flight_landed': 'Set down. %2$s fuel left.',
    'message.starhaven.flight_docked': 'Docked on %s. %s fuel left.',
    'message.starhaven.autoland': 'Lining up on %s…',
    'message.starhaven.landing_here': 'Setting down here.',
    'message.starhaven.countdown_started': 'Launch countdown: %s seconds. %s aborts it until ignition.',
    'message.starhaven.lane_return': 'Your ship finished its crossing while you were away. You are back beside it where it landed.',
    'message.starhaven.countdown_aborted': 'Countdown aborted. Every unit of fuel is back in the tanks.',
    'message.starhaven.countdown_no_pilot': 'Countdown aborted: nobody at the controls.',
    # retired Stage 5 texts (keys kept so nothing shows a raw key; no longer used by the game)
    'message.starhaven.flight_started': 'Ground maneuvering.',
    'message.starhaven.flight_low_fuel': 'Not enough fuel (%s).',
    'message.starhaven.flight_not_here': 'Not here.',
    'message.starhaven.autoland_blocked': 'Something is in the way: setting down straight instead.',
    'hud.starhaven.flight_on': 'Ground maneuvering',
    'hud.starhaven.flight_stats': '%s m/s · %s m above ground · fuel %s / %s',
    'hud.starhaven.flight_keys': '[%s] set down',
    'key.starhaven.land': 'Ship: set down (retired)',
    # ---- trips
    'trip.starhaven.hop_started': 'Autopilot: hopping to %s, about %s. Sit back: the ship flies itself.',
    'trip.starhaven.reposition_started': 'Autopilot: up to orbit and down near %s, %s, about %s.',
    'trip.starhaven.region_name': 'Region near %s, %s',
    'trip.starhaven.region_not_here': 'Orbital repositioning only works on a world or in its orbit.',
    'trip.starhaven.region_too_close': 'Too close for an orbital trip (at least %s blocks): ground maneuver or use a pad.',
    'trip.starhaven.region_too_far': 'Too far for one orbital trip (at most %s blocks).',
    'trip.starhaven.region_border': 'That is at the edge of the world.',
    'trip.starhaven.no_site': 'No safe, open ground found near %s, %s: launch called off, fuel returned.',
    'trip.starhaven.pad_too_close': 'Closer than %s blocks: ground maneuver there instead.',
    'trip.starhaven.pad_unknown': 'You have not established this pad: go there and establish it at its Docking Port.',
    'trip.starhaven.pad_obstructed': 'The pad is obstructed: a %s needs its whole footprint clear.',
    'trip.starhaven.pad_roofed': 'Something is above the pad: an automated landing needs open sky.',
    'trip.starhaven.establish_surface_only': 'Only pads on a world\'s surface are landing-pad destinations.',
    'trip.starhaven.established': '%s is established: your pad trips can go there now.',
    'trip.starhaven.wreck_sighted': 'Derelict satellite sighted, %s blocks away. Navigation\'s Surface tab lists it now: a '
                                    'short hop parks the ship beside it.',
    'trip.starhaven.wreck_name': 'Derelict satellite %s',
    'trip.starhaven.wreck_close': 'Within reach (closer than %s blocks): step out on a tether, or ground maneuver with G.',
    'trip.starhaven.wreck_gone': 'Nothing is left of that derelict.',
    'trip.starhaven.wreck_unknown': 'You have not sighted this derelict yet.',
    'trip.starhaven.wreck_started': 'Autopilot: a short hop to derelict satellite %s, about %s.',
    'trip.starhaven.wreck_arrived': 'Keeping station beside the derelict. Step out on a tether and spacewalk across to its '
                                    'open hatch.',
    # ---- Docking Port
    'dock.starhaven.pad_trips': 'Pad trips…',
    'dock.starhaven.pad_trips_on': 'Pad trips ✔',
    'dock.starhaven.pad_trips_tip': 'Establish this pad as a destination of your automated pad trips, and name it.',
    'dock.starhaven.pad_trips_on_tip': 'You established this pad: your pad trips can come here.',
    # ---- the pad page
    PAD + 'title': 'Landing pad',
    PAD + 'name': 'Name',
    PAD + 'status_new': 'Not yet a destination of your pad trips.',
    PAD + 'status_established': 'Established: your pad trips can come here.',
    PAD + 'explain': 'A pad becomes a destination only after you have been here. Establish it and your ship can hop here '
                     'from anywhere on this world: the autopilot takes off, flies and lands on it.',
    PAD + 'check_surface': 'On a world\'s surface',
    PAD + 'check_clear': 'Clear for a Skylark, open sky above',
    PAD + 'check_allowed': 'You may use this pad',
    PAD + 'check_private': 'Private pad of %s',
    PAD + 'trips_help': 'Landing here with you aboard also establishes it. Each player establishes their own pads.',
    PAD + 'name_help': 'Names show in Navigation (up to 32 characters).',
    PAD + 'name_owner': 'Only %s can rename this pad.',
    PAD + 'establish': 'Establish',
    PAD + 'update': 'Save name',
    PAD + 'establish_tip': 'Make this pad a destination of your pad trips.',
    PAD + 'not_ready': 'This pad cannot be established yet.',
    PAD + 'back': 'Back',
    # ---- Navigation: the Surface tab
    NAV + 'tab.surface': 'Surface',
    NAV + 'surface_here': '%s · ship at %s, %s',
    NAV + 'surface_here_orbit': '%s · ship at %s, %s (in orbit)',
    NAV + 'surface_help': 'Pads: hop to a pad you established. Map: up to orbit and down in another region.',
    NAV + 'surface_help_hangar': 'The hangar\'s bays: the ship docks itself.',
    NAV + 'surface_hangar': 'In the hangar the bays are your pads.',
    NAV + 'surface_pick': 'Pick a pad or a point on the map.',
    NAV + 'pads_head': 'Your pads',
    NAV + 'bays_head': 'Hangar bays',
    NAV + 'pads_none': 'No pads yet. Visit a Docking Port on this world and establish it (Pad trips…).',
    NAV + 'wrecks_head': 'Derelicts sighted',
    NAV + 'wrecks_none': 'No derelicts sighted in this orbit. Come within about 100 blocks of one (look for its blinking '
                         'beacon) and it is listed here. Docks in orbit are journeys: see the Sol tab.',
    NAV + 'kind_wreck': 'Short hop to a derelict (autopilot, station-keeping)',
    NAV + 'wreck_note': 'The ship keeps station a dozen blocks from the wreck. The rest is a tethered spacewalk to its '
                        'open hatch.',
    NAV + 'kind_pad': 'Landing-pad trip (autopilot)',
    NAV + 'kind_region': 'Orbital repositioning (autopilot)',
    NAV + 'blocks': '%s blocks',
    NAV + 'pad_note': 'Countdown, lift-off, a short hop and a landing on the pad. Everyone aboard rides along.',
    NAV + 'region_note': 'The ship lands on safe, open ground near the point. What is there is only known when you arrive.',
    NAV + 'region_note_orbit': 'The ship keeps station near that point of the orbit.',
    NAV + 'ring': '%s',
    NAV + 'region_tip': '%s, %s blocks',
    NAV + 'region_ok': '%s fuel · %s',
    NAV + 'regionmap_says': 'Region map. Chosen: %s',
    NAV + 'compass.n': 'N', NAV + 'compass.ne': 'NE', NAV + 'compass.e': 'E', NAV + 'compass.se': 'SE',
    NAV + 'compass.s': 'S', NAV + 'compass.sw': 'SW', NAV + 'compass.w': 'W', NAV + 'compass.nw': 'NW',
    # ---- hints
    'hint.starhaven.local_flight.title': 'Ground maneuvering',
    'hint.starhaven.local_flight.text': 'W/S move, A/D turn, Sprint + A/D slides. The ship hovers low, follows the ground and stays near '
                                        'its landing spot. G sets down (onto a pad within 2 blocks). Further trips: Navigation, Surface.',
    'hint.starhaven.launch_countdown.title': 'Launch countdown',
    'hint.starhaven.launch_countdown.text': 'Every launch counts down from 5. Press G before ignition to abort: all fuel goes back into '
                                            'the tanks. Then the engines build thrust and the ship lifts off.',
    'hint.starhaven.pad_trips.title': 'Pad trips',
    'hint.starhaven.pad_trips.text': 'This pad is now a destination. From anywhere on this world, Navigation\'s Surface tab hops your '
                                     'ship here on autopilot.',
    'hint.starhaven.derelict_sighted.title': 'Derelict sighted',
    'hint.starhaven.derelict_sighted.text': 'Wrecks you have seen become destinations in that orbit. In the pilot seat open '
                                            'Navigation, Surface, pick the derelict and Launch: the ship hops over and keeps '
                                            'station beside it.',
    'hint.starhaven.orbital_reposition.title': 'Orbital repositioning',
    'hint.starhaven.orbital_reposition.text': 'Navigation\'s Surface map takes the ship up to orbit and down in another region of this '
                                              'world, on safe open ground near the point you pick.',
    # ---- advancements
    'advancements.starhaven.local_flight.title': 'Steady Hands',
    'advancements.starhaven.local_flight.description': 'Ground-maneuver your ship into position.',
    'advancements.starhaven.pad_established.title': 'Port of Call',
    'advancements.starhaven.pad_established.description': 'Establish a landing pad as a destination of your pad trips.',
    'advancements.starhaven.pad_trip.title': 'Short Hop',
    'advancements.starhaven.pad_trip.description': 'Take an automated trip from one landing pad to another.',
    'advancements.starhaven.orbital_reposition.title': 'Over the Horizon',
    'advancements.starhaven.orbital_reposition.description': 'Reposition your ship by orbit to another region of a world.',
}

LOCAL_FLIGHT = ('Ground maneuvering and local trips', [
    'Spacecraft are not flown by hand. Near the ground you can park precisely; further away the autopilot flies: a hop '
    'to another landing pad, or up to orbit and down in another region of the same world. Journeys to other worlds go '
    'through Navigation as always.',
    'Ground maneuvering: in the pilot seat of a landed ship press G (you need 2 fuel). The ship lifts a block and a half '
    'and moves slower than walking: W/S forward and back, A/D turn, Sprint with A/D slides sideways. It follows the '
    'ground (never more than 3 blocks above it), does not climb cliffs, go over drops or hover over water and lava, '
    'and stays within 24 blocks of where it last landed. Hovering and moving burn a little fuel. Press G again to set '
    'down: within 2 blocks of a pad you may use, it lines up and docks on it. Nobody climbs out until it is down.',
    'Landing pads: a Docking Port\'s pad on a world becomes a destination only after you have been there. Open the '
    'port, press Pad trips…, name the pad and establish it (it must be clear for a Skylark with open sky above). '
    'Landing on a pad with you aboard establishes it too. Each player establishes pads for themselves; a private pad '
    'stays private.',
    'Pad trips: in Navigation\'s Surface tab pick one of your pads (24 blocks away or more) and press Launch. The fuel '
    'grows with the distance and the gravity, never beyond the cost of going by orbit; the time is shown first. The pad '
    'must be free, unobstructed and big enough for the ship, checked before departure and again at ignition. Everyone '
    'aboard rides along with the cargo, fuel and cabin air, and nobody can step out on the way.',
    'Orbital repositioning: the Surface map offers points in eight directions, 500 to 4,000 blocks away (in an orbit '
    '150 to 1,200). The ship climbs to orbit and comes down on safe, open, dry ground near the point (it looks up to 48 '
    'blocks round it), for the normal fuel up and down. You only choose a place: nothing about what is there is shown '
    'before you arrive. If there is no safe ground, the launch is called off at ignition and the fuel is returned.',
    'Every launch, journeys included, starts with a 5-second countdown: G aborts it and every unit of fuel goes back. '
    'At ignition the engines build thrust on the clamps, the ship lifts off slowly, speeds up and pitches over; a '
    'landing ends with a descent burn, dust and touchdown. Camera shake follows Minecraft\'s Screen Effects slider, '
    'and client.reduced_motion = 1 in config/starhaven.properties turns it off.',
    'In an Odyssey\'s hangar the bays are your pads: the Surface tab lists them and the ship docks itself. Docking into '
    'a hangar from outside and leaving it are journeys in Navigation\'s Sol tab, flown and docked by the autopilot.',
    'Derelict satellites: once you have sighted one in an orbit (within about 100 blocks: look for its blinking beacon), '
    'the Surface tab there lists it. A short timed hop parks the ship a dozen blocks from it; spacewalk across on a '
    'tether for the salvage. Navigation never lists a wreck nobody has seen.',
    'A trip that is cut short by a restart or a disconnect carries on (or lands) when the crew is back.',
])

WRECK_TEXT = ('Once sighted (within about 100 blocks), each is a destination in Navigation\'s Surface tab there: a short '
              'hop parks the ship beside it, then spacewalk across. A beacon light shows where they are.')

# sentence replacements in chapters other generators own (applied to handbook_en.json and those generators)
REPLACEMENTS = [
    (', 120 minutes of air, faster in local flight.', ', 120 minutes of air.'),
    ('It cannot found stations or fly locally.', 'It cannot found stations or make local trips.'),
    ('only the pilot opens Navigation, launches and flies it locally (G to lift off, L to land).',
     'only the pilot opens Navigation, launches, maneuvers it on the ground (G) and plans its pad trips.'),
    (' Inside the hangar you can also fly (G) and land (L) onto a free bay.',
     ' Inside the hangar, Navigation\'s Surface tab moves a shuttle from bay to bay by itself; G maneuvers it on the deck.'),
    ('A shuttle in local flight reaches them; a beacon light shows where they are.',
     WRECK_TEXT),
    ('Reposition a shuttle in the orbit (Navigation, Surface) close to one, then spacewalk across; a beacon light shows '
     'where they are.', WRECK_TEXT),
    ('Then press Launch. Nothing may be above the ship.',
     'Then press Launch: a 5-second countdown starts (G aborts it). Nothing may be above the ship.'),
]

GENERATORS = ['generate_stage6_data.py', 'generate_stage7_planetary_data.py']

HINTS = ['launch_countdown', 'pad_trips', 'orbital_reposition', 'derelict_sighted']


def advancements():
    def adv(name, icon, parent):
        write(os.path.join(DATA, 'advancement', name + '.json'), {
            'display': {'icon': {'id': icon}, 'title': {'translate': f'advancements.starhaven.{name}.title'},
                        'description': {'translate': f'advancements.starhaven.{name}.description'},
                        'frame': 'task', 'show_toast': True, 'announce_to_chat': False},
            'criteria': {'done': {'trigger': 'minecraft:impossible'}},
            'parent': parent})
    adv('local_flight', 'starhaven:skylark_kit', 'starhaven:moon')
    adv('pad_established', 'starhaven:docking_port', 'starhaven:local_flight')
    adv('pad_trip', 'starhaven:docking_port', 'starhaven:pad_established')
    adv('orbital_reposition', 'starhaven:skylark_kit', 'starhaven:local_flight')


def fix_generators():
    for g in GENERATORS:
        path = os.path.join(os.path.dirname(__file__), g)
        with open(path, encoding='utf-8') as f:
            src = f.read()
        out = src
        for old, new in REPLACEMENTS:
            # the generators wrap long strings: only whole sentences on one source line are replaced. Their strings are
            # single-quoted, so an apostrophe is written \' in the source (Stage 7J: an unescaped one broke
            # generate_stage6_data.py); a sentence left unescaped by an older run is repaired too.
            esc = lambda s: s.replace("\\'", "'").replace("'", "\\'")   # noqa: E731
            out = out.replace(esc(old), esc(new)).replace(new, esc(new)) if "'" in new else out.replace(esc(old), new)
        # the Stage 7C wreck sentence is split over two source lines
        new_wreck = ("'Small derelict satellites drift in some staging orbits. Once sighted (within about 100 blocks), each is a '\n"
                     "        'destination in Navigation\\'s Surface tab there: a short hop parks the ship beside it, then spacewalk across. '\n"
                     "        'A beacon light shows where they are.'")
        for old_wreck in ("'Small derelict satellites drift in some staging orbits. A shuttle in local flight reaches them; a beacon light '\n"
                          "        'shows where they are.'",
                          "'Small derelict satellites drift in some staging orbits. Reposition a shuttle in the orbit (Navigation, '\n"
                          "        'Surface) close to one, then spacewalk across; a beacon light shows where they are.'"):
            out = out.replace(old_wreck, new_wreck)
        if out != src:
            with open(path, 'w', encoding='utf-8') as f:
                f.write(out)


def main():
    with open(LANG, encoding='utf-8') as f:
        data = json.load(f)
    data.update(LANG_KEYS)
    data.pop(NAV + 'pads_orbit', None)   # replaced by the sighted-derelicts list
    with open(HANDBOOK, encoding='utf-8') as f:
        book = json.load(f)
    if 'local_flight' not in book['chapters']:
        book['chapters'].append('local_flight')
    title, paras = LOCAL_FLIGHT
    book['text']['handbook.starhaven.local_flight.title'] = title
    book['text']['handbook.starhaven.local_flight.text'] = '\n'.join(paras)
    for k, v in list(book['text'].items()):
        for old, new in REPLACEMENTS:
            v = v.replace(old, new)
        book['text'][k] = v
    for k, v in list(data.items()):
        if k.startswith('handbook.starhaven.') or k.startswith('hint.starhaven.'):
            for old, new in REPLACEMENTS:
                v = v.replace(old, new)
            data[k] = v
    write(HANDBOOK, book)
    write(os.path.join(ASSETS, 'handbook.json'), {'chapters': book['chapters']})
    data.update(book['text'])
    write(LANG, data)
    advancements()
    fix_generators()
    leftovers = [k for k, v in data.items() if 'local flight' in v.lower() or '(L)' in v or 'L to land' in v or 'land with L' in v]
    print(f'Stage 7K flight: {len(LANG_KEYS)} keys, local_flight chapter, 4 advancements; leftovers: {leftovers}')


if __name__ == '__main__':
    main()
