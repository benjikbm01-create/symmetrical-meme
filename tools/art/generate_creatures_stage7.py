#!/usr/bin/env python3
"""Box models of the Stage 7F hunters (the Scorchback of Infernum, the Riftcrawler of Umbra), on the creature pipeline
of generate_creatures.py (imported, not changed): every creature is a tree of boxes in ship space (texels; x = left,
y = up from the feet, z = tail (+) / nose (-)); this script paints the atlas and the glowing layer by deliberate rules
(no noise), writes src/main/java/com/starhaven/client/wildlife/WildlifeCreatureGeometry.java, and renders the previews
(docs/art/creature_preview_<id>.png) and the review sheet docs/art/contact_sheet_creatures_stage7.png.

Run:  python3 tools/art/generate_creatures_stage7.py

ANIMATED PARTS (the animators are in client/wildlife/WildlifeCreatures.java; ANIMS below mirror them for the previews)
  scorchback   body > head > jaw (xRot: opens when it hunts = display); body > crest (xRot: lies flat, raised to hunt);
               body > leg_l0..2 / leg_r0..2 (tripod gait, yRot) > foot_*; body > tail_1 > tail_2 (sway)
  riftcrawler  body > head; body > arm_left / arm_right (xRot: folded, raised to strike = display) > blade_* (open);
               body > leg_l0..2 / leg_r0..2 (yRot swing) > shin_* (xRot lift); body > abdomen (bob)
"""
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import generate_creatures as gc  # noqa: E402
from generate_creatures import Creature, lp, side_face, ramp, rgba, hl, hexc, CLEAR, generate, java_for, label  # noqa: E402
import generate_vehicle_models as gvm  # noqa: E402

ROOT = gc.ROOT
TEX_DIR = gc.TEX_DIR
DOC_DIR = gc.DOC_DIR
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/wildlife/WildlifeCreatureGeometry.java')

# ---------------------------------------------------------------------------------------------- palettes
SB_ROCK = ramp('120e0e', '201a18', '2e2622', '403630', '5a4c42')     # scorchback: basalt plates
SB_SKIN = ramp('1a1210', '2a1c16', '3c2a20', '54392a', '6e4a34')     # scorchback: hide between the plates
SB_SLAG = ramp('5a1404', 'a8340a', 'f06a14', 'ffb040', 'fff0b0')     # scorchback: glowing slag seams
RC_SHELL = ramp('08060e', '120e1c', '1e182e', '2e2644', '463a64')    # riftcrawler: near-black carapace
RC_LIMB = ramp('0e0c14', '1a1626', '2a2438', '3c3450', '5a4e74')     # riftcrawler: legs
RC_VIO = ramp('2a0c4a', '4a1c7c', '7a3cc0', 'b07af0', 'ecd4ff')      # riftcrawler: violet seams and eyes
RC_BONE = ramp('4a4658', '6e6a80', '9894a8', 'c4c0d0', 'eeeaf6')     # riftcrawler: the pale blades

G_EMBER = (255, 140, 40, 255)
G_EMBER_DIM = (150, 60, 14, 255)
G_VIOLET = (180, 120, 255, 255)
G_EYE_GOLD = (255, 220, 90, 255)

SB_LEG_Z = (-5, 0, 5)
RC_LEG_Z = (-3, 0.5, 4)


