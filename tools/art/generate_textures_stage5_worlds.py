#!/usr/bin/env python3
"""Starhaven Stage 5D art: the Halcyon system. Terrain, resources and plants of Viridia, Neridia, Aetheris and Vulkar,
the Tidal Generator and the Halcyon items - textures, block/item models, blockstates and a review contact sheet.
(Block loot tables, tags and text come from tools/data/generate_stage5_worlds.py.)

Run:  python3 tools/art/generate_textures_stage5_worlds.py

Writes
  * src/main/resources/assets/starhaven/textures/{block,item}/*.png      (16x16 sprites)
  * src/main/resources/assets/starhaven/{models/block,models/item,blockstates}/*.json
  * docs/art/contact_sheet_stage5_worlds.png   (one band per world: its ramps, every texture at 8x with a tiled
    patch, block renders and each plant standing on its soil; then the machine and every item at 8x)

Same art direction and toolkit as the Stage 4 worlds (light from the top-left; every pixel placed by hand in 16-row
drawings, by a hand-placed feature list or by a deliberate geometric rule; no noise, no recolours). Each world has
its own ramps and pattern language:

  Viridia   teal moss soil with gold specks over violet loam; pale fibrous sporewood; teal parasol caps with gold
            spots over violet glowing gills; cyan-tipped glowfronds, magenta sporebells, gold jointed spirecane
  Neridia   pale lilac shore sand, green-black volcanic basalt, porous aqua reefstone, black-violet nodules with a
            blue sheen, white fizzing methane hydrate; glowing cyan coral, lime-bulbed kelp, violet tide fans
  Aetheris  layered lavender skystone, silver-blue wind-combed turf, cyan-violet light crystals; silver reeds,
            glowing hanging skybells and violet driftvines
  Vulkar    black hexagonal basalt columns, dark ash with ember specks, silver rhenium blebs; glowing emberblooms,
            charred cinderbrush, grey ashcaps, ember moss
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, blend, grid, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, WATER  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW, wpx, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage3 import wgrid, wpoly  # noqa: E402
from generate_textures_stage4_worlds import _slate, cells  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)


def ramp(*hs):
    return [hexc(h) for h in hs]


def spr(rows, pal, outline=False):
    """A 16x16 sprite from hand-drawn rows ('.' = transparent)."""
    return rows16(rows, pal, outline=outline)


# ============================================================================================ palettes
# -- Viridia
VS = ramp('0d2f2c', '16514a', '1f7a6c', '35a38c', '6fd0b0')        # teal moss soil
GOLD = ramp('6a4a10', 'a87a1e', 'd8a838', 'f2cf5a', 'fff0a8')      # gold specks, pods, cane highlights
VIO = ramp('2a1438', '4a2466', '6e3a94', '9a5cc0', 'c79aea')       # violet (gills, flowers)
VL = ramp('1e1220', '33202f', '4a2f40', '5e3d50', '775066')        # violet-brown loam
VST = ramp('2e3c3e', '4a5e5e', '687e7c', '8aa39f', 'b6ccc6')       # pale teal-grey stone
SW = ramp('4a3a52', '7a6488', 'a690b4', 'cbb8d6', 'eee2f2')        # sporewood fibres
PL = ramp('3e2a34', '6a4a58', '8e6676', 'b08898', 'd2aebb')        # Halcyon planks
CAP = ramp('0e3d3a', '176a62', '23988a', '4cc4ac', 'a0ecd8')       # parasol cap
CY = ramp('0b3a3a', '127068', '1fb0a0', '5ff0d8', 'c8fff4')        # glowing cyan (fronds)
MAG = ramp('4a1036', '8a2068', 'c43c98', 'e872c4', 'ffc0ea')       # sporebell magenta
CANE = ramp('2e2a0c', '5e5618', '948a2c', 'c8bc4c', 'f0e890')      # spirecane gold-green
LEAF = ramp('0c2a22', '14483a', '1e6a52', '33946e', '68c496')      # crop leaves (teal-green)
THR = ramp('1c3448', '2f5a78', '4a86a8', '80b8d4', 'c8e8f4')       # threadleaf silver-blue
# -- Neridia
NS = ramp('6e667a', '8a8296', 'a69eb2', 'c0b8cc', 'dcd6e6')        # lilac shore sand
NB = ramp('0c1412', '16221e', '202f2a', '2c3e38', '3e5450')        # green-black basalt
RF = ramp('2f6a6e', '4e9294', '76b8b6', 'a2d8d2', 'd6f4ee')        # reefstone
NOD = ramp('100a1a', '24163a', '3e2a62', '644c94', '9ec8ff')       # abyssal nodules (last: blue sheen)
HY = ramp('6e8088', '9cb0b6', 'c8d8dc', 'e6f0f0', 'ffffff')        # methane hydrate
GC = ramp('0e3050', '1a5c8a', '2c94c8', '5cd0f0', 'c0f6ff')        # glowcoral
KELP = ramp('0c2c18', '165030', '247a44', '4cae5c', 'b6f070')      # lantern kelp (last: glowing bulb)
FAN = ramp('2a1040', '4a1e6e', '74349e', 'a45cc8', 'd6a2ee')       # tide fan
BRINE = ramp('5a1a12', '9a2e1c', 'd2503a', 'f08a62', 'fff2e6')     # brinebloom (last: salt crystals)
# -- Aetheris
SK = ramp('4a4660', '6a6684', '8c88a6', 'aeaac6', 'd4d2e8')        # skystone layers
TF = ramp('2c4a6a', '40688e', '5a8cb4', '86b6d8', 'c4e2f4')        # aether turf
CR = ramp('3a3a9a', '5a6ac8', '8aa2ee', 'b8d4ff', 'f0faff')        # aether crystal
REED = ramp('4a5260', '7a8494', 'a8b2c0', 'd2dae4', 'f6f9fc')      # windreed silver
BELL = ramp('1e4a7a', '3a7ab4', '6aaee0', 'a8daf6', 'eefcff')      # skybell
DV = ramp('241640', '3e2668', '5e3c94', '8a62bc', 'b898de')        # driftvine
# -- Vulkar
KB = ramp('0e0c0c', '1c1818', '2a2624', '3a3432', '4e4642')        # vulkar basalt
ASH = ramp('221e1c', '322d2a', '433d39', '57504b', '6e6660')       # ash
EMB = ramp('5c140a', 'a8301a', 'e8602a', 'ffa042', 'ffe08a')       # embers / glow
RH = ramp('3a4250', '5a6674', '8a96a4', 'b8c4d0', 'eef4fa')        # rhenium
ASC = ramp('2a2624', '4a4440', '6e6660', '948c84', 'bab2a8')       # ashcap grey
# -- machine
W, G, CYN, NV = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY


# ============================================================================================ Viridia
def viridia_soil_top():
    """Teal moss from above: irregular soft cushions (lit upper-left lip, a dark crease where they meet), gold spore
    specks and a few tiny violet flowers."""
    cmap = ['AAAAABBBBBBCCCCA', 'AAAAABBBBBBCCCCA', 'AAAABBBBBBBCCCCC', 'DAAAABBBBBEECCCC',
            'DDDDDDBBBEEEEECC', 'DDDDDDDFFEEEEEEG', 'DDDDDDFFFFEEEEGG', 'HDDDDFFFFFFEEGGG',
            'HHHDFFFFFFFIIGGG', 'HHHHJJFFFFIIIIGG', 'HHHHJJJJIIIIIIKH', 'HHHJJJJJIIIIIKKH',
            'LLLJJJJJMMMMKKKL', 'LLLLJJJMMMMMKKKL', 'ALLLLLMMMMMMKKKA', 'AALLLLMMMMMCCCCA']
    tones = {k: (3 if k in 'BFJK' else 2) for k in 'ABCDEFGHIJKLM'}
    c = Canvas()
    cells(c, cmap, tones, VS)
    for x, y in ((3, 1), (13, 2), (7, 6), (12, 9), (2, 11), (9, 14), (15, 6)):
        wpx(c, x, y, GOLD[3])
    for x, y in ((6, 3), (1, 7), (14, 12), (10, 11)):
        wpx(c, x, y, VIO[4])
        wpx(c, x + 1, y, VIO[2])
    return c


def viridia_soil_side():
    """Moss draping over violet loam: a wavy teal fringe with hanging tufts, gold specks, roots in the loam."""
    c = loam_base()
    fringe = [4, 5, 3, 4, 6, 5, 4, 3, 4, 5, 7, 5, 4, 3, 4, 5]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, VS[3] if y == 0 else (VS[2] if y < d - 1 else VS[1]))
        if y > 1 and x % 3 == 0:
            c.px(x, 1, VS[4])
    for x, y in ((2, 2), (9, 1), (13, 2)):
        c.px(x, y, GOLD[3])
    for x0, y0, y1 in ((5, 7, 10), (11, 9, 13)):   # fine roots
        for y in range(y0, y1):
            c.px(x0 + (y - y0) % 2, y, VL[4])
    return c


def loam_base():
    """Violet-brown loam: crumbs in rows, each lit at the top-left with a dark seat below."""
    c = Canvas(fill=VL[2])
    crumbs = [(1, 1), (6, 2), (11, 1), (3, 5), (9, 6), (14, 5), (0, 9), (6, 10), (12, 9), (3, 13), (9, 14), (14, 13)]
    for x, y in crumbs:
        wgrid(c, ['ab', 'bd'], {'a': VL[4], 'b': VL[3], 'd': VL[0]}, x, y)
    for x, y in ((4, 3), (8, 8), (1, 12), (12, 12), (15, 2)):
        wpx(c, x, y, VL[1])
    return c


def viridia_loam():
    return loam_base()


def viridia_stone():
    """Pale teal-grey stone in soft rounded slabs, threaded with thin gold mineral veins."""
    cmap = ['AAAAAABBBBBBBBAA', 'AAAAAABBBBBBBBAA', 'AAAAAABBBBBBBBBA', 'AAAAAACBBBBBBBBA',
            'DDDDCCCCCBBBBBEE', 'DDDDCCCCCCCEEEEE', 'DDDDCCCCCCCEEEEE', 'DDDDDCCCCCCEEEEE',
            'FFDDDCCCCGGGEEEE', 'FFFFFGGGGGGGEEEF', 'FFFFFGGGGGGGHHFF', 'FFFFFGGGGGGHHHHF',
            'IIIFFGGGGGHHHHHI', 'IIIIIIJJJJHHHHHI', 'AAAIIIJJJJJHHHAA', 'AAAAAAJJJJJJBBAA']
    tones = {k: 2 if k in 'ACFH' else 3 if k in 'BEJ' else 2 for k in 'ABCDEFGHIJ'}
    tones['D'] = 1
    tones['G'] = 3
    c = Canvas()
    cells(c, cmap, tones, VST)
    for pts in (((0, 6), (3, 7), (6, 7)), ((9, 2), (12, 3)), ((7, 12), (10, 11), (13, 12))):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            for k in range(max(abs(x1 - x0), abs(y1 - y0)) + 1):
                t = k / max(1, max(abs(x1 - x0), abs(y1 - y0)))
                wpx(c, round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t), GOLD[2] if k % 3 else GOLD[3])
    return c


def sporewood_side():
    """The parasol stem's bark: pale violet-white fibres running up, a few twisting strands and dark grooves."""
    c = Canvas(fill=SW[3])
    for x in range(16):
        col = [SW[3], SW[2], SW[3], SW[4], SW[3], SW[2], SW[1], SW[3]][x % 8]
        for y in range(16):
            c.px(x, y, col)
    for x0 in (2, 9, 13):             # grooves
        for y in range(16):
            c.px((x0 + (y // 5)) % 16, y, SW[1])
    for x, y in ((5, 3), (11, 9), (1, 12)):      # fibre knots
        wgrid(c, ['42', '21'], {'4': SW[4], '2': SW[2], '1': SW[0]}, x, y)
    for x, y in ((7, 6), (14, 2), (3, 14)):
        c.px(x, y, CY[3])                          # faint glowing spore dust
    return c


def sporewood_top():
    """Cut stem: concentric fibre rings, a soft gold heart, a violet rind."""
    c = Canvas(fill=SW[0])
    circle(c, 7.5, 7.5, -1, 7.6, lambda x, y, d, s: SW[1] if d > 6.6 else (SW[3] if int(d) % 2 == 0 else SW[2]))
    circle(c, 7.5, 7.5, -1, 2.2, lambda x, y, d, s: GOLD[3] if s > 0 else GOLD[2])
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        c.px(x, y, VL[1])
    return c


def halcyon_planks():
    """Light lilac boards: four long planks with a lit top edge and a dark seam, one butt joint on every other plank,
    and a fine grain line along each."""
    c = Canvas(fill=PL[2])
    for row in range(4):
        y0 = row * 4
        c.hline(0, 15, y0, PL[3])
        c.hline(0, 15, y0 + 3, PL[0])
        for x in range(16):
            if (x + row * 5) % 7 < 3:
                c.px(x, y0 + 2, PL[1])
        if row % 2 == 1:
            j = 4 if row == 1 else 11
            for y in range(y0, y0 + 3):
                c.px(j, y, PL[0])
            c.px(j + 1, y0, PL[4])
    for x, y in ((2, 1), (13, 9), (8, 13)):
        c.px(x, y, PL[4])
    return c


def parasol_cap_top():
    """The cap from above: teal flesh in broad scales, lit at the upper-left, spotted with raised gold warts."""
    c = Canvas(fill=CAP[2])
    for y in range(16):
        for x in range(16):
            if (x + 2 * y) % 8 == 0:
                c.px(x, y, CAP[1])
            elif (x + 2 * y) % 8 == 1:
                c.px(x, y, CAP[3])
    spots = [(2, 2, 'big'), (10, 1, 'mid'), (6, 7, 'big'), (13, 9, 'mid'), (1, 11, 'mid'), (9, 13, 'big')]
    shapes = {'big': ['.ab.', 'abbc', 'bbcd', '.cd.'], 'mid': ['ab', 'cd']}
    for x, y, k in spots:
        wgrid(c, shapes[k], {'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': CAP[0]}, x, y)
    return c


def parasol_cap_bottom():
    """The underside: violet gills radiating in pairs, glowing cyan dots along their edges."""
    c = Canvas(fill=VIO[1])
    for y in range(16):
        for x in range(16):
            if x % 3 == 0:
                c.px(x, y, VIO[3] if y % 2 == 0 else VIO[2])
            elif x % 3 == 2:
                c.px(x, y, VIO[0])
    for x, y in ((0, 2), (6, 5), (12, 1), (3, 9), (9, 11), (15, 7), (0, 14), (12, 14)):
        c.px(x, y, CY[4])
        c.px(x, y + 1, CY[3])
    return c


def parasol_cap_side():
    """The cap's rim: teal above, the gold-spotted edge rolled under, violet gills beneath."""
    c = Canvas(fill=CAP[2])
    for x in range(16):
        c.px(x, 0, CAP[3])
        c.px(x, 1, CAP[3] if x % 4 else CAP[4])
        for y in range(9, 12):
            c.px(x, y, CAP[1])
        c.px(x, 12, CAP[0])
        for y in range(13, 16):
            c.px(x, y, VIO[3] if x % 3 == 0 else VIO[1])
    for x, y in ((2, 4), (9, 3), (13, 6), (5, 7)):
        wgrid(c, ['ab', 'cd'], {'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': CAP[0]}, x, y)
    for x in (1, 7, 12):
        c.px(x, 15, CY[4])
    return c


def glowfrond():
    """Glowing undergrowth: three curling fern fronds, teal at the base fading to bright cyan tips (crozier coils)."""
    return spr([
        '................',
        '..43......34....',
        '.4..3....3..4...',
        '.3.2.3..3.2.3...',
        '...2..3.3..2....',
        '..2...2.2...2.34',
        '.2...2..2....2.3',
        '2...2...1.....2.',
        '...1...1.1...2..',
        '..1...1...1.1...',
        '.1...1.....11...',
        '.....1.....1....',
        '....0.....0.....',
        '....0....0......',
        '.....0..0.......',
        '......00........',
    ], {'4': CY[4], '3': CY[3], '2': CY[2], '1': CY[1], '0': CY[0]})


def sporebell():
    """Magenta bell flowers nodding on teal stems, each bell lit on the left with a pale rim and spore dots."""
    return spr([
        '................',
        '...........e....',
        '.....e..........',
        '..........32....',
        '....32...3332...',
        '...3332..33221..',
        '...33221.32211..',
        '...32211.4.4.e..',
        '...4.4.4..q.....',
        '.....q....q.....',
        '.....q...q......',
        '......q..q......',
        '......q.q.......',
        '.......qq.......',
        '.......p........',
        '.......p........',
    ], {'4': MAG[4], '3': MAG[3], '2': MAG[2], '1': MAG[1], 'e': GOLD[3], 'q': LEAF[3], 'p': LEAF[1]})


def spirecane():
    """Jointed gold-green cane: two stalks, swollen nodes every four pixels with a dark ring and a lit bulge, and a
    narrow leaf springing from one node."""
    return spr([
        '...a3b....c3b...',
        '...a3b....c3b...',
        '...a3b..l.c3b...',
        '..dddde.ll1ddde.',
        '...a4b...lc3b...',
        '...a3b....c3b...',
        '...a3b....c3b...',
        '..dddde...c3b...',
        '...a4b...dddde..',
        '...a3b....c4b...',
        '.l.a3b....c3b...',
        'll.a3b....c3b...',
        '.ldddde...c3b...',
        '...a4b...dddde..',
        '...a3b....c4b...',
        '...a3b....c3b...',
    ], {'a': CANE[4], '3': CANE[3], 'b': CANE[1], 'c': CANE[4], 'd': CANE[0], 'e': CANE[1], '4': GOLD[4],
        'l': LEAF[3], '1': LEAF[2]})


def crop_stage(kind, stage):
    """Crop sprites in four stages: sprouts, leafy, budding, ripe. Sunpod: broad teal leaves and gold pods; threadleaf:
    long silver-blue ribbon leaves that curl at the tips."""
    if kind == 'sunpod':
        frames = [
            ['................'] * 11 + ['................', '....1.....1.....', '...12....21.....', '....1.....1.....', '....0.....0.....'],
            ['................'] * 7 + ['......1.........', '.....121....1...', '....12.21..121..', '...1...0..12.21.',
                                         '.......0.1..0..1', '..21...0....0...', '.21.1..0....0...', '....0..0....0...', '....0..0....0...'],
            ['................'] * 4 + ['.....1.....1....', '....121...121...', '...12g21.12g21..', '..1.2g2.1.2g2.1.',
                                         '....1g1...1g1...', '...121.0.121....', '..12..10.1.21...', '.1....0.0....1..',
                                         '......0..0......', '.....0....0.....', '....0......0....', '....0......0....'],
            ['................'] * 2 + ['....aa......aa..', '...abba....abba.', '...abbc....abbc.', '...bccd....bccd.',
                                         '....cd.1..1.cd..', '..1.0.121121.0..', '.121.0.12g21.0..', '12.21.0.1g1.0.1.',
                                         '.....0..1g1.0.12', '..aa..0.0.0.0...', '.abba..0...0....', '.abbc..0...0....',
                                         '.bccd..0...0....', '..cd...0...0....'],
        ]
        pal = {'2': LEAF[3], '1': LEAF[2], '0': LEAF[1], 'g': GOLD[2], 'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': GOLD[0]}
    else:
        frames = [
            ['................'] * 11 + ['................', '.....3....3.....', '....3.....3.....', '.....2...2......', '.....1...1......'],
            ['................'] * 6 + ['...........4....', '..4.......3.....', '...3.....3......', '....3...3...4...',
                                         '....2..2...3....', '.....2.2..3.....', '..4..2.2.2......', '...3.1.1.1......', '....2.1.1.......', '....1.1.1.......'],
            ['................'] * 3 + ['..........44....', '.44......3......', '...3....3...44..', '....3..3...3....',
                                         '....3..3..3.....', '.44..2.2..2.....', '...3.2.2.2......', '....2.2.2.2..44.', '.....2.2.2.33...',
                                         '.....2.1.1.2....', '......1.1.1.....', '......1.1.1.....', '......1.1.1.....'],
            ['.44.......44....', '...3.....3...44.', '...3....3...3...', '....3...3..3....', '.44..3..3..3....',
             '...3.3..2.3.....', '....3.2.2.2..44.', '.....2.2.2.33...', '.44..2.2.2.2....', '...3.2.2.2.2....',
             '....2.2.1.2.....', '.....2.1.1.2....', '......1.1.1.....', '......1.1.1.....', '......1.1.1.....', '......1.1.1.....'],
        ]
        pal = {'4': THR[4], '3': THR[3], '2': THR[2], '1': THR[1]}
    return spr(frames[stage], pal)


# ============================================================================================ Neridia
def neridia_sand():
    """Lilac shore sand: ripple crests running diagonally (lit crest, dark trough) with a few pale shell fragments."""
    c = Canvas(fill=NS[2])
    for y in range(16):
        for x in range(16):
            k = (x + 2 * y) % 8
            if k == 0:
                c.px(x, y, NS[3])
            elif k == 1:
                c.px(x, y, NS[4] if (x + y) % 5 == 0 else NS[3])
            elif k == 4:
                c.px(x, y, NS[1])
    for x, y in ((3, 2), (11, 6), (6, 12), (14, 13)):
        wgrid(c, ['ab'], {'a': hexc('f4eef6'), 'b': NS[0]}, x, y)
    return c


def neridia_basalt():
    """Green-black volcanic rock: vesicles (small round gas holes, dark with a lit lower rim) and glassy flecks."""
    c = Canvas(fill=NB[2])
    for y in range(0, 16, 4):
        for x in range(16):
            wpx(c, x, y + (x // 4) % 2, NB[3] if x % 5 else NB[1])
    holes = {'v2': ['00', '13'], 'v3': ['.0.', '001', '.3.']}
    for x, y, k in ((2, 2, 'v3'), (9, 1, 'v2'), (12, 7, 'v3'), (5, 8, 'v2'), (1, 12, 'v2'), (8, 12, 'v3'), (14, 14, 'v2')):
        wgrid(c, holes[k], {'0': NB[0], '1': NB[1], '3': NB[4]}, x, y)
    for x, y in ((6, 4), (13, 3), (3, 6), (11, 11)):
        wpx(c, x, y, hexc('5e7a72'))
    return c


def reefstone():
    """Porous reef rock: pale aqua coral skeleton full of round pores, each pore dark at its upper-left edge."""
    c = Canvas(fill=RF[3])
    pores = [(1, 1), (6, 0), (11, 2), (3, 5), (8, 4), (13, 6), (0, 9), (5, 9), (10, 10), (14, 11), (2, 13), (7, 14),
             (12, 15)]
    for x, y in pores:
        wgrid(c, ['01', '12'], {'0': RF[0], '1': RF[1], '2': RF[2]}, x, y)
        wpx(c, x + 2, y + 1, RF[4])
    for x in range(16):
        wpx(c, x, (x * 5) % 16, RF[2])
    return c


def abyssal_nodules():
    """Basalt studded with round black-violet nodules, each with a curved blue metallic sheen at the upper-left."""
    c = neridia_basalt()
    shapes = {'b': ['.abb.', 'acbbd', 'bbbdd', 'bbddd', '.ddd.'], 'm': ['.ab.', 'acbd', 'bbdd', '.dd.']}
    for x, y, k in ((1, 1, 'b'), (9, 3, 'm'), (5, 8, 'b'), (12, 10, 'm'), (0, 12, 'm')):
        wgrid(c, shapes[k], {'a': NOD[4], 'c': NOD[3], 'b': NOD[2], 'd': NOD[1]}, x, y)
    return c


def methane_seep_top():
    """White methane hydrate crust with bubbling vents: three dark gas holes, each ringed by a raised lit rim, and
    small popping bubbles scattered over the crust."""
    c = Canvas(fill=HY[3])
    for y in range(16):
        for x in range(16):
            if (x * 3 + y * 5) % 11 == 0:
                c.px(x, y, HY[2])
            elif (x * 3 + y * 5) % 11 == 5:
                c.px(x, y, HY[4])
    hole = ['.ab.', 'acdb', 'bddc', '.cc.']
    for x, y in ((2, 2), (10, 5), (5, 11)):
        wgrid(c, hole, {'a': HY[4], 'b': HY[2], 'c': HY[1], 'd': hexc('2a3438')}, x, y)
    for x, y in ((8, 1), (14, 2), (1, 8), (13, 12), (10, 14)):
        wgrid(c, ['4', '1'], {'4': HY[4], '1': HY[1]}, x, y)
    return c


def methane_seep_side():
    """Hydrate layers sitting in lilac sand: white bands with trapped bubbles over the sand."""
    c = neridia_sand()
    for y in range(9):
        for x in range(16):
            c.px(x, y, HY[3] if y % 3 else HY[4])
    for x in range(16):
        c.px(x, 9, HY[1])
    for x, y in ((2, 2), (7, 4), (12, 1), (10, 7), (4, 7)):
        c.px(x, y, hexc('2a3438'))
        c.px(x + 1, y, HY[2])
    return c


def glowcoral():
    """Branching glowing coral: cyan branches lit from the upper-left, bright polyp tips, deep blue gaps."""
    c = Canvas(fill=GC[0])
    branches = [((2, 15), (2, 9), (5, 5), (5, 1)), ((2, 9), (0, 5)), ((9, 15), (9, 10), (12, 6), (12, 2)),
                ((9, 10), (7, 6), (7, 3)), ((12, 6), (15, 4)), ((14, 15), (14, 11))]
    for pts in branches:
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            for k in range(n + 1):
                x, y = round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n)
                wpx(c, x, y, GC[3])
                wpx(c, x + 1, y, GC[2])
                wpx(c, x + 2, y, GC[1])
    for x, y in ((5, 1), (0, 5), (12, 2), (7, 3), (15, 4), (14, 11)):
        wpx(c, x, y, GC[4])
        wpx(c, x + 1, y, GC[4])
    return c


def lantern_kelp():
    """Lantern kelp: two green ribbon stalks swaying, each carrying round glowing lime bulbs."""
    return spr([
        '.....ab.........',
        '....abbc........',
        '....bbcc....3...',
        '.....cc....3....',
        '.....2....3.....',
        '......2...2.....',
        '......2....2ab..',
        '.....2....2abbc.',
        '....2.....2bbcc.',
        '....2......2cc..',
        '.....2.....2....',
        '......2...2.....',
        '......1...1.....',
        '.....1.....1....',
        '.....1.....1....',
        '.....0.....0....',
    ], {'a': hexc('ffffd8'), 'b': KELP[4], 'c': hexc('7cc848'), '3': KELP[3], '2': KELP[2], '1': KELP[1], '0': KELP[0]})


def tidefan():
    """Tide fan: a violet sea fan, a lattice of branches spreading from one short stalk, lit on the left."""
    return spr([
        '................',
        '...4.3.3.3.2....',
        '..4.3.3.3.2.2...',
        '.4.3.3.3.2.2.1..',
        '..3.3.3.3.2.1...',
        '.3.3.3.3.2.2.1..',
        '..3.3.3.2.2.1...',
        '...3.3.2.2.1....',
        '....3.2.2.1.....',
        '.....2.2.1......',
        '......2.1.......',
        '.......1........',
        '.......1........',
        '.......0........',
        '......000.......',
        '................',
    ], {'4': FAN[4], '3': FAN[3], '2': FAN[2], '1': FAN[1], '0': FAN[0]})


def brinebloom():
    """Brinebloom: a squat red-orange beach flower crusted with white salt crystals, on fleshy grey-green leaves."""
    return spr([
        '................',
        '................',
        '................',
        '.....w....w.....',
        '....342..342....',
        '...34422344221..',
        '...3442w24422...',
        '....221122211...',
        '.....11..11.....',
        '..g.....g....g..',
        '.ggh...ggh..ggh.',
        '..ghh.ghh..ghh..',
        '...ghhgh..ghh...',
        '....ghhhhhgh....',
        '.....hhhhhh.....',
        '................',
    ], {'4': BRINE[3], '3': BRINE[2], '2': BRINE[1], '1': BRINE[0], 'w': BRINE[4],
        'g': hexc('8aa092'), 'h': hexc('56685e')})


# ============================================================================================ Aetheris
def skystone():
    """Layered lavender rock: thin wavy strata of alternating tones, a lit upper edge on each band."""
    c = Canvas()
    bands = [3, 2, 4, 2, 1, 3, 2, 4, 3, 1, 2, 3, 4, 2, 3, 2]
    for y in range(16):
        for x in range(16):
            yy = (y + round(1.2 * math.sin(2 * math.pi * x / 16))) % 16
            t = bands[yy]
            up = bands[(yy - 1) % 16]
            c.px(x, y, SK[min(4, t + 1)] if up < t else SK[t])
    for x, y in ((3, 4), (10, 9), (6, 13)):
        wgrid(c, ['ab', 'b.'], {'a': SK[0], 'b': SK[1]}, x, y)
    return c


def aether_turf_top():
    """Silver-blue turf combed flat by the wind: long blades all lying the same way (lit upper edge, dark under-edge),
    a few pale seed heads."""
    c = Canvas(fill=TF[2])
    blades = [(0, 1, 7), (9, 0, 6), (3, 4, 8), (12, 5, 6), (0, 8, 5), (7, 8, 7), (2, 12, 7), (11, 12, 8), (14, 9, 4)]
    for x0, y0, n in blades:
        for k in range(n):
            x, y = x0 + k, y0 + k // 3
            wpx(c, x, y, TF[3] if k < n - 1 else TF[4])
            wpx(c, x, y + 1, TF[1])
    for x, y in ((6, 2), (15, 7), (9, 10), (5, 15)):
        wpx(c, x, y, TF[4])
    return c


def aether_turf_side():
    """Turf over skystone: the wind-combed fringe streams to one side over the layered rock."""
    c = skystone()
    fringe = [3, 4, 4, 3, 5, 4, 3, 3, 4, 5, 4, 3, 4, 4, 3, 5]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, TF[3] if y == 0 else TF[2] if y < d - 1 else TF[1])
        c.px((x + 1) % 16, d, TF[1] if x % 3 == 0 else c.get((x + 1) % 16, d))
    return c


def aether_crystal_ore():
    """Skystone with clusters of pale cyan-violet light crystals: long faceted points, a lit face and a bright tip."""
    c = skystone()
    shards = [((2, 12), (5, 4)), ((5, 13), (7, 7)), ((10, 9), (13, 2)), ((12, 14), (14, 10)), ((0, 6), (1, 2))]
    for (x0, y0), (x1, y1) in shards:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(n + 1):
            x, y = round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n)
            wpx(c, x - 1, y, CR[3])
            wpx(c, x, y, CR[2])
            wpx(c, x + 1, y, CR[1])
        wpx(c, x1, y1, CR[4])
        wpx(c, x1 - 1, y1 + 1, CR[4])
    return c


def windreed():
    """Silver windreeds, every stem bent over the same way by the wind, feathery plumes streaming off the tips."""
    return spr([
        '................',
        '.........4433...',
        '......44332.....',
        '....4432..433...',
        '...432...43.....',
        '...3....3.4432..',
        '..3....3..3.....',
        '..3...3..3......',
        '.2...3...3......',
        '.2...2..2.......',
        '.2..2...2.......',
        '.1..2..2........',
        '.1..1..2........',
        '.1..1..1........',
        '.0..1..1........',
        '.0..0..0........',
    ], {'4': REED[4], '3': REED[3], '2': REED[2], '1': REED[1], '0': REED[0]})


def skybell():
    """Skybell: a big pale blue gas bladder hanging from a short violet stalk, a bright glowing core and a rim of
    lighter veins, two little tendrils below."""
    return spr([
        '.......dd.......',
        '.......d........',
        '......dd........',
        '.....2332.......',
        '....233442......',
        '...2334444 2....'.replace(' ', '4'),
        '..233445544 2...'.replace(' ', '4'),
        '..2344555543 ...'.replace(' ', '3'),
        '..2344555543 ...'.replace(' ', '2'),
        '..2234455432 ...'.replace(' ', '1'),
        '...223444332....',
        '....12233321....',
        '.....111111.....',
        '......d..d......',
        '.....d....d.....',
        '................',
    ], {'5': BELL[4], '4': BELL[3], '3': BELL[2], '2': BELL[1], '1': BELL[0], 'd': DV[3]})


def driftvine():
    """Driftvine: a violet vine hanging straight down, small curled leaves alternating left and right."""
    return spr([
        '......2.........',
        '......2..34.....',
        '.....12.3.......',
        '...43.2.........',
        '......21........',
        '......2..43.....',
        '.....12.3.......',
        '...4..2.........',
        '..43..2.........',
        '......21..4.....',
        '......2.34......',
        '....3.2.........',
        '...43.21........',
        '......2.........',
        '......1.........',
        '......0.........',
    ], {'4': DV[4], '3': DV[3], '2': DV[2], '1': DV[1], '0': DV[0]})


def aether_moss():
    """Aether moss (a carpet): soft silver-blue cushions with pale tips, the gaps between them darker."""
    c = Canvas(fill=TF[1])
    for x0, y0 in ((0, 0), (5, 1), (10, 0), (2, 5), (8, 6), (13, 5), (0, 10), (5, 11), (11, 11)):
        wgrid(c, ['.344.', '34443', '33432', '.322.'], {'4': TF[4], '3': TF[3], '2': TF[2]}, x0, y0)
    return c


# ============================================================================================ Vulkar
def vulkar_basalt_top():
    """Columnar basalt from above: interlocking hexagonal column ends, each lit at its upper-left rim."""
    c = Canvas(fill=KB[2])
    cmap = ['AAAABBBBBBCCCCAA', 'AAAABBBBBBCCCCAA', 'AAAABBBBBBCCCCCA', 'DDAAABBBBCCCCCCD',
            'DDDDEEEBBCFFFFDD', 'DDDDEEEEEFFFFFDD', 'DDDEEEEEEFFFFFFD', 'GGDDEEEEEFFFFFGG',
            'GGGGHHEEIIIIIGGG', 'GGGGHHHHIIIIIGGG', 'GGGHHHHHIIIIIIGG', 'JJGHHHHHKIIIIJJJ',
            'JJJJLLHKKKKKMJJJ', 'JJJLLLLKKKKKMMJJ', 'AAJLLLLLKKKMMMAA', 'AAAALLLLBBCCMMAA']
    tones = {k: [2, 3, 2, 1, 3, 2, 2, 3, 1, 2, 3, 2, 3][i] for i, k in enumerate('ABCDEFGHIJKLM')}
    cells(c, cmap, tones, KB)
    return c


def vulkar_basalt_side():
    """Columns from the side: vertical prisms of uneven width with dark joints and horizontal cooling cracks."""
    c = Canvas(fill=KB[2])
    edges = [0, 4, 7, 11, 14]
    for i, x0 in enumerate(edges):
        x1 = edges[i + 1] if i + 1 < len(edges) else 16
        for x in range(x0, x1):
            t = 3 if x == x0 + 1 else (1 if x == x1 - 1 else 2)
            for y in range(16):
                c.px(x, y, KB[t])
        for y in range(16):
            c.px(x0, y, KB[0])
        crack = (x0 * 7 + 3) % 16
        for x in range(x0 + 1, x1):
            c.px(x, crack, KB[0])
            c.px(x, (crack + 1) % 16, KB[3])
    return c


def vulkar_ash():
    """Dark volcanic ash: soft drift ripples and a sprinkle of glowing ember specks with a dim halo."""
    c = Canvas(fill=ASH[2])
    for y in range(16):
        for x in range(16):
            k = (2 * x + 3 * y) % 9
            if k == 0:
                c.px(x, y, ASH[3])
            elif k == 4:
                c.px(x, y, ASH[1])
    for x, y in ((3, 3), (11, 2), (7, 9), (14, 12), (2, 13)):
        wpx(c, x, y, EMB[3])
        wpx(c, x + 1, y, EMB[1])
        wpx(c, x, y + 1, EMB[0])
    return c


def rhenium_ore():
    """Basalt with heavy silver-white rhenium blebs: rounded, mirror-lit at the upper-left, cold blue-grey shadow."""
    c = vulkar_basalt_side()
    blobs = {'b': ['.43.', '4332', '3321', '.21.'], 's': ['43', '21']}
    for x, y, k in ((2, 2, 'b'), (9, 1, 's'), (11, 6, 'b'), (4, 9, 'b'), (13, 13, 's'), (1, 14, 's'), (8, 13, 's')):
        wgrid(c, blobs[k], {'4': RH[4], '3': RH[3], '2': RH[2], '1': RH[1]}, x, y)
    return c


def emberbloom():
    """Emberbloom: a cup of glowing orange petals with a white-hot heart on a charred black stem."""
    return spr([
        '................',
        '................',
        '....3.....3.....',
        '....43...34.....',
        '.....43.34......',
        '...3.4545.4.3...',
        '....34555543....',
        '.....345543.....',
        '......2332......',
        '.......kk.......',
        '.......k...k....',
        '...k...k..kk....',
        '....kk.k.k......',
        '......kkk.......',
        '.......k........',
        '.......k........',
    ], {'5': EMB[4], '4': EMB[3], '3': EMB[2], '2': EMB[1], 'k': KB[1]})


def cinderbrush():
    """Cinderbrush: a black, twiggy, charred-looking shrub, glowing ember tips on a few of its twigs."""
    return spr([
        '................',
        '..e.......e.....',
        '..k..e...k...e..',
        '...k.k..k...k...',
        '.e..kk.k...k..e.',
        '..k..kkk..k..k..',
        '...k..kk.k..k...',
        '....k..kkk.k....',
        '.e...k.kk.k..e..',
        '..kk..kkkk..k...',
        '....k..kk..k....',
        '.....k.kk.k.....',
        '......kkkk......',
        '.......kk.......',
        '.......kk.......',
        '......kkkk......',
    ], {'e': EMB[3], 'k': hexc('262020')})


def ashcap():
    """Ashcap: three grey fungi of different heights, caps lit at the upper-left with a darker gill line."""
    return spr([
        '................',
        '................',
        '................',
        '.....3443.......',
        '....344432......',
        '....1111111.....',
        '......22..2343..',
        '..343.22.234432.',
        '.34432.2.1111111',
        '.111111.2...22..',
        '...22...2...22..',
        '...22...2...22..',
        '...22...2...22..',
        '...22..22...22..',
        '..1221.1221.221.',
        '................',
    ], {'4': ASC[4], '3': ASC[3], '2': ASC[2], '1': ASC[1]})


def ember_moss():
    """Ember moss (a carpet): dark red cushions dotted with orange glowing spore tips."""
    c = Canvas(fill=hexc('2a0e0a'))
    for x0, y0 in ((0, 0), (5, 1), (10, 0), (2, 5), (8, 6), (13, 5), (0, 10), (5, 11), (11, 11)):
        wgrid(c, ['.211.', '21101', '1101.', '.1...'], {'2': hexc('7a2414'), '1': hexc('4e180e'), '0': EMB[2]}, x0, y0)
    for x, y in ((3, 2), (11, 7), (6, 13)):
        wpx(c, x, y, EMB[4])
    return c


# ============================================================================================ machine
def _tidal_front(on):
    """Tidal Generator front: white panel, a round sea-water window with a three-bladed turbine (blue water; cyan
    glowing flow marks when running), a status strip below."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.0, 4.6, 6.0, lambda x, y, d, s: W[4] if s > 1 else (W[1] if s < -1 else W[2]))
    circle(c, 7.5, 7.0, -1, 4.6, lambda x, y, d, s: WATER[1] if d > 3.5 else WATER[2])
    for a in (0, 120, 240):
        for r in range(1, 4):
            x = 7.5 + r * math.cos(math.radians(a + 20 * r))
            y = 7.0 + r * math.sin(math.radians(a + 20 * r))
            c.px(round(x), round(y), G[3] if r < 3 else G[2])
    c.px(7, 7, G[4])
    c.px(8, 7, G[1])
    if on:
        for x, y in ((4, 5), (11, 9), (5, 10), (10, 4)):
            c.px(x, y, CYN[4])
    c.hline(3, 12, 13, G[1])
    for x in range(4, 12):
        c.px(x, 13, (CYN[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def tidal_generator_front():
    return _tidal_front(False)


def tidal_generator_front_on():
    return _tidal_front(True)


def tidal_generator_side():
    """Side: white panel with louvred water intakes (navy slots) and a teal stripe."""
    c = Canvas(fill=W[3])
    _panel(c)
    for y in (3, 6, 9):
        c.hline(3, 12, y, NV[1])
        c.hline(3, 12, y + 1, W[4])
    c.hline(1, 14, 12, SH_TEAL[2])
    c.hline(1, 14, 13, SH_TEAL[1])
    return c


def tidal_generator_top():
    """Top: graphite cable hatch, a cyan cable socket and four bolts on white."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(4, 4, 11, 11, G[2])
    c.hline(4, 11, 4, G[3])
    c.vline(4, 4, 11, G[3])
    c.hline(4, 11, 11, G[0])
    circle(c, 7.5, 7.5, -1, 1.6, lambda x, y, d, s: CYN[3] if s > 0 else CYN[2])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, G[2])
    return c


# ============================================================================================ items
def sunpod_seeds():
    return spr([
        '................', '................', '................', '................',
        '......ab........', '.....abbc.......', '.....bbcd...ab..', '......cd...abbc.',
        '...ab......bbcd.', '..abbc......cd..', '..bbcd...ab.....', '...cd...abbc....',
        '........bbcd....', '.........cd.....', '................', '................',
    ], {'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': GOLD[0]}, outline=True)


def sunpod():
    return spr([
        '................', '.........l......', '........ll1.....', '.......l1.......',
        '......aab.......', '.....aabbc......', '....aabbbcc.....', '....abbbbcc.....',
        '....bbbbccd.....', '....bbbcccd.....', '.....bcccdd.....', '.....ccccdd.....',
        '......cddd......', '.......dd.......', '................', '................',
    ], {'a': GOLD[4], 'b': GOLD[3], 'c': GOLD[2], 'd': GOLD[1], 'l': LEAF[3], '1': LEAF[1]}, outline=True)


def threadleaf_seeds():
    return spr([
        '................', '................', '................', '................',
        '.......ab.......', '......abbc......', '.......cd....ab.', '............abc.',
        '..ab.........c..', '.abbc...........', '..cd.....ab.....', '........abbc....',
        '.........cd.....', '................', '................', '................',
    ], {'a': THR[4], 'b': THR[3], 'c': THR[2], 'd': THR[1]}, outline=True)


def threadleaf_fibre():
    """A bundle of silver-blue fibres tied in the middle with a gold band, the ends splayed."""
    return spr([
        '................', '..4.3.......3.4.', '...4.3....3.4...', '....4.3..3.4....',
        '.....4.33.4.....', '......4334......', '......4332......', '......YYYY......',
        '......3321......', '......3221......', '.....3.22.1.....', '....3.2..2.1....',
        '...3.2....2.1...', '..3.2......2.1..', '................', '................',
    ], {'4': THR[4], '3': THR[3], '2': THR[2], '1': THR[1], 'Y': GOLD[3]}, outline=True)


def abyssal_nodule():
    return spr([
        '................', '................', '................', '.....abbb.......',
        '....acbbbbd.....', '...acbbbbbdd....', '...abbbbbbddd...', '...bbbbbbdddd...',
        '...bbbbbdddde...', '...bbbbddddee...', '....bbdddeee....', '.....ddeeee.....',
        '................', '................', '................', '................',
    ], {'a': NOD[4], 'c': NOD[3], 'b': NOD[2], 'd': NOD[1], 'e': NOD[0]}, outline=True)


def aether_crystal():
    return spr([
        '................', '..........4.....', '.........434....', '....4....323....',
        '...434...323....', '...323..3221....', '...3221.3221.4..', '...3221.3221434.',
        '....221.221.323.', '....221.221.221.', '.....2112111221.', '.....111111111..',
        '......0000000...', '................', '................', '................',
    ], {'4': CR[4], '3': CR[3], '2': CR[2], '1': CR[1], '0': CR[0]}, outline=True)


def raw_rhenium():
    return spr([
        '................', '................', '......43........', '.....4332.......',
        '....433322......', '...4333222......', '...3332221..43..', '...2222211.4321.',
        '....22111..3321.', '.....111...2211.', '...........111..', '................',
        '................', '................', '................', '................',
    ], {'4': RH[4], '3': RH[3], '2': RH[2], '1': RH[1]}, outline=True)


def rhenium_ingot():
    return spr([
        '................', '................', '................', '................',
        '................', '.....44444443...', '....4333333332..', '...433333333321.',
        '..4333333333221.', '..3222222222211.', '..2111111111110.', '..1000000000000.',
        '................', '................', '................', '................',
    ], {'4': RH[4], '3': RH[3], '2': RH[2], '1': RH[1], '0': RH[0]}, outline=True)


def survey_probe_log():
    """Data slate (survey_records family): a probe silhouette (dish, body, two solar wings) under an orange-white star."""
    return _slate([
        '.......YY.',
        '......YZZY',
        '..c....YY.',
        '.ccc......',
        '..q.......',
        'wwqqqww...',
        'wwqqqww...',
        '..q.q.....',
        '..........',
    ], pal={'Y': GOLD[2], 'Z': GOLD[4], 'q': CY[3], 'c': CY[4], 'w': hexc('2f6cc4')})


# ============================================================================================ tables
CUBE = {   # block -> ('all', tex) | ('bt', (top, side, bottom))
    'viridia_soil': ('bt', ('viridia_soil_top', 'viridia_soil_side', 'viridia_loam')),
    'viridia_loam': ('all', 'viridia_loam'),
    'viridia_stone': ('all', 'viridia_stone'),
    'halcyon_planks': ('all', 'halcyon_planks'),
    'parasol_cap': ('bt', ('parasol_cap_top', 'parasol_cap_side', 'parasol_cap_bottom')),
    'neridia_sand': ('all', 'neridia_sand'),
    'neridia_basalt': ('all', 'neridia_basalt'),
    'reefstone': ('all', 'reefstone'),
    'abyssal_nodules': ('all', 'abyssal_nodules'),
    'methane_seep': ('bt', ('methane_seep_top', 'methane_seep_side', 'neridia_sand')),
    'glowcoral': ('all', 'glowcoral'),
    'skystone': ('all', 'skystone'),
    'aether_turf': ('bt', ('aether_turf_top', 'aether_turf_side', 'skystone')),
    'aether_crystal_ore': ('all', 'aether_crystal_ore'),
    'vulkar_basalt': ('bt', ('vulkar_basalt_top', 'vulkar_basalt_side', 'vulkar_basalt_top')),
    'vulkar_ash': ('all', 'vulkar_ash'),
    'rhenium_ore': ('all', 'rhenium_ore'),
}
CROSS = ['glowfrond', 'sporebell', 'spirecane', 'lantern_kelp', 'tidefan', 'brinebloom', 'windreed', 'skybell',
         'driftvine', 'emberbloom', 'cinderbrush', 'ashcap']
CARPETS = ['aether_moss', 'ember_moss']
CROPS = ['sunpod', 'threadleaf']

BLOCK_TEX = [
    ('viridia_soil_top', viridia_soil_top), ('viridia_soil_side', viridia_soil_side), ('viridia_loam', viridia_loam),
    ('viridia_stone', viridia_stone), ('sporewood_side', sporewood_side), ('sporewood_top', sporewood_top),
    ('halcyon_planks', halcyon_planks), ('parasol_cap_top', parasol_cap_top), ('parasol_cap_bottom', parasol_cap_bottom),
    ('parasol_cap_side', parasol_cap_side), ('glowfrond', glowfrond), ('sporebell', sporebell), ('spirecane', spirecane),
    ('neridia_sand', neridia_sand), ('neridia_basalt', neridia_basalt), ('reefstone', reefstone),
    ('abyssal_nodules', abyssal_nodules), ('methane_seep_top', methane_seep_top), ('methane_seep_side', methane_seep_side),
    ('glowcoral', glowcoral), ('lantern_kelp', lantern_kelp), ('tidefan', tidefan), ('brinebloom', brinebloom),
    ('skystone', skystone), ('aether_turf_top', aether_turf_top), ('aether_turf_side', aether_turf_side),
    ('aether_crystal_ore', aether_crystal_ore), ('windreed', windreed), ('skybell', skybell), ('driftvine', driftvine),
    ('aether_moss', aether_moss),
    ('vulkar_basalt_top', vulkar_basalt_top), ('vulkar_basalt_side', vulkar_basalt_side), ('vulkar_ash', vulkar_ash),
    ('rhenium_ore', rhenium_ore), ('emberbloom', emberbloom), ('cinderbrush', cinderbrush), ('ashcap', ashcap),
    ('ember_moss', ember_moss),
    ('tidal_generator_front', tidal_generator_front), ('tidal_generator_front_on', tidal_generator_front_on),
    ('tidal_generator_side', tidal_generator_side), ('tidal_generator_top', tidal_generator_top),
] + [(f'{k}_crop_stage{s}', (lambda k=k, s=s: crop_stage(k, s))) for k in CROPS for s in range(4)]
CUTOUT_TEX = set(CROSS) | {f'{k}_crop_stage{s}' for k in CROPS for s in range(4)}

ITEM_TEX = [
    ('sunpod_seeds', sunpod_seeds), ('sunpod', sunpod), ('threadleaf_seeds', threadleaf_seeds),
    ('threadleaf_fibre', threadleaf_fibre), ('abyssal_nodule', abyssal_nodule), ('aether_crystal', aether_crystal),
    ('raw_rhenium', raw_rhenium), ('rhenium_ingot', rhenium_ingot), ('survey_probe_log', survey_probe_log),
]

MODELS, STATES, BLOCK_ITEMS = {}, {}, {}


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, parent):
    MODELS[name] = {'parent': parent, 'textures': textures}


