# SPOILERS — hand to the asset author without reading

> This bundle contains Stage 7 secrets (equipment, guardians, rewards). The player asked not to see them before playing.


# Starhaven asset batch `s02`

Made 2026-12-06 by `tools/assets/make_batch.py`. Minecraft Java **1.21.1**, Fabric, Java 21. You cannot see the repository: this bundle holds everything for these assets. Read **Notes for this batch** (if present) and **Technical essentials** first, then each asset section. Reference files of what exists today are in `reference/`.

<!-- regenerate: python3 tools/assets/make_batch.py starhaven:bastion_engine --name s02 --spoilers --out docs/spoilers/assets/batches -->

## Assets in this batch

| # | id | name | kind | category | priority | status | deliver as |
|---|---|---|---|---|---|---|---|
| 1 | `starhaven:bastion_engine` | The Bastion Engine | boss | bosses | high | needs_improvement | `bbmodel_entity` |

## Delivery checklist

Put everything in **one folder named `s02`** (zip it if you like), with **one sub-folder per asset** named after the id without `starhaven:` (TECHNICAL_STANDARDS §11). Paths below are relative to that folder:

- `starhaven:bastion_engine`: `bastion_engine/bastion_engine.bbmodel`, `bastion_engine/bastion_engine.png`, `bastion_engine/bastion_engine_glow.png`

Always include the editable `.bbmodel` (textures embedded) where the format has one. A revision of an asset is named `<id>_r2.bbmodel`, `<id>_r3.bbmodel`, … with a short `CHANGES_r2.md` saying what changed.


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

<!-- shared block of docs/spoilers/assets/BOSS_SPECIFICATIONS.md -->
### Conventions

- Vanilla `ModelPart` boxes, one atlas with box UV (Blockbench "Modded Entity"). 16 px = 1 block, feet on y = 0, facing -Z; x = left. The renderer adds yaw, the hover bob (Guardian 3), the burrow sink (Guardian 2) and the sentinel's death tip-over; do not bake them in.
- Texture + `_glow` layer of the same size (glow = only the lit pixels, drawn full-bright with additive blending at the brightness each section gives). Original pixel art; ruin palette: ancient stone `#3a3443 #5d5768 #857f91 #aca7b8 #d6d2df`, ancient alloy `#141a17 #25302a #3b4a40 #5a6d5f #8aa08c`, verdigris `#1d4a3e #2e6f5b #4a9a7e #78c7a6 #b6ead2`, glyph cyan `#0b3440 #17626f #27a5b6 #6fe2ee #d8fcff`, chitin `#090c08 #141c12 #22301e #35482c #557046`.
- Attacks are timed by the server; the client knows which move is under way (synced `ATTACK` / `STATE`) and how long since it began. Every wind-up must telegraph its attack clearly (the counterplay is to read it and move). Exposed states (armour 0) must look open and vulnerable.
- All guardians: woken when a player enters the arena (60-tick rumble), boss bar, never leave the arena, reset when nobody is left inside, never saved; co-op health x(1 + 0.6 per extra player, up to 4).

| Id | Public placeholder | Hitbox (blocks) | Model W x H x L (blocks) | Texture | Priority |
|---|---|---|---|---|---|
| `starhaven:ancient_sentinel` | Ruin sentinel | 0.95 x 1.1 | 1.1 x 1.16 x 1.19 | 128 x 64 | high |
| `starhaven:bastion_engine` | Guardian 1 | 2.6 x 4.2 | 3.06 x 3.88 x 1.22 | 256 x 128 | high |
| `starhaven:hollowmaw` | Guardian 2 | 2.4 x 2.1 | 2.71 x 1.54 x 7.19 | 256 x 128 | high |
| `starhaven:gyre_warden` | Guardian 3 | 3.0 x 3.0 | 2.55 x 2.12 x 2.55 | 128 x 128 | high |
| `starhaven:ancient_bolt` | Guardian projectile | 0.4 x 0.4 | sprite 0.8 | 16 x 16 (x2) | medium |

