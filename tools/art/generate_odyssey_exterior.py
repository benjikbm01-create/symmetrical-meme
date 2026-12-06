#!/usr/bin/env python3
"""The Odyssey's exterior model (Stage 6, workstream O-art): one box geometry, four outputs.

Run:  python3 tools/art/generate_odyssey_exterior.py

The flagship is about 120 blocks long, so it is modelled in quarter-block units (1 unit = 4 texels per block) and drawn
by its own renderer (client.odyssey.OdysseyRenderer) rather than a vanilla ModelPart (whose box UVs would not fit any
atlas at this size). From the box list below this script
  1. packs every visible box face into an atlas (faces hidden inside other boxes are skipped),
  2. paints each texel by rule from its position on the ship (panel seams, the navy-and-teal livery that also runs
     along the interior corridors, window rows, heat tiles, radiators, hazard frames, the ODYSSEY name), plus three
     emissive layers drawn additively: lights (windows, hangar field, navigation lights), strobe, thrust,
  3. writes src/main/java/com/starhaven/client/odyssey/OdysseyGeometry.java (the faces as compact data), and
  4. renders docs/art/odyssey_exterior_preview.png (three-quarter, side, top, rear; day and night).

Model space: x across (+x = starboard, -x = port: OdysseyRenderer does not mirror x), y up from the keel, z along
(-z = bow), in units of a quarter block. The renderer
turns -z to the entity's yaw. Proportions follow the interior: a stepped bow with the bridge's forward windows, the
observation dome amidships, the hangar opening behind it with its blue field, crew-gallery sponsons along both sides,
the engineering section and three drive nacelles at the stern. An original design.
"""
import math
import os

import numpy as np
from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
import sys  # noqa: E402
sys.path.insert(0, HERE)
from pixelkit import hexc  # noqa: E402

ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
TEX_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/entity')
JAVA_OUT = os.path.join(ROOT, 'src/main/java/com/starhaven/client/odyssey/OdysseyGeometry.java')
DOC = os.path.join(ROOT, 'docs/art')

U = 4   # units per block

# ---------------------------------------------------------------- palette (ramps: outline, dark, mid, light, highlight)
HULL = [hexc('3c454e'), hexc('a3aeb7'), hexc('c9d1d7'), hexc('e1e6ea'), hexc('f6f9fa')]
GRAPH = [hexc('0e1014'), hexc('1d2127'), hexc('2d3239'), hexc('434a53'), hexc('67717c')]
TILE = [hexc('0d0f12'), hexc('1a1d22'), hexc('252a30'), hexc('323840'), hexc('454d57')]
NAVY = [hexc('0b1220'), hexc('172238'), hexc('243656'), hexc('37507a'), hexc('6380a8')]
TEAL = [hexc('0b3532'), hexc('16766e'), hexc('2bb3a8'), hexc('68d5ca'), hexc('baf2ea')]
ORANGE = [hexc('4a2005'), hexc('a24e0e'), hexc('f08a24'), hexc('f9b35f'), hexc('ffdcab')]
GLASS = [hexc('06202a'), hexc('0f4152'), hexc('1d6e85'), hexc('4fb6cf'), hexc('bdf3ff')]
SAFETY = hexc('f2c53d')
BLACK = (0, 0, 0, 255)

FONT = {
    'A': '010101111101101', 'C': '011100100100011', 'D': '110101101101110', 'E': '111100110100111',
    'L': '100100100100111', 'O': '010101101101010', 'S': '011100010001110', 'Y': '101101010010010', ' ': '000000000000000',
}


def text_on(text, col, row):
    if row < 0 or row > 4 or col < 0:
        return False
    ci, cx = divmod(col, 4)
    if ci >= len(text) or cx == 3:
        return False
    return FONT.get(text[ci], FONT[' '])[row * 3 + cx] == '1'


# ============================================================================================ geometry

class Box:
    def __init__(self, lo, hi, mat, **tags):
        self.lo = tuple(int(round(v * U)) for v in lo)
        self.hi = tuple(int(round(v * U)) for v in hi)
        assert all(a < b for a, b in zip(self.lo, self.hi)), (lo, hi)
        self.mat = mat
        self.tags = tags

    def contains(self, p, eps=0.01):
        return all(self.lo[i] - eps < p[i] < self.hi[i] + eps for i in range(3))


