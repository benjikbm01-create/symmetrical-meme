"""Shared code of the external-asset tools (docs/assets/INTEGRATION_GUIDE.md): paths, the manifest schema, registry ids,
spec sections, Blockbench project parsing and the vanilla 1.21.1 model rules. Python 3, no network, Pillow + stdlib.
"""
import base64
import glob
import io
import json
import math
import os
import re

ROOT = os.path.abspath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
RES = os.path.join(ROOT, 'src', 'main', 'resources')
ASSETS = os.path.join(RES, 'assets', 'starhaven')
JAVA = os.path.join(ROOT, 'src', 'main', 'java')
DOCS_ASSETS = os.path.join(ROOT, 'docs', 'assets')
SPOILER_ASSETS = os.path.join(ROOT, 'docs', 'spoilers', 'assets')
MANIFEST_OUT = os.path.join(DOCS_ASSETS, 'asset_manifest.json')
SPOILER_MANIFEST_OUT = os.path.join(SPOILER_ASSETS, 'asset_manifest_spoilers.json')
EXTERNAL_REGISTRY = os.path.join(ROOT, 'art_src', 'external_assets.json')

SPOILER_BANNER = ('# SPOILERS — hand to the asset author without reading\n\n'
                  '> This bundle contains Stage 7 secrets (equipment, guardians, rewards). The player asked not to see '
                  'them before playing.\n\n')

# ------------------------------------------------------------------------------------------------ manifest schema

ENUMS = {
    'kind': {'block', 'block_multiblock', 'item', 'armor', 'entity', 'vehicle', 'spacecraft', 'creature', 'boss',
             'texture_block'},
    'category': {'power_generation', 'energy_storage', 'oxygen_life_support', 'industrial', 'resource_extraction',
                 'manufacturing', 'agriculture_cooking', 'science', 'habitat_component', 'station_component',
                 'ship_interior', 'tools_weapons', 'armor', 'wildlife', 'bosses', 'vehicles', 'spacecraft', 'other',
                 'terrain', 'ores', 'flora', 'building_blocks', 'ancient_ruins'},
    'priority': {'high', 'medium', 'low'},
    'status': {'needs_new', 'needs_improvement', 'ok_reference'},
    'orientation': {'horizontal_facing', 'axis', 'none', 'entity_yaw'},
}
RENDERERS = {'baked_json', 'baked_json+BER', 'entity_renderer_generated_geometry', 'item_generated', 'armor_layer',
             'billboard_sprite'}
FORMATS = {'java_block_model', 'bbmodel_entity', 'bbmodel_block_animated', 'item_flat', 'armor_layers', 'png_texture'}
# ---- block textures (kind texture_block, format png_texture; TECHNICAL_STANDARDS §4A)
TEXTURE_KIND, TEXTURE_FORMAT = 'texture_block', 'png_texture'
TEXTURE_CATEGORIES = ('terrain', 'ores', 'flora', 'building_blocks', 'ancient_ruins')
TEXTURE_ALPHA = {'opaque', 'cutout', 'translucent'}
TEXTURE_TILING = {'seamless', 'seamless_x', 'framed', 'single'}   # tiles every way / only side by side (a side with a
#                                    top band) / tiles as a framed panel / one-off sprite or state face
TEXTURE_COVERAGE = {'dominant', 'common', 'accent', 'rare', 'structure', 'interior'}
BATCH_RE = re.compile(r'^s?t\d\d[a-z]?_[a-z0-9_]+$')   # texture batches: t01_moon, t12a_ores_sol, st01_… (spoilers)
TEXTURE_RECOMMENDED = ['texture', 'direction', 'limitations', 'transparent', 'emissive', 'orientation']
ANIM_CLASSES = {'static', 'continuous', 'powered', 'processing', 'interaction', 'level', 'environment', 'entity'}
STATE_TYPES = {'rotate', 'translate', 'scale', 'uv', 'emissive', 'visibility'}
KEYFRAMED = {'rotate', 'translate', 'scale'}       # state types delivered as Blockbench animations
REQUIRED = ['id', 'name', 'kind', 'category', 'priority', 'status', 'spoiler', 'purpose', 'current', 'deliver',
            'spec_doc']
RECOMMENDED = ['size', 'orientation', 'collision', 'selection', 'components', 'io', 'transparent', 'emissive',
               'texture', 'animation', 'limitations', 'direction']
AXES = ('x', 'y', 'z')
# where a state's driving value comes from on a client: synced already, computed on every client, or missing (code gap)
SYNC_VALUES = {'yes', 'client', 'no'}
ID_RE = re.compile(r'^starhaven:[a-z0-9_]+$')
NAME_RE = re.compile(r'^[a-z0-9_]+$')

# entity sheet limits per kind (largest sheet of that class in the project today, see TECHNICAL_STANDARDS §4)
MAX_SHEET = {'creature': (256, 256), 'boss': (256, 256), 'entity': (256, 256), 'vehicle': (256, 256),
             'spacecraft': (1024, 1024)}
# cube budgets (TECHNICAL_STANDARDS §9): (recommended, hard limit)
CUBE_BUDGET = {'block': (64, 128), 'block_multiblock': (64, 128), 'item': (64, 96), 'creature': (40, 64),
               'entity': (40, 64), 'boss': (48, 96), 'vehicle': (120, 160), 'spacecraft': (140, 200),
               'armor': (0, 0), 'ber_part': (32, 64)}


def state_types(s):
    """The type(s) of an animation state as a list: ``"rotate"`` or ``["rotate", "emissive"]`` (a state may combine)."""
    t = s.get('type')
    if isinstance(t, list):
        return [str(x) for x in t]
    return [str(t)] if t else []


def is_point(p):
    """True for [x, y, z] numbers."""
    return isinstance(p, list) and len(p) == 3 and all(isinstance(v, (int, float)) and not isinstance(v, bool)
                                                       for v in p)


