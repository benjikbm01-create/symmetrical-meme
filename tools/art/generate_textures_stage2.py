#!/usr/bin/env python3
"""Starhaven Stage 2 art: block and item textures, block/item models and blockstates, environment views, navigation
icons and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage2.py

Writes
  * src/main/resources/assets/starhaven/textures/{block,item}/*.png      (16x16 sprites)
  * src/main/resources/assets/starhaven/textures/environment/{earth,moon}_orbit_view.png   (512x512)
  * src/main/resources/assets/starhaven/textures/gui/nav_{earth,moon,station,dock}.png      (32x32)
  * src/main/resources/assets/starhaven/{models/block,models/item,blockstates}/*.json       (Stage 2 blocks)
  * docs/art/contact_sheet_stage2.png   (every sprite at 8x, tiling previews and software renders of every model)

The identifiers, block states and model bounds follow docs/STAGE2_CONTENT.md. Same art direction and toolkit as the
Stage 1 generator (tools/art/generate_textures.py, whose palette and helpers are imported): white enamel with
teal/orange/navy accents, graphite mechanics, lit displays; light from the top-left; every pixel placed by hand
(``grid`` rows) or by a deliberate geometric rule. No random noise, no recolours of other sprites.

Element models (furniture, consoles, telescope) are described once in Python, written as Minecraft JSON and rendered
from the same description for the contact sheet, so the review image shows exactly what the game will draw. Every
element is checked against the bounds in the contract (after element rotation).
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, shade, CLEAR, GOLD, VIOLET, KAPTON,  # noqa: E402
                      SH_WHITE, SH_GREY, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_O2, SH_GREEN, SH_RED,
                      SH_WARM, SH_TITAN, SH_REGO, SH_BASALT, SH_ROCK)
import generate_textures as g1  # noqa: E402
from generate_textures import P, OUT_LIT, OUT_SHADOW, wpx, planes, crack, _panel, _path  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR

# ============================================================================================ palette additions
# Warm vessel enamel (the Wayfarer's interior: a softer, cream white than the habitat panels).
VW = [hexc('4a443d'), hexc('a89f93'), hexc('cbc3b7'), hexc('e6dfd3'), hexc('f8f4ec')]
# Dark blue-grey vessel deck.
VDECK = [hexc('141a24'), hexc('1f2734'), hexc('2a3444'), hexc('3a4659'), hexc('5d6b82')]
# Pale lunar highland rock (anorthosite): near-white with a faint warm cast.
ANO = [hexc('a3a4a0'), hexc('b4b5b0'), hexc('cdcec9'), hexc('dfe0dc'), hexc('f1f2ee')]
# Hydroponic substrate (dark mineral wool) and the regolith dust that settles on abandoned hardware.
SOIL = [hexc('17120f'), hexc('2a211b'), hexc('3b2f26'), hexc('4e4033'), hexc('6a5946')]
DUST = [hexc('6e675b'), hexc('8f8676'), hexc('aaa190'), hexc('c2b9a6'), hexc('d6cebd')]
SAFETY_Y = [hexc('3a2a08'), hexc('8a6414'), hexc('c99a22'), hexc('f2c53d'), hexc('ffe9a0')]
AMBER = [hexc('1c1206'), hexc('4a2f0c'), hexc('8a5a14'), hexc('e0a12e'), hexc('ffd98a')]
SCORCH = [hexc('1b1714'), hexc('2e2722'), hexc('4a3f36'), hexc('6b5f53')]

X = dict(P, **{
    # gold busbars / contacts
    '^': GOLD[0], '!': GOLD[1], 'Y': GOLD[2], 'Z': GOLD[3], '*': GOLD[4],
    # violet (zero-g crystal)
    '<': VIOLET[0], 'A': VIOLET[1], 'B': VIOLET[2], 'C': VIOLET[3], 'E': VIOLET[4],
    # amber screens (abandoned hardware)
    'f': AMBER[1], 'm': AMBER[2], 'l': AMBER[3], 'd': AMBER[4], 'F': AMBER[0],
    # warm vessel enamel
    '/': VW[0], '#': VW[1], '$': VW[2], '@': VW[3], '+': VW[4],
    # dust
    ':': DUST[1], '-': DUST[2], '"': DUST[3],
    # safety yellow
    'I': SAFETY_Y[3], 'i': SAFETY_Y[2],
})


def rows16(rows, pal=None, outline=False, fill=CLEAR, w=16, h=16):
    """Hand-drawn sprite from exactly w x h rows (asserts the size so mistakes show up immediately)."""
    assert len(rows) == h, f'{len(rows)} rows'
    for r in rows:
        assert len(r) == w, f'row of {len(r)}: {r!r}'
    pal = dict(X, **(pal or {}))
    if pal.get('.') is not None:            # '.' normally means "leave"; a palette may give it a colour instead
        pal['`'] = pal.pop('.')
        rows = [r.replace('.', '`') for r in rows]
    c = Canvas(w, h, fill)
    grid(c, rows, pal)
    if outline:
        c.outline(OUT_LIT, OUT_SHADOW)
    return c


def circle(c, cx, cy, r0, r1, fn):
    """Calls fn(x, y, d, s) for pixels with r0 < d <= r1 around (cx, cy); s > 0 on the upper-left (lit) side."""
    for y in range(c.h):
        for x in range(c.w):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            if r0 < d <= r1:
                col = fn(x, y, d, -dx - dy)
                if col is not None:
                    c.px(x, y, col)


def poly_fill(c, poly, col_fn):
    for y in range(c.h):
        for x in range(c.w):
            if g1._in_poly(x + 0.5, y + 0.5, poly):
                col = col_fn(x, y)
                if col is not None:
                    c.px(x, y, col)


W, G, T, O, N, CY = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN

# ============================================================================================ machines

def _docking_front(on):
    """Docking clamp console: an approach reticle on the screen (corner brackets, approach path), two clamp jaws with
    hazard faces and a status lamp. Docked (lit): the reticle glows and a green craft sits in the cradle."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL111111111111LD',
        'HL1BBzzaazzBB1LD',
        'HL1Bzzzaazzzb1LD',
        'HL1zzzzSSzzzz1LD',
        'HL1zzzSSSSzzz1LD',
        'HL1zzzSzzSzzz1LD',
        'HL1Bzzzzzzzzb1LD',
        'HL1BBzzzzzzbb1LD',
        'HL1qqqqqqqqqq1LD',
        'HLLLLLLLLLLLLLLD',
        'HL4332LkkL2334LD',
        'HL2OO1LkkL1OO2LD',
        'HL2111MMMM1112LD',
        'LDDDDDDDDDDDDDDD',
    ]
    if on:
        pal = {'B': CY[3], 'b': CY[2], 'a': CY[2], 'S': SH_GREEN[3], 'k': SH_GREEN[3], 'q': CY[1], 'z': CY[0]}
        c = rows16(rows, pal)
        c.px(7, 12, SH_GREEN[4])
        c.px(7, 5, SH_GREEN[4])
    else:
        pal = {'B': CY[2], 'b': CY[1], 'a': CY[1], 'S': hexc('061018'), 'k': G[2], 'q': G[1], 'z': hexc('061018')}
        c = rows16(rows, pal)
        c.px(8, 13, G[1])
        c.px(8, 12, G[1])
    return c


def docking_port_front():
    return _docking_front(False)


def docking_port_front_on():
    return _docking_front(True)


def docking_port_side():
    """Side: two hydraulic clamp rams (graphite cylinders, titanium rods) under a mounting bar, hazard foot band."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL433333333332LD',
        'HL222222222221LD',
        'HLL43LLLLLL43LLD',
        'HLL32LLLLLL32LLD',
        'HLL32LLLLLL32LLD',
        'HLLJsLLLLLLJsLLD',
        'HLLjsLLLLLLjsLLD',
        'HLLjsLLLLLLjsLLD',
        ',,,js,,,,,,js,,,',
        ';;;43;;;;;;43;;;',
        'HL433222222332LD',
        'HL222222222221LD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    for x in range(2, 14):
        if (x + 13) % 4 < 2:
            c.px(x, 13, O[2])
    return c


def docking_port_top():
    """Top: the docking collar seen from above: graphite ring, dark throat, four orange clamp latches and a teal
    alignment cross."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 5.4, 6.8, lambda x, y, d, s: G[4] if s > 2 else (G[1] if s < -2 else G[3]))
    circle(c, 7.5, 7.5, 4.4, 5.4, lambda x, y, d, s: G[1] if s > 0 else G[2])
    circle(c, 7.5, 7.5, -1, 4.4, lambda x, y, d, s: N[1] if s > 2 else N[0])
    for x, y in ((7, 2), (7, 12)):
        grid(c, ['pO'], X, x, y)
    for x, y in ((2, 7), (12, 7)):
        grid(c, ['p', 'O'], X, x, y)
    grid(c, ['.T.', 'TUT', '.T.'], X, 6, 6)
    c.px(9, 9, T[1])
    return c


def _tank_side(level):
    """Fuel storage tank wall: a tall sight-gauge window filled in quarters (0..4) with orange fuel, quarter ticks,
    two reinforcing ribs and an orange fuel-drop label."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLL111111LLLLD',
        'HLLLL1____3DDLLD',
        'HLLLL1____3LLLLD',
        'HMMMM1____3MMMMD',
        'HHHHH1____3DDHHD',
        'HLLLL1____3LLLLD',
        'HLpLL1____3LLLLD',
        'HpOoL1____3DDLLD',
        'HOOoL1____3LLLLD',
        'HLoLL1____3LLLLD',
        'HMMMM1____3DDMMD',
        'HHHHH1____3HHHHD',
        'HLLLL1____3LLLLD',
        'HLLLL333333LLLLD',
        'LDDDDDDDDDDDDDDD',
    ]
    c = rows16(rows)
    for k in range(4):                      # quarter k = 0 bottom .. 3 top: rows 11-3k .. 13-3k
        for dy in range(3):
            y = 11 - 3 * k + dy
            full = k < level
            for x in range(6, 10):
                if full:
                    col = (O[3], O[2], O[2], O[1])[x - 6]
                    if y == 11 - 3 * (level - 1) and dy == 0:
                        col = O[4] if x < 9 else O[3]      # meniscus on the top filled quarter
                else:
                    col = N[1] if x == 6 else N[0]
                    if (x + y) % 7 == 0:
                        col = N[2]                          # reflection streak on the empty glass
                c.px(x, y, col)
    return c


def fuel_storage_tank_top():
    """Top: a round orange filler cap with a graphite grip bar in a raised collar, a pressure relief valve with a red
    tag and four corner bolts."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 6.5, 6.5, 3.7, 4.9, lambda x, y, d, s: W[4] if s > 1.5 else (W[1] if s < -1.5 else W[2]))
    circle(c, 6.5, 6.5, -1, 3.7, lambda x, y, d, s: O[4] if s > 3.2 else (O[3] if s > 0.5 else (O[1] if s < -2.6 else O[2])))
    for x in range(4, 10):
        c.px(x, 6, G[3])
        c.px(x, 7, G[1])
    c.px(4, 6, O[2]); c.px(9, 7, O[1]); c.px(4, 7, O[1]); c.px(9, 6, O[2])
    grid(c, ['.43.', '4332', '3221', '.11.'], X, 10, 10)    # relief valve
    c.px(11, 11, SH_RED[3])
    c.px(12, 11, SH_RED[2])
    for x, y in ((2, 13), (13, 2), (13, 13)):
        c.px(x, y, G[3])
        c.px(x + 1 if x < 15 else x, y + 1 if y < 15 else y, W[1])
    return c


def fuel_storage_tank_bottom():
    """Underside: four rubber feet and a drain plug."""
    c = Canvas(fill=W[2])
    _panel(c)
    for x, y in ((1, 1), (12, 1), (1, 12), (12, 12)):
        grid(c, ['232', '321', '211'], X, x, y)
    grid(c, ['.33.', '3OO2', '3oo2', '.22.'], X, 6, 6)
    return c


def _shipyard_front(on):
    """Shipyard console: a blueprint of a shuttle in profile on the screen (nose left, canopy, tail fin, landing legs;
    dim when idle, bright with a scan line while building), teal and orange keys and a status lamp."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL111111111111LD',
        'HL1azzzzzzzzc1LD',
        'HL1zzzccccczc1LD',
        'HL1zzcbbbbbcc1LD',
        'HL1ccbbbbbbbb1LD',
        'HL1zccccccccc1LD',
        'HL1zzzczzzzcz1LD',
        'HL1azcczzzcca1LD',
        'HL111111111111LD',
        'HLLLLLLLLLLLLLLD',
        'HLtuTLOpOLLL2LLD',
        'HLLLLLLLLLLL1LLD',
        'HMMMMMMMMMMMMMMD',
        'LDDDDDDDDDDDDDDD',
    ]
    if on:
        c = rows16(rows, {'c': CY[4], 'b': CY[2], 'a': CY[2], 'z': CY[0]})
        for x in range(3, 13):                       # scan line sweeping the blueprint
            c.px(x, 8, CY[3] if c.get(x, 8) == CY[4] else CY[1])
        c.px(12, 12, SH_GREEN[3])
        c.px(12, 13, SH_GREEN[1])
    else:
        c = rows16(rows, {'c': CY[2], 'b': CY[1], 'a': CY[1], 'z': hexc('061018')})
    return c


def shipyard_console_front():
    return _shipyard_front(False)


def shipyard_console_front_on():
    return _shipyard_front(True)


def shipyard_console_side():
    """Side: a rack of vertical cooling slots over the shared habitat stripe, an orange service tab below."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLMMMMMMMMMMMMLD',
        'HLM1H1H1H1H1HHLD',
        'HLM1H1H1H1H1HHLD',
        'HLM1H1H1H1H1HHLD',
        'HLM1H1H1H1H1HHLD',
        'HLHHHHHHHHHHHHLD',
        'HLLLLLLLLLLLLLLD',
        'HMMMMMMMMMMMMMMM',
        ',,,,,,,,,,,,,,,,',
        ';;;;;;;;;;;;;;;;',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLpOOLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def shipyard_console_top():
    """Top: a holo-projector: a round cyan emitter lens in a graphite well with four teal corner markers."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(3, 3, 12, 12, G[2])
    c.hline(3, 12, 3, G[1])
    c.vline(3, 3, 12, G[1])
    c.hline(4, 12, 12, G[3])
    c.vline(12, 4, 12, G[3])
    circle(c, 7.5, 7.5, 2.2, 3.4, lambda x, y, d, s: G[4] if s < -1 else G[3])
    circle(c, 7.5, 7.5, -1, 2.2, lambda x, y, d, s: CY[4] if s > 1.5 else (CY[3] if s > -0.5 else CY[2]))
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.px(x, y, T[3])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, W[2])
    return c


def _research_front(on):
    """Lab bench analyser: a sample chamber with three vials (teal, violet, orange) on a rack, a level readout and a
    keypad. Working: the chamber is backlit and the readout climbs."""
    rows = [
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL1111111111L22D',
        'HL1kkkkkkkk1L12D',
        'HL1````````1L1.D',
        'HL1`33`33`331L1D',
        'HL1`MD`MD`MD1L1D',
        'HL1`uT`CB`pO1L1D',
        'HL1`Tt`BA`Oo1L1D',
        'HL1`Tt`BA`Oo1L1D',
        'HL14444444441L1D',
        'HL1111111111L12D',
        'HLLLLLLLLLLLLLLD',
        'HL3232323LLMOMLD',
        'HMMMMMMMMMMMMMMD',
        'LDDDDDDDDDDDDDDD',
    ]
    bg = CY[1] if on else G[1]
    c = rows16(rows, {'`': bg, 'k': SH_WARM[4] if on else G[2]})
    if on:
        c.hline(3, 10, 4, CY[2])
    for y in range(3, 11):     # readout column x=14
        lit = on and y >= 5
        c.px(14, y, (SH_GREEN[4] if y == 5 else SH_GREEN[3]) if lit else (G[0] if y < 9 else SH_GREEN[1]))
    return c


def research_station_front():
    return _research_front(False)


def research_station_front_on():
    return _research_front(True)


def research_station_side():
    """Side: two sample drawers with graphite pulls and colour-coded labels (teal, violet)."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLDDDDDDDDDDDDLD',
        'HLDHHHHHHHHHHMLD',
        'HLDHuTLL4332LMLD',
        'HLDHLLLLLLLLLMLD',
        'HLDMMMMMMMMMMMLD',
        'HLLLLLLLLLLLLLLD',
        'HLDDDDDDDDDDDDLD',
        'HLDHHHHHHHHHHMLD',
        'HLDHCBLL4332LMLD',
        'HLDHLLLLLLLLLMLD',
        'HLDMMMMMMMMMMMLD',
        'HLLLLLLLLLLLLLLD',
        'HMMMMMMMMMMMMMMD',
        'LDDDDDDDDDDDDDDD',
    ])


