#!/usr/bin/env python3
"""Block textures as external assets (docs/assets/INTEGRATION_GUIDE.md, "Block textures"; TECHNICAL_STANDARDS §4A).

    python3 tools/assets/texture_assets.py              # write manifest fragments, spec docs, coverage, batch notes
    python3 tools/assets/texture_assets.py --check      # exit 1 if any of them is stale or a texture is unaccounted for
    python3 tools/assets/texture_assets.py --list       # every texture asset with its files (and the covered ones)
    python3 tools/assets/texture_assets.py --batches [t01_moon ...]   # (re)make the committed batch bundles
    python3 tools/assets/texture_assets.py --sheet t02_mars --out /tmp/mars.png    # a contact sheet of one batch

Every PNG under ``assets/starhaven/textures/block/`` is accounted for exactly once:

* **covered** — a texture listed in ``current.textures`` of an asset of the other manifests (machines, ship interior,
  habitat components …), or an unused legacy face texture of such an asset (``battery_bank_side`` …): GPT remakes it
  with that asset;
* **a texture asset** — one asset per block (``kind`` ``texture_block``, ``deliver.format`` ``png_texture``) holding all
  the textures that block owns (faces, crop stages, states). A texture used by several blocks belongs to one owner (the
  block of the same name, else the longest block-name prefix, else ``OWNER`` in the catalogue); the other blocks list
  it as "also used by";
* **spoiler** — 7E ancient ruin blocks: their own manifest and spec in ``docs/spoilers/assets/`` only.

The faces, sizes, alpha class, animation and tiling of every file come from the game's blockstates, models and the
PNGs themselves; what each block is, where it lies, what it must read well with and the art direction come from the
hand-written catalogues ``tools/assets/texture_catalog.py`` (public) and
``docs/spoilers/assets/texture_catalog_spoilers.json`` (spoilers — hand over without reading). Outputs:

* ``docs/assets/manifest/textures_block.json`` and ``docs/spoilers/assets/manifest/textures_ancient.json`` (fragments,
  merged by ``build_manifest.py``);
* ``docs/assets/TEXTURE_SPECIFICATIONS.md`` and ``docs/spoilers/assets/TEXTURE_SPOILER_SPECIFICATIONS.md``;
* ``docs/assets/texture_coverage.json`` (+ ``docs/spoilers/assets/texture_coverage_spoilers.json``);
* ``docs/assets/batches/notes/<batch>.md`` (+ spoiler notes under ``docs/spoilers/assets/batches/notes/``).
"""
import argparse
import collections
import glob
import json
import os
import re
import subprocess
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402

BLOCKSTATES = os.path.join(A.ASSETS, 'blockstates')
MODELS = os.path.join(A.ASSETS, 'models')
TEX_BLOCK = os.path.join(A.ASSETS, 'textures', 'block')
SPEC = os.path.join(A.DOCS_ASSETS, 'TEXTURE_SPECIFICATIONS.md')
SPOILER_SPEC = os.path.join(A.SPOILER_ASSETS, 'TEXTURE_SPOILER_SPECIFICATIONS.md')
FRAGMENT = os.path.join(A.DOCS_ASSETS, 'manifest', 'textures_block.json')
SPOILER_FRAGMENT = os.path.join(A.SPOILER_ASSETS, 'manifest', 'textures_ancient.json')
COVERAGE = os.path.join(A.DOCS_ASSETS, 'texture_coverage.json')
SPOILER_COVERAGE = os.path.join(A.SPOILER_ASSETS, 'texture_coverage_spoilers.json')
NOTES = os.path.join(A.DOCS_ASSETS, 'batches', 'notes')
SPOILER_NOTES = os.path.join(A.SPOILER_ASSETS, 'batches', 'notes')
SPOILER_CATALOGUE = os.path.join(A.SPOILER_ASSETS, 'texture_catalog_spoilers.json')
BATCH_OUT = os.path.join(A.DOCS_ASSETS, 'batches')
SPOILER_BATCH_OUT = os.path.join(A.SPOILER_ASSETS, 'batches')
SPEC_REF = 'docs/assets/TEXTURE_SPECIFICATIONS.md'
SPOILER_SPEC_REF = 'docs/spoilers/assets/TEXTURE_SPOILER_SPECIFICATIONS.md'

# vanilla parent model -> {texture variable: faces it is drawn on}
VANILLA_FACES = {
    'cube_all': {'all': ['all']},
    'leaves': {'all': ['all']},
    'cube_bottom_top': {'top': ['up'], 'bottom': ['down'], 'side': ['sides']},
    'cube_column': {'end': ['up', 'down'], 'side': ['sides']},
    'cube_column_horizontal': {'end': ['ends (log on its side)'], 'side': ['sides (log on its side)']},
    'orientable': {'top': ['up', 'down'], 'front': ['front'], 'side': ['sides']},
    'cross': {'cross': ['cross']},
    'tinted_cross': {'cross': ['cross']},
    'crop': {'crop': ['crop']},
    'carpet': {'wool': ['carpet (1 px slab)']},
    'stairs': {'bottom': ['down'], 'top': ['up'], 'side': ['sides']},
    'inner_stairs': {'bottom': ['down'], 'top': ['up'], 'side': ['sides']},
    'outer_stairs': {'bottom': ['down'], 'top': ['up'], 'side': ['sides']},
    'slab': {'bottom': ['down'], 'top': ['up'], 'side': ['sides']},
    'slab_top': {'bottom': ['down'], 'top': ['up'], 'side': ['sides']},
    'template_wall_post': {'wall': ['wall']}, 'template_wall_side': {'wall': ['wall']},
    'template_wall_side_tall': {'wall': ['wall']}, 'wall_inventory': {'wall': ['wall']},
}
for _d in ('door_top_left', 'door_top_right', 'door_bottom_left', 'door_bottom_right'):
    for _s in ('', '_open'):
        VANILLA_FACES[_d + _s] = {'top': ['door (upper half)'], 'bottom': ['door (lower half)']}
FACE_ORDER = ['all', 'up', 'down', 'sides', 'front', 'north', 'east', 'south', 'west', 'cross', 'crop']


def rel_tex(name):
    return f'assets/starhaven/textures/block/{name}.png'


# ------------------------------------------------------------------------------------------------ scan

def _load(ref):
    ns, _, p = ref.partition(':') if ':' in ref else ('minecraft', '', ref)
    if ns != 'starhaven':
        return None
    f = os.path.join(MODELS, p + '.json')
    if not os.path.exists(f):
        return None
    with open(f, encoding='utf-8') as fh:
        return json.load(fh)


