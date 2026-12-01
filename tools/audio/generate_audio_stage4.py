#!/usr/bin/env python3
"""Starhaven Stage 4 audio (the outer worlds): oxygen, geyser, asteroid drill, submarine, Venus wind and Europa ice
effects plus one music track per destination (Mercury, Venus, the asteroid belt, Jupiter, Europa, Europa's ocean,
Saturn, Titan, Enceladus).

Run:   python3 tools/audio/generate_audio_stage4.py              # everything (+ verification, spectra, loop seams)
       python3 tools/audio/generate_audio_stage4.py --only sfx   # or: music, or one name like oxygen_refill / ringlight
       python3 tools/audio/generate_audio_stage4.py --verify     # only re-check the files already written
       python3 tools/audio/generate_audio_stage4.py --jobs 2     # worker processes (default: up to 4)

Reuses the building blocks, the mastering chain, the loudness targets and the encoder settings of generate_audio.py
and the loop helpers of generate_audio_stage3.py (same quality bar: mono 44.1 kHz effects at vorbis q4, stereo music
at q1.5, decoded peaks around -3 dBFS, effects at an "active" RMS of -17 dBFS plus a per-sound offset, music at
-20 dBFS). Files go to sounds/sfx/<event with the dot replaced by an underscore>.ogg and sounds/music/<track>.ogg; the
events are merged into sounds.json next to the earlier ones (every other event is kept as it is). The English subtitle
strings are written to docs/audio/stage4_subtitles.json (key -> text) for whoever edits the lang file.

Loops (oxygen_hiss_leak, drill_asteroid, submarine_motor, venus_wind) are exact circular signals: every partial and
modulation completes a whole number of cycles in the loop, noise is periodic, grains wrap around the end, time-varying
filters run on a circular STFT whose hop divides the loop length, and the reverb is a circular convolution. The
verification step measures the seam of every Stage 4 loop (with two Stage 3 loops for comparison) and prints a
spectral profile (centroid, band shares, stereo width, level movement) of every Stage 4 file as a listening proxy.

Music: each place has its own key, palette and mood.
  quicksilver   (Mercury)        B Lydian: bright wavering heat-shimmer, struck and bowed metallic bells, slow
  sulphur_veil  (Venus)          C# Phrygian: saturated low drones, cello, distant thunder swells, a tolling low bell
  drift_field   (asteroid belt)  F Lydian: sparse plucks hard left/right with ping-pong echoes, weightless harp gestures
  banded_giant  (Jupiter)        C major/Mixolydian: huge low pads, formant choir, slow horn, radio "whistlers"
  glass_shell   (Europa)         F# minor: thin cold pad, glass-harmonica tones, crystal bells, lonely whistle melody
  under_the_ice (Europa ocean)   Bb minor: low-passed, deep slow pulses, whale-like glides, bioluminescent shimmer
  ringlight     (Saturn)         Ab major: ringing bell-pluck arpeggios circling the stereo field, majestic strings
  amber_haze    (Titan)          G Dorian: warm amber pad with tape drift, chord-tuned haze, low breathy flute
  snowlight     (Enceladus)      E Lydian: airy tuned-breath pad, celesta tune, sparkling ice runs, distant plumes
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
import generate_audio_stage3 as s3  # noqa: E402
from generate_audio import (SR, TAU, ns, tl, rng_for, smooth01, m2f, phase_of, place, peak_norm,  # noqa: E402
                            rms_norm, raised_fade, note_env, lp, hp, bp, fft_filter, shaped_noise, static_noise,
                            circular_noise, reverb, metal_hit, thud, click, bell, BELL_SOFT, BELL_GLASS, PANEL_MODES,
                            master_sfx, master_music, encode, pad_note, pluck_note, flute_note, soft_kick,
                            string_note, pingpong, Song, timeline, chord_at, merged, render_bass, wind_layer, decode)
from generate_audio_stage3 import (place_circ, tv_filter_circ, circ_reverb, grain, motor_tone, gravel_layer,  # noqa
                                   render_pad_abs, seam_report)
import numpy as np  # noqa: E402

ASSETS, SOUNDS, ROOT = ga.ASSETS, ga.SOUNDS, ga.ROOT
SUBTITLES_JSON = os.path.join(ROOT, 'docs', 'audio', 'stage4_subtitles.json')


# ----------------------------------------------------------------------------------------------------------------------
# Small shared pieces
# ----------------------------------------------------------------------------------------------------------------------
def bubble(r, f0, d):
    """One rising underwater bubble blip (resonance that chirps up as the bubble shrinks)."""
    m = ns(d * 3)
    tb = tl(m)
    fb = f0 * (1 + 2.2 * tb / d)
    return np.sin(phase_of(fb, m)) * np.exp(-tb / (d / 2.5)) * smooth01(tb / 0.001)


def slow_noise(r, n, fc):
    """Zero-mean, unit-RMS random curve with nothing above about fc Hz (for irregular modulation)."""
    return rms_norm(fft_filter(r.standard_normal(n), lambda f: lp(f, fc, 2), pad=0.5))


ICE_MODES = [(68, 0.6, 0.11), (143, 0.75, 0.08), (231, 0.7, 0.065), (377, 0.55, 0.05), (590, 0.4, 0.04),
             (911, 0.25, 0.03), (1370, 0.12, 0.02)]                                                        # (Hz, amplitude, decay s)


# ----------------------------------------------------------------------------------------------------------------------
# Sound effects
# ----------------------------------------------------------------------------------------------------------------------
def sfx_oxygen_refill(r):
    """Valve cracks open, a pressurised hiss flows into the suit (rising as back-pressure builds), valve seats."""
    dur = 1.3
    close = 1.0
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.45 * click(r, 1.3), 0.0)                                               # valve cracks open
    burst = rms_norm(static_noise(r, dur, lambda F: hp(F, 1500, 2) * lp(F, 11000, 2)))
    y += 0.5 * burst * np.exp(-t / 0.04) * smooth01(t / 0.002)
    fc = lambda tc: 2300 * 2 ** (0.55 * smooth01(tc / close))                          # noqa: E731
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, fc(tc), 0.7) + 0.2 * hp(F, 6000, 2) * lp(F, 12000, 2)
                                 + 0.22 * bp(F, 700, 1.0)))
    env = smooth01(t / 0.025) * (1 - 0.35 * smooth01(t / close)) * np.where(t < close, 1.0,
                                                                           np.exp(-(t - close) / 0.025))
    flutter = 1 + 0.06 * np.sin(TAU * 23 * t) + 0.04 * np.sin(TAU * 37 * t + 1.0)
    y += 0.75 * hiss * env * flutter
    y += 0.04 * np.sin(phase_of(3100 + 500 * smooth01(t / close), n)) * env * (0.5 + 0.5 * smooth01(t / 0.3))
    place(y, 0.5 * click(r, 0.95), close + 0.01)                                      # valve seats: soft click
    place(y, 0.22 * metal_hit(r, PANEL_MODES, scale=2.4, tau_scale=0.35), close + 0.012)
    return reverb(y, 0.3, 0.1, seed=51, lp0=7000, lp1=2500)


def sfx_oxygen_hiss_leak(r):
    """Exact 3 s loop: thin high leak hiss with a faint wavering whistle and an irregular (periodic) sputter."""
    T = 3.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 6)
    hiss = circular_noise(r, n, lambda F: bp(F, 6200, 0.45) + 0.4 * bp(F, 9500, 0.35) + 0.12 * bp(F, 2600, 0.6))
    flutter = 1 + 0.08 * np.sin(TAU * (7 / T) * t + p[0]) + 0.05 * np.sin(TAU * (31 / T) * t + p[1])
    sputter = np.clip(1 + 0.22 * circular_noise(r, n, lambda F: lp(F, 9, 2)), 0.4, None)
    y = hiss * flutter * sputter
    whistle = np.sin(TAU * 4410 * t + 0.8 * np.sin(TAU * (2 / T) * t + p[2]))           # 13230 whole cycles
    y += 0.06 * whistle * (0.55 + 0.45 * np.sin(TAU * (1 / T) * t + p[3]))
    return circ_reverb(y, 0.25, 0.08, seed=52, lp0=9000, lp1=3000)


def sfx_geyser_burst(r):
    """Enceladus geyser: deep rumble and gurgle building from below, then a hissing ice-spray burst with crystals."""
    dur = 3.3
    erupt = 1.15
    n = ns(dur)
    t = tl(n)
    post = t - erupt
    after = np.where(post > 0, 1.0, 0.0)
    rum = rms_norm(shaped_noise(r, dur, lambda tc, F: lp(F, 90 + 170 * smooth01(tc / erupt), 2) * hp(F, 22, 2)))
    rum_env = (smooth01(t / 0.03) * (0.22 + 0.78 * smooth01(t / 0.95) ** 1.4)
               * np.where(post < 0, 1.0, 0.35 + 0.65 * np.exp(-np.clip(post, 0, None) / 0.9)))
    y = 0.9 * rum * rum_env
    f = 34 + 22 * smooth01(t / erupt)
    y += 0.4 * np.sin(phase_of(f, n)) * smooth01(t / 0.6) * np.where(post < 0, 1.0, np.exp(-np.clip(post, 0, None)
                                                                                       / 0.45))
    gurgle = rms_norm(static_noise(r, dur, lambda F: bp(F, 260, 0.8)))                  # pressure pockets
    pockets = np.clip(slow_noise(r, n, 7.0), 0, None) ** 1.5
    y += 0.35 * gurgle * pockets * smooth01((t - 0.2) / 0.6) * (1 - smooth01((t - erupt) / 0.15))
    place(y, 1.9 * thud(r, 70, 32, glide=0.08, tau=0.3, noise_amt=0.8, noise_lp=600), erupt)

    def jet_fc(tc):
        x = tc - erupt
        return 900 * 2 ** (1.6 * smooth01(x / 0.25) - 0.6 * smooth01((x - 0.4) / 1.6))

    jet = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, jet_fc(tc), 1.3) + 0.5 * hp(F, 5000, 2) * lp(F, 13000, 2)
                                + 0.3 * lp(F, 250, 2) * hp(F, 30, 1)))
    jet_env = after * smooth01(post / 0.05) * (0.35 + 0.65 * np.exp(-np.clip(post, 0, None) / 0.7))
    jet_env *= np.cos(0.5 * np.pi * np.clip((t - 2.4) / 0.85, 0, 1)) ** 2
    flutter = 1 + 0.12 * slow_noise(r, n, 18.0)
    y += 1.1 * jet * jet_env * flutter
    tt = erupt + 0.05                                                                   # ice crystals raining out
    while tt < dur - 0.35:
        dens = 260 * np.exp(-(tt - erupt) / 0.8) + 25
        a = 0.35 * np.exp(-(tt - erupt) / 1.2) * r.uniform(0.3, 1.0)
        place(y, a * grain(r, r.uniform(4500, 10000), r.uniform(0.003, 0.01), 0.8, tau=0.002), tt)
        tt += r.exponential(1 / dens)
    return reverb(y, 1.4, 0.2, seed=53, lp0=7000, lp1=1500)


def sfx_drill_asteroid(r):
    """Exact 2 s loop: 140 Hz drill motor with inverter and gearbox whine, bit grinding rock at 4 rev/s, metal squeal
    against the rock, rock chips spraying off."""
    T = 2.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 6)
    f = 140.0 * (1 + 0.01 * np.sin(TAU * 1.0 * t + p[0]))
    y = 0.35 * rms_norm(motor_tone(phase_of(f, n), whine=0.45))
    y += 0.05 * np.sin(TAU * 1960 * t + 0.3 * np.sin(TAU * 1.0 * t + p[1]))              # gearbox
    rot = 1 + 0.35 * np.sin(TAU * 4 * t + p[2]) + 0.15 * np.sin(TAU * 8 * t + p[3]) + 0.1 * np.sin(TAU * 12 * t + p[4])
    grind = circular_noise(r, n, lambda F: bp(F, 1100, 1.1) + 0.5 * bp(F, 2900, 0.8) + 0.3 * lp(F, 300, 2)
                           * hp(F, 60, 2))
    y += 0.5 * grind * rot
    squeal = circular_noise(r, n, lambda F: bp(F, 2350, 0.025) + 0.7 * bp(F, 3710, 0.02) + 0.5 * bp(F, 5230, 0.018))
    bite = np.clip(circular_noise(r, n, lambda F: lp(F, 12, 2)), 0, None) ** 1.5
    y += 0.2 * squeal * bite
    for k in range(8):                                                                   # bit catches the rock
        place_circ(y, 0.25 * thud(r, 120, 75, glide=0.02, tau=0.03, noise_amt=0.7, noise_lp=900), k * T / 8 + 0.03)
    y += 0.3 * gravel_layer(r, n, rate=90, wheel_hz=4.0, big_count=5)
    y += 0.25 * circular_noise(r, n, lambda F: lp(F, 150, 2) * hp(F, 35, 2))
    return circ_reverb(y, 0.4, 0.1, seed=54, lp0=6000, lp1=2000)


def sfx_submarine_motor(r):
    """Exact 4 s loop: muffled 92 Hz electric thruster hum, three soft propeller pulses per second, water wash and a
    few bubbles, all heard through water and hull (low-passed)."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 4)
    f = 92.0 * (1 + 0.006 * np.sin(TAU * 0.5 * t + p[0]))
    hum = rms_norm(motor_tone(phase_of(f, n), whine=0.4))
    prop = 0.5 + 0.5 * np.cos(TAU * 3.0 * t + p[1])
    y = 0.5 * hum * (0.85 + 0.15 * prop)
    wash = circular_noise(r, n, lambda F: bp(F, 190, 0.9) + 0.4 * lp(F, 90, 2) * hp(F, 30, 2))
    y += 0.55 * wash * (0.45 + 0.55 * prop ** 2) * (1 + 0.1 * np.sin(TAU * 0.25 * t + p[2]))
    y += 0.25 * circular_noise(r, n, lambda F: lp(F, 500, 2) * hp(F, 120, 2))
    y += 0.12 * circular_noise(r, n, lambda F: bp(F, 1400, 1.0)) * prop ** 4                # soft cavitation
    bub = np.zeros(n)
    for _ in range(14):
        place_circ(bub, bubble(r, np.exp(r.uniform(np.log(250), np.log(700))), r.uniform(0.02, 0.05)),
                   r.uniform(0, T), r.uniform(0.4, 1.0))
    y += 0.15 * rms_norm(bub)
    y = fft_filter(y, lambda F: lp(F, 1100, 2), circular=True)
    return circ_reverb(y, 0.6, 0.15, seed=55, lp0=2500, lp1=800)


