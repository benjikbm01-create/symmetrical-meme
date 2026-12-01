#!/usr/bin/env python3
"""Starhaven Stage 6 audio: the Odyssey flagship's soundscape (engine, rooms, doors, hangar, docking, navigation
computer, announcements), the interstellar drive (spool-up, engage, running, disengage, arrival), ambience for the nine
worlds of Elysian, Obsidian and Nyx and the deep-space sites (derelicts, nebula, black hole), and ten new music tracks
(stage6_music.py).

Run:   python3 tools/audio/generate_audio_stage6.py              # everything (+ verification)
       python3 tools/audio/generate_audio_stage6.py --only sfx   # or: music, or one file stem (reactor, odyssey, ...)
       python3 tools/audio/generate_audio_stage6.py --verify     # only re-check the files already written
       python3 tools/audio/generate_audio_stage6.py --jobs 2     # worker processes (default 2: other builds share
                                                                 # the machine; music needs ~1.5 GB per job)

Same rules and quality bar as the earlier stages (generate_audio.py ... generate_audio_stage5.py): every sound is
synthesised here from oscillators, filtered noise, envelopes and synthetic reverbs in numpy (no samples, recordings or
downloads), every random choice is seeded from the file's name, ffmpeg runs bit-exact, effects are mono 44.1 kHz Vorbis
q4 at an "active" RMS of -17 dBFS plus a per-sound offset, music is stereo q1.5 at -20 dBFS.

Loops are exact circular signals: every partial completes whole cycles in the loop (`cyc`), noise is periodic
(random-phase spectra), time-varying filters wrap (`tv_noise_circ`), modulations are periodic (`slow_circ`) and the
reverb tail folds back into the start (`circ_reverb`). The verification decodes each loop and checks its seam.

Files go to sounds/sfx/<folder>/<stem>[_k].ogg and sounds/music/<track>.ogg; events are merged into sounds.json
(every other event is kept as it is), MusicTracks.java is rewritten with every track's length, subtitles are merged
into lang/en_us.json (and docs/audio/stage6_subtitles.json).
"""
import argparse
import json
import os
import subprocess
import sys
import time
from multiprocessing import Pool

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import generate_audio as ga  # noqa: E402
import generate_audio_stage3 as s3  # noqa: E402
import generate_audio_stage4 as s4  # noqa: E402
import generate_audio_stage5 as s5  # noqa: E402
from generate_audio import (SR, TAU, ns, tl, rng_for, smooth01, m2f, phase_of, place, peak_norm, rms_norm,  # noqa
                            raised_fade, note_env, lp, hp, bp, fft_filter, static_noise, circular_noise, reverb,
                            metal_hit, thud, click, beep, bell, BELL_SOFT, BELL_GLASS, PANEL_MODES, LATCH_MODES,
                            BIG_MODES, master_sfx, master_music, encode, decode)
from generate_audio_stage3 import place_circ, circ_reverb, grain, servo  # noqa: E402
from generate_audio_stage4 import bubble, slow_noise, thunder, ICE_MODES, BELL_CRYSTAL  # noqa: E402
from generate_audio_stage5 import bed, tv_noise_circ, fade_tail, tone, chirp  # noqa: E402
import numpy as np  # noqa: E402

ASSETS, SOUNDS, ROOT = ga.ASSETS, ga.SOUNDS, ga.ROOT
SUBTITLES_JSON = os.path.join(ROOT, 'docs', 'audio', 'stage6_subtitles.json')
LANG = os.path.join(ASSETS, 'lang', 'en_us.json')


# ----------------------------------------------------------------------------------------------------------------------
# Loop helpers
# ----------------------------------------------------------------------------------------------------------------------
def cyc(f, T):
    """The nearest frequency that completes whole cycles in a T-second loop."""
    return max(1, round(f * T)) / T


def slow_circ(r, n, fc):
    """Zero-mean, unit-RMS periodic random curve with nothing above about fc Hz."""
    return circular_noise(r, n, lambda f: lp(f, fc, 2) * hp(f, 0.05, 1))


def partials(t, T, f0, amps, ph=None, detune=0.0):
    """A harmonic tone of whole-cycle partials (amps[k] for harmonic k + 1)."""
    y = np.zeros(len(t))
    for k, a in enumerate(amps):
        f = cyc(f0 * (k + 1) * (1 + detune), T)
        y += a * np.sin(TAU * f * t + (0 if ph is None else ph[k % len(ph)]))
    return y


def scatter_circ(r, n, T, count, make, amp=(0.3, 1.0)):
    buf = np.zeros(n)
    for _ in range(count):
        place_circ(buf, make(), r.uniform(0, T), r.uniform(*amp))
    return buf


def quiet_seam(x):
    """Rotate an exact loop so that it starts where it is quietest (smallest energy in a 10 ms window, sample and
    slope near zero there): still the same loop, but the codec's small edge errors land where they cannot be heard."""
    w = ns(0.01)
    e = np.convolve(np.concatenate([x[-w:], x, x[:w]]) ** 2, np.ones(2 * w + 1), mode='valid')[:len(x)]
    i = int(np.argmin(e + 1e3 * np.abs(x) * np.sqrt(e.mean())))
    return np.roll(x, -i)


def hf_air(r, n, level=0.04):
    """A faint, real high air hiss (keeps the encoder's upper bands alive across the loop seam)."""
    return level * circular_noise(r, n, lambda f: bp(f, 5000, 1.2))


# ----------------------------------------------------------------------------------------------------------------------
# The Odyssey: room loops
# ----------------------------------------------------------------------------------------------------------------------
def sfx_engine_deep(r, k):
    """Exact 10 s loop: the flagship's main drive heard through the hull, everywhere aboard: a very deep harmonic
    drone whose two voices beat slowly against each other, a slow throb, a dark structural rumble and the faint
    resonance of the decks."""
    T = 10.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 8)
    drone = partials(t, T, 31.0, [1.0, 0.55, 0.35, 0.2, 0.12, 0.06], ph=p)
    drone += 0.8 * partials(t, T, 31.3, [1.0, 0.5, 0.3, 0.15], ph=p[::-1])          # 0.3 Hz beat: 3 per loop
    throb = 0.75 + 0.25 * np.sin(TAU * 0.5 * t + p[0])
    rumble = circular_noise(r, n, lambda f: lp(f, 110, 2) * hp(f, 18, 2)) * (1 + 0.25 * slow_circ(r, n, 0.6))
    deck = circular_noise(r, n, lambda f: bp(f, 175, 0.35) + 0.5 * bp(f, 410, 0.3))
    y = 0.6 * rms_norm(drone) * throb + 0.7 * rumble + 0.3 * deck + hf_air(r, n, 0.03)
    return circ_reverb(y, 1.6, 0.2, seed=6001, lp0=2500, lp1=500)


def sfx_reactor(r, k):
    """Exact 8 s loop: engineering, beside the reactor: a heavy transformer hum (odd harmonics), the coolant rushing
    through the loop, a pulsing magnetic whine and the deep bass of the core. Loud and present."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 10)
    hum = partials(t, T, 55.0, [1.0, 0.25, 0.7, 0.12, 0.45, 0.08, 0.25, 0.05, 0.12], ph=p)
    pulse = 0.8 + 0.2 * np.sin(TAU * cyc(1.25, T) * t + p[1]) ** 2
    core = 0.6 * np.sin(TAU * cyc(27.5, T) * t) * (0.8 + 0.2 * np.sin(TAU * cyc(0.25, T) * t))
    wob = 1 + 0.004 * np.sin(TAU * cyc(0.5, T) * t + p[2])
    whine = 0.08 * np.sin(phase_of(cyc(2200, T) * wob, n, p[3])) * (0.6 + 0.4 * np.sin(TAU * cyc(1.25, T) * t)) ** 2
    whine += 0.04 * np.sin(TAU * cyc(3300, T) * t + p[4])
    coolant = circular_noise(r, n, lambda f: bp(f, 650, 0.9) + 0.4 * bp(f, 1800, 0.6)) * (1 + 0.2 * slow_circ(r, n, 3))
    y = 0.55 * rms_norm(hum) * pulse + 0.5 * core + whine + 0.35 * coolant + hf_air(r, n, 0.04)
    return circ_reverb(y, 0.9, 0.22, seed=6002, lp0=5000, lp1=1200)


def sfx_ventilation(r, k):
    """Exact 8 s loop: corridors: air moving through ducts, a fan's blade tone, a duct resonance; slow gentle
    changes in the flow so it never sounds frozen."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 4)

    def flow(tc, f):
        g = 0.8 + 0.12 * np.sin(TAU * tc / T + p[0]) + 0.08 * np.sin(TAU * 3 * tc / T + p[1])
        return g * (lp(f, 1700, 2) * hp(f, 70, 1) * (1 + 0.8 * bp(f, 520, 0.6) + 0.5 * bp(f, 320, 0.15)))
    air = tv_noise_circ(r, n, flow)
    blade = partials(t, T, 96.0, [1.0, 0.3, 0.12], ph=p) * (0.85 + 0.15 * np.sin(TAU * t / T + p[2]))
    y = air + 0.07 * blade + hf_air(r, n, 0.02)
    return circ_reverb(y, 0.7, 0.18, seed=6003, lp0=4000, lp1=1000)


