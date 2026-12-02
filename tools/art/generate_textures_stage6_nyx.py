#!/usr/bin/env python3
"""Starhaven Stage 6G art: the Nyx system. Terrain, resources and plants of Noctis, Glacius and Umbra, the gravity well
core, the Lumicap Lantern, the Deep Cryo Plant and the Gravimetric Generator, and the Nyx items - textures,
block/item models, blockstates and the review sheet docs/art/contact_sheet_stage6_nyx.png.
(Loot tables and tags: tools/data/generate_stage6_nyx_worlds.py; text: generate_stage6_nyx_data.py.)

Run:  python3 tools/art/generate_textures_stage6_nyx.py      (then tools/art/generate_textures_ores.py for the ores)

Same art direction and toolkit as the Halcyon worlds (light from the top-left; every pixel placed by hand in 16-row
drawings, by a hand-placed feature list or by a deliberate geometric rule; no noise, no recolours). Each world has its
own ramps and pattern language:

  Noctis   indigo moss cushions with cyan glow specks over near-black soil; slate-violet stone in slabs; black gloomwood
           bark with glowing sap seams, violet boards, a crown of dark leaves with gold seed pods; the lumicap's glowing
           cyan cap (spots, glowing gills under it) on a pale fibrous stem; cyan ferns, magenta shadeblooms, blue
           glimmershrooms, violet veilgrass, gold lantern pods, star-shaped starwort; the lamp: gel in a graphite cage
  Glacius  wind-packed rime snow with drift ridges, pale glacial ice with long fracture lines, ink-blue deep ice with
           trapped bubbles, grey rock in blocky strata, faceted rime crystals, warm geothermal rock with orange cracks;
           frostblooms, lichen rosettes, thermal moss
  Umbra    soft dark-violet dust with pocks, near-black stone in folded bands, violet graviton crystals, the gravity
           well core (a glowing ring in folded dark matter); voidblooms, grey thistles, drift moss
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import wpx, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage3 import wgrid  # noqa: E402
from generate_textures_stage4_worlds import cells  # noqa: E402
from generate_textures_stage5_worlds import tiled, on_soil, _font  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)


def ramp(*hs):
    return [hexc(h) for h in hs]


def spr(rows, pal):
    return rows16(rows, pal)


# ============================================================================================ palettes
# -- Noctis
NM = ramp('120c24', '1e1638', '2c2252', '3c3070', '5a4a9a')      # indigo moss
NSO = ramp('0e0a10', '1a141e', '261e2c', '342a3c', '463a50')     # near-black soil
NST = ramp('14121c', '201d2c', '2d2a3d', '3d3a52', '58556e')     # slate-violet stone
GW = ramp('0a0810', '15121f', '211c31', '2e2745', '443a62')      # gloomwood bark
GP = ramp('1e1424', '30203a', '422c50', '56386a', '704a88')      # gloomwood planks
CAN = ramp('0e0a1c', '1a1234', '281c4a', '382a64', '503e8a')     # canopy leaves
LUM = ramp('0a3a44', '127080', '1fb0c0', '6ff0f0', 'd0ffff')     # lumicap glow cyan
LST = ramp('3a3a4a', '6a6e80', '989cae', 'c4c8d6', 'eceef6')     # lumicap stem
GLO = ramp('0a3c40', '138078', '22c0b0', '6ff8e0', 'd8fff8')     # bioluminescent cyan-teal (ferns, specks)
MGT = ramp('3a0c34', '7a1a6a', 'c03aa8', 'f070d8', 'ffc8f4')     # shadebloom magenta
BLU = ramp('0c2450', '1a4a8e', '3080d0', '78c0ff', 'dcf2ff')     # glimmershroom / starwort blue
GLD = ramp('4a2e06', '8e5c10', 'd09426', 'ffc85a', 'fff0b8')     # lantern pods, seed pods
# -- Glacius
SNW = ramp('8ea4b6', 'b0c4d4', 'd0dee8', 'e8f0f6', 'ffffff')     # rime snow
GIC = ramp('3c6e96', '5c94bc', '82b6d8', 'acd4ec', 'e0f2fc')     # glacial ice
DIC = ramp('0a1838', '122a58', '1a3c78', '285294', '4a7cc0')     # deep ice
GRK = ramp('24282e', '3a4048', '535a64', '6e7680', '9aa2ac')     # glacius rock
CRY = ramp('1a4c7a', '3484be', '6cbce8', 'b0e8ff', 'f4ffff')     # rime crystal
GEO = ramp('140e0c', '261a14', '3a281c', '563a26', '7a5236')     # geothermal rock
HOT = ramp('5a1a06', 'a83a10', 'e86a20', 'ffa040', 'ffe08a')     # glowing cracks
LIC = ramp('3a4a4e', '5a7276', '84a0a2', 'b0c8c8', 'dcecec')     # rime lichen
# -- Umbra
REG = ramp('0e0c12', '18161e', '24202c', '322c3c', '463e52')     # regolith
UST = ramp('09070d', '120f18', '1c1724', '282134', '3c324c')     # umbra stone
GRV = ramp('2a0c4a', '4a1c7c', '7a3cc0', 'b07af0', 'ecd4ff')     # graviton violet
THS = ramp('2a2830', '46424e', '66606e', '8a8494', 'b4aebc')     # thistle grey
# -- machines
W, G, CYN, NV = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY


# ============================================================================================ Noctis
def noctis_moss_top():
    """Indigo moss cushions (lit lip upper-left, dark creases) with tiny glowing cyan spore specks."""
    cmap = ['AAAABBBBBCCCCCAA', 'AAAABBBBBCCCCCAA', 'DAAABBBBBBCCCCCD', 'DDDDDBBBEEEECCDD',
            'DDDDDDEEEEEEEFDD', 'GDDDDDEEEEEEFFFG', 'GGGDDHHHEEEFFFFG', 'GGGGHHHHHIIFFFFG',
            'GGGGHHHHHIIIIJJJ', 'KKGGHHHHIIIIIJJJ', 'KKKKKLLLIIIIJJJJ', 'KKKKKLLLLLMMMJJK',
            'AKKKLLLLLMMMMMAA', 'AAKKLLLLMMMMMMAA', 'AAAABBBLMMMMMCAA', 'AAAABBBBBCCCCCAA']
    tones = {k: (3 if k in 'BEHKM' else 2) for k in 'ABCDEFGHIJKLM'}
    c = Canvas()
    cells(c, cmap, tones, NM)
    for x, y in ((3, 2), (12, 4), (7, 8), (1, 11), (14, 10), (9, 13), (5, 5), (11, 15)):
        wpx(c, x, y, GLO[3])
    for x, y in ((6, 1), (13, 8), (2, 14)):
        wpx(c, x, y, GLO[4])
    return c


def noctis_moss_side():
    """Moss draping over the dark soil: a ragged indigo fringe with glowing tips on the longest tufts."""
    c = noctis_soil()
    fringe = [4, 3, 5, 4, 3, 6, 4, 3, 4, 5, 3, 4, 6, 4, 3, 5]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, NM[3] if y == 0 else (NM[2] if y < d - 1 else NM[1]))
        if d >= 6:
            c.px(x, d, GLO[3])
    for x, y in ((2, 1), (10, 2)):
        c.px(x, y, GLO[3])
    return c


def noctis_soil():
    """Near-black soil: crumbs in staggered rows, each lit at the top-left over a dark seat; two violet root threads."""
    c = Canvas(fill=NSO[2])
    for x, y in ((1, 1), (6, 3), (11, 1), (3, 6), (9, 7), (14, 5), (0, 10), (6, 11), (12, 10), (3, 14), (9, 14)):
        wgrid(c, ['ab', 'bd'], {'a': NSO[4], 'b': NSO[3], 'd': NSO[0]}, x, y)
    for x0, y0 in ((4, 8), (12, 12)):
        for k in range(4):
            wpx(c, x0 + k % 2, y0 + k, NM[2])
    return c


def noctis_stone():
    """Slate-violet stone in irregular slabs with a faint violet sheen on the lit lips."""
    cmap = ['AAAAABBBBBBBBAAA', 'AAAAABBBBBBBBAAA', 'AAAAABBBBBBBBBAA', 'CCCCCCBBBBBBDDDD',
            'CCCCCCCCEEEEDDDD', 'CCCCCCCCEEEEDDDD', 'FFFCCCCCEEEEEDDF', 'FFFFFGGGEEEEEHHF',
            'FFFFFGGGGGGHHHHF', 'IIFFFGGGGGGHHHHI', 'IIIIIGGGGGJJJJII', 'IIIIIIKKKKJJJJII',
            'AAAIIIKKKKKJJJAA', 'AAAAAAKKKKKBBBAA', 'AAAAABBBKKKBBBAA', 'AAAAABBBBBBBBAAA']
    tones = {k: 2 for k in 'ABCDEFGHIJK'}
    tones.update({'B': 3, 'E': 1, 'G': 3, 'J': 1})
    c = Canvas()
    cells(c, cmap, tones, NST)
    return c


def gloomwood_log():
    """Black bark in long plates with deep grooves; thin glowing sap seams run up two of the grooves."""
    c = Canvas(fill=GW[2])
    for x in range(16):
        col = [GW[2], GW[3], GW[2], GW[1], GW[2], GW[3], GW[2], GW[0]][x % 8]
        for y in range(16):
            c.px(x, y, col)
    for x0, glow in ((3, True), (11, False), (7, True)):
        for y in range(16):
            x = (x0 + (1 if (y // 4) % 2 else 0)) % 16
            c.px(x, y, GW[0])
            if glow and y % 5 in (1, 2):
                c.px(x, y, GLO[2] if y % 5 == 1 else GLO[1])
    for x, y in ((5, 6), (13, 12), (1, 2)):
        wgrid(c, ['43', '20'], {'4': GW[4], '3': GW[3], '2': GW[1], '0': GW[0]}, x, y)
    return c


def gloomwood_log_top():
    """Cut gloomwood: dark rings around a faintly glowing teal heart, a black rind."""
    c = Canvas(fill=GW[0])
    circle(c, 7.5, 7.5, -1, 7.6, lambda x, y, d, s: GW[1] if d > 6.6 else (GW[3] if int(d) % 2 == 0 else GW[2]))
    circle(c, 7.5, 7.5, -1, 1.8, lambda x, y, d, s: GLO[3] if s > 0 else GLO[2])
    return c


def gloomwood_planks():
    """Deep violet boards: four planks with lit top edges, dark seams, staggered butt joints, a grain line each."""
    c = Canvas(fill=GP[2])
    for row in range(4):
        y0 = row * 4
        c.hline(0, 15, y0, GP[3])
        c.hline(0, 15, y0 + 3, GP[0])
        for x in range(16):
            if (x + row * 3) % 6 < 2:
                c.px(x, y0 + 2, GP[1])
        j = (3, 10, 6, 13)[row]
        for y in range(y0, y0 + 3):
            c.px(j, y, GP[0])
        c.px(j + 1, y0, GP[4])
    return c


def gloomwood_canopy():
    """Dark leaf clusters in overlapping scallops, each lit on its upper-left rim, with gold glowing seed pods."""
    c = Canvas(fill=CAN[1])
    for cx, cy in ((3, 3), (11, 2), (7, 8), (15, 9), (2, 12), (11, 14), (-1, 7)):
        for y in range(-3, 4):
            for x in range(-3, 4):
                d = math.hypot(x, y)
                if d <= 3.2:
                    col = CAN[3] if (x + y) < -2 and d > 2 else (CAN[2] if d < 2.4 else CAN[1])
                    wpx(c, cx + x, cy + y, col)
                elif d <= 3.7:
                    wpx(c, cx + x, cy + y, CAN[0])
    for x, y in ((5, 5), (13, 11), (9, 1), (1, 14)):
        wgrid(c, ['ab', 'bc'], {'a': GLD[4], 'b': GLD[3], 'c': GLD[1]}, x, y)
    return c


def lumicap_top():
    """The cap from above: glowing cyan flesh in broad rings with pale raised spots."""
    c = Canvas(fill=LUM[2])
    for y in range(16):
        for x in range(16):
            k = (x * 2 + y * 3) % 11
            if k == 0:
                c.px(x, y, LUM[1])
            elif k == 1:
                c.px(x, y, LUM[3])
    for x, y, big in ((2, 2, True), (10, 1, False), (6, 7, True), (13, 9, False), (1, 11, False), (9, 12, True)):
        shape = ['.ab.', 'abbc', 'bbcd', '.cd.'] if big else ['ab', 'cd']
        wgrid(c, shape, {'a': LUM[4], 'b': LST[4], 'c': LST[3], 'd': LUM[1]}, x, y)
    return c


def lumicap_side():
    """The cap's rim: glowing cyan, a pale lip rolled under and the glowing gills beneath."""
    c = Canvas(fill=LUM[2])
    for x in range(16):
        c.px(x, 0, LUM[3])
        c.px(x, 1, LUM[3] if x % 5 else LUM[4])
        for y in range(9, 12):
            c.px(x, y, LUM[1])
        c.px(x, 12, LST[3])
        for y in range(13, 16):
            c.px(x, y, LUM[4] if x % 3 == 0 else LUM[2])
    for x, y in ((2, 4), (9, 3), (13, 6), (5, 7)):
        wgrid(c, ['ab', 'cd'], {'a': LUM[4], 'b': LST[4], 'c': LST[3], 'd': LUM[1]}, x, y)
    return c


