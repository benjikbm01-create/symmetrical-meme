"""Stage 6 music, imported by generate_audio_stage6.py: ten new original tracks (2.7-3.7 min each).

Same instruments, mastering and methods as Stage 5 (stage5_music.py: hand-written progressions, keys, forms and
orchestration; `develop()` states a hand-written motif over the chords; arrangement curves fade stems in and out).
New here:
  * a leitmotif. The Odyssey has its own eight-bar theme (THEME, D major: a rising fifth, a turn, a fall to the
    dominant, then a climb to the octave). It is the horn call of the departure, the flute and strings of the
    homecoming, a celesta memory at the end of "Hearth of Stars", and - broken, in A minor, out of tune - the song of
    a dead ship in "Ghost Ship".
  * new voices: a glass-harmonica (Aurora), a low clarinet-like reed (Nyx), brushed snare (Hearth of Stars), a forge
    of struck metal and a 7/8 (2+2+3) ostinato (Obsidian), a harp-like waltz (Zephyria).

  track             place / use                          key, metre, tempo      character
  odyssey           the Odyssey departs                  D major -> E, 4/4 80    horn theme, string ostinato, choir
  light_years       long interstellar crossings          Bb Lydian 4/4 72        hypnotic pulse, flute and cello
  deep_field        deep-space observation               Eb minor 60 (free)      vast and slow: drone, piano, stars
  zephyr_isles      Elysian: Zephyria, Pelagia           C Lydian 3/4 96         airy waltz: harp, flute, wind
  aurora_veil       Elysian: Aurora                      E major 4/4 64          glowing: Rhodes, glass harmonica, choir
  black_glass       Obsidian: Ferrus, Infernum, Tempest  C Phrygian 7/8 152     forge drums, low horns, choir
  nyx_nocturne      Nyx: Noctis, Glacius, Umbra          F minor 4/4 58          night: low reed, music box, mediants
  ghost_ship        derelict spacecraft                  A minor 60 (free)       tense: clusters, creaks, broken theme
  homeward          returning to the flagship            D major 4/4 68          warm: piano, flute and strings theme
  hearth_of_stars   peaceful life aboard                 F major 4/4 72          lo-fi: Rhodes, bass, brushes, guitar
"""
import numpy as np

from generate_audio import (SR, TAU, ns, tl, smooth01, m2f, phase_of, rms_norm, lp, hp, bp, fft_filter,
                            bell, BELL_GLASS, ep_note, pluck_note, flute_note, sub_note, soft_kick, string_note,
                            pingpong, Song, chord_at, render_bass, wind_layer, metal_hit, BIG_MODES, LATCH_MODES,
                            note_env)
from generate_audio_stage3 import render_pad_abs
from generate_audio_stage4 import (BELL_METAL, BELL_CRYSTAL, bowed_metal, shimmer_tone, choir_note, horn_note,
                                   thunder, whale_call, celesta_note, scatter, filter_stem, chord_tones)
from stage5_music import scale, prog, develop, curve, shape_stem, arp, rolled, guitar, drum, tick, noise_bed

# ----------------------------------------------------------------------------------------------------------------------
# The Odyssey's theme (D major; beats from the start of the statement, MIDI, length in beats) and its harmony, one
# chord per bar: D | G | Bm | A | D | G6 | Em7 A | D
# ----------------------------------------------------------------------------------------------------------------------
THEME = [(0, 62, 2), (2, 69, 2), (4, 67, 1), (5, 66, 1), (6, 64, 1), (7, 66, 1), (8, 62, 2), (10, 59, 1), (11, 62, 1),
         (12, 57, 4), (16, 62, 2), (18, 69, 2), (20, 71, 1), (21, 73, 1), (22, 74, 2), (24, 76, 1.5), (25.5, 74, 0.5),
         (26, 71, 1), (27, 73, 1), (28, 74, 4)]
HEAD = THEME[:6]


def mel(song, stem, notes, inst, b0=0.0, tr=0, pan=0.0, gain=1.0):
    """Play [(beat, midi, beats)] from beat b0, transposed by tr; inst(f, seconds) -> signal."""
    for b, m, ln in notes:
        song.add(stem, inst(m2f(m + tr), ln * song.beat), (b0 + b) * song.beat, pan=pan, gain=gain)


def bars(seq):
    """[(chord, beats)] -> (chords, beats) for prog()."""
    return [c for c, _ in seq], [b for _, b in seq]


# ----------------------------------------------------------------------------------------------------------------------
# New voices
# ----------------------------------------------------------------------------------------------------------------------
def glass_harmonica(r, f, dur, attack=0.18, release=1.4):
    """Rubbed glass: an almost pure tone with a soft second and third partial, slow swell, a gentle tremolo."""
    n = ns(dur + release)
    t = tl(n)
    ph = phase_of(f * (1 + 0.0015 * np.sin(TAU * 0.4 * t + r.uniform(0, TAU))), n, r.uniform(0, TAU))
    y = np.sin(ph) + 0.15 * np.sin(2 * ph + 0.5) + 0.05 * np.sin(3 * ph + 1.0)
    trem = 1 + 0.12 * np.sin(TAU * 5.2 * t + r.uniform(0, TAU)) * smooth01((t - 0.3) / 0.6)
    return y * trem * note_env(n, attack, dur, release)


def reed(r, f, dur, attack=0.09, release=0.5, breath=0.05):
    """Low clarinet-like reed: odd harmonics (hollow), a little breath, late vibrato."""
    n = ns(dur + release)
    t = tl(n)
    vib = 1 + 0.003 * smooth01((t - 0.5) / 0.8) * np.sin(TAU * 4.9 * t + r.uniform(0, TAU))
    ph = phase_of(f * vib, n, r.uniform(0, TAU))
    y = np.sin(ph) + 0.06 * np.sin(2 * ph) + 0.42 * np.sin(3 * ph) + 0.05 * np.sin(4 * ph) + 0.2 * np.sin(5 * ph) \
        + 0.08 * np.sin(7 * ph)
    nz = fft_filter(r.standard_normal(n), lambda F: bp(F, f * 3, 0.5) + 0.5 * bp(F, 2500, 0.8), pad=0.05)
    y = y + breath * 3 * rms_norm(nz) * np.sqrt(np.mean(y ** 2))
    y = fft_filter(y, lambda F: lp(F, 3200, 1), pad=0.05)
    return y * note_env(n, attack, dur, release)


def brush(r, accent=1.0, length=0.35):
    """A brushed snare: a soft swish of filtered noise with a gentle body."""
    n = ns(length)
    t = tl(n)
    nz = fft_filter(r.standard_normal(n), lambda F: bp(F, 3500, 1.2) + 0.3 * bp(F, 900, 0.8), pad=0.02)
    env = smooth01(t / 0.012) * np.exp(-t / (0.09 * accent))
    return accent * rms_norm(nz) * env


def upright(r, f, vel=0.8):
    """Plucked upright bass: round, short sustain, a little finger noise."""
    y = pluck_note(r, f, 1.0, tau=0.55, bright=0.35, nharm=8, length=1.6)
    y = fft_filter(y, lambda F: lp(F, 1400, 1) * (1 + 0.5 * bp(F, 2 * f, 0.4)), pad=0.02)
    return vel * y


def harp(r, f, vel=0.7):
    y = pluck_note(r, f, 1.0, tau=1.2, bright=0.48, nharm=10, length=3.0)
    y += 0.15 * bell(r, f, 1.0, [(1.0, 1.0, 1.0), (2.0, 0.2, 0.5)], length=3.0)
    return vel * y


def forge_hit(r, big=True):
    """Struck iron: an anvil-like ring (BIG or LATCH modes) with a dull thud under it."""
    m = metal_hit(r, BIG_MODES if big else LATCH_MODES, scale=r.uniform(0.95, 1.05) * (0.9 if big else 1.4),
                  tau_scale=0.9 if big else 0.5)
    return m


