"""Machine-model toolkit (Stage 7, workstream 7B): shaped block models built from boxes, painted face by face.

A machine is a list of ``Box`` elements in model pixels (1 block = 16 px, y up, the front faces north = z 0). Each box
has a material per face. Every face is painted into its own small UV island by a rule of its material (bevelled
panel, cylinder-shaded pipe, glass, rubber, lit display, lamp ...) plus optional hand-placed decals, so the same
16 px/block texel density holds everywhere and every part reads as its own piece (lit top/left edge, shaded
bottom/right edge). Islands are de-duplicated and packed with a 1 px extruded gutter into 64x64 pages
(``textures/block/machine/<machine>_<n>.png``); UVs address them in 1/4 units, so the density stays 16 px/block.

Multi-block machines are modelled whole (up to 2x3x2 blocks) and sliced into one model per block cell: boxes are
cut at the cell borders and each piece keeps the matching part of the face painting. Boxes that change with the
machine's state (lamps, displays, water level) are kept whole and owned by one cell (they may overhang its cube,
which vanilla allows between -16 and 32).

Render hints for the client (see client/machine/MachineModelsClient): a face with ``tintindex`` 9 is emissive (full
light, no shading), 8 is translucent (glass, water), 10 is both (plasma seen through glass).

Docs: docs/STAGE7_ART_DIRECTION.md (the rules this toolkit encodes).
"""
import hashlib
import json
import math
import os

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from pixelkit import hexc

FACES = ('down', 'up', 'north', 'south', 'west', 'east')
SIDES = ('north', 'south', 'west', 'east')
PAGE = 64                       # page size in texels
UVK = 16.0 / PAGE               # model UV units per texel
TINT_EMISSIVE, TINT_TRANSLUCENT, TINT_GLOW_GLASS = 9, 8, 10


# ============================================================================================ materials

class Mat:
    """A material: colours (base, hi = lit edge, lo = shaded edge, line = seams/dark detail, spec = glint) and how
    its faces are painted (kind). Emissive / translucent materials set the face's tint index."""

    def __init__(self, name, base, hi, lo, line=None, spec=None, kind='panel', emissive=False, translucent=False,
                 texture=None):
        self.name, self.kind = name, kind
        self.texture = texture          # an own 16 x 16 (animated) texture instead of painted islands
        self.base, self.hi, self.lo = hexc(base) if isinstance(base, str) else base, \
            hexc(hi) if isinstance(hi, str) else hi, hexc(lo) if isinstance(lo, str) else lo
        self.line = (hexc(line) if isinstance(line, str) else line) if line else self.lo
        self.spec = (hexc(spec) if isinstance(spec, str) else spec) if spec else self.hi
        self.emissive, self.translucent = emissive, translucent

    def tint(self):
        if self.emissive and self.translucent:
            return TINT_GLOW_GLASS
        if self.emissive:
            return TINT_EMISSIVE
        if self.translucent:
            return TINT_TRANSLUCENT
        return None


def rgba(h, a=255):
    return hexc(h, a)


# The shared library. Every machine uses these; a new machine adds a material only for a new job.
M = {}


def mat(*a, **k):
    m = Mat(*a, **k)
    M[m.name] = m
    return m