BOXES = []


def box(lo, hi, mat, **tags):
    BOXES.append(Box(lo, hi, mat, **tags))


def mirror(lo, hi, mat, **tags):
    """A box and its mirror image across the centreline (x -> -x)."""
    box(lo, hi, mat, **tags)
    box((-hi[0], lo[1], lo[2]), (-lo[0], hi[1], hi[2]), mat, **tags)


def cylinder_z(cx, cy, r, z0, z1, mat, step=1.0, **tags):
    """A round section along z approximated by stacked slabs (blocky, like the rest of the ship)."""
    n = int(r / step)
    for i in range(-n, n):
        y0, y1 = cy + i * step, cy + (i + 1) * step
        ym = (y0 + y1) / 2 - cy
        hw = math.sqrt(max(0.0, r * r - ym * ym))
        hw = round(hw * 2) / 2
        if hw > 0:
            box((cx - hw, y0, z0), (cx + hw, y1, z1), mat, **tags)


def design():
    # ---- main hull: stepped bow terraces (as the interior), a chamfered midship body, the engineering section
    box((-10, 7, -60), (10, 18, -54), 'hull', bow=True)              # bridge nose (forward windows)
    box((-15, 6, -54), (15, 19, -48), 'hull', bow=True)
    box((-21, 5, -48), (21, 19, -42), 'hull', bow=True)
    box((-27, 5, -42), (27, 19, -36), 'hull', bow=True)
    box((-31, 6, -36), (31, 16, 52), 'hull', livery=True)            # the long main body...
    box((-29, 16, -36), (29, 18, 1), 'hull')                         # ...chamfered above, open over the hangar
    box((-29, 16, 31), (29, 18, 52), 'hull')
    box((-29, 16, 1), (-17, 18, 31), 'hull')
    box((17, 16, 1), (29, 18, 31), 'hull')
    box((-29, 4, -36), (29, 6, 52), 'hull')                          # ...and below
    box((-27, 6, 52), (27, 16, 60), 'hull', livery=True)             # engineering section
    box((-25, 16, 52), (25, 18, 60), 'hull')
    box((-12, 18, -60), (12, 21, -40), 'hull')                       # bridge roof with skylights
    box((-8, 21, -56), (8, 22, -44), 'glass')
    # keel, belly tiles and a ventral sensor module
    box((-20, 2, -40), (20, 4, 50), 'tile')
    box((-12, 0, -30), (12, 2, 40), 'tile')
    box((-4, -2, -24), (4, 0, 8), 'dark')
    box((-3, -3, -20), (3, -2, 4), 'glass', dome=True)
    # dorsal spine forward of the dome (the forward hall and the comms tower)
    box((-12, 18, -40), (12, 21, -16), 'hull')
    box((-8, 21, -38), (8, 23, -26), 'hull')
    # the observation dome amidships: a ring base and stepped glass tiers
    box((-21, 18, -15), (21, 20, 0), 'hull')
    box((-18, 20, -14), (18, 21, -1), 'glass', dome=True)
    box((-14, 21, -13), (14, 22, -2), 'glass', dome=True)
    box((-10, 22, -12), (10, 23, -3), 'glass', dome=True)
    box((-5, 23, -11), (5, 24, -4), 'glass', dome=True)
    for zr in (-12, -7.5, -3):
        box((-19, 20, zr), (19, 22, zr + 0.5), 'dark')
        box((-11, 22, zr), (11, 23.5, zr + 0.5), 'dark')
    # hangar opening behind the dome: a recessed well with its field glowing blue, framed by hazard coamings
    box((-17, 16, 1), (17, 16.25, 31), 'field')
    box((-19, 18, 0), (19, 19, 1), 'hazard')
    box((-19, 18, 31), (19, 19, 32), 'hazard')
    box((-19, 18, 1), (-17, 19, 31), 'hazard')
    box((17, 18, 1), (19, 19, 31), 'hazard')
    # aft superstructure: engineering's upper level, stepped, with the engineering housing and a mast
    box((-18, 18, 33), (18, 21, 52), 'hull')
    box((-12, 21, 36), (12, 23, 50), 'hull')
    box((-3, 23, 40), (3, 25, 46), 'dark')
    # crew-gallery sponsons along both sides (lit window rows), docking ports with airlock frames
    mirror((31, 7, -26), (35, 15, 34), 'hull', sponson=True)
    mirror((35, 8, -22), (36, 14, 30), 'hull', sponson=True)
    mirror((31, 15, -24), (34, 16, 32), 'dark')
    mirror((35, 9.5, -31), (36, 13.5, -25), 'hazard')
    mirror((36, 10, -30), (37, 13, -26), 'port')
    mirror((35, 9.5, 30), (36, 13.5, 35), 'hazard')
    mirror((36, 10, 31), (37, 13, 34), 'port')
    # radiators: long wings off the sponsons with fins and heat lines
    mirror((36, 11.5, 0), (52, 12.25, 24), 'radiator')
    for zf in range(2, 24, 4):
        mirror((38, 11, zf), (52, 13, zf + 0.5), 'dark')
    mirror((36, 11, 1), (38, 13, 23), 'dark')
    # structural frame rings round the hull every twelve blocks
    for z in (-30, -18, 6, 18, 42):
        box((-31.5, 3.5, z), (31.5, 18.5, z + 1), 'frame')
    # engineering: three drive nacelles at the stern
    cylinder_z(0, 11, 8, 50, 70, 'hull', nacelle=True)
    cylinder_z(0, 11, 9, 66, 69, 'dark')
    cylinder_z(0, 11, 6.5, 70, 74, 'bell')
    cylinder_z(0, 11, 5, 74, 74.5, 'thrust')
    for sx in (-22, 22):
        cylinder_z(sx, 9, 5, 46, 66, 'hull', nacelle=True)
        cylinder_z(sx, 9, 6, 62, 64, 'dark')
        cylinder_z(sx, 9, 4, 66, 70, 'bell')
        cylinder_z(sx, 9, 3, 70, 70.5, 'thrust')
        box((sx - 1, 13, 40), (sx + 1, 15, 56), 'dark')              # pylons
    # comms: a dish on a mast on the spine, antennas, sensor masts
    box((-1, 23, -34), (1, 27, -32), 'dark')
    box((-4, 27, -36), (4, 27.5, -30), 'hull', dish=True)
    box((-3, 27.5, -35), (3, 28, -31), 'hull')
    box((-0.5, 28, -33.5), (0.5, 30, -32.5), 'dark')
    for x in (-14, 14):
        box((x - 0.25, 18, -30), (x + 0.25, 25, -29.5), 'dark')
        box((x - 0.5, 25, -30.25), (x + 0.5, 25.5, -29.25), 'navlight', colour='white')
    box((-0.25, 25, 42.75), (0.25, 31, 43.25), 'dark')
    # navigation lights: port (-x) red, starboard (+x) green (on the sponsons and radiator tips), white strobes fore and aft.
    # Stage 7J: they were the other way round (the model was believed to have +x = port, as the Stage 2 ship models do, whose
    # renderer mirrors x; OdysseyRenderer does not, so +x is the ship's right: SPACECRAFT_SPECIFICATIONS.md, "port -X")
    box((36, 11.5, -22), (37, 12.5, -21), 'navlight', colour='green')
    box((-37, 11.5, -22), (-36, 12.5, -21), 'navlight', colour='red')
    box((52, 11.5, 23), (53, 12.5, 24), 'navlight', colour='green')
    box((-53, 11.5, 23), (-52, 12.5, 24), 'navlight', colour='red')
    box((-0.5, 31, 42.5), (0.5, 32, 43.5), 'navlight', colour='white', strobe=True)
    box((-0.5, 21, -59.5), (0.5, 22, -58.5), 'navlight', colour='white', strobe=True)


