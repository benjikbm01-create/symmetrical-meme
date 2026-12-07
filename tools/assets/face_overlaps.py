#!/usr/bin/env python3
"""Coplanar overlapping faces (z-fighting) in a block model, and the smallest fix — docs/assets/INTEGRATION_GUIDE.md,
steps 5 and 7.

    python3 tools/assets/face_overlaps.py <file.bbmodel | models/block/machine/<id>/ | model.json> [...] [--quiet]
    python3 tools/assets/face_overlaps.py <in.bbmodel> --fix <out.bbmodel> [--exclusive a:b,c ...]

Two faces z-fight when they point the same way, lie in the same plane and overlap with a positive area: the game draws
both in the same place and they flicker. This reports every such pair among the cubes that are drawn together:

* a ``.bbmodel``: every top-level group except ``collision``, at rest;
* a model folder (``block/machine/<id>/``): ``body.json`` with each state layer and every ``ber_*`` part at rest
  (``item``, ``compact_*`` and multi-block cells ``*_c<n>`` are skipped: they are other block spaces);
* a single model ``.json``: its own elements.

Layers that are never drawn together are not compared: ``lit``/``unlit``, ``idle``/``working``, the values of one
numbered family (``charge_0`` … ``charge_4``, ``level_*``, ``water_*``, ``oxygen_*``; a ``_lit``/``_unlit`` suffix binds
``lit`` too, and ``X`` is the unlit form of ``X_lit`` when both exist), two different moving groups (a block entity
renderer moves them independently: the groups a ``.bbmodel`` animates, ``ber_*`` models), and the pairs given with
``--exclusive group:other,other`` (e.g. the Fabricator's baked ``idle`` gantry and its moving ``bridge``/``head``).
Rotated cubes are left out (counted). Exit 1 when anything overlaps.

``--fix`` writes a copy of the project with each overlap removed by the smallest change, then scans the copy:

* the face with the smaller area wins: its cube grows ``NUDGE`` (0.05 px) out through that face, so it lies just in
  front (a detail on a surface — a display on a gland, a joint between two rails — stays visible; nothing moves by
  more than 1/320 of a block);
* on the outside of the machine the winner may grow 0.05 px past its block (into whatever stands there);
* between two cells of a multi-block (a plane at a multiple of 16 px strictly inside ``--size``) nothing grows into the
  next cell: when the smaller face lies wholly inside the larger one it is removed instead (the larger surface shows
  there), otherwise the pair is reported as not fixed.

The fixed copy is what the importer reads (tools/assets/integrate_batch.py); the delivered project stays as it was in
``art_src/<id>/`` and the changes go to the artist in the batch's revision note.
"""
import argparse
import copy
import glob
import json
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import assetlib as A  # noqa: E402

