#!/usr/bin/env python3
"""Starhaven Stage 6F art: the Obsidian system. Terrain, resources and plants of Ferrus, Tempest and Infernum, Ferrite
Plating, the four machines and the Obsidian items — 16x16 textures and the review sheet
docs/art/contact_sheet_stage6_obsidian.png. (Models and blockstates: tools/data/generate_stage6_obsidian_data.py.)

Run:  python3 tools/art/generate_textures_stage6_obsidian.py

Same art direction and toolkit as the Halcyon worlds (light from the top-left; every pixel placed by a hand-drawn row,
a hand-placed list or a deliberate geometric rule; no noise, no recolours). Each world has its own ramps and pattern
language:

  Ferrus    iron-red sand in wind ripples; dark brown rock in angular plates with rust seams; banded metallic ironstone
            with a cold sheen; black magnetite prisms with a violet glint; ferrite as blue-steel crystals; the lode as a
            glowing orange seam; lichen as a pale-green crust; rustcaps and wireweed
  Tempest   blue-green storm turf combed one way; grey stone in long slabs; copper-veined spire rock with verdigris;
            pale-blue lightning glass tubes; blue storm grass, the static bloom with a white spark, violet ion reeds
  Infernum  black-violet basalt in jagged columns; brown-black pyroclast gravel; the fissure as a branching crack of
            white-hot to red magma; infernite as deep-red crystals; glowing pyre caps, glass thorns, pale thermal blooms
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import wpx, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle  # noqa: E402
from generate_textures_stage3 import wgrid  # noqa: E402
from generate_textures_stage4_worlds import _slate, cells  # noqa: E402

TEX = g1.TEX
DOC_DIR = g1.DOC_DIR


def ramp(*hs):
    return [hexc(h) for h in hs]


def spr(rows, pal, outline=False):
    return rows16(rows, pal, outline=outline)


# ============================================================================================ palettes
RS = ramp('4a1c0c', '6e2c14', '92401e', 'b25a2a', 'd27e44')        # rust sand
FR = ramp('1c1410', '2c2019', '3d2d23', '50402f', '6a5642')        # ferrus rock (dark brown)
RUST = ramp('5a2008', '8a3410', 'b04e1c', 'd2702e', 'ee9a52')      # rust seams
IS = ramp('262a30', '3e444c', '58606a', '78828c', 'a8b2bc')        # ironstone (metallic)
MG = ramp('07070b', '121219', '1d1d28', '2c2b3c', '6a5ea0')        # magnetite (last: violet glint)
FE = ramp('101c2c', '1e3450', '34567c', '5a84ac', 'a8ccec')        # ferrite (blue steel)
LODE = ramp('5a1a04', 'a84010', 'e8781e', 'ffb048', 'fff0b0')      # glowing lode seam
LI = ramp('22301c', '3c5230', '5e7a48', '8aa86a', 'c4dca0')        # metal lichen (pale green)
PLT = ramp('1e2228', '343a42', '4c545e', '68727e', '98a2ae')       # ferrite plating
TT = ramp('0e2a30', '16444c', '22626a', '33867e', '62b4a8')        # tempest turf (blue-green)
TS = ramp('26282c', '3c3f45', '54585e', '6e7279', '8c9097')        # tempest stone
SP = ramp('1a2422', '2c3a36', '40524c', '587068', '7c968c')        # spire rock (dark green-grey)
CU = ramp('4a2008', '8a4618', 'c87232', 'ee9c5a', 'ffd0a0')        # copper veins
VG = ramp('0c3a34', '18604e', '2a8e72', '50c0a0', 'a0ecd4')        # verdigris
FG = ramp('2a4a66', '4c7aa0', '7eaed0', 'b6dcf2', 'f2fcff')        # fulgurite glass
SG = ramp('0c2038', '163a5e', '245a8a', '3c84b8', '7ab8e0')        # storm grass blue
SB = ramp('2a3a6a', '4e6aa8', '86a8e0', 'c4dcff', 'ffffff')        # static bloom
IR = ramp('22143a', '3c2464', '5c3c90', '8462bc', 'b896e2')        # ion reed violet
IB = ramp('110d16', '211b29', '31283d', '453852', '62527a')        # infernum basalt (black-violet)
PY = ramp('1a1210', '2a1e1a', '3c2c26', '524038', '6c5848')        # pyroclast gravel
MAGMA = ramp('3a0800', '8a1c04', 'e04a10', 'ff9a30', 'fff0b0')     # fissure magma
INF = ramp('3a0608', '6e0e14', 'a81c22', 'e04040', 'ff9a8a')       # infernite (deep red)
PC = ramp('3a1004', '7a2a08', 'd05a14', 'ff9a32', 'ffe28a')        # pyre cap
GT = ramp('060608', '121218', '22222c', '3a3a4a', '8a8aa8')        # glass thorn
TB = ramp('5a4a2a', '9a8450', 'd2c288', 'f2e8c0', 'fffaf0')        # thermal bloom (pale)
W, G, CYN, NV, TEAL, ORANGE = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE


# ============================================================================================ Ferrus
def rust_sand():
    """Iron-red sand in diagonal wind ripples: each ripple a lit crest over a dark trough, with dark magnetite grains."""
    c = Canvas(fill=RS[2])
    for y in range(16):
        for x in range(16):
            k = (x + 2 * y) % 8
            if k == 0:
                c.px(x, y, RS[4])
            elif k == 1:
                c.px(x, y, RS[3])
            elif k == 6:
                c.px(x, y, RS[1])
    for x, y in ((3, 4), (12, 2), (8, 11), (1, 13), (14, 9)):
        wpx(c, x, y, MG[2])
    return c


def ferrus_rock():
    """Dark brown rock in angular plates (cells) with thin rust seams along some joints."""
    cmap = ['AAAAABBBBBBBCCCA', 'AAAAABBBBBBBCCCA', 'AAAAABBBBBBCCCCC', 'DAAAAEBBBBBCCCCC',
            'DDDDDEEEEEFFFCCC', 'DDDDDEEEEEFFFFFG', 'DDDDHEEEEEFFFFGG', 'HHHHHHEEEIIIFFGG',
            'HHHHHHJJJIIIIIGG', 'HHHHHJJJJJIIIIGG', 'KKKHHJJJJJIIIIIL', 'KKKKKJJJJMMMMMLL',
            'KKKKKKJJMMMMMMLL', 'AAKKKKKMMMMMMLLA', 'AAAKKKKNNNNNMLAA', 'AAAAAKNNNNNNNCAA']
    tones = {k: [2, 3, 2, 1, 3, 2, 2, 2, 3, 2, 1, 2, 3, 2][i] for i, k in enumerate('ABCDEFGHIJKLMN')}
    c = Canvas()
    cells(c, cmap, tones, FR)
    for x, y in ((5, 4), (6, 5), (7, 5), (10, 8), (11, 8), (3, 11), (4, 12), (12, 13)):
        wpx(c, x, y, RUST[2])
    return c


def ironstone():
    """Banded ironstone: horizontal metallic bands (light/mid/dark) with a cold sheen line and a few rust flecks."""
    c = Canvas()
    bands = [3, 3, 2, 2, 1, 4, 3, 2, 2, 1, 1, 3, 3, 2, 1, 2]
    for y in range(16):
        for x in range(16):
            t = bands[(y + (1 if x in (5, 6, 7, 8) else 0)) % 16]    # a gentle kink in the banding
            c.px(x, y, IS[t])
    for x, y in ((2, 3), (11, 9), (14, 2), (6, 13)):
        wpx(c, x, y, RUST[2])
    return c


def magnetite_side():
    """Black magnetite prisms standing side by side: lit left facets, a violet glint at each prism's top."""
    c = Canvas(fill=MG[2])
    edges = [0, 3, 7, 10, 13]
    for i, x0 in enumerate(edges):
        x1 = edges[i + 1] if i + 1 < len(edges) else 16
        for x in range(x0, x1):
            for y in range(16):
                c.px(x, y, MG[3] if x == x0 + 1 else (MG[1] if x == x1 - 1 else MG[2]))
        for y in range(16):
            c.px(x0, y, MG[0])
        g = (x0 * 5 + 2) % 16
        c.px(x0 + 1, g, MG[4])
        c.px(x0 + 1, (g + 1) % 16, MG[3])
    return c


