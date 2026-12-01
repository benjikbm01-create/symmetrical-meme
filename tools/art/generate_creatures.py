#!/usr/bin/env python3
"""Box models of Starhaven's wildlife (Stage 5): one geometry per species, four outputs each.

Run:  python3 tools/art/generate_creatures.py

Same pipeline as the spacecraft and vehicles (Part/Ship/generate/java_for from generate_ship_textures.py and the
renderer of generate_vehicle_models.py, both untouched): every creature is a tree of boxes in *ship space* (texels;
x = left (+), y = up from the entity's feet, z = tail (+) / nose (-)). From it this script
  1. packs the box-UV atlas and paints every texel by a deliberate rule (countershading, photophore rows, plate rims,
     fin rays; shaped fins are zero-thickness planes with cut-out silhouettes - no noise anywhere),
  2. paints the bioluminescent layer (drawn by the client with RenderType.eyes, i.e. full-bright),
  3. writes src/main/java/com/starhaven/client/creature/CreatureGeometry.java (LayerDefinitions + the pivot height the
     renderer pitches the body around), and
  4. renders previews: docs/art/creature_preview_<id>.png (views, a night view with the glow, three swim poses from the
     same animation formulas the Java animator uses, a player for scale, the atlas) and the contact sheet
     docs/art/contact_sheet_creatures.png.
Outputs: textures/entity/creature/<id>.png and <id>_glow.png.

ANIMATED PARTS (model space: x = left, -y = up, -z = forward; the renderer resets every part each frame and ADDS the
animation to the rest pose; see client/creature/CreatureAnimations.java, mirrored by ANIMS below)
  frostglint   body > tail > tail_fin (yRot wave), body > fin_left / fin_right (zRot flutter)
  ventshell    body > head > antenna_left / antenna_right (sway), body > tail > tail_fan (xRot paddle),
               body > leg_l0..4 / leg_r0..4 (yRot swing, zRot lift) > foot_*
  lantern_bell bell (y bob, xScale/zScale pulse) > flap_front/back/left/right (xRot or zRot flare),
               bell > tentacle_0..7 > _2 > _3 and arm_0..3 > _2 (trailing sway)
  ribbonjaw    head > jaw (xRot gape), seg_1 > seg_2 > ... > seg_6 > tail_tip (yRot travelling wave)
  veilwhale    head > jaw (xRot feeding gape), body > fin_left/right > fin_left_tip/right_tip (zRot flap),
               body > tail_1 > tail_2 > tail_3 > flukes (xRot vertical wave)
  Halcyon (Stage 5E):
  mossback     body (zRot sway) > neck (xRot, grazing) > head > frill_left/right; body > leg_l0..2/leg_r0..2 > shin_*
               (tripod gait); body > tail > tail_tip
  spore_crawler body > head > eye_left/eye_right (fold back when curled); body > leg_l0..3/leg_r0..3 (wave, tuck)
  parasol_glider body > wing_left/right > wing_*_tip (flex, fold when perched); body > tail > tail_tip
  glowmoth     body > forewing_*/hindwing_* (flap, swept back at rest), antenna_*, abdomen
  reefdart     as frostglint: body > tail > tail_fin, body > fin_left / fin_right
  lantern_slug front > rear > tail (body wave), front > head, rhino_*, oral_*, cerata_0..7
  deepwing     body > wing_left/right > wing_*_tip (zRot flap), horn_*, body > tail_1 > tail_2
  seep_crab    body > claw_left/right > pincer_*, eye_*, leg_l0..3/leg_r0..3 > foot_*
  cloudbell    body > fin_front/back/left/right (flare), tendril_0..5 > _2, ribbon_left/right
  shardwing    body > forewing_*/hindwing_* (flap), body > tail > tail_vanes
  cinder_skink body > head, body > leg_l0..1/leg_r0..1 > foot_*, body > tail_1 > tail_2 > tail_3
  ash_delver   body > head > feelers, body > arm_left/right, hind_left/right, tail
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import generate_ship_textures as gst  # noqa: E402
import generate_vehicle_models as gvm  # noqa: E402
from generate_ship_textures import generate, java_for, hl, label  # noqa: E402
from pixelkit import hexc, CLEAR  # noqa: E402

# preview captions need two letters the ship font lacks (added for this script's labels only)
gst.FONT.setdefault('J', '001001001101010')
gst.FONT.setdefault('Z', '111001010100111')

ROOT = gst.ROOT
TEX_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/entity/creature')
DOC_DIR = gst.DOC_DIR
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/creature/CreatureGeometry.java')


def ramp(*hs):
    return [hexc(h) for h in hs]


def rgba(c, a):
    return (c[0], c[1], c[2], a)


def mix(a, b, t):
    t = max(0.0, min(1.0, t))
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(3)) + (a[3] if len(a) > 3 else 255,)


# ---------------------------------------------------------------------------------------------- palettes
# (outline, dark, mid, light, highlight) - one job each
FG_BACK = ramp('0b1729', '15294a', '1f4372', '2f6a9e', '68a6d4')      # frostglint: deep ice-blue back
FG_SIDE = ramp('2c3d4e', '6a8299', '9db4c8', 'cddde9', 'f2f8fc')      # frostglint: silver flanks and belly
FG_FIN = ramp('1d4864', '4a8cb4', '84c2e0', 'bfe6f6', 'eafbff')       # frostglint: frosted fins
VS_SHELL = ramp('1c1712', '3a3027', '554636', '6f5d48', '927c62')     # ventshell: basalt-brown carapace
VS_RIM = ramp('3b1608', '7a3312', 'b5581f', 'de8a3e', 'f6c07a')       # ventshell: rust plate rims and legs
VS_SULFUR = ramp('5c4a0c', 'a68a1f', 'd9bb36', 'f2dc62', 'fff4a6')    # ventshell: sulfur crust
VS_BELLY = ramp('4a4036', '857868', 'b5a58f', 'd9ccb6', 'f1eadb')     # ventshell: pale underside
LB_BELL = ramp('2b3f66', '5a78b8', '8fb0e8', 'c4d8ff', 'eef4ff')      # lantern bell: glassy bell
LB_GOLD = ramp('5a2c06', 'a85a10', 'e89a2a', 'ffc65a', 'fff0b8')      # lantern bell: lantern core
RJ_BODY = ramp('0c0712', '1d1128', '2f1d3e', '452c5e', '6a4a8c')      # ribbonjaw: violet-black hide
RJ_EDGE = ramp('0b3333', '146862', '27a597', '62dcc8', 'c4fff1')      # ribbonjaw: iridescent fin edge
RJ_WARN = ramp('3e0a2b', '80184f', 'c8357f', 'ff76b8', 'ffd2ea')      # ribbonjaw: warning chevrons
RJ_BONE = ramp('6a6458', 'a8a190', 'd6cfbd', 'eee8d8', 'fffcf2')      # ribbonjaw: teeth
VW_BACK = ramp('101b26', '1f3346', '2e4d68', '41698c', '6a93b6')      # veilwhale: slate-blue back
VW_BELLY = ramp('3e4c58', '7c8f9f', 'a9bccb', 'cfdde8', 'eef5fa')     # veilwhale: pale belly
VW_FIN = ramp('17304a', '2e5b82', '5b8fbd', '98c4e6', 'd6efff')       # veilwhale: veil fins
VW_MOUTH = ramp('07070b', '120f17', '1e1824', '2c2433', '3d3346')     # veilwhale: throat

G_CYAN = (80, 220, 255, 255)
G_CYAN_DIM = (30, 110, 140, 255)
G_ICE = (170, 240, 255, 255)
G_AMBER = (255, 150, 40, 255)
G_AMBER_DIM = (130, 70, 18, 255)
G_GOLD = (255, 200, 90, 255)
G_MAGENTA = (255, 70, 170, 255)
G_TEAL = (60, 240, 210, 255)
G_VIOLET = (160, 120, 255, 255)
G_COMB = (140, 215, 255, 255)
G_EYE_GREEN = (170, 255, 150, 255)


# ---------------------------------------------------------------------------------------------- model base

class Creature(gvm.Vehicle):
    """A Vehicle-style tree of named frames. ``center`` is the pivot height (texels) the renderer pitches around."""

    def __init__(self, key, title, center, bbox):
        super().__init__(key, title)
        self.center = center
        self.bbox = bbox                  # (width, height) of the entity hitbox in blocks, for the preview grid
        self.translucent = False


def lp(c):
    """Texel position inside its own box in the box's ship axes: (u from the left side... x min, v up from the box
    bottom, w back from the box front (nose side))."""
    cube = c.cube
    inv = getattr(cube, '_inv', None)
    if inv is None:
        M = cube.part.world_matrix()
        cube._inv = inv = (M[:3, :3].T, M[:3, 3])
    R, t = inv
    m = R @ (np.array([c.p[0], -c.p[1], c.p[2]]) - t)
    o, s = cube.origin, cube.size
    return m[0] - o[0], (o[1] + s[1]) - m[1], m[2] - o[2]


def side_face(c):
    return abs(c.n[0]) > 0.7


def em_only(col, glow):
    return col, {'lights': glow}


# ============================================================================================== FROSTGLINT

def build_frostglint():
    """Frostglint: a finger-long darter that schools just under Europa's ice. Ice-blue back over silver flanks, a row
    of cyan photophores along each side, a glowing lure bead on the brow, a tall shard-shaped dorsal sail, swept
    pectoral fins and a deeply forked tail with lit tips."""
    s = Creature('frostglint', 'Frostglint', center=3.0, bbox=(0.5, 0.4))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'torso', (-1.5, -2, -2), (3, 4, 5), 'skin')                  # y 1..5, z -2..3
    s.box(body, 'head', (-1, -1.5, -5), (2, 3, 3), 'head')                   # y 1.5..4.5, z -5..-2
    s.box(body, 'jaw', (-1, -2.5, -5.5), (2, 1, 2), 'jaw')                   # under the snout, y 0.5..1.5
    s.box(body, 'lure', (-0.5, 1.5, -4), (1, 1, 1), 'lure')                  # brow bead
    s.box(body, 'dorsal', (0, 2, -1.5), (0, 4, 5), 'dorsal')                 # sail, y 5..9
    s.box(body, 'anal_fin', (0, -3, 0.5), (0, 1, 3), 'small_fin')
    for side, name in ((1, 'fin_left'), (-1, 'fin_right')):
        f = s.frame(body, name, pivot=(side * 1.5, -1, -1.5), rot=(0, -side * 35, -side * 12))
        s.box(f, 'pectoral', (0 if side > 0 else -4, 0, 0), (4, 0, 3), 'pectoral', side=side)
    tail = s.frame(body, 'tail', pivot=(0, 0, 3))
    s.box(tail, 'peduncle', (-1, -1.5, 0), (2, 3, 2), 'skin')                # z 3..5
    fin = s.frame(tail, 'tail_fin', pivot=(0, 0, 2))
    s.box(fin, 'caudal', (0, -3.5, -0.5), (0, 7, 5), 'caudal')               # z 4.5..9.5
    s.paint = paint_frostglint
    s.preview_scale = 16
    return s


def paint_frostglint(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m in ('skin', 'head', 'jaw'):
        if c.top:
            return (FG_BACK[0] if abs(x) < 0.6 and m == 'skin' else FG_BACK[1]), em
        if c.bottom:
            return (FG_SIDE[4] if m != 'jaw' else FG_SIDE[3]), em
        yy = hl(y)
        if not side_face(c):                                             # nose / tail faces
            if m == 'jaw':
                return FG_SIDE[3], em
            if m == 'head' and yy == 2:
                return FG_BACK[0], em                                    # mouth line
            return (FG_BACK[2] if yy >= 3 else FG_SIDE[3]), em
        # flanks: countershaded bands - ice-blue back, the photophore row on a blue-silver seam, silver, white belly
        if m == 'jaw':
            return FG_SIDE[3], em
        if m == 'head':
            if hl(z) == -5 and yy == 3:                                  # eye: dark lens with a lit iris
                return hexc('08101c'), {'lights': G_ICE}
            if hl(z) == -3 and yy in (2, 3):
                return FG_BACK[3], em                                    # gill cover edge
            return (FG_BACK[2] if yy >= 4 else FG_BACK[3] if yy == 3 else FG_SIDE[3]), em
        if yy >= 4:
            return FG_BACK[2], em
        if yy == 3:
            if hl(z) in (-2, 0, 2, 4):                                   # lateral photophores
                return hexc('7fe6ff'), {'lights': G_CYAN}
            return FG_BACK[3], em
        return (FG_SIDE[3] if yy == 2 else FG_SIDE[4]), em
    if m == 'lure':
        return FG_FIN[4], {'lights': G_ICE}
    u, v, w = lp(c)
    if m == 'dorsal':                                                    # a shard: tall at the front, raked back
        top = 4.2 - 0.85 * w
        if v > top or w < 0.3:
            return CLEAR, em
        if v > top - 1.0:
            return FG_FIN[4], ({'lights': G_CYAN_DIM} if w < 1.5 else em)
        return (FG_FIN[1] if hl(w) == 1 else FG_FIN[2]), em
    if m == 'caudal':                                                    # deeply forked, lobes lit at the tips
        d = abs(v - 3.5)
        if d > 1.3 + w * 0.55 or (w > 1.2 and d < (w - 1.2) * 0.75):
            return CLEAR, em
        if w > 3.5:
            return FG_FIN[4], {'lights': G_CYAN}
        if w < 1:
            return FG_BACK[2], em
        return (FG_FIN[1] if d < (w - 1.2) * 0.75 + 1 and w > 1.2 else FG_FIN[2]), em
    if m == 'small_fin':
        if v > 1 - w * 0.25:
            return CLEAR, em
        return FG_FIN[2], em
    # pectoral: a swept blade with a bright leading edge
    out = u if c.tags.get('side', 1) > 0 else 4 - u
    if w < out * 0.45 or w > 1.2 + out * 0.6 or out > 3.8:
        return CLEAR, em
    return (FG_FIN[3] if w < out * 0.45 + 1 else FG_FIN[1]), em


# ============================================================================================== VENTSHELL

LEG_Z = (-6, -3, 0, 3, 6)


def build_ventshell():
    """Ventshell Grazer: a slow, armoured grazer of the hydrothermal vents, the size of a large dog. Four overlapping
    basalt-brown carapace plates rimmed in rust and crusted with sulfur, a broad head shield with two rows of glowing
    amber heat pits, long sweeping feelers, five pairs of jointed legs and a hinged tail fan it paddles with."""
    s = Creature('ventshell', 'Ventshell Grazer', center=4.0, bbox=(1.0, 0.55))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'underside', (-5, -3, -8), (10, 2, 16), 'belly')             # y 1..3
    s.box(body, 'plate_1', (-6, -1, -9), (12, 3, 4), 'shell', plate=1)       # y 3..6,  z -9..-5
    s.box(body, 'plate_2', (-7, -1, -5), (14, 5, 5), 'shell', plate=2)       # y 3..8,  z -5..0
    s.box(body, 'plate_3', (-6.5, -1, 0), (13, 4, 4), 'shell', plate=3)      # y 3..7,  z 0..4
    s.box(body, 'plate_4', (-5.5, -1, 4), (11, 3, 4), 'shell', plate=4)      # y 3..6,  z 4..8
    for i, (zz, yy) in enumerate(((-3.5, 4), (1, 3), (5, 2))):               # a ridge of three knobs
        s.box(body, 'knob', (-1, yy, zz), (2, 1, 2), 'knob')
    for side in (1, -1):                                                     # pleural spikes at the plate edges
        for zz, xx in ((-4, 7), (0.5, 6.5), (4.5, 5.5)):
            s.box(body, 'spike', (side * xx if side > 0 else -xx - 1, 0, zz), (1, 1, 2), 'spike')
    head = s.frame(body, 'head', pivot=(0, 0, -9))
    s.box(head, 'head_shield', (-6, -2, -4), (12, 3, 4), 'shield')           # y 2..5, z -13..-9
    s.box(head, 'brow', (-5, 1, -3), (10, 1, 3), 'shield')                   # y 5..6
    s.box(head, 'mouthparts', (-2, -3, -3), (4, 1, 2), 'mouth')              # y 1..2
    for side, name in ((1, 'antenna_left'), (-1, 'antenna_right')):
        a = s.frame(head, name, pivot=(side * 3, 0.5, -4), rot=(12, -side * 28, 0))
        s.box(a, 'feeler', (-0.5, -0.5, -11), (1, 1, 11), 'feeler')
    tail = s.frame(body, 'tail', pivot=(0, 0, 8))
    s.box(tail, 'tail_plate', (-4, -1, 0), (8, 2, 3), 'shell', plate=5)      # y 3..5, z 8..11
    fan = s.frame(tail, 'tail_fan', pivot=(0, 0, 3))
    s.box(fan, 'fan', (-6, -0.5, 0), (12, 1, 4), 'fan')                      # z 11..15
    for i, zz in enumerate(LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 5, -1.5, zz), rot=(0, side * (zz * 2.5), -side * 15))
            s.box(leg, 'leg_upper', (0 if side > 0 else -4, -0.5, -0.5), (4, 1, 1), 'leg')
            foot = s.frame(leg, f'foot_{tag}{i}', pivot=(side * 4, 0, 0), rot=(0, 0, -side * 48))
            s.box(foot, 'leg_lower', (0 if side > 0 else -3, -0.5, -0.5), (3, 1, 1), 'claw')
    s.paint = paint_ventshell
    s.preview_scale = 10
    return s


# Sulfur crust on the shell: hand-placed clusters (plate, x, z) on the top faces - deliberate, not noise.
CRUST = {(2, -5, -4), (2, -4, -4), (2, -5, -3), (2, 4, -2), (2, 5, -2), (1, -3, -8), (1, -2, -8), (3, 3, 2), (3, 2, 1),
         (3, 3, 1), (4, -3, 6), (4, -2, 6), (4, -3, 5), (2, 1, -1), (1, 4, -7), (3, -4, 3), (3, -5, 2)}


def paint_ventshell(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'shell':
        plate = c.tags['plate']
        if c.top:
            if (plate, hl(x), hl(z)) in CRUST:
                return VS_SULFUR[3] if (hl(x) + hl(z)) % 2 else VS_SULFUR[2], em
            if c.j == 0 or c.fh - 1 == c.j:                              # rims at the plate's front/back edge
                return VS_RIM[2] if c.j == c.fh - 1 else VS_RIM[1], em
            if c.i == 0 or c.i == c.fw - 1:
                return VS_SHELL[1], em
            if abs(x) < 1:
                return VS_SHELL[4], em                                   # the keel line
            return (VS_SHELL[2] if abs(x) > c.cube.size[0] / 2.0 - 2 else VS_SHELL[3]), em
        if c.bottom:
            return VS_BELLY[1], em
        if side_face(c):
            col = VS_SHELL[2] if c.j == 0 else VS_SHELL[1]
            if c.j == c.fh - 1:
                col = VS_RIM[1]
            return col, em
        # plate front/back faces: the overhanging rim
        if c.facing(2, -1):
            return (VS_RIM[3] if c.j == 0 else VS_RIM[2] if c.j == 1 else VS_SHELL[1]), em
        return VS_SHELL[1], em
    if m == 'knob':
        return (VS_RIM[3] if c.top else VS_RIM[1]), em
    if m == 'spike':
        return (VS_RIM[2] if c.top else VS_SHELL[1]), em
    if m == 'belly':
        if c.bottom:
            return (VS_BELLY[3] if hl(z) % 3 else VS_BELLY[2]), em
        return VS_BELLY[1], em
    if m == 'shield':
        if c.top or c.facing(2, -1):
            # two rows of heat pits: amber glows across the brow and the shield front
            pit = False
            if c.top and c.cube.size[1] == 1 and hl(z) == -11 and hl(x) in (-4, -2, 1, 3):
                pit = True
            if c.facing(2, -1) and c.cube.size[1] == 3 and hl(y) == 4 and hl(x) in (-5, -3, -1, 0, 2, 4):
                pit = True
            if pit:
                return VS_SULFUR[4], {'lights': G_AMBER}
            if c.top:
                return (VS_RIM[1] if c.j == 0 else VS_SHELL[3]), em
            return (VS_RIM[2] if hl(y) == 4 else VS_SHELL[2] if hl(y) == 3 else VS_SHELL[1]), em
        if c.bottom:
            return VS_BELLY[1], em
        return (VS_SHELL[2] if c.j == 0 else VS_SHELL[1]), em
    if m == 'mouth':
        if c.facing(2, -1) and hl(x) in (-1, 0):
            return VS_RIM[3], em
        return VS_RIM[1], em
    if m == 'feeler':
        u, v, w = lp(c)
        if w < 1.2:
            return VS_SULFUR[3], {'lights': G_AMBER_DIM}
        return (VS_RIM[3] if hl(w) % 3 == 0 else VS_RIM[2]), em
    if m == 'fan':
        u, v, w = lp(c)
        if c.top or c.bottom:
            if w > 3:
                return VS_RIM[3], em
            return (VS_RIM[1] if hl(u) % 3 == 0 else VS_SHELL[3]), em      # ribs radiating to a rust hem
        return VS_RIM[1], em
    if m == 'leg':
        return (VS_RIM[2] if c.top else VS_RIM[1]), em
    if m == 'claw':
        u, v, w = lp(c)
        tip = (u > 2) if c.cube.origin[0] >= 0 else (u < 1)
        return (VS_BELLY[3] if tip else VS_RIM[2]), em
    raise ValueError(m)


# ============================================================================================== LANTERN BELL

TENTACLES = ((5, 0), (-5, 0), (0, 5), (0, -5), (4, 4), (-4, 4), (4, -4), (-4, -4))


def build_lantern_bell():
    """Lantern Bell: a drifter of the flooded ice caves. A glassy, blue-violet stepped bell with eight lit meridians, a
    gold lantern glowing inside it, four flaring rim flaps that pulse it along, four frilled oral arms and eight long
    beaded tentacles. Drawn translucent."""
    s = Creature('lantern_bell', 'Lantern Bell', center=22.0, bbox=(0.75, 1.6))
    s.translucent = True
    bell = s.top('bell', pivot=(0, 22, 0))
    s.box(bell, 'crown', (-3, 4, -3), (6, 2, 6), 'bell')                     # y 26..28
    s.box(bell, 'dome', (-5, 1, -5), (10, 3, 10), 'bell')                    # y 23..26
    s.box(bell, 'skirt', (-6, -2, -6), (12, 3, 12), 'bell')                  # y 20..23
    s.box(bell, 'core', (-2, -1, -2), (4, 4, 4), 'core')                     # y 21..25 inside
    s.box(bell, 'core_stem', (-1, -4, -1), (2, 3, 2), 'stem')                # y 18..21
    for name, piv, lo, size in (('flap_front', (0, -2, -6), (-5, -3, 0), (10, 3, 0)),
                                ('flap_back', (0, -2, 6), (-5, -3, 0), (10, 3, 0)),
                                ('flap_left', (6, -2, 0), (0, -3, -5), (0, 3, 10)),
                                ('flap_right', (-6, -2, 0), (0, -3, -5), (0, 3, 10))):
        f = s.frame(bell, name, pivot=piv)
        s.box(f, 'flap', lo, size, 'flap')
    for k, (ax, az) in enumerate(((1.5, 1.5), (-1.5, 1.5), (1.5, -1.5), (-1.5, -1.5))):
        a = s.frame(bell, f'arm_{k}', pivot=(ax, -4, az), rot=(0, 45 if ax * az > 0 else -45, 0))
        s.box(a, 'arm_frill', (-1, -5, 0), (2, 5, 0), 'arm')
        a2 = s.frame(a, f'arm_{k}_2', pivot=(0, -5, 0))
        s.box(a2, 'arm_frill', (-1, -4, 0), (2, 4, 0), 'arm', tip=1)
    for k, (tx, tz) in enumerate(TENTACLES):
        t1 = s.frame(bell, f'tentacle_{k}', pivot=(tx, -2, tz))
        s.box(t1, 'strand', (-0.5, -5, -0.5), (1, 5, 1), 'tentacle', seg=0)
        t2 = s.frame(t1, f'tentacle_{k}_2', pivot=(0, -5, 0))
        s.box(t2, 'strand', (-0.5, -5, -0.5), (1, 5, 1), 'tentacle', seg=1)
        t3 = s.frame(t2, f'tentacle_{k}_3', pivot=(0, -5, 0))
        s.box(t3, 'strand', (-0.5, -5, -0.5), (1, 5, 1), 'tentacle', seg=2)
    s.paint = paint_lantern_bell
    s.preview_scale = 10
    return s


def paint_lantern_bell(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'bell':
        # eight meridians (the bell's ribs) catch the light; between them the glass is clear and faintly violet
        if c.top:
            ang = math.atan2(z, x)
            rib = abs(math.sin(ang * 4)) < 0.22 or abs(x) < 0.6 or abs(z) < 0.6
            r = max(abs(x), abs(z))
            if c.cube.size[0] == 6 and r < 1.2:
                return rgba(LB_BELL[4], 230), {'lights': G_ICE}
            if c.i == 0 or c.j == 0 or c.i == c.fw - 1 or c.j == c.fh - 1:
                return rgba(LB_BELL[3], 200), em
            return (rgba(LB_BELL[3], 190) if rib else rgba(LB_BELL[2], 105)), ({'lights': G_CYAN_DIM} if rib else em)
        if c.bottom:
            return rgba(LB_BELL[1], 90), em
        u, v, w = lp(c)
        along = u if abs(c.n[2]) > 0.7 else w
        width = c.cube.size[0]
        rib = abs(along - width / 2.0) < 0.6 or abs(along - 1) < 0.6 or abs(along - (width - 1)) < 0.6
        if c.cube.size[0] == 12 and c.j == c.fh - 1:                     # skirt hem: a lit band
            return rgba(LB_BELL[4], 225), {'lights': G_CYAN}
        if c.j == 0:
            return rgba(LB_BELL[3], 200), em
        return (rgba(LB_BELL[3], 185) if rib else rgba(LB_BELL[2], 110)), ({'lights': G_CYAN_DIM} if rib else em)
    if m == 'core':
        if c.top or c.bottom:
            return LB_GOLD[3], {'lights': G_GOLD}
        return (LB_GOLD[4] if c.j in (1, 2) and c.i in (1, 2) else LB_GOLD[3]), {'lights': G_GOLD}
    if m == 'stem':
        return LB_GOLD[2], {'lights': G_AMBER_DIM}
    if m == 'flap':
        u, v, w = lp(c)
        along = u if c.cube.size[0] else w
        # scalloped lower edge: every other texel a little shorter
        if v < (0.9 if hl(along) % 2 else 0.0):
            return CLEAR, em
        if v < 1.5:
            return rgba(LB_BELL[4], 210), {'lights': G_CYAN}
        return rgba(LB_BELL[2], 130), em
    if m == 'arm':
        u, v, w = lp(c)
        tip = c.tags.get('tip', 0)
        # frilled ribbon: zigzag edges, a gold central line
        if abs(u - 1) < 0.5:
            return rgba(LB_GOLD[3], 230), ({'lights': G_AMBER_DIM} if hl(v) % 2 == 0 else em)
        if (hl(v) + (0 if u < 1 else 1)) % 2 == 0 and (tip or v < 4):
            return rgba(LB_BELL[3], 170), em
        if tip and v < 1.5:
            return CLEAR, em
        return rgba(LB_BELL[2], 120), em
    if m == 'tentacle':
        u, v, w = lp(c)
        seg = c.tags['seg']
        bead = hl(v) == 2
        if bead:
            return rgba(LB_BELL[4], 235), {'lights': G_CYAN if seg == 2 else G_CYAN_DIM}
        return rgba(LB_BELL[2] if seg < 2 else LB_BELL[3], 170 if seg < 2 else 150), em
    raise ValueError(m)


# ============================================================================================== RIBBONJAW

RJ_SEGS = ((4, 5), (4, 5), (4, 4), (3, 4), (3, 3), (2, 3))     # (width, height) of seg_1..seg_6
RJ_LEN = 6


def build_ribbonjaw():
    """Ribbonjaw: a lean ambush hunter of the mid-water, three blocks of violet-black ribbon with a continuous
    iridescent fin above and below. A flat shovel head with four lit green eyes and an underslung jaw lined with
    pale needle teeth; magenta warning chevrons down both flanks that flash before it bites."""
    s = Creature('ribbonjaw', 'Ribbonjaw', center=5.0, bbox=(1.0, 0.6))
    head = s.top('head', pivot=(0, 5, -12))
    s.box(head, 'skull', (-3, -1, -8), (6, 3, 8), 'skull')                   # y 4..7,  z -20..-12
    s.box(head, 'snout', (-2, -1, -11), (4, 2, 3), 'snout')                  # y 4..6,  z -23..-20
    s.box(head, 'crest', (-1.5, 2, -7), (3, 1, 5), 'crest')                  # y 7..8
    for side in (1, -1):
        f = s.frame(head, 'frill_left' if side > 0 else 'frill_right', pivot=(side * 3, 0.5, -1.5),
                    rot=(0, side * 35, 0))
        s.box(f, 'frill', (0 if side > 0 else -3, -2, 0), (3, 4, 0), 'frill', side=side)
    for side in (1, -1):                                                     # two fangs that show when shut
        s.box(head, 'fang', (2.5 if side > 0 else -3.5, -2, -10), (1, 1, 1), 'fang')  # y 3..4, z -22..-21, beside the jaw
    jaw = s.frame(head, 'jaw', pivot=(0, -1, -3))
    s.box(jaw, 'jaw_plate', (-2.5, -1, -8), (5, 1, 8), 'jaw')                # y 3..4, z -23..-15
    s.box(jaw, 'chin', (-1.5, -2, -6), (3, 1, 5), 'jaw')                     # y 2..3
    for side in (1, -1):
        s.box(jaw, 'teeth_low', (side * 2, 0, -7.5), (0, 1, 7), 'teeth')     # y 4..5 (inside the skull when shut)
        s.box(head, 'teeth_up', (side * 1.5, -2, -10), (0, 1, 7), 'teeth')   # y 3..4 (inside the jaw when shut)
    parent, piv = None, (0, 5, -12)
    for k, (w, h) in enumerate(RJ_SEGS, start=1):
        seg = s.top(f'seg_{k}', pivot=piv) if parent is None else s.frame(parent, f'seg_{k}', pivot=(0, 0, RJ_LEN))
        s.box(seg, 'trunk', (-w / 2.0, -h / 2.0, 0), (w, h, RJ_LEN), 'trunk', seg=k)
        fin_h = 2 if k < 5 else 1
        s.box(seg, 'dorsal_ribbon', (0, h / 2.0, 0), (0, fin_h + (1 if k in (3, 4) else 0), RJ_LEN), 'ribbon', seg=k, up=1)
        s.box(seg, 'ventral_ribbon', (0, -h / 2.0 - fin_h, 0), (0, fin_h, RJ_LEN), 'ribbon', seg=k, up=0)
        parent = seg
    tip = s.frame(parent, 'tail_tip', pivot=(0, 0, RJ_LEN))
    s.box(tip, 'tail_vane', (0, -3, 0), (0, 6, 8), 'vane')
    s.paint = paint_ribbonjaw
    s.preview_scale = 7
    return s


def paint_ribbonjaw(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m in ('skull', 'snout', 'crest'):
        if c.top:
            col = RJ_BODY[3] if abs(x) < 1 else RJ_BODY[2]
            if m == 'crest':
                col = RJ_EDGE[1] if c.j % 2 == 0 else RJ_BODY[3]
            if m == 'skull' and hl(z) in (-18, -17) and abs(hl(x) + 0.5) == 2.5:   # upper eyes (top)
                return hexc('101418'), {'lights': G_EYE_GREEN}
            return col, em
        if c.bottom:
            return RJ_BODY[1], em
        if side_face(c):
            yy = hl(y)
            col = RJ_BODY[2] if yy >= 5 else RJ_BODY[1]
            if m == 'skull' and yy == 5 and hl(z) in (-19, -16):          # two eyes per side
                return hexc('101418'), {'lights': G_EYE_GREEN}
            if m == 'skull' and yy == 4 and hl(z) % 2 == 0:
                col = RJ_BONE[1]                                          # lip line
            if m == 'skull' and hl(z) == -13 and yy >= 5:
                col = RJ_EDGE[1]                                          # gill slit
            return col, em
        if c.facing(2, -1):
            if m == 'snout' and hl(y) == 4:
                return RJ_BONE[1], em
            return RJ_BODY[2], em
        return RJ_BODY[1], em
    if m == 'jaw':
        if c.bottom:
            return RJ_BODY[1] if hl(z) % 2 else RJ_BODY[2], em
        if c.top:
            return hexc('3a0e22'), em                                    # gullet
        return RJ_BODY[1], em
    if m == 'fang':
        return (RJ_BONE[4] if c.facing(2, -1) else RJ_BONE[2]), em
    if m == 'teeth':
        u, v, w = lp(c)
        if hl(w) % 2 == 1:
            return CLEAR, em
        return RJ_BONE[3], em
    if m == 'frill':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 3 - u
        if abs(v - 2) > 2 - out * 0.45:
            return CLEAR, em
        return (RJ_EDGE[2] if out > 2 else RJ_BODY[3] if hl(v) % 2 else RJ_EDGE[1]), em
    if m == 'trunk':
        k = c.tags['seg']
        if c.top:
            return (RJ_EDGE[1] if abs(x) < 0.6 else RJ_BODY[2]), em
        if c.bottom:
            return RJ_BODY[3], em
        if side_face(c):
            u, v, w = lp(c)
            h = c.cube.size[1]
            # a forward-pointing chevron per segment: two texels wide, tip mid-height at w = 1
            cy = h / 2.0
            chevron = hl(w) == 1 + int(abs(v - cy)) and k <= 5
            if chevron:
                return RJ_WARN[3], {'lights': G_MAGENTA}
            if hl(v) == h - 1:
                return RJ_BODY[3], em
            return (RJ_BODY[2] if hl(w) % 3 else RJ_BODY[1]), em
        return RJ_BODY[1], em
    if m == 'ribbon':
        u, v, w = lp(c)
        h = c.cube.size[1]
        up = c.tags['up']
        outer = (v > h - 1) if up else (v < 1)
        k = c.tags['seg']
        if outer:
            return RJ_EDGE[3], {'lights': G_TEAL} if hl(w) % 3 == 0 else em
        return (RJ_EDGE[1] if hl(w) % 2 else RJ_BODY[3]), em
    if m == 'vane':
        u, v, w = lp(c)
        half = 3.0 - w * 0.36
        if abs(v - 3) > half:
            return CLEAR, em
        if abs(v - 3) > half - 1:
            return RJ_EDGE[3], {'lights': G_TEAL} if w > 6 else em
        return (RJ_EDGE[1] if hl(w) % 2 else RJ_BODY[3]), em
    raise ValueError(m)


# ============================================================================================== VEILWHALE

def build_veilwhale():
    """Veilwhale: a gentle giant of the deep ocean, nearly seven blocks long, that filters the drifting life of the dark
    water. A broad, rounded head with a wide mouth that drops open on a curtain of glowing filter combs, small amber
    eyes set far back, a blue-grey back with herringbone rows of pale spots over a pale, pleated belly, violet
    photophores along the flanks, two pairs of great veil fins with lit trailing hems and a crescent fluke."""
    s = Creature('veilwhale', 'Veilwhale', center=15.0, bbox=(3.0, 2.0))
    head = s.top('head', pivot=(0, 15, -18))
    # the head rises in steps from a low, broad snout to the crown, so the profile slopes like a whale's
    s.box(head, 'cranium_front', (-11, -4, -24), (22, 8, 12), 'skin', part='head')   # y 11..19, z -42..-30
    s.box(head, 'forehead', (-9, 4, -22), (18, 2, 10), 'skin', part='brow')          # y 19..21
    s.box(head, 'cranium', (-12, -4, -12), (24, 11, 12), 'skin', part='head')        # y 11..22, z -30..-18
    s.box(head, 'brow', (-9, 7, -11), (18, 2, 10), 'skin', part='brow')              # y 22..24
    s.box(head, 'snout', (-10, -3, -27), (20, 6, 3), 'skin', part='snout')           # y 12..18, z -45..-42
    s.box(head, 'snout_tip', (-7, -2, -28), (14, 4, 1), 'skin', part='snout')        # z -46..-45
    s.box(head, 'throat', (-10, -5, -22), (20, 1, 19), 'throat')                 # y 10..11: roof of the mouth
    s.box(head, 'combs', (-10, -5, -23.5), (20, 3, 0), 'comb')                   # y 10..13: the filter curtain
    jaw = s.frame(head, 'jaw', pivot=(0, -4, -5))                                # hinge y 11, z -23
    s.box(jaw, 'jaw_plate', (-11, -3, -22), (22, 3, 22), 'skin', part='jaw')     # y 8..11, z -45..-23
    s.box(jaw, 'chin', (-9, -4, -20), (18, 1, 18), 'skin', part='chin')          # y 7..8
    body = s.top('body', pivot=(0, 15, -18))
    s.box(body, 'torso', (-12, -7, 0), (24, 15, 26), 'skin', part='torso')       # y 8..23, z -18..8
    s.box(body, 'hump', (-9, 8, 2), (18, 2, 20), 'skin', part='hump')            # y 23..25
    s.box(body, 'belly', (-10, -9, 2), (20, 2, 20), 'skin', part='belly')        # y 6..8
    for i, zz in enumerate((4, 11, 18)):                                         # dorsal ridge plates
        s.box(body, 'ridge', (-1.5, 10, zz), (3, 2 if i == 1 else 1, 5), 'ridge')
    for side, tag in ((1, 'left'), (-1, 'right')):
        root = s.frame(body, f'fin_{tag}', pivot=(side * 12, -3, 4), rot=(0, side * 8, -side * 16))   # drooping, swept
        s.box(root, 'fin_root', (0 if side > 0 else -5, -1.5, -3), (5, 3, 14), 'skin', part='finroot')
        s.box(root, 'fin_bone', (0 if side > 0 else -22, -0.5, -2), (22, 1, 2), 'bone')
        s.box(root, 'veil', (0 if side > 0 else -22, 0, -2), (22, 0, 20), 'veil', side=side, outer=0)
        tip = s.frame(root, f'fin_{tag}_tip', pivot=(side * 22, 0, 0))
        s.box(tip, 'tip_bone', (0 if side > 0 else -14, -0.5, 2), (14, 1, 2), 'bone', rot=(0, -side * 22, 0))
        s.box(tip, 'veil_tip', (0 if side > 0 else -20, 0, -2), (20, 0, 22), 'veil', side=side, outer=1)
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 8))
    s.box(t1, 'tail_1_skin', (-9, -6, 0), (18, 13, 16), 'skin', part='tail1')         # y 9..22, z 8..24
    for side, tag in ((1, 'left'), (-1, 'right')):
        f = s.frame(t1, f'rear_fin_{tag}', pivot=(side * 9, -4, 6), rot=(0, 0, -side * 10))
        s.box(f, 'rear_veil', (0 if side > 0 else -12, 0, -1), (12, 0, 10), 'veil', side=side, outer=2)
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 16))
    s.box(t2, 'tail_2_skin', (-6, -4, 0), (12, 9, 14), 'skin', part='tail2')          # y 11..20, z 24..38
    s.box(t2, 'tail_keel', (0, 5, 2), (0, 3, 10), 'veil', side=0, outer=3)
    t3 = s.frame(t2, 'tail_3', pivot=(0, 0, 14))
    s.box(t3, 'tail_3_skin', (-3.5, -2.5, 0), (7, 5, 10), 'skin', part='tail3')       # y 12.5..17.5, z 38..48
    fl = s.frame(t3, 'flukes', pivot=(0, 0, 10))
    s.box(fl, 'fluke_root', (-2.5, -1, -2), (5, 2, 6), 'skin', part='fluke')
    s.box(fl, 'fluke', (-20, 0, -2), (40, 0, 16), 'fluke')                       # crescent, z 46..62
    s.paint = paint_veilwhale
    s.preview_scale = 3
    return s


def vw_spot(x, y, z):
    """Single pale spots in herringbone rows along the back: a row every 5 texels, staggered by 2 across."""
    row = hl(z) // 5
    return hl(z) % 5 == 1 and (hl(abs(x)) + (2 if row % 2 else 0)) % 4 == 1 and abs(x) > 2


def paint_veilwhale(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'skin':
        part = c.tags['part']
        if c.top:
            if vw_spot(x, y, z):
                return VW_BELLY[4], em
            return (VW_BACK[3] if abs(x) < 6 else VW_BACK[2]), em
        if c.bottom:
            if part in ('jaw', 'chin', 'belly', 'torso', 'tail1'):
                return (VW_BELLY[2] if hl(x) % 3 == 0 else VW_BELLY[3]), em    # throat pleats
            return VW_BELLY[2], em
        if side_face(c):
            u, v, w = lp(c)
            h = c.cube.size[1]
            t = v / max(1, h)
            if part in ('head', 'torso', 'tail1', 'tail2') and hl(v) == int(h * 0.45) and hl(z) % 4 == 0:
                return VW_FIN[4], {'lights': G_VIOLET}                         # photophore line
            eye_v = int(h * 0.5)
            if part == 'head' and h == 11 and hl(z) in (-25, -24) and hl(v) in (eye_v, eye_v + 1):
                return hexc('1a1006'), {'lights': G_AMBER}                     # eye (2x2), amber glow
            if part == 'head' and h == 11 and -26 <= hl(z) <= -23 and eye_v - 1 <= hl(v) <= eye_v + 2:
                return VW_BELLY[4], em                                         # pale eye ring
            if part == 'head' and hl(z) in (-20, -18) and 0.15 < t < 0.4:
                return VW_BACK[1], em                                          # gill slits
            if part == 'head' and hl(v) == 0:
                return VW_MOUTH[2], em                                         # the long mouth line
            if part in ('jaw', 'chin'):
                return (VW_BELLY[2] if c.j == 0 else VW_BELLY[3]), em
            if part in ('brow', 'hump', 'finroot'):
                return VW_BACK[2], em
            if t > 0.55:
                if vw_spot(x, y, z + 2) and t > 0.62:
                    return VW_BELLY[4], em
                return (VW_BACK[2] if t > 0.75 else VW_BACK[3]), em
            if t > 0.45:
                return VW_BACK[4], em
            return (VW_BELLY[2] if t > 0.25 else VW_BELLY[3]), em
        if c.facing(2, -1):
            if part == 'snout':
                return (VW_BACK[3] if c.j < c.fh // 2 else VW_BELLY[1]), em
            if part == 'jaw':
                if c.j == 0 and c.i % 2 == 0:                                  # lower lip papillae
                    return VW_FIN[4], {'lights': G_COMB}
                return VW_BELLY[2], em
            return (VW_BACK[3] if c.j < c.fh // 2 else VW_BELLY[1]), em
        return (VW_BACK[3] if c.j < c.fh // 2 else VW_BELLY[1]), em
    if m == 'throat':
        return VW_MOUTH[2], em
    if m == 'comb':
        u, v, w = lp(c)
        if hl(u) % 2 == 1 and v < 2:
            return VW_MOUTH[1], em
        return (VW_FIN[4] if v > 1.5 else VW_FIN[3]), {'lights': G_COMB if v > 1.5 else G_CYAN_DIM}
    if m == 'ridge':
        return (VW_BACK[4] if c.top else VW_BACK[2]), em
    if m == 'bone':
        return (VW_BACK[4] if c.top else VW_BACK[2] if side_face(c) or c.facing(2, -1) else VW_BELLY[1]), em
    if m in ('veil', 'fluke'):
        u, v, w = lp(c)
        side = c.tags.get('side', 1)
        if m == 'fluke':
            ax = abs(u - 20)
            lead = 0.5 + ax * ax / 44.0
            trail = 7.0 + ax * 0.5 - (3.0 if ax < 2.5 else 0)
            if w < lead or w > trail or ax > 19.5:
                return CLEAR, em
            if w > trail - 1.2:
                return VW_FIN[4], {'lights': G_VIOLET}
            if ax < 3:
                return (VW_BACK[3] if c.top else VW_BELLY[1]), em
            return (VW_FIN[2] if hl(ax) % 4 == 0 else VW_FIN[1]) if c.top else VW_FIN[2], em
        outer = c.tags['outer']
        if outer == 3:                                                         # tail keel (vertical)
            if v > 3 - w * 0.28 or w < 0.5:
                return CLEAR, em
            return VW_FIN[2], em
        L = c.cube.size[0]
        out = u if side > 0 else L - u                                         # 0 at the root, L at the tip
        if outer == 0:
            lead, trail = 1.0 + out * 0.12, 18.0 - out * 0.05
        elif outer == 1:
            lead, trail = 3.0 + out * 0.62, 18.6 - out * 0.32
        else:
            lead, trail = 1.0 + out * 0.4, 9.0 - out * 0.2
        if w < lead or w > trail:
            return CLEAR, em
        if w > trail - 1.1:                                                    # the lit hem
            return VW_FIN[4], ({'lights': G_VIOLET} if hl(out) % 3 == 0 else {'lights': G_CYAN_DIM})
        ray = hl(out) % 7 == 3
        if c.top:
            return (VW_FIN[1] if ray else VW_FIN[2]), em
        return (VW_FIN[2] if ray else VW_FIN[3]), em
    raise ValueError(m)


# ============================================================================================== animation preview
# Same formulas as client/creature/CreatureAnimations.java (model-space radians added to the rest pose).
# phase = swim cycle angle, amount = 0 (hovering) .. 1 (full speed), t = age in ticks.

def anim_frostglint(phase, amount, t):
    a = 0.35 + 0.35 * amount
    return {'body': (0, -0.08 * a * math.sin(phase), 0), 'tail': (0, a * math.sin(phase - 0.9), 0),
            'tail_fin': (0, 0.6 * a * math.sin(phase - 1.8), 0),
            'fin_left': (0, 0, 0.3 * math.sin(t * 0.35)), 'fin_right': (0, 0, -0.3 * math.sin(t * 0.35))}


def anim_ventshell(phase, amount, t):
    out = {'antenna_left': (0.08 * math.sin(t * 0.11), 0.15 * math.sin(t * 0.07), 0),
           'antenna_right': (0.08 * math.sin(t * 0.11 + 1.3), -0.15 * math.sin(t * 0.07 + 0.6), 0),
           'tail_fan': (0.12 * math.sin(t * 0.09) + 0.25 * amount * math.sin(phase * 2), 0, 0)}
    for i in range(5):
        p = phase + i * 1.1
        for side, tag in ((1, 'l'), (-1, 'r')):
            q = p + (0 if side > 0 else math.pi)
            out[f'leg_{tag}{i}'] = (0, 0.45 * amount * math.sin(q), -side * 0.25 * amount * max(0.0, math.cos(q)))
    return out


def anim_lantern_bell(phase, amount, t):
    pulse = math.sin(phase)
    out = {'bell': (0, 0, 0)}
    flare = 0.25 + 0.35 * pulse
    out['flap_front'] = (-flare, 0, 0)
    out['flap_back'] = (flare, 0, 0)
    out['flap_left'] = (0, 0, -flare)
    out['flap_right'] = (0, 0, flare)
    for k in range(8):
        sway = 0.12 * math.sin(t * 0.05 + k * 0.9)
        trail = -0.1 * pulse
        out[f'tentacle_{k}'] = (sway + trail, 0, 0.1 * math.cos(t * 0.04 + k))
        out[f'tentacle_{k}_2'] = (sway * 1.4, 0, 0)
        out[f'tentacle_{k}_3'] = (sway * 1.8, 0, 0)
    for k in range(4):
        out[f'arm_{k}'] = (0.1 * math.sin(t * 0.06 + k), 0, 0)
        out[f'arm_{k}_2'] = (0.2 * math.sin(t * 0.06 + k - 0.7), 0, 0)
    return out


def anim_ribbonjaw(phase, amount, t, gape=0.0):
    a = 0.22 + 0.18 * amount
    out = {'head': (0, 0.25 * a * math.sin(phase + 0.6), 0), 'jaw': (gape * 0.45 + 0.04 * math.sin(t * 0.1), 0, 0),
           'frill_left': (0, 0.2 * math.sin(t * 0.2) + gape * 0.4, 0), 'frill_right': (0, -0.2 * math.sin(t * 0.2) - gape * 0.4, 0)}
    for k in range(1, 7):
        out[f'seg_{k}'] = (0, a * math.sin(phase - k * 0.75) * (0.7 if k == 1 else 1.0), 0)
    out['tail_tip'] = (0, 1.3 * a * math.sin(phase - 7 * 0.75), 0)
    return out


def anim_veilwhale(phase, amount, t, gape=0.0):
    a = 0.06 + 0.05 * amount
    out = {'head': (0.3 * a * math.sin(phase + 0.8), 0, 0), 'body': (0.25 * a * math.sin(phase), 0, 0),
           'jaw': (0.38 * gape, 0, 0),
           'tail_1': (a * math.sin(phase - 0.9), 0, 0), 'tail_2': (1.4 * a * math.sin(phase - 1.8), 0, 0),
           'tail_3': (1.8 * a * math.sin(phase - 2.7), 0, 0), 'flukes': (2.4 * a * math.sin(phase - 3.6), 0, 0)}
    flap = 0.22 * math.sin(phase * 0.5)
    out['fin_left'] = (0, 0, flap)
    out['fin_right'] = (0, 0, -flap)
    out['fin_left_tip'] = (0, 0, 0.6 * math.sin(phase * 0.5 - 0.8))
    out['fin_right_tip'] = (0, 0, -0.6 * math.sin(phase * 0.5 - 0.8))
    out['rear_fin_left'] = (0, 0, 0.3 * math.sin(phase * 0.5 - 1.2))
    out['rear_fin_right'] = (0, 0, -0.3 * math.sin(phase * 0.5 - 1.2))
    return out


# ##############################################################################################################
# HALCYON (Stage 5E): Viridia, Neridia, Aetheris and Vulkar wildlife
# ##############################################################################################################

MB_HIDE = ramp('14241f', '24403a', '35604f', '4d8268', '78ad8a')     # mossback: teal-grey hide
MB_MOSS = ramp('0f3029', '1a5244', '2a755c', '43a078', '7cd29c')     # mossback: living moss on the back
MB_BELLY = ramp('4f4536', '857660', 'b4a382', 'd6c9a6', 'efe6cb')    # mossback: cream belly and muzzle
MB_PLATE = ramp('24143a', '432763', '623c8c', '845cb4', 'b28ede')    # mossback: soft violet back plates
SC_SHELL = ramp('22122a', '3e2248', '5c3668', '7d4f8a', 'a675b0')    # spore crawler: mauve shell
SC_SKIRT = ramp('3e3630', '6e6254', '9c8d78', 'c4b6a0', 'e6dccb')    # spore crawler: pale skirt and legs
SC_PUFF = ramp('4a0c34', '84205e', 'c04492', 'e978bf', 'ffc2e6')     # spore crawler: puffballs
PG_FUR = ramp('2a2016', '4a3a28', '6e5a3e', '967e5a', 'c2a880')      # parasol glider: fawn fur
PG_MEM = ramp('0e2c2c', '17504a', '24746a', '3a9c8c', '6ccab4')      # parasol glider: teal membrane
PG_RING = ramp('4a3006', '8a5c12', 'c88e26', 'ecbc4a', 'fff0a4')     # parasol glider: gold rings
GM_WING = ramp('140e24', '2a1d44', '43306a', '624a92', '9078c0')     # glowmoth: dusky violet forewings
GM_HIND = ramp('3a3048', '6a5a7a', '9a88a8', 'c6b6cc', 'eee2ee')     # glowmoth: pale lavender hindwings
GM_FUR = ramp('0e0c1a', '1e1a34', '302a50', '4a4270', '726a9a')      # glowmoth: indigo fur
GM_GOLD = ramp('4a3408', '8a6414', 'c89a2a', 'eac85a', 'fff0b0')     # glowmoth: antennae, collar
RD_ORANGE = ramp('3e1006', '7a2a0c', 'c4521a', 'ee8a3a', 'ffc684')   # reefdart: coral orange
RD_VIOLET = ramp('180e30', '30205c', '4c368c', '7058b8', 'a28ee2')   # reefdart: violet bands and fins
RD_WHITE = ramp('3a3e48', '8a92a0', 'c4ccd6', 'e6ecf2', 'ffffff')    # reefdart: eye stripe edge, belly
LS_BODY = ramp('08241a', '123e2c', '1e5e42', '2e845c', '58b886')     # lantern slug: emerald mantle
LS_FOOT = ramp('3c4434', '6c7a5e', '9aaa86', 'c4d2ae', 'e6f0d4')     # lantern slug: pale foot
LS_TIP = ramp('3a4a06', '6a8a10', 'a8c628', 'd8ee5a', 'f6ffb0')      # lantern slug: lit cerata tips
DW_BACK = ramp('080b18', '121a30', '1e2a4a', '2e3e68', '4a5e92')     # deepwing: slate-indigo back
DW_BELLY = ramp('3a4250', '7a8698', 'aab6c6', 'd0dae6', 'eef4fa')    # deepwing: pale underside
DW_MOUTH = ramp('050508', '0e0c14', '1a1622', '2a2434', '3e364a')    # deepwing: mouth
SK_SHELL = ramp('3a3a4c', '74768e', 'acaec4', 'd6d8ea', 'f4f6ff')    # seep crab: frost-white carapace
SK_RIM = ramp('2e1a40', '583276', '8452a8', 'b080d4', 'dcbcf8')      # seep crab: lilac rims and claws
CB_SKIN = ramp('2c2448', '5a4e8a', '8c80c4', 'bcb2ea', 'eee8ff')     # cloudbell: pearly lavender
CB_GOLD = ramp('5a3006', 'a8620e', 'e8a22a', 'ffd05a', 'fff2bc')     # cloudbell: heart and tendril beads
SW_BODY = ramp('26223a', '4e4874', '7e76aa', 'b0a8d8', 'e6e2ff')     # shardwing: pale lilac body
SW_CRYS = ramp('12304e', '24608e', '4a9ccc', '88d0f2', 'dcf6ff')     # shardwing: crystal
CS_SCALE = ramp('090808', '161212', '241e1c', '362e2a', '524640')    # cinder skink: charcoal scales
CS_EMBER = ramp('4a0e00', '8c2604', 'd05010', 'f88c2c', 'ffcc74')    # cinder skink: ember seams
AD_HIDE = ramp('181616', '2e2a28', '464040', '625a58', '867e7a')     # ash delver: ash-grey hide
AD_PLATE = ramp('0e0c0c', '1e1a1a', '2e2828', '423a38', '5c5250')    # ash delver: dark back plates

G_MOSS = (90, 255, 200, 255)
G_SPORE = (255, 90, 200, 255)
G_SPORE_DIM = (120, 36, 96, 255)
G_LILAC = (200, 150, 255, 255)
G_KELP = (210, 255, 120, 255)
G_KELP_DIM = (90, 120, 40, 255)
G_TURQ = (70, 255, 230, 255)
G_EMBER = (255, 120, 30, 255)
G_EMBER_DIM = (130, 50, 10, 255)
G_RED = (255, 60, 40, 255)


# ============================================================================================== MOSSBACK

MB_LEG_Z = (-7, 0, 7)


def build_mossback():
    """Mossback: a placid six-legged grazer the size of a pony that wanders Viridia's jungle in small herds. A teal-grey
    hide with darker flank bands, a back grown over with living moss and a row of soft violet plates, a cream belly, a
    long neck carrying a broad spoon-shaped muzzle for cropping moss, fan-like ear frills, two glowing cyan cheek spots
    on each side, a tufted tail and three pairs of pillar legs with dark pads."""
    s = Creature('mossback', 'Mossback', center=14.0, bbox=(1.3, 1.5))
    body = s.top('body', pivot=(0, 14, 0))
    s.box(body, 'torso', (-6, -5, -10), (12, 10, 20), 'hide', part='torso')     # y 9..19, z -10..10
    s.box(body, 'belly', (-5, -6, -8), (10, 1, 16), 'belly')                    # y 8..9
    s.box(body, 'moss', (-5, 5, -9), (10, 2, 18), 'moss')                       # y 19..21
    for i, zz in enumerate((-7, -2, 3)):
        s.box(body, 'plate', (-1, 7, zz), (2, 3 if i == 1 else 2, 4), 'plate')  # y 21..23/24
    s.box(body, 'rump', (-5, -3, 10), (10, 7, 3), 'hide', part='rump')          # y 11..18, z 10..13
    neck = s.frame(body, 'neck', pivot=(0, 2, -9), rot=(22, 0, 0))             # raised forward
    s.box(neck, 'neck_skin', (-3, -3, -9), (6, 6, 9), 'hide', part='neck')
    head = s.frame(neck, 'head', pivot=(0, 0, -8), rot=(-38, 0, 0))            # angled down, muzzle low
    s.box(head, 'skull', (-3.5, -3, -6), (7, 6, 6), 'hide', part='skull')
    s.box(head, 'muzzle', (-3, -4, -10), (6, 4, 4), 'muzzle')
    for side, name in ((1, 'frill_left'), (-1, 'frill_right')):
        f = s.frame(head, name, pivot=(side * 3.5, 2, -2), rot=(10, -side * 35, 0))
        s.box(f, 'frill', (0 if side > 0 else -5, -1, 0), (5, 5, 0), 'frill', side=side)
    tail = s.frame(body, 'tail', pivot=(0, 2, 13), rot=(35, 0, 0))            # drooping
    s.box(tail, 'tail_skin', (-1.5, -1.5, 0), (3, 3, 7), 'hide', part='tail')
    tip = s.frame(tail, 'tail_tip', pivot=(0, 0, 7))
    s.box(tip, 'tuft', (-2, -2, 0), (4, 4, 4), 'tuft')
    for i, zz in enumerate(MB_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 4.5, -5, zz))     # hip at y 9
            s.box(leg, 'thigh', (-2, -5, -2), (4, 6, 4), 'leg')                 # y 4..10 (top inside the torso)
            shin = s.frame(leg, f'shin_{tag}{i}', pivot=(0, -5, 0))
            s.box(shin, 'shin', (-1.5, -3, -1.5), (3, 3, 3), 'leg', low=1)      # y 1..4
            s.box(shin, 'pad', (-2, -4, -2), (4, 1, 4), 'pad')                  # y 0..1
    s.paint = paint_mossback
    s.preview_scale = 8
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_mossback(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if c.top:
            return (MB_HIDE[1] if abs(x) < 1 else MB_HIDE[2]), em
        if c.bottom:
            return MB_BELLY[1], em
        u, v, w = lp(c)
        h = c.cube.size[1]
        t = v / max(1, h)
        if part == 'skull' and side_face(c):
            if hl(w) == 1 and hl(v) == 4:                                    # eye: dark with a moss-green shine
                return hexc('0a1210'), {'lights': G_MOSS}
            if hl(w) in (3, 4) and hl(v) == 2:                               # two cheek photophores
                return hexc('8ff0d8'), {'lights': G_CYAN}
            return (MB_HIDE[2] if t > 0.5 else MB_HIDE[3]), em
        if side_face(c):
            if part == 'torso' and hl(z) % 6 == 2 and t > 0.3:              # darker flank bands
                return MB_HIDE[1], em
            if t < 0.2:
                return MB_BELLY[1], em
            return (MB_HIDE[2] if t > 0.6 else MB_HIDE[3]), em
        return MB_HIDE[2], em
    if m == 'belly':
        return (MB_BELLY[2] if hl(z) % 3 else MB_BELLY[1]), em
    if m == 'moss':
        if c.top:
            k = (hl(x) + 2 * hl(z)) % 5
            if k == 0:
                return MB_MOSS[4], ({'lights': G_CYAN_DIM} if hl(z) % 4 == 0 else em)  # sparse lit moss tips
            return (MB_MOSS[3] if hl(x) % 3 else MB_MOSS[2]), em
        if c.bottom:
            return MB_MOSS[0], em
        return (MB_MOSS[2] if c.j == 0 else MB_MOSS[1] if (c.i % 2) else MB_MOSS[2]), em   # ragged fringe
    if m == 'plate':
        if c.top:
            return MB_PLATE[4], {'lights': G_VIOLET if hl(z) % 2 else G_LILAC}
        if c.facing(2, -1):
            return MB_PLATE[3], em
        return (MB_PLATE[2] if c.j < 1 else MB_PLATE[1]), em
    if m == 'muzzle':
        if c.facing(2, -1):
            if c.j == 1 and c.i in (1, 4):
                return MB_BELLY[0], em                                       # nostrils
            if c.j == c.fh - 1:
                return MB_BELLY[1], em                                       # mouth line
            return MB_BELLY[3], em
        if c.top:
            return MB_HIDE[3], em
        if c.bottom:
            return MB_BELLY[2], em
        return (MB_BELLY[3] if c.j > 1 else MB_HIDE[3]), em
    if m == 'frill':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 5 - u
        r = math.hypot(out, v - 2.5)
        if r > 4.8 or out < 0.2:
            return CLEAR, em
        if r > 3.9:
            return MB_PLATE[4], {'lights': G_VIOLET}
        return (MB_PLATE[1] if abs(v - 2.5) < 0.6 or hl(r) % 2 else MB_PLATE[2]), em
    if m == 'tuft':
        return (MB_MOSS[3] if (c.i + c.j) % 2 else MB_MOSS[2]), em
    if m == 'leg':
        if c.top:
            return MB_HIDE[2], em
        if c.tags.get('low'):
            return (MB_HIDE[1] if c.j < 2 else MB_HIDE[0]), em
        return (MB_HIDE[2] if c.j < 2 else MB_HIDE[1]), em
    if m == 'pad':
        return (hexc('2c2620') if not c.bottom else hexc('1a1612')), em
    raise ValueError(m)


# ============================================================================================== SPORE CRAWLER

SC_PUFFS = ((-3.5, 2.5, -3.5, 2), (2.5, 2.5, -2.5, 2), (-3.5, 2.5, 2.5, 2), (2.5, 2.5, 2.5, 2), (-1.5, 5.5, -1.5, 3))
SC_LEG_Z = (-5, -2, 1, 4)


def build_spore_crawler():
    """Spore Crawler: a slow, round crawler of Viridia's spore hollows, like a walking puffball. A stepped mauve shell
    studded with five pale-magenta puffballs whose caps glow like the sporebells it grazes, a cream skirt over four
    pairs of stubby legs, a blunt face and two gold-tipped eye stalks. Startled, it tucks its legs and eyes in and puffs
    a cloud of spores."""
    s = Creature('spore_crawler', 'Spore Crawler', center=4.0, bbox=(0.8, 0.6))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'skirt', (-6, -3, -7), (12, 3, 14), 'skirt')                   # y 1..4
    s.box(body, 'shell', (-5, 0, -6), (10, 3, 12), 'shell', tier=0)           # y 4..7
    s.box(body, 'dome', (-4, 3, -4), (8, 2, 8), 'shell', tier=1)              # y 7..9
    s.box(body, 'crown', (-2, 5, -2), (4, 1, 4), 'shell', tier=2)             # y 9..10
    for k, (px, py, pz, sz) in enumerate(SC_PUFFS):
        s.box(body, 'puff', (px, py, pz), (sz, sz, sz), 'puff')
    head = s.frame(body, 'head', pivot=(0, -1, -7))
    s.box(head, 'face', (-3, -2, -2), (6, 3, 2), 'face')                      # y 1..4, z -9..-7
    for side, name in ((1, 'eye_left'), (-1, 'eye_right')):
        e = s.frame(head, name, pivot=(side * 2, 1, -1), rot=(18, 0, -side * 14))
        s.box(e, 'stalk', (-0.5, 0, -0.5), (1, 4, 1), 'stalk')
        s.box(e, 'eye', (-1, 4, -1), (2, 2, 2), 'eye')
    for i, zz in enumerate(SC_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 5.5, -2.5, zz + 0.5), rot=(0, side * (zz * 4), -side * 28))
            s.box(leg, 'leg', (0 if side > 0 else -3, -0.5, -0.5), (3, 1, 1), 'leg')
    s.paint = paint_spore_crawler
    s.preview_scale = 12
    s.pose_view = (1.0, 0.6, 0.8)
    return s


def paint_spore_crawler(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'shell':
        tier = c.tags['tier']
        if c.top:
            if c.i == 0 or c.j == 0 or c.i == c.fw - 1 or c.j == c.fh - 1:
                return SC_SHELL[3], em                                       # light rim of each step
            return (SC_SHELL[2] if (hl(x) + hl(z)) % 3 else SC_SHELL[1]), em  # pitted
        if c.bottom:
            return SC_SHELL[0], em
        if c.j == 0:
            return SC_SHELL[3], em
        if tier == 0 and c.j == c.fh - 1 and c.i % 3 == 1:
            return SC_PUFF[2], {'lights': G_SPORE_DIM}                       # spore pores along the rim
        return SC_SHELL[2 if tier else 1], em
    if m == 'skirt':
        if c.top:
            return SC_SKIRT[2], em
        if c.bottom:
            return SC_SKIRT[0], em
        return (SC_SKIRT[3] if c.j == 0 else SC_SKIRT[2] if c.i % 2 else SC_SKIRT[1]), em   # pleated
    if m == 'puff':
        if c.top:
            r = max(abs(c.i - (c.fw - 1) / 2.0), abs(c.j - (c.fh - 1) / 2.0))
            return (SC_PUFF[4], {'lights': G_SPORE}) if r < 1 else (SC_PUFF[3], {'lights': G_SPORE_DIM})
        if c.bottom:
            return SC_PUFF[1], em
        return (SC_PUFF[3] if c.j == 0 else SC_PUFF[2]), ({'lights': G_SPORE_DIM} if c.j == 0 else em)
    if m == 'face':
        if c.facing(2, -1):
            if c.j == 2 and 1 <= c.i <= 4:
                return SC_SHELL[0], em                                       # mouth slit
            return SC_SKIRT[3], em
        return SC_SKIRT[2], em
    if m == 'stalk':
        return SC_SKIRT[2], em
    if m == 'eye':
        if c.top:
            return GM_GOLD[4], {'lights': G_GOLD}
        return (GM_GOLD[3] if c.j == 0 else hexc('1a1206')), ({'lights': G_GOLD} if c.j == 0 else em)
    if m == 'leg':
        return (SC_SKIRT[2] if c.top else SC_SKIRT[1]), em
    raise ValueError(m)


# ============================================================================================== PARASOL GLIDER

def build_parasol_glider():
    """Parasol Glider: a small arboreal glider of Viridia's jungle, at home under the parasol caps. A slim fawn body
    with a pale throat, big dark eyes with a teal shine, round ears, a broad four-cornered teal membrane stretched
    between its limbs and painted with gold rings like the underside of a parasol cap (the rims glow faintly), and a
    long tail ending in a flat tuft it steers with. It hangs upside down under a cap and glides from cap to cap."""
    s = Creature('parasol_glider', 'Parasol Glider', center=3.0, bbox=(0.6, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'torso', (-1.5, -1, -4), (3, 2, 8), 'fur', part='torso')       # y 2..4, z -4..4
    s.box(body, 'head', (-2, -1, -7), (4, 3, 3), 'fur', part='head')           # y 2..5, z -7..-4
    s.box(body, 'snout', (-1, -1, -8), (2, 1, 1), 'fur', part='snout')
    s.box(body, 'ear', (1, 2, -5.5), (1, 2, 1), 'ear')
    s.box(body, 'ear', (-2, 2, -5.5), (1, 2, 1), 'ear')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 1.5, 0, 0))
        s.box(w, 'membrane', (0 if side > 0 else -8, 0, -4), (8, 0, 9), 'membrane', side=side, tip=0)
        s.box(w, 'arm', (0 if side > 0 else -8, -0.5, -4.5), (8, 1, 1), 'limb')
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 8, 0, 0))
        s.box(t, 'membrane_tip', (0 if side > 0 else -4, 0, -4), (4, 0, 7), 'membrane', side=side, tip=1)
    tail = s.frame(body, 'tail', pivot=(0, 0, 4))
    s.box(tail, 'tail_fur', (-0.5, -0.5, 0), (1, 1, 6), 'fur', part='tail')
    tip = s.frame(tail, 'tail_tip', pivot=(0, 0, 6))
    s.box(tip, 'tuft', (-1.5, 0, 0), (3, 0, 4), 'tuft')
    s.paint = paint_parasol_glider
    s.preview_scale = 14
    s.pose_view = (0.4, 1.0, 0.5)
    return s


def paint_parasol_glider(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'fur':
        part = c.tags['part']
        if c.top:
            return (PG_FUR[1] if abs(x) < 0.6 and part == 'torso' else PG_FUR[2]), em   # dark dorsal stripe
        if c.bottom:
            return PG_FUR[4], em
        if part == 'head' and side_face(c):
            u, v, w = lp(c)
            if hl(w) == 1 and hl(v) in (1, 2):                               # big round eyes
                return hexc('06100f'), {'lights': G_TEAL} if hl(v) == 2 else em
            return (PG_FUR[3] if hl(v) < 1 else PG_FUR[2]), em
        if part == 'snout' and c.facing(2, -1):
            return hexc('2a1a14'), em
        if part == 'head' and c.facing(2, -1):
            return (PG_FUR[4] if c.j == c.fh - 1 else PG_FUR[3]), em
        return (PG_FUR[3] if c.j == c.fh - 1 else PG_FUR[2]), em
    if m == 'ear':
        return (PG_FUR[1] if c.facing(2, -1) else PG_FUR[2]), em
    if m == 'limb':
        return (PG_FUR[3] if c.top else PG_FUR[1]), em
    if m == 'membrane':
        u, v, w = lp(c)
        side, tip = c.tags['side'], c.tags['tip']
        L = c.cube.size[0]
        out = (u if side > 0 else L - u) + (8 if tip else 0)                 # 0 at the body, 12 at the wing tip
        # four-cornered: full depth near the body, cut to a point at the wrist, scalloped trailing edge
        lead = 0 if out < 8 else (out - 8) * 0.9
        trail = 9.0 - 0.18 * out - (0.6 if hl(out) % 3 == 1 else 0)
        if tip:
            trail = 7.0 - (out - 8) * 1.1
        if w < lead or w > trail or out > 11.8:
            return CLEAR, em
        if w > trail - 1.0:
            return PG_RING[3], {'lights': G_GOLD} if hl(out) % 2 == 0 else {'lights': G_AMBER_DIM}   # glowing rim
        r = math.hypot(out, w - 4.0)
        if hl(r) % 3 == 0:
            return (PG_RING[2] if c.top else PG_RING[3]), em                 # concentric gold gill rings
        return (PG_MEM[2] if c.top else PG_MEM[3]), em
    if m == 'tuft':
        u, v, w = lp(c)
        if abs(u - 1.5) > 0.6 + w * 0.35:
            return CLEAR, em
        return (PG_FUR[1] if hl(w) % 2 else PG_FUR[2]), em
    raise ValueError(m)


# ============================================================================================== GLOWMOTH

def build_glowmoth():
    """Glowmoth: a palm-sized night moth of Viridia. A furry indigo thorax with a gold collar, a banded abdomen whose
    tip glows cyan, two pairs of broad wings - dusky violet forewings with a lit leading edge and a glowing cyan
    eyespot ringed in gold, pale lavender hindwings drawn out into long tails tipped with light - and feathered gold
    antennae. It flutters around glowfronds and lamps at night and rests on the ground by day."""
    s = Creature('glowmoth', 'Glowmoth', center=3.0, bbox=(0.45, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'thorax', (-1.5, -1.5, -1.5), (3, 3, 3), 'fur')
    s.box(body, 'collar', (-1.5, -1.5, -2.5), (3, 3, 1), 'collar')
    s.box(body, 'head', (-1, -1, -4), (2, 2, 2), 'head')
    ab = s.frame(body, 'abdomen', pivot=(0, 0, 1.5), rot=(-12, 0, 0))
    s.box(ab, 'abdomen_body', (-1, -1, 0), (2, 2, 4), 'abdomen')
    for side, tag in ((1, 'left'), (-1, 'right')):
        a = s.frame(body, f'antenna_{tag}', pivot=(side * 0.5, 1, -3.5), rot=(35, -side * 25, 0))
        s.box(a, 'antenna', (0, -1, -4), (0, 2, 4), 'antenna')
        f = s.frame(body, f'forewing_{tag}', pivot=(side * 1, 0.5, -1))
        s.box(f, 'forewing', (0 if side > 0 else -7, 0, -1.5), (7, 0, 5), 'forewing', side=side)
        h = s.frame(body, f'hindwing_{tag}', pivot=(side * 1, 0.3, 0.5))
        s.box(h, 'hindwing', (0 if side > 0 else -6, 0, 0), (6, 0, 7), 'hindwing', side=side)
    s.paint = paint_glowmoth
    s.preview_scale = 16
    s.pose_view = (0.5, 1.0, 0.6)
    return s


def paint_glowmoth(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'fur':
        return (GM_FUR[2] if c.top else GM_FUR[1]), em
    if m == 'collar':
        return (GM_GOLD[3] if c.top or c.j == 0 else GM_GOLD[2]), em
    if m == 'head':
        if side_face(c):
            return hexc('050508'), {'lights': G_ICE} if c.j == 0 and c.i == 0 else em   # compound eyes
        return GM_FUR[2], em
    if m == 'abdomen':
        u, v, w = lp(c)
        if w > 2.9:
            return hexc('aef6ff'), {'lights': G_CYAN}                        # the lit tip
        return (GM_FUR[2] if hl(w) % 2 else GM_HIND[2]), em                  # bands
    if m == 'antenna':
        u, v, w = lp(c)
        if abs(v - 1) < 0.5:
            return GM_GOLD[3], em                                            # the shaft
        if hl(w) % 2 == 1 or w < 0.5:
            return CLEAR, em
        return GM_GOLD[2], em                                                # feather barbs
    if m == 'forewing':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 7 - u
        lead = 0.2 * out
        trail = 4.2 + 0.25 * out - (0.6 if out > 6 else 0)
        if w < lead or w > trail:
            return CLEAR, em
        if w < lead + 0.9:
            return GM_WING[4], {'lights': G_LILAC} if hl(out) % 2 == 0 else em   # lit leading edge
        d = math.hypot(out - 4.5, w - 2.6)
        if d < 0.8:
            return hexc('b4fbff'), {'lights': G_CYAN}                        # eyespot
        if d < 1.6:
            return GM_GOLD[3], em                                            # its gold ring
        return (GM_WING[2] if c.top else GM_WING[3]) if hl(out + w) % 4 else (GM_WING[1] if c.top else GM_WING[2]), em
    if m == 'hindwing':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 6 - u
        half = 2.2 - 0.25 * out                                              # tapering into a long tail
        mid = 1.5 + 0.8 * out
        if abs(w - min(mid, 5.5)) > max(0.5, half + 1.2) and not (out > 3.5 and w > 5.0 and abs(out - 4.5) < 0.9):
            return CLEAR, em
        if w > 6.0:
            return hexc('c8fbff'), {'lights': G_CYAN}                        # the tail's lit tip
        return (GM_HIND[2] if c.top else GM_HIND[3]) if hl(w) % 3 else GM_HIND[1], em
    raise ValueError(m)


# ============================================================================================== REEFDART

def build_reefdart():
    """Reefdart: a hand-long reef fish of Neridia's shallows, built like a tall coin - deep, flat and quick. Banded
    coral orange and violet with a black, white-edged stripe through the eye, a pale belly, two turquoise light spots
    behind the gill, a tall raked violet dorsal sail with a glowing lilac edge, and a lyre tail with long orange
    lobes. Schools over the reefs; curious about submersibles."""
    s = Creature('reefdart', 'Reefdart', center=5.0, bbox=(0.45, 0.45))
    body = s.top('body', pivot=(0, 5, 0))
    s.box(body, 'torso', (-1, -3, -2), (2, 6, 5), 'skin', part='torso')        # y 2..8, z -2..3
    s.box(body, 'head', (-1, -2.5, -4), (2, 5, 2), 'skin', part='head')        # y 2.5..7.5, z -4..-2
    s.box(body, 'snout', (-0.5, -0.5, -5), (1, 2, 1), 'skin', part='snout')    # y 4.5..6.5
    s.box(body, 'dorsal', (0, 3, -1.5), (0, 4, 6), 'dorsal')                  # y 8..12
    s.box(body, 'anal_fin', (0, -5, 0), (0, 2, 4), 'anal')                    # y 0..2
    for side, name in ((1, 'fin_left'), (-1, 'fin_right')):
        f = s.frame(body, name, pivot=(side * 1, -1, -1.5), rot=(0, -side * 30, -side * 20))
        s.box(f, 'pectoral', (0 if side > 0 else -3, 0, 0), (3, 0, 2), 'pectoral')
    tail = s.frame(body, 'tail', pivot=(0, 0, 3))
    s.box(tail, 'peduncle', (-0.5, -1, 0), (1, 2, 2), 'skin', part='peduncle')
    fin = s.frame(tail, 'tail_fin', pivot=(0, 0, 2))
    s.box(fin, 'caudal', (0, -4, -0.5), (0, 8, 5), 'caudal')
    s.paint = paint_reefdart
    s.preview_scale = 16
    s.pose_view = (1.0, 0.3, 0.25)
    return s


def paint_reefdart(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'skin':
        part = c.tags['part']
        zz, yy = hl(z), hl(y)
        if c.top:
            return RD_VIOLET[2], em
        if c.bottom:
            return RD_WHITE[3], em
        if part == 'snout':
            return RD_ORANGE[2], em
        if part == 'head':
            if zz == -4 and yy == 5:                                         # eye
                return hexc('06060a'), {'lights': G_ICE}
            if zz == -4 or (zz == -3 and yy in (5, 6)):
                return hexc('101018'), em                                    # the black eye stripe ...
            if zz == -3:
                return RD_WHITE[4], em                                       # ... edged in white
            if zz == -2 and yy in (4, 5) and side_face(c):
                return hexc('90fff0'), {'lights': G_TURQ}                    # gill light spots
            return (RD_ORANGE[3] if yy >= 4 else RD_WHITE[3]), em
        # body bands: orange, violet band at z 0..1, orange, violet at the tail root; pale belly row
        if yy <= 2:
            return RD_WHITE[3], em
        if zz in (0, 1) or part == 'peduncle':
            return (RD_VIOLET[2] if yy < 7 else RD_VIOLET[1]), em
        if zz == 2:
            return RD_WHITE[4], em
        return (RD_ORANGE[3] if yy < 6 else RD_ORANGE[2]), em
    u, v, w = lp(c)
    if m == 'dorsal':
        top = 4.0 - 0.45 * w
        if v > top or w < 0.2:
            return CLEAR, em
        if v > top - 0.9:
            return RD_VIOLET[4], {'lights': G_LILAC}
        return (RD_VIOLET[2] if hl(w) % 2 else RD_VIOLET[1]), em
    if m == 'anal':
        if v < 2 - (4 - w) * 0.5:
            return CLEAR, em
        return RD_VIOLET[2], em
    if m == 'pectoral':
        if w > 2 - u * 0.3:
            return CLEAR, em
        return RD_ORANGE[4], em
    if m == 'caudal':                                                        # lyre: two long lobes
        d = abs(v - 4)
        inner = 0.6 + w * 0.35
        outer = 1.6 + w * 0.5
        if d > outer or (w > 1.0 and d < inner):
            return CLEAR, em
        if d > outer - 1.0 and w > 2.5:
            return RD_ORANGE[4], {'lights': G_AMBER_DIM}
        return (RD_VIOLET[2] if w < 1.5 else RD_ORANGE[3]), em
    raise ValueError(m)


# ============================================================================================== LANTERN SLUG

LS_CERATA = ((-4, 'front'), (-2, 'front'), (1, 'rear'), (3, 'rear'))


def build_lantern_slug():
    """Lantern Slug: a sea slug the length of a forearm that grazes Neridia's lantern kelp beds. A soft emerald mantle
    with a pale, frilled foot, two rhinophore horns and two feeding tentacles, and a double row of finger-like cerata
    down its back whose tips hold the kelp's light and glow green-gold."""
    s = Creature('lantern_slug', 'Lantern Slug', center=2.0, bbox=(0.6, 0.3))
    front = s.top('front', pivot=(0, 2, 0))
    s.box(front, 'foot_front', (-3, -2, -6), (6, 2, 6), 'foot')                # y 0..2, z -6..0
    s.box(front, 'mantle_front', (-2.5, 0, -5), (5, 2, 5), 'mantle')          # y 2..4
    s.box(front, 'head', (-2, -1, -8), (4, 2, 2), 'mantle', head=1)           # y 1..3, z -8..-6
    for side, tag in ((1, 'left'), (-1, 'right')):
        r = s.frame(front, f'rhino_{tag}', pivot=(side * 1, 2, -5), rot=(-15, 0, -side * 12))
        s.box(r, 'rhinophore', (-0.5, 0, -0.5), (1, 3, 1), 'rhino')
        o = s.frame(front, f'oral_{tag}', pivot=(side * 1.5, -0.3, -8), rot=(0, -side * 30, 0))
        s.box(o, 'oral', (-0.5, -0.5, -3), (1, 1, 3), 'foot', oral=1)
    rear = s.frame(front, 'rear', pivot=(0, 0, 0))
    s.box(rear, 'foot_rear', (-2.5, -2, 0), (5, 2, 6), 'foot')                # z 0..6
    s.box(rear, 'mantle_rear', (-2, 0, 0), (4, 2, 5), 'mantle')
    tail = s.frame(rear, 'tail', pivot=(0, -1, 6))
    s.box(tail, 'tail_foot', (-1, -1, 0), (2, 1, 3), 'foot')
    k = 0
    for zz, half in LS_CERATA:
        parent = front if half == 'front' else rear
        for side in (1, -1):
            cf = s.frame(parent, f'cerata_{k}', pivot=(side * 1.8, 2, zz + 0.5), rot=(0, 0, -side * 28))
            s.box(cf, f'cerata_tip_{k}', (-0.5, 0, -0.5), (1, 3, 1), 'cerata')
            k += 1
    s.paint = paint_lantern_slug
    s.preview_scale = 14
    s.pose_view = (1.0, 0.7, 0.8)
    return s