# face -> (axis of its normal, which end of the cube: 0 = from, 1 = to)
FACES = {'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1)}
FAMILIES = ('charge', 'level', 'water', 'oxygen')
EPS = 1e-4
NUDGE = 0.05


def constraints(group, names=()):
    """{family: value} a state layer needs (empty = always drawn)."""
    c = {}
    name = group
    if name.endswith('_unlit'):
        c['lit'], name = 0, name[:-6]
    elif name.endswith('_lit'):
        c['lit'], name = 1, name[:-4]
    elif group + '_lit' in names:
        c['lit'] = 0
    if name in ('lit', 'unlit'):
        c['lit'] = 1 if name == 'lit' else 0
    elif name in ('idle', 'working'):
        c['work'] = 1 if name == 'working' else 0
    else:
        m = re.match(r'^(%s)_(\d+)$' % '|'.join(FAMILIES), name)
        if m:
            c[m.group(1)] = int(m.group(2))
    return c


class Rules:
    """Which groups are drawn together."""

    def __init__(self, names, moving=(), exclusive=()):
        self.names = set(names)
        self.moving = set(moving)
        self.exclusive = set()
        for a, others in exclusive:
            for b in others:
                self.exclusive |= {(a, b), (b, a)}

    def together(self, a, b):
        if a == b:
            return True
        if (a, b) in self.exclusive:
            return False
        if a in self.moving and b in self.moving:
            return False
        ca, cb = constraints(a, self.names), constraints(b, self.names)
        return all(ca[k] == cb[k] for k in ca.keys() & cb.keys())


def rotated(e):
    r = e.get('rotation')
    if isinstance(r, dict):
        return abs(float(r.get('angle', 0))) > EPS
    if isinstance(r, list):
        return any(abs(float(v)) > EPS for v in r)
    return False


def has_face(fc):
    return fc is not None and not ('texture' in fc and (fc['texture'] is None or fc['texture'] is False))


def bounds(e):
    lo = [float(v) for v in e['from']]
    hi = [float(v) for v in e['to']]
    return [min(a, b) for a, b in zip(lo, hi)], [max(a, b) for a, b in zip(lo, hi)]


def faces_of(e):
    lo, hi = bounds(e)
    for fn, fc in (e.get('faces') or {}).items():
        if fn not in FACES or not has_face(fc):
            continue
        axis, end = FACES[fn]
        plane = hi[axis] if end else lo[axis]
        u, v = [i for i in range(3) if i != axis]
        yield fn, plane, (lo[u], hi[u]), (lo[v], hi[v])


def overlap(a, b):
    return min(a[1], b[1]) - max(a[0], b[0])


def pairs(cubes, rules):
    """cubes: [(group, element)] -> ([hit dicts], rotated count)."""
    flat, skipped = [], 0
    for g, e in cubes:
        if rotated(e):
            skipped += 1
            continue
        flat.append((g, e, list(faces_of(e))))
    out = []
    for i in range(len(flat)):
        gi, ei, fi = flat[i]
        for j in range(i + 1, len(flat)):
            gj, ej, fj = flat[j]
            if not rules.together(gi, gj):
                continue
            for fn, p, u, v in fi:
                for fn2, p2, u2, v2 in fj:
                    if fn != fn2 or abs(p - p2) > EPS:
                        continue
                    du, dv = overlap(u, u2), overlap(v, v2)
                    if du > EPS and dv > EPS:
                        out.append({'a': (gi, ei, (u, v)), 'b': (gj, ej, (u2, v2)), 'face': fn, 'plane': p,
                                    'area': du * dv})
    return out, skipped


def describe(h):
    return (f"{h['a'][0]}/{h['a'][1].get('name', '?')} and {h['b'][0]}/{h['b'][1].get('name', '?')}: "
            f"{h['face']} faces in plane {round(h['plane'], 4)}, {round(h['area'], 4)} px²")


# ------------------------------------------------------------------------------------------------ sources

def bbmodel_cubes(bb):
    out = []
    for top in bb.root.groups:
        if top.name.lower() in A.COLLISION_GROUPS:
            continue
        for e in top.all_cubes():
            out.append((top.name, e))
    for e in bb.loose_cubes:
        out.append(('<root>', e))
    return out


def bbmodel_rules(bb, exclusive=(), moving=()):
    return Rules([g.name for g in bb.root.groups], A.animated_group_names(bb, None) | set(moving), exclusive)


def folder_cubes(folder):
    out = []
    for p in sorted(glob.glob(os.path.join(folder, '*.json'))):
        stem = os.path.splitext(os.path.basename(p))[0]
        if stem == 'item' or stem.startswith('compact') or re.search(r'_c\d+$', stem) or stem.endswith('_compact'):
            continue
        for e in json.load(open(p, encoding='utf-8')).get('elements', []):
            out.append((stem, e))
    return out


def parse_exclusive(items):
    out = []
    for it in items or []:
        a, _, rest = it.partition(':')
        out.append((a, [b for b in rest.split(',') if b]))
    return out


def report(target, quiet=False, exclusive=()):
    if os.path.isdir(target):
        cubes = folder_cubes(target)
        rules = Rules({g for g, _ in cubes}, {g for g, _ in cubes if g.startswith('ber_')}, exclusive)
    elif target.endswith('.bbmodel'):
        bb = A.BBModel(target)
        cubes, rules = bbmodel_cubes(bb), bbmodel_rules(bb, exclusive)
    else:
        cubes = [('model', e) for e in json.load(open(target, encoding='utf-8')).get('elements', [])]
        rules = Rules({'model'})
    hits, skipped = pairs(cubes, rules)
    print(f'{target}: {len(cubes)} cubes, {len(hits)} overlapping face pair(s)'
          + (f', {skipped} rotated cube(s) not checked' if skipped else ''))
    if not quiet:
        for h in hits:
            print('  ' + describe(h))
    return hits


# ------------------------------------------------------------------------------------------------ fix

def face_area(rect):
    (u0, u1), (v0, v1) = rect
    return (u1 - u0) * (v1 - v0)


def contains(outer, inner):
    return all(outer[k][0] - EPS <= inner[k][0] and inner[k][1] <= outer[k][1] + EPS for k in range(2))


def fix_bbmodel(src, dst, exclusive=(), moving=(), size=(1, 1, 1), log=print):
    """Writes ``dst``: ``src`` with every coplanar overlap removed (see the module doc). Returns (changes, unfixed):
    one line per change, and the overlaps left (between two cells, the smaller face not wholly inside). ``size``: the
    machine's size in blocks (x, y, z), the manifest's ``size.blocks``."""
    bb = A.BBModel(src)
    data = copy.deepcopy(bb.data)
    by_uuid = {e.get('uuid'): e for e in data.get('elements', [])}
    off = bb.block_offset()
    rules = bbmodel_rules(bb, exclusive, moving)
    changes, unfixed = [], []
    for _ in range(6):
        cubes = [(g, by_uuid.get(e.get('uuid'), e)) for g, e in bbmodel_cubes(bb)]
        hits, _ = pairs(cubes, rules)
        hits = [h for h in hits if describe(h) not in {describe(u) for u in unfixed}]
        if not hits:
            break
        grown, removed = set(), set()
        for h in hits:
            (ga, ea, ra), (gb, eb, rb) = h['a'], h['b']
            fn, axis = h['face'], FACES[h['face']][0]
            if (id(ea), fn) in grown | removed or (id(eb), fn) in grown | removed:
                continue                      # this round already moved one of them; scan again
            # the smaller face wins (ties: a state or moving layer over the body, then the later cube)
            sa, sb = face_area(ra), face_area(rb)
            a_wins = sa < sb - EPS or (abs(sa - sb) <= EPS and ga != 'body' and gb == 'body')
            wg, we, wr, lg, le, lr = (ga, ea, ra, gb, eb, rb) if a_wins else (gb, eb, rb, ga, ea, ra)
            name = f"{wg}/{we.get('name', '?')} {[round(v, 4) for v in we['from']]}"
            cell = (h['plane'] + off[axis]) / 16
            if abs(cell - round(cell)) < EPS / 16 and 0 < round(cell) < size[axis]:
                if contains(lr, wr):
                    we['faces'][fn]['texture'] = None
                    removed.add((id(we), fn))
                    changes.append(f"{name}: {fn} face removed (inside {lg}/{le.get('name', '?')}'s, between two cells)")
                else:
                    unfixed.append(h)
                continue
            end = FACES[fn][1]
            key = 'to' if (float(we['to'][axis]) >= float(we['from'][axis])) == bool(end) else 'from'
            we[key][axis] = round(float(we[key][axis]) + (NUDGE if end else -NUDGE), 6)
            grown.add((id(we), fn))
            changes.append(f"{name}: grown {NUDGE} px through its {fn} face (in front of {lg}/{le.get('name', '?')})")
        bb.data = data
        bb.elements = by_uuid
        # re-parse so the groups point at the edited elements
        bb.root = A.Group({'name': '<root>', 'uuid': None})
        bb.loose_cubes = []
        bb._parse(data.get('outliner', []), bb.root)
    hits, _ = pairs([(g, e) for g, e in bbmodel_cubes(bb)], rules)
    os.makedirs(os.path.dirname(os.path.abspath(dst)), exist_ok=True)
    with open(dst, 'w', encoding='utf-8') as fh:
        json.dump(data, fh)
    for c in changes:
        log('  ' + c)
    for h in hits:
        log('  NOT FIXED: ' + describe(h))
    return changes, hits


def main(argv=None):
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument('targets', nargs='+')
    ap.add_argument('--quiet', action='store_true', help='counts only')
    ap.add_argument('--fix', metavar='OUT', help='write the fixed copy of the one .bbmodel given')
    ap.add_argument("--size", nargs=3, type=int, default=[1, 1, 1], metavar=("X", "Y", "Z"),
                    help="with --fix: the machine size in blocks (multi-blocks)")
    ap.add_argument('--exclusive', nargs='*', default=[], metavar='GROUP:OTHER,OTHER',
                    help='groups never drawn together (beyond the automatic rules)')
    a = ap.parse_args(argv)
    ex = parse_exclusive(a.exclusive)
    if a.fix:
        if len(a.targets) != 1 or not a.targets[0].endswith('.bbmodel'):
            ap.error('--fix takes one .bbmodel')
        changes, left = fix_bbmodel(a.targets[0], a.fix, ex, size=a.size)
        print(f'{a.targets[0]} -> {a.fix}: {len(changes)} change(s), {len(left)} overlap(s) left')
        return 1 if left else 0
    total = sum(len(report(t, a.quiet, ex)) for t in a.targets)
    return 1 if total else 0


if __name__ == '__main__':
    sys.exit(main())
