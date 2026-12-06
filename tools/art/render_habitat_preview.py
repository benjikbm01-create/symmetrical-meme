#!/usr/bin/env python3
"""Offline preview of real habitat modules: renders the demo base that the GameTest
``HabitatLookGameTests.demoBaseForThePreview`` builds with the real Habitat Builder (and dumps, block state by block
state, to build/gametest/habitat_preview/base.txt) through the mod's actual blockstate and model JSON and textures.

Run:  ./gradlew runGametest && python3 tools/art/render_habitat_preview.py
Writes docs/art/habitat_preview.png: the base by day from two sides, by night (a small block-light flood fill like the
game's, so lamps and light strips really light their surroundings), a cut-away of the room's interior and a view up at
its ceiling.

It is a review tool, not the game's renderer: flat vanilla face shading (up 1.0, north/south 0.8, east/west 0.6,
down 0.5), cull faces against full neighbours, one translucent layer blended per pixel (two for glass behind glass),
no ambient occlusion. Vanilla parents used by the mod (cube_all, cube_bottom_top, orientable, door, ...) are expanded
here by hand.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import math
import os
import sys
from collections import deque

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
DUMP = os.path.join(ROOT, 'build/gametest/habitat_preview/base.txt')
OUT = os.path.join(ROOT, 'docs/art/habitat_preview.png')

FACE_SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'west': 0.6, 'east': 0.6}
DIRS = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
# blocks whose model does not cover the whole cell (neighbours keep their faces against them)
NON_OCCLUDING = {'habitat_hull_edge', 'habitat_window', 'habitat_dome_glass', 'habitat_glass', 'airlock_door', 'ladder'}
GLASS = {'habitat_window', 'habitat_dome_glass', 'habitat_glass'}
LIGHT_OPAQUE_EXCEPT = GLASS | {'airlock_door', 'ladder'}


def emission(block, props):
    if block in ('habitat_ceiling_light', 'habitat_light'):
        return 15
    if block == 'habitat_hull_edge' and props.get('trim') == 'light':
        return 8
    if block == 'habitat_hazard_frame' and props.get('part') == 'top':
        return 11
    if block == 'habitat_dome_glass' and props.get('shape', '').startswith('lamp'):
        return 15
    return 0


# ============================================================================================ assets

_tex_cache, _model_cache, _state_cache = {}, {}, {}


def texture(ref):
    name = ref.split(':')[-1]
    if name not in _tex_cache:
        path = os.path.join(ASSETS, 'textures', name + '.png')
        if not os.path.exists(path):
            im = np.zeros((16, 16, 4), np.float32)
            im[..., 0] = 255; im[..., 2] = 255; im[..., 3] = 255   # magenta: missing
        else:
            im = np.asarray(Image.open(path).convert('RGBA')).astype(np.float32)
        _tex_cache[name] = im
    return _tex_cache[name]


def full(faces):
    return [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {k: {'texture': v, 'cullface': k} for k, v in faces.items()}}]


VANILLA = {
    'minecraft:block/cube_all': lambda t: full({k: '#all' for k in DIRS}),
    'minecraft:block/cube_bottom_top': lambda t: full({'up': '#top', 'down': '#bottom', 'north': '#side', 'south': '#side',
                                                       'west': '#side', 'east': '#side'}),
    'minecraft:block/cube_column': lambda t: full({'up': '#end', 'down': '#end', 'north': '#side', 'south': '#side',
                                                   'west': '#side', 'east': '#side'}),
    'minecraft:block/orientable': lambda t: full({'up': '#top', 'down': '#top', 'north': '#front', 'south': '#side',
                                                  'west': '#side', 'east': '#side'}),
}


def door(tex_key):
    return lambda t: [{'from': [0, 0, 0], 'to': [3, 16, 16], 'faces': {
        'north': {'texture': f'#{tex_key}', 'uv': [3, 0, 0, 16]}, 'south': {'texture': f'#{tex_key}', 'uv': [0, 0, 3, 16]},
        'west': {'texture': f'#{tex_key}', 'uv': [16, 0, 0, 16]}, 'east': {'texture': f'#{tex_key}', 'uv': [0, 0, 16, 16]},
        'up': {'texture': f'#{tex_key}', 'uv': [13, 0, 16, 16], 'rotation': 90},
        'down': {'texture': f'#{tex_key}', 'uv': [13, 0, 16, 16], 'rotation': 90}}}]


for half in ('bottom', 'top'):
    for hinge in ('left', 'right'):
        VANILLA[f'minecraft:block/door_{half}_{hinge}'] = door(half)
        VANILLA[f'minecraft:block/door_{half}_{hinge}_open'] = door(half)


def load_model(ref):
    """Resolved model: (elements, textures) with the parent chain applied."""
    if ref in _model_cache:
        return _model_cache[ref]
    ns, path = ref.split(':') if ':' in ref else ('minecraft', ref)
    file = os.path.join(ROOT, 'src/main/resources/assets', ns, 'models', path + '.json')
    if not os.path.exists(file):
        _model_cache[ref] = (None, {})
        return _model_cache[ref]
    m = json.load(open(file))
    textures = dict(m.get('textures', {}))
    elements = m.get('elements')
    parent = m.get('parent')
    if elements is None and parent:
        if parent in VANILLA:
            elements = VANILLA[parent](textures)
        else:
            pe, pt = load_model(parent)
            elements = pe
            textures = dict(pt, **textures)
    _model_cache[ref] = (elements, textures)
    return _model_cache[ref]


def resolve_tex(textures, ref, depth=0):
    while ref.startswith('#') and depth < 8:
        ref = textures.get(ref[1:], 'minecraft:missing')
        depth += 1
    return ref


def state_models(block, props):
    """[(model ref, x rotation, y rotation)] for a block state (variants or multipart)."""
    if block not in _state_cache:
        path = os.path.join(ASSETS, 'blockstates', block + '.json')
        _state_cache[block] = json.load(open(path)) if os.path.exists(path) else None
    st = _state_cache[block]
    if st is None:
        return []
    out = []
    if 'variants' in st:
        for key, v in st['variants'].items():
            cond = dict(kv.split('=') for kv in key.split(',') if kv)
            if all(props.get(k) == val for k, val in cond.items()):
                v = v[0] if isinstance(v, list) else v
                out.append((v['model'], v.get('x', 0), v.get('y', 0)))
                break
    for part in st.get('multipart', []):
        when = part.get('when', {})
        if all(props.get(k) in str(val).split('|') for k, val in when.items()):
            a = part['apply']
            a = a[0] if isinstance(a, list) else a
            out.append((a['model'], a.get('x', 0), a.get('y', 0)))
    return out


# ============================================================================================ geometry

def face_frame(face, f, t):
    """(top-left, right, down) of a face seen from outside (texture u to the right, v down)."""
    fx, fy, fz = f
    tx, ty, tz = t
    return {
        'north': ((tx, ty, fz), (fx - tx, 0, 0), (0, fy - ty, 0)),
        'south': ((fx, ty, tz), (tx - fx, 0, 0), (0, fy - ty, 0)),
        'west': ((fx, ty, fz), (0, 0, tz - fz), (0, fy - ty, 0)),
        'east': ((tx, ty, tz), (0, 0, fz - tz), (0, fy - ty, 0)),
        'up': ((fx, ty, fz), (tx - fx, 0, 0), (0, 0, tz - fz)),
        'down': ((fx, fy, tz), (tx - fx, 0, 0), (0, 0, fz - tz)),
    }[face]


def rot_points(p, origin, axis, angle):
    a = math.radians(angle)
    ca, sa = math.cos(a), math.sin(a)
    q = p - origin
    x, y, z = q[..., 0], q[..., 1], q[..., 2]
    if axis == 'x':
        y, z = y * ca - z * sa, y * sa + z * ca
    elif axis == 'y':
        x, z = x * ca + z * sa, -x * sa + z * ca
    else:
        x, y = x * ca - y * sa, x * sa + y * ca
    return np.stack([x, y, z], -1) + origin


def rot_dir(d, xr, yr):
    """Face direction after the blockstate's x then y rotation."""
    v = np.array(DIRS[d], float)
    if xr:
        v = rot_points(v[None], np.zeros(3), 'x', -xr)[0]
    if yr:
        v = rot_points(v[None], np.zeros(3), 'y', -yr)[0]
    v = np.round(v).astype(int)
    for k, dv in DIRS.items():
        if tuple(v) == dv:
            return k
    return d


