#!/usr/bin/env python3
"""Starhaven Stage 6H art: the deep-space places. Wreck and station materials (derelict, scorched and livery hull,
rusted grating, cracked viewport, emergency light, dead console, broken machinery, cryo pod, weathered station panel and
floor), ember rock, the log terminal, the tidal buoy, the three station hazards, the four anomalies, the Nebula Gas
Collector and the Horizon Array, and the five deep-space items - textures, block/item models, blockstates and the
review sheet docs/art/contact_sheet_stage6_deepspace.png. (Loot tables and tags: tools/data/generate_stage6_deepspace_worlds.py;
text: generate_stage6_deepspace_data.py.)

Run:  python3 tools/art/generate_textures_stage6_deepspace.py

Same art direction and toolkit as the earlier stages (light from the top-left; every pixel placed by a hand-drawn row
grid, a hand-placed feature list or a deliberate geometric rule; no noise, no recolours). The pattern language:

  wrecks    gunmetal plates in two panels with a bevelled seam, flush rivets, hand-placed dents and a scratch; char blooms
            and blue-violet heat tint where fire passed; the freighter line's faded orange stripe with chipped edges;
            corroded grating with rust drips; a viewport with a spider-web crack; a red emergency lamp in a cage
  station   the habitat's white panels gone grey, rust streaks from the rivets, the teal stripe faded; worn tread decking
  nebula    near-black rock with glowing ember veins
  hazards   a torn hole into black space with bent plate edges; a cracked core with green rods; a conduit with exposed
            wires that glows blue-white when it is about to arc
  anomalies a violet spiral in folded dark (eddy); orange filaments (lattice); cyan rings round an emitter (signal);
            a lightless mirror with a faint seam (object) - each brighter in its active state
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_TEAL, SH_ORANGE, SH_RED, SH_GREY  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage5_worlds import tiled, _font  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)
WHITE = (255, 255, 255, 255)


def ramp(*hs):
    return [hexc(h) for h in hs]


GM = ramp('121519', '1e2329', '2b3139', '3b434d', '58626e')      # gunmetal wreck plating
CH = ramp('0a0a0c', '141416', '1f1f23', '2c2b30', '3c3a40')      # char
HT = ramp('1c1830', '2c2650', '403a74', '5a5698', '8682c0')      # heat tint (blue-violet)
LV = ramp('4a2008', '8a4214', 'b8642a', 'd88a4a', 'f0b47c')      # faded livery orange
RU = ramp('2a1208', '50240e', '7a3a16', 'a05a26', 'c47c3e')      # rust
WG = ramp('3a3e42', '6e7478', '969c9e', 'b6babb', 'd2d4d2')      # weathered station white (greyed)
ST = ramp('4a3420', '6e5034', '8c6a48')                          # rust stain
EM = ramp('0a0708', '161011', '231a1a', '322525', '463434')      # ember rock
EG = ramp('5a1206', 'a8300a', 'e8601a', 'ff9a3a', 'ffd890')      # ember glow
VI = ramp('0c0614', '1c0c34', '3a1a6a', '7a48c0', 'd8b8ff')      # eddy violet
PL = ramp('3a1004', '8a2c08', 'e06a18', 'ffb050', 'fff0c0')      # plasma orange
GN = ramp('0a2a10', '146a22', '30b844', '7ef08a', 'e0ffe4')      # reactor green
G, W, CY, T, O, RD = SH_GRAPH, SH_WHITE, SH_CYAN, SH_TEAL, SH_ORANGE, SH_RED
OUT = hexc('0b0d10')


def bevel_panel(c, ramp_, seam_y=7):
    """Two plates: a lit top/left edge on each, a dark seam below each, flush rivets at the plate corners."""
    c.rect(0, 0, 15, 15, ramp_[2])
    for y0, y1 in ((0, seam_y), (seam_y + 1, 15)):
        c.hline(0, 15, y0, ramp_[3])
        c.vline(0, y0, y1, ramp_[3])
        c.hline(0, 15, y1, ramp_[1])
        c.vline(15, y0, y1, ramp_[1])
        for x in (2, 13):
            c.px(x, y0 + 2, ramp_[4])
            c.px(x, y1 - 2, ramp_[1])
    return c


# ============================================================================================ wreck materials
def derelict_hull():
    c = bevel_panel(Canvas(), GM)
    for x, y in ((6, 3), (7, 3), (7, 4), (10, 11), (11, 12), (10, 12)):    # dents
        c.px(x, y, GM[1])
    c.px(6, 4, GM[3])
    for i in range(5):                                                       # a long scratch
        c.px(4 + i * 2, 10 + i // 2, GM[4])
    return c


def scorched_hull():
    c = bevel_panel(Canvas(), GM)
    char = [(3, 2), (4, 2), (5, 3), (3, 3), (4, 3), (4, 4), (5, 4), (6, 4), (5, 5), (9, 9), (10, 9), (10, 10), (11, 10),
            (9, 10), (11, 11), (12, 11), (10, 11), (8, 10), (12, 12), (11, 12), (7, 12), (8, 13)]
    for x, y in char:
        c.px(x, y, CH[1] if (x + y) % 3 else CH[0])
    for x, y in ((6, 3), (6, 5), (7, 4), (12, 10), (13, 11), (8, 9), (6, 12), (9, 13)):    # heat-tinted rims
        c.px(x, y, HT[2])
    c.px(2, 4, HT[3])
    c.px(13, 13, HT[3])
    return c


def livery_hull():
    c = bevel_panel(Canvas(), GM)
    for x in range(16):
        c.px(x, 10, LV[3])
        c.px(x, 11, LV[2])
        c.px(x, 12, LV[1])
    for x, y in ((3, 10), (4, 11), (9, 12), (12, 10), (13, 11)):            # chipped paint
        c.px(x, y, GM[2])
    c.px(8, 10, LV[4])
    return c


def rusted_grating():
    c = Canvas(fill=G[1])
    for i in range(0, 16, 4):
        c.hline(0, 15, i, RU[2])
        c.vline(i, 0, 15, RU[2])
        c.hline(0, 15, i + 1, G[0])
    for i in range(0, 16, 4):
        for j in range(0, 16, 4):
            c.px(i, j, RU[3])
    for x, y in ((4, 2), (4, 3), (12, 6), (12, 7), (8, 10), (8, 11), (8, 12), (0, 13)):   # drips
        c.px(x, y, RU[1])
    c.px(9, 4, RU[4])
    return c


def cracked_viewport():
    c = Canvas(fill=(120, 170, 200, 90))
    for i in range(16):
        c.px(i, 0, G[3])
        c.px(0, i, G[3])
        c.px(i, 15, G[1])
        c.px(15, i, G[1])
    c.px(3, 2, (220, 240, 255, 150))
    c.px(2, 3, (220, 240, 255, 150))
    crack = [(10, 5), (9, 6), (8, 7), (7, 7), (6, 8), (5, 9), (4, 11), (3, 12), (11, 4), (12, 3), (13, 2), (10, 6),
             (11, 8), (12, 9), (13, 11), (9, 7), (8, 5), (8, 4), (7, 3), (6, 7), (5, 6), (4, 6)]
    for x, y in crack:
        c.px(x, y, (235, 245, 255, 210))
    c.px(9, 6, (255, 255, 255, 240))
    return c


def emergency_light():
    c = Canvas(fill=G[2])
    _frame(c, G)
    circle(c, 7.5, 7.5, -1, 4.6, lambda x, y, d, s: RD[4] if d < 1.6 else RD[3] if d < 3.0 else RD[2])
    c.px(6, 6, WHITE)
    for x in (4, 7, 10):       # cage bars
        c.vline(x, 3, 12, G[3])
    return c


def _frame(c, r):
    c.hline(0, 15, 0, r[3])
    c.vline(0, 0, 15, r[3])
    c.hline(0, 15, 15, r[0])
    c.vline(15, 0, 15, r[0])


def dead_console_front():
    c = Canvas(fill=G[2])
    _frame(c, G)
    c.rect(2, 2, 13, 8, (6, 10, 14, 255))
    c.hline(3, 9, 4, CY[1])
    c.hline(3, 6, 6, CY[1])
    for x, y in ((10, 3), (11, 4), (11, 5), (12, 6), (9, 4)):     # the cracked screen
        c.px(x, y, G[4])
    for x in range(3, 13, 2):
        c.px(x, 11, G[4])
        c.px(x, 12, G[1])
    c.px(12, 11, RD[1])
    return c


def dead_console_side():
    c = Canvas(fill=G[2])
    _frame(c, G)
    for y in (4, 7, 10):
        c.hline(3, 12, y, G[1])
        c.hline(3, 12, y + 1, G[3])
    return c


def dead_console_top():
    c = Canvas(fill=G[2])
    _frame(c, G)
    for x in range(2, 14, 3):
        for y in range(4, 12, 3):
            c.rect(x, y, x + 1, y + 1, G[3])
            c.px(x + 1, y + 1, G[1])
    return c


def broken_machinery():
    c = Canvas(fill=G[1])
    for x in range(16):                          # a copper pipe across, broken at 10
        if 9 <= x <= 10:
            continue
        c.px(x, 3, O[3])
        c.px(x, 4, O[2])
        c.px(x, 5, O[1])
    c.px(8, 3, O[4])
    c.px(11, 5, O[0])
    for y in range(16):                          # a steel pipe down
        c.px(12, y, G[4])
        c.px(13, y, G[3])
        c.px(14, y, G[1])
    circle(c, 5.5, 10.5, 2.0, 4.2, lambda x, y, d, s: G[4] if s > 0 else G[3])     # a gear
    for x, y in ((5, 6), (9, 10), (5, 14), (1, 10), (8, 7), (2, 7), (8, 13), (2, 13)):
        c.px(x, y, G[3])
    circle(c, 5.5, 10.5, -1, 2.0, lambda x, y, d, s: G[0])
    c.px(12, 9, RU[2])
    c.px(13, 10, RU[1])
    return c


def cryo_pod_front():
    c = Canvas(fill=W[2])
    _panel(c)
    c.rect(3, 1, 12, 14, W[1])
    c.rect(4, 2, 11, 13, (16, 26, 38, 255))
    for x, y in ((4, 2), (5, 2), (4, 3), (11, 2), (11, 3), (10, 2), (4, 12), (4, 13), (5, 13), (11, 13), (10, 13), (11, 12),
                 (7, 4), (8, 6), (6, 9), (9, 10)):       # frost
        c.px(x, y, (190, 225, 245, 255))
    c.px(5, 3, WHITE)
    c.hline(5, 10, 14, CY[2])
    return c


def cryo_pod_side():
    c = Canvas(fill=W[2])
    _panel(c)
    c.hline(1, 14, 7, CY[2])
    c.hline(1, 14, 8, CY[1])
    for y in (3, 11):
        c.hline(3, 12, y, W[1])
    return c


def cryo_pod_top():
    c = Canvas(fill=W[2])
    _panel(c)
    circle(c, 7.5, 7.5, 2.0, 4.0, lambda x, y, d, s: W[1] if s < 0 else W[4])
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: CY[2])
    return c


def weathered_panel():
    c = Canvas(fill=WG[3])
    c.hline(0, 15, 0, WG[4])
    c.vline(0, 0, 14, WG[4])
    c.hline(0, 15, 15, WG[1])
    c.vline(15, 0, 15, WG[1])
    c.hline(1, 14, 7, WG[2])
    for x in range(1, 15):
        c.px(x, 9, (124, 168, 160, 255) if x % 5 else WG[2])      # the faded teal stripe
    for rx, ry in ((2, 2), (13, 2), (2, 12), (13, 12)):
        c.px(rx, ry, WG[1])
        c.px(rx, ry + 1, ST[2])                                   # rust streak under each rivet
        c.px(rx, ry + 2, ST[1] if ry == 2 else ST[0])
    c.px(9, 4, WG[2])
    c.px(10, 4, WG[2])
    return c


def weathered_floor():
    c = Canvas(fill=SH_GREY[2])
    _frame(c, SH_GREY)
    for y in range(2, 15, 3):
        for x in range(2, 15, 3):
            worn = (x * 7 + y * 3) % 5 == 0
            c.px(x, y, SH_GREY[2] if worn else SH_GREY[4])
            c.px(x + 1, y, SH_GREY[2] if worn else SH_GREY[1])
    c.px(7, 9, ST[1])
    c.px(8, 9, ST[0])
    return c


def ember_rock():
    c = Canvas(fill=EM[2])
    for x, y in ((0, 0), (1, 0), (5, 2), (6, 2), (12, 1), (13, 2), (3, 6), (9, 7), (14, 9), (2, 12), (8, 13), (11, 14)):
        c.px(x, y, EM[3])
    for x, y in ((4, 4), (10, 3), (7, 10), (13, 13), (1, 8)):
        c.px(x, y, EM[1])
    vein = [(0, 5), (1, 5), (2, 6), (3, 7), (4, 7), (5, 8), (6, 8), (7, 9), (8, 9), (9, 9), (10, 10), (11, 11), (12, 11),
            (13, 12), (14, 12), (15, 13), (6, 9), (11, 2), (12, 3), (12, 4), (13, 5), (14, 5)]
    for i, (x, y) in enumerate(vein):
        c.px(x, y, EG[3] if i % 4 == 1 else EG[2])
    c.px(8, 9, EG[4])
    c.px(12, 4, EG[4])
    return c


def ship_log_front():
    c = Canvas(fill=G[2])
    _frame(c, G)
    c.rect(2, 2, 13, 10, (18, 12, 4, 255))
    for y, x1 in ((3, 11), (5, 9), (7, 12)):
        for x in range(3, x1 + 1):
            if (x + y) % 4:
                c.px(x, y, hexc('d09428'))
    c.px(3, 9, hexc('ffd070'))
    c.px(4, 9, hexc('ffd070'))
    c.hline(3, 12, 12, G[3])
    c.px(12, 13, O[3])
    return c


def tidal_buoy():
    c = Canvas(fill=RD[2])
    for y in range(16):
        band = (y // 4) % 2 == 0
        for x in range(16):
            c.px(x, y, (RD[2] if band else W[3]) if 1 <= x <= 14 else (RD[1] if band else W[1]))
    c.hline(0, 15, 7, RD[4])
    c.hline(0, 15, 8, (255, 220, 210, 255))
    c.px(3, 7, WHITE)
    return c


def hull_breach():
    c = derelict_hull()
    hole = lambda x, y: math.hypot(x - 7.5, (y - 7.5) * 1.1) < 4.6 + (1.0 if (x * 5 + y * 3) % 7 < 2 else 0)
    for y in range(16):
        for x in range(16):
            if hole(x, y):
                c.px(x, y, (2, 2, 6, 255))
    for x, y in ((3, 6), (4, 4), (6, 3), (10, 3), (12, 6), (12, 9), (10, 12), (6, 12), (3, 10), (11, 4)):   # bent edges
        c.px(x, y, GM[4])
    for x, y in ((6, 7), (7, 6), (8, 8), (9, 7), (7, 9)):      # vapour
        c.px(x, y, (200, 210, 220, 255))
    c.px(5, 9, (240, 240, 255, 255))
    for x, y in ((9, 10), (10, 11)):       # a star through the hole
        c.px(x, y, (90, 90, 120, 255))
    return c


def leaking_reactor_core():
    c = Canvas(fill=G[1])
    _frame(c, G)
    for i, x in enumerate((3, 6, 9, 12)):
        for y in range(2, 14):
            c.px(x, y, GN[3] if (y + i) % 5 else GN[4])
            c.px(x + 1, y, GN[2])
    for x in range(16):
        if (x // 2) % 2 == 0:
            c.px(x, 0, (242, 197, 61, 255))
            c.px(x, 15, (242, 197, 61, 255))
    for x, y in ((5, 5), (6, 6), (7, 7), (8, 6), (9, 5), (10, 9), (11, 10)):    # crack
        c.px(x, y, (230, 255, 230, 255))
    return c


def _arc(active):
    c = Canvas(fill=G[2])
    _frame(c, G)
    c.rect(1, 6, 14, 9, G[3])
    c.hline(1, 14, 6, G[4])
    c.hline(1, 14, 9, G[1])
    c.rect(6, 5, 9, 10, (8, 10, 14, 255))
    wires = [(6, 6, O[3]), (7, 7, CY[3] if active else CY[1]), (8, 8, O[2]), (9, 7, RD[2])]
    for x, y, col in wires:
        c.px(x, y, col)
        c.px(x, y + 1, col)
    if active:
        for x, y in ((5, 4), (7, 3), (10, 4), (11, 2), (4, 11), (8, 12), (10, 11), (6, 13)):
            c.px(x, y, (220, 240, 255, 255))
        c.px(7, 7, WHITE)
        c.px(8, 8, WHITE)
    return c


def arc_conduit():
    return _arc(False)


def arc_conduit_active():
    return _arc(True)


def _eddy(active):
    c = Canvas(fill=VI[0])
    for t in range(0, 70):
        a = t * 0.23
        r = 0.6 + t * 0.1
        x, y = 7.5 + math.cos(a) * r, 7.5 + math.sin(a) * r
        if 0 <= x < 16 and 0 <= y < 16:
            lvl = 4 if active and t < 20 else 3 if t < 30 else 2
            c.px(int(x), int(y), VI[lvl])
    c.px(7, 7, WHITE if active else VI[4])
    c.px(8, 8, VI[4] if active else VI[3])
    return c


def gravity_eddy():
    return _eddy(False)


def gravity_eddy_active():
    return _eddy(True)


def _lattice(active):
    c = Canvas(fill=(20, 8, 4, 255))
    lines = [((0, 7), (15, 7)), ((7, 0), (7, 15)), ((1, 1), (14, 14)), ((14, 1), (1, 14))]
    for (x0, y0), (x1, y1) in lines:
        n = max(abs(x1 - x0), abs(y1 - y0))
        for i in range(n + 1):
            x = round(x0 + (x1 - x0) * i / n)
            y = round(y0 + (y1 - y0) * i / n)
            c.px(x, y, PL[4] if active and i % 3 == 0 else PL[3] if active else PL[2] if i % 2 else PL[1])
    circle(c, 7, 7, -1, 1.8, lambda x, y, d, s: WHITE if active else PL[3])
    return c


def plasma_lattice():
    return _lattice(False)


def plasma_lattice_active():
    return _lattice(True)


def _signal(active):
    c = Canvas(fill=G[1])
    _frame(c, G)
    for r, lvl in ((6.4, 2), (4.4, 3), (2.4, 4)):
        circle(c, 7.5, 7.5, r - 0.9, r, lambda x, y, d, s, lvl=lvl: CY[lvl if active else max(1, lvl - 2)])
    circle(c, 7.5, 7.5, -1, 1.2, lambda x, y, d, s: WHITE if active else CY[2])
    return c


def signal_source():
    return _signal(False)


def signal_source_active():
    return _signal(True)


def _object(active):
    c = Canvas(fill=(6, 5, 10, 255))
    for y in range(16):
        for x in range(16):
            k = (15 - x) + (15 - y)
            if k > 22:
                c.px(x, y, (34, 28, 52, 255))
            elif k > 18:
                c.px(x, y, (20, 16, 32, 255))
    c.px(3, 2, (90, 80, 130, 255))
    c.px(2, 3, (60, 52, 92, 255))
    if active:
        for i in range(16):
            c.px(i, 11 - i // 3, (190, 170, 255, 255) if i % 2 else (120, 100, 200, 255))
    return c


def strange_object():
    return _object(False)


def strange_object_active():
    return _object(True)


# ============================================================================================ machines
def _collector_front(on):
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(3, 2, 12, 8, G[1])
    for x in range(4, 12, 2):            # intake grille
        c.vline(x, 3, 7, G[3])
    circle(c, 7.5, 11.5, -1, 2.6, lambda x, y, d, s: (PL[3] if d < 1.4 else PL[2]) if on else G[2])
    c.px(7, 11, WHITE if on else G[4])
    c.px(12, 11, (CY[3] if on else G[3]))
    c.px(12, 12, (CY[2] if on else G[2]))
    c.hline(2, 13, 14, O[2])
    return c


def nebula_gas_collector_front():
    return _collector_front(False)


def nebula_gas_collector_front_on():
    return _collector_front(True)


def nebula_gas_collector_side():
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(4, 2, 11, 13, W[1])
    c.rect(5, 3, 10, 12, (30, 14, 10, 255))
    for y in range(7, 12):
        c.hline(5, 10, y, PL[1] if y > 8 else PL[2])
    c.hline(5, 10, 3, W[4])
    return c


def nebula_gas_collector_top():
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 3.4, 6.0, lambda x, y, d, s: G[3] if s > 0 else G[1])
    circle(c, 7.5, 7.5, -1, 3.4, lambda x, y, d, s: G[0])
    for a in range(0, 360, 45):
        c.px(int(7.5 + math.cos(math.radians(a)) * 4.6), int(7.5 + math.sin(math.radians(a)) * 4.6), O[2])
    return c


def _array_front(on):
    c = Canvas(fill=G[2])
    _frame(c, G)
    circle(c, 7.5, 7.5, 5.0, 6.8, lambda x, y, d, s: G[4] if s > 0 else G[1])
    circle(c, 7.5, 7.5, -1, 5.0, lambda x, y, d, s: (2, 2, 4, 255))
    circle(c, 7.5, 7.5, 2.4, 3.4, lambda x, y, d, s: (PL[4] if s > 0 else PL[3]) if on else (60, 40, 20, 255))
    c.px(7, 7, (0, 0, 0, 255))
    return c


def horizon_array_front():
    return _array_front(False)


def horizon_array_front_on():
    return _array_front(True)


def horizon_array_side():
    c = Canvas(fill=G[2])
    _frame(c, G)
    for x in range(2, 15, 3):
        c.vline(x, 2, 13, W[3])
        c.vline(x + 1, 2, 13, G[1])
    c.hline(1, 14, 14, O[2])
    return c


def horizon_array_top():
    c = Canvas(fill=G[2])
    _frame(c, G)
    circle(c, 7.5, 7.5, 2.0, 6.4, lambda x, y, d, s: W[4] if s > 2 else W[2] if s > -2 else W[1])
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: G[0])
    return c


# ============================================================================================ items
def flight_recorder():
    """The ship's 'black box' - orange, as they always are: a rugged case, a handle, white reflective bands."""
    return rows16([
        '................', '.....oooooo.....', '.....o....o.....', '...oooooooooo...',
        '..o3333333333o..', '..o3wwwwwwww3o..', '..o2222222222o..', '..o2222222222o..',
        '..o2222dd22222o.', '..o2222dd2222o..', '..o1wwwwwwww1o..', '..o1111111111o..',
        '...oooooooooo...', '................', '................', '................',
    ], {'o': OUT, '1': O[1], '2': O[2], '3': O[3], 'w': hexc('e8e8e0'), 'd': G[1]})


