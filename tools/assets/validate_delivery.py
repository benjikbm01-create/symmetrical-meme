#!/usr/bin/env python3
"""Validates an external asset delivery before anything is integrated (docs/assets/INTEGRATION_GUIDE.md, step 4).

    python3 tools/assets/validate_delivery.py incoming/<batch> [--format bbmodel_entity] [--id starhaven:x]

Checks every file of the batch folder against docs/assets/TECHNICAL_STANDARDS.md and the asset's manifest entry
(``incoming/<batch>/manifest.json`` if the author sent it back, else the project manifest; spoiler entries included):

* ``.bbmodel`` — parses; element kinds (cubes only, every entity cube inside a named group); for block targets the
  vanilla rules (bounds -16..32 after the grid offset, one rotation axis, angles 0/±22.5/±45, per-face UV, 16 texels per
  block) and for entity targets box UV with every box inside the sheet; embedded textures, sizes (power of two and the
  per-class maximum for entity sheets), UVs inside the texture, overlapping UV islands; the group names the spec's
  animation states need; animation names matching the spec states, numeric keyframes (no Molang), loop modes and
  lengths; cube budgets;
* ``.json`` block/item models — vanilla 1.21.1 schema rules and that every texture reference resolves (delivered
  or already in the project);
* ``.png`` — size rules (item 16x16, armour layers 64x32, block textures multiples of 16), pixel-art heuristics
  (colour count, semi-transparent pixels), snake_case names;
* block textures (format ``png_texture``, TECHNICAL_STANDARDS §4A) — each PNG against its spec in the entry's
  ``texture.files``: a known file name, the exact size (an animated strip of square frames needs its ``.png.mcmeta``
  with a valid frame time), the alpha class (opaque: no clear or semi-transparent texels; cut-out: no semi-transparent
  texels), speckle (noise), seams of tiling textures, colour count, and a warning when a file is identical to the
  current texture; the files of an asset that were not delivered are listed.

Writes ``<batch>/VALIDATION_REPORT.md`` and ``<batch>/validation.json`` and prints a summary. Exit 1 on errors.
"""
import argparse
import datetime
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402

FILE_RE = re.compile(r'^[a-z0-9_]+(\.[a-z0-9]+)+$')
REV_RE = re.compile(r'_r(\d+)$')
EMISSIVE_SUFFIXES = ('_on', '_emissive', '_glow', '_lights', '_strobe', '_thrust')
SOURCE_EXT = {'.psd', '.kra', '.ase', '.aseprite', '.xcf', '.md', '.txt'}


class Result:
    def __init__(self, path, asset):
        self.path, self.asset = path, asset
        self.errors, self.warnings, self.info = [], [], []

    def ok(self):
        return not self.errors

    def as_dict(self, root):
        return {'file': os.path.relpath(self.path, root), 'asset': self.asset, 'ok': self.ok(),
                'errors': self.errors, 'warnings': self.warnings, 'info': self.info}


def stem_of(path):
    s = os.path.splitext(os.path.basename(path))[0]
    return REV_RE.sub('', s)


def match_entry(path, batch, manifest):
    """The manifest entry a delivered file belongs to: its folder name, else the longest id path prefixing its name."""
    rel = os.path.relpath(path, batch).split(os.sep)
    names = {A.id_path(i): e for i, e in manifest.items() if i}
    for part in rel[:-1]:
        if REV_RE.sub('', part) in names:
            return names[REV_RE.sub('', part)]
    s = stem_of(path)
    best = None
    for n in names:
        if s == n or s.startswith(n + '_'):
            if best is None or len(n) > len(best):
                best = n
    return names.get(best) if best else None


def fmt_for(entry, bb, forced):
    if forced:
        return forced
    if entry and (entry.get('deliver') or {}).get('format'):
        return entry['deliver']['format']
    if bb is not None:
        if bb.format == 'java_block':
            return 'java_block_model'
        return 'bbmodel_entity' if bb.box_uv_default else 'bbmodel_block_animated'
    return None


