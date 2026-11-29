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

    # Contact sheet: every texture at 8x on a neutral checker, with labels.
    scale, pad, label_h = 8, 12, 14
    cols = 4
    cell_w = 16 * scale + pad * 2
    cell_h = 16 * scale + pad * 2 + label_h
    rows = (len(images) + cols - 1) // cols
    sheet = Image.new('RGBA', (cols * cell_w, rows * cell_h + 40), (24, 28, 34, 255))
    draw = ImageDraw.Draw(sheet)
    draw.text((pad, 12), 'Starbound Frontier - Stage 1 texture contact sheet (8x, nearest)', fill=(200, 215, 225, 255))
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