# ----------------------------------------------------------------------------------------------------------------------
# The Odyssey
# ----------------------------------------------------------------------------------------------------------------------
def track_odyssey():
    """The Odyssey departs. D major at 80 bpm. Out of a low drone and distant tolls (systems waking) a string ostinato
    starts; the horns state the Odyssey's theme, the strings take it up; the middle turns heroic (B-flat - C - D, the
    flattened sixth and seventh) with drums and choir; the climax lifts the theme a whole step to E major in full;
    the coda lets the ship go, a celesta remembering the theme's first bar."""
    song = Song('odyssey', 200.0, bpm=80)
    r = song.r
    D = (38, [57, 62, 66, 69])
    G = (43, [55, 59, 62, 67])
    Bm = (35, [54, 59, 62, 66])
    A = (45, [57, 61, 64, 69])
    Asus = (45, [57, 62, 64, 69])
    G6 = (43, [55, 59, 64, 67])
    Em7 = (40, [55, 59, 62, 67])
    Bb = (34, [53, 58, 62, 65])
    C = (36, [55, 60, 64, 67])
    Em = (40, [55, 59, 64, 67])
    B7 = (35, [54, 59, 63, 69])
    E = (40, [56, 59, 64, 68])
    Csm = (37, [56, 61, 64, 68])
    B = (35, [54, 59, 63, 66])
    A6 = (45, [57, 61, 66, 69])
    Fsm7 = (42, [57, 61, 64, 66])
    Dmaj = (38, [57, 62, 66, 69])
    Csm7 = (37, [56, 59, 64, 68])
    Amaj7 = (45, [56, 61, 64, 68])
    Bsus = (35, [54, 59, 64, 66])
    Eadd9 = (40, [56, 59, 64, 66])
    theme_d = [(D, 4), (G, 4), (Bm, 4), (A, 4), (D, 4), (G6, 4), (Em7, 2), (A, 2), (D, 4)]
    theme_e = [(E, 4), (A, 4), (Csm, 4), (B, 4), (E, 4), (A6, 4), (Fsm7, 2), (B, 2), (E, 4)]
    seq = ([(D, 4), (D, 4), (Bm, 4), (Bm, 4), (G, 4), (G, 4), (Asus, 4), (A, 4)]            # intro, bars 0-7
           + theme_d + theme_d                                                               # A, bars 8-23
           + [(Bb, 4), (C, 4), (D, 4), (D, 4), (Bb, 4), (C, 4), (Em, 4), (A, 4),               # B, bars 24-39
              (Bm, 4), (G, 4), (D, 4), (A, 4), (Bb, 4), (C, 4), (D, 4), (B7, 4)]
           + theme_e + [(C, 4), (Dmaj, 4), (E, 4), (E, 4)]                                  # climax, bars 40-51
           + [(Amaj7, 4), (E, 4), (Csm7, 4), (Bsus, 4), (Amaj7, 4), (Bsus, 4), (E, 4), (E, 4), (Eadd9, 16)])  # coda
    chords, beats = bars(seq)
    tline = prog(chords, beats, song.beat)
    bar = 4 * song.beat
    t_a, t_b, t_c, t_coda = 8 * bar, 24 * bar, 40 * bar, 52 * bar
    song.stem('pad', -24, 0.5)
    song.stem('sub', -24, 0.1)
    song.stem('ost', -24, 0.3)
    song.stem('horns', -20, 0.45)
    song.stem('strings', -22, 0.5)
    song.stem('choir', -24, 0.6)
    song.stem('drums', -23, 0.2)
    song.stem('bells', -28, 0.8)
    render_pad_abs(song, 'pad', tline, attack=3.5, release=4.0, nharm=7, detune=6.0, voices=2,
                   bright_curve=lambda tt: 0.26 + 0.1 * smooth01((tt - t_a) / 40) + 0.06 * smooth01((tt - t_c) / 10)
                   - 0.1 * smooth01((tt - t_coda) / 20))
    render_bass(song, 'sub', tline, attack=1.0, release=2.0)
    # systems waking: metal tolls on D, then quick soft celesta "computer" figures
    for t0, m in ((1.0, 50), (9.5, 50), (17.0, 45)):
        song.add('bells', bell(r, m2f(m), 2.6, BELL_METAL, length=8.0), t0, pan=r.uniform(-0.3, 0.3))
    for k, t0 in enumerate(np.arange(5.0, t_a + 8, 3.7)):
        cands = chord_tones(tline, t0 + 1e-6, 81, 93)
        for j in range(3):
            song.add('bells', celesta_note(r, m2f(cands[(k + j * 2) % len(cands)]), 0.5, length=2.0), t0 + 0.12 * j,
                     pan=0.6 if k % 2 else -0.6, gain=0.5)
    # the string ostinato (eighths on chord tones)
    lvl = curve([(0, 0), (10, 0), (16, 0.45), (t_a, 0.7), (t_b, 0.85), (t_c, 1.0), (t_coda, 0.8), (t_coda + 14, 0.3),
                 (t_coda + 22, 0.0)])
    arp(song, 'ost', tline, [0, 2, 1, 2, 0, 3, 1, 2], 0.5,
        lambda f, v: string_note(r, f, 0.2, attack=0.02, release=0.14) * v, octs=(0, 1), level=lvl, pan=0.35)
    arp(song, 'ost', tline, [0, 0, 1, 0], 1.0, lambda f, v: pluck_note(r, f, v, tau=0.3, bright=0.3, nharm=6),
        octs=(-1,), t_from=t_a, t_to=t_coda + 10, level=lvl, pan=-0.2)
    # theme: horns alone, then strings with the horns an octave below
    mel(song, 'horns', THEME, lambda f, d: horn_note(r, f, d + 0.15, attack=0.35, release=1.4), b0=32, tr=-12,
        pan=-0.15)
    mel(song, 'strings', THEME, lambda f, d: string_note(r, f, d + 0.2, attack=0.35, release=1.4), b0=64, pan=0.2)
    mel(song, 'horns', THEME, lambda f, d: horn_note(r, f, d + 0.15, attack=0.35, release=1.4), b0=64, tr=-12,
        pan=-0.2, gain=0.7)
    # B: the rising fifth in sequence (horns), then a soaring string line
    B_HORN = [(0, 58, 2), (2, 65, 2), (4, 60, 2), (6, 67, 2), (8, 62, 1), (9, 69, 1), (10, 74, 6),
              (16, 65, 2), (18, 70, 2), (20, 67, 2), (22, 72, 2), (24, 71, 2), (26, 67, 1), (27, 71, 1), (28, 69, 4)]
    B_STR = [(32, 74, 3), (35, 73, 1), (36, 71, 4), (40, 74, 2), (42, 78, 2), (44, 76, 4),
             (48, 77, 2), (50, 74, 2), (52, 76, 2), (54, 79, 2), (56, 78, 4), (60, 75, 4)]
    mel(song, 'horns', B_HORN, lambda f, d: horn_note(r, f, d + 0.15, attack=0.3, release=1.3), b0=96, tr=-12)
    mel(song, 'horns', B_HORN, lambda f, d: horn_note(r, f, d + 0.15, attack=0.3, release=1.3), b0=96, pan=0.3,
        gain=0.45)
    mel(song, 'strings', B_STR, lambda f, d: string_note(r, f, d + 0.25, attack=0.5, release=1.6), b0=96, pan=0.15)
    mel(song, 'strings', B_STR, lambda f, d: string_note(r, f, d + 0.25, attack=0.5, release=1.6), b0=96, tr=-12,
        pan=-0.3, gain=0.6)
    # climax in E: horns at pitch and an octave down, strings an octave up, then the fanfare on C - D - E
    mel(song, 'horns', THEME, lambda f, d: horn_note(r, f, d + 0.15, attack=0.25, release=1.4), b0=160, tr=2)
    mel(song, 'horns', THEME, lambda f, d: horn_note(r, f, d + 0.15, attack=0.25, release=1.4), b0=160, tr=-10,
        gain=0.7)
    mel(song, 'strings', THEME, lambda f, d: string_note(r, f, d + 0.2, attack=0.3, release=1.4), b0=160, tr=14,
        pan=0.25, gain=0.8)
    FANFARE = [(0, 67, 2), (2, 72, 2), (4, 69, 2), (6, 74, 2), (8, 76, 8)]
    mel(song, 'horns', FANFARE, lambda f, d: horn_note(r, f, d + 0.2, attack=0.25, release=2.0), b0=192)
    mel(song, 'horns', FANFARE, lambda f, d: horn_note(r, f, d + 0.2, attack=0.25, release=2.0), b0=192, tr=-12,
        gain=0.7)
    mel(song, 'strings', FANFARE, lambda f, d: string_note(r, f, d + 0.3, attack=0.3, release=2.2), b0=192, tr=12,
        gain=0.8)
    # choir from the middle to the end of the climax
    for t0, d, bass, voices in tline:
        if t_b + 6 <= t0 < t_coda + 6:
            for j, m in enumerate(sorted(voices)[1:]):
                song.add('choir', choir_note(r, m2f(m), d + 0.3, attack=1.6, release=2.4, vowels=('oo', 'ah')), t0,
                         pan=-0.5 + 0.5 * j)
    shape_stem(song, 'choir', curve([(0, 0), (t_b, 0), (t_b + 20, 0.6), (t_c, 1.0), (t_coda, 0.8),
                                     (t_coda + 10, 0.0)]))
    # drums: heartbeat in B, full in the climax, gone in the coda
    dl = curve([(0, 0), (t_b - 4, 0), (t_b + 8, 0.6), (t_c, 1.0), (t_coda - 3, 0.9), (t_coda + 4, 0.0)])
    for k in range(int(t_coda / song.beat) + 8):
        t = k * song.beat
        g = float(dl(t))
        if g < 0.02:
            continue
        if k % 4 == 0:
            song.add('drums', drum(r, 54, tau=0.4), t, gain=g)
        elif k % 4 == 2:
            song.add('drums', drum(r, 66, tau=0.22, slap=0.45), t, gain=0.6 * g)
        if t >= t_c and k % 2 == 1:
            song.add('drums', 0.25 * tick(r, 5000), t, gain=g)
        if t >= t_c - 2 * song.beat and k % 16 == 15:
            song.add('drums', drum(r, 80, tau=0.15, slap=0.7), t + song.beat / 2, gain=0.6 * g)
    # coda: the theme's first bar on the celesta, twice, and a last toll
    CODA = [(0, 64, 2), (2, 71, 2), (4, 69, 1), (5, 68, 1), (6, 66, 1), (7, 68, 1),
            (16, 64, 2), (18, 71, 2), (20, 73, 1), (21, 71, 1), (22, 68, 2), (24, 76, 8)]
    mel(song, 'bells', CODA, lambda f, d: celesta_note(r, f, 0.75, length=max(3.0, d + 2)), b0=208, tr=12,
        pan=0.2)
    song.add('bells', bell(r, m2f(52), 3.0, BELL_METAL, length=9.0), t_coda + 30, pan=-0.2, gain=0.6)
    return song.render(rt60=4.2), 'Odyssey'


