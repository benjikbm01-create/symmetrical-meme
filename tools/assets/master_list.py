#!/usr/bin/env python3
"""Writes docs/assets/ASSET_MASTER_LIST.md and docs/assets/ASSET_PROGRESS.md from the merged asset manifests.

    python3 tools/assets/build_manifest.py          # first: merge the fragments
    python3 tools/assets/master_list.py             # rewrite both files (tracker cells and the log are kept)
    python3 tools/assets/master_list.py --check     # exit 1 if either file is out of date
    python3 tools/assets/master_list.py --ids b02_power_generation    # the ids of one proposed batch (for make_batch)

ASSET_MASTER_LIST.md: totals by category, priority and status; one table per category (id, name, priority, status,
format, animated, spec link); spoiler assets as counts only; the code gaps (animation states whose driving value is not
synced to clients yet, `synced: "no"` in the manifest).

ASSET_PROGRESS.md: every public id in a proposed batch (batch 1 = the five pilot machines, then high-priority machines,
ships and vehicles, creatures, medium machines, equipment, low-priority machines; `ok_reference` assets are listed but
not batched) and the tracker. The cells a person filled (delivered, validated, integrated, screenshots, revisions) and
the Log section survive a rewrite. Spoiler batches appear as counts only; their ids are written to
docs/spoilers/assets/SPOILER_BATCHES.md (spoiler banner; hand over without reading).
"""
import argparse
import collections
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402

MASTER = os.path.join(A.DOCS_ASSETS, 'ASSET_MASTER_LIST.md')
PROGRESS = os.path.join(A.DOCS_ASSETS, 'ASSET_PROGRESS.md')
SPOILER_PLAN = os.path.join(A.SPOILER_ASSETS, 'SPOILER_BATCHES.md')

CATEGORY_ORDER = ['power_generation', 'energy_storage', 'oxygen_life_support', 'industrial', 'resource_extraction',
                  'manufacturing', 'agriculture_cooking', 'science', 'habitat_component', 'station_component',
                  'ship_interior', 'spacecraft', 'vehicles', 'wildlife', 'armor', 'tools_weapons', 'bosses', 'other',
                  'terrain', 'ores', 'flora', 'building_blocks', 'ancient_ruins']
CATEGORY_TITLE = {'power_generation': 'Power generation', 'energy_storage': 'Energy storage',
                  'oxygen_life_support': 'Oxygen and life support', 'industrial': 'Industrial',
                  'resource_extraction': 'Resource extraction', 'manufacturing': 'Manufacturing',
                  'agriculture_cooking': 'Agriculture and cooking', 'science': 'Science',
                  'habitat_component': 'Habitat', 'station_component': 'Station', 'ship_interior': 'Ship interior',
                  'spacecraft': 'Spacecraft', 'vehicles': 'Vehicles', 'wildlife': 'Wildlife', 'armor': 'Armour',
                  'tools_weapons': 'Tools and weapons', 'bosses': 'Bosses', 'other': 'Other',
                  'terrain': 'Block textures: terrain', 'ores': 'Block textures: ores',
                  'flora': 'Block textures: plants, wood and crops', 'building_blocks': 'Block textures: building blocks',
                  'ancient_ruins': 'Block textures: ruins'}
PRIORITIES = ['high', 'medium', 'low']
STATUSES = ['needs_new', 'needs_improvement', 'ok_reference']
MACHINE_KINDS = ('block', 'block_multiblock')

# batch 1: the pilot machines the player already reviewed in game (docs/STAGE7_MODELS_FEEDBACK.md)
PILOT = ['starhaven:battery_bank', 'starhaven:oxygen_generator', 'starhaven:fusion_reactor', 'starhaven:wind_turbine',
         'starhaven:fabricator']
PILOT_NAME = 'b01_pilot_machines'
MACHINE_BATCH_WEIGHT = 6       # a still block counts 1, an animated block 2, a multi-block the whole batch
CREATURE_BATCH_WEIGHT = 3      # 2–4 small/medium creatures, a large one (≥ 4 blocks long) alone
ITEM_BATCH = 10                # flat icons per batch