def single(block, model_name=None):
    STATES[block] = {'variants': {'': {'model': f'starhaven:block/{model_name or block}'}}}


def build_models():
    for b, (kind, t) in CUBE.items():
        if kind == 'all':
            model(b, {'all': tex(t)}, 'minecraft:block/cube_all')
        else:
            top, side, bottom = t
            model(b, {'top': tex(top), 'side': tex(side), 'bottom': tex(bottom)}, 'minecraft:block/cube_bottom_top')
        single(b)
        BLOCK_ITEMS[b] = ('block', b)
    # sporewood: a log (axis)
    model('sporewood', {'end': tex('sporewood_top'), 'side': tex('sporewood_side')}, 'minecraft:block/cube_column')
    model('sporewood_horizontal', {'end': tex('sporewood_top'), 'side': tex('sporewood_side')},
          'minecraft:block/cube_column_horizontal')
    STATES['sporewood'] = {'variants': {
        'axis=y': {'model': 'starhaven:block/sporewood'},
        'axis=z': {'model': 'starhaven:block/sporewood_horizontal', 'x': 90},
        'axis=x': {'model': 'starhaven:block/sporewood_horizontal', 'x': 90, 'y': 90}}}
    BLOCK_ITEMS['sporewood'] = ('block', 'sporewood')
    for p in CROSS:
        model(p, {'cross': tex(p)}, 'minecraft:block/cross')
        BLOCK_ITEMS[p] = ('flat', p)
        if p == 'spirecane':
            STATES[p] = {'variants': {f'age={a}': {'model': 'starhaven:block/spirecane'} for a in range(16)}}
        else:
            single(p)
    for p in CARPETS:
        model(p, {'wool': tex(p)}, 'minecraft:block/carpet')
        single(p)
        BLOCK_ITEMS[p] = ('block', p)
    for k in CROPS:
        for s in range(4):
            model(f'{k}_crop_stage{s}', {'crop': tex(f'{k}_crop_stage{s}')}, 'minecraft:block/crop')
        STATES[f'{k}_crop'] = {'variants': {f'age={a}': {'model': f'starhaven:block/{k}_crop_stage{[0, 0, 1, 1, 2, 2, 2, 3][a]}'}
                                            for a in range(8)}}
    b = 'tidal_generator'
    model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}, 'minecraft:block/orientable')
    model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}, 'minecraft:block/orientable')
    v = {}
    for lit, suffix in (('false', ''), ('true', '_on')):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            e = {'model': f'starhaven:block/{b}{suffix}'}
            if y:
                e['y'] = y
            v[f'facing={facing},lit={lit}'] = e
    STATES[b] = {'variants': v}
    BLOCK_ITEMS[b] = ('block', b)