def paint_lantern_slug(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'mantle':
        if c.tags.get('head') and side_face(c) and c.j == 0 and c.i in (0, 1):
            return hexc('061008'), em
        if c.top:
            return (LS_BODY[3] if abs(x) < 0.6 else LS_BODY[2] if (hl(z) + hl(x)) % 3 else LS_TIP[2]), em
        return (LS_BODY[2] if c.j == 0 else LS_BODY[1]), em
    if m == 'foot':
        if c.tags.get('oral'):
            return LS_FOOT[3], em
        if c.top:
            return (LS_FOOT[3] if (c.i + c.j) % 2 else LS_FOOT[2]), em       # the frilled foot rim
        if c.bottom:
            return LS_FOOT[1], em
        return (LS_FOOT[3] if c.j == 0 and c.i % 2 == 0 else LS_FOOT[2]), em
    if m == 'rhino':
        u, v, w = lp(c)
        if v > 2:
            return LS_TIP[4], {'lights': G_KELP}
        return (LS_BODY[3] if hl(v) % 2 else LS_FOOT[3]), em                 # ringed
    if m == 'cerata':
        u, v, w = lp(c)
        if v > 2 or c.top:
            return LS_TIP[4], {'lights': G_KELP}
        if v > 1:
            return LS_TIP[2], {'lights': G_KELP_DIM}
        return LS_BODY[2], em
    raise ValueError(m)


# ============================================================================================== DEEPWING

def build_deepwing():
    """Deepwing: the great ray of Neridia's trenches, four and a half blocks from wingtip to wingtip. A slate-indigo
    disc with a raised spine and rows of pale spots, a pale underside, a wide filter mouth between two curled cephalic
    fins, small gold eyes, wing margins lined with a chain of teal photophores, and a long whip tail with a lit tip.
    Flies through the deep water with slow wingbeats."""
    s = Creature('deepwing', 'Deepwing', center=6.0, bbox=(2.4, 0.8))
    body = s.top('body', pivot=(0, 6, 0))
    s.box(body, 'disc', (-7, -3, -10), (14, 6, 22), 'hide', part='disc')        # y 3..9, z -10..12
    s.box(body, 'spine', (-4, 3, -6), (8, 2, 14), 'hide', part='spine')         # y 9..11
    s.box(body, 'belly', (-6, -4, -8), (12, 1, 18), 'belly')                    # y 2..3
    s.box(body, 'head', (-6, -2, -14), (12, 4, 4), 'hide', part='head')         # y 4..8, z -14..-10
    for side, tag in ((1, 'left'), (-1, 'right')):
        hf = s.frame(body, f'horn_{tag}', pivot=(side * 5, 0, -14), rot=(0, -side * 12, 0))
        s.box(hf, 'horn', (-0.5, -3.5, -5), (1, 5, 5), 'horn', side=side)
        wf = s.frame(body, f'wing_{tag}', pivot=(side * 7, 0, 0))
        s.box(wf, 'wing_root', (0 if side > 0 else -6, -1.5, -9), (6, 3, 18), 'hide', part='root')
        s.box(wf, 'wing', (0 if side > 0 else -19, 0, -10), (19, 0, 22), 'wing', side=side, outer=0)
        tf = s.frame(wf, f'wing_{tag}_tip', pivot=(side * 19, 0, 0))
        s.box(tf, 'wing_tip', (0 if side > 0 else -10, 0, -8), (10, 0, 16), 'wing', side=side, outer=1)
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 12))
    s.box(t1, 'tail', (-1, -1, 0), (2, 2, 12), 'hide', part='tail')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 12))
    s.box(t2, 'whip', (-0.5, -0.5, 0), (1, 1, 14), 'whip')
    s.paint = paint_deepwing
    s.preview_scale = 4
    s.pose_view = (0.6, 1.0, 0.5)
    return s


