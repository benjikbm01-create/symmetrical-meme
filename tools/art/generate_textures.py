"""Generates every Starbound Frontier texture plus a review contact sheet.

Run:  python3 tools/art/generate_textures.py
Writes PNGs into src/main/resources/assets/starbound_frontier/textures/ and docs/art/contact_sheet.png.

Each sprite below is drawn deliberately: silhouette first, then material shading, then hand-placed details.
"""
import os
import sys
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from pixelkit import *  # noqa: E402,F401,F403

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
TEX = os.path.join(ROOT, 'src/main/resources/assets/starbound_frontier/textures')
os.makedirs(os.path.join(TEX, 'item'), exist_ok=True)
os.makedirs(os.path.join(TEX, 'block'), exist_ok=True)
os.makedirs(os.path.join(ROOT, 'docs/art'), exist_ok=True)

SPRITES = {}


def sprite(kind, name):
    def deco(fn):
        SPRITES[(kind, name)] = fn
        return fn
    return deco


# =============================================================================== items

@sprite('item', 'vacuum_engine')
def vacuum_engine():
    c = Canvas()
    # Turbopump housing
    c.cyl_v(5, 10, 1, 3, STEEL)
    c.hline(5, 10, 1, STEEL[3])
    c.px(6, 2, STEEL[4])
    # Feed line curling from the pump into the nozzle manifold
    c.px(11, 2, STEEL[2]); c.px(12, 2, STEEL[2]); c.vline(12, 3, 6, STEEL_DARK[3]); c.px(11, 6, STEEL_DARK[3])
    # Throat collar and the heat-soaked throat
    c.cyl_row(6, 9, 4, STEEL_DARK)
    c.cyl_row(7, 8, 5, [None, HEAT[2], HEAT[1], HEAT[0], HEAT[0]])
    c.px(6, 5, STEEL_DARK[2]); c.px(9, 5, STEEL_DARK[1])
    # Bell: narrow neck that flares hard toward the exit (a real bell curve), ostrum alloy with
    # heat discolouration only near the throat and regenerative cooling channels running down it.
    rows = {6: (6, 9), 7: (6, 9), 8: (5, 10), 9: (5, 10), 10: (4, 11), 11: (3, 12), 12: (2, 13), 13: (1, 14)}
    for y, (x0, x1) in rows.items():
        c.cyl_row(x0, x1, y, OSTRUM, 0.22)
        heat = {6: 0.45, 7: 0.22}.get(y, 0.0)
        for x in range(x0, x1 + 1):
            base = c.get(x, y)
            if heat > 0:
                c.px(x, y, blend(base, HEAT[2], heat))
            if y >= 8 and (x - x0) % 2 == 1 and x not in (x0, x1):
                c.px(x, y, blend(c.get(x, y), OSTRUM[1], 0.4))
    # Exit lip: bright rolled rim with a dark underside
    c.hline(1, 14, 14, OSTRUM[2]); c.hline(1, 6, 14, OSTRUM[3]); c.px(2, 14, OSTRUM[4]); c.px(3, 14, OSTRUM[4]); c.hline(12, 14, 14, OSTRUM[1])
    c.outline(OSTRUM[0])
    return c


@sprite('item', 'heavy_lift_engine')
def heavy_lift_engine():
    c = Canvas()
    # Propellant inlet
    c.cyl_v(6, 9, 1, 2, STEEL)
    c.hline(5, 10, 2, STEEL_DARK[2])
    # Thrust plate (desh), lit from above, with rivets
    c.cyl_h(1, 14, 3, 6, DESH, 0.25)
    for x in (2, 5, 10, 13):
        c.px(x, 4, DESH[4])
        c.px(x, 5, DESH[1])
    # Three stubby high-thrust nozzles: copper-hot throats, dark steel bells, bright exit rims
    for cx in (1, 6, 11):
        c.cyl_row(cx + 1, cx + 2, 7, COPPER)
        c.cyl_row(cx + 1, cx + 2, 8, [None, HEAT[3], HEAT[2], HEAT[1], HEAT[0]])
        c.cyl_row(cx + 1, cx + 2, 9, STEEL_DARK, 0.3)
        for y in range(10, 13):
            c.cyl_row(cx, cx + 3, y, STEEL_DARK, 0.3)
        c.hline(cx, cx + 3, 13, COPPER[3])
        c.px(cx, 13, COPPER[4])
    c.outline(DESH[0])
    return c


