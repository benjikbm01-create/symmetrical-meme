#!/usr/bin/env python3
"""Stage 7H art (habitats and orbital stations), in the Stage 7 style (docs/STAGE7_ART_DIRECTION.md):

Hull pieces for hand-built rooms (16 x 16 pixel art, clean white panels, teal accents, dark mechanics):
  hull_panel         white enamel wall panel: bevelled plate, four rivets, a teal service stripe
  floor_panel        grey deck plate: tread pattern, bolted corners, a darker kick edge
  ceiling_panel      white plate with a recessed light strip (lit / unlit faces)
  structural_frame   graphite I-beam (side) with teal load marks, bolted end plate (end) — a pillar block
  pressure_window    a thin glass pane (axis x / y / z) with full-depth frame bars only on the outer edges of a group
  airlock_hatch      a white pressure door: porthole, locking wheel, hazard kick plate (door models + item icon)

Shaped models (tools/art/machinekit.py, the pilot's builder in generate_machine_models.py):
  atmosphere_controller  wall unit: a status screen and a pressure dial, intake grille, the room lamp (lit = sealed)
  storage_cabinet        waist-high cabinet: two drawer rows with pulls and label plates, a worktop
  science_desk           a desk with a lit monitor, a keyboard plate and a sample rack
  display_case           a plinth with a lit glass case (the shown item is drawn by the block entity renderer)

Run:  python3 tools/art/generate_stage7_habitats.py
      -> textures/block/*.png, textures/item/airlock_hatch.png, models/block/*.json, blockstates/*.json,
         models/item/*.json, models/block/machine/<name>/*.json, src/main/java/com/starhaven/block/HabitatShapeData.java,
         docs/art/contact_sheet_habitats.png (inspect before committing)
Original work; nothing taken from any other mod.
"""
import json
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, blend, ENAMEL, STEEL, STEEL_DARK, HAZARD, rivet, CLEAR  # noqa: E402
import machinekit as mk  # noqa: E402
from machinekit import Box, M, FACING_Y  # noqa: E402
import generate_machine_models as gm  # noqa: E402
from generate_machine_models import Machine, d_vents, d_bolts, d_label, d_seam_v, d_seam_h, d_dial  # noqa: E402

ROOT = gm.ROOT
ASSETS = gm.ASSETS
BLOCK_TEX = os.path.join(ASSETS, 'textures/block')
ITEM_TEX = os.path.join(ASSETS, 'textures/item')
MODELS = os.path.join(ASSETS, 'models')
STATES = os.path.join(ASSETS, 'blockstates')
JAVA_SHAPES = os.path.join(ROOT, 'src/main/java/com/starhaven/block/HabitatShapeData.java')
DOC = gm.DOC
FACINGS = ('north', 'east', 'south', 'west')

TEAL = [hexc('0f3d3a'), hexc('1e7f78'), hexc('2fc4b6'), hexc('7fe6dc')]
LIGHT = [hexc('fff6d8'), hexc('ffe9a8'), hexc('f2d27a')]


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        json.dump(obj, fh, indent=1)
        fh.write('\n')


# ============================================================================================ textures

def plate(c, x0, y0, x1, y1, ramp=ENAMEL):
    """A bevelled plate: light top/left edge, shaded bottom/right edge, flat face."""
    c.rect(x0, y0, x1, y1, ramp[3])
    c.hline(x0, x1, y0, ramp[4])
    c.vline(x0, y0, y1, ramp[4])
    c.hline(x0, x1, y1, ramp[2])
    c.vline(x1, y0, y1, ramp[2])


def t_hull_panel():
    c = Canvas(fill=ENAMEL[3])
    plate(c, 0, 0, 15, 15)
    c.hline(1, 14, 7, ENAMEL[2])            # the seam between two panel halves
    c.hline(1, 14, 8, ENAMEL[4])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, ENAMEL[1])
        c.px(x + 1, y + 1, ENAMEL[4])
    c.rect(1, 10, 14, 11, TEAL[2])          # the teal service stripe
    c.hline(1, 14, 11, TEAL[1])
    c.px(3, 4, ENAMEL[2]); c.px(4, 4, ENAMEL[2])   # a stencilled panel number
    return c


