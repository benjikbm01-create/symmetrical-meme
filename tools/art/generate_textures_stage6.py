#!/usr/bin/env python3
"""Starhaven Stage 6 art, workstream O-sys: the Odyssey's functional blocks and the flagship components.
16x16 textures and a review contact sheet (docs/art/contact_sheet_stage6.png). The Odyssey's interior decor and
exterior model are O-art's (tools/art/generate_odyssey.py), not here.

Run:  python3 tools/art/generate_textures_stage6.py

Writes
  * src/main/resources/assets/starhaven/textures/block/<block>_{front,front_on,side,top}.png (machines),
    <block>_{front,side,top}.png (system consoles), nav_table_{top,side}, medical_station_{top,side}, berth_plaque
  * src/main/resources/assets/starhaven/textures/item/<component>.png
  * docs/art/contact_sheet_stage6.png (every face at 8x, a 3/4 block preview per block, items at 8x and in a slot)

Models and blockstates come from tools/data/generate_stage6_data.py. Same art direction and toolkit as the earlier
generators: light from the top-left, clean white enamel panels, one coloured accent per system (orange: reactor and
the yard's hazard marks, cyan: displays, O2 blue: air, yellow: power, red: medical), dark mechanics, lit displays.
Every pixel comes from a deliberate rule (a rectangle, a circle, a stripe period, a hand-placed row): no noise, no
recolours of existing textures.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, grid, SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2,  # noqa: E402
                      SH_GREEN, SH_RED, SH_TITAN, SH_GREY, SH_WARM, COPPER, VIOLET, GOLD, CLEAR)
import generate_textures as g1  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW  # noqa: E402

TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
W, G, T, O, N, CY, O2, GR, RD, TI = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2, SH_GREEN, SH_RED, SH_TITAN
YEL = [hexc('3a2c05'), hexc('8a6a0c'), hexc('d8a81c'), hexc('f5d24a'), hexc('fff1a8')]   # power yellow
SCREEN = hexc('07131d')


# ============================================================================================ helpers

def casing(R, fill=2):
    """A full face in one paint with the machine edge: lit top/left, shadowed bottom/right."""
    c = Canvas(fill=R[fill])
    c.hline(0, 15, 0, R[min(4, fill + 2)])
    c.vline(0, 0, 15, R[min(4, fill + 2)])
    c.hline(1, 15, 15, R[0])
    c.vline(15, 1, 15, R[0])
    return c


def white():
    """Clean white enamel with the house panel edge."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4])
    c.vline(0, 0, 14, W[4])
    c.hline(0, 15, 15, W[1])
    c.vline(15, 0, 15, W[1])
    return c


def inset(c, x0, y0, x1, y1, fill, lit=None, dark=None):
    """A recessed rectangle: dark top/left lip, lit bottom/right lip (light from the top-left)."""
    c.rect(x0, y0, x1, y1, fill)
    if dark is not None:
        c.hline(x0, x1, y0, dark)
        c.vline(x0, y0, y1, dark)
    if lit is not None:
        c.hline(x0 + 1, x1, y1, lit)
        c.vline(x1, y0 + 1, y1, lit)


def bolt(c, x, y, R=G):
    c.px(x, y, R[4])
    c.px(x + 1, y + 1, R[1])


def disc(c, cx, cy, r, fn):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r:
                col = fn(x, y, d, -(x - cx) - (y - cy))
                if col is not None:
                    c.px(x, y, col)