# ============================================================================================ scene

class Scene:
    def __init__(self, blocks):
        self.blocks = blocks          # (x, y, z) -> (block, props)

    def occludes(self, pos):
        b = self.blocks.get(pos)
        return b is not None and b[0] not in NON_OCCLUDING

    def light(self):
        """Block light like the game's: emitters flood outwards, losing 1 per step, stopped by opaque blocks."""
        level = {}
        q = deque()
        for pos, (b, props) in self.blocks.items():
            e = emission(b, props)
            if e:
                level[pos] = e
                q.append(pos)
        while q:
            pos = q.popleft()
            lv = level[pos] - 1
            if lv <= 0:
                continue
            for d in DIRS.values():
                n = (pos[0] + d[0], pos[1] + d[1], pos[2] + d[2])
                b = self.blocks.get(n)
                if b is not None and b[0] not in LIGHT_OPAQUE_EXCEPT:
                    continue
                if not (-2 <= n[1] <= 20):
                    continue
                if level.get(n, 0) < lv:
                    level[n] = lv
                    q.append(n)
        return level


def render(scene, view, scale, keep=None, night=False, size=None, centre=None, bg=(14, 18, 26)):
    """Renders the blocks of ``scene`` (filtered by keep(pos)) seen along -view; scale = screen pixels per texel."""
    d = np.array(view, float)
    d /= np.linalg.norm(d)
    right = np.cross(-d, [0, 1, 0])
    right /= np.linalg.norm(right)
    up = np.cross(right, -d)
    light = scene.light() if night else None
    positions = [p for p in scene.blocks if keep is None or keep(p)]
    if not positions:
        raise SystemExit('nothing to render')
    pts = np.array(positions, float) * 16 + 8
    sx = pts @ right * scale
    sy = -(pts @ up) * scale
    if centre is None:
        cx, cy = (sx.min() + sx.max()) / 2, (sy.min() + sy.max()) / 2
    else:
        c = np.array(centre, float) * 16
        cx, cy = c @ right * scale, -(c @ up) * scale
    if size is None:
        size = (int(sx.max() - sx.min() + 40 * scale), int(sy.max() - sy.min() + 40 * scale))
    W_, H_ = size
    zbuf = np.full(H_ * W_, -1e18)
    col = np.zeros((H_ * W_, 3), np.float32)
    trans = []
    opaque_chunks = []

    def flush(chunks):
        if not chunks:
            return
        idx = np.concatenate([c[0] for c in chunks])
        dep = np.concatenate([c[1] for c in chunks])
        cc = np.concatenate([c[2] for c in chunks])
        sel = dep > zbuf[idx]
        idx, dep, cc = idx[sel], dep[sel], cc[sel]
        order = np.argsort(dep, kind='stable')
        idx, dep, cc = idx[order], dep[order], cc[order]
        zbuf[idx] = dep
        col[idx] = cc
        chunks.clear()

    count = 0
    keepset = set(positions)
    for pos in positions:
        block, props = scene.blocks[pos]
        is_glass = block in GLASS
        for mref, xr, yr in state_models(block, props):
            elements, textures = load_model(mref)
            if not elements:
                continue
            for e in elements:
                f, t = np.array(e['from'], float), np.array(e['to'], float)
                for face, spec in e['faces'].items():
                    wdir = rot_dir(face, xr, yr)
                    cull = spec.get('cullface')
                    if cull and 'rotation' not in e:
                        cw = rot_dir(cull, xr, yr)
                        dv = DIRS[cw]
                        n = (pos[0] + dv[0], pos[1] + dv[1], pos[2] + dv[2])
                        if n in keepset:
                            nb = scene.blocks[n][0]
                            if scene.occludes(n) or (is_glass and nb == block):
                                continue
                    tl, rv, dvv = (np.array(v, float) for v in face_frame(face, f, t))
                    wl, hl = np.linalg.norm(rv), np.linalg.norm(dvv)
                    if wl < 1e-6 or hl < 1e-6:
                        continue
                    nw = max(2, int(wl * scale * 1.5) + 1)
                    nh = max(2, int(hl * scale * 1.5) + 1)
                    s, tt = np.meshgrid((np.arange(nw) + 0.5) / nw, (np.arange(nh) + 0.5) / nh)
                    s, tt = s.ravel(), tt.ravel()
                    u1, v1, u2, v2 = spec.get('uv', [0, 0, 16, 16])
                    r = spec.get('rotation', 0)
                    ss, ts = {0: (s, tt), 90: (tt, 1 - s), 180: (1 - s, 1 - tt), 270: (1 - tt, s)}[r]
                    tex = texture(resolve_tex(textures, spec['texture']))
                    th, tw = tex.shape[0], tex.shape[1]
                    uu = np.clip(np.floor((u1 + ss * (u2 - u1)) * tw / 16 - 1e-6 * np.sign(u2 - u1 + 1e-9)), 0, tw - 1).astype(int)
                    vv = np.clip(np.floor((v1 + ts * (v2 - v1)) * th / 16 - 1e-6 * np.sign(v2 - v1 + 1e-9)), 0, th - 1).astype(int)
                    c = tex[vv, uu]
                    a = c[:, 3]
                    keepm = a > 0
                    if not keepm.any():
                        continue
                    p = tl[None] + s[:, None] * rv[None] + tt[:, None] * dvv[None]
                    rot = e.get('rotation')
                    if rot:
                        p = rot_points(p, np.array(rot['origin'], float), rot['axis'], rot['angle'])
                    if xr:
                        p = rot_points(p, np.array([8., 8, 8]), 'x', -xr)
                    if yr:
                        p = rot_points(p, np.array([8., 8, 8]), 'y', -yr)
                    p = p + np.array(pos, float) * 16
                    # facing the camera? (rotated elements: use the geometric normal)
                    nrm = np.cross(dvv, rv)
                    nrm = nrm / (np.linalg.norm(nrm) + 1e-9)
                    if rot:
                        nrm = rot_points(nrm[None], np.zeros(3), rot['axis'], rot['angle'])[0]
                    if xr:
                        nrm = rot_points(nrm[None], np.zeros(3), 'x', -xr)[0]
                    if yr:
                        nrm = rot_points(nrm[None], np.zeros(3), 'y', -yr)[0]
                    if nrm @ d <= 1e-4:
                        continue
                    shade = FACE_SHADE[wdir] if e.get('shade', True) else 1.0
                    if rot:
                        shade = 0.5 + 0.5 * max(0.0, nrm[1]) + 0.3 * abs(nrm[2]) if e.get('shade', True) else 1.0
                        shade = min(1.0, shade)
                    if night:
                        dvn = DIRS[wdir]
                        lp = (pos[0] + dvn[0], pos[1] + dvn[1], pos[2] + dvn[2])
                        emit = emission(block, props)
                        lv = max(light.get(lp, 0), light.get(pos, 0) if emit else 0, emit)
                        bright = 0.07 + 0.93 * (0.8 ** (15 - lv)) if lv else 0.07
                        shade *= bright
                    rgb = c[:, :3] * shade
                    px = (p @ right * scale - cx + W_ / 2).astype(int)
                    py = (-(p @ up) * scale - cy + H_ / 2).astype(int)
                    dep = p @ d
                    inb = keepm & (px >= 0) & (px < W_) & (py >= 0) & (py < H_)
                    if not inb.any():
                        continue
                    idx = py[inb] * W_ + px[inb]
                    if is_glass or (a[inb] < 255).any():
                        trans.append((idx, dep[inb], rgb[inb], a[inb] / 255.0))
                    else:
                        opaque_chunks.append((idx, dep[inb], rgb[inb]))
                        count += len(idx)
                        if count > 2_000_000:
                            flush(opaque_chunks)
                            count = 0
    flush(opaque_chunks)
    # background
    yy = np.repeat(np.arange(H_), W_) / H_
    bgc = np.stack([bg[0] + yy * 10, bg[1] + yy * 12, bg[2] + yy * 18], -1)
    empty = zbuf < -1e17
    col[empty] = bgc[empty]
    # translucent: blend up to two layers in front of the opaque surface, far to near
    if trans:
        idx = np.concatenate([t_[0] for t_ in trans])
        dep = np.concatenate([t_[1] for t_ in trans])
        cc = np.concatenate([t_[2] for t_ in trans])
        al = np.concatenate([t_[3] for t_ in trans])
        sel = dep > zbuf[idx]
        idx, dep, cc, al = idx[sel], dep[sel], cc[sel], al[sel]
        order = np.lexsort((-dep, idx))          # by pixel, nearest first
        idx, dep, cc, al = idx[order], dep[order], cc[order], al[order]
        first = np.ones(len(idx), bool)
        first[1:] = idx[1:] != idx[:-1]
        rank = np.arange(len(idx)) - np.maximum.accumulate(np.where(first, np.arange(len(idx)), 0))
        # samples of one face land on a pixel several times: keep one per (pixel, surface) by depth gaps of > 0.5 texel
        for k in (1, 0):
            m = rank == k
            if k == 1:
                m &= np.abs(dep - np.roll(dep, 1)) > 0.5
            i_, c_, a_ = idx[m], cc[m], al[m][:, None]
            col[i_] = col[i_] * (1 - a_) + c_ * a_
    img = np.clip(col.reshape(H_, W_, 3), 0, 255).astype(np.uint8)
    return Image.fromarray(img, 'RGB')