# structure
mat('enamel', 'e3e8eb', 'f8fafb', 'b4bec6', line='9ba6af', spec='ffffff')          # white habitat enamel (casings)
mat('enamel_shade', 'c8d0d6', 'e3e8eb', '9ba6af', line='7d8891')                     # recessed / underside enamel
mat('graphite', '2d3239', '434a53', '1d2127', line='0e1014', spec='67717c')          # dark mechanics, frames, bases
mat('graphite_dark', '1d2127', '2d3239', '121418', line='0a0b0e')                    # deepest recesses, slots
mat('steel', '8d969e', 'b9c2ca', '5b646d', line='444c54', spec='e6eef6', kind='metal')  # bare machined metal
mat('steel_pipe', '8d969e', 'c9d2da', '4c555e', line='3b4650', spec='eef4f8', kind='pipe')
mat('rubber', '2a2d32', '383c42', '1c1e22', line='141518', kind='rubber')           # hoses, cable sheaths, feet, grips
mat('rubber_pipe', '2a2d32', '41464e', '17191c', line='111214', kind='pipe')
mat('copper', 'b86a34', 'e6a066', '7a3f1c', line='5a2c12', spec='ffd2a0', kind='metal')  # terminals, coils, bus bars
mat('copper_coil', 'b86a34', 'eba873', '6e3818', line='4d240e', kind='coil')         # wound coil (ridged)
mat('brass', 'c9a02a', 'ecd05a', '8a6512', line='5a420c', kind='metal')
# coloured plastic and paint (one job each)
mat('teal', '2bb3a8', '68d5ca', '16766e', line='0b3532')                             # life-support / habitat accent
mat('orange', 'f08a24', 'f9b35f', 'a24e0e', line='4a2005')                           # power / hazard / handles
mat('o2', '3384da', '74b8f4', '1d5294', line='0c274a')                               # oxygen colour code
mat('water_paint', '2a76ad', '4fa3d6', '184d78', line='0a2236')                      # water colour code (pipes)
mat('hazard', 'f2c53d', 'ffe9a0', 'c99a22', line='1a1a1a', kind='hazard')           # yellow/black stripes
mat('red', 'd8392f', 'ff7867', '8a1b1b', line='3a0a0a')
mat('navy', '243656', '37507a', '172238', line='0b1220')
# glass and fluids (translucent)
mat('glass', rgba('b8e4f2', 70), rgba('e8faff', 150), rgba('7fb8cc', 110), line=rgba('d8f4ff', 190),
    kind='glass', translucent=True)
mat('glass_dark', rgba('5a7f8c', 120), rgba('9cc8d6', 170), rgba('34505a', 150), kind='glass', translucent=True)
mat('water', rgba('3a8fd0', 150), rgba('8fd0f4', 190), rgba('22609a', 170), kind='fluid', translucent=True)
# displays and lamps (emissive when on)
mat('screen_off', '0a141b', '1b2a33', '05090c', line='122029', kind='screen')
mat('screen_on', '071820', '5fdff4', '0b2a35', line='25a6c4', spec='cafcff', kind='screen', emissive=True)
mat('lamp_green_on', '6be07a', 'd0f8d2', '3bb551', kind='lamp', emissive=True)
mat('lamp_green_off', '1d3a22', '2f5a36', '112417', kind='lamp')
mat('lamp_amber_on', 'ffb347', 'ffe08a', 'e8682c', kind='lamp', emissive=True)
mat('lamp_amber_off', '4a3214', '6a4a20', '2e1e0b', kind='lamp')
mat('lamp_red_on', 'ff4a3d', 'ffb3a8', 'c02a20', kind='lamp', emissive=True)
mat('lamp_red_off', '4a1512', '6a2420', '2e0c0a', kind='lamp')
mat('lamp_cyan_on', '5fdff4', 'cafcff', '25a6c4', kind='lamp', emissive=True)
mat('lamp_cyan_off', '123a45', '1f5563', '0a2229', kind='lamp')
mat('lamp_blue_on', '74b8f4', 'cde8ff', '3384da', kind='lamp', emissive=True)
mat('lamp_blue_off', '15304f', '22466e', '0c1d31', kind='lamp')
mat('gauge_on', '6be07a', 'd0f8d2', '3bb551', kind='lamp', emissive=True)          # charge bars
mat('gauge_off', '0f1a14', '1a2a20', '090f0b', kind='lamp')
mat('plasma', 'f0d8ff', 'ffffff', 'b070ff', line='8a3cff', kind='plasma', emissive=True)
mat('plasma_glass', rgba('c890ff', 150), rgba('f4e4ff', 200), rgba('8a4ae0', 170), kind='glass',
    emissive=True, translucent=True)
mat('heat_on', 'ffb347', 'ffe08a', 'e8682c', kind='lamp', emissive=True)
# animated (own 16 x 16 strip textures, drawn by the generator): gas bubbles rising through electrolysis water while
# a generator runs; the fusion plasma's slow swirl
mat('water_bubbles', rgba('3a8fd0', 150), rgba('8fd0f4', 190), rgba('22609a', 170), kind='fluid', translucent=True,
    texture='starhaven:block/machine/electrolysis_bubbles')
