#!/usr/bin/env python3
"""Converts a validated Blockbench project into what Starhaven draws (docs/assets/INTEGRATION_GUIDE.md, step 5).

    python3 tools/assets/import_bbmodel.py incoming/b01/fabricator.bbmodel --id starhaven:fabricator [--target block]
           [--split-groups] [--model-dir block/machine/fabricator] [--texture-dir block/machine] [--out DIR]
           [--java-package com.starhaven.client.imported] [--install [--replace]]

Targets (default from the manifest entry's ``deliver.format``):

* ``block`` / ``item`` (``java_block_model``) — vanilla JSON models + PNG textures. With ``--split-groups`` every
  top-level group becomes its own model (``body``, ``lit``, ``unlit``, ``charge_0`` …), the layout our multipart
  blockstates use. Faces with Blockbench tint 8/9/10, or in a group whose name ends in ``_emissive``/``_glass``, get the
  render-hint tint indices (9 emissive, 8 translucent, 10 both).
* ``animated_block`` (``bbmodel_block_animated``) — the static groups baked into ``body.json`` (or split), every animated
  top-level group into ``ber_<group>.json`` modelled in place, and generated ``<Name>Parts.java`` (model ids, pivots in
  block pixels, keyframe clips) + ``BerKeyframes.java`` (a plain-Java sampler with vanilla's interpolation rules) for a
  block entity renderer.
* ``entity`` (``bbmodel_entity``) — generated ``<Name>Geometry.java`` (a vanilla ``LayerDefinition`` in our model space,
  the same shape as CreatureGeometry/VehicleGeometry), ``<Name>Animations.java`` (vanilla ``AnimationDefinition``
  constants for ``KeyframeAnimations.animate``) and the sheet(s) under ``textures/entity``.

Output goes to a staging folder (default ``build/asset_import/<id>/``) mirroring ``src/main/resources`` plus ``java/``
and ``import_summary.json``. Nothing in the project changes unless ``--install`` is given: it copies the resources
into ``src/main/resources`` (never over an existing file without ``--replace``), archives the project in
``art_src/<id>/`` and registers every installed path in ``art_src/external_assets.json`` so the generators leave them
alone. Generated Java is never installed automatically (it needs renderer wiring; see the guide). The project is
validated first (validate_delivery.check_bbmodel); errors stop the import unless ``--force``.
"""
import argparse
import datetime
import json
import math
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402
import validate_delivery as V  # noqa: E402

FORMAT_TARGET = {'java_block_model': 'block', 'bbmodel_block_animated': 'animated_block', 'bbmodel_entity': 'entity'}
LAYER_SUFFIXES = ('_glow', '_lights', '_strobe', '_thrust', '_emissive', '_on')


def r4(v):
    v = round(float(v), 4)
    return int(v) if v == int(v) and abs(v) < 1e9 else v


def jf(v):
    """Java float literal."""
    v = round(float(v), 6)
    if v == 0:
        v = 0.0
    s = repr(v)
    return s + 'F'


# ------------------------------------------------------------------------------------------------ keyframes

def tracks(bb, anim, block_space):
    """{group: {channel: [(t, (x, y, z), interp)]}} of one Blockbench animation in the target convention.

    Entities keep Blockbench's raw values (vanilla posVec/degreeVec/scaleVec apply the same conversion Blockbench's
    own Java export uses). Block parts get block-space values: rotation (-x, -y, z) degrees, position (-x, y, z) px.
    The interpolation stored on a key applies to the segment arriving at it (vanilla semantics); a segment is
    Catmull-Rom when either end is; "step" holds the value until 1 ms before the next key.
    """
    out = {}
    names = {g.name: g for g in bb.groups()}
    for key, ad in (anim.get('animators') or {}).items():
        if ad.get('type', 'bone') != 'bone':
            continue
        g = bb.group_by_uuid(key) or names.get(ad.get('name'))
        if g is None:
            continue
        chans = {}
        for kf in ad.get('keyframes', []) or []:
            ch = kf.get('channel')
            if ch not in ('rotation', 'position', 'scale'):
                continue
            dp = (kf.get('data_points') or [{}])[0]
            x, y, z = (A.num(dp.get(a, 1 if ch == 'scale' else 0)) for a in 'xyz')
            if block_space:
                if ch == 'rotation':
                    x, y = -x, -y
                elif ch == 'position':
                    x = -x
            chans.setdefault(ch, []).append((float(kf.get('time', 0) or 0), (x, y, z), kf.get('interpolation', 'linear')))
        for ch, keys in chans.items():
            keys.sort(key=lambda k: k[0])
            conv = []
            for i, (t, v, ip) in enumerate(keys):
                prev = keys[i - 1][2] if i else ip
                interp = 'catmullrom' if 'catmullrom' in (ip, prev) else 'linear'
                if i and keys[i - 1][2] == 'step':
                    hold_t = max(keys[i - 1][0], t - 0.001)
                    conv.append((hold_t, keys[i - 1][1], 'linear'))
                    interp = 'linear'
                conv.append((t, v, interp))
            out.setdefault(g.name, {})[ch] = conv
    return out


def catmull(t, a, b, c, d):
    return 0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t)


def sample(keys, seconds, length, looping):
    """Vanilla KeyframeAnimations sampling of one channel (used by the tests and to preview poses)."""
    if looping and length > 0:
        seconds = seconds % length
    times = [k[0] for k in keys]
    i = 0
    while i < len(times) and not seconds <= times[i]:
        i += 1
    i = max(0, i - 1)
    j = min(len(keys) - 1, i + 1)
    k1, k2 = keys[i], keys[j]
    f = seconds - k1[0]
    a = min(1.0, max(0.0, f / (k2[0] - k1[0]))) if j != i else 0.0
    if k2[2] == 'catmullrom':
        p0 = keys[max(0, i - 1)][1]
        p3 = keys[min(len(keys) - 1, j + 1)][1]
        return tuple(catmull(a, p0[n], k1[1][n], k2[1][n], p3[n]) for n in range(3))
    return tuple(k1[1][n] + (k2[1][n] - k1[1][n]) * a for n in range(3))


