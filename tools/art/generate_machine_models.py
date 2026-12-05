#!/usr/bin/env python3
"""Stage 7 machine models (workstream 7B, representative pilot): Battery Bank, Oxygen Generator, Fusion Reactor
(2x2x2), Wind Turbine (1x3x1, animated rotor) and Fabricator (animated gantry).

Run:  python3 tools/art/generate_machine_models.py
      -> assets/starhaven/{models/block/machine/<machine>/*.json, textures/block/machine/<machine>_<n>.png,
         blockstates/<block>.json, models/item/<block>.json}
      -> src/main/java/com/starhaven/block/MachineShapeData.java (collision/selection boxes, north-facing, px)
      -> docs/art/contact_sheet_machines_pilot.png (inspect before committing)

Every machine is real geometry (recessed panels, handles, pipes, cells, coils, glass, lamps) built from ``Box``es in
model pixels, front = north (z 0), and painted face by face (tools/art/machinekit.py). The rules this follows are in
docs/STAGE7_ART_DIRECTION.md. Original work: no shapes or textures taken from any other mod.

State wiring (all from the server, see the Java side):
  battery_bank      facing, charge 0-4 (stored energy) -> per-cell gauges + status lamp
  oxygen_generator  facing, lit (running), water 0-3 (water in the cell), oxygen 0-3 (its O2 buffer) -> water level
                    in the glass cell, buffer bars on the display, lamps
  fusion_reactor    facing, lit, assembled (2x2x2 controller, or the compact form of an old 1-block reactor);
                    fusion_reactor_part (facing, part 1-7) for the other seven cells; BER: plasma pulse (load)
  wind_turbine      facing, lit, assembled (1x3x1 controller or compact); wind_turbine_part (facing, part 1-2);
                    BER: rotor (speed = real output)
  fabricator        facing, working (a few seconds after each craft); BER: gantry + tool head while working
"""
import json
import math
import os
import sys

import numpy as np

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import machinekit as mk  # noqa: E402
from machinekit import Box, M, Face, multipart, FACING_Y  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
TEX = os.path.join(ASSETS, 'textures/block/machine')
MODELS = os.path.join(ASSETS, 'models/block/machine')
JAVA_SHAPES = os.path.join(ROOT, 'src/main/java/com/starhaven/block/MachineShapeData.java')
DOC = os.path.join(ROOT, 'docs/art')

FACINGS = ('north', 'east', 'south', 'west')
EXT = {}          # animated textures' first frames (for the contact sheet renders)


# ============================================================================================ decals
# Small hand-placed details painted onto one face. Each takes the Face (w x h, row 0 = top as seen).

def d_vents(n=3, col='graphite_dark', hi='enamel_shade', margin=1):
    def f(img):
        c, h = M[col], M[hi]
        rows = list(range(1 + margin, img.h - 1 - margin, 2))[:n]
        for y in rows:
            img.hline(margin + 1, img.w - 2 - margin, y, c.base)
            img.hline(margin + 1, img.w - 2 - margin, y + 1, h.hi)
    return f


def d_louvres(col='graphite_dark'):
    """Vertical louvre slots across a side panel."""
    def f(img):
        c = M[col]
        for x in range(2, img.w - 2, 2):
            img.vline(x, 2, img.h - 3, c.base)
            img.vline(x + 1, 2, img.h - 3, M['enamel'].hi if col == 'graphite_dark' else c.hi)
    return f


def d_bolts(col='graphite', inset=1):
    def f(img):
        c = M[col]
        for x, y in ((inset, inset), (img.w - 1 - inset, inset), (inset, img.h - 1 - inset), (img.w - 1 - inset, img.h - 1 - inset)):
            img.px(x, y, c.spec if hasattr(c, 'spec') else c.hi)
    return f


def d_stripe(colname, rows=(0,), cols=None):
    def f(img):
        c = M[colname]
        for y in rows:
            if 0 <= y < img.h:
                img.hline(0 if cols is None else cols[0], img.w - 1 if cols is None else cols[1], y, c.base)
    return f


def d_chain(*fns):
    def f(img):
        for fn in fns:
            fn(img)
    return f


def d_plate_grid():
    """Print bed: a fine steel grid with an orange heated border."""
    def f(img):
        o, s = M['orange'], M['steel']
        for x in range(img.w):
            for y in range(img.h):
                if x in (0, img.w - 1) or y in (0, img.h - 1):
                    img.px(x, y, o.lo if (x + y) % 2 else o.base)
                elif x % 3 == 0 or y % 3 == 0:
                    img.px(x, y, s.lo)
                else:
                    img.px(x, y, s.hi if (x + y) % 5 == 0 else s.base)
    return f


def d_dial(needle_frac=0.65):
    """A round pressure dial: white face, tick ring, red needle."""
    def f(img):
        w, h = img.w, img.h
        cx, cy = (w - 1) / 2, (h - 1) / 2
        r = min(w, h) / 2
        for y in range(h):
            for x in range(w):
                d = math.hypot(x - cx, y - cy)
                if d <= r - 0.3:
                    img.px(x, y, mk.hexc('f4f8fa') if d < r - 1.2 else mk.hexc('5b646d'))
                else:
                    img.px(x, y, M['steel'].lo)
        a = math.pi * (0.75 + 1.5 * needle_frac)
        for t in (0.3, 0.6, 0.9):
            img.px(int(round(cx + math.cos(a) * r * t * 0.8)), int(round(cy + math.sin(a) * r * t * 0.8)), M['red'].base)
        img.px(int(round(cx)), int(round(cy)), M['graphite'].base)
    return f


def d_screen_lines(rows, colname='screen_on'):
    def f(img):
        c = M[colname]
        for y, x0, x1, tone in rows:
            img.hline(x0, x1, y, {'hi': c.hi, 'base': c.line, 'spec': c.spec}[tone])
    return f


def d_label(colname, x0, y0, x1, y1):
    def f(img):
        c = M[colname]
        img.rect(x0, y0, x1, y1, c.base)
        img.hline(x0, x1, y0, c.hi)
    return f


