#!/usr/bin/env python3
"""Starhaven Stage 7E audio: the ruins (wards, dials, sockets, the four tones of the sequence tiles, a solved
mechanism, a seal opening, vents, crumbling tiles, reliquaries), the guardian cores, the sentinel and the voices and
attack tells of the three great guardians.

Run:   python3 tools/audio/generate_audio_stage7_ancient.py

Same rules as the earlier stages (generate_audio.py ... generate_audio_stage6.py): every sound is synthesised here from
oscillators, filtered noise, envelopes and synthetic reverbs in numpy (no samples, recordings or downloads), every
random choice is seeded from the file's name, ffmpeg runs bit-exact, effects are mono 44.1 kHz Vorbis q4 mastered to the
shared loudness with a per-sound offset. A wind-up sound lasts as long as the wind-up it announces (the tells are
timed to the attacks in the Java constants). Files go to sounds/sfx/ancient/<stem>.ogg; events are merged into
sounds.json and subtitles into lang/en_us.json.
"""
import json
import os
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_audio as ga  # noqa: E402
from generate_audio import (SR, TAU, ns, tl, rng_for, smooth01, phase_of, place, peak_norm, rms_norm, note_env, lp, hp, bp,  # noqa: E402
                            fft_filter, static_noise, reverb, metal_hit, thud, click, bell, BELL_GLASS, BELL_SOFT, BIG_MODES,
                            PANEL_MODES, LATCH_MODES, master_sfx, encode)
from generate_audio_stage3 import servo  # noqa: E402
from generate_audio_stage5 import tone, chirp  # noqa: E402
import numpy as np  # noqa: E402

ASSETS, SOUNDS = ga.ASSETS, ga.SOUNDS
LANG = os.path.join(ASSETS, 'lang', 'en_us.json')


def nz(r, dur, fc, bw):
    return rms_norm(static_noise(r, dur, lambda f: bp(f, fc, bw)))


def decay(n, tau):
    return np.exp(-tl(n) / tau)


def swell(n, attack, release_from=None):
    t = tl(n)
    e = smooth01(t / attack)
    if release_from is not None:
        e *= np.clip(1 - (t - release_from) / max(1e-3, t[-1] - release_from), 0, 1)
    return e


def saw(f, n, harm=8):
    ph = phase_of(f, n)
    return sum(np.sin(k * ph) / k for k in range(1, harm + 1))


def glide(f0, f1, n, curve=1.0):
    t = tl(n) / (n / SR)
    return f0 * (f1 / f0) ** (t ** curve)


# ------------------------------------------------------------------------------------------------ the ruins
def s_ward(r):
    n = ns(0.9)
    y = np.zeros(n)
    for f, a in ((1320, 1.0), (1980, 0.6), (2640, 0.35)):
        place(y, a * bell(r, f, decay=0.35, partials=BELL_GLASS, length=0.9) * (0.8 + 0.2 * np.sin(TAU * 9 * tl(ns(0.9)))), 0.02)
    y += 0.25 * nz(r, 0.9, 3500, 0.8) * swell(n, 0.05) * decay(n, 0.25)
    return reverb(y, 1.2, 0.3)


def s_dial(r):
    n = ns(0.35)
    g = nz(r, 0.35, 700, 0.7) * decay(n, 0.12) * (0.6 + 0.4 * (np.sin(TAU * 38 * tl(n)) > 0))
    y = 0.7 * g
    place(y, click(r, 0.6), 0.22, 0.8)
    return reverb(y, 0.6, 0.2)


def s_socket(r):
    n = ns(0.8)
    f = glide(110, 440, n, 0.8)
    y = 0.6 * saw(f, n, 6) * swell(n, 0.05) * decay(n, 0.6)
    place(y, bell(r, 880, decay=0.4, partials=BELL_GLASS, length=0.6), 0.45, 0.8)
    place(y, thud(r, 120, 60, tau=0.08, noise_amt=0.3), 0.0, 0.6)
    return reverb(y, 0.8, 0.25)


TONES = [523.25, 659.26, 783.99, 880.0]


