# Starhaven asset master list

**Generated** by `tools/assets/master_list.py` from `docs/assets/asset_manifest.json` — do not edit by hand; change the manifest fragments (`docs/assets/manifest/*.json`) and the spec documents, then run `build_manifest.py` and `master_list.py`. The proposed batches and the tracker are in [`ASSET_PROGRESS.md`](ASSET_PROGRESS.md); the rules in [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); the workflow in [`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md).

Status words: `needs_new` = nothing worth keeping exists (or nothing is drawn); `needs_improvement` = replace what exists; `ok_reference` = keep, it is a style reference. "Animated" names the animation classes of [`ANIMATION_SPECIFICATIONS.md`](ANIMATION_SPECIFICATIONS.md) §1 (`no` = a still model).

## Totals

**219 public assets**, plus **50 spoiler assets** (counted below, listed only in `docs/spoilers/assets/`).

### By category

| category | assets | high | medium | low | needs_new | needs_improvement | ok_reference | animated |
|---|---|---|---|---|---|---|---|---|
| [Power generation](#power_generation) | 16 | 5 | 11 | 0 | 10 | 6 | 0 | 12 |
| [Energy storage](#energy_storage) | 5 | 2 | 3 | 0 | 2 | 3 | 0 | 4 |
| [Oxygen and life support](#oxygen_life_support) | 22 | 9 | 4 | 9 | 6 | 9 | 7 | 14 |
| [Industrial](#industrial) | 10 | 2 | 8 | 0 | 6 | 4 | 0 | 10 |
| [Resource extraction](#resource_extraction) | 7 | 0 | 6 | 1 | 6 | 1 | 0 | 7 |
| [Manufacturing](#manufacturing) | 3 | 1 | 2 | 0 | 1 | 2 | 0 | 3 |
| [Agriculture and cooking](#agriculture_cooking) | 3 | 2 | 1 | 0 | 1 | 2 | 0 | 3 |
| [Science](#science) | 10 | 5 | 4 | 1 | 7 | 3 | 0 | 8 |
| [Habitat](#habitat_component) | 22 | 1 | 10 | 11 | 4 | 16 | 2 | 8 |
| [Station](#station_component) | 8 | 3 | 2 | 3 | 5 | 3 | 0 | 5 |
| [Ship interior](#ship_interior) | 28 | 5 | 8 | 15 | 10 | 14 | 4 | 14 |
| [Spacecraft](#spacecraft) | 5 | 2 | 3 | 0 | 0 | 5 | 0 | 5 |
| [Vehicles](#vehicles) | 3 | 1 | 2 | 0 | 0 | 3 | 0 | 3 |
| [Wildlife](#wildlife) | 42 | 3 | 32 | 7 | 0 | 42 | 0 | 42 |
| [Armour](#armor) | 5 | 5 | 0 | 0 | 0 | 5 | 0 | 1 |
| [Tools and weapons](#tools_weapons) | 8 | 2 | 5 | 1 | 1 | 7 | 0 | 6 |
| [Other](#other) | 22 | 0 | 6 | 16 | 6 | 9 | 7 | 11 |
| **all** | **219** | **48** | **107** | **64** | **65** | **134** | **20** | **156** |

### By priority and status

| priority | needs_new | needs_improvement | ok_reference | total |
|---|---|---|---|---|
| high | 25 | 23 | 0 | 48 |
| medium | 38 | 69 | 0 | 107 |
| low | 2 | 42 | 20 | 64 |

### By delivery format

| format | assets |
|---|---|
| `java_block_model` | 89 |
| `bbmodel_entity` | 51 |
| `bbmodel_block_animated` | 47 |
| `item_flat` | 31 |
| `armor_layers` | 1 |

### Spoiler assets (counts only)

Stage 7 equipment families and the guardians are specified in `docs/spoilers/assets/` (hand over without reading). Only their numbers appear here.

| category | assets | high | medium | low |
|---|---|---|---|---|
| armor | 29 | 7 | 22 | 0 |
| tools_weapons | 16 | 2 | 14 | 0 |
| bosses | 5 | 4 | 1 | 0 |
| **all** | **50** | **13** | **37** | **0** |

<a id="power_generation"></a>

## Power generation (16)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:fuel_cell_generator` | Fuel Cell Generator | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fuel_cell_generator) |
| `starhaven:fusion_reactor` | Fusion Reactor | high | needs_improvement | `bbmodel_block_animated` | powered, processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fusion_reactor) |
| `starhaven:fusion_reactor_part` | Fusion Reactor (part cells) | high | needs_improvement | `java_block_model` (with `starhaven:fusion_reactor`) | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fusion_reactor_part) |
| `starhaven:wind_turbine` | Wind Turbine | high | needs_improvement | `bbmodel_block_animated` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:wind_turbine) |
| `starhaven:wind_turbine_part` | Wind Turbine (part cells) | high | needs_improvement | `java_block_model` (with `starhaven:wind_turbine`) | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:wind_turbine_part) |
| `starhaven:advanced_solar_panel` | Advanced Solar Panel | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:advanced_solar_panel) |
| `starhaven:fissure_tap` | Fissure Tap | medium | needs_new | `java_block_model` | powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fissure_tap) |
| `starhaven:geothermal_generator` | Geothermal Generator | medium | needs_new | `java_block_model` | powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:geothermal_generator) |
| `starhaven:geyser_tap` | Geyser Tap | medium | needs_new | `bbmodel_block_animated` | environment, level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:geyser_tap) |
| `starhaven:gravimetric_generator` | Gravimetric Generator | medium | needs_new | `bbmodel_block_animated` | powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:gravimetric_generator) |
| `starhaven:lightning_harvester` | Lightning Harvester | medium | needs_new | `bbmodel_block_animated` | level, interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:lightning_harvester) |
| `starhaven:solar_panel` | Solar Panel | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:solar_panel) |
| `starhaven:tidal_generator` | Tidal Generator | medium | needs_new | `bbmodel_block_animated` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:tidal_generator) |
| `starhaven:updraft_turbine` | Updraft Turbine | medium | needs_new | `bbmodel_block_animated` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:updraft_turbine) |
| `starhaven:vent_generator` | Hydrothermal Vent Generator | medium | needs_new | `bbmodel_block_animated` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vent_generator) |
| `starhaven:wave_generator` | Wave Generator | medium | needs_new | `bbmodel_block_animated` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:wave_generator) |