def track_light_years():
    """Long interstellar crossings. B-flat Lydian at 72 bpm. A low, hypnotic eighth-note pulse (the drive) under
    drifting pads; a flute line that breathes out over the raised fourth; a darker middle where the cellos take the
    tune through borrowed chords (E-flat, C minor, G-flat) and a far choir opens; the flute and the cellos together at
    the end, the pulse dissolving into stars."""
    song = Song('light_years', 226.0, bpm=72)
    r = song.r
    Bb = (34, [57, 60, 62, 65])
    C_Bb = (34, [55, 60, 64, 67])
    Gm9 = (43, [57, 58, 62, 65])
    Eb = (39, [55, 58, 62, 67])
    Dm7 = (38, [57, 60, 62, 65])
    Fsus = (41, [58, 60, 65, 67])
    F = (41, [57, 60, 65, 69])
    Cm9 = (36, [55, 58, 62, 63])
    Gb = (42, [58, 61, 65, 66])
    seq = ([Bb, C_Bb, Bb, C_Bb, Gm9, Eb, Fsus, F]
           + [Bb, C_Bb, Gm9, Eb, Bb, C_Bb, Dm7, Fsus]
           + [Gm9, Eb, Cm9, Gb, Gm9, Eb, Cm9, Fsus]
           + [Bb, C_Bb, Gm9, Eb, Bb, C_Bb, Fsus, Bb])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)
    sec = 64 * song.beat                          # one part = 8 chords of two bars
    song.stem('pulse', -24, 0.3)
    song.stem('pad', -23, 0.5)
    song.stem('sub', -25, 0.1)
    song.stem('kick', -31, 0.05)
    song.stem('flute', -21, 0.45)
    song.stem('cello', -22, 0.5)
    song.stem('choir', -27, 0.7)
    song.stem('stars', -31, 0.9)
    plvl = curve([(0, 0.4), (12, 0.9), (sec * 2, 1.0), (sec * 2 + 10, 0.75), (sec * 3, 0.9), (song.dur - 24, 0.7),
                  (song.dur - 8, 0.0)])
    tmp = Song('light_years_tmp', song.dur, bpm=72)
    tmp.stem('p', 0, 0)
    arp(tmp, 'p', tline, [0, 0, 2, 0, 1, 0, 3, 2], 0.5,
        lambda f, v: pluck_note(r, f, v, tau=0.28, bright=0.38, nharm=7, length=1.0), octs=(-1, 0), level=plvl, pan=0.0)
    song.stems['pulse'][0] += pingpong(tmp.stems['p'][0], song.beat * 0.75, fb=0.35, taps=4, lpf=2600).astype(np.float32)
    filter_stem(song, 'pulse', lambda f: lp(f, 3000, 1))
    render_pad_abs(song, 'pad', tline, attack=3.5, release=4.0, nharm=8, detune=7.0, voices=3,
                   bright_curve=lambda tt: 0.3 + 0.08 * np.sin(TAU * tt / 53.0) - 0.06 * smooth01((tt - sec * 2) / 15)
                   + 0.06 * smooth01((tt - sec * 3) / 15))
    render_bass(song, 'sub', tline, attack=1.2, release=2.0)
    kl = curve([(0, 0), (sec - 4, 0), (sec + 6, 1.0), (song.dur - 20, 0.8), (song.dur - 10, 0)])
    for k in range(int(song.dur / song.beat)):
        g = float(kl(k * song.beat))
        if g > 0.02 and k % 4 in (0, 2):
            song.add('kick', soft_kick(r, 66, 44), k * song.beat, gain=g * (1.0 if k % 8 == 0 else 0.55))
    sc = scale(58, 'lydian', 58, 86)
    MOT = [(0, 2, 3), (3, 3, 1), (4, 4, 4), (8, 3, 1), (9, 2, 1), (10, 1, 2), (12, 2, 4)]
    fl = develop(song, tline, MOT, [64, 80, 96, 112], sc, 74, 58, vary=0.35)
    for b, m, ln in fl:
        song.add('flute', flute_note(r, m2f(m), ln * song.beat, attack=0.25, release=1.0, vib=0.004, breath=0.06),
                 b * song.beat, pan=-0.1)
    sc_lo = scale(46, 'lydian', 43, 67)
    ce = develop(song, tline, MOT, [128, 144, 160, 176], sc_lo, 55, 46, vary=0.4)
    for b, m, ln in ce:
        song.add('cello', string_note(r, m2f(m), ln * song.beat + 0.3, attack=0.7, release=1.8), b * song.beat, pan=0.15)
    both = develop(song, tline, MOT, [192, 208, 224, 240], sc, 74, 58, vary=0.25)
    for b, m, ln in both:
        song.add('flute', flute_note(r, m2f(m), ln * song.beat, attack=0.25, release=1.0, vib=0.004, breath=0.06),
                 b * song.beat, pan=-0.15)
        song.add('cello', string_note(r, m2f(m - 24), ln * song.beat + 0.3, attack=0.7, release=1.8), b * song.beat,
                 pan=0.2, gain=0.8)
    for t0, d, bass, voices in tline:
        if sec * 2 - 2 <= t0 < song.dur - 10:
            song.add('choir', choir_note(r, m2f(max(voices)), d + 0.4, attack=3.0, release=3.5, vowels=('oo', 'oo')),
                     t0, pan=0.3)
    shape_stem(song, 'choir', curve([(0, 0), (sec * 2, 0), (sec * 2 + 20, 1.0), (sec * 3 + 20, 0.8),
                                     (song.dur - 15, 0.0)]))
    scatter(song, 'stars', tline, 8.0, song.dur - 8, (3.0, 8.0), (82, 98),
            lambda f: bell(r, f, 1.3, BELL_GLASS, length=4.5), gain=(0.3, 0.7), pan=0.9)
    shape_stem(song, 'stars', curve([(0, 0.6), (song.dur - 30, 0.8), (song.dur - 12, 1.0), (song.dur, 1.0)]))
    return song.render(rt60=4.8), 'Light Years'