def sfx_submarine_sonar(r):
    """One clean 1.25 kHz ping with a faint beating partial, then darker returning echoes in a long underwater tail."""
    y = np.zeros(ns(2.6))
    m = ns(1.6)
    t = tl(m)
    f = 1250 * (1 - 0.006 * smooth01(t / 0.8))
    ph = phase_of(f, m)
    ping = (np.sin(ph) + 0.08 * np.sin(2 * ph) + 0.15 * np.sin(TAU * 1255.6 * t)) * smooth01(t / 0.006)
    ping *= (0.6 * np.exp(-t / 0.12) + 0.4 * np.exp(-t / 0.4)) * raised_fade(m, 0, ns(0.25))
    place(y, ping, 0.0)
    echo = fft_filter(ping, lambda F: bp(F, 1250, 0.6) * lp(F, 1800, 2))
    for k, (dt, a) in enumerate([(0.55, 0.32), (1.1, 0.15), (1.6, 0.06)]):
        place(y, a * echo, dt)
    return reverb(y, 1.8, 0.35, seed=56, lp0=3000, lp1=700)


def sfx_venus_wind(r):
    """Exact 10 s loop: a heavy, slow roar in a dense atmosphere: low resonant roar and moan gliding on periodic
    curves, a thick sub rumble, very little hiss."""
    T = 10.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 8)

    def gust(x):
        return 0.7 + 0.18 * np.sin(TAU * x / T + p[0]) + 0.12 * np.sin(TAU * 2 * x / T + p[1])

    def roar_fc(x):
        return 150 * 2 ** (0.4 * np.sin(TAU * x / T + p[2]) + 0.2 * np.sin(TAU * 3 * x / T + p[3]))

    def moan_fc(x):
        return 330 * 2 ** (0.3 * np.sin(TAU * 2 * x / T + p[4]) + 0.15 * np.sin(TAU * 5 * x / T + p[5]))

    def shape(tc, f):
        g = gust(tc)
        return (g ** 1.5 * bp(f, roar_fc(tc), 0.35) + 0.5 * g ** 2 * bp(f, moan_fc(tc), 0.15)
                + 0.9 * g * lp(f, 260, 2) * hp(f, 30, 2) + 0.05 * g ** 3 * bp(f, 2200, 0.8))

    y = rms_norm(tv_filter_circ(r.standard_normal(n), shape, nfft=3920, hop=980))
    y += 0.5 * circular_noise(r, n, lambda F: lp(F, 55, 2) * hp(F, 20, 2)) * gust(t)
    return circ_reverb(y, 1.5, 0.15, seed=57, lp0=3000, lp1=800)


def sfx_europa_ice_creak(r):
    """Deep ice-shell groan: a stick-slip pulse train whose rate glides 16 -> 54 -> 32 Hz, ringing the low modes of the
    ice, over a sub groan; a small crack and a few ticks as the stress lets go. Dark, cavernous tail."""
    dur = 2.7
    n = ns(dur)
    t = tl(n)
    rate = 16 + 38 * smooth01((t - 0.1) / 1.0) - 22 * smooth01((t - 1.3) / 0.9)
    rate = rate * (1 + 0.08 * slow_noise(r, n, 6.0))
    cyc = np.floor(np.cumsum(rate) / SR)
    idx = np.nonzero(np.diff(cyc) > 0)[0] + 1
    imp = np.zeros(n)
    imp[idx] = r.uniform(0.4, 1.0, size=len(idx))
    imp[ns(0.004)] = 1.0                                                                # the first slip
    env = 0.3 + 0.7 * note_env(n, 0.3, 1.9, 0.6)
    env *= note_env(n, 0.004, 1.9, 0.6)
    imp *= env
    m = ns(0.5)                                                                         # causal modal response
    tm = tl(m)
    ir = sum(a * np.exp(-tm / tau) * np.sin(TAU * f0 * tm + r.uniform(0, TAU)) for f0, a, tau in ICE_MODES)
    ir *= smooth01(tm / 0.0015)
    body = ga.convolve(imp, ir, n)
    grit = rms_norm(fft_filter(imp, lambda F: bp(F, 1500, 0.8), pad=0.05))               # friction grit per slip
    y = rms_norm(body) + 0.2 * rms_norm(fft_filter(grit, lambda F: lp(F, 3000, 1), pad=0.05))
    gf = 41 + 9 * smooth01(t / 1.2) - 6 * smooth01((t - 1.4) / 1.0)
    y += 0.35 * np.sin(phase_of(gf, n)) * env
    crack_at = 1.82
    place(y, 0.7 * grain(r, 2600, 0.03, 1.4, tau=0.006), crack_at)
    place(y, 0.6 * metal_hit(r, [(310, 1.0, 0.12), (742, 0.6, 0.08), (1290, 0.35, 0.05), (2110, 0.2, 0.03)],
                             scale=1.0, tau_scale=0.8, bright=2200), crack_at)
    for dt in (0.11, 0.19, 0.34):
        place(y, 0.2 * grain(r, r.uniform(3000, 5000), 0.008, 1.0, tau=0.002), crack_at + dt)
    return reverb(y, 1.6, 0.3, seed=58, lp0=4000, lp1=900)