# ------------------------------------------------------------------------------------------------ textures

def texture_names(bb, base, target):
    """{texture index: output stem}. One texture -> <base>; several -> <base>_<own stem> (layer suffixes kept)."""
    out = {}
    for t in bb.textures:
        stem = V.REV_RE.sub('', A.snake(t.stem))
        if len(bb.textures) == 1:
            # one page: <base>, or its own name when that already says whose page it is (fabricator_0)
            out[t.index] = stem if stem.startswith(base + '_') and target != 'entity' else base
        elif stem == base or stem.startswith(base + '_'):
            out[t.index] = stem
        else:
            suffix = next((s for s in LAYER_SUFFIXES if stem.endswith(s)), None)
            out[t.index] = base + suffix if suffix and target == 'entity' and stem[:-len(suffix)] else f'{base}_{stem}'
    return out


def write_textures(bb, names, tex_dir, out_res, written):
    for t in bb.textures:
        if t.image is None:
            continue
        rel = os.path.join('assets', 'starhaven', 'textures', tex_dir, names[t.index] + '.png')
        dst = os.path.join(out_res, rel)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        t.image.save(dst)
        written.append(rel)
        delivered = os.path.join(os.path.dirname(os.path.abspath(bb.path)), os.path.basename(t.name) + '.mcmeta')
        if t.height > t.width and t.height % t.width == 0 and os.path.exists(delivered):
            # the delivered animation metadata (validated with the strip) wins over the project's frame time
            shutil.copyfile(delivered, dst + '.mcmeta')
            written.append(rel + '.mcmeta')
        elif t.height > t.width and t.height % t.width == 0 and t.frame_time:
            meta = dst + '.mcmeta'
            with open(meta, 'w') as fh:
                json.dump({'animation': {'frametime': int(t.frame_time)}}, fh, indent=1)
                fh.write('\n')
            written.append(rel + '.mcmeta')


# ------------------------------------------------------------------------------------------------ JSON models

def hint_for(group_names):
    """Render-hint tint index implied by group names: …_emissive -> 9, …_glass -> 8, …_emissive_glass (or an
    _emissive group inside a _glass group, or the other way round) -> 10."""
    em = any(n.endswith('_emissive') or n.endswith('_emissive_glass') or n.endswith('_glass_emissive')
             for n in group_names)
    gl = any(n.endswith('_glass') or n.endswith('_glass_emissive') for n in group_names)
    return 10 if em and gl else 9 if em else 8 if gl else None


def part_name(group_name):
    """Model name of a moving top-level group: the group name without a ``ber_``/``anim_`` prefix (the output is
    always ``ber_<part>.json``, so ``fan`` and ``ber_fan`` both give ``ber_fan.json``)."""
    n = A.snake(group_name)
    for p in ('ber_', 'anim_'):
        if n.startswith(p) and len(n) > len(p):
            return n[len(p):]
    return n


def collision_boxes(bb, off):
    """[[x1, y1, z1, x2, y2, z2], …] in block px of the cubes in a top-level ``collision`` group (never rendered)."""
    out = []
    for g in bb.root.groups:
        if g.name.lower() in A.COLLISION_GROUPS:
            for c in g.all_cubes():
                f = [c['from'][i] + off[i] for i in range(3)]
                t = [c['to'][i] + off[i] for i in range(3)]
                out.append([r4(min(f[i], t[i])) for i in range(3)] + [r4(max(f[i], t[i])) for i in range(3)])
    return out


def element_json(el, bb, keys, off, hint):
    f = [r4(el['from'][i] + off[i]) for i in range(3)]
    t = [r4(el['to'][i] + off[i]) for i in range(3)]
    e = {'name': el.get('name', 'cube'), 'from': f, 'to': t}
    rot = [float(v) for v in el.get('rotation', [0, 0, 0])]
    for i, ax in enumerate('xyz'):
        if rot[i]:
            o = el.get('origin', [8, 8, 8])
            e['rotation'] = {'angle': r4(rot[i]), 'axis': ax, 'origin': [r4(o[n] + off[n]) for n in range(3)]}
            if el.get('rescale'):
                e['rotation']['rescale'] = True
            break
    if el.get('shade') is False:
        e['shade'] = False
    faces = {}
    for fn in A.FACES:
        fc = (el.get('faces') or {}).get(fn)
        if not fc or fc.get('texture') is None or fc.get('texture') is False:
            continue
        tex = bb.texture_of(fc['texture'])
        if tex is None:
            continue
        uv = fc.get('uv', [0, 0, 0, 0])
        sx, sy = 16.0 / tex.uv_size[0], 16.0 / tex.uv_size[1]
        face = {'uv': [r4(uv[0] * sx), r4(uv[1] * sy), r4(uv[2] * sx), r4(uv[3] * sy)], 'texture': '#' + keys[tex.index]}
        if fc.get('rotation'):
            face['rotation'] = int(fc['rotation'])
        if fc.get('cullface'):
            face['cullface'] = fc['cullface']
        tint = fc.get('tint', -1)
        if isinstance(tint, int) and tint >= 0:
            face['tintindex'] = tint
        elif hint is not None:
            face['tintindex'] = hint
        faces[fn] = face
    e['faces'] = faces
    return e