def t_floor_panel():
    c = Canvas(fill=STEEL[2])
    c.rect(0, 0, 15, 15, STEEL[2])
    c.hline(0, 15, 0, STEEL[3])
    c.vline(0, 0, 15, STEEL[3])
    c.hline(0, 15, 15, STEEL[1])
    c.vline(15, 0, 15, STEEL[1])
    for y in range(2, 14, 3):               # raised tread: short diagonal bars in alternating rows
        for x in range(2 + (y // 3 % 2) * 2, 14, 4):
            c.px(x, y, STEEL[4])
            c.px(x + 1, y + 1, STEEL[3])
            c.px(x + 1, y, STEEL[1])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, STEEL_DARK[1])
    return c


def t_ceiling_panel(lit):
    c = Canvas(fill=ENAMEL[3])
    plate(c, 0, 0, 15, 15)
    c.rect(3, 3, 12, 12, ENAMEL[1])         # the recessed light well
    if lit:
        c.rect(4, 4, 11, 11, LIGHT[1])
        c.rect(5, 5, 10, 10, LIGHT[0])
        for x in range(4, 12, 2):           # the diffuser's ribs
            c.vline(x, 4, 11, LIGHT[2])
    else:
        c.rect(4, 4, 11, 11, hexc('8a9298'))
        for x in range(4, 12, 2):
            c.vline(x, 4, 11, hexc('6e767c'))
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, ENAMEL[1])
    return c


def t_frame_side():
    c = Canvas(fill=STEEL_DARK[2])
    c.rect(0, 0, 3, 15, STEEL_DARK[3])     # flanges
    c.rect(12, 0, 15, 15, STEEL_DARK[3])
    c.vline(0, 0, 15, STEEL_DARK[4])
    c.vline(15, 0, 15, STEEL_DARK[1])
    c.vline(3, 0, 15, STEEL_DARK[1])
    c.vline(12, 0, 15, STEEL_DARK[4])
    c.rect(5, 0, 10, 15, STEEL_DARK[2])    # the web, with lightening holes
    for y in (3, 11):
        c.rect(6, y - 1, 9, y + 1, STEEL_DARK[0])
        c.hline(6, 9, y - 1, STEEL_DARK[1])
    c.rect(4, 6, 11, 8, TEAL[2])           # teal load mark
    c.hline(4, 11, 8, TEAL[1])
    for y in (1, 14):
        c.px(1, y, STEEL[4]); c.px(14, y, STEEL[4])
    return c


def t_frame_end():
    c = Canvas(fill=STEEL_DARK[3])
    plate(c, 0, 0, 15, 15, STEEL_DARK)
    c.rect(2, 2, 13, 4, STEEL_DARK[1])     # the I section seen end-on
    c.rect(2, 11, 13, 13, STEEL_DARK[1])
    c.rect(6, 4, 9, 11, STEEL_DARK[1])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        rivet(c, x, y, STEEL)
    return c


def t_window_pane():
    c = Canvas(fill=(196, 232, 246, 56))
    for i in range(5):                      # two glints, hand placed
        c.px(3 + i, 11 - i, (240, 252, 255, 120))
    for i in range(3):
        c.px(10 + i, 5 - i, (240, 252, 255, 95))
    c.px(12, 12, (240, 252, 255, 80))
    return c


def t_window_frame():
    c = Canvas(fill=ENAMEL[3])
    plate(c, 0, 0, 15, 15)
    c.hline(0, 15, 1, TEAL[2])
    for x in range(2, 16, 5):
        c.px(x, 2, ENAMEL[1])
    return c


def t_hatch(top):
    c = Canvas(fill=ENAMEL[3])
    plate(c, 0, 0, 15, 15)
    c.vline(1, 0, 15, ENAMEL[2])             # the frame's inner edge
    c.vline(14, 0, 15, ENAMEL[2])
    if top:
        c.rect(4, 3, 11, 10, ENAMEL[1])      # the porthole: rim, glass, glint
        c.rect(5, 4, 10, 9, hexc('2a5a7a'))
        c.rect(6, 5, 9, 8, hexc('3f7fa6'))
        c.px(6, 5, hexc('c4f0ff')); c.px(7, 5, hexc('8fcde8'))
        c.hline(2, 13, 13, TEAL[2])
        c.hline(2, 13, 14, TEAL[1])
    else:
        c.rect(5, 2, 10, 7, ENAMEL[1])       # the locking wheel
        c.rect(6, 3, 9, 6, ENAMEL[3])
        c.px(7, 4, STEEL_DARK[1]); c.px(8, 5, STEEL_DARK[1])
        c.hline(4, 11, 4, STEEL[2]); c.vline(7, 1, 8, STEEL[2])
        for x in range(2, 14):              # hazard kick plate
            for y in range(11, 15):
                c.px(x, y, HAZARD[3] if (x + y) % 4 < 2 else STEEL_DARK[1])
        c.hline(2, 13, 10, STEEL[3])
    return c


