# Starhaven asset batch `b01_pilot_machines`

Made 2026-12-06 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:battery_bank starhaven:oxygen_generator starhaven:fusion_reactor starhaven:fusion_reactor_part starhaven:wind_turbine starhaven:wind_turbine_part starhaven:fabricator --name b01_pilot_machines --out docs/assets/batches --notes docs/assets/batches/notes/b01_pilot_machines.md --attach docs/screenshots/stage7_models_pilot/battery_bank_day_on_front.jpg --attach docs/screenshots/stage7_models_pilot/battery_bank_dark_front.jpg --attach docs/screenshots/stage7_models_pilot/oxygen_generator_day_on_front.jpg --attach docs/screenshots/stage7_models_pilot/oxygen_generator_dark_front.jpg --attach docs/screenshots/stage7_models_pilot/fusion_reactor_day_on_front.jpg --attach docs/screenshots/stage7_models_pilot/fusion_reactor_dark_front.jpg --attach docs/screenshots/stage7_models_pilot/wind_turbine_day_on_front.jpg --attach docs/screenshots/stage7_models_pilot/wind_turbine_dark_front.jpg --attach docs/screenshots/stage7_models_pilot/fabricator_day_on_front.jpg --attach docs/screenshots/stage7_models_pilot/fabricator_dark_front.jpg --attach docs/screenshots/stage7_models_pilot/overview_day.jpg --attach docs/screenshots/stage7_models_pilot/contact_sheet.jpg -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:battery_bank` | Battery Bank | block | energy_storage | high | needs_improvement | `bbmodel_block_animated` |
| 2 | `starhaven:oxygen_generator` | Oxygen Generator | block | oxygen_life_support | high | needs_improvement | `bbmodel_block_animated` |
| 3 | `starhaven:fusion_reactor` | Fusion Reactor | block_multiblock | power_generation | high | needs_improvement | `bbmodel_block_animated` |
| 4 | `starhaven:fusion_reactor_part` | Fusion Reactor (part cells) | block_multiblock | power_generation | high | needs_improvement | `java_block_model` |
| 5 | `starhaven:wind_turbine` | Wind Turbine | block_multiblock | power_generation | high | needs_improvement | `bbmodel_block_animated` |
| 6 | `starhaven:wind_turbine_part` | Wind Turbine (part cells) | block_multiblock | power_generation | high | needs_improvement | `java_block_model` |
| 7 | `starhaven:fabricator` | Fabricator | block | manufacturing | high | needs_improvement | `bbmodel_block_animated` |

## Delivery checklist

Put everything in **one folder named `b01_pilot_machines`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:battery_bank`: `battery_bank/battery_bank.bbmodel`, `battery_bank/battery_bank_0.png`, `battery_bank/battery_bank_preview.png`
- `starhaven:oxygen_generator`: `oxygen_generator/oxygen_generator.bbmodel`, `oxygen_generator/oxygen_generator_0.png`, `oxygen_generator/oxygen_generator_electrolysis_bubbles.png`, `oxygen_generator/oxygen_generator_electrolysis_bubbles.png.mcmeta`, `oxygen_generator/oxygen_generator_preview.png`
- `starhaven:fusion_reactor`: `fusion_reactor/fusion_reactor.bbmodel`, `fusion_reactor/fusion_reactor_0.png`, `fusion_reactor/fusion_reactor_plasma_swirl.png`, `fusion_reactor/fusion_reactor_plasma_swirl.png.mcmeta`, `fusion_reactor/fusion_reactor_preview.png`
- `starhaven:fusion_reactor_part`: delivered inside `starhaven:fusion_reactor` (same `.bbmodel`, see its section)
- `starhaven:wind_turbine`: `wind_turbine/wind_turbine.bbmodel`, `wind_turbine/wind_turbine_0.png`, `wind_turbine/wind_turbine_preview.png`
- `starhaven:wind_turbine_part`: delivered inside `starhaven:wind_turbine` (same `.bbmodel`, see its section)
- `starhaven:fabricator`: `fabricator/fabricator.bbmodel`, `fabricator/fabricator_0.png`, `fabricator/fabricator_preview.png`

Always include the editable `.bbmodel` (textures embedded) where the format has one. A revision of an asset is named `<id>_r2.bbmodel`, `<id>_r3.bbmodel`, … with a short `CHANGES_r2.md` saying what changed.


## Notes for this batch

**What this batch is.** The five machines below are the *pilot*: the player has already seen a first remodel of each
in game (pilot v1, built by our generator) and judged it. Your models replace those. They set the look of every other
machine in Starhaven, so the other technology blocks wait until these five are right. The pilot v1 files are in
`reference/assets/...` (models, texture pages, blockstates) and the in-game screenshots the player looked at are in
`reference/attached/` (`*_day_on_front.jpg`, `*_dark_front.jpg`, `overview_day.jpg`, `contact_sheet.jpg`). Where a
spec row mentions "v2" or "the branch", that is an internal rework of ours you cannot see; read it as a hint of the
direction, not as something to match.

**The player's feedback on pilot v1 (verbatim, 2026-12-06).**

> The five representative machine models are a noticeable improvement, but I think we can push their quality further
> before remodeling the remaining machines.
> The fusion reactor is the strongest example. Its exposed components, structural frame and visible core give it a
> recognizable identity.
> However, some other machines still look like generic cubes with additional mechanical details attached.
> I want you to push the art direction further:
>
> * More distinctive silhouettes.
> * Less reliance on rectangular outer casings.
> * More recessed areas and exposed internal components.
> * More detailed mechanical assemblies.
> * Better use of pipes, cables, tanks and structural supports.
> * More intentional texture shading and material definition.
> * Greater variation in machine shapes, heights and proportions.
> * More recognizable manufacturing chambers.
> * Better integrated illuminated displays.
> * Functional animations that communicate what each machine is doing.
>
> Do not restrict every machine to filling an entire one-block cube. Use negative space, narrower bodies, raised
> platforms, angled components and larger multiblock designs where appropriate.
> Maintain Starhaven's clean futuristic Minecraft aesthetic.
> I want the models to compete with the visual quality of Create and Immersive Engineering, while maintaining an
> original science-fiction identity.
> Improve these five representative machines before proceeding with the remaining technology blocks.

