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
| `generate_audio_stage5.py` + `stage5_music.py` | Stage 5: 56 events (oxygen, craft, ambience, creatures; the five retired `breath.*` events point at one silent file since Stage 7), 13 tracks, per-track music events, `client/audio/MusicTracks.java`, `docs/audio/stage5_subtitles.json` |
| `generate_audio_stage6.py` + `stage6_music.py` | Stage 6: 42 effect events / 59 files (the Odyssey, the interstellar drive, nine worlds, deep space), 10 tracks, 8 music pools, subtitles merged into the lang file and `docs/audio/stage6_subtitles.json`; rewrites `MusicTracks.java` |

Totals (measured, `generate_audio_stage6.py --verify`): **216 effect files in 138 effect events**, **41 music tracks,
7,272 s = 121.2 min**, sounds folder 64.3 MB (Stage 6 added 2.23 MB of effects and 15.0 MB of music), 213 events in
`sounds.json`. (Stage 5 alone: 157 files in 96 events, 31 tracks, 87.8 min, 48 MB.) Stage 7: the 24 breath takes
(344 KB) were deleted and replaced by one 3.6 KB silent file: 193 effect files, sounds folder 64.0 MB, still 213 events.

```bash
python3 tools/audio/generate_audio_stage5.py              # all Stage 5 audio + verification (≈6 min on 4 cores)
python3 tools/audio/generate_audio_stage5.py --only sfx   # or --only music, or --only <stem> (inhale, canopy, ...)
python3 tools/audio/generate_audio_stage5.py --verify     # decode + check everything, spectra, loop seams, registry
```
```bash
python3 tools/audio/generate_audio_stage6.py              # all Stage 6 audio + verification (≈7 min with --jobs 2)
python3 tools/audio/generate_audio_stage6.py --only sfx   # or --only music, or --only <stem> (reactor, odyssey, ...)
python3 tools/audio/generate_audio_stage6.py --verify     # everything above + Stage 6 registry, LUFS, loop seams
```

## Mastering and quality bar (all stages)
Effects: mono 44.1 kHz (positionable), "active" RMS −17 dBFS plus a per-sound offset (beds −9…−16 dB), look-ahead limiter on one-shots, decoded peaks ≤ −3 dBFS, first sound within 50 ms. Loops are exact circular
signals (periodic noise, whole-cycle partials, circular STFT filters and circular reverbs) and every loop passes the
seam check (jump, high-frequency energy and spectral distance at the seam below the file's own interior maxima).
Music: stereo, −20 dBFS RMS, 5 s fade-in, 10 s fade-out, 150–240 s, through-composed (no short loops).

## How sounds are mixed in game (client only)
- **Groups.** Every Starhaven sound belongs to a group with its own volume: Music, Suit, Ambience,
  Machinery, Vehicles, Creatures, Warnings. Group volumes multiply Minecraft's own sliders (Master and the sound's
  category: suit/warnings → Players, ambience → Ambient/Environment, machinery → Blocks, vehicles/creatures →
  Friendly Creatures, music → Music). Applied in one place (`SoundEngineMixin` → `AudioMixer.factor`).
- **Vacuum filter** (`AudioMixer`). On an airless world (the Moon, Mercury, the belt, Europa's surface, Enceladus, every
  orbit) sounds from the world reach you muffled: −8 dB plus an OpenAL EFX low-pass (high-frequency gain down to 8 %)
  where the driver supports EFX, otherwise −14 dB by volume alone. Kept clear: suit, warnings, music, UI and
  any listener-relative sound, "contact" sounds within 1.6 blocks (your own footsteps, the tool in your hand) and the
  craft you sit in. Inside a habitat, shelter, cockpit or cab on an airless world only sounds from outside it are
  muffled. Two levels (everything / outside-only) glide over ~0.8 s, so airlocks, hatches and cockpits crossfade;
  playing sounds are updated while the filter moves. Under water nothing is muffled (water carries sound). Strength:
  0–100 % (default 85 %).
- **Warnings** keep their meaning but cannot chatter: repeats of `oxygen_low` within 8 s and of `oxygen_critical`
  within 2.5 s are dropped on the client.
- **Debug log**: `-Dstarhaven.audiolog=true` prints `[audio]` lines for every start, stop, release, crossfade, context
  change and veto.