def station_archive():
    """A data cartridge: graphite shell, a teal label, gold contacts."""
    return rows16([
        '................', '................', '...oooooooooo...', '...o33333333o...',
        '...o3tttttt3o...', '...o3tTTTTt3o...', '...o3tttttt3o...', '...o22222222o...',
        '...o22222222o...', '...o22c22c22o...', '...o11111111o...', '...oyyyyyyyyo...',
        '...oooooooooo...', '................', '................', '................',
    ], {'o': OUT, '1': G[1], '2': G[2], '3': G[3], 't': T[2], 'T': T[4], 'c': CY[3], 'y': hexc('e0b84a')})


def ark_seed_core():
    """A glass cylinder in white caps, green seed capsules stacked inside."""
    return rows16([
        '................', '.....oooooo.....', '....owwwwwwo....', '....oaaaaaao....',
        '....og-g-g-o....', '....o-G-G-Go....', '....og-g-g-o....', '....o-G-G-Go....',
        '....og-g-g-o....', '....o-G-G-Go....', '....og-g-g-o....', '....oaaaaaao....',
        '....owwwwwwo....', '.....oooooo.....', '................', '................',
    ], {'o': OUT, 'w': W[3], 'a': W[1], 'g': GN[2], 'G': GN[3], '-': hexc('9cc8d0')})


