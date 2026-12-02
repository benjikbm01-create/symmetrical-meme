# Stage 6D (part 1) — Galaxy: the Deep-Space Observatory and the galaxy map

Workstream **Galaxy**. ✅ = implemented and tested (how is said), 🛠 = planned / not done.

## What it adds
- ✅ **Deep-Space Observatory** — a machine that charts the routes to the stars beyond Halcyon through astronomical
  surveys (no luck, no circular progression).
- ✅ **Galaxy map** — an interactive map of the five stars, opened from the PDA ("Galaxy…") and from the observatory.
- ✅ Text, art, advancement, two hints, two PDA handbook chapters ("Deep-Space Observatory", "The galaxy").

## Ids (contract — never rename)
| Kind | Id |
|---|---|
| Block, item, block entity, menu | `starhaven:deep_space_observatory` |
| Advancement | `starhaven:new_star_charted` (parent `interstellar_route`) |
| Payloads | `starhaven:galaxy_request` (C→S, empty), `starhaven:galaxy_info` (S→C, NBT) |
| Research (taught) | `research_route_elysian`, `research_route_obsidian`, `research_route_nyx` (from `Travel.routeResearch(Star)`; Halcyon keeps `research_interstellar_route`) |
| Survey target ids (saved in the block entity) | `elysian`, `obsidian`, `nyx` |
| Hints | `deep_space_observatory`, `new_star_charted` |
| Handbook chapters | `deep_space_observatory`, `galaxy` (after `halcyon_survey`) |
| Fabricator recipe | `deep_space_observatory` (Spacecraft; research `research_deep_space_propulsion`, the one that unlocks the Interstellar Navigation Array): 6 Photonic Crystal, 4 Superconductor, 12 Titanium Ingot, 10 Circuit Board, 2 Energy Cell, 8 Glass |
| Textures | `block/deep_space_observatory_{front,front_on,side,top}`, `gui/galaxy_glow` |

Block entity NBT: `Items`, `Target`, `Surveys` {target → progress ticks}, `Calibrated` [ids], `Charted` [ids],
`StarhavenDataVersion` (4). New store, no saved meaning changed: no migration needed.

## The observatory
- **Where**: any orbit, or a Starhaven surface without air (Moon, Mercury, asteroid belt, Europa, Enceladus — `Planet`
  not breathable and `EnvironmentGenerator.windDensity` 0), with open sky above. Elsewhere its status says why
  (`wrong_place`, `no_sky`).
- **Power**: 120 E/t while surveying; conducts power (in `power_conductors`).
- **Survey**: pick a target; its calibration sample (two slots) is consumed **once, when that survey begins with power**;
  progress then advances only while the block entity ticks (loaded) and the grid can supply 120 E/t. No offline
  progress. Length × `capstone.time_percent`: 15 min (Elysian, Obsidian), 20 min (Nyx). Switching targets keeps each
  survey's progress and calibration.
- **Result**: everyone within 32 blocks plus their online crewmates learn the route (`Capstones.witnesses`, as the
  Interstellar Navigation Array); offline crewmates get it on login through the existing research pooling (ids start
  with `research_`). Anyone standing within 12 blocks of an observatory that has charted a target learns it later.
  Message, advancement and hint on learning.
- **Statuses**: `idle`, `working`, `no_power`, `wrong_place`, `no_sky`, `needs_sample`, `charted` — each a plain
  sentence in the screen and the status line.
- **Extensible target list** (`galaxy.SurveyTargets.register`): `SurveyTarget.Kind.ANOMALY` is reserved for the deep-space
  anomaly scans of 6H (none registered). At most 15 targets (the menu syncs flags as 15-bit masks).

