#!/usr/bin/env python3
"""Stage 7G machine models (workstream 7G, industry and automation), in the approved Stage 7 pilot style
(docs/STAGE7_ART_DIRECTION.md), built with the same kit as the pilot (tools/art/machinekit.py and the decals and
builder of tools/art/generate_machine_models.py):

  crop_harvester     cabinet + harvesting reel on the field side + the sensor mast whose lens watches the field (hero)
  excavator          heavy base + drill tower over the pit side: motor, spindle and bit (hero), hazard band
  transfer_node      a small nozzle: flange on the source side, body with a flow band, nozzle out of the front (6 facings)
  sorting_hub        a junction box: a round port on every face (hero), corner frame, index screen on top
  storage_vault      a drawer cabinet: six drawer fronts with pulls and label plates (hero), index screen
  induction_furnace  a crucible in copper induction coils (hero) glowing through the front window, flue on top
  auto_fabricator    a cabinet with a glass enclosure holding a print bed and an arm with a lit tool head (hero)

State wiring (server-set, from real state): facing (horizontal; the node: all six), lit (working) -> lamps, screens,
the furnace's glow and the fabricator's tool lamp.

Run:  python3 tools/art/generate_automation_models.py
      -> models/block/machine/<machine>/*.json, textures/block/machine/<machine>_<n>.png, blockstates/<block>.json,
         models/item/<block>.json, src/main/java/com/starhaven/block/AutomationShapeData.java (collision boxes),
         docs/art/contact_sheet_automation.png (inspect before committing)
Original work; nothing taken from any other mod.
"""
import json
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import machinekit as mk  # noqa: E402
from machinekit import Box, M, FACING_Y  # noqa: E402
import generate_machine_models as gm  # noqa: E402
from generate_machine_models import (Machine, d_vents, d_louvres, d_bolts, d_stripe, d_chain, d_dial, d_label,  # noqa: E402
                                     d_seam_v, d_seam_h, d_tread)

ROOT = gm.ROOT
ASSETS = gm.ASSETS
JAVA_SHAPES = os.path.join(ROOT, 'src/main/java/com/starhaven/block/AutomationShapeData.java')
DOC = gm.DOC
FACINGS = ('north', 'east', 'south', 'west')


def lit_pair(box_on, box_off):
    """A part that has an on look (tag lit) and an off look (tag unlit)."""
    a = box_on.copy()
    a.tag = 'lit'
    b = box_off.copy()
    b.tag = 'unlit'
    return [a, b]


def lamp(f, t, colour, faces=None):
    return lit_pair(Box(f, t, f'lamp_{colour}_on', faces=faces), Box(f, t, f'lamp_{colour}_off', faces=faces))


def d_produce():
    """Harvested produce in the bin: a rule-placed pattern of wheat-gold, carrot-orange and leaf-green pixels."""
    def f(img):
        cols = [mk.hexc('d9b84a'), mk.hexc('e08a2e'), mk.hexc('6fae3c'), mk.hexc('c9a23a')]
        for y in range(img.h):
            for x in range(img.w):
                img.px(x, y, cols[(x * 3 + y * 5) % 4])
    return f


