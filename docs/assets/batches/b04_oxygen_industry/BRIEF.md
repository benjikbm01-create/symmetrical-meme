# Starhaven asset batch `b04_oxygen_industry`

Made 2026-12-07 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:water_extractor starhaven:atmospheric_processor starhaven:fuel_refinery starhaven:fuel_storage_tank --name b04_oxygen_industry --out docs/assets/batches --notes docs/assets/batches/notes/after_b03.md --zip -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:water_extractor` | Water Extractor | block | oxygen_life_support | high | needs_new | `bbmodel_block_animated` |
| 2 | `starhaven:atmospheric_processor` | Atmospheric Processor | block | oxygen_life_support | high | needs_new | `bbmodel_block_animated` |
| 3 | `starhaven:fuel_refinery` | Fuel Refinery | block | industrial | high | needs_new | `java_block_model` |
| 4 | `starhaven:fuel_storage_tank` | Fuel Storage Tank | block | industrial | high | needs_new | `java_block_model` |

## Delivery checklist

Put everything in **one folder named `b04_oxygen_industry`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:water_extractor`: `water_extractor/water_extractor.bbmodel`, `water_extractor/water_extractor_0.png`, `water_extractor/water_extractor_preview.png`
- `starhaven:atmospheric_processor`: `atmospheric_processor/atmospheric_processor.bbmodel`, `atmospheric_processor/atmospheric_processor_0.png`, `atmospheric_processor/atmospheric_processor_preview.png`
- `starhaven:fuel_refinery`: `fuel_refinery/fuel_refinery.bbmodel`, `fuel_refinery/fuel_refinery.json`, `fuel_refinery/fuel_refinery_0.png`, `fuel_refinery/fuel_refinery_burner_flame.png`, `fuel_refinery/fuel_refinery_burner_flame.png.mcmeta`, `fuel_refinery/fuel_refinery_sight_glass_bubbling.png`, `fuel_refinery/fuel_refinery_sight_glass_bubbling.png.mcmeta`, `fuel_refinery/fuel_refinery_preview.png`
- `starhaven:fuel_storage_tank`: `fuel_storage_tank/fuel_storage_tank.bbmodel`, `fuel_storage_tank/fuel_storage_tank.json`, `fuel_storage_tank/fuel_storage_tank_0.png`, `fuel_storage_tank/fuel_storage_tank_preview.png`

Always include the editable `.bbmodel` (textures embedded) where the format has one. A revision of an asset is named `<id>_r2.bbmodel`, `<id>_r3.bbmodel`, … with a short `CHANGES_r2.md` saying what changed.


## Notes for this batch

**Where this batch stands.** Batches `b01_pilot_machines`, `b02_power_storage` and `b03_oxygen` (with their r2
revisions) are in the game. Keep these machines in the same family: the same palette ramps, panel language, detail
scale, lamp colours and quality of texture shading. Reuse the materials of those batches.

**The player's bar for every machine**: distinctive silhouettes; less reliance on rectangular outer casings; recesses
and exposed internals; detailed mechanical assemblies; pipes, cables, tanks and supports used well; intentional shading
and material definition; varied shapes, heights and proportions; integrated lit displays; functional animations that
show what the machine is doing. Machines need not fill their cube. Clean futuristic Minecraft look, original design.

**Lessons from batches 1–3 (please follow; each one cost a revision before):**
- Every cube needs at least one textured face; Minecraft rejects the whole model file otherwise.
- Block models rotate a cube only by 0, ±22.5 or ±45 degrees, around one axis. For parts repeated around a centre
  (blades, spokes), model **one** and write in `notes.md` how many copies and at what angles; the game draws them.
- No two cubes may share a face plane where they overlap (it flickers). End a part where the next one starts; give
  crossing parts different heights.
- Nothing may cover an animated part or a window meant to show internals. Delete cubes that can never be seen.
- Lit displays must be brighter than unlit ones: paint a readout (bars, lines) in the lit state.
- Gauges fill left to right as seen from the front, unless the brief says otherwise.
- Blockbench mirrors X in animations; give travel ranges in `notes.md` in **game-space block pixels** (0–16).
- Include `notes.md`: the pivot of every moving group, its travel range, and which machine state drives it.
- Keep under 64 cubes per block (128 hard limit); put collision boxes in a `collision` group.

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
| `png_texture` | block textures (terrain, ores, plants, wood, crops, building blocks; kind `texture_block`, §4A) | the block's PNGs with **exactly today's file names** (`<block>/<name>.png`, + `<name>.png.mcmeta` for an animated one); no `.bbmodel`, no model JSON | the same files at the same paths: the block models stay as they are ✅ |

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
| Block face texture | **16 × 16** per block face | 793 block textures today (§4A) |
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

### 4A. Block textures (`png_texture`)

Every block that is not a machine or a shaped model — the ground, rock, ice, sand, ores, plants, wood, crops, glass and
building blocks of every world — is one asset of kind `texture_block` holding **all** its textures: every face (top,
side, bottom, front), every state (lit, powered, stages of a crop, symbols), every random variant (`_b`). Its section
in `TEXTURE_SPECIFICATIONS.md` and its manifest entry list each file with:

