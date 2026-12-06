#!/usr/bin/env python3
"""Starhaven sky textures: planets, moons, rings, galaxy, nebulae, sun and sky sprites, all generated in code.

Run:  python3 tools/art/generate_sky_textures.py            (everything, ~1.5 minutes on 4 cores)
      python3 tools/art/generate_sky_textures.py earth mars  (only some job groups, then the contact sheet)
Job groups (run in parallel processes): earth (surface + night lights), clouds, mars, moon, cirrus, smallmoons,
giants (gas/ice giant + rings), deep (galaxy band + nebulae), sprites (sun, rim, aurora, star, shooting star).

Writes PNGs into src/main/resources/assets/starhaven/textures/environment/sky/ and a review sheet
docs/art/contact_sheet_sky.png (every texture on a dark background, planets also rendered as lit globes).

These are not 16x16 block art: the celestial textures are painted with procedural noise (fBm, ridged noise, domain
warping, vortex warps, stamped craters), but every feature is placed or shaped deliberately (continent skeletons,
canyon and volcano positions, band tables, storms) and coloured through curated ramps. All output is deterministic.

Sizes: Earth (surface/clouds/night), Moon and Mars are 2048x1024 (a planet can fill half the screen); the giants
1024x512; Phobos/Deimos 256x128; mars_cirrus.png is 1024x1024 and tiles in x and y (periodic lattice noise in
diagonal coordinates); every glow sprite fades to exactly 0 alpha at its border.

Equirectangular maps (planets/moons): u = longitude 0..1 (seamless at the left/right edge), v = latitude from the north
pole (top) to the south pole (bottom). All noise for them is sampled on the 3-D unit sphere at
(cos lat cos lon, sin lat, cos lat sin lon), so there is no seam and no pinching at the poles.
"""
import external_guard  # noqa: F401  (skips files owned by external assets: art_src/external_assets.json)
import math
import os
import sys
import time

import numpy as np
from PIL import Image, ImageDraw, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
OUT_DIR = os.path.join(ROOT, 'src/main/resources/assets/starhaven/textures/environment/sky')
DOC_DIR = os.path.join(ROOT, 'docs/art')

F32 = np.float32
TAU = 2.0 * math.pi
HALF_PI = 0.5 * math.pi
HI_RES = (2048, 1024)   # hero maps (Earth, its clouds and lights, Moon, Mars): a planet can fill half the screen


# ===================================================================================================== maths helpers
def clamp01(a):
    return np.clip(a, 0.0, 1.0)


def smoothstep(e0, e1, x):
    """Hermite step from e0 to e1 (e0 > e1 gives a falling step)."""
    t = clamp01((x - e0) / (e1 - e0))
    return t * t * (3.0 - 2.0 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def hexrgb(h):
    return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)], F32) / 255.0


def ramp(t, stops):
    """Piecewise-linear colour ramp; stops = [(position, 'rrggbb'), ...] by increasing position -> t.shape + (3,)."""
    pos = np.array([s[0] for s in stops], np.float64)
    cols = np.stack([hexrgb(s[1]) for s in stops])
    out = np.empty(np.shape(t) + (3,), F32)
    for c in range(3):
        out[..., c] = np.interp(t, pos, cols[:, c])
    return out


def mix(a, b, t):
    """Blend colour images a, b (..., 3) by a scalar field t (...)."""
    t = np.asarray(t, F32)[..., None]
    return a + (b - a) * t


def standardize(a):
    a = a - a.mean()
    return (a / (a.std() + 1e-9)).astype(F32)


# ===================================================================================================== Perlin noise
_GRAD = np.array([[1, 1, 0], [-1, 1, 0], [1, -1, 0], [-1, -1, 0], [1, 0, 1], [-1, 0, 1], [1, 0, -1], [-1, 0, -1],
                  [0, 1, 1], [0, -1, 1], [0, 1, -1], [0, -1, -1], [1, 1, 0], [-1, 1, 0], [0, -1, 1], [0, -1, -1]], F32)
_GX, _GY, _GZ = _GRAD[:, 0].copy(), _GRAD[:, 1].copy(), _GRAD[:, 2].copy()


class Perlin:
    """Classic 3-D gradient noise (Ken Perlin's improved noise) with a seeded permutation, vectorised over numpy."""

    def __init__(self, seed):
        perm = np.random.default_rng(seed).permutation(256).astype(np.int32)
        self.perm = np.concatenate([perm, perm])

    def __call__(self, x, y, z):
        P = self.perm
        xf0, yf0, zf0 = np.floor(x), np.floor(y), np.floor(z)
        xf, yf, zf = (x - xf0).astype(F32), (y - yf0).astype(F32), (z - zf0).astype(F32)
        xi, yi, zi = xf0.astype(np.int64) & 255, yf0.astype(np.int64) & 255, zf0.astype(np.int64) & 255
        u = xf * xf * xf * (xf * (xf * 6 - 15) + 10)
        v = yf * yf * yf * (yf * (yf * 6 - 15) + 10)
        w = zf * zf * zf * (zf * (zf * 6 - 15) + 10)
        a = P[xi] + yi
        aa, ab = P[a] + zi, P[a + 1] + zi
        b = P[xi + 1] + yi
        ba, bb = P[b] + zi, P[b + 1] + zi

        def g(h, dx, dy, dz):
            h = P[h] & 15
            return _GX[h] * dx + _GY[h] * dy + _GZ[h] * dz

        x1, y1, z1 = xf - 1, yf - 1, zf - 1
        l1 = lerp(g(aa, xf, yf, zf), g(ba, x1, yf, zf), u)
        l2 = lerp(g(ab, xf, y1, zf), g(bb, x1, y1, zf), u)
        l3 = lerp(g(aa + 1, xf, yf, z1), g(ba + 1, x1, yf, z1), u)
        l4 = lerp(g(ab + 1, xf, y1, z1), g(bb + 1, x1, y1, z1), u)
        return lerp(lerp(l1, l2, v), lerp(l3, l4, v), w).astype(F32)


def _octave_frames(seed, octaves):
    """A random rotation + offset per octave, so octaves never share lattice axes (no grid artefacts)."""
    rng = np.random.default_rng(seed * 7919 + 17)
    frames = []
    for _ in range(octaves):
        q, r = np.linalg.qr(rng.normal(size=(3, 3)))
        q = q * np.sign(np.diag(r))
        frames.append((q.astype(F32), rng.uniform(-100, 100, 3).astype(F32)))
    return frames


def _transform(p, frame, freq):
    rot, off = frame
    return [(rot[i, 0] * p[0] + rot[i, 1] * p[1] + rot[i, 2] * p[2]) * freq + off[i] for i in range(3)]


# ----------------------------------------------------------------------- multi-resolution octave evaluation
# Low-frequency octaves are smooth, so on big 2-D grids they are evaluated on a 2x/4x/8x coarser copy of the sample
# coordinates and upsampled bilinearly. Rotations are linear, so block-averaging the coordinates commutes with the
# per-octave transform. Grids whose coordinates wrap left/right (equirectangular maps) are upsampled with wrapping.
def _down2(a):
    return 0.25 * (a[0::2, 0::2] + a[1::2, 0::2] + a[0::2, 1::2] + a[1::2, 1::2])


def _up2(a, wrap):
    """Double a 2-D array with bilinear interpolation consistent with _down2 (block centres)."""
    if wrap:
        lf, rt = np.roll(a, 1, 1), np.roll(a, -1, 1)
    else:
        lf = np.concatenate([a[:, :1], a[:, :-1]], 1)
        rt = np.concatenate([a[:, 1:], a[:, -1:]], 1)
    h, w = a.shape
    x = np.empty((h, 2 * w), F32)
    x[:, 0::2] = 0.75 * a + 0.25 * lf
    x[:, 1::2] = 0.75 * a + 0.25 * rt
    up = np.concatenate([x[:1], x[:-1]], 0)
    dn = np.concatenate([x[1:], x[-1:]], 0)
    y = np.empty((2 * h, 2 * w), F32)
    y[0::2] = 0.75 * x + 0.25 * up
    y[1::2] = 0.75 * x + 0.25 * dn
    return y


class _Grid:
    """Per-call cache: coordinate step per texel, wrap detection and block-averaged coordinates per level."""

    def __init__(self, p):
        self.levels = {0: p}
        self.ok = np.ndim(p[0]) == 2 and p[0].shape[0] % 8 == 0 and p[0].shape[1] % 8 == 0 and p[0].size >= 1 << 16
        if not self.ok:
            return
        dx = np.sqrt(sum((c[::4, 1:] - c[::4, :-1]) ** 2 for c in p))
        dy = np.sqrt(sum((c[1:, ::4] - c[:-1, ::4]) ** 2 for c in p))
        # typical (not worst-case) texel step: strongly warped spots (vortex cores) may alias slightly, but one
        # extreme swirl must not strip the fine octaves from the whole map
        self.step = float(max(np.percentile(dx, 70), np.percentile(dy, 70))) + 1e-9
        edge = np.sqrt(sum((c[:, 0] - c[:, -1]) ** 2 for c in p))
        self.wrap = bool(np.percentile(edge, 99) < 3 * self.step)

    def coords(self, level):
        if level not in self.levels:
            self.levels[level] = [_down2(c) for c in self.coords(level - 1)]
        return self.levels[level]

    def level_for(self, freq):
        if not self.ok:
            return 0
        texels_per_period = 1.0 / (freq * self.step)
        return int(max(0, min(3, math.floor(math.log2(max(texels_per_period / 8.0, 1e-9))))))

    def visible(self, freq):
        """Fade for octaves near the texel size; 0 means the octave would only alias, so it is skipped."""
        if not self.ok:
            return 1.0
        tpp = 1.0 / (freq * self.step)
        return float(np.clip((tpp - 2.0) / 2.0, 0.0, 1.0))

    def eval(self, noise, frame, freq):
        lv = self.level_for(freq)
        n = noise(*_transform(self.coords(lv), frame, freq))
        for _ in range(lv):
            n = _up2(n, self.wrap)
        return n


def fbm(p, freq, octaves, seed, gain=0.5, lacunarity=2.0, norm=True):
    """Fractal Brownian motion of Perlin noise at points p = (x, y, z) arrays. norm=True -> zero mean, unit std."""
    noise, grid = Perlin(seed), _Grid(p)
    total = np.zeros(np.shape(p[0]), F32)
    amp, f = 1.0, freq
    for frame in _octave_frames(seed, octaves):
        vis = grid.visible(f)
        if vis <= 0:
            break
        total += amp * vis * grid.eval(noise, frame, f)
        amp *= gain
        f *= lacunarity
    return standardize(total) if norm else total


def ridged(p, freq, octaves, seed, gain=0.5, lacunarity=2.0, sharp=2.0):
    """Musgrave-style ridged multifractal in [0, ~1]: sharp creases where the noise crosses zero."""
    noise, grid = Perlin(seed), _Grid(p)
    total = np.zeros(np.shape(p[0]), F32)
    weight = np.ones(np.shape(p[0]), F32)
    amp, f, norm = 1.0, freq, 0.0
    for frame in _octave_frames(seed, octaves):
        if grid.visible(f) <= 0:
            break
        s = (1.0 - np.abs(grid.eval(noise, frame, f) * 1.6)).clip(0, 1) ** sharp
        s = s * weight
        weight = clamp01(s * 1.6)
        total += amp * s
        norm += amp
        amp *= gain
        f *= lacunarity
    return (total / norm).astype(F32)


def vec_fbm(p, freq, octaves, seed, gain=0.5):
    """Three independent fBm fields, used as a 3-D domain-warp vector."""
    return [fbm(p, freq, octaves, seed + 101 * i, gain) for i in range(3)]


def warp(p, amount, freq, octaves, seed, renorm=True):
    d = vec_fbm(p, freq, octaves, seed)
    q = [p[i] + amount * d[i] for i in range(3)]
    if renorm:
        n = np.sqrt(q[0] ** 2 + q[1] ** 2 + q[2] ** 2)
        q = [c / n for c in q]
    return q


# ===================================================================================================== sphere grid
def unit(lat_deg, lon_deg):
    la, lo = math.radians(lat_deg), math.radians(lon_deg)
    return np.array([math.cos(la) * math.cos(lo), math.sin(la), math.cos(la) * math.sin(lo)], F32)