def nebular_gas():
    """A canister with a window full of glowing ember-rose gas."""
    return rows16([
        '................', '......oooo......', '......o33o......', '.....oo22oo.....',
        '....o333333o....', '....o3pppp3o....', '....o3pqqp3o....', '....o3qPPq3o....',
        '....o3pqqp3o....', '....o3pPpp3o....', '....o3pppp3o....', '....o222222o....',
        '....o111111o....', '.....oooooo.....', '................', '................',
    ], {'o': OUT, '1': G[1], '2': G[2], '3': G[3], 'p': PL[2], 'q': PL[3], 'P': PL[4]})


def singularity_dataset():
    """A black data crystal disc with a thin golden photon ring and a bright arc."""
    c = Canvas()
    circle(c, 7.5, 7.5, 5.6, 6.6, lambda x, y, d, s: G[3] if s > 0 else G[1])
    circle(c, 7.5, 7.5, -1, 5.6, lambda x, y, d, s: (4, 3, 8, 255))
    circle(c, 7.5, 7.5, 2.0, 3.8, lambda x, y, d, s: PL[4] if s > 2 else PL[3] if s > -2 else PL[2])
    c.px(7, 7, (0, 0, 0, 255))
    c.px(4, 4, WHITE)
    c.outline(OUT, OUT)
    return c


