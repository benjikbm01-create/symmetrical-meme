"""Stage 5 music, imported by generate_audio_stage5.py: thirteen new original tracks (2.5-3.5 min each).

Same instruments and mastering as the earlier stages (generate_audio.py, _stage3.py, _stage4.py). New here:
  * motif development: each track has a short hand-written motif (scale-degree offsets and rhythm) that
    `develop()` states over the chord timeline phrase by phrase: it starts each statement on a chord tone near the
    centre of the register, lets long notes settle on chord tones, varies inner notes on later statements (seeded),
    and ends the last statement on the tonic. Chord progressions, keys, form and orchestration are hand-written.
  * arrangement curves: stems fade in and out over the form (`curve`), so tracks build, breathe and resolve instead
    of looping one texture.
  * a few new voices: marimba (Viridia), frame/taiko drums (Vulkar, danger), a steel-string-like guitar (Earth, Mars).

  track            place / use                     key, tempo     character
  home_ground      Earth                           G major 76      warm, nostalgic: guitar arpeggios, flute tune
  long_summer      Earth                           D major 70      rolled piano chords, strings, celesta answers
  tranquility      the Moon                        E minor 60      lonely, minimal: single piano notes, a 3-note motif
  safe_harbour     inside a habitat                Eb major 66     comfort: piano, vibraphone, soft heartbeat
  ignition         launch / ascent                 C minor 92      pulse that builds to horns and choir, then cruise
  long_haul        long travel                     A Dorian 84     steady motion: ping-pong plucks, kick, strings
  first_signal     discovery                       F Lydian 72     wonder: bell cascades, choir swell
  pressure_drop    danger (storms, low oxygen)     D Phrygian 100  low ostinato, drums, clock ticks, no tune
  canopy           Viridia                         A Lydian 88     organic, colourful: marimba 3-against-4, bird flute
  abyssal          Neridia                         C# minor 54     deep water: low pads, whale calls, glow
  prism_choir      Aetheris                        B Lydian 60     ethereal crystal: choir, glass, shimmer
  vulkar_forge     Vulkar                          D minor 72      dramatic, powerful: drums, horns, choir
  rust_and_stars   Mars (second surface track)     E Dorian 74     frontier: echoing guitar, horn, dust
"""
import zlib

import numpy as np

import generate_audio as ga
from generate_audio import (SR, TAU, ns, tl, smooth01, m2f, phase_of, place, rms_norm, lp, hp, bp, fft_filter,
                            bell, BELL_SOFT, BELL_GLASS, BELL_VIBE, pad_note, ep_note, pluck_note, flute_note,
                            sub_note, soft_kick, string_note, pingpong, Song, timeline, chord_at, render_bass,
                            wind_layer, thud)
from generate_audio_stage3 import render_pad_abs, dust_crackle
from generate_audio_stage4 import (BELL_METAL, BELL_CRYSTAL, BELL_CELESTA, bowed_metal, shimmer_tone, choir_note,
                                   horn_note, thunder, deep_pulse, whale_call, celesta_note, tuned_noise_pad,
                                   scatter, filter_stem, chord_tones, slow_noise)

MODES = {'major': [0, 2, 4, 5, 7, 9, 11], 'minor': [0, 2, 3, 5, 7, 8, 10], 'dorian': [0, 2, 3, 5, 7, 9, 10],
         'lydian': [0, 2, 4, 6, 7, 9, 11], 'mixolydian': [0, 2, 4, 5, 7, 9, 10], 'phrygian': [0, 1, 3, 5, 7, 8, 10]}


# ----------------------------------------------------------------------------------------------------------------------
# Helpers
# ----------------------------------------------------------------------------------------------------------------------
def scale(tonic, mode, lo=36, hi=96):
    return [m for m in range(lo, hi + 1) if (m - tonic) % 12 in MODES[mode]]


def prog(seq, beats, beat):
    """seq: chords (bass, voices); beats: one length or a list."""
    if not isinstance(beats, (list, tuple)):
        beats = [beats] * len(seq)
    return timeline([(b, v, n) for (b, v), n in zip(seq, beats)], beat)


def develop(song, tline, motif, starts, sc, center, tonic, vary=0.35, snap=2.0):
    """Motif statements -> [(beat, midi, beats)]. motif: [(beat offset, scale-degree offset, length in beats)]."""
    r = song.r
    out = []
    for k, b0 in enumerate(starts):
        _, voices = chord_at(tline, b0 * song.beat + 1e-6)
        cands = sorted({v + 12 * o for v in voices for o in range(-2, 4)}, key=lambda m: abs(m - center))
        start = cands[min(len(cands) - 1, int(r.integers(0, 2)))]
        idx = min(range(len(sc)), key=lambda i: abs(sc[i] - start))
        last = k == len(starts) - 1
        for j, (db, off, ln) in enumerate(motif):
            o = off
            if k > 0 and 0 < j < len(motif) - 1 and r.random() < vary:
                o += int(r.choice([-1, 1]))
            i = max(0, min(len(sc) - 1, idx + o))
            m = sc[i]
            if ln >= snap:
                _, vv = chord_at(tline, (b0 + db) * song.beat + 1e-6)
                tones = {v % 12 for v in vv}
                if m % 12 not in tones:
                    for d in (1, -1, 2, -2):
                        if (m + d) % 12 in tones and (m + d) in sc + [m + d]:
                            m += d
                            break
            if last and j == len(motif) - 1:
                m = min((x for x in sc if (x - tonic) % 12 == 0), key=lambda x: abs(x - m))
            out.append((b0 + db, m, ln))
    return out


def curve(points):
    """Piecewise-smooth level curve through (time s, level) points."""
    ts = np.array([p[0] for p in points], float)
    vs = np.array([p[1] for p in points], float)

    def f(t):
        t = np.asarray(t, float)
        i = np.clip(np.searchsorted(ts, t) - 1, 0, len(ts) - 2)
        x = np.clip((t - ts[i]) / np.maximum(ts[i + 1] - ts[i], 1e-9), 0, 1)
        return vs[i] + (vs[i + 1] - vs[i]) * smooth01(x)
    return f


def shape_stem(song, stem, f):
    buf = song.stems[stem][0]
    buf *= f(tl(song.n)).astype(np.float32)


def arp(song, stem, tline, pattern, step, inst, t_from=0.0, t_to=None, octs=(0, 1), level=None, pan=0.4, swing=0.0):
    """Arpeggio over the chord tones (sorted, extended by octaves), pattern indexes them; step in beats."""
    r = song.r
    t_to = song.dur - 6 if t_to is None else t_to
    k = 0
    t = t_from
    while t < t_to:
        _, voices = chord_at(tline, t + 1e-6)
        tones = sorted({v + 12 * o for v in voices for o in octs})
        m = tones[pattern[k % len(pattern)] % len(tones)]
        lvl = 1.0 if level is None else float(level(t))
        if lvl > 0.01:
            song.add(stem, inst(m2f(m), lvl * r.uniform(0.85, 1.0)), t + (swing * song.beat if k % 2 else 0)
                     + r.uniform(0, 0.006), pan=pan * np.sin(1.7 * k))
        k += 1
        t += step * song.beat


