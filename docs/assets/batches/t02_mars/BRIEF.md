# Starhaven asset batch `t02_mars`

Made 2026-12-06 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:mars_regolith starhaven:mars_dust starhaven:mars_rock starhaven:mars_basalt starhaven:layered_sediment starhaven:ferric_clay starhaven:volcanic_cinder starhaven:polar_ice starhaven:subsurface_ice --name t02_mars --out docs/assets/batches --notes docs/assets/batches/notes/t02_mars.md --attach docs/screenshots/stage3_5/terrain_plains.jpg --attach docs/screenshots/stage3_5/terrain_canyons.jpg --attach docs/screenshots/stage3_5/terrain_polar.jpg --attach docs/screenshots/stage3_5/terrain_volcanic.jpg -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:mars_regolith` | Martian Regolith | texture_block | terrain | high | needs_improvement | `png_texture` |
| 2 | `starhaven:mars_dust` | Martian Dust | texture_block | terrain | high | needs_improvement | `png_texture` |
| 3 | `starhaven:mars_rock` | Martian Rock | texture_block | terrain | high | needs_improvement | `png_texture` |
| 4 | `starhaven:mars_basalt` | Martian Basalt | texture_block | terrain | medium | needs_improvement | `png_texture` |
| 5 | `starhaven:layered_sediment` | Layered Sediment | texture_block | terrain | high | needs_improvement | `png_texture` |
| 6 | `starhaven:ferric_clay` | Ferric Clay | texture_block | terrain | medium | needs_improvement | `png_texture` |
| 7 | `starhaven:volcanic_cinder` | Volcanic Cinder | texture_block | terrain | medium | needs_improvement | `png_texture` |
| 8 | `starhaven:polar_ice` | Polar Ice | texture_block | terrain | medium | needs_improvement | `png_texture` |
| 9 | `starhaven:subsurface_ice` | Subsurface Ice | texture_block | terrain | medium | needs_improvement | `png_texture` |

## Delivery checklist

Put everything in **one folder named `t02_mars`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:mars_regolith`: `mars_regolith/mars_regolith_bottom.png`, `mars_regolith/mars_regolith_side.png`, `mars_regolith/mars_regolith_top.png`
- `starhaven:mars_dust`: `mars_dust/mars_dust_side.png`, `mars_dust/mars_dust_top.png`, `mars_dust/mars_dust_top_b.png`
- `starhaven:mars_rock`: `mars_rock/mars_rock.png`
- `starhaven:mars_basalt`: `mars_basalt/mars_basalt_side.png`, `mars_basalt/mars_basalt_top.png`
- `starhaven:layered_sediment`: `layered_sediment/layered_sediment_side.png`, `layered_sediment/layered_sediment_side_b.png`, `layered_sediment/layered_sediment_top.png`
- `starhaven:ferric_clay`: `ferric_clay/ferric_clay.png`
- `starhaven:volcanic_cinder`: `volcanic_cinder/volcanic_cinder.png`
- `starhaven:polar_ice`: `polar_ice/polar_ice_side.png`, `polar_ice/polar_ice_top.png`
- `starhaven:subsurface_ice`: `subsurface_ice/subsurface_ice.png`

Block textures (`png_texture`): only the PNGs listed (same file names as today; an animated file with its `.png.mcmeta`), no `.bbmodel`, no model JSON. A revision replaces the files in place with a short `CHANGES_r2.md` in the block's folder saying what changed.


## Notes for this batch

**The player's request (verbatim, 2026-12-06):** "remake all the block textures in the mod not just tech all the textures like the moon and all that"

Until now only machines were being remade; this batch is part of remaking **every block texture**: the ground, rock, ice, plants and building blocks of every world.

**This batch: Mars** (9 blocks, 17 files). Mars is the second world and the first big one (six regions). Today its blocks are clean but plain: flat dust with faint stripes, a regolith side whose horizontal bands show as stripes when stacked, basalt that looks like brick columns, ice that looks like a stamped decal. Aim: wind-worked dust ripples, gritty rust regolith, blocky red rock, warm-black basalt, canyon walls of layered sediment that read as strata from far away, and polar ice dusted with rust. `mars_dust` and `layered_sediment` have **two** random variants each: make them differ in detail but not in brightness, so fields do not checkerboard.

**Direction for Mars:** Every Mars block shares one rust family; difference is value and texture, not hue jumps. Dust is the softest surface (fine ripples), regolith grittier, rock blockier, basalt darkest. Layered sediment reads as horizontal strata from far away (canyon walls). Ice is the only cold colour and still carries some rust dust.

**Start with** (they cover the most ground): `layered_sediment`, `mars_dust`, `mars_regolith`, `mars_rock`.

