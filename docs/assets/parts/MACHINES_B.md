# Asset specifications - Machines B

Workstream **ASSETS-MACHINES-B**: scientific equipment, habitat components (prefab modules, the 7H construction set,
furniture), space-station components, spacecraft interior equipment (Odyssey and Wayfarer) and other functional and
decorative blocks (navigation beacons, deep-space set pieces). Power, oxygen, industry, extraction, manufacturing and
farming/cooking machines are in the MACHINES-A part.

These specs are written for an external asset author who cannot see the repository. Every `### starhaven:<id>`
section stands alone **together with section 0 below**, which goes with every batch. Animation details are in
`ANIMATIONS_MACHINES_B.md` (same anchors); the machine-readable list is `docs/assets/manifest/machines_b.json`.

All facts (ids, states, shapes, light levels, current files, what drives each visual) were read from the code and
assets at this commit. Recommendations ("recommended", "target", "proposed") are ours and are marked as such; anything
that needs new code or a new synced state says so.

## 0. Conventions for every batch (binding for the asset author)

**Look.** Starhaven is original clean sci-fi: white enamel panels, graphite frames and mechanics, small coloured
accents, lit displays. Readable silhouette first (recognisable as a black shape at 8 blocks), one hero part per block,
real geometry for anything that would cast a shadow, paint only for what is flat in reality. Inspired by the mechanical
honesty of Create and Immersive Engineering and Subnautica's clean industrial design, but never copied. The player's
feedback on the first models: more distinctive silhouettes, less reliance on rectangular outer casings, recessed areas
and exposed internals, pipes/cables/tanks/supports, better integrated displays, and models that look good inside a
furnished habitat, not only on a test platform.

**Palette and colour contract** (from `docs/STAGE7_ART_DIRECTION.md`):

| Material | Use | Hex (base) |
|---|---|---|
| enamel white | casings, cabinets, furniture shells (50-70 %) | `e3e8eb` |
| enamel shade | recesses, undersides, inner panels | a step darker than enamel |
| graphite / graphite dark | frames, plinths, bezels, slots, deep recesses (20-35 %) | dark blue-grey |
| steel / steel pipe | rails, rods, handles, pipes | light grey with one glint pixel |
| rubber | feet, hoses, cable looms (matte, no glint) | near-black |
| copper | terminals, bus bars, coils (power only) | copper |
| orange | power and hazard: switches, handwheels, warning bands (<= 5 %) | orange |
| O2 blue / water blue | oxygen and water pipe bands and labels | blue |
| teal | life-support and habitat tags | teal |
| hazard | yellow/black stripes, big machines only | yellow/black |

Colour meaning is a contract: **orange = power/danger, blue = oxygen, water-blue = water, green = OK/charged,
amber = working/attention, red = stopped/empty or aviation, cyan = information.**

**Painting.** 16 texels per block everywhere (one texel = one model pixel). Light comes from the top-left: every face
of 3x3 px or more gets a 1 px lit edge top/left and a 1 px shaded edge bottom/right; metal gets one glint pixel; glass
is a pale translucent fill with a brighter frame line and one diagonal gloss streak. No noise, no random pixels, no
photo textures, no recolours of vanilla or other mods' art.

**Detail scale.** Smallest geometry 1 px (lamps, terminals, rungs, levers); 0.5 px only for thin plates (labels,
screens 0.5 px proud of their bezel - never coplanar, so nothing z-fights). Panels recessed/raised 0.5-1 px, frames
and posts 2 px, pipes 2-3 px, plinths 2-3 px on 1 px feet. At most a door, a display and two small parts per 16 px face.

**Coordinates and orientation.** Model pixels, origin at the block's bottom-north-west corner: +X east, +Y up, +Z
south. Blocks with `facing` are modelled facing NORTH: the front (screens, doors, the side the player uses) is the -Z
face; the game rotates the model for east/south/west. Wall-mounted blocks are modelled with their back against the wall
at z 16. Elements must stay within -16..32 px on every axis. Baked (static) parts: Java block model rules - cuboids
only, element rotation in 22.5 deg steps about one axis. Moving parts (drawn by a renderer) may use any angle.

**Groups and render hints** (name your Blockbench groups like this; we convert them):
- `*_emissive` - full-bright, no shading (screens, lamps, gauges): becomes tint index 9.
- `*_glass` - translucent (glass, fluids): tint index 8. `*_plasma` - translucent and emissive: tint index 10.
- `state_<name>` - parts that exist only in one block state (e.g. `state_lit` and `state_unlit`; `state_active` /
  `state_idle`). Every emissive part needs an "off" twin (dim material) in the other state group. Shared parts go in `body`.
- moving parts - their own top-level group named as in the animation spec, with the pivot set on the group.
- `collide` - plain invisible cuboids that give the coarse collision/selection boxes (union, inside 0..16 unless the
  section says otherwise). Not rendered.
- Tint index 0 is reserved for our colour providers (Survey Beacon lamp, Odyssey light themes): use it only where a
  section says so.

**Textures.** Pack faces as UV islands on **64x64 pages** (`<id>_0.png`, `<id>_1.png` ...), 16 px per block, identical
faces may share an island. Plain cube blocks ("re-texture" sections) deliver 16x16 face textures at the listed names.
Animated textures: vertical strip of 16x16 (or island-sized) frames plus the frame time in ticks (1 tick = 1/20 s).

**What we (Claude) do, not the author:** block states and blockstate JSON, collision/selection shapes from your
`collide` group, block entity renderers for moving parts, light levels (block light stays modest; the glow comes from
your emissive faces), state sync, item models, Sodium/Iris/shader checks and in-game screenshots.

**What drives visuals in game.** Only *block states* are synced to every client (e.g. `lit`, `level`, `open`,
`active`). Block-entity data reaches clients only for the Display Case (its item) and the Survey Beacon (name, colour).
Machine progress, fuel numbers, crew names etc. exist only inside open menus, so a model cannot show them unless a
section says we will add a state ("proposed"). Visuals must never show a state the machine is not in.

**Delivery.** One folder per asset: `incoming/<id>/` with `<id>.bbmodel` (Blockbench source, groups named as above),
`<id>.json` (Java block model export), `<id>_0.png` ... texture pages, animated strips, and `<id>_preview.png` (a
render: front 3/4 view, back 3/4 view, both states). Never change an id, a state name or a seat height.

## Counts

| Category | high | medium | low | total |
|---|---|---|---|---|
| Scientific equipment | 5 | 4 | 1 | 10 |
| Habitat components | 1 | 11 | 11 | 23 |
| Space station components | 4 | 3 | 3 | 10 |
| Spacecraft interior equipment | 5 | 8 | 15 | 28 |
| Other functional and decorative assets | 0 | 6 | 9 | 15 |
| **All** | 15 | 32 | 39 | 86 |

## Index

