"""Stage 6F: the Obsidian system's wildlife for tools/art/generate_creatures.py (box models, painted atlases, glow
layers, previews). Imported at the end of generate_creatures.py, which calls extend(module) to append these six
species to its BUILDERS / ANIMS / STATE_POSE; the generated CreatureGeometry.java then holds them too.

ANIMATED PARTS (model space; mirrored by client/obsidian/ObsidianAnimations.java)
  ore_grazer    body (zRot sway) > head (xRot, grazing) ; body > leg_l0..2 / leg_r0..2 (tripod gait) ; body > tail
  ferrowing     body > wing_left/right > wing_*_tip (flap; folded up when perched) ; body > tail
  storm_skimmer body > wing_left/right > wing_*_tip (glide flex) ; body > tail > tail_fin
  coil_snail    body > head > eye_left/eye_right (sway; pulled in when hiding) ; body > shell (rocks)
  slag_beetle   body > head ; body > leg_l0..2 / leg_r0..2 (diagonal gait)
  ember_ray     body > wing_left/right > wing_*_tip (slow beat) ; body > tail_1 > tail_2
"""
import math

from generate_ship_textures import hl  # noqa: E402
from pixelkit import hexc, CLEAR  # noqa: E402

# filled in by extend(): helpers of generate_creatures
Creature = side_face = lp = None


def ramp(*hs):
    return [hexc(h) for h in hs]


# (outline, dark, mid, light, highlight)
OG_HIDE = ramp('1e1410', '3a2820', '5a3e2e', '7c5640', 'a27a5c')      # ore grazer: rust-brown hide
OG_PLATE = ramp('101216', '24282e', '3a4048', '566068', '8a949c')     # ore grazer: dark iron plates
OG_RUST = ramp('3a1406', '6e2a0e', 'a24a1c', 'cc7034', 'eea464')      # ore grazer: rusted plate rims
OG_ORE = ramp('4a2a06', '8a5414', 'd08a2a', 'f2bc54', 'fff0b0')       # ore grazer: copper-gold nodules
FW_BODY = ramp('0c0e12', '1c2028', '30363e', '4a525c', '78828c')      # ferrowing: gunmetal body
FW_WING = ramp('101218', '22262e', '383e48', '5a626e', 'a6b0bc')      # ferrowing: iron-filing wings
SS_SKIN = ramp('101a26', '22344a', '36506c', '52708e', '86a4c0')      # storm skimmer: slate back
SS_WING = ramp('1a2a3c', '3a5876', '6a8eae', 'a4c4dc', 'e4f0fa')      # storm skimmer: pale storm membrane
CN_FOOT = ramp('2a3234', '4e5a5c', '788688', 'a2b0b0', 'd2dcdc')      # coil snail: grey-teal foot
CN_SHELL = ramp('3a1c0c', '7a3e18', 'b86a2c', 'd89a52', 'f2c886')     # coil snail: copper shell
CN_PATINA = ramp('0e3a30', '1c6a56', '2e9a7c', '5ac4a2', 'a8ecd4')    # coil snail: verdigris patina
SB_SHELL = ramp('06050a', '120e1a', '221a2e', '3a2e4a', '64547c')     # slag beetle: obsidian glass
SB_EMBER = ramp('4a0e00', '8c2604', 'd05010', 'f88c2c', 'ffcc74')     # slag beetle / ember ray: ember seams
ER_HIDE = ramp('0a0808', '181414', '2a2422', '3e3634', '5e5450')      # ember ray: charcoal hide
ER_BELLY = ramp('2e2624', '4e4442', '6e6460', '948a84', 'bcb2aa')     # ember ray: ash-grey underside

G_AMBER = (255, 150, 40, 255)
G_GOLD = (255, 200, 90, 255)
G_MAGNET = (150, 130, 255, 255)
G_MAGNET_DIM = (70, 60, 140, 255)
G_STORM = (120, 220, 255, 255)
G_STORM_DIM = (50, 100, 140, 255)
G_TEAL = (60, 240, 210, 255)
G_EMBER = (255, 120, 30, 255)
G_EMBER_DIM = (130, 50, 10, 255)
G_RED = (255, 60, 40, 255)


