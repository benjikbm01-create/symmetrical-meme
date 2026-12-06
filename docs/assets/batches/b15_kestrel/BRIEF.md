# Starhaven asset batch `b15_kestrel`

Made 2026-12-06 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:kestrel --name b15_kestrel --out docs/assets/batches --notes docs/assets/batches/notes/craft_and_vehicles.md --attach docs/screenshots/kestrel_cabin/kc_kestrel_landed_head_on.jpg --attach docs/screenshots/kestrel_cabin/kc_kestrel_landed_front_quarter_high.jpg --attach docs/screenshots/kestrel_cabin/kc_kestrel_landed_aft_quarter_high.jpg --attach docs/screenshots/kestrel_cabin/kc_kestrel_landed_above_canopy.jpg -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:kestrel` | Kestrel exploration shuttle | spacecraft | spacecraft | high | needs_improvement | `bbmodel_entity` |

## Delivery checklist

Put everything in **one folder named `b15_kestrel`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:kestrel`: `kestrel/kestrel.bbmodel`, `kestrel/kestrel.png`, `kestrel/kestrel_lights.png`, `kestrel/kestrel_strobe.png`, `kestrel/kestrel_thrust.png`, `kestrel/kestrel_preview_front.png`, `kestrel/kestrel_preview_side.png`, `kestrel/kestrel_preview_top.png`, `kestrel/kestrel_preview_three_quarter.png`, `kestrel/kestrel_preview_night.png`, `kestrel/kestrel_preview_cockpit_eye.png`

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

<!-- shared block of docs/assets/SPACECRAFT_SPECIFICATIONS.md -->
### 1. Conventions (include in every batch)

#### 1.1 Units and the delivery frame
| Item | Rule |
|---|---|
| Unit | 1 model unit = 1 texel = 1/16 block ("px"). Exception: the Odyssey, 1 unit = 1/4 block (4 texels per block). |
| Origin | The entity position: the centre of the hitbox's bottom face, which is the **landing-pad contact plane** (Y = 0). Landing-gear feet touch Y = 0. |
| Delivery frame (what you model in) | Right-handed, **+Y up**, **nose toward -Z** (Blockbench "north"), **port (the pilot's left) toward -X**, **starboard (the pilot's right) toward +X**. Every coordinate in this file is in this frame. |
| Handedness check | Looking from behind the craft toward its nose, the **red** navigation light is on your **left** (port, -X) and the **green** one on your **right** (starboard, +X). |
| Our code's frames (for reference only) | Generator "ship space" = (−X, Y, Z) of the delivery frame. Java `ModelPart` space = (−X, −Y, Z): x = port, −y = up, −z = nose. The renderer turns model −Z to the entity's yaw (`Axis.YP` by `180 − yaw`, then `scale(−1, −1, 1)`), so Minecraft yaw 0 (facing south, +Z world) puts the nose south. |
| Rotations | ModelPart applies Z·Y·X order. In this file angles are described by what they do ("nose up", "leg folds inward") plus the axis; we convert signs on import. |
| Scale in game | 1:1 (no extra scale in the renderer). A block is 16 units. |

#### 1.2 Player scale reference
| Quantity | Value |
|---|---|
| Standing player | 1.8 blocks tall (28.8 px), 0.6 wide (9.6 px), eye 1.62 (25.92 px) |
| Drawn player model | 15/16 scale (PlayerRenderer), scaled about the feet |
| Seated player | Feet hang **9.6 px below the seat surface** (vanilla vehicle attachment 0.6 blocks). **Eye = seat surface + 16.32 px** (1.62 − 0.6 blocks). Head top = seat + 20.4 px. |
| Seated body volumes (relative to the seat-surface centre S, facing −Z; from `check_occupants`) | head X ±4.22, Y +12.9..+20.4, Z ±4.22 (may turn freely) · torso X ±3.75, Y +1.65..+12.9, Z ±1.875 · arms X ±3.75..±8.25, Y +2.31..+13.65, Z −7.03..+2.63 · legs Y −2.1..+3.53, Z −11.44..+2.34, half-width growing from 3.5 at the hips to 7.3 at the knees (legs splayed 18°) |
| Seat furniture (part of the hull; the only boxes the occupant may touch) | cushion 8 × (seat − floor) × 6 px centred on S (Z −3..+3); backrest 8 × 14 × 2 at Z +2..+4 above S; headrest 6 × 6 × 1 at Y S+15..S+21, Z +4..+5 |

#### 1.3 Cockpit visibility: the measured rule (`check_cockpit` in `tools/art/generate_ship_textures.py`)
The generator refuses a model that breaks any of these; your model will be put through the same test on import.
"Opaque" = everything except the `glass` and `plume` groups. Rays are cast from the eye E = seat + (0, 16.32, 0).

| Rule | Value |
|---|---|
| Eye clearance | No opaque surface within **2.5 px** of E (this is the camera near plane). |
| Head | The 8 × 8 × 8 px head box (centred on S in X/Z, bottom at S + 14.4) touches nothing but the seat/headrest. |
| Forward cone | Every ray with yaw **−24°..+24°** (sampled every 4°) and pitch **−10°..+20°** (every 5°) travels 400 px (25 blocks) without touching an opaque box. Yaw 0 = straight ahead (−Z); pitch + = up. |
| Side cones | Both sides: yaw **55°..100°** off the nose (every 9°), pitch **0°..+15°** (every 5°), same test. |
| Glass | Only the `glass` group may sit in these cones. Window frames (pillars) must sit **outside** the cones: in practice the two windshield pillars are 1 px posts at the outer edges of the glass, and the sill (top of the opaque wall) is at least 7–9 px below E. |
| Passengers (`check_occupants`) | Each passenger sees out of at least one side (yaw 60°..120°, pitch 0..10°: at least one clear ray). Kestrel only: its passenger sees past the pilot's headrest, yaw ±14°..30°, pitch 0/5/10°, all rays clear. |
| Bodies | No occupant's head/torso/arms/legs (volumes in §1.2) may be inside any hull or glass box except their own seat (tolerance 0.25 px); occupants may not overlap. |

