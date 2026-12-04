#!/usr/bin/env python3
"""Starhaven Stage 5 audio: helmet breathing, oxygen cues, spacecraft and vehicle loops, habitat and planetary
ambience beds, a creature sound kit, and the second wave of music (stage5_music.py).

Run:   python3 tools/audio/generate_audio_stage5.py              # everything (+ verification, spectra, loop seams)
       python3 tools/audio/generate_audio_stage5.py --only sfx   # or: music, or one file stem like inhale / canopy
       python3 tools/audio/generate_audio_stage5.py --verify     # only re-check the files already written
       python3 tools/audio/generate_audio_stage5.py --jobs 2     # worker processes (default: up to 4)

Same rules and the same quality bar as generate_audio.py, _stage3.py and _stage4.py: every sound is synthesised here
from oscillators, filtered noise, envelopes and synthetic reverbs in numpy (no samples, no recordings, no downloads),
every random choice is seeded from the file's name, ffmpeg runs bit-exact, effects are mono 44.1 kHz Vorbis q4 at an
"active" RMS of -17 dBFS plus a per-sound offset, music is stereo q1.5 at -20 dBFS, decoded peaks around -3 dBFS.

New here:
  * Variants. An event can have several takes (`count` in SFX5): files <stem>_1.ogg ... <stem>_N.ogg, each with its
    own seed and its own variant index, so the takes really differ (length, formants, effort), not just the noise.
    The client picks takes from a shuffle bag, so the same take never plays twice in a row.
  * Breathing. Breath = noise through moving vocal-tract formants (F1..F3 drift as the mouth opens or closes),
    nostril/teeth hiss, turbulence flutter, optional voicing (strain, gasps) and a closed-helmet acoustic: a handful of
    sub-3 ms visor reflections, a small boxy resonance and a short tight reverb. Four families: calm inhale/exhale,
    heavy inhale/exhale (exertion, low oxygen), and gasps (critical).
  * Ambience beds are exact circular loops (see generate_audio_stage4.py) of 6-10 s so they repeat without a seam;
    the client crossfades between them and adds seeded one-shot details on top, so no bed is heard on its own for
    long.
  * Creature kit: generic original calls under creature.<name>.<kind> for the creature system (see docs/AUDIO.md).

Files go to sounds/sfx/<folder>/<stem>[_k].ogg and sounds/music/<track>.ogg; events are merged into sounds.json
(every earlier event is kept as it is), and the per-track music events music.track.<name> are written for every track
(Stage 1-5) so the client's music director can pick a specific track. Subtitles go to docs/audio/stage5_subtitles.json.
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
import generate_audio_stage4 as s4  # noqa: E402
from generate_audio import (SR, TAU, ns, tl, rng_for, smooth01, m2f, phase_of, place, peak_norm, rms_norm,  # noqa
                            raised_fade, note_env, lp, hp, bp, fft_filter, shaped_noise, static_noise, circular_noise,
                            reverb, metal_hit, thud, click, beep, bell, BELL_SOFT, BELL_GLASS, PANEL_MODES,
                            LATCH_MODES, master_sfx, master_music, encode, decode)
from generate_audio_stage3 import place_circ, tv_filter_circ, circ_reverb, grain, motor_tone, gravel_layer, servo  # noqa
from generate_audio_stage4 import bubble, slow_noise, thunder, ICE_MODES, BELL_CRYSTAL  # noqa: E402
import numpy as np  # noqa: E402

ASSETS, SOUNDS, ROOT = ga.ASSETS, ga.SOUNDS, ga.ROOT
SUBTITLES_JSON = os.path.join(ROOT, 'docs', 'audio', 'stage5_subtitles.json')


# ----------------------------------------------------------------------------------------------------------------------
# Shared pieces
# ----------------------------------------------------------------------------------------------------------------------
def env_ad(n, attack, decay_tau):
    t = tl(n)
    return smooth01(t / max(attack, 1e-4)) * np.exp(-np.clip(t - attack, 0, None) / decay_tau)


def fade_tail(y, sec=0.05):
    return y * raised_fade(len(y), 0, ns(sec))


def tone(r, f, dur, harm=(1.0,), attack=0.005, release=0.05, vib=0.0):
    n = ns(dur + release)
    t = tl(n)
    ff = f * (1 + vib * np.sin(TAU * 5.5 * t))
    ph = phase_of(ff, n, r.uniform(0, TAU))
    y = sum(a * np.sin((k + 1) * ph) for k, a in enumerate(harm))
    return y * note_env(n, attack, dur, release)


def formant_voice(r, n, f0, formants, jitter=0.01):
    """Voiced buzz (glottal-like harmonic series) shaped by fixed formants [(F, gain, bw_oct)], f0 may be an array."""
    f0 = np.broadcast_to(np.asarray(f0, float), (n,)).copy()
    f0 *= 1 + jitter * slow_noise(r, n, 12.0)
    ph = phase_of(f0, n, r.uniform(0, TAU))
    y = np.zeros(n)
    fmean = float(np.mean(f0))
    for h in range(1, int(5000 / fmean) + 1):
        g = h ** -0.9 * (0.03 + sum(a * bp(h * fmean, F, bw) for F, a, bw in formants))
        y += g * np.sin(h * ph + r.uniform(0, TAU))
    return rms_norm(y)


def helmet(y, seed, room=1.0):
    """A closed helmet: visor reflections under 3 ms, a boxy low-mid resonance, band-limited like the suit's comms
    pick-up, and a very short, tight room."""
    out = y.copy()
    for d_ms, g in [(0.55, 0.32), (0.92, -0.2), (1.55, 0.14), (2.65, 0.07)]:
        k = max(1, int(round(d_ms * SR / 1000)))
        out[k:] += g * y[:-k]
    out = fft_filter(out, lambda f: hp(f, 130, 2) * lp(f, 7800, 2) * (1 + 0.7 * bp(f, 310, 0.45)
                                                                       + 0.35 * bp(f, 2500, 0.35)), pad=0.05)
    return reverb(out, 0.08 * room, 0.22, seed=seed, lp0=6000, lp1=2500, predelay=0.002)


# ----------------------------------------------------------------------------------------------------------------------
# Breathing
# ----------------------------------------------------------------------------------------------------------------------
def breath(r, dur, inhale, effort=0.0, voice=0.0, shake=0.0, nose=None, catch=False):
    """One breath inside a helmet. effort 0..1 opens the mouth (higher F1, more turbulence and level movement), voice
    adds a soft voiced component near the loudest moment (strain), shake trembles the airflow, catch ends a gasp on a
    glottal stop."""
    n = ns(dur)
    t = tl(n)
    x = t / dur
    if inhale:
        env = smooth01(x / (0.5 + 0.1 * r.uniform())) ** 1.25 * (1 - smooth01((x - 0.7) / 0.3))
        if catch:
            env = smooth01(x / 0.3) ** 0.9 * (1 - smooth01((x - 0.86) / 0.05))
        env = np.maximum(env, 0.14 * smooth01(t / 0.012) * np.exp(-t / 0.25))   # the first breath of air at the lips
    else:
        env = smooth01(x / (0.1 + 0.06 * r.uniform())) * (1 - smooth01((x - 0.2) / 0.8)) ** 1.5
    nose = r.uniform() < 0.4 if nose is None else nose                  # nasal breaths: darker, narrower
    F1 = r.uniform(430, 620) * (1 + 0.25 * effort) * (0.8 if nose else 1.0)
    F2 = r.uniform(1150, 1750) * (0.85 if nose else 1.0)
    F3 = r.uniform(2300, 3100)
    hiss = (0.55 if inhale else 0.22) * (0.5 if nose else 1.0) + 0.25 * effort
    glide = r.uniform(0.08, 0.22) * (1 if inhale else -1)

    def shape(tc, f):
        xx = np.clip(tc / dur, 0, 1)
        k = 1 + glide * xx
        return ((bp(f, F1 * k, 0.55) + 0.8 * bp(f, F2 * k, 0.45) + 0.4 * bp(f, F3, 0.4)
                 + hiss * hp(f, 3600, 2) * lp(f, 9500, 2) + (0.35 if nose else 0.15) * lp(f, 380, 1))
                * hp(f, 90, 2))

    y = rms_norm(shaped_noise(r, dur + 0.05, shape)[:n])
    flutter = np.clip(1 + (0.07 + 0.22 * effort) * slow_noise(r, n, 8 + 10 * effort), 0.3, None)
    if shake > 0:
        flutter *= 1 + shake * 0.35 * np.sin(TAU * r.uniform(6.5, 9.5) * t + r.uniform(0, TAU)) * smooth01(x / 0.3)
    y *= env * flutter
    if voice > 0:
        f0 = r.uniform(105, 150) * (1 + 0.12 * effort) * (1 + (0.06 if inhale else -0.05) * x)
        v = formant_voice(r, n, f0, [(F1, 1.0, 0.4), (F2, 0.6, 0.35), (F3, 0.25, 0.3)], jitter=0.02 + 0.03 * effort)
        venv = env ** 2.5 * (smooth01((x - 0.35) / 0.3) if inhale else 1 - smooth01((x - 0.15) / 0.5))
        y += voice * v * venv * np.sqrt(np.mean(y ** 2)) * 2.0
    if catch:
        place(y, 0.25 * peak_norm(grain(r, 900, 0.02, 1.2, tau=0.004)) * np.max(np.abs(y)), dur * 0.86)
    return helmet(fade_tail(y, 0.03), seed=int(r.integers(1000, 9000)))


def sfx_inhale(r, k):
    return breath(r, r.uniform(0.95, 1.55), True, effort=r.uniform(0.0, 0.2))


def sfx_exhale(r, k):
    return breath(r, r.uniform(1.2, 2.0), False, effort=r.uniform(0.0, 0.2))


def sfx_inhale_heavy(r, k):
    return breath(r, r.uniform(0.55, 0.85), True, effort=r.uniform(0.6, 0.9), voice=r.uniform(0.05, 0.2), nose=False)


def sfx_exhale_heavy(r, k):
    return breath(r, r.uniform(0.7, 1.1), False, effort=r.uniform(0.6, 0.95), voice=r.uniform(0.15, 0.4), nose=False)


def sfx_gasp(r, k):
    y = breath(r, r.uniform(0.38, 0.55), True, effort=1.0, voice=r.uniform(0.3, 0.55), shake=r.uniform(0.3, 0.8),
               nose=False, catch=True)
    if k % 2 == 0:                                                           # a short, shaky second pull
        y2 = breath(r, r.uniform(0.25, 0.35), True, effort=1.0, voice=0.3, shake=0.6, nose=False, catch=True)
        out = np.zeros(len(y) + len(y2) + ns(0.05))
        place(out, y, 0.0)
        place(out, 0.7 * y2, len(y) / SR - 0.06)
        return out
    return y


# ----------------------------------------------------------------------------------------------------------------------
# Oxygen
# ----------------------------------------------------------------------------------------------------------------------
def sfx_tank_depleted(r, k):
    """The last gas coughs out of the tank valve (a hiss that stutters and dies), a hollow valve clack, then a soft
    falling two-note 'empty' tone from the suit."""
    dur = 1.9
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    hiss = rms_norm(static_noise(r, dur, lambda f: bp(f, 4200, 0.7) + 0.4 * bp(f, 1300, 0.8)))
    stutter = np.clip(0.5 + 0.8 * slow_noise(r, n, 14.0), 0, None) * (1 - smooth01(t / 0.55)) ** 1.5
    y += 0.7 * hiss * stutter * smooth01(t / 0.01)
    place(y, 0.6 * metal_hit(r, PANEL_MODES, scale=1.6, tau_scale=0.5), 0.6)
    place(y, 0.5 * click(r, 0.8), 0.6)
    place(y, 0.35 * tone(r, 659.25, 0.16, (1.0, 0.15, 0.05), release=0.12), 0.95)
    place(y, 0.35 * tone(r, 440.0, 0.32, (1.0, 0.15, 0.05), release=0.3), 1.17)
    return reverb(y, 0.3, 0.12, seed=501, lp0=7000, lp1=2500)


def sfx_suit_pressurise(r, k):
    """Helmet seal latches (two clicks and a soft clunk), the suit pressurises with a rising hiss, a short bright
    'sealed' chirp."""
    dur = 1.7
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.6 * click(r, 1.1), 0.0)
    place(y, 0.5 * click(r, 0.9), 0.07)
    place(y, 0.5 * metal_hit(r, LATCH_MODES, scale=1.4, tau_scale=0.4), 0.08)
    fc = lambda tc: 1800 * 2 ** (1.1 * smooth01((tc - 0.15) / 0.9))  # noqa: E731
    hs = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, fc(tc), 0.6) + 0.25 * hp(f, 6000, 2) * lp(f, 12000, 2)))
    env = smooth01((t - 0.12) / 0.08) * (1 - smooth01((t - 1.05) / 0.12))
    y += 0.55 * hs * env * (1 + 0.05 * np.sin(TAU * 29 * t))
    place(y, 0.25 * tone(r, 1318.5, 0.06, (1.0, 0.1)), 1.2)
    place(y, 0.25 * tone(r, 1975.5, 0.12, (1.0, 0.1), release=0.15), 1.28)
    return reverb(y, 0.25, 0.1, seed=502, lp0=8000, lp1=3000)


def sfx_reserve(r, k):
    """Emergency reserve: three soft descending amber tones (D6, B5, G5) with a gentle pulse, played twice. Calmer and
    lower than oxygen_critical, more insistent than oxygen_low."""
    y = np.zeros(ns(1.9))
    for rep in range(2):
        for j, f in enumerate([1174.66, 987.77, 783.99]):
            s = tone(r, f, 0.13, (1.0, 0.3, 0.08), attack=0.008, release=0.09)
            s *= 1 + 0.25 * np.sin(TAU * 24 * tl(len(s)))
            place(y, s * (0.85 if rep else 1.0), rep * 0.85 + j * 0.17)
    return reverb(y, 0.35, 0.12, seed=503, lp0=8000, lp1=3000)


def sfx_oxygen_escape(r, k):
    """Air rushing out (a breach, a vent): a broad burst that thins into a falling whistle and a long tapering hiss."""
    dur = 2.4
    n = ns(dur)
    t = tl(n)
    fc = lambda tc: 900 * 2 ** (2.0 * smooth01(tc / 0.12) - 0.8 * smooth01((tc - 0.3) / 1.8))  # noqa: E731
    y = rms_norm(shaped_noise(r, dur, lambda tc, f: bp(f, fc(tc), 1.0) + 0.3 * lp(f, 300, 2) * hp(f, 40, 2)))
    env = smooth01(t / 0.015) * (0.25 + 0.75 * np.exp(-t / 0.35)) * (1 - smooth01((t - 1.6) / 0.8))
    y *= env
    wf = 3200 - 1300 * smooth01((t - 0.1) / 1.6)
    y += 0.12 * np.sin(phase_of(wf * (1 + 0.004 * np.sin(TAU * 13 * t)), n)) * smooth01((t - 0.08) / 0.2) * env
    return reverb(y, 0.6, 0.15, seed=504, lp0=6000, lp1=1500)


def sfx_oxygen_generator(r, k):
    """Exact 4 s loop: Oxygen Generator at work: electrolysis bubbling in the cell, a small pump pulsing twice a
    second, a soft 120 Hz transformer hum and the gentle hiss of gas into the buffer."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    y = np.zeros(n)
    for h, a in [(1, 1.0), (2, 0.5), (3, 0.22), (5, 0.06)]:
        y += 0.25 * a * np.sin(TAU * 120 * h * t + r.uniform(0, TAU))
    pump = 0.5 + 0.5 * np.cos(TAU * 2.0 * t)
    y += 0.35 * circular_noise(r, n, lambda f: bp(f, 260, 0.8) + 0.4 * lp(f, 90, 2) * hp(f, 30, 2)) * pump ** 2
    bub = np.zeros(n)
    for _ in range(160):
        place_circ(bub, bubble(r, np.exp(r.uniform(np.log(500), np.log(1800))), r.uniform(0.008, 0.025)),
                   r.uniform(0, T), r.uniform(0.2, 1.0))
    y += 0.4 * rms_norm(bub)
    y += 0.18 * circular_noise(r, n, lambda f: bp(f, 5500, 0.6))
    return circ_reverb(y, 0.4, 0.12, seed=505, lp0=6000, lp1=2000)


