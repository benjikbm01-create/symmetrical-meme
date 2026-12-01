#!/usr/bin/env python3
"""Box models of the Elysian wildlife (Stage 6E): ten species on the pipeline of generate_creatures.py (imported, not
changed): geometry trees in ship space, deliberate texel painting (no noise), a bioluminescent layer, the generated
Java mesh class and preview sheets.

Run:  python3 tools/art/generate_creatures_elysian.py

Writes textures/entity/creature/<id>.png and <id>_glow.png, src/main/java/com/starhaven/client/creature/
ElysianCreatureGeometry.java, docs/art/creature_preview_<id>.png and docs/art/contact_sheet_creatures_elysian.png.

ANIMATED PARTS (mirrored by client/creature/ElysianCreatureAnimations.java; ANIMS below uses the same formulas)
  windray       body > wing_left/right > wing_*_tip (zRot flap), body > tail_1 > tail_2 (yRot), body > lobe_left/right
  puffkin       body (bob; sac pulse by scale), body > feeler_0..3 (sway), body > crest
  plumehorn     body > neck > head > ear_left/right; body > leg_fl/fr/hl/hr (diagonal gait); body > tail
  shimmerhorn   body > neck (graze) > head > antler_left/right; body > leg_fl/fr/hl/hr > shin_*; body > tail
  glimmerkit    body > head > ear_left/right; body > leg_fl/fr/hl/hr; body > tail > tail_tip
  nightwisp     body > wing_left/right (glide flex; folded at rest) > wing_*_tip; body > tail_1 > tail_2
  thornmaw      body > head > jaw (gape on warning); body > quills (raised on warning); legs; body > tail
  pearlback     body > flipper_fl/fr (stroke), flipper_hl/hr; body > head
  sunskipper    body > tail > tail_fin (wave), body > wing_left/right (fin flutter)
  shore_strider body > neck > head (feeding dip); body > leg_left/right > shin_left/right (stride); body > tail
"""
import math
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import generate_creatures as gc  # noqa: E402
from generate_creatures import Creature, lp, side_face, ramp, gvm, gst  # noqa: E402
from generate_ship_textures import generate, java_for, hl, label  # noqa: E402
from pixelkit import hexc, CLEAR  # noqa: E402

ROOT = gst.ROOT
TEX_DIR = gc.TEX_DIR
DOC_DIR = gc.DOC_DIR
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/creature/ElysianCreatureGeometry.java')

# ---------------------------------------------------------------------------------------------- palettes
WR_BACK = ramp('1c2a4a', '2e4a7a', '4a74a8', '7aa6d4', 'bcdcf4')       # windray: sky-blue back
WR_BELLY = ramp('6a7a90', 'a0b2c6', 'cad8e6', 'e6eef6', 'fafcff')      # pale belly
WR_EDGE = ramp('3a2a6a', '6a4ab0', '9a7ae0', 'c8b0f6', 'f0e6ff')       # lilac wing edge
PK_SAC = ramp('6a3a5a', 'a8608e', 'd890ba', 'f4c0dc', 'fff0f8')        # puffkin: pink gas sac
PK_CROWN = ramp('5a4a10', '9a7e1a', 'd2b03a', 'f2da6a', 'fff6c0')
PH_WOOL = ramp('6a6258', 'a49a8a', 'cfc6b4', 'ebe4d6', 'fbf8f0')       # plumehorn: cream wool
PH_BACK = ramp('3a2e5a', '5e4a8a', '8a74b4', 'b4a2d8', 'dcd2f2')       # lavender saddle
PH_HORN = ramp('5a400e', '9a7020', 'd2a23a', 'f2cc6a', 'fff0b8')
SH_HIDE = ramp('1a2232', '2e3a52', '465674', '647898', '8ea2c0')       # shimmerhorn: dusky blue
SH_BELLY = ramp('5a6470', '8a96a2', 'b2bcc6', 'd2dae2', 'eef2f6')
SH_ANT = ramp('0e4a5a', '1a8a9c', '30c4d4', '7ef0f4', 'd4ffff')        # glowing antler-fronds
GK_FUR = ramp('2e2442', '4a3a6a', '6a5a92', '9484b8', 'c2b6dc')        # glimmerkit violet-grey
GK_CREAM = ramp('8a7a66', 'b8a88e', 'dccdb2', 'f0e6d2', 'fffaf0')
NW_BODY = ramp('0c0a22', '1a163e', '2c265e', '423a84', '6458aa')       # nightwisp indigo
NW_WING = ramp('2a1a4a', '4a2e7a', '7048a8', 'a07ad4', 'd6c0f4')
TM_HIDE = ramp('0c120e', '18241c', '263828', '38503a', '506a50')       # thornmaw dark moss
TM_STRIPE = ramp('060806', '0e140e', '162016', '1e2c1e', '2a3a2a')
TM_QUILL = ramp('6a6458', 'a8a090', 'd6cebc', 'eee8d8', 'fffcf2')
TM_WARN = ramp('5a1a04', 'a8400a', 'ec7a1a', 'ffb04a', 'ffe2a0')
PB_SHELL = ramp('6a5a6a', 'a890a6', 'd6c0d4', 'eee0ec', 'fff6fc')      # pearlback pearly shell
PB_SKIN = ramp('1e3a3a', '2e5a58', '46807a', '6aa69e', 'a2d4cc')
SK_BACK = ramp('0a2a4a', '14487a', '2070a8', '4aa0d4', '9ad4f4')       # sunskipper
SK_SIDE = ramp('6a5a2a', 'a8903e', 'd8c060', 'f2e08e', 'fffad0')
SK_FIN = ramp('6a4a0a', 'b0801a', 'e8b23a', 'ffd86a', 'fff4c0')
ST_WHITE = ramp('6a6e74', 'a6acb4', 'd0d6dc', 'eaeef2', 'fbfcfd')      # shore strider
ST_TEAL = ramp('0b3532', '16766e', '2bb3a8', '68d5ca', 'baf2ea')
ST_ORANGE = ramp('4a2005', 'a24e0e', 'f08a24', 'f9b35f', 'ffdcab')

