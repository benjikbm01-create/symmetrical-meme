# Stage 6 content contract — The Deep Space Update (0.6.0-stage6)

Exact identifiers (namespace `starhaven`) added in Stage 6, across every workstream. Same rules as the earlier
contracts: these ids are permanent (never renamed or removed; retired things stay registered). ✅ = registered and
covered by a test, 🛠 = planned.

**Where each part is specified** (the detailed tables of each workstream; all ✅):
| Part | Contract |
|---|---|
| The Odyssey: systems (O-sys) and interior, decor, exterior (O-art) | Part 1 below; `ODYSSEY_GUIDE.md`, `STAGE6_ODYSSEY_INTERIOR.md` |
| Galaxy map, Deep-Space Observatory, star routes | `STAGE6_GALAXY.md` ("Ids") |
| Propulsion: Fusion Drive, Fold Drive Mk II, route plans | Part 1, "Stage 6D propulsion"; `STAGE6_PROPULSION.md` |
| Elysian system (Zephyria, Aurora, Pelagia) | `STAGE6_ELYSIAN.md` |
| Obsidian system (Ferrus, Tempest, Infernum) | `STAGE6_OBSIDIAN.md` |
| Nyx system (Noctis, Glacius, Umbra) | `STAGE6_NYX.md` |
| Deep space (Outer Belt Graveyard, Threshold Station, the ark Amaranth, Ember Nebula, Erebus) | `STAGE6_DEEPSPACE.md` ("Ids") |
| Infrastructure (Fusion Reactor, hubs, science projects) | Part 1, "Stage 6I infrastructure"; `STAGE6_INFRA.md` |
| Audio (60 new sound events, 10 new music tracks) | `AUDIO.md` |
| Journey sky (no ids: data and client code) | `ARCHITECTURE.md` ("Journey sky") |
| Shader profiles of the 17 new dimensions (Starhaven Shaders 0.6.0) | `SHADERS.md` |

**Complete list**: "Every new id" at the end of this file, generated at the 6J release from the registries of the built
game (GameTest `progressiongametests.registryidsarelisted` writes `registry-ids.txt`) and compared with the 0.5.1 JAR
by `tools/check/check_ids.py`, which also confirms that **every id shipped in 0.1.0 … 0.5.1 is still registered**.

Saved data: Stage 6 changed no saved meaning; the data version stays **4** (`data/DataVersions`), so an update prints
no `[migrate]` lines. New stores and fields default safely when absent (see each contract). A world opened by 0.6.0
must not be opened with 0.5.x again (its new blocks, entities and dimensions would be lost; `SERVER_GUIDE.md`).

The Odyssey's four protected-structure blocks (`odyssey_hull`, `odyssey_deck`, `odyssey_hangar_field`,
`odyssey_viewport`) do have block items (creative building only; unbreakable in survival, no loot): the progression audit
lists them as not survival items by design.

---
# Part 1 — the Odyssey (workstreams O-sys and O-art)

## Ship class
| id | what | notes |
|---|---|---|
| `ShipClass.ODYSSEY` (saved id `odyssey`, appended) | ✅ the expedition flagship | 30,000 fuel, 500,000 E battery, 86,400 O₂ air (`oxygen.ship.odyssey`), 1,024 water, 8 upgrade slots, fuel factor 3.0 (Wayfarer 1.6), never lands, interstellar-capable with the Interstellar Drive |

## Entity
| id | what |
|---|---|
| `odyssey` | ✅ the Odyssey's exterior shell (`OdysseyEntity`): mirrors the `VesselRecord`, stale copies remove themselves, 24 × 14 click box, not pushable, no collision; client tracking range 64 chunks (capped by the view distance), drawn by `OdysseyRenderer` up to 1,024 blocks |