def lumicap_bottom():
    """The underside: bright gills radiating in pairs."""
    c = Canvas(fill=LUM[1])
    for y in range(16):
        for x in range(16):
            if x % 3 == 0:
                c.px(x, y, LUM[4] if y % 2 == 0 else LUM[3])
            elif x % 3 == 2:
                c.px(x, y, LUM[0])
    return c


def lumicap_stem():
    """Pale fibrous stem: vertical fibres, two twisting strands and cyan spore dust caught in the grooves."""
    c = Canvas(fill=LST[3])
    for x in range(16):
        col = [LST[3], LST[2], LST[3], LST[4], LST[3], LST[2], LST[1], LST[3]][x % 8]
        for y in range(16):
            c.px(x, y, col)
    for x0 in (2, 10):
        for y in range(16):
            c.px((x0 + y // 6) % 16, y, LST[1])
    for x, y in ((6, 4), (13, 10), (3, 13)):
        c.px(x, y, LUM[3])
    return c


def lumicap_stem_top():
    c = Canvas(fill=LST[1])
    circle(c, 7.5, 7.5, -1, 7.6, lambda x, y, d, s: LST[2] if d > 6.6 else (LST[4] if int(d) % 2 == 0 else LST[3]))
    circle(c, 7.5, 7.5, -1, 1.6, lambda x, y, d, s: LUM[3])
    return c


def duskfern():
    """Three curling fern fronds, violet at the base, cyan glowing pinnae and bright crozier tips."""
    return spr([
        '.43..........34.',
        '4..3........3..4',
        '3.2.3......3.2.3',
        '..2..3.43.3..2..',
        '.2....34..3...2.',
        '.2...3.2...3..2.',
        '2...3..2....3..2',
        '...2...2.....2..',
        '..2....1......2.',
        '.1....1.1......1',
        '1....1...1......',
        '....p.....p.....',
        '....p.....p.....',
        '.....p...p......',
        '......p.p.......',
        '.......p........',
    ], {'4': GLO[4], '3': GLO[3], '2': GLO[2], '1': GLO[1], 'p': NM[3]})


def shadebloom():
    """Dark violet star-shaped flowers whose petal edges glow magenta, on dark stems."""
    return spr([
        '................',
        '...4.......4....',
        '..434.....434...',
        '.43134...43134..',
        '..42024...4202..',
        '.43134...43134..',
        '..434.....434...',
        '...4.......4.p..',
        '...p......p..p..',
        '....p....p...p..',
        '....p....p..p...',
        '.....p..p..p....',
        '.....p.p..p.....',
        '......pp.p......',
        '.......pp.......',
        '.......p........',
    ], {'4': MGT[4], '3': MGT[3], '2': MGT[1], '1': MGT[2], '0': GLD[3], 'p': NM[2]})


def glimmershroom():
    """A cluster of three small mushrooms: glowing blue caps with pale spots and white gills, pale stems."""
    return spr([
        '................',
        '................',
        '................',
        '.....3344.......',
        '....334443......',
        '....324423......',
        '....222222..334.',
        '......ss...33443',
        '.334..ss...32223',
        '33443.ss.....ss.',
        '32223.ss.....ss.',
        '.ss...ss.....ss.',
        '.ss...ss.....ss.',
        '.ss..ssss...ssss',
        'ssss............',
        '................',
    ], {'4': BLU[4], '3': BLU[3], '2': BLU[2], 's': LST[3]})


def veilgrass():
    """Tall dark violet blades leaning both ways, a few lit edges."""
    return spr([
        '..3.........3...',
        '..2.....3...2...',
        '..2.....2..2....',
        '...2....2..2..3.',
        '...2...2...2..2.',
        '.3.2...2..2..2..',
        '.2.2...2..2..2..',
        '.2..2..2..2..2..',
        '..2.2..2.2..2...',
        '..2.2...22..2...',
        '..2..2..2..2....',
        '...2.2..2..2....',
        '...2.2..1.1.....',
        '....21..1.1.....',
        '....11...11.....',
        '.....1...1......',
    ], {'3': NM[4], '2': NM[3], '1': NM[1]})


def lantern_pod():
    """A glowing gold seed pod hanging from a dark stalk: ribbed, brightest at the core."""
    return spr([
        '.......p........',
        '.......p........',
        '.......p........',
        '......pp........',
        '.....3333.......',
        '....323343......',
        '....234443......',
        '....234443......',
        '....234443......',
        '....323343......',
        '.....2332.......',
        '......22........',
        '......1.........',
        '................',
        '................',
        '................',
    ], {'4': GLD[4], '3': GLD[3], '2': GLD[2], '1': GLD[1], 'p': GW[3]})


def starwort():
    """An underwater rosette: five-pointed glowing blue-white leaves around a bright heart."""
    return spr([
        '................',
        '................',
        '.......4........',
        '.......3........',
        '......323.......',
        '4.....323.....4.',
        '.33...333...33..',
        '..3332444233....',
        '....3244423.....',
        '...33324423.....',
        '..33..343.33....',
        '.3...33.33..3...',
        '....3.....3.....',
        '...3.......3....',
        '..1.........1...',
        '................',
    ], {'4': BLU[4], '3': BLU[3], '2': BLU[2], '1': BLU[1]})


def lumicap_lantern():
    """Glowing cyan gel in a graphite cage: a lit gel core with brighter bubbles, cage bars and corner caps."""
    c = Canvas(fill=GLO[2])
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            c.px(x, y, GLO[4] if d < 3 else GLO[3] if d < 5.5 else GLO[2])
    for x, y in ((5, 4), (10, 9), (6, 11), (11, 5)):
        c.px(x, y, (240, 255, 255, 255))
    for v in (0, 15):
        c.hline(0, 15, v, G[2])
        c.vline(v, 0, 15, G[2])
    for v in (5, 10):
        c.vline(v, 0, 15, G[1])
        c.hline(0, 15, v, G[1])
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15), (5, 5), (10, 10), (5, 10), (10, 5)):
        c.px(x, y, G[3])
    return c