# ----------------------------------------------------------------------------------------------------------------------
# Spacecraft
# ----------------------------------------------------------------------------------------------------------------------
def turbine(n, f, r, whine=0.3):
    ph = phase_of(f, n, r.uniform(0, TAU))
    return (np.sin(ph) + 0.5 * np.sin(2 * ph + 0.3) + 0.25 * np.sin(3 * ph + 1.0)
            + whine * (np.sin(13 * ph + 0.5) + 0.4 * np.sin(26 * ph + 1.3)))


def sfx_engine_start(r, k):
    """Systems power up: main bus relay, fuel pumps ticking, turbine spooling up from nothing with a rising whine,
    igniter ticks, then it settles to idle (meant to lead into ship.engine_idle)."""
    dur = 3.4
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    place(y, 0.8 * click(r, 0.6), 0.0)
    place(y, 0.7 * metal_hit(r, LATCH_MODES, scale=0.9, tau_scale=0.5), 0.0)
    for j in range(6):                                                         # pump priming
        place(y, 0.25 * click(r, 1.4), 0.25 + 0.09 * j)
    spin = smooth01((t - 0.4) / 2.0)
    f = 25 + 95 * spin - 20 * smooth01((t - 2.2) / 0.8)
    env = smooth01((t - 0.35) / 0.4) * (0.3 + 0.7 * spin)
    y += 0.45 * rms_norm(turbine(n, f, r, whine=0.35)) * env
    hiss = rms_norm(shaped_noise(r, dur, lambda tc, F: bp(F, 600 + 2200 * smooth01((tc - 0.5) / 2.0), 0.8)))
    y += 0.3 * hiss * env
    for j in range(5):                                                         # igniters
        place(y, 0.35 * grain(r, 3500, 0.02, 1.0, tau=0.004), 1.5 + 0.11 * j)
    place(y, 0.9 * thud(r, 85, 45, tau=0.2, noise_amt=0.6, noise_lp=500), 2.05)
    y *= 1 - smooth01((t - 3.0) / 0.4)
    return reverb(y, 0.7, 0.14, seed=511, lp0=6000, lp1=1800)


def sfx_engine_idle(r, k):
    """Exact 4 s loop: engines idling: low turbine body at 72 Hz with a faint whine, combustion hiss, a slow beat."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    f = 72.0 * (1 + 0.006 * np.sin(TAU * 0.5 * t + r.uniform(0, TAU)))
    y = 0.5 * rms_norm(turbine(n, f, r, whine=0.18)) * (1 + 0.08 * np.sin(TAU * 0.75 * t))
    y += 0.35 * circular_noise(r, n, lambda F: bp(F, 900, 1.2) + 0.5 * lp(F, 200, 2) * hp(F, 30, 2))
    y += 0.05 * np.sin(TAU * 2340 * t) * (1 + 0.5 * np.sin(TAU * 0.25 * t))
    return circ_reverb(y, 0.5, 0.1, seed=512, lp0=5000, lp1=1500)


def sfx_thrust(r, k):
    """Exact 4 s loop: main thrust: a jet roar (broad mid band, crackle) over a sub rumble, more airy and controlled
    than the launch roar; the client raises pitch and level with the throttle."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 4)
    g = 1 + 0.12 * np.sin(TAU * 1.0 * t + p[0]) + 0.06 * np.sin(TAU * 3.25 * t + p[1])
    y = 0.6 * circular_noise(r, n, lambda F: bp(F, 700, 1.4) + 0.6 * bp(F, 2500, 1.0)) * g
    y += 0.6 * circular_noise(r, n, lambda F: lp(F, 120, 2) * hp(F, 25, 2)) * (1 + 0.15 * np.sin(TAU * 0.5 * t + p[2]))
    crack = np.clip(circular_noise(r, n, lambda F: lp(F, 40, 2)), 0, 2.5) ** 2
    y += 0.12 * circular_noise(r, n, lambda F: bp(F, 3500, 0.8)) * crack
    y += 0.12 * rms_norm(turbine(n, 110.0 * np.ones(n), r, whine=0.25))
    return circ_reverb(y, 0.6, 0.12, seed=513, lp0=5000, lp1=1500)


