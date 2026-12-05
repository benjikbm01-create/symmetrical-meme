#!/usr/bin/env python3
"""Starhaven audio generator: every sound effect and music track of the mod, synthesised from scratch.

Run:   python3 tools/audio/generate_audio.py              # everything (+ verification table)
       python3 tools/audio/generate_audio.py --only sfx   # or: music, or a single name like regolith / hatch
       python3 tools/audio/generate_audio.py --verify     # only re-check the files already written

Writes Ogg Vorbis files into src/main/resources/assets/starhaven/sounds/{sfx,music}/ and the matching
assets/starhaven/sounds.json. Needs python3 + numpy and ffmpeg (libvorbis). No samples, no downloads: oscillators,
filtered noise, envelopes and a convolution reverb with a synthetic impulse response, all in numpy. Every random
choice comes from a generator seeded with the sound's name, and ffmpeg runs in bit-exact mode, so re-running the
script reproduces the files.

Sound effects are mono (Minecraft only positions mono sounds), 44.1 kHz. machine_hum and engine_roar are built as exact
circular loops (every partial and modulation fits the file length a whole number of times), so they repeat without a
seam. Music is stereo 44.1 kHz and through-composed: hand-written, voice-led chord progressions and melodies, with
seeded variation for sparse textures.
"""
import argparse
import json
import os
import subprocess
import sys
import time
import zlib
from multiprocessing import Pool

import numpy as np

SR = 44100
TAU = 2 * np.pi
HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
ASSETS = os.path.join(ROOT, 'src/main/resources/assets/starhaven')
SOUNDS = os.path.join(ASSETS, 'sounds')

PEAK_CAP_DB = -3.3        # pre-encode peak ceiling; decoded peaks land around -3 dBFS
SFX_LOUDNESS_DB = -17.0   # "active" RMS target for effects (see active_rms)
MUSIC_LOUDNESS_DB = -20.0
SFX_QUALITY = 4
MUSIC_QUALITY = 1.5


# ----------------------------------------------------------------------------------------------------------------------
# Basics
# ----------------------------------------------------------------------------------------------------------------------
def ns(sec):
    return int(round(sec * SR))


def tl(n):
    return np.arange(n) / SR


def rng_for(name):
    return np.random.default_rng(zlib.crc32(name.encode()))


def db(x):
    return 10.0 ** (x / 20.0)


def smooth01(x):
    x = np.clip(x, 0.0, 1.0)
    return x * x * (3 - 2 * x)


def m2f(m):
    return 440.0 * 2.0 ** ((m - 69) / 12.0)


def phase_of(freq, n, ph0=0.0):
    """Phase of an oscillator whose frequency may vary per sample (glides, vibrato)."""
    if np.isscalar(freq):
        return ph0 + TAU * freq * tl(n)
    ph = np.empty(n)
    ph[0] = 0.0
    ph[1:] = np.cumsum(np.asarray(freq[:-1], float)) * (TAU / SR)
    return ph + ph0


def place(buf, sig, t0, gain=1.0):
    """Add sig into buf (same channel layout, time on the last axis) starting at t0 seconds."""
    i = ns(t0)
    if i < 0:
        sig = sig[..., -i:]
        i = 0
    m = min(sig.shape[-1], buf.shape[-1] - i)
    if m > 0:
        buf[..., i:i + m] += gain * sig[..., :m]


def peak_norm(x):
    p = np.max(np.abs(x))
    return x / p if p > 0 else x


def rms_norm(x):
    r = np.sqrt(np.mean(x ** 2))
    return x / r if r > 0 else x


def fast_len(n):
    """Smallest 2^a 3^b 5^c >= n (fast FFT size)."""
    best = 1 << int(np.ceil(np.log2(n)))
    p5 = 1
    while p5 < best:
        p35 = p5
        while p35 < best:
            v = p35
            while v < n:
                v *= 2
            best = min(best, v)
            p35 *= 3
        p5 *= 5
    return best


def raised_fade(n, fin, fout):
    """Envelope of n samples with raised-cosine fade-in/out (in samples)."""
    e = np.ones(n)
    if fin > 0:
        e[:fin] = 0.5 - 0.5 * np.cos(np.pi * np.arange(fin) / fin)
    if fout > 0:
        e[n - fout:] *= 0.5 + 0.5 * np.cos(np.pi * np.arange(1, fout + 1) / fout)
    return e


def note_env(n, attack, hold, release):
    """Smooth attack, sustain until `hold` seconds, cos^2 release over `release` seconds."""
    t = tl(n)
    a = smooth01(t / max(attack, 1e-4))
    r = np.cos(0.5 * np.pi * np.clip((t - hold) / max(release, 1e-4), 0, 1)) ** 2
    return a * r


# ----------------------------------------------------------------------------------------------------------------------
# Filters (zero-phase spectral filters; a short-time version for filters that move over time)
# ----------------------------------------------------------------------------------------------------------------------
def lp(f, fc, order=2):
    return 1.0 / np.sqrt(1.0 + (f / fc) ** (2 * order))


def hp(f, fc, order=2):
    return 1.0 / np.sqrt(1.0 + (fc / np.maximum(f, 1e-3)) ** (2 * order))


def bp(f, fc, bw_oct):
    return np.exp(-0.5 * (np.log2(np.maximum(f, 1e-3) / fc) / bw_oct) ** 2)


def fft_filter(x, gain_fn, pad=0.25, circular=False):
    """Static zero-phase filter. circular=True keeps a looped signal seamless."""
    if circular:
        n = x.shape[-1]
        f = np.fft.rfftfreq(n, 1 / SR)
        return np.fft.irfft(np.fft.rfft(x, axis=-1) * gain_fn(f), n, axis=-1)
    n = x.shape[-1]
    p = ns(pad)
    N = fast_len(n + 2 * p)
    widths = [(0, 0)] * (x.ndim - 1) + [(p, N - n - p)]
    xp = np.pad(x, widths)
    f = np.fft.rfftfreq(N, 1 / SR)
    y = np.fft.irfft(np.fft.rfft(xp, axis=-1) * gain_fn(f), N, axis=-1)
    return y[..., p:p + n]


def tv_filter(x, shape_fn, nfft=2048, hop=512, chunk=256):
    """Time-varying filter by STFT analysis/resynthesis (Hann, 75% overlap).
    shape_fn(t[:,None], f[None,:]) -> gain, t in seconds from the start of x."""
    n = len(x)
    win = 0.5 - 0.5 * np.cos(TAU * np.arange(nfft) / nfft)
    xp = np.pad(x, (nfft, nfft + hop))
    nframes = 1 + (len(xp) - nfft) // hop
    view = np.lib.stride_tricks.sliding_window_view(xp, nfft)
    f = np.fft.rfftfreq(nfft, 1 / SR)
    y = np.zeros(len(xp))
    for c0 in range(0, nframes, chunk):
        idx = np.arange(c0, min(nframes, c0 + chunk))
        frames = view[idx * hop] * win
        tc = (idx * hop + nfft / 2 - nfft) / SR
        Y = np.fft.irfft(np.fft.rfft(frames, axis=1) * shape_fn(tc[:, None], f[None, :]), nfft, axis=1) * win
        for k, i in enumerate(idx):
            y[i * hop:i * hop + nfft] += Y[k]
    y /= (np.sum(win ** 2) / hop)
    return y[nfft:nfft + n]


def shaped_noise(r, dur, shape_fn, nfft=2048, hop=512):
    return tv_filter(r.standard_normal(ns(dur)), shape_fn, nfft, hop)


def static_noise(r, dur, gain_fn):
    return fft_filter(r.standard_normal(ns(dur)), gain_fn)


def circular_noise(r, n, gain_fn):
    """Noise that is exactly periodic over n samples (random-phase spectrum)."""
    f = np.fft.rfftfreq(n, 1 / SR)
    spec = (r.standard_normal(len(f)) + 1j * r.standard_normal(len(f))) * gain_fn(f)
    spec[0] = 0
    return rms_norm(np.fft.irfft(spec, n))


