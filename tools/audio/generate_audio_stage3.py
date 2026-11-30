#!/usr/bin/env python3
"""Starhaven Stage 3 audio (Mars): rover, exosuit, dust storm, survey and shelter effects plus three music tracks.

Run:   python3 tools/audio/generate_audio_stage3.py              # everything (+ verification and loop-seam report)
       python3 tools/audio/generate_audio_stage3.py --only sfx   # or: music, or one name like rover_motor / red_horizon
       python3 tools/audio/generate_audio_stage3.py --verify     # only re-check the files already written

Reuses every building block, the mastering chain, the loudness targets and the encoder settings of
generate_audio.py (same quality bar: mono 44.1 kHz effects at vorbis q4, stereo music at q1.5, decoded peaks around
-3 dBFS, effects at an "active" RMS of -17 dBFS plus a per-sound offset, music at -20 dBFS). Files go to
sounds/sfx/<event with the dot replaced by an underscore>.ogg and sounds/music/<track title>.ogg; the events are
merged into sounds.json next to the Stage 1/2 ones (generate_audio.py keeps them when it rewrites the file).

Loops (rover_motor, rover_charge, exosuit_drill, storm_wind, machine_extractor) are exact circular signals: every
partial and modulation completes a whole number of cycles in the loop, noise is periodic, grains wrap around the end,
time-varying filters run on a circular STFT whose hop divides the loop length, and the reverb is a circular
convolution. The verification step measures the seam of every loop (Stage 2 loops included for comparison).
"""
import argparse
import json
import os
import sys
import time
import zlib
from multiprocessing import Pool

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_audio as ga  # noqa: E402
from generate_audio import (SR, TAU, ns, tl, rng_for, smooth01, m2f, phase_of, place, peak_norm,  # noqa: E402
                            rms_norm, raised_fade, note_env, lp, hp, bp, fft_filter, tv_filter, shaped_noise,
                            static_noise, circular_noise, make_ir, reverb, metal_hit, thud, click, beep, bell,
                            BELL_SOFT, BELL_GLASS, PANEL_MODES, LATCH_MODES, master_sfx, master_music, encode,
                            pad_note, ep_note, pluck_note, flute_note, soft_kick, string_note, pingpong, Song,
                            timeline, chord_at, merged, render_bass, render_melody, wind_layer, decode)
import numpy as np  # noqa: E402

ASSETS, SOUNDS = ga.ASSETS, ga.SOUNDS


# ----------------------------------------------------------------------------------------------------------------------
# Circular (loop-safe) helpers
# ----------------------------------------------------------------------------------------------------------------------
def place_circ(buf, sig, t0, gain=1.0):
    """Add sig into a loop buffer at t0, wrapping past the end back to the start."""
    n = buf.shape[-1]
    idx = (ns(t0) + np.arange(sig.shape[-1])) % n
    np.add.at(buf, idx, gain * sig)


def tv_filter_circ(x, shape_fn, nfft, hop):
    """Time-varying STFT filter on a periodic signal: frames wrap around, so the output is exactly periodic when
    shape_fn is periodic over the loop. Needs nfft == 4 * hop and hop dividing len(x)."""
    n = len(x)
    assert nfft == 4 * hop and n % hop == 0
    win = 0.5 - 0.5 * np.cos(TAU * np.arange(nfft) / nfft)
    nfr = n // hop
    idx = (np.arange(nfr)[:, None] * hop - nfft // 2 + np.arange(nfft)[None, :]) % n
    f = np.fft.rfftfreq(nfft, 1 / SR)
    tc = np.arange(nfr) * hop / SR
    Y = np.fft.irfft(np.fft.rfft(x[idx] * win, axis=1) * shape_fn(tc[:, None], f[None, :]), nfft, axis=1) * win
    y = np.zeros(n)
    np.add.at(y, idx.ravel(), Y.ravel())
    return y / (np.sum(win ** 2) / hop)


def circ_reverb(x, rt60, wet, seed, **kw):
    """Reverb whose tail wraps into the start of the loop (circular convolution)."""
    n = len(x)
    ir = make_ir(rt60, seed, **kw)
    folded = np.zeros(n)
    for i in range(0, len(ir), n):
        seg = ir[i:i + n]
        folded[:len(seg)] += seg
    return x + wet * np.fft.irfft(np.fft.rfft(x) * np.fft.rfft(folded), n)


def grain(r, fc, dur, bw=1.0, tau=None):
    """Short filtered-noise burst (a stone, a grain of dust, a rustle)."""
    m = max(8, ns(dur))
    t = tl(m)
    g = fft_filter(r.standard_normal(m), lambda f: bp(f, fc, bw), pad=0.005)
    return peak_norm(g * smooth01(t / 0.0012) * np.exp(-t / (tau or dur / 3.0)))


def motor_tone(ph, whine=0.25):
    """Electric drive: soft harmonic body plus the inverter whine at the 8th/16th harmonic of the rotor phase."""
    y = np.sin(ph) + 0.55 * np.sin(2 * ph + 0.4) + 0.22 * np.sin(3 * ph + 1.1) + 0.1 * np.sin(4 * ph + 0.3)
    y += whine * (np.sin(8 * ph + 0.9) + 0.35 * np.sin(16 * ph + 2.0)) + 0.08 * np.sin(11 * ph + 1.7)
    return y


def gravel_layer(r, n, rate, wheel_hz, amp_small=1.0, amp_big=1.6, big_count=6):
    """Circular gravel crunch: many small stones, a few bigger ones, density pulsing with the wheel rotation."""
    T = n / SR
    buf = np.zeros(n)
    for _ in range(int(rate * T)):
        t0 = r.uniform(0, T)
        w = 0.55 + 0.45 * np.sin(np.pi * wheel_hz * t0 + 0.3) ** 2
        fc = np.exp(r.uniform(np.log(1400), np.log(5200)))
        place_circ(buf, grain(r, fc, r.uniform(0.004, 0.02), 1.1), t0, amp_small * w * r.uniform(0.3, 1.0))
    for _ in range(big_count):
        place_circ(buf, grain(r, r.uniform(500, 1100), r.uniform(0.02, 0.04), 1.0), r.uniform(0, T),
                   amp_big * r.uniform(0.6, 1.0))
    return rms_norm(buf)


# ----------------------------------------------------------------------------------------------------------------------
# Sound effects
# ----------------------------------------------------------------------------------------------------------------------
def sfx_rover_motor(r):
    """Exact 2 s loop: 180 Hz drive (whine at 1.44/2.88 kHz) with periodic wobble, tyre roll, gravel crunch."""
    n = 2 * SR
    t = tl(n)
    f = 180.0 * (1 + 0.012 * np.sin(TAU * 0.5 * t + r.uniform(0, TAU)) + 0.006 * np.sin(TAU * 1.5 * t
                                                                                     + r.uniform(0, TAU)))
    y = 0.45 * rms_norm(motor_tone(phase_of(f, n), whine=0.3))
    y += 0.05 * np.sin(TAU * 3150 * t) * (1 + 0.4 * np.sin(TAU * 1.0 * t))           # PWM carrier, faint
    roll = circular_noise(r, n, lambda F: bp(F, 420, 1.2) + 0.5 * lp(F, 160, 2) * hp(F, 35, 2))
    y += 0.4 * roll * (1 + 0.22 * np.sin(TAU * 3.0 * t) + 0.1 * np.sin(TAU * 4.5 * t + 1.0))
    y += 0.45 * gravel_layer(r, n, rate=110, wheel_hz=3.0)
    return circ_reverb(y, 0.35, 0.1, seed=31, lp0=6000, lp1=2000)


def sfx_rover_start(r):
    dur = 2.4
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.8 * click(r, 0.7), 0.0)                                              # main contactor
    place(y, 0.6 * metal_hit(r, PANEL_MODES, scale=1.25, tau_scale=0.5), 0.0)
    spin = smooth01((t - 0.08) / 1.0)
    f = 30 + 165 * spin ** 1.2 - 25 * smooth01((t - 1.15) / 0.6)                       # spin up, settle to idle
    env = smooth01((t - 0.05) / 0.12) * (0.35 + 0.65 * spin) * (1 - 0.55 * smooth01((t - 1.15) / 0.6))
    env *= 1 - smooth01((t - 1.7) / 0.6)
    y += 0.55 * rms_norm(motor_tone(phase_of(f, n), whine=0.35)) * env
    place(y, 1.0 * thud(r, 110, 60, tau=0.09, noise_amt=0.5, noise_lp=350), 0.42)    # suspension settles
    place(y, 0.25 * grain(r, 2500, 0.08, 1.2, tau=0.03), 0.43)
    place(y, 0.3 * beep(r, 1046.5, 0.07, harm=(1.0, 0.12)), 1.12)                       # "ready"
    place(y, 0.3 * beep(r, 1567.98, 0.13, harm=(1.0, 0.12)), 1.24)
    return reverb(y, 0.5, 0.14, seed=32, lp0=7000, lp1=2500)


