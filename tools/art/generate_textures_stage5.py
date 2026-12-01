#!/usr/bin/env python3
"""Starhaven Stage 5 art. Checkpoint 5A (planetary power and industry): the four environment-powered generators,
the four industry machines and the five new materials. Checkpoint 5B: the landing-pad blocks (deck plate, approach
marking, landing light), the orbital survey scanner and the ion drive ship upgrade. Capstones (5C): the deep-space
relay, the interstellar navigation array and the interstellar drive upgrade. Also the habitat elevator pad and the
space ration. 16x16 textures and a review
contact sheet (the Condor dropship model lives in generate_ship_textures.py).

Run:  python3 tools/art/generate_textures_stage5.py      (the one entry point for this art)

Writes
  * src/main/resources/assets/starhaven/textures/block/<machine>_{front,front_on,side,top}.png
  * src/main/resources/assets/starhaven/textures/item/<material>.png
  * docs/art/contact_sheet_stage5.png   (every face at 8x, model renders off/on, a line-up next to the Stage 3 and
    Stage 4 machines, then every item at 8x with inventory-slot previews and a family check)

Models, blockstates and lang are written by the gameplay code, not here; the texture names follow
docs/art/stage5_texture_spec.md. Machine blocks use ``minecraft:block/orientable`` with a lit ``_front_on``, exactly
like the asteroid drill (Stage 4).

Same art direction and toolkit as the earlier generators (palettes and helpers are imported): light from the
top-left; every pixel placed by hand (``rows16``/``grid`` rows), by a hand-placed list of features, or by a
deliberate geometric rule (a circle, a blade angle). No random noise and no recolours. Each machine has one material
identity, so the eight read apart at a glance:

  vent generator         deep teal-graphite pressure housing, meshed heat-exchanger port, orange heat
  geothermal generator   pale tan ceramic tiles in a dark iron frame, turbine window, red-hot temperature bar
  wind turbine           teal nacelle, three white blades on a graphite hub, red beacon on top
  geyser tap             curved white enamel with cryo-blue bands, pressure dial and valve wheel, funnel intake
  arc furnace            graphite body, white enamel top frame, copper bus bars, violet-white arc over a melt
  regolith processor     white enamel with a grey regolith hopper, O2 display and teal oxygen line
  atmospheric collector  warm umber housing, amber filter cartridges, swept intake fan, amber condensate tank
  cryo condenser         frosted ice-blue casing, coiled wire behind a frosted window that glows icy cyan
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, grid, COPPER, VIOLET, CRYO, ICE, PV, GOLD,  # noqa: E402
                      SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_GREEN, SH_RED, SH_TITAN,
                      SH_REGO, SH_ROCK)
import generate_textures as g1  # noqa: E402
import generate_textures_stage4_worlds as g4  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW, _panel  # noqa: E402
from generate_textures_stage2 import rows16, circle, render_model  # noqa: E402

TEX = g1.TEX
DOC_DIR = g1.DOC_DIR

W, G, T, O, N, CY = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN
AMB, CORE, K = g4.AMB, g4.CORE, g4.K


def ramp(*hs):
    return [hexc(h) for h in hs]


# ============================================================================================ palettes
# Ramps: [outline/darkest, dark, mid, light, highlight]. One job per ramp.
PT = ramp('071413', '0d2322', '143533', '1f4a46', '356c66')     # deep teal pressure paint (vent generator)
CER = ramp('6f6556', '9a8e7b', 'bfb4a0', 'd9d0bd', 'efe9dc')    # pale heat-resistant ceramic tiles (geothermal)
IRON = ramp('100d0b', '211c19', '322b27', '463d37', '62574f')   # dark cast iron frame (geothermal)
HOT = ramp('4a0e08', '9a2412', 'd8461c', 'f58a2c', 'ffd27a')    # red-orange furnace glow (turbine window)
BRN = ramp('1c130c', '35261a', '4e3926', '6b5136', '8e714f')    # warm umber paint (atmospheric collector)
ALLOY = ramp('4a2a18', '8a5636', 'c4875a', 'e8cdb8', 'fbf5f0')  # copper-silver conductive alloy
POLY = ramp('4a1f02', 'a04f0a', 'e08a1c', 'f7b548', 'ffe6a8')   # translucent amber polymer
ARC = hexc('f4efff')                                            # arc core (violet-white)
SHEEN = hexc('b39ce6')                                          # iridium violet sheen in the alloy
FROST = hexc('f4fbff')                                          # frost crystals
SILVER = ramp('2a3038', '6b7682', 'a9b4bf', 'd6dee5', 'ffffff')  # bare silver wire / grid


def casing(c, R, fill=2):
    """Full face in one paint: fill, a lit top/left edge and a shadowed bottom/right edge (the machine edge)."""
    c.rect(0, 0, 15, 15, R[fill])
    c.hline(0, 15, 0, R[min(4, fill + 2)])
    c.vline(0, 0, 15, R[min(4, fill + 2)])
    c.hline(1, 15, 15, R[0])
    c.vline(15, 1, 15, R[0])
    return c


def lit3(L, M, D):
    """Ring/circle shader: lit on the upper-left arc, dark on the lower-right."""
    return lambda x, y, d, s: L if s > 1.2 else (D if s < -1.2 else M)


def bolt(c, x, y, R):
    c.px(x, y, R[4])
    c.px(x + 1, y + 1, R[0])


# ============================================================================================ generators

# -- vent generator (Europa sea floor) ------------------------------------------------------------------------------

def _vent_front(on):
    """Vent generator front: a deep teal pressure housing with a big round heat-exchanger port - a graphite collar,
    a heat ring and a crosshatched mesh over the dark exchanger - a small round gauge top right and a bolted band
    down the right edge. Running: the ring and the mesh holes glow warm orange and the gauge lights up."""
    c = casing(Canvas(), PT)
    cx, cy = 6.5, 8.0
    circle(c, cx, cy, 4.1, 5.2, lit3(G[4], G[3], G[1]))                         # graphite collar
    circle(c, cx, cy, 3.2, 4.1, (lambda x, y, d, s: CORE[3] if s > 1 else (CORE[1] if s < -1.5 else CORE[2]))
           if on else lit3(G[1], G[0], G[0]))                                   # heat ring

    def mesh(x, y, d, s):
        if x % 2 == 0 or y % 2 == 0:                                            # wires
            return G[4] if s > 2 else (G[3] if s > -1 else G[2])
        if on:
            return CORE[2] if d < 1.6 else (CORE[1] if d < 2.6 else CORE[0])
        return G[0]
    circle(c, cx, cy, -1, 3.2, mesh)
    # gauge (x11..14, y1..4)
    face = (CORE[3], CORE[4]) if on else (CY[1], CY[2])
    grid(c, ['.33.',
             '3ab1',
             '3bb1',
             '.11.'], {'3': G[3], '1': G[1], 'a': face[1], 'b': face[0]}, 11, 1)
    if on:                                                                       # needle: high (hot) or low
        c.px(13, 2, G[0])
    else:
        c.px(12, 3, G[0])
    # bolted band down the right edge
    for y in range(6, 15):
        c.px(12, y, G[3]); c.px(13, y, G[2]); c.px(14, y, G[1])
    for y in (7, 10, 13):
        c.px(12, y, G[4]); c.px(13, y, G[0])
    # teal stencil mark lower left
    c.hline(1, 3, 14, PT[3])
    return c


def vent_generator_front():
    return _vent_front(False)


def vent_generator_front_on():
    return _vent_front(True)


def vent_generator_side():
    """Side: ribbed pressure casing (vertical ribs: lit rib, mid, dark groove) crossed by two graphite bands bolted
    at regular steps."""
    c = casing(Canvas(), PT)
    for x in range(1, 15):
        col = (PT[4], PT[2], PT[0])[(x - 1) % 3]
        c.vline(x, 1, 14, col)
    for y0 in (3, 10):
        c.hline(1, 14, y0, G[3]); c.hline(1, 14, y0 + 1, G[2]); c.hline(1, 14, y0 + 2, G[0])
        for x in (2, 6, 10, 13):
            c.px(x, y0 + 1, G[4]); c.px(x, y0 + 2, G[1])
    c.hline(1, 14, 1, PT[3])
    return c


def vent_generator_top():
    """Top: an intake grille - graphite frame, five deep slots with lit bar lips - where the heat below shimmers:
    each slot glows orange hottest at its centre, the hot spot stepping left and right from slot to slot."""
    c = casing(Canvas(), PT)
    c.rect(2, 2, 13, 13, G[2])
    c.hline(2, 13, 2, G[3]); c.vline(2, 2, 13, G[3]); c.hline(2, 13, 13, G[0]); c.vline(13, 3, 13, G[0])
    shifts = (0, 1, 0, -1, 0)
    for k, y in enumerate((4, 6, 8, 10, 12)):
        c.hline(3, 12, y - 1, G[3])                                             # bar lip above each slot
        mid = 7.5 + shifts[k]
        for x in range(3, 13):
            t = abs(x - mid)
            col = CORE[3] if t < 1 else (CORE[2] if t < 2.5 else (CORE[1] if t < 4 else CORE[0]))
            c.px(x, y, col)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, G[3])
    return c


# -- geothermal generator (Venus lava tap) --------------------------------------------------------------------------

def _tiles(c, x0, y0, x1, y1):
    """Pale ceramic tiles in courses of four rows (lit top row, two body rows, a mortar line), 7-wide tiles with
    their joints staggered by half a tile; the pixel left of each joint is shaded, the one right of it lit."""
    for y in range(y0, y1 + 1):
        course, row = divmod(y - 1, 4)
        for x in range(x0, x1 + 1):
            j = (x - 1 + (3 if course % 2 else 0)) % 7
            if row == 3 or j == 6:
                col = CER[1]
            elif j == 5:
                col = CER[2]
            elif row == 0 or j == 0:
                col = CER[4]
            else:
                col = CER[3]
            c.px(x, y, col)


def _iron_frame(c):
    c.hline(0, 15, 0, IRON[4]); c.vline(0, 0, 15, IRON[4])
    c.hline(1, 15, 15, IRON[0]); c.vline(15, 1, 15, IRON[0])


def _geo_front(on):
    """Geothermal generator front: pale ceramic tiles in a dark iron frame; a round turbine window (iron bezel,
    four dark blades round a hub) and a temperature bar in an iron bezel on the right. Running: the window glows
    orange-red behind the blades and the bar fills red to orange."""
    c = Canvas()
    _tiles(c, 1, 1, 14, 14)
    _iron_frame(c)
    cx, cy = 5.5, 6.5
    circle(c, cx, cy, 3.3, 4.6, lit3(IRON[4], IRON[3], IRON[1]))

    def window(x, y, d, s):
        ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        blade = int((ang + 15) // 45) % 2 == 0
        if d < 1.0:
            return IRON[3]
        if on:
            if blade:
                return IRON[1]
            return HOT[4] if d < 1.9 else (HOT[3] if d < 2.6 else HOT[2])
        return (IRON[3] if s > 0 else IRON[2]) if blade else IRON[0]
    circle(c, cx, cy, -1, 3.3, window)
    # temperature bar: iron bezel x11..13, y1..13, fill x12 y2..12
    for y in range(1, 14):
        c.px(11, y, IRON[3]); c.px(12, y, IRON[1]); c.px(13, y, IRON[1])
    c.hline(11, 13, 1, IRON[3]); c.hline(11, 13, 13, IRON[0])
    for y in range(2, 13):
        if on:
            col = HOT[1] if y > 10 else (HOT[2] if y > 7 else (HOT[3] if y > 4 else (HOT[4] if y > 3 else IRON[0])))
            c.px(12, y, col)
        else:
            c.px(12, y, HOT[0] if y > 10 else IRON[0])
    for y in (3, 6, 9):                                                          # scale ticks
        c.px(14, y, IRON[2])
    # iron data plate under the window
    c.hline(2, 9, 12, IRON[3]); c.hline(2, 9, 13, IRON[1])
    c.px(3, 12, CER[4] if not on else HOT[3]); c.px(8, 12, CER[2])
    return c


def geothermal_generator_front():
    return _geo_front(False)


def geothermal_generator_front_on():
    return _geo_front(True)


def geothermal_generator_side():
    """Side: a bank of dark iron heat fins (lit tips, black gaps) between ceramic tile courses; the fin roots near
    the hot core carry a straw temper tint."""
    c = Canvas()
    _tiles(c, 1, 1, 14, 14)
    _iron_frame(c)
    c.hline(1, 14, 4, IRON[0])
    for y in range(5, 12):
        for x in range(1, 15):
            if x % 2:
                col = IRON[4] if y == 5 else IRON[3] if x % 4 == 1 else IRON[2]
                if y == 11:
                    col = hexc('7a5e38')
            else:
                col = IRON[0]
            c.px(x, y, col)
    c.hline(1, 14, 12, IRON[1])
    return c


def geothermal_generator_top():
    """Top: ceramic tiles in the iron frame with two round exhaust stacks (lit iron collar, black throat, a soot
    ring on the tiles) and a short vent-slot row."""
    c = Canvas()
    _tiles(c, 1, 1, 14, 14)
    _iron_frame(c)
    for cx, cy in ((4.5, 4.5), (10.5, 10.0)):
        circle(c, cx, cy, 2.6, 3.3, lambda x, y, d, s: CER[1])
        circle(c, cx, cy, 1.4, 2.6, lit3(IRON[4], IRON[3], IRON[1]))
        circle(c, cx, cy, -1, 1.4, lambda x, y, d, s: IRON[0])
    for x in (10, 12, 14):
        c.px(x - 1, 3, IRON[0]); c.px(x - 1, 4, IRON[2])
    for x in (2, 4, 6):
        c.px(x, 11, IRON[0]); c.px(x, 12, IRON[2])
    return c


# -- wind turbine ---------------------------------------------------------------------------------------------------

def _turbine_front(on):
    """Wind turbine front: a teal nacelle face with a darker rotor recess, three white blades and a graphite hub with
    a lit spinner; a status lamp bottom right (green when generating; the blades are drawn still)."""
    c = casing(Canvas(), T)
    circle(c, 7.5, 7.5, 6.0, 7.0, lit3(T[1], T[1], T[3]))                      # recess rim (lit on the far side)
    circle(c, 7.5, 7.5, -1, 6.0, lambda x, y, d, s: T[1])
    grid(c, ['................',
             '.......L........',
             '.......HM.......',
             '.......HM.......',
             '.......HL.......',
             '......HLM.......',
             '.......43.......',
             '.....H4J32L.....',
             '...HHL3221MLL...',
             '.HHLD..11..DMLL.',
             '.LD..........DM.'], {'H': W[4], 'L': W[3], 'M': W[2], 'D': W[1], 'J': SH_TITAN[4],
                                                 '4': G[4], '3': G[3], '2': G[2], '1': G[1]})
    for x, y in ((8, 1), (9, 4), (9, 5), (3, 10), (12, 10), (5, 9), (10, 9)):   # blade shadows on the recess
        c.px(x, y, T[0])
    lamp = (SH_GREEN[4], SH_GREEN[2]) if on else (G[2], G[0])
    c.px(13, 13, lamp[0]); c.px(14, 13, lamp[1]); c.px(13, 14, lamp[1]); c.px(14, 14, T[0])
    return c


def wind_turbine_front():
    return _turbine_front(False)


def wind_turbine_front_on():
    return _turbine_front(True)


def wind_turbine_side():
    """Side: the nacelle in profile - teal casing with a white stripe along the bottom, a panel seam, a graphite
    cooling vent near the nose and a swept white tail vane with an orange tip at the rear."""
    c = rows16([
        'UUUUUUUUUUUUUUUu',
        'UTTTTTTTTTTTTTT%',
        'UTTTTTTTTTHLMTT%',
        'UTTTTTtuTTHHLMT%',
        'UT03333tuTTHLMD%',
        'UT00000tuTTHLLD%',
        'UT03333tuTTHLLD%',
        'UT00000tuTTTHLD%',
        'UT03333tuTTTHLD%',
        'UT00000tuTTTTHD%',
        'UTTTTTTtuTTTTTT%',
        'ULLLLLLLLLLLLLL%',
        'UHHHHHHHHHHHHHH%',
        'UDDDDDDDDDDDDDD%',
        'UTTTTTTtuTTTTTT%',
        'u%%%%%%%%%%%%%%%',
    ])
    c.px(11, 2, O[3]); c.px(12, 2, O[2]); c.px(13, 2, O[1])
    c.px(11, 3, O[2])
    return c


def wind_turbine_top():
    """Top: the nacelle roof - teal with a white walkway stripe, a hatch outline, handrail stanchions and a red
    aviation beacon dome at the rear."""
    c = casing(Canvas(), T)
    c.rect(6, 1, 9, 14, W[3]); c.vline(6, 1, 14, W[4]); c.vline(9, 1, 14, W[2])
    grid(c, ['tttt', 't..u', 't..u', 'uuuu'], {'t': T[0], 'u': T[3]}, 6, 9)
    c.rect(7, 10, 8, 11, W[2])
    for y in (2, 5, 8, 11, 14):
        c.px(3, y, G[3]); c.px(12, y, G[3])
    circle(c, 7.5, 3.5, -1, 2.0, lambda x, y, d, s: SH_RED[4] if s > 1.5 else (SH_RED[1] if s < -1.5 else SH_RED[2]))
    c.px(7, 3, SH_RED[3])
    c.px(6, 2, hexc('ffffff'))
    return c


# -- geyser tap (Enceladus) -----------------------------------------------------------------------------------------

def _curved(c, y0, y1, R):
    for y in range(y0, y1 + 1):
        c.cyl_row(0, 15, y, R, 0.25)


def _geyser_front(on):
    """Geyser tap front: a curved white enamel body (lit left, shaded right) with cryo-blue bands top and bottom; a
    round pressure dial (dark bezel, white face, green and red zones) at the upper left, a cryo line along the
    bottom carrying a blue valve wheel with four spokes, and a frost lamp at the upper right. Running: the needle
    swings into the green, frost-blue light rings the dial and the lamp glows."""
    c = Canvas()
    _curved(c, 0, 15, W)
    _curved(c, 0, 1, CRYO)
    _curved(c, 14, 15, CRYO)
    cx, cy = 5.5, 5.5
    if on:
        circle(c, cx, cy, 3.6, 4.4, lambda x, y, d, s: CRYO[4] if s > -1 else CRYO[3])
    circle(c, cx, cy, 2.7, 3.6, lit3(G[3], G[2], G[0]))
    circle(c, cx, cy, -1, 2.7, lambda x, y, d, s: W[4] if s > -1 else W[3])
    c.px(6, 3, SH_GREEN[2]); c.px(7, 4, SH_GREEN[2])                             # green zone
    c.px(8, 5, SH_RED[2]); c.px(8, 6, SH_RED[2])                                 # red zone
    c.px(5, 5, G[0])                                                             # pivot
    if on:
        c.px(6, 4, G[1])
    else:
        c.px(4, 6, G[1])
    for x in range(1, 15):                                                       # cryo line y10..12
        c.px(x, 10, CRYO[3]); c.px(x, 11, CRYO[2]); c.px(x, 12, CRYO[1])
    for x in (2, 6):                                                             # line clamps
        c.vline(x, 10, 12, G[3]); c.px(x, 12, G[1])
    grid(c, ['.abbc.',
             'a.ss.c',
             'bsHhsc',
             'bshgsc',
             'a.ss.c',
             '.bccc.'], {'a': CRYO[4], 'b': CRYO[3], 'c': CRYO[1], 's': G[3], 'H': G[4], 'h': G[2], 'g': G[1]},
         8, 8)
    lamp = (FROST, CRYO[4], CRYO[3]) if on else (G[3], G[2], G[1])
    grid(c, ['.33.', '3ab1', '3bc1', '.11.'], {'a': lamp[0], 'b': lamp[1], 'c': lamp[2], '3': G[3], '1': G[1]},
         10, 2)
    return c


def geyser_tap_front():
    return _geyser_front(False)


def geyser_tap_front_on():
    return _geyser_front(True)


def geyser_tap_side():
    """Side: three vertical cryo pipes (lit, mid, shade) on white enamel, held by two graphite clamp bands, with
    frost crystals grown at the clamps and the pipe feet."""
    c = Canvas(fill=W[3])
    _panel(c)
    for x0 in (2, 6, 10):
        for y in range(1, 15):
            c.px(x0, y, CRYO[3]); c.px(x0 + 1, y, CRYO[2]); c.px(x0 + 2, y, CRYO[1])
        c.px(x0 + 3, 1, W[2])
        for y in range(1, 15):
            if c.get(x0 + 3, y) == W[3]:
                c.px(x0 + 3, y, W[2])
    for y in (4, 10):
        c.hline(1, 14, y, G[3]); c.hline(1, 14, y + 1, G[1])
        for x in (4, 8, 12):
            c.px(x, y, G[4])
    frost = [(1, 6), (2, 6), (5, 6), (9, 6), (6, 7), (13, 6), (14, 7),
             (1, 12), (2, 13), (3, 12), (5, 13), (6, 12), (9, 13), (10, 12), (13, 13), (14, 12),
             (2, 14), (6, 14), (10, 14), (13, 14)]
    for x, y in frost:
        c.px(x, y, FROST if (x + y) % 2 else ICE[3])
    return c


def geyser_tap_top():
    """Top: a wide funnel intake - white rim, cryo-blue lip, stepped white walls shading down into a graphite throat
    with a dark centre ring - on white enamel with four corner screws."""
    c = Canvas(fill=W[3])
    _panel(c)
    cx = cy = 7.5
    circle(c, cx, cy, 6.2, 7.2, lit3(W[4], W[3], W[1]))
    circle(c, cx, cy, 5.2, 6.2, lit3(CRYO[3], CRYO[2], CRYO[1]))
    circle(c, cx, cy, 3.9, 5.2, lit3(W[1], W[2], W[4]))                         # inner wall: lit on the far side
    circle(c, cx, cy, 2.6, 3.9, lit3(G[2], G[3], G[4]))
    circle(c, cx, cy, 1.5, 2.6, lambda x, y, d, s: G[0])
    circle(c, cx, cy, -1, 1.5, lambda x, y, d, s: G[2])
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, G[3])
    return c


# ============================================================================================ industry machines

# -- arc furnace -----------------------------------------------------------------------------------------------------

def _arc_front(on):
    """Arc furnace front: a white enamel top frame over a graphite body; a recessed crucible window in which two
    graphite electrodes (copper clamp collars) hang down to inward-pointing tips over a ceramic crucible; copper
    bus bars along the bottom. Running: an electric violet-white arc zigzags between the white-hot tips, the window
    fills with violet light and the crucible holds a bright orange melt."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HL4LLLLLLLLLL4LD',
        'DDDDDDDDDDDDDDDK',
        '4111111111111120',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4300000000000020',
        '4ZZZZZZZZZZZZZZ0',
        '4YYYYYYYYYYYYYY0',
        '0000000000000000',
    ], {'Z': COPPER[3], 'Y': COPPER[1]})
    bg = VIOLET[0] if on else hexc('0c0d10')
    c.rect(2, 4, 13, 12, bg)
    if on:
        c.rect(4, 6, 11, 10, VIOLET[1])
        c.rect(5, 7, 10, 9, VIOLET[2])
    melt = (HOT[4], HOT[3], HOT[2]) if on else (G[3], G[2], G[1])
    tip = ARC if on else G[3]
    grid(c, ['..Ee....Ee..',
             '..cC....cC..',
             '..Ee....Ee..',
             '..Ee....Ee..',
             '..Ee....Ee..',
             '...t....t...',
             '..Rmmnnnnr..',
             '...rooooq...',
             '....qqqq....'],
         {'E': G[4], 'e': G[2], 'c': COPPER[3], 'C': COPPER[1], 't': tip, 'R': CERD[4], 'r': CERD[3],
          'q': CERD[1], 'm': melt[0], 'n': melt[1], 'o': melt[2] if on else CERD[2]}, 2, 4)
    if on:
        for x, y in ((6, 8), (7, 9), (8, 8), (9, 9)):
            c.px(x, y, ARC)
        for x, y in ((6, 9), (7, 8), (8, 9), (9, 8)):
            c.px(x, y, VIOLET[4])
        for x, y in ((7, 6), (9, 7), (6, 10)):
            c.px(x, y, VIOLET[3])
    c.px(13, 1, SH_RED[3] if on else G[2])                                       # status lamp in the frame
    for x in (3, 8, 12):                                                         # bus-bar bolts
        c.px(x, 13, COPPER[4]); c.px(x, 14, COPPER[0])
    return c


