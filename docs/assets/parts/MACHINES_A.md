## Machines A — shared conventions

> Part file of the machine asset specifications (workstream ASSETS-MACHINES-A). Categories: power generation, energy
> storage, oxygen & life support, industrial machinery, resource extraction, manufacturing, agriculture & cooking.
> Animations: `docs/assets/parts/ANIMATIONS_MACHINES_A.md`. Manifest: `docs/assets/manifest/machines_a.json`.
> Every `### starhaven:<id>` section below is self-contained except for these conventions — **hand this block to the
> asset author with every batch.**

| Topic | Convention (read from the code) |
|---|---|
| Units | 1 block = 16 px. Coordinates in **block pixels** (0..16) of the model, origin at the block's lower north-west corner: x → east, y → up, z → south. |
| Facing | Machines with `facing` are modelled **facing north**: the front (screen/door/intake the player sees) is the north face, z = 0. Placement sets `facing` to the *opposite* of the placer's look, so the front faces the player. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — we write the blockstate; you model north only. |
| Multiblocks | Modelled **whole, in one frame** (fusion reactor 2×2×2 = 0..32 px on every axis; wind turbine 1×3×1 = y 0..48 plus rotor clearance). We slice it into per-cell models. Cell coords: x = right, y = up, z = back (+z) from the controller at cell (0,0,0). Elements must stay within **−16…32 px** of their own cell after slicing (Minecraft model limit). |
| Model format | Blockbench **Java Block/Item** project (`.bbmodel`) + exported Minecraft JSON models. Cuboids only; rotation in **22.5° steps on one axis** per element (−45, −22.5, 0, 22.5, 45). No mesh, no per-face UV rotation tricks the JSON can't express. Static machines: `java_block_model`. Machines with moving parts: `bbmodel_block_animated` (moving parts as separate groups, each exported as its own JSON model with the stated pivot; we spin/translate them in a block-entity renderer — Blockbench keyframes are reference only). |
| Layers | Each machine is split into named groups exported as separate JSON models: `body` (always shown), state layers (`lit`/`unlit`, `working`/`idle`, `level_N`, `charge_N`, `water_N`, …) and moving parts `anim_<name>`. We wire them into a multipart blockstate. Keep state layers small (only what changes). |
| Textures | 16 px per block (pixel art, not high-res). Pack each machine onto **64×64 atlas pages** `<id>_0.png`, `<id>_1.png`… (a page = 4×4 blocks of texels). Animated textures: vertical strip of 16 px frames (or the element's UV size) + `.png.mcmeta` with `frametime`. Original art only, no noise fills, no recolours of vanilla/other mods. |
| Transparency / emission | Set by the face's **tint index**: `9` = emissive (full-bright), `8` = translucent (glass), `10` = both (glowing glass/plasma). Applies to models under `models/block/machine/` (MachineRenderModel). Use alpha only on tint-8/10 faces; cutout alpha (0 or 255) elsewhere. |
| Palette (base hex) | enamel `#e3e8eb`, enamel shade `#c8d0d6`, graphite `#2d3239`, graphite dark `#1d2127`, steel `#8d969e`, rubber `#2a2d32`, copper `#b86a34`, brass `#c9a02a`, teal `#2bb3a8`, orange `#f08a24`, O₂ blue `#3384da`, water `#2a76ad`, hazard `#f2c53d`, red `#d8392f`, navy `#243656`; screen `#071820` (highlight `#5fdff4`); lamps green `#6be07a`, amber `#ffb347`, red `#ff4a3d`, cyan `#5fdff4`, blue `#74b8f4`; plasma `#f0d8ff`/`#b070ff`; glass `#b8e4f2` at α 70. |
| Colour code | orange = power / danger, O₂ blue = oxygen, water blue = water, green = OK / idle, amber = working, red = stopped / fault, cyan = information. |
| Power sockets | Power cables and oxygen pipes are vanilla-style pipes with a 6×6 core (5..11) and arms (5,5,0)→(11,11,5). They connect to **any** face of a conductor block, so every face that can meet a cable needs a solid plate/gland at 5..11 × 5..11 reaching the block boundary. |
| Collision | Deliver `collision.json`: 1–8 coarse boxes `[x1,y1,z1,x2,y2,z2]` in north-facing px covering every part ≥ 2 px (thin fins/rods may be left out). The selection outline uses the same boxes. We put them into `MachineShapeData`/`AutomationShapeData`, which turn them per facing. A non-full model also needs `noOcclusion()` on the block — our job. |
| Previews | `preview_off.png` / `preview_on.png` (or `preview.png`): 3/4 front view, 512×512, transparent background. |
| Delivery | `incoming/<id>/<id>.bbmodel`, `incoming/<id>/models/<layer>.json`, `incoming/<id>/models/anim_<group>.json`, `incoming/<id>/textures/<id>_<n>.png` (+ `.mcmeta`), `incoming/<id>/collision.json`, previews. Texture references inside the JSON: `starhaven:block/machine/<id>_<n>`. |
| Final location (ours) | `src/main/resources/assets/starhaven/models/block/machine/<id>/<layer>.json`, moving parts as `…/<id>/ber_<group>.json`, textures `…/textures/block/machine/<id>_<n>.png`. We write the blockstate and the item model. |
| Quality bar | Create / Immersive Engineering level of mechanical readability, but original: distinctive silhouette (not a box), recesses and negative space, exposed internals (pipes, cables, tanks, coils), varied heights, integrated displays, functional motion. The **Fusion Reactor** is the reference — see `starhaven:fusion_reactor`. |
| Status words | ✅ implemented = exists in the game today. 🛠 planned = to be built from this spec. “Available after integration” = done on branch `worktree-agent-a0809cebc1ecb35ee` (commit c9cd1e5, pilot v2, not merged), not yet on main. |

**Skipped here (other workstreams or fine as they are):** shipyard/flagship consoles, hub and project consoles,
research station, survey scanner, deep-space relay, navigation array, observatory, horizon array, docking port,
Odyssey decor, greenhouse glass, crops and plants, ancient-ruin and other spoiler content (spoiler content goes only to
`docs/spoilers/assets/`). Ordinary building blocks and ores are not machines and are not listed.

## Power generation

### starhaven:solar_panel

**Solar Panel** · Stage 1 · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Solar Panel — `starhaven:solar_panel` (block) |
| Purpose | Basic generator: 10 E/t in full sunlight on Earth, 15 E/t on the Moon, scaled by sunlight and Mars dust; nothing at night or under a roof. |
| Process | Every tick it adds sunlight-dependent energy to its grid; no inventory, no state change visible today. |
| Current blockstate | `assets/starhaven/blockstates/solar_panel.json` (properties: none) |
| Current models | • `assets/starhaven/models/block/solar_panel.json` |
| Current textures | • `assets/starhaven/textures/block/solar_panel_side.png`<br>• `assets/starhaven/textures/block/solar_panel_top.png` |
| Existing rendering ✅ | baked JSON: one 16×6×16 slab element (`solar_panel_top`/`_side`, 16×16 px). No block-entity renderer. Generator: `tools/art/generate_textures.py`. |
| Java | • `com/starhaven/block/SolarPanelBlock.java`<br>• `com/starhaven/machine/SolarPanelBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×7×16 px (x×y×z) |
| Footprint | Single block, a low panel; built in long rows and arrays. |
| Geometry 🛠 | Envelope 16×≤7×16 px. Graphite perimeter frame 1 px wide at y 5–7 that runs to the block edge on all four sides so neighbouring panels form one continuous frame; PV sheet 14×14 at y 5.5–6.5 (cells painted as a 4 px grid with thin steel bus lines); underneath, two steel cross rails (y 3–5) on a centre post 6×6 (x/z 5..11, y 0–3) that doubles as the socket for a cable from below; a 3×2×3 junction box under one corner with an orange gland. Flat (horizontal) panel: the block has no facing, so a tilted panel would tilt the same way everywhere. |
| Orientation | No facing property: one model for every placement. Design it to read well from all four sides (no single front). |
| Collision / selection | Current: `SolarPanelBlock.SHAPE` = box(0,0,0,16,6,16). Required: one box 0,0,0→16,7,16 (or ≤ 7 px top); keep it ≤ 8 px so players walk over arrays. |
| Components | • PV cell sheet (hero)<br>• perimeter frame<br>• support rails + centre post<br>• junction box with cable gland |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ); on a 7 px panel the side arms (y 5..11) partly float above the frame — accept, or feed panels from below through the centre post |
| Transparent | • optional: glass cover over the cells (tint 8), only if the cells under it are modelled |
| Emissive | • none (no on/off state exists) |
| State layers | • `body` — always |
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:solar_panel) |
| Texture | 16 px/block, 64×64 atlas pages `solar_panel_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/solar_panel/solar_panel.bbmodel`<br>• `incoming/solar_panel/models/body.json`<br>• `incoming/solar_panel/textures/solar_panel_0.png  (+ solar_panel_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/solar_panel/collision.json`<br>• `incoming/solar_panel/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/solar_panel/body.json`<br>• `assets/starhaven/textures/block/machine/solar_panel_<n>.png — texture refs starhaven:block/machine/solar_panel_<n>` |
| Limitations | • No facing and no lit/output state: the panel cannot show output or track the sun without new code (output sync).<br>• Placed in large arrays: keep triangle/quad count low (≤ 30 elements). |
| Visual direction | Clean white-framed photovoltaic tile with deep navy cells and a fine steel grid; reads as precision hardware, not a textured slab. |

### starhaven:advanced_solar_panel

**Advanced Solar Panel** · Stage 2 · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Advanced Solar Panel — `starhaven:advanced_solar_panel` (block) |
| Purpose | Twice the Solar Panel output (multiplier 2), same sunlight rules; the orbital/station-era panel. |
| Process | Same as the Solar Panel with ×2 output. |
| Current blockstate | `assets/starhaven/blockstates/advanced_solar_panel.json` (properties: none) |
| Current models | • `assets/starhaven/models/block/advanced_solar_panel.json` |
| Current textures | • `assets/starhaven/textures/block/advanced_solar_panel_side.png`<br>• `assets/starhaven/textures/block/advanced_solar_panel_top.png` |
| Existing rendering ✅ | baked JSON slab 16×6×16 (`advanced_solar_panel_top`/`_side`). No BER. Generator: `tools/art/generate_textures_stage2.py`. |
| Java | • `com/starhaven/block/SolarPanelBlock.java`<br>• `com/starhaven/machine/SolarPanelBlockEntity.java (advanced)` |
| Size | 1×1×1 block(s); envelope 16×8×16 px (x×y×z) |
| Footprint | Single block, low; arrays. |
| Geometry 🛠 | Envelope 16×≤8×16. Same frame rule as the Solar Panel (frame to the block edge so arrays join) but visibly a step up: darker high-efficiency cells (navy, with brass bus bars), a 1 px raised glass cover, cooling fins under the sheet (5–6 graphite fins 0.5 px), and a small gimbal hub (4×4) on the centre post. |
| Orientation | No facing property: one model for every placement. Design it to read well from all four sides (no single front). |
| Collision / selection | Current: box(0,0,0,16,6,16). Required: one box 0,0,0→16,8,16. |
| Components | • high-efficiency cell sheet (hero)<br>• glass cover<br>• cooling fins<br>• gimbal hub<br>• frame |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • glass cover (tint 8) |
| Emissive | • none |
| State layers | • `body` — always |
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:advanced_solar_panel) |
| Texture | 16 px/block, 64×64 atlas pages `advanced_solar_panel_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/advanced_solar_panel/advanced_solar_panel.bbmodel`<br>• `incoming/advanced_solar_panel/models/body.json`<br>• `incoming/advanced_solar_panel/textures/advanced_solar_panel_0.png  (+ advanced_solar_panel_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/advanced_solar_panel/collision.json`<br>• `incoming/advanced_solar_panel/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/advanced_solar_panel/body.json`<br>• `assets/starhaven/textures/block/machine/advanced_solar_panel_<n>.png — texture refs starhaven:block/machine/advanced_solar_panel_<n>` |
| Limitations | • No facing/state, as the Solar Panel. |
| Visual direction | The premium sibling of the Solar Panel: same family frame, darker cells, brass and fins. |

### starhaven:fuel_cell_generator

**Fuel Cell Generator** · Stage 3 (Mars) · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fuel Cell Generator — `starhaven:fuel_cell_generator` (block) |
| Purpose | Backup power for nights and dust storms: burns one Fuel Canister over 10 s for 30 E/t, only while the grid needs it. |
| Process | Starts when generation does not cover demand or batteries are < 90 %; consumes the canister in slot 0 over 200 ticks; `lit` = burning. |
| Current blockstate | `assets/starhaven/blockstates/fuel_cell_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/fuel_cell_generator.json`<br>• `assets/starhaven/models/block/fuel_cell_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/fuel_cell_generator_front.png`<br>• `assets/starhaven/textures/block/fuel_cell_generator_front_on.png`<br>• `assets/starhaven/textures/block/fuel_cell_generator_side.png`<br>• `assets/starhaven/textures/block/fuel_cell_generator_top.png` |
| Existing rendering ✅ | baked JSON cube, parent `minecraft:block/orientable` (front/side/top 16×16; `_on` swaps the front). No BER. Generator: `tools/art/generate_textures_stage3.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/machine/FuelCellBlockEntity.java (ProcessMachine, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | A narrower body (12×13 px) on a 14×14 graphite plinth (2 px, rubber feet). Hero: the **cell stack** — 12–14 thin plates (graphite/steel alternating, 0.5–1 px) between two copper end plates, exposed through an open window on the left side (x 1–3, y 4–12). Front: canister receptacle (a recessed slot shaped like a canister, orange latch), a small status display. Back: fuel inlet pipe and the power gland at 5..11. Top: a vent stack 4×4 with a louvred cap. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • cell stack behind a side window (hero)<br>• canister receptacle + latch<br>• vent stack<br>• status display<br>• fuel inlet pipe<br>• power gland |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (Fuel Canister); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0) |
| Transparent | • side window glass (tint 8) if used |
| Emissive | • display + status lamp (lit layer)<br>• cell-stack glow strips between plates (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | processing — cell glow; exhaust fan (details: ANIMATIONS_MACHINES_A.md#starhaven:fuel_cell_generator) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_cell_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/fuel_cell_generator/fuel_cell_generator.bbmodel`<br>• `incoming/fuel_cell_generator/models/body.json`<br>• `incoming/fuel_cell_generator/models/lit.json`<br>• `incoming/fuel_cell_generator/models/unlit.json`<br>• `incoming/fuel_cell_generator/models/anim_fan.json`<br>• `incoming/fuel_cell_generator/textures/fuel_cell_generator_0.png  (+ fuel_cell_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fuel_cell_generator/collision.json`<br>• `incoming/fuel_cell_generator/preview_off.png`<br>• `incoming/fuel_cell_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_cell_generator/body.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/lit.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/fuel_cell_generator_<n>.png — texture refs starhaven:block/machine/fuel_cell_generator_<n>` |
| Limitations | • Block is not `noOcclusion()` today: any non-full model needs it set (our job).<br>• Burn progress is not synced (menu only). |
| Visual direction | Compact white power module with an honest, visible cell stack — a hydrogen fuel cell you could service. |

### starhaven:vent_generator

**Hydrothermal Vent Generator** · Stage 5 (Europa) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Hydrothermal Vent Generator — `starhaven:vent_generator` (block) |
| Purpose | Power from Europa's sea-floor vents: in water, within 3 blocks of a hydrothermal vent, 35 E/t per vent (max 2). |
| Process | Every 20 ticks counts vents in reach and sets its output; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/vent_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/vent_generator.json`<br>• `assets/starhaven/models/block/vent_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/vent_generator_front.png`<br>• `assets/starhaven/textures/block/vent_generator_front_on.png`<br>• `assets/starhaven/textures/block/vent_generator_side.png`<br>• `assets/starhaven/textures/block/vent_generator_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). No BER. Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.VENT)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, placed under water on the sea floor near a vent. |
| Geometry 🛠 | Low turbine housing (14×8×14) on four stilt legs (2×2, y 0–5) with an open intake funnel underneath (widening downward, 10×10 at y 0) — it stands over hot water; a mesh guard ring around the funnel; the impeller (hero) visible through a top grille; a sealed generator pod at the back with the power gland. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • intake funnel on stilts<br>• impeller behind grille (hero)<br>• generator pod<br>• mesh guard |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: needs water at/above/north of the block and a vent within 3 blocks |
| Transparent | • none (grilles are cutout: alpha 0/255 only) |
| Emissive | • amber status lamp + heat-exchanger slit (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | environment — impeller (details: ANIMATIONS_MACHINES_A.md#starhaven:vent_generator) |
| Texture | 16 px/block, 64×64 atlas pages `vent_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/vent_generator/vent_generator.bbmodel`<br>• `incoming/vent_generator/models/body.json`<br>• `incoming/vent_generator/models/lit.json`<br>• `incoming/vent_generator/models/unlit.json`<br>• `incoming/vent_generator/models/anim_impeller.json`<br>• `incoming/vent_generator/textures/vent_generator_0.png  (+ vent_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/vent_generator/collision.json`<br>• `incoming/vent_generator/preview_off.png`<br>• `incoming/vent_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/vent_generator/body.json`<br>• `assets/starhaven/models/block/machine/vent_generator/lit.json`<br>• `assets/starhaven/models/block/machine/vent_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/vent_generator/ber_impeller.json`<br>• `assets/starhaven/textures/block/machine/vent_generator_<n>.png — texture refs starhaven:block/machine/vent_generator_<n>` |
| Limitations | • Not waterloggable (MachineBlock): the cell is dry, so open/negative space in the model shows air inside the sea. Keep the silhouette fairly solid or we add waterlogging (code).<br>• Not `noOcclusion()` today. |
| Visual direction | Rugged deep-sea hardware: white pressure housing, graphite stilts, orange guard bands, a visible impeller. |

### starhaven:geothermal_generator

**Geothermal Generator** · Stage 5 (Venus/Mercury) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Geothermal Generator — `starhaven:geothermal_generator` (block) |
| Purpose | Power from lava within 4 blocks below: 25 E/t per lava block (max 3), ×1.4 on hot worlds. |
| Process | Every 20 ticks counts lava below and sets output; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/geothermal_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/geothermal_generator.json`<br>• `assets/starhaven/models/block/geothermal_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/geothermal_generator_front.png`<br>• `assets/starhaven/textures/block/geothermal_generator_front_on.png`<br>• `assets/starhaven/textures/block/geothermal_generator_side.png`<br>• `assets/starhaven/textures/block/geothermal_generator_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). No BER. Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.GEOTHERMAL)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block over lava-bearing ground. |
| Geometry 🛠 | Short heavy cylinder (12 px Ø as an octagon of boxes, y 2–12) sunk into a 16×2×16 base plate with bolts; radial heat-exchanger fins (8 graphite fins, 1 px) round the sides; a vertical slot on the front showing the glowing core (hero); a probe collar on the bottom; steam relief valve + gauge on top; power gland at the back. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • heat core seen through a slot (hero)<br>• radial fins<br>• base plate<br>• relief valve + gauge |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: lava 1–4 blocks below |
| Transparent | • none |
| Emissive | • core slot (lit layer, animated texture)<br>• status lamp |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | powered — core heat (details: ANIMATIONS_MACHINES_A.md#starhaven:geothermal_generator) |
| Texture | 16 px/block, 64×64 atlas pages `geothermal_generator_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/geothermal_generator/geothermal_generator.bbmodel`<br>• `incoming/geothermal_generator/models/body.json`<br>• `incoming/geothermal_generator/models/lit.json`<br>• `incoming/geothermal_generator/models/unlit.json`<br>• `incoming/geothermal_generator/textures/geothermal_generator_0.png  (+ geothermal_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/geothermal_generator/collision.json`<br>• `incoming/geothermal_generator/preview_off.png`<br>• `incoming/geothermal_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/geothermal_generator/body.json`<br>• `assets/starhaven/models/block/machine/geothermal_generator/lit.json`<br>• `assets/starhaven/models/block/machine/geothermal_generator/unlit.json`<br>• `assets/starhaven/textures/block/machine/geothermal_generator_<n>.png — texture refs starhaven:block/machine/geothermal_generator_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Industrial, heavy and hot: graphite fins and white cladding around an orange-glowing heart. |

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
| Collision / selection | pilot v1 (main) and v2 (branch) boxes are listed below; deliver new boxes per cell (cells 0–2, north-facing, px within the cell) and for the compact form we scale. |
| Components | • rotor (hero, BER)<br>• nacelle with cooling grille + spinner<br>• mast with ladder + flange rings<br>• foundation + inverter cabinet with screen<br>• aviation lamp (always on)<br>• tail vane, anemometer |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts (parts too)<br>• environment: open sky above, an atmosphere |
| Transparent | • none |
| Emissive | • cabinet screen (lit layer)<br>• aviation lamp: always emissive (red) |
| State layers | • `body (whole tower; we slice into body_c0..c2)` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_hub` — BER, modelled around (8,8,8)<br>• `anim_blade` — one blade pointing +y from (8,8,8); drawn 3× at 120° |
| Animation | environment — rotor (details: ANIMATIONS_MACHINES_A.md#starhaven:wind_turbine) |
| Texture | 16 px/block, 64×64 atlas pages `wind_turbine_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/wind_turbine/wind_turbine.bbmodel`<br>• `incoming/wind_turbine/models/body.json`<br>• `incoming/wind_turbine/models/lit.json`<br>• `incoming/wind_turbine/models/unlit.json`<br>• `incoming/wind_turbine/models/anim_hub.json`<br>• `incoming/wind_turbine/models/anim_blade.json`<br>• `incoming/wind_turbine/textures/wind_turbine_0.png  (+ wind_turbine_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/wind_turbine/collision.json`<br>• `incoming/wind_turbine/preview_off.png`<br>• `incoming/wind_turbine/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/wind_turbine/body.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/lit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/unlit.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/ber_hub.json`<br>• `assets/starhaven/models/block/machine/wind_turbine/ber_blade.json`<br>• `assets/starhaven/textures/block/machine/wind_turbine_<n>.png — texture refs starhaven:block/machine/wind_turbine_<n>` |
| Limitations | • Blade tips must stay inside the clearance cells (radius ≤ 23 px around (8,41)) or they clip into blocks the game allows there.<br>• Model elements must stay within −16…32 px of each cell model after slicing (the whole tower is 0…48 in y; we slice).<br>• Compact form (old saves) is the whole model scaled ×1/3 — keep the rotor separable. |
| Visual direction | The player calls the pilots a good start; push to Create/IE quality: elegant tapered mast, sculpted nacelle, real blade twist, white with orange tips. |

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
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:wind_turbine_part) |
| Texture | 16 px/block, 64×64 atlas pages `wind_turbine_part_<n>.png` |
| Deliver | Nothing separate — delivered with its parent model. |
| Final paths (ours) | — |
| Limitations | • No item and no loot; pick-block gives the Wind Turbine. |
| Visual direction | See starhaven:wind_turbine. |

### starhaven:geyser_tap

**Geyser Tap** · Stage 5 (Enceladus) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Geyser Tap — `starhaven:geyser_tap` (block) |
| Purpose | Captures geyser eruptions on Enceladus (vent in the 3×3 below or beside it) into a surge buffer and releases ~30 E/t per vent between eruptions. |
| Process | Each eruption (3 s of every 400-tick vent cycle) adds 200 E/tick to the surge (max 40,000); output = min(surge, 30·vents + surge/400); `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/geyser_tap.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/geyser_tap.json`<br>• `assets/starhaven/models/block/geyser_tap_on.json` |
| Current textures | • `assets/starhaven/textures/block/geyser_tap_front.png`<br>• `assets/starhaven/textures/block/geyser_tap_front_on.png`<br>• `assets/starhaven/textures/block/geyser_tap_side.png`<br>• `assets/starhaven/textures/block/geyser_tap_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.GEYSER, geyserTick)`<br>• `com/starhaven/destination/GeyserVentBlock.java (phase)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block placed directly on / beside a geyser vent. |
| Geometry 🛠 | A steel cap (12×6×12) clamped to the ground by a graphite collar with 4 bolted clamps (y 0–3); a vertical pressure column; a pressure-release valve with orange handwheel and a large round gauge on the front (hero: the needle shows the stored surge); an insulated outlet pipe leaving the side to a turbine pod with the power gland. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • pressure gauge with needle (hero)<br>• release valve + handwheel<br>• clamped collar<br>• turbine pod + outlet pipe |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: a geyser vent in x/z −1..1, y −2..0 around it |
| Transparent | • none |
| Emissive | • status lamp (lit layer)<br>• gauge back-light (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | environment, level — gauge needle; eruption kick (details: ANIMATIONS_MACHINES_A.md#starhaven:geyser_tap) |
| Texture | 16 px/block, 64×64 atlas pages `geyser_tap_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/geyser_tap/geyser_tap.bbmodel`<br>• `incoming/geyser_tap/models/body.json`<br>• `incoming/geyser_tap/models/lit.json`<br>• `incoming/geyser_tap/models/unlit.json`<br>• `incoming/geyser_tap/models/anim_needle.json`<br>• `incoming/geyser_tap/models/anim_valve.json`<br>• `incoming/geyser_tap/textures/geyser_tap_0.png  (+ geyser_tap_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/geyser_tap/collision.json`<br>• `incoming/geyser_tap/preview_off.png`<br>• `incoming/geyser_tap/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/geyser_tap/body.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/lit.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/unlit.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/ber_needle.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/ber_valve.json`<br>• `assets/starhaven/textures/block/machine/geyser_tap_<n>.png — texture refs starhaven:block/machine/geyser_tap_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Eruption plume particles come from the vent block itself and pass through the tap. |
| Visual direction | Cryo-industrial pressure equipment: white cap, graphite clamps, a big readable gauge, blue-white frost accents. |

### starhaven:tidal_generator

**Tidal Generator** · Stage 5D (Halcyon) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Tidal Generator — `starhaven:tidal_generator` (block) |
| Purpose | Tidal power in the sea: needs ≥ 12 water sources around it; output follows the tide (two highs a day), up to 48 E/t on Neridia. |
| Process | Every 20 ticks computes tide strength from the day time and the world; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/tidal_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/tidal_generator.json`<br>• `assets/starhaven/models/block/tidal_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/tidal_generator_front.png`<br>• `assets/starhaven/textures/block/tidal_generator_front_on.png`<br>• `assets/starhaven/textures/block/tidal_generator_side.png`<br>• `assets/starhaven/textures/block/tidal_generator_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage5_worlds.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.TIDAL)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block in open sea water. |
| Geometry 🛠 | An open frame (graphite posts 2×2 at the corners, cross braces) holding a horizontal paddle drum (hero, axis x, Ø 10, 6 paddles) through the middle; a sealed white gearbox/generator pod on the right side (x 12–16) with the power gland; a top beam with a marker lamp. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The drum axis runs left–right (x) so the paddles face the front/back current. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • paddle drum (hero)<br>• open frame<br>• sealed gearbox pod<br>• marker lamp |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: ≥ 12 water source blocks around |
| Transparent | • none |
| Emissive | • marker lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_drum` — BER |
| Animation | environment — paddle drum (details: ANIMATIONS_MACHINES_A.md#starhaven:tidal_generator) |
| Texture | 16 px/block, 64×64 atlas pages `tidal_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/tidal_generator/tidal_generator.bbmodel`<br>• `incoming/tidal_generator/models/body.json`<br>• `incoming/tidal_generator/models/lit.json`<br>• `incoming/tidal_generator/models/unlit.json`<br>• `incoming/tidal_generator/models/anim_drum.json`<br>• `incoming/tidal_generator/textures/tidal_generator_0.png  (+ tidal_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/tidal_generator/collision.json`<br>• `incoming/tidal_generator/preview_off.png`<br>• `incoming/tidal_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/tidal_generator/body.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/lit.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/tidal_generator_<n>.png — texture refs starhaven:block/machine/tidal_generator_<n>` |
| Limitations | • Not waterloggable: the cell is dry inside the sea; an open frame shows an air pocket. Either keep the drum housing closed (a shrouded drum) or we add waterlogging (code). |
| Visual direction | Marine engineering: white gearbox pod, graphite frame, orange paddle tips, barnacle-free and clean. |

### starhaven:updraft_turbine

**Updraft Turbine** · Stage 6E (Elysian, Zephyria) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Updraft Turbine — `starhaven:updraft_turbine` (block) |
| Purpose | Power from thermals: open air ≥ 16 blocks straight down and open sky above; up to 60 E/t by day on Zephyria. |
| Process | Every 20 ticks checks the drop and sky and sets output; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/updraft_turbine.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/updraft_turbine.json`<br>• `assets/starhaven/models/block/updraft_turbine_on.json` |
| Current textures | • `assets/starhaven/textures/block/updraft_turbine_front.png`<br>• `assets/starhaven/textures/block/updraft_turbine_front_on.png`<br>• `assets/starhaven/textures/block/updraft_turbine_side.png`<br>• `assets/starhaven/textures/block/updraft_turbine_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage6_elysian.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.UPDRAFT)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block that hangs out over a cliff edge (air below it). |
| Geometry 🛠 | A horizontal ducted fan: ring cowling (14×6×14 octagon, y 5–11) open top and bottom, a 5-blade fan (hero) on a vertical axis inside, streamers/tell-tales on the rim; a mounting bracket and a control box on the **front** (toward the cliff/player) that clamps to the neighbouring block; nothing under the fan (air below). |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The player stands on the cliff when placing, so the front (bracket) faces the cliff and the back faces the drop. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • ducted fan (hero)<br>• ring cowling with rim streamers<br>• cliff bracket + control box |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — the bracket side is where cables arrive in practice |
| Transparent | • none |
| Emissive | • control-box lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_fan` — BER |
| Animation | environment — fan; streamers (details: ANIMATIONS_MACHINES_A.md#starhaven:updraft_turbine) |
| Texture | 16 px/block, 64×64 atlas pages `updraft_turbine_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/updraft_turbine/updraft_turbine.bbmodel`<br>• `incoming/updraft_turbine/models/body.json`<br>• `incoming/updraft_turbine/models/lit.json`<br>• `incoming/updraft_turbine/models/unlit.json`<br>• `incoming/updraft_turbine/models/anim_fan.json`<br>• `incoming/updraft_turbine/models/anim_streamers.json`<br>• `incoming/updraft_turbine/textures/updraft_turbine_0.png  (+ updraft_turbine_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/updraft_turbine/collision.json`<br>• `incoming/updraft_turbine/preview_off.png`<br>• `incoming/updraft_turbine/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/updraft_turbine/body.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/lit.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/unlit.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/ber_fan.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/ber_streamers.json`<br>• `assets/starhaven/textures/block/machine/updraft_turbine_<n>.png — texture refs starhaven:block/machine/updraft_turbine_<n>` |
| Limitations | • Placed with air below: the underside is seen a lot — finish it. |
| Visual direction | Light airy sky-world tech: white cowling, pale teal accents, fluttering pennants. |

### starhaven:wave_generator

**Wave Generator** · Stage 6E (Elysian, Pelagia) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Wave Generator — `starhaven:wave_generator` (block) |
| Purpose | Power from swell on the open sea surface (water below, sky above, ≥ 24 blocks of open sea in two directions); about 40 E/t on Pelagia. |
| Process | Every 20 ticks checks fetch and sets output (rising and falling with the sets); `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/wave_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/wave_generator.json`<br>• `assets/starhaven/models/block/wave_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/wave_generator_front.png`<br>• `assets/starhaven/textures/block/wave_generator_front_on.png`<br>• `assets/starhaven/textures/block/wave_generator_side.png`<br>• `assets/starhaven/textures/block/wave_generator_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage6_elysian.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/EnvironmentGenerator.java (Kind.WAVE)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block standing on the water surface (water in the cell below). |
| Geometry 🛠 | A boxy pump housing (10×10×8, back half) on a pontoon base (16×3×16, y 0–3); a pivot arm (hero) hinged at the housing's front, reaching forward to a buoy float (6×4×6) at the front edge; a hydraulic ram between arm and housing. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The float arm points to the front. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • buoy float on pivot arm (hero)<br>• hydraulic ram<br>• pump housing<br>• pontoon base |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • housing lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_arm` — BER: arm + float<br>• `anim_ram` — BER: ram piston |
| Animation | environment — bob (details: ANIMATIONS_MACHINES_A.md#starhaven:wave_generator) |
| Texture | 16 px/block, 64×64 atlas pages `wave_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/wave_generator/wave_generator.bbmodel`<br>• `incoming/wave_generator/models/body.json`<br>• `incoming/wave_generator/models/lit.json`<br>• `incoming/wave_generator/models/unlit.json`<br>• `incoming/wave_generator/models/anim_arm.json`<br>• `incoming/wave_generator/models/anim_ram.json`<br>• `incoming/wave_generator/textures/wave_generator_0.png  (+ wave_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/wave_generator/collision.json`<br>• `incoming/wave_generator/preview_off.png`<br>• `incoming/wave_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/wave_generator/body.json`<br>• `assets/starhaven/models/block/machine/wave_generator/lit.json`<br>• `assets/starhaven/models/block/machine/wave_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/wave_generator/ber_arm.json`<br>• `assets/starhaven/models/block/machine/wave_generator/ber_ram.json`<br>• `assets/starhaven/textures/block/machine/wave_generator_<n>.png — texture refs starhaven:block/machine/wave_generator_<n>` |
| Limitations | • The float must stay inside the cell (y ≥ 0): the cell below is water and is not ours to draw in. |
| Visual direction | Bright marine float in orange/white over a graphite pontoon; readable motion from the shore. |

### starhaven:lightning_harvester

**Lightning Harvester** · Stage 6F (Obsidian, Tempest) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Lightning Harvester — `starhaven:lightning_harvester` (block) |
| Purpose | A capacitor charged only by lightning striking the conductor column on top (lightning rod, spire rock, iron bars, copper block, cut copper, up to 16 blocks). |
| Process | Each strike adds 100,000 E (cap 300,000); machines draw from it like a battery and it passes charge into other batteries at ≤ 2,000 E/t; `lit` = stored > 0. |
| Current blockstate | `assets/starhaven/blockstates/lightning_harvester.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/lightning_harvester.json`<br>• `assets/starhaven/models/block/lightning_harvester_on.json` |
| Current textures | • `assets/starhaven/textures/block/lightning_harvester_front.png`<br>• `assets/starhaven/textures/block/lightning_harvester_front_on.png`<br>• `assets/starhaven/textures/block/lightning_harvester_side.png`<br>• `assets/starhaven/textures/block/lightning_harvester_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. A strike spawns server particles (electric sparks) at the top. Generator: `tools/art/generate_textures_stage6_obsidian.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/obsidian/LightningHarvester.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; the player stacks a vanilla lightning rod (or another conductor) on top. |
| Geometry 🛠 | Capacitor drum (12 px Ø octagon, y 2–12) on a graphite plinth; three insulator stacks (ribbed ceramic white) round the top; a top terminal plate (8×2×8, copper) centred at x/z 4..12 that visually receives the lightning rod standing on the block above; coil rings (copper) around the drum; four charge bands on the front (hero: they fill with stored charge). |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • capacitor drum with charge bands (hero)<br>• top terminal for the rod above<br>• insulator stacks<br>• coil rings |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (not the top: the conductor column stands there)<br>• environment: conductor column above |
| Transparent | • none |
| Emissive | • charge bands (level layers)<br>• coil flash (strike) |
| State layers | • `body` — always<br>• `lit` — lit=true (stored > 0)<br>• `unlit` — lit=false<br>• `charge_0..4` — proposed `charge` property, see sync |
| Animation | level, interaction — charge bands; strike flash (details: ANIMATIONS_MACHINES_A.md#starhaven:lightning_harvester) |
| Texture | 16 px/block, 64×64 atlas pages `lightning_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/lightning_harvester/lightning_harvester.bbmodel`<br>• `incoming/lightning_harvester/models/body.json`<br>• `incoming/lightning_harvester/models/lit.json`<br>• `incoming/lightning_harvester/models/unlit.json`<br>• `incoming/lightning_harvester/models/charge_0.json`<br>• `incoming/lightning_harvester/models/charge_1.json`<br>• `incoming/lightning_harvester/models/charge_2.json`<br>• `incoming/lightning_harvester/models/charge_3.json`<br>• `incoming/lightning_harvester/models/charge_4.json`<br>• `incoming/lightning_harvester/models/anim_coils.json`<br>• `incoming/lightning_harvester/textures/lightning_harvester_0.png  (+ lightning_harvester_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/lightning_harvester/collision.json`<br>• `incoming/lightning_harvester/preview_off.png`<br>• `incoming/lightning_harvester/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/lightning_harvester/body.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_0.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_1.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_2.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_3.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_4.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/ber_coils.json`<br>• `assets/starhaven/textures/block/machine/lightning_harvester_<n>.png — texture refs starhaven:block/machine/lightning_harvester_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• The rod is a separate (vanilla or Starhaven) block above: the model must not occupy the cell above. |
| Visual direction | Storm tech: ceramic insulators, copper coils, cool blue charge glow. |

### starhaven:fissure_tap

**Fissure Tap** · Stage 6F (Obsidian, Infernum) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Fissure Tap — `starhaven:fissure_tap` (block) |
| Purpose | Strong geothermal power only on Infernum: on or beside a magma fissure (3×3 below + 4 sides), 90 E/t per fissure (max 2). |
| Process | Every 20 ticks counts fissures; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/fissure_tap.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/fissure_tap.json`<br>• `assets/starhaven/models/block/fissure_tap_on.json` |
| Current textures | • `assets/starhaven/textures/block/fissure_tap_front.png`<br>• `assets/starhaven/textures/block/fissure_tap_front_on.png`<br>• `assets/starhaven/textures/block/fissure_tap_side.png`<br>• `assets/starhaven/textures/block/fissure_tap_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage6_obsidian.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/obsidian/FissureTap.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block over/beside a fissure. |
| Geometry 🛠 | A heat-shielded probe (hero) on four splayed legs reaching down to the ground (legs 2×2 at the corners, angled 22.5°), the probe tip at y 0–3 glowing red-hot; a radiator fin stack (y 9–15) above; a heat shield skirt (steel) round the probe; power gland at the back. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • red-hot probe tip (hero)<br>• splayed legs<br>• radiator fin stack<br>• heat shield |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: magma fissure below or beside |
| Transparent | • none |
| Emissive | • probe tip + fin glow (lit layer, animated) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | powered — heat pulse (details: ANIMATIONS_MACHINES_A.md#starhaven:fissure_tap) |
| Texture | 16 px/block, 64×64 atlas pages `fissure_tap_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/fissure_tap/fissure_tap.bbmodel`<br>• `incoming/fissure_tap/models/body.json`<br>• `incoming/fissure_tap/models/lit.json`<br>• `incoming/fissure_tap/models/unlit.json`<br>• `incoming/fissure_tap/textures/fissure_tap_0.png  (+ fissure_tap_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fissure_tap/collision.json`<br>• `incoming/fissure_tap/preview_off.png`<br>• `incoming/fissure_tap/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fissure_tap/body.json`<br>• `assets/starhaven/models/block/machine/fissure_tap/lit.json`<br>• `assets/starhaven/models/block/machine/fissure_tap/unlit.json`<br>• `assets/starhaven/textures/block/machine/fissure_tap_<n>.png — texture refs starhaven:block/machine/fissure_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Volcanic industry: graphite and heat-blued steel with an orange-white glowing probe. |

### starhaven:gravimetric_generator

**Gravimetric Generator** · Stage 6G (Nyx, Umbra) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Gravimetric Generator — `starhaven:gravimetric_generator` (block) |
| Purpose | Power from a gravity well's tidal flux on Umbra: 45 E/t, −1 per block above the core (min 20); nothing outside a well. |
| Process | Every 20 ticks checks the well zone; `lit` = output > 0. |
| Current blockstate | `assets/starhaven/blockstates/gravimetric_generator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/gravimetric_generator.json`<br>• `assets/starhaven/models/block/gravimetric_generator_on.json` |
| Current textures | • `assets/starhaven/textures/block/gravimetric_generator_front.png`<br>• `assets/starhaven/textures/block/gravimetric_generator_front_on.png`<br>• `assets/starhaven/textures/block/gravimetric_generator_side.png`<br>• `assets/starhaven/textures/block/gravimetric_generator_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). No BER. Generator: `tools/art/generate_textures_stage6_nyx.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/nyx/GravimetricGenerator.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Open frame (four graphite posts + top ring) over a dark base plate; suspended inside, a slowly spinning crystal ring (hero, 10 px Ø) with four proof masses on short arms; violet graviton crystal glints; a readout panel on the front post. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • spinning crystal ring with proof masses (hero)<br>• open frame<br>• base plate<br>• readout |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• environment: inside a gravity well zone on Umbra |
| Transparent | • crystal (tint 10 = translucent + emissive, while lit) |
| Emissive | • crystals + readout (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_ring` — BER |
| Animation | powered — ring (details: ANIMATIONS_MACHINES_A.md#starhaven:gravimetric_generator) |
| Texture | 16 px/block, 64×64 atlas pages `gravimetric_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/gravimetric_generator/gravimetric_generator.bbmodel`<br>• `incoming/gravimetric_generator/models/body.json`<br>• `incoming/gravimetric_generator/models/lit.json`<br>• `incoming/gravimetric_generator/models/unlit.json`<br>• `incoming/gravimetric_generator/models/anim_ring.json`<br>• `incoming/gravimetric_generator/textures/gravimetric_generator_0.png  (+ gravimetric_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/gravimetric_generator/collision.json`<br>• `incoming/gravimetric_generator/preview_off.png`<br>• `incoming/gravimetric_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/gravimetric_generator/body.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/lit.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/ber_ring.json`<br>• `assets/starhaven/textures/block/machine/gravimetric_generator_<n>.png — texture refs starhaven:block/machine/gravimetric_generator_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Eerie precision instrument: black frame, violet crystal light, slow hypnotic motion. |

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
| Collision / selection | Per-cell boxes `fusion_reactor/0..7` and `fusion_reactor/compact` (main, listed below; v2 on the branch adds corner posts). Deliver new per-cell boxes (cell-local px). Current boxes (px, north-facing): `fusion_reactor/0` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {10, 13, 10, 16, 16, 16}, {2, 13, 2, 5, 16, 5}; `fusion_reactor/1` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {0, 13, 10, 6, 16, 16}, {11, 13, 2, 14, 16, 5}; `fusion_reactor/2` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {10, 13, 0, 16, 16, 6}, {2, 13, 11, 5, 16, 14}; `fusion_reactor/3` (MachineShapeData): {0, 0, 0, 16, 13, 16}, {0, 13, 0, 6, 16, 6}, {11, 13, 11, 14, 16, 14}; `fusion_reactor/4` (MachineShapeData): {10, 0, 10, 16, 14, 16}, {2, 0, 2, 5, 15, 5}, {2, 12, 2, 16, 15, 16}; `fusion_reactor/5` (MachineShapeData): {0, 0, 10, 6, 14, 16}, {11, 0, 2, 14, 15, 5}, {0, 12, 2, 14, 15, 16}; `fusion_reactor/6` (MachineShapeData): {10, 0, 0, 16, 14, 6}, {2, 0, 11, 5, 15, 14}, {2, 12, 0, 16, 15, 14}; `fusion_reactor/7` (MachineShapeData): {0, 0, 0, 6, 14, 6}, {11, 0, 11, 14, 15, 14}, {0, 12, 0, 14, 15, 14}; `fusion_reactor/compact` (MachineShapeData): {0, 0, 0, 16, 6.5, 16}, {5, 6.5, 5, 11, 15, 11}, {1, 6.5, 1, 2.5, 15.5, 2.5}, {13.5, 6.5, 1, 15, 15.5, 2.5}, {1, 6.5, 13.5, 2.5, 15.5, 15}, {13.5, 6.5, 13.5, 15, 15.5, 15}, {1, 14, 1, 15, 15.5, 15}. |
| Components | • plasma core column in glass (hero, BER sheath)<br>• segmented magnet torus<br>• confinement rings (v2)<br>• coolant risers + manifolds<br>• crown frame with hazard faces<br>• control desk with display + lamps<br>• fuel intake hopper |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) — every cell conducts<br>• fuel: slot 0 (Fusion Fuel Pellet / Cryo Fusion Pellet) through any face of any cell (part cells pass hopper input to the controller); also loaded from the panel<br>• coolant: water or `#starhaven:fusion_coolant` (ice, packed/blue ice, snow, every Starhaven ice) touching ≥ 2 of the 6 sides — show coolant inlets/flanges on the outer faces |
| Transparent | • containment glass (tint 8)<br>• plasma sheath (tint 10, BER additive) |
| Emissive | • plasma column (lit layer, animated `fusion_plasma`)<br>• desk display + lamps (lit/unlit)<br>• ring lamps (v2, only while lit)<br>• crown amber lamp |
| State layers | • `body (whole machine; we slice into body_c0..c7)` — always<br>• `lit` — lit=true: plasma column<br>• `unlit` — lit=false: dark electrode<br>• `anim_core` — BER plasma sheath<br>• `anim_ring_lower / anim_ring_upper` — BER confinement rings (+ _lamps) |
| Animation | powered, processing — plasma pulse; confinement rings; plasma swirl (details: ANIMATIONS_MACHINES_A.md#starhaven:fusion_reactor) |
| Texture | 16 px/block, 64×64 atlas pages `fusion_reactor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/fusion_reactor/fusion_reactor.bbmodel`<br>• `incoming/fusion_reactor/models/body.json`<br>• `incoming/fusion_reactor/models/lit.json`<br>• `incoming/fusion_reactor/models/unlit.json`<br>• `incoming/fusion_reactor/models/anim_core.json`<br>• `incoming/fusion_reactor/models/anim_ring_lower.json`<br>• `incoming/fusion_reactor/models/anim_ring_upper.json`<br>• `incoming/fusion_reactor/textures/fusion_reactor_0.png  (+ fusion_reactor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fusion_reactor/collision.json`<br>• `incoming/fusion_reactor/preview_off.png`<br>• `incoming/fusion_reactor/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fusion_reactor/body.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/lit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/unlit.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_core.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_ring_lower.json`<br>• `assets/starhaven/models/block/machine/fusion_reactor/ber_ring_upper.json`<br>• `assets/starhaven/textures/block/machine/fusion_reactor_<n>.png — texture refs starhaven:block/machine/fusion_reactor_<n>` |
| Limitations | • Elements within −16…32 px (the whole machine spans 0…32 — fine).<br>• Compact form = whole model ×0.5 (we generate it).<br>• Coolant must be able to touch: do not draw solid skirts beyond the block faces. |
| Visual direction | **Style reference** for every machine (player: "the strongest example — exposed components, structural frame, visible core"). Make it the flagship: denser engineering, same clarity. |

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
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:fusion_reactor_part) |
| Texture | 16 px/block, 64×64 atlas pages `fusion_reactor_part_<n>.png` |
| Deliver | Nothing separate — delivered with its parent model. |
| Final paths (ours) | — |
| Limitations | • No item, no loot. |
| Visual direction | See starhaven:fusion_reactor. |

### starhaven:odyssey_reactor

**Odyssey Reactor** · Stage 6 (Odyssey flagship) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Odyssey Reactor — `starhaven:odyssey_reactor` (block) |
| Purpose | The Odyssey's reactor in its engineering room: right-click opens the Reactor panel (status, switch; burns fuel into the ship's battery). |
| Process | No block entity and no block state beyond `facing`; the ship's reactor state lives in the Odyssey record (server) and is shown only in the panel. |
| Current blockstate | `assets/starhaven/blockstates/odyssey_reactor.json` (properties: facing) |
| Current models | • `assets/starhaven/models/block/odyssey_reactor.json` |
| Current textures | • `assets/starhaven/textures/block/odyssey_reactor_front.png`<br>• `assets/starhaven/textures/block/odyssey_reactor_side.png`<br>• `assets/starhaven/textures/block/odyssey_reactor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, front/side/top 16×16). Constant light level 9. Generator: `tools/art/generate_textures_stage6.py`. |
| Java | • `com/starhaven/odyssey/OdysseyBlocks.java (REACTOR, InteractiveBlocks.UsableFacing)`<br>• `com/starhaven/odyssey/OdysseyPanels.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block at the REACTOR anchor of the generated Odyssey interior (engineering, deck 1). |
| Geometry 🛠 | A containment column (hero): graphite base 14×3×14 with bolts, a glass mid-section (10×9×10, y 3–12) showing a plasma filament, a top cap with conduits fanning out to the four upper edges (the ship's power trunk), a small status plate on the front. Ship-grade: more refined than the fusion reactor, less bulky. |
| Orientation | `facing` (UsableFacing): the clicked face if horizontal, otherwise opposite the player's look; model north-facing. |
| Collision / selection | Current: full block (`Shapes.block()`). Required: coarse boxes as for machines; the room needs walk-around space, keep it ≤ 14×16×14. |
| Components | • plasma column in glass (hero)<br>• base<br>• conduit crown<br>• status plate |
| I/O faces | • none (not a power or oxygen conductor; the ship's power reaches grids through `ship_power_tap`)<br>• interaction: right-click → Reactor panel |
| Transparent | • glass column (tint 8) |
| Emissive | • plasma filament (tint 10, animated texture)<br>• status plate |
| State layers | • `body` — always |
| Animation | continuous — plasma (details: ANIMATIONS_MACHINES_A.md#starhaven:odyssey_reactor) |
| Texture | 16 px/block, 64×64 atlas pages `odyssey_reactor_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/odyssey_reactor/odyssey_reactor.bbmodel`<br>• `incoming/odyssey_reactor/models/body.json`<br>• `incoming/odyssey_reactor/textures/odyssey_reactor_0.png  (+ odyssey_reactor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/odyssey_reactor/collision.json`<br>• `incoming/odyssey_reactor/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/odyssey_reactor/body.json`<br>• `assets/starhaven/textures/block/machine/odyssey_reactor_<n>.png — texture refs starhaven:block/machine/odyssey_reactor_<n>` |
| Limitations | • Fixed spot in the generated interior: must stay 1 block (a taller reactor would need the interior regenerated).<br>• Shape is `Shapes.block()`; non-cube needs `noOcclusion()` (code). |
| Visual direction | The ship's heart: a glowing violet filament in a crisp white/graphite column, matching the Fusion Reactor family. |

## Energy storage

### starhaven:battery

**Battery** · Stage 1 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Battery — `starhaven:battery` (block) |
| Purpose | Stores 40,000 E for the night; keeps its charge on the item when broken. |
| Process | Charges from the grid's surplus and discharges into demand; every second sets `charge` 0–4 from stored/capacity (≥ 1 while not empty). |
| Current blockstate | `assets/starhaven/blockstates/battery.json` (properties: charge, facing) |
| Current models | • `assets/starhaven/models/block/battery_0.json`<br>• `assets/starhaven/models/block/battery_1.json`<br>• `assets/starhaven/models/block/battery_2.json`<br>• `assets/starhaven/models/block/battery_3.json`<br>• `assets/starhaven/models/block/battery_4.json` |
| Current textures | • `assets/starhaven/textures/block/battery_front_0.png`<br>• `assets/starhaven/textures/block/battery_front_1.png`<br>• `assets/starhaven/textures/block/battery_front_2.png`<br>• `assets/starhaven/textures/block/battery_front_3.png`<br>• `assets/starhaven/textures/block/battery_front_4.png`<br>• `assets/starhaven/textures/block/battery_side.png`<br>• `assets/starhaven/textures/block/battery_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable); 5 front textures `battery_front_0..4` (charge segments). Generator: `tools/art/generate_textures.py`. |
| Java | • `com/starhaven/block/BatteryBlock.java`<br>• `com/starhaven/machine/BatteryBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; often in rows next to each other. |
| Geometry 🛠 | Squat white cell (13×11×11) on a dark base (16×2×16 plinth inset 1 px, rubber feet); on the front a gauge window with **four** vertical charge segments (hero); two copper terminals with orange/graphite caps on top; a bus strap; vent slots on the sides; power socket plates at 5..11 on back and sides. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • charge gauge, 4 segments (hero)<br>• copper terminals<br>• white cell casing<br>• plinth |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • lit charge segments (charge layers)<br>• status lamp: red at 0, green ≥ 1 |
| State layers | • `body` — always<br>• `charge_0 .. charge_4` — charge=N: N segments lit |
| Animation | level — charge gauge; flow pulse (optional) (details: ANIMATIONS_MACHINES_A.md#starhaven:battery) |
| Texture | 16 px/block, 64×64 atlas pages `battery_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/battery/battery.bbmodel`<br>• `incoming/battery/models/body.json`<br>• `incoming/battery/models/charge_0.json`<br>• `incoming/battery/models/charge_1.json`<br>• `incoming/battery/models/charge_2.json`<br>• `incoming/battery/models/charge_3.json`<br>• `incoming/battery/models/charge_4.json`<br>• `incoming/battery/models/anim_pulse.json`<br>• `incoming/battery/textures/battery_0.png  (+ battery_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/battery/collision.json`<br>• `incoming/battery/preview_off.png`<br>• `incoming/battery/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/battery/body.json`<br>• `assets/starhaven/models/block/machine/battery/charge_0.json`<br>• `assets/starhaven/models/block/machine/battery/charge_1.json`<br>• `assets/starhaven/models/block/machine/battery/charge_2.json`<br>• `assets/starhaven/models/block/machine/battery/charge_3.json`<br>• `assets/starhaven/models/block/machine/battery/charge_4.json`<br>• `assets/starhaven/models/block/machine/battery/ber_pulse.json`<br>• `assets/starhaven/textures/block/machine/battery_<n>.png — texture refs starhaven:block/machine/battery_<n>` |
| Limitations | • Not `noOcclusion()` today (needs it for a non-full model).<br>• The block also has an unused `lit` property (always false) — ignore it. |
| Visual direction | Friendly, compact energy cell; the gauge must read at 6 blocks. |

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
| Collision / selection | Main: one full box (listed below). v2 branch: 7 boxes following the rack. Deliver new boxes. Current boxes (px, north-facing): `battery_bank` (MachineShapeData): {0, 0, 0, 16, 16, 16}. |
| Components | • four cells with gauges (hero)<br>• bus bar + cable loom<br>• frame<br>• status lamp<br>• copper straps (v2 pulse path) |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • gauge segments per charge level<br>• status lamp<br>• pulse quads (v2 BER, full-bright) |
| State layers | • `body` — always<br>• `charge_0 .. charge_4` — charge=N<br>• `anim_pulse` — BER (v2): one small lit block 1×0.5×1 px |
| Animation | level — charge gauges; charge pulses (details: ANIMATIONS_MACHINES_A.md#starhaven:battery_bank) |
| Texture | 16 px/block, 64×64 atlas pages `battery_bank_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/battery_bank/battery_bank.bbmodel`<br>• `incoming/battery_bank/models/body.json`<br>• `incoming/battery_bank/models/charge_0.json`<br>• `incoming/battery_bank/models/charge_1.json`<br>• `incoming/battery_bank/models/charge_2.json`<br>• `incoming/battery_bank/models/charge_3.json`<br>• `incoming/battery_bank/models/charge_4.json`<br>• `incoming/battery_bank/models/anim_pulse.json`<br>• `incoming/battery_bank/textures/battery_bank_0.png  (+ battery_bank_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/battery_bank/collision.json`<br>• `incoming/battery_bank/preview_off.png`<br>• `incoming/battery_bank/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/battery_bank/body.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_0.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_1.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_2.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_3.json`<br>• `assets/starhaven/models/block/machine/battery_bank/charge_4.json`<br>• `assets/starhaven/models/block/machine/battery_bank/ber_pulse.json`<br>• `assets/starhaven/textures/block/machine/battery_bank_<n>.png — texture refs starhaven:block/machine/battery_bank_<n>` |
| Limitations | • Path coordinates of the v2 pulse follow the v2 straps; a new model must tell us its strap path (start/end px). |
| Visual direction | Data-centre-clean energy rack: white cells, graphite frame, copper, green gauges. Less cube, more rack. |

### starhaven:storm_capacitor

**Storm Capacitor** · Stage 6F (Obsidian, Tempest) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Storm Capacitor — `starhaven:storm_capacitor` (block) |
| Purpose | High-capacity battery made of storm cells: 400,000 E (ten Batteries). |
| Process | Behaves like every battery: `charge` 0–4 from stored/capacity. |
| Current blockstate | `assets/starhaven/blockstates/storm_capacitor.json` (properties: charge, facing, lit) |
| Current models | • `assets/starhaven/models/block/storm_capacitor_0.json`<br>• `assets/starhaven/models/block/storm_capacitor_1.json`<br>• `assets/starhaven/models/block/storm_capacitor_2.json`<br>• `assets/starhaven/models/block/storm_capacitor_3.json`<br>• `assets/starhaven/models/block/storm_capacitor_4.json` |
| Current textures | • `assets/starhaven/textures/block/storm_capacitor_front_0.png`<br>• `assets/starhaven/textures/block/storm_capacitor_front_1.png`<br>• `assets/starhaven/textures/block/storm_capacitor_front_2.png`<br>• `assets/starhaven/textures/block/storm_capacitor_front_3.png`<br>• `assets/starhaven/textures/block/storm_capacitor_front_4.png`<br>• `assets/starhaven/textures/block/storm_capacitor_side.png`<br>• `assets/starhaven/textures/block/storm_capacitor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable); 5 front textures `storm_capacitor_front_0..4`. Generator: `tools/art/generate_textures_stage6_obsidian.py`. |
| Java | • `com/starhaven/block/BatteryBlock.java`<br>• `com/starhaven/obsidian/StormCapacitor.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Fat ribbed cylinder (14 px Ø octagon, y 2–13) on a graphite base; four blue glow bands round the body (hero: they fill with charge); on top two electrodes (copper balls on insulator posts) with an arc gap between them; terminal posts at the back. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • ribbed storm-cell drum with charge bands (hero)<br>• arc gap electrodes<br>• base<br>• terminal posts |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • charge bands<br>• arc between the electrodes |
| State layers | • `body` — always<br>• `charge_0 .. charge_4` — charge=N |
| Animation | level — charge bands; arc (details: ANIMATIONS_MACHINES_A.md#starhaven:storm_capacitor) |
| Texture | 16 px/block, 64×64 atlas pages `storm_capacitor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/storm_capacitor/storm_capacitor.bbmodel`<br>• `incoming/storm_capacitor/models/body.json`<br>• `incoming/storm_capacitor/models/charge_0.json`<br>• `incoming/storm_capacitor/models/charge_1.json`<br>• `incoming/storm_capacitor/models/charge_2.json`<br>• `incoming/storm_capacitor/models/charge_3.json`<br>• `incoming/storm_capacitor/models/charge_4.json`<br>• `incoming/storm_capacitor/models/anim_arc.json`<br>• `incoming/storm_capacitor/textures/storm_capacitor_0.png  (+ storm_capacitor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/storm_capacitor/collision.json`<br>• `incoming/storm_capacitor/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/storm_capacitor/body.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_0.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_1.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_2.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_3.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_4.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/ber_arc.json`<br>• `assets/starhaven/textures/block/machine/storm_capacitor_<n>.png — texture refs starhaven:block/machine/storm_capacitor_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Has an unused `lit` property (never set by the server). |
| Visual direction | Tempest-born tech: dark ribbed body, electric blue light, a crackling arc. |

### starhaven:ship_power_tap

**Ship Power Tap** · Stage 6 (Odyssey) · priority **low** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Ship Power Tap — `starhaven:ship_power_tap` (block) |
| Purpose | The Odyssey's battery as a battery on the interior power grid it touches, both ways, ≤ 400 E/t. |
| Process | Moves energy between the ship record and the grid; `lit` = energy moved last tick (in or out). |
| Current blockstate | `assets/starhaven/blockstates/ship_power_tap.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/ship_power_tap.json`<br>• `assets/starhaven/models/block/ship_power_tap_on.json` |
| Current textures | • `assets/starhaven/textures/block/ship_power_tap_front.png`<br>• `assets/starhaven/textures/block/ship_power_tap_front_on.png`<br>• `assets/starhaven/textures/block/ship_power_tap_side.png`<br>• `assets/starhaven/textures/block/ship_power_tap_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Light 7 lit / 2 unlit. Generator: `tools/art/generate_textures_stage6.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/odyssey/PowerTapBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, usually set into a ship wall. |
| Geometry 🛠 | Wall plate unit: a recessed breaker cabinet with a big breaker switch (hero) and a labelled cable gland; flow arrows display; back plate fills the cell so it sits flush in a wall. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. Wall unit: keep a full back plate. |
| Components | • breaker switch (hero)<br>• cable gland<br>• flow display<br>• label plate |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) |
| Transparent | • none |
| Emissive | • flow display + lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | powered — flow display (details: ANIMATIONS_MACHINES_A.md#starhaven:ship_power_tap) |
| Texture | 16 px/block, 64×64 atlas pages `ship_power_tap_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/ship_power_tap/ship_power_tap.bbmodel`<br>• `incoming/ship_power_tap/models/body.json`<br>• `incoming/ship_power_tap/models/lit.json`<br>• `incoming/ship_power_tap/models/unlit.json`<br>• `incoming/ship_power_tap/textures/ship_power_tap_0.png  (+ ship_power_tap_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/ship_power_tap/collision.json`<br>• `incoming/ship_power_tap/preview_off.png`<br>• `incoming/ship_power_tap/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/ship_power_tap/body.json`<br>• `assets/starhaven/models/block/machine/ship_power_tap/lit.json`<br>• `assets/starhaven/models/block/machine/ship_power_tap/unlit.json`<br>• `assets/starhaven/textures/block/machine/ship_power_tap_<n>.png — texture refs starhaven:block/machine/ship_power_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Ship systems family: white panel, yellow power accent, crisp label. |

### starhaven:power_cable

**Power Cable** · Stage 1 · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Power Cable — `starhaven:power_cable` (block) |
| Purpose | The one power cable: connects to anything that conducts power (machines, habitat hull). |
| Process | `north/east/south/west/up/down` = neighbour conducts power; grids flood-fill through it. |
| Current blockstate | `assets/starhaven/blockstates/power_cable.json` (properties: down, east, north, south, up, west) |
| Current models | • `assets/starhaven/models/block/power_cable_arm.json`<br>• `assets/starhaven/models/block/power_cable_core.json` |
| Current textures | • `assets/starhaven/textures/block/power_cable.png` |
| Existing rendering ✅ | multipart: `power_cable_core` (6×6×6 at 5..11) + `power_cable_arm` (5,5,0→11,11,5) rotated per side; texture `power_cable` 16×16; item = flat generated icon. Generator: `tools/art/generate_textures.py`, `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/PowerCableBlock.java (vanilla PipeBlock, apothem 0.1875)` |
| Size | 1×1×1 block(s); envelope 6×6×6 px (x×y×z) |
| Footprint | Core 6×6×6 centred; arms reach each connected face. |
| Geometry 🛠 | Keep the 6×6 cross-section exactly (x/y 5..11) — every machine socket is drawn to meet it. Improve: rubber sheath with an orange stripe and banding every 4 px, a slightly larger junction collar at the core (7×7×7 max, graphite) only when ≥ 3 arms (we can add a `junction` layer), metal ferrules where an arm meets the block face. |
| Orientation | Six boolean connection properties; core + one arm model (north arm, z 0..5) rotated by the blockstate (x/y rotations). |
| Collision / selection | Vanilla PipeBlock shape: core + arms, 6×6 px (follows the model; keep). |
| Components | • sheathed cable<br>• core junction<br>• end ferrules |
| I/O faces | • connects on any side to any `#starhaven:power_conductors` block |
| Transparent | • none |
| Emissive | • none |
| State layers | • `core` — always<br>• `arm` — per connected side (north arm, z 0..5)<br>• `junction (optional)` — ≥ 3 arms |
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:power_cable) |
| Texture | 16 px/block, 64×64 atlas pages `power_cable_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/power_cable/power_cable.bbmodel`<br>• `incoming/power_cable/models/core.json`<br>• `incoming/power_cable/models/arm.json`<br>• `incoming/power_cable/models/junction.json`<br>• `incoming/power_cable/textures/power_cable_0.png  (+ power_cable_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/power_cable/collision.json`<br>• `incoming/power_cable/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/power_cable/core.json`<br>• `assets/starhaven/models/block/machine/power_cable/arm.json`<br>• `assets/starhaven/models/block/machine/power_cable/junction.json`<br>• `assets/starhaven/textures/block/machine/power_cable_<n>.png — texture refs starhaven:block/machine/power_cable_<n>` |
| Limitations | • Arm must stay exactly 5..11 in its cross-section and reach z = 0.<br>• Item icon is a flat generated item (16×16 texture). |
| Visual direction | Industrial but tidy: dark rubber, orange power stripe — the colour code for power. |

### starhaven:vehicle_charging_pad

**Vehicle Charging Pad** · Stage 3 · priority **low** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Vehicle Charging Pad — `starhaven:vehicle_charging_pad` (block) |
| Purpose | Charges a vehicle standing on/over it at up to 60 E/t from its grid; on an oxygen network it also tops up the cab air. |
| Process | Every 10 ticks: `lit` = energy or air delivered to a vehicle. |
| Current blockstate | `assets/starhaven/blockstates/vehicle_charging_pad.json` (properties: lit) |
| Current models | • `assets/starhaven/models/block/vehicle_charging_pad.json`<br>• `assets/starhaven/models/block/vehicle_charging_pad_on.json` |
| Current textures | • `assets/starhaven/textures/block/vehicle_charging_pad_side.png`<br>• `assets/starhaven/textures/block/vehicle_charging_pad_top.png`<br>• `assets/starhaven/textures/block/vehicle_charging_pad_top_on.png` |
| Existing rendering ✅ | baked JSON 16×2×16 slab; `_on` top texture when lit. Light 6 when lit. Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage3.py`. |
| Java | • `com/starhaven/vehicle/ChargingPadBlock.java (MachineBlock)`<br>• `com/starhaven/vehicle/ChargingPadBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×3×16 px (x×y×z) |
| Footprint | Single block pad; usually laid in 3×3 or larger groups in garages and the Odyssey vehicle bay. |
| Geometry 🛠 | Flat pad ≤ 3 px tall: graphite base, a recessed inductive coil plate (copper ring under a dark cover) in the middle, painted chevrons, raised edge lights (0.5 px) on all four edges so a group of pads forms one lit border. |
| Orientation | Has `facing` (from MachineBlock) but the blockstate ignores it: design rotation-symmetric. |
| Collision / selection | Current: `ChargingPadBlock.SHAPE` box(0,0,0,16,2,16). Keep ≤ 3 px. |
| Components | • inductive coil plate (hero)<br>• edge lights<br>• chevrons |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any face (in `#starhaven:oxygen_conductors`) |
| Transparent | • none |
| Emissive | • edge lights + coil glow (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | powered — charging chase (details: ANIMATIONS_MACHINES_A.md#starhaven:vehicle_charging_pad) |
| Texture | 16 px/block, 64×64 atlas pages `vehicle_charging_pad_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/vehicle_charging_pad/vehicle_charging_pad.bbmodel`<br>• `incoming/vehicle_charging_pad/models/body.json`<br>• `incoming/vehicle_charging_pad/models/lit.json`<br>• `incoming/vehicle_charging_pad/models/unlit.json`<br>• `incoming/vehicle_charging_pad/textures/vehicle_charging_pad_0.png  (+ vehicle_charging_pad_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/vehicle_charging_pad/collision.json`<br>• `incoming/vehicle_charging_pad/preview_off.png`<br>• `incoming/vehicle_charging_pad/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/vehicle_charging_pad/body.json`<br>• `assets/starhaven/models/block/machine/vehicle_charging_pad/lit.json`<br>• `assets/starhaven/models/block/machine/vehicle_charging_pad/unlit.json`<br>• `assets/starhaven/textures/block/machine/vehicle_charging_pad_<n>.png — texture refs starhaven:block/machine/vehicle_charging_pad_<n>` |
| Limitations | • Vehicles drive over it: no part above 3 px. |
| Visual direction | Garage floor tech: graphite, safety chevrons, cyan charge light. |

## Oxygen & life support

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
| Collision / selection | Main: 2 boxes (listed). v2 branch: 7 boxes. Deliver new boxes. Current boxes (px, north-facing): `oxygen_generator` (MachineShapeData): {1, 0, 1, 15, 14, 15}, {9, 14, 8, 13, 16, 12}. |
| Components | • glass electrolysis cell with water level and bubbles (hero)<br>• gas receiver + O₂ outlet valve<br>• compressor fan (v2)<br>• control panel: dial, switch, 3-bar O₂ display<br>• water inlet<br>• power gland |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• items: slot 0 water (canister, bucket, ice crystals, ice) and slot 1 portable tank — both through every face; a touching Water Extractor feeds water directly (any side) |
| Transparent | • electrolysis cell glass (tint 8)<br>• water (tint 8) |
| Emissive | • O₂ bars + lamps (lit layers)<br>• electrolysis bubbles are translucent, not emissive |
| State layers | • `body` — always<br>• `lit / unlit` — lit<br>• `water_1..3` — water=N, lit=false<br>• `water_1..3_lit` — water=N, lit=true (bubbles)<br>• `oxygen_0..3_lit / _unlit` — oxygen=N × lit<br>• `anim_fan` — BER v2<br>• `anim_gas` — BER v2: one bubble |
| Animation | processing, level — electrolysis bubbles; water level; O₂ buffer bars; compressor fan; gas bubbles in sight tube (details: ANIMATIONS_MACHINES_A.md#starhaven:oxygen_generator) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/oxygen_generator/oxygen_generator.bbmodel`<br>• `incoming/oxygen_generator/models/body.json`<br>• `incoming/oxygen_generator/models/lit.json`<br>• `incoming/oxygen_generator/models/unlit.json`<br>• `incoming/oxygen_generator/models/water_1.json`<br>• `incoming/oxygen_generator/models/water_2.json`<br>• `incoming/oxygen_generator/models/water_3.json`<br>• `incoming/oxygen_generator/models/water_1..3_lit.json`<br>• `incoming/oxygen_generator/models/oxygen_0..3_lit.json`<br>• `incoming/oxygen_generator/models/_unlit.json`<br>• `incoming/oxygen_generator/models/anim_fan.json`<br>• `incoming/oxygen_generator/models/anim_gas.json`<br>• `incoming/oxygen_generator/textures/oxygen_generator_0.png  (+ oxygen_generator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/oxygen_generator/collision.json`<br>• `incoming/oxygen_generator/preview_off.png`<br>• `incoming/oxygen_generator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_generator/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_2.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_3.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/water_1..3_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/oxygen_0..3_lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/_unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/ber_fan.json`<br>• `assets/starhaven/models/block/machine/oxygen_generator/ber_gas.json`<br>• `assets/starhaven/textures/block/machine/oxygen_generator_<n>.png — texture refs starhaven:block/machine/oxygen_generator_<n>` |
| Limitations | • A new model must give us the fan pivot and the sight-tube path if they move. |
| Visual direction | Life-support apparatus you trust with your life: glass, water-blue and O₂-blue colour coding, visible bubbling. |

### starhaven:oxygen_storage_tank

**Oxygen Storage Tank** · Stage 4 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Oxygen Storage Tank — `starhaven:oxygen_storage_tank` (block) |
| Purpose | Holds 4,000 O₂ for its network; generators fill it, distributors/refill stations/docks draw from it. Keeps its oxygen on the item. |
| Process | `level` 0–4 = fill; right-click with a portable tank pours in, sneak-right-click fills the portable tank, empty hand shows the gauge. |
| Current blockstate | `assets/starhaven/blockstates/oxygen_storage_tank.json` (properties: level) |
| Current models | • `assets/starhaven/models/block/oxygen_storage_tank_0.json`<br>• `assets/starhaven/models/block/oxygen_storage_tank_1.json`<br>• `assets/starhaven/models/block/oxygen_storage_tank_2.json`<br>• `assets/starhaven/models/block/oxygen_storage_tank_3.json`<br>• `assets/starhaven/models/block/oxygen_storage_tank_4.json` |
| Current textures | • `assets/starhaven/textures/block/oxygen_storage_tank_bottom.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_side_0.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_side_1.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_side_2.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_side_3.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_side_4.png`<br>• `assets/starhaven/textures/block/oxygen_storage_tank_top.png` |
| Existing rendering ✅ | baked JSON `cube_bottom_top` ×5 (`side_0..4` show the level; `_top`, `_bottom`). No facing. Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/oxygen/OxygenStorageBlock.java`<br>• `com/starhaven/oxygen/OxygenStorageBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; placed in rows by players and in rows of 4+ by the Odyssey interior (deck 1). |
| Geometry 🛠 | Upright capsule tank (12 px Ø octagon, y 2–14, domed caps from stepped boxes) in a graphite cradle: base ring 16×2×16 and top ring with 4 corner posts so tanks in a row line up; two steel band clamps; a vertical sight strip with a blue level (hero) on each side; a pressure gauge and a valve on the top cap; O₂ ports at 5..11. |
| Orientation | No facing: the model is the same from all four sides — give it 4-way (or 2-way) symmetry; gauges/sight strips on every side (or on two opposite sides and both others plain). |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • level sight strips (hero)<br>• capsule tank<br>• band clamps<br>• top valve + gauge<br>• cradle |
| I/O faces | • oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• power: none (not a power conductor)<br>• interaction: portable Oxygen Tank right-click / sneak-right-click |
| Transparent | • sight strip glass (tint 8) over the level |
| Emissive | • level fill (dim emissive blue) — optional |
| State layers | • `body` — always<br>• `level_0 .. level_4` — level=N |
| Animation | level — fill level (details: ANIMATIONS_MACHINES_A.md#starhaven:oxygen_storage_tank) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_storage_tank_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/oxygen_storage_tank/oxygen_storage_tank.bbmodel`<br>• `incoming/oxygen_storage_tank/models/body.json`<br>• `incoming/oxygen_storage_tank/models/level_0.json`<br>• `incoming/oxygen_storage_tank/models/level_1.json`<br>• `incoming/oxygen_storage_tank/models/level_2.json`<br>• `incoming/oxygen_storage_tank/models/level_3.json`<br>• `incoming/oxygen_storage_tank/models/level_4.json`<br>• `incoming/oxygen_storage_tank/textures/oxygen_storage_tank_0.png  (+ oxygen_storage_tank_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/oxygen_storage_tank/collision.json`<br>• `incoming/oxygen_storage_tank/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/oxygen_storage_tank_<n>.png — texture refs starhaven:block/machine/oxygen_storage_tank_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Tanks are also stacked/abutted in the Odyssey: the cradle must tile side-by-side cleanly. |
| Visual direction | Clean pressure vessel: white tank, graphite cradle, O₂-blue bands and level. |

### starhaven:large_oxygen_storage_tank

**Large Oxygen Storage Tank** · Stage 4 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Large Oxygen Storage Tank — `starhaven:large_oxygen_storage_tank` (block) |
| Purpose | Holds 16,000 O₂ (four small tanks); same behaviour as the Oxygen Storage Tank. |
| Process | As the Oxygen Storage Tank. |
| Current blockstate | `assets/starhaven/blockstates/large_oxygen_storage_tank.json` (properties: level) |
| Current models | • `assets/starhaven/models/block/large_oxygen_storage_tank_0.json`<br>• `assets/starhaven/models/block/large_oxygen_storage_tank_1.json`<br>• `assets/starhaven/models/block/large_oxygen_storage_tank_2.json`<br>• `assets/starhaven/models/block/large_oxygen_storage_tank_3.json`<br>• `assets/starhaven/models/block/large_oxygen_storage_tank_4.json` |
| Current textures | • `assets/starhaven/textures/block/large_oxygen_storage_tank_bottom.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_side_0.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_side_1.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_side_2.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_side_3.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_side_4.png`<br>• `assets/starhaven/textures/block/large_oxygen_storage_tank_top.png` |
| Existing rendering ✅ | baked JSON `cube_bottom_top` ×5 (`side_0..4`). Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/oxygen/OxygenStorageBlock.java`<br>• `com/starhaven/oxygen/OxygenStorageBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block (decided). A 1×2×1 multi-block would need a new part id and an Odyssey-interior change; only if the lead asks for it. |
| Geometry 🛠 | Same family as the small tank but fuller: a 14 px Ø body filling the cell, a ladder-rung strip on one side, two gauges, heavier band clamps, a manifold on the top cap with two valves; level strips on two opposite sides. |
| Orientation | No facing: the model is the same from all four sides — give it 4-way (or 2-way) symmetry; gauges/sight strips on every side (or on two opposite sides and both others plain). |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • level strips (hero)<br>• large vessel<br>• ladder strip<br>• twin gauges + manifold |
| I/O faces | • oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• power: none (not a power conductor) |
| Transparent | • sight strip glass |
| Emissive | • level fill (optional) |
| State layers | • `body` — always<br>• `level_0 .. level_4` — level=N |
| Animation | level — fill level (details: ANIMATIONS_MACHINES_A.md#starhaven:large_oxygen_storage_tank) |
| Texture | 16 px/block, 64×64 atlas pages `large_oxygen_storage_tank_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/large_oxygen_storage_tank/large_oxygen_storage_tank.bbmodel`<br>• `incoming/large_oxygen_storage_tank/models/body.json`<br>• `incoming/large_oxygen_storage_tank/models/level_0.json`<br>• `incoming/large_oxygen_storage_tank/models/level_1.json`<br>• `incoming/large_oxygen_storage_tank/models/level_2.json`<br>• `incoming/large_oxygen_storage_tank/models/level_3.json`<br>• `incoming/large_oxygen_storage_tank/models/level_4.json`<br>• `incoming/large_oxygen_storage_tank/textures/large_oxygen_storage_tank_0.png  (+ large_oxygen_storage_tank_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/large_oxygen_storage_tank/collision.json`<br>• `incoming/large_oxygen_storage_tank/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/large_oxygen_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/large_oxygen_storage_tank_<n>.png — texture refs starhaven:block/machine/large_oxygen_storage_tank_<n>` |
| Limitations | • Placed in rows in the Odyssey interior.<br>• Not `noOcclusion()` today. |
| Visual direction | The heavy sibling: same palette, more mass and hardware. |

### starhaven:oxygen_distributor

**Oxygen Distributor** · Stage 4 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Oxygen Distributor — `starhaven:oxygen_distributor` (block) |
| Purpose | The only way air gets into a habitat: inside (or in the wall of) a habitat it releases up to 40 O₂/s from the network until full. |
| Process | Valves close while the habitat is breached/venting; 4 E/t while serving; `lit` = FILLING or STABLE. |
| Current blockstate | `assets/starhaven/blockstates/oxygen_distributor.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/oxygen_distributor.json`<br>• `assets/starhaven/models/block/oxygen_distributor_on.json` |
| Current textures | • `assets/starhaven/textures/block/oxygen_distributor_front.png`<br>• `assets/starhaven/textures/block/oxygen_distributor_front_on.png`<br>• `assets/starhaven/textures/block/oxygen_distributor_side.png`<br>• `assets/starhaven/textures/block/oxygen_distributor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Light 7 when lit. Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/oxygen/OxygenDistributorBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, often set into a habitat wall facing in. |
| Geometry 🛠 | Wall-friendly fan housing: a full back plate (so it sits flush in a wall), a round grille (hero) on the front with a fan behind it, a manifold of three small O₂ pipes feeding it from the back/top, a status strip and a valve indicator. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. Wall unit: keep the back plate full. |
| Components | • grille + fan (hero)<br>• O₂ manifold<br>• status strip<br>• valve indicator |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom |
| Transparent | • none |
| Emissive | • status strip (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_fan` — BER |
| Animation | processing — fan (details: ANIMATIONS_MACHINES_A.md#starhaven:oxygen_distributor) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_distributor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/oxygen_distributor/oxygen_distributor.bbmodel`<br>• `incoming/oxygen_distributor/models/body.json`<br>• `incoming/oxygen_distributor/models/lit.json`<br>• `incoming/oxygen_distributor/models/unlit.json`<br>• `incoming/oxygen_distributor/models/anim_fan.json`<br>• `incoming/oxygen_distributor/textures/oxygen_distributor_0.png  (+ oxygen_distributor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/oxygen_distributor/collision.json`<br>• `incoming/oxygen_distributor/preview_off.png`<br>• `incoming/oxygen_distributor/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_distributor/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/oxygen_distributor_<n>.png — texture refs starhaven:block/machine/oxygen_distributor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Habitat HVAC: white housing, O₂-blue pipes, a visibly turning fan. |

### starhaven:oxygen_refill_station

**Suit Refill Station** · Stage 4 · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Suit Refill Station — `starhaven:oxygen_refill_station` (block) |
| Purpose | Right-click to fill your spacesuit, Oxygen Tanks and Emergency Shelter Packs from its oxygen network; exactly what goes in leaves the network. |
| Process | `lit` = the network had oxygen last check. Refills happen on right-click (no block state for it). |
| Current blockstate | `assets/starhaven/blockstates/oxygen_refill_station.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/oxygen_refill_station.json`<br>• `assets/starhaven/models/block/oxygen_refill_station_on.json` |
| Current textures | • `assets/starhaven/textures/block/oxygen_refill_station_front.png`<br>• `assets/starhaven/textures/block/oxygen_refill_station_front_on.png`<br>• `assets/starhaven/textures/block/oxygen_refill_station_side.png`<br>• `assets/starhaven/textures/block/oxygen_refill_station_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/oxygen/OxygenRefillStationBlock.java`<br>• `com/starhaven/oxygen/OxygenRefillStationBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, beside airlocks; many in the Odyssey corridors. |
| Geometry 🛠 | A narrow pillar (8×16×8) with a hose reel on the side, a nozzle in its holster on the front, a small screen showing suit air (hero), O₂ feed into the base; leaves negative space either side so it reads as a station, not a cube. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • screen (hero)<br>• hose reel + nozzle holster<br>• pillar<br>• O₂ feed |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• interaction: right-click fills the player |
| Transparent | • none |
| Emissive | • screen + lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | interaction, powered — refill (details: ANIMATIONS_MACHINES_A.md#starhaven:oxygen_refill_station) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_refill_station_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/oxygen_refill_station/oxygen_refill_station.bbmodel`<br>• `incoming/oxygen_refill_station/models/body.json`<br>• `incoming/oxygen_refill_station/models/lit.json`<br>• `incoming/oxygen_refill_station/models/unlit.json`<br>• `incoming/oxygen_refill_station/models/anim_reel.json`<br>• `incoming/oxygen_refill_station/textures/oxygen_refill_station_0.png  (+ oxygen_refill_station_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/oxygen_refill_station/collision.json`<br>• `incoming/oxygen_refill_station/preview_off.png`<br>• `incoming/oxygen_refill_station/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_refill_station/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/ber_reel.json`<br>• `assets/starhaven/textures/block/machine/oxygen_refill_station_<n>.png — texture refs starhaven:block/machine/oxygen_refill_station_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Approachable public utility: white pillar, O₂-blue hose, clear screen. |

### starhaven:oxygen_pipe

**Oxygen Pipe** · Stage 4 · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Oxygen Pipe — `starhaven:oxygen_pipe` (block) |
| Purpose | Joins oxygen blocks that do not touch. |
| Process | Six connection properties = neighbour is in `#starhaven:oxygen_conductors`. |
| Current blockstate | `assets/starhaven/blockstates/oxygen_pipe.json` (properties: down, east, north, south, up, west) |
| Current models | • `assets/starhaven/models/block/oxygen_pipe_arm.json`<br>• `assets/starhaven/models/block/oxygen_pipe_core.json` |
| Current textures | • `assets/starhaven/textures/block/oxygen_pipe.png` |
| Existing rendering ✅ | multipart `oxygen_pipe_core` (5..11 cube) + `oxygen_pipe_arm` (5,5,0→11,11,5); texture `oxygen_pipe`; item flat. Generator: `tools/art/generate_textures_stage4.py`. |
| Java | • `com/starhaven/oxygen/OxygenPipeBlock.java (vanilla PipeBlock, apothem 0.1875)` |
| Size | 1×1×1 block(s); envelope 6×6×6 px (x×y×z) |
| Footprint | As the power cable. |
| Geometry 🛠 | Keep the 6×6 section; steel pipe with O₂-blue bands, flange rings at each face end, a small valve-wheel junction at the core (optional `junction` layer). |
| Orientation | Six booleans; core + north arm rotated. |
| Collision / selection | Vanilla PipeBlock shape (keep). |
| Components | • steel pipe with O₂ bands<br>• flanges<br>• core junction |
| I/O faces | • connects on any side to any `#starhaven:oxygen_conductors` block |
| Transparent | • none |
| Emissive | • none |
| State layers | • `core` — always<br>• `arm` — per side |
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:oxygen_pipe) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_pipe_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/oxygen_pipe/oxygen_pipe.bbmodel`<br>• `incoming/oxygen_pipe/models/core.json`<br>• `incoming/oxygen_pipe/models/arm.json`<br>• `incoming/oxygen_pipe/textures/oxygen_pipe_0.png  (+ oxygen_pipe_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/oxygen_pipe/collision.json`<br>• `incoming/oxygen_pipe/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_pipe/core.json`<br>• `assets/starhaven/models/block/machine/oxygen_pipe/arm.json`<br>• `assets/starhaven/textures/block/machine/oxygen_pipe_<n>.png — texture refs starhaven:block/machine/oxygen_pipe_<n>` |
| Limitations | • Cross-section exactly 5..11. |
| Visual direction | Polished steel with O₂-blue bands — the oxygen colour code. |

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_bore` — BER |
| Animation | processing — bore; pump piston (details: ANIMATIONS_MACHINES_A.md#starhaven:water_extractor) |
| Texture | 16 px/block, 64×64 atlas pages `water_extractor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/water_extractor/water_extractor.bbmodel`<br>• `incoming/water_extractor/models/body.json`<br>• `incoming/water_extractor/models/lit.json`<br>• `incoming/water_extractor/models/unlit.json`<br>• `incoming/water_extractor/models/anim_bore.json`<br>• `incoming/water_extractor/models/anim_piston.json`<br>• `incoming/water_extractor/textures/water_extractor_0.png  (+ water_extractor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/water_extractor/collision.json`<br>• `incoming/water_extractor/preview_off.png`<br>• `incoming/water_extractor/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/water_extractor/body.json`<br>• `assets/starhaven/models/block/machine/water_extractor/lit.json`<br>• `assets/starhaven/models/block/machine/water_extractor/unlit.json`<br>• `assets/starhaven/models/block/machine/water_extractor/ber_bore.json`<br>• `assets/starhaven/models/block/machine/water_extractor/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/water_extractor_<n>.png — texture refs starhaven:block/machine/water_extractor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Rugged Mars prospecting rig: white pump head, graphite frame, water-blue window. |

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_fan` — BER |
| Animation | processing — intake fan (details: ANIMATIONS_MACHINES_A.md#starhaven:atmospheric_processor) |
| Texture | 16 px/block, 64×64 atlas pages `atmospheric_processor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/atmospheric_processor/atmospheric_processor.bbmodel`<br>• `incoming/atmospheric_processor/models/body.json`<br>• `incoming/atmospheric_processor/models/lit.json`<br>• `incoming/atmospheric_processor/models/unlit.json`<br>• `incoming/atmospheric_processor/models/anim_fan.json`<br>• `incoming/atmospheric_processor/textures/atmospheric_processor_0.png  (+ atmospheric_processor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/atmospheric_processor/collision.json`<br>• `incoming/atmospheric_processor/preview_off.png`<br>• `incoming/atmospheric_processor/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/atmospheric_processor/body.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/lit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/unlit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_processor/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/atmospheric_processor_<n>.png — texture refs starhaven:block/machine/atmospheric_processor_<n>` |
| Limitations | • Progress is not synced (menu only).<br>• Not `noOcclusion()` today. |
| Visual direction | Sabatier plant in a box: white housing, copper condenser, orange fuel coding. |

### starhaven:life_support_core

**Life-Support Core** · Stage 6 (Odyssey) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Life-Support Core — `starhaven:life_support_core` (block) |
| Purpose | The Odyssey's life support: right-click opens the Life panel (air, water, electrolyser, how long the air lasts at the current occupancy). |
| Process | No block entity or state beyond `facing`; the ship's air state is in the Odyssey record. |
| Current blockstate | `assets/starhaven/blockstates/life_support_core.json` (properties: facing) |
| Current models | • `assets/starhaven/models/block/life_support_core.json` |
| Current textures | • `assets/starhaven/textures/block/life_support_core_front.png`<br>• `assets/starhaven/textures/block/life_support_core_side.png`<br>• `assets/starhaven/textures/block/life_support_core_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Constant light 7. Generator: `tools/art/generate_textures_stage6.py`. |
| Java | • `com/starhaven/odyssey/OdysseyBlocks.java (LIFE_SUPPORT_CORE, UsableFacing)`<br>• `com/starhaven/odyssey/OdysseyPanels.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block at the LIFE_SUPPORT anchor of the Odyssey interior (life-support room). |
| Geometry 🛠 | A column of stacked modules: water tank at the bottom (water-blue sight glass), electrolyser cell stack, an air scrubber with a fan (hero) at the top, a status screen on the front; O₂ pipes up the back corners. |
| Orientation | `facing` (UsableFacing): clicked horizontal face, else opposite the look. |
| Collision / selection | Current: full block. Required: coarse boxes, ≤ 14×16×14 for walk-around. |
| Components | • scrubber fan (hero)<br>• water tank<br>• electrolyser stack<br>• status screen |
| I/O faces | • none (not a conductor)<br>• interaction: right-click → Life panel |
| Transparent | • tank sight glass |
| Emissive | • status screen |
| State layers | • `body` — always<br>• `anim_fan` — BER |
| Animation | continuous — scrubber fan (details: ANIMATIONS_MACHINES_A.md#starhaven:life_support_core) |
| Texture | 16 px/block, 64×64 atlas pages `life_support_core_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/life_support_core/life_support_core.bbmodel`<br>• `incoming/life_support_core/models/body.json`<br>• `incoming/life_support_core/models/anim_fan.json`<br>• `incoming/life_support_core/textures/life_support_core_0.png  (+ life_support_core_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/life_support_core/collision.json`<br>• `incoming/life_support_core/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/life_support_core/body.json`<br>• `assets/starhaven/models/block/machine/life_support_core/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/life_support_core_<n>.png — texture refs starhaven:block/machine/life_support_core_<n>` |
| Limitations | • Fixed spot in the generated interior: stay 1 block.<br>• Needs `noOcclusion()` for a non-cube. |
| Visual direction | Ship systems family: teal accent, white modules, a calm turning fan. |

### starhaven:ship_oxygen_tap

**Ship Oxygen Tap** · Stage 6 (Odyssey) · priority **low** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Ship Oxygen Tap — `starhaven:ship_oxygen_tap` (block) |
| Purpose | The Odyssey's air reservoir as a storage tank on the interior oxygen network, ≤ 200 O₂/s either way; right-click toggles "fill tanks". |
| Process | `lit` = oxygen moved in or out last cycle; the "fill tanks" switch is a BE field (not a block state). |
| Current blockstate | `assets/starhaven/blockstates/ship_oxygen_tap.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/ship_oxygen_tap.json`<br>• `assets/starhaven/models/block/ship_oxygen_tap_on.json` |
| Current textures | • `assets/starhaven/textures/block/ship_oxygen_tap_front.png`<br>• `assets/starhaven/textures/block/ship_oxygen_tap_front_on.png`<br>• `assets/starhaven/textures/block/ship_oxygen_tap_side.png`<br>• `assets/starhaven/textures/block/ship_oxygen_tap_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front). Light 7 lit / 2 unlit. Generator: `tools/art/generate_textures_stage6.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/odyssey/OxygenTapBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block in a ship wall. |
| Geometry 🛠 | Wall plate with a big valve wheel (hero), labelled O₂ ports, a flow indicator; full back plate. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • valve wheel (hero)<br>• O₂ ports<br>• flow indicator<br>• label |
| I/O faces | • oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• power: none (not a power conductor)<br>• interaction: right-click toggles "fill tanks" |
| Transparent | • none |
| Emissive | • flow indicator (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_wheel` — BER (optional) |
| Animation | powered, interaction — valve wheel (details: ANIMATIONS_MACHINES_A.md#starhaven:ship_oxygen_tap) |
| Texture | 16 px/block, 64×64 atlas pages `ship_oxygen_tap_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/ship_oxygen_tap/ship_oxygen_tap.bbmodel`<br>• `incoming/ship_oxygen_tap/models/body.json`<br>• `incoming/ship_oxygen_tap/models/lit.json`<br>• `incoming/ship_oxygen_tap/models/unlit.json`<br>• `incoming/ship_oxygen_tap/models/anim_wheel.json`<br>• `incoming/ship_oxygen_tap/textures/ship_oxygen_tap_0.png  (+ ship_oxygen_tap_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/ship_oxygen_tap/collision.json`<br>• `incoming/ship_oxygen_tap/preview_off.png`<br>• `incoming/ship_oxygen_tap/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/ship_oxygen_tap/body.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/lit.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/unlit.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/ber_wheel.json`<br>• `assets/starhaven/textures/block/machine/ship_oxygen_tap_<n>.png — texture refs starhaven:block/machine/ship_oxygen_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Ship systems family: white, O₂-blue, a chunky valve wheel. |

### starhaven:atmosphere_controller

**Atmosphere Controller** · Stage 7H · priority **low** · status **ok_reference** · ✅ keep — style reference only

| Field | Value |
|---|---|
| Display name / id | Atmosphere Controller — `starhaven:atmosphere_controller` (block) |
| Purpose | Set into the wall of a hand-built room facing in: keeps the room's shape, lamp lit while the room is closed; right-click = Habitat Overview. |
| Process | Rescans every period and on hull changes; `lit` = room sealed. Makes no air (an Oxygen Distributor fills the room). |
| Current blockstate | `assets/starhaven/blockstates/atmosphere_controller.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/atmosphere_controller/body.json`<br>• `assets/starhaven/models/block/machine/atmosphere_controller/item.json`<br>• `assets/starhaven/models/block/machine/atmosphere_controller/lit.json`<br>• `assets/starhaven/models/block/machine/atmosphere_controller/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/atmosphere_controller_0.png` |
| Existing rendering ✅ | Stage 7H shaped multipart from `tools/art/generate_stage7_habitats.py`: wall unit with screen, dial, grille, lamp (green lit / amber unlit). Generator: `tools/art/generate_stage7_habitats.py`. |
| Java | • `com/starhaven/construction/AtmosphereControllerBlock.java (MachineBlock)`<br>• `com/starhaven/construction/AtmosphereControllerBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block in a wall. |
| Geometry 🛠 | Keep: a full wall block with a framed front (screen, pressure dial, intake grille, room lamp). Listed as a reference for wall-set life-support units. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. Faces into the room. |
| Collision / selection | HabitatShapeData `atmosphere_controller` (listed; full cube, correct for a wall unit). Current boxes (px, north-facing): `atmosphere_controller` (HabitatShapeData): {0, 0, 0, 16, 16, 16}. |
| Components | • status screen<br>• pressure dial<br>• grille<br>• room lamp |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom |
| Transparent | • none |
| Emissive | • screen + lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | powered — room lamp (details: ANIMATIONS_MACHINES_A.md#starhaven:atmosphere_controller) |
| Texture | 16 px/block, 64×64 atlas pages `atmosphere_controller_<n>.png` |
| Deliver | Nothing separate — keep as is. |
| Final paths (ours) | — |
| Limitations | — |
| Visual direction | Reference only. |

### starhaven:shelter_core

**Shelter Core** · Stage 3 (exploration) · priority **low** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Shelter Core — `starhaven:shelter_core` (block) |
| Purpose | The heart of an inflated Emergency Shelter: its oxygen reserve; right-click shows the oxygen left, sneak-right-click packs the shelter up. |
| Process | Holds the shelter's oxygen; no block states. |
| Current blockstate | `assets/starhaven/blockstates/shelter_core.json` (properties: none) |
| Current models | • `assets/starhaven/models/block/shelter_core.json` |
| Current textures | • `assets/starhaven/textures/block/shelter_core_side.png`<br>• `assets/starhaven/textures/block/shelter_core_top.png` |
| Existing rendering ✅ | baked JSON: 3 stacked boxes (3,0,3→13,9,13 …) with `shelter_core_side`/`_top`. Generator: `tools/art/generate_textures_stage3.py`. |
| Java | • `com/starhaven/explore/ShelterCoreBlock.java`<br>• `com/starhaven/explore/ShelterCoreBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 10×12×10 px (x×y×z) |
| Footprint | Single block inside the inflated shelter. |
| Geometry 🛠 | Compact gas-bottle cluster (three bottles) in an orange frame with an inflation valve on top and a status ring light; ≤ 10×12×10 as today. |
| Orientation | No facing property: one model for every placement. Design it to read well from all four sides (no single front). |
| Collision / selection | Current: box(3,0,3,13,12,13). Keep this envelope. |
| Components | • gas bottles (hero)<br>• inflation valve<br>• status ring<br>• orange frame |
| I/O faces | • none (not a conductor)<br>• interaction: right-click / sneak-right-click |
| Transparent | • none |
| Emissive | • status ring (always, dim) |
| State layers | • `body` — always |
| Animation | static (details: ANIMATIONS_MACHINES_A.md#starhaven:shelter_core) |
| Texture | 16 px/block, 64×64 atlas pages `shelter_core_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/shelter_core/shelter_core.bbmodel`<br>• `incoming/shelter_core/models/body.json`<br>• `incoming/shelter_core/textures/shelter_core_0.png  (+ shelter_core_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/shelter_core/collision.json`<br>• `incoming/shelter_core/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/shelter_core/body.json`<br>• `assets/starhaven/textures/block/machine/shelter_core_<n>.png — texture refs starhaven:block/machine/shelter_core_<n>` |
| Limitations | • No state to show the remaining oxygen (not synced). |
| Visual direction | Emergency kit: high-visibility orange, white bottles, simple and sturdy. |

## Industrial machinery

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
| Animation | processing — burner flame; sight-glass bubbling (details: ANIMATIONS_MACHINES_A.md#starhaven:fuel_refinery) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_refinery_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/fuel_refinery/fuel_refinery.bbmodel`<br>• `incoming/fuel_refinery/models/body.json`<br>• `incoming/fuel_refinery/models/lit.json`<br>• `incoming/fuel_refinery/models/unlit.json`<br>• `incoming/fuel_refinery/textures/fuel_refinery_0.png  (+ fuel_refinery_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fuel_refinery/collision.json`<br>• `incoming/fuel_refinery/preview_off.png`<br>• `incoming/fuel_refinery/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_refinery/body.json`<br>• `assets/starhaven/models/block/machine/fuel_refinery/lit.json`<br>• `assets/starhaven/models/block/machine/fuel_refinery/unlit.json`<br>• `assets/starhaven/textures/block/machine/fuel_refinery_<n>.png — texture refs starhaven:block/machine/fuel_refinery_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Progress not synced. |
| Visual direction | Petrochemical in miniature: white column, orange fuel coding, a warm flame at the base. |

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
| Animation | level — fill level (details: ANIMATIONS_MACHINES_A.md#starhaven:fuel_storage_tank) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_storage_tank_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/fuel_storage_tank/fuel_storage_tank.bbmodel`<br>• `incoming/fuel_storage_tank/models/body.json`<br>• `incoming/fuel_storage_tank/models/level_0.json`<br>• `incoming/fuel_storage_tank/models/level_1.json`<br>• `incoming/fuel_storage_tank/models/level_2.json`<br>• `incoming/fuel_storage_tank/models/level_3.json`<br>• `incoming/fuel_storage_tank/models/level_4.json`<br>• `incoming/fuel_storage_tank/textures/fuel_storage_tank_0.png  (+ fuel_storage_tank_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fuel_storage_tank/collision.json`<br>• `incoming/fuel_storage_tank/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/fuel_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/fuel_storage_tank_<n>.png — texture refs starhaven:block/machine/fuel_storage_tank_<n>` |
| Limitations | • Must stack vertically and abut horizontally (Odyssey tank farm).<br>• Not `noOcclusion()` today. |
| Visual direction | Fuel depot: white vessel with orange bands and hazard stripes at the caps. |

### starhaven:arc_furnace

**Arc Furnace** · Stage 5 (Mercury) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Arc Furnace — `starhaven:arc_furnace` (block) |
| Purpose | High-power smelting: Iridium Ingot → 3 Conductive Alloy; 2 Impact Glass → Photovoltaic Wafer. Draws 160 E/t. |
| Process | Processes slot 0 into slot 1 while powered; `lit` = working (light 12). |
| Current blockstate | `assets/starhaven/blockstates/arc_furnace.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/arc_furnace.json`<br>• `assets/starhaven/models/block/arc_furnace_on.json` |
| Current textures | • `assets/starhaven/textures/block/arc_furnace_front.png`<br>• `assets/starhaven/textures/block/arc_furnace_front_on.png`<br>• `assets/starhaven/textures/block/arc_furnace_side.png`<br>• `assets/starhaven/textures/block/arc_furnace_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/IndustryMachine.java (ARC_FURNACE, 2 slots)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Squat crucible (hero, 12 px Ø, y 2–10) in a refractory shell; a lid with three graphite electrode rods coming down through it (each 2×2, held by a gantry clamp); a glowing seam between crucible and lid when on; a heavy copper bus feed at the back; tap spout at the front. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • crucible + glowing seam (hero)<br>• three electrodes on a clamp<br>• copper bus feed<br>• tap spout |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 = Iridium Ingot / Impact Glass through top and the 4 sides; slot 1 = Conductive Alloy / Photovoltaic Wafer out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base |
| Transparent | • none |
| Emissive | • seam + spout glow (lit layer, animated arc flicker) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_electrodes` — BER |
| Animation | processing — electrodes; arc flicker (details: ANIMATIONS_MACHINES_A.md#starhaven:arc_furnace) |
| Texture | 16 px/block, 64×64 atlas pages `arc_furnace_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/arc_furnace/arc_furnace.bbmodel`<br>• `incoming/arc_furnace/models/body.json`<br>• `incoming/arc_furnace/models/lit.json`<br>• `incoming/arc_furnace/models/unlit.json`<br>• `incoming/arc_furnace/models/anim_electrodes.json`<br>• `incoming/arc_furnace/textures/arc_furnace_0.png  (+ arc_furnace_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/arc_furnace/collision.json`<br>• `incoming/arc_furnace/preview_off.png`<br>• `incoming/arc_furnace/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/arc_furnace/body.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/lit.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/unlit.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/ber_electrodes.json`<br>• `assets/starhaven/textures/block/machine/arc_furnace_<n>.png — texture refs starhaven:block/machine/arc_furnace_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Brutal power made tidy: graphite and copper, white shell, white-hot seam. |

### starhaven:regolith_processor

**Regolith Processor** · Stage 5 (Moon) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Regolith Processor — `starhaven:regolith_processor` (block) |
| Purpose | Lunar regolith + 40 E/t → 60 O₂ into its oxygen network (oxygen bound in the rock), and every 8th load a Raw Ilmenite. |
| Process | Consumes slot 0, pushes O₂ to its 1-tank buffer/network, by-product to slot 1; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/regolith_processor.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/regolith_processor.json`<br>• `assets/starhaven/models/block/regolith_processor_on.json` |
| Current textures | • `assets/starhaven/textures/block/regolith_processor_front.png`<br>• `assets/starhaven/textures/block/regolith_processor_front_on.png`<br>• `assets/starhaven/textures/block/regolith_processor_side.png`<br>• `assets/starhaven/textures/block/regolith_processor_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/IndustryMachine.java (REGOLITH_PROCESSOR, oxygen producer)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | A hopper funnel on top feeding a horizontal grinding drum (hero, visible through a side opening), a sieve tray sliding out on one side, a reduction chamber, an O₂ pipe out of the back with blue bands, an ilmenite chute at the bottom front. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • grinding drum (hero)<br>• hopper funnel<br>• sieve tray<br>• O₂ outlet<br>• by-product chute |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• oxygen: any of the 6 faces (id is in `starhaven:oxygen_conductors`; networks flood-fill through touching oxygen blocks, oxygen pipes and habitat hull). An oxygen-pipe arm meets the face as a 6×6 px square at its centre (5..11 × 5..11): keep a blue-banded O₂ port/flange there on back, sides, top and bottom<br>• items: slot 0 = Lunar Regolith through top and the 4 sides; slot 1 = Raw Ilmenite out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base |
| Transparent | • none |
| Emissive | • status lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_drum` — BER<br>• `anim_sieve` — BER |
| Animation | processing — grinding drum; sieve shake (details: ANIMATIONS_MACHINES_A.md#starhaven:regolith_processor) |
| Texture | 16 px/block, 64×64 atlas pages `regolith_processor_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/regolith_processor/regolith_processor.bbmodel`<br>• `incoming/regolith_processor/models/body.json`<br>• `incoming/regolith_processor/models/lit.json`<br>• `incoming/regolith_processor/models/unlit.json`<br>• `incoming/regolith_processor/models/anim_drum.json`<br>• `incoming/regolith_processor/models/anim_sieve.json`<br>• `incoming/regolith_processor/textures/regolith_processor_0.png  (+ regolith_processor_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/regolith_processor/collision.json`<br>• `incoming/regolith_processor/preview_off.png`<br>• `incoming/regolith_processor/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/regolith_processor/body.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/lit.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/unlit.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/ber_drum.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/ber_sieve.json`<br>• `assets/starhaven/textures/block/machine/regolith_processor_<n>.png — texture refs starhaven:block/machine/regolith_processor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Moon-base mining kit: grey regolith dust on white panels, O₂-blue outlet. |

### starhaven:cryo_condenser

**Cryo Condenser** · Stage 5 (frozen worlds) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Cryo Condenser — `starhaven:cryo_condenser` (block) |
| Purpose | On a frozen world: 2 Conductive Alloy + 80 E/t → Superconductor; twice as fast beside an Enceladus geyser vent. |
| Process | Processes slot 0 into slot 1; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/cryo_condenser.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/cryo_condenser.json`<br>• `assets/starhaven/models/block/cryo_condenser_on.json` |
| Current textures | • `assets/starhaven/textures/block/cryo_condenser_front.png`<br>• `assets/starhaven/textures/block/cryo_condenser_front_on.png`<br>• `assets/starhaven/textures/block/cryo_condenser_side.png`<br>• `assets/starhaven/textures/block/cryo_condenser_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/IndustryMachine.java (CRYO_CONDENSER)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | A frosted cylinder (hero, 10 px Ø) wrapped by spiralling coil tubes (steel, stepped boxes rotated 22.5°), a cold head on top, a compressor box at the back with a fan grille, an inspection window showing blue glow. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • frosted cylinder + coil tubes (hero)<br>• cold head<br>• compressor + fan<br>• inspection window |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 = Conductive Alloy through top and the 4 sides; slot 1 = Superconductor out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base |
| Transparent | • inspection window |
| Emissive | • blue inner glow (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_fan` — BER |
| Animation | processing — compressor fan; frost shimmer (details: ANIMATIONS_MACHINES_A.md#starhaven:cryo_condenser) |
| Texture | 16 px/block, 64×64 atlas pages `cryo_condenser_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/cryo_condenser/cryo_condenser.bbmodel`<br>• `incoming/cryo_condenser/models/body.json`<br>• `incoming/cryo_condenser/models/lit.json`<br>• `incoming/cryo_condenser/models/unlit.json`<br>• `incoming/cryo_condenser/models/anim_fan.json`<br>• `incoming/cryo_condenser/textures/cryo_condenser_0.png  (+ cryo_condenser_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/cryo_condenser/collision.json`<br>• `incoming/cryo_condenser/preview_off.png`<br>• `incoming/cryo_condenser/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/cryo_condenser/body.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/lit.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/unlit.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/cryo_condenser_<n>.png — texture refs starhaven:block/machine/cryo_condenser_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Cryogenics: frost-white, ice-blue glow, polished steel coils. |

### starhaven:deep_cryo_plant

**Deep Cryo Plant** · Stage 6G (Nyx, Glacius) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Deep Cryo Plant — `starhaven:deep_cryo_plant` (block) |
| Purpose | Advanced cryogenics only in Glacius' deep cold (y ≤ 40, ≥ 6 glacial/deep ice within 2): 3 Cryo Crystals → Cryogenic Core; 2 Conductive Alloy → 2 Superconductors. |
| Process | 120 E/t, 400 ticks per run; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/deep_cryo_plant.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/deep_cryo_plant.json`<br>• `assets/starhaven/models/block/deep_cryo_plant_on.json` |
| Current textures | • `assets/starhaven/textures/block/deep_cryo_plant_front.png`<br>• `assets/starhaven/textures/block/deep_cryo_plant_front_on.png`<br>• `assets/starhaven/textures/block/deep_cryo_plant_side.png`<br>• `assets/starhaven/textures/block/deep_cryo_plant_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage6_nyx.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/nyx/DeepCryoPlant.java (ProcessMachine, 2 slots)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, packed in ice. |
| Geometry 🛠 | A bigger cryostat than the Cryo Condenser: double-walled tank (hero) with three vacuum-jacket rings, a compressor box beside it (right side), transfer lines arching over, a frost-covered base, a window into the cold stage. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • jacketed cryostat (hero)<br>• compressor box<br>• transfer lines<br>• cold-stage window |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 = Cryo Crystals / Conductive Alloy through top and the 4 sides; slot 1 = Cryogenic Core / Superconductors out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base<br>• environment: deep glacial ice around |
| Transparent | • cold-stage window |
| Emissive | • cold-stage glow (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_piston` — BER |
| Animation | processing — compressor piston (details: ANIMATIONS_MACHINES_A.md#starhaven:deep_cryo_plant) |
| Texture | 16 px/block, 64×64 atlas pages `deep_cryo_plant_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/deep_cryo_plant/deep_cryo_plant.bbmodel`<br>• `incoming/deep_cryo_plant/models/body.json`<br>• `incoming/deep_cryo_plant/models/lit.json`<br>• `incoming/deep_cryo_plant/models/unlit.json`<br>• `incoming/deep_cryo_plant/models/anim_piston.json`<br>• `incoming/deep_cryo_plant/textures/deep_cryo_plant_0.png  (+ deep_cryo_plant_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/deep_cryo_plant/collision.json`<br>• `incoming/deep_cryo_plant/preview_off.png`<br>• `incoming/deep_cryo_plant/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/deep_cryo_plant/body.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/lit.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/unlit.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/deep_cryo_plant_<n>.png — texture refs starhaven:block/machine/deep_cryo_plant_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Big-science cryogenics: white jackets, ice blue, frost on the base. |

### starhaven:induction_furnace

**Induction Furnace** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Induction Furnace — `starhaven:induction_furnace` (block) |
| Purpose | Smelts anything a furnace smelts with power instead of fuel, twice as fast (half the recipe time) at 30 E/t; keeps the XP for the player. |
| Process | Input slot 0 → output slot 1; status off/idle/no_recipe/full/no_power/working; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/induction_furnace.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/induction_furnace/body.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/item.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/lit.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/induction_furnace_0.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/block/MachineBlock.java (AutomationBlocks)`<br>• `com/starhaven/automation/InductionFurnaceBlockEntity.java (AutoMachine)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Current: coil column (crucible in four copper induction turns) front-left with a heat window, housing at the back, control panel front-right, flue on top. Push: open the coil column (negative space between turns), a tilting crucible visible from above, a proper output tray at the base, cable bus bars from the housing. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | AutomationShapeData `induction_furnace` (listed). Deliver new boxes. Current boxes (px, north-facing): `induction_furnace` (AutomationShapeData): {1, 0, 1, 15, 13.5, 15}, {5, 13.5, 4, 7, 16, 6}. |
| Components | • crucible in copper coils (hero)<br>• heat window<br>• control panel<br>• flue<br>• bus bars |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: input through top and sides, output out of the bottom (`getSlotsForFace`: DOWN → output, else input) — as a furnace |
| Transparent | • none |
| Emissive | • heat window (`heat_on`, lit layer)<br>• screen + lamp |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | processing — coil glow (details: ANIMATIONS_MACHINES_A.md#starhaven:induction_furnace) |
| Texture | 16 px/block, 64×64 atlas pages `induction_furnace_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/induction_furnace/induction_furnace.bbmodel`<br>• `incoming/induction_furnace/models/body.json`<br>• `incoming/induction_furnace/models/lit.json`<br>• `incoming/induction_furnace/models/unlit.json`<br>• `incoming/induction_furnace/textures/induction_furnace_0.png  (+ induction_furnace_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/induction_furnace/collision.json`<br>• `incoming/induction_furnace/preview_off.png`<br>• `incoming/induction_furnace/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/induction_furnace/body.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/lit.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/unlit.json`<br>• `assets/starhaven/textures/block/machine/induction_furnace_<n>.png — texture refs starhaven:block/machine/induction_furnace_<n>` |
| Limitations | • Progress synced only in the menu. |
| Visual direction | Clean electric heat: copper coils glowing orange inside white housing. |

### starhaven:transfer_node

**Transfer Node** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Transfer Node — `starhaven:transfer_node` (block) |
| Purpose | A small powered nozzle placed against an inventory: moves up to 4 filtered items every 8 ticks from the inventory behind it to the one in front (any direction). |
| Process | 8 E per batch that moved something; holds nothing; `lit` = moved items this period. |
| Current blockstate | `assets/starhaven/blockstates/transfer_node.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/transfer_node/body.json`<br>• `assets/starhaven/models/block/machine/transfer_node/item.json`<br>• `assets/starhaven/models/block/machine/transfer_node/lit.json`<br>• `assets/starhaven/models/block/machine/transfer_node/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/transfer_node_0.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Six facings (x/y rotations in the blockstate). Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/automation/TransferNodeBlock.java`<br>• `com/starhaven/automation/TransferNodeBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 12×12×16 px (x×y×z) |
| Footprint | Single block, small. |
| Geometry 🛠 | Current: flange on the source side (12×12×2 at z 14–16), body 8×8×9 with a teal flow band, nozzle 6×6 at the front (z 0–5). Push: a more mechanical nozzle (iris ring), a visible filter cartridge, flow chevrons on the band. |
| Orientation | `facing` = all six directions (DirectionalBlock): the clicked face; the nozzle (model north, z = 0) points away from the source inventory, the flange (z 14–16) sits on it. Blockstate rotates x/y for up/down. |
| Collision / selection | AutomationShapeData `transfer_node` (listed; TransferNodeBlock turns it for all 6 facings). Current boxes (px, north-facing): `transfer_node` (AutomationShapeData): {2, 2, 14, 14, 14, 16}, {4, 4, 5, 12, 12, 14}, {4.5, 4.5, 0, 11.5, 11.5, 5}. |
| Components | • nozzle (hero)<br>• flow band<br>• source flange<br>• amber activity lamp |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: pulls from the inventory behind (flange side), pushes into the inventory in front (nozzle side); holds nothing |
| Transparent | • none |
| Emissive | • activity lamp (lit layer)<br>• flow chevrons (lit, animated) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | processing — flow chevrons (details: ANIMATIONS_MACHINES_A.md#starhaven:transfer_node) |
| Texture | 16 px/block, 64×64 atlas pages `transfer_node_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/transfer_node/transfer_node.bbmodel`<br>• `incoming/transfer_node/models/body.json`<br>• `incoming/transfer_node/models/lit.json`<br>• `incoming/transfer_node/models/unlit.json`<br>• `incoming/transfer_node/textures/transfer_node_0.png  (+ transfer_node_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/transfer_node/collision.json`<br>• `incoming/transfer_node/preview_off.png`<br>• `incoming/transfer_node/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/transfer_node/body.json`<br>• `assets/starhaven/models/block/machine/transfer_node/lit.json`<br>• `assets/starhaven/models/block/machine/transfer_node/unlit.json`<br>• `assets/starhaven/textures/block/machine/transfer_node_<n>.png — texture refs starhaven:block/machine/transfer_node_<n>` |
| Limitations | • Must read correctly in all 6 orientations (no "up" assumptions in the texture). |
| Visual direction | Precise logistics hardware: white body, teal band, graphite flange. |

### starhaven:sorting_hub

**Sorting Hub** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Sorting Hub — `starhaven:sorting_hub` (block) |
| Purpose | Items put into it wait in a 9-slot buffer and are sent out through its six faces into touching inventories; each face is off, a filter (≤ 4 kinds) or "the rest". |
| Process | Up to 16 items every 4 ticks for 4 E per batch; status off/no_route/no_power/working/jammed; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/sorting_hub.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/sorting_hub/body.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/item.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/lit.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/sorting_hub_0.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/block/MachineBlock.java (AutomationBlocks)`<br>• `com/starhaven/automation/SortingHubBlockEntity.java (AutoMachine)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Current: a junction box with a round port on every face, corner frame, index screen on top — still a cube. Push: a central rotating distributor drum (hero) visible through an open frame, six short port tubes that stand proud of the faces, per-port mode lamps. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | AutomationShapeData `sorting_hub` (full cube, listed). Deliver boxes (ports must be full-face reachable). Current boxes (px, north-facing): `sorting_hub` (AutomationShapeData): {0, 0, 0, 16, 16, 16}. |
| Components | • distributor drum (hero)<br>• six ports<br>• index screen<br>• mode lamps |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: accepted through every face; each face outputs per its mode (off / filter / rest) into the inventory touching it; nothing can be pulled out by automation |
| Transparent | • none |
| Emissive | • index screen + lamps (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `port_<face>_on (optional)` — per-face mode, see sync |
| Animation | processing — distributor drum; port mode lamps (details: ANIMATIONS_MACHINES_A.md#starhaven:sorting_hub) |
| Texture | 16 px/block, 64×64 atlas pages `sorting_hub_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/sorting_hub/sorting_hub.bbmodel`<br>• `incoming/sorting_hub/models/body.json`<br>• `incoming/sorting_hub/models/lit.json`<br>• `incoming/sorting_hub/models/unlit.json`<br>• `incoming/sorting_hub/models/port_{north,east,south,west,up,down}_on.json`<br>• `incoming/sorting_hub/models/anim_drum.json`<br>• `incoming/sorting_hub/textures/sorting_hub_0.png  (+ sorting_hub_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/sorting_hub/collision.json`<br>• `incoming/sorting_hub/preview_off.png`<br>• `incoming/sorting_hub/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/sorting_hub/body.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/lit.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/unlit.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/port_<face>_on.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/sorting_hub_<n>.png — texture refs starhaven:block/machine/sorting_hub_<n>` |
| Limitations | • Ports on all 6 faces must stay reachable for hoppers/nodes. |
| Visual direction | Logistics junction: white frame, graphite ports, colour-coded mode lamps. |

### starhaven:storage_vault

**Storage Vault** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Storage Vault — `starhaven:storage_vault` (block) |
| Purpose | 108 slots in one block with a searchable screen and a Sort button (200 E per sort); storing/taking never needs power; comparator output like a chest. |
| Process | Hoppers/nodes reach it from every side (filter decides what automation may insert); `lit` exists but is **never set** (always unlit). |
| Current blockstate | `assets/starhaven/blockstates/storage_vault.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/storage_vault/body.json`<br>• `assets/starhaven/models/block/machine/storage_vault/item.json`<br>• `assets/starhaven/models/block/machine/storage_vault/lit.json`<br>• `assets/starhaven/models/block/machine/storage_vault/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/storage_vault_0.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/automation/AutomationBlocks.java (STORAGE_VAULT)`<br>• `com/starhaven/automation/StorageVaultBlockEntity.java (AutoMachine)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, lined up in storerooms. |
| Geometry 🛠 | Current: drawer cabinet (six drawer fronts with pulls and label plates) and an index strip. It is a storage block, so a full cube is right; push the depth: drawers recessed 1 px into a frame, a lit index panel, side handles, a visible filter slot. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | AutomationShapeData `storage_vault` (full cube) — keep. Current boxes (px, north-facing): `storage_vault` (AutomationShapeData): {0, 0, 0, 16, 16, 16}. |
| Components | • drawer fronts (hero)<br>• index panel<br>• frame<br>• filter slot |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ) (power is only drawn for Sort, 200 E)<br>• items: every face (sided access via AutoMachine; the filter decides what automation may insert) |
| Transparent | • none |
| Emissive | • index panel (lit layer — unused today) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_drawer` — BER (optional) |
| Animation | static, interaction — drawer open; sort flash (details: ANIMATIONS_MACHINES_A.md#starhaven:storage_vault) |
| Texture | 16 px/block, 64×64 atlas pages `storage_vault_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/storage_vault/storage_vault.bbmodel`<br>• `incoming/storage_vault/models/body.json`<br>• `incoming/storage_vault/models/lit.json`<br>• `incoming/storage_vault/models/unlit.json`<br>• `incoming/storage_vault/models/anim_drawer.json`<br>• `incoming/storage_vault/textures/storage_vault_0.png  (+ storage_vault_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/storage_vault/collision.json`<br>• `incoming/storage_vault/preview_off.png`<br>• `incoming/storage_vault/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/storage_vault/body.json`<br>• `assets/starhaven/models/block/machine/storage_vault/lit.json`<br>• `assets/starhaven/models/block/machine/storage_vault/unlit.json`<br>• `assets/starhaven/models/block/machine/storage_vault/ber_drawer.json`<br>• `assets/starhaven/textures/block/machine/storage_vault_<n>.png — texture refs starhaven:block/machine/storage_vault_<n>` |
| Limitations | • Full block is correct (storage). |
| Visual direction | Organised workshop storage: white drawers, label plates, graphite frame. |

## Resource extraction

### starhaven:asteroid_drill

**Asteroid Drill** · Stage 4 (asteroid belt) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Asteroid Drill — `starhaven:asteroid_drill` (block) |
| Purpose | On a metallic asteroid: bores the metal around/below (4 sideways, 6 down) and brings up Raw Iridium where iridium ore is in reach, else raw iron. |
| Process | 30 E/t; output waits in its slot (≤ a stack); `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/asteroid_drill.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/asteroid_drill.json`<br>• `assets/starhaven/models/block/asteroid_drill_on.json` |
| Current textures | • `assets/starhaven/textures/block/asteroid_drill_front.png`<br>• `assets/starhaven/textures/block/asteroid_drill_front_on.png`<br>• `assets/starhaven/textures/block/asteroid_drill_side.png`<br>• `assets/starhaven/textures/block/asteroid_drill_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Light 9 when lit. Generator: `tools/art/generate_textures_stage4_worlds.py`, `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/destination/AsteroidDrillBlockEntity.java (ProcessMachine, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block on asteroid rock. |
| Geometry 🛠 | A frame tower (four graphite posts) with a drill motor on top, a spindle and bit (hero) running down through the middle into a ground collar, a rubble chute on the side into an output bin at the front, anchor feet bolted to the rock. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • spindle + bit (hero)<br>• motor<br>• frame<br>• rubble chute + bin<br>• anchor feet |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (output only (raw ore)); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0) |
| Transparent | • none |
| Emissive | • status lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_bit` — BER |
| Animation | processing — drill bit (details: ANIMATIONS_MACHINES_A.md#starhaven:asteroid_drill) |
| Texture | 16 px/block, 64×64 atlas pages `asteroid_drill_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/asteroid_drill/asteroid_drill.bbmodel`<br>• `incoming/asteroid_drill/models/body.json`<br>• `incoming/asteroid_drill/models/lit.json`<br>• `incoming/asteroid_drill/models/unlit.json`<br>• `incoming/asteroid_drill/models/anim_bit.json`<br>• `incoming/asteroid_drill/textures/asteroid_drill_0.png  (+ asteroid_drill_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/asteroid_drill/collision.json`<br>• `incoming/asteroid_drill/preview_off.png`<br>• `incoming/asteroid_drill/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/asteroid_drill/body.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/lit.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/unlit.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/ber_bit.json`<br>• `assets/starhaven/textures/block/machine/asteroid_drill_<n>.png — texture refs starhaven:block/machine/asteroid_drill_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Space mining rig: white motor, graphite frame, hazard stripes on the collar. |

### starhaven:methane_harvester

**Methane Harvester** · Stage 4 (Titan) / 5D (Neridia) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Methane Harvester — `starhaven:methane_harvester` (block) |
| Purpose | On a Titan methane lake shore (or beside a Neridia methane seep): pumps and liquefies methane into rocket fuel, one Fuel Canister every 12 s. |
| Process | 15 E/t; canister waits in its slot; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/methane_harvester.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/methane_harvester.json`<br>• `assets/starhaven/models/block/methane_harvester_on.json` |
| Current textures | • `assets/starhaven/textures/block/methane_harvester_front.png`<br>• `assets/starhaven/textures/block/methane_harvester_front_on.png`<br>• `assets/starhaven/textures/block/methane_harvester_side.png`<br>• `assets/starhaven/textures/block/methane_harvester_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Light 8 when lit. Generator: `tools/art/generate_textures_stage4_worlds.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/destination/MethaneHarvesterBlockEntity.java (ProcessMachine, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block on a lake shore. |
| Geometry 🛠 | A pump head (hero) on a skid; an intake hose curving down off the front edge toward the lake; a liquefier drum with frost rings; a slim flare stack on top with a small flame at its tip when running; canister rack at the side. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. Face it toward the lake when placing (the intake hose is on the front). |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • pump head (hero)<br>• intake hose<br>• liquefier drum<br>• flare stack<br>• canister rack |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (output only (Fuel Canister)); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0)<br>• environment: liquid methane within 3 blocks |
| Transparent | • none |
| Emissive | • flare flame (lit layer, animated)<br>• status lamp |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_piston` — BER |
| Animation | processing — pump; flare (details: ANIMATIONS_MACHINES_A.md#starhaven:methane_harvester) |
| Texture | 16 px/block, 64×64 atlas pages `methane_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/methane_harvester/methane_harvester.bbmodel`<br>• `incoming/methane_harvester/models/body.json`<br>• `incoming/methane_harvester/models/lit.json`<br>• `incoming/methane_harvester/models/unlit.json`<br>• `incoming/methane_harvester/models/anim_piston.json`<br>• `incoming/methane_harvester/textures/methane_harvester_0.png  (+ methane_harvester_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/methane_harvester/collision.json`<br>• `incoming/methane_harvester/preview_off.png`<br>• `incoming/methane_harvester/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/methane_harvester/body.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/methane_harvester_<n>.png — texture refs starhaven:block/machine/methane_harvester_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Outer-system fuel stop: orange fuel coding, frosted drum, a tiny flare in the haze. |

### starhaven:atmospheric_collector

**Atmospheric Collector** · Stage 5 (Venus, Titan) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Atmospheric Collector — `starhaven:atmospheric_collector` (block) |
| Purpose | Under open sky in a dense atmosphere: 30 E/t → Advanced Polymer; Venus' acid chemistry adds a Sulfur every other cycle. |
| Process | Output to its single slot; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/atmospheric_collector.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/atmospheric_collector.json`<br>• `assets/starhaven/models/block/atmospheric_collector_on.json` |
| Current textures | • `assets/starhaven/textures/block/atmospheric_collector_front.png`<br>• `assets/starhaven/textures/block/atmospheric_collector_front_on.png`<br>• `assets/starhaven/textures/block/atmospheric_collector_side.png`<br>• `assets/starhaven/textures/block/atmospheric_collector_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage5.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/industry/IndustryMachine.java (ATMOSPHERIC_COLLECTOR, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, open sky. |
| Geometry 🛠 | A tall mast (4×4, to y 16) carrying a scoop dish (hero, 10 px across, tilted 22.5°) at the top; below, a filter cartridge rack (3 cartridges) around a compact processing box on a plinth. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • scoop dish (hero)<br>• mast<br>• filter cartridge rack<br>• processing box |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (output only (Advanced Polymer / Sulfur)); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0)<br>• environment: open sky, dense atmosphere |
| Transparent | • none |
| Emissive | • status lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_dish` — BER |
| Animation | processing — scoop dish (details: ANIMATIONS_MACHINES_A.md#starhaven:atmospheric_collector) |
| Texture | 16 px/block, 64×64 atlas pages `atmospheric_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/atmospheric_collector/atmospheric_collector.bbmodel`<br>• `incoming/atmospheric_collector/models/body.json`<br>• `incoming/atmospheric_collector/models/lit.json`<br>• `incoming/atmospheric_collector/models/unlit.json`<br>• `incoming/atmospheric_collector/models/anim_dish.json`<br>• `incoming/atmospheric_collector/textures/atmospheric_collector_0.png  (+ atmospheric_collector_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/atmospheric_collector/collision.json`<br>• `incoming/atmospheric_collector/preview_off.png`<br>• `incoming/atmospheric_collector/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/atmospheric_collector/body.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/lit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/ber_dish.json`<br>• `assets/starhaven/textures/block/machine/atmospheric_collector_<n>.png — texture refs starhaven:block/machine/atmospheric_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Atmospheric science gear: slender mast, white dish, yellow-green filter cartridges. |

### starhaven:deep_drill

**Deep Drill** · Stage 6F (Obsidian, Ferrus) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Deep Drill — `starhaven:deep_drill` (block) |
| Purpose | High-volume metal extraction over a Ferrus lode (1–6 below, ≤ 2 sideways): raw iron every cycle, copper every 3rd, gold every 7th, ferrite every 10th; up to 3 lodes drill faster. |
| Process | 120 E/t, 200 ticks per cycle; output into a touching chest/barrel, else its own 2 slots; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/deep_drill.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/deep_drill.json`<br>• `assets/starhaven/models/block/deep_drill_on.json` |
| Current textures | • `assets/starhaven/textures/block/deep_drill_front.png`<br>• `assets/starhaven/textures/block/deep_drill_front_on.png`<br>• `assets/starhaven/textures/block/deep_drill_side.png`<br>• `assets/starhaven/textures/block/deep_drill_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage6_obsidian.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/obsidian/DeepDrill.java (ProcessMachine, 2 slots)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block (decided). A 1×2×1 derrick is a candidate only if the lead asks (needs a MachineForm + part id). |
| Geometry 🛠 | Heavy derrick in one block: lattice frame (crossed graphite struts), a big bit (hero) on a kelly bar through the centre, a cable drum on the side, a gearbox on top, hazard-striped base frame, output chute to the side. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • bit + kelly bar (hero)<br>• lattice frame<br>• cable drum<br>• gearbox<br>• hazard base |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: 2 slots (raw iron left, by-products right) through every face; pushes into a touching chest/barrel first |
| Transparent | • none |
| Emissive | • status lamp (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_bit` — BER<br>• `anim_drum` — BER |
| Animation | processing — bit; cable drum (details: ANIMATIONS_MACHINES_A.md#starhaven:deep_drill) |
| Texture | 16 px/block, 64×64 atlas pages `deep_drill_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/deep_drill/deep_drill.bbmodel`<br>• `incoming/deep_drill/models/body.json`<br>• `incoming/deep_drill/models/lit.json`<br>• `incoming/deep_drill/models/unlit.json`<br>• `incoming/deep_drill/models/anim_bit.json`<br>• `incoming/deep_drill/models/anim_drum.json`<br>• `incoming/deep_drill/textures/deep_drill_0.png  (+ deep_drill_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/deep_drill/collision.json`<br>• `incoming/deep_drill/preview_off.png`<br>• `incoming/deep_drill/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/deep_drill/body.json`<br>• `assets/starhaven/models/block/machine/deep_drill/lit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/unlit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/ber_bit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/deep_drill_<n>.png — texture refs starhaven:block/machine/deep_drill_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Heavy mining: rust-world industry with hazard stripes, but still Starhaven-clean white and graphite. |

### starhaven:nebula_gas_collector

**Nebula Gas Collector** · Stage 6H (Ember Nebula) · priority **low** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Nebula Gas Collector — `starhaven:nebula_gas_collector` (block) |
| Purpose | Skims the Ember Nebula's ionised gas into an empty Sample Canister (1 → 1 Nebular Gas), only in the nebula under open space. |
| Process | 140 E/t for 600 ticks per canister; `lit` = working (light 9). |
| Current blockstate | `assets/starhaven/blockstates/nebula_gas_collector.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/nebula_gas_collector.json`<br>• `assets/starhaven/models/block/nebula_gas_collector_on.json` |
| Current textures | • `assets/starhaven/textures/block/nebula_gas_collector_front.png`<br>• `assets/starhaven/textures/block/nebula_gas_collector_front_on.png`<br>• `assets/starhaven/textures/block/nebula_gas_collector_side.png`<br>• `assets/starhaven/textures/block/nebula_gas_collector_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage6_deepspace.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/deepspace/NebulaCollector.java (ProcessMachine, 2 slots)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block, open space above. |
| Geometry 🛠 | A wide funnel scoop (hero) facing up (14 px across at the top, narrowing), magnetic iris vanes inside, gas canister racks on two sides, a base with the processing core. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • funnel scoop with iris vanes (hero)<br>• canister racks<br>• base core |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 = empty Sample Canister through top and the 4 sides; slot 1 = Nebular Gas out of the **bottom** (`ProcessMachine.getSlotsForFace`: DOWN → slot 1, others → slot 0) — show an intake on top/side and a discharge at the base |
| Transparent | • funnel glow (tint 10, lit) |
| Emissive | • coloured swirl in the funnel (lit, animated) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_vanes` — BER |
| Animation | processing — iris vanes; gas swirl (details: ANIMATIONS_MACHINES_A.md#starhaven:nebula_gas_collector) |
| Texture | 16 px/block, 64×64 atlas pages `nebula_gas_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/nebula_gas_collector/nebula_gas_collector.bbmodel`<br>• `incoming/nebula_gas_collector/models/body.json`<br>• `incoming/nebula_gas_collector/models/lit.json`<br>• `incoming/nebula_gas_collector/models/unlit.json`<br>• `incoming/nebula_gas_collector/models/anim_vanes.json`<br>• `incoming/nebula_gas_collector/textures/nebula_gas_collector_0.png  (+ nebula_gas_collector_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/nebula_gas_collector/collision.json`<br>• `incoming/nebula_gas_collector/preview_off.png`<br>• `incoming/nebula_gas_collector/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/nebula_gas_collector/body.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/lit.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/ber_vanes.json`<br>• `assets/starhaven/textures/block/machine/nebula_gas_collector_<n>.png — texture refs starhaven:block/machine/nebula_gas_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Deep-space collector: white funnel, ember-coloured glowing swirl. |

### starhaven:orbital_collector

**Orbital Collector** · Stage 7C · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Orbital Collector — `starhaven:orbital_collector` (block) |
| Purpose | A scoop-and-sail array that catches what drifts through an orbit (debris → Salvaged Components, solar wind → Helium-3 Cell, dust → Coal, …), one kind per orbit. |
| Process | Open space above, 40 E/t while working; keeps one stack of catch; status idle/working_<catch>; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/orbital_collector.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/orbital_collector.json`<br>• `assets/starhaven/models/block/orbital_collector_on.json` |
| Current textures | • `assets/starhaven/textures/block/orbital_collector_front.png`<br>• `assets/starhaven/textures/block/orbital_collector_front_on.png`<br>• `assets/starhaven/textures/block/orbital_collector_side.png`<br>• `assets/starhaven/textures/block/orbital_collector_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable, `_on` front) from `generate_textures_stage7_planetary.py`. Generator: `tools/art/generate_textures_stage7_planetary.py`. |
| Java | • `com/starhaven/planetary/PlanetaryBlocks.java`<br>• `com/starhaven/planetary/OrbitalCollector.java (ProcessMachine, 1 slot)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block on a station deck, open space above. |
| Geometry 🛠 | A low base (16×4×16) with a turntable; on it a collection scoop (hero) and four thin sail/collector fins (1 px thick, 6×10 px) raised on a mast in an X; a catch bin with a window at the front. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. Fins are thin: collide only base + mast (players can walk around the fins). |
| Components | • sail array + scoop (hero)<br>• turntable base<br>• catch bin window |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: one slot (output only (the catch)); hoppers/Transfer Nodes insert and extract through every face (`ProcessMachine.getSlotsForFace` → slot 0)<br>• environment: open space above |
| Transparent | • catch bin window |
| Emissive | • fin edge lights (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_array` — BER |
| Animation | processing — sail array (details: ANIMATIONS_MACHINES_A.md#starhaven:orbital_collector) |
| Texture | 16 px/block, 64×64 atlas pages `orbital_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/orbital_collector/orbital_collector.bbmodel`<br>• `incoming/orbital_collector/models/body.json`<br>• `incoming/orbital_collector/models/lit.json`<br>• `incoming/orbital_collector/models/unlit.json`<br>• `incoming/orbital_collector/models/anim_array.json`<br>• `incoming/orbital_collector/textures/orbital_collector_0.png  (+ orbital_collector_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/orbital_collector/collision.json`<br>• `incoming/orbital_collector/preview_off.png`<br>• `incoming/orbital_collector/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/orbital_collector/body.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/lit.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/ber_array.json`<br>• `assets/starhaven/textures/block/machine/orbital_collector_<n>.png — texture refs starhaven:block/machine/orbital_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Orbital tech: thin gold-tinted collector fins, white base, slow graceful turn. |

### starhaven:excavator

**Excavator** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Excavator — `starhaven:excavator` (block) |
| Purpose | Digs a square pit beyond its back (3×3 to 9×9), layer by layer to the bottom of the world, only natural ground; drops go into 27 slots or a touching inventory. |
| Process | 40 E/t; each block takes 4 + 4·hardness ticks; synced `On`, `Size`, `Preview`, `Layer` (the pit outline is drawn by `AreaRenderer`); `lit` = on and working. |
| Current blockstate | `assets/starhaven/blockstates/excavator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/excavator/body.json`<br>• `assets/starhaven/models/block/machine/excavator/item.json`<br>• `assets/starhaven/models/block/machine/excavator/lit.json`<br>• `assets/starhaven/models/block/machine/excavator/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/excavator_0.png`<br>• `assets/starhaven/textures/block/machine/excavator_1.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. The pit outline is a separate client renderer (AreaRenderer). Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/block/MachineBlock.java (AutomationBlocks)`<br>• `com/starhaven/automation/ExcavatorBlockEntity.java (AutoMachine)`<br>• `com/starhaven/client/automation/AreaRenderer.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block at the edge of the pit (pit beyond its back). |
| Geometry 🛠 | Current: heavy base, control cabinet at the front, drill tower over the back half (posts, motor, spindle, bit). Push: the tower should lean/reach toward the pit side (a boom over the back edge) with a cutter head, a conveyor/chute bringing spoil to the front bin; less cube in front. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The pit is behind it (the direction the player faced when placing). |
| Collision / selection | AutomationShapeData `excavator` (listed). Deliver new boxes. Current boxes (px, north-facing): `excavator` (AutomationShapeData): {0, 0, 0, 16, 11, 16}, {3, 11, 9, 13, 16, 16}. |
| Components | • drill tower/boom + bit (hero)<br>• control cabinet with screen + dial<br>• spoil chute<br>• hazard band |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: 27 slots through every face; pushes into a touching inventory on any other side |
| Transparent | • none |
| Emissive | • screen + lamps (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_bit` — BER |
| Animation | processing — spindle + bit (details: ANIMATIONS_MACHINES_A.md#starhaven:excavator) |
| Texture | 16 px/block, 64×64 atlas pages `excavator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/excavator/excavator.bbmodel`<br>• `incoming/excavator/models/body.json`<br>• `incoming/excavator/models/lit.json`<br>• `incoming/excavator/models/unlit.json`<br>• `incoming/excavator/models/anim_bit.json`<br>• `incoming/excavator/textures/excavator_0.png  (+ excavator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/excavator/collision.json`<br>• `incoming/excavator/preview_off.png`<br>• `incoming/excavator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/excavator/body.json`<br>• `assets/starhaven/models/block/machine/excavator/lit.json`<br>• `assets/starhaven/models/block/machine/excavator/unlit.json`<br>• `assets/starhaven/models/block/machine/excavator/ber_bit.json`<br>• `assets/starhaven/textures/block/machine/excavator_<n>.png — texture refs starhaven:block/machine/excavator_<n>` |
| Limitations | • The bit cannot reach the pit (it is outside the block): suggest digging motion, not real reach. |
| Visual direction | Construction machinery: hazard yellow accents, graphite boom, white cabinet. |

## Manufacturing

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
| Collision / selection | Main: 3 boxes (listed). v2 branch: 8 boxes. Deliver new boxes. Current boxes (px, north-facing): `fabricator` (MachineShapeData): {0, 0, 0, 16, 10, 16}, {0, 10, 1, 2, 15, 15}, {14, 10, 1, 16, 15, 15}. |
| Components | • print chamber + bed (hero)<br>• gantry bridge + tool head + nozzle lamp<br>• screen<br>• drawers<br>• e-stop<br>• material spool |
| I/O faces | • power: none (not a power conductor)<br>• items: none (crafts from the player's inventory) |
| Transparent | • chamber glass (tint 8) |
| Emissive | • screen (working/idle)<br>• status lamp amber (working) / green (idle)<br>• nozzle lamp (BER) |
| State layers | • `body` — always<br>• `working` — working=true<br>• `idle` — working=false: gantry parked<br>• `anim_bridge` — BER<br>• `anim_head` — BER, around (8,_,8)<br>• `anim_nozzle` — BER, full-bright<br>• `anim_layer` — BER v2: one print layer 0.25 px |
| Animation | processing, interaction — gantry; tool head; part growth (details: ANIMATIONS_MACHINES_A.md#starhaven:fabricator) |
| Texture | 16 px/block, 64×64 atlas pages `fabricator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/fabricator/fabricator.bbmodel`<br>• `incoming/fabricator/models/body.json`<br>• `incoming/fabricator/models/working.json`<br>• `incoming/fabricator/models/idle.json`<br>• `incoming/fabricator/models/anim_bridge.json`<br>• `incoming/fabricator/models/anim_head.json`<br>• `incoming/fabricator/models/anim_nozzle.json`<br>• `incoming/fabricator/models/anim_layer.json`<br>• `incoming/fabricator/textures/fabricator_0.png  (+ fabricator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/fabricator/collision.json`<br>• `incoming/fabricator/preview_off.png`<br>• `incoming/fabricator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fabricator/body.json`<br>• `assets/starhaven/models/block/machine/fabricator/working.json`<br>• `assets/starhaven/models/block/machine/fabricator/idle.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_bridge.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_head.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_nozzle.json`<br>• `assets/starhaven/models/block/machine/fabricator/ber_layer.json`<br>• `assets/starhaven/textures/block/machine/fabricator_<n>.png — texture refs starhaven:block/machine/fabricator_<n>` |
| Limitations | • Head/bridge paths are code (FabricatorBlock.headX/headZ): give us the bed rectangle and rail heights of your model. |
| Visual direction | The player's most-used machine: make it a proud, recognisable maker-bench with a glowing print chamber. |

### starhaven:auto_fabricator

**Auto-Fabricator** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Auto-Fabricator — `starhaven:auto_fabricator` (block) |
| Purpose | Makes one chosen Fabricator blueprint again and again from its 18-slot input buffer and touching inventories (top, back, sides); results to 9 output slots. |
| Process | 160 ticks at 40 E/t per run; ingredients taken all at once at the end; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/auto_fabricator.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/auto_fabricator/body.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/item.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/lit.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/auto_fabricator_0.png`<br>• `assets/starhaven/textures/block/machine/auto_fabricator_1.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/block/MachineBlock.java (AutomationBlocks)`<br>• `com/starhaven/automation/AutoFabricatorBlockEntity.java (AutoMachine)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block. |
| Geometry 🛠 | Current: cabinet with a glass enclosure holding a print bed, an arm with a lit tool head, a part on the bed. Push: articulated arm (2 segments) as the hero, a visible input feed from the top hopper, an output tray at the bottom front, clearer family resemblance to the Fabricator. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | AutomationShapeData `auto_fabricator` (listed). Deliver new boxes. Current boxes (px, north-facing): `auto_fabricator` (AutomationShapeData): {0, 0, 1, 16, 16, 15}. |
| Components | • enclosed print chamber with arm + tool head (hero)<br>• top feed hopper<br>• output tray<br>• screen + e-stop |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: input buffer (18) through top and the 4 sides; output (9) out of the bottom (`getSlotsForFace`: DOWN → outputs)<br>• also pulls ingredients from inventories touching top, back and sides |
| Transparent | • enclosure glass (tint 8) |
| Emissive | • tool lamp (cyan) + screen (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_arm` — BER<br>• `anim_head` — BER |
| Animation | processing — arm sweep (details: ANIMATIONS_MACHINES_A.md#starhaven:auto_fabricator) |
| Texture | 16 px/block, 64×64 atlas pages `auto_fabricator_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/auto_fabricator/auto_fabricator.bbmodel`<br>• `incoming/auto_fabricator/models/body.json`<br>• `incoming/auto_fabricator/models/lit.json`<br>• `incoming/auto_fabricator/models/unlit.json`<br>• `incoming/auto_fabricator/models/anim_arm.json`<br>• `incoming/auto_fabricator/models/anim_head.json`<br>• `incoming/auto_fabricator/textures/auto_fabricator_0.png  (+ auto_fabricator_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/auto_fabricator/collision.json`<br>• `incoming/auto_fabricator/preview_off.png`<br>• `incoming/auto_fabricator/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/auto_fabricator/body.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/lit.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/unlit.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/ber_arm.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/ber_head.json`<br>• `assets/starhaven/textures/block/machine/auto_fabricator_<n>.png — texture refs starhaven:block/machine/auto_fabricator_<n>` |
| Limitations | — |
| Visual direction | The industrial twin of the Fabricator: same print chamber language, more automation hardware. |

### starhaven:orbital_crystallizer

**Orbital Crystallizer** · Stage 2 · priority **medium** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Orbital Crystallizer — `starhaven:orbital_crystallizer` (block) |
| Purpose | Grows flawless Photonic Crystals from anorthosite; works only aboard an orbital station (no gravity). |
| Process | 30 E/t for 160 ticks per crystal; `lit` = working. |
| Current blockstate | `assets/starhaven/blockstates/orbital_crystallizer.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/orbital_crystallizer.json`<br>• `assets/starhaven/models/block/orbital_crystallizer_on.json` |
| Current textures | • `assets/starhaven/textures/block/orbital_crystallizer_front.png`<br>• `assets/starhaven/textures/block/orbital_crystallizer_front_on.png`<br>• `assets/starhaven/textures/block/orbital_crystallizer_side.png`<br>• `assets/starhaven/textures/block/orbital_crystallizer_top.png` |
| Existing rendering ✅ | baked JSON cube (orientable). Generator: `tools/art/generate_textures_stage2.py`. |
| Java | • `com/starhaven/block/MachineBlock.java`<br>• `com/starhaven/machine/CrystallizerBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block on a station. |
| Geometry 🛠 | A glass sphere chamber (hero, 10 px octagonal ball from stepped boxes) on a ring mount, a crystal seed floating inside, a feed tube below from a base unit with the control panel. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full cube 0,0,0→16,16,16 (`MachineBlock.getShape` returns `Shapes.block()` because the id has no entry in `MachineShapeData`). Required: 1–8 coarse boxes (north-facing px) covering every part ≥ 2 px; we add them to `MachineShapeData` (turned per facing by `MachineShapes`). Selection outline = same boxes. |
| Components | • glass growth chamber with floating crystal (hero)<br>• ring mount<br>• feed tube<br>• base + panel |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: slot 0 anorthosite through top and sides, slot 1 crystal out of the bottom (`getSlotsForFace`: DOWN → 1) |
| Transparent | • chamber glass (tint 8) |
| Emissive | • crystal (tint 10 while lit)<br>• panel |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_crystal` — BER<br>• `anim_ring` — BER |
| Animation | processing — crystal seed; ring (details: ANIMATIONS_MACHINES_A.md#starhaven:orbital_crystallizer) |
| Texture | 16 px/block, 64×64 atlas pages `orbital_crystallizer_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/orbital_crystallizer/orbital_crystallizer.bbmodel`<br>• `incoming/orbital_crystallizer/models/body.json`<br>• `incoming/orbital_crystallizer/models/lit.json`<br>• `incoming/orbital_crystallizer/models/unlit.json`<br>• `incoming/orbital_crystallizer/models/anim_crystal.json`<br>• `incoming/orbital_crystallizer/models/anim_ring.json`<br>• `incoming/orbital_crystallizer/textures/orbital_crystallizer_0.png  (+ orbital_crystallizer_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/orbital_crystallizer/collision.json`<br>• `incoming/orbital_crystallizer/preview_off.png`<br>• `incoming/orbital_crystallizer/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/orbital_crystallizer/body.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/lit.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/unlit.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/ber_crystal.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/ber_ring.json`<br>• `assets/starhaven/textures/block/machine/orbital_crystallizer_<n>.png — texture refs starhaven:block/machine/orbital_crystallizer_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Zero-g lab: clear glass, a glowing photonic crystal, white ring mount. |

## Agriculture & cooking

### starhaven:hydroponic_tray

**Hydroponic Tray** · Stage 2 · priority **high** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Hydroponic Tray — `starhaven:hydroponic_tray` (block) |
| Purpose | Farmland that never dries or tramples; vanilla crops grow on it (on other worlds only in breathable air); a Water Canister in its reservoir doubles growth for a while; four or more trays in a greenhouse room get one more chance. |
| Process | Random ticks give the crop above extra growth; `water` 0–3 = reservoir (drops by 1 now and then). |
| Current blockstate | `assets/starhaven/blockstates/hydroponic_tray.json` (properties: none) |
| Current models | • `assets/starhaven/models/block/hydroponic_tray.json` |
| Current textures | • `assets/starhaven/textures/block/hydroponic_tray_rim.png`<br>• `assets/starhaven/textures/block/hydroponic_tray_side.png`<br>• `assets/starhaven/textures/block/hydroponic_tray_top.png` |
| Existing rendering ✅ | baked JSON: base 16×14×16 + 1 px rim (tray look), `hydroponic_tray_top/_side/_rim`. One model for all states (water level not shown). Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_textures_stage2.py`. |
| Java | • `com/starhaven/block/HydroponicTrayBlock.java (FarmBlock)` |
| Size | 1×1×1 block(s); envelope 16×15×16 px (x×y×z) |
| Footprint | Single block; laid in long rows and grids in greenhouses and the Odyssey hydroponics. |
| Geometry 🛠 | A trough on legs: graphite legs/base (y 0–6) with open space under the tray, a white tray body (y 6–15) with a 1 px rim, a nutrient medium top surface at y 14 (dark substrate with water channels), a reservoir window on the side showing the water level (hero), a feed pipe stub at 5..11; rims to the block edge so rows read continuous. |
| Orientation | No facing property: one model for every placement. Design it to read well from all four sides (no single front). Rows must tile in both directions. |
| Collision / selection | Current: FarmBlock shape box(0,0,0,16,15,16). Keep top at 15 px (crops above sit as on farmland). |
| Components | • substrate surface<br>• reservoir level window (hero)<br>• tray rim<br>• legs<br>• feed pipe stub |
| I/O faces | • interaction: Water Canister fills the reservoir<br>• crops planted on top |
| Transparent | • reservoir window (tint 8) |
| Emissive | • none |
| State layers | • `body` — always<br>• `water_0 .. water_3` — water=N (blockstate wiring is ours) |
| Animation | level — reservoir level (details: ANIMATIONS_MACHINES_A.md#starhaven:hydroponic_tray) |
| Texture | 16 px/block, 64×64 atlas pages `hydroponic_tray_<n>.png` |
| Deliver | format `java_block_model`<br>• `incoming/hydroponic_tray/hydroponic_tray.bbmodel`<br>• `incoming/hydroponic_tray/models/body.json`<br>• `incoming/hydroponic_tray/models/water_0.json`<br>• `incoming/hydroponic_tray/models/water_1.json`<br>• `incoming/hydroponic_tray/models/water_2.json`<br>• `incoming/hydroponic_tray/models/water_3.json`<br>• `incoming/hydroponic_tray/textures/hydroponic_tray_0.png  (+ hydroponic_tray_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/hydroponic_tray/collision.json`<br>• `incoming/hydroponic_tray/preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/hydroponic_tray/body.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_0.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_1.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_2.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_3.json`<br>• `assets/starhaven/textures/block/machine/hydroponic_tray_<n>.png — texture refs starhaven:block/machine/hydroponic_tray_<n>` |
| Limitations | • Top must stay at y 15 (farmland height) so vanilla crops sit right.<br>• No facing. |
| Visual direction | Clean agri-tech: white tray, dark living substrate, water-blue reservoir. |

### starhaven:galley

**Galley** · Stage 7F · priority **high** · status **needs_new** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Galley — `starhaven:galley` (block) |
| Purpose | One simple cooking station for Earth, habitats and the Odyssey: four ingredient slots, a bowl slot and the dish; cooks recipes with no fuel or power. |
| Process | While loaded, if the ingredients make a recipe and the dish slot has room it cooks for the recipe time, then takes the ingredients (and a bowl) and outputs the dish; `lit` = cooking (light 6). |
| Current blockstate | `assets/starhaven/blockstates/galley.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/galley.json`<br>• `assets/starhaven/models/block/galley_on.json` |
| Current textures | • `assets/starhaven/textures/block/galley_front.png`<br>• `assets/starhaven/textures/block/galley_front_on.png`<br>• `assets/starhaven/textures/block/galley_side.png`<br>• `assets/starhaven/textures/block/galley_top.png`<br>• `assets/starhaven/textures/block/galley_top_on.png` |
| Existing rendering ✅ | baked JSON cube (orientable; `_on` swaps front and top: the hob glows). Generator: `tools/art/generate_odyssey.py`, `tools/art/generate_odyssey_decor.py`, `tools/art/generate_textures_stage7_wildlife.py`. |
| Java | • `com/starhaven/wildlife/GalleyBlock.java`<br>• `com/starhaven/wildlife/GalleyBlockEntity.java` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block; set in kitchen counters and the Odyssey galley. |
| Geometry 🛠 | A counter-height unit (y 0–14) with a worktop (16×1×16, white with a steel edge) carrying a two-ring hob (hero: rings glow orange when cooking) and a pot on one ring; below, an oven door with a window, a control knob row; a toe-kick recess at the base so it lines up with Odyssey counters (`odyssey_counter` is 15 px tall). |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. |
| Collision / selection | Current: full block. Required: counter body + worktop boxes (≤ 15 px top so it lines up with counters). |
| Components | • hob with glowing rings (hero)<br>• pot<br>• oven door with window<br>• knobs<br>• worktop |
| I/O faces | • none (no power, no oxygen, no hopper access — the block entity is not a sided container)<br>• interaction: right-click opens the Galley screen |
| Transparent | • oven window (tint 8) |
| Emissive | • hob rings + oven light (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_lid` — BER (optional) |
| Animation | processing — hob glow; pot lid rattle (details: ANIMATIONS_MACHINES_A.md#starhaven:galley) |
| Texture | 16 px/block, 64×64 atlas pages `galley_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/galley/galley.bbmodel`<br>• `incoming/galley/models/body.json`<br>• `incoming/galley/models/lit.json`<br>• `incoming/galley/models/unlit.json`<br>• `incoming/galley/models/anim_lid.json`<br>• `incoming/galley/textures/galley_0.png  (+ galley_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/galley/collision.json`<br>• `incoming/galley/preview_off.png`<br>• `incoming/galley/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/galley/body.json`<br>• `assets/starhaven/models/block/machine/galley/lit.json`<br>• `assets/starhaven/models/block/machine/galley/unlit.json`<br>• `assets/starhaven/models/block/machine/galley/ber_lid.json`<br>• `assets/starhaven/textures/block/machine/galley_<n>.png — texture refs starhaven:block/machine/galley_<n>` |
| Limitations | • Needs `noOcclusion()` for a non-full model (our job). |
| Visual direction | Homely in a hard place: white counter, steel edges, warm orange hob. |

### starhaven:crop_harvester

**Crop Harvester** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Crop Harvester — `starhaven:crop_harvester` (block) |
| Purpose | Watches a 9×9 field beyond its back, picks what is ripe, replants from the harvest's seeds and keeps the produce (18 slots or a touching inventory). |
| Process | 2 E/t while watching, 60 E per plant picked; status off/no_power/full/working/working_harvest; `lit` = on and working. |
| Current blockstate | `assets/starhaven/blockstates/crop_harvester.json` (properties: facing, lit) |
| Current models | • `assets/starhaven/models/block/machine/crop_harvester/body.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/item.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/unlit.json` |
| Current textures | • `assets/starhaven/textures/block/machine/crop_harvester_0.png` |
| Existing rendering ✅ | Stage 7G shaped multipart generated by `tools/art/generate_automation_models.py` (pilot style, machinekit): `body` + `lit`/`unlit`, tint-index render hints (MachineRenderModel), cutout. No moving-part renderer. Field preview outline drawn by `AreaRenderer` when `Preview` is on. Generator: `tools/art/generate_automation_models.py`. |
| Java | • `com/starhaven/block/MachineBlock.java (AutomationBlocks)`<br>• `com/starhaven/automation/CropHarvesterBlockEntity.java (AutoMachine)` |
| Size | 1×1×1 block(s); envelope 16×16×16 px (x×y×z) |
| Footprint | Single block at the edge of a field (field beyond its back). |
| Geometry 🛠 | Current: cabinet with door + screen, produce bin on top, harvesting reel on the field side, sensor mast with a lens watching the field, chute on the left. Push: lower body, a bigger reel (hero) reaching over the back edge, a sensor head that visibly scans, a clear produce bin. |
| Orientation | `facing` ∈ north/east/south/west (block state, horizontal only); set to the opposite of the placer's look, so the model's **front = north face (z = 0) faces the player**. The blockstate turns the whole model y = 0/90/180/270° for north/east/south/west — model it north-facing only. The field is behind it (the direction the player faced when placing). |
| Collision / selection | AutomationShapeData `crop_harvester` (listed). Deliver new boxes. Current boxes (px, north-facing): `crop_harvester` (AutomationShapeData): {1, 0, 1, 15, 11, 15}, {2, 11, 2, 14, 16, 14}. |
| Components | • harvesting reel (hero)<br>• sensor head with lens<br>• produce bin<br>• cabinet with screen<br>• chute |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: 18 slots through every face; pushes produce into an inventory touching any other side (chest on top, Storage Vault beside) |
| Transparent | • sensor lens |
| Emissive | • screen, sensor lamp (green), bin lamp (amber) — lit layer |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `anim_reel` — BER<br>• `anim_sensor` — BER |
| Animation | processing — reel; sensor sweep (details: ANIMATIONS_MACHINES_A.md#starhaven:crop_harvester) |
| Texture | 16 px/block, 64×64 atlas pages `crop_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`<br>• `incoming/crop_harvester/crop_harvester.bbmodel`<br>• `incoming/crop_harvester/models/body.json`<br>• `incoming/crop_harvester/models/lit.json`<br>• `incoming/crop_harvester/models/unlit.json`<br>• `incoming/crop_harvester/models/anim_reel.json`<br>• `incoming/crop_harvester/models/anim_sensor.json`<br>• `incoming/crop_harvester/textures/crop_harvester_0.png  (+ crop_harvester_1.png … if more pages; animated strips + .png.mcmeta)`<br>• `incoming/crop_harvester/collision.json`<br>• `incoming/crop_harvester/preview_off.png`<br>• `incoming/crop_harvester/preview_on.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/crop_harvester/body.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/ber_reel.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/ber_sensor.json`<br>• `assets/starhaven/textures/block/machine/crop_harvester_<n>.png — texture refs starhaven:block/machine/crop_harvester_<n>` |
| Limitations | — |
| Visual direction | Friendly farm automation: white body, green "ripe" lamps, orange reel tines. |