def rolled(song, stem, tline, hits=((0, 0.6),), inst=None, spread=0.03, upto=None):
    r = song.r
    for t0, d, bass, voices in tline:
        if upto is not None and t0 > upto:
            break
        for pb, vel in hits:
            if pb * song.beat >= d:
                continue
            for k, m in enumerate(sorted(voices)):
                sig = (inst or (lambda f, v: ep_note(r, f, 3 * song.beat, v)))(m2f(m), vel * r.uniform(0.9, 1.05))
                song.add(stem, sig, t0 + pb * song.beat + spread * k + r.uniform(0, 0.006), pan=-0.35 + 0.22 * k)


def guitar(r, f, vel=0.7, tau=1.4):
    y = pluck_note(r, f, 1.0, tau=tau, bright=0.62, nharm=14, length=tau * 3)
    y = fft_filter(y, lambda F: (1 + 0.6 * bp(F, 110, 0.5) + 0.4 * bp(F, 240, 0.5) + 0.2 * bp(F, 2800, 0.6))
                   * lp(F, 6500, 1), pad=0.02)
    return vel * y


def marimba(r, f, vel=0.7, length=1.8):
    y = bell(r, f, 0.55, [(1.0, 1.0, 1.0), (3.93, 0.32, 0.3), (9.2, 0.06, 0.1)], length=length)
    y += 0.25 * pluck_note(r, f, 1.0, tau=0.3, bright=0.3, nharm=3, length=length)
    return vel * y


def drum(r, f0=62.0, tau=0.38, slap=0.35):
    """Big frame / taiko-like drum: pitched skin thump, a skin slap and a little room."""
    y = thud(r, f0 * 1.7, f0, glide=0.025, tau=tau, noise_amt=0.55, noise_lp=700)
    m = ns(0.06)
    s = rms_norm(fft_filter(r.standard_normal(m), lambda F: bp(F, 1800, 1.0), pad=0.01)) * np.exp(-tl(m) / 0.012)
    y[:m] += slap * s / np.max(np.abs(s))
    return y


def tick(r, f=4200.0):
    m = ns(0.05)
    s = fft_filter(r.standard_normal(m), lambda F: bp(F, f, 0.5), pad=0.01) * np.exp(-tl(m) / 0.006)
    return s / np.max(np.abs(s))


def noise_bed(song, stem, gain_fn, seed=70, mod=None):
    buf = song.stem(stem, 0, 0)
    for ch in range(2):
        rr = np.random.default_rng(zlib.crc32(song.name.encode()) + seed + ch)
        nz = rms_norm(fft_filter(rr.standard_normal(song.n), gain_fn))
        if mod is not None:
            nz = nz * mod(tl(song.n), rr)
        buf[ch] += nz.astype(np.float32)


# ----------------------------------------------------------------------------------------------------------------------
# Earth
# ----------------------------------------------------------------------------------------------------------------------
def track_home_ground():
    """Earth: warm and nostalgic. G major at 76 bpm; fingerpicked guitar arpeggios, a soft string pad, a flute tune
    that comes back three times (the last time an octave up with the strings), a gentle bass and evening birds."""
    song = Song('home_ground', 182.0, bpm=76)
    r = song.r
    G = (43, [59, 62, 67, 71])
    Em = (40, [59, 62, 67, 71 - 1])
    C = (36, [60, 64, 67, 71])
    D = (38, [57, 62, 66, 69])
    Bm = (47, [59, 62, 66, 71])
    Am = (45, [60, 64, 67, 69])
    Dsus = (38, [57, 62, 67, 69])
    seq = [G, Em, C, D, G, Bm, C, Dsus, Em, C, G, D, Am, C, Dsus, D,
           G, Em, C, D, G, Bm, Am, Dsus, C, D, G, G]
    tline = prog(seq, 8, song.beat)
    song.stem('pad', -24, 0.45)
    song.stem('gtr', -20, 0.35)
    song.stem('bass', -25, 0.1)
    song.stem('flute', -20, 0.45)
    song.stem('strings', -25, 0.5)
    song.stem('air', -38, 0.3)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=7, bright=0.32, detune=6.0, voices=2,
                   spread=0.6)
    arp(song, 'gtr', tline, [0, 2, 1, 3, 2, 4, 3, 1], 0.5, lambda f, v: guitar(r, f, 0.55 * v, tau=1.3),
        t_from=0.0, t_to=song.dur - 8, octs=(-1, 0), pan=0.35,
        level=curve([(0, 0.7), (20, 0.85), (120, 1.0), (165, 0.6), (176, 0.0)]))
    render_bass(song, 'bass', tline, octave=0, attack=0.6, release=1.5)
    sc = scale(67, 'major', 60, 88)
    MOT = [(0, 0, 1), (1, 1, 1), (2, 2, 2), (4, 4, 1.5), (5.5, 3, 0.5), (6, 2, 2),
           (8, 1, 1), (9, 2, 1), (10, 0, 2), (12, -1, 1), (13, 0, 3)]
    mel = develop(song, tline, MOT, [32, 48, 64, 80, 128, 144, 160, 176], sc, 74, 67, vary=0.3)
    for b, m, ln in mel:
        up = 12 if b >= 160 else 0
        song.add('flute', flute_note(r, m2f(m + up), ln * song.beat, attack=0.18, release=0.9, vib=0.004,
                                     breath=0.06), b * song.beat, pan=-0.1)
    for b, m, ln in mel:
        if b >= 144:
            song.add('strings', string_note(r, m2f(m - 12), ln * song.beat + 0.3, attack=0.6, release=1.6),
                     b * song.beat, pan=0.3)
    wind_layer(song, 'air', base=900, depth=0.6, gain_lp=5000, seeds=(31, 32))
    return song.render(rt60=3.2), 'Home Ground'


