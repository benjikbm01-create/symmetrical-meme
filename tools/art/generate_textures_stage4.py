#!/usr/bin/env python3
"""Starhaven Stage 4 art (oxygen infrastructure): the oxygen pipe, the two oxygen storage tanks, the oxygen distributor,
the suit refill station, the suit life-support module, the oxygen candle and the ship oxygen-tanks upgrade - textures,
block/item models, blockstates and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage4.py

Writes
  * src/main/resources/assets/starhaven/textures/{block,item}/*.png      (16x16 sprites)
  * src/main/resources/assets/starhaven/{models/block,models/item,blockstates}/*.json  (Stage 4 blocks and items)
  * docs/art/contact_sheet_stage4.png   (every sprite at 8x with inventory-slot previews, software renders of every
    block model, pipe junctions as the multipart blockstate assembles them, and the new oxygen family lined up next
    to the existing oxygen generator, fuel tank, battery bank and power cable)

Same art direction and toolkit as the earlier generators (palettes and helpers are imported): white enamel panels,
graphite mechanics, lit displays; light from the top-left; every pixel placed by hand (``rows16``/``grid`` rows) or by
a deliberate geometric rule. No random noise and no recolours.

The oxygen family's colour code is the light oxygen blue of the O2 HUD (0x5BC8F5, highlight 0x8FE3FF) on the blue
ramp the oxygen generator already uses: insulated oxygen lines, O2 bands on vessels and the lit oxygen gauges. It is
deliberately lighter and colder than the teal of the habitat trim and the power cable, so an oxygen line and a power
line are never confused.
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, grid,  # noqa: E402
                      SH_WHITE, SH_GRAPH, SH_ORANGE, SH_NAVY, SH_CYAN, SH_GREEN, SH_TITAN)
import generate_textures as g1  # noqa: E402
import generate_textures_stage2 as g2  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, el, FACES6, render_model, write_json  # noqa: E402

ROOT = g1.ROOT
ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR

W, G, O, N, TI = SH_WHITE, SH_GRAPH, SH_ORANGE, SH_NAVY, SH_TITAN
X = g2.X

# ============================================================================================ palette
# Oxygen line / gauge ramp [outline, dark, mid, light, highlight]: the generator's O2 blue for the dark half, the HUD's
# oxygen colour (0x5BC8F5) and its highlight (0x8FE3FF) for the lit half.
O2C = [hexc('0c274a'), hexc('1d5294'), hexc('3384da'), hexc('5bc8f5'), hexc('8fe3ff')]
O2_GLOW = hexc('dcf7ff')          # brightest pixel of a lit oxygen display
K = hexc('15171b')                # hazard-stripe black
# a pale titanium for the large vessel (grey-white rather than the darker structural titanium) and a band ramp that
# stays light on its shadowed side, so the large tank sits with the white machines instead of reading as a dark block
TI_LIGHT = [SH_TITAN[0], SH_TITAN[2], SH_TITAN[3], SH_TITAN[4], SH_WHITE[4]]
O2_BAND = [O2C[0], O2C[2], O2C[3], O2C[4], O2_GLOW]
# grid keys for the oxygen ramp (digits 5..9 are free in the shared X palette)
OX = {'5': O2C[0], '6': O2C[1], '7': O2C[2], '8': O2C[3], '9': O2C[4], '+': O2_GLOW}


def pal(**extra):
    return dict(X, **OX, **extra)


# ============================================================================================ oxygen pipe

def oxygen_pipe_sheet():
    """Pipe skin, laid out as a small atlas for the core and arm boxes (all 6 px across):

      * rows 0..5, x 0..9    - the line seen from the side, running along u: light-blue insulation lit from above
        with a pale highlight row and a darker underside (smooth, so a long run reads as one continuous line);
      * rows 0..5, x 10..15  - the end of an arm (white flange around the blue bore) where it meets a machine;
      * rows 6..15, x 0..5   - the line seen from above, running along v (same profile turned, lit from the left);
      * rows 6..11, x 6..11  - the core: a white clamp block (bevelled, graphite screw, blue O2 tag), so every block
        of a run carries one white clamp and junctions read as fittings.
    The rest is plain insulation so break particles stay oxygen blue."""
    c = Canvas()
    prof = [O2C[3], O2C[4], O2C[3], O2C[3], O2C[2], O2C[1]]       # top .. bottom of the 6 px line
    for y in range(16):
        for x in range(16):
            c.px(x, y, prof[y % 6])
    for y in range(6, 16):                                        # top strip, along v (lit from the left)
        for x in range(6):
            c.px(x, y, prof[x])
    # arm end: white flange ring, dark gasket, blue bore
    grid(c, ['HHHHHL',
             'HD66MD',
             'H6996D',
             'H6876D',
             'LM66DD',
             'LDDDDD'], pal(), 10, 0)
    # core clamp block
    grid(c, ['HHHHHL',
             'H4LLMD',
             'HL98MD',
             'HL76MD',
             'HMMM2D',
             'LDDDDD'], pal(), 6, 6)
    return c


def oxygen_pipe_item():
    """Inventory icon: a short straight run of light-blue oxygen line on the diagonal, a white clamp block at each
    end and a white clamp band in the middle."""
    c = Canvas()
    ax, ay, bx, by = 2.5, 13.5, 13.5, 2.5
    L = math.hypot(bx - ax, by - ay)
    ux, uy = (bx - ax) / L, (by - ay) / L
    for y in range(16):
        for x in range(16):
            px_, py_ = x + 0.5 - ax, y + 0.5 - ay
            t = px_ * ux + py_ * uy                   # along the line
            s = px_ * uy - py_ * ux                   # across: s < 0 is the upper-left (lit) side
            clamp = t < 3.0 or t > L - 3.0 or abs(t - L / 2) < 1.0
            r = 2.9 if clamp else 2.2
            if -0.6 <= t <= L + 0.6 and abs(s) <= r:
                if clamp:
                    col = W[4] if s < -1.4 else (W[3] if s < 0.4 else (W[2] if s < 1.6 else W[1]))
                else:
                    col = O2C[4] if s < -1.0 else (O2C[3] if s < 0.2 else (O2C[2] if s < 1.3 else O2C[1]))
                c.px(x, y, col)
    for x, y in ((3, 12), (12, 3)):                   # O2 tags on the end clamps
        c.px(x, y, O2C[3])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ storage tanks

def _gauge(c, x0, y_top, level, width=2):
    """Four-segment oxygen gauge (segment k = 0 bottom .. 3 top, 2 rows each with 1 px gaps) whose first `level`
    segments are lit; the highest lit segment carries a bright top edge. x0..x0+width-1, rows y_top..y_top+10."""
    for k in range(4):
        for dy in range(2):
            y = y_top + 9 - 3 * k + dy
            for i in range(width):
                if k < level:
                    col = O2C[4] if i == 0 else O2C[3]
                    if k == level - 1 and dy == 0:
                        col = O2_GLOW if i == 0 else O2C[4]
                else:
                    col = N[1] if i == 0 else N[0]
                c.px(x0 + i, y, col)


def _small_tank_side(level):
    """Small oxygen tank wall: a white pressure vessel (domed capsule, lit from the left) standing in a recessed
    graphite bay of the white cabinet, one oxygen-blue band round its waist and a four-segment O2 gauge in a slot on
    the right."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'H22221111111111D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H2..........1..D',
        'H33333333333333D',
        'LDDDDDDDDDDDDDDD',
    ])
    c.rect(2, 2, 11, 13, G[1])
    vessel = {1: (4, 9), 2: (3, 10), 13: (3, 10)}
    for y in range(1, 14):
        x0, x1 = vessel.get(y, (2, 11))
        c.cyl_row(x0, x1, y, W, 0.3)
    for y in (9, 10):                                     # O2 band
        c.cyl_row(2, 11, y, O2C, 0.3)
    c.hline(2, 11, 11, W[1])                              # band shadow line
    c.hline(4, 9, 14, G[0])                               # vessel foot shadow
    c.px(6, 1, W[4]); c.px(7, 1, W[3])                    # neck highlight
    # gauge slot x12..14, rows 1..13
    c.rect(12, 1, 14, 13, G[0])
    c.vline(12, 1, 13, G[2])
    _gauge(c, 13, 2, level, 2)
    c.hline(12, 14, 13, G[3])
    return c


