#!/usr/bin/env python3
"""Summarises the Starhaven data saved in a world folder, for before/after comparisons of migrations.

    python3 tools/check/world_summary.py <world folder> [<world folder after> ...]

Prints the release history and data version (starhaven_world.dat), the stations, docks and vessels with their reserves
(starhaven_space.dat), habitats per dimension, and per player: dimension, Starhaven discoveries/research count, inventory
stacks and the Starhaven attachment keys. With two folders it also prints what changed. Reads NBT itself (no
dependencies); never writes.
"""
import gzip
import io
import os
import struct
import sys


def read_nbt(path):
    with gzip.open(path, 'rb') as f:
        data = f.read()
    s = io.BytesIO(data)
    tag = s.read(1)[0]
    name_len = struct.unpack('>H', s.read(2))[0]
    s.read(name_len)
    return _payload(s, tag)


def _payload(s, tag):
    if tag == 1: return struct.unpack('>b', s.read(1))[0]
    if tag == 2: return struct.unpack('>h', s.read(2))[0]
    if tag == 3: return struct.unpack('>i', s.read(4))[0]
    if tag == 4: return struct.unpack('>q', s.read(8))[0]
    if tag == 5: return struct.unpack('>f', s.read(4))[0]
    if tag == 6: return struct.unpack('>d', s.read(8))[0]
    if tag == 7:
        n = struct.unpack('>i', s.read(4))[0]
        return s.read(n)
    if tag == 8:
        n = struct.unpack('>H', s.read(2))[0]
        return s.read(n).decode('utf-8', 'replace')
    if tag == 9:
        sub = s.read(1)[0]
        n = struct.unpack('>i', s.read(4))[0]
        return [_payload(s, sub) for _ in range(n)]
    if tag == 10:
        out = {}
        while True:
            t = s.read(1)[0]
            if t == 0:
                return out
            n = struct.unpack('>H', s.read(2))[0]
            key = s.read(n).decode('utf-8', 'replace')
            out[key] = _payload(s, t)
    if tag == 11:
        n = struct.unpack('>i', s.read(4))[0]
        return list(struct.unpack('>%di' % n, s.read(4 * n)))
    if tag == 12:
        n = struct.unpack('>i', s.read(4))[0]
        return list(struct.unpack('>%dq' % n, s.read(8 * n)))
    raise ValueError('bad tag %d' % tag)


def summary(world):
    out = {}
    info = os.path.join(world, 'data', 'starhaven_world.dat')
    if os.path.exists(info):
        d = read_nbt(info).get('data', {})
        out['history'] = d.get('History')
        out['data version'] = d.get('StarhavenDataVersion')
    space = os.path.join(world, 'data', 'starhaven_space.dat')
    if os.path.exists(space):
        d = read_nbt(space).get('data', {})
        for key, val in sorted(d.items()):
            if isinstance(val, list):
                out['space.' + key] = len(val)
        for v in d.get('Vessels', []):
            keep = {k: v[k] for k in ('Class', 'Name', 'State', 'Dimension', 'Fuel', 'Energy', 'Oxygen', 'Water', 'InteriorBuilt', 'Cell',
                                      'Owner', 'StarhavenDataVersion', 'TransitFrom', 'StateTicks', 'TransitTicks', 'Journey',
                                      'ReactorOn') if k in v}
            out['vessel %s' % v.get('Id', '?')] = keep
        for dk in d.get('Docks', []):
            out['dock %s' % dk.get('Id', '?')] = {k: dk[k] for k in ('Name', 'Dimension', 'Owner', 'Access', 'Vessel', 'Bay') if k in dk}
    dims = os.path.join(world, 'dimensions')
    if os.path.isdir(dims):
        for root, _dirs, files in os.walk(dims):
            for f in files:
                if f == 'starhaven_habitats.dat':
                    d = read_nbt(os.path.join(root, f)).get('data', {})
                    lists = {k: len(v) for k, v in d.items() if isinstance(v, list)}
                    out['habitats ' + os.path.relpath(root, dims)] = lists
    pdir = os.path.join(world, 'playerdata')
    if os.path.isdir(pdir):
        for f in sorted(os.listdir(pdir)):
            if not f.endswith('.dat'):
                continue
            p = read_nbt(os.path.join(pdir, f))
            att = p.get('fabric:attachments', {})
            sh = {k: v for k, v in att.items() if k.startswith('starhaven:')}
            disc = 0
            for v in sh.values():
                if isinstance(v, dict):
                    for k2, v2 in v.items():
                        if 'iscover' in k2 or 'esearch' in k2:
                            disc += len(v2) if isinstance(v2, list) else 0
            out['player ' + f[:8]] = {'dimension': p.get('Dimension'), 'inventory stacks': len(p.get('Inventory', [])),
                                      'starhaven attachments': sorted(sh.keys()), 'discoveries+research': disc}
    return out


def main():
    worlds = sys.argv[1:]
    if not worlds:
        print(__doc__)
        return 1
    sums = [summary(w) for w in worlds]
    for w, s in zip(worlds, sums):
        print('== ' + w)
        for k, v in s.items():
            print('  %s: %s' % (k, v))
    if len(sums) == 2:
        a, b = sums
        print('== changes')
        for k in sorted(set(a) | set(b)):
            if a.get(k) != b.get(k):
                print('  %s: %s -> %s' % (k, a.get(k), b.get(k)))
    return 0


if __name__ == '__main__':
    sys.exit(main())
