# Starhaven — machine and block asset specifications

Machines, multi-blocks, habitat/station/ship-interior equipment and decorative blocks, one `### starhaven:<id>`
section each (stable anchors: `make_batch.py` cuts a batch's sections by them). Assembled from the two machine
spec workstreams (ASSETS-MACHINES-A: power, storage, oxygen, industry, extraction, manufacturing, agriculture;
ASSETS-MACHINES-B: science, habitat, station, ship interior, other); every fact was read from the code. Animation
details for each section: [`ANIMATION_SPECIFICATIONS.md`](ANIMATION_SPECIFICATIONS.md) (same anchors). The
binding technical rules are [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); every batch carries them.
Machine-readable: `docs/assets/manifest/machines_a.json`, `machines_b.json` → `asset_manifest.json`.

Two table layouts appear (A: power … agriculture; B: science … other). They hold the same facts: purpose, block
states, current files, size, orientation, collision, components, I/O, transparent and emissive parts, delivery,
limitations and direction.

## Conventions for every machine batch

<!-- batch:shared:start -->
### Machine conventions (every machine and decorative block)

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
<!-- batch:shared:end -->

## Index

| id | name | category | priority | status | format | animated |
|---|---|---|---|---|---|---|
| [`starhaven:solar_panel`](#starhaven:solar_panel) | Solar Panel | power_generation | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:advanced_solar_panel`](#starhaven:advanced_solar_panel) | Advanced Solar Panel | power_generation | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:fuel_cell_generator`](#starhaven:fuel_cell_generator) | Fuel Cell Generator | power_generation | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:vent_generator`](#starhaven:vent_generator) | Hydrothermal Vent Generator | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:geothermal_generator`](#starhaven:geothermal_generator) | Geothermal Generator | power_generation | medium | needs_new | `java_block_model` | yes |
| [`starhaven:wind_turbine`](#starhaven:wind_turbine) | Wind Turbine | power_generation | high | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:wind_turbine_part`](#starhaven:wind_turbine_part) | Wind Turbine (part cells) | power_generation | high | needs_improvement | `java_block_model` | — |
| [`starhaven:geyser_tap`](#starhaven:geyser_tap) | Geyser Tap | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:tidal_generator`](#starhaven:tidal_generator) | Tidal Generator | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:updraft_turbine`](#starhaven:updraft_turbine) | Updraft Turbine | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:wave_generator`](#starhaven:wave_generator) | Wave Generator | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:lightning_harvester`](#starhaven:lightning_harvester) | Lightning Harvester | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:fissure_tap`](#starhaven:fissure_tap) | Fissure Tap | power_generation | medium | needs_new | `java_block_model` | yes |
| [`starhaven:gravimetric_generator`](#starhaven:gravimetric_generator) | Gravimetric Generator | power_generation | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:fusion_reactor`](#starhaven:fusion_reactor) | Fusion Reactor | power_generation | high | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:fusion_reactor_part`](#starhaven:fusion_reactor_part) | Fusion Reactor (part cells) | power_generation | high | needs_improvement | `java_block_model` | — |
| [`starhaven:battery`](#starhaven:battery) | Battery | energy_storage | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:battery_bank`](#starhaven:battery_bank) | Battery Bank | energy_storage | high | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:storm_capacitor`](#starhaven:storm_capacitor) | Storm Capacitor | energy_storage | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:power_cable`](#starhaven:power_cable) | Power Cable | energy_storage | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:vehicle_charging_pad`](#starhaven:vehicle_charging_pad) | Vehicle Charging Pad | energy_storage | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:oxygen_generator`](#starhaven:oxygen_generator) | Oxygen Generator | oxygen_life_support | high | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:oxygen_storage_tank`](#starhaven:oxygen_storage_tank) | Oxygen Storage Tank | oxygen_life_support | high | needs_new | `java_block_model` | yes |
| [`starhaven:large_oxygen_storage_tank`](#starhaven:large_oxygen_storage_tank) | Large Oxygen Storage Tank | oxygen_life_support | high | needs_new | `java_block_model` | yes |
| [`starhaven:oxygen_distributor`](#starhaven:oxygen_distributor) | Oxygen Distributor | oxygen_life_support | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:oxygen_refill_station`](#starhaven:oxygen_refill_station) | Suit Refill Station | oxygen_life_support | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:oxygen_pipe`](#starhaven:oxygen_pipe) | Oxygen Pipe | oxygen_life_support | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:water_extractor`](#starhaven:water_extractor) | Water Extractor | oxygen_life_support | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:atmospheric_processor`](#starhaven:atmospheric_processor) | Atmospheric Processor | oxygen_life_support | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:shelter_core`](#starhaven:shelter_core) | Shelter Core | oxygen_life_support | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:fuel_refinery`](#starhaven:fuel_refinery) | Fuel Refinery | industrial | high | needs_new | `java_block_model` | yes |
| [`starhaven:fuel_storage_tank`](#starhaven:fuel_storage_tank) | Fuel Storage Tank | industrial | high | needs_new | `java_block_model` | yes |
| [`starhaven:arc_furnace`](#starhaven:arc_furnace) | Arc Furnace | industrial | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:regolith_processor`](#starhaven:regolith_processor) | Regolith Processor | industrial | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:cryo_condenser`](#starhaven:cryo_condenser) | Cryo Condenser | industrial | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:deep_cryo_plant`](#starhaven:deep_cryo_plant) | Deep Cryo Plant | industrial | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:induction_furnace`](#starhaven:induction_furnace) | Induction Furnace | industrial | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:transfer_node`](#starhaven:transfer_node) | Transfer Node | industrial | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:sorting_hub`](#starhaven:sorting_hub) | Sorting Hub | industrial | medium | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:storage_vault`](#starhaven:storage_vault) | Storage Vault | industrial | medium | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:asteroid_drill`](#starhaven:asteroid_drill) | Asteroid Drill | resource_extraction | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:methane_harvester`](#starhaven:methane_harvester) | Methane Harvester | resource_extraction | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:atmospheric_collector`](#starhaven:atmospheric_collector) | Atmospheric Collector | resource_extraction | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:deep_drill`](#starhaven:deep_drill) | Deep Drill | resource_extraction | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:nebula_gas_collector`](#starhaven:nebula_gas_collector) | Nebula Gas Collector | resource_extraction | low | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:orbital_collector`](#starhaven:orbital_collector) | Orbital Collector | resource_extraction | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:excavator`](#starhaven:excavator) | Excavator | resource_extraction | medium | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:fabricator`](#starhaven:fabricator) | Fabricator | manufacturing | high | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:auto_fabricator`](#starhaven:auto_fabricator) | Auto-Fabricator | manufacturing | medium | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:orbital_crystallizer`](#starhaven:orbital_crystallizer) | Orbital Crystallizer | manufacturing | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:hydroponic_tray`](#starhaven:hydroponic_tray) | Hydroponic Tray | agriculture_cooking | high | needs_improvement | `java_block_model` | yes |
| [`starhaven:galley`](#starhaven:galley) | Galley | agriculture_cooking | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:crop_harvester`](#starhaven:crop_harvester) | Crop Harvester | agriculture_cooking | medium | needs_improvement | `bbmodel_block_animated` | yes |
| [`starhaven:research_station`](#starhaven:research_station) | Research Station | science | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:survey_scanner`](#starhaven:survey_scanner) | Orbital Survey Scanner | science | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:deep_space_observatory`](#starhaven:deep_space_observatory) | Deep-Space Observatory | science | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:deep_space_relay`](#starhaven:deep_space_relay) | Deep-Space Relay | science | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:interstellar_nav_array`](#starhaven:interstellar_nav_array) | Interstellar Navigation Array | science | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:horizon_array`](#starhaven:horizon_array) | Horizon Array | science | medium | needs_new | `java_block_model` | yes |
| [`starhaven:telescope`](#starhaven:telescope) | Telescope | science | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:lab_bench`](#starhaven:lab_bench) | Lab Bench | science | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:data_terminal`](#starhaven:data_terminal) | Data Terminal (abandoned site) | science | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:project_console`](#starhaven:project_console) | Project Console | science | medium | needs_new | `java_block_model` | yes |
| [`starhaven:atmosphere_controller`](#starhaven:atmosphere_controller) | Atmosphere Controller | habitat_component | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:habitat_hull`](#starhaven:habitat_hull) | Habitat Hull (prefab module family) | habitat_component | low | ok_reference | `java_block_model` | — |
| [`starhaven:habitat_port`](#starhaven:habitat_port) | Habitat Port | habitat_component | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:airlock_door`](#starhaven:airlock_door) | Airlock Door (prefab module) | habitat_component | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:habitat_elevator`](#starhaven:habitat_elevator) | Elevator Pad | habitat_component | medium | needs_new | `java_block_model` | yes |
| [`starhaven:hull_panel`](#starhaven:hull_panel) | Hull Panel | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:floor_panel`](#starhaven:floor_panel) | Floor Panel | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:ceiling_panel`](#starhaven:ceiling_panel) | Ceiling Panel | habitat_component | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:structural_frame`](#starhaven:structural_frame) | Structural Frame | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:pressure_window`](#starhaven:pressure_window) | Pressure Window | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:airlock_hatch`](#starhaven:airlock_hatch) | Airlock Hatch | habitat_component | high | needs_new | `java_block_model` | yes |
| [`starhaven:storage_cabinet`](#starhaven:storage_cabinet) | Storage Cabinet | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:science_desk`](#starhaven:science_desk) | Science Desk | habitat_component | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:display_case`](#starhaven:display_case) | Display Case | habitat_component | low | ok_reference | `java_block_model` | yes |
| [`starhaven:bunk`](#starhaven:bunk) | Bunk | habitat_component | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:chair`](#starhaven:chair) | Chair | habitat_component | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:table`](#starhaven:table) | Table | habitat_component | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:locker`](#starhaven:locker) | Locker | habitat_component | medium | needs_new | `java_block_model` | — |
| [`starhaven:equipment_rack`](#starhaven:equipment_rack) | Equipment Rack | habitat_component | medium | needs_new | `java_block_model` | — |
| [`starhaven:wall_lamp`](#starhaven:wall_lamp) | Wall Lamp | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:status_display`](#starhaven:status_display) | Status Display | habitat_component | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:shelter_wall`](#starhaven:shelter_wall) | Emergency Shelter Wall | habitat_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:docking_port`](#starhaven:docking_port) | Docking Port | station_component | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:landing_pad`](#starhaven:landing_pad) | Landing Pad | station_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:landing_pad_marking`](#starhaven:landing_pad_marking) | Landing Pad Marking | station_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:landing_light`](#starhaven:landing_light) | Landing Light | station_component | medium | needs_new | `java_block_model` | yes |
| [`starhaven:shipyard_console`](#starhaven:shipyard_console) | Shipyard Console | station_component | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:flagship_yard`](#starhaven:flagship_yard) | Flagship Yard | station_component | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:hub_console`](#starhaven:hub_console) | Hub Console | station_component | medium | needs_new | `java_block_model` | yes |
| [`starhaven:garage_console`](#starhaven:garage_console) | Garage Console | station_component | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_reactor`](#starhaven:odyssey_reactor) | Odyssey Reactor | ship_interior | high | needs_new | `java_block_model` | yes |
| [`starhaven:ship_power_tap`](#starhaven:ship_power_tap) | Ship Power Tap | ship_interior | medium | needs_new | `java_block_model` | yes |
| [`starhaven:life_support_core`](#starhaven:life_support_core) | Life Support Core | ship_interior | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:ship_oxygen_tap`](#starhaven:ship_oxygen_tap) | Ship Oxygen Tap | ship_interior | medium | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:helm_console`](#starhaven:helm_console) | Helm Console | ship_interior | high | needs_new | `java_block_model` | yes |
| [`starhaven:engineering_console`](#starhaven:engineering_console) | Engineering Console | ship_interior | high | needs_new | `java_block_model` | yes |
| [`starhaven:vessel_hatch`](#starhaven:vessel_hatch) | Vessel Hatch | ship_interior | medium | needs_new | `java_block_model` | — |
| [`starhaven:vessel_hull`](#starhaven:vessel_hull) | Vessel Hull (Wayfarer interior) | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:vessel_floor`](#starhaven:vessel_floor) | Vessel Floor (Wayfarer interior) | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:vessel_window`](#starhaven:vessel_window) | Vessel Window (Wayfarer interior) | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:vessel_light`](#starhaven:vessel_light) | Vessel Light (Wayfarer interior) | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:nav_table`](#starhaven:nav_table) | Navigation Table | ship_interior | high | needs_new | `bbmodel_block_animated` | yes |
| [`starhaven:comms_console`](#starhaven:comms_console) | Comms Console | ship_interior | medium | needs_new | `java_block_model` | yes |
| [`starhaven:medical_station`](#starhaven:medical_station) | Medical Station | ship_interior | medium | needs_new | `java_block_model` | yes |
| [`starhaven:berth_plaque`](#starhaven:berth_plaque) | Berth Plaque | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_console`](#starhaven:odyssey_console) | Odyssey Console | ship_interior | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:deck_map_terminal`](#starhaven:deck_map_terminal) | Deck Map Terminal | ship_interior | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:odyssey_captain_chair`](#starhaven:odyssey_captain_chair) | Captain's Chair | ship_interior | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_sofa`](#starhaven:odyssey_sofa) | Odyssey Sofa | ship_interior | medium | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_counter`](#starhaven:odyssey_counter) | Odyssey Counter | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_tank`](#starhaven:odyssey_tank) | Odyssey Tank | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_railing`](#starhaven:odyssey_railing) | Odyssey Railing | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_light_strip`](#starhaven:odyssey_light_strip) | Odyssey Light Strip | ship_interior | low | ok_reference | `java_block_model` | yes |
| [`starhaven:odyssey_ceiling_light`](#starhaven:odyssey_ceiling_light) | Odyssey Ceiling Light | ship_interior | low | ok_reference | `java_block_model` | — |
| [`starhaven:odyssey_sign`](#starhaven:odyssey_sign) | Odyssey Room Sign | ship_interior | low | ok_reference | `java_block_model` | yes |
| [`starhaven:odyssey_arrow_sign`](#starhaven:odyssey_arrow_sign) | Odyssey Arrow Sign | ship_interior | low | ok_reference | `java_block_model` | — |
| [`starhaven:odyssey_conduit`](#starhaven:odyssey_conduit) | Odyssey Conduit | ship_interior | low | needs_improvement | `java_block_model` | — |
| [`starhaven:odyssey_hangar_field`](#starhaven:odyssey_hangar_field) | Hangar Field | ship_interior | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:survey_beacon`](#starhaven:survey_beacon) | Survey Beacon | other | medium | needs_improvement | `java_block_model` | yes |
| [`starhaven:broken_machinery`](#starhaven:broken_machinery) | Broken Machinery | other | medium | needs_new | `java_block_model` | — |
| [`starhaven:dead_console`](#starhaven:dead_console) | Dead Console | other | medium | needs_new | `java_block_model` | — |
| [`starhaven:leaking_reactor_core`](#starhaven:leaking_reactor_core) | Leaking Reactor Core | other | medium | needs_new | `java_block_model` | yes |
| [`starhaven:cryo_pod`](#starhaven:cryo_pod) | Cryo Pod | other | medium | needs_new | `java_block_model` | — |
| [`starhaven:ship_log`](#starhaven:ship_log) | Ship's Log Terminal | other | medium | needs_new | `java_block_model` | yes |
| [`starhaven:emergency_light`](#starhaven:emergency_light) | Emergency Light | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:hull_breach`](#starhaven:hull_breach) | Hull Breach | other | low | needs_improvement | `java_block_model` | — |
| [`starhaven:arc_conduit`](#starhaven:arc_conduit) | Arcing Conduit | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:gravity_eddy`](#starhaven:gravity_eddy) | Gravity Eddy | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:plasma_lattice`](#starhaven:plasma_lattice) | Plasma Lattice | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:signal_source`](#starhaven:signal_source) | Signal Source | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:strange_object`](#starhaven:strange_object) | Strange Object | other | low | needs_improvement | `java_block_model` | yes |
| [`starhaven:tidal_buoy`](#starhaven:tidal_buoy) | Tidal Warning Buoy | other | low | needs_new | `java_block_model` | yes |
| [`starhaven:gravity_well_core`](#starhaven:gravity_well_core) | Gravity Well Core | other | low | needs_improvement | `java_block_model` | yes |

**Not here:** ordinary building blocks and ores (fine as they are), crops and plants, greenhouse glass;
Odyssey interior decor that already looks right is kept as `ok_reference`; ancient-ruin and other spoiler
content is only in `docs/spoilers/assets/`.

## Power generation

<a id="starhaven:solar_panel"></a>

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
| Animation | static (no moving or changing parts) |
| Texture | 16 px/block, 64×64 atlas pages `solar_panel_<n>.png` |
| Deliver | format `java_block_model`, folder `solar_panel/`<br>• `solar_panel/solar_panel.bbmodel`<br>• `solar_panel/solar_panel.json`<br>• `solar_panel/solar_panel_0.png`<br>• `solar_panel/solar_panel_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/solar_panel/body.json`<br>• `assets/starhaven/textures/block/machine/solar_panel_<n>.png — texture refs starhaven:block/machine/solar_panel_<n>` |
| Limitations | • No facing and no lit/output state: the panel cannot show output or track the sun without new code (output sync).<br>• Placed in large arrays: keep triangle/quad count low (≤ 30 elements). |
| Visual direction | Clean white-framed photovoltaic tile with deep navy cells and a fine steel grid; reads as precision hardware, not a textured slab. |

<a id="starhaven:advanced_solar_panel"></a>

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
| Animation | static (no moving or changing parts) |
| Texture | 16 px/block, 64×64 atlas pages `advanced_solar_panel_<n>.png` |
| Deliver | format `java_block_model`, folder `advanced_solar_panel/`<br>• `advanced_solar_panel/advanced_solar_panel.bbmodel`<br>• `advanced_solar_panel/advanced_solar_panel.json`<br>• `advanced_solar_panel/advanced_solar_panel_0.png`<br>• `advanced_solar_panel/advanced_solar_panel_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/advanced_solar_panel/body.json`<br>• `assets/starhaven/textures/block/machine/advanced_solar_panel_<n>.png — texture refs starhaven:block/machine/advanced_solar_panel_<n>` |
| Limitations | • No facing/state, as the Solar Panel. |
| Visual direction | The premium sibling of the Solar Panel: same family frame, darker cells, brass and fins. |

<a id="starhaven:fuel_cell_generator"></a>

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
| Animation | processing — `cell_glow`, `exhaust_fan` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fuel_cell_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `fuel_cell_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `fuel_cell_generator/`<br>• `fuel_cell_generator/fuel_cell_generator.bbmodel`<br>• `fuel_cell_generator/fuel_cell_generator_0.png`<br>• `fuel_cell_generator/fuel_cell_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fuel_cell_generator/body.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/lit.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/fuel_cell_generator/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/fuel_cell_generator_<n>.png — texture refs starhaven:block/machine/fuel_cell_generator_<n>` |
| Limitations | • Block is not `noOcclusion()` today: any non-full model needs it set (our job).<br>• Burn progress is not synced (menu only). |
| Visual direction | Compact white power module with an honest, visible cell stack — a hydrogen fuel cell you could service. |

<a id="starhaven:vent_generator"></a>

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
| Animation | environment — `impeller` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:vent_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `vent_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `vent_generator/`<br>• `vent_generator/vent_generator.bbmodel`<br>• `vent_generator/vent_generator_0.png`<br>• `vent_generator/vent_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/vent_generator/body.json`<br>• `assets/starhaven/models/block/machine/vent_generator/lit.json`<br>• `assets/starhaven/models/block/machine/vent_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/vent_generator/ber_impeller.json`<br>• `assets/starhaven/textures/block/machine/vent_generator_<n>.png — texture refs starhaven:block/machine/vent_generator_<n>` |
| Limitations | • Not waterloggable (MachineBlock): the cell is dry, so open/negative space in the model shows air inside the sea. Keep the silhouette fairly solid or we add waterlogging (code).<br>• Not `noOcclusion()` today. |
| Visual direction | Rugged deep-sea hardware: white pressure housing, graphite stilts, orange guard bands, a visible impeller. |

<a id="starhaven:geothermal_generator"></a>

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
| Animation | powered — `core_heat` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:geothermal_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `geothermal_generator_<n>.png` |
| Deliver | format `java_block_model`, folder `geothermal_generator/`<br>• `geothermal_generator/geothermal_generator.bbmodel`<br>• `geothermal_generator/geothermal_generator.json`<br>• `geothermal_generator/geothermal_generator_0.png`<br>• `geothermal_generator/geothermal_generator_core_heat.png`<br>• `geothermal_generator/geothermal_generator_core_heat.png.mcmeta`<br>• `geothermal_generator/geothermal_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/geothermal_generator/body.json`<br>• `assets/starhaven/models/block/machine/geothermal_generator/lit.json`<br>• `assets/starhaven/models/block/machine/geothermal_generator/unlit.json`<br>• `assets/starhaven/textures/block/machine/geothermal_generator_<n>.png — texture refs starhaven:block/machine/geothermal_generator_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Industrial, heavy and hot: graphite fins and white cladding around an orange-glowing heart. |

<a id="starhaven:wind_turbine"></a>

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

<a id="starhaven:wind_turbine_part"></a>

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

<a id="starhaven:geyser_tap"></a>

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
| Animation | environment, level — `gauge_needle`, `eruption_kick` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:geyser_tap)) |
| Texture | 16 px/block, 64×64 atlas pages `geyser_tap_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `geyser_tap/`<br>• `geyser_tap/geyser_tap.bbmodel`<br>• `geyser_tap/geyser_tap_0.png`<br>• `geyser_tap/geyser_tap_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/geyser_tap/body.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/lit.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/unlit.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/ber_needle.json`<br>• `assets/starhaven/models/block/machine/geyser_tap/ber_valve.json`<br>• `assets/starhaven/textures/block/machine/geyser_tap_<n>.png — texture refs starhaven:block/machine/geyser_tap_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Eruption plume particles come from the vent block itself and pass through the tap. |
| Visual direction | Cryo-industrial pressure equipment: white cap, graphite clamps, a big readable gauge, blue-white frost accents. |

<a id="starhaven:tidal_generator"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `drum` — BER |
| Animation | environment — `paddle_drum` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:tidal_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `tidal_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `tidal_generator/`<br>• `tidal_generator/tidal_generator.bbmodel`<br>• `tidal_generator/tidal_generator_0.png`<br>• `tidal_generator/tidal_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/tidal_generator/body.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/lit.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/tidal_generator/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/tidal_generator_<n>.png — texture refs starhaven:block/machine/tidal_generator_<n>` |
| Limitations | • Not waterloggable: the cell is dry inside the sea; an open frame shows an air pocket. Either keep the drum housing closed (a shrouded drum) or we add waterlogging (code). |
| Visual direction | Marine engineering: white gearbox pod, graphite frame, orange paddle tips, barnacle-free and clean. |

<a id="starhaven:updraft_turbine"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `fan` — BER |
| Animation | environment — `fan`, `streamers` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:updraft_turbine)) |
| Texture | 16 px/block, 64×64 atlas pages `updraft_turbine_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `updraft_turbine/`<br>• `updraft_turbine/updraft_turbine.bbmodel`<br>• `updraft_turbine/updraft_turbine_0.png`<br>• `updraft_turbine/updraft_turbine_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/updraft_turbine/body.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/lit.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/unlit.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/ber_fan.json`<br>• `assets/starhaven/models/block/machine/updraft_turbine/ber_streamers.json`<br>• `assets/starhaven/textures/block/machine/updraft_turbine_<n>.png — texture refs starhaven:block/machine/updraft_turbine_<n>` |
| Limitations | • Placed with air below: the underside is seen a lot — finish it. |
| Visual direction | Light airy sky-world tech: white cowling, pale teal accents, fluttering pennants. |

<a id="starhaven:wave_generator"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `arm` — BER: arm + float<br>• `ram` — BER: ram piston |
| Animation | environment — `bob` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:wave_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `wave_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `wave_generator/`<br>• `wave_generator/wave_generator.bbmodel`<br>• `wave_generator/wave_generator_0.png`<br>• `wave_generator/wave_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/wave_generator/body.json`<br>• `assets/starhaven/models/block/machine/wave_generator/lit.json`<br>• `assets/starhaven/models/block/machine/wave_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/wave_generator/ber_arm.json`<br>• `assets/starhaven/models/block/machine/wave_generator/ber_ram.json`<br>• `assets/starhaven/textures/block/machine/wave_generator_<n>.png — texture refs starhaven:block/machine/wave_generator_<n>` |
| Limitations | • The float must stay inside the cell (y ≥ 0): the cell below is water and is not ours to draw in. |
| Visual direction | Bright marine float in orange/white over a graphite pontoon; readable motion from the shore. |

<a id="starhaven:lightning_harvester"></a>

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
| Animation | level, interaction — `charge_bands`, `strike_flash` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:lightning_harvester)) |
| Texture | 16 px/block, 64×64 atlas pages `lightning_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `lightning_harvester/`<br>• `lightning_harvester/lightning_harvester.bbmodel`<br>• `lightning_harvester/lightning_harvester_0.png`<br>• `lightning_harvester/lightning_harvester_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/lightning_harvester/body.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_0.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_1.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_2.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_3.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/charge_4.json`<br>• `assets/starhaven/models/block/machine/lightning_harvester/ber_coils.json`<br>• `assets/starhaven/textures/block/machine/lightning_harvester_<n>.png — texture refs starhaven:block/machine/lightning_harvester_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• The rod is a separate (vanilla or Starhaven) block above: the model must not occupy the cell above. |
| Visual direction | Storm tech: ceramic insulators, copper coils, cool blue charge glow. |

<a id="starhaven:fissure_tap"></a>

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
| Animation | powered — `heat_pulse` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:fissure_tap)) |
| Texture | 16 px/block, 64×64 atlas pages `fissure_tap_<n>.png` |
| Deliver | format `java_block_model`, folder `fissure_tap/`<br>• `fissure_tap/fissure_tap.bbmodel`<br>• `fissure_tap/fissure_tap.json`<br>• `fissure_tap/fissure_tap_0.png`<br>• `fissure_tap/fissure_tap_heat_pulse.png`<br>• `fissure_tap/fissure_tap_heat_pulse.png.mcmeta`<br>• `fissure_tap/fissure_tap_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/fissure_tap/body.json`<br>• `assets/starhaven/models/block/machine/fissure_tap/lit.json`<br>• `assets/starhaven/models/block/machine/fissure_tap/unlit.json`<br>• `assets/starhaven/textures/block/machine/fissure_tap_<n>.png — texture refs starhaven:block/machine/fissure_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Volcanic industry: graphite and heat-blued steel with an orange-white glowing probe. |

<a id="starhaven:gravimetric_generator"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `ring` — BER |
| Animation | powered — `ring` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:gravimetric_generator)) |
| Texture | 16 px/block, 64×64 atlas pages `gravimetric_generator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `gravimetric_generator/`<br>• `gravimetric_generator/gravimetric_generator.bbmodel`<br>• `gravimetric_generator/gravimetric_generator_0.png`<br>• `gravimetric_generator/gravimetric_generator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/gravimetric_generator/body.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/lit.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/unlit.json`<br>• `assets/starhaven/models/block/machine/gravimetric_generator/ber_ring.json`<br>• `assets/starhaven/textures/block/machine/gravimetric_generator_<n>.png — texture refs starhaven:block/machine/gravimetric_generator_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Eerie precision instrument: black frame, violet crystal light, slow hypnotic motion. |

<a id="starhaven:fusion_reactor"></a>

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

<a id="starhaven:fusion_reactor_part"></a>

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

## Energy storage

<a id="starhaven:battery"></a>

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
| Animation | level — `charge_gauge`, `flow_pulse` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:battery)) |
| Texture | 16 px/block, 64×64 atlas pages `battery_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `battery/`<br>• `battery/battery.bbmodel`<br>• `battery/battery_0.png`<br>• `battery/battery_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/battery/body.json`<br>• `assets/starhaven/models/block/machine/battery/charge_0.json`<br>• `assets/starhaven/models/block/machine/battery/charge_1.json`<br>• `assets/starhaven/models/block/machine/battery/charge_2.json`<br>• `assets/starhaven/models/block/machine/battery/charge_3.json`<br>• `assets/starhaven/models/block/machine/battery/charge_4.json`<br>• `assets/starhaven/models/block/machine/battery/ber_pulse.json`<br>• `assets/starhaven/textures/block/machine/battery_<n>.png — texture refs starhaven:block/machine/battery_<n>` |
| Limitations | • Not `noOcclusion()` today (needs it for a non-full model).<br>• The block also has an unused `lit` property (always false) — ignore it. |
| Visual direction | Friendly, compact energy cell; the gauge must read at 6 blocks. |

<a id="starhaven:battery_bank"></a>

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

<a id="starhaven:storm_capacitor"></a>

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
| Animation | level — `charge_bands`, `arc` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:storm_capacitor)) |
| Texture | 16 px/block, 64×64 atlas pages `storm_capacitor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `storm_capacitor/`<br>• `storm_capacitor/storm_capacitor.bbmodel`<br>• `storm_capacitor/storm_capacitor_0.png`<br>• `storm_capacitor/storm_capacitor_arc.png`<br>• `storm_capacitor/storm_capacitor_arc.png.mcmeta`<br>• `storm_capacitor/storm_capacitor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/storm_capacitor/body.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_0.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_1.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_2.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_3.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/charge_4.json`<br>• `assets/starhaven/models/block/machine/storm_capacitor/ber_arc.json`<br>• `assets/starhaven/textures/block/machine/storm_capacitor_<n>.png — texture refs starhaven:block/machine/storm_capacitor_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Has an unused `lit` property (never set by the server). |
| Visual direction | Tempest-born tech: dark ribbed body, electric blue light, a crackling arc. |

<a id="starhaven:power_cable"></a>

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
| Animation | static (no moving or changing parts) |
| Texture | 16 px/block, 64×64 atlas pages `power_cable_<n>.png` |
| Deliver | format `java_block_model`, folder `power_cable/`<br>• `power_cable/power_cable.bbmodel`<br>• `power_cable/power_cable.json`<br>• `power_cable/power_cable_0.png`<br>• `power_cable/power_cable_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/power_cable/core.json`<br>• `assets/starhaven/models/block/machine/power_cable/arm.json`<br>• `assets/starhaven/models/block/machine/power_cable/junction.json`<br>• `assets/starhaven/textures/block/machine/power_cable_<n>.png — texture refs starhaven:block/machine/power_cable_<n>` |
| Limitations | • Arm must stay exactly 5..11 in its cross-section and reach z = 0.<br>• Item icon is a flat generated item (16×16 texture). |
| Visual direction | Industrial but tidy: dark rubber, orange power stripe — the colour code for power. |

<a id="starhaven:vehicle_charging_pad"></a>

### starhaven:vehicle_charging_pad

**Vehicle Charging Pad** · Stage 3 · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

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
| Animation | powered, processing — `charging_chase` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:vehicle_charging_pad)) |
| Texture | 16 px/block, 64×64 atlas pages `vehicle_charging_pad_<n>.png` |
| Deliver | format `java_block_model`, folder `vehicle_charging_pad/`<br>• `vehicle_charging_pad/vehicle_charging_pad.bbmodel`<br>• `vehicle_charging_pad/vehicle_charging_pad.json`<br>• `vehicle_charging_pad/vehicle_charging_pad_0.png`<br>• `vehicle_charging_pad/vehicle_charging_pad_charging_chase.png`<br>• `vehicle_charging_pad/vehicle_charging_pad_charging_chase.png.mcmeta`<br>• `vehicle_charging_pad/vehicle_charging_pad_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/vehicle_charging_pad/body.json`<br>• `assets/starhaven/models/block/machine/vehicle_charging_pad/lit.json`<br>• `assets/starhaven/models/block/machine/vehicle_charging_pad/unlit.json`<br>• `assets/starhaven/textures/block/machine/vehicle_charging_pad_<n>.png — texture refs starhaven:block/machine/vehicle_charging_pad_<n>` |
| Limitations | • Vehicles drive over it: no part above 3 px. |
| Visual direction | Garage floor tech: graphite, safety chevrons, cyan charge light. |

#### Also reviewed as station components

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

| Field | Specification |
|---|---|
| Display name / id | Vehicle Charging Pad - `starhaven:vehicle_charging_pad` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Park a rover or exosuit on it: charges up to 60 E/t from the grid it touches; on an oxygen network it also tops up the cab air. |
| Block states | lit (true while delivering power or air). Block light: 6 when lit, 0 otherwise. Item: yes |
| Current models | `assets/starhaven/models/block/vehicle_charging_pad.json`, `assets/starhaven/models/block/vehicle_charging_pad_on.json` |
| Current textures | `assets/starhaven/textures/block/vehicle_charging_pad_side.png` 16x16, `assets/starhaven/textures/block/vehicle_charging_pad_top.png` 16x16, `assets/starhaven/textures/block/vehicle_charging_pad_top_on.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/vehicle_charging_pad/body.json`<br>`assets/starhaven/textures/block/machine/vehicle_charging_pad_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/vehicle_charging_pad_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/vehicle_charging_pad.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/vehicle_charging_pad.json -> parent starhaven:block/machine/vehicle_charging_pad/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x2x16 model px; flat pad |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 0,0,0 to 16,2,16 |
| Selection shape | same |
| Visible components | inductive coil ring on top; copper contact strips; cable glands on two edges; corner chevrons |
| Inputs / outputs | power: grid it touches; oxygen: network it touches; vehicle above |
| Transparent parts | none |
| Emissive parts | coil ring when lit |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vehicle_charging_pad/`<br>• `vehicle_charging_pad/vehicle_charging_pad.bbmodel`<br>• `vehicle_charging_pad/vehicle_charging_pad.json`<br>• `vehicle_charging_pad/vehicle_charging_pad_0.png`<br>• `vehicle_charging_pad/vehicle_charging_pad_charging_chase.png`<br>• `vehicle_charging_pad/vehicle_charging_pad_charging_chase.png.mcmeta`<br>• `vehicle_charging_pad/vehicle_charging_pad_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/vehicle/ChargingPadBlock.java (box 0,0,0-16,2,16)`, `com/starhaven/vehicle/ChargingPadBlockEntity.java` |
| Technical limitations | 2 px tall: all detail is in relief <= 1 px |
| Recommended visual direction | Graphite pad with a green charging ring and copper contacts; reads at a distance through its ring. |
| Animation | powered, processing — `charging_chase` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:vehicle_charging_pad)) |

## Oxygen & life support

<a id="starhaven:oxygen_generator"></a>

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

<a id="starhaven:oxygen_storage_tank"></a>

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
| Animation | level — `fill_level` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:oxygen_storage_tank)) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_storage_tank_<n>.png` |
| Deliver | format `java_block_model`, folder `oxygen_storage_tank/`<br>• `oxygen_storage_tank/oxygen_storage_tank.bbmodel`<br>• `oxygen_storage_tank/oxygen_storage_tank.json`<br>• `oxygen_storage_tank/oxygen_storage_tank_0.png`<br>• `oxygen_storage_tank/oxygen_storage_tank_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/oxygen_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/oxygen_storage_tank_<n>.png — texture refs starhaven:block/machine/oxygen_storage_tank_<n>` |
| Limitations | • Not `noOcclusion()` today.<br>• Tanks are also stacked/abutted in the Odyssey: the cradle must tile side-by-side cleanly. |
| Visual direction | Clean pressure vessel: white tank, graphite cradle, O₂-blue bands and level. |

<a id="starhaven:large_oxygen_storage_tank"></a>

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
| Animation | level — `fill_level` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:large_oxygen_storage_tank)) |
| Texture | 16 px/block, 64×64 atlas pages `large_oxygen_storage_tank_<n>.png` |
| Deliver | format `java_block_model`, folder `large_oxygen_storage_tank/`<br>• `large_oxygen_storage_tank/large_oxygen_storage_tank.bbmodel`<br>• `large_oxygen_storage_tank/large_oxygen_storage_tank.json`<br>• `large_oxygen_storage_tank/large_oxygen_storage_tank_0.png`<br>• `large_oxygen_storage_tank/large_oxygen_storage_tank_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/large_oxygen_storage_tank/body.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_0.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_1.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_2.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_3.json`<br>• `assets/starhaven/models/block/machine/large_oxygen_storage_tank/level_4.json`<br>• `assets/starhaven/textures/block/machine/large_oxygen_storage_tank_<n>.png — texture refs starhaven:block/machine/large_oxygen_storage_tank_<n>` |
| Limitations | • Placed in rows in the Odyssey interior.<br>• Not `noOcclusion()` today. |
| Visual direction | The heavy sibling: same palette, more mass and hardware. |

<a id="starhaven:oxygen_distributor"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `fan` — BER |
| Animation | processing — `fan` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:oxygen_distributor)) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_distributor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `oxygen_distributor/`<br>• `oxygen_distributor/oxygen_distributor.bbmodel`<br>• `oxygen_distributor/oxygen_distributor_0.png`<br>• `oxygen_distributor/oxygen_distributor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_distributor/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_distributor/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/oxygen_distributor_<n>.png — texture refs starhaven:block/machine/oxygen_distributor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Habitat HVAC: white housing, O₂-blue pipes, a visibly turning fan. |

<a id="starhaven:oxygen_refill_station"></a>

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
| Animation | interaction, powered — `refill` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:oxygen_refill_station)) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_refill_station_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `oxygen_refill_station/`<br>• `oxygen_refill_station/oxygen_refill_station.bbmodel`<br>• `oxygen_refill_station/oxygen_refill_station_0.png`<br>• `oxygen_refill_station/oxygen_refill_station_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_refill_station/body.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/lit.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/unlit.json`<br>• `assets/starhaven/models/block/machine/oxygen_refill_station/ber_reel.json`<br>• `assets/starhaven/textures/block/machine/oxygen_refill_station_<n>.png — texture refs starhaven:block/machine/oxygen_refill_station_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Approachable public utility: white pillar, O₂-blue hose, clear screen. |

<a id="starhaven:oxygen_pipe"></a>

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
| Animation | static (no moving or changing parts) |
| Texture | 16 px/block, 64×64 atlas pages `oxygen_pipe_<n>.png` |
| Deliver | format `java_block_model`, folder `oxygen_pipe/`<br>• `oxygen_pipe/oxygen_pipe.bbmodel`<br>• `oxygen_pipe/oxygen_pipe.json`<br>• `oxygen_pipe/oxygen_pipe_0.png`<br>• `oxygen_pipe/oxygen_pipe_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/oxygen_pipe/core.json`<br>• `assets/starhaven/models/block/machine/oxygen_pipe/arm.json`<br>• `assets/starhaven/textures/block/machine/oxygen_pipe_<n>.png — texture refs starhaven:block/machine/oxygen_pipe_<n>` |
| Limitations | • Cross-section exactly 5..11. |
| Visual direction | Polished steel with O₂-blue bands — the oxygen colour code. |

<a id="starhaven:water_extractor"></a>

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

<a id="starhaven:atmospheric_processor"></a>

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

<a id="starhaven:shelter_core"></a>

### starhaven:shelter_core

**Shelter Core** · Stage 3 (exploration) · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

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
| Animation | continuous — `beacon_blink` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:shelter_core)) |
| Texture | 16 px/block, 64×64 atlas pages `shelter_core_<n>.png` |
| Deliver | format `java_block_model`, folder `shelter_core/`<br>• `shelter_core/shelter_core.bbmodel`<br>• `shelter_core/shelter_core.json`<br>• `shelter_core/shelter_core_0.png`<br>• `shelter_core/shelter_core_beacon_blink.png`<br>• `shelter_core/shelter_core_beacon_blink.png.mcmeta`<br>• `shelter_core/shelter_core_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/shelter_core/body.json`<br>• `assets/starhaven/textures/block/machine/shelter_core_<n>.png — texture refs starhaven:block/machine/shelter_core_<n>` |
| Limitations | • No state to show the remaining oxygen (not synced). |
| Visual direction | Emergency kit: high-visibility orange, white bottles, simple and sturdy. |

#### Also reviewed as habitat components

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

| Field | Specification |
|---|---|
| Display name / id | Emergency Shelter Core - `starhaven:shelter_core` (block) |
| Priority / status | **medium** / **needs_improvement** |
| Gameplay purpose | Heart of a deployed Emergency Shelter (from the shelter pack): right-click for the oxygen left, sneak-right-click to pack the shelter up. No item; unbreakable. |
| Block states | none. Block light: 12 constant. Item: none (no item model) |
| Current models | `assets/starhaven/models/block/shelter_core.json` |
| Current textures | `assets/starhaven/textures/block/shelter_core_side.png` 16x16, `assets/starhaven/textures/block/shelter_core_top.png` 16x16 |
| Required replacement paths | `assets/starhaven/models/block/machine/shelter_core/body.json`<br>`assets/starhaven/textures/block/machine/shelter_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/shelter_core_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/shelter_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 10x12x10 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 3,0,3 to 13,12,13 |
| Selection shape | same |
| Visible components | oxygen bottle cluster; regulator head with a gauge; orange deploy frame; lamp |
| Inputs / outputs | right-click: O2 left; sneak: pack up |
| Transparent parts | none |
| Emissive parts | lamp and gauge |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `shelter_core/`<br>• `shelter_core/shelter_core.bbmodel`<br>• `shelter_core/shelter_core.json`<br>• `shelter_core/shelter_core_0.png`<br>• `shelter_core/shelter_core_beacon_blink.png`<br>• `shelter_core/shelter_core_beacon_blink.png.mcmeta`<br>• `shelter_core/shelter_core_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (3 elements)`; code `com/starhaven/explore/ShelterCoreBlock.java (box 3,0,3-13,12,13)` |
| Technical limitations | none |
| Recommended visual direction | Rugged emergency kit: orange frame, white bottles with blue bands, a big round gauge. |
| Animation | continuous — `beacon_blink` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:shelter_core)) |

## Industrial machinery

<a id="starhaven:fuel_refinery"></a>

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

<a id="starhaven:fuel_storage_tank"></a>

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

<a id="starhaven:arc_furnace"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `electrodes` — BER |
| Animation | processing — `electrodes`, `arc_flicker` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:arc_furnace)) |
| Texture | 16 px/block, 64×64 atlas pages `arc_furnace_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `arc_furnace/`<br>• `arc_furnace/arc_furnace.bbmodel`<br>• `arc_furnace/arc_furnace_0.png`<br>• `arc_furnace/arc_furnace_arc_flicker.png`<br>• `arc_furnace/arc_furnace_arc_flicker.png.mcmeta`<br>• `arc_furnace/arc_furnace_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/arc_furnace/body.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/lit.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/unlit.json`<br>• `assets/starhaven/models/block/machine/arc_furnace/ber_electrodes.json`<br>• `assets/starhaven/textures/block/machine/arc_furnace_<n>.png — texture refs starhaven:block/machine/arc_furnace_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Brutal power made tidy: graphite and copper, white shell, white-hot seam. |

<a id="starhaven:regolith_processor"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `drum` — BER<br>• `sieve` — BER |
| Animation | processing — `grinding_drum`, `sieve_shake` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:regolith_processor)) |
| Texture | 16 px/block, 64×64 atlas pages `regolith_processor_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `regolith_processor/`<br>• `regolith_processor/regolith_processor.bbmodel`<br>• `regolith_processor/regolith_processor_0.png`<br>• `regolith_processor/regolith_processor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/regolith_processor/body.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/lit.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/unlit.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/ber_drum.json`<br>• `assets/starhaven/models/block/machine/regolith_processor/ber_sieve.json`<br>• `assets/starhaven/textures/block/machine/regolith_processor_<n>.png — texture refs starhaven:block/machine/regolith_processor_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Moon-base mining kit: grey regolith dust on white panels, O₂-blue outlet. |

<a id="starhaven:cryo_condenser"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `fan` — BER |
| Animation | processing — `compressor_fan`, `frost_shimmer` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:cryo_condenser)) |
| Texture | 16 px/block, 64×64 atlas pages `cryo_condenser_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `cryo_condenser/`<br>• `cryo_condenser/cryo_condenser.bbmodel`<br>• `cryo_condenser/cryo_condenser_0.png`<br>• `cryo_condenser/cryo_condenser_frost_shimmer.png`<br>• `cryo_condenser/cryo_condenser_frost_shimmer.png.mcmeta`<br>• `cryo_condenser/cryo_condenser_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/cryo_condenser/body.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/lit.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/unlit.json`<br>• `assets/starhaven/models/block/machine/cryo_condenser/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/cryo_condenser_<n>.png — texture refs starhaven:block/machine/cryo_condenser_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Cryogenics: frost-white, ice-blue glow, polished steel coils. |

<a id="starhaven:deep_cryo_plant"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `piston` — BER |
| Animation | processing — `compressor_piston` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:deep_cryo_plant)) |
| Texture | 16 px/block, 64×64 atlas pages `deep_cryo_plant_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `deep_cryo_plant/`<br>• `deep_cryo_plant/deep_cryo_plant.bbmodel`<br>• `deep_cryo_plant/deep_cryo_plant_0.png`<br>• `deep_cryo_plant/deep_cryo_plant_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/deep_cryo_plant/body.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/lit.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/unlit.json`<br>• `assets/starhaven/models/block/machine/deep_cryo_plant/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/deep_cryo_plant_<n>.png — texture refs starhaven:block/machine/deep_cryo_plant_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Big-science cryogenics: white jackets, ice blue, frost on the base. |

<a id="starhaven:induction_furnace"></a>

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
| Collision / selection | AutomationShapeData `induction_furnace` (listed). Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `induction_furnace` (AutomationShapeData): {1, 0, 1, 15, 13.5, 15}, {5, 13.5, 4, 7, 16, 6}. |
| Components | • crucible in copper coils (hero)<br>• heat window<br>• control panel<br>• flue<br>• bus bars |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: input through top and sides, output out of the bottom (`getSlotsForFace`: DOWN → output, else input) — as a furnace |
| Transparent | • none |
| Emissive | • heat window (`heat_on`, lit layer)<br>• screen + lamp |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false |
| Animation | processing — `coil_glow` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:induction_furnace)) |
| Texture | 16 px/block, 64×64 atlas pages `induction_furnace_<n>.png` |
| Deliver | format `java_block_model`, folder `induction_furnace/`<br>• `induction_furnace/induction_furnace.bbmodel`<br>• `induction_furnace/induction_furnace.json`<br>• `induction_furnace/induction_furnace_0.png`<br>• `induction_furnace/induction_furnace_coil_glow.png`<br>• `induction_furnace/induction_furnace_coil_glow.png.mcmeta`<br>• `induction_furnace/induction_furnace_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/induction_furnace/body.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/lit.json`<br>• `assets/starhaven/models/block/machine/induction_furnace/unlit.json`<br>• `assets/starhaven/textures/block/machine/induction_furnace_<n>.png — texture refs starhaven:block/machine/induction_furnace_<n>` |
| Limitations | • Progress synced only in the menu. |
| Visual direction | Clean electric heat: copper coils glowing orange inside white housing. |

<a id="starhaven:transfer_node"></a>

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
| Animation | processing — `flow_chevrons` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:transfer_node)) |
| Texture | 16 px/block, 64×64 atlas pages `transfer_node_<n>.png` |
| Deliver | format `java_block_model`, folder `transfer_node/`<br>• `transfer_node/transfer_node.bbmodel`<br>• `transfer_node/transfer_node.json`<br>• `transfer_node/transfer_node_0.png`<br>• `transfer_node/transfer_node_flow_chevrons.png`<br>• `transfer_node/transfer_node_flow_chevrons.png.mcmeta`<br>• `transfer_node/transfer_node_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/transfer_node/body.json`<br>• `assets/starhaven/models/block/machine/transfer_node/lit.json`<br>• `assets/starhaven/models/block/machine/transfer_node/unlit.json`<br>• `assets/starhaven/textures/block/machine/transfer_node_<n>.png — texture refs starhaven:block/machine/transfer_node_<n>` |
| Limitations | • Must read correctly in all 6 orientations (no "up" assumptions in the texture). |
| Visual direction | Precise logistics hardware: white body, teal band, graphite flange. |

<a id="starhaven:sorting_hub"></a>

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
| Animation | processing — `distributor_drum`, `port_mode_lamps` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:sorting_hub)) |
| Texture | 16 px/block, 64×64 atlas pages `sorting_hub_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `sorting_hub/`<br>• `sorting_hub/sorting_hub.bbmodel`<br>• `sorting_hub/sorting_hub_0.png`<br>• `sorting_hub/sorting_hub_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/sorting_hub/body.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/lit.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/unlit.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/port_<face>_on.json`<br>• `assets/starhaven/models/block/machine/sorting_hub/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/sorting_hub_<n>.png — texture refs starhaven:block/machine/sorting_hub_<n>` |
| Limitations | • Ports on all 6 faces must stay reachable for hoppers/nodes. |
| Visual direction | Logistics junction: white frame, graphite ports, colour-coded mode lamps. |

<a id="starhaven:storage_vault"></a>

### starhaven:storage_vault

**Storage Vault** · Stage 7G · priority **medium** · status **needs_improvement** · 🛠 to be built from this spec

| Field | Value |
|---|---|
| Display name / id | Storage Vault — `starhaven:storage_vault` (block) |
| Purpose | 108 slots in one block with a searchable screen and a Sort button (200 E per sort); storing/taking never needs power; comparator output like a chest. |
| Process | Hoppers/nodes reach it from every side (filter decides what automation may insert); `lit` is set for 20 ticks after a Sort (the sort flash, Stage 7J); open screens are sent as a block event. |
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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `drawer` — BER (optional) |
| Animation | static, interaction — `drawer_open`, `sort_flash` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:storage_vault)) |
| Texture | 16 px/block, 64×64 atlas pages `storage_vault_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `storage_vault/`<br>• `storage_vault/storage_vault.bbmodel`<br>• `storage_vault/storage_vault_0.png`<br>• `storage_vault/storage_vault_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/storage_vault/body.json`<br>• `assets/starhaven/models/block/machine/storage_vault/lit.json`<br>• `assets/starhaven/models/block/machine/storage_vault/unlit.json`<br>• `assets/starhaven/models/block/machine/storage_vault/ber_drawer.json`<br>• `assets/starhaven/textures/block/machine/storage_vault_<n>.png — texture refs starhaven:block/machine/storage_vault_<n>` |
| Limitations | • Full block is correct (storage). |
| Visual direction | Organised workshop storage: white drawers, label plates, graphite frame. |

## Resource extraction

<a id="starhaven:asteroid_drill"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `bit` — BER |
| Animation | processing — `drill_bit` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:asteroid_drill)) |
| Texture | 16 px/block, 64×64 atlas pages `asteroid_drill_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `asteroid_drill/`<br>• `asteroid_drill/asteroid_drill.bbmodel`<br>• `asteroid_drill/asteroid_drill_0.png`<br>• `asteroid_drill/asteroid_drill_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/asteroid_drill/body.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/lit.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/unlit.json`<br>• `assets/starhaven/models/block/machine/asteroid_drill/ber_bit.json`<br>• `assets/starhaven/textures/block/machine/asteroid_drill_<n>.png — texture refs starhaven:block/machine/asteroid_drill_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Space mining rig: white motor, graphite frame, hazard stripes on the collar. |

<a id="starhaven:methane_harvester"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `piston` — BER |
| Animation | processing — `pump`, `flare` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:methane_harvester)) |
| Texture | 16 px/block, 64×64 atlas pages `methane_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `methane_harvester/`<br>• `methane_harvester/methane_harvester.bbmodel`<br>• `methane_harvester/methane_harvester_0.png`<br>• `methane_harvester/methane_harvester_flare.png`<br>• `methane_harvester/methane_harvester_flare.png.mcmeta`<br>• `methane_harvester/methane_harvester_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/methane_harvester/body.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/methane_harvester/ber_piston.json`<br>• `assets/starhaven/textures/block/machine/methane_harvester_<n>.png — texture refs starhaven:block/machine/methane_harvester_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Outer-system fuel stop: orange fuel coding, frosted drum, a tiny flare in the haze. |

<a id="starhaven:atmospheric_collector"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `dish` — BER |
| Animation | processing — `scoop_dish` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:atmospheric_collector)) |
| Texture | 16 px/block, 64×64 atlas pages `atmospheric_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `atmospheric_collector/`<br>• `atmospheric_collector/atmospheric_collector.bbmodel`<br>• `atmospheric_collector/atmospheric_collector_0.png`<br>• `atmospheric_collector/atmospheric_collector_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/atmospheric_collector/body.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/lit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/atmospheric_collector/ber_dish.json`<br>• `assets/starhaven/textures/block/machine/atmospheric_collector_<n>.png — texture refs starhaven:block/machine/atmospheric_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Atmospheric science gear: slender mast, white dish, yellow-green filter cartridges. |

<a id="starhaven:deep_drill"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `bit` — BER<br>• `drum` — BER |
| Animation | processing — `bit`, `cable_drum` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:deep_drill)) |
| Texture | 16 px/block, 64×64 atlas pages `deep_drill_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `deep_drill/`<br>• `deep_drill/deep_drill.bbmodel`<br>• `deep_drill/deep_drill_0.png`<br>• `deep_drill/deep_drill_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/deep_drill/body.json`<br>• `assets/starhaven/models/block/machine/deep_drill/lit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/unlit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/ber_bit.json`<br>• `assets/starhaven/models/block/machine/deep_drill/ber_drum.json`<br>• `assets/starhaven/textures/block/machine/deep_drill_<n>.png — texture refs starhaven:block/machine/deep_drill_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Heavy mining: rust-world industry with hazard stripes, but still Starhaven-clean white and graphite. |

<a id="starhaven:nebula_gas_collector"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `vanes` — BER |
| Animation | processing — `iris_vanes`, `gas_swirl` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:nebula_gas_collector)) |
| Texture | 16 px/block, 64×64 atlas pages `nebula_gas_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `nebula_gas_collector/`<br>• `nebula_gas_collector/nebula_gas_collector.bbmodel`<br>• `nebula_gas_collector/nebula_gas_collector_0.png`<br>• `nebula_gas_collector/nebula_gas_collector_gas_swirl.png`<br>• `nebula_gas_collector/nebula_gas_collector_gas_swirl.png.mcmeta`<br>• `nebula_gas_collector/nebula_gas_collector_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/nebula_gas_collector/body.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/lit.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/nebula_gas_collector/ber_vanes.json`<br>• `assets/starhaven/textures/block/machine/nebula_gas_collector_<n>.png — texture refs starhaven:block/machine/nebula_gas_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Deep-space collector: white funnel, ember-coloured glowing swirl. |

<a id="starhaven:orbital_collector"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `array` — BER |
| Animation | processing — `sail_array` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:orbital_collector)) |
| Texture | 16 px/block, 64×64 atlas pages `orbital_collector_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `orbital_collector/`<br>• `orbital_collector/orbital_collector.bbmodel`<br>• `orbital_collector/orbital_collector_0.png`<br>• `orbital_collector/orbital_collector_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/orbital_collector/body.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/lit.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/unlit.json`<br>• `assets/starhaven/models/block/machine/orbital_collector/ber_array.json`<br>• `assets/starhaven/textures/block/machine/orbital_collector_<n>.png — texture refs starhaven:block/machine/orbital_collector_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Orbital tech: thin gold-tinted collector fins, white base, slow graceful turn. |