def sfx_rover_charge(r):
    """Exact 2 s loop: soft 100 Hz charger hum breathing at 1 Hz, faint coil tone and fizz."""
    n = 2 * SR
    t = tl(n)
    y = np.zeros(n)
    for h, a in [(1, 1.0), (2, 0.55), (3, 0.3), (4, 0.12), (6, 0.05)]:
        y += a * np.sin(TAU * 100 * h * t + r.uniform(0, TAU))
    y = rms_norm(y) * (1 + 0.15 * np.sin(TAU * 1.0 * t - np.pi / 2))
    y += 0.06 * np.sin(TAU * 1250 * t) * (1 + 0.6 * np.sin(TAU * 0.5 * t))
    y += 0.05 * circular_noise(r, n, lambda F: bp(F, 5200, 0.9)) * (1 + 0.5 * np.sin(TAU * 1.0 * t))
    y += 0.2 * circular_noise(r, n, lambda F: lp(F, 600, 1) * hp(F, 120, 2))
    return circ_reverb(y, 0.3, 0.08, seed=33, lp0=6000, lp1=2000)


def servo(r, dur, f_from, f_to, f_end=None, teeth=6.0):
    """Small geared servo: harmonic whir with a gear-tooth buzz, pitch moving f_from -> f_to (-> f_end)."""
    n = ns(dur)
    t = tl(n)
    f = f_from + (f_to - f_from) * smooth01(t / (dur * 0.55))
    if f_end is not None:
        f = f + (f_end - f_to) * smooth01((t - dur * 0.55) / (dur * 0.4))
    ph = phase_of(f, n)
    y = np.sin(ph) + 0.4 * np.sin(2 * ph) + 0.25 * np.sin(3 * ph) + 0.12 * np.sin(5 * ph)
    y *= 0.7 + 0.3 * np.sin(ph / teeth) ** 2
    y = rms_norm(y) + 0.3 * rms_norm(static_noise(r, dur, lambda F: bp(F, 2800, 1.0)))
    return y * note_env(n, 0.02, dur * 0.8, dur * 0.2)


def sfx_exosuit_step(r):
    n = ns(0.95)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.35 * servo(r, 0.12, 480, 820), 0.0)
    imp = 0.1
    place(y, 2.2 * thud(r, 72, 36, glide=0.05, tau=0.15, noise_amt=0.75, noise_lp=450), imp)
    place(y, 0.75 * metal_hit(r, LATCH_MODES, scale=0.62, tau_scale=0.55), imp)
    place(y, 0.45 * grain(r, 1800, 0.12, 1.4, tau=0.035), imp)                        # gravel under the boot
    place(y, 0.3 * grain(r, 3200, 0.09, 1.3, tau=0.03), imp + 0.012)
    hiss = static_noise(r, 0.35, lambda F: bp(F, 3600, 0.9))
    th = tl(len(hiss))
    place(y, 0.18 * rms_norm(hiss) * smooth01(th / 0.02) * np.exp(-th / 0.09), imp + 0.07)  # hydraulic relief
    place(y, 0.2 * servo(r, 0.22, 720, 520), imp + 0.16)                              # knee servo settles
    return reverb(y, 0.45, 0.12, seed=34, lp0=6500, lp1=2000)