def d_lines(ys, colname='screen_on'):
    """Display content: bright text lines at the given rows, alternating lengths (a rule, not noise)."""
    def f(img):
        c = M[colname]
        for i, y in enumerate(ys):
            if 0 <= y < img.h:
                img.hline(0, max(0, img.w - 1 - (i % 2) * max(1, img.w // 3)), y, c.hi)
    return f


def d_label_plate():
    """A drawer's label plate: white card with two dark text lines."""
    def f(img):
        img.a[:, :] = mk.hexc('f4f8fa')
        if img.h >= 2:
            img.hline(1, max(1, img.w - 3), img.h // 2, M['graphite'].hi)
    return f


def d_arrow_band():
    """A flow band: teal chevrons pointing to the front (north)."""
    def f(img):
        t = M['teal']
        img.a[:, :] = t.base
        for x in range(0, img.w, 3):
            img.px(x, img.h // 2, t.hi)
    return f


# --------------------------------------------------------------------------------- Crop Harvester
def crop_harvester():
    b = []
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        b.append(Box((x, 0, z), (x + 2, 1, z + 2), 'rubber'))
    b.append(Box((1, 1, 1), (15, 3, 15), 'graphite', decal={'north': d_label('teal', 2, 0, 5, 0), 'south': d_stripe('orange', rows=(0,))}))
    # main cabinet: control door on the front, louvres on the sides
    b.append(Box((2, 3, 2), (14, 11, 11), 'enamel', decal={'east': d_louvres(), 'west': d_vents(3)}))
    b.append(Box((3, 4, 1.5), (9, 10, 2), 'enamel_shade', faces={'south': '-'}, decal={'north': d_seam_h(2)}))
    b.append(Box((4, 6.5, 1), (8, 7, 1.5), 'steel', faces={'south': '-'}))                     # door pull
    b.append(Box((10, 6, 1.5), (13, 10, 2), 'graphite', faces={'south': '-'}))                 # screen bezel
    b += lit_pair(Box((10.5, 6.5, 1), (12.5, 9.5, 1.5), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 3))}),
                  Box((10.5, 6.5, 1), (12.5, 9.5, 1.5), 'screen_off', faces={'south': '-'}))
    b.append(Box((10.5, 4, 1.25), (12.5, 5, 2), 'orange', faces={'south': '-'}))             # stop button
    # produce bin on top (open, filled with produce)
    b.append(Box((2.5, 11, 2.5), (9.5, 14, 3.5), 'graphite'))
    b.append(Box((2.5, 11, 8.5), (9.5, 14, 9.5), 'graphite'))
    b.append(Box((2.5, 11, 3.5), (3.5, 14, 8.5), 'graphite'))
    b.append(Box((8.5, 11, 3.5), (9.5, 14, 8.5), 'graphite'))
    b.append(Box((3.5, 11, 3.5), (8.5, 13, 8.5), 'brass', decal={'up': d_produce()}))
    # harvesting reel on the field side (back, south): steel shaft, orange tines, two graphite bearing cheeks
    b.append(Box((1, 3, 11), (3, 9, 15), 'graphite', decal={'west': d_bolts('steel')}))
    b.append(Box((13, 3, 11), (15, 9, 15), 'graphite', decal={'east': d_bolts('steel')}))
    b.append(Box((3, 5, 12), (13, 7, 14), 'steel_pipe'))
    for i, x in enumerate(range(4, 13, 2)):
        y0 = 3.5 if i % 2 == 0 else 7
        b.append(Box((x, y0, 13.5), (x + 1, y0 + 1.5, 15.5), 'orange'))
    # sensor mast: steel post, head facing the field with its lens (the hero: it watches the crops)
    b.append(Box((11, 11, 9), (13, 14, 11), 'steel'))
    b.append(Box((10, 14, 8), (14, 16, 13), 'enamel', decal={'east': d_label('teal', 1, 0, 3, 0)}))
    b.append(Box((10.5, 14.25, 13), (13.5, 15.75, 14), 'graphite'))
    b += lamp((11, 14.5, 14), (13, 15.5, 14.5), 'green', faces={'north': '-'})
    b += lamp((10.5, 16, 9), (11.5, 16.5, 10), 'amber')
    # chute on the west side (produce out to a chest)
    b.append(Box((0, 5, 4), (2, 8, 8), 'steel_pipe'))
    b.append(Box((0.25, 4.75, 5), (1.25, 8.25, 6), 'teal'))
    collide = [(1, 0, 1, 15, 11, 15), (2, 11, 2, 14, 16, 14)]
    return Machine('crop_harvester', b, collide=collide, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Excavator
def excavator():
    b = []
    b.append(Box((0, 0, 0), (16, 3, 16), 'graphite', decal={'south': d_stripe('hazard', rows=(1,)), 'north': d_label('orange', 2, 1, 5, 1)}))
    b.append(Box((0, 3, 0), (16, 3.5, 16), 'steel', decal={'up': d_tread()}))
    # control cabinet at the front
    b.append(Box((1, 3.5, 1), (15, 11, 8), 'enamel', decal={'east': d_vents(3), 'west': d_vents(3)}))
    b.append(Box((2, 5, 0.5), (8, 10, 1), 'graphite', faces={'south': '-'}))
    b += lit_pair(Box((2.5, 5.5, 0), (7.5, 9.5, 0.5), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 2, 3))}),
                  Box((2.5, 5.5, 0), (7.5, 9.5, 0.5), 'screen_off', faces={'south': '-'}))
    b.append(Box((10, 5, 0.5), (14, 9, 1), 'steel', faces={'south': '-'}, decal={'north': d_dial(0.4)}))
    b.append(Box((11.5, 9.5, 0), (12.5, 10.5, 1), 'orange'))
    # drill tower on the pit side (back): four graphite posts, a cross head, the motor, the spindle and the bit
    for x, z in ((3, 9), (11, 9), (3, 14), (11, 14)):
        b.append(Box((x, 3.5, z), (x + 2, 15, z + 2), 'graphite'))
    b.append(Box((3, 15, 9), (13, 16, 16), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((5, 12, 10), (11, 15, 15), 'enamel', decal={'north': d_label('orange', 1, 1, 4, 1), 'south': d_vents(1)}))
    b.append(Box((4.75, 12.5, 9.75), (11.25, 13, 15.25), 'orange'))
    b.append(Box((7, 4, 11.5), (9, 12, 13.5), 'steel_pipe'))
    b.append(Box((6.5, 3.5, 11), (9.5, 5, 14), 'hazard'))
    # cable from the cabinet to the motor
    b.append(Box((7.5, 11, 7.5), (8.5, 14, 10), 'rubber_pipe'))
    b += lamp((12, 16, 10), (13, 16.75, 11), 'amber')
    b += lamp((3, 11, 7.5), (4, 12, 8), 'green')
    collide = [(0, 0, 0, 16, 11, 16), (3, 11, 9, 13, 16, 16)]
    return Machine('excavator', b, collide=collide, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Transfer Node (6 facings)
def transfer_node():
    b = []
    # flange on the source side (south, z 13-16): graphite plate with four bolts
    b.append(Box((2, 2, 14), (14, 14, 16), 'graphite', decal={'north': d_bolts('steel', 1), 'south': d_bolts('steel', 1)}))
    # body
    b.append(Box((4, 4, 5), (12, 12, 14), 'enamel', decal={'north': d_seam_h(3)}))
    b.append(Box((3.75, 3.75, 9), (12.25, 12.25, 10.5), 'teal', decal={'sides': d_arrow_band(), 'up': d_arrow_band()}))
    # the nozzle: a short steel collar and a dark mouth
    b.append(Box((5, 5, 1), (11, 11, 5), 'steel_pipe'))
    b.append(Box((4.5, 4.5, 0), (11.5, 11.5, 1), 'graphite', faces={'north': 'graphite_dark'}))
    b += lamp((7, 12, 7), (9, 12.75, 9), 'amber')
    collide = [(2, 2, 14, 14, 14, 16), (4, 4, 5, 12, 12, 14), (4.5, 4.5, 0, 11.5, 11.5, 5)]
    return Machine('transfer_node', b, collide=collide, item_tags=('body', 'unlit'))


# --------------------------------------------------------------------------------- Sorting Hub
def sorting_hub():
    b = []
    b.append(Box((1, 1, 1), (15, 15, 15), 'enamel', decal={'sides': d_seam_v(7)}))
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
        b.append(Box((x, 0, z), (x + 2, 16, z + 2), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((2, 0, 0), (14, 2, 2), 'graphite'))
    b.append(Box((2, 0, 14), (14, 2, 16), 'graphite'))
    b.append(Box((0, 0, 2), (2, 2, 14), 'graphite'))
    b.append(Box((14, 0, 2), (16, 2, 14), 'graphite'))
    # a round port on every side: steel ring, dark mouth, a coloured face tag
    ports = {'north': ((5, 5, 0), (11, 11, 1)), 'south': ((5, 5, 15), (11, 11, 16)), 'west': ((0, 5, 5), (1, 11, 11)),
             'east': ((15, 5, 5), (16, 11, 11)), 'down': ((5, 0, 5), (11, 1, 11))}
    for face, (f, t) in ports.items():
        b.append(Box(f, t, 'steel', faces={face: 'graphite_dark'}))
    # the top port sits under the index screen strip
    b.append(Box((5, 15, 9), (11, 16, 14), 'steel', faces={'up': 'graphite_dark'}))
    b.append(Box((3, 15, 2.5), (13, 15.5, 7.5), 'graphite'))
    b += lit_pair(Box((3.5, 15.5, 3), (12.5, 16, 7), 'screen_on', decal={'up': d_lines((0, 2))}),
                  Box((3.5, 15.5, 3), (12.5, 16, 7), 'screen_off'))
    for x in (2.5, 12.5):
        b.append(Box((x, 11.5, 0.5), (x + 1, 12.5, 1), 'orange', faces={'south': '-'}))
    b += lamp((7.5, 12, 0.5), (8.5, 13, 1), 'green', faces={'south': '-'})
    collide = [(0, 0, 0, 16, 16, 16)]
    return Machine('sorting_hub', b, collide=collide, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Storage Vault
def storage_vault():
    b = []
    b.append(Box((0, 0, 0), (16, 2, 16), 'graphite'))
    # top: an enamel lid in a graphite rim
    b.append(Box((0, 14, 0), (16, 16, 2), 'graphite'))
    b.append(Box((0, 14, 14), (16, 16, 16), 'graphite'))
    b.append(Box((0, 14, 2), (2, 16, 14), 'graphite'))
    b.append(Box((14, 14, 2), (16, 16, 14), 'graphite'))
    b.append(Box((2, 14, 2), (14, 15.5, 14), 'enamel', decal={'up': d_bolts('graphite', 0)}))
    # four corner posts, enamel side panels with vents and a teal service tag, a plain back
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
        b.append(Box((x, 2, z), (x + 2, 14, z + 2), 'graphite'))
    b.append(Box((0.5, 2, 2), (15.5, 14, 14), 'enamel', decal={'west': d_chain(d_vents(3, margin=2), d_label('teal', 2, 9, 4, 9)),
                                                               'east': d_chain(d_vents(3, margin=2), d_label('teal', 2, 9, 4, 9))}))
    b.append(Box((2, 2, 1), (14, 14, 15.5), 'enamel_shade', decal={'south': d_seam_v(5)}))
    b.append(Box((7.75, 2, 0.5), (8.25, 14, 1), 'graphite', faces={'south': '-'}))
    # six drawer fronts (2 x 3), each with a label plate and a steel pull
    for col, x0 in enumerate((2.25, 8.25)):
        for row, y0 in enumerate((2.25, 6.25, 10.25)):
            b.append(Box((x0, y0, 0.5), (x0 + 5.5, y0 + 3.5, 1), 'enamel', faces={'south': '-'}))
            b.append(Box((x0 + 1, y0 + 2, 0.25), (x0 + 3.5, y0 + 3, 0.5), 'enamel', faces={'south': '-'}, decal={'north': d_label_plate()}))
            b.append(Box((x0 + 1.5, y0 + 0.75, 0), (x0 + 4, y0 + 1.25, 0.5), 'steel', faces={'south': '-'}))
    # index panel on the top front rail, teal tag, lamp
    b += lit_pair(Box((5, 14.5, -0.25), (11, 15.5, 0), 'screen_on', faces={'south': '-'}),
                  Box((5, 14.5, -0.25), (11, 15.5, 0), 'screen_off', faces={'south': '-'}))
    b.append(Box((1.5, 14.5, -0.25), (3.5, 15.5, 0), 'teal', faces={'south': '-'}))
    b.append(Box((12.5, 14.5, -0.25), (13.5, 15.5, 0), 'lamp_green_on', faces={'south': '-'}))
    collide = [(0, 0, 0, 16, 16, 16)]
    return Machine('storage_vault', b, collide=collide, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Induction Furnace
def induction_furnace():
    b = []
    for x, z in ((1, 1), (13, 1), (1, 13), (13, 13)):
        b.append(Box((x, 0, z), (x + 2, 1, z + 2), 'rubber'))
    b.append(Box((1, 1, 1), (15, 3, 15), 'graphite', decal={'north': d_label('orange', 1, 0, 4, 0)}))
    # the housing (back) with the power gland and the control panel on the right
    b.append(Box((1, 3, 8), (15, 13, 15), 'enamel', decal={'east': d_louvres(), 'west': d_louvres(), 'south': d_vents(3)}))
    b.append(Box((11, 3, 2), (15, 11, 8), 'enamel', decal={'east': d_vents(3)}))
    b.append(Box((11.5, 6, 1.5), (14.5, 10, 2), 'graphite', faces={'south': '-'}))
    b += lit_pair(Box((12, 6.5, 1), (14, 9.5, 1.5), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 2))}),
                  Box((12, 6.5, 1), (14, 9.5, 1.5), 'screen_off', faces={'south': '-'}))
    b.append(Box((12.5, 3.75, 1.5), (13.5, 4.75, 2), 'orange', faces={'south': '-'}))
    b.append(Box((11, 4, 15), (14, 7, 16), 'graphite', decal={'south': d_label('orange', 0, 0, 2, 0)}))
    # the coil column (hero): crucible inside copper induction turns, a window showing the charge
    b.append(Box((2, 3, 2), (10, 4, 9), 'graphite'))
    for y in (4, 6, 8, 10):
        b.append(Box((2, y, 2), (10, y + 1.5, 9), 'copper_coil'))
    b.append(Box((2.5, 4, 2.5), (9.5, 12, 8.5), 'graphite_dark'))
    b.append(Box((3.5, 4.5, 1.75), (8.5, 10.5, 2.25), 'graphite', faces={'south': '-'}))
    b += lit_pair(Box((4, 5, 1.5), (8, 8, 2), 'heat_on', faces={'south': '-'}), Box((4, 5, 1.5), (8, 8, 2), 'graphite_dark', faces={'south': '-'}))
    # hood and flue
    b.append(Box((1.5, 12, 1.5), (10.5, 13.5, 9.5), 'graphite', decal={'up': d_bolts('steel', 0)}))
    b.append(Box((5, 13.5, 4), (7, 16, 6), 'steel_pipe'))
    b.append(Box((4.75, 14.5, 3.75), (7.25, 15, 6.25), 'orange'))
    # bus bars from the housing to the coil
    b.append(Box((10, 5, 7), (11, 6, 8), 'copper'))
    b.append(Box((10, 9, 7), (11, 10, 8), 'copper'))
    b += lamp((13, 13, 9), (14, 14, 10), 'amber')
    collide = [(1, 0, 1, 15, 13.5, 15), (5, 13.5, 4, 7, 16, 6)]
    return Machine('induction_furnace', b, collide=collide, item_tags=('body', 'lit'))


# --------------------------------------------------------------------------------- Auto-Fabricator
def auto_fabricator():
    b = []
    b.append(Box((1, 0, 2), (15, 1, 14), 'graphite_dark'))
    b.append(Box((0, 1, 1), (16, 8, 15), 'enamel', decal={'east': d_vents(3), 'west': d_vents(3), 'south': d_seam_v(7)}))
    # output tray at the bottom front, screen and e-stop
    b.append(Box((3, 1.5, 0.5), (10, 4.5, 1), 'graphite_dark', faces={'south': '-'}))
    b.append(Box((3, 1.5, 0), (10, 2, 1), 'steel', faces={'south': '-'}))
    b.append(Box((11, 2, 0.5), (15, 7, 1), 'graphite', faces={'south': '-'}))
    b += lit_pair(Box((11.5, 3.5, 0), (14.5, 6.5, 0.5), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 3))}),
                  Box((11.5, 3.5, 0), (14.5, 6.5, 0.5), 'screen_off', faces={'south': '-'}))
    b.append(Box((12.5, 2.25, 0.25), (13.5, 3, 0.5), 'orange', faces={'south': '-'}))
    b.append(Box((2, 5.5, 0.5), (9, 6, 1), 'teal', faces={'south': '-'}))
    # the enclosure: graphite frame, glass panes, roof with the feed hopper
    b.append(Box((0, 8, 1), (16, 9, 15), 'graphite'))
    for x, z in ((0, 1), (14.5, 1), (0, 13.5), (14.5, 13.5)):
        b.append(Box((x, 9, z), (x + 1.5, 15, z + 1.5), 'graphite'))
    b.append(Box((1.5, 9, 1.25), (14.5, 15, 1.75), 'glass'))
    b.append(Box((0.25, 9, 2.5), (0.75, 15, 13.5), 'glass'))
    b.append(Box((15.25, 9, 2.5), (15.75, 15, 13.5), 'glass'))
    b.append(Box((1.5, 9, 14), (14.5, 15, 15), 'enamel_shade'))
    b.append(Box((0, 15, 1), (16, 16, 15), 'graphite', decal={'up': d_bolts('steel', 1)}))
    b.append(Box((9, 15.5, 8), (13, 16, 12), 'steel', faces={'up': 'graphite_dark'}))
    # inside: print bed, the arm (column, boom) and the tool head with its lamp
    b.append(Box((3, 9, 4), (11, 9.5, 11), 'steel', decal={'up': gm.d_plate_grid()}))
    b.append(Box((11.5, 9, 10.5), (13, 14, 12), 'graphite'))
    b.append(Box((6, 13, 10.75), (12, 14, 11.75), 'steel_pipe'))
    b.append(Box((5.5, 11, 10.25), (7.5, 14, 12.25), 'enamel', decal={'north': d_label('orange', 0, 0, 1, 0)}))
    b.append(Box((6.25, 10, 11), (6.75, 11, 11.5), 'steel'))
    b += lit_pair(Box((6, 10.5, 10.75), (7, 11, 11.75), 'lamp_cyan_on', faces={'up': '-'}),
                  Box((6, 10.5, 10.75), (7, 11, 11.75), 'lamp_cyan_off', faces={'up': '-'}))
    # a part on the bed (what it is making)
    b.append(Box((5, 9.5, 6), (8, 10.5, 8), 'copper'))
    collide = [(0, 0, 1, 16, 16, 15)]
    return Machine('auto_fabricator', b, collide=collide, item_tags=('body', 'unlit'))


