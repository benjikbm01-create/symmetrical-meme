#!/usr/bin/env python3
"""Starhaven Stage 6D art (workstream Galaxy): the Deep-Space Observatory machine block and the galaxy map's star-glow
sprite. 16x16 block textures in the house style plus one GUI sprite, and a review contact sheet.

Run:  python3 tools/art/generate_textures_stage6_galaxy.py

Writes
  * src/main/resources/assets/starhaven/textures/block/deep_space_observatory_{front,front_on,side,top}.png
  * src/main/resources/assets/starhaven/textures/gui/galaxy_glow.png   (64x64 white radial glow, tinted in code)
  * docs/art/contact_sheet_stage6_galaxy.png   (faces at 8x, model renders off/on, a line-up next to the Stage 5
    capstones, the glow tinted in each star's colour on the map's background)

Models, blockstates, loot and text come from tools/data/generate_stage6_galaxy_data.py.

Same art direction and toolkit as the Stage 5 machines (palettes and helpers are imported): light from the top-left,
every pixel placed by hand or by a deliberate geometric rule (a circle, a vane), no noise, no recolours. The
observatory's identity: clean white enamel around a big round telescope aperture - a titanium bezel, the dark tube
with a few stars, the deep-blue primary mirror and the four-vane spider holding the secondary - over a spectrograph
readout. Idle: dim mirror, dark spectrum, amber lamp. Surveying: the mirror glints cyan, the stars shine and the
spectrum lights up (with its absorption lines), teal lamp. The capstones it sits beside are graphite/violet (array)
and navy/white dish (relay), so the three read apart at a glance.

The glow sprite is the one procedural image here: like the celestial textures (CLAUDE.md), it is a smooth radial
falloff, not pixel art, because it is drawn at many sizes and tinted in each star's colour.
"""
import math
import os
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
from pixelkit import Canvas, hexc, blend, grid, VIOLET, CRYO, PV, SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, \
    SH_CYAN, SH_GREEN, SH_RED, SH_TITAN  # noqa: E402
import generate_textures as g1  # noqa: E402
import generate_textures_stage4_worlds as g4  # noqa: E402
from generate_textures_stage2 import circle, render_model  # noqa: E402
from generate_textures_stage5 import casing, lit3, orientable, AMB, SILVER, FROST, LOCK_AMBER, LOCK_TEAL  # noqa: E402

TEX = g1.TEX
DOC_DIR = g1.DOC_DIR
W, G, T, O, N, CY = SH_WHITE, SH_GRAPH, SH_TEAL, SH_ORANGE, SH_NAVY, SH_CYAN
SKY = hexc('060c16')
STARS = [(4, 6), (11, 7), (7, 3), (9, 10)]        # hand-placed, in the dark ring between mirror and tube wall
SPECTRUM = [SH_RED[3], O[3], AMB[3], hexc('f2e35a'), SH_GREEN[3], T[3], CY[3], PV[3], VIOLET[3]]
ABSORPTION = (4, 8)                                # dark lines in the lit spectrum (x)


def _front(on):
    c = casing(Canvas(), W)
    cx, cy = 7.5, 6.5
    circle(c, cx, cy, 5.2, 6.3, lit3(SH_TITAN[4], SH_TITAN[2], SH_TITAN[1]))      # bezel
    circle(c, cx, cy, -1, 5.2, lambda x, y, d, s: SKY)                            # dark tube
    circle(c, cx, cy, 4.6, 5.2, lit3(G[2], G[1], G[0]))                          # tube wall
    # primary mirror seen down the tube: lit rim upper-left, a glint when surveying
    if on:
        circle(c, cx, cy, -1, 3.4, lambda x, y, d, s: CY[3] if (s > 2.5 and d > 2.4) else (PV[3] if d > 2.4 else PV[2]))
    else:
        circle(c, cx, cy, -1, 3.4, lambda x, y, d, s: PV[2] if (s > 2.5 and d > 2.4) else (PV[1] if d > 2.4 else PV[0]))
    for x, y in STARS:
        c.px(x, y, (hexc('ffffff') if (x + y) % 2 else CY[4]) if on else N[3])
    # X spider: four thin vanes from the secondary mirror to the tube wall
    for k in (1, 2, 3):
        c.px(7 - k, 6 - k, G[3]); c.px(8 + k, 6 - k, G[3])
        c.px(7 - k, 7 + k, G[2]); c.px(8 + k, 7 + k, G[2])
    grid(c, ['ab', 'bc'], {'a': G[4], 'b': G[3], 'c': G[1]}, 7, 6)          # secondary mirror housing
    # spectrograph readout x2..10, y12..14, and the lamp
    grid(c, ['333333333',
             '3.......1',
             '111111111'], {'3': G[3], '1': G[1]}, 2, 12)
    for i, x in enumerate(range(3, 10)):
        col = SPECTRUM[i + 1] if on else (G[2] if i % 2 else G[1])
        if on and x in ABSORPTION:
            col = blend(col, SKY, 0.65)
        c.px(x, 13, col)
    lamp = LOCK_TEAL if on else LOCK_AMBER
    grid(c, ['.33.', '3ab1', '3bc1', '.11.'], {'a': lamp[0], 'b': lamp[1], 'c': lamp[2], '3': G[3], '1': G[1]}, 11, 11)
    return c