def t_hatch_item():
    c = Canvas()
    top, bottom = t_hatch(True), t_hatch(False)
    for y in range(8):
        for x in range(4, 12):
            c.px(x, y, top.get(x, y * 2))
            c.px(x, y + 8, bottom.get(x, y * 2))
    for y in range(16):
        c.px(3, y, ENAMEL[1])
        c.px(12, y, ENAMEL[1])
    return c


TEXTURES = {
    'hull_panel': t_hull_panel, 'floor_panel': t_floor_panel,
    'ceiling_panel_on': lambda: t_ceiling_panel(True), 'ceiling_panel_off': lambda: t_ceiling_panel(False),
    'structural_frame': t_frame_side, 'structural_frame_end': t_frame_end,
    'pressure_window_pane': t_window_pane, 'pressure_window_frame': t_window_frame,
    'airlock_hatch_top': lambda: t_hatch(True), 'airlock_hatch_bottom': lambda: t_hatch(False),
}


# ============================================================================================ models (cubes, window, hatch)

def tex(name):
    return f'starhaven:block/{name}'


def cube_all(name, texture):
    write(os.path.join(MODELS, 'block', name + '.json'), {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex(texture)}})


def item_from_block(name, model=None):
    write(os.path.join(MODELS, 'item', name + '.json'), {'parent': f'starhaven:block/{model or name}'})


def cube_models():
    cube_all('hull_panel', 'hull_panel')
    write(os.path.join(STATES, 'hull_panel.json'), {'variants': {'': {'model': 'starhaven:block/hull_panel'}}})
    item_from_block('hull_panel')
    cube_all('floor_panel', 'floor_panel')
    write(os.path.join(STATES, 'floor_panel.json'), {'variants': {'': {'model': 'starhaven:block/floor_panel'}}})
    item_from_block('floor_panel')
    # the ceiling panel: light side down (the face you see from below) and up, plain hull on the sides
    for lit in (True, False):
        n = 'ceiling_panel' + ('' if lit else '_off')
        light = 'ceiling_panel_on' if lit else 'ceiling_panel_off'
        write(os.path.join(MODELS, 'block', n + '.json'), {'parent': 'minecraft:block/cube_bottom_top', 'textures': {
            'bottom': tex(light), 'top': tex(light), 'side': tex('hull_panel')}})
    write(os.path.join(STATES, 'ceiling_panel.json'), {'variants': {
        'lit=true': {'model': 'starhaven:block/ceiling_panel'}, 'lit=false': {'model': 'starhaven:block/ceiling_panel_off'}}})
    item_from_block('ceiling_panel')
    write(os.path.join(MODELS, 'block', 'structural_frame.json'), {'parent': 'minecraft:block/cube_column', 'textures': {
        'end': tex('structural_frame_end'), 'side': tex('structural_frame')}})
    write(os.path.join(MODELS, 'block', 'structural_frame_horizontal.json'), {'parent': 'minecraft:block/cube_column_horizontal',
                                                                            'textures': {'end': tex('structural_frame_end'),
                                                                                         'side': tex('structural_frame')}})
    write(os.path.join(STATES, 'structural_frame.json'), {'variants': {
        'axis=y': {'model': 'starhaven:block/structural_frame'},
        'axis=z': {'model': 'starhaven:block/structural_frame_horizontal', 'x': 90},
        'axis=x': {'model': 'starhaven:block/structural_frame_horizontal', 'x': 90, 'y': 90}}})
    item_from_block('structural_frame')