<a id="energy_storage"></a>

## Energy storage (5)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:battery` | Battery | high | needs_new | `bbmodel_block_animated` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:battery) |
| `starhaven:battery_bank` | Battery Bank | high | needs_improvement | `bbmodel_block_animated` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:battery_bank) |
| `starhaven:power_cable` | Power Cable | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:power_cable) |
| `starhaven:storm_capacitor` | Storm Capacitor | medium | needs_new | `bbmodel_block_animated` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:storm_capacitor) |
| `starhaven:vehicle_charging_pad` | Vehicle Charging Pad | medium | needs_improvement | `java_block_model` | powered, processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vehicle_charging_pad) |

<a id="oxygen_life_support"></a>

## Oxygen and life support (22)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:atmospheric_processor` | Atmospheric Processor | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:atmospheric_processor) |
| `starhaven:high_capacity_oxygen_tank` | High-Capacity Oxygen Tank | high | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:high_capacity_oxygen_tank) |
| `starhaven:large_oxygen_storage_tank` | Large Oxygen Storage Tank | high | needs_new | `java_block_model` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:large_oxygen_storage_tank) |
| `starhaven:oxygen_distributor` | Oxygen Distributor | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:oxygen_distributor) |
| `starhaven:oxygen_generator` | Oxygen Generator | high | needs_improvement | `bbmodel_block_animated` | processing, level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:oxygen_generator) |
| `starhaven:oxygen_refill_station` | Suit Refill Station | high | needs_new | `bbmodel_block_animated` | interaction, powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:oxygen_refill_station) |
| `starhaven:oxygen_storage_tank` | Oxygen Storage Tank | high | needs_new | `java_block_model` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:oxygen_storage_tank) |
| `starhaven:oxygen_tank` | Oxygen Tank | high | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:oxygen_tank) |
| `starhaven:water_extractor` | Water Extractor | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:water_extractor) |
| `starhaven:oxygen_pipe` | Oxygen Pipe | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:oxygen_pipe) |
| `starhaven:shelter_core` | Shelter Core | medium | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:shelter_core) |
| `starhaven:suit_helmet_lamp` | Suit Module: Helmet Lamp | medium | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_helmet_lamp) |
| `starhaven:suit_maneuvering_unit` | Suit Module: Maneuvering Unit | medium | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_maneuvering_unit) |
| `starhaven:emergency_shelter_pack` | Emergency Shelter Pack | low | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:emergency_shelter_pack) |
| `starhaven:oxygen_candle` | Oxygen Candle | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:oxygen_candle) |
| `starhaven:suit_life_support` | Suit Module: Advanced Life Support | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_life_support) |
| `starhaven:suit_oxygen_reserve` | Suit Module: Oxygen Reserve | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_oxygen_reserve) |
| `starhaven:suit_pressure_layer` | Suit Module: Pressure Layer | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_pressure_layer) |
| `starhaven:suit_radiant_shield` | Suit Module: Radiant Heat Shield | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_radiant_shield) |
| `starhaven:suit_radiation_shielding` | Suit Module: Radiation Shielding | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_radiation_shielding) |
| `starhaven:suit_thermal_lining` | Suit Module: Thermal Lining | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:suit_thermal_lining) |
| `starhaven:water_canister` | Water Canister | low | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:water_canister) |