## Blocks
| id | kind | notes |
|---|---|---|
| `flagship_yard` | ✅ machine (facing, lit), item, drops itself | orbital construction console: order, co-operative deliveries, build period while someone is within 64 blocks |
| `odyssey_reactor` | ✅ system block (facing, unbreakable in survival, no item) | reactor panel: 2 fuel/s → 400 E/s (200 E per fuel) |
| `life_support_core` | ✅ system block | life-support panel: air hours at the current occupancy, water, electrolyser |
| `nav_table` | ✅ system block | the bridge: destinations, departure check, journey |
| `comms_console` | ✅ system block | people: roles, invitations, boarding, berths |
| `medical_station` | ✅ system block | heals up to 10 health at 250 E per point from the ship's battery |
| `berth_plaque` | ✅ system block | claim / show / give up a berth (with its locker) |
| `ship_power_tap` | ✅ system machine (facing, lit) + block entity | the ship's battery on the interior power grid, 400 E/t each way |
| `ship_oxygen_tap` | ✅ system machine (facing, lit) + block entity | the ship's air on the interior oxygen network, 200 O₂/s each way; sneak-click: also fill the network's tanks |

Reused at the anchors (existing ids). Placed by the fit-out (`OdysseyFitout`): `helm_console`, `engineering_console`,
`research_station` (lab), `docking_port` (3 hangar bays, registered with `Dock.vessel`), with the system blocks above
(4 power taps, 3 oxygen taps, 12 berth plaques). Placed by the interior build itself: `vessel_hatch` (2 airlocks),
`status_display` (25), `vehicle_charging_pad` (3), `bunk` and `locker` (one of each per berth), `deck_map_terminal` (11).

## Decor blocks (workstream O-art, `odyssey.OdysseyDecor`) ✅
Protected structure (unbreakable in survival, no drops, not in the Fabricator; block items exist for creative building only):
| id | states | notes |
|---|---|---|
| `odyssey_hull` | `style` = panel, trim, rib, dark, vent, ceiling, window_frame, light | walls, roof; `light` gives light 15 |
| `odyssey_deck` | `style` = plating, tile, carpet, grate, hazard, guide, pad, light, light_tile, light_carpet | the floors between and under the decks; in `power_conductors` and `oxygen_conductors` (each deck is one grid) |
| `odyssey_viewport` | — | frameless window glass (translucent) |
| `odyssey_hangar_field` | — | the membrane over the hangar: craft, items and mobs pass, a player on foot meets a solid top |

Fabricator (category Habitat, no research), each with its item and loot table (drops itself):
`odyssey_wall_panel`, `odyssey_wall_panel_dark`, `odyssey_wainscot`, `odyssey_floor_tile`, `odyssey_floor_grate`,
`odyssey_carpet`, `odyssey_vent`, `odyssey_frame`, `odyssey_ceiling_light`, `odyssey_light_strip` (wall-mounted),
`odyssey_tank`, `odyssey_beam` (axis), `odyssey_conduit` (axis; carries power and oxygen), `odyssey_counter`,
`odyssey_console`, `odyssey_sofa` (sit), `odyssey_captain_chair` (sit), `odyssey_railing` (1.5-high collision),
`odyssey_sign` (`room` = bridge, navigation, comms, lab, medical, quarters, galley, observation, engineering, reactor,
life_support, fuel, cargo, workshop, hydroponics, hangar, airlock, elevator; sneak-right-click cycles),
`odyssey_arrow_sign` (`arrow` = up, right, down, left), `deck_map_terminal` (opens the deck map, client only).
All are in `minecraft:mineable/pickaxe`.

## Interior and exterior data (O-art) ✅
| what | where |
|---|---|
| Interior design (palette + run-length z-slices, 63 × 19 × 120, 151 block states) | `data/starhaven/odyssey/interior.gz` |
| Layout API (anchors, 28 room entries / 26 room ids, 12 berths, 3 bays, 4 lifts) | `odyssey.OdysseyLayout` (generated) |
| Deck-map plan textures | `textures/gui/odyssey_deck_0.png`, `odyssey_deck_1.png` |
| Exterior model and atlas (219 boxes, 972 faces, 2048 × 1024 + lights / strobe / thrust layers) | `client.odyssey.OdysseyGeometry` (generated), `textures/entity/odyssey{,_lights,_strobe,_thrust}.png` |
| Room names (deck map, signs) | `odyssey.starhaven.room.<id>`, `odyssey.starhaven.sign.<pictogram>` |