def face_uv(face, f, t):
    """Vanilla-style auto UVs for a face of a box (pixels)."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {'north': [16 - x1, 16 - y1, 16 - x0, 16 - y0], 'south': [x0, 16 - y1, x1, 16 - y0],
            'west': [z0, 16 - y1, z1, 16 - y0], 'east': [16 - z1, 16 - y1, 16 - z0, 16 - y0],
            'up': [x0, z0, x1, z1], 'down': [x0, 16 - z1, x1, 16 - z0]}[face]


def box(f, t, texture, cull=True):
    faces = {}
    bound = {'down': f[1] == 0, 'up': t[1] == 16, 'north': f[2] == 0, 'south': t[2] == 16, 'west': f[0] == 0, 'east': t[0] == 16}
    for face in ('north', 'south', 'west', 'east', 'up', 'down'):
        d = {'uv': face_uv(face, f, t), 'texture': texture}
        if cull and bound[face]:
            d['cullface'] = face
        faces[face] = d
    return {'from': list(f), 'to': list(t), 'faces': faces}


WINDOW_TEX = {'pane': tex('pressure_window_pane'), 'frame': tex('pressure_window_frame'), 'particle': tex('pressure_window_frame')}


def window_models():
    """A 2 px pane across the block (normal = axis) and a 3 px full-depth frame bar per in-plane edge."""
    parts = []
    for axis in ('x', 'y', 'z'):
        i = 'xyz'.index(axis)
        f, t = [0, 0, 0], [16, 16, 16]
        f[i], t[i] = 7, 9
        name = f'pressure_window_pane_{axis}'
        write(os.path.join(MODELS, 'block', name + '.json'), {'parent': 'minecraft:block/block', 'textures': WINDOW_TEX,
                                                              'elements': [box(f, t, '#pane')]})
        parts.append({'when': {'axis': axis}, 'apply': {'model': f'starhaven:block/{name}'}})
        for d, (j, lo) in {'up': (1, False), 'down': (1, True), 'north': (2, True), 'south': (2, False),
                           'west': (0, True), 'east': (0, False)}.items():
            if j == i:
                continue
            bf, bt = [0, 0, 0], [16, 16, 16]
            if lo:
                bt[j] = 3
            else:
                bf[j] = 13
            fname = f'pressure_window_frame_{axis}_{d}'
            write(os.path.join(MODELS, 'block', fname + '.json'), {'parent': 'minecraft:block/block', 'textures': WINDOW_TEX,
                                                                   'elements': [box(bf, bt, '#frame')]})
            parts.append({'when': {'axis': axis, d: 'true'}, 'apply': {'model': f'starhaven:block/{fname}'}})
    write(os.path.join(STATES, 'pressure_window.json'), {'multipart': parts})
    # item: a framed pane facing the viewer
    write(os.path.join(MODELS, 'item', 'pressure_window.json'), {'parent': 'minecraft:block/block', 'textures': WINDOW_TEX,
        'display': {'gui': {'rotation': [30, 225, 0], 'translation': [0, 0, 0], 'scale': [0.625, 0.625, 0.625]}},
        'elements': [box([0, 0, 7], [16, 16, 9], '#pane', False), box([0, 13, 6], [16, 16, 10], '#frame', False),
                     box([0, 0, 6], [16, 3, 10], '#frame', False), box([0, 3, 6], [3, 13, 10], '#frame', False),
                     box([13, 3, 6], [16, 13, 10], '#frame', False)]})


def hatch_models():
    """Door models (vanilla door parents) and the door blockstate, as for every door."""
    names = ['bottom_left', 'bottom_left_open', 'bottom_right', 'bottom_right_open', 'top_left', 'top_left_open', 'top_right',
             'top_right_open']
    for n in names:
        write(os.path.join(MODELS, 'block', f'airlock_hatch_{n}.json'), {'parent': f'minecraft:block/door_{n}', 'textures': {
            'bottom': tex('airlock_hatch_bottom'), 'top': tex('airlock_hatch_top')}})
    variants = {}
    rot = {'east': 0, 'south': 90, 'west': 180, 'north': 270}
    for facing, y in rot.items():
        for half, part in (('lower', 'bottom'), ('upper', 'top')):
            for hinge in ('left', 'right'):
                for open_ in (False, True):
                    model = f'starhaven:block/airlock_hatch_{part}_{hinge}' + ('_open' if open_ else '')
                    yy = y + (90 if open_ else 0)
                    entry = {'model': model}
                    if yy % 360:
                        entry['y'] = yy % 360
                    variants[f'facing={facing},half={half},hinge={hinge},open={"true" if open_ else "false"}'] = entry
    write(os.path.join(STATES, 'airlock_hatch.json'), {'variants': variants})
    write(os.path.join(MODELS, 'item', 'airlock_hatch.json'), {'parent': 'minecraft:item/generated',
                                                               'textures': {'layer0': 'starhaven:item/airlock_hatch'}})


# ============================================================================================ shaped models

def lit_pair(on, off):
    a = on.copy()
    a.tag = 'lit'
    b = off.copy()
    b.tag = 'unlit'
    return [a, b]


def d_lines(rows, colname='screen_on'):
    def f(img):
        c = M[colname]
        for i, y in enumerate(rows):
            if 0 <= y < img.h:
                img.hline(0, max(0, img.w - 1 - (i % 2) * max(1, img.w // 3)), y, c.hi)
    return f


def d_grille():
    def f(img):
        c = M['graphite_dark']
        for x in range(1, img.w - 1, 2):
            img.vline(x, 1, img.h - 2, c.base)
    return f


def d_label_plate():
    def f(img):
        img.a[:, :] = mk.hexc('f4f8fa')
        if img.h >= 2:
            img.hline(0, max(0, img.w - 2), 0, mk.hexc('4a5863'))
    return f


def atmosphere_controller():
    """A wall block: it stands in the room's wall (it seals like one), its face (north) looking into the room."""
    b = []
    b.append(Box((0, 0, 1), (16, 16, 16), 'enamel', decal={'east': d_seam_v(7), 'west': d_seam_v(7), 'up': d_bolts('graphite', 1)}))
    b.append(Box((0, 0, 0), (16, 1.5, 1), 'graphite', faces={'south': '-'}))
    b.append(Box((0, 14.5, 0), (16, 16, 1), 'graphite', faces={'south': '-'}))
    b.append(Box((0, 1.5, 0), (1.5, 14.5, 1), 'graphite', faces={'south': '-'}))
    b.append(Box((14.5, 1.5, 0), (16, 14.5, 1), 'graphite', faces={'south': '-'}))
    b.append(Box((2.5, 8, 0.5), (13.5, 13.5, 1), 'graphite', faces={'south': '-'}))
    b += lit_pair(Box((3, 8.5, 0), (13, 13, 0.5), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 3))}),
                  Box((3, 8.5, 0), (13, 13, 0.5), 'screen_off', faces={'south': '-'}))
    b.append(Box((2.5, 2.5, 0), (7, 7, 1), 'steel', faces={'south': '-'}, decal={'north': d_dial()}))
    b.append(Box((8.5, 2.5, 0.25), (13.5, 6.5, 1), 'graphite_dark', faces={'south': '-'}, decal={'north': d_grille()}))
    b.append(Box((2.5, 7.25, 0.5), (8, 7.75, 1), 'teal', faces={'south': '-'}))
    b += lit_pair(Box((11.5, 7, 0.25), (13, 7.75, 1), 'lamp_green_on', faces={'south': '-'}),
                  Box((11.5, 7, 0.25), (13, 7.75, 1), 'lamp_amber_on', faces={'south': '-'}))
    collide = [(0, 0, 0, 16, 16, 16)]
    return Machine('atmosphere_controller', b, collide=collide, item_tags=('body', 'lit'))