<a id="starhaven:excavator"></a>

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
| Collision / selection | AutomationShapeData `excavator` (listed). Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `excavator` (AutomationShapeData): {0, 0, 0, 16, 11, 16}, {3, 11, 9, 13, 16, 16}. |
| Components | • drill tower/boom + bit (hero)<br>• control cabinet with screen + dial<br>• spoil chute<br>• hazard band |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: 27 slots through every face; pushes into a touching inventory on any other side |
| Transparent | • none |
| Emissive | • screen + lamps (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `bit` — BER |
| Animation | processing — `spindle_bit` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:excavator)) |
| Texture | 16 px/block, 64×64 atlas pages `excavator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `excavator/`<br>• `excavator/excavator.bbmodel`<br>• `excavator/excavator_0.png`<br>• `excavator/excavator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/excavator/body.json`<br>• `assets/starhaven/models/block/machine/excavator/lit.json`<br>• `assets/starhaven/models/block/machine/excavator/unlit.json`<br>• `assets/starhaven/models/block/machine/excavator/ber_bit.json`<br>• `assets/starhaven/textures/block/machine/excavator_<n>.png — texture refs starhaven:block/machine/excavator_<n>` |
| Limitations | • The bit cannot reach the pit (it is outside the block): suggest digging motion, not real reach. |
| Visual direction | Construction machinery: hazard yellow accents, graphite boom, white cabinet. |

## Manufacturing

<a id="starhaven:fabricator"></a>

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

<a id="starhaven:auto_fabricator"></a>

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
| Collision / selection | AutomationShapeData `auto_fabricator` (listed). Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `auto_fabricator` (AutomationShapeData): {0, 0, 1, 16, 16, 15}. |
| Components | • enclosed print chamber with arm + tool head (hero)<br>• top feed hopper<br>• output tray<br>• screen + e-stop |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: input buffer (18) through top and the 4 sides; output (9) out of the bottom (`getSlotsForFace`: DOWN → outputs)<br>• also pulls ingredients from inventories touching top, back and sides |
| Transparent | • enclosure glass (tint 8) |
| Emissive | • tool lamp (cyan) + screen (lit layer) |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `arm` — BER<br>• `head` — BER |
| Animation | processing — `arm_sweep` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:auto_fabricator)) |
| Texture | 16 px/block, 64×64 atlas pages `auto_fabricator_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `auto_fabricator/`<br>• `auto_fabricator/auto_fabricator.bbmodel`<br>• `auto_fabricator/auto_fabricator_0.png`<br>• `auto_fabricator/auto_fabricator_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/auto_fabricator/body.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/lit.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/unlit.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/ber_arm.json`<br>• `assets/starhaven/models/block/machine/auto_fabricator/ber_head.json`<br>• `assets/starhaven/textures/block/machine/auto_fabricator_<n>.png — texture refs starhaven:block/machine/auto_fabricator_<n>` |
| Limitations | — |
| Visual direction | The industrial twin of the Fabricator: same print chamber language, more automation hardware. |