# ============================================================================================== SCORCHBACK
def build_scorchback():
    """Scorchback: a lean, low six-legged hunter of Infernum's fissure fields. Armoured in charcoal basalt plates split by
    glowing slag seams, a wedge head with gold slit eyes and a jaw that glows inside when it opens, a crest of dark
    spines lying along the neck (raised when it hunts) and a heavy tail ending in a glowing tip."""
    s = Creature('scorchback', 'Scorchback', center=8.0, bbox=(1.1, 0.9))
    body = s.top('body', pivot=(0, 8, 0))
    s.box(body, 'torso', (-4.5, -3, -8), (9, 6, 16), 'hide', part='torso')          # y 5..11
    for i, zz in enumerate((-7, -3, 1, 5)):
        s.box(body, f'plate_{i}', (-3.5, 3, zz), (7, 1, 3), 'plate')
    crest = s.frame(body, 'crest', pivot=(0, 4, -6), rot=(72, 0, 0))               # lies back along the spine
    s.box(crest, 'spines', (-0.5, 0, -1), (1, 7, 7), 'crest')
    head = s.frame(body, 'head', pivot=(0, 0, -8))
    s.box(head, 'skull', (-3, -1.5, -6), (6, 4, 6), 'hide', part='skull')
    s.box(head, 'snout', (-2, -1.5, -9), (4, 3, 3), 'snout')
    jaw = s.frame(head, 'jaw', pivot=(0, -1.5, -1))
    s.box(jaw, 'jaw_box', (-2.5, -1, -8), (5, 1, 8), 'jaw')
    for i, zz in enumerate(SB_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 4.5, -2, zz))
            s.box(leg, 'upper', (0 if side > 0 else -3, -1.5, -1.5), (3, 3, 3), 'hide', part='leg')
            foot = s.frame(leg, f'foot_{tag}{i}', pivot=(side * 3, 0, 0))
            s.box(foot, 'foot', (-1, -6, -1), (2, 6, 2), 'hide', part='foot')
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 8), rot=(-12, 0, 0))
    s.box(t1, 'tail_a', (-2, -1.5, 0), (4, 3, 7), 'hide', part='tail')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 7), rot=(-10, 0, 0))
    s.box(t2, 'tail_b', (-1, -1, 0), (2, 2, 6), 'tail_tip')
    s.paint = paint_scorchback
    s.preview_scale = 8
    s.pose_view = (0.8, 0.7, 0.6)
    return s


def paint_scorchback(c):
    m = c.mat
    em = {}
    if m == 'hide':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'skull' and side_face(c) and hl(w) in (1, 2) and abs(v - 2.6) < 0.5:
            return hexc('ffe08a'), {'lights': G_EYE_GOLD}                       # slit eyes
        if c.bottom:
            return SB_SKIN[1], em
        if part == 'torso':
            # plates split by seams: lengthwise seams down the flanks, cross seams between the plates
            if side_face(c) and abs(v - 2.0) < 0.5 and hl(w) % 4 != 3:
                return SB_SLAG[3], {'lights': G_EMBER}
            if c.top and hl(w) in (4, 8, 12):
                return SB_SLAG[2], {'lights': G_EMBER}
            if side_face(c) and hl(w) in (4, 8, 12) and v > 2.5:
                return SB_SLAG[2], {'lights': G_EMBER_DIM}
            return (SB_ROCK[3] if c.top else SB_ROCK[2] if v > 2.5 else SB_SKIN[2]), em
        if part == 'tail' and c.top and hl(w) in (2, 5):
            return SB_SLAG[2], {'lights': G_EMBER_DIM}
        if part == 'foot':
            if v < 1.0:
                return hexc('0a0606'), em                                          # claws
            return (SB_ROCK[2] if hl(v) % 3 else SB_SLAG[1]), ({} if hl(v) % 3 else {'lights': G_EMBER_DIM})
        return (SB_ROCK[3] if c.top else SB_ROCK[2]), em
    if m == 'plate':
        u, v, w = lp(c)
        if c.top:
            return (SB_ROCK[4] if (hl(u) + hl(w)) % 4 == 0 else SB_ROCK[3]), em
        return SB_ROCK[2], em
    if m == 'crest':
        u, v, w = lp(c)
        if hl(w) % 2 == 1 or v > 7 - 0.8 * w:
            return CLEAR, em                                                       # separate spines, sloping back
        return (SB_SLAG[3] if v > 5.5 - 0.8 * w else SB_ROCK[1]), ({'lights': G_EMBER} if v > 5.5 - 0.8 * w else em)
    if m == 'snout':
        if c.facing(2, -1):
            return SB_ROCK[1], em
        return SB_ROCK[3] if c.top else SB_ROCK[2], em
    if m == 'jaw':
        u, v, w = lp(c)
        if c.top:
            return SB_SLAG[3], {'lights': G_EMBER}                                 # the glowing maw
        if c.facing(2, -1) and c.i % 2 == 0:
            return hexc('e8dcc4'), em                                              # teeth
        return SB_SKIN[1], em
    if m == 'tail_tip':
        u, v, w = lp(c)
        if w > 3:
            return SB_SLAG[4], {'lights': G_EMBER}
        return SB_ROCK[2], em
    raise ValueError(m)


