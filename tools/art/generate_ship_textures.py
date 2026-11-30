#!/usr/bin/env python3
"""Exterior models of the crewed spacecraft: one geometry, four outputs.

Run:  python3 tools/art/generate_ship_textures.py

The geometry of the Exploration Shuttle and the Industrial Freighter is defined once, below, as a tree of boxes in
*ship space*. From that single description this script

  1. packs every box's Minecraft box-UV patch into an atlas,
  2. paints each texel of each face (it knows where every texel sits on the ship, so panel lines, liveries, windows,
     soot and hazard markings line up across boxes),
  3. paints the emissive layers (steady lights, strobes, engine thrust) rendered additively by the client,
  4. writes src/main/java/com/starboundfrontier/client/ship/ShipGeometry.java (the LayerDefinitions, so model UVs
     and texture can never drift apart), and
  5. renders orthographic previews (front / side / top / three-quarter, day and night) plus the atlas into
     docs/art/ship_preview_<name>.png for review.

Ship space (all values in texels, 1 texel = 1/16 block):
  x = port (+) / starboard (-),  y = up from the landing-pad contact plane,  z = aft (+) / nose (-).
Minecraft model space is the same with y flipped (x, -y, z); the renderer applies the usual entity flip
(scale -1, -1, 1) after rotating by 180 - yaw, so model -Z (the nose) faces the entity's yaw.
Rotations are given in degrees in ship space; part rotation order matches ModelPart (Z * Y * X).
"""
import math
import os
import sys
import zlib

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (hexc, blend, STEEL, STEEL_DARK, HAZARD, CRYO, CALORITE, YELLOW, BLACK,  # noqa: E402
                      GLOW_CYAN, GLOW_GREEN, GLOW_RED, HEAT, WHITE, CLEAR, ENAMEL, CARGO, SAFETY, NAVY, ICE)

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
TEX_DIR = os.path.join(ROOT, 'src/main/resources/assets/starbound_frontier/textures/entity')
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starboundfrontier/client/ship/ShipGeometry.java')
DOC_DIR = os.path.join(ROOT, 'docs/art')

LAYERS = ('lights', 'strobe', 'thrust')
GROUPS = ('hull', 'gear', 'plume')

# A few extra ramps for the hulls (outline, dark, mid, light, highlight).
HULL = [hexc('20262c'), hexc('59656f'), hexc('8592a0'), hexc('aab6c2'), hexc('d5dee6')]     # shuttle: light alloy
TILE = [hexc('0f1114'), hexc('1d2126'), hexc('2a3037'), hexc('39414a'), hexc('4c5560')]     # ceramic heat tiles
BELL = [hexc('17140f'), hexc('3a332b'), hexc('5a4f43'), hexc('7d6f5f'), hexc('a8977f')]     # heat-soaked bell alloy
RUBBER = [hexc('0e0e10'), hexc('1c1c20'), hexc('2a2a30'), hexc('3a3a42'), hexc('4c4c56')]
GLASS = CRYO
GLOW_WARM = hexc('fff1c8')
GLOW_WINDOW = (70, 150, 170, 255)      # emissive tint for lit cabin glass (added on top of the albedo)
GLOW_WINDOW_DIM = (28, 66, 80, 255)


# ============================================================================================ geometry

def rot_matrix(rx, ry, rz):
    """ModelPart rotation (radians, model space): Quaternionf.rotationZYX(z, y, x) == Rz * Ry * Rx."""
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    mx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    my = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    mz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return mz @ my @ mx


FLIP = np.diag([1.0, -1.0, 1.0])  # ship <-> model


class Part:
    def __init__(self, name, parent, pivot_ship=(0, 0, 0), rot_ship=(0, 0, 0)):
        self.name = name
        self.parent = parent
        self.children = []
        self.cubes = []
        # model-space pose
        self.pivot = (float(pivot_ship[0]), -float(pivot_ship[1]), float(pivot_ship[2]))
        a, b, c = rot_ship
        self.rot = (-math.radians(a), math.radians(b), -math.radians(c))
        if parent is not None:
            parent.children.append(self)

    def local_matrix(self):
        m = np.eye(4)
        m[:3, :3] = rot_matrix(*self.rot)
        m[:3, 3] = self.pivot
        return m

    def world_matrix(self):
        m = self.local_matrix()
        return m if self.parent is None else self.parent.world_matrix() @ m

    def group(self):
        p = self
        while p.parent is not None and p.parent.parent is not None:
            p = p.parent
        return p.name


class Cube:
    def __init__(self, part, lo_ship, size, mat, tags):
        w, h, d = size
        assert all(isinstance(v, int) and v >= 0 for v in size), size
        self.part = part
        self.size = (w, h, d)
        self.origin = (float(lo_ship[0]), -float(lo_ship[1]) - h, float(lo_ship[2]))  # model-space min corner
        self.mat = mat
        self.tags = dict(tags)
        self.uv = None
        part.cubes.append(self)

    @property
    def name(self):
        return self.part.name

    def patch(self):
        w, h, d = self.size
        return 2 * (d + w), d + h


# Face table: model direction -> (patch offset fn, (fw, fh) fn, start corner fn, U axis, V axis, outward normal).
# Derived from ModelPart.Cube / ModelPart.Polygon (1.21.1): see the module docstring of ShipGeometry.java.
FACES = {
    'down':  (lambda w, h, d: (d, 0),             lambda w, h, d: (w, d), lambda o, s: (o[0], o[1], o[2] + s[2]),
              (1, 0, 0), (0, 0, -1), (0, -1, 0)),
    'up':    (lambda w, h, d: (d + w, 0),         lambda w, h, d: (w, d), lambda o, s: (o[0], o[1] + s[1], o[2] + s[2]),
              (1, 0, 0), (0, 0, -1), (0, 1, 0)),
    'west':  (lambda w, h, d: (0, d),             lambda w, h, d: (d, h), lambda o, s: (o[0], o[1], o[2] + s[2]),
              (0, 0, -1), (0, 1, 0), (-1, 0, 0)),
    'north': (lambda w, h, d: (d, d),             lambda w, h, d: (w, h), lambda o, s: (o[0], o[1], o[2]),
              (1, 0, 0), (0, 1, 0), (0, 0, -1)),
    'east':  (lambda w, h, d: (d + w, d),         lambda w, h, d: (d, h), lambda o, s: (o[0] + s[0], o[1], o[2]),
              (0, 0, 1), (0, 1, 0), (1, 0, 0)),
    'south': (lambda w, h, d: (2 * d + w, d),     lambda w, h, d: (w, h), lambda o, s: (o[0] + s[0], o[1], o[2] + s[2]),
              (-1, 0, 0), (0, 1, 0), (0, 0, 1)),
}


class Ship:
    def __init__(self, key, title):
        self.key = key
        self.title = title
        self.root = Part('root', None)
        self.groups = {g: Part(g, self.root) for g in GROUPS}
        self.names = set()
        self.tex_w = self.tex_h = 0

    def _name(self, name):
        base, i = name, 2
        while name in self.names:
            name = f'{base}_{i}'
            i += 1
        self.names.add(name)
        return name

    def frame(self, parent, name, pivot=(0, 0, 0), rot=(0, 0, 0)):
        parent = self.groups[parent] if isinstance(parent, str) else parent
        return Part(self._name(name), parent, pivot, rot)

    def box(self, parent, name, lo, size, mat, pivot=(0, 0, 0), rot=(0, 0, 0), **tags):
        """A box as its own part. ``lo`` is the min corner relative to ``pivot`` (ship space)."""
        part = self.frame(parent, name, pivot, rot)
        Cube(part, lo, size, mat, tags)
        return part

    def parts(self):
        out, stack = [], [self.root]
        while stack:
            p = stack.pop(0)
            out.append(p)
            stack[0:0] = p.children
        return out

    def cubes(self):
        return [c for p in self.parts() for c in p.cubes]

    # ------------------------------------------------------------------ uv packing
    def pack(self):
        cubes = sorted(self.cubes(), key=lambda c: (-c.patch()[1], -c.patch()[0], c.name))
        for width in (128, 256, 512):
            x = y = shelf = 0
            ok = True
            for c in cubes:
                pw, ph = c.patch()
                if pw > width:
                    ok = False
                    break
                if x + pw > width:
                    x, y, shelf = 0, y + shelf, 0
                c.uv = (x, y)
                x += pw
                shelf = max(shelf, ph)
            height = y + shelf
            if ok and height <= width:
                self.tex_w = width
                self.tex_h = 1 << max(0, (height - 1).bit_length())
                return
        raise SystemExit(f'{self.key}: atlas does not fit in 512x512')