mat('plasma_anim', 'f0d8ff', 'ffffff', 'b070ff', kind='plasma', emissive=True, texture='starhaven:block/machine/fusion_plasma')
mat('plasma_sheath', rgba('c890ff', 150), rgba('f4e4ff', 200), rgba('8a4ae0', 170), kind='glass', emissive=True,
    translucent=True, texture='starhaven:block/machine/fusion_plasma_sheath')


# ============================================================================================ face painting

class Face:
    """A w x h RGBA face image (numpy), painted as seen from outside: row 0 is the top (north for up faces)."""

    def __init__(self, w, h, col=(0, 0, 0, 0)):
        self.w, self.h = w, h
        self.a = np.zeros((h, w, 4), np.uint8)
        self.a[:, :] = col

    def px(self, x, y, c):
        if c is not None and 0 <= x < self.w and 0 <= y < self.h:
            self.a[y, x] = c

    def rect(self, x0, y0, x1, y1, c):
        """Inclusive rectangle, clipped."""
        x0, y0, x1, y1 = max(0, x0), max(0, y0), min(self.w - 1, x1), min(self.h - 1, y1)
        if x0 <= x1 and y0 <= y1:
            self.a[y0:y1 + 1, x0:x1 + 1] = c

    def hline(self, x0, x1, y, c):
        self.rect(x0, y, x1, y, c)

    def vline(self, x, y0, y1, c):
        self.rect(x, y0, x, y1, c)

    def frame(self, x0, y0, x1, y1, hi, lo):
        self.hline(x0, x1, y0, hi)
        self.vline(x0, y0, y1, hi)
        self.hline(x0, x1, y1, lo)
        self.vline(x1, y0 + 1, y1, lo)


def blend(a, b, t):
    return tuple(int(round(a[i] + (b[i] - a[i]) * t)) for i in range(4))


