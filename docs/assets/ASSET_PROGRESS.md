# Asset progress tracker

Rows and batches are **generated** by `tools/assets/master_list.py` from the manifest; the cells people fill (delivered, validated, integrated, screenshots, revisions) and the **Log** are kept when it runs again. Every public asset id appears exactly once. The workflow behind each column is in [`INTEGRATION_GUIDE.md`](INTEGRATION_GUIDE.md); the delivery rules in [`TECHNICAL_STANDARDS.md`](TECHNICAL_STANDARDS.md); the asset list in [`ASSET_MASTER_LIST.md`](ASSET_MASTER_LIST.md). Spoiler assets appear only as counts per batch (their ids: `docs/spoilers/assets/SPOILER_BATCHES.md`, hand over without reading).

## Legend

| Column | Meaning | Filled when |
|---|---|---|
| id | registry id (`starhaven:<name>`), exactly as in the manifest | generated |
| batch | proposed batch (`b<NN>_<category or asset>`, block textures `t<NN>_<world>`, spoiler batches `s<NN>`/`st<NN>_…`) | generated |
| spec | ✅ = spec section exists and `build_manifest.py --check` passes for the id | generated |
| delivered | date the files were placed in `incoming/<batch>/`, or `—` | step 3 |
| validated | ✅ = `validate_delivery.py` passed with 0 errors; ❌ = report has errors (link the revision request) | step 4 |
| integrated | ✅ = installed in `src/main/resources` (and registered in `art_src/external_assets.json`); 🛠 = staged only | steps 5–6 |
| screenshots | path of the in-game screenshot set (`docs/screenshots/...`), or `—` | step 8 |
| revisions | `_r2`, `_r3` … with a few words on what changed; empty if the first delivery was accepted | step 9 |

Status symbols: ✅ done, 🛠 in progress or planned, ❌ rejected or failed, `—` not started. Record real dates (YYYY-MM-DD). A row is finished only when every column up to "screenshots" is ✅ or filled.

## Proposed batches

Order: batch 1 = the five pilot machines the player has already judged in game (their feedback is in the batch notes); then the high-priority machines; then ships and vehicles (one per batch); then creatures (2–4 per batch, a large one alone); then medium-priority machines, equipment (the spacesuit as one armour batch, flat icons in tens) and low-priority machines. Machines stay within one category per batch (a small left-over joins a neighbouring category of the same art context: production, science and stations, habitat and ship interiors); a batch holds at most 3 animated or 6 still blocks (mixed by weight), a multi-block alone with its part cells. Batches 1–3 are ready to hand in `docs/assets/batches/` (spoiler batches s01–s05 in `docs/spoilers/assets/batches/`; each `BRIEF.md` records the command that made it); make the next ones with `python3 tools/assets/make_batch.py $(python3 tools/assets/master_list.py --ids <batch>) --name <batch>`.