## Asset specifications

<!-- from docs/spoilers/assets/BOSS_SPECIFICATIONS.md -->
### starhaven:bastion_engine

**The Bastion Engine** (public placeholder name: "Guardian 1") — priority high / needs_improvement.

| Field | Value |
|---|---|
| Entity id | `starhaven:bastion_engine` (category monster, boss bar blue) |
| Hitbox (`sized`) | 2.6 wide x 4.2 tall blocks; eye height 3.4; tracking range 10 chunks |
| Stats | health 300, armour 12, toughness 4, speed 0.2, knockback resistance 1.0, fire immune |
| Current model | 3.06 x 3.88 x 1.22 blocks (W x H x L; 49.0 x 62.0 x 19.5 px), top at y = 62.0 px; 26 boxes, 39 parts; body middle at y = 2.125 blocks |
| Texture | `assets/starhaven/textures/entity/ancient/bastion_engine.png` + `bastion_engine_glow.png`, 256 x 128 today |
| Code | geometry `client/ancient/AncientGeometry.java#bastionEngine()` (generated by `tools/art/generate_ancients.py`), animator `BastionAnim` (`src/main/java/com/starhaven/client/ancient/AncientAnimations.java`), renderer `client/ancient/AncientRenderer.java` |

**Look.** A 3.7-block walking machine: stone-armoured hips, stout legs with shins, a broad back with two exhaust stacks, front chest plates (plate_l / plate_r) over a glowing cyan core, a helm with an amber eye slit, huge alloy fists on two-part arms (arm_* > fore_*). Ruin palette (ancient stone, alloy, verdigris, glyph cyan) plus amber.

**Where.** Mars, the Bastion great site: a domed round hall of radius 12 with four cover pillars and a dais, reached through a long vented hall.

**Behaviour and attacks.** Never the same move twice in a row. SLAM (24-tick wind-up: the right arm climbs overhead; a red dust ring of radius 2.6 marks where the target stood): 14 crush damage in the ring, then STUCK 34 ticks (26 in phase 2) with the chest plates open (exposed: armour 0). WAVE (after two slams; 30 ticks: crouch, arms out, sparks, deep hum): a cyan floor ring from 1.5 to 14 blocks at 0.6 blocks/tick, 8 damage to anyone on the ground (jump it), then VENT 24 ticks exposed. SPIN (anyone within about 4 blocks; 16-tick wind-up: arms out, orange ring of 4.6): 9 damage, blockable. CALL (once, at half health; 24 ticks): two sentinels rise. Phase 2 at <= 50 % health: shorter pauses and openings. Health 300 x (1 + 0.6 per extra player, up to 4 players).

**Synced state that drives animation.** `AncientGuardian.ATTACK` (synced int): IDLE 0, SLAM 1, WAVE 2, SPIN 3, CALL 4, STUCK 5, VENT 6; `EXPOSED` (synced bool: plates open, armour 0) during STUCK and VENT; `PHASE` (synced int 1/2). The client times the move from the change of ATTACK (`clientAttackTime`). Gait: vanilla `walkAnimation`.

**Glow layer brightness.** 0.55 + 0.1*sin(age*0.1), plus up to +0.25 ramping over the first 20 ticks of any move; while EXPOSED 0.85 + 0.15*sin(age*0.6) (the core throbs). Fades over 20 death ticks.

**Renderer.** Does not tip over on death. Meshes stand on y = 0. Shadow 1.6.

**Clips to deliver** (Blockbench animation names; 20 ticks = 1 s; numbers are what the game does today):