def deep_space_observatory_front():
    return _front(False)


def deep_space_observatory_front_on():
    return _front(True)


def deep_space_observatory_side():
    """Side: the detector's cryocooler - a bank of silver radiator fins with frosted tips behind a graphite frame - a
    cryo line (ice-blue, frosted clamp) and a teal data stripe, on white enamel with a teal accent along the top."""
    c = casing(Canvas(), W)
    c.hline(1, 14, 1, T[3]); c.hline(1, 14, 2, T[1])
    c.rect(2, 4, 13, 9, G[1])
    for x in range(3, 13):
        if x % 2:
            c.vline(x, 4, 9, SILVER[3] if x < 8 else SILVER[2])
            c.px(x, 4, FROST)
            c.px(x, 9, SILVER[1])
    c.hline(2, 13, 3, G[3]); c.hline(2, 13, 10, G[0])
    for x in range(1, 15):                                                 # cryo line
        c.px(x, 12, CRYO[3] if x % 3 else CRYO[4])
        c.px(x, 13, CRYO[1])
    grid(c, ['42', '42', '21'], {'4': FROST, '2': SILVER[2], '1': SILVER[0]}, 6, 11)   # frosted clamp
    c.hline(1, 14, 14, T[2])
    return c


def deep_space_observatory_top():
    """Top: the telescope's dew cap seen from above - a titanium ring around a six-petal iris shutter (alternate
    petals lit and shaded) with a small dark aperture - and four bolts, on white enamel with a teal corner mark."""
    c = casing(Canvas(), W)
    cx, cy = 7.5, 7.5
    circle(c, cx, cy, 4.6, 6.0, lit3(SH_TITAN[4], SH_TITAN[2], SH_TITAN[1]))

    def petal(x, y, d, s):
        a = (math.degrees(math.atan2(y - cy, x - cx)) + 360) % 360
        k = int(a // 60)
        return W[3] if k % 2 else W[1]
    circle(c, cx, cy, 1.2, 4.6, petal)
    circle(c, cx, cy, -1, 1.2, lambda x, y, d, s: SKY)
    for x, y in ((1, 1), (14, 1), (1, 14), (14, 14)):
        c.px(x, y, G[2])
    c.px(2, 1, T[3]); c.px(1, 2, T[3])
    return c


def galaxy_glow():
    """64x64 white glow: a soft halo with a brighter core; tinted and scaled per star in the galaxy map."""
    size = 64
    img = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    px = img.load()
    r = size / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - r, y + 0.5 - r) / r
            if d >= 1:
                continue
            halo = (1 - d) ** 2.4
            core = math.exp(-(d / 0.16) ** 2)
            a = min(1.0, 0.75 * halo + 0.9 * core)
            px[x, y] = (255, 255, 255, int(round(255 * a)))
    return img


BLOCK_TEX = [('deep_space_observatory_front', deep_space_observatory_front),
             ('deep_space_observatory_front_on', deep_space_observatory_front_on),
             ('deep_space_observatory_side', deep_space_observatory_side),
             ('deep_space_observatory_top', deep_space_observatory_top)]
NEIGHBOURS = [('nav array', 'interstellar_nav_array'), ('nav array on', 'interstellar_nav_array_on'),
              ('relay', 'deep_space_relay'), ('relay on', 'deep_space_relay_on')]
STAR_COLOURS = [('sol', 0xFFF1C8), ('halcyon', 0xF6C98A), ('elysian', 0x9FE3FF), ('obsidian', 0xFF8A4A), ('nyx', 0xB8A8FF)]
BLUE = (170, 205, 220, 255)


def tinted(glow, rgb, size, alpha=1.0):
    r, g_, b = (rgb >> 16) & 255, (rgb >> 8) & 255, rgb & 255
    im = glow.resize((size, size), Image.BILINEAR)
    out = Image.new('RGBA', im.size)
    src, dst = im.load(), out.load()
    for y in range(im.height):
        for x in range(im.width):
            a = src[x, y][3]
            dst[x, y] = (r, g_, b, int(a * alpha))
    return out