def track_long_summer():
    """Earth: the long-summer memory. D major/Mixolydian at 70 bpm; rolled soft piano chords, a warm string choir that
    swells in the middle, a celesta answering the piano's tune, a soft bass."""
    song = Song('long_summer', 186.0, bpm=70)
    r = song.r
    D = (38, [57, 62, 66, 69])
    C = (36, [55, 60, 64, 67])
    G = (43, [55, 59, 62, 67])
    Bm7 = (35, [54, 57, 62, 66])
    Em7 = (40, [55, 59, 62, 66])
    A = (45, [57, 61, 64, 69])
    Fsm = (42, [57, 61, 66, 69])
    seq = [D, C, G, D, Bm7, Em7, G, A, D, C, G, D, Bm7, Fsm, G, A,
           Em7, G, D, Bm7, G, A, D, C, G, D]
    tline = prog(seq, [8] * 25 + [12], song.beat)
    song.stem('piano', -20, 0.4)
    song.stem('pad', -26, 0.5)
    song.stem('strings', -24, 0.55)
    song.stem('bass', -25, 0.1)
    song.stem('lead', -21, 0.45)
    song.stem('celesta', -25, 0.6)
    rolled(song, 'piano', tline, hits=((0, 0.6), (3, 0.38), (5.5, 0.32)))
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=5, bright=0.3, detune=5.0, voices=2)
    for t0, d, bass, voices in tline:
        if 55 < t0 < 140:
            for k, m in enumerate(sorted(voices)[1:]):
                song.add('strings', string_note(r, m2f(m), d + 0.5, attack=2.0, release=2.5), t0, pan=-0.5 + 0.5 * k)
    shape_stem(song, 'strings', curve([(0, 0), (55, 0), (75, 1), (125, 1), (145, 0)]))
    render_bass(song, 'bass', tline, attack=0.5, release=1.6)
    sc = scale(62, 'mixolydian', 62, 90)
    MOT = [(0, 4, 1.5), (1.5, 3, 0.5), (2, 2, 1), (3, 0, 1), (4, 1, 2), (6, -1, 2),
           (8, 0, 1), (9, 2, 1), (10, 4, 1), (11, 5, 1), (12, 4, 4)]
    mel = develop(song, tline, MOT, [16, 32, 64, 96, 128, 160, 176, 192], sc, 76, 62, vary=0.3)
    for b, m, ln in mel:
        song.add('lead', ep_note(r, m2f(m), ln * song.beat + 0.5, 0.7), b * song.beat, pan=0.15)
    for b, m, ln in mel:                                                   # the celesta answers a bar later
        if ln >= 2 and 30 < b < 200:
            song.add('celesta', celesta_note(r, m2f(m + 12), 0.6, length=3.0), (b + 2) * song.beat, pan=-0.4)
    return song.render(rt60=3.4), 'Long Summer'


# ----------------------------------------------------------------------------------------------------------------------
# Moon, habitat
# ----------------------------------------------------------------------------------------------------------------------
def track_tranquility():
    """Moon: lonely and minimal. E minor at 60 bpm; single soft piano notes with long silences between them, a
    three-note motif (B, G, E) that returns in different registers, a low drone that changes only twice, thin wind."""
    song = Song('tranquility', 182.0, bpm=60)
    r = song.r
    Em = (28, [55, 59, 62, 66])
    Cmaj7 = (24, [55, 59, 64, 67])
    Am9 = (33, [55, 59, 60, 64])
    Bsus = (35, [54, 59, 64, 66])
    seq = [Em, Em, Cmaj7, Em, Am9, Em, Cmaj7, Bsus, Em, Em, Cmaj7, Am9, Em, Bsus, Em]
    tline = prog(seq, [12] * 14 + [8], song.beat)
    song.stem('drone', -27, 0.4)
    song.stem('piano', -20, 0.7)
    song.stem('high', -30, 0.9)
    song.stem('wind', -33, 0.25)
    render_pad_abs(song, 'drone', tline, attack=6.0, release=6.0, nharm=4, bright=0.22, detune=4.0, voices=2,
                   octave=-1, spread=0.4)
    render_bass(song, 'drone', tline, octave=1, attack=4.0, release=5.0)
    MOT = [(71, 0), (67, 1.5), (64, 3)]
    starts = [8, 30, 52, 80, 104, 128, 150]
    for k, b0 in enumerate(starts):
        sh = [0, 12, 0, -12, 12, 0, 0][k]
        for m, db in MOT:
            song.add('piano', ep_note(r, m2f(m + sh), 4.0, 0.55), (b0 + db) * song.beat, pan=-0.2 + 0.1 * k)
        if k in (2, 4, 5):                                                # an answer, different each time
            ans = [[66, 69], [74, 71, 67], [62, 66, 64]][[2, 4, 5].index(k)]
            for j, m in enumerate(ans):
                song.add('piano', ep_note(r, m2f(m), 4.0, 0.42), (b0 + 7 + 2 * j) * song.beat, pan=0.25)
    scatter(song, 'high', tline, 14.0, 160.0, (9.0, 16.0), (79, 91),
            lambda f: bell(r, f, 1.6, BELL_GLASS, length=6.0), gain=(0.35, 0.7), pan=0.9)
    wind_layer(song, 'wind', base=500, depth=0.8, gain_lp=2500, seeds=(51, 52))
    return song.render(rt60=6.0), 'Tranquility'


def track_safe_harbour():
    """Inside a habitat: comfort. E-flat major at 66 bpm; warm piano chords, a vibraphone tune, soft heartbeat kick,
    a round bass and a faint room tone (the air handler of a home)."""
    song = Song('safe_harbour', 184.0, bpm=66)
    r = song.r
    Eb = (39, [55, 58, 62, 65])
    Ab = (44, [56, 60, 63, 67])
    Fm7 = (41, [56, 60, 63, 65])
    Bb = (46, [53, 58, 62, 65])
    Cm7 = (36, [55, 58, 63, 67])
    Gm7 = (43, [55, 58, 62, 65])
    Absus = (44, [55, 58, 63, 65])
    seq = [Eb, Ab, Fm7, Bb, Eb, Cm7, Ab, Bb, Gm7, Cm7, Fm7, Bb, Eb, Ab, Absus, Bb,
           Cm7, Gm7, Ab, Eb, Fm7, Bb, Eb, Eb]
    tline = prog(seq, [8] * 23 + [12], song.beat)
    song.stem('piano', -20, 0.4)
    song.stem('pad', -25, 0.5)
    song.stem('vibes', -22, 0.5)
    song.stem('bass', -24, 0.1)
    song.stem('kick', -31, 0.05)
    song.stem('room', -42, 0.0)
    rolled(song, 'piano', tline, hits=((0, 0.58), (4, 0.4)))
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=6, bright=0.3, detune=5.0, voices=2)
    for t0, d, bass, voices in tline:
        song.add('bass', sub_note(r, m2f(bass + 12), min(d, 7 * song.beat), attack=0.1, release=1.0), t0)
    for k in range(int(song.dur / song.beat)):
        t = k * song.beat
        lvl = float(curve([(0, 0), (30, 0), (40, 1), (150, 1), (165, 0)])(t))
        if lvl > 0.02 and k % 2 == 0:
            song.add('kick', soft_kick(r, 64, 44), t, gain=lvl * (1.0 if k % 8 == 0 else 0.6))
    sc = scale(63, 'major', 63, 91)
    MOT = [(0, 0, 1), (1, 2, 1), (2, 4, 2), (4, 5, 1), (5, 4, 1), (6, 2, 2),
           (8, 3, 1), (9, 2, 1), (10, 1, 1), (11, 2, 1), (12, 0, 4)]
    mel = develop(song, tline, MOT, [24, 40, 72, 88, 120, 136, 160, 176], sc, 75, 63, vary=0.35)
    for b, m, ln in mel:
        sig = bell(r, m2f(m), 1.4, BELL_VIBE, length=max(3.0, ln * song.beat + 1.5))
        sig *= 1 + 0.25 * np.sin(TAU * 4.4 * tl(len(sig)))
        song.add('vibes', sig, b * song.beat, pan=0.2)
    noise_bed(song, 'room', lambda f: lp(f, 380, 2) * hp(f, 50, 1), seed=90)
    return song.render(rt60=3.0), 'Safe Harbour'


