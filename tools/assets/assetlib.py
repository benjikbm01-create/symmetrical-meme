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
    'kind': {'block', 'block_multiblock', 'item', 'armor', 'entity', 'vehicle', 'spacecraft', 'creature', 'boss'},
    'category': {'power_generation', 'energy_storage', 'oxygen_life_support', 'industrial', 'resource_extraction',
                 'manufacturing', 'agriculture_cooking', 'science', 'habitat_component', 'station_component',
                 'ship_interior', 'tools_weapons', 'armor', 'wildlife', 'bosses', 'vehicles', 'spacecraft', 'other'},
    'priority': {'high', 'medium', 'low'},
    'status': {'needs_new', 'needs_improvement', 'ok_reference'},
    'orientation': {'horizontal_facing', 'axis', 'none', 'entity_yaw'},
}
RENDERERS = {'baked_json', 'baked_json+BER', 'entity_renderer_generated_geometry', 'item_generated', 'armor_layer',
             'billboard_sprite'}
FORMATS = {'java_block_model', 'bbmodel_entity', 'bbmodel_block_animated', 'item_flat', 'armor_layers'}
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
    for k in RECOMMENDED:
        if k not in e:
            warns.append(tag + f'missing recommended key "{k}"')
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
    ``<!-- batch:shared:start scope=a,b -->`` belongs only to assets whose kind, category or id is in the scope."""
    return [(set(m.group(1).split(',')) if m.group(1) else None, m.group(2).strip()) for m in SHARED_RE.finditer(text)]


def shared_block(path, entries=None):
    """The parts of a spec document between the ``batch:shared`` markers (conventions every batch drawing on that
    document needs, e.g. the cockpit rules of the spacecraft specs), or ''. With ``entries``, a scoped block is kept
    only when one entry's kind, category or id is in its scope."""
    if not path or not os.path.exists(path):
        return ''
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    tags = None
    if entries is not None:
        tags = set()
        for e in entries:
            tags.update(x for x in (e.get('kind'), e.get('category'), e.get('id')) if x)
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