def contact_sheet(images, glow):
    font = g4._font()
    W_ = 10 + 4 * 140 + 2 * 130 + 20
    sheet = Image.new('RGBA', (W_, 900), g1.BG)
    d = ImageDraw.Draw(sheet)
    d.text((12, 12), 'Starhaven Stage 6D contact sheet (Galaxy) - Deep-Space Observatory faces at 8x, model off / on, '
                     'line-up with the Stage 5 capstones, galaxy-map glow sprite', fill=g1.INK, font=font)
    y = 40
    for k, (n, _) in enumerate(BLOCK_TEX):
        x = 10 + k * 140
        d.text((x, y), n.replace('deep_space_observatory', 'dso'), fill=BLUE, font=font)
        bg = g1.checker(128, 128)
        bg.alpha_composite(images[n].resize((128, 128), Image.NEAREST))
        sheet.alpha_composite(bg, (x, y + 14))
    x = 10 + 4 * 140 + 10
    for on in (False, True):
        im = render_model(orientable('deep_space_observatory', on), images, scale=4)
        sheet.alpha_composite(im, (x, y + 8))
        d.text((x, y + 12 + im.height), 'on' if on else 'off', fill=g1.INK_DIM, font=font)
        x += im.width + 10
    y += 190
    d.text((10, y), 'LINE-UP at in-game-like scale: observatory off / on, then the Stage 5 capstones', fill=g1.INK, font=font)
    x = 10
    for on in (False, True):
        im = render_model(orientable('deep_space_observatory', on), images, scale=3)
        sheet.alpha_composite(im, (x, y + 18))
        x += im.width + 8
    for lbl, name in NEIGHBOURS:
        mdl, imgs = g4.load_existing_model(name)
        im = render_model(mdl, imgs, scale=3)
        sheet.alpha_composite(im, (x, y + 18))
        d.text((x, y + 22 + im.height), lbl, fill=g1.INK_DIM, font=font)
        x += im.width + 8
    y += 160
    d.text((10, y), 'GLOW SPRITE: raw (on a checker), then tinted per star on the map background at 40 / 22 / 12 px '
                    '(charted, resolvable, unknown)', fill=g1.INK, font=font)
    bg = g1.checker(128, 128)
    bg.alpha_composite(glow.resize((128, 128), Image.BILINEAR))
    sheet.alpha_composite(bg, (10, y + 18))
    panel = Image.new('RGBA', (5 * 130, 150), (4, 7, 13, 255))
    for k, (name, rgb) in enumerate(STAR_COLOURS):
        cx = 65 + k * 130
        for size, alpha, yy in ((80, 0.95, 40), (44, 0.45, 95), (24, 0.35, 130)):
            t = tinted(glow, rgb, size, alpha)
            layer = Image.new('RGBA', panel.size, (0, 0, 0, 0))
            layer.alpha_composite(t, (cx - size // 2, yy - size // 2))
            # additive, as drawn in game
            p, l_ = panel.load(), layer.load()
            for py in range(panel.height):
                for px_ in range(panel.width):
                    a = l_[px_, py][3] / 255
                    if a:
                        r0, g0, b0, _ = p[px_, py]
                        r1, g1_, b1, _ = l_[px_, py]
                        p[px_, py] = (min(255, int(r0 + r1 * a)), min(255, int(g0 + g1_ * a)), min(255, int(b0 + b1 * a)), 255)
        ImageDraw.Draw(panel).text((cx - 20, 2), name, fill=(200, 212, 222, 255), font=font)
    sheet.alpha_composite(panel, (150, y + 18))
    sheet = sheet.crop((0, 0, W_, y + 18 + 160))
    return sheet


def save(img_or_canvas, kind, name):
    path = os.path.join(TEX, kind, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img = img_or_canvas.image() if isinstance(img_or_canvas, Canvas) else img_or_canvas
    img.save(path)
    return img


def main():
    blocks = [(n, save(fn(), 'block', n)) for n, fn in BLOCK_TEX]
    for n, im in blocks:
        alphas = {px[3] for px in im.get_flattened_data()}
        if alphas != {255}:
            print(f'  WARNING block/{n}: alpha values {sorted(alphas)}')
    glow = save(galaxy_glow(), 'gui', 'galaxy_glow')
    images = dict(blocks)
    os.makedirs(DOC_DIR, exist_ok=True)
    sheet = contact_sheet(images, glow)
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_stage6_galaxy.png'))
    print(f'wrote {len(blocks)} block textures, the glow sprite and the contact sheet {sheet.size}')


if __name__ == '__main__':
    main()