def dw_spot(x, z):
    return hl(z) % 4 == 1 and (hl(abs(x)) + (2 if (hl(z) // 4) % 2 else 0)) % 4 == 1


def paint_deepwing(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if c.top:
            if part == 'spine' and abs(x) < 1:
                return DW_BACK[3], em
            if dw_spot(x, z) and part in ('disc', 'root', 'spine'):
                return DW_BELLY[3], em
            return (DW_BACK[2] if part != 'root' else DW_BACK[1]), em
        if c.bottom:
            return DW_BELLY[2], em
        if part == 'head' and c.facing(2, -1):
            if c.j == 2:
                return DW_MOUTH[1], em                                       # the wide mouth
            if c.j == 3:
                return (DW_BELLY[4], {'lights': G_TEAL}) if c.i % 2 else (DW_BELLY[2], em)   # filter plates
            return DW_BACK[2], em
        if part == 'head' and side_face(c) and c.j == 1 and c.i in (0, 1):
            return hexc('1a1004'), {'lights': G_GOLD}                        # eyes
        if part == 'tail':
            return (DW_BACK[1] if c.j < 1 else DW_BELLY[1]), em
        return (DW_BACK[2] if c.j < c.fh / 2 else DW_BELLY[1]), em
    if m == 'belly':
        return (DW_BELLY[3] if hl(x) % 4 else DW_BELLY[2]), em               # gill slit rows
    if m == 'horn':
        u, v, w = lp(c)
        if c.facing(2, -1) or (side_face(c) and w < 1):
            return DW_BACK[3], em
        return (DW_BACK[2] if v > 2 else DW_BELLY[1]), em
    if m == 'wing':
        u, v, w = lp(c)
        side, outer = c.tags['side'], c.tags['outer']
        L = c.cube.size[0]
        out = u if side > 0 else L - u
        if outer == 0:
            lead, trail = 0.6 + out * 0.36, 21.5 - out * 0.42
        else:
            lead, trail = 5.5 + out * 0.6, 12.5 - out * 0.45
        if w < lead or w > trail:
            return CLEAR, em
        edge = w < lead + 1.0 or w > trail - 1.0
        if edge:
            if hl(out) % 2 == 0:                                             # chain of margin photophores
                return hexc('9af8ec'), {'lights': G_TEAL}
            return DW_BACK[3] if c.top else DW_BELLY[2], em
        if c.top:
            if dw_spot(out, w):
                return DW_BELLY[3], em
            return (DW_BACK[2] if hl(out) % 6 else DW_BACK[1]), em           # faint ray lines
        return (DW_BELLY[2] if hl(out) % 6 else DW_BELLY[1]), em
    if m == 'whip':
        u, v, w = lp(c)
        if w > 12:
            return hexc('aaf8ff'), {'lights': G_TEAL}
        return DW_BACK[1], em
    raise ValueError(m)


# ============================================================================================== SEEP CRAB

SK_LEG_Z = (-1.5, 0, 1.5, 3)


def build_seep_crab():
    """Seep Crab: a hand-span shore crab that picks at Neridia's methane seeps. A wide, flat, frost-white carapace with
    lilac rims and pale hydrate-blue spots that glow faintly like the seeps, two black stalked eyes with a turquoise
    glint, one big and one small claw tipped in violet, and four pairs of jointed legs. Scuttles sideways."""
    s = Creature('seep_crab', 'Seep Crab', center=3.0, bbox=(0.6, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'carapace', (-4, -1, -3), (8, 2, 6), 'shell', tier=0)          # y 2..4
    s.box(body, 'dome', (-3, 1, -2), (6, 1, 4), 'shell', tier=1)               # y 4..5
    s.box(body, 'under', (-3, -2, -2), (6, 1, 4), 'under')                    # y 1..2
    for side, tag in ((1, 'left'), (-1, 'right')):
        e = s.frame(body, f'eye_{tag}', pivot=(side * 1.5, 1, -2.5))
        s.box(e, 'stalk', (-0.5, 0, -0.5), (1, 2, 1), 'stalk')
        s.box(e, 'eye', (-0.5, 2, -0.5), (1, 1, 1), 'eye')
    for side, tag, big in ((1, 'left', True), (-1, 'right', False)):
        arm = s.frame(body, f'claw_{tag}', pivot=(side * 3.5, -0.2 if big else 0.2, -3), rot=(0, side * 30, 0))
        s.box(arm, 'arm', (-0.5, -0.5, -3), (1, 1, 3), 'leg')
        hand = s.frame(arm, f'pincer_{tag}', pivot=(0, 0, -3))
        if big:
            s.box(hand, 'palm', (-1.5, -1, -3), (3, 2, 3), 'claw')
        else:
            s.box(hand, 'palm', (-1, -1, -2), (2, 2, 2), 'claw')
    for i, zz in enumerate(SK_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 4, 0, zz), rot=(0, side * (zz * 14), -side * 28))
            s.box(leg, 'leg_upper', (0 if side > 0 else -3, -0.5, -0.5), (3, 1, 1), 'leg')
            foot = s.frame(leg, f'foot_{tag}{i}', pivot=(side * 3, 0, 0), rot=(0, 0, -side * 50))
            s.box(foot, 'leg_lower', (0 if side > 0 else -2, -0.45, -0.45), (2, 1, 1), 'leg', low=1)
    s.paint = paint_seep_crab
    s.preview_scale = 14
    s.pose_view = (1.0, 0.8, 0.9)
    return s


SK_SPOTS = {(-2, -1), (1, 0), (2, -2), (-1, 1), (-3, 1), (3, 1)}


def paint_seep_crab(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'shell':
        if c.top:
            if (hl(x), hl(z)) in SK_SPOTS:
                return hexc('a8e4ff'), {'lights': G_CYAN_DIM}                # hydrate spots
            if c.i == 0 or c.i == c.fw - 1 or c.j == 0 or c.j == c.fh - 1:
                return SK_RIM[3], em
            return (SK_SHELL[3] if c.tags['tier'] else SK_SHELL[2]), em
        if c.bottom:
            return SK_SHELL[1], em
        if c.facing(2, -1) and c.tags['tier'] == 0:
            return (SK_RIM[2] if c.i % 2 else SK_RIM[3]), em                 # serrated front rim
        return (SK_RIM[2] if c.j == 0 else SK_SHELL[1]), em
    if m == 'under':
        return SK_SHELL[1], em
    if m == 'stalk':
        return SK_SHELL[2], em
    if m == 'eye':
        return hexc('050608'), ({'lights': G_TURQ} if c.top else em)
    if m == 'leg':
        if c.tags.get('low'):
            return (SK_RIM[3] if c.top else SK_RIM[2]), em
        return (SK_SHELL[3] if c.top else SK_SHELL[1]), em
    if m == 'claw':
        u, v, w = lp(c)
        if w < 1:
            return SK_RIM[4] if c.top else SK_RIM[3], em                    # violet tip
        if side_face(c) and abs(v - 1) < 0.5 and w < 2:
            return SK_RIM[0], em                                             # the pincer gap
        return (SK_SHELL[3] if c.top else SK_SHELL[2]), em
    raise ValueError(m)


# ============================================================================================== CLOUDBELL

CB_TENDRILS = ((5, 0), (-5, 0), (2.5, 4.5), (-2.5, 4.5), (2.5, -4.5), (-2.5, -4.5))


def build_cloudbell():
    """Cloudbell: a gas-bladder jelly the size of a cow that drifts around and under Aetheris' islands. A pearly
    lavender float in stacked tiers with lit seams, a small cap and a glowing sail crest on top, a waist belt with four
    rudder fins it pulses with, a gold heart glowing inside, and six beaded tendrils plus two long ribbons trailing
    below. Drawn translucent."""
    s = Creature('cloudbell', 'Cloudbell', center=22.0, bbox=(1.2, 1.6))
    s.translucent = True
    fl = s.top('body', pivot=(0, 22, 0))
    s.box(fl, 'bladder', (-7, -4, -7), (14, 9, 14), 'skin', tier=0)           # y 18..27
    s.box(fl, 'dome', (-5, 5, -5), (10, 4, 10), 'skin', tier=1)               # y 27..31
    s.box(fl, 'cap', (-2, 9, -2), (4, 2, 4), 'skin', tier=2)                  # y 31..33
    s.box(fl, 'crest', (0, 11, -4), (0, 4, 8), 'crest')                       # y 33..37
    s.box(fl, 'belt', (-8, -6, -8), (16, 2, 16), 'belt')                      # y 16..18
    s.box(fl, 'heart', (-2, -2, -2), (4, 4, 4), 'heart')                      # inside, y 20..24
    s.box(fl, 'mouth', (-3, -8, -3), (6, 2, 6), 'mouth')                      # y 14..16
    for name, piv, lo, size in (('fin_front', (0, -5, -8), (-3, 0, -4), (6, 0, 4)),
                                ('fin_back', (0, -5, 8), (-3, 0, 0), (6, 0, 4)),
                                ('fin_left', (8, -5, 0), (0, 0, -3), (4, 0, 6)),
                                ('fin_right', (-8, -5, 0), (-4, 0, -3), (4, 0, 6))):
        f = s.frame(fl, name, pivot=piv)
        s.box(f, 'fin', lo, size, 'fin')
    for k, (tx, tz) in enumerate(CB_TENDRILS):
        t1 = s.frame(fl, f'tendril_{k}', pivot=(tx, -7, tz))
        s.box(t1, 'strand', (-0.5, -6, -0.5), (1, 6, 1), 'tendril', seg=0)
        t2 = s.frame(t1, f'tendril_{k}_2', pivot=(0, -6, 0))
        s.box(t2, 'strand', (-0.5, -6, -0.5), (1, 6, 1), 'tendril', seg=1)
    for side, tag in ((1, 'left'), (-1, 'right')):
        r = s.frame(fl, f'ribbon_{tag}', pivot=(side * 1.5, -8, 0))
        s.box(r, 'ribbon', (-1.5, -13, 0), (3, 13, 0), 'ribbon')
    s.paint = paint_cloudbell
    s.preview_scale = 7
    s.pose_view = (1.0, 0.3, 0.6)
    return s


def paint_cloudbell(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'skin':
        tier = c.tags['tier']
        if c.top:
            ang = math.atan2(z, x)
            seam = abs(math.sin(ang * 3)) < 0.2
            if c.i == 0 or c.j == 0 or c.i == c.fw - 1 or c.j == c.fh - 1:
                return rgba(CB_SKIN[3], 205), em
            return (rgba(CB_SKIN[4], 200), {'lights': G_LILAC}) if seam else (rgba(CB_SKIN[2], 120), em)
        if c.bottom:
            return rgba(CB_SKIN[1], 110), em
        u, v, w = lp(c)
        along = u if abs(c.n[2]) > 0.7 else w
        width = c.cube.size[0]
        seam = abs(along - width / 2.0) < 0.6 or abs(along - 1) < 0.6 or abs(along - (width - 1)) < 0.6
        if c.j == 0:
            return rgba(CB_SKIN[3], 205), em
        if tier == 0 and hl(v) == 4 and hl(along) % 2 == 0:
            return rgba(CB_SKIN[4], 220), {'lights': G_LILAC}                # a ring of lit pores
        return (rgba(CB_SKIN[3], 190), {'lights': G_CYAN_DIM}) if seam else (rgba(CB_SKIN[2], 115), em)
    if m == 'crest':
        u, v, w = lp(c)
        top = 4.0 - abs(w - 4) * 0.7
        if v > top:
            return CLEAR, em
        if v > top - 1:
            return rgba(CB_SKIN[4], 230), {'lights': G_LILAC}
        return rgba(CB_SKIN[2], 150), em
    if m == 'belt':
        if c.top or c.bottom:
            return rgba(CB_SKIN[3], 170), em
        return (rgba(CB_SKIN[4], 220), {'lights': G_CYAN}) if c.i % 3 == 0 else (rgba(CB_SKIN[3], 190), em)
    if m == 'heart':
        return (CB_GOLD[4] if c.i in (1, 2) and c.j in (1, 2) else CB_GOLD[3]), {'lights': G_GOLD}
    if m == 'mouth':
        if c.bottom:
            return rgba(CB_GOLD[2], 200), {'lights': G_AMBER_DIM}
        return rgba(CB_SKIN[2], 150), em
    if m == 'fin':
        u, v, w = lp(c)
        along = u if c.cube.size[0] > c.cube.size[2] else w
        span = max(c.cube.size[0], c.cube.size[2])
        out = w if c.cube.size[0] > c.cube.size[2] else u
        depth = c.cube.size[2] if c.cube.size[0] > c.cube.size[2] else c.cube.size[0]
        if abs(along - span / 2.0) > span / 2.0 - (out / depth) * 1.8:
            return CLEAR, em
        return (rgba(CB_SKIN[4], 210), {'lights': G_CYAN}) if hl(along) % 2 == 0 else (rgba(CB_SKIN[2], 140), em)
    if m == 'tendril':
        u, v, w = lp(c)
        seg = c.tags['seg']
        if hl(v) == 1:
            return rgba(CB_GOLD[4], 235), {'lights': G_GOLD if seg else G_AMBER_DIM}
        return rgba(CB_SKIN[3] if seg else CB_SKIN[2], 170), em
    if m == 'ribbon':
        u, v, w = lp(c)
        wave = 1.5 + 0.9 * math.sin(v * 0.7)
        if abs(u - wave) > 1.0:
            return CLEAR, em
        if v < 1.5:
            return rgba(CB_GOLD[3], 230), {'lights': G_GOLD}
        return rgba(CB_SKIN[3], 160), ({'lights': G_LILAC} if hl(v) % 3 == 0 else em)
    raise ValueError(m)


# ============================================================================================== SHARDWING

def build_shardwing():
    """Shardwing: a swift flier of Aetheris that grazes the aether crystals in small flocks. A slender pale-lilac body
    armoured with three faceted crystal spines that glow ice-blue, a narrow head with a crystal-cutting beak, two pairs
    of stiff crystalline wings in faceted panes with lit veins, and a tail with a cross of crystal vanes."""
    s = Creature('shardwing', 'Shardwing', center=4.0, bbox=(0.6, 0.4))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'torso', (-1.5, -1, -3), (3, 2, 6), 'body')                    # y 3..5, z -3..3
    s.box(body, 'head', (-1, -1, -6), (2, 2, 3), 'body', head=1)               # z -6..-3
    s.box(body, 'beak', (-0.5, -0.5, -8), (1, 1, 2), 'beak')
    for zz, hgt in ((-2, 2), (0, 3), (2, 2)):
        s.box(body, 'spine', (-0.5, 1, zz), (1, hgt, 1), 'crystal')
    for side, tag in ((1, 'left'), (-1, 'right')):
        f = s.frame(body, f'forewing_{tag}', pivot=(side * 1.5, 0.5, -1.5))
        s.box(f, 'forewing', (0 if side > 0 else -9, 0, -1), (9, 0, 4), 'wing', side=side, fore=1)
        h = s.frame(body, f'hindwing_{tag}', pivot=(side * 1.5, 0.3, 1))
        s.box(h, 'hindwing', (0 if side > 0 else -7, 0, 0), (7, 0, 4), 'wing', side=side, fore=0)
    tail = s.frame(body, 'tail', pivot=(0, 0, 3))
    s.box(tail, 'tail_body', (-0.5, -0.5, 0), (1, 1, 4), 'body')
    v = s.frame(tail, 'tail_vanes', pivot=(0, 0, 4))
    s.box(v, 'vane_v', (0, -2, 0), (0, 4, 4), 'vane')
    s.box(v, 'vane_h', (-2, 0, 0), (4, 0, 4), 'vane')
    s.paint = paint_shardwing
    s.preview_scale = 14
    s.pose_view = (0.5, 1.0, 0.6)
    return s


def paint_shardwing(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'body':
        if c.tags.get('head') and side_face(c) and c.j == 0 and c.i == 1:
            return hexc('0a1430'), {'lights': G_ICE}                         # eye
        if c.top:
            return (SW_BODY[3] if (hl(z) + hl(x)) % 2 else SW_BODY[2]), em   # small scales
        if c.bottom:
            return SW_BODY[4], em
        return (SW_BODY[2] if c.j == 0 else SW_BODY[3]), em
    if m == 'beak':
        return (SW_CRYS[4] if c.top else SW_CRYS[3]), {'lights': G_CYAN_DIM}
    if m == 'crystal':
        if c.top:
            return SW_CRYS[4], {'lights': G_ICE}
        return (SW_CRYS[3] if c.i == 0 else SW_CRYS[2]), {'lights': G_CYAN_DIM if c.j else G_CYAN}
    if m == 'wing':
        u, v, w = lp(c)
        L = c.cube.size[0]
        out = u if c.tags['side'] > 0 else L - u
        fore = c.tags['fore']
        if fore:
            lead, trail = 0.15 * out, 3.6 - 0.12 * out
        else:
            lead, trail = 0.1 * out, 4.0 - 0.38 * out
        if w < lead or w > trail:
            return CLEAR, em
        if abs(w - lead) < 0.7 or hl(out) % 3 == 0:
            return SW_CRYS[4], {'lights': G_CYAN_DIM if hl(out) % 3 else G_ICE}   # lit veins
        facet = (hl(out) // 3 + hl(w)) % 2                                    # faceted panes
        return (SW_CRYS[2] if facet else SW_CRYS[3]) if c.top else (SW_CRYS[3] if facet else SW_CRYS[4]), em
    if m == 'vane':
        u, v, w = lp(c)
        a = abs((v if c.cube.size[1] else u) - 2)
        if a > 2 - w * 0.35:
            return CLEAR, em
        return (SW_CRYS[4], {'lights': G_ICE}) if a > 1.3 - w * 0.35 else (SW_CRYS[2], em)
    raise ValueError(m)


# ============================================================================================== CINDER SKINK

def build_cinder_skink():
    """Cinder Skink: a quick lizard the length of an arm that basks at the edges of Vulkar's lava rivers. Charcoal
    scales crazed with a lattice of glowing ember seams, a row of obsidian-black spikes, a wedge head with glowing
    heat-pit eyes, four splayed legs and a long tapering tail whose tip glows like a coal."""
    s = Creature('cinder_skink', 'Cinder Skink', center=3.0, bbox=(0.7, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'torso', (-2.5, -1.5, -4), (5, 3, 8), 'scale', part='torso')     # y 1.5..4.5, z -4..4
    for zz in (-3, -0.5, 2):
        s.box(body, 'spike', (-0.5, 1.5, zz), (1, 2, 2), 'spike')
    head = s.frame(body, 'head', pivot=(0, 0, -4))
    s.box(head, 'skull', (-2, -1.5, -4), (4, 3, 4), 'scale', part='skull')      # z -8..-4
    s.box(head, 'snout', (-1.5, -1.5, -6), (3, 2, 2), 'scale', part='snout')    # z -10..-8
    for i, zz in enumerate((-3, 3)):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 2.5, -0.5, zz), rot=(0, side * (-25 if i == 0 else 25), 0))
            s.box(leg, 'upper', (0 if side > 0 else -3, -0.5, -1), (3, 1, 2), 'scale', part='leg')
            foot = s.frame(leg, f'foot_{tag}{i}', pivot=(side * 3, 0, 0))
            s.box(foot, 'foot', (-1, -2, -1), (2, 2, 2), 'scale', part='foot')
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 4))
    s.box(t1, 'tail_a', (-1.5, -1, 0), (3, 2, 5), 'scale', part='tail')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 5))
    s.box(t2, 'tail_b', (-1, -0.5, 0), (2, 1, 5), 'scale', part='tail')
    t3 = s.frame(t2, 'tail_3', pivot=(0, 0, 5))
    s.box(t3, 'tail_c', (-0.5, -0.5, 0), (1, 1, 6), 'tip')
    s.paint = paint_cinder_skink
    s.preview_scale = 12
    s.pose_view = (0.6, 1.0, 0.5)
    return s


def ember_seam(a, b):
    """A deliberate crack lattice: diagonal seams every 5 texels crossed by a second set every 7."""
    return (a + 2 * b) % 5 == 0 or (b - a) % 7 == 0


def paint_cinder_skink(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'scale':
        part = c.tags['part']
        if part == 'skull' and side_face(c) and c.j == 0 and c.i in (0,):
            return hexc('ffd080'), {'lights': G_EMBER}                       # heat-pit eye
        if part == 'snout' and c.facing(2, -1) and c.j == c.fh - 1:
            return CS_EMBER[1], em                                           # mouth line
        if c.bottom:
            return CS_SCALE[2], em
        if c.top:
            if part in ('torso', 'tail', 'skull') and ember_seam(hl(x), hl(z)):
                return CS_EMBER[3], {'lights': G_EMBER}
            return (CS_SCALE[3] if (hl(x) + hl(z)) % 2 else CS_SCALE[2]), em
        u, v, w = lp(c)
        if part in ('torso', 'tail') and side_face(c) and ember_seam(hl(v) + 3, hl(z)):
            return CS_EMBER[2], {'lights': G_EMBER_DIM}
        return (CS_SCALE[2] if c.j == 0 else CS_SCALE[1]), em
    if m == 'spike':
        return (hexc('2a2440') if c.top else hexc('0c0a14')), em            # obsidian sheen
    if m == 'tip':
        u, v, w = lp(c)
        if w > 3:
            return CS_EMBER[4] if w > 4.5 else CS_EMBER[3], {'lights': G_EMBER}
        return CS_SCALE[2], em
    raise ValueError(m)


# ============================================================================================== ASH DELVER

AD_FEELERS = [(2.0 * math.cos(a), 2.0 * math.sin(a)) for a in [k * math.pi / 3 for k in range(6)]]


def build_ash_delver():
    """Ash Delver: a blunt, mole-like burrower as big as a dog that swims through Vulkar's loose ash. A broad shovel
    head of ash-grey plates with tiny red heat-pit eyes and a blind snout ringed by six twitching feelers, a humped
    back of three dark overlapping plates with a glowing amber seam between each, two spade-like forelimbs it digs
    with, stubby hind legs and a short tail. It surfaces in a spray of ash to sniff the air, then sinks back."""
    s = Creature('ash_delver', 'Ash Delver', center=5.0, bbox=(0.9, 0.6))
    body = s.top('body', pivot=(0, 5, 0))
    s.box(body, 'trunk', (-5, -4, -5), (10, 7, 12), 'hide', part='trunk')       # y 1..8, z -5..7
    for i, zz in enumerate((-4, 0, 4)):
        s.box(body, 'plate', (-4.5, 3, zz - 0.5), (9, 2, 4), 'plate', idx=i)    # y 8..10
    s.box(body, 'rump', (-4, -3, 7), (8, 5, 2), 'hide', part='rump')            # z 7..9
    head = s.frame(body, 'head', pivot=(0, -1, -5))
    s.box(head, 'shovel', (-5, -3, -6), (10, 4, 6), 'shovel')                  # y 1..5, z -11..-5
    s.box(head, 'snout', (-2, -2.5, -9), (4, 3, 3), 'snout')                   # z -14..-11
    feel = s.frame(head, 'feelers', pivot=(0, -1, -9))
    for k, (fx, fy) in enumerate(AD_FEELERS):
        s.box(feel, 'feeler', (fx - 0.5, fy - 0.5, -2), (1, 1, 2), 'feeler')
    for side, tag in ((1, 'left'), (-1, 'right')):
        arm = s.frame(body, f'arm_{tag}', pivot=(side * 5, -2, -3), rot=(0, 0, -side * 20))
        s.box(arm, 'spade', (0 if side > 0 else -3, -3, -2.5), (3, 4, 4), 'spade')
        hind = s.frame(body, f'hind_{tag}', pivot=(side * 4.5, -2.5, 5))
        s.box(hind, 'hind_leg', (-1.5, -2, -1.5), (3, 2, 3), 'hide', part='leg')
    tail = s.frame(body, 'tail', pivot=(0, -1, 9))
    s.box(tail, 'tail_skin', (-1, -1, 0), (2, 2, 4), 'hide', part='tail')
    s.paint = paint_ash_delver
    s.preview_scale = 10
    s.pose_view = (1.0, 0.6, 0.8)
    return s


def paint_ash_delver(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        if c.top:
            if c.tags['part'] == 'trunk' and hl(z) in (-5, -1, 3, 6):
                return CS_EMBER[3], {'lights': G_AMBER}                      # seams between the plates
            return AD_HIDE[2], em
        if c.bottom:
            return AD_HIDE[1], em
        return (AD_HIDE[2] if c.j < c.fh / 2 else AD_HIDE[3] if hl(z) % 3 else AD_HIDE[2]), em   # ash-dusted
    if m == 'plate':
        if c.top:
            return (AD_PLATE[3] if c.j == 0 else AD_PLATE[2] if c.i % 4 else AD_PLATE[1]), em
        if c.facing(2, 1) or c.facing(2, -1):
            return (CS_EMBER[2], {'lights': G_AMBER_DIM}) if c.j == c.fh - 1 else (AD_PLATE[2], em)
        return AD_PLATE[1], em
    if m == 'shovel':
        if c.top:
            return (AD_HIDE[3] if c.j % 2 else AD_HIDE[4]), em               # overlapping head scales
        if side_face(c) and c.j == 1 and c.i == 1:
            return hexc('ff6040'), {'lights': G_RED}                         # tiny heat-pit eye
        if c.facing(2, -1):
            return AD_HIDE[3], em
        return AD_HIDE[2], em
    if m == 'snout':
        if c.facing(2, -1):
            return (hexc('6a4a48') if c.i in (1, 2) and c.j in (1,) else hexc('8a6a66')), em   # bare pink-grey nose
        return AD_HIDE[3], em
    if m == 'feeler':
        return (hexc('c89a90') if c.facing(2, -1) else hexc('9a7672')), em
    if m == 'spade':
        u, v, w = lp(c)
        if v < 1:
            return hexc('1a1612'), em                                        # digging claws
        return (AD_HIDE[3] if c.top else AD_HIDE[2]), em
    raise ValueError(m)


# ============================================================================================== Halcyon animation previews
# Same formulas as client/creature/CreatureAnimations.java (model-space radians added to the rest pose).

def anim_mossback(phase, amount, t, graze=0.0):
    a = amount
    out = {'neck': (0.05 * math.sin(t * 0.05) + 0.85 * graze, 0, 0),
           'head': (0.3 * graze + 0.08 * a * math.sin(phase * 2), 0, 0),
           'tail': (0, 0.25 * math.sin(t * 0.07), 0), 'tail_tip': (0, 0.35 * math.sin(t * 0.07 - 0.8), 0),
           'frill_left': (0, 0.15 * math.sin(t * 0.09), 0), 'frill_right': (0, -0.15 * math.sin(t * 0.09), 0),
           'body': (0, 0, 0.03 * a * math.sin(phase))}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi      # tripod gait
            out[f'leg_{tag}{i}'] = (0.5 * a * math.sin(phase + off), 0, 0)
            out[f'shin_{tag}{i}'] = (-0.4 * a * max(0.0, math.cos(phase + off)), 0, 0)
    return out


def anim_spore_crawler(phase, amount, t, rest=0.0):
    a = amount
    out = {'head': (0.5 * rest, 0, 0), 'eye_left': (0.1 * math.sin(t * 0.1) - 1.4 * rest, 0, 0),
           'eye_right': (0.1 * math.sin(t * 0.1 + 1.1) - 1.4 * rest, 0, 0)}
    for i in range(4):
        for side, tag in ((1, 'l'), (-1, 'r')):
            q = phase + i * 1.2 + (0 if side > 0 else math.pi)
            out[f'leg_{tag}{i}'] = (0, 0.4 * a * math.sin(q), side * 0.9 * rest)
    return out


def anim_parasol_glider(phase, amount, t, rest=0.0):
    flex = 0.12 * math.sin(phase)
    tip = 0.2 * math.sin(phase - 0.6)
    return {'wing_left': (0, 0, flex - 1.3 * rest), 'wing_right': (0, 0, -flex + 1.3 * rest),
            'wing_left_tip': (0, 0, tip - 1.0 * rest), 'wing_right_tip': (0, 0, -tip + 1.0 * rest),
            'tail': (0.4 * rest, 0.2 * math.sin(t * 0.08), 0), 'tail_tip': (0, 0.25 * math.sin(t * 0.08 - 0.7), 0)}


def anim_glowmoth(phase, amount, t, rest=0.0):
    f = 1.0 - rest
    fore = f * (-0.25 - 0.8 * math.sin(phase)) + 0.25 * rest
    hind = f * (-0.2 - 0.7 * math.sin(phase - 0.5)) + 0.2 * rest
    return {'forewing_left': (0, -1.0 * rest, fore), 'forewing_right': (0, 1.0 * rest, -fore),
            'hindwing_left': (0, -0.8 * rest, hind), 'hindwing_right': (0, 0.8 * rest, -hind),
            'antenna_left': (0, 0.1 * math.sin(t * 0.15), 0), 'antenna_right': (0, -0.1 * math.sin(t * 0.15), 0),
            'abdomen': (0.08 * math.sin(t * 0.1), 0, 0)}


def anim_reefdart(phase, amount, t):
    a = 0.35 + 0.35 * amount
    return {'body': (0, -0.08 * a * math.sin(phase), 0), 'tail': (0, a * math.sin(phase - 0.9), 0),
            'tail_fin': (0, 0.6 * a * math.sin(phase - 1.8), 0),
            'fin_left': (0, 0, 0.3 * math.sin(t * 0.35)), 'fin_right': (0, 0, -0.3 * math.sin(t * 0.35))}


def anim_lantern_slug(phase, amount, t, graze=0.0):
    a = 0.3 + amount
    out = {'rear': (0, 0.15 * a * math.sin(phase), 0), 'tail': (0, 0.25 * a * math.sin(phase - 0.8), 0),
           'head': (0.3 * graze, 0, 0),
           'rhino_left': (0.1 * math.sin(t * 0.13), 0, 0), 'rhino_right': (0.1 * math.sin(t * 0.13 + 0.9), 0, 0),
           'oral_left': (0, 0.2 * math.sin(t * 0.1), 0), 'oral_right': (0, -0.2 * math.sin(t * 0.1 + 0.5), 0)}
    for k in range(8):
        out[f'cerata_{k}'] = (0, 0, 0.15 * math.sin(t * 0.06 + k))
    return out


def anim_deepwing(phase, amount, t):
    a = 0.18 + 0.12 * amount
    w = a * math.sin(phase)
    tip = 1.4 * a * math.sin(phase - 0.7)
    return {'wing_left': (0, 0, w), 'wing_right': (0, 0, -w), 'wing_left_tip': (0, 0, tip), 'wing_right_tip': (0, 0, -tip),
            'body': (0.03 * math.sin(phase), 0, 0),
            'tail_1': (0, 0.15 * math.sin(phase * 0.5 - 1.0), 0), 'tail_2': (0, 0.3 * math.sin(phase * 0.5 - 1.8), 0),
            'horn_left': (0, 0.1 * math.sin(t * 0.05), 0), 'horn_right': (0, -0.1 * math.sin(t * 0.05), 0)}


def anim_seep_crab(phase, amount, t, display=0.0):
    a = amount
    out = {'claw_left': (-0.5 * display * (0.6 + 0.4 * math.sin(t * 0.4)) + 0.08 * math.sin(t * 0.1), 0, 0),
           'claw_right': (-0.5 * display * (0.6 + 0.4 * math.sin(t * 0.4 + 2.0)) + 0.08 * math.sin(t * 0.1 + 1), 0, 0),
           'pincer_left': (0.15 * max(0.0, math.sin(t * 0.3)), 0, 0),
           'eye_left': (0.1 * math.sin(t * 0.12), 0, 0), 'eye_right': (0.1 * math.sin(t * 0.12 + 0.7), 0, 0)}
    for i in range(4):
        for side, tag in ((1, 'l'), (-1, 'r')):
            q = phase + i * math.pi / 2 + (0 if side > 0 else math.pi)
            out[f'leg_{tag}{i}'] = (0, 0.35 * a * math.sin(q), side * 0.25 * a * max(0.0, math.cos(q)))
    return out


def anim_cloudbell(phase, amount, t):
    pulse = math.sin(phase)
    flare = 0.2 + 0.35 * pulse
    out = {'fin_front': (flare, 0, 0), 'fin_back': (-flare, 0, 0), 'fin_left': (0, 0, flare), 'fin_right': (0, 0, -flare),
           'ribbon_left': (0.1 * math.sin(t * 0.05), 0, 0.05 * math.sin(t * 0.04)),
           'ribbon_right': (0.1 * math.sin(t * 0.05 + 1.3), 0, -0.05 * math.sin(t * 0.04 + 0.5))}
    for k in range(6):
        sway = 0.12 * math.sin(t * 0.05 + k * 1.1)
        out[f'tendril_{k}'] = (sway - 0.08 * pulse, 0, 0.1 * math.cos(t * 0.04 + k))
        out[f'tendril_{k}_2'] = (sway * 1.5, 0, 0)
    return out


def anim_shardwing(phase, amount, t):
    flap = math.sin(phase)
    fore = -0.15 - 0.9 * flap
    hind = -0.1 - 0.75 * math.sin(phase - 0.8)
    sweep = 0.25 * math.cos(phase)
    return {'forewing_left': (0, sweep, fore), 'forewing_right': (0, -sweep, -fore),
            'hindwing_left': (0, 0, hind), 'hindwing_right': (0, 0, -hind),
            'tail': (0, 0.15 * math.sin(t * 0.1), 0), 'tail_vanes': (0, 0.2 * math.sin(t * 0.1 - 0.6), 0)}


def anim_cinder_skink(phase, amount, t, display=0.0):
    a = amount
    out = {'body': (0, 0.12 * a * math.sin(phase), 0),
           'head': (-0.25 * display, -0.15 * a * math.sin(phase) + 0.08 * math.sin(t * 0.05), 0),
           'tail_1': (0, -0.2 * a * math.sin(phase - 0.5) + 0.1 * math.sin(t * 0.06), 0),
           'tail_2': (0, -0.3 * a * math.sin(phase - 1.0) + 0.15 * math.sin(t * 0.06 - 0.5), 0),
           'tail_3': (0, -0.3 * a * math.sin(phase - 1.5) + 0.2 * math.sin(t * 0.06 - 1.0), 0)}
    for i in range(2):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi      # diagonal pairs
            q = phase + off
            out[f'leg_{tag}{i}'] = (0, 0.6 * a * math.sin(q), 0)
            out[f'foot_{tag}{i}'] = (0, 0, -side * 0.3 * a * max(0.0, math.cos(q)))
    return out


def anim_ash_delver(phase, amount, t, rest=0.0):
    a = amount
    sniff = (1 - rest) * 0.12 * max(0.0, math.sin(t * 0.07))
    return {'arm_left': (0.6 * a * math.sin(phase), 0, 0), 'arm_right': (-0.6 * a * math.sin(phase), 0, 0),
            'hind_left': (-0.4 * a * math.sin(phase), 0, 0), 'hind_right': (0.4 * a * math.sin(phase), 0, 0),
            'head': (-sniff, 0, 0), 'feelers': (0, 0, 0.3 * math.sin(t * 0.5)),
            'tail': (0, 0.2 * math.sin(t * 0.08), 0)}


ANIMS = {'frostglint': anim_frostglint, 'ventshell': anim_ventshell, 'lantern_bell': anim_lantern_bell,
         'ribbonjaw': anim_ribbonjaw, 'veilwhale': anim_veilwhale,
         'mossback': anim_mossback, 'spore_crawler': anim_spore_crawler, 'parasol_glider': anim_parasol_glider,
         'glowmoth': anim_glowmoth, 'reefdart': anim_reefdart, 'lantern_slug': anim_lantern_slug,
         'deepwing': anim_deepwing, 'seep_crab': anim_seep_crab, 'cloudbell': anim_cloudbell,
         'shardwing': anim_shardwing, 'cinder_skink': anim_cinder_skink, 'ash_delver': anim_ash_delver}

# the state each preview shows in its third pose (keyword of the anim function, caption)
STATE_POSE = {'ribbonjaw': ('gape', 'gape'), 'veilwhale': ('gape', 'gape'), 'mossback': ('graze', 'graze'),
              'spore_crawler': ('rest', 'curled'), 'parasol_glider': ('rest', 'perched'), 'glowmoth': ('rest', 'resting'),
              'lantern_slug': ('graze', 'graze'), 'seep_crab': ('display', 'picking'),
              'cinder_skink': ('display', 'basking'), 'ash_delver': ('rest', 'digging')}


def posed(v, poses):
    return gvm.pose_parts(v, {k: tuple(math.degrees(a) for a in r) for k, r in poses.items() if r != (0, 0, 0)})


# ============================================================================================== output

def camel(key):
    a, *rest = key.split('_')
    return a + ''.join(p.title() for p in rest)


def write_java(creatures):
    body = '\n\n'.join(java_for(c, camel(c.key)) for c in creatures)
    centers = '\n'.join(f'    public static final float {c.key.upper()}_CENTER = {c.center / 16.0!r}F;' for c in creatures)
    src = f'''package com.starhaven.client.creature;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of Starhaven's wildlife: one {{@link LayerDefinition}} per species.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_creatures.py}} — do not edit by hand.</b> The same script paints the
 * matching atlases ({{@code textures/entity/creature/<id>.png}}) and bioluminescent layers ({{@code <id>_glow.png}}),
 * so change the geometry there and re-run it. The script docstring lists every animated part; the animation formulas
 * live in {{@link CreatureAnimations}} (mirrored by the script's previews).
 *
 * <p>Coordinates are model space: x = left, -y = up (y = 0 is the entity's feet), -z = forward (the nose).
 * {{@code *_CENTER}} is the height (blocks) of the body's middle, the point the renderer pitches the body around.
 */
public final class CreatureGeometry {{

{centers}

    private CreatureGeometry() {{}}

{body}
}}
'''
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    with open(JAVA_OUT, 'w') as f:
        f.write(src)


def bg_render(v, tex, emiss, toward, scale, night=False, extra=(), grid=False):
    return gvm.render(v, tex, emiss, toward, scale, night=night, extra=extra, grid=grid)


def preview(v, tex, emiss):
    k = v.preview_scale
    views = [('side', (1, 0, 0)), ('top', (0, 1, 0)), ('front', (0, 0, 1)), ('three quarter', (1.0, 0.6, 1.1))]
    row1 = [label(bg_render(v, tex, emiss, t, k), n) for n, t in views]
    anim = ANIMS[v.key]
    row2 = [label(bg_render(v, tex, emiss, (1.0, 0.6, 1.1), k, night=True), 'glow', (150, 160, 170))]
    for i, ph in enumerate((0.0, 2.1, 4.2)):
        kw, cap = {}, ''
        if v.key in STATE_POSE and i == 2:
            kw[STATE_POSE[v.key][0]] = 1.0
            cap = ' ' + STATE_POSE[v.key][1]
        saved = posed(v, anim(ph, 0.0 if kw.get('rest') else 1.0, ph * 20, **kw))
        view = getattr(v, 'pose_view', None) or ((0.25, 1.0, 0.15) if v.key != 'lantern_bell' else (1.0, 0.3, 0.6))
        row2.append(label(bg_render(v, tex, emiss, view, k), f'pose {i + 1}' + cap))
        gvm.unpose(saved)
    # scale: 3 px per texel, block grid, a player beside it
    xmax = max(abs(cb.origin[0]) + cb.size[0] for cb in v.cubes())
    zmax = max(cb.origin[2] + cb.size[2] for cb in v.cubes())
    sc = [label(bg_render(v, tex, emiss, (1, 0, 0), 3, extra=gvm.standing_player(0, zmax + 10), grid=True), 'scale')]
    rows = [row1, row2, sc + gvm.atlas_tiles(tex, emiss)]
    out = os.path.join(DOC_DIR, f'creature_preview_{v.key}.png')
    return gvm.sheet(rows, out)


def contact_sheet(built):
    # fixed tile size: every species in three-quarter day + glow, scaled to fit 300x220
    rows = []
    for v, tex, emiss in built:
        imgs = []
        for night in (False, True):
            k = v.preview_scale
            img = bg_render(v, tex, emiss, (1.0, 0.6, 1.1), k, night=night)
            f = min(300 / img.width, 220 / img.height, 1.0)
            if f < 1:
                img = img.resize((int(img.width * f), int(img.height * f)), Image.LANCZOS)
            tile = Image.new('RGB', (300, 220), (16, 20, 26) if night else (196, 206, 214))
            tile.paste(img, ((300 - img.width) // 2, (220 - img.height) // 2))
            imgs.append(label(tile, v.title if not night else 'glow', (40, 46, 54) if not night else (150, 160, 170)))
        rows.append(imgs)
    # two species per row
    merged = []
    for i in range(0, len(rows), 2):
        merged.append(sum(rows[i:i + 2], []))
    return gvm.sheet(merged, os.path.join(DOC_DIR, 'contact_sheet_creatures.png'))


BUILDERS = [build_frostglint, build_ventshell, build_lantern_bell, build_ribbonjaw, build_veilwhale,
            build_mossback, build_spore_crawler, build_parasol_glider, build_glowmoth,
            build_reefdart, build_lantern_slug, build_deepwing, build_seep_crab,
            build_cloudbell, build_shardwing, build_cinder_skink, build_ash_delver]


# ---- Stage 6F: the Obsidian system's species (tools/art/creatures_obsidian.py) ----
import creatures_obsidian  # noqa: E402
creatures_obsidian.extend(sys.modules[__name__])


def main(only=None):
    os.makedirs(TEX_DIR, exist_ok=True)
    built = []
    creatures = []
    for b in BUILDERS:
        v = b()
        creatures.append(v)
        if only and v.key not in only:
            continue
        tex, emiss = generate(v)
        tex.save(os.path.join(TEX_DIR, f'{v.key}.png'))
        emiss['lights'].save(os.path.join(TEX_DIR, f'{v.key}_glow.png'))
        out = preview(v, tex, emiss)
        built.append((v, tex, emiss))
        print(f'{v.key}: {len(v.cubes())} boxes, atlas {v.tex_w}x{v.tex_h}, preview {os.path.relpath(out, ROOT)}')
        for w in gst.coplanar_warnings(v):
            print(f'  z-fight: {w}')
    if not only:
        write_java(creatures)
        print('contact sheet', os.path.relpath(contact_sheet(built), ROOT))
        print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}')


if __name__ == '__main__':
    main(sys.argv[1:] or None)