def model_json(elements, bb, keys, tex_dir, names, display=None):
    textures = {}
    for t in bb.textures:
        textures[keys[t.index]] = f'starhaven:{tex_dir}/{names[t.index]}'
    part = next((t for t in bb.textures if t.particle), bb.textures[0] if bb.textures else None)
    if part is not None:
        textures['particle'] = f'starhaven:{tex_dir}/{names[part.index]}'
    # a cube with no textured face (every face set to no texture in Blockbench) is invisible, and vanilla refuses
    # the whole model over it ("Expected between 1 and 6 unique faces, got 0"): leave it out
    dropped = [e.get('name', 'cube') for e in elements if not e.get('faces')]
    if dropped:
        print(f'  note: left out {len(dropped)} cube(s) with no textured face: {sorted(set(dropped))}')
    m = {'parent': 'minecraft:block/block', 'textures': textures, 'elements': [e for e in elements if e.get('faces')]}
    if display:
        m['display'] = display
    if bb.data.get('ambientocclusion') is False or bb.data.get('meta', {}).get('ambientocclusion') is False:
        m['ambientocclusion'] = False
    return m


def compact_transform(cells):
    """(scale, anchor) of the compact form of a multi-block: the whole machine shrunk into one block, centred on x/z,
    standing on y 0 (Fusion Reactor 1/2, Wind Turbine 1/3)."""
    k = 1.0 / max(cells)
    return k, (8.0 * cells[0], 0.0, 8.0 * cells[2])


def moved_json(e, d):
    """A JSON element moved by d px."""
    out = dict(e)
    out['from'] = [r4(e['from'][i] + d[i]) for i in range(3)]
    out['to'] = [r4(e['to'][i] + d[i]) for i in range(3)]
    if 'rotation' in e:
        rot = dict(e['rotation'])
        rot['origin'] = [r4(rot['origin'][i] + d[i]) for i in range(3)]
        out['rotation'] = rot
    return out


def scaled_json(e, k, anc):
    """A JSON element scaled by k about anc and moved so anc lands on (8, 0, 8) (compact form)."""
    out = dict(e)
    dst = (8.0, 0.0, 8.0)
    out['from'] = [r4(dst[i] + (e['from'][i] - anc[i]) * k) for i in range(3)]
    out['to'] = [r4(dst[i] + (e['to'][i] - anc[i]) * k) for i in range(3)]
    if 'rotation' in e:
        rot = dict(e['rotation'])
        rot['origin'] = [r4(dst[i] + (rot['origin'][i] - anc[i]) * k) for i in range(3)]
        out['rotation'] = rot
    return out


def cubes_with_hints(group, inherited=()):
    names = tuple(inherited) + (group.name,)
    for c in group.cubes:
        if c.get('visibility') is not False and c.get('export') is not False:
            yield c, names
    for g in group.groups:
        if g.export is not False:
            yield from cubes_with_hints(g, names)


def write_model(path_rel, model, out_res, written):
    rel = os.path.join('assets', 'starhaven', 'models', path_rel + '.json')
    dst = os.path.join(out_res, rel)
    os.makedirs(os.path.dirname(dst), exist_ok=True)
    with open(dst, 'w') as fh:
        json.dump(model, fh, indent=1)
        fh.write('\n')
    written.append(rel)


# ------------------------------------------------------------------------------------------------ entity Java

def entity_java(bb, name, pkg, src, tex_w, tex_h):
    cls = A.pascal(name) + 'Geometry'
    lines = []
    count = [0]
    used = set()

    def var(n):
        v = 'p_' + A.snake(n)
        k = v
        i = 2
        while k in used:
            k = f'{v}_{i}'
            i += 1
        used.add(k)
        return k

    def box_code(el, ox, oy, oz):
        f, t = el['from'], el['to']
        w, h, d = (abs(t[i] - f[i]) for i in range(3))
        u, v = (el.get('uv_offset') or [0, 0])[:2]
        x, y, z = ox - t[0], oy - t[1], f[2] - oz
        infl = float(el.get('inflate', 0) or 0)
        code = f'.texOffs({int(u)}, {int(v)})'
        if el.get('mirror_uv'):
            code += '.mirror()'
        code += f'.addBox({jf(x)}, {jf(y)}, {jf(z)}, {jf(w)}, {jf(h)}, {jf(d)}'
        code += f', new CubeDeformation({jf(infl)}))' if infl else ')'
        if el.get('mirror_uv'):
            code += '.mirror(false)'
        count[0] += 1
        return code

    def pose(dx, dy, dz, rot):
        rx, ry, rz = (-math.radians(rot[0]), -math.radians(rot[1]), math.radians(rot[2]))
        if rx or ry or rz:
            return f'PartPose.offsetAndRotation({jf(dx)}, {jf(dy)}, {jf(dz)}, {jf(rx)}, {jf(ry)}, {jf(rz)})'
        if dx or dy or dz:
            return f'PartPose.offset({jf(dx)}, {jf(dy)}, {jf(dz)})'
        return 'PartPose.ZERO'

    def emit(g, parent_var, porig):
        o = g.origin
        plain = [c for c in g.cubes if c.get('visibility') is not False and c.get('export') is not False
                 and not any(float(r) for r in c.get('rotation', [0, 0, 0]))]
        rotated = [c for c in g.cubes if c.get('visibility') is not False and c.get('export') is not False
                   and any(float(r) for r in c.get('rotation', [0, 0, 0]))]
        builder = 'CubeListBuilder.create()' + ''.join(box_code(c, o[0], o[1], o[2]) for c in plain)
        v = var(g.name)
        p = pose(-(o[0] - porig[0]), -(o[1] - porig[1]), o[2] - porig[2], g.rotation)
        lines.append(f'        PartDefinition {v} = {parent_var}.addOrReplaceChild("{g.name}", {builder}, {p});')
        for i, c in enumerate(rotated, 1):
            co = [float(x) for x in c.get('origin', o)]
            cb = 'CubeListBuilder.create()' + box_code(c, co[0], co[1], co[2])
            cp = pose(-(co[0] - o[0]), -(co[1] - o[1]), co[2] - o[2], [float(x) for x in c.get('rotation')])
            lines.append(f'        {v}.addOrReplaceChild("{g.name}_r{i}", {cb}, {cp});')
        for child in g.groups:
            if child.export is not False:
                emit(child, v, o)

    for g in bb.root.groups:
        if g.export is not False:
            emit(g, 'root', (0.0, 0.0, 0.0))
    locs = []
    for el in bb.elements.values():
        if el.get('type') in ('locator', 'null_object'):
            p = el.get('position') or el.get('from') or [0, 0, 0]
            locs.append((A.snake(el.get('name', 'locator')).upper(), (-p[0], -p[1], p[2])))
    head = [f'package {pkg};', '',
            'import net.minecraft.client.model.geom.PartPose;',
            'import net.minecraft.client.model.geom.builders.CubeDeformation;',
            'import net.minecraft.client.model.geom.builders.CubeListBuilder;',
            'import net.minecraft.client.model.geom.builders.LayerDefinition;',
            'import net.minecraft.client.model.geom.builders.MeshDefinition;',
            'import net.minecraft.client.model.geom.builders.PartDefinition;', '',
            '/**',
            f' * {A.pascal(name)}: {count[0]} boxes, {tex_w}x{tex_h} atlas.',
            ' *',
            f' * <p><b>GENERATED by {{@code tools/assets/import_bbmodel.py}} from {{@code {src}}} — do not edit by hand.</b>',
            ' * Change the Blockbench project and re-import. Coordinates are model space as for every Starhaven entity:',
            ' * x = left, -y = up (y = 0 is the contact plane), -z = forward; 1 unit = 1 texel = 1/16 block.',
            ' */',
            f'public final class {cls} {{', '',
            f'    public static final int TEX_W = {tex_w}, TEX_H = {tex_h};']
    for n, p in locs:
        head.append(f'    /** Locator "{n.lower()}" (model px, model space). */')
        head.append(f'    public static final float[] {n} = {{{jf(p[0])}, {jf(p[1])}, {jf(p[2])}}};')
    head += ['', f'    private {cls}() {{}}', '',
             f'    public static LayerDefinition {A.camel(name)}() {{',
             '        MeshDefinition mesh = new MeshDefinition();',
             '        PartDefinition root = mesh.getRoot();']
    tail = [f'        return LayerDefinition.create(mesh, {tex_w}, {tex_h});', '    }', '}', '']
    return cls, '\n'.join(head + lines + tail), count[0], locs