def validate_entry(e, where=''):
    """Schema check of one manifest entry. Returns (errors, warnings), each a list of strings."""
    errs, warns = [], []
    tag = f'{where}{e.get("id", "<no id>")}: '
    if not isinstance(e, dict):
        return [where + 'entry is not an object'], []
    for k in REQUIRED:
        if k not in e:
            errs.append(tag + f'missing required key "{k}"')
    is_tex = e.get('kind') == TEXTURE_KIND
    for k in (TEXTURE_RECOMMENDED if is_tex else RECOMMENDED):
        if k not in e:
            warns.append(tag + f'missing recommended key "{k}"')
    if is_tex or (e.get('deliver') or {}).get('format') == TEXTURE_FORMAT:
        e1, w1 = validate_texture_entry(e, tag)
        errs += e1
        warns += w1
    if 'id' in e and not ID_RE.match(str(e['id'])):
        errs.append(tag + 'id must be "starhaven:<lowercase_snake_case>"')
    for k, allowed in ENUMS.items():
        if k in e and e[k] not in allowed:
            errs.append(tag + f'{k} "{e[k]}" is not one of {sorted(allowed)}')
    if 'spoiler' in e and not isinstance(e['spoiler'], bool):
        errs.append(tag + 'spoiler must be true or false')
    cur = e.get('current')
    if cur is not None:
        if not isinstance(cur, dict):
            errs.append(tag + 'current must be an object')
        else:
            if cur.get('renderer') and cur['renderer'] not in RENDERERS:
                warns.append(tag + f'current.renderer "{cur["renderer"]}" is not one of {sorted(RENDERERS)}')
            for k in ('models', 'textures', 'java'):
                if k in cur and not isinstance(cur[k], list):
                    errs.append(tag + f'current.{k} must be a list')
    dl = e.get('deliver')
    if dl is not None:
        if not isinstance(dl, dict):
            errs.append(tag + 'deliver must be an object')
        else:
            if dl.get('format') not in FORMATS:
                errs.append(tag + f'deliver.format "{dl.get("format")}" is not one of {sorted(FORMATS)}')
            if dl.get('with') is not None and not ID_RE.match(str(dl.get('with'))):
                errs.append(tag + f'deliver.with "{dl.get("with")}" must be the id of the asset it is delivered with')
            if not isinstance(dl.get('files', []), list) or (not dl.get('files') and e.get('status') != 'ok_reference'
                                                              and not dl.get('with')):
                warns.append(tag + 'deliver.files should list the delivery file names')
            for key in ('files', 'optional'):
                for f in dl.get(key) or []:
                    if not isinstance(f, str) or ' ' in f or f.startswith(('incoming/', '/')):
                        errs.append(tag + f'deliver.{key} "{f}" must be a plain path <id>/<file> relative to the batch '
                                          f'folder (optional files go in deliver.optional)')
            if dl.get('optional') is not None and not isinstance(dl.get('optional'), list):
                errs.append(tag + 'deliver.optional must be a list of file paths')
            if dl.get('uv') not in (None, 'box', 'per_face'):
                errs.append(tag + f'deliver.uv "{dl.get("uv")}" must be "box" or "per_face"')
    size = e.get('size')
    if isinstance(size, dict):
        for k in ('blocks', 'pixels'):
            v = size.get(k)
            if v is not None and (not isinstance(v, list) or len(v) != 3 or not all(isinstance(x, (int, float)) for x in v)):
                errs.append(tag + f'size.{k} must be [x, y, z] numbers')
    tex = e.get('texture')
    if isinstance(tex, dict) and 'max_sheet' in tex:
        ms = tex['max_sheet']
        if not (isinstance(ms, list) and len(ms) == 2 and all(isinstance(x, int) and x > 0 and x & (x - 1) == 0 for x in ms)):
            errs.append(tag + 'texture.max_sheet must be [w, h] powers of two')
    anim = e.get('animation')
    if isinstance(anim, dict):
        for c in anim.get('classes', []):
            if c not in ANIM_CLASSES:
                errs.append(tag + f'animation class "{c}" is not one of {sorted(ANIM_CLASSES)}')
        names = set()
        for s in anim.get('states', []):
            if not isinstance(s, dict):
                errs.append(tag + 'animation.states entries must be objects')
                continue
            n = s.get('name')
            if not n or not NAME_RE.match(str(n)):
                errs.append(tag + f'animation state name "{n}" must be lowercase snake_case')
            elif n in names:
                errs.append(tag + f'animation state "{n}" listed twice')
            names.add(n)
            types = state_types(s)
            if not types or any(t not in STATE_TYPES for t in types):
                errs.append(tag + f'state "{n}": type {s.get("type")!r} must be one of {sorted(STATE_TYPES)} '
                                  f'or a list of them')
            groups = s.get('groups', []) or []
            for g in groups:
                if not NAME_RE.match(str(g)):
                    errs.append(tag + f'state "{n}": group "{g}" must be lowercase snake_case')
            if s.get('synced') is not None and s.get('synced') not in SYNC_VALUES:
                errs.append(tag + f'state "{n}": synced {s.get("synced")!r} must be one of {sorted(SYNC_VALUES)}')
            if s.get('synced') == 'no' and not s.get('sync_gap'):
                warns.append(tag + f'state "{n}": synced "no" should say what is missing in "sync_gap"')
            for ly in s.get('layers', []) or []:
                if not NAME_RE.match(str(ly)):
                    errs.append(tag + f'state "{n}": layer "{ly}" must be a snake_case texture name')
            ax = s.get('axis')
            if ax is not None and not (ax and all(a in AXES for a in (ax if isinstance(ax, list) else [ax]))):
                warns.append(tag + f'state "{n}": axis {ax!r} must be x, y, z or a list of them')
            p = s.get('pivot')
            if p is not None and not is_point(p):
                if not (isinstance(p, list) and p and all(is_point(q) for q in p)):
                    errs.append(tag + f'state "{n}": pivot must be [x, y, z] or a list of [x, y, z] (one per group)')
                elif len(p) != len(groups):
                    errs.append(tag + f'state "{n}": {len(p)} pivots for {len(groups)} groups (one per group, '
                                      f'same order)')
    elif anim is not None:
        errs.append(tag + 'animation must be an object')
    for key in ('spec_doc', 'anim_doc'):
        sd = e.get(key)
        if isinstance(sd, str) and e.get('id') and not sd.endswith('#' + e['id']):
            warns.append(tag + f'{key} "{sd}" should end with "#{e["id"]}"')
        elif key == 'anim_doc' and sd is not None and not isinstance(sd, str):
            errs.append(tag + 'anim_doc must be a "docs/...md#<id>" string (leave it out for static assets)')
    return errs, warns


def texture_specs(e):
    """{delivered file name: spec} of a texture_block entry (``texture.files``), or {}."""
    tex = e.get('texture') if isinstance(e.get('texture'), dict) else {}
    files = tex.get('files')
    return files if isinstance(files, dict) else {}