| Field (`texture.files[<file>]`) | Meaning |
|---|---|
| `path` | where it goes (today's path; the name never changes: the block models point at it) |
| `size` | [w, h] of one frame: **16 × 16** unless today's file is larger (then that size) |
| `faces` | where it is drawn: `all`, `up`, `down`, `sides`, `front`, `cross` (a plant sprite), `crop`, `carpet`, `particle`, … |
| `alpha` | `opaque` (every texel alpha 255), `cutout` (alpha 0 or 255 only: plants, leaves, grates), `translucent` (semi-transparent allowed: glass, ice, clouds) |
| `tiling` | `seamless` (tiles on every edge: a field shows no grid), `seamless_x` (a side face with a top band: left/right edges tile, the top meets the top face), `framed` (a panel with joints that line up in a wall), `single` (a sprite or state face, never tiled) |
| `frames`, `frametime` | an animated texture: square frames stacked vertically + `.png.mcmeta` (`{"animation": {"frametime": n}}`) |
| `also_used_by` | other blocks drawing the same file (stairs, slabs, walls, variants): it must work cut into those shapes too |
| `today` | measured on today's file: colours, `isolated` (share of texels unlike all their neighbours: speckle), contrast, seams |

Rules:
- **Same names, same places, same sizes.** Deliver exactly the files the section lists; we copy them over today's.
- **Calm where it covers ground.** A texture's `coverage` says how much of a landscape it fills (`dominant` … `rare`):
  the more ground it covers, the calmer and more seamless it must be — no blotch that repeats visibly in a 3 × 3 field.
- **Pixel art, not noise.** Texels in runs and clusters with a lit top-left edge and a shaded bottom-right edge; under
  ~40 colours (8–24 is typical for terrain); no filter noise, no photo sources, **no recolours** of vanilla, another
  game or another Starhaven texture (the spec flags today's recolours: "same drawing as").
- **One family per world.** Each world has a palette block in `TEXTURE_SPECIFICATIONS.md` (from its sky, fog and
  water colours and its design documents); its ground, rock, plants and ores share those ramps. Ores keep their host
  rock's texels exactly and one mineral shape per resource across all worlds.
- **No emissive layer for plain blocks**: a glowing plant or lamp gets its light level from the block; draw the glow
  into the texture.
- Validation (`validate_delivery.py`): an unknown file name, a wrong size, a strip without a valid `.mcmeta`, clear
  texels in an opaque face or semi-transparent texels in a cut-out are **errors**; speckle, seams on a tiling face,
  over 40 colours and a file identical to today's are warnings; files of a block that were not delivered are listed.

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

Block textures (`png_texture`, §4A) are simpler: the block's sub-folder holds only its PNGs with today's names (and a
`.png.mcmeta` beside each animated one), optionally a `<block>_preview.png` and `notes.md`; no `.bbmodel`, no model
JSON, no `collision` group.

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
### starhaven:water_extractor

**Water Extractor** · Stage 3 (Mars) · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Water Extractor — `starhaven:water_extractor` (block) |
| Purpose | Drills into ice around/below it (4 sideways, 8 down) and melts it: fills a Water Canister and feeds a touching Atmospheric Processor or Oxygen Generator. |
| Process | 20 E/t while working; `lit` = working; the deposit is never used up. |
| Current blockstate | `assets/starhaven/blockstates/water_extractor.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/water_extractor.json`<br>• `assets/starhaven/models/block/water_extractor_on.json` |
| Current textures | • `assets/starhaven/textures/block/water_extractor_front.png`<br>• `assets/starhaven/textures/block/water_extractor_front_on.png`<br>• `assets/starhaven/textures/block/water_extractor_side.png`<br>• `assets/starhaven/textures/block/water_extractor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Light 7 when lit. Generator: `tools/art/generate_textures_stage3.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/machine/WaterExtractorBlockEntity.java (ProcessMachine, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block on icy ground. |
| Geometry 🛠 | A pump head (12×6×12, y 9–15) on a graphite frame; a drill-bore tube (hero, 4×4) going down through a ground collar into the block below's face (stop at y 0); a water-level window (water-blue) on the front; a melt tank; water outlet ports (water-blue bands) on the sides at 5..11 for neighbours. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • bore tube + rotating drill collar (hero)<br>• pump head<br>• water level window<br>• melt tank<br>• outlet ports |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (Water Canister); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0)<br>• water: pushes into a touching Atmospheric Processor / Oxygen Generator on any side |
| Transparent | • water window (tint 8) |
| Emissive | • status lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `bore` — BER |
| Animation | processing — `bore`, `pump_piston` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:water_extractor)) |
| Texture | 16 px/block, 64×64 atlas pages `water_extractor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `water_extractor/`<br>• `water_extractor/water_extractor.bbmodel`<br>• `water_extractor/water_extractor_0.png`<br>• `water_extractor/water_extractor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/water_extractor/body.json`<br>• `assets/starhaven/models/block/machine/water_extractor/lit.json`<br>• `assets/starhaven/models/block/machine/water_extractor/unlit.json`<br>• `assets/starhaven/models/block/machine/water_extractor/ber_bore.json`<br>• `assets/starhaven/models/block/machine/water_extractor/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/water_extractor_<n>.png — texture refs starhaven:block/machine/water_extractor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Rugged Mars prospecting rig: white pump head, graphite frame, water-blue window. |

#### Animation and visual states of `starhaven:water_extractor`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Water Extractor** — class: `processing`. Process: 20 E/t while working; `lit` = working; the deposit is never used up.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `bore` | `bore` | rotate | 8, 8, 8 | y | 12 °/tick | yes | lit=true | lit=false; ease 1 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `pump_piston` | `piston` | translate | — | y | 30 ticks · period 30 ticks | yes | lit=true | rest at 0 | `lit` — today: new (we write the BER / mapping) | yes |

Manifest entry:

```json
{
 "id": "starhaven:water_extractor",
 "name": "Water Extractor",
 "kind": "block",
 "category": "oxygen_life_support",
 "priority": "high",
 "status": "needs_new",
 "spoiler": false,
 "purpose": "Drills into ice around/below it (4 sideways, 8 down) and melts it: fills a Water Canister and feeds a touching Atmospheric Processor or Oxygen Generator.",
 "current": {
  "models": [
   "assets/starhaven/models/block/water_extractor.json",
   "assets/starhaven/models/block/water_extractor_on.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/water_extractor_front.png",
   "assets/starhaven/textures/block/water_extractor_front_on.png",
   "assets/starhaven/textures/block/water_extractor_side.png",
   "assets/starhaven/textures/block/water_extractor_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/water_extractor.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON cube (orientable, `_on` front). Light 7 when lit.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4.py",
  "java": [
   "com/starhaven/block/MachineBlock.java",
   "com/starhaven/machine/WaterExtractorBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "water_extractor/water_extractor.bbmodel",
   "water_extractor/water_extractor_0.png",
   "water_extractor/water_extractor_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/water_extractor/body.json",
   "assets/starhaven/models/block/machine/water_extractor/lit.json",
   "assets/starhaven/models/block/machine/water_extractor/unlit.json",
   "assets/starhaven/models/block/machine/water_extractor/ber_bore.json",
   "assets/starhaven/models/block/machine/water_extractor/ber_piston.json",
   "assets/starhaven/textures/block/machine/water_extractor_<n>.png — texture refs starhaven:block/machine/water_extractor_<n>"
  ],
  "folder": "water_extractor/"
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
  "footprint_note": "Single block on icy ground."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only.",
 "collision": "Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes.",
 "selection": "same boxes as collision",
 "components": [
  "bore tube + rotating drill collar (hero)",
  "pump head",
  "water level window",
  "melt tank",
  "outlet ports"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)",
  "items: one slot (Water Canister); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0)",
  "water: pushes into a touching Atmospheric Processor / Oxygen Generator on any side"
 ],
 "transparent": [
  "water window (tint 8)"
 ],
 "emissive": [
  "status lamp (lit layer)"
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
   "processing"
  ],
  "states": [
   {
    "name": "bore",
    "groups": [
     "bore"
    ],
    "pivot": [
     8,
     8,
     8
    ],
    "pivot_note": "(8, 8, 8)",
    "axis": "y",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "12 °/tick",
    "transition": "ease 1 s",
    "loop": true,
    "on": "lit=true",
    "off": "lit=false",
    "source": "`lit` (synced)",
    "implementation": "new (we write the BER / mapping)",
    "synced": "yes"
   },
   {
    "name": "pump_piston",
    "groups": [
     "piston"
    ],
    "pivot": null,
    "axis": "y",
    "type": "translate",
    "type_note": "translate 0→1.5 px",
    "duration_ticks": 30,
    "speed": "period 30 ticks",
    "loop": true,
    "on": "lit=true",
    "off": "rest at 0",
    "source": "`lit`",
    "implementation": "new (we write the BER / mapping)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Drawn as a full cube today, so it may occlude; a non-full model needs `noOcclusion()` or a matching occlusion shape (Stage 7J: `tools/check/check_occlusion.py` flags it after runGametest)."
 ],
 "direction": "Rugged Mars prospecting rig: white pump head, graphite frame, water-blue window.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:water_extractor",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:water_extractor"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:atmospheric_processor

**Atmospheric Processor** · Stage 3 (Mars) · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Atmospheric Processor — `starhaven:atmospheric_processor` (block) |
| Purpose | Breathes in Mars' CO₂ and, with water and power, makes rocket propellant: one Fuel Canister (or 100 fuel into a touching Fuel Storage Tank) per 4 water. |
| Process | 10 s at 40 E/t per canister; only on Mars' surface under open sky; water from slot 0 or a touching Water Extractor; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/atmospheric_processor.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/atmospheric_processor.json`<br>• `assets/starhaven/models/block/atmospheric_processor_on.json` |
| Current textures | • `assets/starhaven/textures/block/atmospheric_processor_front.png`<br>• `assets/starhaven/textures/block/atmospheric_processor_front_on.png`<br>• `assets/starhaven/textures/block/atmospheric_processor_side.png`<br>• `assets/starhaven/textures/block/atmospheric_processor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Light 8 when lit. Generator: `tools/art/generate_textures_stage3.py`, `tools/art/generate_textures_stage4_worlds.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/machine/AtmosphericProcessorBlockEntity.java (ProcessMachine, 2 slots)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, open sky above. |
| Geometry 🛠 | A compressor box with intake louvres on top (hero: an intake fan visible under the louvres), a condenser coil (copper tube serpentine) on the back, a fuel outlet with orange band at the base, a water inlet (water-blue) on the side; reaction chamber window on the front with a status display. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • intake louvres + fan (hero)<br>• condenser coil<br>• reaction chamber window<br>• fuel outlet<br>• water inlet |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 = water items (Ice Crystals, Water Canister) through top and the 4 sides; slot 1 = Fuel Canister out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base<br>• fuel: fills a touching Fuel Storage Tank (any side); water from a touching Water Extractor (any side)<br>• environment: open sky on Mars |
| Transparent | • chamber window (tint 8) |
| Emissive | • chamber glow + display (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `fan` — BER |
| Animation | processing — `intake_fan` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:atmospheric_processor)) |
| Texture | 16 px/block, 64×64 atlas pages `atmospheric_processor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `atmospheric_processor/`<br>• `atmospheric_processor/atmospheric_processor.bbmodel`<br>• `atmospheric_processor/atmospheric_processor_0.png`<br>• `atmospheric_processor/atmospheric_processor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/atmospheric_processor/body.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/lit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/unlit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/atmospheric_processor_<n>.png — texture refs starhaven:block/machine/atmospheric_processor_<n>` |
| Limitations | • Progress is not synced (menu only).<br>• Not `noOcclusion()` today. |
| Visual direction | Sabatier plant in a box: white housing, copper condenser, orange fuel coding. |

#### Animation and visual states of `starhaven:atmospheric_processor`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Atmospheric Processor** — class: `processing`. Process: 10 s at 40 E/t per canister; only on Mars' surface under open sky; water from slot 0 or a touching Water Extractor; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `intake_fan` | `fan` | rotate | 8, 14, 8 | y | 20 °/tick | yes | lit=true | lit=false; ease 1 s / coast 2 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |

Manifest entry:

```json
{
 "id": "starhaven:atmospheric_processor",
 "name": "Atmospheric Processor",
 "kind": "block",
 "category": "oxygen_life_support",
 "priority": "high",
 "status": "needs_new",
 "spoiler": false,
 "purpose": "Breathes in Mars' CO₂ and, with water and power, makes rocket propellant: one Fuel Canister (or 100 fuel into a touching Fuel Storage Tank) per 4 water.",
 "current": {
  "models": [
   "assets/starhaven/models/block/atmospheric_processor.json",
   "assets/starhaven/models/block/atmospheric_processor_on.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/atmospheric_processor_front.png",
   "assets/starhaven/textures/block/atmospheric_processor_front_on.png",
   "assets/starhaven/textures/block/atmospheric_processor_side.png",
   "assets/starhaven/textures/block/atmospheric_processor_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/atmospheric_processor.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON cube (orientable). Light 8 when lit.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py",
  "java": [
   "com/starhaven/block/MachineBlock.java",
   "com/starhaven/machine/AtmosphericProcessorBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_block_animated",
  "files": [
   "atmospheric_processor/atmospheric_processor.bbmodel",
   "atmospheric_processor/atmospheric_processor_0.png",
   "atmospheric_processor/atmospheric_processor_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/atmospheric_processor/body.json",
   "assets/starhaven/models/block/machine/atmospheric_processor/lit.json",
   "assets/starhaven/models/block/machine/atmospheric_processor/unlit.json",
   "assets/starhaven/models/block/machine/atmospheric_processor/ber_fan.json",
   "assets/starhaven/textures/block/machine/atmospheric_processor_<n>.png — texture refs starhaven:block/machine/atmospheric_processor_<n>"
  ],
  "folder": "atmospheric_processor/"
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
  "footprint_note": "Single block, open sky above."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only.",
 "collision": "Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes.",
 "selection": "same boxes as collision",
 "components": [
  "intake louvres + fan (hero)",
  "condenser coil",
  "reaction chamber window",
  "fuel outlet",
  "water inlet"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)",
  "items: slot 0 = water items (Ice Crystals, Water Canister) through top and the 4 sides; slot 1 = Fuel Canister out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base",
  "fuel: fills a touching Fuel Storage Tank (any side); water from a touching Water Extractor (any side)",
  "environment: open sky on Mars"
 ],
 "transparent": [
  "chamber window (tint 8)"
 ],
 "emissive": [
  "chamber glow + display (lit layer)"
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
   "processing"
  ],
  "states": [
   {
    "name": "intake_fan",
    "groups": [
     "fan"
    ],
    "pivot": [
     8,
     14,
     8
    ],
    "pivot_note": "(8, 14, 8)",
    "axis": "y",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "20 °/tick",
    "transition": "ease 1 s / coast 2 s",
    "loop": true,
    "on": "lit=true",
    "off": "lit=false",
    "source": "`lit` (synced)",
    "implementation": "new (we write the BER / mapping)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Progress is not synced (menu only).",
  "Drawn as a full cube today, so it may occlude; a non-full model needs `noOcclusion()` or a matching occlusion shape (Stage 7J: `tools/check/check_occlusion.py` flags it after runGametest)."
 ],
 "direction": "Sabatier plant in a box: white housing, copper condenser, orange fuel coding.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:atmospheric_processor",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:atmospheric_processor"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:fuel_refinery

**Fuel Refinery** · Stage 1 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fuel Refinery — `starhaven:fuel_refinery` (block) |
| Purpose | Turns feedstock into rocket fuel: coal/charcoal on Earth, lunar Ice Crystals on the Moon; every item = 50 fuel, 100 fuel = one Fuel Canister. |
| Process | 20 E/t while working; fills a touching Fuel Storage Tank directly; `lit` = working (light 8). |
| Current blockstate | `assets/starhaven/blockstates/fuel_refinery.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/fuel_refinery.json`<br>• `assets/starhaven/models/block/fuel_refinery_on.json` |
| Current textures | • `assets/starhaven/textures/block/fuel_refinery_front.png`<br>• `assets/starhaven/textures/block/fuel_refinery_front_on.png`<br>• `assets/starhaven/textures/block/fuel_refinery_side.png`<br>• `assets/starhaven/textures/block/fuel_refinery_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Generator: `tools/art/generate_textures.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/machine/FuelRefineryBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; the first machine most players build. |
| Geometry 🛠 | A short distillation column (hero, 6 px Ø, y 2–16) with reflux rings, two side tanks (feed and product) joined by pipes, a drip valve with a sight glass, a burner box at the base whose flame glows when on, a feed hopper on top/side and a canister bay at the bottom front. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • distillation column (hero)<br>• two side tanks<br>• burner box with flame window<br>• feed hopper<br>• canister bay<br>• drip valve |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: input through top and the 4 sides, output (Fuel Canister) out of the bottom (`getSlotsForFace`: DOWN → output)<br>• fuel: fills a touching Fuel Storage Tank (any side) |
| Transparent | • sight glass (tint 8) |
| Emissive | • burner flame window (lit layer, animated)<br>• status lamp |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | processing — `burner_flame`, `sight_glass_bubbling` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fuel_refinery)) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_refinery_<n>.png` |
| Deliver | format `java_block_model`, folder `fuel_refinery/`<br>• `fuel_refinery/fuel_refinery.bbmodel`<br>• `fuel_refinery/fuel_refinery.json`<br>• `fuel_refinery/fuel_refinery_0.png`<br>• `fuel_refinery/fuel_refinery_burner_flame.png`<br>• `fuel_refinery/fuel_refinery_burner_flame.png.mcmeta`<br>• `fuel_refinery/fuel_refinery_sight_glass_bubbling.png`<br>• `fuel_refinery/fuel_refinery_sight_glass_bubbling.png.mcmeta`<br>• `fuel_refinery/fuel_refinery_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_refinery/body.json`<br>• `assets/starhaven/models/block/machine/fuel_refinery/lit.json`<br>• `assets/starhaven/models/block/machine/fuel_refinery/unlit.json`<br>• `assets/starhaven/textures/block/machine/fuel_refinery_<n>.png — texture refs starhaven:block/machine/fuel_refinery_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Progress not synced. |
| Visual direction | Petrochemical in miniature: white column, orange fuel coding, a warm flame at the base. |

#### Animation and visual states of `starhaven:fuel_refinery`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Fuel Refinery** — class: `processing`. Process: 20 E/t while working; fills a touching Fuel Storage Tank directly; `lit` = working (light 8).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `burner_flame` | `lit` — flame window | uv | — | — | flicker | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `sight_glass_bubbling` | `lit` — sight glass | uv | — | — | slow | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |

Manifest entry:

```json
{
 "id": "starhaven:fuel_refinery",
 "name": "Fuel Refinery",
 "kind": "block",
 "category": "industrial",
 "priority": "high",
 "status": "needs_new",
 "spoiler": false,
 "purpose": "Turns feedstock into rocket fuel: coal/charcoal on Earth, lunar Ice Crystals on the Moon; every item = 50 fuel, 100 fuel = one Fuel Canister.",
 "current": {
  "models": [
   "assets/starhaven/models/block/fuel_refinery.json",
   "assets/starhaven/models/block/fuel_refinery_on.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/fuel_refinery_front.png",
   "assets/starhaven/textures/block/fuel_refinery_front_on.png",
   "assets/starhaven/textures/block/fuel_refinery_side.png",
   "assets/starhaven/textures/block/fuel_refinery_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/fuel_refinery.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON cube (orientable, `_on` front).",
  "generator": "tools/art/generate_textures.py",
  "java": [
   "com/starhaven/block/MachineBlock.java",
   "com/starhaven/machine/FuelRefineryBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "java_block_model",
  "files": [
   "fuel_refinery/fuel_refinery.bbmodel",
   "fuel_refinery/fuel_refinery.json",
   "fuel_refinery/fuel_refinery_0.png",
   "fuel_refinery/fuel_refinery_burner_flame.png",
   "fuel_refinery/fuel_refinery_burner_flame.png.mcmeta",
   "fuel_refinery/fuel_refinery_sight_glass_bubbling.png",
   "fuel_refinery/fuel_refinery_sight_glass_bubbling.png.mcmeta",
   "fuel_refinery/fuel_refinery_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/fuel_refinery/body.json",
   "assets/starhaven/models/block/machine/fuel_refinery/lit.json",
   "assets/starhaven/models/block/machine/fuel_refinery/unlit.json",
   "assets/starhaven/textures/block/machine/fuel_refinery_<n>.png — texture refs starhaven:block/machine/fuel_refinery_<n>"
  ],
  "folder": "fuel_refinery/"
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
  "footprint_note": "Single block; the first machine most players build."
 },
 "orientation": "horizontal_facing",
 "orientation_note": "`facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only.",
 "collision": "Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes.",
 "selection": "same boxes as collision",
 "components": [
  "distillation column (hero)",
  "two side tanks",
  "burner box with flame window",
  "feed hopper",
  "canister bay",
  "drip valve"
 ],
 "io": [
  "power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)",
  "items: input through top and the 4 sides, output (Fuel Canister) out of the bottom (`getSlotsForFace`: DOWN → output)",
  "fuel: fills a touching Fuel Storage Tank (any side)"
 ],
 "transparent": [
  "sight glass (tint 8)"
 ],
 "emissive": [
  "burner flame window (lit layer, animated)",
  "status lamp"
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
   "processing"
  ],
  "states": [
   {
    "name": "burner_flame",
    "groups": [
     "lit"
    ],
    "pivot": null,
    "type": "uv",
    "type_note": "uv (animated texture, 8 frames, frametime 2)",
    "duration_ticks": null,
    "speed": "flicker",
    "loop": true,
    "on": "lit=true",
    "off": "lit=false",
    "source": "`lit` (synced)",
    "implementation": "new (we write the BER / mapping)",
    "group_note": "flame window",
    "synced": "yes"
   },
   {
    "name": "sight_glass_bubbling",
    "groups": [
     "lit"
    ],
    "pivot": null,
    "type": "uv",
    "type_note": "uv (animated texture)",
    "duration_ticks": null,
    "speed": "slow",
    "loop": true,
    "on": "lit=true",
    "off": "still",
    "source": "`lit`",
    "implementation": "new (we write the BER / mapping)",
    "group_note": "sight glass",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Drawn as a full cube today, so it may occlude; a non-full model needs `noOcclusion()` or a matching occlusion shape (Stage 7J: `tools/check/check_occlusion.py` flags it after runGametest).",
  "Progress not synced."
 ],
 "direction": "Petrochemical in miniature: white column, orange fuel coding, a warm flame at the base.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:fuel_refinery",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:fuel_refinery"
}
```

<!-- from docs/assets/MACHINE_SPECIFICATIONS.md -->
### starhaven:fuel_storage_tank

**Fuel Storage Tank** · Stage 2 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fuel Storage Tank — `starhaven:fuel_storage_tank` (block) |
| Purpose | Stores 4,000 rocket fuel for nearby docking ports; keeps its fuel on the item. |
| Process | `level` 0–4 = fill; right-click with Fuel Canisters pours in, sneak + empty hand draws one canister; a touching Fuel Refinery/Atmospheric Processor fills it. |
| Current blockstate | `assets/starhaven/blockstates/fuel_storage_tank.json` (properties: level) |
| Current models | • `assets/starhaven/models/block/fuel_storage_tank_0.json`<br>• `assets/starhaven/models/block/fuel_storage_tank_1.json`<br>• `assets/starhaven/models/block/fuel_storage_tank_2.json`<br>• `assets/starhaven/models/block/fuel_storage_tank_3.json`<br>• `assets/starhaven/models/block/fuel_storage_tank_4.json` |
| Current textures | • `assets/starhaven/textures/block/fuel_storage_tank_bottom.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_side_0.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_side_1.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_side_2.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_side_3.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_side_4.png`<br>• `assets/starhaven/textures/block/fuel_storage_tank_top.png` |
| Existing rendering ✅ | baked JSON `cube_bottom_top` ×5 (`side_0..4`). Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage2.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/block/FuelTankBlock.java`<br>• `com/starhaven/machine/FuelTankBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; the Odyssey interior stacks them two high in rows. |
| Geometry 🛠 | Same family as the oxygen tanks but fuel-coded: capsule vessel with orange/hazard bands, a filler cap and vent valve on top, level sight strips (amber fuel), and top/bottom flanges that meet when stacked so a column of tanks reads as one tank farm. |
| Orientation | No facing: the model is the same from all four sides — give it 4-way (or 2-way) symmetry; gauges/sight strips on every side (or on two opposite sides and both others plain). |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • level strips (hero)<br>• vessel<br>• filler cap + vent<br>• stacking flanges |
| I/O faces | • power: none (not a power conductor)<br>• fuel: from a touching refinery/processor (any side); docking ports nearby draw from it<br>• interaction: canisters right-click |
| Transparent | • sight strip glass |
| Emissive | • none |
| State layers | • `body` — always<br>• `level_0 .. level_4` — level=N |
| Animation | level — `fill_level` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fuel_storage_tank)) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_storage_tank_<n>.png` |
| Deliver | format `java_block_model`, folder `fuel_storage_tank/`<br>• `fuel_storage_tank/fuel_storage_tank.bbmodel`<br>• `fuel_storage_tank/fuel_storage_tank.json`<br>• `fuel_storage_tank/fuel_storage_tank_0.png`<br>• `fuel_storage_tank/fuel_storage_tank_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/fuel_storage_tank_<n>.png — texture refs starhaven:block/machine/fuel_storage_tank_<n>` |
| Limitations | • Must stack vertically and abut horizontally (Odyssey tank farm).<br>• Not `noOcclusion()` today. |
| Visual direction | Fuel depot: white vessel with orange bands and hazard stripes at the caps. |

#### Also reviewed as station components

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

| Field | Specification |
|---|---|
| Display name / id | Fuel Storage Tank - `starhaven:fuel_storage_tank` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Station fuel depot: holds 4,000 fuel; docking ports within 8 blocks refuel docked ships from it. Fill with fuel canisters (right-click), right-click empty-handed for the amount. |
| Block states | level 0-4 (0 = empty, else ceil(fuel x 4 / 4000)). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/fuel_storage_tank_0.json`, `assets/starhaven/models/block/fuel_storage_tank_1.json`, `assets/starhaven/models/block/fuel_storage_tank_2.json`, `assets/starhaven/models/block/fuel_storage_tank_3.json`, `assets/starhaven/models/block/fuel_storage_tank_4.json` |
| Current textures | `assets/starhaven/textures/block/fuel_storage_tank_side_0.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_top.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_bottom.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_side_1.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_side_2.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_side_3.png` 16x16, `assets/starhaven/textures/block/fuel_storage_tank_side_4.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/fuel_storage_tank/body.json`<br>`assets/starhaven/models/block/machine/fuel_storage_tank/{fluid_l1,fluid_l2,fluid_l3,fluid_l4}.json (one part per state value)`<br>`assets/starhaven/textures/block/machine/fuel_storage_tank_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/fuel_storage_tank.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/fuel_storage_tank.json -> parent starhaven:block/machine/fuel_storage_tank/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | hero: upright capsule tank with domed end caps and band clamps; sight-glass strip showing the orange fuel level in 4 steps; four legs on a base ring; fill valve with orange handwheel; hazard diamond label |
| Inputs / outputs | right-click with fuel: fill; output: docking ports within 8 blocks (no pipe) |
| Transparent parts | sight glass (tint 8) |
| Emissive parts | optional level lamps on the gauge (tint 9) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `fuel_storage_tank/`<br>• `fuel_storage_tank/fuel_storage_tank.bbmodel`<br>• `fuel_storage_tank/fuel_storage_tank.json`<br>• `fuel_storage_tank/fuel_storage_tank_0.png`<br>• `fuel_storage_tank/fuel_storage_tank_preview.png` |
| Rendering today | baked_json (5 cube models); generator `tools/art/generate_textures_stage2.py, tools/art/generate_textures_stage4.py`; code `com/starhaven/block/FuelTankBlock.java`, `com/starhaven/machine/FuelTankBlockEntity.java` |
| Technical limitations | No facing: the gauge must read from every side, or show on two opposite faces |
| Recommended visual direction | Same family as the Oxygen Storage Tank (MACHINES-A) but orange-coded: white capsule, orange bands, steel legs, a sight glass that visibly fills. |
| Animation | level — `fill_level` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fuel_storage_tank)) |

