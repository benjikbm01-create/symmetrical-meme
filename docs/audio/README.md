# Starhaven audio

Every sound and music track in Starhaven is original, synthesised from scratch by `tools/audio/generate_audio.py`. It
uses no samples, recordings or downloaded material: only oscillators, filtered noise, envelopes and a convolution reverb
with a synthetic impulse response, all written in numpy. Files are Ogg Vorbis at 44.1 kHz in
`src/main/resources/assets/starhaven/sounds/` and are registered in `assets/starhaven/sounds.json`.

- ✅ 19 sound effects (mono, so Minecraft can position them) and 6 music tracks (stereo), about 6.7 MB in total
- ✅ `sounds.json`: effect events use the subtitle keys `subtitles.starhaven.<event>`, and music events stream
- 🛠 Playing these events from game code, and the English subtitle text in the lang file, belong to the Java/lang side
- 🛠 Not yet listened to in game: the container has no audio device (see verification below)

## Regenerate
```bash
python3 tools/audio/generate_audio.py               # everything, then a verification table (≈1.5 min on 4 cores)
python3 tools/audio/generate_audio.py --only sfx    # or: --only music, or --only <name> (e.g. hatch, regolith)
python3 tools/audio/generate_audio.py --verify      # only check the existing files and sounds.json
```
Requirements: python3 with numpy, and ffmpeg built with libvorbis. Every random choice is seeded from the sound's name
and ffmpeg runs in bit-exact mode, so a re-run gives byte-identical files (checked with md5).

Verification decodes every file and fails on any of these:
- a codec other than Vorbis, or a sound effect that is not mono
- a peak above -1 dBFS or an RMS below -40 dBFS
- an effect whose first sound comes more than 50 ms in
- a music track outside 100–160 s
- a sounds.json entry with no file, or a file that no entry uses

## Levels
Effects are matched on "active" loudness: the RMS over the part of the sound within 20 dB of its loudest moment. They
target about -17 dBFS, and quieter cues sit lower on purpose (machine_hum -9 dB, charging -5 dB, scanner_scan -4 dB).
A look-ahead limiter takes off at most 4 dB on impacts, and peaks land around -3 dBFS. Music is normalised to
-20 dBFS RMS with peaks at -3.5 to -6 dBFS. Each track has a 3 s fade-in and a 9 s fade-out, so tracks can follow one
another smoothly.

## Sound effects (`sounds/sfx/`)
| Event | Length | What it is / how it is made |
|---|---|---|
| airlock_cycle | 3.3 s | Pressurisation hiss: band noise that rises in pitch and level, with flutter, low airflow and a faint whistle. Ends with a valve clunk (struck-metal modes plus a low thud). |
| airlock_door | 1.05 s | Pneumatic burst and a sliding rumble over a small motor tone, ending in a soft panel thunk. |
| machine_hum | 2.0 s | Quiet 60 Hz-family hum with a slow 0.5 Hz beat, fan noise and a faint coil whine. **Exact seamless loop.** |
| launch_ignition | 3.7 s | Igniter clunk, then a turbine whine and hiss spooling up over 2.3 s. Ignition boom (pitch-dropping sub thud, noise burst, crack), then rumble and crackle. |
| engine_roar | 4.0 s | Heavy rocket rumble: noise bands, periodic modulation, crackle and a low tone. **Exact seamless loop.** |
| touchdown | 2.3 s | Three staggered strut thuds with metallic rattle, a hydraulic compression groan and a falling hydraulic hiss. |
| docking_clamp | 2.5 s | Three metal latch clunks with ratchet teeth, a seal hiss that equalises pressure, and a final "sealed" tick. |
| oxygen_low | 1.0 s | Gentle two-tone beep (A5, then E5). |
| oxygen_critical | 1.05 s | Eight fast alternating beeps (B5/E6). Urgent but soft-edged. |
| scanner_scan | 1.6 s | Rising soft electronic chirp sweep (420 Hz to 2.4 kHz) with a fifth above, pulse gating that speeds up, and breathy noise that follows the sweep. |
| scanner_complete | 1.4 s | Bright two-note bell confirmation (E6, B6). |
| build_module | 2.9 s | Ratchets and panel clunks (assembly), then a power-up sweep that settles on a soft A/E chord. |
| dismantle_module | 2.7 s | Power-down sweep, unbolting ratchets, clunks with a release puff, and small parts clattering. |
| refuel | 2.3 s | Fluid flow: low-passed noise plus many tiny rising bubbles and occasional gulps over a soft pump tone. |
| charging | 2.2 s | Soft rising electrical whine (260 Hz to 1.4 kHz) with tremolo that speeds up and faint crackle. |
| research_complete | 2.2 s | Pleasant three-note bell arpeggio (D5, F♯5, A5) over a soft held chord. |
| discovery | 2.7 s | Short sting: a Cmaj9 pad swell, an ascending pentatonic run of glass bells, a sub swell and rising "air". |
| hatch | 2.9 s | Hatch wheel spinning down (grinding plus gear ticks that slow), a heavy round-hatch seal thunk, and a short hiss. |
| transit_whoosh | 4.6 s | Long airy swell: a noise band that sweeps up to its peak at 2.6 s and back down, with a low rumble underneath. |

## Music (`sounds/music/`, stereo, streamed)
| Event | Track | Length | Character |
|---|---|---|---|
| music.moon | Regolith (`regolith.ogg`) | 146 s | Sparse, cold, wide. D minor/Dorian with open voicings. Glass bells (one motif comes back three times, other notes chosen at random from the chord) over slow wind and a 6 s reverb. |
| music.moon | Earthrise (`earthrise.ogg`) | 136 s | Warmer and hopeful. F major at 66 bpm. A slow, rising flute-like melody; soft electric-piano arpeggios join halfway through. |
| music.orbit | Low Orbit (`low_orbit.ogg`) | 146 s | Floating plucked arpeggio with a ping-pong delay over an A major/Lydian pad. The arpeggio patterns are 6, 5 and 8 steps long, so they drift against the bar line and do not form short loops. A bell melody comes in for the last section. |
| music.orbit | Station Lights (`station_lights.ogg`) | 137 s | Warm and homely. D♭ major at 72 bpm, rolled electric-piano chords, a vibraphone melody (tremolo) and soft bass. |
| music.vessel | Wayfarer (`wayfarer.ogg`) | 137 s | Cozy interior. G major at 68 bpm. A soft heartbeat kick and muted plucked eighths form the pulse; a low flute melody and a faint room tone sit on top. |
| music.transit | Between Worlds (`between_worlds.ogg`) | 124 s | Slow swells and motion. C minor at 80 bpm. An eighth-note ostinato brightens with each 24 s swell, under a bowed-string lead and noise swells; the track ends on a C sus2 arrival. |

How the music is made: the chord progressions and melodies are written by hand in the script. They are voice-led, and a
pitch shared by two chords is held rather than struck again. The instruments are:
- additive pads: detuned voices with a soft saw-like spectrum and slow brightness drift
- an FM electric piano
- additive plucks with partials that decay one by one
- a flute with breath noise and delayed vibrato
- bells, a sub bass, and wind built from short-time-filtered noise

Each layer is balanced to a target level and sent to a stereo convolution reverb. The reverb's impulse responses are
decorrelated noise that decays exponentially and darkens as it decays. There are no square waves and no hard
clipping. Vorbis quality is 4 for effects and 1.5 for music.

## Licence
All audio here was composed and synthesised specifically for Starhaven by its generator script. It contains no
third-party samples or recordings. It is part of the project and is covered by the repository's MIT LICENSE.