def storage_cabinet():
    b = []
    b.append(Box((0, 0, 1), (16, 1, 16), 'graphite_dark'))
    b.append(Box((0.5, 1, 1.5), (15.5, 14, 16), 'enamel', decal={'east': d_vents(2), 'west': d_vents(2)}))
    b.append(Box((0, 14, 0), (16, 16, 16), 'steel', decal={'up': d_seam_h(8, 'steel')}))
    for row, y0 in enumerate((2, 8)):
        b.append(Box((1.5, y0, 1), (14.5, y0 + 5, 1.5), 'enamel', faces={'south': '-'}, decal={'north': d_seam_v(7)}))
        for x0 in (2.5, 8.5):
            b.append(Box((x0 + 1, y0 + 3.5, 0.75), (x0 + 4, y0 + 4.25, 1), 'steel', faces={'south': '-'}))
            b.append(Box((x0 + 1, y0 + 1, 0.75), (x0 + 3.5, y0 + 2.25, 1), 'enamel', faces={'south': '-'}, decal={'north': d_label_plate()}))
    b.append(Box((0.5, 13, 1), (15.5, 13.5, 1.5), 'teal', faces={'south': '-'}))
    collide = [(0, 0, 1, 16, 14, 16), (0, 14, 0, 16, 16, 16)]
    return Machine('storage_cabinet', b, collide=collide, item_tags=('body',))