# ----------------------------------------------------------------------------------------------------------------------
# Travel and cues
# ----------------------------------------------------------------------------------------------------------------------
def track_ignition():
    """Launch: C minor at 92 bpm. A pulsing eighth-note ostinato starts alone and gathers strings, drums and horns;
    the climax turns to E-flat major with a wordless choir (the craft breaks free), then a calm cruising coda."""
    song = Song('ignition', 166.0, bpm=92)
    r = song.r
    Cm = (36, [55, 60, 63, 67])
    Ab = (32, [56, 60, 63, 68])
    Fm = (41, [56, 60, 65, 68])
    G = (43, [55, 59, 62, 67])
    Bb = (34, [53, 58, 62, 65])
    Eb = (39, [55, 58, 63, 67])
    Absus = (32, [56, 58, 63, 68])
    Bbsus = (34, [53, 58, 60, 65])
    seq = ([Cm, Cm, Ab, Ab, Fm, Fm, G, G] + [Cm, Ab, Fm, G, Cm, Ab, Bb, G]
           + [Eb, Bb, Ab, Bb, Eb, Bb, Absus, Bbsus] + [Eb, Ab, Eb, Bb, Eb, Eb])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)            # two bars each
    song.stem('ost', -22, 0.3)
    song.stem('pad', -24, 0.45)
    song.stem('bass', -23, 0.1)
    song.stem('drums', -24, 0.15)
    song.stem('strings', -22, 0.5)
    song.stem('horns', -21, 0.45)
    song.stem('choir', -23, 0.6)
    climax = tline[16][0]
    level = curve([(0, 0.55), (40, 0.8), (climax, 1.0), (climax + 40, 0.9), (song.dur - 22, 0.45),
                   (song.dur - 8, 0.0)])
    arp(song, 'ost', tline, [0, 2, 1, 3, 0, 2, 1, 4], 0.5, lambda f, v: pluck_note(r, f, v, tau=0.35, bright=0.5,
                                                                                    length=1.2),
        octs=(0, 1), level=level, pan=0.25)
    render_pad_abs(song, 'pad', tline, attack=2.5, release=3.0, nharm=7, bright=0.38, detune=7.0, voices=2)
    shape_stem(song, 'pad', curve([(0, 0.4), (30, 1.0), (song.dur, 1.0)]))
    render_bass(song, 'bass', tline, attack=0.3, release=1.0)
    for k in range(int((song.dur - 20) / song.beat)):
        t = k * song.beat
        lvl = float(curve([(0, 0), (20, 0), (40, 0.7), (climax, 1.0), (song.dur - 30, 0.8), (song.dur - 20, 0)])(t))
        if lvl > 0.02:
            if k % 4 == 0:
                song.add('drums', drum(r, 58, tau=0.32), t, gain=lvl)
            elif k % 4 == 2:
                song.add('drums', drum(r, 72, tau=0.2, slap=0.5), t, gain=0.55 * lvl)
            if k % 2 == 1 and t > climax - 20:
                song.add('drums', 0.25 * tick(r, 5200), t, gain=lvl)
    for t0, d, bass, voices in tline:
        if 40 < t0 < song.dur - 25:
            top = max(voices)
            song.add('strings', string_note(r, m2f(top + 12), d + 0.2, attack=0.8, release=1.5), t0, pan=0.4)
            song.add('strings', string_note(r, m2f(sorted(voices)[1]), d + 0.2, attack=0.8, release=1.5), t0,
                     pan=-0.4)
    shape_stem(song, 'strings', curve([(0, 0), (40, 0), (60, 0.8), (climax, 1.0), (song.dur - 25, 0.7),
                                       (song.dur - 15, 0)]))
    HORN = [(0, 67, 6), (6, 70, 2), (8, 75, 8), (16, 74, 4), (20, 70, 4), (24, 72, 8),
            (32, 67, 6), (38, 70, 2), (40, 79, 8), (48, 77, 4), (52, 74, 4), (56, 75, 8)]
    for b, m, ln in HORN:
        song.add('horns', horn_note(r, m2f(m - 12), ln * song.beat / 2 * 1.0 + 0.3, attack=0.5, release=1.6),
                 climax + b * song.beat / 2, pan=-0.15)
    for t0, d, bass, voices in tline:
        if climax <= t0 < song.dur - 20:
            song.add('choir', choir_note(r, m2f(sorted(voices)[2]), d + 0.4, attack=1.5, release=2.5,
                                         vowels=('oo', 'ah')), t0)
    return song.render(rt60=3.6), 'Ignition'