def s_tone(k):
    def f(r):
        y = bell(r, TONES[k], decay=0.6, partials=BELL_SOFT, length=1.4)
        place(y, 0.35 * tone(r, TONES[k] / 2, 0.9, harm=(1.0, 0.3), attack=0.01, release=0.4), 0.0)
        return reverb(y, 1.6, 0.35)
    return f


def s_fail(r):
    n = ns(0.6)
    y = 0.5 * (np.sign(np.sin(TAU * 98 * tl(n))) + np.sign(np.sin(TAU * 104 * tl(n)))) * note_env(n, 0.01, 0.35, 0.2)
    y = fft_filter(y, lambda f: lp(f, 1400, 2))
    place(y, thud(r, 90, 45, tau=0.1), 0.0, 0.7)
    return y


def s_solved(r):
    y = np.zeros(ns(3.0))
    for i, f in enumerate(TONES + [1046.5]):
        place(y, bell(r, f, decay=0.9, partials=BELL_SOFT, length=2.0), 0.12 * i, 0.8)
    n = len(y)
    pad = sum(np.sin(phase_of(fr * (1 + 0.002 * k), n)) for k, fr in enumerate((261.6, 329.6, 392.0)))
    y += 0.25 * pad * swell(n, 0.6) * np.clip(1 - tl(n) / 3.0, 0, 1)
    return reverb(y, 2.4, 0.4)


def s_seal_open(r):
    n = ns(1.8)
    t = tl(n)
    grind = nz(r, 1.8, 180, 1.0) * (0.7 + 0.3 * np.sin(TAU * 11 * t)) * swell(n, 0.1, 1.2)
    y = 0.9 * grind
    place(y, thud(r, 70, 35, tau=0.2, noise_amt=0.6), 0.0, 0.9)
    whoosh = nz(r, 1.8, 900, 1.2) * smooth01(t / 1.4) * np.clip((1.8 - t) / 0.4, 0, 1)
    y += 0.35 * whoosh
    for k, f in enumerate((1568, 2093, 2637)):
        place(y, bell(r, f, decay=0.3, partials=BELL_GLASS, length=0.5), 1.3 + 0.08 * k, 0.3)
    return reverb(y, 1.4, 0.3)


def s_vent_hiss(r):
    n = ns(1.25)
    t = tl(n)
    y = static_noise(r, 1.25, lambda f: hp(f, 1500, 2) * lp(f, 9000, 1))
    y = rms_norm(y) * smooth01(t / 1.2) * (0.85 + 0.15 * np.sin(TAU * 7 * t))
    return y


def s_vent_burst(r):
    n = ns(1.1)
    t = tl(n)
    y = rms_norm(static_noise(r, 1.1, lambda f: bp(f, 1400, 1.6))) * (smooth01(t / 0.02) * np.clip((1.1 - t) / 0.5, 0, 1))
    place(y, thud(r, 80, 40, tau=0.1, noise_amt=0.6), 0.0, 1.2)
    return y


def s_crumble(r):
    y = np.zeros(ns(0.7))
    for k in range(14):
        place(y, click(r, 0.35 + r.uniform(0, 0.3)), r.uniform(0, 0.55), r.uniform(0.3, 0.9))
    n = len(y)
    y += 0.4 * nz(r, 0.7, 1200, 1.0) * decay(n, 0.25)
    return y


def s_reliquary(r):
    y = np.zeros(ns(2.0))
    for k, f in enumerate((392.0, 493.9, 587.3, 784.0)):
        place(y, bell(r, f, decay=1.0, partials=BELL_SOFT, length=1.8), 0.05 * k, 0.7)
    n = len(y)
    y += 0.3 * nz(r, 2.0, 2500, 1.0) * swell(n, 0.3) * decay(n, 0.6)
    return reverb(y, 2.0, 0.35)


# ------------------------------------------------------------------------------------------------ the cores
def s_guardian_wake(r):
    n = ns(3.0)
    t = tl(n)
    sub = np.sin(phase_of(glide(30, 55, n), n)) * swell(n, 2.5)
    groan = 0.5 * saw(glide(60, 95, n, 0.6), n, 10) * swell(n, 1.5, 2.6)
    groan = fft_filter(groan, lambda f: lp(f, 900, 2))
    y = sub + groan + 0.3 * nz(r, 3.0, 200, 1.0) * swell(n, 2.0)
    return reverb(y, 3.0, 0.45)


