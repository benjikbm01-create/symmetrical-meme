#!/usr/bin/env python3
"""Starhaven Stage 6I art (workstream Infrastructure): the Fusion Reactor, the Hub Console and the Project Console
(front off/on, side, top), the fusion pellets, the Gene-Therapy Kit and the Fuel Recycler upgrade - textures,
block/item models, blockstates and the review sheet docs/art/contact_sheet_stage6_infra.png.
(Loot tables, tags and text: tools/data/generate_stage6_infra_data.py.)

Run:  python3 tools/art/generate_textures_stage6_infra.py

Same art direction and toolkit as the earlier machines (light from the top-left; clean white panels, coloured accents,
dark mechanics, lit displays; every pixel placed by a deliberate geometric rule or a hand-placed list; no noise, no
recolours). Each reads apart from the other machines at a glance:

  Fusion Reactor    a round porthole into a magnetic bottle: a violet-white plasma ring when running, two ice-blue
                    coolant gauges; sides wound with silver coil bands over an ice-blue coolant line
  Hub Console       an orbit chart on a navy screen: the station (white), the moored flagship alongside it (cyan),
                    an amber mooring beacon; a teal docking stripe on the sides
  Project Console   a graphite-framed research display with a violet orbit glyph and a gold progress bar; sample
                    drawers with coloured labels on the sides
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE, SH_GREEN, SH_RED, VIOLET, SH_ICE  # noqa: E402
import generate_textures as g1  # noqa: E402
from generate_textures import _panel, OUT_LIT, OUT_SHADOW  # noqa: E402
from generate_textures_stage2 import circle, render_model, write_json  # noqa: E402
from generate_textures_stage5 import SILVER  # noqa: E402
from generate_textures_stage5_worlds import _font  # noqa: E402
sys.path.insert(0, os.path.join(HERE, '..', 'data'))
import extra_states  # noqa: E402  (Stage 7J: block-state properties added later, e.g. the console's progress)

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
W, G, CY, N, T, O, GR, R = SH_WHITE, SH_GRAPH, SH_CYAN, SH_NAVY, SH_TEAL, SH_ORANGE, SH_GREEN, SH_RED


def ramp(*hs):
    return [hexc(h) for h in hs]


PLASMA = ramp('2a0a3e', '6a1e9a', 'b45ae6', 'e8b4ff', 'fff6ff')     # magnetically confined plasma (violet-white)
GOLD = ramp('4a3204', '8a6210', 'd6a32a', 'f2d25e', 'fff2b0')       # project progress / labels
CRYO = ramp('103a5c', '2a74a8', '5cc0ec', 'b4ecff', 'f4ffff')       # cryo pellet glow
GENE = ramp('0e3a20', '1e7a40', '3cc06a', '8af0a8', 'e0ffe8')       # gene-therapy serum (living green)
WHITE_PX = (255, 255, 255, 255)


# ============================================================================================ Fusion Reactor
def _fusion_front(on):
    c = Canvas(fill=W[3])
    _panel(c)
    # the porthole: graphite ring, dark chamber, the plasma torus seen edge-on (an ellipse ring)
    circle(c, 7.5, 6.5, 4.6, 6.1, lambda x, y, d, s: G[3] if s > 1 else (G[1] if s < -1 else G[2]))
    circle(c, 7.5, 6.5, -1, 4.6, lambda x, y, d, s: (12, 8, 20, 255))
    for y in range(16):
        for x in range(16):
            e = ((x - 7.5) / 3.9) ** 2 + ((y - 6.5) / 2.2) ** 2
            if 0.4 < e <= 1.0:
                if on:
                    col = PLASMA[4] if e < 0.62 else PLASMA[3] if e < 0.8 else PLASMA[2]
                    if y > 6.5 and e > 0.8:
                        col = PLASMA[1]
                else:
                    col = G[3] if y < 6.5 else G[2]
                c.px(x, y, col)
    if on:
        c.px(7, 6, PLASMA[2])
        c.px(8, 6, PLASMA[1])
        for x, y in ((4, 3), (11, 9)):
            c.px(x, y, PLASMA[2])
    # two coolant gauges (ice blue) and a status lamp
    for x in (3, 10):
        c.rect(x, 12, x + 2, 13, G[1])
        c.hline(x, x + (2 if on else 0), 12, SH_ICE[3] if on else SH_ICE[1])
    c.px(7, 12, GR[3] if on else R[2])
    c.px(8, 12, GR[2] if on else R[1])
    return c


def fusion_reactor_front():
    return _fusion_front(False)


def fusion_reactor_front_on():
    return _fusion_front(True)


def fusion_reactor_side():
    """White panel wound with three silver coil bands over a graphite core, an ice-blue coolant line below."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 2, 13, 10, G[2])
    for y0 in (3, 6, 9):
        for x in range(2, 14):                       # windings: alternate bright and mid wire, a dark gap under
            c.px(x, y0, SILVER[4] if x % 2 == 0 else SILVER[3])
            c.px(x, y0 + 1, SILVER[1])
    c.hline(1, 14, 12, SH_ICE[2])
    c.hline(1, 14, 13, SH_ICE[1])
    c.px(1, 12, SH_ICE[3])
    return c