def model_faces(ref, depth=0):
    """({texture variable: texture ref}, {texture variable: faces}, vanilla parent or None) of a model, through its
    parents. Faces come from the vanilla parent table or the nearest model with ``elements``."""
    m = _load(ref)
    if m is None or depth > 8:
        return {}, {}, None
    tex, faces, vparent = {}, {}, None
    parent = m.get('parent', '')
    if parent.startswith('minecraft:') or (parent and ':' not in parent):
        vparent = parent.split('/')[-1]
        faces = {k: list(v) for k, v in VANILLA_FACES.get(vparent, {}).items()}
    elif parent:
        tex, faces, vparent = model_faces(parent, depth + 1)
    tex = dict(tex)
    tex.update(m.get('textures', {}) or {})
    if m.get('elements'):
        faces = collections.defaultdict(list)
        for el in m['elements']:
            for fn, fc in (el.get('faces') or {}).items():
                ref2 = str(fc.get('texture', ''))
                if ref2.startswith('#') and fn not in faces[ref2[1:]]:
                    faces[ref2[1:]].append(fn)
        faces = dict(faces)
        vparent = vparent or 'elements'
    return tex, faces, vparent


def resolve_var(tex, key, depth=0):
    v = tex.get(key)
    while isinstance(v, str) and v.startswith('#') and depth < 8:
        v = tex.get(v[1:])
        depth += 1
    return v if isinstance(v, str) else None


def norm_faces(faces):
    out = set(faces)
    sides = {'north', 'east', 'south', 'west'}
    if sides <= out:
        out = (out - sides) | {'sides'}
    return sorted(out, key=lambda x: (FACE_ORDER.index(x) if x in FACE_ORDER else 99, x))


def blockstate_models(path):
    with open(path, encoding='utf-8') as fh:
        d = json.load(fh)
    refs, rotated, multi, states = [], False, False, []

    def add(a):
        nonlocal rotated
        if isinstance(a, list):
            for x in a:
                add(x)
        elif isinstance(a, dict) and 'model' in a:
            refs.append(a['model'])
    for key, v in (d.get('variants') or {}).items():
        states.append(key)
        add(v)
        if isinstance(v, list) and len(v) > 1:
            if any(isinstance(x, dict) and x.get('y') for x in v):
                rotated = True
            if len({x.get('model') for x in v if isinstance(x, dict)}) > 1:
                multi = True
    for part in d.get('multipart') or []:
        add(part.get('apply'))
        if part.get('when'):
            states.append(json.dumps(part['when'], sort_keys=True))
    return list(dict.fromkeys(refs)), rotated, multi, states


def scan():
    """{block: {"models", "random_rotation", "random_models", "states", "uses": {texture: [faces]}, "shape"}}."""
    blocks = {}
    for f in sorted(glob.glob(os.path.join(BLOCKSTATES, '*.json'))):
        b = os.path.basename(f)[:-5]
        refs, rotated, multi, states = blockstate_models(f)
        uses = collections.defaultdict(set)
        shapes = set()
        for r in refs:
            tex, faces, vparent = model_faces(r)
            shapes.add(vparent or '?')
            for key, fl in faces.items():
                t = resolve_var(tex, key)
                if t and t.startswith('starhaven:block/'):
                    uses[t[len('starhaven:block/'):]].update(fl)
            p = resolve_var(tex, 'particle')
            if p and p.startswith('starhaven:block/'):
                uses[p[len('starhaven:block/'):]].update(set())
        blocks[b] = {'models': refs, 'random_rotation': rotated, 'random_models': multi, 'states': states,
                     'uses': {t: norm_faces(v) for t, v in uses.items()}, 'shapes': sorted(shapes)}
    return blocks


def all_textures():
    out = {}
    for p in sorted(glob.glob(os.path.join(TEX_BLOCK, '**', '*.png'), recursive=True)):
        out[os.path.relpath(p, TEX_BLOCK)[:-4].replace(os.sep, '/')] = p
    return out


def other_manifest_textures():
    """{texture name: asset id} from current.textures of every non-texture asset (public and spoiler fragments)."""
    out = {}
    for d in (os.path.join(A.DOCS_ASSETS, 'manifest'), os.path.join(A.SPOILER_ASSETS, 'manifest')):
        for path, assets in A.load_fragments(d):
            for e in assets:
                if not isinstance(e, dict) or e.get('kind') == A.TEXTURE_KIND:
                    continue
                for t in (e.get('current') or {}).get('textures') or []:
                    t = re.split(r'\s+\(|#', str(t), maxsplit=1)[0].strip()
                    m = re.match(r'^assets/starhaven/textures/block/(.+)\.png$', t)
                    if m:
                        out.setdefault(m.group(1), e['id'])
    return out


# ------------------------------------------------------------------------------------------------ assignment

def load_catalogues():
    import texture_catalog as C
    spo = {'WORLDS': {}, 'BATCHES': [], 'ASSETS': {}, 'OWNER': {}}
    if os.path.exists(SPOILER_CATALOGUE):
        with open(SPOILER_CATALOGUE, encoding='utf-8') as fh:
            spo.update(json.load(fh))
    return C, spo


def owner_of(tex, users, overrides):
    """The block that owns a texture used by ``users``: override, same name, longest name prefix, the only user."""
    if tex in overrides:
        return overrides[tex]
    if tex in users:
        return tex
    pre = [b for b in users if tex.startswith(b + '_')]
    if pre:
        return max(pre, key=len)
    return users[0] if len(users) == 1 else None