def paint(m, w, h, face, axis_long):
    """Base painting of one face by its material's rule."""
    f = Face(w, h, m.base)
    k = m.kind
    if k in ('panel', 'metal', 'rubber'):
        if w >= 3 and h >= 3:
            f.frame(0, 0, w - 1, h - 1, m.hi, m.lo)
            if k == 'metal' and w >= 5 and h >= 5:      # machined metal: a glint near the lit corner
                f.px(1, 1, m.spec)
        elif w >= 3:          # thin horizontal strip: lit left end, shaded right end
            f.vline(0, 0, h - 1, m.hi)
            f.vline(w - 1, 0, h - 1, m.lo)
        elif h >= 3:          # thin vertical strip: lit top, shaded bottom
            f.hline(0, w - 1, 0, m.hi)
            f.hline(0, w - 1, h - 1, m.lo)
        if k == 'rubber' and w >= 4 and h >= 4:         # rubber: matte, softer edge (no bright rim)
            f.frame(0, 0, w - 1, h - 1, blend(m.base, m.hi, 0.6), m.lo)
    elif k == 'pipe':
        # cylinder along the box's long axis: shade across it (lit third, dark far edge); end caps get a rim
        along_rows = _face_long_is_horizontal(face, axis_long)
        if along_rows is None:   # end cap
            f.a[:, :] = m.base
            if w >= 3 and h >= 3:
                f.frame(0, 0, w - 1, h - 1, m.lo, m.line)
                f.px(1, 1, m.hi)
        else:
            n = h if along_rows else w
            for i in range(n):
                t = (i + 0.5) / n
                c = m.spec if abs(t - 0.3) < 0.5 / n + 0.02 and n >= 3 else (m.hi if t < 0.45 else (m.base if t < 0.75 else m.lo))
                if along_rows:
                    f.hline(0, w - 1, i, c)
                else:
                    f.vline(i, 0, h - 1, c)
    elif k == 'coil':
        along_rows = _face_long_is_horizontal(face, axis_long)
        if along_rows is None:
            f.frame(0, 0, w - 1, h - 1, m.hi, m.lo)
        else:
            # windings: ridges every 2 px across the long axis
            n = w if along_rows else h
            for i in range(n):
                c = m.hi if i % 2 == 0 else m.lo
                if along_rows:
                    f.vline(i, 0, h - 1, c)
                else:
                    f.hline(0, w - 1, i, c)
            if along_rows:
                f.hline(0, w - 1, h - 1, m.line)
            else:
                f.vline(w - 1, 0, h - 1, m.line)
    elif k == 'hazard':
        for y in range(h):
            for x in range(w):
                f.px(x, y, m.base if ((x + y) // 2) % 2 == 0 else m.line)
    elif k == 'glass':
        if w >= 3 and h >= 3:
            f.frame(0, 0, w - 1, h - 1, m.line, m.lo)
        g = max(1, min(w, h) // 3)    # one short diagonal gloss streak near the top-left
        for d in range(min(w, h)):
            x, y = g + d, d
            if 1 <= x < w - 1 and 1 <= y < h - 1 and d < max(2, min(w, h) // 2):
                f.px(x, y, m.hi)
    elif k == 'fluid':
        if face == 'up':
            f.a[:, :] = m.hi
            if w >= 3 and h >= 3:
                f.frame(0, 0, w - 1, h - 1, m.spec, m.base)
        else:
            f.hline(0, w - 1, 0, m.hi)
    elif k == 'screen':
        if w >= 3 and h >= 3:
            f.frame(0, 0, w - 1, h - 1, m.lo, m.lo)
    elif k == 'lamp':
        if w >= 2 and h >= 2:
            f.px(0, 0, m.hi)
            f.px(w - 1, h - 1, m.lo)
        if w >= 3 and h >= 3:
            f.frame(0, 0, w - 1, h - 1, m.lo, m.lo)
            f.rect(1, 1, w - 2, h - 2, m.base)
            f.px(1, 1, m.hi)
    elif k == 'plasma':
        for y in range(h):
            for x in range(w):
                t = abs((x + 0.5) / w - 0.5) * 2
                f.px(x, y, m.hi if t < 0.35 else (m.base if t < 0.75 else m.lo))
    return f


def _face_long_is_horizontal(face, axis):
    """For a pipe along ``axis``: True if the long axis runs horizontally in this face's image, False if vertically,
    None if the face is an end cap."""
    if axis == 'y':
        return None if face in ('up', 'down') else False
    if axis == 'x':
        return None if face in ('east', 'west') else True
    # z
    if face in ('north', 'south'):
        return None
    if face in ('up', 'down'):
        return False
    return True


# ============================================================================================ geometry

class Box:
    """One element. f/t in model pixels. mat: default material (name); faces: per-face material overrides (None or
    '-' hides the face); decal: {face or 'sides' or 'all': fn(Face)}; rot: (origin, axis, angle); tag: the submodel
    it belongs to; owner: for multi-block machines, the cell that owns a whole (unsliced) box."""

    def __init__(self, f, t, mat='enamel', faces=None, decal=None, rot=None, tag='body', owner=None, collide=False,
                 shade=True):
        self.f, self.t = [float(v) for v in f], [float(v) for v in t]
        self.mat = mat
        self.faces = dict(faces or {})
        self.decal = dict(decal or {})
        self.rot = rot
        self.tag = tag
        self.owner = owner
        self.collide = collide
        self.shade = shade

    def size(self):
        return [self.t[i] - self.f[i] for i in range(3)]

    def axis_long(self):
        s = self.size()
        return 'xyz'[int(np.argmax(s))]

    def face_mat(self, face):
        m = self.faces.get(face, self.mat)
        if m in (None, '-'):
            return None
        return M[m]

    def face_decal(self, face):
        if face in self.decal:
            return self.decal[face]
        if face in SIDES and 'sides' in self.decal:
            return self.decal['sides']
        return self.decal.get('all')

    def copy(self, **kw):
        b = Box(self.f, self.t, self.mat, self.faces, self.decal, self.rot, self.tag, self.owner, self.collide, self.shade)
        for k, v in kw.items():
            setattr(b, k, v)
        return b


def face_wh(face, s):
    """(w, h) of a face in pixels for a box of size s."""
    if face in ('north', 'south'):
        return s[0], s[1]
    if face in ('east', 'west'):
        return s[2], s[1]
    return s[0], s[2]


def full_face_image(b, face):
    """The painted image of a whole face of box b (before any slicing)."""
    m = b.face_mat(face)
    s = b.size()
    w, h = face_wh(face, s)
    iw, ih = max(1, int(math.ceil(w - 1e-6))), max(1, int(math.ceil(h - 1e-6)))
    img = paint(m, iw, ih, face, b.axis_long())
    d = b.face_decal(face)
    if d:
        d(img)
    return img


def crop_offsets(face, full, piece):
    """Top-left (col, row) of a piece's face inside the full face image (see the UV orientation notes above)."""
    F0, F1, P0, P1 = full.f, full.t, piece.f, piece.t
    if face == 'north':
        return F1[0] - P1[0], F1[1] - P1[1]
    if face == 'south':
        return P0[0] - F0[0], F1[1] - P1[1]
    if face == 'east':
        return F1[2] - P1[2], F1[1] - P1[1]
    if face == 'west':
        return P0[2] - F0[2], F1[1] - P1[1]
    if face == 'up':
        return P0[0] - F0[0], P0[2] - F0[2]
    return P0[0] - F0[0], F1[2] - P1[2]       # down: row 0 at max z


def occluded(b, face, others):
    """True if this face of an unrotated box is fully covered by another opaque unrotated body box."""
    if b.rot:
        return False
    ax = {'west': 0, 'east': 0, 'down': 1, 'up': 1, 'north': 2, 'south': 2}[face]
    pos = face in ('east', 'up', 'south')
    p = b.t[ax] if pos else b.f[ax]
    o1, o2 = [i for i in range(3) if i != ax]
    for o in others:
        if o is b or o.rot or o.tag != 'body' and o.tag != b.tag:
            continue
        # the covering box must be opaque on the touching side
        touch = {0: ('west', 'east'), 1: ('down', 'up'), 2: ('north', 'south')}[ax][0 if pos else 1]
        om = o.face_mat(touch)
        if om is None or om.translucent:
            continue
        if pos:
            if not (o.f[ax] <= p + 1e-6 and o.t[ax] > p + 1e-6):
                continue
        else:
            if not (o.f[ax] < p - 1e-6 and o.t[ax] >= p - 1e-6):
                continue
        if o.f[o1] <= b.f[o1] + 1e-6 and o.t[o1] >= b.t[o1] - 1e-6 and o.f[o2] <= b.f[o2] + 1e-6 and o.t[o2] >= b.t[o2] - 1e-6:
            return True
    return False


def split_box(b, cell=16):
    """Cuts an unrotated box at cell borders: [(cell index (cx, cy, cz), piece box)]. Cut faces are hidden."""
    cuts = []
    for i in range(3):
        lo, hi = b.f[i], b.t[i]
        c0 = int(math.floor(lo / cell + 1e-9))
        c1 = int(math.floor((hi - 1e-9) / cell))
        segs = []
        for c in range(c0, c1 + 1):
            segs.append((c, max(lo, c * cell), min(hi, (c + 1) * cell)))
        cuts.append(segs)
    out = []
    for cx, x0, x1 in cuts[0]:
        for cy, y0, y1 in cuts[1]:
            for cz, z0, z1 in cuts[2]:
                p = b.copy(f=[x0, y0, z0], t=[x1, y1, z1], faces=dict(b.faces))
                p.full = b
                for face, lim in (('west', x0 > b.f[0]), ('east', x1 < b.t[0]), ('down', y0 > b.f[1]),
                                  ('up', y1 < b.t[1]), ('north', z0 > b.f[2]), ('south', z1 < b.t[2])):
                    if lim:
                        p.faces[face] = '-'
                out.append(((cx, cy, cz), p))
    return out


# ============================================================================================ texture pages

class Atlas:
    """Packs face images into 64x64 pages with a 1 px extruded gutter; identical images share an island."""

    def __init__(self, name):
        self.name = name
        self.pages = []           # list of numpy arrays
        self.shelves = []         # per page: list of [y, height, x_cursor]
        self.cache = {}

    def add(self, img):
        key = hashlib.sha1(img.a.tobytes() + bytes([img.w, img.h])).hexdigest()
        if key in self.cache:
            return self.cache[key]
        w, h = img.w + 2, img.h + 2
        assert w <= PAGE and h <= PAGE, (img.w, img.h)
        spot = None
        for pi, shelves in enumerate(self.shelves):
            for s in shelves:
                if h <= s[1] and s[2] + w <= PAGE:
                    spot = (pi, s[2], s[0])
                    s[2] += w
                    break
            if spot:
                break
            top = shelves[-1][0] + shelves[-1][1] if shelves else 0
            if top + h <= PAGE:
                shelves.append([top, h, w])
                spot = (pi, 0, top)
                break
        if not spot:
            self.pages.append(np.zeros((PAGE, PAGE, 4), np.uint8))
            self.shelves.append([[0, h, w]])
            spot = (len(self.pages) - 1, 0, 0)
        pi, x, y = spot
        page = self.pages[pi]
        a = img.a
        padded = np.pad(a, ((1, 1), (1, 1), (0, 0)), mode='edge')
        page[y:y + h, x:x + w] = padded
        res = (pi, x + 1, y + 1)
        self.cache[key] = res
        return res

    def texture_name(self, pi):
        return f'starhaven:block/machine/{self.name}_{pi}'

    def save(self, tex_dir):
        os.makedirs(tex_dir, exist_ok=True)
        for f in os.listdir(tex_dir):
            if f.startswith(self.name + '_') and f.endswith('.png') and f[len(self.name) + 1:-4].isdigit():
                os.remove(os.path.join(tex_dir, f))
        for pi, p in enumerate(self.pages):
            Image.fromarray(p, 'RGBA').save(os.path.join(tex_dir, f'{self.name}_{pi}.png'))


# ============================================================================================ models

def r4(v):
    return round(v * 4) / 4 if abs(v * 4 - round(v * 4)) < 1e-6 else round(v, 4)


def element_json(b, atlas, full=None):
    """JSON element for box b (a piece of ``full`` when sliced). Faces are painted from the full box."""
    full = full or getattr(b, 'full', None) or b
    e = {'from': [r4(v) for v in b.f], 'to': [r4(v) for v in b.t], 'faces': {}}
    if b.rot:
        e['rotation'] = {'origin': [r4(v) for v in b.rot[0]], 'axis': b.rot[1], 'angle': b.rot[2]}
        if len(b.rot) > 3 and b.rot[3]:
            e['rotation']['rescale'] = True
    if not b.shade:
        e['shade'] = False
    for face in FACES:
        m = b.face_mat(face)
        if m is None:
            continue
        img = full_face_image(full, face)
        if full is not b:
            cx, cy = crop_offsets(face, full, b)
            w, h = face_wh(face, b.size())
            iw, ih = max(1, int(math.ceil(w - 1e-6))), max(1, int(math.ceil(h - 1e-6)))
            cx, cy = int(round(cx)), int(round(cy))
            sub = Face(iw, ih)
            sub.a[:, :] = img.a[cy:cy + ih, cx:cx + iw]
            img = sub
        w, h = face_wh(face, b.size())
        if m.texture:
            # an own (animated) 16 x 16 texture: anchored at its bottom-left, same 16 px/block density
            w2, h2 = min(16, w), min(16, h)
            d = {'uv': [0, r4(16 - h2), r4(w2), 16] if face not in ('up', 'down') else [0, 0, r4(w2), r4(h2)],
                 'texture': '#' + m.name}
        else:
            pi, x, y = atlas.add(img)
            d = {'uv': [r4(x * UVK), r4(y * UVK), r4((x + w) * UVK), r4((y + h) * UVK)], 'texture': f'#p{pi}'}
        t = m.tint()
        if t is not None:
            d['tintindex'] = t
        e['faces'][face] = d
    return e if e['faces'] else None


def model_json(elements, atlas, parent='minecraft:block/block', ao=True, particle=0):
    pages, own = set(), {}
    for e in elements:
        for d in e['faces'].values():
            key = d['texture'][1:]
            if key in M and M[key].texture:
                own[key] = M[key].texture
            else:
                pages.add(int(key[1:]))
    tex = {f'p{pi}': atlas.texture_name(pi) for pi in sorted(pages)}
    tex.update(own)
    tex['particle'] = atlas.texture_name(particle if particle in pages or not pages else min(pages)) if pages \
        else next(iter(own.values()))
    m = {'parent': parent, 'textures': tex, 'elements': elements}
    if not ao:
        m['ambientocclusion'] = False
    return m


def bounds_ok(elements):
    for e in elements:
        for v in e['from'] + e['to']:
            if v < -16 - 1e-6 or v > 32 + 1e-6:
                return False
    return True


def scaled(boxes, k, offset=(0, 0, 0)):
    """Copies of boxes scaled by k about the origin, then offset (for item / compact models)."""
    out = []
    for b in boxes:
        f = [b.f[i] * k + offset[i] for i in range(3)]
        t = [b.t[i] * k + offset[i] for i in range(3)]
        c = b.copy(f=f, t=t)
        if b.rot:
            o = [b.rot[0][i] * k + offset[i] for i in range(3)]
            c.rot = (o,) + tuple(b.rot[1:])
        c.paint_scale = k
        c.full = None
        out.append(c)
    return out


def scaled_element(b, src, atlas):
    """A scaled copy keeps the painting of its source box (UVs over the source's islands)."""
    e = element_json(src, atlas)
    if e is None:
        return None
    e['from'] = [r4(v) for v in b.f]
    e['to'] = [r4(v) for v in b.t]
    if b.rot:
        e['rotation'] = {'origin': [r4(v) for v in b.rot[0]], 'axis': b.rot[1], 'angle': b.rot[2]}
    return e


def visible(boxes):
    """Hides faces fully covered by other opaque boxes (in the whole machine, before slicing)."""
    out = []
    for b in boxes:
        c = b.copy(faces=dict(b.faces))
        for face in FACES:
            if c.face_mat(face) is not None and occluded(b, face, boxes):
                c.faces[face] = '-'
        out.append(c)
    return out


# ============================================================================================ blockstates

def multipart(parts):
    """parts: [(when dict or None, model, y)]"""
    out = []
    for when, model, y in parts:
        apply = {'model': model}
        if y:
            apply['y'] = y
        p = {'apply': apply}
        if when:
            p['when'] = {k: str(v).lower() for k, v in when.items()}
        out.append(p)
    return {'multipart': out}


FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


# ============================================================================================ software renderer

FACE_SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'west': 0.6, 'east': 0.6}


def rotate_point(p, rot):
    o = rot['origin']
    a = math.radians(rot['angle'])
    x, y, z = p[..., 0] - o[0], p[..., 1] - o[1], p[..., 2] - o[2]
    ca, sa = math.cos(a), math.sin(a)
    if rot['axis'] == 'x':
        y, z = y * ca - z * sa, y * sa + z * ca
    elif rot['axis'] == 'y':
        x, z = x * ca + z * sa, -x * sa + z * ca
    else:
        x, y = x * ca - y * sa, x * sa + y * ca
    return np.stack([x + o[0], y + o[1], z + o[2]], -1)


def face_frame(face, f, t):
    fx, fy, fz = f
    tx, ty, tz = t
    if face == 'north':
        return (tx, ty, fz), (fx - tx, 0, 0), (0, fy - ty, 0)
    if face == 'south':
        return (fx, ty, tz), (tx - fx, 0, 0), (0, fy - ty, 0)
    if face == 'west':
        return (fx, ty, fz), (0, 0, tz - fz), (0, fy - ty, 0)
    if face == 'east':
        return (tx, ty, tz), (0, 0, fz - tz), (0, fy - ty, 0)
    if face == 'up':
        return (fx, ty, fz), (tx - fx, 0, 0), (0, 0, tz - fz)
    return (fx, fy, tz), (tx - fx, 0, 0), (0, 0, fz - tz)


def render(models, pages, scale=8, yaw=35.0, pitch=28.0, lit=True, bg=(30, 34, 40), dark=False, size=None):
    """Software render of placed models [(model json, (ox, oy, oz) block offset in px, y rotation)] for review.
    Translucent faces blend over opaque ones; emissive faces skip shading (and glow in the dark render)."""
    cy, sy_ = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))
    # camera looks from (front-right, above) toward the model; view dir d
    d = np.array([-sy_ * cp, -sp, cy * cp])     # from camera into scene (front = -z faces the camera at yaw 0)
    right = np.cross(d, [0, 1, 0]); right /= np.linalg.norm(right)
    up = np.cross(right, d)
    samples = []
    for m, off, yrot in models:
        for e in m['elements']:
            rot = e.get('rotation')
            for face, spec in e['faces'].items():
                tl, rv, dv = (np.array(v, float) for v in face_frame(face, e['from'], e['to']))
                wl, hl = np.linalg.norm(rv), np.linalg.norm(dv)
                if wl < 1e-6 or hl < 1e-6:
                    continue
                page = pages[spec['texture']] if spec['texture'] in pages else pages[m['textures'][spec['texture'][1:]]]
                u1, v1, u2, v2 = (c / UVK for c in spec['uv'])
                nw, nh = max(2, int(wl * scale * 1.5) + 2), max(2, int(hl * scale * 1.5) + 2)
                s, tt = np.meshgrid((np.arange(nw) + 0.5) / nw, (np.arange(nh) + 0.5) / nh)
                uu = np.clip(np.floor(u1 + s * (u2 - u1)), 0, PAGE - 1).astype(int)
                vv = np.clip(np.floor(v1 + tt * (v2 - v1)), 0, PAGE - 1).astype(int)
                col = page[vv, uu].astype(np.float32)
                pts = tl + s[..., None] * rv + tt[..., None] * dv
                if rot:
                    pts = rotate_point(pts, rot)
                if e.get('_zr'):
                    za = e['_zr']
                    x, y = pts[..., 0] - 8, pts[..., 1] - 8
                    pts = np.stack([x * math.cos(za) - y * math.sin(za) + 8, x * math.sin(za) + y * math.cos(za) + 8, pts[..., 2]], -1)
                if yrot:
                    a = math.radians(-yrot)
                    x, z = pts[..., 0] - 8, pts[..., 2] - 8
                    pts = np.stack([x * math.cos(a) - z * math.sin(a) + 8, pts[..., 1], x * math.sin(a) + z * math.cos(a) + 8], -1)
                pts = pts + np.array(off, float)
                tint = spec.get('tintindex')
                emis = tint in (TINT_EMISSIVE, TINT_GLOW_GLASS)
                k = 1.0 if emis or not e.get('shade', True) else FACE_SHADE[face]
                if dark and not emis:
                    k *= 0.16
                rgb = col[..., :3] * k
                samples.append((pts.reshape(-1, 3), rgb.reshape(-1, 3), col[..., 3].reshape(-1), tint in (TINT_TRANSLUCENT, TINT_GLOW_GLASS)))
    allp = np.concatenate([s[0] for s in samples])
    sx = allp @ right
    syy = -(allp @ up)
    if size is None:
        mnx, mxx, mny, mxy = sx.min(), sx.max(), syy.min(), syy.max()
    else:
        mnx, mxx, mny, mxy = size
    W, H = int((mxx - mnx) * scale) + 8, int((mxy - mny) * scale) + 8
    img = np.zeros((H, W, 3), np.float32)
    img[:, :] = bg
    zb = np.full((H, W), -1e9)
    trans = []
    for pts, rgb, alpha, tr in samples:
        X = ((pts @ right - mnx) * scale + 4).astype(int)
        Y = ((-(pts @ up) - mny) * scale + 4).astype(int)
        Z = -(pts @ d)
        ok = (alpha > 0) & (X >= 0) & (X < W) & (Y >= 0) & (Y < H)
        if tr:
            trans.append((X[ok], Y[ok], Z[ok], rgb[ok], alpha[ok]))
            continue
        X, Y, Z, C = X[ok], Y[ok], Z[ok], rgb[ok]
        order = np.argsort(Z)
        X, Y, Z, C = X[order], Y[order], Z[order], C[order]
        sel = Z > zb[Y, X]
        X, Y, Z, C = X[sel], Y[sel], Z[sel], C[sel]
        # nearest wins: write in ascending depth so later (nearer) samples overwrite
        img[Y, X] = C
        np.maximum.at(zb, (Y, X), Z)
    if trans:
        X = np.concatenate([t[0] for t in trans]); Y = np.concatenate([t[1] for t in trans])
        Z = np.concatenate([t[2] for t in trans]); C = np.concatenate([t[3] for t in trans])
        A = np.concatenate([t[4] for t in trans]) / 255.0
        order = np.argsort(Z)
        X, Y, Z, C, A = X[order], Y[order], Z[order], C[order], A[order]
        sel = Z > zb[Y, X]
        X, Y, C, A = X[sel], Y[sel], C[sel], A[sel]
        # one translucent layer per pixel (the nearest), blended over the opaque result
        lay = np.zeros((H, W, 4), np.float32)
        lay[Y, X, :3] = C
        lay[Y, X, 3] = A
        img = img * (1 - lay[..., 3:4]) + lay[..., :3] * lay[..., 3:4]
    return Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGB')


def font(size=14):
    for p in ('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf',):
        if os.path.exists(p):
            return ImageFont.truetype(p, size)
    return ImageFont.load_default()
