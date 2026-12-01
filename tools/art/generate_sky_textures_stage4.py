#!/usr/bin/env python3
"""Starhaven Stage 4 sky textures: stylized pixel-art planets, moons and rings for the outer destinations.

Run:  python3 tools/art/generate_sky_textures_stage4.py

Writes px_*.png into src/main/resources/assets/starhaven/textures/environment/sky/ and the review sheet
docs/art/contact_sheet_sky_stage4.png (every texture, each body as a pixel globe, and mock views of the eight Stage 4
skies built from their JSON profiles with a small re-implementation of CelestialRenderer).

Art direction (Stage 4): celestial bodies are deliberate pixel art, not painted noise. The renderer draws every sky
texture whose file name starts with ``px_`` with nearest filtering, so each texel shows as a crisp block on the sphere.
Every body has its own small palette (6-12 colours); continuous tones are only ever turned into colours through an
ordered (Bayer 4x4) dither between neighbouring palette entries, so transitions read as clean checker/stripe
clusters. Features are designed, not random: band tables with hand-set wavy edges, a storm built from concentric
rings and a spiral, festoon hooks, a polar hexagon, crater rims lit from the top-left, rays, lineae along great
circles, tiger stripes in polar coordinates. Low-frequency noise is used only to bend edges and vary large regions.

Map layout (as the renderer samples it): equirectangular, u = longitude 0..1 (seamless), v = north pole (top) to south
pole (bottom). The ring strip is sampled along u only (u = inner edge .. outer edge, at v = 0.5).
"""
import json
import math
import os
import sys

import numpy as np
from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from generate_sky_textures import (OUT_DIR, DOC_DIR, ROOT, F32, TAU, Sphere, fbm, clamp01, smoothstep, hexrgb,  # noqa: E402
                                   _pfbm, _grid2, unit)

SKY_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/skies')
STAGE4_SKIES = ['mercury', 'venus', 'asteroid_belt', 'jupiter_orbit', 'europa', 'saturn_orbit', 'titan', 'enceladus']

# ===================================================================================================== pixel helpers
_B4 = np.array([[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]], F32)