TRACKER_HEAD = '| id | batch | spec | delivered | validated | integrated | screenshots | revisions |'
SPOILER_HEAD = '| batch | assets | delivered | validated | integrated |'


SHORT = {'power_generation': 'power', 'energy_storage': 'storage', 'oxygen_life_support': 'oxygen',
         'industrial': 'industry', 'resource_extraction': 'extraction', 'manufacturing': 'manufacturing',
         'agriculture_cooking': 'agri', 'science': 'science', 'habitat_component': 'habitat',
         'station_component': 'station', 'ship_interior': 'ship_interior', 'tools_weapons': 'tools', 'armor': 'armor',
         'wildlife': 'wildlife', 'other': 'other'}
# categories that share an art context: a small left-over batch may join its neighbour within one of these
ART_CONTEXT = [{'power_generation', 'energy_storage', 'oxygen_life_support', 'industrial', 'resource_extraction',
                'manufacturing', 'agriculture_cooking'}, {'science', 'station_component'},
               {'habitat_component', 'ship_interior', 'other'}]
_DOC_ORDER = {}


def doc_order(e):
    """(category rank, document, position of the asset's heading in its spec document): the order of the specs, which
    groups machines by category and creatures by star system."""
    ref = (e.get('spec_doc') or '').split('#')[0]
    if ref not in _DOC_ORDER:
        ids = []
        path = os.path.join(A.ROOT, ref)
        if ref and os.path.exists(path):
            with open(path, encoding='utf-8') as fh:
                for ln in fh:
                    if ln.startswith('### '):
                        ids += A.heading_ids(ln.rstrip('\n'))
        _DOC_ORDER[ref] = {i: n for n, i in enumerate(ids)}
    return ref, _DOC_ORDER[ref].get(e['id'], 10 ** 6), e['id']


def cat_key(c):
    return CATEGORY_ORDER.index(c) if c in CATEGORY_ORDER else len(CATEGORY_ORDER)


def spec_link(e, base=A.DOCS_ASSETS):
    ref = e.get('spec_doc') or ''
    path, _, anchor = ref.partition('#')
    if not path:
        return ''
    rel = os.path.relpath(os.path.join(A.ROOT, path), base)
    return f'[{os.path.basename(path).replace("_SPECIFICATIONS.md", "").lower()}]({rel}#{anchor})' if anchor else rel


def animated(e):
    an = e.get('animation') or {}
    if not an.get('states'):
        return 'no'
    cls = [c for c in an.get('classes') or [] if c != 'static']
    return ', '.join(cls) or 'yes'


def cell(v):
    return str(v).replace('|', '/').replace('\n', ' ')


# ------------------------------------------------------------------------------------------------ batch plan

def length_blocks(e):
    b = (e.get('size') or {}).get('blocks') or []
    return max([float(x) for x in b if isinstance(x, (int, float))] or [0])


def chunk(entries, weight_of, limit):
    out, cur, w = [], [], 0
    for e in entries:
        ew = weight_of(e)
        if cur and w + ew > limit:
            out.append(cur)
            cur, w = [], 0
        cur.append(e)
        w += ew
    if cur:
        out.append(cur)
    return out


def creature_batches(creatures):
    """Small and medium creatures in threes (in spec order, so a batch shares a star system where it can); a large one
    (≥ 4 blocks long) alone, right after the batch it would have joined. Priorities are not mixed."""
    out = []
    for p in PRIORITIES:
        sel = [e for e in creatures if e.get('priority') == p]
        small = [e for e in sel if length_blocks(e) < 4]
        batches = chunk(small, lambda e: 1, CREATURE_BATCH_WEIGHT)
        if len(batches) > 1 and len(batches[-1]) == 1:      # never a lone small creature: 4 is still fine
            lone = batches.pop()
            batches[-1] = batches[-1] + lone
        where = {e['id']: i for i, b in enumerate(batches) for e in b}
        after = collections.defaultdict(list)
        last = -1
        for e in sel:
            if e['id'] in where:
                last = where[e['id']]
            else:
                after[last].append([e])
        out += after[-1]
        for i, b in enumerate(batches):
            out.append(b)
            out += after[i]
    return out