# ============================================================================================ registry of outputs
BLOCK_TEX = [(f.__name__, f) for f in (
    derelict_hull, scorched_hull, livery_hull, rusted_grating, cracked_viewport, emergency_light,
    dead_console_front, dead_console_side, dead_console_top, broken_machinery, cryo_pod_front, cryo_pod_side, cryo_pod_top,
    weathered_panel, weathered_floor, ember_rock, ship_log_front, tidal_buoy, hull_breach, leaking_reactor_core,
    arc_conduit, arc_conduit_active, gravity_eddy, gravity_eddy_active, plasma_lattice, plasma_lattice_active,
    signal_source, signal_source_active, strange_object, strange_object_active,
    nebula_gas_collector_front, nebula_gas_collector_front_on, nebula_gas_collector_side, nebula_gas_collector_top,
    horizon_array_front, horizon_array_front_on, horizon_array_side, horizon_array_top)]
ITEM_TEX = [(f.__name__, f) for f in (flight_recorder, station_archive, ark_seed_core, nebular_gas, singularity_dataset)]

CUBE = ['derelict_hull', 'scorched_hull', 'livery_hull', 'rusted_grating', 'cracked_viewport', 'emergency_light',
        'broken_machinery', 'weathered_panel', 'weathered_floor', 'ember_rock', 'tidal_buoy']