def track_deep_field():
    """Deep-space observation. E-flat minor, no beat (60 bpm as a clock). A floor of sub drone and dark pad; bowed
    metal swells like light bending; a lonely piano states three pentatonic phrases that the strings take up at the
    point of awe; far-off 'oo' voices; gravity's slow glides far below; stars."""
    song = Song('deep_field', 216.0, bpm=60)
    r = song.r
    Ebm9 = (27, [58, 61, 65, 66])
    Cbmaj7 = (35, [58, 63, 66, 70])
    Abm9 = (32, [58, 59, 63, 66])
    Gbmaj7 = (30, [58, 60, 65, 66])
    Dbsus = (37, [56, 61, 63, 68])
    Bbm7 = (34, [56, 61, 65, 68])
    seq = [Ebm9, Cbmaj7, Ebm9, Abm9, Gbmaj7, Dbsus, Ebm9, Cbmaj7, Abm9, Bbm7, Gbmaj7, Cbmaj7, Ebm9, Dbsus,
           Abm9, Gbmaj7, Ebm9]
    tline = prog(seq, [12] * (len(seq) - 1) + [16], song.beat)
    song.stem('pad', -23, 0.55)
    song.stem('sub', -25, 0.1)
    song.stem('bowed', -27, 0.6)
    song.stem('piano', -21, 0.6)
    song.stem('strings', -23, 0.55)
    song.stem('choir', -28, 0.8)
    song.stem('stars', -30, 0.9)
    song.stem('grav', -28, 0.5)
    render_pad_abs(song, 'pad', tline, attack=6.0, release=6.0, nharm=6, detune=8.0, voices=3, spread=0.7,
                   drift=0.003, bright_curve=lambda tt: 0.22 + 0.05 * np.sin(TAU * tt / 71.0))
    render_bass(song, 'sub', tline, attack=5.0, release=6.0)
    for k, (t0, d, bass, voices) in enumerate(tline):
        if k % 2 == 1:
            song.add('bowed', bowed_metal(r, m2f(bass + 36), d * 1.3, attack=5.0, release=6.0), t0 + 2.0,
                     pan=r.uniform(-0.5, 0.5))
    A = [(0, 70, 3), (3, 73, 1), (4, 75, 6)]
    B = [(0, 78, 3), (3, 75, 1), (4, 73, 4), (8, 70, 4)]
    Cp = [(0, 70, 2), (2, 68, 2), (4, 66, 4), (8, 63, 6)]
    plan = {2: A, 3: B, 6: A, 7: B, 10: Cp, 12: A, 13: B, 15: Cp}
    for k, ph in plan.items():
        b0 = tline[k][0] / song.beat + 1
        mel(song, 'piano', ph, lambda f, d: ep_note(r, f, max(d, 3.0), 0.5), b0=b0, pan=-0.15)
        if k in (6, 7, 10):                       # the point of awe: strings take the phrases
            mel(song, 'strings', ph, lambda f, d: string_note(r, f, d + 0.5, attack=1.2, release=2.5), b0=b0, tr=-12,
                pan=0.25)
            mel(song, 'strings', ph, lambda f, d: string_note(r, f, d + 0.5, attack=1.2, release=2.5), b0=b0,
                pan=-0.3, gain=0.6)
    for t0, d, bass, voices in tline:
        if 50 < t0 < 175:
            song.add('choir', choir_note(r, m2f(sorted(voices)[2] + 12), d + 0.5, attack=4.0, release=4.5,
                                         vowels=('oo', 'oo')), t0, pan=-0.3)
    shape_stem(song, 'choir', curve([(0, 0), (50, 0), (85, 0.8), (130, 1.0), (175, 0.0)]))
    scatter(song, 'stars', tline, 6.0, song.dur - 10, (4.0, 10.0), (82, 99),
            lambda f: celesta_note(r, f, 0.6, length=4.0), gain=(0.25, 0.65), pan=0.9)
    for t0, k in ((36.0, 0), (112.0, 1), (170.0, 2)):
        tones = chord_tones(tline, t0 + 1e-6, 36, 52)
        path = [tones[(k + j) % len(tones)] for j in (0, 2, 1, 3)]
        song.add('grav', whale_call(r, path, 8.0), t0, pan=r.uniform(-0.6, 0.6))
    filter_stem(song, 'grav', lambda f: lp(f, 600, 2))
    return song.render(rt60=7.0), 'Deep Field'


# ----------------------------------------------------------------------------------------------------------------------
# Elysian
# ----------------------------------------------------------------------------------------------------------------------
def track_zephyr_isles():
    """Elysian - Zephyria's sky islands (also Pelagia). C Lydian waltz at 96 bpm: a harp turning in flowing eighths
    across two octaves, a breathy flute tune that leaps and floats, strings that answer in the middle, wind, and
    water-drop bells from the falls."""
    song = Song('zephyr_isles', 180.0, bpm=96)
    r = song.r
    C = (36, [55, 60, 64, 67])
    D_C = (36, [57, 62, 66, 69])
    Am7 = (45, [55, 60, 64, 67])
    Fmaj7 = (41, [57, 60, 64, 65])
    G = (43, [55, 59, 62, 67])
    Em7 = (40, [55, 59, 62, 67])
    Dm9 = (38, [57, 60, 64, 65])
    Bb = (46, [53, 58, 62, 65])
    Gsus = (43, [55, 60, 62, 67])
    Fmaj9 = (41, [55, 57, 60, 64])
    seq = ([C, D_C, C, D_C, Am7, Fmaj7, Gsus, G]
           + [C, D_C, Am7, Em7, Fmaj7, C, Dm9, Gsus, C, D_C, Fmaj7, G]
           + [Am7, Em7, Fmaj7, C, Bb, Fmaj9, Gsus, G, Am7, Fmaj7, Dm9, Gsus]
           + [C, D_C, Am7, Em7, Fmaj7, C, Dm9, Gsus, Fmaj7, G, C, C])
    beats = [6] * (len(seq) - 2) + [9, 12]
    tline = prog(seq, beats, song.beat)
    s2, s3, s4 = 48, 120, 192                                       # section starts in beats
    song.stem('harp', -22, 0.4)
    song.stem('pad', -25, 0.5)
    song.stem('bass', -25, 0.1)
    song.stem('flute', -20, 0.45)
    song.stem('strings', -23, 0.5)
    song.stem('drops', -31, 0.85)
    song.stem('wind', -33, 0.25)
    hl = curve([(0, 0.6), (8, 1.0), (s3 * song.beat, 0.8), (s4 * song.beat, 1.0), (song.dur - 14, 0.7),
                (song.dur - 6, 0.0)])
    arp(song, 'harp', tline, [0, 2, 4, 6, 5, 3], 0.5, lambda f, v: harp(r, f, 0.6 * v), octs=(0, 1), level=hl,
        pan=0.3)
    render_pad_abs(song, 'pad', tline, attack=2.5, release=3.0, nharm=6, bright=0.34, detune=6.0, voices=2)
    for t0, d, bass, voices in tline:
        for pb in range(0, int(round(d / song.beat)), 3):           # waltz bass on each downbeat
            song.add('bass', pluck_note(r, m2f(bass + 12), 0.8, tau=0.7, bright=0.3, nharm=6, length=2.0),
                     t0 + pb * song.beat)
    shape_stem(song, 'bass', hl)
    sc = scale(60, 'lydian', 64, 93)
    MOT = [(0, 0, 1), (1, 1, 1), (2, 2, 1), (3, 4, 3), (6, 3, 1), (7, 2, 1), (8, 1, 1), (9, 2, 3)]
    fl = develop(song, tline, MOT, [s2, s2 + 12, s2 + 24, s2 + 36, s2 + 48, s2 + 60,
                                    s4, s4 + 12, s4 + 24, s4 + 36, s4 + 48, s4 + 60], sc, 77, 60, vary=0.35)
    for b, m, ln in fl:
        song.add('flute', flute_note(r, m2f(m), ln * song.beat, attack=0.08, release=0.7, vib=0.005, breath=0.08),
                 b * song.beat, pan=-0.1)
    MOT2 = [(0, 0, 3), (3, 2, 3), (6, 1, 6)]
    st = develop(song, tline, MOT2, [s3 + 12 * k for k in range(6)], scale(60, 'lydian', 55, 84), 69, 60, vary=0.3)
    for b, m, ln in st:
        song.add('strings', string_note(r, m2f(m), ln * song.beat + 0.3, attack=0.8, release=1.8), b * song.beat,
                 pan=0.25)
    for b, m, ln in develop(song, tline, [(1, 4, 2), (4, 2, 2), (7, 3, 4)], [s3 + 12 * k for k in range(1, 6, 2)],
                            sc, 79, 60, vary=0.3):            # the flute answers the strings
        song.add('flute', flute_note(r, m2f(m), ln * song.beat, attack=0.1, release=0.7, vib=0.005, breath=0.08),
                 b * song.beat, pan=-0.2, gain=0.8)
    scatter(song, 'drops', tline, 3.0, song.dur - 8, (1.2, 3.5), (84, 100),
            lambda f: bell(r, f, 0.35, BELL_GLASS, length=1.6), gain=(0.3, 0.8), pan=0.95)
    wind_layer(song, 'wind', base=1100, depth=0.7, gain_lp=6000, seeds=(71, 72))
    return song.render(rt60=3.2), 'Zephyr Isles'