def check_models():
    problems = []
    for name, m in MODELS.items():
        for r in m['textures'].values():
            if not os.path.exists(os.path.join(TEX, 'block', r.split('/')[-1] + '.png')):
                problems.append(f'{name}: missing texture {r}')
    for st in STATES.values():
        for e in st['variants'].values():
            if e['model'].split('/')[-1] not in MODELS:
                problems.append(f'blockstate refers to missing model {e["model"]}')
    return problems


# ============================================================================================ contact sheet
WORLDS = [   # title, tagline, texture names, ramps, (plant, soil) pairs
    ('Viridia', 'the reward world: teal moss over violet loam, pale sporewood, parasol caps, glowing undergrowth',
     ['viridia_soil_top', 'viridia_soil_side', 'viridia_loam', 'viridia_stone', 'sporewood_side', 'sporewood_top',
      'halcyon_planks', 'parasol_cap_top', 'parasol_cap_side', 'parasol_cap_bottom'],
     [VS, VL, VST, SW, PL, CAP, VIO, GOLD, CY, MAG, CANE],
     [('glowfrond', 'viridia_soil'), ('sporebell', 'viridia_soil'), ('spirecane', 'viridia_soil'),
      ('sunpod_crop_stage3', 'viridia_soil'), ('threadleaf_crop_stage3', 'viridia_soil'),
      ('sunpod_crop_stage1', 'viridia_soil'), ('threadleaf_crop_stage1', 'viridia_soil')],
     ['viridia_soil', 'viridia_stone', 'halcyon_planks', 'parasol_cap']),
    ('Neridia', 'ocean world: lilac sand, green-black basalt, porous reefstone, nodules, fizzing methane hydrate',
     ['neridia_sand', 'neridia_basalt', 'reefstone', 'abyssal_nodules', 'methane_seep_top', 'methane_seep_side', 'glowcoral'],
     [NS, NB, RF, NOD, HY, GC, KELP, FAN, BRINE],
     [('lantern_kelp', 'neridia_sand'), ('tidefan', 'reefstone'), ('brinebloom', 'neridia_sand')],
     ['neridia_sand', 'abyssal_nodules', 'methane_seep', 'glowcoral']),
    ('Aetheris', 'sky islands: layered lavender skystone, wind-combed turf, light crystals, hanging bells and vines',
     ['skystone', 'aether_turf_top', 'aether_turf_side', 'aether_crystal_ore', 'aether_moss'],
     [SK, TF, CR, REED, BELL, DV],
     [('windreed', 'aether_turf'), ('skybell', None), ('driftvine', None)],
     ['aether_turf', 'skystone', 'aether_crystal_ore']),
    ('Vulkar', 'volcanic: hexagonal basalt columns, ember-flecked ash, silver rhenium; plants that glow by the lava',
     ['vulkar_basalt_top', 'vulkar_basalt_side', 'vulkar_ash', 'rhenium_ore', 'ember_moss'],
     [KB, ASH, EMB, RH, ASC],
     [('emberbloom', 'vulkar_basalt'), ('cinderbrush', 'vulkar_ash'), ('ashcap', 'vulkar_ash')],
     ['vulkar_basalt', 'vulkar_ash', 'rhenium_ore']),
]


