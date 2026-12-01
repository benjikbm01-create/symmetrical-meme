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

## To fix in Stage 5 (reported by the user)
- **Shipyard Console, "Docked ship" tab** (`client/screen/ShipyardScreen.java`), seen in a real client with a
  Wayfarer:
  - **Missing text:** the Stage 4 upgrades show raw keys (`upgrade.starhaven…`) instead of their names. Thermal
    Shielding, Radiation Shielding, Pressure Hull and Deep-Space Drive have no lang entries for the effect line.
  - **Overflow:** the "Upgrade modules you carry" list draws one 20 px row per upgrade with no scrolling; with all
    ten upgrades it runs past the panel and under the Overhaul button.
  - **Truncated text:** effects are cut off ("Halves hull wear on…", "Journeys use 20…") with no tooltip to read them.
- **Navigation, solar-system map** (`client/screen/NavigationScreen.java`), seen in a Wayfarer at Mars:
  - **Overlap:**
    - the hovered label ("Saturn Orbit") runs over the map's edge into the detail panel;
    - the legend's "route open" and "needs…" entries run into each other.
  - **Overflow and cut-off:**
    - the detail line "Vacuum: wear a spacesuit · gravity 0.00 g" spills past the panel's right edge;
    - the ship status line is cut off ("h:..") with no tooltip.
  - **Unclear rules:**
    - The Wayfarer cannot found stations (only a shuttle with a Station Kit can). The panel says so, but the map
      gives no hint before you click, and it should name the alternative: "fly a Kestrel with a Station Kit
      first".
    - Clicking Jupiter or Saturn should say "Gas giant: no surface; land on its moons (Europa / Titan,
      Enceladus)".
- **Docking ports on planets:**
  - A port only sees a ship standing on its own pad. A ship that landed beside it gets no feedback, and there is
    no way to move it onto the pad.
  - The port should say "a ship is nearby but not on this pad: fly to this dock from Navigation".
  - Consider letting a landed ship move onto a nearby free pad.
- **Selkie Submersible steering** (`vehicle/SubmersibleEntity.drive`), user feedback from a real client:
  - Today the sub turns towards the view at a fixed 4° a tick as soon as the view differs at all
    (`Mth.approachDegrees(getYRot(), pilot.getYRot(), 4f)`), so it turns too easily.
  - Wanted:
    - a **deadzone**: no turning while the view is within a few degrees of the nose (about ±10–15°);
    - a **gradient** beyond it: the further you look left or right, the faster it turns, e.g. turn rate rising
      from 0 at the deadzone edge to the maximum at about 60–90° off the nose.
  - Check the pitch (up/down thrust along the view) and the rover/exosuit for the same behaviour.
- **Selkie buoyancy:**
  - **Now:** a constant `vy -= 0.002` with drag 0.86 makes the sub sink at about 0.3 blocks/s whenever nothing
    pushes it, piloted or parked. A parked sub with the Pressure Hull drifts to the sea floor; without it, it bobs
    at the rated depth.
  - **Wanted:**
    - **Piloted, no input:** hold depth exactly (true neutral buoyancy).
    - **Parked with power:** hold depth.
    - **Parked with an empty battery:** slowly float up to the surface (under the ice: up to the ice), so a sub is
      never lost on the bottom.
    - Keep the rated-depth floor working.
  - Test: a parked sub at mid-depth is still at the same y after a few minutes; one with an empty battery has risen.
- **Same audit for every screen:**
  - every translation key used in code must exist in `en_us.json` (an automated check, e.g. a GameTest);
  - no list may grow past its panel (scroll or paginate);
  - every shortened text gets a tooltip;
  - screenshots of each screen at GUI scales 1–4 with full inventories, as proof.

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
