#!/usr/bin/env python3
"""Starhaven Stage 7E art (ancient exploration): the ancient building set, the mechanisms of the ruins, the ruins'
materials and the guardians' unique rewards - textures, block/item models, blockstates, the armour layer, the bolt
sprites and the review sheet docs/art/contact_sheet_stage7_ruins.png. (The guardians' and sentinels' models:
tools/art/generate_ancients.py. Text, loot, recipes: tools/data/generate_stage7_ruins.py.)

Run:  python3 tools/art/generate_textures_stage7_ruins.py

Art direction - a vanished people's architecture, clearly not ours and not vanilla's (light from the top-left; every
pixel from a hand-drawn row grid or a deliberate geometric rule; no noise, no recolours):
  stone    pale lilac-grey carved stone; large fitted bricks with a hairline joint and a soft bevel; square floor tiles
           with an alloy stud at every crossing; fluted pillar drums banded in alloy
  alloy    dark bronze-green metal with verdigris running down from its rivets: the metal of the ruins
  glyphs   six glyphs inlaid in cyan glyph-glass (ring, eye, chevrons, rising triangle, spiral, gate); the floor tiles of
           the sequence puzzles use four of them in four colours
  wards    seals are dark stone run through with cyan rings; mechanisms, cores and reliquaries are alloy with glyph eyes
"""
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from pixelkit import Canvas, hexc, blend  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures_stage2 import render_model, write_json  # noqa: E402
from generate_textures_stage5_worlds import _font  # noqa: E402

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)


def ramp(*hs):
    return [hexc(h) for h in hs]


S = ramp('3a3443', '5d5768', '857f91', 'aca7b8', 'd6d2df')       # ancient stone (lilac-grey)
SD = ramp('241f2c', '3a3443', '524b5e', '6b647a', '8a8498')      # dark stone (seals)
A = ramp('141a17', '25302a', '3b4a40', '5a6d5f', '8aa08c')       # ancient alloy (bronze-green)
V = ramp('1d4a3e', '2e6f5b', '4a9a7e', '78c7a6', 'b6ead2')       # verdigris
G = ramp('0b3440', '17626f', '27a5b6', '6fe2ee', 'd8fcff')       # cyan glyph-glass
AM = ramp('3e2208', '7a4512', 'c27a1e', 'f2b142', 'ffe6a6')      # amber
VI = ramp('2a1446', '4c2a80', '7f55c4', 'b796f0', 'ece0ff')      # violet
GR = ramp('163a10', '2c6a1c', '4fa43a', '8fdc6a', 'd8ffc2')      # green
RD = ramp('3a0c08', '74180e', 'b8321a', 'ef6b3c', 'ffc4a0')      # warning red-orange
SOOT = ramp('120f12', '201b20', '302a30', '453e45', '5c545c')    # soot
CH = ramp('0c100a', '18221a', '26382a', '3c5a3c', '5e8a52')      # chitin (carapace)

GLYPHS = [
    ['..####..', '.#....#.', '#......#', '#..##..#', '#..##..#', '#......#', '.#....#.', '..####..'],   # ring
    ['........', '...##...', '.##..##.', '#..##..#', '#..##..#', '.##..##.', '...##...', '........'],   # eye
    ['...##...', '..#..#..', '.#....#.', '#..##..#', '..#..#..', '.#....#.', '#......#', '........'],   # chevrons
    ['...##...', '...##...', '..#..#..', '..#..#..', '.#.##.#.', '.#....#.', '#......#', '########'],   # rising triangle
    ['########', '#......#', '#.####.#', '#.#..#.#', '#.#.##.#', '#.#....#', '#.######', '#.......'],   # spiral
    ['########', '.#....#.', '.#.##.#.', '.#....#.', '.#.##.#.', '.#....#.', '.#....#.', '##....##'],   # gate
]
TILE_GLYPH = [0, 3, 2, 5]
TILE_COLOUR = [G, AM, VI, GR]


# ------------------------------------------------------------------------------------------------ primitives
def bevel_box(c, x0, y0, x1, y1, r, fill=2):
    c.rect(x0, y0, x1, y1, r[fill])
    c.hline(x0, x1, y0, r[fill + 1])
    c.vline(x0, y0, y1, r[fill + 1])
    c.hline(x0, x1, y1, r[fill - 1])
    c.vline(x1, y0, y1, r[fill - 1])
    c.px(x0, y0, r[min(4, fill + 2)])


def glyph(c, idx, x0, y0, r, shadow=None):
    for j, row in enumerate(GLYPHS[idx]):
        for i, ch in enumerate(row):
            if ch == '#':
                if shadow is not None:
                    c.px(x0 + i + 1, y0 + j + 1, shadow)
    for j, row in enumerate(GLYPHS[idx]):
        for i, ch in enumerate(row):
            if ch == '#':
                c.px(x0 + i, y0 + j, r[3] if (i + j) % 5 else r[4])


def stone_base(c):
    c.rect(0, 0, 15, 15, S[2])
    c.hline(0, 15, 0, S[3])
    c.vline(0, 0, 15, S[3])
    c.hline(0, 15, 15, S[1])
    c.vline(15, 0, 15, S[1])


# ------------------------------------------------------------------------------------------------ the building set
def ancient_stone():
    c = Canvas()
    stone_base(c)
    # a carved band across the middle and chisel strokes in deliberate places
    c.hline(1, 14, 7, S[1])
    c.hline(1, 14, 8, S[3])
    for x, y in ((3, 3), (4, 4), (10, 2), (11, 3), (6, 11), (7, 12), (12, 11), (2, 12)):
        c.px(x, y, S[1])
        c.px(x + 1, y, S[3])
    return c