def oxygen_storage_tank_top():
    """Top: the vessel's white dome seen from above (lit top-left) in the cabinet's bay, a graphite valve with a blue
    hand-wheel on the crown, and a blue O2 tag in the gauge corner."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(1, 1, 14, 14, G[1])
    c.hline(1, 14, 14, G[3]); c.vline(14, 1, 14, G[3])
    circle(c, 7.0, 7.0, -1, 6.0, lambda x, y, d, s: W[4] if s > 3.5 else (W[3] if s > 0 else (W[2] if s > -4 else W[1])))
    circle(c, 7.0, 7.0, 1.4, 2.6, lambda x, y, d, s: O2C[4] if s > 1 else (O2C[2] if s < -1 else O2C[3]))
    circle(c, 7.0, 7.0, -1, 1.4, lambda x, y, d, s: G[4] if s > 0 else G[2])
    c.px(7, 7, G[0])
    grid(c, ['89', '78'], pal(), 12, 12)
    return c


def oxygen_storage_tank_bottom():
    """Underside: white cabinet floor with four graphite feet and a blue-capped drain."""
    c = Canvas(fill=W[2])
    _panel(c)
    for x, y in ((1, 1), (12, 1), (1, 12), (12, 12)):
        grid(c, ['432', '321', '211'], X, x, y)
    grid(c, ['.88.', '8976', '8766', '.66.'], pal(), 6, 6)
    return c


def _large_tank_side(level):
    """Large oxygen tank wall: a broad titanium pressure vessel filling the face (cylinder lit from the left) between
    bolted graphite rims, two oxygen-blue bands (each with a lit edge above and a shadow below), and a tall sight
    gauge in a white collar down the middle."""
    c = Canvas()
    for y in range(16):
        c.cyl_row(0, 15, y, TI_LIGHT, 0.26)
    for x in range(16):
        c.px(x, 0, G[3]); c.px(x, 15, G[1])
        c.px(x, 1, G[2] if x % 5 != 2 else G[4])       # rim bolts
        c.px(x, 14, G[2] if x % 5 != 2 else G[3])
    for y0 in (4, 10):                                  # O2 bands
        for y in (y0, y0 + 1):
            c.cyl_row(0, 15, y, O2_BAND, 0.26)
        for x in range(16):
            c.px(x, y0 - 1, W[4] if x < 6 else TI[4])
            c.px(x, y0 + 2, TI[1] if x > 4 else TI[2])
    # sight gauge collar x6..9 rows 2..13
    c.rect(6, 2, 9, 13, W[2])
    c.vline(6, 2, 13, W[4]); c.hline(6, 9, 2, W[4])
    c.vline(9, 3, 13, W[1]); c.hline(7, 9, 13, W[1])
    c.rect(7, 2, 8, 12, G[0])
    _gauge(c, 7, 2, level, 2)
    return c


def large_oxygen_storage_tank_top():
    """Top: a pale titanium plate with a big shallow dome (sunk in a recessed seat, lit top-left) ringed by a blue O2
    band, a graphite manifold bar across the crown carrying two blue valve knobs, and four corner bolts."""
    L = TI_LIGHT
    c = Canvas(fill=L[2])
    c.hline(0, 15, 0, L[4]); c.vline(0, 0, 15, L[4])
    c.hline(1, 15, 15, L[1]); c.vline(15, 1, 15, L[1])
    circle(c, 7.5, 7.5, 6.2, 7.2, lambda x, y, d, s: L[1] if s > 2 else (L[4] if s < -2 else L[2]))
    circle(c, 7.5, 7.5, -1, 6.2, lambda x, y, d, s: L[4] if s > 4 else (L[3] if s > -1 else (L[2] if s > -5 else L[1])))
    circle(c, 7.5, 7.5, 4.6, 5.5, lambda x, y, d, s: O2C[4] if s > 2 else (O2C[2] if s < -2 else O2C[3]))
    grid(c, ['4333333332',
             '3222222221',
             '2111111110'], X, 3, 6)
    for x in (4, 10):
        grid(c, ['98', '86'], pal(), x, 6)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, G[3])
    return c


def large_oxygen_storage_tank_bottom():
    """Underside: graphite base plate carried on two titanium skid beams with a blue drain between them."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3]); c.vline(0, 0, 15, G[3])
    c.hline(1, 15, 15, G[0]); c.vline(15, 1, 15, G[0])
    for x0 in (2, 11):
        for y in range(1, 15):
            c.px(x0, y, TI[4]); c.px(x0 + 1, y, TI[3]); c.px(x0 + 2, y, TI[1])
    grid(c, ['.88.', '8976', '8766', '.66.'], pal(), 6, 6)
    return c