Glass texture rule (current, keep): glass texels are RGBA **(130, 205, 225, 26)**, uniformly clear with a hint of
cyan on all faces; no glints or streaks (they read as floating specks from the seat). The 1 px window posts are the
only frames.

#### 1.4 Required groups and render passes (spacecraft that use `SpacecraftRenderer`: Skylark, Kestrel, Condor, Wayfarer)
| Group (bone) | Pass | Rule |
|---|---|---|
| `hull` | albedo (`entityCutoutNoCull`), then the three emissive passes | Everything rigid. Alpha is cutout (0 or 255). |
| `gear` | albedo | Landing legs. Today the whole group is translated up by the retraction distance; new legs get the per-leg bones of each asset section. |
| `glass` | translucent, back-face culled, **no depth write** (`ShipGlassRenderType`) | Windshield and cabin windows. One quad thickness (1 px boxes). |
| `plume` | additive thrust pass only | One bone per jet, pivot at the nozzle exit, jet length along the bone's local −Y; we scale it (yScale 0.01..1) by thrust. Lift jets point down; main-engine jets are bones rotated so their −Y points aft (+Z). |
| new bones (hatch, legs, clamps, beacons) | albedo + emissive | As listed per asset. Keep each moving part a separate bone with the pivot given. |

Texture layers: one albedo atlas `<id>.png` plus three emissive masks **on the same UV layout**:
`<id>_lights.png` (steady lights: lit windows, nav lights, floodlights, displays; drawn at 45–100 % depending on
daylight), `<id>_strobe.png` (anti-collision strobes: double flash, on for ticks 0–2 and 5–7 of every 32), and
`<id>_thrust.png` (nozzle throats and plume colour; brightness = thrust × flicker). Black/transparent = no glow.
UV: **box UV only** (Minecraft `ModelPart` cubes), 16 px per block everywhere, no mixed texel density, atlas width
and height powers of two, at most 1024 × 1024. Cubes only (no meshes); any cube may be rotated (we give each its own
bone).

#### 1.5 Starhaven ship look (keep)
White enamel panels with subtle seams (ramp `3c454e a3aeb7 c9d1d7 e1e6ea f6f9fa`), a teal cheat line (`0b3532 16766e 2bb3a8 68d5ca baf2ea`)
with an orange pinstripe (`a24e0e f08a24 f9b35f`), graphite heat tiles on the belly (`0d0f12 1a1d22 252a30 323840 454d57`), dark engine
bells (`121316 25272c 393c43 565a62 8a8f98`) with a heat tint `7a4a32` at the lip, bare-metal struts
(`1d232a 3b4650 5f6e7b 8d9caa c9d4dc`), cyan glass, red port / green starboard navigation lights, white strobes,
registration lettering (SH-01 Skylark, KS-02 Kestrel, WF-03 Wayfarer, CN-04 Condor). Deliberate pixel art, no noise,
no copied assets. Interiors seen from the seat: light grey cabin panels, dark tiled floor, lit displays.