def sfx_life_support(r, k):
    """Exact 8 s loop: life support: the scrubbers bubbling, a pump cycling every two seconds (a soft thump and a
    hiss of gas), a compressor's hum."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 4)
    bub = scatter_circ(r, n, T, 70, lambda: bubble(r, np.exp(r.uniform(np.log(250), np.log(900))),
                                                    r.uniform(0.015, 0.05)), (0.2, 1.0))
    pump = np.zeros(n)
    for j in range(4):
        place_circ(pump, thud(r, 85, 52, tau=0.1, noise_amt=0.35, noise_lp=400), j * 2.0, 0.8)
        hs = rms_norm(static_noise(r, 0.9, lambda f: bp(f, 3200, 0.8) + 0.3 * bp(f, 900, 0.8)))
        place_circ(pump, 0.25 * hs * note_env(len(hs), 0.08, 0.35, 0.45), j * 2.0 + 0.35)
    comp = partials(t, T, 100.0, [1.0, 0.5, 0.3, 0.12], ph=p)
    y = 0.6 * rms_norm(bub) + 0.6 * pump + 0.12 * rms_norm(comp) + hf_air(r, n, 0.04)
    y = fft_filter(y, lambda f: lp(f, 6000, 1), circular=True)
    return circ_reverb(y, 0.8, 0.22, seed=6004, lp0=4000, lp1=1000)


def sfx_hangar_field(r, k):
    """Exact 8 s loop: the hangar: the bay field holding the air in (a deep electric hum, a high shimmering field
    tone that wavers, a fine crackle) in a big metal hall."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 6)
    hum = partials(t, T, 40.0, [1.0, 0.6, 0.35, 0.18, 0.1], ph=p)
    field = np.zeros(n)
    for j, (f, a) in enumerate([(3100, 1.0), (4650, 0.6), (6200, 0.25)]):
        am = 0.55 + 0.45 * np.sin(TAU * cyc(6.0 + j, T) * t + p[j]) * np.sin(TAU * cyc(0.375, T) * t + p[j + 3])
        field += a * np.sin(TAU * cyc(f, T) * t) * am
    crackle = scatter_circ(r, n, T, 120, lambda: grain(r, r.uniform(2500, 7000), r.uniform(0.002, 0.006), 1.2),
                           (0.1, 0.6))
    hall = circular_noise(r, n, lambda f: bp(f, 250, 1.0))
    y = 0.55 * rms_norm(hum) + 0.05 * field + 0.12 * rms_norm(crackle) + 0.2 * hall
    return circ_reverb(y, 2.6, 0.35, seed=6005, lp0=5000, lp1=900)


def sfx_bridge(r, k):
    """Exact 8 s loop: the bridge: quiet computer room tone (fans, a faint high electronics whine) and the soft
    chatter of the consoles: little seeded beep patterns, very low."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    fans = circular_noise(r, n, lambda f: bp(f, 900, 1.4) * lp(f, 4000, 2))
    whine = 0.012 * np.sin(TAU * cyc(8820, T) * t) + 0.01 * np.sin(TAU * cyc(15600 / 2, T) * t)
    chatter = np.zeros(n)
    notes = [1318.5, 1568.0, 1760.0, 2093.0, 2349.3]
    tt = 0.2
    while tt < T - 0.1:
        for j in range(int(r.integers(1, 4))):
            place_circ(chatter, beep(r, notes[int(r.integers(len(notes)))], 0.035, harm=(1.0, 0.05), attack=0.004,
                                     release=0.03), tt + 0.07 * j, r.uniform(0.3, 1.0))
        tt += r.uniform(0.6, 1.6)
    y = 0.5 * fans + whine + 0.08 * chatter + hf_air(r, n, 0.03)
    return circ_reverb(y, 0.5, 0.15, seed=6006, lp0=6000, lp1=1500)


def sfx_room_tone(r, k):
    """Exact 8 s loop: crew quarters and the commons: almost silence: soft warm air, the faintest mains hum."""
    T = 8.0
    n = ns(T)
    t = tl(n)
    air = circular_noise(r, n, lambda f: lp(f, 700, 1) * hp(f, 45, 1) * (1 + 0.4 * bp(f, 240, 0.8)))
    hum = 0.05 * partials(t, T, 60.0, [1.0, 0.4, 0.1])
    y = air * (0.9 + 0.1 * slow_circ(r, n, 0.5)) + hum + hf_air(r, n, 0.02)
    return circ_reverb(y, 0.45, 0.15, seed=6007, lp0=4000, lp1=1200)


# ----------------------------------------------------------------------------------------------------------------------
# The Odyssey: one-shots
# ----------------------------------------------------------------------------------------------------------------------
def sfx_vibration(r, k):
    """Mechanical vibrations (three takes): a panel buzzing as the drive passes through a resonance, a deep
    structural groan of the frame, a run of knocks along a pipe."""
    if k == 1:
        dur = 2.2
        n = ns(dur)
        tt = tl(n)
        y = np.zeros(n)
        rate = 23.0
        for j in range(int(dur * rate)):
            place(y, metal_hit(r, PANEL_MODES, scale=r.uniform(1.4, 1.6), tau_scale=0.12), j / rate + r.uniform(0, 0.004),
                  r.uniform(0.6, 1.0))
        y *= np.maximum(np.sin(np.pi * np.clip(tt / dur, 0, 1)) ** 1.5, 0.35 * np.exp(-tt / 0.15))
        y += 0.4 * np.sin(TAU * 46 * tt) * np.sin(np.pi * np.clip(tt / dur, 0, 1)) ** 2
    elif k == 2:
        dur = 3.0
        n = ns(dur)
        tt = tl(n)
        f = 70 * (1 + 0.12 * smooth01(tt / dur)) * (1 + 0.01 * slow_noise(r, n, 4))
        ph = phase_of(f, n)
        y = sum(a * np.sin(h * ph * r.uniform(0.995, 1.005)) for h, a in [(1, 1.0), (2.03, 0.5), (3.1, 0.3), (4.2, 0.15)])
        y = y * note_env(n, 0.6, 1.6, 1.2)
        y += 0.3 * rms_norm(static_noise(r, dur, lambda F: bp(F, 300, 0.8))) * note_env(n, 0.5, 1.5, 1.0)
        place(y, 0.6 * metal_hit(r, LATCH_MODES, scale=0.6, tau_scale=0.5), 0.0)       # the knock that starts it
    else:
        y = np.zeros(ns(1.8))
        tt = 0.0
        for j in range(int(r.integers(4, 7))):
            place(y, r.uniform(0.4, 1.0) * metal_hit(r, LATCH_MODES, scale=r.uniform(0.9, 1.3), tau_scale=0.35), tt)
            tt += r.uniform(0.12, 0.3)
    y = fft_filter(y, lambda f: lp(f, 3500, 1))
    return reverb(y, 1.2, 0.3, seed=6010 + k, lp0=3500, lp1=800)


def slide(r, dur, f0, f1):
    """A door panel running in its track: a motor tone gliding between f0 and f1, with track rumble."""
    n = ns(dur)
    t = tl(n)
    f = f0 + (f1 - f0) * smooth01(t / dur)
    ph = phase_of(f, n)
    y = np.sin(ph) + 0.4 * np.sin(2 * ph) + 0.15 * np.sin(8 * ph)
    y += 0.8 * rms_norm(static_noise(r, dur, lambda F: bp(F, 380, 0.9) + 0.3 * bp(F, 1800, 0.6)))
    return y * np.sin(np.pi * np.clip(t / dur, 0, 1)) ** 0.7


def sfx_door_open(r, k):
    """A pressure door opens: the seal releases (a click and a short hiss), the panel slides fast and stops with a
    soft thump."""
    y = np.zeros(ns(1.5))
    place(y, 0.6 * click(r, 0.7), 0.0)
    hs = rms_norm(static_noise(r, 0.35, lambda f: bp(f, 4200, 0.8) + 0.4 * bp(f, 1500, 0.6)))
    place(y, 0.45 * hs * note_env(len(hs), 0.005, 0.08, 0.25), 0.02)
    place(y, 0.5 * slide(r, 0.6, 140, 210), 0.12)
    place(y, 0.7 * thud(r, 110, 70, tau=0.06, noise_amt=0.5, noise_lp=900), 0.72)
    place(y, 0.25 * metal_hit(r, PANEL_MODES, scale=1.2, tau_scale=0.3), 0.72)
    return reverb(y, 0.6, 0.18, seed=6020, lp0=6000, lp1=1500)


def sfx_door_close(r, k):
    """A pressure door closes: the panel slides, meets its frame with a firm thump, the seal inflates (a short rising
    hiss) and latches."""
    y = np.zeros(ns(1.6))
    place(y, 0.5 * slide(r, 0.6, 200, 130), 0.0)
    place(y, 0.9 * thud(r, 95, 55, tau=0.07, noise_amt=0.6, noise_lp=700), 0.6)
    place(y, 0.35 * metal_hit(r, LATCH_MODES, scale=1.1, tau_scale=0.3), 0.6)
    hs = rms_norm(static_noise(r, 0.4, lambda f: bp(f, 3000, 0.7)))
    place(y, 0.3 * hs * np.linspace(0.3, 1, len(hs)) * note_env(len(hs), 0.05, 0.25, 0.1), 0.68)
    place(y, 0.5 * click(r, 0.8), 1.1)
    return reverb(y, 0.6, 0.18, seed=6021, lp0=6000, lp1=1500)


def sfx_hangar_mechanism(r, k):
    """The hangar bay cycles: heavy motors wind up, the bay field charges with a rising electric whine, big locking
    bolts run home (a ratchet of clanks) and a final deep clank rings through the hall."""
    dur = 5.2
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    f = 38 + 30 * smooth01(t / 2.0) - 10 * smooth01((t - 3.6) / 1.2)
    ph = phase_of(f, n)
    motor = (np.sin(ph) + 0.6 * np.sin(2 * ph) + 0.3 * np.sin(3 * ph) + 0.15 * np.sin(8 * ph)) * note_env(n, 0.6, 3.6, 1.0)
    y += 0.6 * motor
    fw = 600 + 1400 * smooth01((t - 0.5) / 2.8)
    whine = np.sin(phase_of(fw, n)) * smooth01((t - 0.5) / 1.5) * (1 - smooth01((t - 3.4) / 0.8))
    y += 0.12 * whine
    for j in range(6):
        place(y, (0.35 + 0.08 * j) * metal_hit(r, LATCH_MODES, scale=0.8 + 0.03 * j, tau_scale=0.4), 2.2 + 0.18 * j)
    place(y, 1.0 * metal_hit(r, BIG_MODES, scale=0.6, tau_scale=1.3), 3.5)
    place(y, 0.5 * metal_hit(r, LATCH_MODES, scale=0.7, tau_scale=0.4), 0.0)          # the bay's main relay
    place(y, 0.6 * click(r, 0.6), 0.0)
    place(y, 0.8 * thud(r, 70, 40, tau=0.25, noise_amt=0.6, noise_lp=300), 3.5)
    return reverb(y, 2.8, 0.35, seed=6022, lp0=4000, lp1=700)


def sfx_docking_clamps(r, k):
    """Docking clamps close on a craft in the bay: a hydraulic push, three heavy clamps lock in sequence (the last
    the biggest), a hiss as the pressure lets off."""
    y = np.zeros(ns(3.2))
    hs = rms_norm(static_noise(r, 0.7, lambda f: bp(f, 1200, 1.0) + 0.5 * bp(f, 300, 0.8)))
    place(y, 0.35 * hs * note_env(len(hs), 0.2, 0.4, 0.1), 0.0)
    for j, (tt, g, sc) in enumerate([(0.55, 0.7, 1.0), (0.85, 0.75, 0.95), (1.2, 1.0, 0.85)]):
        place(y, g * metal_hit(r, BIG_MODES, scale=sc, tau_scale=0.7), tt)
        place(y, g * 0.7 * thud(r, 90, 50, tau=0.09, noise_amt=0.5, noise_lp=600), tt)
    hs2 = rms_norm(static_noise(r, 1.2, lambda f: bp(f, 4500, 0.9)))
    place(y, 0.3 * hs2 * note_env(len(hs2), 0.01, 0.3, 0.8), 1.5)
    return reverb(y, 2.2, 0.3, seed=6023, lp0=5000, lp1=800)


def sfx_docking(r, k):
    """Docking complete: a soft contact bump, the seal makes (a hiss that settles as the pressure equalises), then a
    calm two-note confirmation from the ship."""
    y = np.zeros(ns(3.6))
    place(y, 0.8 * thud(r, 75, 45, tau=0.18, noise_amt=0.4, noise_lp=300), 0.0)
    place(y, 0.3 * metal_hit(r, PANEL_MODES, scale=0.9, tau_scale=0.6), 0.02)
    hs = rms_norm(static_noise(r, 1.4, lambda f: bp(f, 2600, 0.9) + 0.3 * bp(f, 700, 0.7)))
    place(y, 0.35 * hs * note_env(len(hs), 0.05, 0.4, 0.9) * np.linspace(1, 0.4, len(hs)), 0.25)
    place(y, 0.45 * bell(r, m2f(76), 0.7, BELL_SOFT, length=1.6), 1.85)
    place(y, 0.45 * bell(r, m2f(83), 0.9, BELL_SOFT, length=1.7), 2.15)
    return reverb(y, 1.0, 0.25, seed=6024, lp0=6000, lp1=1500)


NAV_NOTES = [m2f(m) for m in (79, 81, 84, 86, 88, 91)]     # G5 A5 C6 D6 E6 G6: the ship's computer voice


def sfx_nav_beep(r, k):
    """Navigation computer (four takes): short patterns of soft sine beeps in the ship's own five-note palette:
    acknowledge, compute, plot, query."""
    pats = {1: [(0, 2), (0.09, 4)], 2: [(0, 1), (0.07, 2), (0.14, 3), (0.21, 5)], 3: [(0, 4), (0.12, 4), (0.24, 2)],
            4: [(0, 3), (0.1, 1), (0.25, 4)]}
    y = np.zeros(ns(0.9))
    for tt, i in pats[k]:
        place(y, beep(r, NAV_NOTES[i], 0.055, harm=(1.0, 0.08, 0.02), attack=0.004, release=0.05), tt)
    return reverb(y, 0.4, 0.15, seed=6030 + k, lp0=8000, lp1=2500)


def chime(r, notes, gap, decay=1.1):
    y = np.zeros(ns(gap * len(notes) + decay * 3.2))
    for j, m in enumerate(notes):
        s = bell(r, m2f(m), decay, [(1.0, 1.0, 1.0), (2.0, 0.18, 0.5), (3.0, 0.05, 0.3), (4.0, 0.12, 0.25)],
                 length=decay * 3)
        s += 0.4 * bell(r, m2f(m - 12), decay * 0.8, BELL_SOFT, length=decay * 3)
        place(y, s, gap * j)
    return y


def sfx_announce(r, k):
    """Ship's announcement chime (before the ship speaks to everyone aboard): three warm rising tones, G - C - E."""
    return reverb(chime(r, [67, 72, 76], 0.32), 1.6, 0.3, seed=6040, lp0=7000, lp1=1500)