def _font(size=14):
    try:
        return ImageFont.load_default(size=size)
    except TypeError:
        return ImageFont.load_default()


def tiled(im, n=4, scale=2):
    w, h = im.size
    out = Image.new('RGBA', (w * n, h * n))
    for i in range(n):
        for j in range(n):
            out.paste(im, (i * w, j * h))
    return out.resize((w * n * scale, h * n * scale), Image.NEAREST)


def on_soil(plant, soil_render, size=96):
    """A plant sprite standing on (or hanging under) a rendered block, for the sheet."""
    img = Image.new('RGBA', (size, size + 40), (0, 0, 0, 0))
    big = plant.resize((64, 64), Image.NEAREST)
    if soil_render is None:     # hanging: a strip of skystone above
        img.paste(Image.new('RGBA', (80, 10), (140, 136, 166, 255)), (8, 0))
        img.alpha_composite(big, (16, 10))
    else:
        s = soil_render.resize((size, size), Image.NEAREST)
        img.alpha_composite(s, (0, 40))
        img.alpha_composite(big, (16, 4))
    return img


def contact_sheet(images, items, renders):
    W_ = 1700
    sheet = Image.new('RGBA', (W_, 4200), (24, 26, 32, 255))
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 5D - the Halcyon system (tools/art/generate_textures_stage5_worlds.py)', fill=(235, 238, 245), font=fb)
    y = 50
    for title, tagline, texs, ramps, plants, blocks in WORLDS:
        d.text((16, y), title, fill=(255, 220, 150), font=fb)
        d.text((140, y + 4), tagline, fill=(200, 205, 215), font=f)
        y += 30
        x = 16
        for r in ramps:      # ramps as swatch strips
            for i, col in enumerate(r):
                d.rectangle([x + i * 10, y, x + i * 10 + 9, y + 9], fill=col)
            x += len(r) * 10 + 8
        y += 18
        x = 16
        for t in texs:
            im = images[t].resize((128, 128), Image.NEAREST)
            sheet.alpha_composite(im, (x, y))
            d.text((x, y + 130), t, fill=(190, 195, 205), font=f)
            x += 140
            if x > W_ - 140:
                x = 16
                y += 152
        y += 152
        x = 16
        for b in blocks:
            r = renders[b]
            sheet.alpha_composite(r, (x, y))
            d.text((x, y + r.size[1]), b, fill=(190, 195, 205), font=f)
            x += r.size[0] + 34
        sheet.alpha_composite(tiled(images[texs[0]]), (x + 10, y))
        d.text((x + 10, y + 130), texs[0] + ' tiled', fill=(190, 195, 205), font=f)
        x += 160
        for p, soil in plants:
            im = on_soil(images[p], renders.get(soil) if soil else None)
            sheet.alpha_composite(im, (x, y))
            d.text((x, y + im.size[1]), p.replace('_crop_stage', ' st.'), fill=(190, 195, 205), font=f)
            x += 110
        y += 190
    d.text((16, y), 'Tidal Generator (off / on) and items', fill=(255, 220, 150), font=fb)
    y += 34
    x = 16
    for name in ('tidal_generator', 'tidal_generator_on'):
        r = renders[name]
        sheet.alpha_composite(r, (x, y))
        x += r.size[0] + 16
    for n, im in items:
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y))
        d.text((x, y + 130), n, fill=(190, 195, 205), font=f)
        x += 140
        if x > W_ - 140:
            x = 16
            y += 160
    y += 170
    # every crop stage in a row
    x = 16
    for k in CROPS:
        for s in range(4):
            sheet.alpha_composite(images[f'{k}_crop_stage{s}'].resize((96, 96), Image.NEAREST), (x, y))
            d.text((x, y + 98), f'{k} {s}', fill=(190, 195, 205), font=f)
            x += 110
    y += 130
    return sheet.crop((0, 0, W_, y))


# ============================================================================================ output
def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {px[3] for px in im.get_flattened_data()}
        if n not in CUTOUT_TEX and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for block, (kind, ref) in BLOCK_ITEMS.items():
        if kind == 'block':
            write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{ref}'})
        else:
            write_json(os.path.join(ASSETS, 'models/item', block + '.json'),
                       {'parent': 'minecraft:item/generated', 'textures': {'layer0': tex(ref)}})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    for p in check_models():
        print('  CHECK', p)
    images = dict(blocks)
    renders = {b: render_model(MODELS[b], images, scale=3) for b in list(CUBE) + ['tidal_generator', 'tidal_generator_on']}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage5_worlds.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'{len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