# ----------------------------------------------------------------------------------------------------------------------
# Reverb: convolution with a synthetic impulse response (decaying noise that darkens over time)
# ----------------------------------------------------------------------------------------------------------------------
def make_ir(rt60, seed, length=None, lp0=9000.0, lp1=1800.0, predelay=0.012):
    length = length or min(rt60 * 1.4, 9.0)
    n = ns(length)
    r = np.random.default_rng(seed)

    def shape(tc, f):
        tcc = np.clip(tc, 0, None)
        fc = lp0 * (lp1 / lp0) ** np.clip(tcc / length, 0, 1)
        return np.exp(-6.91 * tcc / rt60) * lp(f, fc, 1)

    ir = tv_filter(r.standard_normal(n), shape, nfft=1024, hop=256)
    ir *= smooth01(tl(n) / 0.004) * raised_fade(n, 0, n // 10)
    ir = np.concatenate([np.zeros(ns(predelay)), ir])
    return ir / np.sqrt(np.sum(ir ** 2))


def convolve(x, ir, n_out=None):
    n_out = n_out or len(x)
    N = fast_len(len(x) + len(ir))
    return np.fft.irfft(np.fft.rfft(x, N) * np.fft.rfft(ir, N), N)[:n_out]


def reverb(x, rt60, wet, seed=7, **kw):
    return x + wet * convolve(x, make_ir(rt60, seed, **kw))


# ----------------------------------------------------------------------------------------------------------------------
# Sound-effect building blocks (each returns a mono array normalised to peak 1)
# ----------------------------------------------------------------------------------------------------------------------
def metal_hit(r, modes, scale=1.0, tau_scale=1.0, transient=0.45, bright=3000.0):
    """Struck metal: inharmonic modes (freq, amp, decay) with a short filtered-noise strike."""
    dur = max(m[2] for m in modes) * tau_scale * 6 + 0.02
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    for f, a, tau in modes:
        f2 = f * scale * (1 + r.uniform(-0.012, 0.012))
        if f2 < 16000:
            y += a * np.exp(-t / (tau * tau_scale)) * np.sin(TAU * f2 * t + r.uniform(0, TAU))
    y = peak_norm(y)
    nb = ns(0.015)
    strike = peak_norm(fft_filter(r.standard_normal(nb), lambda f: bp(f, bright * scale, 1.3)))
    y[:nb] += transient * strike * np.exp(-tl(nb) / 0.0025)
    y *= smooth01(t / 0.0008)
    return peak_norm(y)


def thud(r, f0=90.0, f1=50.0, glide=0.06, tau=0.15, noise_amt=0.5, noise_lp=300.0):
    """Heavy low impact: a sine that drops in pitch plus a dull noise burst."""
    n = ns(tau * 6 + 0.05)
    t = tl(n)
    f = f1 + (f0 - f1) * np.exp(-t / glide)
    y = np.sin(phase_of(f, n)) * np.exp(-t / tau)
    nz = peak_norm(fft_filter(r.standard_normal(n), lambda F: lp(F, noise_lp, 2) * hp(F, 30, 1)))
    y = y + noise_amt * nz * np.exp(-t / (tau * 0.3))
    y *= smooth01(t / 0.002)
    return peak_norm(y)


def click(r, pitch=1.0):
    """One ratchet tooth / small mechanical click."""
    n = ns(0.05)
    t = tl(n)
    nz = peak_norm(fft_filter(r.standard_normal(n), lambda f: bp(f, 3600 * pitch, 1.0)))
    y = nz * np.exp(-t / 0.003)
    y += 0.35 * np.sin(TAU * 2300 * pitch * t) * np.exp(-t / 0.011)
    y += 0.30 * np.sin(TAU * 460 * pitch * t) * np.exp(-t / 0.009)
    y *= smooth01(t / 0.0004)
    return peak_norm(y)


def ratchet(r, buf, t0, count, rate, pitch=1.0, amp=1.0, accel=0.0):
    t = t0
    for k in range(count):
        place(buf, click(r, pitch * (1 + r.uniform(-0.05, 0.05))), t + r.uniform(-0.003, 0.003),
              amp * r.uniform(0.75, 1.0))
        t += 1.0 / (rate * (1 + accel * k))


def beep(r, f, dur, harm=(1.0, 0.18, 0.05), attack=0.012, release=0.06):
    n = ns(dur + release)
    t = tl(n)
    ph = TAU * f * t
    y = sum(a * np.sin((k + 1) * ph) for k, a in enumerate(harm))
    return peak_norm(y) * note_env(n, attack, dur, release)


def bell(r, f, decay=1.0, partials=None, length=None, attack=0.002):
    partials = partials or BELL_SOFT
    length = length or decay * 4.5
    n = ns(length)
    t = tl(n)
    y = np.zeros(n)
    for ratio, a, dk in partials:
        if f * ratio < 16000:
            y += a * np.exp(-t / (decay * dk)) * np.sin(TAU * f * ratio * t + r.uniform(0, TAU))
    y *= smooth01(t / attack) * raised_fade(n, 0, n // 8)
    return y


BELL_SOFT = [(1.0, 1.0, 1.0), (2.0, 0.30, 0.5), (3.0, 0.10, 0.32), (4.06, 0.06, 0.22)]
BELL_GLASS = [(1.0, 1.0, 1.0), (2.0, 0.22, 0.6), (3.0, 0.07, 0.4), (4.07, 0.05, 0.28), (5.94, 0.025, 0.16)]
BELL_VIBE = [(1.0, 1.0, 1.0), (4.0, 0.22, 0.25), (10.0, 0.05, 0.08)]


# ----------------------------------------------------------------------------------------------------------------------
# Sound effects
# ----------------------------------------------------------------------------------------------------------------------
BIG_MODES = [(142, 1.0, 0.25), (317, 0.6, 0.18), (596, 0.42, 0.12), (1043, 0.25, 0.07), (1790, 0.15, 0.045),
             (2710, 0.08, 0.03)]
LATCH_MODES = [(180, 1.0, 0.28), (431, 0.6, 0.2), (788, 0.45, 0.14), (1290, 0.3, 0.09), (2050, 0.2, 0.05),
               (3120, 0.1, 0.03)]
PANEL_MODES = [(232, 0.9, 0.12), (520, 1.0, 0.1), (911, 0.6, 0.07), (1460, 0.4, 0.05), (2380, 0.25, 0.03)]


def sfx_airlock_cycle(r):
    dur = 3.3
    n = ns(dur)
    t = tl(n)
    cut = 2.62
    fc = lambda tc: 900 * 2 ** (2.0 * smooth01(tc / 2.6))
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, fc(tc), 0.9)
                                 + 0.3 * hp(f, 4500, 2) * lp(f, 11000, 2)))
    env = (0.25 + 0.75 * smooth01(t / 2.4) ** 1.3) * smooth01(t / 0.05)
    env *= np.where(t < cut, 1.0, np.exp(-(t - cut) / 0.05))
    flutter = 1 + 0.12 * np.sin(TAU * 7.3 * t) + 0.07 * np.sin(TAU * 13.1 * t + 1.0)
    y = 0.55 * hiss * env * flutter
    rumble = rms_norm(static_noise(r, dur, lambda f: lp(f, 220, 2) * hp(f, 40, 1)))
    y += 0.35 * rumble * env
    whistle_f = 1650 + 260 * smooth01(t / 2.6)
    y += 0.05 * np.sin(phase_of(whistle_f, n)) * env * (0.6 + 0.4 * np.sin(TAU * 3.1 * t))
    place(y, 2.4 * metal_hit(r, BIG_MODES, scale=1.0), cut)
    place(y, 1.8 * thud(r, 95, 55, tau=0.12), cut)
    place(y, 0.8 * click(r, 0.8), cut - 0.03)
    return reverb(y, 0.6, 0.18, seed=11, lp0=7000, lp1=2500)


def sfx_airlock_door(r):
    dur = 1.05
    n = ns(dur)
    t = tl(n)
    burst = rms_norm(static_noise(r, dur, lambda f: bp(f, 2200, 1.1) + 0.25 * hp(f, 5000, 2) * lp(f, 12000, 2)))
    y = 0.6 * burst * (np.exp(-t / 0.13) * smooth01(t / 0.006) + 0.25 * note_env(n, 0.02, 0.45, 0.1))
    slide = rms_norm(static_noise(r, dur, lambda f: bp(f, 380, 1.0)))
    slide_env = note_env(n, 0.08, 0.5, 0.08) * smooth01((t - 0.03) / 0.05)
    y += 0.4 * slide * slide_env
    motor_f = 95 + 30 * smooth01(t / 0.5)
    ph = phase_of(motor_f, n)
    y += 0.3 * (np.sin(ph) + 0.4 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)) * slide_env
    place(y, 1.3 * thud(r, 120, 70, tau=0.07, noise_amt=0.4), 0.58)
    place(y, 0.9 * metal_hit(r, PANEL_MODES, scale=1.4, tau_scale=0.6), 0.58)
    return reverb(y, 0.45, 0.14, seed=12, lp0=7000, lp1=2500)


def sfx_machine_hum(r):
    """Exact 2 s loop: 60 Hz harmonics (+ a 0.5 Hz beat), fan noise, faint coil whine."""
    n = 2 * SR
    t = tl(n)
    y = np.zeros(n)
    for h, a in [(1, 0.7), (2, 1.0), (3, 0.35), (4, 0.28), (5, 0.08), (6, 0.12), (8, 0.04)]:
        y += a * np.sin(TAU * 60 * h * t + r.uniform(0, TAU))
    y += 0.25 * np.sin(TAU * 120.5 * t)
    y = rms_norm(y)
    fan = circular_noise(r, n, lambda f: lp(f, 900, 1) * hp(f, 90, 2))
    y += 0.35 * fan * (1 + 0.15 * np.sin(TAU * 1.5 * t))
    y += 0.03 * np.sin(TAU * 2400 * t) * (1 + 0.5 * np.sin(TAU * 1.0 * t))
    y *= 1 + 0.06 * np.sin(TAU * 0.5 * t)
    return y


def sfx_launch_ignition(r):
    dur = 3.7
    n = ns(dur)
    t = tl(n)
    ign = 2.3
    spool = smooth01(t / ign)
    fw = 220 * (1 + 5.0 * spool ** 1.5)
    ph = phase_of(fw, n)
    whine_env = (0.35 + 0.65 * spool ** 1.2) * np.where(t < ign, 1.0, np.exp(-(t - ign) / 0.25))
    y = 0.22 * (np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)) * whine_env
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, 600 * 2 ** (2.3 * smooth01(tc / ign)), 1.0)))
    y += 0.25 * hiss * (0.15 + 0.85 * spool ** 2) * np.where(t < ign, 1.0, np.exp(-(t - ign) / 0.3))
    low = rms_norm(static_noise(r, dur, lambda f: lp(f, 150, 2) * hp(f, 25, 1)))
    y += 0.3 * low * (0.2 + 0.8 * spool ** 2)
    place(y, 0.9 * metal_hit(r, PANEL_MODES, scale=1.3, tau_scale=0.7), 0.0)
    place(y, 0.7 * click(r, 0.9), 0.04)
    # ignition
    place(y, 3.2 * thud(r, 72, 28, glide=0.15, tau=0.55, noise_amt=0.6, noise_lp=500), ign)
    post = t - ign
    burst = rms_norm(static_noise(r, dur, lambda f: lp(f, 1500, 2) * hp(f, 30, 1)))
    y += 1.1 * burst * np.where(post > 0, np.exp(-post / 0.35) * smooth01(post / 0.004), 0)
    crack = rms_norm(static_noise(r, dur, lambda f: hp(f, 2000, 2) * lp(f, 9000, 2)))
    y += 0.6 * crack * np.where(post > 0, np.exp(-post / 0.05), 0)
    rumble = rms_norm(shaped_noise(r, dur, lambda tc, f: lp(f, 380, 2) * hp(f, 25, 1) + 0.15 * bp(f, 900, 1.0)))
    y += 0.9 * rumble * smooth01(post / 0.15) * (0.55 + 0.45 * np.exp(-np.clip(post, 0, None) / 0.6))
    imp = np.zeros(n)
    k = r.poisson(60 * (dur - ign))
    pos = r.integers(ns(ign), n, size=k)
    imp[pos] = r.uniform(-1, 1, size=k)
    crackle = rms_norm(fft_filter(imp, lambda f: bp(f, 2400, 1.0)))
    y += 0.15 * crackle * np.where(post > 0, np.exp(-post / 1.0), 0)
    return reverb(y, 1.3, 0.2, seed=13, lp0=6000, lp1=1200)