def bricks(cracked=False):
    c = Canvas(fill=S[1])
    for row, (y0, off) in enumerate(((0, 0), (8, 8))):
        for bx in range(-1, 2):
            x0 = bx * 16 + off
            for x in range(x0 + 1, x0 + 16):
                for y in range(y0 + 1, y0 + 8):
                    if 0 <= x < 16:
                        top, left = y == y0 + 1, x == x0 + 1
                        bot, right = y == y0 + 7, x == x0 + 15
                        col = S[3] if top or left else S[1] if bot or right else S[2]
                        if (x * 3 + y * 5 + row) % 23 == 0 and not (top or bot):
                            col = S[3]
                        c.px(x, y, col)
    c.hline(0, 15, 0, S[0])
    c.hline(0, 15, 8, S[0])
    c.vline(8, 9, 15, S[0])
    c.vline(0, 1, 7, S[0])
    if cracked:
        path = [(3, 1), (4, 2), (4, 3), (5, 4), (6, 5), (6, 6), (7, 7), (9, 9), (10, 10), (10, 11), (11, 12), (12, 13), (13, 14)]
        for x, y in path:
            c.px(x, y, S[0])
            c.px(x + 1, y, S[3] if y % 2 else S[1])
        for x, y in ((12, 2), (13, 3), (2, 10), (3, 11)):
            c.px(x, y, S[0])
        c.rect(13, 9, 14, 10, S[1])     # a chipped corner
        c.px(13, 9, S[0])
    return c


def tiles():
    c = Canvas(fill=S[1])
    for tx in (0, 8):
        for ty in (0, 8):
            bevel_box(c, tx + 1, ty + 1, tx + 7, ty + 7, S)
            c.px(tx + 4, ty + 4, S[3])
    for x, y in ((0, 0), (8, 0), (0, 8), (8, 8)):
        c.px(x, y, A[3])
        c.px(x + 15 if x == 0 else x, y, A[3])
    c.rect(7, 7, 8, 8, A[2])
    c.px(7, 7, A[4])
    return c


def glyph_stone(sym):
    c = Canvas()
    stone_base(c)
    bevel_box(c, 2, 2, 13, 13, S, fill=1)
    c.rect(3, 3, 12, 12, SD[3])
    glyph(c, sym, 4, 4, G, shadow=SD[1])
    return c


def pillar_side():
    c = Canvas()
    for x in range(16):
        k = x % 4
        c.vline(x, 0, 15, [S[3], S[2], S[2], S[1]][k])
    for y in (0, 1, 14, 15):
        c.hline(0, 15, y, A[2] if y in (1, 14) else A[1])
    for x in range(0, 16, 4):
        c.px(x, 1, A[4])
        c.px(x, 14, V[3])
    return c


def pillar_top():
    c = Canvas(fill=S[2])
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 7.2:
                c.px(x, y, A[1])
            elif d > 6.2:
                c.px(x, y, A[3] if x + y < 15 else A[2])
            elif abs(d - 3.5) < 0.5:
                c.px(x, y, S[1])
            elif d < 1.2:
                c.px(x, y, G[2])
    return c


def alloy_block():
    c = Canvas(fill=A[2])
    bevel_box(c, 0, 0, 15, 15, A)
    c.rect(3, 3, 12, 12, A[1])
    bevel_box(c, 4, 4, 11, 11, A)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, A[4])
        c.px(x, y + 1, V[2])
    # verdigris running down from the rivets
    for x, y0, y1 in ((1, 3, 6), (14, 3, 8), (2, 14, 15)):
        c.vline(x, y0, y1, V[2])
        c.px(x, y1, V[1])
    c.hline(6, 9, 7, A[1])
    c.hline(6, 9, 8, A[3])
    return c


def alloy_grate():
    c = Canvas(fill=CLEAR)
    for y in range(16):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 15)
            bar = (x % 5 == 0) or (y % 5 == 0)
            if edge:
                c.px(x, y, A[3] if x == 0 or y == 0 else A[1])
            elif bar:
                c.px(x, y, A[3] if (x % 5 == 0 and y % 5 != 0 and x < 8) else A[2])
    for x, y in ((5, 5), (10, 5), (5, 10), (10, 10)):
        c.px(x, y, V[3])
    return c


def lamp(on):
    c = Canvas(fill=A[2])
    bevel_box(c, 0, 0, 15, 15, A)
    gl = G if on else SD
    for y in range(2, 14):
        for x in range(2, 14):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            col = gl[2] if d > 4 else gl[3]
            if on and d < 2:
                col = gl[4]
            c.px(x, y, col)
    for x in (2, 13):
        c.vline(x, 2, 13, A[1])
    for y in (2, 13):
        c.hline(2, 13, y, A[1])
    glyph(c, 0, 4, 4, G if on else SD)
    if on:
        c.px(3, 3, G[4])
    return c


def conduit_side(on):
    c = ancient_stone()
    gl = G if on else SD
    c.rect(6, 0, 9, 15, A[1])
    c.vline(6, 0, 15, A[3])
    c.rect(7, 0, 8, 15, gl[2])
    for y in range(0, 16, 4):
        c.px(7, y, gl[4] if on else gl[3])
    return c