def track_aurora_veil():
    """Elysian - Aurora's glowing forest. E major at 64 bpm with a borrowed minor fourth for longing (A minor) and a
    far C major: soft Rhodes chords, a glass harmonica singing the tune, celesta arpeggios echoing in the canopy, a
    heartbeat kick, a wordless choir and shimmering light over the top."""
    song = Song('aurora_veil', 204.0, bpm=64)
    r = song.r
    E = (40, [56, 59, 63, 66])
    Csm7 = (37, [56, 59, 64, 68])
    Amaj7 = (45, [56, 61, 64, 68])
    Am6 = (45, [57, 60, 64, 66])
    Gsm7 = (44, [54, 59, 63, 66])
    Fsm9 = (42, [56, 57, 61, 64])
    Cmaj7 = (36, [55, 59, 64, 67])
    Bsus = (47, [52, 59, 61, 66])
    seq = ([E, Csm7, Amaj7, Am6]
           + [E, Gsm7, Amaj7, Bsus, E, Csm7, Fsm9, Am6]
           + [Cmaj7, Amaj7, E, Csm7, Cmaj7, Am6, Gsm7, Bsus]
           + [E, Gsm7, Amaj7, Am6, E, E])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)
    tb = tline[12][0]
    song.stem('rhodes', -21, 0.4)
    song.stem('pad', -25, 0.55)
    song.stem('glass', -21, 0.5)
    song.stem('celesta', -26, 0.5)
    song.stem('choir', -26, 0.65)
    song.stem('shimmer', -31, 0.7)
    song.stem('sub', -25, 0.1)
    song.stem('kick', -31, 0.05)
    rolled(song, 'rhodes', tline, hits=((0, 0.5), (2.5, 0.32), (4, 0.42), (6.5, 0.3)))
    render_pad_abs(song, 'pad', tline, attack=3.0, release=4.0, nharm=6, detune=7.0, voices=2,
                   bright_curve=lambda tt: 0.28 + 0.06 * np.sin(TAU * tt / 37.0))
    render_bass(song, 'sub', tline, attack=1.0, release=2.0)
    kl = curve([(0, 0), (tline[4][0] - 2, 0), (tline[4][0] + 6, 1.0), (tb - 4, 1.0), (tb + 4, 0.3),
                (tline[20][0], 1.0), (song.dur - 16, 0.6), (song.dur - 9, 0)])
    for k in range(int(song.dur / song.beat)):
        g = float(kl(k * song.beat))
        if g > 0.02 and k % 4 in (0, 1):
            song.add('kick', soft_kick(r, 62, 42), k * song.beat + (0.5 * song.beat if k % 4 == 1 else 0),
                     gain=g * (1.0 if k % 4 == 0 else 0.5))
    tmp = Song('aurora_tmp', song.dur, bpm=64)
    tmp.stem('c', 0, 0)
    arp(tmp, 'c', tline, [0, 2, 4, 3, 1, 4], 0.5, lambda f, v: celesta_note(r, f, 0.6 * v, length=2.5), octs=(1, 2),
        t_from=tline[2][0], level=curve([(0, 0), (12, 0), (20, 0.7), (tb, 1.0), (tline[20][0], 0.5),
                                         (song.dur - 12, 0.5), (song.dur - 6, 0)]), pan=0.0)
    song.stems['celesta'][0] += pingpong(tmp.stems['c'][0], song.beat * 0.75, fb=0.4, taps=5, lpf=5000).astype(np.float32)
    sc = scale(64, 'major', 64, 90)
    MOT = [(0, 4, 1.5), (1.5, 3, 0.5), (2, 2, 2), (4, 0, 2), (6, 1, 1), (7, 2, 1), (8, 4, 3), (11, 5, 1), (12, 4, 4)]
    gl = develop(song, tline, MOT, [32, 48, 64, 80, 160, 176, 192], sc, 76, 64, vary=0.3)
    for b, m, ln in gl:
        song.add('glass', glass_harmonica(r, m2f(m), ln * song.beat), b * song.beat, pan=-0.1)
    ans = develop(song, tline, [(0, 0, 2), (2, 2, 2), (4, 1, 4)], [104, 120, 136, 152], sc, 80, 64, vary=0.4)
    for b, m, ln in ans:
        song.add('glass', glass_harmonica(r, m2f(m), ln * song.beat, attack=0.4), b * song.beat, pan=0.3, gain=0.7)
    for t0, d, bass, voices in tline:
        if tb - 2 <= t0 < tline[20][0] + 10:
            for j, m in enumerate(sorted(voices)[1:3]):
                song.add('choir', choir_note(r, m2f(m), d + 0.4, attack=2.5, release=3.0, vowels=('oo', 'ah')), t0,
                         pan=-0.4 + 0.8 * j)
        song.add('shimmer', shimmer_tone(r, m2f(max(voices) + 12), d + 1.0, attack=3.0, release=4.0, depth=0.0015),
                 t0 + 0.4, pan=r.uniform(-0.6, 0.6))
    shape_stem(song, 'choir', curve([(0, 0), (tb - 2, 0), (tb + 15, 1.0), (tline[20][0], 0.8),
                                     (tline[20][0] + 14, 0.0)]))
    return song.render(rt60=4.6), 'Aurora Veil'