def check_texture_image(img, name, res, fmt, entry, transparent_ok):
    kind = (entry or {}).get('kind', '')
    w, h = img.size
    if fmt == 'bbmodel_entity':
        if not (A.is_pow2(w) and A.is_pow2(h)):
            res.errors.append(f'texture {name}: {w}x{h} — entity sheets must be powers of two')
        ms = ((entry or {}).get('texture') or {}).get('max_sheet') or A.MAX_SHEET.get(kind, (256, 256))
        if w > ms[0] or h > ms[1]:
            res.errors.append(f'texture {name}: {w}x{h} exceeds the {ms[0]}x{ms[1]} maximum for this asset')
    elif fmt == 'item_flat':
        if (w, h) != (16, 16):
            res.errors.append(f'texture {name}: {w}x{h} — flat item icons are 16x16')
    elif fmt == 'armor_layers':
        if (w, h) != (64, 32):
            res.errors.append(f'texture {name}: {w}x{h} — armour layers are 64x32')
    else:
        if w % 16 or h % 16:
            res.errors.append(f'texture {name}: {w}x{h} — block textures are multiples of 16 (16 texels per block)')
        elif h > w and h % w == 0:
            res.info.append(f'texture {name}: {w}x{h} = {h // w}-frame animation strip (needs a .mcmeta)')
        elif not (A.is_pow2(w) and A.is_pow2(h)) or w > 256 or h > 256:
            res.errors.append(f'texture {name}: {w}x{h} — block pages are square powers of two up to 256 (64x64 '
                              f'is the machine standard)')
    px = img.convert('RGBA')
    data = list(px.get_flattened_data() if hasattr(px, 'get_flattened_data') else px.getdata())
    opaque = [p for p in data if p[3] > 0]
    semi = sum(1 for p in data if 0 < p[3] < 255)
    if semi and not transparent_ok:
        res.warnings.append(f'texture {name}: {semi} semi-transparent pixels — only glass/water/plasma may be '
                            f'translucent; everything else is fully opaque or fully clear (cutout)')
    cols = len({p for p in opaque})
    limit = 40 if w * h <= 256 else 128
    if cols > limit:
        res.warnings.append(f'texture {name}: {cols} distinct colours (project textures stay under {limit}) — '
                            f'check for noise, gradients or a photo source; use hand-placed ramps')