def research_station_top():
    """Top: a recessed graphite sample tray holding three petri dishes with teal, violet and green cultures."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 2, 13, 13, G[2])
    c.hline(2, 13, 2, G[1])
    c.vline(2, 2, 13, G[1])
    c.hline(3, 13, 13, G[3])
    c.vline(13, 3, 13, G[3])
    for cx, cy, ramp in ((5.0, 5.5, T), (10.0, 5.0, VIOLET), (7.5, 10.0, SH_GREEN)):
        circle(c, cx, cy, 1.6, 2.6, lambda x, y, d, s: W[4] if s > 0.8 else W[2])
        circle(c, cx, cy, -1, 1.6, lambda x, y, d, s, r=ramp: r[3] if s > 0.5 else r[2])
    return c


def _crystallizer_front(on):
    """Microgravity furnace: a round porthole ringed by heater coils with a violet crystal floating in the middle of
    the chamber. Working: the chamber glows violet, the coils glow orange."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.hline(1, 14, 1, W[3])
    cx, cy = 7.5, 6.5
    circle(c, cx, cy, 5.0, 6.2, lambda x, y, d, s: W[1] if s > 1.5 else (W[4] if s < -1.5 else W[2]))
    if on:
        circle(c, cx, cy, 4.0, 5.0, lambda x, y, d, s: O[3] if (x + y) % 2 else O[2])
        circle(c, cx, cy, -1, 4.0, lambda x, y, d, s: VIOLET[2] if d > 2.6 else VIOLET[3])
        crystal = {'1': VIOLET[4], '2': hexc('ffffff'), '3': VIOLET[3]}
    else:
        circle(c, cx, cy, 4.0, 5.0, lambda x, y, d, s: G[2] if (x + y) % 2 else G[1])
        circle(c, cx, cy, -1, 4.0, lambda x, y, d, s: G[0])
        crystal = {'1': VIOLET[2], '2': VIOLET[3], '3': VIOLET[1]}
    grid(c, ['.1.', '121', '113', '.3.'], crystal, 6, 4)
    grid(c, ['C', 'A'] if on else ['A', '<'], X, 11, 4)    # a second, smaller seed crystal
    # label strip, zero-g lamp and a pressure readout
    grid(c, ['MMMMMMMMMMMMMM'], X, 1, 13)
    for x in range(2, 10):
        c.px(x, 14, VIOLET[2] if on else VIOLET[1])
    c.px(12, 14, SH_GREEN[3] if on else G[2])
    c.px(13, 14, W[2])
    return c


def orbital_crystallizer_front():
    return _crystallizer_front(False)


def orbital_crystallizer_front_on():
    return _crystallizer_front(True)


def orbital_crystallizer_side():
    """Side: a bank of graphite radiator fins under an orange heat-warning chevron, a violet process stripe."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLpLLLLLLLD',
        'HLLLLLpOoLLLLLLD',
        'HLLLLpOLOoLLLLLD',
        'HL0000000000000D',
        'HL4040404040401D',
        'HL3030303030301D',
        'HL3030303030301D',
        'HL3030303030301D',
        'HL3030303030301D',
        'HL2020202020201D',
        'HL1111111111111D',
        'HLLLLLLLLLLLLLLD',
        'HLABBBBBBBBBBCLD',
        'LDDDDDDDDDDDDDDD',
    ])
    return c


def orbital_crystallizer_top():
    """Top: two graphite gas lines meeting at a violet sight glass, four bolts."""
    c = Canvas(fill=W[3])
    _panel(c)
    for x in range(1, 15):
        c.px(x, 7, G[3])
        c.px(x, 8, G[1])
    for y in range(1, 15):
        c.px(7, y, G[3])
        c.px(8, y, G[1])
    circle(c, 7.5, 7.5, 2.0, 3.2, lambda x, y, d, s: G[4] if s > 1 else G[2])
    circle(c, 7.5, 7.5, -1, 2.0, lambda x, y, d, s: VIOLET[3] if s > 0.5 else VIOLET[2])
    c.px(7, 7, VIOLET[4])
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.px(x, y, W[4])
        c.px(x + 1, y + 1, W[1])
    return c


# ============================================================================================ habitat furniture

def _locker_front():
    """Tall white cabinet door in a recessed gap: louvred vents top and bottom, a vertical pull handle, a small teal
    status light and the habitat stripe as a name plate."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HDDDDDDDDDDDDDLD',
        'HDHHHHHHHHHHHMLD',
        'HDHLL111111LLMLD',
        'HDHLLHHHHHHLLMLD',
        'HDHLL111111LLMLD',
        'HDHLLHHHHHHLLMLD',
        'HDHLLLLLLLL43MLD',
        'HDHLUtLLLLL32MLD',
        'HDH,,,,,,,,32MLD',
        'HDH;;;;;;;;21MLD',
        'HDHLLLLLLLLLLMLD',
        'HDHLL111111LLMLD',
        'HDHLLHHHHHHLLMLD',
        'HDMMMMMMMMMMMMLD',
        'LDDDDDDDDDDDDDDD',
    ])


def locker_front():
    return _locker_front()


def locker_side():
    """Side: plain enamel with a vertical seam and the shared habitat stripe (lines up with hull walls)."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HMMMMMMMDMMMMMMD',
        'HHHHHHHHDHHHHHHD',
        ',,,,,,,,,,,,,,,,',
        ';;;;;;;;;;;;;;;;',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'HLLLLLLLDHLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])


def locker_top():
    """Top: an enamel lid with a breather vent and four screws."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HHMLLLLLLLLLLHMD',
        'HMDLLLLLLLLLLMDD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLMMMMMMLLLLD',
        'HLLLM1111112LLLD',
        'HLLLM333333HLLLD',
        'HLLLM1111112LLLD',
        'HLLLM333333HLLLD',
        'HLLLLHHHHHHLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HHMLLLLLLLLLLHMD',
        'HMDLLLLLLLLLLMDD',
        'LDDDDDDDDDDDDDDD',
    ])


def hydroponic_tray_top():
    """Substrate bed seen from above (the tray rim is modelled): dark mineral-wool slabs, each with a row of planting
    holes, separated by two thin water channels with lit ripples."""
    S = SOIL
    c = Canvas(fill=S[2])
    for y in range(16):
        for x in range(16):
            col = S[2]
            if x in (5, 10):                         # water channels
                col = SH_O2[2] if (y % 4) else SH_O2[3]
            elif x in (4, 9, 14):
                col = S[1]                           # shadowed slab edge beside a channel
            elif x in (1, 6, 11) or y % 8 == 0:
                col = S[3]                           # lit slab edge
            if x not in (5, 10) and y % 4 == 2 and x % 5 in (2, 3):
                col = S[0] if x % 5 == 2 else S[1]   # planting holes
            c.px(x, y, col)
    return c


def hydroponic_tray_side(level=3):
    """Tray wall: white enamel with a teal band, a narrow water-level window and graphite feet at the bottom. Stage 7J:
    the window shows the reservoir (block state ``water`` 0-3): ``level`` rows of water from the bottom, the top one
    lit as the surface; empty rows are dark glass."""
    win = []
    for row in range(3):                              # top to bottom
        filled = row >= 3 - level
        surface = filled and row == 3 - level
        win.append('HLL1' + ('QQ' if surface else 'qq' if filled else '00') + '2LLLLLLLLD')
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLL1111LLLLLLLLD',
        win[0],
        win[1],
        win[2],
        'HLLHHHHLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'tTTTTTTTTTTTTTTt',
        'uuuuuuuuuuuuuuuT',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'MMMMMMMMMMMMMMMD',
        '1221111111111221',
        '0110........0110',
    ], {'.': SH_GRAPH[0]})


def hydroponic_tray_rim():
    """Rim of the tray: lit white top with a teal drip edge (used by the four rim elements)."""
    return rows16([
        'HHHHHHHHHHHHHHHH',
        'LLLLLLLLLLLLLLLL',
        'HHHHHHHHHHHHHHHH',
        'LLLLLLLLLLLLLLLL',
        'MMMMMMMMMMMMMMMM',
        'DDDDDDDDDDDDDDDD',
        'HHHHHHHHHHHHHHHH',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'MMMMMMMMMMMMMMMM',
        'MMMMMMMMMMMMMMMM',
        'DDDDDDDDDDDDDDDD',
    ])


def bunk_mattress():
    """Mattress top: navy cover with quilting stitches, a folded teal-edged blanket over the north two thirds."""
    c = Canvas(fill=N[2])
    for y in range(16):
        for x in range(16):
            col = N[2]
            if y >= 10:                              # bare mattress at the pillow end (south)
                col = N[3] if (x + y) % 4 == 0 and 1 < x < 14 else N[2]
            else:                                    # blanket: soft folds every 3 rows, lit fold crest
                k = y % 3
                col = N[3] if k == 0 else (N[2] if k == 1 else N[1])
            if x in (0, 15) or y in (0, 15):
                col = N[1]
            c.px(x, y, col)
    for x in range(1, 15):                           # blanket's turned-down hem
        c.px(x, 9, T[2])
        c.px(x, 10, N[0])
    c.px(0, 9, T[1])
    c.px(15, 9, T[1])
    return c


def bunk_frame():
    """Bunk frame sheet: white rails with a teal stripe (rows 0..5), the pillow (rows 6..11), graphite legs and the
    headboard face (rows 12..15)."""
    return rows16([
        'HHHHHHHHHHHHHHHH',
        'LLLLLLLLLLLLLLLL',
        'TTTTTTTTTTTTTTTT',
        'LLLLLLLLLLLLLLLL',
        'LLLLLLLLLLLLLLLL',
        'MMMMMMMMMMMMMMMM',
        'HHHHHHHHHHHHHHHL',
        'HHHHHHHHHHHHHHLL',
        'HLLLLLLLLLLLLLLM',
        'LLLLLLLLLLLLLLLM',
        'LLMLLLLLLLLLLMLM',
        'MMMMMMMMMMMMMMMD',
        '3332HLLLLLLLLLLM',
        '3221HL,,,,,,,,LM',
        '2211HL;;;;;;;;LM',
        '1110MMMMMMMMMMMD',
    ])


def chair_sheet():
    """Chair sheet: navy cushion (top-left 12x12 with piping), white shell (right columns and bottom rows),
    graphite base (bottom-left)."""
    c = Canvas(fill=W[3])
    for y in range(12):
        for x in range(12):
            col = N[2]
            if x in (0, 11) or y in (0, 11):
                col = N[1]
            elif x in (1, 10) or y in (1, 10):
                col = N[3] if (x < 6 and y < 6) else N[2]
            if 3 <= x <= 8 and y in (4, 7):
                col = N[1]                           # tufting seams
            c.px(x, y, col)
    for y in range(16):
        for x in range(12, 16):
            c.px(x, y, (W[4], W[3], W[3], W[2])[x - 12])
    for y in range(12, 16):
        for x in range(0, 12):
            c.px(x, y, (G[3], G[2], G[2], G[1])[y - 12] if x < 6 else (W[4], W[3], T[2], W[2])[y - 12])
    return c