# ----------------------------------------------------------------------------------------------------------------------
# Obsidian
# ----------------------------------------------------------------------------------------------------------------------
def track_black_glass():
    """Obsidian - iron, storms and fire. C Phrygian in 7/8 (2+2+3), eighth = 152 bpm. The forge first: drums and struck
    iron alone over a drone and a toll; then the low strings drive the 7/8 and the horns state a heavy, falling
    theme; the third part opens into a dark choir with the horns doubled, against the major dominant; it thins back
    to the forge and a last toll."""
    song = Song('black_glass', 178.0, bpm=152)                     # beat = an eighth note
    r = song.r
    Cm = (24, [48, 55, 60, 63])
    Db = (25, [49, 56, 61, 65])
    Bbm = (34, [49, 53, 58, 61])
    Ab = (32, [48, 56, 60, 63])
    G = (31, [50, 55, 59, 62])
    Fm = (29, [48, 53, 56, 60])
    Eb = (27, [51, 55, 58, 63])
    seq = ([Cm, Cm, Db, Cm, Ab, G]
           + [Cm, Db, Bbm, Cm, Ab, Db, Fm, G]
           + [Ab, Db, Fm, Cm, Ab, Db, Eb, G]
           + [Cm, Db, Bbm, Cm, Ab, Db, Cm, Cm])
    tline = prog(seq, [14] * (len(seq) - 2) + [14, 21], song.beat)
    p2, p3, p4 = 6 * 14, 14 * 14, 22 * 14                           # part starts (eighths)
    song.stem('drums', -20, 0.2)
    song.stem('iron', -25, 0.45)
    song.stem('ost', -23, 0.25)
    song.stem('horns', -20, 0.4)
    song.stem('choir', -23, 0.55)
    song.stem('pad', -26, 0.4)
    song.stem('sub', -24, 0.1)
    song.stem('bowed', -29, 0.6)
    ACC = [1.0, 0.0, 0.7, 0.0, 0.85, 0.0, 0.0]                      # drum accents in the 7-eighth bar
    nb = int(round(tline[-1][0] / song.beat))
    dl = curve([(0, 0.6), (10, 0.9), (p2 * song.beat, 1.0), (p4 * song.beat + 20, 0.9), (song.dur - 16, 0.5),
                (song.dur - 9, 0.0)])
    for k in range(nb + 14):
        t = k * song.beat
        g = float(dl(t))
        if g < 0.02:
            continue
        pos = k % 7
        if ACC[pos] > 0:
            song.add('drums', drum(r, 50 if pos == 0 else 60 if pos == 2 else 56, tau=0.42 if pos == 0 else 0.28,
                                   slap=0.3 if pos == 0 else 0.5), t, gain=g * ACC[pos])
        if pos == 6 and k % 14 == 13:
            song.add('drums', drum(r, 78, tau=0.14, slap=0.7), t, gain=0.5 * g)
        if pos in (2, 5):
            song.add('iron', forge_hit(r, big=pos == 2), t, gain=g * (0.8 if pos == 2 else 0.4))
    for t0 in (0.5, 0.5 + 14 * 6 * song.beat, tline[-1][0]):
        song.add('iron', bell(r, m2f(36), 3.5, BELL_METAL, length=10.0), t0, pan=0.2, gain=1.4)
    # the 7/8 ostinato on the bass: root, root, fifth, root, octave, fifth, root
    OFF = [0, 0, 7, 0, 12, 7, 0]
    VEL = [1.0, 0.5, 0.8, 0.5, 0.9, 0.6, 0.6]
    ol = curve([(0, 0), (p2 * song.beat - 3, 0), (p2 * song.beat, 0.8), (p3 * song.beat, 1.0),
                (p4 * song.beat + 30, 0.8), (song.dur - 14, 0.0)])
    for k in range(nb):
        t = k * song.beat
        g = float(ol(t))
        if g < 0.02:
            continue
        bass, _ = chord_at(tline, t + 1e-6)
        song.add('ost', string_note(r, m2f(bass + 24 + OFF[k % 7]), 0.16, attack=0.015, release=0.12), t,
                 gain=g * VEL[k % 7], pan=0.25 if k % 2 else -0.25)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.0, nharm=8, bright=0.3, detune=9.0, voices=2)
    render_bass(song, 'sub', tline, attack=0.8, release=1.5)
    sc = scale(48, 'phrygian', 41, 74)
    MOT = [(0, 4, 4), (4, 3, 2), (6, 2, 4), (10, 1, 4), (14, 0, 7), (21, -1, 7)]
    hn = develop(song, tline, MOT, [p2, p2 + 28, p2 + 56, p2 + 84, p3, p3 + 28, p3 + 56, p3 + 84, p4 + 56],
                 sc, 58, 48, vary=0.3, snap=4)
    for b, m, ln in hn:
        song.add('horns', horn_note(r, m2f(m), ln * song.beat + 0.1, attack=0.2, release=1.2), b * song.beat,
                 pan=-0.1)
        if p3 <= b < p4:
            song.add('horns', horn_note(r, m2f(m + 12), ln * song.beat + 0.1, attack=0.2, release=1.2), b * song.beat,
                     pan=0.25, gain=0.6)
    for t0, d, bass, voices in tline:
        if p3 * song.beat - 1 <= t0 < p4 * song.beat + 10:
            for j, m in enumerate(sorted(voices)[1:]):
                song.add('choir', choir_note(r, m2f(m + 12), d + 0.3, attack=1.0, release=2.0, vowels=('ah', 'oh')),
                         t0, pan=-0.5 + 0.5 * j)
    shape_stem(song, 'choir', curve([(0, 0), (p3 * song.beat - 1, 0), (p3 * song.beat + 8, 1.0),
                                     (p4 * song.beat, 1.0), (p4 * song.beat + 14, 0)]))
    for k, (t0, d, bass, voices) in enumerate(tline):
        if k % 3 == 1:
            song.add('bowed', bowed_metal(r, m2f(bass + 36), d * 1.6, attack=3.0, release=4.0), t0,
                     pan=r.uniform(-0.5, 0.5))
    song.add('bowed', thunder(r, 9.0, fc=110), 20.0, pan=-0.3)
    song.add('bowed', thunder(r, 9.0, fc=130), p4 * song.beat - 6, pan=0.3)
    return song.render(rt60=3.6), 'Black Glass'


# ----------------------------------------------------------------------------------------------------------------------
# Nyx
# ----------------------------------------------------------------------------------------------------------------------
def track_nyx_nocturne():
    """Nyx - the night worlds. F minor at 58 bpm. A low reed sings a slow, searching tune; a music box answers in
    the high register; the harmony slides by chromatic mediants (F minor - D-flat - A minor - E major) so the ground
    never quite holds; strange calls glide far away and frost glints."""
    song = Song('nyx_nocturne', 218.0, bpm=58)
    r = song.r
    Fm9 = (29, [56, 60, 63, 67])
    Dbmaj7 = (37, [56, 60, 65, 68])
    Am = (33, [57, 60, 64, 69])
    Bbm9 = (34, [53, 60, 61, 65])
    Ebsus = (39, [56, 58, 63, 65])
    Gbmaj7 = (42, [58, 61, 65, 66])
    Emaj = (40, [56, 59, 64, 68])
    Csus = (36, [55, 60, 65, 67])
    C = (36, [52, 55, 60, 64])
    seq = ([Fm9, Dbmaj7, Fm9, Dbmaj7]
           + [Fm9, Bbm9, Dbmaj7, Csus, Fm9, Am, Bbm9, C]
           + [Dbmaj7, Gbmaj7, Emaj, Am, Dbmaj7, Bbm9, Ebsus, Csus]
           + [Fm9, Bbm9, Dbmaj7, C, Fm9])
    tline = prog(seq, [8] * (len(seq) - 1) + [12], song.beat)
    tb, ta2 = tline[12][0], tline[20][0]
    song.stem('pad', -23, 0.55)
    song.stem('sub', -25, 0.1)
    song.stem('reed', -20, 0.45)
    song.stem('box', -26, 0.55)
    song.stem('strings', -26, 0.6)
    song.stem('calls', -29, 0.8)
    song.stem('frost', -32, 0.9)
    song.stem('wind', -36, 0.2)
    render_pad_abs(song, 'pad', tline, attack=4.0, release=5.0, nharm=6, detune=8.0, voices=3, spread=0.6,
                   bright_curve=lambda tt: 0.24 + 0.05 * np.sin(TAU * tt / 43.0))
    render_bass(song, 'sub', tline, attack=2.0, release=3.0)
    sc = scale(65, 'minor', 53, 77)
    MOT = [(0, 0, 1), (1, 2, 1), (2, 3, 2), (4, 4, 1), (5, 3, 1), (6, 2, 2), (8, 0, 1), (9, -1, 1), (10, 0, 4)]
    rd = develop(song, tline, MOT, [32, 48, 64, 80, 160, 176], sc, 63, 65, vary=0.35)
    for b, m, ln in rd:
        song.add('reed', reed(r, m2f(m), ln * song.beat), b * song.beat, pan=-0.1)
    tmp = Song('nyx_tmp', song.dur, bpm=58)
    tmp.stem('b', 0, 0)
    arp(tmp, 'b', tline, [0, 3, 1, 4, 2, 5], 0.5, lambda f, v: celesta_note(r, f, 0.6 * v, length=2.6), octs=(1, 2),
        t_from=tb - 4, t_to=ta2 + 6, level=curve([(0, 0), (tb - 4, 0), (tb + 6, 1.0), (ta2, 0.8), (ta2 + 6, 0)]),
        pan=0.0)
    song.stems['box'][0] += pingpong(tmp.stems['b'][0], song.beat * 0.75, fb=0.45, taps=6, lpf=4500).astype(np.float32)
    for k in range(12, 20):
        t0, d, bass, voices = tline[k]
        song.add('strings', string_note(r, m2f(max(voices) + 12), d + 0.5, attack=2.5, release=3.0), t0, pan=0.35)
        song.add('strings', string_note(r, m2f(sorted(voices)[1]), d + 0.5, attack=2.5, release=3.0), t0, pan=-0.35)
    for t0, k in ((tb + 6, 0), (tb + 40, 1), (ta2 + 14, 2)):
        tones = chord_tones(tline, t0 + 1e-6, 72, 88)
        song.add('calls', whale_call(r, [tones[(k + j) % len(tones)] for j in (0, 2, 1)], 4.5), t0,
                 pan=0.7 if k % 2 else -0.7)
    filter_stem(song, 'calls', lambda f: lp(f, 2500, 2) * hp(f, 300, 1))
    scatter(song, 'frost', tline, 10.0, song.dur - 10, (5.0, 12.0), (88, 103),
            lambda f: bell(r, f, 0.6, BELL_CRYSTAL, length=3.0), gain=(0.3, 0.7), pan=0.9)
    wind_layer(song, 'wind', base=400, depth=0.7, gain_lp=2000, seeds=(81, 82))
    return song.render(rt60=5.5), 'Nyx Nocturne'