def sfx_announce_done(r, k):
    """End of an announcement / a task completed: two falling tones, E - C."""
    return reverb(chime(r, [76, 72], 0.34), 1.6, 0.3, seed=6041, lp0=7000, lp1=1500)


def sfx_life_support_detail(r, k):
    """Life-support equipment (three takes): a valve clunks over with a gasp of gas, a filter purges with a burst
    of air, a pump starts its cycle."""
    if k == 1:
        y = np.zeros(ns(1.4))
        place(y, 0.8 * metal_hit(r, LATCH_MODES, scale=0.7, tau_scale=0.4), 0.0)
        hs = rms_norm(static_noise(r, 0.6, lambda f: bp(f, 2200, 0.9)))
        place(y, 0.4 * hs * note_env(len(hs), 0.01, 0.15, 0.4), 0.05)
    elif k == 2:
        y = np.zeros(ns(1.8))
        hs = rms_norm(static_noise(r, 1.2, lambda f: bp(f, 1400, 1.2) + 0.5 * bp(f, 5000, 0.7)))
        place(y, 0.8 * hs * note_env(len(hs), 0.02, 0.25, 0.9), 0.05)
        place(y, 0.4 * click(r, 0.6), 0.0)
    else:
        y = np.zeros(ns(2.4))
        n = ns(1.9)
        tt = tl(n)
        f = 50 + 40 * smooth01(tt / 0.6)
        ph = phase_of(f, n)
        place(y, 0.5 * (np.sin(ph) + 0.5 * np.sin(2 * ph) + 0.2 * np.sin(5 * ph)) * note_env(n, 0.15, 1.3, 0.5), 0.0)
        for j in range(3):
            place(y, 0.6 * thud(r, 90, 55, tau=0.08, noise_amt=0.3), 0.3 + 0.5 * j)
    y = fft_filter(y, lambda f: lp(f, 5000, 1))
    return reverb(y, 0.9, 0.25, seed=6050 + k, lp0=4000, lp1=1000)


# ----------------------------------------------------------------------------------------------------------------------
# The interstellar drive
# ----------------------------------------------------------------------------------------------------------------------
def sfx_drive_spool_up(r, k):
    """The interstellar drive spools up (7 s): a deep throb that quickens, a harmonic whine climbing through two
    octaves, a swelling rush of energy; it ends at the top, ready to engage."""
    dur = 7.0
    n = ns(dur)
    t = tl(n)
    x = t / dur
    rate = 1.5 + 9.0 * x ** 1.6
    throb = 0.5 + 0.5 * np.sin(phase_of(rate, n)) ** 2
    fl = 36 * 2 ** (0.6 * x)
    low = np.sin(phase_of(fl, n)) + 0.5 * np.sin(phase_of(2 * fl, n))
    fw = 180 * 2 ** (2.2 * x ** 1.3)
    ph = phase_of(fw, n)
    whine = np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.25 * np.sin(3 * ph) + 0.1 * np.sin(5 * ph)
    rush = rms_norm(ga.shaped_noise(r, dur, lambda tc, f: bp(f, 400 * 2 ** (3 * np.clip(tc / dur, 0, 1)), 0.9)))
    env = smooth01(x / 0.15) * (0.35 + 0.65 * x ** 1.5)
    y = (0.7 * low * throb + 0.35 * whine * smooth01((x - 0.05) / 0.3) + 0.3 * rush * x ** 2) * env
    y *= raised_fade(n, 0, ns(0.08))
    place(y, 0.35 * metal_hit(r, LATCH_MODES, scale=0.8, tau_scale=0.4), 0.0)          # the drive's contactor closes
    place(y, 0.3 * thud(r, 80, 45, tau=0.12, noise_amt=0.3), 0.0)
    return reverb(y, 1.8, 0.25, seed=6060, lp0=5000, lp1=900)


