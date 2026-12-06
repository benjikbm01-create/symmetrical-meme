# Starhaven asset batch `b16_rover`

Made 2026-12-06 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:rover --name b16_rover --out docs/assets/batches --notes docs/assets/batches/notes/craft_and_vehicles.md --attach docs/screenshots/stage7_vehicles/v7_rover_3p_front.png --attach docs/screenshots/stage7_vehicles/v7_rover_3p_back.png --attach docs/screenshots/stage7_vehicles/v7_rover_drive_first_step_fp.png -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:rover` | Pathfinder Rover | vehicle | vehicles | high | needs_improvement | `bbmodel_entity` |

## Delivery checklist

Put everything in **one folder named `b16_rover`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:rover`: `rover/rover.bbmodel`, `rover/rover.png`, `rover/rover_lights.png`, `rover/rover_preview_front.png`, `rover/rover_preview_side.png`, `rover/rover_preview_top.png`, `rover/rover_preview_three_quarter.png`, `rover/rover_preview_night.png`, `rover/rover_preview_cockpit_eye.png`

Always include the editable `.bbmodel` (textures embedded) where the format has one. A revision of an asset is named `<id>_r2.bbmodel`, `<id>_r3.bbmodel`, … with a short `CHANGES_r2.md` saying what changed.


## Notes for this batch

**What this batch is.** The player asked for every ship and vehicle to be remodelled by you (2026-12-06), after
calling the current Odyssey "ass". There is no separate feedback on this craft yet, so treat the same direction as the
Odyssey batch: a distinctive, readable silhouette instead of a box with details attached, layered plating and depth,
exposed mechanics, believable scale cues (hatches, steps, lights, landing gear), and Starhaven's art style
(TECHNICAL_STANDARDS: clean white/light-grey panels, coloured accents, dark mechanics, lit displays; original work).

The player sits inside this craft: the **cockpit rules in the spec are hard requirements** (clear first-person view
through the glass from every seat, seat positions, eye heights). The current model and in-game screenshots are in
`reference/` so you can see what exists today.

Since Stage 7 spacecraft no longer fly freely: a landed ship hovers at most 3 blocks, slower than walking, and moves
further only by automated pad trips with a launch sequence (countdown, ignition with engines firing while held down,
lift-off, climb, descent burn, touchdown). Engine nozzles and landing gear are seen up close during those moments.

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

<!-- shared block of docs/assets/VEHICLE_SPECIFICATIONS.md -->
### 1. Conventions (include in every batch)

