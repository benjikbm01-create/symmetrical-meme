# Testing

## Batch b03 integration (oxygen machines) and the r2 revisions of b01/b02 (2026-12-07; this sandbox, 4 cores shared, no GPU: Mesa llvmpipe under Xvfb, no sound)
- **Release JAR rebuilt after the merge** (2026-12-07): started on the production dedicated server (`build/prodserver7`, Fabric API 0.116.18, `nogui`): ready in 3.3 s, no Starhaven error, clean `stop`.
The Oxygen Storage Tank, Large Oxygen Storage Tank, Oxygen Distributor and Oxygen Refill Station now use the delivered
Blockbench models (`python3 tools/assets/integrate_batch.py b03_oxygen incoming/b03_oxygen --install`). The r2 models of
the Battery Bank, Fusion Reactor, Wind Turbine (`b01_pilot_machines`) and the Fuel Cell Generator and Battery
(`b02_power_storage`) replace r1 as the current sources (r1 kept beside them in `art_src/<id>/`); the Fabricator r2 was
notes only (head centre x 4.5–11.5, now in `FabricatorBlock.headX`).
- **Validation** (`validate_delivery.py` on each folder): `b03_oxygen` PASS, 15 files, **0 errors**, 32 warnings (texel
  density of the clamp shoulders and sight strips; both tanks over the recommended 64 cubes: 84 and 89).
  `b01_pilot_machines_r2` PASS, 13 files, 0 errors, 7 warnings (no more faceless-cube warning).
  `b02_power_storage_r2` PASS, 6 files, 0 errors, 1 warning (Fuel Cell 68 cubes).
- **Overlap scan / z-fighting** (new `tools/assets/face_overlaps.py`, run by `integrate_batch.py` on every model before
  import): the Battery r2 and Fuel Cell r2 have **0** overlaps, so the b02 workaround table `B02_TIDY` is removed. Fixed
  on import by growing the smaller face 0.05 px out: oxygen tank 2, large tank 2, distributor 11, refill station 2,
  Battery Bank r2 15, Fusion Reactor r2 62, Wind Turbine r2 9, Oxygen Generator 3, Fabricator 1. A re-scan of every
  installed model finds 0 (Fabricator with its parked/moving gantry marked exclusive). The `split_rotor` step stays: the
  renderer still draws the hub once and the blade three times. Requests to carry the fixes into the sources:
  `docs/assets/batches/notes/b03_revisions.md`.
- **Tool tests** `python3 tools/assets/test_assets.py`: **45 tests OK** (new `FaceOverlaps`: a planted overlap found and
  fixed, lit/unlit never compared, parked vs moving part made exclusive, the inner face between two cells dropped).
  `check_lang.py`: 0 missing keys. `build_manifest.py`, `texture_assets.py --check` (804 PNGs, 409 covered, 0 errors),
  `master_list.py --check`: up to date.
- **GameTests** `./gradlew build runGametest --max-workers=2`: build OK, **306/306 passed** (304 + 2 new);
  `check_occlusion.py`: 1263 occluding states of 291 blocks, 0 open sides (the four b03 blocks are `noOcclusion` now).
  New: `syncgametests.refillStationSendsTheRefillMoment` (no event on an empty network; a real refill sends the block
  event within 2 ticks with a positive amount; a full suit sends none) and `storageTankLevelFollowsItsOxygen` (level
  0 → 1 → 2 → 4 → 0 as the tank fills and empties). `MachineModelGameTests` checks shape data, no full cube and
  `!canOcclude` for all four, and the rotated distributor shape; `shapedPowerBlocksStillSealWalls` now also covers the
  four oxygen blocks, which seal room walls through `#starhaven:airtight` (`generate_stage7_habitat_data.py`).
- **Generator protection**: running `generate_textures_stage4.py` and `generate_stage4_data.py` skipped all 8 writes to
  the new blockstates and item models (the data generator still rewrites `lang/en_us.json` and `finite_oxygen.json` the
  old Stage 4 way, as before this batch; reverted, later generators own them).
- **Real client** (`runMachinePilotShots`, dev client 1280 × 720, a fresh copy of the `clientrun/selftest` world per run):
  b03 with `-PpilotMachines=oxygen_storage_tank,large_oxygen_storage_tank,oxygen_distributor,oxygen_refill_station`
  (66 shots), b01 default (72), b02 `-PpilotMachines=battery,fuel_cell_generator` (36); the six Fabricator bed shots
  were retaken with `-PpilotOnly=fabricator_day_on_bed` after two fixes to that scene (the first camera looked at the
  solid roof, the second was blocked by the display; and the craft ran out before the last frames). **174 shots** in
  `docs/screenshots/b03_integration/` (+ `contact_sheet.jpg`; the b01/b02 overview and inventory shots carry a
  `_b01`/`_b02` suffix). Client logs: 0 model-load errors. Logged state at the shots: tanks `level=024`, rows
  `0123401234`; distributor off `NOT_IN_HABITAT lit=false`, running `STABLE lit=true room=SEALED`; refill stations
  `lit=false/true/true`, each refill `+300 O₂ … Network left: 15,700 O₂` (a FakePlayer through the real
  `OxygenRefillStationBlockEntity.refill`).
  - Tanks: 0–4 lit sight segments at 6 blocks and close (`tanks_levels_*`); half full on the deck, full in the dark room.
  - Distributor: the fan turns behind the grille while lit (`_day_on_fan` pair: 40,813 px differ) and stands still
    when idle (`_day_off_fan` pair: 0 px); status lamps lit in the dark room.
  - Refill station: the reel caught mid-turn (`_day_refill_reel` pair 7,624 px, `_dark_refill_reel` 6,765 px) and the
    screen flash fading (`_refill_screen` pairs about 34,300 px); still and plain otherwise.
  - Battery Bank r2: all four pulses on the straps (`battery_bank_dark_top` pair 5,900 px). Reactor r2 (`_day_on_top`
    pair 1,984 px) and Turbine r2 (`_day_on_rotor` pair 34,539 px; the idle rotor does not move — the 5,932 px of its
    pair are the running turbine behind it) look as before. Fabricator: the head crosses the whole bed under the
    display (`fabricator_day_on_bed_0` … `_5_later`, 13,528–17,676 px from frame 0).
  - Fuel Cell r2: the cell stack shows through the 2 × 2 plug side (`_day_on_window`), the lit display glows teal in the
    dark room (`_dark_front`), the fan pair 4,149 px (idle 0). Battery r2: the gauge fills left → right
    (`battery_gauges_close`); strap pulse pair 1,147 px.
  - Unload/reload: `overview_day_reloaded` matches `overview_day` by eye in every run.
- **Not tested**: a real GPU; Sodium/Iris and the shader pack with these models (`prodClientCompat` not run); a
  dedicated server with the production JAR (common code changed: `noOcclusion` and shapes on the four blocks, a shape
  lookup in `OxygenStorageBlock`, client-only never-saved fan fields on `OxygenDistributorBlockEntity`; the refill
  event already existed); multiplayer; facings other than north in screenshots (GameTests check rotated shapes); the
  self-test chain; a migration check (no saved data changed; block ids and properties unchanged).

## Batch b02 integration: Fuel Cell Generator and Battery from the external artist (2026-12-06; this sandbox, 4 cores shared, no GPU: Mesa llvmpipe under Xvfb, no sound)
Both machines now use the delivered Blockbench models (`art_src/<id>/`, installed by
`python3 tools/assets/integrate_batch.py b02_power_storage --install`; `integrate_b01.py` is now a shim over the same
script).
- **Validation** (`validate_delivery.py incoming/b02_power_storage`, nested delivery read as is): PASS, 6 files,
  **0 errors**, 1 warning (the Fuel Cell has 68 cubes, over the recommended 64, under the hard limit).
- **Tool tests** `python3 tools/assets/test_assets.py`: **42 tests OK**. `check_lang.py`: 0 missing keys.
  `build_manifest.py`, `texture_assets.py` (800 PNGs, 405 covered, 0 errors), `master_list.py`: up to date.
- **b01 still reproducible**: re-staging `b01_pilot_machines` through `integrate_batch.py` gave byte-identical models,
  textures and blockstates (`cmp`); `MachineShapeData.java` differs only in its header comment.
- **GameTests** `./gradlew build runGametest --max-workers=2`: build OK, **303/303 passed**; `check_occlusion.py`: 1281 occluding states of 294 blocks, 0 open sides. `MachineModelGameTests.shapedMachinesHaveShapesPerFacing`
  now also covers both machines (shape data present, not a full cube, north and east shapes differ). No new sync was
  needed: the Battery's `flow` was already synced in 7J (`syncgametests.batteryFlowReachesClients` uses the Battery),
  and the Fuel Cell's fan reads the `lit` block state.
- **Generator protection**: running `tools/art/generate_textures.py` and `generate_textures_stage3.py` skipped the
  writes to the externally owned files (2 skipped for `fuel_cell_generator`); no tracked file changed.
- **Found and fixed on import (z-fighting)**: the first client run showed the Battery's right terminal cap striping
  orange and black. A coplanar-overlap scan of both models found 9 overlaps; `B02_TIDY` in `integrate_batch.py` removes
  them (texels kept): a mis-mirrored cheek and latch moved 0.5 px, terminal caps, fuel line upright and elbow and the
  vent rails clipped where buried, two fan blades lowered 0.05 px. The scan reports 0 afterwards, and the second client
  run shows no flicker. Revision request §3.
- **Real client** (`runMachinePilotShots -PpilotMachines=battery,fuel_cell_generator`, dev client 1280 × 720, GUI
  hidden, a fresh copy of the `clientrun/selftest` world): **36 shots** in `docs/screenshots/b02_integration/`
  (+ `contact_sheet.jpg`). Each machine off and running by day (front, left, back, side, top), at 6 blocks, and in the
  sealed dark room; each animation has a pair shot a moment apart. Logged state at each shot:
  `battery flow=1 charge=2` (deck Battery charging from a solar panel), `battery flow=-1` (dark-room Battery powering
  an Oxygen Generator), `gauges=01234`, `fuelcell lit=true canisters=15→14` (burning, feeding a Battery), `lit=false`
  for the idle one. Client log: 0 model-load errors, `render hints on (Fabric Rendering API)`.
  - Fuel Cell: the fan turns under the louvres (`_day_on_vent` pair: 5,043 px differ); the idle fan stands still
    (`_day_off_vent` pair: 0 px). The cell stack is seen through the front window. The side plate hides most of the
    side window (`_day_on_window`, revision §1); the lit display is darker than the idle one (`_dark_front`, §2).
  - Battery: the pulse runs along the copper strap (`_day_on_strap` pair: 1,137 px; dark room pair 1,227 px, glowing);
    idle Batteries draw nothing. The five gauge Batteries show 0–4 segments and the lamp turns red → green
    (`_gauges_close`, `_gauges_6_blocks`).
  - Unload/reload: away 4000 blocks for 10 s, then back: `overview_day_reloaded` matches `overview_day` by eye (the
    pixel difference is the clouds).
  - Items: both 3D item models render in the inventory (`items_inventory`).
- **Airtight walls kept** (fixed after the merge): the Battery no longer has a full collision shape, which would have made a
  Battery built into a hand-built room wall leak in an existing base. The Battery, Battery Bank and Fuel Cell Generator are
  now in `#starhaven:airtight` (`generate_stage7_habitat_data.py`), so they seal exactly as before; new GameTest
  `shapedPowerBlocksStillSealWalls`. After the fix: `./gradlew build runGametest` **304/304**. The same run also fixed a
  stale pre-radiation-removal sentence in that generator (its output already had the right text).
- **Not tested**: a real GPU; Sodium/Iris and the shader pack with these models (`prodClientCompat` not run); a
  dedicated server with the production JAR (common code changed only by client-only, never-saved fan fields on
  `FuelCellBlockEntity` and `noOcclusion()` on two blocks); multiplayer; facings other than north in screenshots
  (`MachineModelGameTests` checks the rotated shapes); the self-test chain.

## Batch b01 integration: the five pilot machines from the external artist (2026-12-06; this sandbox, 4 cores shared, no GPU: Mesa llvmpipe under Xvfb, no sound)
The Battery Bank, Oxygen Generator, Fusion Reactor (2 × 2 × 2), Wind Turbine (1 × 3 × 1) and Fabricator now use the
delivered Blockbench models (`art_src/<id>/`, installed by `python3 tools/assets/integrate_b01.py --install`).
- **Validation** (`validate_delivery.py incoming/b01_pilot_machines`): PASS, 21 files, **0 errors**, 45 warnings. Before
  this round the multi-blocks failed (cubes outside one block, budget counted over the whole machine). They now pass
  after per-cell slicing. Cubes per cell: reactor c0–c7 = 27/28/25/26/16/16/16/16 (+ the controller's lit/unlit
  column), turbine c0–c2 = 19/20/23. No geometry was reduced. Warnings: texel density of the animated strips
  (intended), cube counts over the recommended 64 (battery 67, oxygen 76, under the hard limit), UV island reuse,
  and two reactor cubes with no textured face.