def magnetite_top():
    """Prism ends: interlocking dark rhombs with violet-glinting rims."""
    cmap = ['AAAABBBBCCCCDDDD', 'AAAABBBBCCCCDDDD', 'AAAABBBBCCCCDDDD', 'EEAAABBBBCCCDDDE',
            'EEEEFFFFGGGGHHHE', 'EEEEFFFFGGGGHHHH', 'EEEEFFFFGGGGHHHH', 'IIEEEFFFFGGGHHHI',
            'IIIIJJJJKKKKLLLI', 'IIIIJJJJKKKKLLLL', 'IIIIJJJJKKKKLLLL', 'MMIIIJJJJKKKLLLM',
            'MMMMNNNNOOOOPPPM', 'MMMMNNNNOOOOPPPP', 'AAMMNNNNOOOOPPPA', 'AAAABBBBCCCCDDDA']
    tones = {k: 2 if i % 3 else 1 for i, k in enumerate('ABCDEFGHIJKLMNOP')}
    c = Canvas()
    cells(c, cmap, tones, MG, lip=2)
    return c


def ferrite_ore():
    """Ferrus rock with blue-steel ferrite crystals: little cubes with a bright top-left face."""
    c = ferrus_rock()
    cube = ['43', '21']
    for x, y in ((2, 2), (5, 3), (10, 1), (12, 6), (3, 9), (8, 10), (13, 12), (6, 14), (1, 13)):
        wgrid(c, cube, {'4': FE[4], '3': FE[3], '2': FE[2], '1': FE[1]}, x, y)
    for x, y in ((4, 2), (11, 7), (9, 11)):
        wpx(c, x, y, FE[1])
    return c


def ferrus_lode():
    """A lode face: dark rock split by a broad diagonal seam of glowing orange-hot ore with iron nuggets beside it."""
    c = ferrus_rock()
    for y in range(16):
        for k in range(-2, 3):
            x = (y + 4 + k) % 16
            col = LODE[4] if k == 0 else LODE[3] if abs(k) == 1 else LODE[1]
            if abs(k) == 2 and (x + y) % 2:
                continue
            c.px(x, y, col)
    for x, y in ((1, 2), (12, 4), (2, 10), (13, 13)):
        wgrid(c, ['43', '21'], {'4': IS[4], '3': IS[3], '2': IS[2], '1': IS[1]}, x, y)
    return c