## Breathing — removed in Stage 7 ✅
Players asked for the recurring breathing to go completely, and it is gone: no spacesuit breathing loop, no
inhale/exhale takes, nothing driven by walking, sprinting or swimming, nothing in rovers, exosuits, submersibles,
spacecraft or the Odyssey. The client's `BreathingSounds` manager was deleted; nothing in the mod plays a `breath.*`
event any more.
- **Registry ids kept** (they are permanent): `breath.inhale`, `breath.exhale`, `breath.inhale_heavy`,
  `breath.exhale_heavy`, `breath.gasp` stay registered in `ModSounds` and defined in `sounds.json`, but all five point
  at one 50 ms silent file (`sfx/retired/silence.ogg`, 3.6 KB) and carry no subtitle. The 24 Stage 5 takes (344 KB)
  were deleted. The generator keeps their synthesis code only as a record (`RETIRED5` in `generate_audio_stage5.py`).
- **Never played, from any source**: `AudioMixer.veto` drops every `starhaven:breath.*` sound before it starts (a
  server, `/playsound`, a datapack or an older client), and `RetiredSounds.stopAll()` stops any still playing on every
  world change, death and disconnect, so an old loop can never continue in an existing world.
- **Settings**: the "Breathing & suit" slider became **Suit** (`audio.suit`, default 0.8: the suit sealing, refills
  and the suit's quiet hum). The old `audio.breathing` key is ignored when read and dropped on the next save; every
  other key in `starhaven-client.properties` is kept.
- **Unchanged**: oxygen consumption (1 O₂ a second in a sealed suit, more in heat, cold and storms), tanks, the HUD,
  the oxygen warnings and alarms (`oxygen_low`, `oxygen_critical`, `oxygen.reserve`, `oxygen.tank_depleted`,
  `oxygen.escape`, the leak hiss), the suit sealing cue, life support, ship/thruster/vehicle sounds, ambience and music.
  The danger music on critical oxygen still plays (it never depended on the breath sounds).
- Tested: GameTest `Stage6AudioGameTests.breathingSoundsRetired`, and a real client walk (`audio7-walk`, TESTING.md
  Stage 7A) on the Moon in a suit, a rover and a Skylark: no `breath.*` sound started; three `/playsound breath.*` from
  the server were vetoed; `oxygen_low` and `oxygen_critical` played.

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
| `audio.music`, `audio.suit`, `audio.ambience`, `audio.machinery`, `audio.vehicles`, `audio.creatures`, `audio.warnings` | 1.0 (suit 0.8) | group volumes 0–1, multiplied with Minecraft's sliders |
| `audio.vacuum_filter` | 0.85 | vacuum muffling strength 0–1 (0 = off) |
| `audio.music_director` | true | Starhaven chooses and crossfades the music (false: biome music) |
| `audio.earth_music` | true | the director also plays on Earth (false: Minecraft's Overworld music) |
| `audio.silence_gaps` | false | vanilla-style minutes of silence between tracks |
Every row explains itself when hovered. `sky_quality` and any other key in the file are kept.

## Performance
Bounded instances: ≤ 3 ambience beds, ≤ 6 voiced craft (≤ 3 loops each), ≤ 3 generator loops and one
music track (plus one fading). Loops are steered, never restarted. Nothing runs on the server. Allocation-free per-tick
paths except the vacuum filter's channel refresh (only while it moves, or twice a second while it is on) and the
once-a-second craft/generator scans.

## Verification (what ran, what did not)
- ✅ Every file exists, decodes as Vorbis, effects are mono, peaks ≤ −1 dBFS (decoded peaks −2…−20 dBFS), no late
  starts, music 150–240 s, every loop passes the seam check, `sounds.json` references only existing files and every
  file is referenced, every Stage 5 event is registered in `ModSounds` and has its subtitle in the lang file
  (`generate_audio_stage5.py --verify`).
- ✅ Builds and GameTests; a real client walk (`audio-walk` marker, see `docs/TESTING.md`) checked the managers'
  decisions through the audio log: (Stage 5, since removed: breathing started in vacuum and stopped inside the habitat) beds crossfade, the vacuum
  filter switches levels, everything stops on dimension change and death, the music director changes context.
- ⚠ **Not heard.** The sandbox has no audio device (OpenAL cannot open one), so nothing here was listened to, and
  the OpenAL EFX low-pass path never executed (it is probed at run time and falls back to volume-only muffling).
  Spectral profiles and level curves printed by the verify step are the listening proxy. Listening on a real machine
  is still to do.

## Stage 6 — the Odyssey, the interstellar drive, new stars, deep space
Status: ✅ assets, registry and client wiring; the Odyssey, the nine worlds and the deep-space sites themselves are
other workstreams' (🛠 until they merge) — their sound works through the hooks and tables below the day they exist.
Same quality bar as above (mono effects at q4, exact loops, music at −20 dBFS active RMS, stereo q1.5).

### Hooks for other workstreams (`client.audio.AudioHooks`, client only)
| Hook | Default | Who sets it |
|---|---|---|
| `Function<BlockPos, String> ODYSSEY_ROOM` | `p -> null` | the Odyssey merge: `p -> OdysseyLayout.roomAt(l.getX(), l.getY(), l.getZ()).map(Room::id).orElse(null)` with `l = AudioHooks.local(p)` (cell-relative: `x mod 128`, `y − 64`, `z`); must return null outside an Odyssey cell |
| `BooleanSupplier ABOARD_ODYSSEY` | in `vessel_interiors` and the synced vessel status says `class` = `odyssey` (new field in `ModNetwork.sendVesselStatus`), or a room is found | only if the Odyssey is synced differently |
| `BooleanSupplier INTERSTELLAR` | `DriveSounds`: a synced transit whose destination's star (`Planets.star`) differs from the star of the place it started from (remembered on the client) | only if Odyssey journeys stop using the Transit packet |
| `BiFunction<String dim, BlockPos, String> DEEP_SPACE_SITE` | keyword in the dimension id: `derelict`/`wreck` → derelict, `abandoned`/`station` (not orbit) → station, `nebula`, `black_hole`/`event_horizon`/`singularity` → black_hole, `anomaly`, `deep_space` (the position may be null) | the deep-space workstream, if its ids differ |

Room ids are matched by keyword (`OdysseyAcoustics.kindOf`: reactor/engine/drive/power/generator → engineering;
life/oxygen/hydro/garden/air/water → life support; hangar/bay/dock/garage → hangar; bridge/helm/nav/comms/command →
bridge; quarter/berth/cabin/bunk/lounge/mess/galley/commons/crew/captain → quarters; lab/med/science/observ/research →
lab; airlock/cargo/storage/hold/corridor/hall/stair/lift or anything else → corridor); `OdysseyAcoustics.ROOM_KINDS`
takes exact overrides. Server-side events for the Odyssey's blocks: `odyssey.door_open` / `door_close` (pressure doors),
`odyssey.hangar_mechanism` (a bay cycles), `odyssey.docking_clamps`, `odyssey.docking` (craft docked),
`odyssey.announce` / `announce_done` (ship-wide notices): `level.playSound(null, pos, ModSounds.ODYSSEY_*, …)`.

### Room acoustics aboard the Odyssey ✅ (`OdysseyAcoustics`; tested with a stand-in layout, see TESTING.md)
Every 5 ticks the room hook is asked about the player's block and 32 points around it (8 directions × 4, 8, 12, 16
blocks, same deck). The player's room plays at its level; other rooms bleed in by distance within their reach:
`level × 0.7 × (1 − d/reach)²`. Each loop sits two blocks from the player towards the sampled part of its rooms (it
comes from the right side and moves as you walk), glides over 1.5 s; at most three kinds play, and a loop unheard for
15 s is let go (doorways do not restart anything). Nothing plays through the whole ship except the hull bed.

| Kind | Loop | Level, reach | Details |
|---|---|---|---|
| engineering | `odyssey.reactor` (transformer hum, coolant, whine, core) | 0.85, 20 | `odyssey.vibration` ×3, 15–45 s |
| life support | `odyssey.life_support` (scrubbers, 2 s pump cycle, compressor) | 0.7, 12 | `odyssey.life_support_detail` ×3 |
| hangar | `odyssey.hangar_field` (bay field hum and shimmer, crackle, big hall) | 0.7, 18 | — |
| bridge | `odyssey.bridge` (computer room tone, quiet console chatter) | 0.65, 8 | `odyssey.nav_beep` ×4, 4–16 s |
| quarters | `odyssey.room_tone` (almost silence) | 0.7, 4 | — |
| lab | `odyssey.ventilation` | 0.4, 6 | `odyssey.nav_beep`, sparse |
| corridor | `odyssey.ventilation` (duct air, fan blade, duct resonance) | 0.55, 6 | — |

Inside the Odyssey (air = vessel) the ambience bed is `odyssey.engine_deep` (the drive through the hull, 0.45; ×1.5
during an interstellar crossing) with rare `odyssey.vibration`, instead of the habitat bed. The navigation screen
beeps with `odyssey.nav_beep` aboard the Odyssey.

### Journeys ✅ (`DriveSounds`)
Interstellar journey (any craft): `drive.spool_up` when it begins → after 6 s `drive.engage` and the
`drive.interstellar` loop (a Shepard rise that climbs for ever, a drone, the fold's hiss; 0.6 aboard the Odyssey, 0.45
in a shuttle) → 4 s before the end `drive.disengage` and the loop fades → `drive.arrival` when it ends (also after any
Odyssey journey). Aboard the Odyssey its departure (the vessel starts its ascent) plays `odyssey.announce` and the
music cue "Odyssey".

### Ambience for the new worlds and deep space ✅ (`Ambience.PLANETS` by planet id, `Ambience.SITES`)
Looked up after the dimension table, by planet id (`AudioHooks.planetId`: the registered planet, else the dimension's
path), so a new world needs one row. A deep-space site overrides the place and counts as airless (vacuum filter).

| Place | Bed | Details |
|---|---|---|
| zephyria | `ambient.zephyria` (high gusting wind, waterfall roar far below, a cliff whistle) | glider whistles |
| aurora | `ambient.aurora` (luminous chord hum, insect pulses, leaves) | crystal chimes, critter chirps |
| pelagia | `ambient.pelagia` (one long ocean swell, wind over water, spray) | glider whistles |
| ferrus | `ambient.ferrus` (dry wind singing in iron spires, grit on metal) | `ambient.metal_groan` ×2, metal ticks |
| tempest | `ambient.tempest` (gale, endless thunder roll, static) | `ambient.lightning` ×2, `ambient.static_burst` ×2 |
| infernum | `ambient.infernum` (magma roar, lava blorps, flames, gas) | `ambient.magma_burst` ×2, eruptions |
| noctis | `ambient.noctis` (still night, blooming pentatonic glow tones, trills) | `ambient.glow_chirp` ×3 |
| glacius | `ambient.glacius` (thin whistling wind, blowing ice crystals) | `ambient.ice_groan` ×2, ice cracks |
| umbra | `ambient.umbra` (beating, bending sub tones, thin whistle, formant sigh) | `ambient.gravity_pulse` ×2 |
| derelict · station | `ambient.derelict` (dead air, buzzing broken light, hull groan, drip) | `ambient.derelict_creak` ×3 (+ vibration) |
| nebula · black hole · anomaly | `ambient.nebula` · `ambient.black_hole` (rotating rumble, distorted drone) · `ambient.umbra` | static · gravity pulses |

### Music ✅ (`MusicDirector`)
New contexts, in priority order: **interstellar** (an interstellar transit: Light Years, Long Haul, Deep Field; Odyssey
and Ignition may finish; urgent) before travel; danger as before; **derelict** / **deep_space_observation** (a
deep-space site where the player is, or where the Odyssey is parked: Ghost Ship, Deep Field · Deep Field, Light Years,
Tranquility); aboard the Odyssey: **odyssey_departure** while it ascends (Odyssey), else **odyssey_interior** (Hearth of
Stars, Homeward, Safe Harbour, Station Lights), before the generic vessel context. Cues: the Odyssey departs →
Odyssey; boarding the Odyssey after ≥ 3 min away → Homeward ("returning to the flagship"). Places: the dimension table,
then `MusicDirector.PLANETS` by planet id (zephyria, aurora, pelagia, ferrus, tempest, infernum, noctis, glacius,
umbra), then `MusicDirector.STARS` by the planet's star (`elysian`: Zephyr Isles, Aurora Veil, First Signal;
`obsidian`: Black Glass, Vulkar Forge, Sulphur Veil; `nyx`: Nyx Nocturne, Deep Field, Tranquility; `halcyon`: First
Signal, Canopy, Prism Choir, Low Orbit — Halcyon's orbit used the generic pool before). Pools for biome `music`
fields: `music.odyssey`, `music.odyssey_departure`, `music.interstellar`, `music.deep_space`, `music.derelict`,
`music.elysian`, `music.obsidian`, `music.nyx`.

| Track | Length | LUFS | Use / character |
|---|---|---|---|
| Odyssey | 200 s | −18.7 | departure: the Odyssey's eight-bar theme (D major: rising fifth, turn, fall to the dominant, climb to the octave) on horns over a string ostinato, the strings take it; heroic B♭–C–D middle with drums and choir; the climax lifts it to E major; celesta coda; 80 bpm |
| Light Years | 226 s | −17.8 | interstellar crossing: hypnotic ping-pong eighth pulse, flute over the Lydian fourth, a darker cello middle through E♭, Cm, G♭ with a far choir, both together at the end; B♭ Lydian 72 |
| Deep Field | 216 s | −17.7 | observation: no beat; sub drone, bowed metal, three pentatonic piano phrases the strings take up, far 'oo' voices, gravity glides, stars; E♭ minor |
| Zephyr Isles | 180 s | −17.3 | Elysian (Zephyria, Pelagia): harp waltz in flowing eighths, a leaping flute tune, strings answer, wind, water-drop bells; C Lydian 3/4 96 |
| Aurora Veil | 204 s | −17.6 | Elysian (Aurora): Rhodes, a glass-harmonica tune, echoing celesta, heartbeat, choir, shimmer; E major with A minor and C major borrowed; 64 |
| Black Glass | 178 s | −18.8 | Obsidian: 7/8 (2+2+3) forge drums and struck iron, low-string ostinato, a heavy falling horn theme, a dark choir against the major dominant; C Phrygian |
| Nyx Nocturne | 218 s | −17.8 | Nyx: a low reed tune, music-box answers, chromatic-mediant harmony (Fm–D♭–Am–E), far calls, frost glints; F minor 58 |
| Ghost Ship | 192 s | −19.0 | derelict: string clusters, heartbeat, metal down dead corridors; a detuned piano plays the Odyssey's opening in A minor and breaks off sooner each time |
| Homeward | 190 s | −17.9 | returning to the flagship: piano arpeggios; the theme on flute, then strings and flute with a horn counter-line, last on the piano alone; D major 68 |
| Hearth of Stars | 198 s | −18.9 | life aboard: lo-fi Rhodes, walking upright bass, brushes, a steel-string guitar tune, a B♭-minor bridge; a celesta remembers the theme in F at the end; F major 72 |

33.4 min, 15.0 MB. Reference Stage 5 tracks measure −17.6 (Safe Harbour) … −18.6 (Vulkar Forge) LUFS; the new ones
sit in the same range, peaks −3.1 … −5.4 dBFS, level movement 2.9–7.7 dB (Odyssey and Homeward build and resolve most).

### Verification (Stage 6)
- ✅ `generate_audio_stage6.py --verify` → STAGE 6 VERIFY OK: every file decodes, effects are mono, no peak above
  −1 dBFS, no late start (seven sounds that swelled in first failed and now begin with a real transient: a relay, a
  knock, the first ice ticks), all 20 Stage 6 loops pass the seam check (loops are rotated to begin at their quietest
  10 ms, `quiet_seam`, after `odyssey.engine_deep`, almost all sub-bass, failed the jump test at 1.40 on codec edge
  error), music 150–240 s, integrated loudness −17.3 … −19.0 LUFS, every event registered in `ModSounds`, every
  subtitle in the lang file, every track's length in `MusicTracks`.
- ✅ GameTest `Stage6AudioGameTests.everySoundHasDefinitionAndFiles`: every registered Starhaven sound event has a
  definition, every file named exists in the mod, every subtitle has text, every track has its event and file.
- ✅ Client audio walk (`audio6-walk`, stand-in hooks; TESTING.md): the managers' decisions, not playback.
- ⚠ **Not heard.** No audio device in the sandbox: nothing was listened to by a person; spectra, LUFS, level curves and
  the seam checks are the listening proxy. The real Odyssey layout, worlds and sites do not exist on this branch.

## Stage 7A — mix review ✅ (levels measured, nothing heard)
Method: EBU R128 integrated loudness of each repetitive sound (ffmpeg `ebur128`; short loops played 8× so the gate has
material), then "as played" = file LUFS + 20·log10(the volume the game plays it at, at its source, group volume 1.0).
Music plays at its mastered level (−17.6 … −19.0 LUFS). A sound heard for minutes should sit well under the music;
warnings must not. Script: `tools/audio/mix_review.py` (prints the table below from the files).

| Sound (how it repeats) | file LUFS | volume | as played | verdict |
|---|---|---|---|---|
| music (Safe Harbour / Tranquility / Hearth of Stars / Light Years) | −17.6 / −18.3 / −18.9 / −17.8 | 1.0 | same | reference |
| `oxygen_low` / `oxygen_critical` (warnings) | −21.7 / −18.1 | 1.0 | −21.7 / −18.1 | audible over everything below: keep |
| **`exosuit.jets`** (a 1.5 s take every 6 ticks: ~5 copies overlap, +7 dB) | −15.7 | 0.5 | −21.7 (≈ −14.7 stacked) | **over the music: now once a second at 0.45 (≈ −22.6)** |
| **rover, driver: `rover.motor` loop + `rover.wheels`** (whole drive) | −20.4 / −22.1 | 0.63 / 0.75 | −24.4 / −24.6, together −21.5 | **3.5 dB under the music for a whole drive: now 0.48 / 0.55 → together −24.1** |
| `rover.motor` for others (server one-shot every 2 s) | −20.4 | 0.6 | −24.8 | now 0.45 → −27.3 |
| **`drill.asteroid`** at an Asteroid Drill / Deep Drill (every 2 s, 2 s take: continuous) | −19.8 | 0.5 / 0.6 | −25.8 / −24.2 | **base machinery heard for hours: now 0.35 / 0.4 → −28.9 / −27.8** |
| `exosuit.drill` loop (while mining) | −19.8 | 0.7 | −22.9 | now 0.55 → −25.0 |
| `ship.thrust` in the cabin (launch only) / `engine_roar` (server, vetoed under a thrust loop) | −19.6 / −19.0 | 0.6 | −24.0 / −23.4 | short events: kept |
| `ship.engine_idle` in the cabin / outside | −24.3 | 0.27 / 0.45 | −35.7 / −31.2 | fine |
| `oxygen.generator` loop (up to three) | −25.0 | 0.6 | −29.4 (three at once ≈ −24.6) | fine |
| `machine_hum`, `rover.charge`, `charging`, `machine.extractor` (every 3–5 s) | −27.5 / −27.4 / −21.9 / −27.3 | 0.25–0.4 | −32 … −36 | fine |
| `submarine.motor` / `submarine.water` (full speed) | −23.3 / −24.2 | 0.7 | −26.4 / −27.3 | fine |
| `drive.interstellar` (Odyssey, whole crossing) | −28.9 | 0.6 | −33.3 | fine |
| Odyssey rooms: reactor / life support / hangar / bridge / corridor / quarters / hull bed | −25.2 / −28.3 / −28.9 / −30.0 / −29.9 / −34.8 / −31.6 | 0.85 / 0.7 / 0.7 / 0.65 / 0.55 / 0.7 / 0.45 | −26.6 / −31.4 / −32.0 / −33.7 / −35.1 / −37.9 / −38.5 | engineering is the loudest room on purpose (8 dB under the music); kept |
| beds: habitat / suit / Mars wind / Tempest / Infernum | −28.1 / −32.7 / −27.7 / −25.6 / −28.5 | 0.4–0.55 | −30.8 … −38.7 | fine |

Group defaults stay 1.0 (suit 0.8): the repetitive outliers were fixed where they are played, so every existing
settings file gets the new mix too (changing a default would only reach players who never opened the settings).
**Honest limit:** nobody can listen in this sandbox (no audio device). The numbers are loudness measurements of the files
and the code's playback volumes; distance attenuation, overlap of different sources and Minecraft's own sounds are not
modelled, and the mix still needs a person with headphones.