#### 1.6 Delivery per craft
One folder per craft inside the batch folder (TECHNICAL_STANDARDS §11): `<id>/<id>.bbmodel` (Blockbench "Modded
Entity", bones named exactly as specified, animations included as reference keyframes), `<id>/<id>.png`,
`<id>/<id>_lights.png`, `<id>/<id>_strobe.png`, `<id>/<id>_thrust.png` (the three emissive layers, standard §3
"layers"), and previews `<id>/<id>_preview_{front,side,top,three_quarter,night,cockpit_eye}.png` (the last one
rendered from E looking ahead, 70° FOV). The manifest entry's `deliver.files` lists the exact names. The Odyssey
uses the same names but its own model rules (see its section).

---

### 2. Shared flight states (what drives every spacecraft animation)

Shuttles (`SkylarkEntity`, used by Skylark, Kestrel and Condor) sync two fields to every client:
`STATE` (int, the `SkylarkEntity.State` ordinal) and `STATE_TICKS` (int, ticks in that state; 20 ticks = 1 s).
The renderer reads both every frame. Ordinals are saved and append-only.

| Ordinal | State | Where it comes from | Length | What the model shows (7K renderer) |
|---|---|---|---|---|
| 0 | `LANDED` | parked; on the ground or on a pad | open | gear down, engines dark, lights on, strobe flashing |
| 6 | `COUNTDOWN` (**7K, new**) | pilot launches; pilot may abort | `COUNTDOWN_TICKS` = 100 | gear down; server beep every 20 ticks; igniters glow `0.12 × ramp(t, 75, 100)`; vapour particles last 25 ticks |
| 1 | `LAUNCHING` | after the countdown (directly on main today) | 7K: `HOLD_TICKS` 30 + `ASCENT_TICKS` 110 = 140; main: 110 | 7K: t 0–30 **hold-down** (ship fixed, thrust 0.15 → 1.0); t > 30 lift-off, speed `min(2.2, 0.02 + 0.00016·a²)` blocks/tick (a = t − 30); gear retracts t 50–70; nose-up pitch eases in t 60–120 (Skylark 8°, Kestrel 6°, Condor 0°) |
| 2 | `TRANSIT` | crossing the transit lane (also local pad trips and orbital repositioning in 7K) | route-dependent | gear up, thrust 0.7, hull lit full-bright (deep space) |
| 3 | `ARRIVING` | descent burn from 90 blocks up | `DESCENT_TICKS` = 150 | thrust 1.0 until the last 6 ticks; gear deploys t 100–130; landing-gear sound at t 100 (7K); dust ring under 12 blocks |
| 5 | `DESCENDING` | slow server set-down (end of ground maneuvering, the Docking Port's hop, a retired flight) | until settled | thrust 0.45, gear down |
| 7 | `MANEUVER` (**7K, new**) | ground maneuvering ("parking") | open | thrust 0.35, gear down; hovers 1.4 blocks above the ground (never > 3.0), ≤ 0.11 blocks/tick, turns 2.5°/tick, within 24 blocks of the last landing |
| 4 | `FLYING` | Stage 5 manual flight, **retired by 7K** (a ship saved in it is set down) | — | do not animate; treated like `MANEUVER` |

Other signals: 7K adds synced `ANCHOR` (BlockPos, centre of the maneuvering area) and `LIMIT` (why a maneuvering
move was refused). Client-only: `touchdownAt` (7K, the tick the client saw `ARRIVING/DESCENDING → LANDED`; camera
thump for 10 ticks). Server-only today (**needs a new synced field for animation**): `dockedAt` (docking port id or
−1), the pilot's maneuvering input (forward/strafe/turn).

Walk-in vessels (`WayfarerEntity`, `OdysseyEntity`) mirror a `VesselRecord`: synced `STATE`
(`LANDED 0, LAUNCHING 1, TRANSIT 2, ARRIVING 3`) and `STATE_TICKS`. Wayfarer: `ASCENT_TICKS` 100 (rises
`0.0012·t²` blocks, no hold-down), `DESCENT_TICKS` 140 from 80 blocks. Odyssey: `DEPART_TICKS` 100 (slides forward
along its nose `0.006·t²` blocks), `ARRIVE_TICKS` 140 (glides in from 24 blocks behind, eased).

Hatch, docking clamp, countdown beacon, landing-light and touchdown animations in this file are **new states from
the 7K flight overhaul / Stage 7 art pass**; each names the signal it expects (see `docs/assets/ANIMATION_SPECIFICATIONS.md`).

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

<!-- from docs/assets/SPACECRAFT_SPECIFICATIONS.md -->
### starhaven:kestrel

**Kestrel exploration shuttle** — tandem two-seater (pilot + one passenger), longer range. Priority **high**,
status **needs_improvement** (108 boxes, 512 × 512 atlas).

| Field | Value |
|---|---|
| Entity id / class | `starhaven:kestrel`, `SkylarkEntity`, `ShipClass.KESTREL` |
| Hitbox | 3.5 wide × 3.0 tall blocks (56 × 48 px) |
| Pad footprint | 4 × 7 blocks (64 × 112 px); clearance 3 blocks |
| Current model extent | X ±32 (4.0 b), Y 0..47 (2.94 b), Z −56..+55 (6.94 b); main plumes reach Z +77 |
| Target envelope | X ±32, Z −56..+56, Y 0..47 (it is designed to fill the pad exactly; keep it) |
| Pilot seat | S = (0, 17, −22) px = 1.0625 up, 1.375 forward; eye E = (0, 33.32, −22) |
| Passenger seat | P1 = (0, 20, −1) px (`KESTREL_SEATS` {up 1.25, forward 0.0625, side 0}); eye (0, 36.32, −1); on a raised step 3 px higher so it sees past the pilot's headrest |
| Third-person camera | 9.0 blocks; climb-out pitch 6° about 1.5 blocks (24 px) |
| Gear retraction today | 15 px |

Cockpit: one long glazed cabin.

| Part | Value (px) |
|---|---|
| Cabin interior | X −11..+11, Y 14..43, Z −40..+5 |
| Floor | Y 11..14; passenger step top Y 17 from Z −14 aft |
| Sill / roof | sill **Y 25**; roof Y 43..45 from Z −34 |
| Windshield | sloped, sill at Z −41 to roof at Z −33, X ±12 |
| Side windows | X ±12..±13, Y 25..43, **Z −33..+5** (the whole cabin is glazed along both sides) |
| Canopy posts | X ±13..±14 at Z −12 (between the seats, outside the glass) |
| Dashboard | X ±11, Y 21..25, Z −40..−34; side console starboard X +7..+11, Y 14..19, Z −29..−20 beside the pilot's hips |

```text
kestrel CABIN SECTION (slice |X - 0| <= 1, seen from port): Z across, Y up
      ....................................................................
   48 ....................................................................
      ...............................#####................................
      ...............................#####................................
      ........................#########################################...
      ........................#########################################...
      ........................############################################
      .......................gg......................................#####
      .......................gg....................................#######
   40 ......................ggg....................................#######
      ......................gg.....................................#######
      .....................ggg................##...................#######
      .....................gg.................##...................#######
      ....................ggg.................##...............e...#######
      ....................gg..................##...................#######
      ...................ggg..................##.................###.#####
      ...................gg...............E...##.................###.#####
   32 ...................gg...................##.................###.#####
      ..................ggg.................###..................###.#####
      ..................gg..................###..................###.#####
      .................ggg.....##...........###..................###.#####
      .................gg.....###...........###..................###.#####
      ................ggg.....###...........###..................###.#####
      ................gg.....###............###..................###.#####
      ................#########.............###..................###.#####
   24 ..........###############.............###..................###.#####
      .....####################.............###..................###.#####
      .....####################.............###..................###.#####
      ...######################.............###..................###.#####
      ...################...................###.............###1####.#####
      ...################...................###.............#######..#####
      ...################...................###.............#######..#####
      ..#################..............###S####...########################
   16 ..#################..............#######....########################
      ..#################..............#######....########################
      ...#################################################################
      .....###############################################################
      ..........##########################################################
      ..........#####.####################################################
      ..........#####.................####################################
      ...........===..................####################################
    8 ...........===..................####################################
      ...........===..................####################################
      ...........===......................................................
                |               |               |               |         
                                -32                             0
      (Z across, Y up; one character = 1 px; markers drawn over the section)
```

```text
kestrel SIDE (seen from port, nose left): Z across, Y up
   48 .....................................................................
      ...............###...................................................
      ............#####################...........#........................
      ...........##########################......##...####.................
   40 ...........##gggggggggg#gggggg#######......##...####.................
      ..........##gggggggg#gg#gggggg#######.......#.######.................
      ..........##gggggggg#gg#ggggeg###########...#.######.................
      .........##ggggggggg#gH#ggggg#######################.................
   32 .........##gggggggEg#gg#ggggg#######################.................
      .........##gggggggg##gg#ggggg#######################.................
      ........##gg##ggggg##gg#ggggg########################.###............
      ........#################################################:::::::::::.
   24 .....####################################################:::::::::::.
      ..#######################################################:::::::::::.
      .###########################1############################:::::::::::.
      .########################################################............
   16 .#################S##################################................
      .################################################....................
      ..###############################################....................
      .....############################################....................
    8 .....==.........###########################..........................
      .....==.........###########################..........................
      .....==...................:::......==...:::..........................
      .....==............................==................................
    0 ....====.....................O....====...............................
      .....................................................................
           |       |       |       |       |       |       |       |       
                   -32             0               32              64
      (Z across, Y up; one character = 2 px; markers drawn over the hull)
```

```text
kestrel TOP (from above, nose up, starboard right): X across, Z down the page
      ..................................
  -56 ..............######..............
      .............#########............
      .............#########............
      .............#########............
  -48 ..........##############..........
      ..........##############..........
      ..........##############..........
      ..........###############.........
  -40 ..........###############.........
      ..........###############.........
      ..........###############.........
      ..........###############.........
  -32 ..........##############..........
      ..........##############..........
      ..........##############..........
      ..........##############..........
  -24 ..........##############..........
      ..........#######S######..........
      ..........##############..........
      ..........##############..........
  -16 .........################.........
      .........#H##############.........
      ........###################.......
      ........###################.......
   -8 ......######################......
      ......######################......
      ......######################......
      .....############1############....
    0 .....############O############....
      ...############################...
      ...############################...
      ...############################...
    8 .#################################
      .#################################
      .#################################
      .#################################
   16 .#################################
      .#################################
      .#################################
      .#################################
   24 .#################################
      .#################################
      .#################################
      ...############################...
   32 ......######################......
      .........################.........
      .........################.........
      .........################.........
   40 ........#########.########........
      ........#########.########........
      ........#########.########........
      ..........#######.#######.........
   48 ...........#####...#####..........
      ..........######..######..........
      ..........######..######..........
      ..........######..######..........
   56 ...........::::....::::...........
      ...........::::....::::...........
      ...........::::....::::...........
      ...........::::....::::...........
   64 ...........::::....::::...........
      ...........::::....::::...........
      ...........::::....::::...........
      ...........::::....::::...........
   72 ...........::::....::::...........
      ...........::::....::::...........
      ...........::::....::::...........
      ..................................
       |       |       |       |       |
       -32             0               32
      (X across, Z (rows) down the page, nose at the top; one character = 2 px; markers drawn over the hull)
```

Legend as for the Skylark; `1` passenger seat, `e` passenger eye.

Attachment points:

| Point | Position (px) | Notes |
|---|---|---|
| Lift jets (4, down) | (±16, 18, −4), (±16, 18, 24) | under the wing roots |
| Main engines (2, aft) | nacelles X ±2..±14, Y 17..29, Z 36..46; bell exits 10 × 10 at Z 51..55, centres (±8, 23, 55) | aft plume bones pivot (±8, 23, 55) pointing +Z; core 3 × 14, outer 6 × 22 |
| Landing gear | tricycle: nose strut pivot (0, 11, −46) (6 + 4 px, vertical); mains pivot (±15, 15.67, 14), 12° splay, 10 + 5 px | bones `leg_nose`, `leg_l`, `leg_r` |
| Boarding (new) | **port canopy**: the port side window (X −13..−12, Y 25..43, Z −33..+5) lifts as a gull-wing | bone `canopy_port` (glass + its frame rail), hinge along the roof edge, pivot (−13, 43, −14), axis Z; opens 70° up and out; when closed it must restore exactly the glass above (cockpit check) |
| Docking side | port (−X); centre 3.5 blocks from the port | latch point on the port flank below the canopy, Y 16, Z 0 |
| Nav lights / strobes | wing-tip pods X ∓30..∓32, Y 17..21 (red port, green starboard); tip strobes Z 26..28; tail-fin strobes; antenna strobe (0, 44, 30) | |
| Floodlight | chin light (−2..2, 15..17, −56) | landing light |
| Cargo pod | X ±8, Y 7..11, Z −26..+26 under the belly | static (upgrade visual possible) |

Entry and exit: right-click while `LANDED`: the first player takes the pilot seat, the second the passenger seat
("no free seat" beyond two). Dismount order: port 3.1 blocks, starboard 3.1, aft 4.7, forward 4.7, port/starboard
4.6.

Moving components: `canopy_port`, three legs, `plume_*` (4 lift + 2 main), beacons, landing light.
Existing hierarchy: `hull` (76 boxes incl. cabin, `cabin_step`, `pax_seat/pax_seat_back/pax_headrest`,
`canopy_post×2`, fuselage, belly, cargo_pod, deck_hump, deck, spine, nose_1..3, chin_light, antenna, antenna_bar,
antenna_strobe, sensor_dome, rcs×4, 2 × nacelle/bells/tail_fin/tail_fin_tip/fin_strobe, wing×12 (stepped delta),
wing_pod×2, nav_light×2, tip_strobe×2), `gear` (nose: leg_strut → leg_piston, leg_foot; mains: leg_strut →
leg_piston, leg_ankle → leg_foot, leg_foot_cap), `plume` (6 jets), `glass` (9 panes). `ShipStyle`: shadow 2.4,
gear 15 px, cull margin 3.0.

Direction: a long, low explorer with swept delta wings and a glazed tandem canopy; it should look faster and more
capable than the Skylark. Keep both seats' sightlines; the gull-wing canopy is the signature boarding motion.

#### Animation and visual states of `starhaven:kestrel`

<!-- from docs/assets/ANIMATION_SPECIFICATIONS.md -->
The three share one state machine and renderer (`SpacecraftRenderer`); only pivots differ. Pivots per craft:

| Part | Skylark | Kestrel | Condor |
|---|---|---|---|
| Hatch bone | `hatch` aft door (−6..6, 11..28, 28..29), hinge top edge (0, 28, 29) | `canopy_port` port side glass + rail (−13..−12, 25..43, −33..+5), hinge along the roof edge (−13, 43, −14) | `ramp` (−15..15, 11..39, 44..46), hinge bottom edge (0, 11, 46); rams `ram_l/_r` top mounts (∓17, 36, 45) |
| Legs (hinge pivots) | `leg_fl/fr` (∓12, 9.56, −7), `leg_rl/rr` (∓12, 9.56, 18) | `leg_nose` (0, 11, −46), `leg_l/_r` (∓15, 15.67, 14) | `leg_fl/fr` (∓24, 9.69, −50), `leg_rl/rr` (∓24, 9.69, 26) |
| Strut piston (child) | `piston` 3 px travel inside a 6 px strut | nose 4 in 6; mains 5 in 10 | 3 in 6 |
| Gear retraction today (straight up) | 5 px | 15 px | 12 px |
| Lift jets (`plume_lift_*`, down) | (±7, 8, −4), (±7, 8, 18) | (±16, 18, −4), (±16, 18, 24) | (±41, 17, 7) |
| Main jets (`plume_main_*`, aft) | 🛠 new at (±11, 22, 38) | (±8, 23, 55) | none |
| Max climb-out pitch / pivot height | 8° / 22.4 px | 6° / 24 px | 0° |
| Countdown beacon (🛠 new emissive) | front of the top fin step (−1..1, 41..43, 19..21) | on the spine behind the antenna (−2..2, 35..36, 32..34) | tail boom top (−2..2, 48..49, 46..48) |
| Landing lights (🛠 emissive in `_lights`) | two lamps on the chin underside (±3..±5, 4..5, −44..−42), facing down | chin light (−2..2, 15..17, −56) | chin light (−3..3, 14..16, −87) |
| Dock umbilical (🛠 `umbilical`) | port flank (−14, 12, 0) | port flank (≈ −14, 16, 0) | port sponson face (−27, 16, −10) |
| Condor only | `fan_l/_r` rotor bones, pivots (∓41, 24, 7), axis Y | | |

#### Animation list (shuttles)

| # | Animation | Groups | Pivot / axis | Type | Duration / speed | Loop | On | Off / transition | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| S1 | `nav_lights` | lights in `_lights` (nav lights, lit windows, displays) | — | emissive | brightness `clamp(1.3 − skyDarken, 0.45, 1.0)` | steady | always | — | renderer | ✅ |
| S2 | `strobe` | `_strobe` mask | — | emissive | double flash: on ticks 0–2 and 5–7 of every 32 | yes | always | — | renderer (`tickCount`) | ✅ |
| S3 | `hatch_cycle` (Skylark door) | `hatch` | (0, 28, 29), X | rotate | open 16 ticks (bottom edge swings aft and up to **100°**), hold 30, close 16 | no | `STATE` = `LANDED` and the client sees a passenger board or leave | closes after the hold; forced shut (8 ticks) on `COUNTDOWN`; stays shut in every other state | passenger list (no new sync) | 🛠 |
| S3k | `hatch_cycle` (Kestrel canopy) | `canopy_port` | (−13, 43, −14), Z | rotate | 12 ticks: lower edge swings out (−X) and up to **70°**; hold 30; close 12 | no | as S3 | as S3. When closed it must reproduce the cockpit glass exactly (the visibility check runs on the closed pose) | passenger list | 🛠 |
| S3c | `ramp` (Condor) | `ramp`, `ram_l`, `ram_r` | ramp (0, 11, 46), X; rams pivot at their top mounts, X, and extend their rods | rotate (+ translate rods) | 40 ticks to lower: the top edge swings aft and down **113°** until the tip rests on Y 0 at Z ≈ 72 (inside the 9-block pad) | no | lowered while `LANDED` from t = 20 (after touchdown) | raised over t 0–40 of `COUNTDOWN`; up in every other state | `STATE`, `STATE_TICKS` | 🛠 |
| S4 | `countdown_beacon` | beacon element | — | emissive (amber) | on for 6 ticks at every t % 20 = 0 (with the server's beep), t 0–100 | yes (5 flashes) | `STATE` = `COUNTDOWN` | off on leaving `COUNTDOWN` (abort → `LANDED`, or → `LAUNCHING`) | `STATE_TICKS` | 7K state, 🛠 visual |
| S5 | `igniter_glow` | `_thrust` mask, short plumes | — | emissive + scale | thrust = `0.12 × ramp(t, 75, 100)` (plume length = thrust) | no | `COUNTDOWN` t ≥ 75 | → S6 | 7K renderer | 7K |
| S6 | `ignition_hold_down` | `_thrust`, all plumes; `piston` of each leg | piston along the strut | emissive + scale; translate | thrust `0.15 + 0.85 × ramp(t, 0, 30)`; pistons extend **+1 px** over t 0–30 as the weight comes off | no | `LAUNCHING` t 0–30 (ship held on the pad, shake 0.15 → 0.8) | lift-off at t = 30 | 7K (`HOLD_TICKS`) | 7K, 🛠 pistons |
| S7 | `gear_retract` | legs (`leg_*` with piston and foot), optional `gear_door_*` | each leg's hinge pivot, axis X | rotate | 20 ticks: legs fold **aft** 90° into the belly (Kestrel nose leg folds forward); doors close over the last 4 ticks. Fallback today: straight translation up by the retraction distance | no | `LAUNCHING` t 50–70 (Wayfarer: t 20–40) | stays up through `TRANSIT` | 7K renderer `deployed = 1 − ramp(t, hold+20, hold+40)` | ✅/7K timing, 🛠 hinged fold |
| S8 | `ascent_burn` | all plumes, `_thrust` | — | emissive + scale | thrust 1.0, flicker `0.9 + 0.08 sin(1.9t) + 0.05 sin(5.3t + 1)` | yes | `LAUNCHING` t > 30 | → `TRANSIT` at t = 140 | renderer | ✅ |
| S9 | `climb_pitch` | whole body (not keyed) | about (0, pivot height, 0), X | rotate (code) | nose up to 8° (Skylark) / 6° (Kestrel), smoothstep over t 60–120 | no | `LAUNCHING` | → 0 in `TRANSIT` | `SkylarkEntity.flightPitch` | ✅ (do not model) |
| S10 | `transit_pose` | lift plumes off; main plumes on; hull full-bright | — | scale + emissive | thrust 0.7 | steady | `STATE` = `TRANSIT` (also pad trips and orbital repositioning) | → `ARRIVING` | renderer | ✅ (🛠 split plume groups) |
| S11 | `landing_lights` | landing-light elements | — | emissive (white) | fade in 10 ticks, steady | steady | `ARRIVING` t ≥ 60, `DESCENDING`, `MANEUVER` | fade out 10 ticks after `LANDED` | `STATE` | 🛠 |
| S12 | `descent_burn` | lift plumes, `_thrust` | — | emissive + scale | thrust 1.0, cut over t 144–150 | no | `ARRIVING` t 0–150 (from 90 blocks up) | → `LANDED` | renderer | ✅ |
| S13 | `gear_deploy` | legs, doors | hinge pivots, X | rotate | reverse of S7, 30 ticks | no | `ARRIVING` t 100–130 (gear sound at t 100) | stays down | renderer `deployed = ramp(t, 100, 130)` | ✅ timing, 🛠 hinged |
| S14 | `touchdown` | `piston` of each leg | along the strut | translate | compress −2 px at +2 ticks, rebound +0.5 at +6, settle 0 at +10 | no | client sees `ARRIVING/DESCENDING → LANDED` (`touchdownAt`) | — | 7K client field | 7K, 🛠 visual |
| S15 | `maneuver_hover` | lift plumes; `_thrust` | — | emissive + scale | thrust 0.35; hover 1.4 blocks up (≤ 3.0), ≤ 0.11 b/tick, turn 2.5°/tick | steady | `STATE` = `MANEUVER` | → `DESCENDING` (thrust 0.45) → `LANDED` | 7K renderer | 7K |
| S15b | `maneuver_rcs` | RCS quad elements | — | emissive flash 2 ticks (+ particles) | on input change | no | `MANEUVER` and `MOVE` ≠ 0 | — | 🛠 `MOVE` | 🛠 optional |
| S16 | `docked` | `umbilical` arm, dock lamp | umbilical root, Y | rotate + emissive | arm swings out from the port flank 60° over 20 ticks; lamp green steady | no | `LANDED` and `DOCKED` | retracts 20 ticks at `COUNTDOWN` or undock | 🛠 `DOCKED` | 🛠 |
| S17 | `fan_spin` (Condor) | `fan_l`, `fan_r` | (∓41, 24, 7), Y | rotate | `0.05 + 1.2 × thrust` rad per tick (counter-rotating) | yes | always | — | thrust value | 🛠 |

Transitions in order: `LANDED` → `COUNTDOWN` (S4, S5; S3 forced shut, S3c ramp raises) → `LAUNCHING` (S6 hold,
S8, S7 at t 50–70, S9) → `TRANSIT` (S10) → `ARRIVING` (S12, S11 from t 60, S13 at t 100–130) → `LANDED` (S14,
S11 fades). Ground parking: `LANDED` → `MANEUVER` (S15, S11) → `DESCENDING` → `LANDED` (S14). Abort during
`COUNTDOWN` returns to `LANDED` (S5 stops, beacon off). Camera shake (7K, code only): last 12 ticks of
`COUNTDOWN` 0.08, hold-down 0.15 → 0.8, arrival 0.1/0.3, maneuvering 0.03, touchdown 0.6 decaying over 10 ticks.

Manifest entry:

```json
{
 "id": "starhaven:kestrel",
 "name": "Kestrel exploration shuttle",
 "kind": "spacecraft",
 "category": "spacecraft",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": false,
 "purpose": "Tandem two-seat explorer (pilot + one passenger) with longer range.",
 "current": {
  "models": [
   "src/main/java/com/starhaven/client/ship/ShipGeometry.java (kestrel(), 108 boxes, generated)"
  ],
  "textures": [
   "assets/starhaven/textures/entity/kestrel.png",
   "assets/starhaven/textures/entity/kestrel_lights.png",
   "assets/starhaven/textures/entity/kestrel_strobe.png",
   "assets/starhaven/textures/entity/kestrel_thrust.png"
  ],
  "renderer": "entity_renderer_generated_geometry",
  "generator": "tools/art/generate_ship_textures.py",
  "java": [
   "com/starhaven/client/ship/ShipGeometry.java",
   "com/starhaven/client/ship/SpacecraftRenderer.java",
   "com/starhaven/client/ship/SpacecraftModel.java",
   "com/starhaven/client/ship/ShipRenderers.java",
   "com/starhaven/ship/CockpitSeats.java",
   "com/starhaven/ship/SkylarkEntity.java",
   "com/starhaven/space/ShipClass.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_entity",
  "files": [
   "kestrel/kestrel.bbmodel",
   "kestrel/kestrel.png",
   "kestrel/kestrel_lights.png",
   "kestrel/kestrel_strobe.png",
   "kestrel/kestrel_thrust.png",
   "kestrel/kestrel_preview_front.png",
   "kestrel/kestrel_preview_side.png",
   "kestrel/kestrel_preview_top.png",
   "kestrel/kestrel_preview_three_quarter.png",
   "kestrel/kestrel_preview_night.png",
   "kestrel/kestrel_preview_cockpit_eye.png"
  ],
  "folder": "kestrel/"
 },
 "size": {
  "blocks": [
   4.0,
   2.938,
   6.938
  ],
  "pixels": [
   64,
   47,
   111
  ],
  "footprint_note": "hitbox 3.5 x 3.0 blocks (w x h); landing pad 4 x 7 blocks; seats (delivery frame px, seat surface): pilot (0, 17, -22); passenger (0, 20, -1); eye (0, 33.32, -22); passenger (0, 36.32, -1); third-person camera 9.0 blocks"
 },
 "orientation": "entity_yaw",
 "collision": "EntityType.sized(3.5 x 3.0); solid only while LANDED; pad clearance checked by Docks.padClear",
 "selection": "entity hitbox 3.5 x 3.0 blocks; right-click to board (pilot first, then passengers), sneak-click = cargo",
 "components": [
  "hull",
  "glass (9 panes)",
  "gear: nose + 2 mains",
  "plume: 4 lift + 2 main jets",
  "canopy_port",
  "countdown beacon",
  "landing light (chin)",
  "umbilical (port)"
 ],
 "io": [
  "input: oxygen canister poured into the cabin, repair kit, fuel at a Docking Port/fuel pump",
  "output: none (dismount beside the hull: port side first)"
 ],
 "transparent": [
  "glass group (windshield, side windows): RGBA (130,205,225,26), translucent, no depth write"
 ],
 "emissive": [
  "nav lights on wing-tip pods",
  "tip, tail-fin and antenna strobes",
  "chin light",
  "lit dash",
  "bells/throats (_thrust)"
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   1024,
   1024
  ],
  "current_sheet": [
   512,
   512
  ]
 },
 "animation": {
  "classes": [
   "entity"
  ],
  "states": [
   {
    "name": "strobe",
    "groups": [],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 32,
    "speed": "on ticks 0-2 and 5-7 of 32",
    "loop": true,
    "on": "always",
    "off": "-",
    "source": "renderer tickCount (exists)",
    "layers": [
     "kestrel_strobe"
    ],
    "synced": "yes"
   },
   {
    "name": "nav_lights",
    "groups": [],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": null,
    "speed": "clamp(1.3 - skyDarken, 0.45, 1)",
    "loop": true,
    "on": "always",
    "off": "-",
    "source": "renderer (exists)",
    "layers": [
     "kestrel_lights"
    ],
    "synced": "yes"
   },
   {
    "name": "hatch_cycle",
    "groups": [
     "canopy_port"
    ],
    "pivot": [
     -13,
     43,
     -14
    ],
    "axis": "z",
    "type": "rotate",
    "duration_ticks": 12,
    "speed": "70 deg gull-wing, lower edge out and up",
    "loop": false,
    "on": "LANDED and a passenger boards or leaves",
    "off": "after 30-tick hold; forced shut at COUNTDOWN",
    "source": "passenger list (no new sync)",
    "synced": "yes"
   },
   {
    "name": "countdown_beacon",
    "groups": [
     "countdown_beacon"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 100,
    "speed": "",
    "loop": true,
    "on": "STATE == COUNTDOWN (7K)",
    "off": "leaving COUNTDOWN",
    "source": "STATE_TICKS: on 6 ticks when t % 20 == 0 (new state from the 7K flight overhaul)",
    "synced": "yes"
   },
   {
    "name": "igniter_glow",
    "groups": [
     "plume"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 25,
    "speed": "",
    "loop": false,
    "on": "COUNTDOWN t >= 75",
    "off": "LAUNCHING",
    "source": "7K renderer: thrust 0.12 * ramp(t, 75, 100)",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "ignition_hold_down",
    "groups": [
     "plume",
     "piston"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 30,
    "speed": "",
    "loop": false,
    "on": "LAUNCHING t 0..30 (7K HOLD_TICKS)",
    "off": "lift-off at t 30",
    "source": "7K renderer: thrust 0.15 + 0.85 * ramp(t, 0, 30); pistons +1 px (new)",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "gear_retract",
    "groups": [
     "leg_nose",
     "leg_l",
     "leg_r"
    ],
    "pivot": [
     [
      0,
      11,
      -46
     ],
     [
      -15,
      15.67,
      14
     ],
     [
      15,
      15.67,
      14
     ]
    ],
    "axis": "x",
    "type": "rotate",
    "duration_ticks": 20,
    "speed": "fold aft 90 deg",
    "loop": false,
    "on": "LAUNCHING t 50..70",
    "off": "stays up until ARRIVING t 100",
    "source": "7K renderer deployed = 1 - ramp(t, hold+20, hold+40); hinged fold is new (today straight translation 15 px)",
    "synced": "yes"
   },
   {
    "name": "ascent_burn",
    "groups": [
     "plume"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": null,
    "speed": "",
    "loop": true,
    "on": "LAUNCHING t > 30",
    "off": "TRANSIT at t 140",
    "source": "renderer (exists): thrust 1.0 * flicker",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "transit_pose",
    "groups": [
     "plume_main"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": null,
    "speed": "",
    "loop": true,
    "on": "STATE == TRANSIT",
    "off": "ARRIVING",
    "source": "renderer (exists): thrust 0.7, full-bright; lift/main plume split is new",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "descent_burn",
    "groups": [
     "plume_lift"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 150,
    "speed": "",
    "loop": false,
    "on": "ARRIVING t 0..150",
    "off": "LANDED",
    "source": "renderer (exists): thrust 1 - ramp(t, 144, 150)",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "gear_deploy",
    "groups": [
     "leg_nose",
     "leg_l",
     "leg_r"
    ],
    "pivot": [
     [
      0,
      11,
      -46
     ],
     [
      -15,
      15.67,
      14
     ],
     [
      15,
      15.67,
      14
     ]
    ],
    "axis": "x",
    "type": "rotate",
    "duration_ticks": 30,
    "speed": "",
    "loop": false,
    "on": "ARRIVING t 100..130",
    "off": "-",
    "source": "renderer (exists) deployed = ramp(t, 100, 130); hinged unfold is new",
    "synced": "yes"
   },
   {
    "name": "landing_lights",
    "groups": [
     "landing_lights"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": 10,
    "speed": "",
    "loop": true,
    "on": "ARRIVING t >= 60, DESCENDING, MANEUVER",
    "off": "LANDED (+10 ticks fade)",
    "source": "STATE (new visual)",
    "synced": "yes"
   },
   {
    "name": "touchdown",
    "groups": [
     "piston"
    ],
    "pivot": null,
    "type": "translate",
    "duration_ticks": 10,
    "speed": "",
    "loop": false,
    "on": "client sees ARRIVING/DESCENDING -> LANDED",
    "off": "-",
    "source": "7K client touchdownAt; -2 px at +2, +0.5 at +6, 0 at +10 (new visual)",
    "synced": "client"
   },
   {
    "name": "maneuver_hover",
    "groups": [
     "plume_lift"
    ],
    "pivot": null,
    "type": "emissive",
    "duration_ticks": null,
    "speed": "",
    "loop": true,
    "on": "STATE == MANEUVER (7K)",
    "off": "DESCENDING (0.45) -> LANDED",
    "source": "7K renderer: thrust 0.35; hover 1.4 blocks (max 3.0), 0.11 b/tick",
    "layers": [
     "kestrel_thrust"
    ],
    "synced": "yes"
   },
   {
    "name": "docked",
    "groups": [
     "umbilical",
     "dock_lamp"
    ],
    "pivot": null,
    "axis": "y",
    "type": "rotate",
    "duration_ticks": 20,
    "speed": "60 deg out",
    "loop": false,
    "on": "LANDED and DOCKED",
    "off": "COUNTDOWN or undock",
    "source": "new synced DOCKED (dockedAt is server-only today)",
    "synced": "no",
    "sync_gap": "new synced DOCKED (dockedAt is server-only today)"
   }
  ]
 },
 "limitations": [
  "check_cockpit: eye = seat + 16.32 px, >= 2.5 px clearance, forward cone yaw -24..24 / pitch -10..20, side cones yaw 55..100 / pitch 0..15, rays 400 px clear of opaque boxes; check_occupants for every seat",
  "box UV cubes only (ModelPart); every rotated cube its own bone",
  "whole-body pitch/lift comes from code (flightPitch, riderPitch); never key the root",
  "passenger must see past the pilot headrest: yaw +-14..30, pitch 0/5/10 all clear",
  "closed canopy must reproduce the checked glass exactly"
 ],
 "direction": "Long, low explorer with swept delta wings and a glazed tandem canopy; the gull-wing port canopy is its signature motion.",
 "spec_doc": "docs/assets/SPACECRAFT_SPECIFICATIONS.md#starhaven:kestrel",
 "anim_doc": "docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:kestrel"
}
```

## Reference files

- `reference/src/main/java/com/starhaven/client/ship/ShipGeometry.java`
- `reference/assets/starhaven/textures/entity/kestrel.png`
- `reference/assets/starhaven/textures/entity/kestrel_lights.png`
- `reference/assets/starhaven/textures/entity/kestrel_strobe.png`
- `reference/assets/starhaven/textures/entity/kestrel_thrust.png`
- `reference/com/starhaven/client/ship/ShipGeometry.java`
- `reference/com/starhaven/client/ship/SpacecraftRenderer.java`
- `reference/com/starhaven/client/ship/SpacecraftModel.java`
- `reference/com/starhaven/client/ship/ShipRenderers.java`
- `reference/com/starhaven/ship/CockpitSeats.java`
- `reference/com/starhaven/ship/SkylarkEntity.java`
- `reference/com/starhaven/space/ShipClass.java`
- `reference/attached/kc_kestrel_landed_head_on.jpg`
- `reference/attached/kc_kestrel_landed_front_quarter_high.jpg`
- `reference/attached/kc_kestrel_landed_aft_quarter_high.jpg`
- `reference/attached/kc_kestrel_landed_above_canopy.jpg`
