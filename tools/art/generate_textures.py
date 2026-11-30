#!/usr/bin/env python3
"""Starhaven texture generator: every block, item, armour, environment texture and the mod icon, drawn in code.

Run:  python3 tools/art/generate_textures.py

Writes PNGs into src/main/resources/assets/starhaven/textures/{block,item,entity,environment,models/armor}/ plus
assets/starhaven/icon.png, and a review contact sheet docs/art/contact_sheet.png (each sprite at 8x with a 1x strip on
an inventory slot and on dark, 3x3 tiling previews for blocks and isometric block renders).

Art direction: clean science fiction in Minecraft's 16x16 pixel style. White habitat enamel with subtle seams, teal and
warm orange accents (plus a muted navy), graphite mechanics, cyan displays, light from the top-left. Everything is
placed by hand (``grid`` rows) or by a deliberate rule; nothing uses random noise and no sprite is a recolour of
another. The ship (Skylark) has its own generator: tools/art/generate_ship_textures.py.
"""
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, shade, CLEAR,  # noqa: E402
                      SH_WHITE, SH_GREY, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2, SH_GREEN, SH_RED,
                      SH_WARM, SH_TITAN, SH_REGO, SH_BASALT, SH_ROCK, SH_ILM, SH_ICE)

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
TEX = os.path.join(ASSETS, 'textures')
DOC_DIR = os.path.join(ROOT, 'docs/art')

# Item outline: cool dark on the lit top/left edge, near-black on the shadowed bottom/right edge.
OUT_LIT = hexc('283039')
OUT_SHADOW = hexc('0b0d11')

# --------------------------------------------------------------------------------------------- shared grid palette
# One character per colour so sprites can be drawn as readable rows. '.' leaves a pixel untouched.
P = {
    # white enamel
    'K': SH_WHITE[0], 'D': SH_WHITE[1], 'M': SH_WHITE[2], 'L': SH_WHITE[3], 'H': SH_WHITE[4],
    # graphite
    '0': SH_GRAPH[0], '1': SH_GRAPH[1], '2': SH_GRAPH[2], '3': SH_GRAPH[3], '4': SH_GRAPH[4],
    # teal
    't': SH_TEAL[1], 'T': SH_TEAL[2], 'u': SH_TEAL[3], 'U': SH_TEAL[4], '%': SH_TEAL[0],
    # orange
    'o': SH_ORANGE[1], 'O': SH_ORANGE[2], 'p': SH_ORANGE[3], 'P': SH_ORANGE[4], '&': SH_ORANGE[0],
    # navy
    'n': SH_NAVY[1], 'N': SH_NAVY[2], 'v': SH_NAVY[3], 'V': SH_NAVY[4], '_': SH_NAVY[0],
    # cyan display
    'z': SH_CYAN[0], 'a': SH_CYAN[1], 'b': SH_CYAN[2], 'c': SH_CYAN[3], 'e': SH_CYAN[4],
    # oxygen blue
    'q': SH_O2[1], 'Q': SH_O2[2], 'r': SH_O2[3], 'R': SH_O2[4], '~': SH_O2[0],
    # green / red lamps
    'g': SH_GREEN[1], 'G': SH_GREEN[2], 'h': SH_GREEN[3], 'x': SH_RED[1], 'X': SH_RED[2], 'y': SH_RED[3],
    # warm light
    'w': SH_WARM[2], 'W': SH_WARM[4], 'i': SH_WARM[3], 'k': SH_WARM[1],
    # faint habitat stripe (teal softened into the enamel), shared by every white wall face so stripes line up
    ',': blend(SH_TEAL[3], SH_WHITE[3], 0.45), ';': blend(SH_TEAL[2], SH_WHITE[3], 0.25),
    # titanium
    's': SH_TITAN[1], 'S': SH_TITAN[2], 'j': SH_TITAN[3], 'J': SH_TITAN[4], '=': SH_TITAN[0],
}


def canvas_from(rows, pal=None, w=16, h=16, outline=False, fill=CLEAR):
    pal = dict(P, **(pal or {}))
    assert len(rows) <= h, f'{len(rows)} rows'
    for r in rows:
        assert len(r) <= w, f'row too long: {r!r}'
    c = Canvas(w, h, fill)
    grid(c, rows, pal)
    if outline:
        c.outline(OUT_LIT, OUT_SHADOW)
    return c


def wpx(c, x, y, col):
    """Wrapping pixel write for tileable textures."""
    c.px(x % c.w, y % c.h, col)


# ============================================================================================ habitat blocks

def habitat_hull():
    """White wall panel: lit top/left edge, seam on bottom/right (tiles into a panel grid), a groove over a faint
    teal stripe and four flush rivets."""
    W = SH_WHITE
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4])
    c.vline(0, 0, 14, W[4])
    c.hline(0, 15, 15, W[2])
    c.vline(15, 0, 15, W[2])
    # groove above the stripe band
    c.hline(1, 14, 8, W[2])
    c.hline(1, 14, 9, W[4])
    # faint teal stripe: a pale teal line over a slightly stronger one (continuous across tiled walls)
    pale = blend(SH_TEAL[3], W[3], 0.45)
    c.hline(0, 15, 10, pale)
    c.hline(0, 15, 11, blend(SH_TEAL[2], W[3], 0.25))
    c.px(15, 10, blend(pale, W[2], 0.5))
    c.px(15, 11, blend(SH_TEAL[2], W[2], 0.4))
    # flush rivets: lit dot with a soft shadow below-right
    for x, y in ((2, 2), (12, 2), (2, 13), (12, 13)):
        c.px(x, y, W[4])
        c.px(x + 1, y, W[2])
        c.px(x, y + 1, W[2])
        c.px(x + 1, y + 1, W[1])
    return c


def habitat_glass():
    """Observation window: thin white frame, translucent pale-cyan pane, two soft highlight streaks."""
    W = SH_WHITE
    pane = (178, 226, 236, 80)
    glint = (236, 250, 255, 130)
    c = Canvas(fill=pane)
    c.hline(0, 15, 0, W[4])
    c.vline(0, 0, 15, W[4])
    c.hline(1, 15, 15, W[2])
    c.vline(15, 1, 15, W[2])
    c.px(15, 0, W[3])
    c.px(0, 15, W[3])
    # inner lip (shadowed glazing bead) along top/left inside the frame
    lip = (120, 170, 185, 100)
    c.hline(1, 14, 1, lip)
    c.vline(1, 2, 14, lip)
    # highlight streaks (diagonal, top-left to bottom-right light direction)
    for i in range(5):
        c.px(3 + i, 7 - i, glint)
    for i in range(2):
        c.px(4 + i, 9 - i, glint)
    for i in range(3):
        c.px(11 + i, 14 - i, (210, 240, 248, 130))
    return c


# ============================================================================================ machines