def table_top():
    """Table top: white enamel with a lit edge, a teal inlay line and a soft centre sheen."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLuTTTTTTTTTTuLD',
        'HLTHHHLLLLLLLTLD',
        'HLTHLLLLLLLLLTLD',
        'HLTHLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLLTLD',
        'HLTLLLLLLLLLMTLD',
        'HLuTTTTTTTTTTuLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ])
    return c


def table_sheet():
    """Table sheet: edge band of the top (rows 0..2), graphite pedestal (columns 0..3), foot plate (rows 12..15)."""
    c = Canvas(fill=G[2])
    for x in range(16):
        c.px(x, 0, W[4])
        c.px(x, 1, T[2])
        c.px(x, 2, W[2])
    for y in range(3, 12):
        for x in range(16):
            c.px(x, y, (G[4], G[3], G[2], G[1])[x % 4])
    for y in range(12, 16):
        for x in range(16):
            c.px(x, y, (W[4], W[3], W[2], G[1])[y - 12])
    return c


def wall_lamp_sheet():
    """Wall lamp sheet: warm lens (0..3, 0..3, brightest in the middle), lens rim (4..7, 0..3), graphite housing
    front (8..15, 0..7) and sides (0..7, 4..7), the white mounting plate (8..15, 8..15) with four screws."""
    c = Canvas(fill=W[3])
    grid(c, ['iWWi', 'WWWW', 'WWWW', 'iWWw'], X, 0, 0)
    for y in range(4):
        for x in range(4, 8):
            c.px(x, y, (SH_WARM[3], SH_WARM[2], SH_WARM[2], SH_WARM[1])[y])
    for y in range(8):
        for x in range(8, 16):
            col = (G[4], G[3], G[3], G[2], G[2], G[2], G[1], G[1])[y]
            if x == 8:
                col = G[3]
            if x == 15:
                col = G[1]
            c.px(x, y, col)
    for y in range(4, 8):
        for x in range(8):
            c.px(x, y, (G[3], G[2], G[2], G[1])[y - 4])
    for y in range(8, 16):
        for x in range(16):
            lx, ly = x - 8, y - 8
            col = W[3]
            if ly == 0 or lx == 0:
                col = W[4]
            if ly == 7 or lx == 7:
                col = W[2]
            c.px(x, y, col)
    for x, y in ((9, 9), (14, 9), (9, 14), (14, 14)):
        c.px(x, y, W[1])
    for y in range(8, 16):                           # left half (unused by the model): plain enamel
        for x in range(8):
            c.px(x, y, W[3])
    return c


def status_display_sheet():
    """Status display: a white bezel and a cyan screen with readouts (O2 bar, power bar, pressure trace and a small
    habitat glyph), plus frame strips for the sides."""
    c = rows16([
        'HHHHHHHHHHHHHHHH',
        'HHHHHHHHHHHHHHHL',
        'HHHHHHHHHHHHHHLD',
        'HH____________LD',
        'HH_ccc_e___bb_LD',
        'HH____________LD',
        'HH_RRRRRRrq___LD',
        'HH____________LD',
        'HH_hhhhGg_____LD',
        'HH____________LD',
        'HH_b__b_____U_LD',
        'HH__bb_bb__uUuLD',
        'HH_______b__T_LD',
        'HH____________LD',
        'HMMMMMMMMMMMMMMD',
        'DDDDDDDDDDDDDDDD',
    ], {'_': hexc('061620'), 'R': SH_O2[4], 'r': SH_O2[3], 'q': SH_O2[1], 'h': SH_GREEN[4], 'G': SH_GREEN[3],
        'g': SH_GREEN[1], 'U': CY[4], 'u': CY[3], 'T': CY[2]})
    return c


# ============================================================================================ moon / sites

ANO_PLANES = [
    (4, [(1, -0.5), (8, -0.5), (6.5, 3.5), (2, 4.5)]),
    (2, [(9, 5), (15.5, 3.5), (17.5, 9), (12, 10.5)]),
    (4, [(2, 9), (6.5, 8), (8, 13), (3, 14.5)]),
]


def anorthosite():
    """Pale lunar highland rock: soft raised and recessed planes in an almost-white stone, with short plagioclase
    laths (pale bluish streaks with a lit end) set along two crystal directions, and two point glints."""
    c = planes(ANO, 3, ANO_PLANES)
    lath = hexc('eef4f8')
    lath_lo = hexc('c6cfd4')
    for x0, y0, dx, n in ((9, 1, 1, 4), (1, 6, 1, 3), (11, 12, 1, 4), (5, 15, 1, 3), (13, 6, -1, 3), (7, 9, -1, 3)):
        for k in range(n):
            wpx(c, x0 + k * dx, y0 + k, lath)
            wpx(c, x0 + k * dx, y0 + k + 1, lath_lo)
        wpx(c, x0, y0, hexc('ffffff'))
    for x, y in ((4, 2), (14, 14)):
        wpx(c, x, y, hexc('ffffff'))
        wpx(c, x + 1, y + 1, ANO[1])
    crack(c, [(12, 1), (13, 3)], ANO)
    return c


def salvage_debris():
    """Wreckage: two twisted white hull panels (one showing its teal stripe, one flipped to its grey underside),
    the exposed graphite frame between them and a snapped orange cable ending in bare copper."""
    c = Canvas(fill=G[1])
    # dark interior lattice: graphite frame members
    for y in range(16):
        for x in range(16):
            if (x + 2 * y) % 9 == 0:
                c.px(x, y, G[0])
    for x, y in _path((0, 13), (15, 4)):
        c.px(x, y, G[3])
        c.px(x, y + 1, G[2])
        c.px(x, y + 2, G[0])
    for x, y in _path((6, 0), (6, 15)):
        c.px(x, y, G[2])
        c.px(x + 1, y, G[3]) if y % 4 else c.px(x + 1, y, G[4])
    # panel A: bent white panel in the upper left, lit edge on top, torn lower edge
    A = [(-0.5, -0.5), (10.5, -0.5), (9, 3), (5.5, 6), (2, 8.5), (-0.5, 9)]
    poly_fill(c, A, lambda x, y: W[4] if y == 0 else (W[3] if x + y < 8 else W[2]))
    for x, y in ((0, 5), (1, 5), (2, 5), (3, 4), (4, 4), (5, 3), (6, 3)):
        c.px(x, y, T[2])
        c.px(x, y + 1, blend(T[2], W[3], 0.5))
    for x, y in ((10, 0), (9, 1), (9, 2), (8, 3), (7, 4), (6, 5), (5, 6), (4, 7), (3, 7), (2, 8), (1, 8), (0, 9)):
        c.px(x, y, W[1])
    c.px(2, 2, W[4])
    c.px(3, 3, W[1])
    # panel B: flipped panel in the lower right (underside: grey enamel with stiffener ribs)
    B = [(16.5, 8), (16.5, 16.5), (7, 16.5), (10, 13), (13, 10)]
    poly_fill(c, B, lambda x, y: W[2] if (x - y) % 4 else W[1])
    for x, y in ((15, 8), (14, 9), (13, 10), (12, 11), (11, 12), (10, 13), (9, 14), (8, 15)):
        c.px(x, y, W[4])
    c.px(14, 13, G[3])
    c.px(12, 15, G[3])
    # small shard top right
    grid(c, ['.HL', 'HLM', 'LMD'], X, 12, 1)
    # snapped cable: orange with a dark side, bare copper strands at the break
    for x, y in ((0, 11), (1, 11), (2, 11), (3, 10), (4, 10), (5, 10), (6, 9), (7, 9), (8, 9)):
        c.px(x, y, O[3])
        c.px(x, y + 1, O[1])
    grid(c, ['P.', '.P', 'p.'], X, 9, 8)
    return c


def weathered_hull():
    """An abandoned hull panel: the Stage 1 panel layout (lit edge, seam, groove, stripe, rivets) gone dull, a soot
    fan blown up from the lower left corner (quantised bands, streaks every 18 degrees) and regolith dust banked
    against the bottom edge."""
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[3])
    c.vline(0, 0, 14, W[3])
    c.hline(0, 15, 15, W[1])
    c.vline(15, 0, 15, W[1])
    c.hline(1, 14, 8, W[1])
    c.hline(1, 14, 9, W[3])
    c.hline(0, 15, 10, blend(T[2], W[2], 0.6))
    c.hline(0, 15, 11, blend(T[1], W[2], 0.55))
    for x, y in ((2, 2), (12, 2)):
        c.px(x, y, W[3])
        c.px(x + 1, y + 1, W[1])
    for y in range(16):
        for x in range(16):
            dx, dy = x + 1.5, 16.5 - y
            d = math.hypot(dx, dy)
            ang = math.degrees(math.atan2(dy, dx))
            streak = (int(ang // 18) % 2 == 0)
            reach = 10.5 if streak else 7.5
            if d < reach:
                k = 0.55 if d < reach * 0.45 else 0.35 if d < reach * 0.75 else 0.18
                c.px(x, y, blend(c.get(x, y), SCORCH[1], k))
    for x in range(16):
        top = 13 + (0 if x % 6 in (2, 3) else 1)
        for y in range(top, 16):
            c.px(x, y, DUST[3] if y == top else (DUST[2] if y < 15 else DUST[1]))
    c.px(9, 12, DUST[3])
    c.px(3, 12, DUST[3])
    return c


def weathered_hull_top():
    """Top of a weathered panel: dull enamel with regolith dust settled in the seams and a few lodged grains."""
    c = Canvas(fill=W[2])
    c.hline(0, 15, 0, W[3])
    c.vline(0, 0, 14, W[3])
    c.hline(0, 15, 15, W[1])
    c.vline(15, 0, 15, W[1])
    for x in range(16):
        c.px(x, 14, DUST[2])
        c.px(x, 13, DUST[3] if x % 4 else DUST[2])
        c.px(x, 8, DUST[3] if x % 5 else W[1])
    for y in range(16):
        c.px(14, y, DUST[2] if y > 12 else (DUST[3] if y % 3 else W[1]))
    for x, y in ((4, 3), (9, 5), (6, 11), (11, 10), (2, 6)):
        c.px(x, y, DUST[3])
        c.px(x + 1, y, DUST[1])
    c.px(3, 2, W[3]); c.px(4, 2, W[1])
    return c


def deck_plating():
    """Station deck: graphite grating (square holes with lit lips), a white trim border and yellow-black hazard
    triangles in the four corners."""
    c = Canvas(fill=G[2])
    for y in range(2, 14):
        for x in range(2, 14):
            lx, ly = (x - 2) % 3, (y - 2) % 3
            if lx < 2 and ly < 2:
                col = G[0] if (lx, ly) != (0, 0) else G[1]
            else:
                col = G[3] if ly == 2 else G[2]
            c.px(x, y, col)
    for k in range(16):
        c.px(k, 0, W[4]); c.px(0, k, W[4])
        c.px(k, 15, W[1]); c.px(15, k, W[1])
        if 0 < k < 15:
            c.px(k, 1, W[2]); c.px(1, k, W[2])
            c.px(k, 14, W[3]); c.px(14, k, W[3])
    for cx, cy, sx, sy in ((1, 1, 1, 1), (14, 1, -1, 1), (1, 14, 1, -1), (14, 14, -1, -1)):
        for a in range(5):
            for b in range(5 - a):
                x, y = cx + sx * a, cy + sy * b
                c.px(x, y, SAFETY_Y[3] if (a + b) % 4 < 2 else hexc('15171b'))
    return c


def deck_plating_side():
    """Deck edge: white trim lip over a graphite stringer with a yellow-black hazard band."""
    c = Canvas(fill=G[2])
    for x in range(16):
        c.px(x, 0, W[4])
        c.px(x, 1, W[3])
        c.px(x, 2, W[1])
        for y in (5, 6):
            c.px(x, y, SAFETY_Y[3] if (x + y) % 4 < 2 else hexc('15171b'))
        c.px(x, 4, G[3])
        c.px(x, 7, G[1])
        c.px(x, 15, G[1])
    for x in range(0, 16, 4):
        for y in range(8, 15):
            c.px(x, y, G[3] if y == 8 else G[1])
    return c


# ============================================================================================ the Wayfarer interior

def vessel_hull():
    """Wayfarer interior wall: two warm white padded panels (pillow-shaded, rounded corners, one tuft button each)
    framed by navy trim rails top and bottom."""
    c = Canvas(fill=VW[3])
    for x in range(16):
        c.px(x, 0, N[3]); c.px(x, 1, N[2]); c.px(x, 2, N[1])
        c.px(x, 13, N[3]); c.px(x, 14, N[2]); c.px(x, 15, N[1])
    for ox in (0, 8):
        for y in range(3, 13):
            for x in range(ox, ox + 8):
                lx, ly = x - ox, y - 3
                if lx == 7 or ly == 9:
                    col = VW[1]                            # seam
                elif (lx, ly) in ((0, 0), (6, 0), (0, 8), (6, 8)):
                    col = VW[2]                            # rounded corner
                elif lx == 0 or ly == 0:
                    col = VW[4]                            # lit pillow edge
                elif lx == 6 or ly == 8:
                    col = VW[2]                            # shaded pillow edge
                else:
                    col = VW[3]
                c.px(x, y, col)
        c.px(ox + 3, 7, VW[1])                             # tuft button
        c.px(ox + 2, 6, VW[4])
        c.px(ox + 3, 8, VW[2])
    return c


def vessel_floor():
    """Wayfarer deck: dark blue-grey plates with long light grooves and a lit seam every 8 pixels."""
    D = VDECK
    c = Canvas(fill=D[2])
    for y in range(16):
        for x in range(16):
            col = D[2]
            if y % 4 == 1:
                col = D[4]                       # groove's lit lip
            elif y % 4 == 2:
                col = D[0]                       # groove
            if x in (0, 8):
                col = D[3] if y % 4 not in (1, 2) else col
            if x in (7, 15):
                col = D[1] if y % 4 not in (1, 2) else col
            c.px(x, y, col)
    return c


def vessel_window():
    """Wayfarer viewport: a thick warm-white frame (lit top/left, shaded bottom/right) around faintly tinted glass
    with two reflection streaks."""
    pane = (150, 200, 225, 70)
    c = Canvas(fill=pane)
    for k in range(16):
        for t in (0, 1):
            c.px(k, t, VW[4] if t == 0 else VW[3])
            c.px(t, k, VW[4] if t == 0 else VW[3])
            c.px(k, 15 - t, VW[1] if t == 0 else VW[2])
            c.px(15 - t, k, VW[1] if t == 0 else VW[2])
    c.px(15, 0, VW[3]); c.px(0, 15, VW[3])
    for i in range(6):
        c.px(4 + i, 9 - i, (240, 250, 255, 140))
    for i in range(3):
        c.px(6 + i, 11 - i, (240, 250, 255, 110))
    for x in range(2, 14):
        c.px(x, 2, (90, 120, 140, 110))
    return c


def vessel_light():
    """Wayfarer ceiling light: a warm white bezel holding two long glowing tubes behind a ribbed diffuser."""
    c = Canvas(fill=VW[3])
    for k in range(16):
        c.px(k, 0, VW[4]); c.px(0, k, VW[4])
        c.px(k, 15, VW[1]); c.px(15, k, VW[1])
    c.rect(2, 2, 13, 13, SH_WARM[1])
    for y in range(3, 13):
        for x in range(3, 13):
            band = (y - 3) % 5
            col = (SH_WARM[2], SH_WARM[4], SH_WARM[4], SH_WARM[3], SH_WARM[2])[band]
            if x % 3 == 0 and band in (0, 4):
                col = SH_WARM[1]
            c.px(x, y, col)
    c.hline(2, 13, 2, VW[1])
    c.vline(2, 2, 13, VW[1])
    return c


def engineering_console_front():
    """Engineering console: three vertical level gauges (fuel orange, power green, oxygen blue) with tick marks, a
    cyan trace screen, an orange valve key and navy trim bands."""
    c = rows16([
        '+++++++++++++++@',
        '+NNNNNNNNNNNNNN#',
        '+@@@@@@@@@@@@@@#',
        '+@101K101K101K@#',
        '+@101@1G1@101@@#',
        '+@1O1K1G1K101K@#',
        '+@1O1@1G1@1Q1@@#',
        '+@1O1K1G1K1Q1K@#',
        '+@1o1@1g1@1q1@@#',
        '+@111@111@111@@#',
        '+@@@@@@@@@@@@@@#',
        '+@11111111111@@#',
        '+@1zbzzzzeczz1@#',
        '+@111111111111O#',
        '+NNNNNNNNNNNNNN#',
        '@###############',
    ], {'K': VW[1]})
    c.px(3, 5, O[3]); c.px(7, 4, SH_GREEN[3]); c.px(11, 6, SH_O2[3])     # lit meniscus of each fill
    return c


def engineering_console_side():
    """Side: warm enamel with two conduit pipes (navy and orange) running into the cabinet."""
    return rows16([
        '+++++++++++++++@',
        '+@@@@@@@@@@@@@@#',
        '+@@@@@@@@@@@@@@#',
        'vVVVVVVVVVVVVVVv',
        'NNNNNNNNNNNNNNNN',
        'nnnnnnnnnnnnnnnn',
        '+@@@@@@@@@@@@@@#',
        '+@@@@@@@@@@@@@@#',
        'pPPPPPPPPPPPPPPp',
        'OOOOOOOOOOOOOOOO',
        'oooooooooooooooo',
        '+@@@@@@@@@@@@@@#',
        '+@#@@@@@@@@@@#@#',
        '+@@@@@@@@@@@@@@#',
        '+NNNNNNNNNNNNNN#',
        '@###############',
    ])


def engineering_console_top():
    """Top: warm enamel lid with a louvred exhaust grille."""
    return rows16([
        '+++++++++++++++@',
        '+@@@@@@@@@@@@@@#',
        '+@$$$$$$$$$$$@@#',
        '+@$1111111111+@#',
        '+@$3333333333+@#',
        '+@$1111111111+@#',
        '+@$3333333333+@#',
        '+@$1111111111+@#',
        '+@$3333333333+@#',
        '+@$1111111111+@#',
        '+@$++++++++++@@#',
        '+@@@@@@@@@@@@@@#',
        '+@@@@@@@@@@@@@@#',
        '+@#@@@@@@@@@@#@#',
        '+@@@@@@@@@@@@@@#',
        '@###############',
    ])


def vessel_hatch():
    """Exit hatch: a round pressure door with a hand-wheel, set in a yellow-black hazard frame on the warm wall."""
    c = Canvas(fill=VW[3])
    for k in range(16):
        for t in (0, 1):
            for x, y in ((k, t), (t, k), (k, 15 - t), (15 - t, k)):
                c.px(x, y, SAFETY_Y[3] if (x + y) % 4 < 2 else hexc('15171b'))
    cx = cy = 7.5
    circle(c, cx, cy, 5.2, 6.0, lambda x, y, d, s: VW[1] if s > 1 else VW[4])
    circle(c, cx, cy, -1, 5.2, lambda x, y, d, s: VW[4] if s > 3 else (VW[2] if s < -3 else VW[3]))
    circle(c, cx, cy, 2.6, 3.6, lambda x, y, d, s: G[4] if s > 1.5 else (G[1] if s < -1.5 else G[3]))
    for x, y in ((7, 4), (8, 4), (4, 7), (4, 8), (11, 7), (11, 8), (7, 11), (8, 11)):
        c.px(x, y, G[3])
    for x, y in ((7, 6), (8, 7), (6, 8), (7, 9), (9, 8)):
        c.px(x, y, G[2])
    c.rect(7, 7, 8, 8, O[2])
    c.px(7, 7, O[3])
    return c


def helm_screen():
    """Helm navigation screen (slanted top of the helm console): a navy bezel, the star chart with a planet, an
    orbit ellipse, a dotted orange transfer route to a waypoint and a heading tape."""
    c = Canvas(fill=hexc('061620'))
    for k in range(16):
        c.px(k, 0, N[3]); c.px(0, k, N[3])
        c.px(k, 15, N[1]); c.px(15, k, N[1])
        c.px(k, 1, N[2]); c.px(1, k, N[2]); c.px(k, 14, N[2]); c.px(14, k, N[2])
    for y in range(2, 14):
        for x in range(2, 14):
            if (x % 4 == 0 and y % 2 == 0) or (y % 4 == 0 and x % 2 == 0):
                c.px(x, y, CY[1])                    # chart grid
    for t in range(48):                               # orbit ellipse
        a = t / 48 * 2 * math.pi
        c.px(round(6 + 3.6 * math.cos(a)), round(8 + 2.2 * math.sin(a)), CY[3])
    grid(c, ['.uT', 'uUT', 'TTt'], X, 5, 7)
    for x, y in ((9, 7), (10, 6), (11, 5)):
        c.px(x, y, O[3])
    grid(c, ['P.', 'PP'], X, 11, 3)
    for x in range(3, 13):                             # heading tape
        c.px(x, 12, CY[4] if x == 8 else (CY[2] if x % 2 else CY[1]))
    c.px(3, 3, CY[4]); c.px(4, 3, CY[3]); c.px(5, 3, CY[3])
    return c


def helm_body():
    """Helm console body sheet: navy cabinet with a warm-white trim line, a vent and a lit edge."""
    return rows16([
        '++++++++++++++++',
        '@@@@@@@@@@@@@@@@',
        'vVVVVVVVVVVVVVVv',
        'NNNNNNNNNNNNNNNN',
        'NNNNNNNNNNNNNNNN',
        'NN__N__N__N__NNN',
        'NNNNNNNNNNNNNNNN',
        'NN__N__N__N__NNN',
        'NNNNNNNNNNNNNNNN',
        'NNNNNNNNNNNNNNNN',
        'NNNNNNNNNNNNNNNN',
        'NNNNNNNNNNNNNNNN',
        'nnnnnnnnnnnnnnnn',
        '@@@@@@@@@@@@@@@@',
        '1111111111111111',
        '0000000000000000',
    ])


# ============================================================================================ abandoned outpost

def data_terminal_body():
    """Abandoned terminal casing: dull enamel with seams, a vent, a scorch mark and dust in the lower rows."""
    c = rows16([
        'LLLLLLLLLLLLLLLM',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMM1111111MMMMMD',
        'LMM3333333MMMMMD',
        'LMM1111111MMMMMD',
        'LMMMMMMMMMMMMMMD',
        'DDDDDDDDDDDDDDDD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'LMMMMMMMMMMMMMMD',
        'DDDDDDDDDDDDDDDD',
    ])
    grid(c, ['.12', '123', '23.'], {'1': SCORCH[3], '2': SCORCH[2], '3': SCORCH[1]}, 11, 3)
    for x in range(16):
        top = 12 + (1 if x % 5 in (1, 2) else 0)
        for y in range(top, 15):
            c.px(x, y, DUST[3] if y == top else DUST[2])
    return c


def data_terminal_screen():
    """Unlooted terminal screen: a dim amber log display (header bar, text lines, blinking cursor)."""
    return rows16([
        '0000000000000000',
        '0llllllllll.ll.0',
        '0..............0',
        '0mmmm.mmmmmm...0',
        '0mmmmmmm.mmm...0',
        '0mmm.mmmmm.....0',
        '0..............0',
        '0mmmmmm.mmmm...0',
        '0mmmm.mm.......0',
        '0dl............0',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
    ], {'.': AMBER[0]})


def data_terminal_screen_off():
    """Looted terminal: the screen is dead, dark glass with a crack and a faint reflection."""
    return rows16([
        '0000000000000000',
        '0__N____________',
        '0_N____v______v0',
        '0______v_____v_0',
        '0_______v___v__0',
        '0________vvv___0',
        '0_______v__v___0',
        '0______v____v__0',
        '0_____v______v_0',
        '0______________0',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
        '0000000000000000',
    ])


def advanced_solar_panel_top():
    """High-efficiency module: a fine grid of 2x2 cells (dark blue and violet in a checker) with dark gaps, thin gold
    busbars on every vertical gap, a graphite frame with gold corner caps and one diagonal sheen line."""
    c = Canvas(fill=G[1])
    blue, blue_l = hexc('17306a'), hexc('2a50a2')
    vio, vio_l = hexc('2c2468'), hexc('4838a6')
    for y in range(1, 15):
        for x in range(1, 15):
            gx, gy = (x - 1) % 3 == 2, (y - 1) % 3 == 2
            if gx:
                col = GOLD[3] if gy else GOLD[2]
            elif gy:
                col = hexc('0b1024')
            else:
                cell = ((x - 1) // 3 + (y - 1) // 3) % 2
                base, lit = (blue, blue_l) if cell == 0 else (vio, vio_l)
                col = lit if ((x - 1) % 3, (y - 1) % 3) == (0, 0) else base
                if x + y in (12, 13):
                    col = blend(col, hexc('9fc4ff'), 0.45)        # sheen
            c.px(x, y, col)
    for k in range(16):
        c.px(k, 0, G[3]); c.px(0, k, G[3])
        c.px(k, 15, G[0]); c.px(15, k, G[0])
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15)):
        c.px(x, y, GOLD[3])
    return c


def advanced_solar_panel_side():
    """Edge of the 6px slab (rows 10..15): graphite frame with a gold trim line and a violet status LED."""
    rows = ['2223222222223222'] * 10 + [
        'ZZZZZZZZZZZZZZZZ',
        '!!!!!!!!!!!!!!!!',
        '4444444444444443',
        '333333333333CB32',
        '2222222222222221',
        '1111111111111111']
    return rows16(rows)


# ============================================================================================ telescope

def telescope_sheet():
    """Telescope sheet. Tube (0..11 x 0..3: white enamel shaded top to bottom with a teal ring between orange
    pinstripes in the middle, symmetric so it reads the same on every face), objective lens (5x5 at 0,5: navy glass
    in a white dew-shield rim), eyepiece end (5x5 at 5,5), graphite mount (10..15 x 5..10), titanium legs (0..1 x
    10..15) and a white base strip (2..15 x 11..15)."""
    c = rows16([
        'HHHHPUUPHHHHHHHH',
        'LLLLOuuOLLLLLLLL',
        'LLLLOTTOLLLLLLLL',
        'MMMMottoMMMMMMMM',
        'DDDDDDDDDDDDDDDD',
        'HHHHH13331444442',
        'Hn_nM34443433332',
        'H_VnM34e43433332',
        'Hnn_M34443322221',
        'MMMMD13331322221',
        'jJ44444444322221',
        'jsHHHHHHHHHHHHHL',
        'jsHLLLLLLLLLLLLD',
        'jsHLLTLLLLLLLLLD',
        'jsHLLLLLLLLLLLLD',
        'sjMDDDDDDDDDDDDD',
    ], {'e': CY[3]})
    return c


# ============================================================================================ items

def station_kit():
    """Deployable station core: a white module with a teal band and orange strap under a mast carrying two navy solar
    wings, a graphite docking collar on the left."""
    return rows16([
        '................',
        '................',
        '.VvNvN....VvNvN.',
        '.vNvNv3443vNvNv.',
        '.VvNvN.32.VvNvN.',
        '.......32.......',
        '....HHHHHHHHL...',
        '..43HLLLLLLLMD..',
        '..32HLLLLLLLMD..',
        '..32uTTTTTTTtD..',
        '..32HLLLOLLLMD..',
        '..21MMMMOMMMDD..',
        '....DDDDDDDDD...',
        '................',
        '................',
        '................',
    ], outline=True)


def photonic_crystal():
    """Photonic crystal: one long, tilted violet prism with sharp facets and a cyan light-guide core."""
    return rows16([
        '................',
        '..........E.....',
        '.........ECB....',
        '........ECeBA...',
        '........CceBA...',
        '.......ECceB<...',
        '.......CCcBA....',
        '......ECcBBA....',
        '......CCbBA<....',
        '.....ECcbBA.....',
        '.....CCbBA<.....',
        '....ECbBBA......',
        '....CBBBA<......',
        '.....BAA<.......',
        '......<<........',
        '................',
    ], outline=True)


def salvaged_components():
    """A handful of salvage: a graphite gear, a bent white bracket with a bolt hole, a green chip with gold pins and a
    snapped orange wire with bare copper ends."""
    c = Canvas()
    gx, gy = 10.5, 4.5
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - gx - 0.5, y + 0.5 - gy - 0.5
            d = math.hypot(dx, dy)
            ang = (math.degrees(math.atan2(dy, dx)) + 360) % 360
            tooth = (int((ang + 22.5) // 45) % 2 == 0)
            s = -dx - dy
            if 1.2 < d <= 2.9 or (2.9 < d <= 3.9 and tooth):
                c.px(x, y, G[4] if s > 1.5 else (G[1] if s < -1.5 else G[3]))
    grid(c, ['HHHL',
             'HLLM',
             'HL1M',
             'HLM.',
             'HLM.',
             'MMD.'], X, 1, 2)
    grid(c, ['.Z.Z.',
             'gGGGg',
             'gGhGg',
             'ggggg',
             '.Z.Z.'], dict(X, g=SH_GREEN[1], G=SH_GREEN[2], h=SH_GREEN[4]), 2, 9)
    for x, y in ((8, 12), (9, 11), (10, 11), (11, 11), (12, 12), (13, 13)):
        c.px(x, y, O[3])
        c.px(x, y + 1, O[1])
    c.px(7, 12, GOLD[3]); c.px(14, 14, GOLD[3]); c.px(14, 13, GOLD[4])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def probe_data_core():
    """Probe data core: a graphite cartridge with three glowing cyan data rings, white end caps and contact pins."""
    return rows16([
        '................',
        '......HHHL......',
        '.....HLLLMD.....',
        '.....MMMMDD.....',
        '.....433221.....',
        '.....ecccba.....',
        '.....433221.....',
        '.....433221.....',
        '.....ecccba.....',
        '.....433221.....',
        '.....433221.....',
        '.....ecccba.....',
        '.....HLLLMD.....',
        '.....MMMMDD.....',
        '......3.3.......',
        '................',
    ], outline=True)


def rover_drive_unit():
    """Rover drive unit: a wheel hub motor - a block-treaded tyre around a white hub with an orange cap, mounted on a
    white motor housing with a teal band."""
    c = Canvas()
    cx, cy = 6.5, 8.5
    c.rect(9, 5, 14, 12, W[3])
    c.hline(9, 14, 5, W[4])
    c.vline(14, 5, 12, W[1])
    c.hline(9, 14, 12, W[1])
    c.hline(10, 14, 8, T[2])
    c.hline(10, 14, 9, T[1])
    c.px(13, 6, G[3])

    def tyre(x, y, d, s):
        ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        block = int(ang // 30) % 2 == 0
        if d > 5.2:
            return (G[4] if s > 2 else G[3]) if block else G[0]
        return G[2] if s > 0 else G[1]
    circle(c, cx, cy, 3.4, 6.3, tyre)
    circle(c, cx, cy, -1, 3.4, lambda x, y, d, s: W[4] if s > 1.5 else (W[2] if s < -1.5 else W[3]))
    circle(c, cx, cy, -1, 1.4, lambda x, y, d, s: O[3] if s > 0 else O[2])
    for a in range(45, 360, 90):
        c.px(round(cx + 2.4 * math.cos(math.radians(a))), round(cy + 2.4 * math.sin(math.radians(a))), W[1])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def outpost_research_log():
    """Outpost research log: a rugged slate with orange corner bumpers, a cracked amber screen still showing lines of
    log text, and three graphite keys."""
    return rows16([
        '................',
        '..pO2222222Oo...',
        '..O222222222o...',
        '..2ffffffff22...',
        '..2fllllldf32...',
        '..2ffffffff22...',
        '..2fmmmmfmf32...',
        '..2ffffffdf22...',
        '..2fmmmfdff32...',
        '..2ffffdmmf22...',
        '..2fmmdffff32...',
        '..2ffffffff22...',
        '..O222222222o...',
        '..oo1111111oo...',
        '................',
        '................',
    ], {'f': AMBER[1]}, outline=True)


def upgrade_fuel_pod():
    """Fuel pod upgrade: a streamlined white drop tank (pointed nose, rounded tail with a graphite cap), an orange
    fuel band and a graphite pylon with two mounting lugs."""
    return rows16([
        '................',
        '................',
        '................',
        '.....3.4332.3...',
        '.....2.3221.2...',
        '.....HHHHHHHHL..',
        '...HHLLLLOpLLLM.',
        '.HHLLLLLLOOLLLMD',
        'HLLLLLLLLOOLLMD3',
        '.MMMMMMMMooMMDD2',
        '...DDDDDDooDDD..',
        '.....DDDDDDDD...',
        '................',
        '................',
        '................',
        '................',
    ], outline=True)


def upgrade_efficient_engine():
    """Efficient engine upgrade: a compact white ion thruster - teal cooling rings on the housing and a round
    accelerator grid glowing cyan at the exhaust end."""
    c = Canvas()
    cx, cy = 9.5, 9.5
    for y in range(16):
        for x in range(16):
            # housing: a thick band from the upper left to the grid
            t = ((x - 4) + (y - 4)) / 2
            dperp = abs((x - 4) - (y - 4)) / 1.414
            if -1 <= t <= 5.5 and dperp <= 3.4:
                s = (y - 4) - (x - 4)
                col = W[4] if s < -2 else (W[3] if s < 1 else (W[2] if s < 3 else W[1]))
                if round(t) in (1, 3):
                    col = T[2] if s < 1 else T[1]
                c.px(x, y, col)
    circle(c, cx, cy, 3.4, 4.6, lambda x, y, d, s: W[4] if s > 1.5 else (W[1] if s < -1.5 else W[2]))
    circle(c, cx, cy, -1, 3.4, lambda x, y, d, s: CY[4] if (x + y) % 2 == 0 and d < 2.6 else (CY[3] if (x + y) % 2 == 0 else CY[1]))
    c.px(9, 9, hexc('ffffff'))
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_cargo_pod():
    """Cargo pod upgrade: a white cargo container in three-quarter view with orange corner guards, a teal stripe and a
    graphite latch."""
    return rows16([
        '................',
        '................',
        '.....OHHHHHHHO..',
        '....HLLLLLLLLMO.',
        '...HLLLLLLLLMDD.',
        '..OHHHHHHHHOMDD.',
        '..OLLLLLLLLODDD.',
        '..HLLLLLLLLMDDD.',
        '..uTTTTTTTTtDDD.',
        '..HLLL34LLLMDDD.',
        '..HLLL21LLLMDDo.',
        '..HLLLLLLLLMDo..',
        '..OMMMMMMMMoo...',
        '..ooDDDDDDDo....',
        '................',
        '................',
    ], outline=True)


def upgrade_heat_shield():
    """Heat shield upgrade: a shallow dish of dark heat tiles (offset bricks) with a white back rim and an orange,
    heat-tinted leading edge."""
    c = Canvas()
    cx, cy, rx, ry = 7.5, 8.0, 6.8, 5.6
    for y in range(16):
        for x in range(16):
            e = ((x + 0.5 - cx - 0.5) / rx) ** 2 + ((y + 0.5 - cy) / ry) ** 2
            if e <= 1.0:
                if e > 0.72:
                    col = W[3] if y < cy - 1 else (O[3] if y > cy + 2 else O[2] if y > cy else W[2])
                    if y < cy - 3 and x < cx:
                        col = W[4]
                else:
                    row = int((y - 2) // 2)
                    off = 2 if row % 2 else 0
                    brick = (x + off) % 4 == 0 or (y - 2) % 2 == 0
                    col = G[1] if brick else (G[3] if x + y < 14 else G[2])
                c.px(x, y, col)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_battery_pack():
    """Battery pack upgrade: three cylindrical cells bundled with a teal strap, terminals on top and a green charge
    lamp."""
    return rows16([
        '................',
        '................',
        '....3..3..3.....',
        '...HLM.HLM.HLM..',
        '...HLM.HLM.HLM..',
        '...HLMDHLMDHLMD.',
        '...HLMDHLMDHLMD.',
        '...uTTTTTTTTTtD.',
        '...TTTTThTTTTtD.',
        '...HLMDHLMDHLMD.',
        '...HLMDHLMDHLMD.',
        '...HLMDHLMDHLMD.',
        '...MMDDMMDDMMDD.',
        '....DD..DD..DD..',
        '................',
        '................',
    ], {'h': SH_GREEN[4]}, outline=True)


def repair_kit():
    """Repair kit: a white hard case with an orange carry handle, graphite latches and a teal open-end wrench
    emblem."""
    return rows16([
        '................',
        '................',
        '......pOOo......',
        '.....O....o.....',
        '..HHH3HHHH3HHL..',
        '..HLLLLLLLuLuMD.',
        '..HLLLLLLLTTTMD.',
        '..HLLLLLLTTLLMD.',
        '..1LLLLLTLLLLM1.',
        '..HLLLLTLLLLLMD.',
        '..HLLuTTLLLLLMD.',
        '..HLLTtLLLLLLMD.',
        '..HMMMMMMMMMMMD.',
        '..MDDDDDDDDDDDD.',
        '................',
        '................',
    ], outline=True)


def suit_oxygen_reserve():
    """Suit oxygen reserve: a low-profile curved reserve bottle with a blue O2 band, held by two graphite straps, a
    quick-connect valve and a coiled hose."""
    return rows16([
        '................',
        '................',
        '....HHHHHHHH....',
        '..HHL3LLLL3LMD..',
        '.HLLL3LLLL3LLMD.',
        '.HLLL3LLLL3LL43.',
        '.rRRR2rrrr2rqO2.',
        '.QrrQ2rrrr2qqo1.',
        '.HLLL3LLLL3LMD..',
        '..MMM2MMMM2DD...',
        '....DDDDDDDD....',
        '.............3..',
        '..........3332..',
        '.........3..23..',
        '..........222...',
        '................',
    ], outline=True)


def suit_thermal_lining():
    """Thermal lining: a folded square of gold multilayer insulation quilted in continuous diagonal seams, one corner
    turned back to show its silver inner face."""
    K = KAPTON
    c = Canvas()
    for y in range(2, 14):
        for x in range(2, 14):
            if x + y > 23:
                continue
            on_a, on_b = (x + y) % 6 == 0, (x - y) % 6 == 0
            col = K[3]
            if on_a or on_b:
                col = K[2]
            if on_a and on_b:
                col = K[1]
            if y == 2 or x == 2:
                col = K[4]
            c.px(x, y, col)
    for k in range(5):                                # turned-back corner (silver inner face)
        for j in range(k + 1):
            c.px(13 - j, 9 + k - (k - j), SH_TITAN[3] if j < k else SH_TITAN[4])
    for k in range(6):
        c.px(13 - k, 9 + k, SH_TITAN[1])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def suit_radiation_shielding():
    """Radiation shielding: a layered shoulder plate (navy over a graphite laminate edge) crossed by a yellow-black
    hazard band, with a lead-grey inner layer showing at the edge."""
    c = rows16([
        '................',
        '................',
        '.....vVVVVV.....',
        '...vVNNNNNNNv...',
        '..vNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..VNNNNNNNNNNn..',
        '..4333333333332.',
        '..JjjjjjjjjjjjS.',
        '...111111111111.',
        '................',
        '................',
    ])
    k, y_ = hexc('15171b'), SAFETY_Y[3]
    for y in range(6, 10):
        for x in range(3, 13):
            if c.get(x, y) in (N[2], N[3]):
                c.px(x, y, y_ if (x + y) % 4 < 2 else k)
    for x in range(3, 13):
        c.px(x, 5, N[4])
        c.px(x, 10, N[1])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def suit_maneuvering_unit():
    """Suit maneuvering unit: a white backpack thruster frame with two forward arms, graphite nozzle clusters at the
    corners and teal stripes."""
    return rows16([
        '................',
        '..34........34..',
        '..2HHHHHHHHHL2..',
        '...HLLLLLLLLM...',
        '...HLTTTTTTLM...',
        '...HLLLLLLLLM...',
        '...HL3cba3LLM...',
        '...HLLLLLLLLM...',
        '.HHHLLLLLLLLMHM.',
        '.LMDHLTTTTTLMLM.',
        '.LMDHLLLLLLLMLM.',
        '.LMD.MMMMMMM.LM.',
        '..34MDDDDDDD3MD.',
        '..2.........2...',
        '................',
        '................',
    ], outline=True)


def suit_helmet_lamp():
    """Helmet lamp: a white lamp module with a big warm lens, a graphite clip and a teal power LED, throwing short
    rays to the right."""
    c = rows16([
        '................',
        '................',
        '................',
        '....HHHHHH......',
        '...HLLLLLLM.....',
        '..HL1kWWk1MD....',
        '..HL1WWWW1MD....',
        '..HL1WWWi1MD....',
        '..HL1kiik1MD....',
        '..HLLLLLLLMD....',
        '..HLUtLLLLMD....',
        '...MMMMMMMD.....',
        '.....3432.......',
        '.....2..2.......',
        '................',
        '................',
    ], {'k': SH_WARM[1]}, outline=True)
    for x, y in ((13, 4), (14, 3), (13, 6), (14, 6), (13, 8), (14, 9)):
        c.px(x, y, SH_WARM[2])
    return c


# ============================================================================================ environment (512x512)

def _sphere_px(S, R, fn):
    """Calls fn(u, v, w, rr) for every pixel of an S x S canvas inside a disc of radius R (sphere normal u, v, w)."""
    c = Canvas(S, S)
    cx = cy = S / 2
    for y in range(S):
        for x in range(S):
            u, v = (x + 0.5 - cx) / R, (y + 0.5 - cy) / R
            rr = u * u + v * v
            col = fn(u, v, math.sqrt(max(0.0, 1 - rr)), rr) if rr <= 1 else fn(u, v, None, rr)
            if col is not None:
                c.px(x, y, col)
    return c


def _norm(v):
    n = math.sqrt(sum(a * a for a in v))
    return tuple(a / n for a in v)


SUN = _norm((-0.55, -0.42, 0.72))     # light from the upper left, slightly toward the viewer


def _latlon(u, v, w, tilt=18.0, lon0=-20.0):
    """Surface lat/lon (degrees) of the visible point (u right, v down, w toward the viewer) on a globe tilted so the
    north pole leans toward the viewer by ``tilt`` degrees."""
    t = math.radians(tilt)
    y = -v * math.cos(t) + w * math.sin(t)
    z = v * math.sin(t) + w * math.cos(t)
    lat = math.degrees(math.asin(max(-1.0, min(1.0, y))))
    lon = math.degrees(math.atan2(u, z)) + lon0
    return lat, (lon + 180) % 360 - 180


# Original continents, as (lon, lat) outlines drawn by hand. Interior desert and highland patches are smaller outlines.
CONTINENTS = [
    [(-78, 48), (-60, 58), (-38, 60), (-22, 52), (-14, 40), (-22, 30), (-18, 20), (-30, 12), (-28, 2), (-42, -6),
     (-48, 6), (-58, 14), (-66, 24), (-80, 30), (-86, 40)],
    [(8, -6), (22, -2), (34, -10), (44, -22), (40, -34), (28, -46), (16, -54), (8, -42), (2, -28), (-2, -16)],
    [(18, 44), (34, 52), (56, 50), (72, 40), (78, 26), (66, 14), (52, 18), (42, 26), (30, 28), (22, 34)],
    [(-52, -30), (-40, -26), (-34, -36), (-42, -46), (-54, -42)],
    [(56, -12), (64, -8), (68, -18), (60, -22)],
    [(-6, 28), (2, 32), (4, 24), (-2, 20)],
]
DESERTS = [
    [(-40, 30), (-28, 34), (-24, 24), (-34, 18), (-44, 22)],
    [(44, 36), (60, 38), (64, 28), (52, 26)],
    [(16, -20), (30, -18), (32, -30), (20, -32)],
]
HIGHLANDS = [
    [(-66, 44), (-54, 50), (-50, 44), (-62, 38)],
    [(28, -38), (36, -34), (32, -42)],
]


def _in_any(lon, lat, polys):
    return any(g1._in_poly(lon, lat, p) for p in polys)


def _globe_colour(lat, lon):
    """Surface kind at a point: ice, cloud, haze (thin cloud edge), desert, highland, land, shallow or ocean."""
    ice_edge = 72 + 3 * math.sin(math.radians(lon * 3))
    if lat > ice_edge or lat < -(74 + 2 * math.cos(math.radians(lon * 4))):
        return 'ice'
    # cloud: broad bands along the storm tracks (|lat| 35..58) and the tropics, broken into long streaks by a slow
    # wave in longitude; each streak has a solid core and a thin haze edge
    for centre, width in ((47, 13.0), (-45, 12.0), (8, 6.0), (-12, 5.0), (62, 7.0)):
        wave = 5 * math.sin(math.radians(lon * 2 + centre * 3)) + 2 * math.sin(math.radians(lon * 5))
        dl = abs(lat - centre - wave)
        gap = math.sin(math.radians(lon * 3.0 + centre * 7)) < -0.35
        if not gap and dl < width * 0.42:
            return 'cloud'
        if not gap and dl < width * 0.62:
            return 'haze'
    dlon, dlat = lon + 2, lat + 22
    r = math.hypot(dlon, dlat)
    if 1.8 < r < 13:                                    # cyclone: two spiral arms around a clear eye
        ang = math.degrees(math.atan2(dlat, dlon))
        k = (ang + 70 * math.log(r)) % 180
        if k < 52:
            return 'cloud'
        if k < 68:
            return 'haze'
    if _in_any(lon, lat, CONTINENTS):
        if _in_any(lon, lat, DESERTS):
            return 'desert'
        if _in_any(lon, lat, HIGHLANDS):
            return 'highland'
        return 'land'
    for poly in CONTINENTS:                             # continental shelf: shallow water along the coasts
        if any(g1._in_poly(lon + ox, lat + oy, poly) for ox, oy in ((3, 0), (-3, 0), (0, 3), (0, -3))):
            return 'shallow'
    return 'ocean'


EARTH_RAMPS = {
    'ocean': [hexc('06112a'), hexc('0c2352'), hexc('15397a'), hexc('1f53a3'), hexc('3a74c4')],
    'shallow': [hexc('081a30'), hexc('10365e'), hexc('1d5a8a'), hexc('2c7cb0'), hexc('4c9dcc')],
    'land': [hexc('0d1a12'), hexc('1d3a22'), hexc('2f5a2f'), hexc('4a7c3e'), hexc('6e9c55')],
    'highland': [hexc('15140f'), hexc('33331f'), hexc('4f4e33'), hexc('6d6a48'), hexc('8f8a66')],
    'desert': [hexc('231b10'), hexc('54402a'), hexc('8a6a40'), hexc('b38e58'), hexc('d4b27c')],
    'cloud': [hexc('2a3242'), hexc('8390a4'), hexc('c2cad6'), hexc('e4e9f0'), hexc('fbfdff')],
    'ice': [hexc('2a3a4c'), hexc('9fb0c2'), hexc('cdd9e4'), hexc('e8f0f6'), hexc('ffffff')],
}
ATMOS = [hexc('bfe6ff'), hexc('7cc4ff'), hexc('4f9be8'), hexc('2f6fc0')]


def earth_orbit_view(S=256):
    """Earth from low orbit (drawn at 256 and saved at 2x for a crisp pixel look): oceans with a pale continental
    shelf, original continents with desert and highland patches, banded clouds with haze edges and a cyclone, polar
    ice, a quantised day/night terminator with a regular grid of city lights, and a stepped atmosphere glow."""
    R = S * 0.43

    def fn(u, v, w, rr):
        d = math.sqrt(rr)
        if w is None:                                    # outside the disc: the atmosphere halo
            k = (d - 1) * R
            lit = -(u * SUN[0] + v * SUN[1]) / max(d, 1e-6)
            if lit < -0.55:
                return None
            fade = 1.0 if lit > 0.1 else (lit + 0.55) / 0.65
            for step, (col, a) in enumerate(((ATMOS[1], 210), (ATMOS[2], 130), (ATMOS[3], 70), (ATMOS[3], 30))):
                if k <= (2.0, 4.5, 7.5, 11.0)[step] * S / 256:
                    return col[:3] + (int(a * fade),)
            return None
        lam = u * SUN[0] + v * SUN[1] + w * SUN[2]
        lvl = 4 if lam > 0.78 else 3 if lam > 0.46 else 2 if lam > 0.16 else 1 if lam > -0.06 else 0
        lat, lon = _latlon(u, v, w)
        kind = _globe_colour(lat, lon)
        if kind == 'haze':
            under = 'ocean'
            if _in_any(lon, lat, CONTINENTS):
                under = 'land'
            col = blend(EARTH_RAMPS[under][lvl], EARTH_RAMPS['cloud'][lvl], 0.55)
        else:
            col = EARTH_RAMPS[kind][lvl]
        if lvl == 0 and kind in ('land', 'desert', 'highland'):
            gx, gy = int((lon + 180) * 1.2), int((lat + 90) * 1.2)
            if (gx * 7 + gy * 13) % 29 == 0 or (gx % 11 == 0 and gy % 5 == 0):
                col = hexc('f2c66a')                     # city lights on the night side (a regular pattern)
        if d > 0.955 and lam > -0.1:                     # the atmosphere brightens the limb on the day side
            col = blend(col, ATMOS[0] if d > 0.985 else ATMOS[1], 0.75 if d > 0.985 else 0.4)
        elif d > 0.955:
            col = blend(col, ATMOS[3], 0.3)
        return col

    return _sphere_px(S, R, fn)


MARIA = [  # (lon, lat, radius lon, radius lat): unions of soft ellipses
    (-26, 22, 18, 11), (-8, 30, 10, 7), (-38, 8, 10, 9), (18, 12, 12, 9), (28, 20, 7, 6), (-18, -14, 13, 9),
    (-30, -24, 7, 6), (38, -18, 8, 7), (6, -2, 6, 5),
]
CRATERS = [  # (lon, lat, radius in degrees, rays)
    (-14, -44, 7, True), (22, 42, 6, False), (46, 2, 6, False), (-52, -20, 5, False), (4, -12, 3, False),
    (-34, 50, 6, False), (54, 30, 4, False), (16, -34, 4, False), (-6, 46, 3.5, False), (-58, 34, 4, False),
    (32, -42, 5, False), (-42, 0, 3, False), (12, 26, 3, False), (-24, 36, 2.5, False), (40, -30, 3, False),
    (-2, -30, 2.5, False), (60, -8, 3.5, False), (-62, 6, 3, False),
]


MOON_RAMP = [hexc('1d1e22'), hexc('46484e'), hexc('70737a'), hexc('9a9da3'), hexc('c4c6ca'), hexc('e2e3e5')]
MARE_RAMP = [hexc('15161a'), hexc('33353c'), hexc('4c4f58'), hexc('656975'), hexc('80848f'), hexc('9a9ea8')]


def _in_maria(lon, lat):
    return any(((lon - a) / ra) ** 2 + ((lat - b) / rb) ** 2 <= 1 for a, b, ra, rb in MARIA)


def moon_orbit_view(S=256):
    """The Moon from low lunar orbit (256 logical, saved at 2x): highland grey with darker rounded maria, craters with
    a lit far rim, a shadowed near wall and a flat floor, one young ray crater with a central peak and short bright
    rays, quantised shading and a hard limb (no atmosphere)."""
    R = S * 0.46

    def fn(u, v, w, rr):
        if w is None:
            return None
        lam = u * SUN[0] + v * SUN[1] + w * SUN[2]
        lvl = 5 if lam > 0.82 else 4 if lam > 0.58 else 3 if lam > 0.3 else 2 if lam > 0.06 else 1 if lam > -0.1 else 0
        lat, lon = _latlon(u, v, w, tilt=8.0, lon0=0.0)
        ramp = MARE_RAMP if _in_maria(lon, lat) else MOON_RAMP
        shift = 0
        for clon, clat, cr, rays in CRATERS:
            dx = (lon - clon) * math.cos(math.radians(lat))
            dy = lat - clat
            d = math.hypot(dx, dy)
            if rays and cr * 1.15 < d < cr * 3.2:
                ang = (math.degrees(math.atan2(dy, dx)) + 360) % 360
                if (ang % 40) < 7 and d < cr * (2.2 + (int(ang // 40) % 3) * 0.5):
                    shift = 1
            if d < cr * 1.15:
                sdot = (dx * -0.6 + dy * 0.8) / max(d, 1e-6)      # >0: the part nearest the sun
                if d > cr:
                    shift = 1 if sdot < -0.2 else 0                # ejecta rim, lit away from the sun
                elif d > cr * 0.8:
                    shift = 1 if sdot < 0 else -1                  # inner wall
                elif d > cr * 0.55:
                    shift = -1 if sdot > 0.2 else 0                # crater floor shadow
                else:
                    shift = 0
                if rays and d < cr * 0.2:
                    shift = 1                                      # central peak
                break
        col = ramp[max(0, min(5, lvl + shift))]
        if math.sqrt(rr) > 0.988 and lam > 0:
            col = blend(col, MOON_RAMP[5], 0.35)
        return col

    return _sphere_px(S, R, fn)


# ============================================================================================ navigation icons (32x32)

NAV_OUT = hexc('0b0f16')


def nav_earth():
    c = earth_orbit_view(28)
    out = Canvas(32, 32)
    for y in range(28):
        for x in range(28):
            p = c.get(x, y)
            if p[3] == 255:
                out.px(x + 2, y + 2, p)
    out.outline(NAV_OUT, NAV_OUT)
    return out


def nav_moon():
    c = moon_orbit_view(28)
    out = Canvas(32, 32)
    for y in range(28):
        for x in range(28):
            p = c.get(x, y)
            if p[3] == 255:
                out.px(x + 2, y + 2, p)
    out.outline(NAV_OUT, NAV_OUT)
    return out


def nav_station():
    """Orbital station icon: a white core module with a teal band and docking collar, two navy solar wings."""
    rows = [
        '................................',
        '................................',
        '................................',
        '................................',
        '..............34................',
        '..............32................',
        '..vVVVVVV.....32.....vVVVVVV....',
        '..VNvNvNN.....32.....VNvNvNN....',
        '..VvNvNvN.....32.....VvNvNvN....',
        '..VNvNvNN.....32.....VNvNvNN....',
        '..VvNvNvN.....32.....VvNvNvN....',
        '..VNvNvNN...HHHHHH...VNvNvNN....',
        '..VvNvNvN..HLLLLLLM..VvNvNvN....',
        '..VNvNvNN.HLLLLLLLLM.VNvNvNN....',
        '..VvNvNvN43HLLLLLLLM43vNvNvN....',
        '..VNvNvNN3322222222233NvNvNN....',
        '..VvNvNvN21uTTTTTTTt21vNvNvN....',
        '..VNvNvNN..HLLLLLLLM..VNvNvNN...',
        '..VvNvNvN..HLLcbLLLM..VvNvNvN...',
        '..VNvNvNN..HLLLLLLLM..VNvNvNN...',
        '..VvNvNvN..HLLLLLLLM..VvNvNvN...',
        '..VNvNvNN..MLLLLLLDD..VNvNvNN...',
        '..nnnnnnn...MMMMMDD...nnnnnnn...',
        '.............4332...............',
        '.............3OO2...............',
        '.............2112...............',
        '................................',
        '................................',
        '................................',
        '................................',
        '................................',
        '................................',
    ]
    rows = [r[:32].ljust(32, '.') for r in rows]
    c = Canvas(32, 32)
    grid(c, rows, X)
    c.outline(NAV_OUT, NAV_OUT)
    return c


def nav_dock():
    """Docking icon: a white docking ring with four orange clamps around a teal approach chevron."""
    c = Canvas(32, 32)
    cx = cy = 15.5
    circle(c, cx, cy, 8.5, 12.0, lambda x, y, d, s: W[4] if s > 4 else (W[1] if s < -4 else W[3]))
    circle(c, cx, cy, 7.5, 8.5, lambda x, y, d, s: G[2])
    for ang in (45, 135, 225, 315):
        a = math.radians(ang)
        bx, by = cx + 10.2 * math.cos(a), cy + 10.2 * math.sin(a)
        for y in range(32):
            for x in range(32):
                if abs(x + 0.5 - 0.5 - bx) <= 1.6 and abs(y - by) <= 1.6:
                    c.px(x, y, O[3] if (x + y) < bx + by else O[2])
    for k in range(6):                                  # chevron pointing into the ring (down)
        for t in (0, 1):
            c.px(10 + k, 10 + k + t, T[3])
            c.px(21 - k, 10 + k + t, T[3])
            c.px(10 + k, 15 + k + t, T[2]) if k < 5 else None
            c.px(21 - k, 15 + k + t, T[2]) if k < 5 else None
    c.outline(NAV_OUT, NAV_OUT)
    return c


# ============================================================================================ models

MODELS = {}       # name -> model dict (written to models/block/<name>.json)
STATES = {}       # block id -> blockstate dict
BLOCK_ITEMS = {}  # block id -> block model used by the item


def tex(name):
    return f'starhaven:block/{name}'


def auto_uv(face, f, t):
    """Vanilla's default UVs for a face of an element from f to t (BlockElement.uvsByFace)."""
    return {
        'down': [f[0], 16 - t[2], t[0], 16 - f[2]],
        'up': [f[0], f[2], t[0], t[2]],
        'north': [16 - t[0], 16 - t[1], 16 - f[0], 16 - f[1]],
        'south': [f[0], 16 - t[1], t[0], 16 - f[1]],
        'west': [f[2], 16 - t[1], t[2], 16 - f[1]],
        'east': [16 - t[2], 16 - t[1], 16 - f[2], 16 - f[1]],
    }[face]


