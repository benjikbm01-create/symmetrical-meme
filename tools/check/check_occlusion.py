#!/usr/bin/env python3
"""Stage 7J: no block drawn smaller than its space hides its neighbours' faces (no x-ray holes).

    python3 tools/check/check_occlusion.py [build/gametest/block-occlusion.txt]

Minecraft culls a face that touches a side of a neighbour whose state ``canOcclude()`` with a full occlusion face
there: right for a full cube, wrong for a block whose model leaves that side open (a console, a pipe, a dish), where you
then look through the world at the culled faces behind it. Such a block needs ``noOcclusion()`` (or an occlusion shape
that matches its model). The GameTest ``registryIdsAreListed`` writes, for every Starhaven block state that occludes,
the sides whose occlusion face is full (block-occlusion.txt: ``<path> <props or -> <faces>``); this script resolves each
state's models from the blockstate JSON (variants or multipart, with the x/y rotation) and lists every state whose
models do not close such a side (exit 1 if any).
A model closes a side when its unrotated element faces lying on it cover all 16x16 texels (a vanilla full-cube parent
always does; slabs, stairs and carpets use their vanilla geometry); a multipart state counts the union of its parts.
"""
import json
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
FULL_PARENTS = {'block/cube', 'block/cube_all', 'block/cube_column', 'block/cube_column_horizontal',
                'block/cube_bottom_top', 'block/cube_top', 'block/orientable', 'block/orientable_vertical',
                'block/orientable_with_bottom', 'block/cube_directional', 'block/cube_mirrored',
                'block/cube_mirrored_all', 'block/leaves', 'block/cube_all_inner_faces'}


def _box(a, b):
    return {'from': list(a), 'to': list(b), 'faces': {f: {} for f in ('down', 'up', 'north', 'south', 'west', 'east')}}


# vanilla parents that are not full cubes but do close some sides (their geometry, as in the vanilla model files)
VANILLA = {
    'block/slab': [_box((0, 0, 0), (16, 8, 16))],
    'block/slab_top': [_box((0, 8, 0), (16, 16, 16))],
    'block/stairs': [_box((0, 0, 0), (16, 8, 16)), _box((8, 8, 0), (16, 16, 16))],
    'block/inner_stairs': [_box((0, 0, 0), (16, 8, 16)), _box((8, 8, 0), (16, 16, 16)), _box((0, 8, 8), (8, 16, 16))],
    'block/outer_stairs': [_box((0, 0, 0), (16, 8, 16)), _box((8, 8, 8), (16, 16, 16))],
    'block/carpet': [_box((0, 0, 0), (16, 1, 16))],
}


def _model_path(ref):
    ns, path = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
    return ns, path, os.path.join(ASSETS, ns, 'models', path + '.json')


_cache = {}

FACES = {'down': (1, 0), 'up': (1, 16), 'north': (2, 0), 'south': (2, 16), 'west': (0, 0), 'east': (0, 16)}
# where a model's side ends up after the blockstate's rotation (x first, then y; both clockwise, as Minecraft does)
ROT_X = {'north': 'down', 'down': 'south', 'south': 'up', 'up': 'north', 'west': 'west', 'east': 'east'}
ROT_Y = {'north': 'east', 'east': 'south', 'south': 'west', 'west': 'north', 'up': 'up', 'down': 'down'}


def elements(ref):
    """The model's elements (inherited from its parents), or the string 'cube' for a vanilla full-cube parent."""
    if ref in _cache:
        return _cache[ref]
    ns, path, file = _model_path(ref)
    result = []
    if ns == 'minecraft' and path in FULL_PARENTS:
        result = 'cube'
    elif ns == 'minecraft' and path in VANILLA:
        result = VANILLA[path]
    elif os.path.exists(file):
        with open(file, encoding='utf-8') as f:
            m = json.load(f)
        if 'elements' in m:
            result = m['elements']
        elif 'parent' in m:
            result = elements(m['parent'])
    _cache[ref] = result
    return result


