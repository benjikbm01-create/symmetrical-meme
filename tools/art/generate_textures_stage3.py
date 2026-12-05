#!/usr/bin/env python3
"""Starhaven Stage 3 art (Mars): terrain, machines, furniture and item textures, block/item models and blockstates,
the Mars sky and orbit art, the Mars navigation icon and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage3.py

Writes
  * src/main/resources/assets/starhaven/textures/{block,item}/*.png      (16x16 sprites)
  * src/main/resources/assets/starhaven/textures/environment/mars_orbit_view.png      (512x512, drawn at 256, 2x)
  * src/main/resources/assets/starhaven/textures/environment/{phobos,deimos,mars_sun,earth_from_mars}.png
  * src/main/resources/assets/starhaven/textures/gui/nav_mars.png and gui/nav/mars.png  (32x32, same image)
  * src/main/resources/assets/starhaven/{models/block,models/item,blockstates}/*.json  (Stage 3 blocks and items)
  * docs/art/contact_sheet_stage3.png   (every sprite at 8x, tiled terrain patches, a Mars cross-section, software
    renders of every block model, the sky art and the navigation icon)

Identifiers, block states and model bounds follow docs/STAGE3_CONTENT.md. Same art direction and toolkit as the
Stage 1 and Stage 2 generators (palettes and helpers are imported): white enamel with teal/orange/navy accents,
graphite mechanics, lit displays; light from the top-left; every pixel placed by hand (``grid`` rows) or by a
deliberate geometric rule. No random noise and no recolours: Mars has its own ramps and its own patterns.

Mars art direction: warm butterscotch dust over rust-red soil, dusky red-brown bedrock, banded canyon sediment in
cream/ochre/rust/maroon, near-black basalt and cinder, cold blue-white ice. Terrain is drawn as a few soft, low-contrast
features spread unevenly over the tile (and wrapped across its edges) so large areas do not show a 16 px grid; the
contact sheet shows every terrain texture as an 8x8 tiled patch to check that.
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, shade, CLEAR, GOLD,  # noqa: E402
                      SH_WHITE, SH_GREY, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2, SH_GREEN, SH_RED,
                      SH_WARM, SH_TITAN, WATER)
import generate_textures as g1  # noqa: E402
import generate_textures_stage2 as g2  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW, wpx, planes, crack, _panel, _path  # noqa: E402
from generate_textures_stage2 import (rows16, circle, el, all_faces, FACES6, render_model, element_corners,  # noqa: E402
                                      _sphere_px, _norm, write_json)

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR

W, G, T, O, N, CY = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN
X = g2.X

# ============================================================================================ Mars palette
# Ramps: [outline/darkest, dark, mid, light, highlight]. One job per ramp.
M_SOIL = [hexc('3c1a10'), hexc('692c1a'), hexc('8a3c22'), hexc('a24e2c'), hexc('b9653a')]    # rust-red regolith soil
M_DUST = [hexc('6a3620'), hexc('9a5632'), hexc('b26c3c'), hexc('c6844c'), hexc('d9a062')]    # butterscotch surface dust
M_FINE = [hexc('94603c'), hexc('bc8452'), hexc('cf9a64'), hexc('dcae7a'), hexc('eac896')]    # pale butterscotch fines (warm, not pink)
M_ROCK = [hexc('2a1511'), hexc('46251d'), hexc('5e3428'), hexc('774636'), hexc('92604b')]    # dusky red-brown bedrock
M_BAS = [hexc('121010'), hexc('211c1a'), hexc('302825'), hexc('423732'), hexc('5b4c43')]     # grey-brown basalt
M_CIN = [hexc('0f0807'), hexc('20100d'), hexc('361712'), hexc('502219'), hexc('6d3324')]     # black-red cinder
M_GLINT = [hexc('c4521c'), hexc('f08a2c'), hexc('ffc15a')]                                   # cinder glints
M_ICE = [hexc('7d9cb8'), hexc('a9c6dd'), hexc('cde1ee'), hexc('e5f0f8'), hexc('fbfdff')]     # polar water ice
M_ICEDUST = [hexc('a88068'), hexc('c09a80'), hexc('d6b8a2')]                                 # dust layers in ice
M_LENS = [hexc('3b6a8c'), hexc('74a8cc'), hexc('a9d2ec'), hexc('d4eefb'), hexc('ffffff')]    # buried ice lenses
M_HEM = [hexc('141219'), hexc('29252f'), hexc('3e3947'), hexc('5c5669'), hexc('a29cbc')]     # hematite nodules
M_CLAY = [hexc('48190f'), hexc('762a1b'), hexc('913524'), hexc('a5432e'), hexc('b85a40')]    # ferric clay
# Canyon sediment bands (no ramp: each band is its own deposit)
SED = {'c': hexc('e3cb9a'), 'C': hexc('f0dcb2'), 't': hexc('cfa463'), 'o': hexc('bd8338'), 'O': hexc('d0974a'),
       'r': hexc('9c4724'), 'R': hexc('b25a30'), 'm': hexc('5e2520'), 'M': hexc('742f27'), 'd': hexc('461a17'),
       'k': hexc('a7742f')}


def wgrid(c, rows, pal, x0, y0):
    """Hand-drawn rows stamped with wrap-around (for tileable terrain); '.' leaves the pixel."""
    for j, row in enumerate(rows):
        for i, ch in enumerate(row):
            if ch not in '. ':
                wpx(c, x0 + i, y0 + j, pal[ch])


def wpoly(c, poly, col):
    """Fill a polygon on a tileable canvas (the polygon may cross the tile edges)."""
    for y in range(c.h):
        for x in range(c.w):
            if any(g1._in_poly(x + 0.5 + ox, y + 0.5 + oy, poly) for ox in (-16, 0, 16) for oy in (-16, 0, 16)):
                c.px(x, y, col)


def pebble(c, x, y, kind, ramp, ground_shadow):
    """Small stone lying on soil: lit top-left, dark bottom-right and a soft cast shadow to the lower right."""
    shapes = {
        'grain': ['ab', '.s'],
        'small': ['ab.', 'bcs', '.ss'],
        'flat': ['.ab.', 'abbc', '.ccs', '..ss'],
        'big': ['.ab..', 'abbb.', 'bbbcs', '.cccs', '..sss'],
        'long': ['aabb..', 'bbbccs', '.cccss', '...ss.'],
    }
    pal = {'a': ramp[4], 'b': ramp[3], 'c': ramp[2], 's': ground_shadow}
    wgrid(c, shapes[kind], pal, x, y)


# ============================================================================================ Mars terrain

def mars_regolith_top():
    """Top of the regolith: butterscotch dust over rust soil. Soft rounded patches of paler drifted dust (each with a
    brighter upper-left lip), two patches where the darker soil shows through, three dark pebbles and two grains.
    Nothing is directional, so the random-rotation blockstate breaks up the 16 px grid without turning any feature
    the wrong way; features wrap across the edges."""
    D = M_DUST
    soft = blend(D[2], D[1], 0.35)
    pale = blend(D[2], D[3], 0.7)
    c = Canvas(fill=D[2])
    # soil showing through (one tone down, irregular, wrapping)
    wpoly(c, [(9.5, 11), (14, 10.5), (17, 12), (15, 13.5), (11, 13.5)], soft)
    wpoly(c, [(1, 4.5), (4, 4), (5.5, 5.5), (3, 6.5), (0.5, 6)], soft)
    # drifted dust patches: pale body, bright lip on the upper-left edge
    for poly in ([(2, 0.5), (6.5, 0), (7.5, 2), (5, 3), (1.5, 2.5)],
                 [(7, 7), (11, 6.5), (12, 8.5), (9.5, 10), (6.5, 9)],
                 [(13.5, 2), (16.5, 1.5), (17.5, 3.5), (14.5, 4.5)],
                 [(-0.5, 9.5), (2.5, 9), (3, 11), (0, 11.5)]):
        wpoly(c, poly, pale)
    for x, y in ((3, 1), (4, 0), (5, 0), (8, 7), (9, 7), (7, 8), (14, 2), (15, 2), (0, 10), (1, 9)):
        wpx(c, x, y, D[4])
    pebble(c, 12, 4, 'small', M_ROCK, soft)
    pebble(c, 3, 12, 'flat', M_ROCK, soft)
    pebble(c, 7, 4, 'grain', M_ROCK, soft)
    pebble(c, 13, 14, 'grain', M_ROCK, soft)
    pebble(c, 9, 13, 'grain', M_BAS, soft)
    return c


def mars_regolith_side():
    """Regolith side: rust-red soil with dark buried pebbles under a fine lighter dust rim (two rows, with a soft
    uneven lower edge that wraps), a faint compaction layer lower down."""
    S, D = M_SOIL, M_DUST
    c = Canvas(fill=S[2])
    lo = blend(S[2], S[1], 0.4)
    hi = blend(S[2], S[3], 0.5)
    # compaction layers (gentle waves, one tone apart)
    for y0, ph in ((8, 3), (13, 11)):
        for x in range(16):
            yy = y0 + (1 if (x + ph) % 16 in (2, 3, 4, 5, 6, 10, 11) else 0)
            wpx(c, x, yy, lo)
            wpx(c, x, yy - 1, hi)
    # dust rim: two rows of butterscotch with a drip edge
    drip = [1, 1, 2, 2, 1, 1, 1, 2, 1, 1, 1, 2, 2, 1, 1, 1]
    for x in range(16):
        c.px(x, 0, blend(D[3], S[2], 0.25))
        if drip[x] == 2:
            c.px(x, 1, blend(D[2], S[2], 0.45))
        c.px(x, drip[x], blend(D[1], S[2], 0.6))
    pebble(c, 2, 5, 'small', M_ROCK, lo)
    pebble(c, 10, 9, 'flat', M_ROCK, lo)
    pebble(c, 6, 13, 'grain', M_ROCK, lo)
    pebble(c, 13, 4, 'grain', M_BAS, lo)
    return c


def mars_regolith_bottom():
    """Regolith underside: plain packed rust soil with a few pebbles, no dust."""
    S = M_SOIL
    c = Canvas(fill=S[2])
    lo = blend(S[2], S[1], 0.4)
    wpoly(c, [(3, 2), (8, 1.5), (9, 3.5), (4, 4)], blend(S[2], S[3], 0.45))
    wpoly(c, [(10, 9), (15, 9.5), (14, 11.5), (9.5, 11)], blend(S[2], S[3], 0.45))
    pebble(c, 11, 3, 'small', M_ROCK, lo)
    pebble(c, 2, 9, 'flat', M_ROCK, lo)
    pebble(c, 7, 13, 'grain', M_ROCK, lo)
    return c


def mars_dust_top_b():
    """Second ripple layout for dust fields (different crest heights, phases and breaks)."""
    return mars_dust_top(((1, 9, 1.0, (5, 6)), (6, 2, 1.3, (12,)), (11, 13, 1.2, (1, 2, 3))))


def mars_dust_top(crests=None):
    """Fine pale ochre-pink dust with soft wind ripples: three gently waving crests (lit windward pixel, soft lee
    shadow) that continue into the next block, each with a gap where the ripple dies out and a short side crest,
    so a dust field reads as rippled sand without hard stripes."""
    F = M_FINE
    c = Canvas(fill=F[2])
    lee = blend(F[2], F[1], 0.5)
    crest = blend(F[2], F[3], 0.8)
    # (base y, phase, amplitude, x positions where the crest is missing)
    for y0, ph, amp, gaps in crests or ((2, 0, 1.2, (11, 12)), (7, 5, 1.4, (3,)), (12, 10, 1.1, (7, 8, 9))):
        for x in range(16):
            if x in gaps:
                continue
            y = y0 + round(amp * math.sin(2 * math.pi * (x + ph) / 16))
            wpx(c, x, y, crest)
            wpx(c, x, y + 1, lee)
    # short secondary crests in the troughs and a few brighter grains on the crests
    for x0, y0, n in ((12, 5, 3), (4, 10, 2), (8, 15, 3)):
        for k in range(n):
            wpx(c, x0 + k, y0, blend(F[2], F[3], 0.5))
    for x, y in ((5, 1), (14, 7), (2, 13)):
        wpx(c, x, y, F[4])
    return c


def mars_dust_side():
    """Dust from the side: very fine settled layers (alternating soft tones, 1-2 px), no stones."""
    F = M_FINE
    c = Canvas(fill=F[2])
    lo = blend(F[2], F[1], 0.4)
    hi = blend(F[2], F[3], 0.6)
    for y0, ph, col in ((0, 0, hi), (3, 6, lo), (6, 2, hi), (9, 12, lo), (12, 8, hi), (14, 4, lo)):
        for x in range(16):
            yy = y0 + (1 if (x + ph) % 16 < 6 else 0)
            wpx(c, x, yy, col)
    return c


MROCK_PLANES = [  # Mars bedrock: big tilted slabs (different cut from the lunar rock)
    (3, [(-0.5, 1), (6, -0.5), (9.5, 2), (7, 6), (1.5, 6.5)]),
    (1, [(11, 5), (15, 4.5), (14.5, 7.5), (12.5, 8)]),
    (3, [(4, 9), (10, 8.5), (11.5, 13), (6.5, 16.5), (2.5, 14)]),
]
# a softer ramp for the bedrock face so a cliff of it does not read as a checkerboard
M_ROCK_FACE = [hexc('3a1e17'), hexc('512c22'), hexc('5e3428'), hexc('6c3e30'), hexc('85563f')]


def mars_rock():
    """Mars bedrock: dusky red-brown stone in angular raised and sunken slabs with sharp-cornered cracks and a few
    dust-filled pits (the pit bottoms catch butterscotch dust)."""
    R = M_ROCK_FACE
    c = planes(R, 2, MROCK_PLANES)
    crack(c, [(9, 4), (11, 6), (11, 8)], M_ROCK)
    crack(c, [(1, 9), (3, 10), (3, 12)], M_ROCK)
    crack(c, [(13, 11), (14, 13)], M_ROCK)
    for x, y in ((5, 3), (13, 6), (8, 13)):
        c.px(x, y, R[1])
        c.px(x + 1, y, M_DUST[1])
        c.px(x + 1, y + 1, R[4])
    return c


def layered_sediment_side(variant=0):
    """Canyon wall: fine laminated ochre sandstone. Low-contrast, gently wavy laminae and one or two thin darker
    partings, so a wall of it reads as one massive bed (the big strata come from the world generator, which bands it
    with rock and clay) instead of a 16-pixel stripe repeat. Variant 1 shifts and mirrors the laminae."""
    c = Canvas(fill=SED['o'])
    light = blend(SED['o'], SED['O'], 0.7)
    lighter = blend(SED['O'], SED['t'], 0.5)
    dark = blend(SED['o'], SED['k'], 0.8)
    parting = blend(SED['k'], SED['r'], 0.35)
    lines = [(1, light, 0.8, 0), (4, dark, 0.6, 3), (6, lighter, 1.0, 7), (9, light, 0.7, 11), (12, parting, 0.5, 5),
             (14, light, 0.9, 2)]
    if variant:
        lines = [(0, dark, 0.6, 9), (3, lighter, 0.9, 1), (7, light, 0.7, 6), (10, parting, 0.6, 13), (13, light, 1.0, 4)]
    for y0, col, amp, ph in lines:
        for x in range(16):
            xx = 15 - x if variant else x
            y = y0 + round(amp * math.sin(2 * math.pi * (xx + ph) / 16))
            if (x * 7 + y0 * 3) % 11 == 0:       # laminae pinch out here and there
                continue
            wpx(c, x, y, col)
    # a few sand grains and a small pebble
    for x, y in ((3, 2), (11, 5), (7, 11), (14, 13)):
        wpx(c, (x + 5 * variant) % 16, y, blend(SED['o'], SED['C'], 0.4))
    wpx(c, (9 + 4 * variant) % 16, 8, SED['r'])
    wpx(c, (10 + 4 * variant) % 16, 8, blend(SED['r'], SED['o'], 0.5))
    return c


def layered_sediment_side_b():
    return layered_sediment_side(1)


def layered_sediment_top():
    """Top of a sediment block: plain ochre with faint cross-bedding (long shallow light arcs)."""
    c = Canvas(fill=SED['o'])
    lit = SED['O']
    lo = blend(SED['o'], SED['k'], 0.6)
    for x0, y0, row in ((0, 2, 'llll.......llll'), (3, 3, '...dddd'), (6, 7, 'lllllll'), (10, 8, '..ddd'),
                        (12, 12, 'lllllll'), (2, 13, 'ddd'), (1, 10, 'll')):
        for k, ch in enumerate(row):
            if ch == 'l':
                wpx(c, x0 + k, y0, lit)
            elif ch == 'd':
                wpx(c, x0 + k, y0, lo)
    return c


def mars_basalt_side():
    """Basalt from the side: columnar jointing - three columns of different width separated by dark joints (lit
    left lip on each column) and broken by horizontal cross-joints at different heights."""
    B = M_BAS
    c = Canvas(fill=B[2])
    joints = [0, 6, 11]
    for x in range(16):
        if x in joints:
            for y in range(16):
                c.px(x, y, B[0])
        elif x - 1 in joints:
            for y in range(16):
                c.px(x, y, B[3])
        elif x + 1 in joints or x == 15:
            for y in range(16):
                c.px(x, y, B[1])
    # cross-joints per column: (x0, x1, y)
    for x0, x1, y in ((1, 5, 4), (7, 10, 12), (12, 15, 7), (1, 5, 13)):
        for x in range(x0, x1 + 1):
            c.px(x, y, B[0])
            c.px(x, y + 1, B[3] if x != x1 else B[2])
    for x, y in ((3, 8), (9, 4), (13, 12)):       # a few vesicles
        c.px(x, y, B[0])
        c.px(x + 1, y + 1, B[4])
    return c


def mars_basalt_top():
    """Basalt column tops: a tiling of irregular polygonal (mostly six-sided) column ends separated by dark joints;
    each end is lit on its upper-left joint edge."""
    B = M_BAS
    c = Canvas(fill=B[2])
    # cell membership by hand-drawn map (letters = columns); joints are drawn where neighbours differ
    cells = [
        'AAAAABBBBBBCCCCA',
        'AAAAABBBBBBCCCCA',
        'AAAAABBBBBBBCCCA',
        'AAAADDBBBBBBCCCA',
        'EEEDDDDBBBBFFFFE',
        'EEEDDDDDDBFFFFFE',
        'EEEDDDDDDGFFFFFE',
        'EEEEDDDDGGGFFFFE',
        'EEEEHHHGGGGGFFFE',
        'IIIHHHHGGGGGGJJI',
        'IIIHHHHHGGGGJJJI',
        'IIIHHHHHHKKKJJJI',
        'AIIIHHHHKKKKJJJA',
        'AAIIIHHKKKKKJJJA',
        'AAAAALKKKKKKJCCA',
        'AAAAALLLLBBBBCCA',
    ]
    tones = {'A': 2, 'B': 3, 'C': 2, 'D': 2, 'E': 3, 'F': 2, 'G': 3, 'H': 3, 'I': 2, 'J': 3, 'K': 2, 'L': 3}
    for y in range(16):
        for x in range(16):
            k = cells[y][x]
            up, left = cells[(y - 1) % 16][x], cells[y][(x - 1) % 16]
            down, right = cells[(y + 1) % 16][x], cells[y][(x + 1) % 16]
            col = B[tones[k]]
            if down != k or right != k:
                col = B[0]                          # joint
            elif up != k or left != k:
                col = B[min(4, tones[k] + 1)]       # lit lip
            c.px(x, y, col)
    return c


def volcanic_cinder():
    """Black-red porous cinder: clustered vesicles (dark pits with a lit lower-right rim, since light falls into
    them from the top-left), slightly raised red-brown crusts and four tiny orange glints."""
    C = M_CIN
    c = Canvas(fill=C[2])
    wpoly(c, [(1, 1), (6, 0.5), (7, 3), (3, 4.5)], C[3])
    wpoly(c, [(9, 7), (14.5, 6), (16.5, 9), (12, 11)], C[3])
    wpoly(c, [(2, 11), (6, 10), (7.5, 13.5), (3, 14.5)], C[3])
    pits = {
        'p3': ['.00.', '0001', '0014', '.14.'],
        'p2': ['00.', '014', '.4.'],
        'p1': ['01', '14'],
    }
    pal = {'0': C[0], '1': C[1], '4': C[4]}
    for kind, x, y in (('p3', 9, 1), ('p2', 3, 6), ('p1', 13, 12), ('p2', 7, 12), ('p1', 1, 1), ('p1', 12, 8),
                       ('p3', 0, 8), ('p1', 6, 3), ('p2', 14, 3)):
        wgrid(c, pits[kind], pal, x, y)
    for x, y, k in ((5, 2, 1), (11, 10, 2), (3, 13, 0)):
        wpx(c, x, y, M_GLINT[k])
    return c


def polar_ice_side():
    """Polar layered deposit seen from the side: blue-white water ice in bands of different clarity separated by
    thin dust layers (warm tan lines, one of them doubled), a lit edge on each clean band."""
    I, D = M_ICE, M_ICEDUST
    rows = ['H', 'L', 'L', 'M', 'd', 'L', 'L', 'L', 'M', 'D', 'd', 'H', 'L', 'M', 'M', 'e']
    pal = {'H': I[4], 'L': I[3], 'M': I[2], 'd': D[1], 'D': D[0], 'e': D[2]}
    c = Canvas()
    for y, ch in enumerate(rows):
        for x in range(16):
            c.px(x, y, pal[ch])
    # dust layers are not perfectly flat: one-pixel undulations, and a few pale ice crystals catching light
    for x in (3, 4, 5, 12, 13):
        c.px(x, 4, I[2])
        c.px(x, 3, D[1])
    for x in (8, 9, 10):
        c.px(x, 10, I[3])
        c.px(x, 11, D[1])
    for x, y in ((6, 1), (13, 6), (2, 7), (10, 13)):
        c.px(x, y, I[4])
        c.px(x + 1, y + 1, I[1])
    return c


def polar_ice_top():
    """Polar cap surface: white-blue ice crust with a few faint dust swirls and frost cracks (lit lip below the
    crack), mostly clean so a large cap reads bright."""
    I, D = M_ICE, M_ICEDUST
    c = Canvas(fill=I[3])
    wpoly(c, [(0, 0), (7, -0.5), (6, 3), (1, 3.5)], I[4])
    wpoly(c, [(9, 8), (16.5, 7), (16, 11), (11, 11.5)], I[4])
    for x0, y0, row in ((10, 2, 'dddd'), (3, 7, 'ddd'), (1, 12, 'ddddd'), (12, 14, 'dd')):
        for k, ch in enumerate(row):
            wpx(c, x0 + k + (1 if k > 2 else 0), y0 + (1 if k > 2 else 0), blend(D[2], I[3], 0.6))
    soft = [I[2], I[2], I[2], I[4], I[4]]
    crack(c, [(5, 9), (7, 11), (7, 13)], soft)
    crack(c, [(13, 3), (14, 5)], soft)
    return c


def subsurface_ice():
    """Buried ice: rust bedrock (Mars rock slabs) holding clear pale-blue ice lenses - flat lens shapes lying with the
    strata, lit along their upper-left edge with a bright glint, a darker blue underside."""
    c = mars_rock()
    L = M_LENS
    pal = {'0': L[0], '1': L[1], '2': L[2], '3': L[3], '4': L[4], 'r': M_ROCK[1]}
    wgrid(c, ['..33333...',
              '.3442222r.',
              '342222221r',
              '.11222111r',
              '..r1111rr.'], pal, 1, 1)
    wgrid(c, ['.3333..',
              '344221r',
              '.11111r',
              '..rrr..'], pal, 8, 9)
    wgrid(c, ['33.', '421', '.1r'], pal, 13, 5)
    wgrid(c, ['332', '11r'], pal, 2, 12)
    return c


def hematite_ore():
    """Mars bedrock with hematite concretions ("blueberries"): round dark steel-grey/purple spheres of three sizes,
    each with a bright specular point at the upper left and a dark lower-right edge, a few in clusters."""
    c = mars_rock()
    H = M_HEM
    pal = {'0': H[0], '1': H[1], '2': H[2], '3': H[3], '4': H[4], 's': M_ROCK[0]}
    big = ['.111.', '13221', '14221', '12210', '.000s']
    mid = ['.11.', '1421', '1210', '.00s']
    small = ['13', '10']
    tiny = ['4']
    for shape, x, y in ((big, 2, 2), (mid, 10, 1), (small, 7, 6), (mid, 11, 10), (small, 3, 11), (small, 6, 13),
                        (small, 14, 6), (tiny, 9, 9), (tiny, 1, 8), (small, 13, 14)):
        wgrid(c, shape, pal, x, y)
    return c


def ferric_clay():
    """Smooth brick-red ferric clay: broad flat tone with faint lighter laminations (long hairlines at uneven spacing)
    and one short desiccation crack."""
    C = M_CLAY
    c = Canvas(fill=C[2])
    lam = blend(C[2], C[3], 0.55)
    lam2 = blend(C[2], C[4], 0.45)
    for y0, x0, n, col in ((1, 3, 12, lam), (4, 9, 11, lam2), (7, 0, 9, lam), (10, 6, 13, lam2), (13, 12, 10, lam),
                           (14, 1, 5, lam2)):
        for k in range(n):
            wpx(c, x0 + k, y0, col)
    crack(c, [(4, 11), (5, 12), (5, 13)], [C[0], C[1], C[2], blend(C[3], C[2], 0.5), C[4]])
    c.px(12, 6, C[1])
    c.px(13, 6, C[4])
    return c


# ============================================================================================ machines

WTR = {'5': WATER[1], '6': WATER[2], '7': WATER[3], '8': WATER[4], '9': WATER[0]}


def _extractor_front(on):
    """Water extractor front: a drill column down the middle (graphite motor head over a recessed channel holding a
    fluted titanium drill rod), a water-drop emblem and a status lamp on the left, a tall blue water gauge on the
    right. Running: the flutes have turned (shifted phase), the head lamp and the gauge glow, the lamp is green."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLL433332LLLLD',
        'HLLLL3SSSS1L111D',
        'HLL7L211111L1.1D',
        'HLL77D1jS1HL1.1D',
        'HL778D1Sj1HL1.1D',
        'HL668D1jS1HL1.1D',
        'HLL6LD1Sj1HL1.1D',
        'HLLLLD1jS1HL1.1D',
        'HLLLLD1Sj1HL1.1D',
        'HLLLLD1jS1HL1.1D',
        'HLLLLD1Sj1HL111D',
        'HL.LLD10j1HLLLLD',
        'HLLLLDHHHHHLLLLD',
        'LDDDDDDDDDDDDDDD',
    ]
    if on:
        rows = [r.replace('jS', '#s').replace('Sj', 'jS').replace('#s', 'Sj') if 5 <= k <= 12 else r
                for k, r in enumerate(rows)]
    c = rows16(rows, WTR)
    for y in range(4, 12):                       # gauge: 8 px; idle shows the last reading, dim
        if on:
            col = WATER[4] if y == 4 else (WATER[3] if y < 7 else WATER[2])
        else:
            col = WATER[1] if y >= 8 else G[2]
        c.px(13, y, col)
    if on:
        c.px(7, 3, CY[4]); c.px(8, 3, CY[3])     # head work light
        c.px(2, 13, SH_GREEN[4])
        c.px(8, 13, WATER[3])                    # meltwater glint at the bit
    else:
        c.px(2, 13, G[2])
    return c