def sfx_engine_roar(r):
    """Exact 4 s loop: circular noise bands, periodic modulations, circular crackle."""
    n = 4 * SR
    t = tl(n)
    base = circular_noise(r, n, lambda f: lp(f, 170, 2) * hp(f, 22, 2) + 0.35 * bp(f, 450, 1.2)
                          + 0.10 * bp(f, 1800, 1.4))
    mod = (1 + 0.16 * np.sin(TAU * 0.75 * t + r.uniform(0, TAU)) + 0.09 * np.sin(TAU * 3.25 * t + r.uniform(0, TAU))
           + 0.06 * np.sin(TAU * 8.5 * t + r.uniform(0, TAU)))
    y = base * mod
    imp = np.zeros(n)
    k = 160
    imp[r.integers(0, n, size=k)] = r.uniform(-1, 1, size=k)
    crackle = rms_norm(fft_filter(imp, lambda f: bp(f, 2500, 0.9), circular=True))
    y += 0.12 * crackle
    tone = np.sin(TAU * 42 * t) + 0.4 * np.sin(TAU * 84 * t + 0.7)
    y += 0.25 * tone * (1 + 0.2 * np.sin(TAU * 1.25 * t))
    return y


def sfx_touchdown(r):
    dur = 2.3
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    for t0, a in [(0.0, 1.0), (0.09, 0.6), (0.16, 0.4)]:
        place(y, a * 2.2 * thud(r, 85, 38, glide=0.07, tau=0.22, noise_amt=0.7, noise_lp=400), t0)
        place(y, a * 0.9 * metal_hit(r, [(196, .5, .18), (463, .35, .12), (811, .3, .09), (1377, .2, .05),
                                         (2210, .12, .03)], scale=1 + 0.05 * t0), t0)
    comp_f = 120 - 30 * smooth01(t / 0.45)
    ph = phase_of(comp_f, n)
    grit = rms_norm(static_noise(r, dur, lambda f: bp(f, 700, 1.0)))
    comp_env = note_env(n, 0.04, 0.4, 0.12) * smooth01((t - 0.04) / 0.04)
    y += 0.25 * (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.4 * grit) * comp_env
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, 4200 - 1200 * smooth01((tc - 0.35) / 1.5), 1.0)))
    hiss_env = smooth01((t - 0.33) / 0.05) * np.exp(-np.clip(t - 0.38, 0, None) / 0.65)
    y += 0.4 * hiss * hiss_env
    return reverb(y, 0.9, 0.15, seed=14, lp0=6000, lp1=1500)


def sfx_docking_clamp(r):
    dur = 2.5
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    for t0, sc, a in [(0.0, 1.0, 1.0), (0.17, 1.12, 0.85), (0.44, 0.89, 1.0)]:
        place(y, a * 1.6 * metal_hit(r, LATCH_MODES, scale=sc), t0)
        place(y, a * 1.3 * thud(r, 105 * sc, 60 * sc, tau=0.1), t0)
    ratchet(r, y, 0.22, 4, 26, pitch=1.2, amp=0.35)
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, 3200 - 1000 * smooth01((tc - 0.6) / 1.5), 1.1)))
    hiss_env = smooth01((t - 0.62) / 0.06) * np.exp(-np.clip(t - 0.68, 0, None) / 0.55) * (
        1 + 0.1 * np.sin(TAU * 9 * t))
    y += 0.45 * hiss * hiss_env
    low = rms_norm(static_noise(r, dur, lambda f: lp(f, 250, 2) * hp(f, 40, 1)))
    y += 0.2 * low * hiss_env
    tick = np.sin(TAU * 2600 * tl(ns(0.6))) * np.exp(-tl(ns(0.6)) / 0.12) * smooth01(tl(ns(0.6)) / 0.001)
    place(y, 0.22 * tick, 2.05)
    return reverb(y, 0.7, 0.2, seed=15, lp0=7000, lp1=2200)


def sfx_oxygen_low(r):
    y = np.zeros(ns(1.0))
    place(y, beep(r, 880.0, 0.19), 0.0)
    place(y, beep(r, 659.26, 0.3), 0.26)
    return reverb(y, 0.5, 0.18, seed=16, lp0=8000, lp1=3000)


def sfx_oxygen_critical(r):
    y = np.zeros(ns(1.05))
    for k in range(8):
        f = 987.77 if k % 2 == 0 else 1318.51
        place(y, beep(r, f, 0.07, harm=(1.0, 0.3, 0.12), attack=0.006, release=0.03), k * 0.118)
    return reverb(y, 0.45, 0.15, seed=17, lp0=8000, lp1=3000)


def sfx_scanner_scan(r):
    dur = 1.6
    n = ns(dur)
    t = tl(n)
    fsw = lambda tt: 420 * (2400 / 420) ** smooth01(tt / 1.4)
    f = fsw(t)
    ph = phase_of(f, n)
    ph5 = phase_of(f * 1.5, n, 0.6)
    tone = np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.3 * np.sin(ph5)
    rate = 10 + 12 * smooth01(t / 1.4)
    gate = 0.5 + 0.5 * (0.5 + 0.5 * np.cos(phase_of(rate, n)))
    y = tone * gate
    air = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, fsw(tc), 0.45), nfft=1024, hop=256))
    y = rms_norm(y) + 0.25 * air
    y *= note_env(n, 0.08, 1.3, 0.28)
    return reverb(y, 0.6, 0.22, seed=18, lp0=9000, lp1=3000)


def sfx_scanner_complete(r):
    y = np.zeros(ns(1.4))
    place(y, bell(r, 1318.51, 0.5, length=1.3), 0.0)
    place(y, 0.9 * bell(r, 1975.53, 0.55, length=1.3), 0.09)
    place(y, 0.25 * bell(r, 2637.02, 0.35, length=1.0), 0.09)
    return reverb(y, 1.0, 0.25, seed=19, lp0=9000, lp1=3000)


def power_tone(r, dur, f_start, f_end, sweep, chord=(440.0, 659.26)):
    """Sweep up into a soft two-note 'powered' chord."""
    n = ns(dur)
    t = tl(n)
    f = f_start * (f_end / f_start) ** smooth01(t / sweep)
    ph = phase_of(f, n)
    y = (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.1 * np.sin(3 * ph)) * note_env(n, 0.03, sweep, 0.25)
    for k, fc in enumerate(chord):
        ch_env = smooth01((t - sweep * 0.8) / 0.15) * np.exp(-np.clip(t - sweep, 0, None) / 0.5)
        y += (0.55 - 0.15 * k) * np.sin(TAU * fc * t) * (1 + 0.08 * np.sin(TAU * 6 * t)) * ch_env
    return y * raised_fade(n, 0, ns(0.15))


def sfx_build_module(r):
    y = np.zeros(ns(2.9))
    ratchet(r, y, 0.0, 7, 22, pitch=1.0, amp=0.55)
    place(y, 1.0 * metal_hit(r, PANEL_MODES, scale=1.0), 0.36)
    place(y, 0.8 * thud(r, 110, 65, tau=0.08), 0.36)
    ratchet(r, y, 0.55, 6, 24, pitch=1.1, amp=0.5)
    place(y, 0.9 * metal_hit(r, PANEL_MODES, scale=1.15), 0.86)
    place(y, 0.6 * thud(r, 120, 70, tau=0.07), 0.86)
    place(y, 0.6 * metal_hit(r, PANEL_MODES, scale=0.9, tau_scale=0.8), 1.02)
    place(y, 0.45 * power_tone(r, 1.75, 110, 440, 0.5), 1.15)
    return reverb(y, 0.8, 0.18, seed=20, lp0=7000, lp1=2200)


def sfx_dismantle_module(r):
    n = ns(2.7)
    y = np.zeros(n)
    m = ns(0.9)
    t = tl(m)
    f = 440 * 2 ** (-1.8 * smooth01(t / 0.8) ** 1.3)
    ph = phase_of(f, m)
    down = (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.4 * np.sin(1.5 * ph)) * np.exp(-t / 0.35) * smooth01(t / 0.02)
    down += 0.4 * np.sin(TAU * 120 * t) * np.exp(-t / 0.25) * smooth01(t / 0.02)
    place(y, 0.5 * down * raised_fade(m, 0, ns(0.2)), 0.0)
    ratchet(r, y, 0.85, 6, 20, pitch=0.95, amp=0.5, accel=-0.04)
    place(y, 0.9 * metal_hit(r, PANEL_MODES, scale=0.95), 1.2)
    rel = rms_norm(static_noise(r, 0.4, lambda F: bp(F, 2600, 1.0)))
    place(y, 0.25 * rel * np.exp(-tl(len(rel)) / 0.08) * smooth01(tl(len(rel)) / 0.01), 1.22)
    ratchet(r, y, 1.4, 5, 18, pitch=0.9, amp=0.45, accel=-0.05)
    place(y, 0.95 * metal_hit(r, PANEL_MODES, scale=0.82), 1.75)
    place(y, 0.6 * thud(r, 100, 60, tau=0.08), 1.75)
    for k, dt in enumerate([0.0, 0.05, 0.11]):
        place(y, (0.45 - 0.1 * k) * metal_hit(r, PANEL_MODES, scale=2.2 + 0.3 * k, tau_scale=0.5), 2.05 + dt)
    return reverb(y, 0.8, 0.18, seed=21, lp0=7000, lp1=2200)


def sfx_refuel(r):
    dur = 2.3
    n = ns(dur)
    t = tl(n)
    flow = rms_norm(static_noise(r, dur, lambda f: lp(f, 900, 2) * hp(f, 80, 2)))
    flow_mod = 0.75 + 0.15 * np.sin(TAU * 3.1 * t) + 0.1 * np.sin(TAU * 5.7 * t + 1)
    y = 0.4 * flow * flow_mod
    bub = np.zeros(n)
    for rate, lo, hi, dmin, dmax, amp in [(38, 350, 1100, 0.025, 0.06, 0.5), (4, 150, 300, 0.08, 0.14, 0.9)]:
        tt = 0.05
        while tt < dur - 0.4:
            tt += r.exponential(1 / rate)
            f0 = np.exp(r.uniform(np.log(lo), np.log(hi)))
            d = r.uniform(dmin, dmax)
            m = ns(d * 3)
            tb = tl(m)
            fb = f0 * (1 + 2.2 * tb / d)
            b = np.sin(phase_of(fb, m)) * np.exp(-tb / (d / 2.5)) * smooth01(tb / 0.001)
            place(bub, amp * r.uniform(0.4, 1.0) * b, tt)
    y += 0.5 * rms_norm(bub)
    y += 0.15 * (np.sin(TAU * 48 * t) + 0.4 * np.sin(TAU * 96 * t))
    y *= raised_fade(n, ns(0.12), ns(0.4))
    return reverb(y, 0.4, 0.2, seed=22, lp0=5000, lp1=1500)