# ============================================================================================ oxygen distributor

def _distributor_front(on):
    """Oxygen distributor front: a louvred supply vent (three white slats, each a lit lip over a shaded face, with dark
    slots between them, in a graphite frame) above a round status light and a short flow bar. Running: fresh air
    glows oxygen blue in the slots, the status light is bright and the flow bar is full."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HL433333333332LD',
        'HL3##########1LD',
        'HL3HHHHHHHHHHMLD',
        'HL3MMMMMMMMMMDLD',
        'HL3##########1LD',
        'HL3HHHHHHHHHHMLD',
        'HL3MMMMMMMMMMDLD',
        'HL3##########1LD',
        'HL3HHHHHHHHHHMLD',
        'HL3MMMMMMMMMMDLD',
        'HL211111111111LD',
        'HLL22LL211111LLD',
        'HLL22LL1#####LLD',
        'LDDDDDDDDDDDDDDD',
    ], {'#': G[0]})
    for y in (3, 6, 9):                                  # slots between the slats
        for x in range(3, 13):
            if on:
                c.px(x, y, O2C[4] if 4 <= x <= 9 else O2C[3])
            else:
                c.px(x, y, G[0])
    # status light 2x2 at (3,13)
    if on:
        grid(c, ['+9', '98'], pal(), 3, 13)
    else:
        grid(c, ['vN', 'Nn'], X, 3, 13)
    # flow bar x8..12 row 14
    for x in range(8, 13):
        c.px(x, 14, (O2C[4] if x < 12 else O2_GLOW) if on else (O2C[1] if x < 9 else SH_CYAN[0]))
    return c


def oxygen_distributor_front():
    return _distributor_front(False)


def oxygen_distributor_front_on():
    return _distributor_front(True)


def oxygen_distributor_side():
    """Side: the oxygen pipe inlet - a white flange collar with four bolts round a blue-lined bore - on a white panel
    with a horizontal seam."""
    c = Canvas(fill=W[3])
    _panel(c)
    circle(c, 7.5, 7.5, 3.6, 5.2, lambda x, y, d, s: W[4] if s > 1.5 else (W[1] if s < -1.5 else W[2]))
    circle(c, 7.5, 7.5, 2.4, 3.6, lambda x, y, d, s: O2C[1] if s > 0 else O2C[3])
    circle(c, 7.5, 7.5, -1, 2.4, lambda x, y, d, s: G[0] if s > -1.5 else G[1])
    for x, y in ((4, 4), (11, 4), (4, 11), (11, 11)):
        c.px(x, y, G[3])
    for x in range(1, 15):
        if not 2 <= x <= 13:
            c.px(x, 13, W[1])
    c.hline(1, 14, 14, W[2])
    return c


def oxygen_distributor_top():
    """Top: a square ceiling-style diffuser - three nested graphite louvre rings round a blue O2 hub - set in a white
    plate with four screws."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'H4LLLLLLLLLLLL3D',
        'HLLLLLLLLLLLLLLD',
        'HLL0000000000LLD',
        'HLL0LLLLLLLLMLLD',
        'HLL0L000000LMLLD',
        'HLL0L0LLLLMLMLLD',
        'HLL0L0L98LMLMLLD',
        'HLL0L0L87LMLMLLD',
        'HLL0L0MMMMMLMLLD',
        'HLL0L0000000MLLD',
        'HLL0MMMMMMMMMLLD',
        'HLL0000000000LLD',
        'HLLLLLLLLLLLLLLD',
        'H3LLLLLLLLLLLL2D',
        'LDDDDDDDDDDDDDDD',
    ], pal())
    return c