def machine_weight(e):
    if e.get('kind') == 'block_multiblock':
        return MACHINE_BATCH_WEIGHT
    return 2 if (e.get('deliver') or {}).get('format') == 'bbmodel_block_animated' else 1


def texture_batch_order():
    """{batch name: rank} of the block-texture batches (hand-over order of tools/assets/texture_catalog.py, then the
    spoiler catalogue)."""
    names = []
    try:
        import texture_catalog
        names += [b['name'] for b in texture_catalog.BATCHES]
    except ImportError:
        pass
    path = os.path.join(A.SPOILER_ASSETS, 'texture_catalog_spoilers.json')
    if os.path.exists(path):
        import json
        with open(path, encoding='utf-8') as fh:
            names += [b['name'] for b in json.load(fh).get('BATCHES', [])]
    return {n: i for i, n in enumerate(names)}


def texture_batches(entries):
    """[(batch name, [entries])] of block-texture assets, grouped by their ``batch`` field in hand-over order."""
    rank = texture_batch_order()
    by = collections.OrderedDict()
    for e in entries:
        by.setdefault(e.get('batch') or 't99_unbatched', []).append(e)
    return sorted(by.items(), key=lambda kv: (rank.get(kv[0], 10 ** 6), kv[0]))


def plan(manifest):
    """[(batch name, [entries])] over every public asset that needs work, plus the ok_reference entries apart.
    Block textures (kind ``texture_block``) come last, in their own ``tNN_<world>`` batches."""
    entries = sorted([e for e in manifest.values() if not e.get('spoiler')], key=doc_order)
    textures = [e for e in entries if e.get('kind') == A.TEXTURE_KIND and e.get('status') != 'ok_reference']
    tex_ids = {e['id'] for e in textures}
    order = {e['id']: i for i, e in enumerate(entries)}
    todo = [e for e in entries if e.get('status') != 'ok_reference' and e['id'] not in tex_ids]
    keep = [e for e in entries if e.get('status') == 'ok_reference']
    parts = collections.defaultdict(list)          # parent id -> part cells delivered with it
    for e in todo:
        w = (e.get('deliver') or {}).get('with')
        if w:
            parts[w].append(e)
    todo = [e for e in todo if not (e.get('deliver') or {}).get('with')]
    groups = []                                   # (label, [[entries]])

    def with_parts(batch):
        return [x for e in batch for x in [e] + parts.get(e['id'], [])]

    pilot = [manifest[i] for i in PILOT if i in manifest]
    groups.append(('pilot', [pilot]))
    done = {e['id'] for e in pilot}
    rest = [e for e in todo if e['id'] not in done]

    def machines(prio):
        sel = [e for e in rest if e.get('kind') in MACHINE_KINDS and e.get('priority') == prio]
        out = []
        for c in sorted({e['category'] for e in sel}, key=cat_key):
            out += chunk(sorted([e for e in sel if e['category'] == c], key=lambda e: order[e['id']]),
                         machine_weight, MACHINE_BATCH_WEIGHT)
        merged = []
        for b in out:                     # a small left-over joins the previous batch of the same art context
            if merged:
                prev = merged[-1]
                ctx = [g for g in ART_CONTEXT if {e['category'] for e in prev + b} <= g]
                if ctx and sum(map(machine_weight, prev + b)) <= MACHINE_BATCH_WEIGHT:
                    merged[-1] = prev + b
                    continue
            merged.append(b)
        named = []
        for b in merged:
            cats = []
            for e in b:
                if SHORT.get(e['category'], e['category']) not in cats:
                    cats.append(SHORT.get(e['category'], e['category']))
            named.append(('_'.join(cats), b))
        return named

    def by_prio(sel):
        return sorted(sel, key=lambda e: (PRIORITIES.index(e.get('priority', 'low')), order[e['id']]))

    craft = by_prio([e for e in rest if e.get('kind') in ('spacecraft', 'vehicle')
                     or (e.get('kind') == 'armor' and (e.get('deliver') or {}).get('format') == 'bbmodel_entity')])
    craft_ids = {e['id'] for e in craft}
    creatures = by_prio([e for e in rest if e.get('kind') == 'creature'])
    equipment = [e for e in rest if e.get('kind') in ('item', 'armor') and e['id'] not in craft_ids]
    other = [e for e in rest if e.get('kind') not in MACHINE_KINDS + ('spacecraft', 'vehicle', 'creature', 'item', 'armor')]

    groups.append(('machines', machines('high')))
    groups.append(('craft', [(A.id_path(e['id']), [e]) for e in craft]))
    groups.append(('creatures', [('wildlife', b) for b in creature_batches(creatures)]))
    groups.append(('machines', machines('medium')))
    eq = []
    suits = [e for e in equipment if e.get('category') == 'armor']
    if suits:
        eq.append(('armor', sorted(suits, key=lambda e: order[e['id']])))
    items = [e for e in equipment if e.get('category') != 'armor']
    for c in sorted({e['category'] for e in items}, key=cat_key):
        eq += [(SHORT.get(c, c) + '_items', b)
               for b in chunk(by_prio([e for e in items if e['category'] == c]), lambda e: 1, ITEM_BATCH)]
    groups.append(('equipment', eq))
    groups.append(('machines', machines('low')))
    if other:
        groups.append(('other', [('other', b) for b in chunk(by_prio(other), lambda e: 1, ITEM_BATCH)]))

    batches, n = [], 0
    for label, bs in groups:
        for b in bs:
            if label == 'pilot':
                n += 1
                batches.append((PILOT_NAME, with_parts(b)))
                continue
            suffix, members = b
            n += 1
            batches.append((f'b{n:02d}_{suffix}', with_parts(members)))
    batches += texture_batches(textures)
    listed = [e['id'] for _, b in batches for e in b] + [e['id'] for e in keep]
    assert sorted(listed) == sorted(e['id'] for e in entries), 'every public id must be in exactly one batch'
    return batches, keep