<a id="starhaven:orbital_crystallizer"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `crystal` — BER<br>• `ring` — BER |
| Animation | processing — `crystal_seed`, `ring` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:orbital_crystallizer)) |
| Texture | 16 px/block, 64×64 atlas pages `orbital_crystallizer_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `orbital_crystallizer/`<br>• `orbital_crystallizer/orbital_crystallizer.bbmodel`<br>• `orbital_crystallizer/orbital_crystallizer_0.png`<br>• `orbital_crystallizer/orbital_crystallizer_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/orbital_crystallizer/body.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/lit.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/unlit.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/ber_crystal.json`<br>• `assets/starhaven/models/block/machine/orbital_crystallizer/ber_ring.json`<br>• `assets/starhaven/textures/block/machine/orbital_crystallizer_<n>.png — texture refs starhaven:block/machine/orbital_crystallizer_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Zero-g lab: clear glass, a glowing photonic crystal, white ring mount. |

## Agriculture & cooking

<a id="starhaven:hydroponic_tray"></a>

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
| Animation | level — `reservoir_level` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:hydroponic_tray)) |
| Texture | 16 px/block, 64×64 atlas pages `hydroponic_tray_<n>.png` |
| Deliver | format `java_block_model`, folder `hydroponic_tray/`<br>• `hydroponic_tray/hydroponic_tray.bbmodel`<br>• `hydroponic_tray/hydroponic_tray.json`<br>• `hydroponic_tray/hydroponic_tray_0.png`<br>• `hydroponic_tray/hydroponic_tray_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/hydroponic_tray/body.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_0.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_1.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_2.json`<br>• `assets/starhaven/models/block/machine/hydroponic_tray/water_3.json`<br>• `assets/starhaven/textures/block/machine/hydroponic_tray_<n>.png — texture refs starhaven:block/machine/hydroponic_tray_<n>` |
| Limitations | • Top must stay at y 15 (farmland height) so vanilla crops sit right.<br>• No facing. |
| Visual direction | Clean agri-tech: white tray, dark living substrate, water-blue reservoir. |