def water_extractor_front():
    return _extractor_front(False)


def water_extractor_front_on():
    return _extractor_front(True)


def water_extractor_side():
    """Side: a recessed vent panel (slots) above a horizontal water line with a blue band and a valve wheel."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLDDDDDDDDDDDLLD',
        'HLD111111111HLLD',
        'HLDLLLLLLLLLHLLD',
        'HLD111111111HLLD',
        'HLDLLLLLLLLLHLLD',
        'HLD111111111HLLD',
        'HLHHHHHHHHHHHLLD',
        'HLLLLLLLLL434LLD',
        '4333333333303333',
        '6666666666303666',
        '2111111111434111',
        'HLLLLLLLLLL3LLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ], WTR)
    c.px(5, 11, WATER[4])
    c.px(6, 11, WATER[3])
    return c


def water_extractor_top():
    """Top: graphite motor plate with the drill bore (lit far rim, dark throat, titanium shaft), four bolts and a
    blue water outlet stub in the corner."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL433333333332LD',
        'HL3.2222222212LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL322222222222LD',
        'HL3.2222222212LD',
        'HL211111111111LD',
        'HLLLLLLLLLLL87LD',
        'LDDDDDDDDDDD65DD',
    ], WTR)
    circle(c, 7.5, 7.5, 2.6, 3.8, lambda x, y, d, s: G[1] if s > 1 else (G[4] if s < -1 else G[3]))
    circle(c, 7.5, 7.5, -1, 2.6, lambda x, y, d, s: G[0])
    grid(c, ['jS', 'Ss'], X, 7, 7)
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, G[4])
    return c