**How to look at today's textures:** `reference/contact_sheet_t02_mars.png` shows every file of this batch at 6 x (nearest neighbour) with a 3 x 3 tiled preview of each tiling texture; the current PNGs are in `reference/assets/starhaven/textures/block/`; in-game screenshots of the worlds are in `reference/attached/`.

**Deliver** one folder per block with exactly the files its section lists (same names). We validate them, put them in the game and send back screenshots of the world with your textures.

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

<!-- shared block of docs/assets/TEXTURE_SPECIFICATIONS.md -->
#### Rules for every block texture

- **Same files, same places.** Deliver exactly the PNGs listed under each block (same file names; they go back to the same paths). The models are not touched: a texture can only change how the block's faces look.
- **16 x 16** per face (a file that is larger today keeps its size). Animated files are vertical strips of square frames with a `.png.mcmeta` beside them.
- **Deliberate pixel art**, light from the top-left: shapes built from runs and clusters of texels with a lit edge and a shaded edge. **No noise, no random speckle, no filters, no photo sources, no recolours of vanilla or any other game's textures, no copied assets.** About 8-24 colours per 16 x 16 is typical for terrain.
- **Tiling classes** (column "tiling"): `seamless` = tiles with itself on every edge (a field of it shows no grid); `seamless_x` = tiles side by side (left/right edges match); the top edge meets the block's top face (a turf or crust band), the bottom edge the block below; `framed` = a panel with its own frame or joints: placed in a wall or floor, the frames line up (edges meet cleanly, no half-joints); `single` = a one-off sprite or state face, never tiled (cut-out plants, crops, mechanisms).
- **Alpha classes** (column "alpha"): `opaque` = every texel opaque (alpha 255); `cutout` = texels fully opaque or fully clear (alpha 0 or 255): cut-out render layer; `translucent` = semi-transparent texels allowed (translucent render layer: glass, ice, cloud).
- **Landscape share** (how calm it must be): `dominant` = covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast; `common` = large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed; `accent` = small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette; `rare` = rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away; `structure` = built structures the player explores (derelicts, stations, ruins): framed panels that line up into walls and floors; `interior` = indoor or player-built surfaces (habitats, the Odyssey, farms and trays): clean and readable, consistent with the machines beside them.
- **Today's numbers** (per file): colours = distinct colours; isolated = share of texels unlike all four neighbours (speckle; hand-drawn terrain sits around 0.05-0.25); contrast = spread of brightness (0-255); seam x, y = brightness step across the wrap edge divided by the step inside (about 1 tiles smoothly, above 2 shows a grid). "Same drawing as" = the brightness pattern correlates at r >= 0.9 with another file: a recolour.
- **A world reads as one family**: each world's palette block below gives the ramps; its ground, rock and plants share them. Neighbouring blocks listed under "must read well next to" are drawn in the same batch or an earlier one: put them side by side before delivering.
- Glowing blocks have **no emissive overlay**: their light level comes from the block; draw the glow into the texture.
- Deliver a preview of your own if you like (`<block>/<block>_preview.png`, optional): a 3 x 3 field of the texture, or the block in context.

#### Mars: mood and palette

*Sol.* The rust world. Dusty rose-orange days fading to butterscotch at the horizon, cold blue sunsets, dust storms that swallow the sky. Six regions: plains, canyons (layered walls), highlands, polar caps, volcanic fields and dust basins. It should feel dry, old and wind-worked.

| role | colour |
|---|---|
| dust (butterscotch) | `d49a6a` |
| regolith (rust orange) | `b5643a` |
| regolith shadow | `8a4428` |
| rock (red-brown) | `6e3a2a` |
| basalt (warm black) | `2e2624` |
| sediment (ochre bands) | `c88a4a` |
| polar ice (dusty white) | `eef2f4` |
| cinder glow (sparingly) | `f08a24` |

**Rules for this world:** Every Mars block shares one rust family; difference is value and texture, not hue jumps. Dust is the softest surface (fine ripples), regolith grittier, rock blockier, basalt darkest. Layered sediment reads as horizontal strata from far away (canyon walls). Ice is the only cold colour and still carries some rust dust.

In-game screenshots of today's look: `terrain_plains.jpg`, `terrain_canyons.jpg`, `terrain_polar.jpg`, `terrain_volcanic.jpg` (in a batch: `reference/attached/`).

## Asset specifications

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:mars_regolith

