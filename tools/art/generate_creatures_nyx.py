#!/usr/bin/env python3
"""Box models of the Nyx system's wildlife (Stage 6G), on the creature pipeline of generate_creatures.py (imported, not
changed): every creature is a tree of boxes in ship space (texels; x = left, y = up from the feet, z = tail (+) / nose
(-)); this script paints the atlas and the bioluminescent layer by deliberate rules (no noise), writes
src/main/java/com/starhaven/client/nyx/NyxCreatureGeometry.java, and renders the previews
(docs/art/creature_preview_<id>.png) and the review sheet docs/art/contact_sheet_creatures_nyx.png.

Run:  python3 tools/art/generate_creatures_nyx.py

ANIMATED PARTS (the client animators are in client/nyx/NyxCreatures.java; ANIMS below mirror them for the previews)
  lumenfly      body > wing_left / wing_right (zRot buzz), body > abdomen (xRot bob), antenna_left / antenna_right
  duskhorn      body > neck (xRot, grazing) > head; body > leg_l0..1 / leg_r0..1 > shin_* (diagonal gait); body > tail
  gloomstalker  body > head; body > frill (xRot: folded flat at rest, raised and spread in a warning = display);
                body > leg_l0..2 / leg_r0..2 (tripod gait); body > tail_1 > tail_2 (rattle shake when warning)
  nocturne      body (pulse scale) > veil_0..7 (flare), arm_0..3 (trailing sway)
  rimeback      body > head; body > leg_l0..1 / leg_r0..1 > shin_*; body > tail
  icewisp       body > fin_left / fin_right (flutter), fin_top; body > streamer
  voidskate     body > wing_left / wing_right > wing_*_tip (slow undulating flap); body > tail_1 > tail_2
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
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/nyx/NyxCreatureGeometry.java')

# ---------------------------------------------------------------------------------------------- palettes
LF_BODY = ramp('0a0a14', '161628', '24243e', '363658', '50507e')     # lumenfly: dark chitin
LF_LAMP = ramp('3a5a08', '6a9a12', 'a8e030', 'd8ff70', 'f8ffd0')     # lumenfly: yellow-green lantern
LF_WING = ramp('2a3a4a', '4a6a7e', '7aa0b4', 'b4d4e2', 'e8f6fc')     # lumenfly: glassy wings
DH_HIDE = ramp('0a0814', '161226', '241c3c', '342a54', '4c3e74')     # duskhorn: dusk-violet hide
DH_BELLY = ramp('2a2834', '4a4658', '6e6a80', '9894a8', 'c4c0d0')    # duskhorn: pale belly, muzzle
DH_HORN = ramp('1a1612', '3a3026', '5e4e3a', '8a7458', 'bca486')     # duskhorn: horn
GS_HIDE = ramp('060806', '0e140e', '182218', '243424', '384e36')     # gloomstalker: moss-black hide
GS_FRILL = ramp('2a0a1a', '5a1434', '96244e', 'd84a78', 'ffa0c0')    # gloomstalker: frill (rose)
GS_EYE = (200, 255, 170, 255)
NC_BELL = ramp('1a1640', '3a3480', '6a62c0', 'a8a0f0', 'e4e0ff')     # nocturne: violet glass
NC_CORE = ramp('0a4a4a', '149090', '30d0c0', '80fff0', 'e0fffc')     # nocturne: teal core
RB_COAT = ramp('7a8a98', 'a4b4c2', 'c8d6e0', 'e4eef4', 'ffffff')     # rimeback: white shag
RB_SKIN = ramp('1a2028', '2e3844', '465464', '64768a', '8a9eb2')     # rimeback: blue-grey face, legs
RB_CRYS = ramp('1a4c7a', '3484be', '6cbce8', 'b0e8ff', 'f4ffff')     # rimeback: crystal spines
IW_SHELL = ramp('5a8aaa', '8ab8d4', 'b4daee', 'dcf2fc', 'ffffff')    # icewisp: frosted shell
IW_CORE = ramp('1a5a9a', '3a94d8', '70c8ff', 'b8ecff', 'f4ffff')     # icewisp: core
VS_SKIN = ramp('060508', '0e0b14', '18131f', '241d2e', '3a2f48')     # voidskate: near-black
VS_SEAM = ramp('2a0c4a', '4a1c7c', '7a3cc0', 'b07af0', 'ecd4ff')     # voidskate: violet seams

G_LIME = (210, 255, 90, 255)
G_TEAL = (60, 255, 220, 255)
G_ROSE = (255, 90, 150, 255)
G_VIO = (180, 120, 255, 255)
G_ICEB = (150, 220, 255, 255)
G_PALE = (200, 255, 170, 255)


# ============================================================================================== LUMENFLY
def build_lumenfly():
    """Lumenfly: a thumb-sized glowing flier of Noctis' forests. A dark chitin thorax and head with large pale eyes,
    feathery antennae, two pairs of glassy veined wings, and a fat lantern abdomen glowing yellow-green in rings."""
    s = Creature('lumenfly', 'Lumenfly', center=3.0, bbox=(0.35, 0.3))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'thorax', (-1, -1, -1.5), (2, 2, 3), 'thorax')
    s.box(body, 'head', (-1, -1, -3.5), (2, 2, 2), 'head')
    ab = s.frame(body, 'abdomen', pivot=(0, 0, 1.5), rot=(-10, 0, 0))
    s.box(ab, 'lantern', (-1.5, -1.5, 0), (3, 3, 3), 'lantern')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 1, 1, -0.5), rot=(0, 0, side * 10))
        s.box(w, 'wing', (0 if side > 0 else -5, 0, -1.5), (5, 0, 4), 'wing', side=side)
        a = s.frame(body, f'antenna_{tag}', pivot=(side * 0.4, 0.5, -2.8), rot=(40, -side * 20, 0))
        s.box(a, 'antenna', (0, -1, -3), (0, 2, 3), 'antenna')
    s.paint = paint_lumenfly
    s.preview_scale = 22
    s.pose_view = (0.5, 1.0, 0.6)
    return s


def paint_lumenfly(c):
    m = c.mat
    em = {}
    if m == 'thorax':
        return (LF_BODY[3] if c.top else LF_BODY[2]), em
    if m == 'head':
        if side_face(c):
            return hexc('d8e8ff'), {'lights': G_ICEB}                        # big pale eyes
        return LF_BODY[2], em
    if m == 'lantern':
        u, v, w = lp(c)
        if hl(w) % 2 == 0:
            return LF_LAMP[4] if c.top else LF_LAMP[3], {'lights': G_LIME}   # glowing rings
        return LF_LAMP[2], {'lights': (120, 170, 40, 255)}
    if m == 'wing':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 5 - u
        if w < 0.2 * out or w > 3.3 - 0.15 * out or out > 4.9:
            return CLEAR, em
        if hl(out) % 2 == 0 and hl(w) == 1:
            return rgba(LF_WING[4], 255), em                                 # veins
        return rgba(LF_WING[2] if c.top else LF_WING[3], 255), em
    if m == 'antenna':
        u, v, w = lp(c)
        if abs(v - 1) < 0.5:
            return LF_BODY[4], em
        if hl(w) % 2 == 1:
            return CLEAR, em
        return LF_BODY[3], em
    raise ValueError(m)


# ============================================================================================== DUSKHORN
DH_LEG_Z = (-6, 6)


def build_duskhorn():
    """Duskhorn: a tall, long-legged nocturnal grazer of Noctis. A deep dusk-violet hide with faint spots, a pale belly,
    a long neck carrying a narrow head with huge dark eyes (a teal shine), long swept-back horns with glowing tips, four
    slender legs with dark hooves and a short tufted tail."""
    s = Creature('duskhorn', 'Duskhorn', center=18.0, bbox=(0.9, 1.6))
    body = s.top('body', pivot=(0, 18, 0))
    s.box(body, 'torso', (-4, -4, -8), (8, 8, 16), 'hide', part='torso')          # y 14..22
    s.box(body, 'belly', (-3, -4.5, -6), (6, 1, 12), 'belly')
    neck = s.frame(body, 'neck', pivot=(0, 2, -7), rot=(38, 0, 0))
    s.box(neck, 'neck_skin', (-2, -2, -9), (4, 4, 9), 'hide', part='neck')
    head = s.frame(neck, 'head', pivot=(0, 0, -8), rot=(-60, 0, 0))
    s.box(head, 'skull', (-2.5, -2.5, -6), (5, 5, 6), 'hide', part='skull')
    s.box(head, 'muzzle', (-1.5, -2.5, -9), (3, 3, 3), 'muzzle')
    for side, tag in ((1, 'left'), (-1, 'right')):
        h = s.frame(head, f'horn_{tag}', pivot=(side * 1.5, 2.5, -2), rot=(-55, 0, side * 14))
        s.box(h, 'horn', (-0.5, 0, -0.5), (1, 9, 1), 'horn')
        e = s.frame(head, f'ear_{tag}', pivot=(side * 2.5, 1.5, -1), rot=(0, 0, side * 50))
        s.box(e, 'ear', (0 if side > 0 else -3, 0, -1), (3, 0, 2), 'ear', side=side)
    for i, zz in enumerate(DH_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 2.5, -4, zz))
            s.box(leg, 'thigh', (-1, -7, -1), (2, 8, 2), 'leg')
            shin = s.frame(leg, f'shin_{tag}{i}', pivot=(0, -7, 0))
            s.box(shin, 'shin', (-1, -7, -1), (2, 7, 2), 'leg', low=1)
    tail = s.frame(body, 'tail', pivot=(0, 2, 8), rot=(30, 0, 0))
    s.box(tail, 'tail_skin', (-1, -1, 0), (2, 2, 4), 'tail')
    s.paint = paint_duskhorn
    s.preview_scale = 7
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_duskhorn(c):
    m = c.mat
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if c.top:
            return (DH_HIDE[3] if (hl(c.x) + hl(c.z)) % 7 == 0 else DH_HIDE[2]), em
        if c.bottom:
            return DH_BELLY[1], em
        u, v, w = lp(c)
        if part == 'skull' and side_face(c):
            if hl(w) in (1, 2) and hl(v) in (2, 3):
                return (hexc('04060a') if not (hl(w) == 1 and hl(v) == 3) else hexc('8ff8e8')), \
                    ({'lights': G_TEAL} if hl(w) == 1 and hl(v) == 3 else em)
            return DH_HIDE[3], em
        if side_face(c) and part == 'torso' and (hl(c.z) * 3 + hl(v)) % 9 == 0 and v > 3:
            return DH_HIDE[4], em                                             # faint dapples
        h = c.cube.size[1]
        return (DH_HIDE[2] if v > h * 0.35 else DH_BELLY[1]), em
    if m == 'belly':
        return DH_BELLY[2], em
    if m == 'muzzle':
        if c.facing(2, -1):
            return (DH_BELLY[1] if c.j == 1 and c.i in (0, 2) else DH_BELLY[3]), em
        return DH_BELLY[2], em
    if m == 'horn':
        u, v, w = lp(c)
        if v > 7.5:
            return hexc('a8fff0'), {'lights': G_TEAL}
        return (DH_HORN[3] if hl(v) % 2 else DH_HORN[2]), em
    if m == 'ear':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 3 - u
        if abs(w - 1) > 1.1 - out * 0.3:
            return CLEAR, em
        return DH_HIDE[3], em
    if m == 'leg':
        u, v, w = lp(c)
        if c.tags.get('low') and v < 1.2:
            return hexc('0a0808'), em                                          # hooves
        return (DH_HIDE[2] if c.j < 2 else DH_HIDE[1]), em
    if m == 'tail':
        u, v, w = lp(c)
        if w > 2.5:
            return hexc('c8fff4'), {'lights': G_TEAL}
        return DH_HIDE[2], em
    raise ValueError(m)


# ============================================================================================== GLOOMSTALKER
GS_LEG_Z = (-5, 0, 5)


def build_gloomstalker():
    """Gloomstalker: a low, six-legged predator of the gloomwood floor, moss-black so it vanishes in the dark. A broad
    flat head with four pale-green eyes and a hooked jaw, a frill behind the head that lies flat along the back and is
    raised and spread to warn, ringed with rose photophores, a ridge of small plates down the spine, and a tail ending
    in a rattle of glowing segments."""
    s = Creature('gloomstalker', 'Gloomstalker', center=7.0, bbox=(1.0, 0.9))
    body = s.top('body', pivot=(0, 7, 0))
    s.box(body, 'torso', (-4, -2.5, -7), (8, 5, 14), 'hide', part='torso')       # y 4.5..9.5
    for zz in (-4, -1, 2, 5):
        s.box(body, 'plate', (-1, 2.5, zz), (2, 1, 2), 'plate')
    head = s.frame(body, 'head', pivot=(0, 0, -7))
    s.box(head, 'skull', (-3, -2, -6), (6, 4, 6), 'hide', part='skull')
    s.box(head, 'jaw', (-2.5, -3, -6.5), (5, 1, 5), 'jaw')
    fr = s.frame(body, 'frill', pivot=(0, 2, -5), rot=(75, 0, 0))                 # folded back along the spine
    s.box(fr, 'frill_fan', (-7, 0, 0), (14, 8, 0), 'frill')
    for i, zz in enumerate(GS_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 4, -1, zz), rot=(0, 0, -side * 30))
            s.box(leg, 'upper', (0 if side > 0 else -4, -1, -1), (4, 2, 2), 'hide', part='leg')
            foot = s.frame(leg, f'foot_{tag}{i}', pivot=(side * 4, 0, 0), rot=(0, 0, side * 30))
            s.box(foot, 'foot', (-1, -6, -1.5), (2, 6, 3), 'hide', part='foot')
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 7), rot=(-10, 0, 0))
    s.box(t1, 'tail_a', (-1.5, -1, 0), (3, 2, 6), 'hide', part='tail')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 6), rot=(-25, 0, 0))
    s.box(t2, 'rattle', (-1, -1, 0), (2, 2, 5), 'rattle')
    s.paint = paint_gloomstalker
    s.preview_scale = 9
    s.pose_view = (0.8, 0.8, 0.6)
    return s


def paint_gloomstalker(c):
    m = c.mat
    em = {}
    if m == 'hide':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'skull':
            if c.facing(2, -1) and c.j in (0, 1) and c.i in (1, 4):
                return GS_EYE, {'lights': G_PALE}                             # the forward eye pair
            if side_face(c) and hl(w) == 1 and hl(v) == 3:
                return GS_EYE, {'lights': G_PALE}                             # the side eyes
        if c.top:
            return (GS_HIDE[3] if (hl(c.x) * 2 + hl(c.z)) % 5 == 0 else GS_HIDE[2]), em
        if c.bottom:
            return GS_HIDE[1], em
        return (GS_HIDE[2] if c.j == 0 else GS_HIDE[1]), em
    if m == 'plate':
        return (GS_HIDE[4] if c.top else GS_HIDE[3]), em
    if m == 'jaw':
        if c.facing(2, -1) and c.i % 2 == 0:
            return hexc('d8d0c0'), em                                         # hooked teeth
        return GS_HIDE[1], em
    if m == 'frill':
        u, v, w = lp(c)
        d = math.hypot(u - 7, v)
        if d > 7.6 or (d > 6.4 and hl(math.degrees(math.atan2(v, u - 7))) % 30 < 8):
            return CLEAR, em                                                 # scalloped rim
        if abs(d - 5.2) < 0.6 or abs(d - 2.6) < 0.5:
            return GS_FRILL[4], {'lights': G_ROSE}                           # rings of photophores
        return (GS_FRILL[2] if hl(d) % 2 else GS_FRILL[1]), em
    if m == 'rattle':
        u, v, w = lp(c)
        if hl(w) % 2 == 0:
            return GS_FRILL[3], {'lights': G_ROSE}
        return GS_HIDE[3], em
    raise ValueError(m)


# ============================================================================================== NOCTURNE
def build_nocturne():
    """Nocturne: the rare giant of Noctis, a translucent violet bell the size of a house drifting over the luminous
    lakes. A broad bell with lit radial seams under a domed crown, a teal core glowing inside (drawn full-bright),
    eight veils hanging from the rim with glowing hems, and four long beaded arms trailing below."""
    s = Creature('nocturne', 'Nocturne', center=32.0, bbox=(2.6, 2.4))
    s.translucent = True
    b = s.top('body', pivot=(0, 32, 0))
    s.box(b, 'bell', (-16, -5, -16), (32, 10, 32), 'bell', tier=0)
    s.box(b, 'dome', (-11, 5, -11), (22, 6, 22), 'bell', tier=1)
    s.box(b, 'crown', (-5, 11, -5), (10, 3, 10), 'bell', tier=2)
    s.box(b, 'core', (-5, -3, -5), (10, 9, 10), 'core')
    for k in range(8):
        a = k * math.pi / 4
        v = s.frame(b, f'veil_{k}', pivot=(round(15 * math.sin(a), 2), -5, round(15 * math.cos(a), 2)), rot=(0, math.degrees(a), 0))
        s.box(v, 'sheet', (-6, -14, 0), (12, 14, 0), 'veil')
    for k, (ax, az) in enumerate(((4, 4), (-4, 4), (4, -4), (-4, -4))):
        arm = s.frame(b, f'arm_{k}', pivot=(ax, -5, az))
        s.box(arm, 'strand', (-0.5, -22, -0.5), (1, 22, 1), 'arm')
    s.paint = paint_nocturne
    s.preview_scale = 4
    s.pose_view = (1.0, 0.3, 0.6)
    return s


def paint_nocturne(c):
    m = c.mat
    em = {}
    if m == 'bell':
        tier = c.tags['tier']
        if c.top:
            ang = math.atan2(c.z, c.x)
            seam = abs(math.sin(ang * 4)) < 0.15
            return (rgba(NC_BELL[4], 210), {'lights': G_VIO}) if seam else (rgba(NC_BELL[2], 120 + 20 * tier), em)
        if c.bottom:
            return rgba(NC_BELL[1], 110), em
        u, v, w = lp(c)
        along = u if abs(c.n[2]) > 0.7 else w
        if c.j == c.fh - 1 and tier == 0:
            return rgba(NC_BELL[4], 230), {'lights': G_VIO}                   # the lit rim
        if hl(along) % 4 == 0:
            return rgba(NC_BELL[3], 190), {'lights': (90, 70, 160, 255)}
        return rgba(NC_BELL[2], 115), em
    if m == 'core':
        return (NC_CORE[4] if c.i % 3 == 1 and c.j % 3 == 1 else NC_CORE[3]), {'lights': G_TEAL}
    if m == 'veil':
        u, v, w = lp(c)
        hem = 13.5 - 1.5 * math.cos((u - 6) * 0.5)
        if 14 - v > hem or abs(u - 6) > 6 - (14 - v) * 0.12:
            return CLEAR, em
        if 14 - v > hem - 1.2:
            return rgba(NC_CORE[3], 230), {'lights': G_TEAL}                  # glowing hem
        return rgba(NC_BELL[3] if hl(u) % 3 == 0 else NC_BELL[2], 140), em
    if m == 'arm':
        u, v, w = lp(c)
        if hl(v) % 3 == 0:
            return rgba(NC_CORE[4], 235), {'lights': G_TEAL}
        return rgba(NC_BELL[3], 170), em
    raise ValueError(m)


# ============================================================================================== RIMEBACK
RB_LEG_Z = (-6, 6)


def build_rimeback():
    """Rimeback: a shaggy four-legged grazer of Glacius' snowfields. A deep white coat that hangs in a fringe, a row of
    four ice-blue crystal spines along the back that glow faintly, a blue-grey face with small dark eyes, short curled
    horns, sturdy legs with broad dark hooves, a stub tail."""
    s = Creature('rimeback', 'Rimeback', center=15.0, bbox=(1.3, 1.4))
    body = s.top('body', pivot=(0, 15, 0))
    s.box(body, 'torso', (-5, -5, -9), (10, 10, 18), 'coat', part='torso')        # y 10..20
    s.box(body, 'fringe', (-5.5, -7, -8), (11, 2, 16), 'fringe')
    for i, zz in enumerate((-6, -2, 2, 6)):
        s.box(body, 'spine', (-1, 5, zz - 1), (2, 3 + (i % 2) * 2, 2), 'crystal')
    head = s.frame(body, 'head', pivot=(0, 1, -9), rot=(25, 0, 0))
    s.box(head, 'skull', (-3, -3, -6), (6, 6, 6), 'skin', part='skull')
    s.box(head, 'muzzle', (-2, -3, -9), (4, 3, 3), 'skin', part='muzzle')
    s.box(head, 'forelock', (-3.5, 2, -5), (7, 2, 4), 'fringe')
    for side, tag in ((1, 'left'), (-1, 'right')):
        h = s.frame(head, f'horn_{tag}', pivot=(side * 3, 2, -3), rot=(0, 0, -side * 20))
        s.box(h, 'horn', (0 if side > 0 else -3, -0.5, -1), (3, 2, 2), 'horn')
    for i, zz in enumerate(RB_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 3.2, -5, zz))
            s.box(leg, 'thigh', (-1.5, -5, -1.5), (3, 6, 3), 'coat', part='thigh')
            shin = s.frame(leg, f'shin_{tag}{i}', pivot=(0, -5, 0))
            s.box(shin, 'shin', (-1, -5, -1), (2, 5, 2), 'skin', part='shin')
    tail = s.frame(body, 'tail', pivot=(0, 2, 9), rot=(40, 0, 0))
    s.box(tail, 'tail_tuft', (-1.5, -1.5, 0), (3, 3, 3), 'coat', part='tail')
    s.paint = paint_rimeback
    s.preview_scale = 7
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_rimeback(c):
    m = c.mat
    em = {}
    if m == 'coat':
        if c.top:
            return (RB_COAT[3] if (hl(c.x) + 2 * hl(c.z)) % 3 else RB_COAT[4]), em
        if c.bottom:
            return RB_COAT[1], em
        return (RB_COAT[3] if c.i % 2 == 0 else RB_COAT[2]) if c.j < c.fh - 1 else RB_COAT[1], em
    if m == 'fringe':
        if c.top:
            return RB_COAT[3], em
        return (RB_COAT[2] if (c.i + c.j) % 2 else RB_COAT[1]), em          # hanging locks
    if m == 'crystal':
        u, v, w = lp(c)
        return (RB_CRYS[4] if v > c.cube.size[1] - 1 else RB_CRYS[3] if c.top or c.i == 0 else RB_CRYS[2]), \
            {'lights': G_ICEB if v > c.cube.size[1] - 1.5 else (60, 110, 150, 255)}
    if m == 'skin':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'skull' and side_face(c) and hl(w) == 1 and hl(v) == 3:
            return hexc('060a10'), em                                         # eye
        if part == 'muzzle' and c.facing(2, -1) and c.j == 1 and c.i in (0, 3):
            return RB_SKIN[0], em
        if part == 'shin' and v < 1.2:
            return hexc('14161a'), em                                         # hooves
        return (RB_SKIN[3] if c.top else RB_SKIN[2]), em
    if m == 'horn':
        return (RB_SKIN[4] if c.top else RB_SKIN[3]), em
    raise ValueError(m)


# ============================================================================================== ICEWISP
def build_icewisp():
    """Icewisp: a fist-sized flier of Glacius: a frosted, faceted ice-white shell around a glowing blue core (drawn
    full-bright), two fluttering fin-wings and a crest fin, and a long glowing streamer behind."""
    s = Creature('icewisp', 'Icewisp', center=3.5, bbox=(0.4, 0.4))
    s.translucent = True
    b = s.top('body', pivot=(0, 3.5, 0))
    s.box(b, 'shell', (-2, -2, -2), (4, 4, 4), 'shell')
    s.box(b, 'core', (-1, -1, -1), (2, 2, 2), 'core')
    for side, tag in ((1, 'left'), (-1, 'right')):
        f = s.frame(b, f'fin_{tag}', pivot=(side * 2, 0, 0))
        s.box(f, 'fin', (0 if side > 0 else -4, 0, -2), (4, 0, 4), 'fin', side=side)
    t = s.frame(b, 'fin_top', pivot=(0, 2, 0))
    s.box(t, 'crest', (0, 0, -1.5), (0, 3, 3), 'crest')
    st = s.frame(b, 'streamer', pivot=(0, 0, 2))
    s.box(st, 'tail', (-0.5, -0.5, 0), (1, 1, 6), 'streamer')
    s.paint = paint_icewisp
    s.preview_scale = 20
    s.pose_view = (0.6, 0.8, 0.6)
    return s


def paint_icewisp(c):
    m = c.mat
    em = {}
    if m == 'shell':
        if c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1):
            return rgba(IW_SHELL[4], 230), em                                 # frosted facet edges
        return rgba(IW_SHELL[2], 110), em
    if m == 'core':
        return IW_CORE[4] if c.top else IW_CORE[3], {'lights': G_ICEB}
    if m == 'fin':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 4 - u
        if abs(w - 2) > 2 - out * 0.4:
            return CLEAR, em
        return rgba(IW_SHELL[3] if out > 2.5 else IW_SHELL[2], 200), ({'lights': G_ICEB} if out > 3 else em)
    if m == 'crest':
        u, v, w = lp(c)
        if v > 3 - abs(w - 1.5) * 1.2:
            return CLEAR, em
        return rgba(IW_SHELL[4], 210), em
    if m == 'streamer':
        u, v, w = lp(c)
        return rgba(IW_CORE[3] if hl(w) % 2 == 0 else IW_CORE[2], 220), {'lights': G_ICEB if w > 3 else (60, 110, 150, 255)}
    raise ValueError(m)


# ============================================================================================== VOIDSKATE
def build_voidskate():
    """Voidskate: a near-black diamond-winged glider of Umbra, wide as a door. A low flat body, broad wings in two
    jointed sections whose seams and edges glow violet, small eyes on top, and a long whip tail with a lit tip."""
    s = Creature('voidskate', 'Voidskate', center=3.0, bbox=(1.2, 0.4))
    b = s.top('body', pivot=(0, 3, 0))
    s.box(b, 'disc', (-3, -1.5, -6), (6, 3, 12), 'skin', part='disc')
    s.box(b, 'snout', (-2, -1, -9), (4, 2, 3), 'skin', part='snout')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(b, f'wing_{tag}', pivot=(side * 3, 0, 0))
        s.box(w, 'wing', (0 if side > 0 else -7, -0.5, -5), (7, 1, 10), 'wing', side=side, seg=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 7, 0, 0))
        s.box(t, 'wing_tip', (0 if side > 0 else -6, -0.5, -3), (6, 1, 6), 'wing', side=side, seg=1)
    t1 = s.frame(b, 'tail_1', pivot=(0, 0, 6))
    s.box(t1, 'tail_a', (-0.5, -0.5, 0), (1, 1, 8), 'tail', seg=0)
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 8))
    s.box(t2, 'tail_b', (-0.5, -0.5, 0), (1, 1, 8), 'tail', seg=1)
    s.paint = paint_voidskate
    s.preview_scale = 9
    s.pose_view = (0.5, 1.0, 0.6)
    return s


def paint_voidskate(c):
    m = c.mat
    em = {}
    if m == 'skin':
        part = c.tags['part']
        if c.top and part == 'disc' and hl(c.z) == -5 and abs(c.x) > 1:
            return hexc('e0c8ff'), {'lights': G_VIO}                          # eyes on top
        if c.top:
            return (VS_SKIN[3] if abs(c.x) < 1 else VS_SKIN[2]), em
        if c.bottom:
            return VS_SKIN[3], em
        return VS_SKIN[1], em
    if m == 'wing':
        u, v, w = lp(c)
        seg = c.tags['seg']
        out = u if c.tags['side'] > 0 else c.cube.size[0] - u
        depth = c.cube.size[2]
        if seg == 0:
            half = 5 - out * 0.25
        else:
            half = 3 - out * 0.5
        if abs(w - depth / 2) > half:
            return CLEAR, em
        if abs(w - depth / 2) > half - 0.9:
            return VS_SEAM[3], {'lights': G_VIO}                              # glowing edge
        if c.top and hl(out) % 3 == 2:
            return VS_SEAM[1], {'lights': (90, 50, 150, 255)}                 # radial seams
        return (VS_SKIN[2] if c.top else VS_SKIN[3]), em
    if m == 'tail':
        u, v, w = lp(c)
        if c.tags['seg'] == 1 and w > 6:
            return VS_SEAM[4], {'lights': G_VIO}
        return VS_SKIN[2], em
    raise ValueError(m)


# ============================================================================================== animations (mirror NyxCreatures)
def anim_lumenfly(phase, amount, t):
    buzz = math.sin(t * 1.6)
    return {'wing_left': (0, 0, 0.7 * buzz), 'wing_right': (0, 0, -0.7 * buzz),
            'abdomen': (0.12 * math.sin(t * 0.2), 0, 0),
            'antenna_left': (0.1 * math.sin(t * 0.3), 0, 0), 'antenna_right': (0.1 * math.sin(t * 0.3 + 1), 0, 0)}


def anim_duskhorn(phase, amount, t, graze=0.0):
    a = amount
    out = {'neck': (0.05 * math.sin(t * 0.05) + 0.9 * graze, 0, 0), 'head': (0.35 * graze, 0, 0),
           'tail': (0, 0.3 * math.sin(t * 0.08), 0)}
    for i in range(2):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0.45 * a * math.sin(phase + off), 0, 0)
            out[f'shin_{tag}{i}'] = (-0.35 * a * max(0.0, math.cos(phase + off)), 0, 0)
    return out


def anim_gloomstalker(phase, amount, t, display=0.0):
    a = amount
    out = {'frill': (-1.25 * display, 0, 0), 'head': (-0.2 * display, 0.1 * math.sin(t * 0.05), 0),
           'tail_1': (0.3 * display, 0.15 * math.sin(t * 0.06), 0),
           'tail_2': (0.2 * display, 0.25 * display * math.sin(t * 1.5) + 0.2 * math.sin(t * 0.06 - 0.5), 0)}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0, 0.5 * a * math.sin(phase + off), 0)
    return out


def anim_nocturne(phase, amount, t):
    pulse = math.sin(phase)
    out = {}
    for k in range(8):
        out[f'veil_{k}'] = (-(0.15 + 0.25 * pulse), 0, 0)
    for k in range(4):
        out[f'arm_{k}'] = (0.1 * math.sin(t * 0.04 + k), 0, 0.08 * math.cos(t * 0.03 + k))
    return out


def anim_rimeback(phase, amount, t, graze=0.0):
    a = amount
    out = {'head': (0.6 * graze + 0.05 * math.sin(t * 0.05), 0, 0), 'tail': (0, 0.3 * math.sin(t * 0.1), 0)}
    for i in range(2):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0.5 * a * math.sin(phase + off), 0, 0)
            out[f'shin_{tag}{i}'] = (-0.4 * a * max(0.0, math.cos(phase + off)), 0, 0)
    return out


def anim_icewisp(phase, amount, t):
    f = math.sin(t * 0.9)
    return {'fin_left': (0, 0, 0.6 * f), 'fin_right': (0, 0, -0.6 * f), 'fin_top': (0, 0.2 * math.sin(t * 0.3), 0),
            'streamer': (0.15 * math.sin(t * 0.25), 0.25 * math.sin(t * 0.2), 0)}


def anim_voidskate(phase, amount, t):
    w = 0.25 * math.sin(phase)
    tip = 0.4 * math.sin(phase - 0.8)
    return {'wing_left': (0, 0, w), 'wing_right': (0, 0, -w), 'wing_left_tip': (0, 0, tip), 'wing_right_tip': (0, 0, -tip),
            'tail_1': (0, 0.2 * math.sin(t * 0.08), 0), 'tail_2': (0, 0.35 * math.sin(t * 0.08 - 0.7), 0)}


ANIMS = {'lumenfly': anim_lumenfly, 'duskhorn': anim_duskhorn, 'gloomstalker': anim_gloomstalker,
         'nocturne': anim_nocturne, 'rimeback': anim_rimeback, 'icewisp': anim_icewisp, 'voidskate': anim_voidskate}
STATE_POSE = {'duskhorn': ('graze', 'graze'), 'gloomstalker': ('display', 'warning'), 'rimeback': ('graze', 'graze')}

BUILDERS = [build_lumenfly, build_duskhorn, build_gloomstalker, build_nocturne, build_rimeback, build_icewisp, build_voidskate]


def write_java(creatures):
    body = '\n\n'.join(java_for(c, gc.camel(c.key)) for c in creatures)
    centers = '\n'.join(f'    public static final float {c.key.upper()}_CENTER = {c.center / 16.0!r}F;' for c in creatures)
    src = f'''package com.starhaven.client.nyx;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of the Nyx system's wildlife (Stage 6G): one {{@link LayerDefinition}} per species.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_creatures_nyx.py}} — do not edit by hand.</b> The same script paints the
 * atlases ({{@code textures/entity/creature/<id>.png}}) and bioluminescent layers ({{@code <id>_glow.png}}); the
 * animation formulas live in {{@link NyxCreatures}} (mirrored by the script's previews).
 *
 * <p>Model space: x = left, -y = up (y = 0 is the entity's feet), -z = forward. {{@code *_CENTER}} is the height
 * (blocks) of the body's middle, the point the renderer pitches the body around.
 */
public final class NyxCreatureGeometry {{

{centers}

    private NyxCreatureGeometry() {{}}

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
    merged = [sum(rows[i:i + 2], []) for i in range(0, len(rows), 2)]
    return gvm.sheet(merged, os.path.join(DOC_DIR, 'contact_sheet_creatures_nyx.png'))


def main():
    gc.ANIMS.update(ANIMS)
    gc.STATE_POSE.update(STATE_POSE)
    gc.gst.FONT.setdefault('Q', '010101101011011')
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
