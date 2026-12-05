#!/usr/bin/env python3
"""Exterior models of the spacecraft (Skylark, Kestrel, Wayfarer, Condor): one geometry per ship, four outputs
each.

Run:  python3 tools/art/generate_ship_textures.py

The geometry of the Skylark is defined once, below, as a tree of boxes in *ship space*. From that single description
this script

  1. packs every box's Minecraft box-UV patch into an atlas,
  2. paints each texel of each face (it knows where every texel sits on the ship, so panel lines, the livery, windows
     and hazard markings line up across boxes),
  3. paints the emissive layers (steady lights, strobes, engine thrust) rendered additively by the client,
  4. writes src/main/java/com/starhaven/client/ship/ShipGeometry.java (the LayerDefinition, so model UVs and texture can
     never drift apart), and
  5. renders orthographic previews (front / side / top / three-quarter, day and night) plus the atlas into
     docs/art/ship_preview_skylark.png for review.

Starhaven look: white enamel hull panels with subtle seams, a teal cheat line with an orange pinstripe, graphite
engines and heat tiles, cyan-tinted canopy glass, registration SH-01. Every texel is chosen by a deliberate rule (no
random noise).

Ship space (all values in texels, 1 texel = 1/16 block):
  x = port (+) / starboard (-),  y = up from the landing-pad contact plane,  z = aft (+) / nose (-).
Minecraft model space is the same with y flipped (x, -y, z); the renderer applies the usual entity flip
(scale -1, -1, 1) after rotating by 180 - yaw, so model -Z (the nose) faces the entity's yaw.
Rotations are given in degrees in ship space; part rotation order matches ModelPart (Z * Y * X).
"""
import math
import os
import sys

import numpy as np
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import (hexc, blend, CLEAR, GLOW_GREEN, GLOW_RED,  # noqa: E402
                      SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN, SH_RED)

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
TEX_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/entity')
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/ship/ShipGeometry.java')
DOC_DIR = os.path.join(ROOT, 'docs/art')

LAYERS = ('lights', 'strobe', 'thrust')
GROUPS = ('hull', 'gear', 'plume', 'glass')

# Starhaven ship ramps (outline, dark, mid, light, highlight).
HULL = [hexc('3c454e'), hexc('a3aeb7'), hexc('c9d1d7'), hexc('e1e6ea'), hexc('f6f9fa')]      # white enamel panels
STEEL = [hexc('1d232a'), hexc('3b4650'), hexc('5f6e7b'), hexc('8d9caa'), hexc('c9d4dc')]     # bare metal (struts, ladder)
STEEL_DARK = SH_GRAPH                                                                         # mechanical parts
TILE = [hexc('0d0f12'), hexc('1a1d22'), hexc('252a30'), hexc('323840'), hexc('454d57')]      # graphite heat tiles
BELL = [hexc('121316'), hexc('25272c'), hexc('393c43'), hexc('565a62'), hexc('8a8f98')]      # engine bells
HEATED = hexc('7a4a32')                                                                       # heat tint at the nozzle lip
RUBBER = [hexc('0e0e10'), hexc('1c1c20'), hexc('2a2a30'), hexc('3a3a42'), hexc('4c4c56')]
TEAL, ORANGE, NAVY = SH_TEAL, SH_ORANGE, SH_NAVY
GLASS = [hexc('06202a'), hexc('0f4152'), hexc('1d6e85'), hexc('4fb6cf'), hexc('bdf3ff')]     # cyan-tinted canopy glass
BLACK = hexc('0b0c0f')
GLOW_WARM = hexc('fff1c8')
GLOW_WINDOW = (60, 150, 170, 255)      # emissive tint for lit cabin glass (added on top of the albedo)
GLOW_WINDOW_DIM = (24, 66, 80, 255)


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
        self.preview_scale = 5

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
        for width in (128, 256, 512, 1024):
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
        raise SystemExit(f'{self.key}: atlas does not fit in 1024x1024')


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



def hl(v):
    return int(math.floor(v))


def metal(c, ramp, lvl=2, bevel=True):
    """Flat panel colour with a lit top row and a shaded bottom row on tall side faces (no grain/noise)."""
    if c.bottom:
        lvl -= 1
    col = ramp[lvl]
    if bevel and c.side and c.fh >= 4:
        if c.j == 0:
            col = ramp[min(4, lvl + 1)]
        elif c.j == c.fh - 1:
            col = ramp[max(1, lvl - 1)]
    return col


