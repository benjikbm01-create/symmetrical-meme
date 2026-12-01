#!/usr/bin/env python3
"""Starhaven Stage 6E art: the Elysian system. Terrain, resources and plants of Zephyria, Aurora and Pelagia, the
Updraft Turbine and Wave Generator, and the Elysian items - textures, block/item models, blockstates and a review
contact sheet (docs/art/contact_sheet_stage6_elysian.png). Loot, tags and text: tools/data/generate_stage6_elysian_*.

Run:  python3 tools/art/generate_textures_stage6_elysian.py
      (then python3 tools/art/generate_textures_ores.py, which composites the world ores onto these host stones)

Same art direction and toolkit as the Halcyon worlds (light from the top-left; every pixel placed by a hand-drawn
letter map, a hand-placed feature list or a deliberate geometric rule; no noise, no recolours). Each world has its own
ramps and pattern language:

  Zephyria  pale banded zephyr stone (cream, lilac and peach strata), foamy sky-blue aerolith full of round bubbles,
            mint meadow turf with gold and pink flecks over rosy soil, silver cloudwood with dark lenticels, coral-pink
            plume foliage, translucent windglass with a forked lightning scar, soft white cloud banks; feathery grass,
            skyblossoms, gossamer puffs, cascade ferns, hanging lavender cliffbells
  Aurora    dark green-grey slate veined with pale minerals, deep green turf with luminous flecks, blue-violet glowwood
            with glowing cyan seams under a luminous teal canopy, magenta duskbloom blossom, a biolume lamp; prism
            grass in five colours, pale blue lilies, glowing ferns, silver mistreed, glowcaps
  Pelagia   green-grey tuff with pumice, warm coral-white sand with pink shell bits, porous pale coralstone and its
            bricks, orange-gold sunreef coral, ringed spiral-palm trunks and long green fronds; golden sunfronds,
            pink glowing tideblooms, yellow brightkelp, purple seagrape clusters
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, WATER  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import wpx, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage3 import wgrid  # noqa: E402
from generate_textures_stage4_worlds import _slate, cells  # noqa: E402

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)


def ramp(*hs):
    return [hexc(h) for h in hs]


def spr(rows, pal, outline=False):
    return rows16(rows, pal, outline=outline)


def a(col, alpha):
    return (col[0], col[1], col[2], alpha)


# ============================================================================================ palettes
# -- Zephyria
ZS_CREAM = ramp('6e6254', '9c8f7c', 'c4b8a2', 'ddd3bf', 'f2ece0')      # zephyr stone: cream strata
ZS_LILAC = ramp('5e5470', '83789a', 'a59cbc', 'c4bdd6', 'e2ddee')      # lilac strata
ZS_PEACH = ramp('7a5848', 'a8806a', 'cfa58c', 'e6c4ab', 'f8e2d0')      # peach strata
AERO = ramp('4e6a8a', '7d9ec0', 'a8c8e4', 'cce4f6', 'f2faff')         # aerolith foam
ZT = ramp('2e5a48', '3e8064', '5aa882', '86cca0', 'c4ecc8')            # zephyr turf mint
ZSOIL = ramp('4a2e30', '6e4446', '8e5e5c', 'ae7c76', 'cc9c94')         # rosy soil
CW = ramp('5a5a6e', '8a8aa0', 'b4b4c8', 'd8d8e6', 'f4f4fa')            # cloudwood bark (silver)
CWP = ramp('7a7268', 'a89e90', 'cbc2b2', 'e3dccd', 'f6f1e6')           # cloudwood planks
PLUME = ramp('7a2a3e', 'b4485e', 'e2708a', 'f6a0b2', 'ffd2dc')         # plume leaves coral-pink
WG = ramp('3a6a8a', '6aa6c8', 'a2d6ee', 'd2f0fc', 'ffffff')            # windglass
GOLD = ramp('6a4a10', 'a87a1e', 'd8a838', 'f2cf5a', 'fff0a8')
PINK = ramp('6a1a3a', 'a83060', 'e0608e', 'f696b8', 'ffd0e2')
FERN = ramp('0c3a3e', '146066', '1f8e90', '4cc0bc', 'a2ecdc')
LAV = ramp('3a2458', '5e3c8a', '8a64b8', 'b494dc', 'e2ccff')
SILK = ramp('8a8aa0', 'b8b8cc', 'dcdce8', 'f2f2f8', 'ffffff')
# -- Aurora
AST = ramp('141c1c', '222e2e', '334242', '475a58', '64786f')            # aurora stone slate
VEIN = ramp('6a7e78', '8ea8a0', 'b4ccc2', 'd6ece2', 'f2fff8')          # pale mineral veins
AT = ramp('0c2a1c', '164a2e', '22683e', '348a50', '5cb070')            # aurora turf deep green
ASOIL = ramp('1c1418', '2e2026', '42303a', '58414c', '725862')         # dark soil
GW = ramp('140e2e', '22184a', '342868', '4a3c8a', '6a5cae')            # glowwood bark blue-violet
GLOW = ramp('0e4a5a', '1a8a9c', '30c4d4', '7ef0f4', 'd4ffff')          # glowing cyan
GWP = ramp('16163a', '262a5a', '363e7a', '4a5698', '6a78b8')           # glowwood planks
GLEAF = ramp('06302e', '0e5a52', '17887a', '3cbca8', '9cf0de')         # glowwood canopy teal
DUSK = ramp('3a0a3a', '6e1666', 'a42a92', 'd458c0', 'f6a6ea')          # duskbloom magenta
BIO = ramp('0c3a1c', '1a7a3a', '3cc05a', '8cf08c', 'e0ffd0')           # biolume green
PRISM = [hexc('e05a8a'), hexc('f2b33c'), hexc('5ad0a0'), hexc('5a9ef0'), hexc('b080f0')]   # prism grass tips
LILY = ramp('1a3a6a', '3a6ab4', '6aa0e6', 'aad2fa', 'eef8ff')
MIST = ramp('3e4a52', '6a7a84', '96a8b2', 'c2d2da', 'eef6fa')
CAPG = ramp('0e3a1a', '1c6a32', '3cb85a', '9cf0a0', 'eaffe0')          # glowcap
VIT = ramp('4a0e12', '8a1c22', 'c43a3a', 'ec7062', 'ffc2b0')           # vitalis red
SWEET = ramp('5a3a06', 'a06a10', 'e0a62a', 'ffd65a', 'fff6b8')         # sweetglow gold
LEAF = ramp('0c2a1a', '144a2a', '1e6a3a', '33944e', '68c47a')          # crop leaves
# -- Pelagia
TUFF = ramp('2a3430', '3e4c46', '56665c', '708274', '8ea090')          # pelagia tuff
PUM = ramp('8a8a7a', 'aaa89a', 'c8c6b6', 'e0ddd0', 'f6f4ec')           # pumice
PS = ramp('a88e78', 'c8ae96', 'e2cab2', 'f2dfca', 'fff4e6')            # pelagia sand
SHELL = ramp('a04a5a', 'd0707e', 'f0a0aa', 'ffcad0', 'fff0f2')
PSOIL = ramp('1e1612', '2e221a', '423224', '584430', '6e5a40')
CS = ramp('8a7e74', 'b0a498', 'd0c6ba', 'e8e0d6', 'faf6f0')            # coralstone
REEF = ramp('6a2a0a', 'b0501a', 'e6822a', 'ffb84a', 'ffe6a0')          # sunreef coral
PALM = ramp('3a2412', '5e3c1e', '86582e', 'aa7c48', 'cca472')          # spiral palm trunk
FROND = ramp('0c3418', '145a24', '1e8432', '3aae46', '86d872')         # fronds
SUN = ramp('6a4a06', 'a87a10', 'e0b028', 'f8d85a', 'fff4b0')           # sunfrond
TIDE = ramp('5a0a3a', '9a1a62', 'd83a92', 'ff7ac0', 'ffd0ec')          # tidebloom
BKELP = ramp('3a3a06', '6a6a10', 'a6a01e', 'dcd448', 'fff8a0')         # brightkelp
GRAPE = ramp('2a0e3a', '4a1a66', '7a32a0', 'aa62d0', 'e2b8f6')         # seagrape
# -- machines
W, G, CYN, NV = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY


# ============================================================================================ shared rules
def strata(c, bands, ramps, wave):
    """Horizontal strata: `bands` is a list of (top row, ramp index); each boundary is shifted per column by `wave`
    (a 16-entry offset list), with a lit row on top of each band and a dark row under it."""
    for x in range(16):
        for y in range(16):
            yy = (y - wave[x]) % 16
            idx = 0
            for top, k in bands:
                if yy >= top:
                    idx = k
            r = ramps[idx]
            band_top = max(t for t, _ in bands if t <= yy) if any(t <= yy for t, _ in bands) else 0
            if yy == band_top:
                col = r[3]
            elif yy == band_top + 1 and (x + yy) % 5 == 0:
                col = r[4]
            else:
                nxt = [t for t, _ in bands if t > yy]
                col = r[1] if nxt and yy == min(nxt) - 1 else r[2]
            c.px(x, y, col)


def bubbles(c, spots, rmp, rim=0):
    """Round pits/bubbles: (x, y, radius) each with a dark rim at the lower-right, a lit lip at the upper-left."""
    for bx, by, r in spots:
        for dy in range(-r - 1, r + 2):
            for dx in range(-r - 1, r + 2):
                d = math.hypot(dx, dy)
                if d <= r - 0.3:
                    wpx(c, bx + dx, by + dy, rmp[1] if dx + dy > 0 else rmp[rim])
                elif d <= r + 0.6:
                    wpx(c, bx + dx, by + dy, rmp[4] if dx + dy < 0 else rmp[2])


def line(c, pts, col_fn, wrap=True):
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        n = max(abs(x1 - x0), abs(y1 - y0), 1)
        for k in range(n + 1):
            t = k / n
            x, y = round(x0 + (x1 - x0) * t), round(y0 + (y1 - y0) * t)
            col = col_fn(k)
            if wrap:
                wpx(c, x, y, col)
            elif 0 <= x < 16 and 0 <= y < 16:
                c.px(x, y, col)


def planks(rmp, joints=(4, 11), grain=7):
    c = Canvas(fill=rmp[2])
    for row in range(4):
        y0 = row * 4
        c.hline(0, 15, y0, rmp[3])
        c.hline(0, 15, y0 + 3, rmp[0])
        for x in range(16):
            if (x + row * 5) % grain < 3:
                c.px(x, y0 + 2, rmp[1])
        if row % 2 == 1:
            j = joints[0] if row == 1 else joints[1]
            for y in range(y0, y0 + 3):
                c.px(j, y, rmp[0])
            c.px(j + 1, y0, rmp[4])
    for x, y in ((2, 1), (13, 9), (8, 13)):
        c.px(x, y, rmp[4])
    return c


def log_top(bark, heart, rings):
    c = Canvas(fill=bark[0])
    circle(c, 7.5, 7.5, -1, 7.6, lambda x, y, d, s: bark[1] if d > 6.6 else (rings[3] if int(d) % 2 == 0 else rings[2]))
    circle(c, 7.5, 7.5, -1, 2.2, lambda x, y, d, s: heart[3] if s > 0 else heart[2])
    return c


def leaves(rmp, spots, accent=None, accent_pts=()):
    """Foliage with see-through gaps: rounded leaf clusters (x, y) of 3x3 lit at the top-left, gaps between."""
    c = Canvas()
    for x, y in spots:
        wgrid(c, ['.43.', '4322', '3221', '.11.'], {'4': rmp[4], '3': rmp[3], '2': rmp[2], '1': rmp[1]}, x, y)
    for x in range(16):
        for y in range(16):
            if c.get(x, y)[3] == 0 and ((x * 7 + y * 3) % 11 in (0, 4)):
                c.px(x, y, rmp[0])               # dark interior leaves seen through the gaps
    if accent:
        for x, y in accent_pts:
            wpx(c, x, y, accent)
    return c


# ============================================================================================ Zephyria
WAVE_Z = [0, 0, 1, 1, 1, 2, 2, 1, 1, 0, 0, -1, -1, -1, 0, 0]


def zephyr_stone():
    """Banded sedimentary stone: cream, lilac and peach strata of different thickness, gently waving, each lit along
    its top; a few dark grains."""
    c = Canvas()
    strata(c, [(0, 0), (4, 1), (7, 0), (11, 2), (14, 1)], [ZS_CREAM, ZS_LILAC, ZS_PEACH], WAVE_Z)
    for x, y in ((3, 2), (12, 5), (6, 9), (14, 12), (1, 13), (9, 14)):
        wpx(c, x, y, ZS_CREAM[0])
    return c


def aerolith():
    """Foam rock: pale sky-blue, crowded with round gas bubbles of three sizes (dark inside, lit lips)."""
    c = Canvas(fill=AERO[3])
    for y in range(16):
        for x in range(16):
            if (x + 2 * y) % 9 == 0:
                c.px(x, y, AERO[2])
    bubbles(c, [(3, 3, 2), (11, 2, 1), (8, 7, 2), (14, 9, 1), (2, 11, 1), (6, 13, 2), (12, 14, 1), (13, 5, 0),
                (0, 7, 0), (10, 11, 0)], AERO)
    return c


def zephyr_turf_top():
    """Meadow from above: mint tussocks (lit tips, dark creases), gold and pink flower flecks."""
    cmap = ['AAABBBBCCCCDDDAA', 'AAABBBBCCCCDDDDA', 'EAABBBBCCCDDDDDE', 'EEEFFFBCCGGGDDEE',
            'EEEFFFFFGGGGGHEE', 'IEEFFFFFGGGGHHHI', 'IIIJJFFFGGKKHHHI', 'IIIJJJJKKKKKHHII',
            'LLIJJJJKKKKMMMLL', 'LLLNNJJKKKMMMMLL', 'LLNNNNOOOOMMMPLL', 'QLNNNNOOOOOPPPPQ',
            'QQQNRROOOOSSPPQQ', 'QQRRRRROOSSSSPQQ', 'AQRRRRRTTSSSSAAA', 'AAAARRTTTTTDDAAA']
    tones = {k: (3 if k in 'BFJNRS' else 2) for k in 'ABCDEFGHIJKLMNOPQRST'}
    c = Canvas()
    cells(c, cmap, tones, ZT)
    for x, y in ((4, 2), (13, 6), (2, 9), (9, 12), (15, 14)):
        wpx(c, x, y, GOLD[4])
    for x, y in ((8, 4), (5, 15), (11, 9)):
        wpx(c, x, y, PINK[3])
        wpx(c, x + 1, y, PINK[2])
    return c


def zephyr_soil():
    c = Canvas(fill=ZSOIL[2])
    for x, y in [(1, 1), (6, 2), (11, 1), (3, 5), (9, 6), (14, 5), (0, 9), (6, 10), (12, 9), (3, 13), (9, 14), (14, 13)]:
        wgrid(c, ['ab', 'bd'], {'a': ZSOIL[4], 'b': ZSOIL[3], 'd': ZSOIL[0]}, x, y)
    for x, y in ((4, 3), (8, 8), (1, 12), (12, 12)):
        wpx(c, x, y, ZSOIL[1])
    return c


def zephyr_turf_side():
    c = zephyr_soil()
    fringe = [3, 4, 3, 2, 4, 5, 4, 3, 3, 4, 6, 4, 3, 2, 3, 4]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, ZT[3] if y == 0 else (ZT[2] if y < d - 1 else ZT[1]))
    for x, y in ((2, 1), (9, 1), (13, 0)):
        c.px(x, y, GOLD[4])
    return c


def cloudwood_side():
    """Silver bark: soft vertical fibres in four tones, dark horizontal lenticels in pairs, a pale knot."""
    c = Canvas()
    for x in range(16):
        col = [CW[3], CW[2], CW[3], CW[4], CW[3], CW[3], CW[2], CW[3]][x % 8]
        for y in range(16):
            c.px(x, y, col)
    for x0, y in ((1, 2), (9, 4), (4, 8), (12, 10), (2, 13), (8, 14)):
        for k in range(3):
            wpx(c, x0 + k, y, CW[0] if k == 1 else CW[1])
        wpx(c, x0 + 1, y + 1, CW[4])
    wgrid(c, ['.3.', '313', '.3.'], {'3': CW[1], '1': CW[0]}, 12, 1)
    return c


def cloudwood_top():
    return log_top(CW, PINK, ramp('6a6a80', '9a9ab0', 'c2c2d4', 'dedeea', 'f8f8fc'))


def cloudwood_planks():
    return planks(CWP)


def plume_leaves():
    return leaves(PLUME, [(0, 0), (5, 1), (10, 0), (13, 4), (2, 5), (7, 6), (11, 9), (0, 10), (5, 11), (9, 13), (14, 13)],
                  accent=GOLD[4], accent_pts=((3, 2), (12, 6), (7, 12)))


def windglass():
    """Translucent pale-cyan glass with a lit frame of facets and a forked lightning scar fused through it."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            facet = ((x // 4) + (y // 4)) % 2
            c.px(x, y, a(WG[2] if facet else WG[3], 150))
    for x in range(16):
        c.px(x, 0, a(WG[4], 220))
        c.px(x, 15, a(WG[1], 200))
    for y in range(16):
        c.px(0, y, a(WG[4], 220))
        c.px(15, y, a(WG[1], 200))
    line(c, [(9, 1), (7, 4), (9, 7), (6, 10), (8, 13), (6, 15)], lambda k: a(WG[4], 255) if k % 2 else a(GOLD[4], 255), wrap=False)
    line(c, [(9, 7), (12, 9), (11, 12)], lambda k: a(WG[4], 240), wrap=False)
    line(c, [(7, 4), (4, 5)], lambda k: a(WG[4], 240), wrap=False)
    return c


