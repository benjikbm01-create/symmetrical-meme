# Starhaven — external asset integration guide

How models, textures and animations made outside the repository (by the external asset author, "GPT") become part of
Starhaven: we write the specifications, GPT builds from them, the player carries the files, we validate, integrate,
wire, test and screenshot. ✅ = built and tested in this repository, 🛠 = planned.

## Asset documents (index)

| Document | What it is | Who writes it |
|---|---|---|
| [`ASSET_MASTER_LIST.md`](ASSET_MASTER_LIST.md) | every asset that needs creating/replacing/improving, by category and priority | the lead |
| [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md) | the binding technical rules (formats, naming, textures, coordinates, pivots, UVs, transparency, emissive, budgets, animations, real examples); sent with **every** batch | this workstream ✅ |
| [`MACHINE_SPECIFICATIONS.md`](MACHINE_SPECIFICATIONS.md) | machines and multi-blocks, one `### starhaven:<id>` section each | spec workstream |
| [`ANIMATION_SPECIFICATIONS.md`](ANIMATION_SPECIFICATIONS.md) | animation states, groups, pivots, timing, gameplay sources | spec workstream |
| [`SPACECRAFT_SPECIFICATIONS.md`](SPACECRAFT_SPECIFICATIONS.md) | spacecraft (incl. the launch/landing sequence states) | spec workstream |
| [`VEHICLE_SPECIFICATIONS.md`](VEHICLE_SPECIFICATIONS.md) | rover, exosuit, submersible | spec workstream |
| [`CREATURE_SPECIFICATIONS.md`](CREATURE_SPECIFICATIONS.md) | wildlife (guardians only as "see spoiler spec") | spec workstream |
| [`EQUIPMENT_SPECIFICATIONS.md`](EQUIPMENT_SPECIFICATIONS.md) | tools, weapons, armour (Stage 7 families only by spoiler reference) | spec workstream |
| `INTEGRATION_GUIDE.md` (this file) | the workflow, generator protection, batches, revisions, the tools | this workstream ✅ |
| [`ASSET_PROGRESS.md`](ASSET_PROGRESS.md) | tracker: spec → delivered → validated → integrated → screenshots → revisions | the lead fills it |
| [`asset_manifest.json`](asset_manifest.json) | machine-readable manifest, **generated** by `tools/assets/build_manifest.py` from `manifest/*.json` | generated |
| `docs/spoilers/assets/` | spoiler specs and `asset_manifest_spoilers.json` — **hand to the asset author without reading** | spec workstreams |

Folders:

| Path | Content | In git |
|---|---|---|
| `docs/assets/manifest/*.json` | manifest fragments, one per spec workstream | yes |
| `incoming_batches/<batch>/` | bundles we make for GPT (`BRIEF.md`, `manifest.json`, `TECHNICAL_STANDARDS.md`, `reference/`) | no (`.gitignore`) |
| `incoming/<batch>/` | what the player drops in from GPT, plus `VALIDATION_REPORT.md` | no (`.gitignore`) |
| `art_src/<id>/` | the kept editable sources of every integrated external asset (`.bbmodel`, PSD/PNG layers, notes, revisions) | **yes** |
| `art_src/external_assets.json` | the generator-protection registry | **yes** |
| `tools/assets/` | the asset tools and their self-tests | yes |

## The workflow

### 1. We spec
- Each asset gets one `### starhaven:<id>` section in its category spec (stable anchor; the batch tool cuts sections by
  it) and one manifest entry in `docs/assets/manifest/<fragment>.json` (schema in TECHNICAL_STANDARDS, *Manifest*).
  Spoiler assets go to `docs/spoilers/assets/` and `docs/spoilers/assets/manifest/` only.
- Merge and check: `python3 tools/assets/build_manifest.py` → `docs/assets/asset_manifest.json` (+ the spoiler
  manifest). It validates the schema, that every id is a real registry id (it says which source it used:
  `build/gametest/registry-ids.txt` from `./gradlew runGametest`, the main checkout's copy when run in a worktree, else
  a scan of lang keys, blockstates, item models and Java registrations), duplicates, spoiler placement and that the
  `spec_doc` section exists. Fix every error before making a batch.