<a id="starhaven:galley"></a>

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `lid` — BER (optional) |
| Animation | processing — `hob_glow`, `pot_lid_rattle` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:galley)) |
| Texture | 16 px/block, 64×64 atlas pages `galley_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `galley/`<br>• `galley/galley.bbmodel`<br>• `galley/galley_0.png`<br>• `galley/galley_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/galley/body.json`<br>• `assets/starhaven/models/block/machine/galley/lit.json`<br>• `assets/starhaven/models/block/machine/galley/unlit.json`<br>• `assets/starhaven/models/block/machine/galley/ber_lid.json`<br>• `assets/starhaven/textures/block/machine/galley_<n>.png — texture refs starhaven:block/machine/galley_<n>` |
| Limitations | • Needs `noOcclusion()` for a non-full model (our job). |
| Visual direction | Homely in a hard place: white counter, steel edges, warm orange hob. |

<a id="starhaven:crop_harvester"></a>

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
| Collision / selection | AutomationShapeData `crop_harvester` (listed). Deliver new boxes (`collision` group, §11). Current boxes (px, north-facing): `crop_harvester` (AutomationShapeData): {1, 0, 1, 15, 11, 15}, {2, 11, 2, 14, 16, 14}. |
| Components | • harvesting reel (hero)<br>• sensor head with lens<br>• produce bin<br>• cabinet with screen<br>• chute |
| I/O faces | • power: any of the 6 faces (id is in `starhaven:power_conductors`; grids flood-fill through touching conductors, cables and habitat hull). A cable arm meets the face as a 6×6 px square at its centre (5..11 × 5..11) — keep a solid socket/gland plate reaching the block boundary there on back, left, right, top and bottom (front may differ)<br>• items: 18 slots through every face; pushes produce into an inventory touching any other side (chest on top, Storage Vault beside) |
| Transparent | • sensor lens |
| Emissive | • screen, sensor lamp (green), bin lamp (amber) — lit layer |
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `reel` — BER<br>• `sensor` — BER |
| Animation | processing — `reel`, `sensor_sweep` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:crop_harvester)) |
| Texture | 16 px/block, 64×64 atlas pages `crop_harvester_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `crop_harvester/`<br>• `crop_harvester/crop_harvester.bbmodel`<br>• `crop_harvester/crop_harvester_0.png`<br>• `crop_harvester/crop_harvester_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/crop_harvester/body.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/lit.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/unlit.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/ber_reel.json`<br>• `assets/starhaven/models/block/machine/crop_harvester/ber_sensor.json`<br>• `assets/starhaven/textures/block/machine/crop_harvester_<n>.png — texture refs starhaven:block/machine/crop_harvester_<n>` |
| Limitations | — |
| Visual direction | Friendly farm automation: white body, green "ripe" lamps, orange reel tines. |

