#!/usr/bin/env python3
"""Integrates a delivered machine batch from the external artist — reproducibly, so a revision
(``incoming/<batch>_r2``) goes in the same way. docs/assets/INTEGRATION_GUIDE.md, steps 5-6 and 8.

    python3 tools/assets/integrate_batch.py <batch> [incoming/<batch>] [--install]
    python3 tools/assets/integrate_batch.py <batch> --shots build/machinepilot/screenshots [--out DIR]

``<batch>`` names an entry of ``BATCHES`` below (``b01_pilot_machines``, ``b02_power_storage`` …): per machine the
importer options its blockstate needs (state parts split per group, multi-blocks sliced per cell with their compact
forms, extra moving parts as ``ber_*``), the groups the item model shows at rest, the multipart blockstate we write
(when the batch replaces a plain cube blockstate) and any machine-specific step (b01: the turbine rotor split into hub
and blade). The delivery folder may be laid out ``<batch>/<id>/…`` or nested ``<batch>/<batch>/<id>/…`` (as unzipped);
both are found, nothing is copied.

Without ``--install`` it only stages (``build/asset_import/<id>/``, nothing in the project changes). ``--install``
copies the staged resources into ``src/main/resources`` (replacing earlier models), removes model files of these
machines that are no longer produced, writes the batch's blockstates and item models (ours, from the spec), archives
the sources in ``art_src/<id>/`` (``.bbmodel``, PNG pages, previews, notes), registers every installed path in
``art_src/external_assets.json`` (so the generators in tools/art and tools/data leave them alone) and updates
``MachineShapeData.java`` from the models' ``collision`` groups — this batch's entries replaced or added, every other
machine's kept as it is.

``--shots DIR`` turns the harness's ``pilot_*.png`` (MachinePilotShots) into ``docs/screenshots/<prefix>_integration/``
JPEGs and a contact sheet (``<prefix>`` = the batch name up to the first ``_``, e.g. ``b02``).
"""
import argparse
import datetime
import glob
import json
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402
import import_bbmodel as I  # noqa: E402

MODELS = 'assets/starhaven/models/block/machine'
SHAPES_JAVA = 'src/main/java/com/starhaven/block/MachineShapeData.java'
FACING_Y = {'north': 0, 'east': 90, 'south': 180, 'west': 270}


def split_rotor(batch_name):
    """b01: ber_rotor(_compact) -> ber_hub + ber_blade (the upright blade), each modelled around the rotor pivot at the
    block centre (8, 8, 8) — what WindTurbineRenderer draws (hub once, blade three times; a block model cannot hold the
    delivered 120/240 degree blades, which the artist approximated with stair-stepped boxes)."""
    hub_parts = ('prop_flange', 'spinner_shoulder', 'spinner_tip')
    full = json.load(open(staged_model('wind_turbine', 'ber_rotor')))           # already centred on the pivot
    comp = json.load(open(staged_model('wind_turbine', 'ber_rotor_compact')))   # in place, x 1/3
    s = json.load(open(os.path.join(stage_dir('wind_turbine'), 'import_summary.json')))
    pivot = next(p['pivot_px'] for p in s['ber_parts'] if p['group'] == 'rotor')
    k, anc = I.compact_transform([1, 3, 1])
    cpivot = [8 + (pivot[0] - anc[0]) * k, (pivot[1] - anc[1]) * k, 8 + (pivot[2] - anc[2]) * k]
    comp['elements'] = [I.moved_json(e, [8 - cpivot[i] for i in range(3)]) for e in comp['elements']]
    for src, suffix in ((full, ''), (comp, '_compact')):
        for part, keep in (('hub', lambda n: n in hub_parts), ('blade', lambda n: n.startswith('blade_0_'))):
            m = dict(src)
            m['elements'] = [e for e in src['elements'] if keep(e.get('name', ''))]
            with open(staged_model('wind_turbine', f'ber_{part}{suffix}'), 'w') as fh:
                json.dump(m, fh, indent=1)
                fh.write('\n')
    for suffix in ('', '_compact'):
        os.remove(staged_model('wind_turbine', f'ber_rotor{suffix}'))
    print(f'wind_turbine: rotor split into ber_hub/ber_blade (+ compact), pivot {pivot} -> block centre; '
          f'compact pivot {[round(v, 4) for v in cpivot]}')