## Block entities
`flagship_yard`, `ship_power_tap`, `ship_oxygen_tap` ✅

## Items
| id | recipe (Fabricator, research `research_deep_space_propulsion`) |
|---|---|
| `flagship_yard` | ✅ 16 titanium ingot, 8 circuit board, 8 structural panel, 1 docking port |
| `structural_truss` (×2) | ✅ 4 titanium ingot, 4 iron ingot, 2 structural panel |
| `flagship_hull_plating` (×2) | ✅ 3 titanium ingot, 2 ceramic composite, 1 advanced polymer |
| `reactor_core` | ✅ 4 energy cell, 2 superconductor, 4 iridium ingot, 4 circuit board |
| `life_support_module` | ✅ 1 oxygen generator, 1 oxygen storage tank, 2 advanced polymer, 2 circuit board |
| `flagship_drive_assembly` | ✅ 2 rocket engine, 4 superconductor, 4 rhenium ingot, 2 aether crystal |
| `hangar_systems` | ✅ 1 docking port, 4 conductive alloy, 4 titanium ingot, 3 circuit board |

Creative tab: `starhaven:odyssey`.

## Yard stages (`FlagshipYard.STAGES`)
keel 12 truss · hull 16 plating + 4 truss · reactor 2 cores · life_support 3 modules · drive 2 drive assemblies ·
fitout 2 hangar systems + 1 module; then `odyssey.build_seconds` (default 1,200 s) while someone is near.

## Saved data (no version bump: every field is new and defaults safely when absent)
`VesselRecord` NBT (written for Odysseys only): `Roles`, `Names`, `Berths`, `Lockers`, `PublicBoarding`, `Journey`,
`Participants`, `BayService`, `Away`, `ReactorOn`. `Dock` NBT: `Vessel`, `Bay` (absent = ordinary dock).
`flagship_yard` BE: `Stage`, `Delivered`, `Orderer`, `OrdererName`, `ShipName`, `LastBuilt`, `Progress`, `Contributors`.
`ship_oxygen_tap` BE: `FillTanks`. All carry `StarhavenDataVersion` 4 (unchanged).

## Config
`oxygen.ship.odyssey` (86,400), `odyssey.build_seconds` (1,200). ✅

## Advancements
`odyssey_yard`, `odyssey_commissioned`, `odyssey_first_voyage`, `odyssey_shuttle_docked`, `odyssey_expedition` ✅

## Hints
`odyssey_yard`, `odyssey_aboard`, `odyssey_life_support`, `odyssey_bridge`, `odyssey_journey`, `odyssey_bays`, `odyssey_berth` ✅

## PDA handbook chapters
`odyssey`, `odyssey_construction`, `odyssey_layout`, `odyssey_life_support`, `odyssey_power`, `odyssey_navigation`,
`odyssey_roles`, `odyssey_docking`, `odyssey_expeditions`, `odyssey_cargo`, `odyssey_engines`, `odyssey_emergencies`,
`odyssey_customising` ✅ (text present; screen rendering not screenshot-tested)

## Panels
Panel kind `odyssey` (pages `bridge`, `roles`, `reactor`, `life`, `yard`) — one generic server-driven screen
(`client.odyssey.OdysseyScreen`). The Docking Port screen shows a bay's ship reserves and the service switch.

## Stage 6D propulsion (workstream Propulsion) ✅
Details: `STAGE6_PROPULSION.md`. Never rename these ids.

