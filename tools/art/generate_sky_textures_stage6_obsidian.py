#!/usr/bin/env python3
"""Starhaven Stage 6F sky: the Obsidian system's celestial textures (high-res, smooth, linearly filtered — the one
exception to 16x16 pixel art) and the review sheet docs/art/contact_sheet_sky_obsidian.png.

Run:  python3 tools/art/generate_sky_textures_stage6_obsidian.py          (textures, profile check, contact sheet)
      python3 tools/art/generate_sky_textures_stage6_obsidian.py sheet    (profile check and contact sheet only)

Writes into src/main/resources/assets/starhaven/textures/environment/sky/:
  ferrus.png              rust-red dune seas, dark rocky plains, silver ridged mountain ranges, bright mineral pans
  tempest.png             a world wrapped in slate-blue storm bands with cyclone eyes and dark lanes
  tempest_night.png       lightning flickering in the storm cells on the night side (emissive map)
  infernum.png            a black crust cracked by a network of glowing rifts, ash plumes from volcanoes
  infernum_night.png      the rifts' glow on the night side
  tempest_clouds.png      Tempest's storm deck seen from below: tileable heavy billows with dark undersides
  obsidian_ring.png       Ferrus' ring of metallic debris (rusty and silver bands, gaps)
The skies themselves are data (assets/starhaven/skies/<id>.json) drawn by the shared CelestialRenderer; Tempest's
profile uses the new data-driven "lightning" block (client.sky.celestial.Lightning).
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_sky_textures_stage4 as S4  # noqa: E402
from generate_sky_textures import (OUT_DIR, DOC_DIR, F32, TAU, Sphere, fbm, ridged, warp, clamp01, smoothstep, ramp, mix,  # noqa: E402
                                   save_rgb, save_rgba, _grid2, _pfbm, Perlin)
from generate_sky_textures_stage4 import SKY_DIR, render_sky, globe_px, validate_profiles  # noqa: E402

SKIES = ['obsidian_orbit', 'ferrus', 'tempest', 'infernum']
W, H = 1024, 512


def lat_deg(sph):
    return np.degrees(sph.lat)


def gen_ferrus():
    sph = Sphere(W, H)
    q = warp(sph.p, 0.12, 1.2, 3, seed=6101)
    base = fbm(q, 1.8, 5, seed=6102)
    mount = ridged(warp(sph.p, 0.15, 2.0, 2, seed=6103), 3.0, 5, seed=6104)
    dunes = clamp01(0.5 + 0.5 * fbm(sph.stretched(1.6), 6.0, 3, seed=6105))
    land = clamp01(0.5 + 0.35 * base)
    # rust dune seas (high base), dark rocky plains (low base), silver mountains (ridges)
    rust = ramp(dunes * 0.6 + land * 0.4, [(0.0, '5a2410'), (0.4, '8a3a18'), (0.7, 'b45a2a'), (1.0, 'd8834a')])
    plains = ramp(land, [(0.0, '1e1916'), (0.5, '36302a'), (1.0, '4e463c')])
    rgb = mix(plains, rust, smoothstep(0.3, 0.75, land))
    peaks = smoothstep(0.62, 0.95, mount) * 0.75
    metal = ramp(mount, [(0.5, '4a4c52'), (0.8, '767c84'), (1.0, 'a4aab2')])
    rgb = mix(rgb, metal, peaks)
    pans = smoothstep(0.9, 0.99, clamp01(0.5 + 0.3 * fbm(sph.p, 5.0, 3, seed=6106)))
    rgb = mix(rgb, ramp(pans, [(0, 'c8b49a'), (1, 'e8dcc8')]), (pans * 0.35))
    lat = lat_deg(sph)
    polar = smoothstep(70, 84, np.abs(lat))
    rgb = mix(rgb, ramp(clamp01(0.5 + 0.3 * base), [(0, '6a6058'), (1, '9a9086')]), (polar * 0.7))
    save_rgb('ferrus.png', rgb)


def gen_tempest():
    sph = Sphere(W, H)
    lat = lat_deg(sph)
    q = warp(sph.stretched(2.5), 0.35, 1.2, 3, seed=6201)
    bands = 0.5 + 0.28 * np.sin(np.radians(lat) * 9 + 1.4 * fbm(q, 1.5, 3, seed=6202))
    turb = fbm(warp(sph.p, 0.4, 2.5, 3, seed=6203), 4.0, 5, seed=6204)
    t = clamp01(bands + 0.18 * turb)
    rgb = ramp(t, [(0.0, '141c2c'), (0.3, '263852'), (0.55, '3e5a7c'), (0.75, '6e8eae'), (1.0, 'c2d4e6')])
    # cyclone eyes: spiral swirls with bright rims and a dark eye
    rng = np.random.default_rng(6205)
    for k in range(7):
        la, lo = rng.uniform(-55, 55), rng.uniform(0, 360)
        c = np.array([math.cos(math.radians(la)) * math.cos(math.radians(lo)), math.sin(math.radians(la)),
                      math.cos(math.radians(la)) * math.sin(math.radians(lo))], F32)
        d = sph.dist(c)
        r = math.radians(rng.uniform(4, 9))
        ring = np.exp(-((d - r * 0.35) / (r * 0.18)) ** 2)
        rgb = mix(rgb, np.array([0.85, 0.9, 0.96], F32), (0.6 * ring))
        rgb = mix(rgb, np.array([0.06, 0.08, 0.12], F32), np.exp(-(d / (r * 0.12)) ** 2))
    save_rgb('tempest.png', rgb)
    # night: lightning flecks in the storm cells (bright points, denser in the dark lanes)
    flecks = np.zeros(sph.lat.shape, F32)
    n = rng.integers(0, H, 900), rng.integers(0, W, 900)
    for y, x in zip(*n):
        flecks[max(0, y - 1):y + 2, max(0, x - 1):x + 2] += 0.35
        flecks[y, x] += 0.8
    glow = clamp01(flecks) * clamp01(1.2 - t)
    col = np.zeros(sph.lat.shape + (3,), F32)
    col[...] = np.array([0.75, 0.85, 1.0], F32)
    save_rgba('tempest_night.png', col, glow)


def _rifts(sph, seed, count, w0, w1):
    out = np.zeros(sph.lat.shape, F32)
    rng = np.random.default_rng(seed)
    q = warp(sph.p, 0.2, 2.0, 3, seed=seed + 1)
    for k in range(count):
        axis = rng.normal(size=3)
        axis /= np.linalg.norm(axis)
        d = np.abs(q[0] * axis[0] + q[1] * axis[1] + q[2] * axis[2])          # distance to a great circle
        width = rng.uniform(w0, w1)
        mask = clamp01(0.5 + 0.5 * fbm(sph.p, 2.5, 2, seed=seed + 10 + k))     # rifts break off along their length
        out = np.maximum(out, np.exp(-(d / width) ** 2) * smoothstep(0.35, 0.6, mask))
    return out


def gen_infernum():
    sph = Sphere(W, H)
    base = fbm(warp(sph.p, 0.3, 2.0, 3, seed=6301), 2.5, 5, seed=6302)
    rgb = ramp(clamp01(0.5 + 0.3 * base), [(0.0, '0c0808'), (0.5, '1e1614'), (0.8, '2e2420'), (1.0, '4a3a32')])
    rift = _rifts(sph, 6303, 16, 0.005, 0.016)
    hot = clamp01(rift * 1.3)
    rgb = mix(rgb, ramp(hot, [(0.0, '3a0a04'), (0.4, 'a8280a'), (0.75, 'ff7a1e'), (1.0, 'ffe08a')]), smoothstep(0.05, 0.4, hot))
    # ash plumes from the volcanoes: pale smudges drifting east
    plume = smoothstep(0.65, 0.95, clamp01(0.5 + 0.3 * fbm(sph.stretched(0.6), 6.0, 3, seed=6304)))
    rgb = mix(rgb, np.array([0.42, 0.36, 0.33], F32), (plume * 0.5))
    save_rgb('infernum.png', rgb)
    col = ramp(hot, [(0.0, 'a82808'), (0.6, 'ff7a1e'), (1.0, 'ffe08a')])
    save_rgba('infernum_night.png', col, clamp01(hot * 1.1))


def gen_tempest_clouds():
    """Tileable storm deck from below: heavy billows, dark undersides, brighter rims where light leaks through."""
    s = 512
    X, Y = _grid2(s, s)
    X, Y = X.astype(np.float64), Y.astype(np.float64)
    warpx, warpy = _pfbm(X, Y, 2, 2, 3, seed=6401), _pfbm(X, Y, 2, 2, 3, seed=6402)
    billow = _pfbm(X + 0.08 * warpx, Y + 0.08 * warpy, 4, 4, 5, seed=6403, gain=0.55)
    cells = np.abs(_pfbm(X, Y, 8, 8, 3, seed=6404))
    dens = clamp01(0.55 + 0.5 * billow - 0.25 * cells)
    col = ramp(dens, [(0.0, '0c1018'), (0.5, '202a3a'), (0.8, '3a4a60'), (1.0, '5a6c84')])
    rim = smoothstep(0.55, 0.7, dens) * smoothstep(0.9, 0.7, dens)
    col = mix(col, np.array([0.55, 0.62, 0.72], F32), (rim * 0.5))
    save_rgba('tempest_clouds.png', col, clamp01(0.35 + 0.7 * dens).astype(F32))


def gen_ring():
    w = 1024
    x = (np.arange(w) + 0.5) / w
    n = Perlin(6501)
    fine = sum(n(x * f, np.full_like(x, 0.5 + i), np.zeros_like(x)) * a
               for i, (f, a) in enumerate([(24, 0.5), (80, 0.35), (240, 0.25), (520, 0.15)]))
    dens = 0.7 * smoothstep(0.05, 0.15, x) * smoothstep(0.98, 0.88, x)
    dens *= 1 - 0.9 * np.exp(-((x - 0.42) / 0.02) ** 2)          # a wide gap
    dens *= 1 - 0.7 * np.exp(-((x - 0.71) / 0.008) ** 2)
    dens *= 0.7 + 0.6 * fine
    dens = clamp01(dens)
    col = ramp(x + 0.05 * fine, [(0, '6a4a36'), (0.3, '9a6a46'), (0.45, 'a8a8b0'), (0.7, '8a5a3a'), (1, 'b0aaa4')])
    save_rgba('obsidian_ring.png', np.repeat(col[None], 32, 0), np.repeat(dens[None], 32, 0))


VIEWS = {
    'obsidian_orbit': [(0, -25, 0.1, 'Ferrus below with its debris ring'), (150, 20, 0.1, 'Tempest and Infernum'),
                       (0, -15, 0.35, 'the night side')],
    'ferrus': [(90, 25, 0.05, 'thin rust-dust day'), (270, 8, 0.24, 'ember sunset'), (150, 30, 0.45, 'night: Tempest')],
    'tempest': [(90, 20, 0.08, 'under the storm deck'), (270, 10, 0.24, 'stormy dusk'), (0, 25, 0.45, 'night')],
    'infernum': [(90, 25, 0.06, 'smoky red day, the huge star'), (270, 8, 0.24, 'dusk'), (0, 20, 0.45, 'night')],
}
GROUND = {'ferrus': ('#5a2410', '#8a3a18'), 'tempest': ('#16444c', '#22626a'), 'infernum': ('#16121c', '#31283d')}


def build_contact_sheet():
    Wd = 1760
    sheet = Image.new('RGB', (Wd, 2400), (10, 12, 18))
    dr = ImageDraw.Draw(sheet)
    try:
        font, big = ImageFont.load_default(size=15), ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 6F sky - the Obsidian system (generate_sky_textures_stage6_obsidian.py)', fill=(230, 235, 245), font=big)
    y, x = 60, 20
    for name in ('ferrus', 'tempest', 'infernum', 'tempest_night', 'infernum_night'):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA').resize((512, 256), Image.LANCZOS)
        if x + 512 > Wd:
            x, y = 20, y + 290
        bg = Image.new('RGBA', im.size, (0, 0, 0, 255))
        bg.alpha_composite(im)
        sheet.paste(bg.convert('RGB'), (x, y))
        dr.text((x, y - 18), name + '.png', fill=(200, 210, 225), font=font)
        x += 540
    y += 290
    clouds = Image.open(os.path.join(OUT_DIR, 'tempest_clouds.png')).convert('RGBA').resize((256, 256))
    bg = Image.new('RGBA', clouds.size, (90, 110, 140, 255))
    bg.alpha_composite(clouds)
    sheet.paste(bg.convert('RGB'), (20, y))
    dr.text((20, y - 18), 'tempest_clouds.png', fill=(200, 210, 225), font=font)
    ring = Image.open(os.path.join(OUT_DIR, 'obsidian_ring.png')).convert('RGBA').resize((1024, 40))
    bg = Image.new('RGBA', ring.size, (0, 0, 0, 255))
    bg.alpha_composite(ring)
    sheet.paste(bg.convert('RGB'), (300, y + 20))
    dr.text((300, y + 2), 'obsidian_ring.png', fill=(200, 210, 225), font=font)
    gx = 300
    for name in ('ferrus', 'tempest', 'infernum'):
        img = globe_px(name, 180, lon0=200, tilt=10, scale=0.98)
        sheet.paste(Image.fromarray((clamp01(img) * 255).astype(np.uint8)), (gx, y + 80))
        gx += 200
    y += 300
    dr.text((20, y), 'Mock sky views from skies/*.json (Stage 4 re-implementation of CelestialRenderer; no lightning/clouds)',
            fill=(230, 235, 245), font=big)
    y += 40
    vw, vh = 560, 315
    for name in SKIES:
        prof = json.load(open(os.path.join(SKY_DIR, name + '.json')))
        x = 20
        for az, el, tod, cap in VIEWS[name]:
            img = render_sky(prof, az, el, tod, size=(vw, vh), ground=GROUND.get(name))
            sheet.paste(Image.fromarray((clamp01(img) * 255).astype(np.uint8)), (x, y))
            dr.text((x, y + vh + 2), f'{name}: {cap}', fill=(200, 210, 225), font=font)
            x += vw + 20
        y += vh + 34
    sheet.crop((0, 0, Wd, y + 10)).save(os.path.join(DOC_DIR, 'contact_sheet_sky_obsidian.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_obsidian.png')


def main(args):
    if 'sheet' not in args:
        gen_ferrus()
        gen_tempest()
        gen_infernum()
        gen_tempest_clouds()
        gen_ring()
        print('7 Obsidian sky textures written')
    # the shared validator knows the Stage 4 keys; Stage 6F adds the lightning block to the profile model
    S4.KEYS['top'] = set(S4.KEYS['top']) | {'lightning'}
    validate_profiles(SKIES)
    build_contact_sheet()


if __name__ == '__main__':
    main(sys.argv[1:])