def conduit_top(on):
    c = ancient_stone()
    gl = G if on else SD
    c.rect(6, 6, 9, 9, A[1])
    c.rect(7, 7, 8, 8, gl[3] if on else gl[2])
    return c


def marker(n):
    c = ancient_stone()
    c.hline(1, 14, 7, S[2])
    c.hline(1, 14, 8, S[2])
    xs = {1: [7], 2: [4, 10], 3: [2, 7, 12]}[n]
    for x in xs:
        c.rect(x - 1, 6, x + 2, 9, S[1])
        c.rect(x, 7, x + 1, 8, S[0])
        c.px(x - 1, 6, S[0])
        c.px(x + 2, 9, S[3])
    return c


def coffer_front():
    c = Canvas(fill=S[2])
    bevel_box(c, 0, 4, 15, 15, S)
    c.rect(0, 0, 15, 4, A[2])
    c.hline(0, 15, 0, A[3])
    c.hline(0, 15, 4, A[1])
    c.rect(6, 3, 9, 7, A[1])
    c.rect(7, 4, 8, 6, G[2])
    c.px(7, 4, G[4])
    for x in (2, 13):
        c.vline(x, 5, 14, S[1])
    c.hline(3, 12, 11, S[1])
    return c


def coffer_side():
    c = Canvas(fill=S[2])
    bevel_box(c, 0, 4, 15, 15, S)
    c.rect(0, 0, 15, 4, A[2])
    c.hline(0, 15, 0, A[3])
    c.hline(0, 15, 4, A[1])
    c.hline(2, 13, 10, S[1])
    return c


def coffer_top():
    c = Canvas(fill=A[2])
    bevel_box(c, 0, 0, 15, 15, A)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if abs(d - 4.5) < 0.6:
                c.px(x, y, V[2] if x < y else A[3])
    return c


def seal():
    c = Canvas(fill=SD[2])
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if abs(d - 6.0) < 0.55 or abs(d - 3.0) < 0.5:
                c.px(x, y, G[3] if (x + y) % 3 else G[4])
            elif d < 1.0:
                c.px(x, y, G[4])
            elif (x + y) % 8 == 0 and d > 6.8:
                c.px(x, y, SD[3])
    c.hline(0, 15, 0, SD[3])
    c.vline(0, 0, 15, SD[3])
    c.hline(0, 15, 15, SD[0])
    c.vline(15, 0, 15, SD[0])
    return c


def dial(sym):
    c = alloy_block()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d <= 6.6:
                c.px(x, y, A[3] if d > 5.6 else SD[2])
    c.rect(7, 0, 8, 2, G[3])      # the notch
    glyph(c, sym, 4, 4, G, shadow=SD[0])
    return c


def socket(on):
    c = alloy_block()
    hexpx = [(x, y) for y in range(4, 12) for x in range(4, 12) if abs(x - 7.5) + abs(y - 7.5) * 0.6 <= 4.2]
    for x, y in hexpx:
        c.px(x, y, (G[3] if ((x - 7.5) ** 2 + (y - 7.5) ** 2) < 5 else G[2]) if on else SD[0])
    if on:
        c.px(6, 6, G[4])
    else:
        c.px(7, 7, SD[2])
    return c


def tile_top(i, lit):
    c = tiles()
    col = TILE_COLOUR[i]
    c.rect(3, 3, 12, 12, SD[2] if not lit else col[1])
    for x in (3, 12):
        c.vline(x, 3, 12, S[1])
    for y in (3, 12):
        c.hline(3, 12, y, S[1])
    gl = col if lit else [col[0], col[1], col[1], col[2], col[3]]
    glyph(c, TILE_GLYPH[i], 4, 4, gl)
    return c


def mechanism_side(on):
    c = alloy_block()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if abs(d - 5.2) < 0.6:
                c.px(x, y, (G[3] if (x + y) % 2 else G[4]) if on else SD[3])
            elif d < 2.5:
                c.px(x, y, G[2] if on else SD[1])
    for k in range(4):
        x, y = [(7, 1), (14, 7), (8, 14), (1, 8)][k]
        c.px(x, y, G[3] if on else A[1])
    return c


def mechanism_top():
    c = alloy_block()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 6 and (int((x - 7.5) * 2) == 0 or int((y - 7.5) * 2) == 0):
                c.px(x, y, A[3])
    return c


def core_side(state):
    col = [VI, RD, G][state]
    c = Canvas(fill=SD[2])
    bevel_box(c, 0, 0, 15, 15, SD)
    c.rect(1, 0, 14, 2, A[2])
    c.rect(1, 13, 14, 15, A[2])
    c.hline(1, 14, 0, A[3])
    # the eye
    for y in range(4, 12):
        for x in range(2, 14):
            if abs(y - 7.5) <= 3.5 * (1 - ((x - 7.5) / 6.2) ** 2):
                d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
                c.px(x, y, col[4] if d < 1.2 else col[3] if d < 2.4 else col[1 if state == 0 else 2])
    return c


def core_top():
    c = Canvas(fill=A[2])
    bevel_box(c, 0, 0, 15, 15, A)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if abs(d - 5) < 0.6:
                c.px(x, y, SD[1])
            elif d < 2:
                c.px(x, y, VI[2])
    return c