# ============================================================================================== ORE GRAZER
OG_LEG_Z = (-6, 0, 6)
OG_NODULES = ((-5, -7), (3, -6), (-2, -1), (4, 1), (-5, 4), (1, 6))


def build_ore_grazer():
    """Ore Grazer: a squat, slow herd animal of Ferrus, built like an armoured tortoise-ox. Three overlapping plates of
    dark iron with rusted rims armour its back, studded with copper-gold mineral nodules it grows from the metal it
    licks; a broad low head with a flat rasping muzzle for scraping metal lichen off the rock, small amber eyes under a
    heavy brow, six stubby pillar legs and a short armoured tail."""
    s = Creature('ore_grazer', 'Ore Grazer', center=8.0, bbox=(1.2, 1.0))
    body = s.top('body', pivot=(0, 9, 0))
    s.box(body, 'torso', (-7, -5, -9), (14, 9, 18), 'hide', part='torso')         # y 4..13, z -9..9
    for i, zz in enumerate((-9.5, -3.5, 2.5)):
        if i == 1:
            s.box(body, 'plate', (-8, 4, zz), (16, 3, 7), 'plate', idx=i)       # the middle plate rides over
        else:
            s.box(body, 'plate', (-7.5, 3.5, zz), (15, 3, 7), 'plate', idx=i)         # y 12.5..15
    for k, (nx, nz) in enumerate(OG_NODULES):
        s.box(body, 'nodule', (nx, 6.5, nz), (2, 1, 2), 'nodule')
    head = s.frame(body, 'head', pivot=(0, -1, -9))
    s.box(head, 'skull', (-4, -3, -5), (8, 6, 5), 'hide', part='skull')           # z -14..-9
    s.box(head, 'brow', (-4.5, 2, -5.5), (9, 2, 3), 'plate', idx=3)
    s.box(head, 'muzzle', (-3, -4, -8), (6, 3, 3), 'muzzle')                      # z -17..-14
    for i, zz in enumerate(OG_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 5.5, -4, zz))       # hip at y 5
            s.box(leg, 'leg', (-2, -5, -2), (4, 6, 4), 'leg')                      # y 0..6
    tail = s.frame(body, 'tail', pivot=(0, 0, 9), rot=(20, 0, 0))
    s.box(tail, 'tail_plate', (-2, -2, 0), (4, 3, 5), 'plate', idx=4)
    s.paint = paint_ore_grazer
    s.preview_scale = 9
    s.pose_view = (1.0, 0.5, 0.7)
    return s