def validate_texture_entry(e, tag):
    """Schema rules of a block-texture asset (kind ``texture_block``, format ``png_texture``): ``world`` and ``batch``,
    ``texture.files`` = one spec per delivered PNG (size, alpha, frames/frametime, faces, tiling) matching
    ``deliver.files`` one for one (+ a ``.png.mcmeta`` for every animated file)."""
    errs, warns = [], []
    if e.get('kind') != TEXTURE_KIND:
        errs.append(tag + f'format {TEXTURE_FORMAT} is only for kind {TEXTURE_KIND}')
    if (e.get('deliver') or {}).get('format') not in (None, TEXTURE_FORMAT):
        errs.append(tag + f'kind {TEXTURE_KIND} is delivered as {TEXTURE_FORMAT}')
    if e.get('category') not in TEXTURE_CATEGORIES:
        errs.append(tag + f'category of a block texture must be one of {list(TEXTURE_CATEGORIES)}')
    if not NAME_RE.match(str(e.get('world', ''))):
        errs.append(tag + 'texture assets need "world" (snake_case world/system key of the spec\'s shared block)')
    if not BATCH_RE.match(str(e.get('batch', ''))):
        errs.append(tag + 'texture assets need "batch" (t<NN>[a-z]_<name>, spoilers st<NN>_<name>)')
    elif e.get('spoiler') and not str(e['batch']).startswith('st'):
        errs.append(tag + 'spoiler texture batches are named st<NN>_…')
    elif not e.get('spoiler') and str(e['batch']).startswith('st'):
        errs.append(tag + 'st<NN> batches are spoiler batches')
    specs = texture_specs(e)
    if not specs:
        errs.append(tag + 'texture.files must map every delivered PNG to its spec')
    name = id_path(str(e.get('id', '')))
    files = [f for f in ((e.get('deliver') or {}).get('files') or []) if isinstance(f, str)]
    pngs = [f.split('/')[-1] for f in files if f.endswith('.png')]
    for f in files:
        if not f.startswith(name + '/'):
            errs.append(tag + f'deliver.files "{f}" must sit in the asset folder "{name}/"')
    for n in pngs:
        if n not in specs:
            errs.append(tag + f'{n}: delivered but has no spec in texture.files')
    for n, s in specs.items():
        w = f'{tag}texture.files["{n}"]: '
        if n not in pngs:
            errs.append(w + 'not in deliver.files')
        if not isinstance(s, dict):
            errs.append(w + 'must be an object')
            continue
        size = s.get('size')
        if not (isinstance(size, list) and len(size) == 2 and all(isinstance(x, int) and x > 0 for x in size)):
            errs.append(w + 'size must be [w, h] (one frame)')
        elif size[0] % 16 or size[1] % 16 or not (is_pow2(size[0]) and is_pow2(size[1])):
            errs.append(w + f'size {size}: block textures are 16 x 16 or a larger power of two')
        if s.get('alpha') not in TEXTURE_ALPHA:
            errs.append(w + f'alpha {s.get("alpha")!r} must be one of {sorted(TEXTURE_ALPHA)}')
        if s.get('tiling') not in TEXTURE_TILING:
            errs.append(w + f'tiling {s.get("tiling")!r} must be one of {sorted(TEXTURE_TILING)}')
        fr = s.get('frames', 1)
        if not isinstance(fr, int) or fr < 1:
            errs.append(w + 'frames must be an integer >= 1')
        elif fr > 1:
            ft = s.get('frametime')
            if not isinstance(ft, int) or ft < 1:
                errs.append(w + 'an animated texture needs frametime (ticks per frame, >= 1)')
            if f'{name}/{n}.mcmeta' not in files:
                errs.append(w + f'animated: deliver.files must list {name}/{n}.mcmeta')
        if not isinstance(s.get('faces'), list) or not s.get('faces'):
            warns.append(w + 'faces should say where the texture is shown (e.g. ["up"], ["sides"], ["cross"])')
    return errs, warns


def load_fragments(directory):
    """[(fragment path, [entries])] for every *.json in ``directory`` (sorted)."""
    out = []
    for path in sorted(glob.glob(os.path.join(directory, '*.json'))):
        with open(path, encoding='utf-8') as fh:
            data = json.load(fh)
        assets = data.get('assets') if isinstance(data, dict) else data
        out.append((path, assets if isinstance(assets, list) else []))
    return out


def load_manifest(spoilers=False):
    """{id: entry} from the merged manifest(s); falls back to the fragments if the merged file is missing."""
    entries = {}
    sources = [(MANIFEST_OUT, os.path.join(DOCS_ASSETS, 'manifest'))]
    if spoilers:
        sources.append((SPOILER_MANIFEST_OUT, os.path.join(SPOILER_ASSETS, 'manifest')))
    for merged, frag_dir in sources:
        if os.path.exists(merged):
            with open(merged, encoding='utf-8') as fh:
                for e in json.load(fh).get('assets', []):
                    entries.setdefault(e.get('id'), e)
        else:
            for _, assets in load_fragments(frag_dir):
                for e in assets:
                    if isinstance(e, dict):
                        entries.setdefault(e.get('id'), e)
    return entries


# ------------------------------------------------------------------------------------------------ registry ids

def _main_checkout(root):
    marker = os.sep + os.path.join('.claude', 'worktrees') + os.sep
    return root.split(marker)[0] if marker in root else None


def registry_ids(explicit=None):
    """(set of 'starhaven:<path>' ids, description of the source).

    Order: an explicit registry-ids.txt; build/gametest/registry-ids.txt (written by runGametest) in this checkout; the
    same file in the main checkout when run from a git worktree; else a scan of the sources (translation keys,
    blockstates, item models, entity/creature textures and Java ``Starhaven.id("...")`` registrations).
    """
    candidates = []
    if explicit:
        candidates.append(explicit)
    candidates.append(os.path.join(ROOT, 'build', 'gametest', 'registry-ids.txt'))
    main = _main_checkout(ROOT)
    if main:
        candidates.append(os.path.join(main, 'build', 'gametest', 'registry-ids.txt'))
    for c in candidates:
        if c and os.path.exists(c):
            ids = set()
            with open(c, encoding='utf-8') as fh:
                for line in fh:
                    parts = line.split()
                    if len(parts) == 2:
                        ids.add('starhaven:' + parts[1])
            return ids | armor_material_ids(), \
                f'{os.path.relpath(c, ROOT) if c.startswith(ROOT) else c} (written by runGametest) + armour materials'
    if explicit:
        raise FileNotFoundError(explicit)
    ids = set()
    lang = os.path.join(ASSETS, 'lang', 'en_us.json')
    if os.path.exists(lang):
        with open(lang, encoding='utf-8') as fh:
            for key in json.load(fh):
                p = key.split('.')
                if len(p) == 3 and p[1] == 'starhaven' and p[0] in ('block', 'item', 'entity'):
                    ids.add('starhaven:' + p[2])
    for f in glob.glob(os.path.join(ASSETS, 'blockstates', '*.json')) + glob.glob(os.path.join(ASSETS, 'models', 'item', '*.json')):
        ids.add('starhaven:' + os.path.splitext(os.path.basename(f))[0])
    pat = re.compile(r'(?:BuiltInRegistries|Registries)\.(?:BLOCK|ITEM|ENTITY_TYPE)[^;]*?Starhaven\.id\("([a-z0-9_]+)"\)')
    for f in glob.glob(os.path.join(JAVA, '**', '*.java'), recursive=True):
        with open(f, encoding='utf-8') as fh:
            for m in pat.finditer(fh.read()):
                ids.add('starhaven:' + m.group(1))
    return ids | armor_material_ids(), ('source scan (no registry-ids.txt found: translation keys, blockstates, item '
                                       'models, Java registrations, armour materials)')