# event -> (file name under sounds/sfx, builder, level offset dB, seamless loop, English subtitle)
SFX4 = {
    'oxygen.refill': ('oxygen_refill', sfx_oxygen_refill, -3.0, False, 'Suit oxygen refills'),
    'oxygen.hiss_leak': ('oxygen_hiss_leak', sfx_oxygen_hiss_leak, -10.0, True, 'Oxygen leaks'),
    'geyser.burst': ('geyser_burst', sfx_geyser_burst, 0.0, False, 'Geyser erupts'),
    'drill.asteroid': ('drill_asteroid', sfx_drill_asteroid, -4.0, True, 'Asteroid drill grinds'),
    'submarine.motor': ('submarine_motor', sfx_submarine_motor, -5.0, True, 'Submarine thrusters'),
    'submarine.sonar': ('submarine_sonar', sfx_submarine_sonar, -3.0, False, 'Sonar ping'),
    'venus.wind': ('venus_wind', sfx_venus_wind, -3.0, True, 'Dense wind roars'),
    'europa.ice_creak': ('europa_ice_creak', sfx_europa_ice_creak, -1.0, False, 'Ice groans'),
}


# ----------------------------------------------------------------------------------------------------------------------
# Music instruments
# ----------------------------------------------------------------------------------------------------------------------
BELL_METAL = [(1.0, 1.0, 1.0), (2.0, 0.35, 0.65), (2.76, 0.42, 0.55), (4.07, 0.2, 0.4), (5.40, 0.2, 0.3),
              (6.8, 0.08, 0.2), (8.93, 0.05, 0.14)]
BELL_CRYSTAL = [(1.0, 1.0, 1.0), (2.0, 0.12, 0.7), (3.01, 0.18, 0.45), (5.03, 0.1, 0.3), (7.11, 0.05, 0.2)]
BELL_CELESTA = [(1.0, 1.0, 1.0), (2.0, 0.06, 0.5), (4.0, 0.28, 0.22), (6.9, 0.05, 0.12)]
BOWED_METAL = [(1.0, 1.0), (2.0, 0.5), (3.0, 0.28), (4.2, 0.16), (5.4, 0.12), (6.9, 0.05)]
FORMANTS = {'oo': [(300, 1.0, 60), (870, 0.35, 90), (2240, 0.08, 120)],
            'oh': [(450, 1.0, 70), (800, 0.6, 80), (2830, 0.1, 120)],
            'ah': [(730, 1.0, 90), (1090, 0.6, 110), (2440, 0.22, 140)]}


def bowed_metal(r, f, dur, attack=3.0, release=4.0):
    """Bowed cymbal / singing bowl: slightly inharmonic partials swelling and wavering independently."""
    n = ns(dur + release)
    t = tl(n)
    y = np.zeros(n)
    for ratio, a in BOWED_METAL:
        if f * ratio > 12000:
            continue
        am = 1 + 0.3 * np.sin(TAU * r.uniform(0.1, 0.45) * t + r.uniform(0, TAU))
        y += a * am * np.sin(TAU * f * ratio * t + r.uniform(0, TAU))
    return y * note_env(n, attack, dur, release)


def shimmer_tone(r, f, dur, attack=3.0, release=4.0, depth=0.0025, copies=3):
    """Heat shimmer: a few near-unison sines whose pitch wavers fast and irregularly (air boiling in front of it)."""
    n = ns(dur + release)
    t = tl(n)
    y = np.zeros(n)
    for _ in range(copies):
        rate = r.uniform(4.5, 8.5)
        wob = 0.6 * np.sin(TAU * rate * t + r.uniform(0, TAU)) + 0.4 * np.sin(TAU * rate * 1.618 * t + r.uniform(0, TAU))
        fm = f * 2 ** (r.uniform(-4, 4) / 1200) * (1 + depth * wob)
        y += np.sin(phase_of(fm, n, r.uniform(0, TAU)))
    return y * note_env(n, attack, dur, release) / copies


def formant_gain(fh, f0, vowel):
    return sum(a * np.exp(-0.5 * ((fh - F) / (bw + 0.35 * f0)) ** 2) for F, a, bw in FORMANTS[vowel]) + 0.015


def choir_note(r, f, dur, attack=2.5, release=3.5, vowels=('oo', 'ah'), morph=None, voices=2, detune=8.0,
               vib=0.0035):
    """Choir-like voice section: harmonic voices shaped by vowel formants that morph from vowels[0] to vowels[1]
    (morph(t) in 0..1, t in seconds from the note start), with vibrato and a little breath. Stereo."""
    n = ns(dur + release)
    t = tl(n)
    v = smooth01(t / max(dur * 0.6, 0.1)) if morph is None else np.clip(morph(t), 0, 1)
    hmax = max(1, int(4500 / f))
    g0 = [formant_gain(f * h, f, vowels[0]) * h ** -0.3 for h in range(1, hmax + 1)]
    g1 = [formant_gain(f * h, f, vowels[1]) * h ** -0.3 for h in range(1, hmax + 1)]
    out = np.zeros((2, n))
    for ch in range(2):
        for k in range(voices):
            cents = detune * (k - (voices - 1) / 2) + r.uniform(-3, 3)
            vibr = (1 + vib * smooth01((t - 0.6) / 1.5) * np.sin(TAU * r.uniform(4.6, 5.6) * t + r.uniform(0, TAU))
                    + 0.0015 * np.sin(TAU * r.uniform(0.1, 0.25) * t + r.uniform(0, TAU)))
            ph = phase_of(f * 2 ** (cents / 1200) * vibr, n, r.uniform(0, TAU))
            for h in range(1, hmax + 1):
                out[ch] += (g0[h - 1] + (g1[h - 1] - g0[h - 1]) * v) * np.sin(h * ph + r.uniform(0, TAU))
        breath = fft_filter(r.standard_normal(n), lambda F: formant_gain(F, f, vowels[1]) * hp(F, 300, 1), pad=0.05)
        out[ch] += 0.08 * rms_norm(breath) * np.sqrt(np.mean(out[ch] ** 2) + 1e-12)
    return out * note_env(n, attack, dur, release) / voices


def horn_note(r, f, dur, attack=0.9, release=2.0, vib=0.002):
    """Soft brass: harmonics that brighten as the note swells (louder = brassier), gentle late vibrato, mono."""
    n = ns(dur + release)
    t = tl(n)
    env = note_env(n, attack, dur, release)
    b = 0.22 + 0.28 * env
    vibr = 1 + vib * smooth01((t - 1.0) / 1.2) * np.sin(TAU * 4.6 * t + r.uniform(0, TAU))
    y = np.zeros(n)
    for cents in (-4, 4):
        ph = phase_of(f * 2 ** (cents / 1200) * vibr, n, r.uniform(0, TAU))
        bh = np.ones(n)
        for h in range(1, 13):
            if f * h > 9000:
                break
            y += h ** -0.5 * bh * np.sin(h * ph + r.uniform(0, TAU))
            bh = bh * b
    return y * env


def whistler(r, dur=1.6, f0=5200.0, f1=900.0):
    """Jupiter radio 'whistler': a pure tone that slides steeply down and fades (dispersed lightning signal)."""
    n = ns(dur)
    t = tl(n)
    f = f1 + (f0 - f1) * np.exp(-t / (dur * 0.28))
    return np.sin(phase_of(f, n, r.uniform(0, TAU))) * smooth01(t / 0.03) * np.exp(-t / (dur * 0.45)) * raised_fade(
        n, 0, ns(0.2))


def thunder(r, dur, fc=160.0):
    """Distant thunder-like swell: rolling low noise that rises slowly, peaks and dies away."""
    n = ns(dur)
    t = tl(n)
    base = rms_norm(fft_filter(r.standard_normal(n), lambda f: lp(f, fc, 3) * hp(f, 22, 2)))
    roll = np.clip(0.75 + 0.45 * slow_noise(r, n, 2.5), 0.15, None)
    env = smooth01(t / (dur * 0.3)) ** 1.5 * np.cos(0.5 * np.pi * np.clip((t - dur * 0.35) / (dur * 0.65), 0, 1)) ** 2
    return base * roll * env


def deep_pulse(r, f=44.0):
    """Slow underwater pulse: a soft sub thump (no click) with a dull whoosh of water."""
    n = ns(2.2)
    t = tl(n)
    fq = f * (1 + 0.25 * np.exp(-t / 0.08))
    y = np.sin(phase_of(fq, n)) * smooth01(t / 0.035) * np.exp(-t / 0.5)
    nz = rms_norm(fft_filter(r.standard_normal(n), lambda F: lp(F, 220, 2) * hp(F, 40, 1), pad=0.05))
    y += 0.25 * nz * smooth01(t / 0.08) * np.exp(-t / 0.3)
    return y * raised_fade(n, 0, ns(0.3))


def whale_call(r, path, dur):
    """Slow gliding low tone through the chord tones in `path` (MIDI), like a distant whale song."""
    n = ns(dur + 1.6)
    t = tl(n)
    knots = np.linspace(0, dur, len(path))
    m = np.interp(t, knots, path)
    m = fft_filter(m - m[0], lambda F: lp(F, 1.2, 2), pad=0.5) + m[0]
    f = m2f(m) * (1 + 0.004 * np.sin(TAU * 3.7 * t + r.uniform(0, TAU)))
    ph = phase_of(f, n, r.uniform(0, TAU))
    y = np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph) + 0.05 * np.sin(4 * ph)
    return y * note_env(n, 0.8, dur, 1.5)


def ring_note(r, f, vel, length=4.5):
    """Saturn's ringing arpeggio voice: plucked string with a soft bell layered on top."""
    y = pluck_note(r, f, 1.0, tau=1.6, bright=0.45, nharm=8, length=length)
    y += 0.35 * bell(r, f, 1.8, BELL_SOFT, length=length)
    return vel * y


def celesta_note(r, f, vel=0.7, length=3.0):
    y = pluck_note(r, f, 1.0, tau=0.9, bright=0.25, nharm=4, length=length)
    y += 0.5 * bell(r, f, 0.8, BELL_CELESTA, length=length)
    return vel * y