def sfx_drive_engage(r, k):
    """The drive engages (the jump): a reverse swell sucks in, then a deep concussive boom with a bright tonal
    flash falling away, and a long rolling rumble as space folds."""
    dur = 6.0
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    pre = 0.7
    sw = rms_norm(static_noise(r, pre, lambda f: bp(f, 1500, 1.5)))
    m = len(sw)
    sw *= 0.12 + 0.88 * (tl(m) / pre) ** 3
    place(y, 0.6 * sw, 0.0)
    place(y, 1.2 * thud(r, 70, 26, glide=0.15, tau=0.7, noise_amt=0.8, noise_lp=250), pre)
    nn = ns(3.5)
    tt = tl(nn)
    ff = 1100 * np.exp(-tt / 0.6) + 140
    ph = phase_of(ff, nn)
    flash = (np.sin(ph) + 0.5 * np.sin(1.5 * ph) + 0.3 * np.sin(2 * ph)) * np.exp(-tt / 0.9) * smooth01(tt / 0.01)
    place(y, 0.45 * flash, pre)
    place(y, 0.9 * thunder(r, 5.0, fc=120), pre + 0.1)
    return reverb(y, 3.0, 0.35, seed=6061, lp0=4000, lp1=500)


def sfx_drive_disengage(r, k):
    """The drive disengages (dropping out of the fold): a falling whine, a soft deep thump as normal space returns
    and a long sigh of venting energy."""
    dur = 4.5
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    fw = 900 * 2 ** (-2.5 * smooth01(t / 1.6))
    ph = phase_of(fw, n)
    y += 0.4 * (np.sin(ph) + 0.3 * np.sin(2 * ph) + 0.15 * np.sin(3 * ph)) * smooth01(t / 0.08) * (1 - smooth01((t - 1.2) / 0.6))
    place(y, 0.9 * thud(r, 60, 30, glide=0.1, tau=0.45, noise_amt=0.6, noise_lp=200), 1.35)
    sigh = rms_norm(ga.shaped_noise(r, dur, lambda tc, f: bp(f, 2200 * 2 ** (-1.5 * np.clip(tc / dur, 0, 1)), 1.0)))
    y += 0.35 * sigh * smooth01((t - 1.3) / 0.4) * (1 - smooth01((t - 2.0) / 2.3))
    return reverb(y, 2.4, 0.3, seed=6062, lp0=5000, lp1=700)


def sfx_drive_interstellar(r, k):
    """Exact 12 s loop: the interstellar drive running: a deep harmonic drone, a Shepard rise that climbs for ever
    (every partial glides up an octave per loop and hands over to the next, phase-continuous), a slow throb and the
    rushing hiss of the fold."""
    T = 12.0
    n = ns(T)
    t = tl(n)
    p = r.uniform(0, TAU, 8)
    drone = partials(t, T, 36.0, [1.0, 0.6, 0.4, 0.25, 0.12], ph=p) + 0.7 * partials(t, T, 36.25, [1.0, 0.4, 0.2], ph=p)
    # Shepard rise: partial k has f = f0 2^(k + t/T); amplitude a Gaussian over log2 f; phases chained so that partial
    # k at the end continues as partial k + 1 at the start
    f0, K = 13.75, 11
    centre, width = np.log2(440.0), 1.1
    ph0 = 0.0
    shep = np.zeros(n)
    for j in range(K + 1):
        lf = np.log2(f0) + j + t / T
        amp = np.exp(-0.5 * ((lf - centre) / width) ** 2)
        ph = ph0 + TAU * f0 * 2 ** j * T / np.log(2) * (2 ** (t / T) - 1)
        shep += amp * np.sin(ph)
        ph0 = float((ph0 + TAU * f0 * 2 ** j * T / np.log(2)) % TAU)
    throb = 0.8 + 0.2 * np.sin(TAU * cyc(0.75, T) * t + p[0])

    def fold(tc, f):
        return (0.7 + 0.3 * np.sin(TAU * 2 * tc / T + p[1]) ** 2) * (bp(f, 1800, 1.2) + 0.4 * bp(f, 6000, 0.8))
    hiss = tv_noise_circ(r, n, fold)
    y = 0.6 * rms_norm(drone) * throb + 0.22 * rms_norm(shep) + 0.12 * hiss
    return circ_reverb(y, 2.2, 0.3, seed=6063, lp0=4000, lp1=700)


def sfx_drive_arrival(r, k):
    """Arrival: the drive's energy settles away (a low thrum that fades), then a bright, calm three-note 'arrived'
    phrase from the ship's computer (C - G - C)."""
    dur = 4.2
    n = ns(dur)
    t = tl(n)
    y = np.zeros(n)
    ph = phase_of(48 * (1 - 0.2 * smooth01(t / 2.0)), n)
    y += 0.5 * (np.sin(ph) + 0.4 * np.sin(2 * ph)) * smooth01(t / 0.1) * (1 - smooth01((t - 0.2) / 1.6))
    place(y, chime(r, [72, 79, 84], 0.22, decay=0.9), 0.9)
    return reverb(y, 1.6, 0.3, seed=6064, lp0=7000, lp1=1500)


# ----------------------------------------------------------------------------------------------------------------------
# Planet ambience beds (exact 8 s loops)
# ----------------------------------------------------------------------------------------------------------------------
def wind_circ(r, n, T, fc, depth, p, gust=0.3, q=0.7, hi=0.2):
    def shape(tc, f):
        g = (1 - gust) + gust * np.sin(TAU * tc / T + p[0]) ** 2 + 0.1 * np.sin(TAU * 3 * tc / T + p[1])
        c = fc * 2 ** (depth * np.sin(TAU * 2 * tc / T + p[2]) + 0.25 * depth * np.sin(TAU * 5 * tc / T + p[3]))
        return g * (bp(f, c, q) + 0.3 * bp(f, c * 2.3, q * 0.5) + hi * hp(f, 4000, 1) * lp(f, 10000, 2))
    return tv_noise_circ(r, n, shape)


def sfx_amb_zephyria(r, k):
    """Exact 8 s loop: Zephyria's sky islands: a high, open wind that gusts and whistles past the cliffs, and the
    steady roar of waterfalls pouring off the islands far below."""
    T = 8.0
    n = ns(T)
    p = r.uniform(0, TAU, 8)

    def wind(n, t, r):
        return wind_circ(r, n, T, 750, 0.6, p, gust=0.45, q=0.8, hi=0.3)

    def falls(n, t, r):
        roar = circular_noise(r, n, lambda f: lp(f, 900, 1) * hp(f, 60, 2) * (1 + 0.6 * bp(f, 250, 1.0)))
        return 0.6 * roar * (1 + 0.08 * slow_circ(r, n, 4))

    def whistle(n, t, r):
        a = (0.5 + 0.5 * np.sin(TAU * t / T + p[4])) ** 3
        return 0.04 * np.sin(phase_of(cyc(1240, T) * (1 + 0.01 * np.sin(TAU * t / T + p[5])), n)) * a
    return bed(T, r, [wind, falls, whistle], rt=1.4, wet=0.2, seed=6100)


def sfx_amb_aurora(r, k):
    """Exact 8 s loop: Aurora's glowing forest: a soft, luminous hum (a quiet chord of whole-cycle partials that
    swell in turn), slow insect pulses and a gentle leaf rustle. Calm, a little magical."""
    T = 8.0
    p = r.uniform(0, TAU, 12)

    def glow(n, t, r):
        y = np.zeros(n)
        for j, m in enumerate([64, 68, 71, 75, 80]):
            sw = 0.5 + 0.5 * np.sin(TAU * (j % 3 + 1) * t / T + p[j]) ** 2
            y += sw * np.sin(TAU * cyc(m2f(m), T) * t + p[j + 5]) * (0.8 if j < 3 else 0.4)
        return 0.06 * y

    def insects(n, t, r):
        y = np.zeros(n)
        for j, (fc, rate) in enumerate([(3800, 12.5), (5200, 18.75)]):
            buzz = circular_noise(r, n, lambda f, fc=fc: bp(f, fc, 0.06))
            gate = (0.5 + 0.5 * np.sin(TAU * rate * t + p[j])) ** 4 * (0.5 + 0.5 * np.sin(TAU * (j + 1) * t / T + p[j + 2]))
            y += buzz * gate
        return 0.12 * y

    def rustle(n, t, r):
        def shape(tc, f):
            return (0.4 + 0.3 * np.sin(TAU * tc / T + p[10]) ** 2) * (bp(f, 1800, 1.0) + 0.3 * hp(f, 5000, 1))
        return 0.3 * tv_noise_circ(r, n, shape)
    return bed(T, r, [glow, insects, rustle], rt=2.0, wet=0.3, seed=6101)


def sfx_amb_pelagia(r, k):
    """Exact 8 s loop: Pelagia's open ocean: one long swell that lifts, crests and rolls away, wind over the water,
    the hiss of spray and the deep breathing of a world of sea."""
    T = 8.0
    p = r.uniform(0, TAU, 4)

    def swell(n, t, r):
        def shape(tc, f):
            ph = (tc / T + p[0] / TAU) % 1.0
            crest = smooth01(ph / 0.55) * (1 - smooth01((ph - 0.6) / 0.4))
            fc = 300 + 900 * crest
            return ((0.35 + crest) * bp(f, fc, 1.3) + 0.6 * crest ** 2 * hp(f, 2500, 1) * lp(f, 9000, 2)
                    + 0.35 * lp(f, 120, 2))
        return tv_noise_circ(r, n, shape)

    def wind(n, t, r):
        return 0.35 * wind_circ(r, n, T, 520, 0.4, p, gust=0.3, q=0.9, hi=0.1)
    return bed(T, r, [swell, wind], rt=1.8, wet=0.2, seed=6102)


