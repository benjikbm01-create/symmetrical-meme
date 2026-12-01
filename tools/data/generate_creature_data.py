#!/usr/bin/env python3
"""Stage 5C wildlife text: entity names, PDA database entries (behaviour, habitat, adaptations, useful materials) and
the in-game warnings. Merges into en_us.json (sorted, like the other data scripts); only adds/updates these keys.

Run: python3 tools/data/generate_creature_data.py
"""
import collections
import json
import os

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
LANG = os.path.join(ROOT, 'src/main/resources/assets/starhaven/lang/en_us.json')

SPECIES = {
    'frostglint': ('Frostglint', (
        'Behaviour: schools of four to eight dart just under the ice, following a leader. They scatter from swimmers, '
        'moving vehicles and Ribbonjaws, but drift back to look at a submersible\'s lights from a few blocks away.',
        'Habitat: Europa, the first fourteen blocks of water under the ice shell.',
        'Adaptations: a row of cyan photophores on each flank keeps the school together in the dark; the bead on the '
        'brow lures the ice algae it grazes.',
        'Useful materials: none. Harmless; best left to swim.')),
    'ventshell': ('Ventshell Grazer', (
        'Behaviour: walks the sea floor from vent to vent and grazes the bacterial mats on the warm rock. Slow and '
        'peaceful; backs away from bright lamps.',
        'Habitat: Europa\'s hydrothermal vent fields, on the floor within a few blocks of a vent.',
        'Adaptations: overlapping basalt-brown plates crusted with sulfur shrug off the hot, acidic water; two rows of '
        'amber heat pits on its head find the warmest rock.',
        'Useful materials: none. Its crust is the same sulfide you can mine from the vents.')),
    'lantern_bell': ('Lantern Bell', (
        'Behaviour: drifts in slow pulses through the flooded ice caves, and drifts toward lights - helmet lamps, a '
        'torch in hand, a submersible\'s headlights.',
        'Habitat: Europa, water inside the ice shell: caves and crevices enclosed by ice, away from bright light.',
        'Adaptations: a glassy bell with a glowing gold core; four rim flaps flare and squeeze to push it along, and '
        'beaded tentacles sweep up frost plankton.',
        'Useful materials: none. It does not sting.')),
    'ribbonjaw': ('Ribbonjaw', (
        'Behaviour: an ambush hunter of the mid-water that keeps a territory near the floor and hunts Frostglints. '
        'When a swimmer comes close it turns broadside, gapes and flashes magenta chevrons with a ringing call. Back '
        'away and it calms down; stay within a few blocks for several seconds and it nips once (a heart of damage), '
        'then retreats. It never bites through a submersible\'s hull.',
        'Habitat: Europa, mid-water within ten blocks of the sea floor, under deep water.',
        'Adaptations: three blocks of ribbon-like body with a continuous fin above and below; four green eyes; needle '
        'teeth in an underslung jaw.',
        'Useful materials: none. Give it room.')),
    'veilwhale': ('Veilwhale', (
        'Behaviour: a gentle giant that cruises slowly through open water, opening its great mouth now and then to '
        'filter the drifting life of the dark. Curious about submersibles: it may turn to circle one. Ignores swimmers.',
        'Habitat: Europa, deep open water far below the ice and well above the floor. Very rare: at most one in a '
        'wide area.',
        'Adaptations: wing-like veil fins with glowing hems, a curtain of luminous filter combs, violet photophores '
        'along its flanks.',
        'Useful materials: none. A sight worth the dive.')),
}

T = {
    'discovery.starhaven.unknown_lifeform': 'Unknown lifeform',
    'message.starhaven.creature.ribbonjaw_warning': 'A Ribbonjaw is flashing a warning at you - back away, or it will bite.',
}
for sid, (name, paragraphs) in SPECIES.items():
    T[f'entity.starhaven.{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}.text'] = '\n\n'.join(paragraphs)

with open(LANG) as f:
    lang = json.load(f, object_pairs_hook=collections.OrderedDict)
lang.update(T)
lang = collections.OrderedDict(sorted(lang.items()))
with open(LANG, 'w') as f:
    json.dump(lang, f, ensure_ascii=False, indent=2)
    f.write('\n')
print(f'creature text written ({len(T)} entries)')
