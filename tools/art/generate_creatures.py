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


ANIMS = {'frostglint': anim_frostglint, 'ventshell': anim_ventshell, 'lantern_bell': anim_lantern_bell,
         'ribbonjaw': anim_ribbonjaw, 'veilwhale': anim_veilwhale}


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
        kw = {}
        if v.key in ('ribbonjaw', 'veilwhale') and i == 2:
            kw['gape'] = 1.0
        saved = posed(v, anim(ph, 1.0, ph * 20, **kw))
        row2.append(label(bg_render(v, tex, emiss, (0.25, 1.0, 0.15) if v.key != 'lantern_bell' else (1.0, 0.3, 0.6), k),
                          f'swim {i + 1}' + (' gape' if kw else '')))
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


BUILDERS = [build_frostglint, build_ventshell, build_lantern_bell, build_ribbonjaw, build_veilwhale]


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
