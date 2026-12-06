#!/usr/bin/env python3
"""Integrates batch b01_pilot_machines (the five pilot machines from the external artist) — reproducibly, so a
revision (``incoming/b01_pilot_machines_r2``) goes in the same way. docs/assets/INTEGRATION_GUIDE.md, steps 5-6.

    python3 tools/assets/integrate_b01.py [incoming/b01_pilot_machines] [--install]

Without ``--install`` it only stages (``build/asset_import/<id>/``, nothing in the project changes). For each machine
it runs ``import_bbmodel.py`` with the options its blockstate needs (state parts split per group; the Fusion Reactor
and Wind Turbine sliced per multi-block cell with their compact forms; the moving parts as ``ber_*`` models; the item
model from the machine at rest), then the one machine-specific step: the turbine rotor is split into its hub and one
blade (``ber_hub``/``ber_blade``, the renderer draws the blade three times 120 degrees apart — a block model cannot hold
the delivered 120/240 degree blades, which the artist approximated with stair-stepped boxes).

``--install`` copies the staged resources into ``src/main/resources`` (replacing the generated 7B pilot models), removes
model files of these machines that are no longer produced, archives the sources in ``art_src/<id>/`` (``.bbmodel``,
PNG pages, animation metadata, the inventory icons, the batch notes), registers every installed path in
``art_src/external_assets.json`` (so ``tools/art/generate_machine_models.py`` leaves them alone) and rewrites
``MachineShapeData.java`` from the models' ``collision`` groups.
"""
import argparse
import datetime
import glob
import json
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402
import import_bbmodel as I  # noqa: E402

BATCH = 'b01_pilot_machines'
MODELS = 'assets/starhaven/models/block/machine'
# per machine: importer options and the groups shown by the item model
MACHINES = {
    'battery_bank': (['--split-groups'], ['body', 'charge_3']),
    'oxygen_generator': (['--split-groups'], ['body', 'water_2', 'oxygen_2_lit', 'lit', 'fan']),
    'fusion_reactor': (['--split-groups', '--cells', '--whole-groups', 'lit', 'unlit', '--ber-groups', 'core', '--compact'],
                       ['body', 'lit', 'ring_lower', 'ring_upper']),
    'wind_turbine': (['--split-groups', '--cells', '--whole-groups', 'lit', 'unlit', '--compact'], ['body', 'lit', 'rotor']),
    'fabricator': (['--split-groups', '--ber-groups', 'layer'], ['body', 'idle']),
}
# blocks whose blockstate / item model belong to each machine (ours, unchanged, but protected with the set)
BLOCKSTATES = {'fusion_reactor': ['fusion_reactor', 'fusion_reactor_part'], 'wind_turbine': ['wind_turbine', 'wind_turbine_part']}
HUB = ('prop_flange', 'spinner_shoulder', 'spinner_tip')
SHAPES_JAVA = 'src/main/java/com/starhaven/block/MachineShapeData.java'


def stage_dir(name):
    return os.path.join(A.ROOT, 'build', 'asset_import', name)


def staged_model(name, rel):
    return os.path.join(stage_dir(name), 'resources', MODELS, name, rel + '.json')


def split_rotor():
    """ber_rotor(_compact) -> ber_hub + ber_blade (the upright blade), each modelled around the rotor pivot at the
    block centre (8, 8, 8) — what WindTurbineRenderer draws (hub once, blade three times)."""
    full = json.load(open(staged_model('wind_turbine', 'ber_rotor')))           # already centred on the pivot
    comp = json.load(open(staged_model('wind_turbine', 'ber_rotor_compact')))   # in place, x 1/3
    s = json.load(open(os.path.join(stage_dir('wind_turbine'), 'import_summary.json')))
    pivot = next(p['pivot_px'] for p in s['ber_parts'] if p['group'] == 'rotor')
    k, anc = I.compact_transform([1, 3, 1])
    cpivot = [8 + (pivot[0] - anc[0]) * k, (pivot[1] - anc[1]) * k, 8 + (pivot[2] - anc[2]) * k]
    comp['elements'] = [I.moved_json(e, [8 - cpivot[i] for i in range(3)]) for e in comp['elements']]
    out = []
    for src, suffix in ((full, ''), (comp, '_compact')):
        for part, keep in (('hub', lambda n: n in HUB), ('blade', lambda n: n.startswith('blade_0_'))):
            m = dict(src)
            m['elements'] = [e for e in src['elements'] if keep(e.get('name', ''))]
            path = staged_model('wind_turbine', f'ber_{part}{suffix}')
            with open(path, 'w') as fh:
                json.dump(m, fh, indent=1)
                fh.write('\n')
            out.append(path)
    for suffix in ('', '_compact'):
        os.remove(staged_model('wind_turbine', f'ber_rotor{suffix}'))
    print(f'wind_turbine: rotor split into ber_hub/ber_blade (+ compact), pivot {pivot} -> block centre; '
          f'compact pivot {[round(v, 4) for v in cpivot]}')
    return out