def _processor_front(on):
    """Atmospheric processor front: two sight-glass tanks in graphite frames - blue water on the left, orange fuel on
    the right - joined by a manifold pipe, with a cyan process arrow between them. Running: both tanks are fuller and
    glow, bubbles rise, the arrow and lamp light up."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL43332LL43332LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL1zzz1LL1zzz1LD',
        'HL2111243211112D',
        'HL433333333332LD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ]
    c = rows16(rows, {'z': hexc('0b1620')})
    water_top, fuel_top = (5, 6) if on else (8, 10)
    for y in range(3, 12):
        if y >= water_top:
            hi = y == water_top
            c.px(3, y, WATER[4] if (hi or on) else WATER[3])
            c.px(4, y, WATER[3] if hi else WATER[2])
            c.px(5, y, WATER[2] if hi else WATER[1])
        if y >= fuel_top:
            hi = y == fuel_top
            c.px(10, y, O[4] if (hi or on) else O[3])
            c.px(11, y, O[3] if hi else O[2])
            c.px(12, y, O[2] if hi else O[1])
    if on:
        for x, y in ((4, 8), (5, 10), (11, 9), (12, 7), (11, 11)):
            c.px(x, y, W[4])                       # rising bubbles
        grid(c, ['c.', 'ec', 'c.'], X, 7, 6)
        c.px(7, 10, SH_GREEN[4]); c.px(8, 10, SH_GREEN[3])
    else:
        grid(c, ['a.', 'ba', 'a.'], X, 7, 6)
        c.px(7, 10, G[2]); c.px(8, 10, G[1])
    return c


def atmospheric_processor_front():
    return _processor_front(False)


def atmospheric_processor_front_on():
    return _processor_front(True)


def atmospheric_processor_side():
    """Side: a navy compressor plate with a ribbed CO2 intake (orange caution corner) over two horizontal process
    lines - blue water in, orange fuel out."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLvvvvvvvvvvvLLD',
        'HLv3n3n3n3n3NHLD',
        'HLv3n3n3n3n3NHLD',
        'HLv3n3n3n3n3NHLD',
        'HLv3n3n3n3n3NHLD',
        'HLvNNNNNNNNpONHD',
        'HLHHHHHHHHHHHHLD',
        'HLLLLLLLLLLLLLLD',
        '7777777777777777',
        '5555555555555555',
        'HLLLLLLLLLLLLLLD',
        'pppppppppppppppp',
        'oooooooooooooooo',
        'LDDDDDDDDDDDDDDD',
    ], WTR)
    for x in range(1, 16, 5):
        c.px(x, 10, G[3]); c.px(x, 11, G[2])       # pipe clamps
        c.px(x + 2, 13, G[3]); c.px(x + 2, 14, G[2])
    return c


def atmospheric_processor_top():
    """Top: the intake grille - a square of deep louvres (dark slot, lit slat lip) in a graphite frame, a coarse
    dust screen bar across the middle and four corner screws."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL433333333332LD',
        'HL300000000001LD',
        'HL344444444441LD',
        'HL300000000001LD',
        'HL344444444441LD',
        'HL322222222221LD',
        'HL344444444441LD',
        'HL300000000001LD',
        'HL344444444441LD',
        'HL300000000001LD',
        'HL344444444441LD',
        'HL211111111111LD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, W[1])
    c.px(13, 7, O[3])
    return c


def _fuelcell_front(on):
    """Fuel cell generator front: graphite casing with an orange fuel port (round cap in an orange ring, hazard
    ticks) on the left and a stack of white heat-sink fins on the right. Running: the gaps between the fins glow
    orange-red from the hot stack, the ring and the lamp light up."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[4]); c.vline(0, 0, 15, G[4])
    c.hline(1, 15, 15, G[0]); c.vline(15, 1, 15, G[0])
    c.hline(1, 14, 1, G[3]); c.vline(1, 1, 14, G[3])
    # fuel port
    circle(c, 4.5, 6.0, 2.5, 3.6, lambda x, y, d, s: (O[4] if on else O[3]) if s > 1 else
           ((O[2] if on else O[1]) if s < -1 else O[2]))
    circle(c, 4.5, 6.0, -1, 2.5, lambda x, y, d, s: G[4] if s > 1 else (G[1] if s < -1 else G[3]))
    c.px(4, 6, G[0]); c.px(5, 6, G[1])
    for x in (2, 3, 5, 6):                       # hazard ticks under the port
        c.px(x, 11, SH_ORANGE[2] if x % 2 == 0 else hexc('15171b'))
    c.px(4, 11, hexc('15171b'))
    # heat-sink fins x8..13, rows 2..13 (fin: lit tip on the left, white body; gap: dark or glowing)
    for y in range(2, 14):
        fin = y % 2 == 0
        for x in range(8, 14):
            if fin:
                col = W[4] if x == 8 else (W[3] if x < 12 else W[2])
            else:
                col = (HEAT_GLOW[0] if 9 <= x <= 11 else HEAT_GLOW[1]) if on else G[0]
            c.px(x, y, col)
    c.px(4, 13, SH_GREEN[4] if on else G[1])
    c.px(5, 13, SH_GREEN[2] if on else G[1])
    return c


HEAT_GLOW = [hexc('ffb04a'), hexc('e0602a')]


def fuel_cell_generator_front():
    return _fuelcell_front(False)


def fuel_cell_generator_front_on():
    return _fuelcell_front(True)


def fuel_cell_generator_side():
    """Side: graphite casing carrying a row of vertical white cooling fins between two graphite rails, an orange fuel
    line along the bottom."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[4]); c.vline(0, 0, 15, G[4])
    c.hline(1, 15, 15, G[0]); c.vline(15, 1, 15, G[0])
    for x in range(1, 15):
        c.px(x, 2, G[3]); c.px(x, 11, G[1])
    for x in range(2, 14):
        for y in range(3, 11):
            if x % 3 == 2:
                c.px(x, y, W[4] if y == 3 else W[3])
            elif x % 3 == 0:
                c.px(x, y, W[2] if y > 3 else W[3])
            else:
                c.px(x, y, G[0])
    for x in range(1, 15):
        c.px(x, 13, O[3]); c.px(x, 14, O[1])
    c.px(7, 13, G[3]); c.px(7, 14, G[2])
    return c


def fuel_cell_generator_top():
    """Top: graphite casing with a round fan guard (concentric bars over dark), an orange filler cap and a white fin
    edge along the front."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[4]); c.vline(0, 0, 15, G[4])
    c.hline(1, 15, 15, G[0]); c.vline(15, 1, 15, G[0])
    circle(c, 8.5, 7.5, -1, 5.0, lambda x, y, d, s: G[0] if int(d + 0.5) % 2 else (G[4] if s > 0 else G[3]))
    circle(c, 8.5, 7.5, -1, 1.1, lambda x, y, d, s: G[4])
    grid(c, ['pO', 'Oo'], X, 1, 1)
    for x in range(1, 15):
        c.px(x, 14, W[3] if x % 2 else W[1])
    return c