def spoiler_plan(spoilers):
    """[(sNN, [entries])]: one equipment family (shared id prefix) or one boss per batch, high priority first; then the
    spoiler block-texture batches (stNN_…) by their ``batch`` field."""
    entries = sorted([e for e in spoilers.values() if e.get('spoiler')], key=doc_order)
    order = {e['id']: i for i, e in enumerate(entries)}
    textures = [e for e in entries if e.get('kind') == A.TEXTURE_KIND and e.get('status') != 'ok_reference']
    todo = [e for e in entries if e.get('status') != 'ok_reference' and e.get('kind') != A.TEXTURE_KIND]
    bosses = [[e] for e in todo if e.get('kind') in ('boss', 'creature', 'entity')]
    boss_ids = {b[0]['id'] for b in bosses}
    fam = collections.OrderedDict()
    for e in sorted(todo, key=lambda e: order[e['id']]):
        if e['id'] in boss_ids:
            continue
        fam.setdefault(A.id_path(e['id']).split('_')[0], []).append(e)
    singles = [es for es in fam.values() if len(es) == 1]
    groups = [es for es in fam.values() if len(es) > 1]
    loose = [es[0] for es in singles]
    groups += chunk(loose, lambda e: 1, ITEM_BATCH)
    batches = groups + bosses

    def rank(b):
        return (min(PRIORITIES.index(e.get('priority', 'low')) for e in b), min(order[e['id']] for e in b))
    batches.sort(key=rank)
    return [(f's{i:02d}', b) for i, b in enumerate(batches, 1)] + texture_batches(textures)


