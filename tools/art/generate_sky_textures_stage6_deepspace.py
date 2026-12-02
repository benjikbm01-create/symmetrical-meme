#!/usr/bin/env python3
"""Starhaven Stage 6H sky: the deep-space places' bodies, the Ember Nebula's clouds and Erebus, and the review sheet.

Run:  python3 tools/art/generate_sky_textures_stage6_deepspace.py          (textures, profile check, contact sheet)
      python3 tools/art/generate_sky_textures_stage6_deepspace.py sheet    (profile check and contact sheet only)

Writes into src/main/resources/assets/starhaven/textures/environment/sky/:
  px_morrow.png            Morrow, the dark icy dwarf world below the Outer Belt Graveyard: blue-grey ice, rust-brown
                           tholin plains, a few bright craters
  px_tarrow.png            Tarrow, the banded giant below Threshold Station: teal and amber belts, a pale storm oval
  px_corvane.png           Corvane, the ice giant below the ark Amaranth: soft blue-grey bands
  px_corvane_rings.png     Corvane's faint ring
  px_ember_nebula.png      the Ember Nebula as a body seen from afar (journeys): a glowing cloud ball
  px_erebus.png            Erebus' shadow: black (the event horizon's silhouette occludes the stars)
  erebus_disk.png          the accretion disk as a ring strip (u = radius): white-hot inner edge to deep red, streaked
  erebus_lens.png          the lensed halo (512x512): the photon ring and the disk's far side bent over and under the
                           shadow, drawn camera-facing around the body by the profile's "halo" block
  nebula_ember*.png        the Ember Nebula's clouds (512x512 each, smooth: the high-res exception)
and docs/art/contact_sheet_sky_stage6_deepspace.png (maps, globes, the disk and lens, and mock views of the five skies
from their JSON profiles - the mock does not draw halos or emissive rings; the real client screenshots do).
The skies themselves are data (assets/starhaven/skies/<id>.json) drawn by the shared CelestialRenderer.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_sky_textures import (OUT_DIR, DOC_DIR, Sphere, fbm, clamp01, smoothstep, gen_nebula, save_rgba,  # noqa: E402
                                   emissive, hexrgb, _grid2, ridged)
import generate_sky_textures_stage4 as s4  # noqa: E402
from generate_sky_textures_stage4 import (SKY_DIR, pal, quant, dmask, save_idx, lat_deg, lon_deg, crater, population,  # noqa: E402
                                          render_sky, globe_px, validate_profiles)

SKIES = ['derelict_field', 'abandoned_station', 'elysian_derelict', 'ember_nebula', 'erebus_black_hole']

# the profile keys of Stage 6H (SkyProfile: Body.halo, Rings.emissive) for the shared validator
s4.KEYS['body'] = set(s4.KEYS['body']) | {'halo'}
s4.KEYS['rings'] = set(s4.KEYS['rings']) | {'emissive'}


# ===================================================================================================== Morrow
MOR = pal('101418', '1e2630', '2e3a48', '46566a', '6e8296', 'a8b8c8', '3a1e12', '5a3020', '7a4630', 'e8eef4')


def gen_morrow():
    sph = Sphere(256, 128)
    t = 0.5 + 0.3 * fbm(sph.p, 2.0, 4, seed=7101)
    rng = np.random.default_rng(7102)
    bowls = []
    for la, lo, r in population(rng, 26, 1.5, 7.0, lat_limit=80):
        bowls.append(crater(t, sph, la, lo, r, depth=0.14, rim=0.1))
    idx = 1 + quant(clamp01(t), 5)
    tholin = fbm(sph.p, 1.4, 3, seed=7103) + 0.6 * np.cos(np.radians(lat_deg(sph)) * 2)
    th = clamp01((tholin - 0.4) * 0.9)
    idx = np.where(th > 0.15, 6 + quant(th, 3), idx)
    for b in bowls[:4]:
        idx = np.where(b, 9, idx)            # a few fresh, bright craters
    save_idx('px_morrow.png', idx, MOR)


# ===================================================================================================== Tarrow
TAR = pal('0e2a30', '16444a', '226a68', '3a9088', '6cbcae', 'b88a40', 'd8aa5a', 'f0d08a', 'fff2d0')


def gen_tarrow():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    warp = 6 * fbm(sph.p, 3.0, 3, seed=7201)
    band = np.sin(np.radians(lat + warp) * 7.0) + 0.4 * np.sin(np.radians(lat * 2.3 + warp * 2) * 9)
    teal = clamp01(0.5 + 0.35 * band)
    idx = quant(teal, 5)
    amber = (np.abs(lat + 0.3 * warp) < 9) | ((lat > 28) & (lat < 36))
    idx = np.where(amber, 5 + quant(clamp01(0.5 + 0.3 * fbm(sph.p, 5.0, 2, seed=7202)), 3), idx)
    lon = lon_deg(sph)
    oval = ((lon - 140) / 14.0) ** 2 + ((lat + 22) / 6.0) ** 2 < 1
    idx = np.where(oval, 8, idx)
    idx = np.where(oval & (((lon - 140) / 9.0) ** 2 + ((lat + 22) / 3.6) ** 2 < 1), 7, idx)
    save_idx('px_tarrow.png', idx, TAR)


# ===================================================================================================== Corvane
COR = pal('1a2838', '24384c', '304a62', '3e5e7a', '527694', '7294b0', 'a4bed2')


def gen_corvane():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    band = 0.5 + 0.18 * np.sin(np.radians(lat) * 9 + 1.5 * fbm(sph.p, 2.0, 2, seed=7301)) + 0.25 * np.cos(np.radians(lat))
    idx = quant(clamp01(band), 7)
    save_idx('px_corvane.png', idx, COR)
    RING = pal('5e6e7e', '8a9aaa', 'b8c6d2')
    u = np.arange(128)
    lvl = np.where((u > 30) & (u < 44), 1, np.where(u > 70, 2, 0))
    a = np.where(u < 8, 0.0, np.where((u > 46) & (u < 56), 0.1, 0.45)).astype(np.float32)
    a = np.where(u > 120, 0.0, a)
    save_idx('px_corvane_rings.png', np.repeat(lvl[None], 8, 0), RING, np.repeat(a[None], 8, 0))


# ===================================================================================================== Ember Nebula body
EMB = pal('2a0a06', '5a1608', '9a300c', 'd85a18', 'ff9a40', 'ffd890')


def gen_ember_body():
    sph = Sphere(256, 128)
    t = 0.5 + 0.35 * fbm(sph.p, 2.4, 4, seed=7401)
    save_idx('px_ember_nebula.png', quant(clamp01(t), 6), EMB)


# ===================================================================================================== Erebus
def gen_erebus():
    Image.new('RGB', (64, 32), (2, 2, 4)).save(os.path.join(OUT_DIR, 'px_erebus.png'), optimize=True)
    # the disk strip: u = 0 at the inner edge (white-hot) .. 1 outer (deep red), streaks along the orbit (v constant)
    w, h = 512, 16
    u = (np.arange(w) + 0.5) / w
    heat = np.exp(-u * 3.2)
    streak = 0.75 + 0.25 * np.sin(u * 90.0) * np.sin(u * 23.0 + 1.3)
    light = (hexrgb('fff4e0')[None] * (heat ** 3)[:, None] + hexrgb('ffa040')[None] * (heat * (1 - heat) * 2.2)[:, None]
             + hexrgb('c02810')[None] * ((1 - heat) * 0.55)[:, None]) * streak[:, None]
    fade = smoothstep(0.0, 0.04, u) * smoothstep(1.0, 0.55, u)
    light = light * fade[:, None] * 1.6
    c, a = emissive(1 - np.exp(-light * 1.6))
    save_rgba('erebus_disk.png', np.repeat(c[None], h, 0), np.repeat(a[None], h, 0))
    # the lens: billboard 6 body-radii across (size 3 in the profile): shadow radius = 1/3 of the half width
    s = 512
    X, Y = _grid2(s, s)
    x, y = (X * 2 - 1) * 3.0, (1 - Y * 2) * 3.0           # in body radii, y up
    r = np.hypot(x, y)
    ring = np.exp(-((r - 1.06) / 0.035) ** 2) * 1.4        # the photon ring
    ring2 = np.exp(-((r - 1.18) / 0.06) ** 2) * 0.35
    # the far side of the disk, lensed over the top and under the bottom of the shadow
    top = np.exp(-((r - 1.45) / 0.22) ** 2) * smoothstep(0.0, 0.9, y / np.maximum(r, 1e-3))
    bottom = np.exp(-((r - 1.30) / 0.14) ** 2) * smoothstep(0.1, 0.95, -y / np.maximum(r, 1e-3)) * 0.55
    # Doppler: the approaching side (left) brighter
    dop = 1.0 + 0.35 * (-x / np.maximum(r, 1e-3))
    glow = np.exp(-np.maximum(r - 1.0, 0) / 0.9) * 0.18
    shadow = smoothstep(0.98, 1.02, r)                     # nothing inside the shadow
    light = (hexrgb('fff0d8')[None, None] * ring[..., None] + hexrgb('ffe0b0')[None, None] * ring2[..., None]
             + hexrgb('ffb860')[None, None] * ((top + bottom) * dop)[..., None]
             + hexrgb('ff7a30')[None, None] * glow[..., None]) * shadow[..., None]
    edge = smoothstep(3.0, 2.4, r)
    light = light * edge[..., None]
    c, a = emissive(1 - np.exp(-light * 1.5))
    save_rgba('erebus_lens.png', c, a)


# ===================================================================================================== nebulae
def gen_nebulae():
    gen_nebula('nebula_ember', {'seed': 7501, 'outer': '8a2a10', 'inner': 'ff8a3a', 'core': 'fff0c8', 'fil': 'ffb070',
                                'dust': '0a0402', 'stars': 20})
    gen_nebula('nebula_ember_rose', {'seed': 7511, 'outer': '7a1a4a', 'inner': 'ff6aa0', 'core': 'ffe0ee', 'fil': 'ffa0c8',
                                     'dust': '0a0206', 'stars': 14})
    gen_nebula('nebula_ember_gold', {'seed': 7521, 'outer': '6a4a10', 'inner': 'ffc860', 'core': 'fff8e0', 'fil': 'ffe0a0',
                                     'dust': '080602', 'stars': 16})


# ===================================================================================================== sheet
VIEWS = {
    'derelict_field': [(0, -25, 0.1, 'Morrow below, the wreck field'), (90, 30, 0.1, 'the Sun, a bright star')],
    'abandoned_station': [(0, -25, 0.1, 'Tarrow below'), (200, 25, 0.1, 'Halcyon far away')],
    'elysian_derelict': [(0, -20, 0.1, 'Corvane and its ring'), (120, 30, 0.1, 'Elysian\'s nebulae')],
    'ember_nebula': [(30, 10, 0.1, 'inside the glow'), (200, 30, 0.1, 'the rose and gold clouds')],
    'erebus_black_hole': [(90, 10, 0.1, 'Erebus (no halo in the mock)'), (270, 20, 0.1, 'away from the hole')],
}
GLOBES = [('px_morrow', 'Morrow'), ('px_tarrow', 'Tarrow'), ('px_corvane', 'Corvane'), ('px_ember_nebula', 'Ember Nebula')]


def build_contact_sheet():
    W = 1760
    sheet = Image.new('RGB', (W, 3600), (10, 10, 18))
    dr = ImageDraw.Draw(sheet)
    try:
        font, big = ImageFont.load_default(size=15), ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 6H sky - deep space (tools/art/generate_sky_textures_stage6_deepspace.py)', fill=(230, 235, 245), font=big)

    def paste(arr, xy):
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    y, x = 60, 20
    for name in ('px_morrow', 'px_tarrow', 'px_corvane', 'px_ember_nebula', 'erebus_lens', 'nebula_ember', 'nebula_ember_rose',
                 'nebula_ember_gold'):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA')
        sc = 1 if im.size[0] == 256 else 0.5
        big_im = im.resize((int(im.size[0] * sc), int(im.size[1] * sc)), Image.NEAREST if sc >= 1 else Image.LANCZOS)
        if x + big_im.size[0] > W - 20:
            x = 20
            y += 290
        bg = Image.new('RGBA', big_im.size, (0, 0, 0, 255))
        bg.alpha_composite(big_im)
        sheet.paste(bg.convert('RGB'), (x, y))
        dr.text((x, y - 18), f'{name}.png {im.size[0]}x{im.size[1]}', fill=(200, 210, 225), font=font)
        x += big_im.size[0] + 24
    y += 290
    disk = Image.open(os.path.join(OUT_DIR, 'erebus_disk.png')).convert('RGBA').resize((1024, 32))
    bg = Image.new('RGBA', disk.size, (0, 0, 0, 255))
    bg.alpha_composite(disk)
    sheet.paste(bg.convert('RGB'), (20, y))
    dr.text((20, y - 18), 'erebus_disk.png (inner edge left)', fill=(200, 210, 225), font=font)
    y += 60
    gx = 20
    for name, cap in GLOBES:
        img = globe_px(name, 240, lon0=200, tilt=10, scale=0.98)
        paste(img, (gx, y))
        dr.text((gx, y + 242), cap, fill=(200, 210, 225), font=font)
        gx += 260
    y += 290
    dr.text((20, y), 'Mock sky views from skies/*.json (Stage 4 re-implementation of CelestialRenderer)', fill=(230, 235, 245), font=big)
    y += 40
    vw, vh = 560, 315
    for name in SKIES:
        prof = json.load(open(os.path.join(SKY_DIR, name + '.json')))
        x = 20
        for az, el, tod, cap in VIEWS[name]:
            img = render_sky(prof, az, el, tod, size=(vw, vh))
            paste(img, (x, y))
            dr.text((x, y + vh + 2), f'{name}: {cap}', fill=(200, 210, 225), font=font)
            x += vw + 20
        y += vh + 34
    sheet = sheet.crop((0, 0, W, y + 10))
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky_stage6_deepspace.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_stage6_deepspace.png')


def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    if 'sheet' not in args:
        gen_morrow()
        gen_tarrow()
        gen_corvane()
        gen_ember_body()
        gen_erebus()
        gen_nebulae()
    validate_profiles(SKIES)
    build_contact_sheet()


if __name__ == '__main__':
    main(sys.argv[1:])