| id | kind | notes |
|---|---|---|
| `starhaven:upgrade_fusion_drive` | item (`UpgradeItem`), `Upgrade.FUSION_DRIVE` (appended) | Wayfarer, Condor, Odyssey; Fabricator `upgrade_fusion_drive` (Halcyon Survey) |
| `starhaven:upgrade_fold_drive` | item (`UpgradeItem`), `Upgrade.FOLD_DRIVE` (appended) | "Fold Drive Mk II", vessels; Fabricator `upgrade_fold_drive` (Zephyrian Aerology) |
| `starhaven:first_fusion_journey` | advancement "Star in a Bottle" (parent `interstellar_route`) | awarded on departure on a lit fusion torch |
| `route_plan`, `fusion_journey`, `fold_journey` | hints | |
| `propulsion` | PDA handbook chapter (after `galaxy`) | engines compared |
| `starhaven:route_plan_request` / `starhaven:route_plan_info` | network payloads (`PlanNet`) | the planner's round trip |
| `engines` | Odyssey panel page (`OdysseyPanels.ENGINES`); `galaxy` a client-handled bridge button | |

Saved data: none (plans are per player while the server runs). No data version change.

## Stage 6I infrastructure (workstream Infrastructure) ✅
Details: `STAGE6_INFRA.md`. Never rename these ids.

| id | kind | notes |
|---|---|---|
| `fusion_reactor` | machine block (facing, lit) + item + block entity | up to 800 E/t following the load; pellets; 2+ faces of water/ice; Fabricator (Thermal Engineering) |
| `hub_console` | machine block + item + block entity | makes a station a transportation hub; Odyssey mooring 40 blocks out; service from the station's tanks/grid; Fabricator (Deep-Space Propulsion) |
| `project_console` | machine block + item + block entity | one long-term science project; Fabricator (Deep-Space Propulsion) |
| `fusion_fuel_pellet`, `cryo_fusion_pellet` | items | 4,000,000 / 10,000,000 E |
| `gene_therapy_kit` | item | reward blueprint of the Bio-Genome Archive |
| `upgrade_fuel_recycler` | item (`UpgradeItem`), `Upgrade.FUEL_RECYCLER` (appended) | any craft, ×0.85 journey fuel; reward blueprint of the Advanced Propulsion Lab |
| `starhaven:fusion_coolant`, `starhaven:hub_seats` | block tags | |
| `starhaven_infra` | SavedData | hubs (versioned) |
| `research_project_comms_array`, `research_project_gravity_observatory`, `research_project_genome_archive`, `research_project_propulsion_lab` | research ids (rewards) | crew-shared |
| `fusion_power`, `transport_hub`, `project_comms_array`, `project_gravity_observatory`, `project_genome_archive`, `project_propulsion_lab`, `gene_therapy` | advancements | |
| `fusion_reactor`, `transport_hub`, `hub_mooring`, `science_project` | hints | |
| `fusion_power`, `transport_hubs`, `science_projects` | PDA handbook chapters | |
| `infra` | panel kind (pages `fusion`, `hub`, `project`) | |

---
# Every new id (0.6.0 against 0.5.1, generated)
Kinds that cannot be read back from the 0.5.1 JAR (block entity types, menus, data components, creative tabs, features)
are listed complete.