# ------------------------------------------------------------------------------------------------ master list

def master_list(pub, spo):
    entries = [e for e in pub.values() if not e.get('spoiler')]
    sp = [e for e in spo.values() if e.get('spoiler')]
    cats = sorted({e['category'] for e in entries}, key=cat_key)
    L = ['# Starhaven asset master list', '',
         '**Generated** by `tools/assets/master_list.py` from `docs/assets/asset_manifest.json` — do not edit by hand; '
         'change the manifest fragments (`docs/assets/manifest/*.json`) and the spec documents, then run '
         '`build_manifest.py` and `master_list.py`. The proposed batches and the tracker are in '
         '[`ASSET_PROGRESS.md`](ASSET_PROGRESS.md); the rules in [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); '
         'the workflow in [`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md).', '',
         'Status words: `needs_new` = nothing worth keeping exists (or nothing is drawn); `needs_improvement` = replace '
         'what exists; `ok_reference` = keep, it is a style reference. "Animated" names the animation classes of '
         '[`ANIMATION_SPECIFICATIONS.md`](ANIMATION_SPECIFICATIONS.md) §1 (`no` = a still model).', '',
         '## Totals', '',
         f'**{len(entries)} public assets**, plus **{len(sp)} spoiler assets** (counted below, listed only in '
         '`docs/spoilers/assets/`).', '',
         '### By category', '',
         '| category | assets | high | medium | low | needs_new | needs_improvement | ok_reference | animated |',
         '|---|---|---|---|---|---|---|---|---|']
    for c in cats:
        es = [e for e in entries if e['category'] == c]
        pc = collections.Counter(e['priority'] for e in es)
        sc = collections.Counter(e['status'] for e in es)
        L.append(f'| [{CATEGORY_TITLE.get(c, c)}](#{c}) | {len(es)} | ' + ' | '.join(str(pc[p]) for p in PRIORITIES)
                 + ' | ' + ' | '.join(str(sc[s]) for s in STATUSES) + f' | {sum(animated(e) != "no" for e in es)} |')
    pc = collections.Counter(e['priority'] for e in entries)
    sc = collections.Counter(e['status'] for e in entries)
    L.append(f'| **all** | **{len(entries)}** | ' + ' | '.join(f'**{pc[p]}**' for p in PRIORITIES) + ' | '
             + ' | '.join(f'**{sc[s]}**' for s in STATUSES) + f' | **{sum(animated(e) != "no" for e in entries)}** |')
    L += ['', '### By priority and status', '', '| priority | ' + ' | '.join(STATUSES) + ' | total |',
          '|---|---|---|---|---|']
    for p in PRIORITIES:
        es = [e for e in entries if e['priority'] == p]
        c2 = collections.Counter(e['status'] for e in es)
        L.append(f'| {p} | ' + ' | '.join(str(c2[s]) for s in STATUSES) + f' | {len(es)} |')
    fc = collections.Counter((e.get('deliver') or {}).get('format') for e in entries)
    L += ['', '### By delivery format', '', '| format | assets |', '|---|---|']
    L += [f'| `{f}` | {n} |' for f, n in sorted(fc.items(), key=lambda kv: (-kv[1], kv[0]))]
    L += ['', '### Spoiler assets (counts only)', '',
          'Stage 7 equipment families and the guardians are specified in `docs/spoilers/assets/` (hand over without '
          'reading). Only their numbers appear here.', '',
          '| category | assets | high | medium | low |', '|---|---|---|---|---|']
    for c in sorted({e['category'] for e in sp}, key=cat_key):
        es = [e for e in sp if e['category'] == c]
        pc2 = collections.Counter(e['priority'] for e in es)
        L.append(f'| {c} | {len(es)} | ' + ' | '.join(str(pc2[p]) for p in PRIORITIES) + ' |')
    L.append(f'| **all** | **{len(sp)}** | ' + ' | '.join(
        f'**{sum(e["priority"] == p for e in sp)}**' for p in PRIORITIES) + ' |')

    for c in cats:
        es = sorted([e for e in entries if e['category'] == c],
                    key=lambda e: (PRIORITIES.index(e['priority']), e['id']))
        L += ['', f'<a id="{c}"></a>', '', f'## {CATEGORY_TITLE.get(c, c)} ({len(es)})', '',
              '| id | name | priority | status | format | animated | spec |', '|---|---|---|---|---|---|---|']
        for e in es:
            dl = e.get('deliver') or {}
            fmt = f'`{dl.get("format", "")}`' + (f' (with `{dl["with"]}`)' if dl.get('with') else '')
            L.append(f'| `{e["id"]}` | {cell(e.get("name", ""))} | {e["priority"]} | {e["status"]} | {fmt} | '
                     f'{animated(e)} | {spec_link(e)} |')

    gaps = [(e, s) for e in sorted(entries, key=lambda e: (cat_key(e['category']), e['id']))
            for s in (e.get('animation') or {}).get('states') or [] if s.get('synced') == 'no']
    sgaps = sum(1 for e in sp for s in (e.get('animation') or {}).get('states') or [] if s.get('synced') == 'no')
    L += ['', '## Code gaps: states not synced to clients', '',
          f'**{len(gaps)} animation states** of public assets are driven by a value the server knows but does not send to '
          f'clients yet (`"synced": "no"` in the manifest); {sgaps} more in spoiler assets. The art can be delivered '
          'now; before the state animates in game we add the synced field or event named here (our job, not the asset '
          'author\'s). States marked `client` are computed on every client and need nothing.', '',
          '| asset | state | what is missing |', '|---|---|---|']
    for e, s in gaps:
        L.append(f'| `{e["id"]}` | `{s["name"]}` | {cell(s.get("sync_gap") or "—")} |')
    return '\n'.join(L) + '\n'