<a id="industrial"></a>

## Industrial (10)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:fuel_refinery` | Fuel Refinery | high | needs_new | `java_block_model` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fuel_refinery) |
| `starhaven:fuel_storage_tank` | Fuel Storage Tank | high | needs_new | `java_block_model` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fuel_storage_tank) |
| `starhaven:arc_furnace` | Arc Furnace | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:arc_furnace) |
| `starhaven:cryo_condenser` | Cryo Condenser | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:cryo_condenser) |
| `starhaven:deep_cryo_plant` | Deep Cryo Plant | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:deep_cryo_plant) |
| `starhaven:induction_furnace` | Induction Furnace | medium | needs_improvement | `java_block_model` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:induction_furnace) |
| `starhaven:regolith_processor` | Regolith Processor | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:regolith_processor) |
| `starhaven:sorting_hub` | Sorting Hub | medium | needs_improvement | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:sorting_hub) |
| `starhaven:storage_vault` | Storage Vault | medium | needs_improvement | `bbmodel_block_animated` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:storage_vault) |
| `starhaven:transfer_node` | Transfer Node | medium | needs_improvement | `java_block_model` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:transfer_node) |

<a id="resource_extraction"></a>

## Resource extraction (7)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:asteroid_drill` | Asteroid Drill | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:asteroid_drill) |
| `starhaven:atmospheric_collector` | Atmospheric Collector | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:atmospheric_collector) |
| `starhaven:deep_drill` | Deep Drill | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:deep_drill) |
| `starhaven:excavator` | Excavator | medium | needs_improvement | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:excavator) |
| `starhaven:methane_harvester` | Methane Harvester | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:methane_harvester) |
| `starhaven:orbital_collector` | Orbital Collector | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:orbital_collector) |
| `starhaven:nebula_gas_collector` | Nebula Gas Collector | low | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:nebula_gas_collector) |

<a id="manufacturing"></a>

## Manufacturing (3)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:fabricator` | Fabricator | high | needs_improvement | `bbmodel_block_animated` | processing, interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:fabricator) |
| `starhaven:auto_fabricator` | Auto-Fabricator | medium | needs_improvement | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:auto_fabricator) |
| `starhaven:orbital_crystallizer` | Orbital Crystallizer | medium | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:orbital_crystallizer) |

<a id="agriculture_cooking"></a>

