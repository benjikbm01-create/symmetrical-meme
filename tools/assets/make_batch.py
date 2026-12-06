#!/usr/bin/env python3
"""Writes a self-contained batch bundle for the external asset author (docs/assets/INTEGRATION_GUIDE.md, step 1-2).

    python3 tools/assets/make_batch.py starhaven:fabricator starhaven:battery_bank --name b01_power
    python3 tools/assets/make_batch.py power_generation --name b02_power        # a whole category
    python3 tools/assets/make_batch.py high:wildlife --name b03_wildlife         # priority:category
    python3 tools/assets/make_batch.py starhaven:x --spoilers --name s01_secret  # spoiler assets only with --spoilers

Output ``incoming_batches/<name>/``:
* ``BRIEF.md`` — the technical essentials (cut from docs/assets/TECHNICAL_STANDARDS.md between the
  ``<!-- brief:start -->``/``<!-- brief:end -->`` markers), the delivery checklist, every asset's spec section (cut
  from the spec docs by its ``### starhaven:<id>`` heading) and its manifest entry;
* ``TECHNICAL_STANDARDS.md`` (the whole document), ``manifest.json`` (the entries of this batch);
* ``reference/`` — the current models, textures, blockstates and generated geometry of each asset, so the author
  sees what exists (paths kept relative to the project).
``--zip`` also writes ``incoming_batches/<name>.zip``. Spoiler assets (``"spoiler": true``) are left out with a note
unless ``--spoilers`` is given; then the brief starts with the spoiler banner.
"""
import argparse
import datetime
import json
import os
import shutil
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402

OUT = os.path.join(A.ROOT, 'incoming_batches')
STANDARDS = os.path.join(A.DOCS_ASSETS, 'TECHNICAL_STANDARDS.md')


def essentials(path):
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    parts, rest = [], text
    while '<!-- brief:start -->' in rest:
        _, _, rest = rest.partition('<!-- brief:start -->')
        chunk, _, rest = rest.partition('<!-- brief:end -->')
        parts.append(chunk.strip())
    return '\n\n'.join(parts) if parts else text


def select(manifest, selectors):
    out, unknown = [], []
    for s in selectors:
        prio = None
        if ':' in s and not s.startswith('starhaven:'):
            prio, _, s = s.partition(':')
        if s.startswith('starhaven:'):
            if s in manifest:
                out.append(manifest[s])
            else:
                unknown.append(s)
        else:
            hits = [e for e in manifest.values() if (e.get('category') == s or e.get('kind') == s or s == 'all')
                    and (prio is None or e.get('priority') == prio)]
            if not hits:
                unknown.append(s)
            out += hits
    seen, uniq = set(), []
    for e in out:
        if e['id'] not in seen:
            seen.add(e['id'])
            uniq.append(e)
    return uniq, unknown


def resolve(p):
    """A path from a manifest entry: relative to src/main/resources, src/main/java or the repo root."""
    for base in (A.RES, A.JAVA, A.ROOT, os.path.join(A.ASSETS)):
        c = os.path.join(base, p)
        if os.path.exists(c):
            return c
    return None


def references(e):
    cur = e.get('current') or {}
    paths = list(cur.get('models', []) or []) + list(cur.get('textures', []) or []) + list(cur.get('java', []) or [])
    name = A.id_path(e['id'])
    bs = os.path.join('assets', 'starhaven', 'blockstates', name + '.json')
    if os.path.exists(os.path.join(A.RES, bs)):
        paths.append(bs)
    found, missing = [], []
    for p in paths:
        f = resolve(p)
        if f is None and not p.endswith('.java'):
            f = resolve(p + '.java') if '/' in p else None
        (found if f else missing).append((p, f))
    return found, missing