def fabricator_front():
    """White cabinet with a dark fabrication bay behind glass: gantry rail, cyan print head, beam and the part."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLzeccbzLTTuLOLD',
        'HLLLLLLLLLLLLLLD',
        'HMKKKKKKKKKKKKLD',
        'HMK3444444443KLD',
        'HMK1g13HH3111KLD',
        'HMKg112cc2111KLD',
        'HMK1111bb1111KLD',
        'HMK1111aa1111KLD',
        'HMK111MecM111KLD',
        'HMK11HLLLMD11KLD',
        'HMK4333333332KLD',
        'HMKKKKKKKKKKKKLD',
        'HLtTTuLLLLLLOpLD',
        'LDDDDDDDDDDDDDDD',
    ], {'g': hexc('3d5a66')})


# ============================================================================================ items

def oxygen_tank():
    """Slim white pressure cylinder: blue O2 band, graphite valve with an orange hand-wheel, dark foot ring."""
    return canvas_from([
        '................',
        '......3442pO....',
        '.......43..o....',
        '......HLLM......',
        '.....HHLLMD.....',
        '.....LHLLMD.....',
        '.....rRrrQq.....',
        '.....rRrrQq.....',
        '.....LHLLMD.....',
        '.....LHLLMD.....',
        '.....LHnnMD.....',
        '.....LHLLMD.....',
        '.....LHLLMD.....',
        '.....MLMMDD.....',
        '.....343321.....',
        '................',
    ], outline=True)


def spacesuit_helmet():
    """Round white helmet, dark navy visor with a cyan reflection, teal ear module, orange neck-ring trim."""
    return canvas_from([
        '................',
        '.....HHHLLL.....',
        '...HHLLLLLLMM...',
        '..HHLLLLLLLLMD..',
        '..HLL_nnnnn_MD..',
        '.HL_nNcennnn_MD.',
        '.HL_Nennnnnn_MD.',
        '.Tu_nnnnnnnN_Mt.',
        '.Tu_nnnnnnvN_Mt.',
        '.HL_nnnnnvvN_MD.',
        '..HL_nnnnNN_MD..',
        '..HLL______MDD..',
        '...3OOpOOOOo2...',
        '...3222222222...',
        '................',
        '................',
    ], outline=True)


# ============================================================================================ moon blocks

def _path(*pts):
    """Pixel path through integer points (horizontal/vertical/diagonal steps)."""
    out = []
    for (x0, y0), (x1, y1) in zip(pts, pts[1:]):
        steps = max(abs(x1 - x0), abs(y1 - y0))
        for k in range(steps + 1):
            out.append((x0 + round((x1 - x0) * k / max(1, steps)), y0 + round((y1 - y0) * k / max(1, steps))))
    return out


def _in_poly(x, y, poly):
    inside = False
    n = len(poly)
    for k in range(n):
        (x0, y0), (x1, y1) = poly[k], poly[(k + 1) % n]
        if (y0 > y) != (y1 > y) and x < x0 + (y - y0) * (x1 - x0) / (y1 - y0):
            inside = not inside
    return inside


def planes(ramp, base, polys, w=16, h=16):
    """Faceted stone: a base tone plus angular planes (polygons, wrapped for tiling). A raised plane (tone above the
    base) gets a lit top/left edge and casts a 1px shadow on its bottom/right; a recessed one (tone below) gets a deep
    shadowed top/left edge."""
    member = [[None] * w for _ in range(h)]
    for k, (tone, poly) in enumerate(polys):
        for y in range(h):
            for x in range(w):
                if any(_in_poly(x + 0.5 + ox, y + 0.5 + oy, poly) for ox in (-w, 0, w) for oy in (-h, 0, h)):
                    member[y][x] = k
    c = Canvas(w, h)
    for y in range(h):
        for x in range(w):
            k = member[y][x]
            up, left = member[(y - 1) % h][x], member[y][(x - 1) % w]
            tone = base if k is None else polys[k][0]
            if k is not None and tone > base and (up != k or left != k):
                tone = min(4, tone + 1)
            elif k is not None and tone < base and (up != k or left != k):
                tone = 0
            elif any(n is not None and n != k and polys[n][0] > base for n in (up, left)):
                tone = max(0, tone - 1)
            c.px(x, y, ramp[tone])
    return c


def crack(c, pts, ramp):
    """Dead-end hairline fracture: dark line with a lit lip just below it."""
    path = _path(*pts)
    for x, y in path:
        if (x, y + 1) not in path:
            wpx(c, x, y + 1, ramp[3])
    for x, y in path:
        wpx(c, x, y, ramp[0])


ROCK_PLANES = [
    (3, [(0.5, -0.5), (10, -0.5), (8, 4), (3, 6.5), (-0.5, 4.5)]),
    (3, [(9, 7), (17.5, 6), (17.5, 13), (12, 15), (7.5, 12)]),
    (1, [(1, 10), (4.5, 9.5), (5.5, 13), (2, 14.5)]),
]


def lunar_rock():
    """Solid grey lunar bedrock: angular raised and recessed planes, hairline fractures and a few pits."""
    R = SH_ROCK
    c = planes(R, 2, ROCK_PLANES)
    crack(c, [(11, 1), (12, 3), (12, 5)], R)
    crack(c, [(4, 1), (6, 3)], R)
    crack(c, [(14, 13), (15, 15)], R)
    for x, y in ((5, 2), (13, 9), (9, 14)):
        c.px(x, y, R[1])
        c.px(x + 1, y + 1, R[4])
    return c


def ilmenite_ore():
    """Lunar bedrock studded with black, blade-like metallic ilmenite crystals with bright glints."""
    c = lunar_rock()
    I = SH_ILM
    pal = {'0': I[0], '1': I[1], '2': I[2], '3': I[3], '4': I[4]}
    blade = ['.00...',      # long lath running down-right
             '0430..',
             '03320.',
             '.02210',
             '..0110',
             '...00.']
    bar = ['.00000.',       # flat plate seen edge-on
           '0433210',
           '.00000.']
    shard = ['..00',        # short lath running down-left
             '.040',
             '0320',
             '0210',
             '000.']
    grid(c, blade, pal, 1, 0)
    grid(c, bar, pal, 7, 8)
    grid(c, shard, pal, 11, 1)
    grid(c, ['00', '40'], pal, 3, 10)
    grid(c, ['.000', '0420', '.00.'], pal, 4, 12)
    return c


def lunar_regolith():
    """Pale fine lunar dust: a few short, soft ripple crests (lit edge over a soft shadow), two pebbles and one small
    craterlet. Tileable; no noise."""
    R = SH_REGO
    base = R[3]
    soft_lo = blend(R[2], R[3], 0.45)
    soft_hi = blend(R[3], R[4], 0.6)
    c = Canvas(fill=base)
    # crests: (x, y, offsets) -> lit pixel at y+off, soft shadow under it
    for x0, y0, offs in ((1, 2, [1, 0, 0, 0, 0, 1]), (9, 8, [1, 1, 0, 0, 0, 1, 1]), (11, 1, [0, 0, 1]),
                         (3, 12, [1, 0, 0, 1])):
        for k, off in enumerate(offs):
            wpx(c, x0 + k, y0 + off, soft_hi)
            wpx(c, x0 + k, y0 + off + 1, soft_lo)
    # pebbles: lit top-left, dark bottom-right, cast shadow to the lower right
    for x, y in ((13, 4), (8, 14)):
        wpx(c, x, y, R[4])
        wpx(c, x + 1, y, R[2])
        wpx(c, x, y + 1, R[2])
        wpx(c, x + 1, y + 1, R[1])
        wpx(c, x + 2, y + 1, soft_lo)
    wpx(c, 2, 8, R[4])
    wpx(c, 3, 8, R[2])
    # craterlet: lit outer rim top-left, shaded inner wall top-left, lit inner wall bottom-right
    grid(c, ['.hh.',
             'hdsl',
             'hsbl',
             '.ll.'], {'h': R[4], 'd': R[1], 's': R[2], 'b': soft_lo, 'l': soft_hi}, 5, 5)
    return c


# ============================================================================================ habitat (pass 2)

def habitat_floor():
    """Darker anti-slip deck plating: four 8x8 plates (lit top/left lip, dark seam), each with four raised diagonal
    treads in the classic alternating tread-plate rhythm."""
    G = SH_GREY
    c = Canvas(fill=G[2])
    for ox in (0, 8):
        for oy in (0, 8):
            c.hline(ox, ox + 7, oy, G[3])
            c.vline(ox, oy, oy + 7, G[3])
            c.hline(ox + 1, ox + 7, oy + 7, G[1])
            c.vline(ox + 7, oy + 1, oy + 7, G[1])
            for lx, ly, back in ((1, 1, True), (4, 1, False), (1, 4, False), (4, 4, True)):
                x, y = ox + lx, oy + ly
                if back:        # '\\' tread: lit upper end, shadow tucked under it
                    c.px(x, y, G[4]); c.px(x + 1, y + 1, G[3]); c.px(x, y + 1, G[1])
                else:           # '/' tread
                    c.px(x + 1, y, G[4]); c.px(x, y + 1, G[3]); c.px(x + 1, y + 1, G[1])
    return c


def habitat_light():
    """Ceiling light panel: white frame with four screws, a recessed warm-white diffuser that is brightest in the
    middle."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HHMLLLLLLLLLLHMD',
        'HMDMMMMMMMMMMMDD',
        'HLMwwwwwwwwwwHLD',
        'HLMwiiiiiiiiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiWWWWWWiwHLD',
        'HLMwiiiiiiiiwHLD',
        'HLMwwwwwwwwwwHLD',
        'HLHHHHHHHHHHHHLD',
        'HHMLLLLLLLLLLHMD',
        'LDDDDDDDDDDDDDDD',
    ])


def _panel(c):
    """Shared white wall-panel edge treatment (same as the hull, so habitat faces line up)."""
    W = SH_WHITE
    c.hline(0, 15, 0, W[4])
    c.vline(0, 0, 14, W[4])
    c.hline(0, 15, 15, W[2])
    c.vline(15, 0, 15, W[2])


def habitat_port():
    """Sealed connection port on a white wall panel: raised white collar, graphite gasket, domed white hatch with four
    teal alignment marks and a graphite hub."""
    W, G, T = SH_WHITE, SH_GRAPH, SH_TEAL
    c = Canvas(fill=W[3])
    _panel(c)
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            s = -dx - dy
            if 5.6 < d <= 6.9:
                c.px(x, y, W[4] if s > 2 else (W[1] if s < -2 else W[2]))          # raised collar
            elif 4.6 < d <= 5.6:
                c.px(x, y, G[3] if s > 3 else G[2])                               # gasket
            elif d <= 4.6:
                c.px(x, y, W[4] if s > 3.5 else (W[2] if s < -2.5 else W[3]))      # domed hatch
    for x, y in ((4, 4), (10, 4), (4, 10), (10, 10)):
        grid(c, ['uT', 'Tt'], P, x, y)
    grid(c, ['43', '21'], P, 7, 7)
    return c


def _hazard_edge(c, x, gy, mirror):
    """Diagonal orange/graphite stripe on a door edge; ``gy`` is the y over the whole two-block door."""
    k = (gy - x if mirror else gy + x) % 4
    return SH_ORANGE[2] if k < 2 else SH_GRAPH[1]


def _airlock(top):
    W, G = SH_WHITE, SH_GRAPH
    c = Canvas(fill=W[3])
    yo = 0 if top else 16
    for y in range(16):
        for x in (0, 1):
            c.px(x, y, _hazard_edge(c, x, y + yo, False))
        for x in (14, 15):
            c.px(x, y, _hazard_edge(c, x, y + yo, True))
        c.px(2, y, W[4])
        c.px(13, y, W[1])
    if top:
        grid(c, ['33333333333',
                 'H2222GG2222',
                 'HLLL1hg1LLL'], dict(P, G=SH_GREEN[2], h=SH_GREEN[4], g=SH_GREEN[3]), 2, 0)
        c.hline(3, 12, 3, W[3])
        # round window: white collar ring, navy glass with a cyan reflection
        for y in range(16):
            for x in range(16):
                dx, dy = x - 7.5, y - 8.5
                d = math.hypot(dx, dy)
                s = -dx - dy
                if 3.3 < d <= 4.4:
                    c.px(x, y, W[4] if s > 1.5 else (W[1] if s < -1.5 else W[2]))
                elif d <= 3.3:
                    c.px(x, y, SH_NAVY[2] if s > 2.5 else SH_NAVY[1])
        grid(c, ['ec', 'c.', '..'], P, 6, 6)
        c.px(9, 10, SH_NAVY[3])
        c.hline(3, 12, 14, W[2])
        c.hline(3, 12, 15, W[4])
    else:
        c.hline(3, 12, 0, W[3])
        grid(c, ['MMMMMMMMMM',
                 'HHHHHHHHHH'], P, 3, 2)
        grid(c, ['4', '3', '3', '2'], P, 11, 5)                   # lever handle
        c.px(12, 5, G[1]); c.px(12, 8, G[1])
        grid(c, [',,,,,,,,,,', ';;;;;;;;;;'], P, 3, 9)            # teal label stripe (habitat stripe height)
        c.hline(3, 12, 11, W[3])
        for x in range(3, 13):                                        # kick plate
            c.px(x, 12, G[3])
            c.px(x, 13, G[2] if x % 3 else G[3])
            c.px(x, 14, G[2])
        c.hline(0, 15, 15, G[1])
    return c