MACHINES = [crop_harvester, excavator, transfer_node, sorting_hub, storage_vault, induction_furnace, auto_fabricator]


# ============================================================================================ blockstates

def blockstates(m, names):
    bs = os.path.join(ASSETS, 'blockstates')
    if m.name == 'transfer_node':
        rot = {'north': (0, 0), 'east': (0, 90), 'south': (0, 180), 'west': (0, 270), 'up': (270, 0), 'down': (90, 0)}
        parts = []
        for f, (x, y) in rot.items():
            for tag, when in (('body', {'facing': f}), ('lit', {'facing': f, 'lit': 'true'}), ('unlit', {'facing': f, 'lit': 'false'})):
                apply = {'model': names[(0, tag)]}
                if x:
                    apply['x'] = x
                if y:
                    apply['y'] = y
                parts.append({'when': when, 'apply': apply})
        gm.write(os.path.join(bs, m.name + '.json'), {'multipart': parts})
        return
    parts = []
    for f in FACINGS:
        parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
        for lit in (True, False):
            key = (0, 'lit' if lit else 'unlit')
            if key in names:
                parts.append(({'facing': f, 'lit': lit}, names[key], FACING_Y[f]))
    gm.write(os.path.join(bs, m.name + '.json'), mk.multipart(parts))


