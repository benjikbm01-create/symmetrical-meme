#!/usr/bin/env python3
"""Starhaven Stage 7C art (planetary purposes): the Orbital Collector (front off/on, side, top), the Plume Crystal
Cluster (a cross sprite like a vanilla cluster), Sulfur Concrete and the Helium-3 Cell - textures, block/item models,
blockstates and the review sheet docs/art/contact_sheet_stage7_planetary.png. (Text, loot tables, tags, recipes:
tools/data/generate_stage7_planetary_data.py; world features: tools/data/generate_stage7_geology.py.)

Run:  python3 tools/art/generate_textures_stage7_planetary.py

Same art direction as the earlier stages (light from the top-left; every pixel from a hand-drawn row grid or a
deliberate geometric rule; no noise, no recolours):
  collector  the white machine panel; a recessed scoop window with a graphite catch mesh, a folded sail of navy cells
             with cyan glints on the sides, a ring scoop on top; amber lamp when idle, teal lamp and lit mesh when catching
  cluster    three ice-blue blades from a common root, white edge highlights, a violet core like the plume's glow
  concrete   cast blocks of pale sulfur-yellow aggregate, two form joints, hand-placed dark grains
  helium-3   a small white gas cell with teal bands and a violet window
"""
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)

from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model, write_json  # noqa: E402
from generate_textures_stage5_worlds import _font  # noqa: E402

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
CLEAR = (0, 0, 0, 0)
WHITE = (255, 255, 255, 255)
W, G, CY, NV, T, O = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE


def ramp(*hs):
    return [hexc(h) for h in hs]


ICE = ramp('1c3a5c', '3f78a8', '79b8e0', 'b8e4fa', 'f2fcff')     # plume ice
VIO = ramp('2a1846', '4c2e80', '7a54c0', 'b090f0', 'e6d8ff')     # plume glow
SUL = ramp('5a4a18', '8a7428', 'b89c40', 'd8c070', 'efe0a4')     # sulfur concrete


# ============================================================================================ Orbital Collector
def _collector_front(on):
    c = Canvas(fill=W[3])
    _panel(c)
    # recessed scoop window with the catch mesh
    c.rect(2, 2, 13, 9, G[0])
    c.hline(2, 13, 2, G[1])
    c.vline(2, 2, 9, G[1])
    for x in range(3, 13):
        for y in range(3, 9):
            if (x + y) % 3 == 0:
                c.px(x, y, (CY[3] if (x * 7 + y) % 5 else CY[4]) if on else G[3])
            elif (x - y) % 3 == 0:
                c.px(x, y, CY[1] if on else G[2])
    # the catch hopper below the window
    c.rect(4, 11, 11, 13, G[2])
    c.hline(4, 11, 11, G[3])
    c.hline(5, 10, 13, G[1])
    c.px(7, 12, G[0])
    c.px(8, 12, G[0])
    # status lamp
    c.px(13, 12, T[3] if on else O[3])
    c.px(13, 13, T[2] if on else O[1])
    c.hline(1, 14, 10, W[2])
    return c


def orbital_collector_front():
    return _collector_front(False)


def orbital_collector_front_on():
    return _collector_front(True)


def orbital_collector_side():
    """Folded sail: two columns of navy solar cells with a cyan glint each, on hinged white spars."""
    c = Canvas(fill=W[3])
    _panel(c)
    for x0 in (2, 9):
        c.rect(x0, 2, x0 + 4, 13, NV[1])
        for y in range(2, 14, 3):
            c.hline(x0, x0 + 4, y, NV[0])
        for y in range(3, 14, 3):
            c.px(x0 + 1, y, CY[3])
            c.px(x0 + 2, y, NV[3])
        c.vline(x0 - 1, 2, 13, W[4])
    c.vline(7, 1, 14, W[1])
    c.px(7, 4, G[2])
    c.px(7, 11, G[2])
    return c