def assign(blocks=None, textures=None, covered_src=None, cat=None, spo=None):
    """Splits every block texture into covered / public asset / spoiler asset.

    Returns a dict: ``covered`` {texture: (asset id, note)}, ``assets`` {block: [textures]} (public),
    ``spoiler_assets`` {block: [textures]}, ``users`` {texture: [blocks]}, ``errors`` [str]."""
    blocks = blocks if blocks is not None else scan()
    textures = textures if textures is not None else all_textures()
    covered_src = covered_src if covered_src is not None else other_manifest_textures()
    if cat is None or spo is None:
        cat, spo = load_catalogues()
    overrides = dict(getattr(cat, 'OWNER', {}))
    overrides.update(spo.get('OWNER', {}))
    legacy = dict(getattr(cat, 'LEGACY', {}))
    spoiler_blocks = set(spo.get('ASSETS', {}))
    other_ids = set(covered_src.values())
    users = collections.defaultdict(list)
    for b, info in blocks.items():
        for t in info['uses']:
            users[t].append(b)
    out = {'covered': {}, 'assets': collections.defaultdict(list), 'spoiler_assets': collections.defaultdict(list),
           'users': {t: sorted(v) for t, v in users.items()}, 'errors': []}
    for t in textures:
        if t in covered_src:
            out['covered'][t] = (covered_src[t], 'listed in its current textures')
            continue
        us = sorted(users.get(t, []))
        if not us:
            if t in legacy:
                out['covered'][t] = (legacy[t], 'unused legacy texture of this asset (no model draws it today)')
                continue
            pre = [i for i in other_ids if A.id_path(i) and t.split('/')[-1].startswith(A.id_path(i) + '_')]
            if pre:
                out['covered'][t] = (max(pre, key=len), 'unused legacy face texture of this asset (its shaped model '
                                                         'replaced the cube; no model draws it today)')
            else:
                out['errors'].append(f'{t}: no block model uses it and no asset claims it (add it to LEGACY)')
            continue
        own = owner_of(t, us, overrides)
        if own is None:
            out['errors'].append(f'{t}: used by {us} — say which block owns it in OWNER')
            continue
        (out['spoiler_assets'] if own in spoiler_blocks else out['assets'])[own].append(t)
    for b in list(out['assets']) + list(out['spoiler_assets']):
        info = blocks.get(b)
        if info is None:
            out['errors'].append(f'{b}: owner is not a block with a blockstate')
    return out


def list_main(res, blocks):
    for title, key in (('public assets', 'assets'), ('spoiler assets', 'spoiler_assets')):
        print(f'== {title}: {len(res[key])} assets, {sum(len(v) for v in res[key].values())} textures')
        for b in sorted(res[key]):
            extra = [t for t in blocks[b]['uses'] if t not in res[key][b]]
            print(f'{b}: {" ".join(res[key][b])}' + (f'   (also uses {" ".join(extra)})' if extra else '')
                  + f'   [{",".join(blocks[b]["shapes"])}]')
    print(f'== covered by other assets: {len(res["covered"])}')
    for t, (i, note) in sorted(res['covered'].items()):
        if 'legacy' in note:
            print(f'  {t} -> {i} ({note})')
    for e in res['errors']:
        print('ERROR', e)


# ------------------------------------------------------------------------------------------------ entries

COVERAGE_TEXT = {
    'dominant': 'covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and '
                'underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast',
    'common': 'large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character '
              'allowed',
    'accent': 'small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its '
              'world\'s palette',
    'rare': 'rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away',
    'structure': 'built structures the player explores (derelicts, stations, ruins): framed panels that line up into '
                 'walls and floors',
    'interior': 'indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, '
                'consistent with the machines beside them',
}
TILING_TEXT = {
    'seamless': 'tiles with itself on every edge (a field of it shows no grid)',
    'seamless_x': 'tiles side by side (left/right edges match); the top edge meets the block\'s top face (a turf or '
                  'crust band), the bottom edge the block below',
    'framed': 'a panel with its own frame or joints: placed in a wall or floor, the frames line up (edges meet '
              'cleanly, no half-joints)',
    'single': 'a one-off sprite or state face, never tiled (cut-out plants, crops, mechanisms)',
}
ALPHA_TEXT = {'opaque': 'every texel opaque (alpha 255)',
              'cutout': 'texels fully opaque or fully clear (alpha 0 or 255): cut-out render layer',
              'translucent': 'semi-transparent texels allowed (translucent render layer: glass, ice, cloud)'}
SHAPE_TEXT = {
    'cube_all': 'full cube, one texture on all six faces', 'cube_bottom_top': 'full cube with its own top/bottom',
    'cube_column': 'pillar/log: end texture on top and bottom, side texture around',
    'cube_column_horizontal': 'pillar/log lying on its side (axis x/z)', 'orientable': 'cube with a front face',
    'cross': 'cross sprite (two crossed quads, cut-out plant)', 'tinted_cross': 'cross sprite',
    'crop': 'crop sprite (four quads in a # shape)', 'carpet': 'carpet (a 1 px slab on the ground)',
    'leaves': 'leaves (full cube, cut-out)', 'slab': 'slab', 'slab_top': 'slab', 'stairs': 'stairs',
    'inner_stairs': 'stairs', 'outer_stairs': 'stairs', 'elements': 'a shaped model (custom elements)',
}


def lang():
    p = os.path.join(A.ASSETS, 'lang', 'en_us.json')
    with open(p, encoding='utf-8') as fh:
        return json.load(fh)


def block_name(b, tr):
    return tr.get(f'block.starhaven.{b}') or b.replace('_', ' ').title()


_GEN = None


def generators():
    """{texture base name: [tools/art generator files that name it in quotes]} (dynamic names are not found)."""
    global _GEN
    if _GEN is None:
        _GEN = collections.defaultdict(list)
        srcs = {}
        for f in sorted(glob.glob(os.path.join(A.ROOT, 'tools', 'art', '*.py'))):
            with open(f, encoding='utf-8') as fh:
                srcs[os.path.relpath(f, A.ROOT)] = fh.read()
        _GEN['__srcs__'] = srcs
    return _GEN


def generator_of(tex):
    g = generators()
    if tex not in g:
        base = tex.split('/')[-1]
        pat = re.compile(r'[\'"]' + re.escape(base) + r'[\'"]')
        g[tex] = [f for f, s in g['__srcs__'].items() if pat.search(s)]
    return g[tex]


def frames_of(path):
    """(frame w, frame h, frames, frametime or None, interpolate) of a texture and its .mcmeta."""
    from PIL import Image
    with Image.open(path) as im:
        w, h = im.size
    ft, interp, n = None, False, 1
    meta = path + '.mcmeta'
    if os.path.exists(meta):
        with open(meta, encoding='utf-8') as fh:
            an = json.load(fh).get('animation', {})
        ft = int(an.get('frametime', 1))
        interp = bool(an.get('interpolate', False))
        if h > w and h % w == 0:
            n = h // w
            h = w
    return w, h, n, ft, interp


_METRICS = {}


def metrics(path):
    if path not in _METRICS:
        from PIL import Image
        with Image.open(path) as im:
            _METRICS[path] = A.texture_metrics(im)
    return _METRICS[path]