def armor_material_ids():
    """Armour material ids (registry ``minecraft:armor_material``, not listed in registry-ids.txt): every material
    has its layer textures at ``textures/models/armor/<material>_layer_<1|2>.png`` (vanilla's lookup)."""
    out = set()
    for f in glob.glob(os.path.join(ASSETS, 'textures', 'models', 'armor', '*_layer_[12].png')):
        out.add('starhaven:' + re.sub(r'_layer_[12]\.png$', '', os.path.basename(f)))
    return out


# ------------------------------------------------------------------------------------------------ spec sections

HEADING = re.compile(r'^(#{1,6})\s')


HEADING_IDS = re.compile(r'^###\s+((?:starhaven:[a-z0-9_]+)(?:\s*[,·&/]\s*starhaven:[a-z0-9_]+)*)')


def heading_ids(line):
    """Ids a ``###`` heading opens a section for: ``### starhaven:a`` or a shared ``### starhaven:a · starhaven:b``."""
    m = HEADING_IDS.match(line)
    return re.findall(r'starhaven:[a-z0-9_]+', m.group(1)) if m else []


def spec_section(text, asset_id):
    """The markdown section whose ``###`` heading names ``asset_id`` (alone or in a shared heading such as
    ``### starhaven:skylark · starhaven:kestrel``), up to the next heading of level 1-3, or None."""
    lines = text.splitlines()
    start = None
    for i, line in enumerate(lines):
        if start is None:
            if asset_id in heading_ids(line):
                start = i
        else:
            m = HEADING.match(line)
            if m and len(m.group(1)) <= 3:
                return _clean('\n'.join(lines[start:i]))
    if start is None:
        return None
    return _clean('\n'.join(lines[start:]))


ANCHOR_LINE = re.compile(r'^<a id="[^"]*"></a>\s*$', re.M)


def _clean(section):
    """A cut section without the HTML anchor lines of the next section and without trailing blank lines."""
    return ANCHOR_LINE.sub('', section).rstrip() + '\n'


SHARED_START, SHARED_END = '<!-- batch:shared:start', '<!-- batch:shared:end -->'
SHARED_RE = re.compile(r'<!-- batch:shared:start(?:\s+scope=([\w,\-:]+))?\s*-->(.*?)<!-- batch:shared:end -->', re.S)


def shared_blocks(text):
    """[(scope set or None, block text)] of every ``batch:shared`` block in a document. A block marked
    ``<!-- batch:shared:start scope=a,b -->`` belongs only to assets whose kind, category or id is in the scope
    (block textures also match ``world_<world>`` and their batch name)."""
    return [(set(m.group(1).split(',')) if m.group(1) else None, m.group(2).strip()) for m in SHARED_RE.finditer(text)]


def shared_block(path, entries=None):
    """The parts of a spec document between the ``batch:shared`` markers (conventions every batch drawing on that
    document needs, e.g. the cockpit rules of the spacecraft specs), or ''. With ``entries``, a scoped block is kept
    only when one entry's kind, category, id, ``world_<world>`` or batch is in its scope."""
    if not path or not os.path.exists(path):
        return ''
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    tags = None
    if entries is not None:
        tags = set()
        for e in entries:
            tags.update(x for x in (e.get('kind'), e.get('category'), e.get('id')) if x)
            for wk in ('world', 'host_world'):       # block textures: the world's palette block (scope=world_<w>);
                if e.get(wk):                        # an ore also brings its host world's
                    tags.add('world_' + str(e[wk]))
            if e.get('batch'):
                tags.add(str(e['batch']))
    parts = [body for scope, body in shared_blocks(text) if scope is None or tags is None or scope & tags]
    return '\n\n'.join(parts)


def doc_path(ref):
    """Absolute path of a ``spec_doc``/``anim_doc`` reference (``docs/assets/X.md#starhaven:id``)."""
    return os.path.join(ROOT, ref.split('#')[0]) if isinstance(ref, str) and ref else None


def anim_section(entry):
    """(doc path, section) of an entry's ``anim_doc`` (the animation spec), or (None, None)."""
    ref = (entry or {}).get('anim_doc')
    path = doc_path(ref)
    if not path or not os.path.exists(path):
        return None, None
    with open(path, encoding='utf-8') as fh:
        sec = spec_section(fh.read(), entry['id'])
    return (path, sec) if sec else (None, None)


def find_spec(asset_id, entry=None, spoilers=False, spec_dirs=None):
    """(doc path, section text) for an asset: its spec_doc first, then every spec doc in the asset folders."""
    docs = []
    if entry and isinstance(entry.get('spec_doc'), str):
        docs.append(os.path.join(ROOT, entry['spec_doc'].split('#')[0]))
    dirs = list(spec_dirs or [DOCS_ASSETS])
    if spoilers and not spec_dirs:
        dirs.append(SPOILER_ASSETS)
    for d in dirs:
        docs += sorted(glob.glob(os.path.join(d, '*.md')))
    seen = set()
    for d in docs:
        d = os.path.normpath(d)
        if d in seen or not os.path.exists(d):
            continue
        seen.add(d)
        if not spoilers and os.path.normpath(SPOILER_ASSETS) in d:
            continue
        with open(d, encoding='utf-8') as fh:
            sec = spec_section(fh.read(), asset_id)
        if sec:
            return d, sec
    return None, None


# ------------------------------------------------------------------------------------------------ Blockbench projects

FACES = ('north', 'east', 'south', 'west', 'up', 'down')
LEGAL_ANGLES = (0.0, 22.5, -22.5, 45.0, -45.0)
CENTERED_FORMATS = {'modded_entity', 'free', 'bedrock', 'bedrock_old', 'optifine_entity', 'skin', 'animated_entity_model'}


class Group:
    def __init__(self, d, parent=None):
        self.uuid = d.get('uuid')
        self.name = d.get('name', 'group')
        self.origin = [float(v) for v in d.get('origin', [0, 0, 0])]
        self.rotation = [float(v) for v in d.get('rotation', [0, 0, 0])]
        self.export = d.get('export', True)
        self.visibility = d.get('visibility', True)
        self.mirror_uv = bool(d.get('mirror_uv', False))
        self.parent = parent
        self.groups = []      # child Groups in order
        self.cubes = []       # element dicts (cubes) in order
        self.locators = []    # element dicts (locators / null objects)

    def walk(self):
        yield self
        for g in self.groups:
            yield from g.walk()

    def all_cubes(self):
        for g in self.walk():
            yield from g.cubes

    def path(self):
        p, g = [], self
        while g:
            p.append(g.name)
            g = g.parent
        return list(reversed(p))


