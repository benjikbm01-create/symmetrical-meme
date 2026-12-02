#!/usr/bin/env python3
"""Starhaven Stage 6D art (workstream Propulsion): the two new ship-upgrade sprites and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage6_propulsion.py

Writes
  * src/main/resources/assets/starhaven/textures/item/upgrade_fusion_drive.png
  * src/main/resources/assets/starhaven/textures/item/upgrade_fold_drive.png
  * docs/art/contact_sheet_stage6_propulsion.png  (both at 8x, inventory-slot previews beside the engine family:
    Efficient Engine, Deep-Space Drive, Ion Drive, Interstellar Drive)

Same art direction and toolkit as the Stage 5 sprites (palettes and helpers imported): light from the top-left, every
pixel placed by a deliberate geometric rule or a hand-placed list, no noise, no recolours. Each reads apart from the
family at a glance:

  Fusion Drive       a squat magnetic bottle (a horizontal torus in dark rhenium-steel wound with silver coils)
                     holding an orange-white plasma ring, over a flared rhenium nozzle with a blue exhaust core
  Fold Drive Mk II   the Interstellar Drive's silver-and-navy field ring stood upright and rebuilt around a faceted
                     pink windglass lens (Zephyria) with a cyan glint, two violet fold arcs and a gold "II" mark
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, VIOLET  # noqa: E402
import generate_textures as g1  # noqa: E402
import generate_textures_stage4_worlds as g4  # noqa: E402
from generate_textures import OUT_LIT, OUT_SHADOW  # noqa: E402
from generate_textures_stage2 import circle  # noqa: E402
from generate_textures_stage5 import SILVER, ARC, N, G  # noqa: E402

TEX = g1.TEX
DOC_DIR = g1.DOC_DIR


def ramp(*hs):
    return [hexc(h) for h in hs]


# Ramps: [outline/darkest, dark, mid, light, highlight]. One job per ramp.
RHEN = ramp('15181f', '262b37', '3d4558', '5e6a85', '93a2c2')     # rhenium-steel housing and nozzle (cool blue-grey)
PLASMA = ramp('5a1206', 'b8360e', 'f0741a', 'ffb648', 'fff3c8')   # fusion plasma, white-hot at its core
EXHAUST = ramp('10305a', '2a64b0', '58a6f0', 'a8dcff', 'f0faff')  # hydrogen exhaust core
GLASS = ramp('5c2a52', 'a65a8e', 'e59cc6', 'f7d2e8', 'ffffff')    # Zephyrian windglass (pink, with a cyan glint)
GOLDR = ramp('4a3204', '8a6210', 'd6a32a', 'f2d25e', 'fff2b0')    # gold "Mk II" mark
GLINT = hexc('9ff4ff')


def upgrade_fusion_drive():
    c = Canvas()
    # nozzle bell below the bottle: flares from 5 px to 11 px wide, lit on the left
    for y in range(10, 16):
        half = 1.5 + (y - 10) * 0.75
        x0, x1 = int(round(7.5 - half)), int(round(7.5 + half))
        for x in range(x0, x1 + 1):
            t = (x - x0) / max(1, x1 - x0)
            col = RHEN[3] if t < 0.2 else RHEN[2] if t < 0.5 else RHEN[1] if t < 0.85 else RHEN[0]
            if y == 15 and x0 < x < x1:                                   # the open mouth: exhaust core inside the rim
                col = EXHAUST[2] if abs(x - 7.5) > 2 else EXHAUST[4] if abs(x - 7.5) < 1 else EXHAUST[3]
            c.px(x, y, col)
    # the bottle: a horizontal torus (outer ellipse rx 7, ry 4.4), coils in silver bands, plasma in the opening
    cx, cy, rx, ry, irx, iry = 7.5, 5.5, 7.2, 4.6, 4.6, 2.1
    for y in range(16):
        for x in range(16):
            eo = ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2
            ei = ((x - cx) / irx) ** 2 + ((y - cy) / iry) ** 2
            if eo > 1.0:
                continue
            if ei <= 1.0:                                                  # the plasma ring seen through the opening
                col = PLASMA[4] if ei < 0.25 else PLASMA[3] if ei < 0.55 else PLASMA[2] if (x + y) % 2 else PLASMA[3]
                c.px(x, y, col)
                continue
            s = -(x - cx) / rx - (y - cy) / ry                             # lit upper-left
            coil = int((x - cx + 16) // 2) % 2 == 0 and y >= cy - 1        # silver windings on the near face
            if coil:
                col = SILVER[4] if s > 0.6 else SILVER[3] if s > -0.3 else SILVER[2] if s > -0.9 else SILVER[1]
            else:
                col = RHEN[4] if s > 0.9 else RHEN[3] if s > 0.1 else RHEN[2] if s > -0.7 else RHEN[1]
            c.px(x, y, col)
    c.hline(5, 10, 10, RHEN[0])                                            # throat shadow between bottle and nozzle
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


def upgrade_fold_drive():
    c = Canvas()
    cx, cy = 7.5, 7.5
    # the upright field ring: alternating silver and navy windings, lit on the upper-left
    def ring(x, y, d, s):
        ang = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        silver = int((ang + 15) // 30) % 2 == 0
        R = SILVER if silver else N
        return R[4] if s > 4 else R[3] if s > 0 else R[2] if s > -4 else R[1]
    circle(c, cx, cy, 4.6, 7.4, ring)
    # dark field inside the ring
    circle(c, cx, cy, -1, 4.6, lambda x, y, d, s: G[0] if d > 3.6 else None)
    # the faceted windglass lens (a diamond), lit facet top-left, a cyan glint
    for y in range(4, 12):
        for x in range(4, 12):
            dx, dy = abs(x - cx), abs(y - cy)
            if dx + dy > 3.6:
                continue
            upper, left = y < cy, x < cx
            col = GLASS[4] if (upper and left and dx + dy > 1.5) else GLASS[3] if upper else GLASS[2] if left else GLASS[1]
            if dx + dy < 1.1:
                col = GLASS[4]
            c.px(x, y, col)
    c.px(6, 5, GLINT)
    c.px(5, 6, GLINT)
    # two violet fold arcs leaving the ring (upper right, lower left)
    for x, y, col in ((12, 2, VIOLET[3]), (13, 3, VIOLET[2]), (13, 1, VIOLET[4]), (3, 13, VIOLET[3]), (2, 12, VIOLET[2]), (2, 14, VIOLET[4])):
        c.px(x, y, col)
    # the gold Mk II mark at the bottom right: two short bars
    for x in (12, 14):
        c.px(x, 13, GOLDR[3])
        c.px(x, 14, GOLDR[2])
        c.px(x, 15, GOLDR[1])
    c.px(7, 7, ARC)
    c.outline(OUT_LIT, OUT_SHADOW)
    return c


ITEMS = [('upgrade_fusion_drive', upgrade_fusion_drive), ('upgrade_fold_drive', upgrade_fold_drive)]
FAMILY = ['upgrade_efficient_engine', 'upgrade_deep_space_drive', 'upgrade_ion_drive', 'upgrade_interstellar_drive']


def slot(im, scale=3):
    """An inventory slot (vanilla grey, 18 px) with the item in it, scaled."""
    out = Image.new('RGBA', (18, 18), (139, 139, 139, 255))
    d = ImageDraw.Draw(out)
    d.line([(0, 0), (17, 0)], fill=(55, 55, 55, 255))
    d.line([(0, 0), (0, 17)], fill=(55, 55, 55, 255))
    d.line([(1, 17), (17, 17)], fill=(255, 255, 255, 255))
    d.line([(17, 1), (17, 17)], fill=(255, 255, 255, 255))
    out.alpha_composite(im, (1, 1))
    return out.resize((18 * scale, 18 * scale), Image.NEAREST)


def contact_sheet(items):
    font = g4._font()
    family = [(n, Image.open(os.path.join(TEX, 'item', n + '.png')).convert('RGBA')) for n in FAMILY]
    w, h = 40 + 2 * 150 + 20 + (len(FAMILY) + 2) * 66, 230
    sheet = Image.new('RGBA', (w, h), g1.BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 10), 'Starhaven Stage 6D propulsion: Fusion Drive and Fold Drive Mk II (8x) - and in inventory slots beside the '
                     'engine family', fill=g1.INK, font=font)
    x = 20
    for n, im in items:
        sheet.alpha_composite(im.resize((128, 128), Image.NEAREST), (x, 36))
        d.text((x, 170), n, fill=g1.INK, font=font)
        x += 150
    x += 20
    for n, im in family + items:
        sheet.alpha_composite(slot(im), (x, 60))
        d.text((x, 120), n.replace('upgrade_', '')[:10], fill=g1.INK, font=font)
        x += 66
    return sheet


def main():
    out = []
    for n, fn in ITEMS:
        img = fn().image()
        path = os.path.join(TEX, 'item', n + '.png')
        os.makedirs(os.path.dirname(path), exist_ok=True)
        img.save(path)
        cols = {px for px in img.get_flattened_data() if px[3]}
        print(f'  item/{n}: {len(cols)} colours')
        out.append((n, img))
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(out)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_propulsion.png'))
    print(f'wrote {len(out)} item textures, contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