# ============================================================================================ suit refill station

def _refill_front(on):
    """Suit refill station front: a white wall unit with a small display at the top (oxygen-available bar and a ready
    lamp), a hose reel on the left (graphite flange round a coil of light-blue hose and a graphite hub) and the white
    refill nozzle hanging in a graphite holster on the right, its hose looping over from the reel. Running: the
    display bar fills, the ready lamp is green and the nozzle tip glows."""
    c = Canvas(fill=W[3])
    _panel(c)
    grid(c, ['1111111111',
             '1zzzzzzzz1',
             '1zzzzzzzz1',
             '2222222222'], X, 2, 2)
    cx, cy = 5.5, 10.5
    circle(c, cx, cy, 3.3, 4.2, lambda x, y, d, s: G[4] if s > 1.5 else (G[1] if s < -1.5 else G[3]))
    circle(c, cx, cy, 1.3, 3.3, lambda x, y, d, s: (O2C[3] if s > 0 else O2C[2]) if int(d + 0.5) % 2 else
           (O2C[2] if s > 0 else O2C[1]))
    circle(c, cx, cy, -1, 1.3, lambda x, y, d, s: G[4] if s > 0 else G[2])
    for x, y in ((9, 8), (10, 7), (11, 6), (12, 6)):     # hose from the reel over to the nozzle
        c.px(x, y, O2C[2])
    c.px(10, 6, O2C[3])
    grid(c, ['.43.',
             '3HL1',
             '2LM0',
             '.LM.',
             '.LM.',
             '.LD.',
             '.66.'], pal(), 11, 7)
    if on:
        for x in range(3, 10):
            c.px(x, 3, O2C[4] if x < 9 else O2_GLOW)     # oxygen available
            c.px(x, 4, O2C[2] if x % 2 else O2C[3])
        c.px(13, 3, SH_GREEN[3]); c.px(13, 4, SH_GREEN[1])
        c.px(12, 13, O2_GLOW); c.px(13, 13, O2C[4])      # nozzle tip
    else:
        c.px(3, 3, O2C[1]); c.px(4, 3, O2C[1])
        c.px(13, 3, G[2]); c.px(13, 4, G[1])
        c.px(12, 13, O2C[2]); c.px(13, 13, O2C[1])
    return c


def oxygen_refill_station_front():
    return _refill_front(False)


def oxygen_refill_station_front_on():
    return _refill_front(True)


def oxygen_refill_station_side():
    """Side: the oxygen supply line rising up the back edge of the unit (light-blue line, two white clamps) into a
    white panel with three ventilation slots."""
    c = Canvas(fill=W[3])
    _panel(c)
    for y in range(1, 15):                               # supply line x11..13
        c.px(11, y, O2C[4]); c.px(12, y, O2C[3]); c.px(13, y, O2C[1])
    for y0 in (3, 10):                                   # clamps
        grid(c, ['HHLLM', 'LMMMD'], X, 10, y0)
    for y in (4, 7, 10):                                 # vent slots
        c.hline(3, 8, y, G[1]); c.hline(3, 8, y + 1, W[4])
        c.px(3, y, G[0])
    return c