def fusion_reactor_top():
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 3.4, 6.0, lambda x, y, d, s: SILVER[3] if s > 1 else SILVER[2] if s > -2 else SILVER[1])
    circle(c, 7.5, 7.5, -1, 3.4, lambda x, y, d, s: G[1] if d > 2 else G[2])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, SH_ICE[2])
    return c


# ============================================================================================ Hub Console
def _hub_front(on):
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 2, 13, 10, G[1])                    # bezel
    c.rect(3, 3, 12, 9, N[1] if on else N[0])     # screen
    # orbit chart: the station (a white block) at left, the flagship alongside it (a long cyan hull), a dashed arc
    st = W[4] if on else W[1]
    c.rect(4, 5, 5, 7, st)
    hull = CY[3] if on else N[3]
    c.hline(7, 11, 5, hull)
    c.hline(7, 11, 6, CY[2] if on else N[2])
    c.px(12, 5, hull)
    for x in range(4, 12, 2):
        c.px(x, 8, CY[1] if on else N[2])
    c.px(6, 6, O[3] if on else O[1])              # the mooring beacon between them
    # amber beacon lamp and two keys below the screen
    c.px(3, 12, O[3] if on else O[1])
    c.px(3, 13, O[2] if on else O[0])
    for x in (7, 10):
        c.rect(x, 12, x + 1, 13, G[2])
        c.px(x, 12, G[3])
    return c


def hub_console_front():
    return _hub_front(False)


def hub_console_front_on():
    return _hub_front(True)


def hub_console_side():
    """White panel, a teal docking stripe with chevrons, a small vent."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.hline(1, 14, 6, T[2])
    c.hline(1, 14, 7, T[1])
    for x in range(2, 14, 4):
        c.px(x, 6, T[3])
        c.px(x + 1, 7, T[3])
    for y in (10, 12):
        c.hline(4, 11, y, G[2])
        c.hline(4, 11, y + 1, W[2])
    return c


def hub_console_top():
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 2.0, 3.6, lambda x, y, d, s: O[3] if s > 0 else O[2])
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: O[4])
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        c.px(x, y, T[2])
    return c


# ============================================================================================ Project Console
def _project_front(on):
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3])
    c.vline(0, 0, 15, G[3])
    c.hline(0, 15, 15, G[0])
    c.vline(15, 0, 15, G[0])
    c.rect(2, 2, 13, 10, (10, 8, 18, 255))
    # an orbit glyph: a violet ellipse around a gold core
    for y in range(2, 11):
        for x in range(2, 14):
            e = ((x - 7.5) / 4.6) ** 2 + ((y - 6.0) / 2.4) ** 2
            if 0.7 < e <= 1.05:
                c.px(x, y, VIOLET[3] if on else VIOLET[1])
    c.rect(7, 5, 8, 6, GOLD[4] if on else GOLD[1])
    c.px(11, 4, VIOLET[4] if on else VIOLET[1])
    # the progress bar
    c.hline(2, 13, 12, G[0])
    c.hline(3, 9 if on else 5, 12, GOLD[3] if on else GOLD[1])
    c.hline(3, 12, 13, G[1])
    return c


def project_console_front():
    return _project_front(False)


def project_console_front_on():
    return _project_front(True)


def project_console_side():
    """White panel with three sample drawers, each with a coloured label (the worlds' materials)."""
    c = Canvas(fill=W[3])
    _panel(c)
    for i, (y, lab) in enumerate(((3, O), (7, T), (11, VIOLET))):
        c.rect(3, y, 12, y + 2, G[2])
        c.hline(3, 12, y, G[3])
        c.hline(6, 9, y + 1, lab[3])
        c.px(7, y + 2, G[0])
    return c


def project_console_top():
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 3.0, 5.0, lambda x, y, d, s: W[4] if s > 0 else W[1])
    circle(c, 7.5, 7.5, -1, 3.0, lambda x, y, d, s: G[2] if d > 1.2 else VIOLET[3])
    return c