def sfx_hover(r, k):
    """Exact 3 s loop: hover thrusters holding the craft: pulsing RCS bursts (4 per second, uneven), a warbling fan tone
    and a steady low push."""
    T = 3.0
    n = ns(T)
    t = tl(n)
    y = 0.4 * circular_noise(r, n, lambda F: lp(F, 180, 2) * hp(F, 30, 2))
    pulse = np.zeros(n)
    for j in range(12):
        place_circ(pulse, rms_norm(static_noise(r, 0.18, lambda F: bp(F, 1500, 1.0))) * env_ad(ns(0.18), 0.01, 0.05),
                   j * 0.25 + r.uniform(-0.02, 0.02), r.uniform(0.5, 1.0))
    y += 0.45 * pulse
    f = 220 * (1 + 0.02 * np.sin(TAU * (2 / T) * t))
    y += 0.12 * np.sin(phase_of(f, n)) * (1 + 0.3 * np.sin(TAU * (5 / T) * t))
    return circ_reverb(y, 0.5, 0.12, seed=514, lp0=5000, lp1=1500)


def sfx_landing_gear(r, k):
    """Landing gear deploys: hydraulic whine sliding up, struts unfold (ratchets), three lock clunks."""
    dur = 2.3
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    f = 300 + 500 * smooth01(t / 1.2)
    env = smooth01(t / 0.08) * (1 - smooth01((t - 1.25) / 0.15))
    y += 0.3 * rms_norm(servo(r, dur, 300, 800)) * env
    y += 0.12 * np.sin(phase_of(f * 3, n)) * env
    ga.ratchet(r, y, 0.4, 10, 14, pitch=0.7, amp=0.4)
    for j, dt in enumerate((1.38, 1.5, 1.6)):
        place(y, 0.9 * metal_hit(r, LATCH_MODES, scale=0.8 + 0.05 * j, tau_scale=0.6), dt)
        place(y, 0.6 * thud(r, 110, 60, tau=0.08, noise_amt=0.4), dt)
    return reverb(y, 0.5, 0.12, seed=515, lp0=6500, lp1=2000)


def sfx_nav_beep(r, k):
    """Navigation computer: three short chirp patterns (accept, list, plot)."""
    pats = [[(1567.98, 0.05), (2093.0, 0.08)], [(1318.5, 0.04), (1318.5, 0.04), (1760.0, 0.07)],
            [(2093.0, 0.04), (1760.0, 0.04), (2349.3, 0.09)]]
    y = np.zeros(ns(0.6))
    tt = 0.0
    for f, d in pats[(k - 1) % 3]:
        place(y, tone(r, f, d, (1.0, 0.12, 0.04), attack=0.003, release=0.03), tt)
        tt += d + 0.035
    return reverb(y, 0.2, 0.08, seed=516, lp0=9000, lp1=3000)


def sfx_shutdown(r, k):
    """Engines shut down: the turbine spools down with a falling whine, fuel valves close (clack), a hiss of relief
    and the bus relay drops out."""
    dur = 3.2
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    f = 95 * np.exp(-t / 1.2) + 12
    env = (1 - smooth01(t / 2.6)) ** 1.2 * smooth01(t / 0.03)
    y += 0.5 * rms_norm(turbine(n, f, r, whine=0.35)) * env
    place(y, 0.6 * metal_hit(r, LATCH_MODES, scale=1.1, tau_scale=0.4), 0.15)
    hs = rms_norm(static_noise(r, 1.2, lambda F: bp(F, 3000, 0.9)))
    th = tl(len(hs))
    place(y, 0.3 * hs * smooth01(th / 0.02) * np.exp(-th / 0.35), 0.18)
    place(y, 0.5 * click(r, 0.6), 2.5)
    place(y, 0.3 * thud(r, 70, 40, tau=0.1, noise_amt=0.3), 2.5)
    return reverb(y, 0.6, 0.12, seed=517, lp0=6000, lp1=1800)


def sfx_fuel_warning(r, k):
    """Low fuel: a two-cycle warble between E5 and C5 with a soft square-ish edge (an instrument alarm, not a siren)."""
    y = np.zeros(ns(1.3))
    for j in range(2):
        for i, f in enumerate((659.25, 523.25)):
            place(y, tone(r, f, 0.14, (1.0, 0.0, 0.25, 0.0, 0.08), attack=0.006, release=0.05), j * 0.55 + i * 0.2)
    return reverb(y, 0.3, 0.1, seed=518, lp0=8000, lp1=3000)


# ----------------------------------------------------------------------------------------------------------------------
# Rover, exosuit, submarine
# ----------------------------------------------------------------------------------------------------------------------
def sfx_rover_wheels(r, k):
    """Exact 3 s loop: six wheels on regolith: tyre roll, gravel crunch pulsing with the wheels, the odd stone."""
    T = 3.0
    n = ns(T)
    t = tl(n)
    y = 0.6 * circular_noise(r, n, lambda F: bp(F, 300, 1.0) + 0.6 * lp(F, 120, 2) * hp(F, 30, 2))
    y *= 1 + 0.2 * np.sin(TAU * (8 / T) * t) + 0.1 * np.sin(TAU * (13 / T) * t + 1.0)
    y += 0.6 * gravel_layer(r, n, rate=140, wheel_hz=8 / T, big_count=8)
    return circ_reverb(y, 0.3, 0.08, seed=521, lp0=6000, lp1=2000)


def sfx_rover_suspension(r, k):
    """A suspension arm takes a bump: a spring creak and a damper thunk (three takes)."""
    y = np.zeros(ns(0.9))
    place(y, 0.9 * thud(r, 95 + 20 * k, 50, tau=0.09, noise_amt=0.5, noise_lp=400), 0.0)
    cr = servo(r, 0.3, 180 + 40 * k, 120 + 30 * k, teeth=3.0)
    place(y, 0.25 * cr, 0.02)
    place(y, 0.35 * metal_hit(r, PANEL_MODES, scale=0.7 + 0.1 * k, tau_scale=0.5), 0.01)
    return reverb(y, 0.35, 0.1, seed=522 + k, lp0=6000, lp1=2000)


def sfx_exosuit_joint(r, k):
    """An exosuit joint moves: a short geared whirr and a soft stop (three takes, different joints)."""
    lo, hi = [(380, 760), (520, 980), (300, 620)][(k - 1) % 3]
    y = np.zeros(ns(0.6))
    place(y, servo(r, 0.32 + 0.05 * k, lo, hi, lo * 1.2, teeth=4.0 + k), 0.0)
    place(y, 0.35 * click(r, 0.7), 0.34 + 0.05 * k)
    return reverb(y, 0.3, 0.1, seed=525 + k, lp0=7000, lp1=2500)


def sfx_submarine_water(r, k):
    """Exact 4 s loop: water rushing past the hull: low wash with slow swells, a soft rumble and a few bubbles, heard
    through the hull (low-passed)."""
    T = 4.0
    n = ns(T)
    t = tl(n)
    y = 0.7 * circular_noise(r, n, lambda F: bp(F, 240, 1.2) + 0.5 * bp(F, 700, 0.8))
    y *= 1 + 0.25 * np.sin(TAU * (1 / T) * t) + 0.1 * np.sin(TAU * (3 / T) * t + 1.3)
    y += 0.4 * circular_noise(r, n, lambda F: lp(F, 70, 2) * hp(F, 20, 2))
    bub = np.zeros(n)
    for _ in range(24):
        place_circ(bub, bubble(r, np.exp(r.uniform(np.log(200), np.log(600))), r.uniform(0.02, 0.06)), r.uniform(0, T),
                   r.uniform(0.3, 1.0))
    y += 0.25 * rms_norm(bub)
    y = fft_filter(y, lambda F: lp(F, 1500, 2), circular=True)
    y = circ_reverb(y, 0.8, 0.18, seed=528, lp0=2500, lp1=700)
    # a faint flow hiss along the hull: real, and it keeps the encoder's upper bands from starving (loop seam)
    return y + 0.05 * np.sqrt(np.mean(y ** 2)) * circular_noise(r, n, lambda F: bp(F, 2500, 1.0) + 0.5 * bp(F, 6000, 0.8))


# ----------------------------------------------------------------------------------------------------------------------
# Ambience beds (exact loops) and details
# ----------------------------------------------------------------------------------------------------------------------
def bed(T, r, layers, rt=0.8, wet=0.15, seed=600):
    """Sum of circular layers for a T-second loop; each layer is a function (n, t, r) -> signal."""
    n = ns(T)
    t = tl(n)
    y = np.zeros(n)
    for fn in layers:
        y += fn(n, t, r)
    return circ_reverb(y, rt, wet, seed=seed, lp0=5000, lp1=1500)


def tv_noise_circ(r, n, shape):
    return rms_norm(tv_filter_circ(r.standard_normal(n), shape, nfft=3920, hop=980))


def sfx_amb_habitat(r, k):
    """Exact 8 s loop: inside a pressurised module: ventilation airflow, a soft fan with a slow beat, 60/120 Hz
    hum, faint electronics; comfortable and quiet."""
    T = 8.0

    def air(n, t, r):
        return 0.7 * circular_noise(r, n, lambda f: lp(f, 1800, 1) * hp(f, 60, 1) * (1 + 0.6 * bp(f, 420, 0.7)))

    def fan(n, t, r):
        f = 36.0 * (1 + 0.004 * np.sin(TAU * t / T))
        ph = phase_of(f, n)
        return 0.18 * (np.sin(ph) + 0.4 * np.sin(2 * ph) + 0.2 * np.sin(7 * ph)) * (1 + 0.3 * np.sin(TAU * t * 2 / T))

    def hum(n, t, r):
        return 0.08 * (np.sin(TAU * 60 * t) + 0.6 * np.sin(TAU * 120 * t + 0.4) + 0.15 * np.sin(TAU * 180 * t))

    def elec(n, t, r):
        return 0.012 * np.sin(TAU * 7875 * t) * (1 + 0.5 * np.sin(TAU * 3 * t / T))
    return bed(T, r, [air, fan, hum, elec], rt=0.6, wet=0.2, seed=601)