def ferrite_plating():
    """Structural plating: a dark blue-steel plate with a heavy cross-brace, bevelled edges and four bolts."""
    c = Canvas(fill=PLT[2])
    c.hline(0, 15, 0, PLT[4])
    c.vline(0, 0, 15, PLT[3])
    c.hline(0, 15, 15, PLT[0])
    c.vline(15, 0, 15, PLT[1])
    for i in range(1, 15):
        c.px(i, i, PLT[3])
        c.px(i, 15 - i, PLT[3])
        c.px(i, i + 1 if i < 14 else i, PLT[1])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, FE[4])
        c.px(x + 1, y + 1, PLT[0])
    c.rect(6, 6, 9, 9, PLT[1])
    c.rect(7, 7, 8, 8, FE[3])
    return c


def metal_lichen():
    """Pale-green metal lichen: rosettes of crust with lit rims and dark centres, gaps showing (carpet)."""
    c = Canvas()
    for x0, y0 in ((1, 1), (8, 0), (4, 6), (11, 7), (0, 11), (7, 12)):
        wgrid(c, ['.43.', '4321', '3210', '.10.'], {'4': LI[4], '3': LI[3], '2': LI[2], '1': LI[1], '0': LI[0]}, x0, y0)
    return c


def rustcap():
    return spr([
        '................', '................', '................', '.....444443.....',
        '...4433333332...', '..433322222321..', '..3322222222211.', '...1111111111...',
        '.......bc.......', '.......bc....43.', '.......bc...4321', '......abc....bc.',
        '......abc....bc.', '.....abbc...abc.', '.....bbcc..abbc.', '................',
    ], {'4': RUST[4], '3': RUST[3], '2': RUST[2], '1': RUST[0], 'a': LI[3], 'b': LI[2], 'c': LI[1]})


def wireweed():
    return spr([
        '..4.........4...', '..3.....4...3...', '...3....3..3....', '...3...3...3....',
        '....3..3..3...4.', '....2..3..2..3..', '.4..2..2..2..3..', '..3.2..2.2..3...',
        '..3..2.2.2.2....', '...3.2.2.2.2....', '...2.2.2.2.2....', '....2.2.2.2.....',
        '....1.2.2.1.....', '.....1.2.1......', '.....1.1.1......', '................',
    ], {'4': IS[4], '3': IS[3], '2': IS[2], '1': IS[1]})


# ============================================================================================ Tempest
def tempest_turf_top():
    """Storm turf from above, combed by the wind: hand-placed blades all leaning the same way (lit tip, mid, dark
    root), dark gaps of soil between, and a few pale static-bloom specks."""
    c = Canvas(fill=TT[1])
    starts = [(0, 0), (5, 1), (10, 0), (14, 2), (2, 4), (7, 5), (12, 6), (0, 8), (4, 9), (9, 9), (14, 10), (1, 12),
              (6, 13), (11, 13), (3, 15), (8, 3), (13, 14)]
    for x, y in starts:
        for k, t in enumerate((4, 3, 3, 2)):
            wpx(c, x + k, y + k // 2, TT[t])
        wpx(c, x + 1, y + 1, TT[2])
    for x, y in ((5, 3), (12, 10), (2, 12)):
        wpx(c, x, y, SB[3])
    return c


def tempest_turf_side():
    """Turf over grey stone: a combed blue-green fringe dropping into the stone in uneven tufts."""
    c = tempest_stone()
    fringe = [4, 3, 5, 4, 3, 4, 6, 4, 3, 5, 4, 3, 4, 5, 3, 4]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, TT[4] if y == 0 else (TT[3] if y < d - 2 else TT[2] if y < d - 1 else TT[1]))
    return c


def tempest_stone():
    """Grey stone in long horizontal slabs with staggered joints and a lit upper lip."""
    c = Canvas(fill=TS[2])
    rows = [(0, 4, 0), (4, 8, 5), (8, 12, 2), (12, 16, 9)]
    for y0, y1, off in rows:
        c.hline(0, 15, y0, TS[3])
        for x in range(16):
            c.px(x, y1 - 1, TS[1])
        for jx in (off % 16, (off + 8) % 16):
            for y in range(y0, y1):
                c.px(jx, y, TS[0])
    for x, y in ((3, 2), (12, 6), (6, 10), (14, 14)):
        c.px(x, y, TS[4])
    return c