G_SKY = (120, 200, 255, 255)
G_LILAC = (200, 160, 255, 255)
G_PINK = (255, 140, 200, 255)
G_GOLD = (255, 210, 90, 255)
G_CYAN = (80, 230, 255, 255)
G_CYAN_DIM = (30, 120, 140, 255)
G_ORANGE = (255, 140, 40, 255)
G_WARM = (255, 236, 180, 255)
EYE = hexc('0a0a10')


def body_shade(c, r, top=3, mid=2, low=1):
    if c.top:
        return r[top]
    if c.bottom:
        return r[low]
    return r[mid] if c.j < max(1, c.fh // 2) else r[max(0, mid - 1)]


# ============================================================================================== WINDRAY

def build_windray():
    """Windray: a great sky manta of Zephyria, two and a half blocks across. A flattened sky-blue body with a pale
    belly, broad wings that ripple at the tips, lilac feathered trailing edges studded with glowing blue dots, two
    curled head lobes, gold-ringed eyes and a long whip tail with a lit tip. Sails the updrafts between the levels."""
    s = Creature('windray', 'Windray', center=6.0, bbox=(2.2, 0.7))
    body = s.top('body', pivot=(0, 6, 0))
    s.box(body, 'torso', (-5, -2, -8), (10, 4, 15), 'back', part='torso')
    s.box(body, 'head', (-4, -1.5, -11), (8, 3, 3), 'back', part='head')
    for side, tag in ((1, 'left'), (-1, 'right')):
        lobe = s.frame(body, f'lobe_{tag}', pivot=(side * 3, -0.5, -11), rot=(15, 0, 0))
        s.box(lobe, 'lobe', (-0.5 if side > 0 else -0.5, -1, -3), (1, 2, 3), 'lobe')
        w = s.frame(body, f'wing_{tag}', pivot=(side * 5, 0, -2))
        s.box(w, 'wing', (0 if side > 0 else -10, -0.5, -6), (10, 1, 12), 'wing', side=side, tip=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 10, 0, 0))
        s.box(t, 'wing_tip', (0 if side > 0 else -8, 0, -4), (8, 0, 9), 'membrane', side=side)
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 7))
    s.box(t1, 'tail', (-1, -0.5, 0), (2, 1, 8), 'back', part='tail')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 8))
    s.box(t2, 'tail_end', (-0.5, -0.5, 0), (1, 1, 10), 'tailend')
    s.paint = paint_windray
    s.preview_scale = 6
    s.pose_view = (0.4, 1.0, 0.5)
    return s