def sfx_amb_habitat_detail(r, k):
    """Distant habitat machinery (four takes): a pump cycling, a relay and servo, a pipe ticking as it warms, an air
    handler sighing."""
    if k == 1:
        y = np.zeros(ns(2.2))
        for j in range(3):
            place(y, 0.7 * thud(r, 70, 45, tau=0.12, noise_amt=0.3), 0.1 + 0.55 * j)
        y += 0.15 * rms_norm(static_noise(r, 2.2, lambda f: bp(f, 300, 0.8))) * note_env(len(y), 0.2, 1.6, 0.5)
    elif k == 2:
        y = np.zeros(ns(1.4))
        place(y, 0.7 * click(r, 0.9), 0.0)
        place(y, 0.5 * servo(r, 0.8, 300, 600, 450), 0.12)
        place(y, 0.4 * click(r, 0.8), 1.0)
    elif k == 3:
        y = np.zeros(ns(2.4))
        tt = 0.0
        for j in range(5):
            place(y, r.uniform(0.3, 0.7) * metal_hit(r, PANEL_MODES, scale=r.uniform(2.0, 2.8), tau_scale=0.25), tt)
            tt += r.uniform(0.25, 0.6)
    else:
        n = ns(3.0)
        y = rms_norm(static_noise(r, 3.0, lambda f: bp(f, 500, 1.0) + 0.3 * hp(f, 2500, 1) * lp(f, 6000, 1)))
        y *= np.maximum(note_env(n, 0.8, 1.6, 1.2), 0.08 * smooth01(tl(n) / 0.01) * np.exp(-tl(n) / 0.6))
    y = fft_filter(y, lambda f: lp(f, 2500, 1))
    return reverb(y, 1.0, 0.35, seed=610 + k, lp0=4000, lp1=1200)


def sfx_amb_suit(r, k):
    """Exact 6 s loop: the suit in vacuum ("suit-quiet"): a whisper of circulation fan, a faint electronics hum and
    the softest hiss. Almost silence; it gives silence a texture."""
    T = 6.0

    def fan(n, t, r):
        return 0.6 * circular_noise(r, n, lambda f: bp(f, 700, 1.2) * lp(f, 3000, 2))

    def hum(n, t, r):
        return 0.12 * (np.sin(TAU * 100 * t) + 0.3 * np.sin(TAU * 200 * t)) * (1 + 0.2 * np.sin(TAU * t / T))

    def hiss(n, t, r):
        return 0.12 * circular_noise(r, n, lambda f: bp(f, 6000, 0.6))
    return helmet_circ(bed(T, r, [fan, hum, hiss], rt=0.1, wet=0.05, seed=620))


def helmet_circ(y):
    out = y.copy()
    for d_ms, g in [(0.55, 0.3), (0.92, -0.18), (1.55, 0.12)]:
        k = int(round(d_ms * SR / 1000))
        out += g * np.roll(y, k)
    return fft_filter(out, lambda f: hp(f, 80, 2) * lp(f, 7000, 2) * (1 + 0.5 * bp(f, 310, 0.45)), circular=True)


def sfx_amb_suit_detail(r, k):
    """Suit details (three takes): fabric and joint creak, a helmet tick as the visor cools, a short comms static blip."""
    if k == 1:
        y = rms_norm(static_noise(r, 0.6, lambda f: bp(f, 900, 1.2))) * np.clip(slow_noise(r, ns(0.6), 30), 0, None) ** 2
        y *= note_env(len(y), 0.05, 0.4, 0.15)
    elif k == 2:
        y = np.zeros(ns(0.5))
        place(y, metal_hit(r, PANEL_MODES, scale=3.2, tau_scale=0.2), 0.0)
        place(y, 0.4 * metal_hit(r, PANEL_MODES, scale=3.4, tau_scale=0.2), 0.18)
    else:
        n = ns(0.35)
        y = rms_norm(static_noise(r, 0.35, lambda f: bp(f, 2200, 0.8))) * note_env(n, 0.005, 0.25, 0.08)
        y *= 1 + 0.6 * np.sign(np.sin(TAU * 60 * tl(n)))
    return helmet(fade_tail(y, 0.02), seed=630 + k)


def sfx_amb_earth(r, k):
    """Exact 8 s loop: a gentle breeze over grass and leaves (soft, warm, moving)."""
    T = 8.0
    p = r.uniform(0, TAU, 4)

    def breeze(n, t, r):
        def shape(tc, f):
            g = 0.6 + 0.25 * np.sin(TAU * tc / T + p[0]) + 0.15 * np.sin(TAU * 3 * tc / T + p[1])
            fc = 700 * 2 ** (0.4 * np.sin(TAU * 2 * tc / T + p[2]))
            return g * (bp(f, fc, 1.2) + 0.3 * hp(f, 3000, 1) * lp(f, 9000, 2))
        return tv_noise_circ(r, n, shape)

    def leaves(n, t, r):
        buf = np.zeros(n)
        for _ in range(220):
            t0 = r.uniform(0, T)
            w = 0.4 + 0.6 * (0.5 + 0.5 * np.sin(TAU * t0 / T + p[0]))
            place_circ(buf, grain(r, np.exp(r.uniform(np.log(2500), np.log(7000))), r.uniform(0.005, 0.02), 1.0), t0,
                       w * r.uniform(0.2, 1.0))
        return 0.25 * rms_norm(buf)
    return bed(T, r, [breeze, leaves], rt=0.8, wet=0.1, seed=640)


def chirp(r, f0, f1, dur, harm=0.15, vib=0.0, vib_rate=30.0):
    n = ns(dur)
    t = tl(n)
    f = f0 + (f1 - f0) * smooth01(t / dur)
    f = f * (1 + vib * np.sin(TAU * vib_rate * t))
    ph = phase_of(f, n, r.uniform(0, TAU))
    return (np.sin(ph) + harm * np.sin(2 * ph)) * np.sin(np.pi * np.clip(t / dur, 0, 1)) ** 1.5


def sfx_amb_earth_bird(r, k):
    """A small songbird far off (four different little phrases)."""
    y = np.zeros(ns(1.6))
    tt = 0.0
    for j in range(int(r.integers(3, 7))):
        base = r.uniform(2800, 4200) * (1 + 0.1 * k)
        if (j + k) % 3 == 0:
            s = chirp(r, base * 1.3, base * 0.8, r.uniform(0.06, 0.1))
        elif (j + k) % 3 == 1:
            s = chirp(r, base, base * 1.2, r.uniform(0.05, 0.09), vib=0.04, vib_rate=r.uniform(40, 70))
        else:
            s = chirp(r, base * 0.9, base * 0.9, r.uniform(0.12, 0.2), vib=0.08, vib_rate=r.uniform(25, 35))
        place(y, s * r.uniform(0.6, 1.0), tt)
        tt += r.uniform(0.09, 0.22)
    return reverb(y, 1.2, 0.3, seed=650 + k, lp0=8000, lp1=2500)


def sfx_amb_metal_tick(r, k):
    """Mercury: sun-baked metal and rock ticking as they expand (three takes)."""
    y = np.zeros(ns(1.8))
    tt = 0.0
    for j in range(int(r.integers(3, 7))):
        place(y, r.uniform(0.3, 1.0) * metal_hit(r, PANEL_MODES, scale=r.uniform(2.2, 3.6), tau_scale=0.2), tt)
        tt += r.uniform(0.05, 0.35)
    return reverb(fft_filter(y, lambda f: lp(f, 6000, 1)), 0.6, 0.2, seed=660 + k, lp0=5000, lp1=1500)


def sfx_amb_rumble(r, k):
    """A deep distant rumble (Venus thunder under the clouds, two takes)."""
    dur = 5.0 + k
    y = thunder(r, dur, fc=120 + 30 * k)
    place(y, 0.25 * thud(r, 60, 35, glide=0.1, tau=0.4, noise_amt=0.8, noise_lp=200), 0.0)   # the far-off strike
    y += 0.2 * rms_norm(static_noise(r, dur, lambda f: bp(f, 400, 0.8))) * note_env(ns(dur), 1.5, dur * 0.4, dur * 0.5)
    return reverb(y, 2.0, 0.25, seed=670 + k, lp0=2000, lp1=500)


def sfx_amb_mars_wind(r, k):
    """Exact 8 s loop: thin Martian air on a calm day: a light, high, airy wind with faint dust hiss."""
    T = 8.0
    p = r.uniform(0, TAU, 4)

    def wind(n, t, r):
        def shape(tc, f):
            g = 0.55 + 0.3 * np.sin(TAU * tc / T + p[0]) ** 2 + 0.15 * np.sin(TAU * 4 * tc / T + p[1])
            fc = 900 * 2 ** (0.5 * np.sin(TAU * 2 * tc / T + p[2]) + 0.2 * np.sin(TAU * 5 * tc / T + p[3]))
            return g * (bp(f, fc, 0.6) + 0.25 * bp(f, fc * 2.2, 0.3) + 0.2 * hp(f, 4000, 1) * lp(f, 9000, 2))
        return tv_noise_circ(r, n, shape)
    return bed(T, r, [wind], rt=0.8, wet=0.15, seed=680)