## Agriculture and cooking (3)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:galley` | Galley | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:galley) |
| `starhaven:hydroponic_tray` | Hydroponic Tray | high | needs_improvement | `java_block_model` | level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:hydroponic_tray) |
| `starhaven:crop_harvester` | Crop Harvester | medium | needs_improvement | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:crop_harvester) |

<a id="science"></a>

## Science (10)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:deep_space_observatory` | Deep-Space Observatory | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:deep_space_observatory) |
| `starhaven:deep_space_relay` | Deep-Space Relay | high | needs_new | `bbmodel_block_animated` | processing, level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:deep_space_relay) |
| `starhaven:interstellar_nav_array` | Interstellar Navigation Array | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:interstellar_nav_array) |
| `starhaven:research_station` | Research Station | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:research_station) |
| `starhaven:survey_scanner` | Orbital Survey Scanner | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:survey_scanner) |
| `starhaven:horizon_array` | Horizon Array | medium | needs_new | `java_block_model` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:horizon_array) |
| `starhaven:lab_bench` | Lab Bench | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:lab_bench) |
| `starhaven:project_console` | Project Console | medium | needs_new | `java_block_model` | processing, level | [machine](MACHINE_SPECIFICATIONS.md#starhaven:project_console) |
| `starhaven:telescope` | Telescope | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:telescope) |
| `starhaven:data_terminal` | Data Terminal (abandoned site) | low | needs_improvement | `java_block_model` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:data_terminal) |

<a id="habitat_component"></a>

## Habitat (22)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:airlock_hatch` | Airlock Hatch | high | needs_new | `java_block_model` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:airlock_hatch) |
| `starhaven:airlock_door` | Airlock Door (prefab module) | medium | needs_improvement | `java_block_model` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:airlock_door) |
| `starhaven:atmosphere_controller` | Atmosphere Controller | medium | needs_improvement | `java_block_model` | powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:atmosphere_controller) |
| `starhaven:bunk` | Bunk | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:bunk) |
| `starhaven:ceiling_panel` | Ceiling Panel | medium | needs_improvement | `java_block_model` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:ceiling_panel) |
| `starhaven:chair` | Chair | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:chair) |
| `starhaven:equipment_rack` | Equipment Rack | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:equipment_rack) |
| `starhaven:habitat_elevator` | Elevator Pad | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:habitat_elevator) |
| `starhaven:habitat_port` | Habitat Port | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:habitat_port) |
| `starhaven:locker` | Locker | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:locker) |
| `starhaven:table` | Table | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:table) |
| `starhaven:display_case` | Display Case | low | ok_reference | `java_block_model` | interaction, continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:display_case) |
| `starhaven:floor_panel` | Floor Panel | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:floor_panel) |
| `starhaven:habitat_hull` | Habitat Hull (prefab module family) | low | ok_reference | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:habitat_hull) |
| `starhaven:hull_panel` | Hull Panel | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:hull_panel) |
| `starhaven:pressure_window` | Pressure Window | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:pressure_window) |
| `starhaven:science_desk` | Science Desk | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:science_desk) |
| `starhaven:shelter_wall` | Emergency Shelter Wall | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:shelter_wall) |
| `starhaven:status_display` | Status Display | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:status_display) |
| `starhaven:storage_cabinet` | Storage Cabinet | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:storage_cabinet) |
| `starhaven:structural_frame` | Structural Frame | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:structural_frame) |
| `starhaven:wall_lamp` | Wall Lamp | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:wall_lamp) |

<a id="station_component"></a>

## Station (8)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:docking_port` | Docking Port | high | needs_new | `bbmodel_block_animated` | interaction, continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:docking_port) |
| `starhaven:flagship_yard` | Flagship Yard | high | needs_new | `bbmodel_block_animated` | processing | [machine](MACHINE_SPECIFICATIONS.md#starhaven:flagship_yard) |
| `starhaven:shipyard_console` | Shipyard Console | high | needs_new | `bbmodel_block_animated` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:shipyard_console) |
| `starhaven:hub_console` | Hub Console | medium | needs_new | `java_block_model` | powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:hub_console) |
| `starhaven:landing_light` | Landing Light | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:landing_light) |
| `starhaven:garage_console` | Garage Console | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:garage_console) |
| `starhaven:landing_pad` | Landing Pad | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:landing_pad) |
| `starhaven:landing_pad_marking` | Landing Pad Marking | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:landing_pad_marking) |