def load_dump(path):
    blocks = {}
    for line in open(path):
        if line.startswith('#') or not line.strip():
            continue
        x, y, z, st = line.split(maxsplit=3)
        st = st.strip()
        name, _, rest = st.partition('[')
        props = dict(kv.split('=') for kv in rest.rstrip(']').split(',') if kv)
        blocks[(int(x), int(y), int(z))] = (name.split(':')[-1], props)
    return blocks


def label(img, text):
    try:
        font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf', 15)
    except OSError:
        font = ImageFont.load_default()
    d = ImageDraw.Draw(img)
    d.rectangle((0, 0, img.width, 22), fill=(10, 12, 16))
    d.text((8, 3), text, fill=(220, 230, 236), font=font)
    return img


def main():
    if not os.path.exists(DUMP):
        raise SystemExit(f'{DUMP} missing: run ./gradlew runGametest first')
    blocks = load_dump(DUMP)
    scene = Scene(blocks)
    hab = [p for p, (b, _) in blocks.items() if b.startswith('habitat') or b == 'airlock_door']
    lo = np.min(hab, 0)
    hi = np.max(hab, 0)
    # the room is the module whose floor centre is the dump's centre (built at the origin of the demo base)
    cxz = (30, 34)
    room_lo = (cxz[0] - 4, 2, cxz[1] - 4)
    room_hi = (cxz[0] + 4, 7, cxz[1] + 4)

    def near_base(p):
        return lo[0] - 3 <= p[0] <= hi[0] + 3 and lo[2] - 3 <= p[2] <= hi[2] + 3 and p[1] >= 0

    only = sys.argv[1:] or ['se', 'night', 'close', 'dome', 'large', 'cut', 'ceiling', 'modules']
    panels = []
    if 'se' in only:
        panels.append(label(render(scene, (1.0, 0.85, 1.25), 1.9, keep=near_base), 'Demo base by day, from the south-east'))
    if 'nw' in only:
        panels.append(label(render(scene, (-1.2, 0.75, -1.0), 0.9, keep=near_base), 'From the north-west'))
    if 'night' in only:
        panels.append(label(render(scene, (1.0, 0.85, 1.25), 1.9, keep=near_base, night=True),
                            'By night: roof-edge light strips, airlock lamp, lit interiors (block light flood fill)'))

    def in_room(p, pad=0):
        return all(room_lo[k] - pad <= p[k] <= room_hi[k] + pad for k in (0, 2)) and room_lo[1] <= p[1] <= room_hi[1]

    if 'cut' in only:
        def cut(p):
            if not in_room(p):
                return False
            return p[1] < room_hi[1] and p[0] < room_hi[0] and p[2] < room_hi[2]
        panels.append(label(render(scene, (1.0, 1.1, 1.3), 3.0, keep=cut), 'Room interior (roof, south and east walls cut away)'))
    if 'ceiling' in only:
        def ceil(p):
            return in_room(p) and p[1] > room_lo[1] and p[0] < room_hi[0] and p[2] < room_hi[2]
        panels.append(label(render(scene, (0.9, -0.7, 1.2), 3.0, keep=ceil), 'Looking up at the room ceiling'))
    if 'close' in only:
        def close(p):
            return cxz[0] - 7 <= p[0] <= cxz[0] + 18 and cxz[1] - 6 <= p[2] <= cxz[1] + 12 and p[1] >= 1
        panels.append(label(render(scene, (1.0, 0.55, 1.4), 2.2, keep=close), 'Close-up: airlock, room, corridor and dome'))
    if 'dome' in only:
        def dome(p):
            return 40 <= p[0] <= 52 and 28 <= p[2] <= 40 and p[1] >= 0
        panels.append(label(render(scene, (1.1, 0.9, 0.8), 3.0, keep=dome), 'Observation dome: sloped glass edge, radial ribs, lamp nodes'))
    if 'large' in only:
        def large(p):
            return 22 <= p[0] <= 38 and 8 <= p[2] <= 24 and p[1] >= 0
        panels.append(label(render(scene, (1.25, 0.7, 0.9), 2.4, keep=large), 'Large room: port collars, ribs, framed 3x3 windows'))
    if 'modules' in only:
        mods = os.path.join(os.path.dirname(DUMP), 'modules.txt')
        ms = Scene(load_dump(mods))
        panels.append(label(render(ms, (1.0, 0.8, 1.2), 1.6, keep=lambda p: p[1] >= 1),
                            'Every module type on its own (rotations 0-3), ports capped'))
    wmax = max(p.width for p in panels)
    total_h = sum(p.height for p in panels) + 6 * len(panels)
    sheet = Image.new('RGB', (wmax, total_h), (8, 10, 14))
    y = 0
    for p in panels:
        sheet.paste(p, ((wmax - p.width) // 2, y))
        y += p.height + 6
    out = OUT if len(sys.argv) == 1 else os.path.join(os.path.dirname(OUT), 'habitat_preview_' + '_'.join(only) + '.png')
    sheet.save(out)
    print('wrote', out, sheet.size)


if __name__ == '__main__':
    main()
