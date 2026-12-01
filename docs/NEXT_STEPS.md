# Next steps

Stage 4 (0.4.0-stage4, the solar system) is a playable development build: finite oxygen and eight new destinations.
Nothing below is in the game (🛠). Real test results and what was *not* tested are in `TESTING.md`.

## Needs a person playing (recommended first)
- Finite-oxygen balance from a fresh survival start: how long until a player has a generator, distributor and refill
  station; whether 5 minutes of suit air feels tense or punishing; generator rate (20 O₂/s) vs. room sizes.
- Multiplayer with several real people on a dedicated server (tested with two real production clients on one
  machine only, see `TESTING.md`): shared habitats and oxygen networks, two players in one rover, latency in the sub.
- The Selkie Submersible's feel on a real client (3-D drive along the view, rated depth, sonar messages).
- Every Stage 4 screen at GUI scales 1–4.
- Long sessions on each destination for performance with several players spread across many dimensions.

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