class Sphere:
    """Equirectangular grid of w x h texels with per-texel longitude, latitude and unit vector p = (x, y, z)."""

    def __init__(self, w, h):
        self.w, self.h = w, h
        lon = ((np.arange(w) + 0.5) / w * TAU).astype(F32)
        lat = (HALF_PI - (np.arange(h) + 0.5) / h * math.pi).astype(F32)
        self.lon, self.lat = np.meshgrid(lon, lat)
        self.lat_row = lat
        cl = np.cos(self.lat)
        self.p = [cl * np.cos(self.lon), np.sin(self.lat), cl * np.sin(self.lon)]
        self.coslat = cl
        self.dpix = math.pi / h  # angular size of a texel (at the equator)

    def dist(self, c):
        """Angular distance (radians) of every texel to the unit vector c."""
        d = self.p[0] * c[0] + self.p[1] * c[1] + self.p[2] * c[2]
        return np.arccos(np.clip(d, -1, 1))

    def stretched(self, k):
        """Sphere points with latitude compressed by k: noise sampled here makes features elongated east-west."""
        return [self.p[0], self.p[1] * k, self.p[2]]

    def patch(self, c_lat, c_lon, ext):
        """Rows/cols (cols wrap) covering the spherical cap of angular radius ext around (c_lat, c_lon) radians."""
        h, w = self.h, self.w
        y0 = max(0, int(math.floor((HALF_PI - (c_lat + ext)) / math.pi * h)) - 1)
        y1 = min(h - 1, int(math.ceil((HALF_PI - (c_lat - ext)) / math.pi * h)) + 1)
        rows = np.arange(y0, y1 + 1)
        s, cl = math.sin(min(ext, HALF_PI)), math.cos(c_lat)
        if c_lat + ext >= HALF_PI or c_lat - ext <= -HALF_PI or s >= cl * 0.999:
            cols = np.arange(w)
        else:
            dlon = math.asin(s / cl) * 1.05 + 2 * TAU / w
            x0 = int(math.floor((c_lon - dlon) / TAU * w))
            x1 = int(math.ceil((c_lon + dlon) / TAU * w))
            cols = np.arange(x0, x1 + 1) % w if x1 - x0 + 1 < w else np.arange(w)
        return rows, cols

    def local(self, rows, cols, c_lat, c_lon):
        """Angular distance and azimuth (from east, counter-clockwise) of patch texels around a centre."""
        P = [a[rows[:, None], cols[None, :]] for a in self.p]
        c = unit(math.degrees(c_lat), math.degrees(c_lon))
        e = np.array([-math.sin(c_lon), 0.0, math.cos(c_lon)], F32)
        n = np.array([-math.sin(c_lat) * math.cos(c_lon), math.cos(c_lat), -math.sin(c_lat) * math.sin(c_lon)], F32)
        dot = P[0] * c[0] + P[1] * c[1] + P[2] * c[2]
        d = np.arccos(np.clip(dot, -1, 1))
        az = np.arctan2(P[0] * n[0] + P[1] * n[1] + P[2] * n[2], P[0] * e[0] + P[2] * e[2])
        return d.astype(F32), az.astype(F32)


def random_unit(rng, n, lat_limit_deg=90):
    """n uniformly distributed points on the sphere as (lat, lon) radians, optionally limited in latitude."""
    s = math.sin(math.radians(lat_limit_deg))
    lat = np.arcsin(rng.uniform(-s, s, n))
    lon = rng.uniform(0, TAU, n)
    return lat, lon


def swirl(p, c, radius, angle):
    """Rotate points around axis c by angle * gaussian(distance/radius): a vortex in a domain warp."""
    c = np.asarray(c, F32)
    dot = p[0] * c[0] + p[1] * c[1] + p[2] * c[2]
    d = np.arccos(np.clip(dot, -1, 1))
    th = angle * np.exp(-(d / radius) ** 2)
    ct, st = np.cos(th), np.sin(th)
    cx = [c[1] * p[2] - c[2] * p[1], c[2] * p[0] - c[0] * p[2], c[0] * p[1] - c[1] * p[0]]
    return [p[i] * ct + cx[i] * st + c[i] * dot * (1 - ct) for i in range(3)]