## Science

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
| Required replacement paths | `assets/starhaven/models/block/machine/research_station/body.json`<br>`assets/starhaven/models/block/machine/research_station/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/research_station/ber_{scan_beam}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/research_station_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/research_station_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/research_station.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/research_station.json -> parent starhaven:block/machine/research_station/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; appliance on a 1 px inset plinth; nothing above y 16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today (MachineBlock: no MachineShapeData entry) |
| Selection shape | same as collision; after remodelling Claude derives coarse boxes from the `collision` group |
| Visible components | bench/desk body with a recessed knee space or cabinet; hero: microscope/analyser arm over a sample stage; sample tray with a slot (where the sample goes in); angled screen (front) showing the analysis; small status lamp (amber working / green done); power gland at the back |
| Inputs / outputs | input: one sample item (menu slot; hoppers can insert); power: 15 E/t from the grid it touches (any side, through cables, habitat floors or conducting panels); output: none (research is unlocked; the sample is consumed) |
| Transparent parts | optional glass hood over the sample stage (tint 8 / `_glass` group) |
| Emissive parts | screen, sample-stage light and status lamp in `lit` only; dim *_off versions in `unlit` |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `research_station/`<br>• `research_station/research_station.bbmodel`<br>• `research_station/research_station_0.png`<br>• `research_station/research_station_screen_readout.png`<br>• `research_station/research_station_screen_readout.png.mcmeta`<br>• `research_station/research_station_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/MachineBlock.java`, `com/starhaven/machine/ResearchStationBlockEntity.java`, `com/starhaven/odyssey/OdysseyFitout.java (LAB anchor)` |
| Technical limitations | Only LIT is synced to the world; analysis progress (0-200 ticks) exists only in the open menu, so no progress bar on the model unless Claude adds a block state; Must stay inside one block: it is placed by the Odyssey fit-out in an already-built lab |
| Recommended visual direction | A lab instrument, not a cabinet: narrow analyser column with an articulated arm over a sample stage on a white bench, an angled cyan-screened display on the front edge, graphite plinth. Reads as "microscope desk" at 8 blocks. Pairs visually with the Science Desk (same white bench language). |
| Animation | processing — `analysing`, `scan_sweep`, `screen_readout` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:research_station)) |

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
| Emissive parts | lens glow and status lamp when lit (lit); dish feed tip |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `survey_scanner/`<br>• `survey_scanner/survey_scanner.bbmodel`<br>• `survey_scanner/survey_scanner_0.png`<br>• `survey_scanner/survey_scanner_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/industry/SurveyScanner.java (ProcessMachine)`, `com/starhaven/block/MachineBlock.java` |
| Technical limitations | Head rotation needs a small BER (none exists for this block today); Only `lit` is synced; finds count and progress are menu-only |
| Recommended visual direction | Slim tripod instrument with a downward-looking sensor head (it surveys the planet below): white head shell, dark lens ring, small dish on the side, orange tag on the junction box. Lots of negative space between legs. |
| Animation | processing — `head_scan`, `lens_lit` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:survey_scanner)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `deep_space_observatory/`<br>• `deep_space_observatory/deep_space_observatory.bbmodel`<br>• `deep_space_observatory/deep_space_observatory_0.png`<br>• `deep_space_observatory/deep_space_observatory_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_galaxy.py`; code `com/starhaven/galaxy/GalaxyContent.java`, `com/starhaven/galaxy/DeepSpaceObservatory.java` |
| Technical limitations | Becoming 2 tall changes placement: Claude must add a MachineForm and make the sky check ignore its own part block; lit means "working OR charted" - the model cannot tell them apart without a new state |
| Recommended visual direction | A real observatory in miniature: white rounded base housing, dark shutter seams, a long white tube with a graphite dew shield and a gold-foil detector pack. Silhouette = a tilted tube on a fork, unmistakable at 12 blocks. |
| Animation | processing — `shutters_open`, `tracking`, `panel_lit` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:deep_space_observatory)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `deep_space_relay/`<br>• `deep_space_relay/deep_space_relay.bbmodel`<br>• `deep_space_relay/deep_space_relay_0.png`<br>• `deep_space_relay/deep_space_relay_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/capstone/DeepSpaceRelay.java`, `com/starhaven/block/MachineBlock.java` |
| Technical limitations | "Aligning" and "online" share lit=true: to stop the dish turning once online Claude must add a state (proposed `mode`: 0 idle, 1 aligning, 2 online) - spec below assumes it; Dish overhang is visual only |
| Recommended visual direction | The capstone should look important: a big clean white dish on a heavy graphite turntable, thin struts to the feed horn, cyan feed glow. One hero part, everything else quiet. |
| Animation | processing, level — `aligning_sweep`, `locked_on`, `link_pulse` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:deep_space_relay)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `interstellar_nav_array/`<br>• `interstellar_nav_array/interstellar_nav_array.bbmodel`<br>• `interstellar_nav_array/interstellar_nav_array_0.png`<br>• `interstellar_nav_array/interstellar_nav_array_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/capstone/InterstellarNavArray.java` |
| Technical limitations | Sphere rotation needs a BER; lit = charting OR charted (one look) |
| Recommended visual direction | A crown of thin white spikes around a glowing glass orb on a graphite ring - reads as "navigation" instantly. Violet/cyan star points; restrained base. |
| Animation | processing — `star_map_turning`, `spike_tips_lit` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:interstellar_nav_array)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/horizon_array/body.json`<br>`assets/starhaven/textures/block/machine/horizon_array_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/horizon_array_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/horizon_array.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/horizon_array.json -> parent starhaven:block/machine/horizon_array/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; boom up to y 16 (a 2-tall version would need a part block and a sky-check change) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: base + boom boxes |
| Visible components | hero: vertical boom of 3-4 stacked sensor pods pointing up; coolant pack (frosted tank with blue bands) at the base; crystal holder window showing the inserted Photonic Crystals; status screen |
| Inputs / outputs | input: Photonic Crystals (menu); output: Singularity Dataset (menu); power: 200 E/t |
| Transparent parts | crystal holder window (tint 8) |
| Emissive parts | pod sensor rings and screen when lit |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `horizon_array/`<br>• `horizon_array/horizon_array.bbmodel`<br>• `horizon_array/horizon_array.json`<br>• `horizon_array/horizon_array_0.png`<br>• `horizon_array/horizon_array_detector_rings.png`<br>• `horizon_array/horizon_array_detector_rings.png.mcmeta`<br>• `horizon_array/horizon_array_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/HorizonArray.java`, `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Only lit is synced |
| Recommended visual direction | Tall thin detector boom on a squat coolant base: frost white + deep blue, amber Erebus-facing pods. Distinct from the relay (no dish). |
| Animation | processing — `detector_rings` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:horizon_array)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `telescope/`<br>• `telescope/telescope.bbmodel`<br>• `telescope/telescope.json`<br>• `telescope/telescope_0.png`<br>• `telescope/telescope_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (model: 9 elements, 7 rotated)`; code `com/starhaven/block/InteractiveBlocks.java (telescope, shape box 1,0,1-15,16,15)` |
| Technical limitations | Rotated elements must use 22.5 deg steps (Java block model) |
| Recommended visual direction | Keep the tripod idea; give it a proper white tube with graphite rings, a dew shield and a small orange focus knob. Must look at home beside a bunk and a desk in a furnished habitat. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `lab_bench/`<br>• `lab_bench/lab_bench.bbmodel`<br>• `lab_bench/lab_bench.json`<br>• `lab_bench/lab_bench_0.png`<br>• `lab_bench/lab_bench_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (14 elements)`; code `com/starhaven/block/FacingBlock.java (full-cube shape)` |
| Technical limitations | Collision is a full cube; a desk shape would need Claude to give it a shape |
| Recommended visual direction | White lab worktop on graphite legs, coloured fluids in glassware (teal, amber), drawers with steel pulls. Should read as "wet lab" next to the Research Station and the Science Desk (shared worktop height 14 px). |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `data_terminal/`<br>• `data_terminal/data_terminal.bbmodel`<br>• `data_terminal/data_terminal.json`<br>• `data_terminal/data_terminal_0.png`<br>• `data_terminal/data_terminal_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (5 elements)`; code `com/starhaven/block/InteractiveBlocks.java (DataTerminal, box 0,0,0-16,14,16)` |
| Technical limitations | kind has 16 values but one model; optional per-kind decals would need 16 variants (keep to one) |
| Recommended visual direction | Same family as the derelict Dead Console but sun-bleached instead of burnt: faded white, scuffed orange stripe, glowing amber screen inviting a click. |
| Animation | interaction — `data_recovered` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:data_terminal)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `project_console/`<br>• `project_console/project_console.bbmodel`<br>• `project_console/project_console.json`<br>• `project_console/project_console_0.png`<br>• `project_console/project_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_infra.py`; code `com/starhaven/infra/InfraBlocks.java`, `com/starhaven/infra/ProjectConsole.java`, `com/starhaven/block/PanelMachineBlock.java` |
| Technical limitations | Project progress is synced as the block state `progress` 0–8 (Stage 7J; 8 = complete) |
| Recommended visual direction | Console family (shared with Shipyard and Hub consoles): white desk, angled screen, graphite base, with its own top detail - a lit progress strip in amber that turns green when complete. |
| Animation | processing, level — `working`, `progress_segments` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:project_console)) |

## Habitat components

The prefab-module hull family (Habitat Builder, Stage 1/3.5) already reads well and is listed only as a reference and where a piece genuinely needs work (port hatch, airlock door, elevator pad). The 7H hand-built set (panels, frame, window, hatch, controller) and the furniture are what players furnish homes with: they must look good together inside a furnished habitat.

Skipped (already fine, listed in one line): `habitat_floor`, `habitat_light`, `habitat_glass`, `habitat_hull_edge`, `habitat_rib`, `habitat_wall_panel`, `habitat_collar`, `habitat_hazard_frame`, `habitat_base`, `habitat_floor_trim`, `habitat_roof`, `habitat_ceiling_light`, `habitat_window`, `habitat_dome_glass`, `deck_plating` - prefab-module variants placed only by the Habitat Builder; they match `habitat_hull` (see its section and docs/art/habitat_preview.png).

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
| Required replacement paths | `assets/starhaven/models/block/machine/atmosphere_controller/body.json`<br>`assets/starhaven/models/block/machine/atmosphere_controller/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/atmosphere_controller_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/atmosphere_controller_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/atmosphere_controller.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/atmosphere_controller.json -> parent starhaven:block/machine/atmosphere_controller/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; sits IN the wall: the back and sides are flush wall faces |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) (HabitatShapeData) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front: recessed control panel with the room screen (3-13 x 7-13 px today), a dial and buttons; vent grille below the screen; O2 blue pipe stub and power gland visible on the panel; back/sides: hull panel |
| Inputs / outputs | front faces the room; power/oxygen via the wall it sits in |
| Transparent parts | none |
| Emissive parts | screen green "SEALED" when lit; amber/red text when not sealed (unlit state uses a dim screen) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `atmosphere_controller/`<br>• `atmosphere_controller/atmosphere_controller.bbmodel`<br>• `atmosphere_controller/atmosphere_controller.json`<br>• `atmosphere_controller/atmosphere_controller_0.png`<br>• `atmosphere_controller/atmosphere_controller_vent_flutter.png`<br>• `atmosphere_controller/atmosphere_controller_vent_flutter.png.mcmeta`<br>• `atmosphere_controller/atmosphere_controller_preview.png` |
| Rendering today | baked_json multipart (body + lit/unlit), MachineRenderModel hints; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/AtmosphereControllerBlock.java`, `com/starhaven/construction/AtmosphereControllerBlockEntity.java` |
| Technical limitations | Must stay a full opaque-looking cube (it is part of an airtight wall); Only sealed/not-sealed is synced; "open" vs "no room" cannot be shown separately |
| Recommended visual direction | Less "box with a panel": a wall-inset life-support panel - recessed 2 px bay with the screen, a round air gauge, a vent grille and a teal label, framed by hull panel seams so it blends with Hull Panel walls. |
| Animation | powered — `sealed`, `vent_flutter` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:atmosphere_controller)) |

#### Also reviewed as oxygen & life support

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