def hazard(c, x0, y0, x1, y1, a=O[2], b=G[1], period=4):
    """Diagonal hazard stripes (period 4, two on two off)."""
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.px(x, y, a if ((x + y) % period) < period // 2 else b)


def lamp(c, x, y, R, on):
    c.px(x, y, R[3] if on else G[2])
    c.px(x + 1, y, R[2] if on else G[1])


# ============================================================================================ Flagship Yard

def yard_front(on):
    """White console: a dark schematic screen with the flagship's long silhouette, six stage lamps, a hazard band."""
    c = white()
    inset(c, 2, 2, 13, 8, SCREEN, lit=W[4], dark=W[1])
    ink = CY[3] if on else CY[1]
    dim = CY[2] if on else CY[0]
    # hull silhouette: a long body, bridge tower at the bow (right), engine block at the stern (left)
    c.hline(4, 11, 5, ink)
    c.hline(4, 11, 6, dim)
    c.rect(9, 4, 10, 4, ink)
    c.vline(3, 4, 7, dim)
    c.px(12, 5, ink)
    if on:
        c.px(3, 5, O[3])     # engines glowing
        c.px(3, 6, O[2])
    # scaffold grid (the yard)
    for x in (4, 7, 10):
        c.px(x, 3, dim)
        c.px(x, 7, dim)
    # six stage lamps
    for i in range(6):
        lamp(c, 2 + i * 2, 10, GR, on and i < 4)
    c.hline(2, 13, 11, W[2])
    hazard(c, 1, 13, 14, 14)
    c.hline(1, 14, 12, W[1])
    return c


def yard_side():
    """White panel with a lattice truss motif and an orange hazard band."""
    c = white()
    for x in range(2, 14):
        c.px(x, 3, TI[2])
        c.px(x, 8, TI[2])
    for i in range(0, 12, 5):
        for k in range(5):
            c.px(2 + i + k, 3 + k, TI[1])
            if 2 + i + k + 0 <= 13:
                c.px(2 + i + 4 - k, 4 + k, TI[1])
    c.hline(2, 13, 9, TI[0])
    hazard(c, 1, 12, 14, 14)
    bolt(c, 1, 1, W)
    bolt(c, 13, 1, W)
    return c


def yard_top():
    """Graphite deck with a crane rail and corner bolts."""
    c = casing(G, 2)
    c.rect(2, 6, 13, 9, G[1])
    c.hline(2, 13, 6, G[4])
    c.hline(2, 13, 9, G[0])
    for x in range(3, 13, 3):
        c.px(x, 7, O[3])
        c.px(x, 8, O[1])
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        bolt(c, x, y)
    return c


# ============================================================================================ ship taps

def tap_front(R, glyph, on):
    """Navy-graphite housing with a white collar and a round socket showing the tap's colour-coded glyph."""
    c = casing(N, 2)
    inset(c, 2, 2, 13, 13, W[3], lit=W[4], dark=W[1])
    disc(c, 7.5, 7.5, 4.7, lambda x, y, d, s: G[1] if d > 3.7 else (R[3] if on else R[2]))
    c.px(5, 5, R[4] if on else R[3])
    c.px(6, 4, R[4] if on else R[3])
    grid(c, glyph, {'#': G[0], '+': R[4] if on else R[2]}, 5, 5)
    lamp(c, 3, 12, GR, on)
    lamp(c, 11, 12, R, on)
    return c


BOLT_GLYPH = [
    '..##..',
    '.##...',
    '#####.',
    '..##..',
    '.##...',
    '##....',
]
O2_GLYPH = [
    '.###..',
    '#...#.',
    '#...#.',
    '#...#.',
    '.###..',
    '....##',
]


def tap_side(R):
    """White panel with the tap's colour band and a conduit."""
    c = white()
    c.rect(1, 6, 14, 9, R[2])
    c.hline(1, 14, 6, R[3])
    c.hline(1, 14, 9, R[1])
    for x in range(2, 14, 4):
        c.px(x, 7, R[4])
    bolt(c, 2, 2, W)
    bolt(c, 12, 12, W)
    return c


def tap_top(R):
    c = white()
    disc(c, 7.5, 7.5, 3.5, lambda x, y, d, s: G[2] if d > 2.5 else R[2])
    c.px(6, 6, R[4])
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        bolt(c, x, y, W)
    return c


# ============================================================================================ reactor

def reactor_front():
    """Graphite body, cooling fins, and a round window onto the orange burn chamber."""
    c = casing(G, 2)
    for y in range(1, 15, 2):
        c.hline(1, 2, y, G[4])
        c.hline(13, 14, y, G[0])
    disc(c, 7.5, 7.5, 5.6, lambda x, y, d, s: W[3] if d > 4.6 else None)
    disc(c, 7.5, 7.5, 4.6, lambda x, y, d, s: G[0] if d > 3.8 else (O[4] if d < 1.2 else O[3] if d < 2.4 else O[2] if s > -2 else O[1]))
    c.px(6, 5, O[4])
    c.hline(4, 11, 14, O[2])
    c.hline(4, 11, 13, G[1])
    return c


def reactor_side():
    c = casing(G, 2)
    for y in (3, 7, 11):
        c.rect(3, y, 12, y + 1, G[0])
        c.hline(3, 12, y + 1, O[1])
    c.vline(1, 1, 14, O[2])
    return c


def reactor_top():
    """White cap with a three-segment radiation ring and an orange hub."""
    c = white()

    def ring(x, y, d, s):
        if d > 6 or d < 3:
            return None
        a = math.degrees(math.atan2(y - 7.5, x - 7.5)) % 120
        return G[1] if a < 60 else None
    disc(c, 7.5, 7.5, 6, ring)
    disc(c, 7.5, 7.5, 1.8, lambda x, y, d, s: O[3])
    return c


# ============================================================================================ life support

def life_front():
    """White enamel: a tall O2 capsule window with rising bubbles, a cyan gauge and status lamps."""
    c = white()
    inset(c, 4, 2, 11, 13, O2[1], lit=W[4], dark=W[1])
    for y in range(3, 13):
        c.hline(5, 10, y, O2[2] if y > 5 else O2[1])
        c.px(5, y, O2[3])
    for x, y in ((6, 11), (8, 9), (7, 7), (9, 5), (6, 4)):
        c.px(x, y, O2[4])
    c.hline(5, 10, 6, O2[3])   # fill line
    lamp(c, 1, 3, GR, True)
    lamp(c, 13, 3, CY, True)
    c.rect(1, 7, 2, 12, G[2])
    c.rect(1, 9, 2, 12, CY[3])
    return c


def life_side():
    c = white()
    for x in (4, 11):
        c.vline(x, 1, 14, O2[2])
        c.vline(x + 1, 1, 14, O2[1])
    c.hline(1, 14, 7, G[2])
    c.hline(1, 14, 8, G[1])
    bolt(c, 1, 1, W)
    return c


def life_top():
    c = white()
    for y in range(3, 13, 2):
        c.hline(3, 12, y, G[2])
    disc(c, 7.5, 7.5, 1.5, lambda x, y, d, s: O2[3])
    return c


# ============================================================================================ bridge, comms, medical, berth

def nav_top():
    """A dark glass chart table: orbit rings and planets in cyan, a white frame."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4])
    c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[1])
    c.vline(15, 0, 15, W[1])
    c.rect(1, 1, 14, 14, SCREEN)
    for x in range(16):
        for y in range(16):
            if not (1 <= x <= 14 and 1 <= y <= 14):
                continue
            e = ((x - 7.5) / 5.5) ** 2 + ((y - 7.5) / 3.5) ** 2
            if abs(e - 1) < 0.18:
                c.px(x, y, CY[1])
            e2 = ((x - 7.5) / 3.0) ** 2 + ((y - 7.5) / 2.0) ** 2
            if abs(e2 - 1) < 0.25:
                c.px(x, y, CY[2])
    c.px(7, 7, SH_WARM[2])
    c.px(8, 7, SH_WARM[1])
    c.px(2, 7, CY[4])
    c.px(10, 6, T[3])
    c.px(12, 10, O[3])
    return c


def nav_side():
    c = white()
    c.hline(1, 14, 2, CY[3])
    c.hline(1, 14, 3, CY[1])
    c.rect(6, 7, 9, 14, G[2])
    c.vline(6, 7, 14, G[3])
    return c


def comms_front():
    """White console with a green waveform screen, an antenna glyph and a call lamp."""
    c = white()
    inset(c, 2, 3, 13, 9, SCREEN, lit=W[4], dark=W[1])
    wave = [6, 5, 4, 5, 6, 7, 8, 7, 5, 4]
    for i, y in enumerate(wave):
        c.px(3 + i, y, GR[3])
    c.hline(3, 12, 8, GR[1])
    grid(c, ['.#.', '###', '.#.', '.#.'], {'#': N[2]}, 3, 10)
    for x in range(7, 13, 2):
        c.px(x, 11, G[2])
        c.px(x, 12, G[1])
    lamp(c, 12, 1, GR, True)
    return c


def comms_side():
    c = white()
    c.rect(1, 11, 14, 13, N[2])
    c.hline(1, 14, 11, N[3])
    bolt(c, 2, 2, W)
    return c


def comms_top():
    c = white()
    c.rect(4, 4, 11, 11, G[2])
    disc(c, 7.5, 7.5, 2.5, lambda x, y, d, s: N[3] if s > 0 else N[2])
    return c


def medical_top():
    """White bed top with a teal mattress outline and a red cross."""
    c = white()
    c.rect(2, 2, 13, 13, T[4])
    c.hline(2, 13, 2, T[2])
    c.hline(2, 13, 13, T[1])
    c.vline(2, 2, 13, T[2])
    c.vline(13, 2, 13, T[1])
    c.rect(7, 4, 8, 11, RD[2])
    c.rect(4, 7, 11, 8, RD[2])
    c.px(7, 4, RD[3])
    c.px(4, 7, RD[3])
    return c


def medical_side():
    c = white()
    c.hline(1, 14, 5, RD[2])
    c.hline(1, 14, 6, RD[1])
    for x in (3, 12):
        c.rect(x, 9, x + 1, 14, G[2])
    return c


def berth_plaque():
    """A navy name plate on a white mount (the visible part: x 3-12, y 4-11): bunk icon and name lines."""
    c = white()
    inset(c, 3, 4, 12, 11, N[2], lit=W[4], dark=N[0])
    c.hline(4, 11, 5, N[3])
    grid(c, ['##....', '######', '#....#'], {'#': W[4]}, 5, 6)
    c.hline(5, 10, 10, T[3])
    c.px(11, 10, T[2])
    return c


# ============================================================================================ items

def item(rows, pal):
    c = Canvas()
    grid(c, rows, pal)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def structural_truss():
    """A titanium lattice beam lying diagonally, with cross braces."""
    pal = {'a': TI[4], 'b': TI[3], 'c': TI[2], 'd': TI[1], 'e': TI[0]}
    return item([
        '................',
        '.............ab.',
        '............abcd',
        '...........ab.d.',
        '..........abcd..',
        '.........abd.d..',
        '........abcdcd..',
        '.......ab.d.d...',
        '......abcdcd....',
        '.....ab.d.d.....',
        '....abcdcd......',
        '...ab.d.d.......',
        '..abcdcd........',
        '.ab.dd..........',
        '.bcdd...........',
        '................',
    ], pal)


def hull_plating():
    """A curved white hull plate with a rivet row and an orange registration mark."""
    pal = {'a': W[4], 'b': W[3], 'c': W[2], 'd': W[1], 'r': G[2], 'o': O[2], 'p': O[3]}
    return item([
        '................',
        '................',
        '...aaaaaaaa.....',
        '..abbbbbbbbaa...',
        '..abrbbrbbrbba..',
        '.abbbbbbbbbbbba.',
        '.abbbbbbbbbbbbc.',
        '.abbbbbbbbbbbbc.',
        '.abbbbbbbbbpobc.',
        '.abbbbbbbbbbbbc.',
        '.abrbbrbbrbbrbc.',
        '.bccccccccccccd.',
        '..dddddddddddd..',
        '................',
        '................',
        '................',
    ], pal)


def reactor_core():
    """A graphite cartridge with copper coil bands and a glowing orange window."""
    pal = {'a': G[4], 'b': G[3], 'c': G[2], 'd': G[1], 'k': COPPER[3], 'l': COPPER[2], 'm': COPPER[1],
           'o': O[2], 'p': O[3], 'q': O[4]}
    return item([
        '................',
        '.....abbbcc.....',
        '....abbbbccd....',
        '....klllllmm....',
        '....abbbbccd....',
        '....abcccccd....',
        '....abpqqpod....',
        '....abppqpod....',
        '....abpppood....',
        '....aboooood....',
        '....abbbbccd....',
        '....klllllmm....',
        '....abbbbccd....',
        '.....abbccd.....',
        '................',
        '................',
    ], pal)


def life_support_module():
    """A white module with a blue O2 tank, a cyan gauge and a green lamp."""
    pal = {'a': W[4], 'b': W[3], 'c': W[2], 'd': W[1], 't': O2[2], 'u': O2[3], 'v': O2[4], 's': O2[1],
           'g': GR[3], 'y': CY[3], 'x': G[1]}
    return item([
        '................',
        '................',
        '..aaaaaaaaaaaa..',
        '..abbbbbbbbbbc..',
        '..abvutsbbgbbc..',
        '..abuutsbbbbbc..',
        '..abuutsbbxxbc..',
        '..abuutsbbxybc..',
        '..abuutsbbxxbc..',
        '..abuutsbbbbbc..',
        '..abtstsbbbbbc..',
        '..abbbbbbbbbbc..',
        '..cccccccccccc..',
        '..dddddddddddd..',
        '................',
        '................',
    ], pal)


def drive_assembly():
    """Three engine bells in a rhenium frame, the fold-control crystal glowing violet between them."""
    pal = {'a': TI[4], 'b': TI[3], 'c': TI[2], 'd': TI[1], 'e': TI[0], 'g': G[2], 'h': G[1], 'v': VIOLET[3], 'w': VIOLET[4],
           'o': O[3], 'p': O[2]}
    return item([
        '................',
        '..aaaaaaaaaaaa..',
        '..abbbbbbbbbbd..',
        '..abccccwcccbd..',
        '..abcccvvvccbd..',
        '..abbbbbvbbbbd..',
        '..dddddddddddd..',
        '...gh..gh..gh...',
        '...gh..gh..gh...',
        '..gghh.ghh.gghh.',
        '..ghhh.ghh.ghhh.',
        '.gghhhgghhhghhhh',
        '.ghhhhghhhhghhhh',
        '.oppp.oppp.oppp.',
        '..o....o....o...',
        '................',
    ], pal)


def hangar_systems():
    """A docking clamp module: hazard-striped frame, grey clamp jaws, a teal guidance light."""
    pal = {'y': O[2], 'k': G[1], 'g': G[2], 'a': TI[4], 'b': TI[3], 'c': TI[2], 'd': TI[1], 't': T[3], 'u': T[4]}
    return item([
        '................',
        '..yykkyykkyykk..',
        '..kggggggggggy..',
        '..ygabcggabcgk..',
        '..kgabcggabcgy..',
        '..ygabcccbbcgk..',
        '..kgabcggabcgy..',
        '..ygdddggdddgk..',
        '..kggggtuggggy..',
        '..yggggttggggk..',
        '..kkyykkyykkyy..',
        '................',
        '.....cccccc.....',
        '.....dddddd.....',
        '................',
        '................',
    ], pal)


# ============================================================================================ registry

BLOCKS = [
    ('flagship_yard_front', lambda: yard_front(False)), ('flagship_yard_front_on', lambda: yard_front(True)),
    ('flagship_yard_side', yard_side), ('flagship_yard_top', yard_top),
    ('ship_power_tap_front', lambda: tap_front(YEL, BOLT_GLYPH, False)), ('ship_power_tap_front_on', lambda: tap_front(YEL, BOLT_GLYPH, True)),
    ('ship_power_tap_side', lambda: tap_side(YEL)), ('ship_power_tap_top', lambda: tap_top(YEL)),
    ('ship_oxygen_tap_front', lambda: tap_front(O2, O2_GLYPH, False)), ('ship_oxygen_tap_front_on', lambda: tap_front(O2, O2_GLYPH, True)),
    ('ship_oxygen_tap_side', lambda: tap_side(O2)), ('ship_oxygen_tap_top', lambda: tap_top(O2)),
    ('odyssey_reactor_front', reactor_front), ('odyssey_reactor_side', reactor_side), ('odyssey_reactor_top', reactor_top),
    ('life_support_core_front', life_front), ('life_support_core_side', life_side), ('life_support_core_top', life_top),
    ('nav_table_top', nav_top), ('nav_table_side', nav_side),
    ('comms_console_front', comms_front), ('comms_console_side', comms_side), ('comms_console_top', comms_top),
    ('medical_station_top', medical_top), ('medical_station_side', medical_side),
    ('berth_plaque', berth_plaque),
]
ITEMS = [
    ('structural_truss', structural_truss), ('flagship_hull_plating', hull_plating), ('reactor_core', reactor_core),
    ('life_support_module', life_support_module), ('flagship_drive_assembly', drive_assembly), ('hangar_systems', hangar_systems),
]
# 3/4 previews: (name, front, side, top)
PREVIEWS = [
    ('flagship_yard', 'flagship_yard_front_on', 'flagship_yard_side', 'flagship_yard_top'),
    ('ship_power_tap', 'ship_power_tap_front_on', 'ship_power_tap_side', 'ship_power_tap_top'),
    ('ship_oxygen_tap', 'ship_oxygen_tap_front_on', 'ship_oxygen_tap_side', 'ship_oxygen_tap_top'),
    ('odyssey_reactor', 'odyssey_reactor_front', 'odyssey_reactor_side', 'odyssey_reactor_top'),
    ('life_support_core', 'life_support_core_front', 'life_support_core_side', 'life_support_core_top'),
    ('nav_table', 'nav_table_side', 'nav_table_side', 'nav_table_top'),
    ('comms_console', 'comms_console_front', 'comms_console_side', 'comms_console_top'),
    ('medical_station', 'medical_station_side', 'medical_station_side', 'medical_station_top'),
]


def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image()
    img.save(path)
    return img


def iso(front, side, top, s=6):
    """A simple 3/4 view: top as a rhombus, front and side as shaded parallelograms (nearest-neighbour)."""
    size = 16 * s
    out = Image.new('RGBA', (size * 2 + 4, size * 2 + 4), (0, 0, 0, 0))
    px = out.load()

    def put(img, fx, shade):
        im = img.load()
        for v in range(16):
            for u in range(16):
                col = im[u, v]
                if col[3] == 0:
                    continue
                col = tuple(int(ch * shade) for ch in col[:3]) + (255,)
                for a in range(s):
                    for b in range(s):
                        x, y = fx(u * s + a, v * s + b)
                        if 0 <= x < out.width and 0 <= y < out.height:
                            px[x, y] = col
    h = size // 2
    put(top, lambda a, b: (size + a - b, (a + b) // 2), 1.0)
    put(front, lambda a, b: (a, h + a // 2 + b), 0.86)
    put(side, lambda a, b: (size + a, h + size // 2 - a // 2 + b), 0.7)
    return out


def contact_sheet(blocks, items):
    from PIL import ImageFont
    font = ImageFont.load_default()
    BG, INK, INK_DIM = g1.BG, g1.INK, g1.INK_DIM
    cols, cell = 6, 160
    entries = [(n, im) for n, im in blocks] + [('item: ' + n, im) for n, im in items]
    rows = (len(entries) + cols - 1) // cols
    prev = [(n, iso(dict(blocks)[f], dict(blocks)[sd], dict(blocks)[t])) for n, f, sd, t in PREVIEWS]
    pw = max(im.width for _, im in prev) + 16
    ph = max(im.height for _, im in prev) + 24
    W_ = max(cols * cell, 4 * pw) + 20
    H_ = 40 + rows * cell + 2 * ph + 140
    sheet = Image.new('RGBA', (W_, H_), BG)
    d = ImageDraw.Draw(sheet)
    d.text((10, 10), 'Starhaven Stage 6 (O-sys): Odyssey systems blocks and flagship components - 8x, 3/4 previews, slots', fill=INK, font=font)
    for i, (n, im) in enumerate(entries):
        x, y = 10 + (i % cols) * cell, 36 + (i // cols) * cell
        sheet.paste(im.resize((128, 128), Image.NEAREST), (x, y), im.resize((128, 128), Image.NEAREST))
        d.text((x, y + 132), n[:26], fill=INK_DIM, font=font)
    y0 = 40 + rows * cell
    for i, (n, im) in enumerate(prev):
        x, y = 10 + (i % 4) * pw, y0 + (i // 4) * ph
        sheet.paste(im, (x, y), im)
        d.text((x, y + im.height + 2), n, fill=INK_DIM, font=font)
    # inventory slots (items at 1x and 2x on the vanilla slot grey)
    y = y0 + 2 * ph + 10
    d.text((10, y), 'in a slot (1x, 2x):', fill=INK, font=font)
    for i, (n, im) in enumerate(items):
        x = 10 + i * 90
        d.rectangle((x, y + 16, x + 17, y + 33), fill=(139, 139, 139, 255))
        sheet.paste(im, (x + 1, y + 17), im)
        d.rectangle((x + 24, y + 16, x + 57, y + 49), fill=(139, 139, 139, 255))
        big = im.resize((32, 32), Image.NEAREST)
        sheet.paste(big, (x + 25, y + 17), big)
    os.makedirs(DOC_DIR, exist_ok=True)
    path = os.path.join(DOC_DIR, 'contact_sheet_stage6.png')
    sheet.save(path)
    return path


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCKS]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEMS]
    for n, im in blocks + items:
        assert im.size == (16, 16), n
    path = contact_sheet(blocks, items)
    print(f'{len(blocks)} block textures, {len(items)} item textures; contact sheet {os.path.relpath(path)}')


if __name__ == '__main__':
    main()