def check_bbmodel(path, entry, forced_fmt):
    res = Result(path, entry['id'] if entry else None)
    try:
        bb = A.BBModel(path)
    except (ValueError, KeyError, TypeError) as ex:
        res.errors.append(f'not a readable .bbmodel: {ex}')
        return res
    fmt = fmt_for(entry, bb, forced_fmt)
    res.info.append(f'Blockbench format "{bb.format}" (file version {bb.format_version}), target {fmt}, '
                    f'resolution {bb.res[0]}x{bb.res[1]}, box UV default {bb.box_uv_default}')
    block_like = fmt in ('java_block_model', 'bbmodel_block_animated')
    if fmt == 'java_block_model' and bb.format != 'java_block':
        res.warnings.append(f'static block/item models are best made in the "Java Block/Item" format (got "{bb.format}"); '
                            f'the importer shifts a centred grid by +8 on x and z')
    if fmt == 'bbmodel_entity' and bb.format == 'java_block':
        res.errors.append('entity models must use the "Modded Entity" (or Generic) format, not "Java Block/Item"')
    if fmt == 'bbmodel_block_animated' and bb.format == 'java_block':
        res.errors.append('animated block parts need the "Generic Model" (or Modded Entity) format — the Java '
                          'Block/Item format has no Animate tab')
    if not bb.textures:
        res.errors.append('no textures in the project')
    transparent_ok = bool((entry or {}).get('transparent'))
    for t in bb.textures:
        if t.error:
            res.errors.append(f'texture {t.name}: {t.error}')
            continue
        if not FILE_RE.match(os.path.basename(t.name).lower()) or t.name != t.name.lower():
            res.warnings.append(f'texture name "{t.name}" should be lowercase snake_case')
        check_texture_image(t.image, t.name, res, fmt, entry, transparent_ok or 'glass' in t.name)
        if (t.width, t.height) != (int(t.uv_size[0]), int(t.uv_size[1])) and fmt == 'bbmodel_entity':
            res.warnings.append(f'texture {t.name}: image {t.width}x{t.height} but UV size {t.uv_size} — box UV '
                                f'assumes they are equal')
    # ---- elements
    off = bb.block_offset()
    kinds = {}
    for el in bb.elements.values():
        kinds[el.get('type', 'cube')] = kinds.get(el.get('type', 'cube'), 0) + 1
    for k, n in kinds.items():
        if k not in ('cube', 'locator', 'null_object'):
            res.errors.append(f'{n} "{k}" element(s): only cubes (and locators) can be converted')
    collision = {id(c) for g in bb.root.groups if g.name.lower() in A.COLLISION_GROUPS for c in g.all_cubes()}
    if collision:
        res.info.append(f'{len(collision)} collision box(es) in the "collision" group (not rendered; we turn them into '
                        f'the collision/selection shape)')
    cubes = [el for el in bb.elements.values() if el.get('type', 'cube') == 'cube' and id(el) not in collision]
    hidden = [el for el in cubes if el.get('visibility') is False or el.get('export') is False]
    if hidden:
        res.warnings.append(f'{len(hidden)} hidden/non-exported cube(s) are skipped by the importer')
    if fmt == 'bbmodel_entity' and bb.loose_cubes:
        res.errors.append(f'{len(bb.loose_cubes)} cube(s) outside any group — every entity cube belongs to a named group '
                          f'(bone)')
    rects = {}
    per_face_in_entity = 0
    # a multi-block machine is modelled whole (size.blocks) and sliced per cell by the importer; the parts a block
    # entity renderer moves are drawn from the controller and may sweep outside the cells (rotor blades)
    cells = A.machine_blocks(entry) if block_like else None
    moving = set()
    if cells:
        anim_names = A.animated_group_names(bb, entry)
        moving = {id(c) for g in bb.root.groups if g.name in anim_names for c in g.all_cubes()}
    lo_ok = -16
    hi_ok = [16 * (cells or [1, 1, 1])[i] + 16 for i in range(3)]
    for el in cubes:
        name = el.get('name', '?')
        f, t = el.get('from', [0, 0, 0]), el.get('to', [0, 0, 0])
        rot = [float(v) for v in el.get('rotation', [0, 0, 0])]
        box = bb.cube_box_uv(el)
        if block_like:
            ff = [f[i] + off[i] for i in range(3)]
            tt = [t[i] + off[i] for i in range(3)]
            if id(el) in moving:
                pass
            elif cells and any(v < lo_ok or v > hi_ok[i % 3] for i, v in enumerate(ff + tt)):
                res.errors.append(f'cube "{name}": {ff}..{tt} (block space) leaves the machine frame -16..'
                                  f'{hi_ok} by more than one block')
            elif not cells and any(v < -16 or v > 32 for v in ff + tt):
                res.errors.append(f'cube "{name}": {ff}..{tt} (block space) leaves -16..32 — split the model into cells')
            nz = [r for r in rot if r != 0]
            if len(nz) > 1:
                res.errors.append(f'cube "{name}": rotated on {len(nz)} axes {rot} — block models allow one axis')
            if any(r not in A.LEGAL_ANGLES for r in nz):
                res.errors.append(f'cube "{name}": rotation {rot} — block models allow only 0, ±22.5, ±45 degrees')
            if box:
                res.errors.append(f'cube "{name}": box UV — block targets need per-face UV')
        else:
            if not box:
                per_face_in_entity += 1
            dims = [abs(t[i] - f[i]) for i in range(3)]
            if box and any(d != int(d) for d in dims if d != 0):
                res.warnings.append(f'cube "{name}": fractional size {dims} with box UV — texels will stretch')
            if box:
                u0, v0, u1, v1 = A.box_uv_footprint(el)
                tex = bb.textures[0] if bb.textures else None
                if tex and (u0 < 0 or v0 < 0 or u1 > tex.uv_size[0] or v1 > tex.uv_size[1]):
                    res.errors.append(f'cube "{name}": box UV {u0},{v0}..{u1},{v1} leaves the {tex.uv_size[0]:g}x'
                                      f'{tex.uv_size[1]:g} sheet')
        if not box:
            for fn, fc in (el.get('faces') or {}).items():
                if fc is None or fc.get('texture') is None or fc.get('texture') is False:
                    continue
                tex = bb.texture_of(fc.get('texture'))
                if tex is None:
                    res.errors.append(f'cube "{name}" face {fn}: texture reference {fc.get("texture")} does not exist')
                    continue
                uv = fc.get('uv', [0, 0, 0, 0])
                u0, u1 = sorted((uv[0], uv[2]))
                v0, v1 = sorted((uv[1], uv[3]))
                if u0 < 0 or v0 < 0 or u1 > tex.uv_size[0] or v1 > tex.uv_size[1]:
                    res.errors.append(f'cube "{name}" face {fn}: uv {uv} outside the texture ({tex.uv_size[0]:g}x'
                                      f'{tex.uv_size[1]:g})')
                if block_like:
                    axes = {'north': (0, 1), 'south': (0, 1), 'east': (2, 1), 'west': (2, 1), 'up': (0, 2), 'down': (0, 2)}[fn]
                    gw, gh = abs(t[axes[0]] - f[axes[0]]), abs(t[axes[1]] - f[axes[1]])
                    tw = (u1 - u0) * tex.width / tex.uv_size[0]
                    th = (v1 - v0) * tex.height / tex.uv_size[1]
                    if fc.get('rotation', 0) in (90, 270):
                        tw, th = th, tw
                    if gw >= 2 and gh >= 2 and (abs(tw - gw) > 0.51 or abs(th - gh) > 0.51):
                        res.warnings.append(f'cube "{name}" face {fn}: {tw:g}x{th:g} texels on a {gw:g}x{gh:g} px face '
                                            f'— keep 16 texels per block (1 texel per model pixel)')
                if u1 > u0 and v1 > v0:
                    rects.setdefault(tex.index, []).append(((u0, v0, u1, v1), f'{name}/{fn}'))
    if per_face_in_entity and ((entry or {}).get('deliver') or {}).get('uv') == 'per_face':
        res.info.append(f'{per_face_in_entity} cube(s) use per-face UV (allowed: the manifest says deliver.uv = per_face)')
    elif per_face_in_entity:
        res.errors.append(f'{per_face_in_entity} cube(s) use per-face UV — entity models need box UV (vanilla '
                          f'CubeListBuilder)')
    overlaps = 0
    example = None
    for lst in rects.values():
        for i in range(len(lst)):
            a, an = lst[i]
            for j in range(i + 1, len(lst)):
                b, bn = lst[j]
                if a == b:
                    continue          # the same island reused on purpose (identical faces share pixels)
                if a[0] < b[2] and b[0] < a[2] and a[1] < b[3] and b[1] < a[3]:
                    overlaps += 1
                    example = example or f'{an} and {bn}'
    if overlaps:
        res.warnings.append(f'{overlaps} partially overlapping UV pair(s), e.g. {example} — islands either match exactly '
                            f'(intentional reuse) or do not touch')
    # ---- budget
    kind = (entry or {}).get('kind', 'entity' if fmt == 'bbmodel_entity' else 'block')
    visible = [c for c in cubes if c not in hidden]
    faceless = [c for c in visible if not any(fc and fc.get('texture') is not None and fc.get('texture') is not False
                                              for fc in (c.get('faces') or {}).values())]
    if faceless:
        names = sorted({c.get('name', 'cube') for c in faceless})
        res.warnings.append(f'{len(faceless)} cube(s) with no textured face (invisible; the importer leaves them out): '
                            f'{", ".join(names[:5])}')
        visible = [c for c in visible if c not in faceless]
    rec, hard = A.CUBE_BUDGET.get(kind, (64, 128))
    if cells:
        # the budget holds per cell model, after slicing (moving parts are counted as renderer parts)
        static = [c for c in visible if id(c) not in moving]
        per_cell = A.slice_cells(static, off, cells)
        counts = {i: len(v) for i, v in sorted(per_cell.items())}
        res.info.append(f'multi-block {cells[0]}x{cells[1]}x{cells[2]}: {len(static)} still cubes sliced into cells '
                        f'{counts}; {len(visible) - len(static)} cubes in moving parts')
        for i, n in counts.items():
            if hard and n > hard:
                res.errors.append(f'cell {i}: {n} cubes after slicing — over the hard budget of {hard}')
            elif rec and n > rec:
                res.warnings.append(f'cell {i}: {n} cubes after slicing — over the recommended {rec}')
    elif hard and len(visible) > hard:
        res.errors.append(f'{len(visible)} cubes — over the hard budget of {hard} for a {kind}')
    elif rec and len(visible) > rec:
        res.warnings.append(f'{len(visible)} cubes — over the recommended {rec} for a {kind}')
    res.info.append(f'{len(visible)} cubes, {sum(1 for _ in bb.groups())} groups, {len(bb.animations)} animations, '
                    f'{len(bb.textures)} textures')
    # ---- groups
    names = {}
    for g in bb.groups():
        names.setdefault(g.name, []).append(g)
        if not A.NAME_RE.match(g.name):
            res.warnings.append(f'group "{g.name}" should be lowercase snake_case (it becomes a part/model name)')
    dup = [n for n, gs in names.items() if len(gs) > 1]
    if dup and fmt in ('bbmodel_entity', 'bbmodel_block_animated'):
        res.errors.append(f'duplicate group names {dup} — part names must be unique')
    states = ((entry or {}).get('animation') or {}).get('states') or []
    for s in states:
        for g in s.get('groups', []) or []:
            if g not in names:
                res.errors.append(f'state "{s.get("name")}" needs group "{g}" — not in the model')
    # ---- animations
    anims = {a.get('name'): a for a in bb.animations}
    for s in states:
        if any(t in A.KEYFRAMED for t in A.state_types(s)) and s.get('name') not in anims:
            res.errors.append(f'state "{s.get("name")}" ({s.get("type")}) needs an animation named "{s.get("name")}"')
    spec_names = {s.get('name') for s in states}
    for an, a in anims.items():
        if not A.NAME_RE.match(str(an)):
            res.errors.append(f'animation "{an}" must be lowercase snake_case (a gameplay state name)')
        if states and an not in spec_names:
            res.warnings.append(f'animation "{an}" is not a state in the spec ({sorted(spec_names)})')
        loop = a.get('loop', 'once')
        if loop not in ('loop', 'once', 'hold'):
            res.errors.append(f'animation "{an}": loop mode "{loop}" — use loop, once or hold')
        length = float(a.get('length', 0) or 0)
        if length <= 0:
            res.errors.append(f'animation "{an}": length must be > 0 seconds')
        st = next((s for s in states if s.get('name') == an), None)
        if st:
            if st.get('loop') is True and loop != 'loop':
                res.errors.append(f'animation "{an}": the spec says it loops; set loop mode "loop"')
            if st.get('loop') is False and loop == 'loop':
                res.warnings.append(f'animation "{an}": the spec says it does not loop (use once/hold)')
            dt = st.get('duration_ticks')
            if isinstance(dt, (int, float)) and dt > 0 and abs(length * 20 - dt) > 1:
                res.warnings.append(f'animation "{an}": {length:g} s = {length * 20:g} ticks, spec says {dt} ticks')
        for key, an_data in (a.get('animators') or {}).items():
            if an_data.get('type', 'bone') != 'bone':
                res.warnings.append(f'animation "{an}": {an_data.get("type")} animator ignored (sounds/particles are wired in code)')
                continue
            g = bb.group_by_uuid(key) or (names.get(an_data.get('name')) or [None])[0]
            if g is None:
                res.errors.append(f'animation "{an}": animates unknown group "{an_data.get("name", key)}"')
                continue
            if fmt == 'bbmodel_block_animated' and g.parent is not None:
                res.errors.append(f'animation "{an}": group "{g.name}" is nested — animated block parts must be top-level groups')
            for kf in an_data.get('keyframes', []) or []:
                ch = kf.get('channel')
                if ch not in ('rotation', 'position', 'scale'):
                    res.warnings.append(f'animation "{an}" group "{g.name}": channel "{ch}" ignored')
                    continue
                ip = kf.get('interpolation', 'linear')
                if ip not in ('linear', 'catmullrom', 'step'):
                    res.warnings.append(f'animation "{an}" group "{g.name}": "{ip}" interpolation becomes linear')
                t = float(kf.get('time', 0) or 0)
                if t < 0 or (length > 0 and t > length + 1e-6):
                    res.errors.append(f'animation "{an}" group "{g.name}": keyframe at {t} s outside 0..{length} s')
                for dp in kf.get('data_points', []) or []:
                    for ax in ('x', 'y', 'z'):
                        try:
                            A.num(dp.get(ax, 0))
                        except ValueError:
                            res.errors.append(f'animation "{an}" group "{g.name}" {ch} at {t}s: "{dp.get(ax)}" is not a '
                                              f'number (Molang is not supported)')
                if len(kf.get('data_points', []) or []) > 1:
                    res.warnings.append(f'animation "{an}" group "{g.name}" {ch} at {t}s: split keyframe — only the '
                                        f'first value is used')
    locs = [el for el in bb.elements.values() if el.get('type') in ('locator', 'null_object')]
    if locs:
        res.info.append('locators: ' + ', '.join(el.get('name', '?') for el in locs))
    if entry is None:
        res.warnings.append('no manifest entry matches this file name — checked against the general rules only')
    return res