# ============================================================================================== RIFTCRAWLER
def build_riftcrawler():
    """Riftcrawler: a spindly ambusher of Umbra's rift valleys. A narrow near-black carapace with violet seams, a small
    head with four violet eyes and short mandibles, two raptorial forelimbs folded up under the head with pale blades
    (raised to strike when it hunts), six long jointed legs that hold the body high, and a ribbed abdomen."""
    s = Creature('riftcrawler', 'Riftcrawler', center=10.0, bbox=(1.0, 0.8))
    body = s.top('body', pivot=(0, 10, 0))
    s.box(body, 'thorax', (-3, -2, -5), (6, 4, 10), 'shell', part='thorax')       # y 8..12
    ab = s.frame(body, 'abdomen', pivot=(0, 0.5, 5), rot=(-15, 0, 0))
    s.box(ab, 'abdomen_box', (-3.5, -2.5, 0), (7, 5, 8), 'shell', part='abdomen')
    head = s.frame(body, 'head', pivot=(0, 0, -5))
    s.box(head, 'head_box', (-2.5, -2, -4), (5, 4, 4), 'head')
    s.box(head, 'mandibles', (-2, -2.5, -5.5), (4, 1, 2), 'mandible')
    for side, tag in ((1, 'left'), (-1, 'right')):
        arm = s.frame(body, f'arm_{tag}', pivot=(side * 2.2, -1, -4), rot=(-40, 0, 0))
        s.box(arm, 'arm_box', (-1, -1, -6), (2, 2, 6), 'limb')
        blade = s.frame(arm, f'blade_{tag}', pivot=(0, 0, -6), rot=(150, 0, 0))
        s.box(blade, 'blade_box', (-0.5, -1, 0), (1, 2, 6), 'blade')
    for i, zz in enumerate(RC_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 3, 0, zz))
            s.box(leg, 'upper', (0 if side > 0 else -6, -1, -0.5), (6, 2, 1), 'limb')
            shin = s.frame(leg, f'shin_{tag}{i}', pivot=(side * 6, 0, 0))
            s.box(shin, 'shin', (-1, -10, -1), (2, 10, 2), 'limb', low=1)
    s.paint = paint_riftcrawler
    s.preview_scale = 8
    s.pose_view = (0.8, 0.6, 0.7)
    return s


def paint_riftcrawler(c):
    m = c.mat
    em = {}
    if m == 'shell':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'abdomen':
            if hl(w) % 3 == 1 and (c.top or side_face(c)):
                return RC_VIO[2], {'lights': G_VIOLET}                             # glowing ribs
            return (RC_SHELL[3] if c.top else RC_SHELL[2]), em
        if c.top and abs(u - 3) < 0.6:
            return RC_VIO[3], {'lights': G_VIOLET}                                 # the spine seam
        if c.bottom:
            return RC_SHELL[1], em
        return (RC_SHELL[3] if c.top else RC_SHELL[2]), em
    if m == 'head':
        u, v, w = lp(c)
        if c.facing(2, -1) and c.j in (2, 3) and c.i in (0, 1, 3, 4):
            return RC_VIO[4], {'lights': G_VIOLET}                                 # four eyes
        return (RC_SHELL[4] if c.top else RC_SHELL[2]), em
    if m == 'mandible':
        if c.facing(2, -1):
            return RC_BONE[3], em
        return RC_SHELL[2], em
    if m == 'limb':
        u, v, w = lp(c)
        if c.tags.get('low') and v < 1.0:
            return RC_BONE[2], em                                                  # pale foot tips
        if c.tags.get('low') and v > 8.8:
            return RC_VIO[2], {'lights': (120, 70, 200, 255)}                      # violet knee joints
        return (RC_LIMB[3] if c.top else RC_LIMB[2]), em
    if m == 'knee':
        return RC_VIO[2], {'lights': (120, 70, 200, 255)}
    if m == 'blade':
        u, v, w = lp(c)
        if c.bottom or (side_face(c) and v < 0.5):
            return RC_VIO[3], {'lights': G_VIOLET}                                 # the cutting edge glows faintly
        return (RC_BONE[3] if c.top else RC_BONE[2]), em
    raise ValueError(m)