def reliquary_front(open_):
    c = alloy_block()
    c.rect(3, 2, 12, 13, A[1] if not open_ else AM[2])
    if open_:
        for y in range(3, 13):
            for x in range(4, 12):
                c.px(x, y, AM[3] if (x + y) % 4 else AM[4])
        c.vline(7, 2, 13, AM[1])
        c.vline(8, 2, 13, AM[1])
    else:
        c.vline(7, 2, 13, G[2])
        c.vline(8, 2, 13, A[0])
        glyph(c, 1, 4, 4, SD)
    c.hline(3, 12, 2, A[3])
    c.vline(3, 2, 13, A[3])
    return c


def reliquary_side():
    c = alloy_block()
    for y in (5, 10):
        c.hline(2, 13, y, G[1])
    return c


def reliquary_top():
    c = alloy_block()
    glyph(c, 0, 4, 4, G)
    return c


def vent_top(phase):
    c = Canvas(fill=S[2])
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 7.5:
                c.px(x, y, SOOT[3] if d > 6 else SOOT[2])
    for y in range(3, 13):
        for x in range(3, 13):
            if (x - 3) % 3 == 0:
                c.px(x, y, A[2])
            else:
                hot = phase == 2
                c.px(x, y, (RD[3] if (x + y) % 3 else AM[4]) if hot else SOOT[0])
    if phase == 1:
        for x, y in ((5, 5), (8, 4), (10, 9), (6, 10), (9, 7)):
            c.px(x, y, hexc('e8eef2'))
            c.px(x + 1, y, hexc('b8c2ca'))
    c.hline(0, 15, 0, S[3])
    c.vline(0, 0, 15, S[3])
    return c


def vent_side():
    c = bricks()
    c.rect(0, 0, 15, 2, SOOT[2])
    for x in range(0, 16, 3):
        c.vline(x, 3, 3 + (x * 7) % 4, SOOT[3])
    return c


def crumbling(stage):
    c = tiles()
    cracks = [[(2, 3), (3, 4), (4, 4), (5, 5), (12, 10), (11, 11), (10, 12)],
              [(2, 3), (3, 4), (4, 4), (5, 5), (6, 6), (7, 6), (8, 7), (9, 8), (12, 10), (11, 11), (10, 12), (3, 12), (4, 11), (12, 3)],
              [(2, 3), (3, 4), (4, 4), (5, 5), (6, 6), (7, 6), (8, 7), (9, 8), (10, 9), (12, 10), (11, 11), (10, 12), (3, 12), (4, 11),
               (5, 10), (12, 3), (11, 4), (13, 5), (2, 9), (6, 13)]][stage]
    for x, y in cracks:
        c.px(x, y, S[0])
        c.px(x, y + 1, S[3])
    if stage == 2:
        for x, y in ((7, 7), (8, 8), (4, 12), (12, 4)):
            c.rect(x, y, x + 1, y + 1, SD[0])
    return c


# ------------------------------------------------------------------------------------------------ items
def scrap():
    c = Canvas()
    rows = ['................', '.....##.........', '....#aa#.....#..', '...#abba#...#a#.', '..#abbbba#.#ab#.',
            '..#abvbbba#abb#.', '.#abbvvbbbbbb#..', '.#abbbvbbbbab#..', '..#abbbbbbab#...', '...#abbbbbb#....',
            '....#abbvbb#....', '.....#abvb#.....', '......#ab#......', '.......##.......', '................', '................']
    pal = {'#': A[0], 'a': A[3], 'b': A[2], 'v': V[3]}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                c.px(x, y, pal[ch])
    return c


def ingot():
    c = Canvas()
    rows = ['................', '................', '................', '.......#######..', '.....##aaaaaa#..', '....#aabbbbba#..',
            '...#aabbbgbbb#..', '..#aabbbgggbb#..', '.#aabbbbbgbb#...', '.#abbbbbbbbb#...', '.#bbbbbbbbb#....', '.#ccccccccc#....',
            '..#########.....', '................', '................', '................']
    pal = {'#': A[0], 'a': A[4], 'b': A[3], 'c': A[1], 'g': G[3]}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                c.px(x, y, pal[ch])
    return c


def power_cell():
    c = Canvas()
    for y in range(2, 14):
        for x in range(5, 11):
            cap = y < 4 or y > 11
            if cap:
                c.px(x, y, A[3] if x < 7 else A[2])
            else:
                c.px(x, y, G[4] if (x == 6 and 5 <= y <= 9) else G[3] if x < 8 else G[2])
    c.rect(7, 1, 8, 1, A[3])
    c.hline(5, 10, 4, A[1])
    c.hline(5, 10, 11, A[1])
    c.outline(A[0], hexc('0b0d0c'))
    return c


def hammer():
    c = Canvas()
    rows = ['....#########...', '...#AAAAAAAAa#..', '...#AaaaaaaaD#..', '...#AaggggaaD#..', '...#AaaaaaaaD#..', '...#aDDDDDDDD#..',
            '....###hH####...', '......#hH#......', '.....#hH#.......', '....#hH#........', '...#hH#.........', '..#hH#..........',
            '.#hH#...........', '#vH#............', '##..............', '................']
    pal = {'#': A[0], 'A': A[4], 'a': A[3], 'd': A[1], 'D': A[2], 'g': G[3], 'h': SD[2], 'H': SD[4], 'v': V[3]}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                c.px(x, y, pal[ch])
    c.px(6, 3, G[4])
    return c