class Texture:
    def __init__(self, d, index, project_res):
        self.index = index
        self.uuid = d.get('uuid')
        self.name = d.get('name') or f'texture_{index}'
        self.image = None
        self.error = None
        src = d.get('source') or ''
        if src.startswith('data:image'):
            try:
                from PIL import Image
                self.image = Image.open(io.BytesIO(base64.b64decode(src.split(',', 1)[1]))).convert('RGBA')
            except Exception as ex:   # noqa: BLE001 - reported to the user
                self.error = f'cannot decode embedded image: {ex}'
        else:
            self.error = 'texture is not embedded in the .bbmodel (save with "embed textures"; external path: ' \
                         f'{d.get("path") or d.get("relative_path") or "none"})'
        self.width = self.image.width if self.image else int(d.get('width', project_res[0]) or project_res[0])
        self.height = self.image.height if self.image else int(d.get('height', project_res[1]) or project_res[1])
        # UV space of faces using this texture (Blockbench 4.9+ per-texture UV size, else the project resolution)
        self.uv_size = (float(d.get('uv_width') or project_res[0]), float(d.get('uv_height') or project_res[1]))
        self.particle = bool(d.get('particle', False))
        self.frame_time = d.get('frame_time')

    @property
    def stem(self):
        return os.path.splitext(os.path.basename(self.name))[0]


class BBModel:
    """A Blockbench project (.bbmodel, format 4.x and the 4.10+/5.x variant with a top-level ``groups`` list)."""

    def __init__(self, path):
        self.path = path
        with open(path, encoding='utf-8') as fh:
            self.data = json.load(fh)
        meta = self.data.get('meta', {})
        self.format = meta.get('model_format', 'free')
        self.format_version = str(meta.get('format_version', '?'))
        self.box_uv_default = bool(meta.get('box_uv', False))
        res = self.data.get('resolution', {})
        self.res = (int(res.get('width', 16)), int(res.get('height', 16)))
        self.centered = self.format in CENTERED_FORMATS
        self.elements = {e.get('uuid'): e for e in self.data.get('elements', [])}
        self.textures = [Texture(t, i, self.res) for i, t in enumerate(self.data.get('textures', []))]
        self.display = self.data.get('display')
        gdefs = self.data.get('groups')
        self.group_defs = {g['uuid']: g for g in gdefs} if isinstance(gdefs, list) else {}
        self.root = Group({'name': '<root>', 'uuid': None})
        self.loose_cubes = []
        self._parse(self.data.get('outliner', []), self.root)
        self.animations = self.data.get('animations', []) or []

    def _parse(self, items, parent):
        for it in items:
            if isinstance(it, str):
                el = self.elements.get(it)
                if el is None:
                    continue
                typ = el.get('type', 'cube')
                if typ in ('locator', 'null_object'):
                    parent.locators.append(el)
                else:
                    parent.cubes.append(el)
                    if parent is self.root:
                        self.loose_cubes.append(el)
            elif isinstance(it, dict):
                d = dict(self.group_defs.get(it.get('uuid'), {}))
                d.update({k: v for k, v in it.items() if k != 'children'})
                g = Group(d, parent if parent is not self.root else None)
                parent.groups.append(g)
                self._parse(it.get('children', []), g)

    def groups(self):
        for g in self.root.groups:
            yield from g.walk()

    def group_by_uuid(self, uuid):
        for g in self.groups():
            if g.uuid == uuid:
                return g
        return None

    def cube_box_uv(self, el):
        return bool(el.get('box_uv', self.box_uv_default))

    def texture_of(self, ref):
        """Texture for a face's ``texture`` field (index, uuid or None)."""
        if ref is None or ref is False:
            return None
        if isinstance(ref, int) and 0 <= ref < len(self.textures):
            return self.textures[ref]
        for t in self.textures:
            if t.uuid == ref:
                return t
        if isinstance(ref, str) and ref.isdigit() and int(ref) < len(self.textures):
            return self.textures[int(ref)]
        return None

    def block_offset(self):
        """Offset from project coordinates to JSON block space (0..16): +8 on x and z for centred-grid formats."""
        return (8.0, 0.0, 8.0) if self.centered else (0.0, 0.0, 0.0)


def num(v):
    """A keyframe value as a float (Blockbench stores strings); raises ValueError for Molang expressions."""
    if isinstance(v, (int, float)):
        return float(v)
    s = str(v).strip()
    if s == '':
        return 0.0
    return float(s)


def box_uv_footprint(el):
    """(u0, v0, u1, v1) texels covered by a box-UV cube (Java/vanilla layout: 2(d+w) by d+h)."""
    f, t = el['from'], el['to']
    w, h, d = (abs(t[i] - f[i]) for i in range(3))
    u, v = (el.get('uv_offset') or [0, 0])[:2]
    return u, v, u + 2 * (math.ceil(d) + math.ceil(w)), v + math.ceil(d) + math.ceil(h)


def is_pow2(n):
    return n > 0 and n & (n - 1) == 0


# ------------------------------------------------------------------------------------------------ multi-block cells

