#!/usr/bin/env python3
"""Textures, models and blockstates of the everyday-resource ores (table in tools/data/vanilla_ores.py), and the
review sheet docs/art/contact_sheet_ores.png.

Each ore is its host block's own Starhaven texture with an ORIGINAL fleck pattern per mineral composited on top:
hand-placed pixel clusters (one shape language per mineral, so an ore reads at a glance on any host) in a
Starhaven palette. Nothing is copied or traced from vanilla:
  iron      chunky rounded nuggets, tan-pink
  copper    branching veins, orange with teal patina pixels
  gold      many small bright chips, yellow
  redstone  round beads with one glowing pixel each, red
  lapis     angular diagonal shards, blue
  coal      dull black lumps with a grey glint (a light halo on dark hosts)
  diamond   faceted diamond-shaped gems with white sparkle, cyan
  emerald   upright six-sided crystals, green (few: the rare one)
The cluster rim ('#') is derived from the host pixel underneath: darker on light hosts, lighter on dark ones.

Run: python3 tools/art/generate_textures_ores.py
Writes src/main/resources/assets/starhaven/{textures/block,models/block,models/item,blockstates}/<ore>.json/png and
docs/art/contact_sheet_ores.png.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import json
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
sys.path.insert(0, os.path.join(ROOT, 'tools', 'data'))
import vanilla_ores as V  # noqa: E402

ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
TEX = os.path.join(ASSETS, 'textures/block')
DOC = os.path.join(ROOT, 'docs/art')


def hexc(h):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


# d = shadow, m = body, l = lit face, h = highlight, g = the mineral's accent
PALETTES = {
    'iron': {'d': '8a5a48', 'm': 'c08a70', 'l': 'e0b49a', 'h': 'f6dccb', 'g': 'f6dccb'},
    'copper': {'d': '8a3f1c', 'm': 'c8682e', 'l': 'ec9555', 'h': 'ffc89a', 'g': '3fb5a0'},
    'gold': {'d': '9a6a10', 'm': 'e0aa22', 'l': 'fad84a', 'h': 'fff6b8', 'g': 'fff6b8'},
    'redstone': {'d': '6e0f0f', 'm': 'b51e1e', 'l': 'e23a2a', 'h': 'ff6a52', 'g': 'ffc4b4'},
    'lapis': {'d': '1d3e9e', 'm': '3462d4', 'l': '5c90f2', 'h': 'b8d4ff', 'g': 'b8d4ff'},
    'coal': {'d': '0c0c0e', 'm': '1f1f24', 'l': '35353d', 'h': '9a9aa8', 'g': '9a9aa8'},
    'diamond': {'d': '1c8a96', 'm': '3ccbd6', 'l': '8ff3f2', 'h': 'f2ffff', 'g': 'f2ffff'},
    'emerald': {'d': '0e6b34', 'm': '18a653', 'l': '4fe08a', 'h': 'c8ffd8', 'g': 'c8ffd8'},
}

# 16x16 fleck patterns: '.' = host, '#' = rim (from the host), d/m/l/h/g = the mineral's palette
PATTERNS = {
    'iron': [
        "................",
        "..###...........",
        ".#hlm#......##..",
        ".#lmmd#....#hl#.",
        "..#mdd#...#lmmd#",
        "...###.....#md#.",
        "............##..",
        ".......###......",
        "......#hlm#.....",
        "......#lmd#.....",
        ".......#d#...##.",
        "........#...#hl#",
        "..##........#md#",
        ".#hm#........##.",
        ".#md#...........",
        "..##............",
    ],
    'copper': [
        "................",
        "...##...........",
        "..#lm#.....###..",
        "..#hlg#...#lmm#.",
        "...#mmd#.#hlgd#.",
        "....#dm##lmd##..",
        ".....#ddmd#.....",
        "......####......",
        "................",
        "..##........##..",
        ".#lm#......#hl#.",
        ".#gmd#....#lmgd#",
        "..#dd#.....#dd#.",
        "...##.......##..",
        "................",
        "................",
    ],
    'gold': [
        "................",
        ".....##.........",
        "....#hl#....##..",
        "....#md#...#hl#.",
        ".....##....#ld#.",
        "..##........##..",
        ".#hl#...........",
        ".#ld#.....##....",
        "..##.....#hm#...",
        ".........#md#...",
        "....##....##....",
        "...#hl#......##.",
        "...#lmd#....#hl#",
        "....#d#.....#md#",
        ".....#.......##.",
        "................",
    ],
    'redstone': [
        "................",
        "..##.......##...",
        ".#hm#.....#lm#..",
        ".#mgd#...#lgmd#.",
        "..#dd#....#mdd#.",
        "...##......##...",
        "......##........",
        ".....#lm#.......",
        ".....#gmd#..##..",
        "......#d#..#hm#.",
        ".......#...#gd#.",
        "..##........##..",
        ".#lm#...........",
        ".#mgd#....##....",
        "..#d#....#gm#...",
        "...#......##....",
    ],
    'lapis': [
        "................",
        "..#.........#...",
        ".#l#.......#h#..",
        "#hlm#.....#lm#..",
        ".#mmd#...#lmd#..",
        "..#dd#....#d#...",
        "...##......#....",
        "........#.......",
        ".......#h#......",
        "......#lmm#.....",
        ".......#md#..#..",
        "........#...#l#.",
        "..#........#lmd#",
        ".#h#........#d#.",
        ".#ld#........#..",
        "..#.#...........",
    ],
    'coal': [
        "................",
        "..###.......##..",
        ".#mhm#.....#mh#.",
        "#dmlmd#...#dlmd#",
        ".#dmmd#....#dd#.",
        "..###.......##..",
        "................",
        "......###.......",
        ".....#mhmd#.....",
        "....#dlmmd#.....",
        ".....#ddd#......",
        "......###...##..",
        "..##.......#hm#.",
        ".#hm#.....#dmd#.",
        ".#md#......###..",
        "..##............",
    ],
    'diamond': [
        "................",
        "...#............",
        "..#h#.......#...",
        ".#hlm#.....#h#..",
        "..#md#....#lmd#.",
        "...#.......#d#..",
        "............#...",
        "......#.........",
        ".....#h#........",
        "....#hlm#.......",
        ".....#md#...#...",
        "......#....#h#..",
        "..#.......#lmd#.",
        ".#h#.......#d#..",
        "#lmd#.......#...",
        ".#d#............",
    ],
    'emerald': [
        "................",
        "...##...........",
        "..#hl#......##..",
        "..#lm#.....#hl#.",
        "..#lm#.....#lm#.",
        "..#md#.....#md#.",
        "...##.......##..",
        "................",
        "................",
        ".......##.......",
        "......#hl#......",
        "......#lm#......",
        "......#md#......",
        ".......##.......",
        "................",
        "................",
    ],
}


def lum(c):
    return 0.299 * c[0] + 0.587 * c[1] + 0.114 * c[2]


def rim(host_px):
    """Cluster rim from the host pixel: a darker edge on light rock, a lighter halo on dark rock."""
    if lum(host_px) > 62:
        return tuple(int(v * 0.5) for v in host_px[:3]) + (255,)
    return tuple(int(v + (235 - v) * 0.28) for v in host_px[:3]) + (255,)


def compose(host_img, mineral):
    pal = {k: hexc(v) for k, v in PALETTES[mineral].items()}
    rows = PATTERNS[mineral]
    assert len(rows) == 16 and all(len(r) == 16 for r in rows), mineral
    out = host_img.copy()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            if ch == '#':
                out.putpixel((x, y), rim(host_img.getpixel((x, y))))
            else:
                out.putpixel((x, y), pal[ch])
    return out


def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w') as f:
        json.dump(obj, f, indent=2)
        f.write('\n')


def host_texture(host):
    name = V.HOST_TEXTURE.get(host, host)
    return Image.open(os.path.join(TEX, name + '.png')).convert('RGBA').crop((0, 0, 16, 16))


def contact_sheet(rendered):
    """One band per world: the host, each ore at 8x, and a 4x4 wall of host with the ores mixed in (in-world look)."""
    scale, pad, label_w = 8, 10, 120
    tile = 16 * scale
    worlds = list(V.WORLDS)
    wall_px = 4 * 16 * 2
    band = max(tile, wall_px) + pad
    width = label_w + pad + 4 * (tile + pad) + wall_px + pad
    sheet = Image.new('RGBA', (width, pad + len(worlds) * band + 24), (28, 30, 36, 255))
    d = ImageDraw.Draw(sheet)
    d.text((pad, 6), 'Starhaven world ores: host | ores (8x) | in-world wall (2x)', fill=(220, 226, 232, 255))
    y = pad + 20
    for w in worlds:
        ores = [o for o in V.ores(w)]
        d.text((pad, y + 4), V.WORLDS[w][1], fill=(240, 240, 240, 255))
        x = label_w + pad
        hosts = []
        for o in ores:
            if o[3] not in hosts:
                hosts.append(o[3])
        cells = [(h, host_texture(h)) for h in hosts] + [(o[1], rendered[o[1]]) for o in ores]
        for name, img in cells[:4]:
            sheet.paste(img.resize((tile, tile), Image.NEAREST), (x, y))
            d.text((x, y + tile - 12), name, fill=(255, 255, 255, 255))
            x += tile + pad
        x = label_w + pad + 4 * (tile + pad)
        layout = ["hhOh", "hohh", "hhhO", "Ohho"]
        for j, row in enumerate(layout):
            for i, ch in enumerate(row):
                if ch == 'h':
                    img = host_texture(hosts[(i + j) % len(hosts)])
                else:
                    img = rendered[ores[(0 if ch == 'o' else len(ores) - 1)][1]]
                sheet.paste(img.resize((32, 32), Image.NEAREST), (x + i * 32, y + j * 32))
        y += band
    return sheet


def main():
    rendered = {}
    for world, block, mineral, host, *_ in V.ores():
        img = compose(host_texture(host), mineral)
        img.save(os.path.join(TEX, block + '.png'))
        rendered[block] = img
        write_json(os.path.join(ASSETS, 'models/block', block + '.json'),
                   {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'starhaven:block/{block}'}})
        write_json(os.path.join(ASSETS, 'models/item', block + '.json'), {'parent': f'starhaven:block/{block}'})
        write_json(os.path.join(ASSETS, 'blockstates', block + '.json'),
                   {'variants': {'': {'model': f'starhaven:block/{block}'}}})
    os.makedirs(DOC, exist_ok=True)
    sheet = contact_sheet(rendered)
    sheet.save(os.path.join(DOC, 'contact_sheet_ores.png'))
    print(f'wrote {len(rendered)} ore textures, models and blockstates; contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