# ============================================================================================ items
def fusion_fuel_pellet():
    """A stubby capsule: rounded silver end caps, a blue-glass body banded in the middle, a white-hot core glint."""
    c = Canvas()
    cx, cy = 7.5, 7.5
    for y in range(16):
        for x in range(16):
            # a capsule along the diagonal: distance to the segment (5,10)-(10,5), radius 3.1
            ax, ay, bx, by = 5.0, 10.0, 10.0, 5.0
            t = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
            px, py = ax + t * (bx - ax), ay + t * (by - ay)
            d = math.hypot(x - px, y - py)
            if d > 3.1:
                continue
            lit = (px - x) + (py - y) > 0.6            # upper-left of the axis is lit
            cap = t < 0.18 or t > 0.82
            if cap:
                col = SILVER[4] if lit and d > 1.2 else SILVER[3] if lit else SILVER[2] if d < 2.2 else SILVER[1]
            elif 0.46 < t < 0.56:
                col = G[3] if lit else G[2]           # the seal band
            else:
                col = SH_ICE[4] if lit and d > 1.4 else SH_ICE[3] if lit else CY[3] if d < 1.2 else SH_ICE[1]
            c.px(x, y, col)
    c.px(6, 7, WHITE_PX)
    c.px(9, 6, WHITE_PX)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def cryo_fusion_pellet():
    """A faceted crystal pellet glowing cyan, frost sparks around it."""
    c = Canvas()
    for y in range(3, 13):
        for x in range(4, 12):
            dx, dy = abs(x - 7.5), abs(y - 7.5)
            if dx / 3.6 + dy / 5.0 > 1.0:
                continue
            upper, left = y < 7.5, x < 7.5
            col = CRYO[4] if upper and left else CRYO[3] if upper else CRYO[2] if left else CRYO[1]
            if dx < 1 and dy < 2:
                col = CRYO[4]
            c.px(x, y, col)
    c.vline(7, 4, 11, CRYO[3])
    c.px(7, 6, WHITE_PX)
    for x, y in ((2, 4), (13, 10), (12, 3)):
        c.px(x, y, CRYO[3])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def gene_therapy_kit():
    """An auto-injector lying diagonally: graphite grip and plunger, a wide white body with a green serum window (a
    helix of lighter beads), a short silver needle."""
    c = Canvas()
    ax, ay, bx, by = 3.5, 12.5, 11.0, 5.0
    for y in range(16):
        for x in range(16):
            t = max(0.0, min(1.0, ((x - ax) * (bx - ax) + (y - ay) * (by - ay)) / ((bx - ax) ** 2 + (by - ay) ** 2)))
            px, py = ax + t * (bx - ax), ay + t * (by - ay)
            d = math.hypot(x - px, y - py)
            if d > 2.2:
                continue
            lit = (px - x) + (py - y) > 0.5
            if t < 0.22:
                col = G[3] if lit else G[1]
            elif 0.35 < t < 0.8:
                col = GENE[3] if lit else GENE[1] if d > 1.2 else GENE[2]
                if int(t * 14) % 2 == 0 and d < 1.2:
                    col = GENE[4]
            else:
                col = W[4] if lit else W[2]
            c.px(x, y, col)
    for x, y, col in ((12, 4, SILVER[4]), (13, 3, SILVER[3]), (14, 2, SILVER[2])):
        c.px(x, y, col)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_fuel_recycler():
    """An engine module: a graphite core cylinder ringed by an orange fuel loop with two green return arrows."""
    c = Canvas()
    circle(c, 7.5, 7.5, 4.4, 6.8, lambda x, y, d, s: O[3] if s > 3 else O[2] if s > -3 else O[1])
    circle(c, 7.5, 7.5, -1, 4.4, lambda x, y, d, s: G[3] if s > 2 else G[2] if s > -2 else G[1])
    circle(c, 7.5, 7.5, -1, 1.6, lambda x, y, d, s: SILVER[3])
    # return arrows on the loop (top right pointing down, bottom left pointing up)
    for x, y in ((12, 3), (13, 4), (12, 5), (11, 4)):
        c.px(x, y, GR[3])
    for x, y in ((3, 12), (2, 11), (3, 10), (4, 11)):
        c.px(x, y, GR[3])
    c.px(12, 4, GR[4])
    c.px(3, 11, GR[4])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