LO, HI = [-99.0] * 3, [99.0] * 3
# b02: coplanar faces of the delivery that would z-fight in game, each removed by the smallest change that keeps the
# look: a cube's part buried inside a neighbour is clipped away (the texels it shows elsewhere are kept exactly), a
# mis-mirrored part is moved to mirror its twin, two crossing fan blades are 0.05 px apart in height.
# (machine, models, cube name, its delivered 'from' in block px or None for every cube of that name, op, argument)
B02_TIDY = [
    ('battery', ('body', 'item'), 'front_cheek', [12, 5, 1.75], 'move', [0.5, 0, 0]),   # east twin of [2..3.5]
    ('battery', ('body', 'item'), 'lid_latch', [12, 11.5, 2], 'move', [0.5, 0, 0]),     # (it overlapped the bezel)
    ('battery', ('body', 'item'), 'terminal_cap', [3, 15.5, 6], 'clip', (LO, [5, 99, 99])),    # 0.5 px inside the
    ('battery', ('body', 'item'), 'terminal_cap', [10.5, 15.5, 6], 'clip', ([11, -99, -99], HI)),  # top gland
    ('fuel_cell_generator', ('body', 'item'), 'fuel_line_upright', [12, 4, 14], 'clip', (LO, [99, 9.5, 99])),
    ('fuel_cell_generator', ('body', 'item'), 'fuel_line_elbow', [12, 9.5, 14], 'clip', (LO, [99, 99, 15.5])),
    ('fuel_cell_generator', ('body', 'item'), 'vent_gland_rail', None, 'clip', ([-99, 14.25, -99], HI)),
    ('fuel_cell_generator', ('ber_fan', 'item'), 'fan_blade', [8, 14.75, 6.05], 'move', [0, -0.05, 0]),
    ('fuel_cell_generator', ('ber_fan', 'item'), 'fan_blade', [6.05, 14.75, 8], 'move', [0, -0.05, 0]),
]


def tidy(table):
    """Applies a tidy table (see B02_TIDY) to the staged models; a cube that is not found (a revision fixed it) is
    reported, not an error."""
    def same(a, b):
        return all(abs(float(a[i]) - float(b[i])) < 1e-3 for i in range(3))

    for name, models, cube, frm, op, arg in table:
        for model in models:
            path = staged_model(name, model)
            m = json.load(open(path))
            hits = 0
            for i, e in enumerate(m['elements']):
                if e.get('name') != cube or (frm is not None and not same(e['from'], frm)):
                    continue
                hits += 1
                if op == 'move':
                    m['elements'][i] = I.moved_json(e, arg)
                else:
                    c = A.clip_element(e, [0, 0, 0], arg[0], arg[1])
                    c = {k: v for k, v in c.items() if k not in ('_src', 'origin')}
                    c['from'], c['to'] = [I.r4(v) for v in c['from']], [I.r4(v) for v in c['to']]
                    for f in c['faces'].values():
                        f['uv'] = [I.r4(v) for v in f['uv']]
                    m['elements'][i] = c
            with open(path, 'w') as fh:
                json.dump(m, fh, indent=1)
                fh.write('\n')
            print(f'{name}/{model}: {op} {cube} {frm or "(all)"}: {hits} cube(s)' + ('' if hits else ' — not found, skipped'))


def b02_post(batch_name):
    tidy(B02_TIDY)