def sfx_exosuit_servo(r):
    y = np.zeros(ns(0.85))
    place(y, servo(r, 0.6, 320, 920, 640, teeth=5.0), 0.0)
    place(y, 0.5 * click(r, 0.85), 0.58)
    place(y, 0.25 * metal_hit(r, PANEL_MODES, scale=2.1, tau_scale=0.4), 0.585)
    return reverb(y, 0.4, 0.12, seed=35, lp0=7000, lp1=2500)


def sfx_exosuit_jets(r):
    dur = 1.5
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 1.1 * thud(r, 95, 50, glide=0.03, tau=0.07, noise_amt=0.9, noise_lp=900), 0.0)  # ignition pop
    crack = rms_norm(static_noise(r, dur, lambda F: hp(F, 2500, 2) * lp(F, 9000, 2)))
    y += 0.5 * crack * np.exp(-t / 0.03) * smooth01(t / 0.002)
    env = smooth01(t / 0.03) * np.cos(0.5 * np.pi * np.clip((t - 0.42) / 0.75, 0, 1)) ** 2
    jet = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, 1300 - 400 * smooth01((tc - 0.3) / 0.8), 1.2)
                                + 0.6 * lp(F, 300, 2) * hp(F, 40, 1) + 0.15 * hp(F, 5000, 2) * lp(F, 11000, 2)))
    flutter = 1 + 0.1 * np.sin(TAU * 31 * t) + 0.06 * np.sin(TAU * 47 * t + 1.0)
    y += 0.9 * jet * env * flutter
    return reverb(y, 0.8, 0.15, seed=36, lp0=6000, lp1=1500)


def sfx_exosuit_drill(r):
    """Exact 2 s loop: 220 Hz drill motor, 24 Hz hammer chatter, rock grind."""
    n = 2 * SR
    t = tl(n)
    f = 220.0 * (1 + 0.008 * np.sin(TAU * 1.5 * t + r.uniform(0, TAU)))
    ph = phase_of(f, n)
    motor = np.sin(ph) + 0.6 * np.sin(2 * ph + 0.5) + 0.35 * np.sin(3 * ph + 1.0) + 0.2 * np.sin(5 * ph + 2.0)
    y = 0.4 * rms_norm(motor)
    chatter = np.zeros(n)
    for k in range(48):
        place_circ(chatter, grain(r, r.uniform(1500, 2400), 0.018, 1.0, tau=0.005), k * 2.0 / 48,
                   r.uniform(0.55, 1.0))
    y += 0.5 * rms_norm(chatter)
    grind = circular_noise(r, n, lambda F: bp(F, 900, 1.2) + 0.4 * bp(F, 3500, 1.0))
    y += 0.4 * grind * (1 + 0.3 * np.sin(TAU * 24 * t)) * (1 + 0.15 * np.sin(TAU * 0.5 * t + 1.0))
    y += 0.35 * circular_noise(r, n, lambda F: lp(F, 180, 2) * hp(F, 35, 2))
    y += 0.3 * gravel_layer(r, n, rate=60, wheel_hz=1.0, big_count=4)                 # spoil falling away
    return circ_reverb(y, 0.4, 0.1, seed=37, lp0=6000, lp1=2000)