def oxygen_refill_station_top():
    """Top: white lid with a graphite carry handle and the blue supply-line stub coming up through a white collar at
    the back."""
    return rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLL4333333332LLD',
        'HLL3LLLLLLLL1LLD',
        'HLL2LLLLLLLL1LLD',
        'HLL2111111111LLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLLLLLLD',
        'HLLLLLLLLLHHLLLD',
        'HLLLLLLLLH98MLLD',
        'HLLLLLLLLH87MLLD',
        'HLLLLLLLLLMMDLLD',
        'HLLLLLLLLLLLLLLD',
        'LDDDDDDDDDDDDDDD',
    ], pal())


# ============================================================================================ items

def suit_life_support():
    """Suit life-support module (the advanced suit module): twin white oxygen cylinders with light-blue O2 bands and
    graphite valve heads, clamped either side of a titanium core unit with a lit cyan status strip and a green OK
    lamp."""
    c = Canvas()
    for x0 in (2, 10):                                   # cylinders x0..x0+3, rows 3..13
        for y in range(3, 14):
            a, b = (x0 + 1, x0 + 2) if y in (3, 13) else (x0, x0 + 3)
            c.cyl_row(a, b, y, W, 0.3)
        for y in (6, 7):
            c.cyl_row(x0, x0 + 3, y, O2C, 0.3)
        c.px(x0 + 1, 2, G[3]); c.px(x0 + 2, 2, G[2])     # valve neck
        c.px(x0 + 1, 1, G[4]); c.px(x0 + 2, 1, G[3])     # valve knob
    for y in range(4, 13):                               # titanium core unit x6..9
        c.px(6, y, TI[3]); c.px(7, y, TI[2]); c.px(8, y, TI[2]); c.px(9, y, TI[1])
    c.hline(6, 9, 4, TI[4]); c.hline(6, 9, 12, TI[0])
    for y, (a, b) in zip(range(5, 10), (('e', 'c'), ('c', 'b'), ('c', 'b'), ('b', 'a'), ('a', 'z'))):
        c.px(7, y, X[a]); c.px(8, y, X[b])               # status strip
    c.px(7, 11, SH_GREEN[3]); c.px(8, 11, SH_GREEN[1])
    for y in (5, 10):                                    # clamp straps across the cylinders
        c.hline(2, 13, y, G[2] if y == 10 else G[3])
        c.px(6, y, G[4] if y == 5 else G[3])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def oxygen_candle():
    """Oxygen candle: a small chemical oxygen canister - a white cylinder lit from the left with an orange
    warning band, a light-blue O2 label stripe and a graphite striker cap with an orange pull tab."""
    c = Canvas()
    for y in range(4, 15):
        c.cyl_row(5, 10, y, W, 0.28)
    for y in (6, 7):
        c.cyl_row(5, 10, y, O, 0.28)                      # warning band
    c.px(6, 6, K); c.px(8, 6, K); c.px(7, 7, K); c.px(9, 7, K)    # hazard ticks
    c.cyl_row(5, 10, 10, O2C, 0.28)                       # O2 label stripe
    c.hline(5, 10, 14, W[1])
    for y in (2, 3):                                     # striker cap
        c.cyl_row(5, 10, y, G, 0.28)
    c.cyl_row(6, 9, 1, G, 0.28)
    grid(c, ['Pp', '.o'], X, 11, 1)                      # pull tab
    c.px(10, 1, O[2])
    c.hline(5, 10, 4, G[1])                              # cap seam
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_oxygen_tanks():
    """Oxygen tanks upgrade (ship upgrade): a pair of white spherical pressure tanks with light-blue O2 equator
    bands, sitting in a graphite cradle and joined over the top by a manifold pipe with a valve."""
    c = Canvas()
    for cx in (4.5, 11.0):
        cy = 8.5
        circle(c, cx, cy, -1, 3.9, lambda x, y, d, s: W[4] if s > 3.0 else (W[3] if s > 0.2 else (W[2] if s > -2.8 else W[1])))
        for x in range(int(cx - 4), int(cx + 5)):
            for y in (8, 9):
                if math.hypot(x - cx, y - cy) <= 3.9:
                    c.px(x, y, O2C[4] if x < cx - 1 else (O2C[3] if x < cx + 1.5 else O2C[2]))
    grid(c, ['.33333333332.',
             '.2........1..'], X, 2, 2)                 # manifold
    c.vline(4, 3, 4, G[3]); c.vline(11, 3, 4, G[3])
    grid(c, ['98', '76'], pal(), 7, 1)                     # valve
    grid(c, ['4333333333332',
             '.2111111111..',
             '.1........0..'], X, 1, 12)                 # cradle
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ models

MODELS = {}       # name -> model dict (models/block/<name>.json)
STATES = {}       # block id -> blockstate dict
ITEM_MODELS = {}  # item id -> item model dict


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, elements=None, parent='minecraft:block/block'):
    m = {'parent': parent, 'textures': textures}
    if elements is not None:
        m['elements'] = elements
    MODELS[name] = m
    return name