CERD = g4.CERD


def arc_furnace_front():
    return _arc_front(False)


def arc_furnace_front_on():
    return _arc_front(True)


def arc_furnace_side():
    """Side: the white enamel top frame continues; below it two heavy black cable conduits run along the graphite
    body with copper ferrules, over a yellow-black warning stripe."""
    c = rows16([
        'HHHHHHHHHHHHHHHL',
        'HLLLLLLLLLLLLLLD',
        'DDDDDDDDDDDDDDDK',
        '4222222222222220',
        '4444444444444440',
        '4333333333333330',
        '4111111111111110',
        '4000000000000000',
        '4222222222222220',
        '4444444444444440',
        '4333333333333330',
        '4111111111111110',
        '4000000000000000',
        '4..............0',
        '4..............0',
        '0000000000000000',
    ])
    for row in (4, 9):                                                           # copper ferrules on the cables
        for x in (3, 10):
            grid(c, ['ZZ', 'ZY', 'YY', 'Y^'], {'Z': COPPER[4], 'Y': COPPER[2], '^': COPPER[1]}, x, row)
            c.px(x + 2, row + 1, COPPER[1])
    g4._hazard(c, 1, 14, 13, 14)
    c.px(1, 1, G[3]); c.px(14, 1, G[3])
    return c