def track_long_haul():
    """Long travel: A Dorian at 84 bpm. A steady ping-pong pluck in 7-step groups against the 4/4 bar, a soft pulse,
    a pad that drifts brighter and darker, a slow string melody; it moves without ever arriving, until the end."""
    song = Song('long_haul', 230.0, bpm=84)
    r = song.r
    Am9 = (33, [55, 59, 60, 64])
    D9 = (38, [54, 57, 60, 64])
    Fmaj7 = (41, [57, 60, 64, 65])
    G6 = (43, [55, 59, 62, 64])
    Em7 = (40, [55, 59, 62, 67])
    Cmaj7 = (36, [55, 59, 64, 67])
    Bm7b5 = (35, [57, 59, 62, 65])
    Esus = (40, [57, 59, 64, 66])
    seq = ([Am9, D9, Am9, D9, Fmaj7, G6, Am9, Esus] * 2 + [Fmaj7, Cmaj7, G6, D9, Em7, Am9, Bm7b5, Esus]
           + [Am9, D9, Fmaj7, G6, Am9, D9, Fmaj7, Esus] + [Am9, D9, Cmaj7, G6, Fmaj7, Esus, Am9])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)
    song.stem('pluck', -23, 0.35)
    song.stem('pad', -23, 0.5)
    song.stem('sub', -25, 0.1)
    song.stem('pulse', -29, 0.05)
    song.stem('lead', -22, 0.5)
    song.stem('stars', -34, 0.9)
    lvl = curve([(0, 0.5), (20, 1.0), (song.dur - 20, 0.8), (song.dur - 8, 0.0)])
    plk = np.zeros((2, song.n))
    tmp = Song('long_haul_tmp', song.dur, bpm=84)
    tmp.stem('p', 0, 0)
    arp(tmp, 'p', tline, [0, 3, 1, 4, 2, 5, 3], 0.5, lambda f, v: pluck_note(r, f, v, tau=0.45, bright=0.45,
                                                                               length=1.4),
        octs=(0, 1), level=lvl, pan=0.1)
    plk += tmp.stems['p'][0]
    song.stems['pluck'][0] += pingpong(plk, song.beat * 0.75, fb=0.4, taps=5, lpf=3500).astype(np.float32)

    def bright(tt):
        return 0.3 + 0.1 * np.sin(TAU * tt / 61.0) + 0.05 * np.sin(TAU * tt / 23.0)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=8, detune=7.0, voices=3, bright_curve=bright)
    render_bass(song, 'sub', tline, attack=1.0, release=1.5)
    for k in range(int(song.dur / song.beat)):
        t = k * song.beat
        g = float(lvl(t)) * float(curve([(0, 0), (24, 0), (34, 1), (song.dur, 1)])(t))
        if g > 0.02 and k % 2 == 0:
            song.add('pulse', soft_kick(r, 70, 45), t, gain=g)
    sc = scale(57, 'dorian', 57, 84)
    MOT = [(0, 0, 3), (3, 1, 1), (4, 2, 4), (8, 4, 2), (10, 3, 2), (12, 1, 4)]
    mel = develop(song, tline, MOT, [32, 48, 96, 112, 160, 176, 224, 240], sc, 69, 57, vary=0.4)
    for b, m, ln in mel:
        song.add('lead', string_note(r, m2f(m), ln * song.beat + 0.3, attack=0.9, release=1.8), b * song.beat,
                 pan=-0.1)
    scatter(song, 'stars', tline, 10.0, song.dur - 15, (4.0, 9.0), (81, 96),
            lambda f: bell(r, f, 1.2, BELL_GLASS, length=4.0), gain=(0.35, 0.75), pan=0.9)
    return song.render(rt60=4.2), 'Long Haul'


def track_first_signal():
    """Discovery: F Lydian at 72 bpm. A sense of wonder: shimmering glass-bell cascades on the raised fourth, a slowly
    opening choir, a celesta line that climbs a little higher each time, and a warm resolution at the end."""
    song = Song('first_signal', 162.0, bpm=72)
    r = song.r
    F = (41, [57, 60, 64, 67])
    G_F = (41, [59, 62, 67, 69])            # G/F: the Lydian colour
    Am7 = (45, [57, 60, 64, 67])
    Dm9 = (38, [57, 60, 64, 65])
    Bbmaj7 = (46, [57, 62, 65, 69])
    C = (48, [55, 60, 64, 67])
    seq = [F, G_F, F, G_F, Am7, G_F, Dm9, C, F, G_F, Bbmaj7, C, Am7, Dm9, G_F, C, F, G_F, Am7, Dm9, G_F, C, F]
    tline = prog(seq, [8] * 22 + [12], song.beat)
    song.stem('pad', -23, 0.55)
    song.stem('choir', -24, 0.6)
    song.stem('bells', -24, 0.85)
    song.stem('celesta', -22, 0.6)
    song.stem('sub', -26, 0.1)
    render_pad_abs(song, 'pad', tline, attack=3.5, release=4.0, nharm=6, bright=0.33, detune=6.0, voices=2)
    render_bass(song, 'sub', tline, attack=2.0, release=3.0)
    for t0, d, bass, voices in tline:
        if t0 > 25:
            for j, m in enumerate(sorted(voices)[1:3]):
                song.add('choir', choir_note(r, m2f(m), d + 0.3, attack=2.5, release=3.0, vowels=('oo', 'ah')), t0,
                         pan=-0.4 + 0.8 * j)
    shape_stem(song, 'choir', curve([(0, 0), (25, 0), (60, 0.7), (125, 1.0), (150, 0.6), (160, 0)]))
    for k, t0 in enumerate(np.arange(6.0, song.dur - 14, 13.3)):            # cascades
        cands = chord_tones(tline, t0 + 1e-6, 79, 100)
        if k % 2:
            cands = cands[::-1]
        for j, m in enumerate(cands[:7]):
            song.add('bells', bell(r, m2f(m), 1.4, BELL_GLASS, length=4.5), t0 + 0.09 * j,
                     pan=-0.8 + 1.6 * j / 6 * (1 if k % 2 == 0 else -1), gain=0.8 - 0.06 * j)
    sc = scale(65, 'lydian', 65, 96)
    MOT = [(0, 0, 1), (1, 1, 1), (2, 3, 2), (4, 4, 1), (5, 6, 3)]
    starts = [16, 32, 48, 64, 80, 96, 112, 128, 144, 160, 176]
    mel = develop(song, tline, MOT, starts, sc, 76, 65, vary=0.25)
    for b, m, ln in mel:
        up = 12 if b >= 96 else 0
        song.add('celesta', celesta_note(r, m2f(m + up), 0.7, length=max(3.0, ln * song.beat + 2)), b * song.beat,
                 pan=0.2)
    return song.render(rt60=5.0), 'First Signal'


def track_pressure_drop():
    """Danger: D Phrygian at 100 bpm. No tune, only pressure: a low muted ostinato on D and E-flat, frame drums that
    gather, a ticking clock, dissonant string clusters swelling, a distant metallic toll. Tension that never quite
    breaks, then thins out."""
    song = Song('pressure_drop', 176.0, bpm=100)
    r = song.r
    Dm = (26, [50, 53, 57, 62])
    Eb = (27, [51, 55, 58, 63])
    Bbm = (34, [49, 53, 58, 61])
    Csus = (36, [50, 55, 60, 62])
    seq = [Dm, Dm, Eb, Dm, Dm, Bbm, Csus, Dm] * 4 + [Dm, Eb, Dm, Dm]
    tline = prog(seq, 8, song.beat)
    song.stem('ost', -21, 0.2)
    song.stem('drone', -24, 0.35)
    song.stem('drums', -25, 0.15)
    song.stem('clock', -31, 0.2)
    song.stem('cluster', -25, 0.55)
    song.stem('toll', -27, 0.8)
    lvl = curve([(0, 0.6), (30, 0.8), (90, 1.0), (140, 1.0), (162, 0.4), (171, 0.0)])
    for k in range(int((song.dur - 6) / (song.beat / 2))):
        t = k * song.beat / 2
        bass, voices = chord_at(tline, t + 1e-6)
        m = bass + 24 + [0, 0, 12, 0, 1, 0, 12, 0][k % 8]
        g = float(lvl(t)) * (1.0 if k % 2 == 0 else 0.6)
        song.add('ost', pluck_note(r, m2f(m), g, tau=0.18, bright=0.35, nharm=6, length=0.6), t)
    render_pad_abs(song, 'drone', tline, attack=4.0, release=4.0, nharm=6, bright=0.25, detune=9.0, voices=2)
    for k in range(int((song.dur - 10) / song.beat)):
        t = k * song.beat
        g = float(curve([(0, 0), (20, 0), (40, 0.6), (95, 1.0), (150, 0.9), (164, 0)])(t))
        if g < 0.02:
            continue
        if k % 8 in (0, 3, 6):
            song.add('drums', drum(r, 52, tau=0.35), t, gain=g)
        if k % 16 == 14 and t > 60:
            song.add('drums', drum(r, 66, tau=0.2, slap=0.6), t + song.beat / 2, gain=0.7 * g)
        song.add('clock', tick(r, 3800 if k % 2 else 4600), t, gain=0.6 * g)
    for t0 in np.arange(24.0, song.dur - 20, 16.0):
        root = chord_at(tline, t0 + 1e-6)[0] + 36
        for j, iv in enumerate([0, 1, 6, 11]):
            song.add('cluster', string_note(r, m2f(root + iv), 7.0, attack=3.5, release=3.0), t0, pan=-0.6 + 0.4 * j)
    for t0 in (35.0, 75.0, 115.0):
        song.add('toll', bell(r, m2f(50), 3.0, BELL_METAL, length=9.0), t0, pan=0.3)
    return song.render(rt60=3.8), 'Pressure Drop'