def tuned_noise_pad(song, stem, tline, octave=12, bw=0.05, periods=(17.0, 7.3), seed=50, color=None):
    """Breath/haze pad: noise through narrow resonances tuned to the chord, crossfaded between chords, breathing."""
    nfft, hop = 4096, 1024
    fr = np.fft.rfftfreq(nfft, 1 / SR)
    col = color(fr) if color else 1.0
    G = np.array([col * sum(bp(fr, m2f(v + octave), bw) + 0.4 * bp(fr, 2 * m2f(v + octave), 0.8 * bw)
                            for v in voices) for _, _, _, voices in tline])
    bounds = np.array([(t0, t0 + d) for t0, d, _, _ in tline])

    def chord_weights(tc):
        a = smooth01((tc - bounds[:, 0] + 1.5) / 3.0)
        b = 1 - smooth01((tc - bounds[:, 1] + 1.5) / 3.0)
        a[:, 0] = 1.0
        b[:, -1] = 1.0
        return a * b

    buf = song.stem(stem, 0, 0)
    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + seed + ch)
        ph = rr.uniform(0, TAU, 2)

        def shape(tc, f, ph=ph):
            breath = 0.6 + 0.4 * np.sin(TAU * tc / periods[0] + ph[0]) ** 2 * (
                0.7 + 0.3 * np.sin(TAU * tc / periods[1] + ph[1]))
            return (chord_weights(tc) @ G) * breath

        nz = ga.tv_filter(rr.standard_normal(song.n), shape, nfft, hop)
        buf[ch] += rms_norm(nz).astype(np.float32)


def scatter(song, stem, tline, t_from, t_to, gap, rng_m, make, busy=(), gain=(0.4, 0.75), pan=0.8, octs=(1, 2)):
    """Sparse random notes on chord tones (shifted by octs) inside rng_m, skipping busy windows."""
    r = song.r
    t = t_from
    while t < t_to:
        if not any(a <= t <= b for a, b in busy):
            _, voices = chord_at(tline, t)
            cands = sorted({m + 12 * o for m in voices for o in octs if rng_m[0] <= m + 12 * o <= rng_m[1]})
            if cands:
                m = cands[r.integers(len(cands))]
                song.add(stem, make(m2f(m)), t, pan=r.uniform(-pan, pan), gain=r.uniform(*gain))
        t += r.uniform(*gap)


def filter_stem(song, stem, gain_fn):
    buf = song.stems[stem][0]
    buf[:] = fft_filter(buf.astype(float), gain_fn).astype(np.float32)


def chord_tones(tline, t, lo, hi):
    _, voices = chord_at(tline, t)
    return sorted({m + 12 * o for m in voices for o in range(-2, 4) if lo <= m + 12 * o <= hi})


# ----------------------------------------------------------------------------------------------------------------------
# The nine tracks
# ----------------------------------------------------------------------------------------------------------------------
def track_quicksilver():
    """Mercury: harsh light, heat shimmer. B Lydian over a B pedal; bright wavering pads, high shimmering tones,
    a slow motif of struck metallic bells, bowed-metal swells."""
    song = Song('quicksilver', 160.0)
    r = song.r
    B = (35, [61, 63, 65, 70])           # Bmaj9#11: C# D# E# A#
    CsB = (35, [61, 65, 68, 73])         # C#/B: the Lydian II over the pedal
    Gsm9 = (44, [63, 66, 70, 71])
    Dsm7 = (39, [61, 63, 66, 70])
    Fssus = (42, [61, 66, 68, 73])
    Bsus2 = (35, [61, 66, 71, 73])
    seq = [B, CsB, B, Gsm9, Dsm7, CsB, Fssus, B, Gsm9, CsB, Dsm7, Fssus, B, CsB, Bsus2]
    lens = [10.0] * 14 + [12.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(seq, lens)], 1.0)
    song.stem('pad', -21, 0.5)
    song.stem('low', -27, 0.3)
    song.stem('sub', -27, 0.1)
    song.stem('haze', -29, 0.7)
    song.stem('heat', -37, 0.3)
    song.stem('bells', -23, 0.85)
    song.stem('bowed', -28, 0.7)
    song.stem('pings', -34, 0.9)

    def bright(tt):
        return 0.38 + 0.08 * smooth01((tt - 40) / 30) - 0.07 * smooth01((tt - 130) / 20) + 0.04 * np.sin(TAU * tt / 29)

    render_pad_abs(song, 'pad', tline, attack=3.5, release=4.5, nharm=10, detune=7.0, voices=3, spread=0.75,
                   bright_curve=bright)
    render_pad_abs(song, 'low', tline, attack=4.0, release=4.5, octave=-1, nharm=6, detune=4.0, voices=2, spread=0.3,
                   bright=0.3)
    render_bass(song, 'sub', tline, attack=2.5, release=3.5)
    for k, (t0, d, bass, voices) in enumerate(tline):
        top = max(voices)
        for m, a, pan in [(top + 12, 1.0, -0.6 if k % 2 else 0.6), (top + 19, 0.45, 0.6 if k % 2 else -0.6)]:
            song.add('haze', shimmer_tone(r, m2f(m), d + 1.0, attack=3.0, release=4.0) * a, t0 + 0.5, pan=pan)
        if k % 2 == 0:
            song.add('bowed', bowed_metal(r, m2f(bass + 24), d * 1.6, attack=4.0, release=5.0), t0 + 1.0,
                     pan=r.uniform(-0.4, 0.4))
    for ch in range(2):                                                                 # boiling air, very faint
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + 70 + ch)
        nz = rms_norm(fft_filter(rr.standard_normal(song.n), lambda f: bp(f, 6500, 0.6)))
        flick = np.clip(0.6 + 0.5 * slow_noise(rr, song.n, 12.0), 0.05, None)
        swell = 0.6 + 0.4 * np.sin(TAU * tl(song.n) / 37.0 + rr.uniform(0, TAU)) ** 2
        song.stems['heat'][0][ch] += (nz * flick * swell).astype(np.float32)
    MEL = [(20, 78), (22.5, 77), (25, 73), (30, 75), (32.5, 77), (35, 70),
           (50, 82), (52.5, 80), (55, 78), (57.5, 77), (62, 73),
           (80, 78), (82.5, 77), (85, 82), (87.5, 85), (92, 83),
           (100, 80), (102.5, 78), (105, 77), (110, 73), (112.5, 75),
           (125, 78), (127.5, 77), (130, 73), (135, 75), (137.5, 71)]
    for k, (t0, m) in enumerate(MEL):
        song.add('bells', bell(r, m2f(m), 2.4, BELL_METAL, length=8.0), t0, pan=0.35 * np.sin(1.3 * k),
                 gain=0.85 if k % 3 == 0 else 0.7)
    busy = [(17, 40), (47, 65), (77, 95), (97, 116), (122, 142)]
    scatter(song, 'pings', tline, 8.0, 148.0, (5.0, 10.0), (84, 96),
            lambda f: bell(r, f, 0.9, BELL_METAL, length=4.0), busy=busy, gain=(0.4, 0.8), pan=0.85)
    return song.render(rt60=5.5), 'Quicksilver'


def track_sulphur_veil():
    """Venus: heavy and oppressive. C# Phrygian; saturated low drones, dark low pads, a cello line, distant thunder
    swells rolling across the field, a low bell tolling far away, thick slow wind."""
    song = Song('sulphur_veil', 166.0)
    r = song.r
    Csm = (37, [49, 52, 56, 61])
    DCs = (37, [50, 54, 57, 62])         # D/C#: the Phrygian flat second over the pedal
    Amaj7 = (33, [52, 56, 57, 61])
    Fsm = (42, [49, 54, 57, 61])
    Bsus = (35, [52, 54, 59, 61])
    Gssus = (44, [49, 54, 56, 61])
    seq = [Csm, DCs, Csm, Amaj7, Fsm, DCs, Csm, Bsus, Amaj7, Fsm, DCs, Gssus, Csm]
    lens = [12.0] * 12 + [14.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(seq, lens)], 1.0)
    end = tline[-1][0] + tline[-1][1]
    song.stem('drone', -22, 0.35)
    song.stem('pad', -22, 0.45)
    song.stem('sub', -23, 0.1)
    song.stem('cello', -23, 0.45)
    song.stem('thunder', -24, 0.5)
    song.stem('toll', -30, 0.7)
    song.stem('wind', -29, 0.25)
    for m, a, pan in [(37, 1.0, -0.15), (44, 0.5, 0.2), (25, 0.35, 0.0)]:
        d = pad_note(r, m2f(m), end + 2.0, attack=8.0, release=8.0, nharm=14, bright=0.3, detune=12.0, voices=3)
        tt = tl(d.shape[1])
        song.add('drone', d * (1 + 0.3 * np.sin(TAU * tt / 23.0 + r.uniform(0, TAU))), 0.0, pan=pan, gain=a)
    drone = song.stems['drone'][0]
    drone[:] = np.tanh(2.2 * drone / np.max(np.abs(drone))).astype(np.float32)          # thick, slightly overdriven
    filter_stem(song, 'drone', lambda f: lp(f, 1400, 2))
    render_pad_abs(song, 'pad', tline, attack=4.5, release=5.0, nharm=9, detune=6.0, voices=3, spread=0.6,
                   bright_curve=lambda tt: 0.18 + 0.06 * smooth01((tt - 60) / 30) - 0.05 * smooth01((tt - 135) / 15))
    filter_stem(song, 'pad', lambda f: lp(f, 1500, 2))
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    CELLO = [(26, 56, 9), (36, 57, 5), (41.5, 56, 6), (49, 57, 7), (60, 57, 6), (66.5, 54, 5), (74, 52, 9),
             (85, 54, 6), (92, 52, 4), (97, 56, 10), (110, 54, 8), (121, 50, 8), (133, 49, 9), (146, 49, 10)]
    for t0, m, ln in CELLO:
        song.add('cello', string_note(r, m2f(m), ln, attack=2.0, release=3.0), t0, pan=0.12)
    filter_stem(song, 'cello', lambda f: lp(f, 2200, 1))
    for t0 in [8, 27, 47, 66, 88, 104, 121, 139]:
        dur = r.uniform(4.5, 7.5)
        song.add('thunder', thunder(r, dur, fc=r.uniform(120, 220)), t0 + r.uniform(-1.5, 1.5),
                 pan=r.uniform(-0.75, 0.75), gain=r.uniform(0.6, 1.0))
    for t0, m in [(18, 49), (54, 44), (90, 49), (126, 44), (150, 49)]:
        song.add('toll', bell(r, m2f(m), 3.0, BELL_SOFT, length=10.0), t0, pan=-0.3, gain=0.8)
    filter_stem(song, 'toll', lambda f: lp(f, 1200, 2))
    wind_layer(song, 'wind', base=170, depth=0.7, gain_lp=900, seeds=(21, 22))
    return song.render(rt60=6.0), 'Sulphur Veil'