def arc_furnace_top():
    """Top: white enamel frame round a graphite plate carrying two thick copper terminals set corner to corner
    (white ceramic insulator collars, lit copper studs with a dark bolt), each with its polarity tick (red +, dark
    -) and a copper strap running off the edge."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 2, 13, 13, G[2])
    c.hline(2, 13, 2, G[1]); c.vline(2, 2, 13, G[1]); c.hline(3, 13, 13, G[3]); c.vline(13, 3, 13, G[3])
    for x in range(8, 14):                                                       # straps to the edges
        c.px(x, 5, COPPER[3]); c.px(x, 6, COPPER[1])
    for x in range(2, 8):
        c.px(x, 10, COPPER[3]); c.px(x, 11, COPPER[1])
    for cx, cy in ((5.5, 5.5), (10.0, 10.0)):
        circle(c, cx, cy, 2.1, 3.1, lit3(W[4], W[2], W[1]))
        circle(c, cx, cy, -1, 2.1, lit3(COPPER[4], COPPER[3], COPPER[1]))
        circle(c, cx, cy, -1, 0.75, lambda x, y, d, s: COPPER[0])
    grid(c, ['.r.', 'rrr', '.r.'], {'r': SH_RED[2]}, 10, 2)                     # +
    c.hline(3, 5, 12, hexc('101216'))                                            # -
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, W[1])
    return c


# -- regolith processor (Moon oxygen from rock) ---------------------------------------------------------------------

REGO = {'r': SH_REGO[4], 'R': SH_REGO[3], 'g': SH_REGO[2], 'G': SH_REGO[1], 'q': SH_ROCK[0]}


def _rego_front(on):
    """Regolith processor front: a white enamel unit whose top half is a graphite hopper mouth (wide lip narrowing
    to a chute) heaped with crushed grey regolith; below it a small O2 display and a teal oxygen lamp. Running: the
    display shows cyan bars and the lamp glows teal."""
    c = Canvas(fill=W[3])
    _panel(c)
    grid(c, ['4333333333333332',
             '.3rRgqrRrgRgq21.',
             '..3gRrRgqRrGq1..',
             '..3qgRgrRgGq.1..',
             '...3GgqRgGq01...',
             '...3qGgGqG.01...',
             '....3G0qG001....',
             '....2111111.....'], dict(REGO, **{'4': G[4], '3': G[3], '2': G[2], '1': G[1], '0': G[0],
                                                '.': None}), 0, 1)
    # hopper side walls (white panel shading under the lip)
    for y in range(2, 9):
        c.px(14, y, W[2])
    c.hline(1, 14, 9, W[2])
    # display x2..9, y10..13
    grid(c, ['33333333',
             '3......1',
             '3......1',
             '11111111'], {'3': G[3], '1': G[1]}, 2, 10)
    c.rect(3, 11, 8, 12, hexc('07131d'))
    if on:
        for x, h in zip(range(4, 8), (1, 2, 2, 1)):
            for k in range(h):
                c.px(x, 12 - k, CY[3] if k == h - 1 else CY[2])
        c.px(3, 11, CY[4])
    else:
        c.px(4, 12, CY[1]); c.px(5, 12, CY[1])
    # teal oxygen lamp x11..13, y10..12
    lamp = (T[4], T[3], T[2]) if on else (G[3], G[2], G[1])
    grid(c, ['.a.', 'abc', '.c.'], {'a': lamp[0], 'b': lamp[1], 'c': lamp[2]}, 11, 10)
    c.px(11, 13, T[1]); c.px(12, 13, T[1]); c.px(13, 13, T[1])
    return c


def regolith_processor_front():
    return _rego_front(False)


def regolith_processor_front_on():
    return _rego_front(True)


def regolith_processor_side():
    """Side: white enamel with a slotted graphite vent at the top left and a teal oxygen line that runs in from the
    edge, through a flange, and bends down out of the bottom."""
    c = Canvas(fill=W[3])
    _panel(c)
    for y in (2, 4, 6):
        c.hline(2, 7, y, G[0]); c.hline(2, 7, y + 1, W[1])
    c.vline(9, 2, 6, W[2]); c.vline(10, 2, 6, W[4])
    for x in range(0, 11):                                                       # horizontal run y9..11
        c.px(x, 9, T[3]); c.px(x, 10, T[2]); c.px(x, 11, T[1])
    for y in range(9, 16):                                                       # down leg x10..12
        c.px(10, y, T[3]); c.px(11, y, T[2]); c.px(12, y, T[1])
    c.px(10, 9, T[4]); c.px(11, 9, T[3]); c.px(12, 9, T[2])
    c.px(12, 10, T[1]); c.px(12, 11, T[1])
    for y in range(8, 13):                                                       # flange
        c.px(4, y, G[3]); c.px(5, y, G[1])
    c.px(10, 13, G[3]); c.px(11, 13, G[2]); c.px(12, 13, G[1])
    c.px(1, 13, T[2]); c.px(2, 13, T[3]); c.px(3, 13, T[2])                       # O2 tag
    return c


def regolith_processor_top():
    """Top: the hopper grille - a graphite grate over a hopper heaped with grey regolith that shows through every
    opening, in the white enamel frame."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(1, 1, 14, 14, G[1])
    heap = ['GgggGgggGggG',
            'gggRgggRgggg',
            'ggRRRgRRRggq',
            'gRRrRRRrRRgg',
            'gRrrrRrrrRgg',
            'qRrrRrrrrRRg',
            'gRRrrrrGrRgg',
            'ggRrrRrrRRgq',
            'gRRRGRRRRggg',
            'ggRgRRgRgggg',
            'qggggggggGgg',
            'GggqggggggGG']
    grid(c, heap, REGO, 2, 2)
    for k in range(2, 14):
        for j in (4, 8, 12):
            c.px(j, k, G[3] if k % 2 else G[2])
            c.px(k, j, G[3])
    c.hline(1, 14, 1, G[0]); c.vline(1, 1, 14, G[0])
    return c