def stage(batch):
    for name, (opts, item) in MACHINES.items():
        src = os.path.join(batch, name, f'{name}.bbmodel')
        rev = sorted(glob.glob(os.path.join(batch, name, f'{name}_r*.bbmodel')))
        if rev:
            src = rev[-1]
        args = [src, '--id', f'starhaven:{name}', *opts, '--model-dir', f'block/machine/{name}',
                '--texture-dir', 'block/machine', '--item', *item]
        cur = os.path.join(A.RES, MODELS, name, 'item.json')
        if os.path.exists(cur):
            args += ['--item-display', cur]
        code = I.main(args)
        if code:
            print(f'{name}: import failed ({code})')
            return code
    split_rotor()
    return 0


def fmt(v):
    v = round(float(v), 5)
    return str(int(v)) if v == int(v) else repr(v)


def boxes_java(boxes):
    return 'new double[][]{' + ', '.join('{' + ', '.join(fmt(v) for v in b) + '}' for b in boxes) + '}'


def write_shapes():
    entries = []
    for name in MACHINES:
        c = json.load(open(os.path.join(stage_dir(name), 'collision.json')))
        if 'cells' in c:
            for cell, boxes in c['cells'].items():
                entries.append((f'{name}/{cell}', boxes))
            entries.append((f'{name}/compact', c['compact']))
        else:
            entries.append((name, c['boxes']))
    body = ',\n'.join(f'        Map.entry("{k}", {boxes_java(b)})' for k, b in entries)
    src = f'''package com.starhaven.block;

import java.util.Map;

/**
 * Collision/selection boxes of the shaped machines, in model pixels for the north-facing block (rotated per facing by
 * {{@link MachineShapes}}). Keys: {{@code <block>}} for single-block machines, {{@code <block>/<cell>}} for a multi-block
 * cell (0 = controller), {{@code <block>/compact}} for the compact form of an old single-block machine.
 *
 * <p><b>GENERATED by tools/assets/integrate_b01.py</b> from the {{@code collision}} groups of the externally made models
 * (art_src/&lt;id&gt;/*.bbmodel, batch b01_pilot_machines; multi-blocks sliced per cell, compact = whole machine scaled
 * into one block) — do not edit. Protected from tools/art/generate_machine_models.py by art_src/external_assets.json.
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
    print(f'wrote {SHAPES_JAVA} ({len(entries)} shapes)')


def install(batch):
    reg_path = os.environ.get('STARHAVEN_EXTERNAL_ASSETS') or A.EXTERNAL_REGISTRY
    reg = json.load(open(reg_path, encoding='utf-8')) if os.path.exists(reg_path) else {'version': 1, 'assets': []}
    today = datetime.date.today().isoformat()
    for name in MACHINES:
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
        # sources
        arch = os.path.join(A.ROOT, 'art_src', name)
        os.makedirs(arch, exist_ok=True)
        for f in sorted(glob.glob(os.path.join(batch, name, '*'))):
            shutil.copyfile(f, os.path.join(arch, os.path.basename(f)))
        notes = os.path.join(batch, 'notes.md')
        if os.path.exists(notes):
            shutil.copyfile(notes, os.path.join(arch, f'{BATCH}_notes.md'))
        summary = json.load(open(os.path.join(stage_dir(name), 'import_summary.json')))
        paths = {f'src/main/resources/{MODELS}/{name}/'}
        paths |= {'src/main/resources/' + r for r in staged if not r.startswith(MODELS + '/')}
        for b in BLOCKSTATES.get(name, [name]):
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
        ent['batch'] = BATCH
        print(f'{name}: installed {len(staged)} file(s), archived art_src/{name}/')
    reg['assets'].sort(key=lambda e: e.get('id', ''))
    with open(reg_path, 'w', encoding='utf-8') as fh:
        json.dump(reg, fh, indent=1, ensure_ascii=False)
        fh.write('\n')
    write_shapes()


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('batch', nargs='?', default=os.path.join(A.ROOT, 'incoming', BATCH))
    ap.add_argument('--install', action='store_true')
    a = ap.parse_args(argv)
    code = stage(a.batch)
    if code or not a.install:
        return code
    install(a.batch)
    return 0


if __name__ == '__main__':
    sys.exit(main())