ITEM_BLOCKS = {'derelict_hull', 'scorched_hull', 'livery_hull', 'rusted_grating', 'cracked_viewport', 'emergency_light',
               'broken_machinery', 'weathered_panel', 'weathered_floor', 'ember_rock', 'dead_console', 'cryo_pod',
               'nebula_gas_collector', 'horizon_array'}
FACING = {'dead_console': ('dead_console_front', 'dead_console_side', 'dead_console_top'),
          'cryo_pod': ('cryo_pod_front', 'cryo_pod_side', 'cryo_pod_top'),
          'ship_log': ('ship_log_front', 'dead_console_side', 'dead_console_top')}
EMITTERS = {   # block -> (inactive texture, active texture)
    'hull_breach': ('hull_breach', 'hull_breach'), 'leaking_reactor_core': ('leaking_reactor_core', 'leaking_reactor_core'),
    'arc_conduit': ('arc_conduit', 'arc_conduit_active'), 'gravity_eddy': ('gravity_eddy', 'gravity_eddy_active'),
    'plasma_lattice': ('plasma_lattice', 'plasma_lattice_active'), 'signal_source': ('signal_source', 'signal_source_active'),
    'strange_object': ('strange_object', 'strange_object_active')}
MACHINES = ['nebula_gas_collector', 'horizon_array']
ALPHA_TEX = {'cracked_viewport'}