def airlock_door_top():
    return _airlock(True)


def airlock_door_bottom():
    return _airlock(False)


# ============================================================================================ machines (pass 2)

def fabricator_side():
    """Cabinet side: lit/seamed panel, a vent grille of dark slots and the shared faint teal stripe."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLMMMMMMMMMMLLD',
        'HLM1111111111HLD',
        'HLM3333333333HLD',
        'HLM1111111111HLD',
        'HLM3333333333HLD',
        'HLM1111111111HLD',
        'HLLHHHHHHHHHHLLD',
        'HMMMMMMMMMMMMMMM',
        ',,,,,,,,,,,,,,,,',
        ';;;;;;;;;;;;;;;;',
        'HLLLLLLLLLLLLLLD',
        'HLHMLLLLLLLLHMLD',
        'HLMDLLLLLLLLMDLD',
        'MMMMMMMMMMMMMMMM',
    ])


def fabricator_top():
    """Cabinet top: inspection window looking down onto the gantry and print head, four screws."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HHMLLLLLLLLLLHMD',
        'HMDLLLLLLLLLLMDD',
        'HLMMMMMMMMMMMMLD',
        'HLM__________HLD',
        'HLM_vnnnnnnnnHLD',
        'HLM_n3333333nHLD',
        'HLM_nn3cc3nnnHLD',
        'HLM_nn2bb2nnnHLD',
        'HLM_n3333333nHLD',
        'HLM_nnnnnnnnnHLD',
        'HLMHHHHHHHHHHHLD',
        'HLLLLLLLLLLLLLLD',
        'HHMLTTTuLLOpLHMD',
        'HMDLLLLLLLLLLMDD',
        'LDDDDDDDDDDDDDDD',
    ])


def _refinery_front(on):
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HL43332LLLLLLLLD',
        'HLLH2MDLLLDDDLLD',
        'HLLH1MDLLDnnLDLD',
        'HLLH1MD33DnHnDLD',
        'HLLH1MD22DLnnDLD',
        'HLLHPMDLLLDDDLLD',
        'HLLHOMDLLLLLLLLD',
        'HLLHOMDLL11111LD',
        'HLLHOMDLL13001LD',
        'HLLHOMD3310001LD',
        'HLLHoMD2212221LD',
        'HLLH2MDLL11111LD',
        'HL32221LLLLLLLLD',
        'HMMMMMMMMMMMMMMD',
        'LDDDDDDDDDDDDDDD',
    ]
    if on:
        rows[3] = 'HLLH1MDLLDoOWDLD'
        rows[4] = 'HLLH1MD33DOWODLD'
        rows[5] = 'HLLH1MD22DoOoDLD'
        rows[9] = 'HLLHOMDLL1oPo1LD'
        rows[10] = 'HLLHOMD331PWP1LD'
        rows[11] = 'HLLHoMD221OPO1LD'
        rows[8] = 'HLLHOMDLL1ooo1LD'
    return canvas_from(rows)


def fuel_refinery_front():
    """Vertical fuel tank with an orange sight-glass, pipes to a dial gauge and a burner window (dark when idle)."""
    return _refinery_front(False)


def fuel_refinery_front_on():
    """Running: the burner window and the gauge glow orange."""
    return _refinery_front(True)


def fuel_refinery_side():
    """Side: a vertical feed pipe with flanges and an orange hand-wheel valve, seam, hazard band at the foot."""
    c = canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLL4332LLD',
        'HLLLLLLLLL32LLLD',
        'HLLLLLLLLL32LLLD',
        'HLLLLLLLLL32LLLD',
        'HLLLLLLLpOOoLLLD',
        'HMMMMMMMO43oMMMD',
        'HHHHHHHHo32oHHHD',
        'HLLLLLLLLoo3LLLD',
        'HLLLLLLLLL32LLLD',
        'HLLLLLLLL4332LLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    for x in range(1, 15):
        for y in (12, 13):
            c.px(x, y, SH_ORANGE[2] if (x + y) % 4 < 2 else SH_GRAPH[1])
    c.hline(1, 14, 14, SH_WHITE[2])
    return c


def fuel_refinery_top():
    """Top: domed tank lid ringed by bolts with an orange filler cap, a pipe stub in the corner."""
    W, G, O = SH_WHITE, SH_GRAPH, SH_ORANGE
    c = Canvas(fill=W[3])
    _panel(c)
    for y in range(16):
        for x in range(16):
            dx, dy = x - 7.5, y - 7.5
            d = math.hypot(dx, dy)
            s = -dx - dy
            if 5.2 < d <= 6.3:
                c.px(x, y, W[4] if s > 2 else (W[1] if s < -2 else W[2]))
            elif d <= 5.2:
                c.px(x, y, W[4] if s > 4 else (W[2] if s < -3 else W[3]))
    for a in range(6):
        ang = a * math.pi / 3 + math.pi / 6
        bx, by = round(7.5 + 4.2 * math.cos(ang) - 0.5), round(7.5 + 4.2 * math.sin(ang) - 0.5)
        c.px(bx, by, G[3])
    grid(c, ['.pO.', 'pPOo', 'OOoo', '.oo.'], P, 6, 6)
    grid(c, ['43', '21'], P, 13, 1)
    return c


def _o2_front(on):
    W, G = SH_WHITE, SH_GRAPH
    c = canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLL111D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL1.1D',
        'HLLLLLLLLLLL111D',
        'HLLLLLLLLLLLLLLD',
        'HLtTTTTTTTuLL.LD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    cx, cy = 6.0, 6.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            s = -dx - dy
            if 4.4 < d <= 5.5:
                c.px(x, y, W[1] if s > 1.5 else (W[4] if s < -1.5 else W[2]))   # recessed bezel: shadow top-left
            elif d <= 4.4:
                c.px(x, y, G[0])
    if on:
        # spinning: soft blur rings and a lit hub
        for y in range(16):
            for x in range(16):
                d = math.hypot(x - cx, y - cy)
                if 2.0 < d <= 3.3:
                    c.px(x, y, G[3] if -(x - cx) - (y - cy) > -1 else G[2])
                elif d <= 1.0:
                    c.px(x, y, SH_TEAL[4])
                elif d <= 2.0:
                    c.px(x, y, G[2])
    else:
        # four swept blades (one hand-drawn blade rotated about the hub), teal hub
        blade = [(0, -1, 3), (0, -2, 4), (1, -2, 3), (0, -3, 4), (1, -3, 4), (2, -3, 3), (1, -4, 4)]
        for bx, by, t in blade:
            for k in range(4):
                rx, ry = bx, by
                for _ in range(k):
                    rx, ry = -ry, rx
                lit = (W[1] if t == 4 else G[4]) if k in (0, 3) else (G[4] if t == 4 else G[3])
                c.px(int(cx + rx), int(cy + 0.5 + ry), lit)
        c.px(6, 7, SH_TEAL[3])
    # O2 level gauge: low and dark when idle, full and glowing when running
    for y in range(3, 11):
        if on:
            c.px(13, y, SH_O2[4] if y == 3 else (SH_O2[3] if y < 7 else SH_O2[2]))
        else:
            c.px(13, y, SH_O2[1] if y >= 8 else G[2])
    c.px(13, 13, SH_O2[4] if on else SH_NAVY[2])
    return c


def oxygen_generator_front():
    """White unit with a swept-blade fan behind a grille and a vertical blue O2 gauge (idle: low, dark)."""
    return _o2_front(False)


def oxygen_generator_front_on():
    """Running: the fan is a blur of rings, the gauge is full and glowing, the lamp is lit."""
    return _o2_front(True)


def oxygen_generator_side():
    """Side: perforated intake panel (a regular grid of holes) and a blue-banded O2 line."""
    W = SH_WHITE
    c = Canvas(fill=W[3])
    _panel(c)
    c.hline(2, 13, 2, W[2])
    c.vline(2, 2, 9, W[2])
    c.hline(3, 13, 10, W[4])
    c.vline(13, 3, 10, W[4])
    for y in range(3, 10, 2):
        for x in range(3 + (y // 2) % 2, 13, 2):
            c.px(x, y, SH_GRAPH[1])
    grid(c, ['4333333333332',
             'rQQQQQQQQQQQq',
             '2111111111111'], P, 1, 12)
    return c


def oxygen_generator_top():
    """Top: round exhaust grille (concentric slots on four spokes) in a white plate with screws and a blue lamp."""
    W, G = SH_WHITE, SH_GRAPH
    c = canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HHMLLLLLLLLLLHMD',
        'HMDLLLLLLLLLLMDD',
    ] + ['HLLLLLLLLLLLLLLD'] * 10 + [
        'HHMLLLLLLLLLLHMD',
        'HMDLLLLLLLLLLMDD',
        'LDDDDDDDDDDDDDDD',
    ])
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            s = -dx - dy
            if 4.6 < d <= 5.6:
                c.px(x, y, W[1] if s > 2 else (W[4] if s < -2 else W[2]))
            elif d <= 4.6:
                ring = int(d + 0.5) % 2 == 0
                col = G[0] if ring else (G[4] if s > 0 else G[3])
                if abs(dx) < 0.6 or abs(dy) < 0.6:
                    col = W[2] if s > 0 else W[1]
                if d < 1.2:
                    col = G[4]
                c.px(x, y, col)
    c.px(13, 13, SH_O2[3])
    return c


