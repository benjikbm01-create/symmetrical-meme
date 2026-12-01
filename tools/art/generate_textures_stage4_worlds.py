#!/usr/bin/env python3
"""Starhaven Stage 4 art (the new destinations): terrain and resource blocks of Mercury, Venus, the asteroid belt,
Europa (ice shell and ocean floor), Saturn's rings, Titan and Enceladus; the asteroid drill and the methane
harvester; the Stage 4 materials, research samples, suit/habitat modules and ship upgrades - textures, block/item
models, blockstates, block loot tables and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage4_worlds.py      (the one entry point for this art)

Writes
  * src/main/resources/assets/starhaven/textures/{block,item}/*.png      (16x16 sprites)
  * src/main/resources/assets/starhaven/{models/block,models/item,blockstates}/*.json  (the ids below)
  * src/main/resources/data/starhaven/loot_table/blocks/*.json          (block drops, same format as Stage 3)
  * docs/art/contact_sheet_stage4_worlds.png   (one band per world: its ramps, every texture at 8x with a tiled patch,
    a cut through the ground and model renders, next to the Moon and Mars for comparison; then the machines next to
    the Stage 3 machines and every item at 8x with inventory-slot previews)

Identifiers and looks follow docs/STAGE4_CONTENT.md (the oxygen blocks of the same stage are drawn by
generate_textures_stage4.py). Same art direction and toolkit as the earlier generators (palettes and helpers are
imported): light from the top-left; every pixel placed by hand (``rows16``/``grid``/``wgrid`` rows), by a hand-placed
list of features, or by a deliberate geometric rule. No random noise and no recolours: each world has its own ramps
and its own pattern language, so it reads as its own place:

  Mercury   charcoal-brown dust and faceted crust, pocked with tiny craters; bright blue-white flaking hollows
  Venus     dark baked rust soil in mud-crack polygons, cool black basalt split by glowing cracks, sulfur yellow
  Belt      near-black carbonaceous rock with round chondrules against bright etched iron-nickel
  Europa    cream ice crossed by red-brown double-ridge lineae; a dark blue-grey ocean floor with orange vents
  Saturn    clean white-blue ice chunks cut by crisp facet lines
  Titan     dark orange-brown rippled organic sand, amber-black methane, grey ice pebbles and dark glassy ice
  Enceladus the brightest white in the mod and deep blue fissure ice
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, GOLD, COPPER, VIOLET, KAPTON,  # noqa: E402
                      SH_WHITE, SH_GREY, SH_GRAPH, SH_ORANGE, SH_NAVY, SH_CYAN, SH_GREEN, SH_TITAN, WATER,
                      SAFETY)
import generate_textures as g1  # noqa: E402
import generate_textures_stage2 as g2  # noqa: E402
import generate_textures_stage3 as g3  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW, wpx, planes, crack, _panel, _path  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage3 import wgrid, wpoly  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
DATA = os.path.join(ROOT, 'src/main/resources/data')

W, G, O, N, CY, TI = SH_WHITE, SH_GRAPH, SH_ORANGE, SH_NAVY, SH_CYAN, SH_TITAN
X = g2.X


def ramp(*hs):
    return [hexc(h) for h in hs]


# ============================================================================================ palettes
# Ramps: [outline/darkest, dark, mid, light, highlight]. One job per ramp, one set of ramps per world.
# -- Mercury
HG = ramp('151312', '211e1c', '2c2825', '39342f', '4a443d')         # charcoal regolith dust (top)
HG_PACK = ramp('2a2622', '3b3530', '4a433c', '5a5148', '6c6157')    # compacted regolith (lighter, browner)
HG_GRAIN = ramp('3d342c', '54483d', '6c5e50', '857665', '9e8f7c')   # brown-grey grains
HGR = ramp('171514', '25211f', '332e2a', '443d38', '5a514a')        # crystalline crust
FLECK = ramp('5e6670', '8e98a4', 'c2cad4', 'e6ecf2', 'ffffff')      # metallic flecks in the crust
HOL = ramp('557796', '86aacb', 'b6d3ea', 'd9ebf8', 'f5fbff')        # hollows: bright pale blue-white flakes
IRID = [hexc('c7b8f2'), hexc('a9ece2'), hexc('f2c8e8')]             # iridescent flake edges (violet, teal, rose)
IG = ramp('060a08', '0f1a14', '19291f', '25402e', '3d6249')         # impact glass (black-green)
IG_HL = [hexc('7fb592'), hexc('c4f0d0')]                            # glass bead highlights
# -- Venus
VS = ramp('1f0c06', '36160b', '4a2011', '5e2b17', '763920')         # baked rust soil
OCHRE = [hexc('8a5f22'), hexc('b0822e'), hexc('cfa246')]            # ochre flecks
VB = ramp('0a0a0c', '141416', '1d1d20', '28282c', '36363b')         # cool grey-black basalt
LAVA = [hexc('5c180c'), hexc('a8341a'), hexc('e8682c'), hexc('ffad42'), hexc('ffe08a')]   # crack glow, dark->hot
SU = ramp('5a4006', '967010', 'cfa61a', 'eed238', 'fff27e')         # sulfur crystal
SU_OCHRE = [hexc('7a5014'), hexc('a2701e'), hexc('bf8a26')]         # ochre shading in the sulfur
SU_TIP = hexc('fffcd8')
VT_TAN = ramp('34281c', '554330', '75604a', '957e62', 'b39c7c')     # tessera ridges (tan)
VT_GREY = ramp('262528', '403f44', '59585e', '737178', '8f8d94')    # tessera ridges (grey)
# -- Asteroid belt
AR = ramp('070606', '0e0d0c', '171514', '201e1c', '2c2926')         # carbonaceous rock
CHON = ramp('34302c', '4f4a43', '6c665c', '8c8578', 'aaa292')       # chondrules
CAI = hexc('c2bba8')                                                # pale inclusion
MT = ramp('24282d', '434950', '646b74', '878f98', 'b4bbc3')         # iron-nickel
IRI = ramp('3a3352', '7c7598', 'bdb8d6', 'e8e5f6', 'ffffff')        # iridium nuggets
IRI_V = [hexc('9a84e0'), hexc('c4b2f6')]                             # violet sheen
AI = ramp('25303a', '3c4a57', '596c7b', '7d909f', 'a6b8c5')         # dirty asteroid ice
AI_DUST = ramp('171513', '24211e', '332f2a', '45403a', '57514a')    # dust layers
# -- Europa
EI = ramp('948a78', 'bfb5a1', 'd9d0bd', 'e9e3d4', 'f8f5ec')         # cream-white ice
EI_TAN = [hexc('b89a72'), hexc('c9b08c'), hexc('d8c4a4')]           # faint tan streaks
EC = ramp('7a5a48', 'a88a74', 'c8ae98', 'dccab8', 'eee2d4')         # chaos ice (pinkish cream)
LIN = ramp('4a2014', '6e3020', '8e4228', 'a85a36', 'c27c52')        # red-brown lineae
EF = ramp('bdbab2', 'dcd9d1', 'ecebe6', 'f6f5f1', 'ffffff')         # europa frost (cream-neutral white)
ESI = ramp('0b1015', '131a21', '1b252e', '25313d', '33414e')        # ocean-floor silt (dark blue-grey)
SPECK = [hexc('71808e'), hexc('a3b0bb'), hexc('cfd8de')]            # pale specks in the silt
VR = ramp('060607', '0d0d0f', '151518', '1f1f23', '2b2b30')         # vent rock (black, porous)
CRUST = [hexc('7a3412'), hexc('c25e1c'), hexc('e79a2e'), hexc('f6cf52'), hexc('fff0a8')]  # mineral crust
CORE = [hexc('8a2a12'), hexc('e0602a'), hexc('ff9a30'), hexc('ffd060'), hexc('fff6c8')]   # vent core glow
# -- Saturn orbit
RI = ramp('4f84b8', '8ebde4', 'c4e2f6', 'e4f3fd', 'ffffff')         # ring ice
# -- Titan
TS = ramp('1d0d04', '311708', '44210c', '582c12', '6e3a18')         # tholin sand
TS_GRAIN = [hexc('8a4c1c'), hexc('a8642a')]                         # amber grains
TB = ramp('0d131a', '161f29', '202c39', '2d3c4c', '425569')         # titan bedrock ice
TB_GLINT = [hexc('7f97b0'), hexc('b9cde0')]
TPM = ramp('140b05', '22140a', '30200f', '3e2a16', '4c341c')        # pebble matrix (dark brown)
PEB = ramp('3b3b3a', '666562', '908c84', 'b6b0a3', 'd8d1c2')        # ice pebbles (grey, haze-warmed)
LM = [(16, 9, 3, 222), (26, 15, 6, 222), (38, 23, 10, 222), (60, 38, 15, 222), (104, 68, 26, 226),
      (176, 124, 56, 230), (226, 182, 104, 236)]                    # liquid methane (amber-black, translucent)
# -- Enceladus
ENS = ramp('9bb9d6', 'c9def0', 'e9f3fc', 'f7fbff', 'ffffff')        # enceladus snow (brightest white)
ENI = ramp('4a7fb6', '86b4df', 'b6d7f2', 'daecfa', 'f8fcff')        # enceladus glassy ice
TG = ramp('071430', '0e2656', '173d82', '2558aa', '4a82cf')         # tiger-stripe fissure ice
TG_RIDGE = [hexc('6a9ede'), hexc('9cc4f0')]
VENT_DARK = [hexc('02050d'), hexc('050c1c'), hexc('0a1630')]
# -- items and machines
AMB = ramp('3a1d05', '7a420c', 'c27818', 'eaa83a', 'ffd88a')        # amber (methane, sight glass)
CERD = ramp('16130f', '28231e', '3c352d', '554b40', '76695a')       # dark pressure ceramic
CREAM = ramp('6e6048', 'a89676', 'cdbb98', 'e2d4b4', 'f4ead2')      # dark-cream ceramic
LEAD = ramp('1e2226', '3a4046', '565d64', '737a81', '959ca2')       # lead-grey slabs
DTI = ramp('10151c', '222b36', '36424f', '505e6d', '7d8b9a')        # dark titanium
K = hexc('15171b')                                                  # hazard black


def wcircle(c, cx, cy, r0, r1, fn):
    """circle() on a tileable canvas: the disc may cross the tile edges. fn(x, y, d, s) as in circle()."""
    for y in range(c.h):
        for x in range(c.w):
            for ox in (-16, 0, 16):
                for oy in (-16, 0, 16):
                    dx, dy = x - cx + ox, y - cy + oy
                    d = math.hypot(dx, dy)
                    if r0 < d <= r1:
                        col = fn(x, y, d, -dx - dy)
                        if col is not None:
                            c.px(x, y, col)


def cells(c, cmap, tones, ramp_, joint=0, lip=1):
    """Polygonal cells from a hand-drawn letter map (wrapping): joints where the right/lower neighbour belongs to
    another cell, a lit lip where the upper/left neighbour does."""
    for y in range(16):
        for x in range(16):
            k = cmap[y][x]
            up, left = cmap[(y - 1) % 16][x], cmap[y][(x - 1) % 16]
            down, right = cmap[(y + 1) % 16][x], cmap[y][(x + 1) % 16]
            t = tones[k]
            if down != k or right != k:
                col = ramp_[joint]
            elif up != k or left != k:
                col = ramp_[min(4, t + lip)]
            else:
                col = ramp_[t]
            c.px(x, y, col)


def dots(c, pts, col):
    for x, y in pts:
        wpx(c, x, y, col)


def glow_crack(c, pts, hot=True):
    """Thin glowing fissure: a 1 px core along the path (hot: orange with a yellow pixel every third step; dim: deep
    orange-red) and a dark-red glow rim on the pixel below."""
    path = _path(*pts)
    for x, y in path:
        if (x, y + 1) not in path:
            wpx(c, x, y + 1, LAVA[0])
    for k, (x, y) in enumerate(path):
        wpx(c, x, y, (LAVA[3] if k % 3 == 1 else LAVA[2]) if hot else (LAVA[2] if k % 4 == 2 else LAVA[1]))


# ============================================================================================ Mercury


def _crater(c, x, y, kind, R):
    """Tiny impact crater on a dust ramp R: raised rim lit on the upper-left, shadowed inside under the lit rim and a
    lit inner wall on the lower-right."""
    shapes = {
        'big': ['.rrr.', 'rssfh', 'rsffh', 'rffhh', '.hhd.'],
        'mid': ['.rr.', 'rsfh', 'rffh', '.hd.'],
        'pit': ['rs', 'fh'],
    }
    wgrid(c, shapes[kind], {'r': R[4], 's': R[0], 'f': R[1], 'h': R[3], 'd': R[1]}, x, y)


def mercury_regolith_top():
    """Charcoal dust, the darkest ground of the inner planets: two faintly darker drifts, tiny craters of three sizes
    (raised lit rim, shadowed bowl) and a scatter of brown-grey grains, each lit with a shadow below-right."""
    c = Canvas(fill=HG[2])
    soft = blend(HG[2], HG[1], 0.5)
    wpoly(c, [(9, 1), (14, 0.5), (16.5, 3), (13, 4.5), (9.5, 3.5)], soft)
    wpoly(c, [(0.5, 9), (5, 8.5), (6, 11), (2, 12.5)], soft)
    _crater(c, 3, 2, 'mid', HG)
    _crater(c, 10, 9, 'big', HG)
    _crater(c, 13, 3, 'pit', HG)
    _crater(c, 2, 13, 'pit', HG)
    for x, y in ((8, 2), (6, 6), (1, 7), (14, 7), (7, 12), (12, 15), (5, 15), (15, 12)):
        wpx(c, x, y, HG_GRAIN[3])
        wpx(c, x + 1, y + 1, HG[0])
    dots(c, ((10, 5), (4, 9), (13, 13), (0, 4), (8, 15), (6, 1)), HG_GRAIN[2])
    return c


def mercury_regolith_side():
    """Regolith from the side: a thin charcoal dust skin (with a soft uneven lower edge) over a lighter brown-grey
    compacted layer, fine compaction lines and a few buried grains."""
    c = Canvas(fill=HG_PACK[2])
    lo = blend(HG_PACK[2], HG_PACK[1], 0.6)
    hi = blend(HG_PACK[2], HG_PACK[3], 0.6)
    for y0, ph, col in ((6, 2, hi), (7, 2, lo), (11, 9, hi), (12, 9, lo)):
        for x in range(16):
            wpx(c, x, y0 + (1 if (x + ph) % 16 in (3, 4, 5, 6, 12, 13) else 0), col)
    skin = [2, 2, 3, 3, 2, 2, 2, 3, 2, 2, 3, 3, 3, 2, 2, 2]
    for x in range(16):
        for y in range(skin[x]):
            c.px(x, y, HG[3] if y == 0 else HG[2])
        c.px(x, skin[x], HG[1])
    for x, y in ((3, 4), (12, 5), (7, 9), (1, 13), (10, 14), (14, 10)):
        c.px(x, y, HG_GRAIN[4]); c.px(x + 1, y, HG_GRAIN[2]); c.px(x + 1, y + 1, HG_PACK[0])
    dots(c, ((6, 4), (9, 7), (4, 10), (13, 13), (0, 8)), HG_GRAIN[3])
    return c


def mercury_regolith_bottom():
    """Underside: the compacted layer alone."""
    c = Canvas(fill=HG_PACK[2])
    hi = blend(HG_PACK[2], HG_PACK[3], 0.6)
    wpoly(c, [(2, 2), (7, 1.5), (8, 3.5), (3, 4)], hi)
    wpoly(c, [(9, 10), (14, 9.5), (15, 12), (10, 12)], hi)
    for x, y in ((11, 3), (3, 9), (8, 14)):
        c.px(x, y, HG_GRAIN[4]); c.px(x + 1, y + 1, HG_PACK[0])
    return c


HGR_PLANES = [   # small, sharp crystalline facets (triangles and narrow wedges)
    (3, [(0.5, 0.5), (6, 0.5), (2, 5)]),
    (1, [(7, 0), (11, 0), (9, 4)]),
    (3, [(11.5, 1), (16.5, 1), (16.5, 5.5)]),
    (4, [(3, 7), (8, 5.5), (6.5, 10)]),
    (1, [(9, 6), (13, 7), (10.5, 9.5)]),
    (3, [(12, 10), (16.5, 8), (15.5, 13.5)]),
    (3, [(1, 11), (5.5, 12), (2.5, 15.5)]),
    (1, [(7, 12), (11.5, 12.5), (8, 16)]),
]


def mercury_rock():
    """Mercury crust: dark grey-brown stone cut into small sharp crystalline facets (raised faces lit along their
    upper-left edge, sunken ones shadowed), two hairline fractures and a few metallic flecks - two of them glinting
    white, the rest dull steel."""
    c = planes(HGR, 2, HGR_PLANES)
    crack(c, [(13, 4), (12, 6), (12, 8)], HGR)
    crack(c, [(5, 2), (6, 4)], HGR)
    for x, y in ((10, 3), (3, 13)):
        c.px(x, y, FLECK[4]); c.px(x + 1, y, FLECK[2]); c.px(x, y + 1, FLECK[0])
    for x, y in ((4, 3), (14, 11), (9, 14)):
        c.px(x, y, FLECK[1])
    return c


HOL_PLANES = [   # small crust flakes (tone 3/4, raised and curled at their lit edge) round charcoal pits (tone 0)
    (3, [(0.5, 0.5), (4.5, 0), (5, 3), (1, 3.5)]),
    (4, [(6, 1), (10, 0.5), (10.5, 3.5), (6.5, 4)]),
    (3, [(11.5, 0), (15.5, 1), (15, 4), (12, 4.5)]),
    (0, [(5.5, 4.5), (8.5, 4.5), (8, 6.5), (5.5, 6.5)]),
    (4, [(1, 5), (5, 5.5), (4.5, 8.5), (0.5, 8)]),
    (3, [(9, 5.5), (12.5, 6), (12, 9), (8.5, 9)]),
    (0, [(13, 6.5), (16, 7), (15.5, 9), (13, 9)]),
    (3, [(3, 10), (7, 9.5), (7.5, 13), (2.5, 13)]),
    (4, [(9, 10.5), (13, 10), (13.5, 13.5), (9.5, 13.5)]),
    (0, [(-0.5, 13.5), (2, 13.5), (2, 15.5), (-0.5, 15.5)]),
    (3, [(4, 14), (8, 14.5), (8, 16.5), (4.5, 16.5)]),
    (4, [(14, 11), (17, 11.5), (16.5, 14), (14.5, 14)]),
]


def mercury_hollows():
    """Mercury's hollows: a bright pale blue-white crust breaking into small curled flakes (each raised and lit along
    its upper-left lip, casting a 1 px shadow) round shallow charcoal pits where the crust has sublimated away, with
    iridescent violet/teal/rose pixels on a few flake lips."""
    c = planes(HOL, 2, HOL_PLANES)
    for y in range(16):
        for x in range(16):
            if c.get(x, y) == HOL[0]:
                c.px(x, y, HG[2])
    for (_, poly) in [p for p in HOL_PLANES if p[0] == 0]:
        x = int(min(px for px, _ in poly) + 0.5) % 16
        y = int(min(py for _, py in poly) + 0.5) % 16
        c.px(x, y, HG[0]); c.px((x + 1) % 16, y, HG[1])
    for x, y, k in ((1, 0, 0), (7, 1, 1), (12, 0, 2), (2, 5, 1), (10, 6, 0), (4, 10, 2), (10, 11, 1), (15, 11, 0)):
        c.px(x, y, IRID[k])
    return c


def impact_glass():
    """Impact melt: black-green glass with slow flow bands (darker and lighter streaks that curve across the tile)
    holding rounded glass beads, each with a bright highlight pixel at the upper left and a dark rim below."""
    c = Canvas(fill=IG[1])
    for y0, ph, col in ((3, 0, IG[2]), (8, 5, IG[0]), (12, 10, IG[2])):
        for x in range(16):
            y = y0 + round(1.3 * math.sin(2 * math.pi * (x + ph) / 16))
            wpx(c, x, y, col)
            if col == IG[2]:
                wpx(c, x, y + 1, blend(IG[1], IG[2], 0.5))
    for x0, x1, y in ((2, 6, 1), (9, 12, 10)):              # long glassy sheen
        for x in range(x0, x1 + 1):
            wpx(c, x, y, IG[3])
    beads = {'b3': ['.hm.', 'hmmd', 'mmd0', '.d0.'], 'b2': ['hm', 'm0'], 'b1': ['h']}
    pal = {'h': IG_HL[1], 'm': IG[3], 'd': IG[2], '0': IG[0]}
    for kind, x, y in (('b3', 4, 4), ('b2', 11, 2), ('b3', 11, 12), ('b2', 2, 11), ('b1', 8, 7), ('b2', 14, 7),
                       ('b1', 6, 14), ('b1', 1, 7)):
        wgrid(c, beads[kind], pal, x, y)
    dots(c, ((13, 5), (8, 1)), IG_HL[0])
    return c


# ============================================================================================ Venus

V_CELLS = [   # mud-crack polygons (letters = plates)
    'AAAAAABBBBBCCCCA',
    'AAAAAABBBBBCCCCA',
    'AAAAABBBBBBCCCCC',
    'DDAAABBBBBEECCCC',
    'DDDDDBBBBEEEEECC',
    'DDDDDDFFFEEEEEEG',
    'DDDDDFFFFEEEEEGG',
    'HDDDDFFFFFEEEGGG',
    'HHHDFFFFFFIIIGGG',
    'HHHHJJFFFIIIIGGG',
    'HHHHJJJJIIIIIKGH',
    'HHHJJJJJIIIIKKKH',
    'LLLJJJJJMMMMKKKL',
    'LLLLJJJMMMMMKKKL',
    'ALLLLLMMMMMMCKKL',
    'AALLLLMMMMMCCCCA',
]


def venus_regolith_top():
    """Baked Venus soil from above: dark rust-brown plates split by thin dark mud cracks, each plate lit along its
    upper-left edge; ochre flecks of sulfate on a few plates."""
    c = Canvas()
    tones = {k: (3 if k in 'BFJK' else 2) for k in 'ABCDEFGHIJKLM'}
    cells(c, V_CELLS, tones, VS)
    for x, y, k in ((2, 1, 2), (8, 2, 1), (13, 2, 1), (3, 5, 1), (11, 5, 2), (7, 7, 0), (14, 8, 1), (1, 9, 1),
                    (10, 9, 2), (5, 11, 1), (13, 12, 0), (9, 13, 1), (2, 13, 2)):
        c.px(x, y, OCHRE[k])
    return c


def venus_regolith_side():
    """Soil from the side: a hard baked crust (two rows, lit lip, with a crack running down into it) over dark
    rust soil with ochre flecks and one faint wavy layer."""
    c = Canvas(fill=VS[2])
    for x in range(16):
        c.px(x, 0, VS[4]); c.px(x, 1, VS[3]); c.px(x, 2, VS[1])
    for x, y in ((4, 0), (4, 1), (5, 2), (5, 3), (11, 0), (11, 1), (11, 2)):
        c.px(x, y, VS[0])
    lo = blend(VS[2], VS[1], 0.6)
    for x in range(16):
        y = 9 + (1 if (x + 3) % 16 in (2, 3, 4, 5, 9, 10) else 0)
        c.px(x, y, lo); c.px(x, y - 1, blend(VS[2], VS[3], 0.5))
    for x, y, k in ((2, 5, 1), (9, 4, 2), (13, 6, 1), (6, 8, 1), (1, 12, 2), (10, 12, 1), (14, 14, 1), (5, 14, 0)):
        c.px(x, y, OCHRE[k])
    return c


def venus_regolith_bottom():
    c = Canvas(fill=VS[2])
    for x, y, k in ((3, 3, 1), (11, 4, 0), (7, 9, 1), (13, 12, 1), (2, 13, 0)):
        c.px(x, y, OCHRE[k])
    wpoly(c, [(5, 5), (10, 5.5), (9, 7.5), (5.5, 7)], blend(VS[2], VS[1], 0.6))
    return c


VB_PLANES = [
    (3, [(0.5, 0.5), (7, 0.5), (6, 5), (0.5, 5.5)]),
    (1, [(10, 2), (15, 1.5), (14.5, 5.5), (10.5, 6)]),
    (3, [(9, 11), (15, 10.5), (15.5, 15), (9.5, 15.5)]),
]


def venus_basalt():
    """Venus basalt: cool grey-black blocky stone (a few low raised and sunken blocks) split by one thin glowing
    fissure that crosses the block - orange with hotter yellow points and a dark red glow rim - and a dimmer branch."""
    c = planes(VB, 2, VB_PLANES)
    glow_crack(c, [(0, 8), (3, 8), (5, 7), (8, 7), (10, 9), (13, 9), (16, 8)])
    glow_crack(c, [(8, 7), (9, 5), (11, 3)], hot=False)
    glow_crack(c, [(3, 13), (5, 14)], hot=False)
    return c


SU_PLANES = [   # sulfur crystal faces (sharp triangles and rhombs)
    (4, [(0.5, 0.5), (5, 0.5), (2, 4.5)]),
    (3, [(5.5, 1), (10.5, 0.5), (8, 5)]),
    (1, [(11, 0.5), (16.5, 2), (13, 4.5)]),
    (3, [(2, 6), (6.5, 5), (5.5, 9.5), (1.5, 9)]),
    (4, [(8, 6), (12.5, 5.5), (10, 10)]),
    (3, [(12.5, 7), (16.5, 6.5), (16, 11), (13, 11.5)]),
    (1, [(6.5, 10.5), (9.5, 10), (8, 12.5)]),
    (4, [(0.5, 11), (5, 11.5), (3, 15.5)]),
    (3, [(9.5, 12), (14.5, 12.5), (12, 16.5)]),
]


def sulfur_crust():
    """Bright sulfur-yellow crystalline crust: raised crystal faces lit along their upper-left edges, ochre in the
    sunken faces and joints, a few white-yellow crystal tips."""
    c = planes(SU, 2, SU_PLANES)
    for y in range(16):
        for x in range(16):
            if c.get(x, y) == SU[0]:
                c.px(x, y, SU_OCHRE[0])
            elif c.get(x, y) == SU[1]:
                c.px(x, y, SU_OCHRE[2])
    for x, y in ((1, 1), (7, 1), (9, 6), (1, 11), (11, 13)):
        c.px(x, y, SU_TIP)
    dots(c, ((14, 14), (5, 4), (15, 9)), SU_OCHRE[1])
    return c


def _ridges(c, rows_, x_shift):
    """Fills a tile with folded ridges. rows_ is a list of ramp indices (the ridge profile, top to bottom, one entry
    per row, repeating every len(rows_) rows); x_shift(x) bends the ridges."""
    n = len(rows_)
    for y in range(16):
        for x in range(16):
            ramp_, k = rows_[(y - x_shift(x)) % n]
            c.px(x, y, ramp_[k])


def venus_tessera_side():
    """Tessera from the side: parallel folded ridges of different widths, tan and grey, each lit along its upper
    edge and shadowed below, bent by an uneven fold so a cliff does not read as a zig-zag."""
    T_, Gy = VT_TAN, VT_GREY
    profile = [(T_, 4), (T_, 3), (T_, 2), (T_, 2), (T_, 1), (Gy, 3), (Gy, 2), (Gy, 1), (T_, 3), (T_, 2), (T_, 2),
               (T_, 1), (Gy, 4), (Gy, 3), (Gy, 2), (Gy, 0)]
    fold = [round(1.6 * math.sin(2 * math.pi * x / 16) + 0.7 * math.sin(4 * math.pi * (x + 2) / 16)) for x in range(16)]
    c = Canvas()
    _ridges(c, profile, lambda x: fold[x])
    return c


def venus_tessera_top():
    """Tessera from above: tan ridges running down-right (lit crest, shaded flank) cut by two grey troughs running
    across at a different angle - the crossing structure of Venus highland terrain - one trough doubled."""
    T_, Gy = VT_TAN, VT_GREY
    c = Canvas()
    prof = {0: T_[4], 1: T_[3], 2: T_[2], 3: T_[2], 4: T_[2], 5: T_[1], 6: T_[2], 7: T_[2]}
    for y in range(16):
        for x in range(16):
            col = prof[(x + y) % 8]
            v = (y - (x // 4)) % 16
            if v in (4, 12):
                col = Gy[3]
            elif v == 5:
                col = Gy[1]
            elif v == 13:
                col = Gy[2]
            elif v == 14:
                col = Gy[0]
            c.px(x, y, col)
    return c


MT_A, MT_B, MT_H = (0, 6, 11), (3, 9), (5, 13)   # lamella positions (down-right, up-right, across)


# ============================================================================================ asteroid belt


def _chondrule(c, x, y, kind):
    shapes = {'c3': ['.ab.', 'abbc', 'bbcd', '.cd.'], 'c2': ['ab', 'cd'], 'c1': ['a.', '.d']}
    wgrid(c, shapes[kind], {'a': CHON[4], 'b': CHON[3], 'c': CHON[2], 'd': AR[0]}, x, y)


def asteroid_rock():
    """Carbonaceous chondrite: near-black rock with soft raised patches and a scatter of small round chondrules
    (lit grey grains with a dark rim below-right), one pale irregular inclusion."""
    c = Canvas(fill=AR[2])
    wpoly(c, [(1, 1), (6, 0.5), (7.5, 3.5), (3, 4.5)], AR[3])
    wpoly(c, [(9, 9), (14, 8), (15.5, 12), (10.5, 13)], AR[3])
    wpoly(c, [(10, 1), (13, 2), (12, 4)], AR[1])
    wpoly(c, [(2, 10), (5, 11), (3, 13)], AR[1])
    for kind, x, y in (('c3', 8, 4), ('c2', 2, 6), ('c3', 12, 12), ('c2', 13, 4), ('c1', 5, 13), ('c2', 6, 9),
                       ('c1', 0, 14), ('c1', 10, 1), ('c2', 15, 0)):
        _chondrule(c, x, y, kind)
    wgrid(c, ['ab.', 'bbc', '.c.'], {'a': CAI, 'b': blend(CAI, CHON[3], 0.5), 'c': CHON[2]}, 2, 1)
    dots(c, ((11, 7), (4, 4), (14, 15), (8, 13)), CHON[2])
    return c


def metallic_asteroid():
    """Iron-nickel: grey-silver metal etched like a Widmanstatten figure - plates of slightly different polish
    bounded by thin bright lamellae in three directions (down-right, up-right and across) at uneven spacings."""
    c = Canvas()
    tones = [2, 3, 1, 2, 3, 2, 1]
    for y in range(16):
        for x in range(16):
            a, b = (x - y) % 16, (x + y) % 16
            ia = sum(a > v for v in MT_A) % len(MT_A)
            ib = sum(b > v for v in MT_B) % len(MT_B)
            ih = sum(y > v for v in MT_H) % len(MT_H)
            col = MT[tones[(ia * 3 + ib * 2 + ih) % len(tones)]]
            if a in MT_A:
                col = MT[4]
            elif b in MT_B:
                col = MT[4] if (x // 3) % 2 == 0 else MT[3]
            elif y in MT_H and x % 16 not in (2, 3, 10):
                col = MT[3]
            c.px(x, y, col)
    return c


def iridium_ore():
    """Metallic asteroid with iridium: bright silver-white nuggets (lit top-left, a violet sheen on their shadowed
    side, dark metal rim) set in the etched iron-nickel."""
    c = metallic_asteroid()
    pal = {'0': MT[0], '1': IRI[1], '2': IRI[2], '3': IRI[3], '4': IRI[4], 'v': IRI_V[0], 'V': IRI_V[1]}
    big = ['.33.', '3432', '32V1', '.v10']
    mid = ['34.', '3V1', '.10']
    small = ['4V', 'v0']
    for shape, x, y in ((big, 2, 2), (mid, 10, 1), (small, 7, 7), (big, 10, 10), (mid, 2, 11), (small, 14, 6),
                        (small, 6, 14)):
        wgrid(c, shape, pal, x, y)
    return c


def asteroid_ice():
    """Dirty asteroid ice: grey-blue ice in beds between dark dust layers that swell and pinch (one thick, one thin
    and broken), a lit edge on top of each clean bed, grit caught in the ice and two glints."""
    c = Canvas(fill=AI[2])
    for x in range(16):
        y = 4 + round(1.2 * math.sin(2 * math.pi * (x + 2) / 16))
        th = 2 if (x + 1) % 16 < 9 else 1
        wpx(c, x, y - 1, AI[3])
        for k in range(th):
            wpx(c, x, y + k, AI_DUST[1] if k == 0 else AI_DUST[2])
        wpx(c, x, y + th, AI[1])
        y2 = 11 + round(0.8 * math.sin(2 * math.pi * (x + 9) / 16))
        if (x + 4) % 16 not in (0, 1, 2):
            wpx(c, x, y2 - 1, AI[3])
            wpx(c, x, y2, AI_DUST[2])
    wpoly(c, [(9, 7), (14, 7.5), (13, 9), (9.5, 8.5)], AI[3])
    for x, y in ((3, 8), (12, 14), (6, 1)):
        c.px(x, y, AI[4]); c.px(x + 1, y + 1, AI[1])
    dots(c, ((10, 1), (2, 13), (14, 10), (7, 9)), AI_DUST[1])
    return c


# ============================================================================================ Europa


def europa_ice():
    """Europa's shell: smooth white-cream ice with faint tan streaks (long, thin, gently sloping and broken), two
    hairline cracks with a lit lip, and a few bright glints."""
    c = Canvas(fill=EI[3])
    wpoly(c, [(1, 1), (7, 0.5), (6.5, 3), (1.5, 3.5)], EI[4])
    wpoly(c, [(9, 8), (15.5, 7.5), (16, 10), (10, 10.5)], EI[4])
    soft = [blend(EI[3], t, 0.55) for t in EI_TAN]
    for x0, y0, n, k in ((2, 5, 11, 2), (9, 2, 6, 1), (0, 12, 9, 2), (11, 13, 7, 1)):
        for i in range(n):
            if i in (4, 8):
                continue
            wpx(c, x0 + i, y0 + i // 5, soft[k])
    crack(c, [(13, 4), (14, 6), (14, 7)], EI)
    crack(c, [(2, 7), (4, 8)], EI)
    dots(c, ((6, 1), (12, 9), (8, 14)), hexc('ffffff'))
    return c


def europa_chaos_ice():
    """Chaos terrain: pinkish-cream ice crossed by one broad red-brown linea per block (a double ridge - two dark
    flanks round a pale crest - running diagonally so it continues into the neighbouring blocks) and a thin broken
    parallel linea, with reddish staining spreading from them."""
    c = Canvas(fill=EC[3])
    wpoly(c, [(9, 1), (14, 0.5), (15, 3), (10, 3.5)], EC[4])
    wpoly(c, [(1, 9), (5, 8.5), (5.5, 11), (1.5, 11.5)], EC[4])
    band = {0: blend(LIN[3], EC[2], 0.5), 1: LIN[2], 2: LIN[0], 3: EC[1], 4: LIN[1], 5: LIN[2],
            6: blend(LIN[3], EC[2], 0.4), 7: EC[2]}
    for y in range(16):
        for x in range(16):
            u = (y - x) % 16
            if u in band:
                c.px(x, y, band[u])
            elif u in (11, 12) and x not in (4, 5, 12):
                c.px(x, y, LIN[3] if u == 11 else EC[2])
    for x, y in ((12, 2), (4, 14), (14, 13)):
        c.px(x, y, blend(LIN[4], EC[3], 0.5))
    return c


def europa_frost_top():
    """Fine frost from above: bright cream-white with soft dimples (a shaded crescent on the upper-left inner side,
    lit on the lower-right), tiny frost flowers and sparkles."""
    c = Canvas(fill=EF[3])
    for cx, cy in ((4.5, 4.5), (11.5, 11.0)):
        wcircle(c, cx, cy, -1, 2.6, lambda x, y, d, s: EF[2] if s > 1.0 else (EF[4] if s < -1.5 else None))
    for x, y in ((11, 2), (2, 11)):                         # frost flowers (+)
        wgrid(c, ['.w.', 'wHw', '.w.'], {'w': EF[4], 'H': hexc('ffffff')}, x, y)
        wpx(c, x + 1, y + 3, EF[2])
    dots(c, ((8, 7), (14, 6), (6, 14), (1, 1)), hexc('ffffff'))
    dots(c, ((9, 8), (15, 7), (7, 15)), EF[1])
    return c


def europa_frost_side():
    """Frost from the side: a bright powdery top over fine settled layers that shade slightly creamier with depth."""
    c = Canvas(fill=EF[2])
    for y in range(4):
        for x in range(16):
            c.px(x, y, EF[4] if y == 0 else EF[3])
    for y0, ph, col in ((5, 0, EF[1]), (9, 6, EF[1]), (13, 11, blend(EF[1], EI_TAN[2], 0.4))):
        for x in range(16):
            if (x + ph) % 16 in (4, 5, 11):
                continue
            wpx(c, x, y0 + (1 if (x + ph) % 16 > 8 else 0), col)
    for x in (2, 3, 9, 13, 14):
        c.px(x, 4, EF[3])
    dots(c, ((6, 2), (12, 7), (3, 11)), hexc('ffffff'))
    return c


def europa_silt():
    """Ocean floor: dark blue-grey silt with low mounds (lit on the upper left) and pale specks of precipitate, a
    faint worm-like trail."""
    c = Canvas(fill=ESI[2])
    for poly in ([(1, 2), (6, 1.5), (7, 4), (2, 4.5)], [(9, 9), (14.5, 8.5), (15, 11.5), (10, 12)]):
        wpoly(c, poly, ESI[3])
    for x, y in ((2, 2), (3, 2), (4, 1), (10, 9), (11, 9), (12, 8)):
        wpx(c, x, y, ESI[4])
    for x, y in ((5, 8), (6, 9), (7, 9), (8, 10), (9, 10)):
        wpx(c, x, y, ESI[1])
    for x, y, k in ((12, 3, 2), (3, 12, 1), (14, 14, 2), (8, 5, 1), (0, 7, 1), (6, 14, 2), (11, 13, 0), (15, 5, 0)):
        wpx(c, x, y, SPECK[k])
    return c


def _vent_hole(c, x, y, kind):
    """Pore in the vent rock: dark throat with a patchy crust of minerals - yellow where the lip catches the light,
    orange and rust below - or a bare pore (dark, lit lower-right rim)."""
    shapes = {
        'h3': ['.yo.', 'y00r', 'o00.', '.r..'],
        'h2': ['yo', 'o0'],
        'p2': ['00', '0l'],
        'p1': ['0l'],
    }
    wgrid(c, shapes[kind], {'y': CRUST[3], 'o': CRUST[2], 'r': CRUST[1], '0': VR[0], 'l': VR[4]}, x, y)


def vent_rock():
    """Vent rock: black porous rock (soft raised and sunken areas) pitted with bare pores, three of them crusted
    with patchy orange-yellow minerals."""
    c = Canvas(fill=VR[2])
    wpoly(c, [(0.5, 0.5), (5, 0), (6, 3), (1, 4)], VR[3])
    wpoly(c, [(9, 8), (14, 7.5), (15, 11), (10, 12)], VR[3])
    wpoly(c, [(4, 10), (7, 9.5), (7.5, 12), (4.5, 12.5)], VR[1])
    for kind, x, y in (('h3', 2, 5), ('h2', 11, 2), ('h2', 12, 12), ('p2', 7, 13), ('p2', 13, 6), ('p1', 8, 6),
                       ('p1', 1, 13), ('p1', 15, 1), ('p1', 9, 11), ('p1', 4, 1), ('p2', 6, 2)):
        _vent_hole(c, x, y, kind)
    dots(c, ((10, 8), (2, 15), (5, 0)), VR[4])
    return c


def hydrothermal_vent_top():
    """Vent chimney seen from above: black vent rock round a raised chimney collar (mineral crust rings: rust outer
    lip, orange and yellow layers, lit on the upper left) and a glowing core - white-hot centre through yellow and
    orange to a dark red throat edge."""
    c = vent_rock()
    cx = cy = 7.5
    circle(c, cx, cy, 4.6, 6.0, lambda x, y, d, s: VR[4] if s > 2 else (VR[0] if s < -2 else VR[3]))
    circle(c, cx, cy, 3.4, 4.6, lambda x, y, d, s: CRUST[3] if s > 1.5 else (CRUST[1] if s < -1.5 else CRUST[2]))
    circle(c, cx, cy, 2.6, 3.4, lambda x, y, d, s: CORE[0])
    circle(c, cx, cy, 1.6, 2.6, lambda x, y, d, s: CORE[2] if s < 0 else CORE[1])
    circle(c, cx, cy, -1, 1.6, lambda x, y, d, s: CORE[4] if d < 0.8 else CORE[3])
    return c


def hydrothermal_vent_side():
    """Chimney wall: black vent rock streaked with short vertical mineral dribbles (rust with an orange head) running
    down from a thin crust collar at the top edge."""
    c = vent_rock()
    for x in range(16):
        c.px(x, 0, CRUST[3] if x % 5 == 1 else CRUST[2])
        c.px(x, 1, CRUST[1] if x % 3 else VR[0])
    for x, y1 in ((2, 7), (6, 5), (9, 9), (13, 6)):
        for y in range(2, y1 + 1):
            c.px(x, y, CRUST[2] if y == 2 else CRUST[1])
            c.px(x + 1, y, CRUST[0] if y < y1 - 1 else VR[1])
        c.px(x, y1 + 1, CRUST[0])
    return c


def vent_sulfide_ore():
    """Vent rock with sulfide grains: brassy gold and copper-coloured metallic grains (lit with a bright point,
    darker on the lower right) in clusters between the crusted holes."""
    c = vent_rock()
    gpal = {'4': GOLD[4], '3': GOLD[3], '2': GOLD[2], '1': GOLD[1], 'c': COPPER[3], 'C': COPPER[2], 'k': COPPER[1],
            '0': VR[0]}
    for shape, x, y in ((['43.', '32k', '.k0'], 7, 3), (['cC', 'Ck'], 4, 9), (['43', '21'], 14, 10),
                        (['.4c.', '43Ck', '.2k0'], 8, 8), (['c', 'k'], 1, 1), (['4', '1'], 11, 14),
                        (['cC', 'k0'], 0, 10)):
        wgrid(c, shape, gpal, x, y)
    return c


# ============================================================================================ Saturn orbit

RI_FACETS = [   # crisp ring-ice facets (letters)
    'AAAAAAABBBBBBBBA',
    'AAAAAAABBBBBBBBA',
    'AAAAAABBBBBBBBBA',
    'AAAAAABBBBBBBBCC',
    'AAAAABBBBBBBBCCC',
    'DAAAABBBBBBBCCCC',
    'DDDEEEEEEEECCCCC',
    'DDDEEEEEEEECCCCD',
    'DDDEEEEEEEEECCCD',
    'DDEEEEEEEEEECCDD',
    'DDEEEEEEEEEEEFDD',
    'DDFFFFFFFFFFFFFD',
    'DFFFFFFFFFFFFFFD',
    'AFFFFFFFFFFFFFFA',
    'AAFFFFFFFFFFFFAA',
    'AAAAAAAFFFFAAAAA',
]


def ring_ice():
    """Ring particle ice: a very clean white-blue chunk cut into a few large flat facets by crisp facet lines (one
    blue line along each boundary), each facet a flat tone with a bright edge on its upper-left side, faint growth
    striations on one facet and two sparkles."""
    tones = {'A': 3, 'B': 4, 'C': 2, 'D': 4, 'E': 3, 'F': 2}
    c = Canvas()
    cells(c, RI_FACETS, tones, RI, joint=1, lip=1)
    for x0, y0 in ((4, 8), (6, 9), (3, 10)):
        for k in range(3):
            if c.get(x0 + k, y0) == RI[3]:
                c.px(x0 + k, y0, RI[2])
    for x, y in ((3, 1), (12, 13)):
        c.px(x, y, hexc('ffffff'))
    return c


# ============================================================================================ Titan


def tholin_sand_top():
    """Titan dune sand from above: dark orange-brown organic sand with three gentle wind ripples per block (thin lit
    crest, dark lee pixel) that die out here and there and continue into the next block, amber and dark grains."""
    c = Canvas(fill=TS[2])
    for y0, ph, amp, gaps in ((2, 0, 1.2, (11, 12)), (7, 5, 1.0, (3, 4)), (12, 10, 1.3, (7, 8, 9))):
        for x in range(16):
            if x in gaps:
                continue
            y = y0 + round(amp * math.sin(2 * math.pi * (x + ph) / 16))
            wpx(c, x, y, TS[4] if (x + y0) % 5 == 0 else TS[3])
            wpx(c, x, y + 1, TS[1])
    for x, y in ((4, 0), (12, 5), (7, 10), (1, 14), (14, 9)):
        wpx(c, x, y, TS_GRAIN[1])
    dots(c, ((9, 4), (2, 9), (13, 14)), TS[0])
    return c


def tholin_sand_side():
    """Sand from the side: a lighter wind-worked top, then dark sand with short slanting cross-bed laminae and a few
    amber grains."""
    c = Canvas(fill=TS[2])
    for x in range(16):
        c.px(x, 0, TS[4] if x % 4 else TS[3]); c.px(x, 1, TS[3] if x % 3 else TS[2])
    for x0, y0, n in ((1, 4, 6), (9, 6, 5), (4, 9, 7), (12, 11, 5), (0, 13, 4), (7, 14, 5)):
        for k in range(n):
            wpx(c, x0 + k, y0 + k // 3, TS[3] if k % 4 else TS[1])
            wpx(c, x0 + k, y0 + k // 3 + 1, TS[1])
    dots(c, ((5, 2), (13, 5), (10, 9), (2, 11)), TS_GRAIN[0])
    return c


TB_PLANES = [   # obsidian-like broad glassy faces
    (3, [(0.5, 0.5), (8, 0), (6, 6), (0.5, 7)]),
    (1, [(9, 2), (15.5, 1.5), (16, 6.5), (11, 7)]),
    (3, [(7, 8), (13, 9), (11.5, 15.5), (5, 14)]),
]


def titan_bedrock_ice():
    """Titan's water-ice bedrock: dark grey-blue, hard and glassy - a few broad smooth faces (raised ones lit along
    their upper-left edge), curved conchoidal fracture arcs (dark arc with a lit lip), a long thin sheen and two
    cold glints."""
    c = planes(TB, 2, TB_PLANES)
    for cx, cy, r, a0, a1 in ((4, 11, 3.5, 200, 320), (13, 12, 2.5, 190, 300)):
        for a in range(a0, a1, 8):
            x = round(cx + r * math.cos(math.radians(a)))
            y = round(cy + r * math.sin(math.radians(a)))
            wpx(c, x, y, TB[0])
            wpx(c, x, y + 1, TB[4])
    for k in range(4):
        wpx(c, 2 + k, 4 - k // 2, TB[4])
    for x, y in ((3, 2), (12, 10)):
        wpx(c, x, y, TB_GLINT[1]); wpx(c, x + 1, y, TB_GLINT[0])
    return c


def titan_pebbles():
    """Huygens' landing site: rounded grey ice pebbles of several sizes packed in a dark brown matrix - each pebble
    lit on the upper left, darker on the lower right, with a cast shadow in the matrix."""
    c = Canvas(fill=TPM[2])
    shapes = {
        'big': ['.ab.', 'abbc', 'bbcd', '.cds'],
        'wide': ['.abb.', 'abbbc', '.cdds'],
        'mid': ['ab.', 'bcd', '.ds'],
        'small': ['ac', 'ds'],
    }
    pal = {'a': PEB[4], 'b': PEB[3], 'c': PEB[2], 'd': PEB[1], 's': TPM[0]}
    for kind, x, y in (('big', 1, 1), ('wide', 8, 0), ('small', 13, 4), ('mid', 5, 5), ('big', 10, 7),
                       ('wide', 0, 10), ('small', 6, 10), ('mid', 13, 13), ('small', 8, 14), ('mid', 3, 14),
                       ('small', 15, 9)):
        wgrid(c, shapes[kind], pal, x, y)
    dots(c, ((9, 4), (5, 12), (14, 2), (1, 7)), TPM[3])
    return c


def liquid_methane_top():
    """Liquid methane from above (translucent): dark amber-black, glossy - a soft diagonal band reflecting the hazy
    sky at the upper left with two bright glints, and faint shallow ripple arcs (light crest, dark trough)."""
    c = Canvas(fill=LM[1])
    for y in range(16):
        for x in range(16):
            u = x + y
            if 4 <= u <= 6:
                c.px(x, y, LM[3] if u == 5 else LM[2])
            elif 18 <= u <= 19:
                c.px(x, y, LM[2])
    for y0, x0, n in ((9, 1, 5), (3, 9, 5), (13, 9, 6)):
        for k in range(n):
            dy = 0 if 0 < k < n - 1 else 1
            wpx(c, x0 + k, y0 + dy, LM[3])
            wpx(c, x0 + k, y0 + dy + 1, LM[0])
    c.px(2, 3, LM[6]); c.px(3, 2, LM[5]); c.px(1, 4, LM[4])
    c.px(12, 7, LM[5])
    return c


def liquid_methane_side():
    """Liquid methane from the side (translucent): amber-black, a little lighter just under the surface and darker
    with depth, with one faint suspended streak."""
    c = Canvas()
    for y in range(16):
        k = 3 if y == 0 else (2 if y < 4 else (1 if y < 11 else 0))
        for x in range(16):
            c.px(x, y, LM[k])
    for x in range(3, 9):
        c.px(x, 7, LM[2])
    return c


# ============================================================================================ Enceladus

def enceladus_snow_top():
    """Enceladus powder from above: the brightest white in the mod with faint blue shading in soft dimples (shaded
    crescent on the upper-left inner side) and a few sparkles."""
    c = Canvas(fill=ENS[3])
    wpoly(c, [(8, 1), (14, 0.5), (15, 3), (9, 4)], ENS[4])
    wpoly(c, [(0, 8), (5, 7.5), (6, 10), (1, 10.5)], ENS[4])
    for cx, cy, r in ((4.0, 3.5, 2.4), (11.5, 10.5, 2.8), (3.5, 13.5, 1.8)):
        wcircle(c, cx, cy, -1, r, lambda x, y, d, s: ENS[1] if s > 2.0 else (ENS[2] if s > 0.5 else
                                                                               (ENS[4] if s < -1.5 else None)))
    dots(c, ((7, 6), (14, 14), (13, 5), (8, 13)), hexc('ffffff'))
    return c


def enceladus_snow_side():
    """Powder from the side: brilliant white with faint blue settling lines and a soft blue shadow under the top."""
    c = Canvas(fill=ENS[3])
    for x in range(16):
        c.px(x, 0, ENS[4]); c.px(x, 3, ENS[2] if x % 6 else ENS[3])
    for y0, ph in ((7, 3), (12, 10)):
        for x in range(16):
            if (x + ph) % 16 in (6, 7):
                continue
            wpx(c, x, y0 + (1 if (x + ph) % 16 > 9 else 0), ENS[2])
    dots(c, ((4, 5), (11, 9), (2, 14)), hexc('ffffff'))
    dots(c, ((9, 1), (14, 6)), ENS[1])
    return c


def enceladus_ice():
    """Enceladus glassy ice: white-blue and hard - broad smooth faces with long diagonal sheen bands, one deep crack
    (dark blue line, lit lip) and small trapped bubbles."""
    c = Canvas(fill=ENI[2])
    for y in range(16):
        for x in range(16):
            u = (x + 2 * y) % 16
            if u in (0, 1):
                c.px(x, y, ENI[4] if u == 0 else ENI[3])
            elif u in (8, 9, 10):
                c.px(x, y, ENI[3])
            elif u == 14:
                c.px(x, y, ENI[1])
    crack(c, [(2, 3), (5, 5), (6, 8), (9, 10)], ENI)
    for x, y in ((12, 3), (3, 12), (13, 13)):
        wgrid(c, ['ab', 'bc'], {'a': hexc('ffffff'), 'b': ENI[3], 'c': ENI[1]}, x, y)
    return c


def tiger_stripe_ice():
    """Tiger-stripe fissure ice: deep blue ice with soft lighter patches, crossed by two long parallel fissures (dark
    blue core, a paler raised ridge along the upper lip, a shadow below) that slope gently and break off before the
    block edge, so neighbouring blocks show a staggered set of stripes."""
    c = Canvas(fill=TG[2])
    wpoly(c, [(9, 0.5), (15, 1), (14, 3), (10, 3)], TG[3])
    wpoly(c, [(0.5, 8), (5, 7.5), (5.5, 9.5), (1, 9.5)], TG[3])
    for x0, n, y0 in ((1, 12, 3), (6, 12, 10)):
        for k in range(n):
            x = x0 + k
            y = y0 + k // 4
            wpx(c, x, y - 1, TG_RIDGE[1] if k % 5 == 1 else TG_RIDGE[0])
            wpx(c, x, y, TG[0])
            wpx(c, x, y + 1, TG[0] if 2 < k < n - 3 else TG[1])
            wpx(c, x, y + 2, TG[1])
    for x, y in ((13, 7), (3, 14)):
        wpx(c, x, y, TG[1]); wpx(c, x + 1, y, TG[1])
    dots(c, ((8, 1), (14, 13)), TG[4])
    return c


def geyser_vent_top():
    """Geyser vent from above: tiger-stripe ice with a dark round vent in the centre (near-black blue throat, darkest
    under the upper-left wall) rimmed by an uneven ring of fresh white frost (lit on the upper left, blue shaded on
    the lower right) with frost spray blown out in a few streaks."""
    c = tiger_stripe_ice()
    cx = cy = 7.5

    def frost(x, y, d, s):
        ang = math.atan2(y - cy, x - cx)
        r = 4.2 + 0.7 * math.cos(3 * ang + 0.6) + 0.3 * math.cos(5 * ang)
        if d > r:
            return None
        return ENS[4] if s > 1.5 else (ENS[2] if s < -2 else ENS[3])
    circle(c, cx, cy, 2.2, 5.4, frost)
    circle(c, cx, cy, -1, 2.3, lambda x, y, d, s: VENT_DARK[0] if s > -1 else (VENT_DARK[1] if d > 1.2 else
                                                                              VENT_DARK[2]))
    for x, y, k in ((2, 2, 3), (1, 1, 2), (13, 1, 3), (14, 0, 2), (2, 13, 2), (13, 13, 3), (14, 14, 2), (7, 0, 2),
                    (0, 8, 2)):
        c.px(x, y, ENS[k])
    return c


def geyser_vent_side():
    """Geyser vent side: tiger-stripe ice with fresh frost settled along its top edge."""
    c = tiger_stripe_ice()
    depth = [2, 2, 3, 2, 1, 1, 2, 2, 3, 3, 2, 1, 2, 2, 2, 3]
    for x in range(16):
        for y in range(depth[x]):
            c.px(x, y, ENS[4] if y == 0 else ENS[3])
        c.px(x, depth[x], ENS[1])
    return c


# ============================================================================================ machines

SAF = SAFETY
DRILL = {'A': SAF[4], 'B': SAF[3], 'C': SAF[2], 'E': SAF[1], 'F': SAF[0], 'k': K}


def _hazard(c, x0, x1, y0, y1, phase=0):
    """Yellow-black hazard stripes running down-left."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.px(x, y, SAF[3] if (x + y + phase) % 4 < 2 else K)