def science_desk():
    b = []
    b.append(Box((0, 11, 0), (16, 13, 16), 'enamel', decal={'up': d_seam_h(10)}))
    b.append(Box((0, 12.75, 0), (16, 13, 16), 'enamel_shade', faces={'down': '-'}))
    b.append(Box((1, 0, 9), (15, 11, 15), 'enamel', decal={'north': d_chain_label()}))
    b.append(Box((1, 0, 1), (2.5, 11, 2.5), 'graphite'))
    b.append(Box((13.5, 0, 1), (15, 11, 2.5), 'graphite'))
    b.append(Box((2, 13, 11), (14, 22, 12.5), 'graphite'))
    b.append(Box((2.75, 13.75, 10.5), (13.25, 21.25, 11), 'screen_on', faces={'south': '-'}, decal={'north': d_lines((1, 3, 5))}))
    b.append(Box((7, 13, 12.5), (9, 15, 14), 'steel'))
    b.append(Box((4, 13, 3), (12, 13.5, 7), 'graphite_dark', decal={'up': d_keys()}))
    for i, x in enumerate((13, 14.25)):
        b.append(Box((x, 13, 3), (x + 1, 15, 4), 'glass'))
        b.append(Box((x + 0.25, 13, 3.25), (x + 0.75, 14, 3.75), 'teal' if i == 0 else 'orange'))
    b.append(Box((12.5, 13, 2.5), (15.5, 13.5, 4.5), 'steel'))
    collide = [(0, 11, 0, 16, 13, 16), (1, 0, 9, 15, 11, 15), (2, 13, 11, 14, 22, 12.5)]
    return Machine('science_desk', b, collide=collide, item_tags=('body',))


def d_chain_label():
    return gm.d_chain(d_vents(2, margin=2), d_label('teal', 2, 1, 4, 1))


def d_keys():
    def f(img):
        c = M['steel']
        for y in range(0, img.h, 2):
            for x in range(0, img.w, 2):
                img.px(x, y, c.hi)
    return f


def display_case():
    b = []
    b.append(Box((1, 0, 1), (15, 5, 15), 'enamel', decal={'sides': d_seam_h(3)}))
    b.append(Box((0.5, 4.5, 0.5), (15.5, 5.5, 15.5), 'graphite'))
    b.append(Box((2, 5.5, 2), (14, 6, 14), 'teal'))
    for x, z in ((1, 1), (14, 1), (1, 14), (14, 14)):
        b.append(Box((x, 5.5, z), (x + 1, 15, z + 1), 'steel'))
    b.append(Box((1, 15, 1), (15, 16, 15), 'graphite', decal={'up': d_bolts('steel', 1)}))
    b.append(Box((5, 14.75, 5), (11, 15, 11), 'lamp_cyan_on', faces={'up': '-'}))
    b.append(Box((2, 5.5, 1.25), (14, 15, 1.75), 'glass'))
    b.append(Box((2, 5.5, 14.25), (14, 15, 14.75), 'glass'))
    b.append(Box((1.25, 5.5, 2), (1.75, 15, 14), 'glass'))
    b.append(Box((14.25, 5.5, 2), (14.75, 15, 14), 'glass'))
    collide = [(1, 0, 1, 15, 16, 15)]
    return Machine('display_case', b, collide=collide, item_tags=('body',))


SHAPED = [atmosphere_controller, storage_cabinet, science_desk, display_case]


def blockstates(m, names):
    if m.name == 'atmosphere_controller':
        parts = []
        for f in FACINGS:
            parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
            for lit in (True, False):
                parts.append(({'facing': f, 'lit': lit}, names[(0, 'lit' if lit else 'unlit')], FACING_Y[f]))
        gm.write(os.path.join(STATES, m.name + '.json'), mk.multipart(parts))
        return
    if m.name == 'display_case':
        gm.write(os.path.join(STATES, m.name + '.json'), {'variants': {'': {'model': names[(0, 'body')]}}})
        return
    parts = []
    for f in FACINGS:
        parts.append(({'facing': f}, names[(0, 'body')], FACING_Y[f]))
        if (0, 'lit') in names:
            parts.append(({'facing': f}, names[(0, 'lit')], FACING_Y[f]))
    gm.write(os.path.join(STATES, m.name + '.json'), mk.multipart(parts))