# ============================================================================================ Glacius
def rime_snow():
    """Wind-packed snow: long shallow drift ridges (lit upper edge, blue shadow under), a few ice glints."""
    c = Canvas(fill=SNW[3])
    ridges = [(0, 2, 9), (6, 5, 10), (2, 9, 8), (9, 12, 7), (12, 1, 6)]
    for x0, y0, n in ridges:
        for k in range(n):
            x, y = x0 + k, y0 + (k // 4)
            wpx(c, x, y, SNW[4])
            wpx(c, x, y + 1, SNW[1])
    for x, y in ((4, 7), (13, 4), (8, 14), (1, 12)):
        wpx(c, x, y, GIC[3])
    return c


def glacial_ice():
    """Pale glacial ice: soft diagonal bands of tone, long fracture lines with a bright edge."""
    c = Canvas(fill=GIC[3])
    for y in range(16):
        for x in range(16):
            band = (x + 2 * y) % 16
            if band < 3:
                c.px(x, y, GIC[4])
            elif band > 11:
                c.px(x, y, GIC[2])
    for pts in (((1, 3), (6, 6), (9, 5)), ((8, 10), (12, 13), (15, 12)), ((3, 12), (4, 15))):
        for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
            n = max(abs(x1 - x0), abs(y1 - y0))
            for k in range(n + 1):
                x, y = round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n)
                wpx(c, x, y, GIC[1])
                wpx(c, x, y - 1, GIC[4])
    return c