def _drill_front(on):
    """Asteroid drill front: a safety-yellow framed housing (bevelled, hazard stripes across the top) holding a
    graphite motor head with two work lamps, and a fluted titanium drill bit running down a dark channel to a point
    at the bottom, between graphite guide rails. Running: the flutes have turned, the lamps are lit and the bit tip
    glows orange-hot with sparks."""
    c = rows16([
        'BBBBBBBBBBBBBBBC',
        'B..............E',
        'B..............E',
        'BCC4333333332CCE',
        'BCC3........1CCE',
        'BCC2111111111CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'BCC0300000030CCE',
        'CEEEEEEEEEEEEEEE',
    ], DRILL)
    _hazard(c, 1, 14, 1, 2)
    for y in range(3, 15):                        # yellow side pillars lit on the left
        c.px(1, y, SAF[4]); c.px(2, y, SAF[2])
        c.px(13, y, SAF[3]); c.px(14, y, SAF[1])
    for y in (6, 10, 14):                         # pillar bolts
        c.px(2, y, SAF[1]); c.px(13, y, SAF[1])
    head = 'jjSSSSSSjj' if not on else 'jjSSSSSSjj'
    for x, ch in zip(range(3, 13), head):
        c.px(x, 4, X[ch] if 4 < x < 11 else G[3])
    c.px(4, 4, (SH_WARM_LAMP if on else G[2])); c.px(11, 4, (SH_WARM_LAMP if on else G[2]))
    phase = 2 if on else 0
    widths = {6: (6, 9), 7: (6, 9), 8: (6, 9), 9: (6, 9), 10: (6, 9), 11: (6, 9), 12: (6, 9), 13: (7, 8), 14: (7, 8)}
    for y, (a, b) in widths.items():
        for x in range(a, b + 1):
            u = (x - y + phase) % 4
            col = TI[4] if u == 0 else (TI[3] if u == 1 else (TI[2] if u == 2 else TI[1]))
            c.px(x, y, col)
    c.px(5, 6, G[2]); c.px(10, 6, G[2])           # chuck collar
    for x in range(5, 11):
        c.px(x, 5, G[3] if x < 8 else G[2])
    if on:
        c.px(7, 14, CORE[4]); c.px(8, 14, CORE[3]); c.px(7, 13, CORE[2]); c.px(8, 13, CORE[1])
        for x, y in ((5, 13), (10, 12), (4, 14), (11, 14)):
            c.px(x, y, CORE[3] if (x + y) % 2 else CORE[2])
    return c