# ============================================================================================ faces

# face: (name, axis, sign, origin fn, U vector, V vector, (width axis, height axis))
FACES = {
    'up':    ((0, 1, 0), lambda lo, hi: (lo[0], hi[1], hi[2]), (1, 0, 0), (0, 0, -1), (0, 2)),
    'down':  ((0, -1, 0), lambda lo, hi: (lo[0], lo[1], lo[2]), (1, 0, 0), (0, 0, 1), (0, 2)),
    'east':  ((1, 0, 0), lambda lo, hi: (hi[0], hi[1], lo[2]), (0, 0, 1), (0, -1, 0), (2, 1)),
    'west':  ((-1, 0, 0), lambda lo, hi: (lo[0], hi[1], hi[2]), (0, 0, -1), (0, -1, 0), (2, 1)),
    'south': ((0, 0, 1), lambda lo, hi: (hi[0], hi[1], hi[2]), (-1, 0, 0), (0, -1, 0), (0, 1)),
    'north': ((0, 0, -1), lambda lo, hi: (lo[0], hi[1], lo[2]), (1, 0, 0), (0, -1, 0), (0, 1)),
}
FACE_IDS = {k: i for i, k in enumerate(FACES)}


class Face:
    def __init__(self, b, name):
        self.box, self.name = b, name
        n, ofn, uu, vv, (wa, ha) = FACES[name]
        self.n = np.array(n, float)
        self.origin = np.array(ofn(b.lo, b.hi), float)
        self.U, self.V = np.array(uu, float), np.array(vv, float)
        self.w, self.h = b.hi[wa] - b.lo[wa], b.hi[ha] - b.lo[ha]
        self.uv = None

    def points(self):
        """World position (units) of every texel centre, shape (h, w, 3)."""
        i, j = np.meshgrid(np.arange(self.w) + 0.5, np.arange(self.h) + 0.5)
        return self.origin + i[..., None] * self.U + j[..., None] * self.V