def track_drift_field():
    """Asteroid belt: sparse, plucked, weightless, wide. F Lydian; plucks thrown hard left and right with ping-pong
    echoes, slow harp gestures, a soft plucked bass instead of a sub, a pale pad, floating high tones."""
    song = Song('drift_field', 160.0, bpm=72)
    r = song.r
    Fl = (41, [57, 60, 64, 71])          # Fmaj7#11
    GF = (41, [55, 59, 62, 67])          # G/F
    Am9 = (45, [55, 59, 60, 64])
    C7 = (36, [55, 59, 64, 67])          # Cmaj7
    Dm9 = (38, [57, 60, 64, 65])
    Em7 = (40, [55, 59, 62, 67])
    Gsus = (43, [55, 60, 62, 67])
    Fmaj9 = (41, [55, 57, 60, 64])
    CH = [Fl, GF, Am9, C7, Fl, Dm9, Em7, Gsus, Am9, GF, Fmaj9, C7, Dm9, Em7, Fl, Gsus, Am9, C7, Dm9, GF, Em7]
    tline = timeline([(b, v, 8) for b, v in CH] + [(Fl[0], Fl[1], 12)], song.beat)
    total = 8 * len(CH) + 12
    song.stem('pad', -26, 0.6)
    song.stem('plucks', -22, 0.55)
    song.stem('harp', -23, 0.5)
    song.stem('low', -26, 0.3)
    song.stem('float', -33, 0.8)
    render_pad_abs(song, 'pad', tline, attack=4.0, release=5.0, nharm=4, detune=4.0, voices=2, spread=0.9,
                   bright=0.22)
    for k, (t0, d, bass, voices) in enumerate(tline):
        song.add('low', pluck_note(r, m2f(bass + 12), 0.8, tau=2.5, bright=0.3, nharm=6, length=7.0), t0, pan=0.0)
        if k % 2 == 1:
            n = ns(d + 5)
            sig = np.sin(TAU * m2f(max(voices) + 12) * tl(n) + r.uniform(0, TAU)) * note_env(n, 3.5, d, 5.0)
            song.add('float', sig, t0 + 1.0, pan=0.85 if (k // 2) % 2 else -0.85)
    plucks = np.zeros((2, song.n))
    for k in range(4, 2 * total - 8):
        b = k / 2.0
        tt = b * song.beat
        dens = 0.14 + 0.12 * np.sin(np.pi * b / total) ** 2
        if r.random() > dens:
            continue
        cands = chord_tones(tline, tt + 1e-6, 67, 91)
        m = cands[r.integers(len(cands))]
        sig = pluck_note(r, m2f(m), r.uniform(0.4, 0.8), tau=1.4, bright=0.5, length=4.0)
        pan = r.choice([-1.0, 1.0]) * r.uniform(0.55, 1.0)
        th = (pan + 1) * np.pi / 4
        place(plucks, np.vstack([np.cos(th) * sig, np.sin(th) * sig]) * np.sqrt(2), tt + r.uniform(-0.01, 0.01))
    song.stems['plucks'][0] += pingpong(plucks, 1.5 * song.beat, fb=0.45, taps=6, lpf=4000).astype(np.float32)
    GESTURES = [(16, [0, 1, 2, 3, 4]), (40, [4, 3, 1, 2, 0]), (64, [0, 2, 4, 5, 3]), (88, [1, 3, 5, 6, 4, 2]),
                (112, [0, 1, 3, 2, 4, 5]), (136, [5, 4, 3, 1, 2, 0]), (160, [0, 2, 1, 3, 4]), (176, [2, 4, 5, 3, 1, 0])]
    for g, (b0, idxs) in enumerate(GESTURES):
        tt0 = b0 * song.beat
        cands = chord_tones(tline, tt0 + 1e-6, 64, 86)
        for j, i in enumerate(idxs):
            m = cands[min(i, len(cands) - 1)]
            pan = (-0.85 + 1.7 * j / (len(idxs) - 1)) * (1 if g % 2 == 0 else -1)
            song.add('harp', pluck_note(r, m2f(m), 0.7 - 0.04 * j, tau=2.2, bright=0.4, length=6.0),
                     tt0 + j * 0.5 * song.beat + r.uniform(-0.01, 0.01), pan=pan)
    return song.render(rt60=6.5), 'Drift Field'


def track_banded_giant():
    """Jupiter: grand, slow, awe. C major with Mixolydian and flat-six colour; huge low pads an octave down, a choir
    whose vowels open from 'oo' to 'ah' as the music swells, a slow noble horn, deep timpani-like rolls, and faint radio
    whistlers sliding down from the magnetosphere."""
    song = Song('banded_giant', 180.0)
    r = song.r
    C9 = (36, [55, 62, 64, 67])
    Ab = (32, [55, 60, 63, 68])
    EbG = (31, [55, 58, 63, 67])
    Bb9 = (34, [53, 58, 60, 65])
    FA = (33, [57, 60, 64, 65])
    Gsus = (31, [55, 60, 62, 67])
    G = (31, [55, 59, 62, 67])
    Am7 = (33, [55, 60, 64, 69])
    F = (29, [57, 60, 64, 65])
    Eb = (39, [55, 58, 63, 67])
    seq = [(C9, 12), (Ab, 12), (EbG, 12), (Bb9, 12), (C9, 12), (FA, 12), (Ab, 12), (Gsus, 6), (G, 6), (Am7, 12),
           (F, 12), (Ab, 12), (Bb9, 12), (Eb, 12), (C9, 16)]
    tline = timeline([(b, v, ln) for (b, v), ln in seq], 1.0)

    def intensity(tt):
        return np.clip(0.3 + 0.45 * smooth01((tt - 36) / 16) - 0.2 * smooth01((tt - 86) / 10)
                       + 0.4 * smooth01((tt - 110) / 22) - 0.5 * smooth01((tt - 156) / 14), 0, 1)

    song.stem('giant', -20, 0.45)
    song.stem('pad', -24, 0.5)
    song.stem('choir', -21, 0.7)
    song.stem('sub', -23, 0.1)
    song.stem('horn', -23, 0.5)
    song.stem('timp', -27, 0.35)
    song.stem('whistler', -35, 0.7)
    render_pad_abs(song, 'giant', tline, attack=6.0, release=6.0, octave=-1, nharm=10, detune=9.0, voices=3,
                   spread=0.8, bright_curve=lambda tt: 0.24 + 0.16 * intensity(tt))
    render_pad_abs(song, 'pad', tline, attack=5.0, release=5.0, nharm=6, detune=6.0, voices=2, spread=0.6,
                   bright_curve=lambda tt: 0.22 + 0.1 * intensity(tt))
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    for i, segs in enumerate(merged(tline, 'voices')):
        pan = -0.6 + 1.2 * i / 3
        for t0, t1, m in segs:
            s = max(0.0, t0 - 0.8)
            sig = choir_note(r, m2f(m), t1 - s + 0.2, attack=3.0, release=4.0, vowels=('oo', 'ah'),
                             morph=lambda tt, s=s: intensity(tt + s) * 1.3 - 0.2)
            g = 0.55 + 0.45 * intensity(np.clip(tl(sig.shape[1]) + s, 0, None))
            song.add('choir', sig * g, s, pan=pan)
    HORN = [(50, 67, 6), (56, 72, 4), (60, 69, 8), (68, 72, 4), (72, 68, 8), (80, 70, 4), (84, 67, 6), (90, 71, 5),
            (96, 72, 8), (104, 76, 4), (108, 77, 6), (114, 76, 6), (120, 75, 8), (128, 72, 4), (132, 74, 6),
            (138, 72, 6), (144, 70, 8), (152, 67, 4), (156, 72, 12)]
    for t0, m, ln in HORN:
        song.add('horn', horn_note(r, m2f(m - 12), ln, attack=1.2, release=2.5), t0, pan=0.1,
                 gain=0.7 + 0.3 * float(intensity(t0)))
    filter_stem(song, 'horn', lambda f: lp(f, 2500, 1))
    for hit in (48.0, 96.0, 144.0):                                                    # rolls into the big downbeats
        bass, _ = chord_at(tline, hit + 0.01)
        n = ns(9.0)
        t = tl(n)
        env = smooth01(t / 5.0) ** 2 * np.where(t < 5.0, 1.0, np.exp(-(t - 5.0) / 1.2))
        roll = rms_norm(fft_filter(r.standard_normal(n), lambda f: lp(f, 140, 3) * hp(f, 25, 2)))
        roll *= 1 + 0.3 * np.sin(TAU * 11 * t)
        tone = np.sin(TAU * m2f(bass + 12) * t) + 0.3 * np.sin(TAU * m2f(bass + 24) * t)
        song.add('timp', (roll + 0.6 * tone) * env, hit - 5.0, pan=0.0)
        song.add('timp', 1.4 * thud(r, m2f(bass + 12) * 1.3, m2f(bass + 12), tau=0.6, noise_amt=0.5, noise_lp=300),
                 hit, pan=0.0)
    t = 18.0
    while t < 160:
        song.add('whistler', whistler(r, r.uniform(1.2, 2.0), r.uniform(4000, 6500), r.uniform(700, 1100)), t,
                 pan=r.uniform(-0.85, 0.85), gain=r.uniform(0.5, 1.0))
        t += r.uniform(12.0, 22.0)
    return song.render(rt60=7.0), 'Banded Giant'


def track_glass_shell():
    """Europa surface: cold, glassy, lonely. F# minor; a thin cold pad, glass-harmonica tones that beat slowly,
    crystal bells, a lonely whistle-like melody, thin high wind and the ice shell groaning far below."""
    song = Song('glass_shell', 166.0)
    r = song.r
    Fsm9 = (42, [56, 61, 64, 69])
    Dmaj7 = (38, [57, 61, 66, 68])       # Dmaj7#11 colour (G#)
    Bm9 = (35, [57, 61, 62, 66])
    Csm7 = (37, [56, 59, 64, 68])
    Amaj9 = (33, [56, 59, 61, 64])
    Esus = (40, [59, 61, 64, 66])
    seq = [Fsm9, Dmaj7, Fsm9, Bm9, Amaj9, Dmaj7, Csm7, Fsm9, Bm9, Esus, Amaj9, Dmaj7, Csm7, Fsm9]
    lens = [11.0] * 13 + [14.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(seq, lens)], 1.0)
    song.stem('pad', -23, 0.6)
    song.stem('sub', -28, 0.1)
    song.stem('glass', -27, 0.8)
    song.stem('bells', -25, 0.9)
    song.stem('lonely', -23, 0.6)
    song.stem('wind', -33, 0.3)
    song.stem('ice', -32, 0.8)
    render_pad_abs(song, 'pad', tline, attack=4.0, release=5.0, nharm=3, detune=3.0, voices=2, spread=0.8,
                   bright=0.18)
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    for k, (t0, d, bass, voices) in enumerate(tline):                                  # glass harmonica
        v = sorted(voices)
        for m, pan in [(v[-1] + 12, -0.55), (v[-2] + 12, 0.55)]:
            n = ns(d + 5)
            tt = tl(n)
            beat_hz = r.uniform(0.8, 1.8)
            sig = np.sin(TAU * m2f(m) * tt + r.uniform(0, TAU)) + 0.8 * np.sin(TAU * (m2f(m) + beat_hz) * tt)
            sig += 0.06 * np.sin(TAU * 2 * m2f(m) * tt)
            song.add('glass', sig * note_env(n, 3.0, d, 5.0), t0 + 1.2, pan=pan if k % 2 else -pan,
                     gain=0.8 if k % 3 else 1.0)
    MEL = [(24, 73, 3), (27.5, 76, 2.5), (30.5, 73, 5), (37, 69, 3), (40.5, 71, 6),
           (57, 80, 3), (60.5, 78, 2.5), (63.5, 76, 4), (68, 76, 3), (71.5, 73, 5),
           (90, 78, 3), (93.5, 81, 3), (97, 78, 3), (101, 76, 6),
           (110, 73, 3), (113.5, 76, 3), (117, 80, 4), (122, 78, 6),
           (134, 76, 4), (138.5, 73, 3), (143, 73, 9)]
    lead = np.zeros((2, song.n))
    for t0, m, ln in MEL:
        sig = flute_note(r, m2f(m), ln, attack=0.6, release=2.0, vib=0.0025, breath=0.025)
        place(lead, np.vstack([sig, sig]), t0)
    song.stems['lonely'][0] += pingpong(lead, 1.25, fb=0.35, taps=5, lpf=3500).astype(np.float32)
    busy = [(m0 - 2, m1 + 3) for m0, m1 in [(24, 36), (37, 47), (57, 77), (90, 107), (110, 128), (134, 152)]]
    scatter(song, 'bells', tline, 6.0, 155.0, (3.0, 6.5), (80, 96),
            lambda f: bell(r, f, r.uniform(1.4, 2.2), BELL_CRYSTAL, length=7.0), busy=busy, gain=(0.35, 0.75),
            pan=0.85)
    for k, (t0, m) in enumerate([(46.5, 85), (48.0, 88), (49.5, 85), (52.0, 81), (128.5, 88), (130.0, 85),
                                 (131.5, 81), (133.0, 80)]):
        song.add('bells', bell(r, m2f(m), 2.0, BELL_GLASS, length=7.0), t0, pan=-0.5 + 0.3 * (k % 4), gain=0.8)
    wind_layer(song, 'wind', base=1300, depth=0.6, gain_lp=7000, seeds=(31, 32))
    for t0, pitch, pan in [(40.0, 0.7, -0.5), (95.0, 0.6, 0.45), (140.0, 0.75, -0.2)]:  # the shell groans below
        g = sfx_europa_ice_creak(np.random.default_rng(int(t0)))
        x = np.arange(0, len(g) - 1, pitch)
        song.add('ice', np.interp(x, np.arange(len(g)), g), t0, pan=pan)
    filter_stem(song, 'ice', lambda f: lp(f, 1200, 2))
    return song.render(rt60=7.0), 'Glass Shell'


def track_under_the_ice():
    """Europa's ocean: underwater, muffled, deep. B-flat minor; a dark low-passed pad, slow deep pulses, whale-like
    glides, blooms of bioluminescent shimmer that wobble as if seen through water, bubbles, a long dark space."""
    song = Song('under_the_ice', 172.0, bpm=44)
    r = song.r
    Bbm9 = (34, [53, 56, 60, 61])
    Gbmaj7 = (30, [53, 58, 61, 65])
    Ebm9 = (39, [53, 54, 58, 61])
    Fsus = (41, [53, 58, 60, 65])
    Ab6 = (32, [53, 56, 60, 63])
    Dbmaj9 = (37, [53, 56, 60, 63])
    CH = [Bbm9, Gbmaj7, Bbm9, Ebm9, Gbmaj7, Ab6, Fsus, Bbm9, Ebm9, Gbmaj7, Dbmaj9, Fsus, Bbm9, Ebm9]
    tline = timeline([(b, v, 8) for b, v in CH] + [(Bbm9[0], Bbm9[1], 4)], song.beat)
    total = 8 * len(CH) + 4
    song.stem('deep', -21, 0.4)
    song.stem('sub', -23, 0.1)
    song.stem('pulse', -25, 0.35)
    song.stem('whale', -28, 0.7)
    song.stem('shimmer', -29, 0.85)
    song.stem('bubbles', -37, 0.3)
    song.stem('murmur', -33, 0.2)
    render_pad_abs(song, 'deep', tline, attack=5.0, release=6.0, nharm=8, detune=7.0, voices=3, spread=0.7,
                   bright_curve=lambda tt: 0.3 + 0.05 * np.sin(TAU * tt / 41.0))
    render_pad_abs(song, 'deep', tline, attack=6.0, release=6.0, octave=-1, nharm=5, detune=4.0, voices=2,
                   spread=0.3, bright=0.3)
    filter_stem(song, 'deep', lambda f: lp(f, 650, 2))
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    for k in range(4, total - 2, 2):                                                    # slow pulses
        tt = k * song.beat
        lvl = smooth01((k - 4) / 12) * (1 - smooth01((k - (total - 14)) / 10))
        bass, _ = chord_at(tline, tt + 1e-6)
        f = m2f(bass)
        while f > 62:
            f /= 2
        song.add('pulse', deep_pulse(r, f), tt, gain=lvl * (1.0 if k % 4 == 0 else 0.6))
    filter_stem(song, 'pulse', lambda f: lp(f, 400, 2))
    CALLS = [(30.0, [53, 56, 58, 56], 6.0, -0.4), (66.0, [60, 61, 58, 53], 7.0, 0.5), (101.0, [53, 58, 61, 60, 58], 8.0,
                                                                                            -0.2),
             (139.0, [56, 53, 49], 6.5, 0.35)]
    for t0, path, dur, pan in CALLS:
        song.add('whale', whale_call(r, path, dur), t0, pan=pan)
    filter_stem(song, 'whale', lambda f: lp(f, 900, 2))
    shimmer = np.zeros((2, song.n))
    for t0 in [12.0, 25.0, 41.0, 52.0, 63.0, 80.0, 94.0, 108.0, 117.0, 129.0, 146.0, 155.0]:
        cands = chord_tones(tline, t0, 77, 96)
        for j in range(int(r.integers(4, 9))):
            m = cands[r.integers(len(cands))]
            sig = bell(r, m2f(m), r.uniform(0.8, 1.4), BELL_GLASS, length=4.0)
            tt = tl(len(sig))
            sig *= 1 + 0.25 * np.sin(TAU * r.uniform(2.5, 4.0) * tt)                      # wavering light
            pan = r.uniform(-0.9, 0.9)
            th = (pan + 1) * np.pi / 4
            place(shimmer, np.vstack([np.cos(th) * sig, np.sin(th) * sig]) * r.uniform(0.4, 1.0),
                  t0 + j * r.uniform(0.15, 0.45))
    song.stems['shimmer'][0] += fft_filter(shimmer, lambda f: lp(f, 2200, 1)).astype(np.float32)
    bub = np.zeros(song.n)
    t = 3.0
    while t < song.dur - 8:
        for j in range(int(r.integers(1, 5))):
            place(bub, bubble(r, np.exp(r.uniform(np.log(300), np.log(900))), r.uniform(0.02, 0.06))
                  * r.uniform(0.4, 1.0), t + 0.08 * j)
        t += r.uniform(2.0, 7.0)
    song.add('bubbles', fft_filter(bub, lambda f: lp(f, 1500, 2)), 0.0, pan=0.3)
    murmur = np.zeros((2, song.n))
    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + 60 + ch)
        murmur[ch] = rms_norm(fft_filter(rr.standard_normal(song.n), lambda f: lp(f, 250, 2) * hp(f, 35, 1)))
    song.stems['murmur'][0] += murmur.astype(np.float32)
    st = song.render(rt60=7.5)
    return fft_filter(st, lambda f: lp(f, 4500, 1)), 'Under the Ice'


