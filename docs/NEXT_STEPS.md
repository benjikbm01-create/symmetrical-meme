# Next steps

Stage 6 (0.6.0-stage6, The Deep Space Update) is a playable development build: the Odyssey, the galaxy map and the
Deep-Space Observatory, Fusion and Fold drives, the Elysian, Obsidian and Nyx systems, deep space, fusion power, hubs
and science projects. **Stage 7 is not started** and begins only when the user asks.
Nothing marked 🛠 below is in the game. Real test results and what was *not* tested are in `TESTING.md`.

## Stage 6 — remaining work and gaps (🛠)
- **Several real people together**: two real production clients on one machine boarded one Odyssey, walked during a
  journey and reconnected (`TESTING.md`, Stage 6 release), but no session with several people on separate machines,
  real latency, a shared shuttle expedition or roles handed out by a captain on a real client.
- **A shuttle flown and landed by hand inside a real Odyssey hangar on a server with latency** (code-reviewed and
  GameTested; the assisted docking was run by the self-test harness and a real client watched a Kestrel lift off).
- **A whole interstellar Odyssey journey at 100 % travel time** (the real-client shots set the crossing's progress; the
  self-tests run journeys at 20 %).
- **Audio has never been heard** (no sound device in the sandbox): Stage 6 effects, the ten new tracks, the Odyssey's
  room acoustics.
- **Shaders**: the 17 Stage 6 profiles are tuned by eye on software rendering only; no macOS, Windows or real GPU run.
  Distant Horizons LODs of the Stage 6 worlds were not generated in a client.
- **Balance never felt by a player**: Odyssey component costs and build time (20 min), reactor fuel use, Fold Drive
  charges, fusion pellet energy, Lightning Harvester yield, deep-space survey lengths (10–20 min), project lengths.
- **Planetary purposes still weak** (`PLANETARY_PURPOSES.md`, ⚠): the generic staging orbits (lunar, Mars, Halcyon,
  Elysian, Obsidian, Nyx orbits) mostly matter as hub sites; Jupiter orbit.
- **`research_singularity_physics`** gates two upgrade variants only; a late drive built on it is not designed.
- **Many-player performance**: measured with two clients and up to four loaded dimensions only.
- GUI scales 1 and 4 for the Stage 6 screens (Odyssey panels, observatory, galaxy map, engine page, project console).

## Needs a person playing (recommended first, Stage 6)
- Build an Odyssey from scratch in survival with friends: is the co-operative delivery fun, is the cost fair?
- Live aboard for a long crossing: does the departure check, the life-support readout and the deck map make sense
  without reading the guide? Do people get lost aboard?
- Each new world for an evening: Zephyria's drops, Tempest's storms, Infernum's radiant heat, Glacius' deep cold,
  Noctis' darkness and its light-shy animals, Umbra's gravity wells. Are the hazards fair and readable?
- The observatory survey chain and the deep-space places: do the logs and the next survey's hint lead people on?
- The journey sky from the Odyssey's lounge on a real GPU; the music director's choices per world.


## From hotfix 0.5.1 — ✅ also on Stage 6
- ✅ Local-flight landing (L or by hand) no longer shakes the camera or misplaces the ship on multiplayer servers;
  L lands with default controls; the cockpit no longer says "sit in the pilot seat" to its pilot (`TESTING.md`).
- 🛠 Fly and land a shuttle inside a real Odyssey hangar on a server with latency (code-reviewed only).

## Needs a person playing (Stage 4)
- Finite-oxygen balance from a fresh survival start: how long until a player has a generator, distributor and refill
  station; whether 5 minutes of suit air feels tense or punishing; generator rate (20 O₂/s) vs. room sizes.
- Multiplayer with several real people on a dedicated server (tested with two real production clients on one
  machine only, see `TESTING.md`): shared habitats and oxygen networks, two players in one rover, latency in the sub.
- The Selkie Submersible's feel on a real client (3-D drive along the view, rated depth, sonar messages).
- Every Stage 4 screen at GUI scales 1–4.
- Long sessions on each destination for performance with several players spread across many dimensions.

## Reported for Stage 5 — ✅ fixed in 0.5.0
- Shipyard Console: every upgrade has its text; the module list scrolls (▲▼, "1–6 / 10"); shortened rows show the full
  name and effect on hover. Real-client screenshots at GUI scale 2 and 3: `docs/screenshots/stage5/s5_shipyard_*`.