@sprite('item', 'auxiliary_fuel_tank')
def auxiliary_fuel_tank():
    c = Canvas()
    # Capsule body
    c.cyl_h(2, 13, 5, 11, HAZARD, 0.25)
    c.cyl_h(1, 14, 6, 10, HAZARD, 0.2)
    # Steel end caps and two clamping bands
    for x in (1, 2, 13, 14):
        for y in range(5, 12):
            if c.opaque(x, y):
                c.px(x, y, STEEL[min(4, max(1, 4 - (y - 5) // 2))])
    for x in (5, 10):
        c.cyl_h(x, x, 5, 11, STEEL_DARK, 0.25)
    # Stencil plate
    c.rect(6, 7, 9, 8, hexc('e9dcc2'))
    c.hline(6, 9, 9, HAZARD[1])
    c.px(7, 7, BLACK); c.px(8, 8, BLACK)
    # Valve and red hand-wheel
    c.rect(7, 3, 8, 4, STEEL[2]); c.px(7, 3, STEEL[3])
    c.hline(6, 9, 2, CALORITE[3]); c.px(6, 2, CALORITE[4]); c.px(9, 2, CALORITE[2])
    # Mounting feet
    c.rect(3, 12, 4, 12, STEEL_DARK[2]); c.rect(11, 12, 12, 12, STEEL_DARK[2])
    c.outline(HAZARD[0])
    return c


@sprite('item', 'orbital_cryotank')
def orbital_cryotank():
    c = Canvas()
    shape = {1: (5, 10), 2: (4, 11)}
    for y in range(3, 13):
        shape[y] = (3, 12)
    shape[13] = (4, 11)
    shape[14] = (5, 10)
    for y, (x0, x1) in shape.items():
        c.cyl_row(x0, x1, y, CRYO, 0.27)
    # Calorite support ring, wider than the tank
    for y in (7, 8):
        c.cyl_row(2, 13, y, CALORITE, 0.25)
    c.hline(2, 13, 9, CRYO[1])
    # Frost bloom on the cold shell
    for (x, y, a) in ((4, 4, 0.8), (5, 3, 0.5), (6, 5, 0.35), (4, 11, 0.6), (5, 12, 0.4), (10, 4, 0.3), (9, 12, 0.3)):
        c.px(x, y, blend(c.get(x, y), WHITE, a))
    # Vent valve and gauge
    c.rect(7, 0, 8, 0, STEEL[3])
    c.rect(9, 10, 10, 11, STEEL_DARK[1]); c.px(9, 10, GLOW_CYAN)
    c.outline(CRYO[0])
    return c


@sprite('item', 'lattice_truss_frame')
def lattice_truss_frame():
    c = Canvas()
    # Diagonal lattice members (drawn first so chords sit on top)
    for i in range(3, 13):
        c.px(i, i, STEEL[3]); c.px(i, i + 1, STEEL[1])
        c.px(15 - i, i, STEEL[3]); c.px(15 - i, i + 1, STEEL[1])
    # Chords
    c.cyl_h(1, 14, 1, 2, STEEL, 0.0)
    c.cyl_h(1, 14, 13, 14, STEEL_DARK, 0.0)
    c.cyl_v(1, 2, 1, 14, STEEL, 0.0)
    c.cyl_v(13, 14, 1, 14, STEEL_DARK, 0.0)
    c.hline(1, 14, 1, STEEL[4]); c.vline(1, 1, 13, STEEL[4])
    # Ostrum gusset plates at the corners, desh node plate in the middle
    for (x, y) in ((1, 1), (13, 1), (1, 13), (13, 13)):
        c.rect(x, y, x + 1, y + 1, OSTRUM[2]); c.px(x, y, OSTRUM[4])
    c.rect(7, 7, 8, 8, DESH[3]); c.px(7, 7, DESH[4]); c.px(8, 8, DESH[1])
    c.outline(STEEL[0])
    return c


@sprite('item', 'emergency_beacon')
def emergency_beacon():
    c = Canvas()
    # Antenna
    c.vline(12, 1, 7, STEEL[3]); c.px(12, 0, GLOW_RED)
    # Body
    c.cyl_v(4, 11, 7, 14, STEEL, 0.25)
    c.hline(4, 11, 7, STEEL[4])
    # Hazard band
    for x in range(4, 12):
        for y in (9, 10):
            c.px(x, y, YELLOW if (x + y) % 4 < 2 else BLACK)
    # Status screen and grip
    c.rect(6, 12, 9, 13, STEEL_DARK[1]); c.px(6, 12, GLOW_GREEN); c.px(7, 12, GLOW_GREEN)
    c.hline(4, 11, 14, STEEL_DARK[2])
    # Red dome light with a hot highlight
    c.hline(6, 9, 3, GLOW_RED)
    c.rect(5, 4, 10, 6, CALORITE[3])
    c.rect(6, 4, 9, 5, GLOW_RED)
    c.px(6, 4, GLOW_RED_HL); c.px(7, 3, GLOW_RED_HL)
    c.hline(5, 10, 6, CALORITE[2])
    c.outline(STEEL[0])
    return c


# =============================================================================== blocks

def hazard_stripes(c, x0, y0, x1, y1, phase=0):
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            c.px(x, y, YELLOW if (x + y + phase) % 4 < 2 else BLACK)


@sprite('block', 'fuel_depot_tank_side')
def fuel_depot_tank_side():
    # The tank faces sample columns 2..13, rows 1..13 (exactly 12x13, the model's tank size).
    c = Canvas(fill=HAZARD[2])
    c.cyl_v(0, 15, 0, 15, HAZARD, 0.25)
    c.cyl_v(2, 13, 0, 15, HAZARD, 0.25)
    for y in (2, 11, 12):
        c.cyl_row(2, 13, y, STEEL, 0.25)
    for x in range(3, 13, 3):
        c.px(x, 2, STEEL[4]); c.px(x, 12, STEEL[4])
    c.hline(2, 13, 3, HAZARD[1]); c.hline(2, 13, 13, HAZARD[0])
    # Stencilled hazard placard
    c.rect(5, 5, 10, 9, BLACK)
    hazard_stripes(c, 6, 6, 9, 8)
    # Level sight-glass on the right
    c.vline(12, 4, 10, STEEL_DARK[1]); c.vline(12, 7, 10, HAZARD[4])
    return c


@sprite('block', 'fuel_depot_top')
def fuel_depot_top():
    c = Canvas(fill=STEEL[2])
    # Tank top (cols/rows 2..13): steel dome with orange shell ring
    c.rect(2, 2, 13, 13, HAZARD[2])
    c.rect(3, 3, 12, 12, STEEL[2])
    c.hline(3, 12, 3, STEEL[3]); c.vline(3, 3, 12, STEEL[3]); c.hline(3, 12, 12, STEEL[1]); c.vline(12, 3, 12, STEEL[1])
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.px(x, y, STEEL[4])
    # Filler cap region (cols/rows 5..10), sampled by the cap element
    c.rect(5, 5, 10, 10, STEEL_DARK[2])
    c.hline(5, 10, 5, STEEL[3]); c.vline(5, 5, 10, STEEL[3])
    c.rect(7, 7, 8, 8, CALORITE[3]); c.px(7, 7, CALORITE[4])
    return c


@sprite('block', 'fuel_depot_skid')
def fuel_depot_skid():
    c = Canvas(fill=STEEL_DARK[2])
    # Deck grating
    for y in range(16):
        for x in range(16):
            if (x % 3 == 0) or (y % 3 == 0):
                c.px(x, y, STEEL_DARK[3])
    # Hazard edging all round (rows 14-15 also serve as the skid's side faces)
    hazard_stripes(c, 0, 0, 15, 0)
    hazard_stripes(c, 0, 15, 15, 15)
    hazard_stripes(c, 0, 0, 0, 15)
    hazard_stripes(c, 15, 0, 15, 15)
    c.hline(0, 15, 14, STEEL[1])
    return c


@sprite('block', 'shipyard_console_screen')
def shipyard_console_screen():
    # Front of the upper housing samples rows 4..11, cols 1..14.
    c = Canvas(fill=STEEL[2])
    c.rect(1, 4, 14, 11, STEEL_DARK[1])
    c.rect(2, 5, 13, 10, hexc('07131d'))
    # Orbit schematic: planet, orbit ellipse, ship marker
    for (x, y) in ((4, 6), (5, 5), (6, 5), (7, 5), (8, 5), (9, 6), (9, 8), (8, 9), (7, 9), (6, 9), (5, 9), (4, 8)):
        c.px(x, y, GLOW_CYAN_DIM)
    c.px(3, 7, GLOW_CYAN_DIM); c.px(10, 7, GLOW_CYAN_DIM)
    c.rect(6, 7, 7, 7, hexc('3d7dd8')); c.px(6, 6, hexc('3d7dd8')); c.px(7, 8, hexc('2a5ea8'))
    c.px(9, 6, GLOW_CYAN)
    # Readout bars
    c.hline(11, 12, 6, GLOW_GREEN); c.hline(11, 13, 8, hexc('f2b33d')); c.px(11, 9, GLOW_CYAN)
    # Bezel highlight
    c.hline(1, 14, 4, STEEL[3]); c.hline(1, 14, 11, STEEL_DARK[0])
    return c


@sprite('block', 'shipyard_console_keys')
def shipyard_console_keys():
    c = Canvas(fill=STEEL[2])
    c.rect(1, 1, 14, 14, STEEL[2])
    # Keyboard strip (rows 2..6 are visible in front of the screen housing)
    c.rect(2, 2, 13, 6, STEEL_DARK[1])
    keys = [STEEL[3], STEEL[3], STEEL[3], hexc('f2b33d'), STEEL[3], STEEL[3]]
    for row in (3, 5):
        for i, x in enumerate(range(3, 13, 2)):
            col = keys[(i + row) % len(keys)]
            c.px(x, row, col)
    c.px(12, 3, GLOW_RED); c.px(12, 5, GLOW_GREEN)
    c.hline(1, 14, 1, STEEL[3]); c.vline(1, 1, 14, STEEL[3])
    return c


@sprite('block', 'shipyard_console_front')
def shipyard_console_front():
    c = Canvas(fill=STEEL[2])
    # Lower front samples rows 8..15, cols 1..14
    c.rect(1, 8, 14, 15, STEEL[2])
    c.hline(1, 14, 8, STEEL[3])
    for y in (10, 12):
        c.hline(3, 9, y, STEEL_DARK[1])
        c.hline(3, 9, y + 1, STEEL[3])
    c.rect(11, 10, 13, 12, STEEL_DARK[1]); c.px(12, 11, GLOW_CYAN)
    hazard_stripes(c, 1, 14, 14, 15)
    return c


@sprite('block', 'shipyard_console_side')
def shipyard_console_side():
    c = Canvas(fill=STEEL[2])
    for y in range(16):
        c.px(0, y, STEEL[3]); c.px(15, y, STEEL[1])
    c.hline(0, 15, 8, STEEL_DARK[2])
    c.hline(0, 15, 9, STEEL[3])
    # Panel seams and screws
    c.vline(7, 0, 7, STEEL[1]); c.vline(8, 0, 7, STEEL[3])
    for (x, y) in ((2, 2), (13, 2), (2, 13), (13, 13), (5, 11), (10, 11)):
        c.px(x, y, STEEL[4]); c.px(x + 1, y + 1, STEEL[1])
    # Cooling louvres
    for y in (11, 13):
        c.hline(4, 11, y, STEEL_DARK[1])
    c.px(12, 5, GLOW_CYAN)
    hazard_stripes(c, 0, 15, 15, 15)
    return c


@sprite('block', 'shipyard_console_top')
def shipyard_console_top():
    c = Canvas(fill=STEEL[2])
    c.hline(0, 15, 0, STEEL[3]); c.vline(0, 0, 15, STEEL[3])
    c.hline(0, 15, 15, STEEL[1]); c.vline(15, 0, 15, STEEL[1])
    for x in range(2, 15, 4):
        c.vline(x, 8, 14, STEEL[1])
    for (x, y) in ((2, 8), (13, 8), (2, 14), (13, 14)):
        c.px(x, y, STEEL[4])
    return c


# =============================================================================== Stage 2 items

@sprite('item', 'cryogenic_engine')
def cryogenic_engine():
    c = Canvas()
    # Low LOX injector dome, frosted where the propellant is coldest
    for y, (x0, x1) in {1: (6, 9), 2: (5, 10), 3: (4, 11), 4: (4, 11)}.items():
        c.cyl_row(x0, x1, y, CRYO, 0.3)
    for (x, y, a) in ((6, 1, 0.7), (5, 2, 0.8), (6, 2, 0.4), (4, 3, 0.6), (5, 4, 0.3), (9, 2, 0.25)):
        c.px(x, y, blend(c.get(x, y), WHITE, a))
    # Frosted feed lines dropping from the dome into the collar
    c.px(3, 3, ICE[3]); c.px(2, 4, ICE[4]); c.px(12, 3, ICE[2]); c.px(13, 4, ICE[1])
    # Desh thrust collar: the widest band, warm against the cold metal, with rivets
    c.cyl_h(2, 13, 5, 6, DESH, 0.0)
    for x in (4, 7, 10):
        c.px(x, 5, DESH[4]); c.px(x, 6, DESH[1])
    # Icicles hanging under the collar
    c.px(3, 7, ICE[4]); c.px(3, 8, ICE[3]); c.px(12, 7, ICE[2])
    # Throat
    c.cyl_row(6, 9, 7, STEEL_DARK, 0.3)
    # Straight conical bell in frosted cryogenic metal with two stiffening rings
    for y, (x0, x1) in {8: (5, 10), 9: (5, 10), 10: (4, 11), 11: (4, 11), 12: (3, 12), 13: (3, 12)}.items():
        c.cyl_row(x0, x1, y, ICE, 0.25)
    for y in (9, 12):
        for x in range(16):
            if c.opaque(x, y):
                c.px(x, y, blend(c.get(x, y), CRYO[2], 0.5))
    # Exit rim with a cold blue lip
    c.hline(2, 13, 14, CRYO[2]); c.hline(2, 6, 14, CRYO[3]); c.px(3, 14, CRYO[4]); c.hline(11, 13, 14, CRYO[1])
    c.outline(CRYO[0])
    return c


@sprite('item', 'cargo_module')
def cargo_module():
    c = Canvas()
    # Lifting eyes on top
    c.px(3, 1, STEEL[3]); c.px(12, 1, STEEL[2])
    # Steel frame: lit left post and top rail, shadowed right post and sill
    c.rect(1, 2, 14, 14, STEEL_DARK[2])
    c.cyl_v(1, 2, 2, 14, STEEL, 0.0)
    c.cyl_v(13, 14, 2, 14, STEEL_DARK, 0.0)
    c.hline(1, 14, 2, STEEL[3]); c.hline(2, 13, 3, STEEL[1])
    # Two olive doors with a centre seam
    for x0, x1 in ((3, 7), (8, 12)):
        bevel(c, x0, 4, x1, 11, CARGO)
    c.vline(7, 4, 11, CARGO[0]); c.vline(8, 4, 11, CARGO[3])
    # Locking bars and handles
    for x in (5, 10):
        c.vline(x, 4, 11, STEEL[3]); c.px(x, 4, STEEL[4]); c.px(x, 11, STEEL[1])
    c.px(6, 7, STEEL[4]); c.px(9, 7, STEEL[4]); c.px(6, 8, STEEL[1]); c.px(9, 8, STEEL[1])
    # Hazard band across the sill
    hazard_stripes(c, 3, 12, 12, 13)
    # Corner castings
    for (x, y) in ((1, 2), (13, 2), (1, 13), (13, 13)):
        c.rect(x, y, x + 1, y + 1, STEEL_DARK[1]); c.px(x, y, STEEL[3])
    c.hline(1, 14, 14, STEEL_DARK[1])
    c.outline(STEEL[0])
    return c


@sprite('item', 'battery_bank')
def battery_bank():
    c = Canvas()
    # Copper bus bar linking the terminals
    c.hline(2, 13, 2, COPPER[2]); c.hline(2, 13, 1, COPPER[3]); c.px(2, 1, COPPER[4])
    for x0 in (1, 6, 11):
        # Terminal posts
        c.px(x0 + 1, 3, COPPER[1]); c.px(x0 + 2, 3, COPPER[1])
        # Cell body: dark cylinder with a lit cap
        c.cyl_v(x0, x0 + 3, 4, 12, STEEL_DARK, 0.3)
        c.hline(x0, x0 + 3, 4, STEEL[3]); c.px(x0 + 1, 4, STEEL[4])
        # Charge meter
        c.vline(x0 + 2, 6, 10, hexc('0c1a10'))
    # Charge levels: full, full, three quarters
    for x0, lit in ((1, 5), (6, 5), (11, 3)):
        for i in range(5):
            y = 10 - i
            c.px(x0 + 2, y, GLOW_GREEN if i < lit else GLOW_GREEN_DIM)
        if lit == 5:
            c.px(x0 + 2, 6, hexc('b8f5b0'))  # full cells get a bright top LED
    # Frame between the cells
    c.vline(5, 5, 12, STEEL_DARK[1]); c.vline(10, 5, 12, STEEL_DARK[1])
    # Strapping band and base tray
    c.hline(1, 14, 11, STEEL[2]); c.hline(1, 14, 12, STEEL[1])
    c.rect(1, 13, 14, 14, STEEL_DARK[2]); c.hline(1, 14, 13, STEEL[3]); c.hline(1, 14, 14, STEEL_DARK[1])
    c.outline(STEEL_DARK[0])
    return c


@sprite('item', 'solar_array')
def solar_array():
    c = Canvas()

    def panel(x0, y0, x1, y1):
        c.rect(x0, y0, x1, y1, STEEL[3])
        c.hline(x0, x1, y1, STEEL[1]); c.vline(x1, y0, y1, STEEL[1])
        c.hline(x0, x1, y0, STEEL[4])
        for y in range(y0 + 1, y1):
            for x in range(x0 + 1, x1):
                cx, cy = (x - x0 - 1) % 3, (y - y0 - 1) % 3
                if cx == 2 or cy == 2:
                    col = PV[0]
                elif cx == 0 and cy == 0:
                    col = PV[3]
                else:
                    col = PV[2]
                c.px(x, y, col)

    # Three panels folded on top of each other, fanned diagonally (back to front)
    panel(5, 1, 14, 9)
    panel(3, 3, 12, 11)
    panel(1, 5, 10, 13)
    # Sun glints on the front panel cells, along the top-left sheen
    for (x, y) in ((2, 6), (5, 6), (2, 9)):
        c.px(x, y, PV[4])
    c.px(8, 4, GLOW_CYAN); c.px(10, 2, GLOW_CYAN)
    # Hinges between the folds and the deployment arm
    for (x, y) in ((11, 10), (13, 8)):
        c.px(x, y, STEEL_DARK[2]); c.px(x, y + 1, STEEL_DARK[1])
    c.rect(11, 12, 13, 14, STEEL_DARK[2]); c.px(11, 12, STEEL[3]); c.px(12, 13, CALORITE[3])
    c.outline(STEEL[0])
    return c


@sprite('item', 'guidance_computer')
def guidance_computer():
    c = Canvas()
    # Blade antenna and a GPS puck on the lid
    c.vline(11, 1, 5, STEEL[3]); c.px(11, 0, GLOW_CYAN); c.px(10, 3, STEEL[2]); c.px(12, 3, STEEL[1])
    c.rect(3, 4, 6, 5, ENAMEL[3]); c.hline(4, 5, 3, ENAMEL[4]); c.px(6, 5, ENAMEL[1])
    # Avionics box with rack ears
    bevel(c, 2, 6, 13, 14, STEEL)
    c.vline(1, 7, 13, STEEL[3]); c.vline(14, 7, 13, STEEL[1])
    c.px(1, 8, STEEL_DARK[1]); c.px(1, 12, STEEL_DARK[1]); c.px(14, 8, STEEL_DARK[0]); c.px(14, 12, STEEL_DARK[0])
    # Inset screen with a trajectory plot
    c.rect(3, 8, 9, 13, STEEL_DARK[1])
    c.rect(4, 9, 8, 12, SCREEN_BG)
    for (x, y) in ((4, 12), (5, 11), (6, 10)):
        c.px(x, y, GLOW_CYAN_DIM)
    c.px(7, 10, GLOW_CYAN); c.px(8, 9, GLOW_CYAN_HL)
    # Status buttons
    c.px(11, 8, GLOW_GREEN); c.px(11, 10, AMBER); c.px(11, 12, STEEL[4])
    c.px(12, 8, STEEL[1]); c.px(12, 10, STEEL[1]); c.px(12, 12, STEEL[1])
    c.outline(STEEL[0])
    return c


@sprite('item', 'life_support_module')
def life_support_module():
    c = Canvas()
    # Valve head and a hose curling to the side intake
    c.rect(6, 0, 9, 1, STEEL[2]); c.hline(6, 9, 0, STEEL[3]); c.px(6, 0, STEEL[4])
    c.px(10, 1, STEEL_DARK[3]); c.px(11, 1, STEEL_DARK[3]); c.px(12, 2, STEEL_DARK[3]); c.vline(13, 3, 6, STEEL_DARK[2])
    # White enamel scrubber canister with a domed top
    for y, (x0, x1) in {2: (5, 10), 3: (4, 11), 14: (4, 11)}.items():
        c.cyl_row(x0, x1, y, ENAMEL, 0.28)
    c.cyl_v(3, 12, 4, 13, ENAMEL, 0.28)
    # Fan: steel rim around a dark well with four pinwheel blades and a lit hub
    stamp(c, 4, 3, [
        ".RRRRr.",
        "Rkkbbkr",
        "Rbkbkkr",
        "RbbHbbr",
        "Rkkbkbd",
        "rkbbkkd",
        ".rrddd.",
    ], {'R': STEEL[3], 'r': STEEL[2], 'd': STEEL[1], 'k': STEEL_DARK[0], 'b': STEEL[3], 'H': WHITE})
    # Cyan oxygen band with gauge ticks
    c.hline(3, 12, 11, CRYO[2]); c.hline(3, 12, 12, CRYO[3]); c.hline(3, 5, 12, GLOW_CYAN)
    c.px(4, 12, GLOW_CYAN_HL)
    for x in (7, 9, 11):
        c.px(x, 11, CRYO[1])
    c.outline(ENAMEL[0])
    return c


@sprite('item', 'ablative_heat_shield')
def ablative_heat_shield():
    c = Canvas()
    cx, cy, rx, ry = 7.5, 6.6, 7.0, 5.0
    # Steel backing structure: a crescent under the face shows the dish's depth
    for y in range(16):
        for x in range(16):
            if ((x - cx) / (rx - 0.3)) ** 2 + ((y - cy - 2.2) / (ry - 0.2)) ** 2 <= 1.0:
                c.px(x, y, STEEL_DARK[2] if x < 6 else STEEL_DARK[1])
    # Face: staggered calorite tiles, lit at the top-left, charred toward the lower right
    for y in range(16):
        for x in range(16):
            e = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            if e > 1.0:
                continue
            light = (-(x - cx) * 0.6 - (y - cy) * 0.9) / 6.0
            band = (y - 2) // 3
            seam = (y - 2) % 3 == 2 or (x + 2 * (band % 2)) % 4 == 3
            if e > 0.74:
                col = STEEL[4] if light > 0.35 else (STEEL[3] if light > -0.15 else STEEL[1])
            elif seam:
                col = CHAR
            else:
                col = CALORITE[3] if light > 0.4 else (CALORITE[2] if light > -0.15 else CALORITE[1])
                if light < -0.35:
                    col = blend(col, CHAR, 0.45)
            c.px(x, y, col)
    # Glowing cracks left by re-entry
    c.px(9, 7, HEAT[1]); c.px(6, 10, HEAT[2]); c.px(11, 4, HEAT[2])
    c.outline(CALORITE[0])
    return c


@sprite('item', 'radiation_shielding')
def radiation_shielding():
    import math
    c = Canvas()
    # Thick laminated slab in cabinet projection: top face, right face, front face
    for y in (2, 3, 4):
        off = 5 - y
        for x in range(1 + off, 11 + off):
            c.px(x, y, (STEEL[4] if y == 2 else STEEL[3]) if (y % 2 == 0) else STEEL_DARK[3])
    for x in (11, 12, 13):
        off = x - 10
        for y in range(5 - off, 15 - off):
            c.px(x, y, STEEL_DARK[2] if x % 2 else STEEL[1])
    bevel(c, 1, 5, 10, 14, STEEL)
    for (x, y) in ((2, 6), (8, 6), (2, 12), (8, 12)):
        rivet(c, x, y, STEEL)
    # Radiation mark: yellow disc, black hub, three black blades 120 degrees apart (one pointing down)
    cx, cy = 5.5, 9.5
    for y in range(5, 15):
        for x in range(1, 11):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > 4.3:
                continue
            ang = math.degrees(math.atan2(dy, dx)) % 360
            blade = any(min(abs(ang - a), 360 - abs(ang - a)) < 31 for a in (90, 210, 330))
            c.px(x, y, BLACK if r < 1.0 or (1.9 < r < 3.9 and blade) else YELLOW)
    c.outline(STEEL[0])
    return c


@sprite('item', 'landing_gear')
def landing_gear():
    c = Canvas()
    # Hull mount block, top-left
    bevel(c, 1, 1, 5, 3, STEEL)
    c.px(2, 2, STEEL[4]); c.px(4, 2, STEEL_DARK[2])
    # Secondary brace from the mount down to the foot pad
    for (x, y) in ((1, 4), (2, 5), (2, 6), (3, 7), (3, 8), (4, 9), (5, 10), (6, 11), (7, 12)):
        c.px(x, y, STEEL[2]); c.px(x + 1, y, STEEL_DARK[1])
    # Hydraulic cylinder angled down to the right: a 4px band, lit edge to shadow edge
    for i in range(6):
        y = 3 + i
        c.px(3 + i, y, STEEL[3]); c.px(4 + i, y, STEEL_DARK[3]); c.px(5 + i, y, STEEL_DARK[2]); c.px(6 + i, y, STEEL_DARK[1])
    c.px(7, 3, CALORITE[3]); c.px(8, 4, CALORITE[2]); c.px(9, 5, CALORITE[1])   # pressure line clamp
    c.px(8, 8, STEEL[4]); c.px(9, 8, STEEL[3]); c.px(10, 8, STEEL[2]); c.px(11, 8, STEEL[1])  # gland collar
    # Chrome piston rod
    for (y, x) in ((9, 9), (10, 10), (11, 11)):
        c.px(x, y, WHITE); c.px(x + 1, y, STEEL[3])
    # Foot pad: a shallow dish seen edge-on
    c.hline(8, 14, 12, STEEL[3]); c.px(8, 12, STEEL[4]); c.px(14, 12, STEEL[2])
    c.hline(7, 14, 13, STEEL[2]); c.hline(12, 14, 13, STEEL[1])
    c.hline(8, 13, 14, STEEL_DARK[2])
    c.outline(STEEL[0])
    return c


@sprite('item', 'spare_parts_kit')
def spare_parts_kit():
    c = Canvas()
    # Safety-yellow box: lid and body split by a dark lip
    c.cyl_h(1, 14, 7, 8, SAFETY, 0.0)
    c.rect(1, 9, 14, 14, SAFETY[2])
    c.hline(1, 14, 9, SAFETY[1]); c.hline(1, 14, 10, SAFETY[3]); c.vline(1, 10, 14, SAFETY[3]); c.vline(14, 10, 14, SAFETY[1])
    c.hline(1, 14, 14, SAFETY[1])
    for x in (3, 12):
        c.rect(x, 8, x, 10, STEEL[3]); c.px(x, 10, STEEL[1])
    c.rect(6, 12, 9, 12, SAFETY[1]); c.hline(6, 9, 11, SAFETY[4])
    # Open-end spanner resting on the lid, head overhanging on the right
    c.hline(1, 10, 4, STEEL[4]); c.hline(1, 10, 5, STEEL[2]); c.px(1, 5, STEEL[3])
    stamp(c, 10, 2, [
        ".hmm.",
        "hm...",
        "mm...",
        "md...",
        ".ddd.",
    ], {'h': STEEL[4], 'm': STEEL[3], 'd': STEEL[1]})
    c.px(14, 2, STEEL[2]); c.px(14, 6, STEEL_DARK[2])
    c.hline(2, 9, 6, SAFETY[0])
    c.outline(SAFETY[0])
    return c


@sprite('item', 'fuel_canister')
def fuel_canister():
    c = Canvas()
    # Triple handle (gaps between the grips are open)
    c.hline(3, 8, 1, HAZARD[3])
    for x in (3, 5, 8):
        c.vline(x, 2, 3, HAZARD[2])
    c.px(3, 1, HAZARD[4])
    # Spout with a steel cap and a red seal
    c.rect(10, 1, 11, 3, STEEL[2]); c.px(10, 1, STEEL[4]); c.px(11, 3, STEEL[1]); c.px(11, 1, CALORITE[3])
    # Jerry-can body with chamfered shoulders
    c.cyl_v(3, 12, 4, 14, HAZARD, 0.25)
    c.cyl_row(4, 11, 3, HAZARD, 0.25)
    c.px(3, 4, HAZARD[3]); c.px(12, 4, HAZARD[1])
    # Embossed X: raised ridge lit from the top-left
    for i in range(7):
        for (x, y) in ((4 + i, 6 + i), (11 - i, 6 + i)):
            c.px(x, y, HAZARD[4] if x < 8 else HAZARD[3])
            c.px(x, y + 1, HAZARD[1])
    # Recessed rim around the emboss and a welded seam at the base
    c.hline(4, 11, 5, HAZARD[1]); c.hline(3, 12, 14, HAZARD[1])
    c.outline(HAZARD[0])
    return c


@sprite('item', 'field_guide')
def field_guide():
    c = Canvas()
    # Page block peeking out on the right
    c.vline(13, 2, 13, PAPER); c.vline(14, 3, 13, PAPER_DARK)
    for y in range(3, 13, 2):
        c.px(13, y, PAPER_DARK)
    # Navy cloth hard cover with a darker spine and a hinge groove
    c.rect(2, 1, 12, 13, NAVY[2])
    c.hline(2, 12, 1, NAVY[3]); c.hline(2, 12, 13, NAVY[1]); c.vline(12, 1, 13, NAVY[1])
    c.vline(2, 1, 13, NAVY[1]); c.vline(3, 1, 13, NAVY[3]); c.vline(4, 1, 13, NAVY[1])
    # Steel corner guards
    for (x, y) in ((11, 1), (11, 12)):
        c.rect(x, y, x + 1, y + 1, STEEL[2]); c.px(x, y, STEEL[4])
    # Gold-foil title lines
    c.hline(6, 10, 3, AMBER); c.hline(7, 9, 5, hexc('a87a2a'))
    # Ringed-planet emblem
    disc(c, 8.0, 9.0, 2.1, DESH[2])
    c.px(7, 8, DESH[4]); c.px(8, 8, DESH[3]); c.px(7, 9, DESH[3]); c.px(9, 10, DESH[1]); c.px(8, 10, DESH[1])
    for (x, y) in ((5, 10), (6, 10), (10, 8), (11, 8)):
        c.px(x, y, GLOW_CYAN)
    c.px(7, 10, GLOW_CYAN); c.px(9, 9, GLOW_CYAN_DIM)
    # Ribbon bookmark
    c.px(10, 14, CALORITE[3]); c.px(10, 15, CALORITE[2])
    c.outline(NAVY[0])
    return c


@sprite('item', 'exploration_shuttle')
def exploration_shuttle():
    c = Canvas()
    # Tail fin with an orange tip
    stamp(c, 2, 2, [
        "oo...",
        "ehh..",
        "ehhh.",
        "emmmm",
    ], {'o': HAZARD[3], 'e': ENAMEL[4], 'h': ENAMEL[3], 'm': ENAMEL[2]})
    # Fuselage, lit from above, with a rounded nose
    c.cyl_h(2, 12, 6, 10, ENAMEL, 0.2)
    c.cyl_h(13, 13, 7, 10, ENAMEL, 0.2)
    c.cyl_h(14, 14, 8, 9, ENAMEL, 0.0)
    # Cockpit canopy
    c.px(11, 6, CRYO[3]); c.px(12, 6, CRYO[2]); c.px(12, 7, CRYO[2]); c.px(13, 7, CRYO[1])
    c.px(10, 6, GLOW_CYAN_HL)
    # Livery stripe and portholes
    c.hline(3, 13, 9, HAZARD[2]); c.px(14, 9, HAZARD[1])
    c.px(6, 7, GLOW_CYAN_DIM); c.px(8, 7, GLOW_CYAN_DIM)
    # Engine bell and exhaust glow
    c.rect(1, 7, 1, 9, STEEL_DARK[2]); c.px(1, 7, STEEL[3])
    c.px(0, 8, HEAT[1])
    # Swept wing and landing skids
    c.hline(4, 10, 11, STEEL[2]); c.hline(5, 9, 12, STEEL_DARK[2]); c.px(4, 11, STEEL[3])
    c.px(4, 13, STEEL_DARK[3]); c.px(10, 12, STEEL_DARK[3])
    c.outline(ENAMEL[0])
    return c


@sprite('item', 'industrial_freighter')
def industrial_freighter():
    c = Canvas()
    # Blunt command module with a wide window band
    c.cyl_v(5, 10, 1, 3, STEEL, 0.25); c.hline(5, 10, 1, STEEL[3]); c.px(6, 1, STEEL[4])
    c.hline(6, 9, 2, CRYO[2]); c.px(6, 2, GLOW_CYAN_HL); c.px(7, 2, CRYO[3])
    # Central spine
    c.cyl_v(6, 9, 4, 12, STEEL_DARK, 0.3)
    c.hline(6, 9, 4, STEEL[1])
    # Four olive cargo pods clamped to the spine
    for (x0, y0) in ((2, 4), (10, 4), (2, 8), (10, 8)):
        c.rect(x0, y0, x0 + 3, y0 + 2, CARGO[2])
        c.hline(x0, x0 + 3, y0, CARGO[3]); c.vline(x0, y0, y0 + 2, CARGO[3]); c.px(x0, y0, CARGO[4])
        c.hline(x0, x0 + 3, y0 + 2, CARGO[1]); c.vline(x0 + 3, y0 + 1, y0 + 2, CARGO[1])
        c.px(x0 + 1, y0 + 1, STEEL[3])
    c.px(5, 5, STEEL[2]); c.px(10, 5, STEEL[1]); c.px(5, 9, STEEL[2]); c.px(10, 9, STEEL[1])
    # Engine block with two bells and exhaust
    c.hline(5, 10, 12, STEEL[1])
    for x0 in (4, 9):
        c.cyl_row(x0, x0 + 2, 13, STEEL_DARK, 0.3)
        c.hline(x0, x0 + 2, 14, COPPER[3]); c.px(x0, 14, COPPER[4])
        c.px(x0 + 1, 15, HEAT[1])
    c.outline(STEEL[0])
    return c


# =============================================================================== Stage 2 blocks

def hull_frame(c):
    """Shared hull panel edge: lit top/left, shadowed bottom/right, so adjacent blocks read as separate panels."""
    c.hline(0, 15, 0, STEEL[3]); c.vline(0, 0, 15, STEEL[3])
    c.hline(0, 15, 15, STEEL[1]); c.vline(15, 1, 15, STEEL[1])


@sprite('block', 'hull_plating')
def hull_plating():
    c = Canvas(fill=STEEL[2])
    hull_frame(c)
    # Inset centre panel (recessed: shadow top/left, light bottom/right)
    c.hline(3, 12, 3, STEEL[1]); c.vline(3, 3, 12, STEEL[1])
    c.hline(4, 12, 12, STEEL[3]); c.vline(12, 4, 12, STEEL[3])
    c.rect(4, 4, 11, 11, hexc('566471'))
    # Rivets in the frame band
    for (x, y) in ((1, 1), (13, 1), (1, 13), (13, 13), (7, 1), (7, 13)):
        rivet(c, x, y, STEEL)
    return c


@sprite('block', 'deck_plating')
def deck_plating():
    c = Canvas(fill=STEEL_DARK[2])
    c.hline(0, 15, 0, STEEL_DARK[3]); c.vline(0, 0, 15, STEEL_DARK[3])
    c.hline(0, 15, 15, STEEL_DARK[1]); c.vline(15, 1, 15, STEEL_DARK[1])
    # Bar grating: dark slots with a lit lip, split by a central stringer
    for y in (3, 6, 9, 12):
        for x0, x1 in ((2, 6), (9, 13)):
            c.hline(x0, x1, y, STEEL_DARK[0])
            c.hline(x0, x1, y - 1, STEEL_DARK[3])
    c.vline(7, 1, 14, STEEL_DARK[1]); c.vline(8, 1, 14, STEEL_DARK[3])
    for (x, y) in ((1, 1), (13, 1), (1, 13), (13, 13)):
        rivet(c, x, y, STEEL_DARK)
    return c


@sprite('block', 'hull_window')
def hull_window():
    c = Canvas()
    # Steel frame, 2px, bevelled
    for i in range(2):
        c.hline(i, 15 - i, i, STEEL[3 - i]); c.vline(i, i, 15 - i, STEEL[3 - i])
        c.hline(i, 15 - i, 15 - i, STEEL[1]); c.vline(15 - i, i, 15 - i, STEEL[1])
    c.hline(1, 14, 1, STEEL[2]); c.vline(1, 1, 14, STEEL[2])
    # Dark rubber gasket
    c.hline(2, 13, 2, STEEL_DARK[1]); c.vline(2, 2, 13, STEEL_DARK[1])
    c.hline(2, 13, 13, STEEL_DARK[2]); c.vline(13, 2, 13, STEEL_DARK[2])
    # Glass is clear (cutout); only the glints are drawn
    for (x, y) in ((4, 7), (5, 6), (6, 5), (7, 4)):
        c.px(x, y, hexc('d8f3fb'))
    for (x, y) in ((4, 10), (5, 9), (6, 8), (7, 7), (8, 6), (9, 5), (10, 4)):
        c.px(x, y, hexc('9fd8ea'))
    c.px(11, 11, hexc('9fd8ea'))
    # Frame bolts
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14), (7, 0), (0, 7)):
        c.px(x, y, STEEL[4])
    return c


@sprite('block', 'hull_light')
def hull_light():
    c = Canvas(fill=STEEL[2])
    hull_frame(c)
    c.hline(2, 13, 2, STEEL[1]); c.vline(2, 2, 13, STEEL[1])
    c.hline(3, 13, 13, STEEL[3]); c.vline(13, 3, 13, STEEL[3])
    # Diffuser: white core fading to cool cyan at the edges, with louvre lines
    for y in range(3, 13):
        for x in range(3, 13):
            d = max(abs(x - 7.5), abs(y - 7.5))
            c.px(x, y, WHITE if d < 3 else (hexc('d4f3fa') if d < 4 else hexc('9ee3f0')))
    for x in (5, 10):
        c.vline(x, 3, 12, hexc('bfe9f2'))
    c.hline(3, 12, 3, hexc('ffffff'))
    for (x, y) in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, STEEL[4])
    return c


# --- Docking clamp: 16x4x16 pad. Top = deck, side = rows 12..15, jaw = corner clamp elements.

@sprite('block', 'docking_clamp_top')
def docking_clamp_top():
    c = Canvas(fill=STEEL[2])
    # Chevron border: stripes mirror at the middle of each edge so they point toward the pad centre
    for y in range(16):
        for x in range(16):
            depth = min(x, y, 15 - x, 15 - y)
            if depth > 1:
                continue
            along = abs(x - 7.5) if min(y, 15 - y) <= min(x, 15 - x) else abs(y - 7.5)
            c.px(x, y, YELLOW if (int(along + 0.5) + depth) % 4 < 2 else BLACK)
    # Corner castings (the clamp jaws stand on these)
    for (x, y) in ((0, 0), (14, 0), (0, 14), (14, 14)):
        c.rect(x, y, x + 1, y + 1, STEEL_DARK[2])
    # Recessed deck edge
    c.hline(2, 13, 2, STEEL[1]); c.vline(2, 2, 13, STEEL[1])
    c.hline(3, 13, 13, STEEL[3]); c.vline(13, 3, 13, STEEL[3])
    # Target ring: dark groove carrying eight cyan guide lights around a lit bullseye
    stamp(c, 3, 3, [
        "...gCCg...",
        ".gg....gg.",
        ".g......g.",
        "g...dd...g",
        "C..dppd..C",
        "C..dppd..C",
        "g...dd...g",
        ".g......g.",
        ".gg....gg.",
        "...gCCg...",
    ], {'g': STEEL_DARK[1], 'C': GLOW_CYAN, 'd': GLOW_CYAN_DIM, 'p': GLOW_CYAN_HL})
    for (x, y) in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.px(x, y, GLOW_CYAN_DIM)
    return c


@sprite('block', 'docking_clamp_side')
def docking_clamp_side():
    c = Canvas(fill=STEEL[2])
    # Only rows 12..15 are visible on the 4px-high pad
    c.hline(0, 15, 12, STEEL[3])
    hazard_stripes(c, 0, 13, 15, 14)
    c.hline(0, 15, 15, STEEL_DARK[1])
    # Rest of the sheet: plain steel deck so particles look right
    hull_frame(c)
    c.hline(0, 15, 12, STEEL[3])
    return c


@sprite('block', 'docking_clamp_jaw')
def docking_clamp_jaw():
    c = Canvas(fill=STEEL_DARK[2])
    # u0..3 v0..2: jaw sides (yellow lip, dark body, grip teeth)
    c.hline(0, 3, 0, YELLOW); c.px(3, 0, SAFETY[1])
    c.hline(0, 3, 1, STEEL_DARK[3]); c.hline(0, 3, 2, STEEL_DARK[1])
    c.px(1, 1, STEEL_DARK[0]); c.px(3, 1, STEEL_DARK[0])
    # u4..7 v0..3: jaw top (steel with a hydraulic pin)
    c.rect(4, 0, 6, 2, STEEL[2]); c.hline(4, 6, 0, STEEL[3]); c.vline(4, 0, 2, STEEL[3])
    c.px(5, 1, CALORITE[3])
    return c


# --- Navigation console: desk (1,0,1)-(15,8,15) + display (1,8,7)-(15,15,15)

@sprite('block', 'navigation_console_screen')
def navigation_console_screen():
    # Display front samples rows 4..10 (7 rows), cols 1..14
    c = Canvas(fill=STEEL[2])
    c.rect(1, 4, 14, 10, STEEL_DARK[1])
    c.hline(1, 14, 4, STEEL[3]); c.hline(1, 14, 10, STEEL_DARK[0])
    c.rect(2, 5, 13, 9, hexc('050b16'))
    # Starfield
    for (x, y) in ((3, 5), (7, 9), (10, 5), (5, 6), (13, 8)):
        c.px(x, y, hexc('5d6f86'))
    # Origin planet (blue), destination (ringed amber), dotted course with the ship marker
    c.px(3, 8, hexc('3d7dd8')); c.px(2, 8, hexc('2a5ea8')); c.px(3, 9, hexc('2a5ea8'))
    c.px(11, 6, AMBER); c.px(10, 6, DESH[3]); c.px(12, 6, DESH[3]); c.px(11, 7, DESH[2])
    for (x, y) in ((5, 8), (7, 7), (9, 6)):
        c.px(x, y, GLOW_CYAN_DIM)
    c.px(6, 7, GLOW_CYAN); c.px(6, 8, GLOW_CYAN_HL)
    # Target brackets around the destination
    c.px(9, 5, GLOW_CYAN); c.px(13, 5, GLOW_CYAN); c.px(9, 8, GLOW_CYAN_DIM); c.px(13, 8, GLOW_CYAN_DIM)
    return c


@sprite('block', 'navigation_console_keys')
def navigation_console_keys():
    # Desk top; rows 1..6 are visible in front of the display housing
    c = Canvas(fill=STEEL[2])
    c.hline(1, 14, 1, STEEL[3]); c.vline(1, 1, 14, STEEL[3])
    c.rect(2, 2, 13, 6, STEEL_DARK[2])
    c.hline(2, 13, 2, STEEL_DARK[1])
    # Throttle slot and lever
    c.vline(3, 3, 5, STEEL_DARK[0]); c.px(3, 3, AMBER); c.px(4, 3, STEEL[3])
    # Trackball
    c.rect(6, 3, 7, 4, CRYO[2]); c.px(6, 3, CRYO[4]); c.px(7, 4, CRYO[1])
    # Function keys and launch arm switch
    for x in (9, 11):
        c.px(x, 3, STEEL[3]); c.px(x, 5, STEEL[3])
    c.px(13, 3, GLOW_GREEN); c.px(13, 5, GLOW_RED)
    c.hline(6, 7, 6, GLOW_CYAN_DIM)
    return c


@sprite('block', 'navigation_console_front')
def navigation_console_front():
    # Desk front samples rows 8..15, cols 1..14
    c = Canvas(fill=STEEL[2])
    c.hline(1, 14, 8, STEEL[3])
    c.hline(1, 14, 9, STEEL[1])
    # Vertical louvres and a status light strip
    for x in (3, 5, 7):
        c.vline(x, 10, 13, STEEL_DARK[1]); c.vline(x + 1, 10, 13, STEEL[3])
    c.rect(10, 10, 13, 11, STEEL_DARK[1])
    c.px(10, 10, GLOW_GREEN); c.px(11, 10, GLOW_GREEN); c.px(12, 10, GLOW_CYAN); c.px(13, 10, AMBER)
    c.hline(10, 13, 12, STEEL[1])
    # Kick plate
    c.rect(1, 14, 14, 15, STEEL_DARK[2]); c.hline(1, 14, 14, STEEL_DARK[3])
    return c


@sprite('block', 'navigation_console_side')
def navigation_console_side():
    # Display sides: rows 1..7; desk sides: rows 8..15
    c = Canvas(fill=STEEL[2])
    c.hline(0, 15, 1, STEEL[3])
    c.vline(0, 0, 15, STEEL[3]); c.vline(15, 0, 15, STEEL[1])
    c.hline(0, 15, 7, STEEL_DARK[1])
    c.hline(0, 15, 8, STEEL[3])
    # Cable conduit along the desk and a service hatch
    c.hline(1, 14, 10, STEEL_DARK[2]); c.hline(1, 14, 11, STEEL_DARK[3])
    c.rect(4, 12, 11, 14, STEEL[2]); c.hline(4, 11, 12, STEEL[3]); c.hline(4, 11, 14, STEEL[1]); c.vline(11, 12, 14, STEEL[1])
    c.px(10, 13, GLOW_CYAN_DIM)
    # Display housing vents
    for x in (9, 11, 13):
        c.vline(x, 3, 5, STEEL_DARK[1])
    c.hline(0, 15, 15, STEEL_DARK[1])
    return c


@sprite('block', 'navigation_console_top')
def navigation_console_top():
    c = Canvas(fill=STEEL[2])
    c.hline(0, 15, 0, STEEL[3]); c.vline(0, 0, 15, STEEL[3])
    c.hline(0, 15, 15, STEEL[1]); c.vline(15, 0, 15, STEEL[1])
    # Heat-sink fins on the display housing (rows 7..15)
    for y in range(9, 14, 2):
        c.hline(3, 12, y, STEEL_DARK[1]); c.hline(3, 12, y + 1, STEEL[3])
    return c


# --- Interior fixtures (full cubes, faces other than the front reuse hull_plating)

@sprite('block', 'ship_terminal_front')
def ship_terminal_front():
    c = Canvas(fill=STEEL[2])
    hull_frame(c)
    # Recessed screen with log text
    c.rect(2, 2, 13, 8, STEEL_DARK[1])
    c.hline(2, 13, 8, STEEL[3]); c.vline(13, 2, 8, STEEL[3])
    c.rect(3, 3, 12, 7, SCREEN_BG)
    for (y, x1, col) in ((4, 9, GLOW_CYAN), (5, 7, GLOW_CYAN_DIM), (6, 10, GLOW_CYAN_DIM)):
        c.hline(4, x1, y, col)
    c.px(11, 4, GLOW_GREEN)
    # Keypad: 3x3 keys plus an amber enter key and a card slot
    c.rect(3, 10, 9, 14, STEEL_DARK[1])
    for ky in (11, 13):
        for kx in (4, 6, 8):
            c.px(kx, ky, STEEL[3])
    c.px(8, 13, AMBER)
    c.rect(11, 10, 12, 14, STEEL_DARK[2]); c.vline(11, 11, 13, STEEL_DARK[0]); c.px(12, 10, GLOW_GREEN)
    return c


@sprite('block', 'life_support_unit_front')
def life_support_unit_front():
    import math
    c = Canvas(fill=STEEL[2])
    hull_frame(c)
    # Supply pipes on both edges: oxygen (cyan) left, return (steel) right
    c.vline(1, 1, 14, CRYO[3]); c.vline(2, 1, 14, CRYO[2])
    c.vline(13, 1, 14, STEEL_DARK[3]); c.vline(14, 1, 14, STEEL_DARK[2])
    for y in (2, 13):
        c.hline(1, 2, y, STEEL[1]); c.hline(13, 14, y, STEEL[1])
    # Fan: lit rim, dark well, four swept blades around a white hub
    cx, cy = 7.5, 6.5
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            r = math.hypot(dx, dy)
            if r > 4.7:
                continue
            if r > 3.8:
                c.px(x, y, STEEL[3] if dx + dy < 0 else STEEL[1])
                continue
            ang = (math.degrees(math.atan2(dy, dx)) + 32 * r) % 90
            c.px(x, y, STEEL[3] if ang < 34 else STEEL_DARK[0])
    c.rect(7, 6, 8, 7, STEEL[2]); c.px(7, 6, WHITE)
    # O2 indicator: cyan level bar in a dark window
    c.rect(4, 12, 11, 13, STEEL_DARK[1])
    c.hline(5, 9, 12, GLOW_CYAN); c.hline(5, 9, 13, GLOW_CYAN_DIM); c.px(5, 12, GLOW_CYAN_HL)
    c.px(11, 12, GLOW_GREEN)
    return c


@sprite('block', 'life_support_unit_side')
def life_support_unit_side():
    c = Canvas(fill=STEEL[2])
    hull_frame(c)
    # Horizontal oxygen line with a valve wheel, and a return line below
    c.hline(1, 14, 4, CRYO[3]); c.hline(1, 14, 5, CRYO[2]); c.hline(1, 14, 6, CRYO[1])
    c.hline(1, 14, 10, STEEL_DARK[3]); c.hline(1, 14, 11, STEEL_DARK[2]); c.hline(1, 14, 12, STEEL_DARK[1])
    for x in (3, 12):
        c.vline(x, 3, 7, STEEL[1]); c.vline(x, 9, 13, STEEL[1])
    stamp(c, 6, 3, [
        ".rrr.",
        "r.h.r",
        "rhhhr",
        "r.h.r",
        ".rrr.",
    ], {'r': CALORITE[3], 'h': CALORITE[1]})
    return c


@sprite('block', 'airlock_hatch_front')
def airlock_hatch_front():
    c = Canvas(fill=STEEL[2])
    # Hazard-striped jambs (continuous when stacked two high)
    hazard_stripes(c, 0, 0, 1, 15)
    hazard_stripes(c, 14, 0, 15, 15, phase=2)
    c.vline(2, 0, 15, STEEL_DARK[1]); c.vline(13, 0, 15, STEEL_DARK[1])
    # Heavy door leaf: darker plate, segment seam on top, reinforcing ribs
    c.rect(3, 0, 12, 15, STEEL_DARK[3])
    c.hline(3, 12, 0, STEEL_DARK[1]); c.hline(3, 12, 1, STEEL[2]); c.vline(3, 1, 15, STEEL[2]); c.vline(12, 1, 15, STEEL_DARK[2])
    c.hline(4, 11, 13, STEEL[2]); c.hline(4, 11, 14, STEEL_DARK[1])
    # Locking wheel: bright rim, four spokes, red hub
    stamp(c, 4, 3, [
        "..hhmm..",
        ".h....d.",
        "h..ss..d",
        "h.sRRs.d",
        "m.sRRs.d",
        "m..ss..d",
        ".d....d.",
        "..dddd..",
    ], {'h': STEEL[4], 'm': STEEL[3], 'd': STEEL[1], 's': STEEL[2], 'R': CALORITE[3]})
    c.px(7, 6, CALORITE[4])
    # Status lamp
    c.px(11, 2, GLOW_GREEN)
    return c


@sprite('block', 'airlock_hatch_side')
def airlock_hatch_side():
    c = Canvas(fill=STEEL[2])
    hazard_stripes(c, 0, 0, 1, 15)
    c.vline(2, 0, 15, STEEL_DARK[1])
    # Door track: deep groove with a lit lip
    c.vline(7, 0, 15, STEEL_DARK[0]); c.vline(8, 0, 15, STEEL_DARK[1]); c.vline(6, 0, 15, STEEL[3]); c.vline(9, 0, 15, STEEL[1])
    c.vline(15, 0, 15, STEEL[1])
    for y in (2, 13):
        rivet(c, 11, y, STEEL)
    return c


# =============================================================================== mod icon

def icon():
    c = Canvas(32, 32, hexc('0b1118'))
    import math
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 15.5)
            if d > 15.5:
                c.px(x, y, CLEAR)
            elif d > 14.5:
                c.px(x, y, STEEL[2])
    for (x, y) in ((6, 7), (24, 5), (9, 24), (26, 20), (19, 9), (5, 17)):
        c.px(x, y, WHITE)
    for t in range(0, 360, 3):
        a = math.radians(t)
        x = 15.5 + math.cos(a) * 11
        y = 17 + math.sin(a) * 4.5
        c.px(int(x), int(y), GLOW_CYAN_DIM if math.sin(a) < 0 else GLOW_CYAN)
    for y in range(32):
        for x in range(32):
            d = math.hypot(x - 15.5, y - 17)
            if d < 6.5:
                shade = 0.55 + 0.45 * max(0.0, (-(x - 15.5) - (y - 17)) / 9.2)
                c.px(x, y, blend(hexc('1b3f73'), hexc('5aa8e8'), min(1, shade)))
    for t in range(0, 180, 3):
        a = math.radians(t)
        c.px(int(15.5 + math.cos(a) * 11), int(17 + math.sin(a) * 4.5), GLOW_CYAN)
    # Little rocket on its orbit
    c.rect(24, 13, 25, 16, STEEL[4]); c.px(24, 12, HAZARD[3]); c.px(25, 12, HAZARD[3])
    c.px(23, 16, HAZARD[2]); c.px(26, 16, HAZARD[2]); c.px(24, 17, HEAT[1]); c.px(25, 17, HEAT[0])
    return c


