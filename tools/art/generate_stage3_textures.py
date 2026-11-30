"""Stage 3 (planetary industry) textures: a representative batch of machines and materials.

Run:  python3 tools/art/generate_stage3_textures.py
Writes PNGs into src/main/resources/assets/starbound_frontier/textures/{block,item}/ and a review sheet
docs/art/stage3_preview.png (8x tiles with 1x thumbnails, a 1x/2x strip, and isometric cube renders, off and lit).

Machines are full cubes on Ad Astra's MachineBlock states (facing, lit). Each has <id>_front, <id>_front_on (lit),
<id>_side, <id>_top; all share machine_bottom. The family look: a bevelled steel panel edge, a dark kick strip on
row 15 and corner bolts, so a row of different machines reads as one product line, while each front carries a single
large, purpose-telling feature (gas cylinders, sight glass, dial, rotor window).
"""
import math
import os
import sys
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from pixelkit import *  # noqa: E402,F401,F403

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
TEX = os.path.join(ROOT, 'src/main/resources/assets/starbound_frontier/textures')
PREVIEW = os.path.join(ROOT, 'docs/art/stage3_preview.png')

SPRITES = {}


def sprite(kind, name):
    def deco(fn):
        SPRITES[(kind, name)] = fn
        return fn
    return deco