# ----------------------------------------------------------------------------------------------------------------------
# The alien worlds
# ----------------------------------------------------------------------------------------------------------------------
def track_canopy():
    """Viridia: organic and colourful. A Lydian at 88 bpm; two marimbas in 3 against 4, a lush pad, a bird-like flute
    with trills, bubbling bass plucks, and bright little chimes like insects in the light."""
    song = Song('canopy', 182.0, bpm=88)
    r = song.r
    A = (33, [56, 61, 64, 68])
    B_A = (33, [59, 63, 66, 71])           # B/A: Lydian
    Fsm9 = (42, [56, 61, 64, 68])
    Dmaj7 = (38, [57, 61, 64, 66])
    E = (40, [56, 59, 64, 71])
    Csm7 = (37, [56, 59, 64, 68])
    Gmaj7 = (43, [59, 62, 66, 67])         # borrowed: a sudden green shade
    seq = ([A, B_A, A, B_A, Fsm9, Dmaj7, E, E] + [A, B_A, Csm7, Fsm9, Dmaj7, Gmaj7, E, E]
           + [Fsm9, Dmaj7, A, B_A, Csm7, Dmaj7, Gmaj7, E] + [A, B_A, A, B_A, Dmaj7, E, A, A])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)
    song.stem('mar1', -23, 0.35)
    song.stem('mar2', -25, 0.4)
    song.stem('pad', -24, 0.5)
    song.stem('bass', -24, 0.1)
    song.stem('flute', -21, 0.45)
    song.stem('chimes', -32, 0.9)
    lvl = curve([(0, 0.6), (15, 1.0), (song.dur - 18, 0.9), (song.dur - 6, 0.0)])
    arp(song, 'mar1', tline, [0, 2, 4, 1, 3, 5, 2, 4], 0.5, lambda f, v: marimba(r, f, v), octs=(0, 1), level=lvl,
        pan=0.5)
    arp(song, 'mar2', tline, [4, 2, 0], 2 / 3, lambda f, v: marimba(r, f, 0.8 * v, length=1.4), octs=(1,),
        t_from=8 * song.beat, level=curve([(0, 0), (20, 0), (30, 1), (song.dur - 18, 0.8), (song.dur - 8, 0)]),
        pan=-0.6)
    render_pad_abs(song, 'pad', tline, attack=2.5, release=3.0, nharm=8, bright=0.42, detune=8.0, voices=3)
    for t0, d, bass, voices in tline:
        for pb in (0, 1.5, 3, 4.5, 6):
            if pb * song.beat < d and t0 > 10:
                song.add('bass', pluck_note(r, m2f(bass + 12 + (7 if pb in (3, 6) else 0)), 0.8, tau=0.5, bright=0.3,
                                            nharm=6, length=1.6), t0 + pb * song.beat)
    shape_stem(song, 'bass', lvl)
    sc = scale(69, 'lydian', 69, 96)
    MOT = [(0, 4, 0.5), (0.5, 5, 0.5), (1, 4, 1), (2, 2, 1), (3, 3, 1), (4, 1, 2), (6, 4, 0.5), (6.5, 6, 1.5)]
    mel = develop(song, tline, MOT, [32, 40, 48, 64, 96, 104, 112, 160, 168, 176, 240], sc, 81, 69, vary=0.4)
    for b, m, ln in mel:
        song.add('flute', flute_note(r, m2f(m), ln * song.beat, attack=0.06, release=0.6, vib=0.006, breath=0.08),
                 b * song.beat, pan=0.1)
        if ln >= 1.5 and r.random() < 0.5:                                        # a trill on long notes
            for j in range(4):
                song.add('flute', flute_note(r, m2f(m + (2 if j % 2 else 0)), 0.09, attack=0.01, release=0.08,
                                             breath=0.05), (b + ln - 0.5) * song.beat + 0.09 * j, pan=0.1, gain=0.6)
    scatter(song, 'chimes', tline, 4.0, song.dur - 10, (1.0, 3.0), (88, 103),
            lambda f: bell(r, f, 0.5, BELL_GLASS, length=2.0), gain=(0.3, 0.7), pan=0.95)
    return song.render(rt60=3.0), 'Canopy'