def d_handle_slot():
    def f(img):
        g = M['graphite_dark']
        img.hline(2, img.w - 3, img.h // 2, g.base)
    return f


def d_seam_v(x, colname='enamel'):
    def f(img):
        c = M[colname]
        img.vline(x, 1, img.h - 2, c.line)
        img.vline(x + 1, 1, img.h - 2, c.hi)
    return f


def d_seam_h(y, colname='enamel'):
    def f(img):
        c = M[colname]
        img.hline(1, img.w - 2, y, c.line)
        img.hline(1, img.w - 2, y + 1, c.hi)
    return f


def d_tread():
    def f(img):
        s = M['steel']
        for y in range(1, img.h - 1):
            for x in range(1, img.w - 1):
                if (x + 2 * y) % 4 == 0:
                    img.px(x, y, s.hi)
                elif (x + 2 * y) % 4 == 1:
                    img.px(x, y, s.lo)
    return f


# ============================================================================================ machines

class Machine:
    """A machine: boxes (whole model), cells (block cells, cell 0 = the controller/the block), per-cell collision
    boxes (whole-model px), extra models for block entity renderers, and how tags map to block states."""

    def __init__(self, name, boxes, cells=((0, 0, 0),), collide=(), ber=None, compact_scale=None, compact_offset=(0, 0, 0),
                 item_scale=1.0, item_offset=(0, 0, 0), item_tags=('body',), item_display=None):
        self.name = name
        self.boxes = boxes
        self.cells = list(cells)
        self.collide = list(collide)
        self.ber = ber or {}
        self.compact_scale, self.compact_offset = compact_scale, compact_offset
        self.item_scale, self.item_offset, self.item_tags = item_scale, item_offset, item_tags
        self.item_display = item_display


# --------------------------------------------------------------------------------- Battery Bank
def battery_bank():
    b = []
    # rubber feet and a dark plinth with an orange power stripe and the maker's plate
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        b.append(Box((x, 0, z), (x + 2, 1, z + 2), 'rubber'))
    b.append(Box((0, 1, 0), (16, 3, 16), 'graphite', decal={'north': d_chain(d_label('orange', 2, 0, 5, 0), d_label('steel', 10, 0, 13, 0)),
                                                             'south': d_label('orange', 2, 0, 5, 0)}))
    # square-tube frame: four graphite posts, a white enamel top ring (bolted at the corners)
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
        b.append(Box((x, 3, z), (x + 2, 16, z + 2), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((2, 14, 0), (14, 16, 2), 'enamel', decal={'north': d_label('orange', 1, 1, 3, 1)}))
    b.append(Box((2, 14, 14), (14, 16, 16), 'enamel'))
    b.append(Box((0, 14, 2), (2, 16, 14), 'enamel'))
    b.append(Box((14, 14, 2), (16, 16, 14), 'enamel'))
    # enamel side covers between the posts: two short vent slots and a teal service tag
    for x0 in (0, 15):
        face = 'west' if x0 == 0 else 'east'
        b.append(Box((x0, 3, 2), (x0 + 1, 14, 14), 'enamel', decal={face: d_chain(d_vents(2, margin=2), d_label('teal', 2, 8, 4, 8))}))
    # four tall cells (rounded by their bevel), each with a dark collar and two copper terminals
    for i in range(4):
        x = 2 + 3 * i
        b.append(Box((x, 3, 2), (x + 3, 12, 13), 'enamel', decal={'south': d_label('teal', 1, 1, 1, 6)}))
        b.append(Box((x, 12, 2), (x + 3, 13, 13), 'graphite'))
        b.append(Box((x + 1, 13, 4), (x + 2, 14, 5), 'copper'))
        b.append(Box((x + 1, 13, 10), (x + 2, 14, 11), 'copper'))
        # per-cell gauge window frame (dark) — the lit segments are per charge level below
        b.append(Box((x + 1, 3.5, 1.5), (x + 2, 11.5, 2), 'graphite_dark', faces={'south': '-'}))
    # copper bus bar over the + terminals, rubber cable loom over the - terminals with orange ties
    b.append(Box((2.5, 14, 3.5), (13.5, 15, 5.5), 'copper'))
    b.append(Box((2, 14, 9.5), (14, 15.5, 11.5), 'rubber_pipe'))
    for x in (4, 8.5, 12):
        b.append(Box((x - 0.5, 13.75, 9.25), (x + 0.5, 15.75, 11.75), 'orange'))
    # the loom drops down the back into a junction box between the back posts
    b.append(Box((5, 5, 14), (11, 11, 16), 'graphite', decal={'south': d_chain(d_label('orange', 1, 1, 4, 1), d_bolts('steel', 0))}))
    b.append(Box((7, 11, 13), (9, 14, 14.5), 'rubber_pipe'))
    # charge gauges: per cell a column of four segments; level c lights c of them (green), the rest are dark glass
    for c in range(5):
        tag = f'charge_{c}'
        for i in range(4):
            x = 2 + 3 * i
            for s in range(4):
                y0 = 4 + s * 2
                on = s < c
                b.append(Box((x + 1, y0, 1), (x + 2, y0 + 1.5, 1.5), 'gauge_on' if on else 'gauge_off', tag=tag,
                             faces={'south': '-'}))
        # status lamp on the top front rail: red when empty, green when holding energy
        b.append(Box((11, 14.5, -0.5), (12.5, 15.5, 0), 'lamp_green_on' if c > 0 else 'lamp_red_on', tag=tag, faces={'south': '-'}))
    collide = [(0, 0, 0, 16, 16, 16)]
    return Machine('battery_bank', b, collide=collide, item_tags=('body', 'charge_3'))


# --------------------------------------------------------------------------------- Oxygen Generator
def oxygen_generator():
    b = []
    b.append(Box((1, 0, 1), (15, 2, 15), 'graphite', decal={'north': d_label('o2', 9, 0, 12, 0)}))
    # main enamel cabinet at the back, control cabinet forward on the right
    b.append(Box((1, 2, 7), (15, 14, 15), 'enamel', decal={'east': d_louvres(), 'south': d_chain(d_seam_v(7), d_vents(2))}))
    b.append(Box((8, 2, 2), (15, 12, 7), 'enamel', decal={'east': d_vents(4)}))
    b.append(Box((8, 12, 3), (15, 13, 7), 'enamel_shade'))
    # the control face: display recess, pressure dial, toggle switch, O2 label
    b.append(Box((9, 7, 1.5), (15, 11, 2), 'graphite', faces={'south': '-'}))
    b.append(Box((8.5, 2.5, 1), (12.5, 6.5, 2), 'steel', decal={'north': d_dial(0.6)}, faces={'south': '-'}))
    b.append(Box((13, 3, 1.5), (14.5, 6, 2), 'graphite', faces={'south': '-'}))
    b.append(Box((13.25, 4.5, 0.5), (14.25, 5.5, 1.5), 'orange', faces={'south': '-'}))    # switch lever
    # glass electrolysis cell: caps, four tie rods, two electrodes inside
    b.append(Box((1.5, 2, 0.5), (8.5, 3, 7), 'graphite'))
    b.append(Box((1.5, 13, 0.5), (8.5, 14, 7), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((2, 3, 1), (8, 13, 7), 'glass'))
    for x, z in ((1.5, 0.5), (7.5, 0.5)):
        b.append(Box((x, 3, z), (x + 1, 13, z + 1), 'steel'))
    b.append(Box((3.5, 3.5, 3.5), (4.5, 12, 4.5), 'steel'))
    b.append(Box((5.5, 3.5, 3.5), (6.5, 12, 4.5), 'copper'))
    # gas take-off from the cell top into the cabinet, O2 band
    b.append(Box((4.5, 14, 3), (5.5, 15.5, 4), 'steel_pipe'))
    b.append(Box((4.5, 14.5, 4), (5.5, 15.5, 8), 'steel_pipe'))
    b.append(Box((4.25, 14.25, 5), (5.75, 15.75, 6), 'o2'))
    # water inlet from the left side into the cell's bottom cap, water band and a flange
    b.append(Box((0, 3.5, 2.5), (1.5, 5.5, 4.5), 'steel_pipe'))
    b.append(Box((0.5, 3.25, 2.25), (1.25, 5.75, 4.75), 'water_paint'))
    # O2 outlet on top: pipe, band, a handwheel valve
    b.append(Box((10, 14, 9), (12, 15.5, 11), 'steel_pipe'))
    b.append(Box((9.75, 14.25, 8.75), (12.25, 14.75, 11.25), 'o2'))
    b.append(Box((10.5, 15.5, 9.5), (11.5, 16, 10.5), 'steel'))
    b.append(Box((9, 15.5, 9.75), (13, 16, 10.25), 'orange'))
    b.append(Box((10.75, 15.5, 8), (11.25, 16, 12), 'orange'))
    # power gland at the back
    b.append(Box((11, 4, 15), (14, 7, 16), 'graphite', decal={'south': d_label('orange', 0, 0, 2, 0)}))
    # lamps and display: on (running) / off
    for lit in (True, False):
        tag = 'lit' if lit else 'unlit'
        b.append(Box((13, 14, 4), (14, 15, 5), 'lamp_blue_on' if lit else 'lamp_blue_off', tag=tag, faces={'down': '-'}))
        b.append(Box((2.5, 13.5, 6.5), (3.5, 14.5, 7), 'lamp_green_on' if lit else 'lamp_green_off', tag=tag))
    # water level in the cell (0-3) and the O2 buffer bars on the display (0-3, lit while running)
    for w in (1, 2, 3):
        h = 3 * w
        b.append(Box((2.5, 3, 1.5), (7.5, 3 + h, 6.5), 'water', tag=f'water_{w}'))
        b.append(Box((2.5, 3, 1.5), (7.5, 3 + h, 6.5), 'water_bubbles', tag=f'water_{w}_lit'))
    for o in range(4):
        for lit in (True, False):
            tag = f'oxygen_{o}_{"lit" if lit else "unlit"}'
            on = 'screen_on' if lit else 'screen_off'
            b.append(Box((9.5, 7.5, 1), (14.5, 10.5, 1.5), on, tag=tag, faces={'south': '-'},
                         decal={'north': _o2_bars(o, lit)}))
    collide = [(1, 0, 1, 15, 14, 15), (9, 14, 8, 13, 16, 12)]
    return Machine('oxygen_generator', b, collide=collide, item_tags=('body', 'water_2', 'oxygen_2_lit', 'lit'))


def _o2_bars(level, lit):
    def f(img):
        on = M['screen_on' if lit else 'screen_off']
        blue = M['lamp_blue_on' if lit else 'lamp_blue_off']
        img.a[:, :] = on.base
        for i in range(3):
            x0 = i * 2
            col = blue.base if i < level else on.lo
            img.vline(x0, 0, img.h - 1, col)
        img.px(img.w - 1, 0, (on.hi if lit else on.line))
    return f


# --------------------------------------------------------------------------------- Fusion Reactor (2x2x2)
def fusion_reactor():
    b = []
    C = 16    # centre of the 32 px footprint
    # plinth and tread deck
    b.append(Box((1, 0, 1), (31, 2, 31), 'graphite', decal={'north': d_label('orange', 2, 0, 6, 0)}))
    b.append(Box((2, 2, 2), (30, 3, 30), 'steel', decal={'up': d_tread()}))
    # the torus: eight magnet segments (enamel casings with copper coil windings) on an octagon, low on the deck
    ya, yb = 4, 12
    for (x0, z0, x1, z1) in ((11, 2, 21, 8), (11, 24, 21, 30), (2, 11, 8, 21), (24, 11, 30, 21)):
        b.append(Box((x0, ya, z0), (x1, yb, z1), 'enamel'))
        if x1 - x0 > z1 - z0:   # N / S: coil wraps across x
            b.append(Box((14, ya - 1, z0 - 1), (18, yb + 1, z1 + 1), 'copper_coil'))
        else:
            b.append(Box((x0 - 1, ya - 1, 14), (x1 + 1, yb + 1, 18), 'copper_coil'))
    a = 7.78
    for sx, sz in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
        cx, cz = C + sx * a, C + sz * a
        ang = 45 if sx * sz > 0 else -45
        rot = ((cx, 8, cz), 'y', ang)
        b.append(Box((cx - 5, ya, cz - 3), (cx + 5, yb, cz + 3), 'enamel', rot=rot))
        b.append(Box((cx - 2, ya - 1, cz - 4), (cx + 2, yb + 1, cz + 4), 'copper_coil', rot=rot))
    # the containment column rising out of the torus: base cap, a wide glass vessel with four tie rods, top cap;
    # inside, the inert electrode (off) or the plasma (running; the client adds its pulsing sheath)
    b.append(Box((10, 3, 10), (22, 5, 22), 'graphite', decal={'up': d_bolts('steel', 1)}))
    b.append(Box((11, 5, 11), (21, 26, 21), 'glass'))
    for x, z in ((10, 10), (21, 10), (10, 21), (21, 21)):
        b.append(Box((x, 5, z), (x + 1, 26, z + 1), 'steel'))
    b.append(Box((10, 26, 10), (22, 29, 22), 'graphite'))
    b.append(Box((11, 29, 11), (21, 30, 21), 'copper', decal={'up': d_bolts('graphite', 1)}))
    b.append(Box((15, 5, 15), (17, 26, 17), 'graphite', tag='unlit'))
    b.append(Box((14, 5, 14), (18, 15, 18), 'plasma_anim', tag='lit'))
    b.append(Box((14, 15, 14), (18, 26, 18), 'plasma_anim', tag='lit'))
    # coolant: four corner risers with water bands, each feeding the next torus segment
    for x, z in ((2, 2), (27, 2), (27, 27), (2, 27)):
        b.append(Box((x, 3, z), (x + 3, 28, z + 3), 'steel_pipe'))
        for y in (14, 22):
            b.append(Box((x - 0.5, y, z - 0.5), (x + 3.5, y + 2, z + 3.5), 'water_paint'))
    b.append(Box((5, 7, 2.5), (11, 9, 4.5), 'steel_pipe'))         # NW riser -> N segment
    b.append(Box((27.5, 7, 5), (29.5, 9, 11), 'steel_pipe'))       # NE riser -> E segment
    b.append(Box((21, 7, 27.5), (27, 9, 29.5), 'steel_pipe'))      # SE riser -> S segment
    b.append(Box((2.5, 7, 21), (4.5, 9, 27), 'steel_pipe'))        # SW riser -> W segment
    # top crown: perimeter beams with hazard faces, thin struts holding the column cap
    b.append(Box((2, 28, 2), (30, 31, 5), 'graphite', faces={'north': 'hazard'}))
    b.append(Box((2, 28, 27), (30, 31, 30), 'graphite', faces={'south': 'hazard'}))
    b.append(Box((2, 28, 5), (5, 31, 27), 'graphite', faces={'west': 'hazard'}))
    b.append(Box((27, 28, 5), (30, 31, 27), 'graphite', faces={'east': 'hazard'}))
    b.append(Box((5, 29, 15.5), (10, 30, 16.5), 'steel'))
    b.append(Box((22, 29, 15.5), (27, 30, 16.5), 'steel'))
    b.append(Box((15.5, 29, 5), (16.5, 30, 10), 'steel'))
    b.append(Box((15.5, 29, 22), (16.5, 30, 27), 'steel'))
    # fuel intake at the front right: a low hopper with an orange hatch
    b.append(Box((22, 2, 0), (27, 5, 3), 'graphite', decal={'north': d_label('orange', 1, 1, 3, 1)}))
    b.append(Box((22.5, 5, 0.5), (26.5, 5.5, 2.5), 'orange'))
    # control desk at the front left: pedestal, tilted panel with the display and lamps
    b.append(Box((2, 3, 0), (10, 9, 3), 'enamel', decal={'north': d_chain(d_vents(2), d_bolts('enamel_shade', 1))}))
    tilt = ((6, 9, 3), 'x', -22.5)
    b.append(Box((2, 9, 0), (10, 10, 3.5), 'graphite', rot=tilt))
    for lit in (True, False):
        tag = 'lit' if lit else 'unlit'
        b.append(Box((3, 10, 0.5), (7, 10.5, 3), 'screen_on' if lit else 'screen_off', rot=tilt, tag=tag, faces={'down': '-'},
                     decal={'up': d_screen_lines([(1, 1, 2, 'hi'), (1, 3, 3, 'base'), (3, 1, 3, 'hi'), (5, 1, 2, 'base')],
                                                 'screen_on' if lit else 'screen_off')}))
        b.append(Box((8, 10, 1), (9, 10.5, 2), 'lamp_green_on' if lit else 'lamp_green_off', rot=tilt, tag=tag, faces={'down': '-'}))
        b.append(Box((8, 10, 2.5), (9, 10.5, 3), 'lamp_amber_off' if lit else 'lamp_amber_on', rot=tilt, tag=tag, faces={'down': '-'}))
        b.append(Box((28, 31, 3), (29, 32, 4), 'lamp_amber_on' if lit else 'lamp_amber_off', tag=tag))
    collide = [(0, 0, 0, 32, 13, 32), (10, 13, 10, 22, 30, 22), (2, 13, 2, 5, 31, 5), (27, 13, 2, 30, 31, 5),
               (2, 13, 27, 5, 31, 30), (27, 13, 27, 30, 31, 30), (2, 28, 2, 30, 31, 30)]
    ber = {'core': [Box((12.5, 5.5, 12.5), (19.5, 15.5, 19.5), 'plasma_sheath', faces={'up': '-'}),
                    Box((12.5, 15.5, 12.5), (19.5, 25.5, 19.5), 'plasma_sheath', faces={'down': '-'})]}
    cells = [(x, y, z) for y in (0, 1) for z in (0, 1) for x in (0, 1)]
    return Machine('fusion_reactor', b, cells=cells, collide=collide, ber=ber, compact_scale=0.5,
                   item_scale=0.5, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Wind Turbine (1x3x1)
def wind_turbine():
    b = []
    # foundation and inverter cabinet
    b.append(Box((0, 0, 0), (16, 2, 16), 'graphite', decal={'up': d_bolts('steel', 1), 'north': d_label('hazard', 0, 0, 15, 0)}))
    b.append(Box((2, 2, 2), (14, 10, 14), 'enamel', decal={'east': d_louvres(), 'west': d_louvres(), 'south': d_vents(3)}))
    b.append(Box((3, 3, 1.5), (13, 9, 2), 'enamel_shade', faces={'south': '-'}, decal={'north': d_seam_v(6, 'enamel_shade')}))
    b.append(Box((11, 4.5, 1), (12, 7.5, 1.5), 'steel', faces={'south': '-'}))            # door handle
    b.append(Box((3.5, 3.5, 1), (6.5, 5.5, 1.5), 'graphite', faces={'south': '-'}, decal={'north': d_vents(1, margin=0)}))
    b.append(Box((14, 3, 6), (15.5, 5, 9), 'rubber_pipe'))                                 # cable gland
    b.append(Box((14.5, 1, 6.5), (15.5, 3, 8.5), 'rubber_pipe'))
    for lit in (True, False):
        tag = 'lit' if lit else 'unlit'
        b.append(Box((7, 6, 1), (10, 8, 1.5), 'screen_on' if lit else 'screen_off', tag=tag, faces={'south': '-'},
                     decal={'north': d_screen_lines([(0, 0, 1, 'hi'), (1, 0, 2, 'hi')] if lit else [], 'screen_on' if lit else 'screen_off')}))
    # mast flange, tapered mast with a warning band and a ladder on the back
    b.append(Box((4, 10, 4), (12, 12, 12), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((5, 12, 5), (11, 24, 11), 'enamel'))
    b.append(Box((4.5, 20, 4.5), (11.5, 22, 11.5), 'orange'))
    b.append(Box((6, 24, 6), (10, 36, 10), 'enamel'))
    b.append(Box((5.5, 30, 5.5), (10.5, 31, 10.5), 'graphite'))
    for x in (6, 9):
        b.append(Box((x, 12, 12), (x + 1, 35, 13), 'steel'))
    for y in range(14, 35, 3):
        b.append(Box((7, y, 12), (9, y + 0.5, 12.5), 'steel'))
    for y in (16, 27, 33):
        b.append(Box((6.5, y, 10), (9.5, y + 1, 12), 'graphite'))                          # ladder standoffs
    # yaw bearing, nacelle with a cooling grille, nose collar, tail vane, aviation lamp and anemometer
    b.append(Box((5, 36, 5), (11, 38, 11), 'graphite'))
    b.append(Box((5, 38, 3), (11, 44, 14), 'enamel', decal={'east': d_vents(2), 'west': d_vents(2), 'up': d_seam_h(5)}))
    b.append(Box((5.5, 38.5, 14), (10.5, 43.5, 15), 'enamel_shade'))
    b.append(Box((6, 39, 2.5), (10, 43, 3), 'graphite'))
    b.append(Box((7.5, 44, 12), (8.5, 46, 15.5), 'orange'))
    b.append(Box((7, 39, 15), (9, 42, 16), 'graphite'))
    b.append(Box((6, 44, 9), (8, 45, 11), 'lamp_red_on'))
    b.append(Box((9, 44, 6), (10, 45.5, 7), 'steel'))
    collide = [(0, 0, 0, 16, 10, 16), (4, 10, 4, 12, 12, 12), (5, 12, 5, 11, 36, 11), (5, 36, 3, 11, 44, 15)]
    # the rotor (BER): hub in its own model around the pivot (8, 8, 8); one blade pointing +y, drawn three times.
    # Pivot in the turbine: (8, 41, 1) — the blades sweep x -14..30, y 18..64 (the clearance cells of MachineForms.WIND)
    hub = [Box((5, 5, 6.5), (11, 11, 9.5), 'enamel'),
           Box((6, 6, 4.5), (10, 10, 6.5), 'enamel'),
           Box((7, 7, 3.5), (9, 9, 4.5), 'orange'),
           Box((4.5, 4.5, 9.5), (11.5, 11.5, 10.5), 'graphite')]
    pitch = ((8, 13, 8.5), 'y', 22.5)
    blade = [Box((7, 10, 7.5), (9, 13, 9.5), 'graphite'),
             Box((5.5, 13, 8), (10.5, 19, 9), 'enamel', rot=pitch),
             Box((6, 19, 8), (10, 25, 9), 'enamel', rot=pitch),
             Box((6.5, 25, 8), (9.5, 29, 9), 'enamel', rot=pitch),
             Box((7, 29, 8), (9, 30.5, 9), 'orange', rot=pitch)]
    ber = {'hub': hub, 'blade': blade}
    # the item shows the rotor too (static, three flat blades: up and two at +-45 degrees below the hub)
    b.append(Box((5, 38, -2), (11, 44, 2), 'enamel', tag='item'))
    b.append(Box((7, 40, -3), (9, 42, -2), 'orange', tag='item'))
    b.append(Box((6.5, 44, 0), (9.5, 60, 1), 'enamel', tag='item'))
    b.append(Box((6.5, 60, 0), (9.5, 63, 1), 'orange', tag='item'))
    for ang in (45, -45):
        rz = ((8, 41, 0.5), 'z', ang)
        b.append(Box((6.5, 22, 0), (9.5, 38, 1), 'enamel', rot=rz, tag='item'))
        b.append(Box((6.5, 19, 0), (9.5, 22, 1), 'orange', rot=rz, tag='item'))
    cells = [(0, 0, 0), (0, 1, 0), (0, 2, 0)]
    return Machine('wind_turbine', b, cells=cells, collide=collide, ber=ber, compact_scale=1 / 3,
                   compact_offset=(16 / 3, 0, 16 / 3), item_scale=1 / 3, item_offset=(16 / 3, 0, 16 / 3),
                   item_tags=('body', 'lit', 'item'), item_display={'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]},
                                                                   'fixed': {'rotation': [0, 0, 0], 'translation': [0, 0, 0], 'scale': [0.9, 0.9, 0.9]}})


# --------------------------------------------------------------------------------- Fabricator
def fabricator():
    b = []
    b.append(Box((1, 0, 1), (15, 1, 15), 'graphite_dark'))                                 # toe kick
    b.append(Box((0, 1, 1), (16, 9, 15), 'enamel', decal={'east': d_vents(3), 'west': d_seam_v(7)}))
    # back: a service hatch with a pull and the power/data gland
    b.append(Box((2, 2.5, 15), (9, 8, 15.5), 'enamel_shade', faces={'north': '-'}, decal={'south': d_vents(2)}))
    b.append(Box((11, 3, 15), (14, 6, 16), 'graphite', faces={'north': '-'}, decal={'south': d_label('orange', 0, 0, 2, 0)}))
    b.append(Box((12, 6, 15.25), (13, 9, 15.75), 'rubber_pipe'))
    # drawers (raised fronts with steel pulls) and the control screen in a graphite bezel
    for y0 in (1.5, 5):
        b.append(Box((1, y0, 0.5), (7.5, y0 + 3, 1), 'enamel', faces={'south': '-'}))
        b.append(Box((2.5, y0 + 1.25, 0), (6, y0 + 1.75, 0.5), 'steel', faces={'south': '-'}))
    b.append(Box((8.5, 1.5, 0.5), (15, 8.5, 1), 'graphite', faces={'south': '-'}))
    b.append(Box((13, 2.25, 0.25), (14.25, 3.5, 0.5), 'orange', faces={'south': '-'}))          # e-stop
    # worktop, print bed, gantry posts and rails
    b.append(Box((0, 9, 0), (16, 10, 16), 'graphite', decal={'north': d_stripe('steel', rows=(0,))}))
    b.append(Box((3, 10, 3), (13, 10.5, 13), 'steel', decal={'up': d_plate_grid()}))
    for x, z in ((0, 1), (14, 1), (0, 13), (14, 13)):
        b.append(Box((x, 10, z), (x + 2, 14, z + 2), 'graphite'))
    for x in (0, 14):
        b.append(Box((x, 14, 1), (x + 2, 15, 15), 'steel'))
    # cable carrier along the left rail
    b.append(Box((0.25, 12, 3), (1.25, 13.5, 13), 'rubber'))
    # screen (dim when idle, bright while working) and the parked gantry when idle
    for w in (True, False):
        tag = 'working' if w else 'idle'
        b.append(Box((9.5, 2.5, 0), (14.5, 7.5, 0.5), 'screen_on', tag=tag, faces={'south': '-'},
                     decal={'north': _fab_screen(w)}))
        b.append(Box((12, 9.25, -0.25), (13, 10, 0), 'lamp_amber_on' if w else 'lamp_green_on', tag=tag, faces={'south': '-'}))
    # the gantry (BER model while working, baked parked at the back while idle): bridge on the rails and the head
    bridge = [Box((0, 15, 0), (2, 16, 3), 'graphite'), Box((14, 15, 0), (16, 16, 3), 'graphite'),
              Box((2, 15, 1), (14, 16, 2), 'steel_pipe')]
    head = [Box((-1.5, 13, -1.5), (1.5, 16.5, 1.5), 'enamel', decal={'north': d_label('orange', 0, 0, 2, 0)}),
            Box((-0.5, 11.5, -0.5), (0.5, 13, 0.5), 'steel'),
            Box((-1, 16.5, -1), (1, 17, 1), 'rubber')]
    nozzle_lamp = [Box((-1, 12.5, -1), (1, 13, 1), 'lamp_cyan_on', faces={'up': '-'})]
    parked_z, parked_x = 12, 4
    for p in bridge:
        b.append(p.copy(f=[p.f[0], p.f[1], p.f[2] + parked_z], t=[p.t[0], p.t[1], p.t[2] + parked_z], tag='idle'))
    for p in head:
        b.append(p.copy(f=[p.f[0] + parked_x, p.f[1], p.f[2] + parked_z + 1.5], t=[p.t[0] + parked_x, p.t[1], p.t[2] + parked_z + 1.5], tag='idle'))
    collide = [(0, 0, 0, 16, 10, 16), (0, 10, 1, 2, 15, 15), (14, 10, 1, 16, 15, 15)]
    ber = {'bridge': bridge, 'head': [h.copy(f=[h.f[0] + 8, h.f[1], h.f[2] + 8], t=[h.t[0] + 8, h.t[1], h.t[2] + 8]) for h in head],
           'nozzle': [h.copy(f=[h.f[0] + 8, h.f[1], h.f[2] + 8], t=[h.t[0] + 8, h.t[1], h.t[2] + 8]) for h in nozzle_lamp]}
    return Machine('fabricator', b, collide=collide, ber=ber, item_tags=('body', 'idle'))


def _fab_screen(working):
    def f(img):
        on = M['screen_on']
        img.a[:, :] = on.base
        img.frame(0, 0, img.w - 1, img.h - 1, on.lo, on.lo)
        if working:
            img.hline(1, 3, 1, on.hi)
            img.hline(1, 2, 2, on.line)
            img.rect(1, img.h - 2, 2, img.h - 2, M['lamp_amber_on'].base)
            img.hline(3, img.w - 2, img.h - 2, on.lo)
        else:
            img.hline(1, 2, 1, on.line)
            img.px(1, img.h - 2, on.line)
    return f


MACHINES = [battery_bank, oxygen_generator, fusion_reactor, wind_turbine, fabricator]


# ============================================================================================ animated textures

def animated_textures():
    """The three animated strips (16 x 16 frames, .mcmeta): electrolysis bubbles, plasma, plasma sheath. Every
    pixel follows a rule (bubble columns rising at set speeds, sine-wave filaments), nothing random. Returns
    {texture ref: first frame} for the contact sheet."""
    os.makedirs(TEX, exist_ok=True)
    first = {}
    # -- bubbles: water darkening with depth, five bubble columns rising at 1 px per frame (two per frame on two)
    frames = 16
    img = Image.new('RGBA', (16, 16 * frames))
    cols = [(1, 0, 1), (3, 5, 1), (4, 11, 2), (8, 3, 1), (11, 9, 2), (13, 1, 1), (6, 13, 1), (14, 7, 2)]
    for f in range(frames):
        for y in range(16):
            t = y / 15
            base = mk.blend(mk.hexc('4fa3d6', 160), mk.hexc('1f5a92', 175), t)
            for x in range(16):
                img.putpixel((x, f * 16 + y), base)
        for x, y0, speed in cols:
            y = (y0 - f * speed) % 16
            img.putpixel((x, f * 16 + y), mk.hexc('e6faff', 235))
            if y + 1 < 16:
                img.putpixel((x, f * 16 + y + 1), mk.hexc('9fdcf6', 205))
    img.save(os.path.join(TEX, 'electrolysis_bubbles.png'))
    write_mcmeta('electrolysis_bubbles', 2)
    first['starhaven:block/machine/electrolysis_bubbles'] = img.crop((0, 0, 16, 16))
    # -- plasma: violet-white filaments twisting upward
    for name, alpha, frames in (('fusion_plasma', 255, 16), ('fusion_plasma_sheath', 150, 16)):
        img = Image.new('RGBA', (16, 16 * frames))
        if name == 'fusion_plasma':
            hot, mid, cool = mk.hexc('fbf2ff'), mk.hexc('d9a8ff'), mk.hexc('9a55f0')
        else:   # drawn additively by the client: dark violet adds a soft glow, never white
            hot, mid, cool = mk.hexc('b47cf0'), mk.hexc('7a3cc8'), mk.hexc('3a1670')
        for f in range(frames):
            ph = f / frames * 2 * math.pi
            for y in range(16):
                for x in range(16):
                    v = 0.5 + 0.5 * math.sin(x * 0.9 + y * 0.55 + ph * 2) * math.cos(x * 0.35 - y * 0.4 + ph)
                    c = hot if v > 0.78 else (mid if v > 0.42 else cool)
                    a = alpha if name == 'fusion_plasma' else int(alpha * (0.55 + 0.45 * v))
                    img.putpixel((x, f * 16 + y), c[:3] + (a,))
        img.save(os.path.join(TEX, name + '.png'))
        write_mcmeta(name, 3)
        first[f'starhaven:block/machine/{name}'] = img.crop((0, 0, 16, 16))
    return first


def write_mcmeta(name, frametime):
    with open(os.path.join(TEX, name + '.png.mcmeta'), 'w') as fh:
        json.dump({'animation': {'frametime': frametime, 'interpolate': False}}, fh, indent=1)
        fh.write('\n')

# BER models of a compact (old single-block) machine are scaled like the body (about the model origin plus the compact
# offset), except the rotor, which the renderer places at its own pivot (scaled about its centre 8, 8, 8)
BER_PIVOTED = {('wind_turbine', 'hub'), ('wind_turbine', 'blade')}

LANG = {
    'block.starhaven.fusion_reactor_part': 'Fusion Reactor',
    'block.starhaven.wind_turbine_part': 'Wind Turbine',
    'machine.starhaven.size.fusion_reactor': 'The Fusion Reactor needs a clear 2 × 2 × 2 space: it extends to the right and back from where you place it.',
    'machine.starhaven.size.wind_turbine': 'The Wind Turbine needs a clear column 3 blocks tall and room for its blades around the top two blocks.',
    'machine.starhaven.blocked_block': 'In the way: the block at %s.',
    'machine.starhaven.blocked_entity': 'Someone or something is standing in the way at %s.',
    'machine.starhaven.blocked_world': 'It would leave the world at %s.',
    'tooltip.starhaven.fusion_reactor.size': 'Takes 2 × 2 × 2 blocks: place it at its front-left corner, it extends right and back. Coolant counts on any side of the whole machine.',
    'tooltip.starhaven.wind_turbine.size': '3 blocks tall (foundation, mast, nacelle). Its blades turn in the 3 × 3 square around the top: keep it clear.',
    'status.starhaven.env_gen.wind_blocked': 'Blades blocked: keep the 3 × 3 square around the top of the turbine clear.',
}
PARTS = ['starhaven:fusion_reactor_part', 'starhaven:wind_turbine_part']


def data_files():
    """Lang keys and block tags for the new part blocks (merged, never removing anything)."""
    lang = os.path.join(ASSETS, 'lang/en_us.json')
    with open(lang, encoding='utf-8') as fh:
        d = json.load(fh)
    d.update(LANG)
    with open(lang, 'w', encoding='utf-8') as fh:
        json.dump(d, fh, indent=2, ensure_ascii=False)
        fh.write('\n')
    res = os.path.join(ROOT, 'src/main/resources/data')
    for path in (os.path.join(res, 'starhaven/tags/block/power_conductors.json'),
                 os.path.join(res, 'minecraft/tags/block/mineable/pickaxe.json')):
        with open(path, encoding='utf-8') as fh:
            tag = json.load(fh)
        for v in PARTS:
            if v not in tag['values']:
                tag['values'].append(v)
        with open(path, 'w', encoding='utf-8') as fh:
            json.dump(tag, fh, indent=2, ensure_ascii=False)
            fh.write('\n')


# ============================================================================================ build

def build(m):
    """Writes textures, models, blockstates, item model; returns (models for the sheet, atlas pages)."""
    atlas = mk.Atlas(m.name)
    vis = mk.visible(m.boxes)
    multi = len(m.cells) > 1
    cell_index = {c: i for i, c in enumerate(m.cells)}
    groups = {}          # (cell, tag) -> [element json]
    for b in vis:
        if b.tag == 'item':          # item-only parts (a static rotor on the turbine's item)
            continue
        if not multi or b.rot or b.tag != 'body':
            if multi and b.rot and b.tag == 'body':
                c = tuple(int(math.floor(((b.f[i] + b.t[i]) / 2) / 16)) for i in range(3))
                cell = cell_index[c]
                off = [-16 * c[i] for i in range(3)]
            else:
                cell, off = 0, [0, 0, 0]
            e = mk.element_json(b, atlas)
            if e is None:
                continue
            if off != [0, 0, 0]:
                e = shift(e, off)
            groups.setdefault((cell, b.tag), []).append(e)
            continue
        for c, piece in mk.split_box(b):
            e = mk.element_json(piece, atlas)
            if e is None:
                continue
            groups.setdefault((cell_index[c], b.tag), []).append(shift(e, [-16 * c[i] for i in range(3)]))
    outdir = os.path.join(MODELS, m.name)
    os.makedirs(outdir, exist_ok=True)
    for f in os.listdir(outdir):
        os.remove(os.path.join(outdir, f))
    names = {}
    for (cell, tag), els in sorted(groups.items()):
        nm = f'{tag}_c{cell}' if multi else tag
        jm = mk.model_json(els, atlas)
        assert mk.bounds_ok(els), (m.name, nm)
        write(os.path.join(outdir, nm + '.json'), jm)
        names[(cell, tag)] = f'starhaven:block/machine/{m.name}/{nm}'
    # compact form (an old single-block machine kept whole) and the item model: scaled copies of the whole machine
    sheet_models = {}
    if m.compact_scale:
        comp = {}
        for b in vis:
            if b.tag == 'item':
                continue
            sb = mk.scaled([b], m.compact_scale, m.compact_offset)[0]
            e = mk.scaled_element(sb, b, atlas)
            if e:
                comp.setdefault(b.tag, []).append(e)
        for tag, els in comp.items():
            write(os.path.join(outdir, f'compact_{tag}.json'), mk.model_json(els, atlas))
            names[('compact', tag)] = f'starhaven:block/machine/{m.name}/compact_{tag}'
    item_els = []
    for b in vis:
        if b.tag not in m.item_tags:
            continue
        if m.item_scale != 1.0:
            sb = mk.scaled([b], m.item_scale, m.item_offset)[0]
            e = mk.scaled_element(sb, b, atlas)
        else:
            e = mk.element_json(b, atlas)
        if e:
            item_els.append(e)
    im = mk.model_json(item_els, atlas)
    if m.item_display:
        im['display'] = m.item_display
    write(os.path.join(outdir, 'item.json'), im)
    write(os.path.join(ASSETS, 'models/item', m.name + '.json'), {'parent': f'starhaven:block/machine/{m.name}/item'})
    # BER models (pivot conventions in the renderers)
    for nm, boxes in m.ber.items():
        els = [e for e in (mk.element_json(x, atlas) for x in mk.visible(boxes)) if e]
        assert mk.bounds_ok(els), (m.name, nm)
        write(os.path.join(outdir, f'ber_{nm}.json'), mk.model_json(els, atlas))
        if m.compact_scale:
            k = m.compact_scale
            off = (8 - 8 * k,) * 3 if (m.name, nm) in BER_PIVOTED else m.compact_offset
            sc = [e for e in (mk.scaled_element(mk.scaled([x], k, off)[0], x, atlas) for x in mk.visible(boxes)) if e]
            write(os.path.join(outdir, f'ber_{nm}_compact.json'), mk.model_json(sc, atlas))
    atlas.save(TEX)
    blockstates(m, names)
    pages = {atlas.texture_name(i): p for i, p in enumerate(atlas.pages)}
    for i, p in enumerate(atlas.pages):
        pages[f'#p{i}'] = p
    for ref, im in EXT.items():
        big = np.array(im.resize((64, 64), Image.NEAREST).convert('RGBA'))
        pages[ref] = big
        for mm in M.values():
            if mm.texture == ref:
                pages['#' + mm.name] = big
    return names, pages


def shift(e, off):
    e = json.loads(json.dumps(e))
    e['from'] = [mk.r4(e['from'][i] + off[i]) for i in range(3)]
    e['to'] = [mk.r4(e['to'][i] + off[i]) for i in range(3)]
    if 'rotation' in e:
        e['rotation']['origin'] = [mk.r4(e['rotation']['origin'][i] + off[i]) for i in range(3)]
    return e


def blockstates(m, names):
    bs = os.path.join(ASSETS, 'blockstates')
    n = m.name
    parts = []
    if n == 'battery_bank':
        for f in FACINGS:
            parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
            for c in range(5):
                parts.append(({'facing': f, 'charge': c}, names[(0, f'charge_{c}')], FACING_Y[f]))
    elif n == 'oxygen_generator':
        for f in FACINGS:
            parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
            for lit in (True, False):
                parts.append(({'facing': f, 'lit': lit}, names[(0, 'lit' if lit else 'unlit')], FACING_Y[f]))
                for o in range(4):
                    parts.append(({'facing': f, 'lit': lit, 'oxygen': o}, names[(0, f'oxygen_{o}_{"lit" if lit else "unlit"}')], FACING_Y[f]))
            for w in (1, 2, 3):
                parts.append(({'facing': f, 'water': w, 'lit': False}, names[(0, f'water_{w}')], FACING_Y[f]))
                parts.append(({'facing': f, 'water': w, 'lit': True}, names[(0, f'water_{w}_lit')], FACING_Y[f]))
    elif n == 'fabricator':
        for f in FACINGS:
            parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
            for w in (True, False):
                parts.append(({'facing': f, 'working': w}, names[(0, 'working' if w else 'idle')], FACING_Y[f]))
    elif n in ('fusion_reactor', 'wind_turbine'):
        part_parts = []
        for f in FACINGS:
            y = FACING_Y[f]
            parts.append(({'facing': f, 'assembled': False}, names[('compact', 'body')], y))
            for lit in (True, False):
                parts.append(({'facing': f, 'assembled': False, 'lit': lit}, names[('compact', 'lit' if lit else 'unlit')], y))
                parts.append(({'facing': f, 'assembled': True, 'lit': lit}, names[(0, 'lit' if lit else 'unlit')], y))
            parts.append(({'facing': f, 'assembled': True}, names[(0, 'body')], y))
            for ci in range(1, len(m.cells)):
                if (ci, 'body') in names:
                    part_parts.append(({'facing': f, 'part': ci}, names[(ci, 'body')], y))
        write(os.path.join(bs, n + '_part.json'), multipart(part_parts))
    write(os.path.join(bs, n + '.json'), multipart(parts))


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        json.dump(obj, fh, indent=1)
        fh.write('\n')


# ============================================================================================ collision shapes (Java)

def java_shapes(machines):
    lines = ['package com.starhaven.block;', '', 'import java.util.Map;', '',
             '/**', ' * GENERATED by tools/art/generate_machine_models.py — do not edit. Collision/selection boxes of the shaped',
             ' * machines, in model pixels for the north-facing block (rotated per facing by {@link MachineShapes}). Keys:',
             ' * {@code <block>} for single-block machines, {@code <block>/<cell>} for a multi-block cell (0 = controller),',
             ' * {@code <block>/compact} for the compact form of an old single-block machine.', ' */',
             'public final class MachineShapeData {', '', '    private MachineShapeData() {}', '',
             '    public static final Map<String, double[][]> BOXES = Map.ofEntries(']
    entries = []
    for m in machines:
        if len(m.cells) == 1:
            entries.append((m.name, [list(c) for c in m.collide]))
            continue
        for ci, cell in enumerate(m.cells):
            boxes = []
            for c in m.collide:
                lo = [max(c[i], cell[i] * 16) for i in range(3)]
                hi = [min(c[i + 3], cell[i] * 16 + 16) for i in range(3)]
                if all(hi[i] - lo[i] > 1e-6 for i in range(3)):
                    boxes.append([lo[i] - cell[i] * 16 for i in range(3)] + [hi[i] - cell[i] * 16 for i in range(3)])
            entries.append((f'{m.name}/{ci}', boxes))
        k, off = m.compact_scale, m.compact_offset
        entries.append((f'{m.name}/compact', [[c[i] * k + off[i] for i in range(3)] + [c[i + 3] * k + off[i] for i in range(3)]
                                             for c in m.collide]))
    out = []
    for key, boxes in entries:
        rows = ', '.join('{' + ', '.join(f'{v:g}' for v in b) + '}' for b in boxes)
        out.append(f'        Map.entry("{key}", new double[][]{{{rows}}})')
    lines.append(',\n'.join(out))
    lines += ['    );', '}', '']
    with open(JAVA_SHAPES, 'w') as fh:
        fh.write('\n'.join(lines))


# ============================================================================================ contact sheet

def load_model(ref):
    ns, path = ref.split(':')
    with open(os.path.join(ASSETS, 'models', path + '.json')) as fh:
        return json.load(fh)


def placed(m, names, state, yrot=0):
    """Models making up a machine in a state, as [(json, offset px, yrot)] for the renderer."""
    out = []
    multi = len(m.cells) > 1
    for (cell, tag), ref in names.items():
        if cell == 'compact':
            continue
        if tag != 'body' and tag not in state:
            continue
        c = m.cells[cell] if multi else (0, 0, 0)
        out.append((load_model(ref), (c[0] * 16, c[1] * 16, c[2] * 16), yrot))
    return out


def ber_placed(m, state):
    out = []
    if m.name == 'wind_turbine':
        hub = load_model(f'starhaven:block/machine/wind_turbine/ber_hub')
        bl = load_model(f'starhaven:block/machine/wind_turbine/ber_blade')
        piv = (8, 41, 1)
        out.append((hub, (piv[0] - 8, piv[1] - 8, piv[2] - 8), 0))
        for ang in (0, 120, 240):
            out.append((rot_z(bl, ang + 15), (piv[0] - 8, piv[1] - 8, piv[2] - 8), 0))
    if m.name == 'fusion_reactor' and 'lit' in state:
        out.append((load_model('starhaven:block/machine/fusion_reactor/ber_core'), (0, 0, 0), 0))
    if m.name == 'fabricator' and 'working' in state:
        out.append((load_model('starhaven:block/machine/fabricator/ber_bridge'), (0, 0, 5), 0))
        out.append((load_model('starhaven:block/machine/fabricator/ber_head'), (-1, 0, 5 + 1.5 - 8), 0))
        out.append((load_model('starhaven:block/machine/fabricator/ber_nozzle'), (-1, 0, 5 + 1.5 - 8), 0))
    return out


def rot_z(model, ang):
    """A copy of a model turned about z through (8, 8) — for the sheet only (the BER turns the real model)."""
    m = json.loads(json.dumps(model))
    for e in m['elements']:
        e['_zr'] = math.radians(ang)
    return m


def contact_sheet(results):
    fnt, small = mk.font(18), mk.font(13)
    rows = []
    for m, names, pages, states in results:
        tiles = []
        for label, st, dark, yaw in states:
            models = placed(m, names, st) + ber_placed(m, st)
            img = mk.render(models, pages, scale=6 if len(m.cells) == 1 else 4, yaw=yaw, pitch=26, dark=dark)
            tiles.append((label, img))
        rows.append((m.name, tiles, pages))
    W = 40 + max(sum(t.width + 24 for _, t in tiles) + 240 for _, tiles, _ in rows)
    H = 60 + sum(max(t.height for _, t in tiles) + 60 for _, tiles, _ in rows)
    sheet = Image.new('RGB', (W, H), (30, 34, 40))
    dr = ImageDraw.Draw(sheet)
    dr.text((20, 14), 'Starhaven Stage 7 machine models - pilot (tools/art/generate_machine_models.py)', fill=(220, 226, 232), font=fnt)
    y = 52
    for name, tiles, pages in rows:
        dr.text((20, y), name, fill=(200, 214, 228), font=fnt)
        x = 20
        th = max(t.height for _, t in tiles)
        for label, t in tiles:
            sheet.paste(t, (x, y + 26))
            dr.text((x, y + 30 + th), label, fill=(170, 180, 190), font=small)
            x += t.width + 24
        # first texture page at 3x
        p = Image.fromarray([v for k, v in pages.items() if k.startswith('#p')][0], 'RGBA').resize((192, 192), Image.NEAREST)
        bgp = Image.new('RGB', p.size, (60, 64, 70))
        bgp.paste(p, (0, 0), p)
        sheet.paste(bgp, (x + 10, y + 26))
        y += th + 60
    os.makedirs(DOC, exist_ok=True)
    sheet.save(os.path.join(DOC, 'contact_sheet_machines_pilot.png'))


def main():
    results = []
    EXT.update(animated_textures())
    machines = [fn() for fn in MACHINES]
    for m in machines:
        names, pages = build(m)
        if m.name == 'battery_bank':
            states = [('empty', {'charge_0'}, False, 35), ('3/4 charged', {'charge_3'}, False, 35),
                      ('full, dark room', {'charge_4'}, True, 35), ('back', {'charge_4'}, False, 200)]
        elif m.name == 'oxygen_generator':
            states = [('off, dry', {'unlit', 'oxygen_0_unlit'}, False, 35), ('running', {'lit', 'water_2_lit', 'oxygen_2_lit'}, False, 35),
                      ('running, dark', {'lit', 'water_3_lit', 'oxygen_3_lit'}, True, 35), ('back', {'lit', 'water_1_lit', 'oxygen_1_lit'}, False, 210)]
        elif m.name == 'fusion_reactor':
            states = [('off', {'unlit'}, False, 35), ('running', {'lit'}, False, 35), ('running, dark', {'lit'}, True, 35),
                      ('back', {'lit'}, False, 210)]
        elif m.name == 'wind_turbine':
            states = [('off', {'unlit'}, False, 35), ('running', {'lit'}, False, 35), ('dark', {'lit'}, True, 35),
                      ('back', {'lit'}, False, 210)]
        else:
            states = [('idle', {'idle'}, False, 35), ('working', {'working'}, False, 35), ('working, dark', {'working'}, True, 35),
                      ('back', {'idle'}, False, 210)]
        results.append((m, names, pages, states))
    java_shapes(machines)
    data_files()
    contact_sheet(results)
    print('machines:', ', '.join(m.name for m in machines))


if __name__ == '__main__':
    main()