def deep_ice():
    """Ink-blue ancient ice: dark depth, lighter compressed layers and strings of trapped bubbles."""
    c = Canvas(fill=DIC[2])
    for y in (2, 7, 12):
        for x in range(16):
            c.px(x, y, DIC[3] if (x + y) % 5 else DIC[4])
            c.px(x, (y + 1) % 16, DIC[1])
    for x, y in ((3, 4), (4, 5), (11, 9), (12, 10), (13, 9), (7, 14), (1, 10), (9, 1)):
        c.px(x, y, (190, 225, 255, 255))
    return c


def glacius_rock():
    """Grey rock in blocky strata: rectangular blocks offset row by row, each lit on top."""
    c = Canvas(fill=GRK[2])
    for row in range(4):
        y0 = row * 4
        c.hline(0, 15, y0, GRK[3])
        c.hline(0, 15, y0 + 3, GRK[0])
        for j in ((2, 9), (5, 13), (0, 7), (4, 11))[row]:
            for y in range(y0, y0 + 3):
                c.px(j, y, GRK[1])
            c.px((j + 1) % 16, y0, GRK[4])
    for x, y in ((6, 1), (12, 6), (2, 10), (9, 14)):
        c.px(x, y, GRK[4])
    return c


def rime_crystal():
    """Faceted ice-blue crystals packed in dark ice: long hexagonal prisms lit on their left faces."""
    c = Canvas(fill=DIC[1])
    prisms = [(1, 2, 13), (5, 0, 15), (9, 3, 11), (12, 1, 14)]
    for x0, y0, y1 in prisms:
        for y in range(y0, y1 + 1):
            c.px(x0, y, CRY[4])
            c.px(x0 + 1, y, CRY[3])
            c.px(x0 + 2, y, CRY[2] if y % 4 else CRY[3])
            if x0 + 3 < 16:
                c.px(x0 + 3, y, CRY[1])
        c.px(x0 + 1, y0, CRY[4])
    for x, y in ((3, 15), (8, 14), (11, 15)):
        c.px(x, y, CRY[0])
    return c


def geothermal_rock():
    """Warm brown-black rock in rounded lumps, split by glowing orange cracks."""
    cmap = ['AAAABBBBBBCCCCAA', 'AAAABBBBBBCCCCAA', 'AAAABBBBBBBCCCCA', 'DDDDDBBBBBEEEEEE',
            'DDDDDDFFFEEEEEEE', 'DDDDDDFFFFEEEEEE', 'GGGDDDFFFFFHHHHH', 'GGGGGIIIFFFHHHHH',
            'GGGGGIIIIIJJJHHH', 'KKKGGIIIIIJJJJJK', 'KKKKKLLLLLJJJJJK', 'KKKKKLLLLLLMMMMK',
            'AAKKKLLLLLMMMMMA', 'AAAAAALLLMMMMMAA', 'AAAABBBBBCCCCCAA', 'AAAABBBBBBCCCCAA']
    tones = {k: (3 if k in 'BFJ' else 2) for k in 'ABCDEFGHIJKLM'}
    c = Canvas()
    cells(c, cmap, tones, GEO)
    for x, y in ((5, 3), (10, 6), (4, 9), (13, 11), (8, 13)):
        c.px(x, y, HOT[3])
        c.px(x + 1, y, HOT[2])
    return c


def frostbloom():
    """A low white-blue flower with six pointed petals and a glowing pale heart, on short grey-green leaves."""
    return spr([
        '................',
        '................',
        '................',
        '.......4........',
        '...4..343..4....',
        '....3.343.3.....',
        '.....33533......',
        '..44335553344...',
        '.....33533......',
        '....3.343.3.....',
        '...4..343..4....',
        '.......l........',
        '....ll.l.ll.....',
        '.....lllll......',
        '......lll.......',
        '................',
    ], {'5': (255, 255, 255, 255), '4': CRY[3], '3': CRY[2], 'l': LIC[2]})