**Atmosphere Controller** · Stage 7H · priority **medium** · status **needs_improvement** · ✅ keep — style reference only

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
| Animation | powered — `sealed`, `vent_flutter` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:atmosphere_controller)) |
| Texture | 16 px/block, 64×64 atlas pages `atmosphere_controller_<n>.png` |
| Deliver | format `java_block_model`, folder `atmosphere_controller/`<br>• `atmosphere_controller/atmosphere_controller.bbmodel`<br>• `atmosphere_controller/atmosphere_controller.json`<br>• `atmosphere_controller/atmosphere_controller_0.png`<br>• `atmosphere_controller/atmosphere_controller_vent_flutter.png`<br>• `atmosphere_controller/atmosphere_controller_vent_flutter.png.mcmeta`<br>• `atmosphere_controller/atmosphere_controller_preview.png` |
| Final paths (ours) | — |
| Limitations | — |
| Visual direction | Reference only. |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json; generator `tools/art/generate_textures.py, tools/art/generate_habitat_hull.py`; code `com/starhaven/block/HabitatBlock.java`, `com/starhaven/block/HabitatStyleBlocks.java`, `com/starhaven/habitat/ModuleLayout.java` |
| Technical limitations | Placed and removed only by the Habitat Builder |
| Recommended visual direction | Keep. New habitat furniture and construction blocks must match these panels (white e3e8eb enamel, graphite ribs, teal accents). |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `habitat_port/`<br>• `habitat_port/habitat_port.bbmodel`<br>• `habitat_port/habitat_port.json`<br>• `habitat_port/habitat_port_0.png`<br>• `habitat_port/habitat_port_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_habitat_hull.py`; code `com/starhaven/block/HabitatStyleBlocks.java (Port)` |
| Technical limitations | Must stay 9 full-cube cells (airtight wall); depth relief max 2 px outward (z -2..0 seen from outside) like the collars; Model is sliced per cell: deliver the whole 48x48 face and Claude slices it |
| Recommended visual direction | Per STAGE7_MACHINE_MODELS: "round hatch ring with a wheel lock". Graphite ring with bolt heads, white leaf, orange wheel spokes, teal tag. Today it reads as a flat painted disc. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `airlock_door/`<br>• `airlock_door/airlock_door.bbmodel`<br>• `airlock_door/airlock_door.json`<br>• `airlock_door/airlock_door_0.png`<br>• `airlock_door/airlock_door_preview.png` |
| Rendering today | baked_json (cutout), vanilla door parent models; generator `tools/art/generate_textures.py`; code `com/starhaven/block/AirlockDoorBlock.java (DoorBlock, BlockSetType starhaven_airlock)` |
| Technical limitations | Uses minecraft:block/door_* parents: only the two 16x16 textures can change unless Claude moves it to custom models; an animated slide would need a BER (vanilla doors swap models instantly) |
| Recommended visual direction | Shares the Airlock Hatch's look (below) so prefab and hand-built airlocks match. |
| Animation | interaction — `open_close` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:airlock_door)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `habitat_elevator/`<br>• `habitat_elevator/habitat_elevator_top.png`<br>• `habitat_elevator/habitat_elevator_side.png`<br>• `habitat_elevator/habitat_elevator_ring_chase.png`<br>• `habitat_elevator/habitat_elevator_ring_chase.png.mcmeta` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (plain Block)` |
| Technical limitations | Must remain a full cube (standing surface) |
| Recommended visual direction | A clear "lift pad": white plate, cyan ring light, two chevrons. Matches habitat floors. |
| Animation | continuous — `ring_chase` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:habitat_elevator)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `hull_panel/`<br>• `hull_panel/hull_panel.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java` |
| Technical limitations | Must stay an opaque full cube (airtight, tiles in large walls) |
| Recommended visual direction | Tile-friendly: seams on the edges so walls read as panels, not a grid of identical stickers; deliver 2-3 variants (plain, stripe, vent) Claude can wire as random/blockstate variants only if asked. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `floor_panel/`<br>• `floor_panel/floor_panel.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java` |
| Technical limitations | Opaque full cube |
| Recommended visual direction | Calmer tread pattern than today (less dotted noise); separate side texture so floors seen edge-on look like decking. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `ceiling_panel/`<br>• `ceiling_panel/ceiling_panel_on.png`<br>• `ceiling_panel/hull_panel.png`<br>• `ceiling_panel/ceiling_panel_off.png` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/CeilingPanelBlock.java` |
| Technical limitations | Full cube; the recess can only be faked in texture unless Claude adds a shaped model with full collision |
| Recommended visual direction | Warm-white diffuser with a thin graphite frame, matching habitat_ceiling_light; off state reads as frosted grey. |
| Animation | interaction — `switched` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ceiling_panel)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `structural_frame/`<br>• `structural_frame/structural_frame_end.png`<br>• `structural_frame/structural_frame.png` |
| Rendering today | baked_json (cube_column); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConductingBlock.java (Pillar)` |
| Technical limitations | Full cube (airtight) |
| Recommended visual direction | Graphite I-beam with white flanges and bolt rows; ends show the beam section. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `pressure_window/`<br>• `pressure_window/pressure_window_pane.png`<br>• `pressure_window/pressure_window_frame.png` |
| Rendering today | baked_json multipart (translucent layer); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/PressureWindowBlock.java` |
| Technical limitations | Connection logic is in code; keep the 15 part models and their bounds |
| Recommended visual direction | Slightly blue-tinted pane with one gloss streak; graphite frame with a white inner lip. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `airlock_hatch/`<br>• `airlock_hatch/airlock_hatch.bbmodel`<br>• `airlock_hatch/airlock_hatch.json`<br>• `airlock_hatch/airlock_hatch_0.png`<br>• `airlock_hatch/airlock_hatch_preview.png` |
| Rendering today | baked_json (cutout), vanilla door parents; item is a flat icon; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/AirlockHatchBlock.java (DoorBlock)` |
| Technical limitations | Vanilla door parents allow textures only; custom per-half models (8 today) are needed for real depth; A sliding animation needs a BER and is optional (vanilla swaps instantly) |
| Recommended visual direction | Looks like a real airlock door: white leaf, graphite frame lip, orange lock wheel, yellow-black kick band, round porthole. Same family as airlock_door and the hazard frame of prefab airlocks. |
| Animation | interaction — `open_close`, `seal_lamp` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:airlock_hatch)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `storage_cabinet/`<br>• `storage_cabinet/storage_cabinet.bbmodel`<br>• `storage_cabinet/storage_cabinet.json`<br>• `storage_cabinet/storage_cabinet_0.png`<br>• `storage_cabinet/storage_cabinet_preview.png` |
| Rendering today | baked_json multipart; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/CabinetBlock.java`, `com/starhaven/construction/ConstructionBlocks.java` |
| Technical limitations | Keep the two-box shape |
| Recommended visual direction | Already close; add depth to the drawer fronts (0.5-1 px), a teal label slot per drawer, rubber feet. Must line up with the Lab Bench and Science Desk worktops in a row. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/science_desk/body.json`<br>`assets/starhaven/textures/block/machine/science_desk_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/science_desk_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/science_desk.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/science_desk.json -> parent starhaven:block/machine/science_desk/item` |
| Dimensions | 1x1.5x1 block(s) (W x H x D) = 16x24x16 model px; monitor rises to y 24 (above the block) |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | desk top 0,12,0-16,15,16 + pedestal 1,0,9-15,12,15 + monitor 2,15,11-14,24,13 |
| Selection shape | same |
| Visible components | desk top; side pedestal; monitor with emissive screen; keyboard |
| Inputs / outputs | right-click: room screen |
| Transparent parts | screen glass |
| Emissive parts | screen (always on) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `science_desk/`<br>• `science_desk/science_desk.bbmodel`<br>• `science_desk/science_desk.json`<br>• `science_desk/science_desk_0.png`<br>• `science_desk/science_desk_screen.png`<br>• `science_desk/science_desk_screen.png.mcmeta`<br>• `science_desk/science_desk_preview.png` |
| Rendering today | baked_json (cutout) + MachineRenderModel (tints 8, 9); generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/ConstructionBlocks.java (UsableFacing)` |
| Technical limitations | Model > 16 px tall: the cell above should stay free (not enforced) |
| Recommended visual direction | Keep; legs a little thinner, screen with a bezel, a mug or sample tray for a lived-in look. |
| Animation | continuous — `screen` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:science_desk)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json (translucent) + BER for the item; generator `tools/art/generate_stage7_habitats.py`; code `com/starhaven/construction/DisplayCaseBlock.java`, `com/starhaven/client/habitat/HabitatClient.java (CaseRenderer)` |
| Technical limitations | The item is drawn by the BER at (0.5, 0.55, 0.5), scale 0.55: keep that volume clear |
| Recommended visual direction | Keep; reference for glass and emissive treatment of furniture. |
| Animation | interaction, continuous — `item_turntable` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:display_case)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `bunk/`<br>• `bunk/bunk.bbmodel`<br>• `bunk/bunk.json`<br>• `bunk/bunk_0.png`<br>• `bunk/bunk_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (9 elements)`; code `com/starhaven/block/InteractiveBlocks.java (bunk, box 0,0,0-16,9,16)` |
| Technical limitations | Keep the 9 px top (players stand on it) |
| Recommended visual direction | Cosy but clean: navy blanket with a teal stripe, white frame, a folded blanket at the foot. Must look good in a quarters room beside a locker and a chair. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `chair/`<br>• `chair/chair.bbmodel`<br>• `chair/chair.json`<br>• `chair/chair_0.png`<br>• `chair/chair_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (11 elements)`; code `com/starhaven/block/InteractiveBlocks.java (chair)`, `com/starhaven/furniture/Furniture.java (sit)` |
| Technical limitations | Cushion top must stay at 8 px (seat offset 0.5) |
| Recommended visual direction | Office/crew chair: navy cushion, white shell back, graphite swivel base. Should not look like a cube with a back. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `table/`<br>• `table/table.bbmodel`<br>• `table/table.json`<br>• `table/table_0.png`<br>• `table/table_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (3 elements)`; code `com/starhaven/block/InteractiveBlocks.java (Table: top 0,13,0-16,16,16 + pedestal 5,0,5-11,13,11)` |
| Technical limitations | Not facing: must look right from all four sides; tiles side by side |
| Recommended visual direction | Slim top (2-3 px) with a lit edge line optional, flared foot. Tables placed in a row should read as one long table (edge band only on the outer rim is not possible without connections - keep it subtle). |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `locker/`<br>• `locker/locker.bbmodel`<br>• `locker/locker.json`<br>• `locker/locker_0.png`<br>• `locker/locker_preview.png` |
| Rendering today | baked_json (orientable cube, cutout); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/LockerBlock.java` |
| Technical limitations | Full-cube shape (LockerBlock has no shape); keep the body to the full cell or Claude adds a shape |
| Recommended visual direction | A real crew locker: white door recessed 0.5 px into a graphite frame, vent louvres at top, orange name tag, steel handle. Not a painted cube. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `equipment_rack/`<br>• `equipment_rack/equipment_rack.bbmodel`<br>• `equipment_rack/equipment_rack.json`<br>• `equipment_rack/equipment_rack_0.png`<br>• `equipment_rack/equipment_rack_preview.png` |
| Rendering today | baked_json (orientable cube, cutout); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/block/LockerBlock.java` |
| Technical limitations | Full-cube collision |
| Recommended visual direction | Open frame with negative space: graphite uprights, a hanging white helmet and oxygen bottle, orange tool clips. Distinct from the Locker at a glance. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `wall_lamp/`<br>• `wall_lamp/wall_lamp.bbmodel`<br>• `wall_lamp/wall_lamp.json`<br>• `wall_lamp/wall_lamp_0.png`<br>• `wall_lamp/wall_lamp_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (4 elements)`; code `com/starhaven/block/InteractiveBlocks.java (wallLamp, box 4,4,12-12,12,16)` |
| Technical limitations | none |
| Recommended visual direction | Warm-white diffuser in a white housing with a graphite hood; matches ceiling panels. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/status_display/body.json`<br>`assets/starhaven/textures/block/machine/status_display_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/status_display_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/status_display.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/status_display.json -> parent starhaven:block/machine/status_display/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x12x2 model px; flat screen on the wall side |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,2,14 to 15,14,16 |
| Selection shape | same |
| Visible components | bezel; screen with status bars; mount |
| Inputs / outputs | right-click: status |
| Transparent parts | none |
| Emissive parts | screen (always) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `status_display/`<br>• `status_display/status_display.bbmodel`<br>• `status_display/status_display.json`<br>• `status_display/status_display_0.png`<br>• `status_display/status_display_screen.png`<br>• `status_display/status_display_screen.png.mcmeta`<br>• `status_display/status_display_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (5 elements)`; code `com/starhaven/block/InteractiveBlocks.java (statusDisplay, box 1,2,14-15,14,16)` |
| Technical limitations | Screen content is static art |
| Recommended visual direction | Thin graphite bezel, cyan UI with O2/power bars; screen 0.5 px proud of the bezel. |
| Animation | continuous — `screen` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:status_display)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `shelter_wall/`<br>• `shelter_wall/shelter_wall.png` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_textures_stage3.py`; code `com/starhaven/registry/ModBlocks.java (HabitatGlassBlock)` |
| Technical limitations | Tiles in walls |
| Recommended visual direction | Quilted inflatable fabric look, seam every 8 px, one reflective strip. |
| Animation | static (no moving or changing parts) |

## Station components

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
| Required replacement paths | `assets/starhaven/models/block/machine/docking_port/body.json`<br>`assets/starhaven/models/block/machine/docking_port/{lit,unlit}.json (state parts, multipart)`<br>`assets/starhaven/models/block/machine/docking_port/ber_{arm_upper,arm_lower,umbilical_head}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/docking_port_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/docking_port_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/docking_port.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/docking_port.json -> parent starhaven:block/machine/docking_port/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; clamp arm may reach forward to z -6 (over the pad edge) when docked; nothing above y 20 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | target: pedestal box; the arm is visual only |
| Visible components | pedestal with a name plate and status screen on the pad side; hero: folding clamp arm with an umbilical connector (fuel orange + O2 blue + power cable) reaching towards the pad; beacon light on top: aviation red always, green while docked; hazard stripes on the arm; fuel/air/power glands on the back |
| Inputs / outputs | front: the pad (craft land there); back/sides: power grid, oxygen network; fuel: tanks within 8 blocks (no pipe); right-click: status screen |
| Transparent parts | beacon lens (tint 10 when on) |
| Emissive parts | beacon (red always via tint 9; green lamp lit); pad-side screen |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `docking_port/`<br>• `docking_port/docking_port.bbmodel`<br>• `docking_port/docking_port_0.png`<br>• `docking_port/docking_port_beacon.png`<br>• `docking_port/docking_port_beacon.png.mcmeta`<br>• `docking_port/docking_port_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/DockingPortBlock.java`, `com/starhaven/machine/DockingPortBlockEntity.java`, `com/starhaven/odyssey/OdysseyLayout.java (BAYS)` |
| Technical limitations | Only `lit` (docked) is synced: arm extend/fold can be driven by it; refuelling/charging activity is not synced; Hangar bays sit in the Odyssey interior: the arm must not clip the bay walls (keep within z -6..16, x 0..16) |
| Recommended visual direction | Clamp arm with an umbilical connector and a beacon light (STAGE7_MACHINE_MODELS). That list says the arm "folds when a ship is docked"; we recommend the reverse so the umbilical visibly connects: folded and stowed while the pad is empty, reaching out over the pad edge while a craft is docked. White pedestal, graphite arm with yellow-black hazard bands, colour-coded umbilical lines (orange fuel, blue O2, copper power). |
| Animation | interaction, continuous — `clamp_arm`, `beacon`, `docked_lamp` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:docking_port)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `landing_pad/`<br>• `landing_pad/landing_pad.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles in large areas: no strong per-block motif |
| Recommended visual direction | Graphite deck with subtle panel seams every 16 px and scorch-resistant matte finish; separate side texture. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `landing_pad_marking/`<br>• `landing_pad_marking/landing_pad_marking.png` |
| Rendering today | baked_json (cube_all with facing variants); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (HorizontalDirectionalBlock)` |
| Technical limitations | Texture on the top only matters |
| Recommended visual direction | Yellow/white chevron with a worn edge; arrow points north in the north model. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/landing_light/body.json`<br>`assets/starhaven/textures/block/machine/landing_light_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/landing_light_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/landing_light.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/landing_light.json -> parent starhaven:block/machine/landing_light/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x6x16 model px; recommended: a low flush-mounted light (y 0-6) instead of a glowing cube |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today (a shaped version needs Claude to add a shape) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Visible components | low armoured housing; domed cyan lens; guard bars |
| Inputs / outputs | none |
| Transparent parts | lens (tint 10) |
| Emissive parts | lens (always) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `landing_light/`<br>• `landing_light/landing_light.bbmodel`<br>• `landing_light/landing_light.json`<br>• `landing_light/landing_light_0.png`<br>• `landing_light/landing_light_pulse.png`<br>• `landing_light/landing_light_pulse.png.mcmeta`<br>• `landing_light/landing_light_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage5.py`; code `com/starhaven/registry/ModBlocks.java (plain Block)` |
| Technical limitations | Not facing: symmetric on all sides |
| Recommended visual direction | Recessed runway-style light: graphite base ring, cyan dome lens, two steel guard bars. |
| Animation | continuous — `pulse` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:landing_light)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `shipyard_console/`<br>• `shipyard_console/shipyard_console.bbmodel`<br>• `shipyard_console/shipyard_console_0.png`<br>• `shipyard_console/shipyard_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/space/Shipyard.java`, `com/starhaven/machine/ShipyardBlockEntity.java`, `com/starhaven/block/PanelMachineBlock.java` |
| Technical limitations | Which ship is docked is not synced; the hologram is generic |
| Recommended visual direction | Console family: white desk, angled cyan screen, graphite base; its own top detail is a cyan ship hologram over a projector disc. |
| Animation | interaction — `hologram_turn`, `screen` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:shipyard_console)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `flagship_yard/`<br>• `flagship_yard/flagship_yard.bbmodel`<br>• `flagship_yard/flagship_yard_0.png`<br>• `flagship_yard/flagship_yard_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/FlagshipYardBlockEntity.java` |
| Technical limitations | Construction stage is not synced to the world; stage lamps can only be all-on/off without a new state |
| Recommended visual direction | More industrial than the Shipyard: graphite frame with hazard stripes, an orange gantry miniature, a big screen. Reads as "build a capital ship here". |
| Animation | processing — `gantry_travel`, `work_lights` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:flagship_yard)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `hub_console/`<br>• `hub_console/hub_console.bbmodel`<br>• `hub_console/hub_console.json`<br>• `hub_console/hub_console_0.png`<br>• `hub_console/hub_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6_infra.py`; code `com/starhaven/infra/InfraBlocks.java`, `com/starhaven/infra/HubConsole.java` |
| Technical limitations | Service on/off is not synced; only "registered" (lit) |
| Recommended visual direction | Console family; top detail is a flat holo-table showing the station and a moored ship silhouette. |
| Animation | powered — `registered` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:hub_console)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `garage_console/`<br>• `garage_console/garage_console.bbmodel`<br>• `garage_console/garage_console.json`<br>• `garage_console/garage_console_0.png`<br>• `garage_console/garage_console_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage3.py (5 elements)`; code `com/starhaven/vehicle/Garage.java (ConsoleBlock, box 1,2,14-15,14,16)` |
| Technical limitations | lit never changes in play |
| Recommended visual direction | Matches the Status Display bezel; amber vehicle icon. |
| Animation | static (no moving or changing parts) |

## Ship interior

The Odyssey's functional blocks and the Wayfarer interior. The Odyssey's large handcrafted interior (OdysseyLayout / generate_odyssey.py) stays a building; only blocks are specced. System blocks are placed by OdysseyFitout at fixed anchors (OdysseyLayout.java, local coordinates, lower deck floor y 0, upper deck floor y 7); they are unbreakable and have no item, and any model bigger than one block needs Claude to check clearance at the anchor first. The hangar bay ports are Docking Ports (Station section); the Odyssey lab uses the Research Station (Science section); berths use the Bunk and Locker (Habitat section).

Skipped (fine surface blocks): `odyssey_hull` (8 styles), `odyssey_deck` (10 styles), `odyssey_viewport`, `odyssey_wall_panel`, `odyssey_wall_panel_dark`, `odyssey_wainscot`, `odyssey_floor_tile`, `odyssey_floor_grate`, `odyssey_carpet`, `odyssey_frame`, `odyssey_vent`, `odyssey_beam` - clean tiling 16x16 pixel art (docs/art/contact_sheet_odyssey.png).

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
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_reactor/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_reactor_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/odyssey_reactor_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/odyssey_reactor.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; per STAGE7_MACHINE_MODELS a tall containment column: up to 1x2x1 (y 0-32) if Claude confirms headroom at the anchor and adds a part cell; otherwise 1 block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | hero: containment column with a glass mid-section showing the plasma; magnet rings; conduits fanning out at the base; control panel on the front (status + switch) |
| Inputs / outputs | right-click: reactor panel |
| Transparent parts | glass mid-section (tint 10 with the plasma behind) |
| Emissive parts | plasma, panel |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_reactor/`<br>• `odyssey_reactor/odyssey_reactor.bbmodel`<br>• `odyssey_reactor/odyssey_reactor.json`<br>• `odyssey_reactor/odyssey_reactor_0.png`<br>• `odyssey_reactor/odyssey_reactor_plasma_swirl.png`<br>• `odyssey_reactor/odyssey_reactor_plasma_swirl.png.mcmeta`<br>• `odyssey_reactor/odyssey_reactor_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/OdysseyLayout.java` |
| Technical limitations | No block state for on/off or load: the reactor's running state lives in the vessel record; animation can only be constant unless Claude adds a synced state (proposed `lit`) |
| Recommended visual direction | Ship version of the Fusion Reactor pilot (strongest pilot model): orange plasma in a glass column, white magnet rings, graphite frame, copper conduits. |
| Animation | continuous, powered — `plasma_swirl` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_reactor)) |

#### Also reviewed as power generation

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

**Odyssey Reactor** · Stage 6 (Odyssey flagship) · priority **high** · status **needs_new** · 🛠 to be built from this spec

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
| Animation | continuous, powered — `plasma_swirl` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_reactor)) |
| Texture | 16 px/block, 64×64 atlas pages `odyssey_reactor_<n>.png` |
| Deliver | format `java_block_model`, folder `odyssey_reactor/`<br>• `odyssey_reactor/odyssey_reactor.bbmodel`<br>• `odyssey_reactor/odyssey_reactor.json`<br>• `odyssey_reactor/odyssey_reactor_0.png`<br>• `odyssey_reactor/odyssey_reactor_plasma_swirl.png`<br>• `odyssey_reactor/odyssey_reactor_plasma_swirl.png.mcmeta`<br>• `odyssey_reactor/odyssey_reactor_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/odyssey_reactor/body.json`<br>• `assets/starhaven/textures/block/machine/odyssey_reactor_<n>.png — texture refs starhaven:block/machine/odyssey_reactor_<n>` |
| Limitations | • Fixed spot in the generated interior: must stay 1 block (a taller reactor would need the interior regenerated).<br>• Shape is `Shapes.block()`; non-cube needs `noOcclusion()` (code). |
| Visual direction | The ship's heart: a glowing violet filament in a crisp white/graphite column, matching the Fusion Reactor family. |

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
| Required replacement paths | `assets/starhaven/models/block/machine/ship_power_tap/body.json`<br>`assets/starhaven/textures/block/machine/ship_power_tap_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_power_tap_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/ship_power_tap.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; a wall plate on a full-cube wall block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front plate with a breaker switch and a cable gland; flow indicator (two arrows: in/out); label |
| Inputs / outputs | interior grid / network on every side; right-click: status |
| Transparent parts | none |
| Emissive parts | flow indicator when lit |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `ship_power_tap/`<br>• `ship_power_tap/ship_power_tap.bbmodel`<br>• `ship_power_tap/ship_power_tap.json`<br>• `ship_power_tap/ship_power_tap_0.png`<br>• `ship_power_tap/ship_power_tap_flow_chase.png`<br>• `ship_power_tap/ship_power_tap_flow_chase.png.mcmeta`<br>• `ship_power_tap/ship_power_tap_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/PowerTapBlockEntity.java` |
| Technical limitations | Direction of flow is not synced (only "moving") |
| Recommended visual direction | Labelled service plates per STAGE7_MACHINE_MODELS: orange breaker and copper gland on a white wall plate, colour-coded yellow/orange. |
| Animation | processing, powered — `flow_chase`, `flow_display` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ship_power_tap)) |

#### Also reviewed as energy storage

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