## Discovery chain
| Star | Resolvable when the player knows | Calibration sample (consumed once) | Survey |
|---|---|---|---|
| Halcyon | unchanged from Stage 5: Deep-Space Relay → Interstellar Navigation Array | — | — |
| Elysian | the Halcyon route | 2 Aether Crystal (Aetheris) | 15 min |
| Obsidian | the Halcyon route | 2 Aether Crystal | 15 min |
| Nyx | the Elysian **or** Obsidian route | 2 Superconductor + 2 Photonic Crystal (Sun's system) | 20 min |

Nothing from the Stage 6 worlds is ever needed. "Resolvable" is checked for the player who picks the target (server
re-validates the menu button); an observatory that has charted a target can be re-selected by anyone.

## Galaxy map (`client.galaxy.GalaxyMapScreen`)
- Stars at their `Planets.Star` positions (ly), on a dark parallax starfield with soft nebulae; pan (drag, arrow keys),
  zoom (wheel, around the cursor), **Fit**, **Here**, **Done** (Esc returns to the PDA when opened from it).
- **Charted** (Sol, a known route, or a visited place there): glowing sprite in the star's colour, name, known worlds
  as small moons on an arc above it (cyan = visited). **Resolvable** (Halcyon always; others when an observatory can
  resolve them for you): dimmer, named. **Unknown**: faint point labelled "?", name hidden.
- Current star: pulsing orange ring, orange name (from the server when aboard a vessel). Distance rings every 25 ly.
- Dashed route lines from the current star to every charted star, labelled with the standard-drive crossing time
  (`Planets.interstellarTicks` × `travel.time_percent`) and base fuel (`Planets.interstellarFuel`) when there is room.
- Hover tooltip: name/status, distance, crossing, places count. Click: side panel (scrolls) with status, distance,
  crossing, known places (▶ where you are, ✓ visited), stations and the landing pads you may use around that star.
- Legend and scale bar. No dimension ids anywhere.
- **Data**: routes and `visited_<place>` come from the synced player attachment; stations, pads and "where am I" come
  from one `galaxy_request` → `galaxy_info` round trip. Pads are filtered with `Dock.allows` exactly like Travel's
  dock listing, and only around stars the player has charted.
- `Planets` gained two read-only accessors: `interstellarTicks(Star, Star)`, `interstellarFuel(Star, Star)` (same
  curves as the place versions; a GameTest checks they agree for Halcyon).

Distances / standard crossings / base fuel: Sol–Halcyon 40 ly, 20 min, 2,400 · Sol–Elysian 85 ly, 28 min, 3,497 ·
Sol–Obsidian 87 ly, 28 min, 3,542 · Sol–Nyx 113 ly, 32 min, 4,027 · Halcyon–Elysian 48 ly, 22 min, 2,631 ·
Halcyon–Obsidian 62 ly, 24 min, 2,978.

## Files
Common: `galaxy/{GalaxyContent, DeepSpaceObservatory, ObservatoryMenu, SurveyTarget, SurveyTargets, Galaxy, GalaxyNet}`;
one line each in `Starhaven`, `FabricatorRecipes` (after the navigation array), `Hints.ALL`; accessors in `Planets`.
Client: `client/galaxy/{GalaxyClient, GalaxyMapScreen, ObservatoryScreen}`; one line in `StarhavenClient`, the PDA
button in `PdaScreen`. Generators: `tools/art/generate_textures_stage6_galaxy.py` (contact sheet
`docs/art/contact_sheet_stage6_galaxy.png`), `tools/data/generate_stage6_galaxy_data.py` (blockstate, models, loot,
tags, advancement, lang merged in order, handbook chapters into `tools/data/handbook_en.json` and `handbook.json`).
Tests: `GalaxyGameTests`, `GalaxyShots` (run `runGalaxyshots`).

## Test results (2026-12-01)
- ✅ `./gradlew build --max-workers=2`: OK. `python3 tools/check/check_lang.py`: 0 missing keys.
- ✅ `runGametest`: **103/103** pass (97 before + 6 new):
  `observatoryNeedsSiteSkySampleAndPower`, `surveyPausesWithoutPower`, `chartTeachesNearbyPlayersAndTheirCrew`,
  `discoveryChainIsGated`, `sampleIsConsumedOnce`, `galaxyFiguresAndPadsAreHonest`. Honest note: GameTests run in the
  Overworld, which is never a valid site; the tests prove `wrong_place` there, then register their position in
  `DeepSpaceObservatory.TEST_SITES` to stand in for an orbit (with and without open sky). The real orbit path was
  exercised in the client run below.
- ✅ **Real client** (Xvfb, software rendering, 1280×720, copy of the self-test world in `build/galaxyshots`):
  `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runGalaxyshots` — 22 screenshots in
  `docs/screenshots/stage6_galaxy/`, all inspected. In Earth orbit (beside a station founded for the run) a real
  observatory, two charged battery banks and an Aether Crystal sample: the survey ran on the integrated server, only
  its 15 minutes were skipped (`setProgressForTest`), it charted Elysian, taught the route (log: `learned
  research_route_elysian`, client attachment updated), awarded "Further Than Halcyon" and printed the chat message.
  Shots: map at a fresh start (GUI 2, 3), unknown/Halcyon hover, after the Halcyon route, after charting Elysian
  (GUI 2, 3; hover; Elysian, Sol, Halcyon side panels; zoom), observatory block idle/surveying, observatory screen
  (pick, needs sample, locked tooltip, working; GUI 2, 3), PDA Galaxy button. Problems the screenshots found and fixed:
  "You are here" label colliding with Halcyon; legend overlapping stars after Fit; ring labels under the help line;
  observatory text overlapping its slots and truncated (screen widened to 276, shorter texts); PDA button on top of the
  audio settings button.
- ✅ **Production dedicated server**: the built `starhaven-0.6.0-stage6.jar` + Fabric API on a fresh world, `nogui`,
  port 25750: "Galaxy ready: Deep-Space Observatory, 3 survey targets", `Done (9.8 s)`, clean stop (common code loads
  without client classes). No client joined it.
- 🛠 Not tested: a real player clicking (the driver calls the same menu button / screen methods), a survey running its
  full 15–20 minutes, Nyx/Obsidian surveys in a client (GameTests cover them), several real players and crews in
  multiplayer, GUI scale 4, the jump itself to Elysian/Obsidian/Nyx (their worlds are other workstreams).

## Merge notes
- Shared files touched (small, append-only hunks): `Starhaven.java` (+1 line), `StarhavenClient.java` (+1),
  `PdaScreen.java` (Galaxy button at `left + W - 174`, left of the audio button), `FabricatorRecipes.java` (+1 recipe
  after the navigation array), `Hints.java` (+2 ids), `Planets.java` (+2 accessors, no existing line changed),
  `build.gradle` (+`galaxyshots` run), gametest `fabric.mod.json` (+2 entrypoints), `en_us.json`,
  `handbook_en.json`/`handbook.json`, `power_conductors.json`, `mineable/pickaxe.json`. Rerun
  `generate_stage6_galaxy_data.py` after other generators to restore any lost entries (idempotent).
- Text changed: `nav.starhaven.needs_route` now names both ways of charting a route.
- When the Elysian/Obsidian/Nyx workstreams append their places to `Planets.ALL`, the map lists them automatically
  (known places, visited ticks, moons arc), and their docks/stations appear once the star is charted.
- `release/*.jar` not committed (lead rebuilds).