SH_WARM_LAMP = hexc('fff2b8')


def asteroid_drill_front():
    return _drill_front(False)


def asteroid_drill_front_on():
    return _drill_front(True)


def asteroid_drill_side():
    """Side: a yellow housing panel (bevelled) with a graphite intake grille, a small ore window showing silver
    iridium chunks, and a hazard-striped skirt along the bottom."""
    c = rows16([
        'BBBBBBBBBBBBBBBC',
        'BCCCCCCCCCCCCCCE',
        'BC00000000CCCCCE',
        'BC03333332C111CE',
        'BC00000000C1..AE',
        'BC03333332C1..AE',
        'BC00000000CAAAAE',
        'BC03333332CCCCCE',
        'BC00000000CCCCCE',
        'BCCCCCCCCCCCCCCE',
        'BCCCCCCCCCCCCCCE',
        'BCCEECCCCCCEECCE',
        'B..............E',
        'B..............E',
        'B..............E',
        'CEEEEEEEEEEEEEEE',
    ], DRILL)
    grid(c, ['34', '42'], {'3': IRI[2], '4': IRI[4], '2': MT[1]}, 12, 4)
    _hazard(c, 1, 14, 12, 14, 1)
    return c


def asteroid_drill_top():
    """Top: a graphite motor plate in the yellow frame - a round cooling fan (four lit blades round a hub) and four
    corner bolts, a hazard stripe along the front edge."""
    c = rows16([
        'BBBBBBBBBBBBBBBC',
        'B..............E',
        'BC222222222222CE',
        'BC211111111112CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC210000000012CE',
        'BC211111111112CE',
        'BC222222222222CE',
        'BCCCCCCCCCCCCCCE',
        'CEEEEEEEEEEEEEEE',
    ], DRILL)
    _hazard(c, 1, 14, 1, 1)
    cx = cy = 7.5

    def fan(x, y, d, s):
        ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        blade = int((ang + 20) // 45) % 2 == 0
        return (G[4] if s > 0 else G[3]) if blade else G[0]
    circle(c, cx, cy, 1.3, 4.0, fan)
    circle(c, cx, cy, -1, 1.3, lambda x, y, d, s: SAF[3] if s > 0 else SAF[2])
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, G[4])
    return c