def orbital_collector_top():
    """A ring scoop: white rim, graphite throat, mesh spokes."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 5.0, 6.8, lambda x, y, d, s: W[4] if s > 0 else W[1])
    circle(c, 7.5, 7.5, 3.0, 5.0, lambda x, y, d, s: G[1])
    circle(c, 7.5, 7.5, -1, 3.0, lambda x, y, d, s: G[0])
    for (x, y) in ((7, 3), (8, 3), (3, 7), (3, 8), (12, 7), (12, 8), (7, 12), (8, 12), (5, 5), (10, 5), (5, 10), (10, 10)):
        c.px(x, y, G[3])
    c.px(7, 7, CY[2])
    c.px(8, 8, CY[1])
    return c


# ============================================================================================ Plume Crystal Cluster
def plume_crystal_cluster():
    rows = [
        '................',
        '.......a........',
        '......aba.......',
        '......abA...a...',
        '..a...abA..ab...',
        '..ab..abA..abA..',
        '..abA.abAv.abA..',
        '...bA.abAv.bA...',
        '...abAabvAabA...',
        '....abavvAbA....',
        '....abvvvvbA....',
        '.....bvVVvA.....',
        '.....avVVvA.....',
        '....AavvvvaA....',
        '...AAAaaaaAAA...',
        '................',
    ]
    pal = {'a': ICE[2], 'b': ICE[4], 'A': ICE[1], 'v': VIO[2], 'V': VIO[4]}
    return rows16(rows, pal)


# ============================================================================================ Sulfur Concrete
def sulfur_concrete():
    rows = [
        'LLLLLLLLLLLLLLLL',
        'LmmmmmmdmmmmmmmD',
        'LmmmmmmmmmmdmmmD',
        'LmdmmmmmmmmmmmmD',
        'LmmmmmmmdmmmmmmD',
        'LmmmmdmmmmmmmdmD',
        'LmmmmmmmmmmmmmmD',
        'DDDDDDDDDDDDDDDD',
        'LLLLLLLLLLLLLLLL',
        'LmmmmmmmmdmmmmmD',
        'LmmdmmmmmmmmmmmD',
        'LmmmmmmmmmmmdmmD',
        'LmmmmmdmmmmmmmmD',
        'LmmmmmmmmmmmmmmD',
        'LmdmmmmmmmmdmmmD',
        'DDDDDDDDDDDDDDDD',
    ]
    pal = {'L': SUL[4], 'm': SUL[3], 'd': SUL[1], 'D': SUL[2]}
    c = rows16(rows, pal)
    # a lighter aggregate grain beside each dark one (lit from the top-left)
    for y in range(16):
        for x in range(1, 16):
            if c.get(x, y) == SUL[1] and c.get(x - 1, y) == SUL[3]:
                c.px(x - 1, y, SUL[4])
    return c


# ============================================================================================ Helium-3 Cell
def helium3_cell():
    rows = [
        '................',
        '......oooo......',
        '.....oWWWwo.....',
        '.....oTTTto.....',
        '....oWWWWWwo....',
        '....oWvvvVwo....',
        '....oWvVVvwo....',
        '....oWvvvvwo....',
        '....oTTTTTto....',
        '....oWWWWWwo....',
        '....oWgggWwo....',
        '....oWWWWWwo....',
        '....oTTTTTto....',
        '....oWWWWWwo....',
        '.....ooooooo....',
        '................',
    ]
    pal = {'o': G[0], 'W': W[4], 'w': W[2], 'T': T[3], 't': T[1], 'v': VIO[2], 'V': VIO[4], 'g': G[2]}
    return rows16(rows, pal)


BLOCK_TEX = [
    ('orbital_collector_front', orbital_collector_front), ('orbital_collector_front_on', orbital_collector_front_on),
    ('orbital_collector_side', orbital_collector_side), ('orbital_collector_top', orbital_collector_top),
    ('plume_crystal_cluster', plume_crystal_cluster), ('sulfur_concrete', sulfur_concrete),
]
ITEM_TEX = [('helium3_cell', helium3_cell)]

MODELS, STATES = {}, {}


def tex(name):
    return f'starhaven:block/{name}'


def build_models():
    b = 'orbital_collector'
    MODELS[b] = {'parent': 'minecraft:block/orientable',
                 'textures': {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}}
    MODELS[b + '_on'] = {'parent': 'minecraft:block/orientable',
                         'textures': {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')}}
    v = {}
    for lit, suffix in (('false', ''), ('true', '_on')):
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            e = {'model': f'starhaven:block/{b}{suffix}'}
            if y:
                e['y'] = y
            v[f'facing={facing},lit={lit}'] = e
    STATES[b] = {'variants': v}
    # the cluster: a cross model turned like vanilla's amethyst clusters
    MODELS['plume_crystal_cluster'] = {'parent': 'minecraft:block/cross', 'render_type': 'minecraft:cutout',
                                       'textures': {'cross': tex('plume_crystal_cluster')}}
    rot = {'up': {}, 'down': {'x': 180}, 'north': {'x': 90}, 'south': {'x': 90, 'y': 180},
           'east': {'x': 90, 'y': 90}, 'west': {'x': 90, 'y': 270}}
    v = {}
    for facing, r in rot.items():
        for wl in ('false', 'true'):
            v[f'facing={facing},waterlogged={wl}'] = dict({'model': 'starhaven:block/plume_crystal_cluster'}, **r)
    STATES['plume_crystal_cluster'] = {'variants': v}
    MODELS['sulfur_concrete'] = {'parent': 'minecraft:block/cube_all', 'textures': {'all': tex('sulfur_concrete')}}
    STATES['sulfur_concrete'] = {'variants': {'': {'model': 'starhaven:block/sulfur_concrete'}}}


def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image()
    img.save(path)
    return img


def contact_sheet(images, items, renders):
    sheet = Image.new('RGBA', (1300, 620), g1.BG)
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 7C - planetary purposes (tools/art/generate_textures_stage7_planetary.py)', fill=g1.INK, font=fb)
    y = 50
    d.text((16, y), 'Orbital Collector (off / on, faces at 7x)', fill=(200, 220, 255), font=fb)
    y += 28
    x = 16
    for name in ('orbital_collector', 'orbital_collector_on'):
        r = renders[name]
        sheet.alpha_composite(r, (x, y))
        x += r.size[0] + 16
    for t in ('_front', '_front_on', '_side', '_top'):
        sheet.alpha_composite(images['orbital_collector' + t].resize((112, 112), Image.NEAREST), (x, y))
        d.text((x, y + 114), 'orbital_collector' + t, fill=g1.INK, font=f)
        x += 150
    y += 200
    d.text((16, y), 'Blocks and items (8x)', fill=(200, 220, 255), font=fb)
    y += 28
    x = 16
    for n, im in [('plume_crystal_cluster', images['plume_crystal_cluster']), ('sulfur_concrete', images['sulfur_concrete'])] + items:
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y))
        d.text((x, y + 130), n, fill=g1.INK, font=f)
        x += 170
    r = renders['sulfur_concrete']
    sheet.alpha_composite(r, (x, y))
    y += 170
    return sheet.crop((0, 0, 1300, y))


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    write_json(os.path.join(ASSETS, 'models/item', 'orbital_collector.json'), {'parent': 'starhaven:block/orbital_collector'})
    write_json(os.path.join(ASSETS, 'models/item', 'sulfur_concrete.json'), {'parent': 'starhaven:block/sulfur_concrete'})
    write_json(os.path.join(ASSETS, 'models/item', 'plume_crystal_cluster.json'),
               {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'starhaven:block/plume_crystal_cluster'}})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    images = dict(blocks)
    renders = {b: render_model(MODELS[b], images, scale=7) for b in ('orbital_collector', 'orbital_collector_on', 'sulfur_concrete')}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage7_planetary.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
