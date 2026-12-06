#!/usr/bin/env python3
"""Merges the asset manifest fragments into the machine-readable manifests (docs/assets/INTEGRATION_GUIDE.md).

    python3 tools/assets/build_manifest.py [--ids build/gametest/registry-ids.txt] [--check]

* public fragments ``docs/assets/manifest/*.json``        -> ``docs/assets/asset_manifest.json``
* spoiler fragments ``docs/spoilers/assets/manifest/*.json`` -> ``docs/spoilers/assets/asset_manifest_spoilers.json``

Checks every entry against the schema (docs/assets/TECHNICAL_STANDARDS.md, "Manifest"), that every id is a real
registry id (``build/gametest/registry-ids.txt`` written by ``./gradlew runGametest`` when present — the tool says
which source it used — else a scan of the sources), duplicates (within and across fragments), spoiler placement (a
``"spoiler": true`` entry in a public fragment is an error: it would leak) and that ``spec_doc`` names an existing
document with a ``### starhaven:<id>`` section. ``--check`` validates without writing. Exit 1 on any error.
Options for tests: ``--public-dir``, ``--spoiler-dir``, ``--out``, ``--spoiler-out``.
"""
import argparse
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402


def rel(p):
    return os.path.relpath(p, A.ROOT)


def merge(frag_dir, spoiler_dir_expected, ids, where_label):
    """(entries, errors, warnings) for one fragment directory."""
    errs, warns, entries, seen = [], [], [], {}
    frags = A.load_fragments(frag_dir) if os.path.isdir(frag_dir) else []
    if not frags:
        warns.append(f'{where_label}: no fragments in {rel(frag_dir)}')
    for path, assets in frags:
        where = f'{rel(path)}: '
        if not assets:
            warns.append(where + 'no "assets" list')
        for e in assets:
            ee, ww = A.validate_entry(e, where)
            errs += ee
            warns += ww
            if not isinstance(e, dict) or 'id' not in e:
                continue
            aid = e['id']
            if aid in seen:
                errs.append(f'{where}{aid}: duplicate id (also in {seen[aid]})')
                continue
            seen[aid] = rel(path)
            if ids is not None and A.ID_RE.match(aid) and aid not in ids:
                errs.append(f'{where}{aid}: not a registry id of this build')
            if e.get('spoiler') is True and not spoiler_dir_expected:
                errs.append(f'{where}{aid}: "spoiler": true in a PUBLIC fragment — move it to docs/spoilers/assets/manifest/')
            if e.get('spoiler') is False and spoiler_dir_expected:
                warns.append(f'{where}{aid}: "spoiler": false in a spoiler fragment')
            sd = e.get('spec_doc')
            if isinstance(sd, str):
                doc = os.path.join(A.ROOT, sd.split('#')[0])
                if not os.path.exists(doc):
                    warns.append(f'{where}{aid}: spec_doc {sd.split("#")[0]} does not exist (yet)')
                else:
                    with open(doc, encoding='utf-8') as fh:
                        if A.spec_section(fh.read(), aid) is None:
                            warns.append(f'{where}{aid}: no "### {aid}" section in {sd.split("#")[0]}')
                if not spoiler_dir_expected and 'spoilers' in sd:
                    errs.append(f'{where}{aid}: public entry points at a spoiler document')
            ad = e.get('anim_doc')
            if isinstance(ad, str):
                doc = os.path.join(A.ROOT, ad.split('#')[0])
                if not os.path.exists(doc):
                    warns.append(f'{where}{aid}: anim_doc {ad.split("#")[0]} does not exist (yet)')
                else:
                    with open(doc, encoding='utf-8') as fh:
                        if A.spec_section(fh.read(), aid) is None:
                            warns.append(f'{where}{aid}: no "### {aid}" section in {ad.split("#")[0]}')
                if not spoiler_dir_expected and 'spoilers' in ad:
                    errs.append(f'{where}{aid}: public entry points at a spoiler animation document')
            dw = (e.get('deliver') or {}).get('with')
            if dw and dw not in {x.get('id') for _, xs in frags for x in xs if isinstance(x, dict)}:
                warns.append(f'{where}{aid}: deliver.with {dw} is not in this manifest')
            e = dict(e)
            e['_fragment'] = rel(path)
            entries.append(e)
    order = {c: i for i, c in enumerate(sorted(A.ENUMS['category']))}
    prio = {'high': 0, 'medium': 1, 'low': 2}
    entries.sort(key=lambda x: (order.get(x.get('category'), 99), prio.get(x.get('priority'), 9), x.get('id', '')))
    return entries, errs, warns