def hazard_stripes(c, x0, y0, x1, y1, phase=0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.px(x, y, YELLOW if (x + y + phase) % 4 < 2 else BLACK)


def machine_shell(ramp=STEEL, fill=2):
    """Common face for every Stage 3 machine: bevelled edge, corner bolts, dark kick strip at the bottom."""
    c = Canvas(fill=ramp[fill])
    frame(c, ramp)
    c.hline(1, 14, 14, ramp[1]); c.hline(0, 15, 15, ramp[0])
    return c


def bolts(c, ramp, pts=((1, 1), (14, 1))):
    for (x, y) in pts:
        c.px(x, y, ramp[4])


# =============================================================================== shared bottom

@sprite('block', 'machine_bottom')
def machine_bottom():
    c = Canvas(fill=STEEL_DARK[2])
    frame(c, STEEL_DARK)
    # Four levelling feet in the corners and a cross-braced base frame
    for (x, y) in ((1, 1), (12, 1), (1, 12), (12, 12)):
        c.rect(x, y, x + 2, y + 2, STEEL[1]); c.px(x, y, STEEL[3]); c.px(x + 1, y + 1, STEEL[2]); c.px(x + 2, y + 2, STEEL_DARK[0])
    c.hline(4, 11, 7, STEEL_DARK[1]); c.hline(4, 11, 8, STEEL_DARK[3])
    c.vline(7, 4, 11, STEEL_DARK[1]); c.vline(8, 4, 11, STEEL_DARK[3])
    c.rect(6, 6, 9, 9, STEEL_DARK[1]); c.px(6, 6, STEEL_DARK[3]); c.rect(7, 7, 8, 8, STEEL_DARK[0])
    return c


# =============================================================================== electrolyzer
# Water in the glass cell, two copper electrodes, gas rising straight up into the cylinder above each electrode:
# hydrogen (cyan cap, left, twice the bubbles) and oxygen (white cap, right).

def electrolyzer_face(on):
    c = machine_shell()
    # Dark alcove holding the two cylinders
    c.rect(1, 1, 14, 8, STEEL_DARK[1])
    c.hline(1, 14, 1, STEEL_DARK[0]); c.vline(1, 1, 8, STEEL_DARK[0])
    h2cap = [CRYO[0], CRYO[2], CRYO[3], GLOW_CYAN, GLOW_CYAN_HL]
    for x0, cap in ((1, h2cap), (9, ENAMEL)):
        # Valve nub, domed cap in the gas colour, steel body, retaining strap
        c.px(x0 + 2, 1, STEEL[3]); c.px(x0 + 3, 1, STEEL[1])
        c.cyl_row(x0 + 1, x0 + 4, 2, cap, 0.0)
        c.cyl_row(x0, x0 + 5, 3, cap, 0.2)
        c.cyl_v(x0, x0 + 5, 4, 8, STEEL, 0.2)
        c.hline(x0, x0 + 5, 6, STEEL_DARK[2]); c.px(x0 + 1, 6, STEEL_DARK[3])
        c.px(x0 + 1, 2, cap[4])
    # Readout between the cylinders: H2 bar twice as long as O2
    c.rect(7, 2, 8, 8, STEEL_DARK[0])
    h2, o2 = (GLOW_CYAN, WHITE) if on else (GLOW_CYAN_DIM, ENAMEL[1])
    c.vline(7, 4, 7, h2); c.vline(8, 6, 7, o2)
    c.px(7, 2, GLOW_GREEN if on else GLOW_GREEN_DIM)
    # Shelf lip
    c.hline(1, 14, 9, STEEL[3])
    # Electrolysis cell (sight glass): steel rim, glass headspace, water, copper electrodes under each cylinder
    c.rect(1, 10, 14, 13, STEEL_DARK[1])
    c.hline(2, 13, 10, hexc('0d1e2b'))
    c.hline(2, 13, 11, WATER[3]); c.hline(2, 13, 12, WATER[2]); c.hline(2, 13, 13, WATER[1])
    c.px(2, 11, WATER[4]); c.px(3, 11, WATER[4])
    for x in (4, 11):
        c.vline(x, 9, 12, COPPER[3]); c.px(x, 9, COPPER[4]); c.px(x, 12, COPPER[1])
    if on:
        # Gas streams: two hydrogen columns at the cathode, one oxygen column at the anode
        for (x, y) in ((3, 12), (3, 10), (5, 11), (5, 13), (12, 11), (12, 13)):
            c.px(x, y, WHITE)
        c.px(5, 10, GLOW_CYAN_HL); c.px(12, 10, WHITE); c.px(3, 11, GLOW_CYAN_HL)
    else:
        c.px(8, 12, WATER[3])
    return c


@sprite('block', 'electrolyzer_front')
def electrolyzer_front():
    return electrolyzer_face(False)


@sprite('block', 'electrolyzer_front_on')
def electrolyzer_front_on():
    return electrolyzer_face(True)


@sprite('block', 'electrolyzer_side')
def electrolyzer_side():
    c = machine_shell()
    bolts(c, STEEL, ((1, 1), (14, 1), (1, 13), (14, 13)))
    # Gas manifold: H2 (cyan-banded) and O2 (white) lines with clamps
    for y, ramp in ((3, CRYO), (6, ENAMEL)):
        c.cyl_h(1, 14, y, y + 1, STEEL, 0.0)
        c.hline(1, 14, y + 2, STEEL[1])
        for x in (4, 10):
            c.px(x, y, ramp[3]); c.px(x, y + 1, ramp[2])
        c.px(7, y, STEEL_DARK[1]); c.px(7, y + 1, STEEL_DARK[0])
    # Power nameplate with a bolt mark, and the water inlet with a blue gate valve
    c.rect(3, 10, 7, 12, STEEL_DARK[1]); c.hline(3, 7, 10, STEEL_DARK[0])
    stamp(c, 4, 10, ["..a", ".aa", "a.."], {'a': AMBER})
    c.cyl_h(9, 14, 11, 12, WATER, 0.0)
    c.rect(10, 9, 11, 10, STEEL[3]); c.px(10, 9, STEEL[4]); c.hline(9, 12, 8, WATER[3])
    return c


@sprite('block', 'electrolyzer_top')
def electrolyzer_top():
    c = Canvas(fill=STEEL[2])
    frame(c, STEEL)
    # The two cylinders seen from above, set in a dark recess, cyan and white caps with a valve
    for cx, cap in ((4.5, CRYO), (11.0, ENAMEL)):
        disc(c, cx, 5.0, 3.1, STEEL_DARK[1])
        disc(c, cx, 5.0, 2.4, cap[2])
        disc(c, cx - 0.4, 4.6, 1.4, cap[3])
        c.px(int(cx) - 1, 3, cap[4])
        c.px(int(cx), 5, STEEL[3]); c.px(int(cx) + 1, 6, STEEL_DARK[0])
    # Vent grille over the cell
    for y in (10, 12):
        c.hline(2, 13, y, STEEL_DARK[1]); c.hline(2, 13, y + 1, STEEL[3])
    c.px(1, 14, STEEL[4]); c.px(14, 14, STEEL[4])
    return c


# =============================================================================== chemical reactor
# Squat jade-painted pressure vessel on legs; flanged process pipes in and out; a red hand-wheel on the top nozzle;
# a round porthole into the magenta liquor, which churns and glows when lit.

def reactor_face(on):
    c = machine_shell()
    bolts(c, STEEL, ((1, 1), (14, 1)))
    # Hand-wheel sitting on the vessel's top nozzle
    c.hline(5, 10, 1, CALORITE[3]); c.px(5, 1, CALORITE[4]); c.px(10, 1, CALORITE[1]); c.px(7, 1, CALORITE[4])
    c.px(8, 1, CALORITE[2])
    # Process pipes through the walls: inlet high on the left, outlet low on the right
    c.cyl_h(0, 2, 6, 7, STEEL, 0.0)
    c.cyl_h(13, 15, 10, 11, STEEL, 0.0)
    # Squat vessel: domed head, straight wide body, shallow bottom head
    shape = {2: (5, 10), 3: (3, 12), 13: (3, 12)}
    for y in range(4, 13):
        shape[y] = (2, 13)
    for y, (x0, x1) in shape.items():
        c.cyl_row(x0, x1, y, CHEM, 0.2)
    c.hline(5, 10, 2, CHEM[3]); c.px(6, 2, CHEM[4])
    c.hline(3, 12, 13, CHEM[1]); c.px(3, 13, CHEM[2])
    # Girth flange: a bolted steel band, which makes the body read as a pressure vessel
    c.hline(2, 13, 4, STEEL[3]); c.hline(2, 13, 5, STEEL[1])
    for x in (3, 6, 9, 12):
        c.px(x, 4, STEEL[4])
    # Pipe flanges on the wall
    c.vline(2, 6, 7, STEEL[4]); c.px(2, 8, STEEL[2])
    c.vline(13, 9, 12, STEEL[2]); c.px(13, 9, STEEL[3]); c.px(13, 12, STEEL[1])
    # Porthole: bolted steel rim; liquor filling it to a bright meniscus
    L = REAGENT
    head = L[1] if on else hexc('170b20')
    top = L[3] if on else L[2]
    liq = L[2] if on else L[1]
    stamp(c, 4, 6, [
        "..rrrr..",
        ".rHHHHd.",
        "rTTTTTTd",
        "rLLLLLLd",
        "rLLLLLLd",
        ".dLLLLd.",
        "..dddd..",
    ], {'r': STEEL[3], 'd': STEEL[0], 'H': head, 'T': top, 'L': liq})
    c.px(4, 6 + 2, STEEL[4]); c.px(5, 6 + 1, STEEL[4])
    c.px(6, 7, hexc('8f8aa0') if not on else L[4])   # glint on the glass
    if on:
        c.px(6, 10, L[4]); c.px(9, 9, WHITE); c.px(8, 10, L[3]); c.px(7, 11, L[4]); c.px(10, 10, L[3])
        for (x, y) in ((3, 8), (3, 9), (3, 10), (12, 8), (12, 9), (12, 10), (6, 13), (7, 13), (8, 13), (9, 13)):
            c.px(x, y, blend(c.get(x, y), L[3], 0.45))
        c.px(12, 2, AMBER)
    else:
        c.px(12, 2, STEEL_DARK[1])
    # Legs
    c.rect(3, 14, 4, 14, STEEL_DARK[3]); c.rect(11, 14, 12, 14, STEEL_DARK[3]); c.px(3, 14, STEEL[2]); c.px(11, 14, STEEL[2])
    return c


@sprite('block', 'chemical_reactor_front')
def chemical_reactor_front():
    return reactor_face(False)


@sprite('block', 'chemical_reactor_front_on')
def chemical_reactor_front_on():
    return reactor_face(True)


@sprite('block', 'chemical_reactor_side')
def chemical_reactor_side():
    c = machine_shell()
    bolts(c, STEEL, ((1, 1), (14, 1)))
    # Side of the vessel (jade band) behind a horizontal process line with a bolted flange pair
    c.rect(1, 2, 14, 12, CHEM[2])
    c.hline(1, 14, 2, CHEM[3]); c.hline(1, 14, 3, CHEM[3]); c.hline(1, 14, 11, CHEM[1]); c.hline(1, 14, 12, CHEM[0])
    c.cyl_h(1, 14, 4, 5, STEEL, 0.0)
    c.vline(7, 3, 6, STEEL[4]); c.vline(8, 3, 6, STEEL[1]); c.px(7, 6, STEEL[2])
    # Corrosive placard: black-bordered yellow diamond with a drip mark
    stamp(c, 2, 6, [
        "...k...",
        "..kyk..",
        ".kyKyk.",
        "kyyKyyk",
        ".kyyyk.",
        "..kKk..",
        "...k...",
    ], {'y': YELLOW, 'k': BLACK, 'K': BLACK})
    # Sampling tap and a drain line
    c.rect(10, 8, 12, 9, STEEL[2]); c.px(10, 8, STEEL[3]); c.px(12, 9, STEEL[1]); c.px(11, 10, REAGENT[2])
    c.rect(4, 13, 11, 13, STEEL_DARK[2]); c.px(4, 13, STEEL[2])
    return c


@sprite('block', 'chemical_reactor_top')
def chemical_reactor_top():
    c = Canvas(fill=STEEL[2])
    frame(c, STEEL)
    # Domed vessel head with a bolted manway and the hand-wheel nozzle
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 6.4:
                light = (-(x - 7.5) - (y - 7.5)) / 9.0
                c.px(x, y, CHEM[4] if light > 0.55 else CHEM[3] if light > 0.15 else CHEM[2] if light > -0.35 else CHEM[1])
    ring(c, 7.5, 7.5, 2.0, 3.2, STEEL[4], STEEL[3], STEEL[1])
    for (x, y) in ((7, 4), (11, 7), (8, 11), (4, 8)):
        c.px(x, y, STEEL[4])
    disc(c, 7.5, 7.5, 1.6, STEEL_DARK[2])
    c.px(7, 7, CALORITE[4]); c.px(8, 7, CALORITE[3]); c.px(7, 8, CALORITE[3]); c.px(8, 8, CALORITE[1])
    c.px(2, 2, STEEL[4]); c.px(13, 2, STEEL[4]); c.px(2, 13, STEEL[4]); c.px(13, 13, STEEL[4])
    return c


# =============================================================================== deep core drill
# Controller: the heaviest face in the line. Hazard bands top and bottom, a large depth/load dial, a status column.

def drill_face(on):
    c = Canvas(fill=STEEL_DARK[3])
    frame(c, STEEL_DARK)
    hazard_stripes(c, 1, 1, 14, 2)
    hazard_stripes(c, 1, 13, 14, 14, phase=2)
    c.hline(1, 14, 3, STEEL_DARK[0]); c.hline(1, 14, 12, STEEL_DARK[1])
    c.hline(0, 15, 15, STEEL_DARK[0])
    # Dial: lit bezel, enamel face, red overload arc at the top-right, needle from the hub
    ring(c, 5.5, 7.5, 2.9, 3.9, STEEL[4], STEEL[3], STEEL[1])
    disc(c, 5.5, 7.5, 2.9, ENAMEL[3])
    for (x, y) in ((7, 5), (8, 6), (8, 7)):
        c.px(x, y, GLOW_RED if on else CALORITE[2])
    for (x, y) in ((3, 6), (4, 5), (3, 9)):
        c.px(x, y, ENAMEL[1])
    if on:
        needle = ((6, 6), (7, 5))
    else:
        needle = ((4, 8), (3, 9))
    for (x, y) in needle:
        c.px(x, y, BLACK)
    c.px(5, 7, BLACK); c.px(6, 8, ENAMEL[1])
    # Status column: depth readout and run lamp
    c.rect(10, 4, 13, 11, STEEL_DARK[0])
    c.rect(11, 5, 12, 8, SCREEN_BG)
    if on:
        for y in (5, 6, 7, 8):
            c.hline(11, 12, y, AMBER if y >= 6 else hexc('8a6514'))
        c.px(11, 10, GLOW_GREEN); c.px(12, 10, hexc('b8f5b0'))
    else:
        c.hline(11, 12, 8, hexc('5c4a1e'))
        c.px(11, 10, GLOW_RED); c.px(12, 10, CALORITE[1])
    c.hline(10, 13, 9, STEEL_DARK[2])
    # Heavy bolts on the plate
    for (x, y) in ((1, 4), (1, 11), (8, 4), (8, 11)):
        rivet(c, x, y, STEEL)
    return c


@sprite('block', 'deep_core_drill_front')
def deep_core_drill_front():
    return drill_face(False)


@sprite('block', 'deep_core_drill_front_on')
def deep_core_drill_front_on():
    return drill_face(True)


@sprite('block', 'deep_core_drill_side')
def deep_core_drill_side():
    c = Canvas(fill=STEEL_DARK[3])
    frame(c, STEEL_DARK)
    hazard_stripes(c, 1, 13, 14, 14, phase=2)
    c.hline(1, 14, 12, STEEL_DARK[1]); c.hline(0, 15, 15, STEEL_DARK[0])
    # Hydraulic ram (the feed cylinder) with chrome rod and armoured hose
    c.cyl_v(3, 5, 1, 9, STEEL, 0.0)
    c.hline(3, 5, 1, STEEL[4]); c.hline(3, 5, 9, STEEL[1])
    c.vline(4, 10, 11, WHITE); c.px(5, 10, STEEL[3])
    for y in range(2, 10):
        c.px(7, y, HAZARD[2] if y % 2 else HAZARD[1])
    c.px(6, 2, HAZARD[2]); c.px(6, 9, HAZARD[1])
    # Louvred motor cooling
    for y in (3, 5, 7, 9):
        c.hline(9, 13, y, STEEL_DARK[0]); c.hline(9, 13, y + 1, STEEL[1])
    c.px(1, 1, STEEL[4]); c.px(14, 1, STEEL[4])
    return c


@sprite('block', 'deep_core_drill_top')
def deep_core_drill_top():
    c = Canvas(fill=STEEL_DARK[3])
    frame(c, STEEL_DARK)
    # Hazard corners on the deck
    for (x0, y0) in ((1, 1), (12, 1), (1, 12), (12, 12)):
        hazard_stripes(c, x0, y0, x0 + 2, y0 + 2)
    # Drive head: big bolted coupling over the bore, gearbox shaft in the middle
    ring(c, 7.5, 7.5, 3.6, 5.2, STEEL[3], STEEL[2], STEEL[1])
    disc(c, 7.5, 7.5, 3.6, STEEL_DARK[1])
    for a in range(0, 360, 60):
        x = 7.5 + math.cos(math.radians(a)) * 4.4
        y = 7.5 + math.sin(math.radians(a)) * 4.4
        c.px(int(round(x)), int(round(y)), STEEL[4])
    disc(c, 7.5, 7.5, 1.8, STEEL[2])
    stamp(c, 6, 6, ["hm..", "m..d", "...d", ".dd."], {'h': STEEL[4], 'm': STEEL[3], 'd': STEEL[1]})
    c.rect(7, 7, 8, 8, STEEL_DARK[0]); c.px(7, 7, SAFETY[3])
    return c


@sprite('block', 'machine_casing')
def machine_casing():
    # Reinforced casing: thick bevelled frame, triangular corner gussets, diamond tread-plate infill.
    c = Canvas(fill=STEEL_DARK[3])
    # Diamond tread plate: sparse raised lugs, alternating '\\' and '/', lit on their upper pixel
    for y in range(3, 13, 3):
        for x in range(3, 13, 3):
            if ((x + y) // 3) % 2 == 0:
                c.px(x, y, STEEL[3]); c.px(x + 1, y + 1, STEEL_DARK[1])
            else:
                c.px(x + 1, y, STEEL[3]); c.px(x, y + 1, STEEL_DARK[1])
    # 2px frame
    c.hline(0, 15, 0, STEEL[3]); c.vline(0, 0, 15, STEEL[3])
    c.hline(1, 14, 1, STEEL[2]); c.vline(1, 1, 14, STEEL[2])
    c.hline(1, 15, 15, STEEL[0]); c.vline(15, 1, 15, STEEL[0])
    c.hline(2, 14, 14, STEEL[1]); c.vline(14, 2, 14, STEEL[1])
    c.hline(2, 13, 2, STEEL_DARK[0]); c.vline(2, 2, 13, STEEL_DARK[0])
    c.hline(3, 13, 13, STEEL[1]); c.vline(13, 3, 13, STEEL[1])
    # Corner gussets with bolts
    for (x, y, dx, dy) in ((2, 2, 1, 1), (13, 2, -1, 1), (2, 13, 1, -1), (13, 13, -1, -1)):
        for i in range(3):
            for j in range(3 - i):
                c.px(x + dx * i, y + dy * j, STEEL[2] if (dx + dy) > 0 else STEEL[1])
        c.px(x, y, STEEL[3])
    for (x, y) in ((2, 2), (12, 2), (2, 12), (12, 12)):
        c.px(x, y, STEEL[4]); c.px(x + 1, y + 1, STEEL_DARK[1])
    # Hazard tab at the middle of each edge (marks it as drill frame, lines up around the ring)
    c.hline(6, 9, 0, YELLOW); c.px(6, 0, BLACK); c.px(9, 0, BLACK)
    c.hline(6, 9, 15, YELLOW); c.px(6, 15, BLACK); c.px(9, 15, BLACK)
    return c


# =============================================================================== combustion turbine
# Gunmetal housing with a bronze-ringed porthole onto a many-bladed rotor and a heat-stained exhaust grille.
# Off: crisp blades and cold slats. Lit: blades smear into rings, orange fire shows behind them and in the slats.

def turbine_face(on):
    c = machine_shell(STEEL_DARK, 3)
    c.hline(1, 14, 14, STEEL_DARK[1]); c.hline(0, 15, 15, STEEL_DARK[0])
    cx, cy = 7, 6
    # Rotor: a lit disc of blades split by eight crisp radial gaps, steel spinner in the middle.
    # Lit: the blades smear into concentric bands and the combustor's fire shows through them.
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > 4.0:
                continue
            if r < 1.1:
                col = (STEEL[3] if dx + dy < 0 else STEEL[1]) if not on else STEEL_DARK[1]
            elif on:
                fire = HEAT[0] if r < 2.2 else HEAT[1] if r < 3.2 else HEAT[2]
                col = blend(STEEL[2], fire, 0.6) if (int(r * 2) % 2 == 0) else blend(STEEL_DARK[1], fire, 0.7)
            elif dx == 0 or dy == 0 or abs(dx) == abs(dy):
                col = STEEL_DARK[0]
            else:
                s_ = dx + dy
                col = STEEL[4] if s_ < -3 else STEEL[3] if s_ < 0 else STEEL[2] if s_ < 3 else STEEL[1]
            c.px(x, y, col)
    c.px(cx, cy, STEEL[4] if not on else HEAT[0])
    ring(c, cx, cy, 4.0, 4.95, COPPER[3], COPPER[2], COPPER[1])
    # Bolts on the ring
    for (x, y) in ((2, 1), (12, 1), (2, 10), (12, 10)):
        c.px(x, y, STEEL[4])
    # Fuel-flow sight on the right
    c.rect(13, 3, 14, 9, STEEL_DARK[0])
    for y in range(4, 9):
        c.px(13, y, (AMBER if y >= 5 else HAZARD[3]) if on else HAZARD[0])
    c.px(14, 4, STEEL_DARK[2])
    # Heat-stained band above the grille
    for x in range(1, 15):
        c.px(x, 11, blend(STEEL_DARK[3], COPPER[1], 0.5 if 4 <= x <= 11 else 0.25))
    # Exhaust grille
    c.rect(2, 12, 13, 14, STEEL_DARK[0])
    for x in range(3, 13, 2):
        c.vline(x, 12, 14, STEEL[1]); c.px(x, 12, STEEL[2])
    for x in range(4, 13, 2):
        c.vline(x, 13, 14, HEAT[2] if on else STEEL_DARK[0])
        c.px(x, 12, HEAT[1] if on else STEEL_DARK[1])
    if on:
        c.px(8, 13, HEAT[0]); c.px(6, 13, HEAT[1])
        c.px(14, 2, GLOW_GREEN)
    else:
        c.px(14, 2, STEEL_DARK[1])
    return c


@sprite('block', 'combustion_turbine_front')
def combustion_turbine_front():
    return turbine_face(False)


@sprite('block', 'combustion_turbine_front_on')
def combustion_turbine_front_on():
    return turbine_face(True)


@sprite('block', 'combustion_turbine_side')
def combustion_turbine_side():
    c = machine_shell(STEEL_DARK, 3)
    c.hline(1, 14, 14, STEEL_DARK[1]); c.hline(0, 15, 15, STEEL_DARK[0])
    # Air intake: tall vertical louvres
    c.rect(2, 2, 8, 10, STEEL_DARK[0])
    for x in range(2, 9, 2):
        c.vline(x, 2, 10, STEEL[2]); c.px(x, 2, STEEL[3]); c.px(x, 10, STEEL[1])
    # Fuel feed (hazard orange = fuel) down the side into the burner can, with a flow sight
    c.cyl_v(11, 12, 1, 11, HAZARD, 0.0)
    c.rect(10, 6, 13, 7, STEEL[2]); c.hline(10, 13, 6, STEEL[3]); c.px(11, 7, AMBER)
    c.rect(10, 11, 13, 13, STEEL[1]); c.hline(10, 13, 11, STEEL[3]); c.px(10, 12, COPPER[3]); c.px(13, 13, STEEL_DARK[0])
    c.px(1, 13, STEEL[3]); c.px(8, 13, STEEL[3])
    return c


@sprite('block', 'combustion_turbine_top')
def combustion_turbine_top():
    c = Canvas(fill=STEEL_DARK[3])
    frame(c, STEEL_DARK)
    # Exhaust stack seen from above: heat-blued collar, sooty throat, cross bars
    ring(c, 7.5, 7.5, 4.0, 5.6, COPPER[3], COPPER[2], COPPER[1])
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if d <= 4.0:
                c.px(x, y, blend(CHAR, BLACK, min(1.0, 1.2 - d / 4.0)))
    c.hline(4, 11, 7, STEEL[1]); c.hline(4, 11, 8, STEEL_DARK[0]); c.vline(7, 4, 11, STEEL[1]); c.vline(8, 4, 11, STEEL_DARK[0])
    c.px(7, 7, STEEL[3])
    # Soot streaks on the deck
    for (x, y) in ((13, 4), (13, 5), (12, 12), (2, 11), (3, 3)):
        c.px(x, y, blend(c.get(x, y), CHAR, 0.6))
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, STEEL[3])
    return c


# =============================================================================== items

@sprite('item', 'drill_head')
def drill_head():
    c = Canvas()
    # Threaded shank and safety-yellow coupling collar, narrower than the bit so it never reads as a sword hilt
    for y in (0, 1):
        c.cyl_row(6, 9, y, STEEL_DARK if y == 0 else STEEL, 0.25)
    c.cyl_h(5, 10, 2, 3, SAFETY, 0.0); c.px(5, 2, SAFETY[4]); c.px(10, 3, SAFETY[0])
    # Fat conical bit with spiral flutes: steel cone shaded from the left, flutes as dark diagonal grooves with a lit
    # lip, carbide teeth (white) where each flute meets the edge
    half = {4: 6, 5: 6, 6: 5, 7: 5, 8: 4, 9: 4, 10: 3, 11: 2, 12: 2, 13: 1, 14: 1}
    for y, hw in half.items():
        x0, x1 = 8 - hw, 7 + hw
        c.cyl_row(x0, x1, y, STEEL, 0.25)
        for x in range(x0, x1 + 1):
            k = (x + y) % 4
            if k == 0:
                c.px(x, y, STEEL_DARK[1])
            elif k == 1 and x > x0:
                c.px(x, y, blend(c.get(x, y), WHITE, 0.25))
        if (x0 + y) % 4 == 0:
            c.px(x0, y, WHITE)
        if (x1 + y) % 4 == 0:
            c.px(x1, y, STEEL[4])
    c.hline(2, 13, 4, STEEL[3]); c.px(2, 4, STEEL[4]); c.hline(11, 13, 4, STEEL[2])
    c.px(7, 15, WHITE); c.px(8, 15, STEEL[3])
    c.outline(STEEL[0])
    return c


@sprite('item', 'graphite')
def graphite():
    c = Canvas()
    # Three thin, irregular flakes stacked and offset (bottom first). Each: a lustrous top face shaded from the
    # top-left with a metallic sheen streak, a dark cleavage edge below, and a shadow cast onto the flake beneath.
    flakes = [(8.0, 11.4, 6.6, 2.0, 1), (6.4, 7.2, 5.4, 1.8, 2), (9.4, 3.0, 4.4, 1.6, 3)]
    for (cx, cy, rx, ry, seed) in flakes:
        top = set()
        for y in range(16):
            for x in range(16):
                jag = 0.12 * (((x * 7 + y * 13 + seed * 5) % 5) - 2) / 2
                if ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0 + jag:
                    top.add((x, y))
        # shadow cast by this flake onto the one below
        for (x, y) in top:
            dy = 3
            if (x + 1, y + dy) not in top and c.opaque(x + 1, y + dy):
                c.px(x + 1, y + dy, blend(c.get(x + 1, y + dy), GRAPHITE[0], 0.5))
        # cleavage edge: one pixel of dark edge under the face
        for (x, y) in top:
            if (x, y + 1) not in top:
                c.px(x, y + 1, GRAPHITE[1])
                if (x, y + 2) not in top:
                    c.px(x, y + 2, GRAPHITE[0] if x > cx else GRAPHITE[1])
        for (x, y) in top:
            light = -(x - cx) / rx * 0.6 - (y - cy) / ry * 0.6
            c.px(x, y, GRAPHITE[3] if light > 0.15 else GRAPHITE[2])
            if (x - 1, y) not in top or (x, y - 1) not in top:
                if x <= cx:
                    c.px(x, y, GRAPHITE[4] if (x, y - 1) not in top and x < cx - 1 else GRAPHITE[3])
        # sheen streak running along the face
        for i in range(-2, 3):
            x, y = int(cx) + i - 1, int(round(cy)) - (1 if i < 0 else 0)
            if (x, y) in top:
                c.px(x, y, GRAPHITE[4] if i < 1 else GRAPHITE[3])
    c.outline(GRAPHITE[0], hexc('050506'))
    return c


@sprite('item', 'polymer_sheet')
def polymer_sheet():
    c = Canvas()
    # Two sheets of amber polyimide film, the front one with its top-right corner folded down. Single film is drawn
    # semi-transparent (items render translucent) and the back sheet shows through the front one as a darker area;
    # the doubled flap is opaque and lighter (its back catches the light). Diagonal sheen bands read as film.
    def film(col, a=205):
        return col[:3] + (a,)
    back = set()
    for y in range(4, 15):
        for x in range(4, 15):
            back.add((x, y))
            col = KAPTON[1] if (x == 14 or y == 14) else KAPTON[2]
            c.px(x, y, film(col, 225))
    for y in range(1, 13):
        for x in range(1, 13):
            if x - y > 5:          # the corner that was folded away
                continue
            band = (x + y) % 8 in (0, 1)
            col = KAPTON[3] if band else KAPTON[2]
            if x == 1 or y == 1:
                col = KAPTON[4] if band else KAPTON[3]
            if (x, y) in back:     # two layers: darker, nearly opaque
                c.px(x, y, film(blend(col, KAPTON[1], 0.45), 245))
            else:
                c.px(x, y, film(col))
    # Folded flap: triangle under the crease x - y = 5, opaque and light
    for y in range(2, 7):
        for x in range(7, 7 + (y - 1)):
            c.px(x, y, KAPTON[4] if x == 7 + (y - 2) else KAPTON[3])
    for i in range(6):
        c.px(7 + i, 1 + i, WHITE[:3] + (255,) if i == 0 else KAPTON[4])   # crease
    c.hline(7, 11, 7, film(KAPTON[1], 255))     # shadow under the flap
    c.px(3, 3, film(WHITE, 230)); c.px(4, 3, film(KAPTON[4], 230))
    c.outline(KAPTON[0])
    return c


@sprite('item', 'etched_circuit_board')
def etched_circuit_board():
    c = Canvas()
    # Board with a lit top/left edge and a dark bottom/right edge
    c.rect(1, 2, 14, 12, PCB[2])
    c.hline(1, 14, 2, PCB[3]); c.vline(1, 2, 12, PCB[3]); c.hline(1, 14, 12, PCB[1]); c.vline(14, 3, 12, PCB[1])
    # Gold edge connector fingers hanging below
    for x in range(3, 13, 2):
        c.vline(x, 13, 14, GOLD[3]); c.px(x, 14, GOLD[2])
    # Mounting holes
    for (x, y) in ((2, 3), (13, 3)):
        c.px(x, y, PCB[0])
    # Etched gold traces running to the fingers and to the chip pins
    trace = GOLD[3]
    for (x0, x1, y) in ((3, 5, 5), (10, 12, 5), (3, 5, 9), (10, 12, 9)):
        c.hline(x0, x1, y, trace)
    for x in (3, 5, 11):
        c.vline(x, 9, 12, trace)
    c.vline(9, 10, 12, trace); c.px(10, 9, trace)
    c.vline(7, 10, 12, GOLD[2])
    c.vline(12, 5, 8, GOLD[2]); c.vline(3, 5, 8, GOLD[2])
    for (x, y) in ((3, 5), (12, 5), (12, 8), (3, 8)):
        c.px(x, y, GOLD[4])
    # Black chip with silver pins and a pin-1 dot
    c.rect(6, 4, 9, 8, BLACK)
    c.hline(6, 9, 4, STEEL_DARK[2])
    for y in (5, 7):
        c.px(5, y, STEEL[3]); c.px(10, y, STEEL[3])
    c.px(6, 5, STEEL[2])
    # A small capacitor and a status LED
    c.px(12, 10, STEEL[3]); c.px(12, 11, STEEL[1]); c.px(4, 3, GLOW_GREEN)
    c.outline(PCB[0])
    return c


@sprite('item', 'zero_g_crystal')
def zero_g_crystal():
    c = Canvas()
    # Perfectly symmetric elongated bipyramid: facets lit top-left, inner glint, two orbiting motes (grown in zero-g).
    rows = {1: (7, 8), 2: (6, 9), 3: (6, 9), 4: (5, 10), 5: (5, 10), 6: (4, 11), 7: (4, 11),
            8: (4, 11), 9: (4, 11), 10: (5, 10), 11: (5, 10), 12: (6, 9), 13: (6, 9), 14: (7, 8)}
    for y, (x0, x1) in rows.items():
        for x in range(x0, x1 + 1):
            upper = y <= 7
            left = x <= 7
            if upper and left:
                col = VIOLET[3]
            elif upper:
                col = VIOLET[2]
            elif left:
                col = VIOLET[2]
            else:
                col = VIOLET[1]
            c.px(x, y, col)
    # Facet edges: the girdle and the vertical crest
    c.hline(4, 11, 7, VIOLET[3]); c.hline(4, 7, 7, VIOLET[4])
    c.hline(4, 11, 8, VIOLET[1]); c.px(4, 8, VIOLET[2])
    for y in range(2, 7):
        c.px(7, y, VIOLET[4])
    for y in range(9, 14):
        c.px(8, y, VIOLET[0])
    c.px(7, 1, WHITE); c.px(6, 3, VIOLET[4]); c.px(5, 5, VIOLET[4])
    # Inner glint
    c.px(9, 10, VIOLET[3]); c.px(6, 10, VIOLET[3])
    c.outline(VIOLET[0])
    # Floating motes
    c.px(1, 4, VIOLET[3]); c.px(14, 11, VIOLET[4]); c.px(13, 2, VIOLET[2])
    return c


# =============================================================================== preview sheet

MACHINES = ['electrolyzer', 'chemical_reactor', 'deep_core_drill', 'combustion_turbine']


def iso_cube(draw, faces, ox, oy, s=5, offset=(0, 0, 0)):
    """North-west-above isometric cube (top, north = front, west = side), same projection as the contact sheet."""
    cos30 = math.cos(math.radians(30))
    dx, dy, dz = offset

    def project(x, y, z):
        x, y, z = x + dx, y + dy, z + dz
        return (ox + (z - x) * s * cos30, oy - (x + z) * s * 0.5 - y * s)

    planes = {
        'up': (lambda u, v: (u, 16, v), 1.0),
        'north': (lambda u, v: (16 - u, 16 - v, 0), 0.82),
        'west': (lambda u, v: (0, 16 - v, u), 0.64),
    }
    for face in ('west', 'north', 'up'):
        tex = faces.get(face)
        if tex is None:
            continue
        point, shade = planes[face]
        for tv in range(16):
            for tu in range(16):
                col = tex.getpixel((tu, tv))
                if col[3] == 0:
                    continue
                pts = [project(*point(a, b)) for (a, b) in ((tu, tv), (tu + 1, tv), (tu + 1, tv + 1), (tu, tv + 1))]
                draw.polygon(pts, fill=tuple(int(ch * shade) for ch in col[:3]) + (255,))


def checker(draw, x, y, scale):
    for cy in range(16):
        for cx in range(16):
            col = (52, 58, 66, 255) if (cx + cy) % 2 == 0 else (44, 49, 56, 255)
            draw.rectangle([x + cx * scale, y + cy * scale, x + (cx + 1) * scale - 1, y + (cy + 1) * scale - 1], fill=col)


def build_preview(images):
    scale, pad, label_h = 8, 12, 14
    cols = 8
    cell_w = 16 * scale + pad * 2 + 28
    cell_h = 16 * scale + pad * 2 + label_h
    rows = (len(images) + cols - 1) // cols
    strip_h = 90
    iso_h = 230
    width = cols * cell_w
    height = 40 + rows * cell_h + strip_h + iso_h
    sheet = Image.new('RGBA', (width, height), (24, 28, 34, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 12), 'Starbound Frontier - Stage 3 preview: 8x (nearest) with 1x inset; 1x/2x strip; lit and unlit cubes',
              fill=(200, 215, 225, 255))
    by_name = {}
    for i, (kind, name, img) in enumerate(images):
        by_name[name] = img
        x = (i % cols) * cell_w + pad
        y = (i // cols) * cell_h + pad + 40
        checker(draw, x, y, scale)
        sheet.alpha_composite(img.resize((16 * scale, 16 * scale), Image.NEAREST), (x, y))
        # 1x insets beside the tile: on the GUI slot grey and on dark
        ix = x + 16 * scale + 6
        draw.rectangle([ix, y, ix + 19, y + 19], fill=(139, 139, 139, 255))
        sheet.alpha_composite(img, (ix + 2, y + 2))
        draw.rectangle([ix, y + 22, ix + 19, y + 41], fill=(14, 16, 20, 255))
        sheet.alpha_composite(img, (ix + 2, y + 24))
        draw.text((x, y + 16 * scale + 3), f'{kind}/{name}', fill=(170, 190, 205, 255))

    # Actual-size strip (1x on top, 2x below), on the game's GUI slot grey and on dark
    top = 40 + rows * cell_h
    draw.text((pad, top), 'actual size (1x) and 2x', fill=(200, 215, 225, 255))
    sheet.paste((139, 139, 139, 255), (pad, top + 16, width - pad, top + 40))
    for i, (kind, name, img) in enumerate(images):
        x = pad + 4 + i * 22
        sheet.alpha_composite(img, (x, top + 20))
        sheet.alpha_composite(img.resize((32, 32), Image.NEAREST), (pad + 4 + i * 36, top + 46))

    # Isometric cubes: each machine unlit then lit; the drill as a formed 3x3 ring of casing around the controller
    base = top + strip_h + iso_h - 40
    draw.text((pad, top + strip_h + 4), 'Machines (north face = front): unlit / lit; deep core drill formed in its 3x3 casing ring',
              fill=(200, 215, 225, 255))
    x = 70
    for m in MACHINES:
        for on in (False, True):
            faces = {'up': by_name[m + '_top'], 'north': by_name[m + ('_front_on' if on else '_front')],
                     'west': by_name[m + '_side']}
            iso_cube(draw, faces, x, base, s=4)
            draw.text((x - 50, base + 12), m if not on else '(lit)', fill=(170, 190, 205, 255))
            x += 128
    casing = by_name['machine_casing']
    ring_x = x + 80
    order = [(gx, gz) for gx in (1, 0, -1) for gz in (1, 0, -1)]
    order.sort(key=lambda p: -(p[0] + p[1]))
    for gx, gz in order:
        if (gx, gz) == (0, 0):
            faces = {'up': by_name['deep_core_drill_top'], 'north': by_name['deep_core_drill_front_on'],
                     'west': by_name['deep_core_drill_side']}
        else:
            faces = {'up': casing, 'north': casing, 'west': casing}
        iso_cube(draw, faces, ring_x, base - 30, s=2.4, offset=(gx * 16, 0, gz * 16))
    draw.text((ring_x - 50, base + 12), 'formed drill (3x3 ring)', fill=(170, 190, 205, 255))
    return sheet


def main():
    os.makedirs(os.path.join(TEX, 'item'), exist_ok=True)
    os.makedirs(os.path.join(TEX, 'block'), exist_ok=True)
    images = []
    for (kind, name), fn in SPRITES.items():
        canvas = fn()
        canvas.save(os.path.join(TEX, kind, name + '.png'))
        images.append((kind, name, canvas.image()))
    sheet = build_preview(images)
    sheet.save(PREVIEW)
    print(f'wrote {len(images)} textures + {os.path.relpath(PREVIEW, ROOT)}')


if __name__ == '__main__':
    main()
