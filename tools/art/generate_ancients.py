#!/usr/bin/env python3
"""Box models of the ancient guardians (Stage 7E) on the creature pipeline of generate_creatures.py (imported, not
changed): the small sentinel of the ruins and the three great guardians. Every model is a tree of boxes in ship space
(texels; x = left, y = up from the feet, z = tail (+) / nose (-)); this script paints the atlas and the glow layer by
deliberate rules (no noise), writes src/main/java/com/starhaven/client/ancient/AncientGeometry.java and renders the
previews docs/art/ancient_preview_<id>.png. The great guardians' previews and sheet are spoilers: they are written to
docs/screenshots/spoilers/ruins/ (the sentinel's to docs/art/).

Run:  python3 tools/art/generate_ancients.py

ANIMATED PARTS (client/ancient/AncientAnimations.java; model space: x = left, -y = up, -z = forward)
  ancient_sentinel  body > head (look, lens), body > leg_fl/fr/bl/br > shin_* (trot, crouch before a leap)
  bastion_engine    hips > leg_l/leg_r > shin_l/shin_r (stride); hips > torso > plate_l/plate_r (open: the hit window),
                    torso > head, torso > arm_l/arm_r > fore_l/fore_r (raise and slam, spin)
  hollowmaw         body > head > jaw_l/jaw_r (gape), body > seg_1 > seg_2 > seg_3 > seg_4 > tail (sway), legs
  gyre_warden       body > ring_a/ring_b/ring_c (turn), body > plate_0..5 (open outward), body > core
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
TEX_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/entity/ancient')
DOC_DIR = gc.DOC_DIR
SPOIL_DIR = os.path.join(ROOT, 'docs/screenshots/spoilers/ruins')
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/ancient/AncientGeometry.java')

ST = ramp('3a3443', '5d5768', '857f91', 'aca7b8', 'd6d2df')       # ancient stone
AL = ramp('141a17', '25302a', '3b4a40', '5a6d5f', '8aa08c')       # ancient alloy
VE = ramp('1d4a3e', '2e6f5b', '4a9a7e', '78c7a6', 'b6ead2')       # verdigris
CY = ramp('0b3440', '17626f', '27a5b6', '6fe2ee', 'd8fcff')       # glyph cyan
CH = ramp('090c08', '141c12', '22301e', '35482c', '557046')       # chitin
BE = ramp('3c3a2e', '6e6a52', '9c9676', 'c8c2a0', 'ece6c8')       # belly / bone
VI = ramp('22103c', '43246e', '7148b0', 'a88be8', 'eadcff')       # violet
G_CYAN = (110, 235, 250, 255)
G_CYAN_DIM = (40, 130, 150, 255)
G_LIME = (170, 255, 90, 255)
G_LIME_DIM = (70, 130, 40, 255)
G_AMBER = (255, 170, 60, 255)
G_VIOLET = (190, 150, 255, 255)
G_WHITE = (235, 245, 255, 255)


# ============================================================================================== SENTINEL
def build_sentinel():
    """The ruins' sentinel: a knee-high four-legged machine of alloy with stone armour panels, a ridge crest, a squat
    head with one round lens, and splayed, jointed legs."""
    s = Creature('ancient_sentinel', 'Ancient Sentinel', center=10.0, bbox=(0.95, 1.1))
    body = s.top('body', pivot=(0, 11, 0))
    s.box(body, 'hull', (-6, -3, -6), (12, 6, 13), 'hull')
    s.box(body, 'belly', (-5, -4, -5), (10, 1, 11), 'leg')
    s.box(body, 'crest', (-1, 3, -5), (2, 2, 11), 'crest')
    s.box(body, 'panel_l', (6, -2, -4), (1, 4, 9), 'panel')
    s.box(body, 'panel_r', (-7, -2, -4), (1, 4, 9), 'panel')
    head = s.frame(body, 'head', pivot=(0, 0, -6))
    s.box(head, 'skull', (-3, -2, -5), (6, 5, 5), 'head')
    s.box(head, 'lens', (-2, -1, -6), (4, 3, 1), 'lens')
    for side, sx in (('l', 1), ('r', -1)):
        for end, zz in (('f', -4), ('b', 5)):
            leg = s.frame(body, f'leg_{end}{side}', pivot=(sx * 5, -2, zz), rot=(0, 0, sx * 28))
            s.box(leg, 'thigh', (-1, -6, -1), (2, 6, 2), 'leg')
            shin = s.frame(leg, f'shin_{end}{side}', pivot=(0, -6, 0), rot=(0, 0, -sx * 40))
            s.box(shin, 'shin_box', (-1, -5, -1), (2, 5, 2), 'leg')
            s.box(shin, 'foot', (-1.5 if False else -2, -6, -2), (4, 1, 4), 'foot')
    s.paint = paint_sentinel
    s.preview_scale = 14
    return s


def paint_sentinel(c):
    m = c.mat
    u, v, w = lp(c)
    if m == 'hull':
        if c.top:
            return (AL[3] if hl(u) % 4 == 0 else AL[2]), {}
        return (AL[2] if hl(v) != 3 else AL[1]), {}
    if m == 'panel':
        return (ST[3] if hl(v) == 3 else ST[2] if hl(w) % 3 else ST[1]), {}
    if m == 'crest':
        return (ST[4] if c.top else ST[2]), {}
    if m == 'head':
        if c.facing(2, -1):
            return AL[1], {}
        return (AL[3] if c.top else AL[2]), {}
    if m == 'lens':
        d = math.hypot(u - 2, v - 1.5)
        return (CY[4] if d < 0.9 else CY[3]), {'lights': G_CYAN if d < 1.6 else G_CYAN_DIM}
    if m == 'leg':
        return (AL[1] if hl(v) % 3 else VE[2]), {}
    if m == 'foot':
        return (AL[2] if c.top else AL[1]), {}
    raise ValueError(m)


# ============================================================================================== BASTION ENGINE
def build_bastion():
    """The first great guardian (description: spoiler file)."""
    s = Creature('bastion_engine', 'Bastion Engine', center=34.0, bbox=(2.6, 4.2))
    hips = s.top('hips', pivot=(0, 30, 0))
    s.box(hips, 'pelvis', (-10, -3, -6), (20, 6, 12), 'frame')
    for side, sx in (('l', 1), ('r', -1)):
        leg = s.frame(hips, f'leg_{side}', pivot=(sx * 9, -2, 0))
        s.box(leg, 'thigh', (-4, -13, -4), (8, 13, 8), 'plate', zone='thigh')
        shin = s.frame(leg, f'shin_{side}', pivot=(0, -13, 0))
        s.box(shin, 'knee', (-3, -2, -5), (6, 4, 2), 'frame')
        s.box(shin, 'shin_box', (-3, -13, -3), (6, 13, 6), 'frame')
        s.box(shin, 'foot', (-5, -15, -8), (10, 2, 13), 'plate', zone='foot')
    torso = s.frame(hips, 'torso', pivot=(0, 3, 0))
    s.box(torso, 'back', (-11, 0, -2), (22, 18, 9), 'plate', zone='back')
    s.box(torso, 'core', (-5, 4, -5), (10, 10, 3), 'core')
    s.box(torso, 'stack_l', (4, 12, 7), (4, 14, 4), 'stack')
    s.box(torso, 'stack_r', (-8, 12, 7), (4, 14, 4), 'stack')
    for side, sx in (('l', 1), ('r', -1)):
        pl = s.frame(torso, f'plate_{side}', pivot=(sx * 11, 0, -2))
        s.box(pl, 'front_plate', (-11 if sx > 0 else 0, 0, -4), (11, 18, 4), 'plate', zone='front', side=sx)
    head = s.frame(torso, 'head', pivot=(0, 18, -1))
    s.box(head, 'helm', (-5, 0, -6), (10, 7, 9), 'plate', zone='helm')
    s.box(head, 'eye', (-4, 2, -7), (8, 2, 1), 'eye')
    s.box(head, 'crest_fin', (-1, 7, -5), (2, 4, 8), 'frame')
    for side, sx in (('l', 1), ('r', -1)):
        arm = s.frame(torso, f'arm_{side}', pivot=(sx * 14, 15, 1), rot=(0, 0, sx * 8))
        s.box(arm, 'shoulder', (-5, -3, -5), (10, 7, 10), 'plate', zone='shoulder')
        s.box(arm, 'upper', (-3, -14, -3), (6, 12, 6), 'frame')
        fore = s.frame(arm, f'fore_{side}', pivot=(0, -14, 0), rot=(-15, 0, 0))
        s.box(fore, 'forearm', (-4, -11, -4), (8, 11, 8), 'plate', zone='fore')
        s.box(fore, 'fist', (-6, -18, -6), (12, 7, 12), 'fist')
    s.paint = paint_bastion
    s.preview_scale = 5
    return s


def paint_bastion(c):
    m = c.mat
    u, v, w = lp(c)
    if m == 'plate':
        zone = c.tags.get('zone')
        if c.top:
            return (ST[3] if hl(u + w) % 6 else ST[4]), {}
        if c.bottom:
            return ST[1], {}
        # armour courses: stone plates with alloy trim and a faint glyph seam
        vv, uu = hl(v), hl(u if not side_face(c) else w)
        if vv % 6 == 0:
            return AL[2], {}
        if zone in ('front', 'helm', 'shoulder') and vv % 6 == 3 and uu % 8 not in (0, 7):
            return CY[2], {'lights': G_CYAN_DIM}
        if uu % 8 == 0:
            return ST[1], {}
        return (ST[3] if vv % 6 == 1 else ST[2]), {}
    if m == 'frame':
        return (AL[1] if hl(v) % 3 else AL[2]), {}
    if m == 'core':
        d = math.hypot(u - 5, v - 5)
        return (CY[4] if d < 2.5 else CY[3]), {'lights': G_WHITE if d < 2.5 else G_CYAN}
    if m == 'eye':
        return (hexc('ffd08a') if hl(u) % 2 else hexc('ff9a3a')), {'lights': G_AMBER}
    if m == 'stack':
        if c.top:
            return AL[0], {}
        return (VE[2] if hl(v) % 4 == 0 else AL[2]), {}
    if m == 'fist':
        if c.bottom:
            return AL[1], {}
        k = (hl(u) + hl(v) + hl(w)) % 5
        return (AL[3] if k == 0 else VE[2] if k == 3 and c.top else AL[2]), {}
    raise ValueError(m)


# ============================================================================================== HOLLOWMAW
def build_hollowmaw():
    """The second great guardian (description: spoiler file)."""
    s = Creature('hollowmaw', 'Hollowmaw', center=12.0, bbox=(2.4, 2.1))
    body = s.top('body', pivot=(0, 14, 4))
    s.box(body, 'thorax', (-12, -9, -10), (24, 18, 18), 'chitin', seg=0)
    head = s.frame(body, 'head', pivot=(0, 0, -10))
    s.box(head, 'skull', (-11, -8, -16), (22, 17, 16), 'chitin', seg=-1)
    s.box(head, 'brow', (-12, 5, -15), (24, 5, 12), 'chitin', seg=-2)
    s.box(head, 'maw', (-7, -7, -17), (14, 9, 2), 'maw')
    for side, sx in (('l', 1), ('r', -1)):
        jaw = s.frame(head, f'jaw_{side}', pivot=(sx * 6, -4, -16), rot=(0, sx * 10, 0))
        s.box(jaw, 'mandible', (-2, -2, -12), (4, 4, 12), 'mandible')
        s.box(jaw, 'fang', (-1, -4, -13), (2, 3, 2), 'mandible')
        s.box(head, f'eye_{side}', (sx * 10 - (1 if sx > 0 else 2), 1, -15), (3, 2, 2), 'eye')
    prev = body
    sizes = [(22, 16, 14), (20, 14, 13), (16, 12, 12), (12, 10, 11)]
    z = 8
    for i, (wd, ht, ln) in enumerate(sizes, start=1):
        seg = s.frame(prev, f'seg_{i}', pivot=(0, 0 if i == 1 else -1, z if i == 1 else prev_len))
        s.box(seg, f'plate_{i}', (-wd // 2, -ht // 2 - 1, 0), (wd, ht, ln), 'chitin', seg=i)
        for side, sx in (('l', 1), ('r', -1)):
            lg = s.frame(seg, f'leg_{side}{i}', pivot=(sx * (wd // 2), -ht // 2 + 1, ln // 2), rot=(0, 0, sx * 50))
            s.box(lg, 'claw', (-1, -9, -1), (2, 9, 2), 'leg')
        prev, prev_len = seg, ln
    tail = s.frame(prev, 'tail', pivot=(0, 0, prev_len))
    s.box(tail, 'tail_box', (-4, -5, 0), (8, 7, 12), 'chitin', seg=6)
    s.box(tail, 'tail_spike', (-1, -2, 12), (2, 2, 6), 'mandible')
    for side, sx in (('l', 1), ('r', -1)):
        lg = s.frame(body, f'leg_{side}0', pivot=(sx * 12, -6, -2), rot=(0, 0, sx * 50))
        s.box(lg, 'claw', (-1.5 if False else -2, -11, -2), (4, 11, 4), 'leg')
    s.paint = paint_hollowmaw
    s.preview_scale = 6
    return s


def paint_hollowmaw(c):
    m = c.mat
    u, v, w = lp(c)
    if m == 'chitin':
        if c.bottom:
            return (BE[2] if hl(w) % 3 else BE[1]), {}
        seg = c.tags.get('seg', 0)
        if c.top:
            # plate ridges across, a glowing seam down the middle of the back and between plates
            if abs(c.x) < 1.2:
                return CH[3], {'lights': G_LIME_DIM}
            if hl(w) % 5 == 0:
                return CH[0], {'lights': G_LIME if seg >= 0 else G_LIME_DIM}
            return (CH[2] if (hl(c.x) // 3 + hl(w) // 5) % 2 else CH[3]), {}
        if side_face(c) and hl(v) <= 2:
            return BE[1], {}
        if hl(w) % 5 == 0 and side_face(c):
            return CH[0], {'lights': G_LIME_DIM}
        return (CH[2] if hl(v) % 4 else CH[1]), {}
    if m == 'maw':
        return (hexc('c8ff7a') if hl(u) % 3 else hexc('7ad83a')), {'lights': G_LIME}
    if m == 'mandible':
        return (BE[4] if c.top else BE[3] if hl(w) % 4 else BE[2]), {}
    if m == 'eye':
        return hexc('eaffc0'), {'lights': G_LIME}
    if m == 'leg':
        return (CH[1] if hl(v) % 3 else CH[3]), {}
    raise ValueError(m)


# ============================================================================================== GYRE WARDEN
def build_gyre():
    """The third great guardian (description: spoiler file)."""
    s = Creature('gyre_warden', 'Gyre Warden', center=24.0, bbox=(3.0, 3.0))
    body = s.top('body', pivot=(0, 24, 0))
    s.box(body, 'core', (-6, -6, -6), (12, 12, 12), 'core')
    plates = [((0, 7, 0), (-7, 0, -7), (14, 2, 14)), ((0, -7, 0), (-7, -2, -7), (14, 2, 14)),
              ((7, 0, 0), (0, -7, -7), (2, 14, 14)), ((-7, 0, 0), (-2, -7, -7), (2, 14, 14)),
              ((0, 0, 7), (-7, -7, 0), (14, 14, 2)), ((0, 0, -7), (-7, -7, -2), (14, 14, 2))]
    for i, (pv, lo, sz) in enumerate(plates):
        f = s.frame(body, f'plate_{i}', pivot=pv)
        s.box(f, 'shell', lo, sz, 'shell', face=i)
    for name, rot in (('ring_a', (0, 0, 0)), ('ring_b', (90, 0, 0)), ('ring_c', (0, 0, 90))):
        ring = s.frame(body, name, rot=rot)
        R = 19 if name == 'ring_a' else 16 if name == 'ring_b' else 13
        for k in range(8):
            a = k * math.pi / 4
            cx, cz = math.cos(a) * R, math.sin(a) * R
            seg = s.frame(ring, f'{name}_seg{k}', pivot=(round(cx), 0, round(cz)), rot=(0, -math.degrees(a) + 90, 0))
            ln = int(round(2 * R * math.tan(math.pi / 8))) + 1
            if k % 2 == 0:
                s.box(seg, 'arc', (-ln // 2, -1, -1), (ln, 3, 2), 'ring', node=True)
            else:      # the odd arcs a little slimmer, their ends tucked into the even ones (no coplanar faces)
                s.box(seg, 'arc', (-(ln + 2) // 2, -0.5, -0.5), (ln + 2, 2, 1), 'ring', node=False)
    for k in range(4):
        a = k * math.pi / 2 + math.pi / 4
        s.box(body, f'spike_{k}', (round(math.cos(a) * 6) - 1, 6, round(math.sin(a) * 6) - 1), (2, 6, 2), 'spike')
    s.paint = paint_gyre
    s.preview_scale = 6
    return s


def paint_gyre(c):
    m = c.mat
    u, v, w = lp(c)
    if m == 'core':
        d = max(abs(u - 6), abs(v - 6), abs(w - 6))
        return (VI[4] if d < 3 else VI[3]), {'lights': G_WHITE if d < 3 else G_VIOLET}
    if m == 'shell':
        a, b = (u, w) if c.top or c.bottom else (u, v) if c.facing(2, 1) or c.facing(2, -1) else (w, v)
        if abs(a - 7) < 0.6 or abs(b - 7) < 0.6:
            return VI[2], {'lights': G_VIOLET}
        edge = min(a, b, 14 - a, 14 - b) < 1.2
        return (AL[3] if edge else ST[2] if (hl(a) // 3 + hl(b) // 3) % 2 else ST[3]), {}
    if m == 'ring':
        node = c.tags.get('node')
        if node and abs(u - c.cube.size[0] / 2) < 1.2:
            return VI[3], {'lights': G_VIOLET}
        return (ST[3] if c.top else ST[2] if hl(u) % 4 else AL[2]), {}
    if m == 'spike':
        return (AL[3] if hl(v) % 2 else VI[2]), {'lights': G_VIOLET} if hl(v) == 5 else {}
    raise ValueError(m)


BUILDERS = [build_sentinel, build_bastion, build_hollowmaw, build_gyre]


def write_java(models):
    body = '\n\n'.join(java_for(c, gc.camel(c.key)) for c in models)
    centers = '\n'.join(f'    public static final float {c.key.upper()}_CENTER = {c.center / 16.0!r}F;' for c in models)
    src = f'''package com.starhaven.client.ancient;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of the ancient sentinel and the three great guardians (Stage 7E): one {{@link LayerDefinition}} each.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_ancients.py}} — do not edit by hand.</b> The same script paints the
 * atlases ({{@code textures/entity/ancient/<id>.png}}) and glow layers ({{@code <id>_glow.png}}); the animation formulas
 * live in {{@link AncientAnimations}}.
 *
 * <p>Model space: x = left, -y = up (y = 0 is the entity's feet), -z = forward.
 */
public final class AncientGeometry {{

{centers}

    private AncientGeometry() {{}}

{body}
}}
'''
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    with open(JAVA_OUT, 'w') as f:
        f.write(src)


def preview(v, tex, emiss, spoiler):
    k = v.preview_scale
    views = [('side', (1, 0, 0)), ('front', (0, 0, 1)), ('three quarter', (1.0, 0.6, 1.1)), ('back', (-1.0, 0.5, -1.1))]
    row1 = [label(gc.bg_render(v, tex, emiss, t, k), n) for n, t in views]
    row2 = [label(gc.bg_render(v, tex, emiss, (1.0, 0.6, 1.1), k, night=True), 'glow', (150, 160, 170))]
    zmax = max(cb.origin[2] + cb.size[2] for cb in v.cubes())
    row2.append(label(gc.bg_render(v, tex, emiss, (1, 0, 0), 3, extra=gvm.standing_player(0, zmax + 10), grid=True), 'scale'))
    rows = [row1, row2 + gvm.atlas_tiles(tex, emiss)[:1]]
    out = os.path.join(SPOIL_DIR if spoiler else DOC_DIR, f'ancient_preview_{v.key}.png')
    os.makedirs(os.path.dirname(out), exist_ok=True)
    return gvm.sheet(rows, out)


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    models = []
    for b in BUILDERS:
        v = b()
        models.append(v)
        tex, emiss = generate(v)
        tex.save(os.path.join(TEX_DIR, f'{v.key}.png'))
        emiss['lights'].save(os.path.join(TEX_DIR, f'{v.key}_glow.png'))
        out = preview(v, tex, emiss, spoiler=v.key != 'ancient_sentinel')
        print(f'{v.key}: {len(v.cubes())} boxes, atlas {v.tex_w}x{v.tex_h}, preview {os.path.relpath(out, ROOT)}')
        for w in gc.gst.coplanar_warnings(v):
            print(f'  z-fight: {w}')
    write_java(models)
    print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}')


if __name__ == '__main__':
    main()