def _harvester_front(on):
    """Methane harvester front: a white unit with a tall amber sight glass in a graphite bezel (level marks on the
    right edge), a flame-symbol plate and a status lamp below. Idle: the glass is half full of dim amber methane.
    Running: full, glowing amber with rising bubbles, the lamp is green."""
    c = Canvas(fill=W[3])
    _panel(c)
    grid(c, ['.433333332.',
             '43........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '3.........1',
             '2.........0',
             '.21111111.'], X, 3, 1)
    top = 4 if on else 7
    for y in range(2, 12):
        for x in range(4, 13):
            if y < top:
                col = hexc('2a2118') if not (x == 5 and y in (3, 4, 5)) else hexc('8a7658')
            elif y == top:
                col = AMB[4] if on else AMB[3]
            else:
                col = (AMB[4] if x < 6 else (AMB[3] if x < 10 else AMB[2])) if on else \
                      (AMB[3] if x < 6 else (AMB[2] if x < 10 else AMB[1]))
            c.px(x, y, col)
    for y in (4, 7, 10):                            # level marks
        c.px(12, y, W[4])
    if on:
        for x, y in ((6, 10), (7, 8), (9, 6), (10, 9), (6, 5)):
            c.px(x, y, AMB[4])
        c.px(5, 5, hexc('fff4d0'))
    grid(c, ['.p.', 'pPp', 'oPo'], X, 4, 13)        # flame plate (amber flame on white)
    c.px(4, 13, AMB[2]); c.px(6, 13, AMB[2])
    c.px(5, 13, AMB[4] if on else AMB[3]); c.px(5, 14, AMB[3]); c.px(4, 14, AMB[2]); c.px(6, 14, AMB[1])
    for x in range(4, 7):
        c.px(x, 15, W[2])
    if on:
        c.px(11, 13, SH_GREEN[4]); c.px(12, 13, SH_GREEN[3]); c.px(11, 14, SH_GREEN[3]); c.px(12, 14, SH_GREEN[2])
    else:
        c.px(11, 13, G[3]); c.px(12, 13, G[2]); c.px(11, 14, G[2]); c.px(12, 14, G[1])
    for x in range(8, 11):
        c.px(x, 13, W[1]); c.px(x, 14, W[4])
    return c