**Ship Power Tap** · Stage 6 (Odyssey) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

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
| Animation | processing, powered — `flow_chase`, `flow_display` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ship_power_tap)) |
| Texture | 16 px/block, 64×64 atlas pages `ship_power_tap_<n>.png` |
| Deliver | format `java_block_model`, folder `ship_power_tap/`<br>• `ship_power_tap/ship_power_tap.bbmodel`<br>• `ship_power_tap/ship_power_tap.json`<br>• `ship_power_tap/ship_power_tap_0.png`<br>• `ship_power_tap/ship_power_tap_flow_chase.png`<br>• `ship_power_tap/ship_power_tap_flow_chase.png.mcmeta`<br>• `ship_power_tap/ship_power_tap_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/ship_power_tap/body.json`<br>• `assets/starhaven/models/block/machine/ship_power_tap/lit.json`<br>• `assets/starhaven/models/block/machine/ship_power_tap/unlit.json`<br>• `assets/starhaven/textures/block/machine/ship_power_tap_<n>.png — texture refs starhaven:block/machine/ship_power_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Ship systems family: white panel, yellow power accent, crisp label. |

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
| Required replacement paths | `assets/starhaven/models/block/machine/life_support_core/body.json`<br>`assets/starhaven/models/block/machine/life_support_core/ber_{fan}.json (moving parts for a BER)`<br>`assets/starhaven/textures/block/machine/life_support_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/life_support_core_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/life_support_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; up to 1x2x1 under the same condition as the reactor |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | stacked modules: water tank at the bottom (window); electrolyser cells (bubbles); hero: air scrubber with fans at the top; status screen |
| Inputs / outputs | right-click: life-support panel |
| Transparent parts | water window, electrolyser glass (tint 8) |
| Emissive parts | status screen |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `life_support_core/`<br>• `life_support_core/life_support_core.bbmodel`<br>• `life_support_core/life_support_core_0.png`<br>• `life_support_core/life_support_core_bubbles.png`<br>• `life_support_core/life_support_core_bubbles.png.mcmeta`<br>• `life_support_core/life_support_core_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java` |
| Technical limitations | No state: always running visually |
| Recommended visual direction | Tall column of modules, teal life-support tags and O2-blue pipes; bubbles in glass like the Oxygen Generator pilot. |
| Animation | continuous — `scrubber_fan`, `bubbles` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:life_support_core)) |

#### Also reviewed as oxygen & life support

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

**Life-Support Core** · Stage 6 (Odyssey) · priority **high** · status **needs_new** · 🛠 to be built from this spec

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
| State layers | • `body` — always<br>• `fan` — BER |
| Animation | continuous — `scrubber_fan`, `bubbles` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:life_support_core)) |
| Texture | 16 px/block, 64×64 atlas pages `life_support_core_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `life_support_core/`<br>• `life_support_core/life_support_core.bbmodel`<br>• `life_support_core/life_support_core_0.png`<br>• `life_support_core/life_support_core_bubbles.png`<br>• `life_support_core/life_support_core_bubbles.png.mcmeta`<br>• `life_support_core/life_support_core_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/life_support_core/body.json`<br>• `assets/starhaven/models/block/machine/life_support_core/ber_fan.json`<br>• `assets/starhaven/textures/block/machine/life_support_core_<n>.png — texture refs starhaven:block/machine/life_support_core_<n>` |
| Limitations | • Fixed spot in the generated interior: stay 1 block.<br>• Needs `noOcclusion()` for a non-cube. |
| Visual direction | Ship systems family: teal accent, white modules, a calm turning fan. |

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
| Required replacement paths | `assets/starhaven/models/block/machine/ship_oxygen_tap/body.json`<br>`assets/starhaven/textures/block/machine/ship_oxygen_tap_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_oxygen_tap_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/ship_oxygen_tap.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; a wall plate on a full-cube wall block |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | front plate with a valve wheel; flow indicator; pressure gauge; label |
| Inputs / outputs | interior grid / network on every side; right-click: status (OxygenTapBlockEntity.use) |
| Transparent parts | gauge glass |
| Emissive parts | flow indicator when lit |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `ship_oxygen_tap/`<br>• `ship_oxygen_tap/ship_oxygen_tap.bbmodel`<br>• `ship_oxygen_tap/ship_oxygen_tap_0.png`<br>• `ship_oxygen_tap/ship_oxygen_tap_flow_chase.png`<br>• `ship_oxygen_tap/ship_oxygen_tap_flow_chase.png.mcmeta`<br>• `ship_oxygen_tap/ship_oxygen_tap_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java`, `com/starhaven/odyssey/OxygenTapBlockEntity.java` |
| Technical limitations | Direction of flow is not synced (only "moving") |
| Recommended visual direction | Labelled service plates per STAGE7_MACHINE_MODELS: blue valve wheel and gauge on a white wall plate, colour-coded O2 blue. |
| Animation | processing, powered, interaction — `flow_chase`, `valve_wheel` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ship_oxygen_tap)) |

#### Also reviewed as oxygen & life support

The second machine workstream described this block too. Where it differs from the table above, the table above and the manifest entry win; the notes below add detail.