### Blocks (186 new; 23 of them without an item)
`aerolith`, `arc_conduit`, `aurora_emerald_ore`, `aurora_lapis_ore`, `aurora_lily`, `aurora_soil`, `aurora_stone`, `aurora_turf`, `berth_plaque`, `biolume_lamp`, `brightkelp`, `broken_machinery`, `cascade_fern`, `cliffbell`, `cloudwood`, `cloudwood_planks`, `comms_console`, `coralstone`, `coralstone_bricks`, `cracked_viewport`, `cryo_pod`, `dead_console`, `deck_map_terminal`, `deep_cryo_plant`, `deep_drill`, `deep_ice`, `deep_space_observatory`, `derelict_hull`, `drift_moss`, `duskbloom_leaves`, `duskfern`, `ember_rock`, `emergency_light`, `ferrite_ore`, `ferrite_plating`, `ferrus_copper_ore`, `ferrus_gold_ore`, `ferrus_iron_ore`, `ferrus_lode`, `ferrus_rock`, `fissure_tap`, `flagship_yard`, `frostbloom`, `fulgurite`, `fusion_reactor`, `geothermal_rock`, `glacial_ice`, `glacius_emerald_ore`, `glacius_iron_ore`, `glacius_rock`, `glass_thorn`, `glimmershroom`, `gloomwood_canopy`, `gloomwood_log`, `gloomwood_planks`, `glowcap`, `glowwood`, `glowwood_leaves`, `glowwood_planks`, `gossamer_crop`, `gossamer_puff`, `gravimetric_generator`, `graviton_crystal`, `gravity_eddy`, `gravity_well_core`, `horizon_array`, `hub_console`, `hull_breach`, `infernite_ore`, `infernum_basalt`, `infernum_diamond_ore`, `infernum_gold_ore`, `infernum_redstone_ore`, `ion_reed`, `ironstone`, `lantern_pod`, `leaking_reactor_core`, `life_support_core`, `lightning_harvester`, `livery_hull`, `lumen_fern`, `lumicap`, `lumicap_lantern`, `lumicap_stem`, `magma_fissure`, `magnetite`, `medical_station`, `metal_lichen`, `mistreed`, `nav_table`, `nebula_gas_collector`, `noctis_coal_ore`, `noctis_lapis_ore`, `noctis_moss`, `noctis_soil`, `noctis_stone`, `odyssey_arrow_sign`, `odyssey_beam`, `odyssey_captain_chair`, `odyssey_carpet`, `odyssey_ceiling_light`, `odyssey_conduit`, `odyssey_console`, `odyssey_counter`, `odyssey_deck`, `odyssey_floor_grate`, `odyssey_floor_tile`, `odyssey_frame`, `odyssey_hangar_field`, `odyssey_hull`, `odyssey_light_strip`, `odyssey_railing`, `odyssey_reactor`, `odyssey_sign`, `odyssey_sofa`, `odyssey_tank`, `odyssey_vent`, `odyssey_viewport`, `odyssey_wainscot`, `odyssey_wall_panel`, `odyssey_wall_panel_dark`, `pelagia_copper_ore`, `pelagia_gold_ore`, `pelagia_sand`, `pelagia_soil`, `pelagia_tuff`, `plasma_lattice`, `plume_leaves`, `prism_grass`, `project_console`, `pyre_cap`, `pyroclast`, `rime_crystal`, `rime_lichen`, `rime_snow`, `rust_sand`, `rustcap`, `rusted_grating`, `scorched_hull`, `seagrape_crop`, `shadebloom`, `ship_log`, `ship_oxygen_tap`, `ship_power_tap`, `signal_source`, `skyblossom`, `spiralpalm`, `spiralpalm_fronds`, `spire_rock`, `starwort`, `static_bloom`, `storm_capacitor`, `storm_grass`, `strange_object`, `sunfrond`, `sunreef_coral`, `sweetglow_crop`, `tempest_copper_ore`, `tempest_redstone_ore`, `tempest_stone`, `tempest_turf`, `thermal_bloom`, `thermal_moss`, `tidal_buoy`, `tidebloom`, `umbra_diamond_ore`, `umbra_redstone_ore`, `umbra_regolith`, `umbra_stone`, `umbral_thistle`, `updraft_turbine`, `veilgrass`, `vitalis_crop`, `voidbloom`, `wave_generator`, `weathered_floor`, `weathered_panel`, `windglass`, `wireweed`, `zephyr_cloud`, `zephyr_grass`, `zephyr_soil`, `zephyr_stone`, `zephyr_turf`, `zephyria_coal_ore`, `zephyria_copper_ore`