MODELS, STATES, BLOCK_ITEMS = {}, {}, {}
ROT = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, parent):
    MODELS[name] = {'parent': parent, 'textures': textures}


def build_models():
    for b in CUBE:
        model(b, {'all': tex(b)}, 'minecraft:block/cube_all')
        STATES[b] = {'variants': {'': {'model': f'starhaven:block/{b}'}}}
    for b, (front, side, top) in FACING.items():
        model(b, {'front': tex(front), 'side': tex(side), 'top': tex(top)}, 'minecraft:block/orientable')
        STATES[b] = {'variants': {f'facing={f}': ({'model': f'starhaven:block/{b}', 'y': y} if y else {'model': f'starhaven:block/{b}'})
                                  for f, y in ROT}}
    for b, (off, on) in EMITTERS.items():
        model(b, {'all': tex(off)}, 'minecraft:block/cube_all')
        if on != off:
            model(b + '_active', {'all': tex(on)}, 'minecraft:block/cube_all')
        STATES[b] = {'variants': {'active=false': {'model': f'starhaven:block/{b}'},
                                  'active=true': {'model': f'starhaven:block/{b}' + ('_active' if on != off else '')}}}
    for b in MACHINES:
        model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}, 'minecraft:block/orientable')
        model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}, 'minecraft:block/orientable')
        v = {}
        for lit, suffix in (('false', ''), ('true', '_on')):
            for facing, y in ROT:
                e = {'model': f'starhaven:block/{b}{suffix}'}
                if y:
                    e['y'] = y
                v[f'facing={facing},lit={lit}'] = e
        STATES[b] = {'variants': v}
    for b in ITEM_BLOCKS:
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