FACES6 = ('down', 'up', 'north', 'south', 'west', 'east')


def el(f, t, faces, rot=None, shade=True):
    """Element: faces maps face -> '#tex' or ('#tex', uv) or ('#tex', uv, rotation). Missing UVs use vanilla's
    auto UVs. Faces on the block boundary get a cullface."""
    out = {'from': list(f), 'to': list(t), 'faces': {}}
    for face, spec in faces.items():
        if isinstance(spec, str):
            spec = (spec, None)
        texture, uv = spec[0], spec[1]
        d = {'uv': list(uv) if uv is not None else auto_uv(face, f, t), 'texture': texture}
        if len(spec) > 2 and spec[2]:
            d['rotation'] = spec[2]
        if rot is None:
            bound = {'down': f[1] == 0, 'up': t[1] == 16, 'north': f[2] == 0, 'south': t[2] == 16,
                     'west': f[0] == 0, 'east': t[0] == 16}[face]
            if bound:
                d['cullface'] = face
        out['faces'][face] = d
    if rot is not None:
        out['rotation'] = {'origin': list(rot[0]), 'axis': rot[1], 'angle': rot[2]}
    if not shade:
        out['shade'] = False
    return out


def all_faces(texture, **over):
    d = {k: texture for k in FACES6}
    d.update(over)
    return d