def sfx_storm_wind(r):
    """Exact 8 s loop: two resonant howls gliding on periodic curves, gusting body, hissing dust."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 8)

    def gust(x):
        return 0.65 + 0.22 * np.sin(TAU * x / T + p[0]) + 0.13 * np.sin(TAU * 3 * x / T + p[1])

    def howl_fc(x):
        return 430 * 2 ** (0.45 * np.sin(TAU * x / T + p[2]) + 0.2 * np.sin(TAU * 3 * x / T + p[3]))

    def howl2_fc(x):
        return 700 * 2 ** (0.35 * np.sin(TAU * 2 * x / T + p[4]) + 0.15 * np.sin(TAU * 5 * x / T + p[5]))

    def shape(tc, f):
        g = gust(tc)
        return (g ** 1.5 * (bp(f, howl_fc(tc), 0.11) + 0.35 * bp(f, 2 * howl_fc(tc), 0.08))
                + 0.55 * g ** 2 * bp(f, howl2_fc(tc), 0.09)
                + 0.5 * g * lp(f, 900, 1) * hp(f, 60, 2)
                + 0.07 * g ** 3 * bp(f, 4800, 0.8))

    w = tv_filter_circ(r.standard_normal(n), shape, nfft=3920, hop=980)
    y = rms_norm(w)
    dust = np.zeros(n)
    for _ in range(int(220 * T)):                                                      # sand ticking on a visor
        t0 = r.uniform(0, T)
        place_circ(dust, grain(r, r.uniform(3500, 8000), 0.006, 1.0, tau=0.0015), t0,
                   gust(t0) ** 3 * r.uniform(0.2, 1.0))
    y += 0.08 * rms_norm(dust)
    y += 0.25 * circular_noise(r, n, lambda F: lp(F, 120, 2) * hp(F, 30, 2)) * gust(t)
    return circ_reverb(y, 0.9, 0.12, seed=38, lp0=5000, lp1=1500)


def sfx_storm_warning(r):
    """Two-tone rising-fifth chime, twice: clearly an alert, soft enough to hear often."""
    y = np.zeros(ns(2.4))
    for t0, f in [(0.0, 622.25), (0.3, 932.33), (0.95, 622.25), (1.25, 932.33)]:
        tone = bell(r, f, 0.5, BELL_SOFT, length=1.1, attack=0.004)
        b = beep(r, f, 0.2, harm=(1.0, 0.15, 0.04), attack=0.008, release=0.12)
        place(y, 0.8 * tone, t0)
        place(y, 0.45 * b, t0)
    return reverb(y, 0.8, 0.22, seed=39, lp0=8000, lp1=3000)


def sfx_detector_ping(r):
    n = ns(0.9)
    t = tl(n)
    f = 1480 * (1 - 0.012 * smooth01(t / 0.3))
    ph = phase_of(f, n)
    ping = (np.sin(ph) + 0.12 * np.sin(2 * ph) + 0.3 * np.sin(0.5 * ph)) * np.exp(-t / 0.17) * smooth01(t / 0.003)
    ping *= raised_fade(n, 0, ns(0.1))
    y = np.zeros(ns(1.7))
    place(y, ping, 0.0)
    echo = fft_filter(ping, lambda F: lp(F, 2500, 1))
    place(y, 0.32 * echo, 0.3)
    place(y, 0.12 * echo, 0.6)
    return reverb(y, 1.2, 0.28, seed=40, lp0=6000, lp1=2000)


def sfx_shelter_deploy(r):
    dur = 3.3
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.9 * click(r, 0.75), 0.0)                                               # release latch
    place(y, 0.6 * metal_hit(r, PANEL_MODES, scale=1.6, tau_scale=0.5), 0.0)
    burst = rms_norm(static_noise(r, dur, lambda F: hp(F, 2000, 2) * lp(F, 10000, 2)))
    y += 0.6 * burst * np.exp(-t / 0.06) * smooth01(t / 0.002)
    taut = 2.35
    fill = smooth01(t / taut)
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, 1700 * 2 ** (1.0 * smooth01(tc / taut)), 0.9)
                                 + 0.25 * hp(F, 5000, 2) * lp(F, 11000, 2)))
    hiss_env = smooth01(t / 0.05) * (0.55 + 0.45 * fill) * np.where(t < taut, 1.0, np.exp(-(t - taut) / 0.25))
    y += 0.5 * hiss * hiss_env
    jit = np.repeat(r.uniform(0.3, 1.0, size=n // 2400 + 2), 2400)[:n]
    jit = fft_filter(jit, lambda F: lp(F, 25, 1))
    flap = rms_norm(static_noise(r, dur, lambda F: lp(F, 380, 2) * hp(F, 45, 1)))
    y += 0.45 * flap * jit * (1 - 0.7 * fill) * smooth01(t / 0.15) * np.where(t < taut, 1, np.exp(-(t - taut) / 0.1))
    tt = 0.12
    while tt < 1.9:                                                                   # fabric unfolding
        place(y, 0.22 * (1 - tt / 2.2) * grain(r, r.uniform(900, 2600), r.uniform(0.02, 0.06), 1.2), tt)
        tt += r.exponential(0.07)
    f = 62 + 50 * smooth01((t - 0.6) / 1.7)                                            # membrane stretching
    y += 0.18 * np.sin(phase_of(f, n)) * smooth01((t - 0.6) / 0.6) * np.where(t < taut, 1, np.exp(-(t - taut) / 0.06))
    place(y, 1.5 * thud(r, 92, 55, tau=0.12, noise_amt=0.55, noise_lp=320), taut)    # snaps taut
    place(y, 0.6 * click(r, 1.05), taut + 0.32)                                       # seal locks
    return reverb(y, 0.5, 0.12, seed=41, lp0=6500, lp1=2000)


def sfx_machine_extractor(r):
    """Exact 4 s loop: 55 Hz pump motor, three piston strokes (0.75 Hz) with suction and water flow."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    y = np.zeros(n)
    for h, a in [(1, 1.0), (2, 0.7), (3, 0.35), (4, 0.2), (6, 0.08)]:
        y += a * np.sin(TAU * 55 * h * t + r.uniform(0, TAU))
    stroke = 0.5 + 0.5 * np.cos(TAU * 0.75 * t)
    y = rms_norm(y) * (0.8 + 0.2 * stroke)
    for k in range(3):
        place_circ(y, 0.9 * thud(r, 62, 40, glide=0.05, tau=0.11, noise_amt=0.35, noise_lp=260), k * T / 3 + 0.05)
    suck = circular_noise(r, n, lambda F: bp(F, 420, 0.9))
    y += 0.35 * suck * (1 - stroke) ** 2
    y += 0.3 * circular_noise(r, n, lambda F: lp(F, 900, 1) * hp(F, 150, 2)) * (1 + 0.2 * np.sin(TAU * 1.5 * t))
    return circ_reverb(y, 0.45, 0.12, seed=42, lp0=5000, lp1=1500)


def sfx_beacon_place(r):
    y = np.zeros(ns(1.9))
    for k, dt in enumerate([0.0, 0.045, 0.085]):                                      # tripod legs
        place(y, (0.6 - 0.1 * k) * metal_hit(r, PANEL_MODES, scale=1.9 + 0.15 * k, tau_scale=0.45), dt)
    place(y, 0.9 * thud(r, 130, 80, tau=0.06, noise_amt=0.5, noise_lp=500), 0.0)
    place(y, 0.3 * servo(r, 0.26, 600, 1000), 0.2)                                   # mast extends
    place(y, 0.35 * click(r, 1.1), 0.46)
    place(y, 0.6 * bell(r, 1046.5, 0.5, BELL_GLASS, length=1.3), 0.52)                 # lamp on
    place(y, 0.55 * bell(r, 1567.98, 0.6, BELL_GLASS, length=1.3), 0.64)
    return reverb(y, 0.7, 0.2, seed=43, lp0=8000, lp1=2500)


# event -> (file name under sounds/sfx, builder, level offset dB, seamless loop); subtitle: subtitles.starhaven.<event>
SFX3 = {
    'rover.motor': ('rover_motor', sfx_rover_motor, -4.0, True),
    'rover.start': ('rover_start', sfx_rover_start, -1.0, False),
    'rover.charge': ('rover_charge', sfx_rover_charge, -9.0, True),
    'exosuit.step': ('exosuit_step', sfx_exosuit_step, -1.0, False),
    'exosuit.servo': ('exosuit_servo', sfx_exosuit_servo, -5.0, False),
    'exosuit.jets': ('exosuit_jets', sfx_exosuit_jets, 0.0, False),
    'exosuit.drill': ('exosuit_drill', sfx_exosuit_drill, -4.0, True),
    'storm.wind': ('storm_wind', sfx_storm_wind, -3.0, True),
    'storm.warning': ('storm_warning', sfx_storm_warning, -2.0, False),
    'detector.ping': ('detector_ping', sfx_detector_ping, -4.0, False),
    'shelter.deploy': ('shelter_deploy', sfx_shelter_deploy, -1.0, False),
    'machine.extractor': ('machine_extractor', sfx_machine_extractor, -8.0, True),
    'beacon.place': ('beacon_place', sfx_beacon_place, -2.0, False),
}