def track_abyssal():
    """Neridia: deep underwater. C# minor at 54 bpm; low-passed pads moving like slow currents, deep pulses, distant
    whale-like calls on chord tones, a soft 'oo' choir far above, and bioluminescent celesta drops that flicker on."""
    song = Song('abyssal', 206.0, bpm=54)
    r = song.r
    Csm = (25, [52, 56, 59, 63])
    Amaj7 = (33, [52, 56, 61, 64])
    Esus = (28, [52, 57, 59, 64])
    Fsm9 = (30, [52, 56, 57, 61])
    Bsus = (35, [52, 54, 59, 61])
    Gsm = (32, [54, 56, 59, 63])
    seq = [Csm, Amaj7, Esus, Fsm9, Csm, Gsm, Amaj7, Bsus, Csm, Fsm9, Amaj7, Esus, Gsm, Csm, Amaj7, Bsus, Csm, Csm]
    tline = prog(seq, [10] * 17 + [12], song.beat)
    song.stem('pad', -21, 0.5)
    song.stem('low', -25, 0.3)
    song.stem('pulse', -27, 0.2)
    song.stem('whale', -25, 0.8)
    song.stem('choir', -30, 0.8)
    song.stem('glow', -28, 0.9)
    render_pad_abs(song, 'pad', tline, attack=5.0, release=6.0, nharm=8, detune=9.0, voices=3, spread=0.7,
                   drift=0.004, bright_curve=lambda tt: 0.32 + 0.06 * np.sin(TAU * tt / 47.0))
    filter_stem(song, 'pad', lambda f: lp(f, 1100, 2))
    render_bass(song, 'low', tline, attack=4.0, release=5.0)
    for t in np.arange(4.0, song.dur - 10, 4 * song.beat):
        song.add('pulse', deep_pulse(r, 41.0), t + r.uniform(0, 0.05))
    shape_stem(song, 'pulse', curve([(0, 0.5), (40, 1.0), (song.dur - 20, 0.8), (song.dur - 8, 0)]))
    for k, t0 in enumerate([22.0, 61.0, 98.0, 137.0, 165.0]):
        tones = chord_tones(tline, t0 + 1e-6, 44, 64)
        path = [tones[(k + j * 2) % len(tones)] for j in range(4)]
        song.add('whale', whale_call(r, path, 6.0 + k % 2), t0, pan=r.uniform(-0.7, 0.7))
    filter_stem(song, 'whale', lambda f: lp(f, 1400, 2))
    for t0, d, bass, voices in tline:
        if 40 < t0 < song.dur - 20:
            song.add('choir', choir_note(r, m2f(max(voices) + 12), d + 0.5, attack=4.0, release=4.0,
                                         vowels=('oo', 'oo')), t0, pan=0.3)
    scatter(song, 'glow', tline, 10.0, song.dur - 14, (2.0, 6.0), (76, 92),
            lambda f: celesta_note(r, f, 0.6, length=3.0), gain=(0.3, 0.7), pan=0.85)
    filter_stem(song, 'glow', lambda f: lp(f, 3500, 1))
    return song.render(rt60=6.5), 'Abyssal'


def track_prism_choir():
    """Aetheris: ethereal and crystalline. B Lydian at 60 bpm; a slowly turning wordless choir, glass bells in
    ping-pong arpeggios, shimmering high tones and bowed crystal; it floats and never settles until the end."""
    song = Song('prism_choir', 180.0, bpm=60)
    r = song.r
    B = (35, [63, 66, 70, 73])
    Cs_B = (35, [61, 65, 68, 73])          # C#/B
    Gsm9 = (44, [63, 66, 70, 71])
    Emaj7s11 = (40, [63, 68, 70, 71])
    Fs = (42, [61, 66, 70, 73])
    Dsm7 = (39, [61, 63, 66, 70])
    seq = [B, Cs_B, B, Cs_B, Gsm9, Emaj7s11, Fs, Cs_B, Dsm7, Gsm9, Emaj7s11, Cs_B, B, Cs_B, Emaj7s11, Fs, B]
    tline = prog(seq, [10] * 16 + [14], song.beat)
    song.stem('choir', -21, 0.6)
    song.stem('glass', -24, 0.6)
    song.stem('shimmer', -30, 0.6)
    song.stem('bowed', -28, 0.6)
    song.stem('sub', -28, 0.1)
    for t0, d, bass, voices in tline:
        for j, m in enumerate(sorted(voices)):
            song.add('choir', choir_note(r, m2f(m - 12 if j == 0 else m), d + 0.5, attack=3.0, release=3.5,
                                         vowels=('oo', 'ah') if j % 2 else ('ah', 'oh'), voices=2),
                     max(0.0, t0 - 0.4), pan=-0.6 + 0.4 * j)
    shape_stem(song, 'choir', curve([(0, 0.6), (30, 1.0), (song.dur - 15, 0.9), (song.dur, 0.7)]))
    tmp = Song('prism_tmp', song.dur, bpm=60)
    tmp.stem('g', 0, 0)
    arp(tmp, 'g', tline, [0, 2, 4, 6, 5, 3, 1], 0.5, lambda f, v: bell(r, f, 1.2, BELL_CRYSTAL, length=3.0) * v,
        t_from=12.0, octs=(1, 2), level=curve([(0, 0), (12, 0), (25, 0.8), (90, 1.0), (125, 0.5), (140, 1.0),
                                                 (song.dur - 12, 0.6), (song.dur - 6, 0)]), pan=0.0)
    song.stems['glass'][0] += pingpong(tmp.stems['g'][0], 0.75, fb=0.45, taps=6, lpf=6000).astype(np.float32)
    for k, (t0, d, bass, voices) in enumerate(tline):
        top = max(voices)
        song.add('shimmer', shimmer_tone(r, m2f(top + 12), d + 1.0, attack=3.0, release=4.0, depth=0.0018),
                 t0 + 0.5, pan=-0.6 if k % 2 else 0.6)
        if k % 3 == 0:
            song.add('bowed', bowed_metal(r, m2f(bass + 36), d * 1.5, attack=4.0, release=5.0), t0 + 1.0,
                     pan=r.uniform(-0.4, 0.4))
    render_bass(song, 'sub', tline, attack=3.0, release=4.0)
    return song.render(rt60=7.0), 'Prism Choir'


def track_vulkar_forge():
    """Vulkar: dramatic and powerful. D minor at 72 bpm; big drums in a heavy 3+3+2 pattern, low horns stating a
    rising theme, a full choir on 'ah', string ostinato, distant thunder; a heroic turn to B-flat and F in the middle."""
    song = Song('vulkar_forge', 170.0, bpm=72)
    r = song.r
    Dm = (26, [50, 57, 62, 65])
    Bb = (34, [50, 58, 62, 65])
    C = (36, [52, 55, 60, 64])
    A = (33, [49, 57, 61, 64])
    Gm = (31, [50, 55, 58, 62])
    F = (29, [48, 57, 60, 65])
    seq = [Dm, Dm, Bb, C, Dm, Gm, A, A, Dm, Bb, F, C, Bb, Gm, A, A, Bb, F, C, Dm, Bb, C, Dm, Dm]
    tline = prog(seq, [8] * 23 + [12], song.beat)
    song.stem('drums', -20, 0.2)
    song.stem('strings', -23, 0.35)
    song.stem('horns', -20, 0.45)
    song.stem('choir', -22, 0.55)
    song.stem('pad', -26, 0.4)
    song.stem('sub', -24, 0.1)
    song.stem('thunder', -30, 0.3)
    lvl = curve([(0, 0.5), (25, 0.8), (60, 1.0), (140, 1.0), (156, 0.5), (166, 0.0)])
    for k in range(int((song.dur - 8) / (song.beat / 2))):
        t = k * song.beat / 2
        g = float(lvl(t))
        if k % 8 in (0, 3, 6):
            song.add('drums', drum(r, 48 if k % 8 == 0 else 56, tau=0.45), t, gain=g * (1.0 if k % 8 == 0 else 0.7))
        if k % 16 == 15 and t > 30:
            song.add('drums', drum(r, 75, tau=0.18, slap=0.7), t, gain=0.6 * g)
    arp(song, 'strings', tline, [0, 1, 0, 2, 0, 1, 0, 3], 0.5,
        lambda f, v: string_note(r, f, 0.22, attack=0.03, release=0.15) * v, octs=(0,),
        t_from=16 * song.beat, level=lvl, pan=0.3)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.0, nharm=8, bright=0.35, detune=8.0, voices=2,
                   octave=-1)
    render_bass(song, 'sub', tline, attack=0.8, release=1.5)
    sc = scale(62, 'minor', 45, 74)
    MOT = [(0, 0, 2), (2, 2, 1), (3, 4, 1), (4, 5, 3), (7, 4, 1), (8, 3, 2), (10, 2, 2), (12, 0, 4)]
    mel = develop(song, tline, MOT, [32, 48, 64, 80, 128, 144, 160, 176], sc, 57, 62, vary=0.25)
    for b, m, ln in mel:
        song.add('horns', horn_note(r, m2f(m), ln * song.beat + 0.2, attack=0.35, release=1.4), b * song.beat,
                 pan=-0.1)
        if b >= 128:
            song.add('horns', horn_note(r, m2f(m - 12), ln * song.beat + 0.2, attack=0.35, release=1.4),
                     b * song.beat, pan=0.2, gain=0.6)
    for t0, d, bass, voices in tline:
        if t0 > 40:
            for j, m in enumerate(sorted(voices)[1:]):
                song.add('choir', choir_note(r, m2f(m), d + 0.3, attack=1.2, release=2.0, vowels=('ah', 'ah')), t0,
                         pan=-0.5 + 0.5 * j)
    shape_stem(song, 'choir', curve([(0, 0), (40, 0), (55, 0.8), (100, 1.0), (150, 1.0), (165, 0.3)]))
    for t0 in (10.0, 70.0, 120.0):
        song.add('thunder', thunder(r, 9.0, fc=140), t0, pan=r.uniform(-0.5, 0.5))
    return song.render(rt60=4.0), 'Vulkar Forge'