def methane_harvester_front():
    return _harvester_front(False)


def methane_harvester_front_on():
    return _harvester_front(True)


def methane_harvester_side():
    """Side: the intake hose - a thick corrugated graphite hose (alternating lit and dark ribs) rising from the bottom
    edge and bending into a white flanged inlet with an amber band - on a white panel with four screws."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 9.5, 5.5, 2.4, 3.9, lambda x, y, d, s: W[4] if s > 1.2 else (W[1] if s < -1.2 else W[2]))
    circle(c, 9.5, 5.5, 1.5, 2.4, lambda x, y, d, s: AMB[3] if s > 0 else AMB[2])
    circle(c, 9.5, 5.5, -1, 1.5, lambda x, y, d, s: G[0])
    path = [(9, 9), (9, 10), (8, 11), (7, 12), (6, 13), (5, 14), (5, 15)]
    for k, (x, y) in enumerate(path):
        rib = k % 2 == 0
        c.px(x - 2, y, G[0])
        c.px(x - 1, y, G[4] if rib else G[3])
        c.px(x, y, G[3] if rib else G[2])
        c.px(x + 1, y, G[2] if rib else G[1])
        c.px(x + 2, y, G[0])
    for x, y in ((2, 2), (13, 2), (2, 12), (13, 12)):
        c.px(x, y, G[3])
    return c


def methane_harvester_top():
    """Top: white lid with an amber-capped canister filling port in a graphite collar, a short vent slot row and
    four screws."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'H3LLLLLLLLLLLL3D',
        'HLLLLLLLLLLLLLLD',
        'HLL1L1L1L1L1LLLD',
        'HLLHLHLHLHLHLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'H3LLLLLLLLLLLL3D',
        'LDDDDDDDDDDDDDDD',
    ])
    circle(c, 7.5, 9.5, 2.6, 3.8, lambda x, y, d, s: G[4] if s > 1.2 else (G[1] if s < -1.2 else G[2]))
    circle(c, 7.5, 9.5, -1, 2.6, lambda x, y, d, s: AMB[4] if s > 1.5 else (AMB[2] if s < -1.5 else AMB[3]))
    c.px(7, 9, AMB[1]); c.px(8, 9, AMB[1])
    return c


# ============================================================================================ items: materials

def raw_iridium():
    """Raw iridium: a big angular silver-white lump and a small one, flat fracture faces lit from the top-left and a
    faint violet sheen on a few shadowed facets."""
    return rows16([
        '................',
        '................',
        '.....443........',
        '....444332......',
        '...44333322.....',
        '..4433333v21....',
        '..433333v2221...',
        '..33333v22211...',
        '..3332222v211...',
        '...22222211.43..',
        '....221111.4332.',
        '.....1100..3v21.',
        '...........2110.',
        '............00..',
        '................',
        '................',
    ], {'4': hexc('ffffff'), '3': hexc('dfe2e8'), '2': hexc('aeb2bd'), '1': hexc('70738a'), '0': hexc('3a3b4c'),
        'v': IRI_V[0]}, outline=True)


def iridium_ingot():
    """Iridium ingot: a classic trapezoid ingot in three-quarter view - bright silver top face with a violet-tinted
    highlight streak, a mid front face and a darker end face."""
    return rows16([
        '................',
        '................',
        '................',
        '................',
        '.....44444443...',
        '....44vV444432..',
        '...444vV4444432.',
        '..3333333333332.',
        '..3222222222221.',
        '..2222222222221.',
        '..2222222222221.',
        '..1111111111110.',
        '................',
        '................',
        '................',
        '................',
    ], {'4': IRI[4], '3': IRI[3], '2': IRI[2], '1': IRI[1], '0': IRI[0], 'v': IRI_V[1], 'V': hexc('ffffff')},
        outline=True)


def sulfur():
    """Sulfur: three bright yellow crystal prisms of different heights (lit left face, mid face, ochre right face,
    white-yellow tips) standing on a small ochre crust."""
    return rows16([
        '................',
        '.......t........',
        '......t43.......',
        '...t..432o......',
        '..t43.432o.t....',
        '..432o432ot43...',
        '..432o432o432o..',
        '..432o432o432o..',
        '..432o432o432ot.',
        '..432o432o432o4o',
        '..432o432o432o4o',
        '..O32o432o432o4o',
        '..OOOO432oOOOOOO',
        '...OOOOOOOOOOOO.',
        '................',
        '................',
    ], {'t': SU_TIP, '4': SU[4], '3': SU[3], '2': SU[2], 'o': SU_OCHRE[1], 'O': SU_OCHRE[0]}, outline=True)


def pressure_ceramic():
    """Pressure ceramic: a thick dark-cream ceramic disc in three-quarter view - a black rim round the top face, the
    top lit at the upper left with a small centre bore, a deep cream edge band shading to the right and a black lower edge."""
    return rows16([
        '................',
        '................',
        '.....kkkkkk.....',
        '...kkHHHHMMkk...',
        '..kHHHHMMMMMjk..',
        '.kHHHMMMMMMMjjk.',
        '.kHHMMM0lMMjjjk.',
        '.kHMMMMllMjjjjk.',
        '.skkMMMMMjjjkkd.',
        '.sSSkkkkkkkkSdd.',
        '.sSSSSSSSSSSSdd.',
        '..sSSSSSSSSSdd..',
        '...bbSSSSSSbb...',
        '.....bbbbbb.....',
        '................',
        '................',
    ], {'k': hexc('1b1815'), 'b': hexc('1b1815'), 'H': CREAM[4], 'M': CREAM[3], 'j': CREAM[2], 's': CREAM[2],
        'S': CREAM[1], 'd': CREAM[0], '0': hexc('1b1815'), 'l': CREAM[4]}, outline=True)


def vent_minerals():
    """Vent minerals: a broken fragment of a vent chimney - an irregular brassy lump with its black throat open at
    the top (copper inner layer, gold rim), gold and copper sulfide bands down its side, dark sulfide streaks and a
    jagged lower break."""
    return rows16([
        '................',
        '................',
        '......gGg.......',
        '....gGcCCgy.....',
        '...gc0000Cyk....',
        '...Gc0000CyY....',
        '...gGcCCCyYk....',
        '..cgGgggyyYkk...',
        '..cCccrCCkkkY...',
        '...gGgyyyYYk....',
        '...cccCrkkkr....',
        '..gGgyyyYYkr....',
        '...cCC.kkr......',
        '....c...r.......',
        '................',
        '................',
    ], {'G': GOLD[4], 'g': GOLD[3], 'y': GOLD[2], 'Y': GOLD[1], 'c': COPPER[3], 'C': COPPER[2], 'k': COPPER[1],
        '0': hexc('120d08'), 'r': hexc('2a1a10')}, outline=True)