def bayer(h, w):
    """Ordered-dither thresholds in (0, 1), tiled over an h x w grid."""
    return np.tile((_B4 + 0.5) / 16.0, (h // 4 + 1, w // 4 + 1))[:h, :w]


def pal(*hexes):
    return np.stack([hexrgb(h.lstrip('#')) for h in hexes])


def quant(t, levels):
    """Continuous tone t (0..1) -> integer level 0..levels-1 with ordered dither between neighbouring levels."""
    h, w = t.shape
    x = clamp01(t) * (levels - 1)
    return np.clip(np.floor(x + bayer(h, w)), 0, levels - 1).astype(np.int32)


def dmask(t):
    """Ordered-dither a coverage field (0..1) into a boolean mask (clean checker transitions)."""
    h, w = t.shape
    return clamp01(t) > bayer(h, w)


def save_idx(name, idx, palette, alpha=None):
    rgb = (palette[idx] * 255 + 0.5).astype(np.uint8)
    if alpha is None:
        Image.fromarray(rgb, 'RGB').save(os.path.join(OUT_DIR, name), optimize=True)
    else:
        a = (clamp01(alpha) * 255 + 0.5).astype(np.uint8)
        Image.fromarray(np.dstack([rgb, a]), 'RGBA').save(os.path.join(OUT_DIR, name), optimize=True)
    print(f'  {name:26s} {idx.shape[1]}x{idx.shape[0]}  {len(np.unique(idx))} colours')


def lon_deg(sph):
    return np.degrees(sph.lon)


def lat_deg(sph):
    return np.degrees(sph.lat)


def dlon(a, b):
    """Signed longitude difference a - b in degrees, wrapped to -180..180."""
    return (a - b + 180.0) % 360.0 - 180.0


def local(sph, la, lo):
    """Angular distance (deg) of every texel to (la, lo) and the unit direction towards it in the local east/north
    frame (ux east, uy north)."""
    c = unit(la, lo)
    lar, lor = math.radians(la), math.radians(lo)
    e = np.array([-math.sin(lor), 0.0, math.cos(lor)], F32)
    n = np.array([-math.sin(lar) * math.cos(lor), math.cos(lar), -math.sin(lar) * math.sin(lor)], F32)
    P = sph.p
    dot = P[0] * c[0] + P[1] * c[1] + P[2] * c[2]
    d = np.degrees(np.arccos(np.clip(dot, -1, 1)))
    ex = P[0] * e[0] + P[2] * e[2]
    ny = P[0] * n[0] + P[1] * n[1] + P[2] * n[2]
    nrm = np.sqrt(ex * ex + ny * ny) + 1e-6
    return d.astype(F32), (ex / nrm).astype(F32), (ny / nrm).astype(F32)


def ellipse_r(sph, la, lo, a, b):
    """Normalised elliptic radius around (la, lo): a = half-width east-west (deg of arc), b = half-height (deg)."""
    dx = dlon(lon_deg(sph), lo) * math.cos(math.radians(la))
    dy = lat_deg(sph) - la
    return np.sqrt((dx / a) ** 2 + (dy / b) ** 2), dx, dy


LIGHT = np.array([-0.7, 0.7], F32)   # texture light: from the top-left (north-west), as in all Starhaven art


def crater(t, sph, la, lo, r, depth=0.16, rim=0.12, fresh=0.0, rays=0, ray_len=5.0, seed=0, floor_flat=0.0):
    """Add one crater to a tone map: shadowed north-west inner wall, lit south-east wall, bright rim, ejecta skirt,
    optionally rays (fresh craters). Returns the bowl mask (d < r) for later palette overrides."""
    d, ux, uy = local(sph, la, lo)
    q = d / r
    facing = ux * LIGHT[0] + uy * LIGHT[1]          # +1: texel lies towards the light from the centre
    inside = q < 1
    wall = smoothstep(0.25, 0.95, q) * inside
    t -= depth * (1 - floor_flat) * inside * (1 - 0.4 * q)
    t -= depth * 1.6 * facing * wall                # NW inner wall in shadow, SE inner wall lit
    ring = np.exp(-((q - 1.02) / 0.16) ** 2)
    t += rim * ring * (0.65 - 0.55 * facing)
    t += 0.05 * (1 + fresh) * smoothstep(1.7, 1.05, q) * (q >= 1)
    if fresh > 0:
        t += fresh * 0.18 * inside
    if rays > 0:
        rng = np.random.default_rng(seed)
        ang = np.arctan2(uy, ux)
        ray = np.zeros_like(t)
        for a0 in rng.uniform(0, TAU, rays):
            w = rng.uniform(0.05, 0.11)
            ln = ray_len * rng.uniform(0.6, 1.25)
            da = np.abs((ang - a0 + math.pi) % TAU - math.pi)
            ray = np.maximum(ray, np.exp(-(da / w) ** 2) * smoothstep(ln, 1.0, q) * (q > 1.0))
        t += fresh * 0.42 * ray
    return inside


def population(rng, n, rmin, rmax, slope=1.8, lat_limit=80):
    lat = np.degrees(np.arcsin(rng.uniform(-math.sin(math.radians(lat_limit)), math.sin(math.radians(lat_limit)), n)))
    lon = rng.uniform(0, 360, n)
    u = rng.uniform(0, 1, n)
    r = (rmin ** (1 - slope) + u * (rmax ** (1 - slope) - rmin ** (1 - slope))) ** (1 / (1 - slope))
    return sorted(zip(lat, lon, r), key=lambda c: -c[2])


def great_circle(pole_lat, pole_lon, start, length, n=2000):
    """Points (lat, lon deg) along the great circle with the given pole, from angle start for length (deg)."""
    pz = unit(pole_lat, pole_lon)
    a = np.cross(pz, np.array([0, 1, 0], F32) if abs(pz[1]) < 0.9 else np.array([1, 0, 0], F32))
    a /= np.linalg.norm(a)
    b = np.cross(pz, a)
    th = np.radians(np.linspace(start, start + length, n))
    pts = np.outer(np.cos(th), a) + np.outer(np.sin(th), b)
    return np.degrees(np.arcsin(np.clip(pts[:, 1], -1, 1))), np.degrees(np.arctan2(pts[:, 2], pts[:, 0])) % 360


def plot(mask, lats, lons, width=1):
    """Rasterise a polyline of (lat, lon) points into a boolean equirectangular mask, width in texels."""
    h, w = mask.shape
    ys = np.clip(((90 - lats) / 180 * h).astype(int), 0, h - 1)
    xs = ((lons % 360) / 360 * w).astype(int) % w
    for k in range(width):
        mask[ys, (xs + k) % w] = True
        if k:
            mask[np.clip(ys + k, 0, h - 1), xs] = True


# ===================================================================================================== JUPITER
JUP = pal('fbf5e6', 'efe0c2', 'e2c9a0', 'cfa87a', 'b9875c', '9a6644', '7a4c35',   # 0-6 cream .. dark brown
          'b8523a', 'd98a5c', '93a0b0', '68768a', 'aaa59c', 'f0b48a')             # 7 red core 8 salmon 9-10 festoon 11 pole 12 peach

# band table from north to south: (lower latitude edge, base colour, streak colour, edge wave amplitude, waves)
JUP_BANDS = [(65, 11, 3, 1.5, 7), (55, 3, 2, 1.4, 11), (49, 2, 3, 1.2, 9), (41, 1, 2, 1.4, 13), (35, 4, 3, 1.6, 10),
             (29, 1, 0, 1.2, 8), (18, 2, 1, 1.0, 12), (8, 5, 6, 1.6, 14), (-7, 0, 1, 0.8, 16), (-18, 4, 5, 1.5, 13),
             (-27, 1, 0, 1.0, 9), (-33, 3, 4, 1.4, 12), (-43, 2, 1, 1.2, 10), (-50, 3, 2, 1.2, 11), (-63, 2, 3, 1.4, 9),
             (-90, 11, 3, 1.5, 7)]


def gen_jupiter(w=512, name='px_jupiter.png'):
    sph = Sphere(w, w // 2)
    px = w // 512   # line widths scale with the map
    lat, lon = lat_deg(sph), lon_deg(sph)
    h, w = lat.shape
    # bend latitudes: designed sine waves per band edge plus a little slow noise
    bend = 0.9 * fbm(sph.stretched(5.0), 2.5, 3, seed=401)
    wl = lat + bend
    idx = np.zeros((h, w), np.int32)
    top, prev = 90.0, 90.0
    rng = np.random.default_rng(402)
    edge_shift = np.zeros_like(lat)
    for i, (lo_edge, base, streak, amp, waves) in enumerate(JUP_BANDS):
        ph = rng.uniform(0, TAU)
        e = lo_edge + amp * np.sin(np.radians(lon) * waves + ph) + 0.5 * amp * np.sin(np.radians(lon) * waves * 2.3 + ph * 1.7)
        if lo_edge == -90:
            e = np.full_like(lat, -91.0)
        sel = (wl < top) & (wl >= e) if i else (wl >= e)
        # streak lines inside the band, parallel to it (1 px wide), and a dithered soft edge towards the next band
        span = max(4.0, prev - lo_edge)
        prev = lo_edge
        rel = (wl - e) / span
        streaks = (np.abs(np.sin(rel * math.pi * (3 + i % 3) + i)) > 0.93) & (rel > 0.12) & (rel < 0.88)
        band = np.where(streaks, streak, base)
        soft = dmask(smoothstep(1.6, 0.0, wl - e) * 0.55)
        band = np.where(soft & (rel < 0.3), streak, band)
        idx = np.where(sel, band, idx)
        edge_shift = np.where(sel, e, edge_shift)
        top = e   # the next band starts at this (wavy) edge
    # polar regions: mottled with small cyclone dots on a hexagonal-ish lattice of circles
    for la_c, n in ((74, 8), (-75, 7)):
        for k in range(n):
            r, _, _ = ellipse_r(sph, la_c + 3 * math.sin(k * 2.1), k * 360 / n + la_c, 2.4, 1.6)
            idx = np.where(r < 0.6, 9, np.where((r < 1.0) & (idx == 11), 10, idx))
    pole = np.abs(lat) > 85
    idx = np.where(pole & dmask(np.full_like(lat, 0.5)), 9, idx)

    # equatorial festoons: blue-grey hooks hanging from the north equatorial belt into the bright zone
    fest = np.zeros((h, w), bool)
    core = np.zeros((h, w), bool)
    for k in range(10):
        l0 = k * 36 + 8 + rng.uniform(-6, 6)
        s = np.linspace(0, 1, 400)
        la_p = 7.5 - 8.5 * s ** 1.3
        lo_p = l0 - 22 * s - 6 * np.sin(s * math.pi)
        plot(fest, la_p, lo_p, 3 * px)
        plot(core, la_p[:260], lo_p[:260], px)
        # dark hot spot where the hook leaves the belt
        r, _, _ = ellipse_r(sph, 7.2, l0 + 1, 3.0, 1.3)
        idx = np.where(r < 1, 10, idx)
    idx = np.where(fest & (np.abs(lat) < 9), 9, idx)
    idx = np.where(core & (np.abs(lat) < 9), 10, idx)

    # brown barges in the north equatorial belt and bright rifts
    for k, l0 in enumerate([30, 95, 150, 230, 300]):
        r, _, _ = ellipse_r(sph, 14.5, l0, 3.4, 1.3)
        idx = np.where(r < 1, 6, np.where(r < 1.35, 5, idx))
    for l0 in (60, 190, 260):
        s = np.linspace(0, 1, 300)
        rift = np.zeros((h, w), bool)
        plot(rift, 12 - 3 * s + 0.6 * np.sin(s * 9), l0 + 26 * s, px)
        idx = np.where(rift, 2, idx)

    # the Great Storm: an original oval with a dark-red core, a spiral of salmon streaks and a pale collar ("hollow")
    gl, gn = -22.0, 210.0
    r, dx, dy = ellipse_r(sph, gl, gn, 15.0, 7.5)
    ang = np.arctan2(dy / 7.5, dx / 15.0)
    spiral = np.sin(ang * 2 + r * 9.0) > 0.35
    storm = np.where(r < 0.28, 7, np.where(r < 0.72, np.where(spiral, 8, 7), np.where(r < 1.0, np.where(spiral, 7, 8), 0)))
    storm = np.where((r >= 0.72) & (r < 1.0) & dmask(smoothstep(0.72, 1.0, r) * 0.6), 12, storm)
    collar = (r >= 1.0) & (r < 1.38)
    idx = np.where(r < 1.0, storm, idx)
    idx = np.where(collar, np.where(dmask(smoothstep(1.38, 1.15, r)), 0, 1), idx)
    # turbulent wake west of the storm: wavy white and tan filaments that thin out downstream
    wx = dlon(lon, gn - 32)
    yy = lat - gl - 1.6 * np.sin(np.radians(wx) * 22) * smoothstep(18, -4, wx)
    wake = (np.abs(wx) < 18) & (np.abs(yy) < 4.0 * smoothstep(-18, 14, wx) + 0.8) & (r > 1.38)
    fil = np.sin(yy * 1.9 + np.radians(wx) * 6) > 0.1
    idx = np.where(wake, np.where(fil, 0, np.where(dmask(np.full_like(lat, 0.5)), 3, 4)), idx)
    # a smaller pale-red oval further south and a string of white ovals
    r, _, _ = ellipse_r(sph, -34, 330, 5.0, 3.0)
    idx = np.where(r < 0.55, 8, np.where(r < 1, 12, np.where(r < 1.3, 0, idx)))
    for l0 in (70, 100, 128, 158):
        r, _, _ = ellipse_r(sph, -39.5, l0, 3.3, 2.0)
        idx = np.where(r < 0.6, 0, np.where(r < 1, 1, np.where(r < 1.3, 3, idx)))
    save_idx(name, idx, JUP)


# ===================================================================================================== SATURN
SAT = pal('fbf3da', 'f2e3b8', 'e8d39d', 'dcc184', 'cdac6e', 'b8965c', '9c7e52', '8d9c98', '6c7e84', 'fffdf2',
          'a8a58c')
SAT_BANDS = [(76, 7, 8, 0.0, 6), (64, 5, 4, 0.8, 9), (55, 3, 4, 0.8, 7), (47, 4, 3, 0.8, 11), (38, 2, 3, 0.6, 9),
             (28, 3, 2, 0.7, 8), (19, 1, 2, 0.6, 12), (-19, 0, 1, 0.5, 10), (-28, 2, 1, 0.6, 9), (-37, 3, 2, 0.7, 11),
             (-46, 2, 3, 0.8, 8), (-55, 4, 3, 0.8, 10), (-66, 5, 4, 0.8, 9), (-90, 6, 10, 0.0, 7)]


def saturn_map(w=512, h=256):
    sph = Sphere(w, h)
    lat, lon = lat_deg(sph), lon_deg(sph)
    wl = lat + 0.5 * fbm(sph.stretched(5.0), 2.0, 3, seed=451)
    idx = np.zeros(lat.shape, np.int32)
    top, prev = 91.0, 90.0
    rng = np.random.default_rng(452)
    for i, (lo_edge, base, streak, amp, waves) in enumerate(SAT_BANDS):
        ph = rng.uniform(0, TAU)
        e = lo_edge + amp * np.sin(np.radians(lon) * waves + ph) if lo_edge > -90 else np.full_like(lat, -91.0)
        sel = (wl < top) & (wl >= e)
        span = max(4.0, prev - lo_edge)
        prev = lo_edge
        rel = (wl - e) / span
        streaks = (np.abs(np.sin(rel * math.pi * (2 + i % 2) + i * 0.7)) > 0.95) & (rel > 0.15) & (rel < 0.85)
        band = np.where(streaks, streak, base)
        band = np.where(dmask(smoothstep(2.2, 0.0, wl - e) * 0.6) & (rel < 0.35), streak, band)
        idx = np.where(sel, band, idx)
        top = e
    # the north polar hexagon (blue-grey), its dark eye, and a crisp outline
    colat = 90 - lat
    th = np.radians(lon) % (TAU / 6) - TAU / 12
    hexr = 14.5 * math.cos(TAU / 12) / np.cos(th)
    idx = np.where(colat < hexr, 7, idx)
    idx = np.where((colat >= hexr) & (colat < hexr + 1.4), 3, idx)
    idx = np.where(colat < 4.5, 8, idx)
    idx = np.where((colat < 8) & (colat >= 4.5) & dmask(np.full_like(lat, 0.35)), 8, idx)
    # south pole: a small dark vortex
    idx = np.where((lat < -84), 8, idx)
    # a white storm with a streaming tail in the northern mid-latitudes
    r, dx, dy = ellipse_r(sph, 41, 130, 4.0, 2.2)
    idx = np.where(r < 0.6, 9, np.where(r < 1, 0, idx))
    tail = (dlon(lon, 130) < -3) & (dlon(lon, 130) > -60) & (np.abs(lat - 41 - 0.8 * np.sin(np.radians(lon) * 12)) < 0.9)
    idx = np.where(tail & dmask(smoothstep(-60, -3, dlon(lon, 130))), 0, idx)
    return idx


def gen_saturn():
    idx = saturn_map()
    save_idx('px_saturn.png', idx, SAT)
    # the ghost of Saturn seen through Titan's haze: a smaller, washed-out copy with a low, banded alpha
    gi = saturn_map(256, 128)
    ghost = pal(*['%02x%02x%02x' % tuple(int(255 * (0.55 + 0.45 * c)) for c in col) for col in SAT])
    a = np.where(gi <= 2, 0.34, 0.26).astype(F32)
    save_idx('px_saturn_haze.png', gi, ghost, a)


RING = pal('7d7368', '93887a', 'a89c8a', 'cdbd9e', 'e2d3b3', 'f3e7cb', 'fff6e0', 'b9ab92', 'd6cab5', '5e564c')


def gen_saturn_rings():
    """Ring strip: u = 0 at the inner edge (1.24 planet radii), u = 1 at the outer edge (2.33). Alpha in a few steps."""
    w = 128
    R = 1.24 + (np.arange(w) + 0.5) / w * (2.33 - 1.24)
    idx = np.zeros(w, np.int32)
    a = np.zeros(w, F32)
    k = np.arange(w)
    c = (R < 1.53)                                       # C ring: faint, grey, ringlets every other texel pair
    idx[c] = np.where((k[c] // 2) % 2 == 0, 0, 1)
    a[c] = np.where((k[c] // 2) % 2 == 0, 0.22, 0.34)
    a[(R < 1.30)] = 0.14
    b = (R >= 1.53) & (R < 1.95)                         # B ring: bright, dense, banded
    rb = (R[b] - 1.53) / 0.42
    idx[b] = np.select([rb < 0.12, rb < 0.3, rb < 0.55, rb < 0.75, rb < 0.9], [2, 3, 5, 4, 6], 5)
    idx[b] = np.where((k[b] % 5 == 0) & (rb > 0.1), np.maximum(idx[b] - 1, 2), idx[b])
    a[b] = np.select([rb < 0.12, rb < 0.3], [0.62, 0.82], 0.96)
    cd = (R >= 1.95) & (R < 2.03)                        # Cassini-like division: nearly empty, one faint ringlet
    idx[cd] = 9
    a[cd] = 0.05
    a[cd & (np.abs(R - 1.99) < 0.006)] = 0.22
    ar = (R >= 2.03) & (R < 2.27)                        # A ring: medium, an Encke-like gap near the outer edge
    ra = (R[ar] - 2.03) / 0.24
    idx[ar] = np.select([ra < 0.2, ra < 0.6], [8, 3], 7)
    a[ar] = np.select([ra < 0.2, ra < 0.6], [0.7, 0.78], 0.66)
    enc = ar & (np.abs(R - 2.215) < 0.007)
    a[enc] = 0.08
    a[(R >= 2.27) & (R < 2.31)] = 0.0                    # gap, then the thin bright outer ringlet
    f = R >= 2.31
    idx[f] = 8
    a[f] = np.where(np.abs(R[f] - 2.32) < 0.006, 0.6, 0.0)
    a[0] = 0.0                                           # the very edges are clear (nearest + repeat wrap)
    a[-1] = 0.0
    save_idx('px_saturn_rings.png', np.repeat(idx[None], 8, 0), RING, np.repeat(a[None], 8, 0))


# ===================================================================================================== MERCURY
MER = pal('1c1a19', '2b2826', '3a3532', '4a443f', '5d5650', '756c63', '948a7f', 'bdb5aa', 'e9e5dc', 'a9c3d6')


def gen_mercury():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    t = 0.42 + 0.06 * fbm(sph.p, 1.6, 3, seed=501)
    # smooth volcanic plains (darker, few craters) and a great ringed basin
    for la, lo, a, b in [(55, 40, 40, 16), (-10, 300, 22, 14), (25, 110, 16, 10)]:
        r, _, _ = ellipse_r(sph, la, lo, a, b)
        t -= 0.07 * smoothstep(1.1, 0.8, r)
    d, ux, uy = local(sph, 30, 190)
    t += 0.05 * smoothstep(19, 15, d)
    facing = ux * LIGHT[0] + uy * LIGHT[1]
    for rr in (19.0, 25.0):
        t += 0.09 * np.exp(-((d - rr) / 1.3) ** 2) * (0.6 - 0.5 * facing)
    rng = np.random.default_rng(502)
    for la, lo, r in population(rng, 150, 1.4, 9.0):
        crater(t, sph, la, lo, r, depth=0.13, rim=0.11)
    hollows = np.zeros(lat.shape, bool)
    for la, lo, r, n in [(-35, 70, 3.2, 12), (12, 250, 2.6, 10), (48, 320, 2.0, 9), (-60, 200, 2.4, 9),
                         (5, 20, 1.8, 8), (-15, 150, 1.6, 7), (35, 260, 1.5, 7)]:
        bowl = crater(t, sph, la, lo, r, depth=0.05, rim=0.14, fresh=1.4, rays=n, ray_len=10.0, seed=int(lo))
        if r > 2.3:
            hollows |= bowl
    idx = quant((t - 0.12) / 0.75, 9)
    hol = hollows & dmask(np.full_like(t, 0.55))
    idx = np.where(hol, 9, idx)
    save_idx('px_mercury.png', idx, MER)


# ===================================================================================================== ASTEROIDS
AST = pal('121010', '1e1b19', '2a2623', '37312c', '463e37', '574d44', '6c6054', '857767', 'b9ae9e')
AST_M = pal('1d1f22', '2c2f33', '3c4045', '4f545a', '646a71', '7c838a', '979ea4', 'b8bec2', 'eef2f4', '8e7a9e')


def gen_asteroid(name, palette, seed, metal=False):
    sph = Sphere(128, 64)
    t = 0.48 + 0.1 * fbm(sph.p, 1.2, 2, seed=seed)
    # a lumpy body: two broad dark "saddles" give the impression of an irregular, peanut-like rock when lit
    for la, lo in [(0, 90), (0, 270)]:
        d, _, _ = local(sph, la, lo)
        t -= 0.12 * smoothstep(40, 10, d)
    rng = np.random.default_rng(seed)
    for la, lo, r in population(rng, 28, 4.0, 26.0, slope=1.6, lat_limit=85):
        crater(t, sph, la, lo, r, depth=0.17, rim=0.1)
    if metal:
        for la, lo, r in population(rng, 4, 3, 6, lat_limit=60):
            crater(t, sph, la, lo, r, depth=0.04, rim=0.12, fresh=0.7, rays=6, ray_len=3, seed=int(lo))
    idx = quant((t - 0.1) / 0.75, len(palette) - (2 if metal else 1))
    # glints: a few single bright texels (metal grains / ice), placed on lit slopes
    pts = rng.integers(0, [64, 128], (14 if metal else 7, 2))
    for y, x in pts:
        idx[y, x] = len(palette) - (2 if metal else 1)
        if metal and rng.uniform() < 0.4:
            idx[y, (x + 1) % 128] = len(palette) - 1
    save_idx(name, idx, palette)


# ===================================================================================================== VENUS
VEN = pal('fffbe8', 'f8ecc4', 'eedb9f', 'e0c482', 'ccaa66', 'b38f52')


def gen_venus():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    alat = np.abs(lat)
    t = 0.86 + 0.04 * fbm(sph.stretched(3.0), 3.0, 2, seed=602)
    # dark chevrons: arms that sweep east as they leave the equator (a sideways "<"), each with an equatorial stem
    # trailing west from its tip; strengths differ so the planet reads as one turning cloud deck, not a pattern
    for l0, k in [(10, 1.0), (85, 0.55), (150, 0.9), (235, 0.7), (305, 0.45)]:
        arm = dlon(lon, l0 + 1.35 * alat + 6 * np.sin(np.radians(lat) * 4)) * np.cos(np.radians(lat))
        t -= 0.42 * k * np.exp(-(arm / 11) ** 2) * smoothstep(58, 35, alat)
        stem = dlon(lon, l0)
        t -= 0.3 * k * np.exp(-(lat / 6.5) ** 2) * smoothstep(-55, -8, stem) * smoothstep(4, -2, stem)
    t += 0.12 * np.exp(-((alat - 64) / 5) ** 2)                       # bright polar collars
    t -= 0.3 * smoothstep(72, 88, alat)                               # darker polar vortices
    idx = 5 - quant(t, 6)
    save_idx('px_venus.png', idx, VEN)


def gen_venus_cirrus():
    """A tileable deck of streaky clouds for the overcast dome (Venus, also Titan's haze), alpha in four steps."""
    s = 256
    X, Y = _grid2(s, s)
    base = _pfbm(X, Y + 0.08 * np.sin(X * TAU * 2), 3, 10, 3, seed=611)
    streak = _pfbm(X, Y, 8, 24, 2, seed=612)
    v = base * 0.8 + streak * 0.35
    v = (v - v.min()) / (v.max() - v.min())
    lv = quant(smoothstep(0.32, 0.85, v), 4)
    alpha = np.array([0.0, 0.35, 0.62, 0.86], F32)[lv]
    col = pal('d8a868', 'f0cf98', 'fff0cc', 'fffaf0')
    save_idx('px_venus_cirrus.png', lv, col, alpha)


# ===================================================================================================== EUROPA
EUR = pal('fffaf0', 'f2e9d8', 'e4d6bd', 'd3bd9c', 'bf9876', 'a5704f', '87503a', '6a3a2a')


def _dilate(m):
    return m | np.roll(m, 1, 0) | np.roll(m, -1, 0) | np.roll(m, 1, 1) | np.roll(m, -1, 1)


def gen_europa():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    t = 0.2 + 0.07 * fbm(sph.p, 1.4, 3, seed=701)
    # the trailing hemisphere is darker and redder; blocky "chaos" rafts
    d, _, _ = local(sph, 0, 270)
    t += 0.2 * smoothstep(100, 20, d)
    chaos = np.zeros(lat.shape, F32)
    for la, lo, a, b in [(10, 250, 16, 10), (-20, 300, 12, 9), (30, 200, 10, 7), (-5, 150, 9, 6), (-40, 250, 11, 7)]:
        r, _, _ = ellipse_r(sph, la, lo, a, b)
        chaos = np.maximum(chaos, smoothstep(1.0, 0.6, r))
    rafts = fbm(sph.p, 9.0, 2, seed=706) > 0.7
    t += chaos * np.where(rafts, 0.05, 0.5)
    idx = quant(t, 7)
    rng = np.random.default_rng(705)
    major = np.zeros(lat.shape, bool)
    minor = np.zeros(lat.shape, bool)
    # a few long double-ridged lineae (dark core, red-brown flanks), crossing at mid-latitudes
    for pl, pn, st, ln in [(60, 20, 30, 150), (-55, 140, 200, 140), (35, 250, 90, 120), (-70, 300, 10, 110),
                           (20, 80, 250, 100), (-30, 200, 120, 90), (75, 160, 300, 130)]:
        gl, gn = great_circle(pl, pn, st, ln)
        keep = np.abs(gl) < 70
        plot(major, gl[keep], gn[keep], 1)
    for k in range(16):
        gl, gn = great_circle(rng.uniform(-80, 80), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(25, 70))
        keep = np.abs(gl) < 72
        plot(minor, gl[keep], gn[keep], 1)
    # cycloidal ridges: chains of scalloped arcs in the south
    for l0, la0 in [(40, -48), (200, -35)]:
        s = np.linspace(0, 1, 1500)
        plot(minor, la0 + 4 * (1 - np.abs(np.sin(s * math.pi * 4))) ** 1.5, l0 + 60 * s, 1)
    flank = _dilate(major) & ~major
    idx = np.where(minor & ~major, np.maximum(idx + 2, 4), idx)
    idx = np.where(flank, np.maximum(idx, 5), idx)
    idx = np.where(major, 7, idx)
    # one young bright rayed crater
    tt = np.zeros_like(t)
    crater(tt, sph, -25, 90, 2.2, depth=0.0, rim=0.0, fresh=1.0, rays=12, ray_len=9, seed=703)
    idx = np.where(dmask(tt * 2.2), 0, idx)
    idx = np.clip(idx, 0, 7)
    save_idx('px_europa.png', idx, EUR)


# ===================================================================================================== IO
IO = pal('fffbe0', 'f7e68a', 'efd35a', 'dcb444', 'c8923a', 'b0662e', '8c3e22', '5a2618', '241814', 'e2683a', 'd8d8a0')


def gen_io():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    t = 0.32 + 0.08 * fbm(sph.p, 1.6, 3, seed=801)
    t += 0.36 * smoothstep(45, 78, np.abs(lat))                      # rusty brown poles
    for la, lo, a, b in [(20, 140, 30, 14), (-25, 330, 24, 12), (-10, 60, 16, 9)]:   # orange-red sulfur plains
        r, _, _ = ellipse_r(sph, la, lo, a, b)
        t += 0.2 * smoothstep(1.0, 0.5, r)
    idx = quant(t / 0.85, 7)
    # white and pale-green sulfur dioxide frost fields
    for la, lo, a, b in [(-5, 110, 22, 9), (22, 200, 14, 7), (-30, 20, 16, 7), (5, 250, 12, 6)]:
        r, _, _ = ellipse_r(sph, la, lo, a, b)
        idx = np.where((r < 1) & dmask(smoothstep(1, 0.4, r)), np.where(r < 0.45, 10, 1), idx)
    rng = np.random.default_rng(803)
    # two great red plume rings around their volcanoes (dark vent in the middle)
    for la, lo, a in [(-19, 255, 17), (12, 20, 10)]:
        r, _, _ = ellipse_r(sph, la, lo, a, a * 0.8)
        band = (r > 0.72) & (r < 1.0)
        core = (r > 0.8) & (r < 0.93)
        idx = np.where(band, np.where(core, 9, np.where(dmask(np.full_like(r, 0.5)), 5, 4)), idx)
        r0, _, _ = ellipse_r(sph, la, lo, 1.8, 1.5)
        idx = np.where(r0 < 1, 8, idx)
    # paterae: dark lava pits of three kinds (black with an orange halo, red-filled, pale-rimmed)
    for la, lo, rr in population(rng, 38, 1.2, 4.2, lat_limit=65):
        r, _, _ = ellipse_r(sph, la, lo, rr * rng.uniform(0.9, 1.6), rr)
        kind = rng.integers(0, 3)
        fill = (8, 7, 8)[kind]
        halo = (np.where(dmask(smoothstep(1.7, 1.0, r)), 6, 4), np.where(r < 1.4, 8, idx), np.where(r < 1.4, 9, idx))[kind]
        idx = np.where(r < 1.0, fill, np.where(r < 1.7, halo, idx))
    # a Loki-like lava lake: black horseshoe around a pale island
    r, dx, dy = ellipse_r(sph, 12, 310, 7, 5)
    idx = np.where(r < 1, 8, np.where(r < 1.4, 6, idx))
    r2, _, _ = ellipse_r(sph, 12, 311.5, 3.5, 2.6)
    idx = np.where(r2 < 1, 3, idx)
    save_idx('px_io.png', idx, IO)


# ===================================================================================================== GANYMEDE
GAN = pal('3e3832', '4f4740', '615850', '776c62', '8f8479', 'a89d91', 'c3bab0', 'dcd6cc', 'f4f1ea')


def gen_ganymede():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    q = [sph.p[0], sph.p[1], sph.p[2]]
    region = fbm(q, 1.2, 3, seed=903)
    bright = smoothstep(-0.1, 0.25, region)
    t = 0.3 + 0.3 * bright
    # grooved terrain: inside the bright lanes, sets of parallel grooves whose direction changes from cell to cell
    rng = np.random.default_rng(902)
    cells = [(rng.uniform(-55, 55), rng.uniform(0, 360), rng.uniform(0, math.pi)) for _ in range(14)]
    best = np.full(lat.shape, 1e9, F32)
    theta = np.zeros(lat.shape, F32)
    for la, lo, th in cells:
        d, _, _ = local(sph, la, lo)
        closer = d < best
        best = np.where(closer, d, best)
        theta = np.where(closer, th, theta)
    x = np.radians(lon) * np.cos(np.radians(lat)) * 57.3
    groove = np.sin((x * np.cos(theta) + lat * np.sin(theta)) * 0.85) > 0.5
    t += 0.08 * groove * bright * smoothstep(48, 36, np.abs(lat))
    # a Galileo-like ancient dark region with concentric furrows
    d, _, _ = local(sph, 38, 140)
    t -= 0.22 * smoothstep(38, 26, d)
    t += 0.06 * ((np.sin(d * 0.9) > 0.8) & (d < 36))
    for la, lo, r in population(rng, 40, 1.4, 5.0):
        crater(t, sph, la, lo, r, depth=0.1, rim=0.1)
    for la, lo, r, n in [(-20, 200, 2.4, 12), (30, 300, 1.8, 9), (-45, 60, 2.0, 10)]:
        crater(t, sph, la, lo, r, depth=0.0, rim=0.12, fresh=1.3, rays=n, ray_len=9, seed=int(lo))
    t += 0.24 * smoothstep(52, 70, np.abs(lat))                       # frosty polar caps
    idx = quant((t - 0.08) / 0.8, 9)
    save_idx('px_ganymede.png', idx, GAN)


# ===================================================================================================== TITAN
TIT = pal('f4bc66', 'e8a650', 'da9440', 'c98134', 'b06c2c', '935826', '76461e')


def gen_titan():
    sph = Sphere(128, 64)
    lat = lat_deg(sph)
    # a nearly featureless haze ball: soft zonal steps, a brighter southern hemisphere, a dark north polar hood
    t = 0.62 - 0.08 * np.tanh(lat / 25) + 0.05 * np.cos(np.radians(lat) * 6)
    t -= 0.38 * smoothstep(52, 75, lat)
    t -= 0.12 * smoothstep(-60, -85, lat)
    t += 0.03 * fbm(sph.stretched(4.0), 1.5, 2, seed=1001)
    idx = 6 - quant(t, 7)
    save_idx('px_titan.png', idx, TIT)


# ===================================================================================================== ENCELADUS
ENC = pal('ffffff', 'f2f7fc', 'dfeaf5', 'c5d8ec', '9ec2e6', '6fa6dc', '4a86c8', '2f5f9e')


def gen_enceladus():
    sph = Sphere(256, 128)
    lat, lon = lat_deg(sph), lon_deg(sph)
    t = 0.06 + 0.05 * fbm(sph.p, 1.5, 2, seed=1101)
    # old cratered northern plains (softly shaded), smooth young south
    rng = np.random.default_rng(1102)
    for la, lo, r in population(rng, 40, 1.5, 6.0, lat_limit=80):
        if la > -25:
            crater(t, sph, la, lo, r, depth=-0.08, rim=-0.03)
    idx = quant(t / 0.4, 4)
    # pale blue fractures crossing the plains
    frac = np.zeros(lat.shape, bool)
    for k in range(9):
        gl, gn = great_circle(rng.uniform(-50, 50), rng.uniform(0, 360), rng.uniform(0, 360), rng.uniform(40, 110))
        keep = gl > -55
        plot(frac, gl[keep], gn[keep], 1)
    idx = np.where(frac, 4, idx)
    # the tiger stripes: four parallel blue fissures across the south polar region (in polar coordinates)
    colat = 90 + lat
    x = colat * np.cos(np.radians(lon))
    y = colat * np.sin(np.radians(lon))
    xr = x * math.cos(0.5) - y * math.sin(0.5)
    yr = x * math.sin(0.5) + y * math.cos(0.5)
    stripe_core = np.zeros(lat.shape, bool)
    stripe_halo = np.zeros(lat.shape, bool)
    for k, off in enumerate((-10.5, -3.5, 3.5, 10.5)):
        yy = yr - off - 0.012 * xr ** 2
        on = np.abs(xr) < 22 - abs(off) * 0.4
        stripe_core |= on & (np.abs(yy) < 0.9)
        stripe_halo |= on & (np.abs(yy) < 2.6)
    south = smoothstep(-45, -60, lat)
    idx = np.where(dmask(south * 0.35) & (idx < 2), 2, idx)
    idx = np.where(stripe_halo & dmask(np.full_like(t, 0.6)), 5, idx)
    idx = np.where(stripe_halo & ~dmask(np.full_like(t, 0.6)), 4, idx)
    idx = np.where(stripe_core, 7, idx)
    idx = np.where(stripe_core & np.roll(stripe_core, 1, 0) & np.roll(stripe_core, -1, 0), 6, idx)
    save_idx('px_enceladus.png', idx, ENC)


# ===================================================================================================== mock renderer
def _tex(name):
    path = os.path.join(OUT_DIR, name + '.png')
    im = Image.open(path).convert('RGBA')
    return np.asarray(im, F32) / 255.0, name.startswith('px_')


_TEX = {}


def tex(name):
    if name not in _TEX:
        _TEX[name] = _tex(name)
    return _TEX[name]


def sample(t, u, v, wrap_v=False):
    """Sample texture t at u, v (u wraps). Nearest for px_ textures (as in game), bilinear otherwise."""
    arr, px = t
    h, w = arr.shape[:2]
    if px:
        x = np.floor(np.mod(u, 1.0) * w).astype(int) % w
        y = np.floor((np.mod(v, 1.0) if wrap_v else np.clip(v, 0, 0.99999)) * h).astype(int) % h
        return arr[y, x]
    x = np.mod(u, 1.0) * w - 0.5
    y = (np.mod(v, 1.0) * h if wrap_v else np.clip(v * h, 0.5, h - 0.5)) - 0.5
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = (x - x0)[..., None], (y - y0)[..., None]
    y1 = (y0 + 1) % h if wrap_v else np.clip(y0 + 1, 0, h - 1)
    y0 = y0 % h if wrap_v else np.clip(y0, 0, h - 1)
    a = arr[y0, x0 % w] * (1 - fx) + arr[y0, (x0 + 1) % w] * fx
    b = arr[y1, x0 % w] * (1 - fx) + arr[y1, (x0 + 1) % w] * fx
    return a * (1 - fy) + b * fy


def rx(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]], F32)


def ry(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]], F32)


def rz(a):
    c, s = math.cos(a), math.sin(a)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], F32)


def az_el(az, el):
    a, e = math.radians(az), math.radians(el)
    return np.array([math.sin(a) * math.cos(e), math.sin(e), -math.cos(a) * math.cos(e)], F32)


def _col(o, k, d):
    v = o.get(k, d)
    return hexrgb(v.lstrip('#')) if isinstance(v, str) else np.array(v, F32)


def _smooth(e0, e1, x):
    t = clamp01((x - e0) / (e1 - e0))
    return t * t * (3 - 2 * t)


def _dot(d, v):
    return d[..., 0] * v[0] + d[..., 1] * v[1] + d[..., 2] * v[2]


def _billboard_uv(d, c, half_deg):
    """Gnomonic coordinates of rays d on a billboard facing direction c (half size in degrees) -> u, v, valid."""
    b = np.cross(np.array([0, 1, 0], F32) if abs(c[1]) < 0.95 else np.array([1, 0, 0], F32), c)
    b /= np.linalg.norm(b)
    cc = np.cross(c, b)
    k = _dot(d, c)
    h = math.tan(math.radians(half_deg))
    x = _dot(d, b) / np.maximum(k, 1e-4) / h
    y = _dot(d, cc) / np.maximum(k, 1e-4) / h
    ok = (k > 0) & (np.abs(x) < 1) & (np.abs(y) < 1)
    return (x + 1) / 2, (y + 1) / 2, ok


def body_dir(b, sky_rot, ticks):
    anchor = b.get('anchor', 'local')
    if anchor == 'sky':
        return sky_rot @ az_el(b.get('azimuth', 0), b.get('elevation', 30))
    if anchor == 'orbit':
        ang = b.get('phase', 0) * 360 + 360 * ticks / b.get('period', 24000)
        q = ry(math.radians(b.get('azimuth', 0))) @ rz(math.radians(b.get('path_tilt', 0))) @ rx(math.radians(ang))
        return q @ np.array([0, 1, 0], F32)
    return az_el(b.get('azimuth', 0), b.get('elevation', 30))


def body_az_el(profile, name, tod, ticks):
    b = next(b for b in profile['bodies'] if b.get('name') == name)
    v = body_dir(b, ry(math.radians(-90)) @ rx(math.radians(tod * 360)), ticks)
    return math.degrees(math.atan2(v[0], -v[2])), math.degrees(math.asin(max(-1.0, min(1.0, float(v[1])))))


def render_sky(profile, az, el, tod, size=(480, 270), fov=78, ground=None, ticks=6000.0):
    """Mock of CelestialRenderer for one camera direction and time of day (0 = noon, 0.25 = sunset, 0.5 = midnight)."""
    W, H = size
    if isinstance(az, str):   # aim at a body
        az, el = body_az_el(profile, az, tod, ticks)
    f = az_el(az, el)
    right = np.cross(f, np.array([0, 1, 0], F32))
    right /= np.linalg.norm(right)
    up = np.cross(right, f)
    X, Y = _grid2(W, H)
    th = math.tan(math.radians(fov / 2))
    d = f + ((X * 2 - 1) * th * W / H)[..., None] * right + ((1 - Y * 2) * th)[..., None] * up
    d /= np.linalg.norm(d, axis=-1, keepdims=True)
    img = np.zeros((H, W, 3), F32)
    sky_rot = ry(math.radians(-90)) @ rx(math.radians(tod * 360))
    sun = sky_rot @ np.array([0, 1, 0], F32)
    daylight = float(np.clip(sun[1] * 2.2 + 0.35, 0, 1))
    set_f = float(np.clip(1 - abs(sun[1] + 0.05) / 0.38, 0, 1))
    g = profile.get('gradient')
    elev = np.degrees(np.arcsin(np.clip(d[..., 1], -1, 1)))
    if g:
        zen = _col(g, 'night_zenith', '#000000') * (1 - daylight) + _col(g, 'day_zenith', '#000000') * daylight
        hor = _col(g, 'night_horizon', '#000000') * (1 - daylight) + _col(g, 'day_horizon', '#000000') * daylight
        t = np.sqrt(clamp01(elev / max(5, g.get('haze_height', 30) * 2)))[..., None]
        c = hor + (zen - hor) * t
        if set_f > 0:
            sh = _col(g, 'sunset_horizon', g.get('day_horizon', '#000000'))
            hw = (1 - t) * set_f * 0.55
            c = c + (sh - c) * hw
            ang = np.degrees(np.arccos(np.clip(_dot(d, sun), -1, 1)))
            glow = clamp01(1 - ang / g.get('sunset_size', 30)) ** 2 * set_f
            c = c + (_col(g, 'sunset_glow', '#000000') - c) * glow[..., None]
        img = c.astype(F32)
    st = profile.get('stars', {})
    night = 1 - daylight * (1 - st.get('day_visibility', 0))
    star_a = night * st.get('brightness', 1)
    if star_a > 0.01:
        gal = profile.get('galaxy')
        if gal:
            band = sky_rot @ ry(math.radians(gal.get('yaw', 0))) @ rx(math.radians(gal.get('tilt', 60)))
            v = d @ band          # rows: d . band columns = band^T d
            lon = np.arctan2(v[..., 2], v[..., 0])
            la = np.arcsin(np.clip(v[..., 1], -1, 1))
            arc, wid = math.radians(gal.get('arc', 220)), math.radians(gal.get('width', 22) / 2)
            u = (lon + arc / 2) / arc
            vv = 0.5 - la / (2 * wid)
            ok = (u > 0) & (u < 1) & (vv > 0) & (vv < 1)
            s = sample(tex(gal.get('texture', 'galaxy_band')), u, vv)
            img += (s[..., :3] * s[..., 3:] * ok[..., None]) * _col(gal, 'tint', '#ffffff') * gal.get('alpha', 0.6) * star_a
        for nb in profile.get('nebulae', []):
            c = sky_rot @ az_el(nb.get('azimuth', 0), nb.get('elevation', 30))
            u, v, ok = _billboard_uv(d, c, nb.get('size', 40) / 2)
            s = sample(tex(nb.get('texture', 'nebula_violet')), u, v)
            img += s[..., :3] * (s[..., 3] * ok)[..., None] * _col(nb, 'tint', '#ffffff') * nb.get('alpha', 0.5) * star_a
        rng = np.random.default_rng(st.get('seed', 1))
        n = int(st.get('count', 4000) * 0.35)
        z = rng.uniform(-1, 1, n)
        ph = rng.uniform(0, TAU, n)
        rr = np.sqrt(1 - z * z)
        sd = (sky_rot @ np.stack([rr * np.cos(ph), z, rr * np.sin(ph)])).T
        m = rng.uniform(0, 1, n)
        k = sd @ f
        vis = k > 0.2
        px = ((sd[vis] @ right) / k[vis] / (th * W / H) + 1) / 2 * W
        py = (1 - (sd[vis] @ up) / k[vis] / th) / 2 * H
        b = (0.35 + 0.65 * m[vis] ** 2) * star_a
        okp = (px >= 0) & (px < W) & (py >= 0) & (py < H)
        img[py[okp].astype(int), px[okp].astype(int)] += b[okp, None] * np.array([1, 0.97, 0.92], F32)
    # sun
    su = profile.get('sun', {})
    sun_clear = float(np.clip((sun[1] + 0.3) / 0.3, 0, 1)) if g else 1.0
    if not (g and sun[1] < -0.35):
        if g and set_f > 0.01:
            u, v, ok = _billboard_uv(d, sun, g.get('sunset_size', 30) * 0.9)
            s = sample(tex('sun_flare'), u, v)
            img += s[..., :3] * (s[..., 3] * ok)[..., None] * _col(g, 'sunset_glow', '#000000') * 0.75 * set_f * sun_clear
        scol = _col(su, 'color', '#fff6e8')
        for half, a in ((su.get('glow', 30) / 2, su.get('glow_alpha', 0.6)), (su.get('size', 6) / 2, 1.0)):
            u, v, ok = _billboard_uv(d, sun, half)
            s = sample(tex('sun_glow'), u, v)
            img += s[..., :3] * (s[..., 3] * ok)[..., None] * scol * a * sun_clear
    # bodies: below first, then small to large
    bodies = sorted(profile.get('bodies', []), key=lambda b: (0 if b.get('anchor') == 'below' else 1, b.get('size', 10)))
    for b in bodies:
        alpha = 1.0
        if b.get('night_only', 0) > 0:
            alpha = float(np.clip(1.2 - daylight * 1.4, 0, 1))
        if alpha < 0.01:
            continue
        bd = body_dir(b, sky_rot, ticks)
        C = bd * 100.0
        R = 100.0 * math.sin(math.radians(min(b.get('size', 10), 160) / 2))
        spin = 0.0 if not b.get('spin_period', 0) else TAU * ticks / b['spin_period']
        brot = rz(math.radians(b.get('axial_tilt', 0))) @ ry(spin)
        tint = _col(b, 'tint', '#ffffff')
        amb = b.get('ambient', 0.03)
        rings = b.get('rings')

        def ring_layer(behind):
            r = rings
            q = rz(math.radians(b.get('axial_tilt', 0))) @ rx(math.radians(r.get('tilt', 20)))
            nrm = q @ np.array([0, 1, 0], F32)
            dn = _dot(d, nrm)
            tt = float(C @ nrm) / np.where(np.abs(dn) < 1e-5, 1e-5, dn)
            P = d * tt[..., None]
            rr = np.linalg.norm(P - C, axis=-1) / R
            inner, outer = r.get('inner', 1.3), r.get('outer', 2.3)
            ok = (tt > 0) & (rr >= inner) & (rr <= outer) & ((np.linalg.norm(P, axis=-1) > 100.0) == behind)
            s = sample(tex(r.get('texture', 'rings')), (rr - inner) / (outer - inner), np.full_like(rr, 0.5))
            lit = 0.35 + 0.65 * float(np.clip(abs(float(sun @ bd)) * 0.5 + 0.5, 0, 1))
            a = s[..., 3] * ok * alpha * r.get('alpha', 0.9)
            colr = s[..., :3] * _col(r, 'tint', '#ffffff') * lit
            return colr, a

        if rings:
            colr, a = ring_layer(True)
            img = img + (colr - img) * a[..., None]
        dc = _dot(d, C)
        disc = dc * dc - (float(C @ C) - R * R)
        hit = (disc >= 0) & (dc > 0)
        tt = dc - np.sqrt(np.maximum(disc, 0))
        nrm = (d * tt[..., None] - C) / R
        nb = nrm @ brot          # = brot^T n
        u = 0.5 + np.arctan2(nb[..., 2], nb[..., 0]) / TAU
        v = 0.5 - np.arcsin(np.clip(nb[..., 1], -1, 1)) / math.pi
        s = sample(tex(b.get('texture', 'moon_surface')), u, v)
        light = amb + (1 - amb) * _smooth(-0.14, 0.24, _dot(nrm, sun))
        colb = s[..., :3] * tint * light[..., None]
        a = s[..., 3] * hit * alpha
        img = img + (colb - img) * a[..., None]
        if b.get('atmosphere'):
            Rs = R * 1.035
            disc2 = dc * dc - (float(C @ C) - Rs * Rs)
            hit2 = (disc2 >= 0) & (dc > 0)
            t2 = dc - np.sqrt(np.maximum(disc2, 0))
            P2 = d * t2[..., None]
            n2 = (P2 - C) / Rs
            facing = -np.sum(n2 * d, axis=-1)
            fres = 1 - clamp01(facing)
            l2 = _smooth(-0.14, 0.24, _dot(n2, sun))
            fwd = max(0.0, float(bd @ sun)) ** 6
            st_ = b.get('atmosphere_strength', 1.0) * alpha
            aa = st_ * (fres ** 3 * (0.15 + 0.85 * l2) * 0.95 + 0.07 * l2)
            ring = st_ * fwd * fres ** 5 * 1.6
            ac = _col(b, 'atmosphere', '#ffffff')
            add = ac * aa[..., None] + np.array([1.0, 0.45, 0.25], F32) * ring[..., None]
            img += np.minimum(add, 1) * hit2[..., None]
        if rings:
            colr, a = ring_layer(False)
            img = img + (colr - img) * a[..., None]
    if g and g.get('clouds'):
        c = g['clouds']
        a0 = c.get('alpha', 0.4) * (0.25 + 0.75 * daylight)
        y = d[..., 1]
        kk = c.get('scale', 1.5) / (y + 0.22)
        u = d[..., 0] * kk * 0.25
        v = d[..., 2] * kk * 0.25
        s = sample(tex(c.get('texture', 'mars_cirrus')), u, v, wrap_v=True)
        light = 0.3 + 0.7 * daylight
        tint = _col(c, 'tint', '#ffffff') * (1 - set_f * 0.35) + _col(g, 'sunset_glow', '#000000') * set_f * 0.35
        a = s[..., 3] * a0 * _smooth(5, 22, elev) * (y > 0)
        img = img + (s[..., :3] * tint * light - img) * a[..., None]
    if ground is not None:
        gc = hexrgb(ground[0].lstrip('#'))
        gh = hexrgb(ground[1].lstrip('#')) if len(ground) > 1 else gc
        below = elev < -1.5
        k = clamp01(-elev / 25)[..., None]
        img = np.where(below[..., None], gh + (gc - gh) * k, img)
    return clamp01(img)


# ===================================================================================================== contact sheet
def globe_px(texname, size, lon0=0.0, tilt=12.0, light=(-0.7, 0.45, 0.55), rings=None, scale=1.0, ambient=0.06, pitch=0.0):
    """A body as the game draws it, viewed head-on: nearest-sampled texture, smooth terminator, optional rings."""
    X, Y = _grid2(size, size)
    d = np.zeros((size, size, 3), F32)
    d[..., 0] = (X * 2 - 1) * 0.02
    d[..., 1] = (1 - Y * 2) * 0.02
    d[..., 2] = -1
    d /= np.linalg.norm(d, axis=-1, keepdims=True)
    # a body of angular size ~2.29 degrees fills the frame (divided by scale)
    body = {'texture': texname, 'size': 2.29 * scale, 'axial_tilt': tilt, 'ambient': ambient, 'pitch': pitch}
    if rings is not None:
        body['rings'] = rings
    L = np.array(light, F32)
    L /= np.linalg.norm(L)
    return _render_body_direct(body, d, L, lon0)


def _render_body_direct(b, d, L, lon0):
    size = d.shape[0]
    C = np.array([0, 0, -100.0], F32)
    R = 100.0 * math.sin(math.radians(b['size'] / 2))
    brot = rx(math.radians(b.get('pitch', 0))) @ rz(math.radians(b.get('axial_tilt', 0))) @ ry(math.radians(lon0))
    img = np.full((size, size, 3), np.array([10, 12, 18], F32) / 255)
    sunv = L                                         # light in camera space (+z points back at the camera)
    rings = b.get('rings')

    def ring_layer(behind):
        q = rz(math.radians(b.get('axial_tilt', 0))) @ rx(math.radians(rings.get('tilt', 20)))
        nrm = q @ np.array([0, 1, 0], F32)
        dn = _dot(d, nrm)
        tt = float(C @ nrm) / np.where(np.abs(dn) < 1e-5, 1e-5, dn)
        P = d * tt[..., None]
        rr = np.linalg.norm(P - C, axis=-1) / R
        inner, outer = rings.get('inner', 1.3), rings.get('outer', 2.3)
        ok = (tt > 0) & (rr >= inner) & (rr <= outer) & ((np.linalg.norm(P, axis=-1) > 100.0) == behind)
        s = sample(tex(rings['texture']), (rr - inner) / (outer - inner), np.full_like(rr, 0.5))
        return s[..., :3], s[..., 3] * ok * rings.get('alpha', 0.9)

    if rings:
        c, a = ring_layer(True)
        img = img + (c - img) * a[..., None]
    dc = _dot(d, C)
    disc = dc * dc - (float(C @ C) - R * R)
    hit = disc >= 0
    tt = dc - np.sqrt(np.maximum(disc, 0))
    nrm = (d * tt[..., None] - C) / R
    nb = nrm @ brot
    u = 0.5 + np.arctan2(nb[..., 2], nb[..., 0]) / TAU
    v = 0.5 - np.arcsin(np.clip(nb[..., 1], -1, 1)) / math.pi
    s = sample(tex(b['texture']), u, v)
    amb = b.get('ambient', 0.03)
    light = amb + (1 - amb) * _smooth(-0.14, 0.24, _dot(nrm, sunv))
    a = s[..., 3] * hit
    img = img + (s[..., :3] * light[..., None] - img) * a[..., None]
    if rings:
        c, a = ring_layer(False)
        img = img + (c - img) * a[..., None]
    return clamp01(img)


VIEWS = {   # profile -> [(azimuth, elevation, time of day, caption), ...] and a ground colour for surface skies
    'mercury': ([(90, 30, 0.88, 'morning: the huge white-hot Sun'), ('venus', 0, 0.36, 'night: Venus and Earth as stars'),
                 (270, 8, 0.24, 'sunset: the Sun on the horizon')],
                ('#2b2826', '#4a443f')),
    'venus': ([(90, 18, 0.1, 'day under the overcast'), (270, 12, 0.24, 'dusk'), (0, 15, 0.5, 'night glow')],
              ('#3a1c10', '#5a2c18')),
    'asteroid_belt': ([('boulder', 0, 0.1, 'a big rock drifting past'), ('jupiter', 0, 0.3, 'Jupiter, a small banded disc'),
                       ('rock_a', 0, 0.1, 'tumbling rocks')], ('#141210', '#2a2420')),
    'jupiter_orbit': ([(0, -20, 0.1, 'Jupiter below (day side)'), (330, -30, 0.32, 'terminator'),
                       (0, 30, 0.1, 'up: moons and nebulae')], None),
    'europa': ([(200, 50, 0.45, 'night: a full Jupiter lights the ice'), (200, 50, 0.22, 'afternoon: half lit'),
                (200, 50, 0.05, 'noon: a thin crescent beside the Sun')],
               ('#d9cbb4', '#f0e6d2')),
    'saturn_orbit': ([(0, -25, 0.12, 'Saturn and its rings below'), (0, -10, 0.35, 'rings in the night'),
                      (140, 20, 0.12, 'Titan')], None),
    'titan': ([(160, 30, 0.08, 'amber day, ghost of Saturn'), (270, 10, 0.2, 'late afternoon: the Sun a smudge'),
               (160, 30, 0.45, 'night')], ('#4a2a14', '#6a3e1c')),
    'enceladus': ([(180, 35, 0.1, 'Saturn and rings overhead'), (180, 35, 0.35, 'Saturn at night')],
                  ('#dfeaf5', '#ffffff')),
}

GLOBES = [('px_jupiter', 'Jupiter', None), ('px_saturn', 'Saturn + rings', 'ring'), ('px_mercury', 'Mercury', None),
          ('px_venus', 'Venus cloud tops', None), ('px_europa', 'Europa', None), ('px_io', 'Io', None),
          ('px_ganymede', 'Ganymede', None), ('px_titan', 'Titan', None), ('px_enceladus', 'Enceladus', None),
          ('px_asteroid', 'Asteroid', None), ('px_asteroid_metal', 'Metal asteroid', None),
          ('px_saturn_haze', 'Saturn through haze', None), ('px_enceladus', 'Enceladus: south pole, tiger stripes', 'south'),
          ('px_jupiter_close', 'Jupiter, close map (2048x1024)', None)]


def build_contact_sheet():
    W = 1720
    bgc = (10, 12, 18)
    sheet = Image.new('RGB', (W, 9000), bgc)
    dr = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.load_default(size=15)
        big = ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    dr.text((20, 14), 'Starhaven Stage 4 sky  -  pixel-art bodies (px_*, nearest filtered)  -  '
                      'tools/art/generate_sky_textures_stage4.py', fill=(230, 235, 245), font=big)

    def paste(arr, xy, alpha=None, bg=bgc):
        if alpha is not None:
            a = clamp01(alpha)[..., None]
            arr = arr * a + (np.asarray(bg, F32) / 255) * (1 - a)
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    def label(xy, text):
        dr.text(xy, text, fill=(200, 210, 225), font=font)

    def flat(name, xy, scale, bg=bgc):
        im = Image.open(os.path.join(OUT_DIR, name + '.png')).convert('RGBA')
        w, h = im.size
        big_im = im.resize((int(w * scale), int(h * scale)), Image.NEAREST)
        arr = np.asarray(big_im, F32) / 255
        paste(arr[..., :3], xy, arr[..., 3], bg)
        label((xy[0], xy[1] - 19), f'{name}.png  {w}x{h}')
        return big_im.size

    y = 70
    # maps, two per row, 1.5x (256-wide maps 2x)
    maps = ['px_jupiter', 'px_saturn', 'px_mercury', 'px_venus', 'px_europa', 'px_io', 'px_ganymede', 'px_enceladus',
            'px_titan', 'px_asteroid', 'px_asteroid_metal', 'px_saturn_haze']
    x = 20
    rowh = 0
    for m in maps:
        w = Image.open(os.path.join(OUT_DIR, m + '.png')).size[0]
        sc = 1.0 if w >= 512 else (2.0 if w >= 256 else 3.0)
        if x + int(w * sc) > W - 20:
            x = 20
            y += rowh + 34
            rowh = 0
        sz = flat(m, (x, y), sc, bg=(70, 70, 80) if m == 'px_saturn_haze' else bgc)
        x += sz[0] + 24
        rowh = max(rowh, sz[1])
    y += rowh + 34
    flat('px_saturn_rings', (20, y), (W - 40) / 128, bg=(40, 44, 60))
    y += 8 * (W - 40) // 128 + 34
    flat('px_venus_cirrus', (20, y), 1.0, bg=(200, 140, 70))
    label((300, y + 4), 'px_venus_cirrus tiles in x and y (shown over an amber sky); used by venus.json and titan.json')
    y += 256 + 40
    # globes
    label((20, y - 19), 'Pixel globes as the renderer draws them (nearest texels, smooth terminator, top-left sun)')
    gx = 20
    for name, cap, rings in GLOBES:
        size = 260
        rg = {'texture': 'px_saturn_rings', 'inner': 1.24, 'outer': 2.33, 'tilt': 20, 'alpha': 0.95} if rings == 'ring' else None
        tilt = 18 if rg else (0 if rings == 'south' else 8)
        img = globe_px(name, size, lon0=200, tilt=tilt, rings=rg, scale=0.42 if rg else 0.98,
                       pitch=-120 if rings == 'south' else 0)
        if gx + size > W - 20:
            gx = 20
            y += size + 34
        paste(img, (gx, y))
        label((gx, y + size + 2), cap)
        gx += size + 20
    y += 260 + 50
    # skies
    dr.text((20, y), 'Mock sky views from skies/*.json (re-implementation of CelestialRenderer; ground = flat colour)',
            fill=(230, 235, 245), font=big)
    y += 40
    vw, vh = 560, 315
    for name in STAGE4_SKIES:
        prof = json.load(open(os.path.join(SKY_DIR, name + '.json')))
        views, ground = VIEWS[name]
        x = 20
        for az, el, tod, cap in views:
            img = render_sky(prof, az, el, tod, size=(vw, vh), ground=None if ground is None else ground)
            paste(img, (x, y))
            label((x, y + vh + 2), f'{name}: {cap}')
            x += vw + 20
        y += vh + 34
    sheet = sheet.crop((0, 0, W, y + 10))
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky_stage4.png'), optimize=True)
    print('contact sheet: docs/art/contact_sheet_sky_stage4.png')


# ===================================================================================================== profile check
# every key SkyProfile.parse reads (unknown keys are silently ignored in game, so a typo would just vanish)
KEYS = {
    'top': {'_comment', 'gradient', 'stars', 'galaxy', 'nebulae', 'sun', 'bodies', 'meteors', 'aurora', 'season_tilt',
            'storm_color'},
    'gradient': {'day_zenith', 'day_horizon', 'night_zenith', 'night_horizon', 'sunset_glow', 'sunset_size',
                 'sunset_horizon', 'haze_height', 'clouds'},
    'clouds': {'texture', 'alpha', 'tint', 'speed', 'scale'},
    'stars': {'count', 'brightness', 'day_visibility', 'size', 'twinkle', 'seed'},
    'galaxy': {'texture', 'alpha', 'width', 'arc', 'tilt', 'yaw', 'tint'},
    'nebula': {'texture', 'azimuth', 'elevation', 'size', 'roll', 'alpha', 'tint'},
    'sun': {'size', 'color', 'glow', 'glow_alpha'},
    'body': {'name', 'texture', 'clouds', 'night', 'anchor', 'azimuth', 'elevation', 'size', 'period', 'phase',
             'path_tilt', 'spin_period', 'axial_tilt', 'cloud_spin', 'atmosphere', 'atmosphere_strength', 'tint',
             'ambient', 'rings', 'night_only'},
    'rings': {'texture', 'inner', 'outer', 'tilt', 'tint', 'alpha'},
    'meteors': {'per_minute', 'shower_every_days', 'shower_factor', 'color'},
    'aurora': {'chance', 'alpha', 'azimuth', 'spread', 'height', 'tint', 'period_days'},
}
COLOUR_KEYS = {'day_zenith', 'day_horizon', 'night_zenith', 'night_horizon', 'sunset_glow', 'sunset_horizon', 'tint',
               'color', 'atmosphere', 'storm_color'}


def validate_profiles(names):
    """Parse each profile the way SkyProfile.parse does and fail loudly on unknown keys, bad colours, missing
    textures, zero orbit periods or a star count of 0 (an empty star buffer must never be drawn)."""
    errors = []

    def check(obj, kind, where):
        for k, v in obj.items():
            if k not in KEYS[kind]:
                errors.append(f'{where}: unknown key "{k}"')
            if k in COLOUR_KEYS and isinstance(v, str):
                if not (v.startswith('#') and len(v) == 7 and all(c in '0123456789abcdefABCDEF' for c in v[1:])):
                    errors.append(f'{where}.{k}: bad colour {v}')
            if k in ('texture', 'clouds', 'night') and isinstance(v, str) and ':' not in v:
                if not os.path.exists(os.path.join(OUT_DIR, v + '.png')):
                    errors.append(f'{where}.{k}: missing texture {v}.png')

    for name in names:
        prof = json.load(open(os.path.join(SKY_DIR, name + '.json')))
        check(prof, 'top', name)
        for k in ('gradient', 'stars', 'galaxy', 'sun', 'meteors', 'aurora'):
            if k in prof:
                check(prof[k], k, f'{name}.{k}')
        if 'clouds' in prof.get('gradient', {}):
            check(prof['gradient']['clouds'], 'clouds', f'{name}.gradient.clouds')
        if prof.get('stars', {}).get('count', 4000) < 1:
            errors.append(f'{name}.stars.count must be >= 1 (use brightness 0 for no stars)')
        for i, n in enumerate(prof.get('nebulae', [])):
            check(n, 'nebula', f'{name}.nebulae[{i}]')
        for b in prof.get('bodies', []):
            w = f"{name}.bodies[{b.get('name')}]"
            check(b, 'body', w)
            if b.get('anchor', 'local') not in ('local', 'sky', 'orbit', 'below'):
                errors.append(f"{w}: unknown anchor {b.get('anchor')}")
            if b.get('anchor') == 'orbit' and b.get('period', 24000) == 0:
                errors.append(f'{w}: orbit period 0')
            if 'rings' in b:
                check(b['rings'], 'rings', w + '.rings')
    if errors:
        raise SystemExit('sky profile errors:\n  ' + '\n  '.join(errors))
    print(f'{len(names)} sky profiles OK')


# ===================================================================================================== main
def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    if 'sheet' not in args:
        gen_jupiter()
        gen_jupiter(2048, 'px_jupiter_close.png')
        gen_saturn()
        gen_saturn_rings()
        gen_mercury()
        gen_asteroid('px_asteroid.png', AST, 1201)
        gen_asteroid('px_asteroid_metal.png', AST_M, 1202, metal=True)
        gen_venus()
        gen_venus_cirrus()
        gen_europa()
        gen_io()
        gen_ganymede()
        gen_titan()
        gen_enceladus()
    if all(os.path.exists(os.path.join(SKY_DIR, n + '.json')) for n in STAGE4_SKIES):
        validate_profiles(STAGE4_SKIES)
        build_contact_sheet()
    else:
        print('(skies missing: contact sheet skipped)')


if __name__ == '__main__':
    main(sys.argv[1:])