def track_ringlight():
    """Saturn: majestic and serene. A-flat major with Lydian and flat-seven colour; ringing bell-plucked arpeggios
    that circle the stereo field like the rings, a warm pad, a majestic string melody, high chimes, faint ring hiss."""
    song = Song('ringlight', 164.0, bpm=76)
    r = song.r
    Ab = (44, [60, 63, 67, 70])          # Abmaj9
    Db = (37, [60, 63, 65, 68])          # Dbmaj9
    Fm9 = (41, [60, 63, 67, 68])
    Ebsus = (39, [58, 63, 65, 70])
    Eb = (39, [58, 63, 67, 70])
    Cm7 = (36, [58, 63, 67, 70])
    Bbm9 = (34, [60, 61, 65, 68])
    Gb = (42, [58, 60, 65, 70])          # Gbmaj7#11

    def c(ch, beats=8):
        return (ch[0], ch[1], beats)

    secA = [c(Ab), c(Db), c(Fm9), c(Ebsus, 4), c(Eb, 4), c(Ab), c(Cm7), c(Db), c(Ebsus)]
    secB = [c(Fm9), c(Db), c(Ab), c(Gb), c(Fm9), c(Bbm9), c(Db), c(Ebsus, 4), c(Eb, 4)]
    secC = [c(Ab), c(Db), c(Fm9), c(Cm7), c(Db), c(Gb), c(Ebsus, 4), c(Eb, 4), c(Ab, 12)]
    tline = timeline(secA + secB + secC, song.beat)
    total = 196
    song.stem('pad', -22, 0.5)
    song.stem('sub', -25, 0.1)
    song.stem('arp', -21, 0.5)
    song.stem('chime', -28, 0.9)
    song.stem('lead', -23, 0.5)
    song.stem('rings', -39, 0.3)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=4.0, nharm=7, detune=6.0, voices=3, spread=0.6,
                   bright_curve=lambda tt: 0.3 + 0.08 * smooth01((tt - 45) / 15) - 0.06 * smooth01((tt - 140) / 15))
    render_bass(song, 'sub', tline, attack=1.5, release=2.5)
    patterns = {0: [0, 2, 4, 6, 7, 5, 3, 1], 1: [0, 1, 2, 3, 4, 5, 6, 7, 6, 5, 4, 3, 2, 1],
                2: [0, 2, 4, 6, 5, 7, 4, 6, 3, 5, 1, 3]}
    arp = np.zeros((2, song.n))
    step, last = 0, -1
    for k in range(0, 2 * total - 6):
        b = k / 2.0
        sec = 2 if b >= 128 else (1 if b >= 64 else 0)
        if sec != last:
            step, last = 0, sec
        tt = b * song.beat
        _, voices = chord_at(tline, tt + 1e-6)
        v = sorted(voices)
        notes = [m + 12 for m in v] + [m + 24 for m in v]
        pat = patterns[sec]
        m = notes[pat[step % len(pat)]]
        step += 1
        if b < 2:
            continue
        level = smooth01((b - 2) / 14) * (1 - 0.35 * np.sin(np.pi * np.clip((b - 64) / 64, 0, 1)))
        level *= 1 - smooth01((b - 180) / 12)
        vel = (0.55 + 0.15 * np.sin(TAU * k / 11.0) + r.uniform(-0.05, 0.05)) * level
        if vel <= 0.01:
            continue
        sig = ring_note(r, m2f(m), vel)
        th = (0.75 * np.sin(TAU * b / 16.0) + 1) * np.pi / 4                            # circling the field
        place(arp, np.vstack([np.cos(th) * sig, np.sin(th) * sig]), tt + r.uniform(-0.005, 0.005))
    song.stems['arp'][0] += pingpong(arp, 0.75 * song.beat, fb=0.35, taps=5, lpf=3500).astype(np.float32)
    for k, (t0, d, bass, voices) in enumerate(tline):
        if k % 2 == 0 and t0 > 10:
            song.add('chime', bell(r, m2f(max(voices) + 24), 2.2, BELL_SOFT, length=8.0), t0,
                     pan=0.6 if (k // 2) % 2 else -0.6, gain=0.7)
    LEAD = [(64, 72, 6), (70, 75, 2), (72, 77, 6), (78, 75, 2), (80, 72, 8), (88, 70, 6), (94, 72, 2), (96, 75, 6),
            (102, 77, 2), (104, 73, 8), (112, 72, 6), (118, 70, 2), (120, 70, 4), (124, 67, 4),
            (128, 75, 6), (134, 79, 2), (136, 77, 8), (144, 80, 6), (150, 79, 2), (152, 79, 8), (160, 77, 6),
            (166, 75, 2), (168, 77, 8), (176, 75, 4), (180, 70, 4), (184, 72, 10)]
    for b, m, ln in LEAD:
        song.add('lead', string_note(r, m2f(m), ln * song.beat, attack=1.2, release=2.5), b * song.beat, pan=-0.1)
    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + 80 + ch)
        nz = rms_norm(fft_filter(rr.standard_normal(song.n), lambda f: bp(f, 7500, 0.5)))
        rot = 0.55 + 0.45 * np.sin(TAU * tl(song.n) / (32 * song.beat) + (np.pi if ch else 0.0))
        song.stems['rings'][0][ch] += (nz * rot).astype(np.float32)
    return song.render(rt60=5.0), 'Ringlight'


def track_amber_haze():
    """Titan: hazy, warm amber, slow, mysterious. G Dorian; a warm drifting pad (slight tape wobble) under low-passed
    haze tuned to the chords, a low breathy flute with long echoes, soft methane-rain mallet drops, thick warm wind."""
    song = Song('amber_haze', 168.0)
    r = song.r
    Gm9 = (43, [57, 58, 62, 65])
    C9 = (36, [55, 58, 62, 64])
    Ebmaj7 = (39, [55, 58, 62, 67])
    Dm7 = (38, [57, 60, 62, 65])
    Fadd9 = (41, [55, 57, 60, 65])
    Bbmaj7 = (34, [57, 58, 62, 65])
    Csus = (36, [55, 60, 62, 67])
    seq = [Gm9, C9, Gm9, Ebmaj7, Fadd9, Dm7, Gm9, C9, Bbmaj7, Fadd9, Ebmaj7, Csus, Gm9]
    lens = [12.0] * 12 + [14.0]
    tline = timeline([(b, v, ln) for (b, v), ln in zip(seq, lens)], 1.0)
    song.stem('pad', -21, 0.5)
    song.stem('haze', -27, 0.4)
    song.stem('sub', -25, 0.1)
    song.stem('flute', -21, 0.55)
    song.stem('drops', -31, 0.6)
    song.stem('wind', -31, 0.3)
    render_pad_abs(song, 'pad', tline, attack=4.5, release=5.5, nharm=8, detune=8.0, voices=3, spread=0.6,
                   drift=0.004, bright_curve=lambda tt: 0.34 + 0.05 * np.sin(TAU * tt / 53.0))
    filter_stem(song, 'pad', lambda f: lp(f, 1800, 2))
    tuned_noise_pad(song, 'haze', tline, octave=12, bw=0.06, periods=(19.0, 8.1), seed=40,
                    color=lambda f: lp(f, 2500, 2))
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    FLUTE = [(20, 62, 3), (23.5, 65, 2), (26, 67, 3.5), (30, 64, 2.5), (33, 62, 6),
             (50, 60, 3), (53.5, 62, 2), (56, 65, 4), (61, 64, 3), (64.5, 62, 6),
             (76, 70, 3), (79.5, 69, 2), (82, 67, 4), (86.5, 64, 3), (90, 67, 5),
             (100, 65, 3), (103.5, 69, 2), (106, 70, 4), (111, 69, 3), (114.5, 67, 5),
             (124, 62, 3), (127.5, 63, 2), (130, 62, 3), (133.5, 60, 3), (137, 62, 5),
             (146, 58, 3), (150, 55, 9)]
    lead = np.zeros((2, song.n))
    for t0, m, ln in FLUTE:
        sig = flute_note(r, m2f(m), ln, attack=0.45, release=1.8, vib=0.004, breath=0.12)
        place(lead, np.vstack([sig, sig]), t0)
    song.stems['flute'][0] += pingpong(lead, 1.1, fb=0.4, taps=6, lpf=1800).astype(np.float32)
    busy = [(f0 - 2, f0 + ln + 1) for f0, _, ln in FLUTE]
    scatter(song, 'drops', tline, 6.0, 155.0, (2.0, 5.0), (60, 76),
            lambda f: pluck_note(r, f, 0.7, tau=1.1, bright=0.25, nharm=5, length=4.0), busy=busy, gain=(0.4, 0.8),
            pan=0.7, octs=(0, 1))
    filter_stem(song, 'drops', lambda f: lp(f, 2000, 1))
    wind_layer(song, 'wind', base=300, depth=0.7, gain_lp=1400, seeds=(41, 42))
    return song.render(rt60=5.5), 'Amber Haze'


def track_snowlight():
    """Enceladus: bright, delicate, airy. E major with Lydian colour; an airy pad of chord-tuned breath, a soft pad,
    a celesta tune, sparkling ice and quick crystal runs, distant plume whooshes."""
    song = Song('snowlight', 156.0, bpm=80)
    r = song.r
    E = (40, [63, 66, 68, 71])           # Emaj9
    A = (45, [61, 63, 64, 68])           # Amaj7#11
    Csm = (37, [63, 64, 68, 71])         # C#m9
    B = (35, [61, 63, 66, 71])           # Badd9
    Gsm = (44, [63, 66, 68, 71])         # G#m7
    Fsm = (42, [61, 64, 66, 69])         # F#m11
    seq = [E, A, Csm, B, E, Gsm, A, B, Csm, A, E, B, Fsm, A, E, B, Csm, Gsm, A, B, E, A, B]
    tline = timeline([(b, v, 8) for b, v in seq] + [(E[0], E[1], 12)], song.beat)
    song.stem('air', -24, 0.5)
    song.stem('pad', -25, 0.55)
    song.stem('sub', -28, 0.1)
    song.stem('box', -22, 0.55)
    song.stem('sparkle', -28, 0.9)
    song.stem('plume', -33, 0.4)
    tuned_noise_pad(song, 'air', tline, octave=12, bw=0.04, periods=(13.0, 5.7), seed=60,
                    color=lambda f: hp(f, 700, 1))
    render_pad_abs(song, 'pad', tline, attack=3.0, release=4.0, nharm=4, detune=5.0, voices=2, spread=0.7,
                   bright=0.3)
    render_bass(song, 'sub', tline, attack=2.0, release=3.0)
    MEL = [(32, 83, 1), (33, 80, 1), (34, 78, 2), (36, 75, 1), (37, 78, 1), (38, 80, 2),
           (40, 78, 1), (41, 75, 1), (42, 78, 2), (44, 83, 4),
           (48, 80, 1), (49, 76, 1), (50, 75, 2), (52, 73, 4), (56, 75, 2), (58, 78, 2), (60, 83, 4),
           (80, 87, 1), (81, 83, 1), (82, 80, 2), (84, 85, 2), (86, 83, 2), (88, 82, 2), (90, 78, 2), (92, 75, 4),
           (96, 76, 2), (98, 81, 2), (100, 80, 4), (104, 80, 1), (105, 76, 1), (106, 75, 2), (108, 73, 4),
           (128, 80, 2), (130, 83, 2), (132, 87, 4), (136, 82, 2), (138, 78, 2), (140, 75, 4),
           (144, 76, 2), (146, 80, 2), (148, 87, 4), (152, 85, 4), (156, 83, 4), (160, 80, 4),
           (168, 76, 4), (176, 78, 4), (184, 83, 1), (185, 80, 1), (186, 76, 8)]
    for b, m, ln in MEL:
        song.add('box', celesta_note(r, m2f(m), 0.75, length=max(3.0, ln * song.beat + 2.0)), b * song.beat,
                 pan=0.15 * np.sin(b))
    busy = [(b0 * song.beat - 1, b1 * song.beat + 2) for b0, b1 in [(32, 62), (80, 110), (128, 158)]]
    scatter(song, 'sparkle', tline, 4.0, 145.0, (1.2, 3.5), (84, 100),
            lambda f: bell(r, f, r.uniform(0.6, 1.2), BELL_GLASS, length=3.5), busy=busy, gain=(0.3, 0.7), pan=0.9)
    for k, b0 in enumerate([28, 62, 94, 126, 158, 182]):                               # crystal runs
        t0 = b0 * song.beat
        cands = chord_tones(tline, t0 + 1e-6, 84, 100)
        for j, m in enumerate(cands[:8]):
            song.add('sparkle', bell(r, m2f(m), 0.6, BELL_GLASS, length=2.5), t0 + 0.065 * j,
                     pan=(-0.8 + 1.6 * j / 7) * (1 if k % 2 == 0 else -1), gain=0.75 - 0.05 * j)
    for t0 in [30.0, 75.0, 118.0]:                                                      # distant plumes
        dur = 6.0
        n = ns(dur)
        tt = tl(n)
        nz = shaped_noise(r, dur, lambda tc, f: bp(f, 1800 * 2 ** (1.5 * smooth01(tc / 2.5)), 0.9))
        sig = rms_norm(nz) * smooth01(tt / 2.0) * np.cos(0.5 * np.pi * np.clip((tt - 2.2) / 3.8, 0, 1)) ** 2
        song.add('plume', sig, t0, pan=r.uniform(-0.6, 0.6))
    return song.render(rt60=5.5), 'Snowlight'


MUSIC4 = {
    'quicksilver': track_quicksilver,
    'sulphur_veil': track_sulphur_veil,
    'drift_field': track_drift_field,
    'banded_giant': track_banded_giant,
    'glass_shell': track_glass_shell,
    'under_the_ice': track_under_the_ice,
    'ringlight': track_ringlight,
    'amber_haze': track_amber_haze,
    'snowlight': track_snowlight,
}

MUSIC_EVENTS4 = {
    'music.mercury': ['quicksilver'],
    'music.venus': ['sulphur_veil'],
    'music.asteroid_belt': ['drift_field'],
    'music.jupiter': ['banded_giant'],
    'music.europa': ['glass_shell'],
    'music.europa_ocean': ['under_the_ice'],
    'music.saturn': ['ringlight'],
    'music.titan': ['amber_haze'],
    'music.enceladus': ['snowlight'],
}


# ----------------------------------------------------------------------------------------------------------------------
# Jobs, sounds.json, subtitles, verification
# ----------------------------------------------------------------------------------------------------------------------
def build(job):
    kind, name = job
    t0 = time.time()
    if kind == 'sfx':
        fname, fn, level, loop, _ = next(v for v in SFX4.values() if v[0] == name)
        x = master_sfx(fn(rng_for(name)), level, loop)
        encode(x, os.path.join(SOUNDS, 'sfx', fname + '.ogg'), ga.SFX_QUALITY)
    else:
        st, title = MUSIC4[name]()
        x = master_music(st, fade_in=5.0, fade_out=10.0)
        encode(x, os.path.join(SOUNDS, 'music', name + '.ogg'), ga.MUSIC_QUALITY, title=title)
    return name, time.time() - t0


def write_sounds_json():
    """Adds/replaces the Stage 4 events, keeping every other event (and its order) as it is."""
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path) as fh:
        data = json.load(fh)
    for event, (fname, *_rest) in SFX4.items():
        data[event] = {'subtitle': f'subtitles.starhaven.{event}', 'sounds': [f'starhaven:sfx/{fname}']}
    for event, tracks in MUSIC_EVENTS4.items():
        data[event] = {'sounds': [{'name': f'starhaven:music/{t}', 'stream': True} for t in tracks]}
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def write_subtitles():
    """English subtitle strings for the lang file (owned elsewhere): key -> text."""
    os.makedirs(os.path.dirname(SUBTITLES_JSON), exist_ok=True)
    data = {f'subtitles.starhaven.{event}': v[4] for event, v in SFX4.items()}
    with open(SUBTITLES_JSON, 'w') as fh:
        json.dump(data, fh, indent=2, ensure_ascii=False)
        fh.write('\n')