# ----------------------------------------------------------------------------------------------------------------------
# Music
# ----------------------------------------------------------------------------------------------------------------------
def render_pad_abs(song, stem, tline, lead_in=0.5, attack=2.2, release=3.0, octave=0, spread=0.5, **kw):
    """Like generate_audio.render_pad, but a bright_curve is evaluated on the song clock (slowly evolving pads)."""
    voices = merged(tline, 'voices')
    pans = np.linspace(-spread, spread, len(voices))
    for i, segs in enumerate(voices):
        for t0, t1, m in segs:
            s = max(0.0, t0 - lead_in)
            song.add(stem, pad_note(song.r, m2f(m + 12 * octave), t1 - s + 0.15, attack, release, t_abs=s, **kw), s,
                     pan=pans[i])


def dust_crackle(song, stem, rate=30.0, seed=11):
    """Very quiet dusty grain texture spread across the stereo field (crest limited to ~15 dB so a stray grain can
    never set the track's peak)."""
    buf = song.stem(stem, 0, 0)
    for ch in range(2):
        r = np.random.default_rng(zlib.crc32(song.name.encode()) + seed + ch)
        imp = np.zeros(song.n)
        k = r.poisson(rate * song.dur)
        imp[r.integers(0, song.n, size=k)] = r.choice([-1.0, 1.0], size=k) * r.uniform(0.3, 1.0, size=k)
        burst = r.standard_normal(ns(0.004)) * np.hanning(ns(0.004))                 # each tick is a tiny grain
        g = fft_filter(imp, lambda f: (bp(f, 3200, 1.3) + 0.3 * bp(f, 900, 1.0))
                       * np.abs(np.fft.rfft(burst, 2 * (len(f) - 1))))
        for _ in range(6):
            g = rms_norm(ga.limit(rms_norm(g), 4.0))
        buf[ch] += g.astype(np.float32)


