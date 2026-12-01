# Starhaven audio

Legend: ✅ implemented · 🛠 planned. Every sound and track is **original**: synthesised from scratch by this project's
scripts in `tools/audio/` (numpy oscillators, filtered noise, envelopes, synthetic convolution reverbs; encoded with
ffmpeg/libvorbis). No samples, recordings, presets or downloaded material are used anywhere. The assets are part of
Starhaven and share its licence (see `LICENSE`).

| Script | Writes |
|---|---|
| `generate_audio.py` | Stage 1–2: 19 effects, 6 tracks; the shared synthesis, mastering and verification |
| `generate_audio_stage3.py` | Stage 3: 13 effects (rover, exosuit, storm, …), 3 Mars tracks; loop seam check |
| `generate_audio_stage4.py` | Stage 4: 8 effects (oxygen, geyser, drill, submarine, Venus, Europa), 9 destination tracks |
| `generate_audio_stage5.py` + `stage5_music.py` | Stage 5: 56 events / 117 files (breathing, oxygen, craft, ambience, creatures), 13 tracks, per-track music events, `client/audio/MusicTracks.java`, `docs/audio/stage5_subtitles.json` |

Totals (measured, `generate_audio_stage5.py --verify`): **157 effect files in 96 effect events**, **31 music tracks,
5,270 s = 87.8 min**, sounds folder 48 MB (music 44 MB at Vorbis q1.5, effects 3.5 MB at q4), 153 events in
`sounds.json`.

```bash
python3 tools/audio/generate_audio_stage5.py              # all Stage 5 audio + verification (≈6 min on 4 cores)
python3 tools/audio/generate_audio_stage5.py --only sfx   # or --only music, or --only <stem> (inhale, canopy, ...)
python3 tools/audio/generate_audio_stage5.py --verify     # decode + check everything, spectra, loop seams, registry
```

## Mastering and quality bar (all stages)
Effects: mono 44.1 kHz (positionable), "active" RMS −17 dBFS plus a per-sound offset (breathing −5…−8 dB, beds −9…−16
dB), look-ahead limiter on one-shots, decoded peaks ≤ −3 dBFS, first sound within 50 ms. Loops are exact circular
signals (periodic noise, whole-cycle partials, circular STFT filters and circular reverbs) and every loop passes the
seam check (jump, high-frequency energy and spectral distance at the seam below the file's own interior maxima).
Music: stereo, −20 dBFS RMS, 5 s fade-in, 10 s fade-out, 150–240 s, through-composed (no short loops).

## How sounds are mixed in game (client only)
- **Groups.** Every Starhaven sound belongs to a group with its own volume: Music, Breathing & suit, Ambience,
  Machinery, Vehicles, Creatures, Warnings. Group volumes multiply Minecraft's own sliders (Master and the sound's
  category: breathing/warnings → Players, ambience → Ambient/Environment, machinery → Blocks, vehicles/creatures →
  Friendly Creatures, music → Music). Applied in one place (`SoundEngineMixin` → `AudioMixer.factor`).
- **Vacuum filter** (`AudioMixer`). On an airless world (the Moon, Mercury, the belt, Europa's surface, Enceladus, every
  orbit) sounds from the world reach you muffled: −8 dB plus an OpenAL EFX low-pass (high-frequency gain down to 8 %)
  where the driver supports EFX, otherwise −14 dB by volume alone. Kept clear: breathing, suit, warnings, music, UI and
  any listener-relative sound, "contact" sounds within 1.6 blocks (your own footsteps, the tool in your hand) and the
  craft you sit in. Inside a habitat, shelter, cockpit or cab on an airless world only sounds from outside it are
  muffled. Two levels (everything / outside-only) glide over ~0.8 s, so airlocks, hatches and cockpits crossfade;
  playing sounds are updated while the filter moves. Under water nothing is muffled (water carries sound). Strength:
  0–100 % (default 85 %).
- **Warnings** keep their meaning but cannot chatter: repeats of `oxygen_low` within 8 s and of `oxygen_critical`
  within 2.5 s are dropped on the client.
- **Debug log**: `-Dstarhaven.audiolog=true` prints `[audio]` lines for every start, stop, release, crossfade, context
  change and veto.