def paint_ore_grazer(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if c.top:
            return OG_HIDE[2], em
        if c.bottom:
            return OG_HIDE[1], em
        u, v, w = lp(c)
        if part == 'skull' and side_face(c):
            if hl(w) == 1 and hl(v) == 3:
                return hexc('ffb040'), {'lights': G_AMBER}                       # small amber eye
            return (OG_HIDE[2] if v > 3 else OG_HIDE[3]), em
        if side_face(c) and hl(z) % 5 == 0 and v > 2:
            return OG_HIDE[1], em                                                # hide folds
        return (OG_HIDE[3] if v < 2 else OG_HIDE[2]), em
    if m == 'plate':
        if c.top:
            if c.i == 0 or c.i == c.fw - 1 or c.j == 0 or c.j == c.fh - 1:
                return OG_RUST[2], em                                            # rusted rim
            return (OG_PLATE[3] if (hl(x) + hl(z)) % 4 else OG_PLATE[4]), em     # iron with a dull sheen
        if c.bottom:
            return OG_PLATE[0], em
        return (OG_RUST[1] if c.j == c.fh - 1 else OG_PLATE[2]), em
    if m == 'nodule':
        if c.top:
            return OG_ORE[4], {'lights': G_GOLD}
        return OG_ORE[2], {'lights': G_AMBER} if c.j == 0 else em
    if m == 'muzzle':
        if c.facing(2, -1):
            if c.j >= c.fh - 1:
                return hexc('1a120e'), em                                        # rasping lip
            if c.j == 1 and c.i % 2 == 0:
                return OG_PLATE[1], em                                           # grinding ridges
            return OG_HIDE[3], em
        if c.bottom:
            return OG_HIDE[1], em
        return OG_HIDE[3], em
    if m == 'leg':
        u, v, w = lp(c)
        if c.bottom:
            return hexc('14100c'), em
        if v < 1:
            return OG_PLATE[1], em                                               # dark hoof band
        return (OG_HIDE[2] if c.j < 3 else OG_HIDE[1]), em
    raise ValueError(m)


# ============================================================================================== FERROWING

def build_ferrowing():
    """Ferrowing: a palm-sized flier that lives on Ferrus' magnetite formations. A gunmetal body with a crest of
    bristling iron filings, two small violet eyes, and broad dark wings whose edges are fringed with fine iron
    filaments that stand out along the field lines (lit violet where they catch static). It clings to the black
    formations and flits from one to the next."""
    s = Creature('ferrowing', 'Ferrowing', center=3.0, bbox=(0.55, 0.35))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'thorax', (-1.5, -1, -3), (3, 3, 6), 'body', part='thorax')    # z -3..3
    s.box(body, 'head', (-1.5, -1, -6), (3, 2, 3), 'body', part='head')
    s.box(body, 'crest', (0, 1, -5), (0, 2, 6), 'crest')                        # bristling filings
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 1.5, 0.5, -1))
        s.box(w, 'wing', (0 if side > 0 else -8, 0, -3), (8, 0, 7), 'wing', side=side, tip=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 8, 0, 0))
        s.box(t, 'wing_tip', (0 if side > 0 else -5, 0, -2.5), (5, 0, 5), 'wing', side=side, tip=1)
    tail = s.frame(body, 'tail', pivot=(0, 0, 3))
    s.box(tail, 'tail_fork', (-1.5, 0, 0), (3, 0, 5), 'tail')
    s.paint = paint_ferrowing
    s.preview_scale = 16
    s.pose_view = (0.4, 1.0, 0.5)
    return s