**Block textures** (kind `texture_block`, the player's request of 2026-12-06 to remake every block texture) follow in their own batches `t01_moon` … `t18_odyssey_decor`, one world or system per batch (the Moon first, then Mars), at most 40 files each, all made and committed in `docs/assets/batches/` (spoiler texture batches `st01`/`st02` in `docs/spoilers/assets/batches/`). They are made by `python3 tools/assets/texture_assets.py --batches` (which adds the batch notes, the in-game screenshots and the contact sheet); see [`TEXTURE_SPECIFICATIONS.md`](TEXTURE_SPECIFICATIONS.md).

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
| `t01_moon` | 5 | high/medium | png_texture | `lunar_regolith`, `lunar_rock`, `lunar_basalt`, `lunar_ice`, `anorthosite` |
| `t02_mars` | 9 | high/medium | png_texture | `mars_regolith`, `mars_dust`, `mars_rock`, `mars_basalt`, `layered_sediment`, `ferric_clay`, `volcanic_cinder`, `polar_ice`, `subsurface_ice` |
| `t03_habitats` | 16 | high/medium | png_texture | `habitat_wall_panel`, `habitat_roof`, `habitat_rib`, `habitat_floor`, `habitat_floor_trim`, `habitat_base`, `habitat_window`, `habitat_glass`, `habitat_dome_glass`, `habitat_collar`, `habitat_hazard_frame`, `habitat_hull_edge`, `habitat_light`, `habitat_ceiling_light`, `deck_plating`, `sulfur_concrete` |
| `t04_mercury_venus` | 8 | high/medium | png_texture | `mercury_regolith`, `mercury_rock`, `mercury_hollows`, `impact_glass`, `venus_regolith`, `venus_basalt`, `venus_tessera`, `sulfur_crust` |
| `t05_asteroids_rings` | 4 | medium | png_texture | `asteroid_rock`, `metallic_asteroid`, `asteroid_ice`, `ring_ice` |
| `t06_europa` | 6 | high/medium | png_texture | `europa_ice`, `europa_frost`, `europa_chaos_ice`, `europa_silt`, `vent_rock`, `hydrothermal_vent` |
| `t07_titan_enceladus` | 9 | high/medium | png_texture | `titan_bedrock_ice`, `tholin_sand`, `titan_pebbles`, `liquid_methane`, `enceladus_ice`, `enceladus_snow`, `tiger_stripe_ice`, `geyser_vent`, `plume_crystal_cluster` |
| `t08_ores_sol` | 18 | high | png_texture | `moon_iron_ore`, `moon_copper_ore`, `ilmenite_ore`, `hematite_ore`, `mars_copper_ore`, `mars_redstone_ore`, `mercury_iron_ore`, `mercury_gold_ore`, `venus_gold_ore`, `venus_redstone_ore`, `asteroid_gold_ore`, `asteroid_diamond_ore`, `iridium_ore`, `europa_copper_ore`, `europa_lapis_ore`, `vent_sulfide_ore`, `titan_coal_ore`, `enceladus_emerald_ore` |
| `t09_halcyon_terrain` | 11 | high/medium | png_texture | `viridia_soil`, `viridia_loam`, `viridia_stone`, `aether_turf`, `skystone`, `vulkar_ash`, `vulkar_basalt`, `neridia_sand`, `neridia_basalt`, `reefstone`, `methane_seep` |
| `t10_halcyon_flora` | 21 | medium | png_texture | `glowfrond`, `spirecane`, `sporebell`, `parasol_cap`, `sporewood`, `halcyon_planks`, `parasol_sprout`, `skybell`, `aether_moss`, `driftvine`, `windreed`, `cinderbrush`, `ashcap`, `emberbloom`, `ember_moss`, `glowcoral`, `tidefan`, `lantern_kelp`, `brinebloom`, `sunpod_crop`, `threadleaf_crop` |
| `t11_elysian_terrain` | 15 | high/medium | png_texture | `aurora_turf`, `aurora_soil`, `aurora_stone`, `zephyr_turf`, `zephyr_soil`, `zephyr_stone`, `aerolith`, `zephyr_cloud`, `windglass`, `pelagia_sand`, `pelagia_tuff`, `pelagia_soil`, `coralstone`, `coralstone_bricks`, `biolume_lamp` |
| `t12_elysian_flora` | 19 | medium | png_texture | `glowwood`, `glowwood_leaves`, `glowwood_planks`, `glowwood_sapling`, `duskbloom_leaves`, `prism_grass`, `lumen_fern`, `aurora_lily`, `mistreed`, `glowcap`, `cloudwood`, `cloudwood_planks`, `cloudwood_sapling`, `plume_leaves`, `zephyr_grass`, `skyblossom`, `cascade_fern`, `cliffbell`, `gossamer_puff` |
| `t13_elysian_sea_crops` | 11 | medium | png_texture | `spiralpalm`, `spiralpalm_fronds`, `spiralpalm_sprout`, `sunfrond`, `sunreef_coral`, `tidebloom`, `brightkelp`, `gossamer_crop`, `seagrape_crop`, `sweetglow_crop`, `vitalis_crop` |
| `t14_obsidian` | 22 | high/medium | png_texture | `ferrus_rock`, `rust_sand`, `ironstone`, `magnetite`, `ferrus_lode`, `metal_lichen`, `rustcap`, `wireweed`, `tempest_turf`, `tempest_stone`, `spire_rock`, `fulgurite`, `storm_grass`, `ion_reed`, `static_bloom`, `infernum_basalt`, `pyroclast`, `magma_fissure`, `pyre_cap`, `glass_thorn`, `thermal_bloom`, `ferrite_plating` |
| `t15_nyx` | 31 | high/medium | png_texture | `noctis_moss`, `noctis_soil`, `noctis_stone`, `gloomwood_log`, `gloomwood_canopy`, `gloomwood_planks`, `gloomwood_sapling`, `lumicap`, `lumicap_stem`, `lumicap_lantern`, `lumicap_spore`, `glimmershroom`, `lantern_pod`, `duskfern`, `shadebloom`, `starwort`, `veilgrass`, `voidbloom`, `glacius_rock`, `rime_snow`, `glacial_ice`, `deep_ice`, `geothermal_rock`, `rime_crystal`, `rime_lichen`, `thermal_moss`, `frostbloom`, `umbra_regolith`, `umbral_thistle`, `drift_moss`, `graviton_crystal` |
| `t16_ores_exoplanets` | 32 | medium | png_texture | `viridia_coal_ore`, `viridia_emerald_ore`, `aether_crystal_ore`, `aetheris_diamond_ore`, `vulkar_gold_ore`, `vulkar_redstone_ore`, `rhenium_ore`, `neridia_copper_ore`, `neridia_lapis_ore`, `abyssal_nodules`, `aurora_emerald_ore`, `aurora_lapis_ore`, `zephyria_coal_ore`, `zephyria_copper_ore`, `pelagia_copper_ore`, `pelagia_gold_ore`, `ferrus_iron_ore`, `ferrus_copper_ore`, `ferrus_gold_ore`, `ferrite_ore`, `tempest_copper_ore`, `tempest_redstone_ore`, `infernum_gold_ore`, `infernum_diamond_ore`, `infernum_redstone_ore`, `infernite_ore`, `noctis_coal_ore`, `noctis_lapis_ore`, `glacius_iron_ore`, `glacius_emerald_ore`, `umbra_diamond_ore`, `umbra_redstone_ore` |
| `t17_deep_space` | 10 | medium | png_texture | `derelict_hull`, `scorched_hull`, `livery_hull`, `rusted_grating`, `cracked_viewport`, `weathered_panel`, `weathered_floor`, `weathered_hull`, `salvage_debris`, `ember_rock` |
| `t18_odyssey_decor` | 8 | medium | png_texture | `odyssey_deck`, `odyssey_hull`, `odyssey_beam`, `odyssey_carpet`, `odyssey_floor_tile`, `odyssey_floor_grate`, `odyssey_vent`, `odyssey_viewport` |

Not batched (20, status `ok_reference`: kept as style references): `display_case`, `fuel_canister`, `gene_therapy_kit`, `habitat_hull`, `odyssey_arrow_sign`, `odyssey_ceiling_light`, `odyssey_light_strip`, `odyssey_sign`, `oxygen_candle`, `portable_power_cell`, `reef_tonic`, `repair_kit`, `sample_canister`, `suit_life_support`, `suit_oxygen_reserve`, `suit_pressure_layer`, `suit_radiant_shield`, `suit_radiation_shielding`, `suit_thermal_lining`, `vitalis_salve`.

## Tracker

| id | batch | spec | delivered | validated | integrated | screenshots | revisions |
|---|---|---|---|---|---|---|---|
| `starhaven:battery_bank` | `b01_pilot_machines` | ✅ | 2026-12-06, r2 2026-12-07 | ✅ | ✅ | `docs/screenshots/b01_integration/`, r2: `docs/screenshots/b03_integration/` | r2 integrated: gland moved, all four pulses show (§3 resolved); 15 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:oxygen_generator` | `b01_pilot_machines` | ✅ | 2026-12-06 | ✅ | ✅ | `docs/screenshots/b01_integration/`, `docs/screenshots/b03_integration/` | 3 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:fusion_reactor` | `b01_pilot_machines` | ✅ | 2026-12-06, r2 2026-12-07 | ✅ | ✅ | `docs/screenshots/b01_integration/`, r2: `docs/screenshots/b03_integration/` | r2 integrated: faceless cubes removed (§1 resolved); 62 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:fusion_reactor_part` | `b01_pilot_machines` | ✅ | 2026-12-06 | ✅ | ✅ | `docs/screenshots/b01_integration/` | with `fusion_reactor` (cells c1–c7) |
| `starhaven:wind_turbine` | `b01_pilot_machines` | ✅ | 2026-12-06, r2 2026-12-07 | ✅ | ✅ | `docs/screenshots/b01_integration/`, r2: `docs/screenshots/b03_integration/` | r2 integrated: hub + one blade (§2 resolved; the icon shows one blade); 9 face overlaps fixed on import |
| `starhaven:wind_turbine_part` | `b01_pilot_machines` | ✅ | 2026-12-06 | ✅ | ✅ | `docs/screenshots/b01_integration/` | with `wind_turbine` (cells c1–c2) |
| `starhaven:fabricator` | `b01_pilot_machines` | ✅ | 2026-12-06, r2 notes 2026-12-07 | ✅ | ✅ | `docs/screenshots/b01_integration/`, r2: `docs/screenshots/b03_integration/` | head x 4.5–11.5, full bed (§4 resolved, renderer setting); 1 face overlap fixed on import; glass roof optional, open |
| `starhaven:fuel_cell_generator` | `b02_power_storage` | ✅ | 2026-12-06, r2 2026-12-07 | ✅ | ✅ | `docs/screenshots/b02_integration/`, r2: `docs/screenshots/b03_integration/` | r2 integrated: 2 × 2 plug, lit teal display, overlaps fixed in the source (`notes/b02_revisions.md` §1–3 resolved) |
| `starhaven:battery` | `b02_power_storage` | ✅ | 2026-12-06, r2 2026-12-07 | ✅ | ✅ | `docs/screenshots/b02_integration/`, r2: `docs/screenshots/b03_integration/` | r2 integrated: overlaps fixed in the source, gauge fills left → right (§3–4 resolved) |
| `starhaven:oxygen_storage_tank` | `b03_oxygen` | ✅ | 2026-12-07 | ✅ | ✅ | `docs/screenshots/b03_integration/` | 2 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:large_oxygen_storage_tank` | `b03_oxygen` | ✅ | 2026-12-07 | ✅ | ✅ | `docs/screenshots/b03_integration/` | 2 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:oxygen_distributor` | `b03_oxygen` | ✅ | 2026-12-07 | ✅ | ✅ | `docs/screenshots/b03_integration/` | 11 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
| `starhaven:oxygen_refill_station` | `b03_oxygen` | ✅ | 2026-12-07 | ✅ | ✅ | `docs/screenshots/b03_integration/` | 2 face overlaps fixed on import (`notes/b03_revisions.md` §1) |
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
| `starhaven:lunar_regolith` | `t01_moon` | ✅ | — | — | — | — |  |
| `starhaven:lunar_rock` | `t01_moon` | ✅ | — | — | — | — |  |
| `starhaven:lunar_basalt` | `t01_moon` | ✅ | — | — | — | — |  |
| `starhaven:lunar_ice` | `t01_moon` | ✅ | — | — | — | — |  |
| `starhaven:anorthosite` | `t01_moon` | ✅ | — | — | — | — |  |
| `starhaven:mars_regolith` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:mars_dust` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:mars_rock` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:mars_basalt` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:layered_sediment` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:ferric_clay` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:volcanic_cinder` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:polar_ice` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:subsurface_ice` | `t02_mars` | ✅ | — | — | — | — |  |
| `starhaven:habitat_wall_panel` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_roof` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_rib` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_floor` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_floor_trim` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_base` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_window` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_glass` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_dome_glass` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_collar` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_hazard_frame` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_hull_edge` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_light` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:habitat_ceiling_light` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:deck_plating` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:sulfur_concrete` | `t03_habitats` | ✅ | — | — | — | — |  |
| `starhaven:mercury_regolith` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:mercury_rock` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:mercury_hollows` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:impact_glass` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:venus_regolith` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:venus_basalt` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:venus_tessera` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:sulfur_crust` | `t04_mercury_venus` | ✅ | — | — | — | — |  |
| `starhaven:asteroid_rock` | `t05_asteroids_rings` | ✅ | — | — | — | — |  |
| `starhaven:metallic_asteroid` | `t05_asteroids_rings` | ✅ | — | — | — | — |  |
| `starhaven:asteroid_ice` | `t05_asteroids_rings` | ✅ | — | — | — | — |  |
| `starhaven:ring_ice` | `t05_asteroids_rings` | ✅ | — | — | — | — |  |
| `starhaven:europa_ice` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:europa_frost` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:europa_chaos_ice` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:europa_silt` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:vent_rock` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:hydrothermal_vent` | `t06_europa` | ✅ | — | — | — | — |  |
| `starhaven:titan_bedrock_ice` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:tholin_sand` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:titan_pebbles` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:liquid_methane` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:enceladus_ice` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:enceladus_snow` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:tiger_stripe_ice` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:geyser_vent` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:plume_crystal_cluster` | `t07_titan_enceladus` | ✅ | — | — | — | — |  |
| `starhaven:moon_iron_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:moon_copper_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:ilmenite_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:hematite_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:mars_copper_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:mars_redstone_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:mercury_iron_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:mercury_gold_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:venus_gold_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:venus_redstone_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:asteroid_gold_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:asteroid_diamond_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:iridium_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:europa_copper_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:europa_lapis_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:vent_sulfide_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:titan_coal_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:enceladus_emerald_ore` | `t08_ores_sol` | ✅ | — | — | — | — |  |
| `starhaven:viridia_soil` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:viridia_loam` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:viridia_stone` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:aether_turf` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:skystone` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:vulkar_ash` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:vulkar_basalt` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:neridia_sand` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:neridia_basalt` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:reefstone` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:methane_seep` | `t09_halcyon_terrain` | ✅ | — | — | — | — |  |
| `starhaven:glowfrond` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:spirecane` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:sporebell` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:parasol_cap` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:sporewood` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:halcyon_planks` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:parasol_sprout` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:skybell` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:aether_moss` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:driftvine` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:windreed` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:cinderbrush` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:ashcap` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:emberbloom` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:ember_moss` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:glowcoral` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:tidefan` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:lantern_kelp` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:brinebloom` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:sunpod_crop` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:threadleaf_crop` | `t10_halcyon_flora` | ✅ | — | — | — | — |  |
| `starhaven:aurora_turf` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:aurora_soil` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:aurora_stone` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:zephyr_turf` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:zephyr_soil` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:zephyr_stone` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:aerolith` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:zephyr_cloud` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:windglass` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:pelagia_sand` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:pelagia_tuff` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:pelagia_soil` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:coralstone` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:coralstone_bricks` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:biolume_lamp` | `t11_elysian_terrain` | ✅ | — | — | — | — |  |
| `starhaven:glowwood` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:glowwood_leaves` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:glowwood_planks` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:glowwood_sapling` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:duskbloom_leaves` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:prism_grass` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:lumen_fern` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:aurora_lily` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:mistreed` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:glowcap` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:cloudwood` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:cloudwood_planks` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:cloudwood_sapling` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:plume_leaves` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:zephyr_grass` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:skyblossom` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:cascade_fern` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:cliffbell` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:gossamer_puff` | `t12_elysian_flora` | ✅ | — | — | — | — |  |
| `starhaven:spiralpalm` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:spiralpalm_fronds` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:spiralpalm_sprout` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:sunfrond` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:sunreef_coral` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:tidebloom` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:brightkelp` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:gossamer_crop` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:seagrape_crop` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:sweetglow_crop` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:vitalis_crop` | `t13_elysian_sea_crops` | ✅ | — | — | — | — |  |
| `starhaven:ferrus_rock` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:rust_sand` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:ironstone` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:magnetite` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:ferrus_lode` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:metal_lichen` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:rustcap` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:wireweed` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:tempest_turf` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:tempest_stone` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:spire_rock` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:fulgurite` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:storm_grass` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:ion_reed` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:static_bloom` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:infernum_basalt` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:pyroclast` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:magma_fissure` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:pyre_cap` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:glass_thorn` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:thermal_bloom` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:ferrite_plating` | `t14_obsidian` | ✅ | — | — | — | — |  |
| `starhaven:noctis_moss` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:noctis_soil` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:noctis_stone` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:gloomwood_log` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:gloomwood_canopy` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:gloomwood_planks` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:gloomwood_sapling` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:lumicap` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:lumicap_stem` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:lumicap_lantern` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:lumicap_spore` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:glimmershroom` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:lantern_pod` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:duskfern` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:shadebloom` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:starwort` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:veilgrass` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:voidbloom` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:glacius_rock` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:rime_snow` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:glacial_ice` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:deep_ice` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:geothermal_rock` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:rime_crystal` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:rime_lichen` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:thermal_moss` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:frostbloom` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:umbra_regolith` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:umbral_thistle` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:drift_moss` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:graviton_crystal` | `t15_nyx` | ✅ | — | — | — | — |  |
| `starhaven:viridia_coal_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:viridia_emerald_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:aether_crystal_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:aetheris_diamond_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:vulkar_gold_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:vulkar_redstone_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:rhenium_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:neridia_copper_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:neridia_lapis_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:abyssal_nodules` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:aurora_emerald_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:aurora_lapis_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:zephyria_coal_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:zephyria_copper_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:pelagia_copper_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:pelagia_gold_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:ferrus_iron_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:ferrus_copper_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:ferrus_gold_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:ferrite_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:tempest_copper_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:tempest_redstone_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:infernum_gold_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:infernum_diamond_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:infernum_redstone_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:infernite_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:noctis_coal_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:noctis_lapis_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:glacius_iron_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:glacius_emerald_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:umbra_diamond_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:umbra_redstone_ore` | `t16_ores_exoplanets` | ✅ | — | — | — | — |  |
| `starhaven:derelict_hull` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:scorched_hull` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:livery_hull` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:rusted_grating` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:cracked_viewport` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:weathered_panel` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:weathered_floor` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:weathered_hull` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:salvage_debris` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:ember_rock` | `t17_deep_space` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_deck` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_hull` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_beam` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_carpet` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_floor_tile` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_floor_grate` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_vent` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
| `starhaven:odyssey_viewport` | `t18_odyssey_decor` | ✅ | — | — | — | — |  |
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
| `st01_ancient_building` | 12 | — | — | — |
| `st02_ancient_mechanisms` | 9 | — | — | — |

## Log

Dated notes about decisions that affect several assets (budget exceptions, format changes, rejected approaches).

- 2026-12-06: batch `b01_pilot_machines` (five pilot machines, external Blockbench models) delivered, validated (0 errors,
  45 warnings: texel density of animated strips, cube counts over the recommended 64, UV reuse, 2 faceless cubes) and
  integrated with `tools/assets/integrate_b01.py`. The importer now slices multi-blocks per cell (`--cells`), makes the
  compact forms and leaves out cubes without a textured face. Item models stay our convention (the 3D block model as
  the item); the delivered `_icon.png` sprites are archived in `art_src/<id>/` but unused. The Fusion Reactor item
  model has 146 cubes (the whole machine; over the item budget of 96, accepted: one item, drawn only in inventories).
  The wind rotor is drawn as hub + one blade × 3 (block models cannot hold 120°/240° blades). Revision requests:
  `docs/assets/batches/notes/b01_revisions.md`.
- 2026-12-06: batch `b02_power_storage` (Fuel Cell Generator, Battery; external Blockbench models) delivered,
  validated (0 errors, 1 warning: the Fuel Cell has 68 cubes, over the recommended 64, under the hard limit) and
  integrated with the new reusable `tools/assets/integrate_batch.py b02_power_storage` (b01 re-stages byte-identically
  through it; `integrate_b01.py` is a shim). Both replace plain cube blockstates: the script now writes the multipart
  blockstate and the item model (3D block model) for such machines. The coplanar overlaps of the delivery that
  z-fight (Battery: a cheek on the meter bezel, both terminal caps on the top plate; Fuel Cell: fuel line, elbow and
  flange, the vent rails in the recess, two pairs of crossing fan blades) are removed on import by clipping the buried
  part, moving a mis-mirrored part 0.5 px or lowering a blade 0.05 px (table `B02_TIDY`, removed with b03: r2 carries
  the fixes; texels kept); the artist is
  asked to carry them into r2. The Battery's `flow` sync (Stage 7J) already covered the Battery, so no new
  sync was needed. Revision requests: `docs/assets/batches/notes/b02_revisions.md`.
- 2026-12-07: batch `b03_oxygen` (Oxygen Storage Tank, Large Oxygen Storage Tank, Oxygen Distributor, Oxygen Refill
  Station) delivered, validated (0 errors, 32 warnings: texel density of clamp shoulders and sight strips, both tanks
  over 64 cubes) and integrated with `integrate_batch.py b03_oxygen`, together with the r2 revisions of b01 (Battery
  Bank, Fusion Reactor, Wind Turbine; Fabricator notes only) and b02 (Fuel Cell Generator, Battery). r2 sources are the
  current ones, r1 files kept beside them. Every model now passes `tools/assets/face_overlaps.py` on import: coplanar
  overlaps of layers drawn together are fixed by growing the smaller face 0.05 px out (between two cells of a
  multi-block the contained face is dropped instead); this replaced `B02_TIDY`. The tanks' five level groups map onto
  their existing `level` property (no facing); the distributor's fan follows `lit`; the refill station's reel turn and
  screen flash play from the existing refill block event (7J). The four blocks are shaped now and seal room walls
  through `#starhaven:airtight`. Revision requests (carry the face fixes into the sources):
  `docs/assets/batches/notes/b03_revisions.md`.
- YYYY-MM-DD: …