FACINGS = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def states_facing_lit(base):
    v = {}
    for prop, suffix in (('lit=false', ''), ('lit=true', '_on')):
        for facing, y in FACINGS:
            entry = {'model': f'starhaven:block/{base}{suffix}'}
            if y:
                entry['y'] = y
            v[f'facing={facing},{prop}'] = entry
    return {'variants': v}


PIPE_DIRS = (('north', 0, 0), ('east', 0, 90), ('south', 0, 180), ('west', 0, 270), ('up', 270, 0), ('down', 90, 0))


def build_models():
    # ---- oxygen pipe: 6 px core (5..11) + one arm (north, z 0..5) rotated per connected side, like the power cable
    p = '#pipe'
    side, top, cap, core = [0, 0, 5, 6], [0, 6, 6, 11], [10, 0, 16, 6], [6, 6, 12, 12]
    model('oxygen_pipe_core', {'particle': tex('oxygen_pipe'), 'pipe': tex('oxygen_pipe')},
          [el((5, 5, 5), (11, 11, 11), {f: (p, core) for f in FACES6})])
    model('oxygen_pipe_arm', {'particle': tex('oxygen_pipe'), 'pipe': tex('oxygen_pipe')},
          [el((5, 5, 0), (11, 11, 5), {'north': (p, cap), 'east': (p, side), 'west': (p, side),
                                       'up': (p, top), 'down': (p, top)})])
    parts = [{'apply': {'model': 'starhaven:block/oxygen_pipe_core'}}]
    for d, x, y in PIPE_DIRS:
        parts.append({'when': {d: 'true'},
                      'apply': {'model': 'starhaven:block/oxygen_pipe_arm', 'x': x, 'y': y, 'uvlock': False}})
    STATES['oxygen_pipe'] = {'multipart': parts}
    ITEM_MODELS['oxygen_pipe'] = {'parent': 'minecraft:item/generated', 'textures': {'layer0': 'starhaven:item/oxygen_pipe'}}

    # ---- storage tanks: level 0..4, no facing
    for b in ('oxygen_storage_tank', 'large_oxygen_storage_tank'):
        for n in range(5):
            model(f'{b}_{n}', {'side': tex(f'{b}_side_{n}'), 'top': tex(f'{b}_top'), 'bottom': tex(f'{b}_bottom')},
                  parent='minecraft:block/cube_bottom_top')
        STATES[b] = {'variants': {f'level={n}': {'model': f'starhaven:block/{b}_{n}'} for n in range(5)}}
        ITEM_MODELS[b] = {'parent': f'starhaven:block/{b}_4'}

    # ---- machines: orientable, facing + lit
    for b in ('oxygen_distributor', 'oxygen_refill_station'):
        model(b, {'front': tex(f'{b}_front'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              parent='minecraft:block/orientable')
        model(f'{b}_on', {'front': tex(f'{b}_front_on'), 'side': tex(f'{b}_side'), 'top': tex(f'{b}_top')},
              parent='minecraft:block/orientable')
        STATES[b] = states_facing_lit(b)
        ITEM_MODELS[b] = {'parent': f'starhaven:block/{b}'}

    for n, _ in ITEM_TEX:
        if n != 'oxygen_pipe':
            ITEM_MODELS[n] = {'parent': 'minecraft:item/generated', 'textures': {'layer0': f'starhaven:item/{n}'}}


def check_models():
    problems = []
    for name, m in MODELS.items():
        for e in m.get('elements', []):
            for f in e['faces'].values():
                if f['texture'][1:] not in m['textures']:
                    problems.append(f'{name}: face texture {f["texture"]} undefined')
        for r in m['textures'].values():
            if not os.path.exists(os.path.join(TEX, 'block', r.split('/')[-1] + '.png')):
                problems.append(f'{name}: missing texture {r}')
    for st in STATES.values():
        entries = [p['apply'] for p in st['multipart']] if 'multipart' in st else list(st['variants'].values())
        for e in entries:
            if e['model'].split('/')[-1] not in MODELS:
                problems.append(f'blockstate refers to missing model {e["model"]}')
    return problems


# ============================================================================================ registry

BLOCK_TEX = [('oxygen_pipe', oxygen_pipe_sheet)] + \
    [(f'oxygen_storage_tank_side_{n}', (lambda n=n: _small_tank_side(n))) for n in range(5)] + [
    ('oxygen_storage_tank_top', oxygen_storage_tank_top), ('oxygen_storage_tank_bottom', oxygen_storage_tank_bottom)] + \
    [(f'large_oxygen_storage_tank_side_{n}', (lambda n=n: _large_tank_side(n))) for n in range(5)] + [
    ('large_oxygen_storage_tank_top', large_oxygen_storage_tank_top),
    ('large_oxygen_storage_tank_bottom', large_oxygen_storage_tank_bottom),
    ('oxygen_distributor_front', oxygen_distributor_front), ('oxygen_distributor_front_on', oxygen_distributor_front_on),
    ('oxygen_distributor_side', oxygen_distributor_side), ('oxygen_distributor_top', oxygen_distributor_top),
    ('oxygen_refill_station_front', oxygen_refill_station_front),
    ('oxygen_refill_station_front_on', oxygen_refill_station_front_on),
    ('oxygen_refill_station_side', oxygen_refill_station_side), ('oxygen_refill_station_top', oxygen_refill_station_top),
]

ITEM_TEX = [
    ('oxygen_pipe', oxygen_pipe_item), ('suit_life_support', suit_life_support), ('oxygen_candle', oxygen_candle),
    ('upgrade_oxygen_tanks', upgrade_oxygen_tanks),
]

RENDERS = [
    ('pipe (single)', 'oxygen_pipe_core'), ('O2 tank 0/4', 'oxygen_storage_tank_0'),
    ('O2 tank 2/4', 'oxygen_storage_tank_2'), ('O2 tank 4/4', 'oxygen_storage_tank_4'),
    ('large tank 0/4', 'large_oxygen_storage_tank_0'), ('large tank 2/4', 'large_oxygen_storage_tank_2'),
    ('large tank 4/4', 'large_oxygen_storage_tank_4'), ('distributor', 'oxygen_distributor'),
    ('distributor on', 'oxygen_distributor_on'), ('refill station', 'oxygen_refill_station'),
    ('refill station on', 'oxygen_refill_station_on'),
]

PIPE_SHOTS = [   # multipart previews: (label, connected sides)
    ('pipe straight (N-S)', ('north', 'south')), ('pipe elbow (N-E)', ('north', 'east')),
    ('pipe tee + riser', ('north', 'south', 'east', 'up')), ('pipe vertical', ('up', 'down')),
    ('pipe cross (all 6)', ('north', 'east', 'south', 'west', 'up', 'down')),
]

# existing family members rendered from their shipped JSON/PNGs, for side-by-side comparison
NEIGHBOURS = [('oxygen generator', 'oxygen_generator'), ('O2 gen. on', 'oxygen_generator_on'),
              ('fuel tank 3/4', 'fuel_storage_tank_3'), ('battery bank', 'battery_bank'),
              ('water extractor', 'water_extractor')]


# ============================================================================================ contact sheet

# blockstate rotations expressed as element rotations so the review renderer can assemble a multipart pipe
_ROT = {'north': None, 'east': ('y', -90), 'south': ('y', 180), 'west': ('y', 90), 'up': ('x', 90), 'down': ('x', -90)}


def pipe_preview(dirs):
    els = [json.loads(json.dumps(e)) for e in MODELS['oxygen_pipe_core']['elements']]
    for d in dirs:
        e = json.loads(json.dumps(MODELS['oxygen_pipe_arm']['elements'][0]))
        r = _ROT[d]
        if r:
            e['rotation'] = {'origin': [8, 8, 8], 'axis': r[0], 'angle': r[1]}
        els.append(e)
    return {'parent': 'minecraft:block/block', 'textures': MODELS['oxygen_pipe_core']['textures'], 'elements': els}


def load_existing(name):
    with open(os.path.join(ASSETS, 'models/block', name + '.json')) as f:
        m = json.load(f)
    imgs = {}
    for r in m['textures'].values():
        n = r.split('/')[-1]
        imgs[n] = Image.open(os.path.join(TEX, 'block', n + '.png')).convert('RGBA')
    return m, imgs


def contact_sheet(blocks, items, renders, pipes, neighbours, line):
    font = ImageFont.load_default()
    BG, INK, INK_DIM = g1.BG, g1.INK, g1.INK_DIM
    cols, cell_w, cell_h = 6, 236, 156
    entries = [('block', n, im) for n, im in blocks] + [('item', n, im) for n, im in items]
    rows = (len(entries) + cols - 1) // cols
    r_cols, r_cell_w = 6, 200

    def band_h(rs):
        return ((len(rs) + r_cols - 1) // r_cols) * (max(im.height for _, im in rs) + 26)
    W_ = max(cols * cell_w, r_cols * r_cell_w, line.width) + 20
    H_ = 40 + rows * cell_h + 30 + band_h(renders) + 30 + band_h(pipes) + 30 + band_h(neighbours) + 30 + \
        line.height + 30
    sheet = Image.new('RGBA', (W_, H_), BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 4 contact sheet (oxygen infrastructure) - every texture at 8x with 1x/2x '
                     'inventory slots and a 3x3 tiling, model renders, pipe junctions and the oxygen family next to '
                     'existing machines', fill=INK, font=font)
    y0 = 40
    for k, (kind, name, im) in enumerate(entries):
        x = 10 + (k % cols) * cell_w
        y = y0 + (k // cols) * cell_h
        sheet.alpha_composite(g1.checker(128, 128), (x, y + 14))
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y + 14))
        d.text((x, y), f'{kind}/{name}', fill=INK if kind == 'item' else (170, 205, 220, 255), font=font)
        sx = x + 134
        sheet.alpha_composite(g1.slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        sheet.alpha_composite(dark, (sx + 22, y + 14))
        sheet.alpha_composite(g1.slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 12, y + 54))
        if kind == 'block':
            tile = Image.new('RGBA', (48, 48), (16, 18, 22, 255))
            for a in range(3):
                for b in range(3):
                    tile.alpha_composite(im, (a * 16, b * 16))
            sheet.alpha_composite(tile, (sx + 46, y + 54))
    y0 += rows * cell_h + 10

    def band(title, rs, y0):
        d.text((10, y0), title, fill=INK, font=font)
        rh = max(im.height for _, im in rs) + 26
        for k, (lbl, im) in enumerate(rs):
            x = 10 + (k % r_cols) * r_cell_w
            y = y0 + 18 + (k // r_cols) * rh
            sheet.alpha_composite(im, (x + (r_cell_w - 10 - im.width) // 2, y + (rh - 26 - im.height)))
            d.text((x, y + rh - 22), lbl, fill=INK_DIM, font=font)
        return y0 + 18 + ((len(rs) + r_cols - 1) // r_cols) * rh + 10

    y0 = band('Block models (software render of the generated JSON; front = north, seen from the north-east)',
              renders, y0)
    y0 = band('Oxygen pipe as the multipart blockstate assembles it (core + rotated arms)', pipes, y0)
    y0 = band('Existing machines for comparison (rendered from the shipped models)', neighbours, y0)
    d.text((10, y0), 'In a row: oxygen generator - pipe - small O2 tank - pipe - large O2 tank - pipe - distributor - '
                     'refill station, next to a fuel tank and a power cable (front faces, 4x)', fill=INK, font=font)
    sheet.alpha_composite(line, (10, y0 + 18))
    return sheet


def lineup(images):
    """Front faces in a row at 4x (a quick flat check of how the oxygen family sits next to existing blocks)."""
    names = ['oxygen_generator_front_on', None, 'oxygen_storage_tank_side_3', None, 'large_oxygen_storage_tank_side_4',
             None, 'oxygen_distributor_front_on', 'oxygen_refill_station_front_on', 'fuel_storage_tank_side_3',
             'power_cable_strip']
    out = Image.new('RGBA', (16 * len(names), 16), (16, 18, 22, 255))
    pipe = images['oxygen_pipe']
    for k, n in enumerate(names):
        if n is None:                                    # pipe run passing through the gap, seen from the side
            strip = Image.new('RGBA', (16, 16), (16, 18, 22, 255))
            body = pipe.crop((0, 0, 5, 6))
            coreim = pipe.crop((6, 6, 12, 12))
            strip.alpha_composite(body, (0, 5)); strip.alpha_composite(coreim, (5, 5))
            strip.alpha_composite(body, (11, 5))
            out.alpha_composite(strip, (16 * k, 0))
        elif n == 'power_cable_strip':
            cab = Image.open(os.path.join(TEX, 'block', 'power_cable.png')).convert('RGBA').crop((0, 5, 16, 11))
            strip = Image.new('RGBA', (16, 16), (16, 18, 22, 255))
            strip.alpha_composite(cab, (0, 5))
            out.alpha_composite(strip, (16 * k, 0))
        else:
            im = images.get(n)
            if im is None:
                im = Image.open(os.path.join(TEX, 'block', n + '.png')).convert('RGBA')
            out.alpha_composite(im, (16 * k, 0))
    return out.resize((out.width * 4, out.height * 4), Image.NEAREST)


# ============================================================================================ output

def save(c, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    items = [(n, save(fn(), 'item', n)) for n, fn in ITEM_TEX]
    for n, im in blocks:
        alphas = {px[3] for px in im.get_flattened_data()}
        if alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    for n, im in items:
        cols = {px for px in im.get_flattened_data() if px[3]}
        if len(cols) > 20:
            print(f'  note item/{n}: {len(cols)} colours')

    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    for item, m in ITEM_MODELS.items():
        write_json(os.path.join(ASSETS, 'models/item', item + '.json'), m)
    for problem in check_models():
        print('  CHECK', problem)

    images = dict(blocks)
    renders = [(lbl, render_model(MODELS[m], images)) for lbl, m in RENDERS]
    pipes = [(lbl, render_model(pipe_preview(dirs), images)) for lbl, dirs in PIPE_SHOTS]
    neighbours = []
    for lbl, name in NEIGHBOURS:
        m, imgs = load_existing(name)
        neighbours.append((lbl, render_model(m, imgs)))
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(blocks, items, renders, pipes, neighbours, lineup(images))
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage4.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, {len(MODELS)} block models, {len(STATES)} '
          f'blockstates, {len(ITEM_MODELS)} item models, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