def model(name, textures, elements=None, parent='minecraft:block/block', ao=True):
    m = {'parent': parent, 'textures': textures}
    if elements is not None:
        m['elements'] = elements
    if not ao:
        m['ambientocclusion'] = False
    MODELS[name] = m
    return name


def facing_states(fn):
    """Variants for facing (+ other props): fn(props) -> model name; y rotation per facing like Stage 1."""
    return fn


def states_facing(base, extra=None):
    v = {}
    extra = extra or [('', lambda b: b)]
    for prop, mfn in extra:
        for facing, y in (('north', 0), ('east', 90), ('south', 180), ('west', 270)):
            key = f'facing={facing}' + (f',{prop}' if prop else '')
            entry = {'model': f'starhaven:block/{mfn(base)}'}
            if y:
                entry['y'] = y
            v[key] = entry
    return {'variants': v}


def simple_state(name):
    return {'variants': {'': {'model': f'starhaven:block/{name}'}}}


def machine(block, has_lit=True):
    model(block, {'front': tex(f'{block}_front'), 'side': tex(f'{block}_side'), 'top': tex(f'{block}_top')},
          parent='minecraft:block/orientable')
    if has_lit:
        model(f'{block}_on', {'front': tex(f'{block}_front_on'), 'side': tex(f'{block}_side'),
                              'top': tex(f'{block}_top')}, parent='minecraft:block/orientable')
        # 'lit' sorts after 'facing', matching the Stage 1 keys (facing=north,lit=false)
        STATES[block] = states_facing(block, [('lit=false', lambda b: b), ('lit=true', lambda b: b + '_on')])
    else:
        STATES[block] = states_facing(block)
    BLOCK_ITEMS[block] = block