def methane_canister():
    """Methane canister: a white gas cylinder (lit from the left, domed shoulder) with a graphite valve and hand
    wheel, a wide amber band carrying a white flame icon, and a dark foot ring."""
    c = Canvas()
    for y in range(4, 15):
        c.cyl_row(4, 11, y, W, 0.28)
    c.cyl_row(5, 10, 3, W, 0.28)
    c.cyl_row(6, 9, 2, G, 0.3)
    c.cyl_row(5, 10, 1, G, 0.3)
    for y in range(7, 12):
        c.cyl_row(4, 11, y, AMB, 0.28)
    grid(c, ['.w..', '.ww.', 'wfw.', 'wffw', '.ww.'], {'w': hexc('fff8e8'), 'f': O[2]}, 6, 7)
    c.hline(4, 11, 14, G[2])
    c.hline(4, 11, 6, W[1])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ items: research samples

def _slate(screen, frame='graphite', pal=None):
    """Data slate (the survey_records family): a bezel with a lit top/left edge, a dark screen x3..12 y3..11 and a
    status pip in the chin. `screen` is 9 rows of 10 characters drawn onto the screen."""
    body = rows16([
        '................',
        '................',
        '..4444444444442.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..4zzzzzzzzzz31.',
        '..3333333333331.',
        '..2111111u11111.',
        '................',
        '................',
    ], {'z': hexc('071019')} if frame == 'graphite' else
        {'z': hexc('0a0f14'), '4': SH_GREY[4], '3': SH_GREY[3], '2': SH_GREY[2], '1': SH_GREY[1], 'u': SH_GREEN[3]})
    grid(body, screen, dict(X, **(pal or {})), 3, 3)
    body.outline(OUT_LIT, OUT_SHADOW)
    return body


def thermal_survey_data():
    """Thermal survey data (Mercury site): a data slate whose screen shows a white-hot thermal histogram - bars rising
    to a peak at the sub-solar point, each coloured by height from deep red through orange and yellow to white."""
    heights = [1, 3, 2, 5, 8, 9, 6, 7, 3, 2]
    level = ['R', 'R', 'r', 'r', 'o', 'o', 'y', 'w', 'w']
    screen = []
    for y in range(9):
        lvl = 8 - y
        screen.append(''.join(level[lvl] if lvl < h else '.' for h in heights))
    return _slate(screen, pal={'w': hexc('fffbe8'), 'y': CORE[3], 'o': CORE[2], 'r': CORE[1], 'R': CORE[0]})


def probe_telemetry():
    """Probe telemetry (Venus site): a scorched data cassette - a soot-darkened grey shell (scorch spreading from the
    lower right), two reel windows and an amber label still showing lines of telemetry."""
    sc = g2.SCORCH
    return rows16([
        '................',
        '................',
        '................',
        '..ssssssssssss..',
        '.sLLLLLLLLLLLLS.',
        '.sLaaaaaaaaaaLS.',
        '.sLallllmlldaLS.',
        '.sLaaaaaaaaaaLS.',
        '.sLLLLLLLLLLLLS.',
        '.sL0o0LLLL0o0LS.',
        '.sLo0oLLLLo0oSS.',
        '.sL0o0LLLS0o0SS.',
        '.sLLLLSSSSSSSSS.',
        '..SSS.SSSSS.SS..',
        '................',
        '................',
    ], {'s': SH_GREY[4], 'L': SH_GREY[3], 'S': sc[2], 'a': g2.AMBER[1], 'l': g2.AMBER[3], 'm': g2.AMBER[4],
        'd': g2.AMBER[2], '0': SH_GRAPH[0], 'o': SH_GRAPH[3]}, outline=True)


def mining_survey_log():
    """Mining survey log (asteroid belt site): a grey data slate whose screen shows a lumpy grey asteroid with an
    orange-handled pickaxe laid across it."""
    return _slate([
        '..........',
        '...aabb...',
        '..abbbbc..',
        '.abbbccc..',
        '.bbcbcckP.',
        '.bbbcckPd.',
        '..bccPkd..',
        '...cP.....',
        '..P.......',
    ], frame='grey', pal={'a': CHON[4], 'b': CHON[3], 'c': CHON[2], 'k': MT[4], 'd': MT[2], 'P': O[3]})


def magnetosphere_data():
    """Magnetosphere data (Jupiter orbit site): a data core in the probe_data_core family - white end caps and a
    graphite body whose window shows violet magnetic field lines looping round a small planet."""
    return rows16([
        '................',
        '......HHHL......',
        '....HHLLLLMD....',
        '....MMMMMMDD....',
        '....43333221....',
        '....3zzBBzz1....',
        '....3zBzzBz1....',
        '....3BzCEzB1....',
        '....3BzECzB1....',
        '....3zBzzBz1....',
        '....3zzBBzz1....',
        '....43333221....',
        '....HLLLLLMD....',
        '....MMMMMMDD....',
        '......3.3.......',
        '................',
    ], {'z': hexc('0e0820'), 'B': VIOLET[3], 'C': VIOLET[4], 'E': hexc('f0c070')}, outline=True)


def _tube(fill_rows, pal):
    """Sealed sample tube (the sample_canister family): white screw caps, graphite seals and a glass body (lit left
    edge, a vertical glint) holding `fill_rows` (6 rows of 6 characters)."""
    rows = ['................',
            '................',
            '.....HHHHHL.....',
            '.....HLLLMD.....',
            '.....111111.....']
    rows += ['.....' + r + '.....' for r in fill_rows]
    rows += ['.....111111.....',
             '.....HLLLMD.....',
             '.....MMMMDD.....',
             '................',
             '................']
    return rows16(rows, pal, outline=True)


def ocean_samples():
    """Ocean samples (Europa site): a sealed sample tube of dark blue ocean water with a glowing cyan speck (a halo
    of lighter blue round it) and a pale meniscus at the top."""
    return _tube(['hgggGf',
                  'hwwwWf',
                  'hwwcwf',
                  'hwcecf',
                  'hwwcwf',
                  'hwwwWf'], {'h': hexc('e2f3f8'), 'g': hexc('b9d8e2'), 'G': hexc('8fb4c2'), 'f': hexc('6d8c98'),
                              'w': hexc('12305a'), 'W': hexc('0b1f3c'), 'c': hexc('2f7cba'), 'e': hexc('c4f6ff')})


def hydrocarbon_samples():
    """Hydrocarbon samples (Titan site): a sealed sample tube filled with amber liquid hydrocarbons - a bright
    meniscus line, darker amber with depth and a couple of suspended droplets."""
    return _tube(['hgggGf',
                  'hpppPf',
                  'haaaAf',
                  'hapaAf',
                  'haaaAf',
                  'hAAAAf'], {'h': hexc('e2f3f8'), 'g': hexc('b9d8e2'), 'G': hexc('8fb4c2'), 'f': hexc('6d8c98'),
                              'p': AMB[4], 'P': AMB[3], 'a': AMB[2], 'A': AMB[1]})


def ring_particle_data():
    """Ring particle data (Saturn orbit site): a data slate whose screen shows a pale gold planet crossed by a ring
    arc, with ring particles dotted along the arc and a cyan readout line."""
    return _slate([
        '..........',
        '....tt....',
        '...tTTs...',
        'r.rrrrrr.r',
        '.rtTTTsr..',
        '..tTTss...',
        '...sss....',
        '..........',
        '.cbbb.....',
    ], pal={'t': hexc('ecd9a6'), 'T': hexc('d3b77a'), 's': hexc('9c8150'), 'r': RI[2]})


def plume_crystal():
    """Plume crystal (Enceladus geyser site): a delicate spray of slender pale-blue ice needles (2 px: a lit side and
    a shaded side, bright tips) fanning up from a small frosted base."""
    return rows16([
        '................',
        '.......w........',
        '.......h........',
        '..w....hg.......',
        '..h....hg...w...',
        '..hg...hg...h...',
        '...hg..hg..hg...',
        '...hg.whg..hg.w.',
        '....hghhgw.hg.h.',
        '....hg.hghhg.hg.',
        '.....hghghg.hg..',
        '......hhggghg...',
        '......bggggb....',
        '.......bbbb.....',
        '................',
        '................',
    ], {'w': hexc('ffffff'), 'h': hexc('d6f1ff'), 'g': hexc('8cc8ec'), 'b': hexc('5a96c8')}, outline=True)


# ============================================================================================ items: modules


