#!/usr/bin/env python3
"""Stages and installs a delivered batch of block textures (docs/assets/INTEGRATION_GUIDE.md, "Block textures").

    python3 tools/assets/import_textures.py incoming/t01_moon                      # validate + stage + compare sheet
    python3 tools/assets/import_textures.py incoming/t01_moon --install --replace  # after the in-game check

1. Runs ``validate_delivery.py`` on the batch folder; any error stops the import (``--force`` stages anyway for a
   look, never with ``--install``).
2. Stages every delivered PNG (and ``.png.mcmeta``) of a ``png_texture`` asset under
   ``build/asset_import/textures/<batch>/resources/`` at its final path (the spec's ``texture.files[<name>].path``,
   which is today's path: file names never change), and writes ``compare_<batch>.png`` (before/after per block, the
   seamless faces also tiled 3 x 3) and ``import_summary.json`` there.
3. ``--install`` copies the staged files into ``src/main/resources`` (they exist already, so ``--replace`` is required
   too), archives the delivered folder of each block in ``art_src/<block>/`` and registers every installed path in
   ``art_src/external_assets.json`` (``STARHAVEN_EXTERNAL_ASSETS`` points at another registry), so the generators in
   tools/art skip those files from then on (tools/art/external_guard.py).

The manifest is ``<batch>/manifest.json`` (as handed out with the batch) or ``--manifest``, else the project manifest.
"""
import argparse
import datetime
import json
import os
import re
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402
import validate_delivery as V  # noqa: E402

CHANGES_RE = re.compile(r'^CHANGES_r(\d+)\.md$', re.I)


def load_manifest(batch, path):
    mpath = path or os.path.join(batch, 'manifest.json')
    if os.path.exists(mpath):
        with open(mpath, encoding='utf-8') as fh:
            return {e['id']: e for e in json.load(fh).get('assets', []) if isinstance(e, dict) and 'id' in e}
    return A.load_manifest(spoilers=True)


def collect(batch, manifest):
    """{asset id: {"entry", "files": [(delivered path, spec name, final resource path)], "folder"}} of the batch."""
    out = {}
    for root, _, names in os.walk(batch):
        if '/reference' in root.replace(os.sep, '/')[len(batch):]:
            continue
        for n in sorted(names):
            if not n.endswith('.png'):
                continue
            p = os.path.join(root, n)
            e = V.match_entry(p, batch, manifest)
            if not e or (e.get('deliver') or {}).get('format') != A.TEXTURE_FORMAT:
                continue
            spec = A.texture_specs(e).get(n)
            if spec is None:
                continue
            slot = out.setdefault(e['id'], {'entry': e, 'files': [], 'folder': root})
            slot['files'].append((p, n, spec['path']))
            if os.path.exists(p + '.mcmeta'):
                slot['files'].append((p + '.mcmeta', n + '.mcmeta', spec['path'] + '.mcmeta'))
    return out


def revision(folder):
    revs = [int(m.group(1)) for m in (CHANGES_RE.match(f) for f in os.listdir(folder)) if m]
    return f'r{max(revs)}' if revs else 'r1'


def compare_sheet(assets, out_res, path, title):
    groups = []
    for aid, slot in sorted(assets.items()):
        items = []
        for _, n, final in slot['files']:
            if not n.endswith('.png'):
                continue
            spec = A.texture_specs(slot['entry']).get(n) or {}
            tile = spec.get('tiling') in ('seamless', 'seamless_x')
            before = os.path.join(A.RES, final)
            if os.path.exists(before):
                items.append((n[:-4] + ' (before)', before, tile))
            items.append((n[:-4] + ' (after)', os.path.join(out_res, final), tile))
        groups.append((aid, items))
    if groups:
        A.contact_sheet(groups, path, title=title)