def animations_java(bb, name, pkg, src):
    cls = A.pascal(name) + 'Animations'
    body = []
    vec = {'rotation': 'degreeVec', 'position': 'posVec', 'scale': 'scaleVec'}
    target = {'rotation': 'ROTATION', 'position': 'POSITION', 'scale': 'SCALE'}
    for anim in bb.animations:
        an = A.snake(anim.get('name', 'animation'))
        length = float(anim.get('length', 0) or 0)
        loop = anim.get('loop', 'once')
        body.append(f'    /** "{an}": {length:g} s, {loop}. */')
        chain = f'AnimationDefinition.Builder.withLength({jf(length)})' + ('.looping()' if loop == 'loop' else '')
        parts = []
        for g, chans in tracks(bb, anim, False).items():
            for ch, keys in chans.items():
                kfs = ',\n'.join(
                    f'                new Keyframe({jf(t)}, KeyframeAnimations.{vec[ch]}({jf(v[0])}, {jf(v[1])}, {jf(v[2])}), '
                    f'AnimationChannel.Interpolations.{"CATMULLROM" if ip == "catmullrom" else "LINEAR"})'
                    for t, v, ip in keys)
                parts.append(f'        .addAnimation("{g}", new AnimationChannel(AnimationChannel.Targets.{target[ch]},\n{kfs}))')
        body.append(f'    public static final AnimationDefinition {an.upper()} = {chain}\n' + '\n'.join(parts) + '\n        .build();')
        body.append('')
    src_lines = [f'package {pkg};', '',
                 'import net.minecraft.client.animation.AnimationChannel;',
                 'import net.minecraft.client.animation.AnimationDefinition;',
                 'import net.minecraft.client.animation.Keyframe;',
                 'import net.minecraft.client.animation.KeyframeAnimations;', '',
                 '/**',
                 f' * Keyframe clips of {A.pascal(name)} (vanilla 1.21.1 animation system; no GeckoLib).',
                 ' *',
                 f' * <p><b>GENERATED by {{@code tools/assets/import_bbmodel.py}} from {{@code {src}}} — do not edit by hand.</b>',
                 ' * Play a clip with {@code KeyframeAnimations.animate(model, CLIP, elapsedMillis, weight, cache)} on a',
                 f' * {{@code HierarchicalModel}} baked from {{@code {A.pascal(name)}Geometry}} (part names match the groups);',
                 ' * the weight scales the motion (0 = rest pose), like vanilla walk animations.',
                 ' */',
                 f'public final class {cls} {{', '', f'    private {cls}() {{}}', ''] + body + ['}', '']
    return cls, '\n'.join(src_lines)


# ------------------------------------------------------------------------------------------------ BER parts Java