# ============================================================================================ contact sheet
GROUPS = [
    ('Wrecks', 'derelict, scorched and livery hull; rusted grating; cracked viewport; emergency light; dead console; machinery; cryo pod',
     ['derelict_hull', 'scorched_hull', 'livery_hull', 'rusted_grating', 'cracked_viewport', 'emergency_light',
      'dead_console_front', 'broken_machinery', 'cryo_pod_front'],
     [GM, CH, HT, LV, RU], ['derelict_hull', 'scorched_hull', 'livery_hull', 'rusted_grating', 'dead_console', 'cryo_pod']),
    ('Station and nebula', 'weathered station panel and floor; log terminal; ember rock; tidal buoy',
     ['weathered_panel', 'weathered_floor', 'ship_log_front', 'ember_rock', 'tidal_buoy'],
     [WG, ST, EM, EG], ['weathered_panel', 'weathered_floor', 'ship_log', 'ember_rock', 'tidal_buoy']),
    ('Hazards and anomalies', 'breach, leaking core, arcing conduit; eddy, lattice, signal, object (off / active)',
     ['hull_breach', 'leaking_reactor_core', 'arc_conduit', 'arc_conduit_active', 'gravity_eddy', 'gravity_eddy_active',
      'plasma_lattice', 'plasma_lattice_active', 'signal_source', 'signal_source_active', 'strange_object', 'strange_object_active'],
     [GN, VI, PL], ['hull_breach', 'leaking_reactor_core', 'gravity_eddy_active', 'plasma_lattice_active', 'signal_source_active']),
]