def java_shapes(machines):
    lines = ['package com.starhaven.block;', '', 'import java.util.Map;', '',
             '/**', ' * GENERATED by tools/art/generate_automation_models.py — do not edit. Collision/selection boxes of the Stage 7G',
             ' * machines, in model pixels for the north-facing block (turned per facing by {@link MachineShapes}; the Transfer',
             ' * Node turns its own for all six facings).', ' */',
             'public final class AutomationShapeData {', '', '    private AutomationShapeData() {}', '',
             '    public static final Map<String, double[][]> BOXES = Map.ofEntries(']
    out = []
    for m in machines:
        rows = ', '.join('{' + ', '.join(f'{v:g}' for v in c) + '}' for c in m.collide)
        out.append(f'        Map.entry("{m.name}", new double[][]{{{rows}}})')
    lines.append(',\n'.join(out))
    lines += ['    );', '}', '']
    with open(JAVA_SHAPES, 'w') as fh:
        fh.write('\n'.join(lines))


def contact_sheet(results):
    fnt, small = mk.font(18), mk.font(13)
    rows = []
    for m, names, pages, states in results:
        tiles = []
        for label, st, dark, yaw in states:
            models = gm.placed(m, names, st)
            img = mk.render(models, pages, scale=6, yaw=yaw, pitch=26, dark=dark)
            tiles.append((label, img))
        rows.append((m.name, tiles, pages))
    W = 40 + max(sum(t.width + 24 for _, t in tiles) + 240 for _, tiles, _ in rows)
    H = 60 + sum(max(t.height for _, t in tiles) + 60 for _, tiles, _ in rows)
    sheet = Image.new('RGB', (W, H), (30, 34, 40))
    dr = ImageDraw.Draw(sheet)
    dr.text((20, 14), 'Starhaven Stage 7G automation machines (tools/art/generate_automation_models.py)', fill=(220, 226, 232), font=fnt)
    y = 52
    for name, tiles, pages in rows:
        dr.text((20, y), name, fill=(200, 214, 228), font=fnt)
        x = 20
        th = max(t.height for _, t in tiles)
        for label, t in tiles:
            sheet.paste(t, (x, y + 26))
            dr.text((x, y + 30 + th), label, fill=(170, 180, 190), font=small)
            x += t.width + 24
        p = Image.fromarray([v for k, v in pages.items() if k.startswith('#p')][0], 'RGBA').resize((192, 192), Image.NEAREST)
        bgp = Image.new('RGB', p.size, (60, 64, 70))
        bgp.paste(p, (0, 0), p)
        sheet.paste(bgp, (x + 10, y + 26))
        y += th + 60
    os.makedirs(DOC, exist_ok=True)
    sheet.save(os.path.join(DOC, 'contact_sheet_automation.png'))


def main():
    gm.blockstates = blockstates          # the pilot's builder, with this workstream's blockstates
    gm.EXT.update(gm.animated_textures())
    machines = [fn() for fn in MACHINES]
    results = []
    for m in machines:
        names, pages = gm.build(m)
        states = [('off', {'unlit'}, False, 35), ('running', {'lit'}, False, 35), ('running, dark', {'lit'}, True, 35),
                  ('back', {'lit'}, False, 210)]
        results.append((m, names, pages, states))
    java_shapes(machines)
    contact_sheet(results)
    print('automation machines:', ', '.join(m.name for m in machines))


if __name__ == '__main__':
    main()