def sfx_amb_distant_mining(r, k):
    """The belt: a far-off drill biting rock, heard as low thuds through the asteroid and a muffled grind."""
    dur = 3.0
    n = ns(dur)
    y = np.zeros(n)
    for j in range(int(r.integers(3, 6))):
        place(y, r.uniform(0.5, 1.0) * thud(r, 80, 50, tau=0.12, noise_amt=0.6, noise_lp=500), j * r.uniform(0.3, 0.5))
    gr = rms_norm(static_noise(r, dur, lambda f: bp(f, 500, 0.9))) * note_env(n, 0.05, 2.0, 0.6) * (
        1 + 0.4 * np.sin(TAU * 4 * tl(n)))
    y += 0.3 * gr
    y = fft_filter(y, lambda f: lp(f, 900, 2))
    return reverb(y, 1.5, 0.3, seed=690 + k, lp0=2000, lp1=500)


def sfx_amb_underwater(r, k):
    """Exact 8 s loop: deep water: a dark rumble, slow pressure swells, distant bubbles and a faint high whine of the
    ocean (Europa's sea, Neridia)."""
    T = 8.0
    p = r.uniform(0, TAU, 3)

    def deep(n, t, r):
        return 0.8 * circular_noise(r, n, lambda f: lp(f, 160, 2) * hp(f, 20, 2)) * (1 + 0.3 * np.sin(TAU * t / T + p[0]))

    def swell(n, t, r):
        return 0.4 * circular_noise(r, n, lambda f: bp(f, 350, 0.8)) * (0.6 + 0.4 * np.sin(TAU * 2 * t / T + p[1]) ** 2)

    def bubbles(n, t, r):
        b = np.zeros(n)
        for _ in range(30):
            place_circ(b, bubble(r, np.exp(r.uniform(np.log(300), np.log(900))), r.uniform(0.02, 0.05)),
                       r.uniform(0, T), r.uniform(0.2, 1.0))
        return 0.15 * rms_norm(b)

    def whine(n, t, r):
        return 0.02 * np.sin(TAU * 1850 * t + 2 * np.sin(TAU * t / T + p[2]))
    y = bed(T, r, [deep, swell, bubbles, whine], rt=1.5, wet=0.25, seed=700)
    return fft_filter(y, lambda f: lp(f, 2000, 2), circular=True)


def sfx_amb_titan_wind(r, k):
    """Exact 8 s loop: Titan's thick, slow air: a low soft wind that moves like heavy fabric."""
    T = 8.0
    p = r.uniform(0, TAU, 3)

    def wind(n, t, r):
        def shape(tc, f):
            g = 0.6 + 0.3 * np.sin(TAU * tc / T + p[0]) ** 2
            fc = 260 * 2 ** (0.35 * np.sin(TAU * 2 * tc / T + p[1]))
            return g * (bp(f, fc, 0.7) + 0.6 * lp(f, 140, 2) * hp(f, 25, 2) + 0.05 * bp(f, 1800, 0.6))
        return tv_noise_circ(r, n, shape)
    return bed(T, r, [wind], rt=1.2, wet=0.2, seed=710)


def sfx_amb_liquid(r, k):
    """Titan: methane lapping on a shore (three takes): slow small laps, a trickle and a few drops."""
    dur = 2.6
    n = ns(dur)
    y = np.zeros(n)
    for j in range(int(r.integers(2, 4))):
        m = ns(0.8)
        lap = rms_norm(static_noise(r, 0.8, lambda f: bp(f, 450, 0.9) + 0.3 * bp(f, 1400, 0.6)))
        lap *= np.sin(np.pi * np.clip(tl(m) / 0.8, 0, 1)) ** (1 if j == 0 else 2)
        place(y, lap * r.uniform(0.5, 1.0), j * r.uniform(0.5, 0.8))
    place(y, 0.3 * bubble(r, r.uniform(700, 1100), 0.015), 0.0)
    for _ in range(int(r.integers(4, 9))):
        place(y, 0.3 * bubble(r, r.uniform(500, 1200), r.uniform(0.01, 0.03)), r.uniform(0, dur - 0.3))
    y = fft_filter(y, lambda f: lp(f, 3000, 1))
    return reverb(y, 0.9, 0.2, seed=720 + k, lp0=3500, lp1=900)


def sfx_amb_ice_crack(r, k):
    """Ice under stress lets go (three takes): a sharp crack, ringing ice modes, a scatter of ticks."""
    y = np.zeros(ns(2.2))
    place(y, grain(r, 2800, 0.03, 1.3, tau=0.006), 0.0)
    place(y, 0.9 * metal_hit(r, [(m[0] * (2 + k), m[1], m[2] * 2) for m in ICE_MODES], tau_scale=1.0, bright=2400), 0.0)
    for _ in range(int(r.integers(3, 7))):
        place(y, 0.25 * grain(r, r.uniform(2500, 6000), 0.008, 1.0, tau=0.002), r.uniform(0.05, 0.8))
    return reverb(y, 1.8, 0.35, seed=730 + k, lp0=5000, lp1=1000)


def sfx_amb_viridia(r, k):
    """Exact 8 s loop: an alien forest: pulsing insect drones at several rates, a warm leafy rustle and a far,
    wavering hum of something living."""
    T = 8.0
    p = r.uniform(0, TAU, 6)

    def insects(n, t, r):
        y = np.zeros(n)
        for j, (fc, rate) in enumerate([(4200, 24.0), (5600, 31.25), (3300, 17.5)]):    # whole cycles per loop
            buzz = circular_noise(r, n, lambda f, fc=fc: bp(f, fc, 0.08) + 0.3 * bp(f, 2 * fc, 0.05))
            gate = (0.5 + 0.5 * np.sin(TAU * rate * t + p[j])) ** 3
            swell = 0.5 + 0.5 * np.sin(TAU * (j + 1) * t / T + p[j + 3]) ** 2
            y += buzz * gate * swell * (0.5 if j else 0.7)
        return 0.35 * y

    def rustle(n, t, r):
        def shape(tc, f):
            g = 0.5 + 0.4 * np.sin(TAU * tc / T + p[0]) ** 2
            return g * (bp(f, 1500, 1.0) + 0.4 * hp(f, 4000, 1) * lp(f, 10000, 2))
        return 0.5 * tv_noise_circ(r, n, shape)

    def hum(n, t, r):
        f = 196 * (1 + 0.01 * np.sin(TAU * 2 * t / T + p[1]))
        ph = phase_of(f, n)
        return 0.05 * (np.sin(ph) + 0.5 * np.sin(1.5 * ph)) * (0.5 + 0.5 * np.sin(TAU * t / T + p[2]))
    return bed(T, r, [insects, rustle, hum], rt=1.2, wet=0.2, seed=740)


def sfx_amb_surf(r, k):
    """Exact 8 s loop: an alien ocean on a long shore: two slow waves that rise, break and draw back over a steady
    distant surf."""
    T = 8.0
    p = r.uniform(0, TAU, 2)

    def surf(n, t, r):
        def shape(tc, f):
            ph = (tc / T * 2) % 1.0
            wave = smooth01(ph / 0.45) * (1 - smooth01((ph - 0.5) / 0.45))
            fc = 400 + 1600 * wave
            return (0.3 + wave) * (bp(f, fc, 1.2) + 0.4 * hp(f, 3000, 1) * lp(f, 10000, 2) * wave) + 0.2 * lp(f, 150, 2)
        return tv_noise_circ(r, n, shape)
    return bed(T, r, [surf], rt=1.5, wet=0.2, seed=750)


def sfx_amb_aetheris(r, k):
    """Exact 8 s loop: crystalline resonance: inharmonic glassy partials beating slowly against each other, a breathy
    shimmer and a low sung undertone. Ethereal, never melodic."""
    T = 8.0
    p = r.uniform(0, TAU, 12)

    def glass(n, t, r):
        y = np.zeros(n)
        for j, (f, a) in enumerate([(523.0, 1.0), (787.0, 0.6), (1129.0, 0.5), (1663.0, 0.35), (2447.0, 0.2)]):
            beat = 0.5 + 0.5 * np.sin(TAU * (j + 1) * t / T + p[j])
            f2 = round(f * T) / T
            y += a * beat * (np.sin(TAU * f2 * t + p[j + 5]) + 0.7 * np.sin(TAU * (f2 + 1 / T) * t))
        return 0.25 * y

    def shimmer(n, t, r):
        return 0.3 * circular_noise(r, n, lambda f: bp(f, 5200, 0.25) + 0.5 * bp(f, 7800, 0.2)) * (
            0.6 + 0.4 * np.sin(TAU * 2 * t / T + p[10]))

    def under(n, t, r):
        return 0.15 * (np.sin(TAU * 130.5 * t) + 0.4 * np.sin(TAU * 261.0 * t + 0.4)) * (0.6 + 0.4 * np.sin(TAU * t / T + p[11]))
    return bed(T, r, [glass, shimmer, under], rt=3.0, wet=0.35, seed=760)


def sfx_amb_vulkar(r, k):
    """Exact 8 s loop: a volcanic world: a deep restless rumble, lava bubbling and popping, hot gas hissing out."""
    T = 8.0
    p = r.uniform(0, TAU, 3)

    def rumble(n, t, r):
        g = 0.7 + 0.2 * np.sin(TAU * t / T + p[0]) + 0.1 * np.sin(TAU * 3 * t / T + p[1])
        return circular_noise(r, n, lambda f: lp(f, 90, 2) * hp(f, 18, 2)) * g

    def lava(n, t, r):
        b = np.zeros(n)
        for _ in range(45):
            place_circ(b, bubble(r, np.exp(r.uniform(np.log(70), np.log(260))), r.uniform(0.05, 0.14)), r.uniform(0, T),
                       r.uniform(0.3, 1.0))
        for _ in range(10):
            place_circ(b, 0.6 * grain(r, r.uniform(1500, 3500), 0.01, 1.0, tau=0.003), r.uniform(0, T))
        return 0.5 * rms_norm(b)

    def gas(n, t, r):
        return 0.15 * circular_noise(r, n, lambda f: bp(f, 3500, 0.8)) * (0.5 + 0.5 * np.sin(TAU * 2 * t / T + p[2]) ** 4)
    return bed(T, r, [rumble, lava, gas], rt=1.5, wet=0.2, seed=770)