def rime_lichen():
    """Lichen rosettes on the rock: pale cyan-grey rings with darker hearts (a carpet)."""
    c = Canvas()
    for cx, cy, r in ((3, 3, 2.6), (11, 5, 3.2), (6, 11, 3.0), (13, 13, 2.2), (0, 9, 1.8)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    c.px(x, y, LIC[3] if d > r - 1 else (LIC[1] if d < 1 else LIC[2]))
    return c


def thermal_moss():
    """Warm moss by the vents: olive cushions with glowing orange tips (a carpet)."""
    c = Canvas()
    tones = [hexc('2a3a14'), hexc('3e5418'), hexc('5a7420')]
    for cx, cy in ((3, 3), (10, 2), (7, 8), (14, 9), (2, 12), (11, 13)):
        for y in range(-2, 3):
            for x in range(-2, 3):
                if abs(x) + abs(y) <= 3:
                    wpx(c, cx + x, cy + y, tones[2] if x + y < -1 else tones[1] if abs(x) + abs(y) < 3 else tones[0])
        wpx(c, cx, cy - 1, HOT[3])
    return c


# ============================================================================================ Umbra
def umbra_regolith():
    """Soft dark dust with small round pocks (lit lower-right rim like tiny craters) and a few violet glints."""
    c = Canvas(fill=REG[2])
    for y in range(16):
        for x in range(16):
            if (x * 3 + y * 5) % 13 == 0:
                c.px(x, y, REG[3])
            elif (x * 5 + y * 3) % 17 == 0:
                c.px(x, y, REG[1])
    for x, y in ((3, 3), (11, 6), (6, 12), (13, 13)):
        wgrid(c, ['.00.', '0..3', '.33.'], {'0': REG[0], '3': REG[4]}, x, y)
    for x, y in ((8, 2), (1, 9), (14, 1)):
        wpx(c, x, y, GRV[2])
    return c


def umbra_stone():
    """Near-black stone in folded, wavy bands (the gravity that bent it), a violet sheen on the crests."""
    c = Canvas(fill=UST[2])
    for y in range(16):
        for x in range(16):
            w = (y + round(2 * math.sin((x + 0.5) * math.pi / 8))) % 6
            c.px(x, y, [UST[1], UST[2], UST[3], UST[2], UST[1], UST[0]][w])
            if w == 2 and x % 5 == 0:
                c.px(x, y, UST[4])
    return c


def graviton_crystal():
    """Violet crystal points radiating from a dark matrix, lit on their upper-left faces, glowing at the tips."""
    c = Canvas(fill=UST[1])
    for x0, y0, x1, y1 in ((2, 14, 6, 2), (7, 15, 9, 1), (10, 14, 14, 4), (0, 8, 3, 3), (12, 10, 15, 7)):
        n = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(n + 1):
            x, y = round(x0 + (x1 - x0) * k / n), round(y0 + (y1 - y0) * k / n)
            t = k / n
            c.px(x, y, GRV[3] if t < 0.8 else GRV[4])
            c.px(x + 1, y, GRV[2])
            if x - 1 >= 0 and t < 0.6:
                c.px(x - 1, y, GRV[1])
    return c


def gravity_well_core_top():
    """The core seen from above: a glowing violet ring around a black heart, in folded dark matter."""
    c = umbra_stone()
    circle(c, 7.5, 7.5, 3.4, 6.2, lambda x, y, d, s: GRV[4] if 4.4 < d < 5.4 else GRV[3] if s > 0 else GRV[2])
    circle(c, 7.5, 7.5, -1, 3.4, lambda x, y, d, s: (6, 4, 10, 255) if d < 2.2 else GRV[1])
    for x, y in ((7, 7), (8, 8)):
        c.px(x, y, GRV[4])
    return c


def gravity_well_core_side():
    """The side: folded stone with a glowing violet band and rising motes."""
    c = umbra_stone()
    for x in range(16):
        c.px(x, 6, GRV[3])
        c.px(x, 7, GRV[4] if x % 3 else GRV[3])
        c.px(x, 8, GRV[2])
    for x, y in ((3, 3), (11, 2), (7, 1), (13, 4)):
        c.px(x, y, GRV[3])
    return c


def voidbloom():
    """A violet cup flower on a dark stem, its glowing heart sending motes upward."""
    return spr([
        '.......4........',
        '................',
        '.....4....4.....',
        '................',
        '....3......3....',
        '....33....33....',
        '....3233332.....',
        '.....324423.....',
        '......3443......',
        '.......22.......',
        '.......p........',
        '......pp..l.....',
        '.....l.p.ll.....',
        '.....ll.pl......',
        '.......pp.......',
        '.......p........',
    ], {'4': GRV[4], '3': GRV[3], '2': GRV[2], 'p': UST[3], 'l': UST[4]})


def umbral_thistle():
    """A spiny grey thistle: a round spiked head over jagged leaves."""
    return spr([
        '................',
        '......4.4.......',
        '.....43434......',
        '....4333334.....',
        '.....32223......',
        '......323.......',
        '.......2........',
        '..1....2....1...',
        '...1...2...1....',
        '..121..2..121...',
        '...1.1.2.1.1....',
        '.1..121212..1...',
        '..1..12221.1....',
        '...1..121.1.....',
        '......121.......',
        '.......2........',
    ], {'4': THS[4], '3': THS[3], '2': THS[2], '1': THS[1]})


def drift_moss():
    """Faintly glowing magenta-violet moss in loose patches (a carpet)."""
    c = Canvas()
    for cx, cy, r in ((4, 4, 3.0), (12, 3, 2.4), (8, 10, 3.4), (2, 13, 2.0), (14, 12, 2.2)):
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if d <= r:
                    c.px(x, y, GRV[2] if d > r - 1 else GRV[1])
        c.px(int(cx), int(cy), GRV[4])
    return c


# ============================================================================================ machines
def _cryo_front(on):
    """Deep Cryo Plant: white panel, a frosted round chamber window with a crystal on a cold finger (blue, white
    glowing frost lines when running), three coolant gauges below."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 6.5, 4.4, 5.8, lambda x, y, d, s: W[4] if s > 1 else (W[1] if s < -1 else W[2]))
    circle(c, 7.5, 6.5, -1, 4.4, lambda x, y, d, s: DIC[2] if d > 3.4 else DIC[3])
    for y in range(4, 9):
        c.px(7, y, CRY[3] if on else CRY[2])
        c.px(8, y, CRY[2] if on else CRY[1])
    c.px(7, 3, CRY[4])
    if on:
        for x, y in ((4, 5), (11, 7), (5, 9), (10, 4)):
            c.px(x, y, (240, 255, 255, 255))
    for i, x in enumerate((4, 7, 10)):
        c.rect(x, 12, x + 1, 13, G[1])
        c.px(x, 12, (CYN[3] if on else G[3]) if i != 1 else (CRY[3] if on else G[3]))
    return c


def deep_cryo_plant_front():
    return _cryo_front(False)


def deep_cryo_plant_front_on():
    return _cryo_front(True)


def deep_cryo_plant_side():
    """Side: white panel with ice-blue heat-exchange fins and a navy coolant line."""
    c = Canvas(fill=W[3])
    _panel(c)
    for x in range(3, 13, 2):
        c.vline(x, 3, 10, CRY[2])
        c.vline(x + 1, 3, 10, W[4])
    c.hline(2, 13, 12, NV[2])
    c.hline(2, 13, 13, NV[1])
    return c


def deep_cryo_plant_top():
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 2.6, 4.6, lambda x, y, d, s: G[3] if s > 0 else G[1])
    circle(c, 7.5, 7.5, -1, 2.6, lambda x, y, d, s: CRY[3] if s > 0 else CRY[2])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, G[2])
    return c


def _grav_front(on):
    """Gravimetric Generator: graphite casing, a tall window with a proof mass on a violet-lit suspension, a
    level gauge beside it."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3])
    c.vline(0, 0, 15, G[3])
    c.hline(0, 15, 15, G[0])
    c.vline(15, 0, 15, G[0])
    c.rect(3, 2, 9, 13, (10, 8, 16, 255))
    c.hline(3, 9, 2, G[1])
    c.vline(3, 2, 13, G[1])
    for y in range(3, 8):
        c.px(6, y, GRV[3] if on else G[3])
    c.rect(5, 8, 7, 10, GRV[4] if on else G[4])
    c.px(5, 8, (255, 255, 255, 255) if on else G[4])
    if on:
        for x, y in ((4, 4), (8, 6), (4, 11), (8, 12)):
            c.px(x, y, GRV[2])
    for y in range(3, 13):
        c.px(12, y, (GRV[3] if on and y > 6 else G[1]))
    c.px(11, 3, G[3])
    c.px(11, 12, G[3])
    return c


def gravimetric_generator_front():
    return _grav_front(False)


def gravimetric_generator_front_on():
    return _grav_front(True)


def gravimetric_generator_side():
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3])
    c.vline(0, 0, 15, G[3])
    c.hline(0, 15, 15, G[0])
    c.vline(15, 0, 15, G[0])
    for y in (4, 7, 10):
        c.hline(3, 12, y, G[1])
        c.hline(3, 12, y + 1, G[3])
    c.hline(2, 13, 13, GRV[2])
    return c