def track_red_horizon():
    """Mars: vast, warm, lonely. D major with Lydian and Mixolydian colour; long evolving pads, a sparse breathy
    flute motif with a wide echo, glass bells, warm dusty wind."""
    song = Song('red_horizon', 204.0)
    r = song.r
    Dmaj9 = (38, [57, 64, 66, 69])
    Gmaj9s11 = (31, [57, 61, 62, 66])
    Asus2 = (33, [57, 59, 64, 69])
    Bm11 = (35, [57, 62, 64, 66])
    Em9 = (40, [55, 59, 62, 66])
    Cadd9 = (36, [55, 60, 62, 64])
    Gadd9 = (43, [57, 59, 62, 67])
    DoverFs = (42, [57, 62, 64, 69])
    Fsm7 = (42, [57, 61, 64, 66])
    Bm9 = (35, [57, 61, 62, 66])
    seq = [Dmaj9, Gmaj9s11, Dmaj9, Asus2,
           Bm11, Gmaj9s11, Em9, Asus2, Dmaj9, Cadd9, Gadd9, DoverFs,
           Em9, Fsm7, Gmaj9s11, Asus2, Bm9, Cadd9, Gadd9, Dmaj9]
    lens = [9.5] * 19 + [16.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(seq, lens)], 1.0)
    song.stem('pad', -20, 0.55)
    song.stem('low', -27, 0.3)
    song.stem('sub', -26, 0.1)
    song.stem('lead', -22, 0.5)
    song.stem('bells', -28, 0.85)
    song.stem('glass', -34, 0.8)
    song.stem('wind', -30, 0.3)
    song.stem('dust', -41, 0.2)

    def bright(tt):
        return (0.2 + 0.12 * smooth01((tt - 30) / 40) + 0.06 * smooth01((tt - 115) / 20)
                - 0.08 * smooth01((tt - 175) / 20) + 0.05 * np.sin(TAU * tt / 47.0))

    render_pad_abs(song, 'pad', tline, attack=4.0, release=5.0, nharm=7, detune=5.0, voices=3, spread=0.7,
                   bright_curve=bright)
    render_pad_abs(song, 'low', tline, attack=5.0, release=5.0, octave=-1, nharm=5, detune=3.0, voices=2,
                   spread=0.3, bright=0.25)
    render_bass(song, 'sub', tline, attack=2.5, release=3.5)
    for t0, d, bass, voices in tline:                                                  # high shimmer above the pad
        top = max(voices)
        n = ns(d + 5)
        sig = np.sin(TAU * m2f(top + 12) * tl(n) + r.uniform(0, TAU)) * note_env(n, 4.5, d, 5.0)
        song.add('glass', sig, t0 + 1.5, pan=0.55 if (t0 // 9.5) % 2 else -0.55)
    MEL = [(39.5, 69, 2.5), (42.0, 74, 2.0), (44.0, 76, 3.5), (48.0, 73, 3.0), (51.0, 74, 5.0),
           (58.5, 71, 2.5), (61.0, 74, 2.0), (63.0, 78, 3.5), (67.0, 76, 7.0),
           (77.5, 81, 3.0), (80.5, 78, 2.0), (82.5, 76, 2.5), (86.5, 79, 3.0), (89.5, 76, 4.5),
           (96.5, 74, 2.5), (99.0, 71, 2.0), (101.0, 69, 3.0), (105.5, 66, 6.0),
           (124.5, 73, 2.5), (127.0, 76, 2.0), (129.0, 81, 4.0), (133.5, 78, 3.0), (136.5, 79, 2.0),
           (138.5, 81, 3.5), (143.0, 83, 3.0), (146.0, 81, 2.0), (148.0, 76, 4.0),
           (153.0, 78, 3.0), (156.0, 74, 2.0), (158.0, 73, 3.5), (162.5, 76, 3.0), (165.5, 72, 2.0),
           (167.5, 67, 3.5), (172.0, 69, 3.0), (175.0, 71, 2.0), (177.0, 74, 3.0), (181.5, 69, 8.0)]
    lead = np.zeros((2, song.n))
    for t0, m, ln in MEL:
        sig = flute_note(r, m2f(m), ln, attack=0.35, release=1.6, vib=0.003, breath=0.08)
        place(lead, np.vstack([sig, sig]) * np.array([[0.95], [1.0]]), t0)
    song.stems['lead'][0] += pingpong(lead, 0.9, fb=0.38, taps=5, lpf=2600).astype(np.float32)
    busy = [(m0 - 3, m1 + 3) for m0, m1 in [(39.5, 56), (58.5, 74), (77.5, 94), (96.5, 111.5), (124.5, 152),
                                            (153, 189.5)]]
    t = 7.0
    while t < 192:
        if not any(a <= t <= b for a, b in busy):
            _, voices = chord_at(tline, t)
            cands = sorted({m + 12 * o for m in voices for o in (1, 2) if 74 <= m + 12 * o <= 90})
            m = cands[r.integers(len(cands))]
            song.add('bells', bell(r, m2f(m), r.uniform(1.6, 2.4), BELL_GLASS, length=6.5), t,
                     pan=r.uniform(-0.8, 0.8), gain=r.uniform(0.4, 0.75))
        t += r.uniform(3.0, 6.0)
    wind_layer(song, 'wind', base=520, depth=1.0, gain_lp=2400, seeds=(3, 4))
    dust_crackle(song, 'dust', rate=5.0)
    return song.render(rt60=6.5), 'Red Horizon'


def track_dust_front():
    """Mars storm: tense. D minor / Phrygian drones, chord-tuned wind pads, heartbeat pulses, a low cello line."""
    song = Song('dust_front', 184.0, bpm=76)
    r = song.r
    Dm7 = (38, [53, 57, 60, 62])
    EbD = (38, [51, 55, 58, 62])
    Bbmaj7 = (34, [53, 57, 58, 62])
    Cm9 = (36, [51, 55, 60, 62])
    Gm = (31, [50, 55, 58, 62])
    A7 = (33, [52, 55, 57, 61])
    Dsus2 = (38, [50, 57, 62, 64])
    seq = [Dm7, EbD, Dm7, Bbmaj7, Cm9, Dm7, EbD, Gm, A7, Dm7, Bbmaj7, EbD, Gm, Dsus2]
    tline = timeline([(b, v, 16) for b, v in seq], song.beat)
    end = tline[-1][0] + tline[-1][1]
    song.stem('drone', -21, 0.4)
    song.stem('npad', -23, 0.5)
    song.stem('sub', -25, 0.1)
    song.stem('cello', -24, 0.45)
    song.stem('kick', -28, 0.05)
    song.stem('pulse', -28, 0.25)
    song.stem('ping', -31, 0.9)
    song.stem('wind', -26, 0.3)
    t = tl(song.n)
    tension = smooth01((t - 70) / 20) * (1 - smooth01((t - 125) / 20))                # middle third leans in
    for m, a, pan in [(38, 1.0, -0.2), (45, 0.55, 0.25)]:
        d = pad_note(r, m2f(m), end + 2.0, attack=6.0, release=6.0, nharm=10, bright=0.2, detune=9.0, voices=3)
        tt = tl(d.shape[1])
        song.add('drone', d * (1 + 0.25 * np.sin(TAU * tt / 19.0 + r.uniform(0, TAU))), 0.0, pan=pan, gain=a)
    eb = pad_note(r, m2f(39), 60.0, attack=12.0, release=12.0, nharm=8, bright=0.18, detune=7.0, voices=2)
    song.add('drone', eb, 66.0, gain=0.35)                                             # creeping b2
    render_bass(song, 'sub', tline, attack=2.0, release=3.0)
    # wind-like pads: noise through narrow resonances tuned to the chord, crossfaded between chords
    nfft, hop = 4096, 1024
    fr = np.fft.rfftfreq(nfft, 1 / SR)
    G = np.array([sum(bp(fr, m2f(v + 12), 0.05) + 0.4 * bp(fr, 2 * m2f(v + 12), 0.04) for v in voices)
                  for _, _, _, voices in tline])
    bounds = np.array([(t0, t0 + d) for t0, d, _, _ in tline])

    def chord_weights(tc):
        a = smooth01((tc - bounds[:, 0] + 1.5) / 3.0)
        b = 1 - smooth01((tc - bounds[:, 1] + 1.5) / 3.0)
        a[:, 0] = 1.0
        b[:, -1] = 1.0
        return a * b

    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + 50 + ch)
        ph = rr.uniform(0, TAU, 2)

        def shape(tc, f, ph=ph):
            w = chord_weights(tc)
            gust = 0.6 + 0.4 * np.sin(TAU * tc / 17.0 + ph[0]) ** 2 * (0.7 + 0.3 * np.sin(TAU * tc / 7.3 + ph[1]))
            return (w @ G) * gust

        nz = tv_filter(rr.standard_normal(song.n), shape, nfft, hop)
        song.stems['npad'][0][ch] += (rms_norm(nz) * (0.7 + 0.5 * tension)).astype(np.float32)
    # pulses: a slow heartbeat, denser while the tension peaks
    total = int(round(end / song.beat))
    for k in range(64, 2 * total - 16):
        b = k / 2.0
        tt = b * song.beat
        lvl = smooth01((b - 32) / 16) * (1 - smooth01((b - 196) / 16))
        if lvl <= 0:
            continue
        ten = float(smooth01((tt - 70) / 20) * (1 - smooth01((tt - 125) / 20)))
        bass, voices = chord_at(tline, tt + 1e-6)
        if b % 4 == 0:
            song.add('kick', soft_kick(r, 64, 40), tt, gain=lvl)
        elif b % 4 == 0.5:
            song.add('kick', soft_kick(r, 60, 38), tt, gain=0.5 * lvl)
        root = bass + 12 if bass + 12 >= 43 else bass + 24
        if b % 2 == 0 or (ten > 0.5 and b % 1 == 0):
            vel = lvl * (0.55 if b % 2 == 0 else 0.3 * ten) * r.uniform(0.9, 1.05)
            song.add('pulse', pluck_note(r, m2f(root), vel, tau=0.22, bright=0.25, length=0.9), tt,
                     pan=0.2 if (k // 2) % 2 else -0.2)
    CELLO = [(68, 48, 6), (74, 50, 6), (82, 53, 6), (88, 50, 8), (98, 51, 8), (106, 50, 6), (114, 50, 4),
             (118, 46, 8), (130, 49, 6), (136, 45, 8), (146, 50, 10)]
    for b, m, ln in CELLO:
        song.add('cello', string_note(r, m2f(m), ln * song.beat, attack=1.6, release=2.5), b * song.beat, pan=0.1)
    tt = 14.0
    while tt < 165:
        _, voices = chord_at(tline, tt)
        m = sorted(voices)[r.integers(4)] + 24
        song.add('ping', bell(r, m2f(m), 1.3, BELL_GLASS, length=5.0), tt, pan=r.uniform(-0.8, 0.8),
                 gain=r.uniform(0.45, 0.8))
        tt += r.uniform(9.0, 15.0)
    wind_layer(song, 'wind', base=340, depth=1.2, gain_lp=2200, seeds=(7, 8))
    return song.render(rt60=5.0), 'Dust Front'


def track_hearthlight():
    """Mars habitat: calm, warm, homely. E-flat major, rolled soft chords, a kalimba-like tune, low flute."""
    song = Song('hearthlight', 168.0, bpm=64)
    r = song.r
    Ebmaj9 = (39, [55, 58, 62, 65])
    Cm9 = (36, [55, 58, 62, 63])
    Abmaj9 = (44, [55, 58, 60, 63])
    Bb7sus = (46, [53, 56, 60, 63])
    Gm7 = (43, [53, 58, 62, 67])
    EboverG = (43, [55, 58, 63, 65])
    Fm9 = (41, [55, 56, 60, 63])
    Bb = (46, [53, 58, 62, 65])

    def c(ch, beats=8):
        return (ch[0], ch[1], beats)

    CH = [c(Ebmaj9), c(Cm9), c(Abmaj9), c(Bb7sus), c(Ebmaj9), c(Gm7), c(Abmaj9), c(Bb7sus),
          c(Cm9), c(Gm7), c(Abmaj9), c(EboverG), c(Fm9), c(Bb7sus, 4), c(Bb, 4),
          c(Ebmaj9), c(Cm9), c(Abmaj9), c(Bb7sus), c(Fm9), c(Bb7sus), c(Ebmaj9, 12)]
    tline = timeline(CH, song.beat)
    song.stem('pad', -23, 0.5)
    song.stem('ep', -21, 0.4)
    song.stem('sub', -25, 0.1)
    song.stem('kalimba', -22, 0.5)
    song.stem('flute', -26, 0.45)
    song.stem('sparkle', -35, 0.9)
    song.stem('room', -41, 0.0)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=6, bright=0.33, detune=5.0, voices=2)
    render_bass(song, 'sub', tline, attack=1.2, release=2.0)
    for t0, d, bass, voices in tline:
        nb = int(round(d / song.beat))
        notes = sorted(voices)
        hits = [(0, notes, 0.6)]
        if nb >= 8:
            hits.append((4, notes[1:] if r.random() < 0.5 else notes[:3], 0.4))
        for pb, nts, vel in hits:
            for k, m in enumerate(nts):
                song.add('ep', ep_note(r, m2f(m), 3.5 * song.beat, vel * r.uniform(0.9, 1.05)),
                         t0 + pb * song.beat + 0.035 * k + r.uniform(0, 0.006), pan=-0.3 + 0.2 * k)
    MEL = [(32, 70, 2), (34, 74, 2), (36, 75, 4), (40, 74, 2), (42, 70, 2), (44, 67, 4),
           (48, 72, 2), (50, 75, 2), (52, 79, 4), (56, 77, 3), (59, 75, 1), (60, 72, 4),
           (64, 75, 2), (66, 79, 2), (68, 82, 4), (72, 79, 2), (74, 77, 2), (76, 74, 4),
           (80, 72, 2), (82, 75, 2), (84, 80, 4), (88, 79, 3), (91, 77, 1), (92, 75, 4),
           (96, 72, 2), (98, 75, 2), (100, 79, 4), (104, 77, 4), (108, 74, 4),
           (112, 75, 3), (115, 79, 1), (116, 82, 4), (120, 84, 2), (122, 82, 2), (124, 79, 4),
           (128, 80, 2), (130, 79, 2), (132, 75, 4), (136, 77, 2), (138, 75, 2), (140, 72, 4),
           (144, 68, 2), (146, 72, 2), (148, 75, 4), (152, 77, 2), (154, 72, 2), (156, 70, 4),
           (160, 70, 2), (162, 75, 8)]
    for b, m, ln in MEL:
        sig = pluck_note(r, m2f(m), 0.75, tau=0.9 + 0.12 * ln, bright=0.42, nharm=8, length=max(3.0, ln * 1.2 + 2))
        sig = sig + 0.15 * pluck_note(r, m2f(m + 12), 0.75, tau=0.5, bright=0.2, nharm=3, length=len(sig) / SR)
        song.add('kalimba', sig, b * song.beat, pan=0.15)
    FLUTE = [(96, 63, 8), (104, 63, 4), (108, 62, 4), (112, 62, 8), (120, 63, 8), (128, 63, 8), (136, 63, 4),
             (140, 60, 4), (144, 60, 8), (152, 58, 8), (160, 58, 10)]
    render_melody(song, 'flute', FLUTE, flute_note, pan=-0.2, attack=0.5, release=1.5, vib=0.003, breath=0.06)
    tt = 12.0
    while tt < 150:
        _, voices = chord_at(tline, tt)
        m = sorted(voices)[r.integers(4)] + 24
        song.add('sparkle', bell(r, m2f(m), 1.2, BELL_GLASS, length=4.0), tt, pan=r.uniform(-0.8, 0.8),
                 gain=r.uniform(0.4, 0.8))
        tt += r.uniform(6, 12)
    room = np.zeros((2, song.n))
    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + 90 + ch)
        room[ch] = rms_norm(fft_filter(rr.standard_normal(song.n), lambda f: lp(f, 350, 2) * hp(f, 45, 1)))
    song.stems['room'][0] += room.astype(np.float32)
    return song.render(rt60=3.4), 'Hearthlight'


MUSIC3 = {
    'red_horizon': track_red_horizon,
    'dust_front': track_dust_front,
    'hearthlight': track_hearthlight,
}

MUSIC_EVENTS3 = {
    'music.mars': ['red_horizon'],
    'music.mars_storm': ['dust_front'],
    'music.mars_habitat': ['hearthlight'],
}


# ----------------------------------------------------------------------------------------------------------------------
# Jobs, sounds.json, verification
# ----------------------------------------------------------------------------------------------------------------------
def build(job):
    kind, name = job
    t0 = time.time()
    if kind == 'sfx':
        fname, fn, level, loop = next(v for v in SFX3.values() if v[0] == name)
        x = master_sfx(fn(rng_for(name)), level, loop)
        encode(x, os.path.join(SOUNDS, 'sfx', fname + '.ogg'), ga.SFX_QUALITY)
    else:
        st, title = MUSIC3[name]()
        x = master_music(st, fade_in=5.0, fade_out=10.0)
        encode(x, os.path.join(SOUNDS, 'music', name + '.ogg'), ga.MUSIC_QUALITY, title=title)
    return name, time.time() - t0


def write_sounds_json():
    """Adds/replaces the Stage 3 events, keeping every other event (and its order) as it is."""
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path) as fh:
        data = json.load(fh)
    for event, (fname, *_rest) in SFX3.items():
        data[event] = {'subtitle': f'subtitles.starhaven.{event}', 'sounds': [f'starhaven:sfx/{fname}']}
    for event, tracks in MUSIC_EVENTS3.items():
        data[event] = {'sounds': [{'name': f'starhaven:music/{t}', 'stream': True} for t in tracks]}
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def seam_report(path):
    """Loop seam check on the decoded file. Returns (samples, seam jump / p99.9 interior jump, seam HF energy / median
    window, seam HF energy / max window, percentile of the seam among all windows' HF energy, seam spectral
    distance / p99 adjacent-window distance)."""
    x = decode(path, 1)
    n = len(x)
    d = np.abs(np.diff(x))
    jump = abs(x[0] - x[-1]) / np.percentile(d, 99.9)
    # HF energy (2nd difference) in 5 ms windows; the seam window straddles end->start
    w = ns(0.005)
    y = np.concatenate([x[-w:], x[:w]])
    hf = lambda s: np.mean(np.diff(s, 2) ** 2)
    seam_hf = hf(y)
    wins = [hf(x[i:i + 2 * w]) for i in range(0, n - 2 * w, w)]
    med, mx = np.median(wins), np.max(wins)
    # spectral continuity: log spectra of 2048-sample windows, adjacent-window distances vs the end->start pair
    m = 2048
    han = np.hanning(m)
    spec = lambda s: 20 * np.log10(np.abs(np.fft.rfft(s * han))[5:700] + 1e-9)  # ~100 Hz - 15 kHz
    starts = list(range(0, n - m + 1, m))
    S = [spec(x[i:i + m]) for i in starts]
    adj = [np.sqrt(np.mean((S[i + 1] - S[i]) ** 2)) for i in range(len(S) - 1)]
    seam_d = np.sqrt(np.mean((spec(x[:m]) - spec(x[n - m:])) ** 2))
    pct = 100.0 * np.mean(np.array(wins) < seam_hf)
    return n, jump, seam_hf / med, seam_hf / mx, pct, seam_d / np.percentile(adj, 99)