# ============================================================================================== animations
def anim_scorchback(phase, amount, t, display=0.0):
    a = amount
    out = {'crest': (-1.1 * display, 0, 0), 'jaw': (0.55 * display + 0.05 * math.sin(t * 0.07), 0, 0),
           'head': (0.15 * display, 0.08 * math.sin(t * 0.05), 0),
           'tail_1': (0.1 * display, 0.2 * math.sin(phase * 0.5), 0), 'tail_2': (0, 0.3 * math.sin(phase * 0.5 - 0.6), 0)}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0, 0.45 * a * math.sin(phase + off), 0)
    return out


def anim_riftcrawler(phase, amount, t, display=0.0):
    a = amount
    out = {'arm_left': (-0.9 * display, 0, 0), 'arm_right': (-0.9 * display, 0, 0),
           'blade_left': (-0.9 * display, 0, 0), 'blade_right': (-0.9 * display, 0, 0),
           'abdomen': (0.08 * math.sin(t * 0.08), 0, 0), 'head': (-0.15 * display, 0, 0)}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0, 0.4 * a * math.sin(phase + off), 0)
            out[f'shin_{tag}{i}'] = (-0.25 * a * max(0.0, math.cos(phase + off)), 0, 0)
    return out


ANIMS = {'scorchback': anim_scorchback, 'riftcrawler': anim_riftcrawler}
STATE_POSE = {'scorchback': ('display', 'hunting'), 'riftcrawler': ('display', 'striking')}
BUILDERS = [build_scorchback, build_riftcrawler]


def write_java(creatures):
    body = '\n\n'.join(java_for(c, gc.camel(c.key)) for c in creatures)
    centers = '\n'.join(f'    public static final float {c.key.upper()}_CENTER = {c.center / 16.0!r}F;' for c in creatures)
    src = f'''package com.starhaven.client.wildlife;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of the Stage 7F hunters: one {{@link LayerDefinition}} per species.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_creatures_stage7.py}} — do not edit by hand.</b> The same script paints the
 * atlases ({{@code textures/entity/creature/<id>.png}}) and glowing layers ({{@code <id>_glow.png}}); the animation
 * formulas live in {{@link WildlifeCreatures}} (mirrored by the script's previews).
 *
 * <p>Model space: x = left, -y = up (y = 0 is the entity's feet), -z = forward. {{@code *_CENTER}} is the height
 * (blocks) of the body's middle, the point the renderer pitches the body around.
 */
public final class WildlifeCreatureGeometry {{

{centers}

    private WildlifeCreatureGeometry() {{}}

{body}
}}
'''
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    with open(JAVA_OUT, 'w') as f:
        f.write(src)


def contact_sheet(built):
    rows = []
    for v, tex, emiss in built:
        imgs = []
        for night in (False, True):
            img = gc.bg_render(v, tex, emiss, (1.0, 0.6, 1.1), v.preview_scale, night=night)
            f = min(300 / img.width, 220 / img.height, 1.0)
            if f < 1:
                img = img.resize((int(img.width * f), int(img.height * f)), Image.LANCZOS)
            tile = Image.new('RGB', (300, 220), (16, 20, 26) if night else (196, 206, 214))
            tile.paste(img, ((300 - img.width) // 2, (220 - img.height) // 2))
            imgs.append(label(tile, v.title if not night else 'glow', (40, 46, 54) if not night else (150, 160, 170)))
        rows.append(imgs)
    return gvm.sheet(rows, os.path.join(DOC_DIR, 'contact_sheet_creatures_stage7.png'))


def main():
    gc.ANIMS.update(ANIMS)
    gc.STATE_POSE.update(STATE_POSE)
    os.makedirs(TEX_DIR, exist_ok=True)
    built, creatures = [], []
    for b in BUILDERS:
        v = b()
        creatures.append(v)
        tex, emiss = generate(v)
        tex.save(os.path.join(TEX_DIR, f'{v.key}.png'))
        emiss['lights'].save(os.path.join(TEX_DIR, f'{v.key}_glow.png'))
        out = gc.preview(v, tex, emiss)
        built.append((v, tex, emiss))
        print(f'{v.key}: {len(v.cubes())} boxes, atlas {v.tex_w}x{v.tex_h}, preview {os.path.relpath(out, ROOT)}')
        for w in gc.gst.coplanar_warnings(v):
            print(f'  z-fight: {w}')
    write_java(creatures)
    print('contact sheet', os.path.relpath(contact_sheet(built), ROOT))
    print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}')


if __name__ == '__main__':
    main()