# ----------------------------------------------------------------------------------------------------------------------
# Deep space
# ----------------------------------------------------------------------------------------------------------------------
def track_ghost_ship():
    """A derelict spacecraft. A minor, no beat. A cold drone; string clusters that swell and fade; a slow heartbeat;
    struck and bowed metal far down dead corridors; and a piano, slightly out of tune with itself, trying to play
    another ship's song - the Odyssey's opening in A minor - and breaking off sooner each time."""
    song = Song('ghost_ship', 192.0, bpm=60)
    r = song.r
    Am9 = (33, [52, 59, 60, 64])
    F_s11 = (29, [52, 57, 59, 64])
    Dm9 = (38, [53, 57, 60, 64])
    E7b9 = (40, [53, 56, 59, 62])
    Bb_s11 = (34, [52, 57, 62, 65])
    seq = [Am9, Am9, F_s11, Am9, Dm9, E7b9, Am9, Bb_s11, Am9, F_s11, Dm9, E7b9, Bb_s11, E7b9, Am9]
    tline = prog(seq, [12] * (len(seq) - 1) + [16], song.beat)
    song.stem('drone', -24, 0.45)
    song.stem('sub', -26, 0.1)
    song.stem('cluster', -26, 0.6)
    song.stem('heart', -30, 0.05)
    song.stem('metal', -28, 0.85)
    song.stem('piano', -22, 0.6)
    song.stem('air', -34, 0.3)
    render_pad_abs(song, 'drone', tline, attack=5.0, release=5.0, nharm=5, bright=0.2, detune=12.0, voices=2,
                   octave=-1)
    filter_stem(song, 'drone', lambda f: lp(f, 900, 2))
    render_bass(song, 'sub', tline, attack=4.0, release=5.0)
    for t0 in np.arange(14.0, song.dur - 24, 19.0):
        root = chord_at(tline, t0 + 1e-6)[0] + 36
        for j, iv in enumerate([0, 1, 5, 6, 11][:3 + int(r.integers(0, 3))]):
            song.add('cluster', string_note(r, m2f(root + iv), 6.0, attack=3.5, release=3.5), t0 + 0.3 * j,
                     pan=-0.6 + 0.3 * j)
    hl = curve([(0, 0), (40, 0), (55, 1.0), (100, 1.0), (110, 0), (135, 0), (145, 1.0), (175, 0.6), (182, 0)])
    for t in np.arange(0.0, song.dur - 8, 1.2):
        g = float(hl(t))
        if g > 0.02:
            song.add('heart', soft_kick(r, 58, 40), t, gain=g)
            song.add('heart', soft_kick(r, 52, 38), t + 0.28, gain=0.55 * g)
    for t0 in (8.0, 47.0, 83.0, 121.0, 160.0):
        song.add('metal', forge_hit(r, big=True), t0, pan=r.uniform(-0.8, 0.8), gain=r.uniform(0.4, 0.8))
        song.add('metal', bowed_metal(r, m2f(r.choice([33, 34, 40])) * 2, 6.0, attack=2.0, release=4.0), t0 + 4,
                 pan=r.uniform(-0.6, 0.6), gain=0.6)
    filter_stem(song, 'metal', lambda f: lp(f, 2500, 1))
    # the broken song: the Odyssey's head in A minor (A E D C B C ...) - shorter and more out of tune each time
    broken = [(0, 69, 2), (2, 76, 2), (4, 74, 1), (5, 72, 1), (6, 71, 1), (7, 72, 1), (8, 69, 2), (10, 67, 1),
              (11, 69, 1), (12, 64, 4)]
    for k, (t0, keep, cents) in enumerate([(26.0, 10, 6), (88.0, 7, 14), (146.0, 4, 26)]):
        for b, m, ln in broken[:keep]:
            f = m2f(m)
            for c in (-cents / 2, cents / 2):
                song.add('piano', ep_note(r, f * 2 ** (c / 1200), max(ln * song.beat, 2.5), 0.45), t0 + b * song.beat
                         + r.uniform(0, 0.05) + (0.15 * k if b > 0 else 0), pan=-0.2 if c < 0 else 0.2)
    noise_bed(song, 'air', lambda f: lp(f, 300, 2) * hp(f, 40, 1), seed=93)
    return song.render(rt60=6.5), 'Ghost Ship'


# ----------------------------------------------------------------------------------------------------------------------
# Home aboard
# ----------------------------------------------------------------------------------------------------------------------
def track_homeward():
    """Returning to the flagship. D major at 68 bpm. A warm piano arpeggio, then the Odyssey's theme on the flute;
    strings swell in an interlude; the theme again with the strings and a soft horn counter-line; a quieter bridge;
    the piano alone plays the theme once more, simply, as if at home."""
    song = Song('homeward', 190.0, bpm=68)
    r = song.r
    D = (38, [57, 62, 66, 69])
    G = (43, [55, 59, 62, 67])
    Bm = (35, [54, 59, 62, 66])
    A = (45, [57, 61, 64, 69])
    Asus = (45, [57, 62, 64, 69])
    G6 = (43, [55, 59, 64, 67])
    Em7 = (40, [55, 59, 62, 67])
    Fsm = (42, [54, 57, 61, 66])
    Dmaj7 = (38, [57, 61, 66, 69])
    theme = [(D, 4), (G, 4), (Bm, 4), (A, 4), (D, 4), (G6, 4), (Em7, 2), (A, 2), (D, 4)]
    seq = ([(D, 4), (Dmaj7, 4), (G, 4), (G, 4), (Bm, 4), (Bm, 4), (Asus, 4), (A, 4)]
           + theme
           + [(G, 4), (A, 4), (Fsm, 4), (Bm, 4), (G, 4), (A, 4), (Em7, 4), (Asus, 4)]
           + theme
           + [(Bm, 4), (G, 4), (D, 4), (A, 4), (Bm, 4), (G, 4), (Em7, 4), (A, 4)]
           + theme
           + [(G6, 4), (D, 12)])
    chords, beats = bars(seq)
    tline = prog(chords, beats, song.beat)
    th1, th2, th3 = 32, 96, 160                                    # theme statements (beats)
    song.stem('piano', -21, 0.45)
    song.stem('pad', -25, 0.5)
    song.stem('bass', -25, 0.1)
    song.stem('flute', -20, 0.45)
    song.stem('strings', -23, 0.55)
    song.stem('horn', -25, 0.5)
    pl = curve([(0, 0.8), (th1 * song.beat, 0.7), (th3 * song.beat - 4, 0.5), (th3 * song.beat, 0.0),
                (th3 * song.beat + 32 * song.beat, 0.0), (th3 * song.beat + 33 * song.beat, 0.6), (song.dur - 8, 0)])
    arp(song, 'piano', tline, [0, 2, 3, 1, 2, 3, 1, 2], 0.5, lambda f, v: ep_note(r, f, 1.6, 0.5 * v), octs=(-1, 0),
        level=pl, pan=0.25)
    render_pad_abs(song, 'pad', tline, attack=3.0, release=3.5, nharm=6, bright=0.3, detune=5.0, voices=2)
    shape_stem(song, 'pad', curve([(0, 0.5), (20, 1.0), (th3 * song.beat, 0.6), (song.dur, 0.8)]))
    render_bass(song, 'bass', tline, attack=0.8, release=1.6)
    mel(song, 'flute', THEME, lambda f, d: flute_note(r, f, d, attack=0.15, release=0.9, vib=0.004, breath=0.06),
        b0=th1, pan=-0.1)
    mel(song, 'flute', THEME, lambda f, d: flute_note(r, f, d, attack=0.15, release=0.9, vib=0.004, breath=0.06),
        b0=th2, tr=12, pan=-0.1, gain=0.8)
    mel(song, 'strings', THEME, lambda f, d: string_note(r, f, d + 0.3, attack=0.5, release=1.6), b0=th2, pan=0.2)
    COUNTER = [(0, 54, 4), (4, 55, 4), (8, 54, 4), (12, 52, 4), (16, 54, 4), (20, 52, 4), (24, 55, 2), (26, 57, 2),
               (28, 57, 4)]
    mel(song, 'horn', COUNTER, lambda f, d: horn_note(r, f, d + 0.2, attack=0.6, release=1.6), b0=th2, pan=-0.3)
    for t0, d, bass, voices in tline:
        if 64 * song.beat <= t0 < 96 * song.beat:
            for j, m in enumerate(sorted(voices)[2:]):
                song.add('strings', string_note(r, m2f(m), d + 0.5, attack=1.6, release=2.4), t0, pan=-0.4 + 0.8 * j,
                         gain=0.7)
    mel(song, 'piano', THEME, lambda f, d: ep_note(r, f, max(d, 1.5), 0.62), b0=th3, pan=0.0, gain=1.6)
    mel(song, 'piano', [(b, m - 12, ln) for b, m, ln in THEME if ln >= 2], lambda f, d: ep_note(r, f, d, 0.4), b0=th3,
        pan=-0.2, gain=1.2)
    return song.render(rt60=3.4), 'Homeward'