def brief(entries, name, spoilers, omitted, ref_list):
    today = datetime.date.today().isoformat()
    lines = []
    if spoilers:
        lines.append(A.SPOILER_BANNER)
    lines += [f'# Starhaven asset batch `{name}`', '',
              f'Made {today} by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see '
              'the repository: this bundle holds everything for these assets. Read **Technical essentials** first, then '
              'each asset section. Reference files of what exists today are in `reference/`.', '',
              '## Assets in this batch', '',
              '| # | id | name | kind | category | priority | status | deliver as |',
              '|---|---|---|---|---|---|---|---|']
    for i, e in enumerate(entries, 1):
        lines.append(f'| {i} | `{e["id"]}` | {e.get("name", "")} | {e.get("kind", "")} | {e.get("category", "")} | '
                     f'{e.get("priority", "")} | {e.get("status", "")} | `{(e.get("deliver") or {}).get("format", "")}` |')
    if omitted:
        lines += ['', f'_{len(omitted)} spoiler asset(s) of the selection were left out (bundled separately)._']
    lines += ['', '## Delivery checklist', '',
              'Put every file of this batch in **one folder** (zip it if you like) named after the batch. Per asset:', '']
    for e in entries:
        files = (e.get('deliver') or {}).get('files') or []
        lines.append(f'- `{e["id"]}`: ' + (', '.join(f'`{os.path.basename(f)}`' for f in files) if files else
                                           f'`{A.id_path(e["id"])}.bbmodel` + its PNG textures'))
    lines += ['', 'Always include the editable `.bbmodel` (textures embedded). A revision of an asset is named '
              '`<id>_r2.bbmodel`, `<id>_r3.bbmodel`, … with a short `CHANGES_r2.md` saying what changed.', '',
              '## Technical essentials', '', essentials(STANDARDS), '', '## Asset specifications', '']
    for e in entries:
        doc, sec = A.find_spec(e['id'], e, spoilers=spoilers)
        if sec:
            lines += [f'<!-- from {os.path.relpath(doc, A.ROOT)} -->', sec.rstrip(), '']
        else:
            lines += [f'### {e["id"]}', '', f'_No written spec section found; use the manifest entry below._', '']
        lines += ['Manifest entry:', '', '```json', json.dumps(e, indent=1, ensure_ascii=False), '```', '']
    lines += ['## Reference files', '']
    if ref_list:
        lines += [f'- `reference/{p}`' for p in ref_list]
    else:
        lines.append('_none_')
    lines.append('')
    return '\n'.join(lines)


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('select', nargs='+', help='ids (starhaven:x), categories, kinds, "all", or priority:category')
    ap.add_argument('--name', help='batch name (default: b_<date>_<first selector>)')
    ap.add_argument('--spoilers', action='store_true', help='include spoiler assets (and only then)')
    ap.add_argument('--zip', action='store_true', help='also write incoming_batches/<name>.zip')
    ap.add_argument('--out', default=OUT, help='parent folder of the bundle (default incoming_batches/)')
    ap.add_argument('--manifest', help='manifest JSON to use instead of docs/assets/asset_manifest.json (tests)')
    a = ap.parse_args(argv)

    if a.manifest:
        with open(a.manifest, encoding='utf-8') as fh:
            manifest = {e['id']: e for e in json.load(fh).get('assets', [])}
    else:
        manifest = A.load_manifest(spoilers=a.spoilers)
    entries, unknown = select(manifest, a.select)
    for u in unknown:
        print('ERROR: not in the manifest:', u)
    omitted = [e for e in entries if e.get('spoiler') and not a.spoilers]
    entries = [e for e in entries if not (e.get('spoiler') and not a.spoilers)]
    if a.spoilers:
        entries = [e for e in entries if e.get('spoiler')] or entries
    if not entries:
        print('nothing to bundle')
        return 1
    name = a.name or f'b_{datetime.date.today():%Y%m%d}_{A.snake(a.select[0].split(":")[-1])}'
    out = os.path.join(a.out, name)
    if os.path.exists(out):
        shutil.rmtree(out)
    os.makedirs(os.path.join(out, 'reference'))
    refs = []
    for e in entries:
        found, missing = references(e)
        for p, f in found:
            dst = os.path.join(out, 'reference', p)
            os.makedirs(os.path.dirname(dst), exist_ok=True)
            shutil.copy2(f, dst)
            refs.append(p)
        for p, _ in missing:
            print(f'note: {e["id"]}: reference {p} not found')
    clean = [{k: v for k, v in e.items() if not k.startswith('_')} for e in entries]
    with open(os.path.join(out, 'BRIEF.md'), 'w', encoding='utf-8') as fh:
        fh.write(brief(clean, name, a.spoilers, omitted, refs))
    with open(os.path.join(out, 'manifest.json'), 'w', encoding='utf-8') as fh:
        json.dump({'batch': name, 'spoilers': a.spoilers, 'assets': clean}, fh, indent=1, ensure_ascii=False)
        fh.write('\n')
    if os.path.exists(STANDARDS):
        shutil.copy2(STANDARDS, os.path.join(out, 'TECHNICAL_STANDARDS.md'))
    if a.zip:
        shutil.make_archive(out, 'zip', a.out, name)
    print(f'wrote {os.path.relpath(out, A.ROOT)}/BRIEF.md: {len(entries)} asset(s), {len(refs)} reference file(s)'
          + (f', {len(omitted)} spoiler asset(s) left out' if omitted else ''))
    return 1 if unknown else 0


if __name__ == '__main__':
    sys.exit(main())