def gravimetric_generator_top():
    c = Canvas(fill=G[2])
    circle(c, 7.5, 7.5, 3.0, 5.4, lambda x, y, d, s: GRV[3] if 4 < d < 4.8 else G[3] if s > 0 else G[1])
    circle(c, 7.5, 7.5, -1, 3.0, lambda x, y, d, s: G[1])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, G[4])
    return c


# ============================================================================================ items
OUT = hexc('0b0d10')


def lumicap_gel():
    """A glob of glowing cyan gel with bright highlights."""
    return spr([
        '................', '................', '................', '......oooo......',
        '....oo3344oo....', '...o33344443o...', '..o3332445443o..', '..o2333344443o..',
        '..o2233333333o..', '..o1222333332o..', '...o11222222o...', '....oo1111oo....',
        '......oooo......', '................', '................', '................',
    ], {'o': GLO[0], '1': GLO[1], '2': GLO[2], '3': GLO[3], '4': GLO[4], '5': (255, 255, 255, 255)})


def photophore_extract():
    """A small corked vial of glowing magenta-cyan extract."""
    return spr([
        '................', '......cccc......', '......cddc......', '.......oo.......',
        '......o..o......', '.....o....o.....', '....o2...44o....', '...o224333443o..',
        '...o22433344o...', '...o12433343o...', '...o11223332o...', '....o112222o....',
        '.....oooooo.....', '................', '................', '................',
    ], {'o': hexc('6a7a8a'), 'c': hexc('8a5a30'), 'd': hexc('5a3a1a'), '1': MGT[1], '2': MGT[2], '3': GLO[3], '4': GLO[4]})


def biolens():
    """A round grown lens in a dark rim: cyan glass with a bright crescent highlight."""
    c = Canvas()
    circle(c, 7.5, 7.5, 5.0, 6.6, lambda x, y, d, s: GW[4] if s > 1 else GW[2])
    circle(c, 7.5, 7.5, -1, 5.0, lambda x, y, d, s: GLO[4] if (s > 4 and d > 2.8) else (GLO[3] if s > 0 else GLO[2]))
    c.px(6, 5, (255, 255, 255, 255))
    c.outline(OUT, OUT)
    return c


def noctis_specimen():
    """A specimen case: a white box with a glass front, glowing samples inside, a teal label."""
    c = Canvas()
    c.rect(2, 3, 13, 13, W[2])
    c.hline(2, 13, 3, W[4])
    c.rect(4, 5, 11, 10, (12, 18, 26, 255))
    for x, y, col in ((5, 7, GLO[3]), (7, 6, MGT[3]), (9, 8, BLU[3]), (10, 6, GLO[4])):
        c.px(x, y, col)
        c.px(x, y + 1, col)
    c.hline(4, 9, 12, SH_CYAN[2])
    c.outline(OUT, OUT)
    return c


def cryo_crystal():
    """A cluster of three ice-blue crystal points, lit left."""
    return spr([
        '................', '.......4........', '......434.......', '......434..4....',
        '..4...323.434...', '.434..323.323...', '.323..323.323...', '.323.32223323...',
        '.3232222222223..', '..322111112223..', '...2211111122...', '....11111111....',
        '................', '................', '................', '................',
    ], {'4': CRY[4], '3': CRY[3], '2': CRY[2], '1': CRY[1]})


def cryogenic_core():
    """A white capsule with a frosted window: a glowing blue core held in a cold field, graphite end caps."""
    c = Canvas()
    c.rect(4, 2, 11, 13, W[2])
    c.vline(4, 2, 13, W[4])
    c.rect(4, 1, 11, 2, G[2])
    c.rect(4, 13, 11, 14, G[2])
    c.rect(6, 4, 9, 11, DIC[1])
    for y in range(5, 11):
        c.px(7, y, CRY[3])
        c.px(8, y, CRY[2])
    c.px(7, 7, (255, 255, 255, 255))
    c.outline(OUT, OUT)
    return c