# =============================================================================== model previews
# A tiny isometric renderer (north-west-above view, so the north "front" faces show) that reads the real block model
# JSON files, so the contact sheet also shows how the textures map onto multi-element models and tile in a wall.

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starbound_frontier')


def _texture(ref):
    ns, path = ref.split(':')
    return Image.open(os.path.join(ASSETS if ns == 'starbound_frontier' else '', 'textures', path + '.png')).convert('RGBA')


def _model_elements(name):
    import json
    with open(os.path.join(ASSETS, 'models/block', name + '.json')) as f:
        m = json.load(f)
    t = m.get('textures', {})
    parent = m.get('parent', '')
    full = {'from': [0, 0, 0], 'to': [16, 16, 16]}
    sides = ('up', 'down', 'north', 'south', 'east', 'west')
    if parent.endswith('cube_all'):
        faces = {f: t['all'] for f in sides}
    elif parent.endswith('orientable'):
        faces = {'north': t['front'], 'south': t['side'], 'east': t['side'], 'west': t['side'], 'up': t['top'], 'down': t['top']}
    elif parent.endswith('block/cube'):
        faces = {f: t[f] for f in sides}
    else:
        faces = None
    if faces is not None:
        return [dict(full, faces={f: {'texture': ref, 'uv': [0, 0, 16, 16]} for f, ref in faces.items()})]
    elements = []
    for e in m['elements']:
        faces = {}
        for f, d in e['faces'].items():
            ref = d['texture']
            while ref.startswith('#'):
                ref = t[ref[1:]]
            faces[f] = {'texture': ref, 'uv': d['uv']}
        elements.append({'from': e['from'], 'to': e['to'], 'faces': faces})
    return elements