def carapace_item():
    c = Canvas()
    rows = ['................', '..###......###..', '.#aab#....#baa#.', '.#abbb####bbba#.', '.#abbbbggbbbba#.', '..#bbbbggbbbb#..',
            '...#bbbbbbbb#...', '...#bcbggbcb#...', '...#bbbbbbbb#...', '...#bcbggbcb#...', '...#bbbbbbbb#...', '....#bbggbb#....',
            '....#bbbbbb#....', '.....######.....', '................', '................']
    pal = {'#': CH[0], 'a': CH[4], 'b': CH[2], 'c': CH[3], 'g': GR[3]}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in pal:
                c.px(x, y, pal[ch])
    return c


def bow(pull):
    """A bow drawn corner to corner: two alloy limbs bulging to the top-left with violet rings, the grip in the middle,
    the string from tip to tip, drawn back toward the bottom-right as it is pulled."""
    import math
    c = Canvas()
    pts = []
    for k in range(0, 91, 3):
        t = math.radians(k)
        pts.append((round(15 - 14 * math.cos(t)), round(15 - 14 * math.sin(t))))
    seen = set()
    for i, (x, y) in enumerate(pts):
        if (x, y) in seen or not (0 <= x < 16 and 0 <= y < 16):
            continue
        seen.add((x, y))
        mid = abs(i - len(pts) // 2) <= 1
        c.px(x, y, VI[3] if mid else (A[4] if i % 5 == 0 else A[3]))
        c.px(x + 1, y + 1, VI[1] if mid else A[1])
    tip_a, tip_b = (1, 14), (14, 1)
    d = [0, 1, 2, 3][pull]
    for k in range(14):
        x, y = tip_a[0] + k, tip_a[1] - k
        bend = int(round(d * (1 - abs(k - 6.5) / 6.5)))
        c.px(x + bend, y + bend, hexc('d8d2e6'))
    if pull:
        c.px(8 + d, 8 + d, A[3])
        c.px(9 + d, 9 + d, A[4])
    return c


def armor_layer():
    img = Image.new('RGBA', (64, 32), CLEAR)
    px = img.load()
    # the chest (texture box at u 16..40, v 16..32) and arms (40..56)
    for y in range(16, 32):
        for x in range(16, 56):
            local = (x - 16) % 8, (y - 16) % 6
            plate = (x // 4 + y // 3) % 2
            col = CH[2] if plate else CH[1]
            if local[1] == 0:
                col = CH[3]
            if (x * 3 + y) % 17 == 0:
                col = GR[3]
            px[x, y] = col
    for x in range(20, 36):
        px[x, 20] = GR[2]
    return img


def bolt(kind):
    c = Canvas()
    col = GR if kind == 'acid' else G
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if kind == 'shard':
                d = abs(x - 7.5) + abs(y - 7.5) * 0.55
            if d < 2.2:
                c.px(x, y, col[4])
            elif d < 4.2:
                c.px(x, y, col[3])
            elif d < 6.2:
                c.px(x, y, col[2] + (0,) if False else (col[2][0], col[2][1], col[2][2], 150))
    return c


# ------------------------------------------------------------------------------------------------ models and states
MODELS, STATES, ITEM_MODELS = {}, {}, {}


def tex(name):
    return f'starhaven:block/{name}'


def cube_all(name, t=None):
    MODELS[name] = {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(t or name)}}


def cube_bt(name, side, top, bottom=None):
    MODELS[name] = {'parent': 'minecraft:block/cube_bottom_top', 'textures': {'side': tex(side), 'top': tex(top), 'bottom': tex(bottom or top)}}


def orientable(name, front, side, top):
    MODELS[name] = {'parent': 'minecraft:block/orientable', 'textures': {'front': tex(front), 'side': tex(side), 'top': tex(top)}}


FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def facing_states(model_for):
    v = {}
    for f, y in FACINGS:
        for key, m in model_for(f):
            e = {'model': f'starhaven:block/{m}'}
            if y:
                e['y'] = y
            v[key] = e
    return v


def stairs_set(name, t):
    MODELS[name] = {'parent': 'minecraft:block/stairs', 'textures': {'bottom': tex(t), 'top': tex(t), 'side': tex(t)}}
    MODELS[name + '_inner'] = {'parent': 'minecraft:block/inner_stairs', 'textures': {'bottom': tex(t), 'top': tex(t), 'side': tex(t)}}
    MODELS[name + '_outer'] = {'parent': 'minecraft:block/outer_stairs', 'textures': {'bottom': tex(t), 'top': tex(t), 'side': tex(t)}}
    # the vanilla stairs rule: base turn per facing; bottom "left" shapes turn back 90, top "right" shapes turn on 90
    v = {}
    base_y = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
    for facing in ('east', 'west', 'south', 'north'):
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                m = name + ('' if shape == 'straight' else '_inner' if 'inner' in shape else '_outer')
                y = base_y[facing]
                if half == 'bottom' and shape.endswith('left'):
                    y -= 90
                if half == 'top' and shape.endswith('right'):
                    y += 90
                y %= 360
                e = {'model': f'starhaven:block/{m}'}
                if half == 'top':
                    e['x'] = 180
                if y:
                    e['y'] = y
                if 'x' in e or 'y' in e:
                    e['uvlock'] = True
                v[f'facing={facing},half={half},shape={shape}'] = e
    STATES[name] = {'variants': v}
    ITEM_MODELS[name] = {'parent': f'starhaven:block/{name}'}


def slab_set(name, t, full):
    MODELS[name] = {'parent': 'minecraft:block/slab', 'textures': {'bottom': tex(t), 'top': tex(t), 'side': tex(t)}}
    MODELS[name + '_top'] = {'parent': 'minecraft:block/slab_top', 'textures': {'bottom': tex(t), 'top': tex(t), 'side': tex(t)}}
    STATES[name] = {'variants': {'type=bottom': {'model': f'starhaven:block/{name}'}, 'type=top': {'model': f'starhaven:block/{name}_top'},
                                 'type=double': {'model': f'starhaven:block/{full}'}}}
    ITEM_MODELS[name] = {'parent': f'starhaven:block/{name}'}


def wall_set(name, t):
    MODELS[name + '_post'] = {'parent': 'minecraft:block/template_wall_post', 'textures': {'wall': tex(t)}}
    MODELS[name + '_side'] = {'parent': 'minecraft:block/template_wall_side', 'textures': {'wall': tex(t)}}
    MODELS[name + '_side_tall'] = {'parent': 'minecraft:block/template_wall_side_tall', 'textures': {'wall': tex(t)}}
    MODELS[name + '_inventory'] = {'parent': 'minecraft:block/wall_inventory', 'textures': {'wall': tex(t)}}
    mp = [{'when': {'up': 'true'}, 'apply': {'model': f'starhaven:block/{name}_post'}}]
    for d, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
        for h, m in (('low', '_side'), ('tall', '_side_tall')):
            a = {'model': f'starhaven:block/{name}{m}', 'uvlock': True}
            if y:
                a['y'] = y
            else:
                a.pop('uvlock')
            mp.append({'when': {d: h}, 'apply': a})
    STATES[name] = {'multipart': mp}
    ITEM_MODELS[name] = {'parent': f'starhaven:block/{name}_inventory'}


def build_models():
    for n in ('ancient_stone', 'ancient_bricks', 'cracked_ancient_bricks', 'ancient_tiles', 'ancient_alloy_block', 'ancient_seal'):
        cube_all(n)
        STATES[n] = {'variants': {'': {'model': f'starhaven:block/{n}'}}}
        ITEM_MODELS[n] = {'parent': f'starhaven:block/{n}'}
    cube_all('ancient_alloy_grate')
    MODELS['ancient_alloy_grate']['render_type'] = 'minecraft:cutout'
    STATES['ancient_alloy_grate'] = {'variants': {'waterlogged=false': {'model': 'starhaven:block/ancient_alloy_grate'},
                                                  'waterlogged=true': {'model': 'starhaven:block/ancient_alloy_grate'}}}
    ITEM_MODELS['ancient_alloy_grate'] = {'parent': 'starhaven:block/ancient_alloy_grate'}
    # glyph stones and markers
    for s in range(6):
        cube_bt(f'ancient_glyph_stone_{s}', f'ancient_glyph_stone_{s}', 'ancient_stone')
    STATES['ancient_glyph_stone'] = {'variants': {f'symbol={s}': {'model': f'starhaven:block/ancient_glyph_stone_{s}'} for s in range(6)}}
    ITEM_MODELS['ancient_glyph_stone'] = {'parent': 'starhaven:block/ancient_glyph_stone_0'}
    for n in (1, 2, 3):
        cube_bt(f'ancient_marker_{n}', f'ancient_marker_{n}', 'ancient_stone')
    STATES['ancient_marker'] = {'variants': {f'count={n}': {'model': f'starhaven:block/ancient_marker_{n}'} for n in (1, 2, 3)}}
    ITEM_MODELS['ancient_marker'] = {'parent': 'starhaven:block/ancient_marker_3'}
    # pillar
    MODELS['ancient_pillar'] = {'parent': 'minecraft:block/cube_column', 'textures': {'end': tex('ancient_pillar_top'), 'side': tex('ancient_pillar')}}
    MODELS['ancient_pillar_horizontal'] = {'parent': 'minecraft:block/cube_column_horizontal',
                                           'textures': {'end': tex('ancient_pillar_top'), 'side': tex('ancient_pillar')}}
    STATES['ancient_pillar'] = {'variants': {'axis=y': {'model': 'starhaven:block/ancient_pillar'},
                                             'axis=z': {'model': 'starhaven:block/ancient_pillar_horizontal', 'x': 90},
                                             'axis=x': {'model': 'starhaven:block/ancient_pillar_horizontal', 'x': 90, 'y': 90}}}
    ITEM_MODELS['ancient_pillar'] = {'parent': 'starhaven:block/ancient_pillar'}
    stairs_set('ancient_brick_stairs', 'ancient_bricks')
    stairs_set('ancient_stone_stairs', 'ancient_stone')
    slab_set('ancient_brick_slab', 'ancient_bricks', 'ancient_bricks')
    slab_set('ancient_stone_slab', 'ancient_stone', 'ancient_stone')
    wall_set('ancient_brick_wall', 'ancient_bricks')
    # lamp, conduit
    cube_all('ancient_lamp')
    cube_all('ancient_lamp_on')
    STATES['ancient_lamp'] = {'variants': {'lit=false': {'model': 'starhaven:block/ancient_lamp'}, 'lit=true': {'model': 'starhaven:block/ancient_lamp_on'}}}
    ITEM_MODELS['ancient_lamp'] = {'parent': 'starhaven:block/ancient_lamp_on'}
    cube_bt('ancient_conduit', 'ancient_conduit', 'ancient_conduit_top')
    cube_bt('ancient_conduit_on', 'ancient_conduit_on', 'ancient_conduit_top_on')
    STATES['ancient_conduit'] = {'variants': {'powered=false': {'model': 'starhaven:block/ancient_conduit'},
                                              'powered=true': {'model': 'starhaven:block/ancient_conduit_on'}}}
    ITEM_MODELS['ancient_conduit'] = {'parent': 'starhaven:block/ancient_conduit_on'}
    # coffer
    orientable('ancient_coffer', 'ancient_coffer_front', 'ancient_coffer_side', 'ancient_coffer_top')
    STATES['ancient_coffer'] = {'variants': facing_states(lambda f: [(f'facing={f}', 'ancient_coffer')])}
    ITEM_MODELS['ancient_coffer'] = {'parent': 'starhaven:block/ancient_coffer'}
    # mechanisms
    for s in range(6):
        orientable(f'glyph_dial_{s}', f'glyph_dial_{s}', 'ancient_alloy_block', 'ancient_alloy_block')
    STATES['glyph_dial'] = {'variants': facing_states(lambda f: [(f'facing={f},symbol={s}', f'glyph_dial_{s}') for s in range(6)])}
    orientable('power_socket', 'power_socket', 'ancient_alloy_block', 'ancient_alloy_block')
    orientable('power_socket_on', 'power_socket_on', 'ancient_alloy_block', 'ancient_alloy_block')
    STATES['power_socket'] = {'variants': facing_states(lambda f: [(f'charged=false,facing={f}', 'power_socket'),
                                                                   (f'charged=true,facing={f}', 'power_socket_on')])}
    v = {}
    for g in range(4):
        for lit in (False, True):
            name = f'sequence_tile_{g}' + ('_lit' if lit else '')
            cube_bt(name, 'ancient_tiles', name, 'ancient_stone')
            v[f'glyph={g},lit={"true" if lit else "false"}'] = {'model': f'starhaven:block/{name}'}
    STATES['sequence_tile'] = {'variants': v}
    cube_bt('ancient_mechanism', 'ancient_mechanism', 'ancient_mechanism_top')
    cube_bt('ancient_mechanism_on', 'ancient_mechanism_on', 'ancient_mechanism_top')
    STATES['ancient_mechanism'] = {'variants': {'solved=false': {'model': 'starhaven:block/ancient_mechanism'},
                                                'solved=true': {'model': 'starhaven:block/ancient_mechanism_on'}}}
    for s in range(3):
        cube_bt(f'guardian_core_{s}', f'guardian_core_{s}', 'guardian_core_top')
    STATES['guardian_core'] = {'variants': {f'state={s}': {'model': f'starhaven:block/guardian_core_{s}'} for s in range(3)}}
    orientable('ancient_reliquary', 'ancient_reliquary', 'ancient_reliquary_side', 'ancient_reliquary_top')
    orientable('ancient_reliquary_open', 'ancient_reliquary_open', 'ancient_reliquary_side', 'ancient_reliquary_top')
    STATES['ancient_reliquary'] = {'variants': facing_states(lambda f: [(f'facing={f},open=false', 'ancient_reliquary'),
                                                                        (f'facing={f},open=true', 'ancient_reliquary_open')])}
    for p in range(3):
        cube_bt(f'vent_trap_{p}', 'vent_trap_side', f'vent_trap_{p}', 'ancient_stone')
    STATES['vent_trap'] = {'variants': {f'phase={p}': {'model': f'starhaven:block/vent_trap_{p}'} for p in range(3)}}
    for s in range(3):
        cube_bt(f'crumbling_tiles_{s}', 'ancient_tiles', f'crumbling_tiles_{s}', 'ancient_stone')
    MODELS['crumbling_tiles_3'] = {'textures': {'particle': tex('crumbling_tiles_2')}, 'elements': []}
    STATES['crumbling_tiles'] = {'variants': {f'stage={s}': {'model': f'starhaven:block/crumbling_tiles_{s}'} for s in range(4)}}


BLOCK_TEX = [('ancient_stone', ancient_stone), ('ancient_bricks', bricks), ('cracked_ancient_bricks', lambda: bricks(True)),
             ('ancient_tiles', tiles), ('ancient_pillar', pillar_side), ('ancient_pillar_top', pillar_top),
             ('ancient_alloy_block', alloy_block), ('ancient_alloy_grate', alloy_grate), ('ancient_lamp', lambda: lamp(False)),
             ('ancient_lamp_on', lambda: lamp(True)), ('ancient_conduit', lambda: conduit_side(False)), ('ancient_conduit_on', lambda: conduit_side(True)),
             ('ancient_conduit_top', lambda: conduit_top(False)), ('ancient_conduit_top_on', lambda: conduit_top(True)),
             ('ancient_coffer_front', coffer_front), ('ancient_coffer_side', coffer_side), ('ancient_coffer_top', coffer_top),
             ('ancient_seal', seal), ('power_socket', lambda: socket(False)), ('power_socket_on', lambda: socket(True)),
             ('ancient_mechanism', lambda: mechanism_side(False)), ('ancient_mechanism_on', lambda: mechanism_side(True)),
             ('ancient_mechanism_top', mechanism_top), ('guardian_core_top', core_top), ('ancient_reliquary', lambda: reliquary_front(False)),
             ('ancient_reliquary_open', lambda: reliquary_front(True)), ('ancient_reliquary_side', reliquary_side),
             ('ancient_reliquary_top', reliquary_top), ('vent_trap_side', vent_side)]
BLOCK_TEX += [(f'ancient_glyph_stone_{s}', (lambda s=s: glyph_stone(s))) for s in range(6)]
BLOCK_TEX += [(f'ancient_marker_{n}', (lambda n=n: marker(n))) for n in (1, 2, 3)]
BLOCK_TEX += [(f'glyph_dial_{s}', (lambda s=s: dial(s))) for s in range(6)]
BLOCK_TEX += [(f'sequence_tile_{g}' + ('_lit' if lit else ''), (lambda g=g, lit=lit: tile_top(g, lit))) for g in range(4) for lit in (False, True)]
BLOCK_TEX += [(f'guardian_core_{s}', (lambda s=s: core_side(s))) for s in range(3)]
BLOCK_TEX += [(f'vent_trap_{p}', (lambda p=p: vent_top(p))) for p in range(3)]
BLOCK_TEX += [(f'crumbling_tiles_{s}', (lambda s=s: crumbling(s))) for s in range(3)]
ITEM_TEX = [('ancient_alloy_scrap', scrap), ('ancient_alloy_ingot', ingot), ('ancient_power_cell', power_cell),
            ('engine_hammer', hammer), ('hollowmaw_carapace', carapace_item), ('gyre_bow', lambda: bow(0)),
            ('gyre_bow_pulling_0', lambda: bow(1)), ('gyre_bow_pulling_1', lambda: bow(2)), ('gyre_bow_pulling_2', lambda: bow(3))]


def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image()
    img.save(path)
    return img


def contact_sheet(images, items, renders):
    sheet = Image.new('RGBA', (1500, 1100), g1.BG)
    d = ImageDraw.Draw(sheet)
    f, fb = _font(12), _font(20)
    d.text((16, 12), 'Starhaven Stage 7E - the ancient building set and mechanisms (tools/art/generate_textures_stage7_ruins.py)', fill=g1.INK, font=fb)
    x, y = 16, 50
    for name, r in renders.items():
        sheet.alpha_composite(r, (x, y))
        d.text((x, y + r.size[1] + 2), name, fill=g1.INK, font=f)
        x += r.size[0] + 12
        if x > 1300:
            x, y = 16, y + r.size[1] + 24
    y += 260
    x = 16
    for n, im in list(images.items()) + items:
        sheet.alpha_composite(im.resize((80, 80), Image.NEAREST), (x, y))
        d.text((x, y + 82), n[:15], fill=g1.INK, font=f)
        x += 96
        if x > 1400:
            x, y = 16, y + 104
    return sheet.crop((0, 0, 1500, y + 110))


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for kind in ('acid', 'shard'):
        save(bolt(kind), 'entity/ancient', f'bolt_{kind}')
    os.makedirs(os.path.join(TEX, 'models/armor'), exist_ok=True)
    armor_layer().save(os.path.join(TEX, 'models/armor/hollowmaw_carapace_layer_1.png'))
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for name, m in ITEM_MODELS.items():
        write_json(os.path.join(ASSETS, 'models/item', name + '.json'), m)
    for n in ('ancient_alloy_scrap', 'ancient_alloy_ingot', 'ancient_power_cell', 'hollowmaw_carapace'):
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'), {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    write_json(os.path.join(ASSETS, 'models/item', 'engine_hammer.json'), {'parent': 'minecraft:item/handheld', 'textures': {'layer0': 'starhaven:item/engine_hammer'}})
    bow_model = {'parent': 'minecraft:item/bow', 'textures': {'layer0': 'starhaven:item/gyre_bow'}, 'overrides': [
        {'predicate': {'pulling': 1}, 'model': 'starhaven:item/gyre_bow_pulling_0'},
        {'predicate': {'pulling': 1, 'pull': 0.65}, 'model': 'starhaven:item/gyre_bow_pulling_1'},
        {'predicate': {'pulling': 1, 'pull': 0.9}, 'model': 'starhaven:item/gyre_bow_pulling_2'}]}
    write_json(os.path.join(ASSETS, 'models/item', 'gyre_bow.json'), bow_model)
    for k in range(3):
        write_json(os.path.join(ASSETS, 'models/item', f'gyre_bow_pulling_{k}.json'),
                   {'parent': 'starhaven:item/gyre_bow', 'textures': {'layer0': f'starhaven:item/gyre_bow_pulling_{k}'}})
    images = dict(blocks)
    show = ['ancient_stone', 'ancient_bricks', 'cracked_ancient_bricks', 'ancient_tiles', 'ancient_glyph_stone_2', 'ancient_pillar',
            'ancient_alloy_block', 'ancient_alloy_grate', 'ancient_lamp_on', 'ancient_conduit_on', 'ancient_marker_3', 'ancient_coffer',
            'ancient_seal', 'glyph_dial_4', 'power_socket_on', 'sequence_tile_1_lit', 'ancient_mechanism_on', 'guardian_core_0',
            'ancient_reliquary_open', 'vent_trap_2', 'crumbling_tiles_1']
    renders = {}
    for b in show:
        m = MODELS[b]
        tx = {k: images[v.split('/')[-1]] for k, v in m['textures'].items()}
        try:
            renders[b] = render_model(m, {f'starhaven:block/{k}': v for k, v in images.items()}, scale=4)
        except Exception:
            renders[b] = list(tx.values())[0].resize((136, 136), Image.NEAREST)
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage7_ruins.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'{len(ITEM_MODELS) + 7} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