def lookalikes(paths, threshold=0.9):
    """{texture: [(other texture, r)]} for textures of the same size whose luminance patterns correlate >= threshold
    (the same drawing in other colours: a recolour)."""
    from PIL import Image
    lums = {}
    for t, p in paths.items():
        with Image.open(p) as im:
            w, h = im.size
            fr = im.convert('RGBA').crop((0, 0, w, min(w, h)))
        px = list(fr.get_flattened_data() if hasattr(fr, 'get_flattened_data') else fr.getdata())
        if any(q[3] == 0 for q in px):
            continue                                   # cut-out sprites: silhouettes, not patterns
        v = [0.299 * q[0] + 0.587 * q[1] + 0.114 * q[2] for q in px]
        m = sum(v) / len(v)
        d = [x - m for x in v]
        n = sum(x * x for x in d) ** 0.5
        if n > 1e-6:
            lums[t] = (fr.size, [x / n for x in d])
    out = collections.defaultdict(list)
    keys = sorted(lums)
    for i, a in enumerate(keys):
        sa, va = lums[a]
        for b in keys[i + 1:]:
            sb, vb = lums[b]
            if sa != sb:
                continue
            r = sum(x * y for x, y in zip(va, vb))
            if r >= threshold:
                out[a].append((b, round(r, 2)))
                out[b].append((a, round(r, 2)))
    return out


def file_spec(b, tex, info, cat, users, tex_path):
    w, h, n, ft, interp = frames_of(tex_path)
    m = metrics(tex_path)
    alpha = 'translucent' if m['semi'] else ('cutout' if m['clear'] else 'opaque')
    fname = tex.split('/')[-1] + '.png'
    faces = list(info['uses'].get(tex) or []) or ['particle']
    shapes = set(info['shapes'])
    other_tex_on_top = any('up' in (fl or []) for t, fl in info['uses'].items() if t != tex)
    tiling = (cat.get('tiling') or {}).get(fname)
    if tiling is None:
        if m['clear']:
            tiling = 'single'
        elif cat['category'] in ('building_blocks', 'ancient_ruins'):
            tiling = 'framed'
        elif faces == ['sides'] and other_tex_on_top and 'cube_bottom_top' in shapes:
            tiling = 'seamless_x'
        elif 'orientable' in shapes and 'front' in faces:
            tiling = 'single'
        else:
            tiling = 'seamless'
    spec = {'path': rel_tex(tex), 'size': [w, h], 'alpha': alpha, 'tiling': tiling, 'faces': faces, 'frames': n}
    if n > 1:
        spec['frametime'] = ft
        if interp:
            spec['interpolate'] = True
    also = [u for u in users.get(tex, []) if u != b]
    if also:
        spec['also_used_by'] = also
    spec['today'] = {k: m[k] for k in ('colours', 'isolated', 'contrast', 'seam_x', 'seam_y')}
    return spec


def model_paths(refs):
    out = []
    for r in refs:
        if r.startswith('starhaven:'):
            out.append(f'assets/starhaven/models/{r.split(":", 1)[1]}.json')
    return out


def orientation(info):
    st = ' '.join(info['states'])
    if 'facing=' in st:
        return 'horizontal_facing', 'Has a facing: the front texture faces the player who placed it.'
    if 'axis=' in st:
        return 'axis', 'Placed along an axis (x/y/z) like a log: the side texture turns with it.'
    if info['random_rotation']:
        return 'none', ('No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the '
                        'texture must look right in any rotation (no directional detail except the top-left light).')
    return 'none', 'No facing: one model for every placement.'


def limitations(b, info, specs, cat, spoiler_users):
    L = ['Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the '
         'models are not changed by this batch (deliver every file listed, nothing else).',
         'Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.']
    if info['random_models']:
        L.append('The blockstate picks between several models at random (variants such as `_b`): every variant file is '
                 'delivered and all of them must tile with each other.')
    if info['random_rotation']:
        L.append('Random rotation: the top (and the sides, which swap with it) appear in four rotations.')
    if any(s['frames'] > 1 for s in specs.values()):
        L.append('Animated: keep the frame count and frame time of the current .mcmeta, or deliver a new .mcmeta with '
                 'your own (frames stacked vertically, each square).')
    if any(s['alpha'] == 'cutout' for s in specs.values()):
        L.append('Cut-out sprites: alpha 0 or 255 only; no semi-transparent edges (they render as black halos).')
    if any(s['alpha'] == 'translucent' for s in specs.values()):
        L.append('Translucent: semi-transparent texels allowed; keep the overall opacity close to today so what is '
                 'behind stays readable.')
    if cat.get('glow'):
        L.append('Its light comes from the block (no emissive overlay exists for this block): draw the glowing parts '
                 'bright and saturated; they render at the block\'s light level and darken with it.')
    shared = sorted({u for s in specs.values() for u in s.get('also_used_by', []) if u not in spoiler_users})
    if shared:
        L.append('Also drawn by ' + ', '.join(f'`{u}`' for u in shared) + ' (stairs, slabs, walls, variants): the '
                 'texture must also work cut into those shapes.')
    return L