def verify():
    ok = ga.verify()
    loops = [('sfx/' + v[0] + '.ogg') for v in SFX3.values() if v[3]] + ['sfx/machine_hum.ogg', 'sfx/engine_roar.ogg']
    print('\nloop seams (decoded): jump = |x[0]-x[-1]| / p99.9 interior step; HF = 2nd-difference energy of the 10 ms '
          'around the seam / median (max) 10 ms window; spec = end->start spectral distance / p99 adjacent distance')
    print(f"{'file':28s} {'samples':>8s} {'dur(s)':>7s} {'jump':>6s} {'HF/med':>7s} {'HF/max':>7s} {'HF pct':>7s} "
          f"{'spec':>6s}")
    for rel in loops:
        n, jump, hm, hx, pct, sd = seam_report(os.path.join(SOUNDS, rel))
        flag = '' if (jump < 1.0 and hx < 1.0 and sd < 1.0) else '  SEAM?'
        ok &= not flag
        print(f'{rel:28s} {n:8d} {n / SR:7.3f} {jump:6.2f} {hm:7.2f} {hx:7.2f} {pct:6.0f}% {sd:6.2f}{flag}')
    print('STAGE 3 VERIFY OK' if ok else 'STAGE 3 VERIFY FAILED')
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--only', help="'sfx', 'music' or one sound/track file name (e.g. rover_motor)")
    ap.add_argument('--verify', action='store_true', help='only verify existing files')
    ap.add_argument('--jobs', type=int, default=min(4, os.cpu_count() or 1))
    a = ap.parse_args()
    if not a.verify:
        jobs = [('music', n) for n in MUSIC3] + [('sfx', v[0]) for v in SFX3.values()]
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