#### 1.1 Units and the delivery frame
| Item | Rule |
|---|---|
| Unit | 1 model unit = 1 texel = 1/16 block ("px") |
| Origin | the entity position: centre of the hitbox bottom = the ground contact plane (Y = 0). Wheels, feet and the sub's keel touch Y = 0. |
| Delivery frame | right-handed, **+Y up**, **nose toward −Z** (Blockbench "north"), **port (the driver's left) −X, starboard (right) +X**. All coordinates below are in this frame. |
| Handedness check | Seen from behind looking toward the nose, the red (port) lamp is on your left. Rover: the scanner mast and charge port are on the **port** side; the exosuit's **claw arm is port, drill arm starboard**; the Selkie's sample arm is **starboard**. |
| Our code's frames (reference) | Java `ModelPart` space = (−X, −Y, Z) of the delivery frame (x = port, −y = up). The renderer (`client.vehicle.VehicleRenderers`) turns the model by `180 − yaw` about Y, flips with `scale(−1, −1, 1)`, then applies the whole-body suspension transform (below). |
| Whole-body motion | The renderer moves the **whole model** by `riderLift` (blocks, up), `riderPitch` (degrees, about X through the origin) and `riderRoll` (degrees, about Z). The seat and the first-person camera follow the same values (`CockpitVehicle` contract), so **never bake body tilt or bob into the model**; animate only parts relative to the body. |
| Scale | 1:1. |

#### 1.2 Player scale and seat rules
Standing player 28.8 px tall, 9.6 wide, eye 25.92 px. **Seated: eye = seat surface + 16.32 px**, head top = seat +
20.4, feet 9.6 below the seat surface. Body volumes relative to the seat-surface centre S (facing −Z): head X ±4.22,
Y +12.9..+20.4, Z ±4.22 · torso X ±3.75, Y +1.65..+12.9, Z ±1.875 · arms X ±3.75..±8.25, Y +2.31..+13.65, Z −7.03..+2.63
· legs Y −2.1..+3.53, Z −11.44..+2.34, half-width 3.5 (hips) → 7.3 (knees). Seat furniture: cushion 8 wide × 6 deep
centred on S, backrest 8 × 14 × 2 at Z +2..+4, headrest 6 × 6 × 1 at Y S+15..S+21, Z +4..+5. Each vehicle has
**one seat** (the driver); a second player cannot board.

#### 1.3 Cockpit visibility (the measured rule, `check_cockpit`; same as the spacecraft)
| Rule | Value |
|---|---|
| Eye clearance | no opaque box within 2.5 px of the eye E |
| Head box | 8 × 8 × 8 px (bottom S + 14.4) touches only the seat/headrest |
| Forward cone | yaw −24°..+24° (step 4°), pitch −10°..+20° (step 5°): rays travel 400 px without hitting an opaque box |
| Side cones | yaw ±55°..±100° (step 9°), pitch 0..15° (step 5°) on both sides |
| Glass | only `glass` may sit in the cones; glass texels RGBA (130, 205, 225, 26), uniform; frames are the 1 px pillars outside the cones |
| Bodies (`check_occupants`) | the driver's head/torso/arms/legs touch nothing but their own seat (tolerance 0.25 px) |
| Animated parts | `check_animation` in `tools/art/generate_vehicle_models.py` re-tests the cones with the arms/legs/wheels in every pose of their animation: **moving parts must never swing into the view cones** |

#### 1.4 Hull probes (do not exceed)
The server keeps the hull out of walls with probes built from `VehicleSeats` (`hullHits`, `keepHullOutOfWalls`):
five columns across the hull at the nose and tail reach, from the step height up to the hull height. A model larger
than these numbers will visibly clip into walls; a smaller one is fine.

| Vehicle | Nose reach | Tail reach | Half width | Height |
|---|---|---|---|---|
| Rover | 2.3125 b (37 px) | 1.875 b (30 px) | 1.3125 b (21 px) | 2.375 b (38 px) |
| Exosuit | 1.1875 b (19 px) | 0.875 b (14 px) | 0.875 b (14 px; legs may reach 16.5) | 2.9375 b (47 px) |
| Selkie | 2.5625 b (41 px) | 1.9375 b (31 px) | 1.21875 b (19.5 px) | 1.95 b (31.2 px) |

#### 1.5 Groups and render passes
| Group | Pass |
|---|---|
| body (`torso` for the exosuit) and every moving bone | albedo, `entityCutoutNoCull`; plus the `_lights` emissive pass over the body/torso (displays, small lamps) always |
| `glass` | translucent, back-face culled, no depth write (`ShipGlassRenderType`) |
| `lights` | the headlamp boxes; drawn in the albedo pass, and in the emissive pass **only while the headlights are on and the battery is not empty** (`headlights() && energy() > 0`); the light beams (two soft cones, 10 blocks long) are drawn by our code from the lamp positions |

Textures: `<id>.png` + `<id>_lights.png` on the same UV layout. Box UV only, cubes only, 16 px per block, powers of
two, ≤ 256 × 256 per vehicle (current: rover 256², exosuit 256 × 128, Selkie 256²).

#### 1.6 Starhaven vehicle look (keep)
Same family as the ships: white enamel panels (`3c454e a3aeb7 c9d1d7 e1e6ea f6f9fa`), teal accents
(`0b3532 16766e 2bb3a8 68d5ca baf2ea`), orange hazard/fuel details (`a24e0e f08a24 f9b35f`), dark steel mechanics
(`1d232a 3b4650 5f6e7b 8d9caa c9d4dc`), lit cyan displays, registrations PF-04 (rover), ST-05 (exosuit), SL-06
(Selkie). Rugged and friendly, readable at a distance; deliberate pixel art, no noise or copied assets.

#### 1.7 Delivery per vehicle
One folder per vehicle inside the batch folder (TECHNICAL_STANDARDS §11): `<id>/<id>.bbmodel` (bones named as
below, reference animations included), the albedo texture and its `_lights` layer, and previews
`<id>/<id>_preview_{front,side,top,three_quarter,night,cockpit_eye}.png`. Texture file names follow the existing
ones: `rover`, `exosuit`, and **`submarine`** for the Selkie (`selkie_submersible/submarine.png`,
`selkie_submersible/submarine_lights.png`). The manifest entry's `deliver.files` lists the exact names. The
jetpack has its own list (see its section).

<!-- shared block of docs/assets/ANIMATION_SPECIFICATIONS.md -->
##### How to read the craft animation tables

- **Frame:** the delivery (Blockbench) frame of the spec files: 1 unit = 1 px = 1/16 block (Odyssey: 1 unit =
  1/4 block), origin on the ground contact plane, +Y up, nose −Z, port −X, starboard +X.
- **Pivot:** model pixels in that frame. A child pivot written "+(…)" is relative to its parent's pivot.
- **Axis:** X, Y or Z of that frame. Rotation direction is described by its effect (e.g. "bottom edge swings aft"),
  because sign conventions differ between Blockbench and our `ModelPart` code; we convert on import.
- **Type:** `rotate`, `translate`, `scale`, `emissive` (brightness of a `_lights`/`_strobe`/`_thrust` texture mask),
  `visibility` (bone shown or hidden), `uv` (texture region swap).
- **Ticks:** 20 ticks = 1 second. "t" = `STATE_TICKS` (ticks spent in the current state, synced).
- **Status:** ✅ **exists** (the renderer does it today, keep the timing), **7K** (new state from the 7K flight
  overhaul; already in its renderer or its server logic), 🛠 **new** (asked for by this spec; the signal is named,
  and if it is not synced yet the "Source" says what we will add).
- **Deliver:** keyframes for every 🛠/7K row in the `.bbmodel` (one Blockbench animation per row, named as the
  "Animation" column), so we can read the poses and timing. We re-implement them procedurally in the renderer from
  the state; your keyframes are the reference, not runtime data. Whole-body motion (lift-off, pitch, bob, sway) is
  **never** keyed on the root: it comes from the entity position and the `riderPitch/riderRoll/riderLift` hooks so
  the seated players and the first-person camera move with it.

##### Signals (what drives craft animations)

| Signal | Kind | Values / meaning | Status |
|---|---|---|---|
| Shuttle `STATE` | synced int (`SkylarkEntity.State` ordinal) | 0 `LANDED`, 1 `LAUNCHING`, 2 `TRANSIT`, 3 `ARRIVING`, 4 `FLYING` (retired by 7K), 5 `DESCENDING`, 6 `COUNTDOWN`, 7 `MANEUVER` | ✅ (6, 7: 7K) |
| Shuttle `STATE_TICKS` | synced int | ticks in the state | ✅ |
| Shuttle constants (7K) | — | `COUNTDOWN_TICKS` 100, `HOLD_TICKS` 30, `ASCENT_TICKS` 110 (LAUNCHING lasts 140), `DESCENT_TICKS` 150, `ARRIVAL_HEIGHT` 90 blocks | 7K |
| Shuttle `ANCHOR`, `LIMIT` | synced (7K) | centre of the maneuvering area; why the last maneuvering move was refused | 7K |
| `touchdownAt` | client field (7K) | client tick at which `ARRIVING/DESCENDING → LANDED` was seen | 7K |
| Passenger list | vanilla, synced to all clients | a client can see a player board or leave | ✅ (used as a trigger) |
| `DOCKED` | 🛠 new synced boolean | the shuttle is attached to a Docking Port (`dockedAt` exists but is server-only) | 🛠 we add |
| `MOVE` | 🛠 new synced byte (optional) | maneuvering input direction (forward/back/strafe/turn), for RCS puffs and a ≤ 2° lean | 🛠 we add if used |
| Vessel `STATE`, `STATE_TICKS` (Wayfarer, Odyssey) | synced | 0 `LANDED` (Odyssey: parked), 1 `LAUNCHING` (departing), 2 `TRANSIT`, 3 `ARRIVING` | ✅ |
| Vehicle `ENERGY`, `LIGHTS`, `CHARGING`, `UPGRADES`, `OXYGEN` | synced | battery; headlights switch; > 0 for 10 ticks after a pad charge; upgrade bitmask (bit = `VehicleUpgrade` ordinal); cabin air | ✅ |
| Rover `wheelRoll`, `bodyPitch/Roll`, `bob` | client, computed from motion on every client | wheel angle; suspension | ✅ |
| Rover `clientSteer` | client, **driver only** | −1..1 steering input; other players see straight wheels | ✅ (limited) |
| Exosuit `walkPhase`, `walkAmount` | client, computed from motion on every client | stride phase (+moved·2.2 rad per tick), stride strength 0..1 | ✅ |
| Exosuit `boosting()` | **server-only** today (`boostTicks`) | jump jets firing | 🛠 we sync it |
| Driver `swinging` | vanilla player arm swing, synced | the driver is mining/using | ✅ |
| Sub `propeller` | client | angle, `+= min(1.2, moved·6 + 0.15 if piloted and powered)` rad per tick | ✅ |
| Jetpack thrust | **local client only** | thrust held this tick | 🛠 we broadcast it |
| Jetpack fuel | item data component `starhaven:jetpack_fuel` on the chestplate, visible to all clients | 0..600 ticks | ✅ |

## Asset specifications

<!-- from docs/assets/VEHICLE_SPECIFICATIONS.md -->
### starhaven:rover

**Pathfinder Rover** — the four-wheel surface buggy with a glazed cab; carried as a kit, unpacked on
any world. Priority **high** (driven constantly on Mars and beyond), status **needs_improvement** (114 boxes,
256 × 256 atlas, generated).

| Field | Value |
|---|---|
| Entity id / class | `starhaven:rover`, `com.starhaven.vehicle.RoverEntity` (`VehicleEntity`, kind 0) |
| Hitbox (`EntityType.sized`) | 2.6 wide × 2.2 tall blocks (41.6 × 35.2 px) |
| Current model extent | X ±21 (2.62 b), Y 0..38 (2.38 b), Z −37..+30 (4.19 b) |
| Target envelope | within the hull probes: Z −37..+30, X ±21, Y 0..38 |
| Seat | S = (0, 10, −14) px (`VehicleSeats.ROVER_UP` 0.625, `ROVER_FORWARD` 0.875) |
| First-person eye | E = (0, 26.32, −14); 3.1 px clearance, 32 % of the upper sphere visible |
| Third-person camera | 6.5 blocks |
| Movement | top speed 0.42 b/tick (×1.3 with Torque Motors), steps 1.05 blocks (1.5 with Torque Motors), battery 24,000 E |
| Suspension (whole body, existing) | the client samples the ground under four wheel spots (±0.95, ±1.15 blocks) and sets `bodyPitch` (clamp ±25°) and `bodyRoll` (±20°), eased 25 %/tick, plus a bob `0.025·sin(1.7·t)` blocks scaled by speed; they reach the renderer as `riderPitch/riderRoll/riderLift` |

Cockpit:

| Part | Value (px) |
|---|---|
| Cab interior | X −9..+9, Y 8..33, Z −28..−7 |
| Floor / sill / roof | floor Y 5..8; sill **Y 18**; roof Y 33..35 |
| Windshield (glass) | sloped from the sill at Z −30 to the roof at Z −23, X ±10 |
| Side windows (glass) | X ±10..±11, Y 18..33, Z −23..−7, plus 3 stepped wedges each side under the slope |
| Dashboard / console | dash X ±9, Y 14..18, Z −28..−24 (below the sill); side console starboard X +5..+9, Y 8..12, Z −18..−9 beside the hips |
| Rear bulkhead | Z −7..−6 with a painted hatch outline (top at Y 29) |

```text
rover CABIN SECTION (slice |X - 0| <= 1, seen from port): Z across, Y up
      ....................................
      ....................................
      ....................................
      ............................***.....
      .............####################...
      .............####################...
      .............####################...
   32 .............gg................##...
      .............gg.............##.##...
      ............ggg.............##.##...
      ............gg..............##.##..=
      ...........ggg..............##.##..=
      ...........gg...............##.##...
      ...........gg...........E...##.##...
      ..........ggg...............##.##...
   24 ..........gg..............###..##...
      .........ggg..............###..##...
      .........gg....##.........###..##...
      .........gg...###.........###..##...
      ........ggg...###.........###..##...
      ........gg...###..........###..##...
      ........#######...........###..##...
      ......#########...........###..##...
   16 ....###########...........###..##...
      ....###########...........###..##...
      ....###########...........###..##...
      ....#######...............###..##...
      ....#######...............###..##...
      ....#######...............###..##...
      ....#######..........###S####..#####
      ....#######..........#######...#####
    8 ..##################################
      ..##################################
      ..##################################
      ..###...############################
      ....................................
      ....................................
      ....................................
      ....................................
    0 ....................................
            |               |             
            -32
      (Z across, Y up; one character = 1 px; markers drawn over the section)
```

```text
rover SIDE (seen from port, nose left): Z across, Y up
      ...................===..............
      ...............**..===..............
      .......###########.===..............
   32 .......###########===##.............
      .......##gggggg###===##.............
      ......##ggggggg###===##.............
      ......##gggggEg###.==##.............
   24 ......##gggggg####.==##.............
      .....############################...
      ....###############################.
      ....####################.##====.###.
   16 ...#########################=##=.##.
      ..*################################.
      ..*################################.
      ..*##########S#####################.
    8 ..#################################.
      .##################################.
      .###.###############################
      .......========.........========..##
    0 ........======......O....======.....
      ....................................
          |       |       |       |       
          -32             0
      (Z across, Y up; one character = 2 px; markers drawn over the hull)
```

```text
rover TOP (from above, nose up, starboard right): X across, Z down the page
  -40 ........................
      ........##.....##.......
      ......#############.....
      ......#############.....
  -32 .#####.################.
      .######################.
      .######################.
      .######################.
  -24 .######################.
      .######################.
      .######################.
      .######################.
  -16 .######################.
      .###########S##########.
      .######################.
      .######################.
   -8 .######################.
      .######################.
      ......############......
      ......############......
    0 ......######O#####......
      .######################.
      .######################.
      .######################.
    8 .######################.
      .######################.
      .######################.
      .######################.
   16 .######################.
      .######################.
      .######################.
      .######################.
   24 .######################.
      .######################.
      .######################.
      ..........#####.........
          |       |       |   
                  0
      (X across, Z (rows) down the page, nose at the top; one character = 2 px; markers drawn over the hull)
```

Legend: `#` body, `g` glass, `=` moving parts (wheels, mast), `*` lamps, `S` seat, `E` eye, `O` origin.

Parts and attachment points (delivery frame):

| Bone | Pivot (px) | Contents / rule |
|---|---|---|
| `body` | (0, 0, 0) | chassis, cab, hood, bumper with tow hooks, flat rear deck (Z −6..+28) with battery packs, bed rails, sample rack and canisters, tailgate (Z 27..28), rear step |
| `glass` | (0, 0, 0) | windshield + side windows |
| `steer_fl` (port front) → `wheel_fl` | (−17, 9, −18) | steering knuckle turns about Y (±20° max); wheel radius **9 px**, tyre 6–7 px wide (X −21..−14), spins about X |
| `steer_fr` → `wheel_fr` | (+17, 9, −18) | as above, starboard |
| `wheel_rl`, `wheel_rr` | (∓17, 9, +16) | rear wheels, spin only |
| `mast` → `mast_head`, `dish` (child of `body`) | mast base (−8, 22, 0); head +13 up; dish (−5..0, 28..33.5, ~0) tilted 35° | Scanner Mast upgrade; should be shown only when fitted (today always drawn) |
| `lights` | (0, 0, 0) | headlights (±5..±9, 11..14, −35..−34), tail lights (±7..±10, 11..13, 28..29), side markers (±20..±21, 16..18, −31.5..−30.5), roof beacon (−1..1, 35..36, −10..−8) |
| new: `susp_fl/fr/rl/rr` | above each wheel hub, e.g. (∓17, 16, −18) | optional per-wheel travel ±2 px (see animations); the wheel bones become children |
| new: `cargo_rack` | on the deck | Rover Cargo Rack upgrade crates (visibility) |
| new: `floodlight_bar` | roof front edge | Rover Floodlights upgrade (visibility) |

Charge port: port side (X −12..−11, Y 10.5..14.5, Z −3..+1); the Vehicle Charging Pad charges through it (synced
`CHARGING` > 0 while on a pad). Headlight beam origins (our code): (±7, 12.5, −35) px.

Entry and exit: right-click the rover to drive it; sneak-right-click from outside opens its cargo; holding an oxygen
canister or a power cell tops it up instead. Sneak to get out. Dismount order: port side 2.2 blocks from the centre
(`bbWidth/2 + 0.9`), starboard 2.2, ahead 3.0 (`nose + 0.7`), behind 2.6 (`tail + 0.7`), then port/starboard 3.2.
A port-side door matches the first exit point.

Direction: a sturdy, friendly expedition buggy: big chunky tyres with clear tread, a white cab with a wrap-around
windshield, an open rear deck full of sample gear. Keep the cab glass and sightlines exactly; improve the chassis,
wheels and deck detail.

#### Animation and visual states of `starhaven:rover`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
| # | Animation | Groups | Pivot / axis | Type | Speed / duration | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| R1 | `wheel_spin` | `wheel_fl`, `wheel_fr`, `wheel_rl`, `wheel_rr` | hub centres (∓17, 9, −18), (∓17, 9, 16), X | rotate | angle += distance moved / 0.55 blocks per tick (radius 9 px); backward when reversing | yes | moving | stops | client `wheelRoll` (all clients) | ✅ |
| R2 | `steer` | `steer_fl`, `steer_fr` | (∓17, 9, −18), Y | rotate | ±20° × steering input (left input → wheels point left) | — | driver steering | centred | `clientSteer` (driver only; others see 0) | ✅ (🛠 sync for others) |
| R3 | `suspension_body` | whole body (not keyed) | origin; X (pitch), Z (roll) | rotate + translate (code) | pitch ±25°, roll ±20°, eased 25 %/tick; bob `0.025 sin(1.7t)` blocks × speed | — | always | — | `bodyPitch/Roll`, `bob` → `riderPitch/Roll/Lift` | ✅ (do not model) |
| R4 | `suspension_wheel` | `susp_*` (wheel parents) | above each hub, Y | translate | each wheel ±2 px toward the ground sampled under it, eased 30 %/tick | — | moving on uneven ground | settles at 0 | 🛠 client ground sampling (no sync) | 🛠 |
| R5 | `headlights` | `lights` + beams | — | emissive + visibility | on/off instantly | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| R6 | `roof_beacon` | roof beacon element | — | emissive (amber) | 4 ticks on every 20 | yes | moving with a driver | off when parked | 🛠 (motion, client) | 🛠 |
| R7 | `charging` | charge-port lamp | — | emissive (cyan) | 1 s pulse | yes | `CHARGING` > 0 | off | synced | 🛠 visual |
| R8 | `scanner_mast` | `mast` (visibility), `dish` | dish pivot (−5, 30.5, 0), Y | visibility + rotate | dish turns 1 revolution per 80 ticks | yes | `UPGRADES` has `SCANNER_MAST` (bit 4) and a driver | hidden without the upgrade | synced bitmask | 🛠 (mast always drawn today) |
| R9 | `upgrade_parts` | `cargo_rack` (bit 1), `floodlight_bar` (bit 3) | — | visibility | — | — | upgrade fitted | — | `UPGRADES` | 🛠 |
| R10 | `door` (optional) | port door panel | front edge hinge, Y | rotate 70° outward | 8 open, 20 hold, 8 close | no | driver boards or leaves | — | passenger list | 🛠 optional |

Manifest entry:

```json
{
 "id": "starhaven:rover",
 "name": "Pathfinder Rover",
 "kind": "vehicle",
 "category": "vehicles",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Four-wheel surface buggy with a glazed cab, unpacked from a kit on any world.",
 "current": {
  "models": [
   "src/main/java/com/starhaven/client/vehicle/VehicleGeometry.java (rover, 114 boxes, generated)"
  ],
  "textures": [
   "assets/starhaven/textures/entity/rover.png",
   "assets/starhaven/textures/entity/rover_lights.png"
  ],
  "renderer": "entity_renderer_generated_geometry",
  "generator": "tools/art/generate_vehicle_models.py",
  "java": [
   "com/starhaven/client/vehicle/VehicleGeometry.java",
   "com/starhaven/client/vehicle/VehicleRenderers.java",
   "com/starhaven/vehicle/VehicleSeats.java",
   "com/starhaven/vehicle/VehicleEntity.java",
   "com/starhaven/vehicle/RoverEntity.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_entity",
  "files": [
   "rover/rover.bbmodel",
   "rover/rover.png",
   "rover/rover_lights.png",
   "rover/rover_preview_front.png",
   "rover/rover_preview_side.png",
   "rover/rover_preview_top.png",
   "rover/rover_preview_three_quarter.png",
   "rover/rover_preview_night.png",
   "rover/rover_preview_cockpit_eye.png"
  ],
  "folder": "rover/"
 },
 "size": {
  "blocks": [
   2.625,
   2.375,
   4.188
  ],
  "pixels": [
   42,
   38,
   67
  ],
  "footprint_note": "hitbox 2.6 x 2.2 blocks; hull probes (nose, tail, half width, height) 37 / 30 / 21 / 38 px; seat surface (0, 10, -14) px, eye (0, 26.32, -14) px; third-person camera 6.5 blocks"
 },
 "orientation": "entity_yaw",
 "collision": "EntityType.sized(2.6 x 2.2); hull kept out of walls by hullHits/keepHullOutOfWalls probes 37 / 30 / 21 / 38 px",
 "selection": "entity hitbox 2.6 x 2.2; right-click to drive, sneak-click = cargo; exits port 2.2, starboard 2.2, ahead 3.0, behind 2.6 blocks",
 "components": [
  "body (cab, hood, bumper, rear deck, sample rack, tailgate)",
  "glass",
  "steer_fl/steer_fr -> wheel_fl/wheel_fr",
  "wheel_rl, wheel_rr (radius 9 px)",
  "mast -> mast_head, dish (Scanner Mast)",
  "lights",
  "new: susp_* wheel parents, cargo_rack, floodlight_bar, port door"
 ],
 "io": [
  "input: oxygen canister / portable power cell by right-click, Vehicle Charging Pad via the port-side charge port",
  "output: cargo (sneak-click from outside)"
 ],
 "transparent": [
  "glass group: RGBA (130,205,225,26), translucent, no depth write"
 ],
 "emissive": [
  "headlights (+-5..9, 11..14, -35..-34) and beams, only with LIGHTS and energy",
  "tail lights, side markers, roof beacon",
  "lit dash (_lights)",
  "charge-port lamp (new)"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   256,
   256
  ],
  "current_sheet": [
   256,
   256
  ]
 },
 "animation": {
  "classes": [
   "entity"
  ],
  "states": [
   {
    "name": "wheel_spin",
    "groups": [
     "wheel_fl",
     "wheel_fr",
     "wheel_rl",
     "wheel_rr"
    ],
    "pivot": [
     [
      -17,
      9,
      -18
     ],
     [
      17,
      9,
      -18
     ],
     [
      -17,
      9,
      16
     ],
     [
      17,
      9,
      16
     ]
    ],
    "axis": "x",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "",
    "loop": true,
    "on": "moving",
    "off": "stopped",
    "source": "client wheelRoll += moved / 0.55 (exists)",
    "synced": "client"
   },
   {
    "name": "steer",
    "groups": [
     "steer_fl",
     "steer_fr"
    ],
    "pivot": [
     [
      -17,
      9,
      -18
     ],
     [
      17,
      9,
      -18
     ]
    ],
    "axis": "y",
    "type": "rotate",
    "duration_ticks": null,
    "speed": "+-20 deg",
    "loop": false,
    "on": "driver steering",
    "off": "centred",
    "source": "clientSteer, driver client only (exists)",
    "synced": "no",
    "sync_gap": "clientSteer, driver client only (exists)"
   },
   {
    "name": "suspension_wheel",
    "groups": [
     "susp_fl",
     "susp_fr",
     "susp_rl",
     "susp_rr"
    ],
    "pivot": null,
    "axis": "y",
    "type": "translate",
    "duration_ticks": null,
    "speed": "+-2 px, eased 30 %/tick",
    "loop": false,
    "on": "uneven ground",
    "off": "settles",
    "source": "client ground sampling (new)",
    "synced": "client"
   },
   {
    "name": "headlights",
    "groups": [
     "lights"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": null,
    "speed": "",
    "loop": true,
    "on": "LIGHTS and ENERGY > 0",
    "off": "off",
    "source": "synced (exists)",
    "synced": "yes"
   },
   {
    "name": "roof_beacon",
    "groups": [
     "roof_beacon"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 20,
    "speed": "4 ticks on per 20",
    "loop": true,
    "on": "moving with a driver",
    "off": "parked",
    "source": "client motion (new)",
    "synced": "client"
   },
   {
    "name": "charging",
    "groups": [
     "charge_port_lamp"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 20,
    "speed": "",
    "loop": true,
    "on": "CHARGING > 0",
    "off": "off",
    "source": "synced (new visual)",
    "synced": "yes"
   },
   {
    "name": "scanner_mast",
    "groups": [
     "mast",
     "dish"
    ],
    "pivot": [
     -5,
     30.5,
     0
    ],
    "axis": "y",
    "type": "visibility",
    "duration_ticks": 80,
    "speed": "dish 1 rev / 80 ticks",
    "loop": true,
    "on": "UPGRADES bit 4 (SCANNER_MAST)",
    "off": "hidden",
    "source": "synced bitmask (mast always drawn today)",
    "synced": "yes"
   },
   {
    "name": "upgrade_parts",
    "groups": [
     "cargo_rack",
     "floodlight_bar"
    ],
    "pivot": null,
    "type": "visibility",
    "duration_ticks": null,
    "speed": "",
    "loop": false,
    "on": "UPGRADES bits 1, 3",
    "off": "hidden",
    "source": "synced bitmask (new)",
    "synced": "yes"
   },
   {
    "name": "door",
    "groups": [
     "door_port"
    ],
    "pivot": null,
    "axis": "y",
    "type": "rotate",
    "duration_ticks": 8,
    "speed": "70 deg outward",
    "loop": false,
    "on": "driver boards or leaves",
    "off": "after 20-tick hold",
    "source": "passenger list (new, optional)",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "check_cockpit: eye = seat + 16.32 px, >= 2.5 px clearance, forward cone yaw -24..24 / pitch -10..20, side cones yaw 55..100 / pitch 0..15, rays 400 px clear of opaque boxes; check_occupants for every seat; check_animation re-tests the cones in every pose of the moving parts",
  "box UV cubes only; whole-body tilt/bob comes from riderPitch/riderRoll/riderLift in code, never key the root",
  "one seat (driver)",
  "body suspension pitch +-25 / roll +-20 / bob is code (riderPitch/Roll/Lift)",
  "other players do not see steering (clientSteer is driver-only)",
  "scanner mast is drawn even without the upgrade today"
 ],
 "direction": "Sturdy, friendly expedition buggy: chunky treaded tyres, white cab with wrap-around windshield, open rear deck full of sample gear.",
 "spec_doc": "docs/assets/VEHICLE_SPECIFICATIONS.md#starhaven:rover",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:rover"
}
```

## Reference files

- `reference/src/main/java/com/starhaven/client/vehicle/VehicleGeometry.java`
- `reference/assets/starhaven/textures/entity/rover.png`
- `reference/assets/starhaven/textures/entity/rover_lights.png`
- `reference/com/starhaven/client/vehicle/VehicleGeometry.java`
- `reference/com/starhaven/client/vehicle/VehicleRenderers.java`
- `reference/com/starhaven/vehicle/VehicleSeats.java`
- `reference/com/starhaven/vehicle/VehicleEntity.java`
- `reference/com/starhaven/vehicle/RoverEntity.java`
- `reference/attached/v7_rover_3p_front.png`
- `reference/attached/v7_rover_3p_back.png`
- `reference/attached/v7_rover_drive_first_step_fp.png`