def sfx_amb_ferrus(r, k):
    """Exact 8 s loop: Ferrus, the iron world: a dry wind that sings through metal spires (inharmonic aeolian tones
    swelling and fading), a hollow metallic resonance and the odd fine rattle of grit on iron."""
    T = 8.0
    p = r.uniform(0, TAU, 10)

    def wind(n, t, r):
        return wind_circ(r, n, T, 620, 0.5, p, gust=0.4, q=0.6, hi=0.15)

    def sing(n, t, r):
        y = np.zeros(n)
        for j, (f, a) in enumerate([(382, 1.0), (571, 0.7), (913, 0.45), (1377, 0.25)]):
            env = (0.5 + 0.5 * np.sin(TAU * (j + 1) * t / T + p[j + 4])) ** 3
            wob = 1 + 0.003 * np.sin(TAU * cyc(3.0 + j, T) * t + p[j])
            y += a * env * np.sin(phase_of(cyc(f, T) * wob, n))
        return 0.07 * y

    def grit(n, t, r):
        return 0.15 * rms_norm(scatter_circ(r, n, T, 90, lambda: metal_hit(r, PANEL_MODES, scale=r.uniform(3, 5),
                                                                              tau_scale=0.08), (0.1, 0.6)))
    return bed(T, r, [wind, sing, grit], rt=1.6, wet=0.25, seed=6103)


def sfx_amb_tempest(r, k):
    """Exact 8 s loop: Tempest: a gale with no rain, thunder rolling all around without pause, the air crackling
    with static."""
    T = 8.0
    p = r.uniform(0, TAU, 6)

    def gale(n, t, r):
        return wind_circ(r, n, T, 480, 0.7, p, gust=0.5, q=0.9, hi=0.25)

    def roll(n, t, r):
        g = 0.6 + 0.25 * np.sin(TAU * t / T + p[4]) + 0.15 * np.sin(TAU * 3 * t / T + p[5])
        return 0.9 * circular_noise(r, n, lambda f: lp(f, 140, 3) * hp(f, 22, 2)) * g * (1 + 0.3 * slow_circ(r, n, 1.5))

    def static(n, t, r):
        buf = np.zeros(n)
        for _ in range(260):
            t0 = r.uniform(0, T)
            dens = 0.5 + 0.5 * np.sin(TAU * 2 * t0 / T + p[3]) ** 2
            place_circ(buf, grain(r, r.uniform(2000, 8000), r.uniform(0.001, 0.004), 1.5), t0, dens * r.uniform(0.2, 1.0))
        return 0.18 * rms_norm(buf)
    return bed(T, r, [gale, roll, static], rt=1.8, wet=0.25, seed=6104)


def sfx_amb_infernum(r, k):
    """Exact 8 s loop: Infernum: a vast low roar of magma moving under the crust, slow heavy blorps of lava, the
    flicker of flames and gas hissing from vents."""
    T = 8.0
    p = r.uniform(0, TAU, 4)

    def roar(n, t, r):
        g = 0.75 + 0.2 * np.sin(TAU * t / T + p[0])
        return circular_noise(r, n, lambda f: lp(f, 70, 3) * hp(f, 15, 2)) * g

    def blorp(n, t, r):
        b = scatter_circ(r, n, T, 16, lambda: bubble(r, np.exp(r.uniform(np.log(40), np.log(120))),
                                                      r.uniform(0.1, 0.25)), (0.4, 1.0))
        return 0.6 * rms_norm(b)

    def flame(n, t, r):
        def shape(tc, f):
            return (0.6 + 0.4 * np.sin(TAU * 4 * tc / T + p[1]) ** 2) * (bp(f, 520, 0.9) + 0.3 * bp(f, 1500, 0.6))
        return 0.3 * tv_noise_circ(r, n, shape)

    def gas(n, t, r):
        return 0.1 * circular_noise(r, n, lambda f: bp(f, 4200, 0.7)) * (0.4 + 0.6 * np.sin(TAU * t / T + p[2]) ** 6)
    return bed(T, r, [roar, blorp, flame, gas], rt=1.8, wet=0.2, seed=6105)


def sfx_amb_noctis(r, k):
    """Exact 8 s loop: Noctis' bioluminescent night: a still night air, soft glowing tones that bloom and fade (a
    pentatonic handful of whole-cycle sines), a quiet chorus of night creatures trilling."""
    T = 8.0
    p = r.uniform(0, TAU, 12)

    def night(n, t, r):
        return 0.5 * circular_noise(r, n, lambda f: lp(f, 600, 1) * hp(f, 40, 1))

    def bloom(n, t, r):
        y = np.zeros(n)
        for j, m in enumerate([66, 68, 73, 75, 78]):
            env = np.maximum(0, np.sin(TAU * t / T + p[j])) ** 6
            y += env * np.sin(TAU * cyc(m2f(m), T) * t + p[j + 5])
        return 0.08 * y

    def trill(n, t, r):
        y = np.zeros(n)
        for j, (fc, rate) in enumerate([(2900, 15.0), (2300, 9.375)]):
            car = np.sin(TAU * cyc(fc, T) * t)
            gate = np.maximum(0, np.sin(TAU * rate * t + p[j])) ** 3 * np.maximum(0, np.sin(TAU * (j + 2) * t / T + p[j + 10])) ** 2
            y += car * gate
        return 0.05 * y
    return bed(T, r, [night, bloom, trill], rt=2.2, wet=0.3, seed=6106)


def sfx_amb_glacius(r, k):
    """Exact 8 s loop: Glacius: a thin, bitter wind whistling over ice fields and the fine tinkle of ice crystals
    blowing across the surface."""
    T = 8.0
    p = r.uniform(0, TAU, 6)

    def wind(n, t, r):
        return wind_circ(r, n, T, 1300, 0.45, p, gust=0.4, q=0.5, hi=0.35)

    def tinkle(n, t, r):
        return 0.12 * rms_norm(scatter_circ(r, n, T, 70, lambda: bell(r, r.uniform(3500, 7500), 0.05, BELL_GLASS,
                                                                          length=0.25), (0.1, 1.0)))

    def low(n, t, r):
        return 0.25 * circular_noise(r, n, lambda f: lp(f, 150, 2) * hp(f, 25, 2))
    return bed(T, r, [wind, tinkle, low], rt=2.0, wet=0.25, seed=6107)


def sfx_amb_umbra(r, k):
    """Exact 8 s loop: Umbra, in the shadow of something massive: an eerie gravitational hum - very low tones that
    beat and slowly bend, a throb you feel more than hear, a far, thin whistle and a ghostly formant sigh."""
    T = 8.0
    n = ns(T)
    p = r.uniform(0, TAU, 8)

    def hum(n, t, r):
        bend = 1 + 0.01 * np.sin(TAU * t / T + p[0])
        y = np.sin(phase_of(cyc(41.0, T) * bend, n)) + 0.8 * np.sin(phase_of(cyc(41.375, T) * bend, n))
        y += 0.4 * np.sin(phase_of(cyc(61.5, T) * (2 - bend), n)) + 0.25 * np.sin(TAU * cyc(82.0, T) * t)
        return 0.35 * y * (0.7 + 0.3 * np.sin(TAU * 0.25 * t + p[1]))

    def whistle(n, t, r):
        f = cyc(2637, T) * (1 + 0.02 * np.sin(TAU * t / T + p[2]))
        return 0.015 * np.sin(phase_of(f, n)) * (0.5 + 0.5 * np.sin(TAU * 2 * t / T + p[3]))

    def sigh(n, t, r):
        def shape(tc, f):
            v = 0.5 + 0.5 * np.sin(TAU * tc / T + p[4])
            return (0.3 + 0.7 * v) * (bp(f, 420 + 160 * v, 0.2) + 0.6 * bp(f, 1150 - 200 * v, 0.18))
        return 0.25 * tv_noise_circ(r, n, shape)
    return bed(T, r, [hum, whistle, sigh, lambda n, t, r: hf_air(r, n, 0.02)], rt=3.0, wet=0.35, seed=6108)


def sfx_amb_derelict(r, k):
    """Exact 8 s loop: a derelict ship: dead, cold air; a broken light buzzing on and off; the hull groaning very
    slowly as it cools; a slow drip somewhere in the dark."""
    T = 8.0
    p = r.uniform(0, TAU, 6)

    def air(n, t, r):
        return 0.5 * circular_noise(r, n, lambda f: lp(f, 400, 1) * hp(f, 30, 1))

    def buzz(n, t, r):
        gate = (np.sin(TAU * cyc(0.375, T) * t + p[0]) > 0.3).astype(float)
        gate *= 0.6 + 0.4 * (np.sin(TAU * cyc(7.0, T) * t + p[1]) > 0)
        gate = fft_filter(gate, lambda f: lp(f, 60, 1), circular=True)
        return 0.06 * partials(t, T, 60.0, [0.4, 1.0, 0.3, 0.6, 0.2, 0.3]) * gate

    def groan(n, t, r):
        f = cyc(58.0, T) * (1 + 0.06 * np.sin(TAU * t / T + p[2]))
        ph = phase_of(f, n)
        env = np.maximum(0, np.sin(TAU * t / T + p[3])) ** 3
        return 0.25 * (np.sin(ph) + 0.5 * np.sin(2.02 * ph) + 0.3 * np.sin(3.1 * ph)) * env

    def drip(n, t, r):
        b = np.zeros(n)
        for j in range(3):
            place_circ(b, bubble(r, r.uniform(1100, 1500), 0.01), 0.4 + 2.7 * j, 0.5)
        return 0.15 * b
    return bed(T, r, [air, buzz, groan, drip], rt=2.5, wet=0.35, seed=6109)