def track_hearth_of_stars():
    """Everyday life aboard. F major at 72 bpm, unhurried: Rhodes chords with a lazy syncopation, an upright bass,
    brushes and a soft kick, a steel-string guitar playing a simple tune; a bridge through B-flat minor (the
    borrowed iv); at the very end a celesta remembers the Odyssey's opening, in F."""
    song = Song('hearth_of_stars', 198.0, bpm=72)
    r = song.r
    Fmaj7 = (41, [57, 60, 64, 67])
    Dm9 = (38, [57, 60, 64, 65])
    Gm7 = (43, [58, 62, 65, 69])
    C9sus = (36, [58, 62, 64, 67])
    Am7 = (45, [55, 60, 64, 67])
    Bbmaj7 = (46, [57, 62, 65, 69])
    Bbm6 = (46, [55, 61, 65, 67])
    A7 = (45, [55, 61, 64, 67])
    A = [Fmaj7, Dm9, Gm7, C9sus] * 2
    Bs = [Bbmaj7, Am7, Gm7, C9sus, Bbmaj7, Bbm6, Am7, A7]
    Cs = [Dm9, Gm7, C9sus, Fmaj7, Bbmaj7, Bbm6, Fmaj7, Fmaj7]
    seq = [Fmaj7, Dm9, Gm7, C9sus] + A + Bs + A + Bs + Cs + A + [Fmaj7, Bbmaj7, Bbm6, Fmaj7]
    tline = prog(seq, [4] * (len(seq) - 1) + [8], song.beat)
    bar = lambda k: 4 * k                                            # noqa: E731  bar -> beats
    song.stem('rhodes', -21, 0.35)
    song.stem('bass', -23, 0.08)
    song.stem('kit', -27, 0.12)
    song.stem('gtr', -20, 0.4)
    song.stem('celesta', -24, 0.6)
    song.stem('pad', -28, 0.5)
    rolled(song, 'rhodes', tline, hits=((0, 0.5), (1.5, 0.34), (3.5, 0.3)), spread=0.02)
    render_pad_abs(song, 'pad', tline, attack=2.5, release=3.0, nharm=5, bright=0.28, detune=5.0, voices=2)
    for t0, d, bass, voices in tline:                               # upright: root, a fifth, a walk into the next
        nxt = chord_at(tline, t0 + d + 1e-6)[0]
        walk = bass + 12 + (2 if nxt > bass else -1)
        for pb, m in ((0, bass + 12), (2, bass + 19), (3, walk)):
            if pb * song.beat < d - 1e-6:
                song.add('bass', upright(r, m2f(m), 0.9 if pb == 0 else 0.7), t0 + pb * song.beat)
    kl = curve([(0, 0), (bar(4) * song.beat - 1, 0), (bar(4) * song.beat, 1.0), (bar(44) * song.beat, 1.0),
                (bar(46) * song.beat, 0.4), (song.dur - 12, 0.0)])
    for k in range(int(song.dur / song.beat)):
        t = k * song.beat
        g = float(kl(t))
        if g < 0.02:
            continue
        if k % 4 == 0:
            song.add('kit', soft_kick(r, 60, 44), t, gain=0.9 * g)
        if k % 4 in (1, 3):
            song.add('kit', brush(r, 1.0), t, gain=0.8 * g)
        song.add('kit', brush(r, 0.4, length=0.15), t + 0.5 * song.beat + 0.03, gain=0.25 * g)
    sc = scale(65, 'major', 60, 84)
    MOT = [(0, 2, 1), (1, 4, 1), (2, 5, 1.5), (3.5, 4, 0.5), (4, 2, 2), (6, 1, 1), (7, 0, 1), (8, 1, 3), (11, -1, 1),
           (12, 0, 4)]
    starts = [bar(20), bar(24), bar(28), bar(32), bar(44), bar(48)]
    for b, m, ln in develop(song, tline, MOT, starts, sc, 72, 65, vary=0.35):
        song.add('gtr', guitar(r, m2f(m), 0.75, tau=1.2), b * song.beat, pan=-0.15)
    for b, m, ln in develop(song, tline, [(0, 0, 2), (2, 2, 1), (3, 1, 1), (4, 4, 4)],
                            [bar(36), bar(38), bar(40), bar(42)], sc, 79, 65, vary=0.4):
        song.add('celesta', celesta_note(r, m2f(m), 0.7, length=max(2.5, ln * song.beat + 1.5)), b * song.beat, pan=0.3)
    mel(song, 'celesta', HEAD + [(8, 62, 4)], lambda f, d: celesta_note(r, f, 0.7, length=max(3.0, d + 2)),
        b0=bar(52), tr=3 + 12, pan=0.2)
    return song.render(rt60=2.8), 'Hearth of Stars'


MUSIC6 = {
    'odyssey': track_odyssey,
    'light_years': track_light_years,
    'deep_field': track_deep_field,
    'zephyr_isles': track_zephyr_isles,
    'aurora_veil': track_aurora_veil,
    'black_glass': track_black_glass,
    'nyx_nocturne': track_nyx_nocturne,
    'ghost_ship': track_ghost_ship,
    'homeward': track_homeward,
    'hearth_of_stars': track_hearth_of_stars,
}

# Context pools (the client's music director uses its own playlists; these are for biome "music" fields and other
# workstreams' data): the Odyssey, crossings, deep space and one pool per new star system.
MUSIC_EVENTS6 = {
    'music.odyssey': ['hearth_of_stars', 'homeward', 'safe_harbour'],
    'music.odyssey_departure': ['odyssey'],
    'music.interstellar': ['light_years', 'long_haul'],
    'music.deep_space': ['deep_field', 'tranquility'],
    'music.derelict': ['ghost_ship'],
    'music.elysian': ['zephyr_isles', 'aurora_veil'],
    'music.obsidian': ['black_glass', 'vulkar_forge'],
    'music.nyx': ['nyx_nocturne', 'deep_field'],
}
