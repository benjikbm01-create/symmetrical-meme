#!/usr/bin/env python3
"""Starhaven Stage 5D sky: the Halcyon system's worlds as pixel-art bodies, and the review sheet of its skies.

Run:  python3 tools/art/generate_sky_textures_stage5.py          (textures, profile check, contact sheet)
      python3 tools/art/generate_sky_textures_stage5.py sheet    (profile check and contact sheet only)

Writes px_*.png into src/main/resources/assets/starhaven/textures/environment/sky/ and docs/art/contact_sheet_sky_stage5.png
(every map, each body as a pixel globe, and mock views of the five Halcyon skies built from their JSON profiles with
the Stage 4 re-implementation of CelestialRenderer). The skies themselves are data (assets/starhaven/skies/<id>.json),
drawn by the shared CelestialRenderer; nothing here is render code.

Same art direction as generate_sky_textures_stage4.py (whose helpers this imports): every body has its own small
palette, continuous tones only become colours through an ordered (Bayer) dither between neighbouring palette entries,
and features are designed: Viridia's teal continents with gold plains and white cloud streets, Neridia's deep blue
ocean dotted with island chains and long cloud bands, Aetheris' pale lavender cloud belts, Vulkar's charcoal crust
split by a network of glowing lava rifts (a night map makes them glow on the dark side), the luminous cloud sea under
Aetheris' islands, and two small cratered moons.
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_sky_textures import OUT_DIR, DOC_DIR, F32, Sphere, fbm, clamp01, smoothstep, ramp, mix, save_rgb  # noqa: E402
from generate_sky_textures_stage4 import (SKY_DIR, pal, quant, dmask, save_idx, lat_deg, lon_deg, dlon, crater,  # noqa: E402
                                          population, great_circle, plot, render_sky, globe_px, validate_profiles)

SKIES = ['halcyon_orbit', 'viridia', 'neridia', 'aetheris', 'vulkar']


# ===================================================================================================== VIRIDIA
VIR = pal('0b2a3a', '134a5c', '1d6e7a', '1c7a5e', '2a9a6e', '4cbc84', 'c8a848', 'e8d27a', 'f4f8f4', 'ffffff')
#          0 deep sea  1 sea      2 shelf    3 jungle   4 jungle   5 bright   6 gold     7 gold hl  8 cloud  9 cloud hl


def gen_viridia():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    land = fbm(sph.p, 1.6, 4, seed=5101) + 0.25 * np.cos(np.radians(lat) * 2)
    idx = np.where(land > 0.05, 3, np.where(land > -0.08, 2, np.where(land > -0.35, 1, 0)))
    jungle = quant(clamp01((land - 0.05) * 3 + 0.2 * fbm(sph.p, 4, 2, seed=5102)), 3)
    idx = np.where(land > 0.05, 3 + jungle, idx)
    # gold plains in two dry belts either side of the equator
    dry = smoothstep(14, 22, np.abs(lat)) * smoothstep(38, 30, np.abs(lat)) * (land > 0.12)
    idx = np.where(dmask(dry * (0.6 + 0.4 * fbm(sph.p, 3, 2, seed=5103))), 6, idx)
    idx = np.where((idx == 6) & dmask(np.full_like(land, 0.25)), 7, idx)
    # cloud streets: wavy east-west streaks, and polar swirls
    cl = fbm(sph.stretched(3.0), 3.0, 3, seed=5104) + 0.15 * np.sin(np.radians(lat) * 9)
    idx = np.where(cl > 0.85, 8, idx)
    idx = np.where(cl > 1.1, 9, idx)
    save_idx('px_viridia.png', idx, VIR)


# ===================================================================================================== NERIDIA
NER = pal('061a3c', '0c2c5e', '15428a', '2a66b4', '4a90d0', '2f8a74', '6aa060', 'e6eef8', 'ffffff')


def gen_neridia():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    depth = fbm(sph.p, 1.4, 3, seed=5201)
    idx = quant(clamp01(depth * 0.9 + 0.55), 4)            # deep to shallow ocean blues
    # trenches: dark arcs along a few great circles
    trench = np.zeros(lat.shape, bool)
    rng = np.random.default_rng(5202)
    for k in range(3):
        gl, gn = great_circle(rng.uniform(-40, 40), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(60, 120))
        plot(trench, gl, gn, 1)
    idx = np.where(trench, 0, idx)
    # island chains: small clusters along arcs (green tops, sandy rims)
    isl = np.zeros(lat.shape, bool)
    for k in range(14):
        gl, gn = great_circle(rng.uniform(-50, 50), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(15, 35), n=60)
        keep = rng.random(len(gl)) < 0.35
        plot(isl, gl[keep], gn[keep], 1)
    idx = np.where(isl, 5, idx)
    idx = np.where(isl & np.roll(isl, 1, 1) & np.roll(isl, -1, 1), 6, idx)
    # long cloud bands
    cl = fbm(sph.stretched(4.0), 2.6, 3, seed=5203)
    idx = np.where(cl > 0.95, 7, idx)
    idx = np.where(cl > 1.2, 8, idx)
    save_idx('px_neridia.png', idx, NER)


# ===================================================================================================== AETHERIS
AET = pal('5a5490', '7a72b0', '9a92cc', 'bab4e2', 'd8d4f2', 'f2f0fc', 'e8c8a8')


def gen_aetheris():
    sph = Sphere(256, 128)
    lat = lat_deg(sph)
    bands = 0.5 + 0.28 * np.sin(np.radians(lat) * 7 + 0.6 * fbm(sph.stretched(5.0), 2.0, 3, seed=5301))
    bands += 0.12 * fbm(sph.stretched(6.0), 4.0, 2, seed=5302)
    idx = quant(bands, 6)
    # a few warm-tinted storm ovals
    for la, lo, a, b in ((22, 60, 9, 4), (-30, 210, 7, 3), (8, 300, 5, 2.5)):
        dx = dlon(lon_deg(sph), lo) * math.cos(math.radians(la))
        r = np.sqrt((dx / a) ** 2 + ((lat - la) / b) ** 2)
        idx = np.where(r < 1, 6, idx)
        idx = np.where((r >= 1) & (r < 1.4), 5, idx)
    save_idx('px_aetheris.png', idx, AET)


CSEA = pal('6a5aa8', '8c7cc8', 'b0a2e2', 'd6ccf4', 'f2eefe', 'ffe6c0')


def gen_cloud_sea():
    """The luminous cloud sea under Aetheris' islands: billowing pale lilac cloud tops with warm gold light pooled in
    the hollows. It is drawn as a huge glowing sphere seen from straight above its north pole, so (the one exception
    in this file, like the high-res celestial maps) it is a smooth 1024x512 painting, linearly filtered (no px_
    prefix), and its polar cap fades to one even glow so the view straight down has no seam or pinch."""
    sph = Sphere(1024, 512)
    lat = lat_deg(sph)
    billow = fbm(sph.p, 6.0, 4, seed=5401) + 0.5 * fbm(sph.p, 16.0, 3, seed=5402)
    t = clamp01(0.5 + 0.3 * billow)
    warm = clamp01(fbm(sph.p, 3.0, 3, seed=5403) * 0.6 + 0.1) * smoothstep(0.6, 0.35, t)
    cap = smoothstep(62, 84, lat)                       # even glow around the pole (straight below the islands)
    t = t * (1 - cap) + 0.72 * cap
    warm = warm * (1 - cap)
    rgb = ramp(t, [(0.0, '3e3478'), (0.35, '6e5eb0'), (0.55, '9a8cd4'), (0.75, 'c4b8ec'), (1.0, 'ece6fc')])
    rgb = mix(rgb, ramp(t, [(0.0, 'c89a6a'), (1.0, 'ffe6b8')]), warm * 0.8)
    save_rgb('aetheris_cloudsea.png', rgb)
    print('  aetheris_cloudsea.png       1024x512  (smooth, linear)')


# ===================================================================================================== VULKAR
VUL = pal('120c0c', '1e1614', '2c2220', '3c302c', '524440', '6a1a10', 'c8401c', 'ff8a30', 'ffd070')


def _rifts(sph, seed):
    rift = np.zeros(sph.lat.shape, bool)
    rng = np.random.default_rng(seed)
    for k in range(26):
        gl, gn = great_circle(rng.uniform(-80, 80), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(15, 45))
        plot(rift, gl, gn, 1)
    return rift


def gen_vulkar():
    sph = Sphere(256, 128)
    t = 0.45 + 0.3 * fbm(sph.p, 2.5, 3, seed=5501)
    idx = quant(clamp01(t), 5)
    rng = np.random.default_rng(5502)
    for la, lo, r in population(rng, 18, 1.5, 5.0, lat_limit=75):      # volcanic calderas
        crater(t, sph, la, lo, r, depth=0.1, rim=0.08)
    idx = quant(clamp01(t), 5)
    rift = _rifts(sph, 5503)
    idx = np.where(rift, 6, idx)
    idx = np.where(rift & np.roll(rift, 1, 1) & np.roll(rift, -1, 1), 7, idx)
    halo = (np.roll(rift, 1, 0) | np.roll(rift, -1, 0)) & ~rift
    idx = np.where(halo & dmask(np.full_like(t, 0.5)), 5, idx)
    save_idx('px_vulkar.png', idx, VUL)
    # night map: only the glowing rifts (the renderer adds it on the dark side)
    glow = np.where(rift, 1.0, np.where(halo, 0.35, 0.0)).astype(F32)
    nidx = np.where(rift & np.roll(rift, 1, 1) & np.roll(rift, -1, 1), 8, np.where(rift, 7, 6))
    save_idx('px_vulkar_night.png', nidx, VUL, alpha=glow)


# ===================================================================================================== moons
MOON = pal('2a2826', '3e3a36', '57524c', '726c64', '908a80', 'b2aca2', 'd6d2ca')


def gen_moon():
    """A small grey cratered moon (Neridia's two moons use it with different tints)."""
    sph = Sphere(128, 64)
    t = 0.5 + 0.15 * fbm(sph.p, 2.0, 3, seed=5601)
    rng = np.random.default_rng(5602)
    for la, lo, r in population(rng, 30, 2.0, 9.0, lat_limit=80):
        crater(t, sph, la, lo, r, depth=0.14, rim=0.1)
    idx = quant(clamp01(t), 7)
    save_idx('px_halcyon_moon.png', idx, MOON)


# ===================================================================================================== sheet
VIEWS = {
    'halcyon_orbit': ([(0, -25, 0.1, 'Viridia below, day side'), (0, -25, 0.3, 'the terminator, cities of glow'),
                       (120, 15, 0.1, 'Neridia and Vulkar')], None),
    'viridia': ([(90, 25, 0.05, 'teal day, Halcyon high'), (270, 10, 0.24, 'gold sunset, sister worlds'),
                 ('neridia', 0, 0.45, 'night: Neridia and the moons')], ('#16514a', '#1f7a6c')),
    'neridia': ([(90, 20, 0.08, 'humid day over the sea'), ('moon_ione', 0, 0.4, 'night: two moons'),
                 (270, 8, 0.24, 'sunset')], ('#15428a', '#2a66b4')),
    'aetheris': ([(0, -30, 0.08, 'the luminous cloud sea below'), (90, 30, 0.1, 'deep blue day'),
                  (0, -20, 0.42, 'night: the cloud sea glows')], None),
    'vulkar': ([(90, 20, 0.08, 'ember haze, a huge dim Halcyon'), (270, 8, 0.24, 'red dusk'),
                (0, 25, 0.45, 'night')], ('#1c1818', '#3a3432')),
}

GLOBES = [('px_viridia', 'Viridia'), ('px_neridia', 'Neridia'), ('px_aetheris', 'Aetheris'), ('px_vulkar', 'Vulkar'),
          ('aetheris_cloudsea', 'Aetheris cloud sea'), ('px_halcyon_moon', 'moon (Ione, Thessa)')]


def build_contact_sheet():
    W = 1760
    bg = (10, 12, 18)
    sheet = Image.new('RGB', (W, 4200), bg)
    dr = ImageDraw.Draw(sheet)
    try:
        font, big = ImageFont.load_default(size=15), ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 5D sky - the Halcyon system (tools/art/generate_sky_textures_stage5.py)',
            fill=(230, 235, 245), font=big)

    def paste(arr, xy):
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    y = 60
    x = 20
    for name in ('px_viridia', 'px_neridia', 'px_aetheris', 'px_vulkar', 'px_vulkar_night', 'aetheris_cloudsea',
                 'px_halcyon_moon'):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA')
        sc = 2 if im.size[0] >= 256 else 3
        big_im = im.resize((im.size[0] * sc, im.size[1] * sc), Image.NEAREST)
        if x + big_im.size[0] > W - 20:
            x = 20
            y += 300
        sheet.paste(big_im, (x, y), big_im)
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
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky_stage5.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_stage5.png')


def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    if 'sheet' not in args:
        gen_viridia()
        gen_neridia()
        gen_aetheris()
        gen_cloud_sea()
        gen_vulkar()
        gen_moon()
    validate_profiles(SKIES)
    build_contact_sheet()


if __name__ == '__main__':
    main(sys.argv[1:])