# Per batch, per machine: importer options, the groups the item model shows at rest, and (``states``) the multipart
# blockstate to write: [(model under block/machine/<id>/, {property: value})], each layer once per facing. Without
# ``states`` the blockstate the project already has is kept (b01: written by the 7B pilot generator) and only protected.
BATCHES = {
    'b01_pilot_machines': {
        'machines': {
            'battery_bank': {'opts': ['--split-groups'], 'item': ['body', 'charge_3']},
            'oxygen_generator': {'opts': ['--split-groups'], 'item': ['body', 'water_2', 'oxygen_2_lit', 'lit', 'fan']},
            'fusion_reactor': {'opts': ['--split-groups', '--cells', '--whole-groups', 'lit', 'unlit', '--ber-groups', 'core',
                                        '--compact'], 'item': ['body', 'lit', 'ring_lower', 'ring_upper'],
                               'blockstates': ['fusion_reactor', 'fusion_reactor_part']},
            'wind_turbine': {'opts': ['--split-groups', '--cells', '--whole-groups', 'lit', 'unlit', '--compact'],
                             'item': ['body', 'lit', 'rotor'], 'blockstates': ['wind_turbine', 'wind_turbine_part']},
            'fabricator': {'opts': ['--split-groups', '--ber-groups', 'layer'], 'item': ['body', 'idle']},
        },
        'post': split_rotor,
    },
    'b02_power_storage': {
        'machines': {
            # body + lit/unlit (display, lamp and the glow strips between the cell plates); ber_fan in the vent stack
            'fuel_cell_generator': {'opts': ['--split-groups'], 'item': ['body', 'lit', 'fan'],
                                    'states': [('body', {}), ('lit', {'lit': True}), ('unlit', {'lit': False})]},
            # body + charge_0..4 (the gauge's four segments and the status lamp); ber_pulse on the front bus strap
            'battery': {'opts': ['--split-groups'], 'item': ['body', 'charge_4'],
                        'states': [('body', {})] + [(f'charge_{c}', {'charge': c}) for c in range(5)]},
        },
        'post': b02_post,
    },
}


def stage_dir(name):
    return os.path.join(A.ROOT, 'build', 'asset_import', name)


def staged_model(name, rel):
    return os.path.join(stage_dir(name), 'resources', MODELS, name, rel + '.json')


def asset_dir(folder, name):
    """The folder holding one asset's files: ``<batch>/<id>/``, the nested ``<batch>/<batch>/<id>/`` of an unzipped
    delivery, or any ``<id>`` folder below the batch."""
    for cand in (os.path.join(folder, name), os.path.join(folder, os.path.basename(os.path.normpath(folder)), name)):
        if os.path.isdir(cand):
            return cand
    found = sorted(p for p in glob.glob(os.path.join(folder, '**', name), recursive=True) if os.path.isdir(p))
    return found[0] if found else None


def source_of(folder, name):
    d = asset_dir(folder, name)
    if d is None:
        return None
    rev = sorted(glob.glob(os.path.join(d, f'{name}_r*.bbmodel')))
    return rev[-1] if rev else os.path.join(d, f'{name}.bbmodel')


def stage(batch, folder):
    cfg = BATCHES[batch]
    for name, m in cfg['machines'].items():
        src = source_of(folder, name)
        if src is None or not os.path.exists(src):
            print(f'{name}: no {name}.bbmodel under {folder}')
            return 2
        args = [src, '--id', f'starhaven:{name}', *m['opts'], '--model-dir', f'block/machine/{name}',
                '--texture-dir', 'block/machine', '--item', *m['item']]
        cur = os.path.join(A.RES, MODELS, name, 'item.json')
        if os.path.exists(cur):
            args += ['--item-display', cur]
        code = I.main(args)
        if code:
            print(f'{name}: import failed ({code})')
            return code
    if cfg.get('post'):
        cfg['post'](batch)
    return 0


def fmt(v):
    v = round(float(v), 5)
    return str(int(v)) if v == int(v) else repr(v)


def boxes_java(boxes):
    return 'new double[][]{' + ', '.join('{' + ', '.join(fmt(v) for v in b) + '}' for b in boxes) + '}'


ENTRY_RE = re.compile(r'^\s*Map\.entry\("([^"]+)", (new double\[\]\[\]\{.*\})\)\s*,?\s*$')


def existing_shapes():
    """[(key, java boxes literal)] of the current MachineShapeData.java, in order."""
    path = os.path.join(A.ROOT, SHAPES_JAVA)
    if not os.path.exists(path):
        return []
    out = []
    for line in open(path, encoding='utf-8'):
        m = ENTRY_RE.match(line)
        if m:
            out.append((m.group(1), m.group(2)))
    return out