def paint_windray(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'back':
        if c.bottom:
            return (WR_BELLY[3] if hl(x + z) % 5 else WR_BELLY[2]), em
        if c.top:
            if c.tags['part'] == 'torso' and (hl(x) * 3 + hl(z) * 5) % 11 == 0:
                return WR_BELLY[4], em                                    # pale back spots
            return (WR_BACK[3] if abs(x) < 1.2 else WR_BACK[2]), em
        if c.tags['part'] == 'head' and side_face(c) and c.i in (1, 2) and c.j == 1:
            return EYE, {'lights': G_GOLD} if c.i == 1 else em
        return WR_BACK[1], em
    if m == 'lobe':
        return (WR_EDGE[3] if c.top else WR_EDGE[2]), em
    if m == 'wing':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 10 - u
        if c.bottom:
            return WR_BELLY[2], em
        if not c.top:
            return WR_BACK[1], em
        if w > 10.5:
            return WR_EDGE[3], ({'lights': G_SKY} if hl(out) % 3 == 1 else em)   # feathered trailing edge
        if hl(out + w * 0.5) % 4 == 0:
            return WR_BACK[3], em                                         # wing rays
        return WR_BACK[2], em
    if m == 'membrane':
        u, v, w = lp(c)
        out = u if c.tags['side'] > 0 else 8 - u
        lead = out * 0.45
        trail = 9 - out * 0.7
        if w < lead or w > trail:
            return CLEAR, em
        if w > trail - 1.2:
            return WR_EDGE[4], {'lights': G_SKY} if hl(out) % 2 == 0 else {'lights': G_LILAC}
        return (WR_BACK[2] if c.top else WR_BELLY[2]) if hl(out + w) % 3 else (WR_BACK[3] if c.top else WR_BELLY[3]), em
    if m == 'tailend':
        u, v, w = lp(c)
        if w > 8.5:
            return WR_EDGE[4], {'lights': G_SKY}
        return WR_BACK[1], em
    raise ValueError(m)


def anim_windray(phase, amount, t):
    a = 0.22 + 0.1 * amount
    w = a * math.sin(phase)
    tip = 1.3 * a * math.sin(phase - 0.8)
    return {'wing_left': (0, 0, w), 'wing_right': (0, 0, -w), 'wing_left_tip': (0, 0, tip), 'wing_right_tip': (0, 0, -tip),
            'tail_1': (0, 0.2 * math.sin(phase * 0.5 - 1.0), 0), 'tail_2': (0, 0.35 * math.sin(phase * 0.5 - 1.9), 0),
            'lobe_left': (0.15 * math.sin(t * 0.06), 0, 0), 'lobe_right': (0.15 * math.sin(t * 0.06 + 1), 0, 0)}


# ============================================================================================== PUFFKIN

def build_puffkin():
    """Puffkin: a fist-sized floating gas-sac animal. A round pink sac with pale stripes and a gold crest, two bright
    black eyes, four striped feelers hanging below that it fans to steer; the sac glows softly from inside."""
    s = Creature('puffkin', 'Puffkin', center=5.0, bbox=(0.5, 0.5))
    body = s.top('body', pivot=(0, 5, 0))
    s.box(body, 'sac', (-3, -2.5, -3), (6, 6, 6), 'sac')
    s.box(body, 'cap', (-2, 3.5, -2), (4, 1, 4), 'sac', cap=1)
    crest = s.frame(body, 'crest', pivot=(0, 4.5, 0))
    s.box(crest, 'crest_fin', (0, 0, -2), (0, 2, 4), 'crest')
    for k, (fx, fz) in enumerate(((-1.5, -1.5), (1.5, -1.5), (-1.5, 1.5), (1.5, 1.5))):
        f = s.frame(body, f'feeler_{k}', pivot=(fx, -2.5, fz))
        s.box(f, 'feeler', (-0.5, -4, 0), (1, 4, 0), 'feeler')
    s.paint = paint_puffkin
    s.preview_scale = 18
    s.pose_view = (1.0, 0.5, 0.8)
    return s


def paint_puffkin(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'sac':
        if c.facing(2, -1) and not c.tags.get('cap') and c.j == 2 and c.i in (1, 4):
            return EYE, {'lights': G_WARM} if c.i == 1 else em
        if c.top:
            return PK_SAC[4], {'lights': G_PINK} if (c.i + c.j) % 4 == 0 else em
        if c.bottom:
            return PK_SAC[1], em
        if c.i % 3 == 0:
            return PK_SAC[4], em                                         # pale meridian stripes
        return (PK_SAC[3] if c.j < 3 else PK_SAC[2]), ({'lights': G_PINK} if c.j == 3 and c.i % 3 == 1 else em)
    if m == 'crest':
        u, v, w = lp(c)
        if v > 2 - abs(w - 2) * 0.6:
            return CLEAR, em
        return (PK_CROWN[3] if hl(w) % 2 else PK_CROWN[2]), em
    if m == 'feeler':
        u, v, w = lp(c)
        return (PK_SAC[2] if hl(v) % 2 else PK_CROWN[3]), ({'lights': G_GOLD} if v < 0.8 else em)
    raise ValueError(m)


def anim_puffkin(phase, amount, t):
    out = {'crest': (0, 0.2 * math.sin(t * 0.1), 0)}
    for k in range(4):
        out[f'feeler_{k}'] = (0.35 * math.sin(phase + k * 1.3), 0, 0.2 * math.cos(phase * 0.7 + k))
    return out


# ============================================================================================== PLUMEHORN

def quad_legs(s, body, tag_pos, size, mat, shin=None):
    """Four legs at (x, z) per tag, hips at the body's underside; optional shin frames."""
    for tag, (lx, lz) in tag_pos.items():
        leg = s.frame(body, f'leg_{tag}', pivot=(lx, 0, lz))
        w, h = size
        s.box(leg, 'thigh', (-w / 2, -h, -w / 2), (w, h, w), mat, leg=1)
        if shin:
            sh = s.frame(leg, f'shin_{tag}', pivot=(0, -h, 0))
            sw, shh = shin
            s.box(sh, 'shin', (-sw / 2, -shh, -sw / 2), (sw, shh, sw), mat, leg=2)


def build_plumehorn():
    """Plumehorn: a nimble goat-sized grazer of Zephyria's high meadows. Cream wool with a lavender saddle, a narrow
    face with a pale blaze, gold horns ringed in three steps that sweep back and end in pink feather tufts, slim legs
    with dark hooves, a short plumed tail."""
    s = Creature('plumehorn', 'Plumehorn', center=12.0, bbox=(0.9, 1.2))
    body = s.top('body', pivot=(0, 12, 0))
    s.box(body, 'torso', (-3.5, -3, -6), (7, 7, 12), 'wool', part='torso')
    s.box(body, 'saddle', (-3, 4, -4), (6, 1, 8), 'saddle')
    neck = s.frame(body, 'neck', pivot=(0, 2, -6), rot=(30, 0, 0))
    s.box(neck, 'neck_wool', (-2, -2, -5), (4, 4, 5), 'wool', part='neck')
    head = s.frame(neck, 'head', pivot=(0, 0, -5), rot=(-40, 0, 0))
    s.box(head, 'skull', (-2.5, -2, -5), (5, 4, 5), 'face')
    for side, tag in ((1, 'left'), (-1, 'right')):
        horn = s.frame(head, f'horn_{tag}', pivot=(side * 1.5, 2, -2), rot=(-35, side * 15, 0))
        s.box(horn, 'horn', (-0.5, 0, 0), (1, 1, 2), 'horn', step=0)
        s.box(horn, 'horn', (-0.5, 0.5, 2), (1, 1, 2), 'horn', step=1)
        s.box(horn, 'horn', (-0.5, 1, 4), (1, 1, 2), 'horn', step=2)
        s.box(horn, 'plume', (0, 1, 6), (0, 3, 3), 'plume')
        ear = s.frame(head, f'ear_{tag}', pivot=(side * 2, 1, -1), rot=(0, 0, -side * 40))
        s.box(ear, 'ear', (0 if side > 0 else -2, -0.5, 0), (2, 1, 1), 'wool', part='ear')
    tail = s.frame(body, 'tail', pivot=(0, 3, 6), rot=(-30, 0, 0))
    s.box(tail, 'tuft', (-1, -1, 0), (2, 2, 3), 'plume_tuft')
    quad_legs(s, body, {'fl': (2, -4), 'fr': (-2, -4), 'hl': (2, 4), 'hr': (-2, 4)}, (2, 9), 'leg')
    s.paint = paint_plumehorn
    s.preview_scale = 10
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_plumehorn(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'wool':
        if c.top:
            return PH_WOOL[3] if (c.i + 2 * c.j) % 4 else PH_WOOL[4], em
        if c.bottom:
            return PH_WOOL[1], em
        return (PH_WOOL[3] if (c.i + c.j) % 3 else PH_WOOL[2]), em        # curly wool rows
    if m == 'saddle':
        return (PH_BACK[3] if c.top and abs(x) < 1 else PH_BACK[2]), em
    if m == 'face':
        if c.facing(2, -1):
            if c.j == 3 and c.i in (1, 2):
                return PH_WOOL[1], em                                      # muzzle
            return (PH_WOOL[4] if c.i in (1, 2) else PH_WOOL[3]), em       # pale blaze
        if side_face(c) and c.j == 1 and c.i == 1:
            return EYE, {'lights': G_LILAC}
        return body_shade(c, PH_WOOL), em
    if m == 'horn':
        st = c.tags['step']
        return (PH_HORN[4 - st] if c.top else PH_HORN[3 - st] if c.j == 0 else PH_HORN[2 - min(st, 1)]), em
    if m == 'plume':
        u, v, w = lp(c)
        if abs(v - 1.5) > 1.5 - w * 0.3:
            return CLEAR, em
        return (gc.MB_PLATE[4] if hl(w) % 2 else hexc('f696b8')), em
    if m == 'plume_tuft':
        return (hexc('f696b8') if (c.i + c.j) % 2 else PH_WOOL[4]), em
    if m == 'leg':
        if c.tags['leg'] == 1 and c.j >= c.fh - 2:
            return hexc('2a2228'), em                                      # hooves
        return (PH_WOOL[2] if c.top else PH_WOOL[3] if c.i % 2 else PH_WOOL[2]), em
    raise ValueError(m)


def anim_plumehorn(phase, amount, t, graze=0.0):
    a = amount
    out = {'neck': (0.8 * graze + 0.04 * math.sin(t * 0.05), 0, 0), 'head': (0.3 * graze, 0, 0),
           'tail': (0, 0.3 * math.sin(t * 0.2), 0),
           'ear_left': (0, 0, 0.15 * math.sin(t * 0.13)), 'ear_right': (0, 0, -0.15 * math.sin(t * 0.13 + 0.7))}
    for tag, off in (('fl', 0), ('hr', 0), ('fr', math.pi), ('hl', math.pi)):
        out[f'leg_{tag}'] = (0.6 * a * math.sin(phase + off), 0, 0)
    return out


# ============================================================================================== SHIMMERHORN

def build_shimmerhorn():
    """Shimmerhorn: a tall, gentle herd grazer of Aurora's meadows, taller than a person. Dusky blue hide dappled with
    pale spots, a pale belly and throat, a long neck, a long face with soft dark eyes, and antlers that branch into
    flat fronds glowing cyan along their veins - the herd's signal at night. Long legs with pale socks."""
    s = Creature('shimmerhorn', 'Shimmerhorn', center=20.0, bbox=(1.2, 1.9))
    body = s.top('body', pivot=(0, 20, 0))
    s.box(body, 'torso', (-4, -4, -9), (8, 8, 18), 'hide', part='torso')
    neck = s.frame(body, 'neck', pivot=(0, 2, -8), rot=(40, 0, 0))
    s.box(neck, 'neck_hide', (-2, -2, -9), (4, 4, 9), 'hide', part='neck')
    head = s.frame(neck, 'head', pivot=(0, 0, -9), rot=(-55, 0, 0))
    s.box(head, 'skull', (-2.5, -2, -4), (5, 4, 4), 'hide', part='skull')
    s.box(head, 'muzzle', (-1.5, -2, -8), (3, 3, 4), 'muzzle')
    for side, tag in ((1, 'left'), (-1, 'right')):
        ant = s.frame(head, f'antler_{tag}', pivot=(side * 1.5, 2, -2), rot=(-20, side * 20, -side * 25))
        s.box(ant, 'beam', (-0.5, 0, -0.5), (1, 5, 1), 'beam')
        s.box(ant, 'frond', (0, 3, -3), (0, 6, 6), 'frond', side=side)
    tail = s.frame(body, 'tail', pivot=(0, 3, 9), rot=(35, 0, 0))
    s.box(tail, 'tail_hide', (-1, -1, 0), (2, 2, 4), 'hide', part='tail')
    quad_legs(s, body, {'fl': (2.4, -6.5), 'fr': (-2.4, -6.5), 'hl': (2.4, 6.5), 'hr': (-2.4, 6.5)}, (3, 9), 'leg', shin=(2, 7))
    s.paint = paint_shimmerhorn
    s.preview_scale = 7
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_shimmerhorn(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        if c.bottom or (side_face(c) and c.j >= c.fh - 2 and c.tags['part'] == 'torso'):
            return SH_BELLY[2], em
        if c.tags['part'] == 'skull' and side_face(c) and c.j == 1 and c.i == 1:
            return EYE, {'lights': G_CYAN_DIM}
        if (hl(x) * 5 + hl(z) * 3 + hl(y) * 7) % 13 == 0:
            return SH_BELLY[4], em                                       # pale dapples
        return body_shade(c, SH_HIDE), em
    if m == 'muzzle':
        if c.facing(2, -1):
            return (SH_HIDE[0] if c.j == 1 and c.i in (0, 2) else SH_BELLY[2]), em
        return body_shade(c, SH_HIDE, 2, 2, 1), em
    if m == 'beam':
        return SH_ANT[1] if c.j > 2 else SH_HIDE[3], ({'lights': G_CYAN_DIM} if c.j <= 2 else em)
    if m == 'frond':
        u, v, w = lp(c)
        cx, cy = 3.0, 3.0
        r = math.hypot(w - cx, v - cy)
        if r > 3.1 or (v < 1 and abs(w - 3) > 1):
            return CLEAR, em
        if abs(w - cx) < 0.5 or abs(v - cy - (w - cx) * 0.6) < 0.45:
            return SH_ANT[4], {'lights': G_CYAN}                         # glowing veins
        return SH_ANT[2], {'lights': G_CYAN_DIM}
    if m == 'leg':
        if c.tags['leg'] == 2 and c.j >= c.fh - 3:
            return SH_BELLY[3] if c.j < c.fh - 1 else hexc('1a1c22'), em  # pale socks and dark hooves
        return SH_HIDE[2] if c.i % 2 else SH_HIDE[1], em
    raise ValueError(m)


def anim_shimmerhorn(phase, amount, t, graze=0.0):
    a = amount
    out = {'neck': (0.9 * graze + 0.04 * math.sin(t * 0.04), 0, 0), 'head': (0.35 * graze, 0, 0),
           'tail': (0, 0.2 * math.sin(t * 0.08), 0),
           'antler_left': (0, 0, 0.04 * math.sin(t * 0.03)), 'antler_right': (0, 0, -0.04 * math.sin(t * 0.03))}
    for tag, off in (('fl', 0), ('hr', 0), ('fr', math.pi), ('hl', math.pi)):
        out[f'leg_{tag}'] = (0.5 * a * math.sin(phase + off), 0, 0)
        out[f'shin_{tag}'] = (0.4 * a * max(0.0, -math.cos(phase + off)), 0, 0)
    return out


# ============================================================================================== GLIMMERKIT

def build_glimmerkit():
    """Glimmerkit: a small, bright-eyed forest creature of Aurora. Violet-grey fur with a cream chest, huge round ears
    lined in pale pink, enormous reflective gold eyes, a fluffy tail curling up with a glowing cyan tip."""
    s = Creature('glimmerkit', 'Glimmerkit', center=4.0, bbox=(0.45, 0.45))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'torso', (-2, -2, -3), (4, 4, 6), 'fur', part='torso')
    head = s.frame(body, 'head', pivot=(0, 1.5, -3))
    s.box(head, 'skull', (-2.5, -1.5, -4), (5, 4, 4), 'fur', part='head')
    s.box(head, 'snout', (-1, -1.5, -5), (2, 2, 1), 'cream')
    for side, tag in ((1, 'left'), (-1, 'right')):
        ear = s.frame(head, f'ear_{tag}', pivot=(side * 1.8, 2.5, -2), rot=(0, 0, -side * 20))
        s.box(ear, 'ear', (-1.5, 0, 0), (3, 4, 0), 'ear')
    tail = s.frame(body, 'tail', pivot=(0, 1, 3), rot=(-50, 0, 0))
    s.box(tail, 'tail_fur', (-1, -1, 0), (2, 2, 4), 'fur', part='tail')
    tip = s.frame(tail, 'tail_tip', pivot=(0, 0, 4), rot=(-30, 0, 0))
    s.box(tip, 'tail_glow', (-1, -1, 0), (2, 2, 2), 'tailtip')
    quad_legs(s, body, {'fl': (1.2, -2), 'fr': (-1.2, -2), 'hl': (1.2, 2), 'hr': (-1.2, 2)}, (1, 4), 'leg')
    s.paint = paint_glimmerkit
    s.preview_scale = 20
    s.pose_view = (1.0, 0.5, 0.7)
    return s


def paint_glimmerkit(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'fur':
        if c.tags['part'] == 'head' and c.facing(2, -1):
            if c.j in (1, 2) and c.i in (0, 1, 3, 4):
                if c.j == 1 and c.i in (0, 3):
                    return hexc('fff2b0'), {'lights': G_GOLD}             # eye shine
                return hexc('d8a020'), {'lights': G_GOLD}                 # big gold eyes
            return GK_CREAM[3] if c.j == 3 else GK_FUR[3], em
        if c.bottom or (c.tags['part'] == 'torso' and c.facing(2, -1)):
            return GK_CREAM[3], em
        return body_shade(c, GK_FUR), em
    if m == 'cream':
        return (GK_FUR[0] if c.facing(2, -1) and c.j == 0 else GK_CREAM[3]), em
    if m == 'ear':
        u, v, w = lp(c)
        if abs(u - 1.5) > 1.6 - v * 0.3:
            return CLEAR, em
        return (hexc('f2b6c8') if abs(u - 1.5) < 0.9 - v * 0.2 and v < 3 else GK_FUR[2]), em
    if m == 'tailtip':
        return hexc('c8fcff'), {'lights': G_CYAN}
    if m == 'leg':
        return GK_FUR[2] if c.j < c.fh - 1 else GK_FUR[0], em
    raise ValueError(m)


def anim_glimmerkit(phase, amount, t):
    a = amount
    out = {'tail': (0.1 * math.sin(t * 0.15), 0.35 * math.sin(t * 0.12), 0), 'tail_tip': (0, 0.3 * math.sin(t * 0.12 - 0.6), 0),
           'head': (0.06 * math.sin(t * 0.07), 0.15 * math.sin(t * 0.03), 0),
           'ear_left': (0, 0, 0.2 * max(0.0, math.sin(t * 0.21))), 'ear_right': (0, 0, -0.2 * max(0.0, math.sin(t * 0.17 + 1)))}
    for tag, off in (('fl', 0), ('hr', 0), ('fr', math.pi), ('hl', math.pi)):
        out[f'leg_{tag}'] = (0.8 * a * math.sin(phase + off), 0, 0)
    return out


# ============================================================================================== NIGHTWISP

def build_nightwisp():
    """Nightwisp: a night glider of Aurora. A slim indigo body, two broad veil wings of translucent violet whose ribs
    glow lilac, a small head with glowing cyan eyes, and a long ribbon tail ending in a lit vane. Hangs folded in the
    canopy by day."""
    s = Creature('nightwisp', 'Nightwisp', center=3.0, bbox=(0.7, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'torso', (-1, -1, -3), (2, 2, 6), 'body')
    s.box(body, 'head', (-1.5, -1, -5), (3, 2, 2), 'head')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 1, 0.5, -1))
        s.box(w, 'veil', (0 if side > 0 else -6, 0, -2), (6, 0, 7), 'veil', side=side, tip=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 6, 0, 0))
        s.box(t, 'veil_tip', (0 if side > 0 else -4, 0, -2), (4, 0, 6), 'veil', side=side, tip=1)
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 3))
    s.box(t1, 'ribbon', (-1, 0, 0), (2, 0, 5), 'ribbon')
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 5))
    s.box(t2, 'vane', (-1.5, 0, 0), (3, 0, 3), 'vane')
    s.paint = paint_nightwisp
    s.preview_scale = 14
    s.pose_view = (0.4, 1.0, 0.5)
    return s