def sfx_amb_nebula(r, k):
    """Exact 8 s loop: inside a nebula: a soft charged hiss, sparse crackles of static, and high shimmering tones
    drifting like light through gas."""
    T = 8.0
    p = r.uniform(0, TAU, 8)

    def hiss(n, t, r):
        def shape(tc, f):
            return (0.6 + 0.4 * np.sin(TAU * tc / T + p[0]) ** 2) * (bp(f, 3000, 1.2) + 0.5 * bp(f, 800, 1.0))
        return 0.5 * tv_noise_circ(r, n, shape)

    def crackle(n, t, r):
        return 0.12 * rms_norm(scatter_circ(r, n, T, 40, lambda: grain(r, r.uniform(1500, 6000), 0.004, 1.2), (0.2, 1.0)))

    def shimmer(n, t, r):
        y = np.zeros(n)
        for j, m in enumerate([83, 88, 90, 95]):
            y += (0.5 + 0.5 * np.sin(TAU * (j + 1) * t / T + p[j + 2])) ** 2 * np.sin(TAU * cyc(m2f(m), T) * t)
        return 0.03 * y
    return bed(T, r, [hiss, crackle, shimmer], rt=3.0, wet=0.35, seed=6110)


def sfx_amb_black_hole(r, k):
    """Exact 8 s loop: near the black hole: a deep, slowly rotating rumble (as if something vast turns past every
    four seconds), an infrasonic swell and a distorted low drone."""
    T = 8.0
    p = r.uniform(0, TAU, 6)

    def rumble(n, t, r):
        rot = 0.6 + 0.4 * np.sin(TAU * 0.25 * t + p[0]) ** 2
        return circular_noise(r, n, lambda f: lp(f, 90, 3) * hp(f, 16, 2)) * rot

    def drone(n, t, r):
        bend = 1 + 0.03 * np.sin(TAU * 0.25 * t + p[1])
        ph = phase_of(cyc(32.0, T) * bend, n)
        y = np.tanh(1.6 * (np.sin(ph) + 0.5 * np.sin(2 * ph + 0.3)))
        return 0.35 * y

    def sweep(n, t, r):
        def shape(tc, f):
            c = 200 * 2 ** (1.5 * (0.5 + 0.5 * np.sin(TAU * 0.25 * tc + p[2])))
            return 0.3 * bp(f, c, 0.5)
        return 0.3 * tv_noise_circ(r, n, shape)
    return bed(T, r, [rumble, drone, sweep, lambda n, t, r: hf_air(r, n, 0.015)], rt=3.5, wet=0.3, seed=6111)


# ----------------------------------------------------------------------------------------------------------------------
# Planet one-shots
# ----------------------------------------------------------------------------------------------------------------------
def sfx_lightning(r, k):
    """A lightning strike close by (two takes): a sharp tearing crack, a bright snap, then thunder rolling away."""
    dur = 6.5
    n = ns(dur)
    y = np.zeros(n)
    m = ns(0.25)
    tt = tl(m)
    tear = rms_norm(static_noise(r, 0.25, lambda f: hp(f, 800, 1) * lp(f, 9000, 1))) * np.exp(-tt / 0.06)
    tear *= 1 + 0.8 * (np.sin(TAU * r.uniform(60, 120) * tt) > 0.6)
    place(y, 0.9 * tear, 0.0)
    place(y, 0.7 * grain(r, 3000, 0.02, 2.0, tau=0.004), 0.0)
    place(y, 1.2 * thud(r, 80, 35, glide=0.1, tau=0.5, noise_amt=0.9, noise_lp=400), 0.05)
    place(y, 1.1 * thunder(r, dur - 0.3, fc=180 + 40 * k), 0.15)
    return reverb(y, 2.5, 0.3, seed=6200 + k, lp0=5000, lp1=600)


def sfx_static_burst(r, k):
    """A static discharge (two takes): a crackling run of sparks that ends in a snap."""
    dur = 1.2
    y = np.zeros(ns(dur))
    tt = 0.0
    while tt < dur * 0.8:
        place(y, grain(r, r.uniform(2500, 8000), r.uniform(0.002, 0.008), 1.5), tt, r.uniform(0.3, 1.0))
        tt += r.uniform(0.004, 0.03) * (1 + 3 * (tt / dur) ** 2)
    hum = rms_norm(static_noise(r, dur, lambda f: bp(f, 120, 0.5) + 0.6 * bp(f, 360, 0.3)))
    y += 0.2 * hum * note_env(len(y), 0.05, 0.6, 0.3)
    place(y, 0.9 * grain(r, 4000, 0.02, 2.0, tau=0.003), dur * 0.82)
    return reverb(y, 0.9, 0.2, seed=6210 + k, lp0=7000, lp1=2000)


def sfx_ice_groan(r, k):
    """A glacier moves (two takes): a long low groan of ice under pressure that ends in a sharp crack and ringing
    ice modes."""
    dur = 3.6
    n = ns(dur)
    t = tl(n)
    f = (55 + 10 * k) * (1 + 0.15 * smooth01(t / 2.4) + 0.02 * slow_noise(r, n, 6))
    ph = phase_of(f, n)
    g = (np.sin(ph) + 0.6 * np.sin(2.05 * ph) + 0.35 * np.sin(3.2 * ph) + 0.2 * np.sin(4.4 * ph)) * note_env(n, 0.8, 1.6, 0.7)
    fr = rms_norm(static_noise(r, dur, lambda F: bp(F, 600, 0.8))) * np.clip(slow_noise(r, n, 25), 0, None) * note_env(n, 0.5, 1.8, 0.6)
    y = 0.6 * g + 0.25 * fr
    for j in range(3):                                                              # the first ticks of stress
        place(y, 0.3 * grain(r, r.uniform(2500, 5000), 0.006, 1.0, tau=0.002), 0.06 * j)
    place(y, 0.8 * grain(r, 2600, 0.03, 1.3, tau=0.006), 2.35)
    place(y, 0.7 * metal_hit(r, [(m[0] * (1.6 + 0.3 * k), m[1], m[2] * 2) for m in ICE_MODES], bright=2400), 2.35)
    return reverb(y, 2.4, 0.35, seed=6220 + k, lp0=5000, lp1=900)


def sfx_metal_groan(r, k):
    """Iron in the wind (two takes): a tall metal spire moans as a gust bows it - an inharmonic tone that swells,
    bends and dies, with a dull knock."""
    dur = 3.4
    n = ns(dur)
    t = tl(n)
    f0 = 140 + 60 * k
    bend = 1 + 0.05 * np.sin(np.pi * np.clip(t / dur, 0, 1)) + 0.004 * slow_noise(r, n, 5)
    y = np.zeros(n)
    for ratio, a in [(1.0, 1.0), (2.76, 0.6), (5.4, 0.3), (8.9, 0.12)]:
        y += a * np.sin(phase_of(f0 * ratio * bend, n, r.uniform(0, TAU)))
    y *= note_env(n, 0.9, 1.5, 1.0)
    place(y, 0.5 * metal_hit(r, BIG_MODES, scale=0.7, tau_scale=0.6), 0.0)
    return reverb(y, 2.0, 0.3, seed=6230 + k, lp0=5000, lp1=900)


def sfx_gravity_pulse(r, k):
    """Umbra (two takes): an eerie gravitational pulse: a deep whooping glide, phased against itself, and a slow
    shiver of the air."""
    dur = 3.6
    n = ns(dur)
    t = tl(n)
    x = t / dur
    f = 70 * 2 ** ((1.0 if k == 1 else -1.0) * (np.sin(np.pi * x) - 0.3))
    y = np.sin(phase_of(f, n)) + 0.8 * np.sin(phase_of(f * 1.007, n, 1.0)) + 0.3 * np.sin(phase_of(2 * f, n))
    y *= note_env(n, 0.7, 2.2, 0.8)
    sh = rms_norm(static_noise(r, dur, lambda F: bp(F, 900, 0.4))) * (0.5 + 0.5 * np.sin(TAU * 5 * t)) * note_env(n, 1.0, 1.8, 0.8)
    y = 0.7 * y + 0.12 * sh
    place(y, 0.5 * thud(r, 50, 30, glide=0.08, tau=0.35, noise_amt=0.4, noise_lp=200), 0.0)   # the pulse's push
    return reverb(y, 3.0, 0.35, seed=6240 + k, lp0=3000, lp1=500)


def sfx_magma_burst(r, k):
    """Infernum (two takes): lava bursts from a vent: a heavy blorp, a spatter of molten drops and a hiss of gas."""
    y = np.zeros(ns(2.8))
    place(y, 1.0 * bubble(r, r.uniform(45, 70), 0.18), 0.0)
    place(y, 0.6 * thud(r, 70, 40, tau=0.2, noise_amt=0.7, noise_lp=300), 0.02)
    for _ in range(int(r.integers(8, 14))):
        place(y, 0.3 * grain(r, r.uniform(700, 2200), r.uniform(0.01, 0.03), 1.0), r.uniform(0.15, 1.4))
    hs = rms_norm(static_noise(r, 1.8, lambda f: bp(f, 3800, 0.8)))
    place(y, 0.25 * hs * note_env(len(hs), 0.1, 0.6, 1.0), 0.2)
    return reverb(y, 1.8, 0.25, seed=6250 + k, lp0=3000, lp1=600)


def sfx_glow_chirp(r, k):
    """Noctis' night creatures (three takes): soft, glassy trills and two-note calls."""
    y = np.zeros(ns(1.4))
    tt = 0.0
    base = [2400, 3100, 1900][k - 1] * r.uniform(0.95, 1.05)
    for j in range(int(r.integers(3, 6))):
        if k == 1:
            s = chirp(r, base, base * 1.05, 0.12, harm=0.05, vib=0.04, vib_rate=r.uniform(28, 40))
        elif k == 2:
            s = chirp(r, base * (1.0 if j % 2 == 0 else 1.25), base * (1.0 if j % 2 == 0 else 1.25), 0.09, harm=0.1)
        else:
            s = chirp(r, base * 1.3, base, 0.15, harm=0.08, vib=0.02, vib_rate=20)
        place(y, s * r.uniform(0.6, 1.0), tt)
        tt += r.uniform(0.12, 0.22)
    return reverb(y, 1.6, 0.35, seed=6260 + k, lp0=8000, lp1=2500)