def sfx_amb_eruption(r, k):
    """A distant eruption (two takes): a deep boom, rolling rumble and falling debris."""
    dur = 5.0
    n = ns(dur)
    y = np.zeros(n)
    place(y, 1.5 * thud(r, 55, 28, glide=0.1, tau=0.5, noise_amt=0.8, noise_lp=300), 0.0)
    y += 0.8 * thunder(r, dur, fc=110)
    for _ in range(int(r.integers(8, 16))):
        place(y, 0.15 * grain(r, r.uniform(600, 1500), 0.03, 1.0), r.uniform(1.0, 4.0))
    y = fft_filter(y, lambda f: lp(f, 1500, 2))
    return reverb(y, 2.5, 0.3, seed=780 + k, lp0=2000, lp1=400)


# ----------------------------------------------------------------------------------------------------------------------
# Creature kit
# ----------------------------------------------------------------------------------------------------------------------
def creature_room(y, seed, rt=0.5, wet=0.15):
    return reverb(fade_tail(y, 0.02), rt, wet, seed=seed, lp0=7000, lp1=2000)


def sfx_cr_fish_chirp(r, k):
    """Small fish: a quick squeaky FM chirp or two."""
    y = np.zeros(ns(0.5))
    tt = 0.0
    for _ in range(int(r.integers(1, 3))):
        f0 = r.uniform(1800, 3200)
        s = chirp(r, f0, f0 * r.uniform(1.3, 1.8), r.uniform(0.05, 0.1), harm=0.3, vib=0.05, vib_rate=r.uniform(60, 90))
        place(y, s, tt)
        tt += r.uniform(0.08, 0.15)
    return creature_room(fft_filter(y, lambda f: lp(f, 4000, 1)), 800 + k, rt=0.8, wet=0.25)


def sfx_cr_fish_bubbles(r, k):
    """Small fish: a little stream of bubbles."""
    y = np.zeros(ns(0.9))
    for _ in range(int(r.integers(6, 12))):
        place(y, bubble(r, r.uniform(500, 1400), r.uniform(0.01, 0.03)) * r.uniform(0.4, 1.0), r.uniform(0, 0.6))
    return creature_room(y, 810 + k, rt=0.8, wet=0.25)


def sfx_cr_vent_grazer_click(r, k):
    """Vent grazer: a clicking sequence (mandibles), regular then slowing."""
    y = np.zeros(ns(1.1))
    tt = 0.0
    rate = r.uniform(14, 22)
    for j in range(int(r.integers(6, 12))):
        c = grain(r, r.uniform(2500, 3500) * (0.8 + 0.1 * k), 0.006, 0.6, tau=0.0015)
        place(y, c * r.uniform(0.6, 1.0), tt)
        tt += 1.0 / rate * (1 + 0.08 * j)
    return creature_room(fft_filter(y, lambda f: lp(f, 5000, 1)), 820 + k, rt=0.7, wet=0.2)


def sfx_cr_leviathan_call(r, k):
    """A leviathan, very far away: a slow, enormous voiced call that rises and falls through two formants, with a
    growl underneath and a long underwater tail (two takes)."""
    dur = 6.0 + k
    n = ns(dur)
    t = tl(n)
    x = t / dur
    path = [38, 43, 41, 36] if k == 1 else [35, 40, 46, 42, 38]
    knots = np.linspace(0, 1, len(path))
    m = np.interp(x, knots, path)
    m = fft_filter(m - m[0], lambda f: lp(f, 0.8, 2), pad=0.5) + m[0]
    f0 = m2f(m)
    v = formant_voice(r, n, f0, [(260 + 120 * k, 1.0, 0.5), (700, 0.6, 0.4), (1400, 0.15, 0.4)], jitter=0.015)
    env = np.maximum(note_env(n, dur * 0.25, dur * 0.6, dur * 0.35), 0.06 * smooth01(t / 0.01) * np.exp(-t / 1.5))
    growl = 1 + 0.3 * np.sin(TAU * 11 * t) * smooth01((x - 0.3) / 0.2) * (1 - smooth01((x - 0.7) / 0.2))
    y = v * env * growl
    y += 0.3 * rms_norm(static_noise(r, dur, lambda f: lp(f, 120, 2) * hp(f, 20, 2))) * env
    y = fft_filter(y, lambda f: lp(f, 1600, 2))
    return reverb(y, 4.0, 0.55, seed=830 + k, lp0=2000, lp1=400)


def sfx_cr_forest_critter_chirp(r, k):
    """Forest critter: a bright trill or a rising two-note call."""
    y = np.zeros(ns(0.9))
    if k == 1:
        f0 = r.uniform(2400, 3400)
        for j in range(8):
            place(y, chirp(r, f0, f0 * 1.15, 0.035, harm=0.2), j * 0.05)
    elif k == 2:
        f0 = r.uniform(1500, 2200)
        place(y, chirp(r, f0, f0 * 1.5, 0.12, harm=0.25), 0.0)
        place(y, chirp(r, f0 * 1.25, f0 * 2.0, 0.16, harm=0.25, vib=0.03, vib_rate=45), 0.18)
    else:
        f0 = r.uniform(900, 1300)
        place(y, chirp(r, f0, f0 * 0.7, 0.2, harm=0.5, vib=0.06, vib_rate=28), 0.0)
        place(y, chirp(r, f0 * 1.2, f0 * 0.8, 0.15, harm=0.5, vib=0.06, vib_rate=28), 0.28)
    return creature_room(y, 840 + k, rt=0.9, wet=0.2)


def sfx_cr_herd_grunt(r, k):
    """Herd beast: a low, round grunt or huff (three takes)."""
    dur = r.uniform(0.45, 0.8)
    n = ns(dur)
    t = tl(n)
    f0 = r.uniform(75, 110) * (1 - 0.25 * smooth01(t / dur))
    v = formant_voice(r, n, f0, [(r.uniform(400, 550), 1.0, 0.45), (r.uniform(900, 1200), 0.5, 0.4)], jitter=0.04)
    breathn = rms_norm(static_noise(r, dur, lambda f: bp(f, 700, 1.0)))
    env = note_env(n, 0.04, dur * 0.5, dur * 0.45)
    y = (v + 0.4 * breathn) * env
    return creature_room(y, 850 + k, rt=0.6, wet=0.15)


def sfx_cr_glider_whistle(r, k):
    """Glider: a long airy whistle that glides like the animal on the wind."""
    dur = r.uniform(0.9, 1.6)
    n = ns(dur)
    t = tl(n)
    shape = [(1.0, 1.4, 1.1), (1.2, 0.9, 1.3), (0.9, 1.3, 1.0)][(k - 1) % 3]
    f = r.uniform(1200, 1700) * np.interp(t / dur, [0, 0.5, 1], shape)
    ph = phase_of(f * (1 + 0.01 * np.sin(TAU * 6 * t)), n)
    y = (np.sin(ph) + 0.1 * np.sin(2 * ph)) * note_env(n, 0.15, dur * 0.7, dur * 0.3)
    air = rms_norm(fft_filter(r.standard_normal(n), lambda F: bp(F, 1500, 0.5), pad=0.05))
    y += 0.25 * air * note_env(n, 0.15, dur * 0.7, dur * 0.3)
    return creature_room(y, 860 + k, rt=1.5, wet=0.3)


def sfx_cr_crystal_chime(r, k):
    """Crystal chime-creature: a small cluster of glassy chimes, one leading the others."""
    y = np.zeros(ns(3.0))
    root = [1046.5, 1174.7, 1318.5][(k - 1) % 3]
    for j, ratio in enumerate([1.0, 1.5, 2.0, 2.52][:int(r.integers(2, 5))]):
        place(y, bell(r, root * ratio, 0.9, BELL_CRYSTAL, length=2.5) * (1 - 0.15 * j), j * r.uniform(0.06, 0.14))
    return creature_room(y, 870 + k, rt=2.0, wet=0.35)


def sfx_cr_lava_beast_rumble(r, k):
    """Lava beast: a deep throaty rumble with crackling heat."""
    dur = 2.2 + 0.4 * k
    n = ns(dur)
    t = tl(n)
    f0 = r.uniform(42, 55) * (1 + 0.1 * np.sin(TAU * 0.7 * t))
    v = formant_voice(r, n, f0, [(220, 1.0, 0.5), (550, 0.6, 0.4)], jitter=0.06)
    grit = 1 + 0.5 * np.clip(slow_noise(r, n, 25), -1, None)
    y = v * grit * note_env(n, 0.3, dur * 0.6, dur * 0.35)
    for _ in range(int(r.integers(6, 14))):
        place(y, 0.25 * grain(r, r.uniform(2000, 4500), 0.01, 1.0, tau=0.002), r.uniform(0, dur - 0.1))
    return creature_room(y, 880 + k, rt=0.9, wet=0.2)


def sfx_cr_predator_hiss(r, k):
    """Predator warning: a hiss that swells, with a dry rattle running through it."""
    dur = 1.3
    n = ns(dur)
    t = tl(n)
    y = rms_norm(static_noise(r, dur, lambda f: bp(f, 4500, 0.7) + 0.3 * bp(f, 2200, 0.6)))
    y *= note_env(n, 0.25, 0.8, 0.4) * (1 + 0.5 * (0.5 + 0.5 * np.sin(TAU * (32 + 6 * k) * t)) ** 4)
    return creature_room(y, 890 + k, rt=0.5, wet=0.12)


def sfx_cr_predator_growl(r, k):
    """Predator: a low growl with a rough, pulsing throat."""
    dur = 1.4 + 0.3 * k
    n = ns(dur)
    t = tl(n)
    f0 = r.uniform(68, 90) * (1 + 0.06 * smooth01(t / dur))
    v = formant_voice(r, n, f0, [(r.uniform(350, 480), 1.0, 0.4), (r.uniform(800, 1100), 0.6, 0.35),
                                 (2400, 0.12, 0.4)], jitter=0.05)
    rough = 1 + 0.6 * (0.5 + 0.5 * np.sin(TAU * r.uniform(18, 26) * t)) ** 2
    breathn = rms_norm(static_noise(r, dur, lambda f: bp(f, 1200, 1.0)))
    y = (v * rough + 0.3 * breathn) * note_env(n, 0.15, dur * 0.7, dur * 0.25)
    return creature_room(y, 900 + k, rt=0.6, wet=0.12)