def s_guardian_rise(r):
    y = np.zeros(ns(1.8))
    place(y, thud(r, 60, 28, tau=0.35, noise_amt=0.8, noise_lp=500), 0.0, 1.2)
    n = ns(1.2)
    place(y, 0.4 * chirp(r, 300, 1800, 1.2, harm=0.3), 0.1)
    return reverb(y, 2.5, 0.45)


def s_guardian_rest(r):
    n = ns(1.8)
    y = saw(glide(220, 70, n), n, 5) * note_env(n, 0.05, 1.2, 0.5)
    y = fft_filter(y, lambda f: lp(f, 1500, 2))
    return reverb(y, 2.0, 0.4)


def s_guardian_fall(r):
    y = np.zeros(ns(4.0))
    place(y, thud(r, 55, 25, tau=0.5, noise_amt=0.9, noise_lp=700), 0.0, 1.2)
    place(y, metal_hit(r, BIG_MODES, scale=0.5, tau_scale=4.0), 0.05, 0.6)
    n = len(y)
    y += 0.3 * np.sin(phase_of(glide(180, 40, n), n)) * decay(n, 1.2)
    return reverb(y, 3.5, 0.5)


# ------------------------------------------------------------------------------------------------ the sentinel
def s_sent_idle(r):
    y = np.zeros(ns(0.6))
    place(y, servo(r, 0.18, 600, 900), 0.0, 0.6)
    place(y, servo(r, 0.15, 900, 700), 0.3, 0.5)
    return y


def s_sent_wake(r):
    y = np.zeros(ns(0.8))
    place(y, servo(r, 0.6, 300, 1100), 0.0, 0.8)
    place(y, click(r, 0.8), 0.6, 0.9)
    return reverb(y, 0.6, 0.2)


def s_sent_charge(r):
    n = ns(0.9)
    f = glide(380, 1700, n, 1.3)
    y = (np.sin(phase_of(f, n)) + 0.35 * np.sin(2 * phase_of(f, n))) * swell(n, 0.1) * (0.75 + 0.25 * np.sin(TAU * 22 * tl(n)))
    y += 0.2 * nz(r, 0.9, 4000, 0.8) * smooth01(tl(n) / 0.9)
    return y


def s_sent_leap(r):
    y = np.zeros(ns(0.5))
    place(y, servo(r, 0.12, 1200, 400), 0.0, 0.8)
    n = ns(0.5)
    y += 0.6 * nz(r, 0.5, 1800, 1.2) * note_env(n, 0.02, 0.15, 0.25)
    return y


def s_sent_hurt(r):
    return metal_hit(r, PANEL_MODES, scale=1.3, tau_scale=0.6)


def s_sent_death(r):
    y = np.zeros(ns(1.2))
    for k in range(10):
        place(y, click(r, 1.5 + r.uniform(0, 0.8)), r.uniform(0, 0.8), r.uniform(0.3, 0.8))
    n = ns(1.0)
    place(y, 0.6 * chirp(r, 1200, 150, 1.0, harm=0.4), 0.05)
    place(y, metal_hit(r, LATCH_MODES, scale=1.2), 0.7, 0.6)
    return y


# ------------------------------------------------------------------------------------------------ the first
def s_bastion_step(r):
    y = np.zeros(ns(0.7))
    place(y, thud(r, 65, 32, tau=0.18, noise_amt=0.7, noise_lp=400), 0.0, 1.0)
    place(y, metal_hit(r, LATCH_MODES, scale=0.6, tau_scale=0.6), 0.02, 0.35)
    place(y, servo(r, 0.2, 200, 260), 0.1, 0.25)
    return y


def s_bastion_windup(r):
    # 24 ticks: a hydraulic whine climbing to its peak just as the slam lands
    n = ns(1.2)
    f = glide(90, 420, n, 1.4)
    y = saw(f, n, 8) * swell(n, 0.15)
    y = fft_filter(y, lambda F: lp(F, 2500, 2)) + 0.3 * nz(r, 1.2, 600, 1.0) * smooth01(tl(n) / 1.2)
    return y