**Martian Regolith** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Regolith: rust-orange soil, the ground of Mars.
- **Where the player meets it:** The top layer of the plains, highlands and canyons; what the player walks on most on Mars.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_dust`, `mars_rock`, `ferric_clay`, `layered_sediment`, `mars_basalt`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Top: orange with dark blobs in a regular spacing; side: horizontal stripes that line up into bars when stacked (seam_y 7.6 measured); bottom almost a flat fill.
- **Direction:** Gritty rust soil with small stones and wind-scoured texture, seamless; the side shows the soil grading into rock; the bottom is the darker, damp-looking underside.

Files (deliver as `mars_regolith/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_regolith_bottom.png` | down | 16x16 | opaque | seamless | — | 6 / 0.04 / 4.9 / 0.0, 0.0 |
| `mars_regolith_side.png` | sides | 16x16 | opaque | seamless_x | — | 11 / 0.06 / 13.7 / 0.0, 7.59 |
| `mars_regolith_top.png` | up | 16x16 | opaque | seamless | — | 9 / 0.08 / 15.7 / 0.75, 1.28 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:mars_regolith",
 "name": "Martian Regolith",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Martian Regolith: rust-orange soil, the ground of Mars.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "dominant",
 "where": "The top layer of the plains, highlands and canyons; what the player walks on most on Mars.",
 "reads_with": [
  "mars_dust",
  "mars_rock",
  "ferric_clay",
  "layered_sediment",
  "mars_basalt"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/mars_regolith.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/mars_regolith_bottom.png",
   "assets/starhaven/textures/block/mars_regolith_side.png",
   "assets/starhaven/textures/block/mars_regolith_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/mars_regolith.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube with its own top/bottom. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "mars_regolith/mars_regolith_bottom.png",
   "mars_regolith/mars_regolith_side.png",
   "mars_regolith/mars_regolith_top.png"
  ],
  "final": [
   "assets/starhaven/textures/block/mars_regolith_bottom.png",
   "assets/starhaven/textures/block/mars_regolith_side.png",
   "assets/starhaven/textures/block/mars_regolith_top.png"
  ],
  "folder": "mars_regolith/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "mars_regolith_bottom.png": {
    "path": "assets/starhaven/textures/block/mars_regolith_bottom.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "down"
    ],
    "frames": 1,
    "today": {
     "colours": 6,
     "isolated": 0.04,
     "contrast": 4.9,
     "seam_x": 0.0,
     "seam_y": 0.0
    }
   },
   "mars_regolith_side.png": {
    "path": "assets/starhaven/textures/block/mars_regolith_side.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless_x",
    "faces": [
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 11,
     "isolated": 0.06,
     "contrast": 13.7,
     "seam_x": 0.0,
     "seam_y": 7.59
    }
   },
   "mars_regolith_top.png": {
    "path": "assets/starhaven/textures/block/mars_regolith_top.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up"
    ],
    "frames": 1,
    "today": {
     "colours": 9,
     "isolated": 0.08,
     "contrast": 15.7,
     "seam_x": 0.75,
     "seam_y": 1.28
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Top: orange with dark blobs in a regular spacing; side: horizontal stripes that line up into bars when stacked (seam_y 7.6 measured); bottom almost a flat fill.",
 "direction": "Gritty rust soil with small stones and wind-scoured texture, seamless; the side shows the soil grading into rock; the bottom is the darker, damp-looking underside.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:mars_regolith"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:mars_dust

**Martian Dust** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Dust: soft butterscotch dust in drifts and basins.
- **Where the player meets it:** The dust basins and drifts on top of the plains; two random variants of the top.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_regolith`, `mars_rock`, `layered_sediment`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Pale stripes of nearly one colour; the side is a 3-colour fill. Measured: `mars_dust_side.png` shows a horizontal seam when tiled (2.52 x the inner step).
- **Direction:** Fine wind ripples (curved, irregular, not parallel stripes), very calm; the two top variants differ in ripple layout but not brightness. Lighter than regolith.