| Clip | Trigger | Loop | Duration | Pose (current) |
|---|---|---|---|---|
| `idle` | ATTACK = IDLE | loop | 209 ticks (torso yaw sin(age*0.03)*0.04) | slow torso sway, breathing core |
| `walk` | vanilla walkAnimation (speed*2, capped 1) | loop | stride 2*pi/0.5 = 12.6 walk-position units | legs +-0.45, shins lift 0.5, hips bob 1.2 px, arms counter-swing 0.25 |
| `slam_windup` | ATTACK = SLAM, 0..22 ticks | once | 22 ticks (SLAM_WINDUP 24 - 2) | right arm climbs overhead (-2.7 rad), forearm -0.4, torso leans back -0.15 and twists +0.25 |
| `slam_impact` | end of SLAM wind-up (tick 24): the arm falls at once | once | 2 ticks | fist hits the floor |
| `stuck` | ATTACK = STUCK, 34 ticks (26 in phase 2); EXPOSED | hold | 34 ticks | arm down in the floor (-0.9), torso bent +0.35, hips down 3 px, straining tremble; chest plates open |
| `wave_windup` | ATTACK = WAVE, 0..30 ticks | once | 30 ticks | crouch (hips down 4 px), arms out to the sides (zRot +-0.9), head up -0.3, tremble |
| `wave_release` | ATTACK = WAVE after 30 ticks | once | 6 ticks | rises from the crouch, arms swing down/forward +0.5 |
| `vent` | ATTACK = VENT, 24 ticks; EXPOSED | hold | 24 ticks | head bowed +0.3, hips down 1 px, chest plates open, exhaust stacks venting |
| `spin_windup` | ATTACK = SPIN, 0..16 ticks | once | 16 ticks | arms out horizontally (zRot +-1.3), torso coils back -0.6 rad |
| `spin` | ATTACK = SPIN from tick 12: torso spins +0.9 rad per tick | once | until the move ends | full-body torso spin with arms out |
| `call` | ATTACK = CALL, 24 ticks | hold | 24 ticks | head thrown back -0.6, arms raised outward 0.6 |
| `plates_open` | EXPOSED = true (any move) | hold | eases in about 4 ticks | plate_l yaw +0.9, plate_r -0.9 (swing open on hinges) |
| `phase2` | PHASE = 2 (NEW, optional visual) | state | static | e.g. cracked plates, brighter seams (glow layer variant) |
| `death` | vanilla deathTime 0 -> 20 (NEW, optional) | once, hold | 20 ticks | collapse onto the knees, core goes dark |

**Part tree** (pivot relative to parent, abs = model space px; x = left, -y = up, y = 0 feet, -z = forward):

```
hips  pivot=[0, -30, 0] abs=[0, -30, 0]  boxes=1 (pelvis)
  leg_l  pivot=[9, 2, 0] abs=[9, -28, 0]  boxes=1 (thigh)
    shin_l  pivot=[0, 13, 0] abs=[9, -15, 0]  boxes=3 (knee, shin_box, foot)
  leg_r  pivot=[-9, 2, 0] abs=[-9, -28, 0]  boxes=1 (thigh_2)
    shin_r  pivot=[0, 13, 0] abs=[-9, -15, 0]  boxes=3 (knee_2, shin_box_2, foot_2)
  torso  pivot=[0, -3, 0] abs=[0, -33, 0]  boxes=4 (back, core, stack_l, stack_r)
    plate_l  pivot=[11, 0, -2] abs=[11, -33, -2]  boxes=1 (front_plate)
    plate_r  pivot=[-11, 0, -2] abs=[-11, -33, -2]  boxes=1 (front_plate_2)
    head  pivot=[0, -18, -1] abs=[0, -51, -1]  boxes=3 (helm, eye, crest_fin)
    arm_l  pivot=[14, -15, 1] abs=[14, -48, 1] rest-rot(deg)=[0, 0, -8]  boxes=2 (shoulder, upper)
      fore_l  pivot=[0, 14, 0] abs=[14, -34, 1] rest-rot(deg)=[15, 0, 0]  boxes=2 (forearm, fist)
    arm_r  pivot=[-14, -15, 1] abs=[-14, -48, 1] rest-rot(deg)=[0, 0, 8]  boxes=2 (shoulder_2, upper_2)
      fore_r  pivot=[0, 14, 0] abs=[-14, -34, 1] rest-rot(deg)=[15, 0, 0]  boxes=2 (forearm_2, fist_2)
```