def suit_pressure_layer():
    """Suit module, pressure layer (the suit-module family): a rounded pad of overlapping dark ceramic plates (two
    rows of scales below a domed top plate, each lit along its upper edge) on a graphite rim, with a white-bezel
    pressure gauge (orange needle) set in the top plate."""
    c = rows16([
        '................',
        '................',
        '.....dddddd.....',
        '...ddccccccdd...',
        '..dcccccccccbd..',
        '..cbbbbbbbbbba..',
        '..dddddddddddd..',
        '..ccbbcccbbccb..',
        '..bbaabbbaabba..',
        '..dddddddddddd..',
        '..ccbbcccbbccb..',
        '..bbaabbbaabba..',
        '..4333333333332.',
        '...11111111111..',
        '................',
        '................',
    ], {'a': CERD[1], 'b': CERD[2], 'c': CERD[3], 'd': CERD[4]})
    circle(c, 7.5, 4.0, 1.4, 2.4, lambda x, y, d, s: W[4] if s > 1 else (W[1] if s < -1 else W[3]))
    circle(c, 7.5, 4.0, -1, 1.4, lambda x, y, d, s: hexc('eef2f4'))
    c.px(7, 4, G[1]); c.px(8, 3, O[2])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def habitat_insulation():
    """Habitat insulation panel: a square panel of crinkled gold foil (ordered zig-zag facets, lit and shaded) in a
    white bevelled frame with four corner screws."""
    c = Canvas()
    for y in range(2, 14):
        for x in range(2, 14):
            c.px(x, y, W[3])
    c.hline(2, 13, 2, W[4]); c.vline(2, 2, 13, W[4])
    c.hline(2, 13, 13, W[1]); c.vline(13, 3, 13, W[1])
    K_ = KAPTON
    for y in range(4, 12):
        for x in range(4, 12):
            u = (x + (y // 2) * 2 + (y % 2)) % 4
            col = {0: GOLD[4], 1: GOLD[3], 2: GOLD[2], 3: K_[2]}[u]
            if y == 4 or x == 4:
                col = GOLD[1]
            c.px(x, y, col)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, G[3])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def habitat_radiation_lining():
    """Habitat radiation lining: a thick grey lead-like slab in three-quarter view (lit top face, front face, dark
    end) with a recessed blue water channel running along its top and two white channel fittings."""
    return rows16([
        '................',
        '................',
        '................',
        '.....44444444443',
        '....4qqqqqqqqqq3',
        '...4qQQQQQQQQq32',
        '..44444444444321',
        '..3333333333331.',
        '..3333H33333H31.',
        '..222222222222..',
        '..2222222222221.',
        '..2222222222221.',
        '..1111111111110.',
        '................',
        '................',
        '................',
    ], {'4': LEAD[4], '3': LEAD[3], '2': LEAD[2], '1': LEAD[1], '0': LEAD[0], 'q': WATER[1], 'Q': WATER[3],
        'H': W[4]}, outline=True)


def habitat_pressure_plating():
    """Habitat pressure plating: a thick dark ceramic plate in three-quarter view (lit top face with a bevel, a deep
    front edge) held by six titanium bolts."""
    return rows16([
        '................',
        '................',
        '................',
        '.....dddddddddc.',
        '....dcccccccccb.',
        '...dcJcccJcccJb.',
        '..dcccSccccSccb.',
        '.dccccccccccccb.',
        '.cccJcccJcccJbb.',
        '.bbbbSbbbbSbbab.',
        '.bbbbbbbbbbbbaa.',
        '.bbbbbbbbbbbba..',
        '.aaaaaaaaaaaa...',
        '................',
        '................',
        '................',
    ], {'a': CERD[1], 'b': CERD[2], 'c': CERD[3], 'd': CERD[4]}, outline=True)


# ============================================================================================ items: ship upgrades

def upgrade_thermal_shielding():
    """Thermal shielding (ship upgrade): a panel of white and gold reflective tiles in a checker (each tile lit on
    its upper-left edge with a bright glint), dark gaps between them, on a graphite mounting rail."""
    c = Canvas()
    for ty in range(3):
        for tx in range(4):
            x0, y0 = 2 + tx * 3, 2 + ty * 3
            r = GOLD if (tx + ty) % 2 else W
            for y in range(y0, y0 + 3):
                for x in range(x0, x0 + 3):
                    col = r[3]
                    if y == y0 or x == x0:
                        col = r[4]
                    if y == y0 + 2 or x == x0 + 2:
                        col = r[2] if r is W else r[1]
                    c.px(x, y, col)
            c.px(x0, y0, hexc('ffffff'))
    grid(c, ['433333333332', '.1........1.', '.0........0.'], X, 2, 11)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_radiation_shielding():
    """Radiation shielding (ship upgrade): a thick lead-grey slab in three-quarter view, a yellow-black hazard
    chevron band across its front face and a blue water-jacket line along the top edge."""
    c = rows16([
        '................',
        '................',
        '................',
        '....44444444443.',
        '...4rrrrrrrrrr32',
        '..43RRRRRRRRR321',
        '.333333333333321',
        '.33333333333332.',
        '.22222222222221.',
        '.22222222222221.',
        '.22222222222221.',
        '.33333333333331.',
        '.11111111111110.',
        '................',
        '................',
        '................',
    ], {'4': LEAD[4], '3': LEAD[3], '2': LEAD[2], '1': LEAD[1], '0': LEAD[0], 'r': WATER[3], 'R': WATER[1]})
    for y in (8, 9, 10):                       # chevron band (points to the right)
        for x in range(2, 14):
            u = (x - abs(y - 9)) % 4
            c.px(x, y, SAFETY[3] if u < 2 else K)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_pressure_hull():
    """Pressure hull (ship upgrade): a thick riveted ring of dark titanium seen at an angle - the lit near rim, the
    shadowed inner wall visible through the opening, and bright rivet heads round the face."""
    c = Canvas()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            e_out = ((x - cx) / 7.0) ** 2 + ((y - cy) / 5.2) ** 2
            e_in = ((x - cx) / 3.9) ** 2 + ((y - cy - 0.6) / 2.4) ** 2
            if e_out <= 1.0 and e_in > 1.0:
                s = -(x - cx) / 7.0 - (y - cy) / 5.2
                col = DTI[4] if s > 0.75 else (DTI[3] if s > 0.1 else (DTI[2] if s > -0.6 else DTI[1]))
                if e_out > 0.82 and y > cy:
                    col = DTI[1]
                c.px(x, y, col)
            elif e_in <= 1.0:
                c.px(x, y, DTI[1] if y < cy else hexc('0b0e13'))
    for a in range(0, 360, 45):
        x = round(cx + 5.4 * math.cos(math.radians(a)))
        y = round(cy + 3.85 * math.sin(math.radians(a)))
        c.px(x, y, TI[4])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_deep_space_drive():
    """Deep-space drive (ship upgrade): a compact ion engine in side view - a squat titanium housing lit from above
    with two graphite cooling fins, a graphite nozzle collar and a glowing grid - throwing a short violet-blue
    exhaust plume that narrows and cools to the right."""
    c = Canvas()
    c.cyl_h(2, 7, 4, 10, TI, 0.25)
    for x in (3, 6):
        for y in range(3, 12):
            c.px(x, y, G[4] if y < 5 else (G[3] if y < 9 else G[1]))
    c.cyl_h(8, 9, 5, 9, G, 0.25)
    for y in range(5, 10):
        c.px(10, y, VIOLET[4] if 6 <= y <= 8 else VIOLET[3])
    c.px(10, 7, hexc('ffffff'))
    plume = [(11, (5, 9), (VIOLET[3], hexc('e6dcff'))), (12, (6, 8), (VIOLET[2], VIOLET[4])),
             (13, (6, 8), (hexc('4a62c8'), hexc('9db6f4'))), (14, (7, 7), (None, hexc('5a7ad8')))]
    for x, (y0, y1), (edge, core) in plume:
        for y in range(y0, y1 + 1):
            c.px(x, y, core if (y0 < y < y1 or y0 == y1) else edge)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


TERRAIN_BLOCKS = {
    'mercury_regolith': ('bt', ('mercury_regolith_top', 'mercury_regolith_side', 'mercury_regolith_bottom')),
    'mercury_rock': ('all', 'mercury_rock'),
    'mercury_hollows': ('all', 'mercury_hollows'),
    'impact_glass': ('all', 'impact_glass'),
    'venus_regolith': ('bt', ('venus_regolith_top', 'venus_regolith_side', 'venus_regolith_bottom')),
    'venus_basalt': ('all', 'venus_basalt'),
    'sulfur_crust': ('all', 'sulfur_crust'),
    'venus_tessera': ('bt', ('venus_tessera_top', 'venus_tessera_side', 'venus_tessera_top')),
    'asteroid_rock': ('all', 'asteroid_rock'),
    'metallic_asteroid': ('all', 'metallic_asteroid'),
    'iridium_ore': ('all', 'iridium_ore'),
    'asteroid_ice': ('all', 'asteroid_ice'),
    'europa_ice': ('all', 'europa_ice'),
    'europa_chaos_ice': ('all', 'europa_chaos_ice'),
    'europa_frost': ('bt', ('europa_frost_top', 'europa_frost_side', 'europa_frost_top')),
    'europa_silt': ('all', 'europa_silt'),
    'vent_rock': ('all', 'vent_rock'),
    'hydrothermal_vent': ('bt', ('hydrothermal_vent_top', 'hydrothermal_vent_side', 'vent_rock')),
    'vent_sulfide_ore': ('all', 'vent_sulfide_ore'),
    'ring_ice': ('all', 'ring_ice'),
    'tholin_sand': ('bt', ('tholin_sand_top', 'tholin_sand_side', 'tholin_sand_side')),
    'titan_bedrock_ice': ('all', 'titan_bedrock_ice'),
    'titan_pebbles': ('all', 'titan_pebbles'),
    'liquid_methane': ('bt', ('liquid_methane_top', 'liquid_methane_side', 'liquid_methane_side')),
    'enceladus_snow': ('bt', ('enceladus_snow_top', 'enceladus_snow_side', 'enceladus_snow_top')),
    'enceladus_ice': ('all', 'enceladus_ice'),
    'tiger_stripe_ice': ('all', 'tiger_stripe_ice'),
    'geyser_vent': ('bt', ('geyser_vent_top', 'geyser_vent_side', 'tiger_stripe_ice')),
}
TRANSLUCENT = {'liquid_methane'}
MACHINES = ('asteroid_drill', 'methane_harvester')

BLOCK_TEX = [
    ('mercury_regolith_top', mercury_regolith_top), ('mercury_regolith_side', mercury_regolith_side),
    ('mercury_regolith_bottom', mercury_regolith_bottom), ('mercury_rock', mercury_rock),
    ('mercury_hollows', mercury_hollows), ('impact_glass', impact_glass),
    ('venus_regolith_top', venus_regolith_top), ('venus_regolith_side', venus_regolith_side),
    ('venus_regolith_bottom', venus_regolith_bottom), ('venus_basalt', venus_basalt), ('sulfur_crust', sulfur_crust),
    ('venus_tessera_top', venus_tessera_top), ('venus_tessera_side', venus_tessera_side),
    ('asteroid_rock', asteroid_rock), ('metallic_asteroid', metallic_asteroid), ('iridium_ore', iridium_ore),
    ('asteroid_ice', asteroid_ice),
    ('europa_ice', europa_ice), ('europa_chaos_ice', europa_chaos_ice), ('europa_frost_top', europa_frost_top),
    ('europa_frost_side', europa_frost_side), ('europa_silt', europa_silt), ('vent_rock', vent_rock),
    ('hydrothermal_vent_top', hydrothermal_vent_top), ('hydrothermal_vent_side', hydrothermal_vent_side),
    ('vent_sulfide_ore', vent_sulfide_ore),
    ('ring_ice', ring_ice),
    ('tholin_sand_top', tholin_sand_top), ('tholin_sand_side', tholin_sand_side),
    ('titan_bedrock_ice', titan_bedrock_ice), ('titan_pebbles', titan_pebbles),
    ('liquid_methane_top', liquid_methane_top), ('liquid_methane_side', liquid_methane_side),
    ('enceladus_snow_top', enceladus_snow_top), ('enceladus_snow_side', enceladus_snow_side),
    ('enceladus_ice', enceladus_ice), ('tiger_stripe_ice', tiger_stripe_ice), ('geyser_vent_top', geyser_vent_top),
    ('geyser_vent_side', geyser_vent_side),
    ('asteroid_drill_front', asteroid_drill_front), ('asteroid_drill_front_on', asteroid_drill_front_on),
    ('asteroid_drill_side', asteroid_drill_side), ('asteroid_drill_top', asteroid_drill_top),
    ('methane_harvester_front', methane_harvester_front), ('methane_harvester_front_on', methane_harvester_front_on),
    ('methane_harvester_side', methane_harvester_side), ('methane_harvester_top', methane_harvester_top),
]
TRANSLUCENT_TEX = {'liquid_methane_top', 'liquid_methane_side'}

ITEM_TEX = [
    ('raw_iridium', raw_iridium), ('iridium_ingot', iridium_ingot), ('sulfur', sulfur),
    ('pressure_ceramic', pressure_ceramic), ('vent_minerals', vent_minerals),
    ('thermal_survey_data', thermal_survey_data), ('probe_telemetry', probe_telemetry),
    ('mining_survey_log', mining_survey_log), ('magnetosphere_data', magnetosphere_data),
    ('ocean_samples', ocean_samples), ('ring_particle_data', ring_particle_data),
    ('hydrocarbon_samples', hydrocarbon_samples), ('plume_crystal', plume_crystal),
    ('suit_pressure_layer', suit_pressure_layer), ('habitat_insulation', habitat_insulation),
    ('habitat_radiation_lining', habitat_radiation_lining), ('habitat_pressure_plating', habitat_pressure_plating),
    ('upgrade_thermal_shielding', upgrade_thermal_shielding),
    ('upgrade_radiation_shielding', upgrade_radiation_shielding), ('upgrade_pressure_hull', upgrade_pressure_hull),
    ('upgrade_deep_space_drive', upgrade_deep_space_drive),
]

# ============================================================================================ models

MODELS = {}       # name -> model dict (models/block/<name>.json)
STATES = {}       # block id -> blockstate dict
BLOCK_ITEMS = {}  # block id -> block model used by its item


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, parent, render_type=None):
    m = {'parent': parent}
    if render_type:
        m['render_type'] = render_type
    m['textures'] = textures
    MODELS[name] = m
    return name


FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def states_facing_lit(base):
    v = {}
    for prop, suffix in (('lit=false', ''), ('lit=true', '_on')):
        for facing, y in FACINGS:
            entry = {'model': f'starhaven:block/{base}{suffix}'}
            if y:
                entry['y'] = y
            v[f'facing={facing},{prop}'] = entry
    return {'variants': v}


def build_models():
    for b, (kind, t) in TERRAIN_BLOCKS.items():
        rt = 'minecraft:translucent' if b in TRANSLUCENT else None
        if kind == 'all':
            model(b, {'all': tex(t)}, 'minecraft:block/cube_all', rt)
        else:
            top, side, bottom = t
            model(b, {'top': tex(top), 'side': tex(side), 'bottom': tex(bottom)}, 'minecraft:block/cube_bottom_top',
                  rt)
        STATES[b] = {'variants': {'': {'model': f'starhaven:block/{b}'}}}
        BLOCK_ITEMS[b] = b
    for b in MACHINES:
        model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              'minecraft:block/orientable')
        model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              'minecraft:block/orientable')
        STATES[b] = states_facing_lit(b)
        BLOCK_ITEMS[b] = b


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


# ============================================================================================ loot tables
# Same shapes as tools/data/generate_stage3_data.py (self drop survives explosions; ores: silk touch -> the block,
# otherwise the item with the vanilla fortune ore bonus and explosion decay).

SILK = {'condition': 'minecraft:match_tool', 'predicate': {'predicates': {'minecraft:enchantments': [
    {'enchantments': 'minecraft:silk_touch', 'levels': {'min': 1}}]}}}


def self_drop(block, item=None):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:item', 'name': f'starhaven:{item or block}'}],
        'conditions': [{'condition': 'minecraft:survives_explosion'}]}]}


def ore_drop(block, item, lo, hi):
    return {'type': 'minecraft:block', 'pools': [{'rolls': 1, 'bonus_rolls': 0, 'entries': [
        {'type': 'minecraft:alternatives', 'children': [
            {'type': 'minecraft:item', 'name': f'starhaven:{block}', 'conditions': [SILK]},
            {'type': 'minecraft:item', 'name': f'starhaven:{item}', 'functions': [
                {'function': 'minecraft:set_count', 'count': {'type': 'minecraft:uniform', 'min': lo, 'max': hi}},
                {'function': 'minecraft:apply_bonus', 'enchantment': 'minecraft:fortune',
                 'formula': 'minecraft:ore_drops'},
                {'function': 'minecraft:explosion_decay'}]}]}]}]}


SPECIAL_LOOT = {
    'iridium_ore': ore_drop('iridium_ore', 'raw_iridium', 1, 1),
    'sulfur_crust': ore_drop('sulfur_crust', 'sulfur', 2, 3),
    'vent_sulfide_ore': ore_drop('vent_sulfide_ore', 'vent_minerals', 1, 1),
    'asteroid_ice': ore_drop('asteroid_ice', 'lunar_ice_crystal', 2, 2),
    'ring_ice': ore_drop('ring_ice', 'lunar_ice_crystal', 2, 2),
    'liquid_methane': {'type': 'minecraft:block', 'pools': []},
    'hydrothermal_vent': self_drop('hydrothermal_vent', 'vent_rock'),
    'geyser_vent': self_drop('geyser_vent', 'tiger_stripe_ice'),
}


def write_loot():
    n = 0
    for b in list(TERRAIN_BLOCKS) + list(MACHINES):
        write_json(os.path.join(DATA, 'starhaven/loot_table/blocks', b + '.json'), SPECIAL_LOOT.get(b) or self_drop(b))
        n += 1
    return n


# ============================================================================================ contact sheet