def s_bastion_slam(r):
    y = np.zeros(ns(2.2))
    place(y, thud(r, 70, 26, tau=0.45, noise_amt=1.0, noise_lp=600), 0.0, 1.3)
    place(y, metal_hit(r, BIG_MODES, scale=0.55, tau_scale=2.0), 0.0, 0.7)
    n = len(y)
    y += 0.4 * nz(r, 2.2, 300, 1.5) * decay(n, 0.5)
    return reverb(y, 2.5, 0.4)


def s_bastion_charge(r):
    # 30 ticks: a deep hum swelling until the ring is let go
    n = ns(1.6)
    t = tl(n)
    y = np.sin(phase_of(glide(45, 70, n), n)) + 0.6 * saw(glide(90, 180, n), n, 6) * smooth01(t / 1.5)
    y = fft_filter(y, lambda F: lp(F, 1200, 2)) * swell(n, 0.2) * (0.8 + 0.2 * np.sin(TAU * (6 + 10 * t) * t))
    return reverb(y, 1.2, 0.3)


def s_bastion_shock(r):
    y = np.zeros(ns(1.8))
    place(y, thud(r, 90, 30, tau=0.3, noise_amt=0.9), 0.0, 1.1)
    n = len(y)
    t = tl(n)
    y += 0.7 * nz(r, 1.8, 2000, 1.5) * smooth01(t / 0.01) * decay(n, 0.35)
    y += 0.4 * nz(r, 1.8, 150, 1.0) * decay(n, 0.8)
    return reverb(y, 2.0, 0.35)


def s_bastion_spin(r):
    n = ns(0.9)
    t = tl(n)
    rate = 4 + 26 * smooth01(t / 0.8)
    am = 0.5 + 0.5 * np.sin(phase_of(rate, n))
    y = nz(r, 0.9, 700, 1.0) * am * swell(n, 0.1)
    y += 0.4 * servo(r, 0.9, 200, 600)
    return y


def s_bastion_hurt(r):
    return metal_hit(r, BIG_MODES, scale=0.9, tau_scale=0.7)


def s_bastion_death(r):
    y = np.zeros(ns(4.5))
    for k, tt in enumerate((0.0, 0.6, 1.4, 2.1)):
        place(y, metal_hit(r, BIG_MODES, scale=0.5 + 0.1 * k, tau_scale=2.0), tt, 0.8 - 0.1 * k)
        place(y, thud(r, 60, 30, tau=0.3), tt + 0.02, 0.8)
    n = len(y)
    y += 0.4 * saw(glide(140, 30, n), n, 5) * decay(n, 1.5)
    return reverb(y, 3.0, 0.45)


# ------------------------------------------------------------------------------------------------ the second
def roar(r, dur, f0, f1, formant=(500, 1100, 2400)):
    n = ns(dur)
    f = glide(f0, f1, n) * (1 + 0.03 * np.sin(TAU * 6 * tl(n)))
    src = saw(f, n, 30) + 0.6 * rms_norm(static_noise(r, dur, lambda F: lp(F, 3000, 1)))
    y = sum(fft_filter(src, lambda F, fc=fc: bp(F, fc, 0.6)) * g for fc, g in zip(formant, (1.0, 0.7, 0.35)))
    return rms_norm(y)


def s_maw_roar(r):
    n = ns(2.2)
    y = roar(r, 2.2, 95, 70) * note_env(n, 0.15, 1.5, 0.6)
    return reverb(y, 2.2, 0.4)


def s_maw_dig(r):
    n = ns(0.7)
    y = nz(r, 0.7, 500, 1.4) * (0.6 + 0.4 * (np.sin(TAU * 17 * tl(n)) > 0.3)) * note_env(n, 0.03, 0.45, 0.2)
    for k in range(6):
        place(y, click(r, 0.3), r.uniform(0, 0.5), 0.4)
    return y


def s_maw_rumble(r):
    n = ns(0.8)
    return (np.sin(phase_of(38, n)) * 0.7 + nz(r, 0.8, 90, 1.0)) * note_env(n, 0.1, 0.4, 0.3)