### 2. GPT creates
- Make a bundle: `python3 tools/assets/make_batch.py <ids|category|priority:category> --name b03_power [--zip]`.
  It writes `incoming_batches/b03_power/` with `BRIEF.md` (technical essentials + delivery checklist + each spec
  section + its manifest entry), the full `TECHNICAL_STANDARDS.md`, `manifest.json` and `reference/` (the asset's
  current models, textures, blockstate and generated Java, so GPT sees what exists). Spoiler assets only with
  `--spoilers` (the brief then starts with the spoiler banner; never open it).
- The player gives GPT the bundle (zip or the files). One batch = one GPT conversation.

### 3. The player drops the files in `incoming/<batch>/`
- Same batch name as the bundle; any layout (flat or one sub-folder per asset); keep GPT's `manifest.json` if it sent
  one back. Nothing in `incoming/` is used by the game.

### 4. We validate
- `python3 tools/assets/validate_delivery.py incoming/<batch>` → `incoming/<batch>/VALIDATION_REPORT.md` and
  `validation.json`, exit 1 on errors. It matches each file to its manifest entry (folder name or file-name prefix),
  then checks: `.bbmodel` structure (cubes only, groups, entity cubes inside groups), the block rules (bounds −16…32 in
  block space, one rotation axis, 0/±22.5/±45, per-face UV, 16 texels per block), the entity rules (box UV, boxes inside
  the sheet, power-of-two sheets within the class maximum), embedded textures and their sizes, UVs inside textures,
  overlapping islands, group names the spec's states need, animation names = spec states, loop modes and lengths,
  numeric keyframes, cube budgets; plain JSON models against the vanilla 1.21.1 rules with every texture reference
  resolved; PNG sizes and pixel-art heuristics.
- Errors go back to GPT as a revision request (step 9). Warnings are judged by us (a warning on colour count can be a
  legitimate glass gradient the spec asked for).

