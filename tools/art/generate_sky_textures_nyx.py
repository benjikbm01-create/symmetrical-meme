#!/usr/bin/env python3
"""Starhaven Stage 6G sky: the Nyx system's worlds as pixel-art bodies, its great nebula, and the review sheet.

Run:  python3 tools/art/generate_sky_textures_nyx.py          (textures, profile check, contact sheet)
      python3 tools/art/generate_sky_textures_nyx.py sheet    (profile check and contact sheet only)

Writes into src/main/resources/assets/starhaven/textures/environment/sky/:
  px_noctis.png / px_noctis_night.png   Noctis: a near-black indigo world; its deep valleys and lakes glow teal (the
                                        night map lights them on the dark side - most of Noctis is in shadow)
  px_glacius.png                        Glacius: white ice sheets, blue-grey mountain chains, a few dark geothermal vales
  px_umbra.png                          Umbra: charcoal-violet, long black rift valleys, violet specks of crystal fields
  nebula_nyx.png / nebula_nyx_teal.png  the Veil, the great violet-and-teal nebula of the Nyx sky (512x512, smooth,
                                        linearly filtered: the high-res exception, like every nebula)
and docs/art/contact_sheet_sky_nyx.png (maps, globes, and mock views of the four Nyx skies from their JSON profiles,
drawn with the Stage 4 re-implementation of CelestialRenderer). The skies themselves are data
(assets/starhaven/skies/<id>.json) drawn by the shared CelestialRenderer; nothing here is render code.

Same art direction as generate_sky_textures_stage5.py: each body its own small palette, continuous tones become
colours only through an ordered dither between neighbouring palette entries; features are designed.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_sky_textures import OUT_DIR, DOC_DIR, Sphere, fbm, clamp01, smoothstep, gen_nebula  # noqa: E402
from generate_sky_textures_stage4 import (SKY_DIR, pal, quant, dmask, save_idx, lat_deg, lon_deg, great_circle, plot,  # noqa: E402
                                          crater, population, render_sky, globe_px, validate_profiles)

SKIES = ['nyx_orbit', 'noctis', 'glacius', 'umbra']

# ===================================================================================================== NOCTIS
NOC = pal('06050c', '0c0a18', '141028', '1c1638', '261e4a', '0c3a3a', '128078', '30d0b8', '9cfff0')
#          0 abyss    1 dark      2 forest   3 hills    4 high     5 lake dark 6 lake      7 glow     8 glow hl


def gen_noctis():
    sph = Sphere(256, 128)
    land = fbm(sph.p, 1.8, 4, seed=6101)
    idx = quant(clamp01(0.5 + 0.35 * land), 5)
    rng = np.random.default_rng(6102)
    valley = np.zeros(sph.lat.shape, bool)
    for k in range(22):                                         # winding valley systems
        gl, gn = great_circle(rng.uniform(-70, 70), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(20, 70))
        keep = rng.random(len(gl)) < 0.9
        plot(valley, gl[keep], gn[keep], 1)
    lakes = (land < -1.35)
    idx = np.where(valley, 6, idx)
    idx = np.where(lakes, 5, idx)
    save_idx('px_noctis.png', idx, NOC)
    # night map: the valleys and lakes glow (fringe dimmer), scattered glow of the fungal reaches
    fung = dmask(clamp01((fbm(sph.p, 4.0, 2, seed=6103) - 0.9) * 1.5))
    glow = np.where(valley, 0.9, np.where(lakes, 0.55, np.where(fung, 0.3, 0.0))).astype(np.float32)
    nidx = np.where(valley & np.roll(valley, 1, 1), 8, np.where(valley | lakes, 7, 6))
    save_idx('px_noctis_night.png', nidx, NOC, alpha=glow)


# ===================================================================================================== GLACIUS
GLA = pal('3a4a5e', '5e7286', '8aa0b4', 'b4c8d8', 'd8e6f0', 'f4fafe', '2a2622', '4a3a2e')


def gen_glacius():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    sheet = 0.62 + 0.2 * fbm(sph.p, 2.2, 3, seed=6201) + 0.15 * np.abs(np.sin(np.radians(lat)))
    idx = 2 + quant(clamp01(sheet), 4)                             # snow and ice sheets
    rng = np.random.default_rng(6202)
    ridge = np.zeros(sph.lat.shape, bool)
    for k in range(16):                                          # mountain chains
        gl, gn = great_circle(rng.uniform(-60, 60), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(25, 60))
        plot(ridge, gl, gn, 1)
    idx = np.where(ridge, 1, idx)
    idx = np.where(ridge & np.roll(ridge, 1, 0), 0, idx)
    for la, lo, r in population(rng, 7, 2.0, 4.0, lat_limit=50):  # dark geothermal vales
        d = np.hypot((lon_deg(sph) - lo + 180) % 360 - 180, lat - la)
        idx = np.where(d < r, 6, idx)
        idx = np.where((d >= r) & (d < r + 1.2), 7, idx)
    save_idx('px_glacius.png', idx, GLA)


# ===================================================================================================== UMBRA
UMB = pal('050408', '0c0a12', '15121e', '1e1a2a', '2a2438', '3a3250', '6a3cb0', 'b07af0')


def gen_umbra():
    sph = Sphere(256, 128)
    t = 0.45 + 0.3 * fbm(sph.p, 2.5, 3, seed=6301)
    rng = np.random.default_rng(6302)
    for la, lo, r in population(rng, 20, 1.5, 5.0, lat_limit=75):
        crater(t, sph, la, lo, r, depth=0.12, rim=0.08)
    idx = 1 + quant(clamp01(t), 5)
    rift = np.zeros(sph.lat.shape, bool)
    for k in range(12):
        gl, gn = great_circle(rng.uniform(-70, 70), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(30, 80))
        plot(rift, gl, gn, 1)
    idx = np.where(rift, 0, idx)
    crys = dmask(clamp01((fbm(sph.p, 6.0, 2, seed=6303) - 1.1) * 2))
    idx = np.where(crys & ~rift, 6, idx)
    idx = np.where(crys & ~rift & dmask(np.full_like(t, 0.3)), 7, idx)
    save_idx('px_umbra.png', idx, UMB)


# ===================================================================================================== the Veil
def gen_nebulae():
    gen_nebula('nebula_nyx', {'seed': 6401, 'outer': '5a2aa0', 'inner': 'b070ff', 'core': 'ffd8ff', 'fil': 'e0a0ff',
                                  'dust': '0a0614', 'stars': 18})
    gen_nebula('nebula_nyx_teal', {'seed': 6411, 'outer': '0e5a6a', 'inner': '40d8d0', 'core': 'd0fff8', 'fil': '90fff0',
                                       'dust': '040a0e', 'stars': 12})


# ===================================================================================================== sheet
VIEWS = {
    'nyx_orbit': ([(0, -25, 0.1, 'Noctis below: glowing valleys'), (60, 30, 0.1, 'the Veil nebula'),
                   (150, 15, 0.1, 'Glacius and Umbra, the dim violet star')], None),
    'noctis': ([(270, 6, 0.27, 'eternal dusk: the afterglow'), (90, 35, 0.27, 'stars, the Veil, the aurora'),
                ('glacius', 0, 0.27, 'Glacius rising')], ('#141028', '#1c1638')),
    'glacius': ([(90, 20, 0.08, 'pale cold day, a small violet sun'), (270, 8, 0.24, 'violet sunset'),
                 (0, 40, 0.45, 'night: Noctis and the Veil')], ('#d8e6f0', '#b4c8d8')),
    'umbra': ([(90, 25, 0.1, 'black sky by day'), (0, 30, 0.1, 'the Veil over Umbra'), ('noctis', 0, 0.45, 'Noctis, a dark disc')],
              ('#15121e', '#1e1a2a')),
}
GLOBES = [('px_noctis', 'Noctis'), ('px_glacius', 'Glacius'), ('px_umbra', 'Umbra')]


def build_contact_sheet():
    W = 1760
    sheet = Image.new('RGB', (W, 3200), (10, 10, 18))
    dr = ImageDraw.Draw(sheet)
    try:
        font, big = ImageFont.load_default(size=15), ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 6G sky - the Nyx system (tools/art/generate_sky_textures_nyx.py)', fill=(230, 235, 245), font=big)

    def paste(arr, xy):
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    y, x = 60, 20
    for name in ('px_noctis', 'px_noctis_night', 'px_glacius', 'px_umbra', 'nebula_nyx', 'nebula_nyx_teal'):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA')
        sc = 2 if im.size[0] == 256 else 0.5
        big_im = im.resize((int(im.size[0] * sc), int(im.size[1] * sc)), Image.NEAREST if sc >= 1 else Image.LANCZOS)
        if x + big_im.size[0] > W - 20:
            x = 20
            y += 290
        bg = Image.new('RGBA', big_im.size, (0, 0, 0, 255))
        bg.alpha_composite(big_im)
        sheet.paste(bg.convert('RGB'), (x, y))
        dr.text((x, y - 18), f'{name}.png {im.size[0]}x{im.size[1]}', fill=(200, 210, 225), font=font)
        x += big_im.size[0] + 24
    y += 300
    gx = 20
    for name, cap in GLOBES:
        img = globe_px(name, 240, lon0=200, tilt=10, scale=0.98)
        paste(img, (gx, y))
        dr.text((gx, y + 242), cap, fill=(200, 210, 225), font=font)
        gx += 260
    y += 290
    dr.text((20, y), 'Mock sky views from skies/*.json (Stage 4 re-implementation of CelestialRenderer; ground = flat colour)',
            fill=(230, 235, 245), font=big)
    y += 40
    vw, vh = 560, 315
    for name in SKIES:
        prof = json.load(open(os.path.join(SKY_DIR, name + '.json')))
        views, ground = VIEWS[name]
        x = 20
        for az, el, tod, cap in views:
            img = render_sky(prof, az, el, tod, size=(vw, vh), ground=ground)
            paste(img, (x, y))
            dr.text((x, y + vh + 2), f'{name}: {cap}', fill=(200, 210, 225), font=font)
            x += vw + 20
        y += vh + 34
    sheet = sheet.crop((0, 0, W, y + 10))
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky_nyx.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_nyx.png')


def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    if 'sheet' not in args:
        gen_noctis()
        gen_glacius()
        gen_umbra()
        gen_nebulae()
    validate_profiles(SKIES)
    build_contact_sheet()


if __name__ == '__main__':
    main(sys.argv[1:])