| id | name | category | priority | status | deliver |
|---|---|---|---|---|---|
| [`starhaven:research_station`](#starhaven:research_station) | Research Station | science | high | needs_new | bbmodel_block_animated |
| [`starhaven:survey_scanner`](#starhaven:survey_scanner) | Orbital Survey Scanner | science | high | needs_new | bbmodel_block_animated |
| [`starhaven:deep_space_observatory`](#starhaven:deep_space_observatory) | Deep-Space Observatory | science | high | needs_new | bbmodel_block_animated |
| [`starhaven:deep_space_relay`](#starhaven:deep_space_relay) | Deep-Space Relay | science | high | needs_new | bbmodel_block_animated |
| [`starhaven:interstellar_nav_array`](#starhaven:interstellar_nav_array) | Interstellar Navigation Array | science | high | needs_new | bbmodel_block_animated |
| [`starhaven:horizon_array`](#starhaven:horizon_array) | Horizon Array | science | medium | needs_new | java_block_model |
| [`starhaven:telescope`](#starhaven:telescope) | Telescope | science | medium | needs_improvement | java_block_model |
| [`starhaven:lab_bench`](#starhaven:lab_bench) | Lab Bench | science | medium | needs_improvement | java_block_model |
| [`starhaven:data_terminal`](#starhaven:data_terminal) | Data Terminal (abandoned site) | science | low | needs_improvement | java_block_model |
| [`starhaven:project_console`](#starhaven:project_console) | Project Console | science | medium | needs_new | java_block_model |
| [`starhaven:habitat_hull`](#starhaven:habitat_hull) | Habitat Hull (prefab module family) | habitat_component | low | ok_reference | none |
| [`starhaven:habitat_port`](#starhaven:habitat_port) | Habitat Port | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:airlock_door`](#starhaven:airlock_door) | Airlock Door (prefab module) | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:habitat_elevator`](#starhaven:habitat_elevator) | Elevator Pad | habitat_component | medium | needs_new | java_block_model |
| [`starhaven:hull_panel`](#starhaven:hull_panel) | Hull Panel | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:floor_panel`](#starhaven:floor_panel) | Floor Panel | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:ceiling_panel`](#starhaven:ceiling_panel) | Ceiling Panel | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:structural_frame`](#starhaven:structural_frame) | Structural Frame | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:pressure_window`](#starhaven:pressure_window) | Pressure Window | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:airlock_hatch`](#starhaven:airlock_hatch) | Airlock Hatch | habitat_component | high | needs_new | java_block_model |
| [`starhaven:atmosphere_controller`](#starhaven:atmosphere_controller) | Atmosphere Controller | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:storage_cabinet`](#starhaven:storage_cabinet) | Storage Cabinet | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:science_desk`](#starhaven:science_desk) | Science Desk | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:display_case`](#starhaven:display_case) | Display Case | habitat_component | low | ok_reference | none |
| [`starhaven:bunk`](#starhaven:bunk) | Bunk | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:chair`](#starhaven:chair) | Chair | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:table`](#starhaven:table) | Table | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:locker`](#starhaven:locker) | Locker | habitat_component | medium | needs_new | java_block_model |
| [`starhaven:equipment_rack`](#starhaven:equipment_rack) | Equipment Rack | habitat_component | medium | needs_new | java_block_model |
| [`starhaven:wall_lamp`](#starhaven:wall_lamp) | Wall Lamp | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:status_display`](#starhaven:status_display) | Status Display | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:shelter_core`](#starhaven:shelter_core) | Emergency Shelter Core | habitat_component | medium | needs_improvement | java_block_model |
| [`starhaven:shelter_wall`](#starhaven:shelter_wall) | Emergency Shelter Wall | habitat_component | low | needs_improvement | java_block_model |
| [`starhaven:docking_port`](#starhaven:docking_port) | Docking Port | station_component | high | needs_new | bbmodel_block_animated |
| [`starhaven:landing_pad`](#starhaven:landing_pad) | Landing Pad | station_component | low | needs_improvement | java_block_model |
| [`starhaven:landing_pad_marking`](#starhaven:landing_pad_marking) | Landing Pad Marking | station_component | low | needs_improvement | java_block_model |
| [`starhaven:landing_light`](#starhaven:landing_light) | Landing Light | station_component | medium | needs_new | java_block_model |
| [`starhaven:fuel_storage_tank`](#starhaven:fuel_storage_tank) | Fuel Storage Tank | station_component | high | needs_new | java_block_model |
| [`starhaven:shipyard_console`](#starhaven:shipyard_console) | Shipyard Console | station_component | high | needs_new | bbmodel_block_animated |
| [`starhaven:flagship_yard`](#starhaven:flagship_yard) | Flagship Yard | station_component | high | needs_new | bbmodel_block_animated |
| [`starhaven:hub_console`](#starhaven:hub_console) | Hub Console | station_component | medium | needs_new | java_block_model |
| [`starhaven:garage_console`](#starhaven:garage_console) | Garage Console | station_component | low | needs_improvement | java_block_model |
| [`starhaven:vehicle_charging_pad`](#starhaven:vehicle_charging_pad) | Vehicle Charging Pad | station_component | medium | needs_improvement | java_block_model |
| [`starhaven:helm_console`](#starhaven:helm_console) | Helm Console | ship_interior | high | needs_new | java_block_model |
| [`starhaven:engineering_console`](#starhaven:engineering_console) | Engineering Console | ship_interior | high | needs_new | java_block_model |
| [`starhaven:vessel_hatch`](#starhaven:vessel_hatch) | Vessel Hatch | ship_interior | medium | needs_new | java_block_model |
| [`starhaven:vessel_hull`](#starhaven:vessel_hull) | Vessel Hull (Wayfarer interior) | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:vessel_floor`](#starhaven:vessel_floor) | Vessel Floor (Wayfarer interior) | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:vessel_window`](#starhaven:vessel_window) | Vessel Window (Wayfarer interior) | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:vessel_light`](#starhaven:vessel_light) | Vessel Light (Wayfarer interior) | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_reactor`](#starhaven:odyssey_reactor) | Odyssey Reactor | ship_interior | high | needs_new | java_block_model |
| [`starhaven:life_support_core`](#starhaven:life_support_core) | Life Support Core | ship_interior | high | needs_new | bbmodel_block_animated |
| [`starhaven:nav_table`](#starhaven:nav_table) | Navigation Table | ship_interior | high | needs_new | bbmodel_block_animated |
| [`starhaven:comms_console`](#starhaven:comms_console) | Comms Console | ship_interior | medium | needs_new | java_block_model |
| [`starhaven:medical_station`](#starhaven:medical_station) | Medical Station | ship_interior | medium | needs_new | java_block_model |
| [`starhaven:berth_plaque`](#starhaven:berth_plaque) | Berth Plaque | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:ship_power_tap`](#starhaven:ship_power_tap) | Ship Power Tap | ship_interior | medium | needs_new | java_block_model |
| [`starhaven:ship_oxygen_tap`](#starhaven:ship_oxygen_tap) | Ship Oxygen Tap | ship_interior | medium | needs_new | java_block_model |
| [`starhaven:odyssey_console`](#starhaven:odyssey_console) | Odyssey Console | ship_interior | medium | needs_improvement | java_block_model |
| [`starhaven:deck_map_terminal`](#starhaven:deck_map_terminal) | Deck Map Terminal | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_captain_chair`](#starhaven:odyssey_captain_chair) | Captain's Chair | ship_interior | medium | needs_improvement | java_block_model |
| [`starhaven:odyssey_sofa`](#starhaven:odyssey_sofa) | Odyssey Sofa | ship_interior | medium | needs_improvement | java_block_model |
| [`starhaven:odyssey_counter`](#starhaven:odyssey_counter) | Odyssey Counter | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_tank`](#starhaven:odyssey_tank) | Odyssey Tank | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_railing`](#starhaven:odyssey_railing) | Odyssey Railing | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_light_strip`](#starhaven:odyssey_light_strip) | Odyssey Light Strip | ship_interior | low | ok_reference | none |
| [`starhaven:odyssey_ceiling_light`](#starhaven:odyssey_ceiling_light) | Odyssey Ceiling Light | ship_interior | low | ok_reference | none |
| [`starhaven:odyssey_sign`](#starhaven:odyssey_sign) | Odyssey Room Sign | ship_interior | low | ok_reference | none |
| [`starhaven:odyssey_arrow_sign`](#starhaven:odyssey_arrow_sign) | Odyssey Arrow Sign | ship_interior | low | ok_reference | none |
| [`starhaven:odyssey_conduit`](#starhaven:odyssey_conduit) | Odyssey Conduit | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:odyssey_hangar_field`](#starhaven:odyssey_hangar_field) | Hangar Field | ship_interior | low | needs_improvement | java_block_model |
| [`starhaven:survey_beacon`](#starhaven:survey_beacon) | Survey Beacon | other | medium | needs_improvement | java_block_model |
| [`starhaven:broken_machinery`](#starhaven:broken_machinery) | Broken Machinery | other | medium | needs_new | java_block_model |
| [`starhaven:dead_console`](#starhaven:dead_console) | Dead Console | other | medium | needs_new | java_block_model |
| [`starhaven:leaking_reactor_core`](#starhaven:leaking_reactor_core) | Leaking Reactor Core | other | medium | needs_new | java_block_model |
| [`starhaven:cryo_pod`](#starhaven:cryo_pod) | Cryo Pod | other | medium | needs_new | java_block_model |
| [`starhaven:ship_log`](#starhaven:ship_log) | Ship's Log Terminal | other | medium | needs_new | java_block_model |
| [`starhaven:emergency_light`](#starhaven:emergency_light) | Emergency Light | other | low | needs_improvement | java_block_model |
| [`starhaven:hull_breach`](#starhaven:hull_breach) | Hull Breach | other | low | needs_improvement | java_block_model |
| [`starhaven:arc_conduit`](#starhaven:arc_conduit) | Arcing Conduit | other | low | needs_improvement | java_block_model |
| [`starhaven:gravity_eddy`](#starhaven:gravity_eddy) | Gravity Eddy | other | low | needs_improvement | java_block_model |
| [`starhaven:plasma_lattice`](#starhaven:plasma_lattice) | Plasma Lattice | other | low | needs_improvement | java_block_model |
| [`starhaven:signal_source`](#starhaven:signal_source) | Signal Source | other | low | needs_improvement | java_block_model |
| [`starhaven:strange_object`](#starhaven:strange_object) | Strange Object | other | low | needs_improvement | java_block_model |
| [`starhaven:tidal_buoy`](#starhaven:tidal_buoy) | Tidal Warning Buoy | other | low | needs_new | java_block_model |
| [`starhaven:gravity_well_core`](#starhaven:gravity_well_core) | Gravity Well Core | other | low | needs_improvement | java_block_model |

## Scientific equipment

Research and observation instruments. Most are still Stage 2-6 textured cubes (`minecraft:block/orientable` with a front/front_on texture swap). They are the machines players walk up to for progression, so they get the 7B treatment (STAGE7_ART_DIRECTION): one hero part, real geometry, lit only when really working.

<a id="starhaven:research_station"></a>

### starhaven:research_station

| Field | Specification |
|---|---|
| Display name / id | Research Station - `starhaven:research_station` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Analyses one found sample (probe data core, anorthosite, rover drive unit...) in 10 s at 15 E/t, consumes it and unlocks its research for the user; with a Science Desk, Lab Bench or Telescope in the same sealed room it makes a Laboratory (research 1.5x, 2x in orbit). The Odyssey lab has one at its LAB anchor. |
| Block states | facing (north/east/south/west, front = towards the player who placed it), lit (true while analysing). Block light: 9 when lit, 3 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/research_station.json`, `assets/starhaven/models/block/research_station_on.json` |
| Current textures | `assets/starhaven/textures/block/research_station_front.png` 16x16, `assets/starhaven/textures/block/research_station_side.png` 16x16, `assets/starhaven/textures/block/research_station_top.png` 16x16, `assets/starhaven/textures/block/research_station_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/research_station/body.json`<br>`assets/starhaven/models/block/machine/research_station/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/research_station/ber_{scan_beam}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/research_station_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/research_station_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/research_station.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/research_station.json -> parent starhaven:block/machine/research_station/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; appliance on a 1 px inset plinth; nothing above y 16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today (MachineBlock: no MachineShapeData entry) |
| Selection shape | same as collision; after remodelling Claude derives coarse boxes from the `collide` group |
| Visible components | bench/desk body with a recessed knee space or cabinet; hero: microscope/analyser arm over a sample stage; sample tray with a slot (where the sample goes in); angled screen (front) showing the analysis; small status lamp (amber working / green done); power gland at the back |
| Inputs / outputs | input: one sample item (menu slot; hoppers can insert); power: 15 E/t from the grid it touches (any side, through cables, habitat floors or conducting panels); output: none (research is unlocked; the sample is consumed) |
| Transparent parts | optional glass hood over the sample stage (tint 8 / `_glass` group) |
| Emissive parts | screen, sample-stage light and status lamp in `state_lit` only; dim *_off versions in `state_unlit` |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/research_station/research_station.bbmodel`, `incoming/research_station/research_station.json`, `incoming/research_station/research_station_0.png`, `incoming/research_station/research_station_preview.png`, `incoming/research_station/research_station_screen_lit.png (animated strip)` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/MachineBlock.java`, `com/starhaven/machine/ResearchStationBlockEntity.java`, `com/starhaven/odyssey/OdysseyFitout.java (LAB anchor)` |
| Technical limitations | Only LIT is synced to the world; analysis progress (0-200 ticks) exists only in the open menu, so no progress bar on the model unless Claude adds a block state; Must stay inside one block: it is placed by the Odyssey fit-out in an already-built lab |
| Recommended visual direction | A lab instrument, not a cabinet: narrow analyser column with an articulated arm over a sample stage on a white bench, an angled cyan-screened display on the front edge, graphite plinth. Reads as "microscope desk" at 8 blocks. Pairs visually with the Science Desk (same white bench language). |
| Animation | processing - see [analysing (lit), scan sweep, screen readout](ANIMATIONS_MACHINES_B.md#starhaven:research_station) |

<a id="starhaven:survey_scanner"></a>

### starhaven:survey_scanner

| Field | Specification |
|---|---|
| Display name / id | Orbital Survey Scanner - `starhaven:survey_scanner` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Built on a station in orbit, maps the world below one abandoned site per minute (60 E/t, 1200 ticks a find, at most 24 finds, +-24 block accuracy); finds become PDA map markers. |
| Block states | facing, lit (true while scanning). Block light: 8 when lit, 2 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/survey_scanner.json`, `assets/starhaven/models/block/survey_scanner_on.json` |
| Current textures | `assets/starhaven/textures/block/survey_scanner_front.png` 16x16, `assets/starhaven/textures/block/survey_scanner_side.png` 16x16, `assets/starhaven/textures/block/survey_scanner_top.png` 16x16, `assets/starhaven/textures/block/survey_scanner_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/survey_scanner/body.json`<br>`assets/starhaven/models/block/machine/survey_scanner/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/survey_scanner/ber_{head}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/survey_scanner_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/survey_scanner.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/survey_scanner.json -> parent starhaven:block/machine/survey_scanner/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; tripod base, head may reach y 16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | as collision; target: union of base + head boxes |
| Visible components | hero: sensor head (lens cluster + small dish) on a yaw bearing; tripod or three-leg mount on a graphite foot ring; cable loom down one leg to a small junction box; status lamp on the junction box |
| Inputs / outputs | power: 60 E/t from the grid; input/output: none (results go to the PDA map) |
| Transparent parts | sensor lens (tint 8) |
| Emissive parts | lens glow and status lamp when lit (state_lit); dish feed tip |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/survey_scanner/survey_scanner.bbmodel`, `incoming/survey_scanner/survey_scanner.json`, `incoming/survey_scanner/survey_scanner_0.png`, `incoming/survey_scanner/survey_scanner_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/industry/SurveyScanner.java (ProcessMachine)`, `com/starhaven/block/MachineBlock.java` |
| Technical limitations | Head rotation needs a small BER (none exists for this block today); Only `lit` is synced; finds count and progress are menu-only |
| Recommended visual direction | Slim tripod instrument with a downward-looking sensor head (it surveys the planet below): white head shell, dark lens ring, small dish on the side, orange tag on the junction box. Lots of negative space between legs. |
| Animation | processing - see [head scan, lens lit](ANIMATIONS_MACHINES_B.md#starhaven:survey_scanner) |

<a id="starhaven:deep_space_observatory"></a>

### starhaven:deep_space_observatory

| Field | Specification |
|---|---|
| Display name / id | Deep-Space Observatory - `starhaven:deep_space_observatory` (block_multiblock) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | A large telescope with a cooled detector, built in orbit or on an airless world under open sky; surveys a chosen target at 120 E/t (once per target a calibration sample), charting new stars for the galaxy map. |
| Block states | facing, lit (true while a survey runs or once the chosen target is charted). Block light: 9 when lit, 2 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/deep_space_observatory.json`, `assets/starhaven/models/block/deep_space_observatory_on.json` |
| Current textures | `assets/starhaven/textures/block/deep_space_observatory_front.png` 16x16, `assets/starhaven/textures/block/deep_space_observatory_side.png` 16x16, `assets/starhaven/textures/block/deep_space_observatory_top.png` 16x16, `assets/starhaven/textures/block/deep_space_observatory_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/deep_space_observatory/body.json`<br>`assets/starhaven/models/block/machine/deep_space_observatory/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/deep_space_observatory/ber_{shutter_left,shutter_right}.json (moving parts for a BER)`<br>`assets/starhaven/models/block/machine/deep_space_observatory/ber_{tube}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/deep_space_observatory_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/deep_space_observatory.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/deep_space_observatory.json -> parent starhaven:block/machine/deep_space_observatory/item` |
| Dimensions | 1x2x1 block(s) (W x H x D) = 16x32x16 model px; recommended 1x2x1: base housing in the controller cell, tube + mount in the cell above (model elements y 0..32; Claude adds the part block, see the Wind Turbine pattern). A compact 1-block form must also be delivered (whole model at 1/2 scale) for worlds where the cell above is occupied |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | as collision; target: base box + tube box per cell |
| Visible components | base housing with dome shutters (two curved leaves) on top of the lower cell; hero: telescope tube on an equatorial (fork) mount, objective end pointing up/forward; detector cooler box with frost-white fins at the tube back; service panel with a small screen on the front of the base; aviation-red lamp |
| Inputs / outputs | input: calibration sample (menu); power: 120 E/t; needs open sky above (game check, not a port) |
| Transparent parts | objective glass (tint 8) |
| Emissive parts | base screen + status lamp when lit; aviation red lamp always on (tint 9 on both states) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/deep_space_observatory/deep_space_observatory.bbmodel`, `incoming/deep_space_observatory/deep_space_observatory.json`, `incoming/deep_space_observatory/deep_space_observatory_0.png`, `incoming/deep_space_observatory/deep_space_observatory_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_galaxy.py`; code `com/starhaven/galaxy/GalaxyContent.java`, `com/starhaven/galaxy/DeepSpaceObservatory.java` |
| Technical limitations | Becoming 2 tall changes placement: Claude must add a MachineForm and make the sky check ignore its own part block; lit means "working OR charted" - the model cannot tell them apart without a new state |
| Recommended visual direction | A real observatory in miniature: white rounded base housing, dark shutter seams, a long white tube with a graphite dew shield and a gold-foil detector pack. Silhouette = a tilted tube on a fork, unmistakable at 12 blocks. |
| Animation | processing - see [shutters open, tracking, panel lit](ANIMATIONS_MACHINES_B.md#starhaven:deep_space_observatory) |

<a id="starhaven:deep_space_relay"></a>

### starhaven:deep_space_relay

| Field | Specification |
|---|---|
| Display name / id | Deep-Space Relay - `starhaven:deep_space_relay` (block_multiblock) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Capstone 1: on a station in Saturn orbit it spends 10 minutes of steady power (150 E/t) aligning a high-gain link with Earth; once aligned the relay is online for good (a world fact the Interstellar Navigation Array needs). |
| Block states | facing, lit (true while aligning or once online). Block light: 10 when lit, 2 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/deep_space_relay.json`, `assets/starhaven/models/block/deep_space_relay_on.json` |
| Current textures | `assets/starhaven/textures/block/deep_space_relay_front.png` 16x16, `assets/starhaven/textures/block/deep_space_relay_side.png` 16x16, `assets/starhaven/textures/block/deep_space_relay_top.png` 16x16, `assets/starhaven/textures/block/deep_space_relay_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/deep_space_relay/body.json`<br>`assets/starhaven/models/block/machine/deep_space_relay/ber_{dish,feed}.json (moving parts for a BER)`<br>`assets/starhaven/models/block/machine/deep_space_relay/ber_{dish,feed}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/deep_space_relay_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/deep_space_relay.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/deep_space_relay.json -> parent starhaven:block/machine/deep_space_relay/item` |
| Dimensions | 1x2x1 block(s) (W x H x D) = 16x32x16 model px; recommended 1x2x1: turntable pedestal (lower cell) + dish (upper cell). Dish diameter <= 28 px, centred; it may overhang the column by up to 6 px visually (collision stays inside the cells) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: pedestal box + dish box (clipped to the cells) |
| Visible components | hero: large parabolic dish (white, segmented ribs on the back) with a tripod feed horn; turntable bearing ring with a graphite gear rim; pedestal with cable entry and a small status screen on the front; counterweight block behind the dish |
| Inputs / outputs | power: 150 E/t; no items |
| Transparent parts | none |
| Emissive parts | feed-horn tip (cyan) and pedestal screen when lit; aviation red on the dish rim, always |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/deep_space_relay/deep_space_relay.bbmodel`, `incoming/deep_space_relay/deep_space_relay.json`, `incoming/deep_space_relay/deep_space_relay_0.png`, `incoming/deep_space_relay/deep_space_relay_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/capstone/DeepSpaceRelay.java`, `com/starhaven/block/MachineBlock.java` |
| Technical limitations | "Aligning" and "online" share lit=true: to stop the dish turning once online Claude must add a state (proposed `mode`: 0 idle, 1 aligning, 2 online) - spec below assumes it; Dish overhang is visual only |
| Recommended visual direction | The capstone should look important: a big clean white dish on a heavy graphite turntable, thin struts to the feed horn, cyan feed glow. One hero part, everything else quiet. |
| Animation | processing, level - see [aligning sweep, locked on, link pulse](ANIMATIONS_MACHINES_B.md#starhaven:deep_space_relay) |

<a id="starhaven:interstellar_nav_array"></a>

### starhaven:interstellar_nav_array

| Field | Specification |
|---|---|
| Display name / id | Interstellar Navigation Array - `starhaven:interstellar_nav_array` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Capstone 2: on a station in any orbit, once the relay is online, charts the 40-light-year route to Halcyon (20 minutes at 200 E/t); everyone near learns the route. |
| Block states | facing, lit (true while charting or once charted). Block light: 10 when lit, 2 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/interstellar_nav_array.json`, `assets/starhaven/models/block/interstellar_nav_array_on.json` |
| Current textures | `assets/starhaven/textures/block/interstellar_nav_array_front.png` 16x16, `assets/starhaven/textures/block/interstellar_nav_array_side.png` 16x16, `assets/starhaven/textures/block/interstellar_nav_array_top.png` 16x16, `assets/starhaven/textures/block/interstellar_nav_array_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/interstellar_nav_array/body.json`<br>`assets/starhaven/models/block/machine/interstellar_nav_array/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/interstellar_nav_array/ber_{sphere}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/interstellar_nav_array_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/interstellar_nav_array.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/interstellar_nav_array.json -> parent starhaven:block/machine/interstellar_nav_array/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; spikes may rise to y 16; nothing outside the cell |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: base box + sphere box |
| Visible components | hero: star-map sphere (translucent shell with emissive star points inside) at the centre; ring of 6-8 antenna spikes around it on a circular base; base ring with a front status screen; cable glands |
| Inputs / outputs | power: 200 E/t; no items |
| Transparent parts | sphere shell (tint 10 for the inner star points behind glass) |
| Emissive parts | star points and spike tips when lit; screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/interstellar_nav_array/interstellar_nav_array.bbmodel`, `incoming/interstellar_nav_array/interstellar_nav_array.json`, `incoming/interstellar_nav_array/interstellar_nav_array_0.png`, `incoming/interstellar_nav_array/interstellar_nav_array_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/capstone/InterstellarNavArray.java` |
| Technical limitations | Sphere rotation needs a BER; lit = charting OR charted (one look) |
| Recommended visual direction | A crown of thin white spikes around a glowing glass orb on a graphite ring - reads as "navigation" instantly. Violet/cyan star points; restrained base. |
| Animation | processing - see [star map turning, spike tips lit](ANIMATIONS_MACHINES_B.md#starhaven:interstellar_nav_array) |

<a id="starhaven:horizon_array"></a>

### starhaven:horizon_array

| Field | Specification |
|---|---|
| Display name / id | Horizon Array - `starhaven:horizon_array` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Erebus observation: a cooled detector stack that watches the black hole's photon ring; 2 Photonic Crystals and 200 E/t for 15 minutes make 1 Singularity Dataset. Works only at Erebus, under open space, outside the tidal zone. |
| Block states | facing, lit (true while working). Block light: 9 when lit, 0 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/horizon_array.json`, `assets/starhaven/models/block/horizon_array_on.json` |
| Current textures | `assets/starhaven/textures/block/horizon_array_front.png` 16x16, `assets/starhaven/textures/block/horizon_array_side.png` 16x16, `assets/starhaven/textures/block/horizon_array_top.png` 16x16, `assets/starhaven/textures/block/horizon_array_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/horizon_array/body.json`<br>`assets/starhaven/textures/block/machine/horizon_array_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/horizon_array_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/horizon_array.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/horizon_array.json -> parent starhaven:block/machine/horizon_array/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; boom up to y 16 (a 2-tall version would need a part block and a sky-check change) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: base + boom boxes |
| Visible components | hero: vertical boom of 3-4 stacked sensor pods pointing up; coolant pack (frosted tank with blue bands) at the base; crystal holder window showing the inserted Photonic Crystals; status screen |
| Inputs / outputs | input: Photonic Crystals (menu); output: Singularity Dataset (menu); power: 200 E/t |
| Transparent parts | crystal holder window (tint 8) |
| Emissive parts | pod sensor rings and screen when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/horizon_array/horizon_array.bbmodel`, `incoming/horizon_array/horizon_array.json`, `incoming/horizon_array/horizon_array_0.png`, `incoming/horizon_array/horizon_array_preview.png`, `incoming/horizon_array/horizon_array_pod_rings.png (animated strip)` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/HorizonArray.java`, `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Only lit is synced |
| Recommended visual direction | Tall thin detector boom on a squat coolant base: frost white + deep blue, amber Erebus-facing pods. Distinct from the relay (no dish). |
| Animation | processing - see [detector rings](ANIMATIONS_MACHINES_B.md#starhaven:horizon_array) |

<a id="starhaven:telescope"></a>

### starhaven:telescope

| Field | Specification |
|---|---|
| Display name / id | Telescope - `starhaven:telescope` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Furniture-sized telescope: right-click to observe (Observatory.observe); counts for a Laboratory and makes an Observation deck useful (observes through windows even under a roof). |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/telescope.json` |
| Current textures | `assets/starhaven/textures/block/telescope.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/telescope/body.json`<br>`assets/starhaven/textures/block/machine/telescope_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/telescope.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/telescope.json -> parent starhaven:block/machine/telescope/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; model today spans x 5.5-10.5, y -0.3-13, z 1.5-15.25 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,0,1 to 15,16,15 (rotated per facing) |
| Selection shape | same |
| Visible components | tripod with spreader; tube tilted up towards the front (north); finder scope; eyepiece at the back |
| Inputs / outputs | right-click: observe |
| Transparent parts | objective lens |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/telescope/telescope.bbmodel`, `incoming/telescope/telescope.json`, `incoming/telescope/telescope_0.png`, `incoming/telescope/telescope_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (model: 9 elements, 7 rotated)`; code `com/starhaven/block/InteractiveBlocks.java (telescope, shape box 1,0,1-15,16,15)` |
| Technical limitations | Rotated elements must use 22.5 deg steps (Java block model) |
| Recommended visual direction | Keep the tripod idea; give it a proper white tube with graphite rings, a dew shield and a small orange focus knob. Must look at home beside a bunk and a desk in a furnished habitat. |
| Animation | static (no animation) |

<a id="starhaven:lab_bench"></a>

### starhaven:lab_bench

| Field | Specification |
|---|---|
| Display name / id | Lab Bench - `starhaven:lab_bench` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Laboratory furniture: with a Research Station in the same sealed room it makes a Laboratory. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/lab_bench.json` |
| Current textures | `assets/starhaven/textures/block/lab_bench_side.png` 16x16, `assets/starhaven/textures/block/lab_bench_top.png` 16x16, `assets/starhaven/textures/block/lab_bench_parts.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/lab_bench/body.json`<br>`assets/starhaven/textures/block/machine/lab_bench_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/lab_bench.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/lab_bench.json -> parent starhaven:block/machine/lab_bench/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | worktop at ~14 px with a raised back shelf; glassware rack (flasks, test tubes); sample drawers; small fume hood or lamp arm |
| Inputs / outputs | none (furniture) |
| Transparent parts | flasks and test tubes (tint 8) |
| Emissive parts | optional small lamp on the arm |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/lab_bench/lab_bench.bbmodel`, `incoming/lab_bench/lab_bench.json`, `incoming/lab_bench/lab_bench_0.png`, `incoming/lab_bench/lab_bench_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (14 elements)`; code `com/starhaven/block/FacingBlock.java (full-cube shape)` |
| Technical limitations | Collision is a full cube; a desk shape would need Claude to give it a shape |
| Recommended visual direction | White lab worktop on graphite legs, coloured fluids in glassware (teal, amber), drawers with steel pulls. Should read as "wet lab" next to the Research Station and the Science Desk (shared worktop height 14 px). |
| Animation | static (no animation) |

<a id="starhaven:data_terminal"></a>

### starhaven:data_terminal

| Field | Specification |
|---|---|
| Display name / id | Data Terminal (abandoned site) - `starhaven:data_terminal` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Abandoned console at a site (16 kinds: probe, rover, outpost, survey, mining, cargo, shelter, lab and one per Stage 4 destination); right-click once to recover its data. No item; unbreakable in survival. |
| Block states | facing, looted (false/true), kind (16 values, no visual difference today). Block light: 5 until looted, then 0. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/data_terminal.json`, `assets/starhaven/models/block/data_terminal_looted.json` |
| Current textures | `assets/starhaven/textures/block/data_terminal_body.png` 16x16, `assets/starhaven/textures/block/data_terminal_screen.png` 16x16, `assets/starhaven/textures/block/data_terminal_screen_off.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/data_terminal/body.json`<br>`assets/starhaven/models/block/machine/data_terminal/{looted,unlooted}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/data_terminal_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/data_terminal.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x14x16 model px; model z 2-15, y 0-14 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,14,16 |
| Selection shape | same |
| Visible components | weathered console body with dust/regolith on the lower edge; angled screen (amber text until looted, dark cracked after); data-core slot that is visibly empty after looting |
| Inputs / outputs | right-click: recover data (once) |
| Transparent parts | none |
| Emissive parts | screen while looted=false |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/data_terminal/data_terminal.bbmodel`, `incoming/data_terminal/data_terminal.json`, `incoming/data_terminal/data_terminal_0.png`, `incoming/data_terminal/data_terminal_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (5 elements)`; code `com/starhaven/block/InteractiveBlocks.java (DataTerminal, box 0,0,0-16,14,16)` |
| Technical limitations | kind has 16 values but one model; optional per-kind decals would need 16 variants (keep to one) |
| Recommended visual direction | Same family as the derelict Dead Console but sun-bleached instead of burnt: faded white, scuffed orange stripe, glowing amber screen inviting a click. |
| Animation | interaction - see [data recovered](ANIMATIONS_MACHINES_B.md#starhaven:data_terminal) |

<a id="starhaven:project_console"></a>

### starhaven:project_console

| Field | Specification |
|---|---|
| Display name / id | Project Console - `starhaven:project_console` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Stage 6I science projects (e.g. the Mercury project): deliveries go in, the project runs on power; opens a server-driven panel. |
| Block states | facing, lit (true while working or complete). Block light: 11 when lit, 3 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/project_console.json`, `assets/starhaven/models/block/project_console_on.json` |
| Current textures | `assets/starhaven/textures/block/project_console_front.png` 16x16, `assets/starhaven/textures/block/project_console_side.png` 16x16, `assets/starhaven/textures/block/project_console_top.png` 16x16, `assets/starhaven/textures/block/project_console_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/project_console/body.json`<br>`assets/starhaven/models/block/machine/project_console/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/project_console/{seg_1,seg_2,seg_3,seg_4,seg_5,seg_6,seg_7,seg_8}.json (one part per state value)`<br>`assets/starhaven/textures/block/machine/project_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/project_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/project_console.json -> parent starhaven:block/machine/project_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; desk console, screen may rise to y 16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: desk + screen boxes |
| Visible components | desk console body with an angled main screen; hero: progress-bar strip of 8 segment lamps along the top edge; delivery hatch (where project materials go); project placard |
| Inputs / outputs | input: project deliveries (panel); power from the grid |
| Transparent parts | none |
| Emissive parts | screen, progress segments (see limitation) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/project_console/project_console.bbmodel`, `incoming/project_console/project_console.json`, `incoming/project_console/project_console_0.png`, `incoming/project_console/project_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_infra.py`; code `com/starhaven/infra/InfraBlocks.java`, `com/starhaven/infra/ProjectConsole.java`, `com/starhaven/block/PanelMachineBlock.java` |
| Technical limitations | Project progress is not synced to the world: segments can only be all-on (lit) or all-off unless Claude adds a 0-8 progress state |
| Recommended visual direction | Console family (shared with Shipyard and Hub consoles): white desk, angled screen, graphite base, with its own top detail - a lit progress strip in amber that turns green when complete. |
| Animation | processing, level - see [working, progress segments](ANIMATIONS_MACHINES_B.md#starhaven:project_console) |

## Habitat components

The prefab-module hull family (Habitat Builder, Stage 1/3.5) already reads well and is listed only as a reference and where a piece genuinely needs work (port hatch, airlock door, elevator pad). The 7H hand-built set (panels, frame, window, hatch, controller) and the furniture are what players furnish homes with: they must look good together inside a furnished habitat.

Skipped (already fine, listed in one line): `habitat_floor`, `habitat_light`, `habitat_glass`, `habitat_hull_edge`, `habitat_rib`, `habitat_wall_panel`, `habitat_collar`, `habitat_hazard_frame`, `habitat_base`, `habitat_floor_trim`, `habitat_roof`, `habitat_ceiling_light`, `habitat_window`, `habitat_dome_glass`, `deck_plating` - prefab-module variants placed only by the Habitat Builder; they match `habitat_hull` (see its section and docs/art/habitat_preview.png).

<a id="starhaven:habitat_hull"></a>

### starhaven:habitat_hull

| Field | Specification |
|---|---|
| Display name / id | Habitat Hull (prefab module family) - `starhaven:habitat_hull` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | The Habitat Builder's module walls. Style reference for the whole prefab family (hull, floor, light, glass, edges, ribs, wall panels, collars, hazard frame, base, floor trim, roof, ceiling light, window, dome glass) which already reads well (docs/art/habitat_preview.png). |
| Block states | none (variants have facing/shape/trim/kind/part states chosen by ModuleLayout.style). Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/habitat_hull.json` |
| Current textures | `assets/starhaven/textures/block/habitat_hull.png` 16x16 |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; variants overhang to -3/+3 px (ribs, collars) but collide as full cubes |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) (every variant) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | white enamel panels, graphite ribs and edges, teal accent stripe, lit roof-edge strips |
| Inputs / outputs | conducts power |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json; generator `tools/art/generate_textures.py, tools/art/generate_habitat_hull.py`; code `com/starhaven/block/HabitatBlock.java`, `com/starhaven/block/HabitatStyleBlocks.java`, `com/starhaven/habitat/ModuleLayout.java` |
| Technical limitations | Placed and removed only by the Habitat Builder |
| Recommended visual direction | Keep. New habitat furniture and construction blocks must match these panels (white e3e8eb enamel, graphite ribs, teal accents). |
| Animation | static (no animation) |

<a id="starhaven:habitat_port"></a>

### starhaven:habitat_port

| Field | Specification |
|---|---|
| Display name / id | Habitat Port - `starhaven:habitat_port` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | The capped connection hatch on a module wall where another module can join; part 0-8 is its cell in the big 3x3 hatch (row*3+column seen from outside), part 9 (default) is the Stage 1 single-block hatch older worlds hold. |
| Block states | facing (outward), part 0-9. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/habitat_port_0.json`, `assets/starhaven/models/block/habitat_port_1.json`, `assets/starhaven/models/block/habitat_port_2.json`, `assets/starhaven/models/block/habitat_port_3.json`, `assets/starhaven/models/block/habitat_port_4.json`, `assets/starhaven/models/block/habitat_port_5.json` ... (+4 more of the same pattern) |
| Current textures | `assets/starhaven/textures/block/habitat_port_0.png` 16x16, `assets/starhaven/textures/block/habitat_collar_side.png` 16x16, `assets/starhaven/textures/block/habitat_port_1.png` 16x16, `assets/starhaven/textures/block/habitat_port_2.png` 16x16, `assets/starhaven/textures/block/habitat_port_3.png` 16x16, `assets/starhaven/textures/block/habitat_port_4.png` 16x16, `assets/starhaven/textures/block/habitat_port_5.png` 16x16, `assets/starhaven/textures/block/habitat_port_6.png` 16x16 ... (+3 more of the same pattern) |
| Required replacement paths | `assets/starhaven/models/block/habitat_port_{0..8}.json (the 3x3 hatch, one model per cell, sliced by Claude from your whole 48x48 model) and assets/starhaven/models/block/habitat_port.json (legacy part 9)`<br>`assets/starhaven/textures/block/habitat_port_*.png or one 64x64 page assets/starhaven/textures/block/machine/habitat_port_0.png` |
| Dimensions | 3x3x1 block(s) (W x H x D) = 48x48x16 model px; 3x3 hatch made of 9 cells (each a full cube) + legacy 1x1 variant (part 9) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) per cell |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) per cell |
| Visible components | round pressure hatch spanning the 3x3: outer collar ring, door leaf with radial ribs, centre wheel lock; legacy part 9: the same hatch at 1x1 scale |
| Inputs / outputs | joins modules (Habitat Builder) |
| Transparent parts | none |
| Emissive parts | optional small green "sealed" lamp at the top cell (part 1) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/habitat_port/habitat_port.bbmodel`, `incoming/habitat_port/habitat_port.json`, `incoming/habitat_port/habitat_port_0.png`, `incoming/habitat_port/habitat_port_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_habitat_hull.py`; code `com/starhaven/block/HabitatStyleBlocks.java (Port)` |
| Technical limitations | Must stay 9 full-cube cells (airtight wall); depth relief max 2 px outward (z -2..0 seen from outside) like the collars; Model is sliced per cell: deliver the whole 48x48 face and Claude slices it |
| Recommended visual direction | Per STAGE7_MACHINE_MODELS: "round hatch ring with a wheel lock". Graphite ring with bolt heads, white leaf, orange wheel spokes, teal tag. Today it reads as a flat painted disc. |
| Animation | static (no animation) |

<a id="starhaven:airlock_door"></a>

### starhaven:airlock_door

| Field | Specification |
|---|---|
| Display name / id | Airlock Door (prefab module) - `starhaven:airlock_door` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | The two-block door of the prefab airlock module (Habitat Builder); opens by hand like a door. |
| Block states | facing, half (lower/upper), hinge (left/right), open, powered (vanilla DoorBlock). Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/airlock_door_bottom_left.json`, `assets/starhaven/models/block/airlock_door_bottom_left_open.json`, `assets/starhaven/models/block/airlock_door_bottom_right.json`, `assets/starhaven/models/block/airlock_door_bottom_right_open.json`, `assets/starhaven/models/block/airlock_door_top_left.json`, `assets/starhaven/models/block/airlock_door_top_left_open.json` ... (+2 more of the same pattern) |
| Current textures | `assets/starhaven/textures/block/airlock_door_bottom.png` 16x16, `assets/starhaven/textures/block/airlock_door_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/airlock_door_{bottom,top}_{left,right}[_open].json (8 custom door models replacing the minecraft:block/door_* parents)`<br>`assets/starhaven/textures/block/machine/airlock_door_0.png`<br>`assets/starhaven/models/item/airlock_door.json (keep the flat icon or a 3D model)` |
| Dimensions | 1x2x1 block(s) (W x H x D) = 16x32x3 model px; vanilla door: a 3 px slab, 2 blocks tall |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | vanilla door: 3 px slab on the closed side; on the hinge side when open |
| Selection shape | same |
| Visible components | pressure door leaf with a narrow window; yellow-black hazard edge; handle/lever; seal gasket rim |
| Inputs / outputs | right-click / redstone: open |
| Transparent parts | window strip |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/airlock_door/airlock_door.bbmodel`, `incoming/airlock_door/airlock_door.json`, `incoming/airlock_door/airlock_door_0.png`, `incoming/airlock_door/airlock_door_preview.png` |
| Rendering today | baked_json (cutout), vanilla door parent models; generator `tools/art/generate_textures.py`; code `com/starhaven/block/AirlockDoorBlock.java (DoorBlock, BlockSetType starhaven_airlock)` |
| Technical limitations | Uses minecraft:block/door_* parents: only the two 16x16 textures can change unless Claude moves it to custom models; an animated slide would need a BER (vanilla doors swap models instantly) |
| Recommended visual direction | Shares the Airlock Hatch's look (below) so prefab and hand-built airlocks match. |
| Animation | interaction - see [open/close](ANIMATIONS_MACHINES_B.md#starhaven:airlock_door) |

<a id="starhaven:habitat_elevator"></a>

### starhaven:habitat_elevator

| Field | Specification |
|---|---|
| Display name / id | Elevator Pad - `starhaven:habitat_elevator` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Jump on it to ride up to the next pad in the column, sneak to ride down (Stage 5). |
| Block states | none. Block light: 6 constant. Item: yes |
| Current models | `assets/starhaven/models/block/habitat_elevator.json` |
| Current textures | `assets/starhaven/textures/block/habitat_elevator_top.png` 16x16, `assets/starhaven/textures/block/habitat_elevator_side.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/habitat_elevator_top.png, assets/starhaven/textures/block/habitat_elevator_side.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; stays a full block: it is a floor you stand on |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | top: lift platform plate with a glowing ring and up/down chevrons; sides: guide-rail housing with hazard stripe at the top edge |
| Inputs / outputs | jump: up, sneak: down |
| Transparent parts | none |
| Emissive parts | top ring and chevrons (always: light 6) |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/habitat_elevator/habitat_elevator_top.png`, `incoming/habitat_elevator/habitat_elevator_side.png`, `incoming/habitat_elevator/habitat_elevator_anim.png (vertical frame strip, 16 px wide) + frame timing note` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (plain Block)` |
| Technical limitations | Must remain a full cube (standing surface) |
| Recommended visual direction | A clear "lift pad": white plate, cyan ring light, two chevrons. Matches habitat floors. |
| Animation | continuous - see [ring chase](ANIMATIONS_MACHINES_B.md#starhaven:habitat_elevator) |

<a id="starhaven:hull_panel"></a>

### starhaven:hull_panel

| Field | Specification |
|---|---|
| Display name / id | Hull Panel - `starhaven:hull_panel` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Airtight white wall panel for hand-built rooms (7H); carries power and oxygen. The block players build whole bases from, so it is seen constantly. |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/hull_panel.json` |
| Current textures | `assets/starhaven/textures/block/hull_panel.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/hull_panel.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | white panel with seam lines and corner fasteners; teal accent band (as today) |
| Inputs / outputs | conducts power and oxygen |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/hull_panel/hull_panel.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java` |
| Technical limitations | Must stay an opaque full cube (airtight, tiles in large walls) |
| Recommended visual direction | Tile-friendly: seams on the edges so walls read as panels, not a grid of identical stickers; deliver 2-3 variants (plain, stripe, vent) Claude can wire as random/blockstate variants only if asked. |
| Animation | static (no animation) |

<a id="starhaven:floor_panel"></a>

### starhaven:floor_panel

| Field | Specification |
|---|---|
| Display name / id | Floor Panel - `starhaven:floor_panel` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Airtight grey deck plating for hand-built rooms; carries power and oxygen. |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/floor_panel.json` |
| Current textures | `assets/starhaven/textures/block/floor_panel.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/floor_panel.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | tread-plate top; plain sides |
| Inputs / outputs | conducts power and oxygen |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/floor_panel/floor_panel.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java` |
| Technical limitations | Opaque full cube |
| Recommended visual direction | Calmer tread pattern than today (less dotted noise); separate side texture so floors seen edge-on look like decking. |
| Animation | static (no animation) |

<a id="starhaven:ceiling_panel"></a>

### starhaven:ceiling_panel

| Field | Specification |
|---|---|
| Display name / id | Ceiling Panel - `starhaven:ceiling_panel` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Airtight ceiling light for hand-built rooms; empty-hand right-click switches it (lit when placed). |
| Block states | lit (true/false). Block light: 15 when lit, 0 when off. Item: yes |
| Current models | `assets/starhaven/models/block/ceiling_panel.json`, `assets/starhaven/models/block/ceiling_panel_off.json` |
| Current textures | `assets/starhaven/textures/block/ceiling_panel_on.png` 16x16, `assets/starhaven/textures/block/hull_panel.png` 16x16, `assets/starhaven/textures/block/ceiling_panel_off.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/ceiling_panel_on.png, assets/starhaven/textures/block/hull_panel.png, assets/starhaven/textures/block/ceiling_panel_off.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; light face = bottom (the side that faces down into the room) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | recessed light panel in a white frame on the bottom face; hull panel on the other faces |
| Inputs / outputs | right-click: switch |
| Transparent parts | none |
| Emissive parts | light panel when lit (tint 9 / `_emissive`) |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/ceiling_panel/ceiling_panel_on.png`, `incoming/ceiling_panel/hull_panel.png`, `incoming/ceiling_panel/ceiling_panel_off.png` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/CeilingPanelBlock.java` |
| Technical limitations | Full cube; the recess can only be faked in texture unless Claude adds a shaped model with full collision |
| Recommended visual direction | Warm-white diffuser with a thin graphite frame, matching habitat_ceiling_light; off state reads as frosted grey. |
| Animation | interaction - see [switched](ANIMATIONS_MACHINES_B.md#starhaven:ceiling_panel) |

<a id="starhaven:structural_frame"></a>

### starhaven:structural_frame

| Field | Specification |
|---|---|
| Display name / id | Structural Frame - `starhaven:structural_frame` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Airtight beam/pillar (any axis) for corners, supports and roof edges of hand-built hulls. |
| Block states | axis (x/y/z). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/structural_frame.json`, `assets/starhaven/models/block/structural_frame_horizontal.json` |
| Current textures | `assets/starhaven/textures/block/structural_frame_end.png` 16x16, `assets/starhaven/textures/block/structural_frame.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/structural_frame_end.png, assets/starhaven/textures/block/structural_frame.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | `axis` x/y/z like a log: model it along Y; the game rotates it for X and Z. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | I-beam side with teal tag; end cap |
| Inputs / outputs | conducts power and oxygen |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/structural_frame/structural_frame_end.png`, `incoming/structural_frame/structural_frame.png` |
| Rendering today | baked_json (cube_column); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java (Pillar)` |
| Technical limitations | Full cube (airtight) |
| Recommended visual direction | Graphite I-beam with white flanges and bolt rows; ends show the beam section. |
| Animation | static (no animation) |

<a id="starhaven:pressure_window"></a>

### starhaven:pressure_window

| Field | Specification |
|---|---|
| Display name / id | Pressure Window - `starhaven:pressure_window` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Airtight framed glass; neighbours in the same plane join into one pane with the frame round the outside. |
| Block states | axis (x/y/z = pane normal), north/south/east/west/up/down (frame on that in-plane side). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/pressure_window_pane_x.json`, `assets/starhaven/models/block/pressure_window_frame_x_up.json`, `assets/starhaven/models/block/pressure_window_frame_x_down.json`, `assets/starhaven/models/block/pressure_window_frame_x_north.json`, `assets/starhaven/models/block/pressure_window_frame_x_south.json`, `assets/starhaven/models/block/pressure_window_pane_y.json` ... (+9 more of the same pattern) |
| Current textures | `assets/starhaven/textures/block/pressure_window_pane.png` 16x16, `assets/starhaven/textures/block/pressure_window_frame.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/pressure_window_pane.png, assets/starhaven/textures/block/pressure_window_frame.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; pane 2 px thick in the middle (7-9); frame pieces 3 px wide on flagged sides |
| Orientation | `axis` x/y/z like a log: model it along Y; the game rotates it for X and Z. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) (block shape) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | pane; frame strip per side (15 multipart models) |
| Inputs / outputs | none |
| Transparent parts | pane (translucent layer) |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/pressure_window/pressure_window_pane.png`, `incoming/pressure_window/pressure_window_frame.png` |
| Rendering today | baked_json multipart (translucent layer); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/PressureWindowBlock.java` |
| Technical limitations | Connection logic is in code; keep the 15 part models and their bounds |
| Recommended visual direction | Slightly blue-tinted pane with one gloss streak; graphite frame with a white inner lip. |
| Animation | static (no animation) |

<a id="starhaven:airlock_hatch"></a>

### starhaven:airlock_hatch

| Field | Specification |
|---|---|
| Display name / id | Airlock Hatch - `starhaven:airlock_hatch` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Two-block pressure door for hand-built rooms; airtight while closed; two hatches with a chamber between make an airlock. Opens by hand or redstone. |
| Block states | facing, half, hinge, open, powered (vanilla DoorBlock). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/airlock_hatch_bottom_left.json`, `assets/starhaven/models/block/airlock_hatch_bottom_left_open.json`, `assets/starhaven/models/block/airlock_hatch_bottom_right.json`, `assets/starhaven/models/block/airlock_hatch_bottom_right_open.json`, `assets/starhaven/models/block/airlock_hatch_top_left.json`, `assets/starhaven/models/block/airlock_hatch_top_left_open.json` ... (+2 more of the same pattern) |
| Current textures | `assets/starhaven/textures/block/airlock_hatch_bottom.png` 16x16, `assets/starhaven/textures/block/airlock_hatch_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/airlock_hatch_{bottom,top}_{left,right}[_open].json (8 custom door models replacing the minecraft:block/door_* parents)`<br>`assets/starhaven/textures/block/machine/airlock_hatch_0.png`<br>`assets/starhaven/models/item/airlock_hatch.json (keep the flat icon or a 3D model)` |
| Dimensions | 1x2x1 block(s) (W x H x D) = 16x32x3 model px; today a 3 px door slab; recommended: keep the 3 px leaf for collision but model a frame lip of 1 px on the leaf |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | vanilla door slab (3 px) |
| Selection shape | same |
| Visible components | hero: thick pressure leaf with a small round window and a wheel/lever lock; hazard stripe band at the bottom; status lamp strip (green closed/sealed, amber open) - optional; gasket rim |
| Inputs / outputs | right-click / redstone: open |
| Transparent parts | round window (tint 8) |
| Emissive parts | optional status lamp (needs `open` only: green when closed, amber when open) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/airlock_hatch/airlock_hatch.bbmodel`, `incoming/airlock_hatch/airlock_hatch.json`, `incoming/airlock_hatch/airlock_hatch_0.png`, `incoming/airlock_hatch/airlock_hatch_preview.png` |
| Rendering today | baked_json (cutout), vanilla door parents; item is a flat icon; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/AirlockHatchBlock.java (DoorBlock)` |
| Technical limitations | Vanilla door parents allow textures only; custom per-half models (8 today) are needed for real depth; A sliding animation needs a BER and is optional (vanilla swaps instantly) |
| Recommended visual direction | Looks like a real airlock door: white leaf, graphite frame lip, orange lock wheel, yellow-black kick band, round porthole. Same family as airlock_door and the hazard frame of prefab airlocks. |
| Animation | interaction - see [open/close, seal lamp](ANIMATIONS_MACHINES_B.md#starhaven:airlock_hatch) |

<a id="starhaven:atmosphere_controller"></a>

### starhaven:atmosphere_controller

| Field | Specification |
|---|---|
| Display name / id | Atmosphere Controller - `starhaven:atmosphere_controller` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Set into a wall of a room you built, screen facing in: checks every 2 s that the room is closed and turns it into a habitat; right-click opens the Habitat Overview (air, size, purposes, protections, Show leak). |
| Block states | facing (screen side = into the room), lit (true when the room is SEALED). Block light: 5 when lit, 0 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/machine/atmosphere_controller/body.json`, `assets/starhaven/models/block/machine/atmosphere_controller/lit.json`, `assets/starhaven/models/block/machine/atmosphere_controller/unlit.json` |
| Current textures | `assets/starhaven/textures/block/machine/atmosphere_controller_0.png` 64x64 |
| Required replacement paths | `assets/starhaven/models/block/machine/atmosphere_controller/body.json`<br>`assets/starhaven/models/block/machine/atmosphere_controller/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/atmosphere_controller_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/atmosphere_controller_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/atmosphere_controller.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/atmosphere_controller.json -> parent starhaven:block/machine/atmosphere_controller/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; sits IN the wall: the back and sides are flush wall faces |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) (HabitatShapeData) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front: recessed control panel with the room screen (3-13 x 7-13 px today), a dial and buttons; vent grille below the screen; O2 blue pipe stub and power gland visible on the panel; back/sides: hull panel |
| Inputs / outputs | front faces the room; power/oxygen via the wall it sits in |
| Transparent parts | none |
| Emissive parts | screen green "SEALED" when lit; amber/red text when not sealed (unlit state uses a dim screen) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/atmosphere_controller/atmosphere_controller.bbmodel`, `incoming/atmosphere_controller/atmosphere_controller.json`, `incoming/atmosphere_controller/atmosphere_controller_0.png`, `incoming/atmosphere_controller/atmosphere_controller_preview.png`, `incoming/atmosphere_controller/atmosphere_controller_vent.png (animated strip)` |
| Rendering today | baked_json multipart (body + lit/unlit), MachineRenderModel hints; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/AtmosphereControllerBlock.java`, `com/starhaven/construction/AtmosphereControllerBlockEntity.java` |
| Technical limitations | Must stay a full opaque-looking cube (it is part of an airtight wall); Only sealed/not-sealed is synced; "open" vs "no room" cannot be shown separately |
| Recommended visual direction | Less "box with a panel": a wall-inset life-support panel - recessed 2 px bay with the screen, a round air gauge, a vent grille and a teal label, framed by hull panel seams so it blends with Hull Panel walls. |
| Animation | level, continuous - see [sealed, vent flutter](ANIMATIONS_MACHINES_B.md#starhaven:atmosphere_controller) |

<a id="starhaven:storage_cabinet"></a>

### starhaven:storage_cabinet

| Field | Specification |
|---|---|
| Display name / id | Storage Cabinet - `starhaven:storage_cabinet` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | 18-slot container with a steel worktop; counts as storage for Living quarters and Workshops. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/machine/storage_cabinet/body.json` |
| Current textures | `assets/starhaven/textures/block/machine/storage_cabinet_0.png` 64x64 |
| Required replacement paths | `assets/starhaven/models/block/machine/storage_cabinet/body.json`<br>`assets/starhaven/textures/block/machine/storage_cabinet_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/storage_cabinet.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/storage_cabinet.json -> parent starhaven:block/machine/storage_cabinet/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; body z 1-16 (front recessed 1 px under a full worktop) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,1 to 16,14,16 + worktop 0,14,0 to 16,16,16 |
| Selection shape | same |
| Visible components | steel worktop overhanging the front by 1 px; four drawer fronts with pulls; kick plinth |
| Inputs / outputs | right-click: 18-slot inventory |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/storage_cabinet/storage_cabinet.bbmodel`, `incoming/storage_cabinet/storage_cabinet.json`, `incoming/storage_cabinet/storage_cabinet_0.png`, `incoming/storage_cabinet/storage_cabinet_preview.png` |
| Rendering today | baked_json multipart; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/CabinetBlock.java`, `com/starhaven/construction/ConstructionBlocks.java` |
| Technical limitations | Keep the two-box shape |
| Recommended visual direction | Already close; add depth to the drawer fronts (0.5-1 px), a teal label slot per drawer, rubber feet. Must line up with the Lab Bench and Science Desk worktops in a row. |
| Animation | static (no animation) |

<a id="starhaven:science_desk"></a>

### starhaven:science_desk

| Field | Specification |
|---|---|
| Display name / id | Science Desk - `starhaven:science_desk` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Console desk: opens the room screen for the room it stands in; with a Research Station makes a Laboratory. |
| Block states | facing. Block light: 4 constant. Item: yes |
| Current models | `assets/starhaven/models/block/machine/science_desk/body.json` |
| Current textures | `assets/starhaven/textures/block/machine/science_desk_0.png` 64x64 |
| Required replacement paths | `assets/starhaven/models/block/machine/science_desk/body.json`<br>`assets/starhaven/textures/block/machine/science_desk_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/science_desk_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/science_desk.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/science_desk.json -> parent starhaven:block/machine/science_desk/item` |
| Dimensions | 1x1.5x1 block(s) (W x H x D) = 16x24x16 model px; monitor rises to y 24 (above the block) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | desk top 0,12,0-16,15,16 + pedestal 1,0,9-15,12,15 + monitor 2,15,11-14,24,13 |
| Selection shape | same |
| Visible components | desk top; side pedestal; monitor with emissive screen; keyboard |
| Inputs / outputs | right-click: room screen |
| Transparent parts | screen glass |
| Emissive parts | screen (always on) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/science_desk/science_desk.bbmodel`, `incoming/science_desk/science_desk.json`, `incoming/science_desk/science_desk_0.png`, `incoming/science_desk/science_desk_preview.png`, `incoming/science_desk/science_desk_screen.png (animated strip)` |
| Rendering today | baked_json (cutout) + MachineRenderModel (tints 8, 9); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConstructionBlocks.java (UsableFacing)` |
| Technical limitations | Model > 16 px tall: the cell above should stay free (not enforced) |
| Recommended visual direction | Keep; legs a little thinner, screen with a bezel, a mug or sample tray for a lived-in look. |
| Animation | continuous - see [screen](ANIMATIONS_MACHINES_B.md#starhaven:science_desk) |

<a id="starhaven:display_case"></a>

### starhaven:display_case

| Field | Specification |
|---|---|
| Display name / id | Display Case - `starhaven:display_case` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | Lit glass case showing one item, turning slowly (use with an item / empty-handed to take it back). |
| Block states | none. Block light: 6 constant. Item: yes |
| Current models | `assets/starhaven/models/block/machine/display_case/body.json` |
| Current textures | `assets/starhaven/textures/block/machine/display_case_0.png` 64x64 |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; model x/z 0.5-15.5 |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 1,0,1 to 15,16,15 |
| Selection shape | same |
| Visible components | plinth with lamp; glass box; graphite top cap; item turning in the middle (BER) |
| Inputs / outputs | use with item: insert; empty hand: take |
| Transparent parts | glass walls (tint 8) |
| Emissive parts | plinth/top light (tint 9) |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json (translucent) + BER for the item; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/DisplayCaseBlock.java`, `com/starhaven/client/habitat/HabitatClient.java (CaseRenderer)` |
| Technical limitations | The item is drawn by the BER at (0.5, 0.55, 0.5), scale 0.55: keep that volume clear |
| Recommended visual direction | Keep; reference for glass and emissive treatment of furniture. |
| Animation | interaction, continuous - see [item turntable](ANIMATIONS_MACHINES_B.md#starhaven:display_case) |

<a id="starhaven:bunk"></a>

### starhaven:bunk

| Field | Specification |
|---|---|
| Display name / id | Bunk - `starhaven:bunk` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Rest (Furniture.rest); in Living quarters resting heals fully + 10 s Regeneration. The Odyssey berths use it. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/bunk.json` |
| Current textures | `assets/starhaven/textures/block/bunk_mattress.png` 16x16, `assets/starhaven/textures/block/bunk_frame.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/bunk/body.json`<br>`assets/starhaven/textures/block/machine/bunk_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/bunk.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/bunk.json -> parent starhaven:block/machine/bunk/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x9x16 model px; 1-block bed |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,9,16 |
| Selection shape | same |
| Visible components | mattress with blanket and pillow at the back (south); white frame with storage drawer; small reading lamp or shelf lip on the head end |
| Inputs / outputs | right-click: rest |
| Transparent parts | none |
| Emissive parts | optional reading lamp (tint 9, always dim) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/bunk/bunk.bbmodel`, `incoming/bunk/bunk.json`, `incoming/bunk/bunk_0.png`, `incoming/bunk/bunk_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (9 elements)`; code `com/starhaven/block/InteractiveBlocks.java (bunk, box 0,0,0-16,9,16)` |
| Technical limitations | Keep the 9 px top (players stand on it) |
| Recommended visual direction | Cosy but clean: navy blanket with a teal stripe, white frame, a folded blanket at the foot. Must look good in a quarters room beside a locker and a chair. |
| Animation | static (no animation) |

<a id="starhaven:chair"></a>

### starhaven:chair

| Field | Specification |
|---|---|
| Display name / id | Chair - `starhaven:chair` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Sit (seat entity at cushion height 0.5 block, facing the block's facing). Counts as a seat for quarters. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/chair.json` |
| Current textures | `assets/starhaven/textures/block/chair.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/chair/body.json`<br>`assets/starhaven/textures/block/machine/chair_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/chair.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/chair.json -> parent starhaven:block/machine/chair/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; model x/z 2-14 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | seat 2,0,2-14,8,14 + back 2,8,12-14,16,14 |
| Selection shape | same |
| Visible components | cushion top at exactly y 8 (seat height); backrest on the south side (z 12-14); swivel column on a star base or four legs |
| Inputs / outputs | right-click: sit |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/chair/chair.bbmodel`, `incoming/chair/chair.json`, `incoming/chair/chair_0.png`, `incoming/chair/chair_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (11 elements)`; code `com/starhaven/block/InteractiveBlocks.java (chair)`, `com/starhaven/furniture/Furniture.java (sit)` |
| Technical limitations | Cushion top must stay at 8 px (seat offset 0.5) |
| Recommended visual direction | Office/crew chair: navy cushion, white shell back, graphite swivel base. Should not look like a cube with a back. |
| Animation | static (no animation) |

<a id="starhaven:table"></a>

### starhaven:table

| Field | Specification |
|---|---|
| Display name / id | Table - `starhaven:table` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Furniture: a pedestal table. |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/table.json` |
| Current textures | `assets/starhaven/textures/block/table_top.png` 16x16, `assets/starhaven/textures/block/table.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/table/body.json`<br>`assets/starhaven/textures/block/machine/table_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/table.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/table.json -> parent starhaven:block/machine/table/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | top 0,13,0 to 16,16,16 + pedestal 5,0,5 to 11,13,11 |
| Selection shape | same |
| Visible components | white top with a teal edge band; graphite pedestal; foot plate |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/table/table.bbmodel`, `incoming/table/table.json`, `incoming/table/table_0.png`, `incoming/table/table_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (3 elements)`; code `com/starhaven/block/InteractiveBlocks.java (Table: top 0,13,0-16,16,16 + pedestal 5,0,5-11,13,11)` |
| Technical limitations | Not facing: must look right from all four sides; tiles side by side |
| Recommended visual direction | Slim top (2-3 px) with a lit edge line optional, flared foot. Tables placed in a row should read as one long table (edge band only on the outer rim is not possible without connections - keep it subtle). |
| Animation | static (no animation) |

<a id="starhaven:locker"></a>

### starhaven:locker

| Field | Specification |
|---|---|
| Display name / id | Locker - `starhaven:locker` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Personal storage container (counts as storage for quarters); claimable with an Odyssey berth. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/locker.json` |
| Current textures | `assets/starhaven/textures/block/locker_front.png` 16x16, `assets/starhaven/textures/block/locker_side.png` 16x16, `assets/starhaven/textures/block/locker_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/locker/body.json`<br>`assets/starhaven/textures/block/machine/locker_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/locker.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/locker.json -> parent starhaven:block/machine/locker/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | tall single door with vent slots and a handle; name card holder; top and base trim |
| Inputs / outputs | right-click: inventory |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/locker/locker.bbmodel`, `incoming/locker/locker.json`, `incoming/locker/locker_0.png`, `incoming/locker/locker_preview.png` |
| Rendering today | baked_json (orientable cube, cutout); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/LockerBlock.java` |
| Technical limitations | Full-cube shape (LockerBlock has no shape); keep the body to the full cell or Claude adds a shape |
| Recommended visual direction | A real crew locker: white door recessed 0.5 px into a graphite frame, vent louvres at top, orange name tag, steel handle. Not a painted cube. |
| Animation | static (no animation) |

<a id="starhaven:equipment_rack"></a>

### starhaven:equipment_rack

| Field | Specification |
|---|---|
| Display name / id | Equipment Rack - `starhaven:equipment_rack` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Storage for suits and gear (same container as the Locker). |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/equipment_rack.json` |
| Current textures | `assets/starhaven/textures/block/equipment_rack_front.png` 16x16, `assets/starhaven/textures/block/equipment_rack_side.png` 16x16, `assets/starhaven/textures/block/equipment_rack_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/equipment_rack/body.json`<br>`assets/starhaven/textures/block/machine/equipment_rack_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/equipment_rack.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/equipment_rack.json -> parent starhaven:block/machine/equipment_rack/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | open rack frame with hooks; hanging helmet/suit silhouettes or tool outlines; charging lamp |
| Inputs / outputs | right-click: inventory |
| Transparent parts | none |
| Emissive parts | charging lamp (optional) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/equipment_rack/equipment_rack.bbmodel`, `incoming/equipment_rack/equipment_rack.json`, `incoming/equipment_rack/equipment_rack_0.png`, `incoming/equipment_rack/equipment_rack_preview.png` |
| Rendering today | baked_json (orientable cube, cutout); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/block/LockerBlock.java` |
| Technical limitations | Full-cube collision |
| Recommended visual direction | Open frame with negative space: graphite uprights, a hanging white helmet and oxygen bottle, orange tool clips. Distinct from the Locker at a glance. |
| Animation | static (no animation) |

<a id="starhaven:wall_lamp"></a>

### starhaven:wall_lamp

| Field | Specification |
|---|---|
| Display name / id | Wall Lamp - `starhaven:wall_lamp` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wall-mounted light (level 14). |
| Block states | facing (away from the wall). Block light: 14 constant. Item: yes |
| Current models | `assets/starhaven/models/block/wall_lamp.json` |
| Current textures | `assets/starhaven/textures/block/wall_lamp.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/wall_lamp/body.json`<br>`assets/starhaven/textures/block/machine/wall_lamp_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/wall_lamp.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/wall_lamp.json -> parent starhaven:block/machine/wall_lamp/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 8x8x4 model px; on the wall side (z 12-16) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 4,4,12 to 12,12,16 |
| Selection shape | same |
| Visible components | back plate; diffuser; cage or hood |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | diffuser (always on) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/wall_lamp/wall_lamp.bbmodel`, `incoming/wall_lamp/wall_lamp.json`, `incoming/wall_lamp/wall_lamp_0.png`, `incoming/wall_lamp/wall_lamp_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (4 elements)`; code `com/starhaven/block/InteractiveBlocks.java (wallLamp, box 4,4,12-12,12,16)` |
| Technical limitations | none |
| Recommended visual direction | Warm-white diffuser in a white housing with a graphite hood; matches ceiling panels. |
| Animation | static (no animation) |

<a id="starhaven:status_display"></a>

### starhaven:status_display

| Field | Specification |
|---|---|
| Display name / id | Status Display - `starhaven:status_display` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wall screen; right-click shows the habitat/vessel status (Furniture.status). Odyssey interiors have several. |
| Block states | facing (away from the wall). Block light: 6 constant. Item: yes |
| Current models | `assets/starhaven/models/block/status_display.json` |
| Current textures | `assets/starhaven/textures/block/status_display.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/status_display/body.json`<br>`assets/starhaven/textures/block/machine/status_display_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/status_display_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/status_display.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/status_display.json -> parent starhaven:block/machine/status_display/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x12x2 model px; flat screen on the wall side |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,2,14 to 15,14,16 |
| Selection shape | same |
| Visible components | bezel; screen with status bars; mount |
| Inputs / outputs | right-click: status |
| Transparent parts | none |
| Emissive parts | screen (always) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/status_display/status_display.bbmodel`, `incoming/status_display/status_display.json`, `incoming/status_display/status_display_0.png`, `incoming/status_display/status_display_preview.png`, `incoming/status_display/status_display_screen.png (animated strip)` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (5 elements)`; code `com/starhaven/block/InteractiveBlocks.java (statusDisplay, box 1,2,14-15,14,16)` |
| Technical limitations | Screen content is static art |
| Recommended visual direction | Thin graphite bezel, cyan UI with O2/power bars; screen 0.5 px proud of the bezel. |
| Animation | continuous - see [screen](ANIMATIONS_MACHINES_B.md#starhaven:status_display) |

<a id="starhaven:shelter_core"></a>

### starhaven:shelter_core

| Field | Specification |
|---|---|
| Display name / id | Emergency Shelter Core - `starhaven:shelter_core` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Heart of a deployed Emergency Shelter (from the shelter pack): right-click for the oxygen left, sneak-right-click to pack the shelter up. No item; unbreakable. |
| Block states | none. Block light: 12 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/shelter_core.json` |
| Current textures | `assets/starhaven/textures/block/shelter_core_side.png` 16x16, `assets/starhaven/textures/block/shelter_core_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/shelter_core/body.json`<br>`assets/starhaven/textures/block/machine/shelter_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/shelter_core_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/shelter_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 10x12x10 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 3,0,3 to 13,12,13 |
| Selection shape | same |
| Visible components | oxygen bottle cluster; regulator head with a gauge; orange deploy frame; lamp |
| Inputs / outputs | right-click: O2 left; sneak: pack up |
| Transparent parts | none |
| Emissive parts | lamp and gauge |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/shelter_core/shelter_core.bbmodel`, `incoming/shelter_core/shelter_core.json`, `incoming/shelter_core/shelter_core_0.png`, `incoming/shelter_core/shelter_core_preview.png`, `incoming/shelter_core/shelter_core_lamp.png (animated strip)` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (3 elements)`; code `com/starhaven/explore/ShelterCoreBlock.java (box 3,0,3-13,12,13)` |
| Technical limitations | none |
| Recommended visual direction | Rugged emergency kit: orange frame, white bottles with blue bands, a big round gauge. |
| Animation | continuous - see [beacon blink](ANIMATIONS_MACHINES_B.md#starhaven:shelter_core) |

<a id="starhaven:shelter_wall"></a>

### starhaven:shelter_wall

| Field | Specification |
|---|---|
| Display name / id | Emergency Shelter Wall - `starhaven:shelter_wall` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | The inflatable orange membrane walls of a deployed shelter. |
| Block states | none. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/shelter_wall.json` |
| Current textures | `assets/starhaven/textures/block/shelter_wall.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/shelter_wall.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | orange fabric with stitched seams and a reflective strip |
| Inputs / outputs | none |
| Transparent parts | slightly translucent fabric |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/shelter_wall/shelter_wall.png` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/registry/ModBlocks.java (HabitatGlassBlock)` |
| Technical limitations | Tiles in walls |
| Recommended visual direction | Quilted inflatable fabric look, seam every 8 px, one reflective strip. |
| Animation | static (no animation) |

## Space station components

Docks, pads, depots and the consoles that build and run stations. "Solar wings" are the Solar Panel / Advanced Solar Panel (power generation: covered by the MACHINES-A part). "Station modules" are the prefab modules above; stations are built from them and from hand-built rooms (STAGE7_HABITATS section 70).

<a id="starhaven:docking_port"></a>

### starhaven:docking_port

| Field | Specification |
|---|---|
| Display name / id | Docking Port - `starhaven:docking_port` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Place it facing an open flat area (the pad): spacecraft choosing this dock land on the pad in front of it automatically. Fuel Storage Tanks within 8 blocks refuel docked ships; with power it charges a docked vessel (50 E/t); on an oxygen network it fills the craft's air; with a Workshop room nearby it is a repair bay. The Odyssey's three hangar bays are Docking Ports too (bay anchors in OdysseyLayout.BAYS). |
| Block states | facing (front = towards the pad), lit (true while a craft is docked). Block light: 10 when lit, 3 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/docking_port.json`, `assets/starhaven/models/block/docking_port_on.json` |
| Current textures | `assets/starhaven/textures/block/docking_port_front.png` 16x16, `assets/starhaven/textures/block/docking_port_side.png` 16x16, `assets/starhaven/textures/block/docking_port_top.png` 16x16, `assets/starhaven/textures/block/docking_port_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/docking_port/body.json`<br>`assets/starhaven/models/block/machine/docking_port/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/docking_port/ber_{arm_upper,arm_lower,umbilical_head}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/docking_port_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/docking_port_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/docking_port.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/docking_port.json -> parent starhaven:block/machine/docking_port/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; clamp arm may reach forward to z -6 (over the pad edge) when docked; nothing above y 20 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: pedestal box; the arm is visual only |
| Visible components | pedestal with a name plate and status screen on the pad side; hero: folding clamp arm with an umbilical connector (fuel orange + O2 blue + power cable) reaching towards the pad; beacon light on top: aviation red always, green while docked; hazard stripes on the arm; fuel/air/power glands on the back |
| Inputs / outputs | front: the pad (craft land there); back/sides: power grid, oxygen network; fuel: tanks within 8 blocks (no pipe); right-click: status screen |
| Transparent parts | beacon lens (tint 10 when on) |
| Emissive parts | beacon (red always via tint 9; green lamp state_lit); pad-side screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/docking_port/docking_port.bbmodel`, `incoming/docking_port/docking_port.json`, `incoming/docking_port/docking_port_0.png`, `incoming/docking_port/docking_port_preview.png`, `incoming/docking_port/docking_port_beacon_red.png (animated strip)` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/DockingPortBlock.java`, `com/starhaven/machine/DockingPortBlockEntity.java`, `com/starhaven/odyssey/OdysseyLayout.java (BAYS)` |
| Technical limitations | Only `lit` (docked) is synced: arm extend/fold can be driven by it; refuelling/charging activity is not synced; Hangar bays sit in the Odyssey interior: the arm must not clip the bay walls (keep within z -6..16, x 0..16) |
| Recommended visual direction | Clamp arm with an umbilical connector and a beacon light (STAGE7_MACHINE_MODELS). That list says the arm "folds when a ship is docked"; we recommend the reverse so the umbilical visibly connects: folded and stowed while the pad is empty, reaching out over the pad edge while a craft is docked. White pedestal, graphite arm with yellow-black hazard bands, colour-coded umbilical lines (orange fuel, blue O2, copper power). |
| Animation | interaction, continuous - see [clamp arm, beacon, docked lamp](ANIMATIONS_MACHINES_B.md#starhaven:docking_port) |

<a id="starhaven:landing_pad"></a>

### starhaven:landing_pad

| Field | Specification |
|---|---|
| Display name / id | Landing Pad - `starhaven:landing_pad` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Deck plate to build a landing pad (Stage 5); pads are where craft land (Stage 7 flight amendment: pad-to-pad transport, workstream 7K-flight, may add a pad registration block that is not in this tree). |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/landing_pad.json` |
| Current textures | `assets/starhaven/textures/block/landing_pad.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/landing_pad.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | heavy anti-slip deck top; sides: structural edge |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/landing_pad/landing_pad.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles in large areas: no strong per-block motif |
| Recommended visual direction | Graphite deck with subtle panel seams every 16 px and scorch-resistant matte finish; separate side texture. |
| Animation | static (no animation) |

<a id="starhaven:landing_pad_marking"></a>

### starhaven:landing_pad_marking

| Field | Specification |
|---|---|
| Display name / id | Landing Pad Marking - `starhaven:landing_pad_marking` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Pad plate with a painted directional marking (chevron/line) to lay out pads. |
| Block states | facing = the direction the placing player looked (not reversed). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/landing_pad_marking.json` |
| Current textures | `assets/starhaven/textures/block/landing_pad_marking.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/landing_pad_marking.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | landing_pad base with a painted chevron pointing along facing |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/landing_pad_marking/landing_pad_marking.png` |
| Rendering today | baked_json (cube_all with facing variants); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (HorizontalDirectionalBlock)` |
| Technical limitations | Texture on the top only matters |
| Recommended visual direction | Yellow/white chevron with a worn edge; arrow points north in the north model. |
| Animation | static (no animation) |

<a id="starhaven:landing_light"></a>

### starhaven:landing_light

| Field | Specification |
|---|---|
| Display name / id | Landing Light - `starhaven:landing_light` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Always-on pad edge light (level 15) to mark pads at night. |
| Block states | none. Block light: 15 constant. Item: yes |
| Current models | `assets/starhaven/models/block/landing_light.json` |
| Current textures | `assets/starhaven/textures/block/landing_light.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/landing_light/body.json`<br>`assets/starhaven/textures/block/machine/landing_light_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/landing_light_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/landing_light.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/landing_light.json -> parent starhaven:block/machine/landing_light/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x6x16 model px; recommended: a low flush-mounted light (y 0-6) instead of a glowing cube |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today (a shaped version needs Claude to add a shape) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Visible components | low armoured housing; domed cyan lens; guard bars |
| Inputs / outputs | none |
| Transparent parts | lens (tint 10) |
| Emissive parts | lens (always) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/landing_light/landing_light.bbmodel`, `incoming/landing_light/landing_light.json`, `incoming/landing_light/landing_light_0.png`, `incoming/landing_light/landing_light_preview.png`, `incoming/landing_light/landing_light_lens.png (animated strip)` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (plain Block)` |
| Technical limitations | Not facing: symmetric on all sides |
| Recommended visual direction | Recessed runway-style light: graphite base ring, cyan dome lens, two steel guard bars. |
| Animation | continuous - see [pulse](ANIMATIONS_MACHINES_B.md#starhaven:landing_light) |

<a id="starhaven:fuel_storage_tank"></a>

### starhaven:fuel_storage_tank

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
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/fuel_storage_tank/fuel_storage_tank.bbmodel`, `incoming/fuel_storage_tank/fuel_storage_tank.json`, `incoming/fuel_storage_tank/fuel_storage_tank_0.png`, `incoming/fuel_storage_tank/fuel_storage_tank_preview.png` |
| Rendering today | baked_json (5 cube models); generator `tools/art/generate_textures_stage2.py, tools/art/generate_textures_stage4.py`; code `com/starhaven/block/FuelTankBlock.java`, `com/starhaven/machine/FuelTankBlockEntity.java` |
| Technical limitations | No facing: the gauge must read from every side, or show on two opposite faces |
| Recommended visual direction | Same family as the Oxygen Storage Tank (MACHINES-A) but orange-coded: white capsule, orange bands, steel legs, a sight glass that visibly fills. |
| Animation | level - see [fuel level](ANIMATIONS_MACHINES_B.md#starhaven:fuel_storage_tank) |

<a id="starhaven:shipyard_console"></a>

### starhaven:shipyard_console

| Field | Specification |
|---|---|
| Display name / id | Shipyard Console - `starhaven:shipyard_console` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Builds spacecraft onto the pad of a Docking Port within 16 blocks, installs/removes upgrade modules on the ship docked there, performs overhauls. |
| Block states | facing, lit (true while a ship is docked at a port in range). Block light: 9 when lit, 4 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/shipyard_console.json`, `assets/starhaven/models/block/shipyard_console_on.json` |
| Current textures | `assets/starhaven/textures/block/shipyard_console_front.png` 16x16, `assets/starhaven/textures/block/shipyard_console_side.png` 16x16, `assets/starhaven/textures/block/shipyard_console_top.png` 16x16, `assets/starhaven/textures/block/shipyard_console_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/shipyard_console/body.json`<br>`assets/starhaven/models/block/machine/shipyard_console/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/shipyard_console/ber_{hologram}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/shipyard_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/shipyard_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/shipyard_console.json -> parent starhaven:block/machine/shipyard_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: desk + screen boxes |
| Visible components | console desk with an angled screen; hero: small hologram projector on top showing a ship wireframe (emissive, translucent); tool rack / parts tray at the side |
| Inputs / outputs | right-click: shipyard panel |
| Transparent parts | hologram (tint 10) |
| Emissive parts | screen, hologram when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/shipyard_console/shipyard_console.bbmodel`, `incoming/shipyard_console/shipyard_console.json`, `incoming/shipyard_console/shipyard_console_0.png`, `incoming/shipyard_console/shipyard_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/space/Shipyard.java`, `com/starhaven/machine/ShipyardBlockEntity.java`, `com/starhaven/block/PanelMachineBlock.java` |
| Technical limitations | Which ship is docked is not synced; the hologram is generic |
| Recommended visual direction | Console family: white desk, angled cyan screen, graphite base; its own top detail is a cyan ship hologram over a projector disc. |
| Animation | interaction - see [hologram turn, screen](ANIMATIONS_MACHINES_B.md#starhaven:shipyard_console) |

<a id="starhaven:flagship_yard"></a>

### starhaven:flagship_yard

| Field | Specification |
|---|---|
| Display name / id | Flagship Yard - `starhaven:flagship_yard` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Console of an orbital construction berth for one Odyssey: order and name the ship, deliver stage components, the yard builds while a player is near, then commissions the Odyssey beside it. |
| Block states | facing, lit (true while building). Block light: 10 when lit, 4 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/flagship_yard.json`, `assets/starhaven/models/block/flagship_yard_on.json` |
| Current textures | `assets/starhaven/textures/block/flagship_yard_front.png` 16x16, `assets/starhaven/textures/block/flagship_yard_side.png` 16x16, `assets/starhaven/textures/block/flagship_yard_top.png` 16x16, `assets/starhaven/textures/block/flagship_yard_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/flagship_yard/body.json`<br>`assets/starhaven/models/block/machine/flagship_yard/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/flagship_yard/ber_{gantry}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/flagship_yard_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/flagship_yard.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/flagship_yard.json -> parent starhaven:block/machine/flagship_yard/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; a 1x2x1 version would be welcome visually but needs a part block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: console boxes |
| Visible components | heavy console with a wide screen; hero: miniature gantry crane / berth frame over a deck plate; delivery hopper hatch with orange hazard frame; stage lamps (5) |
| Inputs / outputs | right-click: yard panel (order, deliveries) |
| Transparent parts | none |
| Emissive parts | screen and gantry work lights when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/flagship_yard/flagship_yard.bbmodel`, `incoming/flagship_yard/flagship_yard.json`, `incoming/flagship_yard/flagship_yard_0.png`, `incoming/flagship_yard/flagship_yard_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/FlagshipYardBlockEntity.java` |
| Technical limitations | Construction stage is not synced to the world; stage lamps can only be all-on/off without a new state |
| Recommended visual direction | More industrial than the Shipyard: graphite frame with hazard stripes, an orange gantry miniature, a big screen. Reads as "build a capital ship here". |
| Animation | processing - see [gantry travel, work lights](ANIMATIONS_MACHINES_B.md#starhaven:flagship_yard) |

<a id="starhaven:hub_console"></a>

### starhaven:hub_console

| Field | Specification |
|---|---|
| Display name / id | Hub Console - `starhaven:hub_console` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Turns a player-built orbital station into a transportation hub (one per station): registers it, counts the facilities and, with service on, tops up the Odyssey moored beside it. |
| Block states | facing, lit (true once the hub is registered). Block light: 10 when lit, 3 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/hub_console.json`, `assets/starhaven/models/block/hub_console_on.json` |
| Current textures | `assets/starhaven/textures/block/hub_console_front.png` 16x16, `assets/starhaven/textures/block/hub_console_side.png` 16x16, `assets/starhaven/textures/block/hub_console_top.png` 16x16, `assets/starhaven/textures/block/hub_console_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/hub_console/body.json`<br>`assets/starhaven/models/block/machine/hub_console/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/hub_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/hub_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/hub_console.json -> parent starhaven:block/machine/hub_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: desk + screen |
| Visible components | console desk; hero: docking-diagram screen (station outline with berths); service switch with a lamp |
| Inputs / outputs | right-click: hub panel |
| Transparent parts | none |
| Emissive parts | screen when lit; service lamp (see limitation) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/hub_console/hub_console.bbmodel`, `incoming/hub_console/hub_console.json`, `incoming/hub_console/hub_console_0.png`, `incoming/hub_console/hub_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_infra.py`; code `com/starhaven/infra/InfraBlocks.java`, `com/starhaven/infra/HubConsole.java` |
| Technical limitations | Service on/off is not synced; only "registered" (lit) |
| Recommended visual direction | Console family; top detail is a flat holo-table showing the station and a moored ship silhouette. |
| Animation | powered - see [registered](ANIMATIONS_MACHINES_B.md#starhaven:hub_console) |

<a id="starhaven:garage_console"></a>

### starhaven:garage_console

| Field | Specification |
|---|---|
| Display name / id | Garage Console - `starhaven:garage_console` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wall console: opens the nearest parked vehicle (10 blocks) in garage mode for upgrades and packing into a crate. |
| Block states | facing (away from the wall), lit (always true: own cell). Block light: 6 constant. Item: yes |
| Current models | `assets/starhaven/models/block/garage_console.json`, `assets/starhaven/models/block/garage_console_on.json` |
| Current textures | `assets/starhaven/textures/block/garage_console.png` 16x16, `assets/starhaven/textures/block/garage_console_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/garage_console/body.json`<br>`assets/starhaven/textures/block/machine/garage_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/garage_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/garage_console.json -> parent starhaven:block/machine/garage_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x12x2 model px; wall-mounted panel |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,2,14 to 15,14,16 |
| Selection shape | same |
| Visible components | wall panel with a screen showing a rover outline; two physical buttons; cable conduit going up |
| Inputs / outputs | right-click: garage screen |
| Transparent parts | none |
| Emissive parts | screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/garage_console/garage_console.bbmodel`, `incoming/garage_console/garage_console.json`, `incoming/garage_console/garage_console_0.png`, `incoming/garage_console/garage_console_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (5 elements)`; code `com/starhaven/vehicle/Garage.java (ConsoleBlock, box 1,2,14-15,14,16)` |
| Technical limitations | lit never changes in play |
| Recommended visual direction | Matches the Status Display bezel; amber vehicle icon. |
| Animation | static (no animation) |

<a id="starhaven:vehicle_charging_pad"></a>

### starhaven:vehicle_charging_pad

| Field | Specification |
|---|---|
| Display name / id | Vehicle Charging Pad - `starhaven:vehicle_charging_pad` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Park a rover or exosuit on it: charges up to 60 E/t from the grid it touches; on an oxygen network it also tops up the cab air. |
| Block states | lit (true while delivering power or air). Block light: 6 when lit, 0 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/vehicle_charging_pad.json`, `assets/starhaven/models/block/vehicle_charging_pad_on.json` |
| Current textures | `assets/starhaven/textures/block/vehicle_charging_pad_side.png` 16x16, `assets/starhaven/textures/block/vehicle_charging_pad_top.png` 16x16, `assets/starhaven/textures/block/vehicle_charging_pad_top_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/vehicle_charging_pad/body.json`<br>`assets/starhaven/textures/block/machine/vehicle_charging_pad_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/vehicle_charging_pad_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/vehicle_charging_pad.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/vehicle_charging_pad.json -> parent starhaven:block/machine/vehicle_charging_pad/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x2x16 model px; flat pad |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 0,0,0 to 16,2,16 |
| Selection shape | same |
| Visible components | inductive coil ring on top; copper contact strips; cable glands on two edges; corner chevrons |
| Inputs / outputs | power: grid it touches; oxygen: network it touches; vehicle above |
| Transparent parts | none |
| Emissive parts | coil ring when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/vehicle_charging_pad/vehicle_charging_pad.bbmodel`, `incoming/vehicle_charging_pad/vehicle_charging_pad.json`, `incoming/vehicle_charging_pad/vehicle_charging_pad_0.png`, `incoming/vehicle_charging_pad/vehicle_charging_pad_preview.png`, `incoming/vehicle_charging_pad/vehicle_charging_pad_ring.png (animated strip)` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/vehicle/ChargingPadBlock.java (box 0,0,0-16,2,16)`, `com/starhaven/vehicle/ChargingPadBlockEntity.java` |
| Technical limitations | 2 px tall: all detail is in relief <= 1 px |
| Recommended visual direction | Graphite pad with a green charging ring and copper contacts; reads at a distance through its ring. |
| Animation | processing - see [charging ring](ANIMATIONS_MACHINES_B.md#starhaven:vehicle_charging_pad) |

## Spacecraft interior equipment

The Odyssey's functional blocks and the Wayfarer interior. The Odyssey's large handcrafted interior (OdysseyLayout / generate_odyssey.py) stays a building; only blocks are specced. System blocks are placed by OdysseyFitout at fixed anchors (OdysseyLayout.java, local coordinates, lower deck floor y 0, upper deck floor y 7); they are unbreakable and have no item, and any model bigger than one block needs Claude to check clearance at the anchor first. The hangar bay ports are Docking Ports (Station section); the Odyssey lab uses the Research Station (Science section); berths use the Bunk and Locker (Habitat section).

Skipped (fine surface blocks): `odyssey_hull` (8 styles), `odyssey_deck` (10 styles), `odyssey_viewport`, `odyssey_wall_panel`, `odyssey_wall_panel_dark`, `odyssey_wainscot`, `odyssey_floor_tile`, `odyssey_floor_grate`, `odyssey_carpet`, `odyssey_frame`, `odyssey_vent`, `odyssey_beam` - clean tiling 16x16 pixel art (docs/art/contact_sheet_odyssey.png).

<a id="starhaven:helm_console"></a>

### starhaven:helm_console

| Field | Specification |
|---|---|
| Display name / id | Helm Console - `starhaven:helm_console` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | The pilot's console of the Wayfarer and the Odyssey bridge (HELM anchor 31,8,4 facing south): opens the helm (navigation, journeys). Vessel structure: unbreakable, no item. |
| Block states | facing. Block light: 7 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/helm_console.json` |
| Current textures | `assets/starhaven/textures/block/helm_body.png` 16x16, `assets/starhaven/textures/block/helm_screen.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/helm_console/body.json`<br>`assets/starhaven/textures/block/machine/helm_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/helm_console_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/helm_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x14x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,14,16 |
| Selection shape | same |
| Visible components | hero: angled main flight screen with a star chart; throttle lever and joystick; side screens; lit button rows; pedestal with knee recess |
| Inputs / outputs | right-click: helm |
| Transparent parts | none |
| Emissive parts | screens and buttons (always) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/helm_console/helm_console.bbmodel`, `incoming/helm_console/helm_console.json`, `incoming/helm_console/helm_console_0.png`, `incoming/helm_console/helm_console_preview.png`, `incoming/helm_console/helm_console_screen_main.png (animated strip)` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (4 elements)`; code `com/starhaven/block/InteractiveBlocks.java (helm, box 0,0,0-16,14,16)`, `com/starhaven/space/Panels.java (openHelm)` |
| Technical limitations | No state: always on |
| Recommended visual direction | The most important console in the game: wide wrap-around screen, two control sticks, white shell, graphite deck, cyan/amber lights. Must look right from the captain chair behind it. |
| Animation | continuous - see [chart screen](ANIMATIONS_MACHINES_B.md#starhaven:helm_console) |

<a id="starhaven:engineering_console"></a>

### starhaven:engineering_console

| Field | Specification |
|---|---|
| Display name / id | Engineering Console - `starhaven:engineering_console` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Wayfarer and Odyssey (ENGINEERING anchor 31,8,104) engineering panel: drive, fuel, power, upgrades. Vessel structure: unbreakable, no item. |
| Block states | facing. Block light: 5 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/engineering_console.json` |
| Current textures | `assets/starhaven/textures/block/engineering_console_front.png` 16x16, `assets/starhaven/textures/block/engineering_console_side.png` 16x16, `assets/starhaven/textures/block/engineering_console_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/engineering_console/body.json`<br>`assets/starhaven/textures/block/machine/engineering_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/engineering_console_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/engineering_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | upright panel with analogue gauges (fuel, power, drive temperature); breaker switches; small screen; pipe and cable runs behind a grille |
| Inputs / outputs | right-click: engineering panel |
| Transparent parts | gauge glass |
| Emissive parts | gauge backlights, screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/engineering_console/engineering_console.bbmodel`, `incoming/engineering_console/engineering_console.json`, `incoming/engineering_console/engineering_console_0.png`, `incoming/engineering_console/engineering_console_preview.png`, `incoming/engineering_console/engineering_console_needles.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/InteractiveBlocks.java (engineering, full cube)` |
| Technical limitations | Full-cube collision |
| Recommended visual direction | Engine-room panel: gauges, orange breakers, exposed copper bus bars behind a mesh at the bottom. Distinct from the helm (gauges vs screens). |
| Animation | continuous - see [gauge needles](ANIMATIONS_MACHINES_B.md#starhaven:engineering_console) |

<a id="starhaven:vessel_hatch"></a>

### starhaven:vessel_hatch

| Field | Specification |
|---|---|
| Display name / id | Vessel Hatch - `starhaven:vessel_hatch` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | The exit of a large vessel interior (Wayfarer, Odyssey): right-click to leave the vessel. Unbreakable, no item. |
| Block states | facing. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/vessel_hatch.json` |
| Current textures | `assets/starhaven/textures/block/vessel_hatch.png` 16x16, `assets/starhaven/textures/block/vessel_hull.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/vessel_hatch/body.json`<br>`assets/starhaven/textures/block/machine/vessel_hatch_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/vessel_hatch.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | round hatch leaf with a wheel lock (front); hazard ring; EXIT lamp |
| Inputs / outputs | right-click: leave the vessel |
| Transparent parts | none |
| Emissive parts | EXIT lamp |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/vessel_hatch/vessel_hatch.bbmodel`, `incoming/vessel_hatch/vessel_hatch.json`, `incoming/vessel_hatch/vessel_hatch_0.png`, `incoming/vessel_hatch/vessel_hatch_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/InteractiveBlocks.java (hatch, full cube)`, `com/starhaven/space/Vessels.java` |
| Technical limitations | Full cube; it is part of the interior wall |
| Recommended visual direction | Matches the Habitat Port hatch at 1x1: graphite ring, white leaf, orange wheel, green EXIT lamp. |
| Animation | static (no animation) |

<a id="starhaven:vessel_hull"></a>

### starhaven:vessel_hull

| Field | Specification |
|---|---|
| Display name / id | Vessel Hull (Wayfarer interior) - `starhaven:vessel_hull` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wayfarer interior structure placed by the vessel, never by hand; unbreakable, no item. |
| Block states | none. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/vessel_hull.json` |
| Current textures | `assets/starhaven/textures/block/vessel_hull.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/vessel_hull.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | white interior wall panel with seams |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/vessel_hull/vessel_hull.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no animation) |

<a id="starhaven:vessel_floor"></a>

### starhaven:vessel_floor

| Field | Specification |
|---|---|
| Display name / id | Vessel Floor (Wayfarer interior) - `starhaven:vessel_floor` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wayfarer interior structure placed by the vessel, never by hand; unbreakable, no item. |
| Block states | none. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/vessel_floor.json` |
| Current textures | `assets/starhaven/textures/block/vessel_floor.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/vessel_floor.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | blue-grey deck with tread |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/vessel_floor/vessel_floor.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no animation) |

<a id="starhaven:vessel_window"></a>

### starhaven:vessel_window

| Field | Specification |
|---|---|
| Display name / id | Vessel Window (Wayfarer interior) - `starhaven:vessel_window` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wayfarer interior structure placed by the vessel, never by hand; unbreakable, no item. |
| Block states | none. Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/vessel_window.json` |
| Current textures | `assets/starhaven/textures/block/vessel_window.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/vessel_window.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | thick viewport glass with a frame |
| Inputs / outputs | none |
| Transparent parts | glass |
| Emissive parts | none |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/vessel_window/vessel_window.png` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no animation) |

<a id="starhaven:vessel_light"></a>

### starhaven:vessel_light

| Field | Specification |
|---|---|
| Display name / id | Vessel Light (Wayfarer interior) - `starhaven:vessel_light` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wayfarer interior structure placed by the vessel, never by hand; unbreakable, no item. |
| Block states | none. Block light: 15 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/vessel_light.json` |
| Current textures | `assets/starhaven/textures/block/vessel_light.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/vessel_light.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | ceiling light panel (light 15) |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | light face |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/vessel_light/vessel_light.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_reactor"></a>

### starhaven:odyssey_reactor

| Field | Specification |
|---|---|
| Display name / id | Odyssey Reactor - `starhaven:odyssey_reactor` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Burns fuel into the ship's battery; status and switch on its panel. Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchor REACTOR (31,1,92) facing north, on the lower deck (decks are 7 blocks apart). |
| Block states | facing. Block light: 9 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/odyssey_reactor.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_reactor_front.png` 16x16, `assets/starhaven/textures/block/odyssey_reactor_side.png` 16x16, `assets/starhaven/textures/block/odyssey_reactor_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_reactor/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_reactor_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/odyssey_reactor_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/odyssey_reactor.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; per STAGE7_MACHINE_MODELS a tall containment column: up to 1x2x1 (y 0-32) if Claude confirms headroom at the anchor and adds a part cell; otherwise 1 block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | hero: containment column with a glass mid-section showing the plasma; magnet rings; conduits fanning out at the base; control panel on the front (status + switch) |
| Inputs / outputs | right-click: reactor panel |
| Transparent parts | glass mid-section (tint 10 with the plasma behind) |
| Emissive parts | plasma, panel |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_reactor/odyssey_reactor.bbmodel`, `incoming/odyssey_reactor/odyssey_reactor.json`, `incoming/odyssey_reactor/odyssey_reactor_0.png`, `incoming/odyssey_reactor/odyssey_reactor_preview.png`, `incoming/odyssey_reactor/odyssey_reactor_plasma.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/OdysseyLayout.java` |
| Technical limitations | No block state for on/off or load: the reactor's running state lives in the vessel record; animation can only be constant unless Claude adds a synced state (proposed `lit`) |
| Recommended visual direction | Ship version of the Fusion Reactor pilot (strongest pilot model): orange plasma in a glass column, white magnet rings, graphite frame, copper conduits. |
| Animation | continuous, powered - see [plasma swirl](ANIMATIONS_MACHINES_B.md#starhaven:odyssey_reactor) |

<a id="starhaven:life_support_core"></a>

### starhaven:life_support_core

| Field | Specification |
|---|---|
| Display name / id | Life Support Core - `starhaven:life_support_core` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Air, water, the electrolyser and how long the air lasts at the current occupancy. Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchor LIFE_SUPPORT (48,1,37) facing north. |
| Block states | facing. Block light: 7 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/life_support_core.json` |
| Current textures | `assets/starhaven/textures/block/life_support_core_front.png` 16x16, `assets/starhaven/textures/block/life_support_core_side.png` 16x16, `assets/starhaven/textures/block/life_support_core_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/life_support_core/body.json`<br>`assets/starhaven/models/block/machine/life_support_core/ber_{fan}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/life_support_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/life_support_core_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/life_support_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; up to 1x2x1 under the same condition as the reactor |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | stacked modules: water tank at the bottom (window); electrolyser cells (bubbles); hero: air scrubber with fans at the top; status screen |
| Inputs / outputs | right-click: life-support panel |
| Transparent parts | water window, electrolyser glass (tint 8) |
| Emissive parts | status screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/life_support_core/life_support_core.bbmodel`, `incoming/life_support_core/life_support_core.json`, `incoming/life_support_core/life_support_core_0.png`, `incoming/life_support_core/life_support_core_preview.png`, `incoming/life_support_core/life_support_core_electrolyser_water.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java` |
| Technical limitations | No state: always running visually |
| Recommended visual direction | Tall column of modules, teal life-support tags and O2-blue pipes; bubbles in glass like the Oxygen Generator pilot. |
| Animation | continuous - see [scrubber fan, bubbles](ANIMATIONS_MACHINES_B.md#starhaven:life_support_core) |

<a id="starhaven:nav_table"></a>

### starhaven:nav_table

| Field | Specification |
|---|---|
| Display name / id | Navigation Table - `starhaven:nav_table` (block) |
| Priority / status | **high** / **needs_new** |
| Gameplay purpose | Bridge table: destinations, the departure check and the journey. Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchor NAV_TABLE (13,8,23) facing north. |
| Block states | facing. Block light: 8 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/nav_table.json` |
| Current textures | `assets/starhaven/textures/block/nav_table_top.png` 16x16, `assets/starhaven/textures/block/nav_table_side.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/nav_table/body.json`<br>`assets/starhaven/models/block/machine/nav_table/ber_{holo_planet}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/nav_table_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/nav_table.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x13x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,13,16 |
| Selection shape | same |
| Visible components | table top at 13 px with an inset holographic star map; hero: hologram projected 2-6 px above the top; edge console strip on the front; pedestal with recessed base |
| Inputs / outputs | right-click: bridge panel |
| Transparent parts | hologram (tint 10) |
| Emissive parts | map, hologram, edge buttons |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **bbmodel_block_animated**: `incoming/nav_table/nav_table.bbmodel`, `incoming/nav_table/nav_table.json`, `incoming/nav_table/nav_table_0.png`, `incoming/nav_table/nav_table_preview.png` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,13,16)` |
| Technical limitations | Hologram above y 13 must stay clear of the collision (visual only) |
| Recommended visual direction | Holo-table: graphite table with white rim, cyan/violet star map, a floating planet hologram. |
| Animation | continuous - see [hologram](ANIMATIONS_MACHINES_B.md#starhaven:nav_table) |

<a id="starhaven:comms_console"></a>

### starhaven:comms_console

| Field | Specification |
|---|---|
| Display name / id | Comms Console - `starhaven:comms_console` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Who is aboard, roles, invitations and boarding. Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchor COMMS (49,8,23) facing north. |
| Block states | facing. Block light: 6 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/comms_console.json` |
| Current textures | `assets/starhaven/textures/block/comms_console_top.png` 16x16, `assets/starhaven/textures/block/comms_console_side.png` 16x16, `assets/starhaven/textures/block/comms_console_front.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/comms_console/body.json`<br>`assets/starhaven/textures/block/machine/comms_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/comms_console_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/comms_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x14x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,14,16 |
| Selection shape | same |
| Visible components | console with a crew roster screen; microphone/headset on a hook; small antenna stub; signal meter |
| Inputs / outputs | right-click: roles panel |
| Transparent parts | none |
| Emissive parts | screen, signal meter |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/comms_console/comms_console.bbmodel`, `incoming/comms_console/comms_console.json`, `incoming/comms_console/comms_console_0.png`, `incoming/comms_console/comms_console_preview.png`, `incoming/comms_console/comms_console_meter.png (animated strip)` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,14,16)` |
| Technical limitations | none |
| Recommended visual direction | Console family, green roster screen, headset hanging on the side. |
| Animation | continuous - see [signal meter](ANIMATIONS_MACHINES_B.md#starhaven:comms_console) |

<a id="starhaven:medical_station"></a>

### starhaven:medical_station

| Field | Specification |
|---|---|
| Display name / id | Medical Station - `starhaven:medical_station` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Heals with the ship's power (Odysseys.medical). Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchor MEDICAL (44,8,37) facing north. |
| Block states | facing. Block light: 6 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/medical_station.json` |
| Current textures | `assets/starhaven/textures/block/medical_station_top.png` 16x16, `assets/starhaven/textures/block/medical_station_side.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/medical_station/body.json`<br>`assets/starhaven/textures/block/machine/medical_station_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/medical_station_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/medical_station.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x12x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,12,16 |
| Selection shape | same |
| Visible components | treatment couch / scanner bed at 12 px; scanner arm over it; vitals screen; red cross marking |
| Inputs / outputs | right-click: heal |
| Transparent parts | none |
| Emissive parts | vitals screen, scanner light |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/medical_station/medical_station.bbmodel`, `incoming/medical_station/medical_station.json`, `incoming/medical_station/medical_station_0.png`, `incoming/medical_station/medical_station_preview.png`, `incoming/medical_station/medical_station_vitals_screen.png (animated strip)` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,12,16)` |
| Technical limitations | none |
| Recommended visual direction | Clean white medical bay furniture, mint-green pad, red cross, a scanner arch. |
| Animation | continuous - see [vitals](ANIMATIONS_MACHINES_B.md#starhaven:medical_station) |

<a id="starhaven:berth_plaque"></a>

### starhaven:berth_plaque

| Field | Specification |
|---|---|
| Display name / id | Berth Plaque - `starhaven:berth_plaque` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | A berth's name plaque: right-click to claim the berth (and its locker), again to see whose it is. Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. |
| Block states | facing. Block light: 3 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/berth_plaque.json` |
| Current textures | `assets/starhaven/textures/block/berth_plaque.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/berth_plaque/body.json`<br>`assets/starhaven/textures/block/machine/berth_plaque_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/berth_plaque.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 10x8x2 model px; wall plaque |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 3,4,14 to 13,12,16 |
| Selection shape | same |
| Visible components | brushed plate with a bed pictogram; name slot; tiny status lamp |
| Inputs / outputs | right-click: claim/see owner |
| Transparent parts | none |
| Emissive parts | lamp |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/berth_plaque/berth_plaque.bbmodel`, `incoming/berth_plaque/berth_plaque.json`, `incoming/berth_plaque/berth_plaque_0.png`, `incoming/berth_plaque/berth_plaque_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 3,4,14-13,12,16)` |
| Technical limitations | Owner is not synced to the world: no "claimed" look |
| Recommended visual direction | Matches the Odyssey signs (navy with white pictogram), 1 px bevel. |
| Animation | static (no animation) |

<a id="starhaven:ship_power_tap"></a>

### starhaven:ship_power_tap

| Field | Specification |
|---|---|
| Display name / id | Ship Power Tap - `starhaven:ship_power_tap` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | The ship's battery on the interior power grid (both ways, at a limited rate). Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchors (57,1,37) (57,1,75) (22,1,92) (36,8,38). |
| Block states | facing, lit (true while energy/air moves either way). Block light: 7 when lit, 2 otherwise. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/ship_power_tap.json`, `assets/starhaven/models/block/ship_power_tap_on.json` |
| Current textures | `assets/starhaven/textures/block/ship_power_tap_front.png` 16x16, `assets/starhaven/textures/block/ship_power_tap_side.png` 16x16, `assets/starhaven/textures/block/ship_power_tap_top.png` 16x16, `assets/starhaven/textures/block/ship_power_tap_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/ship_power_tap/body.json`<br>`assets/starhaven/textures/block/machine/ship_power_tap_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_power_tap_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/ship_power_tap.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; a wall plate on a full-cube wall block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front plate with a breaker switch and a cable gland; flow indicator (two arrows: in/out); label |
| Inputs / outputs | interior grid / network on every side; right-click: status |
| Transparent parts | none |
| Emissive parts | flow indicator when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/ship_power_tap/ship_power_tap.bbmodel`, `incoming/ship_power_tap/ship_power_tap.json`, `incoming/ship_power_tap/ship_power_tap_0.png`, `incoming/ship_power_tap/ship_power_tap_preview.png`, `incoming/ship_power_tap/ship_power_tap_flow_arrows.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/PowerTapBlockEntity.java` |
| Technical limitations | Direction of flow is not synced (only "moving") |
| Recommended visual direction | Labelled service plates per STAGE7_MACHINE_MODELS: orange breaker and copper gland on a white wall plate, colour-coded yellow/orange. |
| Animation | processing - see [flow chase](ANIMATIONS_MACHINES_B.md#starhaven:ship_power_tap) |

<a id="starhaven:ship_oxygen_tap"></a>

### starhaven:ship_oxygen_tap

| Field | Specification |
|---|---|
| Display name / id | Ship Oxygen Tap - `starhaven:ship_oxygen_tap` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | The ship's air reservoir on the interior oxygen network (both ways, at a limited rate). Essential Odyssey system: placed by the ship (OdysseyFitout) at a fixed anchor in a prebuilt interior, unbreakable in survival, no item, no drops. Anchors (40,1,37) (57,1,77) (36,8,36). |
| Block states | facing, lit (true while energy/air moves either way). Block light: 7 when lit, 2 otherwise. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/ship_oxygen_tap.json`, `assets/starhaven/models/block/ship_oxygen_tap_on.json` |
| Current textures | `assets/starhaven/textures/block/ship_oxygen_tap_front.png` 16x16, `assets/starhaven/textures/block/ship_oxygen_tap_side.png` 16x16, `assets/starhaven/textures/block/ship_oxygen_tap_top.png` 16x16, `assets/starhaven/textures/block/ship_oxygen_tap_front_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/ship_oxygen_tap/body.json`<br>`assets/starhaven/textures/block/machine/ship_oxygen_tap_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_oxygen_tap_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/ship_oxygen_tap.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; a wall plate on a full-cube wall block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front plate with a valve wheel; flow indicator; pressure gauge; label |
| Inputs / outputs | interior grid / network on every side; right-click: status (OxygenTapBlockEntity.use) |
| Transparent parts | gauge glass |
| Emissive parts | flow indicator when lit |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/ship_oxygen_tap/ship_oxygen_tap.bbmodel`, `incoming/ship_oxygen_tap/ship_oxygen_tap.json`, `incoming/ship_oxygen_tap/ship_oxygen_tap_0.png`, `incoming/ship_oxygen_tap/ship_oxygen_tap_preview.png`, `incoming/ship_oxygen_tap/ship_oxygen_tap_flow_arrows.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/OxygenTapBlockEntity.java` |
| Technical limitations | Direction of flow is not synced (only "moving") |
| Recommended visual direction | Labelled service plates per STAGE7_MACHINE_MODELS: blue valve wheel and gauge on a white wall plate, colour-coded O2 blue. |
| Animation | processing - see [flow chase](ANIMATIONS_MACHINES_B.md#starhaven:ship_oxygen_tap) |

<a id="starhaven:odyssey_console"></a>

### starhaven:odyssey_console

| Field | Specification |
|---|---|
| Display name / id | Odyssey Console - `starhaven:odyssey_console` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Decorative ship console (Fabricator, Habitat category): right-click shows a short message. Crews use it to dress bridges and stations. |
| Block states | facing. Block light: 5 constant. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_console.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_console_front.png` 16x16, `assets/starhaven/textures/block/odyssey_console_top.png` 16x16, `assets/starhaven/textures/block/odyssey_console_side.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_console/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/odyssey_console_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/odyssey_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_console.json -> parent starhaven:block/machine/odyssey_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x13x13 model px; z 3-16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,3 to 16,13,16 |
| Selection shape | same |
| Visible components | sloped desk top with a screen; button strip; kick panel |
| Inputs / outputs | right-click: message |
| Transparent parts | none |
| Emissive parts | screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_console/odyssey_console.bbmodel`, `incoming/odyssey_console/odyssey_console.json`, `incoming/odyssey_console/odyssey_console_0.png`, `incoming/odyssey_console/odyssey_console_preview.png`, `incoming/odyssey_console/odyssey_console_screen.png (animated strip)` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (2 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java (box 0,0,3-16,13,16)` |
| Technical limitations | none |
| Recommended visual direction | The generic console of the family the Shipyard/Hub/Project consoles share; give it the sloped top in real geometry (22.5 deg). |
| Animation | continuous - see [screen](ANIMATIONS_MACHINES_B.md#starhaven:odyssey_console) |

<a id="starhaven:deck_map_terminal"></a>

### starhaven:deck_map_terminal

| Field | Specification |
|---|---|
| Display name / id | Deck Map Terminal - `starhaven:deck_map_terminal` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Wall terminal: right-click opens the ship's deck map with a "you are here" marker (client-side, static layout). 11 are placed in the Odyssey (DECK_MAPS anchors); also craftable. |
| Block states | facing (away from the wall). Block light: 7 constant. Item: yes |
| Current models | `assets/starhaven/models/block/deck_map_terminal.json` |
| Current textures | `assets/starhaven/textures/block/deck_map_terminal_screen.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_back.png` 16x16, `assets/starhaven/textures/block/odyssey_wall_panel.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/deck_map_terminal/body.json`<br>`assets/starhaven/textures/block/machine/deck_map_terminal_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/deck_map_terminal_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/deck_map_terminal.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/deck_map_terminal.json -> parent starhaven:block/machine/deck_map_terminal/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x16x2 model px; wall panel |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,0,14 to 15,16,16 |
| Selection shape | same |
| Visible components | tall screen with a deck plan; "you are here" blinking dot; frame |
| Inputs / outputs | right-click: deck map |
| Transparent parts | none |
| Emissive parts | screen |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/deck_map_terminal/deck_map_terminal.bbmodel`, `incoming/deck_map_terminal/deck_map_terminal.json`, `incoming/deck_map_terminal/deck_map_terminal_0.png`, `incoming/deck_map_terminal/deck_map_terminal_preview.png`, `incoming/deck_map_terminal/deck_map_terminal_marker.png (animated strip)` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (DeckMapTerminalBlock, box 1,0,14-15,16,16)` |
| Technical limitations | none |
| Recommended visual direction | Portrait screen in a white frame, cyan plan lines. |
| Animation | continuous - see [you-are-here blink](ANIMATIONS_MACHINES_B.md#starhaven:deck_map_terminal) |

<a id="starhaven:odyssey_captain_chair"></a>

### starhaven:odyssey_captain_chair

| Field | Specification |
|---|---|
| Display name / id | Captain's Chair - `starhaven:odyssey_captain_chair` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Seat (cushion height 9 px, seat offset 0.5625 block) facing the block's facing; the bridge chair behind the helm. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_captain_chair.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_captain.png` 16x16, `assets/starhaven/textures/block/odyssey_seat_shell.png` 16x16, `assets/starhaven/textures/block/odyssey_arm_panel.png` 16x16, `assets/starhaven/textures/block/odyssey_wall_panel_dark.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_captain_chair/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_captain_chair_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_captain_chair.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_captain_chair.json -> parent starhaven:block/machine/odyssey_captain_chair/item` |
| Dimensions | 1x1.375x1 block(s) (W x H x D) = 16x22x14 model px; model y 0-22 (headrest above the block) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | seat 1,0,1-15,9,14 + back 1,9,12-15,16,15 |
| Selection shape | same |
| Visible components | high-back shell with headrest; armrests with small control panels (lit buttons); swivel base |
| Inputs / outputs | right-click: sit |
| Transparent parts | none |
| Emissive parts | armrest buttons (tint 9) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_captain_chair/odyssey_captain_chair.bbmodel`, `incoming/odyssey_captain_chair/odyssey_captain_chair.json`, `incoming/odyssey_captain_chair/odyssey_captain_chair_0.png`, `incoming/odyssey_captain_chair/odyssey_captain_chair_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (6 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java`, `com/starhaven/furniture/Furniture.java` |
| Technical limitations | Cushion top at 9 px |
| Recommended visual direction | Command chair: navy upholstery, white shell, armrest panels; must look good from behind (the bridge view). |
| Animation | static (no animation) |

<a id="starhaven:odyssey_sofa"></a>

### starhaven:odyssey_sofa

| Field | Specification |
|---|---|
| Display name / id | Odyssey Sofa - `starhaven:odyssey_sofa` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Seat (cushion height 8 px) for lounges and quarters; placed side by side as a long sofa. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_sofa.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_cushion.png` 16x16, `assets/starhaven/textures/block/odyssey_seat_shell.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_sofa/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_sofa_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_sofa.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_sofa.json -> parent starhaven:block/machine/odyssey_sofa/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x15 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | seat 0,0,1 to 16,8,16 + back 0,8,13 to 16,16,16 |
| Selection shape | same |
| Visible components | seat cushion; back cushion; shell |
| Inputs / outputs | right-click: sit |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_sofa/odyssey_sofa.bbmodel`, `incoming/odyssey_sofa/odyssey_sofa.json`, `incoming/odyssey_sofa/odyssey_sofa_0.png`, `incoming/odyssey_sofa/odyssey_sofa_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (3 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java (seat 0,0,1-16,8,16 + back 0,8,13-16,16,16)` |
| Technical limitations | No connection states: ends of a row cannot get armrests; keep sides plain so rows join seamlessly |
| Recommended visual direction | Soft quilted navy cushions with stitch lines, white shell; seamless when tiled. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_counter"></a>

### starhaven:odyssey_counter

| Field | Specification |
|---|---|
| Display name / id | Odyssey Counter - `starhaven:odyssey_counter` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Galley/workshop counter (15 px high) that tiles into runs. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_counter.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_counter_front.png` 16x16, `assets/starhaven/textures/block/odyssey_counter_top.png` 16x16, `assets/starhaven/textures/block/odyssey_console_side.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_counter/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_counter_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_counter.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_counter.json -> parent starhaven:block/machine/odyssey_counter/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x15x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,15,16 |
| Selection shape | same |
| Visible components | sand-coloured worktop with a 1 px overhang; drawer fronts; kick recess |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_counter/odyssey_counter.bbmodel`, `incoming/odyssey_counter/odyssey_counter.json`, `incoming/odyssey_counter/odyssey_counter_0.png`, `incoming/odyssey_counter/odyssey_counter_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (box 0,0,0-16,15,16)` |
| Technical limitations | Tiles side by side |
| Recommended visual direction | Cabinetry with real drawer relief. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_tank"></a>

### starhaven:odyssey_tank

| Field | Specification |
|---|---|
| Display name / id | Odyssey Tank - `starhaven:odyssey_tank` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Decor tank block (fuel/water look) for engineering spaces. |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_tank.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_tank_side.png` 16x16, `assets/starhaven/textures/block/odyssey_tank_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_tank/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_tank_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_tank.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_tank.json -> parent starhaven:block/machine/odyssey_tank/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | vertical tank with a sight glass, bands and end caps |
| Inputs / outputs | none |
| Transparent parts | sight glass |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_tank/odyssey_tank.bbmodel`, `incoming/odyssey_tank/odyssey_tank.json`, `incoming/odyssey_tank/odyssey_tank_0.png`, `incoming/odyssey_tank/odyssey_tank_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java` |
| Technical limitations | Full cube; stacking tanks should look continuous |
| Recommended visual direction | Rounded tank in real geometry (14 px body, 1 px caps) inside a frame so stacks read as one tall tank. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_railing"></a>

### starhaven:odyssey_railing

| Field | Specification |
|---|---|
| Display name / id | Odyssey Railing - `starhaven:odyssey_railing` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Catwalk railing along the far edge of a block; collision 24 px high so nobody walks off. |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_railing.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_railing.png` 16x16, `assets/starhaven/textures/block/odyssey_wall_panel_dark.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_railing/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_railing_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_railing.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_railing.json -> parent starhaven:block/machine/odyssey_railing/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x2.5 model px; z 13.5-16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,13 to 16,24,16 (taller than the model) |
| Selection shape | box 0,0,13 to 16,16,16 |
| Visible components | two posts; top rail; mid rail with yellow safety paint; kick plate |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_railing/odyssey_railing.bbmodel`, `incoming/odyssey_railing/odyssey_railing.json`, `incoming/odyssey_railing/odyssey_railing_0.png`, `incoming/odyssey_railing/odyssey_railing_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (RailingBlock)` |
| Technical limitations | No corner piece |
| Recommended visual direction | Thin steel rails, yellow top rail, posts on 0 and 16 so rows share posts visually. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_light_strip"></a>

### starhaven:odyssey_light_strip

| Field | Specification |
|---|---|
| Display name / id | Odyssey Light Strip - `starhaven:odyssey_light_strip` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | Wall light strip (light 13); tinted by the owner's chosen Odyssey lighting theme. |
| Block states | facing (away from the wall). Block light: 13 constant. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_light_strip.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_light_strip.png` 16x16, `assets/starhaven/textures/block/odyssey_wall_panel.png` 16x16 |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x4x1 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,6,15 to 15,10,16 |
| Selection shape | same |
| Visible components | diffuser strip; end caps |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | diffuser (tintindex 0 for the theme colour) |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json + block colour provider (tintindex 0); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (box 1,6,15-15,10,16)`, `com/starhaven/client/habitat/HabitatClient.java (colour provider)` |
| Technical limitations | The light face must keep tintindex 0 (theme colour); other faces must have no tintindex |
| Recommended visual direction | Keep. |
| Animation | environment - see [theme colour](ANIMATIONS_MACHINES_B.md#starhaven:odyssey_light_strip) |

<a id="starhaven:odyssey_ceiling_light"></a>

### starhaven:odyssey_ceiling_light

| Field | Specification |
|---|---|
| Display name / id | Odyssey Ceiling Light - `starhaven:odyssey_ceiling_light` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | Ceiling light block (light 15), tinted by the Odyssey lighting theme. |
| Block states | none. Block light: 15 constant. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_ceiling_light.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_frame.png` 16x16, `assets/starhaven/textures/block/odyssey_light_panel.png` 16x16 |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | frame; light panel |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | light panel (tintindex 0) |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json + block colour provider (tintindex 0); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java` |
| Technical limitations | Keep tintindex 0 on light faces only |
| Recommended visual direction | Keep. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_sign"></a>

### starhaven:odyssey_sign

| Field | Specification |
|---|---|
| Display name / id | Odyssey Room Sign - `starhaven:odyssey_sign` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | Room sign with 18 pictograms (bridge, navigation, comms, lab, medical, quarters, galley, observation, engineering, reactor, life support, fuel, cargo, workshop, hydroponics, hangar, airlock, elevator); right-click reads the room, sneak-right-click cycles the symbol. No collision. |
| Block states | facing (away from the wall), room (18 values). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_sign_bridge.json`, `assets/starhaven/models/block/odyssey_sign_navigation.json`, `assets/starhaven/models/block/odyssey_sign_comms.json`, `assets/starhaven/models/block/odyssey_sign_lab.json`, `assets/starhaven/models/block/odyssey_sign_medical.json`, `assets/starhaven/models/block/odyssey_sign_quarters.json` ... (+12 more of the same pattern) |
| Current textures | `assets/starhaven/textures/block/odyssey_sign_bridge.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_back.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_navigation.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_comms.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_lab.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_medical.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_quarters.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_galley.png` 16x16 ... (+11 more of the same pattern) |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x14x1 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | none |
| Selection shape | box 1,1,15 to 15,15,16 |
| Visible components | navy plate, coloured top band per room family, white pictogram |
| Inputs / outputs | right-click / sneak-right-click |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json (18 models); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (SignBlock, box 1,1,15-15,15,16, noCollission)` |
| Technical limitations | Pictograms are 16x16: one per room value |
| Recommended visual direction | Keep; reference for all ship signage. |
| Animation | interaction - see [symbol change](ANIMATIONS_MACHINES_B.md#starhaven:odyssey_sign) |

<a id="starhaven:odyssey_arrow_sign"></a>

### starhaven:odyssey_arrow_sign

| Field | Specification |
|---|---|
| Display name / id | Odyssey Arrow Sign - `starhaven:odyssey_arrow_sign` (block) |
| Priority / status | **low** / **ok_reference** |
| Gameplay purpose | Direction sign; sneak-right-click turns the arrow (up/right/down/left). No collision. |
| Block states | facing, arrow (up/right/down/left). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_arrow_sign_up.json`, `assets/starhaven/models/block/odyssey_arrow_sign_right.json`, `assets/starhaven/models/block/odyssey_arrow_sign_down.json`, `assets/starhaven/models/block/odyssey_arrow_sign_left.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_arrow.png` 16x16, `assets/starhaven/textures/block/odyssey_sign_back.png` 16x16 |
| Required replacement paths | none - keep the current files |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x14x1 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | none |
| Selection shape | box 1,1,15 to 15,15,16 |
| Visible components | navy plate, white arrow |
| Inputs / outputs | sneak-right-click: turn |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | Keep the current 16x16 textures and model (style reference); nothing to deliver. |
| Rendering today | baked_json (4 models); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (ArrowSignBlock)` |
| Technical limitations | none |
| Recommended visual direction | Keep. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_conduit"></a>

### starhaven:odyssey_conduit

| Field | Specification |
|---|---|
| Display name / id | Odyssey Conduit - `starhaven:odyssey_conduit` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Decorative cable/pipe bundle (any axis) that also carries power and oxygen; links decks, runs lines along walls. |
| Block states | axis (x/y/z). Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_conduit.json`, `assets/starhaven/models/block/odyssey_conduit_horizontal.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_conduit_side.png` 16x16, `assets/starhaven/textures/block/odyssey_conduit_end.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_conduit/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_conduit_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/odyssey_conduit.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_conduit.json -> parent starhaven:block/machine/odyssey_conduit/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | `axis` x/y/z like a log: model it along Y; the game rotates it for X and Z. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | bundle of colour-coded pipes (orange power, blue O2, teal data) in a graphite tray; clamps every 8 px |
| Inputs / outputs | conducts power and oxygen |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/odyssey_conduit/odyssey_conduit.bbmodel`, `incoming/odyssey_conduit/odyssey_conduit.json`, `incoming/odyssey_conduit/odyssey_conduit_0.png`, `incoming/odyssey_conduit/odyssey_conduit_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (ConduitBlock)` |
| Technical limitations | Full cube (it is a conductor that players tile) |
| Recommended visual direction | Real pipes in relief (2-3 px) inside a tray rather than painted stripes. |
| Animation | static (no animation) |

<a id="starhaven:odyssey_hangar_field"></a>

### starhaven:odyssey_hangar_field

| Field | Specification |
|---|---|
| Display name / id | Hangar Field - `starhaven:odyssey_hangar_field` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Translucent membrane over the hangar bays: craft and riders pass, people on foot meet a solid surface. Protected structure (unbreakable, no drops; has an item for creative). |
| Block states | none. Block light: 10 constant. Item: yes |
| Current models | `assets/starhaven/models/block/odyssey_hangar_field.json` |
| Current textures | `assets/starhaven/textures/block/odyssey_hangar_field.png` 16x16 |
| Required replacement paths | same paths: assets/starhaven/textures/block/odyssey_hangar_field.png (models unchanged) |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube for a player on foot who is not riding; empty for everything else |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) outline; visual shape empty |
| Visible components | faint hex membrane |
| Inputs / outputs | none |
| Transparent parts | whole block |
| Emissive parts | membrane edges |
| Texture / model format | 16 px per block; 16x16 per face texture. Deliver as **java_block_model**: `incoming/odyssey_hangar_field/odyssey_hangar_field.png`, `incoming/odyssey_hangar_field/odyssey_hangar_field_anim.png (vertical frame strip, 16 px wide) + frame timing note` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (HangarFieldBlock)` |
| Technical limitations | Must stay very transparent: craft are seen through it |
| Recommended visual direction | Faint cyan hex field, brighter on cell edges, slow shimmer. |
| Animation | continuous - see [shimmer](ANIMATIONS_MACHINES_B.md#starhaven:odyssey_hangar_field) |

## Other functional and decorative assets

Navigation beacons and the deep-space set pieces (derelicts, Threshold Station, anomalies). The wreck building materials `derelict_hull`, `scorched_hull`, `livery_hull`, `rusted_grating`, `cracked_viewport`, `weathered_hull`, `weathered_panel`, `weathered_floor`, `salvage_debris` and `ember_rock` are fine tiling blocks and are skipped. Ancient ruin blocks (Stage 7E) are skipped: the building set is fine pixel art (docs/art/contact_sheet_stage7_ruins.png) and the ruin mechanisms reveal puzzle function, so any future remodel of them belongs in a spoiler spec, not here. Signs are in the ship-interior section (`odyssey_sign`, `odyssey_arrow_sign`, `berth_plaque`).

<a id="starhaven:survey_beacon"></a>

### starhaven:survey_beacon

| Field | Specification |
|---|---|
| Display name / id | Survey Beacon - `starhaven:survey_beacon` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Navigation beacon: mark a spot (deposit, site, the way home) with a name and a lamp colour (8 colours); shows on the HUD compass and the PDA map in its dimension. |
| Block states | none (name and colour live in the block entity, synced). Block light: 9 constant. Item: yes |
| Current models | `assets/starhaven/models/block/survey_beacon.json` |
| Current textures | `assets/starhaven/textures/block/survey_beacon.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/survey_beacon/body.json`<br>`assets/starhaven/textures/block/machine/survey_beacon_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/survey_beacon_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/survey_beacon.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/survey_beacon.json -> parent starhaven:block/machine/survey_beacon/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 6x14x6 model px; model x/z 6-10, y 0.4-14 |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 5,0,5 to 11,14,11 |
| Selection shape | same |
| Visible components | spike/foot driven into the ground (tripod legs); slim mast; hero: lamp head (colour = tintindex 0); small solar collar |
| Inputs / outputs | right-click: rename / recolour |
| Transparent parts | lamp lens |
| Emissive parts | lamp head, tinted by the colour provider (tintindex 0 on the lamp faces only) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/survey_beacon/survey_beacon.bbmodel`, `incoming/survey_beacon/survey_beacon.json`, `incoming/survey_beacon/survey_beacon_0.png`, `incoming/survey_beacon/survey_beacon_preview.png`, `incoming/survey_beacon/survey_beacon_lamp.png (animated strip)` |
| Rendering today | baked_json (cutout) + block colour provider (tintindex 0); generator `tools/art/generate_textures_stage3.py (8 elements)`; code `com/starhaven/explore/SurveyBeaconBlock.java (box 5,0,5-11,14,11)`, `com/starhaven/explore/SurveyBeaconBlockEntity.java`, `com/starhaven/client/StarhavenClient.java (colour provider)` |
| Technical limitations | Colours: 2FB3A6, F2922E, 6FD2E8, E0E64A, E8506A, 9C7BFF, 7FD06A, F2F4F6 multiply the lamp texture: draw the lamp in light greys so every colour reads |
| Recommended visual direction | Field marker stake: white mast with orange tape, folding tripod feet, a bright lamp head. |
| Animation | continuous - see [lamp blink](ANIMATIONS_MACHINES_B.md#starhaven:survey_beacon) |

<a id="starhaven:broken_machinery"></a>

### starhaven:broken_machinery

| Field | Specification |
|---|---|
| Display name / id | Broken Machinery - `starhaven:broken_machinery` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Wreck material from derelicts (mined, obtainable): smashed machine housing. |
| Block states | none. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/broken_machinery.json` |
| Current textures | `assets/starhaven/textures/block/broken_machinery.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/broken_machinery/body.json`<br>`assets/starhaven/textures/block/machine/broken_machinery_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/broken_machinery.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/broken_machinery.json -> parent starhaven:block/machine/broken_machinery/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) (keep: it is also a building block) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | torn-open housing showing a gear/flywheel and cut pipes; bent cover panel; scorch marks |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/broken_machinery/broken_machinery.bbmodel`, `incoming/broken_machinery/broken_machinery.json`, `incoming/broken_machinery/broken_machinery_0.png`, `incoming/broken_machinery/broken_machinery_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Not facing; looks right from all sides; full collision |
| Recommended visual direction | Per STAGE7_MACHINE_MODELS: a shaped broken version of the machines (bent panels, open covers). Use real geometry inside the cube outline (recesses up to 4 px deep) while keeping the outer silhouette mostly cubic. |
| Animation | static (no animation) |

<a id="starhaven:dead_console"></a>

### starhaven:dead_console

| Field | Specification |
|---|---|
| Display name / id | Dead Console - `starhaven:dead_console` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Wreck material: a dark, burnt-out console from derelicts (mined, obtainable). |
| Block states | facing. Block light: none. Item: yes |
| Current models | `assets/starhaven/models/block/dead_console.json` |
| Current textures | `assets/starhaven/textures/block/dead_console_front.png` 16x16, `assets/starhaven/textures/block/dead_console_side.png` 16x16, `assets/starhaven/textures/block/dead_console_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/dead_console/body.json`<br>`assets/starhaven/textures/block/machine/dead_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/dead_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/dead_console.json -> parent starhaven:block/machine/dead_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | console with a cracked dark screen; missing keys; hanging cable |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/dead_console/dead_console.bbmodel`, `incoming/dead_console/dead_console.json`, `incoming/dead_console/dead_console_0.png`, `incoming/dead_console/dead_console_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java (Facing)` |
| Technical limitations | Full collision |
| Recommended visual direction | The same console family as the Odyssey Console, burnt and cracked: sloped top in geometry, dark screen with one cyan crack reflection. |
| Animation | static (no animation) |

<a id="starhaven:leaking_reactor_core"></a>

### starhaven:leaking_reactor_core

| Field | Specification |
|---|---|
| Display name / id | Leaking Reactor Core - `starhaven:leaking_reactor_core` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Threshold Station hazard: a cracked reactor core; within its radius the radiation dose rises (shielding reduces it); cannot be removed. Fixture: no item, unbreakable. |
| Block states | active (exists via the Emitter base; never set by the reactor - always false). Block light: 10 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/leaking_reactor_core.json` |
| Current textures | `assets/starhaven/textures/block/leaking_reactor_core.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/leaking_reactor_core/body.json`<br>`assets/starhaven/textures/block/machine/leaking_reactor_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/leaking_reactor_core_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/leaking_reactor_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | hero: cracked containment column with sickly green glow leaking through fractures; buckled magnet rings; warning trefoil plates; drips of coolant |
| Inputs / outputs | none |
| Transparent parts | cracked glass (tint 10) |
| Emissive parts | green glow in cracks (always) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/leaking_reactor_core/leaking_reactor_core.bbmodel`, `incoming/leaking_reactor_core/leaking_reactor_core.json`, `incoming/leaking_reactor_core/leaking_reactor_core_0.png`, `incoming/leaking_reactor_core/leaking_reactor_core_preview.png`, `incoming/leaking_reactor_core/leaking_reactor_core_cracks.png (animated strip)` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (ReactorBlock)`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | No useful state for animation |
| Recommended visual direction | The Odyssey Reactor gone wrong: same column language, green instead of orange, cracked. |
| Animation | continuous - see [leak flicker](ANIMATIONS_MACHINES_B.md#starhaven:leaking_reactor_core) |

<a id="starhaven:cryo_pod"></a>

### starhaven:cryo_pod

| Field | Specification |
|---|---|
| Display name / id | Cryo Pod - `starhaven:cryo_pod` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | Wreck material from the derelicts (mined, obtainable): an empty frosted cryo pod; snowflake particles drift up. |
| Block states | facing. Block light: 3 constant. Item: yes |
| Current models | `assets/starhaven/models/block/cryo_pod.json` |
| Current textures | `assets/starhaven/textures/block/cryo_pod_front.png` 16x16, `assets/starhaven/textures/block/cryo_pod_side.png` 16x16, `assets/starhaven/textures/block/cryo_pod_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/cryo_pod/body.json`<br>`assets/starhaven/textures/block/machine/cryo_pod_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/cryo_pod.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/cryo_pod.json -> parent starhaven:block/machine/cryo_pod/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; upright pod; a 1x2x1 version needs a part block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | upright capsule with a frosted window (empty inside); base with dead status lamps; frost on the rim |
| Inputs / outputs | none |
| Transparent parts | frosted window (tint 8) |
| Emissive parts | faint blue interior light (light 3) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/cryo_pod/cryo_pod.bbmodel`, `incoming/cryo_pod/cryo_pod.json`, `incoming/cryo_pod/cryo_pod_0.png`, `incoming/cryo_pod/cryo_pod_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java (Facing, animateTick snowflakes)` |
| Technical limitations | Keep it empty: no figure inside |
| Recommended visual direction | White capsule, ice-blue frost, a dim blue interior; eerie but not gory. |
| Animation | static (no animation) |

<a id="starhaven:ship_log"></a>

### starhaven:ship_log

| Field | Specification |
|---|---|
| Display name / id | Ship's Log Terminal - `starhaven:ship_log` (block) |
| Priority / status | **medium** / **needs_new** |
| Gameplay purpose | A derelict's or station's log terminal on its last cell: right-click to read its record (one of 21; 10 for the advancement). Fixture: no item, unbreakable. |
| Block states | facing, log (0-20). Block light: 4 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/ship_log.json` |
| Current textures | `assets/starhaven/textures/block/ship_log_front.png` 16x16, `assets/starhaven/textures/block/dead_console_side.png` 16x16, `assets/starhaven/textures/block/dead_console_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/ship_log/body.json`<br>`assets/starhaven/textures/block/machine/ship_log_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_log_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/ship_log.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | console body like the Dead Console but alive; amber text screen with a blinking cursor; dying battery lamp |
| Inputs / outputs | right-click: read |
| Transparent parts | none |
| Emissive parts | screen (amber) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/ship_log/ship_log.bbmodel`, `incoming/ship_log/ship_log.json`, `incoming/ship_log/ship_log_0.png`, `incoming/ship_log/ship_log_preview.png`, `incoming/ship_log/ship_log_screen.png (animated strip)` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/ShipLog.java` |
| Technical limitations | log value has no visual |
| Recommended visual direction | Must invite a click amid dark wrecks: amber screen glow, one blinking cursor. |
| Animation | continuous - see [cursor blink](ANIMATIONS_MACHINES_B.md#starhaven:ship_log) |

<a id="starhaven:emergency_light"></a>

### starhaven:emergency_light

| Field | Specification |
|---|---|
| Display name / id | Emergency Light - `starhaven:emergency_light` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Dim red battery-backed light still burning in the dark (light 6); wreck material (obtainable). |
| Block states | none. Block light: 6 constant. Item: yes |
| Current models | `assets/starhaven/models/block/emergency_light.json` |
| Current textures | `assets/starhaven/textures/block/emergency_light.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/emergency_light/body.json`<br>`assets/starhaven/textures/block/machine/emergency_light_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/emergency_light_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/emergency_light.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/emergency_light.json -> parent starhaven:block/machine/emergency_light/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | caged red lamp set into a hull panel |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | red lamp |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/emergency_light/emergency_light.bbmodel`, `incoming/emergency_light/emergency_light.json`, `incoming/emergency_light/emergency_light_0.png`, `incoming/emergency_light/emergency_light_preview.png`, `incoming/emergency_light/emergency_light_lamp.png (animated strip)` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Full cube (wall block) |
| Recommended visual direction | Caged lamp in relief within the cube outline. |
| Animation | continuous - see [flicker](ANIMATIONS_MACHINES_B.md#starhaven:emergency_light) |

<a id="starhaven:hull_breach"></a>

### starhaven:hull_breach

| Field | Specification |
|---|---|
| Display name / id | Hull Breach - `starhaven:hull_breach` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Threshold Station hazard: a torn wall that drags you towards it; sealed for good with a Structural Panel. Fixture: no item, unbreakable. |
| Block states | active (unused: always false). Block light: none. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/hull_breach.json` |
| Current textures | `assets/starhaven/textures/block/hull_breach.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/hull_breach/body.json`<br>`assets/starhaven/textures/block/machine/hull_breach_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/blockstates/hull_breach.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | petalled torn metal around a black hole into space; frayed insulation |
| Inputs / outputs | use a Structural Panel: seal |
| Transparent parts | none |
| Emissive parts | none |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/hull_breach/hull_breach.bbmodel`, `incoming/hull_breach/hull_breach.json`, `incoming/hull_breach/hull_breach_0.png`, `incoming/hull_breach/hull_breach_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (BreachBlock)` |
| Technical limitations | Full cube; outflow is particles (server) |
| Recommended visual direction | Torn-outward petals in relief (1-3 px) around a dark centre. |
| Animation | static (no animation) |

<a id="starhaven:arc_conduit"></a>

### starhaven:arc_conduit

| Field | Specification |
|---|---|
| Display name / id | Arcing Conduit - `starhaven:arc_conduit` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Threshold Station hazard: every 100 ticks it crackles for 30 ticks (glow, sparks) then discharges 3 damage nearby; a pickaxe takes it apart between discharges (drops salvage). |
| Block states | active (true during warning and discharge). Block light: 12 when active, 4 otherwise. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/arc_conduit.json`, `assets/starhaven/models/block/arc_conduit_active.json` |
| Current textures | `assets/starhaven/textures/block/arc_conduit.png` 16x16, `assets/starhaven/textures/block/arc_conduit_active.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/arc_conduit/body.json`<br>`assets/starhaven/models/block/machine/arc_conduit/{active}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/arc_conduit_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/arc_conduit_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/arc_conduit.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | broken cable trunk with exposed copper ends; arc gap |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | arc (active only) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/arc_conduit/arc_conduit.bbmodel`, `incoming/arc_conduit/arc_conduit.json`, `incoming/arc_conduit/arc_conduit_0.png`, `incoming/arc_conduit/arc_conduit_preview.png`, `incoming/arc_conduit/arc_conduit_state_active.png (animated strip)` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (ArcBlock)`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Full cube |
| Recommended visual direction | Readable warning: inactive = dark copper ends; active = blue-white arc across the gap. |
| Animation | environment - see [arc](ANIMATIONS_MACHINES_B.md#starhaven:arc_conduit) |

<a id="starhaven:gravity_eddy"></a>

### starhaven:gravity_eddy

| Field | Specification |
|---|---|
| Display name / id | Gravity Eddy - `starhaven:gravity_eddy` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Deep-space scientific anomaly (Outer Belt Graveyard; loose things within 12 blocks circle it, harder in surges). Fixture: no item, unbreakable. |
| Block states | active (true for the first 100 ticks of each 400-tick cycle; each block has its own phase). Block light: 9 active / 5. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/gravity_eddy.json`, `assets/starhaven/models/block/gravity_eddy_active.json` |
| Current textures | `assets/starhaven/textures/block/gravity_eddy.png` 16x16, `assets/starhaven/textures/block/gravity_eddy_active.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/gravity_eddy/body.json`<br>`assets/starhaven/models/block/machine/gravity_eddy/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/gravity_eddy_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/gravity_eddy_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/gravity_eddy.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | knot of bent space: violet spiral lens |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/gravity_eddy/gravity_eddy.bbmodel`, `incoming/gravity_eddy/gravity_eddy.json`, `incoming/gravity_eddy/gravity_eddy_0.png`, `incoming/gravity_eddy/gravity_eddy_preview.png`, `incoming/gravity_eddy/gravity_eddy_core.png (animated strip)` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: knot of bent space: violet spiral lens; quiet idle state, unmistakable active state. |
| Animation | environment - see [active phase, idle drift](ANIMATIONS_MACHINES_B.md#starhaven:gravity_eddy) |

<a id="starhaven:plasma_lattice"></a>

### starhaven:plasma_lattice

| Field | Specification |
|---|---|
| Display name / id | Plasma Lattice - `starhaven:plasma_lattice` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Deep-space scientific anomaly (Ember Nebula; discharges a harmless static glow within 4 blocks; scan during a discharge). Fixture: no item, unbreakable. |
| Block states | active (true for the first 40 ticks of each 240-tick cycle; each block has its own phase). Block light: 15 active / 5. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/plasma_lattice.json`, `assets/starhaven/models/block/plasma_lattice_active.json` |
| Current textures | `assets/starhaven/textures/block/plasma_lattice.png` 16x16, `assets/starhaven/textures/block/plasma_lattice_active.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/plasma_lattice/body.json`<br>`assets/starhaven/models/block/machine/plasma_lattice/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/plasma_lattice_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/plasma_lattice_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/plasma_lattice.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | frame of ionised orange filaments around a hot node |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/plasma_lattice/plasma_lattice.bbmodel`, `incoming/plasma_lattice/plasma_lattice.json`, `incoming/plasma_lattice/plasma_lattice_0.png`, `incoming/plasma_lattice/plasma_lattice_preview.png`, `incoming/plasma_lattice/plasma_lattice_core.png (animated strip)` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: frame of ionised orange filaments around a hot node; quiet idle state, unmistakable active state. |
| Animation | environment - see [active phase, idle drift](ANIMATIONS_MACHINES_B.md#starhaven:plasma_lattice) |

<a id="starhaven:signal_source"></a>

### starhaven:signal_source

| Field | Specification |
|---|---|
| Display name / id | Signal Source - `starhaven:signal_source` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Deep-space scientific anomaly (Threshold Station comms mast repeating a signal; bursts heard within 24 blocks; scan while it transmits). Fixture: no item, unbreakable. |
| Block states | active (true for the first 60 ticks of each 300-tick cycle; each block has its own phase). Block light: 11 active / 3. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/signal_source.json`, `assets/starhaven/models/block/signal_source_active.json` |
| Current textures | `assets/starhaven/textures/block/signal_source.png` 16x16, `assets/starhaven/textures/block/signal_source_active.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/signal_source/body.json`<br>`assets/starhaven/models/block/machine/signal_source/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/signal_source_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/signal_source_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/signal_source.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | cyan concentric emitter rings |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/signal_source/signal_source.bbmodel`, `incoming/signal_source/signal_source.json`, `incoming/signal_source/signal_source_0.png`, `incoming/signal_source/signal_source_preview.png`, `incoming/signal_source/signal_source_core.png (animated strip)` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: cyan concentric emitter rings; quiet idle state, unmistakable active state. |
| Animation | environment - see [active phase, idle drift](ANIMATIONS_MACHINES_B.md#starhaven:signal_source) |

<a id="starhaven:strange_object"></a>

### starhaven:strange_object

| Field | Specification |
|---|---|
| Display name / id | Strange Object - `starhaven:strange_object` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Deep-space scientific anomaly (above Corvane near the ark; while awake time runs slow within 6 blocks; answers the scanner only while awake). Fixture: no item, unbreakable. |
| Block states | active (true for the first 120 ticks of each 600-tick cycle; each block has its own phase). Block light: 7 active / 2. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/strange_object.json`, `assets/starhaven/models/block/strange_object_active.json` |
| Current textures | `assets/starhaven/textures/block/strange_object.png` 16x16, `assets/starhaven/textures/block/strange_object_active.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/strange_object/body.json`<br>`assets/starhaven/models/block/machine/strange_object/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/strange_object_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/strange_object_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/strange_object.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | smooth lightless ovoid with a faint violet seam |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/strange_object/strange_object.bbmodel`, `incoming/strange_object/strange_object.json`, `incoming/strange_object/strange_object_0.png`, `incoming/strange_object/strange_object_preview.png`, `incoming/strange_object/strange_object_core.png (animated strip)` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: smooth lightless ovoid with a faint violet seam; quiet idle state, unmistakable active state. |
| Animation | environment - see [active phase, idle drift](ANIMATIONS_MACHINES_B.md#starhaven:strange_object) |

<a id="starhaven:tidal_buoy"></a>

### starhaven:tidal_buoy

| Field | Specification |
|---|---|
| Display name / id | Tidal Warning Buoy - `starhaven:tidal_buoy` (block) |
| Priority / status | **low** / **needs_new** |
| Gameplay purpose | Red warning buoy on the edge of Erebus' tidal zone (light 12). Fixture: no item, unbreakable. |
| Block states | none. Block light: 12 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/tidal_buoy.json` |
| Current textures | `assets/starhaven/textures/block/tidal_buoy.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/tidal_buoy/body.json`<br>`assets/starhaven/textures/block/machine/tidal_buoy_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/tidal_buoy_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/tidal_buoy.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 12x16x12 model px; recommended shaped buoy inside the cell |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Visible components | red/white banded body; flashing lamp on top; antenna |
| Inputs / outputs | none |
| Transparent parts | lamp lens |
| Emissive parts | lamp |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/tidal_buoy/tidal_buoy.bbmodel`, `incoming/tidal_buoy/tidal_buoy.json`, `incoming/tidal_buoy/tidal_buoy_0.png`, `incoming/tidal_buoy/tidal_buoy_preview.png`, `incoming/tidal_buoy/tidal_buoy_lamp.png (animated strip)` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Floats in space: must look right from below |
| Recommended visual direction | Space buoy: banded capsule with a top strobe and a whip antenna. |
| Animation | continuous - see [strobe](ANIMATIONS_MACHINES_B.md#starhaven:tidal_buoy) |

<a id="starhaven:gravity_well_core"></a>

### starhaven:gravity_well_core

| Field | Specification |
|---|---|
| Display name / id | Gravity Well Core - `starhaven:gravity_well_core` (block) |
| Priority / status | **low** / **needs_improvement** |
| Gameplay purpose | Umbra (Nyx) gravity well: a glowing core whose upright cylinder above is a zone of weak gravity; violet motes rise through the column. Obtainable (has an item). |
| Block states | none. Block light: 15 constant. Item: yes |
| Current models | `assets/starhaven/models/block/gravity_well_core.json` |
| Current textures | `assets/starhaven/textures/block/gravity_well_core_top.png` 16x16, `assets/starhaven/textures/block/gravity_well_core_side.png` 16x16, `assets/starhaven/textures/block/umbra_stone.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/gravity_well_core/body.json`<br>`assets/starhaven/textures/block/machine/gravity_well_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/gravity_well_core_<group>.png + .png.mcmeta (animated textures)`<br>`assets/starhaven/blockstates/gravity_well_core.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/gravity_well_core.json -> parent starhaven:block/machine/gravity_well_core/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | umbra stone shell; glowing violet core on the top face; radial cracks |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | core |
| Texture / model format | 16 px per block; 64x64 texture pages (UV islands), several pages allowed. Deliver as **java_block_model**: `incoming/gravity_well_core/gravity_well_core.bbmodel`, `incoming/gravity_well_core/gravity_well_core.json`, `incoming/gravity_well_core/gravity_well_core_0.png`, `incoming/gravity_well_core/gravity_well_core_preview.png`, `incoming/gravity_well_core/gravity_well_core_core.png (animated strip)` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_textures_stage6_nyx.py`; code `com/starhaven/nyx/GravityWells.java (CoreBlock)`, `com/starhaven/nyx/NyxBlocks.java` |
| Technical limitations | Natural terrain feature: keep the outside stone |
| Recommended visual direction | Stone block with a recessed glowing violet core on top. |
| Animation | continuous - see [core pulse](ANIMATIONS_MACHINES_B.md#starhaven:gravity_well_core) |