# -- atmospheric collector (Venus / Titan haze chemistry) -----------------------------------------------------------

def _collector_front(on):
    """Atmospheric collector front: a tall warm-umber intake box with a white enamel cap; a 2x2 grid of pleated filter
    cartridges in a graphite frame fills most of the face, a small display and lamp below. Running: the cartridges
    glow amber and the display lights."""
    c = casing(Canvas(), BRN)
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 1, W[2])
    c.vline(0, 0, 15, BRN[4])
    c.rect(2, 2, 13, 11, G[1])
    c.hline(2, 13, 2, G[3]); c.vline(2, 2, 11, G[3])
    c.vline(7, 2, 11, G[2]); c.vline(8, 2, 11, G[0]); c.hline(2, 13, 6, G[2]); c.hline(2, 13, 7, G[0])
    pleat = (AMB[4], AMB[3], AMB[2]) if on else (AMB[2], AMB[1], BRN[1])
    for x0 in (3, 9):
        for y0 in (3, 8):
            for y in range(y0, y0 + 3):
                for x in range(x0, x0 + 4):
                    col = pleat[0] if (x - x0) % 2 == 0 else pleat[1]
                    if y == y0 + 2:
                        col = pleat[2] if (x - x0) % 2 else pleat[1]
                    c.px(x, y, col)
    c.hline(2, 13, 11, G[0])
    # display + lamp
    grid(c, ['33333', '3...1', '11111'], {'3': G[3], '1': G[1]}, 3, 12)
    for x in (4, 5, 6):
        c.px(x, 13, (CY[3] if x < 6 else CY[2]) if on else hexc('07131d'))
    c.px(10, 13, AMB[4] if on else BRN[1]); c.px(11, 13, AMB[3] if on else BRN[0])
    c.px(10, 12, BRN[3]); c.px(12, 13, BRN[3])
    return c


def atmospheric_collector_front():
    return _collector_front(False)


def atmospheric_collector_front_on():
    return _collector_front(True)


def atmospheric_collector_side():
    """Side: a tall condensation tank - graphite-capped glass cylinder, the top part dark haze-tinted glass with a
    highlight streak, the lower half amber condensate with a bright meniscus - with level ticks, on umber paint."""
    c = casing(Canvas(), BRN)
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 1, W[2])
    c.vline(0, 0, 15, BRN[4])
    c.rect(4, 2, 11, 3, G[3]); c.hline(4, 11, 3, G[1]); c.rect(6, 1, 9, 1, G[2])
    c.rect(4, 13, 11, 14, G[2]); c.hline(4, 11, 13, G[3])
    for y in range(4, 13):
        if y < 8:
            c.cyl_row(4, 11, y, [G[0], hexc('1e1a17'), hexc('2b2520'), hexc('3c342c'), hexc('6a5c4c')], 0.25)
        elif y == 8:
            c.cyl_row(4, 11, y, [AMB[2], AMB[3], AMB[4], AMB[4], hexc('fff4d0')], 0.25)
        else:
            c.cyl_row(4, 11, y, AMB, 0.25)
    for y in (5, 8, 11):
        c.px(12, y, W[3])
    c.px(6, 10, AMB[4]); c.px(8, 11, AMB[4])                                    # rising droplets
    c.vline(2, 3, 13, BRN[1]); c.vline(13, 3, 13, BRN[3])
    return c


