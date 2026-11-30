#!/usr/bin/env python3
"""Starhaven Stage 3.5 habitat hull art: textures, block models, blockstates and lang names for the hull variants that
make modules read as homes instead of boxes (rounded edges, structural ribs, port collars, framed windows, dome glass,
wall panels, roof and ceiling, floor trim, base plinth with support struts, the big 3x3 port hatch, airlock hazard
frames), plus a review contact sheet.

Run:  python3 tools/art/generate_habitat_hull.py
Then: ./gradlew runGametest && python3 tools/art/render_habitat_preview.py   (renders docs/art/habitat_preview.png from
      the demo base the GameTest builds with the real builder)

Writes
  * src/main/resources/assets/starhaven/textures/block/habitat_*.png      (16x16; the port hatch is one 48x48 drawing
    cut into nine tiles)
  * src/main/resources/assets/starhaven/{models/block,blockstates}/*.json (block ids in docs/STAGE3_CONTENT.md, 3.5)
  * block names in src/main/resources/assets/starhaven/lang/en_us.json (added if missing)
  * docs/art/contact_sheet_habitat.png (every texture at 8x and a software render of every model)

Model conventions: every variant is modelled for facing=north, where north is OUTSIDE the module and south is the
interior; blockstates turn it with y = 90/180/270 for east/south/west. Corner pieces have two outward sides: the facing
and its counter-clockwise (north + west for facing=north). Rounded shapes are voxelised from a distance rule and merged
into boxes (``voxel_boxes``), so every curve is a deliberate pixel staircase, not a scaled cube.

Art direction (same material language as Stages 1-3, see pixelkit): white enamel hull, graphite structure, teal and
safety-yellow accents, cyan/warm lit displays and lamps, light from the top-left, no noise and no recolours.
"""
import json
import math
import os
import sys

from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (Canvas, hexc, blend, SAFETY, SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_CYAN, SH_WARM,  # noqa: E402
                      SH_GREEN, SH_TITAN)
import generate_textures as g1  # noqa: E402
from generate_textures_stage2 import el, FACES6, render_model, write_json  # noqa: E402

ASSETS = g1.ASSETS
TEX = g1.TEX
DOC_DIR = g1.DOC_DIR

W, G, T, Y, CY, WM, O = SH_WHITE, SH_GRAPH, SH_TEAL, SAFETY, SH_CYAN, SH_WARM, SH_ORANGE
INK = (20, 24, 30, 255)


# ============================================================================================ textures

def _seams(c):
    """Shared enamel panel edge: lit top lip, soft seam at the bottom (so walls read as long horizontal bands)."""
    c.hline(0, 15, 0, W[4])
    c.hline(0, 15, 15, W[2])


def panel():
    """Plain hull panel: white enamel, a horizontal band seam and two flush fasteners in the lip."""
    c = Canvas(fill=W[3])
    _seams(c)
    for x in (2, 13):
        c.px(x, 1, W[4]); c.px(x, 2, W[2])
    return c


def _band(c):
    """The accent band low on every wall: teal stripe with a lit top edge, and a safety-yellow pinline."""
    c.hline(0, 15, 8, W[2])
    c.hline(0, 15, 9, T[3])
    c.hline(0, 15, 10, T[2])
    c.hline(0, 15, 11, T[2])
    c.hline(0, 15, 12, T[1])
    c.hline(0, 15, 13, W[3])
    c.hline(0, 15, 14, Y[3])


def panel_stripe():
    c = panel()
    _band(c)
    return c


def panel_vent():
    """Louvred air vent above the band: recessed graphite slats in a white surround (shadow top/left, lit bottom/right)."""
    c = panel_stripe()
    c.rect(3, 2, 12, 6, G[1])
    for y in (2, 4, 6):
        c.hline(4, 11, y, G[0])
    for y in (3, 5):
        c.hline(4, 11, y, G[3])
    c.hline(2, 13, 1, W[1]); c.vline(2, 1, 7, W[1])
    c.hline(3, 13, 7, W[4]); c.vline(13, 2, 7, W[4])
    return c


def panel_hatch():
    """Service hatch above the band: a seamed door with a recessed pull and a small lit status lamp."""
    c = panel_stripe()
    c.hline(3, 12, 1, W[1]); c.vline(3, 1, 7, W[1])
    c.hline(4, 12, 7, W[4]); c.vline(12, 2, 7, W[4])
    c.rect(4, 2, 11, 6, W[3])
    c.hline(5, 7, 4, W[1]); c.hline(5, 7, 5, W[4])                  # recessed pull
    c.rect(9, 3, 10, 4, G[0])                                       # lamp bezel
    c.px(9, 3, CY[4]); c.px(10, 3, CY[3]); c.px(9, 4, CY[3]); c.px(10, 4, CY[2])
    return c


def rib():
    """Structural rib, drawn for a vertical run in the middle eight columns (lit left edge, bolt pairs, dark right)."""
    c = Canvas(fill=G[1])
    c.rect(4, 0, 11, 15, G[2])
    c.vline(4, 0, 15, G[3])
    c.vline(11, 0, 15, G[1])
    for y in (2, 10):
        for x in (6, 9):
            c.px(x, y, G[4]); c.px(x + 1, y, G[3]); c.px(x, y + 1, G[3]); c.px(x + 1, y + 1, G[0])
    c.hline(5, 10, 7, G[1]); c.hline(5, 10, 8, G[3])                 # segment joint
    c.hline(5, 10, 15, G[1]); c.hline(5, 10, 0, G[3])
    return c