def track_rust_and_stars():
    """Mars, second surface track: E Dorian at 74 bpm. A frontier mood: an echoing guitar figure, a lonely horn, a
    warm pad, a dusty crackle and wind; it opens up in the middle like a canyon at sunset."""
    song = Song('rust_and_stars', 190.0, bpm=74)
    r = song.r
    Em9 = (40, [54, 59, 62, 67])
    A9 = (45, [55, 59, 61, 64])
    Cmaj7 = (36, [55, 59, 62, 64])
    G = (43, [55, 59, 62, 67])
    D = (38, [54, 57, 62, 66])
    Bm7 = (35, [54, 57, 62, 66])
    Asus = (45, [57, 59, 62, 64])
    seq = ([Em9, A9, Em9, A9, Cmaj7, G, D, Asus] + [Em9, A9, Cmaj7, G, Bm7, Em9, D, Asus]
           + [Cmaj7, D, Em9, Bm7, Cmaj7, D, Asus, A9] + [Em9, A9, Em9, A9, Cmaj7, D, Em9, Em9])
    tline = prog(seq, [7] * (len(seq) - 1) + [10], song.beat)
    song.stem('gtr', -22, 0.35)
    song.stem('pad', -24, 0.45)
    song.stem('sub', -25, 0.1)
    song.stem('horn', -21, 0.5)
    song.stem('dust', -38, 0.3)
    song.stem('wind', -32, 0.25)
    tmp = Song('rust_tmp', song.dur, bpm=74)
    tmp.stem('g', 0, 0)
    arp(tmp, 'g', tline, [0, 3, 1, 2, 4, 2, 1], 1.0, lambda f, v: guitar(r, f, 0.6 * v, tau=1.6), octs=(-1, 0),
        level=curve([(0, 0.7), (20, 1.0), (song.dur - 18, 0.8), (song.dur - 8, 0)]), pan=0.2)
    song.stems['gtr'][0] += pingpong(tmp.stems['g'][0], song.beat * 1.5, fb=0.45, taps=5, lpf=3000).astype(np.float32)
    render_pad_abs(song, 'pad', tline, attack=3.5, release=4.0, nharm=7, detune=6.0, voices=2,
                   bright_curve=lambda tt: 0.3 + 0.07 * smooth01((tt - 80) / 30) - 0.07 * smooth01((tt - 150) / 25))
    render_bass(song, 'sub', tline, attack=1.2, release=2.0)
    sc = scale(64, 'dorian', 59, 81)
    MOT = [(0, 0, 2), (2, 1, 1), (3, 2, 3), (6, 4, 1), (7, 3, 2), (9, 1, 4)]
    mel = develop(song, tline, MOT, [28, 42, 70, 84, 126, 140, 168, 182], sc, 69, 64, vary=0.3)
    for b, m, ln in mel:
        song.add('horn', horn_note(r, m2f(m), ln * song.beat + 0.2, attack=0.5, release=1.8), b * song.beat, pan=-0.15)
    dust_crackle(song, 'dust', rate=25.0, seed=21)
    wind_layer(song, 'wind', base=380, depth=0.8, gain_lp=2200, seeds=(61, 62))
    return song.render(rt60=4.5), 'Rust and Stars'


MUSIC5 = {
    'home_ground': track_home_ground,
    'long_summer': track_long_summer,
    'tranquility': track_tranquility,
    'safe_harbour': track_safe_harbour,
    'ignition': track_ignition,
    'long_haul': track_long_haul,
    'first_signal': track_first_signal,
    'pressure_drop': track_pressure_drop,
    'canopy': track_canopy,
    'abyssal': track_abyssal,
    'prism_choir': track_prism_choir,
    'vulkar_forge': track_vulkar_forge,
    'rust_and_stars': track_rust_and_stars,
}

# Context events (pools the client's music director and biome fallbacks can use); per-track events music.track.<name>
# are written by generate_audio_stage5.py for every track of every stage.
MUSIC_EVENTS5 = {
    'music.earth': ['home_ground', 'long_summer'],
    'music.habitat': ['safe_harbour', 'hearthlight'],
    'music.launch': ['ignition'],
    'music.travel': ['long_haul', 'between_worlds'],
    'music.discovery': ['first_signal'],
    'music.danger': ['pressure_drop', 'dust_front'],
    'music.viridia': ['canopy'],
    'music.neridia': ['abyssal'],
    'music.aetheris': ['prism_choir'],
    'music.vulkar': ['vulkar_forge'],
}

OLD_TRACKS = ['regolith', 'earthrise', 'low_orbit', 'station_lights', 'wayfarer', 'between_worlds', 'red_horizon',
              'dust_front', 'hearthlight', 'quicksilver', 'sulphur_veil', 'drift_field', 'banded_giant', 'glass_shell',
              'under_the_ice', 'ringlight', 'amber_haze', 'snowlight']


def all_tracks():
    """Every track of every stage (Stage 6's come from stage6_music.py when it is present)."""
    try:
        import stage6_music
        later = list(stage6_music.MUSIC6)
    except ImportError:
        later = []
    return OLD_TRACKS + list(MUSIC5) + later