def profile(path):
    """Listening proxy: spectral centroid, energy share per band, (music) stereo width and level movement."""
    codec, ch, sr, dur = ga.probe(path)
    x = decode(path, ch)
    mono = x if ch == 1 else x.mean(axis=0)
    m = 8192
    frames = np.lib.stride_tricks.sliding_window_view(mono, m)[::m // 2] * np.hanning(m)
    P = np.mean(np.abs(np.fft.rfft(frames, axis=1)) ** 2, axis=0)
    f = np.fft.rfftfreq(m, 1 / SR)
    centroid = float(np.sum(f * P) / np.sum(P))
    edges = [0, 150, 1000, 4000, SR / 2]
    bands = [100 * float(np.sum(P[(f >= a) & (f < b)]) / np.sum(P)) for a, b in zip(edges[:-1], edges[1:])]
    width = corr = mov = None
    if ch == 2:
        mid, side = (x[0] + x[1]) / 2, (x[0] - x[1]) / 2
        width = 20 * np.log10(np.sqrt(np.mean(side ** 2)) / np.sqrt(np.mean(mid ** 2)) + 1e-12)
        corr = float(np.corrcoef(x[0], x[1])[0, 1])
        w = ns(10.0)
        seg = [20 * np.log10(np.sqrt(np.mean(mono[i:i + w] ** 2)) + 1e-12) for i in range(ns(10), len(mono) - ns(20), w)]
        mov = max(seg) - min(seg)
    return dur, centroid, bands, width, corr, mov


def verify():
    ok = ga.verify()
    with open(os.path.join(ASSETS, 'sounds.json')) as fh:
        events = json.load(fh)
    missing = [e for e in list(SFX4) + list(MUSIC_EVENTS4) if e not in events]
    if missing:
        print('MISSING EVENTS', missing)
        ok = False
    with open(SUBTITLES_JSON) as fh:
        subs = json.load(fh)
    for event in SFX4:
        if not subs.get(f'subtitles.starhaven.{event}'):
            print(f'MISSING SUBTITLE subtitles.starhaven.{event}')
            ok = False
    print('\nStage 4 spectra: centroid (Hz), energy share per band, stereo width (side/mid dB), L/R correlation, '
          'level movement (max-min of 10 s RMS windows, dB)')
    print(f"{'file':28s} {'dur(s)':>7s} {'centr':>6s} {'<150':>5s} {'-1k':>5s} {'-4k':>5s} {'>4k':>5s} {'width':>6s} "
          f"{'corr':>5s} {'move':>5s}")
    rels = [('sfx/' + v[0] + '.ogg') for v in SFX4.values()] + [f'music/{t}.ogg' for t in MUSIC4]
    for rel in rels:
        if not os.path.isfile(os.path.join(SOUNDS, rel)):
            continue                                                                   # already reported as MISSING
        dur, c, b, w, cr, mv = profile(os.path.join(SOUNDS, rel))
        extra = f'{w:6.1f} {cr:5.2f} {mv:5.1f}' if w is not None else ''
        print(f'{rel:28s} {dur:7.2f} {c:6.0f} {b[0]:5.1f} {b[1]:5.1f} {b[2]:5.1f} {b[3]:5.1f} {extra}')
    loops = [('sfx/' + v[0] + '.ogg') for v in SFX4.values() if v[3]] + ['sfx/storm_wind.ogg', 'sfx/rover_motor.ogg']
    print('\nloop seams (decoded): jump = |x[0]-x[-1]| / p99.9 interior step; HF = 2nd-difference energy of the 10 ms '
          'around the seam / median (max) 10 ms window; spec = end->start spectral distance / p99 adjacent distance')
    print(f"{'file':28s} {'samples':>8s} {'dur(s)':>7s} {'jump':>6s} {'HF/med':>7s} {'HF/max':>7s} {'HF pct':>7s} "
          f"{'spec':>6s}")
    for rel in loops:
        if not os.path.isfile(os.path.join(SOUNDS, rel)):
            continue
        n, jump, hm, hx, pct, sd = seam_report(os.path.join(SOUNDS, rel))
        flag = '' if (jump < 1.0 and hx < 1.0 and sd < 1.0) else '  SEAM?'
        ok &= not flag
        print(f'{rel:28s} {n:8d} {n / SR:7.3f} {jump:6.2f} {hm:7.2f} {hx:7.2f} {pct:6.0f}% {sd:6.2f}{flag}')
    print('STAGE 4 VERIFY OK' if ok else 'STAGE 4 VERIFY FAILED')
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--only', help="'sfx', 'music' or one sound/track file name (e.g. oxygen_refill, ringlight)")
    ap.add_argument('--verify', action='store_true', help='only verify existing files')
    ap.add_argument('--jobs', type=int, default=min(4, os.cpu_count() or 1))
    a = ap.parse_args()
    if not a.verify:
        jobs = [('music', n) for n in MUSIC4] + [('sfx', v[0]) for v in SFX4.values()]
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
        write_subtitles()
    sys.exit(0 if verify() else 1)


if __name__ == '__main__':
    main()