def sfx_derelict_creak(r, k):
    """A dead ship (three takes): a long hull creak, a distant knock that echoes down empty corridors, a loose panel
    rattling."""
    if k == 1:
        dur = 2.4
        n = ns(dur)
        t = tl(n)
        f = 180 * (1 + 0.3 * smooth01(t / dur))
        imp = np.zeros(n)
        tt = 0.0
        while tt < dur - 0.2:
            place(imp, grain(r, f[min(n - 1, ns(tt))] * 4, 0.01, 0.8), tt, r.uniform(0.5, 1.0))
            tt += 1 / (f[min(n - 1, ns(tt))] / 6)
        y = fft_filter(imp, lambda F: bp(F, 700, 0.9) + 0.4 * bp(F, 1600, 0.6)) * note_env(n, 0.3, 1.6, 0.5)
    elif k == 2:
        y = np.zeros(ns(2.5))
        place(y, metal_hit(r, BIG_MODES, scale=0.8, tau_scale=0.8), 0.0)
        place(y, 0.4 * metal_hit(r, BIG_MODES, scale=0.8, tau_scale=0.8), 0.45)
        place(y, 0.15 * metal_hit(r, BIG_MODES, scale=0.8, tau_scale=0.8), 0.9)
        y = fft_filter(y, lambda F: lp(F, 1500, 1))
    else:
        y = np.zeros(ns(1.4))
        tt = 0.0
        for j in range(int(r.integers(6, 11))):
            place(y, r.uniform(0.3, 1.0) * metal_hit(r, PANEL_MODES, scale=r.uniform(1.0, 1.2), tau_scale=0.15), tt)
            tt += r.uniform(0.04, 0.12)
    return reverb(y, 2.6, 0.4, seed=6270 + k, lp0=3500, lp1=600)


# ----------------------------------------------------------------------------------------------------------------------
# Event table
# ----------------------------------------------------------------------------------------------------------------------
# event -> (file stem under sounds/sfx, builder(r, take), level dB, seamless loop, subtitle or None, takes, range)
# range: attenuation distance in blocks for positional sounds (None = the default 16). Room loops are steered by the
# client (volume from the room layout), so their range only bounds how far they can be heard.
SFX6 = {
    # the Odyssey: rooms (loops) and the hull
    'odyssey.engine_deep': ('odyssey/engine_deep', sfx_engine_deep, -12.0, True, None, 1, None),
    'odyssey.reactor': ('odyssey/reactor', sfx_reactor, -7.0, True, 'Reactor hums', 1, 24),
    'odyssey.ventilation': ('odyssey/ventilation', sfx_ventilation, -13.0, True, None, 1, 16),
    'odyssey.life_support': ('odyssey/life_support', sfx_life_support, -10.0, True, 'Life support works', 1, 20),
    'odyssey.hangar_field': ('odyssey/hangar_field', sfx_hangar_field, -10.0, True, 'Hangar field hums', 1, 32),
    'odyssey.bridge': ('odyssey/bridge', sfx_bridge, -14.0, True, None, 1, 16),
    'odyssey.room_tone': ('odyssey/room_tone', sfx_room_tone, -18.0, True, None, 1, 12),
    # the Odyssey: one-shots
    'odyssey.vibration': ('odyssey/vibration', sfx_vibration, -12.0, False, None, 3, 24),
    'odyssey.door_open': ('odyssey/door_open', sfx_door_open, -4.0, False, 'Door opens', 1, 16),
    'odyssey.door_close': ('odyssey/door_close', sfx_door_close, -4.0, False, 'Door closes', 1, 16),
    'odyssey.hangar_mechanism': ('odyssey/hangar_mechanism', sfx_hangar_mechanism, -3.0, False, 'Hangar bay cycles',
                                 1, 48),
    'odyssey.docking_clamps': ('odyssey/docking_clamps', sfx_docking_clamps, -3.0, False, 'Docking clamps lock', 1, 32),
    'odyssey.docking': ('odyssey/docking', sfx_docking, -4.0, False, 'Craft docked', 1, 32),
    'odyssey.nav_beep': ('odyssey/nav_beep', sfx_nav_beep, -10.0, False, None, 4, 16),
    'odyssey.announce': ('odyssey/announce', sfx_announce, -6.0, False, 'Ship announcement', 1, None),
    'odyssey.announce_done': ('odyssey/announce_done', sfx_announce_done, -6.0, False, 'Announcement ends', 1, None),
    'odyssey.life_support_detail': ('odyssey/life_support_detail', sfx_life_support_detail, -12.0, False, None, 3, 16),
    # the interstellar drive
    'drive.spool_up': ('drive/spool_up', sfx_drive_spool_up, -3.0, False, 'Interstellar drive spools up', 1, None),
    'drive.engage': ('drive/engage', sfx_drive_engage, -1.0, False, 'Interstellar drive engages', 1, None),
    'drive.interstellar': ('drive/interstellar', sfx_drive_interstellar, -9.0, True, 'Interstellar drive runs', 1,
                           None),
    'drive.disengage': ('drive/disengage', sfx_drive_disengage, -3.0, False, 'Interstellar drive disengages', 1, None),
    'drive.arrival': ('drive/arrival', sfx_drive_arrival, -5.0, False, 'Arrived', 1, None),
    # planet beds (Elysian, Obsidian, Nyx) and deep space
    'ambient.zephyria': ('ambient/zephyria', sfx_amb_zephyria, -11.0, True, None, 1, None),
    'ambient.aurora': ('ambient/aurora', sfx_amb_aurora, -12.0, True, None, 1, None),
    'ambient.pelagia': ('ambient/pelagia', sfx_amb_pelagia, -10.0, True, None, 1, None),
    'ambient.ferrus': ('ambient/ferrus', sfx_amb_ferrus, -11.0, True, None, 1, None),
    'ambient.tempest': ('ambient/tempest', sfx_amb_tempest, -9.0, True, None, 1, None),
    'ambient.infernum': ('ambient/infernum', sfx_amb_infernum, -9.0, True, None, 1, None),
    'ambient.noctis': ('ambient/noctis', sfx_amb_noctis, -12.0, True, None, 1, None),
    'ambient.glacius': ('ambient/glacius', sfx_amb_glacius, -12.0, True, None, 1, None),
    'ambient.umbra': ('ambient/umbra', sfx_amb_umbra, -11.0, True, None, 1, None),
    'ambient.derelict': ('ambient/derelict', sfx_amb_derelict, -12.0, True, None, 1, None),
    'ambient.nebula': ('ambient/nebula', sfx_amb_nebula, -13.0, True, None, 1, None),
    'ambient.black_hole': ('ambient/black_hole', sfx_amb_black_hole, -10.0, True, None, 1, None),
    # planet details
    'ambient.lightning': ('ambient/lightning', sfx_lightning, -1.0, False, 'Lightning strikes', 2, 96),
    'ambient.static_burst': ('ambient/static_burst', sfx_static_burst, -8.0, False, 'Static crackles', 2, 24),
    'ambient.ice_groan': ('ambient/ice_groan', sfx_ice_groan, -6.0, False, 'Ice groans', 2, 48),
    'ambient.metal_groan': ('ambient/metal_groan', sfx_metal_groan, -8.0, False, 'Metal moans in the wind', 2, 40),
    'ambient.gravity_pulse': ('ambient/gravity_pulse', sfx_gravity_pulse, -8.0, False, 'Gravity pulses', 2, 48),
    'ambient.magma_burst': ('ambient/magma_burst', sfx_magma_burst, -5.0, False, 'Magma bursts', 2, 40),
    'ambient.glow_chirp': ('ambient/glow_chirp', sfx_glow_chirp, -8.0, False, 'Night creatures trill', 3, 24),
    'ambient.derelict_creak': ('ambient/derelict_creak', sfx_derelict_creak, -8.0, False, 'Hull creaks', 3, 32),
}


def sfx_files(event):
    stem, _fn, _lv, _loop, _sub, count, _rng = SFX6[event]
    return [stem] if count == 1 else [f'{stem}_{k}' for k in range(1, count + 1)]


# ----------------------------------------------------------------------------------------------------------------------
# Jobs, sounds.json, Java, subtitles
# ----------------------------------------------------------------------------------------------------------------------
def music_module():
    import stage6_music  # noqa: E402 (imported lazily: the music module is large)
    return stage6_music


def build(job):
    kind, name = job
    t0 = time.time()
    if kind == 'sfx':
        event, stem = name
        _s, fn, level, loop, _sub, count, _rng = SFX6[event]
        k = int(stem.rsplit('_', 1)[1]) if count > 1 else 1
        y = fn(rng_for(stem), k)
        x = master_sfx(quiet_seam(y) if loop else y, level, loop)
        encode(x, os.path.join(SOUNDS, 'sfx', stem + '.ogg'), ga.SFX_QUALITY)
        return stem, time.time() - t0
    mus = music_module()
    st, title = mus.MUSIC6[name]()
    x = master_music(st, fade_in=5.0, fade_out=10.0)
    encode(x, os.path.join(SOUNDS, 'music', name + '.ogg'), ga.MUSIC_QUALITY, title=title)
    return name, time.time() - t0