def build_entries(res, blocks, cat, spo, tr):
    """{block: manifest entry} for every public and spoiler texture asset."""
    out = {}
    spoiler_users = {u for t in [t for ts in res['spoiler_assets'].values() for t in ts] for u in res['users'].get(t, [])}
    textures = all_textures()
    for b, texs in list(res['assets'].items()) + list(res['spoiler_assets'].items()):
        spoiler = b in res['spoiler_assets']
        c = (spo['ASSETS'] if spoiler else cat.ASSETS).get(b)
        if c is None:
            continue
        info = blocks[b]
        specs = {}
        for t in sorted(texs):
            sp = file_spec(b, t, info, c, res['users'], textures[t])
            if not spoiler and sp.get('also_used_by'):
                sp['also_used_by'] = [u for u in sp['also_used_by'] if u not in spoiler_users]
                if not sp['also_used_by']:
                    del sp['also_used_by']
            specs[t.split('/')[-1] + '.png'] = sp
        files = []
        for fn, sp in specs.items():
            files.append(f'{b}/{fn}')
            if sp['frames'] > 1:
                files.append(f'{b}/{fn}.mcmeta')
        orient, onote = orientation(info)
        gens = sorted({g for t in texs for g in generator_of(t)})
        shapes = [SHAPE_TEXT.get(s, s) for s in info['shapes'] if s != '?']
        e = {
            'id': f'starhaven:{b}', 'name': block_name(b, tr), 'kind': A.TEXTURE_KIND, 'category': c['category'],
            'priority': c['priority'], 'status': 'needs_improvement', 'spoiler': spoiler, 'purpose': c['what'],
            'world': c['world'], 'batch': c['batch'], 'coverage': c['coverage'], 'where': c['where'],
            'reads_with': list(c['reads']),
            'current': {
                'models': model_paths(info['models']),
                'textures': [rel_tex(t) for t in sorted(texs)],
                'blockstate': f'assets/starhaven/blockstates/{b}.json',
                'renderer': 'baked_json',
                'renderer_note': 'baked JSON block model(s): ' + ('; '.join(dict.fromkeys(shapes)) or 'see models')
                                 + '. Textures only change; models stay.',
                'generator': ', '.join(gens) if gens else 'tools/art (name built at run time; search the stage '
                                                          'generator of this world)',
            },
            'deliver': {'format': A.TEXTURE_FORMAT, 'files': files,
                        'final': [sp['path'] for sp in specs.values()], 'folder': f'{b}/'},
            'orientation': orient, 'orientation_note': onote,
            'transparent': sorted({ALPHA_TEXT[s['alpha']] for s in specs.values()}),
            'emissive': ([f'none as a layer; the block emits light ({c["glow"]})'] if c.get('glow') else ['none']),
            'texture': {'px_per_block': 16, 'files': specs},
            'limitations': limitations(b, info, specs, c, spoiler_users),
            'problems': c['problems'],
            'direction': c['direction'],
            'spec_doc': f'{SPOILER_SPEC_REF if spoiler else SPEC_REF}#starhaven:{b}',
        }
        if c.get('host'):
            e['host'] = c['host']
            e['host_world'] = c['host_world']
        out[b] = e
    return out


# ------------------------------------------------------------------------------------------------ documents

def fmt_size(s):
    return f'{s[0]}x{s[1]}'


def world_block(key, w, scope_extra=()):
    scope = ','.join(['world_' + key] + list(scope_extra))
    L = [f'<!-- batch:shared:start scope={scope} -->', f'### {w["title"]}: mood and palette', '',
         f'*{w["system"]}.* {w["mood"]}', '', '| role | colour |', '|---|---|']
    L += [f'| {role} | `{hx}` |' for role, hx in w['palette']]
    L += ['', f'**Rules for this world:** {w["rules"]}', '']
    if w.get('screenshots'):
        L += ['In-game screenshots of today\'s look: ' + ', '.join(
            f'`{os.path.basename(s)}`' for s in w['screenshots']) + ' (in a batch: `reference/attached/`).', '']
    L.append('<!-- batch:shared:end -->')
    return '\n'.join(L)


def asset_section(e, worlds, look, batch_title):
    b = A.id_path(e['id'])
    w = worlds.get(e['world'], {})
    L = [f'<a id="{e["id"]}"></a>', f'### {e["id"]}', '',
         f'**{e["name"]}** · {e["category"].replace("_", " ")} · {w.get("title", e["world"])} · batch `{e["batch"]}` '
         f'({batch_title}) · priority **{e["priority"]}** · landscape share **{e["coverage"]}**', '',
         f'- **What it is:** {e["purpose"]}',
         f'- **Where the player meets it:** {e["where"]}',
         f'- **How much of the view it fills:** {e["coverage"]}: {COVERAGE_TEXT[e["coverage"]]}.']
    if e.get('host'):
        L.append(f'- **Host rock:** `{e["host"]}` ({worlds.get(e["host_world"], {}).get("title", e["host_world"])}): '
                 'draw the host texels from that block\'s new texture; see the ore family rules.')
    if e['reads_with']:
        L.append('- **Must read well next to:** ' + ', '.join(f'`{r}`' for r in e['reads_with']) + '.')
    shape = e['current']['renderer_note'].split(': ', 1)[-1].split('. Textures only')[0]
    L.append(f'- **Shape:** {shape}. {e["orientation_note"]}')
    if e['emissive'] != ['none']:
        L.append(f'- **Light:** {e["emissive"][0]}.')
    today = e['problems'] or 'No specific complaint: bring it up to the world\'s new look.'
    flags = []
    for fn, s in e['texture']['files'].items():
        m = s['today']
        if m['isolated'] >= 0.35:
            flags.append(f'`{fn}` is speckled ({int(m["isolated"] * 100)} % isolated texels: reads as noise)')
        for k in ('seam_x', 'seam_y'):
            limit = 2.5 if (k == 'seam_y' and s['tiling'] == 'seamless_x') else 2.0
            if m[k] is not None and m[k] > limit and s['tiling'] in ('seamless', 'seamless_x') \
                    and not (k == 'seam_y' and s['tiling'] == 'seamless_x'):
                flags.append(f'`{fn}` shows a {"vertical" if k == "seam_x" else "horizontal"} seam when tiled '
                             f'({m[k]} x the inner step)')
        own = {x['path'] for x in e['texture']['files'].values()}      # a block's own states may share a drawing
        sim = [f'`{o.split("/")[-1]}` (r {r})' for o, r in look.get(s['path'], []) if o not in own]
        if sim:
            flags.append(f'`{fn}` is the same drawing as ' + ', '.join(sim[:4]) + (' …' if len(sim) > 4 else ''))
    L.append(f'- **Today:** {today}' + (' Measured: ' + '; '.join(flags) + '.' if flags else ''))
    L.append(f'- **Direction:** {e["direction"]}')
    L += ['', f'Files (deliver as `{b}/<file>`; final path `assets/starhaven/textures/block/<file>`):', '',
          '| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |',
          '|---|---|---|---|---|---|---|']
    for fn, s in e['texture']['files'].items():
        m = s['today']
        anim = f'{s["frames"]} frames x {s["frametime"]} ticks' if s['frames'] > 1 else '—'
        seam = '—' if m['seam_x'] is None else f'{m["seam_x"]}, {m["seam_y"]}'
        L.append(f'| `{fn}` | {", ".join(s["faces"])} | {fmt_size(s["size"])} | {s["alpha"]} | {s["tiling"]} | '
                 f'{anim} | {m["colours"]} / {m["isolated"]} / {m["contrast"]} / {seam} |')
    L.append('')
    L += [f'- {x}' for x in e['limitations'][2:]]
    return '\n'.join(L).rstrip() + '\n'