def paint_ferrowing(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'body':
        part = c.tags['part']
        if part == 'head' and side_face(c):
            u, v, w = lp(c)
            if hl(w) == 0 and hl(v) == 1:
                return hexc('b8a8ff'), {'lights': G_MAGNET}
        if c.top:
            return (FW_BODY[3] if hl(z) % 2 else FW_BODY[2]), em
        if c.bottom:
            return FW_BODY[1], em
        return (FW_BODY[2] if c.j < 1 else FW_BODY[1]), em
    if m == 'crest':
        u, v, w = lp(c)
        if v > 1.2 + 0.6 * math.sin(w * 2.1) or hl(w) % 2 == 1 and v > 0.8:
            return CLEAR, em
        return (FW_WING[4] if v > 1 else FW_WING[3]), em
    if m == 'wing':
        u, v, w = lp(c)
        side, tip = c.tags['side'], c.tags['tip']
        L = c.cube.size[0]
        out = (u if side > 0 else L - u) + (8 if tip else 0)                     # 0 at the body, 13 at the tip
        lead = 0.0 if out < 6 else (out - 6) * 0.35
        trail = (7.0 - out * 0.12) if not tip else (5.0 - (out - 8) * 0.55)
        if tip:
            lead = (out - 8) * 0.3
            trail = 4.8 - (out - 8) * 0.6
        if w < lead or w > trail or out > 12.8:
            return CLEAR, em
        if w > trail - 0.9:
            # the fringe of iron filaments: alternate bright filament / gap, lit at every third
            if hl(out) % 2 == 0:
                return FW_WING[4], ({'lights': G_MAGNET} if hl(out) % 3 == 0 else em)
            return CLEAR, em
        if w < lead + 0.9:
            return FW_WING[3], ({'lights': G_MAGNET_DIM} if hl(out) % 4 == 1 else em)   # leading edge
        if (hl(out) + hl(w)) % 5 == 0:
            return FW_WING[3] if c.top else FW_WING[2], em                       # field-line streaks
        return (FW_WING[1] if c.top else FW_WING[2]), em
    if m == 'tail':
        u, v, w = lp(c)
        if abs(u - 1.5) > 0.4 + w * 0.3 or (w > 3 and abs(u - 1.5) < 0.5):
            return CLEAR, em                                                     # forked
        return FW_WING[2], em
    raise ValueError(m)


# ============================================================================================== STORM SKIMMER

def build_storm_skimmer():
    """Storm Skimmer: a kite-shaped glider of Tempest's plains, riding the gales in loose flocks. A slim slate body with
    a pale belly, a low dorsal sail, and broad swept delta wings of a pale storm-blue membrane crossed by branching
    veins that glow electric cyan (brighter before a storm); a long whip tail ending in a diamond steering vane."""
    s = Creature('storm_skimmer', 'Storm Skimmer', center=3.0, bbox=(0.9, 0.3))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'core', (-2, -1, -6), (4, 2, 12), 'skin', part='core')            # z -6..6
    s.box(body, 'nose', (-1.5, -1, -8), (3, 1, 2), 'skin', part='nose')
    s.box(body, 'sail', (0, 1, -3), (0, 3, 7), 'sail')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 2, 0, -1))
        s.box(w, 'wing', (0 if side > 0 else -8, 0, -5), (8, 0, 11), 'wing', side=side, tip=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 8, 0, 0))
        s.box(t, 'wing_tip', (0 if side > 0 else -6, 0, -1), (6, 0, 8), 'wing', side=side, tip=1)
    tail = s.frame(body, 'tail', pivot=(0, 0, 6))
    s.box(tail, 'whip', (-0.5, -0.5, 0), (1, 1, 9), 'whip')
    fin = s.frame(tail, 'tail_fin', pivot=(0, 0, 9))
    s.box(fin, 'vane', (-2, 0, 0), (4, 0, 4), 'vane')
    s.paint = paint_storm_skimmer
    s.preview_scale = 11
    s.pose_view = (0.4, 1.0, 0.5)
    return s


def skimmer_vein(out, w):
    """Branching veins: a main vein along the wing and side branches every 3 texels."""
    if abs(w - (3.0 + out * 0.25)) < 0.55:
        return True
    k = hl(out) % 3
    return k == 0 and w > 3.0 + out * 0.25 and hl(w) % 2 == 0