def sfx_charging(r):
    dur = 2.2
    n = ns(dur)
    t = tl(n)
    f = 260 * (1400 / 260) ** (smooth01(t / 2.0) ** 0.9)
    y = np.zeros(n)
    for cents, a in [(0, 1.0), (5, 0.6)]:
        ph = phase_of(f * 2 ** (cents / 1200), n, r.uniform(0, TAU))
        y += a * (np.sin(ph) + 0.33 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph) + 0.04 * np.sin(5 * ph))
    trem_rate = 6 + 12 * smooth01(t / 2.0)
    y *= 1 + 0.15 * np.sin(phase_of(trem_rate, n))
    y = rms_norm(y)
    crackle = rms_norm(static_noise(r, dur, lambda F: hp(F, 3000, 2) * lp(F, 9000, 2)))
    flicker = np.repeat(r.uniform(0.2, 1.0, size=n // 400 + 1), 400)[:n]
    y += 0.08 * crackle * flicker
    y += 0.35 * np.sin(TAU * 100 * t) * smooth01(t / 1.5)
    y *= (0.4 + 0.6 * smooth01(t / 1.9)) * note_env(n, 0.15, 1.98, 0.2)
    return reverb(y, 0.5, 0.15, seed=23, lp0=8000, lp1=2500)


def sfx_research_complete(r):
    y = np.zeros(ns(2.2))
    notes = [587.33, 739.99, 880.0]
    for k, f in enumerate(notes):
        place(y, (0.8 + 0.1 * k) * bell(r, f, 0.9, length=2.0), 0.13 * k)
    m = ns(1.9)
    t = tl(m)
    pad = sum(np.sin(TAU * f * t + r.uniform(0, TAU)) for f in notes) * note_env(m, 0.25, 1.1, 0.6)
    place(y, 0.18 * pad, 0.26)
    return reverb(y, 1.4, 0.3, seed=24, lp0=9000, lp1=2500)


def sfx_discovery(r):
    n = ns(2.7)
    y = np.zeros(n)
    t = tl(n)
    pad = np.zeros(n)
    for m in [60, 64, 67, 71, 74]:
        f = m2f(m)
        for cents in (-4, 4):
            ph = TAU * f * 2 ** (cents / 1200) * t + r.uniform(0, TAU)
            pad += np.sin(ph) + 0.2 * np.sin(2 * ph)
    pad *= note_env(n, 0.45, 1.6, 0.9)
    y += 0.12 * pad
    y += 0.35 * np.sin(TAU * m2f(36) * t) * note_env(n, 0.6, 1.4, 0.9)
    for k, m in enumerate([84, 86, 88, 91, 93, 96, 98, 100]):
        place(y, (0.55 - 0.03 * k) * bell(r, m2f(m), 0.45, partials=BELL_GLASS, length=1.4), 0.08 + 0.055 * k)
    air = rms_norm(shaped_noise(r, 2.7, lambda tc, f: bp(f, 2000 * 2 ** (1.5 * smooth01(tc / 1.2)), 0.6)))
    y += 0.08 * air * note_env(n, 0.3, 1.0, 1.0)
    return reverb(y, 2.0, 0.35, seed=25, lp0=9000, lp1=2500)


def sfx_hatch(r):
    dur = 2.9
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    spin_end = 1.45
    rot_rate = 7.0 - 3.0 * smooth01(t / spin_end)
    grind = rms_norm(static_noise(r, dur, lambda f: bp(f, 600, 1.3)))
    grind_env = note_env(n, 0.05, spin_end - 0.1, 0.15)
    y += 0.35 * grind * grind_env * (0.65 + 0.35 * np.sin(phase_of(rot_rate, n)))
    tt = 0.02
    gap = 0.09
    while tt < spin_end - 0.05:
        place(y, 0.5 * metal_hit(r, [(1200, 1.0, 0.04), (2710, 0.6, 0.03), (430, 0.5, 0.03)],
                                 scale=r.uniform(0.95, 1.05)), tt)
        tt += gap
        gap *= 1.06
    place(y, 2.3 * metal_hit(r, [(110, 1.0, 0.35), (263, 0.7, 0.28), (497, 0.5, 0.2), (812, 0.35, 0.13),
                                 (1240, 0.2, 0.08)], scale=1.0), 1.55)
    place(y, 2.0 * thud(r, 75, 40, tau=0.25, noise_amt=0.6), 1.55)
    hiss = rms_norm(static_noise(r, dur, lambda f: bp(f, 3000, 1.0)))
    y += 0.35 * hiss * smooth01((t - 1.66) / 0.04) * np.exp(-np.clip(t - 1.7, 0, None) / 0.35)
    return reverb(y, 0.9, 0.2, seed=26, lp0=6500, lp1=2000)


def sfx_transit_whoosh(r):
    dur = 4.6
    n = ns(dur)
    t = tl(n)
    peak = 2.6

    def fc(tc):
        x = np.clip(tc, 0, dur)
        rise = smooth01(x / peak)
        fall = smooth01((x - peak) / (dur - peak))
        return 250 * 2 ** (3.1 * rise - 2.1 * fall)

    nz = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, fc(tc), 1.1) + 0.45 * bp(f, fc(tc) * 2.3, 0.7)
                               + 0.3 * lp(f, 160, 2) * hp(f, 25, 1)))
    env = np.where(t < peak, 0.3 + 0.7 * np.sin(0.5 * np.pi * t / peak) ** 2,
                   np.cos(0.5 * np.pi * np.clip((t - peak) / (dur - peak), 0, 1)) ** 1.5)
    y = nz * env * (1 + 0.12 * np.sin(TAU * 0.55 * t) + 0.06 * np.sin(TAU * 2.3 * t))
    return reverb(y, 1.5, 0.15, seed=27, lp0=8000, lp1=2000)


# name -> (builder, level offset dB, seamless loop)
SFX = {
    'airlock_cycle': (sfx_airlock_cycle, 0.0, False),
    'airlock_door': (sfx_airlock_door, -1.0, False),
    'machine_hum': (sfx_machine_hum, -9.0, True),
    'launch_ignition': (sfx_launch_ignition, 1.0, False),
    'engine_roar': (sfx_engine_roar, -1.0, True),
    'touchdown': (sfx_touchdown, 0.0, False),
    'docking_clamp': (sfx_docking_clamp, 0.0, False),
    'oxygen_low': (sfx_oxygen_low, -3.0, False),
    'oxygen_critical': (sfx_oxygen_critical, -1.5, False),
    'scanner_scan': (sfx_scanner_scan, -4.0, False),
    'scanner_complete': (sfx_scanner_complete, -2.0, False),
    'build_module': (sfx_build_module, 0.0, False),
    'dismantle_module': (sfx_dismantle_module, 0.0, False),
    'refuel': (sfx_refuel, -2.0, False),
    'charging': (sfx_charging, -5.0, False),
    'research_complete': (sfx_research_complete, -2.0, False),
    'discovery': (sfx_discovery, -2.0, False),
    'hatch': (sfx_hatch, 0.0, False),
    'transit_whoosh': (sfx_transit_whoosh, -2.0, False),
}


# ----------------------------------------------------------------------------------------------------------------------
# Mastering and encoding
# ----------------------------------------------------------------------------------------------------------------------
def active_rms(x, win=0.05, floor_db=-20.0):
    """RMS over the parts of the sound within floor_db of its loudest window (so short and long sounds compare)."""
    p = x ** 2 if x.ndim == 1 else np.mean(x ** 2, axis=0)
    w = ns(win)
    k = len(p) // w
    if k < 2:
        return float(np.sqrt(np.mean(p)))
    frames = p[:k * w].reshape(k, w).mean(axis=1)
    sel = frames[frames >= frames.max() * 10 ** (floor_db / 10)]
    return float(np.sqrt(sel.mean()))