def summary(entries):
    by = {}
    for e in entries:
        k = (e.get('category', '?'), e.get('priority', '?'))
        by[k] = by.get(k, 0) + 1
    cats = sorted({c for c, _ in by})
    return {c: {p: by.get((c, p), 0) for p in ('high', 'medium', 'low')} for c in cats}


def write(path, entries, frag_dir, id_source, spoiler):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    doc = {
        '_comment': ('GENERATED by tools/assets/build_manifest.py from ' + rel(frag_dir) + '/*.json — do not edit; edit '
                     'the fragments and rerun.' + (' SPOILERS — hand to the asset author without reading.' if spoiler else '')),
        'schema': 'docs/assets/TECHNICAL_STANDARDS.md#manifest',
        'registry_ids_from': id_source,
        'count': len(entries),
        'by_category_priority': summary(entries),
        'assets': entries,
    }
    with open(path, 'w', encoding='utf-8') as fh:
        json.dump(doc, fh, indent=1, ensure_ascii=False)
        fh.write('\n')


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--ids', help='registry-ids.txt to check ids against (default: build/gametest/registry-ids.txt)')
    ap.add_argument('--no-id-check', action='store_true', help='skip the registry id check')
    ap.add_argument('--check', action='store_true', help='validate only, write nothing')
    ap.add_argument('--public-dir', default=os.path.join(A.DOCS_ASSETS, 'manifest'))
    ap.add_argument('--spoiler-dir', default=os.path.join(A.SPOILER_ASSETS, 'manifest'))
    ap.add_argument('--out', default=A.MANIFEST_OUT)
    ap.add_argument('--spoiler-out', default=A.SPOILER_MANIFEST_OUT)
    ap.add_argument('--quiet-warnings', action='store_true', help='print only the warning count')
    a = ap.parse_args(argv)

    ids, id_source = (None, 'not checked') if a.no_id_check else A.registry_ids(a.ids)
    print(f'registry ids: {id_source}' + (f', {len(ids)} ids' if ids is not None else ''))
    pub, e1, w1 = merge(a.public_dir, False, ids, 'public')
    spo, e2, w2 = merge(a.spoiler_dir, True, ids, 'spoilers')
    errs, warns = e1 + e2, w1 + w2
    pub_ids = {e['id'] for e in pub}
    for e in spo:
        if e['id'] in pub_ids:
            warns.append(f'{e["_fragment"]}: {e["id"]} is listed publicly too — make sure the public entry reveals nothing')
    if not a.quiet_warnings:
        for w in warns:
            print('warning:', w)
    for x in errs:
        print('ERROR:', x)
    print(f'{len(pub)} public assets, {len(spo)} spoiler assets; {len(errs)} errors, {len(warns)} warnings')
    for name, entries in (('public', pub), ('spoiler', spo)):
        if not entries:
            continue
        print(f'  {name} by category (high/medium/low):')
        for c, row in summary(entries).items():
            print(f'    {c:22s} {row["high"]:3d} {row["medium"]:3d} {row["low"]:3d}')
    if not a.check:
        if pub or os.path.isdir(a.public_dir):
            write(a.out, pub, a.public_dir, id_source, False)
            print('wrote', rel(a.out))
        if spo:
            write(a.spoiler_out, spo, a.spoiler_dir, id_source, True)
            print('wrote', rel(a.spoiler_out))
    return 1 if errs else 0


if __name__ == '__main__':
    sys.exit(main())
