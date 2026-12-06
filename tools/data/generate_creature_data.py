#!/usr/bin/env python3
"""Stage 5C/5E wildlife text (Europa and Halcyon): entity names, PDA database entries (behaviour, habitat, adaptations, useful materials) and
the in-game warnings. Merges into en_us.json (sorted, like the other data scripts); only adds/updates these keys.

Run: python3 tools/data/generate_creature_data.py
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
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
    # ---- Halcyon (Stage 5E)
    'mossback': ('Mossback', (
        'Behaviour: grazes moss in small herds that keep together and drop their heads to feed as one. Calm; runs only '
        'when hurt.',
        'Habitat: Viridia, the jungle and highlands, on soil.',
        'Adaptations: six legs, a spoon muzzle, living moss on its back, lit cheek spots.',
        'Materials: none. Peaceful.')),
    'spore_crawler': ('Spore Crawler', (
        'Behaviour: crawls slowly between sporebells. Come close and it curls up and puffs a harmless spore cloud.',
        'Habitat: Viridia, the spore hollows.',
        'Adaptations: puffball caps that glow like sporebells; eyes on stalks.',
        'Materials: none. Give it a moment.')),
    'parasol_glider': ('Parasol Glider', (
        'Behaviour: hangs upside down under parasol caps and glides from cap to cap. Takes off with a whistle when '
        'approached.',
        'Habitat: Viridia, the jungle canopy under the caps.',
        'Adaptations: a ringed membrane that glows at the rim; a steering tail tuft.',
        'Materials: none. Harmless.')),
    'glowmoth': ('Glowmoth', (
        'Behaviour: comes out at night to flutter around glowfronds and lamps; rests on the ground by day.',
        'Habitat: Viridia, wherever glowfronds grow.',
        'Adaptations: glowing eyespots and tail tips; feathered gold antennae.',
        'Materials: none. Hold up a torch.')),
    'reefdart': ('Reefdart', (
        'Behaviour: schools over the reefs behind a leader. Scatters from swimmers but comes back to circle subs.',
        'Habitat: Neridia, shallow water over coral, kelp and tide fans.',
        'Adaptations: a tall flat body that turns fast; lit gill spots.',
        'Materials: none. Harmless.')),
    'lantern_slug': ('Lantern Slug', (
        'Behaviour: crawls the floor of the kelp beds, grazing lantern kelp. Very slow, very peaceful.',
        'Habitat: Neridia, kelp beds in the shallows.',
        'Adaptations: its back fingers store the kelp\'s light and glow.',
        'Materials: none. Leave the kelp for it.')),
    'deepwing': ('Deepwing', (
        'Behaviour: a great ray that flies the trenches with slow wingbeats, drifting to the warm vents. Curious about '
        'subs.',
        'Habitat: Neridia, deep trench water. Rare: one per wide area.',
        'Adaptations: wing margins lined with lights; a filter mouth.',
        'Materials: none. Worth the dive.')),
    'seep_crab': ('Seep Crab', (
        'Behaviour: picks at methane seeps on the shore and scuttles sideways away from anyone who comes close.',
        'Habitat: Neridia, sandy beaches beside methane seeps.',
        'Adaptations: hydrate spots glow like the seeps; one big claw.',
        'Materials: none. Harmless.')),
    'cloudbell': ('Cloudbell', (
        'Behaviour: drifts in slow pulses around and under the islands, never far from rock.',
        'Habitat: Aetheris, the air around the floating islands.',
        'Adaptations: a gas bladder with a glowing heart; trailing tendrils.',
        'Materials: none. Harmless.')),
    'shardwing': ('Shardwing', (
        'Behaviour: flies in small flocks that graze the aether crystals, chiming as they go. Scatters if approached.',
        'Habitat: Aetheris, near crystals over and under the islands.',
        'Adaptations: crystal wings and spines; a crystal-cutting beak.',
        'Materials: none. Listen for the chime.')),
    'cinder_skink': ('Cinder Skink', (
        'Behaviour: basks at the edge of the lava (never in it) and darts away from anyone close.',
        'Habitat: Vulkar, basalt and ash beside lava rivers.',
        'Adaptations: heat-proof scales with glowing ember seams.',
        'Materials: none. Harmless.')),
    'ash_delver': ('Ash Delver', (
        'Behaviour: surfaces from the ash to sniff the air, then sinks back. Hides in the ash when someone comes close.',
        'Habitat: Vulkar, the ash wastes.',
        'Adaptations: spade forelimbs, a feeler-ringed snout, heat-pit eyes.',
        'Materials: none. Watch for the ash spray.')),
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
# update in place and append new keys at the end (other data scripts own the file's order; keep diffs small)
lang.update(T)
with open(LANG, 'w') as f:
    json.dump(lang, f, ensure_ascii=False, indent=2)
    f.write('\n')
print(f'creature text written ({len(T)} entries)')
