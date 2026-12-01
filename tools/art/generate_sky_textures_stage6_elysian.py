#!/usr/bin/env python3
"""Starhaven Stage 6E sky: the Elysian system's worlds as pixel-art bodies, two new emission nebulae, and the review
sheet of its skies.

Run:  python3 tools/art/generate_sky_textures_stage6_elysian.py          (textures, profile check, contact sheet)
      python3 tools/art/generate_sky_textures_stage6_elysian.py sheet    (profile check and contact sheet only)

Writes px_zephyria, px_aurora, px_pelagia, px_elysian_moon (pixel globes, Bayer-dithered palettes like Stage 4/5) and
nebula_elysian_gold / nebula_elysian_azure (high-res, linearly filtered, from the same nebula painter as the Sol sky)
into textures/environment/sky/, and docs/art/contact_sheet_sky_stage6_elysian.png (maps, globes and mock views of the
four skies from their JSON profiles). The skies themselves are data (assets/starhaven/skies/<id>.json), drawn by the
shared CelestialRenderer - Aurora's nightly auroras are the profile's aurora block with chance 1 - no render code.

  Zephyria  cream-and-pink continents speckled with the shadows of floating landmasses, lakes in long canyons, swirls
            of cloud
  Aurora    deep green forest continents with violet highlands and blue lakes, white cloud streets
  Pelagia   turquoise ocean with dark deeps, rings of atolls and green island chains, scattered trade-wind cumulus
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_sky_textures import OUT_DIR, DOC_DIR, Sphere, fbm, clamp01, smoothstep, gen_nebula  # noqa: E402
from generate_sky_textures_stage4 import (SKY_DIR, pal, quant, dmask, save_idx, lat_deg, lon_deg, dlon, crater,  # noqa: E402
                                          population, great_circle, plot, render_sky, globe_px, validate_profiles)

SKIES = ['elysian_orbit', 'zephyria', 'aurora', 'pelagia']

NEBULAE = {
    'nebula_elysian_gold': dict(seed=611, outer='b02a8a', inner='ff9a3c', core='fff0b0', fil='ffb0e0'),
    'nebula_elysian_azure': dict(seed=623, outer='1a3ab8', inner='22d6c8', core='e8fff4', fil='9ad8ff'),
}

# ===================================================================================================== ZEPHYRIA
ZEP = pal('3a5a7a', '5a86a8', 'd8c8b0', 'eadcc4', 'f4c8d0', 'e89ab0', '7aa890', 'ffffff', 'eef4fa')
#          0 canyon lake 1 lake hl 2 land    3 land hl  4 pink    5 rose     6 meadow   7 cloud  8 cloud soft


def gen_zephyria():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    land = fbm(sph.p, 1.8, 4, seed=6101)
    idx = quant(clamp01(0.5 + 0.6 * land), 2) + 2                 # cream land in two tones
    idx = np.where(fbm(sph.p, 3.2, 3, seed=6102) > 0.35, 4, idx)  # pink meadows
    idx = np.where(fbm(sph.p, 5.0, 2, seed=6103) > 0.75, 5, idx)
    idx = np.where(fbm(sph.p, 4.0, 2, seed=6104) > 0.55, 6, idx)  # green vales
    # canyon lakes along winding arcs
    lakes = np.zeros(lat.shape, bool)
    rng = np.random.default_rng(6105)
    for k in range(9):
        gl, gn = great_circle(rng.uniform(-60, 60), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(25, 70))
        plot(lakes, gl, gn, 1)
    idx = np.where(lakes, 0, idx)
    idx = np.where(lakes & dmask(np.full_like(land, 0.3)), 1, idx)
    # swirling cloud cover (the cloudveil regions)
    cl = fbm(sph.stretched(2.0), 2.4, 3, seed=6106) + 0.2 * np.sin(np.radians(lat) * 6)
    idx = np.where(cl > 0.7, 8, idx)
    idx = np.where(cl > 0.95, 7, idx)
    save_idx('px_zephyria.png', idx, ZEP)


# ===================================================================================================== AURORA
AUR = pal('0c2a4a', '1e5a8a', '0e3a22', '16562e', '22743c', '3a9450', '6a4a9a', '9a78c8', 'f4f8f6', 'ffffff')
#          0 lake    1 lake hl  2 forest   3 forest   4 forest   5 meadow   6 violet hl 7 violet   8 cloud    9 cloud hl


def gen_aurora():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    land = fbm(sph.p, 1.5, 4, seed=6201) + 0.15 * np.cos(np.radians(lat) * 2)
    forest = quant(clamp01(0.5 + 0.5 * fbm(sph.p, 3.5, 2, seed=6202)), 3) + 2
    idx = np.where(land > -0.6, forest, np.where(land > -0.8, 1, 0))
    meadow = fbm(sph.p, 4.0, 2, seed=6203) > 0.45
    idx = np.where((land > -0.6) & meadow, 5, idx)
    hi = land > 1.5
    idx = np.where(hi, 6, idx)
    idx = np.where(hi & (land > 1.8), 7, idx)
    cl = fbm(sph.stretched(3.0), 3.0, 3, seed=6204) + 0.15 * np.sin(np.radians(lat) * 8)
    idx = np.where(cl > 0.9, 8, idx)
    idx = np.where(cl > 1.15, 9, idx)
    save_idx('px_aurora.png', idx, AUR)


# ===================================================================================================== PELAGIA
PEL = pal('062a5a', '0c4a8a', '1478b0', '22a6c8', '5ad8d8', 'b8f0e6', 'f2e6cc', '3a9a50', 'ffffff', 'eef6fa')
#          0 deep    1 deep     2 ocean    3 shallow  4 reef     5 lagoon   6 sand     7 island   8 cloud   9 cloud soft


def gen_pelagia():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    depth = fbm(sph.p, 1.6, 3, seed=6301)
    idx = quant(clamp01(depth * 0.7 + 0.45), 3)
    rng = np.random.default_rng(6302)
    # atolls: rings of sand around pale lagoons, in chains
    for k in range(28):
        la, lo = rng.uniform(-55, 55), rng.uniform(0, 360)
        r = rng.uniform(1.0, 2.2)
        d = np.hypot(dlon(lon_deg(sph), lo) * math.cos(math.radians(la)), lat - la)
        idx = np.where(d < r * 1.6, np.maximum(idx, 4), idx)
        idx = np.where(d < r, 6, idx)
        idx = np.where(d < r * 0.7, 5, idx)
    # high islands: green with sandy rims
    isl = np.zeros(lat.shape, bool)
    for k in range(10):
        gl, gn = great_circle(rng.uniform(-45, 45), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(10, 25), n=50)
        keep = rng.random(len(gl)) < 0.4
        plot(isl, gl[keep], gn[keep], 1)
    idx = np.where(isl, 7, idx)
    # scattered trade-wind cumulus
    cl = fbm(sph.p, 7.0, 2, seed=6303)
    idx = np.where(cl > 1.15, 9, idx)
    idx = np.where(cl > 1.35, 8, idx)
    save_idx('px_pelagia.png', idx, PEL)


MOON = pal('3a3248', '524a66', '6e6684', '8c84a2', 'aaa2c0', 'ccc4de')


def gen_moon():
    """Pelagia's small lavender moon (it raises Pelagia's gentle tides; the swell comes from the trade winds)."""
    sph = Sphere(128, 64)
    t = 0.5 + 0.15 * fbm(sph.p, 2.0, 3, seed=6401)
    rng = np.random.default_rng(6402)
    for la, lo, r in population(rng, 24, 2.0, 8.0, lat_limit=80):
        crater(t, sph, la, lo, r, depth=0.14, rim=0.1)
    idx = quant(clamp01(t), 6)
    save_idx('px_elysian_moon.png', idx, MOON)


# ===================================================================================================== sheet
VIEWS = {
    'elysian_orbit': ([(0, -25, 0.1, 'Aurora below, day side'), (120, 20, 0.1, 'the nebulae, Zephyria and Pelagia'),
                       (240, 25, 0.1, 'the gold nebula')], None),
    'zephyria': ([(90, 20, 0.06, 'pale day sky'), (270, 8, 0.24, 'rose sunset'), (0, 30, 0.45, 'night: nebulae, sister worlds')],
                 ('#5aa882', '#86cca0')),
    'aurora': ([(90, 20, 0.06, 'soft green day'), (0, 20, 0.45, 'night: the aurora'), (180, 25, 0.45, 'night: the aurora (south)')],
               ('#164a2e', '#22683e')),
    'pelagia': ([(90, 25, 0.06, 'tropical day'), (270, 6, 0.24, 'sunset over the sea'), (0, 30, 0.45, 'night: moon and Aurora')],
                ('#1478b0', '#22a6c8')),
}

GLOBES = [('px_zephyria', 'Zephyria'), ('px_aurora', 'Aurora'), ('px_pelagia', 'Pelagia'), ('px_elysian_moon', 'moon (Thalia)')]


def build_contact_sheet():
    W = 1760
    sheet = Image.new('RGB', (W, 4200), (10, 12, 18))
    dr = ImageDraw.Draw(sheet)
    try:
        font, big = ImageFont.load_default(size=15), ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 6E sky - the Elysian system (tools/art/generate_sky_textures_stage6_elysian.py)',
            fill=(230, 235, 245), font=big)

    def paste(arr, xy):
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    y, x = 60, 20
    for name in ('px_zephyria', 'px_aurora', 'px_pelagia', 'px_elysian_moon', 'nebula_elysian_gold', 'nebula_elysian_azure'):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA')
        sc = 2 if im.size[0] <= 256 else 0.5
        big_im = im.resize((int(im.size[0] * sc), int(im.size[1] * sc)), Image.NEAREST if sc >= 1 else Image.LANCZOS)
        if x + big_im.size[0] > W - 20:
            x = 20
            y += 300
        bg = Image.new('RGBA', big_im.size, (0, 0, 0, 255))
        bg.alpha_composite(big_im)
        sheet.paste(bg, (x, y))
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
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky_stage6_elysian.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_stage6_elysian.png')


def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    if 'sheet' not in args:
        gen_zephyria()
        gen_aurora()
        gen_pelagia()
        gen_moon()
        for name, cfg in NEBULAE.items():
            gen_nebula(name, cfg)
    validate_profiles(SKIES)
    build_contact_sheet()


if __name__ == '__main__':
    main(sys.argv[1:])