def check_json(path, entry, batch):
    res = Result(path, entry['id'] if entry else None)
    try:
        with open(path, encoding='utf-8') as fh:
            model = json.load(fh)
    except ValueError as ex:
        res.errors.append(f'invalid JSON: {ex}')
        return res
    if not isinstance(model, dict):
        res.errors.append('not a JSON object')
        return res
    if 'variants' in model or 'multipart' in model:
        res.info.append('blockstate file: written by us from the spec; delivered one kept for reference only')
        return res
    e, w = A.check_json_model(model, os.path.basename(path),
                              lambda ref: A.resource_png(ref, [batch]) is not None)
    res.errors += e
    res.warnings += w
    n = len(model.get('elements', []) or [])
    kind = (entry or {}).get('kind', 'block')
    rec, hard = A.CUBE_BUDGET.get(kind, (64, 128))
    if hard and n > hard:
        res.errors.append(f'{n} elements — over the hard budget of {hard}')
    elif rec and n > rec:
        res.warnings.append(f'{n} elements — over the recommended {rec}')
    res.info.append(f'{n} elements, parent {model.get("parent", "-")}')
    return res


def check_block_texture(img, path, entry, res):
    """A delivered block texture (``png_texture``) against its spec (``texture.files[<name>]``)."""
    base = os.path.basename(path)
    specs = A.texture_specs(entry or {})
    spec = specs.get(base)
    if spec is None:
        res.errors.append(f'{base}: not a texture of {(entry or {}).get("id", "this asset")} — expected one of '
                          f'{sorted(specs)} (file names stay exactly as today)')
        return
    w, h = img.size
    sw, sh = spec.get('size', [16, 16])
    meta = path + '.mcmeta'
    frames = 1
    if h > w and h % w == 0 and w == sw:
        frames = h // w
        if not os.path.exists(meta):
            res.errors.append(f'{base}: {w}x{h} is a {frames}-frame strip but {base}.mcmeta is missing')
        else:
            try:
                with open(meta, encoding='utf-8') as fh:
                    an = json.load(fh).get('animation')
                ft = an.get('frametime', 1) if isinstance(an, dict) else None
                if not isinstance(ft, int) or ft < 1:
                    res.errors.append(f'{base}.mcmeta: "animation" with an integer "frametime" >= 1 is required')
            except (ValueError, AttributeError) as ex:
                res.errors.append(f'{base}.mcmeta: invalid ({ex})')
        if spec.get('frames', 1) == 1:
            res.info.append(f'{base}: animated ({frames} frames) where today\'s texture is still — fine if intended')
        elif frames != spec.get('frames'):
            res.info.append(f'{base}: {frames} frames (today {spec.get("frames")}); your .mcmeta sets the timing')
    elif (w, h) != (sw, sh):
        res.errors.append(f'{base}: {w}x{h} — this texture is {sw}x{sh}' + (
            f' per frame ({spec.get("frames")} frames today)' if spec.get('frames', 1) > 1 else ''))
        return
    elif spec.get('frames', 1) > 1:
        res.warnings.append(f'{base}: a still image where today\'s texture is animated ({spec["frames"]} frames)')
    m = A.texture_metrics(img)
    alpha = spec.get('alpha', 'opaque')
    if alpha == 'opaque' and (m['clear'] or m['semi']):
        res.errors.append(f'{base}: {m["clear"]} clear and {m["semi"]} semi-transparent texels — this face is opaque '
                          f'(holes would show the void)')
    elif alpha == 'cutout' and m['semi']:
        res.errors.append(f'{base}: {m["semi"]} semi-transparent texels — cut-out textures are fully opaque or fully '
                          f'clear (soft edges render as dark halos)')
    elif alpha == 'cutout' and not m['clear']:
        res.warnings.append(f'{base}: no clear texels — this sprite is cut out today (a plant or grate shape)')
    if m['isolated'] > 0.35:
        res.warnings.append(f'{base}: {int(m["isolated"] * 100)} % of the texels differ from all their neighbours — '
                            f'reads as noise/speckle; group texels into deliberate clusters')
    tiling = spec.get('tiling')
    for k in ('seam_x', 'seam_y'):
        if m[k] is None or m[k] <= 2.0:
            continue
        if tiling == 'seamless' or (tiling == 'seamless_x' and k == 'seam_x'):
            res.warnings.append(f'{base}: the {"left/right" if k == "seam_x" else "top/bottom"} edges do not meet '
                                f'({m[k]} x the inner step) — a field of it shows a grid; this texture is {tiling}')
    if m['colours'] > 40:
        res.warnings.append(f'{base}: {m["colours"]} distinct colours (block textures stay under 40) — check for '
                            f'noise, gradients or a photo source')
    cur = os.path.join(A.RES, spec['path']) if spec.get('path') else None
    if cur and os.path.exists(cur):
        from PIL import Image
        with Image.open(cur) as old:
            same = old.size == img.size and A._rgba(old) == A._rgba(img)
            r = A.luminance_correlation(old.convert('RGBA'), img.convert('RGBA')) if not same else 1.0
        if same:
            res.warnings.append(f'{base}: identical to the current texture — not remade?')
        elif r >= 0.97:
            res.info.append(f'{base}: same brightness pattern as the current texture (r {r:.2f}): recoloured?')
    res.info.append(f'{base}: {w}x{h}, {alpha}, {tiling}; colours {m["colours"]}, isolated {m["isolated"]}, '
                    f'contrast {m["contrast"]}, seams {m["seam_x"]}, {m["seam_y"]}')