def paint_nightwisp(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'body':
        return body_shade(c, NW_BODY), em
    if m == 'head':
        if c.facing(2, -1) and c.j == 0:
            return hexc('aef6ff'), {'lights': G_CYAN}
        return body_shade(c, NW_BODY), em
    if m == 'veil':
        u, v, w = lp(c)
        side, tip = c.tags['side'], c.tags['tip']
        L = c.cube.size[0]
        out = (u if side > 0 else L - u) + (6 if tip else 0)
        trail = 7 - 0.35 * out if not tip else 6.0 - (out - 6) * 0.9
        lead = 0 if out < 6 else (out - 6) * 0.5
        if w < lead or w > trail:
            return CLEAR, em
        if abs((w - 1.0) - out * 0.55) < 0.5 or abs((w - 3.5) - out * 0.2) < 0.5:
            return NW_WING[4], {'lights': G_LILAC}                        # two glowing ribs fanning out
        if w > trail - 0.8:
            return NW_WING[3], {'lights': G_LILAC} if hl(out) % 2 else {}  # lit hem
        return (NW_WING[2] if c.top else NW_WING[3]), em
    if m == 'ribbon':
        u, v, w = lp(c)
        if abs(u - 1) > 0.9 - w * 0.08:
            return CLEAR, em
        return NW_WING[2], em
    if m == 'vane':
        u, v, w = lp(c)
        if abs(u - 1.5) > 1.5 - abs(w - 1.5) * 0.8:
            return CLEAR, em
        return NW_WING[4], {'lights': G_LILAC}
    raise ValueError(m)


def anim_nightwisp(phase, amount, t, rest=0.0):
    flex = 0.15 * math.sin(phase)
    tip = 0.25 * math.sin(phase - 0.6)
    return {'wing_left': (0, 0, flex - 1.3 * rest), 'wing_right': (0, 0, -flex + 1.3 * rest),
            'wing_left_tip': (0, 0, tip - 1.0 * rest), 'wing_right_tip': (0, 0, -tip + 1.0 * rest),
            'tail_1': (0.1 * math.sin(t * 0.09), 0.2 * math.sin(t * 0.07), 0), 'tail_2': (0, 0.3 * math.sin(t * 0.07 - 0.8), 0)}


# ============================================================================================== THORNMAW

def build_thornmaw():
    """Thornmaw: Aurora's one predator, a low, long stalker the size of a big dog. Dark moss-green hide with black
    bands, a wide flat head with a heavy jaw, ember eyes, and a crest of bone-white quills along its back whose tips
    glow orange when it warns. Four splayed legs, a thick tapering tail."""
    s = Creature('thornmaw', 'Thornmaw', center=7.0, bbox=(1.1, 1.0))
    body = s.top('body', pivot=(0, 7, 0))
    s.box(body, 'torso', (-4, -3, -8), (8, 6, 16), 'hide', part='torso')
    head = s.frame(body, 'head', pivot=(0, 0, -8))
    s.box(head, 'skull', (-3.5, -1, -6), (7, 4, 6), 'hide', part='skull')
    jaw = s.frame(head, 'jaw', pivot=(0, -1, -1))
    s.box(jaw, 'jaw_bone', (-3, -2, -5), (6, 2, 5), 'jaw')
    quills = s.frame(body, 'quills', pivot=(0, 3, 0))
    for k, (qz, qh) in enumerate(((-6, 4), (-3, 6), (0, 7), (3, 6), (6, 4))):
        for qx in (-2, 2):
            s.box(quills, 'quill', (qx - 0.5, 0, qz - 0.5), (1, qh, 1), 'quill', h=qh)
    tail = s.frame(body, 'tail', pivot=(0, 1, 8), rot=(10, 0, 0))
    s.box(tail, 'tail_hide', (-2, -2, 0), (4, 4, 6), 'hide', part='tail')
    tip = s.frame(tail, 'tail_tip', pivot=(0, 0, 6))
    s.box(tip, 'tail_end', (-1, -1, 0), (2, 2, 6), 'hide', part='tailtip')
    quad_legs(s, body, {'fl': (3.5, -5), 'fr': (-3.5, -5), 'hl': (3.5, 5), 'hr': (-3.5, 5)}, (3, 4), 'leg')
    s.paint = paint_thornmaw
    s.preview_scale = 8
    s.pose_view = (1.0, 0.45, 0.7)
    return s


def paint_thornmaw(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if part == 'skull' and side_face(c) and c.j == 1 and c.i == 1:
            return hexc('ff9a2a'), {'lights': G_ORANGE}                    # ember eyes
        if c.bottom:
            return TM_HIDE[1], em
        if hl(z) % 4 == 0 and not c.bottom:
            return TM_STRIPE[2], em                                       # dark bands
        return body_shade(c, TM_HIDE), em
    if m == 'jaw':
        if c.top and c.i % 2 == 0 and (c.j == 0):
            return TM_QUILL[4], em                                         # teeth along the jaw
        if c.facing(2, -1) and c.j == 0 and c.i % 2 == 0:
            return TM_QUILL[4], em
        return body_shade(c, TM_HIDE, 2, 1, 0), em
    if m == 'quill':
        u, v, w = lp(c)
        if v > c.tags['h'] - 1.2:
            return TM_WARN[3], {'lights': G_ORANGE}
        return (TM_QUILL[3] if hl(v) % 2 else TM_QUILL[2]), em
    if m == 'leg':
        if c.j >= c.fh - 1:
            return TM_QUILL[1], em                                         # claws
        return TM_HIDE[2] if c.i % 2 else TM_HIDE[1], em
    raise ValueError(m)


def anim_thornmaw(phase, amount, t, display=0.0):
    a = amount
    out = {'jaw': (0.6 * display * (0.6 + 0.4 * math.sin(t * 0.5)), 0, 0), 'quills': (0, 0, 0),
           'head': (-0.15 * display, 0.1 * a * math.sin(phase), 0),
           'tail': (0, 0.25 * math.sin(t * 0.06) + 0.15 * display * math.sin(t * 0.8), 0),
           'tail_tip': (0, 0.3 * math.sin(t * 0.06 - 0.7), 0)}
    for tag, off in (('fl', 0), ('hr', 0), ('fr', math.pi), ('hl', math.pi)):
        out[f'leg_{tag}'] = (0.55 * a * math.sin(phase + off), 0, 0)
    return out


# ============================================================================================== PEARLBACK

def build_pearlback():
    """Pearlback: a gentle shell-backed grazer of Pelagia's lagoons. A high domed shell of pearly pink-white plates
    with iridescent seams, a teal skin with pale scales, a blunt beaked head with dark eyes, long front flippers and
    short rear ones."""
    s = Creature('pearlback', 'Pearlback', center=4.0, bbox=(1.0, 0.5))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'plastron', (-5, -3, -6), (10, 2, 12), 'skin', part='plastron')
    s.box(body, 'shell', (-5.5, -1, -6.5), (11, 3, 13), 'shell', tier=0)
    s.box(body, 'shell_top', (-4, 2, -5), (8, 2, 10), 'shell', tier=1)
    s.box(body, 'shell_crown', (-2, 4, -3), (4, 1, 6), 'shell', tier=2)
    head = s.frame(body, 'head', pivot=(0, -1, -6.5))
    s.box(head, 'skull', (-2, -1.5, -4), (4, 3, 4), 'skin', part='head')
    for tag, (fx, fz, L, rot) in {'fl': (5, -4, 7, 20), 'fr': (-5, -4, 7, -20), 'hl': (5, 4, 4, -25), 'hr': (-5, 4, 4, 25)}.items():
        side = 1 if fx > 0 else -1
        f = s.frame(body, f'flipper_{tag}', pivot=(fx, -2, fz), rot=(0, rot, 0))
        s.box(f, 'flipper', (0 if side > 0 else -L, -0.5, -1.5), (L, 1, 3), 'skin', part='flipper')
    s.paint = paint_pearlback
    s.preview_scale = 12
    s.pose_view = (1.0, 0.6, 0.8)
    return s


def paint_pearlback(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'shell':
        if c.top:
            if (c.i % 4 == 0) or (c.j % 4 == 0):
                return hexc('a8e6f0'), em                                  # iridescent seams
            return PB_SHELL[4] if (c.i + c.j) % 3 == 0 else PB_SHELL[3], em
        if c.bottom:
            return PB_SHELL[1], em
        return (PB_SHELL[3] if c.j == 0 else PB_SHELL[2] if c.i % 3 else hexc('b8d8ec')), em
    if m == 'skin':
        if c.tags['part'] == 'head' and side_face(c) and c.j == 1 and c.i == 1:
            return EYE, em
        if c.tags['part'] == 'head' and c.facing(2, -1) and c.j == 2:
            return PB_SKIN[0], em                                          # beak line
        if (c.i + c.j) % 3 == 0:
            return PB_SKIN[3], em                                          # pale scales
        return body_shade(c, PB_SKIN), em
    raise ValueError(m)


def anim_pearlback(phase, amount, t):
    a = 0.4 + 0.4 * amount
    out = {'head': (0.08 * math.sin(t * 0.05), 0.12 * math.sin(t * 0.03), 0)}
    stroke = a * math.sin(phase)
    out['flipper_fl'] = (0, 0.3 * stroke, 0.5 * stroke)
    out['flipper_fr'] = (0, -0.3 * stroke, -0.5 * stroke)
    out['flipper_hl'] = (0, 0.25 * math.sin(phase - 1.2), 0)
    out['flipper_hr'] = (0, -0.25 * math.sin(phase - 1.2), 0)
    return out


# ============================================================================================== SUNSKIPPER

def build_sunskipper():
    """Sunskipper: a small shoaling surface fish of Pelagia's reefs. A cobalt back over mirror-gold flanks, a dark eye
    ringed gold, and long wing-like pectoral fins of translucent gold with dark rays; a forked tail."""
    s = Creature('sunskipper', 'Sunskipper', center=3.0, bbox=(0.4, 0.3))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'torso', (-1, -1.5, -3), (2, 3, 6), 'scales', part='torso')
    s.box(body, 'head', (-1, -1.5, -5), (2, 3, 2), 'scales', part='head')
    for side, tag in ((1, 'left'), (-1, 'right')):
        f = s.frame(body, f'wing_{tag}', pivot=(side * 1, 0, -2), rot=(0, 0, -side * 10))
        s.box(f, 'wingfin', (0 if side > 0 else -6, 0, 0), (6, 0, 4), 'wingfin', side=side)
    tail = s.frame(body, 'tail', pivot=(0, 0, 3))
    s.box(tail, 'peduncle', (-0.5, -1, 0), (1, 2, 2), 'scales', part='tail')
    fin = s.frame(tail, 'tail_fin', pivot=(0, 0, 2))
    s.box(fin, 'caudal', (0, -3, 0), (0, 6, 3), 'caudal')
    s.paint = paint_sunskipper
    s.preview_scale = 20
    s.pose_view = (1.0, 0.5, 0.3)
    return s


def paint_sunskipper(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'scales':
        if c.top:
            return SK_BACK[2], em
        if c.bottom:
            return SK_SIDE[4], em
        if c.tags['part'] == 'head' and side_face(c) and c.j == 0 and c.i == 0:
            return EYE, {'lights': G_GOLD}
        if c.j == 0:
            return SK_BACK[3], em
        return (SK_SIDE[3] if (c.i + c.j) % 2 else SK_SIDE[4]), ({'lights': G_WARM} if c.j == 1 and c.i % 3 == 0 else em)
    u, v, w = lp(c)
    if m == 'wingfin':
        out = u if c.tags['side'] > 0 else 6 - u
        if w > 4 - out * 0.35 or w < out * 0.15:
            return CLEAR, em
        return (SK_FIN[1] if hl(out) % 2 == 0 else SK_FIN[3]), em
    if m == 'caudal':
        d = abs(v - 3)
        if d > 0.8 + w * 0.8 or (w > 1 and d < 0.4 + w * 0.15):
            return CLEAR, em
        return SK_FIN[3] if w > 1.5 else SK_BACK[2], em
    raise ValueError(m)


def anim_sunskipper(phase, amount, t):
    a = 0.35 + 0.35 * amount
    return {'body': (0, -0.08 * a * math.sin(phase), 0), 'tail': (0, a * math.sin(phase - 0.9), 0),
            'tail_fin': (0, 0.6 * a * math.sin(phase - 1.8), 0),
            'wing_left': (0, 0, 0.25 * math.sin(t * 0.3)), 'wing_right': (0, 0, -0.25 * math.sin(t * 0.3))}


# ============================================================================================== SHORE STRIDER

def build_shore_strider():
    """Shore Strider: a stilt-legged wader of Pelagia's beaches. A white body with teal wing coverts, an S-curved
    neck, a small head with a long orange probing bill, a crest of three teal plumes, and long orange legs."""
    s = Creature('shore_strider', 'Shore Strider', center=13.0, bbox=(0.6, 1.3))
    body = s.top('body', pivot=(0, 13, 0))
    s.box(body, 'torso', (-2.5, -2, -4), (5, 4, 8), 'feather', part='torso')
    s.box(body, 'wing_l', (2.5, -1, -3), (1, 3, 7), 'coverts')
    s.box(body, 'wing_r', (-3.5, -1, -3), (1, 3, 7), 'coverts')
    neck = s.frame(body, 'neck', pivot=(0, 1, -4), rot=(-20, 0, 0))
    s.box(neck, 'neck_feather', (-1, 0, -1), (2, 7, 2), 'feather', part='neck')
    head = s.frame(neck, 'head', pivot=(0, 7, -1), rot=(20, 0, 0))
    s.box(head, 'skull', (-1.5, -1, -3), (3, 3, 3), 'feather', part='head')
    s.box(head, 'bill', (-0.5, -0.5, -9), (1, 1, 6), 'bill')
    s.box(head, 'crest', (0, 1.5, -1), (0, 3, 3), 'crest')
    tail = s.frame(body, 'tail', pivot=(0, 1, 4), rot=(-20, 0, 0))
    s.box(tail, 'plumes', (-1.5, 0, 0), (3, 0, 4), 'tailplume')
    for side, tag in ((1, 'left'), (-1, 'right')):
        leg = s.frame(body, f'leg_{tag}', pivot=(side * 1.2, -2, 0.5))
        s.box(leg, 'thigh', (-0.5, -5, -0.5), (1, 5, 1), 'legs')
        shin = s.frame(leg, f'shin_{tag}', pivot=(0, -5, 0))
        s.box(shin, 'shin', (-0.5, -6, -0.5), (1, 6, 1), 'legs')
        s.box(shin, 'foot', (-1, -6, -2), (2, 0, 3), 'foot')
    s.paint = paint_shore_strider
    s.preview_scale = 9
    s.pose_view = (1.0, 0.45, 0.6)
    return s


def paint_shore_strider(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'feather':
        if c.tags['part'] == 'head' and side_face(c) and c.j == 0 and c.i == 1:
            return EYE, {'lights': G_WARM}
        if c.bottom:
            return ST_WHITE[2], em
        return body_shade(c, ST_WHITE, 4, 3, 2), em
    if m == 'coverts':
        return (ST_TEAL[3] if c.j == 0 else ST_TEAL[2] if (c.i + c.j) % 2 else ST_TEAL[1]), em
    if m == 'bill':
        return (ST_ORANGE[3] if c.top else ST_ORANGE[2]), em
    if m == 'crest':
        u, v, w = lp(c)
        if (w + v * 0.6) % 1.5 > 0.9:
            return CLEAR, em
        return ST_TEAL[3], {'lights': (90, 230, 210, 255)} if v > 2.2 else em
    if m == 'tailplume':
        u, v, w = lp(c)
        if abs(u - 1.5) > 1.5 - w * 0.1:
            return CLEAR, em
        return ST_TEAL[2] if hl(u) % 2 else ST_WHITE[3], em
    if m == 'legs':
        return ST_ORANGE[2] if c.i % 2 else ST_ORANGE[1], em
    if m == 'foot':
        u, v, w = lp(c)
        if abs(u - 1) > 0.4 + w * 0.3:
            return CLEAR, em
        return ST_ORANGE[1], em
    raise ValueError(m)


def anim_shore_strider(phase, amount, t, graze=0.0):
    a = amount
    bob = 0.15 * a * math.sin(phase * 2)
    return {'neck': (0.9 * graze + bob, 0, 0), 'head': (0.4 * graze, 0, 0), 'tail': (0, 0.12 * math.sin(t * 0.1), 0),
            'leg_left': (0.5 * a * math.sin(phase), 0, 0), 'leg_right': (-0.5 * a * math.sin(phase), 0, 0),
            'shin_left': (0.6 * a * max(0.0, math.sin(phase + 1.2)), 0, 0),
            'shin_right': (0.6 * a * max(0.0, -math.sin(phase + 1.2)), 0, 0)}


# ============================================================================================== output

ANIMS = {'windray': anim_windray, 'puffkin': anim_puffkin, 'plumehorn': anim_plumehorn, 'shimmerhorn': anim_shimmerhorn,
         'glimmerkit': anim_glimmerkit, 'nightwisp': anim_nightwisp, 'thornmaw': anim_thornmaw, 'pearlback': anim_pearlback,
         'sunskipper': anim_sunskipper, 'shore_strider': anim_shore_strider}
STATE_POSE = {'plumehorn': ('graze', 'graze'), 'shimmerhorn': ('graze', 'graze'), 'nightwisp': ('rest', 'roosting'),
              'thornmaw': ('display', 'warning'), 'shore_strider': ('graze', 'probing')}

BUILDERS = [build_windray, build_puffkin, build_plumehorn, build_shimmerhorn, build_glimmerkit, build_nightwisp,
            build_thornmaw, build_pearlback, build_sunskipper, build_shore_strider]


def write_java(creatures):
    body = '\n\n'.join(java_for(c, gc.camel(c.key)) for c in creatures)
    centers = '\n'.join(f'    public static final float {c.key.upper()}_CENTER = {c.center / 16.0!r}F;' for c in creatures)
    src = f'''package com.starhaven.client.creature;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Geometry of the Elysian wildlife (Stage 6E): one {{@link LayerDefinition}} per species.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_creatures_elysian.py}} — do not edit by hand.</b> Same conventions as
 * {{@link CreatureGeometry}}; the animation formulas live in {{@link ElysianCreatureAnimations}}.
 */
public final class ElysianCreatureGeometry {{

{centers}

    private ElysianCreatureGeometry() {{}}

{body}
}}
'''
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
    return gvm.sheet(merged, os.path.join(DOC_DIR, 'contact_sheet_creatures_elysian.png'))


def main(only=None):
    gc.ANIMS.update(ANIMS)
    gc.STATE_POSE.update(STATE_POSE)
    os.makedirs(TEX_DIR, exist_ok=True)
    built, creatures = [], []
    for b in BUILDERS:
        v = b()
        creatures.append(v)
        if only and v.key not in only:
            continue
        tex, emiss = generate(v)
        tex.save(os.path.join(TEX_DIR, f'{v.key}.png'))
        emiss['lights'].save(os.path.join(TEX_DIR, f'{v.key}_glow.png'))
        out = gc.preview(v, tex, emiss)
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