## Breathing ✅ (`BreathingSounds`)
Plays while the full spacesuit is sealed against a hostile environment (`ClientState.air == VACUUM`, from the
server's Environment packet; Mars, Venus and Titan count too, since their air is not breathable). Breath cycle =
inhale take → short turn (sometimes a held breath) → exhale take → pause, every interval randomised (±15 %).
Takes: 6 calm inhales, 6 calm exhales, 4 heavy inhales, 4 heavy exhales, 4 gasps (shuffle bag: never the same take
twice in a row) with a small random pitch (±6 %) and level per breath. An exertion level rises quickly with activity
and falls slowly (resting/seated/crouching 0, standing 0.1, walking 0.35, climbing 0.55, swimming 0.6, sprinting 0.85),
so you keep panting after a sprint. Cycle length: resting ≈ 6 s, walking ≈ 3.6 s, sprinting ≈ 2.2 s. Below the
low-oxygen warning (60 O₂) breaths are heavy and quicker; at or below the critical warning (20 O₂) they become strained
gasps (≈ 1.4 s cycles, paired gasps with shaky releases). Stops at once when you unseal, die or change world.
Synthesis: noise through drifting vocal-tract formants, nasal or open-mouth variants, turbulence flutter, voicing for
strain, inside a simulated helmet (sub-3 ms visor reflections, boxy resonance, comms band-limit, tight room).

## Oxygen ✅ (`OxygenCues`; refill, low and critical come from the server as before)
| Event | When |
|---|---|
| `oxygen.suit_pressurise` | the helmet seals: from breathable air into vacuum with the full suit (cooldown 5 s) |
| `oxygen.tank_depleted` | one oxygen tank runs dry while you are in vacuum and others still hold air (cooldown 3 s) |
| `oxygen.reserve` | the last tank runs dry and you breathe the suit's own supply: emergency reserve (cooldown 10 s) |
| `oxygen.escape` | the habitat/vessel/shelter air you breathe drops by ≥ 8 % in one update (a breach; cooldown 10 s) |
| `oxygen.hiss_leak` (Stage 4 loop) | continues while that air keeps falling fast, then fades |
| `oxygen.generator` | loop at each working Oxygen Generator (LIT) within 16 blocks, nearest three |
| `oxygen_low`, `oxygen_critical`, `oxygen.refill` | unchanged server cues (now rate-limited on the client) |

## Spacecraft and vehicles ✅ (`VehicleSounds`)
Loops follow their entity and glide in volume/pitch; never restarted per tick; released when the craft is removed or
leaves the 48-block range, killed on dimension change, death or leaving the world. At most six craft are voiced.
| Craft | Sounds |
|---|---|
| Skylark / Kestrel | `ship.engine_start` when a pilot sits in on the ground, `ship.engine_idle` while crewed, `ship.thrust` during the automatic launch/descent and whenever it moves fast (manual flight: throttle from speed, pitch 0.8–1.15), `ship.hover` when crewed, airborne and slow, `ship.landing_gear` 2 s before touchdown, `ship.shutdown` when the pilot leaves, `ship.fuel_warning` for the pilot below 15 % fuel (every 30 s at most), `ship.nav_beep` when the cockpit or navigation screen opens. Inside the cockpit everything is 40 % quieter. The server's periodic `engine_roar` is dropped while a thrust loop covers it. `launch_ignition`, `touchdown`, `docking_clamp` and `transit_whoosh` are unchanged. |
| Rover | `rover.wheels` (gravel/tyre loop with speed), `rover.suspension` knocks on bumps; the driver's motor loop and `rover.start` are Stage 3's |
| Exosuit | `exosuit.joint` whirrs when it starts, stops or turns; `exosuit.drill` loop while its pilot mines; footsteps and servo as before |
| Selkie submersible | for the pilot: `submarine.motor` hum and `submarine.water` rush, both with speed; sonar as before |
| Charging | `charging` / `rover.charge` from the docking port and charging pad, as before |

## Ambience ✅ (`Ambience`)
Keyed by dimension id, so `starhaven:viridia`, `neridia`, `aetheris` and `vulkar` sound right the day they exist.
A context (place + inside/suit/cab/under water) must hold 0.5 s before the beds crossfade (≈ 1 s).
| Context | Bed | Details (random gaps) |
|---|---|---|
| inside a habitat or vessel | `ambient.habitat` (ventilation, fan, mains hum) | `ambient.habitat_detail` ×4 (pump, relay, warming pipe, air handler) 20–60 s |
| sealed suit on an airless world | `ambient.suit` (suit-quiet: fan whisper, electronics) | `ambient.suit_detail` ×3 (creak, visor tick, comms blip) 25–70 s, plus the place's details |
| under water (not Earth) | `ambient.underwater` | `creature.small_fish.bubbles`, rare far `creature.leviathan.call` |
| Earth | `ambient.earth` breeze (outdoors, not in rain) | `ambient.earth_bird` ×4 by day |
| Moon | (suit only) | — |
| Mercury | — | `ambient.metal_tick` ×3 |
| Venus | `venus.wind` | `ambient.rumble` ×2 |
| Mars | `ambient.mars_wind` (fades as a dust storm's own wind takes over) | — |
| Asteroid belt | — | `ambient.distant_mining` ×2 |
| Europa | — | `ambient.ice_crack` ×3, `europa.ice_creak` |
| Titan | `ambient.titan_wind` | `ambient.liquid` ×3 (methane lapping) |
| Enceladus | — | `ambient.ice_crack`, distant `geyser.burst` |
| Viridia 🛠 world | `ambient.viridia` (insect drones, rustle, living hum) | forest critter chirps, glider whistles |
| Neridia 🛠 world | `ambient.surf` (waves on a long shore) | glider whistles; `ambient.underwater` below |
| Aetheris 🛠 world | `ambient.aetheris` (crystalline resonance) | crystal chimes |
| Vulkar 🛠 world | `ambient.vulkar` (rumble, lava bubbling, gas) | `ambient.eruption` ×2, lava-beast rumbles |
In a cockpit or cab the place's bed plays at 30 %. Beds are exact 6–8 s loops.

## Creature kit ✅ (events for the creature system)
Generic original calls, positional (mono), registered in `ModSounds` (`CREATURE_*`). Use `level.playSound(...)` with
`SoundSource.NEUTRAL` (or `HOSTILE` for predators); takes are picked by Minecraft at random.
Wired to all 17 species (Stage 5E; the table of which species uses which event is in `docs/CREATURES.md`, "Sounds"):
each species' definition names the kit event and keeps a vanilla fallback.
| Event | Takes | Range | Character |
|---|---|---|---|
| `creature.small_fish.chirp` | 3 | 12 | quick squeaky FM chirps |
| `creature.small_fish.bubbles` | 2 | 10 | little bubble streams |
| `creature.vent_grazer.click` | 3 | 16 | mandible clicking runs, slowing |
| `creature.leviathan.call` | 2 | 160 | vast distant voiced call through two formants, growl, long underwater tail (6–8 s) |
| `creature.forest_critter.chirp` | 3 | 16 | trill / rising two-note / rough croak |
| `creature.herd_beast.grunt` | 3 | 24 | low round grunt or huff |
| `creature.glider.whistle` | 3 | 40 | long airy gliding whistle |
| `creature.crystal_chime.chime` | 3 | 20 | cluster of glassy chimes |
| `creature.lava_beast.rumble` | 2 | 32 | deep throaty rumble with crackle |
| `creature.predator.hiss` | 2 | 24 | swelling warning hiss with a dry rattle |
| `creature.predator.growl` | 2 | 24 | low rough pulsing growl |
| `creature.small.hurt` / `creature.large.hurt` | 2 / 2 | 16 | generic hurt yelps |
| `creature.small.death` / `creature.large.death` | 1 / 1 | 16 | generic death calls |

## Music ✅ (`MusicDirector`)
Starhaven chooses the music in its places (and on Earth unless "Music on Earth" is off); Minecraft's music
manager is paused there (`MusicManagerMixin`). With the director off, biome music plays as in Stage 4 (the `music`
fields of the biomes and the Mars storm/habitat mixin).
- **Near-continuous** by default: 3–11 s between tracks; with "Silences between tracks" on, 1–3 min (vanilla-like).
- **Crossfades**: 5 s to a new place or after a minute, 3 s for urgent contexts, 4 s for cues.
- **Hysteresis**: a context must hold 8 s (habitat in/out, under water) or 1 s (danger, travel) before music reacts; a
  new world reacts at once. A track that still fits the new context keeps playing; one that does not still gets at
  least 60 s unless the change is urgent. Shuffle bag per playlist; the last three tracks are not repeated.
- **Cues** (each at most once per 10 min, never over an urgent context): launch (your ship starts its ascent →
  Ignition), discovery (a discovery sting → First Signal), coming home (a journey ends on Earth → Home Ground);
  arriving anywhere else crossfades to that place's music at once.
- **Danger**: a Mars dust storm (Dust Front, Pressure Drop) or gasping on critical oxygen (Pressure Drop); stays for
  30 s after it passes, so it does not flicker.

| Context | Playlist |
|---|---|
| Earth | Home Ground, Long Summer, Earthrise |
| Moon | Regolith, Tranquility, Earthrise |
| Earth / lunar / Mars orbit | Low Orbit, Station Lights + Tranquility / Regolith / Rust and Stars |
| Mars | Red Horizon, Rust and Stars |
| Mercury · Venus · Titan | own track + Tranquility |
| Asteroid belt | Drift Field, Long Haul |
| Jupiter / Saturn orbit | Banded Giant / Ringlight + Low Orbit |
| Europa · Enceladus | Glass Shell / Snowlight + Regolith; under Europa's ice: Under the Ice |
| Viridia · Neridia · Aetheris · Vulkar | Canopy + First Signal · Abyssal + Under the Ice · Prism Choir + First Signal · Vulkar Forge + Sulphur Veil |
| other Starhaven worlds | Tranquility, Low Orbit |
| habitat (Mars habitat) | Safe Harbour, Hearthlight, Station Lights (Hearthlight first on Mars) |
| Wayfarer interior | Wayfarer, Safe Harbour, Station Lights |
| travel (transit) | Long Haul, Between Worlds (Ignition may finish) |

### All 31 tracks (measured lengths)
| Track | Stage | Length | Use / character |
|---|---|---|---|
| Regolith | 1 | 146 s | Moon: sparse cold glass bells, D Dorian |
| Earthrise | 1 | 136 s | Moon/Earth: hopeful flute, F major |
| Low Orbit | 2 | 146 s | orbits: floating ping-pong arpeggios, A Lydian |
| Station Lights | 2 | 137 s | orbits/habitats: warm piano and vibraphone, D♭ major |
| Wayfarer | 2 | 137 s | vessel interior: heartbeat pulse, low flute, G major |
| Between Worlds | 2 | 124 s | transit: swelling ostinato, C minor |
| Red Horizon | 3 | 204 s | Mars surface |
| Dust Front | 3 | 184 s | Mars storm / danger |
| Hearthlight | 3 | 168 s | Mars habitat |
| Quicksilver | 4 | 160 s | Mercury |
| Sulphur Veil | 4 | 166 s | Venus |
| Drift Field | 4 | 160 s | asteroid belt |
| Banded Giant | 4 | 180 s | Jupiter orbit |
| Glass Shell | 4 | 166 s | Europa |
| Under the Ice | 4 | 172 s | Europa's ocean |
| Ringlight | 4 | 164 s | Saturn orbit |
| Amber Haze | 4 | 168 s | Titan |
| Snowlight | 4 | 156 s | Enceladus |
| Home Ground | 5 | 182 s | Earth: warm, nostalgic; fingerpicked guitar, flute tune (three times, last an octave up with strings), G major 76 |
| Long Summer | 5 | 186 s | Earth: rolled piano, string swell, celesta answers, D Mixolydian 70 |
| Tranquility | 5 | 182 s | Moon: lonely, minimal; single piano notes, a 3-note motif in changing registers, E minor 60 |
| Safe Harbour | 5 | 184 s | habitats: comfort; piano, vibraphone tune, heartbeat, room tone, E♭ major 66 |
| Ignition | 5 | 166 s | launch: ostinato builds to drums, horns and choir, turns to E♭ major, calm coda, C minor 92 |
| Long Haul | 5 | 230 s | long travel: 7-step ping-pong plucks against 4/4, pulse, string melody, A Dorian 84 |
| First Signal | 5 | 162 s | discovery: glass-bell cascades, opening choir, climbing celesta, F Lydian 72 |
| Pressure Drop | 5 | 176 s | danger: low D/E♭ ostinato, frame drums, clock ticks, string clusters, no tune, D Phrygian 100 |
| Canopy | 5 | 182 s | Viridia: marimbas in 3 against 4, lush pad, trilling bird flute, A Lydian 88 |
| Abyssal | 5 | 206 s | Neridia: deep low-passed currents, pulses, whale calls, far choir, glowing celesta, C♯ minor 54 |
| Prism Choir | 5 | 180 s | Aetheris: turning wordless choir, crystal ping-pong arpeggios, shimmer, bowed crystal, B Lydian 60 |
| Vulkar Forge | 5 | 170 s | Vulkar: 3+3+2 drums, low horn theme, full choir, string ostinato, thunder, D minor 72 |
| Rust and Stars | 5 | 190 s | Mars (second): echoing guitar, lonely horn, dust and wind, E Dorian 74 |
Stage 5 melodies are motif developments (`stage5_music.develop`): a hand-written motif restated phrase by phrase over
hand-written progressions, settling long notes on chord tones and varying inner notes; arrangements fade stems in and
out over the form. Every track also has its own event `music.track.<name>`; context pools `music.earth`,
`music.habitat`, `music.launch`, `music.travel`, `music.discovery`, `music.danger`, `music.viridia`, `music.neridia`,
`music.aetheris`, `music.vulkar` can be used as biome music.

## Settings ✅ (PDA → "Audio" in the title bar; `config/starhaven-client.properties`)
| Key | Default | Meaning |
|---|---|---|
| `audio.music`, `audio.breathing`, `audio.ambience`, `audio.machinery`, `audio.vehicles`, `audio.creatures`, `audio.warnings` | 1.0 (breathing 0.8) | group volumes 0–1, multiplied with Minecraft's sliders |
| `audio.vacuum_filter` | 0.85 | vacuum muffling strength 0–1 (0 = off) |
| `audio.music_director` | true | Starhaven chooses and crossfades the music (false: biome music) |
| `audio.earth_music` | true | the director also plays on Earth (false: Minecraft's Overworld music) |
| `audio.silence_gaps` | false | vanilla-style minutes of silence between tracks |
Every row explains itself when hovered. `sky_quality` and any other key in the file are kept.

## Performance
Bounded instances: ≤ 3 ambience beds, ≤ 6 voiced craft (≤ 3 loops each), ≤ 3 generator loops, one breath and one
music track (plus one fading). Loops are steered, never restarted. Nothing runs on the server. Allocation-free per-tick
paths except the vacuum filter's channel refresh (only while it moves, or twice a second while it is on) and the
once-a-second craft/generator scans.

## Verification (what ran, what did not)
- ✅ Every file exists, decodes as Vorbis, effects are mono, peaks ≤ −1 dBFS (decoded peaks −2…−20 dBFS), no late
  starts, music 150–240 s, every loop passes the seam check, `sounds.json` references only existing files and every
  file is referenced, every Stage 5 event is registered in `ModSounds` and has its subtitle in the lang file
  (`generate_audio_stage5.py --verify`).
- ✅ Builds and GameTests; a real client walk (`audio-walk` marker, see `docs/TESTING.md`) checked the managers'
  decisions through the audio log: breathing starts in vacuum and stops inside the habitat, beds crossfade, the vacuum
  filter switches levels, everything stops on dimension change and death, the music director changes context.
- ⚠ **Not heard.** The sandbox has no audio device (OpenAL cannot open one), so nothing here was listened to, and
  the OpenAL EFX low-pass path never executed (it is probed at run time and falls back to volume-only muffling).
  Spectral profiles and level curves printed by the verify step are the listening proxy. Listening on a real machine
  is still to do.