### 5. We integrate
- `python3 tools/assets/import_bbmodel.py incoming/<batch>/<file>.bbmodel --id starhaven:<id>` converts into the
  staging folder `build/asset_import/<id>/` (resources tree + `java/` + `import_summary.json`); nothing in the project
  changes. Targets (default from the manifest's `deliver.format`):
  - `block`/`item` — vanilla JSON + PNGs; `--split-groups` makes one model per top-level group (state parts for the
    multipart blockstate); `*_emissive`/`*_glass` groups or Blockbench face tints set tint 9/8/10. `--model-dir
    block/machine/<id>` and `--texture-dir block/machine` keep the machine layout (and the render hints, which apply
    under `block/machine/`).
  - `animated_block` — `body.json` (+ split parts) for the still groups, `ber_<group>.json` per moving top-level group,
    modelled in place; `<Name>Parts.java` (model ids, pivots in block px, rest rotations, keyframe clips converted to
    block space) and `BerKeyframes.java` (plain-Java sampler, vanilla interpolation rules).
  - `entity` — `<Name>Geometry.java` (a vanilla `LayerDefinition` in our model space: Blockbench (x, y, z) → (−x, −y, z),
    group rotations (−rx, −ry, rz), rotated cubes wrapped in their own child part, locators as constants),
    `<Name>Animations.java` (vanilla `AnimationDefinition` constants; Blockbench's raw keyframe values go through
    `posVec`/`degreeVec`/`scaleVec` exactly as Blockbench's own Java export does), sheets under `textures/entity/`.
- Look at the staged files, then `--install`: copies the resources into `src/main/resources` (refuses to replace an
  existing file without `--replace`), copies the `.bbmodel` to `art_src/<id>/` and registers every installed path in
  `art_src/external_assets.json`. Generated Java is never installed automatically: move it into the right client
  package (e.g. `client/creature/`, `client/machine/`) when wiring (step 6).
- **Never overwrite a working asset until its replacement is validated** — in the tool (staging first, `--replace`
  explicit) and in practice: the old files stay in git history; if the new asset fails in game, `git checkout` the
  files and remove the registry entry in the same commit.
- Blockstates, collision shapes (`MachineShapeData`/`VoxelShape`s), loot tables, lang, item models that point at block
  models and the client registrations are **ours**, written from the spec — GPT's files never replace them.
- Multi-block machines: 🛠 the importer does not slice a whole multi-block into per-cell models yet. Until it does, take
  the cell boxes from the `.bbmodel` into `generate_machine_models.py`-style slicing (`machinekit.split_box`) or have
  GPT deliver one project per cell. Spec: cells from the manifest `size.blocks` and the controller position; a cube
  crossing a cell border is cut with its per-face UV rectangles cut proportionally; rotated cubes must not cross borders.

### 6. We wire animations to gameplay state
Every visual state is driven by real, synced server state (art direction §5–6): block states for discrete things
(`lit`, `working`, `charge`, levels), synced block-entity fields for continuous values (turbine `spin()`, reactor
`load()`, battery `flow()`), entity data for creatures and vehicles. Never animate on a client guess.
- **Discrete states (baked):** add the parts to the multipart blockstate (`when` → `apply`), one per state value, as in
  TECHNICAL_STANDARDS §12A.
- **Animated block parts (BER):** register `<Name>Parts.MODELS` with `ModelLoadingPlugin.addModels` (as
  `MachineModelsClient` does), register a `BlockEntityRenderer`, and in `render()`:
  `ModelDraw.face(pose, facing)` → translate to `PIVOTS[i]/16` → rotate by `REST_ROTATION[i]` + the sampled rotation
  (Z, then Y, then X) → translate by the sampled position/16 and `-PIVOTS[i]/16` → `ModelDraw.draw(...)`. Sample with
  `BerKeyframes.sample(Parts.RUNNING, Parts.FAN, BerKeyframes.ROTATION, seconds, out)`; `seconds` comes from the game
  time × a speed that eases toward the synced value (pattern: `WindTurbineRenderer`, and on the unmerged branch
  `worktree-agent-a0809cebc1ecb35ee` `OxygenGeneratorRenderer` fan spin-up/coast-down, `BatteryBankRenderer` pulses from
  `BatteryBlockEntity.flow()`, the Fusion Reactor's rings from `load()`). Client-only angle/time fields live on the
  block entity, never saved. Set `getViewDistance()` (32 small parts, 48 glows, 96 rotors) and `shouldRenderOffScreen`
  when a part leaves the block. 🛠 `ModelDraw` has `rotateZ` only; add `rotateX`/`rotateY` (same 3 lines) with the
  first imported part that needs them; move `BerKeyframes.java` into `client/machine/` once.
- **Entities:** register the layer (`EntityModelLayerRegistry.registerModelLayer(layer, XGeometry::x)`); for
  keyframe clips the model must be a `HierarchicalModel` (vanilla `KeyframeAnimations.animate(model, CLIP,
  elapsedMillis, weight, cache)` finds parts by name). 🛠 Our `CreatureModel` is a plain `EntityModel` with a formula
  animator; for the first imported creature, make it extend `HierarchicalModel` (it already holds `root`) or add a
  small keyframe `Animator` that calls `KeyframeAnimations.animate` — then reuse it for every species. Locomotion clips
  use the vanilla walk pattern (time from the walked distance, weight from the speed); state clips (`launch_countdown`,
  `touchdown`) use an `AnimationState` started when the synced state changes. Emissive layers: `RenderType.eyes(layer)`
  with a brightness from gameplay (see `CreatureRenderer.GlowLayer`, `SpacecraftRenderer`).
- Hitboxes, seats and cameras are code (`EntityType` dimensions, `VehicleSeats`, the cockpit checks): locators in the
  `.bbmodel` (`seat_pilot`, `camera`) are exported as constants for this — compare them with the spec, do not trust
  them blindly. Cockpit vehicles must still pass `check_cockpit` (clear first-person view through glass).

### 7. We check collision, placement and rendering
- GameTests: shapes per facing and multi-block placement (pattern `MachineModelGameTests`), state follows contents,
  `./gradlew build runGametest` all green, `python3 tools/check/check_lang.py`.
- Renderer: vanilla (Indigo), Sodium, Sodium + Iris + Starhaven Shaders (`xvfb-run -a ./gradlew prodClientShaders`)
  once per new asset class: emissive faces lit, translucent parts sorted, no z-fighting, no missing textures in the log.
- Performance: element/box counts within budget (validator), BER culled, no per-frame allocation in renderers.
- A dedicated server still starts (common code never touches client classes).

### 8. We take in-game screenshots
- Real client, under Xvfb, with a showroom harness: `runMachinePilotShots` (main: the 7B pilot machines in a sky
  showroom, off/running/dark room/items) or the furnished-habitat scene of `MachinePilotV2Shots` (unmerged branch);
  creatures/vehicles/ships with their existing sets (`runClientshots` markers, `runElysianShots`, `runKestrelShots` …,
  see `docs/TESTING.md`). Per asset: close-up from 3–4 angles, 6–8 blocks away, off and running (or idle and moving),
  daylight and a dark room, and once with shaders.
- Screenshots go to `docs/screenshots/assets/<batch>/` (spoiler assets to `docs/screenshots/spoilers/`), results to
  `docs/TESTING.md` and the tracker (`ASSET_PROGRESS.md`).

### 9. Revisions
- Anything wrong (validator errors, in-game problems, style) goes back to GPT as a short revision note: the asset id,
  what is wrong (with the screenshot), what to change — and the same bundle (`make_batch.py <id> --name <batch>_r2`).
- GPT delivers `<id>_r2.bbmodel` (then `_r3` …) + `CHANGES_r2.md`; the player drops them into
  `incoming/<batch>_r2/`. The validator and importer strip `_rN` when matching ids and naming outputs; the importer
  records the revision in `import_summary.json` and the registry entry.
- `art_src/<id>/` keeps every integrated revision (`<id>.bbmodel`, `<id>_r2.bbmodel` …) — the newest one is the
  source of what is in the game (the registry entry's `source`).
- Three rounds without convergence → we fix it ourselves in Blockbench (it is our source now) or simplify the spec.

## Generator protection ✅

The Python generators in `tools/art` and `tools/data` rewrite models, textures, blockstates and Java geometry on every
run (several delete and rewrite whole folders). An externally owned file must never be overwritten by them.

- **Registry:** `art_src/external_assets.json` — `{"version": 1, "assets": [{"id", "paths", "source", "revision",
  "integrated"}]}`; `paths` are repository-relative; a path ending in `/` protects the whole folder.
  `import_bbmodel.py --install` adds entries; hand edits are fine.
- **Guard:** `tools/art/external_guard.py`, imported by `pixelkit.py` (so by every generator that uses it) and
  explicitly by every other generator in `tools/art` and every `tools/data/generate_*.py` (through the
  `tools/data/external_guard.py` shim). For a protected path it skips `open(..., 'w'/'a'/'x'/'+')`
  (builtins, `io`, `pathlib`), `PIL.Image.Image.save`, `os.remove`/`os.unlink` and `os.replace`/`os.rename` onto it,
  prints `[external] skipped <op> of <path> (owned by external asset <id>; …)` and a summary at exit; every other file
  is written normally. A new generator must `import external_guard` before it writes (or import `pixelkit`).
- **Protect the whole set:** register every file of the asset (model folder with a trailing `/`, all its texture pages,
  blockstate, item model). A generator that re-packs a machine's texture pages while one of its models is protected
  would otherwise pair new pages with the old model. Generators also read the protected files back (contact sheets then
  show the external model — intended).
- `STARHAVEN_EXTERNAL_ASSETS=<file>` points at another registry (tests). `STARHAVEN_ALLOW_EXTERNAL_OVERWRITE=1`
  disables the guard for one run — only to roll an asset back to its generated version, removing its registry entry in
  the same commit.
- Tested for real (2026-12-06, this worktree): `generate_textures_ores.py` with one ore's texture, model and blockstate
  protected and replaced by sentinels → 3 writes skipped, sentinels unchanged, no other file changed; a control run
  without the entry wrote nothing different from git. `generate_machine_models.py` with the Fabricator's model folder,
  both texture pages, blockstate and item model protected (and `body.json` replaced by a valid stand-in) → 20 operations
  skipped (9 deletes, 9 writes, 2 image saves), every protected file byte-identical, no other asset file changed (the
  contact sheet showed the stand-in, then was restored). The unit tests in `tools/assets/test_assets.py` cover each
  guarded operation.

## Batches

**Size.** One batch = what GPT can do well in one conversation with one brief:
- 3–6 single-block machines or decor blocks (`java_block_model`), or
- 2–3 animated machines (`bbmodel_block_animated`), or 1 multi-block machine, or
- 2–4 small/medium creatures, or 1 large creature/guardian, or 1 vehicle, or 1 spacecraft, or
- 8–16 flat item icons, or 1 armour family (layers + icons).
Keep a batch within one category and art context (same palette, same reference files). High-priority assets first;
the first batch of a new format is a single asset (a pilot) so the pipeline is proven before volume.

**From spec to batch.** The manifest entry is the contract (ids, format, files, sizes, groups, states, emissive and
transparent parts); the spec section is the description (look, components, references). `make_batch.py` puts both, the
technical essentials and the reference files into the bundle, so GPT never needs the repository. Before making a batch:
`build_manifest.py` without errors, every asset's spec section present (the tool notes a missing one), and the
`animation.states` groups/names final — the validator holds the delivery to them.

**Names.** `b<NN>_<category>` (`b01_power`, `b02_wildlife`), revisions `b01_power_r2`; spoiler batches `s<NN>_…`.

## Tools reference (`tools/assets/`, Python 3, Pillow, no network)

| Tool | Does |
|---|---|
| `build_manifest.py [--check] [--ids FILE] [--no-id-check]` | merges fragments → `asset_manifest.json` (+ spoiler manifest); schema, ids, duplicates, spoilers, spec sections |
| `make_batch.py <selectors> --name N [--spoilers] [--zip]` | the GPT bundle in `incoming_batches/N/` |
| `validate_delivery.py incoming/<batch> [--format F] [--id ID]` | the validation report; exit 1 on errors |
| `import_bbmodel.py <file.bbmodel> --id ID [--target T] [--split-groups] [--install [--replace]]` | conversion to JSON models / BER parts / entity geometry + clips; staging, then install + archive + protect |
| `assetlib.py` | shared code: schema, registry ids, spec sections, `.bbmodel` parsing (4.x and the newer `groups` layout), vanilla model rules |
| `samples/make_samples.py` | writes the tiny hand-made test projects (`tiny_panel`, `tiny_fan_box`, `tiny_critter`, `broken_block`) |
| `test_assets.py` | self-tests of all of the above (unittest) |

Self-tests: `python3 tools/assets/test_assets.py` — samples reproducible; validator passes the good samples and
reports each planted error of `broken_block`; manifest merge (schema errors, duplicate, spoiler leak, unknown id,
spoiler manifest written); batch bundle (spec section cut, spoiler left out, `--spoilers` banner, references copied);
block/animated/entity imports (bounds, UV scaling, tint hints, pivots, model-space conversion, locators, keyframe
conversion, the Python sampler); generator guard (every guarded operation, unprotected files written); and, when a
JDK and the mapped Minecraft 1.21.1 jar from the Gradle cache are present, the generated Java is **compiled and run
against the real game classes**: the entity geometry bakes, vanilla `KeyframeAnimations` plays the imported clips,
`BerKeyframes` samples the block clips, and the values equal the Python sampler's (skipped with a note otherwise).