def _face_point(face, frm, to, uv):
    (x0, y0, z0), (x1, y1, z1) = frm, to
    u0, v0, u1, v1 = uv

    def fu(u):
        return (u - u0) / (u1 - u0)

    def fv(v):
        return (v - v0) / (v1 - v0)
    if face == 'up':
        return lambda u, v: (x0 + fu(u) * (x1 - x0), y1, z0 + fv(v) * (z1 - z0))
    if face == 'north':
        return lambda u, v: (x1 - fu(u) * (x1 - x0), y1 - fv(v) * (y1 - y0), z0)
    if face == 'west':
        return lambda u, v: (x0, y1 - fv(v) * (y1 - y0), z0 + fu(u) * (z1 - z0))
    return None


def render_model(draw, name, ox, oy, s=4, offset=(0, 0, 0)):
    """Draws one block model's up/north/west faces with simple face shading."""
    import math
    cos30 = math.cos(math.radians(30))
    dx, dy, dz = offset
    faces = []
    for e in _model_elements(name):
        for face, d in e['faces'].items():
            point = _face_point(face, e['from'], e['to'], d['uv'])
            if point is None:
                continue
            u0, v0, u1, v1 = d['uv']
            cx, cy, cz = point((u0 + u1) / 2, (v0 + v1) / 2)
            faces.append(((cx + dx) + (cz + dz) - (cy + dy), face, d, point))
    faces.sort(key=lambda f: -f[0])
    for _, face, d, point in faces:
        tex = _texture(d['texture'])
        shade = {'up': 1.0, 'north': 0.82, 'west': 0.64}[face]
        u0, v0, u1, v1 = d['uv']
        for tv in range(int(min(v0, v1)), int(max(v0, v1))):
            for tu in range(int(min(u0, u1)), int(max(u0, u1))):
                col = tex.getpixel((tu, tv))
                if col[3] == 0:
                    continue
                pts = []
                for (a, b) in ((tu, tv), (tu + 1, tv), (tu + 1, tv + 1), (tu, tv + 1)):
                    x, y, z = point(a, b)
                    x, y, z = x + dx, y + dy, z + dz
                    pts.append((ox + (z - x) * s * cos30, oy - (x + z) * s * 0.5 - y * s))
                draw.polygon(pts, fill=tuple(int(ch * shade) for ch in col[:3]) + (255,))