# vanilla FaceInfo vertex order per face: for each vertex (x, y, z) pick min (0) or max (1) of the cube
_FACE_VERTS = {
    'down': ((0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1)),
    'up': ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0)),
    'north': ((1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0)),
    'south': ((0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1)),
    'west': ((0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1)),
    'east': ((1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0)),
}
_FACE_AXIS = {'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1), 'west': (0, 0), 'east': (0, 1)}


def cell_index(c, size):
    """Multi-block cell index of cell (x, y, z) in a machine of ``size`` blocks: x + sx·z + sx·sz·y (MachineForms)."""
    return c[0] + size[0] * c[2] + size[0] * size[2] * c[1]


def _face_uv_at(lo, hi, fn, fc, point):
    """UV (u, v) of face ``fn`` of the cube lo..hi at ``point`` on its plane, from the face's uv + rotation exactly as
    vanilla bakes it (vertex i takes UV corner (i + rotation/90) % 4 of (u1,v1) (u1,v2) (u2,v2) (u2,v1)); bilinear
    between the four corners (affine for a rectangle)."""
    u1, v1, u2, v2 = (float(x) for x in fc.get('uv', [0, 0, 0, 0]))
    corners = ((u1, v1), (u1, v2), (u2, v2), (u2, v1))
    r = int(fc.get('rotation', 0) or 0) // 90
    n = _FACE_AXIS[fn][0]
    a, b = [i for i in range(3) if i != n]
    uv_at = {}
    for i, sel in enumerate(_FACE_VERTS[fn]):
        uv_at[(sel[a], sel[b])] = corners[(i + r) % 4]
    s = 0.0 if hi[a] == lo[a] else (point[a] - lo[a]) / (hi[a] - lo[a])
    t = 0.0 if hi[b] == lo[b] else (point[b] - lo[b]) / (hi[b] - lo[b])
    out = []
    for k in range(2):
        p00, p10, p01, p11 = uv_at[(0, 0)][k], uv_at[(1, 0)][k], uv_at[(0, 1)][k], uv_at[(1, 1)][k]
        out.append(p00 * (1 - s) * (1 - t) + p10 * s * (1 - t) + p01 * (1 - s) * t + p11 * s * t)
    return out


def clip_element(el, off, lo_c, hi_c):
    """Copy of cube ``el`` (project coordinates, offset ``off`` to block space) clipped to the block-space box
    lo_c..hi_c, in block space, or None when nothing of it (with volume) is inside. Faces on a cut plane (inside the
    original cube) are dropped; every other face keeps exactly the texels it showed there (per-face UV cut
    proportionally, face rotation respected). Rotated cubes are never cut (see :func:`slice_cells`)."""
    f = [float(el['from'][i]) + off[i] for i in range(3)]
    t = [float(el['to'][i]) + off[i] for i in range(3)]
    lo = [min(f[i], t[i]) for i in range(3)]
    hi = [max(f[i], t[i]) for i in range(3)]
    nlo = [max(lo[i], lo_c[i]) for i in range(3)]
    nhi = [min(hi[i], hi_c[i]) for i in range(3)]
    for i in range(3):
        if nhi[i] < nlo[i] or (nhi[i] == nlo[i] and hi[i] > lo[i]):
            return None
    out = {k: v for k, v in el.items() if k not in ('from', 'to', 'faces', 'origin')}
    out['_src'] = el.get('_src', id(el))          # which delivered cube a piece came from (render hints)
    out['from'], out['to'] = nlo, nhi
    o = el.get('origin', [0, 0, 0])
    out['origin'] = [float(o[i]) + off[i] for i in range(3)]
    faces = {}
    for fn, fc in (el.get('faces') or {}).items():
        if fc is None:
            continue
        n, side = _FACE_AXIS[fn]
        plane = hi[n] if side else lo[n]
        nplane = nhi[n] if side else nlo[n]
        if nplane != plane:
            continue                     # a cut face, inside the original cube: never seen
        nf = dict(fc)
        if fc.get('uv') is not None and (nlo != lo or nhi != hi):
            r = int(fc.get('rotation', 0) or 0) // 90
            i0, i2 = (4 - r) % 4, (6 - r) % 4      # vertices that take UV corners 0 (u1, v1) and 2 (u2, v2)
            pts = []
            for i in (i0, i2):
                sel = _FACE_VERTS[fn][i]
                pts.append([nhi[k] if sel[k] else nlo[k] for k in range(3)])
            a = _face_uv_at(lo, hi, fn, fc, pts[0])
            b = _face_uv_at(lo, hi, fn, fc, pts[1])
            nf['uv'] = [round(a[0], 6), round(a[1], 6), round(b[0], 6), round(b[1], 6)]
        faces[fn] = nf
    out['faces'] = faces
    return out


def slice_cells(elements, off, size):
    """{cell index: [cube in block space, …]} of a whole multi-block model (``size`` blocks, cell (x, y, z) at block
    px 16x..16x+16): a cube crossing a cell border is cut (:func:`clip_element`); a rotated cube is kept whole in the
    cell holding its centre (rotations cannot be cut). Coordinates stay whole-machine block px; subtract 16·cell to
    get the cell model."""
    out = {}
    for el in elements:
        f = [float(el['from'][i]) + off[i] for i in range(3)]
        t = [float(el['to'][i]) + off[i] for i in range(3)]
        rotated = any(float(r) for r in el.get('rotation', [0, 0, 0]))
        if rotated:
            c = [min(size[i] - 1, max(0, int(((f[i] + t[i]) / 2) // 16))) for i in range(3)]
            whole = clip_element(el, off, [-1e9] * 3, [1e9] * 3)
            out.setdefault(cell_index(c, size), []).append(whole)
            continue
        for cy in range(size[1]):
            for cz in range(size[2]):
                for cx in range(size[0]):
                    c = (cx, cy, cz)
                    lo_c = [16 * c[i] for i in range(3)]
                    hi_c = [16 * c[i] + 16 for i in range(3)]
                    # cells at the machine's edge take what overhangs it (−16..0 or past the far side)
                    for i in range(3):
                        if c[i] == 0:
                            lo_c[i] = -1e9
                        if c[i] == size[i] - 1:
                            hi_c[i] = 1e9
                    piece = clip_element(el, off, lo_c, hi_c)
                    if piece is not None:
                        if any(piece['to'][i] == piece['from'][i] for i in range(3)):
                            # a flat cube on a cell border belongs to one cell only (the lower one)
                            flat = [i for i in range(3) if piece['to'][i] == piece['from'][i]]
                            if any(piece['from'][i] == lo_c[i] and c[i] > 0 for i in flat):
                                continue
                        out.setdefault(cell_index(c, size), []).append(piece)
    return out


def animated_group_names(bb, entry):
    """Names of the groups a block entity renderer moves: animated in the project or named by a keyframed state."""
    names = set()
    for anim in bb.animations:
        for key, ad in (anim.get('animators') or {}).items():
            g = bb.group_by_uuid(key)
            names.add(g.name if g else ad.get('name'))
    for s in ((entry or {}).get('animation') or {}).get('states') or []:
        if any(t in KEYFRAMED for t in state_types(s)):
            names.update(s.get('groups') or [])
    return names


def machine_blocks(entry):
    """``size.blocks`` of a manifest entry when it is a multi-block machine (more than one cell), else None."""
    b = ((entry or {}).get('size') or {}).get('blocks')
    if isinstance(b, list) and len(b) == 3 and all(isinstance(v, int) and v >= 1 for v in b) and b != [1, 1, 1]:
        return b
    return None


def scale_element(el, s, anchor):
    """Copy of a block-space cube scaled by ``s`` about ``anchor`` (compact forms); UVs and rotations unchanged."""
    out = dict(el)
    for k in ('from', 'to', 'origin'):
        if k in el:
            out[k] = [anchor[i] + (float(el[k][i]) - anchor[i]) * s for i in range(3)]
    return out


def snake(s):
    s = re.sub(r'[^0-9a-zA-Z]+', '_', s).strip('_')
    s = re.sub(r'([a-z0-9])([A-Z])', r'\1_\2', s)
    return s.lower()


def pascal(s):
    return ''.join(p.capitalize() for p in snake(s).split('_') if p)


def camel(s):
    p = pascal(s)
    return p[:1].lower() + p[1:]


def id_path(asset_id):
    return asset_id.split(':', 1)[1] if ':' in asset_id else asset_id


# ------------------------------------------------------------------------------------------------ vanilla JSON models

DISPLAY_SLOTS = {'thirdperson_righthand', 'thirdperson_lefthand', 'firstperson_righthand', 'firstperson_lefthand',
                 'gui', 'head', 'ground', 'fixed'}
MODEL_KEYS = {'parent', 'textures', 'elements', 'display', 'ambientocclusion', 'gui_light', 'render_type',
              'texture_size', 'credit', 'groups', 'overrides', 'loader'}
RENDER_HINTS = {8: 'translucent', 9: 'emissive', 10: 'emissive+translucent'}
# Blockbench group names the importer reads (TECHNICAL_STANDARDS §3, §11)
COLLISION_GROUPS = ('collision', 'collide')


def check_json_model(model, name, resolve_texture=None):
    """Vanilla 1.21.1 block/item model rules. ``resolve_texture(ref) -> bool`` checks namespaced texture paths."""
    errs, warns = [], []
    for k in model:
        if k not in MODEL_KEYS:
            warns.append(f'{name}: unknown top-level key "{k}" (ignored by the game)')
    if 'render_type' in model:
        warns.append(f'{name}: "render_type" is a NeoForge key; Fabric ignores it. The render layer is set in code '
                     f'(BlockRenderLayerMap) — we read it only as a hint')
    if 'loader' in model:
        errs.append(f'{name}: custom model loaders are not supported (vanilla JSON only)')
    tex = model.get('textures', {}) or {}

    def resolves(ref, depth=0):
        if depth > 8:
            return False
        if ref.startswith('#'):
            key = ref[1:]
            return key in tex and resolves(tex[key], depth + 1)
        return True

    for k, v in tex.items():
        if not isinstance(v, str):
            errs.append(f'{name}: texture "{k}" must be a string')
        elif not v.startswith('#'):
            if ':' not in v:
                warns.append(f'{name}: texture "{k}" = "{v}" has no namespace (resolves to minecraft:)')
            elif resolve_texture and v.startswith('starhaven:') and not resolve_texture(v):
                errs.append(f'{name}: texture "{k}" = "{v}" does not exist (neither delivered nor in the project)')
    els = model.get('elements', []) or []
    for i, e in enumerate(els):
        tag = f'{name}: element {i}' + (f' "{e["name"]}"' if e.get('name') else '')
        f, t = e.get('from'), e.get('to')
        if not (isinstance(f, list) and isinstance(t, list) and len(f) == 3 and len(t) == 3):
            errs.append(f'{tag}: from/to must be [x, y, z]')
            continue
        for v in f + t:
            if not -16 <= v <= 32:
                errs.append(f'{tag}: coordinate {v} outside -16..32')
                break
        if any(t[j] < f[j] for j in range(3)):
            errs.append(f'{tag}: "to" must not be smaller than "from"')
        if not e.get('faces'):
            errs.append(f'{tag}: no faces (vanilla refuses the whole model: "Expected between 1 and 6 unique faces")')
        rot = e.get('rotation')
        if rot:
            if rot.get('axis') not in ('x', 'y', 'z'):
                errs.append(f'{tag}: rotation axis must be x, y or z')
            if float(rot.get('angle', 0)) not in LEGAL_ANGLES:
                errs.append(f'{tag}: rotation angle {rot.get("angle")} not in 0, ±22.5, ±45')
            if not (isinstance(rot.get('origin'), list) and len(rot['origin']) == 3):
                errs.append(f'{tag}: rotation needs an origin [x, y, z]')
        faces = e.get('faces', {}) or {}
        if not faces:
            warns.append(f'{tag}: no faces')
        for fn, fc in faces.items():
            if fn not in FACES:
                errs.append(f'{tag}: unknown face "{fn}"')
                continue
            uv = fc.get('uv')
            if uv is not None and (len(uv) != 4 or any(not 0 <= x <= 16 for x in uv)):
                errs.append(f'{tag} {fn}: uv {uv} must be 4 numbers within 0..16')
            ref = fc.get('texture')
            if not isinstance(ref, str) or not resolves(ref):
                errs.append(f'{tag} {fn}: texture "{ref}" does not resolve to a texture variable')
            if 'cullface' in fc and fc['cullface'] not in FACES and fc['cullface'] != 'bottom':
                errs.append(f'{tag} {fn}: cullface "{fc["cullface"]}" invalid')
            if fc.get('rotation', 0) not in (0, 90, 180, 270):
                errs.append(f'{tag} {fn}: face rotation must be 0/90/180/270')
            ti = fc.get('tintindex')
            if ti is not None and ti not in RENDER_HINTS:
                warns.append(f'{tag} {fn}: tintindex {ti} — Starhaven machines use only 8 (translucent), 9 (emissive), '
                             f'10 (both); other values need a colour provider')
    disp = model.get('display') or {}
    for slot, tr in disp.items():
        if slot not in DISPLAY_SLOTS:
            errs.append(f'{name}: display slot "{slot}" unknown')
            continue
        for k in ('rotation', 'translation', 'scale'):
            v = tr.get(k)
            if v is not None and (not isinstance(v, list) or len(v) != 3):
                errs.append(f'{name}: display.{slot}.{k} must be [x, y, z]')
        if any(abs(x) > 80 for x in tr.get('translation', [0, 0, 0])):
            warns.append(f'{name}: display.{slot}.translation is clamped to ±80 by the game')
        if any(abs(x) > 4 for x in tr.get('scale', [1, 1, 1])):
            warns.append(f'{name}: display.{slot}.scale is clamped to 4 by the game')
    return errs, warns


def resource_png(ref, extra_dirs=()):
    """Path of the PNG for a namespaced texture ref (``starhaven:block/x``) in extra dirs or the project, or None."""
    ns, _, p = ref.partition(':')
    rel = os.path.join('assets', ns, 'textures', p + '.png')
    for d in list(extra_dirs) + [RES]:
        cand = os.path.join(d, rel)
        if os.path.exists(cand):
            return cand
    for d in extra_dirs:       # a delivery may hold textures flat: <batch>/<name>.png or <batch>/<id>/<name>.png
        for cand in glob.glob(os.path.join(d, '**', os.path.basename(p) + '.png'), recursive=True):
            return cand
    return None


# ------------------------------------------------------------------------------------------------ block textures

def _rgba(img):
    px = img.convert('RGBA')
    return list(px.get_flattened_data() if hasattr(px, 'get_flattened_data') else px.getdata())


def _lum(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def texture_metrics(img):
    """Numbers for one block texture (its first frame): colours, alpha classes, how noisy and how seamless it is.

    * ``colours`` — distinct opaque colours; ``clear``/``semi`` — fully clear / semi-transparent texels;
    * ``isolated`` — share of opaque texels whose colour differs from all their opaque neighbours (of four, wrapping): a hand-drawn
      texture keeps it low (texels sit in runs and clusters); scattered single-texel speckle (noise) drives it up;
    * ``contrast`` — standard deviation of luminance (0-255): busy terrain is high;
    * ``seam_x``/``seam_y`` — mean luminance step across the wrap edge (right column to left column, bottom row to top
      row) divided by the mean step between neighbours inside: about 1 tiles smoothly, above 2 shows a grid when the
      block is placed in a field; ``None`` for textures with clear texels (cut-out sprites do not tile).
    """
    w, full_h = img.size
    h = w if full_h > w and full_h % w == 0 else full_h          # first frame of an animated strip
    frame = img.convert('RGBA').crop((0, 0, w, h))
    data = _rgba(frame)

    def at(x, y):
        return data[(y % h) * w + (x % w)]
    opaque = [p for p in data if p[3] > 0]
    clear = sum(1 for p in data if p[3] == 0)
    semi = sum(1 for p in data if 0 < p[3] < 255)
    iso = 0
    for y in range(h):
        for x in range(w):
            p = at(x, y)
            if p[3] == 0:
                continue
            nb = [at(x + dx, y + dy) for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))]
            nb = [q for q in nb if q[3] > 0]               # a sprite's outline is not speckle: clear texels don't count
            if nb and all(q[:3] != p[:3] for q in nb):
                iso += 1
    lums = [_lum(p) for p in opaque] or [0]
    mean = sum(lums) / len(lums)
    contrast = (sum((v - mean) ** 2 for v in lums) / len(lums)) ** 0.5
    seam_x = seam_y = None
    if clear == 0 and w > 2 and h > 2:
        inner = [abs(_lum(at(x, y)) - _lum(at(x + 1, y))) for y in range(h) for x in range(w - 1)] + \
                [abs(_lum(at(x, y)) - _lum(at(x, y + 1))) for y in range(h - 1) for x in range(w)]
        base = max(sum(inner) / len(inner), 1.0)
        seam_x = round(sum(abs(_lum(at(w - 1, y)) - _lum(at(0, y))) for y in range(h)) / h / base, 2)
        seam_y = round(sum(abs(_lum(at(x, h - 1)) - _lum(at(x, 0))) for x in range(w)) / w / base, 2)
    return {'size': [w, full_h], 'colours': len(set(opaque)), 'clear': clear, 'semi': semi,
            'isolated': round(iso / max(len(opaque), 1), 2), 'contrast': round(contrast, 1),
            'seam_x': seam_x, 'seam_y': seam_y}


def luminance_correlation(a, b):
    """Pearson correlation of two same-size textures' luminance: about 1 = the same pattern in other colours."""
    if a.size != b.size:
        return 0.0
    la = [_lum(p) for p in _rgba(a)]
    lb = [_lum(p) for p in _rgba(b)]
    ma, mb = sum(la) / len(la), sum(lb) / len(lb)
    va = sum((x - ma) ** 2 for x in la) ** 0.5
    vb = sum((x - mb) ** 2 for x in lb) ** 0.5
    if va < 1e-6 or vb < 1e-6:
        return 0.0
    return sum((x - ma) * (y - mb) for x, y in zip(la, lb)) / (va * vb)


def contact_sheet(groups, out_path, title='', scale=6):
    """A labelled sheet of block textures, nearest-neighbour upscaled (no blur), for a batch brief or a review.

    ``groups`` = [(row label, [(texture label, image path, tile?)])]: each row shows its textures at ``scale`` x on a
    checkerboard (clear texels show the board) and, for every texture marked ``tile`` (a seamless terrain face), a
    3 x 3 repeat at half that scale, so a visible grid or a repeated blotch shows at a glance. Animated strips show
    frame 0 and "(n frames)". Written as RGB PNG (or JPEG by extension)."""
    from PIL import Image, ImageDraw, ImageFont
    font = ImageFont.load_default()
    pad, lab = 10, 22
    cell = 16 * scale
    rows = []
    for label, items in groups:
        cells = []
        for tl, path, tile in items:
            im = Image.open(path).convert('RGBA')
            w, h = im.size
            frames = h // w if h > w and h % w == 0 else 1
            frame = im.crop((0, 0, w, w if frames > 1 else h))
            k = max(1, cell // max(frame.size))
            big = frame.resize((frame.size[0] * k, frame.size[1] * k), Image.NEAREST)
            name = tl + (f' ({frames} fr)' if frames > 1 else '') + ('' if (w, h) == (16, 16) else f' {w}x{h}')
            cells.append((name, big))
            if tile and frames == 1:
                kt = max(1, k // 2)
                one = frame.resize((frame.size[0] * kt, frame.size[1] * kt), Image.NEAREST)
                rep = Image.new('RGBA', (one.size[0] * 3, one.size[1] * 3))
                for i in range(3):
                    for j in range(3):
                        rep.paste(one, (i * one.size[0], j * one.size[1]))
                cells.append(('3x3 tiled', rep))
        rows.append((label, cells))
    width = max([pad + sum(c[1].size[0] + pad for c in cells) for _, cells in rows] + [520])
    heights = [lab + max([c[1].size[1] for c in cells] + [cell]) + lab + 11 + pad for _, cells in rows]
    head = 30 if title else 0
    sheet = Image.new('RGBA', (width, head + sum(heights) + pad), (32, 34, 38, 255))
    d = ImageDraw.Draw(sheet)
    if title:
        d.text((pad, 10), title, fill=(255, 255, 255, 255), font=font)
    y = head
    for (label, cells), hh in zip(rows, heights):
        d.text((pad, y + 5), label, fill=(150, 220, 255, 255), font=font)
        x = pad
        for name, img in cells:
            board = Image.new('RGBA', img.size, (70, 70, 74, 255))
            bd = ImageDraw.Draw(board)
            step = max(4, scale * 2)
            for by in range(0, img.size[1], step):
                for bx in range(0, img.size[0], step):
                    if (bx // step + by // step) % 2:
                        bd.rectangle((bx, by, bx + step - 1, by + step - 1), fill=(96, 96, 100, 255))
            board.alpha_composite(img)
            sheet.paste(board, (x, y + lab))
            per = max(10, img.size[0] // 6)                 # ~6 px per character of the default font
            for li, k in enumerate(range(0, min(len(name), per * 2), per)):
                d.text((x, y + lab + img.size[1] + 4 + 11 * li), name[k:k + per], fill=(230, 230, 230, 255), font=font)
            x += img.size[0] + pad
        y += hh
    os.makedirs(os.path.dirname(os.path.abspath(out_path)), exist_ok=True)
    sheet.convert('RGB').save(out_path)
    return out_path