<a id="ship_interior"></a>

## Ship interior (28)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:engineering_console` | Engineering Console | high | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:engineering_console) |
| `starhaven:helm_console` | Helm Console | high | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:helm_console) |
| `starhaven:life_support_core` | Life Support Core | high | needs_new | `bbmodel_block_animated` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:life_support_core) |
| `starhaven:nav_table` | Navigation Table | high | needs_new | `bbmodel_block_animated` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:nav_table) |
| `starhaven:odyssey_reactor` | Odyssey Reactor | high | needs_new | `java_block_model` | continuous, powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_reactor) |
| `starhaven:comms_console` | Comms Console | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:comms_console) |
| `starhaven:medical_station` | Medical Station | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:medical_station) |
| `starhaven:odyssey_captain_chair` | Captain's Chair | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_captain_chair) |
| `starhaven:odyssey_console` | Odyssey Console | medium | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_console) |
| `starhaven:odyssey_sofa` | Odyssey Sofa | medium | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_sofa) |
| `starhaven:ship_oxygen_tap` | Ship Oxygen Tap | medium | needs_new | `bbmodel_block_animated` | processing, powered, interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:ship_oxygen_tap) |
| `starhaven:ship_power_tap` | Ship Power Tap | medium | needs_new | `java_block_model` | processing, powered | [machine](MACHINE_SPECIFICATIONS.md#starhaven:ship_power_tap) |
| `starhaven:vessel_hatch` | Vessel Hatch | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vessel_hatch) |
| `starhaven:berth_plaque` | Berth Plaque | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:berth_plaque) |
| `starhaven:deck_map_terminal` | Deck Map Terminal | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:deck_map_terminal) |
| `starhaven:odyssey_arrow_sign` | Odyssey Arrow Sign | low | ok_reference | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_arrow_sign) |
| `starhaven:odyssey_ceiling_light` | Odyssey Ceiling Light | low | ok_reference | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_ceiling_light) |
| `starhaven:odyssey_conduit` | Odyssey Conduit | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_conduit) |
| `starhaven:odyssey_counter` | Odyssey Counter | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_counter) |
| `starhaven:odyssey_hangar_field` | Hangar Field | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_hangar_field) |
| `starhaven:odyssey_light_strip` | Odyssey Light Strip | low | ok_reference | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_light_strip) |
| `starhaven:odyssey_railing` | Odyssey Railing | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_railing) |
| `starhaven:odyssey_sign` | Odyssey Room Sign | low | ok_reference | `java_block_model` | interaction | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_sign) |
| `starhaven:odyssey_tank` | Odyssey Tank | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:odyssey_tank) |
| `starhaven:vessel_floor` | Vessel Floor (Wayfarer interior) | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vessel_floor) |
| `starhaven:vessel_hull` | Vessel Hull (Wayfarer interior) | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vessel_hull) |
| `starhaven:vessel_light` | Vessel Light (Wayfarer interior) | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vessel_light) |
| `starhaven:vessel_window` | Vessel Window (Wayfarer interior) | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:vessel_window) |

<a id="spacecraft"></a>