def intro_rules():
    return '\n'.join([
        '<!-- batch:shared:start scope=texture_block -->',
        '### Rules for every block texture',
        '',
        '- **Same files, same places.** Deliver exactly the PNGs listed under each block (same file names; they go '
        'back to the same paths). The models are not touched: a texture can only change how the block\'s faces look.',
        '- **16 x 16** per face (a file that is larger today keeps its size). Animated files are vertical strips of '
        'square frames with a `.png.mcmeta` beside them.',
        '- **Deliberate pixel art**, light from the top-left: shapes built from runs and clusters of texels with a lit '
        'edge and a shaded edge. **No noise, no random speckle, no filters, no photo sources, no recolours of '
        'vanilla or any other game\'s textures, no copied assets.** About 8-24 colours per 16 x 16 is typical for '
        'terrain.',
        '- **Tiling classes** (column "tiling"): ' + '; '.join(f'`{k}` = {v}' for k, v in TILING_TEXT.items()) + '.',
        '- **Alpha classes** (column "alpha"): ' + '; '.join(f'`{k}` = {v}' for k, v in ALPHA_TEXT.items()) + '.',
        '- **Landscape share** (how calm it must be): ' + '; '.join(f'`{k}` = {v}' for k, v in COVERAGE_TEXT.items())
        + '.',
        '- **Today\'s numbers** (per file): colours = distinct colours; isolated = share of texels unlike all four '
        'neighbours (speckle; hand-drawn terrain sits around 0.05-0.25); contrast = spread of brightness (0-255); '
        'seam x, y = brightness step across the wrap edge divided by the step inside (about 1 tiles smoothly, above 2 '
        'shows a grid). "Same drawing as" = the brightness pattern correlates at r >= 0.9 with another file: a recolour.',
        '- **A world reads as one family**: each world\'s palette block below gives the ramps; its ground, rock and '
        'plants share them. Neighbouring blocks listed under "must read well next to" are drawn in the same batch or '
        'an earlier one: put them side by side before delivering.',
        '- Glowing blocks have **no emissive overlay**: their light level comes from the block; draw the glow into '
        'the texture.',
        '- Deliver a preview of your own if you like (`<block>/<block>_preview.png`, optional): a 3 x 3 field of the '
        'texture, or the block in context.',
        '<!-- batch:shared:end -->'])


def spec_doc(entries, worlds, batches, look, covered, spoiler, uncovered=None, asset_order=()):
    order = {bt['name']: i for i, bt in enumerate(batches)}
    within = {b: i for i, b in enumerate(asset_order)}       # catalogue order: the ground first, then the rest
    es = sorted(entries.values(), key=lambda e: (order.get(e['batch'], 99), within.get(A.id_path(e['id']), 10 ** 6),
                                                 e['id']))
    import texture_catalog as C
    L = []
    if spoiler:
        L.append(A.SPOILER_BANNER.rstrip('\n'))
        L.append('')
    L += ['# Block texture specifications' + (' (spoilers)' if spoiler else ''), '',
          '**Generated** by `tools/assets/texture_assets.py` from the game\'s blockstates, models and textures and the '
          'hand-written catalogue (`tools/assets/texture_catalog.py`' + (
              ', `docs/spoilers/assets/texture_catalog_spoilers.json`' if spoiler else '') + '); do not edit by hand. '
          'One section per block that owns textures (all its faces, states, crop stages and variants); the manifest '
          'entries are in `' + (os.path.relpath(SPOILER_FRAGMENT, A.ROOT) if spoiler else
                                os.path.relpath(FRAGMENT, A.ROOT)) + '`. Rules: '
          '[`TECHNICAL_STANDARDS.md`](' + ('../../assets/' if spoiler else '') + 'TECHNICAL_STANDARDS.md) §4A; '
          'workflow: [`INTEGRATION_GUIDE.md`](' + ('../../assets/' if spoiler else '') + 'INTEGRATION_GUIDE.md), '
          '"Block textures".', '',
          f'**Why:** the player asked on {C.PLAYER_REQUEST_DATE} (verbatim): "{C.PLAYER_REQUEST}"', '',
          intro_rules(), '', '## Worlds and palettes', '']
    used_worlds = []
    for e in es:
        for k in ('world', 'host_world'):
            if e.get(k) and e[k] not in used_worlds:
                used_worlds.append(e[k])
    for k in [k for k in worlds if k in used_worlds]:
        L += [world_block(k, worlds[k]), '']
    L += ['## Batches', '', 'Hand-over order (the Moon first: the player named it).', '',
          '| batch | title | worlds | blocks | files |', '|---|---|---|---|---|']
    for bt in batches:
        bes = [e for e in es if e['batch'] == bt['name']]
        nf = sum(len(e['texture']['files']) for e in bes)
        L.append(f'| `{bt["name"]}` | {bt["title"]} | ' + ', '.join(worlds[w]['title'] for w in bt['worlds'])
                 + f' | {len(bes)} | {nf} |')
    L.append('')
    for bt in batches:
        bes = [e for e in es if e['batch'] == bt['name']]
        if not bes:
            continue
        L += [f'## Batch `{bt["name"]}`: {bt["title"]}', '', bt['notes'], '']
        for e in bes:
            L += [asset_section(e, worlds, look, bt['title']), '']
    L += ['## Textures remade with other assets', '',
          'These block textures belong to assets of the other specification documents (machines, habitat and ship '
          'interior blocks, …): they are remade with their asset (its model and texture page), not in a texture batch.',
          '', '| texture | covered by | note |', '|---|---|---|']
    for t, (i, note) in sorted(covered.items()):
        L.append(f'| `{t}.png` | `{i}` | {note} |')
    if uncovered:
        L += ['', '## Not in these batches', '', uncovered]
    return '\n'.join(L).rstrip() + '\n'


def out_of_scope():
    """{folder under textures/ (not block): PNG count}."""
    base = os.path.join(A.ASSETS, 'textures')
    out = {}
    for d in sorted(os.listdir(base)):
        if d == 'block' or not os.path.isdir(os.path.join(base, d)):
            continue
        out[d] = len(glob.glob(os.path.join(base, d, '**', '*.png'), recursive=True))
    return out


UNCOVERED_TEXT = {
    'item': 'inventory icons (16 x 16; equipment icons are in the equipment specs, the rest are not yet assets)',
    'gui': 'screens, buttons and HUD (made by tools/art/generate_gui.py; a separate GUI workstream)',
    'entity': 'creature, vehicle, ship and guardian sheets (covered by their own model assets)',
    'environment': 'sky bodies, nebulae, clouds, rings (high-resolution celestial textures: out of scope by '
                   'the art rules)',
    'mob_effect': 'status effect icons', 'models': 'armour layers (covered by the armour assets)',
}