def write_sounds_json():
    """Adds/replaces the Stage 6 events, keeping every other event (and its order) as it is."""
    path = os.path.join(ASSETS, 'sounds.json')
    with open(path) as fh:
        data = json.load(fh)
    for event, (stem, _fn, _lv, _loop, sub, count, rng) in SFX6.items():
        sounds = []
        for f in sfx_files(event):
            s = {'name': f'starhaven:sfx/{f}'}
            if rng:
                s['attenuation_distance'] = rng
            sounds.append(s)
        data[event] = {'subtitle': f'subtitles.starhaven.{event}', 'sounds': sounds} if sub else {'sounds': sounds}
    mus = music_module()
    for event, tracks in mus.MUSIC_EVENTS6.items():
        data[event] = {'sounds': [{'name': f'starhaven:music/{t}', 'stream': True} for t in tracks]}
    for track in mus.MUSIC6:
        data[f'music.track.{track}'] = {'sounds': [{'name': f'starhaven:music/{track}', 'stream': True}]}
    with open(path, 'w') as fh:
        json.dump(data, fh, indent=2)
        fh.write('\n')


def all_tracks():
    import stage5_music
    return stage5_music.all_tracks()          # includes the Stage 6 tracks (stage5_music imports stage6_music)


def write_java_tracks():
    """MusicTracks.java: every track of every stage and its length (the director cannot ask a stream)."""
    s5.write_java_tracks()


def write_subtitles():
    subs = {f'subtitles.starhaven.{event}': v[4] for event, v in SFX6.items() if v[4]}
    os.makedirs(os.path.dirname(SUBTITLES_JSON), exist_ok=True)
    with open(SUBTITLES_JSON, 'w') as fh:
        json.dump(subs, fh, indent=2, ensure_ascii=False)
        fh.write('\n')
    with open(LANG) as fh:
        lang = json.load(fh)
    lang.update(subs)                      # existing keys keep their place, new ones are appended
    with open(LANG, 'w') as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
        fh.write('\n')


# ----------------------------------------------------------------------------------------------------------------------
# Verification
# ----------------------------------------------------------------------------------------------------------------------
def lufs(path):
    """Integrated loudness (EBU R128) and true-ish peak from ffmpeg's ebur128 filter."""
    out = subprocess.run(['ffmpeg', '-hide_banner', '-nostats', '-i', path, '-filter_complex', 'ebur128=peak=true',
                          '-f', 'null', '-'], capture_output=True, text=True).stderr
    tail = out[out.rfind('Summary:'):]
    def grab(key):
        for line in tail.splitlines():
            if line.strip().startswith(key + ':'):
                try:
                    return float(line.split(':')[1].split()[0])
                except ValueError:
                    return float('nan')
        return float('nan')
    return grab('I'), grab('LRA'), grab('Peak')


def verify(check_old=True):
    ok = ga.verify() if check_old else True
    mus = music_module()
    with open(os.path.join(ASSETS, 'sounds.json')) as fh:
        events = json.load(fh)
    wanted = list(SFX6) + list(mus.MUSIC_EVENTS6) + [f'music.track.{t}' for t in mus.MUSIC6]
    missing = [e for e in wanted if e not in events]
    if missing:
        print('MISSING EVENTS', missing)
        ok = False
    for event in SFX6:
        for f in sfx_files(event):
            if not os.path.isfile(os.path.join(SOUNDS, 'sfx', f + '.ogg')):
                print('MISSING FILE', f)
                ok = False
    for t in mus.MUSIC6:
        if not os.path.isfile(os.path.join(SOUNDS, 'music', t + '.ogg')):
            print('MISSING TRACK', t)
            ok = False
    lang = json.load(open(LANG))
    for event, v in SFX6.items():
        key = f'subtitles.starhaven.{event}'
        if v[4] and key not in lang:
            print(f'MISSING SUBTITLE {key}')
            ok = False
    java = open(os.path.join(ROOT, 'src/main/java/com/starhaven/registry/ModSounds.java')).read()
    unreg = [e for e in list(SFX6) + list(mus.MUSIC_EVENTS6) if f'"{e}"' not in java]
    unreg += [t for t in mus.MUSIC6 if f'"{t}"' not in java]
    if unreg:
        print('NOT REGISTERED IN ModSounds', unreg)
        ok = False
    tracks_java = open(os.path.join(ROOT, 'src/main/java/com/starhaven/client/audio/MusicTracks.java')).read()
    nolen = [t for t in mus.MUSIC6 if f'"{t}"' not in tracks_java]
    if nolen:
        print('NO LENGTH IN MusicTracks.java', nolen)
        ok = False

    print('\nStage 6 effects: centroid (Hz), energy share per band (%), duration')
    print(f"{'file':40s} {'dur(s)':>7s} {'centr':>6s} {'<150':>5s} {'-1k':>5s} {'-4k':>5s} {'>4k':>5s}")
    for e in SFX6:
        for f in sfx_files(e):
            rel = f'sfx/{f}.ogg'
            if os.path.isfile(os.path.join(SOUNDS, rel)):
                dur, c, b, _w, _cr, _mv = s4.profile(os.path.join(SOUNDS, rel))
                print(f'{rel:40s} {dur:7.2f} {c:6.0f} {b[0]:5.1f} {b[1]:5.1f} {b[2]:5.1f} {b[3]:5.1f}')

    loops = [f'sfx/{SFX6[e][0]}.ogg' for e in SFX6 if SFX6[e][3]]
    print('\nloop seams (decoded): jump = |x[0]-x[-1]| / p99.9 interior step; HF = 2nd-difference energy of the 10 ms '
          'around the seam / median (max) window; spec = end->start spectral distance / p99 adjacent distance')
    print(f"{'file':40s} {'samples':>8s} {'dur(s)':>7s} {'jump':>6s} {'HF/med':>7s} {'HF/max':>7s} {'HF pct':>7s} "
          f"{'spec':>6s}")
    for rel in loops:
        path = os.path.join(SOUNDS, rel)
        if not os.path.isfile(path):
            continue
        n, jump, hm, hx, pct, sd = s3.seam_report(path)
        flag = '' if (jump < 1.0 and hx < 1.0 and sd < 1.0) else '  SEAM?'
        ok &= not flag
        print(f'{rel:40s} {n:8d} {n / SR:7.3f} {jump:6.2f} {hm:7.2f} {hx:7.2f} {pct:6.0f}% {sd:6.2f}{flag}')

    print('\nStage 6 music: EBU R128 integrated loudness (LUFS), loudness range (LU), peak (dBFS), spectra, stereo width '
          '(side/mid dB), level movement (dB); reference: the Stage 5 tracks measure about the same')
    print(f"{'track':22s} {'dur(s)':>7s} {'LUFS':>6s} {'LRA':>5s} {'peak':>6s} {'centr':>6s} {'<150':>5s} {'-1k':>5s} "
          f"{'-4k':>5s} {'>4k':>5s} {'width':>6s} {'move':>5s}")
    ref = ['safe_harbour', 'long_haul', 'abyssal', 'vulkar_forge']
    total = 0.0
    lufs6 = []
    for t in list(mus.MUSIC6) + ref:
        path = os.path.join(SOUNDS, 'music', t + '.ogg')
        if not os.path.isfile(path):
            continue
        dur, c, b, w, _cr, mv = s4.profile(path)
        i, lra, pk = lufs(path)
        if t in mus.MUSIC6:
            total += dur
            lufs6.append(i)
            if not -26.0 <= i <= -16.0 or pk > -1.0:
                print(f'  LOUDNESS OUT OF RANGE: {t}')
                ok = False
        print(f"{t + ('' if t in mus.MUSIC6 else ' (ref)'):22s} {dur:7.1f} {i:6.1f} {lra:5.1f} {pk:6.1f} {c:6.0f} "
              f"{b[0]:5.1f} {b[1]:5.1f} {b[2]:5.1f} {b[3]:5.1f} {w:6.1f} {mv:5.1f}")
    print(f'  {len(mus.MUSIC6)} new tracks, {total:.0f} s = {total / 60:.1f} min')
    size6 = sum(os.path.getsize(os.path.join(SOUNDS, 'sfx', f + '.ogg')) for e in SFX6 for f in sfx_files(e)
                if os.path.isfile(os.path.join(SOUNDS, 'sfx', f + '.ogg')))
    sizem = sum(os.path.getsize(os.path.join(SOUNDS, 'music', t + '.ogg')) for t in mus.MUSIC6
                if os.path.isfile(os.path.join(SOUNDS, 'music', t + '.ogg')))
    size = sum(os.path.getsize(os.path.join(d, f)) for d, _, fs in os.walk(SOUNDS) for f in fs)
    nfiles = sum(len(sfx_files(e)) for e in SFX6)
    print(f'  Stage 6 adds {len(SFX6)} effect events / {nfiles} files ({size6 / 1024 / 1024:.2f} MB) and '
          f'{len(mus.MUSIC6)} tracks ({sizem / 1024 / 1024:.1f} MB); sounds folder {size / 1024 / 1024:.1f} MB; '
          f'{len(events)} events in sounds.json')
    print('STAGE 6 VERIFY OK' if ok else 'STAGE 6 VERIFY FAILED')
    return ok


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument('--only', help="'sfx', 'music' or one file stem (e.g. reactor, odyssey)")
    ap.add_argument('--verify', action='store_true', help='only verify existing files')
    ap.add_argument('--jobs', type=int, default=2)
    a = ap.parse_args()
    if not a.verify:
        mus = music_module()
        jobs = [('music', n) for n in mus.MUSIC6] + [('sfx', (e, f)) for e in SFX6 for f in sfx_files(e)]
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
        write_sounds_json()
        write_subtitles()
        if all(os.path.isfile(os.path.join(SOUNDS, 'music', t + '.ogg')) for t in all_tracks()):
            write_java_tracks()
    sys.exit(0 if verify() else 1)


if __name__ == '__main__':
    main()