def contact_sheet(images, items, renders):
    W_ = 1800
    sheet = Image.new('RGBA', (W_, 3200), (16, 18, 24, 255))
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 6H - deep space (tools/art/generate_textures_stage6_deepspace.py)', fill=(235, 238, 245), font=fb)
    y = 50
    for title, tagline, texs, ramps, blocks in GROUPS:
        d.text((16, y), title, fill=(255, 190, 140), font=fb)
        d.text((260, y + 4), tagline, fill=(200, 205, 215), font=f)
        y += 30
        x = 16
        for r in ramps:
            for i, col in enumerate(r):
                d.rectangle([x + i * 10, y, x + i * 10 + 9, y + 9], fill=col)
            x += len(r) * 10 + 8
        y += 18
        x = 16
        for t in texs:
            bg = Image.new('RGBA', (112, 112), (40, 44, 52, 255))
            bg.alpha_composite(images[t].resize((112, 112), Image.NEAREST))
            sheet.alpha_composite(bg, (x, y))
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
        y += 190
    d.text((16, y), 'Nebula Gas Collector and Horizon Array (off / on), and the deep-space items', fill=(255, 190, 140), font=fb)
    y += 34
    x = 16
    for name in ('nebula_gas_collector', 'nebula_gas_collector_on', 'horizon_array', 'horizon_array_on'):
        r = renders[name]
        sheet.alpha_composite(r, (x, y))
        x += r.size[0] + 12
    y += 120
    x = 16
    for n, im in items:
        sheet.alpha_composite(im.resize((112, 112), Image.NEAREST), (x, y))
        d.text((x, y + 114), n, fill=(190, 195, 205), font=f)
        x += 126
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
        if n not in ALPHA_TEX and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for block in BLOCK_ITEMS:
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{block}'})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    for p in check_models():
        print('  CHECK', p)
    images = dict(blocks)
    renders = {}
    for b in list(MODELS):
        m = MODELS[b]
        if m['parent'] == 'minecraft:block/orientable':
            m = {'parent': 'minecraft:block/orientable', 'textures': m['textures']}
        renders[b] = render_model(m, images, scale=3)
    for b, (off, on) in EMITTERS.items():
        if on != off:
            renders[on] = renders[b + '_active']
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_deepspace.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'{len(BLOCK_ITEMS) + len(ITEM_TEX)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