def limit(x, ceiling, window=0.03):
    """Look-ahead peak limiter: gain = smoothed minimum of ceiling/|x| (never exceeds the ceiling)."""
    w = max(1, ns(window) // 2)
    g = np.minimum(1.0, ceiling / np.maximum(np.abs(x), 1e-12))
    gmin = np.lib.stride_tricks.sliding_window_view(np.pad(g, (w, w), constant_values=1.0), 2 * w + 1).min(axis=1)
    k = np.hanning(w + 2)[1:-1]
    gs = np.convolve(np.pad(gmin, (w, w), mode='edge'), k / k.sum(), mode='same')[w:w + len(x)]
    return x * np.minimum(gs, 1.0)


def master_sfx(x, level_db, loop, max_reduction_db=4.0):
    x = x - x.mean()
    x = fft_filter(x, lambda f: hp(f, 28, 2), circular=loop)
    if not loop:
        thr = np.max(np.abs(x)) * db(-45)
        i = int(np.argmax(np.abs(x) > thr))
        x = x[max(0, i - ns(0.002)):]
        x = x * raised_fade(len(x), ns(0.0015), ns(0.04))
    g = db(SFX_LOUDNESS_DB + level_db) / active_rms(x)
    g = min(g, db(PEAK_CAP_DB + (0.0 if loop else max_reduction_db)) / np.max(np.abs(x)))
    x = x * g
    if not loop:
        x = limit(x, db(PEAK_CAP_DB - 0.2))
    return x * min(1.0, db(PEAK_CAP_DB) / np.max(np.abs(x)))


def master_music(st, fade_in=3.0, fade_out=9.0):
    st = fft_filter(st, lambda f: hp(f, 30, 2))
    st = st * raised_fade(st.shape[1], ns(fade_in), ns(fade_out))
    g = db(MUSIC_LOUDNESS_DB) / active_rms(st, win=0.5, floor_db=-25)
    g = min(g, db(PEAK_CAP_DB) / np.max(np.abs(st)))
    return st * g


def encode(x, path, quality, title=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    ch = 1 if x.ndim == 1 else x.shape[0]
    data = (x if x.ndim == 1 else x.T).astype('<f4').tobytes()
    cmd = ['ffmpeg', '-y', '-hide_banner', '-loglevel', 'error', '-f', 'f32le', '-ar', str(SR), '-ac', str(ch),
           '-i', '-', '-map_metadata', '-1', '-c:a', 'libvorbis', '-q:a', str(quality),
           '-fflags', '+bitexact', '-flags:a', '+bitexact']
    if title:
        cmd += ['-metadata', f'title={title}', '-metadata', 'artist=Starhaven (original soundtrack)']
    cmd.append(path)
    subprocess.run(cmd, input=data, check=True)


# ----------------------------------------------------------------------------------------------------------------------
# Music instruments (return mono or stereo arrays; levels are balanced later per stem)
# ----------------------------------------------------------------------------------------------------------------------
def pad_note(r, freq, dur, attack=2.5, release=3.5, nharm=8, bright=0.4, detune=6.0, voices=3, drift=0.0015,
             bright_curve=None, t_abs=0.0):
    """Warm additive pad: detuned voices of a soft saw-like spectrum (1/h * b^(h-1)), separate per channel."""
    n = ns(dur + release)
    t = tl(n)
    env = note_env(n, attack, dur, release)
    if bright_curve is not None:
        b = bright_curve(t + t_abs)
    else:
        b = bright * (0.85 + 0.15 * np.sin(TAU * t / r.uniform(7, 13) + r.uniform(0, TAU)))
    hmax = max(1, min(nharm, int(11000 / freq)))
    bpow = [np.ones(n)]
    for h in range(1, hmax):
        bpow.append(bpow[-1] * b)
    out = np.zeros((2, n))
    for ch in range(2):
        for v in range(voices):
            cents = detune * (v - (voices - 1) / 2) + r.uniform(-1.5, 1.5)
            lfo = 1 + drift * np.sin(TAU * r.uniform(0.07, 0.21) * t + r.uniform(0, TAU))
            ph = phase_of(freq * 2 ** (cents / 1200) * lfo, n, r.uniform(0, TAU))
            for h in range(1, hmax + 1):
                out[ch] += (1.0 / h) * bpow[h - 1] * np.sin(h * ph + r.uniform(0, TAU))
    return out * env / voices


def ep_note(r, freq, dur, vel=0.7):
    """Soft FM electric piano."""
    rel = 0.45
    tau = 1.9 * (261.6 / freq) ** 0.35
    n = ns(min(dur, tau * 4) + rel)
    t = tl(n)
    idx = (0.25 + 1.5 * vel) * np.exp(-t / 0.35) + 0.2
    mod = np.sin(TAU * freq * t + r.uniform(0, TAU))
    y = np.sin(TAU * freq * t + idx * mod + r.uniform(0, TAU))
    y += 0.12 * np.sin(TAU * 2 * freq * t) * np.exp(-t / 0.5)
    y *= np.exp(-t / tau) * note_env(n, 0.003, n / SR - rel, rel)
    return vel * y


def pluck_note(r, freq, vel=0.7, tau=0.8, bright=0.55, nharm=10, length=None):
    length = length or tau * 4
    n = ns(length)
    t = tl(n)
    y = np.zeros(n)
    for h in range(1, nharm + 1):
        fh = freq * h * (1 + 0.0003 * h * h)
        if fh > 14000:
            break
        y += h ** -1.0 * bright ** (h - 1) * np.exp(-t / (tau / (1 + 0.9 * (h - 1)))) * np.sin(TAU * fh * t
                                                                                              + r.uniform(0, TAU))
    y *= smooth01(t / 0.002) * raised_fade(n, 0, n // 6)
    return vel * y


def flute_note(r, freq, dur, attack=0.2, release=0.8, vib=0.0045, breath=0.05):
    n = ns(dur + release)
    t = tl(n)
    vibd = vib * smooth01((t - 0.35) / 0.6)
    f = freq * (1 + vibd * np.sin(TAU * 5.1 * t + r.uniform(0, TAU))) * (
        1 + 0.0012 * np.sin(TAU * 0.3 * t + r.uniform(0, TAU)))
    ph = phase_of(f, n, r.uniform(0, TAU))
    y = np.sin(ph) + 0.2 * np.sin(2 * ph) + 0.07 * np.sin(3 * ph) + 0.025 * np.sin(4 * ph)
    nz = fft_filter(r.standard_normal(n), lambda F: bp(F, freq, 0.3) + 0.4 * bp(F, freq * 2, 0.3), pad=0.05)
    y = y + breath * 3.0 * rms_norm(nz) * np.sqrt(np.mean(y ** 2))
    swell = 1 + 0.1 * smooth01(t / max(dur, 0.1))
    return y * note_env(n, attack, dur, release) * swell


def sub_note(r, freq, dur, attack=1.0, release=2.0):
    n = ns(dur + release)
    t = tl(n)
    ph = TAU * freq * t + r.uniform(0, TAU)
    return (np.sin(ph) + 0.22 * np.sin(2 * ph) + 0.06 * np.sin(3 * ph)) * note_env(n, attack, dur, release)


def soft_kick(r, f0=72.0, f1=46.0):
    n = ns(0.7)
    t = tl(n)
    f = f1 + (f0 - f1) * np.exp(-t / 0.03)
    return np.sin(phase_of(f, n)) * np.exp(-t / 0.16) * smooth01(t / 0.004)


def string_note(r, freq, dur, attack=1.4, release=2.5):
    """Bowed-string-like lead: two-voice pad with gentle vibrato, mono."""
    n = ns(dur + release)
    t = tl(n)
    vib = 1 + 0.004 * smooth01((t - 0.6) / 1.0) * np.sin(TAU * 4.8 * t + r.uniform(0, TAU))
    y = np.zeros(n)
    for cents in (-3, 3):
        ph = phase_of(freq * 2 ** (cents / 1200) * vib, n, r.uniform(0, TAU))
        for h in range(1, 9):
            if freq * h > 10000:
                break
            y += (1.0 / h) * 0.5 ** (h - 1) * np.sin(h * ph + r.uniform(0, TAU))
    return y * note_env(n, attack, dur, release)


def pingpong(st, delay, fb=0.4, taps=5, lpf=3200.0):
    mono = st.mean(axis=0)
    n = st.shape[1]
    d = ns(delay)
    wet = np.zeros((2, n))
    for k in range(1, taps + 1):
        sh = k * d
        if sh >= n:
            break
        wet[k % 2, sh:] += fb ** k * mono[:n - sh]
    return st + fft_filter(wet, lambda f: lp(f, lpf, 1) * hp(f, 150, 1))


# ----------------------------------------------------------------------------------------------------------------------
# Song scaffolding
# ----------------------------------------------------------------------------------------------------------------------
class Song:
    def __init__(self, name, dur, bpm=None):
        self.name = name
        self.n = ns(dur)
        self.dur = dur
        self.r = rng_for(name)
        self.beat = 60.0 / bpm if bpm else 1.0
        self.stems = {}

    def stem(self, name, target_db, send):
        if name not in self.stems:
            self.stems[name] = [np.zeros((2, self.n), np.float32), send, target_db]
        return self.stems[name][0]

    def add(self, stem, sig, t0, pan=0.0, gain=1.0):
        buf = self.stems[stem][0]
        if sig.ndim == 1:
            th = (pan + 1) * np.pi / 4
            sig = np.vstack([np.cos(th) * sig, np.sin(th) * sig]) * np.sqrt(2)
        else:
            sig = sig * np.array([[min(1.0, 1 - pan)], [min(1.0, 1 + pan)]])
        place(buf, sig * gain, t0)

    def render(self, rt60=4.5, wet=1.0, seeds=(101, 202)):
        dry = np.zeros((2, self.n))
        send = np.zeros((2, self.n))
        for name, (buf, s, tdb) in self.stems.items():
            a = active_rms(buf, win=0.5, floor_db=-30)
            if a <= 0:
                continue
            g = db(tdb) / a
            dry += g * buf
            send += (g * s) * buf
        irl = make_ir(rt60, seeds[0], length=rt60 * 1.3, lp0=8000, lp1=1400, predelay=0.03)
        irr = make_ir(rt60, seeds[1], length=rt60 * 1.3, lp0=8000, lp1=1400, predelay=0.037)
        dry[0] += wet * convolve(send[0], irl, self.n)
        dry[1] += wet * convolve(send[1], irr, self.n)
        return dry


def timeline(chords, beat, start=0.0):
    """chords: (bass, voices, beats) -> list of (t0, dur, bass, voices)."""
    out = []
    t = start
    for bass, voices, beats in chords:
        out.append((t, beats * beat, bass, voices))
        t += beats * beat
    return out


def chord_at(tline, t):
    for t0, d, bass, voices in tline:
        if t0 <= t < t0 + d:
            return bass, voices
    return tline[-1][2], tline[-1][3]


def merged(tline, key):
    """Per voice: [t0, t1, midi] segments; repeated pitches across chords are held, not re-struck."""
    segs = {}
    for t0, d, bass, voices in tline:
        notes = [bass] if key == 'bass' else voices
        for i, m in enumerate(notes):
            lst = segs.setdefault(i, [])
            if lst and lst[-1][2] == m and abs(lst[-1][1] - t0) < 1e-6:
                lst[-1][1] = t0 + d
            else:
                lst.append([t0, t0 + d, m])
    return [segs[i] for i in sorted(segs)]


def render_pad(song, stem, tline, lead_in=0.5, attack=2.2, release=3.0, octave=0, spread=0.5, until=None, **kw):
    voices = merged(tline, 'voices')
    pans = np.linspace(-spread, spread, len(voices))
    for i, segs in enumerate(voices):
        for t0, t1, m in segs:
            s = max(0.0, t0 - lead_in)
            end = t1 if until is None else min(t1, until)
            song.add(stem, pad_note(song.r, m2f(m + 12 * octave), end - s + 0.15, attack, release, **kw), s,
                     pan=pans[i])


def render_bass(song, stem, tline, octave=0, attack=1.2, release=2.0):
    for t0, t1, m in merged(tline, 'bass')[0]:
        s = max(0.0, t0 - 0.2)
        song.add(stem, sub_note(song.r, m2f(m + 12 * octave), t1 - s, attack, release), s)


def render_melody(song, stem, notes, inst, pan=0.0, t_off=0.0, **kw):
    for b, m, ln in notes:
        t0 = t_off + b * song.beat
        song.add(stem, inst(song.r, m2f(m), ln * song.beat, **kw), t0, pan=pan)


def wind_layer(song, stem, base=420.0, depth=0.9, gain_lp=3000.0, seeds=(1, 2), nfft=4096, hop=1024):
    for ch in range(2):
        r = np.random.default_rng(zlib.crc32(song.name.encode()) + seeds[ch])
        p1, p2, p3 = r.uniform(0, TAU, 3)

        def shape(tc, f):
            fc = base * 2 ** (depth * np.sin(TAU * tc / 31 + p1) + 0.35 * np.sin(TAU * tc / 11.3 + p2))
            return (bp(f, fc, 0.9) + 0.25 * lp(f, 250, 1)) * lp(f, gain_lp, 1)

        nz = tv_filter(r.standard_normal(song.n), shape, nfft, hop)
        t = tl(song.n)
        gust = 0.55 + 0.45 * np.sin(TAU * t / 23.0 + p3) ** 2
        buf = song.stem(stem, 0, 0)
        buf[ch] += (rms_norm(nz) * gust).astype(np.float32)


# ----------------------------------------------------------------------------------------------------------------------
# The six tracks
# ----------------------------------------------------------------------------------------------------------------------
def track_regolith():
    """Moon: sparse, cold, wide. D minor / Dorian, open voicings, glass bells over wind."""
    song = Song('regolith', 146.0)
    r = song.r
    CH = [(38, [57, 64, 65, 69]), (34, [57, 62, 65, 69]), (31, [57, 62, 65, 70]), (36, [55, 62, 64, 69]),
          (38, [57, 64, 65, 69]), (41, [57, 60, 64, 67]), (34, [57, 62, 64, 65]), (33, [57, 62, 64, 69]),
          (38, [57, 62, 64, 69]), (34, [57, 62, 65, 69]), (31, [57, 62, 65, 70]), (36, [55, 62, 64, 69]),
          (38, [57, 64, 65, 69])]
    lens = [10.5] * 12 + [14.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(CH, lens)], 1.0)
    song.stem('pad', -20, 0.55)
    song.stem('sub', -26, 0.1)
    song.stem('glass', -33, 0.8)
    song.stem('bells', -25, 0.9)
    song.stem('wind', -31, 0.3)
    render_pad(song, 'pad', tline, attack=3.5, release=4.5, nharm=6, bright=0.28, detune=4.0, voices=2, spread=0.7)
    render_bass(song, 'sub', tline, octave=0, attack=2.5, release=3.0)
    for t0, d, bass, voices in tline:
        top = max(voices)
        for m, a, pan in [(top + 12, 1.0, -0.6), (top + 19, 0.5, 0.6)]:
            n = ns(d + 4)
            sig = np.sin(TAU * m2f(m) * tl(n) + r.uniform(0, TAU)) * note_env(n, 4.0, d, 4.0) * a
            song.add('glass', sig, t0 + 1.0, pan=pan)
    motifs = [(42.5, [81, 76, 77, 74], 1.4), (63.8, [81, 77, 76, 74], 1.5), (127.0, [81, 76, 77, 74, 69], 1.8)]
    busy = []
    for t0, notes, gap in motifs:
        for k, m in enumerate(notes):
            song.add('bells', bell(r, m2f(m), 1.8, BELL_GLASS, length=6.0), t0 + k * gap,
                     pan=-0.35 + 0.7 * k / max(1, len(notes) - 1), gain=0.75 if k else 0.85)
        busy.append((t0 - 4, t0 + gap * len(notes) + 3))
    t = 6.0
    while t < 136:
        if not any(a <= t <= b for a, b in busy):
            _, voices = chord_at(tline, t)
            cands = sorted({m + 12 * o for m in voices for o in (1, 2) if 72 <= m + 12 * o <= 91})
            m = cands[r.integers(len(cands))]
            song.add('bells', bell(r, m2f(m), r.uniform(1.4, 2.2), BELL_GLASS, length=6.0), t,
                     pan=r.uniform(-0.85, 0.85), gain=r.uniform(0.35, 0.7))
        t += r.uniform(2.8, 6.5)
    wind_layer(song, 'wind', base=420, depth=0.9)
    return song.render(rt60=6.0), 'Regolith'


def track_earthrise():
    """Moon: warmer, hopeful. F major, slow rising flute melody, electric-piano arpeggios in the second half."""
    song = Song('earthrise', 136.0, bpm=66)
    r = song.r
    CH = [(41, [57, 60, 64, 67], 8), (40, [55, 62, 64, 67], 8), (38, [57, 60, 65, 69], 8), (34, [57, 60, 62, 65], 8),
          (45, [57, 60, 64, 65], 8), (43, [58, 62, 65, 69], 8), (34, [57, 62, 64, 65], 8), (36, [55, 60, 65, 67], 4),
          (36, [55, 60, 64, 67], 4), (41, [60, 64, 67, 69], 8), (45, [60, 64, 67, 72], 8), (34, [60, 62, 65, 69], 8),
          (36, [60, 64, 65, 69], 8), (38, [57, 60, 64, 65], 8), (43, [58, 62, 65, 69], 8), (34, [57, 62, 65, 69], 8),
          (36, [58, 60, 65, 67], 4), (36, [58, 60, 64, 67], 4), (41, [57, 60, 64, 67], 12)]
    tline = timeline(CH, song.beat)
    song.stem('pad', -20, 0.5)
    song.stem('sub', -25, 0.1)
    song.stem('lead', -21, 0.45)
    song.stem('ep', -27, 0.5)
    song.stem('twinkle', -32, 0.9)
    render_pad(song, 'pad', tline, attack=2.5, release=3.5, nharm=8, bright=0.42, detune=7.0, voices=3)
    render_bass(song, 'sub', tline, attack=1.5)
    MEL = [(16, 69, 2), (18, 72, 1), (19, 74, 3),
           (24, 77, 3), (27, 76, 1), (28, 74, 2), (30, 72, 2),
           (32, 72, 4), (36, 69, 2),
           (40, 70, 2), (42, 74, 2), (44, 77, 2), (46, 76, 2),
           (48, 74, 6),
           (56, 77, 3), (59, 76, 5),
           (66, 81, 3), (69, 79, 1), (70, 77, 2),
           (72, 76, 4), (76, 79, 2), (78, 81, 2),
           (80, 84, 3), (83, 81, 1), (84, 77, 4),
           (88, 79, 2), (90, 81, 2), (92, 84, 4),
           (96, 86, 3), (99, 84, 1), (100, 81, 4),
           (104, 82, 2), (106, 81, 2), (108, 79, 4),
           (112, 77, 6), (118, 74, 2),
           (120, 79, 2), (122, 77, 2), (124, 76, 4),
           (128, 77, 8)]
    render_melody(song, 'lead', MEL, flute_note, pan=0.1)
    pattern = [(0, 0, 0.6), (1.0, 2, 0.4), (1.5, 1, 0.35), (2.5, 3, 0.45), (4, 1, 0.5), (5, 3, 0.38),
               (5.5, 2, 0.33), (6.5, 0, 0.4)]
    for t0, d, bass, voices in tline:
        if t0 < 64 * song.beat - 1e-6:
            continue
        nb = int(round(d / song.beat))
        notes = sorted(voices)
        for pb, idx, vel in pattern:
            if pb >= nb or r.random() < 0.15:
                continue
            song.add('ep', ep_note(r, m2f(notes[idx] + 12), 1.2 * song.beat, vel), t0 + pb * song.beat
                     + r.uniform(-0.01, 0.01), pan=-0.4 + 0.25 * idx)
    for k, (b, m) in enumerate([(70, 89), (84, 91), (93, 96), (101, 93), (115, 89), (130, 96), (134, 91)]):
        song.add('twinkle', bell(r, m2f(m), 1.6, BELL_GLASS, length=5.0), b * song.beat,
                 pan=0.7 if k % 2 else -0.7, gain=0.7)
    return song.render(rt60=4.5), 'Earthrise'


def track_low_orbit():
    """Orbit: floating arpeggio over a pad. A major with Lydian colour; arps phase against the bar."""
    song = Song('low_orbit', 146.0, bpm=84)
    r = song.r
    Amaj9 = (33, [56, 59, 61, 64])
    Fsm9 = (42, [57, 61, 64, 68])
    Dmaj9 = (38, [57, 61, 64, 68])
    Esus = (40, [57, 59, 64, 69])
    E = (40, [56, 59, 64, 68])
    Csm7 = (37, [56, 59, 64, 68])
    Bm9 = (35, [57, 61, 62, 66])
    DoverFs = (42, [57, 61, 62, 66])
    E69 = (40, [56, 59, 61, 66])
    AoverCs = (37, [56, 59, 61, 64])
    Eadd9 = (40, [56, 59, 64, 66])

    def c(ch, beats=8):
        return (ch[0], ch[1], beats)

    secA = [c(Amaj9), c(Fsm9), c(Dmaj9), c(Esus, 4), c(E, 4), c(Csm7), c(Bm9), c(DoverFs), c(E69)]
    secB = [c(Fsm9), c(Dmaj9), c(AoverCs), c(Eadd9), c(Fsm9), c(Bm9), c(Dmaj9), c(Esus, 4), c(E, 4)]
    secC = [c(Amaj9), c(Dmaj9), c(Fsm9), c(Csm7), c(Dmaj9), c(Bm9), c(Esus, 4), c(E, 4), c(Amaj9, 12)]
    tline = timeline(secA + secB + secC, song.beat)
    song.stem('pad', -21, 0.55)
    song.stem('sub', -26, 0.1)
    song.stem('arp', -23, 0.45)
    song.stem('bell', -27, 0.8)
    song.stem('air', -36, 0.3)
    render_pad(song, 'pad', tline, attack=2.5, release=3.5, nharm=7, bright=0.36, detune=8.0, voices=3, spread=0.6)
    render_bass(song, 'sub', tline, octave=0)
    arp = np.zeros((2, song.n))
    patterns = {0: [0, 2, 4, 1, 3, 5], 1: [0, 3, 1, 4, 2], 2: [5, 3, 4, 2, 0, 1, 3, 2]}
    sec_starts = [0, 64, 128]
    total_beats = 196
    step = 0
    last_sec = -1
    for k in range(0, total_beats * 2 - 4):
        b = k / 2.0
        sec = 2 if b >= 128 else (1 if b >= 64 else 0)
        if sec != last_sec:
            step = 0
            last_sec = sec
        t = b * song.beat
        _, voices = chord_at(tline, t + 1e-6)
        v = sorted(voices)
        notes = [m + 12 for m in v] + [v[1] + 24, v[2] + 24]
        pat = patterns[sec]
        m = notes[pat[step % len(pat)]]
        step += 1
        if b < 4 or r.random() < 0.1:
            continue
        level = smooth01((b - 4) / 12) * (1 - 0.45 * np.sin(np.pi * np.clip((b - 64) / 64, 0, 1)))
        level *= 1 - smooth01((b - 184) / 10)
        vel = (0.55 + 0.2 * np.sin(TAU * k / 13.0) + r.uniform(-0.06, 0.06)) * level
        if vel <= 0.01:
            continue
        sig = pluck_note(r, m2f(m), vel, tau=0.7, bright=0.5, length=2.2)
        th = (np.sin(TAU * k / 9.0) * 0.45 + 1) * np.pi / 4
        place(arp, np.vstack([np.cos(th) * sig, np.sin(th) * sig]), t + r.uniform(-0.006, 0.006))
    arp = pingpong(arp, 0.75 * song.beat, fb=0.42, taps=6)
    song.stems['arp'][0] += arp.astype(np.float32)
    BELLS = [(128, 80), (130, 76), (132, 83), (136, 81), (138, 80), (140, 76), (144, 80), (146, 81), (148, 85),
             (152, 80), (154, 76), (160, 81), (162, 78), (168, 73), (170, 78), (172, 74), (176, 76), (178, 81),
             (180, 80), (184, 76), (186, 80), (188, 81)]
    for k, (b, m) in enumerate(BELLS):
        song.add('bell', bell(r, m2f(m), 1.6, BELL_SOFT, length=6.0), b * song.beat, pan=0.3 * np.sin(k),
                 gain=0.6 + 0.1 * np.cos(k * 1.7))
    for t0, d, bass, voices in tline[9:18]:
        n = ns(d + 3)
        sig = np.sin(TAU * m2f(max(voices) + 12) * tl(n) + r.uniform(0, TAU)) * note_env(n, 2.5, d, 3.0) * 0.5
        song.add('bell', sig, t0, pan=-0.5)
    wind_layer(song, 'air', base=2200, depth=0.6, gain_lp=9000, seeds=(5, 6))
    return song.render(rt60=4.8), 'Low Orbit'


def track_station_lights():
    """Orbit: warm, homely. D-flat major, rolled electric-piano chords, vibraphone melody."""
    song = Song('station_lights', 137.0, bpm=72)
    r = song.r
    Dbmaj9 = (37, [60, 63, 65, 68])
    CH = [(*Dbmaj9, 8), (34, [60, 61, 65, 68], 8), (42, [58, 61, 65, 68], 8), (44, [58, 61, 63, 66], 8),
          (41, [60, 61, 65, 68], 8), (39, [58, 61, 65, 66], 8), (44, [58, 60, 65, 66], 8), (*Dbmaj9, 8),
          (42, [58, 60, 65, 68], 8), (41, [56, 60, 63, 68], 8), (34, [56, 60, 61, 65], 8), (39, [58, 61, 65, 66], 8),
          (44, [58, 61, 63, 66], 8), (44, [58, 60, 63, 66], 8), (*Dbmaj9, 8), (34, [60, 61, 65, 68], 8),
          (42, [58, 61, 65, 68], 8), (42, [57, 61, 63, 66], 8), (*Dbmaj9, 12)]
    tline = timeline(CH, song.beat)
    song.stem('pad', -24, 0.5)
    song.stem('ep', -21, 0.4)
    song.stem('bass', -25, 0.1)
    song.stem('vibes', -22, 0.55)
    song.stem('lights', -34, 0.9)
    render_pad(song, 'pad', tline, attack=3.0, release=3.5, nharm=6, bright=0.35, detune=6.0, voices=2)
    for t0, d, bass, voices in tline:
        nb = int(round(d / song.beat))
        notes = sorted(voices)
        hits = [(0, notes, 0.62)]
        if nb >= 8:
            hits.append((3.5, notes[1:], 0.42))
            if r.random() < 0.6:
                hits.append((6, notes[2:], 0.36))
        for pb, ns_, vel in hits:
            for k, m in enumerate(ns_):
                song.add('ep', ep_note(r, m2f(m), 3 * song.beat, vel * r.uniform(0.9, 1.05)),
                         t0 + pb * song.beat + 0.028 * k + r.uniform(0, 0.006), pan=-0.35 + 0.22 * k)
        song.add('bass', sub_note(r, m2f(bass + 12), min(d, 7.5 * song.beat), attack=0.08, release=0.8), t0)
    MEL = [(16, 73, 1), (17, 77, 1), (18, 80, 4),
           (24, 78, 2), (26, 75, 2), (28, 73, 4),
           (32, 72, 2), (34, 73, 1), (35, 77, 5),
           (40, 78, 2), (42, 77, 1), (43, 73, 3), (46, 70, 2),
           (48, 72, 3), (51, 75, 5),
           (58, 80, 2), (60, 77, 4),
           (64, 82, 3), (67, 80, 1), (68, 77, 4),
           (72, 80, 2), (74, 75, 2), (76, 72, 4),
           (80, 73, 2), (82, 77, 2), (84, 80, 2), (86, 84, 2),
           (88, 85, 3), (91, 82, 1), (92, 78, 4),
           (96, 80, 4), (100, 75, 4),
           (104, 72, 4), (108, 75, 2), (110, 78, 2),
           (112, 77, 6), (118, 80, 2),
           (120, 84, 3), (123, 80, 1), (124, 77, 4),
           (128, 82, 3), (131, 80, 1), (132, 77, 4),
           (136, 81, 3), (139, 78, 1), (140, 75, 4),
           (144, 73, 4), (148, 80, 4)]
    for b, m, ln in MEL:
        sig = bell(r, m2f(m), 1.4, BELL_VIBE, length=max(3.0, ln * song.beat + 1.5))
        tm = tl(len(sig))
        sig *= 1 + 0.28 * np.sin(TAU * 4.6 * tm)
        song.add('vibes', sig, b * song.beat, pan=0.2)
    t = 10.0
    while t < 125:
        _, voices = chord_at(tline, t)
        m = sorted(voices)[r.integers(4)] + 24
        song.add('lights', bell(r, m2f(m), 1.2, BELL_GLASS, length=4.0), t, pan=r.uniform(-0.8, 0.8),
                 gain=r.uniform(0.4, 0.8))
        t += r.uniform(5, 11)
    return song.render(rt60=3.8), 'Station Lights'


def track_wayfarer():
    """Vessel: cozy interior with a soft pulse. G major, low warm flute, heartbeat kick and muted plucks."""
    song = Song('wayfarer', 137.0, bpm=68)
    r = song.r
    Gmaj9 = (43, [57, 59, 62, 66])
    Em9 = (40, [55, 59, 62, 66])
    Cmaj9 = (36, [55, 59, 62, 64])
    Dsus = (38, [55, 57, 62, 64])
    D = (38, [54, 57, 62, 64])
    Bm11 = (35, [54, 57, 62, 64])
    Am9 = (33, [55, 59, 60, 64])
    D7sus = (38, [55, 57, 60, 62])
    D7 = (38, [54, 57, 60, 62])
    CoverG = (36, [55, 59, 64, 67])
    Am7 = (33, [55, 60, 64, 67])
    Cmaj9s11 = (36, [54, 59, 62, 64])
    D6 = (38, [54, 57, 62, 66])

    def c(ch, beats=8):
        return (ch[0], ch[1], beats)

    CH = [c(Gmaj9), c(Em9), c(Cmaj9), c(Dsus, 4), c(D, 4), c(Bm11), c(Em9), c(Am9), c(D7sus, 4), c(D7, 4),
          c(Gmaj9), c(CoverG), c(Am7), c(Em9), c(Cmaj9s11), c(Dsus, 4), c(D6, 4), c(Bm11), c(Em9), c(Cmaj9),
          c(Gmaj9, 12)]
    tline = timeline(CH, song.beat)
    song.stem('pad', -21, 0.45)
    song.stem('sub', -25, 0.08)
    song.stem('kick', -29, 0.05)
    song.stem('pulse', -27, 0.3)
    song.stem('lead', -21, 0.4)
    song.stem('room', -40, 0.0)
    render_pad(song, 'pad', tline, attack=2.5, release=3.0, nharm=8, bright=0.45, detune=6.0, voices=3)
    render_bass(song, 'sub', tline, attack=1.0)
    total_beats = 148
    for k in range(total_beats * 2):
        b = k / 2.0
        t = b * song.beat
        lvl = smooth01((b - 8) / 8) * (1 - smooth01((b - 132) / 10))
        if lvl <= 0:
            continue
        bass, voices = chord_at(tline, t + 1e-6)
        if k % 2 == 0:
            song.add('kick', soft_kick(r), t, gain=lvl * (1.0 if k % 8 == 0 else 0.65))
        root = bass + 12 if bass + 12 >= 45 else bass + 24
        m = root if (k % 4) in (0, 3) else root + 7
        vel = lvl * (0.6 if k % 2 == 0 else 0.38) * r.uniform(0.9, 1.05)
        song.add('pulse', pluck_note(r, m2f(m), vel, tau=0.3, bright=0.35, length=1.0), t + r.uniform(0, 0.005),
                 pan=-0.15 if k % 2 else 0.15)
    MEL = [(16, 71, 2), (18, 74, 2), (20, 76, 4),
           (24, 74, 2), (26, 72, 2), (28, 69, 4),
           (32, 71, 3), (35, 69, 1), (36, 66, 4),
           (40, 67, 2), (42, 71, 2), (44, 74, 4),
           (48, 72, 3), (51, 71, 1), (52, 67, 4),
           (56, 69, 4), (60, 66, 4),
           (66, 74, 2), (68, 78, 3), (71, 76, 1),
           (72, 76, 2), (74, 79, 2), (76, 71, 4),
           (80, 72, 3), (83, 74, 1), (84, 76, 4),
           (88, 78, 4), (92, 74, 2), (94, 71, 2),
           (96, 79, 3), (99, 78, 1), (100, 76, 4),
           (104, 79, 2), (106, 76, 2), (108, 78, 4),
           (112, 74, 4), (116, 71, 4),
           (120, 71, 2), (122, 67, 2), (124, 66, 4),
           (128, 67, 4), (132, 64, 4),
           (136, 62, 2), (138, 67, 8)]
    render_melody(song, 'lead', MEL, flute_note, pan=-0.1, attack=0.25, vib=0.004)
    room = np.zeros((2, song.n))
    for ch in range(2):
        rr = np.random.default_rng(900 + ch)
        room[ch] = rms_norm(fft_filter(rr.standard_normal(song.n), lambda f: lp(f, 380, 2) * hp(f, 50, 1)))
    song.stems['room'][0] += room.astype(np.float32)
    return song.render(rt60=3.2), 'Wayfarer'


def track_between_worlds():
    """Transit: slow swells and motion. C minor, eighth-note ostinato that brightens with each swell."""
    song = Song('between_worlds', 124.0, bpm=80)
    r = song.r
    CH = [(36, [55, 62, 63, 67], 8), (32, [55, 60, 63, 67], 8), (39, [55, 58, 62, 65], 8), (34, [55, 58, 62, 65], 8),
          (41, [56, 60, 63, 67], 8), (32, [55, 58, 60, 63], 8), (36, [55, 58, 62, 63], 8), (31, [55, 60, 62, 67], 4),
          (31, [55, 59, 62, 67], 4), (36, [55, 62, 63, 67], 8), (32, [55, 60, 62, 67], 8), (39, [55, 58, 62, 67], 8),
          (34, [53, 58, 60, 65], 8), (41, [56, 60, 63, 67], 8), (37, [55, 60, 65, 68], 8), (32, [55, 58, 60, 63], 8),
          (31, [55, 60, 62, 67], 4), (31, [55, 59, 62, 67], 4), (32, [55, 58, 60, 63], 8), (34, [53, 58, 60, 65], 8),
          (36, [55, 60, 62, 67], 12)]
    tline = timeline(CH, song.beat)
    phrase = 32 * song.beat

    def swell(t):
        frac = np.mod(t, phrase) / phrase
        return 0.45 + 0.55 * np.sin(np.pi * frac) ** 2

    song.stem('pad', -20, 0.55)
    song.stem('sub', -25, 0.1)
    song.stem('ost', -25, 0.35)
    song.stem('lead', -22, 0.6)
    song.stem('whoosh', -31, 0.4)
    render_pad(song, 'pad', tline, attack=2.5, release=3.0, nharm=9, detune=8.0, voices=3,
               bright_curve=lambda tt: 0.25 + 0.3 * swell(tt))
    pad = song.stems['pad'][0]
    pad *= swell(tl(song.n)).astype(np.float32)
    render_bass(song, 'sub', tline)
    total_beats = 156
    for k in range(total_beats * 2 - 8):
        b = k / 2.0
        t = b * song.beat
        lvl = smooth01((b - 6) / 10) * (1 - smooth01((b - 140) / 12))
        if lvl <= 0:
            continue
        bass, voices = chord_at(tline, t + 1e-6)
        root = bass + 12 if bass + 12 >= 43 else bass + 24
        seq = [root, root + 12, root + 19, root + 12]
        m = seq[k % 4]
        s = float(swell(t))
        vel = lvl * (0.35 + 0.4 * s) * (1.0 if k % 2 == 0 else 0.7)
        song.add('ost', pluck_note(r, m2f(m), vel, tau=0.45, bright=0.3 + 0.35 * s, length=1.4), t,
                 pan=0.25 * np.sin(TAU * k / 16))
    MEL = [(16, 74, 8), (24, 77, 8), (32, 79, 6), (38, 77, 2), (40, 75, 8), (48, 74, 4), (52, 70, 4),
           (56, 72, 4), (60, 71, 4), (64, 79, 8), (72, 79, 4), (76, 74, 4), (80, 82, 8), (88, 84, 6), (94, 82, 2),
           (96, 80, 8), (104, 79, 8), (112, 82, 4), (116, 79, 4), (120, 77, 2), (122, 74, 2), (124, 74, 4),
           (128, 75, 8), (136, 77, 8), (144, 74, 6), (150, 79, 6)]
    render_melody(song, 'lead', MEL, string_note, pan=0.05)
    nz = np.zeros((2, song.n))
    for ch in range(2):
        rr = np.random.default_rng(700 + ch)

        def shape(tc, f):
            s = swell(tc)
            return bp(f, 300 * 2 ** (3.0 * s ** 2), 1.0) + 0.2 * lp(f, 200, 1)

        nz[ch] = rms_norm(tv_filter(rr.standard_normal(song.n), shape, 4096, 1024))
    nz *= swell(tl(song.n)) ** 3
    song.stems['whoosh'][0] += nz.astype(np.float32)
    return song.render(rt60=5.0), 'Between Worlds'


MUSIC = {
    'regolith': track_regolith,
    'earthrise': track_earthrise,
    'low_orbit': track_low_orbit,
    'station_lights': track_station_lights,
    'wayfarer': track_wayfarer,
    'between_worlds': track_between_worlds,
}

MUSIC_EVENTS = {
    'music.moon': ['regolith', 'earthrise'],
    'music.orbit': ['low_orbit', 'station_lights'],
    'music.vessel': ['wayfarer'],
    'music.transit': ['between_worlds'],
}


# ----------------------------------------------------------------------------------------------------------------------
# Jobs, sounds.json, verification
# ----------------------------------------------------------------------------------------------------------------------
def build(job):
    kind, name = job
    t0 = time.time()
    if kind == 'sfx':
        fn, level, loop = SFX[name]
        x = master_sfx(fn(rng_for(name)), level, loop)
        path = os.path.join(SOUNDS, 'sfx', name + '.ogg')
        encode(x, path, SFX_QUALITY)
    else:
        st, title = MUSIC[name]()
        x = master_music(st)
        path = os.path.join(SOUNDS, 'music', name + '.ogg')
        encode(x, path, MUSIC_QUALITY, title=title)
    return name, time.time() - t0


def write_sounds_json():
    """Writes this script's events first; events written by other generators (generate_audio_stage3.py) are kept."""
    path = os.path.join(ASSETS, 'sounds.json')
    try:
        with open(path) as fh:
            old = json.load(fh)
    except (OSError, ValueError):
        old = {}
    data = {}
    for name in SFX:
        data[name] = {'subtitle': f'subtitles.starhaven.{name}', 'sounds': [f'starhaven:sfx/{name}']}
    for event, tracks in MUSIC_EVENTS.items():
        data[event] = {'sounds': [{'name': f'starhaven:music/{t}', 'stream': True} for t in tracks]}
    for event, spec in old.items():
        data.setdefault(event, spec)
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def probe(path):
    out = subprocess.run(['ffprobe', '-v', 'error', '-show_entries',
                          'stream=codec_name,channels,sample_rate:format=duration', '-of', 'json', path],
                         check=True, capture_output=True, text=True).stdout
    j = json.loads(out)
    s = j['streams'][0]
    return s['codec_name'], int(s['channels']), int(s['sample_rate']), float(j['format']['duration'])


def decode(path, ch):
    raw = subprocess.run(['ffmpeg', '-v', 'error', '-i', path, '-f', 'f32le', '-ac', str(ch), '-'],
                         check=True, capture_output=True).stdout
    x = np.frombuffer(raw, '<f4').astype(float)
    return x if ch == 1 else x.reshape(-1, ch).T


def verify():
    ok = True
    with open(os.path.join(ASSETS, 'sounds.json')) as fh:
        data = json.load(fh)
    referenced = set()
    for event, spec in data.items():
        for s in spec['sounds']:
            nm = s['name'] if isinstance(s, dict) else s
            ns_, path = nm.split(':', 1)
            f = os.path.join(ROOT, 'src/main/resources/assets', ns_, 'sounds', path + '.ogg')
            referenced.add(os.path.normpath(f))
            if not os.path.isfile(f):
                print(f'MISSING  {event}: {f}')
                ok = False
    on_disk = set()
    for d, _, files in os.walk(SOUNDS):
        on_disk |= {os.path.normpath(os.path.join(d, f)) for f in files if f.endswith('.ogg')}
    for f in sorted(on_disk - referenced):
        print(f'UNREFERENCED {f}')
        ok = False
    print(f"{'file':34s} {'codec':6s} ch    Hz   dur(s)  peak dBFS  RMS dBFS  active dBFS  lead-in ms    KB")
    total = {'sfx': 0, 'music': 0}
    for f in sorted(on_disk):
        codec, ch, sr, dur = probe(f)
        x = decode(f, ch)
        mono = x if ch == 1 else x.mean(axis=0)
        peak = 20 * np.log10(np.max(np.abs(x)) + 1e-12)
        rms = 20 * np.log10(np.sqrt(np.mean(x ** 2)) + 1e-12)
        act = 20 * np.log10(active_rms(x) + 1e-12)
        lead = np.argmax(np.abs(mono) > db(-40)) / sr * 1000
        size = os.path.getsize(f)
        kind = 'music' if '/music/' in f else 'sfx'
        total[kind] += size
        rel = os.path.relpath(f, SOUNDS)
        flags = []
        retired = '/retired/' in f                     # Stage 7: retired events point at a silent file on purpose
        if codec != 'vorbis':
            flags.append('NOT-VORBIS')
        if kind == 'sfx' and ch != 1:
            flags.append('NOT-MONO')
        if peak > -1.0:
            flags.append('HOT')
        if rms < -40 and not retired:
            flags.append('QUIET')
        if kind == 'sfx' and lead > 50 and not retired:
            flags.append('LATE-START')
        lo, hi = (100, 160) if os.path.basename(f)[:-4] in MUSIC else (150, 240)   # Stage 3 tracks: 2.5-4 min
        if kind == 'music' and not lo <= dur <= hi:
            flags.append('LENGTH')
        ok &= not flags
        print(f'{rel:34s} {codec:6s} {ch:2d} {sr:6d} {dur:7.2f} {peak:9.2f} {rms:9.2f} {act:11.2f} {lead:10.1f} '
              f'{size / 1024:6.0f} {" ".join(flags)}')
    print(f"total: sfx {total['sfx'] / 1024:.0f} KB, music {total['music'] / 1024:.0f} KB, "
          f"all {(total['sfx'] + total['music']) / 1024 / 1024:.2f} MB; {len(data)} events in sounds.json")
    print('VERIFY OK' if ok else 'VERIFY FAILED')
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--only', help="'sfx', 'music' or one sound/track name")
    ap.add_argument('--verify', action='store_true', help='only verify existing files')
    ap.add_argument('--jobs', type=int, default=min(4, os.cpu_count() or 1))
    a = ap.parse_args()
    if not a.verify:
        jobs = [('music', n) for n in MUSIC] + [('sfx', n) for n in SFX]
        if a.only == 'sfx':
            jobs = [j for j in jobs if j[0] == 'sfx']
        elif a.only == 'music':
            jobs = [j for j in jobs if j[0] == 'music']
        elif a.only:
            jobs = [j for j in jobs if j[1] == a.only]
            if not jobs:
                sys.exit(f'unknown sound {a.only}')
        with Pool(a.jobs) as pool:
            for name, secs in pool.imap_unordered(build, jobs):
                print(f'  wrote {name} ({secs:.1f} s)', flush=True)
        write_sounds_json()
    sys.exit(0 if verify() else 1)


if __name__ == '__main__':
    main()