def s_maw_erupt(r):
    y = np.zeros(ns(2.0))
    place(y, thud(r, 80, 30, tau=0.35, noise_amt=1.0, noise_lp=900), 0.0, 1.2)
    n = len(y)
    y += 0.6 * nz(r, 2.0, 800, 1.5) * decay(n, 0.4)
    place(y, 0.6 * roar(r, 1.2, 130, 80) * note_env(ns(1.2), 0.05, 0.7, 0.4), 0.05)
    return reverb(y, 2.0, 0.4)


def s_maw_retch(r):
    # 18 ticks: a gurgle rising in the throat until the spit
    n = ns(0.95)
    t = tl(n)
    g = nz(r, 0.95, 700, 0.8)
    y = g * (0.5 + 0.5 * np.sin(TAU * (9 + 14 * t) * t)) * swell(n, 0.1)
    y += 0.5 * roar(r, 0.95, 70, 140, (400, 900, 2000)) * smooth01(t / 0.9)
    return y


def s_maw_spit(r):
    n = ns(0.5)
    y = nz(r, 0.5, 1500, 1.2) * note_env(n, 0.005, 0.08, 0.3)
    place(y, thud(r, 200, 90, tau=0.05, noise_amt=0.4), 0.0, 0.6)
    return y


def s_maw_snap(r):
    y = np.zeros(ns(0.6))
    place(y, metal_hit(r, LATCH_MODES, scale=0.4, tau_scale=0.3, bright=1200), 0.0, 0.8)
    place(y, thud(r, 140, 70, tau=0.06), 0.0, 0.7)
    place(y, 0.5 * roar(r, 0.45, 160, 110) * note_env(ns(0.45), 0.02, 0.25, 0.15), 0.05)
    return y


def s_maw_hurt(r):
    n = ns(0.7)
    return roar(r, 0.7, 170, 120) * note_env(n, 0.02, 0.4, 0.25)


def s_maw_death(r):
    n = ns(3.5)
    y = roar(r, 3.5, 140, 45) * note_env(n, 0.1, 2.6, 0.8)
    return reverb(y, 3.0, 0.45)


# ------------------------------------------------------------------------------------------------ the third
def s_gyre_hum(r):
    n = ns(2.2)
    t = tl(n)
    y = sum(np.sin(phase_of(f * (1 + 0.003 * np.sin(TAU * 0.7 * t + k)), n)) * a for k, (f, a) in enumerate(((220, 1.0), (330, 0.6), (441, 0.35), (660, 0.2))))
    y *= (0.8 + 0.2 * np.sin(TAU * 3 * t)) * note_env(n, 0.4, 1.6, 0.5)
    return reverb(y, 1.8, 0.35)


def s_gyre_charge(r):
    # 24 ticks: rising glass as the shards gather
    n = ns(1.25)
    y = np.zeros(n)
    for k in range(8):
        place(y, bell(r, 660 * 2 ** (k / 6), decay=0.25, partials=BELL_GLASS, length=0.5), k * 0.13, 0.4 + 0.07 * k)
    y += 0.4 * chirp(r, 400, 1600, 1.25, harm=0.2)
    return reverb(y, 1.2, 0.3)


def s_gyre_shard(r):
    n = ns(0.4)
    y = chirp(r, 3200, 700, 0.4, harm=0.3)
    place(y, click(r, 1.8), 0.0, 0.8)
    return y + 0.3 * nz(r, 0.4, 5000, 0.8) * decay(n, 0.08)


def s_gyre_pull(r):
    # 36 ticks: a long in-drawn breath of the rings
    n = ns(1.9)
    t = tl(n)
    y = static_noise(r, 1.9, lambda f: bp(f, 600, 1.5))
    y = rms_norm(y) * smooth01(t / 1.8) ** 2
    y += 0.5 * np.sin(phase_of(glide(80, 320, n, 2.0), n)) * smooth01(t / 1.8)
    return y


def s_gyre_blast(r):
    y = np.zeros(ns(2.0))
    place(y, thud(r, 100, 35, tau=0.35, noise_amt=0.9), 0.0, 1.2)
    for f in (784, 1175, 1568, 2349):
        place(y, bell(r, f, decay=0.6, partials=BELL_GLASS, length=1.5), 0.0, 0.25)
    n = len(y)
    y += 0.5 * nz(r, 2.0, 2500, 1.5) * decay(n, 0.3)
    return reverb(y, 2.5, 0.45)