def atmospheric_collector_top():
    """Top: a large circular intake fan - six swept graphite blades in a lit shroud with an amber hub cap - in umber
    paint with a white enamel cap edge."""
    c = casing(Canvas(), BRN)
    c.hline(0, 15, 0, W[4]); c.hline(0, 15, 1, W[2])
    c.vline(0, 0, 15, BRN[4])
    cx, cy = 7.5, 8.0
    circle(c, cx, cy, 5.6, 6.6, lit3(G[4], G[3], G[1]))

    def fan(x, y, d, s):
        ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        blade = int((ang + d * 14) // 30) % 2 == 0
        if blade:
            return G[3] if s > 0 else G[2]
        return G[0]
    circle(c, cx, cy, 1.6, 5.6, fan)
    circle(c, cx, cy, -1, 1.6, lit3(AMB[4], AMB[3], AMB[1]))
    return c


# -- cryo condenser (cold-world superconductor maker) ---------------------------------------------------------------

def _cryo_front(on):
    """Cryo condenser front: a frosted ice-blue casing with a navy-framed window; inside, a dark wire coil wound round
    a core, frost creeping in from the window corners; a coolant stub row below. Running: the window glows icy cyan
    behind the coil."""
    c = casing(Canvas(), ICE, fill=3)
    c.hline(0, 15, 0, FROST); c.vline(0, 0, 15, ICE[4])
    grid(c, ['.vvvvvvvvvv.',
             'v..........n',
             'v..........n',
             'v..........n',
             'v..........n',
             'v..........n',
             'v..........n',
             'v..........n',
             'v..........n',
             '.nnnnnnnnnn.'], {'v': N[3], 'n': N[1]}, 2, 1)
    for y in range(2, 10):
        for x in range(3, 13):
            if on:
                d = abs(x - 7.5) + abs(y - 5.5) * 0.8
                col = CY[4] if d < 2 else (CY[3] if d < 4.5 else CY[2])
            else:
                col = N[1]
            c.px(x, y, col)
    # coil: three turns of wire round a vertical core, each turn's front arc dipping below its ends
    pal = {'H': G[3] if on else G[4], 'h': G[1] if on else G[3], 'w': G[0] if on else G[2],
           'k': N[1] if on else N[3]}
    grid(c, ['....kk....',
             '.w..kk..w.',
             '..HHhhhh..',
             '.w..kk..w.',
             '..HHhhhh..',
             '.w..kk..w.',
             '..HHhhhh..',
             '....kk....'], pal, 3, 2)
    # frost in the window corners
    for x, y in ((3, 2), (4, 2), (3, 3), (12, 2), (12, 9), (11, 9), (3, 9)):
        c.px(x, y, FROST if (x + y) % 2 else ICE[3])
    # coolant stubs
    for x in (3, 7, 11):
        grid(c, ['ab', 'bc'], {'a': CRYO[3], 'b': CRYO[2], 'c': CRYO[1]}, x, 12)
    c.hline(1, 14, 14, ICE[2])
    return c


def cryo_condenser_front():
    return _cryo_front(False)


def cryo_condenser_front_on():
    return _cryo_front(True)


def cryo_condenser_side():
    """Side: two horizontal coolant pipes (cryo blue, lit top) clamped in navy brackets on the frosted casing, with
    six-point frost crystals grown along them."""
    c = casing(Canvas(), ICE, fill=3)
    c.hline(0, 15, 0, FROST); c.vline(0, 0, 15, ICE[4])
    for y0 in (3, 9):
        for x in range(1, 15):
            c.px(x, y0, CRYO[4]); c.px(x, y0 + 1, CRYO[3]); c.px(x, y0 + 2, CRYO[2]); c.px(x, y0 + 3, CRYO[1])
        for x in (3, 11):
            c.vline(x, y0, y0 + 3, N[3]); c.vline(x + 1, y0, y0 + 3, N[1])
    crystals = [(6, 1), (13, 7), (7, 13), (1, 7)]
    for x, y in crystals:
        grid(c, ['.f.', 'fFf', '.f.'], {'f': ICE[4], 'F': FROST}, x - 1, y - 1)
    for x, y in ((9, 2), (2, 13), (12, 13), (9, 7)):
        c.px(x, y, FROST)
    return c


def cryo_condenser_top():
    """Top: a radiator - vertical titanium fins (lit edge, shaded side, deep gap) in the frosted frame, frost
    settled on the fin tips along the front."""
    c = casing(Canvas(), ICE, fill=3)
    c.hline(0, 15, 0, FROST); c.vline(0, 0, 15, ICE[4])
    for x in range(2, 14):
        k = (x - 2) % 3
        for y in range(2, 14):
            c.px(x, y, (SH_TITAN[4], SH_TITAN[2], N[1])[k])
    c.hline(2, 13, 1, ICE[2]); c.hline(2, 13, 14, ICE[1])
    for x, y in ((2, 2), (3, 2), (5, 2), (8, 2), (9, 3), (11, 2), (2, 3), (5, 3), (11, 3), (12, 2), (8, 13),
                 (2, 13), (11, 13)):
        c.px(x, y, FROST)
    return c


# ============================================================================================ items

def conductive_alloy():
    """Conductive alloy: two long copper-silver bars stacked (the back bar up and to the right), lit top faces, a mid
    front face and a dark end face; a violet iridium sheen on both top faces."""
    return rows16([
        '................',
        '................',
        '................',
        '................',
        '.....444v44443..',
        '....444vV444432.',
        '....3333333333..',
        '..44444v4442221.',
        '.444vV4444431111',
        '.33333333332....',
        '.22222222221....',
        '.22222222221....',
        '.11111111110....',
        '................',
        '................',
        '................',
    ], {'4': ALLOY[4], '3': ALLOY[3], '2': ALLOY[2], '1': ALLOY[1], '0': ALLOY[0], 'v': SHEEN,
        'V': hexc('e6dcff')}, outline=True)


def photovoltaic_wafer():
    """Photovoltaic wafer: a thin dark-blue square with a clearly cut top-right corner, two silver bus lines across a
    fine lighter cell grid, and a pale sky reflection across the upper-left cells."""
    c = rows16([
        '................',
        '................',
        '..nnnnnnnnn.....',
        '..nrrsrgNsNn....',
        '..nrsgNgNsNNn...',
        '..ngsggggsgggn..',
        '..nNsgNgNsNgNn..',
        '..nNsgNgNsNgNn..',
        '..ngsggggsgggn..',
        '..nNsgNgNsNgNn..',
        '..nNsgNgNsNgNn..',
        '..ngsggggsgggn..',
        '..nNsgNgNsNgNn..',
        '..nnnnnnnnnnnn..',
        '................',
        '................',
    ], {'n': PV[0], 'N': PV[2], 'g': PV[3], 'r': blend(PV[3], PV[4], 0.5), 's': SILVER[3]}, outline=True)
    return c


def advanced_polymer():
    """Advanced polymer: a roll of translucent amber film - a tube shaded round from a white specular line to a dark
    underside, its spiral end showing the wound layers - with a pale, see-through sheet unrolled below it (the roll's
    shadow shows through as a darker band, glossy streaks cross it) whose free end curls back into a small roll."""
    return rows16([
        '................',
        '................',
        '..aaa...........',
        '.a343a33333333a.',
        '.a3o2a4ll44444a.',
        '.a323a33333333a.',
        '..aaa222222222a.',
        '....a111111111a.',
        '....aSSSSSSSSSa.',
        '....aSlSSSSSSSa.',
        '....aSSlSSSSSSa.',
        '....aSSSlSSSSSa.',
        '....aSSSSlSSSSa.',
        '...aa444444443aa',
        '...a3222222222o3',
        '....aaaaaaaaaaa.',
    ], {'4': POLY[4], '3': POLY[3], '2': POLY[2], '1': POLY[1], 'o': POLY[0], 'a': POLY[1],
        'S': blend(POLY[3], POLY[4], 0.55), 'l': hexc('fffaee')}, outline=True)


def superconductor():
    """Superconductor: a frosted blue core rod wound with bright silver wire (lit wraps on the left, shaded on the
    right), silver end caps, and tiny four-point frost sparkles beside it."""
    c = rows16([
        '................',
        '.......SS.......',
        '......sjjs......',
        '.....JjjjjS.....',
        '......ciec......',
        '.....JjjjjS.....',
        '......ciec......',
        '.....JjjjjS.....',
        '......ciec......',
        '.....JjjjjS.....',
        '......ciec......',
        '.....JjjjjS.....',
        '......sjjs......',
        '.......SS.......',
        '................',
        '................',
    ], {'S': SILVER[1], 's': SILVER[2], 'j': SILVER[3], 'J': SILVER[4], 'c': CRYO[2], 'i': CRYO[4], 'e': CRYO[3]},
        outline=True)
    for x, y in ((2, 4), (13, 10)):
        c.px(x, y, FROST); c.px(x - 1, y, ICE[3]); c.px(x + 1, y, ICE[3]); c.px(x, y - 1, ICE[3])
        c.px(x, y + 1, ICE[3])
    c.px(12, 3, FROST); c.px(3, 12, FROST)
    return c


def energy_cell():
    """Energy cell: a fat white enamel cylinder (domed top ellipse, lit from the left) with two copper terminals on
    top, a tall cyan charge window in a graphite bezel and a navy foot band."""
    c = Canvas()
    for y in range(4, 14):
        c.cyl_row(3, 12, y, W, 0.28)
    c.hline(4, 11, 3, W[4]); c.hline(5, 10, 2, W[3])
    c.px(4, 3, W[3]); c.px(11, 3, W[2])
    c.hline(4, 11, 4, W[2])
    for x in (5, 9):
        grid(c, ['ab', 'bc'], {'a': COPPER[4], 'b': COPPER[2], 'c': COPPER[1]}, x, 1)
    for y in range(6, 12):
        c.px(6, y, G[3]); c.px(9, y, G[1])
        c.px(7, y, CY[3] if y > 7 else hexc('07131d'))
        c.px(8, y, CY[2] if y > 7 else hexc('07131d'))
    c.hline(6, 9, 5, G[3]); c.hline(6, 9, 12, G[1])
    c.px(7, 8, CY[4])
    for x in range(3, 13):
        c.px(x, 13, N[3] if x < 6 else (N[2] if x < 10 else N[1]))
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ 5B: landing pads, scanner

DECK = ramp('101215', '181b20', '22262c', '2e333a', '3c424a')   # darker graphite deck plate (landing pads)
DECK_TEAL = blend(T[1], DECK[2], 0.55)                           # thin, muted teal edge line
LENS = ramp('1d6e75', '4fc9c8', '9ff0ea', 'd9fffb', 'ffffff')    # teal-white landing lamp lens


def _deck():
    """Landing-pad deck plate (tiles seamlessly): a dark seam on the top and left edges, a thin muted teal line just
    inside it, and an anti-slip tread of short raised dashes in a 4-pixel grid, alternating / and \\ (each dash lit
    at its upper end, a shadow pixel under its lower end). Seams only on two edges, so a field shows one line per
    block joint."""
    c = Canvas(fill=DECK[2])
    c.hline(0, 15, 0, DECK[0]); c.vline(0, 0, 15, DECK[0])
    c.hline(1, 15, 1, DECK_TEAL); c.vline(1, 1, 15, DECK_TEAL)
    for gy in range(4):
        for gx in range(4):
            x0, y0 = 2 + gx * 4, 2 + gy * 4
            if (gx + gy) % 2 == 0:            # '/'
                c.px(x0 + 1, y0, DECK[4]); c.px(x0, y0 + 1, DECK[3]); c.px(x0 + 1, y0 + 1, DECK[1])
            else:                             # '\'
                c.px(x0, y0, DECK[4]); c.px(x0 + 1, y0 + 1, DECK[3]); c.px(x0, y0 + 1, DECK[1])
    return c


def landing_pad():
    return _deck()


def landing_pad_marking():
    """Landing-pad marking: the deck plate carrying one bold chevron that points north (up): a white band with a teal
    core stripe and a dark keyline on both edges, its arms running out to the block's sides so a column of these
    blocks draws an approach arrow."""
    c = _deck()
    for y in range(16):
        for x in range(16):
            o = y - (1.0 + abs(x - 7.5) * 0.95)
            if -1.0 <= o < 0 or 5.0 <= o < 6.0:
                c.px(x, y, DECK[0])
            elif 0 <= o < 1.6:
                c.px(x, y, W[4])
            elif 1.6 <= o < 3.0:
                c.px(x, y, T[2] if o < 2.4 else T[1])
            elif 3.0 <= o < 5.0:
                c.px(x, y, W[3] if o < 4.2 else W[2])
    return c


def landing_light():
    """Landing light: a graphite frame round a recessed well (shadowed on its upper-left inner edge, lit on the
    lower-right), four corner bolts and a round teal-white lens glowing white at its centre, a bright glint top left.
    Always lit."""
    c = casing(Canvas(), G)
    c.rect(2, 2, 13, 13, G[1])
    c.hline(2, 13, 2, G[0]); c.vline(2, 2, 13, G[0]); c.hline(3, 13, 13, G[3]); c.vline(13, 3, 13, G[3])
    circle(c, 7.5, 7.5, 4.6, 5.3, lit3(G[0], G[1], G[3]))              # lens seat (recessed)

    def lens(x, y, d, s):
        return LENS[4] if d < 1.6 else (LENS[3] if d < 2.8 else (LENS[2] if d < 3.8 else LENS[1]))
    circle(c, 7.5, 7.5, -1, 4.6, lens)
    c.px(5, 5, LENS[4]); c.px(6, 4, LENS[3])
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, G[4])
    return c


def _scanner_front(on):
    """Orbital survey scanner front: white enamel with a raised white rim round a graphite bezel and a deep navy
    telescope aperture; a cyan reticle (ring and broken crosshair) floats in the lens and a small readout sits below.
    Running: the reticle and readout light bright cyan, a scan line crosses the lens and a green lamp glows."""
    c = Canvas(fill=W[3])
    _panel(c)
    cx, cy = 7.5, 6.5
    circle(c, cx, cy, 5.0, 6.0, lit3(W[4], W[3], W[1]))
    circle(c, cx, cy, 4.0, 5.0, lit3(G[3], G[2], G[0]))
    circle(c, cx, cy, -1, 4.0, lambda x, y, d, s: N[2] if d < 2.2 and on else (N[1] if d < 3.2 else N[0]))
    ret = (CY[3], CY[4]) if on else (CY[1], CY[2])
    circle(c, cx, cy, 2.2, 2.9, lambda x, y, d, s: ret[0])
    for x in (4, 11):                                                    # crosshair arms outside the ring
        c.px(x, 6, ret[0]); c.px(x, 7, ret[0])
    for y in (3, 10):
        c.px(7, y, ret[0]); c.px(8, y, ret[0])
    for x, y in ((7, 6), (8, 6), (7, 7), (8, 7)):                         # centre dot
        c.px(x, y, ret[1] if (x + y) % 2 else ret[0])
    if on:
        for x in range(4, 12):                                           # scan line across the lens
            if (x - cx) ** 2 + (4 - cy) ** 2 <= 16:
                c.px(x, 4, CY[4] if 5 <= x <= 10 else CY[3])
    else:
        c.px(5, 4, N[3])                                                 # cold lens glint
    grid(c, ['33333333',
             '3......1',
             '11111111'], {'3': G[3], '1': G[1]}, 3, 12)
    for x, h in zip(range(4, 10), (2, 1, 3, 2, 1, 2)):
        c.px(x, 13, (CY[4] if h == 3 else CY[3] if h == 2 else CY[2]) if on else hexc('07131d'))
    if not on:
        c.px(4, 13, CY[1])
    c.px(12, 13, SH_GREEN[3] if on else G[2]); c.px(13, 13, SH_GREEN[1] if on else G[1])
    return c