WORLDS = [   # (title, tagline, block ids, ramps shown, cut layout rows, key)
    ('Mercury', 'scorched and cratered: charcoal-brown dust and faceted crust, bright blue-white hollows, '
                'black-green impact glass',
     ['mercury_regolith', 'mercury_rock', 'mercury_hollows', 'impact_glass'],
     [HG, HG_PACK, HG_GRAIN, HGR, FLECK, HOL, IG],
     ['RRRRHHRRRRRR', 'KKKKKKKKGKKK', 'KKGKKKKKKKKK', 'KKKKKKKKKKKK'],
     {'R': 'mercury_regolith_side', 'H': 'mercury_hollows', 'K': 'mercury_rock', 'G': 'impact_glass'}),
    ('Venus', 'volcanic and sulfurous: baked rust soil, black basalt with glowing cracks, sulfur yellow, folded '
              'tessera highlands',
     ['venus_regolith', 'venus_basalt', 'sulfur_crust', 'venus_tessera'],
     [VS, VB, LAVA, SU, VT_TAN, VT_GREY],
     ['RRRRRRSSRTTT', 'BBBBBBBBBTTT', 'BBSBBBBBBBTT', 'BBBBBBBBBBBB'],
     {'R': 'venus_regolith_side', 'S': 'sulfur_crust', 'B': 'venus_basalt', 'T': 'venus_tessera_side'}),
    ('Asteroid belt', 'rock, metal and ice: near-black carbonaceous rock against bright etched iron-nickel and '
                      'iridium, dirty ice',
     ['asteroid_rock', 'metallic_asteroid', 'iridium_ore', 'asteroid_ice'],
     [AR, CHON, MT, IRI, AI, AI_DUST],
     ['AAAAAMMMMIII', 'AAAMMMIMMIII', 'AAAAMMMMMMII', '..AAAAMMMM..'],
     {'A': 'asteroid_rock', 'M': 'metallic_asteroid', 'I': 'asteroid_ice', 'X': 'iridium_ore'}),
    ('Europa', 'ice shell over a dark ocean: cream ice with red-brown lineae and frost; the ocean floor dark blue-grey '
               'with orange vents',
     ['europa_ice', 'europa_chaos_ice', 'europa_frost', 'europa_silt', 'vent_rock', 'hydrothermal_vent',
      'vent_sulfide_ore'],
     [EI, EC, LIN, EF, ESI, VR, CRUST, CORE],
     ['FFFFFFFFFFFF', 'IIICCCIIIIII', 'IIIIICCCIIII', 'SSSSSHSSSSSS', 'VVVVVVOVVVVV'],
     {'F': 'europa_frost_side', 'I': 'europa_ice', 'C': 'europa_chaos_ice', 'S': 'europa_silt',
      'H': 'hydrothermal_vent_side', 'V': 'vent_rock', 'O': 'vent_sulfide_ore'}),
    ('Saturn orbit', 'the rings below: very clean white-blue ice chunks with crisp facet lines',
     ['ring_ice'], [RI],
     ['..RR....RRR.', '.RRRR..RRRR.', '..RR....RR..'], {'R': 'ring_ice'}),
    ('Titan', 'amber haze, dark dunes, methane lakes: orange-brown tholin sand, amber-black methane, grey ice pebbles, '
              'dark glassy bedrock ice',
     ['tholin_sand', 'titan_pebbles', 'liquid_methane', 'titan_bedrock_ice'],
     [TS, TPM, PEB, LM[:5], TB],
     ['SSSSPPMMMMSS', 'SSSPPBMMMMBS', 'BBBBBBBBBBBB', 'BBBBBBBBBBBB'],
     {'S': 'tholin_sand_side', 'P': 'titan_pebbles', 'M': 'liquid_methane_side', 'B': 'titan_bedrock_ice'}),
    ('Enceladus', 'blinding white ice and blue fissures: the brightest snow in the mod, glassy ice, deep blue tiger '
                  'stripes and geyser vents',
     ['enceladus_snow', 'enceladus_ice', 'tiger_stripe_ice', 'geyser_vent'],
     [ENS, ENI, TG],
     ['SSSSSSGSSSSS', 'IIIIIITIIIII', 'IIIIITTTIIII', 'IIIIITTTTIII'],
     {'S': 'enceladus_snow_side', 'I': 'enceladus_ice', 'T': 'tiger_stripe_ice', 'G': 'geyser_vent_side'}),
]

COMPARE = ['lunar_regolith', 'lunar_rock', 'lunar_basalt', 'lunar_ice', 'mars_regolith_top', 'mars_dust_top',
           'mars_rock', 'mars_basalt_top', 'volcanic_cinder', 'polar_ice_top', 'hematite_ore']
FAMILY = [  # (existing item, new item) pairs lined up for the family check
    ('survey_records', 'thermal_survey_data'), ('survey_records', 'mining_survey_log'),
    ('survey_records', 'ring_particle_data'), ('probe_data_core', 'magnetosphere_data'),
    ('outpost_research_log', 'probe_telemetry'), ('atmospheric_sample', 'ocean_samples'),
    ('atmospheric_sample', 'hydrocarbon_samples'), ('lunar_ice_crystal', 'plume_crystal'),
    ('raw_hematite', 'raw_iridium'), ('titanium_ingot', 'iridium_ingot'), ('ceramic_composite', 'pressure_ceramic'),
    ('suit_radiation_shielding', 'suit_pressure_layer'),
    ('suit_thermal_lining', 'habitat_insulation'), ('upgrade_heat_shield', 'upgrade_thermal_shielding'),
    ('upgrade_fuel_pod', 'upgrade_radiation_shielding'), ('upgrade_oxygen_tanks', 'upgrade_pressure_hull'),
    ('upgrade_efficient_engine', 'upgrade_deep_space_drive'),
]
NEIGHBOURS = [('water extractor on', 'water_extractor_on'), ('fuel cell on', 'fuel_cell_generator_on'),
              ('atmos. processor', 'atmospheric_processor')]

BLUE = (170, 205, 220, 255)


def _font():
    return ImageFont.load_default()


def tiled(im, n=4, scale=2):
    out = Image.new('RGBA', (16 * n, 16 * n), (16, 18, 22, 255))
    for a in range(n):
        for b in range(n):
            out.alpha_composite(im, (a * 16, b * 16))
    return out.resize((16 * n * scale, 16 * n * scale), Image.NEAREST)


def cut(layout, key, images, sky):
    """A cut through the ground (2x): side faces of the blocks in the layout ('.' = sky colour)."""
    w, h = len(layout[0]), len(layout)
    out = Image.new('RGBA', (w * 16, h * 16), sky)
    for j, row in enumerate(layout):
        for i, ch in enumerate(row):
            if ch != '.':
                out.alpha_composite(images[key[ch]], (i * 16, j * 16))
    return out.resize((w * 32, h * 32), Image.NEAREST)


SKY = {'Mercury': (6, 6, 10, 255), 'Venus': (120, 86, 40, 255), 'Asteroid belt': (4, 4, 8, 255),
       'Europa': (8, 10, 18, 255), 'Saturn orbit': (10, 10, 16, 255), 'Titan': (150, 96, 36, 255),
       'Enceladus': (6, 8, 16, 255)}


def world_band(title, tagline, blocks, ramps, layout, key, images, renders):
    font = _font()
    tex_names = []
    for b in blocks:
        kind, t = TERRAIN_BLOCKS[b]
        for n in ((t,) if kind == 'all' else t):
            if n not in tex_names and (n in images):
                tex_names.append(n)
    cell_w, cell_h, cols = 280, 156, 6
    rows = (len(tex_names) + cols - 1) // cols
    xs = cut(layout, key, images, SKY[title])
    rnd = [renders[b] for b in blocks]
    r_w = sum(im.width + 14 for im in rnd)
    W_ = 10 + cols * cell_w
    H_ = 44 + rows * cell_h + max(xs.height, max(im.height for im in rnd) + 16) + 24
    band = Image.new('RGBA', (W_, H_), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), f'{title.upper()}  -  {tagline}', fill=g1.INK, font=font)
    x = 10
    for r in ramps:                                   # ramp swatches
        for k, col in enumerate(r):
            d.rectangle([x + k * 10, 26, x + k * 10 + 9, 35], fill=tuple(col[:3]) + (255,))
        x += len(r) * 10 + 8
    for k, n in enumerate(tex_names):
        cx = 10 + (k % cols) * cell_w
        cy = 44 + (k // cols) * cell_h
        im = images[n]
        d.text((cx, cy), n, fill=BLUE, font=font)
        sheet_bg = g1.checker(128, 128)
        sheet_bg.alpha_composite(im.resize((128, 128), Image.NEAREST))
        band.alpha_composite(sheet_bg, (cx, cy + 14))
        band.alpha_composite(tiled(im, 4, 2), (cx + 134, cy + 14))
    y = 44 + rows * cell_h
    d.text((10, y), 'cut through the ground (side faces, 2x)', fill=g1.INK_DIM, font=font)
    band.alpha_composite(xs, (10, y + 14))
    x = 10 + xs.width + 30
    d.text((x, y), 'block models (software render of the generated JSON)', fill=g1.INK_DIM, font=font)
    for b, im in zip(blocks, rnd):
        band.alpha_composite(im, (x, y + 16))
        d.text((x, y + 20 + im.height), b, fill=g1.INK_DIM, font=font)
        x += max(im.width, 6 * len(b)) + 14
    return band


def compare_band(images_existing):
    font = _font()
    W_ = 10 + len(COMPARE) * 140
    band = Image.new('RGBA', (W_, 170), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'FOR COMPARISON - the Moon and Mars (existing textures, 4x4 tiled at 2x)', fill=g1.INK, font=font)
    for k, n in enumerate(COMPARE):
        band.alpha_composite(tiled(images_existing[n], 4, 2), (10 + k * 140, 40))
        d.text((10 + k * 140, 26), n, fill=g1.INK_DIM, font=font)
    return band


def machine_band(images, renders, neighbours):
    font = _font()
    names = [n for n, _ in BLOCK_TEX if n.startswith(MACHINES)]
    W_ = 10 + 6 * 140 + 40 + 7 * 150
    band = Image.new('RGBA', (W_, 2 * 160 + 40), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'MACHINES - asteroid drill and methane harvester (8x), model renders off/on, Stage 3 machines '
                     'for comparison', fill=g1.INK, font=font)
    for k, n in enumerate(names):
        x, y = 10 + (k % 4) * 140, 30 + (k // 4) * 160
        d.text((x, y), n, fill=BLUE, font=font)
        bg = g1.checker(128, 128)
        bg.alpha_composite(images[n].resize((128, 128), Image.NEAREST))
        band.alpha_composite(bg, (x, y + 14))
    x = 10 + 4 * 140 + 30
    for lbl, im in renders + neighbours:
        band.alpha_composite(im, (x, 40))
        d.text((x, 44 + im.height), lbl, fill=g1.INK_DIM, font=font)
        x += im.width + 20
    return band


def item_band(items, existing_items):
    font = _font()
    cols, cell_w, cell_h = 7, 236, 156
    rows = (len(items) + cols - 1) // cols
    fam_h = 2 * 64 + 60
    W_ = 10 + cols * cell_w
    band = Image.new('RGBA', (W_, 40 + rows * cell_h + fam_h), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'ITEMS - 8x on a checker, 1x in an inventory slot, 1x on dark, 2x in a slot', fill=g1.INK, font=font)
    for k, (name, im) in enumerate(items):
        x = 10 + (k % cols) * cell_w
        y = 30 + (k // cols) * cell_h
        band.alpha_composite(g1.checker(128, 128), (x, y + 14))
        band.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y + 14))
        d.text((x, y), f'item/{name}', fill=g1.INK, font=font)
        sx = x + 134
        band.alpha_composite(g1.slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        band.alpha_composite(dark, (sx + 22, y + 14))
        band.alpha_composite(g1.slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 12, y + 54))
    y = 40 + rows * cell_h
    d.text((10, y), 'Family check: each new item (right) next to the existing item it belongs with (left), 4x',
           fill=g1.INK, font=font)
    imgs = dict(items)
    for k, (old, new) in enumerate(FAMILY):
        x = 10 + (k % 9) * 150
        yy = y + 18 + (k // 9) * 84
        for j, im in enumerate((existing_items[old], imgs[new])):
            bg = Image.new('RGBA', (64, 64), (139, 139, 139, 255))
            bg.alpha_composite(im.resize((64, 64), Image.NEAREST))
            band.alpha_composite(bg, (x + j * 68, yy))
    return band


def contact_sheet(images, items, renders, machine_renders, neighbours, existing_blocks, existing_items):
    font = _font()
    bands = [compare_band(existing_blocks)]
    for title, tagline, blocks, ramps, layout, key in WORLDS:
        bands.append(world_band(title, tagline, blocks, ramps, layout, key, images, renders))
    bands.append(machine_band(images, machine_renders, neighbours))
    bands.append(item_band(items, existing_items))
    W_ = max(b.width for b in bands) + 10
    H_ = 40 + sum(b.height + 8 for b in bands)
    sheet = Image.new('RGBA', (W_, H_), g1.BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 4 contact sheet (destinations) - one band per world: ramps, every texture at 8x '
                     'with a 4x4 tiled patch at 2x, a cut through the ground and model renders; then machines and '
                     'items', fill=g1.INK, font=font)
    y = 40
    for b in bands:
        sheet.alpha_composite(b, (5, y))
        y += b.height + 8
    return sheet


# ============================================================================================ output

def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def load_existing_model(name):
    with open(os.path.join(ASSETS, 'models/block', name + '.json')) as f:
        m = json.load(f)
    imgs = {}
    for r in m['textures'].values():
        n = r.split('/')[-1]
        imgs[n] = Image.open(os.path.join(TEX, 'block', n + '.png')).convert('RGBA')
    return m, imgs


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {px[3] for px in im.get_flattened_data()}
        if n not in TRANSLUCENT_TEX and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    for n, im in items:
        cols = {px for px in im.get_flattened_data() if px[3]}
        if len(cols) > 22:
            print(f'  note item/{n}: {len(cols)} colours')

    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for block, mname in BLOCK_ITEMS.items():
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{mname}'})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    n_loot = write_loot()
    for p in check_models():
        print('  CHECK', p)

    images = dict(blocks)
    renders = {b: render_model(MODELS[b], images, scale=3) for b in TERRAIN_BLOCKS}
    machine_renders = [(lbl, render_model(MODELS[m], images, scale=4)) for lbl, m in (
        ('asteroid drill', 'asteroid_drill'), ('drill on', 'asteroid_drill_on'),
        ('methane harvester', 'methane_harvester'), ('harvester on', 'methane_harvester_on'))]
    neighbours = []
    for lbl, name in NEIGHBOURS:
        m, imgs = load_existing_model(name)
        neighbours.append((lbl, render_model(m, imgs, scale=4)))
    existing_blocks = {n: Image.open(os.path.join(TEX, 'block', n + '.png')).convert('RGBA') for n in COMPARE}
    existing_items = {o: Image.open(os.path.join(TEX, 'item', o + '.png')).convert('RGBA') for o, _ in FAMILY}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders, machine_renders, neighbours, existing_blocks, existing_items)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage4_worlds.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} '
          f'blockstates, {len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, {n_loot} loot tables, contact sheet '
          f'{sheet.size}')


if __name__ == '__main__':
    main()