def build_models():
    # ---- machines (orientable, front/side/top, _on with a lit front)
    for b in ('docking_port', 'shipyard_console', 'research_station', 'orbital_crystallizer'):
        machine(b)
    machine('engineering_console', has_lit=False)
    del BLOCK_ITEMS['engineering_console']
    machine('locker', has_lit=False)
    model('vessel_hatch', {'front': tex('vessel_hatch'), 'side': tex('vessel_hull'), 'top': tex('vessel_hull')},
          parent='minecraft:block/orientable')
    STATES['vessel_hatch'] = states_facing('vessel_hatch')

    # ---- fuel storage tank: level 0..4 gauge on every side
    for n in range(5):
        model(f'fuel_storage_tank_{n}', {'side': tex(f'fuel_storage_tank_side_{n}'), 'top': tex('fuel_storage_tank_top'),
                                         'bottom': tex('fuel_storage_tank_bottom')},
              parent='minecraft:block/cube_bottom_top')
    STATES['fuel_storage_tank'] = {'variants': {f'level={n}': {'model': f'starhaven:block/fuel_storage_tank_{n}'}
                                                for n in range(5)}}
    BLOCK_ITEMS['fuel_storage_tank'] = 'fuel_storage_tank_4'

    # ---- simple cubes
    for b, item in (('anorthosite', True), ('salvage_debris', False), ('vessel_hull', False), ('vessel_floor', False),
                    ('vessel_light', False)):
        model(b, {'all': tex(b)}, parent='minecraft:block/cube_all')
        STATES[b] = simple_state(b)
        if item:
            BLOCK_ITEMS[b] = b
    model('vessel_window', {'all': tex('vessel_window')}, parent='minecraft:block/cube_all')
    MODELS['vessel_window']['render_type'] = 'translucent'
    STATES['vessel_window'] = simple_state('vessel_window')
    model('weathered_hull', {'side': tex('weathered_hull'), 'top': tex('weathered_hull_top'),
                             'bottom': tex('weathered_hull_top')}, parent='minecraft:block/cube_bottom_top')
    STATES['weathered_hull'] = simple_state('weathered_hull')
    BLOCK_ITEMS['weathered_hull'] = 'weathered_hull'
    model('deck_plating', {'side': tex('deck_plating_side'), 'top': tex('deck_plating'),
                           'bottom': tex('deck_plating_side')}, parent='minecraft:block/cube_bottom_top')
    STATES['deck_plating'] = simple_state('deck_plating')

    # ---- advanced solar panel: same slab as the Stage 1 panel
    side_uv = [0, 10, 16, 16]
    model('advanced_solar_panel', {'particle': tex('advanced_solar_panel_top'), 'top': tex('advanced_solar_panel_top'),
                                   'side': tex('advanced_solar_panel_side')},
          [el((0, 0, 0), (16, 6, 16), {'up': ('#top', [0, 0, 16, 16]), 'down': ('#side', [0, 0, 16, 16]),
                                       'north': ('#side', side_uv), 'south': ('#side', side_uv),
                                       'west': ('#side', side_uv), 'east': ('#side', side_uv)})])
    STATES['advanced_solar_panel'] = simple_state('advanced_solar_panel')
    BLOCK_ITEMS['advanced_solar_panel'] = 'advanced_solar_panel'

    # ---- hydroponic tray: tray body with a recessed substrate and a 2px raised rim
    rim = '#rim'
    side = '#side'
    els = [el((0, 0, 0), (16, 14, 16), {'up': ('#top', [0, 0, 16, 16]), 'down': (rim, [0, 6, 16, 16]),
                                        'north': (side, [0, 2, 16, 16]), 'south': (side, [0, 2, 16, 16]),
                                        'west': (side, [0, 2, 16, 16]), 'east': (side, [0, 2, 16, 16])})]
    for f, t, inner in (((0, 14, 0), (16, 15, 2), 'south'), ((0, 14, 14), (16, 15, 16), 'north'),
                        ((0, 14, 2), (2, 15, 14), 'east'), ((14, 14, 2), (16, 15, 14), 'west')):
        faces = {'up': (rim, [f[0], 0, t[0], 2] if t[0] - f[0] > 2 else [f[2], 0, t[2], 2],
                        0 if t[0] - f[0] > 2 else 90)}
        for face in ('north', 'south', 'west', 'east'):
            if face == inner:
                faces[face] = (rim, [0, 3, 16, 4])
            else:
                faces[face] = (side, [0, 1, 16, 2])
        els.append(el(f, t, faces))
    model('hydroponic_tray', {'particle': tex('hydroponic_tray_side'), 'top': tex('hydroponic_tray_top'),
                              'side': tex('hydroponic_tray_side'), 'rim': tex('hydroponic_tray_rim')}, els)
    # Stage 7J: the reservoir window shows the block state ``water`` (0 empty .. 3 full; the base model is full)
    for lv in range(3):
        model(f'hydroponic_tray_water_{lv}', {'particle': tex(f'hydroponic_tray_side_water_{lv}'),
                                              'side': tex(f'hydroponic_tray_side_water_{lv}')},
              parent='starhaven:block/hydroponic_tray')
    STATES['hydroponic_tray'] = {'variants': {f'water={lv}': {'model': 'starhaven:block/' + (
        'hydroponic_tray' if lv == 3 else f'hydroponic_tray_water_{lv}')} for lv in range(4)}}
    BLOCK_ITEMS['hydroponic_tray'] = 'hydroponic_tray'

    # ---- bunk (pillow at the south end)
    fr, mt = '#frame', '#mattress'
    els = []
    for x, z in ((0, 0), (14, 0), (0, 14), (14, 14)):
        els.append(el((x, 0, z), (x + 2, 2, z + 2), {k: (fr, [0, 12, 2, 14]) for k in FACES6 if k != 'up'}))
    rail = [0, 0, 16, 4]
    els.append(el((0, 2, 0), (16, 6, 16), {'north': (fr, rail), 'south': (fr, rail), 'west': (fr, rail),
                                           'east': (fr, rail), 'down': (fr, [0, 8, 16, 11]),
                                           'up': (fr, [0, 8, 16, 11])}))
    els.append(el((1, 6, 1), (15, 8, 15), {'up': (mt, [1, 1, 15, 15]), 'north': (mt, [1, 0, 15, 2]),
                                           'west': (mt, [1, 0, 15, 2]), 'east': (mt, [1, 0, 15, 2])}))
    els.append(el((0, 6, 15), (16, 9, 16), {'up': (fr, [0, 0, 16, 1]), 'north': (fr, [0, 0, 16, 3]),
                                            'south': (fr, [0, 12, 16, 15]), 'west': (fr, [0, 0, 1, 3]),
                                            'east': (fr, [0, 0, 1, 3])}))
    els.append(el((0, 6, 0), (16, 7, 1), {'up': (fr, [0, 0, 16, 1]), 'north': (fr, [0, 1, 16, 2]),
                                          'south': (fr, [0, 1, 16, 2]), 'west': (fr, [0, 1, 1, 2]),
                                          'east': (fr, [0, 1, 1, 2])}))
    els.append(el((3, 8, 11), (13, 9, 14.5), {'up': (fr, [0, 6, 16, 11]), 'north': (fr, [0, 10, 16, 11]),
                                              'south': (fr, [0, 10, 16, 11]), 'west': (fr, [0, 10, 4, 11]),
                                              'east': (fr, [0, 10, 4, 11])}))
    model('bunk', {'particle': tex('bunk_mattress'), 'frame': tex('bunk_frame'), 'mattress': tex('bunk_mattress')}, els)
    STATES['bunk'] = states_facing('bunk')
    BLOCK_ITEMS['bunk'] = 'bunk'

    # ---- chair (seat at 8 px, backrest on the south side)
    s = '#s'
    gr = [0, 12, 6, 13]
    cush = [0, 0, 12, 12]
    shell = [12, 0, 16, 16]
    els = [
        el((4, 0, 7), (12, 1, 9), {k: (s, gr) for k in ('up', 'north', 'south', 'west', 'east', 'down')}),
        el((7, 0, 4), (9, 1, 12), {k: (s, gr) for k in ('up', 'north', 'south', 'west', 'east', 'down')}),
        el((7, 1, 7), (9, 6, 9), {k: (s, [0, 12, 2, 16]) for k in ('north', 'south', 'west', 'east')}),
        el((2, 6, 2), (14, 7, 14), {'down': (s, [6, 12, 12, 16]), 'north': (s, [6, 12, 12, 13]),
                                    'west': (s, [6, 12, 12, 13]), 'east': (s, [6, 12, 12, 13]),
                                    'up': (s, [6, 12, 12, 13])}),
        el((3, 7, 2.5), (13, 8, 12), {'up': (s, cush), 'north': (s, [0, 0, 12, 1]), 'west': (s, [0, 0, 12, 1]),
                                      'east': (s, [0, 0, 12, 1])}),
        el((2, 7, 12), (14, 16, 14), {'north': (s, shell), 'south': (s, [12, 0, 16, 16]), 'up': (s, [12, 0, 16, 2]),
                                      'west': (s, [12, 0, 14, 9]), 'east': (s, [12, 0, 14, 9])}),
        el((3, 9, 11), (13, 15, 12), {'north': (s, [1, 1, 11, 11]), 'up': (s, [0, 0, 10, 1]),
                                      'west': (s, [0, 0, 1, 6]), 'east': (s, [0, 0, 1, 6]), 'down': (s, [0, 0, 10, 1])}),
    ]
    for x0 in (2, 13):
        els.append(el((x0, 10, 4), (x0 + 1, 11, 12), {k: (s, [12, 0, 16, 1]) for k in FACES6}))
        els.append(el((x0, 7, 5), (x0 + 1, 10, 6), {k: (s, [6, 12, 7, 15]) for k in ('north', 'south', 'west', 'east')}))
    model('chair', {'particle': tex('chair'), 's': tex('chair')}, els)
    STATES['chair'] = states_facing('chair')
    BLOCK_ITEMS['chair'] = 'chair'

    # ---- table
    els = [
        el((0, 13, 0), (16, 16, 16), {'up': ('#top', [0, 0, 16, 16]), 'down': ('#s', [0, 12, 16, 16]),
                                      'north': ('#s', [0, 0, 16, 3]), 'south': ('#s', [0, 0, 16, 3]),
                                      'west': ('#s', [0, 0, 16, 3]), 'east': ('#s', [0, 0, 16, 3])}),
        el((6, 1, 6), (10, 13, 10), {k: ('#s', [0, 3, 4, 12]) for k in ('north', 'south', 'west', 'east')}),
        el((3, 0, 3), (13, 1, 13), {'up': ('#s', [3, 12, 13, 15]), 'down': ('#s', [3, 12, 13, 15]),
                                    'north': ('#s', [3, 13, 13, 14]), 'south': ('#s', [3, 13, 13, 14]),
                                    'west': ('#s', [3, 13, 13, 14]), 'east': ('#s', [3, 13, 13, 14])}),
    ]
    model('table', {'particle': tex('table_top'), 'top': tex('table_top'), 's': tex('table')}, els)
    STATES['table'] = simple_state('table')
    BLOCK_ITEMS['table'] = 'table'

    # ---- wall lamp (on the south wall, shining north)
    w = '#s'
    els = [
        el((4, 4, 15), (12, 12, 16), {'north': (w, [8, 8, 16, 16]), 'west': (w, [8, 8, 9, 16]),
                                      'east': (w, [15, 8, 16, 16]), 'up': (w, [8, 8, 16, 9]),
                                      'down': (w, [8, 15, 16, 16])}),
        el((5, 5, 13), (11, 11, 15), {'north': (w, [9, 0, 15, 6]), 'west': (w, [0, 4, 2, 7]),
                                      'east': (w, [0, 4, 2, 7]), 'up': (w, [9, 0, 15, 2]),
                                      'down': (w, [9, 5, 15, 7])}),
        el((6, 6, 12), (10, 10, 13), {'north': (w, [0, 0, 4, 4]), 'west': (w, [4, 0, 5, 4]),
                                      'east': (w, [4, 0, 5, 4]), 'up': (w, [4, 0, 8, 1]),
                                      'down': (w, [4, 3, 8, 4])}, shade=False),
        el((5, 11, 12), (11, 11.5, 15), {'up': (w, [8, 0, 14, 3]), 'down': (w, [8, 5, 14, 8]),
                                         'north': (w, [8, 0, 14, 1]), 'west': (w, [8, 0, 11, 1]),
                                         'east': (w, [8, 0, 11, 1])}),
    ]
    model('wall_lamp', {'particle': tex('wall_lamp'), 's': tex('wall_lamp')}, els, ao=False)
    STATES['wall_lamp'] = states_facing('wall_lamp')
    BLOCK_ITEMS['wall_lamp'] = 'wall_lamp'

    # ---- status display (wall panel: recessed screen inside a raised bezel)
    d = '#s'
    edge = [0, 0, 16, 1]
    els = [
        el((1, 2, 15), (15, 14, 16), {'north': (d, None), 'west': (d, [14, 2, 15, 14]), 'east': (d, [14, 2, 15, 14]),
                                      'up': (d, edge), 'down': (d, [0, 15, 16, 16])}, shade=True),
        el((1, 13, 14), (15, 14, 15), {'north': (d, [1, 0, 15, 1]), 'up': (d, edge), 'down': (d, [0, 14, 14, 15]),
                                       'west': (d, [0, 0, 1, 1]), 'east': (d, [0, 0, 1, 1])}),
        el((1, 2, 14), (15, 3, 15), {'north': (d, [1, 14, 15, 15]), 'up': (d, [0, 14, 14, 15]),
                                     'down': (d, [0, 15, 14, 16]), 'west': (d, [0, 14, 1, 15]),
                                     'east': (d, [0, 14, 1, 15])}),
        el((1, 3, 14), (2, 13, 15), {'north': (d, [14, 3, 15, 13]), 'west': (d, [0, 3, 1, 13]),
                                     'east': (d, [1, 3, 2, 13])}),
        el((14, 3, 14), (15, 13, 15), {'north': (d, [1, 3, 2, 13]), 'west': (d, [1, 3, 2, 13]),
                                       'east': (d, [14, 3, 15, 13])}),
    ]
    model('status_display', {'particle': tex('status_display'), 's': tex('status_display')}, els)
    STATES['status_display'] = states_facing('status_display')
    BLOCK_ITEMS['status_display'] = 'status_display'

    # ---- telescope: tripod (three legs splayed 22.5 degrees), hub and fork, a tube pitched 22.5 degrees up toward
    #      the north with a dew shield over the objective, a finder scope on top and an eyepiece at the back
    t = '#s'
    leg = [0, 10, 1, 16]
    rot_tube = ((8, 10, 8), 'x', 22.5)
    legs = [((8, 7, 8), 'z', 22.5), ((8, 7, 8), 'z', -22.5), ((8, 7, 8), 'x', -22.5)]
    els = [el((7.5, -0.3, 7.5), (8.5, 7, 8.5), {k: (t, leg) for k in ('north', 'south', 'west', 'east')}, rot=r)
           for r in legs]
    els += [
        el((6.5, 6, 6.5), (9.5, 8, 9.5), {k: (t, [10, 5, 13, 7]) for k in FACES6}),
        el((7, 8, 7.5), (9, 9, 8.5), {k: (t, [10, 5, 12, 6]) for k in FACES6}),
        el((6, 8, 2.5), (10, 12, 14.5), {'up': (t, [0, 0, 12, 4], 90), 'down': (t, [0, 0, 12, 4], 90),
                                         'west': (t, [0, 0, 12, 4]), 'east': (t, [0, 0, 12, 4]),
                                       'south': (t, [5, 5, 9, 9])}, rot=rot_tube),
        el((5.5, 7.5, 1.5), (10.5, 12.5, 4), {'north': (t, [0, 5, 5, 10]), 'up': (t, [0, 9, 5, 10]),
                                              'down': (t, [0, 9, 5, 10]), 'west': (t, [0, 9, 3, 10]),
                                              'east': (t, [0, 9, 3, 10]), 'south': (t, [0, 9, 5, 10])}, rot=rot_tube),
        el((8.5, 12, 6), (9.5, 13, 10), {k: (t, [10, 6, 14, 7]) for k in FACES6}, rot=rot_tube),
        el((7.5, 9.5, 14.5), (8.5, 10.5, 15.25), {k: (t, [10, 5, 11, 6]) for k in FACES6}, rot=rot_tube),
    ]
    model('telescope', {'particle': tex('telescope'), 's': tex('telescope')}, els)
    STATES['telescope'] = states_facing('telescope')
    BLOCK_ITEMS['telescope'] = 'telescope'

    # ---- data terminal (abandoned console, looted = dark screen)
    for looted in (False, True):
        scr = '#screen'
        b = '#body'
        els = [
            el((1, 0, 3), (15, 1, 15), {k: (b, [0, 14, 16, 15]) for k in ('north', 'south', 'west', 'east')}
               | {'down': (b, [1, 1, 15, 13])}),
            el((2, 1, 4), (14, 8, 14), {'north': (b, [2, 8, 14, 15]), 'south': (b, [2, 8, 14, 15]),
                                        'west': (b, [4, 8, 14, 15]), 'east': (b, [2, 8, 12, 15])}),
            el((0, 8, 2), (16, 9, 9), {'up': (b, [0, 8, 16, 15]), 'down': (b, [0, 8, 16, 15]),
                                       'north': (b, [0, 0, 16, 1]), 'west': (b, [0, 0, 7, 1]),
                                       'east': (b, [0, 0, 7, 1]), 'south': (b, [0, 0, 16, 1])}),
            el((3, 9, 3), (13, 10, 7), {'up': (b, [3, 3, 13, 6]), 'north': (b, [3, 3, 13, 4]),
                                        'west': (b, [3, 3, 7, 4]), 'east': (b, [3, 3, 7, 4])}),
            el((1, 8, 9), (15, 14, 15), {'north': (scr, [1, 0, 15, 6]), 'up': (b, [1, 0, 15, 6]),
                                         'south': (b, [1, 1, 15, 7]), 'west': (b, [0, 1, 6, 7]),
                                         'east': (b, [9, 1, 15, 7]), 'down': (b, [1, 7, 15, 13])}),
        ]
        name = 'data_terminal_looted' if looted else 'data_terminal'
        model(name, {'particle': tex('data_terminal_body'), 'body': tex('data_terminal_body'),
                     'screen': tex('data_terminal_screen_off' if looted else 'data_terminal_screen')}, els)
    STATES['data_terminal'] = states_facing('data_terminal', [('looted=false', lambda b: b),
                                                             ('looted=true', lambda b: b + '_looted')])

    # ---- helm console: navy pedestal, slanted navigation deck, hood at the back
    hb, hs = '#body', '#screen'
    rot = ((8, 8, 8), 'x', -22.5)
    els = [
        el((1, 0, 2), (15, 1, 15), {k: (hb, [0, 14, 16, 15]) for k in ('north', 'south', 'west', 'east')}
           | {'down': (hb, [0, 0, 16, 16])}),
        el((2, 1, 3), (14, 8, 14), {'north': (hb, [2, 2, 14, 9]), 'south': (hb, [2, 2, 14, 9]),
                                    'west': (hb, [3, 2, 14, 9]), 'east': (hb, [2, 2, 13, 9])}),
        el((0, 7, 1), (16, 9, 15), {'up': (hs, [0, 0, 16, 16], 180), 'down': (hb, [0, 3, 16, 12]),
                                    'north': (hb, [0, 0, 16, 2]), 'south': (hb, [0, 0, 16, 2]),
                                    'west': (hb, [1, 0, 15, 2]), 'east': (hb, [1, 0, 15, 2])}, rot=rot),
        el((1, 9, 14), (15, 14, 16), {'north': (hb, [1, 0, 15, 5]), 'south': (hb, [1, 2, 15, 7]),
                                      'up': (hb, [1, 0, 15, 2]), 'west': (hb, [0, 2, 2, 7]),
                                      'east': (hb, [0, 2, 2, 7])}),
    ]
    model('helm_console', {'particle': tex('helm_body'), 'body': tex('helm_body'), 'screen': tex('helm_screen')}, els)
    STATES['helm_console'] = states_facing('helm_console')


