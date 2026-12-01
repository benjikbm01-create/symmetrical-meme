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

# Four short lines each (behaviour, habitat, adaptations, materials): the PDA's detail pane holds about 13 lines.
SPECIES = {
    'frostglint': ('Frostglint', (
        'Behaviour: schools under the ice behind a leader. Scatters from swimmers, subs and Ribbonjaws, but comes '
        'back to watch a sub\'s lights.',
        'Habitat: Europa, the top 14 blocks of water under the ice.',
        'Adaptations: cyan flank lights keep the school together; a lit lure.',
        'Materials: none. Harmless.')),
    'ventshell': ('Ventshell Grazer', (
        'Behaviour: walks from vent to vent, grazing the warm rock. Slow and peaceful; shy of bright lamps.',
        'Habitat: Europa, the sea floor beside hydrothermal vents.',
        'Adaptations: sulfur-crusted plates; amber heat pits find the warmest rock.',
        'Materials: none (its crust is vent sulfide).')),
    'lantern_bell': ('Lantern Bell', (
        'Behaviour: pulses slowly through flooded ice caves and drifts toward lamps and headlights.',
        'Habitat: Europa, dark water enclosed by ice, inside the shell.',
        'Adaptations: a glassy bell around a glowing core; beaded tentacles.',
        'Materials: none. It does not sting.')),
    'ribbonjaw': ('Ribbonjaw', (
        'Behaviour: hunts Frostglints near the floor. Come close and it flashes and gapes: back away. Linger and it '
        'nips once (1 heart), then leaves. Never through a hull.',
        'Habitat: Europa, mid-water near the sea floor.',
        'Adaptations: ribbon fins, four eyes, needle teeth.',
        'Materials: none. Give it room.')),
    'veilwhale': ('Veilwhale', (
        'Behaviour: a gentle giant that cruises the deep, filtering plankton with its mouth wide open. Curious about '
        'subs; ignores swimmers.',
        'Habitat: Europa, deep open water. Very rare: one per wide area.',
        'Adaptations: veil fins with lit hems, glowing filter combs.',
        'Materials: none. Worth the dive.')),
}

T = {
    'discovery.starhaven.unknown_lifeform': 'Unknown lifeform',
    'message.starhaven.creature.ribbonjaw_warning': 'A Ribbonjaw is flashing a warning at you - back away, or it will bite.',
}
for sid, (name, paragraphs) in SPECIES.items():
    T[f'entity.starhaven.{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}'] = name
    T[f'discovery.starhaven.creature_{sid}.text'] = '\n'.join(paragraphs)

with open(LANG) as f:
    lang = json.load(f, object_pairs_hook=collections.OrderedDict)
lang.update(T)
lang = collections.OrderedDict(sorted(lang.items()))
with open(LANG, 'w') as f:
    json.dump(lang, f, ensure_ascii=False, indent=2)
    f.write('\n')
print(f'creature text written ({len(T)} entries)')