def ice_core_sample():
    """A long ice core in a clear tube: layered bands of blue and white, end caps."""
    c = Canvas()
    for k in range(10):
        x, y = 3 + k, 12 - k
        for w in range(3):
            col = [GIC[4], GIC[2], DIC[3], SNW[4]][(k + w) % 4] if w == 1 else GIC[3]
            c.px(x + w - 1, y + w - 1, col)
    c.px(2, 13, G[2])
    c.px(13, 2, G[2])
    c.outline(OUT, OUT)
    return c


def graviton_shard():
    """A long violet shard, lit on the upper-left facet, glowing at its point."""
    return spr([
        '................', '..........44....', '.........434....', '........3433....',
        '.......34332....', '......34332.....', '.....34332......', '....34332.......',
        '...24332........', '..2332..........', '..222...........', '..11............',
        '................', '................', '................', '................',
    ], {'4': GRV[4], '3': GRV[3], '2': GRV[2], '1': GRV[1]})


def graviton_lattice():
    """A square superconducting lattice (graphite and gold) with violet shards set at its nodes."""
    c = Canvas()
    c.rect(2, 2, 13, 13, G[1])
    for v in (2, 7, 8, 13):
        c.hline(2, 13, v, hexc('c9a02a'))
        c.vline(v, 2, 13, hexc('c9a02a'))
    for x, y in ((4, 4), (10, 4), (4, 10), (10, 10)):
        c.rect(x, y, x + 1, y + 1, GRV[3])
        c.px(x, y, GRV[4])
    c.outline(OUT, OUT)
    return c


def gravimeter():
    """A handheld instrument: white casing, a dark dial with a violet needle, a grip."""
    c = Canvas()
    c.rect(3, 2, 12, 10, W[2])
    c.hline(3, 12, 2, W[4])
    circle(c, 7.5, 6.0, -1, 3.2, lambda x, y, d, s: (10, 8, 16, 255))
    for k in range(3):
        c.px(7 + k, 6 - k, GRV[3] if k < 2 else GRV[4])
    c.rect(6, 11, 9, 14, G[2])
    c.vline(6, 11, 14, G[3])
    c.outline(OUT, OUT)
    return c


def gravimetric_log():
    """A data slate: navy casing, a violet waveform on the screen."""
    c = Canvas()
    c.rect(2, 3, 13, 12, NV[2])
    c.hline(2, 13, 3, NV[3])
    c.rect(4, 5, 11, 10, (8, 6, 14, 255))
    for x in range(4, 12):
        y = 7 + round(2 * math.sin((x - 4) * 0.9))
        c.px(x, y, GRV[3])
    c.px(12, 11, SH_CYAN[3])
    c.outline(OUT, OUT)
    return c


# ============================================================================================ registry of outputs
BLOCK_TEX = [(f.__name__, f) for f in (
    noctis_moss_top, noctis_moss_side, noctis_soil, noctis_stone, gloomwood_log, gloomwood_log_top, gloomwood_planks,
    gloomwood_canopy, lumicap_top, lumicap_side, lumicap_bottom, lumicap_stem, lumicap_stem_top, duskfern, shadebloom,
    glimmershroom, veilgrass, lantern_pod, starwort, lumicap_lantern,
    rime_snow, glacial_ice, deep_ice, glacius_rock, rime_crystal, geothermal_rock, frostbloom, rime_lichen, thermal_moss,
    umbra_regolith, umbra_stone, graviton_crystal, gravity_well_core_top, gravity_well_core_side, voidbloom,
    umbral_thistle, drift_moss,
    deep_cryo_plant_front, deep_cryo_plant_front_on, deep_cryo_plant_side, deep_cryo_plant_top,
    gravimetric_generator_front, gravimetric_generator_front_on, gravimetric_generator_side, gravimetric_generator_top)]
ITEM_TEX = [(f.__name__, f) for f in (lumicap_gel, photophore_extract, biolens, noctis_specimen, cryo_crystal,
                                       cryogenic_core, ice_core_sample, graviton_shard, graviton_lattice, gravimeter,
                                       gravimetric_log)]

CUBE = {   # block -> 'all' texture, or (top, side, bottom)
    'noctis_moss': ('noctis_moss_top', 'noctis_moss_side', 'noctis_soil'), 'noctis_soil': 'noctis_soil',
    'noctis_stone': 'noctis_stone', 'gloomwood_planks': 'gloomwood_planks', 'gloomwood_canopy': 'gloomwood_canopy',
    'lumicap': ('lumicap_top', 'lumicap_side', 'lumicap_bottom'), 'lumicap_lantern': 'lumicap_lantern',
    'rime_snow': 'rime_snow', 'glacial_ice': 'glacial_ice', 'deep_ice': 'deep_ice', 'glacius_rock': 'glacius_rock',
    'rime_crystal': 'rime_crystal', 'geothermal_rock': 'geothermal_rock',
    'umbra_regolith': 'umbra_regolith', 'umbra_stone': 'umbra_stone', 'graviton_crystal': 'graviton_crystal',
    'gravity_well_core': ('gravity_well_core_top', 'gravity_well_core_side', 'umbra_stone'),
}
PILLARS = {'gloomwood_log': ('gloomwood_log_top', 'gloomwood_log'), 'lumicap_stem': ('lumicap_stem_top', 'lumicap_stem')}
CROSS = ['duskfern', 'shadebloom', 'glimmershroom', 'veilgrass', 'lantern_pod', 'starwort', 'frostbloom', 'voidbloom',
         'umbral_thistle']
CARPETS = ['rime_lichen', 'thermal_moss', 'drift_moss']
MACHINES = ['deep_cryo_plant', 'gravimetric_generator']
CUTOUT_TEX = set(CROSS) | set(CARPETS)

MODELS, STATES, BLOCK_ITEMS = {}, {}, {}


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, parent):
    MODELS[name] = {'parent': parent, 'textures': textures}


def single(block):
    STATES[block] = {'variants': {'': {'model': f'starhaven:block/{block}'}}}