def uncovered_text(scope):
    return ('Other texture folders (not block textures; counts of PNGs today): '
            + '; '.join(f'`textures/{d}/` {n} ({UNCOVERED_TEXT.get(d, "")})' for d, n in scope.items()) + '.')


def notes_text(bt, entries, worlds, spoiler):
    import texture_catalog as C
    bes = [e for e in entries.values() if e['batch'] == bt['name']]
    nf = sum(len(e['texture']['files']) for e in bes)
    L = [f'**The player\'s request (verbatim, {C.PLAYER_REQUEST_DATE}):** "{C.PLAYER_REQUEST}"', '',
         'Until now only machines were being remade; this batch is part of remaking **every block texture**: the '
         'ground, rock, ice, plants and building blocks of every world.', '',
         f'**This batch: {bt["title"]}** ({len(bes)} blocks, {nf} files). {bt["notes"]}', '']
    for wk in bt['worlds']:
        w = worlds[wk]
        L += [f'**Direction for {w["title"]}:** {w["rules"]}', '']
    hi = [e for e in bes if e['priority'] == 'high']
    if hi:
        L += ['**Start with** (they cover the most ground): ' + ', '.join(f'`{A.id_path(e["id"])}`' for e in hi) + '.', '']
    L += ['**How to look at today\'s textures:** `reference/contact_sheet_' + bt['name'] + '.png` shows every file of '
          'this batch at 6 x (nearest neighbour) with a 3 x 3 tiled preview of each tiling texture; the current PNGs are '
          'in `reference/assets/starhaven/textures/block/`; in-game screenshots of the worlds are in '
          '`reference/attached/`.', '',
          '**Deliver** one folder per block with exactly the files its section lists (same names). We validate them, '
          'put them in the game and send back screenshots of the world with your textures.']
    return '\n'.join(L).rstrip() + '\n'


# ------------------------------------------------------------------------------------------------ outputs

def outputs():
    """{path: text} of every generated file, plus (res, entries, errors)."""
    blocks = scan()
    cat, spo = load_catalogues()
    res = assign(blocks=blocks, cat=cat, spo=spo)
    errors = list(res['errors'])
    tr = lang()
    entries = build_entries(res, blocks, cat, spo, tr)
    for b in list(res['assets']) + list(res['spoiler_assets']):
        if b not in entries:
            errors.append(f'{b}: owns textures but has no catalogue entry')
    for b in set(cat.ASSETS) - set(res['assets']):
        errors.append(f'{b}: catalogue entry but owns no public texture')
    for b in set(spo['ASSETS']) - set(res['spoiler_assets']):
        errors.append(f'{b}: spoiler catalogue entry but owns no texture')
    pub = {b: e for b, e in entries.items() if not e['spoiler']}
    spe = {b: e for b, e in entries.items() if e['spoiler']}
    for b, e in entries.items():
        ee, _ = A.validate_entry(e, 'texture_assets: ')
        errors += ee
    for bt in list(cat.BATCHES) + list(spo['BATCHES']):
        n = sum(len(e['texture']['files']) for e in entries.values() if e['batch'] == bt['name'])
        if n > 40:
            errors.append(f'batch {bt["name"]}: {n} files (split batches above 40)')
        for w in bt['worlds']:
            for s in (cat.WORLDS.get(w) or spo['WORLDS'].get(w) or {}).get('screenshots', []):
                if not os.path.exists(os.path.join(A.ROOT, s)):
                    errors.append(f'world {w}: screenshot {s} does not exist')
    # spoiler words must not leak into public text
    spoiler_names = set(spe) | {u for t in [t for ts in res['spoiler_assets'].values() for t in ts]
                                for u in res['users'].get(t, [])}
    textures = all_textures()
    look_pub = lookalikes({rel_tex(t): textures[t] for b in res['assets'] for t in res['assets'][b]})
    look_spo = lookalikes({rel_tex(t): textures[t] for b in res['spoiler_assets'] for t in res['spoiler_assets'][b]})
    spoiler_ids = set(A.load_manifest(spoilers=True)) - set(A.load_manifest(spoilers=False))
    cov_pub = {t: v for t, v in res['covered'].items() if v[0] not in spoiler_ids}
    cov_spo = {t: v for t, v in res['covered'].items() if v[0] in spoiler_ids}
    scope = out_of_scope()
    files = {}
    files[FRAGMENT] = json.dumps({'_comment': 'GENERATED by tools/assets/texture_assets.py (block textures) — edit '
                                              'tools/assets/texture_catalog.py and rerun.',
                                  'assets': [pub[b] for b in sorted(pub)]}, indent=1, ensure_ascii=False) + '\n'
    files[SPOILER_FRAGMENT] = json.dumps({'_comment': 'SPOILERS. GENERATED by tools/assets/texture_assets.py from '
                                                      'docs/spoilers/assets/texture_catalog_spoilers.json.',
                                          'assets': [spe[b] for b in sorted(spe)]}, indent=1, ensure_ascii=False) + '\n'
    files[SPEC] = spec_doc(pub, cat.WORLDS, cat.BATCHES, look_pub, cov_pub, False, uncovered_text(scope),
                           list(cat.ASSETS))
    files[SPOILER_SPEC] = spec_doc(spe, spo['WORLDS'], spo['BATCHES'], look_spo, cov_spo, True,
                                   asset_order=list(spo['ASSETS']))
    n_pub = sum(len(v) for v in res['assets'].values())
    n_spo = sum(len(v) for v in res['spoiler_assets'].values())
    files[COVERAGE] = json.dumps({
        '_comment': 'GENERATED by tools/assets/texture_assets.py: every PNG under assets/starhaven/textures/block/ '
                    'is accounted for once (a texture asset, covered by another asset, or a spoiler asset: count '
                    'only).',
        'block_pngs': len(textures),
        'texture_assets': len(pub), 'texture_asset_files': n_pub,
        'covered_by_other_assets': len(cov_pub),
        'spoiler': {'texture_assets': len(spe), 'files': n_spo, 'covered_by_spoiler_assets': len(cov_spo)},
        'batches': {bt['name']: {'blocks': sum(1 for e in pub.values() if e['batch'] == bt['name']),
                                 'files': sum(len(e['texture']['files']) for e in pub.values()
                                              if e['batch'] == bt['name'])} for bt in cat.BATCHES},
        'not_block_textures': scope,
        'assets': {f'starhaven:{b}': sorted(res['assets'][b]) for b in sorted(pub)},
        'covered': {t: {'asset': i, 'note': n} for t, (i, n) in sorted(cov_pub.items())},
    }, indent=1, ensure_ascii=False) + '\n'
    files[SPOILER_COVERAGE] = json.dumps({
        '_comment': 'SPOILERS. GENERATED by tools/assets/texture_assets.py.',
        'texture_assets': len(spe), 'files': n_spo,
        'batches': {bt['name']: sum(len(e['texture']['files']) for e in spe.values() if e['batch'] == bt['name'])
                    for bt in spo['BATCHES']},
        'assets': {f'starhaven:{b}': sorted(res['spoiler_assets'][b]) for b in sorted(spe)},
        'covered': {t: {'asset': i, 'note': n} for t, (i, n) in sorted(cov_spo.items())},
    }, indent=1, ensure_ascii=False) + '\n'
    for bt in cat.BATCHES:
        files[os.path.join(NOTES, bt['name'] + '.md')] = notes_text(bt, pub, cat.WORLDS, False)
    for bt in spo['BATCHES']:
        files[os.path.join(SPOILER_NOTES, bt['name'] + '.md')] = (A.SPOILER_BANNER + notes_text(bt, spe, spo['WORLDS'],
                                                                                                 True))
    # leak check: no spoiler block id in a public file
    for path, text in files.items():
        if path.startswith(A.SPOILER_ASSETS):
            continue
        for nm in spoiler_names:
            if re.search(r'(?<![a-z0-9_])' + re.escape(nm) + r'(?![a-z0-9_])', text):
                errors.append(f'{os.path.relpath(path, A.ROOT)}: names spoiler block {nm}')
    return files, res, entries, errors, cat, spo


