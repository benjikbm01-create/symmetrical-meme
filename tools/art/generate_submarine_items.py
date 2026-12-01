#!/usr/bin/env python3
"""Item art of the Selkie Submersible: its kit, its packed crate and its seven upgrade cards (16x16 sprites).

Run:  python3 tools/art/generate_submarine_items.py

Writes src/main/resources/assets/starhaven/textures/item/<id>.png and models/item/<id>.json (item/generated) for
  selkie_submersible_kit, packed_submersible, sub_battery_cell, sub_oxygen_tank, sub_pressure_hull, sub_cargo_pod,
  sub_floodlights, sub_sonar, sub_efficient_thrusters
and docs/art/contact_sheet_submarine_items.png (every sprite at 8x next to the rover and exosuit families).

Same families as the Stage 3 vehicle items (generate_textures_stage3.py, whose helpers are reused): the kit is the
white supply crate with coloured corner guards and a glyph on its navy plate, the packed vehicle is the graphite crate
with two straps and a stencil, and upgrades are navy cards with a coloured corner. The submersible's colour is pale
ice blue (SH_ICE), as the rover's is orange and the exosuit's teal, so the vehicle a card belongs to shows at a glance.
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, grid, SH_ICE, SH_WHITE, SH_GRAPH, SH_O2, SH_WARM, SH_CYAN  # noqa: E402
import generate_textures_stage3 as g3  # noqa: E402
from generate_textures_stage3 import _crate, _packed, _card, OUT_LIT, OUT_SHADOW, X  # noqa: E402

ROOT = g3.ROOT
TEX = g3.TEX
ASSETS = g3.ASSETS
DOC_DIR = g3.DOC_DIR
ICE = SH_ICE
W, G = SH_WHITE, SH_GRAPH

# Extra grid letters for these sprites (on top of the shared palette X): ice-blue accent and oxygen code.
PAL = {'5': ICE[0], '6': ICE[1], '7': ICE[2], '8': ICE[3], '9': ICE[4]}

# Side view of the Selkie, nose left: glass bubble (b, drawn in pale ice blue), hull (w), duct and skids (g).
SUB_ICON = ['.bbb..w.',
            'b...wwww',
            'b..wwwwg',
            '.wwwwwwg',
            '..g..g..']
ACCENT = [ICE[0], ICE[0], ICE[1], ICE[2], ICE[3]]    # card corner / strap ramp: [3] light, [2] mid, [1] dark


def selkie_submersible_kit():
    """Selkie submersible kit: supply crate with ice-blue corner guards, a submarine glyph on its navy plate."""
    c = _crate((ICE[1], ICE[3]), [r.replace('b', '.') for r in SUB_ICON], 3, 5)
    grid(c, [r.replace('w', '.').replace('g', '.') for r in SUB_ICON], {'b': ICE[2]}, 3, 5)
    c.px(4, 5, ICE[4])                                    # glint on the bubble
    return c


def packed_submersible():
    """Packed Selkie: the graphite transport crate with ice-blue straps and a white submarine stencil."""
    return _packed(ACCENT, ['.gg..w', 'g..www', 'g.wwwg', '.wwwwg', '..g.g.'])


def _sub_upgrade(rows, pal=None):
    c = _card(ACCENT)
    grid(c, rows, dict(X, **PAL, **(pal or {})))
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def sub_battery_cell():
    """Sub battery cell: a sealed white capsule cell lying on its side, graphite end caps with terminals and a green
    charge window."""
    return _sub_upgrade([
        '................',
        '................',
        '................',
        '................',
        '.....HHHHHHL....',
        '...3HLLLLLLMD2..',
        '..43L1hhhG1MD21.',
        '..43L1hhhG1MD21.',
        '...2LLLLLLLMD1..',
        '....MMMMMMMDD...',
        '................',
        '................',
        '................',
        '................',
    ], {'h': (130, 224, 139, 255), 'G': (59, 181, 81, 255)})


def sub_oxygen_tank():
    """Sub oxygen tank: an upright white pressure bottle with the light-blue oxygen band, a graphite valve and a
    small gauge."""
    return _sub_upgrade([
        '................',
        '................',
        '.......43.......',
        '......4332......',
        '.......21.......',
        '......HHL.......',
        '.....HLLMD......',
        '.....HLLMD......',
        '.....rRQq.......',
        '.....rQQq.......',
        '.....HLLMD......',
        '.....HLLMD......',
        '.....MMMDD......',
        '................',
    ])


def sub_pressure_hull():
    """Sub pressure hull: a heavy bolted porthole from the reinforced hull, a thick white ring with eight graphite
    bolts around a deep ice-blue window with a glint."""
    c = _card(ACCENT)
    cx, cy = 7.5, 7.5
    for y in range(2, 14):
        for x in range(2, 14):
            d = math.hypot(x - cx, y - cy)
            lit = (cx - x) + (cy - y)
            if d <= 2.6:
                c.px(x, y, ICE[3] if lit > 1.5 else (ICE[2] if lit > -1 else ICE[1]))
            elif d <= 3.4:
                c.px(x, y, G[1])                           # seal
            elif d <= 5.2:
                c.px(x, y, W[4] if lit > 3 else (W[3] if lit > -1 else (W[2] if lit > -4 else W[1])))
    for k in range(8):                                     # bolts on the ring
        a = math.radians(22.5 + 45 * k)
        c.px(int(round(cx + 4.3 * math.cos(a))), int(round(cy + 4.3 * math.sin(a))), G[2])
    c.px(6, 6, ICE[4])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def sub_cargo_pod():
    """Sub cargo pod: one rounded white pod lying on its side with an ice-blue latch band, a dark hatch seam and a
    graphite mounting rail underneath."""
    return _sub_upgrade([
        '................',
        '................',
        '................',
        '................',
        '.....HHHHHL.....',
        '...HHLLLLLLMD...',
        '..HLLL2LLLLLMD..',
        '..H898289887D6..',
        '..HLLL2LLLLLMD..',
        '...MLLLLLLLMD...',
        '....MMMMMMMD....',
        '....3.....3.....',
        '...433333333....',
        '................',
    ])


def sub_floodlights():
    """Sub floodlights: two round warm lamps on a graphite bracket, throwing long beams forward (to the right)."""
    return _sub_upgrade([
        '................',
        '................',
        '................',
        '....43.......i..',
        '...4WW3...i.i...',
        '...3WWi1.i.i....',
        '...32i21........',
        '....3121........',
        '...4WW3.........',
        '...3WWi1.i.i....',
        '...32i21..i.i...',
        '....121......i..',
        '................',
        '................',
    ], {'W': SH_WARM[4], 'i': SH_WARM[2]})


def sub_sonar():
    """Sub sonar: a navy sonar dome on a graphite base sending out three cyan ping arcs to the upper right."""
    c = _card(ACCENT)
    pal = dict(X, **PAL)
    for r, col in ((4.5, SH_CYAN[3]), (6.6, SH_CYAN[2]), (8.7, SH_CYAN[1])):
        for y in range(2, 13):
            for x in range(3, 14):
                d = math.hypot(x - 4.5, y - 11.5)
                ang = math.degrees(math.atan2(11.5 - y, x - 4.5))
                if abs(d - r) < 0.55 and 15 < ang < 75:
                    c.px(x, y, col)
    grid(c, ['..vV..',
             '.vNvV.',
             'vNNNvV',
             'NNbNNv',
             '433332'], pal, 2, 8)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def sub_efficient_thrusters():
    """Efficient thrusters: a ducted propeller seen from behind (white duct with an orange lip, titanium blades, a
    graphite hub) with two teal flow lines streaming past it."""
    return _sub_upgrade([
        '................',
        '................',
        '................',
        '....HHHHHHL.....',
        '...HLLLLLLMD....',
        '...HL1J11pMD....',
        '...HL1sJs1MD.u..',
        '...HLs323s1D..T.',
        '...HL1s32J1D.u..',
        '...HLp1sJ1MD....',
        '...MLLLLLLMD.T..',
        '....MMMMMMD..u..',
        '................',
        '................',
    ])


ITEMS = [('selkie_submersible_kit', selkie_submersible_kit), ('packed_submersible', packed_submersible),
         ('sub_battery_cell', sub_battery_cell), ('sub_oxygen_tank', sub_oxygen_tank),
         ('sub_pressure_hull', sub_pressure_hull), ('sub_cargo_pod', sub_cargo_pod),
         ('sub_floodlights', sub_floodlights), ('sub_sonar', sub_sonar),
         ('sub_efficient_thrusters', sub_efficient_thrusters)]
FAMILY = ['pathfinder_rover_kit', 'strider_exosuit_kit', 'packed_rover', 'packed_exosuit', 'rover_battery_cell',
          'torque_motors', 'rover_floodlights', 'scanner_mast', 'exosuit_battery', 'storage_pods']


def contact_sheet(items):
    """New sprites at 8x (top row), the existing rover/exosuit family below for comparison, on two backgrounds."""
    z, pad = 8, 12
    fam = []
    for n in FAMILY:
        p = os.path.join(TEX, 'item', n + '.png')
        if os.path.exists(p):
            fam.append((n, Image.open(p).convert('RGBA')))
    cols = max(len(items), len(fam))
    cell = 16 * z + pad
    sheet = Image.new('RGBA', (cols * cell + pad, 2 * (16 + cell + 22 + 50) + pad), (28, 32, 38, 255))
    d = ImageDraw.Draw(sheet)
    y = pad
    for title, row in (('Selkie Submersible items (new)', items), ('Rover / exosuit family (reference)', fam)):
        d.text((pad, y), title, fill=(220, 226, 232, 255))
        y += 16
        for k, (n, im) in enumerate(row):
            x = pad + k * cell
            bg = Image.new('RGBA', (16 * z, 16 * z), (139, 139, 139, 255) if k % 2 else (198, 198, 198, 255))
            bg.alpha_composite(im.resize((16 * z, 16 * z), Image.NEAREST))
            sheet.alpha_composite(bg, (x, y))
            d.text((x, y + 16 * z + 3), n, fill=(170, 178, 186, 255))
        y += cell + 22
        for k, (n, im) in enumerate(row):          # 1x and 2x, as seen in the inventory
            x = pad + k * cell
            sheet.alpha_composite(im, (x, y))
            sheet.alpha_composite(im.resize((32, 32), Image.NEAREST), (x + 24, y))
        y += 50
    out = os.path.join(DOC_DIR, 'contact_sheet_submarine_items.png')
    sheet.convert('RGB').save(out)
    return out


def main():
    made = []
    for name, fn in ITEMS:
        c = fn()
        img = c.image() if isinstance(c, Canvas) else c
        path = os.path.join(TEX, 'item', name + '.png')
        img.save(path)
        model = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{name}'}}
        mpath = os.path.join(ASSETS, 'models', 'item', name + '.json')
        with open(mpath, 'w') as f:
            f.write(json.dumps(model, indent=2) + '\n')
        made.append((name, img))
    print(f'wrote {len(made)} item textures and models; sheet {os.path.relpath(contact_sheet(made), ROOT)}')


if __name__ == '__main__':
    main()