def check_models():
    """Every element (after rotation) inside the contract bounds of its block; every texture reference resolvable."""
    bounds = {
        'telescope': ((1, 0, 1), (15, 16, 15)), 'hydroponic_tray': ((0, 0, 0), (16, 15, 16)),
        'bunk': ((0, 0, 0), (16, 9, 16)), 'chair': ((2, 0, 2), (14, 16, 14)), 'table': ((0, 0, 0), (16, 16, 16)),
        'wall_lamp': ((4, 4, 12), (12, 12, 16)), 'status_display': ((1, 2, 14), (15, 14, 16)),
        'data_terminal': ((0, 0, 0), (16, 14, 16)), 'data_terminal_looted': ((0, 0, 0), (16, 14, 16)),
        'helm_console': ((0, 0, 0), (16, 14, 16)), 'advanced_solar_panel': ((0, 0, 0), (16, 6, 16)),
    }
    problems = []
    for name, (lo, hi) in bounds.items():
        for e in MODELS[name]['elements']:
            for p in element_corners(e):
                if any(p[k] < lo[k] - 1e-3 or p[k] > hi[k] + 1e-3 for k in range(3)):
                    problems.append(f'{name}: element {e["from"]}-{e["to"]} reaches {tuple(round(v, 2) for v in p)}')
                    break
    return problems


def element_corners(e):
    f, t = e['from'], e['to']
    pts = [(x, y, z) for x in (f[0], t[0]) for y in (f[1], t[1]) for z in (f[2], t[2])]
    return [rotate_point(p, e.get('rotation')) for p in pts]