def _battery_front(n):
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLvNLL111111LvND',
        'HLvNLL1....1LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL111111LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL111111LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL111111LvnD',
        'HLvNLL1....1LvnD',
        'HLvNLL1....1LvnD',
        'HLLLLL111111LLLD',
        'LDDDDDDDDDDDDDDD',
    ]
    c = canvas_from(rows)
    G = SH_GREEN
    for k in range(4):                      # segment k = 0 bottom .. 3 top
        y0 = 12 - 3 * k
        lit = k < n
        for x in range(7, 11):
            c.px(x, y0, (G[4] if x == 7 else G[3]) if lit else SH_GRAPH[2])
            c.px(x, y0 + 1, G[2] if lit else SH_GRAPH[1])
    c.vline(1, 2, 13, SH_WHITE[3])
    return c


def battery_side():
    """Side: navy label panel with an orange lightning bolt."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLMMMMMMMMMMLLD',
        'HLLMvvvvvvvvNHLD',
        'HLLMvNNNNpONnHLD',
        'HLLMvNNNpONNnHLD',
        'HLLMvNNpOONNnHLD',
        'HLLMvNpPOOONnHLD',
        'HLLMvNNNOoNNnHLD',
        'HLLMvNNOoNNNnHLD',
        'HLLMvNNoNNNNnHLD',
        'HLLMNnnnnnnnnHLD',
        'HLLHHHHHHHHHHHLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def battery_top():
    """Top: orange positive and graphite negative terminal posts, a centre vent cap."""
    return canvas_from([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLL&&&&LL0000LLD',
        'HL&pPPo&044320LD',
        'HL&POOo&033220LD',
        'HL&POOo&033220LD',
        'HL&oooo&022110LD',
        'HLL&&&&LL0000LLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLOLLLLLLLLLLD',
        'HLLOOOLLLL333LLD',
        'HLLLOLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def solar_panel_top():
    """Photovoltaic module: a 3x3 grid of dark-blue cells on a white backsheet in a white frame; each cell is lit on
    its top-left edge and a single diagonal sheen crosses three cells."""
    W = SH_WHITE
    cell, cell_d, cell_l, sheen = hexc('1d3a6c'), hexc('152c55'), hexc('2b5292'), hexc('5d8fd0')
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(1, 15, 15, W[1]); c.vline(15, 1, 15, W[1])
    for ox in (1, 6, 11):
        for oy in (1, 6, 11):
            c.rect(ox, oy, ox + 3, oy + 3, cell)
            c.hline(ox, ox + 3, oy, cell_l)
            c.vline(ox, oy, oy + 3, cell_l)
            c.hline(ox + 1, ox + 3, oy + 3, cell_d)
            c.vline(ox + 3, oy + 1, oy + 3, cell_d)
    for x, y in ((3, 2), (2, 3), (8, 7), (7, 8), (13, 12), (12, 13)):
        c.px(x, y, sheen)
    return c


def solar_panel_side():
    """Edge of the 6px-tall panel slab in rows 10..15 (white lip over a graphite frame with a teal status LED); the
    upper rows hold a plain graphite mount face in case a model samples the whole texture."""
    rows = ['2223222222223222'] * 10 + [
        'HHHHHHHHHHHHHHHH',
        'LLLLLLLLLLLLLLLM',
        '4444444444444443',
        '333333333333uT32',
        '2222222222222221',
        '1111111111111111']
    return canvas_from(rows)


def power_cable_block():
    """Cable skin for the small cable boxes: graphite insulation lit from above with a teal stripe through the
    middle rows (6..9) and faint segment ridges every four pixels."""
    G = SH_GRAPH
    c = Canvas()
    tones = [3, 3, 4, 3, 3, 2, 4, 'T', 't', 2, 2, 1, 2, 2, 1, 1]
    for y, t in enumerate(tones):
        for x in range(16):
            col = SH_TEAL[2] if t == 'T' else SH_TEAL[1] if t == 't' else G[t]
            if x % 4 == 3 and t not in ('T', 't'):
                col = G[max(1, t - 1)]
            c.px(x, y, col)
    return c


# ============================================================================================ moon (pass 2)

def lunar_regolith_side():
    """Regolith seen from the side: the same pale dust in soft compacted layers, two buried pebbles."""
    R = SH_REGO
    soft_lo = blend(R[2], R[3], 0.45)
    soft_hi = blend(R[3], R[4], 0.6)
    c = Canvas(fill=R[3])
    for y0, ph, lo in ((3, 0, soft_lo), (9, 5, soft_lo), (13, 10, blend(R[2], R[3], 0.7))):
        for x in range(16):
            yy = y0 + (1 if (x + ph) % 16 in (3, 4, 5, 6, 7, 8) else 0)
            wpx(c, x, yy - 1, soft_hi)
            wpx(c, x, yy, lo)
    for x, y in ((5, 6), (12, 11)):
        wpx(c, x, y, R[4]); wpx(c, x + 1, y, R[2])
        wpx(c, x, y + 1, R[2]); wpx(c, x + 1, y + 1, R[1])
    return c


def lunar_basalt():
    """Darker, bluish mare regolith: soft drifts of lighter dust, three vesicles (round pits) and one dark glass
    bead."""
    B = SH_BASALT
    c = Canvas(fill=B[2])
    drift = B[3]
    for x0, y0, row in ((1, 1, '.1111...'), (0, 2, '111111..'), (2, 3, '..11'),
                        (9, 9, '..1111'), (8, 10, '1111111'), (10, 11, '111.'),
                        (11, 4, '11'), (3, 12, '111')):
        for k, ch in enumerate(row):
            if ch == '1':
                wpx(c, x0 + k, y0, drift)
    for x, y in ((12, 1), (4, 7), (13, 13)):
        grid(c, ['01', '14'], {'0': B[0], '1': B[1], '4': B[4]}, x, y)
    c.px(8, 5, hexc('1a1c22'))
    c.px(9, 5, B[4])
    c.px(9, 6, B[1])
    return c


ICE_PLANES = [
    (1, [(-0.5, 9), (6, 7.5), (8, 12), (4, 16.5), (-0.5, 16.5)]),
    (3, [(9, -0.5), (16.5, -0.5), (16.5, 5), (12, 6)]),
]


def lunar_ice():
    """Water ice: clusters of pale blue-white hexagonal crystals with lit faces and frost rims, embedded in dark
    mare rock."""
    c = planes(SH_BASALT, 2, ICE_PLANES)
    I = SH_ICE
    pal = {'0': I[0], '1': I[1], '2': I[2], '3': I[3], '4': I[4]}
    big = ['...0...',
           '..040..',
           '.04320.',
           '.04320.0',
           '.043200400',
           '.04320043210',
           '0443200432100',
           '0332110332110',
           '.0000..00000.']
    grid(c, big, pal, 1, 1)
    small = ['.00.',
             '0430',
             '0420',
             '0320',
             '.00.']
    grid(c, small, pal, 11, 9)
    grid(c, ['.0.', '040', '030', '00.'], pal, 6, 11)
    grid(c, ['00', '40'], pal, 14, 2)
    return c


# ============================================================================================ items (pass 2)

def airlock_door_item():
    """Airlock door icon: white leaf with hazard edges, green status lamp, round window, teal stripe, kick plate."""
    return canvas_from([
        '................',
        '....33333333....',
        '....OHLhgLL1....',
        '....1HLLLLLO....',
        '....OHLDDLL1....',
        '....1HDecDLO....',
        '....OHDcnDL1....',
        '....1HLDDLLO....',
        '....OHLLLLL1....',
        '....1H,,,,,O....',
        '....OH;;;;41....',
        '....1HLLLLLO....',
        '....OHLLLLL1....',
        '....12323231....',
        '....11111111....',
        '................',
    ], outline=True)


def pda():
    """Handheld personal computer: white case, cyan screen with a header bar, a planet glyph and text lines."""
    return canvas_from([
        '................',
        '....HHHHHHHL....',
        '...HLLLLLLLLM...',
        '...H11111111M...',
        '...H1ecccca1M...',
        '...H1zzzzzz1M...',
        '...H1zUuzaa1M...',
        '...H1zTtzzz1M...',
        '...H1zzzaaz1M...',
        '...H1zaaazz1M...',
        '...H11111111M...',
        '...HLLLLLLLLM...',
        '...HLtTLLLOLM...',
        '...HLLLLLLLLM...',
        '....MMMMMMMD....',
        '................',
    ], outline=True)


def scanner():
    """Handheld scanner: graphite grip with a teal collar and orange trigger, slim white body with a small display,
    round emitter head with a glowing cyan lens."""
    return canvas_from([
        '................',
        '...........434..',
        '..........4ecb2.',
        '..........3cba1.',
        '.........H3baa1.',
        '........HLM211..',
        '.......HLMD.....',
        '......HcbD......',
        '.....HLMD.......',
        '....uTTt........',
        '...3432O........',
        '..3321.o........',
        '..321...........',
        '..21............',
        '................',
        '................',
    ], outline=True)


def habitat_builder():
    """Construction tool: boxy white body with the habitat stripe, holo display on top, graphite grip and an orange
    emitter head whose two prongs frame a warm emitter."""
    return canvas_from([
        '................',
        '................',
        '.....3ecb2......',
        '.....1111.pppo..',
        '..HHHHHHHMpOOoO.',
        '..HLLLLLLDpOo2..',
        '..HTTTTTuDpO2PW.',
        '..HLLLLLLDpOo2..',
        '..MMMMMMMDpOOoO.',
        '....3432..oooo..',
        '....3432........',
        '...3432.........',
        '...3432.........',
        '...2221.........',
        '................',
        '................',
    ], outline=True)


def spacesuit_chestplate():
    """Suit torso: white shell, teal shoulder caps, graphite neck ring, chest control box with a cyan display and an
    orange purge tab."""
    return canvas_from([
        '................',
        '.....H3223L.....',
        '..uTHLL22LLMTt..',
        '.uTTHLLLLLLMMTt.',
        '.TTtHL1cc1LMDtt.',
        '.HLM.L1ab1M.LMD.',
        '.HLM.LL11LM.LMD.',
        '.HLM.LLLLLM.LMD.',
        '.MMD.LLOpLM.MDD.',
        '.444.LLLLLM.432.',
        '.....,,,,,;.....',
        '.....HLLLLM.....',
        '.....MMMMMD.....',
        '................',
        '................',
        '................',
    ], outline=True)


def spacesuit_leggings():
    """Suit trousers: graphite belt with an orange buckle, white legs with teal knee pads."""
    return canvas_from([
        '................',
        '................',
        '....33332333....',
        '....2221O221....',
        '....HLLLLLLM....',
        '....HLLMHLLM....',
        '....HLM..HLM....',
        '....HLM..HLM....',
        '....uTt..uTt....',
        '....TTt..TTt....',
        '....HLM..HLM....',
        '....HLM..HLM....',
        '....HLM..HLM....',
        '....MMD..MMD....',
        '................',
        '................',
    ], outline=True)


def spacesuit_boots():
    """Suit boots: white uppers with teal ankle rings, orange toe caps and dark treaded soles."""
    return canvas_from([
        '................',
        '................',
        '................',
        '................',
        '...tTt....tTt...',
        '...HLM....HLM...',
        '...HLM....HLM...',
        '...HLM....HLM...',
        '..HHLMM..HHLMM..',
        '.pOHLLM.pOHLLM..',
        '.oOLLMD.oOLLMD..',
        '.232323.232323..',
        '.111111.111111..',
        '................',
        '................',
        '................',
    ], outline=True)


def high_capacity_oxygen_tank():
    """Twin titanium-grey cylinders with blue bands, strapped together under a shared valve manifold."""
    return canvas_from([
        '................',
        '.......pO.......',
        '....3443343.....',
        '.....32.32......',
        '...jJjs.jJjs....',
        '...SJjs.SJjs....',
        '...rRrq.rRrq....',
        '...rRrq.rRrq....',
        '...4443.4443....',
        '...SJjs.SJjs....',
        '...rRrq.rRrq....',
        '...SJjs.SJjs....',
        '...SJjs.SJjs....',
        '...sjss.sjss....',
        '...3332.3332....',
        '................',
    ], outline=True)


def circuit_board():
    """Teal solder-mask board with a graphite processor, light traces, an orange capacitor, a cyan status LED and
    contact fingers along the bottom edge."""
    return canvas_from([
        '................',
        '................',
        '.ttttttttttttt..',
        '.tuuuut%ttTTtt..',
        '.tTt0000tttTt%..',
        '.tTt0432tuuuut..',
        '.tTt0321ttttTt..',
        '.tTt0000tOottt..',
        '.tTtttTttpOtec..',
        '.tuuuuTuuuuttb..',
        '.ttt%ttt%tttt%..',
        '.tPtPtPtPtPtPt..',
        '.tptptptptptpt..',
        '................',
        '................',
        '................',
    ], {'%': SH_TEAL[0]}, outline=True)


def structural_panel():
    """A loose white habitat panel plate seen at an angle: sheared face with a lit edge, two rivets and the teal
    stripe, plus its edge thickness."""
    return canvas_from([
        '................',
        '................',
        '................',
        '.......HHHHHHHH.',
        '.......HLHMLLLLD',
        '......HLLLLLLLD.',
        '......HLLLLLLLD.',
        '.....H,,,,,,,;D.',
        '.....H;;;;;;;;D.',
        '....HLLLLLLLLD..',
        '....HLLLLLLLLD..',
        '...HLLLLLHMLD...',
        '...LMMMMMMMMD...',
        '...DDDDDDDDK....',
        '................',
        '................',
    ], outline=True)


def titanium_ingot():
    """Titanium bar: a long chamfered hexagonal-section bar lying diagonally, cool silver-blue with a stamped mark."""
    return canvas_from([
        '................',
        '................',
        '..........jJ....',
        '.........jJJj...',
        '........jJJjSs..',
        '.......jJJjSSs..',
        '......jJJjSs=s..',
        '.....jJJjSSss...',
        '....jJJjSs=s....',
        '...jJJjSSss.....',
        '..jJJjSs=s......',
        '..JJjSSss.......',
        '..jjSSss........',
        '...Sss..........',
        '................',
        '................',
    ], outline=True)


def raw_ilmenite():
    """Raw ilmenite: an angular black metallic chunk built from stacked plates, with blue-white glints on the lit
    edges."""
    I = SH_ILM
    return canvas_from([
        '................',
        '................',
        '.......44.......',
        '......4332......',
        '....443221......',
        '...43322211.....',
        '...32221114.....',
        '..432211143.....',
        '..3221114332....',
        '..22111433221...',
        '...1114332211...',
        '....1132211.....',
        '.....12111......',
        '......11........',
        '................',
        '................',
    ], {'1': I[1], '2': I[2], '3': I[3], '4': I[4]}, outline=True)


def lunar_ice_crystal():
    """Water-ice crystal cluster: a tall hexagonal prism with a pointed tip flanked by two smaller leaning prisms, all
    lit from the left."""
    I = SH_ICE
    return canvas_from([
        '................',
        '.......4........',
        '......443.......',
        '......4432......',
        '......4432......',
        '......4432......',
        '..4...4432......',
        '.443..4432..43..',
        '.4432.4432.4432.',
        '..4432443244322.',
        '..443244324432..',
        '...4324432432...',
        '...4324432432...',
        '....32443232....',
        '....11111111....',
    ], {'1': I[1], '2': I[2], '3': I[3], '4': I[4]}, outline=True)


def fuel_canister():
    """Orange fuel canister: carry handle, small graphite spout, a recessed label panel and a black stripe."""
    return canvas_from([
        '................',
        '....3333...42...',
        '....3..3..432...',
        '...pPPPPPPOo1...',
        '...PPOOOOOOoo...',
        '...POPPPPPoOo...',
        '...POPOOOoOOo...',
        '...POPOOOoOOo...',
        '...0000000000...',
        '...1111111110...',
        '...POOOOOOOOo...',
        '...POOOOOOOoo...',
        '...pOOOOOOooo...',
        '....oooooooo....',
        '................',
        '................',
    ], outline=True)


def rocket_engine():
    """Rocket engine: white injector dome, a side turbopump with an orange band and feed pipe, graphite combustion
    chamber and throat, and a wide flaring bell with a heat-tinted rim."""
    return canvas_from([
        '................',
        '.....HLLM...HM..',
        '....HLLLLM.HLMD.',
        '....3OOOo2.ppoo.',
        '.....3332..HLMD.',
        '.....32213332...',
        '......321.......',
        '.....4321.......',
        '....432211......',
        '....4322211.....',
        '...43222211.....',
        '...432222111....',
        '..43222222111...',
        '.oOOOOOOOOOooo..',
        '................',
        '................',
    ], outline=True)


def fuel_tank_part():
    """Ship fuel tank part: horizontal orange capsule with domed ends, white bands and graphite mounting straps."""
    return canvas_from([
        '................',
        '................',
        '................',
        '....PPPPPPPP....',
        '..pPPOOOOOOOOo..',
        '.pPO3HOOOOO3Ooo.',
        '.POO2LOOOOO2Ooo.',
        '.OOO2LOOOOO2Ooo.',
        '.OOO2MOOOOO2ooo.',
        '.oOo2MooOoo2ooo.',
        '..oo1Dooooo1oo..',
        '....oooooooo....',
        '.....2....2.....',
        '....3221.3221...',
        '................',
        '................',
    ], outline=True)


def cockpit_module():
    """Cockpit module: rounded white nose section with a large wrap-around cyan canopy and a teal cheat line."""
    return canvas_from([
        '................',
        '................',
        '................',
        '.......HHHHH....',
        '.....HLzaaabL...',
        '....HLzecbbbaL..',
        '...HLzcbbbbbbaD.',
        '..HLLzbbbbbbbaD.',
        '..HLLLMMMMMMMMD.',
        '..uTTTTTTTTTTtD.',
        '..HLLLLLLLLLLMD.',
        '...LLLLLLLLLMD..',
        '....DDDDDDDDD...',
        '................',
        '................',
        '................',
    ], outline=True)


def landing_gear():
    """Landing leg: white hinge housing, graphite strut with a chrome piston, hazard band and a round foot pad."""
    return canvas_from([
        '................',
        '.HHLM...........',
        '.HLLMD..........',
        '.LMMD3..........',
        '..1D433.........',
        '....3432........',
        '.....O32........',
        '......OO2.......',
        '.......3J2......',
        '........Jj2.....',
        '.........jJ2....',
        '..........J2....',
        '........44331...',
        '.......4322211..',
        '.......o222211..',
        '................',
    ], outline=True)


def skylark_kit():
    """Crated spacecraft kit: white crate seen from above-front, graphite edges, orange corner brackets and a teal
    stencil of the Skylark in profile (nose, canopy, tail fin, landing legs)."""
    return canvas_from([
        '................',
        '................',
        '....HHHHHHHHHH..',
        '...HLLLLLLLLLM..',
        '..O3333333333OD.',
        '..3LLLLLLLLLL3D.',
        '..3LLLLLLLLTL3D.',
        '..3LLLuuTTTTT3D.',
        '..3LLTTTTTTTT3D.',
        '..3LTTTTTTTTt3D.',
        '..3LLLTLLLTLL3D.',
        '..3LLLLLLLLLL3D.',
        '..O3333333333OD.',
        '...DDDDDDDDDDDD.',
        '................',
        '................',
    ], outline=True)


def emergency_beacon():
    """Compact recovery beacon: red light dome with a bright core on a white housing banded orange, whip antenna."""
    return canvas_from([
        '................',
        '..........H.....',
        '......yy..3.....',
        '.....yWXx.3.....',
        '.....XXXx.3.....',
        '....3434322.....',
        '....HLLLLMD.....',
        '....OpOOOoo.....',
        '....HLLLLMD.....',
        '....HL11LMD.....',
        '....HLcbLMD.....',
        '....OpOOOoo.....',
        '....HLLLLMD.....',
        '...34444433.....',
        '...22222221.....',
        '................',
    ], {'W': SH_RED[4]}, outline=True)


def power_cable_item():
    """Coiled power cable: two stacked graphite loops with the teal stripe, the free end hanging down to a white
    plug with two pins."""
    c = Canvas()
    G, T = SH_GRAPH, SH_TEAL
    for cy in (5.0, 8.0):
        for y in range(16):
            for x in range(16):
                e = math.hypot((x + 0.5 - 7.5) / 5.6, (y + 0.5 - cy) / 3.2)
                if 0.62 < e <= 1.0:
                    band = (e - 0.62) / 0.38
                    upper = y + 0.5 < cy
                    col = (G[4] if upper else G[3]) if band > 0.72 else (T[2] if band > 0.38 else G[2])
                    c.px(x, y, col)
    grid(c, ['33', '3T', 'T2', 'L.', 'HLM', 'LMD', '4.4'], P, 3, 9)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ armour layers

def _region(c, x0, y0, rows, pal=None):
    grid(c, rows, dict(P, **(pal or {})), x0, y0)


def spacesuit_layer_1():
    """Vanilla humanoid armour layer 1 (64x32): helmet (head), torso + arms (chestplate), boots (lower legs)."""
    W, G, T, O = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE
    c = Canvas(64, 32)
    # ---- head box 8x8x8 at (0,0): top (8,0), bottom (16,0), right (0,8), front (8,8), left (16,8), back (24,8)
    _region(c, 8, 0, ['HHHHHHHL', 'HLLTTLLD', 'HLLTTLLD', 'HLLTTLLD', 'HLLTTLLD', 'HLLTTLLD', 'HLLTTLLD',
                      'LMMttMMD'])
    _region(c, 16, 0, ['32222223', '21111112', '21000012', '21000012', '21000012', '21000012', '21111112',
                       '32222223'])
    side = ['HLLLLLLM', 'HLLLLLMD', 'HL_nnn_D', 'HLuTTtMD', 'HLTTTtMD', 'HLLttLMD', 'HLLLLMMD', '43333332']
    _region(c, 0, 8, side)
    _region(c, 16, 8, [r[::-1].replace('H', '#').replace('D', 'H').replace('#', 'D') for r in side])
    _region(c, 8, 8, ['HLLLLLLM',
                      'L______D',
                      '_nceNnn_',
                      '_cNnnnn_',
                      '_nnnnvN_',
                      'L__nn__D',
                      'HLMOOMLD',
                      '43322332'])
    _region(c, 24, 8, ['HLLLLLLM', 'HLLLLLMD', 'HL2222MD', 'HL2QQ2MD', 'HL2222MD', 'HLLLLLMD', 'HLLLLLMD',
                       '43333332'])
    # ---- body box 8x12x4 at (16,16): top (20,16), bottom (28,16), right (16,20), front (20,20), left (28,20),
    # back (32,20)
    _region(c, 20, 16, ['TTHLLMtt', 'THLLLLMt', 'HLLLLLLM', 'MMMMMMMD'])
    _region(c, 28, 16, ['MMMMMMMD', 'M222222D', 'M222222D', 'MMMMMMMD'])
    _region(c, 20, 20, ['TTH22Mtt',
                        'THLLLLMt',
                        'HL1cc1LM',
                        'HL1ab1LM',
                        'HL1111LM',
                        'HLLLOpLM',
                        'HLLLLLLM',
                        'HLLLLLLM',
                        ',,,,,,,;',
                        ';;;;;;;;',
                        'HLLLLLLM',
                        'MMMMMMMD'])
    for x0 in (16, 28):
        _region(c, x0, 20, ['THLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', ',,,;', ';;;;',
                            'HLLM', 'MMMD'])
    _region(c, 32, 20, ['HLLLLLLM',
                        'H433334M',
                        'H3rRQq3M',
                        'H3RrQq3M',
                        'H3rRQq3M',
                        'H3rRQq3M',
                        'H3rRQq3M',
                        'H433332M',
                        ',,,,,,,;',
                        ';;;;;;;;',
                        'HLLLLLLM',
                        'MMMMMMMD'])
    # ---- arm box 4x12x4 at (40,16): top (44,16), bottom (48,16), outer (40,20), front (44,20), inner (48,20),
    # back (52,20)
    _region(c, 44, 16, ['uTTt', 'TTTt', 'TTTt', 'tttt'])
    _region(c, 48, 16, ['3332', '3222', '3222', '2221'])
    arm = ['uTTt', 'TTTt', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'OppO', 'HLLM', 'HLLM', 'H33M', '3442', '3332']
    for x0 in (40, 44, 48, 52):
        _region(c, x0, 20, arm)
    _region(c, 40, 20, ['uTTt', 'TTTt', 'HLLM', 'HLtM', 'HLtM', 'HLLM'])       # mission patch on the outer arm
    # ---- boots on the leg box 4x12x4 at (0,16): lower rows only; sole on the bottom face (8,16)
    boot = ['tTTt', 'HLLM', 'HLLM', 'HLLM', 'OOpo', '3332']
    for x0 in (0, 4, 8, 12):
        _region(c, x0, 26, boot)
    _region(c, 4, 26, ['tTTt', 'HLLM', 'HLLM', 'HLLM', 'pOOo', '3332'])
    _region(c, 8, 16, ['3332', '2222', '1111', '2222'])
    return c


def spacesuit_layer_2():
    """Vanilla humanoid armour layer 2 (64x32): leggings (waist belt on the body box, full legs)."""
    c = Canvas(64, 32)
    # belt on the lower body rows (front (20,20), sides, back) and the bottom face (28,16)
    _region(c, 20, 28, ['HLLLLLLM', '33323333', '2221O122', '1111p111'])
    for x0 in (16, 28):
        _region(c, x0, 28, ['HLLM', '3333', '2222', '1111'])
    _region(c, 32, 28, ['HLLLLLLM', '33333333', '22122122', '11111111'])
    _region(c, 28, 16, ['MMMMMMMD', 'M111111D', 'M111111D', 'MMMMMMMD'])
    # legs: white with a teal knee pad on the front and a teal stripe down the outer side
    front = ['2222', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'uTTt', 'TTTt', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'MMMD']
    outer = ['2222', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'HTLM', 'MtMD']
    plain = ['2222', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'HLLM', 'MMMD']
    _region(c, 0, 20, outer)
    _region(c, 4, 20, front)
    _region(c, 8, 20, plain)
    _region(c, 12, 20, plain)
    _region(c, 4, 16, ['HLLM', 'HLLM', 'LLLM', 'MMMD'])
    _region(c, 8, 16, ['MMMD', 'MLLD', 'MLLD', 'DDDD'])
    return c


# ============================================================================================ environment + icon

def earth():
    """Earth seen from the Moon (64x64): blue oceans, original continents, cloud bands, polar cap, a soft night
    side to the lower right and a thin lit atmosphere rim. Quantised lighting, no noise."""
    S = 64
    c = Canvas(S, S)
    R = 29.5
    cx = cy = 31.5
    ocean = [hexc('0b1a3a'), hexc('143066'), hexc('1f4f9a'), hexc('2f6fc0'), hexc('4c8fd8')]
    land = [hexc('101d14'), hexc('22401f'), hexc('3a6a33'), hexc('5a8f45'), hexc('86b062')]
    desert = [hexc('2a2215'), hexc('5a4528'), hexc('8f6d3e'), hexc('b99558'), hexc('d9bd82')]
    cloud = [hexc('3a4558'), hexc('8693a8'), hexc('c4ccd8'), hexc('e6ebf2'), hexc('ffffff')]
    rim = hexc('9fd4ff')
    L = (-0.62, -0.45, 0.64)
    n = math.sqrt(sum(v * v for v in L))
    L = tuple(v / n for v in L)
    # continents and clouds are drawn in sphere-surface coordinates (u, v in -1..1 on the visible face)
    conts = [  # union of ellipses (u, v, ru, rv, kind)
        (-0.35, -0.30, 0.30, 0.22, 'land'), (-0.15, -0.05, 0.18, 0.30, 'land'), (-0.42, 0.05, 0.12, 0.12, 'land'),
        (-0.05, 0.28, 0.10, 0.16, 'land'), (-0.28, -0.22, 0.12, 0.08, 'desert'), (-0.12, 0.02, 0.07, 0.10, 'desert'),
        (0.45, 0.30, 0.22, 0.20, 'land'), (0.58, 0.12, 0.10, 0.12, 'land'), (0.40, 0.36, 0.10, 0.07, 'desert'),
        (0.20, -0.48, 0.06, 0.05, 'land'), (0.29, -0.43, 0.05, 0.04, 'land'),
    ]
    clouds = [(-0.55, 0.42, 0.30, 0.05), (0.05, -0.62, 0.35, 0.05), (0.15, 0.08, 0.22, 0.04), (-0.62, -0.10, 0.14, 0.04),
              (0.35, -0.18, 0.18, 0.04), (0.10, 0.60, 0.26, 0.05)]
    for y in range(S):
        for x in range(S):
            u, v = (x + 0.5 - cx) / R, (y + 0.5 - cy) / R
            rr = u * u + v * v
            if rr > 1:
                continue
            w = math.sqrt(1 - rr)
            lam = u * L[0] + v * L[1] + w * L[2]
            lvl = 4 if lam > 0.82 else 3 if lam > 0.5 else 2 if lam > 0.18 else 1 if lam > -0.08 else 0
            kind = 'ocean'
            for (a, b, ra, rb, k) in conts:
                if ((u - a) / ra) ** 2 + ((v - b) / rb) ** 2 <= 1:
                    kind = k if kind != 'desert' else kind
            if v < -0.86:
                kind = 'ice'
            for (a, b, ra, rb) in clouds:
                tilt = (u - a) * 0.35
                if ((u - a) / ra) ** 2 + ((v - b - tilt) / rb) ** 2 <= 1:
                    kind = 'cloud'
            ramp = {'ocean': ocean, 'land': land, 'desert': desert, 'cloud': cloud, 'ice': cloud}[kind]
            col = ramp[lvl]
            if lvl == 0 and kind in ('land', 'desert') and (x * 7 + y * 3) % 23 == 0:
                col = hexc('e8c56a')            # sparse city lights on the night side (regular, not random)
            edge = rr > (1 - 1.6 / R) ** 2
            if edge and lam > 0.1:
                col = rim
            elif edge and lam > -0.15:
                col = blend(col, rim, 0.4)
            c.px(x, y, col)
    return c


def moon_sun():
    """The Sun as seen from the Moon (32x32): white-yellow disc with a quantised soft glow (alpha rings)."""
    c = Canvas(32, 32)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x + 0.5 - 16, y + 0.5 - 16)
            if d <= 5.5:
                col = hexc('ffffff') if d <= 3.6 else hexc('fff6d8')
            elif d <= 7.0:
                col = hexc('ffe9a8')
            elif d <= 9.5:
                col = hexc('ffe08a', 150)
            elif d <= 12.0:
                col = hexc('ffd27a', 80)
            elif d <= 15.0:
                col = hexc('ffc870', 32)
            else:
                continue
            c.px(x, y, col)
    return c


def icon():
    """Mod icon (64x64 art, saved at 2x): a habitat dome and the Skylark on a lunar horizon under the Earth."""
    S = 64
    c = Canvas(S, S, hexc('05070d'))
    # starfield: a deliberate scatter (fixed list), a couple of brighter cross-stars
    for x, y in ((5, 6), (14, 3), (22, 11), (30, 4), (9, 19), (26, 22), (3, 28), (18, 26), (34, 15), (60, 30),
                 (57, 36), (41, 25), (12, 33), (36, 31), (48, 33)):
        c.px(x, y, hexc('8e9bb5'))
    for x, y in ((11, 9), (38, 8)):
        c.px(x, y, hexc('ffffff'))
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            c.px(x + dx, y + dy, hexc('6f7c96'))
    # Earth (downsampled from the 64px texture)
    e = earth().image().resize((22, 22), Image.NEAREST)
    for y in range(22):
        for x in range(22):
            p = e.getpixel((x, y))
            if p[3]:
                c.px(38 + x, 4 + y, p)
    # lunar horizon: a gentle curve, lit regolith with soft ripples and a crater rim
    R = SH_REGO
    for x in range(S):
        top = 40 + round(3 * math.sin((x + 6) / 17.0)) + (1 if 44 <= x <= 52 else 0)
        for y in range(top, S):
            depth = y - top
            col = R[4] if depth == 0 else R[3] if depth < 6 else R[2] if depth < 14 else R[1]
            c.px(x, y, col)
    for x, y in ((6, 50), (27, 56), (14, 60), (36, 49), (60, 58)):     # a few pebbles, hand-placed
        c.px(x, y, R[4])
        c.px(x + 1, y, R[1])
    grid(c, ['..1111111..',            # a shallow crater: shaded far wall, lit near rim
             '.122222221.',
             '12.......34',
             '.4444444444'], {'1': R[1], '2': R[2], '3': R[3], '4': R[4]}, 41, 52)
    W, T, O = SH_WHITE, SH_TEAL, SH_ORANGE
    # habitat dome with a lit window band and a corridor stub
    dcx, dbase = 18, 46
    for y in range(28, dbase + 1):
        for x in range(4, 33):
            d = math.hypot((x + 0.5 - dcx) / 13.5, (y + 0.5 - dbase) / 15.0)
            if d <= 1 and y <= dbase:
                s = -(x - dcx) * 0.8 - (y - dbase + 8)
                col = W[4] if s > 6 else W[3] if s > -4 else W[2]
                if d > 0.93:
                    col = W[1]
                c.px(x, y, col)
    for x in range(8, 29):
        y = 39
        if math.hypot((x + 0.5 - dcx) / 13.5, (y + 0.5 - dbase) / 15.0) < 0.95:
            c.px(x, y, T[2])
            c.px(x, y + 1, T[1])
    for x in range(10, 27):
        if x % 4 != 1:
            for y in (34, 35):
                c.px(x, y, SH_CYAN[3] if y == 34 else SH_CYAN[2])
    for x in range(4, 33):
        c.px(x, dbase, W[1])
        c.px(x, dbase + 1, SH_GRAPH[2])
    c.rect(32, 41, 37, 46, W[3])
    c.hline(32, 37, 41, W[4])
    c.hline(32, 37, 46, W[1])
    c.px(35, 43, SH_CYAN[3])
    c.px(36, 43, SH_CYAN[3])
    # the Skylark landed on the right
    ship = [
        '...................TT.',
        '.........HHHHHHHHHHTTM',
        '......HHHLLLLLLLLLLLLM.',
        '....HHzecbLLLLLLLLLLMD3',
        '..HHLzzbbLLLLLLLLLLLMDO',
        '.HLLLLLLLLLLLLLLLLLLMDp',
        'HLLTTTTTTTTTTTTTTTTLMD3',
        '.MMMMMMMMMMMMMMMMMMMDD.',
        '...22..........22......',
        '..2..2........2..2.....',
    ]
    grid(c, ship, dict(P, z=SH_CYAN[1]), 39, 28)
    # 1px frame
    for k in range(S):
        for (x, y) in ((k, 0), (k, S - 1), (0, k), (S - 1, k)):
            c.px(x, y, hexc('1a2230'))
    return c


# ============================================================================================ registry

BLOCKS = [
    ('habitat_hull', habitat_hull),
    ('habitat_floor', habitat_floor),
    ('habitat_glass', habitat_glass),
    ('habitat_light', habitat_light),
    ('habitat_port', habitat_port),
    ('airlock_door_top', airlock_door_top),
    ('airlock_door_bottom', airlock_door_bottom),
    ('fabricator_front', fabricator_front),
    ('fabricator_side', fabricator_side),
    ('fabricator_top', fabricator_top),
    ('fuel_refinery_front', fuel_refinery_front),
    ('fuel_refinery_front_on', fuel_refinery_front_on),
    ('fuel_refinery_side', fuel_refinery_side),
    ('fuel_refinery_top', fuel_refinery_top),
    ('oxygen_generator_front', oxygen_generator_front),
    ('oxygen_generator_front_on', oxygen_generator_front_on),
    ('oxygen_generator_side', oxygen_generator_side),
    ('oxygen_generator_top', oxygen_generator_top),
] + [(f'battery_front_{n}', (lambda n=n: _battery_front(n))) for n in range(5)] + [
    ('battery_side', battery_side),
    ('battery_top', battery_top),
    ('solar_panel_top', solar_panel_top),
    ('solar_panel_side', solar_panel_side),
    ('power_cable', power_cable_block),
    ('lunar_regolith', lunar_regolith),
    ('lunar_regolith_side', lunar_regolith_side),
    ('lunar_basalt', lunar_basalt),
    ('lunar_rock', lunar_rock),
    ('ilmenite_ore', ilmenite_ore),
    ('lunar_ice', lunar_ice),
]
ITEMS = [
    ('airlock_door', airlock_door_item),
    ('pda', pda),
    ('scanner', scanner),
    ('habitat_builder', habitat_builder),
    ('spacesuit_helmet', spacesuit_helmet),
    ('spacesuit_chestplate', spacesuit_chestplate),
    ('spacesuit_leggings', spacesuit_leggings),
    ('spacesuit_boots', spacesuit_boots),
    ('oxygen_tank', oxygen_tank),
    ('high_capacity_oxygen_tank', high_capacity_oxygen_tank),
    ('circuit_board', circuit_board),
    ('structural_panel', structural_panel),
    ('titanium_ingot', titanium_ingot),
    ('raw_ilmenite', raw_ilmenite),
    ('lunar_ice_crystal', lunar_ice_crystal),
    ('fuel_canister', fuel_canister),
    ('rocket_engine', rocket_engine),
    ('fuel_tank', fuel_tank_part),
    ('cockpit_module', cockpit_module),
    ('landing_gear', landing_gear),
    ('skylark_kit', skylark_kit),
    ('emergency_beacon', emergency_beacon),
    ('power_cable', power_cable_item),
]
# Isometric previews: (label, top, front, side, height in pixels)
ISO = [
    ('habitat hull', 'habitat_hull', 'habitat_hull', 'habitat_hull', 16),
    ('floor', 'habitat_floor', 'habitat_hull', 'habitat_hull', 16),
    ('glass', 'habitat_glass', 'habitat_glass', 'habitat_glass', 16),
    ('port', 'habitat_hull', 'habitat_port', 'habitat_hull', 16),
    ('light', 'habitat_light', 'habitat_hull', 'habitat_hull', 16),
    ('fabricator', 'fabricator_top', 'fabricator_front', 'fabricator_side', 16),
    ('refinery', 'fuel_refinery_top', 'fuel_refinery_front', 'fuel_refinery_side', 16),
    ('refinery on', 'fuel_refinery_top', 'fuel_refinery_front_on', 'fuel_refinery_side', 16),
    ('O2 generator', 'oxygen_generator_top', 'oxygen_generator_front', 'oxygen_generator_side', 16),
    ('O2 gen on', 'oxygen_generator_top', 'oxygen_generator_front_on', 'oxygen_generator_side', 16),
    ('battery 3/4', 'battery_top', 'battery_front_3', 'battery_side', 16),
    ('solar panel', 'solar_panel_top', 'solar_panel_side', 'solar_panel_side', 6),
    ('regolith', 'lunar_regolith', 'lunar_regolith_side', 'lunar_regolith_side', 16),
    ('basalt', 'lunar_basalt', 'lunar_basalt', 'lunar_basalt', 16),
    ('rock', 'lunar_rock', 'lunar_rock', 'lunar_rock', 16),
    ('ilmenite ore', 'ilmenite_ore', 'ilmenite_ore', 'ilmenite_ore', 16),
    ('lunar ice', 'lunar_ice', 'lunar_ice', 'lunar_ice', 16),
]


# ============================================================================================ contact sheet

BG = (30, 34, 40, 255)
INK = (200, 212, 222, 255)
INK_DIM = (140, 152, 164, 255)
SLOT = (139, 139, 139, 255)


def slot(img, size):
    """Inventory slot: grey square with the vanilla-style inset bevel, sprite centred."""
    s = Image.new('RGBA', (size + 2, size + 2), SLOT)
    d = ImageDraw.Draw(s)
    d.line([(0, 0), (size + 1, 0)], fill=(55, 55, 55, 255))
    d.line([(0, 0), (0, size + 1)], fill=(55, 55, 55, 255))
    d.line([(1, size + 1), (size + 1, size + 1)], fill=(255, 255, 255, 255))
    d.line([(size + 1, 1), (size + 1, size + 1)], fill=(255, 255, 255, 255))
    s.alpha_composite(img, (1 + (size - img.width) // 2, 1 + (size - img.height) // 2))
    return s


def checker(w, h, cell=8):
    im = Image.new('RGBA', (w, h), (52, 58, 66, 255))
    d = ImageDraw.Draw(im)
    for y in range(0, h, cell):
        for x in range(0, w, cell):
            if (x // cell + y // cell) % 2:
                d.rectangle([x, y, x + cell - 1, y + cell - 1], fill=(44, 49, 56, 255))
    return im


def iso_cube(top, front, side, s=5, height=16):
    """Isometric render (top, +z face on the left, +x face on the right) with Minecraft-ish face shading."""
    c30 = math.cos(math.radians(30))
    W = int(32 * s * c30) + 4
    H = int(16 * s + height * s) + 4
    im = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    ox, oy = W / 2, 2

    def P2(x, y, z):
        return (ox + (x - z) * s * c30, oy + (x + z) * s * 0.5 + (height - y) * s)

    def face(tex, fn, k, rows):
        for v in rows:
            for u in range(16):
                col = tex.getpixel((u, v))
                if col[3] == 0:
                    continue
                pts = [P2(*fn(a, b)) for a, b in ((u, v), (u + 1, v), (u + 1, v + 1), (u, v + 1))]
                rgb = tuple(int(ch * k) for ch in col[:3])
                if col[3] < 255:
                    # translucent: blend over a dark interior
                    t = col[3] / 255
                    rgb = tuple(int(30 * (1 - t) + ch * t) for ch in rgb)
                d.polygon(pts, fill=rgb + (255,))

    vr = range(16 - height, 16)
    face(front, lambda u, v: (u, 16 - v, 16), 0.80, vr)       # +z face: u along +x
    face(side, lambda u, v: (16, 16 - v, 16 - u), 0.62, vr)   # +x face: u from front edge to back
    face(top, lambda u, v: (u, height, v), 1.0, range(16))
    return im


def text(d, xy, s, fill=INK):
    d.text(xy, s, fill=fill, font=FONT)


FONT = ImageFont.load_default()


def contact_sheet(blocks, items, extras):
    cols = 5
    cell_w, cell_h = 250, 156
    items_all = [('block', n, im) for n, im in blocks] + [('item', n, im) for n, im in items]
    rows = (len(items_all) + cols - 1) // cols
    extra_h = max([im.height for _, im in extras] + [0]) + 40 if extras else 0
    iso_imgs = [(lbl, iso_cube(dict(blocks)[t], dict(blocks)[f], dict(blocks)[s], height=h)) for lbl, t, f, s, h in ISO
                if t in dict(blocks)]
    iso_rows = (len(iso_imgs) + 7) // 8
    iso_h = iso_rows * (max([im.height for _, im in iso_imgs] + [0]) + 30) + 30
    W = cols * cell_w + 20
    H = 40 + rows * cell_h + extra_h + iso_h + 20
    sheet = Image.new('RGBA', (W, H), BG)
    d = ImageDraw.Draw(sheet)
    text(d, (12, 12), 'Starhaven texture contact sheet - 8x nearest; right: 1x in a slot, 1x on dark, 2x; blocks also '
                      'tiled 3x3 at 2x', INK)
    for k, (kind, name, im) in enumerate(items_all):
        x = 10 + (k % cols) * cell_w
        y = 40 + (k // cols) * cell_h
        big = im.resize((128, 128), Image.NEAREST)
        sheet.alpha_composite(checker(128, 128), (x, y + 14))
        sheet.alpha_composite(big, (x, y + 14))
        text(d, (x, y), f'{kind}/{name}', INK if kind == 'item' else (170, 205, 220, 255))
        sx = x + 134
        sheet.alpha_composite(slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        sheet.alpha_composite(dark, (sx + 22, y + 14))
        sheet.alpha_composite(slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 46, y + 14))
        if kind == 'block':
            tile = Image.new('RGBA', (48, 48), (16, 18, 22, 255))
            for a in range(3):
                for b in range(3):
                    tile.alpha_composite(im, (a * 16, b * 16))
            sheet.alpha_composite(tile.resize((96, 96), Image.NEAREST), (sx, y + 50))
    y = 40 + rows * cell_h
    x = 10
    if extras:
        text(d, (x, y), 'Armour layers, environment and icon', INK)
        for name, im in extras:
            sheet.alpha_composite(checker(im.width, im.height), (x, y + 16))
            sheet.alpha_composite(im, (x, y + 16))
            text(d, (x, y + 18 + im.height), name, INK_DIM)
            x += im.width + 20
        y += extra_h
    text(d, (10, y), 'Isometric block renders (top / front / side)', INK)
    per_row = 8
    for k, (lbl, im) in enumerate(iso_imgs):
        x = 10 + (k % per_row) * (im.width + 16)
        cell = max(i.height for _, i in iso_imgs)
        yy = y + 16 + (k // per_row) * (cell + 30) + (cell - im.height)
        sheet.alpha_composite(im, (x, yy))
        text(d, (x, yy + 4 + im.height), lbl, INK_DIM)
    return sheet


# ============================================================================================ output

def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCKS]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEMS]
    for n, im in blocks:   # blocks must be fully covered; only glass may be translucent
        alphas = {p[3] for p in im.get_flattened_data()}
        if n != 'habitat_glass' and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    for n, im in items:    # every item colour count stays in the limited-palette range
        cols = {p for p in im.get_flattened_data() if p[3]}
        if len(cols) > 16:
            print(f'  note item/{n}: {len(cols)} colours')
    l1 = save(spacesuit_layer_1(), 'models/armor', 'spacesuit_layer_1')
    l2 = save(spacesuit_layer_2(), 'models/armor', 'spacesuit_layer_2')
    e = save(earth(), 'environment', 'earth')
    sun = save(moon_sun(), 'environment', 'moon_sun')
    ic = icon().image().resize((128, 128), Image.NEAREST)
    ic.save(os.path.join(ASSETS, 'icon.png'))
    extras = [('armor/spacesuit_layer_1 (4x)', l1.resize((256, 128), Image.NEAREST)),
              ('armor/spacesuit_layer_2 (4x)', l2.resize((256, 128), Image.NEAREST)),
              ('environment/earth (2x)', e.resize((128, 128), Image.NEAREST)),
              ('environment/moon_sun (4x)', sun.resize((128, 128), Image.NEAREST)),
              ('icon.png (1x)', ic)]
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(blocks, items, extras)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