def battery_bank_side():
    """Battery bank (every side): a tall white cabinet holding three stacked navy cell modules (lit top edge, white
    grip, green module LED) and a vertical charge bar - green fill, amber at the current level, dark above."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLvvvvvvvvvL11LD',
        'HLNNLLLNNhNLzzLD',
        'HLnnnnnnnnnLzzLD',
        'HLLLLLLLLLLLllLD',
        'HLvvvvvvvvvLhGLD',
        'HLNNLLLNNhNLhGLD',
        'HLnnnnnnnnnLhGLD',
        'HLLLLLLLLLLLhGLD',
        'HLvvvvvvvvvLhGLD',
        'HLNNLLLNNhNLhGLD',
        'HLnnnnnnnnnLhGLD',
        'HLLLLLLLLLLL11LD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ], {'h': SH_GREEN[3], 'G': SH_GREEN[2], 'z': hexc('0b1620'), 'l': g2.AMBER[3]})
    for y in (3, 7, 11):
        c.px(9, y, SH_GREEN[4])
    return c


def battery_bank_top():
    """Top: white cabinet lid with three module vent slots, two lifting eyes and a navy cable gland."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL33LLLLLLLL33LD',
        'HL32LLLLLLLL32LD',
        'HLLLLLLLLLLLLLLD',
        'HLL2222222222LLD',
        'HLLHHHHHHHHHHLLD',
        'HLL2222222222LLD',
        'HLLHHHHHHHHHHLLD',
        'HLL2222222222LLD',
        'HLLHHHHHHHHHHLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLvVLLLLLLD',
        'HLLLLLLNnLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def _pad_top(on):
    """Charging pad top: graphite deck plate inside a yellow-black hazard border, approach chevrons front and back,
    and a teal plug-socket marker in the middle (ring around a charge bolt). Charging: the socket and chevrons glow."""
    c = Canvas(fill=G[2])
    k = hexc('15171b')
    for y in range(16):
        for x in range(16):
            if x < 2 or x > 13 or y < 2 or y > 13:
                c.px(x, y, g2.SAFETY_Y[3] if ((x + y) // 2) % 2 == 0 else k)
    for x in range(2, 14):
        c.px(x, 2, G[3]); c.px(x, 13, G[1])
    for y in range(2, 14):
        c.px(2, y, G[3]); c.px(13, y, G[1])
    for x in (5, 10):                            # deck plate seams
        for y in range(3, 13):
            if not (5 <= y <= 10):
                c.px(x, y, G[1])
    lit_ring = (T[4], T[3], T[2]) if on else (T[3], T[2], T[1])
    circle(c, 7.5, 7.5, 2.2, 3.4, lambda x, y, d, s: lit_ring[0] if s > 1 else (lit_ring[2] if s < -1 else lit_ring[1]))
    circle(c, 7.5, 7.5, -1, 2.2, lambda x, y, d, s: (T[1] if on else G[0]))
    for x, y in ((8, 6), (7, 7), (8, 7), (7, 8), (6, 9)):     # charge bolt
        c.px(x, y, CY[4] if on else T[2])
    chev = CY[3] if on else G[3]
    for x, y in ((6, 3), (7, 4), (8, 4), (9, 3), (6, 12), (7, 11), (8, 11), (9, 12)):
        c.px(x, y, chev)
    return c


def vehicle_charging_pad_top():
    return _pad_top(False)


def vehicle_charging_pad_top_on():
    return _pad_top(True)


def vehicle_charging_pad_side():
    """Pad edge (rows 14..15 are the 2 px rim: hazard stripes over a dark lip); rows 0..13 plain graphite plate for
    the underside."""
    c = Canvas(fill=G[2])
    k = hexc('15171b')
    for y in range(14):
        for x in range(16):
            c.px(x, y, G[2] if (x // 4 + y // 4) % 2 else blend(G[2], G[1], 0.4))
    for x in range(16):
        c.px(x, 14, g2.SAFETY_Y[3] if (x // 2) % 2 == 0 else k)
        c.px(x, 15, G[1])
    return c


def _garage_sheet(on):
    """Garage console sheet (status-display layout: bezel rows 0..2 and 14..15, screen x2..13 y3..13): a rover in
    side view (cabin glass, body, two wheels, mast), a charge bar with a lightning bolt and two status ticks. Off:
    the same screen dimmed."""
    rows = [
        'HHHHHHHHHHHHHHHH',
        'HHHHHHHHHHHHHHHL',
        'HHHHHHHHHHHHHHLD',
        'HH____________LD',
        'HH______cccc_eLD',
        'HH_____cBBac_cLD',
        'HH_cccccccccc_LD',
        'HH_cbbbbbbbbc_LD',
        'HH___cc____cc_LD',
        'HH___bb____bb_LD',
        'HH____________LD',
        'HH_hhhhhGgg_y_LD',
        'HH____________LD',
        'HH_u_u_______TLD',
        'HMMMMMMMMMMMMMMD',
        'DDDDDDDDDDDDDDDD',
    ]
    if on:
        pal = {'_': hexc('061620'), 'c': CY[3], 'b': CY[2], 'B': CY[4], 'a': CY[3], 'e': CY[4],
               'h': SH_GREEN[4], 'G': SH_GREEN[3], 'g': SH_GREEN[1], 'y': g2.SAFETY_Y[3], 'u': CY[3], 'T': CY[2]}
    else:
        pal = {'_': hexc('050c12'), 'c': CY[1], 'b': hexc('0d3440'), 'B': CY[1], 'a': hexc('0d3440'),
               'e': CY[1], 'h': hexc('16331b'), 'G': hexc('16331b'), 'g': hexc('0e1f12'), 'y': hexc('3a3016'),
               'u': hexc('0d3440'), 'T': hexc('0d3440')}
    return rows16(rows, pal)


def garage_console():
    return _garage_sheet(False)


def garage_console_on():
    return _garage_sheet(True)


def survey_beacon_sheet():
    """Survey beacon sheet. Lamp (tinted in game, so drawn in greys): side band x0..3 y0..1 (fresnel ridges), top
    x0..3 y2..5 (lens with a bright core). White cap x4..7 (side row 0, top rows 1..3), graphite collar x8..11 (side
    row 0, top rows 1..3), titanium post x12..13 with an orange band, graphite legs x14..15, graphite hub and feet
    x0..7 y8..15."""
    c = Canvas(fill=W[3])
    g = [hexc('ffffff'), hexc('ececec'), hexc('d4d4d4'), hexc('b8b8b8')]
    for x in range(4):
        c.px(x, 0, (g[0], g[1], g[0], g[2])[x])
        c.px(x, 1, (g[1], g[2], g[1], g[3])[x])
    grid(c, ['abba', 'bccb', 'bccb', 'abbd'], {'a': g[1], 'b': g[0], 'c': g[0], 'd': g[2]}, 0, 2)
    c.px(1, 3, hexc('ffffff')); c.px(2, 4, g[1])
    for x in range(4, 8):
        c.px(x, 0, (W[4], W[3], W[3], W[2])[x - 4])
    grid(c, ['HLL.', 'LLM.', 'LMD.'], X, 4, 1)
    for x in range(8, 12):
        c.px(x, 0, (G[4], G[3], G[3], G[2])[x - 8])
    grid(c, ['433.', '321.', '311.'], X, 8, 1)
    for y in range(16):
        c.px(12, y, SH_TITAN[3]); c.px(13, y, SH_TITAN[2])
        c.px(14, y, G[3]); c.px(15, y, G[2])
    for y in (4, 5):
        c.px(12, y, O[3]); c.px(13, y, O[2])
    for y in range(8, 16):
        for x in range(8):
            c.px(x, y, (G[4] if y == 8 else G[3] if x < 2 else G[2]) if y < 15 else G[1])
    c.px(3, 11, T[3]); c.px(4, 11, T[2])        # teal status dot on the hub
    return c


def lab_bench_top():
    """Worktop: pale grey chemical-resistant surface with a white lit edge, a faint teal measuring grid in one
    corner and a dark sample mat where the tubes stand."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLMMMMMMMMMMMMLD',
        'HLM,M,M,MMMMMMLD',
        'HLM;;;;;MMMMMMLD',
        'HLM,M,M,MMMMMMLD',
        'HLM;;;;;MMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLMMMMMMMMMMMMLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    return c


def lab_bench_side():
    """Bench sheet: worktop edge (row 0 white lip, row 1 teal band), cabinet panel (x0..15, y2..15: white with a
    lit edge and a recessed seam)."""
    c = Canvas(fill=W[3])
    for x in range(16):
        c.px(x, 0, W[4]); c.px(x, 1, T[2])
    for y in range(2, 16):
        for x in range(16):
            col = W[3]
            if x == 0 or y == 2:
                col = W[4]
            elif x == 15 or y == 15:
                col = W[1]
            elif y == 8:
                col = W[2]
            c.px(x, y, col)
    return c


def lab_bench_parts():
    """Bench parts sheet. Drawer front x0..5 y0..10 (three drawers with teal pulls), graphite leg x6..7 y0..10,
    microscope x8..15 y0..7 (white body, graphite stage and eyepiece, cyan lens), sample tubes x8..15 y8..11
    (clear glass over coloured samples: Mars soil, water, fuel, teal reagent), tube rack x0..7 y12..15."""
    c = Canvas(fill=W[3])
    grid(c, [
        'HHHHHL',
        'HLLLLD',
        'HLuTLD',
        'HLLLLD',
        'MDDDDD',
        'HLLLLD',
        'HLuTLD',
        'HLLLLD',
        'MDDDDD',
        'HLuTLD',
        'MDDDDD',
    ], X, 0, 0)
    for y in range(11):
        c.px(6, y, G[3]); c.px(7, y, G[2])
    grid(c, [
        'HHLL3221',
        'HLLM3221',
        'HLMD4332',
        'LLMD2110',
        '43322100',
        '32211000',
        'HLLLLLMD',
        'LMMMMMDD',
    ], X, 8, 0)
    c.px(13, 2, CY[3]); c.px(14, 2, CY[2])
    tubes = [(M_SOIL[3], M_SOIL[2]), (WATER[3], WATER[2]), (O[3], O[2]), (T[3], T[2])]
    for k, (hi, lo) in enumerate(tubes):
        x = 8 + 2 * k
        c.px(x, 8, hexc('e8f6fa')); c.px(x + 1, 8, hexc('c4dde4'))
        c.px(x, 9, hexc('d8eef4')); c.px(x + 1, 9, hexc('b0ccd6'))
        c.px(x, 10, hi); c.px(x + 1, 10, lo)
        c.px(x, 11, lo); c.px(x + 1, 11, lo)
    for y in range(12, 16):
        for x in range(8):
            c.px(x, y, (G[4], G[3], G[2], G[1])[y - 12])
    for x in range(8, 16):
        for y in range(12, 16):
            c.px(x, y, W[3])
    return c


def equipment_rack_front():
    """Open equipment rack: white frame around a dark interior with two white shelves. Top: a suit helmet (white
    dome, navy visor with a gold glint) beside a drill; middle: a wrench and a hammer hanging on pegs; bottom: two
    oxygen bottles."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HL000000000000MD',
        'HL0.HHHL.0000.MD',
        'HL0HLLLLM.33..MD',
        'HL0HL_vNM.4432MD',
        'HL0HL_NYMI3311MD',
        'HHHHHHHHHHHHHHHD',
        'HL001111111100MD',
        'HL0.JJ.1.4.1..MD',
        'HL0.Js..433...MD',
        'HL0.Js...3....MD',
        'HHHHHHHHHHHHHHHD',
        'HL00000000000.MD',
        'HL0.Rr.Rr.....MD',
        'HL0.QQ.QQ.....MD',
        'LDDDDDDDDDDDDDDD',
    ], {'Y': GOLD[4], '.': G[1]})


def equipment_rack_side():
    """Rack side: white side frame with the shelf ends showing (lit lip, shadowed groove) and a pegboard strip."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLMLMLMLMLMLMLLD',
        'HLLLLLLLLLLLLLLD',
        'HLMLMLMLMLMLMLLD',
        'HLLLLLLLLLLLLLLD',
        'HHHHHHHHHHHHHHHD',
        'HDDDDDDDDDDDDDDD',
        'HLLLLLLLLLLLLLLD',
        'HLMLMLMLMLMLMLLD',
        'HLLLLLLLLLLLLLLD',
        'HHHHHHHHHHHHHHHD',
        'HDDDDDDDDDDDDDDD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def equipment_rack_top():
    """Rack top: white top panel with a teal label strip at the front edge."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HL,,,,,,,,,,,,LD',
        'HL;;;;;;;;;;;;LD',
        'LDDDDDDDDDDDDDDD',
    ])


def shelter_wall():
    """Emergency shelter membrane: taut translucent pale-orange fabric with opaque white seams on the edges and a
    stitched centre seam; the fabric is slightly lighter in the middle of each panel and darker in the corner
    creases where it is pulled tight."""
    mem = (240, 150, 78, 150)
    mem_l = (248, 178, 112, 135)
    crease = (214, 112, 52, 175)
    seam, seam_d = W[4], W[2]
    c = Canvas(fill=mem)
    for y in range(16):
        for x in range(16):
            if 3 <= x <= 12 and (3 <= y <= 5 or 10 <= y <= 12):
                c.px(x, y, mem_l)
    for k in range(3):                         # corner creases (diagonal pull lines)
        for x, y in ((1 + k, 1 + k), (14 - k, 1 + k), (1 + k, 14 - k), (14 - k, 14 - k)):
            c.px(x, y, crease)
    c.hline(0, 15, 0, seam); c.vline(0, 0, 15, seam)
    c.hline(1, 15, 15, seam_d); c.vline(15, 1, 15, seam_d)
    for x in range(1, 15):
        c.px(x, 8, seam if x % 2 else (236, 228, 220, 220))
    return c


def shelter_core_side():
    """Shelter core sheet (sampled with the model's default UVs): body face x3..12 y7..15 - white unit with a lit
    top edge, a round blue oxygen gauge with a white needle, a teal band and a graphite foot; lamp band x6..9 y4..5
    (warm light), graphite collar x5..10 y6."""
    c = Canvas(fill=W[3])
    for y in range(7, 16):
        for x in range(3, 13):
            col = W[3]
            if y == 7 or x == 3:
                col = W[4]
            elif x == 12:
                col = W[2]
            if y == 13:
                col = T[2]
            if y == 15:
                col = G[2] if x not in (3, 12) else G[3]
            if y == 14:
                col = W[2]
            c.px(x, y, col)
    circle(c, 7.5, 10.0, 1.9, 2.7, lambda x, y, d, s: W[1] if s > 1 else (W[4] if s < -1 else W[2]))
    circle(c, 7.5, 10.0, -1, 1.9, lambda x, y, d, s: SH_O2[3] if s > 0.5 else SH_O2[2])
    c.px(8, 9, W[4]); c.px(7, 10, W[4])        # gauge needle
    c.px(11, 9, SH_GREEN[3])
    for x in range(6, 10):
        c.px(x, 4, (SH_WARM[4], SH_WARM[3], SH_WARM[3], SH_WARM[2])[x - 6])
        c.px(x, 5, (SH_WARM[3], SH_WARM[2], SH_WARM[2], SH_WARM[1])[x - 6])
    for x in range(5, 11):
        c.px(x, 6, G[3] if x < 8 else G[2])
    return c


def shelter_core_top():
    """Shelter core top (default UVs): white lid x3..12 with a lit edge, graphite lamp collar x5..10, warm lamp lens
    x6..9 with a bright core."""
    c = Canvas(fill=W[3])
    for y in range(3, 13):
        for x in range(3, 13):
            c.px(x, y, W[4] if (x == 3 or y == 3) else (W[2] if (x == 12 or y == 12) else W[3]))
    for y in range(5, 11):
        for x in range(5, 11):
            c.px(x, y, G[3] if (x == 5 or y == 5) else G[2])
    grid(c, ['iWWi', 'WWWw', 'WWwk', 'iwkk'], dict(X, i=SH_WARM[3], W=SH_WARM[4], w=SH_WARM[2], k=SH_WARM[1]), 6, 6)
    return c


# ============================================================================================ items

HEM = {'a': M_HEM[1], 'b': M_HEM[2], 'c': M_HEM[3], 'd': M_HEM[4], 'e': M_HEM[0],
       's': M_ROCK[3], 'S': M_ROCK[4], 'r': M_ROCK[2], 'R': M_ROCK[1]}


def raw_hematite():
    """Raw hematite: two dark steel-grey lumps with a faint purple sheen, flat fracture faces lit from the top-left
    and a red-brown streak of the earthy ore across the big lump."""
    return rows16([
        '................',
        '................',
        '................',
        '.....cdc........',
        '....cdccbb......',
        '...cdcbbbba.....',
        '...ccbbsSba.....',
        '..cdbbsSbbaa....',
        '..cbbsSbbaaa.cc.',
        '..bbsSbbbaa.cdcb',
        '..bbbbbbaaa.ccbb',
        '...bbbaaaa..cbba',
        '....aaaae...bbaa',
        '.............aa.',
        '................',
        '................',
    ], HEM, outline=True)


def hematite_concretion():
    """Hematite concretion: a nugget of rust rock with five round dark-grey "blueberries" weathering out of it, each
    with a bright specular point."""
    return rows16([
        '................',
        '................',
        '................',
        '.......SSs......',
        '.....SSssrr.....',
        '....Sscd.rcdb...',
        '...Ssscba.cba...',
        '...ssr.a.r.a.r..',
        '..Sscdbsrcdb.r..',
        '..ssccbarcbba.R.',
        '..srbba.r.aa.rR.',
        '...rraarrrrrrRR.',
        '....rrRRRRRRRR..',
        '......RRRRR.....',
        '................',
        '................',
    ], HEM, outline=True)


CER = {'k': hexc('f4e6c8'), 'K': hexc('e3cfa4'), 'j': hexc('c9ad7e'), 't': hexc('c46a3c'), 'T': hexc('a4502a'),
       'Q': hexc('7a3a1f')}


def ceramic_composite():
    """Ceramic composite: a square cream tile with a terracotta woven-fibre edge (alternating over/under stitches),
    lit top-left bevel, a shadowed lower-right bevel and a faint diagonal sheen."""
    c = rows16([
        '................',
        '................',
        '..tTtTtTtTtTtT..',
        '..TkkkkkkkkkKt..',
        '..tkKKKKKKKKjT..',
        '..TkKkKKKKKKjt..',
        '..tkKKkKKKKKjT..',
        '..TkKKKkKKKKjt..',
        '..tkKKKKKKKKjT..',
        '..TkKKKKKKKKjt..',
        '..tkKKKKKKKKjT..',
        '..TkKKKKKKKKjt..',
        '..tKjjjjjjjjjT..',
        '..TtTtTtTtTtTQ..',
        '................',
        '................',
    ], CER, outline=True)
    return c


GLASS = {'g': hexc('e2f3f8'), 'G': hexc('b9d8e2'), 'f': hexc('8fb4c2'), 'h': hexc('ffffff')}


def sample_canister():
    """Sample canister: a small clear glass cylinder (lit left edge, faint right edge, a vertical glint) between
    two white screw caps with graphite seals. Empty."""
    return rows16([
        '................',
        '................',
        '.....HHHHHL.....',
        '.....HLLLMD.....',
        '.....111111.....',
        '.....hgggGf.....',
        '.....hgggGf.....',
        '.....hgggGf.....',
        '.....hgggGf.....',
        '.....hgggGf.....',
        '.....hgggGf.....',
        '.....111111.....',
        '.....HLLLMD.....',
        '.....MMMMDD.....',
        '................',
        '................',
    ], dict(GLASS, h=GLASS['h']), outline=True)


def atmospheric_sample():
    """Atmospheric sample: the same canister filled with hazy orange Mars air (soft bands of dust-laden gas), a
    white label stripe with a teal code mark."""
    return rows16([
        '................',
        '................',
        '.....HHHHHL.....',
        '.....HLLLMD.....',
        '.....111111.....',
        '.....hppPOo.....',
        '.....hpOOOo.....',
        '.....LLLuTD.....',
        '.....hPpOOo.....',
        '.....hpOOoo.....',
        '.....hOOOoo.....',
        '.....111111.....',
        '.....HLLLMD.....',
        '.....MMMMDD.....',
        '................',
        '................',
    ], {'h': hexc('ffd8a8'), 'p': hexc('f2a868'), 'P': hexc('f7c28a'), 'O': hexc('d9824a'),
        'o': hexc('b0602f')}, outline=True)


def survey_records():
    """Survey records: a graphite data slate whose screen shows an orange geology column (stacked strata of different
    thickness) beside a falling depth trace and a small cyan readout."""
    return rows16([
        '................',
        '................',
        '..4444444444442.',
        '..4zzzzzzzzzz31.',
        '..4zPPPzzzzaz31.',
        '..4zpppzOzzzz31.',
        '..4zOOOzzOzzz31.',
        '..4zoooZzzOzz31.',
        '..4zOOOzzzzOz31.',
        '..4zpppzzzzOz31.',
        '..4zoooZzzzzO31.',
        '..4zzzzzzcbbz31.',
        '..3333333333331.',
        '..2111111u11111.',
        '................',
        '................',
    ], {'z': hexc('071019'), 'Z': hexc('071019')}, outline=True)


def vehicle_bay_schematics():
    """Vehicle bay schematics: a blueprint sheet unrolling from a paper roll on the left - deep blue with a white
    grid tick border and a white rover drawn in side elevation (body, cabin, two wheels)."""
    return rows16([
        '................',
        '................',
        '..HL............',
        '.HLMQQQQQQQQQQq.',
        '.LMDQRqQqQqQqQq.',
        '.LMDQqQQQQQQQQq.',
        '.LMDRQQQRRRRQQq.',
        '.LMDqQQRQQQQRQq.',
        '.LMDQRRRRRRRRRq.',
        '.LMDqRQQQQQQQRq.',
        '.LMDQRRRRRRRRRq.',
        '.LMDqQRRQQQRRQq.',
        '.LMDQqQqQqQqQqq.',
        '.DMDqqqqqqqqqqq.',
        '..DD............',
        '................',
    ], {'Q': hexc('1f4f9a'), 'q': hexc('163a74'), 'R': hexc('d8ecff')}, outline=True)


def exosuit_actuator_data():
    """Exosuit actuator data: a white data cartridge with a graphite contact edge (gold pins) and a teal screen
    showing a robotic joint - two limb segments meeting at a round actuator."""
    return rows16([
        '................',
        '................',
        '...HHHHHHHHHL...',
        '...HLLLLLLLLMD..',
        '...HLuzzzzzLMD..',
        '...HLzuzzzzLMD..',
        '...HLzzUUzzLMD..',
        '...HLzzUeuzLMD..',
        '...HLzzzuzzLMD..',
        '...HLzzzuuzLMD..',
        '...HLLLLLLLLMD..',
        '...HL3333333MD..',
        '...M3Y3Y3Y3Y2D..',
        '....DDDDDDDDD...',
        '................',
        '................',
    ], {'z': hexc('06201d'), 'u': T[3], 'U': T[4], 'e': T[2], 'Y': GOLD[3]}, outline=True)


def water_canister():
    """Water canister: a white jerrycan (carry handle, graphite spout) with a blue band and a white water drop on
    the band."""
    return rows16([
        '................',
        '....3333...42...',
        '....3..3..432...',
        '...HHHHHHHHL1...',
        '...HLLLLLLLMM...',
        '...HLLLLLLLMD...',
        '...H6667666MD...',
        '...6668786665...',
        '...6688886665...',
        '...5667766655...',
        '...HLLLLLLLMD...',
        '...HLLLLLLMMD...',
        '...MLLLLLLMDD...',
        '....DDDDDDDD....',
        '................',
        '................',
    ], WTR, outline=True)


def _crate(corner, icon, x0=4, y0=5):
    """Supply crate (kit items): white crate with coloured corner guards and a navy stencil plate holding an icon."""
    c = rows16([
        '................',
        '................',
        '................',
        '.ccHHHHHHHHHcc..',
        '.cHLLLLLLLLLMc..',
        '.HLnnnnnnnnnLD..',
        '.HLnnnnnnnnnLD..',
        '.HLnnnnnnnnnLD..',
        '.HLnnnnnnnnnLD..',
        '.HLnnnnnnnnnLD..',
        '.HLnnnnnnnnnLD..',
        '.cLLLLLLLLLLMc..',
        '.ccMMMMMMMMMcc..',
        '................',
        '................',
        '................',
    ], {'c': corner[0], 'n': N[1]})
    c.px(1, 3, corner[1]); c.px(2, 3, corner[1]); c.px(1, 4, corner[1])
    grid(c, icon, {'w': W[4], 'g': W[2]}, x0, y0)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


ROVER_ICON = ['......w..',      # side view: mast, cabin, long body, three wheels
              '..wwww.w.',
              '.wwwwwwww',
              '.gwgwwgwg',
              '..g..g..g']
EXO_ICON = ['..wwww...',      # walker: cockpit pod, arm, two legs
            '.wwwwwgg.',
            '..wwww...',
            '..w..w...',
            '.ww..ww..']


def pathfinder_rover_kit():
    """Pathfinder rover kit: supply crate with orange corner guards, a rover glyph on its navy plate."""
    return _crate((O[2], O[4]), ROVER_ICON, 2, 5)


def strider_exosuit_kit():
    """Strider exosuit kit: supply crate with teal corner guards, a walking-exosuit glyph on its navy plate."""
    return _crate((T[2], T[4]), EXO_ICON, 3, 5)


def _packed(strap, stencil):
    """Packed vehicle: a big graphite transport crate (ribbed panels) tied down by two vertical straps in the
    vehicle's colour with white buckles, a white stencil of the vehicle between the straps."""
    c = rows16([
        '................',
        '................',
        '.4444444444444..',
        '.4333333333332..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.4322222222231..',
        '.3111111111111..',
        '................',
        '................',
    ])
    for x in (3, 11):
        for y in range(2, 14):
            c.px(x, y, strap[3]); c.px(x + 1, y, strap[1])
        c.px(x, 4, W[4]); c.px(x + 1, 4, W[2])      # buckles
        c.px(x, 5, W[2]); c.px(x + 1, 5, W[1])
    grid(c, stencil, {'w': W[3], 'g': W[1]}, 5, 6)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def packed_rover():
    return _packed(O, ['....w.', '.wwwww', 'wwwwww', '.g..g.'])


def packed_exosuit():
    return _packed(T, ['.www..', 'wwwwg.', '.www..', '.w.w..', 'ww.ww.'])


def _card(accent):
    """Upgrade card (Stage 3 vehicle upgrades): rounded dark navy card, lit top/left bevel and a coloured corner
    (rover = orange, exosuit = teal) so the vehicle an upgrade belongs to is clear at a glance."""
    c = rows16([
        '................',
        '..nnnnnnnnnnnn..',
        '.nvvvvvvvvvvvNn.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nvNNNNNNNNNN_n.',
        '.nN__________n..',
        '..nnnnnnnnnnnn..',
        '................',
    ])
    c.px(14, 13, CLEAR)
    c.px(13, 13, N[1]); c.px(1, 13, N[1])
    grid(c, ['aaab', 'aab', 'ab', 'b'], {'a': accent[3], 'b': accent[2]}, 2, 2)
    return c


def _upgrade(accent, rows, pal=None):
    c = _card(accent)
    grid(c, rows, dict(X, **(pal or {})))
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def rover_battery_cell():
    """Rover battery cell (rover upgrade card): a chunky white cell with graphite terminals and a green charge bar."""
    return _upgrade(O, [
        '................',
        '................',
        '................',
        '......3...3.....',
        '.....HHHHHHHL...',
        '.....HLLLLLLMD..',
        '.....HL1111LMD..',
        '.....HL1hhGLMD..',
        '.....HL1hhGLMD..',
        '.....HL1hhGLMD..',
        '.....HL1111LMD..',
        '.....HLLLLLLMD..',
        '.....MMMMMMMDD..',
        '................',
    ], {'h': SH_GREEN[4], 'G': SH_GREEN[2]})


def rover_cargo_rack():
    """Cargo rack (rover upgrade card): a titanium roof rack (rails on short posts) carrying a white crate with a
    teal band."""
    return _upgrade(O, [
        '................',
        '................',
        '................',
        '................',
        '......HHHHHL....',
        '......HLLLMD....',
        '......uTTTtD....',
        '......HLLLMD....',
        '......MMMMDD....',
        '....JjjjjjjjjS..',
        '....sSSSSSSSSs..',
        '....j..j..j..j..',
        '....s..s..s..s..',
        '................',
    ])


def torque_motors():
    """Torque motors (rover upgrade card): a graphite hub-motor drum (lit rim, white hub cap with bolts) and a
    titanium spur gear meshing with it on the right."""
    c = _card(O)
    J = SH_TITAN

    def gear(x, y, d, s_):
        ang = math.degrees(math.atan2(y - 8.5, x - 10.5)) % 45
        if d <= 2.2 or ang < 22:
            return J[4] if s_ > 1 else (J[1] if s_ < -1 else J[3])
        return None
    circle(c, 10.5, 8.5, -1, 3.4, gear)
    circle(c, 10.5, 8.5, -1, 0.8, lambda x, y, d, s_: G[1])
    circle(c, 6.5, 8.0, 3.2, 4.2, lambda x, y, d, s_: G[4] if s_ > 1 else (G[0] if s_ < -1 else G[3]))
    circle(c, 6.5, 8.0, -1, 3.2, lambda x, y, d, s_: G[2])
    circle(c, 6.5, 8.0, -1, 1.6, lambda x, y, d, s_: W[4] if s_ > 0 else W[2])
    c.px(6, 8, W[1])
    for x, y in ((6, 5), (4, 8), (9, 7), (7, 10)):
        c.px(x, y, O[3])                              # copper winding bolts
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def rover_floodlights():
    """Floodlights (rover upgrade card): a graphite light bar with four warm-white lenses and two mounting feet,
    throwing short light rays upward."""
    return _upgrade(O, [
        '................',
        '................',
        '................',
        '.....i.i.i.i....',
        '....i.i.i.i.....',
        '................',
        '...44444444443..',
        '...4WW3WW3WW31..',
        '...4Wi3Wi3Wi31..',
        '...3333333333...',
        '....2......2....',
        '...222....222...',
        '................',
        '................',
    ], {'W': SH_WARM[4], 'i': SH_WARM[2]})


def scanner_mast():
    """Scanner mast (rover upgrade card): a telescoping titanium mast on a graphite base, a white dish angled up to
    the right with a teal feed horn."""
    return _upgrade(O, [
        '................',
        '................',
        '................',
        '.........H......',
        '.......HHLM.....',
        '......HLLMD.u...',
        '.....HLLMD.U....',
        '......MDD.......',
        '.......Js.......',
        '.......Js.......',
        '.......js.......',
        '......4332......',
        '.....433221.....',
        '................',
    ])


def drill_arm():
    """Drill arm (exosuit upgrade card): a white forearm housing with a teal joint ring and a graphite spiral drill
    bit pointing to the lower right."""
    return _upgrade(T, [
        '................',
        '................',
        '................',
        '................',
        '....HHHL........',
        '...HLLLMD.......',
        '...HLLLMuT......',
        '...MMMDDTt3.....',
        '.......t3433....',
        '.........4322...',
        '.........34321..',
        '...........3221.',
        '............21..',
        '................',
    ])


def jump_jets():
    """Jump jets (exosuit upgrade card): a white twin-thruster pack with two graphite bell nozzles and short orange
    exhaust flames."""
    return _upgrade(T, [
        '................',
        '................',
        '................',
        '....HHHHHHHL....',
        '....HLLLLLLMD...',
        '....HLuTTtLMD...',
        '....HLLLLLLMD...',
        '....MMMMMMMDD...',
        '....43.....43...',
        '...4321...4321..',
        '...pPPo...pPPo..',
        '....Oo.....Oo...',
        '................',
        '................',
    ])


def storage_pods():
    """Storage pods (exosuit upgrade card): two rounded white cargo pods side by side on a graphite mounting bar,
    each with a teal latch."""
    return _upgrade(T, [
        '................',
        '................',
        '................',
        '................',
        '....HHL..HHL....',
        '...HLLMDHLLMD...',
        '...HLLMDHLLMD...',
        '...HuTMDHuTMD...',
        '...HLLMDHLLMD...',
        '...MLLDDMLLDD...',
        '....MDD..MDD....',
        '..433333333332..',
        '................',
        '................',
    ])


def thermal_plating():
    """Thermal plating (exosuit upgrade card): a curved cream ceramic armour plate in tiles, terracotta edge, a lit
    upper rim."""
    return _upgrade(T, [
        '................',
        '................',
        '................',
        '.....kkkkkk.....',
        '....kKKKKKKj....',
        '...kKKjKKjKKj...',
        '...kKKjKKjKKj...',
        '...tjjjjjjjjT...',
        '...kKKjKKjKKj...',
        '...kKKjKKjKKj...',
        '....tKKjKKjT....',
        '.....TTTTTT.....',
        '................',
        '................',
    ], CER)


def exosuit_battery():
    """Exosuit battery (exosuit upgrade card): a slim white cell with a graphite cap and a teal charge bar."""
    return _upgrade(T, [
        '................',
        '................',
        '................',
        '.......43.......',
        '.....HHHHHL.....',
        '.....HLLLMD.....',
        '.....H1111D.....',
        '.....H1UT1D.....',
        '.....H1uT1D.....',
        '.....H1uT1D.....',
        '.....H1111D.....',
        '.....HLLLMD.....',
        '.....MMMMDD.....',
        '................',
    ])


def resource_detector():
    """Resource detector: a white handheld body with a round cyan sonar screen (sweep and one green blip), three
    buttons, a graphite grip and a probe rod with an orange tip out to the lower right."""
    return rows16([
        '................',
        '..HHHHHHL.......',
        '.HLLLLLLMD......',
        '.HLLzzzLMD......',
        '.HLzzbzzMD......',
        '.HLzbcehMD......',
        '.HLzzbzzMD......',
        '.HLLzzzLMD......',
        '.HLuLTLOMD......',
        '.MLLLLLLDD3.....',
        '..MD3321..43....',
        '....3321...43...',
        '....2111....4p..',
        '.............o..',
        '................',
        '................',
    ], {'z': hexc('06161f'), 'h': SH_GREEN[4]}, outline=True)


def advanced_resource_detector():
    """Advanced resource detector: a bigger handheld in a gold-trimmed body with a larger round screen (two blips),
    the same buttons and grip and a longer probe."""
    return rows16([
        '.ZZZZZZZZY......',
        'ZHLLLLLLLMY.....',
        'ZLLzzzzLLMY.....',
        'ZLzzzbzzLMY.....',
        'ZLzzbcezhMY.....',
        'ZLzbzbzzzMY.....',
        'ZLzzzbzhLMY.....',
        'ZLLzzzzLLMY.....',
        'ZLuLTLOLLMY.....',
        '.YYYYYYYYY!3....',
        '...M3321...43...',
        '....3321....43..',
        '....2111.....4p.',
        '..............o.',
        '................',
        '................',
    ], {'z': hexc('06161f'), 'h': SH_GREEN[4], 'Z': GOLD[3], 'Y': GOLD[2], '!': GOLD[1]}, outline=True)


def emergency_shelter_pack():
    """Emergency shelter pack: a rounded orange backpack-sized bag with a white inflation valve, graphite carry
    straps and a reflective white stripe."""
    return rows16([
        '................',
        '.......HL.......',
        '......HLMD......',
        '......3443......',
        '....pPPPPPPp....',
        '...pPPPPPPPPo...',
        '..pPP3PPPP3Ooo..',
        '..PPP3PPPP3Ooo..',
        '..HHH3HHHH3HMM..',
        '..PPP3PPPP3OOo..',
        '..PPP3PPPP3Ooo..',
        '..pOO3OOOO3ooo..',
        '...ooooooooo&...',
        '....&&&&&&&&....',
        '................',
        '................',
    ], outline=True)


def jetpack():
    """Jetpack suit module (Stage 2 suit-module style): a white backpack frame with an orange fuel stripe, two
    graphite bell nozzles side by side at the bottom and a teal status light."""
    return rows16([
        '................',
        '................',
        '....HHHHHHHL....',
        '...HLLLLLLLMD...',
        '...HLpPPPpLMD...',
        '...HLLLLLLLMD...',
        '..3HLuLLLLLMD3..',
        '..2HLLLLLLLMD2..',
        '...HLLLLLLLMD...',
        '...MMMMMMMMDD...',
        '...4433.4433....',
        '...3221.3221....',
        '..432211322110..',
        '..3222113222111.',
        '................',
        '................',
    ], outline=True)


def portable_power_cell():
    """Portable power cell: a handheld white battery with a green charge window and a graphite cable coiling out to
    an orange plug."""
    return rows16([
        '................',
        '................',
        '....HHHHHL......',
        '...HLLLLLMD.....',
        '...HL111LMD.....',
        '...HL1h1LMD.....',
        '...HL1h1LMD.....',
        '...HL1G1LMD.....',
        '...HL111LMD.....',
        '...HLLLLLMD.....',
        '...MMMMMMDD.....',
        '......3.........',
        '......3...33....',
        '.......333..3pP.',
        '.............oO.',
        '................',
    ], {'h': SH_GREEN[4], 'G': SH_GREEN[2]}, outline=True)


# ============================================================================================ Mars from orbit (512x512)

SUN = _norm((-0.55, -0.42, 0.72))     # same light as the Earth and Moon views

MARS_RAMPS = {   # lighting levels 0 (night) .. 4 (full sun)
    'plain': [hexc('1c0b07'), hexc('4a1d10'), hexc('85391e'), hexc('b0582c'), hexc('cf7d45')],
    'bright': [hexc('231009'), hexc('5c2a16'), hexc('9c5229'), hexc('c47a42'), hexc('e1a066')],
    'dark': [hexc('120807'), hexc('2b1510'), hexc('4a271c'), hexc('623727'), hexc('7a4934')],
    'canyon': [hexc('0e0605'), hexc('22100b'), hexc('3c1b12'), hexc('55291a'), hexc('6e3824')],
    'wall': [hexc('2a120a'), hexc('6a3018'), hexc('b4622f'), hexc('d9884a'), hexc('f0b070')],
    'ice': [hexc('3c3a42'), hexc('9e9aa0'), hexc('d6d1d0'), hexc('efeae8'), hexc('ffffff')],
    'frost': [hexc('2c1a16'), hexc('7a5a4c'), hexc('b89a88'), hexc('d8c0b0'), hexc('eedcd0')],
}
HAZE = [hexc('f2c7a0'), hexc('dfa27a'), hexc('c47e62')]

# Original Mars geography (lon, lat in degrees; the view is centred on lon -6): a great canyon scar running east-west
# just south of the equator, a volcanic plateau to its west with three shield volcanoes in a row and one giant one, a
# dark wedge-shaped plain on the eastern limb, dark blotchy northern lowlands under a white polar cap, and cratered
# southern uplands. Hand-placed outlines; no noise.
DARK_WEDGE = [(30, 26), (44, 24), (54, 12), (50, -2), (42, -12), (34, -2), (30, 12)]
DARK_NORTH = [
    [(-60, 40), (-36, 46), (-20, 40), (-28, 32), (-48, 30), (-62, 33)],
    [(-8, 50), (14, 56), (34, 50), (40, 40), (20, 36), (2, 40)],
    [(46, 44), (70, 48), (80, 38), (60, 34)],
]
DARK_SOUTH = [[(-30, -22), (-14, -18), (-6, -28), (-20, -34), (-34, -30)],
              [(16, -30), (30, -26), (34, -38), (20, -42)]]
BRIGHT = [[(-80, 30), (-50, 26), (-34, 16), (-30, -4), (-44, -16), (-70, -12), (-84, 6)],
          [(10, 28), (28, 32), (30, 18), (14, 12), (4, 18)]]
VOLCANOES = [(-52, 14, 3.4), (-46, 4, 3.6), (-40, -6, 3.2), (-66, 16, 7.5)]
MCRATERS = [(14, -40, 6), (-22, -48, 5), (42, -30, 4.5), (-6, -58, 4), (30, -52, 3.5), (58, -14, 4), (-34, -32, 3),
            (4, -26, 2.5), (66, -40, 5), (-48, -40, 4), (24, -18, 2.5), (48, -50, 3), (-12, -38, 2.5)]


def _canyon(lon, lat):
    """Canyon class at a point: 'floor' (shadowed chasm), 'lit' (south wall, facing the light), 'shade' (north
    wall), or None. The axis is a gentle curve; the chasm is widest in the middle, forks at the western end and
    breaks into a few separate pits at the eastern end."""
    if not -32 <= lon <= 34:
        return None
    axis = -5 + 2.5 * math.sin(math.radians((lon + 32) * 2.7))
    half = 2.6 + 3.4 * math.exp(-((lon - 0) / 14) ** 2)
    d = abs(lat - axis)
    if lon < -20:                                     # forked western labyrinth
        d = min(d, abs(lat - axis - 4.5))
        half *= 0.75
    if lon > 22 and int(lon) % 5 in (0, 1):           # eastern end breaks into separate pits
        return None
    if d < half * 0.5:
        return 'floor'
    if d < half:
        return 'shade' if lat > axis else 'lit'
    return None


def _mars_kind(lat, lon):
    if lat > 74 + 3 * math.sin(math.radians(lon * 4)):
        return 'ice', 0
    if lat > 69 + 3 * math.sin(math.radians(lon * 4 + 40)):
        return 'frost', 0
    if lat < -80:
        return 'ice', 0
    cz = _canyon(lon, lat)
    if cz == 'floor':
        return 'canyon', 0
    if cz == 'lit':
        return 'wall', 0
    if cz == 'shade':
        return 'canyon', 1
    for vlon, vlat, r in VOLCANOES:
        dx = (lon - vlon) * math.cos(math.radians(lat))
        dy = lat - vlat
        d = math.hypot(dx, dy)
        if d < r:
            sdot = (dx * -0.6 + dy * 0.8) / max(d, 1e-6)
            if d < r * 0.2:
                return 'dark', 0                           # summit caldera
            if r > 5 and d > r * 0.86:
                return 'dark', (1 if sdot > 0.2 else 0)    # the giant's cliff ring
            return 'bright', 1 if sdot > 0.2 else (-1 if sdot < -0.3 else 0)
    for clon, clat, cr in MCRATERS:
        dx = (lon - clon) * math.cos(math.radians(lat))
        dy = lat - clat
        d = math.hypot(dx, dy)
        if d < cr * 1.15:
            sdot = (dx * -0.6 + dy * 0.8) / max(d, 1e-6)
            if d > cr:
                return 'plain', (1 if sdot < -0.2 else 0)
            if d > cr * 0.75:
                return 'plain', (1 if sdot < 0 else -1)
            return 'dark', 0                               # dark dust settles in crater floors
    if _in_any(lon, lat, [DARK_WEDGE]) or _in_any(lon, lat, DARK_NORTH) or _in_any(lon, lat, DARK_SOUTH):
        return 'dark', 0
    if _in_any(lon, lat, BRIGHT):
        return 'bright', 0
    return 'plain', 0


def _in_any(lon, lat, polys):
    """Point-in-outline test with a smooth, deterministic edge wobble (two slow sine waves) so the albedo patches
    get ragged natural coastlines instead of straight polygon edges."""
    wl = lon + 2.6 * math.sin(math.radians(lat * 9 + lon * 2)) + 1.2 * math.sin(math.radians(lat * 23))
    wt = lat + 2.0 * math.sin(math.radians(lon * 8 - lat * 3)) + 0.9 * math.sin(math.radians(lon * 21))
    return any(g1._in_poly(wl, wt, p) for p in polys)


def mars_orbit_view(S=256):
    """Mars from low orbit (256 logical, saved at 2x like the Earth/Moon views): rust disc with a long canyon scar
    (shadowed floor, lit north wall), a dark wedge plain and a dark northern band, a bright volcanic plateau with
    shield volcanoes, cratered southern uplands, a white north polar cap ringed by pink frost, quantised shading and
    a thin, stepped butterscotch haze on the lit limb."""
    R = S * 0.45

    def fn(u, v, w, rr):
        d = math.sqrt(rr)
        if w is None:
            k = (d - 1) * R
            lit = -(u * SUN[0] + v * SUN[1]) / max(d, 1e-6)
            if lit < -0.3:
                return None
            fade = 1.0 if lit > 0.2 else (lit + 0.3) / 0.5
            for step, (col, a) in enumerate(((HAZE[0], 170), (HAZE[1], 90), (HAZE[2], 36))):
                if k <= (1.5, 3.0, 5.0)[step] * S / 256:
                    return col[:3] + (int(a * fade),)
            return None
        lam = u * SUN[0] + v * SUN[1] + w * SUN[2]
        lvl = 4 if lam > 0.78 else 3 if lam > 0.46 else 2 if lam > 0.16 else 1 if lam > -0.06 else 0
        lat, lon = g2._latlon(u, v, w, tilt=18.0, lon0=-6.0)
        kind, shift = _mars_kind(lat, lon)
        col = MARS_RAMPS[kind][max(0, min(4, lvl + (shift if lvl > 0 else 0)))]
        if d > 0.965 and lam > -0.05:
            col = blend(col, HAZE[0] if d > 0.99 else HAZE[1], 0.55 if d > 0.99 else 0.25)
        return col

    return _sphere_px(S, R, fn)


def _lumpy(S, R, bumps, ramp, craters, light=SUN, grooves=()):
    """Small irregular moon: a disc whose radius varies with angle (sum of a few deliberate harmonics), shaded as a
    sphere with five quantised levels, craters drawn as rim/floor offsets, optional parallel grooves."""
    c = Canvas(S, S)
    cx = cy = S / 2
    for y in range(S):
        for x in range(S):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            ang = math.atan2(dy, dx)
            r = R * (1 + sum(a * math.cos(k * ang + p) for k, a, p in bumps))
            d = math.hypot(dx, dy)
            if d > r:
                continue
            u, v = dx / r, dy / r
            w = math.sqrt(max(0.0, 1 - u * u - v * v))
            lam = u * light[0] + v * light[1] + w * light[2]
            lvl = 4 if lam > 0.8 else 3 if lam > 0.5 else 2 if lam > 0.2 else 1 if lam > -0.05 else 0
            for ccx, ccy, cr in craters:
                cd = math.hypot(x + 0.5 - ccx, y + 0.5 - ccy)
                if cd < cr:
                    sdot = ((x + 0.5 - ccx) * -0.6 + (y + 0.5 - ccy) * -0.5) / max(cd, 1e-6)
                    if cd > cr * 0.7:
                        lvl += -1 if sdot > 0.2 else (1 if sdot < -0.2 else 0)
                    else:
                        lvl -= 1 if sdot > -0.3 else 0
                    break
            for gx0, gy0, gdx, gdy in grooves:
                t = ((x - gx0) * gdy - (y - gy0) * gdx)
                if abs(t) < 0.5 and lvl >= 2:
                    lvl -= 1
            c.px(x, y, ramp[max(0, min(4, lvl))])
    return c


PHOBOS = [hexc('17120f'), hexc('2e2520'), hexc('4a3d34'), hexc('675649'), hexc('86735f')]
DEIMOS = [hexc('231c18'), hexc('453830'), hexc('66564a'), hexc('857262'), hexc('a28e7c')]


def phobos():
    """Phobos (32x32): a lumpy dark grey-brown potato with one big crater on its lit side and a few parallel grooves
    running away from it."""
    return _lumpy(32, 12.0, [(2, 0.16, 0.3), (3, 0.06, 1.2), (5, 0.035, 2.0)], PHOBOS,
                  [(11.5, 13.0, 5.2), (19.5, 20.5, 2.2), (21.0, 10.5, 1.6)],
                  grooves=[(12, 19, 1.0, 0.35), (13, 22, 1.0, 0.35), (16, 8, 1.0, 0.25)])


def deimos():
    """Deimos (16x16): smaller, smoother and a little lighter than Phobos, gently irregular with two soft craters."""
    return _lumpy(16, 5.6, [(2, 0.10, 1.0), (3, 0.04, 0.2)], DEIMOS, [(6.5, 7.0, 1.6), (9.5, 9.5, 1.1)])


def mars_sun():
    """The Sun from Mars (32x32, the Moon-sky sun format): a smaller, paler white disc and a fainter, whiter glow."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d <= 3.6:
                col = hexc('ffffff') if d <= 2.4 else hexc('fbf8ee')
            elif d <= 4.7:
                col = hexc('f4ecd4')
            elif d <= 6.6:
                col = hexc('efe4c8', 110)
            elif d <= 9.0:
                col = hexc('e8dcc0', 52)
            elif d <= 12.0:
                col = hexc('e0d4bc', 20)
            else:
                continue
            c.px(x, y, col)
    return c


def earth_from_mars():
    """Earth seen from Mars (8x8): a tiny blue-white point with a soft cross-shaped glow."""
    c = Canvas(8, 8)
    grid(c, ['...a....',
             '...b....',
             '..cdc...',
             'abdeedb.',
             '..cdc...',
             '...b....',
             '...a....',
             '........'],
         {'a': hexc('8fc4ff', 40), 'b': hexc('a8d2ff', 110), 'c': hexc('9ccaff', 150), 'd': hexc('cfe6ff'),
          'e': hexc('ffffff')})
    return c


def nav_mars():
    """Navigation icon (32x32, like nav_earth/nav_moon): the orbit view drawn at 28 px with a dark outline."""
    src = mars_orbit_view(28)
    out = Canvas(32, 32)
    for y in range(28):
        for x in range(28):
            p = src.get(x, y)
            if p[3] == 255:
                out.px(x + 2, y + 2, p)
    out.outline(g2.NAV_OUT, g2.NAV_OUT)
    return out


# ============================================================================================ models

MODELS = {}       # name -> model dict (models/block/<name>.json)
STATES = {}       # block id -> blockstate dict
BLOCK_ITEMS = {}  # block id -> block model used by its item


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, elements=None, parent='minecraft:block/block', ao=True, render_type=None):
    m = {'parent': parent}
    if render_type:
        m['render_type'] = render_type
    m['textures'] = textures
    if elements is not None:
        m['elements'] = elements
    if not ao:
        m['ambientocclusion'] = False
    MODELS[name] = m
    return name


FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def states_facing(base, lit=False):
    v = {}
    for prop, suffix in ((('lit=false', ''), ('lit=true', '_on')) if lit else (('', ''),)):
        for facing, y in FACINGS:
            key = f'facing={facing}' + (f',{prop}' if prop else '')
            entry = {'model': f'starhaven:block/{base}{suffix}'}
            if y:
                entry['y'] = y
            v[key] = entry
    return {'variants': v}


def simple_state(name):
    return {'variants': {'': {'model': f'starhaven:block/{name}'}}}


def rotated_state(name):
    """Random-rotation variants (like the Stage 1 regolith): same model turned 0/90/180/270 degrees so the top face
    of a large field does not repeat on a 16 px grid. Sides keep their orientation."""
    return {'variants': {'': [dict({'model': f'starhaven:block/{name}'}, **({'y': y} if y else {}))
                              for y in (0, 90, 180, 270)]}}


def box(f, t, uv_side, uv_top=None, texture='#s', skip=(), shade=True, rot=None):
    """Small element with one texture: the four sides share uv_side, up/down share uv_top."""
    faces = {}
    for face in FACES6:
        if face in skip:
            continue
        uv = uv_top if face in ('up', 'down') and uv_top is not None else uv_side
        faces[face] = (texture, uv)
    return el(f, t, faces, rot=rot, shade=shade)


def build_models():
    # ---- Mars terrain
    model('mars_regolith', {'top': tex('mars_regolith_top'), 'side': tex('mars_regolith_side'),
                            'bottom': tex('mars_regolith_bottom')}, parent='minecraft:block/cube_bottom_top')
    STATES['mars_regolith'] = rotated_state('mars_regolith')
    model('mars_dust', {'top': tex('mars_dust_top'), 'side': tex('mars_dust_side'), 'bottom': tex('mars_dust_side')},
          parent='minecraft:block/cube_bottom_top')
    model('mars_dust_b', {'top': tex('mars_dust_top_b'), 'side': tex('mars_dust_side'), 'bottom': tex('mars_dust_side')},
          parent='minecraft:block/cube_bottom_top')
    # two ripple layouts, each also turned half round, so a dust basin does not repeat every block
    STATES['mars_dust'] = {'variants': {'': [{'model': 'starhaven:block/mars_dust'}, {'model': 'starhaven:block/mars_dust_b'},
                                             {'model': 'starhaven:block/mars_dust', 'y': 180},
                                             {'model': 'starhaven:block/mars_dust_b', 'y': 180}]}}
    model('layered_sediment', {'top': tex('layered_sediment_top'), 'side': tex('layered_sediment_side'),
                               'bottom': tex('layered_sediment_top')}, parent='minecraft:block/cube_bottom_top')
    model('layered_sediment_b', {'top': tex('layered_sediment_top'), 'side': tex('layered_sediment_side_b'),
                                 'bottom': tex('layered_sediment_top')}, parent='minecraft:block/cube_bottom_top')
    STATES['layered_sediment'] = {'variants': {'': [{'model': 'starhaven:block/layered_sediment'},
                                                    {'model': 'starhaven:block/layered_sediment_b'},
                                                    {'model': 'starhaven:block/layered_sediment', 'y': 180},
                                                    {'model': 'starhaven:block/layered_sediment_b', 'y': 180}]}}
    model('mars_basalt', {'top': tex('mars_basalt_top'), 'side': tex('mars_basalt_side'),
                          'bottom': tex('mars_basalt_top')}, parent='minecraft:block/cube_bottom_top')
    STATES['mars_basalt'] = rotated_state('mars_basalt')
    model('polar_ice', {'top': tex('polar_ice_top'), 'side': tex('polar_ice_side'), 'bottom': tex('polar_ice_top')},
          parent='minecraft:block/cube_bottom_top')
    STATES['polar_ice'] = rotated_state('polar_ice')
    for b in ('mars_rock', 'volcanic_cinder', 'subsurface_ice', 'hematite_ore', 'ferric_clay'):
        model(b, {'all': tex(b)}, parent='minecraft:block/cube_all')
        STATES[b] = rotated_state(b)
    for b in ('mars_regolith', 'mars_dust', 'mars_rock', 'layered_sediment', 'mars_basalt', 'volcanic_cinder',
              'polar_ice', 'subsurface_ice', 'hematite_ore', 'ferric_clay'):
        BLOCK_ITEMS[b] = b

    # ---- machines: orientable, facing + lit
    for b in ('water_extractor', 'atmospheric_processor', 'fuel_cell_generator'):
        model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              parent='minecraft:block/orientable')
        model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              parent='minecraft:block/orientable')
        STATES[b] = states_facing(b, lit=True)
        BLOCK_ITEMS[b] = b

    # ---- battery bank: no properties
    model('battery_bank', {'side': tex('battery_bank_side'), 'top': tex('battery_bank_top'),
                           'bottom': tex('battery_bank_top')}, parent='minecraft:block/cube_bottom_top')
    STATES['battery_bank'] = simple_state('battery_bank')
    BLOCK_ITEMS['battery_bank'] = 'battery_bank'

    # ---- vehicle charging pad: (0,0,0)-(16,2,16), lit only
    for suffix in ('', '_on'):
        rim = ('#side', [0, 14, 16, 16])
        model(f'vehicle_charging_pad{suffix}',
              {'particle': tex('vehicle_charging_pad_side'), 'top': tex(f'vehicle_charging_pad_top{suffix}'),
               'side': tex('vehicle_charging_pad_side')},
              [el((0, 0, 0), (16, 2, 16), {'up': ('#top', [0, 0, 16, 16]), 'down': ('#side', [0, 0, 16, 14]),
                                           'north': rim, 'south': rim, 'west': rim, 'east': rim})])
    STATES['vehicle_charging_pad'] = {'variants': {'lit=false': {'model': 'starhaven:block/vehicle_charging_pad'},
                                                   'lit=true': {'model': 'starhaven:block/vehicle_charging_pad_on'}}}
    BLOCK_ITEMS['vehicle_charging_pad'] = 'vehicle_charging_pad'

    # ---- garage console: the status display panel (1,2,14)-(15,14,16) with its own screen, facing + lit
    d = '#s'
    edge = [0, 0, 16, 1]
    panel = [
        el((1, 2, 15), (15, 14, 16), {'north': (d, None), 'west': (d, [14, 2, 15, 14]), 'east': (d, [14, 2, 15, 14]),
                                      'up': (d, edge), 'down': (d, [0, 15, 16, 16])}),
        el((1, 13, 14), (15, 14, 15), {'north': (d, [1, 0, 15, 1]), 'up': (d, edge), 'down': (d, [0, 14, 14, 15]),
                                       'west': (d, [0, 0, 1, 1]), 'east': (d, [0, 0, 1, 1])}),
        el((1, 2, 14), (15, 3, 15), {'north': (d, [1, 14, 15, 15]), 'up': (d, [0, 14, 14, 15]),
                                     'down': (d, [0, 15, 14, 16]), 'west': (d, [0, 14, 1, 15]),
                                     'east': (d, [0, 14, 1, 15])}),
        el((1, 3, 14), (2, 13, 15), {'north': (d, [14, 3, 15, 13]), 'west': (d, [0, 3, 1, 13]),
                                     'east': (d, [1, 3, 2, 13])}),
        el((14, 3, 14), (15, 13, 15), {'north': (d, [1, 3, 2, 13]), 'west': (d, [1, 3, 2, 13]),
                                       'east': (d, [14, 3, 15, 13])}),
    ]
    for suffix in ('', '_on'):
        model(f'garage_console{suffix}', {'particle': tex('garage_console'), 's': tex(f'garage_console{suffix}')},
              json.loads(json.dumps(panel)))
    STATES['garage_console'] = states_facing('garage_console', lit=True)
    BLOCK_ITEMS['garage_console'] = 'garage_console'

    # ---- survey beacon (5,0,5)-(11,14,11): three splayed legs, hub, post, collar, tinted lamp, cap
    s = '#s'
    leg = [14, 6, 15, 12]
    els = [el((7.5, 0.4, 7.5), (8.5, 6, 8.5), {k: (s, leg) for k in ('north', 'south', 'west', 'east')}, rot=r)
           for r in (((8, 6, 8), 'z', 22.5), ((8, 6, 8), 'z', -22.5), ((8, 6, 8), 'x', 22.5))]
    els += [
        box((7, 5, 7), (9, 7.5, 9), [1, 9, 3, 11.5], [0, 12, 2, 14]),
        box((7.5, 7.5, 7.5), (8.5, 10, 8.5), [12, 3, 14, 6], [12, 0, 13, 1], skip=('down',)),
        box((6.5, 10, 6.5), (9.5, 11, 9.5), [8, 0, 11, 1], [8, 1, 11, 4]),
        box((6, 11, 6), (10, 13, 10), [0, 0, 4, 2], [0, 2, 4, 6], shade=False),
        box((6.5, 13, 6.5), (9.5, 14, 9.5), [4, 0, 7, 1], [4, 1, 7, 4], skip=('down',)),
    ]
    for face in els[6]['faces'].values():           # the lamp: coloured by the beacon's chosen colour in game
        face['tintindex'] = 0
    model('survey_beacon', {'particle': tex('survey_beacon'), 's': tex('survey_beacon')}, els, ao=False)
    STATES['survey_beacon'] = simple_state('survey_beacon')
    BLOCK_ITEMS['survey_beacon'] = 'survey_beacon'

    # ---- lab bench (facing): worktop with its surface at 13 px, drawer cabinet on the left (seen from the front),
    #      two legs and a low shelf, microscope and a rack of sample tubes standing on the worktop
    p, sd, tp = '#parts', '#side', '#top'
    els = [
        el((0, 11, 0), (16, 13, 16), {'up': (tp, [0, 0, 16, 16]), 'down': (sd, [1, 3, 15, 7]),
                                      'north': (sd, [0, 0, 16, 2]), 'south': (sd, [0, 0, 16, 2]),
                                      'west': (sd, [0, 0, 16, 2]), 'east': (sd, [0, 0, 16, 2])}),
        el((10, 0, 1), (16, 11, 15), {'north': (p, [0, 0, 6, 11]), 'south': (sd, [5, 4, 11, 15]),
                                      'west': (sd, [1, 4, 15, 15]), 'east': (sd, [1, 4, 15, 15])}),
        box((0.5, 0, 1), (2, 11, 2.5), [6, 0, 7.5, 11], skip=('up',), texture=p),
        box((0.5, 0, 13.5), (2, 11, 15), [6, 0, 7.5, 11], skip=('up',), texture=p),
        el((2, 2, 2), (10, 3, 14), {'up': (sd, [1, 3, 15, 7]), 'down': (sd, [1, 3, 15, 7]),
                                    'north': (sd, [0, 0, 8, 1]), 'south': (sd, [0, 0, 8, 1]),
                                    'west': (sd, [0, 0, 12, 1])}),
        # microscope (west, towards the back): base, arm, stage, optical head
        box((2, 13, 8.5), (6, 13.5, 12), [8, 6, 12, 7], [8, 6, 12, 8], texture=p),
        box((4.5, 13.5, 10.5), (5.75, 16, 11.75), [8, 0, 9, 3], [8, 0, 9, 1], texture=p),
        box((2.5, 14, 8), (5, 14.5, 10.5), [12, 4, 14, 5], [12, 4, 14, 6], texture=p),
        box((3, 14.5, 8.25), (4.75, 16, 10), [12, 0, 14, 2], [13, 2, 15, 3], texture=p),
        # sample tube rack (east, towards the front) and four tubes
        box((10, 13, 3), (14.5, 13.75, 5.5), [0, 12, 8, 13], [0, 12, 8, 14], texture=p),
    ]
    for k in range(4):
        els.append(box((10.4 + k, 13, 3.9), (11.1 + k, 15.5, 4.6), [8 + 2 * k, 8, 10 + 2 * k, 12],
                       [8 + 2 * k, 8, 9 + 2 * k, 9], texture=p, skip=('down',)))
    model('lab_bench', {'particle': tex('lab_bench_side'), 'top': tex('lab_bench_top'), 'side': tex('lab_bench_side'),
                        'parts': tex('lab_bench_parts')}, els)
    STATES['lab_bench'] = states_facing('lab_bench')
    BLOCK_ITEMS['lab_bench'] = 'lab_bench'

    # ---- equipment rack (facing): full cube orientable
    model('equipment_rack', {'front': tex('equipment_rack_front'), 'side': tex('equipment_rack_side'),
                             'top': tex('equipment_rack_top')}, parent='minecraft:block/orientable')
    STATES['equipment_rack'] = states_facing('equipment_rack')
    BLOCK_ITEMS['equipment_rack'] = 'equipment_rack'

    # ---- emergency shelter (no items)
    model('shelter_wall', {'all': tex('shelter_wall')}, parent='minecraft:block/cube_all', render_type='translucent')
    STATES['shelter_wall'] = simple_state('shelter_wall')
    sc, st = '#side', '#top'
    els = [
        el((3, 0, 3), (13, 9, 13), {k: (sc if k not in ('up', 'down') else st, None) for k in FACES6}),
        el((5, 9, 5), (11, 10, 11), {k: (sc if k != 'up' else st, None) for k in FACES6 if k != 'down'}),
        el((6, 10, 6), (10, 12, 10), {k: (sc if k != 'up' else st, None) for k in FACES6 if k != 'down'},
           shade=False),
    ]
    model('shelter_core', {'particle': tex('shelter_core_side'), 'side': tex('shelter_core_side'),
                           'top': tex('shelter_core_top')}, els)
    STATES['shelter_core'] = simple_state('shelter_core')


BOUNDS = {   # contract bounds (facing=north), checked after element rotation
    'vehicle_charging_pad': ((0, 0, 0), (16, 2, 16)), 'vehicle_charging_pad_on': ((0, 0, 0), (16, 2, 16)),
    'garage_console': ((1, 2, 14), (15, 14, 16)), 'garage_console_on': ((1, 2, 14), (15, 14, 16)),
    'survey_beacon': ((5, 0, 5), (11, 14, 11)), 'lab_bench': ((0, 0, 0), (16, 16, 16)),
    'shelter_core': ((3, 0, 3), (13, 12, 13)),
}


def check_models():
    problems = []
    for name, (lo, hi) in BOUNDS.items():
        for e in MODELS[name]['elements']:
            for pt in element_corners(e):
                if any(pt[k] < lo[k] - 1e-3 or pt[k] > hi[k] + 1e-3 for k in range(3)):
                    problems.append(f'{name}: element {e["from"]}-{e["to"]} reaches {tuple(round(v, 2) for v in pt)}')
                    break
    for name, m in MODELS.items():
        refs = set(m['textures'].values())
        for e in m.get('elements', []):
            for f in e['faces'].values():
                if f['texture'][1:] not in m['textures']:
                    problems.append(f'{name}: face texture {f["texture"]} undefined')
        for r in refs:
            if not os.path.exists(os.path.join(TEX, 'block', r.split('/')[-1] + '.png')):
                problems.append(f'{name}: missing texture {r}')
    return problems


# ============================================================================================ registry

BLOCK_TEX = [
    ('mars_regolith_top', mars_regolith_top), ('mars_regolith_side', mars_regolith_side),
    ('mars_regolith_bottom', mars_regolith_bottom), ('mars_dust_top', mars_dust_top), ('mars_dust_top_b', mars_dust_top_b),
    ('mars_dust_side', mars_dust_side),
    ('mars_rock', mars_rock), ('layered_sediment_side', layered_sediment_side),
    ('layered_sediment_side_b', layered_sediment_side_b),
    ('layered_sediment_top', layered_sediment_top), ('mars_basalt_side', mars_basalt_side),
    ('mars_basalt_top', mars_basalt_top), ('volcanic_cinder', volcanic_cinder), ('polar_ice_side', polar_ice_side),
    ('polar_ice_top', polar_ice_top), ('subsurface_ice', subsurface_ice), ('hematite_ore', hematite_ore),
    ('ferric_clay', ferric_clay),
    ('water_extractor_front', water_extractor_front), ('water_extractor_front_on', water_extractor_front_on),
    ('water_extractor_side', water_extractor_side), ('water_extractor_top', water_extractor_top),
    ('atmospheric_processor_front', atmospheric_processor_front),
    ('atmospheric_processor_front_on', atmospheric_processor_front_on),
    ('atmospheric_processor_side', atmospheric_processor_side), ('atmospheric_processor_top', atmospheric_processor_top),
    ('fuel_cell_generator_front', fuel_cell_generator_front),
    ('fuel_cell_generator_front_on', fuel_cell_generator_front_on),
    ('fuel_cell_generator_side', fuel_cell_generator_side), ('fuel_cell_generator_top', fuel_cell_generator_top),
    ('battery_bank_side', battery_bank_side), ('battery_bank_top', battery_bank_top),
    ('vehicle_charging_pad_top', vehicle_charging_pad_top), ('vehicle_charging_pad_top_on', vehicle_charging_pad_top_on),
    ('vehicle_charging_pad_side', vehicle_charging_pad_side),
    ('garage_console', garage_console), ('garage_console_on', garage_console_on),
    ('survey_beacon', survey_beacon_sheet),
    ('lab_bench_top', lab_bench_top), ('lab_bench_side', lab_bench_side), ('lab_bench_parts', lab_bench_parts),
    ('equipment_rack_front', equipment_rack_front), ('equipment_rack_side', equipment_rack_side),
    ('equipment_rack_top', equipment_rack_top),
    ('shelter_wall', shelter_wall), ('shelter_core_side', shelter_core_side), ('shelter_core_top', shelter_core_top),
]
TERRAIN = ['mars_regolith_top', 'mars_regolith_side', 'mars_regolith_bottom', 'mars_dust_top', 'mars_dust_side',
           'mars_rock', 'layered_sediment_side', 'layered_sediment_top', 'mars_basalt_side', 'mars_basalt_top',
           'volcanic_cinder', 'polar_ice_side', 'polar_ice_top', 'subsurface_ice', 'hematite_ore', 'ferric_clay']
ROTATED_TOPS = {'mars_regolith_top', 'polar_ice_top', 'mars_rock', 'mars_basalt_top', 'volcanic_cinder', 'subsurface_ice',
                'hematite_ore', 'ferric_clay'}
TRANSLUCENT_OK = {'shelter_wall'}

ITEM_TEX = [
    ('raw_hematite', raw_hematite), ('ceramic_composite', ceramic_composite),
    ('hematite_concretion', hematite_concretion), ('sample_canister', sample_canister),
    ('atmospheric_sample', atmospheric_sample), ('survey_records', survey_records),
    ('vehicle_bay_schematics', vehicle_bay_schematics), ('exosuit_actuator_data', exosuit_actuator_data),
    ('water_canister', water_canister), ('pathfinder_rover_kit', pathfinder_rover_kit),
    ('strider_exosuit_kit', strider_exosuit_kit), ('packed_rover', packed_rover), ('packed_exosuit', packed_exosuit),
    ('rover_battery_cell', rover_battery_cell), ('rover_cargo_rack', rover_cargo_rack), ('torque_motors', torque_motors),
    ('rover_floodlights', rover_floodlights), ('scanner_mast', scanner_mast), ('drill_arm', drill_arm),
    ('jump_jets', jump_jets), ('storage_pods', storage_pods), ('thermal_plating', thermal_plating),
    ('exosuit_battery', exosuit_battery), ('resource_detector', resource_detector),
    ('advanced_resource_detector', advanced_resource_detector), ('emergency_shelter_pack', emergency_shelter_pack),
    ('jetpack', jetpack), ('portable_power_cell', portable_power_cell),
]

RENDERS = [
    ('regolith', 'mars_regolith'), ('dust', 'mars_dust'), ('rock', 'mars_rock'), ('sediment', 'layered_sediment'),
    ('basalt', 'mars_basalt'), ('cinder', 'volcanic_cinder'), ('polar ice', 'polar_ice'),
    ('subsurface ice', 'subsurface_ice'), ('hematite ore', 'hematite_ore'), ('ferric clay', 'ferric_clay'),
    ('water extractor', 'water_extractor'), ('extractor on', 'water_extractor_on'),
    ('atmos. processor', 'atmospheric_processor'), ('processor on', 'atmospheric_processor_on'),
    ('fuel cell gen.', 'fuel_cell_generator'), ('fuel cell on', 'fuel_cell_generator_on'),
    ('battery bank', 'battery_bank'), ('charging pad', 'vehicle_charging_pad'),
    ('pad charging', 'vehicle_charging_pad_on'), ('garage console', 'garage_console'),
    ('garage console on', 'garage_console_on'), ('survey beacon*', 'survey_beacon'), ('lab bench', 'lab_bench'),
    ('equipment rack', 'equipment_rack'), ('shelter wall', 'shelter_wall'), ('shelter core', 'shelter_core'),
]


# ============================================================================================ contact sheet

def tiled(im, n=8, scale=2, rotations=False):
    """n x n tiling of a block texture; with rotations, each tile is turned like the random-rotation blockstate
    would (deterministic pattern standing in for the game's position hash)."""
    out = Image.new('RGBA', (16 * n, 16 * n))
    for a in range(n):
        for b in range(n):
            t = im
            if rotations:
                k = (a * 7 + b * 13 + (a * b) % 5) % 4
                t = im.rotate(90 * k)
            out.alpha_composite(t, (a * 16, b * 16))
    return out.resize((16 * n * scale, 16 * n * scale), Image.NEAREST)


def cross_section(images):
    """A cut through Mars (2x): regolith over canyon sediment over bedrock with ice and ore, basalt below; a polar
    ice cliff and a cinder field on the right; seen from the side with the dust surface strip on top."""
    cols, rows_ = 14, 8
    layout = [
        'RRRRRRRRRRRRII',
        'SSSSSSSSSDDDII',
        'SSSSSSSSSSSSII',
        'SSSSSSSSSSSSII',
        'KKKHKKKUKKKKKK',
        'KKKKKKKKKKCCCK',
        'KUKKKKHKKKCCCK',
        'BBBBBBBBBBBBBB',
    ]
    key = {'R': 'mars_regolith_side', 'S': 'layered_sediment_side', 'K': 'mars_rock', 'H': 'hematite_ore',
           'U': 'subsurface_ice', 'B': 'mars_basalt_side', 'I': 'polar_ice_side', 'D': 'mars_dust_side',
           'C': 'ferric_clay'}
    out = Image.new('RGBA', (cols * 16, rows_ * 16))
    for j, row in enumerate(layout):
        for i, ch in enumerate(row):
            out.alpha_composite(images[key[ch]], (i * 16, j * 16))
    return out.resize((cols * 32, rows_ * 32), Image.NEAREST)


def ground_view(images):
    """Top-down patch of mixed ground (2x): regolith plain with dust drifts, a cinder field, a basalt outcrop and the
    edge of a polar cap, using the in-game random rotations."""
    n = 16
    out = Image.new('RGBA', (16 * n, 16 * n))
    for a in range(n):
        for b in range(n):
            d1 = math.hypot(a - 3.5, b - 4.0)
            d2 = math.hypot(a - 12.0, b - 11.5)
            if a + b > 25:
                name = 'polar_ice_top'
            elif d1 < 3.2:
                name = 'mars_dust_top'
            elif d2 < 2.6:
                name = 'volcanic_cinder'
            elif 9 <= a <= 11 and 1 <= b <= 3:
                name = 'mars_basalt_top'
            elif b > 13 and a < 5:
                name = 'mars_rock'
            else:
                name = 'mars_regolith_top'
            t = images[name]
            if name in ROTATED_TOPS:
                t = t.rotate(90 * ((a * 7 + b * 13 + (a * b) % 5) % 4))
            out.alpha_composite(t, (a * 16, b * 16))
    return out.resize((16 * n * 2, 16 * n * 2), Image.NEAREST)


def contact_sheet(blocks, items, renders, env, images):
    font = ImageFont.load_default()
    BG, INK, INK_DIM = g1.BG, g1.INK, g1.INK_DIM
    cols, cell_w, cell_h = 6, 236, 156
    entries = [('block', n, im) for n, im in blocks] + [('item', n, im) for n, im in items]
    rows = (len(entries) + cols - 1) // cols
    t_cols, t_w, t_h = 5, 276, 290
    t_rows = (len(TERRAIN) + t_cols - 1) // t_cols
    xs = cross_section(images)
    gv = ground_view(images)
    r_cols, r_cell_w = 8, 176
    r_cell_h = max(im.height for _, im in renders) + 26
    r_rows = (len(renders) + r_cols - 1) // r_cols
    env_h = max(im.height for _, im in env) + 40
    W_ = max(cols * cell_w, t_cols * t_w, r_cols * r_cell_w, xs.width + gv.width + 30) + 20
    H_ = (40 + t_rows * t_h + 24 + max(xs.height, gv.height) + 30 + rows * cell_h + 30 + r_rows * r_cell_h +
          env_h + 20)
    sheet = Image.new('RGBA', (W_, H_), BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 3 contact sheet (Mars) - terrain tiled 8x8 at 2x (tops with '
                     'random-rotation blockstates are shown rotated as in game), a cut through Mars and a mixed '
                     'ground patch, every texture at 8x, model renders, sky art and the nav icon', fill=INK, font=font)
    y0 = 40
    for k, name in enumerate(TERRAIN):
        x = 10 + (k % t_cols) * t_w
        y = y0 + (k // t_cols) * t_h
        im = images[name]
        rot = name in ROTATED_TOPS
        d.text((x, y), f'block/{name}' + ('  (rotated variants)' if rot else ''), fill=(170, 205, 220, 255),
               font=font)
        sheet.alpha_composite(tiled(im, 8, 2, rotations=rot), (x, y + 14))
    y0 += t_rows * t_h
    d.text((10, y0), 'Cross-section: regolith / canyon sediment / bedrock with hematite + subsurface ice / ferric '
                     'clay / basalt, polar ice cliff (2x)        Ground: regolith, dust, cinder, basalt, rock, polar cap '
                     '(2x)', fill=INK, font=font)
    sheet.alpha_composite(xs, (10, y0 + 16))
    sheet.alpha_composite(gv, (10 + xs.width + 30, y0 + 16))
    y0 += 24 + max(xs.height, gv.height) + 10
    for k, (kind, name, im) in enumerate(entries):
        x = 10 + (k % cols) * cell_w
        y = y0 + (k // cols) * cell_h
        sheet.alpha_composite(g1.checker(128, 128), (x, y + 14))
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y + 14))
        d.text((x, y), f'{kind}/{name}', fill=INK if kind == 'item' else (170, 205, 220, 255), font=font)
        sx = x + 134
        sheet.alpha_composite(g1.slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        sheet.alpha_composite(dark, (sx + 22, y + 14))
        sheet.alpha_composite(g1.slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 12, y + 54))
        if kind == 'block':
            tile = Image.new('RGBA', (48, 48), (16, 18, 22, 255))
            for a in range(3):
                for b in range(3):
                    tile.alpha_composite(im, (a * 16, b * 16))
            sheet.alpha_composite(tile, (sx + 46, y + 54))
    y0 += rows * cell_h + 10
    d.text((10, y0), 'Block models (software render of the generated JSON; front = north, seen from the north-east; '
                     '* lamp shown untinted)', fill=INK, font=font)
    for k, (lbl, im) in enumerate(renders):
        x = 10 + (k % r_cols) * r_cell_w
        y = y0 + 18 + (k // r_cols) * r_cell_h
        sheet.alpha_composite(im, (x + (r_cell_w - 10 - im.width) // 2, y + (r_cell_h - 26 - im.height)))
        d.text((x, y + r_cell_h - 22), lbl, fill=INK_DIM, font=font)
    y = y0 + 18 + r_rows * r_cell_h + 6
    d.text((10, y), 'Environment: mars_orbit_view (512, at 1/2), phobos 32 / deimos 16 / mars_sun 32 / earth_from_mars '
                    '8 (at 4x), gui nav icon (32 at 4x)', fill=INK, font=font)
    x = 10
    for name, im in env:
        sheet.alpha_composite(g1.checker(im.width, im.height), (x, y + 16))
        sheet.alpha_composite(im, (x, y + 16))
        d.text((x, y + 18 + im.height), name, fill=INK_DIM, font=font)
        x += im.width + 16
    return sheet


# ============================================================================================ output

def save(c, kind, name, scale=1):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    if scale != 1:
        img = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {p[3] for p in im.get_flattened_data()}
        if n not in TRANSLUCENT_OK and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    for n, im in items:
        cols = {p for p in im.get_flattened_data() if p[3]}
        if len(cols) > 20:
            print(f'  note item/{n}: {len(cols)} colours')
    mars_v = save(mars_orbit_view(), 'environment', 'mars_orbit_view', 2)
    sky = [(n, save(fn(), 'environment', n)) for n, fn in (('phobos', phobos), ('deimos', deimos),
                                                           ('mars_sun', mars_sun), ('earth_from_mars', earth_from_mars))]
    nav = save(nav_mars(), 'gui', 'nav_mars')
    save(nav, 'gui', 'nav/mars')

    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    from shaped_machines import SHAPED   # Stage 7: generate_machine_models.py owns these
    for block, st in STATES.items():
        if block in SHAPED:
            continue
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for block, mname in BLOCK_ITEMS.items():
        if block in SHAPED:
            continue
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{mname}'})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    for p in check_models():
        print('  CHECK', p)

    images = dict(blocks)
    renders = [(lbl, render_model(MODELS[m], images)) for lbl, m in RENDERS]
    env = [('environment/mars_orbit_view', mars_v.resize((256, 256), Image.NEAREST))] + \
          [(f'environment/{n}', im.resize((im.width * 4, im.height * 4), Image.NEAREST)) for n, im in sky] + \
          [('gui/nav_mars (= gui/nav/mars)', nav.resize((128, 128), Image.NEAREST))]
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(blocks, items, renders, env, images)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage3.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} '
          f'blockstates, {len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