BER_KEYFRAMES = '''package {pkg};

/**
 * Keyframe clips for parts drawn by a block entity renderer (moving machine parts). Plain Java, no Minecraft classes.
 *
 * <p><b>GENERATED by {{@code tools/assets/import_bbmodel.py}} — do not edit by hand.</b> Sampling follows vanilla
 * {{@code KeyframeAnimations}}: the interpolation stored on a key applies to the segment arriving at it; a looping
 * clip wraps its time, a non-looping clip holds its last pose. Values are block space: rotation in degrees about the
 * part's pivot (apply Z, then Y, then X, as ModelPart does), position in block pixels, scale as factors.
 */
public final class BerKeyframes {{

    public static final int POSITION = 0, ROTATION = 1, SCALE = 2;
    public static final int LINEAR = 0, CATMULLROM = 1;

    /** One channel of one part: 5 floats per key (time s, x, y, z, interpolation). */
    public record Track(int part, int channel, float[] keys) {{}}

    /** One clip (a gameplay state); {{@code length}} in seconds. */
    public record Clip(float length, boolean looping, Track[] tracks) {{}}

    private BerKeyframes() {{}}

    /**
     * Writes the value of {{@code part}}'s {{@code channel}} at {{@code seconds}} into {{@code out}} (x, y, z) and returns
     * true; returns false (out = identity: 0 or 1 for scale) when the clip does not animate it.
     */
    public static boolean sample(Clip clip, int part, int channel, float seconds, float[] out) {{
        for (Track tr : clip.tracks()) {{
            if (tr.part() != part || tr.channel() != channel) continue;
            float[] k = tr.keys();
            int n = k.length / 5;
            float t = clip.looping() && clip.length() > 0 ? seconds % clip.length() : seconds;
            int i = 0;
            while (i < n && !(t <= k[i * 5])) i++;
            i = Math.max(0, i - 1);
            int j = Math.min(n - 1, i + 1);
            float a = j != i ? Math.max(0f, Math.min(1f, (t - k[i * 5]) / (k[j * 5] - k[i * 5]))) : 0f;
            boolean cat = k[j * 5 + 4] == CATMULLROM;
            int i0 = Math.max(0, i - 1), j1 = Math.min(n - 1, j + 1);
            for (int c = 1; c <= 3; c++) {{
                float p1 = k[i * 5 + c], p2 = k[j * 5 + c];
                out[c - 1] = cat ? catmull(a, k[i0 * 5 + c], p1, p2, k[j1 * 5 + c]) : p1 + (p2 - p1) * a;
            }}
            return true;
        }}
        float id = channel == SCALE ? 1f : 0f;
        out[0] = id;
        out[1] = id;
        out[2] = id;
        return false;
    }}

    private static float catmull(float t, float a, float b, float c, float d) {{
        return 0.5f * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t * t + (3 * b - a - 3 * c + d) * t * t * t);
    }}
}}
'''


def parts_java(bb, name, pkg, src, model_ids, animated, off):
    cls = A.pascal(name) + 'Parts'
    lines = [f'package {pkg};', '', '/**',
             f' * Moving parts of {A.pascal(name)} for its block entity renderer: baked models, pivots and keyframe clips.',
             ' *',
             f' * <p><b>GENERATED by {{@code tools/assets/import_bbmodel.py}} from {{@code {src}}} — do not edit by hand.</b>',
             ' * Each part model is modelled in place (block pixels, north-facing). To draw part {@code i}: turn the pose to',
             ' * the block\'s facing (ModelDraw.face), translate to PIVOTS[i]/16, apply REST_ROTATION[i] and the sampled',
             ' * rotation (Z, then Y, then X; degrees), translate by the sampled position/16 and back by -PIVOTS[i]/16, then',
             ' * draw MODELS[i] (register the ids with ModelLoadingPlugin).', ' */',
             f'public final class {cls} {{', '', f'    private {cls}() {{}}', '']
    lines.append('    public static final String[] MODELS = {' + ', '.join(f'"{m}"' for m in model_ids) + '};')
    lines.append('    public static final float[][] PIVOTS = {' + ', '.join(
        '{' + ', '.join(jf(g.origin[i] + off[i]) for i in range(3)) + '}' for g in animated) + '};')
    lines.append('    public static final float[][] REST_ROTATION = {' + ', '.join(
        '{' + ', '.join(jf(v) for v in g.rotation) + '}' for g in animated) + '};')
    for i, g in enumerate(animated):
        lines.append(f'    public static final int {A.snake(g.name).upper()} = {i};')
    lines.append('')
    idx = {g.name: i for i, g in enumerate(animated)}
    chan = {'position': 'POSITION', 'rotation': 'ROTATION', 'scale': 'SCALE'}
    for anim in bb.animations:
        an = A.snake(anim.get('name', 'animation'))
        length = float(anim.get('length', 0) or 0)
        loop = anim.get('loop', 'once')
        trs = []
        for g, chans in tracks(bb, anim, True).items():
            if g not in idx:
                continue
            for ch, keys in chans.items():
                vals = ', '.join(f'{jf(t)}, {jf(v[0])}, {jf(v[1])}, {jf(v[2])}, {1 if ip == "catmullrom" else 0}'
                                 for t, v, ip in keys)
                trs.append(f'        new BerKeyframes.Track({A.snake(g).upper()}, BerKeyframes.{chan[ch]}, new float[]{{{vals}}})')
        lines.append(f'    /** "{an}": {length:g} s, {loop}. */')
        lines.append(f'    public static final BerKeyframes.Clip {an.upper()} = new BerKeyframes.Clip({jf(length)}, '
                     f'{"true" if loop == "loop" else "false"}, new BerKeyframes.Track[]{{\n' + ',\n'.join(trs) + '\n    });')
        lines.append('')
    lines += ['}', '']
    return cls, '\n'.join(lines)


# ------------------------------------------------------------------------------------------------ main

def animated_groups(bb, entry, extra=()):
    names = A.animated_group_names(bb, entry) | set(extra)
    return [g for g in bb.root.groups if g.name in names and g.name.lower() not in A.COLLISION_GROUPS]