def model_previews(sheet, top, height):
    draw = ImageDraw.Draw(sheet)
    draw.text((12, top + 4), 'Block models (north faces = fronts)', fill=(200, 215, 225, 255))
    base = top + height - 70
    singles = ['docking_clamp', 'navigation_console', 'shipyard_console', 'fuel_depot', 'ship_terminal', 'life_support_unit']
    for i, name in enumerate(singles):
        if not os.path.exists(os.path.join(ASSETS, 'models/block', name + '.json')):
            continue
        x = 80 + i * 118
        render_model(draw, name, x, base)
        draw.text((x - 50, base + 50), name, fill=(170, 190, 205, 255))
    # A stretch of interior wall running east-west (fronts facing the viewer): plating, an airlock two blocks high,
    # windows and a ceiling light, with a strip of deck plating in front. Drawn far to near.
    wall = [('hull_plating', 16, 0), ('hull_window', 16, 16), ('hull_plating', 16, 32),
            ('airlock_hatch', 0, 0), ('airlock_hatch', 0, 16), ('hull_light', 0, 32),
            ('hull_plating', -16, 0), ('hull_plating', -16, 16), ('hull_window', -16, 32)]
    wx = 80 + len(singles) * 118 + 40
    for name, along, up in wall:
        render_model(draw, name, wx, base + 10, s=2, offset=(along, up, 0))
    for along in (16, 0, -16):
        render_model(draw, 'deck_plating', wx, base + 10, s=2, offset=(along, -16, -16))
    draw.text((wx - 60, base + 50), 'interior wall + deck', fill=(170, 190, 205, 255))