def write_shapes(batch):
    new = {}
    for name in BATCHES[batch]['machines']:
        c = json.load(open(os.path.join(stage_dir(name), 'collision.json')))
        if 'cells' in c:
            for cell, boxes in c['cells'].items():
                new[f'{name}/{cell}'] = boxes_java(boxes)
            new[f'{name}/compact'] = boxes_java(c['compact'])
        else:
            new[name] = boxes_java(c['boxes'])
    mine = set(BATCHES[batch]['machines'])
    entries, done = [], set()
    for key, lit in existing_shapes():
        owner = key.split('/', 1)[0]
        if owner in mine:
            if owner not in done:            # this machine's shapes, freshly made, where its old ones stood
                entries += [(k, v) for k, v in new.items() if k.split('/', 1)[0] == owner]
                done.add(owner)
            continue
        entries.append((key, lit))
    entries += [(k, v) for k, v in new.items() if k.split('/', 1)[0] not in done]
    body = ',\n'.join(f'        Map.entry("{k}", {v})' for k, v in entries)
    src = f'''package com.starhaven.block;

import java.util.Map;

/**
 * Collision/selection boxes of the shaped machines, in model pixels for the north-facing block (rotated per facing by
 * {{@link MachineShapes}}). Keys: {{@code <block>}} for single-block machines, {{@code <block>/<cell>}} for a multi-block
 * cell (0 = controller), {{@code <block>/compact}} for the compact form of an old single-block machine.
 *
 * <p><b>GENERATED by tools/assets/integrate_batch.py</b> from the {{@code collision}} groups of the externally made models
 * (art_src/&lt;id&gt;/*.bbmodel; multi-blocks sliced per cell, compact = whole machine scaled into one block); each batch
 * replaces its own machines' entries and keeps the others — do not edit. Protected from the generators in tools/art by
 * art_src/external_assets.json.
 */
public final class MachineShapeData {{

    private MachineShapeData() {{}}

    public static final Map<String, double[][]> BOXES = Map.ofEntries(
{body}
    );
}}
'''
    with open(os.path.join(A.ROOT, SHAPES_JAVA), 'w') as fh:
        fh.write(src)
    print(f'wrote {SHAPES_JAVA} ({len(entries)} shapes, {len(new)} from {batch})')


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as fh:
        json.dump(obj, fh, indent=1)
        fh.write('\n')


def blockstate(name, states):
    """The multipart blockstate: every state layer once per horizontal facing, turned by the facing."""
    parts = []
    for f, y in FACING_Y.items():
        for model, when in states:
            apply = {'model': f'starhaven:block/machine/{name}/{model}'}
            if y:
                apply['y'] = y
            w = {'facing': f}
            w.update({k: str(v).lower() for k, v in when.items()})
            parts.append({'apply': apply, 'when': w})
    return {'multipart': parts}


def install(batch, folder):
    cfg = BATCHES[batch]
    reg_path = os.environ.get('STARHAVEN_EXTERNAL_ASSETS') or A.EXTERNAL_REGISTRY
    reg = json.load(open(reg_path, encoding='utf-8')) if os.path.exists(reg_path) else {'version': 1, 'assets': []}
    today = datetime.date.today().isoformat()
    for name, m in cfg['machines'].items():
        res = os.path.join(stage_dir(name), 'resources')
        staged = sorted(os.path.relpath(p, res) for p in glob.glob(os.path.join(res, '**', '*'), recursive=True)
                        if os.path.isfile(p))
        mdir = os.path.join(A.RES, MODELS, name)
        new_models = {os.path.basename(p) for p in staged if p.startswith(MODELS + '/' + name + '/')}
        for old in sorted(glob.glob(os.path.join(mdir, '*.json'))):
            if os.path.basename(old) not in new_models:
                os.remove(old)
                print(f'{name}: removed {os.path.relpath(old, A.ROOT)} (no longer produced)')
        for rel in staged:
            dst = os.path.join(A.RES, rel)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copyfile(os.path.join(res, rel), dst)
        if m.get('states'):
            write_json(os.path.join(A.RES, 'assets/starhaven/blockstates', name + '.json'), blockstate(name, m['states']))
            write_json(os.path.join(A.RES, 'assets/starhaven/models/item', name + '.json'),
                       {'parent': f'starhaven:block/machine/{name}/item'})
            print(f'{name}: wrote the multipart blockstate ({len(m["states"])} layers x 4 facings) and the item model')
        # sources
        arch = os.path.join(A.ROOT, 'art_src', name)
        os.makedirs(arch, exist_ok=True)
        for f in sorted(glob.glob(os.path.join(asset_dir(folder, name), '*'))):
            if os.path.isfile(f):
                shutil.copyfile(f, os.path.join(arch, os.path.basename(f)))
        for notes in (os.path.join(folder, 'notes.md'), os.path.join(folder, os.path.basename(os.path.normpath(folder)), 'notes.md')):
            if os.path.exists(notes):
                shutil.copyfile(notes, os.path.join(arch, f'{batch}_notes.md'))
        summary = json.load(open(os.path.join(stage_dir(name), 'import_summary.json')))
        paths = {f'src/main/resources/{MODELS}/{name}/'}
        paths |= {'src/main/resources/' + r for r in staged if not r.startswith(MODELS + '/')}
        for b in m.get('blockstates', [name]):
            paths.add(f'src/main/resources/assets/starhaven/blockstates/{b}.json')
        paths.add(f'src/main/resources/assets/starhaven/models/item/{name}.json')
        paths.add(SHAPES_JAVA)
        ent = next((e for e in reg['assets'] if e.get('id') == f'starhaven:{name}'), None)
        if ent is None:
            ent = {'id': f'starhaven:{name}'}
            reg['assets'].append(ent)
        ent['paths'] = sorted(set(ent.get('paths', [])) | paths)
        ent['source'] = f'art_src/{name}/{os.path.basename(summary["source"])}'
        ent['revision'] = summary['revision']
        ent['integrated'] = today
        ent['batch'] = batch
        print(f'{name}: installed {len(staged)} file(s), archived art_src/{name}/')
    reg['assets'].sort(key=lambda e: e.get('id', ''))
    with open(reg_path, 'w', encoding='utf-8') as fh:
        json.dump(reg, fh, indent=1, ensure_ascii=False)
        fh.write('\n')
    write_shapes(batch)


