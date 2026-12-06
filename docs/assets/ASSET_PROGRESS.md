# Asset progress tracker

Rows and batches are **generated** by `tools/assets/master_list.py` from the manifest; the cells people fill (delivered, validated, integrated, screenshots, revisions) and the **Log** are kept when it runs again. Every public asset id appears exactly once. The workflow behind each column is in [`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md); the delivery rules in [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); the asset list in [`ASSET_MASTER_LIST.md`](ASSET_MASTER_LIST.md). Spoiler assets appear only as counts per batch (their ids: `docs/spoilers/assets/SPOILER_BATCHES.md`, hand over without reading).

## Legend

| Column | Meaning | Filled when |
|---|---|---|
| id | registry id (`starhaven:<name>`), exactly as in the manifest | generated |
| batch | proposed batch (`b<NN>_<category or asset>`, spoiler batches `s<NN>`) | generated |
| spec | ✅ = spec section exists and `build_manifest.py --check` passes for the id | generated |
| delivered | date the files were placed in `incoming/<batch>/`, or `—` | step 3 |
| validated | ✅ = `validate_delivery.py` passed with 0 errors; ❌ = report has errors (link the revision request) | step 4 |
| integrated | ✅ = installed in `src/main/resources` (and registered in `art_src/external_assets.json`); 🛠 = staged only | steps 5–6 |
| screenshots | path of the in-game screenshot set (`docs/screenshots/...`), or `—` | step 8 |
| revisions | `_r2`, `_r3` … with a few words on what changed; empty if the first delivery was accepted | step 9 |

Status symbols: ✅ done, 🛠 in progress or planned, ❌ rejected or failed, `—` not started. Record real dates (YYYY-MM-DD). A row is finished only when every column up to "screenshots" is ✅ or filled.

## Proposed batches

Order: batch 1 = the five pilot machines the player has already judged in game (their feedback is in the batch notes); then the high-priority machines; then ships and vehicles (one per batch); then creatures (2–4 per batch, a large one alone); then medium-priority machines, equipment (the spacesuit as one armour batch, flat icons in tens) and low-priority machines. Machines stay within one category per batch (a small left-over joins a neighbouring category of the same art context: production, science and stations, habitat and ship interiors); a batch holds at most 3 animated or 6 still blocks (mixed by weight), a multi-block alone with its part cells. Batches 1–3 are ready to hand in `docs/assets/batches/` (spoiler batches s01–s05 in `docs/spoilers/assets/batches/`; each `BRIEF.md` records the command that made it); make the next ones with `python3 tools/assets/make_batch.py $(python3 tools/assets/master_list.py --ids <batch>) --name <batch>`.

| batch | assets | priorities | formats | ids |
|---|---|---|---|---|
| `b01_pilot_machines` | 7 | high | bbmodel_block_animated, java_block_model | `battery_bank`, `oxygen_generator`, `fusion_reactor`, `fusion_reactor_part`, `wind_turbine`, `wind_turbine_part`, `fabricator` |
| `b02_power_storage` | 2 | high | bbmodel_block_animated | `fuel_cell_generator`, `battery` |
| `b03_oxygen` | 4 | high | bbmodel_block_animated, java_block_model | `oxygen_storage_tank`, `large_oxygen_storage_tank`, `oxygen_distributor`, `oxygen_refill_station` |
| `b04_oxygen_industry` | 4 | high | bbmodel_block_animated, java_block_model | `water_extractor`, `atmospheric_processor`, `fuel_refinery`, `fuel_storage_tank` |
| `b05_agri` | 2 | high | bbmodel_block_animated, java_block_model | `hydroponic_tray`, `galley` |
| `b06_science` | 2 | high | bbmodel_block_animated | `research_station`, `survey_scanner` |
| `b07_science` | 1 | high | bbmodel_block_animated | `deep_space_observatory` |
| `b08_science` | 1 | high | bbmodel_block_animated | `deep_space_relay` |
| `b09_science` | 1 | high | bbmodel_block_animated | `interstellar_nav_array` |
| `b10_habitat` | 1 | high | java_block_model | `airlock_hatch` |
| `b11_station` | 3 | high | bbmodel_block_animated | `docking_port`, `shipyard_console`, `flagship_yard` |
| `b12_ship_interior` | 4 | high | bbmodel_block_animated, java_block_model | `odyssey_reactor`, `life_support_core`, `helm_console`, `engineering_console` |
| `b13_ship_interior` | 1 | high | bbmodel_block_animated | `nav_table` |
| `b14_skylark` | 1 | high | bbmodel_entity | `skylark` |
| `b15_kestrel` | 1 | high | bbmodel_entity | `kestrel` |
| `b16_rover` | 1 | high | bbmodel_entity | `rover` |
| `b17_condor` | 1 | medium | bbmodel_entity | `condor` |
| `b18_wayfarer` | 1 | medium | bbmodel_entity | `wayfarer` |
| `b19_odyssey` | 1 | medium | bbmodel_entity | `odyssey` |
| `b20_exosuit` | 1 | medium | bbmodel_entity | `exosuit` |
| `b21_selkie_submersible` | 1 | medium | bbmodel_entity | `selkie_submersible` |
| `b22_jetpack` | 1 | medium | bbmodel_entity | `jetpack` |
| `b23_wildlife` | 3 | high | bbmodel_entity | `gloomstalker`, `scorchback`, `riftcrawler` |
| `b24_wildlife` | 3 | medium | bbmodel_entity | `ventshell`, `lantern_bell`, `ribbonjaw` |
| `b25_wildlife` | 1 | medium | bbmodel_entity | `veilwhale` |
| `b26_wildlife` | 3 | medium | bbmodel_entity | `mossback`, `spore_crawler`, `parasol_glider` |
| `b27_wildlife` | 3 | medium | bbmodel_entity | `lantern_slug`, `seep_crab`, `cloudbell` |
| `b28_wildlife` | 1 | medium | bbmodel_entity | `deepwing` |
| `b29_wildlife` | 3 | medium | bbmodel_entity | `shardwing`, `cinder_skink`, `ash_delver` |
| `b30_wildlife` | 3 | medium | bbmodel_entity | `windray`, `plumehorn`, `shimmerhorn` |
| `b31_wildlife` | 3 | medium | bbmodel_entity | `glimmerkit`, `nightwisp`, `thornmaw` |
| `b32_wildlife` | 3 | medium | bbmodel_entity | `pearlback`, `shore_strider`, `ore_grazer` |
| `b33_wildlife` | 3 | medium | bbmodel_entity | `ferrowing`, `storm_skimmer`, `coil_snail` |
| `b34_wildlife` | 3 | medium | bbmodel_entity | `slag_beetle`, `ember_ray`, `duskhorn` |
| `b35_wildlife` | 3 | medium | bbmodel_entity | `nocturne`, `rimeback`, `voidskate` |
| `b36_wildlife` | 3 | low | bbmodel_entity | `frostglint`, `glowmoth`, `reefdart` |
| `b37_wildlife` | 4 | low | bbmodel_entity | `puffkin`, `sunskipper`, `lumenfly`, `icewisp` |
| `b38_power` | 4 | medium | bbmodel_block_animated, java_block_model | `solar_panel`, `advanced_solar_panel`, `vent_generator`, `geothermal_generator` |
| `b39_power` | 3 | medium | bbmodel_block_animated | `geyser_tap`, `tidal_generator`, `updraft_turbine` |
| `b40_power` | 3 | medium | bbmodel_block_animated, java_block_model | `wave_generator`, `lightning_harvester`, `fissure_tap` |
| `b41_power_storage` | 4 | medium | bbmodel_block_animated, java_block_model | `gravimetric_generator`, `storm_capacitor`, `power_cable`, `vehicle_charging_pad` |
| `b42_oxygen` | 2 | medium | java_block_model | `oxygen_pipe`, `shelter_core` |
| `b43_industry` | 3 | medium | bbmodel_block_animated | `arc_furnace`, `regolith_processor`, `cryo_condenser` |
| `b44_industry` | 4 | medium | bbmodel_block_animated, java_block_model | `deep_cryo_plant`, `induction_furnace`, `transfer_node`, `sorting_hub` |
| `b45_industry` | 1 | medium | bbmodel_block_animated | `storage_vault` |
| `b46_extraction` | 3 | medium | bbmodel_block_animated | `asteroid_drill`, `methane_harvester`, `atmospheric_collector` |
| `b47_extraction` | 3 | medium | bbmodel_block_animated | `deep_drill`, `orbital_collector`, `excavator` |
| `b48_manufacturing_agri` | 3 | medium | bbmodel_block_animated | `auto_fabricator`, `orbital_crystallizer`, `crop_harvester` |
| `b49_science` | 4 | medium | java_block_model | `horizon_array`, `telescope`, `lab_bench`, `project_console` |
| `b50_habitat` | 6 | medium | java_block_model | `atmosphere_controller`, `habitat_port`, `airlock_door`, `habitat_elevator`, `ceiling_panel`, `bunk` |
| `b51_habitat` | 4 | medium | java_block_model | `chair`, `table`, `locker`, `equipment_rack` |
| `b52_station` | 2 | medium | java_block_model | `landing_light`, `hub_console` |
| `b53_ship_interior` | 5 | medium | bbmodel_block_animated, java_block_model | `ship_power_tap`, `ship_oxygen_tap`, `vessel_hatch`, `comms_console`, `medical_station` |
| `b54_ship_interior` | 3 | medium | java_block_model | `odyssey_console`, `odyssey_captain_chair`, `odyssey_sofa` |
| `b55_other` | 6 | medium | java_block_model | `survey_beacon`, `broken_machinery`, `dead_console`, `leaking_reactor_core`, `cryo_pod`, `ship_log` |
| `b56_armor` | 5 | high | armor_layers, item_flat | `spacesuit`, `spacesuit_helmet`, `spacesuit_chestplate`, `spacesuit_leggings`, `spacesuit_boots` |
| `b57_oxygen_items` | 6 | high/medium/low | item_flat | `oxygen_tank`, `high_capacity_oxygen_tank`, `suit_maneuvering_unit`, `suit_helmet_lamp`, `emergency_shelter_pack`, `water_canister` |
| `b58_tools_items` | 7 | high/medium/low | item_flat | `pda`, `scanner`, `habitat_builder`, `resource_detector`, `advanced_resource_detector`, `gossamer_glider`, `gravimeter` |
| `b59_extraction` | 1 | low | bbmodel_block_animated | `nebula_gas_collector` |
| `b60_science` | 1 | low | java_block_model | `data_terminal` |
| `b61_habitat` | 6 | low | java_block_model | `hull_panel`, `floor_panel`, `structural_frame`, `pressure_window`, `storage_cabinet`, `science_desk` |
| `b62_habitat` | 3 | low | java_block_model | `wall_lamp`, `status_display`, `shelter_wall` |
| `b63_station` | 3 | low | java_block_model | `landing_pad`, `landing_pad_marking`, `garage_console` |
| `b64_ship_interior` | 6 | low | java_block_model | `vessel_hull`, `vessel_floor`, `vessel_window`, `vessel_light`, `berth_plaque`, `deck_map_terminal` |
| `b65_ship_interior` | 5 | low | java_block_model | `odyssey_counter`, `odyssey_tank`, `odyssey_railing`, `odyssey_conduit`, `odyssey_hangar_field` |
| `b66_other` | 6 | low | java_block_model | `emergency_light`, `hull_breach`, `arc_conduit`, `gravity_eddy`, `plasma_lattice`, `signal_source` |
| `b67_other` | 3 | low | java_block_model | `strange_object`, `tidal_buoy`, `gravity_well_core` |

Not batched (20, status `ok_reference`: kept as style references): `display_case`, `fuel_canister`, `gene_therapy_kit`, `habitat_hull`, `odyssey_arrow_sign`, `odyssey_ceiling_light`, `odyssey_light_strip`, `odyssey_sign`, `oxygen_candle`, `portable_power_cell`, `reef_tonic`, `repair_kit`, `sample_canister`, `suit_life_support`, `suit_oxygen_reserve`, `suit_pressure_layer`, `suit_radiant_shield`, `suit_radiation_shielding`, `suit_thermal_lining`, `vitalis_salve`.

## Tracker

| id | batch | spec | delivered | validated | integrated | screenshots | revisions |
|---|---|---|---|---|---|---|---|
| `starhaven:battery_bank` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_generator` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:fusion_reactor` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:fusion_reactor_part` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:wind_turbine` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:wind_turbine_part` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:fabricator` | `b01_pilot_machines` | ✅ | — | — | — | — |  |
| `starhaven:fuel_cell_generator` | `b02_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:battery` | `b02_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_storage_tank` | `b03_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:large_oxygen_storage_tank` | `b03_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_distributor` | `b03_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_refill_station` | `b03_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:water_extractor` | `b04_oxygen_industry` | ✅ | — | — | — | — |  |
| `starhaven:atmospheric_processor` | `b04_oxygen_industry` | ✅ | — | — | — | — |  |
| `starhaven:fuel_refinery` | `b04_oxygen_industry` | ✅ | — | — | — | — |  |
| `starhaven:fuel_storage_tank` | `b04_oxygen_industry` | ✅ | — | — | — | — |  |
| `starhaven:hydroponic_tray` | `b05_agri` | ✅ | — | — | — | — |  |
| `starhaven:galley` | `b05_agri` | ✅ | — | — | — | — |  |
| `starhaven:research_station` | `b06_science` | ✅ | — | — | — | — |  |
| `starhaven:survey_scanner` | `b06_science` | ✅ | — | — | — | — |  |
| `starhaven:deep_space_observatory` | `b07_science` | ✅ | — | — | — | — |  |
| `starhaven:deep_space_relay` | `b08_science` | ✅ | — | — | — | — |  |
| `starhaven:interstellar_nav_array` | `b09_science` | ✅ | — | — | — | — |  |
| `starhaven:airlock_hatch` | `b10_habitat` | ✅ | — | — | — | — |  |
| `starhaven:docking_port` | `b11_station` | ✅ | — | — | — | — |  |
| `starhaven:shipyard_console` | `b11_station` | ✅ | — | — | — | — |  |
| `starhaven:flagship_yard` | `b11_station` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_reactor` | `b12_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:life_support_core` | `b12_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:helm_console` | `b12_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:engineering_console` | `b12_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:nav_table` | `b13_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:skylark` | `b14_skylark` | ✅ | — | — | — | — |  |
| `starhaven:kestrel` | `b15_kestrel` | ✅ | — | — | — | — |  |
| `starhaven:rover` | `b16_rover` | ✅ | — | — | — | — |  |
| `starhaven:condor` | `b17_condor` | ✅ | — | — | — | — |  |
| `starhaven:wayfarer` | `b18_wayfarer` | ✅ | — | — | — | — |  |
| `starhaven:odyssey` | `b19_odyssey` | ✅ | — | — | — | — |  |
| `starhaven:exosuit` | `b20_exosuit` | ✅ | — | — | — | — |  |
| `starhaven:selkie_submersible` | `b21_selkie_submersible` | ✅ | — | — | — | — |  |
| `starhaven:jetpack` | `b22_jetpack` | ✅ | — | — | — | — |  |
| `starhaven:gloomstalker` | `b23_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:scorchback` | `b23_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:riftcrawler` | `b23_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ventshell` | `b24_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:lantern_bell` | `b24_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ribbonjaw` | `b24_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:veilwhale` | `b25_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:mossback` | `b26_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:spore_crawler` | `b26_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:parasol_glider` | `b26_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:lantern_slug` | `b27_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:seep_crab` | `b27_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:cloudbell` | `b27_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:deepwing` | `b28_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:shardwing` | `b29_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:cinder_skink` | `b29_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ash_delver` | `b29_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:windray` | `b30_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:plumehorn` | `b30_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:shimmerhorn` | `b30_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:glimmerkit` | `b31_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:nightwisp` | `b31_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:thornmaw` | `b31_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:pearlback` | `b32_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:shore_strider` | `b32_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ore_grazer` | `b32_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ferrowing` | `b33_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:storm_skimmer` | `b33_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:coil_snail` | `b33_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:slag_beetle` | `b34_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:ember_ray` | `b34_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:duskhorn` | `b34_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:nocturne` | `b35_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:rimeback` | `b35_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:voidskate` | `b35_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:frostglint` | `b36_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:glowmoth` | `b36_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:reefdart` | `b36_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:puffkin` | `b37_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:sunskipper` | `b37_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:lumenfly` | `b37_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:icewisp` | `b37_wildlife` | ✅ | — | — | — | — |  |
| `starhaven:solar_panel` | `b38_power` | ✅ | — | — | — | — |  |
| `starhaven:advanced_solar_panel` | `b38_power` | ✅ | — | — | — | — |  |
| `starhaven:vent_generator` | `b38_power` | ✅ | — | — | — | — |  |
| `starhaven:geothermal_generator` | `b38_power` | ✅ | — | — | — | — |  |
| `starhaven:geyser_tap` | `b39_power` | ✅ | — | — | — | — |  |
| `starhaven:tidal_generator` | `b39_power` | ✅ | — | — | — | — |  |
| `starhaven:updraft_turbine` | `b39_power` | ✅ | — | — | — | — |  |
| `starhaven:wave_generator` | `b40_power` | ✅ | — | — | — | — |  |
| `starhaven:lightning_harvester` | `b40_power` | ✅ | — | — | — | — |  |
| `starhaven:fissure_tap` | `b40_power` | ✅ | — | — | — | — |  |
| `starhaven:gravimetric_generator` | `b41_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:storm_capacitor` | `b41_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:power_cable` | `b41_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:vehicle_charging_pad` | `b41_power_storage` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_pipe` | `b42_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:shelter_core` | `b42_oxygen` | ✅ | — | — | — | — |  |
| `starhaven:arc_furnace` | `b43_industry` | ✅ | — | — | — | — |  |
| `starhaven:regolith_processor` | `b43_industry` | ✅ | — | — | — | — |  |
| `starhaven:cryo_condenser` | `b43_industry` | ✅ | — | — | — | — |  |
| `starhaven:deep_cryo_plant` | `b44_industry` | ✅ | — | — | — | — |  |
| `starhaven:induction_furnace` | `b44_industry` | ✅ | — | — | — | — |  |
| `starhaven:transfer_node` | `b44_industry` | ✅ | — | — | — | — |  |
| `starhaven:sorting_hub` | `b44_industry` | ✅ | — | — | — | — |  |
| `starhaven:storage_vault` | `b45_industry` | ✅ | — | — | — | — |  |
| `starhaven:asteroid_drill` | `b46_extraction` | ✅ | — | — | — | — |  |
| `starhaven:methane_harvester` | `b46_extraction` | ✅ | — | — | — | — |  |
| `starhaven:atmospheric_collector` | `b46_extraction` | ✅ | — | — | — | — |  |
| `starhaven:deep_drill` | `b47_extraction` | ✅ | — | — | — | — |  |
| `starhaven:orbital_collector` | `b47_extraction` | ✅ | — | — | — | — |  |
| `starhaven:excavator` | `b47_extraction` | ✅ | — | — | — | — |  |
| `starhaven:auto_fabricator` | `b48_manufacturing_agri` | ✅ | — | — | — | — |  |
| `starhaven:orbital_crystallizer` | `b48_manufacturing_agri` | ✅ | — | — | — | — |  |
| `starhaven:crop_harvester` | `b48_manufacturing_agri` | ✅ | — | — | — | — |  |
| `starhaven:horizon_array` | `b49_science` | ✅ | — | — | — | — |  |
| `starhaven:telescope` | `b49_science` | ✅ | — | — | — | — |  |
| `starhaven:lab_bench` | `b49_science` | ✅ | — | — | — | — |  |
| `starhaven:project_console` | `b49_science` | ✅ | — | — | — | — |  |
| `starhaven:atmosphere_controller` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:habitat_port` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:airlock_door` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:habitat_elevator` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:ceiling_panel` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:bunk` | `b50_habitat` | ✅ | — | — | — | — |  |
| `starhaven:chair` | `b51_habitat` | ✅ | — | — | — | — |  |
| `starhaven:table` | `b51_habitat` | ✅ | — | — | — | — |  |
| `starhaven:locker` | `b51_habitat` | ✅ | — | — | — | — |  |
| `starhaven:equipment_rack` | `b51_habitat` | ✅ | — | — | — | — |  |
| `starhaven:landing_light` | `b52_station` | ✅ | — | — | — | — |  |
| `starhaven:hub_console` | `b52_station` | ✅ | — | — | — | — |  |
| `starhaven:ship_power_tap` | `b53_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:ship_oxygen_tap` | `b53_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:vessel_hatch` | `b53_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:comms_console` | `b53_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:medical_station` | `b53_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_console` | `b54_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_captain_chair` | `b54_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_sofa` | `b54_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:survey_beacon` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:broken_machinery` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:dead_console` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:leaking_reactor_core` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:cryo_pod` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:ship_log` | `b55_other` | ✅ | — | — | — | — |  |
| `starhaven:spacesuit` | `b56_armor` | ✅ | — | — | — | — |  |
| `starhaven:spacesuit_helmet` | `b56_armor` | ✅ | — | — | — | — |  |
| `starhaven:spacesuit_chestplate` | `b56_armor` | ✅ | — | — | — | — |  |
| `starhaven:spacesuit_leggings` | `b56_armor` | ✅ | — | — | — | — |  |
| `starhaven:spacesuit_boots` | `b56_armor` | ✅ | — | — | — | — |  |
| `starhaven:oxygen_tank` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:high_capacity_oxygen_tank` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:suit_maneuvering_unit` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:suit_helmet_lamp` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:emergency_shelter_pack` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:water_canister` | `b57_oxygen_items` | ✅ | — | — | — | — |  |
| `starhaven:pda` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:scanner` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:habitat_builder` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:resource_detector` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:advanced_resource_detector` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:gossamer_glider` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:gravimeter` | `b58_tools_items` | ✅ | — | — | — | — |  |
| `starhaven:nebula_gas_collector` | `b59_extraction` | ✅ | — | — | — | — |  |
| `starhaven:data_terminal` | `b60_science` | ✅ | — | — | — | — |  |
| `starhaven:hull_panel` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:floor_panel` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:structural_frame` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:pressure_window` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:storage_cabinet` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:science_desk` | `b61_habitat` | ✅ | — | — | — | — |  |
| `starhaven:wall_lamp` | `b62_habitat` | ✅ | — | — | — | — |  |
| `starhaven:status_display` | `b62_habitat` | ✅ | — | — | — | — |  |
| `starhaven:shelter_wall` | `b62_habitat` | ✅ | — | — | — | — |  |
| `starhaven:landing_pad` | `b63_station` | ✅ | — | — | — | — |  |
| `starhaven:landing_pad_marking` | `b63_station` | ✅ | — | — | — | — |  |
| `starhaven:garage_console` | `b63_station` | ✅ | — | — | — | — |  |
| `starhaven:vessel_hull` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:vessel_floor` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:vessel_window` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:vessel_light` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:berth_plaque` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:deck_map_terminal` | `b64_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_counter` | `b65_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_tank` | `b65_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_railing` | `b65_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_conduit` | `b65_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_hangar_field` | `b65_ship_interior` | ✅ | — | — | — | — |  |
| `starhaven:emergency_light` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:hull_breach` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:arc_conduit` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:gravity_eddy` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:plasma_lattice` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:signal_source` | `b66_other` | ✅ | — | — | — | — |  |
| `starhaven:strange_object` | `b67_other` | ✅ | — | — | — | — |  |
| `starhaven:tidal_buoy` | `b67_other` | ✅ | — | — | — | — |  |
| `starhaven:gravity_well_core` | `b67_other` | ✅ | — | — | — | — |  |
| `starhaven:display_case` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:fuel_canister` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:gene_therapy_kit` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:habitat_hull` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:odyssey_arrow_sign` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:odyssey_ceiling_light` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:odyssey_light_strip` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:odyssey_sign` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:oxygen_candle` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:portable_power_cell` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:reef_tonic` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:repair_kit` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:sample_canister` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_life_support` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_oxygen_reserve` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_pressure_layer` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_radiant_shield` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_radiation_shielding` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:suit_thermal_lining` | — | ✅ | — | — | — | — | kept (ok_reference) |
| `starhaven:vitalis_salve` | — | ✅ | — | — | — | — | kept (ok_reference) |

## Spoiler batches (counts only)

| batch | assets | delivered | validated | integrated |
|---|---|---|---|---|
| `s01` | 1 | — | — | — |
| `s02` | 1 | — | — | — |
| `s03` | 1 | — | — | — |
| `s04` | 1 | — | — | — |
| `s05` | 10 | — | — | — |
| `s06` | 8 | — | — | — |
| `s07` | 7 | — | — | — |
| `s08` | 7 | — | — | — |
| `s09` | 6 | — | — | — |
| `s10` | 3 | — | — | — |
| `s11` | 4 | — | — | — |
| `s12` | 1 | — | — | — |

## Log

Dated notes about decisions that affect several assets (budget exceptions, format changes, rejected approaches).

- YYYY-MM-DD: …