Without an item (structure, fixtures, crops, system blocks placed by code): `arc_conduit`, `berth_plaque`, `comms_console`, `gossamer_crop`, `gravity_eddy`, `hull_breach`, `leaking_reactor_core`, `life_support_core`, `magma_fissure`, `medical_station`, `nav_table`, `odyssey_reactor`, `plasma_lattice`, `seagrape_crop`, `ship_log`, `ship_oxygen_tap`, `ship_power_tap`, `signal_source`, `strange_object`, `sweetglow_crop`, `tidal_buoy`, `vitalis_crop`, `zephyr_cloud`

### Items that are not block items (56 new)
`aerostat_log`, `arc_coil`, `ark_seed_core`, `biolens`, `biolume`, `biosurvey_sample`, `cryo_crystal`, `cryo_fusion_pellet`, `cryogenic_core`, `ferrite_ingot`, `flagship_drive_assembly`, `flagship_hull_plating`, `flight_recorder`, `fulgurite_shard`, `fusion_fuel_pellet`, `gene_therapy_kit`, `gossamer_glider`, `gossamer_seeds`, `gossamer_silk`, `gravimeter`, `gravimetric_log`, `graviton_lattice`, `graviton_shard`, `hangar_systems`, `ice_core_sample`, `infernite_ingot`, `life_support_module`, `lumicap_gel`, `mining_rig_log`, `nebular_gas`, `noctis_specimen`, `photophore_extract`, `raw_ferrite`, `raw_infernite`, `reactor_core`, `reef_survey_core`, `reef_tonic`, `seagrape`, `seagrape_cutting`, `singularity_dataset`, `station_archive`, `storm_cell`, `storm_station_log`, `structural_truss`, `suit_radiant_shield`, `sweetglow_berry`, `sweetglow_seeds`, `thermal_nozzle`, `thermal_probe_core`, `upgrade_fold_drive`, `upgrade_fuel_recycler`, `upgrade_fusion_drive`, `vitalis_root`, `vitalis_salve`, `vitalis_seeds`, `windglass_shard`

### Entities (24 new)
`coil_snail`, `duskhorn`, `ember_ray`, `ferrowing`, `glimmerkit`, `gloomstalker`, `icewisp`, `lumenfly`, `nightwisp`, `nocturne`, `odyssey`, `ore_grazer`, `pearlback`, `plumehorn`, `puffkin`, `rimeback`, `shimmerhorn`, `shore_strider`, `slag_beetle`, `storm_skimmer`, `sunskipper`, `thornmaw`, `voidskate`, `windray`

### Sound events (60 new)
`ambient.aurora`, `ambient.black_hole`, `ambient.derelict`, `ambient.derelict_creak`, `ambient.ferrus`, `ambient.glacius`, `ambient.glow_chirp`, `ambient.gravity_pulse`, `ambient.ice_groan`, `ambient.infernum`, `ambient.lightning`, `ambient.magma_burst`, `ambient.metal_groan`, `ambient.nebula`, `ambient.noctis`, `ambient.pelagia`, `ambient.static_burst`, `ambient.tempest`, `ambient.umbra`, `ambient.zephyria`, `drive.arrival`, `drive.disengage`, `drive.engage`, `drive.interstellar`, `drive.spool_up`, `music.deep_space`, `music.derelict`, `music.elysian`, `music.interstellar`, `music.nyx`, `music.obsidian`, `music.odyssey`, `music.odyssey_departure`, `music.track.aurora_veil`, `music.track.black_glass`, `music.track.deep_field`, `music.track.ghost_ship`, `music.track.hearth_of_stars`, `music.track.homeward`, `music.track.light_years`, `music.track.nyx_nocturne`, `music.track.odyssey`, `music.track.zephyr_isles`, `odyssey.announce`, `odyssey.announce_done`, `odyssey.bridge`, `odyssey.docking`, `odyssey.docking_clamps`, `odyssey.door_close`, `odyssey.door_open`, `odyssey.engine_deep`, `odyssey.hangar_field`, `odyssey.hangar_mechanism`, `odyssey.life_support`, `odyssey.life_support_detail`, `odyssey.nav_beep`, `odyssey.reactor`, `odyssey.room_tone`, `odyssey.ventilation`, `odyssey.vibration`