#### Animation and visual states of `starhaven:fuel_storage_tank`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
**Fuel Storage Tank** — class: `level`. Process: `level` 0–4 = fill; right-click with Fuel Canisters pours in, sneak + empty hand draws one canister; a touching Fuel Refinery/Atmospheric Processor fills it.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill_level` | `level_0`, `level_1`, `level_2`, `level_3`, `level_4` | visibility | — | — | step | no | `level` 0–4 | — | block state `level` (synced) — today: new (we write the BER / mapping) | yes |

Also noted by the second machine workstream: Fuel Storage Tank. Classification: **level**. Baked model swaps only (no renderer).

Manifest entry:

```json
{
 "id": "starhaven:fuel_storage_tank",
 "name": "Fuel Storage Tank",
 "kind": "block",
 "category": "industrial",
 "priority": "high",
 "status": "needs_new",
 "spoiler": false,
 "purpose": "Stores 4,000 rocket fuel for nearby docking ports; keeps its fuel on the item.",
 "current": {
  "models": [
   "assets/starhaven/models/block/fuel_storage_tank_0.json",
   "assets/starhaven/models/block/fuel_storage_tank_1.json",
   "assets/starhaven/models/block/fuel_storage_tank_2.json",
   "assets/starhaven/models/block/fuel_storage_tank_3.json",
   "assets/starhaven/models/block/fuel_storage_tank_4.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/fuel_storage_tank_bottom.png",
   "assets/starhaven/textures/block/fuel_storage_tank_side_0.png",
   "assets/starhaven/textures/block/fuel_storage_tank_side_1.png",
   "assets/starhaven/textures/block/fuel_storage_tank_side_2.png",
   "assets/starhaven/textures/block/fuel_storage_tank_side_3.png",
   "assets/starhaven/textures/block/fuel_storage_tank_side_4.png",
   "assets/starhaven/textures/block/fuel_storage_tank_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/fuel_storage_tank.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON `cube_bottom_top` ×5 (`side_0..4`).",
  "generator": "tools/art/generate_odyssey.py, tools/art/generate_textures_stage2.py, tools/art/generate_textures_stage4.py",
  "java": [
   "com/starhaven/block/FuelTankBlock.java",
   "com/starhaven/machine/FuelTankBlockEntity.java"
  ]
 },
 "deliver": {
  "format": "java_block_model",
  "files": [
   "fuel_storage_tank/fuel_storage_tank.bbmodel",
   "fuel_storage_tank/fuel_storage_tank.json",
   "fuel_storage_tank/fuel_storage_tank_0.png",
   "fuel_storage_tank/fuel_storage_tank_preview.png"
  ],
  "final": [
   "assets/starhaven/models/block/machine/fuel_storage_tank/body.json",
   "assets/starhaven/models/block/machine/fuel_storage_tank/level_0.json",
   "assets/starhaven/models/block/machine/fuel_storage_tank/level_1.json",
   "assets/starhaven/models/block/machine/fuel_storage_tank/level_2.json",
   "assets/starhaven/models/block/machine/fuel_storage_tank/level_3.json",
   "assets/starhaven/models/block/machine/fuel_storage_tank/level_4.json",
   "assets/starhaven/textures/block/machine/fuel_storage_tank_<n>.png — texture refs starhaven:block/machine/fuel_storage_tank_<n>"
  ],
  "folder": "fuel_storage_tank/"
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
  "footprint_note": "Single block; the Odyssey interior stacks them two high in rows."
 },
 "orientation": "none",
 "orientation_note": "No facing: the model is the same from all four sides — give it 4-way (or 2-way) symmetry; gauges/sight strips on every side (or on two opposite sides and both others plain).",
 "collision": "Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes.",
 "selection": "same boxes as collision",
 "components": [
  "level strips (hero)",
  "vessel",
  "filler cap + vent",
  "stacking flanges",
  "hero: upright capsule tank with domed end caps and band clamps",
  "sight-glass strip showing the orange fuel level in 4 steps",
  "four legs on a base ring",
  "fill valve with orange handwheel",
  "hazard diamond label"
 ],
 "io": [
  "power: none (not a power conductor)",
  "fuel: from a touching refinery/processor (any side); docking ports nearby draw from it",
  "interaction: canisters right-click",
  "right-click with fuel: fill",
  "output: docking ports within 8 blocks (no pipe)"
 ],
 "transparent": [
  "sight strip glass",
  "sight glass (tint 8)"
 ],
 "emissive": [
  "optional level lamps on the gauge (tint 9)"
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
    "name": "fill_level",
    "groups": [
     "level_0",
     "level_1",
     "level_2",
     "level_3",
     "level_4"
    ],
    "pivot": null,
    "type": "visibility",
    "duration_ticks": null,
    "speed": "step",
    "loop": false,
    "on": "`level` 0–4",
    "off": "—",
    "source": "block state `level` (synced)",
    "implementation": "new (we write the BER / mapping)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "Must stack vertically and abut horizontally (Odyssey tank farm).",
  "Drawn as a full cube today, so it may occlude; a non-full model needs `noOcclusion()` or a matching occlusion shape (Stage 7J: `tools/check/check_occlusion.py` flags it after runGametest).",
  "No facing: the gauge must read from every side, or show on two opposite faces"
 ],
 "direction": "Fuel depot: white vessel with orange bands and hazard stripes at the caps.",
 "spec_doc": "docs/assets/MACHINE_SPECIFICATIONS.md#starhaven:fuel_storage_tank",
 "also_reviewed_as": "station_component",
 "spec_doc_secondary": "machines_b",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:fuel_storage_tank"
}
```

## Reference files

- `reference/assets/starhaven/models/block/water_extractor.json`
- `reference/assets/starhaven/models/block/water_extractor_on.json`
- `reference/assets/starhaven/textures/block/water_extractor_front.png`
- `reference/assets/starhaven/textures/block/water_extractor_front_on.png`
- `reference/assets/starhaven/textures/block/water_extractor_side.png`
- `reference/assets/starhaven/textures/block/water_extractor_top.png`
- `reference/com/starhaven/block/MachineBlock.java`
- `reference/com/starhaven/machine/WaterExtractorBlockEntity.java`
- `reference/assets/starhaven/blockstates/water_extractor.json`
- `reference/assets/starhaven/models/block/atmospheric_processor.json`
- `reference/assets/starhaven/models/block/atmospheric_processor_on.json`
- `reference/assets/starhaven/textures/block/atmospheric_processor_front.png`
- `reference/assets/starhaven/textures/block/atmospheric_processor_front_on.png`
- `reference/assets/starhaven/textures/block/atmospheric_processor_side.png`
- `reference/assets/starhaven/textures/block/atmospheric_processor_top.png`
- `reference/com/starhaven/block/MachineBlock.java`
- `reference/com/starhaven/machine/AtmosphericProcessorBlockEntity.java`
- `reference/assets/starhaven/blockstates/atmospheric_processor.json`
- `reference/assets/starhaven/models/block/fuel_refinery.json`
- `reference/assets/starhaven/models/block/fuel_refinery_on.json`
- `reference/assets/starhaven/textures/block/fuel_refinery_front.png`
- `reference/assets/starhaven/textures/block/fuel_refinery_front_on.png`
- `reference/assets/starhaven/textures/block/fuel_refinery_side.png`
- `reference/assets/starhaven/textures/block/fuel_refinery_top.png`
- `reference/com/starhaven/block/MachineBlock.java`
- `reference/com/starhaven/machine/FuelRefineryBlockEntity.java`
- `reference/assets/starhaven/blockstates/fuel_refinery.json`
- `reference/assets/starhaven/models/block/fuel_storage_tank_0.json`
- `reference/assets/starhaven/models/block/fuel_storage_tank_1.json`
- `reference/assets/starhaven/models/block/fuel_storage_tank_2.json`
- `reference/assets/starhaven/models/block/fuel_storage_tank_3.json`
- `reference/assets/starhaven/models/block/fuel_storage_tank_4.json`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_bottom.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_side_0.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_side_1.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_side_2.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_side_3.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_side_4.png`
- `reference/assets/starhaven/textures/block/fuel_storage_tank_top.png`
- `reference/com/starhaven/block/FuelTankBlock.java`
- `reference/com/starhaven/machine/FuelTankBlockEntity.java`
- `reference/assets/starhaven/blockstates/fuel_storage_tank.json`