# ------------------------------------------------------------------------------------------------ progress

def read_existing(path):
    """({id: cells 3..7}, {spoiler batch: cells 2..4}, log text) from an existing ASSET_PROGRESS.md."""
    rows, srows, log = {}, {}, None
    if not os.path.exists(path):
        return rows, srows, log
    with open(path, encoding='utf-8') as fh:
        text = fh.read()
    for ln in text.split('\n'):
        cells = [c.strip() for c in ln.strip().strip('|').split('|')]
        if len(cells) == 8 and re.match(r'^`starhaven:[a-z0-9_]+`$', cells[0]):
            rows[cells[0].strip('`')] = cells[3:8]
        elif len(cells) == 5 and re.match(r'^`st?\d+[a-z]?(_[a-z0-9_]+)?`$', cells[0]):
            srows[cells[0].strip('`')] = cells[2:5]
    m = re.search(r'\n## Log\n(.*)\Z', text, re.S)
    if m:
        log = m.group(1).strip('\n')
    return rows, srows, log


def progress(pub, spo, existing):
    batches, keep = plan(pub)
    sbatches = spoiler_plan(spo)
    rows, srows, log = existing
    fresh = ['—', '—', '—', '—', '']
    L = ['# Asset progress tracker', '',
         'Rows and batches are **generated** by `tools/assets/master_list.py` from the manifest; the cells people fill '
         '(delivered, validated, integrated, screenshots, revisions) and the **Log** are kept when it runs again. '
         'Every public asset id appears exactly once. The workflow behind each column is in '
         '[`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md); the delivery rules in '
         '[`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); the asset list in [`ASSET_MASTER_LIST.md`](ASSET_MASTER_LIST.md). '
         'Spoiler assets appear only as counts per batch (their ids: `docs/spoilers/assets/SPOILER_BATCHES.md`, '
         'hand over without reading).', '',
         '## Legend', '',
         '| Column | Meaning | Filled when |', '|---|---|---|',
         '| id | registry id (`starhaven:<name>`), exactly as in the manifest | generated |',
         '| batch | proposed batch (`b<NN>_<category or asset>`, block textures `t<NN>_<world>`, spoiler batches `s<NN>`/`st<NN>_…`) | generated |',
         '| spec | ✅ = spec section exists and `build_manifest.py --check` passes for the id | generated |',
         '| delivered | date the files were placed in `incoming/<batch>/`, or `—` | step 3 |',
         '| validated | ✅ = `validate_delivery.py` passed with 0 errors; ❌ = report has errors (link the revision request) | step 4 |',
         '| integrated | ✅ = installed in `src/main/resources` (and registered in `art_src/external_assets.json`); 🛠 = staged only | steps 5–6 |',
         '| screenshots | path of the in-game screenshot set (`docs/screenshots/...`), or `—` | step 8 |',
         '| revisions | `_r2`, `_r3` … with a few words on what changed; empty if the first delivery was accepted | step 9 |',
         '', 'Status symbols: ✅ done, 🛠 in progress or planned, ❌ rejected or failed, `—` not started. Record real dates '
         '(YYYY-MM-DD). A row is finished only when every column up to "screenshots" is ✅ or filled.', '',
         '## Proposed batches', '',
         'Order: batch 1 = the five pilot machines the player has already judged in game (their feedback is in the '
         'batch notes); then the high-priority machines; then ships and vehicles (one per batch); then creatures '
         '(2–4 per batch, a large one alone); then medium-priority machines, equipment (the spacesuit as one armour '
         'batch, flat icons in tens) and low-priority machines. Machines stay within one category per batch (a small '
         'left-over joins a neighbouring category of the same art context: production, science and stations, '
         'habitat and ship interiors); a batch '
         f'holds at most {MACHINE_BATCH_WEIGHT // 2} animated or {MACHINE_BATCH_WEIGHT} still blocks (mixed by weight), '
         'a multi-block alone with its part cells. Batches 1–3 are ready to hand in `docs/assets/batches/` (spoiler '
         'batches s01–s05 in `docs/spoilers/assets/batches/`; each `BRIEF.md` records the command that made it); make the next ones with '
         '`python3 tools/assets/make_batch.py $(python3 tools/assets/master_list.py --ids <batch>) --name <batch>`.', '',
         '**Block textures** (kind `texture_block`, the player\'s request of 2026-12-06 to remake every block texture) '
         'follow in their own batches `t01_moon` … `t18_odyssey_decor`, one world or system per batch (the Moon first, '
         'then Mars), at most 40 files each, all made and committed in `docs/assets/batches/` (spoiler texture batches '
         '`st01`/`st02` in `docs/spoilers/assets/batches/`). They are made by `python3 tools/assets/texture_assets.py '
         '--batches` (which adds the batch notes, the in-game screenshots and the contact sheet); see '
         '[`TEXTURE_SPECIFICATIONS.md`](TEXTURE_SPECIFICATIONS.md).', '',
         '| batch | assets | priorities | formats | ids |', '|---|---|---|---|---|']
    for name, es in batches:
        pr = '/'.join(p for p in PRIORITIES if any(e['priority'] == p for e in es))
        fm = ', '.join(sorted({(e.get('deliver') or {}).get('format', '') for e in es}))
        L.append(f'| `{name}` | {len(es)} | {pr} | {fm} | ' + ', '.join(f'`{A.id_path(e["id"])}`' for e in es) + ' |')
    L += ['', f'Not batched ({len(keep)}, status `ok_reference`: kept as style references): '
          + ', '.join(f'`{A.id_path(e["id"])}`' for e in sorted(keep, key=lambda e: e['id'])) + '.']
    L += ['', '## Tracker', '', TRACKER_HEAD, '|---|---|---|---|---|---|---|---|']
    for name, es in batches:
        for e in es:
            c = rows.get(e['id'], fresh)
            L.append(f'| `{e["id"]}` | `{name}` | ✅ | ' + ' | '.join(c) + ' |')
    for e in sorted(keep, key=lambda e: e['id']):
        c = rows.get(e['id'], ['—', '—', '—', '—', 'kept (ok_reference)'])
        L.append(f'| `{e["id"]}` | — | ✅ | ' + ' | '.join(c) + ' |')
    L += ['', '## Spoiler batches (counts only)', '', SPOILER_HEAD, '|---|---|---|---|---|']
    for name, es in sbatches:
        c = srows.get(name, ['—', '—', '—'])
        L.append(f'| `{name}` | {len(es)} | ' + ' | '.join(c) + ' |')
    L += ['', '## Log', '', log or 'Dated notes about decisions that affect several assets (budget exceptions, format '
          'changes, rejected approaches).\n\n- YYYY-MM-DD: …']
    return '\n'.join(L) + '\n'