def shots(batch, src, out=None, width=1280, cols=4, thumb=(320, 180)):
    """pilot_*.png -> <out>/*.jpg (quality 88) + contact_sheet.jpg (file names under each thumbnail)."""
    from PIL import Image, ImageDraw
    out = out or os.path.join(A.ROOT, 'docs', 'screenshots', batch.split('_')[0] + '_integration')
    os.makedirs(out, exist_ok=True)
    files = sorted(glob.glob(os.path.join(src, 'pilot_*.png')))
    if not files:
        print(f'no pilot_*.png in {src}')
        return 2
    names = []
    for f in files:
        name = os.path.basename(f)[len('pilot_'):-len('.png')]
        im = Image.open(f).convert('RGB')
        if im.width > width:
            im = im.resize((width, round(im.height * width / im.width)), Image.LANCZOS)
        im.save(os.path.join(out, name + '.jpg'), quality=88)
        names.append(name)
    rows = (len(names) + cols - 1) // cols
    tw, th = thumb
    sheet = Image.new('RGB', (cols * tw, rows * (th + 16)), (24, 26, 32))
    d = ImageDraw.Draw(sheet)
    for i, name in enumerate(names):
        im = Image.open(os.path.join(out, name + '.jpg'))
        im.thumbnail((tw, th))
        x, y = (i % cols) * tw, (i // cols) * (th + 16)
        sheet.paste(im, (x, y))
        d.text((x + 4, y + th + 2), name, fill=(220, 224, 232))
    sheet.save(os.path.join(out, 'contact_sheet.jpg'), quality=85)
    print(f'{len(names)} shot(s) + contact_sheet.jpg -> {os.path.relpath(out, A.ROOT)}')
    return 0


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('batch', choices=sorted(BATCHES))
    ap.add_argument('folder', nargs='?', help='the delivery folder (default incoming/<batch>)')
    ap.add_argument('--install', action='store_true')
    ap.add_argument('--shots', metavar='DIR', help='convert MachinePilotShots screenshots (pilot_*.png) in DIR')
    ap.add_argument('--out', help='with --shots: output folder (default docs/screenshots/<prefix>_integration)')
    a = ap.parse_args(argv)
    if a.shots:
        return shots(a.batch, a.shots, a.out)
    folder = a.folder or os.path.join(A.ROOT, 'incoming', a.batch)
    code = stage(a.batch, folder)
    if code or not a.install:
        return code
    install(a.batch, folder)
    return 0


if __name__ == '__main__':
    sys.exit(main())