## Spacecraft (5)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:kestrel` | Kestrel exploration shuttle | high | needs_improvement | `bbmodel_entity` | entity | [spacecraft](SPACECRAFT_SPECIFICATIONS.md#starhaven:kestrel) |
| `starhaven:skylark` | Skylark shuttle | high | needs_improvement | `bbmodel_entity` | entity | [spacecraft](SPACECRAFT_SPECIFICATIONS.md#starhaven:skylark) |
| `starhaven:condor` | Condor dropship | medium | needs_improvement | `bbmodel_entity` | entity | [spacecraft](SPACECRAFT_SPECIFICATIONS.md#starhaven:condor) |
| `starhaven:odyssey` | Odyssey expedition flagship (exterior shell) | medium | needs_improvement | `bbmodel_entity` | entity | [spacecraft](SPACECRAFT_SPECIFICATIONS.md#starhaven:odyssey) |
| `starhaven:wayfarer` | Wayfarer deep-space vessel | medium | needs_improvement | `bbmodel_entity` | entity | [spacecraft](SPACECRAFT_SPECIFICATIONS.md#starhaven:wayfarer) |

<a id="vehicles"></a>

## Vehicles (3)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:rover` | Pathfinder Rover | high | needs_improvement | `bbmodel_entity` | entity | [vehicle](VEHICLE_SPECIFICATIONS.md#starhaven:rover) |
| `starhaven:exosuit` | Strider Exosuit | medium | needs_improvement | `bbmodel_entity` | entity | [vehicle](VEHICLE_SPECIFICATIONS.md#starhaven:exosuit) |
| `starhaven:selkie_submersible` | Selkie Submersible | medium | needs_improvement | `bbmodel_entity` | entity | [vehicle](VEHICLE_SPECIFICATIONS.md#starhaven:selkie_submersible) |

<a id="wildlife"></a>

## Wildlife (42)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:gloomstalker` | Gloomstalker | high | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:gloomstalker) |
| `starhaven:riftcrawler` | Riftcrawler | high | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:riftcrawler) |
| `starhaven:scorchback` | Scorchback | high | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:scorchback) |
| `starhaven:ash_delver` | Ash Delver | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ash_delver) |
| `starhaven:cinder_skink` | Cinder Skink | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:cinder_skink) |
| `starhaven:cloudbell` | Cloudbell | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:cloudbell) |
| `starhaven:coil_snail` | Coil Snail | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:coil_snail) |
| `starhaven:deepwing` | Deepwing | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:deepwing) |
| `starhaven:duskhorn` | Duskhorn | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:duskhorn) |
| `starhaven:ember_ray` | Ember Ray | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ember_ray) |
| `starhaven:ferrowing` | Ferrowing | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ferrowing) |
| `starhaven:glimmerkit` | Glimmerkit | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:glimmerkit) |
| `starhaven:lantern_bell` | Lantern Bell | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:lantern_bell) |
| `starhaven:lantern_slug` | Lantern Slug | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:lantern_slug) |
| `starhaven:mossback` | Mossback | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:mossback) |
| `starhaven:nightwisp` | Nightwisp | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:nightwisp) |
| `starhaven:nocturne` | Nocturne | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:nocturne) |
| `starhaven:ore_grazer` | Ore Grazer | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ore_grazer) |
| `starhaven:parasol_glider` | Parasol Glider | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:parasol_glider) |
| `starhaven:pearlback` | Pearlback | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:pearlback) |
| `starhaven:plumehorn` | Plumehorn | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:plumehorn) |
| `starhaven:ribbonjaw` | Ribbonjaw | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ribbonjaw) |
| `starhaven:rimeback` | Rimeback | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:rimeback) |
| `starhaven:seep_crab` | Seep Crab | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:seep_crab) |
| `starhaven:shardwing` | Shardwing | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:shardwing) |
| `starhaven:shimmerhorn` | Shimmerhorn | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:shimmerhorn) |
| `starhaven:shore_strider` | Shore Strider | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:shore_strider) |
| `starhaven:slag_beetle` | Slag Beetle | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:slag_beetle) |
| `starhaven:spore_crawler` | Spore Crawler | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:spore_crawler) |
| `starhaven:storm_skimmer` | Storm Skimmer | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:storm_skimmer) |
| `starhaven:thornmaw` | Thornmaw | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:thornmaw) |
| `starhaven:veilwhale` | Veilwhale | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:veilwhale) |
| `starhaven:ventshell` | Ventshell Grazer | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:ventshell) |
| `starhaven:voidskate` | Voidskate | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:voidskate) |
| `starhaven:windray` | Windray | medium | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:windray) |
| `starhaven:frostglint` | Frostglint | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:frostglint) |
| `starhaven:glowmoth` | Glowmoth | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:glowmoth) |
| `starhaven:icewisp` | Icewisp | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:icewisp) |
| `starhaven:lumenfly` | Lumenfly | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:lumenfly) |
| `starhaven:puffkin` | Puffkin | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:puffkin) |
| `starhaven:reefdart` | Reefdart | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:reefdart) |
| `starhaven:sunskipper` | Sunskipper | low | needs_improvement | `bbmodel_entity` | entity | [creature](CREATURE_SPECIFICATIONS.md#starhaven:sunskipper) |

<a id="armor"></a>

## Armour (5)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:spacesuit` | Spacesuit (armour layers) | high | needs_improvement | `armor_layers` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:spacesuit) |
| `starhaven:spacesuit_boots` | Spacesuit Boots | high | needs_improvement | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:spacesuit_boots) |
| `starhaven:spacesuit_chestplate` | Spacesuit Torso | high | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:spacesuit_chestplate) |
| `starhaven:spacesuit_helmet` | Spacesuit Helmet | high | needs_improvement | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:spacesuit_helmet) |
| `starhaven:spacesuit_leggings` | Spacesuit Leggings | high | needs_improvement | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:spacesuit_leggings) |