def java_shapes(machines):
    lines = ['package com.starhaven.block;', '', 'import java.util.Map;', '',
             '/**', ' * GENERATED by tools/art/generate_stage7_habitats.py — do not edit. Collision/selection boxes of the Stage 7H',
             ' * shaped blocks that are machines (turned per facing by {@link MachineShapes}).', ' */',
             'public final class HabitatShapeData {', '', '    private HabitatShapeData() {}', '',
             '    public static final Map<String, double[][]> BOXES = Map.ofEntries(']
    out = []
    for m in machines:
        if m.name != 'atmosphere_controller':
            continue
        rows = ', '.join('{' + ', '.join(f'{v:g}' for v in c) + '}' for c in m.collide)
        out.append(f'        Map.entry("{m.name}", new double[][]{{{rows}}})')
    lines.append(',\n'.join(out))
    lines += ['    );', '}', '']
    with open(JAVA_SHAPES, 'w') as fh:
        fh.write('\n'.join(lines))


# ============================================================================================ contact sheet

def contact_sheet(results, textures):
    fnt, small = mk.font(18), mk.font(13)
    tiles = []
    for name, img in textures.items():
        tiles.append((name, img.image().resize((96, 96), Image.NEAREST)))
    item = Image.open(os.path.join(ITEM_TEX, 'airlock_hatch.png')).convert('RGBA').resize((96, 96), Image.NEAREST)
    tiles.append(('airlock_hatch (item)', item))
    renders = []
    for m, names, pages, states in results:
        for label, st, dark, yaw in states:
            renders.append((f'{m.name}: {label}', mk.render(gm.placed(m, names, st), pages, scale=6, yaw=yaw, pitch=26, dark=dark)))
    W = 1500
    sheet = Image.new('RGB', (W, 1400), (30, 34, 40))
    dr = ImageDraw.Draw(sheet)
    dr.text((20, 14), 'Starhaven Stage 7H habitats and stations (tools/art/generate_stage7_habitats.py)', fill=(220, 226, 232), font=fnt)
    x, y = 20, 52
    for label, t in tiles:
        if x + 140 > W:
            x, y = 20, y + 140
        bg = Image.new('RGB', t.size, (60, 64, 70))
        bg.paste(t, (0, 0), t)
        sheet.paste(bg, (x, y))
        dr.text((x, y + 100), label, fill=(170, 180, 190), font=small)
        x += 140
    y += 150
    x = 20
    rowh = 0
    for label, img in renders:
        if x + img.width > W:
            x, y = 20, y + rowh + 40
            rowh = 0
        sheet.paste(img, (x, y))
        dr.text((x, y + img.height + 4), label, fill=(170, 180, 190), font=small)
        x += img.width + 20
        rowh = max(rowh, img.height)
    sheet = sheet.crop((0, 0, W, min(sheet.height, y + rowh + 40)))
    os.makedirs(DOC, exist_ok=True)
    sheet.save(os.path.join(DOC, 'contact_sheet_habitats.png'))


def main():
    os.makedirs(BLOCK_TEX, exist_ok=True)
    made = {}
    for name, fn in TEXTURES.items():
        c = fn()
        c.save(os.path.join(BLOCK_TEX, name + '.png'))
        made[name] = c
    t_hatch_item().save(os.path.join(ITEM_TEX, 'airlock_hatch.png'))
    cube_models()
    window_models()
    hatch_models()
    gm.blockstates = blockstates
    gm.EXT.update(gm.animated_textures())
    machines = [fn() for fn in SHAPED]
    results = []
    for m in machines:
        names, pages = gm.build(m)
        states = [('off', {'unlit'}, False, 35), ('on', {'lit'}, False, 35), ('on, dark', {'lit'}, True, 35)]
        if m.name != 'atmosphere_controller':
            states = [('front', set(), False, 35), ('dark', set(), True, 35), ('back', set(), False, 210)]
        results.append((m, names, pages, states))
    java_shapes(machines)
    contact_sheet(results, made)
    print('habitat art:', ', '.join(list(TEXTURES) + [m.name for m in machines]))


if __name__ == '__main__':
    main()