def build_models():
    for b, t in CUBE.items():
        if isinstance(t, str):
            model(b, {'all': tex(t)}, 'minecraft:block/cube_all')
        else:
            top, side, bottom = t
            model(b, {'top': tex(top), 'side': tex(side), 'bottom': tex(bottom)}, 'minecraft:block/cube_bottom_top')
        single(b)
        BLOCK_ITEMS[b] = ('block', b)
    for b, (end, side) in PILLARS.items():
        model(b, {'end': tex(end), 'side': tex(side)}, 'minecraft:block/cube_column')
        model(b + '_horizontal', {'end': tex(end), 'side': tex(side)}, 'minecraft:block/cube_column_horizontal')
        STATES[b] = {'variants': {
            'axis=y': {'model': f'starhaven:block/{b}'},
            'axis=z': {'model': f'starhaven:block/{b}_horizontal', 'x': 90},
            'axis=x': {'model': f'starhaven:block/{b}_horizontal', 'x': 90, 'y': 90}}}
        BLOCK_ITEMS[b] = ('block', b)
    for p in CROSS:
        model(p, {'cross': tex(p)}, 'minecraft:block/cross')
        single(p)
        BLOCK_ITEMS[p] = ('flat', p)
    for p in CARPETS:
        model(p, {'wool': tex(p)}, 'minecraft:block/carpet')
        single(p)
        BLOCK_ITEMS[p] = ('block', p)
    for b in MACHINES:
        model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}, 'minecraft:block/orientable')
        model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              'minecraft:block/orientable')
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
WORLDS = [   # title, tagline, textures, ramps, (plant, soil), block renders
    ('Noctis', 'the dark world where life makes the light: indigo moss, black gloomwood, glowing lumicaps, cyan ferns',
     ['noctis_moss_top', 'noctis_moss_side', 'noctis_soil', 'noctis_stone', 'gloomwood_log', 'gloomwood_log_top',
      'gloomwood_planks', 'gloomwood_canopy', 'lumicap_top', 'lumicap_side', 'lumicap_bottom', 'lumicap_stem',
      'lumicap_lantern'],
     [NM, NSO, NST, GW, GP, CAN, LUM, LST, GLO, MGT, BLU, GLD],
     [('duskfern', 'noctis_moss'), ('shadebloom', 'noctis_moss'), ('glimmershroom', 'noctis_stone'),
      ('veilgrass', 'noctis_moss'), ('lantern_pod', None), ('starwort', 'noctis_soil')],
     ['noctis_moss', 'noctis_stone', 'gloomwood_log', 'gloomwood_canopy', 'lumicap', 'lumicap_stem', 'lumicap_lantern']),
    ('Glacius', 'the frozen world: wind-packed snow, pale glacial ice, ink-blue deep ice, crystals, warm vent rock',
     ['rime_snow', 'glacial_ice', 'deep_ice', 'glacius_rock', 'rime_crystal', 'geothermal_rock', 'rime_lichen', 'thermal_moss'],
     [SNW, GIC, DIC, GRK, CRY, GEO, HOT, LIC],
     [('frostbloom', 'rime_snow')],
     ['rime_snow', 'glacial_ice', 'deep_ice', 'glacius_rock', 'rime_crystal', 'geothermal_rock']),
    ('Umbra', 'the bent-gravity world: dark pocked dust, folded black stone, violet graviton crystals, the well core',
     ['umbra_regolith', 'umbra_stone', 'graviton_crystal', 'gravity_well_core_top', 'gravity_well_core_side', 'drift_moss'],
     [REG, UST, GRV, THS],
     [('voidbloom', 'umbra_regolith'), ('umbral_thistle', 'umbra_regolith')],
     ['umbra_regolith', 'umbra_stone', 'graviton_crystal', 'gravity_well_core']),
]


def contact_sheet(images, items, renders):
    W_ = 1800
    sheet = Image.new('RGBA', (W_, 4000), (20, 18, 28, 255))
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 6G - the Nyx system (tools/art/generate_textures_stage6_nyx.py)', fill=(235, 238, 245), font=fb)
    y = 50
    for title, tagline, texs, ramps, plants, blocks in WORLDS:
        d.text((16, y), title, fill=(200, 180, 255), font=fb)
        d.text((140, y + 4), tagline, fill=(200, 205, 215), font=f)
        y += 30
        x = 16
        for r in ramps:
            for i, col in enumerate(r):
                d.rectangle([x + i * 10, y, x + i * 10 + 9, y + 9], fill=col)
            x += len(r) * 10 + 8
        y += 18
        x = 16
        for t in texs:
            sheet.alpha_composite(images[t].resize((112, 112), Image.NEAREST), (x, y))
            d.text((x, y + 114), t, fill=(190, 195, 205), font=f)
            x += 126
            if x > W_ - 126:
                x = 16
                y += 136
        y += 136
        x = 16
        for b in blocks:
            r = renders[b]
            sheet.alpha_composite(r, (x, y))
            d.text((x, y + r.size[1]), b, fill=(190, 195, 205), font=f)
            x += r.size[0] + 20
        sheet.alpha_composite(tiled(images[texs[0]]), (x + 10, y))
        d.text((x + 10, y + 130), texs[0] + ' tiled', fill=(190, 195, 205), font=f)
        x += 160
        for p, soil in plants:
            im = on_soil(images[p], renders.get(soil) if soil else None)
            sheet.alpha_composite(im, (x, y))
            d.text((x, y + im.size[1]), p, fill=(190, 195, 205), font=f)
            x += 110
        y += 190
    d.text((16, y), 'Deep Cryo Plant and Gravimetric Generator (off / on), and the Nyx items', fill=(200, 180, 255), font=fb)
    y += 34
    x = 16
    for name in ('deep_cryo_plant', 'deep_cryo_plant_on', 'gravimetric_generator', 'gravimetric_generator_on'):
        r = renders[name]
        sheet.alpha_composite(r, (x, y))
        x += r.size[0] + 12
    y += 120
    x = 16
    for n, im in items:
        sheet.alpha_composite(im.resize((112, 112), Image.NEAREST), (x, y))
        d.text((x, y + 114), n, fill=(190, 195, 205), font=f)
        x += 126
        if x > W_ - 126:
            x = 16
            y += 140
    y += 150
    return sheet.crop((0, 0, W_, y))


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
    renders = {b: render_model(MODELS[b], images, scale=3) for b in
               list(CUBE) + MACHINES + [m + '_on' for m in MACHINES]}
    for b, (end, side) in PILLARS.items():     # the sheet's renderer knows cube_bottom_top, not cube_column
        renders[b] = render_model({'parent': 'minecraft:block/cube_bottom_top',
                                   'textures': {'top': tex(end), 'side': tex(side), 'bottom': tex(end)}}, images, scale=3)
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_nyx.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'{len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