def roof():
    """Roof plating seen from above: white plates with a lit lip, a seam and four fasteners."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[4]); c.vline(0, 0, 15, W[4])
    c.hline(0, 15, 15, W[2]); c.vline(15, 0, 15, W[2])
    for x, y in ((3, 3), (12, 3), (3, 12), (12, 12)):
        c.px(x, y, W[2]); c.px(x - 1, y - 1, W[4])
    return c


def ceiling():
    """Interior ceiling coffer: dark gap between tiles, a soft recessed panel in the middle."""
    c = Canvas(fill=W[3])
    c.hline(0, 15, 0, W[1]); c.vline(0, 0, 15, W[1])
    c.hline(1, 15, 1, W[4]); c.vline(1, 1, 15, W[4])
    c.hline(1, 15, 15, W[2]); c.vline(15, 1, 15, W[2])
    c.rect(4, 4, 11, 11, W[2])
    c.rect(5, 5, 11, 11, W[3])
    c.hline(5, 11, 11, W[4]); c.vline(11, 5, 11, W[4])
    return c


def roof_light():
    """Top of a ceiling light: a dark roof lamp housing with a warm lens (the habitat's lights read from outside)."""
    c = roof()
    c.rect(4, 4, 11, 11, G[1])
    c.hline(4, 11, 4, G[3]); c.vline(4, 4, 11, G[3])
    c.rect(6, 6, 9, 9, WM[2])
    c.rect(6, 6, 8, 8, WM[3])
    c.px(6, 6, WM[4])
    c.hline(6, 9, 10, G[0])
    return c


def light_strip():
    """Exterior light strip: a bright cyan tube in a dark channel."""
    c = Canvas(fill=CY[3])
    for y in range(16):
        c.px(0, y, CY[2]); c.px(15, y, CY[2])
    c.rect(4, 0, 11, 15, CY[4])
    c.rect(6, 0, 9, 15, (240, 255, 255, 255))
    return c


def collar():
    """Port collar plate: graphite with a bevel and four bolts (one block of the ring)."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, G[3]); c.vline(0, 0, 15, G[3])
    c.hline(0, 15, 15, G[1]); c.vline(15, 1, 15, G[1])
    for x, y in ((3, 3), (11, 3), (3, 11), (11, 11)):
        c.px(x, y, G[4]); c.px(x + 1, y, G[3]); c.px(x, y + 1, G[3]); c.px(x + 1, y + 1, G[0])
    return c


def collar_lip():
    """Seal ring around the opening: teal with a lit edge."""
    c = Canvas(fill=T[2])
    for k in range(16):
        c.px(k, 0, T[3]); c.px(0, k, T[3]); c.px(k, 15, T[1]); c.px(15, k, T[1])
    return c


def collar_side():
    """Tunnel lining between two collars: graphite with lit grooves every four pixels."""
    c = Canvas(fill=G[1])
    for y in range(0, 16, 4):
        c.hline(0, 15, y, G[2])
        c.hline(0, 15, y + 1, G[3])
    return c


def hazard():
    """Airlock door frame: 45-degree safety-yellow and black stripes (continuous across blocks)."""
    c = Canvas()
    for y in range(16):
        for x in range(16):
            k = (x + y) % 8
            c.px(x, y, (Y[3] if k != 3 else Y[4]) if k < 4 else hexc('17191d'))
    return c


def airlock_lamp():
    """The lamp over an airlock door: an amber lens in a graphite housing, drawn in the middle of the tile."""
    c = Canvas(fill=G[1])
    c.rect(3, 4, 12, 11, G[2])
    c.hline(3, 12, 4, G[3]); c.vline(3, 4, 11, G[3])
    c.rect(5, 6, 10, 9, O[3])
    c.rect(5, 6, 9, 8, O[4])
    c.rect(6, 6, 8, 7, (255, 240, 210, 255))
    c.hline(5, 10, 9, O[2])
    return c


def base():
    """Base plinth (outward face): dark structural footing under the white walls, lit top edge, vertical stiffeners."""
    c = Canvas(fill=G[2])
    c.hline(0, 15, 0, W[2])
    c.hline(0, 15, 1, G[4])
    c.hline(0, 15, 2, G[3])
    for x in (3, 11):
        c.vline(x, 3, 13, G[1]); c.vline(x + 1, 3, 13, G[3])
    c.hline(0, 15, 14, G[1]); c.hline(0, 15, 15, G[0])
    c.hline(6, 9, 8, Y[3])                                           # load marker
    return c


def floor_trim():
    """Floor plate along a wall (wall = top edge of the tile): the Stage 1 tread plate with a lit teal guide strip."""
    c = Canvas()
    src = Image.open(os.path.join(TEX, 'block', 'habitat_floor.png')).convert('RGBA')
    for y in range(16):
        for x in range(16):
            c.px(x, y, src.getpixel((x, y)))
    c.hline(0, 15, 0, G[0])
    c.hline(0, 15, 1, T[3])
    c.hline(0, 15, 2, T[1])
    c.hline(0, 15, 3, SH_GRAPH[3])
    return c


def floor_trim_corner():
    c = floor_trim()
    c.vline(0, 0, 15, G[0])
    c.vline(1, 1, 15, T[3])
    c.vline(2, 2, 15, T[1])
    c.vline(3, 3, 15, SH_GRAPH[3])
    c.px(1, 1, T[4])
    return c


def window_frame():
    """Window frame: graphite with a bevel; the inner lip is the lit edge round the pane."""
    c = Canvas(fill=G[2])
    for k in range(16):
        c.px(k, 0, G[3]); c.px(0, k, G[3]); c.px(k, 15, G[1]); c.px(15, k, G[1])
    for k in range(2, 14):
        c.px(k, 2, G[1]); c.px(2, k, G[1]); c.px(k, 13, G[4]); c.px(13, k, G[4])
    return c


def window_pane():
    """Clear pane: faint cool tint, one soft glint (the frame carries the detail)."""
    pane = (176, 222, 236, 72)
    glint = (232, 250, 255, 120)
    c = Canvas(fill=pane)
    for i in range(4):
        c.px(4 + i, 7 - i, glint)
    c.px(5, 8, glint); c.px(6, 7, glint)
    for i in range(2):
        c.px(11 + i, 13 - i, (214, 242, 250, 110))
    return c


def dome_pane():
    """Dome glass: a little bluer than the walls, with a long highlight."""
    pane = (160, 212, 236, 70)
    c = Canvas(fill=pane)
    for i in range(7):
        c.px(3 + i, 11 - i, (226, 248, 255, 115))
    return c


def port_hatch():
    """The 3x3 port hatch as one 48x48 drawing: graphite flange, white collar ring lit from the top-left, gasket, domed
    white door with teal alignment marks, a graphite hub with a hand-wheel and two cyan docking lights."""
    S = 48
    c = Canvas(S, S, G[2])
    cx = cy = 23.5
    for y in range(S):
        for x in range(S):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            lit = (-dx - dy) / max(d, 1e-6)          # +1 upper-left, -1 lower-right
            if d > 22.6:
                col = G[3] if (x in (0,) or y in (0,)) else (G[1] if (x == S - 1 or y == S - 1) else G[2])
                if (x - 4) % 20 == 0 and (y - 4) % 20 == 0:
                    col = G[4]
            elif d > 20.0:
                col = W[4] if lit > 0.45 else (W[1] if lit < -0.45 else W[2])     # raised white collar
            elif d > 18.6:
                col = G[1] if lit > -0.2 else G[0]                                  # gasket
            elif d > 5.2:
                # domed door: brighter towards the upper-left, a soft rim shade
                k = lit * (d / 18.6)
                col = W[4] if k > 0.55 else (W[3] if k > -0.25 else W[2])
                if d > 17.6:
                    col = W[2] if lit > 0 else W[1]
            elif d > 4.0:
                col = G[3] if lit > 0 else G[1]
            else:
                col = G[2] if lit < 0.3 else G[3]
            c.px(x, y, col)
    # door seam ring and alignment marks
    for a in range(0, 360, 2):
        r = 12.2
        x, y = cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
        c.px(int(round(x)), int(round(y)), W[2])
    for a in (45, 135, 225, 315):
        for r in (14.5, 15.5, 16.5):
            x, y = cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
            c.px(int(round(x)), int(round(y)), T[2] if r < 16 else T[1])
    # hand-wheel spokes
    for a in (0, 90, 180, 270):
        for r in (5.5, 6.5, 7.5, 8.5):
            x, y = cx + r * math.cos(math.radians(a)), cy + r * math.sin(math.radians(a))
            c.px(int(round(x)), int(round(y)), G[2])
    for a in range(0, 360, 3):
        x, y = cx + 9.0 * math.cos(math.radians(a)), cy + 9.0 * math.sin(math.radians(a))
        c.px(int(round(x)), int(round(y)), G[3] if 90 < a < 270 or a > 300 else G[1])
    # docking lights at 11 and 1 o'clock on the collar
    for lx in (16, 31):
        c.rect(lx, 3, lx + 1, 4, CY[4])
        c.px(lx + 1, 4, CY[3])
    # hazard ticks on the flange corners
    for (x0, y0, sx, sy) in ((1, 1, 1, 1), (46, 1, -1, 1), (1, 46, 1, -1), (46, 46, -1, -1)):
        for i in range(5):
            for j in range(5 - i):
                c.px(x0 + sx * i, y0 + sy * j, Y[3] if (i + j) % 4 < 2 else hexc('17191d'))
    return c


def port_tiles():
    big = port_hatch()
    out = []
    for row in range(3):
        for col in range(3):
            t = Canvas()
            for y in range(16):
                for x in range(16):
                    t.px(x, y, big.get(col * 16 + x, row * 16 + y))
            out.append((f'habitat_port_{row * 3 + col}', t))
    return big, out


BLOCK_TEX = [
    ('habitat_panel', panel), ('habitat_panel_stripe', panel_stripe), ('habitat_panel_vent', panel_vent),
    ('habitat_panel_hatch', panel_hatch), ('habitat_rib', rib), ('habitat_roof', roof), ('habitat_ceiling', ceiling),
    ('habitat_roof_light', roof_light), ('habitat_light_strip', light_strip), ('habitat_collar', collar),
    ('habitat_collar_lip', collar_lip), ('habitat_collar_side', collar_side), ('habitat_hazard', hazard),
    ('habitat_airlock_lamp', airlock_lamp), ('habitat_base', base), ('habitat_floor_trim', floor_trim),
    ('habitat_floor_trim_corner', floor_trim_corner), ('habitat_window_frame', window_frame),
    ('habitat_window_pane', window_pane), ('habitat_dome_pane', dome_pane),
]
TRANSLUCENT = {'habitat_window_pane', 'habitat_dome_pane'}


# ============================================================================================ model helpers

MODELS = {}
STATES = {}
FACING_Y = (('north', 0), ('east', 90), ('south', 180), ('west', 270))


def tex(name):
    return f'starhaven:block/{name}'


def model(name, textures, elements, ao=True):
    m = {'parent': 'minecraft:block/block', 'textures': dict(textures)}
    m['textures'].setdefault('particle', next(iter(textures.values())))
    m['elements'] = elements
    if not ao:
        m['ambientocclusion'] = False
    MODELS[name] = m
    return name


def _wrap(a0, a1):
    """Keep a UV span inside 0..16 (faces of parts that stick out of the block reuse the texture's edge region)."""
    if a0 < 0:
        a0, a1 = a0 + 16 if a1 <= 0 else 0, a1 + 16 if a1 <= 0 else a1
    if a1 > 16:
        a0, a1 = (a0 - 16, a1 - 16) if a0 >= 16 else (a0, 16)
    return max(0, min(16, a0)), max(0, min(16, a1))


def uv_for(face, f, t):
    """Vanilla's automatic UVs (position-based, so neighbouring blocks continue each other), wrapped into 0..16."""
    if face in ('up', 'down'):
        u0, u1 = _wrap(f[0], t[0])
        v0, v1 = _wrap(f[2], t[2])
        return [u0, v0, u1, v1] if face == 'up' else [u0, 16 - v1, u1, 16 - v0]
    yy0, yy1 = _wrap(f[1], t[1])
    if face in ('north', 'south'):
        x0, x1 = _wrap(f[0], t[0])
        return [16 - x1, 16 - yy1, 16 - x0, 16 - yy0] if face == 'north' else [x0, 16 - yy1, x1, 16 - yy0]
    z0, z1 = _wrap(f[2], t[2])
    return [z0, 16 - yy1, z1, 16 - yy0] if face == 'west' else [16 - z1, 16 - yy1, 16 - z0, 16 - yy0]


def box(f, t, faces, rot=None, shade=True):
    """Element with faces {face: '#tex' | ('#tex', uv) | ('#tex', uv, rotation)}; '#tex' alone gets wrapped auto-UVs."""
    spec = {}
    for face, s in faces.items():
        if isinstance(s, str):
            s = (s, uv_for(face, f, t))
        elif s[1] is None:
            s = (s[0], uv_for(face, f, t)) + tuple(s[2:])
        spec[face] = s
    return el(f, t, spec, rot=rot, shade=shade)


def cube(north, south, others, up=None, down=None):
    """Full block with an outside face (north), an inside face (south) and the rest."""
    return box((0, 0, 0), (16, 16, 16), {'north': north, 'south': south, 'west': others, 'east': others,
                                          'up': up or others, 'down': down or others})


def voxel_boxes(inside, lo=(0, 0, 0), hi=(16, 16, 16)):
    """Greedy merge of a voxel predicate (called with voxel centres) over [lo, hi) into boxes, with the faces that are
    not buried against other voxels: [(from, to, {face: True})]."""
    nx, ny, nz = hi[0] - lo[0], hi[1] - lo[1], hi[2] - lo[2]
    filled = [[[inside(lo[0] + i + .5, lo[1] + j + .5, lo[2] + k + .5) for k in range(nz)] for j in range(ny)] for i in range(nx)]
    used = [[[False] * nz for _ in range(ny)] for _ in range(nx)]

    def solid(i, j, k):
        return 0 <= i < nx and 0 <= j < ny and 0 <= k < nz and filled[i][j][k]

    out = []
    for i in range(nx):
        for j in range(ny):
            for k in range(nz):
                if not filled[i][j][k] or used[i][j][k]:
                    continue
                k2 = k
                while k2 + 1 < nz and filled[i][j][k2 + 1] and not used[i][j][k2 + 1]:
                    k2 += 1
                j2 = j
                while j2 + 1 < ny and all(filled[i][j2 + 1][kk] and not used[i][j2 + 1][kk] for kk in range(k, k2 + 1)):
                    j2 += 1
                i2 = i
                while i2 + 1 < nx and all(filled[i2 + 1][jj][kk] and not used[i2 + 1][jj][kk]
                                          for jj in range(j, j2 + 1) for kk in range(k, k2 + 1)):
                    i2 += 1
                for a in range(i, i2 + 1):
                    for b in range(j, j2 + 1):
                        for cc in range(k, k2 + 1):
                            used[a][b][cc] = True
                faces = {
                    'west': not all(solid(i - 1, b, cc) for b in range(j, j2 + 1) for cc in range(k, k2 + 1)),
                    'east': not all(solid(i2 + 1, b, cc) for b in range(j, j2 + 1) for cc in range(k, k2 + 1)),
                    'down': not all(solid(a, j - 1, cc) for a in range(i, i2 + 1) for cc in range(k, k2 + 1)),
                    'up': not all(solid(a, j2 + 1, cc) for a in range(i, i2 + 1) for cc in range(k, k2 + 1)),
                    'north': not all(solid(a, b, k - 1) for a in range(i, i2 + 1) for b in range(j, j2 + 1)),
                    'south': not all(solid(a, b, k2 + 1) for a in range(i, i2 + 1) for b in range(j, j2 + 1)),
                }
                out.append(((lo[0] + i, lo[1] + j, lo[2] + k), (lo[0] + i2 + 1, lo[1] + j2 + 1, lo[2] + k2 + 1), faces))
    return out


def rounded(r, west=False, north=False, up=False, grow=0.0):
    """Distance rule for a block whose outward edges are rounded with radius r (facing=north: outward north, plus west
    and/or up for edges and corners); ``grow`` inflates the outward surface (ribs riding over the edge)."""
    x0 = r if west else 0
    z0 = r if north else 0
    y1 = 16 - r if up else 16

    def inside(x, y, z):
        dx = max(x0 - x, 0, x - 16)
        dz = max(z0 - z, 0, z - 16)
        dy = max(0 - y, 0, y - y1)
        return x <= 16 and z <= 16 and y >= 0 and math.sqrt(dx * dx + dy * dy + dz * dz) <= r + grow
    return inside


def mesh(inside, tex_for, lo=(0, 0, 0), hi=(16, 16, 16), shade=True):
    """Boxes of a voxel shape as model elements; tex_for(face) names the texture of each face direction."""
    out = []
    for f, t, faces in voxel_boxes(inside, lo, hi):
        spec = {face: tex_for(face) for face, show in faces.items() if show}
        if spec:
            out.append(box(f, t, spec, shade=shade))
    return out


# ============================================================================================ models

R = 6   # hull edge radius in pixels


def edge_models():
    """Rounded edges: VERTICAL (north+west), ROOF (north+up), ROOF_CORNER (north+west+up); trims plain/rib/light."""
    shapes = {'vertical': dict(west=True, north=True), 'roof': dict(north=True, up=True),
              'roof_corner': dict(west=True, north=True, up=True)}
    texs = {'side': tex('habitat_panel'), 'top': tex('habitat_roof'), 'rib': tex('habitat_rib'),
            'light': tex('habitat_light_strip'), 'inner': tex('habitat_ceiling')}
    for shape, kw in shapes.items():
        for trim in ('plain', 'rib', 'light'):
            dark = trim == 'rib' and shape != 'roof'

            def tf(face, dark=dark):
                if dark:
                    return '#rib'
                return '#top' if face == 'up' else ('#inner' if face == 'down' else '#side')
            els = mesh(rounded(R, **kw), tf)
            if trim == 'rib' and shape == 'roof':
                # the rib rides over the rounded roof edge, 2 px proud, in the middle eight columns
                band = rounded(R, grow=2, **kw)
                els += mesh(lambda x, y, z: 4 <= x <= 12 and band(x, y, z) and not rounded(R, **kw)(x, y, z),
                            lambda face: '#rib', lo=(4, 0, -2), hi=(12, 18, 16))
            if trim == 'light':
                # light strip along the curve at 45 degrees (the outward-and-up point of the profile)
                c = R - R / math.sqrt(2)
                if shape == 'roof':
                    els.append(box((0, 16 - c - 1.5, c - 1.5), (16, 16 - c + 0.5, c + 0.5), {
                        'north': '#light', 'up': '#light', 'east': '#light', 'west': '#light'}, shade=False))
                elif shape == 'vertical':
                    els.append(box((c - 1.5, 0, c - 1.5), (c + 0.5, 16, c + 0.5), {
                        'north': '#light', 'west': '#light', 'up': '#light', 'down': '#light'}, shade=False))
            model(f'habitat_hull_edge_{shape}_{trim}', texs, els)
    v = {}
    for facing, y in FACING_Y:
        for shape in shapes:
            for trim in ('plain', 'rib', 'light'):
                e = {'model': f'starhaven:block/habitat_hull_edge_{shape}_{trim}'}
                if y:
                    e['y'] = y
                v[f'facing={facing},shape={shape},trim={trim}'] = e
    STATES['habitat_hull_edge'] = {'variants': v}


def rib_models():
    texs = {'panel': tex('habitat_panel'), 'rib': tex('habitat_rib'), 'roof': tex('habitat_roof'),
            'ceiling': tex('habitat_ceiling')}
    # wall: protrudes 2 px outside and 1 px inside, eight pixels wide
    wall = [cube('#panel', '#panel', '#panel'),
            box((4, 0, -2), (12, 16, 0), {'north': ('#rib', [4, 0, 12, 16]), 'west': ('#rib', [0, 0, 2, 16]),
                                          'east': ('#rib', [14, 0, 16, 16])}),
            box((4, 0, 16), (12, 16, 17), {'south': ('#rib', [4, 0, 12, 16]), 'west': ('#rib', [0, 0, 1, 16]),
                                           'east': ('#rib', [15, 0, 16, 16])})]
    model('habitat_rib_wall', texs, wall)
    # roof: runs along z (north-south), 2 px above the roof and a 2 px beam under the ceiling

    def roof_bar(x0, x1, z0, z1, rotate):
        r = 90 if rotate else 0
        top_uv = [4, 0, 12, 16]
        return [box((x0, 16, z0), (x1, 18, z1), {'up': ('#rib', top_uv, r), 'west': ('#rib', [0, 0, 16, 2]),
                                                  'east': ('#rib', [0, 0, 16, 2]), 'north': ('#rib', [4, 0, 12, 2]),
                                                  'south': ('#rib', [4, 0, 12, 2])}),
                box((x0, -2, z0), (x1, 0, z1), {'down': ('#rib', top_uv, r), 'west': ('#rib', [0, 0, 16, 2]),
                                                 'east': ('#rib', [0, 0, 16, 2]), 'north': ('#rib', [4, 0, 12, 2]),
                                                 'south': ('#rib', [4, 0, 12, 2])})]
    base = cube('#panel', '#panel', '#panel', up='#roof', down='#ceiling')
    model('habitat_rib_roof', texs, [base] + roof_bar(4, 12, 0, 16, False))
    cross = [base] + roof_bar(4, 12, 0, 16, False)
    cross += [box((0, 16, 4), (4, 18, 12), {'up': ('#rib', [4, 0, 12, 4], 90), 'north': ('#rib', [0, 0, 4, 2]),
                                             'south': ('#rib', [0, 0, 4, 2]), 'west': ('#rib', [4, 0, 12, 2])}),
              box((12, 16, 4), (16, 18, 12), {'up': ('#rib', [4, 12, 12, 16], 90), 'north': ('#rib', [0, 0, 4, 2]),
                                               'south': ('#rib', [0, 0, 4, 2]), 'east': ('#rib', [4, 0, 12, 2])}),
              box((0, -2, 4), (4, 0, 12), {'down': ('#rib', [4, 0, 12, 4], 90), 'north': ('#rib', [0, 0, 4, 2]),
                                            'south': ('#rib', [0, 0, 4, 2]), 'west': ('#rib', [4, 0, 12, 2])}),
              box((12, -2, 4), (16, 0, 12), {'down': ('#rib', [4, 12, 12, 16], 90), 'north': ('#rib', [0, 0, 4, 2]),
                                              'south': ('#rib', [0, 0, 4, 2]), 'east': ('#rib', [4, 0, 12, 2])}),
              box((5, 18, 5), (11, 19, 11), {'up': ('#rib', [5, 2, 11, 8]), 'north': ('#rib', [5, 0, 11, 1]),
                                              'south': ('#rib', [5, 0, 11, 1]), 'west': ('#rib', [5, 0, 11, 1]),
                                              'east': ('#rib', [5, 0, 11, 1])})]
    model('habitat_rib_cross', texs, cross)
    v = {}
    for facing, y in FACING_Y:
        for mount in ('wall', 'roof', 'cross'):
            e = {'model': f'starhaven:block/habitat_rib_{mount}'}
            if y and mount != 'cross':
                e['y'] = y
            v[f'facing={facing},mount={mount}'] = e
    STATES['habitat_rib'] = {'variants': v}


def panel_models():
    inner = {'plain': 'habitat_panel', 'stripe': 'habitat_panel_stripe', 'vent': 'habitat_panel_vent',
             'hatch': 'habitat_panel_stripe'}
    v = {}
    for kind in ('plain', 'stripe', 'vent', 'hatch'):
        outer = 'habitat_panel' if kind == 'plain' else f'habitat_panel_{kind}'
        model(f'habitat_wall_panel_{kind}', {'out': tex(outer), 'in': tex(inner[kind]), 'side': tex('habitat_panel'),
                                             'top': tex('habitat_roof')},
              [cube('#out', '#in', '#side', up='#side', down='#side')])
        for facing, y in FACING_Y:
            e = {'model': f'starhaven:block/habitat_wall_panel_{kind}'}
            if y:
                e['y'] = y
            v[f'facing={facing},kind={kind}'] = e
    STATES['habitat_wall_panel'] = {'variants': v}


RING = ('top', 'bottom', 'west', 'east', 'top_west', 'top_east', 'bottom_west', 'bottom_east')


def _ring_dirs(part):
    """(side of the opening in model x: +1 opening at +x, -1 at -x, 0 none; in y: +1 opening above ...)."""
    ox = {'west': 1, 'east': -1}.get(part.split('_')[-1], 0)
    oy = {'top': -1, 'bottom': 1}.get(part.split('_')[0], 0)
    return ox, oy


def collar_models():
    """Raised collar ring round a port: outside, a 2 px graphite plate 12 px wide round the opening (its outer corners
    are quarter circles, so the ring reads round) with a teal seal lip 1 px prouder on the edge of the opening; inside,
    a slim door frame (jambs, lintel and sill, 7 px); the faces towards the opening are the tunnel lining."""
    texs = {'plate': tex('habitat_collar'), 'lip': tex('habitat_collar_lip'), 'side': tex('habitat_collar_side'),
            'panel': tex('habitat_panel')}
    band, frame = 12, 7
    v = {}
    for part in RING:
        ox, oy = _ring_dirs(part)
        faces = {'north': '#panel', 'south': '#panel', 'west': '#side', 'east': '#side', 'up': '#side', 'down': '#side'}
        els = [box((0, 0, 0), (16, 16, 16), faces)]
        cx_ = 16 if ox > 0 else 0
        cy_ = 16 if oy > 0 else 0

        def plate(x, y, z, ox=ox, oy=oy, cx_=cx_, cy_=cy_):
            if ox and oy:
                return math.hypot(x - cx_, y - cy_) <= band
            if ox:
                return abs(x - cx_) <= band
            return abs(y - cy_) <= band
        els += mesh(plate, lambda face: '#plate', lo=(0, 0, -2), hi=(16, 16, 0))
        lips = {'north': '#lip', 'west': '#lip', 'east': '#lip', 'up': '#lip', 'down': '#lip'}
        lx = (13, 16) if ox > 0 else (0, 3)
        ly = (13, 16) if oy > 0 else (0, 3)
        if ox and oy:
            els.append(box((lx[0], ly[0], -3), (lx[1], ly[1], -2), lips))
        elif ox:
            els.append(box((lx[0], 0, -3), (lx[1], 16, -2), lips))
        else:
            els.append(box((0, ly[0], -3), (16, ly[1], -2), lips))
        inner = {'south': '#plate', 'west': '#plate', 'east': '#plate', 'up': '#plate', 'down': '#plate'}
        if ox:
            x0 = 16 - frame if ox > 0 else 0
            els.append(box((x0, 0, 16), (x0 + frame, 16, 17), inner))
        if oy:
            y0 = 16 - frame if oy > 0 else 0
            els.append(box((0, y0, 16), (16, y0 + frame, 17), inner))
        model(f'habitat_collar_{part}', texs, els)
        for facing, y in FACING_Y:
            e = {'model': f'starhaven:block/habitat_collar_{part}'}
            if y:
                e['y'] = y
            v[f'facing={facing},part={part}'] = e
    STATES['habitat_collar'] = {'variants': v}


def hazard_models():
    """Airlock door frame: white wall panel with a raised yellow-black hazard band (6 px, 1 px proud) along the door's
    sides and over its top, on both faces of the wall; the top piece carries the amber lamp above the band."""
    texs = {'hz': tex('habitat_hazard'), 'lamp': tex('habitat_airlock_lamp'), 'panel': tex('habitat_panel'),
            'side': tex('habitat_collar_side')}
    width = 6
    v = {}
    for part in ('top', 'west', 'east', 'top_west', 'top_east'):
        ox, oy = _ring_dirs(part)
        els = [box((0, 0, 0), (16, 16, 16), {'north': '#panel', 'south': '#panel', 'west': '#side', 'east': '#side',
                                             'up': '#side', 'down': '#side'})]
        for z0, z1 in ((-1, 0), (16, 17)):
            band = {'north' if z0 < 0 else 'south': '#hz', 'west': '#hz', 'east': '#hz', 'up': '#hz', 'down': '#hz'}
            if ox:
                x0 = 16 - width if ox > 0 else 0
                y1 = width if oy else 16
                els.append(box((x0, 0, z0), (x0 + width, y1, z1), band))
            if oy and not ox:
                els.append(box((0, 0, z0), (16, width, z1), band))
            if part == 'top':
                face = 'north' if z0 < 0 else 'south'
                zz = (-2, -1) if z0 < 0 else (17, 18)
                els.append(box((4, 8, z0 if z0 < 0 else 16), (12, 14, 0 if z0 < 0 else 17),
                               {face: ('#lamp', [4, 4, 12, 10]), 'west': ('#lamp', [0, 4, 1, 10]), 'east': ('#lamp', [0, 4, 1, 10]),
                                'up': ('#lamp', [4, 3, 12, 4]), 'down': ('#lamp', [4, 10, 12, 11])}))
                els.append(box((5, 9, zz[0]), (11, 13, zz[1]), {face: ('#lamp', [5, 6, 11, 10]), 'west': ('#lamp', [0, 6, 1, 10]),
                                                               'east': ('#lamp', [0, 6, 1, 10]), 'up': ('#lamp', [5, 5, 11, 6]),
                                                               'down': ('#lamp', [5, 10, 11, 11])}, shade=False))
        model(f'habitat_hazard_frame_{part}', texs, els)
        for facing, y in FACING_Y:
            e = {'model': f'starhaven:block/habitat_hazard_frame_{part}'}
            if y:
                e['y'] = y
            v[f'facing={facing},part={part}'] = e
    STATES['habitat_hazard_frame'] = {'variants': v}


def base_models():
    texs = {'base': tex('habitat_base'), 'g': tex('habitat_rib'), 'floor': tex('habitat_floor')}
    v = {}
    for corner in (False, True):
        for leg in (False, True):
            els = [box((0, 0, 0), (16, 16, 16), {'north': '#base', 'west': '#base' if corner else '#g', 'east': '#g',
                                                 'south': '#g', 'up': '#g', 'down': '#g'})]
            if leg:
                # a support strut down to a foot pad (hidden inside the ground where the ground is there)
                els.append(box((6, -14, 6), (10, 0, 10), {k: ('#g', [6, 2, 10, 16]) for k in ('north', 'south', 'west', 'east')}))
                els.append(box((5, -3, 5), (11, -1, 11), {k: ('#g', [5, 0, 11, 2]) for k in ('north', 'south', 'west', 'east')}))
                els.append(box((4, -16, 4), (12, -14, 12), {'up': ('#g', [4, 4, 12, 12]), 'down': ('#g', [4, 4, 12, 12]),
                                                            'north': ('#g', [4, 0, 12, 2]), 'south': ('#g', [4, 0, 12, 2]),
                                                            'west': ('#g', [4, 0, 12, 2]), 'east': ('#g', [4, 0, 12, 2])}))
            name = 'habitat_base' + ('_corner' if corner else '') + ('_leg' if leg else '')
            model(name, texs, els)
            for facing, y in FACING_Y:
                e = {'model': f'starhaven:block/{name}'}
                if y:
                    e['y'] = y
                v[f'corner={str(corner).lower()},facing={facing},leg={str(leg).lower()}'] = e
    STATES['habitat_base'] = {'variants': v}


def floor_models():
    v = {}
    for corner in (False, True):
        name = 'habitat_floor_trim' + ('_corner' if corner else '')
        model(name, {'top': tex(name), 'side': tex('habitat_floor')},
              [box((0, 0, 0), (16, 16, 16), {'up': ('#top', [0, 0, 16, 16]), 'down': '#side', 'north': '#side',
                                             'south': '#side', 'west': '#side', 'east': '#side'})])
        for facing, y in FACING_Y:
            e = {'model': f'starhaven:block/{name}'}
            if y:
                e['y'] = y
            v[f'corner={str(corner).lower()},facing={facing}'] = e
    STATES['habitat_floor_trim'] = {'variants': v}


def roof_models():
    model('habitat_roof', {'top': tex('habitat_roof'), 'in': tex('habitat_ceiling'), 'side': tex('habitat_panel')},
          [cube('#side', '#side', '#side', up='#top', down='#in')])
    STATES['habitat_roof'] = {'variants': {'': {'model': 'starhaven:block/habitat_roof'}}}
    model('habitat_ceiling_light', {'top': tex('habitat_roof_light'), 'in': tex('habitat_light'), 'side': tex('habitat_panel')},
          [cube('#side', '#side', '#side', up='#top', down='#in')])
    STATES['habitat_ceiling_light'] = {'variants': {'': {'model': 'starhaven:block/habitat_ceiling_light'}}}


def port_models():
    v = {}
    for p in range(9):
        name = f'habitat_port_{p}'
        model(name, {'out': tex(name), 'side': tex('habitat_collar_side')},
              [box((0, 0, 0), (16, 16, 16), {'north': ('#out', [0, 0, 16, 16]), 'south': ('#out', [16, 0, 0, 16]),
                                             'west': '#side', 'east': '#side', 'up': '#side', 'down': '#side'})])
    for facing, y in FACING_Y:
        for p in range(10):
            e = {'model': f'starhaven:block/habitat_port_{p}' if p < 9 else 'starhaven:block/habitat_port'}
            if y and p < 9:
                e['y'] = y
            v[f'facing={facing},part={p}'] = e
    STATES['habitat_port'] = {'variants': v}


def window_models():
    """Multipart: the pane in the middle of the wall, and a 3 px frame (full wall depth) on each flagged side."""
    texs = {'pane': tex('habitat_window_pane'), 'frame': tex('habitat_window_frame')}
    fr = '#frame'
    model('habitat_window_pane_z', texs, [box((0, 0, 7), (16, 16, 9), {'north': '#pane', 'south': '#pane', 'west': '#pane',
                                                                     'east': '#pane', 'up': '#pane', 'down': '#pane'})])
    model('habitat_window_pane_x', texs, [box((7, 0, 0), (9, 16, 16), {'north': '#pane', 'south': '#pane', 'west': '#pane',
                                                                     'east': '#pane', 'up': '#pane', 'down': '#pane'})])
    all6 = {k: fr for k in FACES6}
    parts = {
        'z': {'up': ((0, 13, 0), (16, 16, 16)), 'down': ((0, 0, 0), (16, 3, 16)),
              'west': ((0, 0, 0), (3, 16, 16)), 'east': ((13, 0, 0), (16, 16, 16))},
        'x': {'up': ((0, 13, 0), (16, 16, 16)), 'down': ((0, 0, 0), (16, 3, 16)),
              'north': ((0, 0, 0), (16, 16, 3)), 'south': ((0, 0, 13), (16, 16, 16))},
    }
    mp = []
    for axis in ('x', 'z'):
        mp.append({'when': {'axis': axis}, 'apply': {'model': f'starhaven:block/habitat_window_pane_{axis}'}})
        for side, (f, t) in parts[axis].items():
            name = f'habitat_window_frame_{axis}_{side}'
            model(name, texs, [box(f, t, all6)])
            mp.append({'when': {'axis': axis, side: 'true'}, 'apply': {'model': f'starhaven:block/{name}'}})
    STATES['habitat_window'] = {'multipart': mp}


def dome_models():
    texs = {'pane': tex('habitat_dome_pane'), 'bar': tex('habitat_window_frame'), 'rib': tex('habitat_rib'),
            'light': tex('habitat_light')}
    pane = box((0, 14, 0), (16, 15, 16), {'up': '#pane', 'down': '#pane', 'north': '#pane', 'south': '#pane',
                                          'west': '#pane', 'east': '#pane'})
    bar_z = box((6, 13, 0), (10, 16, 16), {'up': ('#rib', [4, 0, 12, 16]), 'down': ('#rib', [4, 0, 12, 16]),
                                           'west': ('#bar', [0, 0, 16, 3]), 'east': ('#bar', [0, 0, 16, 3])})
    bar_x = box((0, 13, 6), (16, 16, 10), {'up': ('#rib', [4, 0, 12, 16], 90), 'down': ('#rib', [4, 0, 12, 16], 90),
                                           'north': ('#bar', [0, 0, 16, 3]), 'south': ('#bar', [0, 0, 16, 3])})
    L = 8 * math.sqrt(2)

    def diag(angle):
        return box((8 - L, 13, 6.5), (8 + L, 16, 9.5), {'up': ('#rib', [0, 4, 16, 11]), 'down': ('#rib', [0, 4, 16, 11]),
                                                        'north': ('#bar', [0, 0, 16, 3]), 'south': ('#bar', [0, 0, 16, 3])},
                   rot=((8, 14.5, 8), 'y', angle))
    hub = box((4, 12, 4), (12, 17, 12), {'up': ('#bar', [4, 4, 12, 12]), 'down': ('#bar', [4, 4, 12, 12]),
                                         'north': ('#bar', [4, 0, 12, 5]), 'south': ('#bar', [4, 0, 12, 5]),
                                         'west': ('#bar', [4, 0, 12, 5]), 'east': ('#bar', [4, 0, 12, 5])})
    # the sloped edge: a pane from the wall's outer top edge (z 0, y 0) up to the roof (z 16, y 16)
    slope = box((0, 7.5, 8 - L), (16, 8.5, 8 + L), {'up': ('#pane', [0, 0, 16, 16]), 'down': ('#pane', [0, 0, 16, 16])},
                rot=((8, 8, 8), 'x', -45))
    slope_rib = box((6, 8.5, 8 - L), (10, 10.5, 8 + L), {'up': ('#rib', [4, 0, 12, 16]), 'west': ('#bar', [0, 0, 16, 2]),
                                                          'east': ('#bar', [0, 0, 16, 2]), 'down': ('#rib', [4, 0, 12, 16])},
                    rot=((8, 8, 8), 'x', -45))
    sill = box((0, 0, 0), (16, 2, 3), {'north': ('#bar', [0, 13, 16, 15]), 'up': ('#bar', [0, 0, 16, 3]),
                                       'down': ('#bar', [0, 0, 16, 3])})
    # a lamp node in the glazing: graphite housing on top, a warm diffuser underneath (the glass roofs' lights)
    node = box((4, 12, 4), (12, 16.5, 12), {'up': ('#bar', [4, 4, 12, 12]), 'north': ('#bar', [4, 0, 12, 4]),
                                            'south': ('#bar', [4, 0, 12, 4]), 'west': ('#bar', [4, 0, 12, 4]),
                                            'east': ('#bar', [4, 0, 12, 4])})
    lens = box((5, 11, 5), (11, 12, 11), {'down': ('#light', [5, 5, 11, 11]), 'north': ('#light', [5, 3, 11, 4]),
                                          'south': ('#light', [5, 3, 11, 4]), 'west': ('#light', [5, 3, 11, 4]),
                                          'east': ('#light', [5, 3, 11, 4])}, shade=False)
    shapes = {
        'lamp': [pane, bar_z, bar_x, node, lens], 'lamp_diagonal': [pane, diag(-45), node, lens],
        'flat': [pane], 'bar': [pane, bar_z], 'cross': [pane, bar_z, bar_x], 'diagonal': [pane, diag(-45)],
        'hub': [pane, bar_z, bar_x, diag(-45), diag(45), hub], 'slope': [slope, sill], 'slope_rib': [slope, slope_rib, sill],
    }
    v = {}
    for shape, els in shapes.items():
        model(f'habitat_dome_glass_{shape}', texs, json.loads(json.dumps(els)))
        for facing, y in FACING_Y:
            e = {'model': f'starhaven:block/habitat_dome_glass_{shape}'}
            if y:
                e['y'] = y
            v[f'facing={facing},shape={shape}'] = e
    STATES['habitat_dome_glass'] = {'variants': v}


def build_models():
    edge_models()
    rib_models()
    panel_models()
    collar_models()
    hazard_models()
    base_models()
    floor_models()
    roof_models()
    port_models()
    window_models()
    dome_models()


LANG = {
    'habitat_hull_edge': 'Habitat Hull Edge', 'habitat_rib': 'Habitat Rib', 'habitat_wall_panel': 'Habitat Wall Panel',
    'habitat_collar': 'Habitat Port Collar', 'habitat_hazard_frame': 'Airlock Door Frame', 'habitat_base': 'Habitat Base',
    'habitat_floor_trim': 'Habitat Floor Trim', 'habitat_roof': 'Habitat Roof', 'habitat_ceiling_light': 'Habitat Ceiling Light',
    'habitat_window': 'Habitat Window Frame', 'habitat_dome_glass': 'Habitat Dome Glass',
}


def write_lang():
    path = os.path.join(ASSETS, 'lang', 'en_us.json')
    with open(path) as f:
        lang = json.load(f)
    changed = False
    for k, v in LANG.items():
        key = f'block.starhaven.{k}'
        if lang.get(key) != v:
            lang[key] = v
            changed = True
    if changed:
        with open(path, 'w') as f:
            json.dump(dict(sorted(lang.items())), f, indent=2, ensure_ascii=False)
            f.write('\n')


def check_models(images):
    problems = []
    for name, m in MODELS.items():
        for e in m['elements']:
            for k in range(3):
                if not (-16 <= e['from'][k] <= 32 and -16 <= e['to'][k] <= 32):
                    problems.append(f'{name}: element outside -16..32')
            for face, d in e['faces'].items():
                ref = d['texture'][1:]
                if ref not in m['textures']:
                    problems.append(f'{name}: {face} uses undefined #{ref}')
                elif m['textures'][ref].split('/')[-1] not in images:
                    problems.append(f'{name}: missing texture {m["textures"][ref]}')
                if any(u < 0 or u > 16 for u in d['uv']):
                    problems.append(f'{name}: uv {d["uv"]} outside 0..16')
    return problems


# ============================================================================================ contact sheet

def contact_sheet(textures, port_big, renders):
    try:
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 12)
    except OSError:
        font = ImageFont.load_default()
    cols = 8
    cell = 16 * 8 + 24
    rows = (len(textures) + cols - 1) // cols
    rcols = 8
    rcell_w = max(im.width for _, im in renders) + 12
    rcell_h = max(im.height for _, im in renders) + 22
    rrows = (len(renders) + rcols - 1) // rcols
    width = max(cols * cell, rcols * rcell_w, 48 * 6 + 40) + 20
    height = 40 + rows * (cell + 6) + 48 * 6 + 40 + rrows * rcell_h + 40
    sheet = Image.new('RGBA', (width, height), (226, 230, 234, 255))
    d = ImageDraw.Draw(sheet)
    d.text((10, 10), 'Starhaven Stage 3.5 habitat hull - textures at 8x, the 3x3 port hatch at 6x, model renders '
                     '(facing north = outside, seen from the north-west)', fill=INK, font=font)
    for i, (name, im) in enumerate(textures):
        x, y = 10 + (i % cols) * cell, 34 + (i // cols) * (cell + 6)
        if name in TRANSLUCENT:
            bg = Image.new('RGBA', (128, 128), (40, 46, 54, 255))
            bg.alpha_composite(im.resize((128, 128), Image.NEAREST))
            sheet.paste(bg, (x, y))
        else:
            sheet.paste(im.resize((128, 128), Image.NEAREST), (x, y))
        d.text((x, y + 130), name.replace('habitat_', ''), fill=INK, font=font)
    y0 = 34 + rows * (cell + 6) + 6
    sheet.paste(port_big.image().resize((48 * 6, 48 * 6), Image.NEAREST), (10, y0))
    d.text((48 * 6 + 20, y0), 'habitat_port_0..8: one drawing, nine tiles', fill=INK, font=font)
    y0 += 48 * 6 + 20
    for i, (lbl, im) in enumerate(renders):
        x, y = 10 + (i % rcols) * rcell_w, y0 + (i // rcols) * rcell_h
        sheet.alpha_composite(im, (x, y))
        d.text((x, y + im.height + 2), lbl, fill=INK, font=font)
    return sheet


RENDERS = [
    ('edge vertical rib', 'habitat_hull_edge_vertical_rib'), ('edge vertical', 'habitat_hull_edge_vertical_plain'),
    ('roof edge', 'habitat_hull_edge_roof_plain'), ('roof edge light', 'habitat_hull_edge_roof_light'),
    ('roof edge rib', 'habitat_hull_edge_roof_rib'), ('roof corner rib', 'habitat_hull_edge_roof_corner_rib'),
    ('roof corner', 'habitat_hull_edge_roof_corner_plain'), ('rib wall', 'habitat_rib_wall'),
    ('rib roof', 'habitat_rib_roof'), ('rib cross', 'habitat_rib_cross'), ('panel vent', 'habitat_wall_panel_vent'),
    ('panel hatch', 'habitat_wall_panel_hatch'), ('collar top', 'habitat_collar_top'),
    ('collar west', 'habitat_collar_west'), ('collar top_west', 'habitat_collar_top_west'),
    ('collar bottom_east', 'habitat_collar_bottom_east'), ('hazard top', 'habitat_hazard_frame_top'),
    ('hazard west', 'habitat_hazard_frame_west'), ('base corner leg', 'habitat_base_corner_leg'),
    ('floor trim corner', 'habitat_floor_trim_corner'), ('ceiling light', 'habitat_ceiling_light'),
    ('dome flat', 'habitat_dome_glass_flat'), ('dome diagonal', 'habitat_dome_glass_diagonal'),
    ('dome hub', 'habitat_dome_glass_hub'), ('dome slope rib', 'habitat_dome_glass_slope_rib'),
    ('port 4', 'habitat_port_4'),
]


def save(c, name):
    path = os.path.join(TEX, 'block', name + '.png')
    img = c.image() if isinstance(c, Canvas) else c
    img.save(path)
    return img


def main():
    textures = [(n, save(fn(), n)) for n, fn in BLOCK_TEX]
    big, tiles = port_tiles()
    textures += [(n, save(t, n)) for n, t in tiles]
    for n, im in textures:
        alphas = {p[3] for p in im.get_flattened_data()}
        if n not in TRANSLUCENT and alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    build_models()
    for name, m in MODELS.items():
        write_json(os.path.join(ASSETS, 'models/block', name + '.json'), m)
    for block, st in STATES.items():
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'), st)
    write_lang()
    images = dict(textures)
    for extra in ('habitat_floor', 'habitat_light', 'habitat_port'):
        images[extra] = Image.open(os.path.join(TEX, 'block', extra + '.png')).convert('RGBA')
    for p in check_models(images):
        print('  CHECK', p)
    renders = [(lbl, render_model(MODELS[m], images, scale=5, view=(-0.75, 0.8, -1.0))) for lbl, m in RENDERS]
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(textures, big, renders)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_habitat.png'))
    print(f'wrote {len(textures)} textures, {len(MODELS)} models, {len(STATES)} blockstates, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