def s_gyre_sweep(r):
    # 20 ticks of spin-up, then the ring along the floor
    n = ns(1.4)
    t = tl(n)
    rate = 3 + 30 * smooth01(t / 1.0)
    y = nz(r, 1.4, 1200, 1.0) * (0.5 + 0.5 * np.sin(phase_of(rate, n))) * swell(n, 0.1)
    y += 0.5 * np.sin(phase_of(glide(200, 700, n), n)) * swell(n, 0.2)
    return y


def s_gyre_hurt(r):
    return metal_hit(r, PANEL_MODES, scale=1.8, tau_scale=0.8, bright=5000)


def s_gyre_death(r):
    y = np.zeros(ns(3.5))
    for k in range(24):
        place(y, bell(r, r.uniform(1200, 4200), decay=0.25, partials=BELL_GLASS, length=0.5), r.uniform(0, 1.6), r.uniform(0.2, 0.5))
    n = len(y)
    y += 0.6 * np.sin(phase_of(glide(440, 55, n), n)) * decay(n, 1.2)
    return reverb(y, 3.0, 0.5)


def s_hammer_quake(r):
    y = np.zeros(ns(1.0))
    place(y, thud(r, 85, 32, tau=0.22, noise_amt=0.9, noise_lp=700), 0.0, 1.2)
    for k in range(8):
        place(y, click(r, 0.4), r.uniform(0.05, 0.5), 0.3)
    return y


