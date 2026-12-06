#!/usr/bin/env python3
"""Block-state properties added after a block's generator was written (Stage 7J: states synced for animations).

    python3 tools/data/extra_states.py [--check]

Each block listed in EXTRA got a new block state in code (always with a default, so old saves load unchanged). Its
blockstate JSON must name every state, so each variant is repeated once per value of the new property with the same
model and rotation: the look does not change until art for the new states arrives. The generators that write these
blockstates (generate_stage5_data.py, generate_stage6_data.py, generate_stage6_obsidian_data.py,
generate_textures_stage6_infra.py) call ``expand`` before writing, so a rerun keeps the variants; running this file
applies the same to the JSON on disk (idempotent). ``--check`` only reports blockstates that miss a variant (exit 1).
"""
import json
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
STATES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'starhaven', 'blockstates')

# block -> (property, values in the order Java declares them); the first value is the block's default
EXTRA = {
    'lightning_harvester': ('charge', [str(i) for i in range(5)]),   # stored charge in fifths (LightningHarvester)
    'deep_space_relay': ('mode', ['0', '1', '2']),                    # 0 idle, 1 aligning, 2 online (DeepSpaceRelay)
    'project_console': ('progress', [str(i) for i in range(9)]),     # project progress in eighths (ProjectConsole)
    'odyssey_reactor': ('lit', ['false', 'true']),                   # the reactor is running (Odysseys.syncReactor)
}


def _parse(key):
    return dict(kv.split('=', 1) for kv in key.split(',')) if key else {}


def _key(props):
    return ','.join(f'{k}={props[k]}' for k in sorted(props))


def expand(block, variants):
    """The variants of ``block`` with its extra property added (unchanged when it has none or already has it)."""
    if block not in EXTRA:
        return variants
    prop, values = EXTRA[block]
    out = {}
    for key, v in variants.items():
        props = _parse(key)
        if prop in props:
            out[_key(props)] = v
            continue
        for value in values:
            out[_key(dict(props, **{prop: value}))] = v
    return out


def missing(block, variants):
    prop, values = EXTRA[block]
    have = {}
    for key in variants:
        props = _parse(key)
        rest = _key({k: v for k, v in props.items() if k != prop})
        have.setdefault(rest, set()).add(props.get(prop))
    return [f'{rest or "(no other properties)"}: {prop} {sorted(set(values) - got)}' for rest, got in have.items()
            if set(values) - got]


def main():
    check = '--check' in sys.argv[1:]
    bad = 0
    for block in EXTRA:
        path = os.path.join(STATES, block + '.json')
        with open(path, encoding='utf-8') as f:
            data = json.load(f)
        if check:
            gaps = missing(block, data['variants'])
            for g in gaps:
                print(f'{block}: missing {g}')
            bad += len(gaps)
            continue
        new = expand(block, data['variants'])
        if new != data['variants']:
            data['variants'] = new
            with open(path, 'w', encoding='utf-8') as f:
                json.dump(data, f, indent=2, ensure_ascii=False)
                f.write('\n')
            print(f'{block}: {len(new)} variants ({EXTRA[block][0]} added)')
    if check:
        print(f'{len(EXTRA)} blockstates checked, {bad} gaps')
        sys.exit(1 if bad else 0)


if __name__ == '__main__':
    main()