MACHINES = ['fusion_reactor', 'hub_console', 'project_console']
BLOCK_TEX = [(f.__name__, f) for f in (
    fusion_reactor_front, fusion_reactor_front_on, fusion_reactor_side, fusion_reactor_top,
    hub_console_front, hub_console_front_on, hub_console_side, hub_console_top,
    project_console_front, project_console_front_on, project_console_side, project_console_top)]
ITEM_TEX = [(f.__name__, f) for f in (fusion_fuel_pellet, cryo_fusion_pellet, gene_therapy_kit, upgrade_fuel_recycler)]

MODELS, STATES = {}, {}


def tex(name):
    return f'starhaven:block/{name}'


def build_models():
    for b in MACHINES:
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


def contact_sheet(images, items, renders):
    W_ = 1300
    sheet = Image.new('RGBA', (W_, 1000), g1.BG)
    d = ImageDraw.Draw(sheet)
    f, fb = _font(14), _font(20)
    d.text((16, 12), 'Starhaven Stage 6I - infrastructure (tools/art/generate_textures_stage6_infra.py)', fill=g1.INK, font=fb)
    y = 50
    for m in MACHINES:
        d.text((16, y), m.replace('_', ' ').title() + '  (off / on, faces at 7x)', fill=(200, 220, 255), font=fb)
        y += 28
        x = 16
        for name in (m, m + '_on'):
            r = renders[name]
            sheet.alpha_composite(r, (x, y))
            x += r.size[0] + 16
        for t in ('_front', '_front_on', '_side', '_top'):
            sheet.alpha_composite(images[m + t].resize((112, 112), Image.NEAREST), (x, y))
            d.text((x, y + 114), m + t, fill=g1.INK, font=f)
            x += 150
        y += 185
    d.text((16, y), 'Items (8x)', fill=(200, 220, 255), font=fb)
    y += 28
    x = 16
    for n, im in items:
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y))
        d.text((x, y + 130), n, fill=g1.INK, font=f)
        x += 170
    y += 160
    return sheet.crop((0, 0, W_, y))


def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image()
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {px[3] for px in im.get_flattened_data()}
        if alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    from shaped_machines import SHAPED   # Stage 7: generate_machine_models.py owns these
    for block, st in STATES.items():
        if block in SHAPED:
            continue
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), {**st, 'variants': extra_states.expand(block, st['variants'])})
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{block}'})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    images = dict(blocks)
    renders = {b: render_model(MODELS[b], images, scale=7) for b in MODELS}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_infra.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} blockstates, '
          f'contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