**What that means for each machine** (details in each asset's section below).

| Machine | Verdict on pilot v1 | What your model must do |
|---|---|---|
| `starhaven:fusion_reactor` (2×2×2) | the best one — keep its identity | Keep the exposed magnet torus, the structural crown frame and the visible glowing core column; add depth (inner and outer rings, cryostat ribs, coolant manifolds ending in flanges, cable trays, a walkway grating) and the two counter-rotating confinement rings. It is the style reference for every other machine. |
| `starhaven:wind_turbine` (1×3×1) | a good start, still plain | Tapered or lattice mast with flange joints, a sculpted nacelle with an exposed gearbox/generator section and a cooling grille, a spinner nose, twisted blades (white with orange tips) inside the clearance radius. |
| `starhaven:battery_bank` (1 block) | "a cube with details" | A rack, not a box: four tall cells with visible gaps between them, a graphite frame, copper bus bars, a cable tray, a lit front panel; the charge level readable from 6–8 blocks. Banks stand in rows: make two side by side look intentional. |
| `starhaven:oxygen_generator` (1 block) | "a cube with details" | Apparatus, not cabinet: a tall glass electrolysis cell with visible water and bubbles, a separate gas receiver tank, a compressor fan behind a guard, colour-coded pipework (water-blue, O₂-blue) that visibly runs cell → receiver → outlet. |
| `starhaven:fabricator` (1 block) | needs a "recognisable manufacturing chamber" | A maker bench with an enclosed, lit print chamber (glass sides), the gantry and tool head inside it, a material spool, still readable as a workstation the player stands at. |

**Quality bar.** Mechanical density and readability at the level the player names (Create, Immersive Engineering) —
but **original**: do not copy, trace or imitate any part, texture or recognisable design of another mod. Starhaven's
look: clean white enamel panels, graphite mechanics, teal/orange/copper accents, lit cyan and green displays,
hand-placed 16 px-per-block pixel art (no noise, no photo textures). Use the palette ramps of TECHNICAL_STANDARDS §4.

**Practical points that are easy to miss.**
- Not every machine fills its cube: use negative space, raised platforms, narrower bodies (TECHNICAL_STANDARDS §5).
  The `collision` group then follows the real silhouette (1–8 coarse boxes; per cell for the multi-blocks).
- The multi-blocks are modelled **whole**, in one frame (fusion reactor 0…32 px on every axis, wind turbine 0…48 px
  up); we slice them per cell. `fusion_reactor_part` and `wind_turbine_part` need no files of their own.
- Every lit part has an unlit twin for the "off" state (TECHNICAL_STANDARDS §8); the screenshots of v1 show both.
- Moving parts (rings, fan, rotor, gantry, pulse) are separate top-level groups with their pivots exactly where the
  spec says, and their animations are named as in each "Animation and visual states" table.
- Send `<id>_preview.png` for each machine (3/4 front and 3/4 back, off and running). We take the in-game screenshots
  ourselves, large and one per view, including inside furnished habitats, as the player asked.

## Technical essentials

### 1. Platform

| | |
|---|---|
| Game | Minecraft **Java Edition 1.21.1** (resource format of 1.21.1; no 1.21.2+ model features) |
| Loader | **Fabric** (Fabric API). **No GeckoLib, no other model library** — not a dependency and not to be added unless the lead decides so |
| Code | Java 21; client rendering through vanilla model JSON, vanilla `ModelPart` entity models and the vanilla keyframe animation system (`AnimationDefinition`, the one the Warden, Camel and Sniffer use) |
| Renderers | vanilla, **Sodium** 0.8 and **Iris** 1.8 with or without shader packs (incl. the project's own *Starhaven Shaders*) — everything must look right **without** shaders |
| Mod id | `starhaven` — every asset id is `starhaven:<name>` |
| Tool | **Blockbench** (4.10 or newer). The `.bbmodel` project is always delivered: it is the editable source we keep |

### 2. Delivery formats

Every asset in a batch has one format (its manifest entry's `deliver.format`):

| Format | Used for | You deliver | We turn it into |
|---|---|---|---|
| `java_block_model` | static blocks, the state parts of machines (body, lit/unlit, levels), 3-D item models | a Blockbench **"Java Block/Item"** project (`<id>.bbmodel`, textures embedded) **and** its exported model JSON(s) and PNG(s) | vanilla block/item model JSON (✅ the format of every Starhaven block today) |
| `bbmodel_block_animated` | blocks with moving parts (rotors, fans, gantries, pistons, doors, rings) | a Blockbench **"Generic Model"** project (`<id>.bbmodel`): static groups + one top-level group per moving part, animations in the Animate tab | baked JSON for the still parts, one `ber_<group>.json` per moving part drawn by a block-entity renderer (BER), pivots + keyframes as generated Java (✅ BER technique in use; the importer path is new) |
| `bbmodel_entity` | creatures, vehicles, spacecraft, guardians, any entity | a Blockbench **"Modded Entity"** project (`<id>.bbmodel`), **box UV**, every cube inside a named group (bone), animations in the Animate tab, + PNG sheet(s) | generated Java geometry (vanilla `LayerDefinition`, like every Starhaven entity today ✅) + vanilla `AnimationDefinition` clips (new) |
| `item_flat` | ordinary inventory items | `<id>.png`, 16 × 16 | `item/generated` (or `item/handheld` for tools) model ✅ |
| `armor_layers` | wearable armour | `<family>_layer_1.png` (helmet, chestplate, boots) and `<family>_layer_2.png` (leggings), 64 × 32 each, + 16 × 16 icons | vanilla armour layers ✅ |

Rules that apply to every format:
- **Always deliver the `.bbmodel`** (also for flat items, if you made them in Blockbench), with textures **embedded**
  (Blockbench: *File → Save Project*, textures marked as saved/embedded). Exported JSON/PNG files must match it.
- **Only cubes.** No mesh elements, no texture meshes, no planes made from meshes. Zero-thickness cubes (a fin, a leaf)
  are fine. Locators are allowed (named markers: `seat_pilot`, `camera`, `exhaust_1` …) and are read as positions.
- **No Molang**, no scripts, no particle or sound keyframes (we add sounds and particles in code; describe them in
  your notes instead), no custom model loaders, no OptiFine/CEM files.
- `render_type` in a model JSON is a NeoForge key: Fabric ignores it. You may set it as a hint; we set render layers in
  code.
- **Re-textures.** A plain full-cube block whose spec asks only for new face textures is delivered as the 16 × 16
  PNGs the spec names (no `.bbmodel` needed); it still counts as `java_block_model`.
- The format names above are the only ones the tools accept (`deliver.format` in the manifest, `--format` of the
  validator).

### 3. Naming

- Asset ids and every file, texture, group and animation name: **lowercase `snake_case`**, ASCII, no spaces
  (`oxygen_generator`, `ber_fan`, `leg_front_l`, `launch_countdown`).
- Files are named after the asset id's path: `starhaven:fusion_reactor` → `fusion_reactor.bbmodel`,
  `fusion_reactor.png`; several textures → `fusion_reactor_0.png`, `fusion_reactor_1.png` or by role
  (`fusion_reactor_glass.png`).
- **Revisions** add `_r2`, `_r3` … before the extension (`fusion_reactor_r2.bbmodel`) with a `CHANGES_r2.md` note.
- **Group names the tools read** (Blockbench outliner; one convention for every block, machine and decor piece):

| Group | Meaning | What we make of it |
|---|---|---|
| `body` | everything that is always drawn | `body.json` |
| a **state part**, named exactly as the spec's state value: `lit` / `unlit`, `active` / `idle`, `open` / `closed`, `charge_0` … `charge_4`, `level_0` …, `water_0` …, `port_north_on` … | geometry that exists only in that block state (top-level group) | one model per part, switched by the blockstate (§12A). No `state_` or `anim_` prefix |
| a **moving part**, named as the part: `fan`, `rotor`, `drum`, `head`, `ring_lower` | a top-level group that moves; its origin is the pivot (§6) | `ber_<part>.json` drawn by a block-entity renderer (a `ber_` prefix in your name is ignored) |
| `…_emissive` | a group (at any depth) whose faces glow: full brightness, no shading | face tint **9** |
| `…_glass` | a group drawn translucent (glass, water, visors) | face tint **8** |
| `…_emissive_glass` | glowing and translucent (plasma behind glass) | face tint **10** |
| `collision` | plain cubes (no texture needed) giving the coarse collision/selection boxes; never rendered | `collision.json` → our shape code (§11) |
| `glass`, `hull`, `plume`, bone names | entity groups: as each entity spec lists them | entity parts (§5, §12C) |

  You may also type the tint (8, 9, 10) into a face's *Tint* field in Blockbench instead of using the group suffix.
  Tint **0** is reserved for our colour providers (e.g. a survey beacon's lamp colour): use it only where a spec asks.
- **Texture and file suffixes:**

| Suffix | Meaning |
|---|---|
| `_on` / `_off` | the lit / unlit variant of a **texture** (`screen_on.png`) |
| `_glow` | creature emissive **layer** texture (same size as the sheet, clear except lit texels) |
| `_lights`, `_strobe`, `_thrust` | vehicle/spacecraft emissive layers: steady lights, anti-collision strobes, engine glow |
| `<id>_<state>.png` + `.png.mcmeta` | an animated texture strip for the `uv` state `<state>` of the spec (§10) |
| `<id>_preview.png` | a render of your model for review (§11); not a game texture |
| `ber_<part>`, `_compact`, `_c<n>`, `item` | (ours) block-entity part model, compact old-save form, multi-block cell `n`, item model — you do not make these files |

Texture paths in the game: blocks `textures/block/<name>.png` (machines `textures/block/machine/<machine>_<n>.png`),
items `textures/item/<name>.png`, entities `textures/entity/<name>.png` (creatures `textures/entity/creature/`),
armour `textures/models/armor/<family>_layer_<1|2>.png`. In model JSON a texture is referenced as
`starhaven:block/machine/fabricator_0` (no `textures/`, no `.png`).

### 4. Textures

| Class | Size | Notes (from the project's existing art) |
|---|---|---|
| Item icon | **16 × 16** | 240 of 240 items today |
| Block face texture | **16 × 16** per block face | 765 block textures today |
| Machine/decor texture page | **64 × 64** (UV islands of a shaped model; 16 texels per block) | all shaped machines today; up to 128 × 128 if one page cannot hold the islands |
| Animated block texture | 16 × (16·n) vertical strip + `.mcmeta` frame time | screens, bubbles, plasma |
| Armour layer | **64 × 32** | vanilla layout |
| Small/medium creature sheet | 128 × 8 … 128 × 64 | most of the 40 creatures |
| Large creature / guardian sheet | 128 × 128 … **256 × 256 max** | the biggest animal uses 256 × 256 |
| Vehicle sheet (rover, exosuit, submersible) | 256 × 128 … **256 × 256 max** | |
| Spacecraft sheet | 512 × 256 … **1024 × 1024 max** | the capital ship exterior (2048 × 1024) is a special case, not an external target yet |
| Emissive / state layers | exactly the size of the sheet they belong to | |

- **Density:** blocks and items **16 texels per block** — one texel per model pixel; a 3 × 2 px face uses a 3 × 2
  texel island. Entities likewise one texel per model unit (box UV does this by construction). Never scale a texture
  up to fake detail, never squeeze one down.
- Entity sheets are **powers of two** in both directions. Block pages are square powers of two.
- **Pixel art, deliberately placed** (the project's art rules): flat material fills with a short ramp (base, 1 lit
  edge, 1 shaded edge, an outline/line colour, one glint pixel on metal); light comes from the **top-left**: every face
  ≥ 3 × 3 gets a 1 px lit edge on top/left and a 1 px shaded edge on bottom/right. **No noise, no random speckle, no
  gradients from filters, no photo sources, no recolours of other games' textures, no copied assets.** Project
  textures use under ~40 distinct colours per 16 × 16 and under ~128 per sheet; the validator warns above that.
- **Palette** — clean white-panel sci-fi: white enamel casings (50–70 % of a machine), graphite frames and
  mechanics (20–35 %), bare steel, rubber (matte, no glint), copper for power parts. Colour is a code, never
  decoration: **orange = power/danger, blue = oxygen, water-blue = water, green = OK/charged, amber = working,
  red = stopped/empty or aviation, cyan = information, teal = life support/habitat.** Accents ≤ 5 % of the surface.
  The project's material ramps (`tools/art/machinekit.py`; base, lit edge, shaded edge, outline):

| Material | Base | Lit | Shade | Line | Use |
|---|---|---|---|---|---|
| enamel | `e3e8eb` | `f8fafb` | `b4bec6` | `9ba6af` | white casings (glint `ffffff`) |
| enamel shade | `c8d0d6` | `e3e8eb` | `9ba6af` | `7d8891` | recesses, undersides |
| graphite | `2d3239` | `434a53` | `1d2127` | `0e1014` | frames, plinths, mechanics |
| graphite dark | `1d2127` | `2d3239` | `121418` | `0a0b0e` | deepest recesses, slots |
| steel | `8d969e` | `b9c2ca` | `5b646d` | `444c54` | machined metal, pipes (glint `e6eef6`) |
| rubber | `2a2d32` | `383c42` | `1c1e22` | `141518` | hoses, feet, grips (no glint) |
| copper | `b86a34` | `e6a066` | `7a3f1c` | `5a2c12` | terminals, coils, bus bars |
| brass | `c9a02a` | `ecd05a` | `8a6512` | `5a420c` | fittings |
| teal | `2bb3a8` | `68d5ca` | `16766e` | `0b3532` | life support / habitat tags |
| orange | `f08a24` | `f9b35f` | `a24e0e` | `4a2005` | power, hazard, handles |
| O₂ blue | `3384da` | `74b8f4` | `1d5294` | `0c274a` | oxygen bands |
| water blue | `2a76ad` | `4fa3d6` | `184d78` | `0a2236` | water bands |
| hazard | `f2c53d` | `ffe9a0` | `c99a22` | `1a1a1a` | yellow/black stripes (big machines only) |
| red | `d8392f` | `ff7867` | `8a1b1b` | `3a0a0a` | stop, fault |
| navy | `243656` | `37507a` | `172238` | `0b1220` | solar cells, dark panels |
| glass | `b8e4f2` α 70 | `e8faff` α 150 | `7fb8cc` α 110 | `d8f4ff` α 190 | block glass (tint 8) |
| screen (lit) | `071820` | `5fdff4` | `0b2a35` | `25a6c4` | displays (tint 9) |
| lamps (lit) | green `6be07a`, amber `ffb347`, red `ff4a3d`, cyan `5fdff4`, blue `74b8f4` | | | | tint 9; their unlit twins are dark versions |
- Alpha: fully opaque or fully clear (cutout). Semi-transparent texels only where the spec lists a transparent part
  (glass, water, plasma, visor).
- Celestial textures (planets, skies, nebulae) are the only high-resolution exception and are **out of scope**.

### 5. Coordinate systems

#### Blocks (and block parts)
- Model JSON space: **0…16 per axis = one block**; elements may reach **−16…32** (one block beyond the cell on every
  side, vanilla's limit). **North = −Z**, east = +X, up = +Y; the face at z = 0 is the north face.
- **The front of a machine is north** in the model (the side facing the player who placed it: screens, doors, panels;
  placement sets `facing` opposite to the player's look). Services (power glands, water inlets, fuel hatches) go on the
  back or sides. Wall-mounted blocks are modelled with their back against the wall at z = 16.
- **Power and oxygen sockets.** Power cables and oxygen pipes are drawn as a 6 × 6 px core (5…11) with arms to the
  block edge, and they connect to **any** face of a conducting block. So every face that can meet a cable or pipe
  needs a solid plate or gland covering 5…11 × 5…11 at the block boundary (the front may differ; the spec says which
  faces conduct).
- **Not every machine is a cube.** Use negative space, narrower bodies, raised platforms, angled parts and taller
  multi-block forms where the spec allows; the selection outline follows your `collision` boxes.
- `facing` rotates the model about the block's vertical centre line (8, _, 8) in the blockstate:
  north `y: 0`, east `y: 90`, south `y: 180`, west `y: 270` (clockwise seen from above). Six-way blocks also use
  up `x: 270`, down `x: 90`. Model it once, facing north; never model the other facings.
- In Blockbench **"Java Block/Item"** the coordinates are these numbers directly. In **"Generic Model"** (centred grid,
  used for animated blocks) the block cell is **x −8…8, y 0…16, z −8…8** and still faces north (−Z); we add 8 to x and z.
- Multi-block machines: model the whole machine in one project with the **controller cell** (the block the player
  places) at the origin cell (model 0…16 on every axis) and the other cells around it: cell x = right (+X), y = up
  (+Y), z = back (+Z) from the controller, so a 2 × 2 × 2 machine spans 0…32 px (sizes, cell numbering and the
  controller position are in the spec). We slice it into per-cell models; after slicing every element must stay
  within −16…32 of its own cell, and a rotated cube must not cross a cell border.

#### Entities (creatures, vehicles, spacecraft, guardians)
- Blockbench **"Modded Entity"**: **1 unit = 1 pixel = 1/16 block**, +Y up, the **contact plane (feet, wheels, landing
  gear) at y = 0**, the entity's centre (its position and the centre of its hitbox) at **x = 0, z = 0**, the **front
  faces north (−Z)**, so the entity's **left side is −X** in Blockbench.
- In game (✅ every generated Starhaven entity) model space is Blockbench's with x and y negated:
  **x = left, −y = up, −z = forward**, contact plane y = 0 (`ShipGeometry`, `VehicleGeometry`, `CreatureGeometry`). The
  conversion is the same as Blockbench's own Modded Entity export; we do it in the importer.
- Yaw: Minecraft yaw 0 faces south (+Z); the renderers turn the model by `180° − yaw`, so the model's front (−Z) points
  where the entity looks. Never pre-rotate a model.
- The hitbox is a box centred on x = z = 0 from y = 0 up, with the width/height given in the spec (from the entity's
  `EntityType` dimensions). Keep the model inside it unless the spec says otherwise (wings, tails and rotors may
  overhang).

### 6. Origins, pivots and UV rules

- **Pivot = the group's origin** in Blockbench, placed exactly at the hinge: axle centre for wheels and rotors, the
  shoulder/hip joint for limbs, the hinge line for doors and flaps, the nozzle for exhaust plumes. Animations rotate
  about it; a wrong pivot cannot be fixed in code without re-modelling.
- Rotation order of groups is Z, then Y, then X (vanilla `ModelPart`, same as Blockbench).
- The **rest pose** (no animation playing) must look correct: it is what you see in the inventory, on a still entity
  and on a switched-off machine.
- **Block cubes** may be rotated on **one axis only**, by **0, ±22.5 or ±45 degrees** (vanilla limit). Animated block
  parts may turn freely while animating, but their modelled rest pose follows the same rule.
- **Entity cubes** may be rotated freely (we wrap a rotated cube into its own child part); prefer rotating groups.
- **Block UV: per-face UV.** One texel per model pixel; islands do not overlap except (a) identical faces sharing one
  island on purpose and (b) deliberate mirrors (u0 > u1). Leave a 1-texel gutter between islands (no bleeding at a
  distance). Faces that can never be seen (inside a wall, against another cube) are removed (texture = none).
- **Entity UV: box UV** (vanilla layout: a box w × h × d uses a 2(d + w) × (d + h) area at its UV offset); **integer
  box sizes** (except zero-thickness planes); every box inside the sheet; boxes do not share pixels except mirrored
  pairs (`mirror_uv` for the left/right copy of a limb) and deliberate duplicates.
- Every texture lives on one sheet per model where possible (blocks: one or two 64 × 64 pages; entities: one sheet
  plus its emissive layer).

### 7. Transparency

| Case | How | Notes |
|---|---|---|
| Cut-out shapes (grilles, leaves, ladders, cut corners) | fully clear texels | cutout layer; no sorting cost |
| Glass, water, visors **in a block model** | group named `*_glass` or face tint **8** | drawn translucent through the Fabric rendering API inside an otherwise cutout model ✅ |
| Whole translucent blocks (windows, glass panes) | a separate block, translucent layer | set in code (`BlockRenderLayerMap`) ✅ |
| Glass on vehicles and spacecraft | a top-level group named **`glass`** (cockpit canopies, windows) | drawn in its own translucent pass, back faces culled, no depth writes, so the crew inside stays visible ✅ |
| Translucent creatures (jellies, wings) | the spec says so; semi-transparent texels in the sheet | whole model drawn `entityTranslucent` ✅ |

Sorting limits: translucent faces are sorted per chunk section (blocks) or per entity, not per pixel. Two translucent
surfaces crossing each other, or more than two layers of glass in line, will flicker or vanish from some angles. Keep
glass as one outer shell with opaque things behind it, never glass inside glass. Emissive-behind-glass (plasma) uses
tint **10** (one surface, both effects).

### 8. Emissive (lit) parts

How the project draws light today (✅ verified in game, also with Sodium 0.8.13 + Iris 1.8.14 + Starhaven Shaders):

- **Block models:** faces with **tint 9** (Blockbench face *Tint* field, or a group named `*_emissive`) are drawn at
  full brightness with no shading and no ambient occlusion — displays, lamps, gauge bars glow in a dark room. Tint 8 =
  translucent, 10 = both. The tint index is consumed by our model wrapper; no colour is applied.
- **States, not glow tricks:** a part that is lit only while the machine runs is delivered **twice**, as two state
  parts named after the state values (§3): e.g. `lit` (bright colours, faces in an `…_emissive` group or tint 9) and
  `unlit` (the same geometry in dim/dark colours, no tint). We switch them by block state. Lamps
  follow the colour code; aviation red is always on.
- **Indicators show real values** (charge 0–4, water 0–3 …): deliver one small part per level as the spec lists
  (`charge_0` … `charge_4`), not one model with everything.
- **Moving block parts** that glow (a nozzle tip, a plasma sheath) are drawn by the BER at full brightness or as an
  additive glow; keep such parts in their own moving group (§3).
- **Entities:** emissive **layer textures** the size of the sheet — `_glow` (creatures), `_lights` / `_strobe` /
  `_thrust` (vehicles, spacecraft) — clear everywhere except the lit texels, which carry the light's colour. We draw
  them additively at full brightness over the same geometry, with brightness driven by gameplay (night, warning
  display, engine thrust). Lit texels on the main sheet must still look right unlit (daylight, shaders off).
- **Shaders:** shader packs do not know our emissive faces individually; Starhaven Shaders makes the **bright,
  saturated** texels of light-emitting blocks glow and leaves white panels alone. So: lit texels bright and saturated,
  unlit ones clearly darker; never rely on bloom; white enamel must not be the brightest colour of a lit display.

### 9. Geometry budgets and what renders how

Cube counts of the current models (the budget is per state that can be visible at once):

| Class | Today | Recommended | Hard limit |
|---|---|---|---|
| Single-block machine/decor (body + visible state parts) | 5–59 elements (Battery Bank body 42 + charge 17) | ≤ 64 | 128 |
| Multi-block machine | 10–16 per cell, whole Fusion Reactor (2 × 2 × 2) 106 with its lit part | ≤ 64 per cell | 128 per cell |
| Item model (3-D) | 6–60 | ≤ 64 | 96 |
| One BER moving part | 1–5 (rotor blade, gantry head) | ≤ 32 | 64 |
| All BER parts of one block | ≤ 20 | ≤ 64 drawn per frame | — |
| Small/medium creature | 6–41 boxes | ≤ 40 | 64 |
| Guardian / boss | 19–35 boxes | ≤ 48 | 96 |
| Vehicle | 94–114 boxes | ≤ 120 | 160 |
| Spacecraft | 90–136 boxes | ≤ 140 | 200 |

Why: block models are baked into the chunk mesh once (no per-frame cost, but every element costs meshing time and
memory for every placed copy); BER parts and entities are drawn every frame. Smallest geometry 1 px (½ px only for
thin plates standing proud of a surface — never coplanar faces, they z-fight).

**Decision table — what each asset becomes:**

| The asset … | Rendered as | You deliver |
|---|---|---|
| never moves; changes only in steps (lit/unlit, levels, open/closed) | baked JSON + block-state parts | `java_block_model` |
| has texture-only motion (screen scroll, bubbles, plasma swirl) | baked JSON + animated texture strip | `java_block_model` + strip PNG |
| has a part that turns/slides continuously or smoothly (rotor, fan, gantry, piston, swinging door, ring) | baked body + BER parts | `bbmodel_block_animated` |
| walks, flies, swims, drives, is ridden, or has more than ~4 moving parts | entity with generated geometry | `bbmodel_entity` |
| is held/shown in the inventory | flat 16 × 16 icon, or a 3-D item model with `display` transforms | `item_flat` / `java_block_model` |
| is worn | armour layers + icons | `armor_layers` |

### 10. Animations

- Made in Blockbench's **Animate** tab, saved in the `.bbmodel`. **One animation per gameplay state, named exactly as
  the state in the spec** (`running`, `idle`, `walk`, `swim`, `launch_countdown`, `touchdown` …).
- **Loop mode:** `loop` (repeats), `once` (plays then returns to rest) or `hold` (stays on the last frame). Length in
  seconds = the spec's `duration_ticks` / 20.
- Channels: **rotation** (degrees), **position** (pixels), **scale** (factor, 1 = none). Interpolation **linear** or
  **catmullrom** (smooth); **step** is allowed (we convert it). No Bézier, no Molang, numbers only.
- Animate **groups**, never single cubes. A moving part is a group with its pivot on the hinge (§6).
- **Animated blocks:** only **top-level groups** animate (each becomes one `ber_<group>` model); static detail inside
  a moving group moves with it.
- **Speed follows gameplay.** For motion whose speed is a game value (rotor speed = power output, wheel roll =
  distance driven, walk cycle = movement speed) deliver **one clean cycle at a nominal speed** (one turn, one stride);
  we play it faster/slower and weight it by the game value (vanilla style). Make cycles loop seamlessly (last key =
  first key).
- Clips **add** to the rest pose; two clips playing at once on the same bone add up. Give idle motions (breathing, a
  tail sway) to different bones than locomotion, or keep them small.
- Glow, visibility and texture states are **not** animations: deliver them as state parts (`lit`/`unlit`,
  `charge_0` …) or layers (§8). A `uv` state is an **animated texture**: the faces of the listed group(s) use a
  vertical strip of frames (16 px wide, or the island's size) named `<id>_<state>.png`, with
  `<id>_<state>.png.mcmeta` = `{"animation": {"frametime": <ticks per frame>}}`. A state may combine types (the
  manifest then lists them, e.g. `["rotate", "emissive"]`); `axis` may list several axes.
- **Only synced state can drive a visual.** Block states (`lit`, `working`, `charge`, `level`, `open` …) reach every
  client; block-entity and entity values only where the spec says so. Every state in a spec carries
  `synced`: `yes` (driven by synced state today), `client` (computed on every client: a clock, motion) or `no` (the
  value does not reach clients yet — we add the sync; deliver the animation anyway). A model must never show a state
  the machine is not in (no fake progress bars).
- **Who plays the clip.** Clips of moving block parts and entities are converted into Java (`BerKeyframes`, vanilla
  `AnimationDefinition`) and played as given, at a speed weighted by the game value where the spec says so. Where a
  spec says the pose is computed in code (spacecraft gear and plumes, the rover's suspension), your keyframes are the
  reference for poses and timing.
- Spacecraft use the launch/landing sequence states of the spec (countdown, ignition, hold-down, lift-off, descent
  burn, touchdown, ground hover ≤ 3 blocks). There is no free flight state.

### 11. What a delivery contains

One folder per batch (named as the batch, e.g. `b01_pilot_machines/`), inside it **one sub-folder per asset named
after the id's path** (`b01_pilot_machines/fusion_reactor/`). The manifest entry's `deliver.files` lists the exact
names, relative to the batch folder. Per asset:
1. `<id>.bbmodel` — the editable project, textures embedded, groups and animations named per spec.
2. Exported files: for `java_block_model` the model JSON as Blockbench exports it (`<id>.json`) and the PNG page(s)
   (`<id>_0.png`, `<id>_1.png` …); for animated blocks and entities the `.bbmodel` plus its PNG(s). State parts
   (`body`, `lit`, `unlit`, `charge_0` …) and moving parts are **top-level groups named as the spec says** (§3); we
   cut them from the `.bbmodel`, you do not export one JSON per part.
3. Animated strips (`<id>_<state>.png` + `.png.mcmeta`) and entity emissive layers (`_glow`, `_lights`, `_strobe`,
   `_thrust`) as listed in the spec.
4. Blocks: a top-level **`collision`** group of 1–8 coarse cubes covering every part ≥ 2 px (thin rods and fins may
   be left out), in the north-facing model's pixels; for a multi-block, boxes of every cell. It is both the collision
   and the selection outline. Keep it simple: it is what players bump into and what the outline shows.
5. `<id>_preview.png` — a render for review: a 3/4 front view and a 3/4 back view, off and running (or idle and
   moving) side by side, transparent or plain background, up to 1024 px wide. Spacecraft and vehicles deliver one
   render per view instead, `<id>_preview_<view>.png` (`front`, `side`, `top`, `three_quarter`, `night`, `cockpit_eye`).
7. Files the manifest lists under `deliver.optional` may be left out; everything in `deliver.files` is expected.
6. Optional `notes.md`: anything we should know (intended sounds/particles per keyframe, a part you could not fit).

Before sending, check: every name snake_case; every face textured or removed; no cube outside the limits; pivots on
hinges; group names = the spec's state and part names; animations named per spec and looping cleanly; texture sizes
per §4; a `collision` group on every block; nothing copied.

### 12. Exact examples from the project

These are real files of the game as it is (whitespace compacted). They show the structures your files turn into.

#### A. A baked machine with a lit state — `starhaven:atmosphere_controller`
Blockstate (`blockstates/atmosphere_controller.json`): the body always, plus `lit` or `unlit` by state, turned per facing.
```json
{"multipart": [
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/body"}, "when": {"facing": "north"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/lit"}, "when": {"facing": "north", "lit": "true"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/unlit"}, "when": {"facing": "north", "lit": "false"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/body", "y": 90}, "when": {"facing": "east"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/lit", "y": 90}, "when": {"facing": "east", "lit": "true"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/unlit", "y": 90}, "when": {"facing": "east", "lit": "false"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/body", "y": 180}, "when": {"facing": "south"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/lit", "y": 180}, "when": {"facing": "south", "lit": "true"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/unlit", "y": 180}, "when": {"facing": "south", "lit": "false"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/body", "y": 270}, "when": {"facing": "west"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/lit", "y": 270}, "when": {"facing": "west", "lit": "true"}},
  {"apply": {"model": "starhaven:block/machine/atmosphere_controller/unlit", "y": 270}, "when": {"facing": "west", "lit": "false"}}
]}
```
The lit display (`models/block/machine/atmosphere_controller/lit.json`, complete): two thin plates standing proud of
the front, every face tint 9 (emissive). UVs are in 0…16 units over the 64 × 64 page, so 0.25 = one texel.
```json
{
 "parent": "minecraft:block/block",
 "textures": {"p0": "starhaven:block/machine/atmosphere_controller_0", "particle": "starhaven:block/machine/atmosphere_controller_0"},
 "elements": [
  {"from": [3.0, 8.5, 0.0], "to": [13.0, 13.0, 0.5], "faces": {
    "down": {"uv": [3.5, 9.0, 6.0, 9.125], "texture": "#p0", "tintindex": 9},
    "up": {"uv": [3.5, 9.0, 6.0, 9.125], "texture": "#p0", "tintindex": 9},
    "north": {"uv": [3.5, 9.75, 6.0, 10.875], "texture": "#p0", "tintindex": 9},
    "west": {"uv": [14.25, 4.5, 14.375, 5.625], "texture": "#p0", "tintindex": 9},
    "east": {"uv": [14.25, 4.5, 14.375, 5.625], "texture": "#p0", "tintindex": 9}
  }},
  {"from": [11.5, 7.0, 0.25], "to": [13.0, 7.75, 1.0], "faces": {
    "down": {"uv": [14.5, 9.75, 14.875, 9.9375], "texture": "#p0", "tintindex": 9},
    "up": {"uv": [14.5, 9.75, 14.875, 9.9375], "texture": "#p0", "tintindex": 9},
    "north": {"uv": [14.5, 9.75, 14.875, 9.9375], "texture": "#p0", "tintindex": 9},
    "west": {"uv": [15.5, 9.75, 15.6875, 9.9375], "texture": "#p0", "tintindex": 9},
    "east": {"uv": [15.5, 9.75, 15.6875, 9.9375], "texture": "#p0", "tintindex": 9}
  }}
 ]
}
```
The body (`…/body.json`, first 2 of 9 elements): the cabinet and its plinth strip; the south face of the strip is
omitted (hidden against the cabinet).
```json
{
 "parent": "minecraft:block/block",
 "textures": {"p0": "starhaven:block/machine/atmosphere_controller_0", "particle": "starhaven:block/machine/atmosphere_controller_0"},
 "elements": [
  {"from": [0.0, 0.0, 1.0], "to": [16.0, 16.0, 16.0], "faces": {
    "down": {"uv": [0.25, 0.25, 4.25, 4.0], "texture": "#p0"},
    "up": {"uv": [4.75, 0.25, 8.75, 4.0], "texture": "#p0"},
    "north": {"uv": [0.25, 4.5, 4.25, 8.5], "texture": "#p0"},
    "south": {"uv": [0.25, 4.5, 4.25, 8.5], "texture": "#p0"},
    "west": {"uv": [4.75, 4.5, 8.5, 8.5], "texture": "#p0"},
    "east": {"uv": [4.75, 4.5, 8.5, 8.5], "texture": "#p0"}
  }},
  {"from": [0.0, 0.0, 0.0], "to": [16.0, 1.5, 1.0], "faces": {
    "down": {"uv": [9.25, 0.25, 13.25, 0.5], "texture": "#p0"},
    "up": {"uv": [9.25, 0.25, 13.25, 0.5], "texture": "#p0"},
    "north": {"uv": [9.0, 4.5, 13.0, 4.875], "texture": "#p0"},
    "west": {"uv": [13.75, 0.25, 14.0, 0.625], "texture": "#p0"},
    "east": {"uv": [13.75, 0.25, 14.0, 0.625], "texture": "#p0"}
  }},
  ... 7 more elements ...
 ]
}
```
The item model is one line, `{"parent": "starhaven:block/machine/atmosphere_controller/item"}`, pointing at a model
of the whole machine (with a `display` block when it needs scaling, e.g. `"gui": {"rotation": [30, 225, 0],
"translation": [0, 0, 0], "scale": [0.9, 0.9, 0.9]}`).

#### B. A moving part — the Fabricator's gantry head (`ber_head`)
`models/block/machine/fabricator/ber_head.json` (complete): the head is modelled around the block's centre column
(8, _, 8); the renderer moves it.
```json
{
 "parent": "minecraft:block/block",
 "textures": {"p0": "starhaven:block/machine/fabricator_0", "p1": "starhaven:block/machine/fabricator_1", "particle": "starhaven:block/machine/fabricator_0"},
 "elements": [
  {"from": [6.5, 13.0, 6.5], "to": [9.5, 16.5, 9.5], "faces": {
    "down": {"uv": [5.5, 0.25, 6.25, 1.0], "texture": "#p1"},
    "up": {"uv": [5.5, 0.25, 6.25, 1.0], "texture": "#p1"},
    "north": {"uv": [6.75, 0.25, 7.5, 1.125], "texture": "#p1"},
    "south": {"uv": [8.0, 0.25, 8.75, 1.125], "texture": "#p1"},
    "west": {"uv": [8.0, 0.25, 8.75, 1.125], "texture": "#p1"},
    "east": {"uv": [8.0, 0.25, 8.75, 1.125], "texture": "#p1"}
  }},
  {"from": [7.5, 11.5, 7.5], "to": [8.5, 13.0, 8.5], "faces": {
    "down": {"uv": [9.75, 6.75, 10.0, 7.0], "texture": "#p0"},
    "north": {"uv": [8.5, 14.75, 8.75, 15.125], "texture": "#p0"},
    "south": {"uv": [8.5, 14.75, 8.75, 15.125], "texture": "#p0"},
    "west": {"uv": [8.5, 14.75, 8.75, 15.125], "texture": "#p0"},
    "east": {"uv": [8.5, 14.75, 8.75, 15.125], "texture": "#p0"}
  }},
  {"from": [7.0, 16.5, 7.0], "to": [9.0, 17.0, 9.0], "faces": {
    "up": {"uv": [9.25, 14.75, 9.75, 15.25], "texture": "#p0"},
    "north": {"uv": [10.25, 14.75, 10.75, 14.875], "texture": "#p0"},
    "south": {"uv": [10.25, 14.75, 10.75, 14.875], "texture": "#p0"},
    "west": {"uv": [10.25, 14.75, 10.75, 14.875], "texture": "#p0"},
    "east": {"uv": [10.25, 14.75, 10.75, 14.875], "texture": "#p0"}
  }}
 ]
}
```
The renderer (`client/machine/FabricatorRenderer.java`, the drawing part): only while the block state `working` is
true; the pose is turned to the block's facing, then the bridge and head are moved to the head position computed from
the game time, and the nozzle is drawn full-bright.
```java
BlockState state = be.getBlockState();
if (be.getLevel() == null || !state.hasProperty(FabricatorBlock.WORKING) || !state.getValue(FabricatorBlock.WORKING)) return;
double t = (be.getLevel().getGameTime() + partial) / 20.0;
float x = (float) FabricatorBlock.headX(t), z = (float) FabricatorBlock.headZ(t);
VertexConsumer vc = buffers.getBuffer(Sheets.cutoutBlockSheet());
PoseStack.Pose p = stack.last();
saved.save(p);
ModelDraw.face(p, state.getValue(FabricatorBlock.FACING));
// bridge: its beam is at z 1..2 in its model; centre it on the head's z
ModelDraw.translate(p, 0, 0, (z - 1.5f) / 16f);
ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_BRIDGE), 1, 1, 1, 1, light, overlay);
// head: modelled around (8, _, 8)
ModelDraw.translate(p, (x - 8) / 16f, 0, (1.5f - 8) / 16f);
ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_HEAD), 1, 1, 1, 1, light, overlay);
ModelDraw.draw(p, vc, ModelDraw.model(MachineModelsClient.GANTRY_NOZZLE), 1, 1, 1, 1, LightTexture.FULL_BRIGHT, overlay);
saved.restore(p);
```
A rotating part works the same way about its pivot (`WindTurbineRenderer`): turn to the facing, translate to the
pivot (rotor nose at x 8, y 41, z 1 px), rotate by the angle the synced power output drives, draw hub and blades.
New moving parts you deliver are modelled **in place** with their pivot as the group origin; we generate the pivot
constants from your project.

#### C. An entity — a creature's generated geometry
`client/creature/CreatureGeometry.java`, the whole Frostglint (a small fish, 10 boxes, 128 × 16 sheet). Each Blockbench
group becomes a part with its pivot (`PartPose.offset…`), each cube an `addBox` at its box-UV offset (`texOffs`).
Coordinates are in-game model space (x = left, −y = up, −z = forward; y = 0 = the feet). Zero-thickness boxes are fins.
```java
public static LayerDefinition frostglint() {
    MeshDefinition mesh = new MeshDefinition();
    PartDefinition root = mesh.getRoot();
    PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.offset(0.0F, -3.0F, 0.0F));
    body.addOrReplaceChild("torso", CubeListBuilder.create().texOffs(10, 0).addBox(-1.5F, -2.0F, -2.0F, 3.0F, 4.0F, 5.0F), PartPose.ZERO);
    body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(36, 0).addBox(-1.0F, -1.5F, -5.0F, 2.0F, 3.0F, 3.0F), PartPose.ZERO);
    body.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(88, 0).addBox(-1.0F, 1.5F, -5.5F, 2.0F, 1.0F, 2.0F), PartPose.ZERO);
    body.addOrReplaceChild("lure", CubeListBuilder.create().texOffs(96, 0).addBox(-0.5F, -2.5F, -4.0F, 1.0F, 1.0F, 1.0F), PartPose.ZERO);
    body.addOrReplaceChild("dorsal", CubeListBuilder.create().texOffs(26, 0).addBox(0.0F, -6.0F, -1.5F, 0.0F, 4.0F, 5.0F), PartPose.ZERO);
    body.addOrReplaceChild("anal_fin", CubeListBuilder.create().texOffs(54, 0).addBox(0.0F, 2.0F, 0.5F, 0.0F, 1.0F, 3.0F), PartPose.ZERO);
    PartDefinition p2 = body.addOrReplaceChild("fin_left", CubeListBuilder.create(), PartPose.offsetAndRotation(1.5F, 1.0F, -1.5F, 0.0F, -0.610865F, 0.20944F));
    p2.addOrReplaceChild("pectoral", CubeListBuilder.create().texOffs(60, 0).addBox(0.0F, 0.0F, 0.0F, 4.0F, 0.0F, 3.0F), PartPose.ZERO);
    PartDefinition p3 = body.addOrReplaceChild("fin_right", CubeListBuilder.create(), PartPose.offsetAndRotation(-1.5F, 1.0F, -1.5F, 0.0F, 0.610865F, -0.20944F));
    p3.addOrReplaceChild("pectoral_2", CubeListBuilder.create().texOffs(74, 0).addBox(-4.0F, 0.0F, 0.0F, 4.0F, 0.0F, 3.0F), PartPose.ZERO);
    PartDefinition p4 = body.addOrReplaceChild("tail", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 3.0F));
    p4.addOrReplaceChild("peduncle", CubeListBuilder.create().texOffs(46, 0).addBox(-1.0F, -1.5F, 0.0F, 2.0F, 3.0F, 2.0F), PartPose.ZERO);
    PartDefinition p5 = p4.addOrReplaceChild("tail_fin", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 2.0F));
    p5.addOrReplaceChild("caudal", CubeListBuilder.create().texOffs(0, 0).addBox(0.0F, -3.5F, -0.5F, 0.0F, 7.0F, 5.0F), PartPose.ZERO);
    return LayerDefinition.create(mesh, 128, 16);
}
```
In Blockbench this fish faces north (−Z): group `body` with its origin 3 px above the floor, `fin_left` at
x = −1.5 (its left side), `tail` → `tail_fin` a chain of groups pivoting at the tail root and the fin root.

The renderer (`client/creature/CreatureRenderer.java`, the relevant parts): the sheet and its `_glow` layer by id,
the y offset vanilla expects cancelled (our meshes stand on y = 0), and the glow layer drawn additively at full
brightness with a brightness the species' state drives.
```java
this.texture = Starhaven.id("textures/entity/creature/" + spec.species().id() + ".png");
this.glowTexture = Starhaven.id("textures/entity/creature/" + spec.species().id() + "_glow.png");
...
protected void scale(Mob e, PoseStack pose, float partial) {
    float s = size(e);
    pose.scale(s, s, s);
    // the generated meshes stand on y = 0; cancel the renderer's 1.501 offset meant for vanilla-style models
    pose.translate(0, 1.501f, 0);
}
...
float k = Mth.clamp(CreatureAnimations.glow(spec.species(), e, partial, age), 0, 1);
int color = FastColor.ARGB32.colorFromFloat(1, k, k, k);
getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.eyes(glowTexture)), LightTexture.FULL_BRIGHT,
    OverlayTexture.NO_OVERLAY, color);
```
Vehicles and spacecraft follow the same pattern with fixed top-level groups the renderer looks up by name — e.g. every
spacecraft has `hull` (always drawn), `gear` (landing legs, raised into the hull in flight), `plume` (each child one
exhaust jet, scaled in length from its nozzle pivot, drawn only in the additive thrust pass) and `glass`; the rover has
`body`, `glass`, `steer_fl`/`steer_fr` (each holding a wheel), `wheel_rl`, `wheel_rr` and `lights`. The spec of each
asset lists the group names its renderer needs — use them exactly.

## Conventions of these asset classes

Shared rules of the specification documents the assets below come from. They add to the technical essentials; where they are stricter, they win.

<!-- shared block of docs/assets/MACHINE_SPECIFICATIONS.md -->
#### Machine conventions (every machine and decorative block)

These add to the technical essentials of the brief and replace the two per-workstream convention blocks the
specs once had. The rules themselves live in TECHNICAL_STANDARDS: formats §2, **group names** (`body`, state
parts such as `lit`/`unlit` or `charge_0`…, moving parts, `_emissive`/`_glass`/`_emissive_glass`, `collision`)
§3, palette and painting §4, coordinates, facing, power/oxygen sockets and multi-block cells §5, pivots and UVs
§6, glass §7, emissive parts and their unlit twins §8, budgets §9, animations, animated strips and **what is
synced** §10, the delivery folder, `collision` group and preview §11, real examples §12.

- **Quality bar.** Create / Immersive Engineering mechanical readability with an original clean sci-fi identity:
  a distinctive silhouette (recognisable as a black shape at 8 blocks), one hero part per block, recesses and
  negative space, exposed internals (pipes, cables, tanks, coils, supports), varied heights and proportions,
  integrated lit displays, functional motion. The **Fusion Reactor** (`starhaven:fusion_reactor`) is the
  reference the player liked most. Machines must also look right inside a furnished habitat, not only on a
  test platform.
- **Detail scale.** Smallest geometry 1 px (lamps, terminals, rungs, levers); ½ px only for thin plates standing
  proud of a surface (labels, screens ½ px proud of their bezel — never coplanar). Panels recessed or raised
  ½–1 px, frames and posts 2 px, pipes 2–3 px, plinths 2–3 px on 1 px feet. At most a door, a display and two
  small parts per 16 px face.
- **Coordinates in the sections** are block pixels of the north-facing model (origin at the lower north-west
  corner, +X east, +Y up, +Z south); multi-blocks in whole-machine pixels from the controller cell (§5).
- **State parts and moving parts in the sections** use the §3 names: a row such as "`lit` — plasma column"
  means a top-level group `lit`; "`fan` — BER" means a top-level moving group `fan` with its pivot as origin.
  The manifest entry under each section lists the exact group names and states the validator checks.
- **What we do, not you:** blockstates, collision/selection shapes (from your `collision` group), block-entity
  renderers, light levels, state sync, item models, Sodium/Iris/shader checks and in-game screenshots. Never
  change an id, a state name or a seat height.
- **Status words.** ✅ = exists in the game today; 🛠 = to be built from the spec; "available after
  integration" = made on the unmerged pilot-v2 branch (`worktree-agent-a0809cebc1ecb35ee`, commit c9cd1e5), not
  in the game yet.

<!-- shared block of docs/assets/ANIMATION_SPECIFICATIONS.md -->
##### How to read the machine animation tables

- **State** = the Blockbench animation name for keyframed types (`rotate`, `translate`, `scale`) and the name
  of the animated strip `<id>_<state>.png` for `uv`; the label in brackets is the workstream's wording.
- **Groups** are real top-level group names of the model (TECHNICAL_STANDARDS §3): state parts (`lit`,
  `unlit`, `charge_0` …) for `emissive`/`visibility`, moving parts (`fan`, `rotor` …) for keyframed types, the
  faces carrying the strip for `uv`.
- **Pivot** in block pixels of the north-facing model (multi-blocks: whole-machine pixels from the controller
  cell); several pivots = one per group, in order. **Axis** = model axis.
- **Timing**: 20 ticks = 1 s; speeds in degrees or pixels per tick. Deliver one clean cycle at the nominal speed;
  where the speed follows a game value we scale playback (§10). Mechanical parts ease in and coast down; a chunk
  that loads shows the end pose of a one-shot (no replay).
- **Driven by** = the gameplay value; **Synced** = `yes` (reaches every client today), `client` (computed on
  every client from a clock or motion) or **no** — the value does not reach clients yet and the text says what we
  add. Deliver the animation anyway.
- Renderers draw only genuinely moving parts and are culled with distance (32 small parts, 48 glows, 64–96
  rotors and dishes); prefer an animated texture (`uv`) for ambient motion behind grilles or glass.

## Asset specifications

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:battery_bank

**Battery Bank** · Stage 3 → Stage 7B pilot · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Battery Bank — `starhaven:battery_bank` (block) |
| Purpose | Stores 120,000 E (three Batteries) in one block. |
| Process | As the Battery; `charge` 0–4 drives per-cell gauges and the status lamp. |
| Current blockstate | `assets/starhaven/blockstates/battery_bank.json` (properties: charge, facing) |
| Current models | • `assets/starhaven/models/block/machine/battery_bank/body.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_0.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_1.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_2.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_3.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_4.json`<br>• `assets/starhaven/models/block/machine/battery_bank/item.json` |
| Current textures | • `assets/starhaven/textures/block/machine/battery_bank_0.png` |
| Existing rendering ✅ | Stage 7B pilot: generated shaped multipart `body` + `charge_0..4` (machinekit, tint-index render hints), cutout layer. Pilot v2 (branch c9cd1e5, available after integration): new model + `BatteryBankRenderer` (charge pulses on the copper straps) + `flow` sync. Generator: `tools/art/generate_machine_models.py`, `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage3.py`, `tools/art/generate_textures_stage4.py`, `tools/art/shaped_machines.py`. |
| Java | • `com/starhaven/block/BatteryBlock.java`<br>• `com/starhaven/machine/BatteryBlockEntity.java (bank)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block (a full rack; meant to be lined up). |
| Geometry 🛠 | Rack of four tall cells in a graphite square-tube frame with an enamel top ring; per-cell gauge windows on the front; copper bus bar over + terminals, rubber cable loom over − terminals; side covers with vents. Push per the player: deeper rack with visible cell spacing (negative space between cells), a cable tray, a front HMI panel, less 'full cube' — the v2 model on the branch moved this way. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Main: one full box (listed below). v2 branch: 7 boxes following the rack. Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `battery_bank` (MachineShapeData): {0, 0, 0, 16, 16, 16}. |
| Components | • four cells with gauges (hero)<br>• bus bar + cable loom<br>• frame<br>• status lamp<br>• copper straps (v2 pulse path) |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • gauge segments per charge level<br>• status lamp<br>• pulse quads (v2 BER, full-bright) |
| State layers | • `body` — always<br>• `charge_0 .. charge_4` — charge=N<br>• `pulse_1` … `pulse_4` — BER: one small lit block 1×0.5×1 px per cell (phases in the animation table) |
| Animation | level — `charge_gauges`, `charge_pulses` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:battery_bank)) |
| Texture | 16 px/block, 64×64 atlas pages `battery_bank_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `battery_bank/`<br>• `battery_bank/battery_bank.bbmodel`<br>• `battery_bank/battery_bank_0.png`<br>• `battery_bank/battery_bank_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/battery_bank/body.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_0.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_1.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_2.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_3.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_4.json`<br>• `assets/starhaven/models/block/machine/battery_bank/ber_pulse_1.json … ber_pulse_4.json`<br>• `assets/starhaven/textures/block/machine/battery_bank_<n>.png — texture refs starhaven:block/machine/battery_bank_<n>` |
| Limitations | • Path coordinates of the v2 pulse follow the v2 straps; a new model must tell us its strap path (start/end px). |
| Visual direction | Data-centre-clean energy rack: white cells, graphite frame, copper, green gauges. Less cube, more rack. |

#### Animation and visual states of `starhaven:battery_bank`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Battery Bank** — class: `level`. Process: As the Battery; `charge` 0–4 drives per-cell gauges and the status lamp.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charge_gauges` | `charge_0`, `charge_1`, `charge_2`, `charge_3`, `charge_4` | visibility | — | — | step | no | `charge` | — | block state `charge` 0–4 (synced) — today: exists in the game | yes |
| `charge_pulses` | `pulse_1`, `pulse_2`, `pulse_3`, `pulse_4` | translate | — | z | each pulse runs bus z 9.75 → cell z 7 (charging) or back (discharging) at y 13.75, x = 3.25/6.5/9.75/13; 0.9 cycles/s, phase offset 0.27 per cell | yes | flow ≠ 0 | flow = 0 (nothing drawn) | BE `flow` +1/−1/0 (synced on change) — branch c9cd1e5 only — today: available after integration (pilot v2, not in the game yet) | yes |

Manifest entry:

```json
{
 "id": "starhaven:battery_bank",
 "name": "Battery Bank",
 "kind": "block",
 "category": "energy_storage",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Stores 120,000 E (three Batteries) in one block.",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/battery_bank/body.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_0.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_1.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_2.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_3.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_4.json",
   "assets/starhaven/models/block/machine/battery_bank/item.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/battery_bank_0.png"
  ],
  "blockstate": "assets/starhaven/blockstates/battery_bank.json",
  "renderer": "baked_json",
  "renderer_note": "Stage 7B pilot: generated shaped multipart `body` + `charge_0..4` (machinekit, tint-index render hints), cutout layer. Pilot v2 (branch c9cd1e5, available after integration): new model + `BatteryBankRenderer` (charge pulses on the copper straps) + `flow` sync.",
  "generator": "tools/art/generate_machine_models.py, tools/art/generate_odyssey.py, tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4.py, tools/art/shaped_machines.py",
  "java": [
   "com/starhaven/block/BatteryBlock.java",
   "com/starhaven/machine/BatteryBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "battery_bank/battery_bank.bbmodel",
   "battery_bank/battery_bank_0.png",
   "battery_bank/battery_bank_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/battery_bank/body.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_0.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_1.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_2.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_3.json",
   "assets/starhaven/models/block/machine/battery_bank/charge_4.json",
   "assets/starhaven/models/block/machine/battery_bank/ber_pulse.json",
   "assets/starhaven/textures/block/machine/battery_bank_<n>.png — texture refs starhaven:block/machine/battery_bank_<n>"
  ],
  "folder": "battery_bank/"
 },
 "size": {
  "blocks": [
   1,
   1,
   1
  ],
  "pixels": [
   16,
   16,
   16
  ],
  "footprint_note": "Single block (a full rack; meant to be lined up)."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only.",
 "collision": "Main: one full box (listed below). v2 branch: 7 boxes following the rack. Deliver new boxes. Current boxes: battery_bank: {0, 0, 0, 16, 16, 16}",
 "selection": "same boxes as collision",
 "components": [
  "four cells with gauges (hero)",
  "bus bar + cable loom",
  "frame",
  "status lamp",
  "copper straps (v2 pulse path)"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)"
 ],
 "transparent": [
  "none"
 ],
 "emissive": [
  "gauge segments per charge level",
  "status lamp",
  "pulse quads (v2 BER, full-bright)"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "level"
  ],
  "states": [
   {
    "name": "charge_gauges",
    "groups": [
     "charge_0",
     "charge_1",
     "charge_2",
     "charge_3",
     "charge_4"
    ],
    "pivot": null,
    "type": "visibility",
    "duration_ticks": null,
    "speed": "step",
    "loop": false,
    "on": "`charge`",
    "off": "—",
    "source": "block state `charge` 0–4 (synced)",
    "implementation": "exists in the game",
    "synced": "yes"
   },
   {
    "name": "charge_pulses",
    "groups": [
     "pulse_1",
     "pulse_2",
     "pulse_3",
     "pulse_4"
    ],
    "pivot": null,
    "axis": "z",
    "type": "translate",
    "duration_ticks": null,
    "speed": "each pulse runs bus z 9.75 → cell z 7 (charging) or back (discharging) at y 13.75, x = 3.25/6.5/9.75/13; 0.9 cycles/s, phase offset 0.27 per cell",
    "loop": true,
    "on": "flow ≠ 0",
    "off": "flow = 0 (nothing drawn)",
    "source": "BE `flow` +1/−1/0 (synced on change) — branch c9cd1e5 only",
    "implementation": "available after integration (pilot v2, not in the game yet)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Path coordinates of the v2 pulse follow the v2 straps; a new model must tell us its strap path (start/end px)."
 ],
 "direction": "Data-centre-clean energy rack: white cells, graphite frame, copper, green gauges. Less cube, more rack.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:battery_bank",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:battery_bank"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:oxygen_generator

**Oxygen Generator** · Stage 4 → Stage 7B pilot · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Oxygen Generator — `starhaven:oxygen_generator` (block) |
| Purpose | Splits water into oxygen with electricity (on Earth it compresses open air instead) into its 1,000 O₂ buffer and on over the oxygen network. |
| Process | Water from a canister/bucket/ice in slot 0 or from a touching Water Extractor; output to the buffer, the network, and a portable tank in slot 1. Status RUNNING/NO_WATER/NO_POWER/FULL/DISABLED; `lit` = RUNNING; `water` 0–3 and `oxygen` 0–3 block states show water in the cell and the buffer. |
| Current blockstate | `assets/starhaven/blockstates/oxygen_generator.json` (properties: facing, lit, oxygen, water) |
| Current models | • `assets/starhaven/models/block/machine/oxygen_generator/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/item.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_2.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_2_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_3.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_3_lit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/electrolysis_bubbles.png`<br>• `assets/starhaven/textures/block/machine/oxygen_generator_0.png`<br>• `assets/starhaven/textures/block/machine/oxygen_generator_1.png` |
| Existing rendering ✅ | Stage 7B pilot: generated shaped multipart (`body`, `lit`/`unlit`, `water_1..3` and `water_1..3_lit` with the animated `electrolysis_bubbles` texture, `oxygen_0..3_lit/unlit` display bars), tint-index hints, cutout. Pilot v2 (branch c9cd1e5, available after integration): new model, `OxygenGeneratorRenderer` (compressor fan + gas bubbles in a sight tube). Generator: `tools/art/generate_machine_models.py`, `tools/art/generate_odyssey.py`, `tools/art/generate_textures.py`, `tools/art/generate_textures_stage4.py`, `tools/art/shaped_machines.py`. |
| Java | • `com/starhaven/block/OxygenGeneratorBlock.java`<br>• `com/starhaven/machine/OxygenGeneratorBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Pilot: graphite plinth; glass electrolysis cell (hero, front-left, 6×10×6 with tie rods and two electrodes, water level inside); control cabinet front-right with dial, switch and O₂ buffer display; enamel cabinet at the back; water inlet on the left; O₂ outlet with handwheel on top. Push: less cabinet, more apparatus — the cell as a tall glass cylinder (octagon), a separate gas receiver tank, a visible compressor fan behind a guard (v2), colour-coded water (water-blue) and O₂ (blue) pipework that clearly runs cell → receiver → outlet. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Main: 2 boxes (listed). v2 branch: 7 boxes. Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `oxygen_generator` (MachineShapeData): {1, 0, 1, 15, 14, 15}, {9, 14, 8, 13, 16, 12}. |
| Components | • glass electrolysis cell with water level and bubbles (hero)<br>• gas receiver + O₂ outlet valve<br>• compressor fan (v2)<br>• control panel: dial, switch, 3-bar O₂ display<br>• water inlet<br>• power gland |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• items: slot 0 water (canister, bucket, ice crystals, ice) and slot 1 portable tank — both through every face; a touching Water Extractor feeds water directly (any side) |
| Transparent | • electrolysis cell glass (tint 8)<br>• water (tint 8) |
| Emissive | • O₂ bars + lamps (lit layers)<br>• electrolysis bubbles are translucent, not emissive |
| State layers | • `body` — always<br>• `lit / unlit` — lit<br>• `water_1..3` — water=N, lit=false<br>• `water_1..3_lit` — water=N, lit=true (bubbles)<br>• `oxygen_0..3_lit / _unlit` — oxygen=N × lit<br>• `fan` — BER v2<br>• `gas_1` … `gas_3` — BER: one bubble each, ⅓ cycle apart |
| Animation | processing, level — `electrolysis_bubbles`, `water_level`, `o2_buffer_bars`, `compressor_fan`, `gas_bubbles_in_sight_tube` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:oxygen_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `oxygen_generator/`<br>• `oxygen_generator/oxygen_generator.bbmodel`<br>• `oxygen_generator/oxygen_generator_0.png`<br>• `oxygen_generator/oxygen_generator_electrolysis_bubbles.png`<br>• `oxygen_generator/oxygen_generator_electrolysis_bubbles.png.mcmeta`<br>• `oxygen_generator/oxygen_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_generator/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_2.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_3.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1..3_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_0..3_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/ber_fan.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/ber_gas_1.json … ber_gas_3.json`<br>• `assets/starhaven/textures/block/machine/oxygen_generator_<n>.png — texture refs starhaven:block/machine/oxygen_generator_<n>` |
| Limitations | • A new model must give us the fan pivot and the sight-tube path if they move. |
| Visual direction | Life-support apparatus you trust with your life: glass, water-blue and O₂-blue colour coding, visible bubbling. |

#### Animation and visual states of `starhaven:oxygen_generator`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Oxygen Generator** — class: `processing`, `level`. Process: Water from a canister/bucket/ice in slot 0 or from a touching Water Extractor; output to the buffer, the network, and a portable tank in slot 1. Status RUNNING/NO_WATER/NO_POWER/FULL/DISABLED; `lit` = RUNNING; `water` 0–3 and `oxygen` 0–3 block states show water in the cell and the buffer.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `electrolysis_bubbles` | `water_1_lit`, `water_2_lit`, `water_3_lit` — the animated strip goes on the water faces of the lit level parts | uv | — | — | bubble columns rise 1 px/frame | yes | lit=true and water ≥ 1 | lit=false: still water | `lit`, `water` (synced) — today: exists in the game | yes |
| `water_level` | `water_1`, `water_2`, `water_3`, `water_1_lit`, `water_2_lit`, `water_3_lit` — `water_N` while stopped, its twin `water_N_lit` (bubbling strip) while running | visibility | — | — | step | no | `water` 0–3 | — | block state (synced) — today: exists in the game | yes |
| `o2_buffer_bars` (O₂ buffer bars) | `oxygen_0_lit`, `oxygen_0_unlit`, `oxygen_1_lit`, `oxygen_1_unlit`, `oxygen_2_lit`, `oxygen_2_unlit`, `oxygen_3_lit`, `oxygen_3_unlit` — one bar part per level, lit while running and unlit otherwise | visibility | — | — | step | no | `oxygen` 0–3 | — | block state (synced) — today: exists in the game | yes |
| `compressor_fan` | `fan` | rotate | 12.5, 5.5, 2.5 | z | target 24 °/tick when lit; ease 0.05/tick up, 0.025/tick coast | yes | lit=true | lit=false; spin-up ≈ 1 s, coast ≈ 2 s | `lit` (synced) — today: available after integration (pilot v2, not in the game yet) | yes |
| `gas_bubbles_in_sight_tube` | `gas_1`, `gas_2`, `gas_3` | translate | — | x | x 6 → 8.5 at y 13.75 ± 0.2 (sine), z 12.75; 1.4 cycles/s, 3 bubbles 1/3 apart | yes | lit=true | not drawn | `lit` — today: available after integration (pilot v2, not in the game yet) | yes |

Manifest entry:

```json
{
 "id": "starhaven:oxygen_generator",
 "name": "Oxygen Generator",
 "kind": "block",
 "category": "oxygen_life_support",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Splits water into oxygen with electricity (on Earth it compresses open air instead) into its 1,000 O₂ buffer and on over the oxygen network.",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/oxygen_generator/body.json",
   "assets/starhaven/models/block/machine/oxygen_generator/item.json",
   "assets/starhaven/models/block/machine/oxygen_generator/lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_1.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_1_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_2.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_2_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_3.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_3_lit.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/electrolysis_bubbles.png",
   "assets/starhaven/textures/block/machine/oxygen_generator_0.png",
   "assets/starhaven/textures/block/machine/oxygen_generator_1.png"
  ],
  "blockstate": "assets/starhaven/blockstates/oxygen_generator.json",
  "renderer": "baked_json",
  "renderer_note": "Stage 7B pilot: generated shaped multipart (`body`, `lit`/`unlit`, `water_1..3` and `water_1..3_lit` with the animated `electrolysis_bubbles` texture, `oxygen_0..3_lit/unlit` display bars), tint-index hints, cutout. Pilot v2 (branch c9cd1e5, available after integration): new model, `OxygenGeneratorRenderer` (compressor fan + gas bubbles in a sight tube).",
  "generator": "tools/art/generate_machine_models.py, tools/art/generate_odyssey.py, tools/art/generate_textures.py, tools/art/generate_textures_stage4.py, tools/art/shaped_machines.py",
  "java": [
   "com/starhaven/block/OxygenGeneratorBlock.java",
   "com/starhaven/machine/OxygenGeneratorBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "oxygen_generator/oxygen_generator.bbmodel",
   "oxygen_generator/oxygen_generator_0.png",
   "oxygen_generator/oxygen_generator_electrolysis_bubbles.png",
   "oxygen_generator/oxygen_generator_electrolysis_bubbles.png.mcmeta",
   "oxygen_generator/oxygen_generator_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/oxygen_generator/body.json",
   "assets/starhaven/models/block/machine/oxygen_generator/lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_1.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_2.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_3.json",
   "assets/starhaven/models/block/machine/oxygen_generator/water_1..3_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/oxygen_0..3_lit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/_unlit.json",
   "assets/starhaven/models/block/machine/oxygen_generator/ber_fan.json",
   "assets/starhaven/models/block/machine/oxygen_generator/ber_gas.json",
   "assets/starhaven/textures/block/machine/oxygen_generator_<n>.png — texture refs starhaven:block/machine/oxygen_generator_<n>"
  ],
  "folder": "oxygen_generator/"
 },
 "size": {
  "blocks": [
   1,
   1,
   1
  ],
  "pixels": [
   16,
   16,
   16
  ],
  "footprint_note": "Single block."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only.",
 "collision": "Main: 2 boxes (listed). v2 branch: 7 boxes. Deliver new boxes. Current boxes: oxygen_generator: {1, 0, 1, 15, 14, 15}, {9, 14, 8, 13, 16, 12}",
 "selection": "same boxes as collision",
 "components": [
  "glass electrolysis cell with water level and bubbles (hero)",
  "gas receiver + O₂ outlet valve",
  "compressor fan (v2)",
  "control panel: dial, switch, 3-bar O₂ display",
  "water inlet",
  "power gland"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)",
  "oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom",
  "items: slot 0 water (canister, bucket, ice crystals, ice) and slot 1 portable tank — both through every face; a touching Water Extractor feeds water directly (any side)"
 ],
 "transparent": [
  "electrolysis cell glass (tint 8)",
  "water (tint 8)"
 ],
 "emissive": [
  "O₂ bars + lamps (lit layers)",
  "electrolysis bubbles are translucent, not emissive"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "processing",
   "level"
  ],
  "states": [
   {
    "name": "electrolysis_bubbles",
    "groups": [
     "water_1_lit",
     "water_2_lit",
     "water_3_lit"
    ],
    "pivot": null,
    "type": "uv",
    "type_note": "uv (animated texture `electrolysis_bubbles`, 16 frames)",
    "duration_ticks": null,
    "speed": "bubble columns rise 1 px/frame",
    "loop": true,
    "on": "lit=true and water ≥ 1",
    "off": "lit=false: still water",
    "source": "`lit`, `water` (synced)",
    "implementation": "exists in the game",
    "group_note": "the animated strip goes on the water faces of the lit level parts",
    "synced": "yes"
   },
   {
    "name": "water_level",
    "groups": [
     "water_1",
     "water_2",
     "water_3",
     "water_1_lit",
     "water_2_lit",
     "water_3_lit"
    ],
    "pivot": null,
    "type": "visibility",
    "duration_ticks": null,
    "speed": "step",
    "loop": false,
    "on": "`water` 0–3",
    "off": "—",
    "source": "block state (synced)",
    "implementation": "exists in the game",
    "group_note": "`water_N` while stopped, its twin `water_N_lit` (bubbling strip) while running",
    "synced": "yes"
   },
   {
    "name": "o2_buffer_bars",
    "groups": [
     "oxygen_0_lit",
     "oxygen_0_unlit",
     "oxygen_1_lit",
     "oxygen_1_unlit",
     "oxygen_2_lit",
     "oxygen_2_unlit",
     "oxygen_3_lit",
     "oxygen_3_unlit"
    ],
    "pivot": null,
    "type": "visibility",
    "duration_ticks": null,
    "speed": "step",
    "loop": false,
    "on": "`oxygen` 0–3",
    "off": "—",
    "source": "block state (synced)",
    "implementation": "exists in the game",
    "label": "O₂ buffer bars",
    "group_note": "one bar part per level, lit while running and unlit otherwise",
    "synced": "yes"
   },
   {
    "name": "compressor_fan",
    "groups": [
     "fan"
    ],
    "pivot": [
     12.5,
     5.5,
     2.5
    ],
    "pivot_note": "(12.5, 5.5, 2.5)",
    "axis": "z",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "target 24 °/tick when lit; ease 0.05/tick up, 0.025/tick coast",
    "transition": "spin-up ≈ 1 s, coast ≈ 2 s",
    "loop": true,
    "on": "lit=true",
    "off": "lit=false",
    "source": "`lit` (synced)",
    "implementation": "available after integration (pilot v2, not in the game yet)",
    "synced": "yes"
   },
   {
    "name": "gas_bubbles_in_sight_tube",
    "groups": [
     "gas_1",
     "gas_2",
     "gas_3"
    ],
    "pivot": null,
    "axis": "x",
    "type": "translate",
    "duration_ticks": null,
    "speed": "x 6 → 8.5 at y 13.75 ± 0.2 (sine), z 12.75; 1.4 cycles/s, 3 bubbles 1/3 apart",
    "loop": true,
    "on": "lit=true",
    "off": "not drawn",
    "source": "`lit`",
    "implementation": "available after integration (pilot v2, not in the game yet)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "A new model must give us the fan pivot and the sight-tube path if they move."
 ],
 "direction": "Life-support apparatus you trust with your life: glass, water-blue and O₂-blue colour coding, visible bubbling.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:oxygen_generator",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:oxygen_generator"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:fusion_reactor

**Fusion Reactor** · Stage 6I → Stage 7B pilot (style reference) · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fusion Reactor — `starhaven:fusion_reactor` (block_multiblock) |
| Purpose | The power plant for big habitats, stations and shipyards: fuses fuel pellets, needs coolant, follows the grid's load up to 800 E/t; never explodes. |
| Process | Each tick makes what the grid used last tick + battery room − other generators, ≤ 800 E/t, burning Fusion Fuel / Cryo Fusion Pellets from slot 0; needs ≥ 2 of the 6 sides of the 2×2×2 footprint touching water or `#starhaven:fusion_coolant`. Status off/no_coolant/no_fuel/standby/running; `lit` = running; `load` 1–8 synced. |
| Current blockstate | `assets/starhaven/blockstates/fusion_reactor.json` (properties: assembled, facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/fusion_reactor/body_c0.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/compact_body.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/compact_lit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/compact_unlit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/item.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/lit_c0.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/unlit_c0.json` |
| Current textures | • `assets/starhaven/textures/block/machine/fusion_plasma.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_0.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_1.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_2.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_3.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_4.png` |
| Existing rendering ✅ | Stage 7B pilot: generated shaped multipart, `body_c0..c7` (one per cell; c1–c7 on `fusion_reactor_part`), `lit_c0`/`unlit_c0` (plasma column vs dark electrode, owned by the controller), compact form ×0.5 for old 1-block reactors; animated textures `fusion_plasma`, `fusion_plasma_sheath`. BER `FusionCoreRenderer`: the plasma sheath `ber_core` drawn additive (`RenderType.eyes`), pulsing with load, view distance 48. Pilot v2 (branch c9cd1e5, available after integration): two counter-rotating confinement rings `ber_ring` + `ber_ring_lamps`. Generator: `tools/art/generate_machine_models.py`, `tools/art/generate_textures_stage6_infra.py`, `tools/art/shaped_machines.py`. |
| Java | • `com/starhaven/block/MultiblockMachineBlock.java`<br>• `com/starhaven/block/MachinePartBlock.java`<br>• `com/starhaven/block/MachineForms.java (FUSION)`<br>• `com/starhaven/infra/FusionReactor.java`<br>• `com/starhaven/infra/InfraBlocks.java`<br>• `com/starhaven/client/machine/FusionCoreRenderer.java` |
| Size | 2×2×2 block(s); envelope 32×32×32 px (x×y×z) |
| Footprint | 2×2×2. Cell index i = x + 2·z + 4·y with x = right (model +x/east when facing north), z = back (model +z/south), y = up. Cell 0 = controller `fusion_reactor` at model x 0..16, y 0..16, z 0..16 (front-left-bottom seen from the front); cells 1–7 = `fusion_reactor_part` part=1..7. Model the whole machine in one frame 0..32 px; we slice it per cell. The core column stands on the corner shared by the four lower cells (model x/z 16). |
| Geometry 🛠 | Keep what the player liked — exposed torus of segmented magnets (copper windings), visible glowing core column, structural crown frame with hazard faces, corner coolant risers with water bands, control desk front-left, fuel intake front-right — and push it: more depth in the torus (inner and outer rings, cryostat jacket ribs), real coolant manifolds that end in visible flanges on the outer faces (where water/ice touches), cable trays from the desk to the magnets, a maintenance walkway grating, the two v2 confinement rings around the column (y 16.5 and 23). |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The whole 2×2×2 turns about the controller; the desk is on the front face. |
| Collision / selection | Per-cell boxes `fusion_reactor/0..7` and `fusion_reactor/compact` (main, listed below; v2 on the branch adds corner posts). Deliver a `collision` group for the whole machine in whole-machine px (TECHNICAL_STANDARDS §11); we cut it per cell. Current boxes (px, north-facing): `fusion_reactor/0` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {10, 13, 10, 16, 16, 16}, {2, 13, 2, 5, 16, 5}; `fusion_reactor/1` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {0, 13, 10, 6, 16, 16}, {11, 13, 2, 14, 16, 5}; `fusion_reactor/2` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {10, 13, 0, 16, 16, 6}, {2, 13, 11, 5, 16, 14}; `fusion_reactor/3` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {0, 13, 0, 6, 16, 6}, {11, 13, 11, 14, 16, 14}; `fusion_reactor/4` (MachineShapeData): {10, 0, 10, 16, 14, 16}, {2, 0, 2, 5, 15, 5}, {2, 12, 2, 16, 15, 16}; `fusion_reactor/5` (MachineShapeData): {0, 0, 10, 6, 14, 16}, {11, 0, 2, 14, 15, 5}, {0, 12, 2, 14, 15, 16}; `fusion_reactor/6` (MachineShapeData): {10, 0, 0, 16, 14, 6}, {2, 0, 11, 5, 15, 14}, {2, 12, 0, 16, 15, 14}; `fusion_reactor/7` (MachineShapeData): {0, 0, 0, 6, 14, 6}, {11, 0, 11, 14, 15, 14}, {0, 12, 0, 14, 15, 14}; `fusion_reactor/compact` (MachineShapeData): {0, 0, 0, 16, 6.5, 16}, {5, 6.5, 5, 11, 15, 11}, {1, 6.5, 1, 2.5, 15.5, 2.5}, {13.5, 6.5, 1, 15, 15.5, 2.5}, {1, 6.5, 13.5, 2.5, 15.5, 15}, {13.5, 6.5, 13.5, 15, 15.5, 15}, {1, 14, 1, 15, 15.5, 15}. |
| Components | • plasma core column in glass (hero, BER sheath)<br>• segmented magnet torus<br>• confinement rings (v2)<br>• coolant risers + manifolds<br>• crown frame with hazard faces<br>• control desk with display + lamps<br>• fuel intake hopper |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts<br>• fuel: slot 0 (Fusion Fuel Pellet / Cryo Fusion Pellet) through any face of any cell (part cells pass hopper input to the controller); also loaded from the panel<br>• coolant: water or `#starhaven:fusion_coolant` (ice, packed/blue ice, snow, every Starhaven ice) touching ≥ 2 of the 6 sides — show coolant inlets/flanges on the outer faces |
| Transparent | • containment glass (tint 8)<br>• plasma sheath (tint 10, BER additive) |
| Emissive | • plasma column (lit layer, animated `fusion_plasma`)<br>• desk display + lamps (lit/unlit)<br>• ring lamps (v2, only while lit)<br>• crown amber lamp |
| State layers | • `body (whole machine; we slice into body_c0..c7)` — always<br>• `lit` — lit=true: plasma column<br>• `unlit` — lit=false: dark electrode<br>• `core` — BER plasma sheath<br>• `ring_lower / ring_upper` — BER confinement rings (+ _lamps) |
| Animation | powered, processing — `plasma_pulse`, `confinement_rings`, `plasma_swirl` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fusion_reactor)) |
| Texture | 16 px/block, 64×64 atlas pages `fusion_reactor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `fusion_reactor/`<br>• `fusion_reactor/fusion_reactor.bbmodel`<br>• `fusion_reactor/fusion_reactor_0.png`<br>• `fusion_reactor/fusion_reactor_plasma_swirl.png`<br>• `fusion_reactor/fusion_reactor_plasma_swirl.png.mcmeta`<br>• `fusion_reactor/fusion_reactor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fusion_reactor/body.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/lit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/unlit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_core.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_ring_lower.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_ring_upper.json`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_<n>.png — texture refs starhaven:block/machine/fusion_reactor_<n>` |
| Limitations | • Elements within −16…32 px (the whole machine spans 0…32 — fine).<br>• Compact form = whole model ×0.5 (we generate it).<br>• Coolant must be able to touch: do not draw solid skirts beyond the block faces. |
| Visual direction | **Style reference** for every machine (player: "the strongest example — exposed components, structural frame, visible core"). Make it the flagship: denser engineering, same clarity. |

#### Animation and visual states of `starhaven:fusion_reactor`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Fusion Reactor** — class: `powered`, `processing`. Process: Each tick makes what the grid used last tick + battery room − other generators, ≤ 800 E/t, burning Fusion Fuel / Cryo Fusion Pellets from slot 0; needs ≥ 2 of the 6 sides of the 2×2×2 footprint touching water or `#starhaven:fusion_coolant`. Status off/no_coolant/no_fuel/standby/running; `lit` = running; `load` 1–8 synced.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `plasma_pulse` | `core` | emissive | — | — | k = 0.16 + 0.03·load + 0.2·pulse, pulse = 0.5 + 0.5·sin(t·(0.12 + 0.035·load)), t in ticks (≈ 1.9–3.2 s period) | yes | lit=true (running) | lit=false: not drawn; the column shows the dark electrode | block state `lit` + BE `load` 0–8 (synced via update tag on change) — today: exists in the game (`FusionCoreRenderer`) | yes |
| `confinement_rings` | `ring_lower`, `ring_upper` | rotate | [16, 16.5, 16], [16, 23, 16] whole-machine px; ring lamps are part of each ring group | y | target 1.2 + 0.45·load °/tick when lit, 0 when off; ease 0.03/tick up, 0.012/tick coast | yes | lit=true | lit=false (coast to stop; lamps off); spin-up ≈ 2 s, coast ≈ 5 s | `lit` + `load` (synced) — today: available after integration (pilot v2, not in the game yet) | yes |
| `plasma_swirl` | `lit` — the plasma column faces of the lit part | uv | — | — | existing strip | yes | lit=true | — | `lit` — today: exists in the game | yes |

Manifest entry:

```json
{
 "id": "starhaven:fusion_reactor",
 "name": "Fusion Reactor",
 "kind": "block_multiblock",
 "category": "power_generation",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "The power plant for big habitats, stations and shipyards: fuses fuel pellets, needs coolant, follows the grid's load up to 800 E/t; never explodes.",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/fusion_reactor/body_c0.json",
   "assets/starhaven/models/block/machine/fusion_reactor/compact_body.json",
   "assets/starhaven/models/block/machine/fusion_reactor/compact_lit.json",
   "assets/starhaven/models/block/machine/fusion_reactor/compact_unlit.json",
   "assets/starhaven/models/block/machine/fusion_reactor/item.json",
   "assets/starhaven/models/block/machine/fusion_reactor/lit_c0.json",
   "assets/starhaven/models/block/machine/fusion_reactor/unlit_c0.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/fusion_plasma.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_0.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_1.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_2.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_3.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_4.png"
  ],
  "blockstate": "assets/starhaven/blockstates/fusion_reactor.json",
  "renderer": "baked_json+BER",
  "renderer_note": "Stage 7B pilot: generated shaped multipart, `body_c0..c7` (one per cell; c1–c7 on `fusion_reactor_part`), `lit_c0`/`unlit_c0` (plasma column vs dark electrode, owned by the controller), compact form ×0.5 for old 1-block reactors; animated textures `fusion_plasma`, `fusion_plasma_sheath`. BER `FusionCoreRenderer`: the plasma sheath `ber_core` drawn additive (`RenderType.eyes`), pulsing with load, view distance 48. Pilot v2 (branch c9cd1e5, available after integration): two counter-rotating confinement rings `ber_ring` + `ber_ring_lamps`.",
  "generator": "tools/art/generate_machine_models.py, tools/art/generate_textures_stage6_infra.py, tools/art/shaped_machines.py",
  "java": [
   "com/starhaven/block/MultiblockMachineBlock.java",
   "com/starhaven/block/MachinePartBlock.java",
   "com/starhaven/block/MachineForms.java",
   "com/starhaven/infra/FusionReactor.java",
   "com/starhaven/infra/InfraBlocks.java",
   "com/starhaven/client/machine/FusionCoreRenderer.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "fusion_reactor/fusion_reactor.bbmodel",
   "fusion_reactor/fusion_reactor_0.png",
   "fusion_reactor/fusion_reactor_plasma_swirl.png",
   "fusion_reactor/fusion_reactor_plasma_swirl.png.mcmeta",
   "fusion_reactor/fusion_reactor_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/fusion_reactor/body.json",
   "assets/starhaven/models/block/machine/fusion_reactor/lit.json",
   "assets/starhaven/models/block/machine/fusion_reactor/unlit.json",
   "assets/starhaven/models/block/machine/fusion_reactor/ber_core.json",
   "assets/starhaven/models/block/machine/fusion_reactor/ber_ring_lower.json",
   "assets/starhaven/models/block/machine/fusion_reactor/ber_ring_upper.json",
   "assets/starhaven/textures/block/machine/fusion_reactor_<n>.png — texture refs starhaven:block/machine/fusion_reactor_<n>"
  ],
  "folder": "fusion_reactor/"
 },
 "size": {
  "blocks": [
   2,
   2,
   2
  ],
  "pixels": [
   32,
   32,
   32
  ],
  "footprint_note": "2×2×2. Cell index i = x + 2·z + 4·y with x = right (model +x/east when facing north), z = back (model +z/south), y = up. Cell 0 = controller `fusion_reactor` at model x 0..16, y 0..16, z 0..16 (front-left-bottom seen from the front); cells 1–7 = `fusion_reactor_part` part=1..7. Model the whole machine in one frame 0..32 px; we slice it per cell. The core column stands on the corner shared by the four lower cells (model x/z 16)."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The whole 2×2×2 turns about the controller; the desk is on the front face.",
 "collision": "Per-cell boxes `fusion_reactor/0..7` and `fusion_reactor/compact` (main, listed below; v2 on the branch adds corner posts). Deliver new per-cell boxes (cell-local px). Current boxes: fusion_reactor/0: {0, 0, 0, 16, 13, 16}, {10, 13, 10, 16, 16, 16}, {2, 13, 2, 5, 16, 5}; fusion_reactor/1: {0, 0, 0, 16, 13, 16}, {0, 13, 10, 6, 16, 16}, {11, 13, 2, 14, 16, 5}; fusion_reactor/2: {0, 0, 0, 16, 13, 16}, {10, 13, 0, 16, 16, 6}, {2, 13, 11, 5, 16, 14}; fusion_reactor/3: {0, 0, 0, 16, 13, 16}, {0, 13, 0, 6, 16, 6}, {11, 13, 11, 14, 16, 14}; fusion_reactor/4: {10, 0, 10, 16, 14, 16}, {2, 0, 2, 5, 15, 5}, {2, 12, 2, 16, 15, 16}; fusion_reactor/5: {0, 0, 10, 6, 14, 16}, {11, 0, 2, 14, 15, 5}, {0, 12, 2, 14, 15, 16}; fusion_reactor/6: {10, 0, 0, 16, 14, 6}, {2, 0, 11, 5, 15, 14}, {2, 12, 0, 16, 15, 14}; fusion_reactor/7: {0, 0, 0, 6, 14, 6}, {11, 0, 11, 14, 15, 14}, {0, 12, 0, 14, 15, 14}; fusion_reactor/compact: {0, 0, 0, 16, 6.5, 16}, {5, 6.5, 5, 11, 15, 11}, {1, 6.5, 1, 2.5, 15.5, 2.5}, {13.5, 6.5, 1, 15, 15.5, 2.5}, {1, 6.5, 13.5, 2.5, 15.5, 15}, {13.5, 6.5, 13.5, 15, 15.5, 15}, {1, 14, 1, 15, 15.5, 15}",
 "selection": "same boxes as collision",
 "components": [
  "plasma core column in glass (hero, BER sheath)",
  "segmented magnet torus",
  "confinement rings (v2)",
  "coolant risers + manifolds",
  "crown frame with hazard faces",
  "control desk with display + lamps",
  "fuel intake hopper"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts",
  "fuel: slot 0 (Fusion Fuel Pellet / Cryo Fusion Pellet) through any face of any cell (part cells pass hopper input to the controller); also loaded from the panel",
  "coolant: water or `#starhaven:fusion_coolant` (ice, packed/blue ice, snow, every Starhaven ice) touching ≥ 2 of the 6 sides — show coolant inlets/flanges on the outer faces"
 ],
 "transparent": [
  "containment glass (tint 8)",
  "plasma sheath (tint 10, BER additive)"
 ],
 "emissive": [
  "plasma column (lit layer, animated `fusion_plasma`)",
  "desk display + lamps (lit/unlit)",
  "ring lamps (v2, only while lit)",
  "crown amber lamp"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "powered",
   "processing"
  ],
  "states": [
   {
    "name": "plasma_pulse",
    "groups": [
     "core"
    ],
    "pivot": null,
    "type": "emissive",
    "type_note": "emissive brightness (additive)",
    "duration_ticks": null,
    "speed": "k = 0.16 + 0.03·load + 0.2·pulse, pulse = 0.5 + 0.5·sin(t·(0.12 + 0.035·load)), t in ticks (≈ 1.9–3.2 s period)",
    "loop": true,
    "on": "lit=true (running)",
    "off": "lit=false: not drawn; the column shows the dark electrode",
    "source": "block state `lit` + BE `load` 0–8 (synced via update tag on change)",
    "implementation": "exists in the game (`FusionCoreRenderer`)",
    "synced": "yes"
   },
   {
    "name": "confinement_rings",
    "groups": [
     "ring_lower",
     "ring_upper"
    ],
    "pivot": [
     [
      16,
      16.5,
      16
     ],
     [
      16,
      23,
      16
     ]
    ],
    "pivot_note": "whole-machine px; ring lamps are part of each ring group",
    "axis": "y",
    "type": "rotate",
    "type_note": "rotate (upper ring −1.35× the lower: counter-rotating)",
    "duration_ticks": null,
    "speed": "target 1.2 + 0.45·load °/tick when lit, 0 when off; ease 0.03/tick up, 0.012/tick coast",
    "transition": "spin-up ≈ 2 s, coast ≈ 5 s",
    "loop": true,
    "on": "lit=true",
    "off": "lit=false (coast to stop; lamps off)",
    "source": "`lit` + `load` (synced)",
    "implementation": "available after integration (pilot v2, not in the game yet)",
    "synced": "yes"
   },
   {
    "name": "plasma_swirl",
    "groups": [
     "lit"
    ],
    "pivot": null,
    "type": "uv",
    "type_note": "uv (animated texture `fusion_plasma`)",
    "duration_ticks": null,
    "speed": "existing strip",
    "loop": true,
    "on": "lit=true",
    "off": "—",
    "source": "`lit`",
    "implementation": "exists in the game",
    "group_note": "the plasma column faces of the lit part",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Elements within −16…32 px (the whole machine spans 0…32 — fine).",
  "Compact form = whole model ×0.5 (we generate it).",
  "Coolant must be able to touch: do not draw solid skirts beyond the block faces."
 ],
 "direction": "**Style reference** for every machine (player: \"the strongest example — exposed components, structural frame, visible core\"). Make it the flagship: denser engineering, same clarity.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:fusion_reactor",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:fusion_reactor"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:fusion_reactor_part

**Fusion Reactor (part cells)** · Stage 7B · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fusion Reactor (part cells) — `starhaven:fusion_reactor_part` (block_multiblock) |
| Purpose | The seven non-controller cells of an assembled Fusion Reactor (no item, no data; conduct power; pass clicks and hopper input on). |
| Process | Placed/removed by the controller; `part` 1..7 = cell index, `facing` = controller's. |
| Current blockstate | `assets/starhaven/blockstates/fusion_reactor_part.json` (properties: facing, part) |
| Current models | • `assets/starhaven/models/block/machine/fusion_reactor/body_c1.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c2.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c3.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c4.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c5.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c6.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/body_c7.json` |
| Current textures | • `assets/starhaven/textures/block/machine/fusion_reactor_0.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_1.png`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_2.png` |
| Existing rendering ✅ | multipart `blockstates/fusion_reactor_part.json`: `body_c1..c7` per facing. Hand-made / generated JSON, no dedicated art script found. |
| Java | • `com/starhaven/block/MachinePartBlock.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Cells 1–7 of the 2×2×2 (cell i = x + 2z + 4y). |
| Geometry 🛠 | **Do not model separately** — delivered with `starhaven:fusion_reactor` (we slice). |
| Orientation | `facing` + `part` (1..7). |
| Collision / selection | Per-cell boxes `fusion_reactor/1..7` (listed with the reactor). |
| Components | • slices of the reactor |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (each part conducts)<br>• hopper input passes to the controller |
| Transparent | • as fusion_reactor |
| Emissive | • as fusion_reactor |
| State layers | • `body_c1..c7` — sliced |
| Animation | static (no moving or changing parts) |
| Texture | shares the texture pages of `starhaven:fusion_reactor` (`fusion_reactor_<n>.png`) |
| Deliver | delivered with `starhaven:fusion_reactor` (modelled as one machine; we slice the cells) |
| Final paths (ours) | — |
| Limitations | • No item, no loot. |
| Visual direction | See starhaven:fusion_reactor. |

Manifest entry:

```json
{
 "id": "starhaven:fusion_reactor_part",
 "name": "Fusion Reactor (part cells)",
 "kind": "block_multiblock",
 "category": "power_generation",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "The seven non-controller cells of an assembled Fusion Reactor (no item, no data; conduct power; pass clicks and hopper input on).",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/fusion_reactor/body_c1.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c2.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c3.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c4.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c5.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c6.json",
   "assets/starhaven/models/block/machine/fusion_reactor/body_c7.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/fusion_reactor_0.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_1.png",
   "assets/starhaven/textures/block/machine/fusion_reactor_2.png"
  ],
  "blockstate": "assets/starhaven/blockstates/fusion_reactor_part.json",
  "renderer": "baked_json",
  "renderer_note": "multipart `blockstates/fusion_reactor_part.json`: `body_c1..c7` per facing.",
  "generator": "",
  "java": [
   "com/starhaven/block/MachinePartBlock.java"
  ]
 },
 "deliver": {
  "format": "java_block_model",
  "files": [],
  "final": [],
  "with": "starhaven:fusion_reactor",
  "folder": "fusion_reactor/"
 },
 "size": {
  "blocks": [
   1,
   1,
   1
  ],
  "pixels": [
   16,
   16,
   16
  ],
  "footprint_note": "Cells 1–7 of the 2×2×2 (cell i = x + 2z + 4y)."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` + `part` (1..7).",
 "collision": "Per-cell boxes `fusion_reactor/1..7` (listed with the reactor).",
 "selection": "same boxes as collision",
 "components": [
  "slices of the reactor"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (each part conducts)",
  "hopper input passes to the controller"
 ],
 "transparent": [
  "as fusion_reactor"
 ],
 "emissive": [
  "as fusion_reactor"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "static"
  ],
  "states": []
 },
 "limitations": [
  "No item, no loot."
 ],
 "direction": "See starhaven:fusion_reactor.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:fusion_reactor_part"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:wind_turbine

**Wind Turbine** · Stage 5 → Stage 7B pilot · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Wind Turbine — `starhaven:wind_turbine` (block_multiblock) |
| Purpose | Power from wind under open sky in an atmosphere (Earth, Mars storms, Titan, Venus); output rises with height and gusts. |
| Process | Every 20 ticks computes output from wind; `lit` = output > 0; rotor speed step `spin` 0–15 = round(√output·2) is synced to clients. |
| Current blockstate | `assets/starhaven/blockstates/wind_turbine.json` (properties: assembled, facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/wind_turbine/body_c0.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/compact_body.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/compact_lit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/compact_unlit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/item.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/lit_c0.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/unlit_c0.json` |
| Current textures | • `assets/starhaven/textures/block/machine/wind_turbine_0.png`<br>• `assets/starhaven/textures/block/machine/wind_turbine_1.png` |
| Existing rendering ✅ | Stage 7B pilot: generated shaped multipart (`tools/art/generate_machine_models.py`, materials from `machinekit.py`): `body_c0` + `lit_c0`/`unlit_c0` on the controller, `body_c1`/`body_c2` on `wind_turbine_part`; compact form (`compact_*`, whole model × 1/3) for pre-Stage-7 single-block turbines. Rotor = BER `WindTurbineRenderer` drawing `ber_hub` + 3 × `ber_blade` (cutout, view distance 96). Render hints via tint index (MachineRenderModel). Pilot v2 (branch c9cd1e5, unmerged) reworked all these models and the collision boxes. Generator: `tools/art/generate_machine_models.py`, `tools/art/generate_textures_stage5.py`, `tools/art/shaped_machines.py`. |
| Java | • `com/starhaven/block/MultiblockMachineBlock.java`<br>• `com/starhaven/block/MachinePartBlock.java`<br>• `com/starhaven/block/MachineForms.java (WIND)`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.WIND)`<br>• `com/starhaven/client/machine/WindTurbineRenderer.java` |
| Size | 1×3×1 block(s); envelope 16×48×16 px (x×y×z) |
| Footprint | 1×3×1 tower: cell 0 = controller `wind_turbine` (foundation + inverter cabinet, y 0–16), cell 1 = `wind_turbine_part` part=1 (mast, y 16–32), cell 2 = part=2 (nacelle, y 32–48). Clearance cells that must stay air for the blades: left/right of cells 1 and 2, the three cells above (y 48–64, x −16..32) and the cell in front of the nacelle (z −16..0, y 32–48). Model the whole tower in one frame (x 0..16, y 0..48, z 0..16); we slice it per cell. |
| Geometry 🛠 | Keep the pilot's structure (foundation 16×2×16 + inverter cabinet 12×8×12 with door/screen; tapered mast 6→4 px with ladder on the back; nacelle 6×6×11 on a yaw bearing; tail vane; aviation lamp) but push silhouette: a lattice or tapered tube mast with visible flange joints, a sculpted nacelle with a cooling grille and an exposed gearbox/generator section, a proper spinner nose. Rotor: hub ≤ 7 px Ø and three blades, each ≤ 22 px long from the pivot (tip radius ≤ 23 px), twisted (pitch rotation 22.5° allowed per element). |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. Rotor faces the front (north). No yaw (the nacelle cannot turn). |
| Collision / selection | pilot v1 (main) and v2 (branch) boxes are listed below; deliver a `collision` group for the whole tower in whole-tower px (TECHNICAL_STANDARDS §11); we cut it per cell (cells 0–2) and scale it for the compact form. |
| Components | • rotor (hero, BER)<br>• nacelle with cooling grille + spinner<br>• mast with ladder + flange rings<br>• foundation + inverter cabinet with screen<br>• aviation lamp (always on)<br>• tail vane, anemometer |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts (parts too)<br>• environment: open sky above, an atmosphere |
| Transparent | • none |
| Emissive | • cabinet screen (lit layer)<br>• aviation lamp: always emissive (red) |
| State layers | • `body (whole tower; we slice into body_c0..c2)` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `rotor` — BER: hub and the three blades (120° apart) in one moving group, pivot on the hub axis |
| Animation | environment — `rotor` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:wind_turbine)) |
| Texture | 16 px/block, 64×64 atlas pages `wind_turbine_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `wind_turbine/`<br>• `wind_turbine/wind_turbine.bbmodel`<br>• `wind_turbine/wind_turbine_0.png`<br>• `wind_turbine/wind_turbine_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/wind_turbine/body.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/lit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/unlit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/ber_rotor.json`<br>• `assets/starhaven/textures/block/machine/wind_turbine_<n>.png — texture refs starhaven:block/machine/wind_turbine_<n>` |
| Limitations | • Blade tips must stay inside the clearance cells (radius ≤ 23 px around (8,41)) or they clip into blocks the game allows there.<br>• Model elements must stay within −16…32 px of each cell model after slicing (the whole tower is 0…48 in y; we slice).<br>• Compact form (old saves) is the whole model scaled ×1/3 — keep the rotor separable. |
| Visual direction | The player calls the pilots a good start; push to Create/IE quality: elegant tapered mast, sculpted nacelle, real blade twist, white with orange tips. |

#### Animation and visual states of `starhaven:wind_turbine`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Wind Turbine** — class: `environment`. Process: Every 20 ticks computes output from wind; `lit` = output > 0; rotor speed step `spin` 0–15 = round(√output·2) is synced to clients.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `rotor` | `rotor` — hub and the three blades in one group `rotor`, pivot on the hub axis | rotate | 8, 41, 1 in whole-tower px (nacelle nose); compact: (8, 13.67, 5.67) | z (rotor plane faces north) | target = spin × 1.6 °/tick (spin 0–15 → 0–24 °/tick ≈ 0–1.2 rev/s); renderer eases speed toward target by factor 0.04/tick | yes | spin > 0 | spin = 0 (coasts down); spin-up and coast-down both by the ease (≈1–2 s); still when spin = 0 | BE field `EnvironmentGenerator.spin` (synced via `getUpdateTag`, sent on change) — today: exists in the game (`WindTurbineRenderer`) | yes |

Manifest entry:

```json
{
 "id": "starhaven:wind_turbine",
 "name": "Wind Turbine",
 "kind": "block_multiblock",
 "category": "power_generation",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Power from wind under open sky in an atmosphere (Earth, Mars storms, Titan, Venus); output rises with height and gusts.",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/wind_turbine/body_c0.json",
   "assets/starhaven/models/block/machine/wind_turbine/compact_body.json",
   "assets/starhaven/models/block/machine/wind_turbine/compact_lit.json",
   "assets/starhaven/models/block/machine/wind_turbine/compact_unlit.json",
   "assets/starhaven/models/block/machine/wind_turbine/item.json",
   "assets/starhaven/models/block/machine/wind_turbine/lit_c0.json",
   "assets/starhaven/models/block/machine/wind_turbine/unlit_c0.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/wind_turbine_0.png",
   "assets/starhaven/textures/block/machine/wind_turbine_1.png"
  ],
  "blockstate": "assets/starhaven/blockstates/wind_turbine.json",
  "renderer": "baked_json+BER",
  "renderer_note": "Stage 7B pilot: generated shaped multipart (`tools/art/generate_machine_models.py`, materials from `machinekit.py`): `body_c0` + `lit_c0`/`unlit_c0` on the controller, `body_c1`/`body_c2` on `wind_turbine_part`; compact form (`compact_*`, whole model × 1/3) for pre-Stage-7 single-block turbines. Rotor = BER `WindTurbineRenderer` drawing `ber_hub` + 3 × `ber_blade` (cutout, view distance 96). Render hints via tint index (MachineRenderModel). Pilot v2 (branch c9cd1e5, unmerged) reworked all these models and the collision boxes.",
  "generator": "tools/art/generate_machine_models.py, tools/art/generate_textures_stage5.py, tools/art/shaped_machines.py",
  "java": [
   "com/starhaven/block/MultiblockMachineBlock.java",
   "com/starhaven/block/MachinePartBlock.java",
   "com/starhaven/block/MachineForms.java",
   "com/starhaven/industry/EnvironmentGenerator.java",
   "com/starhaven/client/machine/WindTurbineRenderer.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "wind_turbine/wind_turbine.bbmodel",
   "wind_turbine/wind_turbine_0.png",
   "wind_turbine/wind_turbine_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/wind_turbine/body.json",
   "assets/starhaven/models/block/machine/wind_turbine/lit.json",
   "assets/starhaven/models/block/machine/wind_turbine/unlit.json",
   "assets/starhaven/models/block/machine/wind_turbine/ber_hub.json",
   "assets/starhaven/models/block/machine/wind_turbine/ber_blade.json",
   "assets/starhaven/textures/block/machine/wind_turbine_<n>.png — texture refs starhaven:block/machine/wind_turbine_<n>"
  ],
  "folder": "wind_turbine/"
 },
 "size": {
  "blocks": [
   1,
   3,
   1
  ],
  "pixels": [
   16,
   48,
   16
  ],
  "footprint_note": "1×3×1 tower: cell 0 = controller `wind_turbine` (foundation + inverter cabinet, y 0–16), cell 1 = `wind_turbine_part` part=1 (mast, y 16–32), cell 2 = part=2 (nacelle, y 32–48). Clearance cells that must stay air for the blades: left/right of cells 1 and 2, the three cells above (y 48–64, x −16..32) and the cell in front of the nacelle (z −16..0, y 32–48). Model the whole tower in one frame (x 0..16, y 0..48, z 0..16); we slice it per cell."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. Rotor faces the front (north). No yaw (the nacelle cannot turn).",
 "collision": "pilot v1 (main) and v2 (branch) boxes are listed below; deliver new boxes per cell (cells 0–2, north-facing, px within the cell) and for the compact form we scale.",
 "selection": "same boxes as collision",
 "components": [
  "rotor (hero, BER)",
  "nacelle with cooling grille + spinner",
  "mast with ladder + flange rings",
  "foundation + inverter cabinet with screen",
  "aviation lamp (always on)",
  "tail vane, anemometer"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts (parts too)",
  "environment: open sky above, an atmosphere"
 ],
 "transparent": [
  "none"
 ],
 "emissive": [
  "cabinet screen (lit layer)",
  "aviation lamp: always emissive (red)"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "environment"
  ],
  "states": [
   {
    "name": "rotor",
    "groups": [
     "rotor"
    ],
    "pivot": [
     8,
     41,
     1
    ],
    "pivot_note": "(8, 41, 1) in whole-tower px (nacelle nose); compact: (8, 13.67, 5.67)",
    "axis": "z",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "target = spin × 1.6 °/tick (spin 0–15 → 0–24 °/tick ≈ 0–1.2 rev/s); renderer eases speed toward target by factor 0.04/tick",
    "transition": "spin-up and coast-down both by the ease (≈1–2 s); still when spin = 0",
    "loop": true,
    "on": "spin > 0",
    "off": "spin = 0 (coasts down)",
    "source": "BE field `EnvironmentGenerator.spin` (synced via `getUpdateTag`, sent on change)",
    "implementation": "exists in the game (`WindTurbineRenderer`)",
    "axis_note": "rotor plane faces north",
    "group_note": "hub and the three blades in one group `rotor`, pivot on the hub axis",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Blade tips must stay inside the clearance cells (radius ≤ 23 px around (8,41)) or they clip into blocks the game allows there.",
  "Model elements must stay within −16…32 px of each cell model after slicing (the whole tower is 0…48 in y; we slice).",
  "Compact form (old saves) is the whole model scaled ×1/3 — keep the rotor separable."
 ],
 "direction": "The player calls the pilots a good start; push to Create/IE quality: elegant tapered mast, sculpted nacelle, real blade twist, white with orange tips.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:wind_turbine",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:wind_turbine"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:wind_turbine_part

**Wind Turbine (part cells)** · Stage 7B · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Wind Turbine (part cells) — `starhaven:wind_turbine_part` (block_multiblock) |
| Purpose | The mast and nacelle cells of an assembled Wind Turbine (no item, no data; passes clicks and hopper input to the controller; conducts power). |
| Process | Placed and removed by the controller; state `part` = 1 (mast) or 2 (nacelle), `facing` = the controller's. |
| Current blockstate | `assets/starhaven/blockstates/wind_turbine_part.json` (properties: facing, part) |
| Current models | • `assets/starhaven/models/block/machine/wind_turbine/body_c1.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/body_c2.json` |
| Current textures | • `assets/starhaven/textures/block/machine/wind_turbine_0.png`<br>• `assets/starhaven/textures/block/machine/wind_turbine_1.png` |
| Existing rendering ✅ | multipart `blockstates/wind_turbine_part.json`: `body_c1` / `body_c2` per facing. Hand-made / generated JSON, no dedicated art script found. |
| Java | • `com/starhaven/block/MachinePartBlock.java`<br>• `com/starhaven/block/MachineForms.java (WIND)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Cells 1 and 2 of the 1×3×1 turbine (see starhaven:wind_turbine). |
| Geometry 🛠 | **Do not model separately** — delivered as part of `starhaven:wind_turbine` (we slice cells 1–2 out of the whole-tower model). |
| Orientation | `facing` (copied from the controller) + `part` 1..2; turned like the controller. |
| Collision / selection | Per-cell boxes `wind_turbine/1`, `wind_turbine/2` (listed below); deliver with the turbine. Current boxes (px, north-facing): `wind_turbine/1` (MachineShapeData): {5, 0, 5, 11, 16, 11}; `wind_turbine/2` (MachineShapeData): {5, 0, 5, 11, 4, 11}, {5, 4, 3, 11, 12, 15}. |
| Components | • mast (part 1)<br>• nacelle (part 2) |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (each part cell conducts) |
| Transparent | • as wind_turbine |
| Emissive | • as wind_turbine |
| State layers | • `body_c1 / body_c2` — sliced from the turbine |
| Animation | static (no moving or changing parts) |
| Texture | shares the texture pages of `starhaven:wind_turbine` (`wind_turbine_<n>.png`) |
| Deliver | delivered with `starhaven:wind_turbine` (modelled as one machine; we slice the cells) |
| Final paths (ours) | — |
| Limitations | • No item and no loot; pick-block gives the Wind Turbine. |
| Visual direction | See starhaven:wind_turbine. |

Manifest entry:

```json
{
 "id": "starhaven:wind_turbine_part",
 "name": "Wind Turbine (part cells)",
 "kind": "block_multiblock",
 "category": "power_generation",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "The mast and nacelle cells of an assembled Wind Turbine (no item, no data; passes clicks and hopper input to the controller; conducts power).",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/wind_turbine/body_c1.json",
   "assets/starhaven/models/block/machine/wind_turbine/body_c2.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/wind_turbine_0.png",
   "assets/starhaven/textures/block/machine/wind_turbine_1.png"
  ],
  "blockstate": "assets/starhaven/blockstates/wind_turbine_part.json",
  "renderer": "baked_json",
  "renderer_note": "multipart `blockstates/wind_turbine_part.json`: `body_c1` / `body_c2` per facing.",
  "generator": "",
  "java": [
   "com/starhaven/block/MachinePartBlock.java",
   "com/starhaven/block/MachineForms.java"
  ]
 },
 "deliver": {
  "format": "java_block_model",
  "files": [],
  "final": [],
  "with": "starhaven:wind_turbine",
  "folder": "wind_turbine/"
 },
 "size": {
  "blocks": [
   1,
   1,
   1
  ],
  "pixels": [
   16,
   16,
   16
  ],
  "footprint_note": "Cells 1 and 2 of the 1×3×1 turbine (see starhaven:wind_turbine)."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` (copied from the controller) + `part` 1..2; turned like the controller.",
 "collision": "Per-cell boxes `wind_turbine/1`, `wind_turbine/2` (listed below); deliver with the turbine. Current boxes: wind_turbine/1: {5, 0, 5, 11, 16, 11}; wind_turbine/2: {5, 0, 5, 11, 4, 11}, {5, 4, 3, 11, 12, 15}",
 "selection": "same boxes as collision",
 "components": [
  "mast (part 1)",
  "nacelle (part 2)"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (each part cell conducts)"
 ],
 "transparent": [
  "as wind_turbine"
 ],
 "emissive": [
  "as wind_turbine"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "static"
  ],
  "states": []
 },
 "limitations": [
  "No item and no loot; pick-block gives the Wind Turbine."
 ],
 "direction": "See starhaven:wind_turbine.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:wind_turbine_part"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:fabricator

**Fabricator** · Stage 1 → Stage 7B pilot · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fabricator — `starhaven:fabricator` (block) |
| Purpose | Right-click to browse every technology and craft it straight from your inventory. The central crafting station. |
| Process | After each craft the block state `working` turns on for 60 ticks (extended by further crafts); the gantry then runs over the print bed. No inventory, no power. |
| Current blockstate | `assets/starhaven/blockstates/fabricator.json` (properties: facing, working) |
| Current models | • `assets/starhaven/models/block/machine/fabricator/body.json`<br>• `assets/starhaven/models/block/machine/fabricator/idle.json`<br>• `assets/starhaven/models/block/machine/fabricator/item.json`<br>• `assets/starhaven/models/block/machine/fabricator/working.json` |
| Current textures | • `assets/starhaven/textures/block/machine/fabricator_0.png`<br>• `assets/starhaven/textures/block/machine/fabricator_1.png` |
| Existing rendering ✅ | Stage 7B pilot: generated shaped multipart `body` + `working`/`idle` (idle shows the gantry parked at the back), BER `FabricatorRenderer` draws `ber_bridge`, `ber_head`, `ber_nozzle` (nozzle full-bright) while working; view distance 32. Pilot v2 (branch c9cd1e5, available after integration): new model with a print chamber + the part growing layer by layer (`ber_layer`). Generator: `tools/art/generate_machine_models.py`, `tools/art/generate_odyssey.py`, `tools/art/generate_textures.py`, `tools/art/shaped_machines.py`. |
| Java | • `com/starhaven/block/FabricatorBlock.java`<br>• `com/starhaven/fabricator/FabricatorBlockEntity.java (client-only data)`<br>• `com/starhaven/client/machine/FabricatorRenderer.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block (workbench); two side by side in the Odyssey workshop. |
| Geometry 🛠 | Pilot: workbench (drawers, screen, e-stop) with a print bed and a gantry on rails. Push (player: 'more recognisable manufacturing chambers'): an enclosed print chamber with glass sides and a lit interior, the gantry inside it, a material feed spool, a tool rack; keep the bench readable as a workstation. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. (FabricatorBlock is a HorizontalDirectionalBlock: `facing` + `working`). |
| Collision / selection | Main: 3 boxes (listed). v2 branch: 8 boxes. Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `fabricator` (MachineShapeData): {0, 0, 0, 16, 10, 16}, {0, 10, 1, 2, 15, 15}, {14, 10, 1, 16, 15, 15}. |
| Components | • print chamber + bed (hero)<br>• gantry bridge + tool head + nozzle lamp<br>• screen<br>• drawers<br>• e-stop<br>• material spool |
| I/O faces | • power: none (not a power conductor)<br>• items: none (crafts from the player's inventory) |
| Transparent | • chamber glass (tint 8) |
| Emissive | • screen (working/idle)<br>• status lamp amber (working) / green (idle)<br>• nozzle lamp (BER) |
| State layers | • `body` — always<br>• `working` — working=true<br>• `idle` — working=false: gantry parked<br>• `bridge` — BER<br>• `head` — BER, around (8,_,8)<br>• `nozzle` — BER, full-bright<br>• `layer` — BER v2: one print layer 0.25 px |
| Animation | processing, interaction — `gantry`, `tool_head`, `part_growth` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fabricator)) |
| Texture | 16 px/block, 64×64 atlas pages `fabricator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `fabricator/`<br>• `fabricator/fabricator.bbmodel`<br>• `fabricator/fabricator_0.png`<br>• `fabricator/fabricator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fabricator/body.json`<br>• `assets/starhaven/models/block/machine/fabricator/working.json`<br>• `assets/starhaven/models/block/machine/fabricator/idle.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_bridge.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_head.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_nozzle.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_layer.json`<br>• `assets/starhaven/textures/block/machine/fabricator_<n>.png — texture refs starhaven:block/machine/fabricator_<n>` |
| Limitations | • Head/bridge paths are code (FabricatorBlock.headX/headZ): give us the bed rectangle and rail heights of your model. |
| Visual direction | The player's most-used machine: make it a proud, recognisable maker-bench with a glowing print chamber. |

#### Animation and visual states of `starhaven:fabricator`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Fabricator** — class: `processing`, `interaction`. Process: After each craft the block state `working` turns on for 60 ticks (extended by further crafts); the gantry then runs over the print bed. No inventory, no power.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `gantry` | `bridge` | translate | — | z | z = 4.5 + 7·s(p), p = (t·0.45) mod 2 (s = smoothstep, ping-pong; t in s) ≈ 4.4 s per front-back-front (v2: 5 + 6.5·s) | yes | working=true | working=false: not drawn; baked idle layer shows the parked gantry | block state `working` (synced) — today: exists in the game (`FabricatorRenderer`) | yes |
| `tool_head` | `head`, `nozzle` | translate | — | x | x = 4.5 + 7·s(p), p = (t·1.3) mod 2 ≈ 1.5 s per sweep (v2: 4.5 + 5·s); sparks at the nozzle (animateTick) | yes | working=true | — | `working` — today: exists in the game | yes |
| `part_growth` | `layer` | visibility | — | y | 20 ticks · 1 layer / 20 ticks | no | working=true | cleared when idle | `working` — today: available after integration (pilot v2, not in the game yet) | yes |

Manifest entry:

```json
{
 "id": "starhaven:fabricator",
 "name": "Fabricator",
 "kind": "block",
 "category": "manufacturing",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Right-click to browse every technology and craft it straight from your inventory. The central crafting station.",
 "current": {
  "models": [
   "assets/starhaven/models/block/machine/fabricator/body.json",
   "assets/starhaven/models/block/machine/fabricator/idle.json",
   "assets/starhaven/models/block/machine/fabricator/item.json",
   "assets/starhaven/models/block/machine/fabricator/working.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/machine/fabricator_0.png",
   "assets/starhaven/textures/block/machine/fabricator_1.png"
  ],
  "blockstate": "assets/starhaven/blockstates/fabricator.json",
  "renderer": "baked_json+BER",
  "renderer_note": "Stage 7B pilot: generated shaped multipart `body` + `working`/`idle` (idle shows the gantry parked at the back), BER `FabricatorRenderer` draws `ber_bridge`, `ber_head`, `ber_nozzle` (nozzle full-bright) while working; view distance 32. Pilot v2 (branch c9cd1e5, available after integration): new model with a print chamber + the part growing layer by layer (`ber_layer`).",
  "generator": "tools/art/generate_machine_models.py, tools/art/generate_odyssey.py, tools/art/generate_textures.py, tools/art/shaped_machines.py",
  "java": [
   "com/starhaven/block/FabricatorBlock.java",
   "com/starhaven/fabricator/FabricatorBlockEntity.java",
   "com/starhaven/client/machine/FabricatorRenderer.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "fabricator/fabricator.bbmodel",
   "fabricator/fabricator_0.png",
   "fabricator/fabricator_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/fabricator/body.json",
   "assets/starhaven/models/block/machine/fabricator/working.json",
   "assets/starhaven/models/block/machine/fabricator/idle.json",
   "assets/starhaven/models/block/machine/fabricator/ber_bridge.json",
   "assets/starhaven/models/block/machine/fabricator/ber_head.json",
   "assets/starhaven/models/block/machine/fabricator/ber_nozzle.json",
   "assets/starhaven/models/block/machine/fabricator/ber_layer.json",
   "assets/starhaven/textures/block/machine/fabricator_<n>.png — texture refs starhaven:block/machine/fabricator_<n>"
  ],
  "folder": "fabricator/"
 },
 "size": {
  "blocks": [
   1,
   1,
   1
  ],
  "pixels": [
   16,
   16,
   16
  ],
  "footprint_note": "Single block (workbench); two side by side in the Odyssey workshop."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. (FabricatorBlock is a HorizontalDirectionalBlock: `facing` + `working`).",
 "collision": "Main: 3 boxes (listed). v2 branch: 8 boxes. Deliver new boxes. Current boxes: fabricator: {0, 0, 0, 16, 10, 16}, {0, 10, 1, 2, 15, 15}, {14, 10, 1, 16, 15, 15}",
 "selection": "same boxes as collision",
 "components": [
  "print chamber + bed (hero)",
  "gantry bridge + tool head + nozzle lamp",
  "screen",
  "drawers",
  "e-stop",
  "material spool"
 ],
 "io": [
  "power: none (not a power conductor)",
  "items: none (crafts from the player's inventory)"
 ],
 "transparent": [
  "chamber glass (tint 8)"
 ],
 "emissive": [
  "screen (working/idle)",
  "status lamp amber (working) / green (idle)",
  "nozzle lamp (BER)"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   64,
   64
  ]
 },
 "animation": {
  "classes": [
   "processing",
   "interaction"
  ],
  "states": [
   {
    "name": "gantry",
    "groups": [
     "bridge"
    ],
    "pivot": null,
    "axis": "z",
    "type": "translate",
    "duration_ticks": null,
    "speed": "z = 4.5 + 7·s(p), p = (t·0.45) mod 2 (s = smoothstep, ping-pong; t in s) ≈ 4.4 s per front-back-front (v2: 5 + 6.5·s)",
    "loop": true,
    "on": "working=true",
    "off": "working=false: not drawn; baked idle layer shows the parked gantry",
    "source": "block state `working` (synced)",
    "implementation": "exists in the game (`FabricatorRenderer`)",
    "synced": "yes"
   },
   {
    "name": "tool_head",
    "groups": [
     "head",
     "nozzle"
    ],
    "pivot": null,
    "axis": "x",
    "type": "translate",
    "duration_ticks": null,
    "speed": "x = 4.5 + 7·s(p), p = (t·1.3) mod 2 ≈ 1.5 s per sweep (v2: 4.5 + 5·s); sparks at the nozzle (animateTick)",
    "loop": true,
    "on": "working=true",
    "off": "—",
    "source": "`working`",
    "implementation": "exists in the game",
    "synced": "yes"
   },
   {
    "name": "part_growth",
    "groups": [
     "layer"
    ],
    "pivot": null,
    "axis": "y",
    "type": "visibility",
    "type_note": "stack: one more layer per second, max 3",
    "duration_ticks": 20,
    "speed": "1 layer / 20 ticks",
    "loop": false,
    "on": "working=true",
    "off": "cleared when idle",
    "source": "`working`",
    "implementation": "available after integration (pilot v2, not in the game yet)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Head/bridge paths are code (FabricatorBlock.headX/headZ): give us the bed rectangle and rail heights of your model."
 ],
 "direction": "The player's most-used machine: make it a proud, recognisable maker-bench with a glowing print chamber.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:fabricator",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:fabricator"
}
```

## Reference files

- `reference/assets/starhaven/models/block/machine/battery_bank/body.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/charge_0.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/charge_1.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/charge_2.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/charge_3.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/charge_4.json`
- `reference/assets/starhaven/models/block/machine/battery_bank/item.json`
- `reference/assets/starhaven/textures/block/machine/battery_bank_0.png`
- `reference/com/starhaven/block/BatteryBlock.java`
- `reference/com/starhaven/machine/BatteryBlockEntity.java`
- `reference/assets/starhaven/blockstates/battery_bank.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/body.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/item.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_0_unlit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_1_unlit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_2_unlit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/oxygen_3_unlit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/unlit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_1.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_1_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_2.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_2_lit.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_3.json`
- `reference/assets/starhaven/models/block/machine/oxygen_generator/water_3_lit.json`
- `reference/assets/starhaven/textures/block/machine/electrolysis_bubbles.png`
- `reference/assets/starhaven/textures/block/machine/electrolysis_bubbles.png.mcmeta`
- `reference/assets/starhaven/textures/block/machine/oxygen_generator_0.png`
- `reference/assets/starhaven/textures/block/machine/oxygen_generator_1.png`
- `reference/com/starhaven/block/OxygenGeneratorBlock.java`
- `reference/com/starhaven/machine/OxygenGeneratorBlockEntity.java`
- `reference/assets/starhaven/blockstates/oxygen_generator.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c0.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/compact_body.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/compact_lit.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/compact_unlit.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/item.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/lit_c0.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/unlit_c0.json`
- `reference/assets/starhaven/textures/block/machine/fusion_plasma.png`
- `reference/assets/starhaven/textures/block/machine/fusion_plasma.png.mcmeta`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_0.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_1.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_2.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_3.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_4.png`
- `reference/com/starhaven/block/MultiblockMachineBlock.java`
- `reference/com/starhaven/block/MachinePartBlock.java`
- `reference/com/starhaven/block/MachineForms.java`
- `reference/com/starhaven/infra/FusionReactor.java`
- `reference/com/starhaven/infra/InfraBlocks.java`
- `reference/com/starhaven/client/machine/FusionCoreRenderer.java`
- `reference/assets/starhaven/blockstates/fusion_reactor.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c1.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c2.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c3.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c4.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c5.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c6.json`
- `reference/assets/starhaven/models/block/machine/fusion_reactor/body_c7.json`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_0.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_1.png`
- `reference/assets/starhaven/textures/block/machine/fusion_reactor_2.png`
- `reference/com/starhaven/block/MachinePartBlock.java`
- `reference/assets/starhaven/blockstates/fusion_reactor_part.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/body_c0.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/compact_body.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/compact_lit.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/compact_unlit.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/item.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/lit_c0.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/unlit_c0.json`
- `reference/assets/starhaven/textures/block/machine/wind_turbine_0.png`
- `reference/assets/starhaven/textures/block/machine/wind_turbine_1.png`
- `reference/com/starhaven/block/MultiblockMachineBlock.java`
- `reference/com/starhaven/block/MachinePartBlock.java`
- `reference/com/starhaven/block/MachineForms.java`
- `reference/com/starhaven/industry/EnvironmentGenerator.java`
- `reference/com/starhaven/client/machine/WindTurbineRenderer.java`
- `reference/assets/starhaven/blockstates/wind_turbine.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/body_c1.json`
- `reference/assets/starhaven/models/block/machine/wind_turbine/body_c2.json`
- `reference/assets/starhaven/textures/block/machine/wind_turbine_0.png`
- `reference/assets/starhaven/textures/block/machine/wind_turbine_1.png`
- `reference/com/starhaven/block/MachinePartBlock.java`
- `reference/com/starhaven/block/MachineForms.java`
- `reference/assets/starhaven/blockstates/wind_turbine_part.json`
- `reference/assets/starhaven/models/block/machine/fabricator/body.json`
- `reference/assets/starhaven/models/block/machine/fabricator/idle.json`
- `reference/assets/starhaven/models/block/machine/fabricator/item.json`
- `reference/assets/starhaven/models/block/machine/fabricator/working.json`
- `reference/assets/starhaven/textures/block/machine/fabricator_0.png`
- `reference/assets/starhaven/textures/block/machine/fabricator_1.png`
- `reference/com/starhaven/block/FabricatorBlock.java`
- `reference/com/starhaven/fabricator/FabricatorBlockEntity.java`
- `reference/com/starhaven/client/machine/FabricatorRenderer.java`
- `reference/assets/starhaven/blockstates/fabricator.json`
- `reference/attached/battery_bank_day_on_front.jpg`
- `reference/attached/battery_bank_dark_front.jpg`
- `reference/attached/oxygen_generator_day_on_front.jpg`
- `reference/attached/oxygen_generator_dark_front.jpg`
- `reference/attached/fusion_reactor_day_on_front.jpg`
- `reference/attached/fusion_reactor_dark_front.jpg`
- `reference/attached/wind_turbine_day_on_front.jpg`
- `reference/attached/wind_turbine_dark_front.jpg`
- `reference/attached/fabricator_day_on_front.jpg`
- `reference/attached/fabricator_dark_front.jpg`
- `reference/attached/overview_day.jpg`
- `reference/attached/contact_sheet.jpg`