# --------------------------------------------------------------------------------------------- blur and relief
def _box_rows(a, r_rows):
    """Horizontal box blur with a per-row radius, wrapping around in longitude."""
    w = a.shape[1]
    R = int(min(max(1, r_rows.max()), w // 2 - 1))
    pad = np.concatenate([a[:, w - R - 1:], a, a[:, :R]], axis=1)
    c = np.cumsum(pad, axis=1, dtype=np.float64)
    r = np.minimum(r_rows, R).astype(np.int64)[:, None]
    idx = np.arange(w)[None, :]
    s = np.take_along_axis(c, idx + r + R + 1, 1) - np.take_along_axis(c, idx - r + R, 1)
    return (s / (2 * r + 1)).astype(F32)


def _box_cols(a, r):
    if r < 1:
        return a
    pad = np.concatenate([np.repeat(a[:1], r + 1, 0), a, np.repeat(a[-1:], r, 0)], axis=0)
    c = np.cumsum(pad, axis=0, dtype=np.float64)
    return ((c[2 * r + 1:] - c[:-2 * r - 1]) / (2 * r + 1)).astype(F32)


def sphere_blur(sph, a, sigma):
    """Roughly isotropic Gaussian blur on the sphere (sigma in radians): three box passes, wider near the poles."""
    sp = sigma / sph.dpix
    ry = max(0, int(round(sp)))
    rx = np.round(sp / np.maximum(np.cos(sph.lat_row), 0.02)).astype(np.int64)
    for _ in range(3):
        a = _box_rows(a, np.maximum(rx, 0))
        a = _box_cols(a, ry)
    return a


def hillshade(sph, h, light=(-0.55, 0.6, 0.58), relief=1.0):
    """Lambert shading of a height field h (radians of 'height' per radian of distance) lit from the north-west."""
    dl = TAU / sph.w
    dx = (np.roll(h, -1, 1) - np.roll(h, 1, 1)) / (2 * dl * np.maximum(sph.coslat, 0.05))
    hp = np.concatenate([h[:1], h, h[-1:]], 0)
    dy = (hp[:-2] - hp[2:]) / (2 * sph.dpix)
    nx, ny, nz = -dx * relief, -dy * relief, np.ones_like(h)
    n = np.sqrt(nx * nx + ny * ny + 1)
    L = np.array(light, F32) / np.linalg.norm(light)
    flat = L[2]
    return ((nx * L[0] + ny * L[1] + nz * L[2]) / n / flat).astype(F32)  # 1.0 on flat ground


# ===================================================================================================== crater stamping
def stamp_craters(sph, height, albedo, craters, fresh_noise=None, ray_noise=None):
    """Add craters to a height field and an albedo field (both modified in place).

    craters: iterable of dicts with lat, lon (radians), r (angular radius), depth, rim, fresh (0..1, bright ejecta),
    rays (0 or number of rays) and optionally peak (central peak height) and floor (flat-floor fraction).
    """
    for cr in craters:
        R = cr['r']
        ext = R * (26.0 if cr.get('rays') else 3.2)
        rows, cols = sph.patch(cr['lat'], cr['lon'], ext)
        d, az = sph.local(rows, cols, cr['lat'], cr['lon'])
        s = d / R
        depth, rim = cr['depth'], cr['rim']
        fl = cr.get('floor', 0.0)
        # bowl (optionally flat-floored), raised rim, ejecta apron falling off as 1/s^3
        inner = -depth + (depth + rim) * np.maximum(s * s - fl, 0) / (1 - fl)
        outer = rim * (np.exp(-(s - 1) * 5.0) * 0.7 + 0.3 * np.maximum(s, 1) ** -3)
        h = np.where(s < 1, inner, outer)
        if cr.get('peak'):
            h += cr['peak'] * np.exp(-(s / 0.16) ** 2)
        h *= smoothstep(3.2, 2.2, s)
        if cr.get('terrace'):
            h = np.where((s > 0.55) & (s < 1), h + 0.06 * depth * np.sin(s * 40), h)
        height[rows[:, None], cols[None, :]] += h * R
        fresh = cr.get('fresh', 0.0)
        if fresh > 0:
            a = fresh * (0.5 * np.exp(-np.abs(s - 1) * 4.0) + 0.35 * np.exp(-np.maximum(s - 1, 0) * 1.6) * (s > 0.85))
            a *= smoothstep(3.2, 2.0, s)
            if fresh_noise is not None:
                a *= 0.6 + 0.4 * fresh_noise[rows[:, None], cols[None, :]]
            albedo[rows[:, None], cols[None, :]] += a
        nr = cr.get('rays', 0)
        if nr:
            rng = np.random.default_rng(int(cr['lat'] * 1e4) & 0xffff)
            ray = np.zeros_like(s)
            for _ in range(nr):
                a0 = rng.uniform(-math.pi, math.pi)
                length = rng.uniform(5.0, 25.0)
                width = rng.uniform(0.12, 0.45)
                da = np.angle(np.exp(1j * (az - a0)))
                lateral = np.abs(da) * np.maximum(s, 1) / (1 + 0.04 * s)  # rays widen slowly outwards
                ray += rng.uniform(0.4, 1.0) * np.exp(-(lateral / width) ** 2) * smoothstep(length, 1.2, s) * (s > 1.05)
            if ray_noise is not None:
                ray *= clamp01(0.35 + 0.9 * ray_noise[rows[:, None], cols[None, :]])
            albedo[rows[:, None], cols[None, :]] += cr.get('ray_strength', 0.35) * np.clip(ray, 0, 1.3)


def crater_population(rng, n, rmin, rmax, slope=1.9, lat_limit=90):
    """n craters with a power-law size distribution (many small, few large)."""
    lat, lon = random_unit(rng, n, lat_limit)
    u = rng.uniform(0, 1, n)
    r = rmin * (1 - u * (1 - (rmax / rmin) ** (1 - slope))) ** (1 / (1 - slope))
    return lat, lon, r


# ===================================================================================================== output
def save_rgb(name, rgb):
    img = Image.fromarray((clamp01(rgb) * 255 + 0.5).astype(np.uint8), 'RGB')
    img.save(os.path.join(OUT_DIR, name), optimize=True)
    return img


def save_rgba(name, rgb, alpha):
    a = clamp01(alpha)
    arr = np.concatenate([clamp01(rgb), a[..., None]], axis=-1)
    img = Image.fromarray((arr * 255 + 0.5).astype(np.uint8), 'RGBA')
    img.save(os.path.join(OUT_DIR, name), optimize=True)
    return img


def emissive(rgb_light):
    """Turn additive light (any brightness) into straight colour + alpha (alpha = brightness)."""
    a = clamp01(rgb_light.max(axis=-1))
    col = rgb_light / np.maximum(a, 1e-4)[..., None]
    col = np.where(a[..., None] > 1e-4, col, 1.0)
    return clamp01(col), a


# ===================================================================================================== EARTH
# Continent skeletons: (lat, lon, radius) in degrees. Each continent is a few overlapping caps; domain warping and
# fBm then carve bays, peninsulas and offshore islands into the coastline. None of this is Earth's real geography.
CONTINENTS = [
    # Borealis: the great northern continent, with a long western peninsula
    (48, 38, 17), (54, 66, 19), (42, 96, 15), (30, 58, 11), (62, 98, 13), (40, 20, 7), (34, 12, 5),
    # Austrine: the southern continent, a fat triangle tapering south
    (-16, 78, 15), (-30, 92, 12), (-44, 100, 6), (-8, 64, 8),
    # Meridia: long north-south continent with a narrow waist
    (34, 202, 12), (18, 212, 9), (4, 207, 4), (-12, 214, 11), (-30, 206, 9), (-46, 200, 5),
    # Tessaly: compact equatorial land
    (6, 292, 13), (18, 304, 8), (-8, 280, 8), (-18, 296, 5),
    # Isle of Caro: small mid-ocean continent
    (26, 158, 8), (20, 166, 5),
    # southern polar lands (mostly under ice)
    (-78, 150, 13), (-82, 300, 12), (-70, 230, 6),
    # northern polar island
    (78, 250, 8),
]
# Island chains: arcs of small caps (start lat/lon, end lat/lon, count, radius).
ISLAND_ARCS = [
    (2, 122, -16, 172, 14, 2.6),
    (48, 238, 56, 172, 12, 2.2),
    (-36, 140, -50, 168, 8, 2.4),
    (14, 330, 36, 352, 9, 2.4),
    (-22, 240, -34, 268, 7, 2.0),
]


def _arc_points(a_lat, a_lon, b_lat, b_lon, n):
    a, b = unit(a_lat, a_lon), unit(b_lat, b_lon)
    om = math.acos(float(np.clip(a @ b, -1, 1)))
    out = []
    for i in range(n):
        t = i / (n - 1)
        v = (math.sin((1 - t) * om) * a + math.sin(t * om) * b) / math.sin(om)
        out.append((math.degrees(math.asin(v[1])), math.degrees(math.atan2(v[2], v[0]))))
    return out


def _biome_lut(n=96):
    """Colour lookup indexed by (temperature, moisture): painted as regions, then softened for smooth blends."""
    t = np.linspace(0, 1, n)[:, None] * np.ones((1, n))
    m = np.ones((n, 1)) * np.linspace(0, 1, n)[None, :]
    lut = np.zeros((n, n, 3), F32)

    def put(mask, col):
        lut[mask] = hexrgb(col)

    put(t >= 0, '3f7a34')
    put((t < 0.33), '7d7a63')                                          # tundra
    put((t < 0.33) & (m > 0.5), '61705a')
    put((t >= 0.33) & (t < 0.52) & (m >= 0.42), '24482a')              # boreal forest
    put((t >= 0.33) & (t < 0.52) & (m < 0.42), '8d8a5a')               # cold steppe
    put((t >= 0.52) & (t < 0.74) & (m >= 0.58), '2f6b2c')              # temperate forest
    put((t >= 0.52) & (t < 0.74) & (m >= 0.36) & (m < 0.58), '5f9a3c')  # grassland
    put((t >= 0.52) & (t < 0.74) & (m < 0.36), 'b6a462')               # steppe
    put((t >= 0.74) & (m >= 0.6), '17561f')                            # rainforest
    put((t >= 0.74) & (m >= 0.42) & (m < 0.6), '8b9a3e')               # savanna
    put((t >= 0.74) & (m >= 0.3) & (m < 0.42), 'c6a35a')               # dry savanna
    put((t >= 0.74) & (m < 0.3), 'e0b46e')                             # desert
    put((t < 0.14), 'eef3f8')                                          # ice
    img = lut.copy()
    for _ in range(3):
        k = 5
        pad = np.pad(img, ((k, k), (k, k), (0, 0)), mode='edge')
        c = np.cumsum(pad, 0)
        img = (c[2 * k:] - np.concatenate([np.zeros((1, pad.shape[1], 3)), c[:-2 * k - 1]], 0)) / (2 * k + 1)
        pad = img
        c = np.cumsum(pad, 1)
        img = (c[:, 2 * k:] - np.concatenate([np.zeros((pad.shape[0], 1, 3)), c[:, :-2 * k - 1]], 1)) / (2 * k + 1)
    return img.astype(F32)


def _lut_sample(lut, t, m):
    n = lut.shape[0] - 1
    x, y = clamp01(t) * n, clamp01(m) * n
    x0, y0 = np.floor(x).astype(int).clip(0, n - 1), np.floor(y).astype(int).clip(0, n - 1)
    fx, fy = (x - x0)[..., None], (y - y0)[..., None]
    a = lut[x0, y0] * (1 - fy) + lut[x0, y0 + 1] * fy
    b = lut[x0 + 1, y0] * (1 - fy) + lut[x0 + 1, y0 + 1] * fy
    return a * (1 - fx) + b * fx


def gen_earth():
    sph = Sphere(*HI_RES)
    p, lat = sph.p, sph.lat
    alat = np.abs(np.degrees(lat))

    # --- shape: continent skeleton at a warped position, then multi-scale coastline detail
    pw = warp(p, 0.11, 1.4, 4, seed=11)
    caps = list(CONTINENTS)
    for a in ISLAND_ARCS:
        caps += [(la, lo, a[5]) for la, lo in _arc_points(*a[:5])]
    inv = np.ones_like(lat)
    for la, lo, r in caps:
        c = unit(la, lo)
        d = np.arccos(np.clip(pw[0] * c[0] + pw[1] * c[1] + pw[2] * c[2], -1, 1))
        inv *= 1 - np.exp(-(d / math.radians(r * 1.12)) ** 2)
    skel = 1 - inv
    pw2 = warp(pw, 0.05, 4.0, 4, seed=12)
    coast = fbm(pw2, 2.8, 9, seed=13, gain=0.5)
    e = skel - 0.42 + 0.11 * coast
    # scattered small islands in the open ocean
    isl = fbm(pw2, 7.0, 5, seed=14)
    e = np.maximum(e, (isl - 3.0) * 0.08 + 0.015 * coast)
    land = e > 0

    # --- relief: a few long ridged mountain belts inside the continents, foothills around them
    belts = sphere_blur(sph, smoothstep(0.55, 0.85, ridged(pw, 1.5, 2, seed=15, sharp=2.0)), 0.012)
    pm = warp(p, 0.012, 6.0, 3, seed=30, renorm=False)
    crest = ridged(pm, 7.0, 9, seed=16, gain=0.6, sharp=1.6)          # dendritic ridges and valleys
    mount = belts * crest
    inland = smoothstep(0.0, 0.1, e)
    height = np.where(land, inland * (0.03 + 0.1 * belts + 0.75 * mount), 0).astype(F32)
    height = height + 0.04 * fbm(p, 14.0, 5, seed=17) * land

    landf = land.astype(F32)
    near = sphere_blur(sph, landf, 0.008)
    shelf = sphere_blur(sph, landf, 0.05)
    interior = 1 - sphere_blur(sph, 1 - landf, 0.10)

    # --- climate: temperature by latitude and altitude, moisture from ocean proximity and circulation belts
    n1 = fbm(p, 2.0, 6, seed=18)
    n2 = fbm(pw, 2.5, 7, seed=19)
    n3 = fbm(pw2, 9.0, 5, seed=29)
    temp = 1.12 * np.cos(lat) ** 1.35 - 0.06 + 0.06 * n1 - 0.3 * height
    moist = (0.6 + 0.2 * n2 + 0.07 * n3 + 0.25 * (shelf - 0.3) - 0.28 * interior
             - 0.36 * np.exp(-((alat - 24) / 9) ** 2) + 0.3 * np.exp(-(alat / 11) ** 2)
             + 0.12 * np.exp(-((alat - 52) / 10) ** 2))
    lut = _biome_lut()
    land_col = _lut_sample(lut, temp, moist)
    # texture: fine variation, warm dune tints in deserts, darker forest canopy speckle
    fine = fbm(p, 24.0, 5, seed=20)
    desert = smoothstep(0.38, 0.22, moist) * smoothstep(0.62, 0.8, temp)
    dune = mix(land_col, ramp(fbm(pw2, 9, 5, seed=21), [(-2, 'b8692f'), (0, 'd9a35c'), (2, 'f0d39a')]), desert * 0.7)
    land_col = dune * (1 + 0.1 * fine)[..., None]
    # mountains: rock then snow by altitude and temperature
    rock = ramp(fbm(p, 16, 4, seed=22), [(-2, '5a4a3c'), (0, '7a6652'), (2, '9a8774')])
    land_col = mix(land_col, rock, smoothstep(0.08, 0.4, mount) * 0.9)
    snow = smoothstep(0.58, 0.7, mount + 0.4 * (0.5 - temp)) * smoothstep(0.4, 0.7, belts)
    land_col = mix(land_col, np.ones_like(land_col) * hexrgb('eef2f7'), snow)
    shade = hillshade(sph, height * 0.02, relief=1.0)
    land_col = land_col * np.clip(shade, 0.5, 1.4)[..., None]
    # inland lakes (pockets of sea level inside land) read as dark blue water, not as shallows
    beach = smoothstep(0.75, 0.55, near) * smoothstep(0.02, 0.0, e)
    land_col = mix(land_col, np.ones_like(land_col) * hexrgb('d8c890'), beach * 0.3)

    # --- oceans: deep navy, lighter over the shelves, turquoise right at the coasts and around islands
    bank = smoothstep(-0.8, 1.2, fbm(pw, 4.0, 5, seed=28))  # broad shallow banks on some coasts, steep drops on others
    od = clamp01(0.5 * shelf * (0.5 + bank) + near * (0.65 + 0.6 * bank) + 0.05 * fbm(pw2, 5, 5, seed=24))
    deep = 0.04 * fbm(p, 3.0, 6, seed=23)
    ocean = ramp(od + deep, [(-0.1, '0a1940'), (0.08, '0d2559'), (0.22, '123a7c'), (0.4, '19599e'),
                             (0.55, '1f80b4'), (0.7, '24a2bb'), (0.85, '36bcc0'), (1.0, '5ccfc6')])
    lake = smoothstep(0.85, 0.97, near)
    ocean = mix(ocean, np.ones_like(ocean) * hexrgb('1d4f86'), lake)
    rgb = np.where(land[..., None], land_col, ocean)

    # --- polar ice caps (sea and land) with ragged, crisp edges and a fringe of broken pack ice
    edge = fbm(p, 4.5, 7, seed=25)
    reach = (alat - 77) / 3.0 + edge * 0.8
    pack = fbm(p, 16.0, 4, seed=26)
    ice = smoothstep(-0.15, 0.15, reach + 0.25 * pack)
    ice = np.maximum(ice, smoothstep(0.7, 1.0, pack) * smoothstep(-2.2, -0.6, reach) * 0.9)
    ice = np.maximum(ice, smoothstep(0.17, 0.09, temp) * landf)
    ice_h = fbm(p, 10.0, 6, seed=27) * 0.004 + height * 0.02
    ice_shade = hillshade(sph, ice_h, relief=1.0)
    ice_col = ramp(ice_shade, [(0.5, 'a9c3dc'), (0.9, 'dde9f3'), (1.0, 'eef4fa'), (1.3, 'ffffff')])
    rgb = mix(rgb, ice_col, ice)
    save_rgb('earth_surface.png', rgb)
    return dict(sph=sph, land=land, temp=temp, moist=moist, height=height, ice=ice, near=near, e=e)


def gen_earth_clouds():
    sph = Sphere(*HI_RES)
    p, lat = sph.p, sph.lat
    alat = np.abs(np.degrees(lat))
    q = p
    # storm systems: mid-latitude cyclones (counter-clockwise north, clockwise south) and two tight hurricanes
    storms = [(52, 30, 0.2, 2.6), (46, 140, 0.24, 2.4), (58, 250, 0.18, 2.8), (-50, 80, 0.22, -2.6),
              (-56, 200, 0.2, -2.5), (-47, 320, 0.18, -2.8), (40, 300, 0.15, 2.0),
              (17, 175, 0.1, 8.0), (-12, 340, 0.085, -8.0)]
    for la, lo, r, ang in storms:
        q = swirl(q, unit(la, lo), r, ang)
    q = warp(q, 0.08, 2.0, 4, seed=31)
    base = fbm(q, 2.2, 6, seed=32, gain=0.5)
    streak = fbm([q[0], q[1] * 3.0, q[2]], 3.0, 6, seed=33, gain=0.5)
    # circulation bands: wet equator, dry subtropics, cloudy storm tracks, thinner polar air
    band = (0.8 * np.exp(-(alat / 7) ** 2) - 0.8 * np.exp(-((alat - 24) / 8) ** 2)
            + 0.55 * np.exp(-((alat - 55) / 12) ** 2) - 0.35 * smoothstep(70, 88, alat))
    wstreak = np.exp(-((alat - 45) / 16) ** 2)
    field = base * (1 - 0.4 * wstreak) + streak * 0.6 * wstreak + 0.9 * band
    # popcorn convection along the equator
    pop = fbm(q, 9.0, 4, seed=35)
    field += 0.6 * np.exp(-(alat / 9) ** 2) * pop
    # hurricanes: solid central dense overcast, a clear eye
    for la, lo, r, ang in storms[-2:]:
        d = sph.dist(unit(la, lo))
        field += 2.0 * np.exp(-(d / (r * 0.6)) ** 2) - 6.0 * np.exp(-(d / 0.008) ** 2)
    # feathery edges: billowy small-scale noise shifts the threshold so edges break into tufts
    edge = fbm(q, 11.0, 8, seed=34, gain=0.6)
    field = field + 0.3 * edge
    # coverage ~45 % of the sphere's area
    w = sph.coslat
    order = np.argsort(field, axis=None)
    cdf = np.cumsum(w.ravel()[order]) / w.sum()
    thr = field.ravel()[order][np.searchsorted(cdf, 0.58)]
    # small-scale puffs only matter near the edges, where they break the outline into tufts
    puff = fbm(q, 40.0, 5, seed=37, gain=0.6)
    dens = smoothstep(thr - 0.05, thr + 0.32, field + 0.12 * puff)
    # gentle internal structure: thick cores, slightly thinner patches, thin veils outside
    tex = fbm(q, 24.0, 7, seed=36, gain=0.55)
    dens = clamp01(dens * (0.92 + 0.08 * tex)) ** 0.6
    veil = smoothstep(thr - 0.6, thr, field) * 0.18 * clamp01(0.5 + 0.5 * streak)
    dens = np.maximum(dens, veil) * 0.97
    col = ramp(0.7 * dens + 0.04 * tex, [(0, 'd8dee6'), (0.5, 'eef1f5'), (1, 'ffffff')])
    save_rgba('earth_clouds.png', col, dens)


def gen_earth_night(info):
    sph, land = info['sph'], info['land']
    h, w = land.shape
    rng = np.random.default_rng(41)
    p = sph.p
    # where people live: temperate/warm, not too dry, low ground, near coasts; never on ice
    region = fbm(p, 3.0, 5, seed=42)
    habit = (smoothstep(0.32, 0.55, info['temp']) * smoothstep(0.12, 0.4, info['moist'] + 0.1 * region)
             * smoothstep(0.35, 0.12, info['height']) * (1 - info['ice']) * land)
    habit = habit * (0.45 + 0.9 * smoothstep(0.85, 0.45, info['near'])) * (0.6 + 0.4 * np.tanh(region))
    light = np.zeros((h, w), F32)

    def splat(y, x, amp, sigma):
        r = int(math.ceil(sigma * 3))
        lat_r = HALF_PI - (y + 0.5) / h * math.pi
        sx = sigma / max(math.cos(lat_r), 0.08)
        rx = int(math.ceil(sx * 3))
        ys = np.arange(int(y) - r, int(y) + r + 1)
        xs = np.arange(int(x) - rx, int(x) + rx + 1)
        ok = (ys >= 0) & (ys < h)
        ys = ys[ok]
        g = np.exp(-((ys[:, None] + 0.5 - y) ** 2) / (2 * sigma ** 2) - ((xs[None, :] + 0.5 - x) ** 2) / (2 * sx ** 2))
        light[ys[:, None], (xs % w)[None, :]] += amp * g

    # candidate settlements, accepted by habitability; big cities grow suburbs
    S = w / 1024.0  # pixel sizes below are tuned at 1024 wide and scale with the map
    lat, lon = random_unit(rng, int(30000 * S), 80)
    ys = ((HALF_PI - lat) / math.pi * h)
    xs = (lon / TAU * w)
    hab = habit[ys.astype(int).clip(0, h - 1), xs.astype(int).clip(0, w - 1)]
    keep = rng.uniform(0, 1, len(lat)) < hab ** 1.6
    cy, cx = ys[keep], xs[keep]
    size = rng.pareto(1.6, len(cy)) + 0.3
    cities = []
    for y, x, s in zip(cy, cx, size):
        amp = min(0.25 + 0.22 * s, 2.2)
        splat(y, x, amp, (0.5 + min(0.25 * s, 1.0)) * S)
        cities.append((y, x, s))
        if s > 2.2:  # metropolis: ring of suburbs
            for _ in range(int(min(s * 3, 16))):
                a, rr = rng.uniform(0, TAU), rng.uniform(1.0, 2.5 + 0.8 * s) * S
                yy, xx = y + rr * math.sin(a), x + rr * math.cos(a) / max(math.cos(HALF_PI - y / h * math.pi), 0.1)
                splat(yy, xx, amp * rng.uniform(0.15, 0.4), 0.6 * S)
    # threads: highways between neighbouring towns
    cities = np.array(cities)
    for i in range(len(cities)):
        y, x, s = cities[i]
        dy = cities[:, 0] - y
        dx = (cities[:, 1] - x + w / 2) % w - w / 2
        dx = dx * math.cos(HALF_PI - y / h * math.pi)
        dist = np.hypot(dx, dy)
        dist[i] = 1e9
        for j in np.argsort(dist)[:2]:
            if dist[j] < 9 * S and s + cities[j, 2] > 1.2:
                n = int(dist[j] * 1.6) + 2
                for t in np.linspace(0.1, 0.9, n):
                    yy = y + (cities[j, 0] - y) * t
                    xx = x + ((cities[j, 1] - x + w / 2) % w - w / 2) * t
                    splat(yy, xx, 0.035, 0.5 * S)
    light += 0.06 * sphere_blur(sph, habit ** 2, 0.004) * (0.6 + 0.4 * fbm(p, 30.0, 3, seed=43))  # unresolved towns
    light *= land * 1.0
    light = np.clip(light, 0, 3)
    a = clamp01(1 - np.exp(-light * 1.3))
    col = ramp(a, [(0, 'ff7a1a'), (0.35, 'ff9a33'), (0.7, 'ffc865'), (1, 'fff0c0')])
    save_rgba('earth_night.png', col, a)


# ===================================================================================================== MOON
def gen_moon():
    sph = Sphere(*HI_RES)
    p = sph.p
    rng = np.random.default_rng(51)
    pw = warp(p, 0.12, 1.6, 4, seed=52)
    # maria: big dark basalt plains, clustered on the hemisphere around u = 0.5 (the side that faces the planet)
    maria = [(28, 170, 19), (12, 200, 13), (-8, 185, 14), (20, 140, 10), (-22, 160, 9), (38, 215, 9),
             (-30, 205, 7), (5, 225, 8), (46, 120, 6), (-12, 128, 6), (-40, 60, 7)]
    inv = np.ones_like(sph.lat)
    for la, lo, r in maria:
        c = unit(la, lo)
        d = np.arccos(np.clip(pw[0] * c[0] + pw[1] * c[1] + pw[2] * c[2], -1, 1))
        inv *= 1 - np.exp(-(d / math.radians(r)) ** 2.4)
    mare_f = 1 - inv + 0.1 * fbm(pw, 4.0, 7, seed=53)
    mare = smoothstep(0.3, 0.56, mare_f)
    tone = fbm(pw, 3.0, 9, seed=54)
    # highland and mare albedo with gentle regional variation (bluish and brownish lava flows)
    flows = fbm(warp(p, 0.05, 5, 3, seed=59), 5.0, 6, seed=55)
    high_col = ramp(0.6 * tone + 0.5 * fbm(p, 12.0, 6, seed=61), [(-2.5, '8a867e'), (0, 'a29e96'), (2.5, 'b9b5ac')])
    mare_col = ramp(flows, [(-2.5, '3c3e46'), (-0.5, '4b4c53'), (0.8, '57554f'), (2.5, '625d55')])
    base = mix(high_col, mare_col, mare)
    albedo = (0.03 * fbm(p, 30.0, 4, seed=60)).astype(F32)  # albedo offsets: fresh ejecta, rays, mottling
    height = (0.004 * fbm(p, 6.0, 9, seed=56) * (1 - 0.7 * mare) - 0.003 * mare).astype(F32)
    # crater population (steep size law): highlands saturated with small craters, maria (younger) sparser
    lat, lon, r = crater_population(rng, 16000, 0.0022, 0.12, slope=2.8)
    ys = ((HALF_PI - lat) / math.pi * sph.h).astype(int).clip(0, sph.h - 1)
    xs = (lon / TAU * sph.w).astype(int) % sph.w
    keep = rng.uniform(0, 1, len(lat)) > mare[ys, xs] * 0.65
    fresh_n = clamp01(0.5 + 0.35 * fbm(p, 20, 3, seed=57))
    ray_n = clamp01(0.5 + 0.4 * fbm(p, 14, 5, seed=58))
    craters = []
    for la, lo, rr in zip(lat[keep], lon[keep], r[keep]):
        big = rr > 0.03
        craters.append(dict(lat=la, lon=lo, r=rr, depth=rng.uniform(0.15, 0.22) * (0.55 if big else 1.0),
                            rim=rng.uniform(0.04, 0.07), fresh=rng.uniform(0, 0.15) * (rr < 0.012),
                            floor=0.45 if big else 0.0, peak=0.06 if big else 0.0))
    # a few deliberate large old basins and named-feeling complex craters
    for la, lo, rr in [(-58, 20, 0.2), (52, 300, 0.16), (-20, 330, 0.13), (10, 60, 0.11), (-44, 250, 0.1),
                       (64, 80, 0.09), (-6, 270, 0.08)]:
        craters.append(dict(lat=math.radians(la), lon=math.radians(lo), r=rr, depth=0.09, rim=0.035, floor=0.6,
                            peak=0.04))
    craters.sort(key=lambda c: -c['r'])  # big (old) first, small (young) on top
    # young ray craters, drawn last
    for la, lo, rr in [(-38, 175, 0.022), (14, 150, 0.016), (8, 215, 0.013), (-55, 300, 0.018), (30, 60, 0.013)]:
        craters.append(dict(lat=math.radians(la), lon=math.radians(lo), r=rr, depth=0.25, rim=0.08, fresh=0.45,
                            rays=60, ray_strength=0.3, peak=0.05))
    stamp_craters(sph, height, albedo, craters, fresh_noise=fresh_n, ray_noise=ray_n)
    shade = hillshade(sph, height, relief=0.9)
    rgb = base * (1 + albedo * 1.6)[..., None] * np.clip(shade, 0.5, 1.45)[..., None]
    save_rgb('moon_surface.png', rgb)


# ===================================================================================================== MARS
def _polyline_dist(sph, pts_deg, width_fn, wiggle_seed=None):
    """Distance (in units of local half-width) from a lat/lon polyline; returns min over sampled points."""
    out = np.full(sph.lat.shape, 1e9, F32)
    pts = np.array(pts_deg, np.float64)
    # densify
    dense = []
    for i in range(len(pts) - 1):
        for t in np.linspace(0, 1, 64, endpoint=False):
            dense.append(pts[i] + (pts[i + 1] - pts[i]) * t)
    dense.append(pts[-1])
    n = len(dense)
    for k, (la, lo) in enumerate(dense):
        wdt = math.radians(width_fn(k / (n - 1)))
        rows, cols = sph.patch(math.radians(la), math.radians(lo), wdt * 3)
        d, _ = sph.local(rows, cols, math.radians(la), math.radians(lo))
        sub = out[rows[:, None], cols[None, :]]
        out[rows[:, None], cols[None, :]] = np.minimum(sub, d / wdt)
    return out


def gen_mars():
    sph = Sphere(*HI_RES)
    p, lat = sph.p, sph.lat
    alat = np.degrees(lat)
    rng = np.random.default_rng(61)
    pw = warp(p, 0.14, 1.5, 4, seed=62)
    tone = fbm(pw, 2.5, 10, seed=63, gain=0.52)
    # global dichotomy: rough cratered southern highlands, smoother northern plains
    dich = smoothstep(-4, 12, alat + 14 * fbm(pw, 1.6, 4, seed=64))
    height = (0.003 * fbm(p, 5.0, 10, seed=65) * (1 - 0.6 * dich) - 0.004 * dich).astype(F32)
    albedo = np.zeros_like(lat)

    def caps_field(caps, q, power=2.0):
        inv = np.ones_like(lat)
        for la, lo, r in caps:
            c = unit(la, lo)
            d = np.arccos(np.clip(q[0] * c[0] + q[1] * c[1] + q[2] * c[2], -1, 1))
            inv *= 1 - np.exp(-(d / math.radians(r)) ** power)
        return 1 - inv

    # dark albedo provinces (deliberate shapes: a dark wedge, a broken southern belt) and bright dusty provinces
    dark_caps = [(10, 290, 9), (-2, 296, 7), (-20, 318, 11), (-26, 18, 14), (-18, 56, 10), (-28, 98, 10),
                 (-24, 150, 8), (24, 40, 7), (40, 82, 6), (-48, 250, 8), (-30, 340, 9)]
    dark = smoothstep(0.3, 0.75, caps_field(dark_caps, pw) + 0.25 * fbm(pw, 5.0, 8, seed=66))
    bright = smoothstep(0.3, 0.8, caps_field([(10, 228, 30), (22, 340, 16), (-40, 200, 14)], pw) + 0.15 * tone)

    # the Great Rift: a long east-west canyon system with parallel troughs, a fractured west end and chaos to the east
    main = [(-6, 252), (-8, 262), (-10, 272), (-9, 284), (-11, 296), (-13, 306), (-10, 318), (-6, 328)]
    troughs = [_polyline_dist(sph, main, lambda t: 1.2 + 4.4 * math.sin(math.pi * t) ** 0.6),
               _polyline_dist(sph, [(-3, 268), (-4, 280), (-5, 292)], lambda t: 0.6 + 1.6 * math.sin(math.pi * t)),
               _polyline_dist(sph, [(-15, 276), (-16, 288), (-17, 296)], lambda t: 0.5 + 1.2 * math.sin(math.pi * t))]
    for la, lo, la2, lo2 in [(-8, 280, -1, 286), (-11, 300, -19, 304), (-12, 312, -21, 318), (-9, 290, -16, 288)]:
        mid = ((la + la2) / 2 + rng.uniform(-1.2, 1.2), (lo + lo2) / 2 + rng.uniform(-1.2, 1.2))
        troughs.append(_polyline_dist(sph, [(la, lo), mid, (la2, lo2)], lambda t: 1.3 * (1 - t) + 0.5))
    dc = np.minimum.reduce(troughs) + 0.15 * fbm(p, 10, 3, seed=68)
    canyon = smoothstep(1.15, 0.25, dc)
    # labyrinth at the west end: a net of short intersecting troughs
    lab = ridged(warp(p, 0.01, 8, 3, seed=78, renorm=False), 16.0, 3, seed=67, sharp=5.0)
    lab_zone = np.exp(-(sph.dist(unit(-7, 246)) / math.radians(5)) ** 2)
    canyon = clamp01(canyon + smoothstep(0.72, 0.92, lab) * lab_zone * 0.7)
    chaos_zone = np.exp(-(sph.dist(unit(-5, 334)) / math.radians(5)) ** 2)
    chaos = smoothstep(0.6, 0.85, ridged(p, 20.0, 3, seed=69, sharp=4.0)) * chaos_zone
    height -= 0.011 * canyon + 0.005 * chaos
    walls = canyon * (1 - canyon) * 4  # 1 on the walls, 0 on rim and floor
    layers = 0.5 + 0.5 * np.sin(dc * 26 + 2 * fbm(p, 20, 3, seed=79))

    # shield volcanoes: wide domes, nested calderas, radial lava flows, a basal scarp and aureole on the giant
    volcanoes = [(19, 222, 11.0, 1.0), (11, 243, 6.6, 0.6), (1, 251, 6.2, 0.55), (-9, 259, 6.4, 0.6),
                 (34, 268, 5.0, 0.35)]
    flows = fbm(p, 12, 3, seed=70)
    lobes = fbm(warp(p, 0.01, 10, 3, seed=82, renorm=False), 30, 5, seed=83)
    volc_mask = np.zeros_like(lat)
    for la, lo, r, hgt in volcanoes:
        R = math.radians(r)
        rows, cols = sph.patch(math.radians(la), math.radians(lo), R * 1.8)
        d, az = sph.local(rows, cols, math.radians(la), math.radians(lo))
        sidx = (rows[:, None], cols[None, :])
        s = d / R
        dome = hgt * smoothstep(1.0, 0.0, s) ** 1.4
        if hgt >= 1.0:
            scarp = clamp01(0.6 + 0.5 * np.sin(az * 3 + 1.0) + 0.5 * flows[sidx])
            dome += 0.08 * scarp * smoothstep(1.06, 0.96, s + 0.04 * lobes[sidx])  # broken basal escarpment
        s = s * (1 + 0.06 * flows[sidx])  # lobate, irregular outline
        rad = 0.05 * hgt * lobes[sidx] * smoothstep(0.1, 0.35, s) * smoothstep(1.05, 0.7, s)
        cald = np.zeros_like(s)
        for cx, cy, cr, cd in [(0.0, 0.0, 0.12, 0.3), (0.07, 0.03, 0.075, 0.2), (-0.05, -0.04, 0.055, 0.16)]:
            dd = np.hypot(s * np.cos(az) - cx, s * np.sin(az) - cy)
            cald -= cd * hgt * smoothstep(cr, cr * 0.75, dd)
        height[sidx] += (dome + rad + cald) * 0.028
        volc_mask[sidx] = np.maximum(volc_mask[sidx], smoothstep(1.1, 0.6, s) * hgt)
        albedo[sidx] += 0.025 * hgt * smoothstep(0.9, 0.2, s)

    # craters: steep size law, denser in the southern highlands, softened by dust
    lat_c, lon_c, r = crater_population(rng, 9000, 0.0024, 0.09, slope=2.7, lat_limit=80)
    keep = rng.uniform(0, 1, len(lat_c)) < 0.25 + 0.75 * smoothstep(15, -15, np.degrees(lat_c))
    craters = []
    for la, lo, rr in zip(lat_c[keep], lon_c[keep], r[keep]):
        big = rr > 0.025
        craters.append(dict(lat=la, lon=lo, r=rr, depth=rng.uniform(0.1, 0.18) * (0.6 if big else 1),
                            rim=rng.uniform(0.03, 0.06), fresh=rng.uniform(0, 0.1) * (rr < 0.008),
                            floor=0.55 if big else 0.0, peak=0.05 if big else 0.0))
    for la, lo, rr in [(-42, 70, 0.2), (24, 120, 0.09), (-20, 180, 0.07), (-50, 300, 0.06)]:
        craters.append(dict(lat=math.radians(la), lon=math.radians(lo), r=rr, depth=0.06, rim=0.03, floor=0.8))
    craters.sort(key=lambda c: -c['r'])
    stamp_craters(sph, height, albedo, craters)

    # colour: butterscotch base, rust and ochre variation, bright dust, dark basaltic provinces
    t = 0.7 * tone + 0.3 * fbm(p, 14.0, 6, seed=80)
    rgb = ramp(t, [(-2.5, 'a4552c'), (-1, 'b96a37'), (0, 'c98448'), (1, 'd69a5c'), (2.5, 'e2b077')])
    rgb = mix(rgb, ramp(tone, [(-2, 'd8a066'), (0, 'e4b077'), (2, 'efc897')]), bright * 0.75)
    rgb = mix(rgb, ramp(fbm(pw, 9.0, 6, seed=71), [(-2, '4a3026'), (0, '64402e'), (2, '82553a')]), dark * 0.8)
    rgb = mix(rgb, ramp(tone, [(-2, 'b06a40'), (2, 'c98552')]), dich * 0.2 * (1 - dark))
    floor_col = ramp(fbm(p, 24, 5, seed=72), [(-2, '6a3622'), (0, '84472b'), (2, '9c5934')])
    wall_col = ramp(layers, [(0, 'b87444'), (0.5, 'cf9662'), (1, 'e6bc8c')])
    rgb = mix(rgb, floor_col, smoothstep(0.6, 1.0, canyon) * 0.75 + chaos * 0.35)
    rgb = mix(rgb, wall_col, walls * 0.35)
    rgb = rgb * (1 + albedo * 2.2)[..., None]
    shade = hillshade(sph, height, relief=1.0)
    rgb = rgb * np.clip(shade, 0.5, 1.45)[..., None]

    # polar caps: the north cap is larger, cut by spiral troughs; the south cap is small and off-centre
    pole_n = np.degrees(sph.dist(unit(90, 0)))
    ang = np.arctan2(p[2], p[0])
    spiral = np.sin(ang * 2 - pole_n * 0.9 + 0.8 * fbm(p, 8, 4, seed=73))
    cap_n = smoothstep(11.5, 9.5, pole_n + 2.2 * fbm(p, 6, 6, seed=74))
    trough = smoothstep(0.7, 0.95, spiral) * smoothstep(1.5, 4.0, pole_n)
    cap_n = cap_n * (1 - 0.7 * trough)
    outliers = smoothstep(0.9, 1.3, fbm(p, 18, 4, seed=81)) * smoothstep(16, 11, pole_n) * 0.8
    pole_s = np.degrees(sph.dist(unit(-86, 320)))
    cap_s = smoothstep(6.5, 4.5, pole_s + 1.5 * fbm(p, 8, 6, seed=75))
    frost_s = smoothstep(0.8, 1.4, fbm(p, 14, 4, seed=76)) * smoothstep(12, 7, pole_s) * 0.7
    ice_col = ramp(fbm(p, 16, 5, seed=77), [(-2, 'dccdbb'), (0, 'f3ece2'), (2, 'ffffff')])
    cap = clamp01(np.maximum.reduce([cap_n, outliers, cap_s, frost_s]))
    rgb = mix(rgb, ice_col, cap)
    save_rgb('mars_surface.png', rgb)


def gen_small_moon(name, seed, base_hex, huge=None, grooves=False, soft=1.0):
    """Small dark cratered moon (256x128). huge = (lat, lon, radius) of one giant crater; grooves adds chains of
    parallel troughs; soft > 1 blankets the relief in dust (smoother, shallower craters)."""
    sph = Sphere(256, 128)
    p = sph.p
    rng = np.random.default_rng(seed)
    tone = fbm(warp(p, 0.15, 1.5, 3, seed=seed + 1), 2.0, 5, seed=seed + 2)
    height = (0.012 * fbm(p, 2.5, 5, seed=seed + 3)).astype(F32)
    albedo = (0.02 * tone).astype(F32)
    lat, lon, r = crater_population(rng, 260, 0.035, 0.32, slope=2.4)
    craters = [dict(lat=la, lon=lo, r=rr, depth=rng.uniform(0.18, 0.28) / soft, rim=0.07 / soft,
                    fresh=rng.uniform(0, 0.12) / soft) for la, lo, rr in zip(lat, lon, r)]
    craters.sort(key=lambda c: -c['r'])
    if huge:
        la, lo, rr = huge
        craters.insert(0, dict(lat=math.radians(la), lon=math.radians(lo), r=rr, depth=0.22, rim=0.07,
                               fresh=0.2, floor=0.3))
    stamp_craters(sph, height, albedo, craters)
    if grooves:
        # parallel groove families: troughs on small circles around an axis through the giant crater
        ax = unit(huge[0] - 10, huge[1] + 90)
        along = np.arcsin(np.clip(p[0] * ax[0] + p[1] * ax[1] + p[2] * ax[2], -1, 1))
        g = 0.5 + 0.5 * np.cos(along * 30 + 0.5 * fbm(p, 3, 3, seed=seed + 5))
        mask = smoothstep(-0.3, 0.6, fbm(p, 1.5, 3, seed=seed + 6))
        mask *= smoothstep(math.radians(30), math.radians(55), sph.dist(unit(*huge[:2])))
        height -= 0.012 * smoothstep(0.75, 1.0, g) * mask
    if soft > 1:
        height = sphere_blur(sph, height, 0.006 * soft)
    shade = hillshade(sph, height, relief=1.0)
    base = ramp(0.5 * tone, [(-1.2, base_hex[0]), (0, base_hex[1]), (1.2, base_hex[2])])
    rgb = base * (1 + albedo * 2.0)[..., None] * np.clip(shade, 0.4, 1.5)[..., None]
    save_rgb(name, rgb)


# ===================================================================================================== GIANTS
def _band_stops(bands, soft):
    """bands = [(lat_south_edge_deg, colour), ...] from south to north -> ramp stops over latitude in degrees."""
    stops = [(-91.0, bands[0][1])]
    for i in range(1, len(bands)):
        edge = bands[i][0]
        stops += [(edge - soft, bands[i - 1][1]), (edge + soft, bands[i][1])]
    stops.append((91.0, bands[-1][1]))
    return stops


def _ellipse_swirl(sph, q, la, lo, a, b, angle):
    """Elliptical vortex (a = east-west, b = north-south half axes in radians) applied to sample points q."""
    c = unit(la, lo)
    lon_c, lat_c = math.radians(lo), math.radians(la)
    e = np.array([-math.sin(lon_c), 0.0, math.cos(lon_c)], F32)
    n = np.array([-math.sin(lat_c) * math.cos(lon_c), math.cos(lat_c), -math.sin(lat_c) * math.sin(lon_c)], F32)
    x = q[0] * e[0] + q[2] * e[2]
    y = q[0] * n[0] + q[1] * n[1] + q[2] * n[2]
    z = q[0] * c[0] + q[1] * c[1] + q[2] * c[2]
    xs, ys = x / a, y / b
    rr = np.hypot(xs, ys)
    th = angle * np.exp(-rr ** 2) * (z > 0)
    ct, st = np.cos(th), np.sin(th)
    xs2, ys2 = xs * ct - ys * st, xs * st + ys * ct
    x2, y2 = xs2 * a, ys2 * b
    out = [c[i] * z + e[i] * x2 + n[i] * y2 for i in range(3)]
    return out, rr


def gen_gas_giant():
    sph = Sphere(1024, 512)
    p = sph.p
    rng = np.random.default_rng(81)
    q = p
    # eddies along the band edges, alternating sense; one giant oval storm in the southern hemisphere
    for la in (-48, -36, -30, -12, -6, 8, 16, 26, 40, 52):
        for lo in rng.uniform(0, 360, 4):
            q = swirl(q, unit(la + rng.uniform(-1.5, 1.5), lo), math.radians(rng.uniform(2.0, 4.5)),
                      rng.choice([-1, 1]) * rng.uniform(1.5, 3.5))
    q, storm_r = _ellipse_swirl(sph, q, -22, 200, math.radians(15), math.radians(8), 4.5)
    qs = [q[0], q[1] * 4.0, q[2]]
    turb = fbm(qs, 2.5, 7, seed=82, gain=0.6)
    fine = fbm([q[0], q[1] * 7.0, q[2]], 10.0, 5, seed=83, gain=0.6)
    qlat = np.degrees(np.arcsin(np.clip(q[1], -1, 1)))
    shear = np.sin(np.radians(qlat) * 18 + 0.8 * turb)
    wl = qlat + 1.6 * turb + 0.6 * fine + 0.5 * shear
    bands = [(-91, '8a6a55'), (-70, 'a07f62'), (-58, 'c9a27a'), (-50, 'e8d6b4'), (-42, 'b06a42'),
             (-34, 'e9d2a6'), (-26, 'd89c5e'), (-17, '6e4430'), (-12, 'c27a46'), (-7, 'f2e6cc'), (5, 'e2bb84'),
             (9, 'a65c36'), (14, '6b3f2a'), (19, 'd7a067'), (25, 'f4ead6'), (31, 'c98b55'), (37, 'e7d1a8'),
             (44, '9c6a48'), (50, 'dcc39a'), (60, 'b0906e'), (72, '8f7360')]
    rgb = ramp(wl, _band_stops(bands, 0.9))
    rgb = rgb * (1 + 0.07 * fine + 0.05 * turb)[..., None]
    # the great storm: rust core, orange swirl, pale collar
    inner = fbm(q, 20, 4, seed=84)
    storm = ramp(storm_r + 0.1 * inner, [(0, 'b8553a'), (0.45, 'c9663f'), (0.75, 'dc8a52'), (0.92, 'efc79a'),
                                         (1.1, 'f6ecd8'), (1.3, 'f6ecd8')])
    rgb = mix(rgb, storm, smoothstep(1.35, 1.0, storm_r))
    # white ovals in the southern temperate band
    for lo in (60, 95, 130, 300):
        d = sph.dist(unit(-38 + rng.uniform(-1, 1), lo))
        o = smoothstep(math.radians(2.3), math.radians(1.2), d)
        rgb = mix(rgb, np.full_like(rgb, 0.95), o * 0.85)
    # darker poles
    rgb = rgb * (1 - 0.25 * smoothstep(55, 88, np.abs(np.degrees(sph.lat))))[..., None]
    save_rgb('gas_giant.png', rgb)


def gen_ice_giant():
    sph = Sphere(1024, 512)
    p = sph.p
    q, storm_r = _ellipse_swirl(sph, p, -24, 140, math.radians(8), math.radians(4.5), 3.0)
    q = swirl(q, unit(30, 260), math.radians(5), 2.0)
    turb = fbm([q[0], q[1] * 5.0, q[2]], 2.0, 6, seed=91, gain=0.55)
    fine = fbm([q[0], q[1] * 8.0, q[2]], 9.0, 5, seed=92, gain=0.55)
    qlat = np.degrees(np.arcsin(np.clip(q[1], -1, 1)))
    wl = qlat + 1.5 * turb + 0.5 * fine
    bands = [(-91, '6aaebd'), (-66, '7fc0cc'), (-52, 'a9dde3'), (-40, '92d0da'), (-28, 'b7e6ea'),
             (-14, '9cd6df'), (-4, 'a4dbe3'), (6, '95d1dc'), (18, 'b9e7eb'), (32, '8ecbd8'), (46, 'a6dce4'),
             (60, '86c3d0'), (74, '6fb1c0')]
    rgb = ramp(wl, _band_stops(bands, 2.5))
    rgb = rgb * (1 + 0.03 * fine)[..., None]
    # dark storm with bright companion clouds, and a few high methane streaks
    storm = smoothstep(1.0, 0.6, storm_r + 0.08 * fine)
    rgb = mix(rgb, ramp(storm_r, [(0, '2f6a8c'), (1, '4f8fa8')]), storm * 0.9)
    clouds = smoothstep(0.9, 1.6, fbm([q[0], q[1] * 10, q[2]], 4.0, 5, seed=93))
    clouds *= np.exp(-((np.abs(np.degrees(sph.lat)) - 30) / 10) ** 2)
    comp = smoothstep(0.35, 0.0, np.abs(storm_r - 1.15)) * (np.degrees(sph.lat) < -24)
    rgb = mix(rgb, np.full_like(rgb, 0.97), clamp01(clouds * 0.75 + comp * 0.7))
    save_rgb('ice_giant.png', rgb)


def gen_rings():
    w = 1024
    x = (np.arange(w) + 0.5) / w
    rng = np.random.default_rng(101)
    # 1-D noise for ringlets at several scales
    n = Perlin(102)
    fine = sum(n(x * f, np.full_like(x, 0.5 + i), np.zeros_like(x)) * a
               for i, (f, a) in enumerate([(30, 0.5), (90, 0.35), (260, 0.25), (600, 0.15)]))
    dens = np.zeros_like(x)
    dens += 0.18 * smoothstep(0.0, 0.04, x) * smoothstep(0.30, 0.26, x)        # faint inner C ring
    dens += 0.85 * smoothstep(0.27, 0.32, x) * smoothstep(0.62, 0.6, x)        # bright dense B ring
    dens += 0.15 * np.exp(-((x - 0.5) / 0.08) ** 2)                             # B ring brightest mid
    dens += 0.6 * smoothstep(0.69, 0.71, x) * smoothstep(0.93, 0.91, x)        # A ring
    dens *= 1 - 0.85 * np.exp(-((x - 0.865) / 0.004) ** 2)                      # Encke-like gap
    dens *= 1 - 0.6 * np.exp(-((x - 0.905) / 0.0025) ** 2)
    dens += 0.5 * np.exp(-((x - 0.975) / 0.003) ** 2)                           # thin outer F ringlet
    for c in rng.uniform(0.04, 0.25, 6):                                        # C-ring plateaus
        dens += 0.12 * np.exp(-((x - c) / 0.004) ** 2)
    dens *= 1 + 0.55 * fine
    dens = clamp01(dens)
    col = ramp(x + 0.03 * fine, [(0, '8f8a84'), (0.25, 'a59c90'), (0.32, 'e0cfae'), (0.45, 'efdfc0'),
                                 (0.6, 'd9c29a'), (0.7, 'c9b89c'), (0.9, 'b8ab98'), (1, 'cfc6b8')])
    rgb = np.repeat(col[None], 32, 0)
    a = np.repeat(dens[None], 32, 0)
    save_rgba('rings.png', rgb, a)


# ===================================================================================================== DEEP SKY
def _grid2(w, h):
    x = (np.arange(w) + 0.5) / w
    y = (np.arange(h) + 0.5) / h
    return np.meshgrid(x.astype(F32), y.astype(F32))


def _stars_layer(rng, w, h, n, weight=None, size=(0.5, 1.4), bright=(0.3, 1.0), glow=0.0):
    """Additive star field (h, w, 3). weight (h, w) biases where stars land."""
    img = np.zeros((h, w, 3), F32)
    if weight is None:
        ys, xs = rng.uniform(0, h, n), rng.uniform(0, w, n)
    else:
        flat = (weight / weight.sum()).ravel()
        idx = rng.choice(len(flat), n, p=flat)
        ys, xs = idx // w + rng.uniform(0, 1, n), idx % w + rng.uniform(0, 1, n)
    temps = rng.uniform(0, 1, n)
    cols = ramp(temps, [(0, 'ffcf9a'), (0.3, 'fff2e0'), (0.6, 'ffffff'), (1, 'b9d0ff')])
    mags = rng.uniform(0, 1, n) ** 3
    for y, x, c, m in zip(ys, xs, cols, mags):
        s = size[0] + (size[1] - size[0]) * m
        b = bright[0] + (bright[1] - bright[0]) * m
        r = int(math.ceil(s * 3 + glow * 6))
        y0, x0 = int(y), int(x)
        yy = np.arange(max(0, y0 - r), min(h, y0 + r + 1))
        xx = np.arange(max(0, x0 - r), min(w, x0 + r + 1))
        d2 = (yy[:, None] + 0.5 - y) ** 2 + (xx[None, :] + 0.5 - x) ** 2
        g = np.exp(-d2 / (2 * s * s)) * b
        if glow and m > 0.6:
            g += glow * b * np.exp(-np.sqrt(d2) / (1.8 + 2 * m))
        img[yy[:, None], xx[None, :]] += g[..., None] * c
    return img


def gen_galaxy_band():
    """The galactic band seen edge-on: a broad soft glow (~half the image height) split by a dark dust lane."""
    w, h = 2048, 512
    X, Y = _grid2(w, h)
    yc = (Y - 0.5) * 2.0  # -1 (top) .. 1 (bottom)
    rng = np.random.default_rng(111)
    P = [X * 8.0, yc * 2.0, np.full_like(X, 3.7)]
    core = np.exp(-((X - 0.5) / 0.16) ** 2)
    along = 0.42 + 0.58 * core
    wav = 0.05 * fbm([X * 3, np.zeros_like(X), np.full_like(X, 1.3)], 1.0, 3, seed=112)
    yb = yc - wav
    thick = 0.3 + 0.1 * core
    vert = 0.75 * np.exp(-(yb / thick) ** 2) + 0.35 * np.exp(-(yb / (thick * 1.8)) ** 2)
    # star clouds: clumpy, with a fine granular texture of unresolved stars
    q = warp(P, 0.35, 0.6, 4, seed=113, renorm=False)
    clouds = fbm(q, 0.6, 6, seed=114, gain=0.5)
    grain = fbm(P, 5.0, 3, seed=115)
    lum = along * vert * clamp01(0.62 + 0.3 * clouds + 0.08 * grain) ** 1.3
    bulge = np.exp(-((X - 0.5) / 0.1) ** 2 - (yb / 0.26) ** 2)
    lum = lum + 0.45 * bulge
    # dust: one long dark lane along the mid-plane (wavy, broken), plus branching filaments around it
    lane_y = 0.03 * fbm([X * 5, np.zeros_like(X), np.full_like(X, 7.7)], 1.0, 4, seed=119)
    lane_w = 0.1 + 0.07 * core + 0.02 * fbm([X * 9, np.zeros_like(X), np.full_like(X, 2.2)], 1.0, 3, seed=120)
    lane = np.exp(-np.abs((yb - lane_y) / lane_w) ** 2.5) * clamp01(1.0 + 0.35 * fbm(P, 1.2, 4, seed=121))
    qd = warp([X * 6.0, yb * 4.0, np.full_like(X, 9.1)], 0.5, 0.4, 4, seed=116, renorm=False)
    fil = smoothstep(0.45, 0.8, ridged(qd, 0.5, 5, seed=117, sharp=2.5)) * np.exp(-(yb / 0.32) ** 2)
    dust = clamp01(lane + fil * 0.4)
    # colour: warm gold core, cream body, blue-white star clouds toward the ends and edges
    warm = clamp01(core * np.exp(-(yb / 0.45) ** 2) * 1.3)
    base = mix(ramp(clouds + 0.5 * grain, [(-2, '6d86f2'), (0, 'a3b8ff'), (2, 'dfe7ff')]),
               ramp(clouds, [(-2, 'ffb866'), (0, 'ffd398'), (2, 'fff0d6')]), warm)
    light = base * (lum * (1 - 0.9 * dust))[..., None]
    rim = dust * (1 - dust) * 4  # reddish-brown glow at the dust edges
    light += hexrgb('7a4430') * (rim * lum * 0.22)[..., None]
    # pink emission knots and blue clusters scattered along the band
    knots = smoothstep(2.2, 3.1, fbm(P, 2.0, 4, seed=118)) * np.exp(-(yb / 0.35) ** 2) * along
    light += hexrgb('ff6f9c') * (knots * 0.3)[..., None]
    # embedded stars, densest in the band and thinned by the dust
    wgt = (vert * along + 0.05) * (1 - 0.8 * dust)
    light += _stars_layer(rng, w, h, 7000, wgt, size=(0.4, 0.8), bright=(0.1, 0.65))
    light += _stars_layer(rng, w, h, 180, wgt, size=(0.6, 1.1), bright=(0.5, 1.0), glow=0.25)
    light *= 1.3
    # fade to exactly 0 at every border: long fades at the ends, broad soft fades at top and bottom
    edge = ((smoothstep(0.0, 0.28, Y) * smoothstep(1.0, 0.72, Y)) ** 1.5
            * smoothstep(0.0, 0.22, X) * smoothstep(1.0, 0.78, X))
    light *= edge[..., None]
    col, a = emissive(1 - np.exp(-light * 1.6))
    save_rgba('galaxy_band.png', col, a)


NEBULAE = {
    'nebula_violet': dict(seed=121, outer='3326b0', inner='b43cc8', core='ffb8f2', fil='9c8cff'),
    'nebula_rose': dict(seed=131, outer='b4285e', inner='ff8a3c', core='ffd98a', fil='ffa0c8'),
    'nebula_teal': dict(seed=141, outer='1a52b0', inner='2fd77e', core='e6ffd2', fil='6fe6ff'),
}


def gen_nebula(name, cfg):
    """A soft emission nebula: a broad outer glow, a brighter inner cloud, thin wisps, soft dust lanes, stars."""
    s = 512
    X, Y = _grid2(s, s)
    x, y = X * 2 - 1, Y * 2 - 1
    sd = cfg['seed']
    rng = np.random.default_rng(sd)
    P = [x * 1.2, y * 1.2, np.full_like(x, sd * 0.37 % 7)]
    q1 = vec_fbm(P, 0.6, 3, seed=sd + 1)
    P2 = [P[i] + 0.55 * q1[i] for i in range(3)]
    big = fbm(P2, 0.7, 6, seed=sd + 3, gain=0.5)
    med = fbm(P2, 1.8, 5, seed=sd + 7, gain=0.5)
    # irregular envelope that always reaches 0 before the border
    r = np.hypot(x, y)
    rw = r * (1 + 0.3 * fbm(P, 0.9, 3, seed=sd + 6)) + 0.1 * q1[0]
    env = smoothstep(0.95, 0.1, rw) * smoothstep(1.0, 0.72, r)
    outer = env * smoothstep(-1.4, 1.6, big) ** 1.4
    inner = env ** 1.5 * smoothstep(-0.2, 2.0, big + 0.5 * med) ** 2
    tex = 0.72 + 0.28 * smoothstep(-1.6, 1.6, med)
    # wisps: thin bright ridges of the warped field, softened by a light blur
    fil = ridged(P2, 1.0, 3, seed=sd + 4, sharp=7.0)
    wisps = smoothstep(0.6, 1.0, fil) * env * smoothstep(-1.0, 1.0, big)
    wisps = (wisps + np.roll(wisps, 1, 0) + np.roll(wisps, -1, 0) + np.roll(wisps, 1, 1) + np.roll(wisps, -1, 1)) / 5
    glow = env ** 2 * smoothstep(-2.0, 1.0, big)
    light = (hexrgb(cfg['outer']) * ((outer * 0.9 + glow * 0.35) * tex)[..., None]
             + hexrgb(cfg['inner']) * (inner * 1.3 * tex)[..., None]
             + hexrgb(cfg['core']) * (inner ** 2 * 0.9)[..., None]
             + hexrgb(cfg['fil']) * (wisps * 0.5)[..., None])
    # soft dark dust lanes crossing the bright parts
    P3 = [P2[0] + 0.4 * q1[1], P2[1] + 0.4 * q1[2], P2[2]]
    dust = smoothstep(0.2, 1.8, fbm(P3, 1.1, 3, seed=sd + 5, gain=0.5)) * smoothstep(-0.8, 0.4, big)
    light = light * (1 - 0.8 * dust)[..., None]
    # embedded stars
    wgt = env + 0.02
    light += _stars_layer(rng, s, s, 160, wgt, size=(0.4, 0.8), bright=(0.15, 0.55))
    light += _stars_layer(rng, s, s, 5, wgt ** 3, size=(0.8, 1.4), bright=(0.8, 1.0), glow=0.5)
    light *= smoothstep(1.0, 0.8, r)[..., None]  # exact 0 along the border, stars included
    c, a = emissive(1 - np.exp(-light * 1.8))
    save_rgba(name + '.png', c, a)


def _radial(s):
    X, Y = _grid2(s, s)
    x, y = X * 2 - 1, Y * 2 - 1
    return np.hypot(x, y), np.arctan2(y, x)


def _angular_noise(theta, r, freq, seed, octaves=4):
    """Periodic noise over angle (sampled on a circle) that also varies slowly with radius."""
    return fbm([np.cos(theta) * freq, np.sin(theta) * freq, r * 1.5], 1.0, octaves, seed=seed)


def gen_sun():
    s = 256
    r, th = _radial(s)
    core = smoothstep(0.15, 0.1, r)
    corona = 0.9 * np.exp(-r / 0.09) + 0.45 * np.exp(-r / 0.24) + 0.12 * np.exp(-r / 0.5)
    rays = clamp01(_angular_noise(th, r, 7.0, 151) * 0.6 + 0.2) ** 2
    rays2 = clamp01(_angular_noise(th, r, 18.0, 152) * 0.5) ** 3
    corona = corona * (1 + (0.6 * rays + 0.5 * rays2) * smoothstep(0.1, 0.25, r))
    i = np.maximum(core, corona) * smoothstep(1.0, 0.55, r)
    col = ramp(r, [(0, 'ffffff'), (0.15, 'fffdf6'), (0.4, 'fff1d6'), (1, 'ffe6c0')])
    save_rgba('sun_glow.png', col, i)
    flare = (np.exp(-(r / 0.42) ** 2) * 0.85 + 0.25 * np.exp(-r / 0.3)) * smoothstep(1.0, 0.3, r)
    save_rgba('sun_flare.png', np.ones((s, s, 3), F32), flare / flare.max())


def gen_atmosphere_rim():
    s = 256
    r, _ = _radial(s)
    rise = smoothstep(0.78, 0.84, r)
    fall = np.where(r < 0.84, 1.0, clamp01((1.0 - r) / 0.16) ** 2.0)
    halo = 0.35 * smoothstep(0.78, 0.84, r) * clamp01((1.0 - r) / 0.16) ** 1.2
    a = clamp01(rise * fall * 0.85 + halo) * smoothstep(1.0, 0.975, r)
    save_rgba('atmosphere_rim.png', np.ones((s, s, 3), F32), a)


def gen_aurora():
    """Glowing curtain strip: soft vertical rays, green lower edge, teal then violet upward; seamless left/right."""
    w, h = 256, 128
    X, Y = _grid2(w, h)
    th = X * TAU
    ring = lambda f, z: [np.cos(th) * f, np.sin(th) * f, z]  # noqa: E731  periodic in x
    # the curtain's lower edge folds gently; hy = 0 at the top .. 1 at the lower edge
    fold = 0.05 * fbm(ring(1.0, np.zeros_like(th)), 1.0, 3, seed=161)
    hy = clamp01(Y / 0.86 + fold)
    # soft rays: low-frequency periodic noise, sharpened a little, drifting slowly with height
    rays = fbm(ring(4.0, Y * 0.6), 1.0, 3, seed=162, gain=0.45)
    rays2 = fbm(ring(9.0, Y * 0.9), 1.0, 2, seed=163, gain=0.5)
    streak = clamp01(0.78 + 0.2 * rays + 0.08 * rays2) ** 1.6
    curtain = clamp01(0.78 + 0.25 * fbm(ring(2.0, np.zeros_like(th)), 1.0, 3, seed=164))
    vert = hy ** 1.5
    lower = smoothstep(1.0, 0.86, Y)  # soft lower fringe so the strip never shows a hard edge
    a = clamp01(streak * curtain * vert * 1.3) * lower * smoothstep(0.0, 0.45, Y)
    col = ramp(hy, [(0, 'a070ff'), (0.3, '9a72ff'), (0.55, '5cc8f0'), (0.72, '3fe0c0'), (0.86, '4dff9a'),
                    (1, '9affc0')])
    save_rgba('aurora.png', col, a)


def _pperlin2(x, y, px, py, seed):
    """2-D gradient noise that repeats every px lattice cells in x and py in y (for tileable textures)."""
    rng = np.random.default_rng(seed)
    ang = rng.uniform(0, TAU, (py, px)).astype(F32)
    gx, gy = np.cos(ang), np.sin(ang)
    x0f, y0f = np.floor(x), np.floor(y)
    fx, fy = (x - x0f).astype(F32), (y - y0f).astype(F32)
    x0, y0 = x0f.astype(np.int64) % px, y0f.astype(np.int64) % py
    x1, y1 = (x0 + 1) % px, (y0 + 1) % py
    dot = lambda yi, xi, dx, dy: gx[yi, xi] * dx + gy[yi, xi] * dy  # noqa: E731
    u = fx * fx * fx * (fx * (fx * 6 - 15) + 10)
    v = fy * fy * fy * (fy * (fy * 6 - 15) + 10)
    a = lerp(dot(y0, x0, fx, fy), dot(y0, x1, fx - 1, fy), u)
    b = lerp(dot(y1, x0, fx, fy - 1), dot(y1, x1, fx - 1, fy - 1), u)
    return lerp(a, b, v) * 1.4


def _pfbm(u, v, pu, pv, octaves, seed, gain=0.5):
    """Tileable fBm over coordinates u, v in [0, 1) * integer multiples, base periods pu, pv lattice cells."""
    total, amp, norm = 0.0, 1.0, 0.0
    for o in range(octaves):
        k = 2 ** o
        total = total + amp * _pperlin2(u * pu * k, v * pv * k, pu * k, pv * k, seed + o)
        norm += amp
        amp *= gain
    return total / norm


def gen_mars_cirrus():
    """Tileable (x and y) high-altitude cirrus for the Martian day sky: feathery diagonal streaks and mackerel
    ripples, mostly transparent. Every pattern is periodic on the unit square: diagonal coordinates u = x + y,
    v = x - y keep integer periods, so the texture repeats seamlessly in both directions."""
    s = 1024
    X, Y = _grid2(s, s)
    X, Y = X.astype(np.float64), Y.astype(np.float64)
    u, v = X + Y, X - Y
    # where cirrus exists: long diagonal drifting bands of patches
    wu, wv = _pfbm(X, Y, 3, 3, 3, seed=171), _pfbm(X, Y, 3, 3, 3, seed=175)
    patch = _pfbm(u + 0.1 * wu, v + 0.06 * wv, 1, 4, 4, seed=181)
    # feathery fibres: thin ridges of noise that is long along u and fine across v; the across-coordinate is bent
    # by low-frequency noise so fibres curl into hooks (mares' tails)
    bend = 0.06 * _pfbm(u, v, 1, 3, 3, seed=191) + 0.015 * _pfbm(u, v, 3, 8, 2, seed=193)
    n1 = _pfbm(u + 0.02 * wu, v + bend, 2, 24, 4, seed=201, gain=0.55)
    n2 = _pfbm(u + 0.03 * wv, v + 1.3 * bend, 3, 40, 3, seed=211, gain=0.5)
    fibres = 0.65 * (1 - np.abs(n1)) ** 6 + 0.45 * (1 - np.abs(n2)) ** 8
    veil = clamp01(0.5 + 0.6 * n1)
    dens = smoothstep(-0.1, 0.5, patch) * clamp01(0.25 * veil + fibres * 1.3)
    # mackerel ripples: two crossing wave trains (integer wave numbers keep them periodic) in a few patches
    ph = 1.2 * _pfbm(X, Y, 4, 4, 3, seed=221)
    ripple = (0.5 + 0.5 * np.sin(TAU * (20 * X - 20 * Y) + 2 * ph)) * (0.5 + 0.5 * np.sin(TAU * (7 * X + 7 * Y) + ph))
    rip_zone = smoothstep(0.0, 0.35, _pfbm(X, Y, 2, 2, 3, seed=231)) * smoothstep(-0.3, 0.2, patch)
    dens = dens * (1 - 0.5 * rip_zone) + rip_zone * ripple ** 1.4 * 0.55 * clamp01(0.6 + 0.6 * n1)
    dens = clamp01(dens) * 0.9
    col = ramp(dens, [(0, 'f1ece6'), (1, 'ffffff')])
    save_rgba('mars_cirrus.png', col, dens.astype(F32))


def gen_star():
    s = 32
    X, Y = _grid2(s, s)
    x, y = (X - 0.5) * s, (Y - 0.5) * s
    r = np.hypot(x, y)
    core = np.exp(-(r / 1.4) ** 2)
    halo = 0.35 * np.exp(-r / 2.6)
    glint = 0.55 * (np.exp(-np.abs(y) / 0.55) * np.exp(-np.abs(x) / 4.5)
                    + np.exp(-np.abs(x) / 0.55) * np.exp(-np.abs(y) / 4.5))
    a = clamp01(core + halo + glint) * smoothstep(16, 11, r)
    save_rgba('star.png', np.ones((s, s, 3), F32), a)
    # Stage 7: a plain white texel for untextured sky geometry (atmosphere shells, lightning, journey streaks), drawn
    # as textured quads so shader packs keep it as custom sky (CelestialRenderer.beginFlat)
    save_rgb('white.png', np.ones((16, 16, 3), F32))


def gen_shooting_star():
    w, h = 128, 16
    X, Y = _grid2(w, h)
    x, y = X * w, (Y - 0.5) * h
    head = 118.0
    t = clamp01((head - x) / (head - 2))          # 0 at head .. 1 at tail end
    width = 0.55 + 1.5 * (1 - t) ** 1.5
    tail = (1 - t) ** 2.0 * np.exp(-(y / width) ** 2) * (x <= head)
    dh = np.hypot(x - head, y)
    headg = np.exp(-(dh / 1.6) ** 2) + 0.35 * np.exp(-dh / 3.2)
    a = clamp01(tail * 0.85 + headg) * smoothstep(127.5, 124, x) * smoothstep(0, 4, x) * smoothstep(8.0, 5.0, np.abs(y))
    col = ramp(t, [(0, 'ffffff'), (0.3, 'e8f2ff'), (1, 'a8c4ff')])
    save_rgba('shooting_star.png', col, a)


# ===================================================================================================== contact sheet
def _load(name):
    return np.asarray(Image.open(os.path.join(OUT_DIR, name)), F32) / 255.0


def _sample(tex, u, v):
    """Bilinear sample of an equirectangular texture, wrapping in u."""
    h, w = tex.shape[:2]
    x = u * w - 0.5
    y = np.clip(v * h - 0.5, 0, h - 1.001)
    x0 = np.floor(x).astype(int)
    y0 = np.floor(y).astype(int)
    fx, fy = (x - x0)[..., None], (y - y0)[..., None]
    x0w, x1w = x0 % w, (x0 + 1) % w
    a = tex[y0, x0w] * (1 - fx) + tex[y0, x1w] * fx
    b = tex[y0 + 1, x0w] * (1 - fx) + tex[y0 + 1, x1w] * fx
    return a * (1 - fy) + b * fy


def render_globe(size, surface, clouds=None, night=None, atmo=None, lon0=0.0, tilt=18.0, light=(-0.75, 0.35, 0.55),
                 rings=None, ring_tilt=(24.0, -12.0), ring_span=(1.25, 2.25), scale=1.0):
    """Orthographic globe render with Lambert lighting, a soft terminator, optional clouds, city lights and rings."""
    X, Y = _grid2(size, size)
    x, y = (X * 2 - 1) / scale, (1 - Y * 2) / scale
    r2 = x * x + y * y
    disc = r2 < 1
    z = np.sqrt(np.clip(1 - r2, 0, 1))
    t = math.radians(tilt)
    ny, nz = y * math.cos(t) + z * math.sin(t), -y * math.sin(t) + z * math.cos(t)
    lat = np.arcsin(np.clip(ny, -1, 1))
    lon = np.arctan2(x, nz) + math.radians(lon0)
    u, v = (lon / TAU) % 1.0, 0.5 - lat / math.pi
    L = np.array(light, F32) / np.linalg.norm(light)
    ndl = x * L[0] + y * L[1] + z * L[2]
    day = smoothstep(-0.08, 0.35, ndl)
    lit = clamp01(ndl * 1.05 + 0.05)
    col = _sample(surface, u, v)[..., :3]
    if clouds is not None:
        c = _sample(clouds, u, v)
        col = mix(col, c[..., :3], c[..., 3])
    out = col * (0.03 + 0.97 * lit)[..., None]
    if night is not None:
        nl = _sample(night, u, v)
        cov = 1 - (_sample(clouds, u, v)[..., 3] * 0.7 if clouds is not None else 0)
        out += nl[..., :3] * (nl[..., 3] * (1 - day) * cov)[..., None] * 1.2
    if atmo is not None:
        fres = (1 - z) ** 2.5
        out = out + np.array(atmo, F32) * (fres * smoothstep(-0.3, 0.4, ndl))[..., None] * 0.9
    img = np.zeros((size, size, 3), F32)
    img[disc] = out[disc]
    alpha = disc.astype(F32)
    if atmo is not None:
        rr = np.sqrt(r2)
        halo = np.exp(-np.maximum(rr - 1, 0) / 0.035) * (rr >= 1) * 0.8
        halo *= clamp01(smoothstep(-0.6, 0.6, (x * L[0] + y * L[1]) / np.maximum(rr, 1e-3)) + 0.05)
        img += np.array(atmo, F32) * halo[..., None]
        alpha = np.maximum(alpha, halo)
    if rings is not None:
        a1, a2 = math.radians(ring_tilt[0]), math.radians(ring_tilt[1])
        n = np.array([math.sin(a2) * math.cos(a1), math.cos(a1) * math.cos(a2), math.sin(a1)], F32)
        n /= np.linalg.norm(n)
        rz = -(n[0] * x + n[1] * y) / n[2]
        rr = np.sqrt(x * x + y * y + rz * rz)
        rt = (rr - ring_span[0]) / (ring_span[1] - ring_span[0])
        ok = (rt >= 0) & (rt <= 1)
        prof = _sample(rings, clamp01(rt), np.full_like(rt, 0.5))
        front = ok & (~disc | (rz > z))
        # planet shadow on the rings (light from L): points whose ray to the light hits the planet
        px, py, pz = x, y, rz
        b = px * L[0] + py * L[1] + pz * L[2]
        c2 = px * px + py * py + pz * pz - 1
        shadow = (b < 0) & (b * b - c2 > 0)
        ra = prof[..., 3] * front * (0.85 - 0.6 * shadow)
        img = mix(img, prof[..., :3] * (1 - 0.75 * shadow)[..., None], ra * front)
        alpha = np.maximum(alpha, ra)
    return img, alpha


def build_contact_sheet():
    W = 1720
    bg = np.array([10, 12, 18], np.uint8)
    sheet = Image.new('RGB', (W, 3020), tuple(bg))
    d = ImageDraw.Draw(sheet)
    try:
        font = ImageFont.load_default(size=15)
        big = ImageFont.load_default(size=22)
    except TypeError:
        font = big = ImageFont.load_default()
    d.text((20, 14), 'Starhaven sky textures  -  tools/art/generate_sky_textures.py', fill=(230, 235, 245), font=big)

    def paste_rgba(img, alpha, xy, bgcol=bg):
        a = clamp01(alpha)[..., None]
        arr = img * a + (np.asarray(bgcol, F32) / 255) * (1 - a)
        sheet.paste(Image.fromarray((clamp01(arr) * 255).astype(np.uint8)), xy)

    def label(xy, text):
        d.text(xy, text, fill=(200, 210, 225), font=font)

    def flat(name, xy, size, bgcol=bg):
        im = Image.open(os.path.join(OUT_DIR, name))
        if im.mode == 'RGBA':
            arr = np.asarray(im.resize(size, Image.LANCZOS), F32) / 255
            paste_rgba(arr[..., :3], arr[..., 3], xy, bgcol)
        else:
            sheet.paste(im.resize(size, Image.LANCZOS), xy)
        label((xy[0], xy[1] - 19), f'{name}  {im.size[0]}x{im.size[1]} {im.mode}')

    def globe(xy, size, *args, **kw):
        img, a = render_globe(size * 2, *args, **kw)
        im = Image.fromarray((clamp01(img) * 255).astype(np.uint8)).resize((size, size), Image.LANCZOS)
        al = Image.fromarray((clamp01(a) * 255).astype(np.uint8)).resize((size, size), Image.LANCZOS)
        arr = np.asarray(im, F32) / 255
        paste_rgba(arr, np.asarray(al, F32) / 255, xy)

    earth, cl, ni = _load('earth_surface.png'), _load('earth_clouds.png'), _load('earth_night.png')
    y = 70
    flat('earth_surface.png', (20, y), (512, 256))
    flat('earth_clouds.png', (552, y), (512, 256))
    flat('earth_night.png', (1084, y), (512, 256))
    y += 290
    label((20, y - 19), 'Earth as a globe: surface + clouds + city lights + atmosphere (two longitudes), surface only')
    globe((20, y), 300, earth, cl, ni, atmo=(0.35, 0.6, 1.0), lon0=40)
    globe((340, y), 300, earth, cl, ni, atmo=(0.35, 0.6, 1.0), lon0=200)
    globe((660, y), 300, earth, None, None, lon0=290, light=(-0.3, 0.3, 0.9))
    globe((980, y), 300, earth, None, ni, lon0=110, light=(0.9, 0.1, 0.1))
    globe((1300, y), 300, earth, cl, None, lon0=330, tilt=60, light=(-0.4, 0.5, 0.75), atmo=(0.35, 0.6, 1.0))
    y += 340
    moon, mars = _load('moon_surface.png'), _load('mars_surface.png')
    flat('moon_surface.png', (20, y), (512, 256))
    globe((552, y - 10), 270, moon, lon0=170, light=(-0.6, 0.3, 0.75))
    flat('mars_surface.png', (842, y), (512, 256))
    globe((1384, y - 10), 270, mars, lon0=270, light=(-0.6, 0.3, 0.75), atmo=(0.9, 0.55, 0.35))
    y += 300
    gg, ig, rings = _load('gas_giant.png'), _load('ice_giant.png'), _load('rings.png')
    flat('gas_giant.png', (20, y), (512, 256))
    flat('ice_giant.png', (842, y), (512, 256))
    globe((552, y - 10), 270, gg, lon0=200, light=(-0.6, 0.3, 0.75))
    globe((1384, y - 10), 270, ig, lon0=140, light=(-0.6, 0.3, 0.75), atmo=(0.6, 0.9, 1.0))
    y += 300
    label((20, y - 19), 'Ringed giant (gas_giant + rings), moons as globes')
    globe((20, y), 420, gg, rings=rings, lon0=200, light=(-0.7, 0.35, 0.6), scale=0.43)
    ph, de = _load('phobos.png'), _load('deimos.png')
    globe((470, y + 40), 200, ph, lon0=20, light=(-0.6, 0.3, 0.75))
    globe((690, y + 40), 200, de, lon0=40, light=(-0.6, 0.3, 0.75))
    flat('phobos.png', (920, y + 40), (256, 128))
    flat('deimos.png', (1200, y + 40), (256, 128))
    flat('rings.png', (920, y + 250), (768, 48))
    y += 450
    flat('galaxy_band.png', (20, y), (1680, 420))
    y += 450
    for i, n in enumerate(['nebula_violet.png', 'nebula_rose.png', 'nebula_teal.png']):
        flat(n, (20 + i * 420, y), (400, 400))
    flat('mars_cirrus.png', (1290, y), (400, 400), bgcol=(196, 150, 120))  # shown over a Martian day sky
    y += 430
    x = 20
    for n, sz in [('sun_glow.png', (200, 200)), ('sun_flare.png', (200, 200)), ('atmosphere_rim.png', (200, 200)),
                  ('aurora.png', (256, 128)), ('star.png', (128, 128)), ('shooting_star.png', (384, 48))]:
        flat(n, (x, y), sz)
        x += max(sz[0], 200) + 48
    sheet = sheet.crop((0, 0, W, y + 230))
    sheet.save(os.path.join(DOC_DIR, 'contact_sheet_sky.png'), optimize=True)


# ===================================================================================================== main
def _job_earth():
    gen_earth_night(gen_earth())


def _job_small_moons():
    gen_small_moon('phobos.png', 71, ('4a423b', '5f564d', '7a6e62'), huge=(8, 20, 0.42), grooves=True)
    gen_small_moon('deimos.png', 75, ('5e544a', '766a5d', '908374'), soft=1.5)


def _job_giants():
    gen_gas_giant()
    gen_ice_giant()
    gen_rings()


def _job_deep():
    gen_galaxy_band()
    for k, v in NEBULAE.items():
        gen_nebula(k, v)


def _job_sprites():
    gen_sun()
    gen_atmosphere_rim()
    gen_aurora()
    gen_star()
    gen_shooting_star()


JOBS = {'earth': _job_earth, 'mars': gen_mars, 'moon': gen_moon, 'clouds': gen_earth_clouds, 'cirrus': gen_mars_cirrus,
        'smallmoons': _job_small_moons, 'giants': _job_giants, 'deep': _job_deep, 'sprites': _job_sprites}


def _run(name):
    t = time.time()
    JOBS[name]()
    return name, time.time() - t


def main(args):
    os.makedirs(OUT_DIR, exist_ok=True)
    os.makedirs(DOC_DIR, exist_ok=True)
    todo = [a for a in args if a in JOBS] or list(JOBS)
    t0 = time.time()
    # independent groups run in parallel processes (each is deterministic on its own)
    import multiprocessing as mp
    with mp.get_context('fork').Pool(min(4, len(todo), os.cpu_count() or 1)) as pool:
        for name, dt in pool.imap_unordered(_run, todo):
            print(f'{name:11s} {dt:6.1f}s', flush=True)
    if all(os.path.exists(os.path.join(OUT_DIR, n)) for n in ALL_FILES):
        build_contact_sheet()
        print(f'contact sheet written; total {time.time() - t0:.1f}s')


ALL_FILES = ['earth_surface.png', 'earth_clouds.png', 'earth_night.png', 'moon_surface.png', 'mars_surface.png',
             'phobos.png', 'deimos.png', 'gas_giant.png', 'ice_giant.png', 'rings.png', 'galaxy_band.png',
             'nebula_violet.png', 'nebula_rose.png', 'nebula_teal.png', 'sun_glow.png', 'sun_flare.png',
             'atmosphere_rim.png', 'aurora.png', 'star.png', 'shooting_star.png', 'mars_cirrus.png']


if __name__ == '__main__':
    main(sys.argv[1:])