### Dimensions (17 new; each with its dimension type and sky profile of the same id)
`abandoned_station`, `aurora`, `derelict_field`, `elysian_derelict`, `elysian_orbit`, `ember_nebula`, `erebus_black_hole`, `ferrus`, `glacius`, `infernum`, `noctis`, `nyx_orbit`, `obsidian_orbit`, `pelagia`, `tempest`, `umbra`, `zephyria`

### Block entity types (all 55 registered in 0.6.0)
`advanced_solar_panel`, `arc_furnace`, `asteroid_drill`, `atmospheric_collector`, `atmospheric_processor`, `battery`, `battery_bank`, `cryo_condenser`, `deep_cryo_plant`, `deep_drill`, `deep_space_emitter`, `deep_space_observatory`, `deep_space_relay`, `docking_port`, `fissure_tap`, `flagship_yard`, `fuel_cell_generator`, `fuel_refinery`, `fuel_storage_tank`, `fusion_reactor`, `geothermal_generator`, `geyser_tap`, `geyser_vent`, `gravimetric_generator`, `gravity_well_core`, `horizon_array`, `hub_console`, `interstellar_nav_array`, `lightning_harvester`, `locker`, `methane_harvester`, `nebula_gas_collector`, `orbital_crystallizer`, `oxygen_distributor`, `oxygen_generator`, `oxygen_refill_station`, `oxygen_storage_tank`, `project_console`, `regolith_processor`, `research_station`, `shelter_core`, `ship_oxygen_tap`, `ship_power_tap`, `shipyard_console`, `solar_panel`, `storm_capacitor`, `survey_beacon`, `survey_scanner`, `tidal_generator`, `updraft_turbine`, `vehicle_charging_pad`, `vent_generator`, `water_extractor`, `wave_generator`, `wind_turbine`

### Menus (all 23 registered in 0.6.0)
`arc_furnace`, `asteroid_drill`, `atmospheric_collector`, `atmospheric_processor`, `cockpit`, `cryo_condenser`, `deep_cryo_plant`, `deep_drill`, `deep_space_observatory`, `deep_space_relay`, `fuel_cell_generator`, `fuel_refinery`, `horizon_array`, `interstellar_nav_array`, `methane_harvester`, `nebula_gas_collector`, `orbital_crystallizer`, `oxygen_generator`, `regolith_processor`, `research_station`, `survey_scanner`, `vehicle`, `water_extractor`

### Data components (all 10 registered in 0.6.0)
`builder_turn`, `detector_target`, `energy`, `fuel`, `jetpack_fuel`, `o2`, `oxygen`, `selected_module`, `suit_modules`, `water`

### Creative tabs (all 7 registered in 0.6.0)
`deep_space`, `elysian`, `halcyon`, `main`, `nyx`, `obsidian`, `odyssey`

### Features (all 28 registered in 0.6.0)
`aetheris_growth`, `aurora_cave_life`, `aurora_growth`, `crater_ice`, `deep_space_site`, `destination_site`, `elysian_site`, `ferrus_growth`, `geyser_field`, `glacius_growth`, `halcyon_probe_site`, `infernum_growth`, `lunar_site`, `mars_boulders`, `mars_site`, `neridia_growth`, `noctis_growth`, `nyx_site`, `obsidian_salvage_site`, `pelagia_growth`, `ring_debris`, `tempest_growth`, `umbra_gravity_well`, `umbra_growth`, `vent_field`, `viridia_growth`, `vulkar_growth`, `zephyria_growth`