def spire_rock_side():
    """Spire rock: dark green-grey with copper veins climbing it and verdigris where the copper weathered."""
    c = Canvas(fill=SP[2])
    for y in range(16):
        c.px(0, y, SP[3])
        c.px(15, y, SP[1])
    for x0 in (3, 10):
        for y in range(16):
            x = x0 + (1 if (y // 3) % 2 else 0)
            c.px(x, y, CU[3] if y % 4 else CU[4])
            c.px(x + 1, y, CU[1])
            if y % 5 == 2:
                c.px(x - 1, y, VG[3])
                c.px(x + 2, y, VG[2])
    for x, y in ((6, 4), (7, 11), (13, 2)):
        c.px(x, y, SP[4])
    return c


def spire_rock_top():
    """The spire's cut: concentric growth rings with a copper core."""
    c = Canvas(fill=SP[2])
    circle(c, 7.5, 7.5, -1, 8.5, lambda x, y, d, s: SP[3] if int(d) % 3 == 0 else (SP[1] if int(d) % 3 == 2 else SP[2]))
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: CU[4] if s > 0 else CU[2])
    for x, y in ((3, 6), (11, 10)):
        c.px(x, y, VG[3])
    return c


def fulgurite():
    """Lightning glass: pale-blue tubes branching through fused sand; glassy (partly see-through)."""
    c = Canvas(fill=(176, 160, 130, 235))
    def put(x, y, col, a=210):
        c.px(x % 16, y % 16, (col[0], col[1], col[2], a))
    trunk = [(7, y) for y in range(16)] + [(8, y) for y in range(16)]
    for x, y in trunk:
        put(x, y, FG[3] if x == 7 else FG[2])
    for (x0, y0), (dx, dy), n in (((8, 4), (1, 1), 6), ((7, 9), (-1, 1), 6), ((8, 12), (1, -1), 5)):
        for k in range(n):
            put(x0 + dx * k, y0 + dy * k, FG[3])
            put(x0 + dx * k, y0 + dy * k + 1, FG[1])
    for x, y in ((7, 2), (7, 7), (8, 13)):
        put(x, y, FG[4], 255)
    for x, y in ((2, 3), (13, 6), (3, 12), (12, 14)):
        put(x, y, FG[1], 220)
    return c


def storm_grass():
    return spr([
        '..........4.....', '.........43.....', '....4....3...4..', '....3...3...43..',
        '.....3..3..43...', '.4...3..3.33....', '..3..3.3..3.....', '..3...33.3...4..',
        '...3..3..3..33..', '...2..3.2..3....', '....2.2.2.2.....', '....2.2.2.2.....',
        '.....12.21......', '.....1..1.......', '.....1..1.......', '................',
    ], {'4': SG[4], '3': SG[3], '2': SG[2], '1': SG[1]})


def static_bloom():
    return spr([
        '................', '.......w........', '......4w4.......', '...4.43334.4....',
        '....4332334.....', '...433w2w334....', '....4332334.....', '...4.43334.4....',
        '......434.......', '.......g........', '.......g........', '......gg..h.....',
        '.....h.g.hg.....', '......hgg.......', '.......g........', '................',
    ], {'4': SB[4], '3': SB[3], '2': SB[2], 'w': hexc('ffffff'), 'g': TT[2], 'h': TT[3]})


def ion_reed():
    return spr([
        '.....4.....4....', '.....3.....3....', '....43.....34...', '....3.......3...',
        '....3...4...3...', '....3...3...2...', '....2...3...2...', '....2..43...2...',
        '....2..3....2...', '...12..2....21..', '....2..2....2...', '....2..2...12...',
        '....2..2....2...', '....1..1....1...', '....1..1....1...', '................',
    ], {'4': IR[4], '3': IR[3], '2': IR[2], '1': IR[1]})


# ============================================================================================ Infernum
def infernum_basalt_side():
    """Jagged black-violet columns: uneven prisms with dark joints and diagonal cooling cracks."""
    c = Canvas(fill=IB[2])
    edges = [0, 3, 6, 10, 13]
    for i, x0 in enumerate(edges):
        x1 = edges[i + 1] if i + 1 < len(edges) else 16
        for x in range(x0, x1):
            for y in range(16):
                c.px(x, y, IB[3] if x == x0 + 1 else (IB[1] if x == x1 - 1 else IB[2]))
        for y in range(16):
            c.px(x0, y, IB[0])
        crack = (x0 * 9 + 5) % 16
        for k, x in enumerate(range(x0 + 1, x1)):
            c.px(x, (crack + k) % 16, IB[0])
            c.px(x, (crack + k + 1) % 16, IB[4])
    return c


def infernum_basalt_top():
    """Column ends from above: irregular polygons with lit rims (a different layout from Vulkar's hexagons)."""
    cmap = ['AAABBBBBBCCCCCDA', 'AAABBBBBBCCCCDDA', 'AEEEBBBBFFCCCDDD', 'EEEEEBBFFFFFDDDD',
            'EEEEEGGFFFFFDDDH', 'EEEEGGGGFFFFFHHH', 'IIIGGGGGGJJJHHHH', 'IIIIGGGGJJJJJHHH',
            'IIIIIKKKJJJJJLLL', 'IIIIKKKKKJJJLLLL', 'MMMKKKKKKNNNLLLL', 'MMMMKKKKNNNNNLLM',
            'MMMMMOOONNNNNPPM', 'AAMMOOOOONNNPPPA', 'AAAOOOOOOBBCPPPA', 'AAABOOOOBBBCCDDA']
    tones = {k: [2, 3, 1, 2, 3, 2, 3, 1, 2, 3, 2, 2, 3, 1, 2, 3][i] for i, k in enumerate('ABCDEFGHIJKLMNOP')}
    c = Canvas()
    cells(c, cmap, tones, IB)
    return c


def pyroclast():
    """Loose volcanic gravel: rounded clasts of several sizes, each lit at the top-left, a few glassy black bits."""
    c = Canvas(fill=PY[1])
    clasts = {'b': ['.43.', '4332', '3221', '.11.'], 'm': ['43.', '321', '.1.'], 's': ['42', '21']}
    for x, y, k in ((0, 0, 'b'), (5, 1, 'm'), (10, 0, 's'), (12, 2, 'b'), (2, 5, 's'), (7, 5, 'b'), (0, 9, 'm'),
                    (4, 10, 'b'), (10, 8, 'm'), (13, 9, 's'), (9, 12, 'b'), (1, 13, 's'), (14, 13, 'm')):
        wgrid(c, clasts[k], {'4': PY[4], '3': PY[3], '2': PY[2], '1': PY[0]}, x, y)
    for x, y in ((6, 9), (12, 6), (3, 3)):
        wpx(c, x, y, GT[4])
    return c


def magma_fissure():
    """A branching crack of magma in black basalt: white-hot core, orange, red rims, cooling crust flakes."""
    c = Canvas(fill=IB[1])
    path = [(0, 7), (2, 7), (3, 8), (5, 8), (6, 7), (8, 7), (9, 8), (11, 8), (12, 9), (14, 9), (15, 8)]
    branch = [(6, 7), (6, 5), (5, 3), (5, 0)]
    branch2 = [(11, 8), (11, 10), (12, 12), (12, 15)]
    def line(pts, width):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            for k in range(n + 1):
                x = round(x0 + (x1 - x0) * k / max(1, n))
                y = round(y0 + (y1 - y0) * k / max(1, n))
                for dx in range(-width, width + 1):
                    for dy in range(-width, width + 1):
                        d = abs(dx) + abs(dy)
                        col = MAGMA[4] if d == 0 else MAGMA[3] if d == 1 else MAGMA[1]
                        cur = c.get((x + dx) % 16, (y + dy) % 16)
                        rank = {MAGMA[4]: 3, MAGMA[3]: 2, MAGMA[1]: 1}
                        if rank.get(cur, 0) < rank[col]:
                            wpx(c, x + dx, y + dy, col)
    line(path, 2)
    line(branch, 1)
    line(branch2, 1)
    for x, y in ((1, 2), (13, 3), (2, 13), (8, 14)):
        wgrid(c, ['32', '21'], {'3': IB[3], '2': IB[2], '1': IB[0]}, x, y)
    return c


def infernite_ore():
    """Basalt with deep-red infernite crystals: elongated prisms with a hot highlight."""
    c = infernum_basalt_side()
    prism = ['.4', '43', '32', '21', '1.']
    for x, y in ((2, 1), (9, 3), (5, 8), (12, 9), (1, 11), (8, 12)):
        wgrid(c, prism, {'4': INF[4], '3': INF[3], '2': INF[2], '1': INF[1]}, x, y)
    return c


def pyre_cap():
    return spr([
        '................', '......4444......', '....44433334....', '...4433222234...',
        '...3332222223...', '....11111111....', '.......dd.......', '.......dc.......',
        '....43.dc.......', '...4332dc.......', '...3221dc.......', '....11.dc.......',
        '.....d.dc..43...', '.....dddc.4321..', '......ddc..cd...', '................',
    ], {'4': PC[4], '3': PC[3], '2': PC[2], '1': PC[1], 'd': PY[2], 'c': PY[1]})


def glass_thorn():
    return spr([
        '................', '.......4........', '.......3....4...', '..4....3...3....',
        '...3...3..3.....', '...3..23.3......', '....3.2323...4..', '.4..3.22.3..3...',
        '..3.2322..3.3...', '...322.2..2.3...', '....22.2.2.2....', '....12.2.2.1....',
        '.....1.21.1.....', '.....1.11.......', '......11........', '................',
    ], {'4': GT[4], '3': GT[3], '2': GT[2], '1': GT[1]})


def thermal_bloom():
    return spr([
        '................', '................', '.....4...4......', '....434.434.....',
        '.....3o3o3......', '...43oOOo34.....', '....3oOOo3......', '.....3o3o3......',
        '....434.434.....', '.....4.g.4......', '.......g........', '.......g...h....',
        '......gg..hh....', '.....h.g.h......', '.......g........', '................',
    ], {'4': TB[4], '3': TB[3], 'o': PC[3], 'O': PC[4], 'g': PY[3], 'h': PY[2]})


# ============================================================================================ machines
def _front_base():
    c = Canvas(fill=W[3])
    _panel(c)
    return c


def deep_drill_front(on=False):
    """Deep Drill front: white panel, a graphite bore window with a spiral auger (orange when turning) and a status strip."""
    c = _front_base()
    c.rect(3, 2, 12, 11, G[1])
    c.hline(3, 12, 2, G[3])
    c.vline(3, 2, 11, G[3])
    for y in range(3, 11):
        x = 7 + (1 if (y + (1 if on else 0)) % 4 < 2 else -1)
        c.px(x, y, ORANGE[3] if on else G[3])
        c.px(x + (1 if x < 8 else -1), y, ORANGE[1] if on else G[2])
    c.vline(7, 3, 10, G[4] if not on else ORANGE[4])
    c.hline(3, 12, 13, G[1])
    for x in range(4, 12):
        c.px(x, 13, (ORANGE[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def deep_drill_side():
    """Side: white panel with an orange hazard stripe and a graphite gearbox housing."""
    c = _front_base()
    c.rect(4, 4, 11, 10, G[2])
    c.hline(4, 11, 4, G[3])
    c.px(7, 7, G[4])
    c.px(8, 7, G[0])
    for x in range(1, 15):
        c.px(x, 12, ORANGE[2] if (x // 2) % 2 == 0 else G[1])
    return c


def deep_drill_top():
    c = _front_base()
    circle(c, 7.5, 7.5, -1, 4.6, lambda x, y, d, s: G[3] if s > 1 else G[1] if s < -1 else G[2])
    circle(c, 7.5, 7.5, -1, 1.6, lambda x, y, d, s: ORANGE[3])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, G[2])
    return c


def lightning_harvester_front(on=False):
    """Lightning Harvester front: white panel, a navy capacitor window with a zig-zag bolt (bright cyan when charged)
    and a charge strip."""
    c = _front_base()
    c.rect(4, 2, 11, 11, NV[1])
    c.hline(4, 11, 2, NV[3])
    bolt = [(9, 3), (8, 4), (7, 5), (6, 6), (8, 6), (9, 6), (8, 7), (7, 8), (6, 9), (5, 10)]
    for x, y in bolt:
        c.px(x, y, CYN[4] if on else NV[3])
    c.hline(3, 12, 13, G[1])
    for x in range(4, 12):
        c.px(x, 13, (CYN[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def lightning_harvester_side():
    c = _front_base()
    for x in (4, 7, 10):
        c.vline(x, 3, 12, CU[2])
        c.vline(x + 1, 3, 12, CU[1])
    c.hline(2, 13, 2, G[2])
    c.hline(2, 13, 13, G[2])
    return c


def lightning_harvester_top():
    """Top: the rod socket — a copper ring around a graphite insulator."""
    c = _front_base()
    circle(c, 7.5, 7.5, 2.0, 4.5, lambda x, y, d, s: CU[4] if s > 1 else CU[2])
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: G[1])
    return c


def fissure_tap_front(on=False):
    """Fissure Tap front: a heat exchanger grille over a glowing window (red-orange when drawing heat)."""
    c = _front_base()
    c.rect(3, 3, 12, 11, G[1])
    for y in range(4, 11):
        for x in range(4, 12):
            if y % 2 == 0:
                c.px(x, y, (MAGMA[3] if on else G[2]) if (x + y) % 4 else (MAGMA[4] if on else G[3]))
    c.hline(3, 12, 13, G[1])
    for x in range(4, 12):
        c.px(x, 13, (MAGMA[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def fissure_tap_side():
    c = _front_base()
    for y in (3, 6, 9):
        c.hline(3, 12, y, G[2])
        c.hline(3, 12, y + 1, W[4])
    c.hline(1, 14, 12, ORANGE[2])
    c.hline(1, 14, 13, ORANGE[1])
    return c


def fissure_tap_top():
    c = _front_base()
    c.rect(3, 3, 12, 12, G[2])
    for x in range(4, 12, 2):
        c.vline(x, 4, 11, G[1])
    return c


def storm_capacitor_front(charge):
    """Storm Capacitor front: a white panel with four charge segments (lit cyan up to the charge) beside a storm-cell
    stack (fulgurite blue)."""
    c = _front_base()
    c.rect(3, 2, 7, 13, NV[1])
    for k in range(4):
        y0 = 11 - k * 3
        lit = k < charge
        c.rect(4, y0, 6, y0 + 1, CYN[3] if lit else NV[2])
        if lit:
            c.px(4, y0, CYN[4])
    c.rect(9, 2, 12, 13, G[2])
    for y in range(3, 13, 3):
        c.hline(9, 12, y, FG[3])
        c.hline(9, 12, y + 1, FG[1])
    return c


def storm_capacitor_side():
    c = _front_base()
    c.rect(2, 3, 13, 12, G[2])
    for x in range(3, 13, 3):
        c.vline(x, 4, 11, FG[2])
    c.hline(2, 13, 3, G[3])
    return c


def storm_capacitor_top():
    c = _front_base()
    for x, y in ((4, 4), (10, 4), (4, 10), (10, 10)):
        c.rect(x, y, x + 1, y + 1, CU[3])
    c.rect(6, 6, 9, 9, G[1])
    return c


# ============================================================================================ items
def raw_ferrite():
    return spr([
        '................', '................', '.....43.........', '....4332..43....',
        '...433221.4321..', '...3322111.321..', '....2211..221...', '.....11.........',
        '.........43.....', '........4332....', '........32211...', '.........211....',
        '................', '................', '................', '................',
    ], {'4': FE[4], '3': FE[3], '2': FE[2], '1': FE[1]}, outline=True)


def ferrite_ingot():
    return spr([
        '................', '................', '................', '................',
        '................', '.....44444443...', '....4333333332..', '...433344333321.',
        '..4333333333221.', '..3222222222211.', '..2111111111110.', '..1000000000000.',
        '................', '................', '................', '................',
    ], {'4': FE[4], '3': FE[3], '2': FE[2], '1': FE[1], '0': FE[0]}, outline=True)


def fulgurite_shard():
    return spr([
        '................', '..........4.....', '.........43.....', '........432.....',
        '.......432......', '......4321......', '.....4321.......', '....4321........',
        '...4321.43......', '...321..32......', '..321...........', '..21............',
        '................', '................', '................', '................',
    ], {'4': FG[4], '3': FG[3], '2': FG[2], '1': FG[1]}, outline=True)


def arc_coil():
    return spr([
        '................', '................', '....cccccccc....', '...gCCCCCCCCg...',
        '...gccccccccg...', '...gCCCCCCCCg...', '...gccccccccg...', '...gCCCCCCCCg...',
        '...gccccccccg...', '...gCCCCCCCCg...', '...gccccccccg...', '....bbbbbbbb....',
        '.....l....l.....', '.....l....l.....', '................', '................',
    ], {'c': CU[2], 'C': CU[4], 'g': FG[2], 'b': G[1], 'l': CU[3]}, outline=True)


def storm_cell():
    return spr([
        '................', '......gggg......', '.....g4444g.....', '.....g3443g.....',
        '.....gFFFFg.....', '.....gF34Fg.....', '.....gF43Fg.....', '.....gF34Fg.....',
        '.....gF43Fg.....', '.....gFFFFg.....', '.....gF34Fg.....', '.....gF43Fg.....',
        '.....gFFFFg.....', '.....g2222g.....', '......gggg......', '................',
    ], {'g': G[1], '4': CYN[4], '3': CYN[3], '2': G[2], 'F': FG[2]}, outline=True)


def raw_infernite():
    return spr([
        '................', '................', '.......4........', '......43...4....',
        '.....432..43....', '.....432.432....', '....4321.321....', '....3211.21.....',
        '.....21..1......', '........43......', '.......4321.....', '.......3211.....',
        '........11......', '................', '................', '................',
    ], {'4': INF[4], '3': INF[3], '2': INF[2], '1': INF[1]}, outline=True)


def infernite_ingot():
    return spr([
        '................', '................', '................', '................',
        '................', '.....44444443...', '....4333333332..', '...433344333321.',
        '..4333333333221.', '..3222222222211.', '..2111111111110.', '..1000000000000.',
        '................', '................', '................', '................',
    ], {'4': INF[4], '3': INF[3], '2': INF[2], '1': INF[1], '0': INF[0]}, outline=True)


def thermal_nozzle():
    return spr([
        '................', '.....444444.....', '.....3GGGG3.....', '......3GG3......',
        '......3GG3......', '.....43223......', '....4322223.....', '...432222223....',
        '..43222222223...', '..32222222222...', '..21111111112...', '..2MMMMMMMM2....',
        '...MOOOOOOM.....', '....OOOOOO......', '.....OOOO.......', '................',
    ], {'4': INF[4], '3': INF[3], '2': INF[2], '1': INF[1], 'G': G[2], 'M': MAGMA[2], 'O': MAGMA[3]}, outline=True)


def suit_radiant_shield():
    """A mirrored shield panel: silver rhenium-ceramic with an orange heat chevron."""
    sil = ramp('3a4250', '5a6674', '8a96a4', 'b8c4d0', 'eef4fa')
    return spr([
        '................', '...4444444444...', '..433333333332..', '..43oo3333oo32..',
        '..433oo33oo332..', '..4333oooo3332..', '..43333oo33332..', '..433333333332..',
        '..433333333332..', '...4333333332...', '...4333333332...', '....43333332....',
        '.....433332.....', '......4332......', '.......22.......', '................',
    ], {'4': sil[4], '3': sil[3], '2': sil[2], 'o': ORANGE[2]}, outline=True)


def mining_rig_log():
    return _slate([
        '....YY....', '...YggY...', '...YggY...', '....YY....', '....ZZ....',
        '....ZZ....', '...ZZZZ...', '..oooooo..', '..........',
    ], pal={'Y': IS[3], 'g': IS[1], 'Z': FE[3], 'o': RUST[3]})


def storm_station_log():
    return _slate([
        '....cc....', '...ccccc..', '..ccccccc.', '....y.....', '....yy....',
        '.....y....', '....y.....', '...y......', '..........',
    ], pal={'c': TS[3], 'y': hexc('9fd8ff')})


def thermal_probe_core():
    return _slate([
        '..........', '...OOOO...', '..OoooOO..', '..OoWWoO..', '..OoWWoO..',
        '..OooooO..', '...OOOO...', '..........', '..........',
    ], pal={'O': MAGMA[2], 'o': MAGMA[3], 'W': MAGMA[4]})


# ============================================================================================ tables
BLOCK_TEX = [
    ('rust_sand', rust_sand), ('ferrus_rock', ferrus_rock), ('ironstone', ironstone), ('magnetite_side', magnetite_side),
    ('magnetite_top', magnetite_top), ('ferrite_ore', ferrite_ore), ('ferrus_lode', ferrus_lode),
    ('ferrite_plating', ferrite_plating), ('metal_lichen', metal_lichen), ('rustcap', rustcap), ('wireweed', wireweed),
    ('tempest_turf_top', tempest_turf_top), ('tempest_turf_side', tempest_turf_side), ('tempest_stone', tempest_stone),
    ('spire_rock_side', spire_rock_side), ('spire_rock_top', spire_rock_top), ('fulgurite', fulgurite),
    ('storm_grass', storm_grass), ('static_bloom', static_bloom), ('ion_reed', ion_reed),
    ('infernum_basalt_side', infernum_basalt_side), ('infernum_basalt_top', infernum_basalt_top), ('pyroclast', pyroclast),
    ('magma_fissure', magma_fissure), ('infernite_ore', infernite_ore), ('pyre_cap', pyre_cap),
    ('glass_thorn', glass_thorn), ('thermal_bloom', thermal_bloom),
    ('deep_drill_front', deep_drill_front), ('deep_drill_front_on', lambda: deep_drill_front(True)),
    ('deep_drill_side', deep_drill_side), ('deep_drill_top', deep_drill_top),
    ('lightning_harvester_front', lightning_harvester_front),
    ('lightning_harvester_front_on', lambda: lightning_harvester_front(True)),
    ('lightning_harvester_side', lightning_harvester_side), ('lightning_harvester_top', lightning_harvester_top),
    ('fissure_tap_front', fissure_tap_front), ('fissure_tap_front_on', lambda: fissure_tap_front(True)),
    ('fissure_tap_side', fissure_tap_side), ('fissure_tap_top', fissure_tap_top),
    ('storm_capacitor_side', storm_capacitor_side), ('storm_capacitor_top', storm_capacitor_top),
] + [(f'storm_capacitor_front_{k}', (lambda k=k: storm_capacitor_front(k))) for k in range(5)]

ITEM_TEX = [
    ('raw_ferrite', raw_ferrite), ('ferrite_ingot', ferrite_ingot), ('fulgurite_shard', fulgurite_shard),
    ('arc_coil', arc_coil), ('storm_cell', storm_cell), ('raw_infernite', raw_infernite),
    ('infernite_ingot', infernite_ingot), ('thermal_nozzle', thermal_nozzle), ('suit_radiant_shield', suit_radiant_shield),
    ('mining_rig_log', mining_rig_log), ('storm_station_log', storm_station_log), ('thermal_probe_core', thermal_probe_core),
]


def sheet(rendered_blocks, rendered_items):
    """docs/art/contact_sheet_stage6_obsidian.png: every texture at 8x, terrain as 3x3 tiled patches, items at 8x."""
    S = 8
    tile = 16 * S
    cols = 8
    rows_b = math.ceil(len(rendered_blocks) / cols)
    rows_i = math.ceil(len(rendered_items) / cols)
    pad = 30
    W_ = cols * (tile + 12) + 24
    terrain = [n for n, _ in rendered_blocks if not any(n.startswith(m) for m in ('deep_drill', 'lightning', 'fissure_tap', 'storm_cap'))
               and n not in ('rustcap', 'wireweed', 'storm_grass', 'static_bloom', 'ion_reed', 'pyre_cap', 'glass_thorn',
                             'thermal_bloom', 'metal_lichen')]
    patch = 16 * 3 * 3
    pcols = 6
    rows_p = math.ceil(len(terrain) / pcols)
    H = 60 + rows_b * (tile + pad) + 40 + rows_p * (patch + pad) + 40 + rows_i * (tile + pad)
    img = Image.new('RGB', (max(W_, pcols * (patch + 12) + 24), H), (24, 26, 32))
    d = ImageDraw.Draw(img)
    try:
        font, big = ImageFont.load_default(size=13), ImageFont.load_default(size=20)
    except TypeError:
        font = big = ImageFont.load_default()
    d.text((12, 12), 'Starhaven Stage 6F - the Obsidian system: Ferrus, Tempest, Infernum (generate_textures_stage6_obsidian.py)',
           fill=(230, 235, 245), font=big)
    y = 50
    lookup = dict(rendered_blocks)
    for i, (n, im) in enumerate(rendered_blocks):
        x = 12 + (i % cols) * (tile + 12)
        yy = y + (i // cols) * (tile + pad)
        bg = Image.new('RGBA', im.size, (60, 64, 72, 255))
        bg.alpha_composite(im)
        img.paste(bg.resize((tile, tile), Image.NEAREST).convert('RGB'), (x, yy))
        d.text((x, yy + tile + 2), n, fill=(200, 205, 215), font=font)
    y += rows_b * (tile + pad) + 20
    d.text((12, y), 'tiled 3x3 (seams and repetition check)', fill=(230, 235, 245), font=big)
    y += 30
    for i, n in enumerate(terrain):
        im = lookup[n]
        t3 = Image.new('RGBA', (48, 48))
        for a in range(3):
            for b in range(3):
                t3.paste(im, (a * 16, b * 16))
        x = 12 + (i % pcols) * (patch + 12)
        yy = y + (i // pcols) * (patch + pad)
        img.paste(t3.resize((patch, patch), Image.NEAREST).convert('RGB'), (x, yy))
        d.text((x, yy + patch + 2), n, fill=(200, 205, 215), font=font)
    y += rows_p * (patch + pad) + 20
    for i, (n, im) in enumerate(rendered_items):
        x = 12 + (i % cols) * (tile + 12)
        yy = y + (i // cols) * (tile + pad)
        bg = Image.new('RGBA', im.size, (60, 64, 72, 255))
        bg.alpha_composite(im)
        img.paste(bg.resize((tile, tile), Image.NEAREST).convert('RGB'), (x, yy))
        d.text((x, yy + tile + 2), n, fill=(200, 205, 215), font=font)
    out = os.path.join(DOC_DIR, 'contact_sheet_stage6_obsidian.png')
    img.save(out, optimize=True)
    return out


def main():
    os.makedirs(os.path.join(TEX, 'block'), exist_ok=True)
    os.makedirs(os.path.join(TEX, 'item'), exist_ok=True)
    rb, ri = [], []
    for name, fn in BLOCK_TEX:
        c = fn()
        rb.append((name, c.save(os.path.join(TEX, 'block', name + '.png'))))
    for name, fn in ITEM_TEX:
        c = fn()
        ri.append((name, c.save(os.path.join(TEX, 'item', name + '.png'))))
    print(f'{len(rb)} block textures, {len(ri)} item textures; sheet {os.path.relpath(sheet(rb, ri), g1.ROOT)}')


if __name__ == '__main__':
    main()