def install(assets, out_res, written, replace, today):
    clash = [r for r in written if os.path.exists(os.path.join(A.RES, r))]
    if clash and not replace:
        print('not installed: these textures exist (check the staged ones in game first, then use --replace):',
              *clash[:20], sep='\n  ')
        return 1
    for r in written:
        dst = os.path.join(A.RES, r)
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        shutil.copy2(os.path.join(out_res, r), dst)
    reg_path = os.environ.get('STARHAVEN_EXTERNAL_ASSETS') or A.EXTERNAL_REGISTRY
    reg = {'version': 1, 'assets': []}
    if os.path.exists(reg_path):
        with open(reg_path, encoding='utf-8') as fh:
            reg = json.load(fh)
    for aid, slot in sorted(assets.items()):
        name = A.id_path(aid)
        arch = os.path.join(A.ROOT, 'art_src', name)
        os.makedirs(arch, exist_ok=True)
        for f in os.listdir(slot['folder']):
            src = os.path.join(slot['folder'], f)
            if os.path.isfile(src):
                shutil.copy2(src, os.path.join(arch, f))
        paths = sorted({os.path.relpath(os.path.join(A.RES, final), A.ROOT).replace(os.sep, '/')
                        for _, _, final in slot['files']})
        ent = next((x for x in reg['assets'] if x.get('id') == aid), None)
        if ent is None:
            ent = {'id': aid}
            reg['assets'].append(ent)
        ent['paths'] = sorted(set(ent.get('paths', [])) | set(paths))
        ent['source'] = os.path.relpath(arch, A.ROOT).replace(os.sep, '/') + '/'
        ent['revision'] = revision(slot['folder'])
        ent['integrated'] = today
    reg['assets'].sort(key=lambda x: x.get('id', ''))
    os.makedirs(os.path.dirname(os.path.abspath(reg_path)), exist_ok=True)
    with open(reg_path, 'w', encoding='utf-8') as fh:
        json.dump(reg, fh, indent=1, ensure_ascii=False)
        fh.write('\n')
    print(f'installed {len(written)} file(s) of {len(assets)} block(s); archived in art_src/<block>/; paths protected '
          f'in {os.path.relpath(reg_path, A.ROOT) if reg_path.startswith(A.ROOT) else reg_path}')
    return 0


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('batch', help='incoming/<batch> folder with one sub-folder per block')
    ap.add_argument('--manifest', help='manifest JSON (default: <batch>/manifest.json, else the project manifest)')
    ap.add_argument('--out', help='staging folder (default build/asset_import/textures/<batch>)')
    ap.add_argument('--force', action='store_true', help='stage despite validation errors (to look at them only)')
    ap.add_argument('--install', action='store_true', help='copy into src/main/resources, archive, protect')
    ap.add_argument('--replace', action='store_true', help='with --install: replace the existing textures')
    a = ap.parse_args(argv)
    batch = os.path.abspath(a.batch)
    if not os.path.isdir(batch):
        print('not a folder:', a.batch)
        return 2
    if a.install and a.force:
        print('--install refuses a --force import: fix the validation errors first')
        return 2
    name = os.path.basename(batch.rstrip(os.sep))
    out = os.path.abspath(a.out or os.path.join(A.ROOT, 'build', 'asset_import', 'textures', name))
    vargs = [batch] + (['--manifest', a.manifest] if a.manifest else [])
    code = V.main(vargs)
    if code and not a.force:
        print(f'not imported: {name} has validation errors (see {os.path.join(a.batch, "VALIDATION_REPORT.md")})')
        return 1
    manifest = load_manifest(batch, a.manifest)
    assets = collect(batch, manifest)
    if not assets:
        print('no block textures of the manifest found in', a.batch)
        return 1
    out_res = os.path.join(out, 'resources')
    if os.path.exists(out_res):
        shutil.rmtree(out_res)
    written = []
    for slot in assets.values():
        for src, _, final in slot['files']:
            dst = os.path.join(out_res, final)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(src, dst)
            written.append(final)
    sheet = os.path.join(out, f'compare_{name}.png')
    compare_sheet(assets, out_res, sheet, f'{name}: before / after (6 x; seamless faces tiled 3 x 3)')
    today = datetime.date.today().isoformat()
    summary = {'batch': name, 'imported': today, 'validated': code == 0,
               'assets': {aid: {'files': [final for _, _, final in s['files']], 'revision': revision(s['folder'])}
                          for aid, s in sorted(assets.items())},
               'not_delivered': {aid: [f for f in (e.get('deliver') or {}).get('files', [])
                                       if not os.path.exists(os.path.join(batch, f))]
                                 for aid, e in manifest.items()
                                 if aid in assets and (e.get('deliver') or {}).get('format') == A.TEXTURE_FORMAT}}
    summary['not_delivered'] = {k: v for k, v in summary['not_delivered'].items() if v}
    os.makedirs(out, exist_ok=True)
    with open(os.path.join(out, 'import_summary.json'), 'w', encoding='utf-8') as fh:
        json.dump(summary, fh, indent=1)
        fh.write('\n')
    print(f'staged {len(written)} file(s) of {len(assets)} block(s) in {os.path.relpath(out, os.getcwd())}; '
          f'compare sheet {os.path.relpath(sheet, os.getcwd())}')
    if a.install:
        return install(assets, out_res, written, a.replace, today)
    return 0


if __name__ == '__main__':
    sys.exit(main())