# ============================================================================================ painting

class Ctx:
    """Everything a painter needs about one texel."""
    __slots__ = ('cube', 'mat', 'face', 'i', 'j', 'fw', 'fh', 'p', 'n', 'ship', 'tags')

    @property
    def x(self): return self.p[0]

    @property
    def y(self): return self.p[1]

    @property
    def z(self): return self.p[2]

    @property
    def top(self): return self.n[1] > 0.7

    @property
    def bottom(self): return self.n[1] < -0.7

    @property
    def side(self): return abs(self.n[1]) <= 0.7

    def facing(self, axis, sign):
        return self.n[axis] * sign > 0.7

    def noise(self, salt=0):
        return h32(self.cube.name, self.face, self.i, self.j, salt)

    def wnoise(self, salt=0, cell=1.0):
        """Noise keyed on the world texel, so overlapping faces agree."""
        q = tuple(int(math.floor(v / cell)) for v in self.p)
        return h32(q, salt, self.ship)


def h32(*vals):
    """Deterministic hash noise in [0, 1] (Python's str hash is salted per process)."""
    return zlib.crc32(repr(vals).encode()) / 0xFFFFFFFF


def hl(v):
    return int(math.floor(v))


def metal(c, ramp, lvl=2, bevel=True, grain=0.02):
    if c.bottom:
        lvl -= 1
    col = ramp[lvl]
    if bevel and c.side and c.fh >= 4:
        if c.j == 0:
            col = ramp[min(4, lvl + 1)]
        elif c.j == c.fh - 1:
            col = ramp[max(1, lvl - 1)]
    r = c.noise()
    if r < grain:
        col = ramp[max(1, lvl - 1)]
    elif r > 1 - grain * 0.5:
        col = ramp[min(4, lvl + 1)]
    return col