def paint_storm_skimmer(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'skin':
        part = c.tags['part']
        if part == 'nose' and side_face(c) and c.j == 0:
            return hexc('d8f4ff'), {'lights': G_STORM}                           # eyes
        if c.top:
            return (SS_SKIN[3] if abs(x) < 0.6 else SS_SKIN[2]), ({'lights': G_STORM_DIM} if abs(x) < 0.6 and hl(z) % 3 == 0 else em)
        if c.bottom:
            return SS_WING[3], em
        return (SS_SKIN[2] if c.j < 1 else SS_WING[2]), em
    if m == 'sail':
        u, v, w = lp(c)
        if v > 3 - abs(w - 2.5) * 0.7:
            return CLEAR, em
        return (SS_SKIN[3] if v > 1.5 else SS_SKIN[2]), em
    if m == 'wing':
        u, v, w = lp(c)
        side, tip = c.tags['side'], c.tags['tip']
        L = c.cube.size[0]
        out = (u if side > 0 else L - u) + (8 if tip else 0)                     # 0 at the body, 14 at the tip
        if not tip:
            lead, trail = out * 0.55, 11.0 - out * 0.15
        else:
            lead, trail = (out - 8) * 0.8, 7.8 - (out - 8) * 0.9
        if w < lead or w > trail or out > 13.8:
            return CLEAR, em
        if skimmer_vein(out, w - lead):
            return SS_WING[4], {'lights': G_STORM}
        if w < lead + 0.8:
            return SS_SKIN[3], em                                                # leading edge spar
        return (SS_WING[2] if c.top else SS_WING[3]), em
    if m == 'whip':
        u, v, w = lp(c)
        return (SS_SKIN[2] if hl(w) % 3 else SS_WING[3]), em
    if m == 'vane':
        u, v, w = lp(c)
        if abs(u - 2) + abs(w - 2) > 2.1:
            return CLEAR, em
        if abs(u - 2) + abs(w - 2) > 1.4:
            return SS_WING[4], {'lights': G_STORM}
        return SS_WING[2], em
    raise ValueError(m)


# ============================================================================================== COIL SNAIL

def build_coil_snail():
    """Coil Snail: a big, placid snail of Tempest's sheltered valleys. Its shell is a tight coil of copper — the snail
    grows it from the metal it scrapes out of the spire rock — weathered to green patina at the edges, with a fine
    bright copper line spiralling in that glows cyan with stored static; a pale grey-teal foot, a blunt head and two
    eye stalks with pale-blue eyes. It pulls everything in when someone comes close."""
    s = Creature('coil_snail', 'Coil Snail', center=4.0, bbox=(0.8, 0.8))
    body = s.top('body', pivot=(0, 2, 0))
    s.box(body, 'foot', (-3, -2, -7), (6, 3, 15), 'foot', part='foot')           # y 0..3, z -7..8
    s.box(body, 'skirt', (-3.5, -1.5, -5), (7, 1, 11), 'foot', part='skirt')
    shell = s.frame(body, 'shell', pivot=(0, 1, 1))
    s.box(shell, 'coil', (-3.5, 0, -5), (7, 10, 10), 'shell', part='coil')       # y 3..13, z -4..6
    s.box(shell, 'lip', (-4, -0.5, -5.5), (8, 2, 1), 'shell', part='lip')
    head = s.frame(body, 'head', pivot=(0, 0, -7))
    s.box(head, 'face', (-2.5, -2, -3), (5, 4, 3), 'foot', part='head')          # z -10..-7
    for side, name in ((1, 'eye_left'), (-1, 'eye_right')):
        e = s.frame(head, name, pivot=(side * 1.5, 2, -2), rot=(-15, 0, -side * 15))
        s.box(e, 'stalk', (-0.5, 0, -0.5), (1, 5, 1), 'stalk')
        s.box(e, 'eye', (-1, 5, -1), (2, 2, 2), 'eye')
    s.paint = paint_coil_snail
    s.preview_scale = 11
    s.pose_view = (1.0, 0.5, 0.7)
    return s


def spiral_line(a, b, cx, cy):
    """On a side face: whether (a, b) lies on an Archimedean spiral around (cx, cy) (one coil every 2.2 texels)."""
    dx, dy = a - cx, b - cy
    r = math.hypot(dx, dy)
    th = math.atan2(dy, dx)
    k = (r - 0.35 * (th + math.pi)) / 2.2
    return abs(k - round(k)) < 0.17 and r > 0.6


def paint_coil_snail(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'foot':
        part = c.tags['part']
        if part == 'head' and c.facing(2, -1):
            return (CN_FOOT[1] if c.j == c.fh - 2 and 1 <= c.i <= 3 else CN_FOOT[3]), em   # mouth
        if c.top:
            return (CN_FOOT[3] if hl(z) % 3 else CN_FOOT[2]), em
        if c.bottom:
            return CN_FOOT[1], em
        u, v, w = lp(c)
        return (CN_FOOT[2] if v > 1 else CN_FOOT[1]), em
    if m == 'shell':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'lip':
            return (CN_PATINA[3] if c.top else CN_PATINA[2]), em
        if side_face(c):
            # the coil seen from the side: concentric copper whorl with a glowing line
            if spiral_line(w, v, 5.0, 5.2):
                return CN_SHELL[4], {'lights': G_TEAL}
            r = math.hypot(w - 5.0, v - 5.2)
            if r > 4.4:
                return CN_PATINA[2], em                                          # patina at the rim
            return (CN_SHELL[3] if hl(r) % 2 else CN_SHELL[2]), em
        if c.top:
            return (CN_PATINA[3] if c.j % 3 == 0 else CN_SHELL[2]), em          # patina bands over the crown
        if c.bottom:
            return CN_SHELL[0], em
        return (CN_SHELL[2] if c.j % 2 else CN_PATINA[2]), em
    if m == 'stalk':
        return CN_FOOT[2], em
    if m == 'eye':
        if c.top or c.facing(2, -1):
            return hexc('d8f4ff'), {'lights': G_STORM}
        return CN_FOOT[3], em
    raise ValueError(m)


# ============================================================================================== SLAG BEETLE
SB_LEG_Z = (-4.5, -1.5, 1.5)


def build_slag_beetle():
    """Slag Beetle: a beetle the size of a cat that lives beside Infernum's magma fissures. Wing cases of glossy black
    volcanic glass, split down the middle by a seam that glows like a crack of lava and crazed with fine ember lines;
    a narrow armoured thorax, a wedge head with two short mandibles and small red heat-pit eyes, and six spiny legs.
    It warms itself at the fissures and scuttles off from anyone who comes close."""
    s = Creature('slag_beetle', 'Slag Beetle', center=4.0, bbox=(0.8, 0.5))
    body = s.top('body', pivot=(0, 4, 0))
    s.box(body, 'elytra', (-4, -2, -2), (8, 5, 10), 'glass', part='elytra')       # y 2..7, z -2..8
    s.box(body, 'thorax', (-3, -1.5, -5), (6, 4, 3), 'glass', part='thorax')      # z -5..-2
    head = s.frame(body, 'head', pivot=(0, 0, -5))
    s.box(head, 'skull', (-2, -1.5, -3), (4, 3, 3), 'glass', part='head')         # z -8..-5
    s.box(head, 'mandible', (1, -1.5, -5), (1, 1, 2), 'mandible')
    s.box(head, 'mandible', (-2, -1.5, -5), (1, 1, 2), 'mandible')
    for i, zz in enumerate(SB_LEG_Z):
        for side, tag in ((1, 'l'), (-1, 'r')):
            leg = s.frame(body, f'leg_{tag}{i}', pivot=(side * 3, -1, zz), rot=(0, side * (zz * 6), -side * 30))
            s.box(leg, 'leg', (0 if side > 0 else -5, -0.5, -0.5), (5, 1, 1), 'leg')
    s.paint = paint_slag_beetle
    s.preview_scale = 12
    s.pose_view = (1.0, 0.7, 0.6)
    return s


def paint_slag_beetle(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'glass':
        part = c.tags['part']
        u, v, w = lp(c)
        if part == 'head' and side_face(c) and c.j == 0 and c.i == 0:
            return hexc('ff5030'), {'lights': G_RED}                             # heat-pit eye
        if c.top:
            if part == 'elytra' and abs(x) < 0.6:
                return SB_EMBER[3], {'lights': G_EMBER}                          # the glowing seam
            if part == 'elytra' and (hl(x) * 2 + hl(z)) % 7 == 0:
                return SB_EMBER[2], {'lights': G_EMBER_DIM}                      # ember crazing
            return (SB_SHELL[4] if (hl(x) + hl(z)) % 5 == 0 else SB_SHELL[2]), em   # glossy glints
        if c.bottom:
            return SB_EMBER[1], {'lights': G_EMBER_DIM}                          # warm underside
        if part == 'elytra' and side_face(c) and c.j == c.fh - 1:
            return SB_EMBER[2], {'lights': G_EMBER_DIM}
        return (SB_SHELL[3] if c.j == 0 else SB_SHELL[1]), em
    if m == 'mandible':
        return (SB_SHELL[3] if c.top else SB_SHELL[1]), em
    if m == 'leg':
        u, v, w = lp(c)
        return (SB_SHELL[2] if hl(u) % 2 else SB_SHELL[3]), em                   # spiny joints
    raise ValueError(m)


# ============================================================================================== EMBER RAY

def build_ember_ray():
    """Ember Ray: a ray-shaped soarer of Infernum, riding the hot updrafts over the fissures with slow wingbeats.
    A charcoal disc with an ash-grey underside, broad wings whose trailing edges glow like embers in a fanned row of
    lit tips, two small horned head fins, pale heat-seeing eyes and a long whip tail with a glowing coal at its end."""
    s = Creature('ember_ray', 'Ember Ray', center=3.0, bbox=(1.4, 0.4))
    body = s.top('body', pivot=(0, 3, 0))
    s.box(body, 'disc', (-4, -1.5, -6), (8, 3, 13), 'hide', part='disc')          # z -6..7
    s.box(body, 'head', (-3, -1, -8), (6, 2, 2), 'hide', part='head')
    s.box(body, 'horn', (2, -1, -10), (1, 2, 2), 'horn')
    s.box(body, 'horn', (-3, -1, -10), (1, 2, 2), 'horn')
    for side, tag in ((1, 'left'), (-1, 'right')):
        w = s.frame(body, f'wing_{tag}', pivot=(side * 4, 0, -1))
        s.box(w, 'wing', (0 if side > 0 else -11, 0, -6), (11, 0, 13), 'wing', side=side, tip=0)
        t = s.frame(w, f'wing_{tag}_tip', pivot=(side * 11, 0, 0))
        s.box(t, 'wing_tip', (0 if side > 0 else -6, 0, -2), (6, 0, 7), 'wing', side=side, tip=1)
    t1 = s.frame(body, 'tail_1', pivot=(0, 0, 7))
    s.box(t1, 'tail', (-0.5, -0.5, 0), (1, 1, 7), 'whip', seg=0)
    t2 = s.frame(t1, 'tail_2', pivot=(0, 0, 7))
    s.box(t2, 'tail_end', (-0.5, -0.5, 0), (1, 1, 7), 'whip', seg=1)
    s.paint = paint_ember_ray
    s.preview_scale = 8
    s.pose_view = (0.6, 1.0, 0.5)
    return s


def paint_ember_ray(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'hide':
        part = c.tags['part']
        if part == 'head' and side_face(c) and c.j == 0:
            return hexc('fff0c8'), {'lights': G_GOLD}                            # pale heat-seeing eyes
        if c.top:
            if abs(x) < 0.6:
                return ER_HIDE[3], em
            return (ER_HIDE[2] if (hl(x) + 2 * hl(z)) % 6 else ER_HIDE[3]), em   # ash speckle
        if c.bottom:
            return ER_BELLY[2], em
        return (ER_HIDE[2] if c.j < 1 else ER_BELLY[1]), em
    if m == 'horn':
        return ER_HIDE[3], em
    if m == 'wing':
        u, v, w = lp(c)
        side, tip = c.tags['side'], c.tags['tip']
        L = c.cube.size[0]
        out = (u if side > 0 else L - u) + (11 if tip else 0)                    # 0 at the body, 17 at the tip
        if not tip:
            lead, trail = out * 0.45, 13.0 - out * 0.3
        else:
            lead, trail = 2.0 + (out - 11) * 0.5, 7.0 - (out - 11) * 0.7
            lead -= 2.0
        if w < lead or w > trail or out > 16.8:
            return CLEAR, em
        if w > trail - 1.2:
            # the glowing trailing edge: a fanned row of lit tips
            return (SB_EMBER[4], {'lights': G_EMBER}) if hl(out) % 2 == 0 else (SB_EMBER[2], {'lights': G_EMBER_DIM})
        if c.top:
            return (ER_HIDE[2] if hl(out) % 4 else ER_HIDE[1]), em               # faint ray lines
        return (ER_BELLY[2] if hl(out) % 4 else ER_BELLY[1]), em
    if m == 'whip':
        u, v, w = lp(c)
        if c.tags['seg'] == 1 and w > 5:
            return SB_EMBER[4], {'lights': G_EMBER}                              # the coal at the end
        return ER_HIDE[1], em
    raise ValueError(m)


# ============================================================================================== animation previews
# Same formulas as client/obsidian/ObsidianAnimations.java (model-space radians added to the rest pose).

def anim_ore_grazer(phase, amount, t, graze=0.0):
    a = amount
    out = {'head': (0.55 * graze + 0.05 * math.sin(t * 0.05), 0, 0), 'tail': (0, 0.2 * math.sin(t * 0.06), 0),
           'body': (0, 0, 0.025 * a * math.sin(phase))}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            off = 0.0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi
            out[f'leg_{tag}{i}'] = (0.45 * a * math.sin(phase + off), 0, 0)
    return out


def anim_ferrowing(phase, amount, t, rest=0.0):
    f = 1.0 - rest
    flap = f * (-0.2 - 0.85 * math.sin(phase)) - 1.2 * rest
    tip = f * (-0.25 * math.sin(phase - 0.7)) - 0.6 * rest
    return {'wing_left': (0, 0, flap), 'wing_right': (0, 0, -flap), 'wing_left_tip': (0, 0, tip),
            'wing_right_tip': (0, 0, -tip), 'tail': (0.1 * math.sin(t * 0.1), 0, 0)}


def anim_storm_skimmer(phase, amount, t):
    flex = 0.1 * math.sin(phase)
    tip = 0.22 * math.sin(phase - 0.6)
    return {'wing_left': (0, 0, flex), 'wing_right': (0, 0, -flex), 'wing_left_tip': (0, 0, tip),
            'wing_right_tip': (0, 0, -tip), 'tail': (0, 0.2 * math.sin(t * 0.09), 0),
            'tail_fin': (0, 0.3 * math.sin(t * 0.09 - 0.8), 0)}


def anim_coil_snail(phase, amount, t, rest=0.0):
    a = amount
    return {'head': (0.6 * rest, 0, 0), 'shell': (0, 0, 0.04 * a * math.sin(phase)),
            'eye_left': (0.12 * math.sin(t * 0.07) + 1.5 * rest, 0, 0),
            'eye_right': (0.12 * math.sin(t * 0.07 + 1.3) + 1.5 * rest, 0, 0)}


def anim_slag_beetle(phase, amount, t, display=0.0):
    a = amount
    out = {'head': (0.05 * math.sin(t * 0.08) - 0.45 * display + 0.12 * display * math.sin(t * 0.9),
                    0.1 * math.sin(t * 0.05) * (1 - display), 0)}
    for i in range(3):
        for side, tag in ((1, 'l'), (-1, 'r')):
            q = phase + (0 if (i + (0 if side > 0 else 1)) % 2 == 0 else math.pi)
            out[f'leg_{tag}{i}'] = (0, 0.5 * a * math.sin(q), side * 0.25 * a * max(0.0, math.cos(q)))
    return out


def anim_ember_ray(phase, amount, t):
    a = 0.22 + 0.1 * amount
    w = a * math.sin(phase)
    tip = 1.3 * a * math.sin(phase - 0.7)
    return {'wing_left': (0, 0, w), 'wing_right': (0, 0, -w), 'wing_left_tip': (0, 0, tip), 'wing_right_tip': (0, 0, -tip),
            'tail_1': (0, 0.15 * math.sin(phase * 0.5 - 1.0), 0), 'tail_2': (0, 0.3 * math.sin(phase * 0.5 - 1.8), 0)}


BUILDERS = [build_ore_grazer, build_ferrowing, build_storm_skimmer, build_coil_snail, build_slag_beetle, build_ember_ray]
ANIMS = {'ore_grazer': anim_ore_grazer, 'ferrowing': anim_ferrowing, 'storm_skimmer': anim_storm_skimmer,
         'coil_snail': anim_coil_snail, 'slag_beetle': anim_slag_beetle, 'ember_ray': anim_ember_ray}
STATE_POSE = {'ore_grazer': ('graze', 'graze'), 'ferrowing': ('rest', 'perched'), 'coil_snail': ('rest', 'hiding')}


def extend(g):
    """Appends the Obsidian species to generate_creatures (called once at its import)."""
    global Creature, side_face, lp
    Creature, side_face, lp = g.Creature, g.side_face, g.lp
    for b in BUILDERS:
        if b not in g.BUILDERS:
            g.BUILDERS.append(b)
    g.ANIMS.update(ANIMS)
    g.STATE_POSE.update(STATE_POSE)