# =============================================================================== output

def main():
    images = []
    for (kind, name), fn in SPRITES.items():
        canvas = fn()
        path = os.path.join(TEX, kind, name + '.png')
        canvas.save(path)
        images.append((kind, name, canvas.image()))
    icon_canvas = icon()
    icon_canvas.save(os.path.join(ROOT, 'src/main/resources/assets/starbound_frontier/icon.png'), scale=4)

    # Contact sheet: every texture at 8x on a neutral checker, with labels, then in-world model previews.
    scale, pad, label_h = 8, 12, 14
    cols = 6
    cell_w = 16 * scale + pad * 2
    cell_h = 16 * scale + pad * 2 + label_h
    rows = (len(images) + cols - 1) // cols
    preview_h = 260
    sheet = Image.new('RGBA', (cols * cell_w, rows * cell_h + 40 + preview_h), (24, 28, 34, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 12), 'Starbound Frontier - Stage 1 + 2 texture contact sheet (8x, nearest); block models below',
              fill=(200, 215, 225, 255))
    model_previews(sheet, rows * cell_h + 40, preview_h)
    for i, (kind, name, img) in enumerate(images):
        x = (i % cols) * cell_w + pad
        y = (i // cols) * cell_h + pad + 40
        for cy in range(16):
            for cx in range(16):
                col = (52, 58, 66, 255) if (cx + cy) % 2 == 0 else (44, 49, 56, 255)
                draw.rectangle([x + cx * scale, y + cy * scale, x + (cx + 1) * scale - 1, y + (cy + 1) * scale - 1], fill=col)
        big = img.resize((16 * scale, 16 * scale), Image.NEAREST)
        sheet.alpha_composite(big, (x, y))
        draw.text((x, y + 16 * scale + 3), f'{kind}/{name}', fill=(170, 190, 205, 255))
    sheet.save(os.path.join(ROOT, 'docs/art/contact_sheet.png'))
    print(f'wrote {len(images)} textures + icon + contact sheet')


if __name__ == '__main__':
    main()