def survey_scanner_front():
    return _scanner_front(False)


def survey_scanner_front_on():
    return _scanner_front(True)


def survey_scanner_side():
    """Side: white enamel with a recessed bank of graphite cooling fins (lit fin edges over dark gaps) and, below, a
    data port - a graphite socket with gold contacts - from which a navy data cable runs out of the bottom edge."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.hline(2, 13, 2, W[1]); c.vline(2, 2, 10, W[1])
    for y in range(3, 10):
        for x in range(3, 13):
            if y % 2:
                c.px(x, y, G[4] if x < 5 else (G[3] if x < 10 else G[2]))
            else:
                c.px(x, y, G[0])
    c.hline(3, 13, 10, W[4]); c.vline(13, 3, 10, W[4])
    grid(c, ['33333',
             '3gGg1',
             '11111'], {'3': G[3], '1': G[1], 'g': GOLD[3], 'G': GOLD[2]}, 8, 11)
    for y in (14, 15):
        c.px(10, y, N[3]); c.px(11, y, N[2])
    c.hline(2, 5, 12, T[2]); c.hline(2, 4, 13, T[1])
    return c


def survey_scanner_top():
    """Top: a phased-array antenna - a navy panel in the white frame tiled with 4 x 4 small radiating elements (lit
    upper-left edge, dark gaps), each carrying a node; the nodes on two diagonals glow cyan, the rest dim."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.rect(2, 2, 13, 13, N[0])
    c.hline(2, 13, 2, W[1]); c.vline(2, 2, 13, W[1])
    for gy in range(4):
        for gx in range(4):
            x0, y0 = 3 + gx * 3, 3 + gy * 3
            c.px(x0, y0, N[4]); c.px(x0 + 1, y0, N[3]); c.px(x0, y0 + 1, N[3]); c.px(x0 + 1, y0 + 1, N[2])
            lit = gx == gy or gx + gy == 3
            c.px(x0 + 1, y0 + 1, CY[3] if lit else CY[1])
    return c