def cell_elements(bb, keys, off, groups, size):
    """{cell index: [JSON element, …]} of the cubes of ``groups`` (with their render hints) sliced per cell, each
    in its cell's own block px (A.slice_cells)."""
    out = {}
    for g in groups:
        pairs = list(cubes_with_hints(g))
        hints = {id(c): hint_for(n) for c, n in pairs}
        sliced = A.slice_cells([c for c, _ in pairs], off, size)
        # slice_cells copies cubes: map the copies back to their source's hint by order within each cell
        for cell, pieces in sliced.items():
            for piece in pieces:
                src = piece.get('_src')
                cx = cell % size[0]
                cy = cell // (size[0] * size[2])
                cz = (cell // size[0]) % size[2]
                coff = (-16 * cx, -16 * cy, -16 * cz)
                out.setdefault(cell, []).append(element_json(piece, bb, keys, coff, hints.get(src)))
    return out


def run(a):
    bb = A.BBModel(a.bbmodel)
    manifest = A.load_manifest(spoilers=True) if not a.manifest else {
        e['id']: e for e in json.load(open(a.manifest, encoding='utf-8')).get('assets', [])}
    entry = manifest.get(a.id)
    fmt = (entry or {}).get('deliver', {}).get('format')
    target = a.target or FORMAT_TARGET.get(fmt) or ('block' if bb.format == 'java_block' else 'entity')
    if target == 'block' and entry and entry.get('kind') == 'item':
        target = 'item'
    vfmt = {'block': 'java_block_model', 'item': 'java_block_model', 'animated_block': 'bbmodel_block_animated',
            'entity': 'bbmodel_entity'}[target]
    if a.cells and a.cells != 'manifest':
        # an explicit multi-block size: validate as one (bounds of the whole machine, budget per cell)
        entry = dict(entry or {'id': a.id})
        entry['size'] = dict(entry.get('size') or {}, blocks=[int(v) for v in a.cells.split(',')])
        entry.setdefault('kind', 'block_multiblock')
    check = V.check_bbmodel(a.bbmodel, entry, vfmt)
    for w in check.warnings:
        print('warning:', w)
    if check.errors:
        for x in check.errors:
            print('ERROR:', x)
        if not a.force:
            print('not imported: fix the errors (or --force for a preview)')
            return 1
    name = A.id_path(a.id)
    out = os.path.abspath(a.out or os.path.join(A.ROOT, 'build', 'asset_import', name))
    if os.path.exists(out):
        shutil.rmtree(out)
    out_res = os.path.join(out, 'resources')
    out_java = os.path.join(out, 'java', *a.java_package.split('.'))
    written, java_files = [], []
    rev = V.REV_RE.search(os.path.splitext(os.path.basename(a.bbmodel))[0])
    src = f'art_src/{name}/{os.path.basename(a.bbmodel)}'
    summary = {'id': a.id, 'source': os.path.relpath(os.path.abspath(a.bbmodel), A.ROOT), 'archived_as': src,
               'revision': f'r{rev.group(1)}' if rev else 'r1', 'target': target, 'blockbench_format': bb.format,
               'imported': datetime.date.today().isoformat(), 'warnings': check.warnings}

    if target in ('block', 'item', 'animated_block'):
        tex_dir = a.texture_dir or ('item' if target == 'item' else 'block')
        names = texture_names(bb, name, target)
        keys = {t.index: f'p{t.index}' for t in bb.textures}
        write_textures(bb, names, tex_dir, out_res, written)
        off = bb.block_offset()
        model_dir = a.model_dir or ('item/' + name if target == 'item' else 'block/' + name)
        anim = animated_groups(bb, entry, a.ber_groups) if target == 'animated_block' else []
        static_roots = [g for g in bb.root.groups if g not in anim and g.name.lower() not in A.COLLISION_GROUPS]
        cells = None
        if a.cells:
            cells = A.machine_blocks(entry) if a.cells == 'manifest' else [int(v) for v in a.cells.split(',')]
            if not cells or len(cells) != 3:
                print('--cells: no multi-block size (give X,Y,Z or a manifest entry with size.blocks)')
                return 2
        whole = set(a.whole_groups)
        boxes = collision_boxes(bb, off)
        if boxes:
            cdata = {'id': a.id, 'unit': 'block px, north-facing model (MachineShapeData order x1,y1,z1,x2,y2,z2)',
                     'boxes': boxes}
            if cells:
                per = {}
                for i, cb in enumerate(boxes):
                    box_el = {'from': cb[:3], 'to': cb[3:], 'faces': {}}
                    for cell, pieces in A.slice_cells([box_el], (0, 0, 0), cells).items():
                        cx, cy, cz = cell % cells[0], cell // (cells[0] * cells[2]), (cell // cells[0]) % cells[2]
                        for pc in pieces:
                            per.setdefault(str(cell), []).append(
                                [r4(pc['from'][0] - 16 * cx), r4(pc['from'][1] - 16 * cy), r4(pc['from'][2] - 16 * cz),
                                 r4(pc['to'][0] - 16 * cx), r4(pc['to'][1] - 16 * cy), r4(pc['to'][2] - 16 * cz)])
                cdata['cells'] = {k: per[k] for k in sorted(per, key=int)}
                summary['collision_cells'] = cdata['cells']
            if a.compact and cells:
                k, anc = compact_transform(cells)
                dst = (8.0, 0.0, 8.0)
                cdata['compact'] = [[r4(dst[i % 3] + (v - anc[i % 3]) * k) for i, v in enumerate(cb)] for cb in boxes]
                summary['collision_compact'] = cdata['compact']
            with open(os.path.join(out, 'collision.json'), 'w', encoding='utf-8') as fh:
                json.dump(cdata, fh, indent=1)
                fh.write('\n')
            summary['collision_boxes'] = boxes
        models = {}
        whole_models = {}      # key -> elements in whole-machine block px (for compact forms and the item)
        if a.split_groups or target == 'animated_block':
            if bb.loose_cubes:
                models['body'] = [element_json(c, bb, keys, off, None) for c in bb.loose_cubes
                                  if c.get('visibility') is not False]
            for g in static_roots:
                if g.export is False:
                    continue
                key = A.snake(g.name) if a.split_groups else 'body'
                els = [element_json(c, bb, keys, off, hint_for(n)) for c, n in cubes_with_hints(g)]
                whole_models.setdefault(key, []).extend(els)
                if cells and g.name not in whole:
                    for cell, cel in cell_elements(bb, keys, off, [g], cells).items():
                        models.setdefault(f'{key}_c{cell}', []).extend(cel)
                elif cells:
                    models.setdefault(f'{key}_c0', []).extend(els)      # kept whole on the controller
                else:
                    models.setdefault(key, []).extend(els)
        else:
            els = [element_json(c, bb, keys, off, None) for c in bb.loose_cubes if c.get('visibility') is not False]
            for g in static_roots:
                if g.export is not False:
                    els += [element_json(c, bb, keys, off, hint_for(n)) for c, n in cubes_with_hints(g)]
            models[None] = els
        if cells:
            summary['cell_elements'] = {k: len(v) for k, v in sorted(models.items()) if k}
            rec, hard = A.CUBE_BUDGET.get('block_multiblock')
            for k, v in models.items():
                if len(v) > hard:
                    print(f'ERROR: {k}: {len(v)} elements after slicing (hard budget {hard})')
                    return 1
        if a.compact and cells:
            k, anc = compact_transform(cells)
            for key, els in list(whole_models.items()):
                models[f'compact_{key}'] = [scaled_json(e, k, anc) for e in els]
        for key, els in models.items():
            path = model_dir if key is None else f'{model_dir}/{key}'
            write_model(path, model_json(els, bb, keys, tex_dir, names, bb.display), out_res, written)
        ids = []
        ber_whole = {}
        centred = {}
        for g in anim:
            els = [element_json(c, bb, keys, off, hint_for(n)) for c, n in cubes_with_hints(g)]
            ber_whole[g.name] = els
            path = f'{model_dir}/ber_{part_name(g.name)}'
            model_els = els
            if any(v < -16 or v > 32 for e in els for v in e['from'] + e['to']):
                # a part reaching past -16..32 (a rotor high on a tower) cannot load in place: model it around its
                # pivot instead, moved so the pivot is the block centre (8, 8, 8); the renderer translates to the pivot
                pv = [g.origin[k] + off[k] for k in range(3)]
                shift = [8 - pv[k] for k in range(3)]
                model_els = [moved_json(e, shift) for e in els]
                centred[g.name] = [r4(v) for v in shift]
                print(f'note: ber_{part_name(g.name)} leaves -16..32 in place: modelled around its pivot {pv} '
                      f'(moved by {centred[g.name]} px; draw it at the pivot, then translate by -0.5 block)')
            write_model(path, model_json(model_els, bb, keys, tex_dir, names), out_res, written)
            ids.append(f'starhaven:{path}')
            if a.compact and cells:
                k, anc = compact_transform(cells)
                write_model(f'{path}_compact', model_json([scaled_json(e, k, anc) for e in els], bb, keys, tex_dir, names),
                            out_res, written)
            n = len(els)
            rec, hard = A.CUBE_BUDGET['ber_part']
            if n > rec:
                print(f'warning: ber_{g.name}: {n} elements (recommended ≤ {rec}, hard {hard})')
        if a.item:
            # the inventory model: the named groups at rest, whole machine (scaled into one block for a multi-block)
            els = []
            for gname in a.item:
                if gname in ber_whole:
                    els += ber_whole[gname]
                elif A.snake(gname) in whole_models:
                    els += whole_models[A.snake(gname)]
                else:
                    print(f'--item: no group "{gname}"')
                    return 2
            if cells:
                k, anc = compact_transform(cells)
                els = [scaled_json(e, k, anc) for e in els]
            display = bb.display
            if a.item_display:
                with open(a.item_display, encoding='utf-8') as fh:
                    display = json.load(fh).get('display') or display
            write_model(f'{model_dir}/item', model_json(els, bb, keys, tex_dir, names, display), out_res, written)
            summary['item_elements'] = len(els)
        bad = []
        for rel in written:
            if rel.endswith('.json'):
                with open(os.path.join(out_res, rel)) as fh:
                    e, _ = A.check_json_model(json.load(fh), rel)
                bad += e
        if bad:
            print('ERROR: generated models break the vanilla rules:', *bad, sep='\n  ')
            return 1
        summary['models'] = [r for r in written if r.endswith('.json')]
        summary['model_ids'] = [('starhaven:' + r.split('models/', 1)[1][:-5]) for r in summary['models']]
        if anim:
            os.makedirs(out_java, exist_ok=True)
            cls, code = parts_java(bb, name, a.java_package, src, ids, anim, off)
            with open(os.path.join(out_java, cls + '.java'), 'w') as fh:
                fh.write(code)
            with open(os.path.join(out_java, 'BerKeyframes.java'), 'w') as fh:
                fh.write(BER_KEYFRAMES.format(pkg=a.java_package))
            java_files += [cls + '.java', 'BerKeyframes.java']
            summary['ber_parts'] = [{'group': g.name, 'model': i, 'pivot_px': [r4(g.origin[k] + off[k]) for k in range(3)],
                                     'rest_rotation': g.rotation, 'model_centred_on_pivot': g.name in centred}
                                    for g, i in zip(anim, ids)]
    else:
        names = texture_names(bb, name, 'entity')
        write_textures(bb, names, a.texture_dir or 'entity', out_res, written)
        main_tex = bb.textures[0] if bb.textures else None
        tw, th = (int(main_tex.uv_size[0]), int(main_tex.uv_size[1])) if main_tex else bb.res
        os.makedirs(out_java, exist_ok=True)
        cls, code, boxes, locs = entity_java(bb, name, a.java_package, src, tw, th)
        with open(os.path.join(out_java, cls + '.java'), 'w') as fh:
            fh.write(code)
        java_files.append(cls + '.java')
        if bb.animations:
            acls, acode = animations_java(bb, name, a.java_package, src)
            with open(os.path.join(out_java, acls + '.java'), 'w') as fh:
                fh.write(acode)
            java_files.append(acls + '.java')
        summary['boxes'] = boxes
        summary['parts'] = ['/'.join(g.path()) for g in bb.groups()]
        summary['locators_model_px'] = {n.lower(): list(p) for n, p in locs}
        summary['animations'] = [{'name': A.snake(x.get('name', '')), 'length_s': x.get('length'), 'loop': x.get('loop')}
                                 for x in bb.animations]
    summary['resources'] = written
    summary['java'] = [os.path.join('java', *a.java_package.split('.'), j) for j in java_files]
    with open(os.path.join(out, 'import_summary.json'), 'w') as fh:
        json.dump(summary, fh, indent=1)
        fh.write('\n')
    print(f'imported {a.id} as {target} into {os.path.relpath(out, os.getcwd())}: {len(written)} resource file(s), '
          f'{len(java_files)} Java file(s)')
    if a.install:
        return install(a, out_res, written, summary)
    return 0


def install(a, out_res, written, summary):
    clash = [r for r in written if os.path.exists(os.path.join(A.RES, r))]
    if clash and not a.replace:
        print('not installed: these files exist (validate the replacement in game first, then use --replace):',
              *clash, sep='\n  ')
        return 1
    for r in written:
        dst = os.path.join(A.RES, r)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copy2(os.path.join(out_res, r), dst)
    name = A.id_path(a.id)
    arch = os.path.join(A.ROOT, 'art_src', name)
    os.makedirs(arch, exist_ok=True)
    shutil.copy2(a.bbmodel, os.path.join(arch, os.path.basename(a.bbmodel)))
    reg_path = os.environ.get('STARHAVEN_EXTERNAL_ASSETS') or A.EXTERNAL_REGISTRY
    reg = {'version': 1, 'assets': []}
    if os.path.exists(reg_path):
        with open(reg_path, encoding='utf-8') as fh:
            reg = json.load(fh)
    paths = sorted({os.path.relpath(os.path.join(A.RES, r), A.ROOT).replace(os.sep, '/') for r in written})
    ent = next((e for e in reg['assets'] if e.get('id') == a.id), None)
    if ent is None:
        ent = {'id': a.id}
        reg['assets'].append(ent)
    ent['paths'] = sorted(set(ent.get('paths', [])) | set(paths))
    ent['source'] = summary['archived_as']
    ent['revision'] = summary['revision']
    ent['integrated'] = summary['imported']
    reg['assets'].sort(key=lambda e: e.get('id', ''))
    with open(reg_path, 'w', encoding='utf-8') as fh:
        json.dump(reg, fh, indent=1, ensure_ascii=False)
        fh.write('\n')
    print(f'installed {len(written)} file(s); archived {os.path.relpath(arch, A.ROOT)}/{os.path.basename(a.bbmodel)}; '
          f'{len(paths)} path(s) protected in {os.path.relpath(reg_path, A.ROOT)}')
    if summary.get('java'):
        print('generated Java is NOT installed — wire it by hand (INTEGRATION_GUIDE step 6):', *summary['java'], sep='\n  ')
    return 0


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('bbmodel')
    ap.add_argument('--id', required=True, help='registry id, starhaven:<name>')
    ap.add_argument('--target', choices=['block', 'item', 'animated_block', 'entity'])
    ap.add_argument('--split-groups', action='store_true', help='one model per top-level group (state parts)')
    ap.add_argument('--cells', nargs='?', const='manifest',
                    help='multi-block: slice the still models per cell (<model>_c<i>, cell-local px); X,Y,Z blocks or '
                         'the manifest size.blocks')
    ap.add_argument('--whole-groups', nargs='*', default=[],
                    help='with --cells: groups kept whole on the controller as <group>_c0 (state parts of cell 0)')
    ap.add_argument('--ber-groups', nargs='*', default=[],
                    help='extra top-level groups drawn by the renderer (ber_<group>.json) though not keyframed')
    ap.add_argument('--compact', action='store_true',
                    help='with --cells: also the compact form (compact_<model>, ber_<part>_compact), whole machine '
                         'scaled into one block')
    ap.add_argument('--item', nargs='*', help='write <model-dir>/item.json from these groups at rest')
    ap.add_argument('--item-display', help='take the item model\'s "display" block from this model JSON')
    ap.add_argument('--model-dir', help='model path under models/, e.g. block/machine/fabricator')
    ap.add_argument('--texture-dir', help='texture folder under textures/, e.g. block/machine')
    ap.add_argument('--java-package', default='com.starhaven.client.imported')
    ap.add_argument('--out', help='staging folder (default build/asset_import/<id>)')
    ap.add_argument('--manifest', help='manifest JSON (default: the project manifest)')
    ap.add_argument('--force', action='store_true', help='import despite validation errors (preview only)')
    ap.add_argument('--install', action='store_true', help='copy into src/main/resources, archive, protect')
    ap.add_argument('--replace', action='store_true', help='with --install: replace existing files')
    a = ap.parse_args(argv)
    if not A.ID_RE.match(a.id):
        print('id must be starhaven:<lowercase_snake_case>')
        return 2
    if a.install and a.force:
        print('--install refuses a --force import: fix the validation errors first')
        return 2
    return run(a)


if __name__ == '__main__':
    sys.exit(main())