def sfx_cr_hurt(r, k, big):
    dur = 0.5 if big else 0.3
    n = ns(dur)
    t = tl(n)
    if big:
        f0 = r.uniform(110, 150) * (1 + 0.4 * np.exp(-t / 0.08))
        y = formant_voice(r, n, f0, [(500, 1.0, 0.4), (1100, 0.6, 0.35)], jitter=0.06)
    else:
        f0 = r.uniform(900, 1400)
        y = chirp(r, f0 * 1.4, f0 * 0.8, dur, harm=0.4, vib=0.05, vib_rate=40)
    y = y * note_env(n, 0.005, dur * 0.4, dur * 0.55)
    return creature_room(y, 910 + k + (10 if big else 0), rt=0.4, wet=0.1)


def sfx_cr_small_hurt(r, k):
    return sfx_cr_hurt(r, k, False)


def sfx_cr_large_hurt(r, k):
    return sfx_cr_hurt(r, k, True)


def sfx_cr_death(r, k, big):
    dur = 1.4 if big else 0.7
    n = ns(dur)
    t = tl(n)
    if big:
        f0 = r.uniform(90, 120) * (1 - 0.45 * smooth01(t / dur))
        y = formant_voice(r, n, f0, [(450, 1.0, 0.4), (950, 0.5, 0.35)], jitter=0.05)
    else:
        f0 = r.uniform(900, 1300)
        y = chirp(r, f0, f0 * 0.45, dur, harm=0.4, vib=0.04, vib_rate=30)
    y = y * note_env(n, 0.01, dur * 0.5, dur * 0.5)
    return creature_room(y, 930 + (10 if big else 0), rt=0.6, wet=0.15)


def sfx_cr_small_death(r, k):
    return sfx_cr_death(r, k, False)


def sfx_cr_large_death(r, k):
    return sfx_cr_death(r, k, True)


# ----------------------------------------------------------------------------------------------------------------------
# Event table
# ----------------------------------------------------------------------------------------------------------------------
# event -> (file stem under sounds/sfx, builder(r, variant), level dB, seamless loop, subtitle or None, takes, range)
# range: attenuation distance in blocks for positional sounds (None = the default 16).
SFX5 = {
    # Stage 7: the helmet breathing (breath.inhale, .exhale, .inhale_heavy, .exhale_heavy, .gasp) was removed at
    # players' request. The events stay registered (ids are permanent) and point at one silent file (RETIRED5 below);
    # the client never plays them. Their builders above are kept only as a record of what Stage 5 shipped.
    # oxygen
    'oxygen.tank_depleted': ('oxygen/tank_depleted', sfx_tank_depleted, -3.0, False, 'Oxygen tank empty', 1, None),
    'oxygen.suit_pressurise': ('oxygen/suit_pressurise', sfx_suit_pressurise, -4.0, False, 'Suit pressurises', 1, None),
    'oxygen.reserve': ('oxygen/reserve', sfx_reserve, -3.0, False, 'Suit on reserve oxygen', 1, None),
    'oxygen.escape': ('oxygen/escape', sfx_oxygen_escape, -2.0, False, 'Air rushes out', 1, None),
    'oxygen.generator': ('oxygen/generator', sfx_oxygen_generator, -9.0, True, 'Oxygen generator bubbles', 1, None),
    # spacecraft
    'ship.engine_start': ('ship/engine_start', sfx_engine_start, -2.0, False, 'Engines start', 1, 32),
    'ship.engine_idle': ('ship/engine_idle', sfx_engine_idle, -6.0, True, 'Engines idle', 1, 32),
    'ship.thrust': ('ship/thrust', sfx_thrust, -3.0, True, 'Engines thrust', 1, 64),
    'ship.hover': ('ship/hover', sfx_hover, -4.0, True, 'Hover thrusters', 1, 48),
    'ship.landing_gear': ('ship/landing_gear', sfx_landing_gear, -3.0, False, 'Landing gear deploys', 1, 24),
    'ship.nav_beep': ('ship/nav_beep', sfx_nav_beep, -8.0, False, None, 3, None),
    'ship.shutdown': ('ship/shutdown', sfx_shutdown, -3.0, False, 'Engines shut down', 1, 32),
    'ship.fuel_warning': ('ship/fuel_warning', sfx_fuel_warning, -4.0, False, 'Low fuel alarm', 1, None),
    # vehicles
    'rover.wheels': ('vehicle/rover_wheels', sfx_rover_wheels, -6.0, True, None, 1, 24),
    'rover.suspension': ('vehicle/rover_suspension', sfx_rover_suspension, -6.0, False, None, 3, 16),
    'exosuit.joint': ('vehicle/exosuit_joint', sfx_exosuit_joint, -8.0, False, None, 3, 16),
    'submarine.water': ('vehicle/submarine_water', sfx_submarine_water, -6.0, True, None, 1, 16),
    # ambience
    'ambient.habitat': ('ambient/habitat', sfx_amb_habitat, -12.0, True, None, 1, None),
    'ambient.habitat_detail': ('ambient/habitat_detail', sfx_amb_habitat_detail, -12.0, False, None, 4, None),
    'ambient.suit': ('ambient/suit', sfx_amb_suit, -16.0, True, None, 1, None),
    'ambient.suit_detail': ('ambient/suit_detail', sfx_amb_suit_detail, -14.0, False, None, 3, None),
    'ambient.earth': ('ambient/earth', sfx_amb_earth, -12.0, True, None, 1, None),
    'ambient.earth_bird': ('ambient/earth_bird', sfx_amb_earth_bird, -12.0, False, None, 4, None),
    'ambient.metal_tick': ('ambient/metal_tick', sfx_amb_metal_tick, -12.0, False, None, 3, None),
    'ambient.rumble': ('ambient/rumble', sfx_amb_rumble, -8.0, False, 'Distant rumble', 2, None),
    'ambient.mars_wind': ('ambient/mars_wind', sfx_amb_mars_wind, -12.0, True, None, 1, None),
    'ambient.distant_mining': ('ambient/distant_mining', sfx_amb_distant_mining, -12.0, False, None, 2, None),
    'ambient.underwater': ('ambient/underwater', sfx_amb_underwater, -10.0, True, None, 1, None),
    'ambient.titan_wind': ('ambient/titan_wind', sfx_amb_titan_wind, -10.0, True, None, 1, None),
    'ambient.liquid': ('ambient/liquid', sfx_amb_liquid, -12.0, False, None, 3, None),
    'ambient.ice_crack': ('ambient/ice_crack', sfx_amb_ice_crack, -8.0, False, 'Ice cracks', 3, None),
    'ambient.viridia': ('ambient/viridia', sfx_amb_viridia, -11.0, True, None, 1, None),
    'ambient.surf': ('ambient/surf', sfx_amb_surf, -10.0, True, None, 1, None),
    'ambient.aetheris': ('ambient/aetheris', sfx_amb_aetheris, -12.0, True, None, 1, None),
    'ambient.vulkar': ('ambient/vulkar', sfx_amb_vulkar, -9.0, True, None, 1, None),
    'ambient.eruption': ('ambient/eruption', sfx_amb_eruption, -4.0, False, 'Distant eruption', 2, None),
    # creature kit
    'creature.small_fish.chirp': ('creature/small_fish_chirp', sfx_cr_fish_chirp, -6.0, False, 'Fish chirps', 3, 12),
    'creature.small_fish.bubbles': ('creature/small_fish_bubbles', sfx_cr_fish_bubbles, -8.0, False, 'Bubbles', 2, 10),
    'creature.vent_grazer.click': ('creature/vent_grazer_click', sfx_cr_vent_grazer_click, -6.0, False,
                                   'Grazer clicks', 3, 16),
    'creature.leviathan.call': ('creature/leviathan_call', sfx_cr_leviathan_call, -2.0, False,
                                'Something vast calls', 2, 160),
    'creature.forest_critter.chirp': ('creature/forest_critter_chirp', sfx_cr_forest_critter_chirp, -5.0, False,
                                      'Critter chirps', 3, 16),
    'creature.herd_beast.grunt': ('creature/herd_beast_grunt', sfx_cr_herd_grunt, -4.0, False, 'Herd beast grunts', 3,
                                  24),
    'creature.glider.whistle': ('creature/glider_whistle', sfx_cr_glider_whistle, -5.0, False, 'Glider whistles', 3,
                                40),
    'creature.crystal_chime.chime': ('creature/crystal_chime', sfx_cr_crystal_chime, -6.0, False, 'Crystals chime', 3,
                                     20),
    'creature.lava_beast.rumble': ('creature/lava_beast_rumble', sfx_cr_lava_beast_rumble, -3.0, False,
                                   'Lava beast rumbles', 2, 32),
    'creature.predator.hiss': ('creature/predator_hiss', sfx_cr_predator_hiss, -3.0, False, 'Predator hisses', 2, 24),
    'creature.predator.growl': ('creature/predator_growl', sfx_cr_predator_growl, -3.0, False, 'Predator growls', 2,
                                24),
    'creature.small.hurt': ('creature/small_hurt', sfx_cr_small_hurt, -4.0, False, 'Creature hurts', 2, 16),
    'creature.large.hurt': ('creature/large_hurt', sfx_cr_large_hurt, -3.0, False, 'Creature hurts', 2, 16),
    'creature.small.death': ('creature/small_death', sfx_cr_small_death, -4.0, False, 'Creature dies', 1, 16),
    'creature.large.death': ('creature/large_death', sfx_cr_large_death, -3.0, False, 'Creature dies', 1, 16),
}