<a id="tools_weapons"></a>

## Tools and weapons (8)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:pda` | Personal Data Assistant | high | needs_improvement | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:pda) |
| `starhaven:scanner` | Scanner | high | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:scanner) |
| `starhaven:advanced_resource_detector` | Advanced Resource Detector | medium | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:advanced_resource_detector) |
| `starhaven:gossamer_glider` | Gossamer Glider | medium | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:gossamer_glider) |
| `starhaven:habitat_builder` | Habitat Builder | medium | needs_improvement | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:habitat_builder) |
| `starhaven:jetpack` | Jetpack (worn on the player) | medium | needs_new | `bbmodel_entity` | entity | [vehicle](VEHICLE_SPECIFICATIONS.md#starhaven:jetpack) |
| `starhaven:resource_detector` | Resource Detector | medium | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:resource_detector) |
| `starhaven:gravimeter` | Gravimeter | low | needs_improvement | `item_flat` | interaction | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:gravimeter) |

<a id="other"></a>

## Other (22)

| id | name | priority | status | format | animated | spec |
|---|---|---|---|---|---|---|
| `starhaven:broken_machinery` | Broken Machinery | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:broken_machinery) |
| `starhaven:cryo_pod` | Cryo Pod | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:cryo_pod) |
| `starhaven:dead_console` | Dead Console | medium | needs_new | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:dead_console) |
| `starhaven:leaking_reactor_core` | Leaking Reactor Core | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:leaking_reactor_core) |
| `starhaven:ship_log` | Ship's Log Terminal | medium | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:ship_log) |
| `starhaven:survey_beacon` | Survey Beacon | medium | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:survey_beacon) |
| `starhaven:arc_conduit` | Arcing Conduit | low | needs_improvement | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:arc_conduit) |
| `starhaven:emergency_light` | Emergency Light | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:emergency_light) |
| `starhaven:fuel_canister` | Fuel Canister | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:fuel_canister) |
| `starhaven:gene_therapy_kit` | Gene-Therapy Kit | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:gene_therapy_kit) |
| `starhaven:gravity_eddy` | Gravity Eddy | low | needs_improvement | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:gravity_eddy) |
| `starhaven:gravity_well_core` | Gravity Well Core | low | needs_improvement | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:gravity_well_core) |
| `starhaven:hull_breach` | Hull Breach | low | needs_improvement | `java_block_model` | no | [machine](MACHINE_SPECIFICATIONS.md#starhaven:hull_breach) |
| `starhaven:plasma_lattice` | Plasma Lattice | low | needs_improvement | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:plasma_lattice) |
| `starhaven:portable_power_cell` | Portable Power Cell | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:portable_power_cell) |
| `starhaven:reef_tonic` | Reef Tonic | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:reef_tonic) |
| `starhaven:repair_kit` | Repair Kit | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:repair_kit) |
| `starhaven:sample_canister` | Sample Canister | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:sample_canister) |
| `starhaven:signal_source` | Signal Source | low | needs_improvement | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:signal_source) |
| `starhaven:strange_object` | Strange Object | low | needs_improvement | `java_block_model` | environment | [machine](MACHINE_SPECIFICATIONS.md#starhaven:strange_object) |
| `starhaven:tidal_buoy` | Tidal Warning Buoy | low | needs_new | `java_block_model` | continuous | [machine](MACHINE_SPECIFICATIONS.md#starhaven:tidal_buoy) |
| `starhaven:vitalis_salve` | Vitalis Salve | low | ok_reference | `item_flat` | no | [equipment](EQUIPMENT_SPECIFICATIONS.md#starhaven:vitalis_salve) |

## Code gaps: states not synced to clients

**39 animation states** of public assets are driven by a value the server knows but does not send to clients yet (`"synced": "no"` in the manifest); 0 more in spoiler assets. The art can be delivered now; before the state animates in game we add the synced field or event named here (our job, not the asset author's). States marked `client` are computed on every client and need nothing.

| asset | state | what is missing |
|---|---|---|
| `starhaven:geyser_tap` | `gauge_needle` | add a surge step 0–15 to the update tag, sent on change |
| `starhaven:lightning_harvester` | `charge_bands` | add a `charge` 0–4 block state as Battery does (our job) |
| `starhaven:lightning_harvester` | `strike_flash` | send a block event (`level.blockEvent`) on capture |
| `starhaven:updraft_turbine` | `fan` | output step 0–15 in the update tag (as the wind turbine) |
| `starhaven:vent_generator` | `impeller` | add an output step 0–15 to the block-entity update tag (as `spin` for the Wind Turbine); until then a fixed speed while lit |
| `starhaven:wave_generator` | `bob` | output step 0–15 in the update tag |
| `starhaven:battery` | `flow_pulse` | extend `flow` sync to the Battery (our job) |
| `starhaven:oxygen_refill_station` | `refill` | block event on refill (`level.blockEvent`) |
| `starhaven:sorting_hub` | `port_mode_lamps` | add face modes to the AutoMachine update tag (`writeSync`) |
| `starhaven:storage_vault` | `drawer_open` | open-count block event (as vanilla chests) |
| `starhaven:storage_vault` | `sort_flash` | set `lit` briefly on sort, or a block event |
| `starhaven:crop_harvester` | `reel` | sync a harvest counter/flag in `writeSync` |
| `starhaven:crop_harvester` | `sensor_sweep` | cursor in `writeSync` (or client-side sweep, period 81 × 5 ticks) |
| `starhaven:deep_space_relay` | `aligning_sweep` | new synced block state: proposed block state `mode` (new, synced); today only `lit` |
| `starhaven:deep_space_relay` | `locked_on` | new synced block state: proposed `mode` (synced) |
| `starhaven:project_console` | `progress_segments` | new synced block state: needs a new synced state; today only `lit` |
| `starhaven:odyssey_reactor` | `plasma_swirl` | new synced block state: none today; proposed new block state `lit` |
| `starhaven:ship_oxygen_tap` | `valve_wheel` | sync the switch in an update tag or a block state |
| `starhaven:condor` | `docked` | new synced DOCKED (dockedAt is server-only today) |
| `starhaven:kestrel` | `docked` | new synced DOCKED (dockedAt is server-only today) |
| `starhaven:skylark` | `docked` | new synced DOCKED (dockedAt is server-only today) |
| `starhaven:exosuit` | `jump_jets` | boosting() is server-only today: new synced flag |
| `starhaven:rover` | `steer` | clientSteer, driver client only (exists) |
| `starhaven:duskhorn` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:ember_ray` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:gloomstalker` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:mossback` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:ore_grazer` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:plumehorn` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:ribbonjaw` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:riftcrawler` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:rimeback` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:scorchback` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:seep_crab` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:shimmerhorn` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:slag_beetle` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:thornmaw` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:ventshell` | `strike` | the strike moment is server-side only: send an entity event when the creature bites/rakes |
| `starhaven:jetpack` | `thrust_flames` | local client only today: new broadcast so other players see it |
