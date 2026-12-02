# Next steps

Stage 5 (0.5.0-stage5, The Frontier Update) is a playable development build: timed journeys, local flight, crews,
industry, capstones and the first other star (Halcyon).
Nothing below is in the game (🛠). Real test results and what was *not* tested are in `TESTING.md`.

## Needs a person playing (recommended first)
- Finite-oxygen balance from a fresh survival start: how long until a player has a generator, distributor and refill
  station; whether 5 minutes of suit air feels tense or punishing; generator rate (20 O₂/s) vs. room sizes.
- Multiplayer with several real people on a dedicated server (tested with two real production clients on one
  machine only, see `TESTING.md`): shared habitats and oxygen networks, two players in one rover, latency in the sub.
- The Selkie Submersible's feel on a real client (3-D drive along the view, rated depth, sonar messages).
- Every Stage 4 screen at GUI scales 1–4.
- Long sessions on each destination for performance with several players spread across many dimensions.

## Hotfix 0.5.1-stage5 — ✅ released (drop-in replacement for 0.5.0, no world changes)
- ✅ Landing in local flight no longer shakes the camera or puts the ship (and the view) in the wrong place on a
  multiplayer server: after manual flight the client's position base is re-synced at every hand-over; pressing L holds
  the ship still until the server takes over; manual touchdown collides with the ground and pads like the server's
  check. Root causes and the latency-proxy test matrix: `TESTING.md` (Hotfix 0.5.1).
- ✅ L lands even with vanilla's Advancements key also on L (flight keys win while seated in a spacecraft).
- ✅ The cockpit no longer says "sit in the pilot seat" to the pilot after a landing on a server whose entity ids passed
  32767 (the ship id was cut to 16 bits in the menu data).
- ✅ Journey sky (backported from Stage 6): during timed journeys the place left recedes and the destination approaches
  in the canopy and the Wayfarer's windows.
- ✅ Salvaged Components have uses (Fabricator, after scanning wreckage): 3 → 2 circuit boards, 2 → 3 iron ingots.
- ✅ Kestrel cabin: bigger two-seat hull, the passenger sits in a generated seat (branch `fix/kestrel-cabin`, merged).
- 🛠 Still worth a real multiplayer session: landing several ships on neighbouring pads at once, with real players.

## Reported for Stage 5 — ✅ fixed in 0.5.0
- Shipyard Console: every upgrade has its text; the module list scrolls (▲▼, "1–6 / 10"); shortened rows show the full
  name and effect on hover. Real-client screenshots at GUI scale 2 and 3: `docs/screenshots/stage5/s5_shipyard_*`.
- Navigation: hover labels and the selected name stay inside the map, the legend wraps, shortened lines and long route
  problems show in tooltips, Jupiter/Saturn explain "gas giant: land on its moons", empty orbits say how to found a
  station (and that a Wayfarer cannot). Screenshots `s5_nav_*`.
- Docking ports: a ship landed beside the pad is named with its distance, and **Bring it onto the pad** hops it on (5
  fuel); local flight (G, then L near a pad) does the same by hand.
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
  the stop.

## Known limits of Stage 4 (documented in PROGRESS.md)
- Europa and the outer moons get little sunlight: bases there run on fuel cells (methane from Titan) — intended,
  but a dedicated outer-system power source may be wanted.
- Asteroids are roughly spherical; liquid methane is a still block (wading, no currents).
- The Venus surface is reachable only with Pressure Hull + Heat Shield; there is no floating cloud city.

## 4G — deferred (🛠, only when asked)
Uranus, Neptune, Triton (nitrogen geysers) and Pluto (nitrogen-ice plains). Deferred because quality comes first: each
needs its own terrain, hazard, resource, site, sky and a reason to go there.

## Stage 4.5 / 4.6 (🛠, do not start without the user)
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
- Local flight feel (mouse steering with the deadzone, speed, fuel burn) and auto-landing on pads.
- Capstone lengths (10 + 20 minutes of steady power) and the fuel for the Halcyon round trip.
- Every Stage 5 screen at GUI scales 1–4 with full inventories.