def upgrade_ion_drive():
    """Ion drive (ship upgrade): a compact ion engine seen three-quarter from the front - a thick graphite ring nozzle
    (lit upper-left, dark lower-right) round a violet-blue ion grid glowing white at its centre, the engine body
    running back to the right wrapped in bright silver superconductor coils, a graphite end cap."""
    c = Canvas()
    for x in range(6, 14):
        for y in range(3, 14):
            t = (y - 3) / 10
            col = G[3] if t < 0.25 else (G[2] if t < 0.7 else G[1])
            if x in (7, 8, 10, 11):                                      # coil bands
                col = SILVER[4] if t < 0.2 else (SILVER[3] if t < 0.55 else (SILVER[2] if t < 0.85 else SILVER[1]))
            c.px(x, y, col)
    for y in range(4, 13):
        c.px(14, y, G[1] if y > 5 else G[2])
    cx, cy, rx, ry = 5.0, 8.0, 4.6, 6.4
    for y in range(16):
        for x in range(16):
            e = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            if e > 1.0:
                continue
            if e > 0.55:
                s = -(x - cx) / rx - (y - cy) / ry
                col = G[4] if s > 0.7 else (G[3] if s > -0.2 else (G[2] if s > -0.8 else G[1]))
            elif e < 0.1:
                col = ARC
            elif e < 0.25:
                col = VIOLET[4]
            elif e < 0.42:
                col = VIOLET[3] if (x + y) % 2 else hexc('8fa4f0')
            else:
                col = hexc('4a62c8') if (x + y) % 2 else VIOLET[2]
            c.px(x, y, col)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def pad_field(images, n=9, scale=3):
    """A 9 x 9 landing pad as seen from above: deck plates, an approach arrow of markings up the middle column and
    landing lights at the corners and edge centres."""
    deck, mark, light = images['landing_pad'], images['landing_pad_marking'], images['landing_light']
    out = Image.new('RGBA', (16 * n, 16 * n))
    for by in range(n):
        for bx in range(n):
            im = deck
            if bx == n // 2 and 1 <= by <= n - 3:
                im = mark
            if bx in (0, n // 2, n - 1) and by in (0, n // 2, n - 1) and (bx, by) != (n // 2, n // 2):
                im = light if not (bx == n // 2 and by < n - 1) else im
            out.alpha_composite(im, (bx * 16, by * 16))
    return out.resize((16 * n * scale, 16 * n * scale), Image.NEAREST)


# ============================================================================================ 5C: capstones

LOCK_AMBER = (AMB[4], AMB[3], AMB[2])        # relay searching
LOCK_TEAL = (T[4], T[3], T[2])               # relay locked
STARS_DIM = [(3, 3), (6, 3), (12, 3), (4, 6), (10, 5), (12, 8), (2, 9), (7, 9)]   # hand-placed star chart
TARGET = (10, 5)                             # the distant star under the reticle
SOL = (3, 8)


def _relay_front(on):
    """Deep-space relay front: a deep navy station housing filled by a white high-gain dish seen face-on - a lit rim
    and a concave bowl shaded the other way round - with four thin graphite struts carrying the feed horn at the
    centre; an alignment readout and a signal-lock lamp below. Idle: the lamp is amber (searching), the
    alignment mark off-centre. Running: the lamp is teal (locked), the mark centred and the feed glows with the beam."""
    c = casing(Canvas(), N)
    cx, cy = 7.5, 6.5
    circle(c, cx, cy, 5.0, 5.9, lit3(W[4], W[3], W[1]))                    # rim
    circle(c, cx, cy, -1, 5.0, lit3(W[2], W[3], W[4]))                     # concave bowl
    for k in (2, 3, 4):                                                    # four thin feed struts (X)
        for sx_, sy_ in ((-1, -1), (1, -1), (-1, 1), (1, 1)):
            x = int(cx + sx_ * (k + 0.5) - (0.5 if sx_ > 0 else -0.5))
            y = int(cy + sy_ * (k + 0.5) - (0.5 if sy_ > 0 else -0.5))
            c.px(x, y, G[3] if sy_ < 0 else G[2])
    if on:
        circle(c, cx, cy, 1.0, 2.0, lambda x, y, d, s: CY[3] if s > 0 else CY[2])   # beam glow round the feed
        grid(c, ['ab', 'bc'], {'a': hexc('ffffff'), 'b': CY[4], 'c': CY[3]}, 7, 6)
    else:
        grid(c, ['ab', 'bc'], {'a': G[4], 'b': G[3], 'c': G[1]}, 7, 6)
    # alignment readout x2..9, y12..14 and the lock lamp
    grid(c, ['33333333',
             '3......1',
             '11111111'], {'3': G[3], '1': G[1]}, 2, 12)
    c.hline(3, 8, 13, hexc('07131d'))
    mark = 5 if on else 7
    c.px(3 + (8 - 3) // 2, 13, CY[1])
    c.px(mark, 13, CY[4] if on else AMB[3]); c.px(mark + 1, 13, CY[3] if on else AMB[2])
    lamp = LOCK_TEAL if on else LOCK_AMBER
    grid(c, ['.33.', '3ab1', '3bc1', '.11.'], {'a': lamp[0], 'b': lamp[1], 'c': lamp[2], '3': G[3], '1': G[1]},
         10, 11)
    return c


def deep_space_relay_front():
    return _relay_front(False)


def deep_space_relay_front_on():
    return _relay_front(True)


def deep_space_relay_side():
    """Side: heavy-duty cooling - a bank of wide white radiator louvres (lit lip, dark slot) in a graphite frame - over
    a graphite cable trunk carrying three thick cables (orange power, teal data, graphite ground) held by bolted
    clamps, on deep navy station paint."""
    c = casing(Canvas(), N)
    c.rect(2, 1, 13, 8, G[1])
    for y in (2, 4, 6):
        c.hline(3, 12, y, W[4]); c.px(3, y, hexc('ffffff'))
        c.hline(3, 12, y + 1, G[0])
    c.hline(2, 13, 9, N[4])
    c.rect(1, 10, 14, 14, G[1]); c.hline(1, 14, 10, G[3]); c.hline(1, 14, 14, G[0])
    for x in range(1, 15):
        c.px(x, 11, O[3] if x % 2 else O[2])
        c.px(x, 12, T[3] if x % 2 else T[2])
        c.px(x, 13, G[3] if x % 2 else G[2])
    for x in (4, 11):                                                      # clamps
        c.vline(x, 10, 14, G[4]); c.vline(x + 1, 10, 14, G[2])
        c.px(x, 12, G[0])
    return c


def deep_space_relay_top():
    """Top: the dish seen from above - its white rim as a ring, the graphite back frame (a cross of struts and a hub)
    inside - and four short antenna whips at the corners, each with a red tip light."""
    c = casing(Canvas(), N)
    circle(c, 7.5, 7.5, 4.6, 5.8, lit3(W[4], W[3], W[1]))
    circle(c, 7.5, 7.5, -1, 4.6, lambda x, y, d, s: G[1])
    for k in range(3, 13):
        c.px(k, 7, G[3]); c.px(k, 8, G[2]); c.px(7, k, G[3]); c.px(8, k, G[2])
    grid(c, ['43', '31'], {'4': G[4], '3': G[3], '1': G[1]}, 7, 7)
    for x, y in ((1, 1), (13, 1), (1, 13), (13, 13)):
        grid(c, ['rW', 'WD'], {'r': SH_RED[3], 'W': W[4], 'D': W[1]}, x, y)
    return c


def _navarray_front(on):
    """Interstellar navigation array front: a graphite console with violet trim around a big star-chart display -
    hand-placed stars, a bracket reticle on one distant star at the upper right - and a segmented progress band
    below. Idle: the chart is dark with dim stars. Running: the chart glows violet to cyan, the stars shine, a dotted
    cyan route runs from home (lower left) to the target, the reticle brightens and the progress band lights."""
    c = casing(Canvas(), G)
    c.hline(1, 14, 1, VIOLET[2]); c.hline(1, 14, 11, VIOLET[1])
    c.rect(2, 2, 13, 10, G[0])
    for y in range(2, 11):
        for x in range(2, 14):
            if on:
                t = (y - 2) / 8
                c.px(x, y, VIOLET[1] if t < 0.3 else (blend(VIOLET[1], N[2], 0.5) if t < 0.65 else N[2]))
            else:
                c.px(x, y, hexc('08090f'))
    for x, y in STARS_DIM:
        c.px(x, y, (hexc('ffffff') if (x + y) % 3 else CY[3]) if on else N[3])
    if on:
        for k in range(1, 8):                                              # dotted route, home -> target
            t = k / 8
            x = round(SOL[0] + (TARGET[0] - SOL[0]) * t)
            y = round(SOL[1] + (TARGET[1] - SOL[1]) * t)
            if k % 2:
                c.px(x, y, CY[4])
        c.px(SOL[0], SOL[1], SH_ORANGE[3])
    tx, ty = TARGET
    ret = VIOLET[4] if on else VIOLET[2]
    for dx, dy in ((-2, -2), (-1, -2), (-2, -1), (2, -2), (1, -2), (2, -1), (-2, 2), (-1, 2), (-2, 1), (2, 2), (1, 2),
                   (2, 1)):
        c.px(tx + dx, ty + dy, ret)
    c.px(tx, ty, hexc('ffffff') if on else VIOLET[3])
    # progress band x2..13, y13
    c.hline(2, 13, 12, G[3]); c.hline(2, 13, 14, G[1])
    for x in range(2, 14):
        seg = (x - 2) // 2
        filled = seg < 4
        if x % 2 == 1:
            col = G[0]
        elif on:
            col = (CY[3] if filled else CY[1])
        else:
            col = (VIOLET[1] if filled else G[0])
        c.px(x, 13, col)
    return c


def interstellar_nav_array_front():
    return _navarray_front(False)


def interstellar_nav_array_front_on():
    return _navarray_front(True)


def interstellar_nav_array_side():
    """Side: two graphite server racks (rows of drive slots with small cyan and green status lamps) either side of a
    stack of violet photonic crystal prisms in a titanium cradle."""
    c = casing(Canvas(), G)
    for x0 in (1, 10):
        c.rect(x0, 1, x0 + 4, 14, G[1])
        for y in range(2, 14, 2):
            c.hline(x0, x0 + 4, y, G[3])
            c.px(x0 + 3, y, CY[3] if (y // 2) % 3 else SH_GREEN[3])
    for y in range(1, 15):
        c.px(6, y, SH_TITAN[3]); c.px(9, y, SH_TITAN[1])
    for k, y0 in enumerate((2, 6, 10)):                                    # three stacked prisms
        grid(c, ['.e', 'Ec', 'CB', 'B<'], {'e': VIOLET[4], 'E': VIOLET[4], 'c': VIOLET[3], 'C': VIOLET[3],
                                           'B': VIOLET[2], '<': VIOLET[1]}, 7, y0)
    return c


def interstellar_nav_array_top():
    """Top: sensor optics - a large violet-tinted lens in a stepped titanium bezel and two small lenses, each with a
    bright glint, on graphite with violet trim."""
    c = casing(Canvas(), G)
    c.hline(1, 14, 14, VIOLET[1])
    circle(c, 6.5, 7.0, 3.6, 4.8, lit3(SH_TITAN[4], SH_TITAN[2], SH_TITAN[1]))
    circle(c, 6.5, 7.0, -1, 3.6, lambda x, y, d, s: VIOLET[3] if d < 1.4 else (VIOLET[2] if d < 2.6 else VIOLET[1]))
    c.px(5, 5, hexc('ffffff'))
    for cx, cy in ((12.0, 3.5), (12.0, 10.5)):
        circle(c, cx, cy, 1.0, 2.0, lit3(SH_TITAN[4], SH_TITAN[2], SH_TITAN[1]))
        circle(c, cx, cy, -1, 1.0, lambda x, y, d, s: N[1])
        c.px(int(cx) - 1 if cx % 1 == 0 else int(cx), int(cy), CY[3])
    return c


def upgrade_interstellar_drive():
    """Interstellar drive (vessel upgrade): a wide toroidal field coil seen from a low angle - its windings in
    alternating silver and navy segments, lit on top, dark underneath - with a glowing violet core sphere floating in
    the ring (the near half of the torus passes in front of it) and a faint violet glow above."""
    c = Canvas()
    cx, cy, rx, ry, irx, iry = 7.5, 10.0, 6.9, 3.6, 3.7, 1.5

    def torus(front):
        for y in range(16):
            for x in range(16):
                eo = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
                ei = ((x - cx) / irx) ** 2 + ((y - cy) / iry) ** 2
                if eo > 1.0 or ei <= 1.0 or (y >= cy) != front:
                    continue
                ang = (math.degrees(math.atan2((y - cy) / ry, (x - cx) / rx)) + 360) % 360
                silver = int((ang + 15) // 30) % 2 == 0
                ramp_ = SILVER if silver else N
                if not front:                              # far half: the lit top of the ring
                    lvl = 4 if eo > 0.55 else 3
                else:                                      # near half: top near the hole, outer side below
                    lvl = 3 if ei < 2.0 else (2 if eo < 0.75 else 1)
                c.px(x, y, ramp_[lvl])
    torus(False)
    circle(c, 7.5, 7.0, -1, 2.7, lambda x, y, d, s: ARC if d < 0.9 else (VIOLET[4] if s > 0.5 and d < 1.9 else
                                                                         (VIOLET[3] if d < 2.0 else VIOLET[2])))
    torus(True)
    for x, y in ((7, 3), (8, 3), (7, 2)):
        c.px(x, y, VIOLET[3] if y == 3 else VIOLET[2])
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


# ============================================================================================ habitat elevator, ration

def habitat_elevator_top():
    """Elevator pad top: a white enamel deck (habitat panel edges, four corner screws) with a recessed circular lift
    ring - a dark graphite groove round a teal-lit ring - around a slightly sunken white lift plate carrying a cyan
    up chevron and an orange down chevron."""
    c = Canvas(fill=W[3])
    _panel(c)
    cx = cy = 7.5
    circle(c, cx, cy, 5.6, 6.6, lit3(G[1], G[2], G[3]))                  # groove (recessed: dark on the lit side)
    circle(c, cx, cy, 4.7, 5.6, lambda x, y, d, s: T[4] if s > 1.5 else (T[3] if s > -1.5 else T[2]))
    circle(c, cx, cy, -1, 4.7, lambda x, y, d, s: W[2] if s > 2.5 else W[3])
    grid(c, ['..aa..',
             '.aAAa.',
             'aA..Aa'], {'a': CY[3], 'A': CY[2]}, 5, 4)
    grid(c, ['oO..Oo',
             '.oOOo.',
             '..oo..'], {'o': O[2], 'O': O[1]}, 5, 9)
    c.hline(5, 10, 7, W[1]); c.hline(5, 10, 8, W[4])                    # plate seam between the halves
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, W[1])
    return c


def habitat_elevator_side():
    """Elevator pad side: a white habitat panel (same edges as the hull) with a thin teal light strip on the rows
    where the hull carries its stripe, over a graphite base band with a lit top edge and two vent slots."""
    c = Canvas(fill=W[3])
    _panel(c)
    c.hline(0, 15, 10, T[3]); c.hline(0, 15, 11, T[2])
    c.px(0, 10, T[4]); c.px(0, 11, T[3])
    c.hline(0, 15, 12, G[3])
    c.rect(0, 13, 15, 15, G[2])
    c.hline(0, 15, 15, G[0])
    for x0 in (3, 10):
        c.hline(x0, x0 + 2, 14, G[0])
    return c


def space_ration():
    """Space ration: a sealed foil food pouch - crimped silver seals top and bottom (a tear notch at the top right),
    a pillowed body lit from the left with a white highlight streak, and a teal label band carrying a white fork and
    spoon."""
    c = rows16([
        '................',
        '....abababa.....',
        '....ssssssss....',
        '...4H3333332s...',
        '..4H333333332s..',
        '..uuuuuuuuuuuu..',
        '..TTTTTTTTTTTt..',
        '..TTTTTTTTTTTt..',
        '..TTTTTTTTTTTt..',
        '..TTTTTTTTTTTt..',
        '..TTTTTTTTTTTt..',
        '..tttttttttttt..',
        '...4H3333332s...',
        '....abababab....',
        '................',
        '................',
    ], {'a': SILVER[4], 'b': SILVER[2], 's': SILVER[2], '4': SILVER[3], 'H': hexc('ffffff'), '3': SILVER[3],
        '2': SILVER[2], 'u': T[3], 'T': T[2], 't': T[1]})
    ink = {'w': hexc('ffffff')}
    grid(c, ['w.w', 'w.w', 'www', '.w.', '.w.'], ink, 4, 6)        # fork
    grid(c, ['.w.', 'www', 'www', '.w.', '.w.'], ink, 9, 6)        # spoon
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def habitat_band(images):
    """The elevator pad at 8x, its cube render, and in context: its side between habitat hull panels, its top set
    into a habitat floor."""
    font = g4._font()
    hull = Image.open(os.path.join(TEX, 'block', 'habitat_hull.png')).convert('RGBA')
    floor = Image.open(os.path.join(TEX, 'block', 'habitat_floor.png')).convert('RGBA')
    side, top = images['habitat_elevator_side'], images['habitat_elevator_top']
    wall = Image.new('RGBA', (48, 32))
    for k, im in enumerate((hull, side, hull)):
        wall.alpha_composite(im, (16 * k, 0)); wall.alpha_composite(hull, (16 * k, 16))
    deck = Image.new('RGBA', (48, 48))
    for by in range(3):
        for bx in range(3):
            deck.alpha_composite(top if (bx, by) == (1, 1) else floor, (16 * bx, 16 * by))
    wall, deck = wall.resize((192, 128), Image.NEAREST), deck.resize((192, 192), Image.NEAREST)
    W_ = 10 + 2 * 140 + 130 + 2 * 210
    band = Image.new('RGBA', (W_, 40 + 200), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'HABITAT ELEVATOR PAD - top, side at 8x, cube render; side between hull panels, top in a '
                     'habitat floor (4x)', fill=g1.INK, font=font)
    for k, n in enumerate(('habitat_elevator_top', 'habitat_elevator_side')):
        x = 10 + k * 140
        d.text((x, 30), n, fill=BLUE, font=font)
        band.alpha_composite(images[n].resize((128, 128), Image.NEAREST), (x, 44))
    mdl = {'parent': 'minecraft:block/cube_bottom_top',
           'textures': {'top': 'starhaven:block/habitat_elevator_top', 'side': 'starhaven:block/habitat_elevator_side',
                        'bottom': 'starhaven:block/habitat_elevator_side'}}
    band.alpha_composite(render_model(mdl, images, scale=4), (10 + 2 * 140, 44))
    band.alpha_composite(wall, (10 + 2 * 140 + 130, 40))
    band.alpha_composite(deck, (10 + 2 * 140 + 130 + 210, 40))
    return band


# ============================================================================================ registry

MACHINES = ('vent_generator', 'geothermal_generator', 'wind_turbine', 'geyser_tap',
            'arc_furnace', 'regolith_processor', 'atmospheric_collector', 'cryo_condenser')
FACES = ('front', 'front_on', 'side', 'top')
MACHINES_5B = ('survey_scanner',)
MACHINES_5C = ('deep_space_relay', 'interstellar_nav_array')
ALL_MACHINES = MACHINES + MACHINES_5B + MACHINES_5C
PAD_BLOCKS = ('landing_pad', 'landing_pad_marking', 'landing_light')     # one texture each, all faces
HABITAT_TEX = ('habitat_elevator_top', 'habitat_elevator_side')
BLOCK_TEX = [(f'{m}_{f}', globals()[f'{m}_{f}']) for m in ALL_MACHINES for f in FACES] + \
            [(n, globals()[n]) for n in PAD_BLOCKS + HABITAT_TEX]
ITEM_TEX = [(n, globals()[n]) for n in ('conductive_alloy', 'photovoltaic_wafer', 'advanced_polymer',
                                        'superconductor', 'energy_cell', 'upgrade_ion_drive',
                                        'upgrade_interstellar_drive', 'space_ration')]

FAMILY = [  # (existing item, new item) pairs lined up for the family check
    ('iridium_ingot', 'conductive_alloy'), ('titanium_ingot', 'conductive_alloy'),
    ('circuit_board', 'photovoltaic_wafer'), ('thermal_plating', 'advanced_polymer'),
    ('power_cable', 'superconductor'), ('lunar_ice_crystal', 'superconductor'),
    ('portable_power_cell', 'energy_cell'), ('rover_battery_cell', 'energy_cell'),
    ('upgrade_deep_space_drive', 'upgrade_ion_drive'), ('upgrade_efficient_engine', 'upgrade_ion_drive'),
    ('upgrade_deep_space_drive', 'upgrade_interstellar_drive'), ('upgrade_ion_drive', 'upgrade_interstellar_drive'),
    ('sample_canister', 'space_ration'),
]
NEIGHBOURS = [('asteroid drill', 'asteroid_drill'), ('methane harvester', 'methane_harvester_on'),
              ('fuel cell on', 'fuel_cell_generator_on'), ('water extractor', 'water_extractor_on')]


# ============================================================================================ contact sheet

BLUE = (170, 205, 220, 255)


def orientable(name, on):
    front = f'{name}_front_on' if on else f'{name}_front'
    return {'parent': 'minecraft:block/orientable',
            'textures': {'front': f'starhaven:block/{front}', 'side': f'starhaven:block/{name}_side',
                         'top': f'starhaven:block/{name}_top'}}


def machine_band(images):
    font = g4._font()
    row_h = 172
    W_ = 10 + 4 * 140 + 2 * 120 + 40
    band = Image.new('RGBA', (W_, 30 + len(ALL_MACHINES) * row_h), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'MACHINES - front, front_on, side, top at 8x; model renders off / on', fill=g1.INK, font=font)
    for r, m in enumerate(ALL_MACHINES):
        y = 30 + r * row_h
        for k, f in enumerate(FACES):
            n = f'{m}_{f}'
            x = 10 + k * 140
            d.text((x, y), n, fill=BLUE, font=font)
            bg = g1.checker(128, 128)
            bg.alpha_composite(images[n].resize((128, 128), Image.NEAREST))
            band.alpha_composite(bg, (x, y + 14))
        x = 10 + 4 * 140 + 10
        for on in (False, True):
            im = render_model(orientable(m, on), images, scale=4)
            band.alpha_composite(im, (x, y + 8))
            d.text((x, y + 12 + im.height), 'on' if on else 'off', fill=g1.INK_DIM, font=font)
            x += im.width + 10
    return band


def lineup_band(images):
    """All eight machines (off row, on row) at in-game-like scale next to the Stage 3 / Stage 4 machines."""
    font = g4._font()
    renders = [render_model(orientable(m, False), images, scale=3) for m in ALL_MACHINES]
    renders_on = [render_model(orientable(m, True), images, scale=3) for m in ALL_MACHINES]
    neigh = []
    for lbl, name in NEIGHBOURS:
        mdl, imgs = g4.load_existing_model(name)
        neigh.append((lbl, render_model(mdl, imgs, scale=3)))
    step = renders[0].width + 8
    W_ = 10 + (len(ALL_MACHINES) + len(neigh)) * step + 30
    H_ = 30 + 2 * (renders[0].height + 22) + 30
    band = Image.new('RGBA', (W_, H_), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'LINE-UP - Stage 5 machines (5A, survey scanner, capstones) off (top) and on (bottom), then Stage 4 / 3 '
                     'machines for '
                     'comparison', fill=g1.INK, font=font)
    for row, rs in enumerate((renders, renders_on)):
        y = 30 + row * (renders[0].height + 22)
        for k, (m, im) in enumerate(zip(ALL_MACHINES, rs)):
            band.alpha_composite(im, (10 + k * step, y))
            if row == 1:
                d.multiline_text((10 + k * step, y + im.height + 2), m.replace('_', '\n'), fill=g1.INK_DIM,
                                 font=font, spacing=1)
    x = 10 + len(ALL_MACHINES) * step + 30
    for lbl, im in neigh:
        band.alpha_composite(im, (x, 30))
        d.text((x, 34 + im.height), lbl, fill=g1.INK_DIM, font=font)
        x += step
    return band


def item_band(items, existing_items):
    font = g4._font()
    cols, cell_w, cell_h = len(items), 236, 156
    fam_h = 64 + 60
    W_ = 10 + cols * cell_w
    band = Image.new('RGBA', (W_, 40 + cell_h + fam_h), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'ITEMS - 8x on a checker, 1x in an inventory slot, 1x on dark, 2x in a slot', fill=g1.INK,
           font=font)
    for k, (name, im) in enumerate(items):
        x = 10 + k * cell_w
        y = 30
        band.alpha_composite(g1.checker(128, 128), (x, y + 14))
        band.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, y + 14))
        d.text((x, y), f'item/{name}', fill=g1.INK, font=font)
        sx = x + 134
        band.alpha_composite(g1.slot(im, 16), (sx, y + 14))
        dark = Image.new('RGBA', (18, 18), (16, 18, 22, 255))
        dark.alpha_composite(im, (1, 1))
        band.alpha_composite(dark, (sx + 22, y + 14))
        band.alpha_composite(g1.slot(im.resize((32, 32), Image.NEAREST), 32), (sx + 12, y + 54))
    y = 40 + cell_h
    d.text((10, y), 'Family check: each new item (right) next to an existing item it sits with (left), 4x',
           fill=g1.INK, font=font)
    imgs = dict(items)
    for k, (old, new) in enumerate(FAMILY):
        x = 10 + k * 136
        for j, im in enumerate((existing_items[old], imgs[new])):
            bg = Image.new('RGBA', (64, 64), (139, 139, 139, 255))
            bg.alpha_composite(im.resize((64, 64), Image.NEAREST))
            band.alpha_composite(bg, (x + j * 68, y + 18))
    return band


def pad_band(images):
    """Landing-pad blocks at 8x, cube renders, and a 9 x 9 pad (deck, approach arrow, lights) seen from above at 3x."""
    font = g4._font()
    field = pad_field(images)
    W_ = 10 + 3 * 140 + 20 + field.width + 20
    band = Image.new('RGBA', (W_, 40 + field.height + 10), g1.BG)
    d = ImageDraw.Draw(band)
    d.rectangle([0, 0, W_ - 1, 2], fill=(70, 80, 92, 255))
    d.text((10, 10), 'LANDING PAD (5B) - deck, marking, light at 8x with cube renders; a 9x9 pad from above at 3x '
                     '(seamless tiling check)', fill=g1.INK, font=font)
    for k, n in enumerate(PAD_BLOCKS):
        x, y = 10 + k * 140, 30
        d.text((x, y), n, fill=BLUE, font=font)
        band.alpha_composite(images[n].resize((128, 128), Image.NEAREST), (x, y + 14))
        mdl = {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'starhaven:block/{n}'}}
        band.alpha_composite(render_model(mdl, images, scale=4), (x, y + 160))
    band.alpha_composite(field, (10 + 3 * 140 + 20, 30))
    return band


def contact_sheet(images, items, existing_items):
    font = g4._font()
    bands = [machine_band(images), lineup_band(images), pad_band(images), habitat_band(images),
             item_band(items, existing_items)]
    W_ = max(b.width for b in bands) + 10
    H_ = 40 + sum(b.height + 8 for b in bands)
    sheet = Image.new('RGBA', (W_, H_), g1.BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 5 contact sheet (5A: planetary power and industry; 5B: landing pads, survey '
                     'scanner, ion drive; 5C: relay, nav array, interstellar drive) - machines, pads, items', fill=g1.INK, font=font)
    y = 40
    for b in bands:
        sheet.alpha_composite(b, (5, y))
        y += b.height + 8
    return sheet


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
        if len(cols) > 22:
            print(f'  note item/{n}: {len(cols)} colours')
    images = dict(blocks)
    existing_items = {o: Image.open(os.path.join(TEX, 'item', o + '.png')).convert('RGBA') for o, _ in FAMILY}
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, items, existing_items)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage5.png'))
    print(f'wrote {len(blocks)} block + {len(items)} item textures, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