# Retired events: registered for ever, never played (client veto: RetiredSounds), one tiny silent file for all.
RETIRED5 = ['breath.inhale', 'breath.exhale', 'breath.inhale_heavy', 'breath.exhale_heavy', 'breath.gasp']
SILENCE = 'retired/silence'


def write_silence():
    encode(np.zeros(ns(0.05)), os.path.join(SOUNDS, 'sfx', SILENCE + '.ogg'), ga.SFX_QUALITY)


def sfx_files(event):
    stem, _fn, _lv, _loop, _sub, count, _rng = SFX5[event]
    return [stem] if count == 1 else [f'{stem}_{k}' for k in range(1, count + 1)]


# ----------------------------------------------------------------------------------------------------------------------
# Jobs, sounds.json, subtitles, verification
# ----------------------------------------------------------------------------------------------------------------------
def music_module():
    import stage5_music  # noqa: E402 (imported lazily: the music module is large)
    return stage5_music


def build(job):
    kind, name = job
    t0 = time.time()
    if kind == 'sfx':
        event, stem = name
        _s, fn, level, loop, _sub, count, _rng = SFX5[event]
        k = int(stem.rsplit('_', 1)[1]) if count > 1 else 1
        x = master_sfx(fn(rng_for(stem), k), level, loop)
        encode(x, os.path.join(SOUNDS, 'sfx', stem + '.ogg'), ga.SFX_QUALITY)
        return stem, time.time() - t0
    mus = music_module()
    st, title = mus.MUSIC5[name]()
    x = master_music(st, fade_in=5.0, fade_out=10.0)
    encode(x, os.path.join(SOUNDS, 'music', name + '.ogg'), ga.MUSIC_QUALITY, title=title)
    return name, time.time() - t0


def write_sounds_json():
    """Adds/replaces the Stage 5 events, keeping every other event (and its order) as it is."""
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path) as fh:
        data = json.load(fh)
    for event, (stem, _fn, _lv, _loop, sub, count, rng) in SFX5.items():
        sounds = []
        for f in sfx_files(event):
            s = {'name': f'starhaven:sfx/{f}'}
            if rng:
                s['attenuation_distance'] = rng
            sounds.append(s)
        spec = {'sounds': sounds}
        if sub:
            spec = {'subtitle': f'subtitles.starhaven.{event}', 'sounds': sounds}
        data[event] = spec
    for event in RETIRED5:
        data[event] = {'sounds': [{'name': f'starhaven:sfx/{SILENCE}'}]}
    mus = music_module()
    for event, tracks in mus.MUSIC_EVENTS5.items():
        data[event] = {'sounds': [{'name': f'starhaven:music/{t}', 'stream': True} for t in tracks]}
    for track in mus.all_tracks():
        data[f'music.track.{track}'] = {'sounds': [{'name': f'starhaven:music/{track}', 'stream': True}]}
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def write_java_tracks():
    """The client's music director needs each track's length (it cannot ask a stream): written from the files."""
    mus = music_module()
    rows = []
    for t in mus.all_tracks():
        _c, _ch, _sr, d = ga.probe(os.path.join(SOUNDS, 'music', t + '.ogg'))
        rows.append(f'        Map.entry("{t}", {d:.1f}f)')
    path = os.path.join(ROOT, 'src/main/java/com/starhaven/client/audio/MusicTracks.java')
    with open(path, 'w') as fh:
        fh.write('package com.starhaven.client.audio;\n\nimport java.util.Map;\n\n'
                 '/** Generated by tools/audio/generate_audio_stage5.py: every music track and its length in seconds. */\n'
                 'public final class MusicTracks {\n\n'
                 '    public static final Map<String, Float> SECONDS = Map.ofEntries(\n' + ',\n'.join(rows) + ');\n\n'
                 '    private MusicTracks() {}\n\n'
                 '    public static float seconds(String track) {\n'
                 '        return SECONDS.getOrDefault(track, 150f);\n    }\n}\n')


def write_subtitles():
    os.makedirs(os.path.dirname(SUBTITLES_JSON), exist_ok=True)
    data = {f'subtitles.starhaven.{event}': v[4] for event, v in SFX5.items() if v[4]}
    with open(SUBTITLES_JSON, 'w') as fh:
        json.dump(data, fh, indent=2, ensure_ascii=False)
        fh.write('\n')


def verify():
    ok = ga.verify()
    mus = music_module()
    with open(os.path.join(ASSETS, 'sounds.json')) as fh:
        events = json.load(fh)
    wanted = list(SFX5) + RETIRED5 + list(mus.MUSIC_EVENTS5) + [f'music.track.{t}' for t in mus.all_tracks()]
    missing = [e for e in wanted if e not in events]
    if missing:
        print('MISSING EVENTS', missing)
        ok = False
    for event in SFX5:
        for f in sfx_files(event):
            if not os.path.isfile(os.path.join(SOUNDS, 'sfx', f + '.ogg')):
                print('MISSING FILE', f)
                ok = False
    for event in RETIRED5:
        names = [s['name'] for s in events.get(event, {}).get('sounds', [])]
        if names != [f'starhaven:sfx/{SILENCE}'] or 'subtitle' in events.get(event, {}):
            print('RETIRED EVENT NOT SILENT', event, names)
            ok = False
    with open(SUBTITLES_JSON) as fh:
        subs = json.load(fh)
    lang = json.load(open(os.path.join(ASSETS, 'lang', 'en_us.json')))
    for event, v in SFX5.items():
        key = f'subtitles.starhaven.{event}'
        if v[4] and (not subs.get(key) or key not in lang):
            print(f'MISSING SUBTITLE {key} (docs json or lang)')
            ok = False
    # Java registry: every Stage 5 event must be registered in ModSounds
    java = open(os.path.join(ROOT, 'src/main/java/com/starhaven/registry/ModSounds.java')).read()
    unreg = [e for e in wanted if f'"{e}"' not in java and not e.startswith('music.track.')]
    tracks_reg = 'music.track.' in java
    if unreg or not tracks_reg:
        print('NOT REGISTERED IN ModSounds', unreg, '' if tracks_reg else '(music.track.* loop missing)')
        ok = False
    print('\nStage 5 spectra: centroid (Hz), energy share per band, stereo width (side/mid dB), L/R correlation, '
          'level movement (max-min of 10 s RMS windows, dB)')
    print(f"{'file':40s} {'dur(s)':>7s} {'centr':>6s} {'<150':>5s} {'-1k':>5s} {'-4k':>5s} {'>4k':>5s} {'width':>6s} "
          f"{'corr':>5s} {'move':>5s}")
    rels = [f'sfx/{f}.ogg' for e in SFX5 for f in sfx_files(e)] + [f'music/{t}.ogg' for t in mus.MUSIC5]
    for rel in rels:
        if not os.path.isfile(os.path.join(SOUNDS, rel)):
            continue
        dur, c, b, w, cr, mv = s4.profile(os.path.join(SOUNDS, rel))
        extra = f'{w:6.1f} {cr:5.2f} {mv:5.1f}' if w is not None else ''
        print(f'{rel:40s} {dur:7.2f} {c:6.0f} {b[0]:5.1f} {b[1]:5.1f} {b[2]:5.1f} {b[3]:5.1f} {extra}')
    loops = [f'sfx/{SFX5[e][0]}.ogg' for e in SFX5 if SFX5[e][3]]
    print('\nloop seams (decoded): jump = |x[0]-x[-1]| / p99.9 interior step; HF = 2nd-difference energy of the 10 ms '
          'around the seam / median (max) 10 ms window; spec = end->start spectral distance / p99 adjacent distance')
    print(f"{'file':40s} {'samples':>8s} {'dur(s)':>7s} {'jump':>6s} {'HF/med':>7s} {'HF/max':>7s} {'HF pct':>7s} "
          f"{'spec':>6s}")
    for rel in loops:
        if not os.path.isfile(os.path.join(SOUNDS, rel)):
            continue
        n, jump, hm, hx, pct, sd = s3.seam_report(os.path.join(SOUNDS, rel))
        flag = '' if (jump < 1.0 and hx < 1.0 and sd < 1.0) else '  SEAM?'
        ok &= not flag
        print(f'{rel:40s} {n:8d} {n / SR:7.3f} {jump:6.2f} {hm:7.2f} {hx:7.2f} {pct:6.0f}% {sd:6.2f}{flag}')
    total = 0.0
    print('\nmusic (all stages):')
    for t in mus.all_tracks():
        _c, _ch, _sr, d = ga.probe(os.path.join(SOUNDS, 'music', t + '.ogg'))
        total += d
    print(f'  {len(mus.all_tracks())} tracks, {total:.0f} s = {total / 60:.1f} min')
    size = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(SOUNDS) for f in fs)
    print(f'  sounds folder {size / 1024 / 1024:.1f} MB; {len(events)} events in sounds.json')
    print('STAGE 5 VERIFY OK' if ok else 'STAGE 5 VERIFY FAILED')
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--only', help="'sfx', 'music' or one file stem (e.g. inhale, canopy)")
    ap.add_argument('--verify', action='store_true', help='only verify existing files')
    ap.add_argument('--jobs', type=int, default=min(4, os.cpu_count() or 1))
    a = ap.parse_args()
    if not a.verify:
        mus = music_module()
        jobs = [('music', n) for n in mus.MUSIC5] + [('sfx', (e, f)) for e in SFX5 for f in sfx_files(e)]
        if a.only == 'sfx':
            jobs = [j for j in jobs if j[0] == 'sfx']
        elif a.only == 'music':
            jobs = [j for j in jobs if j[0] == 'music']
        elif a.only:
            jobs = [j for j in jobs if (j[1] if j[0] == 'music' else j[1][1].split('/')[-1]).startswith(a.only)]
            if not jobs:
                sys.exit(f'unknown sound {a.only}')
        with Pool(a.jobs) as pool:
            for name, secs in pool.imap_unordered(build, jobs):
                print(f'  wrote {name} ({secs:.1f} s)', flush=True)
        write_silence()
        write_sounds_json()
        write_subtitles()
        write_java_tracks()
    sys.exit(0 if verify() else 1)


if __name__ == '__main__':
    main()