def write_outputs(files, check=False):
    stale = []
    for path, text in files.items():
        old = None
        if os.path.exists(path):
            with open(path, encoding='utf-8') as fh:
                old = fh.read()
        if old != text:
            stale.append(path)
            if not check:
                os.makedirs(os.path.dirname(path), exist_ok=True)
                with open(path, 'w', encoding='utf-8') as fh:
                    fh.write(text)
    return stale


def batch_groups(entries, name):
    """Contact-sheet groups of one batch: one row per block, every file, seamless ones also tiled 3 x 3."""
    textures = all_textures()
    groups = []
    for e in sorted([e for e in entries.values() if e['batch'] == name], key=lambda e: e['id']):
        items = []
        for fn, s in e['texture']['files'].items():
            t = s['path'][len('assets/starhaven/textures/block/'):-4]
            items.append((fn[:-4], textures[t], s['tiling'] in ('seamless', 'seamless_x')))
        groups.append((f'{e["id"]} ({e["name"]})', items))
    return groups


def make_batches(names, entries, cat, spo):
    import make_batch
    rc = 0
    for bt, spoiler in [(b, False) for b in cat.BATCHES] + [(b, True) for b in spo['BATCHES']]:
        if names and bt['name'] not in names:
            continue
        order = list((spo['ASSETS'] if spoiler else cat.ASSETS))
        ids = [f'starhaven:{x}' for x in order if x in entries and entries[x]['batch'] == bt['name']]
        worlds = cat.WORLDS if not spoiler else spo['WORLDS']
        shots, lists = [], [list(worlds[w].get('screenshots', [])) for w in bt['worlds']]
        while any(lists) and len(shots) < 4:            # round robin: every world of the batch gets a screenshot
            for li in lists:
                if li and len(shots) < 4:
                    s = li.pop(0)
                    if s not in shots:
                        shots.append(s)
        args = ids + ['--name', bt['name'], '--out', os.path.relpath(SPOILER_BATCH_OUT if spoiler else BATCH_OUT, A.ROOT),
                      '--notes', os.path.relpath(os.path.join(SPOILER_NOTES if spoiler else NOTES,
                                                              bt['name'] + '.md'), A.ROOT)]
        for s in shots[:4]:
            args += ['--attach', s]
        if spoiler:
            args.append('--spoilers')
        cwd = os.getcwd()
        try:
            os.chdir(A.ROOT)
            rc |= make_batch.main(args)
        finally:
            os.chdir(cwd)
    return rc


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--check', action='store_true', help='exit 1 if a generated file is stale or a texture is '
                                                         'unaccounted for')
    ap.add_argument('--list', action='store_true', help='print every texture asset and the covered textures')
    ap.add_argument('--batches', nargs='*', metavar='BATCH', help='(re)make these batch bundles (none named: all); '
                                                                  'run build_manifest.py first')
    ap.add_argument('--sheet', metavar='BATCH', help='write a contact sheet of one batch\'s current textures')
    ap.add_argument('--out', help='output file of --sheet')
    a = ap.parse_args(argv)
    if a.list:
        blocks = scan()
        list_main(assign(blocks=blocks), blocks)
        return 0
    files, res, entries, errors, cat, spo = outputs()
    for e in errors:
        print('ERROR:', e)
    if a.sheet:
        out = a.out or os.path.join(A.ROOT, 'build', 'texture_sheets', a.sheet + '.png')
        groups = batch_groups(entries, a.sheet)
        if not groups:
            print('no such batch:', a.sheet)
            return 1
        A.contact_sheet(groups, out, title=f'{a.sheet}: current textures (6 x, 3 x 3 tiles)')
        print('wrote', out)
        return 0
    if a.batches is not None:
        return make_batches(set(a.batches), entries, cat, spo) | (1 if errors else 0)
    stale = write_outputs(files, check=a.check)
    for p in stale:
        print(('stale: ' if a.check else 'wrote ') + os.path.relpath(p, A.ROOT))
    pub = [e for e in entries.values() if not e['spoiler']]
    print(f'{len(all_textures())} block PNGs: {len(pub)} texture assets '
          f'({sum(len(e["texture"]["files"]) for e in pub)} files), {len(res["covered"])} covered by other assets, '
          f'{len(entries) - len(pub)} spoiler texture assets '
          f'({sum(len(e["texture"]["files"]) for e in entries.values() if e["spoiler"])} files); '
          f'{len(errors)} errors' + ('' if stale or not a.check else '; up to date'))
    return 1 if errors or (a.check and stale) else 0


if __name__ == '__main__':
    sys.exit(main())