**Ship Oxygen Tap** · Stage 6 (Odyssey) · priority **medium** · status **needs_new** · 🛠 to be built from this spec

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
| State layers | • `body` — always<br>• `lit` — lit=true<br>• `unlit` — lit=false<br>• `wheel` — BER (optional) |
| Animation | processing, powered, interaction — `flow_chase`, `valve_wheel` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ship_oxygen_tap)) |
| Texture | 16 px/block, 64×64 atlas pages `ship_oxygen_tap_<n>.png` |
| Deliver | format `bbmodel_block_animated`, folder `ship_oxygen_tap/`<br>• `ship_oxygen_tap/ship_oxygen_tap.bbmodel`<br>• `ship_oxygen_tap/ship_oxygen_tap_0.png`<br>• `ship_oxygen_tap/ship_oxygen_tap_flow_chase.png`<br>• `ship_oxygen_tap/ship_oxygen_tap_flow_chase.png.mcmeta`<br>• `ship_oxygen_tap/ship_oxygen_tap_preview.png` |
| Final paths (ours) | • `assets/starhaven/models/block/machine/ship_oxygen_tap/body.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/lit.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/unlit.json`<br>• `assets/starhaven/models/block/machine/ship_oxygen_tap/ber_wheel.json`<br>• `assets/starhaven/textures/block/machine/ship_oxygen_tap_<n>.png — texture refs starhaven:block/machine/ship_oxygen_tap_<n>` |
| Limitations | • Not `noOcclusion()` today. |
| Visual direction | Ship systems family: white, O₂-blue, a chunky valve wheel. |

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
| Required replacement paths | `assets/starhaven/models/block/machine/helm_console/body.json`<br>`assets/starhaven/textures/block/machine/helm_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/helm_console_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/helm_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x14x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,14,16 |
| Selection shape | same |
| Visible components | hero: angled main flight screen with a star chart; throttle lever and joystick; side screens; lit button rows; pedestal with knee recess |
| Inputs / outputs | right-click: helm |
| Transparent parts | none |
| Emissive parts | screens and buttons (always) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `helm_console/`<br>• `helm_console/helm_console.bbmodel`<br>• `helm_console/helm_console.json`<br>• `helm_console/helm_console_0.png`<br>• `helm_console/helm_console_chart_screen.png`<br>• `helm_console/helm_console_chart_screen.png.mcmeta`<br>• `helm_console/helm_console_preview.png` |
| Rendering today | baked_json (cutout); generator `tools/art/generate_textures_stage2.py (4 elements)`; code `com/starhaven/block/InteractiveBlocks.java (helm, box 0,0,0-16,14,16)`, `com/starhaven/space/Panels.java (openHelm)` |
| Technical limitations | No state: always on |
| Recommended visual direction | The most important console in the game: wide wrap-around screen, two control sticks, white shell, graphite deck, cyan/amber lights. Must look right from the captain chair behind it. |
| Animation | continuous — `chart_screen` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:helm_console)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/engineering_console/body.json`<br>`assets/starhaven/textures/block/machine/engineering_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/engineering_console_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/engineering_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | upright panel with analogue gauges (fuel, power, drive temperature); breaker switches; small screen; pipe and cable runs behind a grille |
| Inputs / outputs | right-click: engineering panel |
| Transparent parts | gauge glass |
| Emissive parts | gauge backlights, screen |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `engineering_console/`<br>• `engineering_console/engineering_console.bbmodel`<br>• `engineering_console/engineering_console.json`<br>• `engineering_console/engineering_console_0.png`<br>• `engineering_console/engineering_console_gauge_needles.png`<br>• `engineering_console/engineering_console_gauge_needles.png.mcmeta`<br>• `engineering_console/engineering_console_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/InteractiveBlocks.java (engineering, full cube)` |
| Technical limitations | Full-cube collision |
| Recommended visual direction | Engine-room panel: gauges, orange breakers, exposed copper bus bars behind a mesh at the bottom. Distinct from the helm (gauges vs screens). |
| Animation | continuous — `gauge_needles` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:engineering_console)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vessel_hatch/`<br>• `vessel_hatch/vessel_hatch.bbmodel`<br>• `vessel_hatch/vessel_hatch.json`<br>• `vessel_hatch/vessel_hatch_0.png`<br>• `vessel_hatch/vessel_hatch_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/block/InteractiveBlocks.java (hatch, full cube)`, `com/starhaven/space/Vessels.java` |
| Technical limitations | Full cube; it is part of the interior wall |
| Recommended visual direction | Matches the Habitat Port hatch at 1x1: graphite ring, white leaf, orange wheel, green EXIT lamp. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vessel_hull/`<br>• `vessel_hull/vessel_hull.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vessel_floor/`<br>• `vessel_floor/vessel_floor.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vessel_window/`<br>• `vessel_window/vessel_window.png` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `vessel_light/`<br>• `vessel_light/vessel_light.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage2.py`; code `com/starhaven/registry/ModBlocks.java` |
| Technical limitations | Tiles across the whole interior |
| Recommended visual direction | Bring the Wayfarer interior to the Odyssey decor standard (odyssey_wall_panel / floor / viewport): same white enamel and graphite, but the Wayfarer keeps its navy floor as its identity. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `bbmodel_block_animated`, folder `nav_table/`<br>• `nav_table/nav_table.bbmodel`<br>• `nav_table/nav_table_0.png`<br>• `nav_table/nav_table_preview.png` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,13,16)` |
| Technical limitations | Hologram above y 13 must stay clear of the collision (visual only) |
| Recommended visual direction | Holo-table: graphite table with white rim, cyan/violet star map, a floating planet hologram. |
| Animation | continuous — `hologram` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:nav_table)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/comms_console/body.json`<br>`assets/starhaven/textures/block/machine/comms_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/comms_console_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/comms_console.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x14x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,14,16 |
| Selection shape | same |
| Visible components | console with a crew roster screen; microphone/headset on a hook; small antenna stub; signal meter |
| Inputs / outputs | right-click: roles panel |
| Transparent parts | none |
| Emissive parts | screen, signal meter |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `comms_console/`<br>• `comms_console/comms_console.bbmodel`<br>• `comms_console/comms_console.json`<br>• `comms_console/comms_console_0.png`<br>• `comms_console/comms_console_signal_meter.png`<br>• `comms_console/comms_console_signal_meter.png.mcmeta`<br>• `comms_console/comms_console_preview.png` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,14,16)` |
| Technical limitations | none |
| Recommended visual direction | Console family, green roster screen, headset hanging on the side. |
| Animation | continuous — `signal_meter` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:comms_console)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/medical_station/body.json`<br>`assets/starhaven/textures/block/machine/medical_station_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/medical_station_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/medical_station.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x12x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,0 to 16,12,16 |
| Selection shape | same |
| Visible components | treatment couch / scanner bed at 12 px; scanner arm over it; vitals screen; red cross marking |
| Inputs / outputs | right-click: heal |
| Transparent parts | none |
| Emissive parts | vitals screen, scanner light |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `medical_station/`<br>• `medical_station/medical_station.bbmodel`<br>• `medical_station/medical_station.json`<br>• `medical_station/medical_station_0.png`<br>• `medical_station/medical_station_vitals.png`<br>• `medical_station/medical_station_vitals.png.mcmeta`<br>• `medical_station/medical_station_preview.png` |
| Rendering today | baked_json (1 element); generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 0,0,0-16,12,16)` |
| Technical limitations | none |
| Recommended visual direction | Clean white medical bay furniture, mint-green pad, red cross, a scanner arch. |
| Animation | continuous — `vitals` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:medical_station)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `berth_plaque/`<br>• `berth_plaque/berth_plaque.bbmodel`<br>• `berth_plaque/berth_plaque.json`<br>• `berth_plaque/berth_plaque_0.png`<br>• `berth_plaque/berth_plaque_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_textures_stage6.py`; code `com/starhaven/odyssey/OdysseyBlocks.java (box 3,4,14-13,12,16)` |
| Technical limitations | Owner is not synced to the world: no "claimed" look |
| Recommended visual direction | Matches the Odyssey signs (navy with white pictogram), 1 px bevel. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/odyssey_console/body.json`<br>`assets/starhaven/textures/block/machine/odyssey_console_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/odyssey_console_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/odyssey_console.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/odyssey_console.json -> parent starhaven:block/machine/odyssey_console/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x13x13 model px; z 3-16 |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 0,0,3 to 16,13,16 |
| Selection shape | same |
| Visible components | sloped desk top with a screen; button strip; kick panel |
| Inputs / outputs | right-click: message |
| Transparent parts | none |
| Emissive parts | screen |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_console/`<br>• `odyssey_console/odyssey_console.bbmodel`<br>• `odyssey_console/odyssey_console.json`<br>• `odyssey_console/odyssey_console_0.png`<br>• `odyssey_console/odyssey_console_screen.png`<br>• `odyssey_console/odyssey_console_screen.png.mcmeta`<br>• `odyssey_console/odyssey_console_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (2 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java (box 0,0,3-16,13,16)` |
| Technical limitations | none |
| Recommended visual direction | The generic console of the family the Shipyard/Hub/Project consoles share; give it the sloped top in real geometry (22.5 deg). |
| Animation | continuous — `screen` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_console)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/deck_map_terminal/body.json`<br>`assets/starhaven/textures/block/machine/deck_map_terminal_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/deck_map_terminal_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/deck_map_terminal.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/deck_map_terminal.json -> parent starhaven:block/machine/deck_map_terminal/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 14x16x2 model px; wall panel |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | box 1,0,14 to 15,16,16 |
| Selection shape | same |
| Visible components | tall screen with a deck plan; "you are here" blinking dot; frame |
| Inputs / outputs | right-click: deck map |
| Transparent parts | none |
| Emissive parts | screen |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `deck_map_terminal/`<br>• `deck_map_terminal/deck_map_terminal.bbmodel`<br>• `deck_map_terminal/deck_map_terminal.json`<br>• `deck_map_terminal/deck_map_terminal_0.png`<br>• `deck_map_terminal/deck_map_terminal_you_are_here_blink.png`<br>• `deck_map_terminal/deck_map_terminal_you_are_here_blink.png.mcmeta`<br>• `deck_map_terminal/deck_map_terminal_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (DeckMapTerminalBlock, box 1,0,14-15,16,16)` |
| Technical limitations | none |
| Recommended visual direction | Portrait screen in a white frame, cyan plan lines. |
| Animation | continuous — `you_are_here_blink` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:deck_map_terminal)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_captain_chair/`<br>• `odyssey_captain_chair/odyssey_captain_chair.bbmodel`<br>• `odyssey_captain_chair/odyssey_captain_chair.json`<br>• `odyssey_captain_chair/odyssey_captain_chair_0.png`<br>• `odyssey_captain_chair/odyssey_captain_chair_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (6 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java`, `com/starhaven/furniture/Furniture.java` |
| Technical limitations | Cushion top at 9 px |
| Recommended visual direction | Command chair: navy upholstery, white shell, armrest panels; must look good from behind (the bridge view). |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_sofa/`<br>• `odyssey_sofa/odyssey_sofa.bbmodel`<br>• `odyssey_sofa/odyssey_sofa.json`<br>• `odyssey_sofa/odyssey_sofa_0.png`<br>• `odyssey_sofa/odyssey_sofa_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py (3 elements)`; code `com/starhaven/odyssey/OdysseyDecor.java (seat 0,0,1-16,8,16 + back 0,8,13-16,16,16)` |
| Technical limitations | No connection states: ends of a row cannot get armrests; keep sides plain so rows join seamlessly |
| Recommended visual direction | Soft quilted navy cushions with stitch lines, white shell; seamless when tiled. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_counter/`<br>• `odyssey_counter/odyssey_counter.bbmodel`<br>• `odyssey_counter/odyssey_counter.json`<br>• `odyssey_counter/odyssey_counter_0.png`<br>• `odyssey_counter/odyssey_counter_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (box 0,0,0-16,15,16)` |
| Technical limitations | Tiles side by side |
| Recommended visual direction | Cabinetry with real drawer relief. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_tank/`<br>• `odyssey_tank/odyssey_tank.bbmodel`<br>• `odyssey_tank/odyssey_tank.json`<br>• `odyssey_tank/odyssey_tank_0.png`<br>• `odyssey_tank/odyssey_tank_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java` |
| Technical limitations | Full cube; stacking tanks should look continuous |
| Recommended visual direction | Rounded tank in real geometry (14 px body, 1 px caps) inside a frame so stacks read as one tall tank. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_railing/`<br>• `odyssey_railing/odyssey_railing.bbmodel`<br>• `odyssey_railing/odyssey_railing.json`<br>• `odyssey_railing/odyssey_railing_0.png`<br>• `odyssey_railing/odyssey_railing_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (RailingBlock)` |
| Technical limitations | No corner piece |
| Recommended visual direction | Thin steel rails, yellow top rail, posts on 0 and 16 so rows share posts visually. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json + block colour provider (tintindex 0); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (box 1,6,15-15,10,16)`, `com/starhaven/client/habitat/HabitatClient.java (colour provider)` |
| Technical limitations | The light face must keep tintindex 0 (theme colour); other faces must have no tintindex |
| Recommended visual direction | Keep. |
| Animation | environment — `theme_colour` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_light_strip)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json + block colour provider (tintindex 0); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java` |
| Technical limitations | Keep tintindex 0 on light faces only |
| Recommended visual direction | Keep. |
| Animation | environment (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json (18 models); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (SignBlock, box 1,1,15-15,15,16, noCollission)` |
| Technical limitations | Pictograms are 16x16: one per room value |
| Recommended visual direction | Keep; reference for all ship signage. |
| Animation | interaction — `symbol_change` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_sign)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as nothing to deliver (kept as the style reference) |
| Rendering today | baked_json (4 models); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (ArrowSignBlock)` |
| Technical limitations | none |
| Recommended visual direction | Keep. |
| Animation | interaction (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_conduit/`<br>• `odyssey_conduit/odyssey_conduit.bbmodel`<br>• `odyssey_conduit/odyssey_conduit.json`<br>• `odyssey_conduit/odyssey_conduit_0.png`<br>• `odyssey_conduit/odyssey_conduit_preview.png` |
| Rendering today | baked_json; generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (ConduitBlock)` |
| Technical limitations | Full cube (it is a conductor that players tile) |
| Recommended visual direction | Real pipes in relief (2-3 px) inside a tray rather than painted stripes. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `odyssey_hangar_field/`<br>• `odyssey_hangar_field/odyssey_hangar_field.png`<br>• `odyssey_hangar_field/odyssey_hangar_field_shimmer.png`<br>• `odyssey_hangar_field/odyssey_hangar_field_shimmer.png.mcmeta` |
| Rendering today | baked_json (cube_all, translucent); generator `tools/art/generate_odyssey_decor.py`; code `com/starhaven/odyssey/OdysseyDecor.java (HangarFieldBlock)` |
| Technical limitations | Must stay very transparent: craft are seen through it |
| Recommended visual direction | Faint cyan hex field, brighter on cell edges, slow shimmer. |
| Animation | continuous — `shimmer` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:odyssey_hangar_field)) |

## Other functional and decorative blocks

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
| Required replacement paths | `assets/starhaven/models/block/machine/survey_beacon/body.json`<br>`assets/starhaven/textures/block/machine/survey_beacon_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/survey_beacon_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/survey_beacon.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/survey_beacon.json -> parent starhaven:block/machine/survey_beacon/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 6x14x6 model px; model x/z 6-10, y 0.4-14 |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | box 5,0,5 to 11,14,11 |
| Selection shape | same |
| Visible components | spike/foot driven into the ground (tripod legs); slim mast; hero: lamp head (colour = tintindex 0); small solar collar |
| Inputs / outputs | right-click: rename / recolour |
| Transparent parts | lamp lens |
| Emissive parts | lamp head, tinted by the colour provider (tintindex 0 on the lamp faces only) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `survey_beacon/`<br>• `survey_beacon/survey_beacon.bbmodel`<br>• `survey_beacon/survey_beacon.json`<br>• `survey_beacon/survey_beacon_0.png`<br>• `survey_beacon/survey_beacon_lamp_blink.png`<br>• `survey_beacon/survey_beacon_lamp_blink.png.mcmeta`<br>• `survey_beacon/survey_beacon_preview.png` |
| Rendering today | baked_json (cutout) + block colour provider (tintindex 0); generator `tools/art/generate_textures_stage3.py (8 elements)`; code `com/starhaven/explore/SurveyBeaconBlock.java (box 5,0,5-11,14,11)`, `com/starhaven/explore/SurveyBeaconBlockEntity.java`, `com/starhaven/client/StarhavenClient.java (colour provider)` |
| Technical limitations | Colours: 2FB3A6, F2922E, 6FD2E8, E0E64A, E8506A, 9C7BFF, 7FD06A, F2F4F6 multiply the lamp texture: draw the lamp in light greys so every colour reads |
| Recommended visual direction | Field marker stake: white mast with orange tape, folding tripod feet, a bright lamp head. |
| Animation | continuous — `lamp_blink` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:survey_beacon)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `broken_machinery/`<br>• `broken_machinery/broken_machinery.bbmodel`<br>• `broken_machinery/broken_machinery.json`<br>• `broken_machinery/broken_machinery_0.png`<br>• `broken_machinery/broken_machinery_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Not facing; looks right from all sides; full collision |
| Recommended visual direction | Per STAGE7_MACHINE_MODELS: a shaped broken version of the machines (bent panels, open covers). Use real geometry inside the cube outline (recesses up to 4 px deep) while keeping the outer silhouette mostly cubic. |
| Animation | static (no moving or changing parts) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `dead_console/`<br>• `dead_console/dead_console.bbmodel`<br>• `dead_console/dead_console.json`<br>• `dead_console/dead_console_0.png`<br>• `dead_console/dead_console_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java (Facing)` |
| Technical limitations | Full collision |
| Recommended visual direction | The same console family as the Odyssey Console, burnt and cracked: sloped top in geometry, dark screen with one cyan crack reflection. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/leaking_reactor_core/body.json`<br>`assets/starhaven/textures/block/machine/leaking_reactor_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/leaking_reactor_core_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/leaking_reactor_core.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | hero: cracked containment column with sickly green glow leaking through fractures; buckled magnet rings; warning trefoil plates; drips of coolant |
| Inputs / outputs | none |
| Transparent parts | cracked glass (tint 10) |
| Emissive parts | green glow in cracks (always) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `leaking_reactor_core/`<br>• `leaking_reactor_core/leaking_reactor_core.bbmodel`<br>• `leaking_reactor_core/leaking_reactor_core.json`<br>• `leaking_reactor_core/leaking_reactor_core_0.png`<br>• `leaking_reactor_core/leaking_reactor_core_leak_flicker.png`<br>• `leaking_reactor_core/leaking_reactor_core_leak_flicker.png.mcmeta`<br>• `leaking_reactor_core/leaking_reactor_core_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (ReactorBlock)`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | No useful state for animation |
| Recommended visual direction | The Odyssey Reactor gone wrong: same column language, green instead of orange, cracked. |
| Animation | continuous — `leak_flicker` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:leaking_reactor_core)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `cryo_pod/`<br>• `cryo_pod/cryo_pod.bbmodel`<br>• `cryo_pod/cryo_pod.json`<br>• `cryo_pod/cryo_pod_0.png`<br>• `cryo_pod/cryo_pod_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java (Facing, animateTick snowflakes)` |
| Technical limitations | Keep it empty: no figure inside |
| Recommended visual direction | White capsule, ice-blue frost, a dim blue interior; eerie but not gory. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/ship_log/body.json`<br>`assets/starhaven/textures/block/machine/ship_log_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/ship_log_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/ship_log.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | Horizontal `facing`. Model it facing NORTH (front = -Z, the face the player looks at); the game turns it with y 90/180/270. Wall-mounted blocks: back against the wall at +Z (z 16). |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | console body like the Dead Console but alive; amber text screen with a blinking cursor; dying battery lamp |
| Inputs / outputs | right-click: read |
| Transparent parts | none |
| Emissive parts | screen (amber) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `ship_log/`<br>• `ship_log/ship_log.bbmodel`<br>• `ship_log/ship_log.json`<br>• `ship_log/ship_log_0.png`<br>• `ship_log/ship_log_cursor_blink.png`<br>• `ship_log/ship_log_cursor_blink.png.mcmeta`<br>• `ship_log/ship_log_preview.png` |
| Rendering today | baked_json (orientable cube); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/ShipLog.java` |
| Technical limitations | log value has no visual |
| Recommended visual direction | Must invite a click amid dark wrecks: amber screen glow, one blinking cursor. |
| Animation | continuous — `cursor_blink` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:ship_log)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/emergency_light/body.json`<br>`assets/starhaven/textures/block/machine/emergency_light_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/emergency_light_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/emergency_light.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/emergency_light.json -> parent starhaven:block/machine/emergency_light/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | caged red lamp set into a hull panel |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | red lamp |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `emergency_light/`<br>• `emergency_light/emergency_light.bbmodel`<br>• `emergency_light/emergency_light.json`<br>• `emergency_light/emergency_light_0.png`<br>• `emergency_light/emergency_light_flicker.png`<br>• `emergency_light/emergency_light_flicker.png.mcmeta`<br>• `emergency_light/emergency_light_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Full cube (wall block) |
| Recommended visual direction | Caged lamp in relief within the cube outline. |
| Animation | continuous — `flicker` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:emergency_light)) |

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
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `hull_breach/`<br>• `hull_breach/hull_breach.bbmodel`<br>• `hull_breach/hull_breach.json`<br>• `hull_breach/hull_breach_0.png`<br>• `hull_breach/hull_breach_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (BreachBlock)` |
| Technical limitations | Full cube; outflow is particles (server) |
| Recommended visual direction | Torn-outward petals in relief (1-3 px) around a dark centre. |
| Animation | static (no moving or changing parts) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/arc_conduit/body.json`<br>`assets/starhaven/models/block/machine/arc_conduit/{active}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/arc_conduit_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/arc_conduit_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/arc_conduit.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | broken cable trunk with exposed copper ends; arc gap |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | arc (active only) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `arc_conduit/`<br>• `arc_conduit/arc_conduit.bbmodel`<br>• `arc_conduit/arc_conduit.json`<br>• `arc_conduit/arc_conduit_0.png`<br>• `arc_conduit/arc_conduit_arc.png`<br>• `arc_conduit/arc_conduit_arc.png.mcmeta`<br>• `arc_conduit/arc_conduit_preview.png` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Hazards.java (ArcBlock)`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Full cube |
| Recommended visual direction | Readable warning: inactive = dark copper ends; active = blue-white arc across the gap. |
| Animation | environment — `arc` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:arc_conduit)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/gravity_eddy/body.json`<br>`assets/starhaven/models/block/machine/gravity_eddy/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/gravity_eddy_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/gravity_eddy_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/gravity_eddy.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | knot of bent space: violet spiral lens |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `gravity_eddy/`<br>• `gravity_eddy/gravity_eddy.bbmodel`<br>• `gravity_eddy/gravity_eddy.json`<br>• `gravity_eddy/gravity_eddy_0.png`<br>• `gravity_eddy/gravity_eddy_idle_drift.png`<br>• `gravity_eddy/gravity_eddy_idle_drift.png.mcmeta`<br>• `gravity_eddy/gravity_eddy_preview.png` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: knot of bent space: violet spiral lens; quiet idle state, unmistakable active state. |
| Animation | environment — `active_phase`, `idle_drift` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:gravity_eddy)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/plasma_lattice/body.json`<br>`assets/starhaven/models/block/machine/plasma_lattice/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/plasma_lattice_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/plasma_lattice_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/plasma_lattice.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | frame of ionised orange filaments around a hot node |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `plasma_lattice/`<br>• `plasma_lattice/plasma_lattice.bbmodel`<br>• `plasma_lattice/plasma_lattice.json`<br>• `plasma_lattice/plasma_lattice_0.png`<br>• `plasma_lattice/plasma_lattice_idle_drift.png`<br>• `plasma_lattice/plasma_lattice_idle_drift.png.mcmeta`<br>• `plasma_lattice/plasma_lattice_preview.png` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: frame of ionised orange filaments around a hot node; quiet idle state, unmistakable active state. |
| Animation | environment — `active_phase`, `idle_drift` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:plasma_lattice)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/signal_source/body.json`<br>`assets/starhaven/models/block/machine/signal_source/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/signal_source_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/signal_source_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/signal_source.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | cyan concentric emitter rings |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `signal_source/`<br>• `signal_source/signal_source.bbmodel`<br>• `signal_source/signal_source.json`<br>• `signal_source/signal_source_0.png`<br>• `signal_source/signal_source_idle_drift.png`<br>• `signal_source/signal_source_idle_drift.png.mcmeta`<br>• `signal_source/signal_source_preview.png` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: cyan concentric emitter rings; quiet idle state, unmistakable active state. |
| Animation | environment — `active_phase`, `idle_drift` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:signal_source)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/strange_object/body.json`<br>`assets/starhaven/models/block/machine/strange_object/{active,idle}.json (state parts, multipart)`<br>`assets/starhaven/textures/block/machine/strange_object_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/strange_object_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/strange_object.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px; may be a shaped object inside the cell (collision stays a full cube unless Claude changes it) |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | smooth lightless ovoid with a faint violet seam |
| Inputs / outputs | scanner target |
| Transparent parts | optional outer shell (tint 10) |
| Emissive parts | core (both states; brighter active) |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `strange_object/`<br>• `strange_object/strange_object.bbmodel`<br>• `strange_object/strange_object.json`<br>• `strange_object/strange_object_0.png`<br>• `strange_object/strange_object_idle_drift.png`<br>• `strange_object/strange_object_idle_drift.png.mcmeta`<br>• `strange_object/strange_object_preview.png` |
| Rendering today | baked_json (2 cube models); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/Anomalies.java`, `com/starhaven/deepspace/Emitter.java` |
| Technical limitations | Should not read as a building block: a floating shaped object is better than a textured cube |
| Recommended visual direction | A phenomenon, not a machine: smooth lightless ovoid with a faint violet seam; quiet idle state, unmistakable active state. |
| Animation | environment — `active_phase`, `idle_drift` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:strange_object)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/tidal_buoy/body.json`<br>`assets/starhaven/textures/block/machine/tidal_buoy_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/tidal_buoy_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/tidal_buoy.json (rewritten by Claude: same properties)` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 12x16x12 model px; recommended shaped buoy inside the cell |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) today |
| Visible components | red/white banded body; flashing lamp on top; antenna |
| Inputs / outputs | none |
| Transparent parts | lamp lens |
| Emissive parts | lamp |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `tidal_buoy/`<br>• `tidal_buoy/tidal_buoy.bbmodel`<br>• `tidal_buoy/tidal_buoy.json`<br>• `tidal_buoy/tidal_buoy_0.png`<br>• `tidal_buoy/tidal_buoy_strobe.png`<br>• `tidal_buoy/tidal_buoy_strobe.png.mcmeta`<br>• `tidal_buoy/tidal_buoy_preview.png` |
| Rendering today | baked_json (cube_all); generator `tools/art/generate_textures_stage6_deepspace.py`; code `com/starhaven/deepspace/DeepSpaceBlocks.java` |
| Technical limitations | Floats in space: must look right from below |
| Recommended visual direction | Space buoy: banded capsule with a top strobe and a whip antenna. |
| Animation | continuous — `strobe` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:tidal_buoy)) |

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
| Required replacement paths | `assets/starhaven/models/block/machine/gravity_well_core/body.json`<br>`assets/starhaven/textures/block/machine/gravity_well_core_0.png (64x64 pages, more as _1, _2 ...)`<br>`assets/starhaven/textures/block/machine/gravity_well_core_<state>.png + .png.mcmeta (animated textures, one per `uv` state)`<br>`assets/starhaven/blockstates/gravity_well_core.json (rewritten by Claude: same properties)`<br>`assets/starhaven/models/item/gravity_well_core.json -> parent starhaven:block/machine/gravity_well_core/item` |
| Dimensions | 1x1x1 block(s) (W x H x D) = 16x16x16 model px |
| Orientation | No orientation: must look right from all four sides. |
| Collision shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Selection shape | full cube 0,0,0 to 16,16,16 (collision = selection) |
| Visible components | umbra stone shell; glowing violet core on the top face; radial cracks |
| Inputs / outputs | none |
| Transparent parts | none |
| Emissive parts | core |
| Texture / model format | 16 px per block; 64×64 texture pages (UV islands), more pages as `_1`, `_2` … Deliver as format `java_block_model`, folder `gravity_well_core/`<br>• `gravity_well_core/gravity_well_core.bbmodel`<br>• `gravity_well_core/gravity_well_core.json`<br>• `gravity_well_core/gravity_well_core_0.png`<br>• `gravity_well_core/gravity_well_core_core_pulse.png`<br>• `gravity_well_core/gravity_well_core_core_pulse.png.mcmeta`<br>• `gravity_well_core/gravity_well_core_preview.png` |
| Rendering today | baked_json (cube_bottom_top); generator `tools/art/generate_textures_stage6_nyx.py`; code `com/starhaven/nyx/GravityWells.java (CoreBlock)`, `com/starhaven/nyx/NyxBlocks.java` |
| Technical limitations | Natural terrain feature: keep the outside stone |
| Recommended visual direction | Stone block with a recessed glowing violet core on top. |
| Animation | continuous — `core_pulse` (details: [ANIMATION_SPECIFICATIONS.md](ANIMATION_SPECIFICATIONS.md#starhaven:gravity_well_core)) |
