#!/usr/bin/env python3
"""Lists Starhaven machines saved in a world, for before/after checks of the Stage 7 multi-block migration.

    python3 tools/check/machine_census.py <world folder> [ids ...]      (default ids: fusion_reactor wind_turbine)

For every block entity with one of the ids (in every dimension's region files) prints its position, the block state
saved at that position (facing, lit, assembled), the parts around it (fusion_reactor_part / wind_turbine_part blocks in
its 2x2x2 / 1x3x1 footprint), the Stage 7 form marker and the contents that must survive (items, charge, counters).
Reads NBT and region files itself (no dependencies); never writes.
"""
import gzip
import io
import os
import struct
import sys
import zlib

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from world_summary import _payload  # noqa: E402


def read_chunk_nbt(data):
    s = io.BytesIO(data)
    tag = s.read(1)[0]
    n = struct.unpack('>H', s.read(2))[0]
    s.read(n)
    return _payload(s, tag)


def chunks(region_path):
    with open(region_path, 'rb') as f:
        head = f.read(4096)
        if len(head) < 4096:
            return
        for i in range(1024):
            off = int.from_bytes(head[i * 4:i * 4 + 3], 'big')
            if off == 0:
                continue
            f.seek(off * 4096)
            length = struct.unpack('>I', f.read(4))[0]
            comp = f.read(1)[0]
            raw = f.read(length - 1)
            if comp == 2:
                yield read_chunk_nbt(zlib.decompress(raw))
            elif comp == 1:
                yield read_chunk_nbt(gzip.decompress(raw))


def block_at(chunk, x, y, z):
    """(name, properties) of the block saved at world x, y, z in this chunk."""
    sy = y >> 4
    for sec in chunk.get('sections', []):
        if sec.get('Y') != sy:
            continue
        bs = sec.get('block_states')
        if not bs:
            return None
        pal = bs['palette']
        if len(pal) == 1 or 'data' not in bs:
            e = pal[0]
        else:
            bits = max(4, (len(pal) - 1).bit_length())
            per = 64 // bits
            idx = ((y & 15) * 16 + (z & 15)) * 16 + (x & 15)
            word = bs['data'][idx // per]
            if word < 0:
                word += 1 << 64
            e = pal[(word >> ((idx % per) * bits)) & ((1 << bits) - 1)]
        return e['Name'], e.get('Properties', {})
    return None


def main():
    world = sys.argv[1]
    ids = ['starhaven:' + i for i in (sys.argv[2:] or ['fusion_reactor', 'wind_turbine'])]
    dims = {'overworld': os.path.join(world, 'region')}
    dim_root = os.path.join(world, 'dimensions')
    if os.path.isdir(dim_root):
        for ns in os.listdir(dim_root):
            for d in os.listdir(os.path.join(dim_root, ns)):
                dims[f'{ns}:{d}'] = os.path.join(dim_root, ns, d, 'region')
    found = 0
    for dim, rdir in sorted(dims.items()):
        if not os.path.isdir(rdir):
            continue
        cache = {}
        for rf in sorted(os.listdir(rdir)):
            if not rf.endswith('.mca'):
                continue
            for ch in chunks(os.path.join(rdir, rf)):
                cache[(ch.get('xPos'), ch.get('zPos'))] = ch
        for ch in cache.values():
            for be in ch.get('block_entities', []):
                if be.get('id') not in ids:
                    continue
                found += 1
                x, y, z = be['x'], be['y'], be['z']
                st = block_at(ch, x, y, z)
                parts = 0
                for dx in (-1, 0, 1):
                    for dz in (-1, 0, 1):
                        for dy in (0, 1, 2):
                            c2 = cache.get(((x + dx) >> 4, (z + dz) >> 4))
                            b = block_at(c2, x + dx, y + dy, z + dz) if c2 else None
                            if b and b[0].endswith('_part'):
                                parts += 1
                items = [(i.get('id'), i.get('count', i.get('Count'))) for i in be.get('Items', [])]
                extra = {k: be[k] for k in ('Charge', 'Produced', 'PelletsUsed', 'On', 'Surge', 'StarhavenForm',
                                            'StarhavenDataVersion') if k in be}
                print(f'{dim} {be["id"]} at {x} {y} {z}: state {st[1] if st else "?"} parts around {parts} '
                      f'items {items} {extra}')
    print(f'{found} machine(s)')


if __name__ == '__main__':
    main()