def visible_faces():
    out = []
    for b in BOXES:
        for name in FACES:
            f = Face(b, name)
            # hidden if a grid of points just outside the face lies inside other boxes
            pts = f.points()[::max(1, f.h // 4), ::max(1, f.w // 4)].reshape(-1, 3) + f.n * 0.5
            others = [o for o in BOXES if o is not b]
            if all(any(o.contains(p) for o in others) for p in pts):
                continue
            out.append(f)
    return out


def pack(faces, width=2048):
    faces.sort(key=lambda f: (-f.h, -f.w))
    x = y = shelf = 0
    for f in faces:
        if x + f.w > width:
            x, y, shelf = 0, y + shelf, 0
        f.uv = (x, y)
        x += f.w
        shelf = max(shelf, f.h)
    height = y + shelf
    return width, 1 << (height - 1).bit_length()


# ============================================================================================ painting

def h2(a, b):
    """Deterministic per-panel index hash (no random noise: same panel, same tone)."""
    return ((a * 73856093) ^ (b * 19349663)) & 0xFFFF


def blend_mid(a, b):
    return tuple((a[i] + b[i]) // 2 for i in range(3)) + (255,)


def paint(face, p):
    """Albedo + (lights, strobe, thrust) for texel world point p (units) on a face."""
    b, mat, t = face.box, face.box.mat, face.box.tags
    x, y, z = p
    bx, by, bz = x / U, y / U, z / U          # block coordinates
    n = face.n
    side = abs(n[0]) > 0.5
    top, bottom = n[1] > 0.5, n[1] < -0.5
    none = (0, 0, 0, 255)
    light, strobe, thrust = none, none, none

    def ramp(r, lvl):
        if top:
            lvl = min(4, lvl + 1)
        elif bottom:
            lvl = max(0, lvl - 1)
        return r[lvl]

    if mat == 'hull':
        # white enamel panels, seams every 4 blocks along and 3 blocks up, a subtle per-panel tone
        pz, py, px_ = math.floor(bz / 4), math.floor(by / 3), math.floor(bx / 4)
        k = h2(pz, py if side else px_) % 9
        col = ramp(HULL, 3) if k else blend_mid(ramp(HULL, 3), ramp(HULL, 2))
        seam_z = (z % (4 * U)) == 0
        seam_y = side and (y % (3 * U)) == 0
        seam_x = (top or bottom) and (x % (4 * U)) == 0
        if seam_z or seam_y or seam_x:
            col = HULL[1]
        if t.get('livery') and side:
            if 9.0 <= by < 10.5:
                col = NAVY[2] if by >= 9.25 else NAVY[1]
            if 10.5 <= by < 10.75:
                col = TEAL[3]
            # the name, forward on both sides: ODYSSEY in 5-row letters, two blocks tall
            u = (bz + 30) * 4 if n[0] < 0 else (-bz - 18) * 4
            row = int((13.5 - by) * 2.5)
            if 0 <= row < 5 and text_on('ODYSSEY', int(u), row):
                col = NAVY[1]
        if t.get('livery') and side:
            # window rows: upper deck (y 12.5-14) all along, lower deck ports (y 6.5-7.5) every 3 blocks
            if 12.5 <= by < 14 and int(bz) % 6 != 0 and -32 < bz < 50:
                col = GLASS[1] if int(bz * 4) % 4 else GLASS[0]
                light = (90, 140, 120, 255) if (int(bz) // 2) % 3 else (50, 120, 140, 255)
            if 6.5 <= by < 7.5 and int(bz) % 3 == 1 and -32 < bz < 50:
                col = GLASS[1]
                light = (70, 110, 100, 255)
        if t.get('sponson') and side and n[0] * (1 if x > 0 else -1) > 0:
            if 10.5 <= by < 12.5 and int(bz) % 5 != 0:
                col = GLASS[1] if int(bz * 4) % 4 else GLASS[0]
                light = (110, 130, 90, 255)
        if t.get('bow'):
            front = n[2] < -0.5
            if front and 9 <= by < 18:
                col = GLASS[2] if int(by) % 3 else GLASS[1]
                light = (40, 110, 130, 255)
            if side and 13 <= by < 17 and int(bz) % 6 != 0:
                col = GLASS[2]
                light = (40, 110, 130, 255)
        if t.get('nacelle'):
            if (z % (3 * U)) < 2:
                col = GRAPH[2]
            if side and 10 <= by < 12 and abs(bx) < 40:
                col = TEAL[2]
        if t.get('dish') and top:
            r = math.hypot(bx, bz + 35)
            col = HULL[4] if r < 1 else (HULL[2] if int(r * 2) % 2 else HULL[3])
    elif mat == 'tile':
        k = (int(bx) + int(bz)) % 2
        col = TILE[2 + k] if (x % U and z % U) else TILE[1]
    elif mat == 'dark':
        col = ramp(GRAPH, 2)
        if (z % (2 * U)) == 0 or (y % (2 * U)) == 0:
            col = GRAPH[1]
    elif mat == 'frame':
        col = ramp(GRAPH, 3)
        if side and 9.0 <= by < 10.75:
            col = NAVY[2]
    elif mat == 'glass':
        col = GLASS[2] if (x % (2 * U)) and (z % (2 * U)) else GLASS[0]
        light = (40, 120, 150, 255) if t.get('dome') else (30, 90, 110, 255)
    elif mat == 'field':
        col = (60, 140, 220, 255)
        hexp = (int(bx * 2) + int(bz * 2)) % 4 == 0
        light = (80, 170, 255, 255) if hexp else (30, 90, 170, 255)
    elif mat == 'hazard':
        col = SAFETY if (int(bx * 2 + bz * 2 + by * 2) // 2) % 2 == 0 else GRAPH[1]
    elif mat == 'port':
        col = HULL[3]
        if not side:
            col = HULL[2]
        else:
            r = math.hypot(by - 11.5, (bz - (-27 if bz < 0 else 30)))
            col = GRAPH[1] if r < 1.0 else (TEAL[2] if r < 1.4 else HULL[3])
            if 1.0 <= r < 1.4:
                light = (40, 160, 140, 255)
    elif mat == 'radiator':
        col = ramp(GRAPH, 2)
        if top or bottom:
            stripe = (z % (2 * U))
            col = GRAPH[3] if stripe == 0 else (ORANGE[1] if stripe == 4 else GRAPH[2])
            if stripe == 4:
                light = (120, 50, 15, 255)
    elif mat == 'bell':
        col = GRAPH[1] if side or top or bottom else GRAPH[2]
        if (z % (2 * U)) == 0:
            col = (122, 74, 50, 255)
        thrust = (60, 30, 10, 255) if (side or top or bottom) else none
    elif mat == 'thrust':
        col = (200, 230, 255, 255)
        thrust = (180, 230, 255, 255)
        light = (40, 80, 110, 255)
    elif mat == 'navlight':
        c = t.get('colour')
        col = {'red': (255, 74, 61, 255), 'green': (107, 214, 107, 255), 'white': (240, 244, 247, 255)}[c]
        if t.get('strobe'):
            strobe = col
        else:
            light = col
    else:
        col = (255, 0, 255, 255)
    return col, light, strobe, thrust


def paint_all(faces, tw, th):
    layers = [np.zeros((th, tw, 4), np.uint8) for _ in range(4)]
    layers[0][..., 3] = 255
    for l in layers[1:]:
        l[..., 3] = 255
    flags = {}
    for f in faces:
        pts = f.points()
        u0, v0 = f.uv
        fl = 0
        for j in range(f.h):
            for i in range(f.w):
                col, light, strobe, thrust = paint(f, pts[j, i])
                layers[0][v0 + j, u0 + i] = col
                for k, c in ((1, light), (2, strobe), (3, thrust)):
                    if c[:3] != (0, 0, 0):
                        layers[k][v0 + j, u0 + i] = c
                        fl |= 1 << (k - 1)
        flags[id(f)] = fl
    return layers, flags


# ============================================================================================ Java

def write_java(faces, flags, tw, th):
    ints = []
    for f in faces:
        b = f.box
        ints += [b.lo[0], b.lo[1], b.lo[2], b.hi[0], b.hi[1], b.hi[2], FACE_IDS[f.name], f.uv[0], f.uv[1], flags[id(f)]]
    text = ','.join(str(v) for v in ints)
    chunks = [text[i:i + 60000] for i in range(0, len(text), 60000)]
    body = ',\n        '.join('"' + c + '"' for c in chunks)
    src = f'''package com.starhaven.client.odyssey;

/**
 * GENERATED by tools/art/generate_odyssey_exterior.py: the Odyssey's exterior as box faces. Do not edit; change the
 * design and rerun the script (it also writes the matching textures/entity/odyssey*.png atlas).
 *
 * <p>Each face is ten ints: box min x, y, z, box max x, y, z (model units, {U} per block), face
 * (0 up, 1 down, 2 east, 3 west, 4 south, 5 north), atlas u and v of the face's top-left texel, and layer flags
 * (1 = lights, 2 = strobe, 4 = thrust). One texel per unit.
 */
public final class OdysseyGeometry {{

    /** Model units per block (a quarter block per unit, four texels per block). */
    public static final float UNITS_PER_BLOCK = {U}f;
    public static final int TEX_W = {tw}, TEX_H = {th};
    public static final int FACES = {len(faces)};

    private static final String[] DATA = {{
        {body}}};

    private OdysseyGeometry() {{}}

    /** The face table ({{@link #FACES}} x 10 ints). */
    public static int[] faces() {{
        StringBuilder all = new StringBuilder();
        for (String s : DATA) all.append(s);
        String[] parts = all.toString().split(",");
        int[] out = new int[parts.length];
        for (int i = 0; i < parts.length; i++) out[i] = Integer.parseInt(parts[i]);
        return out;
    }}
}}
'''
    os.makedirs(os.path.dirname(JAVA_OUT), exist_ok=True)
    with open(JAVA_OUT, 'w') as fh:
        fh.write(src)
    print('wrote', JAVA_OUT, f'({len(faces)} faces, {len(text)} chars)')


# ============================================================================================ preview

def render(faces, layers, view, night=False, size=(900, 560)):
    """Orthographic software render (per-texel splats, z-buffered) for review."""
    yaw, pitch = view
    a, e = math.radians(yaw), math.radians(pitch)
    d = np.array([math.sin(a) * math.cos(e), math.sin(e), -math.cos(a) * math.cos(e)])   # from model toward eye
    right = np.cross([0, 1, 0], d)
    right /= np.linalg.norm(right)
    up = np.cross(d, right)
    allp = np.array([b.lo for b in BOXES] + [b.hi for b in BOXES], float)
    proj_x, proj_y = allp @ right, allp @ up
    scale = min((size[0] - 40) / (proj_x.max() - proj_x.min()), (size[1] - 40) / (proj_y.max() - proj_y.min()))
    cx, cy = (proj_x.max() + proj_x.min()) / 2, (proj_y.max() + proj_y.min()) / 2
    img = np.zeros((size[1], size[0], 3), np.float32)
    img[:] = (8, 10, 16) if night else (196, 204, 212)
    zb = np.full((size[1], size[0]), -1e9)
    sun = np.array([0.4, 0.8, -0.45])
    sun /= np.linalg.norm(sun)
    for f in faces:
        if f.n @ d <= 0:
            continue
        pts = f.points()
        u0, v0 = f.uv
        alb = layers[0][v0:v0 + f.h, u0:u0 + f.w, :3].astype(np.float32)
        glow = sum(layers[k][v0:v0 + f.h, u0:u0 + f.w, :3].astype(np.float32) for k in (1, 3))
        shade = 0.55 + 0.45 * max(0.0, float(f.n @ sun))
        col = alb * (0.18 if night else shade) + glow * (1.0 if night else 0.25)
        sx = ((pts @ right - cx) * scale + size[0] / 2).astype(int)
        sy = (-(pts @ up - cy) * scale + size[1] / 2).astype(int)
        dep = pts @ d
        r = max(1, int(math.ceil(scale)))
        for oy in range(r):
            for ox in range(r):
                X, Y = (sx + ox).ravel(), (sy + oy).ravel()
                D, C = dep.ravel(), col.reshape(-1, 3)
                ok = (X >= 0) & (X < size[0]) & (Y >= 0) & (Y < size[1])
                X, Y, D, C = X[ok], Y[ok], D[ok], C[ok]
                order = np.argsort(D)
                X, Y, D, C = X[order], Y[order], D[order], C[order]
                better = D > zb[Y, X]
                zb[Y[better], X[better]] = D[better]
                img[Y[better], X[better]] = C[better]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8))


def preview(faces, layers):
    views = [('three-quarter (day)', (35, 25), False), ('three-quarter (night)', (35, 25), True),
             ('starboard side', (90, 0), False), ('top', (0, 89), False), ('rear (night, drives lit)', (160, 15), True),
             ('bow', (-20, 12), False)]
    tiles = []
    for name, v, night in views:
        tiles.append((name, render(faces, layers, v, night)))
    w, h = tiles[0][1].size
    sheet = Image.new('RGB', (w * 2 + 30, (h + 24) * 3 + 40), (226, 230, 234))
    dr = ImageDraw.Draw(sheet)
    dr.text((10, 8), 'Odyssey exterior - generated by tools/art/generate_odyssey_exterior.py (orthographic previews)', fill=(20, 24, 30))
    for i, (name, im) in enumerate(tiles):
        x, y = 10 + (i % 2) * (w + 10), 30 + (i // 2) * (h + 24)
        sheet.paste(im, (x, y + 16))
        dr.text((x, y), name, fill=(20, 24, 30))
    path = os.path.join(DOC, 'odyssey_exterior_preview.png')
    sheet.save(path)
    print('wrote', path)


def main():
    design()
    faces = visible_faces()
    tw, th = pack(faces)
    print(f'{len(BOXES)} boxes, {len(faces)} visible faces, atlas {tw}x{th}')
    layers, flags = paint_all(faces, tw, th)
    os.makedirs(TEX_DIR, exist_ok=True)
    names = ('odyssey', 'odyssey_lights', 'odyssey_strobe', 'odyssey_thrust')
    for name, layer in zip(names, layers):
        Image.fromarray(layer, 'RGBA').save(os.path.join(TEX_DIR, name + '.png'), optimize=True)
    write_java(faces, flags, tw, th)
    preview(faces, layers)


if __name__ == '__main__':
    main()