# event: (stem, fn, level dB, subtitle text, attenuation distance or None)
SFX = {
    'ancient.ward': ('ward', s_ward, -4, 'Ancient ward resists', None),
    'ancient.dial': ('dial', s_dial, -4, 'Glyph dial turns', None),
    'ancient.socket': ('socket', s_socket, -3, 'Ancient socket wakes', None),
    'ancient.tone_0': ('tone_0', s_tone(0), -2, 'Glyph tile sounds', 24),
    'ancient.tone_1': ('tone_1', s_tone(1), -2, 'Glyph tile sounds', 24),
    'ancient.tone_2': ('tone_2', s_tone(2), -2, 'Glyph tile sounds', 24),
    'ancient.tone_3': ('tone_3', s_tone(3), -2, 'Glyph tile sounds', 24),
    'ancient.fail': ('fail', s_fail, -4, 'Mechanism refuses', None),
    'ancient.solved': ('solved', s_solved, -1, 'Mechanism yields', 32),
    'ancient.seal_open': ('seal_open', s_seal_open, 0, 'Seal opens', 32),
    'ancient.vent_hiss': ('vent_hiss', s_vent_hiss, -3, 'Vent hisses', None),
    'ancient.vent_burst': ('vent_burst', s_vent_burst, 0, 'Vent bursts', None),
    'ancient.crumble': ('crumble', s_crumble, -3, 'Tiles crack', None),
    'ancient.reliquary': ('reliquary', s_reliquary, -2, 'Reliquary opens', None),
    'ancient.guardian_wake': ('guardian_wake', s_guardian_wake, 0, 'Something ancient stirs', 48),
    'ancient.guardian_rise': ('guardian_rise', s_guardian_rise, 1, 'Guardian rises', 48),
    'ancient.guardian_rest': ('guardian_rest', s_guardian_rest, -2, 'Guardian returns to rest', 32),
    'ancient.guardian_fall': ('guardian_fall', s_guardian_fall, 1, 'Guardian falls', 64),
    'ancient.sentinel.idle': ('sentinel_idle', s_sent_idle, -8, 'Sentinel whirs', None),
    'ancient.sentinel.wake': ('sentinel_wake', s_sent_wake, -4, 'Sentinel wakes', None),
    'ancient.sentinel.charge': ('sentinel_charge', s_sent_charge, -2, 'Sentinel winds up', None),
    'ancient.sentinel.leap': ('sentinel_leap', s_sent_leap, -3, 'Sentinel leaps', None),
    'ancient.sentinel.hurt': ('sentinel_hurt', s_sent_hurt, -4, 'Sentinel hurts', None),
    'ancient.sentinel.death': ('sentinel_death', s_sent_death, -3, 'Sentinel breaks down', None),
    'ancient.bastion.step': ('bastion_step', s_bastion_step, -4, 'Heavy footsteps', 32),
    'ancient.bastion.windup': ('bastion_windup', s_bastion_windup, 0, 'Guardian raises its arm', 40),
    'ancient.bastion.slam': ('bastion_slam', s_bastion_slam, 2, 'Guardian slams', 48),
    'ancient.bastion.charge': ('bastion_charge', s_bastion_charge, 0, 'Guardian gathers power', 40),
    'ancient.bastion.shockwave': ('bastion_shockwave', s_bastion_shock, 2, 'Shockwave', 48),
    'ancient.bastion.spin': ('bastion_spin', s_bastion_spin, -1, 'Guardian spins', 32),
    'ancient.bastion.hurt': ('bastion_hurt', s_bastion_hurt, -2, 'Guardian clangs', None),
    'ancient.bastion.death': ('bastion_death', s_bastion_death, 1, 'Guardian collapses', 64),
    'ancient.maw.roar': ('maw_roar', s_maw_roar, 1, 'Guardian roars', 48),
    'ancient.maw.dig': ('maw_dig', s_maw_dig, -2, 'Guardian digs', 32),
    'ancient.maw.rumble': ('maw_rumble', s_maw_rumble, 0, 'Ground rumbles', 32),
    'ancient.maw.erupt': ('maw_erupt', s_maw_erupt, 2, 'Guardian bursts from the ground', 48),
    'ancient.maw.retch': ('maw_retch', s_maw_retch, -1, 'Guardian gurgles', 32),
    'ancient.maw.spit': ('maw_spit', s_maw_spit, -1, 'Guardian spits', 32),
    'ancient.maw.snap': ('maw_snap', s_maw_snap, 0, 'Jaws snap', 32),
    'ancient.maw.hurt': ('maw_hurt', s_maw_hurt, -2, 'Guardian hurts', None),
    'ancient.maw.death': ('maw_death', s_maw_death, 1, 'Guardian dies', 64),
    'ancient.gyre.hum': ('gyre_hum', s_gyre_hum, -6, 'Rings hum', 32),
    'ancient.gyre.charge': ('gyre_charge', s_gyre_charge, -1, 'Shards gather', 40),
    'ancient.gyre.shard': ('gyre_shard', s_gyre_shard, -2, 'Shard fired', 40),
    'ancient.gyre.pull': ('gyre_pull', s_gyre_pull, 0, 'Rings draw in', 40),
    'ancient.gyre.blast': ('gyre_blast', s_gyre_blast, 2, 'Blast', 48),
    'ancient.gyre.sweep': ('gyre_sweep', s_gyre_sweep, 0, 'Ring sweeps', 40),
    'ancient.gyre.hurt': ('gyre_hurt', s_gyre_hurt, -3, 'Guardian rings', None),
    'ancient.gyre.death': ('gyre_death', s_gyre_death, 1, 'Guardian shatters', 64),
    'ancient.hammer_quake': ('hammer_quake', s_hammer_quake, -1, 'Ground quakes', None),
}


def main():
    total = 0.0
    for event, (stem, fn, level, sub, rng) in SFX.items():
        r = rng_for('ancient_' + stem)
        x = np.asarray(fn(r), float)
        x = master_sfx(x, level, False)
        encode(x, os.path.join(SOUNDS, 'sfx', 'ancient', stem + '.ogg'), ga.SFX_QUALITY)
        total += len(x) / SR
    path = os.path.join(ASSETS, 'sounds.json')
    data = json.load(open(path))
    for event, (stem, fn, level, sub, rng) in SFX.items():
        s = {'name': f'starhaven:sfx/ancient/{stem}'}
        if rng:
            s['attenuation_distance'] = rng
        data[event] = {'subtitle': f'subtitles.starhaven.{event}', 'sounds': [s]}
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')
    lang = json.load(open(LANG, encoding='utf-8'))
    for event, (stem, fn, level, sub, rng) in SFX.items():
        lang[f'subtitles.starhaven.{event}'] = sub
    with open(LANG, 'w', encoding='utf-8') as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
        fh.write('\n')
    print(f'{len(SFX)} sounds, {total:.1f} s in all, sounds.json and subtitles updated')


if __name__ == '__main__':
    main()