def stripes(a, b, width=2):
    return ((a + b) // width) % 2 == 0


def hazard(c, a=None, b=None, width=2):
    a = c.i if a is None else a
    b = c.j if b is None else b
    return ORANGE[2] if stripes(a, b, width) else STEEL_DARK[1]


def glass(c, lit=True):
    """Canopy glass: deep cyan with regular diagonal reflection streaks."""
    k = (c.i + c.j) % 11
    col = GLASS[3] if k in (0, 1) else GLASS[2] if k == 2 else GLASS[1]
    if c.j == 0 and c.side:
        col = GLASS[2]
    return col


FONT = {
    'A': '010101111101101', 'B': '110101110101110', 'C': '011100100100011', 'D': '110101101101110',
    'E': '111100110100111', 'F': '111100110100100', 'G': '011100101101011', 'H': '101101111101101',
    'I': '111010010010111', 'K': '101101110101101', 'L': '100100100100111', 'M': '101111111101101',
    'N': '110101101101101', 'O': '010101101101010', 'P': '110101110100100', 'Q': '010101101110011', 'R': '110101110101101',
    'S': '011100010001110', 'T': '111010010010010', 'U': '101101101101111', 'V': '101101101101010', 'W': '101101111111101',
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
        col = metal(c, HULL, 3 if not c.bottom else 2)
        # panel seams in world space: hull frames (seam + lit lip + a rivet row), a waterline seam, a roof seam
        zi = hl(z)
        seams = (-24, -16, -1, 23)
        if c.side and abs(c.n[2]) < 0.7 or c.top:
            if zi in seams:
                col = HULL[1]
            elif zi - 1 in seams and c.side:
                col = HULL[4]
            elif zi + 1 in seams and c.side and hl(y) % 3 == 0:
                col = HULL[2]       # flush rivet row
        if c.side and abs(c.n[2]) < 0.7 and hl(y) == 14:
            col = HULL[1]
        if c.side and abs(c.n[2]) < 0.7 and y < 14:
            col = NAVY[2] if hl(y) == 13 else col     # navy boot-top line above the heat tiles
        if c.top and hl(abs(x)) == 6 and z > -10:
            col = HULL[2]
        if c.top and m == 'hull' and 1 <= hl(z) % 6 <= 4 and 8 <= abs(x) < 12 and -8 < z < 20 and y > 33:
            col = STEEL_DARK[3] if hl(x) % 2 else STEEL_DARK[2]   # radiator louvres on the shoulders
        # livery: teal cheat line with an orange pinstripe under it, following the nose taper
        if c.side and abs(c.n[2]) < 0.7 and 18 <= y < 21:
            col = TEAL[3] if hl(y) == 20 else TEAL[2]
        if c.side and abs(c.n[2]) < 0.7 and 17 <= y < 18:
            col = ORANGE[2]
        if c.facing(2, -1) and 18 <= y < 21:      # the stripe wraps over the nose steps
            col = TEAL[3] if hl(y) == 20 else TEAL[2]
        # cabin portholes (2x2) on both sides
        ports = (-13, -9, -5)
        if c.side and abs(c.n[0]) > 0.7 and 24 <= y < 26 and any(p <= z < p + 2 for p in ports):
            col = GLASS[3] if hl(y) == 25 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if c.side and abs(c.n[0]) > 0.7 and (23 <= y < 27) and any(p - 1 <= z < p + 3 for p in ports) \
                and 'lights' not in em:
            col = STEEL_DARK[2]
        # registration
        if c.mat == 'hull' and c.side and abs(c.n[0]) > 0.7:
            u0 = 2 if c.n[0] > 0 else -21
            if text_on('SH-01', hl(side_u(c) - u0), hl(28 - y)):
                col = NAVY[2]
        # wrap-around glazing continues onto the upper nose sides beneath the canopy
        if c.mat == 'nose' and c.side and y >= 24 and z < -15:
            col = glass(c)
            em['lights'] = GLOW_WINDOW_DIM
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
            for jx, jz in SKYLARK_JETS:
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
            return metal(c, STEEL_DARK, 2), em
        i, j, fw, fh = c.i, c.j, c.fw, c.fh
        if i == 0 or i == fw - 1 or j == 0:
            return hazard(c), em
        if i == 1 or i == fw - 2 or j == 1:
            return STEEL_DARK[1], em
        # door leaf: white recessed panel, split, portholes, status lamp, kick plate
        col = HULL[3] if j > 2 and i > 2 else HULL[2]
        if i == fw // 2:
            col = HULL[1]
        if 4 <= j <= 6 and fw // 2 - 3 <= i <= fw // 2 - 2 or 4 <= j <= 6 and fw // 2 + 1 <= i <= fw // 2 + 2:
            col = GLASS[3] if j == 4 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if j == fh - 6 and i in (fw // 2 - 1, fw // 2 + 1):
            col = TEAL[3]
        if j == fh - 2:
            col = STEEL_DARK[2]
        if j >= fh - 4 and i in (3, fw - 4):
            col = ORANGE[2]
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
                col = TEAL[2] if hl(y) == 39 else ORANGE[2]
            if 'lights' in em:
                pass
        return col, em

    if m == 'beacon':
        em['strobe'] = (255, 70, 60, 255)
        return SH_RED[3] if c.top else SH_RED[2], em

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
        col = metal(c, HULL, 3)
        if c.side and hl(z) in (26, 27):
            col = ORANGE[2] if hl(z) == 26 else ORANGE[1]
        if c.side and hl(z) == 30:
            col = HULL[1]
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
        if c.side and m == 'bell' and hl(z) % 2 == 1:
            col = BELL[3]                       # cooling-channel rings
        if c.side and m == 'bell_exit':
            col = HEATED if hl(z) == 37 else blend(BELL[2], HEATED, 0.35)   # heat-tinted nozzle lip
        return col, em

    if m == 'wing':
        col = metal(c, HULL, 3)
        if c.top:
            # leading-edge walkway hazard band and a "no step" stripe
            if c.j >= c.fh - 2:
                col = TEAL[2] if c.j == c.fh - 2 else HULL[4]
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
            col = ORANGE[2]
        return col, em

    if m in ('nav_red', 'nav_green'):
        ramp = SH_RED if m == 'nav_red' else [hexc('0c2410'), hexc('1d5a26'), hexc('2f8f3a'), hexc('6bd66b'), hexc('c4f7c4')]
        em['lights'] = GLOW_RED if m == 'nav_red' else GLOW_GREEN
        return ramp[3] if (c.i + c.j) % 3 else ramp[4], em

    if m == 'mount':
        return metal(c, STEEL_DARK, 2), em

    if m == 'strut':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.side and c.j in (1, 2):
            col = ORANGE[2] if (c.i + c.j) % 2 == 0 else STEEL_DARK[0]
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
    if c.face in ('up', 'down'):     # the box's own long faces carry the glow (also for plumes rotated to point aft)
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
    flick = (1.0, 0.9, 1.1)[(c.j // 2) % 3]      # regular shock-band rhythm, no noise
    k = max(0.0, min(1.0, k * flick))
    return (int(base[0] * k), int(base[1] * k), int(base[2] * k), 255)



# ============================================================================================ cockpits

EYE_ABOVE_SEAT = 16.32      # (1.62 eye height - 0.6 vehicle attachment) * 16: the seated player's eye above the seat
HEAD = (8, 8, 8)            # player head box (texels), centred over the seat, bottom at seat + 14.4


def seat_boxes(s, prefix, seat, floor_y, occ):
    """One seat (cushion on the floor, backrest behind the torso, headrest behind the head) for occupant ``occ``
    (0 = pilot, 1.. = passengers); its boxes are the only hull the occupant's body may touch (see check_occupants)."""
    sx, sy, sz = seat
    s.box('hull', prefix + 'seat', (sx - 4, floor_y, sz - 3), (8, sy - floor_y, 6), 'seat', occ=occ)
    s.box('hull', prefix + 'seat_back', (sx - 4, sy, sz + 2), (8, 14, 2), 'seat', occ=occ)
    s.box('hull', prefix + 'headrest', (sx - 3, sy + 15, sz + 4), (6, 6, 1), 'seat', occ=occ)


def build_cockpit(s, floor, sill, roof, half, wall, z_front, z_back, seat, dash, windshield_top_z, roof_front,
                  aft_fairing=None, console=True, door=None, low_console=False, console_box=None):
    """A hollow cockpit the pilot really sits in (shared by every crewed vehicle; see check_cockpit).

    Opaque: floor slab, walls below the sill, the lower front wall, a rear bulkhead, the roof, the seat and the
    dashboard. Glass (translucent 'glass' group): the sloped windshield and the side windows from the sill to the roof.
    ``seat`` is the seat surface under the pilot's hips (ship space); the eye ends up EYE_ABOVE_SEAT above it.
    ``door`` = (half width, height) opens a doorway in the rear bulkhead (a cabin behind the cockpit).
    ``low_console`` puts the side console's top two texels over the seat, under the resting hand (the spacecraft,
    0.5.1). ``console_box`` = (width, z offset from the seat, length) places a low console beside the hips instead
    (the planetary vehicles, Stage 7: narrower and further back, so the splayed legs pass in front of it)."""
    H = 'hull'
    f0, f1 = floor
    r0, r1 = roof
    inner = half - wall
    sx, sy, sz = seat
    s.cockpit = {'seat': seat, 'eye': (sx, sy + EYE_ABOVE_SEAT, sz),
                 'cabin': ((-inner, inner), (f1, r0), (z_front + 2, z_back - 1))}
    COCKPITS[s.key] = s.cockpit
    s.box(H, 'cabin_floor', (-half, f0, z_front), (2 * half, f1 - f0, z_back - z_front), 'cabin', ext='tiles')
    for side in (1, -1):
        s.box(H, 'cabin_wall', (inner if side > 0 else -half, f1, z_front), (wall, sill - f1, z_back - z_front),
              'cabin', ext='hull')
    s.box(H, 'cabin_front', (-inner, f1, z_front), (2 * inner, sill - f1, 2), 'cabin', ext='nose')
    if door is None:
        s.box(H, 'bulkhead', (-inner, f1, z_back - 1), (2 * inner, r0 - f1, 1), 'cabin', ext='hull')
    else:
        dw, dh = door
        for side in (1, -1):
            s.box(H, 'bulkhead', (dw if side > 0 else -inner, f1, z_back - 1), (inner - dw, r0 - f1, 1), 'cabin',
                  ext='hull')
        s.box(H, 'bulkhead', (-dw, f1 + dh, z_back - 1), (2 * dw, r0 - f1 - dh, 1), 'cabin', ext='hull')
    s.box(H, 'cabin_roof', (-half, r0, roof_front), (2 * half, r1 - r0, z_back - roof_front), 'cabin', ext='hull')
    if aft_fairing:
        y0, z1, w = aft_fairing
        s.box(H, 'cabin_fairing', (-w, y0, z_back), (2 * w, r0 - y0, z1 - z_back), 'hull')
    # seat: cushion on the floor, backrest behind the torso, headrest behind the head
    seat_boxes(s, '', (sx, sy, sz), f1, occ=0)
    # dashboard across the nose, its top at the sill, with a tilted display panel facing the pilot
    dz0, dz1, dyb = dash
    s.box(H, 'dashboard', (-inner, dyb, dz0), (2 * inner, sill - dyb, dz1 - dz0), 'dash')
    s.box(H, 'dash_screens', (-(inner - 2), 0, -1), (2 * (inner - 2), 5, 1), 'screen', pivot=(0, sill, dz1),
          rot=(35, 0, 0))
    if console and console_box:
        cw, cz, cl = console_box
        s.box(H, 'side_console', (-inner, f1, sz + cz), (cw, sy + 2 - f1, cl), 'console')
    elif console:
        # side console at the pilot's right hand (starboard = -x): throttle and navigation keys
        s.box(H, 'side_console', (-inner, f1, sz - 7), (4, sy + 2 - f1 if low_console else 7, 9), 'console')
    # windshield: one sloped pane from the front wall to the roof, thin frame posts at its edges
    d = windshield_top_z - (z_front + 1)
    h = r0 - sill
    ang = math.degrees(math.atan2(d, h))
    length = int(math.ceil(math.hypot(d, h)))
    s.box('glass', 'windshield', (-(inner + 1), 0, -1), (2 * (inner + 1), length, 1), 'glass',
          pivot=(0, sill, z_front + 1), rot=(ang, 0, 0))
    for side in (1, -1):
        # frame posts ride just outside the glass column, so they never share a plane with it
        s.box(H, 'pillar', (inner + 2 if side > 0 else -(inner + 3), 0, -1), (1, length, 1), 'frame',
              pivot=(0, sill, z_front + 1), rot=(ang, 0, 0))
        gx = inner + 1 if side > 0 else -(inner + 2)
        # side window from the windshield's top edge to the bulkhead, then a stepped wedge under the slope
        s.box('glass', 'side_window', (gx, sill, windshield_top_z), (1, r0 - sill, z_back - 1 - windshield_top_z), 'glass')
        steps = 3
        for k in range(steps):
            za = int(round(z_front + 1 + d * k / steps))
            zb = int(round(z_front + 1 + d * (k + 1) / steps))
            hk = int(round(h * (k + 0.5) / steps))
            if zb > za and hk > 0:
                s.box('glass', 'side_wedge', (gx, sill, za), (1, hk, zb - za), 'glass')
        s.box(H, 'sill_rail', (inner if side > 0 else -(inner + 1), sill, z_front + 3), (1, 1, z_back - 1 - z_front - 3), 'frame')


def cabin_face(c):
    """True when this texel's face looks into the cockpit (so it is painted as the cabin interior)."""
    cp = COCKPITS.get(c.ship)
    if cp is None:
        return False
    (x0, x1), (y0, y1), (z0, z1) = cp['cabin']
    q = (c.p[0] + c.n[0] * 0.6, c.p[1] + c.n[1] * 0.6, c.p[2] + c.n[2] * 0.6)
    if x0 - 0.01 <= q[0] <= x1 + 0.01 and y0 - 0.01 <= q[1] <= y1 + 0.01 and z0 - 2.01 <= q[2] <= z1 + 1.01:
        return True
    for (x0, x1), (y0, y1), (z0, z1) in cp.get('rooms', ()):       # passenger cabins behind the cockpit
        if x0 - 0.01 <= q[0] <= x1 + 0.01 and y0 - 0.01 <= q[1] <= y1 + 0.01 and z0 - 0.01 <= q[2] <= z1 + 0.01:
            return True
    return False


CABIN = [hexc('4a5560'), hexc('8a96a1'), hexc('b5bec6'), hexc('d3d9de'), hexc('eef1f3')]   # interior panels


def paint_cabin(c, em):
    """Cockpit interior: grip floor, light wall panels with a teal sill stripe, roof light strip, aft hatch."""
    x, y, z = c.p
    if c.top:          # floor
        col = TILE[2] if (hl(x) // 3 + hl(z) // 3) % 2 else TILE[3]
        if hl(z) % 6 == 0:
            col = STEEL_DARK[2]
        return col
    if c.bottom:       # ceiling
        col = CABIN[3]
        if abs(x) < 1:
            em['lights'] = (150, 140, 110, 255)
            return hexc('e8e0c8')
        if hl(z) % 5 == 0:
            col = CABIN[2]
        return col
    # walls and bulkhead
    col = CABIN[3] if hl(y) % 6 else CABIN[2]
    if c.facing(2, -1) or c.facing(2, 1):           # aft bulkhead: hatch outline and a status lamp
        if abs(abs(x) - 5) < 0.6 and y < 30 or (hl(y) == 30 and abs(x) < 5.5):
            col = CABIN[1]
        if abs(x - 7) < 1 and 24 <= y < 26:
            em['lights'] = GLOW_GREEN
            col = (90, 220, 120, 255)
    if 17 <= y < 19:
        col = TEAL[2] if hl(y) == 18 else TEAL[1]
    return col


def paint_cockpit_part(c):
    """Seat, dashboard, displays, console, frames and glass. Returns None for other materials."""
    m, em = c.mat, {}
    if m == 'seat':
        col = NAVY[2] if (c.i + c.j) % 7 else NAVY[3]
        if c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1):
            col = HULL[3]       # white piping
        return col, em
    if m == 'dash':
        col = STEEL_DARK[1] if not c.top else STEEL_DARK[2]
        if c.top and c.j % 3 == 1 and c.i % 4 == 1:
            col = (240, 160, 60, 255) if c.i % 8 == 1 else (90, 200, 220, 255)     # rows of keys
            em['lights'] = (120, 80, 30, 255) if c.i % 8 == 1 else (40, 100, 110, 255)
        if c.facing(2, 1) and c.j == 1:
            col = TEAL[2]
        return col, em
    if m == 'screen':
        # three displays on the pilot-facing side: navigation map, attitude, ship status
        if not (c.face == 'south'):
            return STEEL_DARK[1], em
        n = c.fw
        third = n / 3.0
        k = int(c.i // third)
        li, lj = c.i - k * third, c.j
        if li < 0.6 or li > third - 1.6 or lj == 0 or lj == c.fh - 1:
            return STEEL_DARK[0], em
        if k == 0:     # nav map: dark navy, teal orbit ring, orange "you are here"
            cx, cy = third / 2, c.fh / 2
            r = math.hypot(li - cx, (lj - cy) * 1.6)
            col = NAVY[1]
            if abs(r - 2.2) < 0.6:
                col = TEAL[3]
            if abs(li - cx - 1.4) < 0.8 and abs(lj - cy + 1) < 0.8:
                col = ORANGE[3]
        elif k == 1:   # attitude: sky over ground, a horizon line and wings
            col = (40, 90, 140, 255) if lj < c.fh / 2 else (110, 80, 50, 255)
            if abs(lj - c.fh / 2 + 0.5) < 0.6:
                col = (230, 230, 230, 255)
        else:          # status bars: fuel (orange), oxygen (cyan), hull (green)
            col = NAVY[1]
            bars = [(1, ORANGE[3], 0.8), (2, (90, 200, 230, 255), 0.6), (3, (90, 210, 110, 255), 0.95)]
            for row, bc, frac in bars:
                if lj == row and li < 1 + (third - 3) * frac:
                    col = bc
        em['lights'] = tuple(int(v * 0.55) for v in col[:3]) + (255,)
        return col, em
    if m == 'console':
        col = STEEL_DARK[1] if not c.top else STEEL_DARK[2]
        if c.top and c.i in (1, 2) and 2 <= c.j <= 5:
            col = HULL[3]        # throttle lever slot
        if c.top and c.j == 7 and c.i in (1, 2):
            col = (240, 160, 60, 255)
            em['lights'] = (120, 80, 30, 255)
        return col, em
    if m == 'frame':
        return metal(c, HULL, 3, bevel=False), em
    if m == 'glass':
        # Uniformly clear with a hint of cyan, edges included: the stepped side panes must not draw extra posts,
        # and glints read as floating specks from the seat. The frame posts (pillars) are the only window frames.
        return (130, 205, 225, 26), em
    return None


def cockpit_aware(painter):
    """Wraps a hull painter: cockpit parts and every face looking into the cabin get the interior look; the cabin
    shell's outer faces are painted as their exterior material (tag ``ext``)."""
    def paint(c):
        r = paint_cockpit_part(c)
        if r is not None:
            return r
        if c.mat == 'cabin' or cabin_face(c):
            em = {}
            if cabin_face(c):
                return paint_cabin(c, em), em
            saved = c.mat
            c.mat = c.tags.get('ext', 'hull')
            try:
                return painter(c)
            finally:
                c.mat = saved
        return painter(c)
    return paint


COCKPITS = {}


# ============================================================================================ ship designs

SKYLARK_JETS = ((-7, -4), (7, -4), (-7, 18), (7, 18))


def build_skylark():
    s = Ship('skylark', 'Skylark shuttle')
    H = 'hull'
    # --- fuselage, belly and the stepped, tapering nose
    # --- aft fuselage and belly (the cockpit section in front of z = -12 is built below)
    s.box(H, 'belly', (-12, 8, -12), (24, 3, 38), 'tiles')
    s.box(H, 'fuselage', (-14, 11, -12), (28, 18, 40), 'hull')
    s.box(H, 'shoulder', (-13, 29, -12), (26, 4, 40), 'hull')
    s.box(H, 'spine', (-10, 33, -8), (20, 3, 34), 'hull')
    # --- cockpit: a hollow cabin the pilot really sits in. Floor, walls below the sill, a rear bulkhead and a roof
    #     are opaque; above the sill (y 20) the windshield and side windows are glass (translucent pass). The seat
    #     puts the pilot's eye (seat + 16.3 texels) at y 28.3, eight texels above the dashboard and the sill.
    build_cockpit(s, floor=(5, 8), sill=20, roof=(36, 38), half=12, wall=2, z_front=-40, z_back=-12,
                  seat=(0, 12, -18), dash=(-38, -31, 15), windshield_top_z=-32, roof_front=-34, low_console=True)
    # --- low nose in front of the windshield (its top stays well below the pilot's sightline)
    s.box(H, 'nose_1', (-11, 6, -46), (22, 13, 6), 'nose')
    s.box(H, 'nose_2', (-8, 7, -51), (16, 10, 5), 'nose')
    s.box(H, 'nose_3', (-5, 8, -54), (10, 7, 3), 'nose')
    s.box(H, 'chin', (-9, 4, -46), (18, 2, 33), 'chin')
    # --- dorsal fin (stepped sweep), strobe, sensors
    s.box(H, 'fin_a', (-1, 36, 10), (2, 3, 16), 'fin')
    s.box(H, 'fin_b', (-1, 39, 15), (2, 2, 11), 'fin')
    s.box(H, 'fin_c', (-1, 41, 19), (2, 2, 7), 'fin')
    s.box(H, 'fin_strobe', (-1, 43, 22), (2, 1, 3), 'beacon')
    s.box(H, 'sensor_dome', (-3, 38, -26), (6, 2, 6), 'dome')
    s.box(H, 'antenna', (6, 36, 4), (1, 6, 1), 'antenna')
    s.box(H, 'antenna_b', (-7, 36, 6), (1, 4, 1), 'antenna')
    # --- RCS quads at the four hull corners
    for side in (1, -1):
        for zc in (-10, 22):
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
        for zc in (-7, 18):
            s.box(H, 'leg_mount', (12 * side - 2, 6, zc - 2), (4, 2, 4), 'mount')
            strut = s.box('gear', 'leg_strut', (-1, -length, -1), (2, length, 2), 'strut',
                          pivot=(12 * side, pivot_y, zc), rot=(0, 0, gamma * side))
            s.box(strut, 'leg_piston', (-0.5, -piston, -0.5), (1, piston, 1), 'piston', pivot=(0, -length, 0))
            foot = s.frame(strut, 'leg_ankle', pivot=(0, -length - piston, 0), rot=(0, 0, -gamma * side))
            s.box(foot, 'leg_foot', (-2.5, -1, -2.5), (5, 1, 5), 'foot')
            s.box(foot, 'leg_foot_cap', (-1.5, 0, -1.5), (3, 1, 3), 'foot')
    # --- belly lift-jet plumes (thrust pass only)
    for jx, jz in SKYLARK_JETS:
        s.box('plume', 'plume_core', (-1, -9, -1), (2, 9, 2), 'plume_core', pivot=(jx, 8, jz))
        s.box('plume', 'plume', (-2, -15, -2), (4, 15, 4), 'plume', pivot=(jx, 8, jz))
    s.paint = cockpit_aware(paint_shuttle)
    return s


# ------------------------------------------------------------------------------------------ shared Stage 2 painters

def nozzle_face(c, em, core_hot=(255, 220, 140, 255), ring_hot=(200, 90, 30, 255)):
    """Engine nozzle exit seen end-on: rolled rim, dark interior and a glowing throat (scales with the box)."""
    cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
    r = max(abs(c.i - cx), abs(c.j - cy))
    rim = cx
    if r > rim - 0.6:
        return BELL[3]
    if r > rim - 1.6:
        return BELL[1]
    core = max(1.6, rim * 0.3)
    if r < core:
        em['thrust'] = core_hot
        return BELL[1]
    if r < core + 1.0 + rim * 0.1:
        em['thrust'] = ring_hot
        return BELL[0]
    return BLACK


def generic_parts(c, em):
    """Materials shared by every hull (struts, feet, lights, plumes...). Returns None when the material is not one
    of them."""
    m = c.mat
    if m in ('nav_red', 'nav_green', 'beacon', 'mount', 'strut', 'piston', 'foot', 'antenna', 'rcs', 'plume',
             'plume_core', 'dome'):
        return paint_shuttle(c)
    if m == 'bell':
        col = metal(c, BELL, 2)
        if c.side and hl(c.z) % 2 == 1:
            col = BELL[3]
        return col, em
    if m == 'bell_exit':
        if c.facing(2, 1):
            return nozzle_face(c, em), em
        lip = c.tags.get('lip', 1e9)
        if c.side:
            return (HEATED if hl(c.z) >= lip else blend(BELL[2], HEATED, 0.35)), em
        return metal(c, BELL, 2), em
    if m == 'flood':
        em['lights'] = GLOW_WARM
        if c.facing(2, -1) or c.bottom:
            return GLOW_WARM, em
        return STEEL_DARK[2], em
    if m == 'strobe_tip':
        em['strobe'] = (255, 255, 255, 255)
        return HULL[4], em
    if m == 'radiator':
        col = STEEL_DARK[3] if (c.i + (0 if c.side else c.j)) % 3 else STEEL_DARK[1]
        if c.side and (c.j == 0 or c.j == c.fh - 1):
            col = HULL[3]
        return col, em
    return None


def tile_belly(c, em, jets, jet_r=3):
    """Graphite heat tiles in a 4-texel grid; lift-jet grilles (glowing in the thrust pass) at ``jets``."""
    x, z = c.x, c.z
    tile = (hl(x) // 4 + hl(z) // 4) % 3
    col = TILE[1 + tile] if not c.bottom else TILE[1 + (tile % 2)]
    if hl(x) % 4 == 0 or hl(z) % 4 == 0:
        col = TILE[0]
    if c.bottom:
        for jx, jz in jets:
            if abs(x - jx) < jet_r and abs(z - jz) < jet_r:
                edge = abs(x - jx) > jet_r - 1 or abs(z - jz) > jet_r - 1
                col = STEEL[2] if edge else (STEEL_DARK[0] if hl(z) % 2 == 0 else STEEL_DARK[2])
                if not edge:
                    em['thrust'] = (255, 150, 60, 255) if hl(z) % 2 else (180, 70, 20, 255)
    if c.side and c.j == 0:
        col = STEEL[1]
    return col, em


def registration(c, text, u0, y_top, scale=1):
    """True where the registration letters fall on a side face (u0: start in side_u units, per side)."""
    col = math.floor((side_u(c) - u0) / scale)
    row = math.floor((y_top - c.y) / scale)
    return text_on(text, col, row)


# ------------------------------------------------------------------------------------------ Kestrel

KESTREL_SEAMS = (-48, 14, 24, 34)
KESTREL_JETS = ((-16, -4), (16, -4), (-16, 24), (16, 24))


def paint_kestrel(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    g = generic_parts(c, em)
    if g is not None:
        return g
    side_x = c.side and abs(c.n[0]) > 0.7

    if m in ('hull', 'nose'):
        col = metal(c, HULL, 3 if not c.bottom else 2)
        zi = hl(z)
        if (c.side and abs(c.n[2]) < 0.7) or c.top:
            if zi in KESTREL_SEAMS:
                col = HULL[1]
            elif zi - 1 in KESTREL_SEAMS and c.side:
                col = HULL[4]
        if side_x:
            if hl(y) == 15:
                col = NAVY[2]                      # boot-top line over the belly tiles
            if 21 <= y < 24:
                col = TEAL[3] if hl(y) == 23 else TEAL[2]   # cheat line
            if 20 <= y < 21:
                col = ORANGE[2]                    # pinstripe
            if m == 'hull' and registration(c, KESTREL_REG, 12 if c.n[0] > 0 else -31, 29):
                col = NAVY[2]
        if c.facing(2, -1) and 21 <= y < 24:
            col = TEAL[3] if hl(y) == 23 else TEAL[2]
        if c.top and m == 'hull' and abs(x) >= 6 and hl(abs(x)) == 6 and z > KESTREL_Z[1]:
            col = HULL[2]                          # walkway edge
        if m == 'nose' and c.facing(2, -1) and z < -54 and 19 <= y < 20 and abs(x) < 1:
            col = GLASS[2]                         # docking camera
        return col, em

    if m == 'tiles':
        return tile_belly(c, em, KESTREL_JETS)

    if m == 'pod':
        col = metal(c, HULL, 2)
        if c.bottom:
            col = TILE[2] if (hl(x) // 4 + hl(z) // 4) % 2 else TILE[1]
            if hl(x) % 4 == 0 or hl(z) % 4 == 0:
                col = TILE[0]
        elif side_x:
            col = metal(c, HULL, 3)
            if hl(z) % 9 == 0:
                col = HULL[1]                      # container ribs
            if c.j == c.fh - 2:
                col = hazard(c, a=hl(z), b=0, width=2)
            if 11 <= y < 13 and -12 <= z < -6:
                col = ORANGE[2] if hl(y) == 12 else ORANGE[1]   # cargo-door handle plate
        elif c.facing(2, -1) or c.facing(2, 1):
            col = metal(c, HULL, 3)
            if c.j == c.fh - 1:
                col = hazard(c, width=1)
        return col, em

    if m == 'canopy':
        if c.bottom:
            return STEEL_DARK[1], em
        frame = c.face == 'south' or (c.side and c.j == c.fh - 1) or -13 <= z < -11 or (c.top and abs(x) < 0.6)
        if c.top and (c.i == 0 or c.i == c.fw - 1):
            frame = True
        if frame:
            return metal(c, HULL, 3), em
        em['lights'] = GLOW_WINDOW
        return glass(c), em

    if m == 'windscreen':
        if c.bottom:
            return STEEL_DARK[1], em
        if c.top and (c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1) or abs(x) < 0.6):
            return metal(c, HULL, 3), em
        if not c.top:
            return metal(c, HULL, 3), em
        em['lights'] = GLOW_WINDOW
        return glass(c), em

    if m == 'nacelle':
        col = metal(c, HULL, 3)
        if c.side and hl(z) in (30, 31):
            col = ORANGE[2] if hl(z) == 30 else ORANGE[1]
        if c.side and hl(z) == 34:
            col = HULL[1]
        if c.bottom:
            col = metal(c, TILE, 3, bevel=False)
        return col, em

    if m == 'fin':
        col = metal(c, HULL, 3)
        if c.side and abs(c.n[0]) > 0.4:
            if c.j in (2, 3):
                col = TEAL[2] if c.j == 2 else ORANGE[2]
        if c.face == 'north':
            col = STEEL_DARK[2]
        return col, em

    if m == 'wing':
        col = metal(c, HULL, 3)
        if c.top:
            if hl(z) == c.tags.get('te', 99) - 7:
                col = HULL[2]                      # flap hinge line
            if hl(z) >= c.tags.get('te', 99) - 2:
                col = HULL[2] if hl(z) == c.tags.get('te', 99) - 2 else HULL[4]
            if c.tags.get('k') == 0 and hl(abs(x)) in (10, 11):
                col = TEAL[2]                      # wing-root fairing line
        if c.face == 'north':
            col = STEEL_DARK[2] if c.j else STEEL_DARK[3]   # leading-edge boot
        if c.side and c.fh <= 2 and c.face != 'north':
            col = HULL[4] if c.j == 0 else HULL[2]
        if c.bottom:
            col = metal(c, TILE, 3, bevel=False)
        return col, em

    if m == 'wingpod':
        col = metal(c, HULL, 3)
        if c.side and c.j == 1:
            col = ORANGE[2]
        return col, em

    raise KeyError(m)


# Kestrel cabin (texels, ship space). A tandem two-seater: the pilot up front, the passenger behind on a raised step
# so the passenger sees past the pilot's headrest. The whole hull fills the 4 x 7 block pad footprint
# (ShipClass.KESTREL: x -32..32, z -56..56) and stays under the pad's 3-block clearance (y < 48).
KESTREL_FLOOR = (11, 14)
KESTREL_SILL, KESTREL_ROOF = 25, (43, 45)
KESTREL_PILOT = (0, 17, -22)           # seat surface: eye at y 33.3, nine texels over the sill
KESTREL_PAX = (0, 20, -1)              # passenger: 21 texels aft, three texels higher (eye 36.3)
KESTREL_STEP = (17, -14)               # raised floor under the passenger: top y, front z
KESTREL_Z = (-42, 6)                   # cabin front wall, aft bulkhead
KESTREL_REG = 'KS-02'


def build_kestrel():
    """Exploration shuttle: long and low, swept delta wings with wingtip lights, twin engines, a long glazed tandem
    two-seat cabin (pilot ahead, passenger behind and a step higher), a cargo pod under the belly and a dorsal
    antenna. 0.5.1: rebuilt bigger (fills its 4 x 7 pad; until 0.5.0 the cabin held only the pilot and a passenger
    sat inside the hull behind it). Registration KS-02."""
    s = Ship('kestrel', 'Kestrel exploration shuttle')
    H = 'hull'
    f0, f1 = KESTREL_FLOOR
    z_front, z_back = KESTREL_Z
    # --- cockpit (see build_cockpit): one long cabin, glazed from the sill to the roof along both sides
    build_cockpit(s, floor=(f0, f1), sill=KESTREL_SILL, roof=KESTREL_ROOF, half=13, wall=2, z_front=z_front,
                  z_back=z_back, seat=KESTREL_PILOT, dash=(-40, -34, 21), windshield_top_z=-33, roof_front=-34,
                  aft_fairing=(30, 14, 10), low_console=True)
    # --- passenger: a raised step and the same seat, facing the nose
    step_y, step_z = KESTREL_STEP
    s.box(H, 'cabin_step', (-11, f1, step_z), (22, step_y - f1, z_back - 1 - step_z), 'cabin', ext='tiles')
    s.passengers = [KESTREL_PAX]
    seat_boxes(s, 'pax_', KESTREL_PAX, step_y, occ=1)
    s.pax_forward = (14, 30)            # the passenger looks ahead past the pilot's headrest, either side
    for side in (1, -1):                # canopy frame post between the two seats, outside the side glass
        s.box(H, 'canopy_post', (13 if side > 0 else -14, KESTREL_SILL, -12), (1, KESTREL_ROOF[0] - KESTREL_SILL, 1),
              'frame')
    s.pax_views = (('pax left', 0, 90, 5), ('pax ahead left', 0, 18, 2), ('pax ahead right', 0, -18, 2),
                   ('pax right', 0, -90, 5))
    # --- aft fuselage (as wide as the cabin), belly tiles, the cargo pod under the cabin
    s.box(H, 'fuselage', (-13, 14, z_back), (26, 16, 32), 'hull')
    s.box(H, 'belly', (-12, 11, z_back), (24, 3, 32), 'tiles')
    s.box(H, 'cargo_pod', (-8, 7, -26), (16, 4, 52), 'pod')
    s.box(H, 'deck_hump', (-9, 30, 14), (18, 6, 8), 'hull')
    s.box(H, 'deck', (-9, 30, 22), (18, 3, 14), 'hull')
    s.box(H, 'spine', (-3, 33, 22), (6, 2, 12), 'hull')
    # --- nose below the sightline (its top stays under the sill)
    s.box(H, 'nose_1', (-11, 12, -48), (22, 12, 6), 'nose')
    s.box(H, 'nose_2', (-8, 13, -53), (16, 10, 5), 'nose')
    s.box(H, 'nose_3', (-5, 14, -55), (10, 7, 2), 'nose')
    s.box(H, 'chin_light', (-2, 15, -56), (4, 2, 1), 'flood')
    # --- dorsal antenna with a strobe at the tip, sensor dome on the cabin roof
    s.box(H, 'antenna', (0, 35, 30), (1, 9, 1), 'antenna')
    s.box(H, 'antenna_bar', (-3, 41, 29.5), (7, 1, 1), 'antenna')
    s.box(H, 'antenna_strobe', (0, 44, 30), (1, 1, 1), 'beacon')
    s.box(H, 'sensor_dome', (-2, KESTREL_ROOF[1], -27), (4, 2, 4), 'dome')
    # --- RCS quads on the nose and tail
    for side in (1, -1):
        s.box(H, 'rcs', (11 if side > 0 else -13, 16, -47), (2, 2, 3), 'rcs')
        s.box(H, 'rcs', (13 if side > 0 else -15, 26, 30), (2, 2, 3), 'rcs')
    # --- twin engines with canted tail fins
    for side in (1, -1):
        cx = 8 * side
        s.box(H, 'nacelle', (cx - 6, 17, 36), (12, 12, 10), 'nacelle')
        s.box(H, 'bell_neck', (cx - 3, 20, 46), (6, 6, 2), 'bell')
        s.box(H, 'bell_mid', (cx - 4, 19, 48), (8, 8, 3), 'bell')
        s.box(H, 'bell_exit', (cx - 5, 18, 51), (10, 10, 4), 'bell_exit', lip=55)
        fin = s.box(H, 'tail_fin', (-1, 0, 0), (2, 11, 11), 'fin', pivot=(cx + 3 * side, 29, 34),
                    rot=(0, 0, -16 * side))
        s.box(fin, 'tail_fin_tip', (-1, 11, 4.5), (2, 3, 6), 'fin')
        s.box(fin, 'fin_strobe', (-1, 14, 7), (2, 1, 3), 'beacon')
    # --- swept delta wings: six spanwise steps, leading edge swept back, straight trailing edge
    lead = (-16, -12, -7, -2, 3, 8)
    span = ((12, 3), (15, 3), (18, 3), (21, 3), (24, 3), (27, 3))
    for side in (1, -1):
        for k in range(6):
            x0, w = span[k]
            te = 34 - k
            lo_x = x0 if side > 0 else -x0 - w
            s.box(H, 'wing', (lo_x, 18, lead[k]), (w, 2, te - lead[k]), 'wing', k=k, te=te)
        tip = 30 if side > 0 else -32
        s.box(H, 'wing_pod', (tip, 17, 12), (2, 4, 14), 'wingpod')
        s.box(H, 'nav_light', (tip, 17, 9), (2, 4, 3), 'nav_red' if side > 0 else 'nav_green')
        s.box(H, 'tip_strobe', (tip, 17, 26), (2, 3, 2), 'strobe_tip')
    # --- tricycle landing gear (gear group), mounts on the hull
    s.box(H, 'leg_mount', (-2, 10, -48), (4, 2, 4), 'mount')
    strut = s.box('gear', 'leg_strut', (-1, -6, -1), (2, 6, 2), 'strut', pivot=(0, 11, -46))
    s.box(strut, 'leg_piston', (-0.5, -4, -0.5), (1, 4, 1), 'piston', pivot=(0, -6, 0))
    s.box(strut, 'leg_foot', (-2.5, -11, -2.5), (5, 1, 5), 'foot')
    gamma, length, piston = 12.0, 10, 5
    pivot_y = 1 + (length + piston) * math.cos(math.radians(gamma))
    for side in (1, -1):
        cx, zc = 15 * side, 14
        s.box(H, 'leg_mount', (cx - 2, 16, zc - 2), (4, 2, 4), 'mount')
        strut = s.box('gear', 'leg_strut', (-1, -length, -1), (2, length, 2), 'strut',
                      pivot=(cx, pivot_y, zc), rot=(0, 0, gamma * side))
        s.box(strut, 'leg_piston', (-0.5, -piston, -0.5), (1, piston, 1), 'piston', pivot=(0, -length, 0))
        foot = s.frame(strut, 'leg_ankle', pivot=(0, -length - piston, 0), rot=(0, 0, -gamma * side))
        s.box(foot, 'leg_foot', (-2.5, -1, -2.5), (5, 1, 5), 'foot')
        s.box(foot, 'leg_foot_cap', (-1.5, 0, -1.5), (3, 1, 3), 'foot')
    # --- plumes: four lift jets under the wing roots (down) and the two main engines (aft)
    for jx, jz in KESTREL_JETS:
        s.box('plume', 'plume_core', (-1, -9, -1), (2, 9, 2), 'plume_core', pivot=(jx, 18, jz))
        s.box('plume', 'plume', (-2, -14, -2), (4, 14, 4), 'plume', pivot=(jx, 18, jz))
    for side in (1, -1):
        s.box('plume', 'plume_core', (-1.5, -14, -1.5), (3, 14, 3), 'plume_core', pivot=(8 * side, 23, 55),
              rot=(-90, 0, 0))
        s.box('plume', 'plume', (-3, -22, -3), (6, 22, 6), 'plume', pivot=(8 * side, 23, 55), rot=(-90, 0, 0))
    s.paint = cockpit_aware(paint_kestrel)
    s.preview_scale = 4
    return s


# ------------------------------------------------------------------------------------------ Wayfarer

WAYFARER_JETS = ((-18, -50), (18, -50), (-18, 52), (18, 52))
WAYFARER_HATCH_Z = (-10, 12)


def _window_row(c):
    """Lit cabin windows along both sides of the main hull (a gap on the port side for the airlock)."""
    if not (c.side and abs(c.n[0]) > 0.7):
        return None
    y, z = c.y, c.z
    if c.n[0] > 0 and WAYFARER_HATCH_Z[0] - 4 <= z < WAYFARER_HATCH_Z[1] + 4:
        return None
    if not (-78 <= z < 74):
        return None
    k = math.floor((z + 78) / 12)
    z0 = -78 + 12 * k
    if 47 <= y < 53 and z0 <= z < z0 + 8:
        if 48 <= y < 52 and z0 + 1 <= z < z0 + 7:
            return 'glass'
        return 'frame'
    return None


def paint_wayfarer(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    if m == 'bell_exit' and c.facing(2, 1):
        return round_nozzle(c, em), em
    g = generic_parts(c, em)
    if g is not None:
        return g
    side_x = c.side and abs(c.n[0]) > 0.7

    if m in ('hull', 'hull_low', 'bridge', 'eng'):
        lvl = 3 if m != 'hull_low' else 2
        col = metal(c, HULL, lvl if not c.bottom else 2)
        zi = hl(z)
        if (c.side or c.top) and abs(c.n[2]) < 0.7:
            if zi % 16 == 0:
                col = HULL[1]                       # frame seams every 16 texels
            elif zi % 16 == 1 and c.side:
                col = HULL[4]
            elif zi % 16 == 15 and c.side and hl(y) % 4 == 0:
                col = HULL[2]                       # rivet rows
        if side_x and hl(y) == 57:
            col = HULL[1]                           # longitudinal seam under the shoulder
        if side_x and m in ('hull', 'eng', 'bridge'):
            if 42 <= y < 46:
                col = TEAL[3] if hl(y) == 45 else TEAL[2]   # cheat line
            elif 41 <= y < 42:
                col = ORANGE[2]                     # pinstripe
            elif 27 <= y < 30:
                col = NAVY[2] if hl(y) != 29 else NAVY[3]   # boot-top band
        if m == 'hull_low' and side_x:
            col = NAVY[1] if hl(y) % 5 == 0 else NAVY[2]    # navy lower hull
        if c.facing(2, -1) and m != 'bridge' and 42 <= y < 46:
            col = TEAL[3] if hl(y) == 45 else TEAL[2]
        if m == 'hull' and side_x and registration(c, 'WF-03', -74 if c.n[0] > 0 else 36, 40, 2):
            col = NAVY[2]
        if m == 'hull':
            w = _window_row(c)
            if w == 'glass':
                em['lights'] = GLOW_WINDOW
                return (GLASS[3] if hl(y) == 51 else GLASS[1]), em
            if w == 'frame':
                return STEEL_DARK[2], em
        if c.top and m in ('hull', 'eng'):
            if abs(x) < 26 and hl(z) % 8 == 0 and y > 70:
                col = HULL[2]                       # crown deck plates
            if y > 70 and hl(abs(x)) == 22 and hl(z) % 4 < 2:
                col = hazard(c, a=hl(z), b=0, width=1)   # walkway edge marks
        if m == 'eng' and side_x and 47 <= y < 55:
            col = STEEL_DARK[3] if hl(z) % 3 else STEEL_DARK[1]   # engineering louvres
        if m == 'eng' and side_x and hl(y) in (33, 34) and hl(z) % 6 < 3:
            col = hazard(c, a=hl(z), b=hl(y), width=1)
        if m == 'bridge':
            in_band = 38 <= y < 58 and z < -84 and not c.bottom
            if in_band and (c.side or c.facing(2, -1)) or (c.top and z < -98 and y > 50):
                u = side_u(c) if c.side else x
                frame = (hl(u) % 8 == 0) or hl(y) == 47 or (c.top and hl(z) % 6 == 0)
                if frame:
                    return metal(c, HULL, 3, bevel=False), em
                em['lights'] = GLOW_WINDOW
                return glass(c), em
        return col, em

    if m == 'tiles':
        return tile_belly(c, em, WAYFARER_JETS, jet_r=4)

    if m == 'sponson':
        col = metal(c, HULL, 3)
        if side_x:
            if c.j == 1:
                col = ORANGE[2]
            if 3 <= c.j <= c.fh - 3 and hl(z) % 4 == 0:
                col = STEEL_DARK[2]
        if c.facing(2, -1) or c.facing(2, 1):
            col = STEEL_DARK[3] if c.j % 2 else STEEL_DARK[2]
        return col, em

    if m == 'spine':
        col = metal(c, HULL, 3)
        if c.side and c.j == c.fh - 1:
            col = HULL[1]
        if c.top and abs(x) < 1:
            col = TEAL[2]
        if c.top and hl(z) % 10 == 0:
            col = HULL[2]
        return col, em

    if m == 'dock_ring':
        col = metal(c, STEEL_DARK, 3)
        if c.top:
            cx_, cz_ = 0, c.tags.get('cz', 0)
            r = math.hypot(x - cx_, z - cz_)
            if r < 3.5:
                col = HULL[3] if r < 2.5 else STEEL_DARK[1]
            elif r < 5.5:
                col = ORANGE[2] if int((math.degrees(math.atan2(z - cz_, x)) + 360) // 45) % 2 else STEEL_DARK[2]
        return col, em

    if m == 'airlock':
        if not c.facing(0, 1):
            return metal(c, STEEL_DARK, 2), em
        i, j, fw, fh = c.i, c.j, c.fw, c.fh
        if i <= 1 or i >= fw - 2 or j <= 1 or j >= fh - 2:
            return hazard(c), em
        if i == 2 or i == fw - 3 or j == 2 or j == fh - 3:
            return STEEL_DARK[1], em
        col = HULL[3] if i > 3 and j > 3 else HULL[2]
        if i == fw // 2:
            col = HULL[1]                            # door split
        if 5 <= j <= 8 and (fw // 2 - 4 <= i <= fw // 2 - 2 or fw // 2 + 2 <= i <= fw // 2 + 4):
            col = GLASS[3] if j == 5 else GLASS[1]
            em['lights'] = GLOW_WINDOW
        if j == fh - 8 and i in (fw // 2 - 1, fw // 2 + 1):
            col = TEAL[3]
            em['lights'] = (40, 200, 170, 255)
        if j == fh - 5:
            col = STEEL_DARK[2]
        return col, em

    if m == 'airlock_sign':
        em['lights'] = (60, 220, 120, 255)
        return SH_GREEN_LIGHT if c.facing(0, 1) else STEEL_DARK[2], em

    if m == 'nacelle':
        col = metal(c, HULL, 3)
        if c.side and c.j in (2, 3):
            col = ORANGE[2] if c.j == 2 else ORANGE[1]
        if c.facing(2, 1) or c.facing(2, -1):
            col = STEEL_DARK[2] if (c.i in (0, c.fw - 1) or c.j in (0, c.fh - 1)) else STEEL_DARK[1]
        return col, em

    if m == 'strut_big':
        col = metal(c, STEEL_DARK, 3, bevel=False)
        if c.side and c.j in (2, 3):
            col = ORANGE[2] if (c.i + c.j) % 2 == 0 else STEEL_DARK[0]
        return col, em

    if m == 'mast':
        return (STEEL[4] if c.j == 0 else STEEL[2]), em

    raise KeyError(m)


def round_nozzle(c, em):
    """A large engine exit seen end-on: a round rolled rim inside the square bell, dark interior, glowing throat."""
    cx, cy = (c.fw - 1) / 2, (c.fh - 1) / 2
    r = math.hypot(c.i - cx, c.j - cy)
    rim = cx
    if r > rim + 0.4:
        return BELL[2] if (c.i + c.j) % 2 else BELL[1]      # square corners of the bell
    if r > rim - 1.2:
        return BELL[4] if (c.i - cx) + (c.j - cy) < 0 else BELL[3]
    if r > rim - 2.2:
        return BELL[1]
    if r < rim * 0.32:
        em['thrust'] = (255, 220, 140, 255)
        return BELL[1]
    if r < rim * 0.5:
        em['thrust'] = (200, 90, 30, 255)
        return BELL[0]
    return BLACK


SH_GREEN_LIGHT = hexc('8ff0a0')

# Main hull cross-section (half width, y0, y1) from keel to crown: an octagon-like, rounded profile.
WAYFARER_PROFILE = [(24, 14, 18, 'tiles'), (36, 18, 22, 'hull_low'), (44, 22, 27, 'hull_low'), (50, 27, 58, 'hull'),
                    (46, 58, 64, 'hull'), (38, 64, 69, 'hull'), (26, 69, 73, 'hull')]


def _section(s, name, z0, depth, sw, sh, mats=None, cy=44):
    """One hull section: the profile scaled by sw (width) and sh (height, about y = cy)."""
    for k, (hw, y0, y1, mat) in enumerate(WAYFARER_PROFILE):
        w = int(round(hw * sw))
        a = int(round(cy + (y0 - cy) * sh))
        b = int(round(cy + (y1 - cy) * sh))
        if w < 3 or b <= a:
            continue
        mat = mats(k, mat) if mats else mat
        s.box('hull', f'{name}_{k}', (-w, a, z0), (2 * w, b - a, depth), mat)


def build_wayfarer():
    """Deep-space exploration vessel (about 7 x 5 x 15 blocks): a long rounded hull that tapers into a glazed bridge
    with panoramic windows at the nose and into an engineering section with three large engines at the stern; lit
    cabin windows down both sides, a docking airlock on the port side, radiator fins, floodlights, a dorsal spine with
    a docking ring, four landing struts plus a nose strut. Registration WF-03."""
    s = Ship('wayfarer', 'Wayfarer deep-space vessel')
    H = 'hull'

    def bow(k, mat):
        return 'hull_low' if mat == 'tiles' or k <= 2 else 'bridge'

    def stern(k, mat):
        return 'hull_low' if k <= 2 else 'eng'
    # --- main hull, bow (four tapering sections, glazed) and stern (two tapering sections)
    _section(s, 'hull', -84, 164, 1.0, 1.0)
    _section(s, 'bow_1', -96, 12, 0.92, 0.94, bow)
    _section(s, 'bow_2', -106, 10, 0.82, 0.86, bow)
    _section(s, 'bow_3', -114, 8, 0.68, 0.74, bow)
    _section(s, 'bow_4', -119, 5, 0.5, 0.56, bow)
    _section(s, 'stern_1', 80, 12, 0.94, 0.95, stern)
    _section(s, 'stern_2', 92, 10, 0.86, 0.9, stern)
    # --- three large engines
    engines = ((0, 51, 24), (26, 36, 22), (-26, 36, 22))
    for cx, cy, size in engines:
        h = size // 2
        s.box(H, 'engine_mount', (cx - h, cy - h, 102), (size, size, 3), 'nacelle')
        s.box(H, 'bell_neck', (cx - h + 4, cy - h + 4, 105), (size - 8, size - 8, 3), 'bell')
        s.box(H, 'bell_mid', (cx - h + 2, cy - h + 2, 108), (size - 4, size - 4, 4), 'bell')
        s.box(H, 'bell_exit', (cx - h, cy - h, 112), (size, size, 5), 'bell_exit', lip=115)
    # --- radiator fins: two canted dorsal panels over engineering, two flat side panels
    for side in (1, -1):
        s.box(H, 'radiator', (-1, 0, 0), (2, 10, 20), 'radiator', pivot=(20 * side, 68, 79), rot=(0, 0, -30 * side))
        s.box(H, 'radiator_side', (50 if side > 0 else -56, 36, 82), (6, 2, 18), 'radiator')
    # --- side sponsons (equipment fairings) aft of the airlock
    for side in (1, -1):
        s.box(H, 'sponson', (50 if side > 0 else -54, 29, 24), (4, 9, 48), 'sponson')
    # --- port airlock (x+) near the middle, with a green "ready" lamp above
    s.box(H, 'airlock', (50, 29, WAYFARER_HATCH_Z[0]), (3, 24, WAYFARER_HATCH_Z[1] - WAYFARER_HATCH_Z[0]), 'airlock')
    s.box(H, 'airlock_lamp', (50, 55, 0), (2, 2, 2), 'airlock_sign')
    # --- dorsal spine with a docking ring, sensor dome, comms mast with strobe, aft strobe
    s.box(H, 'spine', (-8, 73, -64), (16, 3, 120), 'spine')
    s.box(H, 'dock_ring', (-7, 76, -28), (14, 2, 14), 'dock_ring', cz=-21)
    s.box(H, 'sensor_dome', (-5, 76, 24), (10, 2, 10), 'dome')
    s.box(H, 'mast', (-1, 76, -52), (2, 3, 2), 'mast')
    s.box(H, 'mast_strobe', (-1, 79, -52), (2, 1, 2), 'beacon')
    s.box(H, 'aft_strobe', (-1, 73, 74), (2, 2, 4), 'beacon')
    # --- navigation lights (red port, green starboard) and floodlights
    s.box(H, 'nav_light', (50, 46, -82), (2, 3, 4), 'nav_red')
    s.box(H, 'nav_light', (-52, 46, -82), (2, 3, 4), 'nav_green')
    for side in (1, -1):
        s.box(H, 'floodlight', (14 * side - 3, 20, -100), (6, 3, 3), 'flood')
        s.box(H, 'floodlight', (22 * side - 3, 73, -84), (6, 2, 3), 'flood')
        s.box(H, 'rcs', (50 if side > 0 else -52, 60, -70), (2, 3, 4), 'rcs')
        s.box(H, 'rcs', (46 if side > 0 else -48, 60, 84), (2, 3, 4), 'rcs')
    # --- landing struts (gear group): four splayed main struts and a nose strut
    gamma, length, piston = 14.0, 10, 6
    pivot_y = 3 + (length + piston) * math.cos(math.radians(gamma))
    for side in (1, -1):
        for zc in (-56, 56):
            cx = 30 * side
            s.box(H, 'leg_mount', (cx - 4, pivot_y - 1, zc - 4), (8, 3, 8), 'mount')
            strut = s.box('gear', 'leg_strut', (-2, -length, -2), (4, length, 4), 'strut_big',
                          pivot=(cx, pivot_y, zc), rot=(0, 0, gamma * side))
            s.box(strut, 'leg_piston', (-1, -piston, -1), (2, piston, 2), 'piston', pivot=(0, -length, 0))
            foot = s.frame(strut, 'leg_ankle', pivot=(0, -length - piston, 0), rot=(0, 0, -gamma * side))
            s.box(foot, 'leg_foot', (-5, -3, -5), (10, 2, 10), 'foot')
            s.box(foot, 'leg_foot_cap', (-3, -1, -3), (6, 1, 6), 'foot')
    s.box(H, 'leg_mount', (-4, 19, -95.5), (8, 2, 7), 'mount')
    strut = s.box('gear', 'leg_strut', (-2, -11, -2), (4, 11, 4), 'strut_big', pivot=(0, 20.5, -92))
    s.box(strut, 'leg_piston', (-1, -7, -1), (2, 7, 2), 'piston', pivot=(0, -11, 0))
    s.box(strut, 'leg_foot', (-4, -20.5, -4), (8, 2, 8), 'foot')
    # --- plumes: four belly lift jets (down) and the three main engines (aft)
    for jx, jz in WAYFARER_JETS:
        s.box('plume', 'plume_core', (-2, -12, -2), (4, 12, 4), 'plume_core', pivot=(jx, 14, jz))
        s.box('plume', 'plume', (-3, -18, -3), (6, 18, 6), 'plume', pivot=(jx, 14, jz))
    for cx, cy, size in engines:
        s.box('plume', 'plume_core', (-4, -30, -4), (8, 30, 8), 'plume_core', pivot=(cx, cy, 117), rot=(-90, 0, 0))
        s.box('plume', 'plume', (-8, -46, -8), (16, 46, 16), 'plume', pivot=(cx, cy, 117), rot=(-90, 0, 0))
    s.paint = paint_wayfarer
    s.preview_scale = 2
    return s


# ------------------------------------------------------------------------------------------ Condor

CONDOR_SEAMS = (-60, -37, -30, -8, 16, 38)
CONDOR_DUCTS = ((41, 7), (-41, 7))              # ducted lift fans (x, z of the duct centre), axis vertical
CONDOR_WINDOWS = ((-28, -12), (-4, 12), (20, 34))   # cabin window spans (z), both sides, centred on the seat rows
CONDOR_SILL, CONDOR_HEAD = 27, 40               # cabin window band (y)
CONDOR_FLOOR, CONDOR_SEAT_Y, CONDOR_ROOF = 15, 19, 46
# (x, z): three forward-facing rows, 2 + 2 + 1, one row per window span. (Until 0.5.0 the second row seated three at
# x -13, 0, 13: elbow to elbow they clipped into each other and the outer two into the cabin walls; see check_occupants.)
CONDOR_PASSENGERS = ((-10, -20), (10, -20), (-10, 4), (10, 4), (0, 28))
CONDOR_REG = 'CN-04'


def paint_condor(c):
    m, x, y, z = c.mat, c.x, c.y, c.z
    em = {}
    g = generic_parts(c, em)
    if g is not None:
        return g
    side_x = c.side and abs(c.n[0]) > 0.7

    if m in ('hull', 'nose'):
        col = metal(c, HULL, 3 if not c.bottom else 2)
        zi = hl(z)
        if (c.side and abs(c.n[2]) < 0.7) or c.top:
            if zi in CONDOR_SEAMS:
                col = HULL[1]
            elif zi - 1 in CONDOR_SEAMS and c.side:
                col = HULL[4]
        if side_x:
            if hl(y) == 15:
                col = NAVY[2]                          # boot-top line over the belly tiles
            if 24 <= y < 27:
                col = TEAL[3] if hl(y) == 26 else TEAL[2]   # cheat line under the windows
            if 23 <= y < 24:
                col = ORANGE[2]                        # pinstripe
            if hl(y) == CONDOR_HEAD:
                col = HULL[2]                          # window head seam
            if m == 'hull' and abs(x) >= 22 and registration(c, CONDOR_REG, -26 if c.n[0] > 0 else 7, 21):
                col = NAVY[2]
        if c.side and abs(c.n[2]) > 0.7 and CONDOR_SILL <= y < CONDOR_HEAD and abs(x) >= 20:
            col = STEEL_DARK[2] if hl(y) % 4 else STEEL_DARK[3]   # window reveals: dark gasket
        if c.facing(2, -1) and 24 <= y < 27:
            col = TEAL[3] if hl(y) == 26 else TEAL[2]
        if c.top and m == 'hull' and abs(x) < 8 and hl(abs(x)) == 7 and z > -36:
            col = HULL[2]                              # walkway edge on the roof
        return col, em

    if m == 'tiles':
        return tile_belly(c, em, ())

    if m == 'wing':
        col = metal(c, HULL, 3)
        if c.face == 'north':
            col = STEEL_DARK[2] if c.j else STEEL_DARK[3]   # leading-edge boot
        if c.top and hl(z) in (-3, 16):
            col = TEAL[2]
        if c.bottom:
            col = metal(c, TILE, 3, bevel=False)
        return col, em

    if m == 'duct':
        cx, cz = CONDOR_DUCTS[0 if x > 0 else 1]
        r = max(abs(x - cx), abs(z - cz))
        inward = c.side and (c.n[0] * (cx - x) + c.n[2] * (cz - z)) > 0.5
        if inward:                                     # inside the duct: dark walls, a lit thruster ring at the exit
            col = STEEL_DARK[1] if hl(y) % 3 else STEEL_DARK[2]
            if y < 20:
                em['lights'] = (40, 150, 170, 255) if hl(y) != 18 else (90, 210, 230, 255)
                em['thrust'] = (255, 170, 80, 255)
                col = SH_CYAN[3] if hl(y) == 18 else SH_CYAN[2]
            return col, em
        if c.bottom:
            col = STEEL_DARK[2]
            if r < 8:                                  # glowing inner lip seen from below
                em['lights'] = (60, 180, 200, 255)
                em['thrust'] = (255, 190, 110, 255)
                col = SH_CYAN[3]
            return col, em
        if c.top:
            return (STEEL_DARK[3] if r < 8 else STEEL_DARK[2]), em
        col = metal(c, HULL, 3)
        if 27 <= y < 29:
            col = ORANGE[2] if hl(y) == 28 else ORANGE[1]
        if hl(y) == 19:
            col = HULL[1]
        if hl(y) == 22 and c.side:
            col = TEAL[2]
        return col, em

    if m == 'fan':
        if c.top:
            return (TEAL[2] if c.tags.get('hub') else STEEL_DARK[3]), em
        return metal(c, STEEL_DARK, 2), em

    if m == 'ramp':
        col = metal(c, HULL, 3)
        if c.facing(2, 1):
            if c.i < 2 or c.i >= c.fw - 2 or c.j < 2:
                col = hazard(c, width=2)               # hazard border round the ramp
            elif c.j >= c.fh - 2:
                col = STEEL_DARK[2] if c.j == c.fh - 1 else STEEL_DARK[3]   # hinge
            elif (c.i - 2) % 6 == 5:
                col = HULL[1]                          # stiffening ribs
            if 10 <= c.j < 12 and abs(c.i - c.fw / 2 + 0.5) < 2:
                col = ORANGE[2]                        # release handle
        return col, em

    if m == 'fin':
        col = metal(c, HULL, 3)
        if c.side and abs(c.n[0]) > 0.4 and c.j in (2, 3):
            col = TEAL[2] if c.j == 2 else ORANGE[2]
        if c.face == 'north':
            col = STEEL_DARK[2]
        return col, em

    raise KeyError(m)


def build_condor():
    """Multiplayer dropship (about 9 x 6 x 4 blocks): a wide, stubby troop carrier. A broad wrap-around glass
    cockpit at the nose seats the pilot front-centre; through a doorway in the bulkhead lies a cabin with five
    forward-facing passenger seats in three rows (2 + 2 + 1) beside real side windows. Chunky sponsons along the lower hull
    carry two short wings with big ducted lift fans (lit thruster rings) and four sturdy landing legs; a closed rear
    ramp sits under a tail overhang with twin swept fins. Registration CN-04."""
    s = Ship('condor', 'Condor dropship')
    H = 'hull'
    f0, f1, sy, r0, r1 = 12, CONDOR_FLOOR, CONDOR_SEAT_Y, CONDOR_ROOF, 48
    # --- cockpit (see build_cockpit): seat y 19 puts the pilot's eye at 35.3, nine texels over the sill; the seat
    #     sits far enough aft that the side view at 55 degrees passes behind the windshield posts
    build_cockpit(s, floor=(f0, f1), sill=26, roof=(r0, r1), half=22, wall=2, z_front=-72, z_back=-36,
                  seat=(0, sy, -44), dash=(-70, -63, 19), windshield_top_z=-64, roof_front=-66, door=(6, 24),
                  low_console=True)
    # --- passenger cabin: floor, walls with a window band (pillars + glass), roof and the aft wall
    zc0, zc1 = -36, 40
    s.cockpit['rooms'] = [((-20, 20), (f1, r0), (zc0, zc1))]
    s.box(H, 'cabin_floor', (-23, f0, zc0), (46, f1 - f0, zc1 - zc0), 'cabin', ext='tiles')
    s.box(H, 'cabin_roof', (-23, r0, zc0), (46, r1 - r0, zc1 - zc0), 'cabin', ext='hull')
    pillars = [(zc0, CONDOR_WINDOWS[0][0])] + [(CONDOR_WINDOWS[k][1], CONDOR_WINDOWS[k + 1][0])
                                               for k in range(len(CONDOR_WINDOWS) - 1)] + [(CONDOR_WINDOWS[-1][1], zc1)]
    for side in (1, -1):
        x0 = 20 if side > 0 else -23
        s.box(H, 'cabin_wall', (x0, f1, zc0), (3, CONDOR_SILL - f1, zc1 - zc0), 'cabin', ext='hull')
        s.box(H, 'cabin_wall_top', (x0, CONDOR_HEAD, zc0), (3, r0 - CONDOR_HEAD, zc1 - zc0), 'cabin', ext='hull')
        for za, zb in pillars:
            s.box(H, 'cabin_pillar', (x0, CONDOR_SILL, za), (3, CONDOR_HEAD - CONDOR_SILL, zb - za), 'cabin', ext='hull')
        for za, zb in CONDOR_WINDOWS:
            s.box('glass', 'cabin_window', (21 if side > 0 else -22, CONDOR_SILL, za),
                  (1, CONDOR_HEAD - CONDOR_SILL, zb - za), 'glass')
    s.box(H, 'aft_wall', (-23, f0, zc1), (46, r1 - f0, 4), 'cabin', ext='hull')
    s.box(H, 'crown', (-17, r1, -66), (34, 2, 110), 'hull')            # narrower crown: bevelled roof edges
    r1 += 2
    # --- passenger seats (same seat as the pilot's: cushion, backrest, headrest), facing the nose
    s.passengers = []
    for px, pz in CONDOR_PASSENGERS:
        seat_boxes(s, 'pax_', (px, sy, pz), f1, occ=len(s.passengers) + 1)
        s.passengers.append((px, sy, pz))
    # --- belly tiles, nose below the sightline, chin floodlight
    s.box(H, 'belly', (-19, 9, -76), (38, 3, 120), 'tiles')
    s.box(H, 'nose_1', (-20, 10, -78), (40, 16, 6), 'nose')
    s.box(H, 'nose_2', (-16, 11, -83), (32, 13, 5), 'nose')
    s.box(H, 'nose_3', (-10, 12, -86), (20, 9, 3), 'nose')
    s.box(H, 'chin_light', (-3, 14, -87), (6, 2, 1), 'flood')
    # --- rear: closed ramp under a tail overhang, twin canted fins with strobes
    s.box(H, 'ramp', (-15, 11, 44), (30, 28, 2), 'ramp')
    s.box(H, 'tail_boom', (-20, 39, 44), (40, 9, 8), 'hull')
    for side in (1, -1):
        s.box(H, 'ramp_ram', (16 if side > 0 else -18, 14, 44), (2, 22, 2), 'piston')
        fx = 15 * side - 1
        s.box(H, 'tail_fin', (fx, r1, 20), (2, 4, 30), 'fin')
        s.box(H, 'tail_fin_b', (fx, r1 + 4, 30), (2, 3, 20), 'fin')
        s.box(H, 'tail_fin_c', (fx, r1 + 7, 39), (2, 2, 11), 'fin')
        s.box(H, 'fin_strobe', (fx, r1 + 9, 44), (2, 1, 4), 'beacon')
    # --- roof: sensor dome over the cockpit, spine and antenna over the cabin
    s.box(H, 'sensor_dome', (-3, r1, -58), (6, 2, 6), 'dome')
    s.box(H, 'spine', (-6, r1, -30), (12, 2, 56), 'hull')
    s.box(H, 'antenna', (3, r1 + 2, -12), (1, 6, 1), 'antenna')
    # --- RCS quads on the nose and the tail
    for side in (1, -1):
        s.box(H, 'rcs', (20 if side > 0 else -22, 18, -77), (2, 3, 3), 'rcs')
        s.box(H, 'rcs', (23 if side > 0 else -25, 41, 36), (2, 3, 3), 'rcs')
    # --- sponsons: chunky equipment fairings along the lower hull that carry the wings and the landing legs
    for side in (1, -1):
        s.box(H, 'sponson', (22 if side > 0 else -27, 11, -60), (5, 12, 96), 'hull')
    # --- short wings carrying the ducted lift fans (axis vertical): four duct walls, a hub on four stator vanes
    for side in (1, -1):
        cx, cz = CONDOR_DUCTS[0 if side > 0 else 1]
        s.box(H, 'wing', (27 if side > 0 else -32, 18, -6), (5, 5, 26), 'wing')
        x0 = cx - 9
        s.box(H, 'duct', (x0, 17, cz - 9), (18, 14, 2), 'duct')
        s.box(H, 'duct', (x0, 17, cz + 7), (18, 14, 2), 'duct')
        s.box(H, 'duct', (x0, 17, cz - 7), (2, 14, 14), 'duct')
        s.box(H, 'duct', (x0 + 16, 17, cz - 7), (2, 14, 14), 'duct')
        s.box(H, 'fan_hub', (cx - 2, 22, cz - 2), (4, 3, 4), 'fan', hub=True)
        s.box(H, 'fan_vane', (x0 + 2, 23, cz - 1), (5, 1, 2), 'fan')
        s.box(H, 'fan_vane', (cx + 2, 23, cz - 1), (5, 1, 2), 'fan')
        s.box(H, 'fan_vane', (cx - 1, 23, cz - 7), (2, 1, 5), 'fan')
        s.box(H, 'fan_vane', (cx - 1, 23, cz + 2), (2, 1, 5), 'fan')
        s.box(H, 'nav_light', (x0 + 18 if side > 0 else x0 - 1, 23, cz - 2), (1, 3, 4),
              'nav_red' if side > 0 else 'nav_green')
    # --- four sturdy landing legs (gear group), mounts under the sponsons
    gamma, length, piston = 15.0, 6, 3
    pivot_y = 1 + (length + piston) * math.cos(math.radians(gamma))
    for side in (1, -1):
        for zc in (-50, 26):
            cx = 24 * side
            s.box(H, 'leg_mount', (cx - 3, 8, zc - 3), (6, 3, 6), 'mount')
            strut = s.box('gear', 'leg_strut', (-1.5, -length, -1.5), (3, length, 3), 'strut',
                          pivot=(cx, pivot_y, zc), rot=(0, 0, gamma * side))
            s.box(strut, 'leg_piston', (-1, -piston, -1), (2, piston, 2), 'piston', pivot=(0, -length, 0))
            foot = s.frame(strut, 'leg_ankle', pivot=(0, -length - piston, 0), rot=(0, 0, -gamma * side))
            s.box(foot, 'leg_foot', (-3, -1, -3), (6, 1, 6), 'foot')
            s.box(foot, 'leg_foot_cap', (-2, 0, -2), (4, 1, 4), 'foot')
    # --- plumes: one downward jet from each ducted fan
    for cx, cz in CONDOR_DUCTS:
        s.box('plume', 'plume_core', (-2, -12, -2), (4, 12, 4), 'plume_core', pivot=(cx, 17, cz))
        s.box('plume', 'plume', (-5, -20, -5), (10, 20, 10), 'plume', pivot=(cx, 17, cz))
    s.paint = cockpit_aware(paint_condor)
    s.preview_scale = 3
    return s


def render_fp(ship, tex, emiss, eye, yaw, pitch, size=(288, 162), fov=70.0):
    """Perspective view from a seated occupant's eye (Minecraft's default 70 degree vertical FOV): opaque boxes,
    translucent glass blended on top, a pale sky and a landing-pad ground with a block grid at y = 0."""
    import generate_vehicle_models as gvm      # imported here: that module imports this one
    W, H = size
    eye = np.array(eye, float)
    f = _dir(yaw, pitch)
    right = np.cross(np.array([0.0, 1.0, 0.0]), f)
    right /= np.linalg.norm(right)
    cam_up = np.cross(f, right)
    th = math.tan(math.radians(fov) / 2)
    uu, vv = np.meshgrid(((np.arange(W) + 0.5) / W * 2 - 1) * th * W / H, (1 - (np.arange(H) + 0.5) / H * 2) * th)
    dirs = f[None, :] + uu.reshape(-1, 1) * right[None, :] + vv.reshape(-1, 1) * cam_up[None, :]
    dirs /= np.linalg.norm(dirs, axis=1, keepdims=True)
    n = len(dirs)
    o_m, d_m = FLIP @ eye, dirs @ FLIP
    tex_arr = np.asarray(tex).astype(np.float32)
    glow_arr = np.asarray(emiss['lights']).astype(np.float32)[..., :3] * 0.3
    best = np.full(n, np.inf)
    col = np.zeros((n, 3))
    panes = []
    for cube in ship.cubes():
        if cube.part.group() == 'plume':
            continue
        t0, t1, axis, d, o = gvm._cube_hits(cube, o_m, d_m)
        hit = (t0 <= t1) & (t0 > 1e-6)
        is_glass = cube.part.group() == 'glass'
        sel = hit if is_glass else hit & (t0 < best)
        if not sel.any():
            continue
        rgb, a, glow, nrm = gvm._sample(cube, tex_arr, glow_arr, axis, d, o, t0, sel)
        light = np.array([gvm._shade(nn, False) for nn in nrm])
        cc = np.clip(rgb * light[:, None] + glow, 0, 255)
        if is_glass:
            g = np.full(n, np.inf)
            g[sel] = t0[sel]
            c3 = np.zeros((n, 3))
            c3[sel] = cc
            aa = np.zeros(n)
            aa[sel] = a / 255
            panes.append((g, c3, aa))
        else:
            best[sel] = t0[sel]
            col[sel] = cc
    up_k = np.clip(dirs[:, 1], 0, 1)[:, None]
    sky = np.array([190, 210, 225]) * (1 - up_k) + np.array([95, 140, 190]) * up_k
    tf = np.where(dirs[:, 1] < -1e-6, -eye[1] / np.where(dirs[:, 1] < -1e-6, dirs[:, 1], -1), np.inf)
    fp = eye[None, :] + dirs * np.where(np.isfinite(tf), tf, 0)[:, None]
    line = (np.abs((fp[:, 0] + 8) % 16 - 8) < 0.5) | (np.abs((fp[:, 2] + 8) % 16 - 8) < 0.5)
    ground = np.where(line[:, None], [70, 76, 84], [104, 110, 118])
    fog = 1 - np.exp(-np.where(np.isfinite(tf), tf, 1e4) / 900)[:, None]
    bg = np.where(np.isfinite(tf)[:, None], ground * (1 - fog) + sky * fog, sky)
    img = np.where(np.isfinite(best)[:, None], col, bg)
    if panes:
        g = np.stack([p_[0] for p_ in panes])
        cc = np.stack([p_[1] for p_ in panes])
        aa = np.stack([p_[2] for p_ in panes])
        order = np.argsort(-g, axis=0)
        for k in range(len(panes)):
            idx = order[k]
            gk = g[idx, np.arange(n)]
            ak = np.where(gk < best, aa[idx, np.arange(n)], 0)[:, None]
            img = img * (1 - ak) + cc[idx, np.arange(n)] * ak
    return Image.fromarray(np.clip(img, 0, 255).reshape(H, W, 3).astype(np.uint8), 'RGB')


def passenger_eyes(ship):
    return [(x, y + EYE_ABOVE_SEAT, z) for x, y, z in getattr(ship, 'passengers', ())]


FP_VIEWS = (('pilot ahead', 0, 0), ('pilot left', 70, 0), ('pilot right', -70, 0), ('pilot down', 0, -30))
PAX_VIEWS = (('pax 1 right', 0, -90, 5), ('pax 2 left', 1, 90, 5), ('pax 3 right', 2, -90, 5),
             ('pax 4 left', 3, 90, 5), ('pax 5 ahead', 4, 0, 0))     # Condor; a ship may set its own pax_views


def fp_rows(ship, tex, emiss):
    """Two rows of first-person views: the pilot (ahead, left, right, down) and each passenger out of a window."""
    eye = ship.cockpit['eye']
    pilot = [label(render_fp(ship, tex, emiss, eye, yaw, pitch), name, (240, 244, 246))
             for name, yaw, pitch in FP_VIEWS]
    eyes = passenger_eyes(ship)
    pax = [label(render_fp(ship, tex, emiss, eyes[k], yaw, pitch, size=(230, 130)), name, (240, 244, 246))
           for name, k, yaw, pitch in getattr(ship, 'pax_views', PAX_VIEWS)]
    return [pilot, pax]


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
    src = f'''package com.starhaven.client.ship;

import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Exterior geometry of the spacecraft: {{@link #skylark()}} (lander shuttle), {{@link #kestrel()}} (exploration shuttle),
 * {{@link #wayfarer()}} (deep-space vessel) and {{@link #condor()}} (multiplayer dropship: a pilot and five passengers).
 *
 * <p><b>GENERATED by {{@code tools/art/generate_ship_textures.py}} — do not edit by hand.</b> The same script paints
 * the matching UV atlases and emissive layers ({{@code textures/entity/<ship>{{,_lights,_strobe,_thrust}}.png}}), so
 * change the geometry there and re-run it.
 *
 * <p>Every mesh has the same three top-level groups: {{@code hull}} (always drawn), {{@code gear}} (landing legs,
 * translated up by the spacecraft model to retract them in flight) and {{@code plume}} (engine exhaust, drawn only in
 * the additive thrust pass; each direct child is one jet whose y scale is the plume length, pivoted at its nozzle -
 * downward lift jets and, on the Kestrel and Wayfarer, main-engine jets rotated to point aft). Coordinates are model
 * space: x = port, -y = up (the contact plane is y = 0), -z = nose.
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


def preview(ship, tex, emiss, extra_rows=None):
    k = ship.preview_scale
    views = [
        ('front', (0, 0, 1), k),
        ('port side', (1, 0, 0), k),
        ('top', (0, 1, 0), k),
        ('three quarter', (1.0, 0.75, 1.2), k),
        ('aft three quarter', (-1.0, 0.55, -1.2), k),
    ]
    day = [label(render_view(ship, tex, emiss, t, s), n) for n, t, s in views]
    night = [
        label(render_view(ship, tex, emiss, (1.0, 0.75, 1.2), k, night=True), 'night', (150, 160, 170)),
        label(render_view(ship, tex, emiss, (1.0, -0.35, 1.2), k, night=True, show_plume=True), 'thrust',
              (150, 160, 170)),
    ]
    zoom = 3 if tex.width <= 256 else (2 if tex.width <= 512 else 1)
    atlas = tex.resize((tex.width * zoom, tex.height * zoom), Image.NEAREST)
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
    em_big = em_sum.resize((tex.width * zoom, tex.height * zoom), Image.NEAREST).convert('RGB')

    rows = [day[:3], day[3:] + night, [checker.convert('RGB'), em_big]]
    if extra_rows:
        rows[2:2] = extra_rows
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
    ('sill_rail', 'windshield'),    # cockpits: the check compares the sloped pane's bounding box; the pane is above
    ('sill_rail_2', 'windshield'),  # the rail where the rail runs
    ('chin', 'nose_1'),             # Skylark: aft faces at z=-16, inside the fuselage
    ('leg_mount', 'leg_strut'),     # Kestrel nose gear: top faces at y=17, sealed by the nose underside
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


# ============================================================================================ cockpit view check

def _opaque_boxes(ship):
    out = []
    for cube in ship.cubes():
        if cube.part.group() in ('plume', 'glass'):
            continue
        M = cube.part.world_matrix()
        lo = np.array(cube.origin, float)
        out.append((M[:3, :3], M[:3, 3], lo, lo + np.array(cube.size, float), cube.name))
    return out


def _ray_hit(boxes, o_ship, d_ship, max_t):
    """Nearest opaque box along a ship-space ray (texels), or None."""
    o_m, d_m = FLIP @ o_ship, FLIP @ d_ship
    best = None
    for R, t, lo, hi, name in boxes:
        o = R.T @ (o_m - t)
        d = R.T @ d_m
        t0, t1 = 0.0, max_t
        ok = True
        for k in range(3):
            if abs(d[k]) < 1e-9:
                if o[k] < lo[k] or o[k] > hi[k]:
                    ok = False
                    break
            else:
                a, b = (lo[k] - o[k]) / d[k], (hi[k] - o[k]) / d[k]
                t0, t1 = max(t0, min(a, b)), min(t1, max(a, b))
                if t0 > t1:
                    ok = False
                    break
        if ok and (best is None or t0 < best[0]):
            best = (t0, name)
    return best


def _distance_to_box(boxes, p_ship):
    p_m = FLIP @ np.array(p_ship, float)
    best = (1e9, None)
    for R, t, lo, hi, name in boxes:
        q = R.T @ (p_m - t)
        c = np.clip(q, lo, hi)
        dist = float(np.linalg.norm(q - c))
        if dist < best[0]:
            best = (dist, name)
    return best


def _dir(yaw, pitch):
    a, b = math.radians(yaw), math.radians(pitch)
    return np.array([math.sin(a) * math.cos(b), math.sin(b), -math.cos(a) * math.cos(b)])


# What every seated vehicle must give its driver (degrees; yaw 0 = straight ahead, pitch + = up).
VIEW_FORWARD = dict(yaw=(-24, 24), pitch=(-10, 20))
VIEW_SIDES = dict(yaw=(55, 100), pitch=(0, 15))
EYE_CLEARANCE = 2.5      # texels between the eye and the nearest opaque surface (near plane and head)


def check_cockpit(ship):
    """Fails generation if the seated driver's view is blocked. Returns a one-line summary."""
    cp = getattr(ship, 'cockpit', None)
    if cp is None:
        return None
    boxes = _opaque_boxes(ship)
    eye = np.array(cp['eye'], float)
    problems = []
    dist, near = _distance_to_box(boxes, eye)
    if dist < EYE_CLEARANCE:
        problems.append(f'eye {tuple(eye)} is {dist:.2f} texels from {near}')
    sx, sy, sz = cp['seat']
    head_lo = np.array([sx - HEAD[0] / 2, sy + 14.4, sz - HEAD[2] / 2])
    for dy in (0, HEAD[1]):
        for dx in (0, HEAD[0]):
            for dz in (0, HEAD[2]):
                d, n = _distance_to_box(boxes, head_lo + np.array([dx, dy, dz]))
                if d < 0.01 and not n.startswith(('seat', 'headrest')):
                    problems.append(f'head corner inside {n}')
    blocked = []
    for yaw in range(VIEW_FORWARD['yaw'][0], VIEW_FORWARD['yaw'][1] + 1, 4):
        for pitch in range(VIEW_FORWARD['pitch'][0], VIEW_FORWARD['pitch'][1] + 1, 5):
            hit = _ray_hit(boxes, eye, _dir(yaw, pitch), 400)
            if hit:
                blocked.append(f'forward {yaw}/{pitch} -> {hit[1]} at {hit[0]:.1f}')
    for sgn in (1, -1):
        for yaw in range(VIEW_SIDES['yaw'][0], VIEW_SIDES['yaw'][1] + 1, 9):
            for pitch in range(VIEW_SIDES['pitch'][0], VIEW_SIDES['pitch'][1] + 1, 5):
                hit = _ray_hit(boxes, eye, _dir(sgn * yaw, pitch), 400)
                if hit:
                    blocked.append(f'side {sgn * yaw}/{pitch} -> {hit[1]} at {hit[0]:.1f}')
    total = clear = 0
    for yaw in range(-180, 180, 10):
        for pitch in range(-30, 61, 10):
            total += 1
            clear += _ray_hit(boxes, eye, _dir(yaw, pitch), 400) is None
    problems += blocked
    if problems:
        raise SystemExit(f'{ship.key}: cockpit view check failed:\n  ' + '\n  '.join(problems[:20]))
    return f'cockpit OK: eye {tuple(round(v, 1) for v in eye)}, {dist:.1f} texels clearance, ' \
           f'{100 * clear // total}% of the upper sphere visible'


# ------------------------------------------------------------------------------------------ seated occupants

PLAYER_SCALE = 0.9375       # PlayerRenderer draws the player model at 15/16 size, scaled about the feet
FEET_BELOW_SEAT = 9.6       # Player.DEFAULT_VEHICLE_ATTACHMENT (0.6 blocks): the feet hang this far below the seat
# The seated player model (HumanoidModel riding pose: legs pitched 81 degrees forward and splayed 18 degrees, arms 36
# degrees forward with the idle sway), as boxes in model pixels above the feet: x across, y up, f forward of the hips.
# The head box is widened to 9 so it may turn freely about the neck.
OCCUPANT = (
    ('head', (-4.5, 4.5), (24.0, 32.0), (-4.5, 4.5)),
    ('torso', (-4.0, 4.0), (12.0, 24.0), (-2.0, 2.0)),
    ('right arm', (-8.8, -4.0), (12.7, 24.8), (-2.8, 7.5)),
    ('left arm', (4.0, 8.8), (12.7, 24.8), (-2.8, 7.5)),
) + tuple(
    # the legs splay outwards along their length (outer edge 3.8 + 0.31 per pixel forward): segments 1.5 pixels long
    (f'legs {f0:g}..{min(f0 + 1.5, 12.2):g}', (-(4.0 + 0.31 * min(f0 + 1.5, 12.2)), 4.0 + 0.31 * min(f0 + 1.5, 12.2)),
     (8.0, 14.0), (f0, min(f0 + 1.5, 12.2)))
    for f0 in np.arange(-2.5, 12.2, 1.5))
BODY_TOLERANCE = 0.25       # texels a body part may graze a surface (a hand resting on a console)


def occupant_volumes(seat):
    """Ship-space boxes (name, lo, hi) of a player seated on ``seat`` (seat surface centre), facing the nose (-z)."""
    sx, sy, sz = seat
    feet = sy - FEET_BELOW_SEAT
    k = PLAYER_SCALE
    out = []
    for name, (x0, x1), (y0, y1), (f0, f1) in OCCUPANT:
        out.append((name, np.array([sx + k * x0, feet + k * y0, sz - k * f1]),
                    np.array([sx + k * x1, feet + k * y1, sz - k * f0])))
    return out


def occupants(ship):
    """Every seat of a crewed vehicle: [(label, seat)], the pilot first, then the passengers in boarding order."""
    cp = getattr(ship, 'cockpit', None)
    if cp is None:
        return []
    return [('pilot', cp['seat'])] + [(f'passenger {k + 1}', seat)
                                      for k, seat in enumerate(getattr(ship, 'passengers', ()))]


def _solid_boxes(ship):
    """Every drawn box a body could poke through (opaque hull and glass; not the exhaust plumes)."""
    out = []
    for cube in ship.cubes():
        if cube.part.group() == 'plume':
            continue
        M = cube.part.world_matrix()
        lo = np.array(cube.origin, float)
        out.append((M[:3, :3], M[:3, 3], lo, lo + np.array(cube.size, float), cube.name, cube.tags.get('occ')))
    return out


def _grid(lo, hi, step=0.5):
    axes = [np.linspace(a, b, max(2, int(math.ceil((b - a) / step)) + 1)) for a, b in zip(lo, hi)]
    return np.stack(np.meshgrid(*axes, indexing='ij'), -1).reshape(-1, 3)


def check_occupants(ship, strict=True):
    """Fails generation if any seated player (pilot or passenger) would clip: the eye too close to a surface, or the
    head, torso, arms or legs inside any hull or glass box other than that occupant's own seat, or two occupants
    overlapping. Then every passenger must see out: through the side windows on at least one side, and through glass
    ahead where the ship asks for it (``pax_forward``). Returns a summary line."""
    seats = occupants(ship)
    if not seats:
        return None
    solid = _solid_boxes(ship)
    opaque = _opaque_boxes(ship)
    problems, lines = [], []
    vols = []
    for k, (who, seat) in enumerate(seats):
        eye = np.array([seat[0], seat[1] + EYE_ABOVE_SEAT, seat[2]])
        dist, near = _distance_to_box(opaque, eye)
        if dist < EYE_CLEARANCE:
            problems.append(f'{who}: eye {dist:.2f} texels from {near}')
        worst = None
        body = occupant_volumes(seat)
        vols.append((who, body))
        for part, lo, hi in body:
            pts = _grid(lo + BODY_TOLERANCE, hi - BODY_TOLERANCE)
            p_m = pts @ FLIP
            for R, t, blo, bhi, name, occ in solid:
                if occ == k:
                    continue            # the occupant's own seat
                q = (p_m - t) @ R
                inside = np.all((q > blo + 1e-6) & (q < bhi - 1e-6), axis=1)
                if inside.any():
                    depth = np.minimum(q[inside] - blo, bhi - q[inside]).min(axis=1).max() + BODY_TOLERANCE
                    problems.append(f'{who}: {part} inside {name} (by {depth:.2f} texels)')
        # the nearest surface to the body (texels), for the report
        for part, lo, hi in body:
            pts = _grid(lo, hi, 1.0)
            for R, t, blo, bhi, name, occ in solid:
                if occ == k:
                    continue
                q = (pts @ FLIP - t) @ R
                d = np.linalg.norm(q - np.clip(q, blo, bhi), axis=1).min()
                if worst is None or d < worst[0]:
                    worst = (d, part, name)
        head_top = seat[1] - FEET_BELOW_SEAT + PLAYER_SCALE * 32
        lines.append(f'{who} body clear (nearest: {worst[1]} {worst[0]:.1f} from {worst[2]}), eye {dist:.1f}, '
                     f'head top y {head_top:.1f}')
    for a in range(len(vols)):
        for b in range(a + 1, len(vols)):
            for pa, la, ha in vols[a][1]:
                for pb, lb, hb in vols[b][1]:
                    if np.all(np.minimum(ha, hb) - np.maximum(la, lb) > BODY_TOLERANCE):
                        problems.append(f'{vols[a][0]} {pa} overlaps {vols[b][0]} {pb}')
    for k, (who, seat) in enumerate(seats[1:], 1):
        eye = np.array([seat[0], seat[1] + EYE_ABOVE_SEAT, seat[2]])
        sides = []
        for sgn in (1, -1):
            total = clear = 0
            for yaw in range(60, 121, 6):
                for pitch in (0, 5, 10):
                    total += 1
                    clear += _ray_hit(opaque, eye, _dir(sgn * yaw, pitch), 400) is None
            sides.append(clear / total)
        if max(sides) == 0:
            problems.append(f'{who}: no view out of the side windows')
        msg = f'{who} side view {100 * sides[0]:.0f}% left / {100 * sides[1]:.0f}% right'
        fwd = getattr(ship, 'pax_forward', None)
        if fwd:
            total = clear = 0
            for sgn in (1, -1):
                for yaw in range(fwd[0], fwd[1] + 1, 5):
                    for pitch in (0, 5, 10):
                        total += 1
                        clear += _ray_hit(opaque, eye, _dir(sgn * yaw, pitch), 400) is None
            if clear < total:
                problems.append(f'{who}: forward view yaw {fwd[0]}..{fwd[1]} blocked in {total - clear} of {total} rays')
            msg += f', ahead past the pilot {100 * clear // total}%'
        lines.append(msg)
    if problems and strict:
        raise SystemExit(f'{ship.key}: seat check failed:\n  ' + '\n  '.join(problems[:30]))
    if problems:
        return 'seat check WARNINGS (not enforced for this model yet): ' + '; '.join(problems[:30])
    return 'seats OK: ' + '; '.join(lines)


SEATS_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/ship/CockpitSeats.java')


def write_seats(ships):
    lines = []
    for ship, _ in ships:
        cp = getattr(ship, 'cockpit', None)
        if cp is None:
            continue
        sx, sy, sz = cp['seat']
        k = ship.key.upper()
        lines.append(f'    /** {ship.title}: seat surface {sy / 16:.4f} blocks above the pad, {-sz / 16:.4f} forward of the centre. */')
        lines.append(f'    public static final double {k}_UP = {sy / 16!r};')
        lines.append(f'    public static final double {k}_FORWARD = {-sz / 16!r};')
        pax = getattr(ship, 'passengers', None)
        if pax:
            lines.append(f'    /** {ship.title}: passenger seats, each {{up, forward, side}} in blocks: seat surface above '
                         f'the pad,')
            lines.append('     *  forward of the centre, and to the side (+ = starboard, the pilot\'s right). */')
            lines.append(f'    public static final double[][] {k}_SEATS = {{')
            for px, py, pz in pax:
                lines.append(f'        {{{py / 16!r}, {-pz / 16!r}, {-px / 16!r}}},')
            lines.append('    };')
    src = """package com.starhaven.ship;

/**
 * Where the pilot sits in each crewed vehicle, in blocks relative to the entity position (forward = along its yaw).
 *
 * <p><b>GENERATED by {@code tools/art/generate_ship_textures.py} from the same geometry as the models.</b> The
 * script refuses to write a vehicle whose seated view is blocked (eye inside the hull, an opaque box in the forward
 * or side view cones) or where any seated player, pilot or passenger, would clip (head, torso, arms or legs inside
 * the hull or glass, or two occupants overlapping), so a seat and its cabin can never drift apart.
 */
public final class CockpitSeats {

    private CockpitSeats() {}

""" + '\n'.join(lines) + '\n}\n'
    with open(SEATS_OUT, 'w') as f:
        f.write(src)


def main():
    os.makedirs(TEX_DIR, exist_ok=True)
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    os.makedirs(DOC_DIR, exist_ok=True)
    built = [(build_skylark(), 'skylark'), (build_kestrel(), 'kestrel'), (build_wayfarer(), 'wayfarer'),
             (build_condor(), 'condor')]
    for ship, _ in built:
        tex, emiss = generate(ship)
        tex.save(os.path.join(TEX_DIR, f'{ship.key}.png'))
        for k, img in emiss.items():
            img.save(os.path.join(TEX_DIR, f'{ship.key}_{k}.png'))
        summary = check_cockpit(ship)
        seats = check_occupants(ship)
        out = preview(ship, tex, emiss, fp_rows(ship, tex, emiss) if getattr(ship, 'passengers', None) else None)
        warn = coplanar_warnings(ship)
        for line in [summary] + (seats.split('; ') if seats else []):
            if line:
                print(f'  {line}')
        print(f'{ship.key}: {len(ship.cubes())} boxes, atlas {ship.tex_w}x{ship.tex_h}, preview {os.path.relpath(out, ROOT)}')
        for w in warn:
            print(f'  z-fight: {w}')
    write_java(built)
    write_seats(built)
    # the Skylark must stay byte-for-byte what the client was built against
    print(f'wrote {os.path.relpath(JAVA_OUT, ROOT)}')


if __name__ == '__main__':
    main()