- **Tool tests** `python3 tools/assets/test_assets.py`: **42 tests OK**. New: `Cells` (clip keeps texels incl. face
  rotation, rotated cube kept whole, 2×2×2 corner cell, per-cell import + compact + item + recentred rotor + collision
  per cell, the validator's per-cell count, a faceless cube left out). `check_lang.py`: 0 missing keys.
  `texture_assets.py --check`, `build_manifest.py`, `master_list.py`: up to date, 0 errors.
- **GameTests** `./gradlew build runGametest --max-workers=2`: build OK. **303/303 passed** on the final tree. An earlier
  run the same day had 1 failure, `syncgametests.batteryFlowReachesClients` ("discharging: 0"). That code is unchanged
  by this work, and the test passed on the next two runs, so it looks timing-dependent (it samples the 20-tick flow
  window with a 1-tick margin). It is not investigated further here.
- **Release JAR rebuilt after the merge** (`release/starhaven-0.7.0-stage7.jar`, 88,003,444 bytes, sha256 `b4f54649…3873`): started on the production dedicated server (`build/prodserver7`, Fabric Loader 0.16.14 + Fabric API 0.116.18, `nogui`) on the existing release-test world: ready in 3.1 s, no Starhaven error (only the usual vanilla "No data fixer registered" lines for modded entities and the offline key fetch), clean `stop`. Not re-run: `prodClientCompat` (Sodium/Iris), a real GPU, multiplayer.
- **Generator protection**: running `tools/art/generate_machine_models.py` skipped 160 writes to the externally owned
  files. Every installed model, texture and `MachineShapeData.java` was byte-identical afterwards.
- **Found in game and fixed**: the first client run logged `Expected between 1 and 6 unique faces, got 0` for
  `fusion_reactor/body_c0`, `body_c1`, `compact_body` and `item`. Two delivered cubes have no textured face, and vanilla
  rejects the whole model (the reactor drew as a missing model). Fix: the importer leaves such cubes out (with a note),
  the validator warns about them, and the JSON model check flags elements without faces. All 1381 Starhaven models pass
  the check. Revision request §1.
- **Real client** (`runMachinePilotShots`, dev client 1280 × 720, GUI hidden; a fresh copy of the `clientrun/selftest`
  world): **66 shots** in `docs/screenshots/b01_integration/` (+ `contact_sheet.jpg`). For each machine: off and
  running by day (front, left, back, side, top), at 6–7 blocks, and in the sealed dark room. Every animation also has a
  pair shot a moment apart. The harness logged the driving state each shot:
  `bank flow=1` (deck bank charging from a solar panel), `bank flow=-1` (dark-room bank powering an Oxygen Generator),
  `o2gen RUNNING lit=true`, `reactor lit=true load=8`. Client log: 0 model-load errors after the fix,
  `render hints on (Fabric Rendering API)`.
  - Battery Bank: the pulses move along the outer straps (pair diff ~1.2k px by day; they glow in the dark room). The
    two middle pulses run under the delivered top gland, so they are hidden (revision §3). Idle banks draw nothing.
  - Oxygen Generator: the fan turns, and the gas bubbles move in the sight glass (pair `_day_on_tube`). The
    electrolysis strip animates. When idle, the fan is drawn standing still.
  - Fusion Reactor: the confinement rings turn (pair diff) and their field markers show only while it runs. The
    additive core sheath pulses. All 8 cells line up (no seams visible at the cell borders by day).
  - Wind Turbine: the rotor turns about (8, 41, 1). The sheltered "off" turbine is identical across its pair, while the
    running one differs. The compact (old-save) forms of the turbine and the reactor render.
  - Fabricator: while it works, the gantry runs and the print stack grows (3 layers seen through the front glass).
    When idle, the parked gantry is baked and the bed is empty. The solid roof hides the print from above (optional
    note in the revision file).
  - Unload/reload: away 4000 blocks for 10 s (beyond view and simulation distance), then back: `overview_day_reloaded`
    matches `overview_day` (idle parts in place, running parts resume).
  - Items: the five 3D item models render in the inventory (`items_inventory`).
- **Not tested**: a real GPU; Sodium/Iris and the shader pack with these models (`prodClientCompat` was not run in this
  round); a dedicated server with the production JAR (no common code changed except client-only, never-saved fields
  on three block entities and the Fabricator's head path); multiplayer with two clients; facings other than north in
  screenshots (`MachineModelGameTests` checks the rotated shapes).

## Merged Stage 7 tree (7I + 7J bug list + radiation removed) — 2026-12-06, this sandbox (4 cores, no GPU)
All on the merged tree `claude/bold-maxwell-qebtye` (JAR `release/starhaven-0.7.0-stage7.jar`, rebuilt after each merge).

- **GameTests** (`./gradlew build runGametest --max-workers=3`): **303/303 passed** (287 + 5 bug list + 7 from 7I + 4 from
  radiation removal). `check_lang.py` 0 missing; `tools/assets/test_assets.py` OK; `check_ids.py` OK against the 0.5.1,
  0.6.0 and 0.7.0 JARs (no id removed).
- **Self-test chain on fresh worlds** (dev dedicated servers; `build/selftest`, `build/selftest7`, `build/selftest8`
  deleted first; test config: travel 20 %, Odyssey build 30 s): every phase **0 FAIL** —

  | Phase | PASS lines | Time |
  |---|---|---|
  | `runSelftest1` | 41 | 295 s |
  | `runSelftest2` | 8 | 21 s |
  | `runSelftest3` | 44 | 403 s |
  | `runSelftest4` | 8 | 22 s |
  | `runSelftest5` | 44 | 380 s |
  | `runSelftest6` | 5 | 22 s |
  | `runSelftest7` (grand tour) | 105 | 1165 s |
  | `runSelftest8` (Odyssey, two players) | 40 | 253 s |
  | `runSelftest8b` (after restart) | 4 | 37 s |

- **Bugs the chain found and fixed on the way** (earlier runs today):
  - **Shuttle re-seat after landing (real gameplay bug).** An arriving or repositioned shuttle is a copy made through its
    save data, and loading save data armed the 30 s "seat the crew again after a restart" timer. So anyone who stepped
    out within 30 s of a landing was pulled back into the seat once, from up to 128 blocks away. It made phase 7's
    Mercury, Venus, Jupiter and Enceladus checks fail (the pilot was back in the cabin). Fixed: `SkylarkEntity.notReloaded()`
    after `restoreFrom`.
  - **Scanner:** scanning a landform's rock now also records the mineral (phase 1 "ilmenite + ice discovered").
  - **Phase 3 check out of date:** since the 7K countdown the station kit leaves the hold at lift-off, not when launch is
    pressed; the check now waits for lift-off. (Phases 4–6 had failed only in cascade.)
  - **Harness setup mistake (not a game fault):** a fresh `build/selftest8` without `odyssey.build_seconds=30` waited the
    real 20-minute build and its players ran out of air.
- **`runDeepSpaceCheck`** (fresh world, port 25800): **56 PASS, 0 FAIL**, every site generated and matched with its plan,
  187.8 s (the leaking core is now the harmless Cracked Reactor Core; the station layout is unchanged).
- **Migration on copies of real Stage 5 (0.5.0, data 4) worlds** (`runSelftestMigr -PmigrPhase=migr6`, dev dedicated
  server, `build/selftest-migr`; `MigrationCheck` now expects the running release, not 0.6.0, and has a radiation step):
  - **A: end of phases 1–6**, with old radiation gear *written into the pilot's save offline first* (nbtlib: Radiation
    Shielding module in the chestplate's `starhaven:suit_modules`, a ship upgrade, 2 linings, a Radiation Ward potion,
    4 tipped arrows, a saved dose of 250 and an active Radiation Ward effect — the copy never had any, so this part is
    synthetic). **8/8 PASS**. Log: `[migrate] player starhaven-pilot v4 -> v8: radiation removed: dose cleared, 1 suit
    module(s) refunded, 5 Radiation Ward potion(s) converted, Radiation Ward effect cleared, 3 retired item(s) left to
    salvage`; the bag afterwards holds the module's titanium, gold and circuit board, an Awkward Potion, 4 plain arrows,
    and the upgrade and linings to salvage by hand. **Second start of the same world: 8/8, no `[migrate]` line** (once only).
  - **B: the grand-tour world** (Wayfarer "Long Reach", Halcyon Gate): **8/8 PASS**, one `[migrate]` line (nothing to
    convert). `world_summary.py` before/after: history + data version, the 3 routes the check teaches, and 40 E / 2 O₂ of
    life support while the pilot was aboard; vessel, docks, stations, habitats and 15 inventory stacks unchanged.
  - Not tested: a 0.6.0 world (no copy here; 0.6.0 → 0.7.0 changes only spacecraft data, covered by the 7K migration
    GameTests).
- **Production dedicated server** (`build/prodserver7`: `release/starhaven-0.7.0-stage7.jar` + Fabric API 0.116.18, Fabric
  Loader 0.16.14 server launcher, `nogui`, `-Xmx4G`, offline, port 25599, fresh world): ready in **10.3 s**. All **35
  Starhaven dimensions** generated from the console (`execute in starhaven:<dim> run forceload add -48 -48 47 47`,
  36 chunks each, then `forceload remove all`; one expected "Can't keep up" while the main thread generated them);
  afterwards `tick query` **mean 0.6 ms, P50 0.6 / P95 1.0 / P99 1.3**. Server log: no Starhaven error (only "No data
  fixer registered" for modded entity types and the offline-mode auth key fetch).
- **Production client joins it** (`prodClientJoin -PjoinName=Pilot1`, Xvfb 1280×720, software GL): joined, survival, a
  spacesuit and a retired Radiation Shielding module given and the player sent to the Moon from the console. Screenshots
  `docs/screenshots/stage7_release/prod_moon_hud_no_radiation.png` (HUD: "Vacuum" and the suit's O₂ bar, no radiation
  line) and `prod_retired_radiation_module_tooltip.png` (the retired module's tooltip). Client log: no Starhaven error
  (no audio device: "Error starting SoundSystem", expected headless). Clean `stop`: all dimensions saved.
- **`prodClientCompat`** (production client, 60 mods: the built JAR, Fabric API 0.116.18, **Sodium 0.8.13, Iris
  1.8.14**; Xvfb software GL; the `compat` test save, a Stage 1-era world): loaded into Earth orbit; 7 `[migrate]` lines
  (vessel, vehicles, habitats v0 → v8) and no Starhaven error; the sky (Earth, the galaxy band, stars) draws
  (`docs/screenshots/stage7_release/prod_sodium_iris_earth_orbit.png`). The singleplayer name is random each run, so this
  player was new (no player migration line).
- **Not run here:** a person playing; Distant Horizons (`prodClientDH`) and shader packs were covered by the 7A sky-fix
  matrix earlier today and not repeated on this JAR.

## Stage 7J bug list (workstream checkpoint, not a release) — 2026-12-06, this sandbox (4 cores, shared with other workstreams' builds; no GPU)
Eight reported bugs. Decisions: `DECISIONS.md` 100–102. No release JAR built here (the lead rebuilds it).

**GameTests** (`./gradlew build runGametest --max-workers=2`): **292/292 passed** (the 287 of the baseline + 5 new in
`SyncGameTests`). The first run had 1 failure, a real bug in the new code: `hubModesAndVaultMomentsReachClients` saw the
Storage Vault's open count as 2 after open, open, close in one tick, because vanilla merges identical block events in a
tick (open → "1", open → "2", close → "1" again is dropped). Fixed: the vault now sends the count from its tick when it
changed (at most once per tick). `ancientgametests.excavatorneverdigsintoaruin` passed in both runs (no flake seen).
`odysseyHullIsClickableFromTheAirlock`, the `VehicleSeatGameTests` and `passengersSitInTheirGeneratedSeats` pass after
the Skylark/Condor drawn offset (their expected seat positions now subtract `ShipClass.drawnOffset()`).

| Item | Result | Evidence |
|---|---|---|
| 1. 39 "Code gaps" states | ✅ all synced (send on change) | GameTests `lightningHarvesterSendsTheStrikeAndItsCharge`, `batteryFlowReachesClients`, `hubModesAndVaultMomentsReachClients`, `creatureStrikeIsAnEntityEvent`, `newBlockStatesHaveSafeDefaults`; manifest Code gaps 39 → **0** (`ASSET_MASTER_LIST.md`); `extra_states.py --check` 4 blockstates, 0 gaps |
| 2. Odyssey exterior mirrored on X | ✅ nav lights swapped in `generate_odyssey_exterior.py` (−X red/port, +X green/starboard) | 352 texels changed in `odyssey_lights.png`; `docs/art/odyssey_exterior_preview.png` viewed (red on port); `odysseyHullIsClickableFromTheAirlock` passes |
| 3. Skylark overhangs its pad | ✅ partly: drawn centred (`drawnOffset` 0.5 block) | nose overhang 14 px → 6 px at each end, 3 px at each wing tip (the model is 5.75 × 3.38 on a 5 × 3 pad, so it cannot fit exactly without new art); Condor (15 px) now fits; Kestrel, Wayfarer already fit |
| 4. Rover mast without the upgrade | ✅ `poseRover` hides the mast unless `SCANNER_MAST` | code only; no client screenshot |
| 5a. hydroponic tray water | ✅ `water` 0..3 mapped to 4 models (window 0–3 rows) | `generate_textures_stage2.py`; contact sheet regenerated |
| 5b. `odyssey_reactor` always lit | ✅ new `lit` state (light 9 lit / 4 off) following the reactor | `newBlockStatesHaveSafeDefaults` |
| 5c. `storage_vault` never lit | ✅ lit for 20 ticks after a sort | `hubModesAndVaultMomentsReachClients` |
| 5d. `noOcclusion()` / x-ray | ✅ none wrong today; guard added | `tools/check/check_occlusion.py` on the GameTest dump: **1329 occluding states of 296 blocks, 0 leave an occluding side open** (a fake input with the vault, a slab and a rib marked occluding is flagged, so the check bites) |
| 6. Shardwing outside its band | ✅ | see below |
| 7. Handbook regression | ✅ the generator sources carry the Stage 6D odyssey_engines text | rerunning `generate_stage5_data.py` + `generate_stage6_data.py` leaves the tree unchanged |
| 8. Moon titanium | ✅ checked | see below |

**Item 6, Shardwing** (`./gradlew runCreatureCheck -PcreatureOnly=aetheris`, same world in `build/creaturecheck`):
spawn-time band check 0 out of band in 65, 115 and 106 spawns. In flight, before the fix (7200 ticks, 363.1 s): 1293 of
161016 flier-ticks outside the band (0.80 %), 33 episodes, 31 of them in the school (formation) goal, longest 70 ticks.
After the fix (a formation slot outside the band falls back to the mirrored slot, behind the leader, or stops
steering; 359.9 s): 360 of 181558 (0.20 %), 16 episodes, longest 70 ticks; ALL PASSED. The remaining episodes are the
normal "lost" recovery (a bird pushed out by terrain and steering back), not a spawn outside its band.

**Item 8, Moon ilmenite** (`./gradlew runOreCheck`, new census `OreWorldCheck.moonIlmenite`, seed 20261201, 289
chunks; "before" = the Moon ore/feature/biome JSON of `86b355d^` swapped in for one run, "after" = this tree): total 24198 → 16878 blocks; within 3 blocks of the surface 3517 → 168; open to the sky
1445 → 96; at y ≥ 55 6785 → 426; touching air (caves) 2291 → 2422. Titanium is now a cave/underground ore, as intended.
Both runs: ALL PASSED, 115 checks (169.5 s / 186.3 s).

**Asset and text checks:** `check_lang.py` 0 missing keys; `build_manifest.py --check` 219 public + 50 spoiler assets,
0 errors, 0 warnings, up to date; `master_list.py --check` up to date; `test_assets.py` 31 tests OK (it failed before
this work: `generate_stage7_gui_all_data.py` did not import `external_guard`; fixed).

**Generator order:** running `generate_stage6_obsidian_data.py` alone rewrites 6 creature discovery texts that
`generate_stage7_wildlife_data.py` then restores. The documented order is right; running one generator alone is not.

**Not tested:**
- No real-client screenshots: the Odyssey lights were checked on the generator preview only, and the rover mast, the
  Skylark on its pad and the hydroponic tray window were not seen in game.
- Not seen on a client: the jetpack flames broadcast, the rover steering seen by other players, the exosuit jets, and
  the reactor's `lit` sync on a live Odyssey. They are covered by code and server-side GameTests only.
- No dedicated-server production run of this tree.

## Stage 7I progression and usability (checkpoint, not a release) — 2026-12-06, this sandbox (4 cores, 15 GB shared with other workstreams, no GPU: Mesa llvmpipe under Xvfb, no sound)
Scope and design: `docs/STAGE7_PROGRESSION.md`, DECISIONS 94–95.

### GameTests — `./gradlew build runGametest --max-workers=2` → **294/294 passed** (287 before + 7 new)
- `ProgressionUsabilityGameTests` (new, 7): `everyRecipeHasAnUnlockPath` (**165** Starhaven recipes with a recipe book
  checked, 0 problems — 130 newly taught by `recipes/unlock/*`, 35 by the 7D family unlocks; the special suit sealing is
  exempt), `pickingUpAnIngredientTeachesTheRecipe` (real player, vanilla inventory trigger: Mars dust → Martian glass,
  iron ingot → Fabricator), `fabricatorBlueprintsCanBeLearned`, `advancementTreeIsSound` (**244** advancement files:
  108 with a display, all under `starhaven:root`; 136 recipe unlocks under `minecraft:recipes/root`; 95 criteria granted
  by code, each named by the common source; every tag read exists and is non-empty; 0 problems),
  `progressionTagsMatchTheGame`, `ruinsAreLoggedWithoutLocations`, `progressHintsAndAdvancementsFire` (a sapling really
  planted on grass grants "A Garden from Elsewhere" through the vanilla `placed_block` trigger).
- Mutation check of the new tests (then reverted): with one recipe unlock file removed and a bogus advancement
  (impossible criterion nobody grants + a missing tag) added, `everyRecipeHasAnUnlockPath`,
  `pickingUpAnIngredientTeachesTheRecipe` and `advancementTreeIsSound` failed with exactly those three findings. In that
  same run `creaturegametests.frostglintfleesaswimmer` also failed once (not touched by 7I; passed in both clean runs
  before and after — a timing-sensitive mob test).
- `python3 tools/check/check_lang.py` → 0 missing translation keys. The generator is idempotent (a second run changes
  nothing).

### GUI text check — `xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runGuiShots -PguiCases=discovery_log,pda`
- **0 violations in 640 frames** (20 cases × 32 size/scale/locale/accessibility combinations: the Discovery Log's six
  pages plain and completionist, incl. the new `discovery_log_ruins(_all)`, and every PDA tab incl. the handbook with
  the new chapter). The case grants its discovery ids on the server while the
  screen opens, so in that first run the Ruins page showed the empty/"???" views; a second run
  (`-PguiCases=discovery_log_ruins`, the ids now saved in the world) showed found tiers with "Found on: The Moon, Mars":
  **0 violations in 64 frames**. Review shots: `docs/screenshots/stage7_progression/`.

### Not tested
- No dedicated-server run, no survival playthrough by a person: the recipe toasts, hint cards and advancements were
  run on a GameTest player, not seen in a real client session (except the Discovery Log screen above).
- "A Room with a Purpose" (one line in `HabitatPanels.build`) has no GameTest of its own; the ruin record's hook in the
  7E ruin check runs only where real ruins generate (not in a GameTest; `RuinLog.entered` itself is tested).
- The HUD hint card with the new hint texts was not screenshotted (its layout wraps any text; the check's HUD case uses
  a fixed hint).

## Stage 7A sky fixes (workstream checkpoint, not a release) — 2026-12-06, this sandbox (4 cores, 15 GB shared with other workstreams' builds and clients, no GPU: Mesa llvmpipe under Xvfb, no sound)
Player report: (1) sawtooth triangles along Earth's terminator, a wrong-looking dark side and fog
(`docs/feedback/stage7_earth_lighting_report.webp`); (2) during journeys the Earth moved the wrong way; (3) with
Complementary Reimagined r5.4, journeys showed a distorted Earth, a "massive jagged surface underneath the spacecraft"
and heavy fog. Decisions: `DECISIONS.md` 90–93; settings and limits: `COMPLEMENTARY.md` → *Space travel*.

Setup: production clients (`./gradlew prodClientSkyfix`, harness `src/gametest/java/com/starhaven/test/SkyFixShots.java`,
own run dir per configuration `run/skyfix-m-<config>`), Fabric API 0.116.18, Sodium 0.8.13, Iris 1.8.14-beta.1,
Distant Horizons 3.3.3, **Complementary Reimagined r5.4** (the reported version; r5.10.1 also checked for its option
names), Starhaven Shaders from this branch. "Before" = the released `release/starhaven-0.7.0-stage7.jar`, "after" =
this branch's JAR. Journeys are real vessel states on the integrated server, not a still sky: a Skylark in its
`TRANSIT` state at its lane position with the player seated, the Wayfarer/Odyssey in their journey state with the
player aboard; the harness sets the progress (state ticks) and waits until the client's `JourneyView` reports it.
Not flown from a pad (launch and lane entry belong to 7K). Scenes: Skylark Earth → Moon (`j_earth_moon`) at 2/10/50/90 %, with forward, down and back views;
Wayfarer and Odyssey Earth orbit → lunar orbit at 10/50 %, bridge plus side/aft windows. 26 shots per configuration
and phase, plus the five reported views (Moon → Earth half/crescent/wide, Earth below from Earth orbit, Moon below
from lunar orbit).

| Check | Before (0.7.0) | After (this branch) |
|---|---|---|
| **No shaders** | terminator fine (vanilla interpolates vertex colours); Earth seen from the back view rises **above** the ship and stays to starboard as the Moon grows | Earth sinks below and behind the ship and shrinks (10 % below the ship, 50 % a small disk behind-low, 90 % a dot); Moon grows ahead; no change to anything else |
| **Starhaven Shaders** | same journey direction problem; no fog, clouds or jagged surface | same direction fix; no pipeline swap (the log shows no `[shaders]` line: Starhaven's own pack is left alone) |
| **Complementary r5.4** | Overworld volumetric clouds at fixed y 192/288 (r5.4 ignores Iris' cloud height) fill the lane (y 180) and the orbit cells (y 64): the **jagged surface** under and around the ship, lit orange; grey haze from light shafts + border/atmospheric fog; bodies darkened (colour² of the custom-sky branch) and Earth's limb ragged; Earth rising behind | log `[shaders] starhaven:vessel_interiors: space pipeline from ComplementaryReimagined_r5.4.zip with CLOUD_STYLE_DEFINE=0 LIGHTSHAFT_QUALI_DEFINE=0 BORDER_FOG=false ATMOSPHERIC_FOG=false ATM_FOG_ALTITUDE=0 AURORA_STYLE_DEFINE=0 RAINBOWS=0 SUN_MOON_STYLE_DEFINE=1 SUN_MOON_HORIZON=false` (also for `moon`, `earth_orbit`, `lunar_orbit`); **no clouds, no jagged surface, no fog**; the Moon is bright and grows ahead (moon stage, DECISIONS 93); Earth sinks behind/below and is faded by the pack below the horizon; Overworld keeps the user's settings (pipelines are per dimension) |
| **Complementary r5.4 + DH** | as above, the clouds reach further (DH render distance); DH itself added **no** terrain or water in the lane (the 7A-render fix holds) | same as Complementary alone; DH generic cloud objects cancelled in Starhaven dimensions (`DhCompat`); no LODs in the lane |
| Reported views (Complementary) | Earth orbit / lunar orbit "below": the cloud deck as a flat jagged slab with pink fog; Moon → Earth: grey haze across the frame | no slab, no haze; terminator smooth (`reported_views_cr54.png`, row "after"); the bodies well below the horizon stay dim under the pack (accepted limit) |
| Terminator sawtooth (symptom 1) | Complementary's `gbuffers_skytextured` uses `flat` vertex colours: the old per-vertex sky light became one colour per triangle | per-pixel light (`SkyLight`, DECISIONS 90) — **same root as the "distorted Earth" of symptom 3** (both are the pack treating Starhaven's bodies as flat-shaded sky geometry), plus the clouds/fog above |
| Extreme coordinates (lane x/z ≈ −3,000,000) | no precision artifacts seen | none |
| Shader compile/link errors | 0 | 0 (variant pipelines compiled from the pack's own zip) |

Root causes, one line each: jagged surface = Complementary's volumetric clouds at fixed altitudes in a dimension it
treats as the Overworld (`dimension.world0=*`); fog = light shafts + border/atmospheric fog in vacuum; distorted
Earth = flat per-vertex light (fixed in 90) and the custom-sky colour² + horizon fade (moon stage, 93); wrong
direction = the origin was placed on the course's side and its parallax followed size linearly (91: course azimuth
−20°, elevation 8°; origin pulled towards the anti-apex by 1/distance²). DH was not the cause.

Builds and checks after merging `claude/bold-maxwell-qebtye` at 1761cdf (7K flight amendment, 7B GUI-all), one
conflict in `DECISIONS.md` (7K's 89 kept before 90–93):
- `./gradlew build --max-workers=2` — success.
- `./gradlew runGametest --max-workers=2` — **287/287** on the second run; the first run had 286/287
  (`ancientgametests.excavatorneverdigsintoaruin`: "the ground right beside the ruin is protected", a 7E/7G test
  unrelated to the sky; passed on the immediate rerun). Before this merge: 277/277 (one load-induced timing failure of
  `stage3gametests.marsregionsandterrain` while two clients ran, passed alone).
- `python3 tools/check/check_lang.py` — 0 missing keys.
- The screenshot matrix ran on the build before the 7K/GUI-all merge (sky code unchanged by that merge except two
  reduced-motion lines).

Screenshots (`docs/screenshots/stage7_sky_fixes/`): `matrix_<plain|shs|cr54|cr54dh>_skylark_earth_moon.png` and
`matrix_<…>_wayfarer_odyssey.png` (rows before/after), `reported_views_cr54.png` (before / after / no shaders),
`cr54_before_skylark_10_back.png`, `cr54_after_skylark_10_back.png`, `cr54_after_skylark_90_forward.png`; the
terminator sheets from the earlier pass (`terminators_*.png`, `terminator_reported_view_closeup.png`); `first_pass/`
holds journeys from the first parallax version (course before tuning) for the Kestrel, Condor, Mars and Halcyon routes.

Not tested / gaps: a real GPU (everything is llvmpipe); Complementary **Unbound** and other packs with the new
per-dimension pipelines (only r5.4 Reimagined was run; the overrides are applied only when the pack has the option,
so other packs get fewer or none); worlds with air (the "air" variant: clouds off only) not screenshot-tested; the
place left is hard to see from the Odyssey and Wayfarer side windows after the fix (it sits ~8° below the horizon
behind the starboard quarter, under the sills, and under Complementary it is faded by the pack's below-horizon fade);
Complementary still tints the sky below the horizon orange in the orbit "below" views (its own sky colour, no clouds
or fog); the routes in `first_pass/` were not re-shot with the tuned course; DH + Complementary on a dedicated
server; a real multiplayer journey.

## Stage 7K flight amendment (workstream 7K-flight, checkpoint, not a release) — 2026-12-06, this sandbox (4 cores, 15 GB shared with other workstreams' servers and clients, load average ~11–12, no GPU: Mesa llvmpipe under Xvfb, no sound)
Brief: `docs/STAGE7_AMENDMENT_FLIGHT.md` (no manual local flight; ground maneuvering, pad trips, orbital
repositioning, the launch sequence; derelicts and hangar bays automated). Merged `claude/bold-maxwell-qebtye` at 86b355d
first, then everything below ran on the merged branch; merged again at e27a369 (the lead's Odyssey boarding box and
airlock point; `OdysseyEntity` taken as the lead's) before the report, and the GameTests and lang check rerun.

### After the second merge (e27a369) — `./gradlew build runGametest --max-workers=2`, four runs
- **286/286 passed in three of four runs.** Run 1 failed `padEstablishAndName` ("a clear pad under open sky: pad
  roofed", sky height 300 over the pad): the new batch order put an earlier batch's GameTest barrier above the shared
  first grid slot. Test fix: the test opens the sky over its pad first and logs what it removed (barriers). Run 2
  failed only `ancientgametests.excavatorneverdigsintoaruin` (7E/7G, "the ground right beside the ruin is protected";
  random test origin, not touched by this workstream, its failure came before the flight tests ran); runs 3 and 4
  passed 286/286 on the same code. `check_lang.py`: 0 missing; `generate_stage7_flight_data.py`: no leftovers.

### GameTests — `./gradlew build runGametest --max-workers=2`
- **285/285 passed.** `FlightAmendmentGameTests` (9): maneuvering limits (24-block radius, a 1-block step followed, a
  3-block wall refused as a cliff, a drop, water, a creature in the way), hover and set-down, the countdown (fuel held
  back, a second launch refused, G aborts with every unit back, a save during the countdown loads landed with full
  tanks), pads (an unvisited pad never listed, establishment, distance fuel below the orbit price, distance time, too
  close, obstruction), regions (too close / too far, normal take-off + landing fuel, dry open ground found, the map's
  region entries carry only `dest kind name fuel ticks blocks problem dir dist dx dz`), the data-version-7 migration of
  a ship saved in manual flight (sets down, fuel 321 → 321), the phase contract (9 `FlightPhase`s, 8 `State`s), and
  **`derelictSightedBecomesDestination`**: a real `wreck_lunar_orbit` feature placed, its barrel recognised, sighted by
  one player only, a WRECK trip with pad-trip fuel and time, the destination code round-trips, a ship 10 blocks away is
  told to spacewalk, the station-keeping spot is free space 11–27 blocks from the barrel on the near side, the record
  survives `SpaceData` save + load. *Honest note:* the GameTest server has no Starhaven dimensions, so this test runs
  in the test level (the wreck high above it); the hop in a real lunar orbit is in the self-test below.
  `FlightSyncGameTests` and `Stage5GameTests` use the maneuvering key instead of the retired flight.
- `python3 tools/check/check_lang.py`: **0 missing keys**. `generate_stage7_flight_data.py` reports no text left
  that mentions local flight or the L key.

### Dedicated server — `runSelftestFlight` then `runSelftestFlightB` (fresh world, `build/selftestflight`, port 25761, travel 100 %)
- **Phase `flight` 17/17**: two players (pilot + passenger) in a Kestrel with 7 diamonds; North Pad established at its
  Docking Port only for the player who stood there; ground maneuvering (the passenger's key does nothing; 4 s of W:
  hover 2.40 m, 8.9 blocks, 1 fuel; set down in 29 ticks); a countdown aborted with G (fuel back to the unit); a pad
  trip of 99 blocks (14 fuel, 22 s: lift-off after 130 ticks, lane 108 ticks, docked on the pad, cargo 7/7, no air
  made); the eight regions 1,000 blocks out surveyed by the test (7 with ground, 1 without); the one without ground
  counts down and is called off at zero on the pad, fuel back; an orbital repositioning of 1,000 blocks (416 fuel)
  and the **server stopped mid-crossing** (lane tick 21 of 100).
- **Phase `flightb` 17/17** after the restart: the pilot rejoins aboard and the crossing resumes (13 ticks), lands 16
  blocks from the chosen point on dry ground under open sky, fuel exactly the trip's cost; the passenger, offline
  while the ship left the lane, logs in and is put down 5.1 blocks from the ship (`LaneReturns`), unhurt; a pad trip
  home over 1,012 blocks (51 fuel) docks on North Pad; then **derelicts**: a journey to the lunar orbit founding a
  station (1,614 ticks), an orbital repositioning 300 blocks south (32 fuel), a real `wreck_lunar_orbit` placed 78
  blocks away is sighted by both aboard within 2 s — and so were **natural wrecks** that world generation had put
  near the arrival point (3–4 within 96 blocks; they are listed too, the closest at 8 blocks marked "within reach");
  the hop to the placed wreck (74 blocks, 5 fuel, 21 s) parks the Kestrel **12.2 blocks** from it, both aboard,
  cargo kept, nothing in the hull's space. (First attempts: the harness asked for the lunar orbit's "surface", which
  is not a destination — an orbit is reached at a dock, now a founded station; and it expected exactly one wreck
  listed before the natural ones turned up. Both were test fixes; the phase was rerun from a copy of the world saved
  mid-crossing.)

### Dedicated server — `runSelftest8` / `runSelftest8b` (Stage 6 Odyssey loop, fresh `build/selftest8`, port 25763, build 30 s, travel 20 %)
- **Phase 8 40/40, phase 8b 4/4.** The loop's hangar local flight is replaced by a bay-to-bay hop (Navigation, Surface:
  bay 1 → bay 2, 11 fuel, docked in 433 ticks) and back (431 ticks). First run 29/30: "the carrier tracks Scout as
  away" was checked right after Launch; with the countdown the shuttle stays in its bay until ignition, so the check
  now waits for lift-off (test change, behaviour intended). Found and fixed on the way: the hangar's Surface list
  showed the bay the shuttle stands on as "obstructed" (by itself); a pad the ship stands on is no longer listed.

### Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runFlightShots` (`build/flightshots`: marker `flight-shots`, `saves/flight` = a copy of `build/selftestflight/world`)
- **31 screenshots, every step ready, exit 0** (dev client, Mesa llvmpipe, 1280×720) →
  `docs/screenshots/stage7_flight/f7_*.png`. The harness (`FlightShots`, gametest client entrypoint) builds a field at
  7400, 7400 with North Pad and East Pad established, a Kestrel and every hint already seen, then drives the real
  keys, the real Navigation screen and real server launches; each shot logs the synced `State`/`FlightPhase`/progress.
  - From the seat (01–14): landed HUD; Navigation's Surface tab with the pads (02) and a region chosen on the map (03);
    ground maneuvering third- and first-person (04–05, "1.4 m up · 3 of 24 m from the landing spot"); setting down
    (06); a countdown (07) aborted with G (08); a pad trip: countdown first-person (09), ignition on the clamps (10),
    lift-off (11), the lane (12, see below), the descent burn (13), docked on North Pad (14).
  - From outside (20–31, GUI hidden, a client-only camera entity; the pilot stays seated): parked, hovering under
    ground maneuvering, countdown (`COUNTDOWN` 0.42), igniters (0.88), hold-down (`IGNITION` 0.57), lift-off
    (`LIFTOFF` 0.20 / 0.52 / 0.84: the climb and pitch-over), the descent burn high and low (`DESCENT_BURN` 0.31 /
    0.81), touchdown (`TOUCHDOWN` 0.20) and docked on East Pad.
  - Lunar orbit (40–44): three derelicts sighted at 54–79 blocks (chat lines), Navigation's Surface tab listing
    "Derelicts sighted" with fuel and time (41), the countdown (42), and keeping station beside the wreck 12 blocks
    from its barrel, third- and first-person (43–44).
- *Harness notes, honestly:* llvmpipe draws a few frames a second, so short phases fell between frames at 20 ticks a
  second; the outside launch is shot with the integrated server's tick rate at 5 (`tickRateManager`), set back to 20
  after touchdown — the phases and their order are the game's own, only slower. Shot 12 shows the lane's loading
  screen ("Loading terrain"): a 2-second pad-trip lane is mostly the dimension change. An earlier attempt used a fake
  second player as the outside pilot; it was unseated by the server on its own, so the outside set now uses a camera
  entity instead.

### Not rerun (and why)
- `runSelftest1` … `runSelftest7`, `runSelftest7h`: they never used local flight; their launch checks were changed
  from `state() == LAUNCHING` to `departing()` (the countdown comes first). Not rerun in this workstream for time
  (each chain is 20–60 min on this shared machine); 🛠 the release run must do them.
- Production JAR on a plain Fabric server with a real client joining: not done here (dev servers only).

## Stage 7B GUI, every screen — HUD, accessibility, settings (workstream 7B-gui-all, checkpoint), 2026-12-05/06
Sandbox: 4 cores, 15 GB, no GPU (Mesa llvmpipe under Xvfb, screen 2560×1440), no sound device; shared with other
workstreams (one client at a time: my runs waited for theirs; a first audit run was cut off by a `gradlew --stop`
from elsewhere at 03:57 and repeated with `--no-daemon`). Dev client `runGuiShots` (`-Xmx1400m`, run dir
`build/guishots`, marker `gui-shots`, a fresh copy of `build/selftest7/world` as `saves/gui` for every run). The stage
is built on the integrated server with the real code paths: every block whose block entity opens a menu (one per menu
type, now including 7C's Orbital Collector), a running Oxygen Generator, a Fabricator, a Kestrel, a rover, a docking
port with a **Wayfarer docked on it** (`Vessels.create`), a shipyard console, the 6I consoles, the player in a full
spacesuit, and a **commissioned Odyssey** in Earth orbit (`Odysseys.create`, interior built in 256 ticks). The harness
keeps the stage's chunks loaded (test only) so the Kestrel and rover keep their entity ids while the player visits the
vessels. Nothing was played by a person.

- `./gradlew build --max-workers=2`: OK. `./gradlew runGametest`: **205/205** before the merge of
  `claude/bold-maxwell-qebtye` at 7072232 (7C), **211/211** after it, **212/212** with the new
  `SettingsGameTests.serverRulesOnlyForOperatorsAndInRange` (a mock player who is not an operator changes nothing; with
  an ops entry of level 4 the value is clamped to 10–400 and to a step of 5; a file-only key is refused; the value is put
  back), and **228/228** after merging `claude/bold-maxwell-qebtye` at 2d227ce (7A render, 7D equipment). `check_lang.py`: 0 missing;
  `generate_stage7_gui_all_data.py` checks every `K + "…"` key of the converted screens: 0 missing.
- **Text-check runs** on this branch (three full, two of the machine menus only). Run 1 (before the fixes below): 584 violations in 2,496 frames — 508 of
  them a 1-pixel rounding difference between the box and the ink under the fractional pose of "larger text" (the audit
  rounded the ink's start and height separately), 47 pseudo-locale overlaps (machine "Inventory" label beside the gauges
  in short windows, the cockpit's fuel hint, the shipyard name hint), and two real **larger-text bugs**: vanilla's
  scissor ignores the pose, so the galaxy map was clipped to two thirds and its side panel was empty, and the Sol/galaxy
  maps of the Navigation the same (`Ui.scissor` now moves the clip area through the pose); a hovered row whose fill is
  the colour of the dim text's shadow read as 1.00:1 (the measure now uses those pixels as background). Run 2: every
  normal, pseudo, high-contrast and colour-blind frame clean except the Orbital Collector's "+3 more" falling out of its
  display in short windows (5 frames, now one row of three icons); the larger-text frames still showed the 1-pixel
  difference from the other side (boxes rounded half-up, ink floored), so boxes and ink now both cover every GUI pixel
  they touch. Run 3 (full, audit only): **10 violations in 2,496 frames**, all the "+N more" of the Deep Drill and the
  Orbital Collector in the 240-px-high windows; run 4 (machines only) showed the shorter "+N" still wrapping in the
  narrow OUT column and was stopped; the compact layout now leaves out the IN/OUT headers so a second icon row fits.
- **Text check, final result** (`gui-audit-report.txt`, copied to `docs/screenshots/stage7_gui/gui-audit-report-all.txt`):
  **78 cases, 2,496 frames, 0 violations.** The 22 machine-menu cases (704 frames) come from run 5
  (`-PguiOnly=audit -PguiCases=menu_`, after the last `MachineScreen` change), the other 56 cases (1,792 frames) from run
  3 (nothing they use changed afterwards). Each case is checked in 32 combinations: 854×480 (GUI 1–2), 1280×720 (1–3),
  1920×1080 (1–4), 2560×1440 (1–4) in English and the pseudo-locale, plus larger text at 1920×1080 GUI 2, 2560×1440
  GUI 3 and 1280×720 GUI 2 pseudo, high contrast at 1920×1080 GUI 3 and 1280×720 GUI 2, colour-blind at 1920×1080 GUI 3.
  Cases: every machine menu (21 Starhaven menus, the Fuel Refinery and Orbital Collector included, + a vanilla chest as control), Oxygen Generator, Fabricator, Navigation ×3
  tabs, vessel Navigation and Engineering aboard the docked Wayfarer, cockpit, rover, observatory, dock, shipyard ×3,
  crew, Fusion/Hub/Project consoles, PDA ×7 tabs + handbook search, module picker, settings ×5 tabs, HUD editor, galaxy
  map, beacon, deck map, Odyssey bridge/people/engineering/life support/engines + its deck map, the HUD on the Moon and
  each of the 14 HUD elements alone. Skipped frames: none.
- **Review screenshots** (`docs/screenshots/stage7_gui/all/`, 200 files; 172 from run 2 at the final look of those
  screens, 28 from run 1 — the first 1920×1080 GUI 3 machine/Fabricator/Navigation shots of run 2 were skipped because
  the world was still loading under the load of two other workstreams' clients): every screen and view at 1920×1080 GUI 3 and
  1280×720 GUI 2 (machines ×20, cockpit, rover, observatory, dock, shipyard ×3 tabs, crew, 6I ×3, PDA ×7 tabs + a
  handbook search, module picker, settings ×5 tabs, HUD editor, every HUD element alone ×14, the HUD on the Moon, galaxy
  map, beacon, deck map, vessel navigation and engineering aboard the Wayfarer, Odyssey bridge/people/engineering/life
  support/engines and its deck map with "you are here"); states (hover, keyboard focus, handbook section hover, HUD
  editor with an element chosen); accessibility modes (larger text, high contrast, colour-blind palette) on the Oxygen
  Generator, the Arc Furnace, the PDA handbook, the settings, the dock and the HUD. Inspected; iterations made after
  looking: pictures drawn at a whole-number scale instead of small in a big display; the HUD editor drew the live HUD
  under its previews (duplicates) and item icons above its panel; the vessel preview showed a missing key; high contrast
  was barely visible (displays now plain black, plating whiter); the research station's 34 samples pushed its picture
  out (8 icons + "+26 more" with the list as tooltip); engineering diagram labels; editable server rules listed first;
  cockpit and rover did not open after the first visit to a vessel (entity ids changed on chunk reload — harness fix).
- Findings fixed between audit runs: selected list rows (`ListView`) were too light for dim/warn text (3.95–4.11:1) and
  then too close to a text shadow colour for the pixel measure (a darker blue now); scroll boxes of rows said nothing
  to the narrator (they now read their rows); the shipyard name box shrank to 28 px so its hint ran out; the HUD
  editor's non-chosen previews overlapped its panel (only the chosen element is checked there now; each element is
  checked alone in its own case) and its panel covered the chosen element (it now takes the other half); HUD plates
  slightly more opaque (4.27:1 over a bright sky).
- **Oxygen time left**: the server's current breathing rate now travels in the Environment packet; the HUD and the PDA
  divide by it. Checked in the code path and in the client (HUD on the Moon: "3:19" for the suit at the plain rate);
  the raised-rate path (cold/heat/storm: "Breathing ×2") was not run in a real world — only reviewed.
- **Not covered**: item tooltips are vanilla-drawn (not checked); the galaxy map's own side panel is checked but its
  small in-map buttons are mouse-only; Mod Menu was compiled against (11.0.0) but not run with Mod Menu installed;
  the server-side check of a rule edit (`StarhavenConfig.edit`) is covered by the GameTest above, but the packet
  itself was not sent from a real operator's client; no production server/client run in this workstream (the dev
  client on the integrated server only); nothing heard (no audio device).
### 7B-gui-all, final: top-centre HUD, merges up to ccc43fd — 2026-12-06 (same sandbox; this time no other client ran)
- Merged `claude/bold-maxwell-qebtye` at ccc43fd (asset docs and tools, Moon ilmenite). The ilmenite commit had
  regenerated `handbook.starhaven.odyssey_engines.text` from an older generator (Fusion Drive and Fold Drive Mk II
  gone); the merge keeps the Stage 6D text.
- `./gradlew build runGametest --max-workers=2`: build OK, **277/277** GameTests pass. `check_lang.py`: 0 missing;
  `generate_stage7_gui_all_data.py`: 410 keys, 0 missing.
- **HUD moved off the top left** (player request: minimap mods draw there). On "auto" the hint card and the vessel
  panel now stack down the top centre under the compass, journey panel and storm/event banners; the stack starts
  below vanilla boss bars (counted through `BossHealthOverlayAccessor`); the hint card is at most 220 GUI px wide and
  wraps (its title is now measured at the width it is drawn at). Tempest's storm-interference label takes the next
  free line of that stack instead of y = 4 over the compass. Positions pinned in the HUD editor are untouched (only
  the "auto" layout changed; the saved `hud.<element>.place` values are read as before).
- **`runGuiShots` (full: review shots + text check)**, `xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runGuiShots
  --no-daemon --max-workers=2`, fresh copy of `build/selftest7/world` as `saves/gui`, 03:21–05:09:
  **101 cases, 3,232 frames, 0 violations** (`docs/screenshots/stage7_gui/gui-audit-report-all.txt`). New against the
  78-case run: the 7G automation machines (Crop Harvester, Excavator, Transfer Node, Sorting Hub, Storage Vault,
  Induction Furnace, Auto-Fabricator), the 7F Galley and Discovery Log (×10), the 7H Atmosphere Controller and Science
  Desk, the `EVENT` HUD element alone, and `hud_moon_bossbar` (the HUD on the Moon with a `/bossbar`-style vanilla boss
  bar for the player). 246 review screenshots; the 60 new or changed ones copied to `docs/screenshots/stage7_gui/all/`
  (new cases, every `hud_moon*`, `hud_element_hints/vessel/event`, the accessibility HUD shots).
- Looked at: `hud_moon` and `hud_moon_bossbar` at 1920×1080 GUI 3 and 1280×720 GUI 2 — compass under the boss bar's
  name and bar, the hint card under the compass, wrapped to three lines inside its plate, top left empty; the vessel
  panel alone at the top centre; the HUD with larger text / high contrast / colour-blind palette; the Sorting Hub
  menu. GUI 3 at 1280×720 and the other scales were covered by the text check only (no review shot).
- **Not covered**: the Tempest interference label was not seen in a real storm (code path reviewed only); vanilla
  status-effect icons in the top right could meet a 220-px hint card on very narrow screens with five or more effects
  (not checked); no production server/client run in this workstream; Mod Menu not run.

## Stage 7E ancient exploration (workstream checkpoint, not a release) — 2026-12-05/06, this sandbox (4 cores, 15 GB shared with other workstreams' servers and clients, no GPU: Mesa llvmpipe under Xvfb, no sound)
Spoiler policy: this section gives counts, tiers and numbers only. Guardian names, attacks, puzzle answers and the
great sites' designs are in `docs/spoilers/STAGE7_SPOILERS.md` (7E); the full reports with names stay in `build/`.

### GameTests — `./gradlew build runGametest --max-workers=2`
- **276/276 passed** on the 7E branch after merging `claude/bold-maxwell-qebtye` at ed7355f (7F, 7G, 7H); 269/269
  after the merge at c2099ed (7F wildlife, 7G automation); 238/238 before any of them. Ancient tests
  (`AncientGameTests`, batches `ancient_arena`, `ancient_reliquary` and default): every design × five world palettes builds consistently (65 plans); a small ruin
  placed chunk by chunk equals the whole; **33 warded rooms, 45 390 standing places, every one has a way out on foot**
  (seals closed, and again with crumbling floors fallen); wards hold against mining, building, buckets, explosions and
  pistons until solved, then lift; all three puzzle kinds solve and open their seals; a guardian wakes, resets after
  everyone leaves and keeps its telegraph timings; reliquaries give each eligible player exactly one share and nothing
  to anyone else; every wind-up ≥ 0.6 s; 284 ruin loot tables roll; the relics follow vanilla conventions
  (enchantable, repairable, no guns); decor blocks turn but not inside a ward; the progression audit (0 unobtainable)
  includes every ruin block and spawn. New with the merge: **`excavatorNeverDigsIntoARuin`** — natural stone inside a
  ruin's box is `PROTECTED` for 7G's Excavator (the same stone 40 blocks away is `DIG`), a puzzle room and the block
  beside the ruin are protected, two blocks out is not, and a solved ruin stays protected from the Excavator.
- `python3 tools/check/check_lang.py`: 0 missing keys.

### World check — `./gradlew runRuinsCheck --max-workers=2` (fresh world, seed 7700777, dev dedicated server)
Census of every ruin structure set's candidate chunks within 2048 blocks of (20000, 20000) in all 28 worlds with ruins
(16.8 km² each), then a sample of each tier generated in full for real and checked:
- **2 726 ruins started.** Density per km²: small ruins 2.7 (floating-island world) to 8.8 (Mars), most 5–8;
  complexes 1.0–1.8; vaults 0.4–0.8; sunken temples 2.3 on the ocean world, 0.2 on the deep-sea world (needs ≥ 16
  blocks of water); orbital fragments 3.6–3.9 in each of eight orbits; great sites 0.2 per km² on each of the two
  planets that have one, 0.5 in the orbit that has one. Nearest neighbour (any tier) ≥ 110 blocks everywhere.
- **62 ruins generated in full: 223 checks passed, 0 failed.** Blocks standing as planned: 95 881 of 95 927 (99.95 %);
  complexes, sunken temples and orbital fragments 100 %, the rest within 0.15 % (terrain features moved a few).
  Every buried entrance open to the sky; every warded room found through the chunk's own references with its
  controller configured; every gravity field found. Chunk generation (terrain included) 18–1008 ms per chunk on this
  loaded machine; placing a ruin's pieces costs 0.4–31 ms for a small ruin, 9–42 ms for a complex or vault, 20–211 ms
  for a great site, spread over its chunks.
  Census and generation took 230 s.
- **The first run of the day failed once**: a great site's entrance stair was covered by a block of fallen dust on
  steep ground (the cut above the stair stopped below the highest ground the site allows). Fixed (the cut clears above
  it); the rerun passed — but it sampled a different site of that kind (great-site spacing was widened in between),
  so the exact failing spot was not re-checked.
- Density was retuned from an earlier census the same day (small ruins had been 30–45 per km²: spam) and great
  sites made rarer (one per ~5 km² on their planets).
- **MSPT** (`-PwalkOnly` with ruins vs `-PruinsOff`, fresh world each, a spectator flying 24 blocks/s for 2 400 ticks
  over new land on two planets): average tick 1.86 ms with ruins vs 2.83 ms without, median 0.97 vs 1.05 ms, 95th
  percentile 3.90 vs 7.12 ms, worst 173 vs 845 ms. The difference is noise from the shared machine, and **honestly the
  walk proves little**: chunk generation here fell behind the flight, so only one small ruin (227 blocks, 7.4 ms of
  world-gen thread time) was placed during the walk. What the numbers do show: ruin placement runs on world-gen
  threads, not the server tick; its cost per ruin is the census figure above.

### Guardian encounters — `./gradlew runEncounterCheck --max-workers=2` (dev dedicated server, fresh world)
Each of the three great guardians fought in its real great-site plan by **two scripted players** — server-side fake
players on embedded connections (no real client; their movement is simulated by ticking them as movement packets
would), spacesuits with life support and radiation shielding, diamond sword (Sharpness III), shield, bow.
Every guardian is fought twice. **Attempt 1: the bots stand and fight without dodging** — every guardian must win:
its attacks land, both bots die, and the arena must reset (guardian gone, nobody eligible). **Attempt 2: the bots read
the wind-ups** (step out of marked areas, jump rings, raise the shield, leave a blast's reach, strike while it is open)
and must win; at the first guardian one bot disconnects mid-fight and reconnects 15 s later. Then both bots claim the
reliquary twice (the second claim must give nothing) and a third player who did not fight must get nothing.
Final run: **50 checks passed, 0 failed.**

| guardian | attempt 1 (no dodging) | reset after the last death | attempt 2 (dodging) | hits on dodging bots |
|---|---|---|---|---|
| 1 | both bots dead at 32.2 s, 14 hits landed | 196 ticks | won in 53.5 s (bot b away from 60 % for 15 s) | 7 |
| 2 | both bots dead at 43.1 s, 14 hits | 199 ticks | won in 90.0 s | 0 |
| 3 | both bots dead at 47.9 s, 20 hits | 192 ticks | won in 60.3 s | 6 |

Health scaled for two players: ×1.6. Every guardian used every one of its moves across the two attempts (checked).
Each bot got exactly one unique reward; the absent player none; the arena's ward was lifted for good.

The check was not passing honestly at first, and fixing it found real bugs:
- **Harness**: the bots were teleported into another dimension and, having no client to acknowledge it, stayed
  "changing dimension" — invulnerable. The first "all passed" run had the guardians land **0 hits** and the
  no-dodge bots *win*. Fixed (the bots acknowledge like a client), and the check now fails if attacks do not land, if
  non-dodging bots win, or if a move never comes up. Respawned bots were also not handed their connection (a client's
  respawn request does that), so they never got back into the arena.
- **Game bug**: a guardian's "not the same move twice in a row" rule counted its pause as a move, so at close range
  two guardians repeated one move forever and some of their moves never came. Fixed in `AncientGuardian`.
- **Balance**: guardian 2 lost to bots that never dodged (38 s); one of its telegraphs, its health, two damages and its
  pauses were retuned; guardian 3 sometimes lost to non-dodgers and got more health. Exact numbers: spoiler file.

### Real client — screenshots
`xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runRuinsShots --max-workers=2` (dev client, 1280 × 720, GUI hidden,
Mesa llvmpipe) on a copy of the census world: every scene goes to a ruin the world check really generated.
- **Public set, 18 shots** in `docs/screenshots/stage7_ruins/`: the five small ruin kinds, small ruins on ten
  different worlds, the entrances of a complex, a research facility and a vault, a sunken temple under water and an
  orbital fragment. Exteriors only.
- **Spoiler set, 14 shots** in `docs/screenshots/spoilers/ruins/` (plus the three guardian model previews): interiors,
  puzzle rooms, the three great sites, their arenas and the three guardians posed in their arenas (an unbound guardian
  placed by the harness holding a wind-up — not a live fight), and a sentinel in a ruin.
- Iterated: the first pass framed the small ruins too far away, the sunken temple was a blue wall (the shot now waits
  for underwater vision to clear) and the orbital fragment a speck; the guardians were brought closer; the first shot
  of a run can come before the first dimension has loaded (the harness waits up to 150 s now). The general client
  harness also started in the same run (it now stands aside for `ruins-shots`).
- Interiors and underwater shots give the spectator camera Night Vision: the ruins are dark inside by design (old
  lamps, no daylight).

### Not tested / known gaps
- Nobody played the ruins or fought a guardian with a real client and a human; the fights are scripted bots that read
  the server's attack state (a human reads the animation and particles; the telegraph durations are what the
  GameTests guarantee).
- No production-JAR dedicated server run for 7E alone (a dev dedicated server ran the world and encounter checks).
- The MSPT walk outran chunk generation on this machine (see above).
- Multiplayer with more than two players, and mobs from other mods in arenas, were not tried.
- Old worlds: no migration is needed (ruins only appear in new chunks; the ruin store is created on first use) — not
  re-tested on a copy of a 0.6 world in this workstream.

## Stage 7H habitats and stations (workstream checkpoint, not a release) — 2026-12-05/06, this sandbox (4 cores, 15 GB shared with other workstreams, no GPU: Mesa llvmpipe under Xvfb, no sound)
Hand-built rooms, furniture, room purposes, station services, solar flares and meteor showers, and Odyssey lighting.
Design in `docs/STAGE7_HABITATS.md`; DECISIONS 84–87. The evidence is kept in three groups: **automated** GameTests,
a **dedicated-server** run of the dev server with real chunk unloading, and **real-client** screenshots with the text
check. Nobody played, and no production JAR was built (workstream rule).

### GameTests — `./gradlew build runGametest --max-workers=2`
**264/264 passed** (2026-12-06; 257 before 7H + 7 new) on this branch, which contains the latest `claude/bold-maxwell-qebtye` (788885c: 7F wildlife on top of 7G automation); final run after every fix below. New: `HabitatGameTests` (7, structure `automation_field`):
- **Sealing.** A hull shell seals by itself (75 blocks). A broken wall opens it and the leak is found at the gap. A
  Pressure Window closes it again. An opened Airlock Hatch unseals it.
- **Saved state.** The room's state survives a save and load.
- **Old data.** A habitat store written before 7H loads unchanged, as does a vessel record without "Look". The
  Odyssey looks cycle.
- **Purposes.** They follow the furniture.
- **Events.** A survival player gets a warning before the event. In the open the dose is 4/s; under a roof or in a
  lined habitat it is 0; an unlined habitat cuts it.
- **No events** without players or with the game rule off.
- **Meteors** never break or place blocks and never land within 4 blocks of a habitat. A strike hurts a pig standing
  in the open.

`ProgressionGameTests` audits every new item: 0 unobtainable. `check_lang.py` reports 0 missing keys.

### Dedicated server — `./gradlew runHabitatCheck` (new `HabitatWorldCheck`, fresh world, seed 7070, port 25770) → **29 PASS, 0 FAIL**, 501.5 s
The check builds a room on the real Moon at (1200, 65, 1200), then runs the events and the away period on the
server's own clock. A fake player stands at the site.

| step | result |
|---|---|
| seal | the controller sealed it by itself: 73 blocks of air (the inside minus full-block machines), capacity 730 O₂; "Four Walls and Air" awarded to the player nearby; quarters and laboratory recognised |
| fill | 16.1 s from a 4,000 O₂ tank; the room gained 730 and the tank lost 730 (only moved) |
| breach | a wall broken: UNSEALED, leak found exactly at the gap, air 730 → 232 in 4 s, distributor SEALED_BREACH (valves shut) |
| close | a Pressure Window in the gap: sealed again, refilled in 13.0 s |
| solar flare | warning 59.9 s, then active 90.0 s. The Solar Panel made 15 E/t during the warning and 0 during the flare, then came back. Dose over 20 s: +20 in the unlined room, then −21 with Radiation Lining fitted. "Behind the Shield" awarded |
| meteor shower | warning 90.0 s; 15 impacts near the player in 60 s; 11,866 blocks in the 48 × 48 area before and after; the room untouched |
| away | the player went to the Overworld and the room's chunk unloaded 2 ticks later. 120 s away: air 730 → 730, tank 2,607 → 2,607, event clock 338 → 338 s |
| back | the room was still known and sealed; with the player back the clock ran again (338 → 348 s) |
| game rule | `starhavenEnvironmentalEvents false` stops the clock |

The full report is in `docs/screenshots/stage7_habitats/habitat-server-report.txt`.

Earlier runs failed in three ways; each was a fault in the harness or a real bug, and each is fixed:
- **Air volume bound.** The volume check expected 75, but furniture does not take air, so a real room holds 73. The
  bound is now 70–75.
- **Conservation baseline.** The check read the baseline after filling had begun.
- **Chunk never unloaded.** This took 6,000 ticks with no unload. Diagnosis: an `unknown` chunk ticket was renewed
  every tick by the check itself, through `level.getBlockEntity`, which loads the chunk. The check now uses
  `getChunkNow`. There was no mod-side cause.
- **Real bug (mod).** Sealing a room awarded nothing, and an else-if chain swallowed the "closed again" log. Both are
  fixed in `Rooms.check`.

### Real client — `xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runHabitatShots` (dev client, `-Xmx1400m`)
Setup: marker `build/habitatshots/habitat-shots`; world `saves/habitat`, a copy of the check's world.

The run builds a Moon base at y 160:
- an L-shaped room of the new panels with a window wall and frame pillars;
- a glass-roofed greenhouse wing and an airlock of two hatches;
- quarters and a laboratory (bunk, chair, cabinets, Science Desk, Research Station, Display Case);
- real life support.

22 images are in `docs/screenshots/stage7_habitats/`:
- outside by day and night, and the window wall and greenhouse roof;
- inside: quarters, laboratory, greenhouse, windows, night, the Display Case;
- an opened wall's leak trail, with the controller showing the room open;
- a real flare's HUD banner, warning and active, and the meteor warning;
- `meteor_impact`: a strike called directly by the harness during the warning, so it shows the smoke puff, not a
  falling meteor;
- the room screen from the controller and from the Science Desk at 1280 × 720, GUI 2 and 3.

**Text check** (`TextAudit` on both screens):
- Coverage: 854 × 480 to 2560 × 1440, every GUI scale, English and the +40 % pseudo-locale; 52 combinations.
- Result: **0 violations** (`docs/screenshots/stage7_habitats/habitat-audit-report.txt`).
- How it got to 0: the first run found 22 violations.
  - **No narration (20).** `ScrollBox` gave no narration when its children were plain layout columns. It now reads
    the nodes inside them; this is a shared framework fix.
  - **Low contrast (2).** At GUI 4 in pseudo-locale, a whole section was taller than the scroll box and overflowed
    its frame. The screen now scrolls one card per purpose or line.

By eye, the review found and fixed two more problems:
- The event banner overlapped the hint card on narrow screens. It now sits in the Mars storm banner's place, and
  moves below that banner when both show.
- Three lines read badly: "1 people", a one-module "joined" line, and the next-event sentence.

Runner fixes:
- The generic `ClientShots` plan now stands down for `habitat-shots`.
- `HabitatShots` closes the first-launch accessibility screen itself.

### Not tested (honestly)
- **Room ↔ prefab port joining.** This is the code path that opens a prefab's port into a room. It has had code
  review only; no test or play session ran it.
- **Repair-bay mending.** Tested as a lookup (which Docking Port has a bay) and by its constants. No docked craft was
  actually mended in a test.
- **Odyssey lighting themes.** Covered by GameTests (record and cycling) only. There is no screenshot, because the
  shot world has no commissioned Odyssey.
- **Observation deck's orbit rule.** Running a telescope under a roof in orbit was not tried for real. The GameTest
  server has no orbit dimension, and the server check stays on the Moon.
- **Other environments.** No production JAR on a dedicated server, no Sodium/Iris, no Distant Horizons for 7H (dev
  server and dev client only).
- **Migration.** No older world was opened. 7H changes no saved meaning (data version stays 4, decision 84). Loading a
  pre-7H store is covered by `habitatDataFromBefore7HLoadsUnchanged`.

## Stage 7F wildlife, farming, cooking, potions, discovery log (workstream checkpoint, not a release) — 2026-12-05, this sandbox (4 cores, 15 GB shared with other workstreams, no GPU: Mesa llvmpipe under Xvfb, no sound)
Design and numbers: `docs/STAGE7_WILDLIFE_FOOD.md`. Evidence kept apart: **automated** (GameTests on the dev server,
the creature check on a dev dedicated server), **real-client screenshots** (dev client under Xvfb) and the **GUI text
audit**. Nobody played; no production JAR was built (workstream rule: no release JARs).

### GameTests — `./gradlew build runGametest --max-workers=2`
**257/257** after merging `claude/bold-maxwell-qebtye` at c2099ed (adds 7G automation); 242/242 after the merge at
2d227ce (7A render, 7D equipment) and again on that tree after the screenshot-harness and discovery-log fixes; 226/226
before any merge.
The first run (before the merge) failed 6: saplings reported unobtainable by the progression audit (the audit rolled
leaf tables too few times for a 1-in-20 sapling: rolls are now `max(6, 120 / states)`), a test calling
`runLightUpdates()` off-thread (now waits for the light engine instead), a shade-plant test reading light 15 before the
roof's light settled, an empty loot stack counted as air, and Quillguard tested against a freshly spawned player who
is invulnerable for 60 ticks (now struck after 80 ticks). New: `WildlifeGameTests` (15): temperament mix (42 species: 27
passive, 9 neutral, 3 territorial, 3 hostile hunters; every hostile on MONSTER, none on Peaceful, no rare hunter); a
neutral Mossback herd leaving the player alone until one is hit, then taking the attacker as its foe and fighting back; a Thornmaw warning first and
striking only when the player stays; a Gloomstalker attacking on sight and kept off by a lit torch in hand; Hushed
Step not noticed; Quillguard pricking a real attacker; every species' loot table rolled against its declared drops;
alien plants spreading by bone meal only to their liking (sun, shade, warm, cold, wet, under water, hanging); alien
crops ripening on Overworld farmland; all six saplings growing their trees (2×2 Glowwood the giant one); all 11 Galley
recipes cooked in a real Galley block entity (bowls used, output stacked, blocked with a reason); all 14 brewing steps
through vanilla's `PotionBrewing`; the discovery log (seen/known/unknown per category, 7E content absent, "show
missing"); the Odyssey Galley anchor. `ProgressionGameTests` audits every new item: 556 Starhaven items, 548 survival
items, **0 unobtainable** (after the c2099ed merge). `check_lang.py`: 0 missing keys. `check_ids.py` against the 0.5.1 JAR: every id shipped
before is still registered. `NyxGameTests`/`ElysianGameTests` were adjusted to the new temperaments (the Gloomstalker
is now a hunter, the Duskhorn a neutral herd).

### Creature check — `./gradlew runCreatureCheck --max-workers=2` (fresh world each run, dev dedicated server, port 25677)
Extended for 7F: 16 legs over all wildlife worlds (Viridia by day and night, Neridia, Aetheris, Vulkar, Europa, Zephyria,
Aurora day/night, Pelagia, Ferrus, Tempest, Infernum, Noctis, Glacius, Umbra), each 60 s of natural spawning with the
species counts and a temperament total, plus two farming beds (a sunpod crop, a sapling and an alien plant under the
same light and 600 random ticks) on the Moon and in the Overworld.
- Run 1 (before the density change): **31 Scorchbacks** within 128 blocks of Infernum's centre — far too many for a
  hunter. Hunter densities were cut (Scorchback ≤ 2 per 80 blocks, Riftcrawler and Gloomstalker ≤ 1 per 80).
  Temperaments seen: passive 324, neutral 80, territorial 13, hostile 57. FAIL: two Cloudbells at y 31 outside their
  island band (a Stage 5 check; Cloudbells are unchanged by 7F).
- Run 2: Scorchbacks 10; temperaments passive 302, neutral 61, territorial 15, hostile 25. FAIL: Viridia by day had no
  animals after the first 60 s and 2 of 3 night walkers stood off their ground (Stage 5 checks; seed and lag dependent).
- Run 3 (merged tree, 969 s): **511 PASS, 1 FAIL** (a Shardwing at y 92 outside its island band, Stage 5 check, Shardwing
  unchanged). Temperaments seen: **passive 313, neutral 72, territorial 17, hostile 28** (hostiles: Scorchback 13 on
  Infernum, Gloomstalker 8 on Noctis, Riftcrawler 7 on Umbra). Farming: Moon — sunpod age 0 after 600 random ticks at
  light 15, sapling and plant refuse with "no air"; Overworld — sunpod age 7 (ripe), sapling and plant grow. Server
  3.6–7.5 ms/tick on every leg.
Reports kept: `build/creaturecheck/creature-report.txt` (run 3).

### Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runWildlifeShots --max-workers=2`
Dev client under Xvfb, `-Xmx1400m`, marker `build/wildlifeshots/wildlife-shots`, `saves/wildlife` = a copy of the creature
check's fresh world; the harness (`WildlifeShots`) builds an Overworld farm (alien crops on farmland by water, alien
flowers on grass, trees grown from the six saplings by their real growth code, a nursery row, a Galley) and stages
creatures on their own worlds. Five runs: the first was taken over by the generic `ClientShots` plan (it now yields to
`WildlifeShots`) and skipped the Galley screen; the second shot the farm before the lagging server had built it (shots
now wait until every queued server action has run and the client has meshed the chunks around the camera) and showed
hints, toasts and a tooltip over the inventory (now hidden: GUI off, toasts cleared, cursor parked); the third placed
the farm on a hilltop so it floated (the harness now picks the flattest dry site of nine and banks it into the land);
the fourth and fifth are the kept set (16 shots, `docs/screenshots/stage7_wildlife/`): the farm by day, close up and
at night; the Galley cooking a Grazer Stew (47 %) and the Frontier Chili recipe with a missing ingredient; foods,
drops, potions, saplings and the Galley in the inventory (plus a 3× crop of the icons); the discovery log (Lifeforms,
"show missing", Plants, Geology with a 7C landform); Scorchbacks on Infernum, a Riftcrawler on Umbra (hunting and
idle), a Gloomstalker on Noctis, a Mossback herd on Viridia, Slag Beetles warning on Infernum. Fixed from looking at
them: the log's "not met yet" rows used the vanilla barrier icon (a red no-entry sign) — now a quiet padlock.

### GUI text audit — `xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runGuiShots -PguiOnly=wildlife --max-workers=2`
Real client, 4 window sizes × GUI scales 1–4 × en_us and the +40 % pseudo-locale (26 checks per screen). Run 1:
`menu_galley` **0 violations**; the discovery log 82 violations in 4 of its 10 cases, all CONTRAST: a not-yet-found
row's dim text on the lighter selected/hovered row (3.95:1; 1.00:1 under the hover band). Fixed (full-strength text on
the selected or hovered row). Run 2: all 10 discovery-log cases (Lifeforms, Plants, Geology, Worlds, Science, each plain
and "show missing") **0 violations in 260 checks**; the Galley did not open in run 2 (the staging step timed out while
another workstream's client was running on the machine; the Galley screen is unchanged since run 1, so its run-1 result
stands, but it was not rechecked). Report: `build/guishots/gui-audit-report.txt`.

### Not tested
- No production JAR, no production dedicated server and no real player in this workstream (release testing comes later).
- No migration test: 7F adds ids and player discoveries only (no saved meaning changed, no data version bump).
- Fights were checked by GameTests and staged screenshots, not played; the hunters' feel (speed, reach) is untested by
  a person.
- The Odyssey Galley was checked at its anchor by a GameTest, not seen in a real client on a new Odyssey.

## Stage 7G industry and automation (workstream checkpoint, not a release) — 2026-12-05, this sandbox (4 cores, 15 GB shared with other workstreams' servers and clients, load average up to ~19, no GPU: Mesa llvmpipe under Xvfb, no sound)
Seven machines (Crop Harvester, Excavator, Transfer Node, Sorting Hub, Storage Vault, Induction Furnace,
Auto-Fabricator) and the fusion-pellet rebalance; design in `docs/STAGE7_AUTOMATION.md`, DECISIONS 81–83. Evidence
kept apart: **automated** GameTests, a **dedicated-server** run with real chunk unloading, **real-client** screenshots
and a text/slot check. Nobody played.

### GameTests — `./gradlew build runGametest --max-workers=2`
**242/242 passed** (227 before 7G + 15 new) after merging `claude/bold-maxwell-qebtye` at 2d227ce (7A-render), with the
pellet rebalance and the final screens (an earlier run with 14 of the tests, before the pellet change: 241/241).
New: `AutomationGameTests` (15, structure `automation_field`), every one an exploit or
rule check — the list with what each proves is in `STAGE7_AUTOMATION.md` ("Exploit tests"): duplication (machines
broken mid-run, hopper/node races, a closed ring of four nodes moving 150 items for 20 checks, two players' menus on
one stack), free power (battery drain compared with each machine's own energy count), unloaded production and
catch-up (block entities saved, removed for 120 ticks, restored: identical, then at most 10 ticks of work in 10 ticks),
invalid extraction (vanilla furnace fuel, sided machine slots, the hub never emptied), the Excavator's rules (placed
blocks and their neighbours, chests, fluids, bedrock, built blocks, a stand-in protected area, finite ground), the
Auto-Fabricator's unlock check and all-or-nothing parts, and every status having a chip word and a sentence.
`ProgressionGameTests`: the seven new items survival-obtainable, 0 unobtainable. `check_lang.py`: 0 missing keys.

### Dedicated server — `./gradlew runAutomationCheck` (new `AutomationWorldCheck`, fresh world, seed `starhaven-7g-automation`, port 25761, view/simulation distance 6) → **ALL PASSED**, 500 s
A site built by the check on real ground: an Excavator (5 × 5) into a Storage Vault, a Transfer Node to a Sorting Hub
over four barrels and an Induction Furnace (64 raw iron stocked), a Crop Harvester over 80 ripe wheat/carrots, 8
Battery Banks and no generator. A fake player stands at the site (normal player chunk tickets, no forced chunks).
Two identical fresh-world runs gave the same numbers:

| 5 minutes running | result |
|---|---|
| energy | 417,942 E used (69.7 E/t average), all out of the banks, nothing generated |
| Excavator | 603 blocks dug (120.6 / min), 215,760 E (358 E per block); left 19 blocks as built/not natural, 0 by fluids; gave cobblestone 443, gravel 121, dirt 27, flint 12 |
| Transfer Node + Sorting Hub | 602 items out of the vault, 602 sorted (120.4 / min): stone 590 to its barrel, the rest 12 |
| Induction Furnace | 59 smelted (11.8 / min, input-limited by 64 raw iron), 41.3 XP kept for the taker |
| Crop Harvester | 60 ripe plants picked in its first sweep (12 / min averaged; nothing re-ripened within 5 minutes); 42 wheat, 78 seeds, 49 carrots in its chest, every plant replanted |

Conservation: every item the hub sorted plus the 64 stocked raw iron was found in a barrel or the furnace (666 =
602 + 64). A block placed by hand inside the pit was recorded and never dug. **Unloading:** the player left, the site
unloaded 3 ticks later, the pit's chunk was dropped from memory and read back from disk (a new chunk object). After
120 s unloaded every counter (blocks, items moved, sorted, smelted, plants, energy) was exactly where it stopped
(difference 0) and the banks held the same 541,974 E: no production while unloaded and no catch-up. The placement
record survived the reload; the minute after reload dug 114 blocks (normal 120: no burst).

### Real client — `xvfb-run -a -s "-screen 0 2560x1440x24" ./gradlew runAutomationShots` (dev client, `-Xmx1400m`)
Marker `build/automationshots/automation-shots`, world `saves/automation` = a copy of the check's world. The run builds
a yard at y 210 with every machine twice (idle and working) and photographs them, the excavator's area outline and
preview, the harvester's field and the yard at night, then every screen at 1280 × 720 GUI 2 and 3 (working and idle;
the Auto-Fabricator's Blueprints tab too) → 50 images in `docs/screenshots/stage7_automation/`. **Text and slot
check** (`TextAudit` + a new slot-layout check: every shown slot inside the window, on no other slot and under no text)
on all 8 screens at 854 × 480, 1280 × 720, 1920 × 1080, 2560 × 1440, every GUI scale vanilla allows, English and the
+40 % pseudo-locale: 208 combinations, **0 violations** (`docs/screenshots/stage7_automation/automation-audit-report.txt`).
The first runs found 29 text violations and, by eye, four layout faults at 427 × 240 GUI px (Sorting Hub and Transfer
Node inventories below the window, the vault grid drawn over its filter, the harvester's output over the power bar);
all fixed (compact side-by-side layouts) before the final run, and the slot check was added so they would be caught.
Runner fixes on the way: the generic `ClientShots` plan now stands down for `automation-shots`; the first-launch
accessibility screen needs `options.txt` with `onboardAccessibility:false` in the run directory; the camera player is
kept hovering (a loaded server lagged 18 s behind and the player fell).

### Not tested (honestly)
- Production JAR on a dedicated server, Sodium/Iris, Distant Horizons: not run for 7G (dev server and dev client only).
- Real players: nobody played; rates and costs are set from the numbers above, not from play.
- Stage 7E protected arenas: 7E is not merged here; the `ExcavationRules.protect` hook is tested with a stand-in area.
- Migration: 7G adds a chunk attachment and new block entities only; no older world was opened with it (blocks placed
  before 7G are not in the placement record — documented limit).

## Stage 7D equipment (workstream checkpoint, not a release) — 2026-12-05, this sandbox (4 cores, 15 GB shared with other workstreams, no GPU: Mesa llvmpipe under Xvfb, no sound)
Six craftable equipment families (35 items) and a suit-sealing kit. **Names, looks, abilities and numbers are spoilers**
and are recorded only in `docs/spoilers/STAGE7_SPOILERS.md` (equipment section, with the balance table against
Netherite); spoiler screenshots in `docs/screenshots/spoilers/equipment/`. Evidence kept apart: **automated**
(GameTests on the dev dedicated server) and **real-client screenshots** (dev client under Xvfb). Nobody played.

### GameTests — `./gradlew runGametest --max-workers=2`
**227/227** after merging `claude/bold-maxwell-qebtye` at 7072232 (7C planetary purposes, 7B GUI pilot; `./gradlew build
runGametest --no-daemon`); 221/221 after the merge at b964d01; 213/213 before any merge. One earlier run
on the merged branch failed `stage3gametests.marsregionsandterrain` (a per-chunk timing budget, 17.4 ms, at load
average ~15 from other workstreams' clients) and passed on the rerun; not related to 7D. New: `EquipmentGameTests` (16):
vanilla tags/enchantability/repair material for all 35 items; every applicable vanilla enchantment accepted (326
item/enchantment pairs), inapplicable ones refused, the enchanting table offers enchantments at level 30, exclusivity
(Fortune/Silk Touch, Protection kinds, Depth Strider/Frost Walker) and an anvil refusing an exclusive book; anvil repair
of all 35 items with their material (a quarter per item, levels charged); Mending from real experience orbs; armour,
toughness and knockback values on a player; full-set bonuses switching on with the fourth piece and off with one
removed; protection points per piece against the right damage only, real fall damage on a wearer reduced exactly as
computed and capped at vanilla's 80 % with Feather Falling IV; the tool abilities against the real loot tables and
game mode (no extra drops: 600 Fortune III breaks compared with a diamond pickaxe's raw drops, Silk Touch and sneaking
respected; area work paying durability per block and refusing harder blocks and block entities; under-water mining
speed computed by `Player.getDestroySpeed` with the eyes really in water; on-hit and on-hurt effects; crop handling
taking its seed from the harvest; farmland); suit sealing through the real data-driven smithing recipe (enchantments
and damage kept, wrong pieces/vanilla armour/double sealing refused, modules carried over), unsealed armour never a
suit and holding no oxygen, a sealed set's capacity equal to the plain spacesuit's, modules installing and the
three-module limit; recipes taught by picking up each family's material; and a balance table written from the items.
`ProgressionGameTests` now also asserts every equipment item (and the kit) is survival-obtainable, never before its
material (after the 7C merge: 523 Starhaven items, 0 unobtainable).

### Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runEquipmentShots --max-workers=2`
Dev client under Xvfb (software rendering), marker `build/equipmentshots/equipment-shots`, a copy of a flat test world as
`saves/equipment`; the harness builds its own stage. **48 screenshots** per run, in three runs: the first was useless (the
generic `ClientShots` plan also ran on the `starhaven.clientshot` flag and took over the camera; `ClientShots` now
yields to `EquipmentShots` like it does to `VehicleShots`), the second was cut off by another workstream's `gradle --stop`
after 22 shots, the third (and a fourth on the merged branch at 7072232) completed: armour on a player model from the
front, side and back, the six families side by side, held items in first and third person, every icon in the
inventory, and a real Smithing Table sealing a helmet (log: `sealed=true`). A tooltip that ran off the screen at GUI
scale 2 was split into two-line entries and checked in the last run. The shots are spoilers: they are in
`docs/screenshots/spoilers/equipment/` (34 kept) and described in the spoiler doc, not here.

### Not tested (honestly)
- Nobody played with the equipment; whether the trade-offs feel right needs players.
- No production-JAR dedicated-server run in this workstream (GameTests run on the dev dedicated server; the common code
  references no client class — the only client code is the handbook gate in `client/screen`). Left for 7J.
- No Sodium/Iris/shader run of the armour; no multiplayer join (armour seen by another player).
- Only one tooltip (an armour piece) and no PDA chapter were screenshotted; all text is checked by `check_lang.py` (0 missing keys) and tooltip lines are capped at 80 characters by the generator.

## Stage 7A-render — Distant Horizons and Complementary Shaders, 2026-12-04/05
Sandbox without GPU (Xvfb + Mesa llvmpipe), production clients, Fabric API 0.116.18, Sodium 0.8.13, Iris 1.8.14-beta.1,
Distant Horizons 3.3.3, Complementary Reimagined/Unbound r5.10.1 (Modrinth). Details: `SHADERS.md` → *Distant Horizons*,
`COMPLEMENTARY.md` → *How it was tested*.
| Check | Result |
|---|---|
| DH: ocean during journeys | **reproduced** in the transit lane (`vessel_interiors`, x/z −3,000,000) without a shader pack: a water plane at y −64 from DH's rough-surface generator (sea level −63 of a layerless superflat), stored in DH's database and back on every visit |
| DH after the fix (`compat.dh`, soft dependency) | log `[dh] … void dimension, Distant Horizons generates empty LODs` for earth/lunar/mars orbit and vessel interiors (build before the 7C merge; since 7C only Earth orbit and the interiors are superflat, re-checked on the merged build 2026-12-05: `[dh]` lines for `vessel_interiors` and `earth_orbit` only, lunar/Mars orbit now use the noise void generator and are left to DH); lane: no LODs (stale water hidden); fresh Earth-orbit area after 3.5 min of generation: no water; Jupiter orbit (noise void) had no water before either; no LODs of the previous dimension after a dimension change (frames 0.5–9 s after a teleport) |
| DH with a shader pack | not re-run after the fix (the fix is independent of the pack; the 0.6.0 DH + Starhaven Shaders checks in `SHADERS.md` still apply) |
| Complementary before/after, 14 scenes | before: Overworld clouds over the Moon, orbits, Mars, Erebus, Tempest, Titan and the lane; grey sky patches; black skies on worlds with air. After: none of these (`docs/screenshots/stage7_complementary/`) |
| Recommended settings | Light Shaft Quality OFF removes the vacuum haze (Regular mode does not); Sun/Moon Style Reimagined removes Unbound's second sun (Overworld, Viridia, Moon) |
| No shaders / Starhaven Shaders 0.6.0, old vs new JAR | unchanged (Moon, Earth orbit, Aurora, Viridia) |
| Shader compile/link errors | 0 |
| `./gradlew runGametest` | 190/190 before the merge of 7A-core/vehicles, 197/197 after, **211/211** after merging 7B/7C (base 7072232) |
| `./gradlew runSelftest7h` (fresh world) | **ALL PASSED** (17 PASS lines; on the build with 7A-core/vehicles merged, before 7B/7C) |
| Not tested | real GPU, Windows/macOS, DH 3.4.0, DH + Complementary together after the fix, DH on a dedicated server after the fix, methane lakes up close with Complementary, a real shuttle journey with DH (the lane was reached by teleport to the same coordinates and dimension) |
## Stage 7C — planetary purposes (workstream 7C, checkpoint, not a release), 2026-12-05
This sandbox: 4 cores, 15 GB shared with other workstreams, no GPU (Mesa llvmpipe under Xvfb), no sound. Every run below
was real (dev dedicated server or dev client); nothing was simulated except where said.

### GameTests — `./gradlew build runGametest --max-workers=2`: **203/203 passed** on the 7C branch; **211/211 passed**
after merging `claude/bold-maxwell-qebtye` (cfb32c3: 7B machine models and GUI pilot), build successful;
`check_ids.py` against `starhaven-0.6.0-stage6.jar`: every id shipped before is still registered; progression audit
487 items, 479 survival items, **0 unobtainable**, 947 rules (272 world blocks, 46 loot tables, 226 blueprints)
New `PlanetaryGameTests` (6): the Orbital Collector in a stand-in Mars orbit (wrong place → no power → `working_carbon`,
**one coal after exactly 1,200 ticks**); every orbit has its own catch, ≥ 1 min per item, none on a surface; every
`GeologyTable` feature is registered and present in every listed biome at its step, and **no orbit biome carries an ore
feature**; **a mineral chamber keeps an iron vein whole and wrapped in rock** (real carve at a far chunk: > 200 blocks of
cave air, all 8 ore blocks kept, no ore face open to air); **every planetary material has ≥ 2 distinct uses** (writes
`material-uses.txt`; the first run failed on `raw_ferrite/rhenium/iridium/infernite`, which only smelt into their
ingots — they were taken off the list, their ingots are on it); a plume cluster breaks into a plume crystal by hand.
The progression audit learned the Collector's catches and the wreck loot tables (first run: "the audit knows where loot
table chests/orbital_wreck_elysian_orbit is found" failed → fixed): **0 unobtainable**. `marsBiomeFeatureOrder` (all
Starhaven biomes sorted together) passes with the 29 new features. `check_lang.py`: 0 missing keys.

### World generation — `./gradlew runGeologyCheck` (new `GeologyWorldCheck`, fresh world, seed 20261201)
Every world with 7C features generated for real, 17×17 chunks (289; 361 decorated) round chunk 40,40, each feature's
tries/placements and time counted (`-Dstarhaven.geologystats=true`), the blocks counted in the inner 15×15. **All checks
passed** (155 s). Placements in the 289-chunk area, time per try, and the share of generation time:

| world | features: placed (ms per try) | 7C cost per chunk | generation per chunk |
|---|---|---|---|
| Moon | lava tubes 32 (1.79), ilmenite outcrops 40 (0.33) | 0.24 ms (0.1 %) | 201 ms (the Moon's own terrain) |
| Mars | hoodoo clusters 27 (0.59), arches 25 (0.58), hematite beds 45 (0.24); glacier caves 8 in 121 polar chunks found 2,130 blocks out (1.81) | 0.20 ms (0.4 %) | 45 ms |
| Mercury | melt sheets 63 (0.19), hollows caverns 32 (1.49) | 0.21 ms (1.2 %) | 17 ms |
| Venus | fumaroles 79 (1.29), lava tubes 31 (1.26) | 0.51 ms (1.5 %) | 34 ms |
| Titan | methane caves 42 (2.46), ice-spire clusters 27 (0.34), arches 8 (0.28) | 0.42 ms (2.4 %) | 17 ms |
| Enceladus | sea pockets 60 (2.30), penitente fields 105 (0.41), ice arches 30 (0.30), plume frost 11 (every chunk tried, 0.03) — **1,041 plume crystal clusters**, 19,543 water | 0.70 ms (3.6 %) | 19 ms |
| Europa | penitentes 74 (0.32), chaos rafts 64 (0.28) | 0.15 ms (0.3 %) | 58 ms |
| Glacius | crystal caverns 32 (1.20) | 0.13 ms (0.6 %) | 21 ms |
| Umbra | graviton vaults 26 (0.69) | 0.06 ms (0.4 %) | 16 ms |
| Vulkar | basalt column fields 61 (0.18), lava rifts 44 (0.84) | 0.21 ms (1.4 %) | 15 ms |
| 6 staging orbits | 7 derelict satellites each (≈ 0.2 ms); **0 ore blocks** in every orbit area | 0.005 ms | 7 ms |
| Viridia (trees) | 256 parasol stems, height 3–16 (mean 8.3, sd 3.4; 17 at 3, 6 at 16), 154 side-branch blocks | — | 18 ms |

The cost of the new features is 0.06–0.70 ms per generated chunk (0.1–3.6 % of chunk generation); MSPT is otherwise
unaffected (they run only while land is generated; nothing ticks). Chunk generation was not timed on a quiet machine
(other workstreams were building).

**Ore counts unchanged (A/B)** — the same seed generated with the features switched off (`-PgeologyOff`), vanilla-resource
ore blocks in the same 15×15 chunks:

| world | off | on | | world | off | on |
|---|---|---|---|---|---|---|
| Moon iron / copper | 17,895 / 17,246 | 17,859 / 17,207 (−0.2 %) | | Mars copper / redstone | 17,743 / 7,518 | identical |
| Mercury gold / iron | 4,651 / 17,201 | 4,630 / 17,145 (−0.5 / −0.3 %) | | Venus gold / redstone | 4,541 / 6,358 | 4,533 / 6,357 |
| Titan coal | 36,341 | 36,360 (+0.05 %) | | Enceladus emerald | 478 | identical |
| Europa lapis / copper | 1,798 / 12,724 | identical | | Glacius iron / emerald | 14,783 / 606 | 14,737 / 604 (−0.3 %) |
| Umbra diamond / redstone | 1,392 / 6,127 | identical | | Vulkar gold / redstone, Viridia coal / emerald | — | identical |

The first version (chambers before the ores) cut 1–3 % (Moon −1.1/−1.3 %, Glacius −2.3/−2.8 %, Enceladus −2.7 %); chambers
now run after the ores and keep every vein inside a coat of rock (GameTest above). The remaining ±0.5 % is decoration
order across chunk borders (a vein started in a neighbouring chunk that is decorated after a chamber cannot grow into its
air; on Titan one grew into a spire). The first runs also found Europa's surface features never placed (its biomes are
layered: the feature's origin was in the ocean biome → a `heightmap` placement before the biome filter fixed it) and lunar
and Mars orbit never decorated (a flat void generator decorates only the void biome → both now use `orbit_void`).

**Older world (migration)** — a copy of the 0.5.0 grand-tour world (`build/selftest7/world`, main checkout) opened by the
same dev server with the 7C code, area at chunk 300,300 (never generated in it): **all checks passed**, every feature
placed in the old world's new chunks, wrecks in all six orbits; the world's `level.dat` now holds the `orbit_void`
generator for lunar and Mars orbit (the game took the mod's definition on loading). No error, no saved data changed by
7C (no new stores, no migration needed).

### Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runGeologyShots` (dev client, `-Xmx1600m`)
On a copy of the geology-check world, spectator camera at positions the check recorded, every chunk round the camera
loaded and rendered before the shot. **Underground scenes have Night Vision on the camera** (chambers are unlit: without
a light source a player sees black — a helmet lamp or a torch is needed). The collector scene is harness-built (a floor,
the collector and four solar panels in lunar orbit). 29 public shots in `docs/screenshots/stage7_geology/`, the six
wrecks in `docs/screenshots/spoilers/`. Reviewed and fixed before publishing: the first Titan spire clusters stood mostly
in methane lakes (one stubby spire: taller spires, more per cluster; the published shot is a cluster on land), Mercury's
melt sheets were scattered mounds (outcrops are now low wide sheets), Venus fumaroles were mostly crust noise (wider
crack, less crust), arches were shot end-on (the camera now finds the span's axis and looks across it), the plume-frost
camera stood in a fissure wall (now above the rim). Not changed (judged acceptable): the wreck is the same design in
every orbit (accent colour differs), Europa's chaos ice has a striped texture (the block's own), Mars arches are low
and wide.

### Not tested / known gaps
- No survival player walked into a chamber, mined a plume cluster in a real session or ran a collector for an hour
  (GameTests and the harness cover the rules; the collector's lit model was shot, its catch counted in a GameTest).
- No production-JAR dedicated server run for 7C alone (the dev server ran the code; the release round is 7J's).
- Old worlds were checked on one 0.5.0 copy, not on a 0.6.0 world.
- Chunk-generation time was measured on a busy shared machine.

## Stage 7B machine model pilot (workstream checkpoint, not a release) — 2026-12-04, this sandbox (4 cores, 15 GB shared with four other workstreams, no GPU: Mesa llvmpipe under Xvfb, no sound)
Five representative machines rebuilt as real models (`tools/art/generate_machine_models.py`, rules in
`STAGE7_ART_DIRECTION.md`): Battery Bank, Oxygen Generator, Fusion Reactor (2 × 2 × 2 multi-block), Wind Turbine
(1 × 3 × 1 multi-block), Fabricator. Evidence kept apart as usual: **automated** (GameTests), **real production
runs** (release-built JAR on a plain Fabric dedicated server; production client with Sodium + Iris + shaders driven by
xdotool), **real-client screenshots** (dev client under Xvfb, `runMachinePilotShots`). Nobody played.

### GameTests — `./gradlew runGametest`
**198/198** (190 before + 8 new in `MachineModelGameTests`) three times during the round; after merging the branch at
65755e1 (7A core + vehicles): **205/205**. The new tests:
- `shapedMachinesHaveShapesPerFacing` — every pilot block has a non-empty shape inside its cube for each facing, does
  not occlude neighbours, a lopsided shape turns with the block, every multi-block cell and compact form has a shape.
- `fusionReactorNeedsItsFullFootprint` — a real item placement (fake survival player) fails with one cell blocked
  (nothing placed), succeeds when free: controller assembled, 7 parts with the right index and facing, extends right
  and back.
- `windTurbineNeedsItsColumnAndBladeSweep` — blocked blade sweep → not placed; free → foundation + mast + nacelle.
- `breakingAnyPartDropsTheMachineOnce` — a survival player with a pickaxe breaks the top back part: all 8 cells empty,
  **exactly 1** reactor item and its **3** pellets dropped; breaking the controller: 1 drop; removal without breaking
  (`removeBlock` on a part, as a command/explosion/mod would): 1 drop; creative: no drop.
- `oldSingleBlockMachinesMigrateSafely` — Stage 6 reactor data (5 pellets, 123,456 E charge, counters) loaded into
  compact controllers: with free air → assembled, 7 parts; with a wall behind → kept compact, nothing placed; contents
  and counters identical, the marker saved; turbines likewise (open → assembled, roofed → compact); a code-placed
  controller is never migrated.
- `indicatorsFollowRealContents` — Battery Bank charge 4 / 2 / 0 segments as stored energy is set full / half / empty;
  the Oxygen Generator's water level follows the water it really took from a bucket; its buffer bars stay dark without
  power; the Fabricator works after a craft and parks after 60 ticks.
- `assembledReactorCoolsOnItsSidesAndPowersThroughParts` — ice against two sides of the 2 × 2 × 2 (touching part cells
  only) → coolant 2, running; a Battery Bank touching only a part is charged (power flows through parts); lit; the
  synced load step > 0.
- `turbineSpinsOnlyWithClearBlades` — in the open the turbine produces and its rotor step > 0; a block in the sweep →
  `wind_blocked`, output 0, rotor step 0, still assembled.

### Migration on copies of Stage 6 worlds — production dedicated server (built JAR + Fabric API, `nogui`)
Script: copy the world, start the server, `forceload` the chunk of every old machine (positions from
`tools/check/machine_census.py`), let them tick 25 s, `save-all flush`, stop, census again; then a second boot.
| World (a copy) | Machines written by Stage 6 | Result |
|---|---|---|
| main checkout `build/gametest/world` (history 0.3.5 … 0.6.0) | 27 Wind Turbines | 27 kept compact (each had a block in its column or sweep), 0 placed parts, 27/27 data identical + marker |
| a Stage 6 workstream's `build/gametest/world` (history 0.6.0) | 75 Fusion Reactors, 15 Wind Turbines | 15 reactors assembled (7 parts each), 60 kept compact, 15 turbines compact; 90/90 contents identical (items, Charge, Produced, PelletsUsed, On, Surge) + marker |
- Every decision logged once as `[migrate] fusion_reactor at x, y, z: assembled …` / `kept as the compact … (BLOCKED_BY_BLOCK at …)`.
- Repeated after the merge with the merged JAR on a fresh copy of the second world: identical counts (15 / 60 / 15).
- Second boot of the migrated copy: **0** `[migrate]` lines for machines (one-time), 0 errors.
- Not tested: a migration on a real player's survival base (only test worlds have Stage 6 reactors/turbines).

### Real client — `runMachinePilotShots` (dev client, 1280 × 720, GUI hidden, `-Xmx1600m`)
A showroom built at y 200 in a copy of the `compat` world: a daylight deck (each machine off and running) and a sealed
black room (running, no light but their own). Running is real: a charged bank powering the Oxygen Generator with a
water bucket in its slot; pellets, blue ice on two sides and empty banks for the Fusion Reactor (banks emptied before
each shot so it keeps running); open-sky Overworld wind for the turbine (the "off" one is under a concrete roof:
sheltered, no wind); a craft started at the Fabricator before each shot. Final set: **49 shots** on a fresh copy — for each machine front off, front/left/back/side running (close), 6–7 blocks
away, dark room close and far; the rotor close up twice a quarter second apart (running: turned; sheltered: identical);
the Fabricator twice while working; compact forms; the turbines at night; the item icons. In
`docs/screenshots/stage7_models_pilot/` (+ `contact_sheet.jpg`).
- Checked and fixed during the round (four iterations): the first harness run built the showroom on the Moon (the save's
  player dimension; fixed: always the Overworld); emissive faces were dull because the render-hint wrapper asked for a
  renderer before Indigo registered (fixed: asked when models bake); the reactor's plasma was hidden by the torus
  (torus lowered, vessel widened) and then washed out white (sheath drawn additively in dark violet); the Battery Bank
  read as a dark box (white top ring, narrower gauge slots); a glass roof did not shelter the "off" turbine (glass lets
  the sky through; now concrete — the `_off_rotor` / `_off_rotor_later` pair is identical, the running pair differs).
- Emissives: lit gauges, displays, lamps and plasma are full-bright in the sealed room; unlit ones dark.
- Item icons: `items_inventory` (GUI scale 4).

### Production client with Sodium 0.8.13 + Iris 1.8.14-beta.1 + Starhaven Shaders 0.6.0 (`prodClientShaders`)
The showroom world, chat commands typed with xdotool: `Using shaderpack: StarhavenShaders-0.6.0-stage6.zip`,
`render hints on (Fabric Rendering API)` (Sodium's implementation), 0 shader errors, 0 model or texture errors; the
deck by day (shadows on the machines), the turbines at night, the dark room. The only ERROR lines: the offline auth
key fetch, no sound device, and vanilla's "no data fixer" notices for mod entities.

### What each pilot model has, and an honest critique
| Machine | Geometry and state | Critique |
|---|---|---|
| Battery Bank | rubber feet, graphite plinth with labels, 4 graphite posts and a white top ring, louvred side covers, 4 bevel-rounded cells with collars and copper terminals, copper bus bar, rubber cable loom with orange ties, back junction box; per-cell 4-segment gauges and a status lamp follow `charge` 0-4 (stored energy) | reads as a cell rack; the cells are still a little grey in shade and the side vents are plain |
| Oxygen Generator | plinth, back cabinet with louvres, control cabinet (display, 4 px pressure dial, toggle), glass electrolysis cell with tie rods, steel and copper electrodes, gas take-off, water inlet with band, O₂ outlet with handwheel, lamps; water level 0-3 (bubbling animated strip while running) and O₂ buffer bars 0-3 follow its real contents | the strongest of the five; the dial is too small to read as a dial |
| Fusion Reactor 2×2×2 | tread deck, octagonal torus of 8 enamel magnet casings with copper windings, wide glass vessel with tie rods, plasma column (animated, emissive) or dark electrode, corner coolant risers with water bands feeding the torus, hazard-striped crown, fuel hopper, tilted control desk with display and lamps; BER plasma sheath pulsing with the real load step | reads as a reactor; the off/on difference is clear; the inside is busy from some angles and the compact (old-save) form is a half-scale copy with doubled texel density |
| Wind Turbine 1×3×1 | foundation with inverter cabinet (door, handle, vents, display), cable gland, flange, tapered mast with warning band, back ladder, yaw bearing, nacelle with grilles, tail vane, always-on aviation lamp, anemometer; BER rotor (hub + 3 pitched blades) whose speed follows the synced output and coasts down | good silhouette; the compact form is a third-scale miniature; blades are thick at this scale |
| Fabricator | toe kick, cabinet with drawers and pulls, control screen in a bezel, e-stop, worktop, heated print bed, 4 posts and rails, cable carrier, back service hatch and gland; parked gantry baked when idle, BER gantry + head with lit nozzle and sparks for 3 s after each craft | reads as a 3-D printer bench; the working screen content is minimal |

Not tested: a real GPU, Distant Horizons, Complementary, any other shader pack, multiplayer with two clients watching
the same rotor (the spin step is a block-entity update; a single integrated server was used).

## Stage 7B GUI pilot — framework, Oxygen Generator / Fabricator / Navigation, automated text check (workstream 7B-gui-pilot), 2026-12-04/05
Sandbox: 4 cores, 15 GB, no GPU (Mesa llvmpipe under Xvfb, screen 2560×1440), no sound device; shared with four other
workstreams (other clients ran in between; one of my runs was ended by SIGTERM at 22:21 and repeated; a third run on a
world already used twice opened none of the server-side menus — not explained, the next runs used a fresh world copy
each time and opened everything). Dev client
(`runGuiShots`, `-Xmx1400m`, own run dir `build/guishots`, marker `gui-shots`, world = a copy of
`build/selftest7/world` as `saves/gui`). The stage (a running Oxygen Generator with ice in its water slot, a charged
battery, a storage tank and a tank filling; a Fabricator and materials; a Kestrel with the player in the pilot seat; a
docking port, shipyard console, the 6I consoles, one block per machine menu, a rover) is built on the integrated server
with the real code paths. Nothing was played by a person.

- `./gradlew build --max-workers=2`: OK (also after merging `claude/bold-maxwell-qebtye` at 65755e1).
- `./gradlew runGametest`: **190/190** before the merge, **197/197** after merging 65755e1 (no GameTest covers client
  screens; this shows nothing else broke).
- **Pilot screenshots** (`docs/screenshots/stage7_gui/`, 53 files): Oxygen Generator, Fabricator, Navigation Sol / Galaxy /
  Plan at 1280×720 (GUI 1–3; vanilla allows no 4 there) and 1920×1080 (GUI 1–4); hover (switch, Fabricate, Launch, map
  place with its tooltip), pressed (Fabricate), keyboard focus after Tab (focus outline) at 1920×1080 GUI 3 and
  1280×720 GUI 2. Inspected: the layouts fill the window at every scale, nothing overlaps, numbers line up.
  Iterations made after looking: power bar showed empty while a battery powered the machine (now "power it gets");
  gauge values reserve one width; the electrolysis cell and dial are capped (no giant tank at GUI 1); the map legend
  wraps (it pushed the view button out of the map at GUI 3); the destinations list is only as tall as its rows;
  orbit markers moved clear of the planet markers; the galaxy tab's duplicate help line replaced.
- **Text check, full run** (`gui-audit-report.txt`, run 5, 2026-12-05 02:19–02:39): 41 screens/views × 26 combinations
  (854×480 GUI 1–2, 1280×720 GUI 1–3, 1920×1080 GUI 1–4, 2560×1440 GUI 1–4, each in en_us and the +40 % pseudo-locale)
  = **1,065 checked frames** (the generator's very first open at 854×480 GUI 1 did not open in time and was not
  checked). Pilot: Oxygen Generator 0, Fabricator 0, Navigation Sol 0, Galaxy 0, **Plan 2** (pseudo-locale, 854×480
  GUI 2 and 1280×720 GUI 3: the plan's three buttons ran past the side panel) → fixed (they wrap onto a second line).
  Earlier runs had found 3 more, all fixed or explained: tab/button text under advancement toasts (the harness now
  clears toasts; toasts are not part of the screen), galaxy-map colours (now ≥ 4.5:1), labels on the map overlapping.
- **Text check, pilot re-runs after the fix** (`-PguiOnly=pilot`, fresh world copy, the same 26 combinations):
  run 6 — Plan 0, Generator 0 (all 26 opened this time), Sol 0, Galaxy 0, Fabricator **1**: a list row measured 1.00:1
  at 1920×1080 GUI 2 pseudo, where the screenshot shows it plainly readable; the row was hover-highlighted, i.e. the
  cursor had jumped back to the window centre (opening a screen re-centres it, a GLFW event delivered a frame after the
  harness moved it away), so draws and pixels came from different frames. The harness now moves the cursor away again
  just before capturing. **Run 7 (final): 130 frames, 0 violations** (Oxygen Generator, Fabricator, Navigation Sol /
  Galaxy / Plan, each at all 26 combinations). Reports: `docs/screenshots/stage7_gui/gui-audit-report-full.txt` (run 5,
  every screen) and `gui-audit-report-pilot.txt` (run 7).
- Not covered by the check: the Odyssey bridge/panels (`OdysseyScreen`), the Engineering console and vessel Navigation
  (need a commissioned Odyssey / a boarded vessel; the harness does not build one), tooltips (vanilla-placed), the HUD.

### Screens not yet converted — what the check found (distinct texts; en = also in English, ps = pseudo-locale only)
| Screen | Violations (distinct) |
|---|---|
| Machine menus (`ProcessScreen`: arc furnace, asteroid drill, atmospheric collector/processor, cryo condenser, deep cryo plant, deep space relay, fuel cell, fuel refinery, horizon array, interstellar nav array, methane harvester, nebula gas collector, orbital crystallizer, regolith processor, research station, survey scanner, water extractor) | OVERFLOW ps: the "Power: +0/t made · 0/t used" line; research station "Insert a sample"; nebula collector "Nebular Gas"; nav array its title |
| Deep Drill | OVERFLOW en+ps "By-products" label, power line ps |
| Deep-Space Observatory | CONTRAST en "cannot resolve"; CLIPPED+OVERFLOW ps "Galaxy map" button |
| Cockpit (Kestrel) | CONTRAST en "Fuel Canisters go in the slot →"; OVERFLOW ps ship name, that line |
| Rover (vehicle menu) | OVERLAP+OVERFLOW en "Battery flat — charge on a pad or use a power cell"; CONTRAST en "Pack"; CLIPPED ps "Lights: on", "Recover" |
| Docking port | CONTRAST en "Refuel ship from tanks", "Return ship's fuel to tanks" (white on teal buttons); CLIPPED/OVERLAP/OVERFLOW ps button labels, "Docked: …", power line |
| Shipyard | CONTRAST en "Build", "Exploration shuttle", "Not ready"; OVERLAP ps "Needs research: Rover", tab "Systems"; CLIPPED ps "Docked ship" |
| Crew | CONTRAST en the explanation paragraph (0x92A9B8 on the white frame, 2.05:1) |
| Fusion reactor / project console | CONTRAST en "Take pellets out", "Start" (white on teal); CLIPPED ps |
| Hub console | 0 |
| PDA (+ map page) | CONTRAST en "Map", "Hints" tabs; OVERFLOW ps "Status"; OVERLAP ps the title; CLIPPED ps "Galaxy…" |
| Deck map | CONTRAST en room names on their tinted rooms (3.6–4.45:1), CONTRAST en the legend line (3.75–4.0:1) which also runs off the screen at GUI 2–3, CLIPPED ps "Lower/Upper deck" tabs |
| Audio settings | CONTRAST en "ON"/"OFF" (white on green/red), OVERLAP+OVERFLOW ps |
| Survey beacon | OVERLAP en "Shows on your compass and PDA map." under "Done" |
| Module picker | OVERFLOW ps "15×15 · open deck" |
| Galaxy map (standalone), generic chest (9×3) | 0 |


## Stage 7A (workstream 7A-core, checkpoint, not a release) — breathing removed, mix, audit, balance, 2026-12-04
Sandbox: 4 cores, 15 GB, no GPU, no sound device, shared with three other Stage 7 workstreams (load average 8–15 during
the runs). Branch from `claude/bold-maxwell-qebtye` at aa8644a (0.7.0-stage7). Nothing here was played or heard by a person.
- **Build** `./gradlew build --max-workers=2` ✅ (`starhaven-0.7.0-stage7.jar`, 85.5 MB).
- **GameTests** `./gradlew runGametest` — final run **192/192** ✅. New: `Stage6AudioGameTests.breathingSoundsRetired`
  (the five `breath.*` ids registered, defined, pointing only at the silent placeholder, no subtitle, no old take
  shipped) and `BalanceReport.balanceReport` (writes `build/balance-report.txt`; asserts every place is connected to
  Earth both ways). Earlier runs of the round: 190/191 (`halcyongametests.aliencropsgrowontraysandsoil`, "age 0, light
  12": the known-flaky one, ≈ 10 % with 60 random ticks → now 300 ticks), 191/192 (the first `BalanceReport` asserted
  that every *direct* leg is flyable; Saturn orbit/Titan → Venus are not, by design: the assertion now checks staged
  connectivity), then 192/192 three times.
- **Progression** (`ProgressionGameTests`, same runs): 483 Starhaven items, 475 survival items, **0 unobtainable**.
  `check_ids.py` against `starhaven-0.6.0-stage6.jar` and `0.5.1`: every id still registered. `check_lang.py`: 0 missing.
- **Audio verify** `generate_audio_stage5.py --verify` → VERIFY OK / STAGE 5 VERIFY OK (the silent placeholder is exempt
  from the QUIET/LATE-START flags; sounds folder 64.0 MB, 213 events).
- **Self-tests after the changes** (dedicated dev servers, fresh worlds, ports 25814/25815 to stay clear of the other
  workstreams): `runSelftest7h` (capstone 5 %, travel 20 %) **16/16** ✅ · `runSelftest8` (Odyssey expedition, two
  players, build 30 s, travel 20 %) **35/35** ✅ · `runSelftest8b` (after a restart) **4/4** ✅.
- **Real client: no breathing** (`audio7-walk` marker in `build/clientrun`, a copy of the main checkout's self-test
  world, `xvfb-run … runClientshots`, `AudioWalk7`, audio log on). Full suit and two tanks on the Moon far from any
  habitat; 10 s walking (forward key held), 6 s sprinting and jumping, 5 s standing; a rover driven 10 s; a Skylark sat
  in 10 s; `/playsound starhaven:breath.gasp`, `breath.inhale`, `breath.exhale_heavy` and (control) `oxygen.refill`
  sent by the server to the player; tanks emptied and the suit set to 65 then 23 O₂; Earth and back. Every Starhaven
  sound the client tried to start (final run): `oxygen_critical` 9 (+4 vetoed as repeats, by design), `rover.suspension`
  6, `oxygen.suit_pressurise` 2, `ambient.suit` 2, `ambient.earth` 2, `oxygen_low` 1, `oxygen.tank_depleted` 1,
  `oxygen.reserve` 1, `oxygen.refill` 1 (the control), `rover.motor` 1, `rover.wheels` 1, `ship.engine_start` 1,
  `ship.engine_idle` 1, `ship.fuel_warning` 1, `ship.shutdown` 1, `ambient.suit_detail` 1, two music tracks.
  **`breath.*` started: 0**; the three server-sent `breath.*` were **vetoed** ("breathing sounds were removed"). The
  settings file that held `audio.breathing=0.80` now holds `audio.suit=0.80` and no `audio.breathing`. Three runs: the
  first (before the `/playsound` step used the player's position) showed the same with no breath sound; the second was
  killed by the sandbox (exit 137) after `oxygen_low`; the third is the one counted above. Nothing was heard (no audio
  device): this proves what the client starts, not what a speaker plays.
- **Oxygen warnings by time left**: covered by the walk at the plain rate (low at 60, critical at 20); the faster-rate
  path (heat, cold, storms) was code-reviewed only, not run in a real world.
- **Mix**: EBU R128 measurements of the files (`tools/audio/mix_review.py`), table in `AUDIO.md`. Not heard.
- **Not run in 7A**: worldgen/ore/wildlife checks (no worldgen change), production server/client, Sodium/Iris, migration
  (nothing saved changed meaning: no data version bump).

## Stage 7A vehicles — seats, cameras, exits, collision (workstream 7A-vehicles, checkpoint), 2026-12-04
This sandbox: 4 cores shared with four other workstreams (load average 6–10 during the runs), Xvfb software rendering,
no GPU, no audio device. Decision 72 has the reasoning.

### What clipped and why
- **Planetary drivers** (`generate_vehicle_models.py`, `check_occupants` was report-only since 0.5.1). Before:
  rover — both hands 0.68 texels into the tilted dash displays, right arm 2.25 into the side console, shins 0.64–0.91
  into it; exosuit — hands 0.70 into the displays, right arm 2.25 into the console, shins 0.33–1.64 into it; Selkie —
  right arm 0.69 into the side console, left arm 1.69 into the O2 rack, feet 0.44 into the chin and the dashboard, shins
  0.50 into the console (and its seat boxes were not marked as the pilot's own, so the legs "crossed" them). Cause: the
  7-texel consoles stood beside the splayed legs and under the resting hands, the displays leaned within the 7-texel
  reach of the seated arms, the Selkie's chin ran one texel into the footwell.
- **Bodies swung after the head** in the rover, exosuit, Selkie and every chair: looking sideways turned the seated
  body (legs through the dash, the cab walls, the chair's backrest). The spacecraft already held the body (0.5.1).
- **Drawn motion the rider did not share.** The rover's suspension pitches the cab up to 25° on a step and bobs it;
  the exosuit's stride sways it 2.5° and lifts it 0.07 blocks; the Skylark/Kestrel pitch 8°/6° on the climb-out. The seat
  pitched only for the ships, the bodies and eyes never: on a 1-block step the rover driver's eye was up to **9.5 texels**
  off its place in the cab (measured below), the exosuit's 1.85.
- **Noses into walls.** Hitboxes are square: the rover's nose is 1.0 block ahead of its 2.6-block box, the Selkie's bubble
  1.36 ahead of its 2.4-block box. Driving at a wall put the nose a block into it, and the Selkie pilot's eye (1.25
  forward, 0.05 outside the box) at the wall's face.
- **Exits** under water had no candidate (no floor), so the fallback put you on top of the hull, even inside an ice lid.
- **Chairs** seated the hips 3.2 (chair), 2.4 (sofa) and 2.6 (captain's chair) texels inside the cushion.

### Model changes (generators; before → after, `check_occupants` now a hard failure for the vehicles)
| Vehicle | Change | Nearest surface to the body |
|---|---|---|
| Rover | dashboard 1 texel forward; side console low (top 2 over the seat) and 4 behind / 5 ahead of the hips | worst graze 2.25 → 0.0 (legs on the floor, within the 0.25 tolerance) |
| Exosuit | dashboard 2 forward (depth 3); side console low, 3 wide, beside the hips | 2.25 → 0.0 (right arm along the cab wall, within tolerance) |
| Selkie | seat boxes are the pilot's own; console and O2 rack low (top 8) and beside the hips; middle of the chin 1 texel shorter over a 1-texel footwell | 1.69 → 0.0 (legs on the floor) |
Eye clearance unchanged (rover/exosuit 3.1, Selkie 3.9 texels); `check_cockpit` still passes (32 %, 31 %, 70 % of the
upper sphere). No z-fights. Re-running `generate_ship_textures.py` reproduces every spacecraft output byte for byte (the
new `console_box` option of `build_cockpit` is only used by the vehicles); re-running `generate_vehicle_models.py`
reproduces the committed vehicle textures, `VehicleGeometry` and `VehicleSeats` (which now also carries the generated
hull extents).

### GameTests — `./gradlew runGametest`: **195/195 passed** (190 + 5 new in `VehicleSeatGameTests`, batch `stage7a_vehicles`)
- `everyDriverSitsAtTheGeneratedSeatFacingForward`: rover, exosuit, Selkie, Skylark, Kestrel, Condor — riding position
  equals the generated seat (to 1e-4), feet 0.6 below it, the body held to the nose after positioning and after a head
  turn, and the exit spot free (no block, not the vehicle). Passengers were already covered (`passengersSitInTheirGeneratedSeats`).
- `seatFollowsTheDrawnBody`: a rover with 20° nose-up suspension puts the seat where the pitched model has it; the bob lifts it.
- `exitsAreNeverInsideAWall`: a rover in a 4-wide trench; a Selkie near the bottom of a pool with air above (the head
  comes out in air); the same pool under an ice lid (a free spot in the water, never in the ice).
- `hullProbeKeepsNosesOutOfWalls`: a 1-block step under the nose and a staircase stay climbable; a 2-high wall is
  refused (the square hitbox alone never touched it); reversing away is free; the Selkie's bubble at a wall is refused.
- `chairsSeatYouOnTheCushionFacingForward`: chair, captain's chair, sofa — hips on the cushion top, seat facing the
  chair, body held forward after a 150° head turn, standing up in front of the chair in free space.

### Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runVehicleShots` (dev client, `-Xmx1400m`)
Run dir `build/vehicleshots` with the `vehicle-shots` marker, a copy of the self-test world as `saves/vehicles` (an
`options.txt` with `onboardAccessibility:false`, or the first-launch accessibility screen blocks quick play). The plan
(`VehicleShots`) builds a test ground at 7000, 7000 and really drives each vehicle with the movement keys held. 67
screenshots in `docs/screenshots/stage7_vehicles/` (`v7_*`): outside with a stand-in driver (4 views each), first person
ahead/HUD/head left/head right/down/behind, third person back/head turned/front, driving over steps (rover: a step and a
staircase; exosuit: two steps), against the wall, getting out (first and third person); the Selkie underwater
throughout; the chair and the captain's chair; the Skylark landed and on its climb-out. Inspected one by one: no clipping
seen; drivers visible through the glass, seated, facing forward; first person keeps the dashboard framed while climbing.
- **Eye glued to the cab** (every rendered first-person frame while driving, camera vs. the generated eye in the cab as
  drawn that frame): rover max drift **0.012 texels** (Stage 6 camera: up to **8.4 texels** off over the steps; 9.5 in the
  first run), exosuit **0.12** (Stage 6: 1.85), Selkie 0.000 (it does not tilt). Software rendering gave only 14–128
  frames per drive, so this is a sample, not a frame-rate test; jitter at high frame rates was not measured.
- **Walls** (hull probe): rover stopped with its nose **0.004** blocks from a 7-high wall after climbing the step and
  staircase; exosuit 0.014; Selkie 0.013 (bubble flush with the wall, the view outside the block).
- **Exits**: rover and exosuit beside the hull on free ground; Selkie near the pool floor: a free spot in the water
  (head under water, air 300 — the suit supplies air underwater as before); captain's chair: one block in front of it.

### Not tested / known gaps
- Multiplayer: other players' view of a tilting driver was only seen through client-side stand-ins (the same code path
  draws remote riders), not with a second real client. No dedicated-server run for this checkpoint (common code only
  reads generated numbers; client tilt is 0 on a server).
- Head yaw is not clamped (as in the spacecraft): a driver looking behind turns the head past the shoulders in third person.
- The probe samples thin columns (5 across, 2 deep at each end): a single fence post can still slip between columns;
  the exosuit's tool arms and legs are left out of it on purpose (they reach into the rock it mines).
- The Wayfarer's helm and the Odyssey's bridge are walk-in interiors (no seat entity); their chairs were tested as
  chair blocks on a test ground, not inside a live vessel interior.
- Sodium/Iris (`prodClientCompat`) not rerun for the new mixins (`LivingEntityRenderer.setupRotations`, `Camera.setup` TAIL).

## Stage 6 (0.6.0-stage6) — The Deep Space Update, release testing (6J), 2026-12-02
Sandbox: 4 cores, 15 GB, no GPU (Mesa llvmpipe under Xvfb), no sound device; the other workstreams had finished, so the
machine was quiet for the GameTests (load average about 1) and shared only with this round's own parallel runs (load
3–10). Branch `claude/bold-maxwell-qebtye` at 3c382ba plus this round's commits. Three kinds of evidence, kept apart:
**automated** (GameTests; dev dedicated-server self-tests and world checks with fake players), **real production runs**
(the release JAR on a plain Fabric server, production clients driven by console commands and synthesized keyboard
input), **real-client screenshots**. Nothing here was played by a person.

### GameTests — `./gradlew runGametest`
- At the start of the round: **187/187** (load average 1.1). `stage3gametests.marsregionsandterrain` passed at
  **6.18 ms per chunk** (limit 15; it had failed only under 3–5 parallel builds, 18–25 ms).
- Added this round: `progressiongametests.everysurvivalitemisobtainable`, `progressiongametests.registryidsarelisted`,
  `conservationgametests.storagekeepsexactlywhatitheldwhenbroken`. Final run on the release code: **190/190**, twice
  in a row (Mars terrain 3.9 ms per chunk). One earlier run of the 190 had `halcyongametests.aliencropsgrowontraysandsoil`
  fail ("the sunpod grew on the tray: age 0"; it had also failed once in the Odyssey merge round): the test ticked the
  crop right after placing it, while the asynchronous light engine could still report the new blocks as dark. The test
  was fixed (it waits one second for the light), not the game.

### Survival self-tests on fresh worlds (dev dedicated server; `travel.time_percent=20`)
| Run | Result |
|---|---|
| Phases 1–6 (`build/selftest`, chained) | **149/149** (41, 8, 43, 8, 44, 5) |
| Phase 7, grand tour + road to Halcyon (`build/selftest7`) | **105/105** (19 min) |
| Phase 7h, road to Halcyon alone (`build/selftest7h`, `capstone.time_percent=5`) | **16/16** |
| Phase 8, Odyssey expedition loop, two players (`build/selftest8`, port 25715) | **35/35** (interior built in 120 ticks; server tick while building mean 3.27 ms, p95 11.4, max 31.5) |
| Phase 8b, the same world after a restart | **4/4** (journey resumed where it stopped, fuel not charged again) |
| Phase 8 again (`build/selftest8mp`, for the multiplayer world below) | **35/35** |
All 15 dev-server stops saved within 1–8 s (the old "shutdown spin" was not seen).

### World checks (dev dedicated server, fresh worlds)
| Check | Result |
|---|---|
| `runElysianCheck` | **148 PASS, 0 FAIL** (wildlife within 128 blocks: Zephyria 24, Aurora 12 by day / 30 at night, Pelagia 42) |
| `runObsidianCheck` | **188 PASS, 0 FAIL** (twice: before and after the Infernum fix; Ferrus 26, Tempest in a storm 21, Infernum 21 animals; 11×11 chunks in 2.2–5.5 s per world) |
| `runNyxCheck` | **227 PASS, 0 FAIL** (Noctis 26, Glacius 28, Umbra 15 animals; a real gravity well) |
| `runDeepSpaceCheck` | **55 PASS, 0 FAIL** (every site block-compared with its plan; anomalies cycled) |
| `runInfraCheck` | **23 PASS, 0 FAIL** (a real Odyssey moored at a hub and serviced; fusion; a project) |
| `runOreCheck` | first run: the server watchdog killed it (one 60-s tick generating 30 worlds; its run dir still had the Stage 5 `max-tick-time=60000`, every other check runs with `-1`) → fixed in the run config; second run **110/111**: `infernum_diamond_ore stays rare: 1347 in 81 chunks` (16.6 per chunk, the guard is 12) → **fixed** (3 vein attempts instead of 6, DECISIONS 70); third run **111/111** (Infernum 8.4 per chunk) |
| `runHalcyonCheck` | **23 PASS, 0 FAIL** |

### Progression audit (§115, §140) — `ProgressionGameTests` ✅
A fixpoint over the real game data (DECISIONS 68): **475 survival items, 0 unobtainable**; 921 rules (271 world blocks
with their real drops, 40 chest loot tables rolled 200 times, 128 vanilla recipes, 221 Fabricator blueprints, 41
research, the scanner discoveries, shipyard, Flagship Yard stages, capstones, 8 observatory surveys, 4 projects, 15
machine products), 16 rounds. Every place, every research, every star route, every deep-space survey and every project
is reached; the Odyssey in round 12, Erebus in round 14. With every Stage 6 place removed the Odyssey, the Flagship
Yard, the observatory, the Fusion Drive, the three routes and the first deep-space survey are still reached: **no
circular progression**. Not survival items by design (8): the retired Recovery Beacon, the Odyssey's four protected
structure blocks, hydrothermal and geyser vents and Ferrus lodes (DECISIONS 69). The first runs found nothing missing
in the game itself; they found gaps in the audit's own model (Java-placed plants, machine products), each closed with
its source. Report: `build/gametest/progression-report.txt`.

### Resource conservation audit ✅
| Situation | Fuel | Oxygen | Energy | Water | Cargo | Covered by |
|---|---|---|---|---|---|---|
| Boarding / living aboard (Wayfarer, Odyssey) | — | breathed 1/s per person, only while powered | life support 60 + 20/person | electrolysis water counted as the O₂ it holds | — | `odysseyConservation`, phase 8 ("both walk the decks"), 7h |
| Exiting (hatch, spacewalk) | — | suit only, no refill outside | — | — | — | Stage 4 `oxygenSuitThenTanksThenRefill`, phase 1 |
| Docking / bay service / hub service | moved ship→craft exactly | moved exactly | grid only | — | — | `odysseyConservation`, `hubServicesOnlyFromTheStationsTanksAndGrid`, phase 8 |
| Undocking / unloading | craft fuel back to the ship's tanks first | — | — | — | 17/17 items | phase 8 |
| Travel | charged once at departure | drawn while aboard | drive charges from the battery | — | travels with the cell | `driveChargeLeavesTheBatteryConserved`, phase 8/8b, multiplayer run below |
| Restart | kept | kept | kept | kept | kept | phases 2, 4, 6, 8b, `shuttleJourneySurvivesReload`, `fusionReactorStateSurvivesSaving` |
| Destruction | shuttles and vehicles cannot be destroyed (no loss); packing keeps battery/fuel/cargo | storage tanks keep exactly | batteries **and now battery banks** keep exactly | — | yard/projects give everything back | **new** `storageKeepsExactlyWhatItHeldWhenBroken`, `roverChargingPackingPersistence`, `abandonedOrBrokenProjectsGiveEverythingBack`, `flagshipYardDeliveryAtomic` |
**Bug found and fixed**: a broken **Battery Bank** dropped an empty item: its loot table never copied the stored energy
(since Stage 3; the generator's comment said it should). The new test failed on the old table ("battery_bank placed
again holds 0, it held 120000") and passes on the fixed one.

### Id contract
`registryIdsAreListed` + `tools/check/check_ids.py` against every release JAR 0.1.0 … 0.5.1: **every id ever shipped
is still registered**; new since 0.5.1: 186 blocks, 219 items (56 not block items), 24 entities, 60 sounds, 17
dimensions. `check_lang.py`: 0 missing translation keys.

### Migration (copies only; the originals stay in the main checkout and the hotfix worktree)
| Copy | Run | Result |
|---|---|---|
| A: the 0.5.0 release world at the end of phases 1–6 (`build/selftest/world`) | dev server: phase 6 checks, then `migr6` | **5/5** and **7/7**; history `0.5.0-stage5 (data 4)`, `0.6.0-stage6 (data 4)`; 0 `[migrate]` lines; Wayfarer "Nautilus" (2,960 fuel, 10,800 O₂, 60,000 E, interior built), 2 stations, 4 docks, the pilot's 28 discoveries and 19 inventory stacks unchanged (`world_summary.py` before/after: only the history and the 3 routes the check taught changed) |
| B: the 0.5.1 hotfix world (road to Halcyon, `selftest7h`, history `0.5.1-stage5`) | dev server `migr6` | first run 6/7: the harness asked for more than 10 discoveries, this pilot has 3 (a harness assumption, not a loss: before/after identical) → threshold fixed → **7/7** |
| C: the 0.5.0 grand-tour world (Wayfarer "Long Reach" at Earth, Halcyon visited) | **production server** (`release` JAR + Fabric API 0.116.18, loader 0.16.14, `nogui`) | started in 4.2 s, **0 `[migrate]` lines, 0 errors**; a production client joined (Pilot1) and was put aboard the old Wayfarer: the cabin, its HUD ("Long Reach · Earth · landed", vessel air 2:48:26) — `docs/screenshots/stage6_final/prod_migrated_05_wayfarer_interior.jpg`; stop saved all 36 dimensions; restarted in 2.6 s and stopped cleanly |
In A and B every one of the 17 Stage 6 places was created and its origin chunk generated on first use (115–1,518 ms for
the first chunk, the noise setup included); with a Wayfarer + Interstellar Drive at Saturn orbit, each new star's
worlds were listed with "needs the route" and became ready once the pilot learned it; deep space stayed hidden.
**Downgrade** (a copy of a 0.6.0 world opened by `starhaven-0.5.1-stage5.jar` on the production server): it starts
without any warning box (same data version), logs `Failed to decode value` for the 17 Stage 6 dimensions and would
drop their content — `SERVER_GUIDE.md` now says plainly not to do this and to restore the backup instead.

### Production dedicated server and two production clients (multiplayer) — real runs, driven by scripts
World: a copy of a fresh phase-8 world (the Odyssey "Aurora" commissioned through the Flagship Yard, Kestrel "Scout"
docked in bay 1, the Odyssey on a journey lunar orbit → Earth orbit). Test setup, edited in the save before starting
(reported): the journey stretched from 240 to 6,000 ticks, the ship's air and battery topped up to 40,000 O₂ and
300,000 E. Server: the release JAR + Fabric API on Fabric Loader 0.16.14, `nogui`, `-Xmx4G`, offline mode. Clients: two
production clients (`Pilot1`, `Pilot2`; the built JAR + Fabric API; 1.5 GB heap each; separate Xvfb displays) on the
same 4-core machine as the server. Console teleports stand in for boarding from a spacewalk; walking was real client
movement from synthesized keyboard input (xdotool). No person played.
| Step | Result |
|---|---|
| Both join; both put aboard the same Odyssey | both in `vessel_interiors` at the boarding hall; Pilot2's client shows Pilot1 aboard with Earth through the windows (`prod_mp_pilot2_sees_pilot1_aboard_in_transit.jpg`) |
| Walking during the journey | Pilot1 walked 11 blocks, Pilot2 9; the journey advanced 718 ticks in 36 s (20/s) while both were aboard |
| Pilot2 disconnects | the journey keeps advancing with Pilot1 aboard (1,260 → 1,559) |
| Pilot2 reconnects | back aboard at exactly the position he left (38.19, 65, 3.34); HUD "En route to Earth Orbit · 3 min 10 s left" (`prod_mp_pilot2_reconnected_aboard.jpg`) |
| Both offline for 40 s | journey **paused** (StateTicks 2,354 → 2,354), air and battery unchanged (no unattended life support) |
| Pilot1 reconnects | aboard where he left; the journey resumes (2,354 → 2,930) |
| Arrival | `'Aurora' arrived in starhaven:earth_orbit … (journey 2, 1 aboard)`; fuel 3,130 before and after (charged at departure, never again) |
| Stop | saved all dimensions; 0 errors in the server log |

### Performance (the same production session; `tick query` = mean and percentiles of the last 100 ticks, heap from `jcmd GC.heap_info`)
| Situation | Mean MSPT | P50 / P95 / P99 | Heap used | Process RSS |
|---|---|---|---|---|
| World loaded, nobody online | 0.0 | 0.0 / 0.0 / 0.0 | 541 MB | 1.16 GB |
| 2 players aboard the Odyssey in transit, reactor/life support/electrolyser running, Scout docked | 6.9 | 3.5 / 9.3 / 250* | 409 MB | 1.56 GB |
| Nobody online (journey paused) | 1.5 | 0.6 / 0.8 / 89.5* | 372 MB | 1.58 GB |
| Pilot1 aboard (journey); Pilot2 on Noctis generating terrain; 6×6 chunks force-loaded in Mars, Viridia, Ferrus | 9.8 | 9.4 / 17.7 / 18.4 | 610 MB | 1.82 GB |
| Pilot2 600 blocks further on Noctis (new terrain) | 9.5 | 9.0 / 17.9 / 23.3 | 696 MB | 1.85 GB |
| After arrival, both aboard | 5.2 | 3.2 / 9.4 / 114.8* | 651 MB | 1.88 GB |
\* the 100-tick window contained a `save-all flush` issued by the test script just before.
Conditions: the two production clients rendered in software on the same four cores as the server (load average about
5), so these are pessimistic for a real server. Natural wildlife around Pilot2 on Noctis after 2 minutes: 17
Lumenflies, 5 Gloomstalkers (Duskhorns and Nocturnes: 0 in that spot). Worldgen elsewhere in this round: Stage 6 worlds
11×11 chunks in 2.2–5.5 s (18–45 ms per chunk) in the Obsidian check, deep-space sites 6–35 ms per chunk, Mars columns
6.2 ms per chunk (GameTest). Not measured: many players, long sessions, several players spread over many dimensions.

### Production client compatibility (Sodium 0.8.13, Iris 1.8.14-beta.1, Fabric API 0.116.18, loader 0.19.2)
`prodClientCompat` with the 0.6.0 JAR on a copy of the `compat` world, driven through four Stage 6 places by chat
commands typed with xdotool: Tempest during a storm (the storm sky and HUD interference), Aurora by day, Noctis, Erebus.
No errors (`prod_sodium_iris_noshaders_*.jpg`). Erebus re-shot with the camera turned to the black hole (+X): the disk, ring and lensing draw without shaders too (`prod_sodium_iris_noshaders_erebus.jpg`).

### Shaders (`prodClientShaders`, Starhaven Shaders 0.6.0, Balanced)
- First run with the ZIP as shipped by the shader workstream: 0 shader errors; Aurora, Tempest (storm), Noctis and
  Erebus (the black hole with its disk and lensing) render (`prod_shaders_balanced_*.jpg`). But the packager's lint
  **failed** on the current sources: none of the 17 Stage 6 dimensions had a profile (they fell back to the Overworld
  look). **Fixed**: a profile for each (DECISIONS 71), lint OK, ZIP rebuilt (2,126 entries, 39 dimension folders).
- Second run with the rebuilt ZIP: **0 shader errors**, `Profile: BALANCED`, `Using shaderpack: StarhavenShaders-0.6.0-stage6.zip`. Aurora (teal forest air), Tempest in a storm, Noctis (dusk and glow), Ferrus (rust haze, orange sun), Glacius (frost haze over ice and a lava pool), Elysian orbit (black vacuum), Erebus — `prod_shaders_stage6_profiles_*.jpg`; the first run's shots are kept as `prod_shaders_overworld_fallback_*.jpg` for comparison. Ferrus' sky shows banding in its gradient on software rendering.

### Real-client screenshots: the Odyssey between the stars (dev client, `runClientshotsOdyssey`, marker `odyssey-live-part3`)
World: a copy of the phase 8b world (the Odyssey "Aurora" back at Earth orbit) in `build/clientrun-odyssey/saves/odyssey`,
`travel.time_percent=100`, singleplayer. Harness (reported in the log): the camera player is made captain, the
Interstellar Drive goes into a free upgrade slot, tanks and battery are filled, the captain learns the Elysian route;
the **departure is the real bridge action** (`depart_confirm` → Elysian orbit, checks passed: 33,674-tick crossing = 28
min, fuel 30,000 → 25,803). The harness then set the crossing's progress to 10, 50, 90 and 99.5 % and the server ran on
from there; the Odyssey arrived and parked in `starhaven:elysian_orbit`. **19 shots**, all looked at,
`docs/screenshots/stage6_final/odyssey_*.jpg`:
- in transit (`odyssey_interstellar_{10,50,90}_{bridge,dome,lounge,observation}`): star streaks across the bridge
  windows and the lounge's dome, the Elysian nebula drifting; at 90 % Aurora appears ahead through the bridge windows;
- in Elysian orbit: Aurora below the bridge windows, the dome, the lounge; the hull from a spacewalk beside, ahead
  (Aurora behind the bow) and from below (`odyssey_exterior_elysian_orbit_{side,bow,below}`).
Seen and not fixed (cosmetic): the observation-lounge view along its 30-block width shows mostly the lounge, the
windows small at the far end; the viewport glass's diagonal glint marks still read a little like rain.

### Final checks on the release build
- `./gradlew build` → `build/libs/starhaven-0.6.0-stage6.jar` (85,789,250 bytes, 4,732 entries, remapped to intermediary
  names: the production JAR), copied to `release/starhaven-0.6.0-stage6.jar`, sha256
  `acbb6153d816ab0b560fda6521f8ce5128b4a41ec626019abfbfffb31e0207a5`.
- That exact JAR on the production server (world C, already migrated): started in 2.5 s, a production client joined,
  was sent to Aurora and rendered it (`prod_release_jar_aurora.jpg`), mean tick 4.3 ms; stop saved everything; 0 errors.
- The earlier production runs used builds of the same Java code: migration C ran before both data fixes of this round
  (Infernum ore count, battery-bank loot table), the multiplayer server before the battery-bank fix; the Sodium/Iris and
  shader clients ran builds with both.
- `release/StarhavenShaders-0.6.0-stage6.zip` rebuilt by the packager (lint OK), sha256
  `1ad70ce0ba74d02a0a394e9303592060ef83eae900296382135c3c5f0a8e44a0`.

### Not tested (honestly)
- Nothing was **heard** (no sound device).
- **Several people on separate machines**: the multiplayer run used two production clients on one machine, driven by
  scripts; no latency, no real players, no roles handed out on a real client, no shared shuttle expedition.
- A whole interstellar journey at 100 % travel time with a client watching (progress was set by the harness).
- A shuttle flown into a real Odyssey hangar under latency (code review and GameTests only).
- Shaders on a real GPU, macOS or Windows; Distant Horizons LODs of the Stage 6 worlds in a client.
- GUI scales 1 and 4; balance (costs, times, yields) by a player.

## Hotfix 0.5.1 fixes ported to Stage 6 (landing shake, cockpit seat, L key) — 2026-12-02
Full analysis, root causes with log evidence and the production-server latency matrix: `docs/TESTING.md` on
`hotfix/0.5.1` (section "Hotfix 0.5.1-stage5"). In short: after manual flight the client's position base for the ship was
stale (vanilla drops relative moves for a vehicle the client steers without updating the base), so an L landing put
ship and camera back where the flight began until the 20-s teleport or a relog; manual touchdown fought the server's
"into blocks" check every tick; L also opened Advancements; the cockpit cut the ship id to 16 bits ("sit in the pilot
seat" once entity ids pass 32767). Ported here: `TrackerSync` + tracker accessors, L holds the ship still until the
server takes over, client flight collides (also with the hangar walls, before `hangarClamp`), flight keys win in a seat,
`CockpitMenu` id in two halves, `lerpTargetYRot`, `%2$s` in the landed message.
- **GameTests** (dev server): **172/172 passed** (169 + `FlightSyncGameTests` ×3).
- **Latency repro on this branch** (dev dedicated server + dev client through `tools/check/latency_proxy.py`,
  100 ± 40 ms each way, `tools/check/run_landrepro.sh stage6`): hover, open, shift (manual touchdown), Kestrel cockpit
  after an L landing and after a journey to the Moon with entity ids > 40 000 — **4/4 PASS** (client within 0.25 of the
  server while descending, 0 after landing, eye still for 15 s; cockpit names the ridden ship, Navigation enabled).
- **Odyssey hangar: code review only.** Shuttles in a hangar land with L through the same `command("land")` →
  `setState(DESCENDING)` path (now with the tracker resync); the hangar's bays are picked as before; client flight
  now stops at hangar walls instead of the server sending it back, and `hangarClamp` still bounds both sides. Not
  flown in a real Odyssey hangar under latency.

## Odyssey merge (O-art interior + O-sys systems) — 2026-12-01/02, this sandbox (4 cores and 16 GB shared with four other workstreams; load average 20–36 during the runs)
The real handcrafted interior (63 × 19 × 120, two decks, 26 room ids, 12 berths, 3 bays) replaced the O-sys stubs.
Dev dedicated servers and the dev client (Xvfb, software GL) only; no production-JAR run, no Sodium/Iris run.

### Build, generators, GameTests
- All generators of both sides rerun in order (`generate_odyssey.py`, `generate_odyssey_decor.py`,
  `generate_odyssey_exterior.py`, `generate_odyssey_decor_data.py`, `generate_textures_stage6.py`,
  `generate_stage6_data.py`, `generate_stage6_core.py`), then again: **no changes on the second pass** (idempotent).
  `check_lang.py`: 0 missing keys. `en_us.json` merged as JSON (HEAD order, 152 O-art keys appended, no clashes).
- `./gradlew build runGametest --max-workers=2` → **106/106 passed** (after the last change). On the first merged run
  105/106: only `halcyongametests.aliencropsgrowontraysandsoil` (known flaky) failed; the rerun passed 106/106.
  Includes `OdysseyGameTests` (2: interior matches the design block for block, every anchor air or its block, every
  room reachable, bays clear 64 blocks up, every powered machine on a tap's grid; ticked build: one slice a tick,
  FITOUT once, never rebuilt over a player's change) and `Stage6OdysseyGameTests` (6).

### Self-test phase 8 / 8b on the real interior (fresh `build/selftest8`, port 25715, build 30 s, travel 20 %)
- First run on the merge: **33/35** — two real integration bugs, both fixed:
  1. "both walk the decks, breathing the ship's air" failed: ship air 0 on arrival (O-sys stub run: 773). The deck
     conducts oxygen, so bay 1's docking port refilled the docked Kestrel's 7,200-O₂ cabin from the deck network (=
     the ship's air through its oxygen taps) by itself, bypassing the bay-service switch. Now a bay's port does no
     ordinary network refill; only switched bay service moves ship air into a craft.
  2. "Scout's fuel returned to the ship's tanks" failed: "unload" put the fuel into O-art's Fuel Storage Tanks beside
     the bay (O-sys's rule: bays with their own tanks behave like ordinary ports). Now the ship's tanks come first,
     the bay's tanks only take what the ship cannot.
  Also found: the decor Oxygen Distributor in Life Support drew 4 E/t (80 E/s, more than life support itself) while
  serving no habitat; distributors now draw nothing outside a habitat (battery after the reactor test 122,144 →
  122,500 E, identical to the stub run).
- After the fixes: **phase 8 35/35, phase 8b 4/4**. New/changed steps: boarding is refused while the interior is
  still being built; every fit-out anchor filled (8 systems, 4 power taps, 3 oxygen taps, 3 bay ports, 12 plaques =
  30/30) while hatches, bunks and lockers are the build's; the generator test stands an Oxygen Generator beside
  `OXYGEN_TAPS[0]` and is fed by the lower deck's own power taps through the deck (the O-sys harness placed a second
  power tap there, which on the real layout is an `odyssey_tank`: not placed any more); locker and plaque positions
  follow the real layout. Numbers: lower-deck taps out 12 E/t to the generator, oxygen tap in 20 O₂/s; bay service
  300 fuel + 998 O₂ into Scout in 593 ticks with fuel conserved; Earth orbit → lunar orbit 750 fuel, arrival air
  773 O₂, battery 60,600 E; Scout to the Moon and back into bay 1 (360 ticks of assisted docking), cargo 17/17;
  8b: journey resumed at tick 42 of 240, home with 3,130 fuel (not charged again), 286 O₂, 43,720 E.
- **Ticked build on the real record**: 120 slices in **119 ticks** (≈ 6 s) right after commissioning. Server tick time
  measured in the harness from `START_SERVER_TICK` to `END_SERVER_TICK` (whole tick, all dimensions):
  while building mean **4.70 ms**, p95 13.1 ms, max 31.5 ms (first run: 5.18 / 18.4 / 57.6 ms); the 100 ticks after
  the build mean 3.34 ms, p95 4.73 ms, max 51.6 ms (2.70 / 4.08 / 49.2). So the build adds about 1.5–2.5 ms a tick on
  average with spikes to ~30–60 ms on this heavily shared machine (load 20+); nowhere near the 50 ms budget on average.

### Real-client screenshots of a commissioned Odyssey (`OdysseyLiveShots`, `runClientshotsOdyssey`)
World = a copy of the phase 8b world (ship "Aurora", built through the Flagship Yard, ticked build, fit-out) in
`build/clientrun-odyssey/saves/odyssey`, marker `odyssey-live-shots`, `travel.time_percent=100`; singleplayer
(integrated server: no port used, so 25760–25769 stayed free). Harness: the dev player is given the captain's role;
the self-test owner joins as a server-side player to fly Scout; Scout gets 300 fuel from the ship through
`BayService.service` (conserving); before the journey the battery (43,720 E, below a tenth, electrolyser paused,
air 0 → only 280 O₂ from the save) is charged to 150,000 E by the harness and the reactor switched on (real).
Two parts (`odyssey-live-part2` marker for the second) because the client was killed three times by the shared
memory limit (exit 137); run with `-Xmx1400m`, render distance 9. 34 shots in
`docs/screenshots/stage6_odyssey/live_*.jpg`, all looked at:
- Exterior in Earth orbit (side, bow, stern) and lunar orbit (side, bow): the generated model renders with lights,
  drives and livery against the orbit skies; the entity is tracked and drawn at ~100 blocks.
- Bridge in Earth orbit and lunar orbit (Earth / the Moon through the panoramic windows), the helm (its screen now
  faces the pilot's seat), the stations; the bridge panel with the departure check (Scout and the owner away →
  "Depart without them", offline crewmate listed); the life-support panel.
- Hangar with Scout (Kestrel) on bay 1's pad, the hangar floor, Scout lifting off through the hangar field (3 frames,
  exhaust and smoke, field intact), both main corridors, embarkation, lab, medical bay, hydroponics (ripe crops),
  workshop, reactor room, engineering catwalk with the engineering console, galley, a berth.
- In transit: the observation lounge (side panorama, the dome, the lounge) showing the transit sky; the deck map
  (upper deck, "you are here" in the Observation Lounge, room list, lifts legend).
- Fixed from the shots: HELM and ENGINEERING anchors faced away from their users (screen toward the windows / the
  railing): the generator now gives them the front's direction; the life-support panel said "OFFLINE — no power!"
  with 41,000 E in the battery (the real cause was no air, the electrolyser paused below a tenth): it now says
  "no air" and shows "Electrolyser paused: battery below 50,000 E (run the reactor)".
- Not fixed (cosmetic, noted): an advancement toast is visible on the life-support panel shot; the viewport glass's
  diagonal glint marks read a little like rain against black space (O-art's texture choice); the stern shot is
  framed close.

### Not tested
Production JAR on a dedicated server and the production client (no `prodClient*` run for this merge); Sodium/Iris;
multiplayer with two real clients; an interstellar journey aboard (the observation-lounge shots show the Earth → lunar orbit transit sky, not an interstellar one);
a server stop in the middle of the ticked build (covered by the GameTest's design only, not on a real server).

## Stage 6 workstream Journey sky (checkpoint, not a release) — 2026-12-02, this sandbox (4 cores and memory shared with other workstreams)

### Build and GameTests
- `./gradlew build --max-workers=2` → passed.
- `./gradlew runGametest` (dedicated-server GameTests) → **112/112 passed**, including the two new
  `JourneySkyGameTests`: `shuttleJourneySurvivesReload` (a shuttle saved mid-crossing reloads in `TRANSIT` and syncs
  its place left `earth`, length 1200 and progress 300 to clients; a parked shuttle has no journey) and
  `vesselJourneyOriginPersists` (a vessel record keeps `TransitFrom=saturn_orbit` and its progress through a save; a
  record without the key, as from before Stage 6, reads as "unknown").

### Real-client screenshots — `runJourneyshots` (dev client, Xvfb, software rendering, 1280×720)
World: a copy of the Stage 5 self-test world (`build/selftest7h/world` → `build/journeyshots/saves/journey`), marker
`journey-sky-shots`. Each journey is set up on the integrated server the way a save resumes one (a shuttle loaded
mid-crossing in the transit lane, a Wayfarer record in `TRANSIT` with the camera player in its cabin); the harness sets
the progress (10/50/90 %, and 97 % for the interstellar jump), the shuttle crossings are stretched to ≥ 2 min so the
camera has time to settle (the sky depends only on the progress), and the server then runs the journey on from
there. The client logged the derived look of every place in `Planets.ALL` (all 19 resolve to a real body texture:
orbits to the body below in their own sky, e.g. `halcyon_orbit=viridia/px_viridia/58`; surfaces by body name, e.g.
`mercury=px_mercury`, `asteroid_belt=px_asteroid` from the journey block) and the drawn sizes per shot:

| Journey | 10 % | 50 % | 90 % |
|---|---|---|---|
| Skylark Earth → Moon (within a system) | Earth 54°, Moon 8.6° | 17° / 19° | Earth 8°, Moon 65° |
| Skylark Earth → Earth orbit (same body) | Earth below 133° | 113° | 97° |
| Skylark Earth orbit → Mars orbit (between planets) | Earth 25°, Mars 1.5° (point) | 4.3° / 4.8° | Earth 1.4° (point), Mars 30° |
| Wayfarer Saturn orbit → Halcyon orbit (between stars) | Saturn 5° with rings, Viridia invisible | both points fading, streaks | Saturn gone, Viridia 6.4° (97 %: 20°) |

21 of the shots are in `docs/screenshots/stage6_journey_sky/` (`contact_sheet.png` shows them all). Looked at and
iterated three times: the first set had the place left too low for a vessel's side windows (they sit one block above
a standing eye) and the destination sinking under the bridge window near the end; the second showed the Earth's pole
(white) from just above the surface and the arriving Halcyon world as a thin crescent. Fixed with the starboard-quarter
placement, size-weighted settling, the body tip and the separate arrival light.

### Not tested / known gaps
- The Odyssey: its interior on this branch is still the O-sys stub (no observation lounge), so no shots from inside
  it; it uses exactly the same path as the Wayfarer (`VesselStatus` from/to/elapsed/total, bow to the north).
- A real reconnect or server restart mid-journey with a client watching: covered by the reload GameTests and by the
  screenshot harness (which loads journeys the way a save resumes them), not by restarting a server under a client.
- Sodium/Iris (`prodClientCompat`) not run for this change; the journey sky uses the same draw calls as every other sky.
- The shuttle's side canopy shows mostly hull from the seat, so its "looking back" views are third-person.
- First run attempts were killed by the kernel's out-of-memory killer (shared cgroup); the client now runs with
  `-Xmx1280m` and a small Gradle daemon.

## Starhaven Shaders 0.6.0 — Distant Horizons support, 2026-12-02 (this sandbox: 4 shared cores, no GPU)
Details: `docs/SHADERS.md` (*Distant Horizons* and *Testing*). Production client `./gradlew prodClientDH`: Starhaven
0.6.0-stage6 + Fabric API 0.116.18 + Sodium 0.8.13 + Iris 1.8.14-beta.1 + **Distant Horizons 3.3.3-1.21.1** (Modrinth),
`release/StarhavenShaders-0.6.0-stage6.zip`, Balanced, Mesa llvmpipe, 3 GB heap.
- `python3 tools/shaders/package_shaderpack.py`: lint OK (new checks: DH programs present, DH-only uniforms guarded
  by `DISTANT_HORIZONS`, depth passes merge DH depth); zip 1208 entries, 417 KiB.
- DH LOD generation (dedicated server, `dh pregen` radius 32) on all 19 Starhaven dimensions of the test world plus
  the overworld: all completed, no error, no crash. Stage 6 worlds not in the test world: not tested.
- Client with DH + pack in Overworld, Moon, Mars, Earth orbit: 0 shader errors; LODs lit and fogged consistently
  with near terrain, no seams, z-fighting, black/white LODs or sky bleeding (`docs/screenshots/stage6_shaders_dh/`).
- Same views without DH (`prodClientShaders`): unchanged behaviour, 0 errors.
- Problems: DH with ≤2.5 GB heap was killed by the shared memory limit or never finished loading LODs; DH's renderer
  toggle via its config file did not apply in a running client (no-DH shots taken with a separate launch).
- Not tested: Venus/Titan/Halcyon with DH in the client, DH shadows, Nether/End, real GPU, macOS.

## Stage 6 audio (workstream Audio6) — 2026-12-01, this sandbox (4 cores shared with other workstreams, no audio device)
- **Assets** (`python3 tools/audio/generate_audio_stage6.py --verify`, after generating everything with `--jobs 2`:
  effects ≈ 1 min, ten tracks ≈ 9 min) → STAGE 6 VERIFY OK and the shared check VERIFY OK (all 216 effect files and
  41 tracks decode, effects mono, no peak above −1 dBFS, no late starts, `sounds.json` ↔ files one to one). First runs
  found seven late starts (swelling sounds; fixed with a real onset) and one loop seam (`odyssey.engine_deep`, jump
  1.40: codec edge error on an almost pure sub-bass loop; fixed by starting every loop at its quietest 10 ms); now all
  20 Stage 6 loops pass (jump ≤ 0.51, HF/max ≤ 0.74, spectral ≤ 0.98). Music: 10 tracks, 2,002 s; EBU R128 −17.3 …
  −19.0 LUFS against −17.6 … −18.6 for the Stage 5 reference tracks; peaks −3.1 … −5.4 dBFS. Size: effects +2.23 MB,
  music +15.0 MB; the built JAR is 80.8 MB (Stage 5 release 63.2 MB).
- **Build and GameTests**: `./gradlew build --max-workers=2` OK; `./gradlew runGametest` → All 98 required tests
  passed (new: `stage6audiogametests.everysoundhasdefinitionandfiles`). `tools/check/check_lang.py`: 0 missing keys.
- **Client audio walk** (`xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots` with the `audio6-walk`
  marker in `build/clientrun`, a copy of the shots world; `[audio]` log). OpenAL has no device here, so this shows the
  managers' decisions, not playback. Harness: the Odyssey does not exist on this branch, so the walk sets
  `AudioHooks.ODYSSEY_ROOM` to a stand-in cell (rooms "engineering_reactor" x 0–15, "corridor_lower" 16–23,
  "crew_quarters_2" 24–44), drives a journey Earth → Viridia through the client's transit fields, and makes the Moon a
  "derelict" with `DEEP_SPACE_SITE`. Results, all as intended: in engineering `engineering=0.85`; in the corridor
  `corridor=0.55 engineering=0.21` (the reactor bleeds through from 8 blocks); in the far quarters `quarters=0.70`, the
  others fade to 0 and are released after the linger time; music context `odyssey` (Safe Harbour). The journey:
  `journey earth -> viridia (35 s): interstellar`, spool-up, music context `interstellar` (urgent, Deep Field), engage
  after 6 s, `interstellar() = true`, disengage 4 s before the end, loop released, arrival phrase, music back to
  `odyssey` (Homeward). The derelict: ambience `starhaven:moon@derelict|open` with `ambient.derelict` and creaks
  (muffled by the vacuum filter), music `derelict:derelict` (Ghost Ship). Found and changed: walking back after
  exactly 10 s restarted the corridor and reactor loops (linger was 10 s); the linger is now 15 s.
- **Not tested**: listening (no device); the hull bed aboard the Odyssey (needs the server to report air = vessel in
  a real Odyssey cell); the Odyssey's departure announcement and cue (needs a real Odyssey journey); the real room
  layout, the nine worlds and the deep-space sites (other workstreams); a dedicated server with the production JAR
  (only the sound registry and one NBT field in common code changed; GameTests ran on the dev server).

## Stage 6 workstream O-sys (checkpoint, not a release) — the Odyssey's systems, 2026-12-01 (this sandbox: 4 cores, two other workstreams building in parallel)
Branch of workstream O-sys with **stubs** of O-art's `OdysseyLayout` (a plain two-deck box with the contract's anchors),
`OdysseyInterior` and `OdysseyRenderer`. Everything below ran against the stubs; it must be rerun after the merge with
O-art's generated interior. Dev dedicated servers only (no production JAR run, no real client, no screenshots).

### GameTests — `./gradlew runGametest` → **103/103 passed**
`Stage6OdysseyGameTests` (6): record round trip with every new field, and a Stage 5 Wayfarer record (no Stage 6 keys)
loading with safe defaults and saving byte-identically (also an ordinary dock); roles (owner fixed, only the owner names
captains, crew cannot manage, removal releases the berth, public boarding makes visitors guests); conservation of the
power tap (400 E/t, never past capacity), oxygen tap (200 O₂/s, never below empty), reactor (2 fuel → 400 E, no burn
without room for a whole unit), life support with 3 people (air incl. water's O₂ drops by exactly 3, energy by 60 +
3×20 + 20×40), no power → offline and nothing made, bay service (10 fuel + 60 O₂ a second, sums unchanged, capped by the
craft's room, nothing from empty reserves); Flagship Yard delivery atomicity (5 + 7 trusses of 25 accounted for, partial
hull delivery, empty-handed delivery changes nothing, a broken yard drops all 16 trusses and 3 plates); bays (place =
ship's place, listed from the Moon as "Odyssey Harbour · Bay 1" at the Moon → Earth-orbit fuel, no bay-to-bay journeys,
an occupied bay diverts the second ship to bay 2, a travelling ship's bays vanish and its hangar refuses launches, an
arrival for a departed carrier lands elsewhere); two Odysseys independent (cells, bays, places, hangar state, reserves,
roles). The GameTest server has no Starhaven dimensions, so these tests use records and bays registered in the test
level; the interior cell, taps on real networks and journeys are covered by the self-test below. All Stage 1–5 tests
still pass (97).

### Self-test phase 8 / 8b (`runSelftest8`, `runSelftest8b`; fresh world in `build/selftest8`, port 25715) → **32/32 and 4/4 passed**
Config in `build/selftest8/config/starhaven.properties`: `odyssey.build_seconds=30`, `travel.time_percent=20`.
Two joined server-side players (pilot = owner, crewmate). Real code paths: Fabricator crafting, block placement from the
item, the yard/bridge/people/engineering/life-support screens' actions (`Panels.act`), Docking Port screen actions,
shuttle navigation and launch, block use through `ServerPlayerGameMode.useItemOn` (berths, lockers), block breaking.
- One of each recipe fabricated (yard ×1, truss ×2, plating ×2, core, module, drive, hangar systems); the yard placed
  from its item in Earth orbit (advancement), ordered as "Aurora" by the pilot.
- Deliveries: the pilot keel + hull + reactor, the crewmate life support + drive + fit-out; the crewmate's spare module
  stays in the inventory; both credited. Build period 600 ticks: **held at 61 ticks for 100 ticks** while both were on
  Earth, then commissioned (539 ticks): vessel 1, cell 0, hull at (3040, 94, 3000), clear of the deck, interior fitted
  (helm, reactor, taps, 4 bays), battery 125,000 E, tanks empty; advancement for owner and contributor.
- Boarding: owner aboard; the crewmate refused until invited as crew from the comms screen.
- 16 water buckets → 64 water; 48 Fuel Canisters → 4,800 fuel; crew cannot open boarding; reactor burned 10 fuel in
  5 s (≤ 2/s); air made from water; both breathe the ship's air.
- Taps on real networks: a refill station on the oxygen tap gave the crewmate's suit **+27 O₂ = ship −27 O₂**; an Oxygen
  Generator between a power tap and the oxygen tap ran on **12 E/t from the ship** and pushed **20 O₂/s into the ship**.
- Bay service into a Kestrel ("Scout", created in bay 1 by the harness): 300 fuel and 1,021 O₂ in 593 ticks, **ship +
  Scout fuel constant** (4,790 = 4,490 + 300).
- Journey Earth orbit → lunar orbit: crew refused at the helm; departure check 2 aboard, nobody away, Scout docked;
  **750 fuel charged once**; no hull while crossing; both walked the decks breathing ship air; the crewmate disconnected
  (journey advanced with the owner aboard), then the owner too (**paused for 40 ticks**), both reconnected **aboard in the
  same cell, the crewmate within 2 blocks of where they left**; arrival at a free point (1344, 140, 6144), fuel 3,740 =
  4,490 − 750; first-voyage and co-operative-expedition advancements; Scout came along in bay 1.
- Expedition: Scout (300 fuel) launched from bay 1 through the open hangar to the Moon (64 fuel); the carrier tracked it
  as away (moon), the departure check then demanded confirmation and refused without it; lunar basalt mined into the hold
  (+16 regolith handed over); back via **"Odyssey Aurora · Bay 1"** in navigation, assisted docking into bay 1 (345 ticks),
  no longer away, docking advancement, **cargo intact (17/17)**, unloaded; bay service refuelled it with **ship + Scout
  fuel constant**, then "unload" returned all its fuel to the ship.
- Berths: claimed at the plaque (pilot, with locker) and on the bunk (crewmate, respawn set aboard); someone else's bunk
  stays theirs; the pilot's locker does not open for the crewmate and opens for the pilot; crew built a block aboard;
  the reactor could not be broken.
- Journey home started (Earth orbit, 750 fuel), both logged out aboard at transit tick 40 of 240, server stopped.
- **Phase 8b after the restart**: record, journey (tick 40, fuel 3,130), roles, berths, lockers, participants, bays
  persisted; both reconnected aboard; interior systems, the crew's block and the generator still there; Scout (same UUID)
  in bay 1; the journey **resumed and arrived in Earth orbit with no second fuel charge (3,130)**, the hull in Earth orbit,
  no stale hull in lunar orbit, both still aboard, life support online (44,100 E).
- Found and fixed by these runs: the arrival glide spawned the hull 600 blocks out in an unloaded chunk (it never ticked);
  the electrolyser could drain the battery to zero and take life support offline (it now keeps a tenth); entity references
  across a cell unload in the harness.
- Harness shortcuts (reported in the report too): raw materials and the remaining components handed over; research
  unlocked directly; a Skylark parked on the yard deck as the tether anchor; the Kestrel created in bay 1; a second power
  tap placed beside the test generator; time-scaled build and travel.

### Not tested here
Production JAR on a plain Fabric server, real clients (screens, renderer stub, transit HUD aboard, hangar local flight
by hand), Sodium/Iris, migration on a copy of a Stage 5 world (no saved meaning changed; the record round trip is the
GameTest evidence), phases 1–7 except 7h.

### Wayfarer regression — `runSelftest7h` (fresh world, port 25716, `travel.time_percent=20`, `capstone.time_percent=5`) → **16/16 passed**
Relay, route, Wayfarer jump Saturn orbit → Viridia and home to Earth, unchanged by the shared `ShipClass`/`Travel`/
`Vessels`/`Upgrade` edits.
## Stage 6E (workstream checkpoint, not a release) — the Elysian system, 2026-12-01 (this sandbox: 4 cores, 15 GB shared with two other workstreams, no GPU, no sound)
Details and ids: `docs/STAGE6_ELYSIAN.md`.
- `./gradlew build runGametest --max-workers=2`: **106/106 passed** (6 new `ElysianGameTests`; `OreGameTests` now 27 ores
  and three more world tests). Terrain cost 5.4 ms per chunk-sample (three shapes); Elysian crossing 28 min, 3,497 fuel.
- `./gradlew runElysianCheck` (dev dedicated server, port 25720, fresh world each run, 11×11 chunks per world generated
  and every block counted, then 60 s natural-spawning watches): **3 runs, all passed**; the numbers of the final run
  (after the screenshot fixes) are in `STAGE6_ELYSIAN.md`. Bugs found by the runs and screenshots and fixed: glowcap
  cave life scanned only below y 50 while the carver's caves are y 50–100 (182 → 716 glowcaps per 121 chunks);
  plume trees in a landmass's shadow rendered black (now only under open sky); one-block waterfalls looked like poles
  (now three wide); the puffkin model's feeler parts were misnamed (client model crash, caught by the first client run);
  over-busy turf textures; lagoon water fog too bright.
- `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runElysianShots`: 27 screenshots of the final world in
  `docs/screenshots/stage6_elysian/` (terrain of every world, day/sunset/night skies, Aurora's aurora, a glowcap cave,
  the reef under water, the three Pathfinder sites and the orbit relay, an Updraft Turbine on a rim, a Wave Generator
  on the sea; the wildlife pictures are posed: animals placed and frozen in front of the camera — natural spawning is
  measured by runElysianCheck). The client was killed twice by the kernel for lack of memory while other workstreams'
  servers ran, so the set was shot in three runs on the same world (`elysian-shots` marker lists scene prefixes).
- Not tested here: the production JAR on a dedicated server, migration, the Stage 1–5 self-test chain, Sodium/Iris,
  multiplayer, sound, frame rate on real hardware; the route research to Elysian (6D) is not learnable yet.

## 0.5.1 hotfix: Kestrel cabin (passenger in the wall), 2026-12-02 (this sandbox: 4 cores, load average 18–31, no GPU)
Branch `fix/kestrel-cabin` from `3ec46ac` (0.5.0-stage5). Player report: in a Kestrel "in transit to Earth orbit" the
passenger sat inside the cabin wall; make the Kestrel bigger. Details and trade-offs: DECISIONS 62 (52 on the 0.5.1 branch).

**Root cause.** The Kestrel model had a one-seat cockpit (bulkhead at z −16). `SkylarkEntity.getPassengerAttachmentPoint`
put passenger 1 at `KESTREL_FORWARD − 1.1` blocks, z −8.4 texels: behind the bulkhead, inside the fuselage and the aft
fairing. Re-checked with the new whole-body check against the 0.5.0 geometry: eye 0.00 texels from `cabin_fairing`,
head 5.1 texels into it, torso 6.1 texels into `fuselage`, legs into `belly` and the bulkhead, no view out.

**Generator (`python3 tools/art/generate_ship_textures.py`)** — new `check_occupants` (pilot and every passenger: eye
clearance, head, torso, arms, legs vs every hull and glass box but the occupant's own seat, occupants vs each other,
passenger side views, the Kestrel passenger's view ahead past the pilot). Real output:
- Skylark: pilot body clear (legs touch the side console, within the 0.25-texel tolerance), eye 3.1.
- Kestrel: pilot clear (nearest: right arm 0.3 from the side console), eye 3.1, head top y 37.4 under the roof at 43;
  passenger clear (nearest 0.9 from the cabin step), eye 3.1, head top 40.4; side view 91 % / 91 %, ahead past the
  pilot 100 %. `check_cockpit` (pilot view) still passes: 41 % of the upper sphere visible.
- Condor: pilot and all 5 passengers clear (nearest 1.8 texels from the walls); side views 30–100 %. The 0.5.0 layout
  failed: passengers 3 and 5 had arms 1.25 texels in the cabin walls and the row of three overlapped each other; now
  rows 2 + 2 + 1.
- Planetary vehicles (`generate_vehicle_models.py`, run report-only): the rover, exosuit and submersible drivers graze
  their dash screens/side consoles by 0.3–2.3 texels (the submersible's legs also cross its own seat box). Not changed
  in this hotfix (their models stay byte-identical); recorded as follow-up work.
- Re-running both generators reproduces the committed textures, `ShipGeometry`, `CockpitSeats`, `VehicleGeometry` and
  `VehicleSeats` byte for byte.

**GameTests** — `./gradlew build runGametest`: **98/98 passed** on commit `02f91b4` (the 97 earlier + new
`passengersSitInTheirGeneratedSeats`: boards every seat of a Kestrel and a Condor with mock players and checks each
passenger's riding position equals its generated seat and its body faces the nose; also the Kestrel's 4 × 7 footprint).
The first run that day failed `alienCropsGrowOnTraysAndSoil` (60 random ticks, no growth; passed on the rerun). After the
glass render-type change (client-only, not loaded by the GameTest server) two more runs gave 97/98: both times only
`marsRegionsAndTerrain`'s CPU timing assertion (27.4 and 23.9 ms per chunk against a 15 ms budget, load average 24–31 on
4 cores); this branch changes no Mars or world-generation code.

**Real client (Xvfb, dev client, `-Xmx1400m`, own run dir `build/kestrelshots`, marker `kestrel-shots`, a copy of the
GameTest world)** — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runKestrelShots`: 34 screenshots, saved as
`docs/screenshots/kestrel_cabin/*.jpg`. A Kestrel and a Condor on a flat pad with every seat filled: the camera player in
one seat, client-side stand-in players (suited `RemotePlayer`s, positioned by the real client passenger code) in the
others. The log confirms the stand-ins sit on the generated seats (pilot 0.4625 up / 1.375 forward, passenger 0.65 up /
0.0625 forward; seat surface − 0.6 player attachment).
- Kestrel landed: port, starboard, front quarter, aft quarter, above, head-on; pilot first person (ahead, right,
  looking back), passenger first person (ahead, ahead-right, left, right, down), third person from both seats with the
  head turned. Kestrel in the transit lane (Overworld → Moon): third person back/side/front quarter, passenger first
  and third person. Condor: four exterior views, first person from passengers 1, 3, 4, 5, third person from seat 3.
- Inspected: nobody clips in any of them. Heads stay under the roofs, legs inside the cabins, the pilot's suited
  shoulders show either side of the seat back from the passenger seat, Condor passengers sit one per window.
- **Second bug found by these shots and fixed**: from outside, occupants drawn after the ship were invisible behind the
  glass (`entityTranslucentCull` is flushed with depth writes before the next entity draws; whether a player showed
  depended on entity order). Glass now uses `ShipGlassRenderType` (same state, no depth write); the rover, exosuit and
  submersible glass too. Before the fix the stand-ins were missing from every exterior shot; after it they all show.
- The first run labelled sideways looks mirrored (`look(+80)` turns right); labels fixed and files renamed.

**Not tested here**: production JAR on a dedicated server and a production client (the coordinator's 0.5.1 release
step); Sodium/Iris with the new glass render type; a world from 0.5.0 with a Kestrel parked (seat positions are computed
live and the registry ids, entity size and pad footprint are unchanged, so no migration is needed, but it was not run).
Two real players were not available: the passenger seats were filled with client-side stand-ins.

## Stage 5 addition — everyday-resource ores, 2026-12-01 (this sandbox: 4 cores, no GPU)
21 new ore blocks (ids and veins in `STAGE5_CONTENT.md`). Evidence, kept apart:

**GameTests** — `./gradlew build runGametest` → **97/97 passed** (the 83 earlier + 14 new `OreGameTests`; run twice,
before and after the vein-count change below, 97/97 both times). New tests: `worldOresRegisteredWithVanillaTiers` (all 21 registered as block + item in table order;
DropExperienceBlock with vanilla's XP range read from the block; wooden/stone/iron pickaxe and shovel checked with
`isCorrectToolForDrops`; hardness = host + 1.5; host's sound; block and item tags `c:ores`, `c:ores/<mineral>`,
`minecraft:<mineral>_ores`); `worldOresDropTheirVanillaItems` (each loot table evaluated 40× with a plain pickaxe — right
vanilla item, count in vanilla's range — once with silk touch — the ore block — and 40× with fortune III — more than
without; smelting and blasting the ore block give vanilla's result); `oresGenerate<World>` × 12 (the ore feature is listed
in the underground-ores step of every biome of that world and of no other; it is a `minecraft:ore` feature whose only
target is the host; placed for real in the test level in a 8×7×8 cube of host over a stone floor it replaced host only,
e.g. titan_coal_ore 21 blocks, mars_copper_ore 10, enceladus_emerald_ore 2; its height range overlaps the world's solid
terrain sampled from the real noise settings with seed 987654321 — 2 % solid for the belt, 5 % Aetheris, 48–100 %
elsewhere). The feature-order tests (`marsBiomeFeatureOrder`, `halcyonFeatureOrder`, all Starhaven biomes) still pass.

**Real world generation (dev dedicated server)** — `./gradlew runOreCheck` (new `OreWorldCheck`, fresh world in
`build/orecheck`, port 25641, seed 20261201): every world generated for real in a 9×9-chunk area around the origin,
each ore counted → **58/58 checks passed**, 59.8 s. Blocks per chunk (vanilla overworld for comparison: coal ~130,
iron/copper ~70–80, redstone ~25, gold ~15–20, lapis ~8, diamond ~4, emerald a few in mountains):

| ore | blocks / chunk | chunks with it | y | against host |
|---|---|---|---|---|
| moon_iron_ore / moon_copper_ore | 80.6 / 77.1 | 81 / 81 | −51..64 / −35..70 | 6532/6532, 6238/6242 |
| mars_copper_ore / mars_redstone_ore | 81.3 / 32.9 | 81 / 81 | −35..91 / −62..20 | 6581/6582, 2666/2668 |
| mercury_gold_ore / mercury_iron_ore | 20.3 / 71.1 | 81 / 81 | −62..32 / −43..69 | 1641/1642, 5758/5759 |
| venus_gold_ore / venus_redstone_ore | 20.5 / 27.9 | 81 / 81 | −63..39 / −62..24 | 1657/1660, 2258/2258 |
| asteroid_diamond_ore / asteroid_gold_ore | 0.9 / 0.5 | 18 / 8 | 25..223 / 70..223 | 70/70, 39/39 |
| europa_lapis_ore / europa_copper_ore | 9.3 / 57.9 | 78 / 81 | −62..−10 / −63..−8 | 752/752, 4676/4687 |
| titan_coal_ore | 149.5 | 81 | −43..55 | 11665/12111 |
| enceladus_emerald_ore | 2.1 | 69 | −38..71 | 173/173 |
| viridia_coal_ore / viridia_emerald_ore | 134.0 / 2.0 | 81 / 68 | −23..69 / −18..66 | 10440/10851, 159/159 |
| neridia_lapis_ore / neridia_copper_ore | 13.1 / 80.6 | 79 / 81 | −62..31 / −63..59 | 1062/1062, 6521/6527 |
| aetheris_diamond_ore | 2.3 | 31 | 46..151 | 184/184 |
| vulkar_gold_ore / vulkar_redstone_ore | 20.5 / 27.9 | 81 / 81 | −63..39 / −62..24 | 1657/1660, 2257/2257 |

"Against host" = ore blocks with at least one host-stone neighbour (the rest are enclosed by their own vein; no ore was
found in any other rock). A first run had coal at ~270–300 per chunk, gold ~33, lapis 15–22 and belt gold 0.3: the
counts were lowered (coal 20→10, gold 5–6→3, redstone 7–8→5, lapis 5→3) and belt gold raised (14→30) before the run
above. The belt is mostly empty space, so its ores are found in fewer chunks: by design they are a reward for mining
the asteroids.

**Production dedicated server** — the built JAR + Fabric API in `mods/` (`build/prodserver-ores`, `nogui`, port 25643,
fresh world, seed 424242): started in 6.5 s with no new errors; `/execute in starhaven:<world> run place feature
starhaven:<ore>` at a force-loaded origin placed **18 of 21 features on the first try** and the other three
(`enceladus_emerald_ore`, `viridia_emerald_ore`: size-3 veins, which place nothing on many tries, like vanilla's emerald;
`asteroid_diamond_ore`: the first point was not in asteroid rock) on retries (4/12, 2/8, 3/8 tries placed).

**Other**: `python3 tools/check/check_lang.py` → 0 missing keys. Generators re-run (`generate_ore_data.py`,
`generate_mars_data.py`, `generate_stage4_worlds.py`, `generate_stage5_worlds.py`, `generate_stage5_data.py`,
`tools/art/generate_textures_ores.py`): the only changes to existing files are the new feature ids in the biome lists,
the new tag values, lang keys and the handbook lines.

**Not tested (honestly)**: the self-tests `runSelftest1..7` (not run, by instruction); a real client (the textures were
only reviewed on `docs/art/contact_sheet_ores.png`, never rendered in game); an older world (no saved data changed and
the ores only generate in new chunks, so no migration is needed — but this was not run on a copy of a Stage 4/5 world);
mining by a real player (tool tiers and drops were checked through the loot tables and `isCorrectToolForDrops`).

## Stage 5 (0.5.0-stage5) — The Frontier Update, release testing, 2026-12-01 (this sandbox: 4 cores, no GPU, no sound)
Three kinds of evidence, kept apart: **automated** (GameTests; dev dedicated-server self-tests with a joined fake
player), **real production runs** (the release JAR on a plain Fabric server, production clients), **real-client
screenshots** (Xvfb + Mesa llvmpipe software rendering). Workstream checkpoints (5C, 5D, 5E, audio, shaders) have their
own sections below; this section is the integrated release.

### GameTests — `./gradlew runGametest` → **83/83 passed** (after every workstream was merged)
Stage 5's own (`Stage5GameTests`, 19): vent / geothermal / wind generators need their surroundings; arc furnace on a
battery bank; regolith processor makes O₂; collector and condenser only on their worlds; honest habitat pressure states;
retired beacon salvage; journey times follow the distance model (Saturn 8–12 min); local flight burns fuel and lands;
crews share research; private pads stay private; survey finds nearest sites on the 48-block grid; Venus pressure by
altitude; steering deadzone + gradient; Selkie holds depth / floats up with a dead battery (real entities in water);
Condor seats six; the interstellar rules (20 min, 16 with an Ion Drive, Wayfarer only, the drive cuts fuel so a full
tank covers the round trip); Elevator Pads ride up past a blocked pad; a row of Battery Banks is one grid (and the
Stage 3 power blocks conduct). Plus `HalcyonGameTests` (10), `CreatureGameTests` (6), `HalcyonCreatureGameTests` (8)
and all Stage 1–4 tests. The Mars terrain timing test (`< 15 ms per chunk`) failed in 4 runs taken while 3–5 agents
were building in parallel (load average 8–16 on 4 cores: 18.6–24.9 ms); on a quiet machine it measured 7.9–12.1 ms.

### Survival self-tests on a fresh world (dev dedicated server, `travel.time_percent=20`)
- **Phases 1–6** (`runSelftest1…6`, chained through `build/selftest`): **149/149** — phase 1 41, phase 2 8, phase 3 43,
  phase 4 8, phase 5 44, phase 6 5. The new first-habitat guide hints fire in order (`ls_water`, `ls_power`,
  `ls_generator`, `ls_sealed`, `ls_distributor`, `refill_station`, `ls_reserve`); the retired beacon salvages and
  does not teleport. Two harness problems were found on the way and fixed: the beacon's salvage overflowed the test
  pilot's full inventory in phase 3 (items handed over were silently dropped), and a previous phase's server still
  held the port (the runner now waits for a free port).
- **Phase 7, the grand tour** (`runSelftest7`, fresh world in `build/selftest7`): every Stage 4 destination through
  the transit lane (Europa's wildlife spawns naturally around the sub: 26 Frostglints, 3 Ventshells, 5 Lantern Bells,
  5 Ribbonjaws within 128 blocks in an earlier run), then **the road to Halcyon**.
- **Final round on the release code** (fresh worlds, after every merge and fix): phases 1–6 **149/149** (41, 8, 43, 8,
  44, 5) and the grand tour **105/105** — every solar-system destination, then relay → route → Wayfarer jump Saturn
  orbit → Viridia (1,607 fuel of 9,000, 240 s at 20 %), out on `viridia_highlands`, home to Earth with 5,537 fuel left.
- **Phase 7h, the road to Halcyon alone** (`runSelftest7h`, `capstone.time_percent=5`): **all passed** — the relay
  aligned in 600 ticks on four battery banks (389,800 of 480,000 E left), the array charted the route in 1,199 ticks,
  the pilot learned it in 17 ticks, a Wayfarer with the Interstellar Drive jumped Saturn orbit → Viridia (1,607 fuel of
  9,000, 378,429,218,903,200 km, 240 s at 20 %), the pilot walked out on `viridia_highlands` breathing the planet's own
  air, and the Wayfarer flew home to Earth with 5,537 fuel left. Three real bugs were found by this run and fixed:
  Battery Banks / Fuel Cells / Water Extractors / Atmospheric Processors never conducted (since Stage 3); the array's
  visit check; and the test pilot being reeled away by the spacewalk tether (the shuttle parked on the deck now anchors
  it, as in play).

### Migration (copies only; the original Stage 4 world stays in `build/selftest-prev-0917`)
- The world left by the Stage 4 build's phase 1–6 chain (history `0.4.0-stage4 (data 4)` only) was copied twice.
- **Dev server, `runSelftestMigr`** (phase 6 checks on the copy, opened by the Stage 5 code): **5/5 passed**; **0
  `[migrate]` lines** (by design: no saved meaning changed in Stage 5, data version stays 4); history now
  `0.4.0-stage4 (data 4)`, `0.5.0-stage5 (data 4)`. Phase 2 and phase 4 checks on the same copy fail by design: they
  look for the pilot where phases 1 and 3 left them (Earth, the station), and this world is the end of phase 6 (Mars).
- **Production**: `release/starhaven-0.5.0-stage5.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 server
  (`fabric-server-launch`, loader 0.16.14, `nogui`, offline) with the second copy: ready in 2.1 s, no Starhaven error,
  0 `[migrate]` lines; stopped (saved) and started again (2.4 s); a **production client** (`prodClientJoin`, Pilot1)
  loaded all 20 sky profiles and **joined** — `docs/screenshots/stage5/production_client_joined_migrated_world.jpg`;
  disconnect and stop saved (`level.dat` rewritten at shutdown).
- **Bug found by the production client and fixed**: the merged Lantern Slug model's part names were renamed by the
  model generator's de-duplication, so every production client failed to load resources and hung on the loading screen.
  The dev screenshot runs had happened before that merge. Fixed in the generator; the release JAR was rebuilt.

### Real-client screenshots (dev client, Xvfb, software rendering)
- Overworld sky (6): day, sunset with the full Moon rising opposite the Sun, full moon, half moon lit from below after
  sunset, Milky Way, rain — `docs/screenshots/stage5/sky_earth_*`.
- Stage 5 screens at GUI scale 2 and 3 (18): Shipyard modules (scrolls, tooltip), scrolled, build tab with the Condor;
  Docking Port with a ship beside its pad; Navigation solar map (Jupiter hover tooltip, Saturn selected, long problem
  clipped with tooltip); Crew; PDA Manual; the capstone machines and the array's screen — `docs/screenshots/stage5/s5_*`.
  The first round found 6 layout problems (hint under the view button, label past the map edge, route problem over the
  Launch button, PDA Audio button on the Crew button, item-less machines showing a slot and cut-off status, dock button
  over its text); all were fixed and re-shot.
- Halcyon (11): Viridia day/sky/night, Neridia day/dusk, Aetheris islands and the cloud sea below, Vulkar day/night,
  Halcyon orbit with Viridia below — `docs/screenshots/stage5_halcyon/`. Found and fixed: the unlit side of a planet
  showed as a black disc in a daylit sky (renderer: the dark side now fades into the sky by day).
- Shaders: Sodium 0.8.13 + Iris 1.8.14 + `StarhavenShaders-0.5.0-stage5.zip` with the **0.5.0 production JAR**
  (`prodClientShaders`): the pack loads ("Using shaderpack"), the Moon world renders Earth with its night lights and
  the galactic band (`docs/screenshots/stage5/production_iris_sodium_shaders_moon.jpg`). The pack's own tests (17 dimensions, 3 presets, 0 compile errors)
  ran on the 0.4.0 JAR — `docs/SHADERS.md`.

- **Bug reported by the user after release, fixed**: you floated alone during a journey — the ship renderer still
  skipped ships in the transit state (left over from Stage 1's loading-overlay transit). Ships are now drawn while
  crossing the lane (gear up, engines lit, lit by the stars); local flight shows gear up too. Real-client screenshots of
  a Skylark en route to the Moon: `docs/screenshots/stage5/s5_transit_first_person.jpg`, `s5_transit_third_person.jpg`.

- **Bug reported by the user, fixed**: landing on a dock in local flight lagged and shook the camera until a relog.
  Cause: control of the ship passes between the pilot's client (flying) and the server (everything else), and at the
  hand-over the two copies were never re-synced — at take-off the client discarded the server's lifted position, so
  the server kept a stale copy, then flew that copy onto the pad while the client was pulled back and forth. Now the
  server sends its exact position at every hand-over and the client takes the server's last position before steering.
  Real-client check (`dock-landing` plan, client vs server logged every tick): take-off, hover, assisted landing onto
  the pad — client and server identical once landed (5000.5, 68.0, 4997.5, yaw 90), camera steady.

### Not tested (honestly)
- Nothing was **heard**: the sandbox has no sound device.
- Shaders on macOS, Windows or a real GPU; the Overworld sky and the Halcyon worlds **with** the shader pack (the
  keyboard-driven teleport in the production client did not reach the window).
- Several real people together (crews, Condor passengers, pad access) — only fake/mock players.
- GUI scale 1 and 4 screenshots; Halcyon wildlife in a real client (Python renders of the models only).
- Performance with many players across 19 dimensions: only single-player/fake-player measurements (server tick
  3.2–3.8 ms with Halcyon wildlife loaded in the creature check).

## Stage 5E (checkpoint, not a release) — Halcyon wildlife, 2026-12-01
- `./gradlew build runGametest` → **82/82 GameTests passed in five consecutive final runs** (the 74 earlier ones and 8
  new `HalcyonCreatureGameTests`; details in `docs/CREATURES.md`, "Halcyon GameTests"). Logged numbers: 57 sound
  slots wired to the creature kit across 17 species; Spore Crawler curled at tick 21–45 and Ash Delver buried at tick
  22 with a survival player 4 blocks away (the delver first ran — fixed: a burrower on its own ground digs in instead
  of fleeing); a Cinder Skink dropped into lava stood on basalt again after 23–71 ticks; a Seep Crab pushed 24.5
  blocks out walked back into its band in 182–216 ticks; a Shardwing blown 25
  blocks out over empty air was flagged lost after 11 ticks, never sank below the island top + 1 and was back over its
  island at tick 240–250. Before the final runs the new AI tests were flaky (about one run in three): the GameTest
  server only entity-ticks the chunks its plots force (another test's cleanup can clear a forced flag) and vanilla
  despawns wildlife far from the nearest player, which is often another test's mock player — the tests now use their
  own chunk tickets and persistent animals. One of the intermediate runs also failed the pre-existing
  `alienCropsGrowOnTraysAndSoil` (random ticks, "the sunpod grew on the tray: age 0"), unrelated to wildlife. The Europa tests still pass (Frostglint fled 2.7 → 8.1 blocks; Ribbonjaw warned at tick 2, bit
  at tick 92, 20 → 18 health).
- Real natural spawning on a dev dedicated server, `./gradlew runCreatureCheck` (new; fresh world in
  `build/creaturecheck`, port 25633, report `creature-report.txt`): a creative test player waits 60 s at each world's
  origin (Viridia by day and by night); **nothing is spawned by the harness**. Counts within 128 blocks:

  | Run | Viridia day | Viridia night | Neridia | Aetheris | Vulkar | Result |
  |---|---|---|---|---|---|---|
  | 1 | Mossback 4, Spore Crawler 5, Glider 15, Glowmoth 0 | 7 / 6 / 15 / **0** | Reefdart 24, Slug 5, Deepwing 1 (y 33), Crab 16 | Cloudbell 9 (y 52..120), Shardwing 18 (y 56..118) | Skink 17 (y 54..59), Delver 5 | 1 check failed (see below) |
  | 2 | 4 / 5 / 6 / 0 | 4 / 7 / 6 / **0** | 20 / 5 / 1 (y 32) / 15 | 11 / 15 | 15 / 5 | passed, moths missing |
  | 3 | 6 / 6 / 6 / 0 | 12 / 5 / 7 / **15** | 22 / 5 / 0 / 17 | 11 / 17 | 10 / 6 | 1 check failed (stone patch) |
  | 4 | 4 / 5 / 5 / 0 | **0** / 5 / 7 / 16 | 26 / 5 / 0 / 15 | 11 / 16 | 13 / 5 (16/18 on own ground: 2 skinks on ember moss) | passed; Mossbacks despawned at night |
  | 5 | 9 / 7 / 5 / 0 | 9 / 5 / 5 / 18 | 20 / 5 / 1 (y 30) / 15 | 10 (y 50..115) / 17 (y 59..87) | 13 (y 53..55) / 5 | 1 skink **in lava** |
  | 6 (final code) | 10 / 7 / 6 / 0 | 11 / 6 / 6 / 15 (y 71..77) | 24 / 6 / 0 / 17 | 10 (y 66..110) / 17 (y 65..103) | 15 (y 54) / 6 | **ALL PASSED** (214 checks) |
  Run 1 found two real problems: **no Glowmoth at night** — the Parasol Gliders (15) had filled the shared ambient cap;
  the gliders moved to their own cap of 5 (the night count was still 0 in run 2 because the harness set the clock on
  the Viridia level, whose own day-time setter does nothing; run 3 sets the shared overworld clock) — and a check that
  read the block under a skink's centre (lava) while its hitbox stood on the basalt edge (the check now reads the
  supporting block; no animal was ever inside lava). Run 3 found a Spore Crawler on a patch of Viridia stone: walkers
  spawn and choose destinations on their own ground, but a path may cross other rock; the check now asks for ≥ 80 %
  on their own ground and lists the rest. Run 4 showed a herd of Mossbacks gone within a minute — vanilla's random
  despawn beyond 32 blocks, while their category only refills every 20 s; creature-category species now keep to
  vanilla animals' rule (no random despawn while loaded; never saved all the same). Run 5 found a Cinder Skink standing
  in lava at the lava's edge (spawning and paths never put it there; most likely shouldered off the edge by its group):
  walkers now scramble out of lava (and water, unless amphibious) at once — the new `skinkClimbsStraightOutOfLava` test.
  Run 6 is the final code. Every run is a fresh world. Server tick 2.1–5.0 ms with
  14–47 animals loaded around the player; every Aetheris flier was in its island band (never lost, all above y 48),
  no Vulkar animal in lava, every walker on its own ground in the final run.
- Not tested: a real client (no in-game screenshots of the Halcyon animals; the contact sheet and preview sheets are
  the Python render of the same geometry and textures), the production JAR on a separate Fabric server (no Fabric
  server launcher in this sandbox), selftests 1–7 (left to the lead as instructed), long-term population behaviour
  (each world was watched for 60 s, once per run).

## Stage 5D (checkpoint, not a release) — the Halcyon system, 2026-12-01
- `./gradlew build runGametest` → **68/68 GameTests passed** (all older tests and the 10 new `HalcyonGameTests`):
  the five dimensions decode against the live registries (own dimension types, noise generators, own biomes; Vulkar
  ultrawarm); environments (Viridia breathable 0.9 g; Neridia 1.1 g; Aetheris 0.3 g cold; Vulkar hot); terrain sampled
  with a seed — Viridia 59..77 with 14/144 columns under its rivers and seas, Neridia 26..70 with 99/144 under the sea
  and 31/1600 trench columns below y 0, Vulkar 50..81 with 18/144 under lava, origins dry; Aetheris islands over 89/256
  columns, nothing below y 8, an island within 64 blocks of 30/30 random landing points (Neridia: land within 64 for
  30/30); density cost 0.06–0.48 ms per sampled chunk (Mars in the same run: 7.93 ms); one global feature order over
  all Starhaven biomes; every Halcyon resource used by a Fabricator blueprint or a crafting/smelting recipe; a Methane
  Harvester beside two methane seeps fills a Fuel Canister from battery power (real block entities, 240 ticks); the
  Tidal Generator refuses dry land and makes power in a glass basin of water on Earth (≤ a third of Neridia's);
  sunpods and spirecane grow on Hydroponic Trays; a Vulkar probe wreck built in the test level has a barrel whose
  loot unpacks with the survey log and ≥ 3 stacks. One earlier run failed only `marsRegionsAndTerrain` (24.9 ms per
  chunk against a 15 ms limit) while the machine's load average was 12–15 from other builds; the reruns gave 12.1 and
  7.9 ms and passed.
- Real dedicated server (dev run, `./gradlew runHalcyonCheck`, fresh world, seed 20261201): all five dimensions load
  and generate 81 chunks each around the origin in 26 s; report `build/halcyoncheck/halcyon-report.txt` — Viridia's
  surface 63 % teal soil, 28 % parasol canopy, glowfronds, sporebells and wild crops; Neridia 60 % sea with 201
  methane seeps within 6 chunks of the origin, abyssal nodules, reefs and a trench vent; Aetheris 53 % empty columns
  between islands and nothing below y 0; Vulkar basalt with 7 % lava surface, obsidian shores and rhenium ore; the
  probe wreck nearest the origin found with its loot table in every dimension. This run found that the origin cell's
  wreck was never generated when it lay at negative x/z (fixed; Stage 4's `DestinationSites` has the same pattern).
- Not tested: the production JAR on a separate Fabric server, a real client (no screenshots of the new skies or
  blocks yet — the sky contact sheet uses the Python mock of the renderer), travel to Halcyon (the interstellar route
  is the lead's work), music (each biome borrows an existing Starhaven track).

## Stage 5 audio (folded-in Stage 4.5) — 2026-12-01, this sandbox
- **Assets** (`python3 tools/audio/generate_audio_stage5.py --verify`): every one of the 157 effect files and 31
  tracks decodes as Vorbis, effects are mono, no peak above −1 dBFS, no effect starts later than 50 ms, every track is
  150–240 s, all 16 Stage 5 loops pass the seam check (`submarine_water` first failed on spectral distance 1.62 —
  an encoder artefact on an empty top octave — and passes at 0.96 with a faint hull hiss), `sounds.json` references
  only existing files and every file is referenced, every Stage 5 event is registered in `ModSounds` and every
  subtitle is in the lang file. Music: 31 tracks, 5,270 s (87.8 min); sounds folder 47 MB. → STAGE 5 VERIFY OK.
- **Build and GameTests**: `./gradlew build` OK; `./gradlew runGametest` → All 39 required tests passed.
- **Real client walk** (`xvfb-run … runClientshots` with an `audio-walk` marker in `build/clientrun`, a copy of the
  stage 4 shots world; `[audio]` log lines). OpenAL could not open a device ("Failed to open OpenAL device"), so the
  sound engine never loaded: the log shows the managers' decisions (what they start, release and switch), **not
  playback**. Nothing was listened to; the OpenAL EFX low-pass path never ran (it falls back to volume-only muffling
  if EFX is missing at run time). Harness shortcuts (in the log): the copied world had no habitat, so the walk built a
  Room with `HabitatBuilder.buildFree` and added 2,000 O₂; it spawned a Skylark on Earth for the seat test. Final run
  (5th), in order, all as intended:
  | Step | Logged result |
  |---|---|
  | kit on Earth | level change → Earth: world sounds stopped; music crossfade (5 s) to an Earth track; `ambient.earth` bed |
  | out on the Moon | level change; music context → Moon (Earthrise fits both, so it kept playing); once the server reports vacuum: vacuum filter rises, breathing starts, `oxygen.suit_pressurise`, bed `ambient.suit` |
  | into the habitat | breathing stops; filter switches from "everything" to "outside only" (0.79/0.06 → 0.00/0.85); bed crossfade suit → `ambient.habitat`; music context → habitat after the 8 s hold (the playing track fits, so no cut) |
  | back out | breathing starts, pressurise cue, filter back to "everything" (0.85), bed → suit; music context back after 8 s; track ended at 136 s, 9 s silence |
  | PDA → Audio | screenshots `a5_pda_audio_button`, `a5_audio_settings`; settings saved on close |
  | Earth, Skylark seat | `ship.engine_start`, idle loop, `ship.fuel_warning` (empty tank), hover/thrust while the spawned shuttle settled; climbing out: `ship.shutdown`, loops released 1–3 s later (no restarts) |
  | to Mars | level change: world sounds stopped; music crossfade to Rust and Stars; `ambient.mars_wind` + suit bed, breathing |
  | death | "death: world sounds stopped"; respawn on Earth: level change, music crossfade, Earth bed |
  | leaving | "left the world: all Starhaven sounds stopped", music stopped |
- Bugs found by the walk and fixed: (1) the debug log read `getVolume()` of a sound the engine had not resolved (no
  device) → client crash with `-Dstarhaven.audiolog=true`; it now logs the event id only. (2) A place's playlist accepted
  the Earth "coming home" track, so Earth music kept playing on the Moon. (3) A ship's thrust loop flapped (released and
  restarted every few ticks) while its speed hovered at the threshold → speed smoothed, engines need a pilot, loops are
  released only after 3 s of silence. (4) Right after a world change the old world's air state was used for up to a
  second (breathing started on Earth) → breathing, oxygen cues, ambience and music wait 1.5 s after a world change.
  (5) Habitat machinery details were placed outside the walls (and muffled) → now heard inside.
- Not tested: audible playback, mixing balance and loudness by ear, OpenAL EFX on real drivers, Sodium/Iris and the
  production client/dedicated-server runs with this branch (the GameTest server ran the common code), rover, exosuit
  and submersible loops in a live session (code paths only compiled), multiplayer.

## Stage 5C — Europa wildlife (details: `docs/CREATURES.md`)
Real runs on 2026-12-01, same sandbox (shared with other agents: load average 8–11).
- **GameTests:** 6 new in `CreatureGameTests` (registration and biome spawners, habitat spawn rules incl. no spawns
  under open sky or in air, density caps and the giant's rarity, scanning an animal, Ribbonjaw warns ≥ 3 s before one
  nip of 2 HP, Frostglint flees). Final run **45/45 passed**. The pre-existing wall-clock `marsRegionsAndTerrain`
  check failed in 2 of 7 runs under load (22.8 / 33.7 ms per chunk vs < 15; 10.2 ms in the final run).
- **`runSelftest7`** (fresh world, dev dedicated server, real joined player): new step waits 30 s in the Selkie under
  Europa's ice with natural spawning only — run 3: 26 Frostglints, 3 Ventshells, 5 Lantern Bells, 5 Ribbonjaws,
  0 Veilwhales (1 in each of the two earlier runs), 39 loaded in all, every one under the ice; 10.9 ms/tick. Phase 7
  passed in full (3 runs).
- **Production dedicated server:** this branch's JAR + Fabric API, `nogui`: starts, all five species summoned in
  Europa's ocean tick for 10 s, clean stop.
- **Real client** (`runClientshots` with a `creature-shots` marker, Xvfb, software GL): 14 screenshots in
  `docs/screenshots/stage5_creatures/` (animals placed by the harness for close-ups, a live-AI scene, glow-only view,
  school under the ice, PDA). Not tested: a person playing among natural spawns; sound (vanilla placeholders).

## Stage 4 (0.4.0-stage4) — finite oxygen and the solar system
All results below are real runs on 2026-12-01 in this sandbox (4 cores, 15 GB RAM, no GPU: clients use software
OpenGL under Xvfb). "Harness" lines in the reports are shortcuts the test takes (moving the pilot, handing over vanilla
materials), each written into the report; everything else is the mod's own code running on a server.

### GameTests — 39/39 passed (`./gradlew runGametest`)
9 Stage 1 + 9 Stage 2 + 7 Stage 3 + 3 habitat looks + **6 Stage 4** (`Stage4GameTests`: suit tiers match the balance
targets, the generator stops for each reason (no water / no power / full / switched off), the distributor fills a
room and respects breaches, the refill station conserves oxygen exactly, a ship's reservoir is finite, legacy data
migrates once and only once) + **5 Stage 4 worlds** (`Stage4WorldGameTests`: surfaces have sane, varied heights,
Europa has an ocean under the ice, the belt has rocks and a home asteroid, every destination has a site near the
origin, routes need the right upgrades).

### Grand tour on a fresh world — `runSelftest7` → 80/80 passed (dedicated server, dev environment)
One pilot, a Kestrel and research, flown Earth → Mercury → Venus → asteroid belt → Jupiter orbit (new station) →
Europa → Saturn orbit (new station) → Titan → Enceladus, landing, checking ground and biome, the hazard of each place
and recovering every abandoned site's research sample. Real numbers from the report:
| Leg | Fuel (of tank) | Transit | Check at the destination |
|---|---|---|---|
| Earth → Mercury | 1,866 of 3,600 | 23 s | sunlight ×4.5; oxygen use doubled without Thermal Lining (10 O₂ in 5 s); Helios bunker 16 blocks from the landing |
| Mercury → Venus | 1,876 of 2,400 | 20 s | pressure hurts without the Pressure Layer, holds with it; crashed lander 192 blocks away |
| Venus → belt | 2,319 of 3,600 | 26 s | gravity 0.003; Asteroid Drill output in 399 ticks; prospector camp |
| belt → Jupiter orbit | 1,179 of 3,600 | 20 s | new station; radiation +10 in 5 s of spacewalk (twice other orbits); derelict station |
| Jupiter orbit → Europa | 200 | 8 s | 1,137 water and 388 sea-floor blocks under the landing; flooded lab at y −13 next to vents; Selkie Submersible: cabin air 1 O₂/s keeps the pilot breathing under water |
| Europa → Saturn orbit | 939 | 20 s | second new station; survey buoy |
| Saturn orbit → Titan | 148 | 8 s | methane lake; Methane Harvester fills a Fuel Canister in 239 ticks; methane rig |
| Titan → Enceladus | 288 | 8 s | plume observatory with a geyser vent beside it |
Upgrades were fitted by the harness per leg (Thermal Shielding, Deep-Space Drive, Pressure Hull, Heat Shield,
Radiation Shielding, Fuel Pod) — the route checks themselves are the real navigation code.

Bugs found by this tour and fixed: orbit dimensions skipped features (sites never generated) → orbits now use a
void noise generator; the Europa site was built on the ice instead of the sea floor; belt camps without an asteroid
under them; Titan lakes too rare; the sub's pilot could drown (air supply now kept full in any sealed craft); the
harness's own chunk waits (async tickets, `getChunkNow`), which had made the server watchdog fire.

### Stage 1–3 loops under finite oxygen — fresh world, in order
| Phase | Result | Time |
|---|---|---|
| `runSelftest1` Stage 1 loop (Earth → Moon, habitat, finite oxygen) | **41/41** | 260 s |
| `runSelftest2` after a restart | **8/8** | 17 s |
| `runSelftest3` Stage 2 loop (station, docks, Kestrel, Wayfarer) | **43/43** | 430 s |
| `runSelftest4` after a restart | **8/8** | 16 s |
| `runSelftest5` Stage 3 loop (Mars, base, rover, exosuit, storm, home) | **44/44** | 503 s |
| `runSelftest6` after a restart | **5/5** | see below |
Phase 1–2 ran on a fresh world; phases 3 and 5 needed harness changes for finite oxygen and were rerun from saved
copies of the world left by the previous phase (`after2`, `after4`), so the chain is one unbroken world lineage.
What the loops now do, as a player would:
- **Phase 1:** an Earth generator fills the first tank from the air; the tank is poured into the Skylark; on the Moon
  the generator splits ice water and the distributor lets the air in; a refill station check confirms that exactly
  what reaches the suit leaves the network.
- **Phase 3:** the orbital station gets three generators (fed with vanilla blue ice by the harness), a distributor
  and a refill station. Measured: the docked Skylark's 3,600 O₂ cabin fills first (one generator alone needed
  ~6,000 ticks before any air was left for suits). The dock then fills the new Wayfarer.
- **Phase 5:** the Mars habitat needs a distributor and water. A tank is poured into the rover and one into the
  exosuit before boarding (new vehicles start with empty cabs). Measured: one battery (30,000 E) ran out at 1,761 of
  2,000 O₂ in the room; the generator then showed "No power!" — the harness now adds two roof solar panels.

Bugs found by these loops:
- **Habitat status:** a habitat counts as pressurised with 1 O₂ of 2,000. Kept: the HUD shows the percentage and the
  distributor explains it, but the word is generous.
- **Dock order:** docks fill craft before suits can draw. Documented in the Creative test guide; a station that
  fills ships needs more than one generator.

### Migration of older worlds (production JAR on a production Fabric dedicated server)
A copy of the finished **Stage 3.5 regression world** (never the only copy; the original stays in the test archive)
was opened by `release/starhaven-0.4.0-stage4.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 dedicated server
(`nogui`, offline mode). Ready in 3.2 s. The log:
```
[data] world now records Starhaven 0.4.0-stage4 (data version 4); any older Starhaven data upgrades once as it loads
[migrate] vessel Nautilus v0 -> v4: air reservoir initialised to 5400 O2
[migrate] habitats v0 -> v4: 1 modules, 2000 O2 of air kept; from now on air only comes through Oxygen Distributors
[migrate] habitats v0 -> v4: 1 modules, 0 O2 of air kept; ...      (one line per dimension with habitats)
[migrate] habitats v0 -> v4: 2 modules, 2400 O2 of air kept; ...
[migrate] habitats v0 -> v4: 4 modules, 2400 O2 of air kept; ...
[migrate] vehicle 412b1eb5-… v0 -> v4: cab reservoir initialised to 600 O2      (exosuit: half of 20 min)
[migrate] vehicle 6ebd8b47-… v0 -> v4: cab reservoir initialised to 900 O2      (rover: half of 30 min)
[migrate] player Pilot1 v0 -> v4: suit 880 ticks -> 293 O2, 2 tank(s) converted
```
- A **real production client** (Minecraft 1.21.1 + the same JAR + Fabric API, launched by Loom's production runner,
  `./gradlew prodClientJoin`) joined as `Pilot1`, carrying a copy of the self-test pilot's Stage 3.5 player data. It
  spawned in the Mars habitat with the HUD reading "Habitat: air · 93 %" and "O₂ 24:53" (suit 293 + two converted
  High-Capacity tanks) — `docs/screenshots/stage4/migration_pilot1_mars_habitat.jpg`.
- **Final JAR, repeated** (sha256 `3e79455219c48191…`), on a fresh copy of the same world:
  - first start converts everything once (8 `[migrate]` lines), a real client joins as Pilot1 and the server stops
    cleanly;
  - second start: **0 `[migrate]` lines**, 0 errors, the client rejoins with the same air (O₂ 24:53, habitat 94 %).
- Saved data afterwards (read with nbtlib): the joined player has `data_version 4` and 293 O₂; the original pilot
  file that never joined still holds the old `880` ticks without a version — it converts on its next load, as
  designed; `starhaven_world.dat` lists `0.4.0-stage4 (data 4)`. Nothing converted twice (no second `[migrate]`
  line after the restart of the chain below).
- **Phase 6 checks on a migrated Stage 3 world** (`./gradlew runSelftestMigr`: a copy of the Stage 3 release
  world and its expectation files in `build/selftest-migr`, opened by the 0.4.0 code): **5/5 passed** — the Mars
  station, the rover on its deck with battery and cargo, the habitat, beacon, exosuit and storms all survived the
  upgrade. The log shows each store converting once (player, 4 habitat stores, vessel *Nautilus*, two ships, rover,
  exosuit). Run again on the same world: **0 `[migrate]` lines**.
- **Bug found and fixed:** the vessel *Nautilus* converted again on every start, because the space data was never
  marked as changed after its records converted (it was only saved when something else changed). `SpaceData.load`
  now marks itself dirty when any record had an older version.
- **Open — shutdown hang in the dev self-test after phase 6.** Intermittently (8 of about 30 phase-6 runs today), the
  development server never finishes "Saving worlds" after phase 6: the server thread spins in vanilla's
  `ChunkMap.processUnloads`, rescheduling chunk unloads, and the harness's 120 s watchdog then kills it, so that run
  saves nothing. A first run on a migrated copy then converts again on the next start, which is correct because
  nothing was saved.
  - Not seen on the production server: every `stop` there saved, 8 of 8 (counts in the performance and production
    sections).
  - Not seen after phases 1–5 or 7.
  - Cause not found. Thread dumps show no Starhaven frame. Releasing all forced chunks before the stop did not stop
    it. Recorded in `NEXT_STEPS.md`.

### Multiplayer
On the migrated world above, **two real production clients at the same time** (`Pilot1`, `Pilot2`, separate Xvfb
displays, offline mode) on the production dedicated server. `list` → "2 of a max of 20 players online". Pilot2, a new
player, was moved into Pilot1's Mars habitat; both breathed the same habitat's air (the HUD's habitat percentage fell
from 85 % to 83 % while both were inside) — `docs/screenshots/stage4/multiplayer_pilot2_mars_habitat.jpg`. No errors
on either side; the server stopped cleanly and saved.
- My own console teleport put Pilot1 inside a wall ("Pilot1 suffocated in a wall"); that is an operator mistake, not
  a mod issue, and the death screen could not be clicked away (no input tool on the test display).
- Not tested with real people: latency between distant machines, two players in one vehicle, shared building on a
  station. Multiplayer here means two real clients on one machine.

### Performance (production dedicated server)
Production JAR + Fabric API on a plain Fabric dedicated server (`-Xmx10G`, G1, 4 cores). Each dimension: a 22×22
chunk area (484 chunks) around its origin generated with `/forceload`, which generates synchronously, like a
pregenerator. Watchdog off for the measurement (`max-tick-time=-1`, as for any pregeneration). Times are wall clock.
| World | First build of Stage 4 | After the terrain fix |
|---|---|---|
| Overworld (vanilla baseline, far from spawn) | 48 ms/chunk | 49–51 ms/chunk |
| Mercury | 492 ms/chunk | **13 ms/chunk** |
| Venus | 328 | **30** |
| Enceladus | 115 | **11** |
| Europa | — | **30** |
| Titan | — | **10** |
| Asteroid belt | 54 | **57** |
| Jupiter / Saturn orbit | 3 | 3 |
| **Mars (Stage 3 terrain)** | **823** | **40** |

**Bug found and fixed:** terrain is sampled block by block, and vanilla's `cache_2d` keeps only the last column.
Starhaven's height functions were therefore recomputed for almost every block. In addition, each crater/volcano
cell evaluated a seeded noise just to salt its layout. Fixes:
- a per-thread cache of 1,024 recent columns (the height is a pure function of x and z, so the terrain is
  unchanged — existing Mars worlds get no seams);
- one world salt per density function;
- a cheap distance rejection before crater maths.

Mars terrain on the Stage 1–3 path was 16× slower than vanilla before this fix. That was the cause of the
"30–50 s stall on arrival" noted in Stage 3.5. In the grand tour, the worst arrival lag spike fell from 25 s to
5.6 s, and the whole tour from about 10 to 6 minutes.
- **Memory:**
  - Heap used during generation stayed between 0.6 and 1.8 GB, with every dimension above loaded in turn
    (G1 grew the heap to 2.0 GB of the 10 GB allowed).
  - After a full tour and a `save-all`, 0.75–1.0 GB.
  - A world with every destination's origin area generated is 108 MB on disk.
  - The 10 GB guidance in `SERVER_GUIDE.md` is generous: 4 GB covers a small group. It is not measured with many
    players.
- **Startup:** 2.3–3.2 s to "Done" with 45 mods.
- **Stop:** every production `stop` saved all dimensions.
- **Not measured:** several players in different dimensions at once for a long session (two clients on one
  machine only).

### Real client — screenshots of every destination
`runClientshots` with the `stage4-shots` marker, on a copy of the grand-tour world: 22 views in 162 s, spectator,
GUI hidden. Saved as `docs/screenshots/stage4/s4_*.jpg`:
- Mercury: day, the huge Sun, the Helios bunker, night.
- Venus: day, dusk, night, the crashed lander.
- The belt: the rock field, the prospector camp.
- Jupiter orbit: looking down, at the horizon.
- Europa: Jupiter overhead, the ice plains, the flooded lab on the sea floor with its vents, the open ocean under
  the ice.
- Saturn orbit: the rings, the survey buoy.
- Titan: dunes, the methane rig on the lake shore.
- Enceladus: Saturn overhead, the plume observatory.

Found and fixed in the script: the belt has no ground column (the camera fell to the world bottom), and Europa's
ocean-floor heightmap stops at the top of the ice. The camera now finds the camp's terminal, or scans down through
ice and water.
- The client uses software OpenGL under Xvfb. Colours and layout are right; frame rate means nothing here.
- Not photographed: the Selkie Submersible in the water (its model is in `docs/art/vehicle_preview_submarine.png`
  and it is exercised in the grand tour), the Stage 4 screens, and the HUD's supply line (seen in the migration
  screenshot).

### Compatibility
- **Production client with Iris 1.8.14 + Sodium 0.8.13** (`./gradlew prodClientCompat`, 60 mods, the built JAR):
  the player on Venus renders the amber sky profile, the haze from `FogRendererMixin`, a shield volcano and sulfur
  — `docs/screenshots/stage4/compat_iris_sodium_production_venus.jpg`. No error apart from the sandbox having no
  audio device. Not tested with an Iris shader pack (Stage 4.6).
- **Dedicated server:** common code contains no client class (`net.minecraft.client` / `com.starhaven.client`).
  Every server above ran the production JAR without client code. The geyser particles reach the client through a
  hook set by the client entrypoint.

### Not tested
- Multiplayer with real people on separate machines (latency, shared vehicles, shared station building).
- A long survival playthrough by a person. Balance (generator rate, suit tiers, fuel per leg) is checked by numbers
  and loops, not by play.
- Iris with a shader pack; every GUI scale on the new screens.
- 4G (Uranus, Neptune, Triton, Pluto): not built.

## Stage 3.5 — skies, terrain, HUD, vehicles, compatibility

### Real client — skies (`runClientshots` with `build/clientrun/sky-shots`; `docs/screenshots/stage3_5/`)
Taken on the finished Stage 3 world, in spectator at fixed times and directions:
- **Moon:**
  - daylight with Earth;
  - the horizon by day;
  - night: a full Earth with city lights and the galactic band;
  - a **solar eclipse**: day 4, 09:30, with the Earth back-lit by a red ring and the Sun at its edge.
- **Mars:**
  - sunrise (blue glow), midday (cirrus), sunset;
  - night: stars, galaxy, Phobos;
  - a meteor-shower night (the fifth day);
  - an aurora night (the day picked with the renderer's own draw).
- **Orbits:**
  - Earth orbit: the Earth beside and below the deck, by day and at night;
  - lunar orbit: the Moon below, the Earth above;
  - Mars orbit: Mars below with its dusty limb, Phobos, and the ringed giant.
- **Observation domes:** views out of a dome built in Earth orbit, on the Moon and on Mars.
- **HUD:** in a rover on Mars at night during a storm warning, at GUI scales 1–4. At 720 px height, vanilla caps
  the scale at 3, so 3 and 4 are identical.

Found and fixed during these runs:
- planets "below" a station that left the camera inside their atmosphere shell (flat sheets across the view);
- bodies anchored to the turning sky that drifted out of the planned views;
- a screenshot taken before a dimension change finished;
- a magenta missing texture until the cirrus layer existed;
- planet maps too coarse when filling half the screen (now 2048×1024);
- the hint card under advancement toasts;
- the storm warning in chat covering the vehicle panel at large GUI scales.

### Final screenshot runs on the Stage 3.5 regression world (`docs/screenshots/stage3_5/*.jpg`, 54 images)
- **Skies:** Moon by day, at the horizon, at night and in eclipse. Mars at sunrise, midday, sunset and night, on a
  meteor-shower night and an aurora night. Earth orbit by day, at the horizon and at night. Lunar orbit (Earth above,
  Moon below). Mars orbit (Mars below, ringed giant).
- **Observation domes**, built with the Habitat Builder's own code, seen from inside: in Earth orbit, on the Moon
  (day and night, Earth through the glass) and on Mars at sunset.
- **Mars regions:**
  - The fresh terrain far from the base was still generating when it was photographed. The test client uses software
    OpenGL, which starves the integrated server, so the six region views stopped at the 75 s limit and show the
    near ground with the sky.
  - The terrain shapes are verified by the GameTest region sampling and by the dedicated-server phase-5 loop instead.
- **Stage 3 plan with the new looks:**
  - the dust storm with its HUD; the new habitat interior; machines; the rover and exosuit from outside, in first
    person and in third person; the Mars-orbit station; navigation.
  - Some base-relative camera spots now fall inside the new canyon walls (a script limitation).
- **Cockpits:** Skylark and Kestrel in every direction and through a full flight, with Earth through the windows.
- **Compatibility:** `compat_iris_sodium_production_moon.jpg` shows the Moon sky rendered by Starhaven in a
  production client with **Iris 1.8.14 + Sodium 0.8.13**. The world opened straight in (no experimental-settings
  screen).
- **Before and after:** `compare_before_after.jpg` puts the Stage 3 and Stage 3.5 views side by side.

### Final regression (Stage 3.5 code)
- GameTests **28/28**.
- `runSelftest1` **37/37**, `runSelftest2` **8/8**, `runSelftest3` **41/41** and `runSelftest4` **8/8**, on a fresh
  world.
- `runSelftest5` **43/43** and `runSelftest6` **5/5**, on the Stage 3 post-phase-4 world (an old-style Earth
  habitat, new Mars terrain generated during the run).

Harness fixes needed by the new terrain:
- the terminal search only reads fully loaded chunks (a synchronous load tripped the watchdog);
- ice is chosen away from the habitat (the harness had dug its shaft through the room, and the game correctly
  reported a breach);
- the processor's column is cleared for open sky;
- phase 6 waits for entities after their chunks.

### Performance
- Mars column heights with all new layers (craters, giant basins, mesas, spires, shield volcanoes): **6.62 ms per
  chunk** (GameTest `marsRegionsAndTerrain`, guarded at < 15 ms).
- The sky draws its starfield from a GPU buffer and reuses all scratch objects.
- Measured caveat: in the test client (software OpenGL, 4 cores shared), far teleports into ungenerated Mars stall the
  integrated server for 30–50 s. A dedicated server shows no stall, and normal travel generates a few chunks at a
  time.

### Compatibility
- **Sodium 0.8.13** (dev client): the full sky screenshot plan runs, and the skies render identically.
- **Iris 1.8.14** cannot run in the development environment (its mixin refmap fails there, as for any mod in dev). In a
  **production client** (`./gradlew prodClientCompat`: the remapped Starhaven JAR, Fabric API 0.116.18, Sodium 0.8.13,
  Iris 1.8.14), all 60 mods load and the world renders with Starhaven's Moon sky (screenshot of the X display). Not
  tested with an Iris shader pack.
- Vanilla's "Worlds using Experimental Settings" screen used to appear every time a Starhaven world was opened (its
  dimensions are datapack worldgen). A client mixin now skips it when the only experimental content is Starhaven's.

## Stage 3.5 — habitat looks

### GameTests — 28 tests (25 earlier + 3 `HabitatLookGameTests`), all passed (`./gradlew runGametest`)
- `everyModuleUsesMatchingHullVariants` — builds every module type (rotations 0–3) and checks every position: hull
  cells hold an opaque hull variant, glass cells a glass variant, lights shine at 15, ports hold the 3×3 hatch (part
  0–8, columns in order), floors are floor or floor trim; rounded edges, panels, ribs, collars, hazard frames, base
  plates and ports face out of the module; floor trims face the wall; every collar piece sits on the ring with the
  opening on the right side (corners only diagonally); window axes cross their wall. Dumps the modules for the preview.
- `stageOneHullStillWorks` — rebuilds a room out of the Stage 1 blocks (plain hull/glass/light/port/floor): it is
  sealed, an old port cap reads as the single-block hatch, destroying an old block is a breach, repair restyles the
  room with the variants, destroying a rounded corner is a breach too, and a mixed old/new room deconstructs completely
  with the unchanged refund (10 panels, 4 glass) and no drops.
- `demoBaseForThePreview` — room + airlock + corridor + observation dome + glass corridor + greenhouse + corridor +
  large room snapped together with the real planner: all connected, connected ports open, collars meet face to face at
  a joint, struts appear over a dip in the ground. Dumps the base for `tools/art/render_habitat_preview.py`.
- The earlier habitat tests (`habitatBuildsConnectsAndBreathes`, `newModulesSnapTogether`) pass unchanged except that
  "hull corner placed" now accepts any habitat part (the corner is a base plate now); the self-test's two "hull"
  checks were changed the same way (self-tests not re-run for this change).

### Graphical (offline)
`docs/art/habitat_preview.png` renders the dumped modules through the real blockstate/model JSON and textures (day,
night with a block-light flood fill, interior cut-away, ceiling, close-ups, every module type). Reviewed by eye;
not a substitute for in-game screenshots, which are still to be taken.

## Stage 3 (0.3.0-stage3) — Mars, planetary vehicles, exploration

Three kinds of evidence, kept apart: **automated** (GameTests and the dedicated-server survival loop, which drive the
real game code with a scripted player), **graphical** (a real client under Xvfb taking screenshots) and **static**
(generators that refuse bad geometry or data, and code review). Nothing below was played by a person.

### GameTests — 25 tests (9 Stage 1 + 9 Stage 2 + 7 Stage 3), all passed
`Stage3GameTests`:
- `marsRegionsAndTerrain` — samples the Mars climate noise on a grid: all six regions occur, none rarer than 1 % or
  above 60 %, the height varies by 40+ blocks (canyons, basins, mountains), and a ridge value of zero cuts a canyon.
- `marsBiomeFeatureOrder` — every Mars biome lists its features in one global order (see the crash below).
- `marsSitesAlwaysNearby` — in every 2×2 block of 256-block cells there is a survey station, a mining rig, a cargo
  lander and a shelter or lab; deterministic from the seed.
- `marsTravelRequirements` — Mars needs Deep-Space Navigation, enough tank capacity and (surface only) a Heat Shield;
  the reason is explained.
- `roverChargingPackingPersistence` — a charging pad draws from a battery (no free energy); save/load keeps battery,
  cargo and upgrades; a packed crate carries the whole vehicle and the entity is gone.
- `waterFuelCellProcessor` — the extractor melts nearby ice on power; a fuel cell turns one canister into 6,000 E; the
  atmospheric processor refuses away from Mars and says why.
- `shelterAndTrayWatering` — the shelter inflates only where it fits and gives shelter air; water canisters water
  hydroponic trays.

### Stage 3 survival loop on the Stage 2 world — `runSelftest5` → 43/43 passed
The world left by `runSelftest3/4` (Stage 2 loop) opened with the Stage 3 build. A survival player with no client did,
in order (`report-phase5.txt`):
1. Stage 2 state loads (Deep-Space Navigation known, the Kestrel at dock 2). At the Earth base Fabricator: Heat
   Shield, Orbital Station Kit, Pathfinder Rover Kit, Charging Pad, Garage Console, Resource Detector, Sample
   Canisters, Survey Beacons, Research Station, solar panels, batteries, Oxygen Generator, panels, a fuel tank.
2. Heat Shield fitted at the shipyard (third slot); refuelled at the depot (3,584 / 3,600).
3. Navigation lists Mars, reachable, with a note about the way home; Earth orbit → Mars costs **1,920** (Kestrel,
   Efficient Engine), 20 s; launch burns exactly that.
4. Lands on Mars (1,255 ticks of real flight) on Martian dust in the canyons. Gravity 0.0304 (0.38 g), safe fall
   distance > 7.5, outside air unbreathable, nights cold (region-aware), radiation builds within 17 ticks.
   Regions within ~600 blocks of this landing: plains, highlands, canyons, dust basin.
5. Atmospheric Sample collected outdoors; hematite found with `Detector.find` and mined until two concretions dropped
   (4 ores in the final run, 12 in an earlier one: the drop is 25 %); ice mined for Ice Crystals.
6. Survey station (196 blocks away), mining rig (196) and cargo lander (125) found from the seed; each terminal
   gives its data (Survey Records, Exosuit Actuator Data, Vehicle Bay Schematics).
7. A base: Fabricator, six solar panels, a battery, a Research Station; all five Mars research topics complete
   (199 ticks each).
8. A habitat room built with the Habitat Builder pressurises; inside, habitat air.
9. Water Extractor over subsurface ice + Atmospheric Processor beside it: water flows and the processor makes a fuel
   canister in 318 ticks ("Making fuel (6 water)").
10. Rover: assembled from the kit (half charged), boarded (cab air), driven 60 blocks → **123 E** used. Charging pad
    on a battery grid: in 100 ticks the rover gained 6,119 E and the grid battery lost 6,120 E (13,880 of 20,000 left).
    The Garage Console opens the rover in garage mode; Cargo Rack (27 slots) and Torque Motors installed by clicking
    the slots.
11. Exosuit: assembled, piloted (sealed pod), block break speed 25.0 and reach 7.5 while seated; a hematite block
    mined from the seat: drill power 25 E and the ore lands in the exosuit's storage.
12. Dust storm: warning → storm at full strength (628 ticks): solar ×0.2; inside the habitat you breathe normally;
    storm counted when it clears.
13. Survey Beacon named "Ice field" shows on the waypoint list with the habitat; an Emergency Shelter Pack inflates
    (shelter air) and packs up again.
14. Rover packed at the garage (24,000 E, 9 hematite in slot 20) — the entity is gone; the crate goes into the
    Kestrel's hold through the cockpit screen. Launch to found a station in Mars orbit (station kit in the hold).
15. Docked at the new Mars-orbit station; the crate unpacks on its deck: same cargo, both upgrades, same battery.
16. Mars-made fuel poured into the Kestrel; Mars orbit → Earth orbit dock 2 (659 ticks), docked; the pilot never died.

Harness shortcuts (logged as `harness:` lines): the main inventory is emptied at the start except two oxygen tanks;
Stage 1 items handed over (second Fabricator, Habitat Builder, pickaxe, glass, copper); vanilla/Stage 1 parts for
blueprints handed over; a 13×13 base patch and a 9×9 garage spot levelled; batteries placed pre-charged; the rover is
moved along the ground because the scripted driver has no client; the Drill Arm put straight into the exosuit's slot;
storm phases advanced directly; missing fuel canisters handed over for the trip home (the processor makes one per
10 s, the test does not wait for all of them).

### After a restart — `runSelftest6` → 5/5 passed
All five Mars research topics kept; the Mars-orbit station kept and **exactly one** rover on its deck with the same
UUID, battery (24,000 E), cargo and Cargo Rack; the Mars habitat still pressurised; the exosuit once, with its storage
and Drill Arm; the "Ice field" beacon listed; the water extractor; the weather state (storm count) kept.

### Real client — `runClientshots` on the world left by phase 6 (`docs/screenshots/stage3/m_*.jpg`)
Under Xvfb at 1280×720, GUI scale 2, the camera player (flying, invulnerable) visited: the Mars base morning and from
above; the sky at noon, at sunset and at night; the base at night with its lights; the middle of each of the six
regions (found from the biome source, all six within ~1,900 blocks of the base); a storm warning with HUD, the storm
itself and its HUD; a cargo lander and a survey station; the habitat interior; the Water Extractor and Atmospheric
Processor screens and both machines outside; the PDA Map tab; the Resource Detector readout with the compass and a
beacon; a rover and the exosuit from outside; **first person from both vehicle seats** forward (with and without
HUD), left, right, down at the dashboard, up and behind, plus third person back and front; the rover screen; the
Mars-orbit station with the rover on its deck and Mars below; the navigation screen listing Mars and Mars orbit.

Four runs in all; the published set is from the last run on the fresh-world regression save, except the plains view,
which comes from the run before on the same seed (the last run skipped it while the far chunks were still generating;
polar and volcanic were captured). Polar ground was 1,000+ blocks from the base in this world.

Seen and fixed after the first two runs (graphical review):
- **Stars never rendered — on the Moon and in orbit since Stage 1, and on Mars**: the shared star quad was wound away
  from the camera and back-face culled (the Stage 1 Moon screenshots show no stars either). Winding reversed.
- Atmospheric Processor screen: the water line ran into the input and output labels (and the output said
  "Crystal"); the water line moved under the slots, the output reads "Fuel".
- Vehicle screen: "Upgrades (at a garage)" ran into the upgrade slots — shortened and clipped to fit.
- Vehicle HUD: the controls line ran into the hotbar at GUI scale 2 — moved above the battery panel, wrapped.
- Storm dust particles were oversized and read as confetti — now many small motes.
- PDA map: everything near the base was one dot at a fixed ±256 m scale — the scale now fits the farthest known
  place (±32 m to ±1,024 m) and is printed under the chart.
- Martian sunset: the blue glow was added as light and washed out to white — now blended as colour.
- Script issues (not game bugs): camera spots inside canyon walls, region views shot before the client had the
  chunks, the Kestrel searched for before its chunk loaded.

### The released JAR on a production server
`release/starhaven-0.3.0-stage3.jar` + Fabric API 0.116.18 on a plain Fabric 1.21.1 dedicated server (no dev
environment): 43 mods load, the server is ready in 8 s, Mars chunks generate when force-loaded (no feature-order
error), `/locate biome starhaven:mars_polar` answers (1,790 blocks for seed 42). The only ERROR lines are vanilla's
"No data fixer registered" for modded entity types (harmless, also in Stages 1–2).

### Final regression on the finished Stage 3 code (fresh world, one run, in order)
GameTests **25/25** · `runSelftest1` **37/37** · `runSelftest2` **8/8** · `runSelftest3` **41/41** ·
`runSelftest4` **8/8** · `runSelftest5` **43/43** · `runSelftest6` **5/5**. Stage 1 and Stage 2 behaviour is unchanged
by Stage 3 (phases 1–4 are the Stage 1/2 loops).

### Bugs found and fixed by the Stage 3 tests
- **Mars crashed on its first chunk** ("Feature order cycle"): the canyon biome listed hematite before rich ice, the
  polar biome the other way round. Fixed with one global ore order in `generate_mars_data.py`; the GameTest
  `marsBiomeFeatureOrder` reproduces the crash on the old data and passes on the new.
- **Drill Arm drops never reached the exosuit's storage**: Fabric's break event fires before vanilla spawns drops and
  `server.execute` runs at once on the server thread. Drops are now collected on the exosuit's next tick.
- **Storm counter** counted once per player on Mars (and not at all with nobody there); now once per storm.
- **Cold check** used the cached day/night flag, which lags a tick behind time changes; it now reads the clock.
- Test-harness bugs fixed on the way (not game bugs): `setDayTime` on Mars is a no-op (Mars shares the Overworld
  clock); a synchronous load of three far sites tripped the 60 s watchdog (now async tickets); the scripted pilot
  died of vacuum once its tanks were cleared (correct game behaviour); `takeAll` rebuilt stacks without components.

## Stage 3A — spacecraft cockpit view (and Moon falls)

### The defect, measured before the fix (real client, `runClientshots` with `build/clientrun/cockpit-shots`)
Seated in the Skylark the pilot's eye was at 22.7 texels above the pad and 23 forward — **inside the solid `nose_1`
box** (y 12–29, z −24…−16); the Kestrel's eye was inside its `nose_1` too. The hull renders without back-face culling,
so the inside of that box (0.05 blocks in front of the eye) filled the screen; the "canopy" was an opaque painted slab
8 texels above eye level. Third person put the camera inside the hull; the exit spot collided with the docking port
(`clear=false`). Screenshots: `docs/screenshots/stage3/before_*.jpg`.

### The fix
- A real cockpit for every crewed vehicle (`build_cockpit` in `tools/art/generate_ship_textures.py`): hollow cabin
  (floor, walls to the sill, bulkhead, roof), seat with backrest and headrest, a dashboard with three lit displays
  (navigation map, attitude, fuel/oxygen/hull bars) and keys, a side console, frame posts, and **translucent glass**
  (windshield + side windows) drawn in a new `glass` render pass (`entityTranslucentCull`).
- The seat comes from the same geometry (`CockpitSeats.java`, generated); the eye sits 3.1 texels from the nearest
  surface and 8–10 texels above the dashboard.
- **Guard for future vehicles**: `check_cockpit` ray-casts from the seated eye and refuses to generate a vehicle whose
  eye is within 2.5 texels of an opaque box, whose head pokes through the roof, or whose forward cone (±24° yaw,
  −10°…+20° pitch) or side cones (55°–100°) hit anything but glass. Skylark: 35 % of the upper sphere visible, Kestrel
  41 %. The rover and exosuit use the same check.
- The seat follows the climb-out pitch; the client now interpolates the server-driven flight the way vanilla boats do
  (the old snap made the pilot trail a tick behind the hull, so at lift-off the view sank into the dashboard).
- Third person: seated in a `CockpitVehicle` the camera backs off to 7.5 (Skylark) / 9 (Kestrel) blocks.
- Exit: the dismount spot is searched (both sides, behind, in front; floor and collision checked, not inside the hull).

### Verified in the real client after the fix (`docs/screenshots/stage3/cp_*.jpg`)
First person forward / left / right / down at the dashboard / up / behind for the Skylark and the Kestrel; third
person back and front; lift-off, climb, transit sequence, descent, landed on Earth, docking approach, docked at the
station; exit (`dismounted … clear=true`). The transit sequence is still the full-screen star overlay (a presentation
screen, by design).

### Moon fall damage (user report: "fall damage every time you jump on the Moon")
Cause: a jump peaks at ~6.7 blocks in Moon gravity; damage was `ceil((fall − 3) × 0.165)` and the ceil turned every
landing into half a heart. Fix: the safe fall distance scales with gravity (3 / g: 18.2 blocks on the Moon, 7.9 on
Mars). `runSelftest1` now checks on the real Moon: a jump-apex fall (+1 block) costs nothing, a 30-block fall still
hurts (2.0 health). Regression after both fixes: GameTests 18/18, `runSelftest1` 37/37, `runSelftest2` 8/8,
`runSelftest3` 41/41, `runSelftest4` 8/8.


## Stage 2 (0.2.0-stage2)

### GameTests — 18 tests (9 Stage 1 + 9 Stage 2)
Stage 2 tests (`Stage2GameTests`): ship stats and upgrades (class costs, fuel pod, efficient engine, cargo pod, heat
shield, battery pack only on vessels, a fuel pod cannot be removed while the tanks hold more than the smaller capacity);
refinery fills a touching fuel tank and a docking port sees/drains it; Research Station analyses a Probe Data Core and
unlocks Orbital Construction; Orbital Crystallizer refuses outside orbit and explains why; hydroponic tray accepts
crops and grows them; suit module adds 60 s of oxygen and the suit holds 3 modules; a Four-way junction + Vertical
Connector snap together with the upper port 5 blocks higher, ladders inside, and dismantling refunds the ladders once
(no duplicates); anorthosite drops with a pickaxe; lunar sites are deterministic from the seed and destinations
round-trip (Stage 1 saved destinations still decode).

### Stage 2 survival loop on a real Stage 1 world — `runSelftest3` → 41/41 passed
The world was produced by the **Stage 1 build** (git worktree at `ba3573e`, its own `runSelftest1`, which passed again)
and then opened with the Stage 2 build. A survival player with no client did, in order (`report-phase3.txt`):
1. Stage 1 world loads: discoveries, suit, the Stage 1 Skylark (Stage 1 save format: cargo kept, hull defaults to
   100 %, stats unchanged) and the Moon habitat.
2. Lunar sites: a crashed probe, an abandoned rover and a research outpost are found from the seed; each terminal is
   used with a right-click and gives its data item; the outpost barrel has loot. 10+ anorthosite mined at an outcrop
   and scanned.
3. Research Station on the Stage 1 solar row: Orbital Construction, Rover Systems, Life Support, Lunar Geology
   (≈200 ticks each, samples consumed).
4. Every Stage 2 blueprint needed is fabricated at the Stage 1 Fabricator (parts handed over per blueprint).
5. Skylark: 6 canisters, station kit in the hold, Navigation → "New station in Earth orbit": 400 fuel burned, kit
   taken; it unfolds into a locked foundation deck with a docking port and the Skylark docks on it.
6. Spacewalk: vacuum, suit thrusters (flight, slow), zero gravity, radiation builds up.
7. A room built on the deck and an airlock snapped on (floating in orbit); 8 solar panels on the deck give exactly
   112 E/t (14 each: orbit ×1.4, always lit); the room pressurises; inside: gravity plating, habitat air, no thrusters.
8. Research station + Orbital Crystallizer + telescope on the station: Earth observed (unlocks radiation shielding);
   6 photonic crystals grown; 2 analysed → Deep-Space Navigation.
9. Fuel depot: a tank filled with canisters (stack by stack); the dock refuels the Skylark from it.
10. A second deck with two docking ports (facing registered), two shipyard consoles and two tanks; both pads clear.
11. Shipyard builds a Kestrel named "Osprey" (16 titanium used), fits a Fuel Pod and an Efficient Engine
    (3,600 capacity) and the dock fills it from the depot.
12. Shipyard builds a Wayfarer "Nautilus" in orbit: one vessel record, one shell, full battery; refuelled.
13. Boarding the Wayfarer: helm, engineering, hatch and bridge windows present, vessel air; a locker is filled and a
    flower pot placed. Life support draws power while aboard; the dock charges it.
14. Helm navigation lists 5 destinations; launch to the Moon from inside (Earth orbit → Moon = 560 fuel): during the
    transit the crew walks around, the hatch refuses to open and the shell is gone from the station; arrival on the
    Moon, step out beside the vessel, the shell stands there; board again, fly back to dock 3 and dock.
15. Kestrel: Earth orbit → Moon costs 224 (efficient engine), lands; launch back to dock 2 and docks.
16. Farming: a tray inside the station grows wheat to age 7; a tray outside in vacuum stays at 0.
17. Suit tether: a spacewalker 280 blocks away is pulled back to the station's dock.
18. Radiation fades inside.

### After a restart — `runSelftest4` → 6/6 passed (8/8 with the two checks added later)
Pilot back on the station with research kept; exactly one station, three docks, one vessel (docked at dock 3, fuel
kept); the room still pressurised, wheat and depot fuel kept; the Kestrel at dock 2 with both upgrades and its fuel;
exactly one Wayfarer shell; aboard, the locker still holds 7 diamonds and the flower pot is still there.

### Final regression run on the finished Stage 2 code
| Run | World | Result |
|---|---|---|
| `runGametest` | GameTest structures | 18/18 passed |
| `runSelftest1` | fresh world (Stage 1 loop, Stage 2 code) | 36/36 passed |
| `runSelftest2` | same, after restart | 8/8 passed |
| `runSelftest3` | that fresh world (Stage 2 loop) | 41/41 passed |
| `runSelftest4` | same, after restart | 6/6 passed |
| `runSelftest3` | world made by the **Stage 1 build** (ba3573e) | 41/41 passed |
| `runSelftest4` | same, after restart | 6/6 passed |
| `runSelftest4` (extended) | same world, after the screenshot fixes | 8/8 passed |

Phase 4 was then extended with two checks found through the client screenshots: Navigation opened from the cockpit
leaves no cockpit menu open on the server, and every station panel (three docking ports, two shipyard consoles)
builds its data.

The Stage 1 loop on a fresh world found one regression: the Moon flight sometimes timed out because the shuttle was
added to a freshly generated Moon chunk that nothing held loaded yet; if that chunk unloaded before the pilot's own
chunk tracking caught up with the dimension change, the shuttle was saved to disk and the pilot fell off it. Fixed:
the arrival area is generated and held entity-ticking by a 30 s ticket (`Travel.holdArrival`).

### Real client — `runClientshots` on the Stage 2 world
The client (software OpenGL under Xvfb, 1280×720, GUI scale 2, no sound device) loads a copy of the world left by
`runSelftest3/4` and captures the Stage 2 views: the station from three sides with Earth below, the Wayfarer and
Kestrel docked, a room on the station (wheat in a hydroponic tray), the Skylark cockpit, Navigation, a Docking Port,
the Shipyard Console (both tabs), the Research Station, the Wayfarer's bridge and aft cabin, the Engineering Console,
helm navigation, a spacewalk with the builder, the module picker, a crashed probe and an abandoned outpost on the Moon.
A selection is in `docs/screenshots/stage2/`.

Problems the screenshots found, all fixed and re-shot:
- Navigation: "You are at …" and the ship line were drawn on top of each other; the "Lunar Orbit" label ran off the
  map; the destination kind line ran past its panel.
- Shipyard "Docked ship" tab: the fuel line overlapped "Upgrade slots"; upgrade names ran into their "×N" counts (the
  count is now on the item icon); the overhaul cost row was cut to "…" and hung below its panel.
- Engineering Console: the "Upgrades are fitted at a Shipyard Console" line was hidden behind the buttons.
- Docking Port: with a ship docked, "Pad fits" showed ✖ for every class (the docked ship itself blocks the pad) → it
  now says the pad is in use by the docked ship.
- Shipyard Console never opened in the screenshot run → a real bug: opening Navigation from the cockpit swapped the
  screen but left the cockpit menu open on the server; when the server later closed that stale menu (e.g. on leaving
  the seat) it closed whatever screen was open, and until then inventory clicks were checked against the wrong menu.
  Panels now close any open menu on the server when they open (self-test check added).
- (Harness only) the camera stood inside the Habitat Builder's red "blocked" preview on the Moon, tinting the view.

### Bugs found and fixed by the Stage 2 tests
- Docking pads that share an edge were counted as overlapping (entity collision inflates boxes) → pad footprints are
  inset 0.05 and other ships are checked without extra margin.
- The probe site's terminal floated one block above its impact crater (stale heightmap during world generation) →
  site pieces are placed on the real surface.
- Gravity plating took up to a second to apply when stepping inside → applied the moment spacewalk mode switches.
- Spacewalk tether and radiation timing used the player's own tick counter → server ticks.
- Floating-point rounding made a 384-fuel journey cost 385.
- Dismantling a Vertical Connector could have dropped its ladders *and* refunded them → module ladders are removed
  without drops (GameTest).


## Stage 1 (0.1.0-stage1) — results recorded at the Stage 1 release

Real results from this environment (Linux container, Java 21, no GPU, no sound device). Nothing here is assumed from
compilation alone.

## 1. GameTests — `./gradlew runGametest` → 9/9 passed
Report: `build/gametest/junit.xml`.

| Test | Checks |
|---|---|
| oxygenSuitThenTanksThenRefill | suit drains before tanks; refill order; capacities |
| fabricatorCraftsFromInventory | all-or-nothing craft, exact ingredient removal, filled tank |
| refineryRunsOnBatteryPower | 4 coal → 2 canisters; battery paid exactly 80 t × 20 E per item |
| refineryWithoutPowerExplainsWhy | NO_POWER status, nothing consumed |
| moduleTransformsAreConsistent | local ↔ world inverse for all module types × 4 rotations |
| habitatBuildsConnectsAndBreathes | build room, snap airlock, port opens, no air → generator fills → breathable; outer open = airlock vacuum, both open = venting; breach + repair; deconstruct + refund, port re-capped |
| shuttleStatePersists | fuel, cargo slot positions, landing sites survive save/load |
| moonTerrainHasCraters | Moon density function produces crater depressions |
| recipesExist | every crafting/smelting recipe and Fabricator blueprint resolves |

## 2. Survival loop on a dedicated server — `runSelftest1` → 36/36 passed
`WorldSelfTest` phase 1: a fresh world on a real dedicated server, played by a survival-mode player that has no
client (`build/selftest/report-phase1.txt`). What the harness does for the player: hands over the vanilla materials
after demonstrating real mining (iron ore → raw iron, coal ore → coal), moves the player, and presses the buttons the
screens press (Fabricator recipe, cockpit slots, Launch). Everything else is the mod's real server code.

Steps, all PASS:
1. Moon dimension present; new player joins in survival, gets the PDA and the welcome hint; Earth air breathable.
2. Fabricator crafted through the vanilla crafting recipe and placed as a block.
3. Every Stage 1 item crafted at the Fabricator from an exact bill of materials (111 iron, 51 copper, 33 glass,
   27 redstone, 2 panes, 10 wool, 7 gold nuggets, 3 furnaces, 3 buckets, 2 pistons) — nothing left over except the
   habitat's glass and copper; the high-capacity tank correctly stays locked before ilmenite is scanned.
4. Scanner discovers iron ore; spacesuit equipped by right-click; 45 s + 90 s oxygen.
5. Three solar panels + battery + refinery placed in a row: 12 coal → 6 canisters in 970 ticks on solar power.
6. Skylark kit assembled on the pad; boarding; 6 canisters poured (fuel 600); habitat kit stowed in the hold.
7. Launch from the cockpit: 600 fuel burned, cockpit closed; ascent → transit → descent → landed on lunar regolith
   in 485 ticks; exactly one shuttle exists (none left on Earth); Moon landing hint; gravity attribute 0.0132.
8. Out of the cockpit: vacuum; suit oxygen drains ~1 s per second; no damage with a suit. A second player without a
   suit takes vacuum damage once vanilla's 3 s join protection ends.
9. Cargo unloaded intact. Natural resources within 40 blocks of the landing: 643 ilmenite ore, 70 lunar ice.
10. Scans: regolith, ilmenite, lunar ice (unlock hints shown). Mining 3 natural lunar ice blocks → 6 ice crystals.
11. Room built with the Habitat Builder (cost 10 panels taken), airlock snapped to its south port (port opens);
    no oxygen yet.
12. Solar panels outside against the hull, battery + oxygen generator + refinery inside: habitat pressurised in
    4 ticks, generator "Producing oxygen".
13. Airlock: outer door open → airlock vacuum, room still pressurised; close behind → **cycling** (no air) →
    pressurised after the 3 s cycle → inner door → room: habitat air; suit and tank refilled; never hurt.
14. Refinery turns ice into 3 canisters on the Moon in 474 ticks; battery charging.
15. Building a corridor without panels is refused with "Missing 4× Structural Panel."
16. Board on the Moon, pour 3 canisters, stow regolith samples, launch home: lands back on the **same Earth pad** in
    399 ticks; no copy left on the Moon; Earth gravity restored.

## 3. Save and reload — `runSelftest2` → 8/8 passed
Same world after a full server stop/start (`build/selftest/report-phase2.txt`): the player rejoins with discoveries,
suit, oxygen and tools and is not welcomed twice; the shuttle is on the pad with its fuel and the regolith in hold
slot 0; the Moon habitat (room + airlock, still linked, pressurised), its oxygen and its battery charge match the
values at save time; the returning player breathes in the habitat again; standing in the habitat with an Emergency
Recovery Beacon, the 5 s channel brings them to the Earth spawn (weakened), and the shuttle stays on its pad.

## 4. Real client — `runClientshots` under Xvfb → 26 screenshots
`ClientShots` starts the real game client (software OpenGL under Xvfb, 1280×720, no sound device), loads a copy of the
self-test world and drives it: Earth base, Fabricator, PDA, refinery, cockpit, **a real launch → transit → descent →
landing on the Moon**, the Moon sky in four directions, terrain, the habitat outside and inside, the oxygen generator,
builder previews, the module picker, the vacuum HUD and the inventory. The camera player hovers and is invulnerable
(it is a camera, not a test subject). A selection is in `docs/screenshots/`.

Verified visually: shuttle model and lights, launch flames/smoke, transit overlay, Moon craters and maria, black sky
with Earth and the sun, habitat hull/glass/lights/ports, machines, all screens and HUD elements readable at GUI
scale 2.

The screenshots found five problems, all fixed and re-shot:
- Habitat Builder centred a free-standing module on the aimed block, so the player was always "in the way" → the
  module now starts at the aimed block and extends away from the player.
- Cockpit: fuel/return lines collided with the Launch button → button moved to the top of the display.
- Refinery and Oxygen Generator text ran past the panel edge → shortened and fitted (ellipsis helper).
- The seated pilot stuck out through the shuttle roof → seat lowered.
- Builder HUD instruction line was cut mid-word → wider panel, ellipsis.

## Bug found and fixed by these tests
- Shuttle cargo lost slot positions on save (GameTest) → saved with slot indices.
- Opening and closing the airlock's outer door within one second skipped the pressure cycle (self-test) → opening the
  outer door now vents the airlock immediately.
- Cockpit screen: "Sit in the pilot seat" text overlapped the cargo label (code review) → moved into the display.
- Fixes from the screenshots are listed in section 4.

## Not tested / limitations of testing
- No human has played this build. Feel (jump height, timings, difficulty), readability at other GUI scales and
  client-side input (keybinds, mouse) are untested.
- Sound is untested (no audio device in the container).
- Rendering is checked only by screenshots from a software-rendered client; frame rate on real hardware is unknown.
- Client input was not exercised: the screenshot driver opens screens and sends the same packets the buttons send.
- Multiplayer was not tested (singleplayer-first design; the server logic is multiplayer-safe by construction).

## Post-release: Overworld sun with Starhaven Shaders (2026-12-01)
Player report: a large hard-edged grey disc and long rays around the Overworld sun with the pack on. Cause and fix in
`SHADERS.md` ("Fix: Overworld sun"): the pack boosted near-white sky texels and did not clamp sky colours like the
game's 8-bit buffer, so the mod's wide, faint sun-glow quad showed as a pale disc. Re-tested with
`prodClientShaders` (Iris, software renderer, no GPU): the sun now matches the shaders-off look in Low/Balanced/Ultra;
no shader errors in Overworld, Moon, Mars, Venus, Europa, Earth orbit, Halcyon orbit. Screenshots
`docs/screenshots/stage5_shaders/overworld_sun_compare.jpg` and the other `*_compare.jpg`. Not tested: the reporter's
GPU, any real GPU, Windows/macOS, rain/storms; Viridia with Balanced/Ultra (the client fell behind generating terrain).

## Stage 6A (2026-12-01)
GameTests on the 6A foundation (star table, distance-scaled crossings, route research per star): 97/97 pass.

## Stage 6 merge: Odyssey systems + audio (2026-12-01)
Merged branch, dev server GameTests: run 1 103/104 (`halcyongametests.aliencropsgrowontraysandsoil`: "the sunpod grew
on the tray: age 0" — random-tick growth inside the test window), run 2 104/104 on the same code. Flaky, not caused
by the merge; noted for 6J. `check_lang`: 0 missing. The Odyssey still runs on the stub interior here; the real
interior (O-art) is merged next and phase 8/8b rerun on it.
## Stage 6D part 1 — Galaxy (Deep-Space Observatory, galaxy map) (2026-12-01)
Details in `STAGE6_GALAXY.md`.
- `./gradlew build --max-workers=2`: OK; `check_lang`: 0 missing keys.
- GameTests: **103/103** pass (6 new in `GalaxyGameTests`: site/sky/sample/power gating, pause without power, route
  taught to nearby players and their crew (not to a stranger; a later visitor learns it), chain gating, sample consumed
  once, crossing figures and private pads). GameTests cannot create an orbit: those tests flag their position as a test
  site (`DeepSpaceObservatory.TEST_SITES`); the Overworld itself is proven `wrong_place`.
- Real client (Xvfb, software rendering, `runGalaxyshots` on a copy of the self-test world): 22 screenshots in
  `docs/screenshots/stage6_galaxy/`, inspected; a real observatory in Earth orbit charted Elysian on the integrated
  server (survey length skipped), taught the route, awarded the advancement. Five layout problems found and fixed.
- Production dedicated server: the built `starhaven-0.6.0-stage6.jar` + Fabric API, fresh world, `nogui`, port 25750:
  "Galaxy ready: Deep-Space Observatory, 3 survey targets", `Done (9.8 s)`, clean stop. No client joined it.
- Not tested: a person playing; a full-length survey; multiplayer with real players; GUI scale 4.

## Stage 6 merge: Odyssey integration (real interior) on top of galaxy + Elysian (2026-12-02)
Dev GameTests on the merged branch: 120/121 twice. The failure both times was the timing check
`stage3gametests.marsregionsandterrain` (Mars column heights 17.2 and 21.6 ms per chunk, limit 15) while the machine's
load average was 42 on 4 cores (six other workstreams building and running clients). Mars terrain code is unchanged by
these merges; to be rerun on a quiet machine in 6J. Phase 8/8b on the real interior: 35/35 and 4/4 (integration
workstream, see "Odyssey merge" above).

## Stage 6F — the Obsidian system (2026-12-02)
GameTests 136/136 on the branch merged with the Odyssey integration and the journey sky (earlier runs: the load-dependent
`marsRegionsAndTerrain` timing and once the random-tick `alienCropsGrowOnTraysAndSoil` failed, both unrelated);
`runObsidianCheck` 160/160 checks (worlds, biomes, ores, plants, sites, natural wildlife, Deep Drill / Lightning
Harvester / Fissure Tap in the generated worlds); 35 real-client screenshots. Full numbers: `docs/STAGE6_OBSIDIAN.md`.

## Stage 6G — the Nyx system (workstream Nyx), 2026-12-01/02, this sandbox (4 cores and 15 GB shared with other workstreams, no GPU, no audio)
Details and ids: `docs/STAGE6_NYX.md`.

### GameTests — `./gradlew runGametest --max-workers=1` → **149/149 passed** on the branch merged with
`claude/bold-maxwell-qebtye` at 5d79b0d (Elysian, Obsidian, Odyssey, galaxy, journey sky), 2026-12-02
- Earlier: 131/132 after the Elysian merge (the one failure was the load-dependent Mars timing check, below).
- Every Nyx test passed: `NyxGameTests` (worlds/environments/fuel/route/wind, terrain heights + caves + cost, feature
  order, gravity-well bounds and effects, gravimetric generator off Umbra, deep cryo plant rules, deep-cold line +
  geothermal pool, creature spawn rules, stations hold their samples, every resource has a use) and
  `OreGameTests.oresGenerateNoctis/Glacius/Umbra` + the shared ore-table checks (41 world ores after the Obsidian merge).
- The failure in the earlier run was `stage3gametests.marsRegionsAndTerrain`'s timing assertion ("Mars column heights cost 28.3 ms per
  chunk", limit 15): a CPU-cost check that failed only under the sandbox's contention (several other workstreams'
  servers and clients running); it is intermittent (it failed in one earlier run of this branch and passed in the two
  after it, 110/110) and Mars terrain is not touched by Nyx.
- Sampled terrain (seed 987654321): Noctis surface 41..108 (5 %–95 %), 26/196 points below the lake level (valleys,
  lakes), caves 66/1664 sampled solid-depth points air, 0.28 ms per sampled chunk; Glacius 74..131, peaks above 150
  present, caves 154/1664, 0.20 ms; Umbra 24..94, rifts 29/196 below y 50, no caves, 0.04 ms.

### Real server — `./gradlew runNyxCheck` (fresh world, dev dedicated server, port 25740) → **226 PASS, 0 FAIL**
Run on the build merged with Elysian (2026-12-02; not rerun after the Obsidian merge, which touched no Nyx world code; earlier runs on the unmerged branch also all passed — numbers below are the merged
run, a random seed). 81 chunks around each origin generated and counted, then 60 s of natural spawning per world with
a creative watcher (nothing spawned by the harness):
| | Noctis | Glacius | Umbra | Nyx orbit |
|---|---|---|---|---|
| biomes near the origin | gloomwood 991, lumen valley 266, fungal reach 39 (samples) | frozen plains 1292, ice peaks 4 | shadow plains 933, drift fields 363 | nyx_orbit |
| surface y | 45..131 | 77..155 | 80..122 (rifts elsewhere: 21..105 in another seed) | empty (relay buoy only) |
| ores per chunk (every block) | coal 167.7, lapis 14.6 | iron 63.4, emerald 2.4 | diamond 6.2, redstone 27.8 | none |
| plants / features | duskfern 626, veilgrass 597, shadeblooms 162, glimmershrooms 152, lumicaps 880 (4 chunks); 3,236 living light sources | rime crystals 1,255 (6 chunks), frostbloom + lichen 512, geothermal rock 7 (the drill station's pool) | 29 gravity-well cores (8 chunks), 97 graviton crystals, 487 plants | — |
| station (cache, loot table) | observatory, `nyx_site_noctis` | drill station, `nyx_site_glacius` | gravimetric array, `nyx_site_umbra` | relay buoy, `nyx_site_orbit` |
| wildlife in 60 s (within 128 blocks) | lumenfly 18, duskhorn 10, gloomstalker 5, nocturne 0 (rare: seen 1 in the first run) | rimeback 5, icewisp 15 | voidskate 16 | — |
| server tick | 3.3 ms | 3.4 ms | 2.6 ms | |
All walkers stood on their own ground (Noctis 15/15, Glacius 1/1 on the ground at count time), no animal in lava, every
flier in its band, the Gloomstalker/Nocturne density caps held. Umbra: the watcher (switched to survival) stepped into
the gravimetric array's real gravity well at (88, 85, −88): in the zone, Slow Falling and Jump Boost applied by the
core's block entity — PASS.
Earlier runs on the same code also measured: Noctis nocturne 1 (y 61, over a lake), Glacius rimebacks 4–8; a run
before the vale/station-pool fix found no geothermal rock within 16 chunks of the Glacius origin (fixed: a pool beside
every drill station; vales widened). Several runs were killed by the sandbox's shared-memory OOM killer (exit 137) and
rerun; the server heap is now capped at 1.3 GB.

### Real client — `xvfb-run ./gradlew runNyxClientshots` (dev client, software rendering) on a copy of that world
Screenshots in `docs/screenshots/stage6_nyx/` (listed in STAGE6_NYX.md). The plan is resumable (a scene whose file
exists is skipped) because the shared sandbox's OOM killer stopped the client several times; it took 7 runs. Wildlife
scenes place animals with their AI off in front of the camera (harness-placed, for the photo).

### Not tested (honestly)
- Production JAR on a production dedicated server and a production/Sodium/Iris client: not run for this workstream (the
  lead rebuilds and runs the release workflow after merging); no `release/*.jar` committed (contract).
- Multiplayer, migration (no saved meaning changed; nothing to migrate), the route-to-Nyx discovery (6D's job; GameTests
  check the id), a full ship journey to Nyx (the Stage 5 journey code is unchanged; fuel/time come from the star table).
- The Deep Cryo Plant and Gravimetric Generator producing for real on Glacius/Umbra: their rules are GameTested
  (pure functions + the blocks idling with the right reason in the test level, which is the Overworld) and the gravity
  well is tested for real on the server; a powered production run in the real dimensions was not scripted.

## Stage 6D part 2 — Propulsion (engines, engine page, route plans) (2026-12-02)
Worktree of workstream Propulsion on top of `claude/bold-maxwell-qebtye` (5cd5017). Machine heavily loaded (several
workstreams); `--max-workers=2`, one server/client at a time.

- `./gradlew build --max-workers=2` ✅ (jar `starhaven-0.6.0-stage6.jar`, not committed: the lead rebuilds).
- `runGametest` ✅ **130/130** (final run). New `PropulsionGameTests` (8): every engine's effect on time and fuel per
  class; the Stage 2–5 modules keep exactly their effects (40,480 class × module set × route combinations against the
  Stage 5 formulas); compatibility refusals (fusion only Wayfarer/Condor/Odyssey, Mk II only vessels, ignored when
  slotted on a Kestrel, a shuttle never crosses, an empty battery refuses a charged drive); a real `Vessels.launch` of
  a fusion Wayfarer takes exactly the stated fuel and charge; durations never shrink with distance (65,584 nearer /
  farther pairs, all 16 engine sets, every origin); multi-stop plan sums, chained fuel, the way back, at most 5 stops;
  the balance table (20 s, 1 min, 45 s, Mars 3 min ±1 s, outer planets 8–12 min, Halcyon 20 min, Elysian longer,
  fusion Saturn < 5 min, Mk II Halcyon 13 min, ion 16 min) and the Odyssey's bridge routes using the same `Travel.ticks`
  and fuel; the engine page's examples are the real times. `logBalanceTable` writes the table in
  `STAGE6_PROPULSION.md` §3. One earlier run failed only `stage3gametests.marsregionsandterrain` (27 ms per chunk under
  load: the known timing test); the rerun passed everything.
- `runSelftest7h` (dedicated server, fresh world, `travel.time_percent=20`, `capstone.time_percent=5`, port 25791) ✅
  **16/16 PASS**, RESULT ALL PASSED: relay, array, route learned, Wayfarer with Interstellar Drive Saturn orbit →
  Viridia (1,607 fuel of 9,000, 240 s) and Viridia → Earth (1,856 fuel), 5,537 fuel left — identical to the previous
  release's numbers (no regression; that route has no charged drive).
- Real client (Xvfb, `runPropulsionshots`, `-Xmx1400m`, a copy of the Stage 3 self-test world; 19 screenshots in
  `docs/screenshots/stage6_propulsion/`, inspected): Shipyard Engines tab (fitted summary, Fusion, Fold Mk II at GUI 2;
  Ion, Fusion at GUI 3); the Wayfarer helm's Navigation with the Galaxy button and its tooltip; the planner (Places for
  Sol and Halcyon with this ship's figures and +/Go, the 3-leg plan Moon → Mars orbit → asteroid belt with refuelling
  at the Moon and at Ares Station's pad, dangers, and the way back flagged short of fuel; GUI 2 and 3); "Go" on Mars
  orbit returned to Navigation with Ares Station's pad selected (`after Go the navigation shows mars_orbit`); a freshly
  commissioned Odyssey (real ticked interior build): bridge with the plan and Plot buttons, its Engines page, its
  planner (GUI 2/3), and "Go" plotting Jupiter orbit on the bridge (departure check shown).
- Fixed from the screenshots: engines listed with the full item names ("Ship Upgrade: …", clipped) → short engine
  names; the open planner tab looked disabled → lit tab; star routes were orange for a Wayfarer when the star's orbit
  had no pad yet → a star's line judges the crossing only (the pad is the place's concern); an Odyssey page opened from
  elsewhere kept the previous page's scroll.
- Not tested: a full fusion or fold journey end to end on a dedicated server (the GameTest launches a real fusion
  journey and checks the charge; the journey code itself is unchanged); the Condor's fusion fuel only in GameTests;
  no production-server or Sodium/Iris run in this workstream (lead, at the merge). At GUI scale 3 the planner's
  smaller map puts Sol under the legend (the existing galaxy map layout).

## Stage 6I — Infrastructure (fusion power, transportation hubs, science projects) (2026-12-02)
Worktree of workstream Infrastructure (branch `stage6-infra`) from `claude/bold-maxwell-qebtye` d4ce9de, merged with its
latest head ee79792 (Kestrel cabin fix) before the final runs. Machine shared with other workstreams (4 cores):
`--max-workers=2`, one server/client at a time.

- `./gradlew build --max-workers=2` ✅ on the merged branch (`starhaven-0.6.0-stage6.jar`, 85 MB; not committed: the
  lead rebuilds). `tools/check/check_lang.py` ✅ 0 missing keys.
- `runGametest` ✅ **169/169** on the merged branch. New `InfraGameTests` (10):
  `fusionReactorFollowsTheLoadAndConservesEnergy` (an empty Battery Bank takes the full 800 E/t; pellet energy = plasma
  left + made; when the bank is full the reactor is on standby; **made 120,000 E, stored 120,000 E, lost 0**),
  `fusionReactorStopsWithoutCoolantOrFuel` (no coolant: shut down, no pellet used; no fuel; water on two faces runs; a
  cryo pellet holds 10,000,000 E; coolant removed while running → shut down, nothing more made, the block stays),
  `fusionReactorStateSurvivesSaving`, `hubServicesOnlyFromTheStationsTanksAndGrid` (service off: nothing moves; on:
  exactly the depot's 120 fuel, the air store's 500 O₂ and the bank's 6,000 E reach the moored ship; empty tanks: nothing
  more), `hubRecognisedWithEveryFacilityAndOnePerStation` (81 cargo slots, 4 seats, a dock, mooring → recognised; a
  second console on the same station is refused; crew-only access; a broken console leaves the register),
  `projectDeliveriesAreAtomicAndTheRunTeachesTheReward` (wrong world refused; partial delivery takes only what is needed;
  nothing counted twice; no power → the run waits; power drawn only while it advances (exactly 5 × 200 E); completion
  teaches the reward and unlocks the Gene-Therapy Kit blueprint), `abandonedOrBrokenProjectsGiveEverythingBack`,
  `everyProjectPartIsObtainable` (every project, reactor and reward material is a Fabricator result, a recipe result, a
  loot-table drop, or a registered machine's product — only `cryogenic_core` needed the machine list),
  `projectRewardsTakeEffect` (Fuel Recycler ×0.85 fuel on every class; observatory ×2 and survey scanner ×2 / 40 finds
  only with a knower near; Gene-Therapy Kit heals, clears poison and the radiation dose), `infraTextAndDataExist`.
  Earlier runs on the branch: one failed only the known timing test `stage3gametests.marsregionsandterrain` (23–32 ms per
  chunk under load); two failed hub tests found real test-isolation problems (a neighbouring test's chests within 12
  blocks; the GameTest world keeps the hub register between runs → stand-in station ids are now unique per run).
- `runInfraCheck` (dev **dedicated server**, fresh world `build/infracheck`, port 25750) ✅ **23 PASS, 0 FAIL**, RESULT ALL
  PASSED, 85 s: a station founded with the kit's own code in Earth orbit; a Hub Console registered (2 fuel tanks 4,000
  fuel, 2 oxygen tanks 8,000 O₂, 81 cargo slots, 4 seats, the station's dock, mooring clear); a real Odyssey commissioned
  900 blocks away (interior built in 121 ticks), then its crossing ended through `Odysseys.arrive`: it **moored at the
  hub** (0.5, 95, 46.5 = the mooring point, lying alongside) after 141 ticks; 20 s of service moved +1,000 fuel and
  +6,000 O₂ out of the station's tanks (exactly what they lost, ≤ 50 fuel/s) and +40,000 E from the grid, while the
  Fusion Reactor followed that load at 100 E/t (reactor 279,200 E made = ship 40,000 + banks 240,000 − 800 still in the
  pool); recognised hub; the mooring hop from the console (25 fuel); releasing the station's chunks unloaded them after
  601 ticks: 15 s unloaded → no service, the reactor came back exactly as saved (one tick apart, not the 30,000 E a
  catch-up would have made) and resumed with the service. On Mercury the Gravitational Observatory finished its last 100
  ticks with nobody near; its starter (elsewhere) learned the result at completion and a second player who visited later
  learned it too. Report: `build/infracheck/infra-report.txt` (not committed).
- Real client (Xvfb 1280×720, dev client `-Xmx1400m`, software GL) `runInfraShots` on a copy of that world: **8
  screenshots** in `docs/screenshots/stage6_infra/`, inspected: `infra_fusion_facility` (the station deck: reactor lit,
  packed/blue ice on three faces, battery banks, the hub console, tanks, chests and chairs over Earth),
  `infra_hub_moored_wide` (the Odyssey alongside the station from outside), `infra_hub_moored_deck` (the hull 40 blocks
  out from the deck, the reactor in the foreground), `infra_fusion_panel` (fusing at 800/800 E/t, coolant 3 of 6, 5
  pellets, 24 min left at full output), `infra_hub_panel` (all six facilities ticked, Venture moored, service on; the
  service/board buttons disabled for a player who is not the ship's crew), `infra_project_list` (a new console's four
  projects, Start disabled off their worlds), `infra_project_observatory` (the finished Mercury project) and
  `infra_project_console_mercury`. The scene for the fusion facility empties the two banks first so the reactor has a
  load to show (a staged photo; conservation is what runInfraCheck measured).
- Fixed from the screenshots: the first run's plan raced with `ClientShots`' default plan (both active; the first shot
  landed in the Overworld) → `ClientShots` now steps aside for the `infra-shots` marker; long panel lines were cut off
  → shorter texts (full text still on hover).
- Contact sheet `docs/art/contact_sheet_stage6_infra.png` inspected (machines off/on, faces at 7×, items at 8×); the
  pellet and the injector were redrawn after the first sheet (they read as sticks).
- **Not tested**: the production JAR on a real dedicated server and a production client (lead, at the release); the
  Comms Array, Bio-Genome Archive and Propulsion Lab runs on their real worlds (the GameTest runs the archive with a
  stand-in site; runInfraCheck runs the observatory on real Mercury); a full player journey ending at a hub (the arrival
  code ran for real, the departure was simulated by setting the record's crossing to end); the survey-scanner and
  observatory boosts on a real orbit (GameTest only); hoppers feeding the reactor; multiplayer crew sharing of rewards
  beyond the starter and a visitor (uses the existing crew research sharing).

## Stage 6H — Deep Space (derelicts, abandoned station, nebula, black hole, anomalies) (2026-12-02)
Sandbox: 4 cores and 15 GB shared with other workstreams (load 10-27 during the runs), no GPU, no audio.
- `./gradlew build --max-workers=2` ✅ BUILD SUCCESSFUL (`starhaven-0.6.0-stage6.jar`, not committed). `check_lang.py` ✅ 0
  missing keys. Generators rerun idempotently after each merge (`generate_stage6_deepspace_worlds.py`, `_data.py`).
- `runGametest` ✅ **187/187** on the branch merged with `claude/bold-maxwell-qebtye` at 74f7fd6 (one earlier run on the
  6I merge had `stage3gametests.marsregionsandterrain` fail on timing, 24.6 ms/chunk under load; the rerun passed 184/184).
  15 new in `DeepSpaceGameTests`: places are orbits in their systems (stars, dimension files, survey per place, Saturn →
  belt fuel and time); places hidden in navigation until surveyed (a Kestrel from Saturn sees the belt only after
  `DeepSpaceObservatory.teach`); survey chain gated step by step (no luck); site plans (rooms, loot, ≥ 18 logs, the
  station's 1 leak / 3 conduits / 1 breach / signal, the vault, the array, the collector; no overlaps, the outpost spot
  free, below the Odyssey berth; every research-sample container survives on 40 different seeds; no log inside the dose
  radius); chunk-by-chunk placement with loot tables; all 13 loot tables roll with their guaranteed samples; hazard rules
  bounded with wider warning rings and 30 warning ticks before an arc; the reactor dose only within 7 blocks (real
  survival players joined to the test server — the helper's mock players are creative and hazards spare creative players);
  an arc hits only the player beside the conduit; the breach drags, a sneaking player holds on, nothing beyond 6 blocks,
  a Structural Panel seals it; the collector only in the nebula (stand-in `TEST_SITES`), only with power, stops when
  covered; the Horizon Array with crystals and power gives a dataset (progress skipped to the end); the tidal band only
  warns, the zone pushes back and hurts after its grace; anomalies scan only in their active phase (the eddy always) and a
  real eddy carries a loose item; logs recorded, anchors near sites, research and blueprint gating.
- `runDeepSpaceCheck` (dev **dedicated server**, fresh world `build/deepspacecheck`, port 25800) ✅ **55 PASS, 0 FAIL**,
  RESULT ALL PASSED, 187.6 s. All five dimensions load; every site generated and compared with its plan block by block
  (Brightwater 4,497 blocks / 35 chunks, Lantern 1,732 / 24, Threshold 4,993 / 66, Amaranth 6,456 / 45, Erebus Watch
  1,218 / 20, Cinder Rig 1,360 / 20, anomalies 28-53; 6-35 ms per chunk with plan + feature); every planned container
  holds its loot table (Brightwater 11, Lantern 2, Threshold 5, Amaranth 3, Erebus Watch 2, rig 1; one empty locker per
  wreck is furniture); the rig's collector and the post's array can work where they stand (`siteProblem` null); scenery
  between the sites in a 17×17-chunk square (825-23,957 blocks); Erebus' buoy line 33/33; the outpost spot free.
  Visits (creative watcher, 700 ticks beside each main site): every anomaly and arcing conduit cycled in the real world
  (belt 1/1, station 4/4, ark 1/1, nebula 1/1); server 9.4 ms/tick at the first visit (spawn chunks still loading),
  2.3-2.5 ms/tick at the others.
- **Real client** (Xvfb, software rendering, 1280×720, `-Xmx1400m`, copy of the check world in
  `build/deepspaceclient/saves/deepspace`, marker `deepspace-shots`): `runDeepspaceClientshots` → **34 screenshots** in
  `docs/screenshots/stage6_deepspace/`, all inspected: Brightwater exterior, torn hold, bridge, cargo hold, engineering;
  Lantern exterior, sensor dome, labs; gravity eddy; belt sky; Threshold exterior, hub, observatory, reactor leak, power
  arcs (taken in an arc's warning phase), hull breach, signal mast (taken while transmitting); Amaranth exterior, living
  and dead gardens, sleeper bay, seed vault, strange object (awake); Cinder Rig, its collector idle and working (the
  harness placed a charged battery bank and canisters beside it), nebula sky ×2, plasma lattice (mid-discharge); Erebus
  from the platform, from the dome, Erebus Watch exterior, the Horizon Array, the buoy line. Interior shots give the
  camera Night Vision (what the Helmet Lamp gives). Problems found and fixed: the freighter speckled with white weathered
  plates (dark palette only now); the nebula sky mostly black (now an ember dome glow and ten large clouds) and distant
  rock as black silhouettes (the nebula uses the profile's haze for fog); the rig's collector under its own intake funnel
  (no open sky: moved clear, and the world check now checks the site machines); a tear could scorch the Lantern's science
  locker on some seeds (tears never take a container; locker moved; 40-seed GameTest); the solar truss of Threshold ran
  through the reactor (raised); cameras moved closer. Known look: the strange object reads as a dark glass shape more
  than a smooth ovoid.
- **Not tested**: the production JAR on a real dedicated server and a production client (lead, at the release; the dev
  dedicated server ran all common code without client classes); a player actually flying a shuttle to the places and
  founding an outpost (the travel listing and the Odyssey berth hook are GameTest/code-path only); a full 10-20 minute
  survey or 15-minute observation in real time (progress skipped in GameTests); the tidal zone on a craft in local flight
  (GameTest on a player only); audio (no audio device; the keyword hooks select the Stage 6 sets by dimension id);
  multiplayer crews sharing the discoveries (uses the existing research pooling).

## Showcase screenshots (2026-12-02/03)
Real dev client under Xvfb at 1920×1080 (`runShowcaseShots`, `ShowcaseShots` command script), no shaders, Fancy
graphics, render distance 12; each camera move waited for every chunk within 10 chunks, all sections compiled and
60+ ticks of light settling. About 230 candidates shot across four world copies (Odyssey world, elysiancheck,
obsidiancheck, nyxcheck); the ten chosen are in `docs/screenshots/showcase/` with what was staged (README there).
Observed for real along the way: the Odyssey's bridge departures Elysian orbit → Earth orbit → lunar orbit → Saturn
orbit → Elysian orbit (crossings fast-forwarded by the harness); a departure while the captain stood outside the hull
and one to Saturn without the Deep-Space Drive were correctly refused. Not tried: shader alternates (Sodium/Iris).

### 2026-12-06 — Odyssey boarding from a spacewalk (player report: "entering doesnt work")
- Cause: the shell's click box was 24×14 around its centre while the hull is drawn ~135 long and 74 wide; from beside
  the hull you were far outside the box and the 3-block reach, and entity look-ups only search sections near the
  crosshair (the shell lives in its centre's section). The airlock also let you out inside the drawn hull.
- Fix: the shell's box is the drawn hull at its heading (`Odysseys.drawnHullBox`), `LevelEntityLookupMixin` adds loaded
  shells to box look-ups (as vanilla does for dragon parts), and the airlock/tether point is two blocks off the forward
  docking port, facing it (`Odysseys.airlockPoint`).
- GameTest `odysseyHullIsClickableFromTheAirlock` (headings 0/90/180/270/37): exit outside the hull, hull within reach,
  a crosshair-style look-up from the exit finds the shell. `runGametest`: **277/277 passed**.
- Not yet tried: boarding with a real client in a live world (next client screenshot run); 7K/GUI/sky branches not yet merged.

### 2026-12-06 — merged tree (7K + 7B GUI-all + 7A sky fixes + asset specs)
- `runGametest`: **287/287** on the merged tree; `check_lang.py`: 0 missing keys.
- `runGuiShots -PguiOnly=flight` (dock, Pad trips, Navigation Sol/Plan/Surface/Galaxy; 192 frames, 4 window sizes × every
  GUI scale, English + pseudo-locale, larger text): first run 119 violations on the two 7K screens (ring labels at
  3.99:1, labels cut by the clip area, Pad trips info spilling over its panel); after the fixes **0 violations**.
- Not run on this tree yet: dedicated server with the production JAR, migration, self-tests 1–8 (7J).

### 2026-12-06 — Radiation removed (player request: "remove radiation please its annoying"; DECISIONS 110–114)
Run on this branch in the shared sandbox (4 cores, other workstreams building at the same time).
- `./gradlew build runGametest --max-workers=2`: first run **290/291**. The only failure was
  `creaturegametests.frostglintfleesaswimmer` ("the frostglint darted away: 2.7 -> 4.0", needs > +1.5). That is a random
  swim test that does not touch radiation. Rerun of `runGametest`: **291/291 passed** (287 before + 4 new).
- New GameTests (`RadiationRemovedGameTests`), all passing:
  - `oldPlayerTagWithDoseLoadsCleanly`: a v7 player tag with `radiation: 287` decodes with every other field intact, and
    re-encoding writes no `radiation` key.
  - `playerMigrationConvertsRadiationGearOnce`: worn and spare suits with the module refund 8 titanium, 4 gold and
    2 circuit boards. Ward potions/splash/arrows convert into 2 Awkward Potions + 2 Vitalis Root + 5 arrows, and the
    effect is cleared. Suit O₂ is unchanged and the version goes to 8. A second run changes nothing. A module put back
    in a worn suit is refunded exactly once by the per-second tick.
  - `retiredRadiationGearIsNotCraftableAndSalvages`: no Fabricator or vanilla recipe and no brewing mix makes any retired
    item. The ids stay registered and the salvage amounts are exact. `energy_cell_jovian` needs the Jovian research.
  - `formerlyGatedDestinationsNeedNoShielding`: no place has a radiation hazard, and the retired upgrade fits no ship
    class. A Kestrel with Deep-Space Drive and Fuel Pod reaches Jupiter orbit and Europa from the belt, and an old
    installed upgrade changes neither stats nor fuel.
- Replaced or updated tests:
  - `deepspacegametests.crackedreactorcoreisharmless`: 120 ticks beside the core, full health, no effects, no hint.
  - `habitatgametests.eventswarnfirstandflaresharmnobody`: an exposed player through a whole flare keeps full health
    and gets no effects, and solar output is 0.
  - The Progression audit (`build/gametest/progression-report.txt`): 589 items, 578 survival items, **0 unobtainable,
    milestones unreached: []**; Jupiter orbit and Europa at round 5, as before. The three retired items are listed as not
    survival by design.
- Checks:
  - `check_lang.py`: **0 missing keys**.
  - `check_ids.py` against the 0.5.1, 0.6.0 and 0.7.0 release JARs: **every id still registered**.
- Migration log on the GameTest server: `[migrate] player test-mock-player v0 -> v8: radiation removed: dose cleared,
  0 suit module(s) refunded, 0 Radiation Ward potion(s) converted, 0 retired item(s) left to salvage`. This was a test
  tag; the conversion itself is covered by the migration GameTest above.
- `./gradlew runHabitatCheck` (fresh world, dedicated dev server): **28 PASS, 0 FAIL**, 496.6 s. During 40 s of the
  flare: health 20.0, effects 0, the Solar Panel made nothing for 90.0 s and came back. Meteor showers, unload/reload
  and the game rule behaved as before.
- `./gradlew runSelftest7` (fresh world, dedicated dev server, `travel.time_percent=20`, `capstone.time_percent=5` as in
  the usual test config): **102 PASS, 3 FAIL**, 19 min 37 s.
  - Jupiter orbit was reached with Deep-Space Drive + Fuel Pod only: "health after 5 s of spacewalk at Jupiter: 20.0",
    no sickness. Europa (landing, ocean, Selkie, wildlife) all passed.
  - The 3 failures are the same 3 non-radiation failures as a run of the unchanged tree earlier today
    (`/home/user/symmetrical-meme/build/selftest7/report-phase7.txt`, 08:55):
    - Mercury suit coolers: "2 O2 a second: 0"
    - Venus crushing pressure: "health 20 -> 20.0"
    - Enceladus geyser vent beside the observatory
  - That earlier run's fourth failure was the old Jupiter dose check, which this change replaces.
  - A first attempt with the default config (100 % journey time) timed out on the Mercury arrival (2400-tick limit for
    a 144 s journey). That was a harness setting, not a game fault.
- Not run (honestly):
  - `runSelftest1`–`6`: `Stage2Loop` (spacewalk with no sickness) and `Stage3Loop` (5 s outside on Mars with no
    sickness) were updated but not run. Each chain takes 20–60 min here.
  - `runDeepSpaceCheck`: the station layout is unchanged, and the core is covered by the GameTest above.
  - A migration on a copy of a real 0.7.x world with a dose and radiation gear. The conversion was tested only on a
    synthetic player in GameTests.
  - The production JAR on a dedicated server.
  - A real client: the HUD and PDA without the radiation gauge, the new tooltips and the room screen line were not
    looked at.