def spoiler_batches_doc(spo):
    L = [A.SPOILER_BANNER.rstrip('\n'), '', '# Spoiler batches', '',
         'Generated by `tools/assets/master_list.py`. Make a bundle with '
         '`python3 tools/assets/make_batch.py $(python3 tools/assets/master_list.py --ids sNN) --name sNN --spoilers '
         '--out docs/spoilers/assets/batches`.', '', '| batch | ids |', '|---|---|']
    for name, es in spoiler_plan(spo):
        L.append(f'| `{name}` | ' + ', '.join(f'`{e["id"]}`' for e in es) + ' |')
    return '\n'.join(L) + '\n'


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('--check', action='store_true', help='exit 1 if a generated file is out of date')
    ap.add_argument('--ids', metavar='BATCH', help='print the ids of one proposed batch (bNN_… or sNN) and exit')
    ap.add_argument('--manifest', help='public manifest JSON (tests)')
    ap.add_argument('--spoiler-manifest', help='spoiler manifest JSON (tests)')
    ap.add_argument('--out-dir', help='write the files here instead of docs/assets (tests)')
    a = ap.parse_args(argv)

    def load(path, spoilers):
        if path:
            import json
            with open(path, encoding='utf-8') as fh:
                return {e['id']: e for e in json.load(fh).get('assets', [])}
        m = A.load_manifest(spoilers=spoilers)
        return {k: v for k, v in m.items() if bool(v.get('spoiler')) == spoilers}

    pub = load(a.manifest, False)
    spo = load(a.spoiler_manifest, True) if (a.spoiler_manifest or not a.manifest) else {}
    if a.ids:
        batches = plan(pub)[0] + spoiler_plan(spo)
        for name, es in batches:
            if name == a.ids:
                print(' '.join(e['id'] for e in es))
                return 0
        print('no such batch:', a.ids, file=sys.stderr)
        return 1
    out_dir = a.out_dir or A.DOCS_ASSETS
    master, prog = os.path.join(out_dir, 'ASSET_MASTER_LIST.md'), os.path.join(out_dir, 'ASSET_PROGRESS.md')
    splan = os.path.join(a.out_dir, 'SPOILER_BATCHES.md') if a.out_dir else SPOILER_PLAN
    texts = {master: master_list(pub, spo), prog: progress(pub, spo, read_existing(prog)),
             splan: spoiler_batches_doc(spo)}
    stale = []
    for path, text in texts.items():
        old = open(path, encoding='utf-8').read() if os.path.exists(path) else None
        if old != text:
            stale.append(path)
            if not a.check:
                os.makedirs(os.path.dirname(path), exist_ok=True)
                with open(path, 'w', encoding='utf-8') as fh:
                    fh.write(text)
    for p in stale:
        print(('stale: ' if a.check else 'wrote ') + os.path.relpath(p, A.ROOT))
    if not stale:
        print('up to date')
    return 1 if (a.check and stale) else 0


if __name__ == '__main__':
    sys.exit(main())