def zephyr_cloud():
    """Soft white vapour: mostly translucent white, a little denser in round puffs, with a faint blue underside."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            c.px(x, y, (240, 246, 252, 120 if y < 12 else 110))
    for cx, cy, r in ((4, 4, 3.4), (11, 6, 3.0), (6, 11, 2.6), (13, 13, 2.2)):
        circle(c, cx, cy, -1, r, lambda x, y, d, s: (255, 255, 255, 175 if s > 0 else 150))
    for x in range(16):
        c.px(x, 15, (210, 226, 244, 120))
    return c


def zephyr_grass():
    """Feathery meadow grass: five arching blades, mint at the base, pale gold at the plumed tips."""
    c = Canvas()
    blades = [[(2, 15), (2, 11), (3, 7), (5, 4)], [(5, 15), (5, 10), (4, 6), (2, 3)], [(8, 15), (8, 9), (9, 5), (9, 1)],
              [(11, 15), (11, 10), (12, 6), (14, 4)], [(13, 15), (13, 12), (14, 9), (15, 7)]]
    for b in blades:
        line(c, b, lambda k: ZT[2] if k < 4 else ZT[3], wrap=False)
        tx, ty = b[-1]
        for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 1)):
            if 0 <= tx + dx < 16 and 0 <= ty + dy < 16:
                c.px(tx + dx, ty + dy, GOLD[4] if dx == 0 and dy == 0 else GOLD[3])
    return c


def skyblossom():
    """Three coral-pink five-petalled blossoms with gold hearts on mint stems."""
    c = Canvas()
    for sx, top in ((4, 5), (11, 3), (8, 9)):
        line(c, [(sx, 15), (sx, top + 2)], lambda k: ZT[2], wrap=False)
        wgrid(c, ['.3.', '3g3', '.2.'], {'3': PINK[3], 'g': GOLD[4], '2': PINK[2]}, sx - 1, top)
        c.px(sx - 2, top + 1, PINK[2])
        c.px(sx + 2, top + 1, PINK[1])
    c.px(5, 12, ZT[3])
    c.px(10, 11, ZT[3])
    return c


def gossamer_puff():
    """A round white seed puff on a slender stem: a ring of radiating threads with lit tips and a silver core."""
    c = Canvas()
    line(c, [(8, 15), (8, 9)], lambda k: ZT[2], wrap=False)
    c.px(7, 12, ZT[3])
    c.px(9, 13, ZT[3])
    for ang in range(0, 360, 30):
        r = math.radians(ang)
        for d in (2, 3, 4):
            x, y = round(8 + d * math.cos(r)), round(5 + d * math.sin(r))
            if 0 <= x < 16 and 0 <= y < 16:
                c.px(x, y, SILK[4] if d == 4 else SILK[2])
    circle(c, 8, 5, -1, 1.4, lambda x, y, d, s: SILK[3] if s > 0 else SILK[1])
    return c


def cascade_fern():
    """A teal fern of the spray: three fronds with paired leaflets, droplets of water on the tips."""
    c = Canvas()
    for base, tip in (((5, 15), (2, 3)), ((8, 15), (9, 1)), ((10, 15), (14, 4))):
        pts = [base, ((base[0] + tip[0]) // 2, 8), tip]
        line(c, pts, lambda k: FERN[1], wrap=False)
        for k in range(3, 12, 2):
            t = k / 13
            x = round(base[0] + (tip[0] - base[0]) * t)
            y = round(base[1] + (tip[1] - base[1]) * t)
            for side in (-1, 1):
                if 0 <= x + side < 16 and 0 <= y < 16:
                    c.px(x + side, y, FERN[3] if side < 0 else FERN[2])
        c.px(tip[0], tip[1], WATER[4])
    return c


def cliffbell():
    """Hanging lavender bells on a dark stem, each bell lit on the left with a glowing pale rim."""
    c = Canvas()
    line(c, [(8, 0), (8, 3), (6, 6), (6, 8)], lambda k: LAV[1], wrap=False)
    line(c, [(8, 3), (11, 6), (11, 9)], lambda k: LAV[1], wrap=False)
    for bx, by in ((6, 9), (11, 10), (8, 13)):
        wgrid(c, ['.33.', '3322', '3221', '4444'], {'3': LAV[3], '2': LAV[2], '1': LAV[1], '4': LAV[4]}, bx - 2, by - 1)
    line(c, [(8, 3), (8, 11)], lambda k: LAV[1], wrap=False)
    return c


def crop_frames(kind):
    """Four growth stages by rule: a stem rising (3, 6, 9, 12 px) with paired leaves every three pixels; ripe produce
    on the last stage (gossamer: silk puffs; vitalis: red roots showing at the base and a red flower; sweetglow: gold
    berries in clusters)."""
    frames = []
    for stage in range(4):
        c = Canvas()
        h = 3 + stage * 3
        for sx in (4, 11):
            line(c, [(sx, 15), (sx, 15 - h)], lambda k: LEAF[2], wrap=False)
            for k in range(2, h, 3):
                y = 15 - k
                c.px(sx - 1, y, LEAF[3])
                c.px(sx + 1, y - 1, LEAF[2])
                if stage >= 2:
                    c.px(sx - 2, y - 1, LEAF[3])
                    c.px(sx + 2, y - 2, LEAF[1])
            top = 15 - h
            if stage == 3:
                if kind == 'gossamer':
                    circle(c, sx, top, -1, 2.2, lambda x, y, d, s: SILK[4] if s > 0 else SILK[2])
                elif kind == 'vitalis':
                    wgrid(c, ['.3.', '343', '.2.'], {'3': VIT[3], '4': VIT[4], '2': VIT[2]}, sx - 1, top - 1)
                    c.px(sx - 1, 15, VIT[2])
                    c.px(sx + 1, 15, VIT[3])
                else:
                    for dx, dy in ((-1, 0), (1, 1), (0, 2), (-2, 3), (2, 3)):
                        x, y = sx + dx, top + dy + 1
                        if 0 <= x < 16:
                            c.px(x, y, SWEET[4] if dy % 2 == 0 else SWEET[3])
            elif stage == 2:
                c.px(sx, top, {'gossamer': SILK[2], 'vitalis': VIT[2], 'sweetglow': SWEET[1]}[kind])
        frames.append(c)
    return frames


def gossamer_crop(stage):
    return crop_frames('gossamer')[stage]


# ============================================================================================ Aurora
def aurora_stone():
    """Dark green-grey slate in angular cells, crossed by two thin pale mineral veins that glint."""
    cmap = ['AAAABBBBBBCCCCAA', 'AAAABBBBBBCCCCCA', 'DAAAABBBBBCCCCCD', 'DDDDDEEEEEEFFFDD',
            'DDDDEEEEEEEFFFFD', 'GGDDEEEEEEFFFFFG', 'GGGGHHHHEEFFFFGG', 'GGGGHHHHHIIIIGGG',
            'JGGGHHHHHIIIIIJJ', 'JJJKKKHHHIIIIJJJ', 'JJJKKKKKLLLLMMJJ', 'NNKKKKKKLLLLMMMN',
            'NNNKKKOOOLLLMMNN', 'NNNNOOOOOOLMMMNN', 'AANNOOOOOOOMMAAA', 'AAAANOOOOOBBBAAA']
    tones = {k: (2 if k in 'ACFHKM' else 3 if k in 'BEJL' else 1) for k in 'ABCDEFGHIJKLMNO'}
    c = Canvas()
    cells(c, cmap, tones, AST, joint=0)
    line(c, [(0, 4), (4, 6), (9, 5), (15, 8)], lambda k: VEIN[2] if k % 3 else VEIN[4])
    line(c, [(2, 12), (7, 13), (12, 11)], lambda k: VEIN[1] if k % 2 else VEIN[3])
    return c


def aurora_turf_top():
    """Deep green turf in tufts, sprinkled with tiny luminous flecks (cyan and violet) like dew under the aurora."""
    cmap = ['AAAABBBBCCCCDDDA', 'AAAABBBBCCCCDDDD', 'EAAABBBBCCCCDDDE', 'EEEFFFFBGGGGHHEE',
            'EEEFFFFFGGGGHHHE', 'IEEFFFFFGGGGHHHI', 'IIIJJJJKKKKKLLII', 'IIIJJJJKKKKKLLLI',
            'MMIJJJJKKKKKLLMM', 'MMMNNNNOOOOPPPMM', 'MMMNNNNOOOOPPPPM', 'QMMNNNNOOOOPPPPQ',
            'QQQRRRRSSSSTTTQQ', 'QQQRRRRSSSSTTTTQ', 'AQQRRRRSSSSTTTAA', 'AAAARRRSSSSDDAAA']
    tones = {k: (3 if k in 'BFJNRS' else 2) for k in 'ABCDEFGHIJKLMNOPQRST'}
    c = Canvas()
    cells(c, cmap, tones, AT)
    for x, y in ((3, 1), (12, 3), (6, 7), (14, 9), (1, 12), (9, 14)):
        wpx(c, x, y, GLOW[4])
    for x, y in ((8, 2), (2, 6), (11, 11), (5, 15)):
        wpx(c, x, y, PRISM[4])
    return c


def aurora_soil():
    c = Canvas(fill=ASOIL[2])
    for x, y in [(1, 1), (6, 2), (11, 1), (3, 5), (9, 6), (14, 5), (0, 9), (6, 10), (12, 9), (3, 13), (9, 14), (14, 13)]:
        wgrid(c, ['ab', 'bd'], {'a': ASOIL[4], 'b': ASOIL[3], 'd': ASOIL[0]}, x, y)
    for x, y in ((5, 4), (10, 11)):
        wpx(c, x, y, GLOW[2])                       # a glowing rootlet now and then
    return c


def aurora_turf_side():
    c = aurora_soil()
    fringe = [4, 3, 4, 5, 3, 4, 6, 4, 3, 4, 5, 3, 4, 5, 4, 3]
    for x, d in enumerate(fringe):
        for y in range(d):
            c.px(x, y, AT[3] if y == 0 else (AT[2] if y < d - 1 else AT[1]))
    for x, y in ((3, 1), (10, 2)):
        c.px(x, y, GLOW[4])
    return c


def glowwood_side():
    """Blue-violet bark in long plates, the seams between them glowing cyan; a brighter node where two seams meet."""
    c = Canvas()
    for x in range(16):
        col = [GW[2], GW[3], GW[2], GW[1], GW[2], GW[3], GW[2], GW[2]][x % 8]
        for y in range(16):
            c.px(x, y, col)
    for x0, shift in ((3, 0), (10, 1)):
        for y in range(16):
            x = (x0 + (y // 6) * (1 if shift else -1)) % 16
            c.px(x, y, GLOW[2] if y % 4 else GLOW[3])
    for x, y in ((3, 5), (11, 11)):
        c.px(x, y, GLOW[4])
    return c


def glowwood_top():
    return log_top(GW, GLOW, ramp('1a1040', '2a2060', '3c3480', '544aa0', '7468c4'))


def glowwood_planks():
    c = planks(GWP, joints=(6, 9))
    for x, y in ((3, 2), (12, 10)):
        c.px(x, y, GLOW[2])
    return c


def glowwood_leaves():
    return leaves(GLEAF, [(1, 0), (6, 1), (11, 0), (14, 4), (3, 5), (8, 6), (12, 9), (0, 10), (5, 11), (10, 13), (15, 13)],
                  accent=GLOW[4], accent_pts=((2, 1), (9, 7), (13, 10), (6, 12), (0, 11)))


def duskbloom_leaves():
    c = leaves(DUSK, [(0, 0), (5, 0), (10, 1), (13, 5), (2, 4), (8, 5), (11, 10), (0, 9), (5, 10), (9, 13), (14, 14)],
               accent=GOLD[4], accent_pts=((1, 1), (11, 2), (9, 6), (3, 11), (12, 11)))
    return c


def biolume_lamp():
    """A glass cube framed in dark glowwood, full of luminous green gel in soft blobs."""
    c = Canvas(fill=BIO[2])
    circle(c, 5, 5, -1, 3.2, lambda x, y, d, s: BIO[4] if s > 1 else BIO[3])
    circle(c, 11, 10, -1, 2.8, lambda x, y, d, s: BIO[4] if s > 1 else BIO[3])
    circle(c, 4, 12, -1, 1.8, lambda x, y, d, s: BIO[3])
    for x in range(16):
        c.px(x, 0, GWP[3])
        c.px(x, 15, GWP[0])
    for y in range(16):
        c.px(0, y, GWP[3])
        c.px(15, y, GWP[0])
    c.px(2, 2, (255, 255, 255, 255))
    return c


def prism_grass():
    """Many-coloured meadow grass: six blades, green below, each tipped with one of five colours."""
    c = Canvas()
    blades = [((1, 15), (2, 6)), ((4, 15), (3, 3)), ((7, 15), (8, 5)), ((9, 15), (10, 2)), ((12, 15), (13, 6)), ((14, 15), (15, 9))]
    for i, (b, t) in enumerate(blades):
        line(c, [b, t], lambda k: AT[2] if k < 5 else AT[3], wrap=False)
        tip = PRISM[i % 5]
        c.px(t[0], t[1], tip)
        if t[1] + 1 < 16:
            c.px(t[0], t[1] + 1, tip)
    return c


def aurora_lily():
    """A pale blue lily: a trumpet of three petals with a glowing white throat, two broad leaves."""
    c = Canvas()
    line(c, [(8, 15), (8, 7)], lambda k: AT[2], wrap=False)
    for x, y in ((6, 12), (5, 11), (10, 13), (11, 12)):
        c.px(x, y, AT[3])
    wgrid(c, ['3...3', '33.33', '.323.', '.242.', '..2..'], {'3': LILY[3], '2': LILY[2], '4': LILY[4]}, 6, 2)
    c.px(8, 4, (255, 255, 255, 255))
    return c


def lumen_fern():
    """A glowing fern: three curling fronds, dark teal at the base brightening to luminous cyan at the coiled tips."""
    c = Canvas()
    for base, mid, tip in (((4, 15), (3, 9), (2, 4)), ((8, 15), (8, 8), (7, 2)), ((11, 15), (12, 9), (14, 5))):
        line(c, [base, mid, tip], lambda k: GLOW[0] if k < 4 else (GLOW[1] if k < 8 else GLOW[2]), wrap=False)
        c.px(tip[0], tip[1], GLOW[4])
        c.px(tip[0] + 1, tip[1], GLOW[3])
        c.px(tip[0] + 1, tip[1] + 1, GLOW[3])
        for k in (5, 8):
            t = k / 12
            x = round(base[0] + (tip[0] - base[0]) * t)
            y = round(base[1] + (tip[1] - base[1]) * t)
            if 0 <= x - 1 < 16:
                c.px(x - 1, y, GLOW[2])
            if 0 <= x + 1 < 16:
                c.px(x + 1, y - 1, GLOW[1])
    return c


def mistreed():
    """Tall silver reeds with brown seed heads."""
    c = Canvas()
    for x, top in ((3, 2), (6, 0), (9, 3), (12, 1)):
        line(c, [(x, 15), (x, top + 3)], lambda k: MIST[2] if k % 4 else MIST[3], wrap=False)
        for y in range(top, top + 3):
            c.px(x, y, ZSOIL[2] if y > top else ZSOIL[3])
    for x, y in ((4, 9), (7, 7), (10, 10), (11, 6)):
        c.px(x, y, MIST[3])
    return c


def glowcap():
    """A cluster of three glowing caps on pale stems, lit rims and dotted tops."""
    c = Canvas()
    for cx, top, r in ((5, 7, 3), (11, 5, 3), (8, 10, 2)):
        line(c, [(cx, 15), (cx, top + 1)], lambda k: CAPG[4] if k % 3 else CAPG[3], wrap=False)
        for dx in range(-r, r + 1):
            for dy in range(0, 2):
                x, y = cx + dx, top + dy
                if abs(dx) == r and dy == 0:
                    continue
                c.px(x, y, CAPG[3] if dy == 0 else CAPG[2])
        c.px(cx - r + 1, top, CAPG[4])
        c.px(cx + 1, top, CAPG[1])
    return c


def vitalis_crop(stage):
    return crop_frames('vitalis')[stage]


def sweetglow_crop(stage):
    return crop_frames('sweetglow')[stage]


# ============================================================================================ Pelagia
def pelagia_tuff():
    """Green-grey volcanic tuff: soft rounded patches, pale pumice lumps and dark pores."""
    cmap = ['AAAABBBBBBCCCCAA', 'AAAABBBBBBCCCCAA', 'DAAABBBBBCCCCCDD', 'DDDDEEEEEECCCDDD',
            'DDDDEEEEEEEFFFFD', 'GGDDEEEEEEFFFFFG', 'GGGGHHHHEEFFFFGG', 'GGGGHHHHHIIIIGGG',
            'JGGGHHHHHIIIIIJJ', 'JJJKKKHHHIIIIJJJ', 'JJJKKKKKLLLLMMJJ', 'NNKKKKKKLLLLMMMN',
            'NNNKKKOOOLLLMMNN', 'NNNNOOOOOOLMMMNN', 'AANNOOOOOOOMMAAA', 'AAAANOOOOOBBBAAA']
    tones = {k: (2 if k in 'ACFHKM' else 3 if k in 'BEJL' else 2) for k in 'ABCDEFGHIJKLMNO'}
    c = Canvas()
    cells(c, cmap, tones, TUFF, joint=1)
    for x, y in ((3, 3), (12, 7), (6, 12)):
        wgrid(c, ['ab', 'bc'], {'a': PUM[4], 'b': PUM[2], 'c': PUM[1]}, x, y)
    for x, y in ((9, 2), (1, 8), (14, 13), (10, 10)):
        wpx(c, x, y, TUFF[0])
    return c


def pelagia_sand():
    """Warm coral-white sand in fine rows of grains, with a few pink shell fragments and dark grains."""
    c = Canvas(fill=PS[2])
    for y in range(16):
        for x in range(16):
            k = (x * 3 + y * 5) % 7
            if k == 0:
                c.px(x, y, PS[3])
            elif k == 3:
                c.px(x, y, PS[1])
    for x, y in ((2, 3), (11, 6), (6, 12)):
        wgrid(c, ['ab', '.c'], {'a': SHELL[3], 'b': SHELL[2], 'c': SHELL[1]}, x, y)
    for x, y in ((8, 1), (14, 10), (1, 14)):
        wpx(c, x, y, PS[0])
    return c


def pelagia_soil():
    c = Canvas(fill=PSOIL[2])
    for x, y in [(1, 1), (6, 2), (11, 1), (3, 5), (9, 6), (14, 5), (0, 9), (6, 10), (12, 9), (3, 13), (9, 14), (14, 13)]:
        wgrid(c, ['ab', 'bd'], {'a': PSOIL[4], 'b': PSOIL[3], 'd': PSOIL[0]}, x, y)
    for x, y in ((5, 3), (12, 12), (2, 7)):
        wpx(c, x, y, FROND[3])                       # moss specks
    return c


def coralstone():
    """Pale porous limestone: soft blocks of tone, round pores (dark, lit lip) and a blush of pink."""
    c = Canvas(fill=CS[3])
    for y in range(16):
        for x in range(16):
            if (x + y * 2) % 11 == 0:
                c.px(x, y, CS[2])
            elif (x * 2 + y) % 13 == 0:
                c.px(x, y, CS[4])
    bubbles(c, [(3, 2, 1), (10, 4, 1), (6, 8, 1), (13, 11, 1), (2, 12, 1), (9, 14, 0), (14, 1, 0), (0, 6, 0)], CS)
    for x, y in ((7, 3), (12, 7), (4, 15)):
        wpx(c, x, y, SHELL[2])
    return c


def coralstone_bricks():
    """Coralstone cut into offset bricks with dark mortar and a lit top edge on each brick."""
    c = Canvas(fill=CS[3])
    for row in range(4):
        y0 = row * 4
        c.hline(0, 15, y0 + 3, CS[0])
        c.hline(0, 15, y0, CS[4])
        off = 0 if row % 2 == 0 else 4
        for x in (off, off + 8):
            for y in range(y0, y0 + 3):
                c.px(x % 16, y, CS[0])
            c.px((x + 1) % 16, y0, CS[4])
        for x in range(16):
            if (x + row * 3) % 6 == 2:
                c.px(x, y0 + 2, CS[2])
    for x, y in ((5, 1), (12, 6), (2, 9), (10, 13)):
        c.px(x, y, CS[1])
    return c


def sunreef_coral():
    """Branching orange-gold coral: forked branches with lit tips over a darker coral body."""
    c = Canvas(fill=REEF[1])
    for y in range(16):
        for x in range(16):
            if (x + y) % 5 == 0:
                c.px(x, y, REEF[0])
    for pts in ([(2, 15), (3, 10), (1, 6), (2, 2)], [(3, 10), (6, 7), (6, 3)], [(9, 15), (9, 9), (12, 6), (13, 1)],
                [(9, 9), (7, 12)], [(12, 6), (15, 8)], [(13, 15), (14, 12)]):
        line(c, pts, lambda k: REEF[3] if k % 3 else REEF[2])
        wpx(c, pts[-1][0], pts[-1][1], REEF[4])
    return c


def spiralpalm_side():
    """Ringed palm trunk: tan bark in horizontal rings that step diagonally (the spiral), dark below each ring."""
    c = Canvas(fill=PALM[2])
    for y in range(16):
        for x in range(16):
            k = (y + x // 4) % 4
            c.px(x, y, PALM[3] if k == 0 else PALM[1] if k == 3 else PALM[2])
    for x, y in ((2, 5), (9, 2), (13, 11), (5, 13)):
        c.px(x, y, PALM[4])
    return c


def spiralpalm_top():
    return log_top(PALM, SUN, ramp('4a3018', '6e4a28', '926638', 'b4844c', 'd2a46a'))


def spiralpalm_fronds():
    """Long green fronds: diagonal ribs with leaflets on both sides, gaps between."""
    c = Canvas()
    for x0, y0, dx in ((0, 2, 1), (4, 0, 1), (9, 3, 1), (15, 6, -1), (2, 9, 1), (12, 11, -1), (6, 12, 1)):
        for k in range(6):
            x, y = x0 + dx * k, y0 + k // 2
            wpx(c, x, y, FROND[2])
            wpx(c, x, y - 1, FROND[3] if k % 2 else FROND[4])
            wpx(c, x, y + 1, FROND[1])
    return c


def sunfrond():
    """A golden beach shrub: fanned stiff fronds, gold at the tips, a few seed beads."""
    c = Canvas()
    for tip in ((1, 5), (4, 2), (8, 1), (12, 2), (15, 5), (14, 9), (2, 9)):
        line(c, [(8, 15), (8, 12), tip], lambda k: FROND[2] if k < 5 else SUN[3], wrap=False)
        c.px(tip[0], tip[1], SUN[4])
    for x, y in ((7, 9), (9, 8), (8, 11)):
        c.px(x, y, SUN[2])
    return c


def tidebloom():
    """A glowing pink anemone: a squat column and a crown of curling tentacles with bright tips."""
    c = Canvas()
    wgrid(c, ['.2222.', '233332', '233332', '.2222.'], {'2': TIDE[1], '3': TIDE[2]}, 5, 11)
    for tip in ((1, 4), (3, 1), (6, 3), (8, 0), (10, 3), (13, 1), (15, 5), (12, 7), (4, 7)):
        line(c, [(8, 11), tip], lambda k: TIDE[2] if k < 3 else TIDE[3], wrap=False)
        c.px(tip[0], tip[1], TIDE[4])
    return c


def brightkelp():
    """Sunlit yellow kelp: two wavy ribbon fronds with gas-float bulbs."""
    c = Canvas()
    for x0, ph in ((5, 0), (10, 2)):
        for y in range(16):
            x = x0 + [0, 1, 1, 0, -1, -1][(y + ph) % 6]
            c.px(x, y, BKELP[2])
            if 0 <= x + 1 < 16:
                c.px(x + 1, y, BKELP[3] if y % 3 else BKELP[1])
        for y in (3, 9):
            x = x0 + [0, 1, 1, 0, -1, -1][(y + ph) % 6]
            wgrid(c, ['34', '23'], {'4': BKELP[4], '3': BKELP[3], '2': BKELP[1]}, x - 1, y)
    return c


def seagrape_frames():
    """Seagrape under water: a sprig on a holdfast, more side-stems each stage, purple grape clusters when ripe."""
    frames = []
    for stage in range(4):
        c = Canvas()
        h = 4 + stage * 3
        line(c, [(8, 15), (8, 15 - h)], lambda k: FROND[2], wrap=False)
        c.px(7, 15, FROND[1])
        c.px(9, 15, FROND[1])
        for k in range(3, h, 3):
            y = 15 - k
            side = -1 if (k // 3) % 2 else 1
            line(c, [(8, y), (8 + side * 3, y - 2)], lambda q: FROND[3], wrap=False)
            if stage >= 2:
                x, yy = 8 + side * 3, y - 2
                n = 1 if stage == 2 else 3
                for i in range(n):
                    gx, gy = x + (i % 2) * side, yy + 1 + i // 2
                    if 0 <= gx < 16 and 0 <= gy < 16:
                        c.px(gx, gy, GRAPE[3] if i == 0 else GRAPE[2])
        if stage == 3:
            wgrid(c, ['.34.', '3423', '.32.'], {'4': GRAPE[4], '3': GRAPE[3], '2': GRAPE[2]}, 6, 15 - h - 1)
        frames.append(c)
    return frames


# ============================================================================================ machines
def _updraft_front(on):
    """Updraft Turbine front: white panel, a tall window with a helical vertical-axis rotor (graphite vanes twisting
    up), cyan updraft streaks when running, a status strip."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(4, 2, 11, 12, NV[1])
    c.hline(4, 11, 2, W[1])
    c.vline(4, 2, 12, W[1])
    c.hline(4, 11, 12, W[4])
    c.vline(11, 2, 12, W[4])
    for y in range(3, 12):
        phase = (y * 0.8) % (2 * math.pi)
        x = round(7.5 + 2.6 * math.sin(phase))
        c.px(x, y, G[4] if math.cos(phase) > 0 else G[2])
        x2 = round(7.5 - 2.6 * math.sin(phase))
        c.px(x2, y, G[3] if math.cos(phase) < 0 else G[1])
    c.vline(7, 3, 11, G[3])
    if on:
        for x, y in ((5, 10), (5, 7), (10, 9), (10, 5), (6, 4)):
            c.px(x, y, CYN[4])
    c.hline(3, 12, 14, G[1])
    for x in range(4, 12):
        c.px(x, 14, (CYN[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def updraft_turbine_side():
    """Side: white panel with tall vertical air louvres and a sky-blue stripe."""
    c = Canvas(fill=W[3])
    _panel(c)
    for x in (3, 6, 9, 12):
        c.vline(x, 2, 11, NV[1])
        c.vline(x + 1, 2, 11, W[4])
    c.hline(1, 14, 13, AERO[2])
    c.hline(1, 14, 14, AERO[1])
    return c


def updraft_turbine_top():
    """Top: a round intake grille with a four-bladed fan behind it."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, -1, 6.0, lambda x, y, d, s: G[1] if d > 5.0 else G[2])
    for ang in (20, 110, 200, 290):
        for r in range(1, 5):
            x = 7.5 + r * math.cos(math.radians(ang + r * 12))
            y = 7.5 + r * math.sin(math.radians(ang + r * 12))
            c.px(round(x), round(y), W[2])
    c.px(7, 7, G[4])
    for y in (3, 6, 9, 12):
        c.hline(3, 12, y, G[0])
    return c


def _wave_front(on):
    """Wave Generator front: white panel, a window onto a float arm riding three sea swells (blue water, white crests),
    the hydraulic ram, cyan when running."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 3, 13, 12, WATER[1])
    for x in range(2, 14):
        crest = 8 + round(1.5 * math.sin(x * 0.9))
        for y in range(crest, 13):
            c.px(x, y, WATER[2] if y > crest else WATER[4])
    c.rect(6, 5, 9, 7, W[4])                       # the float
    c.hline(6, 9, 7, W[1])
    c.vline(7, 3, 5, G[3])                          # the ram
    c.vline(8, 3, 5, CYN[3] if on else G[1])
    c.hline(2, 13, 2, W[1])
    c.hline(2, 13, 13, W[4])
    c.hline(3, 12, 14, G[1])
    for x in range(4, 12):
        c.px(x, 14, (CYN[3] if on else G[2]) if x % 2 == 0 else G[1])
    return c


def wave_generator_side():
    """Side: white panel, a float collar band in sea blue and a pressure gauge."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(1, 10, 14, 12, WATER[2])
    c.hline(1, 14, 10, WATER[3])
    circle(c, 7.5, 5.0, -1, 2.6, lambda x, y, d, s: W[4] if d < 1.6 else G[2])
    c.px(8, 4, SH_TEAL[2])
    return c


def wave_generator_top():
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
def seed_sprite(rmp):
    return spr([
        '................', '................', '................', '................',
        '......ab........', '.....abbc.......', '.....bbcd...ab..', '......cd...abbc.',
        '...ab......bbcd.', '..abbc......cd..', '..bbcd...ab.....', '...cd...abbc....',
        '........bbcd....', '.........cd.....', '................', '................',
    ], {'a': rmp[4], 'b': rmp[3], 'c': rmp[2], 'd': rmp[0]}, outline=True)


def gossamer_seeds():
    return seed_sprite(SILK)


def vitalis_seeds():
    return seed_sprite(VIT)


def sweetglow_seeds():
    return seed_sprite(ramp('3a2a06', '6a4a10', 'a07418', 'd0a43a', 'f0d070'))


def gossamer_silk():
    """A loose skein of white silk: looping strands with a lit sheen."""
    c = Canvas()
    for k in range(3):
        circle(c, 7.5 + k * 0.6, 7.5 - k * 0.4, 3.2 + k * 0.9, 4.0 + k * 0.9, lambda x, y, d, s: SILK[4] if s > 0 else SILK[2])
    line(c, [(3, 12), (6, 9)], lambda q: SILK[3], wrap=False)
    line(c, [(12, 3), (14, 1)], lambda q: SILK[3], wrap=False)
    c.outline(g1.OUT_LIT, g1.OUT_SHADOW)
    return c


def windglass_shard():
    return spr([
        '................', '..........4.....', '.........443....', '........4433....',
        '.......44332....', '......443322....', '.....4433221....', '....44g3221.....',
        '....4433221.....', '....433221......', '....33221.......', '.....221........',
        '......1.........', '................', '................', '................',
    ], {'4': WG[4], '3': WG[3], '2': WG[2], '1': WG[1], 'g': GOLD[4]}, outline=True)


def gossamer_glider():
    """A folded canopy: a white silk wing in a pale windglass frame with a handle."""
    return spr([
        '................', '................', '..44444444444...', '.4333333333332..',
        '.43333333333321.', '..f.........f...', '...f.......f....', '....f.....f.....',
        '.....f...f......', '......fhf.......', '.......h........', '.......h........',
        '......hhh.......', '................', '................', '................',
    ], {'4': SILK[4], '3': SILK[3], '2': SILK[2], '1': SILK[1], 'f': WG[2], 'h': G[2]}, outline=True)


def aerostat_log():
    """Data slate: a weather balloon above a floating landmass with a waterfall."""
    return _slate([
        '......WW..',
        '.....WWWW.',
        '......WW..',
        '.......l..',
        '.ggggggl..',
        '..ssssss..',
        '...ss.b...',
        '......b...',
        '......b...',
    ], pal={'W': SILK[4], 'l': SILK[1], 'g': ZT[3], 's': ZS_CREAM[2], 'b': WATER[3]})


def vitalis_root():
    return spr([
        '................', '.......ll.......', '......l..l......', '.......ll.......',
        '......abb.......', '.....abbbc......', '.....bbbcc......', '......bbcd......',
        '......bccd......', '.......cd.......', '.......cd.......', '......c.d.......',
        '.....c...d......', '................', '................', '................',
    ], {'a': VIT[4], 'b': VIT[3], 'c': VIT[2], 'd': VIT[1], 'l': LEAF[3]}, outline=True)


def sweetglow_berry():
    return spr([
        '................', '.........l......', '........l.......', '.....ab.l.......',
        '....abbcl.ab....', '....bbcd.abbc...', '.....cd..bbcd...', '.....ab...cd....',
        '....abbc..ab....', '....bbcd.abbc...', '.....cd..bbcd...', '..........cd....',
        '................', '................', '................', '................',
    ], {'a': SWEET[4], 'b': SWEET[3], 'c': SWEET[2], 'd': SWEET[0], 'l': LEAF[2]}, outline=True)


def biolume():
    return spr([
        '................', '................', '................', '......aab.......',
        '.....abbbc......', '....abbbbcc.....', '....bbbbbcc.....', '...abbbbccdd....',
        '...bbbbbccdd....', '...bbbbccdd.....', '....bbccdd......', '.....cddd.......',
        '................', '................', '................', '................',
    ], {'a': BIO[4], 'b': BIO[3], 'c': BIO[2], 'd': BIO[1]}, outline=True)


def potion(liquid):
    return spr([
        '................', '......gg........', '......hh........', '......gg........',
        '.....g..g.......', '....g....g......', '...g.4433.g.....', '...g433322g.....',
        '...g332221g.....', '...g322211g.....', '....g2211g......', '.....gggg.......',
        '................', '................', '................', '................',
    ], {'g': hexc('cfe6f0'), 'h': PALM[2], '4': liquid[4], '3': liquid[3], '2': liquid[2], '1': liquid[1]}, outline=True)


def vitalis_salve():
    return potion(VIT)


def reef_tonic():
    return potion(ramp('0a4a5a', '128a9a', '2ec8c8', '7af0e0', 'd0fff4'))


def biosurvey_sample():
    """Data slate: a leaf cell diagram (a green cell with a glowing nucleus) under an aurora band."""
    return _slate([
        'vvvccvvvcc',
        '..........',
        '...gggg...',
        '..g2222g..',
        '.g22nn22g.',
        '.g22nn22g.',
        '..g2222g..',
        '...gggg...',
        '..........',
    ], pal={'v': PRISM[4], 'c': GLOW[3], 'g': AT[4], '2': AT[2], 'n': GLOW[4]})


def reef_survey_core():
    """Data slate: a sea-floor profile - island, reef shelf, the cliff and the deep - in sea blue."""
    return _slate([
        '....yy....',
        '...ssss...',
        'wwwsssswww',
        'wwrrrrrrww',
        'wwwwwwwwrw',
        'wwwwwwwwrw',
        'bbbbbbbbbr',
        'bbbbbbbbbb',
        'tttttttttt',
    ], pal={'y': FROND[3], 's': PS[3], 'w': WATER[3], 'r': REEF[3], 'b': WATER[1], 't': TUFF[2]})


def seagrape_cutting():
    return spr([
        '................', '................', '.........gg.....', '........g34g....',
        '.......l.g3g....', '......l.........', '.....l..........', '....ll..........',
        '...l.l..........', '..l...l.........', '..l....l........', '.ll.............',
        '................', '................', '................', '................',
    ], {'l': FROND[3], 'g': GRAPE[2], '3': GRAPE[3], '4': GRAPE[4]}, outline=True)


def seagrape():
    return spr([
        '................', '.......l........', '.......l........', '......ab........',
        '.....abbab......', '....abbcbbc.....', '....bbcabbc.....', '.....cabbcab....',
        '.....abbcbbc....', '......bcabbc....', '.......abbc.....', '........bc......',
        '................', '................', '................', '................',
    ], {'a': GRAPE[4], 'b': GRAPE[3], 'c': GRAPE[1], 'l': FROND[2]}, outline=True)


# ============================================================================================ tables
CUBE = {   # block -> ('all', tex) | ('bt', (top, side, bottom))
    'zephyr_stone': ('all', 'zephyr_stone'), 'aerolith': ('all', 'aerolith'),
    'zephyr_turf': ('bt', ('zephyr_turf_top', 'zephyr_turf_side', 'zephyr_soil')), 'zephyr_soil': ('all', 'zephyr_soil'),
    'cloudwood_planks': ('all', 'cloudwood_planks'), 'windglass': ('all', 'windglass'), 'zephyr_cloud': ('all', 'zephyr_cloud'),
    'aurora_stone': ('all', 'aurora_stone'), 'aurora_turf': ('bt', ('aurora_turf_top', 'aurora_turf_side', 'aurora_soil')),
    'aurora_soil': ('all', 'aurora_soil'), 'glowwood_planks': ('all', 'glowwood_planks'), 'biolume_lamp': ('all', 'biolume_lamp'),
    'pelagia_tuff': ('all', 'pelagia_tuff'), 'pelagia_sand': ('all', 'pelagia_sand'), 'pelagia_soil': ('all', 'pelagia_soil'),
    'coralstone': ('all', 'coralstone'), 'coralstone_bricks': ('all', 'coralstone_bricks'), 'sunreef_coral': ('all', 'sunreef_coral'),
    'plume_leaves': ('all', 'plume_leaves'), 'glowwood_leaves': ('all', 'glowwood_leaves'),
    'duskbloom_leaves': ('all', 'duskbloom_leaves'), 'spiralpalm_fronds': ('all', 'spiralpalm_fronds'),
}
LOGS = {'cloudwood': ('cloudwood_top', 'cloudwood_side'), 'glowwood': ('glowwood_top', 'glowwood_side'),
        'spiralpalm': ('spiralpalm_top', 'spiralpalm_side')}
CROSS = ['zephyr_grass', 'skyblossom', 'gossamer_puff', 'cascade_fern', 'cliffbell', 'prism_grass', 'aurora_lily',
         'lumen_fern', 'mistreed', 'glowcap', 'sunfrond', 'tidebloom', 'brightkelp']
CROPS = ['gossamer', 'vitalis', 'sweetglow']
MACHINES = ['updraft_turbine', 'wave_generator']

BLOCK_TEX = [
    ('zephyr_stone', zephyr_stone), ('aerolith', aerolith), ('zephyr_turf_top', zephyr_turf_top),
    ('zephyr_turf_side', zephyr_turf_side), ('zephyr_soil', zephyr_soil), ('cloudwood_side', cloudwood_side),
    ('cloudwood_top', cloudwood_top), ('cloudwood_planks', cloudwood_planks), ('plume_leaves', plume_leaves),
    ('windglass', windglass), ('zephyr_cloud', zephyr_cloud), ('zephyr_grass', zephyr_grass), ('skyblossom', skyblossom),
    ('gossamer_puff', gossamer_puff), ('cascade_fern', cascade_fern), ('cliffbell', cliffbell),
    ('aurora_stone', aurora_stone), ('aurora_turf_top', aurora_turf_top), ('aurora_turf_side', aurora_turf_side),
    ('aurora_soil', aurora_soil), ('glowwood_side', glowwood_side), ('glowwood_top', glowwood_top),
    ('glowwood_planks', glowwood_planks), ('glowwood_leaves', glowwood_leaves), ('duskbloom_leaves', duskbloom_leaves),
    ('biolume_lamp', biolume_lamp), ('prism_grass', prism_grass), ('aurora_lily', aurora_lily), ('lumen_fern', lumen_fern),
    ('mistreed', mistreed), ('glowcap', glowcap),
    ('pelagia_tuff', pelagia_tuff), ('pelagia_sand', pelagia_sand), ('pelagia_soil', pelagia_soil),
    ('coralstone', coralstone), ('coralstone_bricks', coralstone_bricks), ('sunreef_coral', sunreef_coral),
    ('spiralpalm_side', spiralpalm_side), ('spiralpalm_top', spiralpalm_top), ('spiralpalm_fronds', spiralpalm_fronds),
    ('sunfrond', sunfrond), ('tidebloom', tidebloom), ('brightkelp', brightkelp),
    ('updraft_turbine_front', lambda: _updraft_front(False)), ('updraft_turbine_front_on', lambda: _updraft_front(True)),
    ('updraft_turbine_side', updraft_turbine_side), ('updraft_turbine_top', updraft_turbine_top),
    ('wave_generator_front', lambda: _wave_front(False)), ('wave_generator_front_on', lambda: _wave_front(True)),
    ('wave_generator_side', wave_generator_side), ('wave_generator_top', wave_generator_top),
] + [(f'{k}_crop_stage{s}', (lambda k=k, s=s: crop_frames(k)[s])) for k in CROPS for s in range(4)] \
  + [(f'seagrape_crop_stage{s}', (lambda s=s: seagrape_frames()[s])) for s in range(4)]
CUTOUT_TEX = set(CROSS) | {f'{k}_crop_stage{s}' for k in CROPS for s in range(4)} | {f'seagrape_crop_stage{s}' for s in range(4)} \
    | {'plume_leaves', 'glowwood_leaves', 'duskbloom_leaves', 'spiralpalm_fronds', 'windglass', 'zephyr_cloud'}

ITEM_TEX = [
    ('gossamer_seeds', gossamer_seeds), ('gossamer_silk', gossamer_silk), ('windglass_shard', windglass_shard),
    ('aerostat_log', aerostat_log), ('gossamer_glider', gossamer_glider), ('vitalis_seeds', vitalis_seeds),
    ('vitalis_root', vitalis_root), ('sweetglow_seeds', sweetglow_seeds), ('sweetglow_berry', sweetglow_berry),
    ('biolume', biolume), ('vitalis_salve', vitalis_salve), ('biosurvey_sample', biosurvey_sample),
    ('seagrape_cutting', seagrape_cutting), ('seagrape', seagrape), ('reef_tonic', reef_tonic),
    ('reef_survey_core', reef_survey_core),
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
        if b != 'zephyr_cloud':
            BLOCK_ITEMS[b] = ('block', b)
    for b, (end, side) in LOGS.items():
        model(b, {'end': tex(end), 'side': tex(side)}, 'minecraft:block/cube_column')
        model(f'{b}_horizontal', {'end': tex(end), 'side': tex(side)}, 'minecraft:block/cube_column_horizontal')
        STATES[b] = {'variants': {
            'axis=y': {'model': f'starhaven:block/{b}'},
            'axis=z': {'model': f'starhaven:block/{b}_horizontal', 'x': 90},
            'axis=x': {'model': f'starhaven:block/{b}_horizontal', 'x': 90, 'y': 90}}}
        BLOCK_ITEMS[b] = ('block', b)
    for p in CROSS:
        model(p, {'cross': tex(p)}, 'minecraft:block/cross')
        single(p)
        BLOCK_ITEMS[p] = ('flat', p)
    for k in CROPS:
        for s in range(4):
            model(f'{k}_crop_stage{s}', {'crop': tex(f'{k}_crop_stage{s}')}, 'minecraft:block/crop')
        STATES[f'{k}_crop'] = {'variants': {f'age={a_}': {'model': f'starhaven:block/{k}_crop_stage{[0, 0, 1, 1, 2, 2, 2, 3][a_]}'}
                                            for a_ in range(8)}}
    for s in range(4):
        model(f'seagrape_crop_stage{s}', {'cross': tex(f'seagrape_crop_stage{s}')}, 'minecraft:block/cross')
    STATES['seagrape_crop'] = {'variants': {f'age={a_}': {'model': f'starhaven:block/seagrape_crop_stage{a_}'} for a_ in range(4)}}
    for b in MACHINES:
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
WORLDS = [   # title, tagline, texture names, ramps, (plant, soil) pairs, rendered blocks
    ('Zephyria', 'layered sky world: banded zephyr stone, foamy aerolith, mint meadows, silver cloudwood, coral plumes, windglass, cloud',
     ['zephyr_stone', 'aerolith', 'zephyr_turf_top', 'zephyr_turf_side', 'zephyr_soil', 'cloudwood_side', 'cloudwood_top',
      'cloudwood_planks', 'plume_leaves', 'windglass', 'zephyr_cloud'],
     [ZS_CREAM, ZS_LILAC, ZS_PEACH, AERO, ZT, ZSOIL, CW, PLUME, WG, PINK, FERN, LAV, SILK],
     [('zephyr_grass', 'zephyr_turf'), ('skyblossom', 'zephyr_turf'), ('gossamer_puff', 'zephyr_turf'),
      ('cascade_fern', 'zephyr_turf'), ('cliffbell', None), ('gossamer_crop_stage3', 'zephyr_turf'), ('gossamer_crop_stage1', 'zephyr_turf')],
     ['zephyr_stone', 'aerolith', 'zephyr_turf', 'cloudwood_planks', 'windglass']),
    ('Aurora', 'glowing forests: dark slate with pale veins, deep green turf, blue-violet glowwood with cyan seams, teal and magenta canopies',
     ['aurora_stone', 'aurora_turf_top', 'aurora_turf_side', 'aurora_soil', 'glowwood_side', 'glowwood_top',
      'glowwood_planks', 'glowwood_leaves', 'duskbloom_leaves', 'biolume_lamp'],
     [AST, VEIN, AT, ASOIL, GW, GLOW, GLEAF, DUSK, BIO, LILY, CAPG, VIT, SWEET],
     [('prism_grass', 'aurora_turf'), ('aurora_lily', 'aurora_turf'), ('lumen_fern', 'aurora_turf'), ('mistreed', 'aurora_turf'),
      ('glowcap', 'aurora_stone'), ('vitalis_crop_stage3', 'aurora_turf'), ('sweetglow_crop_stage3', 'aurora_turf')],
     ['aurora_stone', 'aurora_turf', 'glowwood_planks', 'glowwood_leaves', 'biolume_lamp']),
    ('Pelagia', 'tropical ocean: green tuff with pumice, coral-white sand, porous coralstone and bricks, sunreef coral, spiral palms',
     ['pelagia_tuff', 'pelagia_sand', 'pelagia_soil', 'coralstone', 'coralstone_bricks', 'sunreef_coral', 'spiralpalm_side',
      'spiralpalm_top', 'spiralpalm_fronds'],
     [TUFF, PUM, PS, SHELL, CS, REEF, PALM, FROND, SUN, TIDE, BKELP, GRAPE],
     [('sunfrond', 'pelagia_sand'), ('tidebloom', 'coralstone'), ('brightkelp', 'pelagia_sand'),
      ('seagrape_crop_stage3', 'coralstone'), ('seagrape_crop_stage1', 'coralstone')],
     ['pelagia_tuff', 'pelagia_sand', 'coralstone', 'coralstone_bricks', 'sunreef_coral']),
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
    img = Image.new('RGBA', (size, size + 40), (0, 0, 0, 0))
    big = plant.resize((64, 64), Image.NEAREST)
    if soil_render is None:
        img.paste(Image.new('RGBA', (80, 10), (180, 200, 228, 255)), (8, 0))
        img.alpha_composite(big, (16, 10))
    else:
        s = soil_render.resize((size, size), Image.NEAREST)
        img.alpha_composite(s, (0, 40))
        img.alpha_composite(big, (16, 4))
    return img


def contact_sheet(images, items, renders):
    W_ = 1800
    sheet = Image.new('RGBA', (W_, 4000), (24, 26, 32, 255))
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 6E - the Elysian system (tools/art/generate_textures_stage6_elysian.py)', fill=(235, 238, 245), font=fb)
    y = 50
    for title, tagline, texs, ramps, plants, blocks in WORLDS:
        d.text((16, y), title, fill=(255, 220, 150), font=fb)
        d.text((150, y + 4), tagline, fill=(200, 205, 215), font=f)
        y += 30
        x = 16
        for r in ramps:
            for i, col in enumerate(r):
                d.rectangle([x + i * 10, y, x + i * 10 + 9, y + 9], fill=col)
            x += len(r) * 10 + 8
        y += 18
        x = 16
        for t in texs:
            bg = Image.new('RGBA', (128, 128), (60, 70, 86, 255))
            bg.alpha_composite(images[t].resize((128, 128), Image.NEAREST))
            sheet.alpha_composite(bg, (x, y))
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
            x += r.size[0] + 24
        sheet.alpha_composite(tiled(images[texs[0]]), (x + 10, y))
        d.text((x + 10, y + 130), texs[0] + ' tiled', fill=(190, 195, 205), font=f)
        y += 160
        x = 16
        for p, soil in plants:
            im = on_soil(images[p], renders.get(soil) if soil else None)
            sheet.alpha_composite(im, (x, y))
            d.text((x, y + im.size[1]), p.replace('_crop_stage', ' st.'), fill=(190, 195, 205), font=f)
            x += 120
        y += 170
    d.text((16, y), 'Updraft Turbine and Wave Generator (off / on), crop stages and items', fill=(255, 220, 150), font=fb)
    y += 34
    x = 16
    for name in ('updraft_turbine', 'updraft_turbine_on', 'wave_generator', 'wave_generator_on'):
        r = renders[name]
        sheet.alpha_composite(r, (x, y))
        x += r.size[0] + 16
    y += 120
    x = 16
    for k in CROPS + ['seagrape']:
        for s in range(4):
            sheet.alpha_composite(images[f'{k}_crop_stage{s}'].resize((80, 80), Image.NEAREST), (x, y))
            d.text((x, y + 82), f'{k} {s}', fill=(190, 195, 205), font=f)
            x += 100
            if x > W_ - 100:
                x = 16
                y += 110
    y += 120
    x = 16
    for n, im in items:
        sheet.alpha_composite(im.resize((112, 112), Image.NEAREST), (x, y))
        d.text((x, y + 114), n, fill=(190, 195, 205), font=f)
        x += 130
        if x > W_ - 130:
            x = 16
            y += 140
    y += 150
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
        alphas = {px[3] for px in im.getdata()}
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
    renders = {b: render_model(MODELS[b], images, scale=3) for b in list(CUBE) + MACHINES + [m + '_on' for m in MACHINES]
               if b in MODELS}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_elysian.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'{len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