| Group (keep the name) | Abs pivot (px) | Axes animated today |
|---|---|---|
| `hips` | [0, -30, 0] | y |
| `leg_l` | [9, -28, 0] | xRot |
| `shin_l` | [9, -15, 0] | xRot |
| `leg_r` | [-9, -28, 0] | xRot |
| `shin_r` | [-9, -15, 0] | xRot |
| `torso` | [0, -33, 0] | xRot, yRot, zRot |
| `plate_l` | [11, -33, -2] | yRot |
| `plate_r` | [-11, -33, -2] | yRot |
| `head` | [0, -51, -1] | xRot |
| `arm_l` | [14, -48, 1] | xRot, zRot |
| `arm_r` | [-14, -48, 1] | xRot, zRot |
| `fore_r` | [-14, -34, 1] | xRot |

Current animator (authoritative formulas; `ramp(t, n)` = clamp(t/n, 0, 1)):

```java
public static final class BastionAnim implements CreatureModel.Animator {
    private final ModelPart hips, legL, legR, shinL, shinR, torso, plateL, plateR, head, armL, armR, foreL, foreR;

    public BastionAnim(ModelPart root) {
        hips = root.getChild("hips");
        legL = hips.getChild("leg_l");
        legR = hips.getChild("leg_r");
        shinL = legL.getChild("shin_l");
        shinR = legR.getChild("shin_r");
        torso = hips.getChild("torso");
        plateL = torso.getChild("plate_l");
        plateR = torso.getChild("plate_r");
        head = torso.getChild("head");
        armL = torso.getChild("arm_l");
        armR = torso.getChild("arm_r");
        foreL = armL.getChild("fore_l");
        foreR = armR.getChild("fore_r");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        AncientGuardian g = (AncientGuardian) e;
        float pos = e.walkAnimation.position(partial), amt = Math.min(1, e.walkAnimation.speed(partial) * 2);
        legL.xRot += Mth.sin(pos * 0.5f) * 0.45f * amt;
        legR.xRot -= Mth.sin(pos * 0.5f) * 0.45f * amt;
        shinL.xRot += Math.max(0, Mth.sin(pos * 0.5f + 1)) * 0.5f * amt;
        shinR.xRot += Math.max(0, -Mth.sin(pos * 0.5f + 1)) * 0.5f * amt;
        hips.y += Math.abs(Mth.cos(pos * 0.5f)) * 1.2f * amt;
        armL.xRot -= Mth.sin(pos * 0.5f) * 0.25f * amt;
        armR.xRot += Mth.sin(pos * 0.5f) * 0.25f * amt;
        torso.yRot += Mth.sin(age * 0.03f) * 0.04f;
        float t = g.clientAttackTime(partial);
        switch (g.attack()) {
            case BastionEngine.SLAM -> {
                // the right arm climbs over the head through the whole wind-up, then falls at once
                float k = ramp(t, BastionEngine.SLAM_WINDUP - 2);
                armR.xRot -= 2.7f * k;
                foreR.xRot -= 0.4f * k;
                torso.xRot -= 0.15f * k;
                torso.yRot += 0.25f * k;
            }
            case BastionEngine.STUCK -> {
                armR.xRot -= 0.9f;
                foreR.xRot -= 0.2f;
                torso.xRot += 0.35f;
                hips.y += 3;
                torso.zRot += Mth.sin(age * 2.2f) * 0.02f;
            }
            case BastionEngine.WAVE -> {
                float k = ramp(t, BastionEngine.WAVE_WINDUP);
                if (t < BastionEngine.WAVE_WINDUP) {
                    hips.y += 4 * k;
                    armL.zRot += 0.9f * k;
                    armR.zRot -= 0.9f * k;
                    head.xRot -= 0.3f * k;
                    torso.zRot += Mth.sin(age * 3f) * 0.015f * k;
                } else {
                    float r = 1 - ramp(t - BastionEngine.WAVE_WINDUP, 6);
                    hips.y += 4 * r;
                    armL.xRot += 0.5f * r;
                    armR.xRot += 0.5f * r;
                }
            }
            case BastionEngine.VENT -> {
                head.xRot += 0.3f;
                hips.y += 1;
            }
            case BastionEngine.SPIN -> {
                float k = ramp(t, BastionEngine.SPIN_WINDUP);
                armL.zRot += 1.3f * k;
                armR.zRot -= 1.3f * k;
                torso.yRot += -0.6f * k + (t > BastionEngine.SPIN_WINDUP - 4 ? (t - BastionEngine.SPIN_WINDUP + 4) * 0.9f : 0);
            }
            case BastionEngine.CALL -> {
                head.xRot -= 0.6f;
                armL.zRot += 0.6f;
                armR.zRot -= 0.6f;
            }
            default -> {}
        }
        if (g.exposed()) {
            plateL.yRot += 0.9f;
            plateR.yRot -= 0.9f;
        }
    }
}
```