- Navigation: hover labels and the selected name stay inside the map, the legend wraps, shortened lines and long route
  problems show in tooltips, Jupiter/Saturn explain "gas giant: land on its moons", empty orbits say how to found a
  station (and that a Wayfarer cannot). Screenshots `s5_nav_*`.
- Docking ports: a ship landed beside the pad is named with its distance, and **Bring it onto the pad** hops it on (5
  fuel); ground maneuvering (G, Stage 7K) does the same by hand.
- Selkie: ±12° steering deadzone with a smooth gradient to full turn rate at 75°; pitch deadzone ±8°; holds depth with
  power (piloted or parked), floats up slowly with an empty battery. GameTests cover both.
- Screen audit: `tools/check/check_lang.py` checks every literal and enum-built translation key (0 missing); lists
  scroll; shortened text has tooltips. Remaining: GUI scale 1 and 4 screenshots (720p allows 1–3; scale 1 not taken).

## Open issue
- **Dev self-test shutdown spin after phase 6.** In about 1 of 4 runs the development server never finishes
  "Saving worlds" after `runSelftest6` / `runSelftestMigr`: the server thread loops in vanilla's
  `ChunkMap.processUnloads`, and the harness watchdog kills it. Never seen on the production server (8 of 8 stops
  saved) or after other phases. Next: log the pending chunk holders and their save futures during the spin (the
  diagnostic in `WorldSelfTest.finish` logs pending unloads after 15 s), and try the fake player dismounting before
  the stop. **6J release round: not seen** — 15 dev-server stops (phases 1–8b, the second phase 8, the migration runs)
  all saved within 1–8 s.

## Known limits of Stage 4 (documented in PROGRESS.md)
- Europa and the outer moons get little sunlight: bases there run on fuel cells (methane from Titan) — intended,
  but a dedicated outer-system power source may be wanted.
- Asteroids are roughly spherical; liquid methane is a still block (wading, no currents).
- The Venus surface is reachable only with Pressure Hull + Heat Shield; there is no floating cloud city.

## 4G — deferred (🛠, only when asked)
Uranus, Neptune, Triton (nitrogen geysers) and Pluto (nitrogen-ice plains). Deferred because quality comes first: each
needs its own terrain, hazard, resource, site, sky and a reason to go there.

## Stage 4.5 / 4.6 — ✅ done in Stage 5 (audio) and as Starhaven Shaders (see AUDIO.md, SHADERS.md); notes kept
- 4.5 audio: positional ambience per biome, vacuum muffling, music transitions. Prepared: every destination already has
  its music event and ambient loop ids (`STAGE4_CONTENT.md`), so a sound pass replaces files without code changes.
- 4.6 shaders: Iris shader-pack compatibility for the custom skies and fog. Prepared: sky and fog are data-driven
  (profiles, `FogRendererMixin` values) and everything already looks right without shaders.


## Stage 5 — not done / remaining work (🛠)
- **Ship hangars** (a pressurised hangar a ship can fly into) and an **expedition cruiser** (DECISIONS 51).
- **Species and plant counts below the brief's target**: 5 Europa species (+ the Halcyon wildlife workstream, see
  `CREATURES.md`) and 19 Halcyon plants, against a target of 25–35 species / 40–60 plants. Quality first.
- **Halcyon wildlife**, if not merged in this release (see PROGRESS).
- **Shaders**: Overworld clouds do not render with the pack; a pale band on the Overworld horizon; Venus is hazier with
  the pack; never run on macOS, Windows or a real GPU (`docs/SHADERS.md`).
- **Audio** has never been heard by a person (no sound device in the sandbox): mix, loudness and the OpenAL low-pass.
- **Creature sounds**: species use the generic creature kit events or vanilla fallbacks; bespoke calls per species.
- Viridia/Neridia/Aetheris/Vulkar music borrows Stage 5 tracks per world; no per-biome music.
- Europa: stars show beyond the loaded terrain when you look up through the ocean (Stage 4 sky).
- Multiplayer with several real people: crews, passengers in a Condor, pad access — tested by code paths and GameTests
  with mock players, not by people.

## Needs a person playing (Stage 5)
- Journey lengths at 100 % (`travel.time_percent`): do 3 min to Mars and 20 min to Halcyon feel right?
- Stage 7K: ground maneuvering feel (speed 2.2 m/s, turn rate, hover height), countdown length (5 s) and launch camera shake.
- Capstone lengths (10 + 20 minutes of steady power) and the fuel for the Halcyon round trip.
- Every Stage 5 screen at GUI scales 1–4 with full inventories.