def rotate_point(p, rot):
    if not rot:
        return p
    o = rot['origin']
    a = math.radians(rot['angle'])
    x, y, z = p[0] - o[0], p[1] - o[1], p[2] - o[2]
    ca, sa = math.cos(a), math.sin(a)
    if rot['axis'] == 'x':
        y, z = y * ca - z * sa, y * sa + z * ca
    elif rot['axis'] == 'y':
        x, z = x * ca + z * sa, -x * sa + z * ca
    else:
        x, y = x * ca - y * sa, x * sa + y * ca
    return (x + o[0], y + o[1], z + o[2])


# ============================================================================================ model renderer (review)

import numpy as np  # noqa: E402

FACE_SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'west': 0.6, 'east': 0.6}


def resolve_model(m):
    """Elements of a model, expanding the vanilla cube parents used here into explicit elements."""
    p = m.get('parent', '')
    tx = m['textures']
    full = ((0, 0, 0), (16, 16, 16))
    if p == 'minecraft:block/orientable':
        return [el(*full, {'north': tx['front'], 'south': tx['side'], 'west': tx['side'], 'east': tx['side'],
                           'up': tx['top'], 'down': tx['top']})]
    if p == 'minecraft:block/cube_all':
        return [el(*full, all_faces(tx['all']))]
    if p == 'minecraft:block/cube_bottom_top':
        return [el(*full, {'north': tx['side'], 'south': tx['side'], 'west': tx['side'], 'east': tx['side'],
                           'up': tx['top'], 'down': tx['bottom']})]
    out = []
    for e in m['elements']:
        e2 = json.loads(json.dumps(e))
        for d in e2['faces'].values():
            ref = d['texture']
            d['texture'] = tx[ref[1:]] if ref.startswith('#') else ref
        out.append(e2)
    return out


def face_frame(face, f, t):
    """(top-left, right vector, down vector) of a face as seen from outside, in block pixels."""
    fx, fy, fz = f
    tx_, ty, tz = t
    if face == 'north':
        return (tx_, ty, fz), (fx - tx_, 0, 0), (0, fy - ty, 0)
    if face == 'south':
        return (fx, ty, tz), (tx_ - fx, 0, 0), (0, fy - ty, 0)
    if face == 'west':
        return (fx, ty, fz), (0, 0, tz - fz), (0, fy - ty, 0)
    if face == 'east':
        return (tx_, ty, tz), (0, 0, fz - tz), (0, fy - ty, 0)
    if face == 'up':
        return (fx, ty, fz), (tx_ - fx, 0, 0), (0, 0, tz - fz)
    return (fx, fy, tz), (tx_ - fx, 0, 0), (0, 0, fz - tz)


def render_model(m, images, scale=7, view=(0.75, 0.8, -1.0), y_rot=0):
    """Software render of a block model (z-buffered, vanilla face shading, element rotations) for the contact sheet."""
    d = np.array(view, float)
    d /= np.linalg.norm(d)
    f = -d
    right = np.cross(f, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, f)
    size = int(34 * scale)
    img = np.zeros((size, size, 4), np.float32)
    zbuf = np.full((size, size), -1e9)
    for e in resolve_model(m):
        rot = e.get('rotation')
        for face, spec in e['faces'].items():
            tl, rv, dv = face_frame(face, e['from'], e['to'])
            tl, rv, dv = np.array(tl, float), np.array(rv, float), np.array(dv, float)
            w_len, h_len = np.linalg.norm(rv), np.linalg.norm(dv)
            if w_len < 1e-6 or h_len < 1e-6:
                continue
            name = spec['texture'].split('/')[-1]
            tex_img = images[name]
            u1, v1, u2, v2 = spec['uv']
            n = int(max(w_len, h_len) * scale * 1.6) + 2
            nw = max(2, int(w_len * scale * 1.6) + 2)
            nh = max(2, int(h_len * scale * 1.6) + 2)
            s, tt = np.meshgrid((np.arange(nw) + 0.5) / nw, (np.arange(nh) + 0.5) / nh)
            r = spec.get('rotation', 0)
            ss, ts = {0: (s, tt), 90: (tt, 1 - s), 180: (1 - s, 1 - tt), 270: (1 - tt, s)}[r]
            uu = np.clip(np.floor(u1 + ss * (u2 - u1) - 1e-6 * np.sign(u2 - u1)), 0, 15).astype(int)
            vv = np.clip(np.floor(v1 + ts * (v2 - v1) - 1e-6 * np.sign(v2 - v1)), 0, 15).astype(int)
            col = np.asarray(tex_img).astype(np.float32)[vv, uu]
            pts = tl[None, None, :] + s[..., None] * rv + tt[..., None] * dv
            if rot:
                flat = pts.reshape(-1, 3)
                pts = np.array([rotate_point(p, rot) for p in flat]).reshape(pts.shape)
            if y_rot:
                a = math.radians(-y_rot)
                x, z = pts[..., 0] - 8, pts[..., 2] - 8
                pts = np.stack([x * math.cos(a) - z * math.sin(a) + 8, pts[..., 1],
                                x * math.sin(a) + z * math.cos(a) + 8], -1)
            k = FACE_SHADE[face] if e.get('shade', True) else 1.0
            sx = ((pts - 8) @ right * scale + size / 2).astype(int)
            sy = (-(pts - 8) @ up * scale + size / 2).astype(int)
            depth = pts @ d
            sel = (col[..., 3] > 0) & (sx >= 0) & (sx < size) & (sy >= 0) & (sy < size)
            for X_, Y_, Z_, C_ in zip(sx[sel], sy[sel], depth[sel], col[sel]):
                if Z_ > zbuf[Y_, X_] + 1e-4:
                    zbuf[Y_, X_] = Z_
                    a = C_[3] / 255.0
                    rgb = C_[:3] * k
                    if a < 1:
                        rgb = rgb * a + np.array([30, 34, 40]) * (1 - a)
                    img[Y_, X_] = (*rgb, 255)
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA')
    bb = im.getbbox()
    return im.crop(bb) if bb else im


# ============================================================================================ registry

BLOCK_TEX = [
    ('docking_port_front', docking_port_front), ('docking_port_front_on', docking_port_front_on),
    ('docking_port_side', docking_port_side), ('docking_port_top', docking_port_top),
] + [(f'fuel_storage_tank_side_{n}', (lambda n=n: _tank_side(n))) for n in range(5)] + [
    ('fuel_storage_tank_top', fuel_storage_tank_top), ('fuel_storage_tank_bottom', fuel_storage_tank_bottom),
    ('shipyard_console_front', shipyard_console_front), ('shipyard_console_front_on', shipyard_console_front_on),
    ('shipyard_console_side', shipyard_console_side), ('shipyard_console_top', shipyard_console_top),
    ('research_station_front', research_station_front), ('research_station_front_on', research_station_front_on),
    ('research_station_side', research_station_side), ('research_station_top', research_station_top),
    ('orbital_crystallizer_front', orbital_crystallizer_front),
    ('orbital_crystallizer_front_on', orbital_crystallizer_front_on),
    ('orbital_crystallizer_side', orbital_crystallizer_side), ('orbital_crystallizer_top', orbital_crystallizer_top),
    ('telescope', telescope_sheet),
    ('advanced_solar_panel_top', advanced_solar_panel_top), ('advanced_solar_panel_side', advanced_solar_panel_side),
    ('hydroponic_tray_top', hydroponic_tray_top), ('hydroponic_tray_side', hydroponic_tray_side),
    ('hydroponic_tray_rim', hydroponic_tray_rim),
    ('hydroponic_tray_side_water_0', lambda: hydroponic_tray_side(0)),
    ('hydroponic_tray_side_water_1', lambda: hydroponic_tray_side(1)),
    ('hydroponic_tray_side_water_2', lambda: hydroponic_tray_side(2)),
    ('bunk_mattress', bunk_mattress), ('bunk_frame', bunk_frame),
    ('locker_front', locker_front), ('locker_side', locker_side), ('locker_top', locker_top),
    ('chair', chair_sheet), ('table_top', table_top), ('table', table_sheet),
    ('wall_lamp', wall_lamp_sheet), ('status_display', status_display_sheet),
    ('anorthosite', anorthosite), ('salvage_debris', salvage_debris),
    ('data_terminal_body', data_terminal_body), ('data_terminal_screen', data_terminal_screen),
    ('data_terminal_screen_off', data_terminal_screen_off),
    ('weathered_hull', weathered_hull), ('weathered_hull_top', weathered_hull_top),
    ('deck_plating', deck_plating), ('deck_plating_side', deck_plating_side),
    ('vessel_hull', vessel_hull), ('vessel_floor', vessel_floor), ('vessel_window', vessel_window),
    ('vessel_light', vessel_light),
    ('helm_screen', helm_screen), ('helm_body', helm_body),
    ('engineering_console_front', engineering_console_front), ('engineering_console_side', engineering_console_side),
    ('engineering_console_top', engineering_console_top), ('vessel_hatch', vessel_hatch),
]
# textures that may legitimately contain transparency (sheets with unused corners are fully opaque anyway)
TRANSLUCENT_OK = {'vessel_window'}

ITEM_TEX = [
    ('station_kit', station_kit), ('photonic_crystal', photonic_crystal),
    ('salvaged_components', salvaged_components), ('probe_data_core', probe_data_core),
    ('rover_drive_unit', rover_drive_unit), ('outpost_research_log', outpost_research_log),
    ('upgrade_fuel_pod', upgrade_fuel_pod), ('upgrade_efficient_engine', upgrade_efficient_engine),
    ('upgrade_cargo_pod', upgrade_cargo_pod), ('upgrade_heat_shield', upgrade_heat_shield),
    ('upgrade_battery_pack', upgrade_battery_pack), ('repair_kit', repair_kit),
    ('suit_oxygen_reserve', suit_oxygen_reserve), ('suit_thermal_lining', suit_thermal_lining),
    ('suit_radiation_shielding', suit_radiation_shielding), ('suit_maneuvering_unit', suit_maneuvering_unit),
    ('suit_helmet_lamp', suit_helmet_lamp),
]

# model renders on the contact sheet: (label, model name, y rotation)
RENDERS = [
    ('docking port', 'docking_port'), ('docking (docked)', 'docking_port_on'), ('fuel tank 0/4', 'fuel_storage_tank_0'),
    ('fuel tank 3/4', 'fuel_storage_tank_3'), ('shipyard', 'shipyard_console'), ('shipyard on', 'shipyard_console_on'),
    ('research', 'research_station'), ('research on', 'research_station_on'), ('crystallizer', 'orbital_crystallizer'),
    ('crystallizer on', 'orbital_crystallizer_on'), ('telescope', 'telescope'), ('adv. solar', 'advanced_solar_panel'),
    ('hydroponic tray', 'hydroponic_tray'), ('bunk', 'bunk'), ('locker', 'locker'), ('chair', 'chair'),
    ('table', 'table'), ('wall lamp', 'wall_lamp'), ('status display', 'status_display'),
    ('anorthosite', 'anorthosite'), ('salvage debris', 'salvage_debris'), ('data terminal', 'data_terminal'),
    ('terminal looted', 'data_terminal_looted'), ('weathered hull', 'weathered_hull'), ('deck plating', 'deck_plating'),
    ('vessel hull', 'vessel_hull'), ('vessel floor', 'vessel_floor'), ('vessel window', 'vessel_window'),
    ('vessel light', 'vessel_light'), ('helm console', 'helm_console'), ('engineering', 'engineering_console'),
    ('vessel hatch', 'vessel_hatch'),
]


# ============================================================================================ contact sheet

def contact_sheet(blocks, items, renders, env):
    from PIL import ImageFont
    font = ImageFont.load_default()
    cols, cell_w, cell_h = 6, 236, 156
    BG, INK, INK_DIM = g1.BG, g1.INK, g1.INK_DIM
    entries = [('block', n, im) for n, im in blocks] + [('item', n, im) for n, im in items]
    rows = (len(entries) + cols - 1) // cols
    r_cols = 8
    r_cell_w = 176
    r_cell_h = max(im.height for _, im in renders) + 26
    r_rows = (len(renders) + r_cols - 1) // r_cols
    env_h = max(im.height for _, im in env) + 40
    W_ = max(cols * cell_w, r_cols * r_cell_w) + 20
    H_ = 40 + rows * cell_h + 30 + r_rows * r_cell_h + env_h + 20
    sheet = Image.new('RGBA', (W_, H_), BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 2 contact sheet - textures at 8x (right: 1x in a slot, 1x on dark, 2x; blocks '
                     'tiled 3x3 at 2x), model renders, environment and navigation icons', fill=INK, font=font)
    for k, (kind, name, im) in enumerate(entries):
        x = 10 + (k % cols) * cell_w
        y = 40 + (k // cols) * cell_h
        sheet.alpha_composite(g1.checker(128, 128), (x, y + 14))
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y + 14))
        d.text((x, y), f'{kind}/{name}', fill=INK if kind == 'item' else (170, 205, 220, 255), font=font)
        sx = x + 134
        sheet.alpha_composite(g1.slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        sheet.alpha_composite(dark, (sx + 22, y + 14))
        sheet.alpha_composite(g1.slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 46 - 34, y + 54))
        if kind == 'block':
            tile = Image.new('RGBA', (48, 48), (16, 18, 22, 255))
            for a in range(3):
                for b in range(3):
                    tile.alpha_composite(im, (a * 16, b * 16))
            sheet.alpha_composite(tile, (sx + 46, y + 54))
    y0 = 40 + rows * cell_h + 10
    d.text((10, y0), 'Block models (software render of the generated JSON; front = north, seen from the north-east)',
           fill=INK, font=font)
    for k, (lbl, im) in enumerate(renders):
        x = 10 + (k % r_cols) * r_cell_w
        y = y0 + 18 + (k // r_cols) * r_cell_h
        sheet.alpha_composite(im, (x + (r_cell_w - 10 - im.width) // 2, y + (r_cell_h - 26 - im.height)))
        d.text((x, y + r_cell_h - 22), lbl, fill=INK_DIM, font=font)
    y = y0 + 18 + r_rows * r_cell_h + 6
    d.text((10, y), 'Environment (512x512, shown at 1/2) and navigation icons (32x32 at 4x)', fill=INK, font=font)
    x = 10
    for name, im in env:
        sheet.alpha_composite(g1.checker(im.width, im.height), (x, y + 16))
        sheet.alpha_composite(im, (x, y + 16))
        d.text((x, y + 18 + im.height), name, fill=INK_DIM, font=font)
        x += im.width + 16
    return sheet


# ============================================================================================ output

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def save(c, kind, name, scale=1):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    if scale != 1:
        img = img.resize((img.width * scale, img.height * scale), Image.NEAREST)
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {p[3] for p in im.get_flattened_data()}
        if n not in TRANSLUCENT_OK and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    for n, im in items:
        cols = {p for p in im.get_flattened_data() if p[3]}
        if len(cols) > 18:
            print(f'  note item/{n}: {len(cols)} colours')
    earth_v = save(earth_orbit_view(), 'environment', 'earth_orbit_view', 2)
    moon_v = save(moon_orbit_view(), 'environment', 'moon_orbit_view', 2)
    navs = [(n, save(fn(), 'gui', n)) for n, fn in (('nav_earth', nav_earth), ('nav_moon', nav_moon),
                                                     ('nav_station', nav_station), ('nav_dock', nav_dock))]

    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for block, mname in BLOCK_ITEMS.items():
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{mname}'})
    for n, _ in ITEM_TEX:
        write_json(os.path.join(ASSETS, 'models/item', n + '.json'),
                   {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}})
    for p in check_models():
        print('  BOUNDS', p)

    images = dict(blocks)
    renders = [(lbl, render_model(MODELS[m], images)) for lbl, m in RENDERS]
    env = [('environment/earth_orbit_view', earth_v.resize((256, 256), Image.NEAREST)),
           ('environment/moon_orbit_view', moon_v.resize((256, 256), Image.NEAREST))] + \
          [(f'gui/{n}', im.resize((128, 128), Image.NEAREST)) for n, im in navs]
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(blocks, items, renders, env)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage2.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} '
          f'blockstates, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