def stripes(a, b, width=2):
    return ((a + b) // width) % 2 == 0


def hazard(c, a=None, b=None, width=2):
    a = c.i if a is None else a
    b = c.j if b is None else b
    return SAFETY[3] if stripes(a, b, width) else STEEL_DARK[0]


def glass(c, lit=True):
    k = (c.i + c.j) % 11
    col = GLASS[3] if k in (0, 1) else GLASS[2] if k == 2 else GLASS[1]
    if c.j == 0 and c.side:
        col = GLASS[2]
    return col


FONT = {
    'A': '010101111101101', 'B': '110101110101110', 'C': '011100100100011', 'D': '110101101101110',
    'E': '111100110100111', 'F': '111100110100100', 'G': '011100101101011', 'H': '101101111101101',
    'I': '111010010010111', 'K': '101101110101101', 'L': '100100100100111', 'M': '101111111101101',
    'N': '110101101101101', 'O': '010101101101010', 'P': '110101110100100', 'R': '110101110101101',
    'S': '011100010001110', 'T': '111010010010010', 'U': '101101101101111', 'V': '101101101101010',
    'X': '101101010101101', 'Y': '101101010010010', '0': '111101101101111', '1': '010110010010111',
    '2': '110001010100111', '3': '110001010001110', '4': '101101111001001', '5': '111100110001110',
    '6': '011100111101111', '7': '111001010010010', '8': '111101111101111', '9': '111101111001110',
    '-': '000000111000000', ' ': '000000000000000', '.': '000000000000010', '/': '001001010100100',
}


def text_on(text, col, row):
    """True if (col, row) of a 3x5 pixel string is ink (1px letter spacing)."""
    if row < 0 or row > 4 or col < 0:
        return False
    ci, cx = divmod(col, 4)
    if ci >= len(text) or cx == 3:
        return False
    return FONT.get(text[ci], FONT[' '])[row * 3 + cx] == '1'


def text_width(text):
    return len(text) * 4 - 1


def side_u(c):
    """Horizontal coordinate that increases to the viewer's right on a vertical face (world units)."""
    nx, _, nz = c.n
    if abs(nx) >= abs(nz):
        return c.z if nx > 0 else -c.z
    return c.x if nz < 0 else -c.x


# ------------------------------------------------------------------------------------------ shuttle

def paint_shuttle(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}

    if m in ('hull', 'nose'):
        col = metal(c, HULL, 3 if not c.bottom else 2, grain=0.015)
        # panel seams in world space: hull frames, a waterline seam on the sides, a roof seam
        zi = hl(z)
        seams = (-24, -16, -1, 23)
        if c.side and abs(c.n[2]) < 0.7 or c.top:
            if zi in seams:
                col = HULL[1]
            elif zi - 1 in seams and c.side:
                col = HULL[4]
            elif zi + 1 in seams and c.side and hl(y) % 3 == 0:
                col = HULL[4]       # rivet row
        if c.side and abs(c.n[2]) < 0.7 and hl(y) == 14:
            col = HULL[1]
        if c.top and hl(abs(x)) == 6 and z > -10:
            col = HULL[1]
        if c.top and m == 'hull' and 1 <= hl(z) % 6 <= 4 and 8 <= abs(x) < 12 and -8 < z < 20 and y > 33:
            col = HULL[2] if hl(x) % 2 else HULL[1]   # radiator louvres on the shoulders
        # livery: hazard-orange cheat line with a yellow pinstripe, following the nose taper
        if c.side and abs(c.n[2]) < 0.7 and 18 <= y < 21:
            col = HAZARD[3] if hl(y) == 20 else HAZARD[2]
        if c.side and abs(c.n[2]) < 0.7 and 17 <= y < 18:
            col = YELLOW
        if c.facing(2, -1) and 18 <= y < 21:      # the stripe wraps over the nose steps
            col = HAZARD[3] if hl(y) == 20 else HAZARD[2]
        # cabin portholes (2x2) on both sides
        ports = (-13, -9, -5)
        if c.side and abs(c.n[0]) > 0.7 and 24 <= y < 26 and any(p <= z < p + 2 for p in ports):
            col = GLASS[3] if hl(y) == 25 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if c.side and abs(c.n[0]) > 0.7 and (23 <= y < 27) and any(p - 1 <= z < p + 3 for p in ports) \
                and 'lights' not in em:
            col = STEEL[1]
        # registration
        if c.mat == 'hull' and c.side and abs(c.n[0]) > 0.7:
            u0 = 2 if c.n[0] > 0 else -21
            if text_on('XS-01', hl(side_u(c) - u0), hl(28 - y)):
                col = STEEL_DARK[1]
        # wrap-around glazing continues onto the upper nose sides beneath the canopy
        if c.mat == 'nose' and c.side and y >= 24 and z < -15:
            col = glass(c)
            em['lights'] = GLOW_WINDOW_DIM
        # soot behind the belly jets / near the aft engines
        if c.side and y < 14 and c.wnoise(3) < 0.25:
            col = blend(col, TILE[1], 0.5)
        if m == 'nose' and c.facing(2, -1) and z < -39 and 16 <= y < 18 and abs(x) < 2:
            col = GLASS[2] if hl(y) == 17 else GLASS[1]   # docking camera
        return col, em

    if m == 'chin':
        if c.bottom:
            col = TILE[1 + (hl(x) // 4 + hl(z) // 4) % 2]
            return (TILE[0] if hl(x) % 4 == 0 or hl(z) % 4 == 0 else col), em
        return metal(c, HULL, 2), em

    if m == 'tiles':
        tile = (hl(x) // 4 + hl(z) // 4) % 3
        col = TILE[1 + tile] if not c.bottom else TILE[1 + (tile % 2)]
        if hl(x) % 4 == 0 or hl(z) % 4 == 0:
            col = TILE[0]
        # four lift-jet grilles in the belly
        if c.bottom:
            for jx, jz in ((-7, -8), (7, -8), (-7, 18), (7, 18)):
                if abs(x - jx) < 3 and abs(z - jz) < 3:
                    col = STEEL[2] if (abs(x - jx) > 2 or abs(z - jz) > 2) else (STEEL_DARK[0] if hl(z) % 2 == 0 else STEEL_DARK[2])
                    if abs(x - jx) < 2 and abs(z - jz) < 2:
                        em['thrust'] = (255, 150, 60, 255) if hl(z) % 2 else (180, 70, 20, 255)
        if c.side and c.j == 0:
            col = STEEL[1]
        return col, em

    if m == 'canopy':
        if c.face == 'up':      # underside, hidden in the hull
            return STEEL_DARK[1], em
        local_z = z
        frame = c.face == 'south' or local_z > -14 or (c.top and abs(x) >= 11)
        if c.top and abs(abs(x) - 4) < 0.6 and local_z <= -14:
            frame = True        # mullions
        if c.side and c.j == c.fh - 1:
            frame = True        # sill
        if frame:
            col = metal(c, HULL, 3)
            if c.top and local_z > -14 and hl(local_z) == -13:
                col = HULL[1]
            return col, em
        col = glass(c)
        em['lights'] = GLOW_WINDOW
        return col, em

    if m == 'doorframe':
        if not c.facing(2, 1):
            return metal(c, STEEL, 2), em
        i, j, fw, fh = c.i, c.j, c.fw, c.fh
        if i == 0 or i == fw - 1 or j == 0:
            return hazard(c), em
        if i == 1 or i == fw - 2 or j == 1:
            return STEEL_DARK[0], em
        # door leaf: recessed panel, split, porthole, wheel lock
        col = STEEL[2] if j > 2 and i > 2 else STEEL[1]
        if i == fw // 2:
            col = STEEL[1]
        if 4 <= j <= 6 and fw // 2 - 3 <= i <= fw // 2 - 2 or 4 <= j <= 6 and fw // 2 + 1 <= i <= fw // 2 + 2:
            col = GLASS[3] if j == 4 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if j == fh - 6 and i in (fw // 2 - 1, fw // 2 + 1):
            col = SAFETY[3]
        if j == fh - 2:
            col = STEEL_DARK[1]
        if j >= fh - 4 and i in (3, fw - 4):
            col = HAZARD[2]
        return col, em

    if m == 'ladder':
        if c.i in (0, c.fw - 1) and abs(c.n[2]) > 0.7:
            return STEEL[3] if c.j % 4 else STEEL[2], em
        if c.j % 3 == 1 and abs(c.n[2]) > 0.7:
            return STEEL[3], em
        if abs(c.n[2]) <= 0.7 and c.side:
            return STEEL[2], em
        return CLEAR, em

    if m == 'fin':
        col = metal(c, HULL, 3)
        if c.side and abs(c.n[0]) > 0.7:
            if hl(y) in (38, 39):
                col = HAZARD[2]
            if 'lights' in em:
                pass
        return col, em

    if m == 'beacon':
        em['strobe'] = (255, 70, 60, 255)
        return CALORITE[3] if c.top else CALORITE[2], em

    if m == 'dome':
        col = metal(c, STEEL_DARK, 3)
        if c.top and 1 <= c.i <= c.fw - 2 and 1 <= c.j <= c.fh - 2:
            col = GLASS[2] if (c.i + c.j) % 3 else GLASS[3]
            em['lights'] = GLOW_WINDOW_DIM
        return col, em

    if m == 'antenna':
        return (STEEL[4] if c.j == 0 else STEEL[2]), em

    if m == 'rcs':
        col = metal(c, STEEL_DARK, 2, bevel=False)
        if c.side and c.fw >= 2 and c.j in (1,):
            col = BLACK
        return col, em

    if m == 'nacelle':
        col = metal(c, STEEL, 2)
        if c.side and hl(z) in (26, 27):
            col = HAZARD[2]
        if c.side and hl(z) == 30:
            col = STEEL[1]
        return col, em

    if m in ('bell', 'bell_exit'):
        if m == 'bell_exit' and c.facing(2, 1):
            # nozzle exit: rolled rim, dark interior, glowing throat
            cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
            r = max(abs(c.i - cx), abs(c.j - cy))
            if r > cx - 0.6:
                return BELL[3], em
            if r > cx - 1.6:
                return BELL[1], em
            if r < 1.6:
                em['thrust'] = (255, 220, 140, 255)
                return BELL[1], em
            if r < 2.6:
                em['thrust'] = (200, 90, 30, 255)
                return BELL[0], em
            return BLACK, em
        col = metal(c, BELL, 2)
        heat = (z - 32) / 6.0
        if c.side and c.wnoise(9) < 0.3 * heat:
            col = BELL[3]
        if c.side and hl(z) % 2 == 0 and m == 'bell_exit':
            col = blend(col, BELL[1], 0.5)
        return col, em

    if m == 'wing':
        col = metal(c, HULL, 3)
        if c.top:
            # leading-edge walkway hazard band and a "no step" stripe
            if c.j >= c.fh - 2:
                col = hazard(c) if c.j == c.fh - 2 else HULL[4]
            elif c.j <= 1:
                col = HULL[2]
            elif hl(c.i) % 5 == 0 and c.j > 3:
                col = HULL[2]
        if c.side and c.fh <= 3:
            col = HULL[4] if c.j == 0 else HULL[2]
            if c.face == 'north':
                col = STEEL_DARK[2] if c.j else STEEL_DARK[3]   # leading-edge boot
        if c.bottom:
            col = metal(c, TILE, 3, bevel=False)
        return col, em

    if m == 'wingpod':
        col = metal(c, HULL, 3)
        if c.side and c.j == 2:
            col = HAZARD[2]
        return col, em

    if m in ('nav_red', 'nav_green'):
        ramp = CALORITE if m == 'nav_red' else [hexc('0c2410'), hexc('1d5a26'), hexc('2f8f3a'), hexc('6bd66b'), hexc('c4f7c4')]
        em['lights'] = GLOW_RED if m == 'nav_red' else GLOW_GREEN
        return ramp[3] if (c.i + c.j) % 3 else ramp[4], em

    if m == 'mount':
        return metal(c, STEEL_DARK, 2), em

    if m == 'strut':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.side and c.j in (1, 2):
            col = SAFETY[3] if (c.i + c.j) % 2 == 0 else STEEL_DARK[0]
        return col, em

    if m == 'piston':
        return (STEEL[4] if c.i % 2 == 0 else STEEL[3]), em

    if m == 'foot':
        col = metal(c, STEEL_DARK, 2, bevel=False)
        if c.side:
            col = hazard(c, width=1) if c.fh == 1 else col
        if c.bottom:
            col = RUBBER[1]
        return col, em

    if m in ('plume', 'plume_core'):
        return CLEAR, {'thrust': plume_glow(c, core=m == 'plume_core')}

    raise KeyError(m)


def plume_glow(c, core):
    if not c.side:
        return CLEAR
    # distance from the nozzle along the plume (plumes point down: their face V axis runs from nozzle to tip)
    t = (c.j + 0.5) / c.fh
    edge = c.i in (0, c.fw - 1)
    if core:
        k = 1.0 - t ** 1.6
        base = (255, 235, 190)
        diamond = 0.18 if (c.j // 3) % 2 == 0 else 0.0
        k = min(1.0, k + diamond * (1 - t))
    else:
        k = (1.0 - t) ** 1.3 * 0.65
        base = (255, 130, 45)
        if edge:
            k *= 0.5
    flick = 0.85 + 0.3 * h32(c.cube.name, c.j // 2, 5)
    k = max(0.0, min(1.0, k * flick))
    return (int(base[0] * k), int(base[1] * k), int(base[2] * k), 255)


# ------------------------------------------------------------------------------------------ freighter

CONTAINER_RAMPS = {
    'olive': CARGO,
    'orange': HAZARD,
    'navy': NAVY,
    'steel': [hexc('1d232a'), hexc('3b4650'), hexc('5f6e7b'), hexc('8d9caa'), hexc('b7c3cd')],
    'yellow': SAFETY,
    'rust': [hexc('2a120c'), hexc('5c2a1a'), hexc('8a4430'), hexc('b0654a'), hexc('d49276')],
}


def paint_freighter(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}

    if m == 'frame':
        col = metal(c, STEEL_DARK, 3)
        if c.side and 1 <= c.j <= c.fh - 2:
            col = hazard(c, a=hl(side_u(c)), b=hl(-y), width=3)
        if c.bottom:
            col = metal(c, STEEL_DARK, 2, bevel=False)
            # feed lines and manifold
            if hl(x) % 9 == 0 or hl(z) % 9 == 0:
                col = COPPERISH[2]
        return col, em

    if m in ('hullf', 'ring', 'ring_top'):
        if m == 'ring':
            col = metal(c, STEEL_DARK, 3)
            if c.side and c.j == 1:
                col = hazard(c, a=hl(side_u(c)), b=0, width=2)
            return col, em
        if m == 'ring_top':
            col = metal(c, HAZARD, 2)
            if c.side and c.j == c.fh - 1:
                col = HAZARD[1]
            if c.side and hl(side_u(c)) % 6 == 0:
                col = HAZARD[1]
            return col, em
        col = metal(c, STEEL, 2, grain=0.02)
        if c.side:
            u = hl(side_u(c))
            # vertical stiffening ribs, horizontal frames every 10 texels
            if u % 8 == 0:
                col = STEEL[3]
            elif u % 8 == 1:
                col = STEEL[1]
            if hl(y) % 12 == 0:
                col = STEEL[1]
            elif hl(y) % 12 == 1:
                col = STEEL[3]
            # weathering: short vertical drips hanging under the frames
            if hl(y) % 12 > 6 and h32(u, hl(y) // 12, c.n) < 0.12 and u % 8 not in (0, 1):
                col = STEEL[1] if hl(y) % 12 > 8 else blend(col, STEEL[1], 0.5)
            # big stencilled hull number on the front (3x scale, outlined)
            if c.facing(2, -1) and 50 <= y < 67:
                tx, ty = hl(x + 10.5), hl(65 - y)
                ink = text_on('07', tx // 3, ty // 3) if tx >= 0 and ty >= 0 else False
                near = any(text_on('07', (tx + a) // 3, (ty + b) // 3) for a in (-1, 0, 1) for b in (-1, 0, 1)
                           if tx + a >= 0 and ty + b >= 0)
                if ink:
                    col = WHITE if c.noise(2) > 0.08 else ENAMEL[2]
                elif near:
                    col = STEEL_DARK[1]
            # soot from the engines on the lower module
            if y < 26 and c.wnoise(7) < (26 - y) / 10.0:
                col = blend(col, TILE[1], 0.6)
        if c.top:
            col = metal(c, STEEL_DARK, 3)
        return col, em

    if m == 'cab':
        col = metal(c, HAZARD, 3, grain=0.015)
        if c.side:
            if c.j == c.fh - 1:
                col = HAZARD[1]
            front = c.facing(2, -1)
            sidewin = abs(c.n[0]) > 0.7 and z < -7
            if (front and abs(x) < 12 or sidewin) and 75 <= y < 81:
                mull = front and (abs(abs(x) - 4.5) < 0.6) or sidewin and abs(z + 11.5) < 0.6
                if mull or hl(y) == 75:
                    col = HAZARD[1]
                else:
                    col = glass(c)
                    em['lights'] = GLOW_WINDOW
            elif (front and abs(x) < 13 or sidewin) and 74 <= y < 82:
                col = STEEL_DARK[1]
            if abs(c.n[0]) > 0.7 and not sidewin:
                u0 = -6 if c.n[0] > 0 else -9
                if text_on('IF07', hl(side_u(c) - u0), hl(80 - y)):
                    col = STEEL_DARK[0]
                if 73 <= y < 74:
                    col = YELLOW
        if c.top:
            col = metal(c, STEEL, 3)
        return col, em

    if m == 'visor':
        col = metal(c, STEEL_DARK, 3)
        if c.bottom and c.i % 4 == 0:
            col = STEEL_DARK[0]
        return col, em

    if m == 'roof':
        col = metal(c, STEEL, 3)
        if c.top and (c.i % 4 == 1):
            col = STEEL[2]
        return col, em

    if m == 'beacon':
        em['strobe'] = (255, 60, 50, 255)
        return CALORITE[3] if c.top else CALORITE[2], em

    if m == 'antenna':
        return (STEEL[4] if c.j == 0 else STEEL[2]), em

    if m == 'dish':
        col = ENAMEL[3] if c.top else ENAMEL[2]
        if c.top and 2 <= c.i <= 3 and 2 <= c.j <= 3:
            col = STEEL_DARK[1]
        return col, em

    if m == 'post':
        return metal(c, STEEL_DARK, 2), em

    if m == 'flood':
        lens = c.tags.get('lens')
        if lens == 'front' and c.facing(2, -1) or lens == 'down' and c.bottom:
            em['lights'] = GLOW_WARM
            return (WHITE if (c.i + c.j) % 2 else hexc('fff4c0')), em
        return metal(c, STEEL_DARK, 2, bevel=False), em

    if m == 'doorframe':
        if not c.facing(2, -1):
            return metal(c, STEEL_DARK, 2), em
        i, j, fw, fh = c.i, c.j, c.fw, c.fh
        if i == 0 or i == fw - 1 or j == 0:
            return hazard(c), em
        if i == 1 or i == fw - 2 or j == 1:
            return STEEL_DARK[0], em
        col = STEEL[2] if (i > 2 and j > 2) else STEEL[1]
        if 3 <= j <= 5 and 4 <= i <= fw - 5:
            col = GLASS[3] if j == 3 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if j == fh // 2 + 1 and i in (fw - 4,):
            col = SAFETY[3]
        if j == fh - 2:
            col = SAFETY[2] if i % 2 else STEEL_DARK[0]
        return col, em

    if m == 'ladder':
        if c.i in (0, c.fw - 1) and abs(c.n[2]) > 0.7:
            return SAFETY[3] if c.j % 6 < 3 else SAFETY[2], em
        if c.j % 3 == 1 and abs(c.n[2]) > 0.7:
            return STEEL[3], em
        if abs(c.n[2]) <= 0.7 and c.side:
            return SAFETY[2], em
        return CLEAR, em

    if m == 'truss':
        # lattice girder: solid chords on the face edges, a zig-zag web between, open elsewhere (cutout)
        fw, fh = c.fw, c.fh
        if c.top or c.bottom:
            return metal(c, STEEL_DARK, 3, bevel=False), em
        if c.i == 0 or c.i == fw - 1:
            return (STEEL_DARK[3] if c.j % 8 else STEEL_DARK[2]), em
        period = 2 * (fw - 2)
        k = c.j % period
        web = k if k < fw - 2 else period - 1 - k
        if c.i - 1 == web or c.j % period == 0:
            return STEEL_DARK[3], em
        return CLEAR, em

    if m == 'beam':
        col = metal(c, STEEL_DARK, 3)
        if c.side and abs(c.n[0]) > 0.7:
            col = hazard(c, a=hl(side_u(c)), b=c.j, width=2) if 1 <= c.j <= c.fh - 2 else STEEL_DARK[2]
        return col, em

    if m == 'container':
        ramp = CONTAINER_RAMPS[c.tags['paint']]
        outward = abs(c.n[0]) > 0.7 and c.n[0] * x > 0
        col = ramp[2]
        if c.side:
            if abs(c.n[0]) > 0.7:
                # corrugated long side
                col = ramp[3] if c.i % 2 == 0 else ramp[2]
                if c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1):
                    col = ramp[1]
                if outward:
                    code = c.tags['code']
                    u0 = 3
                    if 2 <= c.j <= 6 and text_on(code, c.i - u0, c.j - 2):
                        col = WHITE if c.noise(1) > 0.1 else ramp[3]
                    # hazard placard
                    if c.tags.get('placard') and c.fw - 7 <= c.i <= c.fw - 4 and c.fh - 6 <= c.j <= c.fh - 3:
                        col = hexc('e8e8e8') if (c.i + c.j) % 2 else HAZARD[3]
                        if c.i in (c.fw - 7, c.fw - 4) or c.j in (c.fh - 6, c.fh - 3):
                            col = HAZARD[1]
            else:
                # door end: two leaves with locking bars
                col = ramp[2]
                if c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1):
                    col = ramp[1]
                elif c.i == c.fw // 2:
                    col = ramp[1]
                elif c.i in (2, c.fw - 3):
                    col = STEEL[3]
            # corner castings
            if (c.i in (0, c.fw - 1)) and (c.j in (0, c.fh - 1)):
                col = STEEL_DARK[1]
        else:
            col = ramp[2] if (c.i // 3) % 2 else ramp[1]
        if c.noise(3) < 0.04:
            col = ramp[1]
        return col, em

    if m in ('pod', 'pod_cap'):
        col = metal(c, ICE, 2, bevel=False, grain=0.03)
        if c.side:
            if hl(y) % 12 in (0,):
                col = STEEL_DARK[2]
            elif hl(y) % 12 == 1:
                col = STEEL_DARK[3]
            if 44 <= y < 49 and m == 'pod' and abs(c.n[2]) > 0.7 and c.fw >= 10:
                col = HAZARD[2] if hl(y) != 46 else WHITE
            if m == 'pod' and c.fw <= 6 and abs(c.n[2]) <= 0.7 and 30 <= y < 40 and c.i == 2:
                col = STEEL[3]  # level gauge
        if m == 'pod_cap':
            col = metal(c, STEEL, 3, bevel=False)
            if c.top and c.i in (2, 3) and c.j in (2, 3):
                col = HAZARD[2]
        return col, em

    if m == 'pump':
        col = metal(c, STEEL_DARK, 3)
        if c.side and c.j % 2 == 0:
            col = COPPERISH[2] if c.i % 3 == 0 else col
        return col, em

    if m in ('bell', 'bell_exit'):
        if m == 'bell_exit' and c.bottom:
            cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
            r = max(abs(c.i - cx), abs(c.j - cy))
            if r > cx - 0.6:
                return BELL[3], em
            if r > cx - 1.6:
                return BELL[1], em
            if r < 1.1:
                em['thrust'] = (255, 225, 150, 255)
                return BELL[1], em
            if r < 2.2:
                em['thrust'] = (210, 95, 30, 255)
                return BELL[0], em
            return BLACK, em
        col = metal(c, BELL, 2)
        heat = (14 - y) / 10.0
        if c.side and c.wnoise(9) < 0.35 * heat:
            col = BELL[3]
        if c.side and m == 'bell_exit' and c.j % 2 == 1:
            col = blend(col, BELL[1], 0.5)
        if c.side and m == 'bell' and c.j == 0:
            col = COPPERISH[2]
        return col, em

    if m == 'arm':
        col = metal(c, STEEL_DARK, 3)
        if c.side and abs(c.n[1]) < 0.7 and 1 <= c.j <= c.fh - 2 and c.fw > 6:
            # lightening holes along the arm
            if c.i % 4 in (1, 2) and 2 <= c.i <= c.fw - 3:
                col = STEEL_DARK[0]
        return col, em

    if m == 'strut':
        col = metal(c, STEEL, 3, grain=0.05)
        if c.side and 8 <= y < 14:
            col = hazard(c, a=c.i, b=-hl(y), width=2)
        if c.side and c.j == 0:
            col = STEEL[4]
        return col, em

    if m == 'piston':
        return (STEEL[4] if c.i % 2 == 0 else STEEL[3]), em

    if m == 'brace':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.side and c.j > c.fh * 0.55:
            col = STEEL[4] if c.i % 2 == 0 else STEEL[3]  # chrome ram of the hydraulic brace
        return col, em

    if m == 'foot':
        col = metal(c, STEEL_DARK, 2, bevel=False)
        if c.side and c.fh >= 2:
            col = hazard(c, width=2)
        if c.bottom:
            col = RUBBER[1]
        if c.top and (c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1)):
            col = STEEL_DARK[3]
        return col, em

    if m in ('plume', 'plume_core'):
        return CLEAR, {'thrust': plume_glow(c, core=m == 'plume_core')}

    raise KeyError(m)


COPPERISH = [hexc('2b150a'), hexc('6e3a1c'), hexc('a8602e'), hexc('d98f52'), hexc('f7c290')]


# ============================================================================================ ship designs

def build_shuttle():
    s = Ship('exploration_shuttle', 'Exploration Shuttle')
    H = 'hull'
    # --- fuselage, belly and the stepped, tapering nose
    s.box(H, 'belly', (-12, 8, -20), (24, 3, 46), 'tiles')
    s.box(H, 'chin', (-9, 10, -31), (18, 3, 15), 'chin')
    s.box(H, 'fuselage', (-14, 11, -16), (28, 18, 44), 'hull')
    s.box(H, 'shoulder', (-13, 29, -16), (26, 4, 44), 'hull')
    s.box(H, 'spine', (-10, 33, -10), (20, 3, 36), 'hull')
    s.box(H, 'nose_1', (-13, 12, -24), (26, 17, 8), 'nose')
    s.box(H, 'nose_2', (-11, 13, -31), (22, 13, 7), 'nose')
    s.box(H, 'nose_3', (-8, 14, -36), (16, 9, 5), 'nose')
    s.box(H, 'nose_4', (-5, 15, -40), (10, 6, 4), 'nose')
    # --- wrap-around canopy: one glazed slab pitched down along the nose
    s.box(H, 'canopy', (-12, -5, -22), (24, 5, 22), 'canopy', pivot=(0, 36, -10), rot=(-25.5, 0, 0))
    # --- dorsal fin (stepped sweep), strobe, sensors
    s.box(H, 'fin_a', (-1, 36, 10), (2, 3, 16), 'fin')
    s.box(H, 'fin_b', (-1, 39, 15), (2, 2, 11), 'fin')
    s.box(H, 'fin_c', (-1, 41, 19), (2, 2, 7), 'fin')
    s.box(H, 'fin_strobe', (-1, 43, 22), (2, 1, 3), 'beacon')
    s.box(H, 'sensor_dome', (-3, 36, -7), (6, 2, 6), 'dome')
    s.box(H, 'antenna', (6, 36, 4), (1, 6, 1), 'antenna')
    s.box(H, 'antenna_b', (-7, 36, 6), (1, 4, 1), 'antenna')
    # --- RCS quads at the four hull corners
    for side in (1, -1):
        for zc in (-14, 22):
            s.box(H, 'rcs', (14 if side > 0 else -16, 27, zc), (2, 3, 3), 'rcs')
    # --- aft airlock between the engines, boarding ladder
    s.box(H, 'airlock', (-6, 11, 28), (12, 17, 1), 'doorframe')
    s.box(H, 'ladder', (-3, 0, 29), (6, 11, 1), 'ladder')
    # --- twin main engines: nacelle, neck, flaring bell
    for side in (1, -1):
        cx = 11 * side
        s.box(H, 'nacelle', (cx - 4, 18, 24), (8, 8, 8), 'nacelle')
        s.box(H, 'bell_neck', (cx - 3, 19, 32), (6, 6, 2), 'bell')
        s.box(H, 'bell_mid', (cx - 4, 18, 34), (8, 8, 2), 'bell')
        s.box(H, 'bell_exit', (cx - 5, 17, 36), (10, 10, 2), 'bell_exit')
    # --- swept stub wings with tip pods, nav lights (red port, green starboard) and winglets
    for side in (1, -1):
        wing = s.box(H, 'wing', (-1 if side > 0 else -14, 0, 0), (15, 3, 16), 'wing',
                     pivot=(13 * side, 15, 0), rot=(0, -28 * side, 6 * side))
        s.box(wing, 'wing_pod', (13 if side > 0 else -16, -1, 2), (3, 5, 12), 'wingpod')
        s.box(wing, 'nav_light', (13 if side > 0 else -16, 0, 0), (3, 3, 2), 'nav_red' if side > 0 else 'nav_green')
        s.box(wing, 'winglet', (14 if side > 0 else -15, 4, 7), (1, 5, 7), 'fin')
    # --- four landing legs (gear group retracts as a unit), mounts stay on the hull
    gamma, length, piston = 18.0, 6, 3
    pivot_y = 1 + (length + piston) * math.cos(math.radians(gamma))
    for side in (1, -1):
        for zc in (-12, 18):
            s.box(H, 'leg_mount', (12 * side - 2, 6, zc - 2), (4, 2, 4), 'mount')
            strut = s.box('gear', 'leg_strut', (-1, -length, -1), (2, length, 2), 'strut',
                          pivot=(12 * side, pivot_y, zc), rot=(0, 0, gamma * side))
            s.box(strut, 'leg_piston', (-0.5, -piston, -0.5), (1, piston, 1), 'piston', pivot=(0, -length, 0))
            foot = s.frame(strut, 'leg_ankle', pivot=(0, -length - piston, 0), rot=(0, 0, -gamma * side))
            s.box(foot, 'leg_foot', (-2.5, -1, -2.5), (5, 1, 5), 'foot')
            s.box(foot, 'leg_foot_cap', (-1.5, 0, -1.5), (3, 1, 3), 'foot')
    # --- belly lift-jet plumes (thrust pass only)
    for jx, jz in ((-7, -8), (7, -8), (-7, 18), (7, 18)):
        s.box('plume', 'plume_core', (-1, -9, -1), (2, 9, 2), 'plume_core', pivot=(jx, 8, jz))
        s.box('plume', 'plume', (-2, -15, -2), (4, 15, 4), 'plume', pivot=(jx, 8, jz))
    s.paint = paint_shuttle
    return s


def build_freighter():
    s = Ship('industrial_freighter', 'Industrial Freighter')
    H = 'hull'
    # --- engine deck and stacked hull modules
    s.box(H, 'thrust_frame', (-18, 14, -18), (36, 6, 36), 'frame')
    s.box(H, 'core_lower', (-16, 20, -16), (32, 10, 32), 'hullf')
    s.box(H, 'core', (-15, 30, -15), (30, 40, 30), 'hullf')
    s.box(H, 'ring_mid', (-16, 48, -16), (32, 3, 32), 'ring')
    s.box(H, 'ring_top', (-16, 68, -16), (32, 4, 32), 'ring_top')
    # --- cockpit cab with visor and chin, roof equipment
    s.box(H, 'cab', (-13, 72, -17), (26, 11, 26), 'cab')
    s.box(H, 'cab_visor', (-14, 82, -19), (28, 2, 6), 'visor')
    s.box(H, 'cab_chin', (-12, 70, -19), (24, 2, 4), 'visor')
    s.box(H, 'cab_roof', (-11, 83, -13), (22, 3, 20), 'roof')
    s.box(H, 'beacon', (-1, 86, -3), (2, 2, 2), 'beacon')
    s.box(H, 'mast', (7, 86, 2), (1, 7, 1), 'antenna')
    s.box(H, 'dish_post', (-8, 86, 2), (2, 2, 2), 'post')
    s.box(H, 'dish', (-10, 88, 0), (6, 1, 6), 'dish')
    # --- floodlights: two under the visor ends, two over the airlock pointing down at the ladder
    for side in (1, -1):
        s.box(H, 'flood_cab', (13 if side > 0 else -16, 79, -21), (3, 3, 3), 'flood', lens='front')
        s.box(H, 'flood_deck', (9 if side > 0 else -12, 28, -19), (3, 2, 3), 'flood', lens='down')
    # --- airlock and ladder on the front
    s.box(H, 'airlock', (-6, 20, -17), (12, 13, 1), 'doorframe')
    s.box(H, 'ladder', (-3, 0, -20), (6, 20, 1), 'ladder')
    # --- side cargo racks: lattice posts, clamp beams and three containers per side
    paints = {1: [('olive', 'SBF 21', True), ('orange', 'SBF 08', False), ('navy', 'SBF 33', False)],
              -1: [('steel', 'SBF 14', False), ('rust', 'SBF 05', True), ('yellow', 'SBF 19', False)]}
    for side in (1, -1):
        x0 = 15 if side > 0 else -20
        for zc in (-15, 11):
            s.box(H, 'rack_post', (x0, 23, zc), (5, 44, 4), 'truss')
        s.box(H, 'rack_base', (15 if side > 0 else -21, 20, -15), (6, 3, 30), 'beam')
        s.box(H, 'rack_cap', (15 if side > 0 else -21, 67, -15), (6, 3, 30), 'beam')
        for k, (paint, code, placard) in enumerate(paints[side]):
            s.box(H, 'container', (16 if side > 0 else -25, 23 + 15 * k - (1 if k == 2 else 0) * 0, -11), (9, 14, 22),
                  'container', paint=paint, code=code, placard=placard)
    # --- aft cargo pods (cryogenic tanks)
    for side in (1, -1):
        cx = 8 * side
        s.box(H, 'pod_a', (cx - 5, 26, 17), (10, 36, 6), 'pod')
        s.box(H, 'pod_b', (cx - 3, 26, 15), (6, 36, 10), 'pod')
        s.box(H, 'pod_top', (cx - 3, 62, 17), (6, 2, 6), 'pod_cap')
        s.box(H, 'pod_bottom', (cx - 3, 24, 17), (6, 2, 6), 'pod_cap')
    # --- engine cluster: four bells and the turbopump between them
    s.box(H, 'turbopump', (-3, 8, -3), (6, 6, 6), 'pump')
    for sx in (1, -1):
        for sz in (1, -1):
            cx, cz = 9 * sx, 9 * sz
            s.box(H, 'bell_throat', (cx - 3, 11, cz - 3), (6, 3, 6), 'bell')
            s.box(H, 'bell_mid', (cx - 4, 8, cz - 4), (8, 3, 8), 'bell')
            s.box(H, 'bell_exit', (cx - 5, 4, cz - 5), (10, 4, 10), 'bell_exit')
    # --- four heavy landing legs on the diagonals (gear group)
    for sx in (1, -1):
        for sz in (1, -1):
            yaw = math.degrees(math.atan2(-sz, sx))
            leg = s.frame('gear', 'leg', pivot=(15 * sx, 24, 15 * sz), rot=(0, yaw, 0))
            s.box(leg, 'leg_arm', (-2, -2, -2), (12, 4, 4), 'arm')
            s.box(leg, 'leg_strut', (8, -17, -2.5), (5, 20, 5), 'strut')
            s.box(leg, 'leg_piston', (9, -21, -1.5), (3, 4, 3), 'piston')
            s.box(leg, 'leg_foot', (5.5, -24, -5), (10, 2, 10), 'foot')
            s.box(leg, 'leg_foot_cap', (8, -22, -2.5), (5, 1, 5), 'foot')
            s.box(leg, 'leg_brace', (-1, -11, -1), (2, 11, 2), 'brace', pivot=(2, -6, 0), rot=(0, 0, 41.2))
    # --- plumes (thrust pass only)
    for sx in (1, -1):
        for sz in (1, -1):
            s.box('plume', 'plume_core', (-2, -14, -2), (4, 14, 4), 'plume_core', pivot=(9 * sx, 4, 9 * sz))
            s.box('plume', 'plume', (-4, -24, -4), (8, 24, 8), 'plume', pivot=(9 * sx, 4, 9 * sz))
    s.paint = paint_freighter
    return s


# ============================================================================================ texture generation

def face_samples(cube):
    """Yields (face, fw, fh, start(model local), U, V, normal(model local), patch origin)."""
    w, h, d = cube.size
    for face, (off, dims, start, U, V, N) in FACES.items():
        fw, fh = dims(w, h, d)
        if fw <= 0 or fh <= 0:
            continue
        ou, ov = off(w, h, d)
        yield face, fw, fh, np.array(start(cube.origin, cube.size), float), np.array(U, float), \
            np.array(V, float), np.array(N, float), (cube.uv[0] + ou, cube.uv[1] + ov)


def generate(ship):
    ship.pack()
    albedo = Image.new('RGBA', (ship.tex_w, ship.tex_h), CLEAR)
    emiss = {k: Image.new('RGBA', (ship.tex_w, ship.tex_h), CLEAR) for k in LAYERS}
    pa = albedo.load()
    pe = {k: v.load() for k, v in emiss.items()}
    ctx = Ctx()
    ctx.ship = ship.key
    for cube in ship.cubes():
        M = cube.part.world_matrix()
        R = M[:3, :3]
        ctx.cube, ctx.mat, ctx.tags = cube, cube.mat, cube.tags
        for face, fw, fh, A, U, V, N, (pu, pv) in face_samples(cube):
            n_ship = FLIP @ (R @ N)
            ctx.face, ctx.fw, ctx.fh, ctx.n = face, fw, fh, tuple(n_ship)
            for j in range(fh):
                for i in range(fw):
                    local = A + U * (i + 0.5) + V * (j + 0.5)
                    wm = M[:3, :3] @ local + M[:3, 3]
                    ctx.i, ctx.j, ctx.p = i, j, (wm[0], -wm[1], wm[2])
                    col, em = ship.paint(ctx)
                    pa[pu + i, pv + j] = col
                    for k, v in em.items():
                        if v and v[3]:
                            pe[k][pu + i, pv + j] = v
    return albedo, emiss


# ============================================================================================ java output

def jf(v):
    v = float(v)
    if abs(v) < 1e-7:
        v = 0.0
    s = repr(round(v, 6))
    return s + 'F'


def java_for(ship, method):
    lines = [f'    /** {ship.title}: {len(ship.cubes())} boxes, {ship.tex_w}x{ship.tex_h} atlas. */',
             f'    public static LayerDefinition {method}() {{',
             '        MeshDefinition mesh = new MeshDefinition();',
             '        PartDefinition root = mesh.getRoot();']
    var = {ship.root: 'root'}
    counter = [0]

    def emit(part):
        for child in part.children:
            cubes = ''.join(
                f'.texOffs({c.uv[0]}, {c.uv[1]}).addBox({jf(c.origin[0])}, {jf(c.origin[1])}, {jf(c.origin[2])}, '
                f'{jf(c.size[0])}, {jf(c.size[1])}, {jf(c.size[2])})' for c in child.cubes)
            px, py, pz = child.pivot
            rx, ry, rz = child.rot
            if any(abs(r) > 1e-9 for r in child.rot):
                pose = f'PartPose.offsetAndRotation({jf(px)}, {jf(py)}, {jf(pz)}, {jf(rx)}, {jf(ry)}, {jf(rz)})'
            elif any(abs(p) > 1e-9 for p in child.pivot):
                pose = f'PartPose.offset({jf(px)}, {jf(py)}, {jf(pz)})'
            else:
                pose = 'PartPose.ZERO'
            call = f'{var[part]}.addOrReplaceChild("{child.name}", CubeListBuilder.create(){cubes}, {pose});'
            if child.children:
                counter[0] += 1
                v = f'p{counter[0]}' if child.parent is not ship.root else child.name
                var[child] = v
                lines.append(f'        PartDefinition {v} = {call}')
                emit(child)
            else:
                lines.append(f'        {call}')

    emit(ship.root)
    lines.append(f'        return LayerDefinition.create(mesh, {ship.tex_w}, {ship.tex_h});')
    lines.append('    }')
    return '\n'.join(lines)


def write_java(ships):
    body = '\n\n'.join(java_for(s, m) for s, m in ships)
    src = f'''package com.starboundfrontier.client.ship;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Exterior geometry of the crewed spacecraft.
 *
 * <p><b>GENERATED by {{@code tools/art/generate_ship_textures.py}} — do not edit by hand.</b> The same script paints
 * the matching UV atlases in {{@code textures/entity/}}, so change the geometry there and re-run it.
 *
 * <p>Each mesh has three top-level groups: {{@code hull}} (always drawn), {{@code gear}} (landing legs, translated up
 * by {{@link SpacecraftModel}} to retract them in flight) and {{@code plume}} (engine exhaust, drawn only in the
 * additive thrust pass). Coordinates are model space: x = port, -y = up (the contact plane is y = 0), -z = nose.
 */
public final class ShipGeometry {{

    private ShipGeometry() {{}}

{body}
}}
'''
    with open(JAVA_OUT, 'w') as f:
        f.write(src)


# ============================================================================================ previews

def view_vectors(toward_world):
    """(right, up, toward) in ship space for an orthographic camera looking from ``toward_world`` (world, yaw 0)."""
    t = np.array(toward_world, float)
    t /= np.linalg.norm(t)
    f = -t
    upw = np.array([0.0, 1.0, 0.0])
    if abs(np.dot(f, upw)) > 0.99:
        upw = np.array([0.0, 0.0, 1.0])       # top view: nose (world +Z) at the top of the image
    r = np.cross(f, upw)
    r /= np.linalg.norm(r)
    u = np.cross(r, f)
    w2s = np.diag([1.0, 1.0, -1.0])          # world (yaw 0) -> ship: ship z = -world Z
    return w2s @ r, w2s @ u, w2s @ t


LIGHT0 = np.array([0.2, 1.0, -0.7]) / np.linalg.norm([0.2, 1.0, -0.7])
LIGHT1 = np.array([-0.2, 1.0, 0.7]) / np.linalg.norm([-0.2, 1.0, 0.7])


def render_view(ship, tex, emiss, toward, scale, night=False, show_plume=False, sub=None):
    """Orthographic software render: z-buffered albedo with Minecraft-like entity lighting, emissive layers added on
    top, and plumes composited additively (front faces only, depth-tested against the hull) like RenderType.eyes."""
    right, up, toward_v = view_vectors(toward)
    sub = sub or max(2, int(scale * 1.6) + 1)
    arr = np.asarray(tex).astype(np.float32)
    earr = {k: np.asarray(v).astype(np.float32) for k, v in emiss.items()}
    layers = [k for k in LAYERS if (k != 'thrust' or show_plume) and (night or show_plume)]
    solid, glows = [], []
    for cube in ship.cubes():
        grp = cube.part.group()
        if grp == 'plume' and not show_plume:
            continue
        M = cube.part.world_matrix()
        for face, fw, fh, A, U, V, N, (pu, pv) in face_samples(cube):
            n_ship = FLIP @ (M[:3, :3] @ N)
            if grp == 'plume' and float(np.dot(n_ship, toward_v)) <= 0:
                continue
            ii, jj = np.meshgrid(np.arange(fw * sub), np.arange(fh * sub))
            si, sj = (ii + 0.5) / sub, (jj + 0.5) / sub
            ti, tj = np.floor(si).astype(int), np.floor(sj).astype(int)
            texel = arr[pv + tj, pu + ti]
            glow = np.zeros_like(texel[..., :3])
            for k in layers:
                glow += earr[k][pv + tj, pu + ti][..., :3]
            local = A[None, None, :] + U[None, None, :] * si[..., None] + V[None, None, :] * sj[..., None]
            ship_p = (local @ M[:3, :3].T + M[:3, 3]) * np.array([1.0, -1.0, 1.0])
            if grp == 'plume':
                sel = glow.sum(-1) > 3
                if sel.any():
                    glows.append((ship_p[sel], glow[sel]))
                continue
            sel = texel[..., 3] > 0
            if not sel.any():
                continue
            n_world = n_ship * np.array([1.0, 1.0, -1.0])
            light = 0.4 + 0.6 * min(1.0, max(0.0, float(n_world @ LIGHT0)) + max(0.0, float(n_world @ LIGHT1)))
            if night:
                light *= 0.28
            solid.append((ship_p[sel], np.clip(texel[..., :3][sel] * light + glow[sel], 0, 255)))
    allp = np.concatenate([p for p, _ in solid] + [p for p, _ in glows])
    scr = np.stack([allp @ right, allp @ up], -1)
    lo, hi = scr.min(0) - 2, scr.max(0) + 2
    w = int((hi[0] - lo[0]) * scale) + 1
    h = int((hi[1] - lo[1]) * scale) + 1

    def project(p):
        px = ((p @ right - lo[0]) * scale).astype(int)
        py = ((hi[1] - p @ up) * scale).astype(int)
        return py * w + px, p @ toward_v

    bg = np.array([16, 20, 26] if night else [196, 206, 214], np.float32)
    img = np.tile(bg, (h * w, 1))
    zbuf = np.full(h * w, -1e9)
    pts = np.concatenate([p for p, _ in solid])
    cols = np.concatenate([c for _, c in solid])
    key, depth = project(pts)
    order = np.lexsort((-depth, key))
    ks = key[order]
    first = np.ones(len(order), bool)
    first[1:] = ks[1:] != ks[:-1]
    win = order[first]
    img[key[win]] = cols[win]
    zbuf[key[win]] = depth[win]
    for p, c in glows:           # one additive contribution per face and pixel
        key, depth = project(p)
        vis = depth > zbuf[key] + 0.01
        key, c = key[vis], c[vis]
        uk, idx = np.unique(key, return_index=True)
        img[uk] += c[idx]
    img = np.clip(img, 0, 255).reshape(h, w, 3)
    return Image.fromarray(img.astype(np.uint8), 'RGB')


def label(img, text, colour=(40, 46, 54)):
    """Stamps a 3x5 pixel caption (scaled 2x) onto the top-left of a preview tile."""
    px = img.load()
    for col in range(text_width(text)):
        for row in range(5):
            if text_on(text.upper(), col, row):
                for a in range(2):
                    for b in range(2):
                        x, y = 4 + col * 2 + a, 4 + row * 2 + b
                        if x < img.width and y < img.height:
                            px[x, y] = colour
    return img


def preview(ship, tex, emiss):
    views = [
        ('front', (0, 0, 1), 5),
        ('port side', (1, 0, 0), 5),
        ('top', (0, 1, 0), 5),
        ('three quarter', (1.0, 0.75, 1.2), 5),
        ('aft three quarter', (-1.0, 0.55, -1.2), 5),
    ]
    day = [label(render_view(ship, tex, emiss, t, s), n) for n, t, s in views]
    night = [
        label(render_view(ship, tex, emiss, (1.0, 0.75, 1.2), 5, night=True), 'night', (150, 160, 170)),
        label(render_view(ship, tex, emiss, (1.0, -0.35, 1.2), 5, night=True, show_plume=True), 'thrust',
              (150, 160, 170)),
    ]
    atlas = tex.resize((tex.width * 3, tex.height * 3), Image.NEAREST)
    checker = Image.new('RGBA', atlas.size, (60, 64, 70, 255))
    cp = checker.load()
    for yy in range(0, atlas.height, 12):
        for xx in range(0, atlas.width, 12):
            if (xx // 12 + yy // 12) % 2:
                for a in range(12):
                    for b in range(12):
                        if xx + a < atlas.width and yy + b < atlas.height:
                            cp[xx + a, yy + b] = (74, 78, 86, 255)
    checker.alpha_composite(atlas)
    em_sum = Image.new('RGBA', tex.size, (0, 0, 0, 255))
    for k in LAYERS:
        em_sum = Image.fromarray(np.clip(np.asarray(em_sum).astype(int) + np.asarray(emiss[k]).astype(int) * np.array([1, 1, 1, 0]), 0, 255).astype(np.uint8))
    em_big = em_sum.resize((tex.width * 3, tex.height * 3), Image.NEAREST).convert('RGB')

    rows = [day[:3], day[3:] + night, [checker.convert('RGB'), em_big]]
    pad = 10
    row_imgs = []
    for row in rows:
        hgt = max(i.height for i in row)
        wid = sum(i.width for i in row) + pad * (len(row) - 1)
        r = Image.new('RGB', (wid, hgt), (28, 32, 38))
        x = 0
        for i in row:
            r.paste(i, (x, 0))
            x += i.width + pad
        row_imgs.append(r)
    W = max(r.width for r in row_imgs) + 2 * pad
    Ht = sum(r.height for r in row_imgs) + pad * (len(row_imgs) + 1)
    sheet = Image.new('RGB', (W, Ht), (28, 32, 38))
    y = pad
    for r in row_imgs:
        sheet.paste(r, (pad, y))
        y += r.height + pad
    out = os.path.join(DOC_DIR, f'ship_preview_{ship.key}.png')
    sheet.save(out)
    return out


# ============================================================================================ checks

# Coplanar pairs that were checked and are never visible (sealed inside other geometry).
HIDDEN_COPLANAR = {
    ('chin', 'nose_1'),             # aft faces at z=-16, inside the fuselage
    ('core_lower', 'rack_base'),    # undersides at y=20, sandwiched on the thrust frame
    ('core_lower', 'rack_base_2'),
    ('ring_top', 'cab_chin'),       # tops at y=72, under the cab floor
    ('pod_a', 'pod_b'), ('pod_a_2', 'pod_b_2'),   # tank ends, covered exactly by the pod caps
}


def coplanar_warnings(ship):
    """Flags visible z-fighting: two faces in the same plane, same facing, overlapping area."""
    faces = []
    for cube in ship.cubes():
        if cube.part.group() == 'plume':
            continue
        M = cube.part.world_matrix()
        for face, fw, fh, A, U, V, N, _ in face_samples(cube):
            n = FLIP @ (M[:3, :3] @ N)
            axis = int(np.argmax(np.abs(n)))
            if abs(abs(n[axis]) - 1) > 1e-6:
                continue
            corners = [A, A + U * fw, A + V * fh, A + U * fw + V * fh]
            pts = np.array([FLIP @ (M[:3, :3] @ c + M[:3, 3]) for c in corners])
            plane = round(float(pts[0, axis]), 3)
            others = [k for k in range(3) if k != axis]
            rect = [(pts[:, k].min(), pts[:, k].max()) for k in others]
            faces.append((axis, np.sign(n[axis]), plane, rect, cube.name))
    out = []
    for a in range(len(faces)):
        for b in range(a + 1, len(faces)):
            fa, fb = faces[a], faces[b]
            if fa[0] != fb[0] or fa[1] != fb[1] or fa[2] != fb[2] or fa[4] == fb[4]:
                continue
            ov = all(min(fa[3][k][1], fb[3][k][1]) - max(fa[3][k][0], fb[3][k][0]) > 0.01 for k in range(2))
            if ov and (fa[4], fb[4]) not in HIDDEN_COPLANAR and (fb[4], fa[4]) not in HIDDEN_COPLANAR:
                out.append(f'{fa[4]} / {fb[4]} (axis {"xyz"[fa[0]]}={fa[2]})')
    return out


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    os.makedirs(DOC_DIR, exist_ok=True)
    built = [(build_shuttle(), 'explorationShuttle'), (build_freighter(), 'industrialFreighter')]
    for ship, _ in built:
        tex, emiss = generate(ship)
        tex.save(os.path.join(TEX_DIR, f'{ship.key}.png'))
        for k, img in emiss.items():
            img.save(os.path.join(TEX_DIR, f'{ship.key}_{k}.png'))
        out = preview(ship, tex, emiss)
        warn = coplanar_warnings(ship)
        print(f'{ship.key}: {len(ship.cubes())} boxes, atlas {ship.tex_w}x{ship.tex_h}, preview {os.path.relpath(out, ROOT)}')
        for w in warn:
            print(f'  z-fight: {w}')
    write_java(built)
    print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}')


if __name__ == '__main__':
    main()