**Deliver** (format `bbmodel_entity`): `bastion_engine/bastion_engine.bbmodel` (Blockbench Modded Entity, box UV, 16 px = 1 block, feet at y = 0, facing -Z), `bastion_engine/bastion_engine.png` and `bastion_engine/bastion_engine_glow.png` (same size, power of two, at most 256 x 256), with the clips above. Keep the hitbox and the group names in the table (or list renames).

Manifest entry:

```json
{
 "id": "starhaven:bastion_engine",
 "name": "The Bastion Engine",
 "kind": "boss",
 "category": "bosses",
 "priority": "high",
 "status": "needs_improvement",
 "spoiler": true,
 "purpose": "Never the same move twice in a row.",
 "current": {
  "models": [
   "src/main/java/com/starhaven/client/ancient/AncientGeometry.java#bastionEngine()"
  ],
  "textures": [
   "assets/starhaven/textures/entity/ancient/bastion_engine.png",
   "assets/starhaven/textures/entity/ancient/bastion_engine_glow.png"
  ],
  "renderer": "entity_renderer_generated_geometry",
  "generator": "tools/art/generate_ancients.py",
  "java": [
   "src/main/java/com/starhaven/client/ancient/AncientAnimations.java",
   "src/main/java/com/starhaven/client/ancient/AncientRenderer.java",
   "src/main/java/com/starhaven/ancient/entity/BastionEngine.java"
  ]
 },
 "deliver": {
  "format": "bbmodel_entity",
  "files": [
   "bastion_engine/bastion_engine.bbmodel",
   "bastion_engine/bastion_engine.png",
   "bastion_engine/bastion_engine_glow.png"
  ],
  "folder": "bastion_engine/"
 },
 "size": {
  "blocks": [
   3.06,
   3.88,
   1.22
  ],
  "pixels": [
   49.0,
   62.0,
   19.5
  ],
  "footprint_note": "hitbox 2.6 x 4.2 blocks; model may overhang"
 },
 "orientation": "entity_yaw",
 "collision": "entity hitbox 2.6 x 4.2",
 "selection": "hitbox",
 "components": [],
 "io": [],
 "transparent": [],
 "emissive": [
  "bastion_engine_glow.png layer: 0.55 + 0.1*sin(age*0.1), plus up to +0.25 ramping over the first 20 ticks of any move; while EXPOSED 0.85 + 0.15*sin(age*0.6) (the core throbs). Fades over 20 death ticks."
 ],
 "texture": {
  "px_per_block": 16,
  "max_sheet": [
   256,
   256
  ],
  "current_sheet": [
   256,
   128
  ]
 },
 "animation": {
  "classes": [
   "entity"
  ],
  "states": [
   {
    "name": "idle",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": true,
    "on": "ATTACK = IDLE",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "slow torso sway, breathing core",
    "synced": "yes"
   },
   {
    "name": "walk",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": true,
    "on": "vanilla walkAnimation (speed*2, capped 1)",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "legs +-0.45, shins lift 0.5, hips bob 1.2 px, arms counter-swing 0.25",
    "synced": "yes"
   },
   {
    "name": "slam_windup",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = SLAM, 0..22 ticks",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "right arm climbs overhead (-2.7 rad), forearm -0.4, torso leans back -0.15 and twists +0.25",
    "synced": "yes"
   },
   {
    "name": "slam_impact",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "end of SLAM wind-up (tick 24): the arm falls at once",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "fist hits the floor",
    "synced": "yes"
   },
   {
    "name": "stuck",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = STUCK, 34 ticks (26 in phase 2); EXPOSED",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "arm down in the floor (-0.9), torso bent +0.35, hips down 3 px, straining tremble; chest plates open",
    "synced": "yes"
   },
   {
    "name": "wave_windup",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = WAVE, 0..30 ticks",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "crouch (hips down 4 px), arms out to the sides (zRot +-0.9), head up -0.3, tremble",
    "synced": "yes"
   },
   {
    "name": "wave_release",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = WAVE after 30 ticks",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "rises from the crouch, arms swing down/forward +0.5",
    "synced": "yes"
   },
   {
    "name": "vent",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = VENT, 24 ticks; EXPOSED",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "head bowed +0.3, hips down 1 px, chest plates open, exhaust stacks venting",
    "synced": "yes"
   },
   {
    "name": "spin_windup",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = SPIN, 0..16 ticks",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "arms out horizontally (zRot +-1.3), torso coils back -0.6 rad",
    "synced": "yes"
   },
   {
    "name": "spin",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = SPIN from tick 12: torso spins +0.9 rad per tick",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "full-body torso spin with arms out",
    "synced": "yes"
   },
   {
    "name": "call",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "ATTACK = CALL, 24 ticks",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "head thrown back -0.6, arms raised outward 0.6",
    "synced": "yes"
   },
   {
    "name": "plates_open",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "EXPOSED = true (any move)",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "plate_l yaw +0.9, plate_r -0.9 (swing open on hinges)",
    "synced": "yes"
   },
   {
    "name": "phase2",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "PHASE = 2 (NEW, optional visual)",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "e.g. cracked plates, brighter seams (glow layer variant)",
    "synced": "yes"
   },
   {
    "name": "death",
    "groups": [],
    "pivot": null,
    "type": [
     "rotate",
     "translate"
    ],
    "duration_ticks": null,
    "speed": null,
    "loop": false,
    "on": "vanilla deathTime 0 -> 20 (NEW, optional)",
    "off": null,
    "source": "synced ATTACK/EXPOSED/PHASE",
    "pose": "collapse onto the knees, core goes dark",
    "synced": "yes"
   }
  ]
 },
 "limitations": [
  "vanilla ModelPart boxes, box UV",
  "attack timing is fixed by the server constants listed"
 ],
 "direction": "more sculpted, readable silhouette; strong wind-up poses that telegraph each attack; open/exposed states must be obvious",
 "spec_doc": "docs/spoilers/assets/BOSS_SPECIFICATIONS.md#starhaven:bastion_engine"
}
```

## Reference files

- `reference/src/main/java/com/starhaven/client/ancient/AncientGeometry.java`
- `reference/assets/starhaven/textures/entity/ancient/bastion_engine.png`
- `reference/assets/starhaven/textures/entity/ancient/bastion_engine_glow.png`
- `reference/src/main/java/com/starhaven/client/ancient/AncientAnimations.java`
- `reference/src/main/java/com/starhaven/client/ancient/AncientRenderer.java`
- `reference/src/main/java/com/starhaven/ancient/entity/BastionEngine.java`