def check_png(path, entry, forced_fmt):
    res = Result(path, entry['id'] if entry else None)
    from PIL import Image
    try:
        img = Image.open(path)
        img.load()
    except Exception as ex:  # noqa: BLE001
        res.errors.append(f'unreadable PNG: {ex}')
        return res
    fmt = forced_fmt or ((entry or {}).get('deliver') or {}).get('format')
    base = os.path.basename(path)
    if '_preview' in stem_of(path) or stem_of(path).startswith('preview'):
        w, h = img.size
        if w > 2048 or h > 2048:
            res.warnings.append(f'preview {base}: {w}x{h} — previews up to 1024x1024 are enough')
        res.info.append(f'preview render {w}x{h} (not a game texture)')
        return res
    if fmt == A.TEXTURE_FORMAT:
        check_block_texture(img, path, entry, res)
        return res
    if 'layer_1' in base or 'layer_2' in base:
        fmt = 'armor_layers'
    if fmt in (None, 'java_block_model', 'bbmodel_block_animated') and '/item/' in path.replace(os.sep, '/'):
        fmt = 'item_flat'
    check_texture_image(img, base, res, fmt or 'java_block_model', entry,
                        bool((entry or {}).get('transparent')) or 'glass' in base)
    s = stem_of(path)
    for suf in EMISSIVE_SUFFIXES:
        if s.endswith(suf):
            res.info.append(f'emissive/state layer ("{suf}"): black/clear texels stay dark, lit texels glow')
    return res


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('batch', help='incoming/<batch> folder')
    ap.add_argument('--format', choices=sorted(A.FORMATS), help='force the target format for every file')
    ap.add_argument('--id', help='treat every file as this asset id')
    ap.add_argument('--manifest', help='manifest JSON to match against (default: <batch>/manifest.json, else the project)')
    ap.add_argument('--report', help='report path (default <batch>/VALIDATION_REPORT.md)')
    a = ap.parse_args(argv)
    batch = os.path.abspath(a.batch)
    if not os.path.isdir(batch):
        print('not a folder:', a.batch)
        return 2
    mpath = a.manifest or os.path.join(batch, 'manifest.json')
    if os.path.exists(mpath):
        with open(mpath, encoding='utf-8') as fh:
            manifest = {e['id']: e for e in json.load(fh).get('assets', []) if isinstance(e, dict) and 'id' in e}
        msrc = os.path.relpath(mpath, batch) if mpath.startswith(batch) else mpath
    else:
        manifest = A.load_manifest(spoilers=True)
        msrc = 'project manifest'
    results = []
    files = sorted(p for p in glob.glob(os.path.join(batch, '**', '*'), recursive=True) if os.path.isfile(p))
    for p in files:
        base = os.path.basename(p)
        if base in ('manifest.json', 'validation.json', 'VALIDATION_REPORT.md', 'BRIEF.md', 'TECHNICAL_STANDARDS.md'):
            continue
        if '/reference/' in p.replace(os.sep, '/'):
            continue
        entry = manifest.get(a.id) if a.id else match_entry(p, batch, manifest)
        ext = os.path.splitext(p)[1].lower()
        if ext == '.bbmodel':
            r = check_bbmodel(p, entry, a.format)
        elif ext == '.json':
            r = check_json(p, entry, batch)
        elif ext == '.png':
            r = check_png(p, entry, a.format)
        elif ext == '.mcmeta':
            r = Result(p, entry['id'] if entry else None)
            try:
                with open(p, encoding='utf-8') as fh:
                    meta = json.load(fh)
                if not isinstance(meta, dict) or not isinstance(meta.get('animation'), dict):
                    r.errors.append('a .mcmeta needs an "animation" object')
                else:
                    r.info.append('animation metadata')
                    if not os.path.exists(p[:-len('.mcmeta')]):
                        r.warnings.append(f'no {os.path.basename(p)[:-len(".mcmeta")]} beside it')
            except ValueError as ex:
                r.errors.append(f'invalid JSON: {ex}')
        elif ext in SOURCE_EXT:
            r = Result(p, entry['id'] if entry else None)
            r.info.append('source/notes file: archived in art_src/<id>/ with the .bbmodel')
        else:
            r = Result(p, entry['id'] if entry else None)
            r.warnings.append(f'unexpected file type "{ext}" — not used')
        if not FILE_RE.match(base) and not re.match(r'^CHANGES_r\d+\.md$', base):   # the revision change log (guide §9)
            r.warnings.append(f'file name "{base}" should be lowercase snake_case')
        results.append(r)
    delivered = {r.asset for r in results if r.asset}
    missing = [i for i in manifest if i not in delivered] if os.path.exists(mpath) else []
    have = {os.path.relpath(r.path, batch).replace(os.sep, '/') for r in results}
    missing_files = {}                 # block textures: files of a delivered asset that are not there
    for i in sorted(delivered):
        e = manifest.get(i) or {}
        if (e.get('deliver') or {}).get('format') == A.TEXTURE_FORMAT:
            miss = [f for f in (e['deliver'].get('files') or []) if f not in have
                    and not (f.endswith('.mcmeta') and f[:-len('.mcmeta')] not in have)]
            if miss:
                missing_files[i] = miss
    nerr = sum(len(r.errors) for r in results)
    nwarn = sum(len(r.warnings) for r in results) + sum(len(v) for v in missing_files.values())
    report = a.report or os.path.join(batch, 'VALIDATION_REPORT.md')
    lines = [f'# Validation report — `{os.path.basename(batch)}`', '',
             f'{datetime.datetime.now():%Y-%m-%d %H:%M}, `tools/assets/validate_delivery.py`, manifest: {msrc}. '
             f'**{"PASS" if nerr == 0 else "FAIL"}** — {len(results)} files, {nerr} errors, {nwarn} warnings.', '',
             '| file | asset | result | errors | warnings |', '|---|---|---|---|---|']
    for r in results:
        lines.append(f'| `{os.path.relpath(r.path, batch)}` | {r.asset or "?"} | {"ok" if r.ok() else "**FAIL**"} | '
                     f'{len(r.errors)} | {len(r.warnings)} |')
    if missing:
        lines += ['', '**Not delivered** (in the batch manifest): ' + ', '.join(f'`{m}`' for m in missing)]
    if missing_files:
        lines += ['', '**Files not delivered** (block textures; each counts as a warning — the game keeps today\'s '
                  'file for them):']
        lines += [f'- `{i}`: ' + ', '.join(f'`{f}`' for f in fs) for i, fs in missing_files.items()]
    for r in results:
        if not (r.errors or r.warnings or r.info):
            continue
        lines += ['', f'## `{os.path.relpath(r.path, batch)}`', '']
        lines += [f'- **ERROR** {x}' for x in r.errors]
        lines += [f'- warning: {x}' for x in r.warnings]
        lines += [f'- {x}' for x in r.info]
    with open(report, 'w', encoding='utf-8') as fh:
        fh.write('\n'.join(lines) + '\n')
    with open(os.path.join(os.path.dirname(report), 'validation.json'), 'w', encoding='utf-8') as fh:
        json.dump({'batch': os.path.basename(batch), 'ok': nerr == 0, 'errors': nerr, 'warnings': nwarn,
                   'missing': missing, 'missing_files': missing_files, 'files': [r.as_dict(batch) for r in results]}, fh, indent=1)
    for r in results:
        print(f'{"ok  " if r.ok() else "FAIL"} {os.path.relpath(r.path, batch)} ({r.asset or "no manifest entry"}): '
              f'{len(r.errors)} errors, {len(r.warnings)} warnings')
        for x in r.errors:
            print('       ERROR', x)
    if missing:
        print('not delivered:', ', '.join(missing))
    for i, fs in missing_files.items():
        print(f'files not delivered for {i}:', ', '.join(fs))
    print(f'{"PASS" if nerr == 0 else "FAIL"}: {len(results)} files, {nerr} errors, {nwarn} warnings -> '
          f'{os.path.relpath(report, os.getcwd())}')
    return 1 if nerr else 0


if __name__ == '__main__':
    sys.exit(main())