def closed_sides(ref):
    """The sides of the block this model (unrotated) closes completely."""
    els = elements(ref)
    if els == 'cube':
        return set(FACES)
    cov = {f: set() for f in FACES}
    for e in els:
        if e.get('rotation') and e['rotation'].get('angle', 0) != 0:
            continue
        lo, hi = e['from'], e['to']
        for face, (axis, at) in FACES.items():
            if face not in e.get('faces', {}):
                continue
            if (lo[axis] if at == 0 else hi[axis]) != at:
                continue
            a, b = [i for i in range(3) if i != axis]
            for u in range(max(0, int(lo[a])), min(16, int(hi[a]))):
                for v in range(max(0, int(lo[b])), min(16, int(hi[b]))):
                    cov[face].add((u, v))
    return {f for f, c in cov.items() if len(c) == 256}


def _rotated(apply):
    """The sides one applied model (a blockstate entry with optional x/y) closes in the world."""
    sides = closed_sides(apply['model'])
    for _ in range((apply.get('x', 0) // 90) % 4):
        sides = {ROT_X[f] for f in sides}
    for _ in range((apply.get('y', 0) // 90) % 4):
        sides = {ROT_Y[f] for f in sides}
    return sides


def _first(apply):
    return apply[0] if isinstance(apply, list) else apply


def _matches(cond, props):
    if 'OR' in cond:
        return any(_matches(c, props) for c in cond['OR'])
    if 'AND' in cond:
        return all(_matches(c, props) for c in cond['AND'])
    return all(props.get(k) in str(v).lower().split('|') for k, v in cond.items())


def state_sides(state_json, props):
    """The sides the models drawn for this state close together (None if no variant matches the state)."""
    variants = state_json.get('variants')
    if variants:
        for key, apply in variants.items():
            pairs = dict(kv.split('=', 1) for kv in key.split(',') if kv)
            if all(props.get(k) == v for k, v in pairs.items()):
                # a list is a random pick: the state only closes what every choice closes
                choices = apply if isinstance(apply, list) else [apply]
                return set.intersection(*[_rotated(c) for c in choices])
        return None
    sides = set()
    for part in state_json.get('multipart') or []:
        if 'when' not in part or _matches(part['when'], props):
            sides |= _rotated(_first(part['apply']))
    return sides


_states = {}


def blockstate(block):
    if block not in _states:
        path = os.path.join(ASSETS, 'starhaven', 'blockstates', block + '.json')
        _states[block] = json.load(open(path, encoding='utf-8')) if os.path.exists(path) else None
    return _states[block]


def main():
    src = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, 'build', 'gametest', 'block-occlusion.txt')
    if not os.path.exists(src):
        print(f'{src} not found: run ./gradlew runGametest first')
        sys.exit(2)
    bad, nostate, states, blocks = {}, set(), 0, set()
    for line in open(src, encoding='utf-8'):
        parts = line.split()
        if len(parts) != 3:
            continue
        block, props, faces = parts
        states += 1
        blocks.add(block)
        st = blockstate(block)
        if st is None:
            nostate.add(block)
            continue
        pr = {} if props == '-' else dict(kv.split('=', 1) for kv in props.split(','))
        drawn = state_sides(st, pr)
        open_sides = [f for f in faces.split(',') if drawn is None or f not in drawn]
        if open_sides:
            bad.setdefault(block, []).append((props, open_sides))
    for b, rows in sorted(bad.items()):
        props, sides = rows[0]
        print(f'{b}: {len(rows)} state(s) occlude sides their model leaves open, e.g. [{props}] {",".join(sides)}'
              ' (add noOcclusion() or a matching occlusion shape)')
    print(f'{states} occluding states of {len(blocks)} blocks checked, {len(bad)} blocks leave an occluding side open'
          + (f'; {len(nostate)} without a blockstate file: {", ".join(sorted(nostate))}' if nostate else ''))
    sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