Files (deliver as `mars_dust/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_dust_side.png` | down, sides | 16x16 | opaque | seamless | — | 3 / 0.0 / 5.9 / 0.61, 2.52 |
| `mars_dust_top.png` | up | 16x16 | opaque | seamless | — | 5 / 0.03 / 8.5 / 0.46, 0.25 |
| `mars_dust_top_b.png` | up | 16x16 | opaque | seamless | — | 5 / 0.03 / 8.4 / 0.48, 0.81 |

- The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.
- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:mars_dust",
 "name": "Martian Dust",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Martian Dust: soft butterscotch dust in drifts and basins.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "dominant",
 "where": "The dust basins and drifts on top of the plains; two random variants of the top.",
 "reads_with": [
  "mars_regolith",
  "mars_rock",
  "layered_sediment"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/mars_dust.json",
   "assets/starhaven/models/block/mars_dust_b.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/mars_dust_side.png",
   "assets/starhaven/textures/block/mars_dust_top.png",
   "assets/starhaven/textures/block/mars_dust_top_b.png"
  ],
  "blockstate": "assets/starhaven/blockstates/mars_dust.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube with its own top/bottom. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "mars_dust/mars_dust_side.png",
   "mars_dust/mars_dust_top.png",
   "mars_dust/mars_dust_top_b.png"
  ],
  "final": [
   "assets/starhaven/textures/block/mars_dust_side.png",
   "assets/starhaven/textures/block/mars_dust_top.png",
   "assets/starhaven/textures/block/mars_dust_top_b.png"
  ],
  "folder": "mars_dust/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "mars_dust_side.png": {
    "path": "assets/starhaven/textures/block/mars_dust_side.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "down",
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 3,
     "isolated": 0.0,
     "contrast": 5.9,
     "seam_x": 0.61,
     "seam_y": 2.52
    }
   },
   "mars_dust_top.png": {
    "path": "assets/starhaven/textures/block/mars_dust_top.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up"
    ],
    "frames": 1,
    "today": {
     "colours": 5,
     "isolated": 0.03,
     "contrast": 8.5,
     "seam_x": 0.46,
     "seam_y": 0.25
    }
   },
   "mars_dust_top_b.png": {
    "path": "assets/starhaven/textures/block/mars_dust_top_b.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up"
    ],
    "frames": 1,
    "today": {
     "colours": 5,
     "isolated": 0.03,
     "contrast": 8.4,
     "seam_x": 0.48,
     "seam_y": 0.81
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Pale stripes of nearly one colour; the side is a 3-colour fill.",
 "direction": "Fine wind ripples (curved, irregular, not parallel stripes), very calm; the two top variants differ in ripple layout but not brightness. Lighter than regolith.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:mars_dust"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:mars_rock

**Martian Rock** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **dominant**

- **What it is:** Martian Rock: the red-brown bedrock of Mars.
- **Where the player meets it:** Under the soil everywhere, cliffs, hoodoos and arches, caves; host of the Mars ores.
- **How much of the view it fills:** dominant: covers whole landscapes (the ground of the world for kilometres, seen from orbit-drop height and underfoot): calm and seamless, no feature that repeats visibly in a 3 x 3 field, low contrast.
- **Must read well next to:** `mars_regolith`, `mars_basalt`, `layered_sediment`, `mars_copper_ore`, `mars_redstone_ore`, `hematite_ore`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Blocky cells with dark outlines like brown cobblestone.
- **Direction:** Massive rust-brown rock with fractures and a few embedded pebbles; leave space for ores.

Files (deliver as `mars_rock/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_rock.png` | all | 16x16 | opaque | seamless | — | 8 / 0.1 / 16.0 / 0.65, 1.02 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:mars_rock",
 "name": "Martian Rock",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Martian Rock: the red-brown bedrock of Mars.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "dominant",
 "where": "Under the soil everywhere, cliffs, hoodoos and arches, caves; host of the Mars ores.",
 "reads_with": [
  "mars_regolith",
  "mars_basalt",
  "layered_sediment",
  "mars_copper_ore",
  "mars_redstone_ore",
  "hematite_ore"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/mars_rock.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/mars_rock.png"
  ],
  "blockstate": "assets/starhaven/blockstates/mars_rock.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube, one texture on all six faces. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "mars_rock/mars_rock.png"
  ],
  "final": [
   "assets/starhaven/textures/block/mars_rock.png"
  ],
  "folder": "mars_rock/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "mars_rock.png": {
    "path": "assets/starhaven/textures/block/mars_rock.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "all"
    ],
    "frames": 1,
    "today": {
     "colours": 8,
     "isolated": 0.1,
     "contrast": 16.0,
     "seam_x": 0.65,
     "seam_y": 1.02
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Blocky cells with dark outlines like brown cobblestone.",
 "direction": "Massive rust-brown rock with fractures and a few embedded pebbles; leave space for ores.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:mars_rock"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:mars_basalt

**Martian Basalt** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **common**

- **What it is:** Martian Basalt: dark volcanic rock of the volcanic region.
- **Where the player meets it:** Volcanic fields and the lower canyon walls; columnar where exposed.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_rock`, `volcanic_cinder`, `mars_regolith`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** The side looks like dark bricks (vertical rectangles in rows).
- **Direction:** Warm black basalt; the side reads as columnar jointing (vertical, irregular), the top as hexagon-ish column ends.

Files (deliver as `mars_basalt/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `mars_basalt_side.png` | sides | 16x16 | opaque | seamless_x | — | 5 / 0.04 / 15.6 / 1.1, 0.0 |
| `mars_basalt_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.05 / 21.7 / 0.75, 1.51 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:mars_basalt",
 "name": "Martian Basalt",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "medium",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Martian Basalt: dark volcanic rock of the volcanic region.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "common",
 "where": "Volcanic fields and the lower canyon walls; columnar where exposed.",
 "reads_with": [
  "mars_rock",
  "volcanic_cinder",
  "mars_regolith"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/mars_basalt.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/mars_basalt_side.png",
   "assets/starhaven/textures/block/mars_basalt_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/mars_basalt.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube with its own top/bottom. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "mars_basalt/mars_basalt_side.png",
   "mars_basalt/mars_basalt_top.png"
  ],
  "final": [
   "assets/starhaven/textures/block/mars_basalt_side.png",
   "assets/starhaven/textures/block/mars_basalt_top.png"
  ],
  "folder": "mars_basalt/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "mars_basalt_side.png": {
    "path": "assets/starhaven/textures/block/mars_basalt_side.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless_x",
    "faces": [
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 5,
     "isolated": 0.04,
     "contrast": 15.6,
     "seam_x": 1.1,
     "seam_y": 0.0
    }
   },
   "mars_basalt_top.png": {
    "path": "assets/starhaven/textures/block/mars_basalt_top.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up",
     "down"
    ],
    "frames": 1,
    "today": {
     "colours": 4,
     "isolated": 0.05,
     "contrast": 21.7,
     "seam_x": 0.75,
     "seam_y": 1.51
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "The side looks like dark bricks (vertical rectangles in rows).",
 "direction": "Warm black basalt; the side reads as columnar jointing (vertical, irregular), the top as hexagon-ish column ends.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:mars_basalt"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:layered_sediment

**Layered Sediment** · terrain · Mars · batch `t02_mars` (Mars) · priority **high** · landscape share **common**

- **What it is:** Layered Sediment: banded sedimentary rock of the canyons.
- **Where the player meets it:** Canyon walls and arches: whole cliffs of it. Two random side variants.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_rock`, `mars_regolith`, `mars_dust`, `ferric_clay`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Soft ochre bands; fine, but the bands are too uniform to read as strata from far away.
- **Direction:** Strong horizontal strata in ochre, tan and rust that read from 50 blocks; seamless left-right, the band layout of the two variants offset so a cliff does not look striped like a flag.

Files (deliver as `layered_sediment/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `layered_sediment_side.png` | sides | 16x16 | opaque | seamless | — | 8 / 0.04 / 12.0 / 0.81, 0.95 |
| `layered_sediment_side_b.png` | sides | 16x16 | opaque | seamless | — | 8 / 0.04 / 11.5 / 0.54, 1.1 |
| `layered_sediment_top.png` | up, down | 16x16 | opaque | seamless | — | 3 / 0.0 / 6.1 / 0.43, 0.0 |

- The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.
- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:layered_sediment",
 "name": "Layered Sediment",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Layered Sediment: banded sedimentary rock of the canyons.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "common",
 "where": "Canyon walls and arches: whole cliffs of it. Two random side variants.",
 "reads_with": [
  "mars_rock",
  "mars_regolith",
  "mars_dust",
  "ferric_clay"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/layered_sediment.json",
   "assets/starhaven/models/block/layered_sediment_b.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/layered_sediment_side.png",
   "assets/starhaven/textures/block/layered_sediment_side_b.png",
   "assets/starhaven/textures/block/layered_sediment_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/layered_sediment.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube with its own top/bottom. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "layered_sediment/layered_sediment_side.png",
   "layered_sediment/layered_sediment_side_b.png",
   "layered_sediment/layered_sediment_top.png"
  ],
  "final": [
   "assets/starhaven/textures/block/layered_sediment_side.png",
   "assets/starhaven/textures/block/layered_sediment_side_b.png",
   "assets/starhaven/textures/block/layered_sediment_top.png"
  ],
  "folder": "layered_sediment/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "layered_sediment_side.png": {
    "path": "assets/starhaven/textures/block/layered_sediment_side.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 8,
     "isolated": 0.04,
     "contrast": 12.0,
     "seam_x": 0.81,
     "seam_y": 0.95
    }
   },
   "layered_sediment_side_b.png": {
    "path": "assets/starhaven/textures/block/layered_sediment_side_b.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 8,
     "isolated": 0.04,
     "contrast": 11.5,
     "seam_x": 0.54,
     "seam_y": 1.1
    }
   },
   "layered_sediment_top.png": {
    "path": "assets/starhaven/textures/block/layered_sediment_top.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up",
     "down"
    ],
    "frames": 1,
    "today": {
     "colours": 3,
     "isolated": 0.0,
     "contrast": 6.1,
     "seam_x": 0.43,
     "seam_y": 0.0
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "The blockstate picks between several models at random (variants such as `_b`): every variant file is delivered and all of them must tile with each other.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Soft ochre bands; fine, but the bands are too uniform to read as strata from far away.",
 "direction": "Strong horizontal strata in ochre, tan and rust that read from 50 blocks; seamless left-right, the band layout of the two variants offset so a cliff does not look striped like a flag.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:layered_sediment"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:ferric_clay

**Ferric Clay** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **accent**

- **What it is:** Ferric Clay: iron-rich red clay of the plains.
- **Where the player meets it:** Beds in the plains near water ice; research material.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mars_regolith`, `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Flat red with a few lines: almost a solid colour.
- **Direction:** Smooth, slightly glossy brick-red clay with drying cracks; redder and smoother than regolith.

Files (deliver as `ferric_clay/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `ferric_clay.png` | all | 16x16 | opaque | seamless | — | 7 / 0.02 / 7.4 / 0.11, 0.0 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:ferric_clay",
 "name": "Ferric Clay",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "medium",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Ferric Clay: iron-rich red clay of the plains.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "accent",
 "where": "Beds in the plains near water ice; research material.",
 "reads_with": [
  "mars_regolith",
  "mars_rock"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/ferric_clay.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/ferric_clay.png"
  ],
  "blockstate": "assets/starhaven/blockstates/ferric_clay.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube, one texture on all six faces. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "ferric_clay/ferric_clay.png"
  ],
  "final": [
   "assets/starhaven/textures/block/ferric_clay.png"
  ],
  "folder": "ferric_clay/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "ferric_clay.png": {
    "path": "assets/starhaven/textures/block/ferric_clay.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "all"
    ],
    "frames": 1,
    "today": {
     "colours": 7,
     "isolated": 0.02,
     "contrast": 7.4,
     "seam_x": 0.11,
     "seam_y": 0.0
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Flat red with a few lines: almost a solid colour.",
 "direction": "Smooth, slightly glossy brick-red clay with drying cracks; redder and smoother than regolith.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:ferric_clay"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:volcanic_cinder

**Volcanic Cinder** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **accent**

- **What it is:** Volcanic Cinder: loose glassy cinder of the volcanic region.
- **Where the player meets it:** Volcanic fields round the vents and the hematite beds.
- **How much of the view it fills:** accent: small features seen up close (outcrops, vents, glowing plants, lamps): may be bold, still in its world's palette.
- **Must read well next to:** `mars_basalt`, `mars_rock`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Dark with orange dots evenly spread: reads as glowing embers everywhere.
- **Direction:** Porous dark red-black cinder grains, an occasional dull orange glint; not glowing.

Files (deliver as `volcanic_cinder/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `volcanic_cinder.png` | all | 16x16 | opaque | seamless | — | 8 / 0.16 / 18.7 / 0.88, 0.0 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:volcanic_cinder",
 "name": "Volcanic Cinder",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "medium",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Volcanic Cinder: loose glassy cinder of the volcanic region.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "accent",
 "where": "Volcanic fields round the vents and the hematite beds.",
 "reads_with": [
  "mars_basalt",
  "mars_rock"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/volcanic_cinder.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/volcanic_cinder.png"
  ],
  "blockstate": "assets/starhaven/blockstates/volcanic_cinder.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube, one texture on all six faces. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "volcanic_cinder/volcanic_cinder.png"
  ],
  "final": [
   "assets/starhaven/textures/block/volcanic_cinder.png"
  ],
  "folder": "volcanic_cinder/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "volcanic_cinder.png": {
    "path": "assets/starhaven/textures/block/volcanic_cinder.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "all"
    ],
    "frames": 1,
    "today": {
     "colours": 8,
     "isolated": 0.16,
     "contrast": 18.7,
     "seam_x": 0.88,
     "seam_y": 0.0
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Dark with orange dots evenly spread: reads as glowing embers everywhere.",
 "direction": "Porous dark red-black cinder grains, an occasional dull orange glint; not glowing.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:volcanic_cinder"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:polar_ice

**Polar Ice** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **common**

- **What it is:** Polar Ice: the ice of the Martian polar caps (also in Mercury's shadowed craters).
- **Where the player meets it:** The polar region's caps and glacier caves; small deposits in Mercury's polar craters.
- **How much of the view it fills:** common: large patches (biome floors, cliffs, forests, sea beds): seamless and calm, a little more character allowed.
- **Must read well next to:** `mars_regolith`, `subsurface_ice`, `mars_rock`.
- **Shape:** full cube with its own top/bottom. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Top almost plain white; side white with brown stripes that tile into bars.
- **Direction:** Dusty white ice with wind-polished swirls; the side shows annual layers of ice and rust dust, irregular so a stacked wall does not stripe.

Files (deliver as `polar_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `polar_ice_side.png` | sides | 16x16 | opaque | seamless_x | — | 7 / 0.03 / 33.9 / 0.0, 3.35 |
| `polar_ice_top.png` | up, down | 16x16 | opaque | seamless | — | 4 / 0.03 / 8.2 / 1.46, 1.7 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:polar_ice",
 "name": "Polar Ice",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "medium",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Polar Ice: the ice of the Martian polar caps (also in Mercury's shadowed craters).",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "common",
 "where": "The polar region's caps and glacier caves; small deposits in Mercury's polar craters.",
 "reads_with": [
  "mars_regolith",
  "subsurface_ice",
  "mars_rock"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/polar_ice.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/polar_ice_side.png",
   "assets/starhaven/textures/block/polar_ice_top.png"
  ],
  "blockstate": "assets/starhaven/blockstates/polar_ice.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube with its own top/bottom. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py, tools/art/generate_textures_stage4_worlds.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "polar_ice/polar_ice_side.png",
   "polar_ice/polar_ice_top.png"
  ],
  "final": [
   "assets/starhaven/textures/block/polar_ice_side.png",
   "assets/starhaven/textures/block/polar_ice_top.png"
  ],
  "folder": "polar_ice/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "polar_ice_side.png": {
    "path": "assets/starhaven/textures/block/polar_ice_side.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless_x",
    "faces": [
     "sides"
    ],
    "frames": 1,
    "today": {
     "colours": 7,
     "isolated": 0.03,
     "contrast": 33.9,
     "seam_x": 0.0,
     "seam_y": 3.35
    }
   },
   "polar_ice_top.png": {
    "path": "assets/starhaven/textures/block/polar_ice_top.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "up",
     "down"
    ],
    "frames": 1,
    "today": {
     "colours": 4,
     "isolated": 0.03,
     "contrast": 8.2,
     "seam_x": 1.46,
     "seam_y": 1.7
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Top almost plain white; side white with brown stripes that tile into bars.",
 "direction": "Dusty white ice with wind-polished swirls; the side shows annual layers of ice and rust dust, irregular so a stacked wall does not stripe.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:polar_ice"
}
```

<!-- from docs/assets/TEXTURE_SPECIFICATIONS.md -->
### starhaven:subsurface_ice

**Subsurface Ice** · terrain · Mars · batch `t02_mars` (Mars) · priority **medium** · landscape share **rare**

- **What it is:** Subsurface Ice: ice lenses in the Martian soil.
- **Where the player meets it:** Under the plains, highlands and dust basins; glacier caves. Mined for water.
- **How much of the view it fills:** rare: rare finds the player looks for (ores, crystals, saplings): must be spotted from a few blocks away.
- **Must read well next to:** `mars_regolith`, `mars_rock`, `polar_ice`.
- **Shape:** full cube, one texture on all six faces. No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).
- **Today:** Blue blobs stamped on brown in a regular grid.
- **Direction:** Rust soil with veins and lenses of blue-white ice, irregular, granular.

Files (deliver as `subsurface_ice/<file>`; final path `assets/starhaven/textures/block/<file>`):

| file | faces | size | alpha | tiling | animation | today: colours / isolated / contrast / seam x, y |
|---|---|---|---|---|---|---|
| `subsurface_ice.png` | all | 16x16 | opaque | seamless | — | 13 / 0.14 / 60.9 / 0.48, 0.37 |

- Random rotation: the top (and the sides, which swap with it) appear in four rotations.

Manifest entry:

```json
{
 "id": "starhaven:subsurface_ice",
 "name": "Subsurface Ice",
 "kind": "texture_block",
 "category": "terrain",
 "priority": "medium",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Subsurface Ice: ice lenses in the Martian soil.",
 "world": "mars",
 "batch": "t02_mars",
 "coverage": "rare",
 "where": "Under the plains, highlands and dust basins; glacier caves. Mined for water.",
 "reads_with": [
  "mars_regolith",
  "mars_rock",
  "polar_ice"
 ],
 "current": {
  "models": [
   "assets/starhaven/models/block/subsurface_ice.json"
  ],
  "textures": [
   "assets/starhaven/textures/block/subsurface_ice.png"
  ],
  "blockstate": "assets/starhaven/blockstates/subsurface_ice.json",
  "renderer": "baked_json",
  "renderer_note": "baked JSON block model(s): full cube, one texture on all six faces. Textures only change; models stay.",
  "generator": "tools/art/generate_textures_stage3.py"
 },
 "deliver": {
  "format": "png_texture",
  "files": [
   "subsurface_ice/subsurface_ice.png"
  ],
  "final": [
   "assets/starhaven/textures/block/subsurface_ice.png"
  ],
  "folder": "subsurface_ice/"
 },
 "orientation": "none",
 "orientation_note": "No facing; the blockstate turns the model randomly (y 0/90/180/270) to break up repeats: the texture must look right in any rotation (no directional detail except the top-left light).",
 "transparent": [
  "every texel opaque (alpha 255)"
 ],
 "emissive": [
  "none"
 ],
 "texture": {
  "px_per_block": 16,
  "files": {
   "subsurface_ice.png": {
    "path": "assets/starhaven/textures/block/subsurface_ice.png",
    "size": [
     16,
     16
    ],
    "alpha": "opaque",
    "tiling": "seamless",
    "faces": [
     "all"
    ],
    "frames": 1,
    "today": {
     "colours": 13,
     "isolated": 0.14,
     "contrast": 60.9,
     "seam_x": 0.48,
     "seam_y": 0.37
    }
   }
  }
 },
 "limitations": [
  "Same file names and paths as today: the block models reference them as `starhaven:block/<name>` and the models are not changed by this batch (deliver every file listed, nothing else).",
  "Size per file as listed (16 x 16 unless the file is larger today); a block texture is never scaled.",
  "Random rotation: the top (and the sides, which swap with it) appear in four rotations."
 ],
 "problems": "Blue blobs stamped on brown in a regular grid.",
 "direction": "Rust soil with veins and lenses of blue-white ice, irregular, granular.",
 "spec_doc": "docs/assets/TEXTURE_SPECIFICATIONS.md#starhaven:subsurface_ice"
}
```

## Reference files

- `reference/contact_sheet_t02_mars.png`
- `reference/assets/starhaven/models/block/mars_regolith.json`
- `reference/assets/starhaven/textures/block/mars_regolith_bottom.png`
- `reference/assets/starhaven/textures/block/mars_regolith_side.png`
- `reference/assets/starhaven/textures/block/mars_regolith_top.png`
- `reference/assets/starhaven/blockstates/mars_regolith.json`
- `reference/assets/starhaven/models/block/mars_dust.json`
- `reference/assets/starhaven/models/block/mars_dust_b.json`
- `reference/assets/starhaven/textures/block/mars_dust_side.png`
- `reference/assets/starhaven/textures/block/mars_dust_top.png`
- `reference/assets/starhaven/textures/block/mars_dust_top_b.png`
- `reference/assets/starhaven/blockstates/mars_dust.json`
- `reference/assets/starhaven/models/block/mars_rock.json`
- `reference/assets/starhaven/textures/block/mars_rock.png`
- `reference/assets/starhaven/blockstates/mars_rock.json`
- `reference/assets/starhaven/models/block/mars_basalt.json`
- `reference/assets/starhaven/textures/block/mars_basalt_side.png`
- `reference/assets/starhaven/textures/block/mars_basalt_top.png`
- `reference/assets/starhaven/blockstates/mars_basalt.json`
- `reference/assets/starhaven/models/block/layered_sediment.json`
- `reference/assets/starhaven/models/block/layered_sediment_b.json`
- `reference/assets/starhaven/textures/block/layered_sediment_side.png`
- `reference/assets/starhaven/textures/block/layered_sediment_side_b.png`
- `reference/assets/starhaven/textures/block/layered_sediment_top.png`
- `reference/assets/starhaven/blockstates/layered_sediment.json`
- `reference/assets/starhaven/models/block/ferric_clay.json`
- `reference/assets/starhaven/textures/block/ferric_clay.png`
- `reference/assets/starhaven/blockstates/ferric_clay.json`
- `reference/assets/starhaven/models/block/volcanic_cinder.json`
- `reference/assets/starhaven/textures/block/volcanic_cinder.png`
- `reference/assets/starhaven/blockstates/volcanic_cinder.json`
- `reference/assets/starhaven/models/block/polar_ice.json`
- `reference/assets/starhaven/textures/block/polar_ice_side.png`
- `reference/assets/starhaven/textures/block/polar_ice_top.png`
- `reference/assets/starhaven/blockstates/polar_ice.json`
- `reference/assets/starhaven/models/block/subsurface_ice.json`
- `reference/assets/starhaven/textures/block/subsurface_ice.png`
- `reference/assets/starhaven/blockstates/subsurface_ice.json`
- `reference/attached/terrain_plains.jpg`
- `reference/attached/terrain_canyons.jpg`
- `reference/attached/terrain_polar.jpg`
- `reference/attached/terrain_volcanic.jpg`
