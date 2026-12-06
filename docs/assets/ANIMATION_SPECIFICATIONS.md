# Starhaven — animation specifications

Every animated or state-changing asset: which class it belongs to, which groups move or switch, pivots, axes,
timing, looping, what turns it on and off, which gameplay value drives it and whether that value reaches the
clients today. One `### starhaven:<id>` section per animated asset (the same anchors as the geometry specs;
`make_batch.py` puts the section under the asset's spec in every brief). Assembled from the machine, craft and
creature workstreams; the machine tables are generated from the manifest states, so names, groups and sync
flags here are exactly what the validator checks. Rules: `TECHNICAL_STANDARDS.md` §6 (pivots), §8 (emissive),
§10 (animations, animated strips, sync).

## 1. Classification of every asset

The eight animation classes of the player's brief. An asset can be in several classes (a reactor is `powered`
and `processing`); it is listed under each. Counts in brackets; spoiler assets (Stage 7 equipment families and
guardians) are counted only.

| Class | Meaning | Assets |
|---|---|---|
| `static` (62 + 44 spoiler assets) | no moving or changing parts | `solar_panel`, `advanced_solar_panel`, `wind_turbine_part`, `fusion_reactor_part`, `power_cable`, `oxygen_pipe`, [`storage_vault`](#starhaven:storage_vault), `telescope`, `lab_bench`, `habitat_hull`, `habitat_port`, `hull_panel`, `floor_panel`, `structural_frame`, `pressure_window`, `storage_cabinet`, `bunk`, `chair`, `table`, `locker`, `equipment_rack`, `wall_lamp`, `shelter_wall`, `landing_pad`, `landing_pad_marking`, `garage_console`, `vessel_hatch`, `vessel_hull`, `vessel_floor`, `vessel_window`, `vessel_light`, `berth_plaque`, `odyssey_captain_chair`, `odyssey_sofa`, `odyssey_counter`, `odyssey_tank`, `odyssey_railing`, `odyssey_conduit`, `broken_machinery`, `dead_console`, `cryo_pod`, `hull_breach`, `spacesuit`, `spacesuit_helmet`, `spacesuit_leggings`, `spacesuit_boots`, `pda`, `habitat_builder`, `oxygen_candle`, `suit_oxygen_reserve`, `suit_life_support`, `suit_thermal_lining`, `suit_radiation_shielding`, `suit_pressure_layer`, `suit_radiant_shield`, `repair_kit`, `portable_power_cell`, `fuel_canister`, `sample_canister`, `vitalis_salve`, `reef_tonic`, `gene_therapy_kit` |
| `continuous` (23) | always moving or glowing while it exists, independent of gameplay | [`shelter_core`](#starhaven:shelter_core), [`habitat_elevator`](#starhaven:habitat_elevator), [`science_desk`](#starhaven:science_desk), [`display_case`](#starhaven:display_case), [`status_display`](#starhaven:status_display), [`docking_port`](#starhaven:docking_port), [`landing_light`](#starhaven:landing_light), [`helm_console`](#starhaven:helm_console), [`engineering_console`](#starhaven:engineering_console), [`odyssey_reactor`](#starhaven:odyssey_reactor), [`life_support_core`](#starhaven:life_support_core), [`nav_table`](#starhaven:nav_table), [`comms_console`](#starhaven:comms_console), [`medical_station`](#starhaven:medical_station), [`odyssey_console`](#starhaven:odyssey_console), [`deck_map_terminal`](#starhaven:deck_map_terminal), [`odyssey_hangar_field`](#starhaven:odyssey_hangar_field), [`survey_beacon`](#starhaven:survey_beacon), [`leaking_reactor_core`](#starhaven:leaking_reactor_core), [`ship_log`](#starhaven:ship_log), [`emergency_light`](#starhaven:emergency_light), [`tidal_buoy`](#starhaven:tidal_buoy), [`gravity_well_core`](#starhaven:gravity_well_core) |
| `powered` (11) | changes with power, charge or a run/registered state, but nothing is being processed | [`geothermal_generator`](#starhaven:geothermal_generator), [`fissure_tap`](#starhaven:fissure_tap), [`gravimetric_generator`](#starhaven:gravimetric_generator), [`fusion_reactor`](#starhaven:fusion_reactor), [`vehicle_charging_pad`](#starhaven:vehicle_charging_pad), [`oxygen_refill_station`](#starhaven:oxygen_refill_station), [`atmosphere_controller`](#starhaven:atmosphere_controller), [`hub_console`](#starhaven:hub_console), [`odyssey_reactor`](#starhaven:odyssey_reactor), [`ship_power_tap`](#starhaven:ship_power_tap), [`ship_oxygen_tap`](#starhaven:ship_oxygen_tap) |
| `processing` (37) | moves while the machine actively works (`lit`/`working`) | [`fuel_cell_generator`](#starhaven:fuel_cell_generator), [`fusion_reactor`](#starhaven:fusion_reactor), [`vehicle_charging_pad`](#starhaven:vehicle_charging_pad), [`oxygen_generator`](#starhaven:oxygen_generator), [`oxygen_distributor`](#starhaven:oxygen_distributor), [`water_extractor`](#starhaven:water_extractor), [`atmospheric_processor`](#starhaven:atmospheric_processor), [`fuel_refinery`](#starhaven:fuel_refinery), [`arc_furnace`](#starhaven:arc_furnace), [`regolith_processor`](#starhaven:regolith_processor), [`cryo_condenser`](#starhaven:cryo_condenser), [`deep_cryo_plant`](#starhaven:deep_cryo_plant), [`induction_furnace`](#starhaven:induction_furnace), [`transfer_node`](#starhaven:transfer_node), [`sorting_hub`](#starhaven:sorting_hub), [`asteroid_drill`](#starhaven:asteroid_drill), [`methane_harvester`](#starhaven:methane_harvester), [`atmospheric_collector`](#starhaven:atmospheric_collector), [`deep_drill`](#starhaven:deep_drill), [`nebula_gas_collector`](#starhaven:nebula_gas_collector), [`orbital_collector`](#starhaven:orbital_collector), [`excavator`](#starhaven:excavator), [`fabricator`](#starhaven:fabricator), [`auto_fabricator`](#starhaven:auto_fabricator), [`orbital_crystallizer`](#starhaven:orbital_crystallizer), [`galley`](#starhaven:galley), [`crop_harvester`](#starhaven:crop_harvester), [`research_station`](#starhaven:research_station), [`survey_scanner`](#starhaven:survey_scanner), [`deep_space_observatory`](#starhaven:deep_space_observatory), [`deep_space_relay`](#starhaven:deep_space_relay), [`interstellar_nav_array`](#starhaven:interstellar_nav_array), [`horizon_array`](#starhaven:horizon_array), [`project_console`](#starhaven:project_console), [`flagship_yard`](#starhaven:flagship_yard), [`ship_power_tap`](#starhaven:ship_power_tap), [`ship_oxygen_tap`](#starhaven:ship_oxygen_tap) |
| `interaction` (26 + 1 spoiler asset) | reacts to a player (boarding, opening, using, a hatch, a screen) | [`lightning_harvester`](#starhaven:lightning_harvester), [`oxygen_refill_station`](#starhaven:oxygen_refill_station), [`storage_vault`](#starhaven:storage_vault), [`fabricator`](#starhaven:fabricator), [`data_terminal`](#starhaven:data_terminal), [`airlock_door`](#starhaven:airlock_door), [`ceiling_panel`](#starhaven:ceiling_panel), [`airlock_hatch`](#starhaven:airlock_hatch), [`display_case`](#starhaven:display_case), [`docking_port`](#starhaven:docking_port), [`shipyard_console`](#starhaven:shipyard_console), [`ship_oxygen_tap`](#starhaven:ship_oxygen_tap), [`odyssey_sign`](#starhaven:odyssey_sign), `odyssey_arrow_sign`, [`spacesuit_chestplate`](#starhaven:spacesuit_chestplate), [`scanner`](#starhaven:scanner), [`gravimeter`](#starhaven:gravimeter), [`resource_detector`](#starhaven:resource_detector), [`advanced_resource_detector`](#starhaven:advanced_resource_detector), [`gossamer_glider`](#starhaven:gossamer_glider), [`oxygen_tank`](#starhaven:oxygen_tank), [`high_capacity_oxygen_tank`](#starhaven:high_capacity_oxygen_tank), [`emergency_shelter_pack`](#starhaven:emergency_shelter_pack), [`water_canister`](#starhaven:water_canister), [`suit_maneuvering_unit`](#starhaven:suit_maneuvering_unit), [`suit_helmet_lamp`](#starhaven:suit_helmet_lamp) |
| `level` (12) | shows a stored amount (energy, oxygen, water, fuel) in visible steps | [`geyser_tap`](#starhaven:geyser_tap), [`lightning_harvester`](#starhaven:lightning_harvester), [`battery`](#starhaven:battery), [`battery_bank`](#starhaven:battery_bank), [`storm_capacitor`](#starhaven:storm_capacitor), [`oxygen_generator`](#starhaven:oxygen_generator), [`oxygen_storage_tank`](#starhaven:oxygen_storage_tank), [`large_oxygen_storage_tank`](#starhaven:large_oxygen_storage_tank), [`fuel_storage_tank`](#starhaven:fuel_storage_tank), [`hydroponic_tray`](#starhaven:hydroponic_tray), [`deep_space_relay`](#starhaven:deep_space_relay), [`project_console`](#starhaven:project_console) |
| `environment` (13) | driven by the world around it (wind, eruptions, storms, tides, day/night) | [`vent_generator`](#starhaven:vent_generator), [`wind_turbine`](#starhaven:wind_turbine), [`geyser_tap`](#starhaven:geyser_tap), [`tidal_generator`](#starhaven:tidal_generator), [`updraft_turbine`](#starhaven:updraft_turbine), [`wave_generator`](#starhaven:wave_generator), [`odyssey_light_strip`](#starhaven:odyssey_light_strip), `odyssey_ceiling_light`, [`arc_conduit`](#starhaven:arc_conduit), [`gravity_eddy`](#starhaven:gravity_eddy), [`plasma_lattice`](#starhaven:plasma_lattice), [`signal_source`](#starhaven:signal_source), [`strange_object`](#starhaven:strange_object) |
| `entity` (51 + 5 spoiler assets) | a creature, vehicle or spacecraft: locomotion, poses and state clips of an entity | [`skylark`](#starhaven:skylark), [`kestrel`](#starhaven:kestrel), [`condor`](#starhaven:condor), [`wayfarer`](#starhaven:wayfarer), [`odyssey`](#starhaven:odyssey), [`rover`](#starhaven:rover), [`exosuit`](#starhaven:exosuit), [`selkie_submersible`](#starhaven:selkie_submersible), [`jetpack`](#starhaven:jetpack), [`frostglint`](#starhaven:frostglint), [`ventshell`](#starhaven:ventshell), [`lantern_bell`](#starhaven:lantern_bell), [`ribbonjaw`](#starhaven:ribbonjaw), [`veilwhale`](#starhaven:veilwhale), [`mossback`](#starhaven:mossback), [`spore_crawler`](#starhaven:spore_crawler), [`parasol_glider`](#starhaven:parasol_glider), [`glowmoth`](#starhaven:glowmoth), [`reefdart`](#starhaven:reefdart), [`lantern_slug`](#starhaven:lantern_slug), [`deepwing`](#starhaven:deepwing), [`seep_crab`](#starhaven:seep_crab), [`cloudbell`](#starhaven:cloudbell), [`shardwing`](#starhaven:shardwing), [`cinder_skink`](#starhaven:cinder_skink), [`ash_delver`](#starhaven:ash_delver), [`windray`](#starhaven:windray), [`puffkin`](#starhaven:puffkin), [`plumehorn`](#starhaven:plumehorn), [`shimmerhorn`](#starhaven:shimmerhorn), [`glimmerkit`](#starhaven:glimmerkit), [`nightwisp`](#starhaven:nightwisp), [`thornmaw`](#starhaven:thornmaw), [`pearlback`](#starhaven:pearlback), [`sunskipper`](#starhaven:sunskipper), [`shore_strider`](#starhaven:shore_strider), [`ore_grazer`](#starhaven:ore_grazer), [`ferrowing`](#starhaven:ferrowing), [`storm_skimmer`](#starhaven:storm_skimmer), [`coil_snail`](#starhaven:coil_snail), [`slag_beetle`](#starhaven:slag_beetle), [`ember_ray`](#starhaven:ember_ray), [`lumenfly`](#starhaven:lumenfly), [`duskhorn`](#starhaven:duskhorn), [`gloomstalker`](#starhaven:gloomstalker), [`nocturne`](#starhaven:nocturne), [`rimeback`](#starhaven:rimeback), [`icewisp`](#starhaven:icewisp), [`voidskate`](#starhaven:voidskate), [`scorchback`](#starhaven:scorchback), [`riftcrawler`](#starhaven:riftcrawler) |

## 2. Reading the tables

<!-- batch:shared:start scope=block,block_multiblock -->
#### How to read the machine animation tables

- **State** = the Blockbench animation name for keyframed types (`rotate`, `translate`, `scale`) and the name
  of the animated strip `<id>_<state>.png` for `uv`; the label in brackets is the workstream's wording.
- **Groups** are real top-level group names of the model (TECHNICAL_STANDARDS §3): state parts (`lit`,
  `unlit`, `charge_0` …) for `emissive`/`visibility`, moving parts (`fan`, `rotor` …) for keyframed types, the
  faces carrying the strip for `uv`.
- **Pivot** in block pixels of the north-facing model (multi-blocks: whole-machine pixels from the controller
  cell); several pivots = one per group, in order. **Axis** = model axis.
- **Timing**: 20 ticks = 1 s; speeds in degrees or pixels per tick. Deliver one clean cycle at the nominal speed;
  where the speed follows a game value we scale playback (§10). Mechanical parts ease in and coast down; a chunk
  that loads shows the end pose of a one-shot (no replay).
- **Driven by** = the gameplay value; **Synced** = `yes` (reaches every client today), `client` (computed on
  every client from a clock or motion) or **no** — the value does not reach clients yet and the text says what we
  add. Deliver the animation anyway.
- Renderers draw only genuinely moving parts and are culled with distance (32 small parts, 48 glows, 64–96
  rotors and dishes); prefer an animated texture (`uv`) for ambient motion behind grilles or glass.
<!-- batch:shared:end -->

## 3. Machines and blocks

Sections follow the category order of `MACHINE_SPECIFICATIONS.md`; static blocks have
no section (they are listed under `static` above).

## Machines: Power generation

<a id="starhaven:fuel_cell_generator"></a>

### starhaven:fuel_cell_generator

**Fuel Cell Generator** — class: `processing`. Process: Starts when generation does not cover demand or batteries are < 90 %; consumes the canister in slot 0 over 200 ticks; `lit` = burning.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `cell_glow` | `lit` — baked | emissive | — | — | on/off | no | lit=true | lit=false | block state `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `exhaust_fan` | `fan` | rotate | 8, 15, 8 — centre of the vent stack | y | 18°/tick when lit | yes | lit=true | lit=false; ease in ~1 s, coast ~2 s | block state `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:vent_generator"></a>

### starhaven:vent_generator

**Hydrothermal Vent Generator** — class: `environment`. Process: Every 20 ticks counts vents in reach and sets its output; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `impeller` | `impeller` | rotate | 8, 9, 8 | y | target 6 + 1.2·step °/tick (step 0–15 of output) | yes | lit=true | lit=false (coasts to 0); ease toward target, factor 0.04/tick (as the wind rotor) | output step 0–15 in the block-entity update tag (`Spin`, `EnvironmentGenerator.spin()`), sent when it changes (Stage 7J) | yes |

<a id="starhaven:geothermal_generator"></a>

### starhaven:geothermal_generator

**Geothermal Generator** — class: `powered`. Process: Every 20 ticks counts lava below and sets output; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `core_heat` | `lit` — core slot face | uv | — | — | 16×16 px × 8 frames, frametime 3 (slow lava shimmer) | yes | lit=true | lit=false (dark slot) | block state `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:wind_turbine"></a>

### starhaven:wind_turbine

**Wind Turbine** — class: `environment`. Process: Every 20 ticks computes output from wind; `lit` = output > 0; rotor speed step `spin` 0–15 = round(√output·2) is synced to clients.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `rotor` | `rotor` — hub and the three blades in one group `rotor`, pivot on the hub axis | rotate | 8, 41, 1 in whole-tower px (nacelle nose); compact: (8, 13.67, 5.67) | z (rotor plane faces north) | target = spin × 1.6 °/tick (spin 0–15 → 0–24 °/tick ≈ 0–1.2 rev/s); renderer eases speed toward target by factor 0.04/tick | yes | spin > 0 | spin = 0 (coasts down); spin-up and coast-down both by the ease (≈1–2 s); still when spin = 0 | BE field `EnvironmentGenerator.spin` (synced via `getUpdateTag`, sent on change) — today: exists in the game (`WindTurbineRenderer`) | yes |

<a id="starhaven:geyser_tap"></a>

### starhaven:geyser_tap

**Geyser Tap** — class: `environment`, `level`. Process: Each eruption (3 s of every 400-tick vent cycle) adds 200 E/tick to the surge (max 40,000); output = min(surge, 30·vents + surge/400); `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `gauge_needle` | `needle` | rotate | 8, 9, -0.5 gauge centre on the front face (e.g. (8, 9, -0.5)) | z | angle −120°…+120° ∝ surge/40,000; ease 0.1/tick | no | always | — | surge step 0–15 in the block-entity update tag (`Gauge`, `EnvironmentGenerator.gauge()`), sent when it changes (checked once a second) (Stage 7J) | yes |
| `eruption_kick` | `valve` | rotate | valve stem base | y | a 20-tick shudder (handwheel jitters ±10°, cap lifts 1 px) during each eruption | no | GeyserVentBlock.phase(gameTime, ventPos) < 60 for a vent below (deterministic: the client can compute it, no sync needed) | phase ≥ 60 | game time + vent position (client-computable) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:tidal_generator"></a>

### starhaven:tidal_generator

**Tidal Generator** — class: `environment`. Process: Every 20 ticks computes tide strength from the day time and the world; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `paddle_drum` | `drum` | rotate | 8, 8, 8 | x | ∝ tide output, max ≈ 8 °/tick; direction flips with flood/ebb | yes | lit=true | lit=false (coasts); ease 0.03/tick | `lit` synced; tide phase is derived from day time (client can compute the same formula); output strength **not synced** — today: new (we write the BER / mapping) | yes (optional output step 0–15 in the update tag) |

<a id="starhaven:updraft_turbine"></a>

### starhaven:updraft_turbine

**Updraft Turbine** — class: `environment`. Process: Every 20 ticks checks the drop and sky and sets output; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fan` | `fan` | rotate | 8, 8, 8 | y | ∝ output, max ≈ 20 °/tick | yes | lit=true | lit=false (coasts); ease 0.04/tick | output step 0–15 in the block-entity update tag (`Spin`, `EnvironmentGenerator.spin()`), sent when it changes (Stage 7J) | yes |
| `streamers` | `streamers` | rotate | each streamer root | x, z | 12 ticks · period 12 ticks, random phase per streamer | yes | lit=true | hang still | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:wave_generator"></a>

### starhaven:wave_generator

**Wave Generator** — class: `environment`. Process: Every 20 ticks checks fetch and sets output (rising and falling with the sets); `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `bob` | `arm`, `ram` | rotate | 8, 6, 9 arm hinge, e.g. (8, 6, 9) | x | 120 ticks · sine, period 80–120 ticks, amplitude ∝ output | yes | lit=true | lit=false (settles level over 2 s) | output step 0–15 in the block-entity update tag (`Spin`, `EnvironmentGenerator.spin()`), sent when it changes (Stage 7J) | yes |

<a id="starhaven:lightning_harvester"></a>

### starhaven:lightning_harvester

**Lightning Harvester** — class: `level`, `interaction`. Process: Each strike adds 100,000 E (cap 300,000); machines draw from it like a battery and it passes charge into other batteries at ≤ 2,000 E/t; `lit` = stored > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charge_bands` | `charge_0`, `charge_1`, `charge_2`, `charge_3`, `charge_4` — baked layers | visibility | — | — | step | no | stored charge level | — | block state `charge` 0–4 (stored charge in fifths, as the Battery), set on capture and once a second (Stage 7J) | yes |
| `strike_flash` | `coils` — emissive overlay | emissive | — | — | 10 ticks · 10 ticks bright, fade over 10 | no | a strike captured | after 20 ticks | block event `BlockEventClock.FLASH` on capture; client: `events().ticksSince(level, FLASH)` (Stage 7J) | yes |

<a id="starhaven:fissure_tap"></a>

### starhaven:fissure_tap

**Fissure Tap** — class: `powered`. Process: Every 20 ticks counts fissures; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `heat_pulse` | `lit` — tip + fins | uv | — | — | 8 frames, frametime 4 | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:gravimetric_generator"></a>

### starhaven:gravimetric_generator

**Gravimetric Generator** — class: `powered`. Process: Every 20 ticks checks the well zone; `lit` = output > 0.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `ring` | `ring` | rotate | 8, 8, 8 | y (ring also tilted 22.5° on x, wobbling ±5°) | 3 °/tick | yes | lit=true | lit=false; ease in 2 s, coast 4 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:fusion_reactor"></a>

### starhaven:fusion_reactor

**Fusion Reactor** — class: `powered`, `processing`. Process: Each tick makes what the grid used last tick + battery room − other generators, ≤ 800 E/t, burning Fusion Fuel / Cryo Fusion Pellets from slot 0; needs ≥ 2 of the 6 sides of the 2×2×2 footprint touching water or `#starhaven:fusion_coolant`. Status off/no_coolant/no_fuel/standby/running; `lit` = running; `load` 1–8 synced.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `plasma_pulse` | `core` | emissive | — | — | k = 0.16 + 0.03·load + 0.2·pulse, pulse = 0.5 + 0.5·sin(t·(0.12 + 0.035·load)), t in ticks (≈ 1.9–3.2 s period) | yes | lit=true (running) | lit=false: not drawn; the column shows the dark electrode | block state `lit` + BE `load` 0–8 (synced via update tag on change) — today: exists in the game (`FusionCoreRenderer`) | yes |
| `confinement_rings` | `ring_lower`, `ring_upper` | rotate | [16, 16.5, 16], [16, 23, 16] whole-machine px; ring lamps are part of each ring group | y | target 1.2 + 0.45·load °/tick when lit, 0 when off; ease 0.03/tick up, 0.012/tick coast | yes | lit=true | lit=false (coast to stop; lamps off); spin-up ≈ 2 s, coast ≈ 5 s | `lit` + `load` (synced) — today: available after integration (pilot v2, not in the game yet) | yes |
| `plasma_swirl` | `lit` — the plasma column faces of the lit part | uv | — | — | existing strip | yes | lit=true | — | `lit` — today: exists in the game | yes |

## Machines: Energy storage

<a id="starhaven:battery"></a>

### starhaven:battery

**Battery** — class: `level`. Process: Charges from the grid's surplus and discharges into demand; every second sets `charge` 0–4 from stored/capacity (≥ 1 while not empty).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charge_gauge` | `charge_0`, `charge_1`, `charge_2`, `charge_3`, `charge_4` — baked layers | visibility | — | — | step | no | block state `charge` 0–4 | — | block state `charge` (synced, updated every 20 ticks) — today: new (we write the BER / mapping) | yes |
| `flow_pulse` (flow pulse (optional)) | `pulse` | translate | — | — | 0.9 cycles/s | yes | energy moving in/out | still | `flow` +1/−1/0 (charging/discharging/still over the last second) in the update tag (`Flow`), sent when it changes; Battery and Battery Bank (`BatteryBlockEntity.flow()`) (Stage 7J) | yes |

<a id="starhaven:battery_bank"></a>

### starhaven:battery_bank

**Battery Bank** — class: `level`. Process: As the Battery; `charge` 0–4 drives per-cell gauges and the status lamp.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charge_gauges` | `charge_0`, `charge_1`, `charge_2`, `charge_3`, `charge_4` | visibility | — | — | step | no | `charge` | — | block state `charge` 0–4 (synced) — today: exists in the game | yes |
| `charge_pulses` | `pulse_1`, `pulse_2`, `pulse_3`, `pulse_4` | translate | — | z | each pulse runs bus z 9.75 → cell z 7 (charging) or back (discharging) at y 13.75, x = 3.25/6.5/9.75/13; 0.9 cycles/s, phase offset 0.27 per cell | yes | flow ≠ 0 | flow = 0 (nothing drawn) | BE `flow` +1/−1/0 (synced on change) — branch c9cd1e5 only — today: available after integration (pilot v2, not in the game yet) | yes |

<a id="starhaven:storm_capacitor"></a>

### starhaven:storm_capacitor

**Storm Capacitor** — class: `level`. Process: Behaves like every battery: `charge` 0–4 from stored/capacity.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charge_bands` | `charge_0`, `charge_1`, `charge_2`, `charge_3`, `charge_4` | visibility | — | — | step | no | `charge` | — | block state `charge` (synced) — today: new (we write the BER / mapping) | yes |
| `arc` | `arc` — emissive quad between electrodes | uv | — | — | flicker | yes | charge ≥ 1 | charge = 0 | block state `charge` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:vehicle_charging_pad"></a>

### starhaven:vehicle_charging_pad

**Vehicle Charging Pad** — class: `powered`, `processing`. Process: Every 10 ticks: `lit` = energy or air delivered to a vehicle.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charging_chase` | `lit` — edge lights | uv | — | — | 8 frames, frametime 2 | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |

Also noted by the second machine workstream: Vehicle Charging Pad. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

## Machines: Oxygen & life support

<a id="starhaven:oxygen_generator"></a>

### starhaven:oxygen_generator

**Oxygen Generator** — class: `processing`, `level`. Process: Water from a canister/bucket/ice in slot 0 or from a touching Water Extractor; output to the buffer, the network, and a portable tank in slot 1. Status RUNNING/NO_WATER/NO_POWER/FULL/DISABLED; `lit` = RUNNING; `water` 0–3 and `oxygen` 0–3 block states show water in the cell and the buffer.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `electrolysis_bubbles` | `water_1_lit`, `water_2_lit`, `water_3_lit` — the animated strip goes on the water faces of the lit level parts | uv | — | — | bubble columns rise 1 px/frame | yes | lit=true and water ≥ 1 | lit=false: still water | `lit`, `water` (synced) — today: exists in the game | yes |
| `water_level` | `water_1`, `water_2`, `water_3`, `water_1_lit`, `water_2_lit`, `water_3_lit` — `water_N` while stopped, its twin `water_N_lit` (bubbling strip) while running | visibility | — | — | step | no | `water` 0–3 | — | block state (synced) — today: exists in the game | yes |
| `o2_buffer_bars` (O₂ buffer bars) | `oxygen_0_lit`, `oxygen_0_unlit`, `oxygen_1_lit`, `oxygen_1_unlit`, `oxygen_2_lit`, `oxygen_2_unlit`, `oxygen_3_lit`, `oxygen_3_unlit` — one bar part per level, lit while running and unlit otherwise | visibility | — | — | step | no | `oxygen` 0–3 | — | block state (synced) — today: exists in the game | yes |
| `compressor_fan` | `fan` | rotate | 12.5, 5.5, 2.5 | z | target 24 °/tick when lit; ease 0.05/tick up, 0.025/tick coast | yes | lit=true | lit=false; spin-up ≈ 1 s, coast ≈ 2 s | `lit` (synced) — today: available after integration (pilot v2, not in the game yet) | yes |
| `gas_bubbles_in_sight_tube` | `gas_1`, `gas_2`, `gas_3` | translate | — | x | x 6 → 8.5 at y 13.75 ± 0.2 (sine), z 12.75; 1.4 cycles/s, 3 bubbles 1/3 apart | yes | lit=true | not drawn | `lit` — today: available after integration (pilot v2, not in the game yet) | yes |

<a id="starhaven:oxygen_storage_tank"></a>

### starhaven:oxygen_storage_tank

**Oxygen Storage Tank** — class: `level`. Process: `level` 0–4 = fill; right-click with a portable tank pours in, sneak-right-click fills the portable tank, empty hand shows the gauge.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill_level` | `level_0`, `level_1`, `level_2`, `level_3`, `level_4` | visibility | — | — | step | no | block state `level` 0–4 | — | block state `level` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:large_oxygen_storage_tank"></a>

### starhaven:large_oxygen_storage_tank

**Large Oxygen Storage Tank** — class: `level`. Process: As the Oxygen Storage Tank.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill_level` | `level_0`, `level_1`, `level_2`, `level_3`, `level_4` | visibility | — | — | step | no | `level` 0–4 | — | block state `level` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:oxygen_distributor"></a>

### starhaven:oxygen_distributor

**Oxygen Distributor** — class: `processing`. Process: Valves close while the habitat is breached/venting; 4 E/t while serving; `lit` = FILLING or STABLE.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fan` | `fan` | rotate | 8, 8, 1.5 grille centre, e.g. (8, 8, 1.5) | z | 18 °/tick | yes | lit=true | lit=false; ease 0.05 up / 0.02 coast | `lit` (synced); FILLING vs STABLE **not synced** — today: new (we write the BER / mapping) | yes (optional `filling` flag to spin faster while filling) |

<a id="starhaven:oxygen_refill_station"></a>

### starhaven:oxygen_refill_station

**Suit Refill Station** — class: `interaction`, `powered`. Process: `lit` = the network had oxygen last check. Refills happen on right-click (no block state for it).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `refill` | `reel` | rotate | reel axle | x | 20 ticks · 20 ticks | no | a player refills | after 20 ticks | block event `BlockEventClock.FLASH` on each refill (parameter = oxygen moved / 20); client: `events().ticksSince(level, FLASH)` (Stage 7J) | yes |

<a id="starhaven:water_extractor"></a>

### starhaven:water_extractor

**Water Extractor** — class: `processing`. Process: 20 E/t while working; `lit` = working; the deposit is never used up.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `bore` | `bore` | rotate | 8, 8, 8 | y | 12 °/tick | yes | lit=true | lit=false; ease 1 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `pump_piston` | `piston` | translate | — | y | 30 ticks · period 30 ticks | yes | lit=true | rest at 0 | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:atmospheric_processor"></a>

### starhaven:atmospheric_processor

**Atmospheric Processor** — class: `processing`. Process: 10 s at 40 E/t per canister; only on Mars' surface under open sky; water from slot 0 or a touching Water Extractor; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `intake_fan` | `fan` | rotate | 8, 14, 8 | y | 20 °/tick | yes | lit=true | lit=false; ease 1 s / coast 2 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:shelter_core"></a>

### starhaven:shelter_core

**Shelter Core** — class: `continuous`. Process: Holds the shelter's oxygen; no block states.
Static: no moving or changing parts.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `beacon_blink` | `lamp` | uv | — | — | 40 ticks · 2 frames x 20 ticks | yes | always | -; - | none | client |

Also noted by the second machine workstream: Emergency Shelter Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

## Machines: Industrial machinery

<a id="starhaven:fuel_refinery"></a>

### starhaven:fuel_refinery

**Fuel Refinery** — class: `processing`. Process: 20 E/t while working; fills a touching Fuel Storage Tank directly; `lit` = working (light 8).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `burner_flame` | `lit` — flame window | uv | — | — | flicker | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `sight_glass_bubbling` | `lit` — sight glass | uv | — | — | slow | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:fuel_storage_tank"></a>

### starhaven:fuel_storage_tank

**Fuel Storage Tank** — class: `level`. Process: `level` 0–4 = fill; right-click with Fuel Canisters pours in, sneak + empty hand draws one canister; a touching Fuel Refinery/Atmospheric Processor fills it.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill_level` | `level_0`, `level_1`, `level_2`, `level_3`, `level_4` | visibility | — | — | step | no | `level` 0–4 | — | block state `level` (synced) — today: new (we write the BER / mapping) | yes |

Also noted by the second machine workstream: Fuel Storage Tank. Classification: **level**. Baked model swaps only (no renderer).

<a id="starhaven:arc_furnace"></a>

### starhaven:arc_furnace

**Arc Furnace** — class: `processing`. Process: Processes slot 0 into slot 1 while powered; `lit` = working (light 12).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `electrodes` | `electrodes` | translate | — | y | 40 ticks · period 40 ticks | yes | lit=true | raised, still | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `arc_flicker` | `lit` — seam | uv | — | — | 8 frames, frametime 1 | yes | lit=true | — | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:regolith_processor"></a>

### starhaven:regolith_processor

**Regolith Processor** — class: `processing`. Process: Consumes slot 0, pushes O₂ to its 1-tank buffer/network, by-product to slot 1; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `grinding_drum` | `drum` | rotate | 8, 9, 8 drum axle, e.g. (8, 9, 8) | x | 10 °/tick | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `sieve_shake` | `sieve` | translate | — | x | 6 ticks · period 6 ticks | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:cryo_condenser"></a>

### starhaven:cryo_condenser

**Cryo Condenser** — class: `processing`. Process: Processes slot 0 into slot 1; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `compressor_fan` | `fan` | rotate | fan centre on the back | z | 16 °/tick | yes | lit=true | lit=false | `lit` — today: new (we write the BER / mapping) | yes |
| `frost_shimmer` | `lit` — cylinder | uv | — | — | slow | yes | lit=true | — | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:deep_cryo_plant"></a>

### starhaven:deep_cryo_plant

**Deep Cryo Plant** — class: `processing`. Process: 120 E/t, 400 ticks per run; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `compressor_piston` | `piston` | translate | — | y | 24 ticks · period 24 ticks | yes | lit=true | rest | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:induction_furnace"></a>

### starhaven:induction_furnace

**Induction Furnace** — class: `processing`. Process: Input slot 0 → output slot 1; status off/idle/no_recipe/full/no_power/working; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `coil_glow` | `lit` — coil turns + window | uv | — | — | 8 frames, frametime 3 | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:transfer_node"></a>

### starhaven:transfer_node

**Transfer Node** — class: `processing`. Process: 8 E per batch that moved something; holds nothing; `lit` = moved items this period.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `flow_chevrons` | `lit` — band | uv | — | — | 8 frames, frametime 1 | yes | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:sorting_hub"></a>

### starhaven:sorting_hub

**Sorting Hub** — class: `processing`. Process: Up to 16 items every 4 ticks for 4 E per batch; status off/no_route/no_power/working/jammed; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `distributor_drum` | `drum` | rotate | 8, 8, 8 | y | 4 ticks · one step per batch (every 4 ticks while working) | yes | lit=true | still | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `port_mode_lamps` | `port_north_on`, `port_east_on`, `port_south_on`, `port_west_on`, `port_up_on`, `port_down_on` — one small lamp part per face | visibility | — | — | step | no | face mode ≠ off | mode off | face modes in the AutoMachine update tag (`Modes`, `mode(face)`), sent when a mode changes (Stage 7J) | yes |

<a id="starhaven:storage_vault"></a>

### starhaven:storage_vault

**Storage Vault** — class: `static`, `interaction`. Process: Hoppers/nodes reach it from every side (filter decides what automation may insert); `lit` exists but is **never set** (always unlit).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `drawer_open` | `drawer` | translate | — | z | 6 ticks · 6 ticks | no | a player has the vault screen open | screen closed | block event `BlockEventClock.OPENERS` with the number of players with the screen open, sent on open/close (as a chest); client: `openers()` (Stage 7J) | yes |
| `sort_flash` | `lit` — index panel | emissive | — | — | 20 ticks · 20 ticks | no | Sort pressed | — | `lit` true for 20 ticks after a sort, plus block event `BlockEventClock.FLASH` at the moment (Stage 7J) | yes |

## Machines: Resource extraction

<a id="starhaven:asteroid_drill"></a>

### starhaven:asteroid_drill

**Asteroid Drill** — class: `processing`. Process: 30 E/t; output waits in its slot (≤ a stack); `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `drill_bit` | `bit` | rotate | 8, 8, 8 | y | 30 °/tick | yes | lit=true | lit=false; ease 1 s | `lit` (synced) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:methane_harvester"></a>

### starhaven:methane_harvester

**Methane Harvester** — class: `processing`. Process: 15 E/t; canister waits in its slot; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `pump` | `piston` | translate | — | y | 20 ticks · period 20 ticks | yes | lit=true | rest | `lit` — today: new (we write the BER / mapping) | yes |
| `flare` | `lit` — flame quad | uv | — | — | 8 frames, frametime 2 | yes | lit=true | — | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:atmospheric_collector"></a>

### starhaven:atmospheric_collector

**Atmospheric Collector** — class: `processing`. Process: Output to its single slot; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `scoop_dish` | `dish` | rotate | 8, 12, 8 | y | 2 °/tick | yes | lit=true | lit=false (coast) | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:deep_drill"></a>

### starhaven:deep_drill

**Deep Drill** — class: `processing`. Process: 120 E/t, 200 ticks per cycle; output into a touching chest/barrel, else its own 2 slots; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `bit` | `bit` | rotate | 8, 8, 8 | y | 24 °/tick | yes | lit=true | lit=false; ease 1.5 s | `lit` — today: new (we write the BER / mapping) | yes |
| `cable_drum` | `drum` | rotate | drum axle | x | 4 °/tick | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:nebula_gas_collector"></a>

### starhaven:nebula_gas_collector

**Nebula Gas Collector** — class: `processing`. Process: 140 E/t for 600 ticks per canister; `lit` = working (light 9).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `iris_vanes` | `vanes` | rotate | 8, 12, 8 | y | 6 °/tick | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |
| `gas_swirl` | `lit` — funnel inner faces | uv | — | — | 16 frames, frametime 2 | yes | lit=true | — | `lit` — today: new (we write the BER / mapping) | yes |

<a id="starhaven:orbital_collector"></a>

### starhaven:orbital_collector

**Orbital Collector** — class: `processing`. Process: Open space above, 40 E/t while working; keeps one stack of catch; status idle/working_<catch>; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `sail_array` | `array` | rotate | 8, 4, 8 | y | 1.5 °/tick | yes | lit=true | lit=false (coast); ease 2 s | `lit` (synced); the catch kind (status) is **not synced** — today: new (we write the BER / mapping) | yes (optional: catch index for a coloured glow per orbit) |

<a id="starhaven:excavator"></a>

### starhaven:excavator

**Excavator** — class: `processing`. Process: 40 E/t; each block takes 4 + 4·hardness ticks; synced `On`, `Size`, `Preview`, `Layer` (the pit outline is drawn by `AreaRenderer`); `lit` = on and working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `spindle_bit` | `bit` | rotate | 8, 8, 12.5 spindle axis, current (8, 8, 12.5) | y | 24 °/tick | yes | lit=true | lit=false; ease 1 s | `lit` (synced); `Layer` (synced) could drive a depth counter on the screen — today: new (we write the BER / mapping) | yes |

## Machines: Manufacturing

<a id="starhaven:fabricator"></a>

### starhaven:fabricator

**Fabricator** — class: `processing`, `interaction`. Process: After each craft the block state `working` turns on for 60 ticks (extended by further crafts); the gantry then runs over the print bed. No inventory, no power.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `gantry` | `bridge` | translate | — | z | z = 4.5 + 7·s(p), p = (t·0.45) mod 2 (s = smoothstep, ping-pong; t in s) ≈ 4.4 s per front-back-front (v2: 5 + 6.5·s) | yes | working=true | working=false: not drawn; baked idle layer shows the parked gantry | block state `working` (synced) — today: exists in the game (`FabricatorRenderer`) | yes |
| `tool_head` | `head`, `nozzle` | translate | — | x | x = 4.5 + 7·s(p), p = (t·1.3) mod 2 ≈ 1.5 s per sweep (v2: 4.5 + 5·s); sparks at the nozzle (animateTick) | yes | working=true | — | `working` — today: exists in the game | yes |
| `part_growth` | `layer` | visibility | — | y | 20 ticks · 1 layer / 20 ticks | no | working=true | cleared when idle | `working` — today: available after integration (pilot v2, not in the game yet) | yes |

<a id="starhaven:auto_fabricator"></a>

### starhaven:auto_fabricator

**Auto-Fabricator** — class: `processing`. Process: 160 ticks at 40 E/t per run; ingredients taken all at once at the end; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `arm_sweep` | `arm`, `head` | rotate | 12.25, 9, 11.25 arm base, current column (12.25, 9, 11.25) | y (arm) + x (head) | 40 ticks · period 40 ticks | yes | lit=true | parked | `lit` (synced); run progress **not synced** — today: new (we write the BER / mapping) | yes (optional progress step for part growth) |

<a id="starhaven:orbital_crystallizer"></a>

### starhaven:orbital_crystallizer

**Orbital Crystallizer** — class: `processing`. Process: 30 E/t for 160 ticks per crystal; `lit` = working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `crystal_seed` | `crystal` | rotate | 8, 10, 8 chamber centre (8, 10, 8) | y | 3 °/tick | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |
| `ring` | `ring` | rotate | 8, 10, 8 | x | −2 °/tick | yes | lit=true | still | `lit` — today: new (we write the BER / mapping) | yes |

## Machines: Agriculture & cooking

<a id="starhaven:hydroponic_tray"></a>

### starhaven:hydroponic_tray

**Hydroponic Tray** — class: `level`. Process: Random ticks give the crop above extra growth; `water` 0–3 = reservoir (drops by 1 now and then).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `reservoir_level` | `water_0`, `water_1`, `water_2`, `water_3` | visibility | — | — | step | no | block state `water` 0–3 | — | block state `water` (synced; not yet used by the blockstate) — today: new (we write the BER / mapping) | yes |

<a id="starhaven:galley"></a>

### starhaven:galley

**Galley** — class: `processing`. Process: While loaded, if the ingredients make a recipe and the dish slot has room it cooks for the recipe time, then takes the ingredients (and a bowl) and outputs the dish; `lit` = cooking (light 6).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `hob_glow` | `lit` — rings | emissive | — | — | on/off | no | lit=true | lit=false | `lit` (synced) — today: new (we write the BER / mapping) | yes |
| `pot_lid_rattle` | `lid` | translate | lid centre | y | 30 ticks · every 10–30 ticks | yes | lit=true | still | `lit`; cooking progress **not synced** — today: new (we write the BER / mapping) | yes |

<a id="starhaven:crop_harvester"></a>

### starhaven:crop_harvester

**Crop Harvester** — class: `processing`. Process: 2 E/t while watching, 60 E per plant picked; status off/no_power/full/working/working_harvest; `lit` = on and working.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `reel` | `reel` | rotate | 8, 6, 13 reel shaft, current (8, 6, 13) | x | 6 °/tick; 20 °/tick for 2 s after a pick | yes | lit=true | lit=false | harvest counter `Harvested` in `writeSync`, sent with each pick (at most twice a second); a change = a pick (Stage 7J) | yes |
| `sensor_sweep` | `sensor` | rotate | 12, 14, 10 mast top, current (12, 14, 10) | y | follows the scan cursor (81 columns) | yes | lit=true | centre | cursor + game time in `writeSync` (`Cursor`, `CursorAt`), sent with picks and when `lit` changes; client: `cursor()` advances one column a tick while lit (Stage 7J) | yes |

## Machines: Science

<a id="starhaven:research_station"></a>

### starhaven:research_station

Research Station. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `analysing` (analysing (lit)) | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true (status WORKING: sample in, power ok) | lit=false (idle, no power, no sample, done); instant (chunk re-mesh when the block state changes) | block state `lit` set by ResearchStationBlockEntity every 10 ticks; synced (block state) | yes |
| `scan_sweep` | `scan_beam` | translate | 8, 10, 8 | x | 40 ticks · 6 px travel along X (-3..+3 px), sine ease, 40 ticks per cycle | yes | lit=true | lit=false: beam hidden; beam fades in/out over 4 ticks; small BER (view distance 32), or an animated texture on a flat beam plane if Claude prefers no renderer | block state `lit` (synced) | yes |
| `screen_readout` | `screen_lit` | uv | — | — | 32 ticks · 8 frames x 4 ticks (animated texture, .png.mcmeta) | yes | lit=true | lit=false: static dim screen; instant | block state `lit` (synced) | yes |

<a id="starhaven:survey_scanner"></a>

### starhaven:survey_scanner

Orbital Survey Scanner. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `head_scan` | `head` | rotate | 8, 9, 8 | y | 160 ticks · 2.25 deg/tick (one turn per 8 s) | yes | lit=true (status working) | lit=false: coasts to a stop over 20 ticks and holds its angle; ease-in 20 ticks on start, ease-out 20 ticks on stop (client-side, BER view distance 48) | block state `lit` (synced) | yes |
| `lens_lit` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:deep_space_observatory"></a>

### starhaven:deep_space_observatory

Deep-Space Observatory. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `shutters_open` | `shutter_left`, `shutter_right` | rotate | 8, 16, 8 | z | 30 ticks · left -70 deg, right +70 deg over 30 ticks | no | lit becomes true | lit becomes false: close over 30 ticks; ease-in-out; hold open while lit | block state `lit` (synced) | yes |
| `tracking` | `tube` | rotate | 8, 20, 8 | x | 1200 ticks · slow drift 35 deg -> 45 deg elevation and back over 1200 ticks | yes | lit=true | lit=false: return to 35 deg park over 40 ticks; BER, view distance 64 | block state `lit` (synced) | yes |
| `panel_lit` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:deep_space_relay"></a>

### starhaven:deep_space_relay

Deep-Space Relay. Classification: **processing, level**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `aligning_sweep` | `dish`, `feed` | rotate | 8, 18, 8 | y | 600 ticks · 0.6 deg/tick yaw (one turn per 30 s) plus elevation nod +-8 deg on X over 200 ticks | yes | mode=1 (aligning; today: lit=true) | mode 0/2: stop; ease 20 ticks; BER view 96 | block state `mode` = 1 (aligning) (Stage 7J; 0 idle, 2 online) | yes |
| `locked_on` | `dish`, `feed` | rotate | 8, 18, 8 | y | 40 ticks · swing to the facing direction, elevation 30 deg, then hold | no | mode=2 (online) | -; ease-out 40 ticks | block state `mode` = 2 (online, locked on Earth) (Stage 7J) | yes |
| `link_pulse` | `feed_tip` | emissive | — | — | 40 ticks · animated texture 4 frames x 10 ticks | yes | lit=true | lit=false (unlit texture); instant | block state `lit` (synced) | yes |

<a id="starhaven:interstellar_nav_array"></a>

### starhaven:interstellar_nav_array

Interstellar Navigation Array. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `star_map_turning` | `sphere` | rotate | 8, 9, 8 | y | 200 ticks · 1.8 deg/tick | yes | lit=true | lit=false: stops, sphere drawn with the unlit material; ease 20 ticks; BER view 48 | block state `lit` (synced) | yes |
| `spike_tips_lit` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:horizon_array"></a>

### starhaven:horizon_array

Horizon Array. Classification: **processing**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `detector_rings` | `pod_rings` | uv | — | — | 48 ticks · 6 frames x 8 ticks animated texture, light climbing the boom | yes | lit=true | lit=false; instant | block state `lit` (synced) | yes |

<a id="starhaven:data_terminal"></a>

### starhaven:data_terminal

Data Terminal (abandoned site). Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `data_recovered` | `unlooted`, `looted` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | looted=false: screen lit (amber) | looted=true: screen dark, slot empty; instant (chunk re-mesh when the block state changes) | block state `looted` (synced) | yes |

<a id="starhaven:project_console"></a>

### starhaven:project_console

Project Console. Classification: **processing, level**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `working` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |
| `progress_segments` | `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `seg_7`, `seg_8` | visibility | — | — | segment n lit when progress >= n/8 | no | proposed block state `progress` 0-8 (new) | -; instant | block state `progress` 0–8 (eighths; 8 = complete) (Stage 7J) | yes |

## Machines: Habitat components

<a id="starhaven:atmosphere_controller"></a>

### starhaven:atmosphere_controller

Atmosphere Controller. Classification: **powered**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `sealed` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true (room sealed) | lit=false (open / no room); instant (chunk re-mesh when the block state changes) | block state `lit` set by AtmosphereControllerBlockEntity (synced) | yes |
| `vent_flutter` | `vent` | uv | — | — | 16 ticks · 4 frames x 4 ticks | yes | lit=true | lit=false; instant | `lit` (synced) | yes |

Also noted by the second machine workstream: **Atmosphere Controller** — class: `powered`. Process: Rescans every period and on hull changes; `lit` = room sealed. Makes no air (an Oxygen Distributor fills the room).

<a id="starhaven:airlock_door"></a>

### starhaven:airlock_door

Airlock Door (prefab module). Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `open_close` | `leaf` | rotate | 1.5, 0, 1.5 | y | instant 90 deg model swap (vanilla door) | no | open=true | open=false; instant (no renderer) | block state `open` (synced) | yes |

<a id="starhaven:habitat_elevator"></a>

### starhaven:habitat_elevator

Elevator Pad. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `ring_chase` | `top_ring` | uv | — | — | 40 ticks · 4 frames x 10 ticks (animated texture) | yes | always | -; - | none (constant) | client |

<a id="starhaven:ceiling_panel"></a>

### starhaven:ceiling_panel

Ceiling Panel. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `switched` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true (switched on) | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:airlock_hatch"></a>

### starhaven:airlock_hatch

Airlock Hatch. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `open_close` | `leaf` | rotate | 1.5, 0, 1.5 | y | instant model swap (vanilla door) | no | open=true | open=false; instant | block state `open` (synced) | yes |
| `seal_lamp` | `lamp_closed`, `lamp_open` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | open=false: green lamp | open=true: amber lamp; instant (chunk re-mesh when the block state changes) | block state `open` (synced) | yes |

<a id="starhaven:science_desk"></a>

### starhaven:science_desk

Science Desk. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `screen` | `screen` | uv | — | — | 40 ticks · 5 frames x 8 ticks | yes | always | -; - | none | client |

<a id="starhaven:display_case"></a>

### starhaven:display_case

Display Case. Classification: **interaction, continuous**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `item_turntable` |  — the displayed item is drawn by our renderer; nothing to model | rotate | 8, 8.8, 8 | y | 240 ticks · 1.5 deg/tick (gameTime x 1.5), plus a bob of +-0.02 block (sin(t/20)) | yes | an item is in the case | case empty (nothing drawn); none | DisplayCaseBlock.Entity item, synced by block-entity update packet | yes |

<a id="starhaven:status_display"></a>

### starhaven:status_display

Status Display. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `screen` | `screen` | uv | — | — | 60 ticks · 6 frames x 10 ticks | yes | always | -; - | none | client |

## Machines: Station components

<a id="starhaven:docking_port"></a>

### starhaven:docking_port

Docking Port. Classification: **interaction, continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `clamp_arm` | `arm_upper`, `arm_lower`, `umbilical_head` | rotate | 8, 12, 2 | x | 40 ticks · arm_upper -60 deg, arm_lower +80 deg (pivot 8,12,-2), head level; 40 ticks | no | lit becomes true (craft docked): arm swings out to the craft | lit becomes false (craft left): arm folds back over 40 ticks; ease-in-out; BER view 64 (client remembers last state to animate the change; a chunk loading in shows the end pose) | block state `lit` (synced) | yes |
| `beacon` | `beacon_red` | uv | — | — | 40 ticks · blink 10 on / 30 off (animated texture) | yes | always | -; - | none | client |
| `docked_lamp` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true: green lamp + screen | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:landing_light"></a>

### starhaven:landing_light

Landing Light. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `pulse` | `lens` | uv | — | — | 40 ticks · 4 frames x 10 ticks brightness pulse | yes | always | -; - | none | client |

<a id="starhaven:shipyard_console"></a>

### starhaven:shipyard_console

Shipyard Console. Classification: **interaction**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `hologram_turn` | `hologram` | rotate | 8, 18, 8 | y | 160 ticks · 2.25 deg/tick | yes | lit=true (ship docked in range) | lit=false: hologram hidden; fade 8 ticks; BER view 32 | block state `lit` (synced) | yes |
| `screen` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:flagship_yard"></a>

### starhaven:flagship_yard

Flagship Yard. Classification: **processing**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `gantry_travel` | `gantry` | translate | 8, 14, 8 | z | 120 ticks · 8 px back and forth along Z, sine | yes | lit=true (building) | lit=false: parks at z 8 over 20 ticks; BER view 32 | block state `lit` (synced) | yes |
| `work_lights` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

<a id="starhaven:hub_console"></a>

### starhaven:hub_console

Hub Console. Classification: **powered**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `registered` | `lit`, `unlit` | emissive | — | — | instant swap of the lit / unlit groups (baked multipart, no renderer) | no | lit=true (hub registered) | lit=false; instant (chunk re-mesh when the block state changes) | block state `lit` (synced) | yes |

## Machines: Ship interior

<a id="starhaven:odyssey_reactor"></a>

### starhaven:odyssey_reactor

Odyssey Reactor. Classification: **continuous, powered**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `plasma_swirl` | `plasma` | uv | — | — | 48 ticks · 8 frames x 6 ticks animated texture | yes | always (today); proposed: reactor running | proposed: dim, no swirl when the reactor is switched off; instant | block state `lit` = the reactor runs (switched on with fuel), set once a second while anyone is aboard and when switched (Stage 7J) | yes |

Also noted by the second machine workstream: **Odyssey Reactor** — class: `continuous`. Process: No block entity and no block state beyond `facing`; the ship's reactor state lives in the Odyssey record (server) and is shown only in the panel.

<a id="starhaven:ship_power_tap"></a>

### starhaven:ship_power_tap

Ship Power Tap. Classification: **processing, powered**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `flow_chase` | `flow_arrows` | uv | — | — | 24 ticks · 3 frames x 8 ticks | yes | lit=true | lit=false (dark arrows); instant | block state `lit` (synced) | yes |
| `flow_display` | `lit` | emissive | — | — | — | yes | lit=true | lit=false | `lit` (synced); direction in/out **not synced** — today: new (we write the BER / mapping) | yes (optional direction state) |

Also noted by the second machine workstream: **Ship Power Tap** — class: `powered`. Process: Moves energy between the ship record and the grid; `lit` = energy moved last tick (in or out).

<a id="starhaven:life_support_core"></a>

### starhaven:life_support_core

Life Support Core. Classification: **continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `scrubber_fan` | `fan` | rotate | 8, 14, 8 | y | 20 ticks · 18 deg/tick | yes | always | -; BER view 32; or an animated texture behind a grille (preferred, no renderer) | none (constant) | client |
| `bubbles` | `electrolyser_water` | uv | — | — | 32 ticks · 8 frames x 4 ticks | yes | always | -; - | none | client |

Also noted by the second machine workstream: **Life-Support Core** — class: `continuous`. Process: No block entity or state beyond `facing`; the ship's air state is in the Odyssey record.

<a id="starhaven:ship_oxygen_tap"></a>

### starhaven:ship_oxygen_tap

Ship Oxygen Tap. Classification: **processing, powered, interaction**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `flow_chase` | `flow_arrows` | uv | — | — | 24 ticks · 3 frames x 8 ticks | yes | lit=true | lit=false (dark arrows); instant | block state `lit` (synced) | yes |
| `valve_wheel` | `wheel` | rotate | wheel centre | z | 10 ticks · 10 ticks | no | "fill tanks" switched | — | "fill tanks" switch in the block-entity update tag (`FillTanks`, `fillTanks()`), sent when switched (Stage 7J) | yes |

Also noted by the second machine workstream: **Ship Oxygen Tap** — class: `powered`, `interaction`. Process: `lit` = oxygen moved in or out last cycle; the "fill tanks" switch is a BE field (not a block state).

<a id="starhaven:helm_console"></a>

### starhaven:helm_console

Helm Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `chart_screen` | `screen_main` | uv | — | — | 64 ticks · 8 frames x 8 ticks | yes | always | -; - | none | client |

<a id="starhaven:engineering_console"></a>

### starhaven:engineering_console

Engineering Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `gauge_needles` | `needles` | uv | — | — | 80 ticks · 4 frames x 20 ticks (slight needle jitter) | yes | always | -; - | none | client |

<a id="starhaven:nav_table"></a>

### starhaven:nav_table

Navigation Table. Classification: **continuous**. Needs a small block entity renderer (Claude) for the moving groups; everything else stays baked. Deliver the moving groups as separate named groups with their pivot set in Blockbench.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `hologram` | `holo_planet` | rotate | 8, 17, 8 | y | 200 ticks · 1.8 deg/tick | yes | always | -; BER view 32 | none | client |

<a id="starhaven:comms_console"></a>

### starhaven:comms_console

Comms Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `signal_meter` | `meter` | uv | — | — | 24 ticks · 6 frames x 4 ticks | yes | always | -; - | none | client |

<a id="starhaven:medical_station"></a>

### starhaven:medical_station

Medical Station. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `vitals` | `vitals_screen` | uv | — | — | 20 ticks · 5 frames x 4 ticks heartbeat trace | yes | always | -; - | none | client |

<a id="starhaven:odyssey_console"></a>

### starhaven:odyssey_console

Odyssey Console. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `screen` | `screen` | uv | — | — | 40 ticks · 5 frames x 8 ticks | yes | always | -; - | none | client |

<a id="starhaven:deck_map_terminal"></a>

### starhaven:deck_map_terminal

Deck Map Terminal. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `you_are_here_blink` | `marker` | uv | — | — | 20 ticks · 2 frames x 10 ticks | yes | always | -; - | none | client |

<a id="starhaven:odyssey_light_strip"></a>

### starhaven:odyssey_light_strip

Odyssey Light Strip. Classification: **environment**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `theme_colour` | `diffuser` | emissive | — | — | colour multiplier from OdysseyLook.tint (6 themes x 3 zones) | no | player aboard their Odyssey with a non-default look | white; instant re-mesh | VesselRecord.look, synced with the vessel status; chunks re-meshed on change | yes |

<a id="starhaven:odyssey_sign"></a>

### starhaven:odyssey_sign

Odyssey Room Sign. Classification: **interaction**. Baked model swaps only (no renderer).

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `symbol_change` | `face` | visibility | — | — | model swap | no | room property | -; instant | block state `room` (synced) | yes |

<a id="starhaven:odyssey_hangar_field"></a>

### starhaven:odyssey_hangar_field

Hangar Field. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `shimmer` | `field` | uv | — | — | 80 ticks · 8 frames x 10 ticks, interpolated | yes | always | -; - | none | client |

## Machines: Other functional and decorative blocks

<a id="starhaven:survey_beacon"></a>

### starhaven:survey_beacon

Survey Beacon. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `lamp_blink` | `lamp` | uv | — | — | 40 ticks · 2 frames (bright 30 / dim 10 ticks) | yes | always | -; - | none (colour from the block entity, synced by update packet) | yes |

<a id="starhaven:leaking_reactor_core"></a>

### starhaven:leaking_reactor_core

Leaking Reactor Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `leak_flicker` | `cracks` | uv | — | — | 30 ticks · 6 frames x 5 ticks irregular flicker | yes | always | -; - | none | client |

<a id="starhaven:ship_log"></a>

### starhaven:ship_log

Ship's Log Terminal. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `cursor_blink` | `screen` | uv | — | — | 20 ticks · 2 frames x 10 ticks | yes | always | -; - | none | client |

<a id="starhaven:emergency_light"></a>

### starhaven:emergency_light

Emergency Light. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `flicker` | `lamp` | uv | — | — | 60 ticks · mostly on, 2 short dips per cycle | yes | always | -; - | none | client |

<a id="starhaven:arc_conduit"></a>

### starhaven:arc_conduit

Arcing Conduit. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `arc` | `active` | uv | — | — | 6 ticks · 3 frames x 2 ticks crackle | yes | active=true (last 31 ticks of each 100-tick cycle) | active=false; instant | block state `active` set by Emitter.setActive (synced) | yes |

<a id="starhaven:gravity_eddy"></a>

### starhaven:gravity_eddy

Gravity Eddy. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `active_phase` | `active`, `idle` | emissive | 8, 8, 8 | y | 100 ticks · swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 100 ticks); instant | block state `active` set by Emitter.setActive (synced) | yes |
| `idle_drift` | `core` | uv | 8, 8, 8 | y | 80 ticks · slow 8-frame texture loop | yes | always | -; - | none | client |

<a id="starhaven:plasma_lattice"></a>

### starhaven:plasma_lattice

Plasma Lattice. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `active_phase` | `active`, `idle` | emissive | 8, 8, 8 | y | 40 ticks · swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 40 ticks); instant | block state `active` set by Emitter.setActive (synced) | yes |
| `idle_drift` | `core` | uv | 8, 8, 8 | y | 80 ticks · slow 8-frame texture loop | yes | always | -; - | none | client |

<a id="starhaven:signal_source"></a>

### starhaven:signal_source

Signal Source. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `active_phase` | `active`, `idle` | emissive | 8, 8, 8 | y | 60 ticks · swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 60 ticks); instant | block state `active` set by Emitter.setActive (synced) | yes |
| `idle_drift` | `core` | uv | 8, 8, 8 | y | 80 ticks · slow 8-frame texture loop | yes | always | -; - | none | client |

<a id="starhaven:strange_object"></a>

### starhaven:strange_object

Strange Object. Classification: **environment**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `active_phase` | `active`, `idle` | emissive | 8, 8, 8 | y | 120 ticks · swap to the active model + animated texture (4 frames x 3 ticks) | no | active=true | active=false (after 120 ticks); instant | block state `active` set by Emitter.setActive (synced) | yes |
| `idle_drift` | `core` | uv | 8, 8, 8 | y | 80 ticks · slow 8-frame texture loop | yes | always | -; - | none | client |

<a id="starhaven:tidal_buoy"></a>

### starhaven:tidal_buoy

Tidal Warning Buoy. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `strobe` | `lamp` | uv | — | — | 40 ticks · on 6 / off 34 ticks | yes | always | -; - | none | client |

<a id="starhaven:gravity_well_core"></a>

### starhaven:gravity_well_core

Gravity Well Core. Classification: **continuous**. Animated textures only (no renderer): deliver each animated face as a vertical frame strip.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `core_pulse` | `core` | uv | — | — | 60 ticks · 6 frames x 10 ticks | yes | while the well is active in that dimension | -; - | none (dimension rule) | client |

## 4. Spacecraft and vehicles

From the craft workstream (ASSETS-CRAFT, 2026-12-06, code at commit `91fda1a` and the 7K flight-overhaul branch
`worktree-agent-aff461fad6d8284e8`, commit `9c7b3a5`). Geometry, seats and attachment points: `SPACECRAFT_SPECIFICATIONS.md`, `VEHICLE_SPECIFICATIONS.md` (their conventions apply). There is no free-flight
state: spacecraft have ground maneuvering (hover ≤ 3 blocks), pad-to-pad transport, orbital repositioning and
the launch/landing sequence.

<!-- batch:shared:start scope=spacecraft,vehicle,vehicles -->
#### How to read the craft animation tables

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

#### Signals (what drives craft animations)

| Signal | Kind | Values / meaning | Status |
|---|---|---|---|
| Shuttle `STATE` | synced int (`SkylarkEntity.State` ordinal) | 0 `LANDED`, 1 `LAUNCHING`, 2 `TRANSIT`, 3 `ARRIVING`, 4 `FLYING` (retired by 7K), 5 `DESCENDING`, 6 `COUNTDOWN`, 7 `MANEUVER` | ✅ (6, 7: 7K) |
| Shuttle `STATE_TICKS` | synced int | ticks in the state | ✅ |
| Shuttle constants (7K) | — | `COUNTDOWN_TICKS` 100, `HOLD_TICKS` 30, `ASCENT_TICKS` 110 (LAUNCHING lasts 140), `DESCENT_TICKS` 150, `ARRIVAL_HEIGHT` 90 blocks | 7K |
| Shuttle `ANCHOR`, `LIMIT` | synced (7K) | centre of the maneuvering area; why the last maneuvering move was refused | 7K |
| `touchdownAt` | client field (7K) | client tick at which `ARRIVING/DESCENDING → LANDED` was seen | 7K |
| Passenger list | vanilla, synced to all clients | a client can see a player board or leave | ✅ (used as a trigger) |
| `DOCKED` | synced boolean (Stage 7J), `docked()` | the shuttle is clamped at a Docking Port or an Odyssey bay (kept in step with the server's `dockedAt`) | ✅ |
| `MOVE` | 🛠 new synced byte (optional) | maneuvering input direction (forward/back/strafe/turn), for RCS puffs and a ≤ 2° lean | 🛠 we add if used |
| Vessel `STATE`, `STATE_TICKS` (Wayfarer, Odyssey) | synced | 0 `LANDED` (Odyssey: parked), 1 `LAUNCHING` (departing), 2 `TRANSIT`, 3 `ARRIVING` | ✅ |
| Vehicle `ENERGY`, `LIGHTS`, `CHARGING`, `UPGRADES`, `OXYGEN` | synced | battery; headlights switch; > 0 for 10 ticks after a pad charge; upgrade bitmask (bit = `VehicleUpgrade` ordinal); cabin air | ✅ |
| Rover `wheelRoll`, `bodyPitch/Roll`, `bob` | client, computed from motion on every client | wheel angle; suspension | ✅ |
| Rover `clientSteer` | client: the driver's input on the driver's client; every other client derives it from the rover's turn rate (Stage 7J) | −1..1 steering | ✅ |
| Exosuit `walkPhase`, `walkAmount` | client, computed from motion on every client | stride phase (+moved·2.2 rad per tick), stride strength 0..1 | ✅ |
| Exosuit `boosting()` | synced `JETS` (Stage 7J) | jump jets firing | ✅ |
| Driver `swinging` | vanilla player arm swing, synced | the driver is mining/using | ✅ |
| Sub `propeller` | client | angle, `+= min(1.2, moved·6 + 0.15 if piloted and powered)` rad per tick | ✅ |
| Jetpack thrust | the wearer's client; others from the server's `JetpackFlames` broadcast (Stage 7J), `Stage3Client.jetpackFiring(entity)` | thrusting | ✅ |
| Jetpack fuel | item data component `starhaven:jetpack_fuel` on the chestplate, visible to all clients | 0..600 ticks | ✅ |

<!-- batch:shared:end -->

<a id="starhaven:skylark"></a>
<a id="starhaven:kestrel"></a>
<a id="starhaven:condor"></a>

### starhaven:skylark · starhaven:kestrel · starhaven:condor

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

<a id="starhaven:wayfarer"></a>

### starhaven:wayfarer

| # | Animation | Groups | Pivot / axis | Type | Duration | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| W1 | lights, strobe | as S1, S2 | — | emissive | — | — | always | — | renderer | ✅ |
| W2 | `airlock_door` | `airlock_door`; lamp (−52..−50, 55..57, 0..2) | slides along +Z | translate 20 px + emissive (lamp green open / red sealed) | 12 ticks | no | `LANDED` and a player within 6 blocks of the door (client check, no sync) | closes 12 ticks after nobody is near; sealed (red) in every other state | `STATE` + client proximity | 🛠 |
| W3 | `launch` | all plumes, legs | strut hinges (±30, 18.52, ±56), nose (0, 20.5, −92), X | emissive + scale; rotate | thrust `ramp(t, 0, 8)`; gear up t 20–40; rises `0.0012·t²` blocks (code) | no | `LAUNCHING` t 0–100 (no hold-down) | → `TRANSIT` | renderer | ✅ (🛠 hinged legs) |
| W4 | `transit` | main plumes (0, 51, 117), (±26, 36, 117) | — | scale + emissive | thrust 0.7, full-bright hull | steady | `TRANSIT` | — | renderer | ✅ |
| W5 | `radiators_deploy` | dorsal `radiator_l/_r` | (∓20, 68, 79), Z | rotate | from 30° cant to 60° over 40 ticks | no | `TRANSIT` t 0–40 | back over 40 ticks in `ARRIVING` t 0–40 | `STATE` | 🛠 optional |
| W6 | `arrival` | lift plumes, legs, floodlights | — | as S12/S13 | thrust cut t 134–140; gear t 90–120; floods on from t 40 | no | `ARRIVING` t 0–140 (from 80 blocks up) | → `LANDED` | renderer | ✅ (🛠 floods) |

<a id="starhaven:odyssey"></a>

### starhaven:odyssey

Units: 1 model unit = 1/4 block.

| # | Animation | Groups | Type | Duration / speed | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|
| O1 | `lights` | `_lights` faces (windows, hangar field, nav lights, mast lights) | emissive | `clamp(1.3 − skyDarken, 0.5, 1.0)` | steady | always | — | renderer | ✅ |
| O2 | `strobe` | `_strobe` faces (bow and aft mast) | emissive | double flash ticks 0–2 and 5–7 of every 40 (offset per entity id) | yes | always | — | renderer | ✅ |
| O3 | `drive_glow` | `drive_c`, `drive_l`, `drive_r` thrust discs and bells (`_thrust`) | emissive | 0.18 parked; flicker `0.92 + 0.05 sin(1.7t) + 0.03 sin(4.9t + 1)` otherwise | yes | `STATE` ≠ 0 | back to 0.18 when parked | renderer | ✅ |
| O4 | `drive_spool` | as O3 | emissive | ramp 0.18 → 1.0 over the first 40 ticks of departing; 1.0 → 0.18 over the last 40 of arriving | no | `LAUNCHING` t 0–40; `ARRIVING` t 100–140 | — | `STATE_TICKS` (`DEPART_TICKS` 100, `ARRIVE_TICKS` 140) | 🛠 |
| O5 | `hangar_field_pulse` | `hangar_field` | emissive (uv scroll optional) | brightness 0.7 ↔ 1.0, 60-tick sine | yes | parked | dim to 0.4 while travelling | `STATE` | 🛠 |
| O6 | `dock_port_lamps` | `dock_port_*` frames | emissive (amber) | 1 s on / 1 s off, the four ports in sequence | yes | parked | off while travelling | `STATE` | 🛠 |

The shell itself moves in code (departing: slides forward along its nose `0.006·t²` blocks over 100 ticks; arriving:
glides in from 24 blocks behind over 140 ticks). No hatch animation: boarding is by clicking the hull, and shuttles
use the interior hangar.

<a id="starhaven:rover"></a>

### starhaven:rover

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

<a id="starhaven:exosuit"></a>

### starhaven:exosuit

Walk cycle (existing, `VehicleRenderers.poseExosuit`): `phase` = `walkPhase` (+ distance moved × 2.2 rad per tick:
a full stride every ≈ 16.8 ticks at the top speed of 0.17 b/tick), `amt` = `walkAmount` (eases 30 %/tick toward
speed / 0.17). The starboard leg runs half a cycle (π) behind the port leg; arms swing opposite to the legs.

| # | Animation | Groups | Pivot / axis | Type | Values | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| X1 | `walk_hip` | `leg_l`, `leg_r` | hips (∓12.5, 23.785, −1), X | rotate | rest (thigh 30° back) ± **25.8°** × `sin(phase)` × amt | yes | walking | eases to rest | `walkPhase`, `walkAmount` | ✅ |
| X2 | `walk_knee` | `knee_l`, `knee_r` | +(0, −12, 0) from the hip, X | rotate | extra bend up to **28.6°** × `max(0, sin(phase + π/2))` × amt (bends on the forward swing) | yes | walking | rest (60° bend) | same | ✅ |
| X3 | `walk_foot` | `foot_l`, `foot_r` | +(0, −12, 0) from the knee, X | rotate | **−14.3°** × `sin(phase)` × amt (keeps the foot flat) | yes | walking | flat | same | ✅ |
| X4 | `walk_arms` | `arm_l`, `arm_r` | shoulders (∓12.5, 28.5, −8.5), X | rotate | ± **14.3°**, opposite phase to the same-side leg | yes | walking | rest (10° forward) | same | ✅ |
| X5 | `walk_sway` | whole body (not keyed) | — | code | roll `2.5° × sin(phase) × amt`, lift `0.07 b × |sin(phase)| × amt` | yes | walking | — | `riderRoll/riderLift` | ✅ (do not model) |
| X6 | `drill_spin` | `drill_bit` | +(0, 0, −11) from the elbow, Z (its own axis) | rotate | **1.2 rad/tick** while drilling; idle 0.05 rad/tick | yes | `DRILL_ARM` fitted (bit 5) and the driver is swinging | idle spin | `UPGRADES`, player swing | ✅ |
| X7 | `drill_thrust` | `forearm_r` | elbow, X | rotate | forearm tips down 15° in 3 ticks, back in 3 | per swing | driver swinging with the drill | — | player swing | 🛠 |
| X8 | `claw_grip` | `claw_top`, `claw_bottom` | +(0, ±1.5, −11) from the elbow, X | rotate | jaws close from ±12° to ±2° in 4 ticks, open in 4 | per swing | driver swinging / using (claw arm) | — | player swing | 🛠 (static today) |
| X9 | `jump_jets` | `leg_l`, `leg_r`; `jets_l/_r` flames | hips, X | rotate + emissive/scale | legs swing feet-forward 17° (tuck); flames length 0.6–1.0 flicker | while firing | `JUMP_JETS` fitted (bit 6) and the jets fire | release over 6 ticks | `boosting()` — **server-only today**, 🛠 we sync a flag | ✅ code exists, never seen by clients; 🛠 |
| X10 | `shoulder_lamps` | `lights` + beams | — | emissive | on/off | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| X11 | `upgrade_parts` | drill vs. plain hand on `arm_r`, `jets_*` (bit 6), `pods_*` (bit 7), thermal plating panels (bit 8) | — | visibility | — | — | upgrade fitted | — | `UPGRADES` | 🛠 (drill always drawn today) |

Rule: in every pose of X1–X4 and X7–X9 no part may enter the cockpit view cones (`check_animation` tests this).

<a id="starhaven:selkie_submersible"></a>

### starhaven:selkie_submersible

| # | Animation | Groups | Pivot / axis | Type | Speed | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| U1 | `propellers` | `propeller_left`, `propeller_right` | (∓15.5, 13, 16), Z | rotate (counter-rotating) | `min(1.2, moved × 6 + 0.15)` rad/tick (0.15 idle while piloted and powered; up to ≈ 3.8 rev/s) | yes | piloted / moving | coasts to 0 | client `propeller` | ✅ |
| U2 | `headlights` | `lights` + beams | — | emissive + visibility | on/off | steady | `LIGHTS` and `ENERGY` > 0 | off | synced | ✅ |
| U3 | `nav_lamps` | pod-nose lamps, stern light | — | emissive | steady (red port, green starboard, white stern) | steady | always | — | `_lights` | ✅ |
| U4 | `sonar_ping` | sonar dome ring | — | emissive (cyan) pulse 10 ticks | every 60 ticks | yes | `SUB_SONAR` fitted (bit 15) and piloted | — | `UPGRADES` (client timer; the server's cooldown is not synced) | 🛠 |
| U5 | `sample_arm_idle` | `sample_arm` | (11.5, 5.5, −33), X | rotate | ±4° slow sway, 80 ticks | yes | piloted | rest | client time | 🛠 optional |
| U6 | `upgrade_parts` | `cargo_pod` (bit 13), `floodlights` (bit 14), pressure-hull bands (bit 12) | — | visibility | — | — | fitted | — | `UPGRADES` | 🛠 |

The hull stays level in game (no body pitch): do not tilt the model when diving.

<a id="starhaven:jetpack"></a>

### starhaven:jetpack

| # | Animation | Groups | Pivot / axis | Type | Values | Loop | On | Off | Source | Status |
|---|---|---|---|---|---|---|---|---|---|---|
| J1 | `visible` | `jetpack` | player body (0, 24, 0) | visibility | — | — | the chestplate carries the jetpack module | hidden | equipment (synced by vanilla) | 🛠 |
| J2 | `thrust_flames` | `flame_l`, `flame_r` | nozzle exits (∓3, 10, 6), −Y | scale (length 0.6–1.0, new random value every tick) + emissive | ignite in 2 ticks, fade in 4 | while thrusting | jump held in the air with fuel | fade | local client; 🛠 broadcast so others see it | 🛠 |
| J3 | `nozzle_glow` | `nozzle_l/_r` emissive | — | emissive | heats 0 → 1 in 10 ticks of thrust, cools over 40 ticks | — | thrusting | cooling | as J2 | 🛠 |
| J4 | `fuel_gauge` | gauge element (3 segments) | — | uv/emissive | segments lit = ceil(3 × fuel / 600) | — | always | — | `starhaven:jetpack_fuel` | 🛠 |

Existing effects that stay: a flame particle every 4 ticks below the player and the `starhaven:exosuit.jets`
sound every 8 ticks (pitch 1.4).

## 5. Equipment

Item icons change by item-model predicates read from the item's synced data components (oxygen held, fuel,
modules) — no keyframes. Each state is one more 16 × 16 icon (or a worn model part) named in the spec. Guarded
equipment families are spoiler content (`docs/spoilers/assets/`).

<a id="starhaven:spacesuit_chestplate"></a>

### starhaven:spacesuit_chestplate

**Spacesuit Torso** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `modules` | — | uv | — | — | — | no | proposal: `starhaven:modules` = installed module count 0..3 | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:scanner"></a>

### starhaven:scanner

**Scanner** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `scanning` | — | uv | — | — | — | no | proposal: `starhaven:scanning` = 1 while in use | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:gravimeter"></a>

### starhaven:gravimeter

**Gravimeter** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `needle` (needle_0..7) | — | uv | — | — | — | no | proposal: 8 needle angles like the vanilla compass, pointing at the last measured well | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:resource_detector"></a>

### starhaven:resource_detector

**Resource Detector** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `pulse` | — | uv | — | — | — | no | proposal: `starhaven:pulse` = 1 for 2 s after a pulse | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:advanced_resource_detector"></a>

### starhaven:advanced_resource_detector

**Advanced Resource Detector** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `pulse` | — | uv | — | — | — | no | proposal: as the Resource Detector | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:gossamer_glider"></a>

### starhaven:gossamer_glider

**Gossamer Glider** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `open` | — | uv | — | — | — | no | proposal: `starhaven:open` = 1 while gliding | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |
| `canopy_3d` | — | uv | — | — | — | no | optional: a worn/held canopy model drawn over the player while gliding | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:oxygen_tank"></a>

### starhaven:oxygen_tank

**Oxygen Tank** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill` (fill_0..3) | — | uv | — | — | — | no | proposal: `starhaven:fill` = o2/capacity, overrides at 0, 0.01, 0.34, 0.67 | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:high_capacity_oxygen_tank"></a>

### starhaven:high_capacity_oxygen_tank

**High-Capacity Oxygen Tank** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill` (fill_0..3) | — | uv | — | — | — | no | proposal: as the Oxygen Tank | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:emergency_shelter_pack"></a>

### starhaven:emergency_shelter_pack

**Emergency Shelter Pack** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `charged` | — | uv | — | — | — | no | proposal: `starhaven:fill` > 0 | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:water_canister"></a>

### starhaven:water_canister

**Water Canister** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `fill` (fill_0..2) | — | uv | — | — | — | no | proposal: `starhaven:fill` = water/capacity at 0, 0.01, 0.5 | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:suit_maneuvering_unit"></a>

### starhaven:suit_maneuvering_unit

**Suit Module: Maneuvering Unit** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `worn` | — | uv | — | — | — | no | optional: small thruster packs on the suit back while installed | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

<a id="starhaven:suit_helmet_lamp"></a>

### starhaven:suit_helmet_lamp

**Suit Module: Helmet Lamp** — class: `interaction`.

| State | Groups / layers | Type | Pivot (px) | Axis | Timing | Loop | On | Off / transition | Driven by | Synced |
|---|---|---|---|---|---|---|---|---|---|---|
| `worn_lamp` | — | uv | — | — | — | no | optional: a lamp on the worn helmet, lit (emissive) when the module is installed | — | new item predicate (Claude) | yes (needs an item model predicate (code); the value is a synced data component) |

## 6. Wildlife

From the creature workstream: parts, pivots and clips of the 42 public species (guardians are
spoiler content and live in `docs/spoilers/assets/`). Geometry and textures: `CREATURE_SPECIFICATIONS.md`.

<!-- batch:shared:start scope=creature,wildlife -->
#### How to read the creature animation sections

- **Space.** Pixels; x = left, -y = up (y = 0 = feet), -z = forward. "pivot" is relative to the parent group, "abs"
  is in model space (sum of the chain). Rest rotations are in degrees (Java applies Z, then Y, then X).
- **Axes.** `xRot` = pitch (nose/limb up-down), `yRot` = yaw (left-right swing), `zRot` = roll; `xScale`/`yScale` =
  squash and stretch (bells). Values in the code are radians added to the rest pose every frame.
- **Drivers.** `locomotion` = `swimPhase`/`swimAmount` (the walk/swim/flap cycle); `turn` = `bend`; `display` =
  synced DISPLAY; `rest` = synced REST; `idle` = the free-running `age` clock. `phase(e, partial)` etc. are the
  interpolated inputs of the shared table in the spec file.
- **Cycle length.** `swimPhase` advances `idleBeat + beat*amount` radians per tick, so one cycle is
  `2*pi/(idleBeat + beat*amount)` ticks; age sways of `sin(age*f)` repeat every `2*pi/f` ticks. Durations below are
  rounded ticks (20 ticks = 1 s).
- **Loop rules.** `loop` clips repeat, blended by `swimAmount` (locomotion) or always on (idle). `hold while on`
  clips ease in while the synced value rises, hold, and ease out when it falls (blend weight = the smoothed value).
  `additive` clips are layered on top (turn bend). `once` clips play from a trigger (hurt, death, strike).
- **Blockbench.** Name each animation exactly as the clip; set loop mode to match; key the groups listed. Extra
  groups may be animated if they are new parts you add.
- **NEW** marks clips that need a small integration step (an entity event for strikes; the optional hurt/death clips
  read vanilla `hurtTime`/`deathTime`, which need no new sync).
<!-- batch:shared:end -->

## Wildlife: Europa (Sol system, sub-surface ocean under the ice) — 5 species

<a id="starhaven:frostglint"></a>

### starhaven:frostglint

Frostglint — animator `Frostglint` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Frostglint: a quick tail beat (tail and fin lag behind the body), fluttering pectorals.

Inputs: idleBeat 0.25, beat 0.95 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.35 rad/tick = 18.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=6 (torso, head, jaw, lure, dorsal, anal_fin)
  fin_left  pivot=[1.5, 1, -1.5] abs=[1.5, -2, -1.5] rest-rot(deg)=[0, -35, 12]  boxes=1 (pectoral)
  fin_right  pivot=[-1.5, 1, -1.5] abs=[-1.5, -2, -1.5] rest-rot(deg)=[0, 35, -12]  boxes=1 (pectoral_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -3, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `fin_left` | [1.5, -2, -1.5] | zRot | idle |
| `fin_right` | [-1.5, -2, -1.5] | zRot | idle |
| `tail` | [0, -3, 3] | yRot | locomotion, turn |
| `tail_fin` | [0, -3, 5] | yRot | locomotion, turn |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_right`, `tail`, `tail_fin` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail`, `tail_fin` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Frostglint implements CreatureModel.Animator {
    private final ModelPart body, tail, tailFin, finL, finR;

    public Frostglint(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        tailFin = tail.getChild("tail_fin");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        body.yRot += -0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f) + b * 0.35f;
        tailFin.yRot += 0.6f * a * Mth.sin(p - 1.8f) + b * 0.2f;
        finL.zRot += 0.3f * Mth.sin(age * 0.35f);
        finR.zRot -= 0.3f * Mth.sin(age * 0.35f);
    }
}
```

<a id="starhaven:ventshell"></a>

### starhaven:ventshell

Ventshell Grazer — animator `Ventshell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ventshell: a five-pair walking wave (swing + lift), sweeping feelers, a slowly flexing tail fan.

Inputs: idleBeat 0.04, beat 0.35 rad/tick; turn rate 5 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90, 0.09 rad/tick = 70, 0.11 rad/tick = 57.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=14 (underside, plate_1, plate_2, plate_3, plate_4, knob, knob_2, knob_3, spike, spike_2, spike_3, spike_4, spike_5, spike_6)
  head  pivot=[0, 0, -9] abs=[0, -4, -9]  boxes=3 (head_shield, brow, mouthparts)
    antenna_left  pivot=[3, -0.5, -4] abs=[3, -4.5, -13] rest-rot(deg)=[-12, -28, 0]  boxes=1 (feeler)
    antenna_right  pivot=[-3, -0.5, -4] abs=[-3, -4.5, -13] rest-rot(deg)=[-12, 28, 0]  boxes=1 (feeler_2)
  tail  pivot=[0, 0, 8] abs=[0, -4, 8]  boxes=1 (tail_plate)
    tail_fan  pivot=[0, 0, 3] abs=[0, -4, 11]  boxes=1 (fan)
  leg_l0  pivot=[5, 1.5, -6] abs=[5, -2.5, -6] rest-rot(deg)=[0, -15, 15]  boxes=1 (leg_upper)
    foot_l0  pivot=[4, 0, 0] abs=[9, -2.5, -6] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower)
  leg_r0  pivot=[-5, 1.5, -6] abs=[-5, -2.5, -6] rest-rot(deg)=[0, 15, -15]  boxes=1 (leg_upper_2)
    foot_r0  pivot=[-4, 0, 0] abs=[-9, -2.5, -6] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_2)
  leg_l1  pivot=[5, 1.5, -3] abs=[5, -2.5, -3] rest-rot(deg)=[0, -7.5, 15]  boxes=1 (leg_upper_3)
    foot_l1  pivot=[4, 0, 0] abs=[9, -2.5, -3] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_3)
  leg_r1  pivot=[-5, 1.5, -3] abs=[-5, -2.5, -3] rest-rot(deg)=[0, 7.5, -15]  boxes=1 (leg_upper_4)
    foot_r1  pivot=[-4, 0, 0] abs=[-9, -2.5, -3] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_4)
  leg_l2  pivot=[5, 1.5, 0] abs=[5, -2.5, 0] rest-rot(deg)=[0, 0, 15]  boxes=1 (leg_upper_5)
    foot_l2  pivot=[4, 0, 0] abs=[9, -2.5, 0] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_5)
  leg_r2  pivot=[-5, 1.5, 0] abs=[-5, -2.5, 0] rest-rot(deg)=[0, 0, -15]  boxes=1 (leg_upper_6)
    foot_r2  pivot=[-4, 0, 0] abs=[-9, -2.5, 0] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_6)
  leg_l3  pivot=[5, 1.5, 3] abs=[5, -2.5, 3] rest-rot(deg)=[0, 7.5, 15]  boxes=1 (leg_upper_7)
    foot_l3  pivot=[4, 0, 0] abs=[9, -2.5, 3] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_7)
  leg_r3  pivot=[-5, 1.5, 3] abs=[-5, -2.5, 3] rest-rot(deg)=[0, -7.5, -15]  boxes=1 (leg_upper_8)
    foot_r3  pivot=[-4, 0, 0] abs=[-9, -2.5, 3] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_8)
  leg_l4  pivot=[5, 1.5, 6] abs=[5, -2.5, 6] rest-rot(deg)=[0, 15, 15]  boxes=1 (leg_upper_9)
    foot_l4  pivot=[4, 0, 0] abs=[9, -2.5, 6] rest-rot(deg)=[0, 0, 48]  boxes=1 (leg_lower_9)
  leg_r4  pivot=[-5, 1.5, 6] abs=[-5, -2.5, 6] rest-rot(deg)=[0, -15, -15]  boxes=1 (leg_upper_10)
    foot_r4  pivot=[-4, 0, 0] abs=[-9, -2.5, 6] rest-rot(deg)=[0, 0, -48]  boxes=1 (leg_lower_10)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `antenna_left` | [3, -4.5, -13] | xRot, yRot | idle |
| `antenna_right` | [-3, -4.5, -13] | xRot, yRot | idle |
| `tail_fan` | [0, -4, 11] | xRot | idle, locomotion |
| `leg_l0` | [5, -2.5, -6] | yRot, zRot | idle, locomotion |
| `leg_r0` | [-5, -2.5, -6] | yRot, zRot | idle, locomotion |
| `leg_l1` | [5, -2.5, -3] | yRot, zRot | idle, locomotion |
| `leg_r1` | [-5, -2.5, -3] | yRot, zRot | idle, locomotion |
| `leg_l2` | [5, -2.5, 0] | yRot, zRot | idle, locomotion |
| `leg_r2` | [-5, -2.5, 0] | yRot, zRot | idle, locomotion |
| `leg_l3` | [5, -2.5, 3] | yRot, zRot | idle, locomotion |
| `leg_r3` | [-5, -2.5, 3] | yRot, zRot | idle, locomotion |
| `leg_l4` | [5, -2.5, 6] | yRot, zRot | idle, locomotion |
| `leg_r4` | [-5, -2.5, 6] | yRot, zRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `antenna_left`, `antenna_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 16 ticks at amount 1 (2*pi/(0.04+0.35)) |
| `walk_fast` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ventshell implements CreatureModel.Animator {
    private final ModelPart antL, antR, fan;
    private final ModelPart[] legL = new ModelPart[5], legR = new ModelPart[5];

    public Ventshell(ModelPart root) {
        ModelPart body = root.getChild("body");
        ModelPart head = body.getChild("head");
        antL = head.getChild("antenna_left");
        antR = head.getChild("antenna_right");
        fan = body.getChild("tail").getChild("tail_fan");
        for (int i = 0; i < 5; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial));
        antL.xRot += 0.08f * Mth.sin(age * 0.11f);
        antL.yRot += 0.15f * Mth.sin(age * 0.07f);
        antR.xRot += 0.08f * Mth.sin(age * 0.11f + 1.3f);
        antR.yRot -= 0.15f * Mth.sin(age * 0.07f + 0.6f);
        fan.xRot += 0.12f * Mth.sin(age * 0.09f) + 0.25f * a * Mth.sin(p * 2);
        for (int i = 0; i < 5; i++) {
            float q = p + i * 1.1f, idle = 0.04f * Mth.sin(age * 0.05f + i);
            legL[i].yRot += 0.45f * a * Mth.sin(q) + idle;
            legL[i].zRot += -0.25f * a * Math.max(0, Mth.cos(q));
            legR[i].yRot += 0.45f * a * Mth.sin(q + Mth.PI) - idle;
            legR[i].zRot += 0.25f * a * Math.max(0, Mth.cos(q + Mth.PI));
        }
    }
}
```

<a id="starhaven:lantern_bell"></a>

### starhaven:lantern_bell

Lantern Bell — animator `LanternBell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Lantern Bell: the bell contracts and relaxes (rim flaps flare, the bell squeezes), arms and tentacles trail.

Inputs: idleBeat 0.07, beat 0.14 rad/tick; turn rate 3 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.04 rad/tick = 157, 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
bell  pivot=[0, -22, 0] abs=[0, -22, 0]  boxes=5 (crown, dome, skirt, core, core_stem)
  flap_front  pivot=[0, 2, -6] abs=[0, -20, -6]  boxes=1 (flap)
  flap_back  pivot=[0, 2, 6] abs=[0, -20, 6]  boxes=1 (flap_2)
  flap_left  pivot=[6, 2, 0] abs=[6, -20, 0]  boxes=1 (flap_3)
  flap_right  pivot=[-6, 2, 0] abs=[-6, -20, 0]  boxes=1 (flap_4)
  arm_0  pivot=[1.5, 4, 1.5] abs=[1.5, -18, 1.5] rest-rot(deg)=[0, 45, 0]  boxes=1 (arm_frill)
    arm_0_2  pivot=[0, 5, 0] abs=[1.5, -13, 1.5]  boxes=1 (arm_frill_2)
  arm_1  pivot=[-1.5, 4, 1.5] abs=[-1.5, -18, 1.5] rest-rot(deg)=[0, -45, 0]  boxes=1 (arm_frill_3)
    arm_1_2  pivot=[0, 5, 0] abs=[-1.5, -13, 1.5]  boxes=1 (arm_frill_4)
  arm_2  pivot=[1.5, 4, -1.5] abs=[1.5, -18, -1.5] rest-rot(deg)=[0, -45, 0]  boxes=1 (arm_frill_5)
    arm_2_2  pivot=[0, 5, 0] abs=[1.5, -13, -1.5]  boxes=1 (arm_frill_6)
  arm_3  pivot=[-1.5, 4, -1.5] abs=[-1.5, -18, -1.5] rest-rot(deg)=[0, 45, 0]  boxes=1 (arm_frill_7)
    arm_3_2  pivot=[0, 5, 0] abs=[-1.5, -13, -1.5]  boxes=1 (arm_frill_8)
  tentacle_0  pivot=[5, 2, 0] abs=[5, -20, 0]  boxes=1 (strand)
    tentacle_0_2  pivot=[0, 5, 0] abs=[5, -15, 0]  boxes=1 (strand_2)
      tentacle_0_3  pivot=[0, 5, 0] abs=[5, -10, 0]  boxes=1 (strand_3)
  tentacle_1  pivot=[-5, 2, 0] abs=[-5, -20, 0]  boxes=1 (strand_4)
    tentacle_1_2  pivot=[0, 5, 0] abs=[-5, -15, 0]  boxes=1 (strand_5)
      tentacle_1_3  pivot=[0, 5, 0] abs=[-5, -10, 0]  boxes=1 (strand_6)
  tentacle_2  pivot=[0, 2, 5] abs=[0, -20, 5]  boxes=1 (strand_7)
    tentacle_2_2  pivot=[0, 5, 0] abs=[0, -15, 5]  boxes=1 (strand_8)
      tentacle_2_3  pivot=[0, 5, 0] abs=[0, -10, 5]  boxes=1 (strand_9)
  tentacle_3  pivot=[0, 2, -5] abs=[0, -20, -5]  boxes=1 (strand_10)
    tentacle_3_2  pivot=[0, 5, 0] abs=[0, -15, -5]  boxes=1 (strand_11)
      tentacle_3_3  pivot=[0, 5, 0] abs=[0, -10, -5]  boxes=1 (strand_12)
  tentacle_4  pivot=[4, 2, 4] abs=[4, -20, 4]  boxes=1 (strand_13)
    tentacle_4_2  pivot=[0, 5, 0] abs=[4, -15, 4]  boxes=1 (strand_14)
      tentacle_4_3  pivot=[0, 5, 0] abs=[4, -10, 4]  boxes=1 (strand_15)
  tentacle_5  pivot=[-4, 2, 4] abs=[-4, -20, 4]  boxes=1 (strand_16)
    tentacle_5_2  pivot=[0, 5, 0] abs=[-4, -15, 4]  boxes=1 (strand_17)
      tentacle_5_3  pivot=[0, 5, 0] abs=[-4, -10, 4]  boxes=1 (strand_18)
  tentacle_6  pivot=[4, 2, -4] abs=[4, -20, -4]  boxes=1 (strand_19)
    tentacle_6_2  pivot=[0, 5, 0] abs=[4, -15, -4]  boxes=1 (strand_20)
      tentacle_6_3  pivot=[0, 5, 0] abs=[4, -10, -4]  boxes=1 (strand_21)
  tentacle_7  pivot=[-4, 2, -4] abs=[-4, -20, -4]  boxes=1 (strand_22)
    tentacle_7_2  pivot=[0, 5, 0] abs=[-4, -15, -4]  boxes=1 (strand_23)
      tentacle_7_3  pivot=[0, 5, 0] abs=[-4, -10, -4]  boxes=1 (strand_24)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `bell` | [0, -22, 0] | xScale, yScale | locomotion |
| `flap_front` | [0, -20, -6] | xRot | locomotion |
| `flap_back` | [0, -20, 6] | xRot | locomotion |
| `flap_left` | [6, -20, 0] | zRot | locomotion |
| `flap_right` | [-6, -20, 0] | zRot | locomotion |
| `arm_0` | [1.5, -18, 1.5] | xRot | idle |
| `arm_0_2` | [1.5, -13, 1.5] | xRot | idle |
| `arm_1` | [-1.5, -18, 1.5] | xRot | idle |
| `arm_1_2` | [-1.5, -13, 1.5] | xRot | idle |
| `arm_2` | [1.5, -18, -1.5] | xRot | idle |
| `arm_2_2` | [1.5, -13, -1.5] | xRot | idle |
| `arm_3` | [-1.5, -18, -1.5] | xRot | idle |
| `arm_3_2` | [-1.5, -13, -1.5] | xRot | idle |
| `tentacle_0` | [5, -20, 0] | xRot, zRot | idle, locomotion |
| `tentacle_0_2` | [5, -15, 0] | xRot, zRot | idle, locomotion |
| `tentacle_0_3` | [5, -10, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1` | [-5, -20, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1_2` | [-5, -15, 0] | xRot, zRot | idle, locomotion |
| `tentacle_1_3` | [-5, -10, 0] | xRot, zRot | idle, locomotion |
| `tentacle_2` | [0, -20, 5] | xRot, zRot | idle, locomotion |
| `tentacle_2_2` | [0, -15, 5] | xRot, zRot | idle, locomotion |
| `tentacle_2_3` | [0, -10, 5] | xRot, zRot | idle, locomotion |
| `tentacle_3` | [0, -20, -5] | xRot, zRot | idle, locomotion |
| `tentacle_3_2` | [0, -15, -5] | xRot, zRot | idle, locomotion |
| `tentacle_3_3` | [0, -10, -5] | xRot, zRot | idle, locomotion |
| `tentacle_4` | [4, -20, 4] | xRot, zRot | idle, locomotion |
| `tentacle_4_2` | [4, -15, 4] | xRot, zRot | idle, locomotion |
| `tentacle_4_3` | [4, -10, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5` | [-4, -20, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5_2` | [-4, -15, 4] | xRot, zRot | idle, locomotion |
| `tentacle_5_3` | [-4, -10, 4] | xRot, zRot | idle, locomotion |
| `tentacle_6` | [4, -20, -4] | xRot, zRot | idle, locomotion |
| `tentacle_6_2` | [4, -15, -4] | xRot, zRot | idle, locomotion |
| `tentacle_6_3` | [4, -10, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7` | [-4, -20, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7_2` | [-4, -15, -4] | xRot, zRot | idle, locomotion |
| `tentacle_7_3` | [-4, -10, -4] | xRot, zRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_0`, `arm_0_2`, `arm_1`, `arm_1_2`, `arm_2`, `arm_2_2`, `arm_3`, `arm_3_2`, `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | always (no movement); swimPhase advances at idleBeat 0.07 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 90 ticks) |
| `swim` | `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 30 ticks at amount 1 (2*pi/(0.07+0.14)) |
| `swim_fast` | `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 26 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class LanternBell implements CreatureModel.Animator {
    private final ModelPart bell, front, back, left, right;
    private final ModelPart[][] tentacles = new ModelPart[8][3];
    private final ModelPart[][] arms = new ModelPart[4][2];

    public LanternBell(ModelPart root) {
        bell = root.getChild("bell");
        front = bell.getChild("flap_front");
        back = bell.getChild("flap_back");
        left = bell.getChild("flap_left");
        right = bell.getChild("flap_right");
        for (int k = 0; k < 8; k++) {
            tentacles[k][0] = bell.getChild("tentacle_" + k);
            tentacles[k][1] = tentacles[k][0].getChild("tentacle_" + k + "_2");
            tentacles[k][2] = tentacles[k][1].getChild("tentacle_" + k + "_3");
        }
        for (int k = 0; k < 4; k++) {
            arms[k][0] = bell.getChild("arm_" + k);
            arms[k][1] = arms[k][0].getChild("arm_" + k + "_2");
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        float flare = 0.25f + 0.35f * pulse;
        front.xRot -= flare;
        back.xRot += flare;
        left.zRot -= flare;
        right.zRot += flare;
        bell.xScale = bell.zScale = 1 - 0.05f * pulse;
        bell.yScale = 1 + 0.04f * pulse;
        for (int k = 0; k < 8; k++) {
            float sway = 0.12f * Mth.sin(age * 0.05f + k * 0.9f);
            tentacles[k][0].xRot += sway - 0.1f * pulse;
            tentacles[k][0].zRot += 0.1f * Mth.cos(age * 0.04f + k);
            tentacles[k][1].xRot += sway * 1.4f;
            tentacles[k][2].xRot += sway * 1.8f;
        }
        for (int k = 0; k < 4; k++) {
            arms[k][0].xRot += 0.1f * Mth.sin(age * 0.06f + k);
            arms[k][1].xRot += 0.2f * Mth.sin(age * 0.06f + k - 0.7f);
        }
    }
}
```

<a id="starhaven:ribbonjaw"></a>

### starhaven:ribbonjaw

Ribbonjaw — animator `Ribbonjaw` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ribbonjaw: a travelling wave down six segments to the tail vane; the jaw gapes while it warns.

Inputs: idleBeat 0.12, beat 0.5 rad/tick; turn rate 9 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.2 rad/tick = 31.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
head  pivot=[0, -5, -12] abs=[0, -5, -12]  boxes=7 (skull, snout, crest, fang, fang_2, teeth_up, teeth_up_2)
  frill_left  pivot=[3, -0.5, -1.5] abs=[3, -5.5, -13.5] rest-rot(deg)=[0, 35, 0]  boxes=1 (frill)
  frill_right  pivot=[-3, -0.5, -1.5] abs=[-3, -5.5, -13.5] rest-rot(deg)=[0, -35, 0]  boxes=1 (frill_2)
  jaw  pivot=[0, 1, -3] abs=[0, -4, -15]  boxes=4 (jaw_plate, chin, teeth_low, teeth_low_2)
seg_1  pivot=[0, -5, -12] abs=[0, -5, -12]  boxes=3 (trunk, dorsal_ribbon, ventral_ribbon)
  seg_2  pivot=[0, 0, 6] abs=[0, -5, -6]  boxes=3 (trunk_2, dorsal_ribbon_2, ventral_ribbon_2)
    seg_3  pivot=[0, 0, 6] abs=[0, -5, 0]  boxes=3 (trunk_3, dorsal_ribbon_3, ventral_ribbon_3)
      seg_4  pivot=[0, 0, 6] abs=[0, -5, 6]  boxes=3 (trunk_4, dorsal_ribbon_4, ventral_ribbon_4)
        seg_5  pivot=[0, 0, 6] abs=[0, -5, 12]  boxes=3 (trunk_5, dorsal_ribbon_5, ventral_ribbon_5)
          seg_6  pivot=[0, 0, 6] abs=[0, -5, 18]  boxes=3 (trunk_6, dorsal_ribbon_6, ventral_ribbon_6)
            tail_tip  pivot=[0, 0, 6] abs=[0, -5, 24]  boxes=1 (tail_vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -5, -12] | yRot | locomotion, turn |
| `frill_left` | [3, -5.5, -13.5] | yRot | display, idle |
| `frill_right` | [-3, -5.5, -13.5] | yRot | display, idle |
| `jaw` | [0, -4, -15] | xRot | display, idle |
| `seg_1` | [0, -5, -12] | yRot | locomotion, turn |
| `seg_2` | [0, -5, -6] | yRot | locomotion, turn |
| `seg_3` | [0, -5, 0] | yRot | locomotion, turn |
| `seg_4` | [0, -5, 6] | yRot | locomotion, turn |
| `seg_5` | [0, -5, 12] | yRot | locomotion, turn |
| `seg_6` | [0, -5, 18] | yRot | locomotion, turn |
| `tail_tip` | [0, -5, 24] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `frill_left`, `frill_right`, `head`, `jaw`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `swim` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `swim_fast` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `head`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `warn` | `frill_left`, `frill_right`, `jaw` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `frill_left`, `frill_right`, `jaw` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ribbonjaw implements CreatureModel.Animator {
    private final ModelPart head, jaw, frillL, frillR, tip;
    private final ModelPart[] segs = new ModelPart[6];

    public Ribbonjaw(ModelPart root) {
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        frillL = head.getChild("frill_left");
        frillR = head.getChild("frill_right");
        ModelPart p = root.getChild("seg_1");
        segs[0] = p;
        for (int k = 2; k <= 6; k++) {
            p = p.getChild("seg_" + k);
            segs[k - 1] = p;
        }
        tip = p.getChild("tail_tip");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.18f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        float gape = display(e, partial);
        head.yRot += 0.25f * a * Mth.sin(p + 0.6f) - b * 0.15f;
        jaw.xRot += gape * 0.45f + 0.04f * Mth.sin(age * 0.1f);
        frillL.yRot += 0.2f * Mth.sin(age * 0.2f) + gape * 0.4f;
        frillR.yRot -= 0.2f * Mth.sin(age * 0.2f) + gape * 0.4f;
        for (int k = 1; k <= 6; k++) {
            segs[k - 1].yRot += a * Mth.sin(p - k * 0.75f) * (k == 1 ? 0.7f : 1f) + b * 0.12f;
        }
        tip.yRot += 1.3f * a * Mth.sin(p - 7 * 0.75f);
    }
}
```

<a id="starhaven:veilwhale"></a>

### starhaven:veilwhale

Veilwhale — animator `Veilwhale` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Veilwhale: a slow vertical body wave into the fluke, wing-like veil fins, the feeding gape.

Inputs: idleBeat 0.04, beat 0.09 rad/tick; turn rate 1.6 deg/tick; display = gape; rest = unused.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
head  pivot=[0, -15, -18] abs=[0, -15, -18]  boxes=8 (cranium_front, forehead, cranium, brow, snout, snout_tip, throat, combs)
  jaw  pivot=[0, 4, -5] abs=[0, -11, -23]  boxes=2 (jaw_plate, chin)
body  pivot=[0, -15, -18] abs=[0, -15, -18]  boxes=6 (torso, hump, belly, ridge, ridge_2, ridge_3)
  fin_left  pivot=[12, 3, 4] abs=[12, -12, -14] rest-rot(deg)=[0, 8, 16]  boxes=3 (fin_root, fin_bone, veil)
    fin_left_tip  pivot=[22, 0, 0] abs=[34, -12, -14]  boxes=1 (veil_tip)
      tip_bone  pivot=[0, 0, 0] abs=[34, -12, -14] rest-rot(deg)=[0, -22, 0]  boxes=1
  fin_right  pivot=[-12, 3, 4] abs=[-12, -12, -14] rest-rot(deg)=[0, -8, -16]  boxes=3 (fin_root_2, fin_bone_2, veil_2)
    fin_right_tip  pivot=[-22, 0, 0] abs=[-34, -12, -14]  boxes=1 (veil_tip_2)
      tip_bone_2  pivot=[0, 0, 0] abs=[-34, -12, -14] rest-rot(deg)=[0, 22, 0]  boxes=1
  tail_1  pivot=[0, 0, 8] abs=[0, -15, -10]  boxes=1 (tail_1_skin)
    rear_fin_left  pivot=[9, 4, 6] abs=[9, -11, -4] rest-rot(deg)=[0, 0, 10]  boxes=1 (rear_veil)
    rear_fin_right  pivot=[-9, 4, 6] abs=[-9, -11, -4] rest-rot(deg)=[0, 0, -10]  boxes=1 (rear_veil_2)
    tail_2  pivot=[0, 0, 16] abs=[0, -15, 6]  boxes=2 (tail_2_skin, tail_keel)
      tail_3  pivot=[0, 0, 14] abs=[0, -15, 20]  boxes=1 (tail_3_skin)
        flukes  pivot=[0, 0, 10] abs=[0, -15, 30]  boxes=2 (fluke_root, fluke)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -15, -18] | xRot | locomotion |
| `jaw` | [0, -11, -23] | xRot | display |
| `body` | [0, -15, -18] | xRot | locomotion |
| `fin_left` | [12, -12, -14] | zRot | locomotion |
| `fin_left_tip` | [34, -12, -14] | zRot | locomotion |
| `fin_right` | [-12, -12, -14] | zRot | locomotion |
| `fin_right_tip` | [-34, -12, -14] | zRot | locomotion |
| `tail_1` | [0, -15, -10] | xRot, yRot | locomotion, turn |
| `rear_fin_left` | [9, -11, -4] | zRot | locomotion |
| `rear_fin_right` | [-9, -11, -4] | zRot | locomotion |
| `tail_2` | [0, -15, 6] | xRot, yRot | locomotion, turn |
| `tail_3` | [0, -15, 20] | xRot | locomotion |
| `flukes` | [0, -15, 30] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 157 ticks (2*pi/idleBeat) |
| `swim` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 48 ticks at amount 1 (2*pi/(0.04+0.09)) |
| `swim_fast` | `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 42 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail_1`, `tail_2` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `gape` | `jaw` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Veilwhale implements CreatureModel.Animator {
    private final ModelPart head, jaw, body, finL, finR, tipL, tipR, rearL, rearR, t1, t2, t3, flukes;

    public Veilwhale(ModelPart root) {
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        body = root.getChild("body");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
        tipL = finL.getChild("fin_left_tip");
        tipR = finR.getChild("fin_right_tip");
        t1 = body.getChild("tail_1");
        rearL = t1.getChild("rear_fin_left");
        rearR = t1.getChild("rear_fin_right");
        t2 = t1.getChild("tail_2");
        t3 = t2.getChild("tail_3");
        flukes = t3.getChild("flukes");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.06f + 0.05f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        head.xRot += 0.3f * a * Mth.sin(p + 0.8f);
        body.xRot += 0.25f * a * Mth.sin(p);
        jaw.xRot += 0.38f * display(e, partial);
        t1.xRot += a * Mth.sin(p - 0.9f);
        t2.xRot += 1.4f * a * Mth.sin(p - 1.8f);
        t3.xRot += 1.8f * a * Mth.sin(p - 2.7f);
        flukes.xRot += 2.4f * a * Mth.sin(p - 3.6f);
        t1.yRot += b * 0.12f;
        t2.yRot += b * 0.12f;
        float flap = 0.22f * Mth.sin(p * 0.5f);
        finL.zRot += flap;
        finR.zRot -= flap;
        tipL.zRot += 0.6f * Mth.sin(p * 0.5f - 0.8f);
        tipR.zRot -= 0.6f * Mth.sin(p * 0.5f - 0.8f);
        rearL.zRot += 0.3f * Mth.sin(p * 0.5f - 1.2f);
        rearR.zRot -= 0.3f * Mth.sin(p * 0.5f - 1.2f);
    }
}
```

## Wildlife: Halcyon system (Viridia, Neridia, Aetheris, Vulkar) — 12 species

<a id="starhaven:mossback"></a>

### starhaven:mossback

Mossback — animator `Mossback` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Mossback: a tripod gait over three leg pairs (shins lift on the swing), body sway, grazing drops the neck.

Inputs: idleBeat 0.03, beat 0.5 rad/tick; turn rate 10 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90, 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -14, 0] abs=[0, -14, 0]  boxes=7 (torso, belly, moss, plate, plate_2, plate_3, rump)
  neck  pivot=[0, -2, -9] abs=[0, -16, -9] rest-rot(deg)=[-22, 0, 0]  boxes=1 (neck_skin)
    head  pivot=[0, 0, -8] abs=[0, -16, -17] rest-rot(deg)=[38, 0, 0]  boxes=2 (skull, muzzle)
      frill_left  pivot=[3.5, -2, -2] abs=[3.5, -18, -19] rest-rot(deg)=[-10, -35, 0]  boxes=1 (frill)
      frill_right  pivot=[-3.5, -2, -2] abs=[-3.5, -18, -19] rest-rot(deg)=[-10, 35, 0]  boxes=1 (frill_2)
  tail  pivot=[0, -2, 13] abs=[0, -16, 13] rest-rot(deg)=[-35, 0, 0]  boxes=1 (tail_skin)
    tail_tip  pivot=[0, 0, 7] abs=[0, -16, 20]  boxes=1 (tuft)
  leg_l0  pivot=[4.5, 5, -7] abs=[4.5, -9, -7]  boxes=1 (thigh)
    shin_l0  pivot=[0, 5, 0] abs=[4.5, -4, -7]  boxes=2 (shin, pad)
  leg_r0  pivot=[-4.5, 5, -7] abs=[-4.5, -9, -7]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 5, 0] abs=[-4.5, -4, -7]  boxes=2 (shin_2, pad_2)
  leg_l1  pivot=[4.5, 5, 0] abs=[4.5, -9, 0]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 5, 0] abs=[4.5, -4, 0]  boxes=2 (shin_3, pad_3)
  leg_r1  pivot=[-4.5, 5, 0] abs=[-4.5, -9, 0]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 5, 0] abs=[-4.5, -4, 0]  boxes=2 (shin_4, pad_4)
  leg_l2  pivot=[4.5, 5, 7] abs=[4.5, -9, 7]  boxes=1 (thigh_5)
    shin_l2  pivot=[0, 5, 0] abs=[4.5, -4, 7]  boxes=2 (shin_5, pad_5)
  leg_r2  pivot=[-4.5, 5, 7] abs=[-4.5, -9, 7]  boxes=1 (thigh_6)
    shin_r2  pivot=[0, 5, 0] abs=[-4.5, -4, 7]  boxes=2 (shin_6, pad_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -14, 0] | zRot | locomotion |
| `neck` | [0, -16, -9] | xRot | display, idle |
| `head` | [0, -16, -17] | xRot | display, locomotion |
| `frill_left` | [3.5, -18, -19] | yRot | idle |
| `frill_right` | [-3.5, -18, -19] | yRot | idle |
| `tail` | [0, -16, 13] | yRot | idle |
| `tail_tip` | [0, -16, 20] | yRot | idle |
| `leg_l0` | [4.5, -9, -7] | xRot | locomotion |
| `shin_l0` | [4.5, -4, -7] | xRot | locomotion |
| `leg_r0` | [-4.5, -9, -7] | xRot | locomotion |
| `shin_r0` | [-4.5, -4, -7] | xRot | locomotion |
| `leg_l1` | [4.5, -9, 0] | xRot | locomotion |
| `shin_l1` | [4.5, -4, 0] | xRot | locomotion |
| `leg_r1` | [-4.5, -9, 0] | xRot | locomotion |
| `shin_r1` | [-4.5, -4, 0] | xRot | locomotion |
| `leg_l2` | [4.5, -9, 7] | xRot | locomotion |
| `shin_l2` | [4.5, -4, 7] | xRot | locomotion |
| `leg_r2` | [-4.5, -9, 7] | xRot | locomotion |
| `shin_r2` | [-4.5, -4, 7] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `frill_left`, `frill_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `neck`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Mossback implements CreatureModel.Animator {
    private final ModelPart body, neck, head, frillL, frillR, tail, tailTip;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3], shinL = new ModelPart[3], shinR = new ModelPart[3];

    public Mossback(ModelPart root) {
        body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        frillL = head.getChild("frill_left");
        frillR = head.getChild("frill_right");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.05f * Mth.sin(age * 0.05f) + 0.85f * graze;
        head.xRot += 0.3f * graze + 0.08f * a * Mth.sin(p * 2);
        tail.yRot += 0.25f * Mth.sin(age * 0.07f);
        tailTip.yRot += 0.35f * Mth.sin(age * 0.07f - 0.8f);
        frillL.yRot += 0.15f * Mth.sin(age * 0.09f);
        frillR.yRot -= 0.15f * Mth.sin(age * 0.09f);
        body.zRot += 0.03f * a * Mth.sin(p);
        for (int i = 0; i < 3; i++) {
            float offL = (i % 2 == 0) ? 0 : Mth.PI, offR = (i % 2 == 0) ? Mth.PI : 0;     // tripod gait
            legL[i].xRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.5f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

<a id="starhaven:spore_crawler"></a>

### starhaven:spore_crawler

Spore Crawler — animator `SporeCrawler` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Spore Crawler: a leg wave down four pairs; curling up tucks the legs under, folds the eyes back, lowers the face.

Inputs: idleBeat 0.05, beat 0.7 rad/tick; turn rate 8 deg/tick; display = feed; rest = curl.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=9 (skirt, shell, dome, crown, puff, puff_2, puff_3, puff_4, puff_5)
  head  pivot=[0, 1, -7] abs=[0, -3, -7]  boxes=1 (face)
    eye_left  pivot=[2, -1, -1] abs=[2, -4, -8] rest-rot(deg)=[-18, 0, 14]  boxes=2 (stalk, eye)
    eye_right  pivot=[-2, -1, -1] abs=[-2, -4, -8] rest-rot(deg)=[-18, 0, -14]  boxes=2 (stalk_2, eye_2)
  leg_l0  pivot=[5.5, 2.5, -4.5] abs=[5.5, -1.5, -4.5] rest-rot(deg)=[0, -20, 28]  boxes=1 (leg)
  leg_r0  pivot=[-5.5, 2.5, -4.5] abs=[-5.5, -1.5, -4.5] rest-rot(deg)=[0, 20, -28]  boxes=1 (leg_2)
  leg_l1  pivot=[5.5, 2.5, -1.5] abs=[5.5, -1.5, -1.5] rest-rot(deg)=[0, -8, 28]  boxes=1 (leg_3)
  leg_r1  pivot=[-5.5, 2.5, -1.5] abs=[-5.5, -1.5, -1.5] rest-rot(deg)=[0, 8, -28]  boxes=1 (leg_4)
  leg_l2  pivot=[5.5, 2.5, 1.5] abs=[5.5, -1.5, 1.5] rest-rot(deg)=[0, 4, 28]  boxes=1 (leg_5)
  leg_r2  pivot=[-5.5, 2.5, 1.5] abs=[-5.5, -1.5, 1.5] rest-rot(deg)=[0, -4, -28]  boxes=1 (leg_6)
  leg_l3  pivot=[5.5, 2.5, 4.5] abs=[5.5, -1.5, 4.5] rest-rot(deg)=[0, 16, 28]  boxes=1 (leg_7)
  leg_r3  pivot=[-5.5, 2.5, 4.5] abs=[-5.5, -1.5, 4.5] rest-rot(deg)=[0, -16, -28]  boxes=1 (leg_8)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -3, -7] | xRot | rest |
| `eye_left` | [2, -4, -8] | xRot | idle, rest |
| `eye_right` | [-2, -4, -8] | xRot | idle, rest |
| `leg_l0` | [5.5, -1.5, -4.5] | yRot, zRot | locomotion, rest |
| `leg_r0` | [-5.5, -1.5, -4.5] | yRot, zRot | locomotion, rest |
| `leg_l1` | [5.5, -1.5, -1.5] | yRot, zRot | locomotion, rest |
| `leg_r1` | [-5.5, -1.5, -1.5] | yRot, zRot | locomotion, rest |
| `leg_l2` | [5.5, -1.5, 1.5] | yRot, zRot | locomotion, rest |
| `leg_r2` | [-5.5, -1.5, 1.5] | yRot, zRot | locomotion, rest |
| `leg_l3` | [5.5, -1.5, 4.5] | yRot, zRot | locomotion, rest |
| `leg_r3` | [-5.5, -1.5, 4.5] | yRot, zRot | locomotion, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `eye_left`, `eye_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.05+0.70)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | `eye_left`, `eye_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SporeCrawler implements CreatureModel.Animator {
    private final ModelPart head, eyeL, eyeR;
    private final ModelPart[] legL = new ModelPart[4], legR = new ModelPart[4];

    public SporeCrawler(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        eyeL = head.getChild("eye_left");
        eyeR = head.getChild("eye_right");
        for (int i = 0; i < 4; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), rest = rest(e, partial);
        head.xRot += 0.5f * rest;
        eyeL.xRot += 0.1f * Mth.sin(age * 0.1f) - 1.4f * rest;
        eyeR.xRot += 0.1f * Mth.sin(age * 0.1f + 1.1f) - 1.4f * rest;
        for (int i = 0; i < 4; i++) {
            legL[i].yRot += 0.4f * a * Mth.sin(p + i * 1.2f);
            legL[i].zRot += 0.9f * rest;
            legR[i].yRot += 0.4f * a * Mth.sin(p + i * 1.2f + Mth.PI);
            legR[i].zRot -= 0.9f * rest;
        }
    }
}
```

<a id="starhaven:parasol_glider"></a>

### starhaven:parasol_glider

Parasol Glider — animator `ParasolGlider` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Parasol Glider: the membrane flexes as it glides; perched (hanging) it folds its wings around itself.

Inputs: idleBeat 0.08, beat 0.25 rad/tick; turn rate 9 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=5 (torso, head, snout, ear, ear_2)
  wing_left  pivot=[1.5, 0, 0] abs=[1.5, -3, 0]  boxes=2 (membrane, arm)
    wing_left_tip  pivot=[8, 0, 0] abs=[9.5, -3, 0]  boxes=1 (membrane_tip)
  wing_right  pivot=[-1.5, 0, 0] abs=[-1.5, -3, 0]  boxes=2 (membrane_2, arm_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-9.5, -3, 0]  boxes=1 (membrane_tip_2)
  tail  pivot=[0, 0, 4] abs=[0, -3, 4]  boxes=1 (tail_fur)
    tail_tip  pivot=[0, 0, 6] abs=[0, -3, 10]  boxes=1 (tuft)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1.5, -3, 0] | zRot | locomotion, rest |
| `wing_left_tip` | [9.5, -3, 0] | zRot | locomotion, rest |
| `wing_right` | [-1.5, -3, 0] | zRot | locomotion, rest |
| `wing_right_tip` | [-9.5, -3, 0] | zRot | locomotion, rest |
| `tail` | [0, -3, 4] | xRot, yRot | idle, rest |
| `tail_tip` | [0, -3, 10] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `tail_tip`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 19 ticks at amount 1 (2*pi/(0.08+0.25)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 17 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `tail`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class ParasolGlider implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail, tailTip;

    public ParasolGlider(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial);
        float flex = 0.12f * Mth.sin(p), tip = 0.2f * Mth.sin(p - 0.6f);
        wingL.zRot += flex - 1.3f * rest;
        wingR.zRot += -flex + 1.3f * rest;
        tipL.zRot += tip - 1.0f * rest;
        tipR.zRot += -tip + 1.0f * rest;
        tail.xRot += 0.4f * rest;
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
        tailTip.yRot += 0.25f * Mth.sin(age * 0.08f - 0.7f);
    }
}
```

<a id="starhaven:glowmoth"></a>

### starhaven:glowmoth

Glowmoth — animator `Glowmoth` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Glowmoth: fast flapping, hindwings lagging; at rest the wings sweep back flat over the abdomen.

Inputs: idleBeat 0.5, beat 1.1 rad/tick; turn rate 16 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.15 rad/tick = 42.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (thorax, collar, head)
  abdomen  pivot=[0, 0, 1.5] abs=[0, -3, 1.5] rest-rot(deg)=[12, 0, 0]  boxes=1 (abdomen_body)
  antenna_left  pivot=[0.5, -1, -3.5] abs=[0.5, -4, -3.5] rest-rot(deg)=[-35, -25, 0]  boxes=1 (antenna)
  forewing_left  pivot=[1, -0.5, -1] abs=[1, -3.5, -1]  boxes=1 (forewing)
  hindwing_left  pivot=[1, -0.3, 0.5] abs=[1, -3.3, 0.5]  boxes=1 (hindwing)
  antenna_right  pivot=[-0.5, -1, -3.5] abs=[-0.5, -4, -3.5] rest-rot(deg)=[-35, 25, 0]  boxes=1 (antenna_2)
  forewing_right  pivot=[-1, -0.5, -1] abs=[-1, -3.5, -1]  boxes=1 (forewing_2)
  hindwing_right  pivot=[-1, -0.3, 0.5] abs=[-1, -3.3, 0.5]  boxes=1 (hindwing_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -3, 1.5] | xRot | idle |
| `antenna_left` | [0.5, -4, -3.5] | yRot | idle |
| `forewing_left` | [1, -3.5, -1] | yRot, zRot | locomotion, rest |
| `hindwing_left` | [1, -3.3, 0.5] | yRot, zRot | locomotion, rest |
| `antenna_right` | [-0.5, -4, -3.5] | yRot | idle |
| `forewing_right` | [-1, -3.5, -1] | yRot, zRot | locomotion, rest |
| `hindwing_right` | [-1, -3.3, 0.5] | yRot, zRot | locomotion, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `antenna_left`, `antenna_right`, `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | always (no movement); swimPhase advances at idleBeat 0.50 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 13 ticks) |
| `fly` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 4 ticks at amount 1 (2*pi/(0.50+1.10)) |
| `fly_fast` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Glowmoth implements CreatureModel.Animator {
    private final ModelPart foreL, foreR, hindL, hindR, antL, antR, abdomen;

    public Glowmoth(ModelPart root) {
        ModelPart body = root.getChild("body");
        foreL = body.getChild("forewing_left");
        foreR = body.getChild("forewing_right");
        hindL = body.getChild("hindwing_left");
        hindR = body.getChild("hindwing_right");
        antL = body.getChild("antenna_left");
        antR = body.getChild("antenna_right");
        abdomen = body.getChild("abdomen");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial), f = 1 - rest;
        float fore = f * (-0.25f - 0.8f * Mth.sin(p)) + 0.25f * rest;
        float hind = f * (-0.2f - 0.7f * Mth.sin(p - 0.5f)) + 0.2f * rest;
        foreL.zRot += fore;
        foreR.zRot -= fore;
        hindL.zRot += hind;
        hindR.zRot -= hind;
        foreL.yRot -= 1.0f * rest;
        foreR.yRot += 1.0f * rest;
        hindL.yRot -= 0.8f * rest;
        hindR.yRot += 0.8f * rest;
        antL.yRot += 0.1f * Mth.sin(age * 0.15f);
        antR.yRot -= 0.1f * Mth.sin(age * 0.15f);
        abdomen.xRot += 0.08f * Mth.sin(age * 0.1f);
    }
}
```

<a id="starhaven:reefdart"></a>

### starhaven:reefdart

Reefdart — animator `Reefdart` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`) — reuses the Frostglint animator. Reefdart: the Frostglint's quick tail beat on a tall, flat body.

Inputs: idleBeat 0.25, beat 0.95 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.35 rad/tick = 18.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=5 (torso, head, snout, dorsal, anal_fin)
  fin_left  pivot=[1, 1, -1.5] abs=[1, -4, -1.5] rest-rot(deg)=[0, -30, 20]  boxes=1 (pectoral)
  fin_right  pivot=[-1, 1, -1.5] abs=[-1, -4, -1.5] rest-rot(deg)=[0, 30, -20]  boxes=1 (pectoral_2)
  tail  pivot=[0, 0, 3] abs=[0, -5, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -5, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -5, 0] | yRot | locomotion |
| `fin_left` | [1, -4, -1.5] | zRot | idle |
| `fin_right` | [-1, -4, -1.5] | zRot | idle |
| `tail` | [0, -5, 3] | yRot | locomotion, turn |
| `tail_fin` | [0, -5, 5] | yRot | locomotion, turn |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_left`, `fin_right`, `tail`, `tail_fin` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail`, `tail_fin` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Frostglint implements CreatureModel.Animator {
    private final ModelPart body, tail, tailFin, finL, finR;

    public Frostglint(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        tailFin = tail.getChild("tail_fin");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        body.yRot += -0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f) + b * 0.35f;
        tailFin.yRot += 0.6f * a * Mth.sin(p - 1.8f) + b * 0.2f;
        finL.zRot += 0.3f * Mth.sin(age * 0.35f);
        finR.zRot -= 0.3f * Mth.sin(age * 0.35f);
    }
}
```

<a id="starhaven:lantern_slug"></a>

### starhaven:lantern_slug

Lantern Slug — animator `LanternSlug` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Lantern Slug: a slow side-to-side body wave, swaying cerata, twitching rhinophores; grazing lowers the head.

Inputs: idleBeat 0.05, beat 0.3 rad/tick; turn rate 4 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105, 0.1 rad/tick = 63, 0.13 rad/tick = 48.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
front  pivot=[0, -2, 0] abs=[0, -2, 0]  boxes=3 (foot_front, mantle_front, head)
  rhino_left  pivot=[1, -2, -5] abs=[1, -4, -5] rest-rot(deg)=[15, 0, 12]  boxes=1 (rhinophore)
  oral_left  pivot=[1.5, 0.3, -8] abs=[1.5, -1.7, -8] rest-rot(deg)=[0, -30, 0]  boxes=1 (oral)
  rhino_right  pivot=[-1, -2, -5] abs=[-1, -4, -5] rest-rot(deg)=[15, 0, -12]  boxes=1 (rhinophore_2)
  oral_right  pivot=[-1.5, 0.3, -8] abs=[-1.5, -1.7, -8] rest-rot(deg)=[0, 30, 0]  boxes=1 (oral_2)
  rear  pivot=[0, 0, 0] abs=[0, -2, 0]  boxes=2 (foot_rear, mantle_rear)
    tail  pivot=[0, 1, 6] abs=[0, -1, 6]  boxes=1 (tail_foot)
    cerata_4  pivot=[1.8, -2, 1.5] abs=[1.8, -4, 1.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_4)
    cerata_5  pivot=[-1.8, -2, 1.5] abs=[-1.8, -4, 1.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_5)
    cerata_6  pivot=[1.8, -2, 3.5] abs=[1.8, -4, 3.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_6)
    cerata_7  pivot=[-1.8, -2, 3.5] abs=[-1.8, -4, 3.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_7)
  cerata_0  pivot=[1.8, -2, -3.5] abs=[1.8, -4, -3.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_0)
  cerata_1  pivot=[-1.8, -2, -3.5] abs=[-1.8, -4, -3.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_1)
  cerata_2  pivot=[1.8, -2, -1.5] abs=[1.8, -4, -1.5] rest-rot(deg)=[0, 0, 28]  boxes=1 (cerata_tip_2)
  cerata_3  pivot=[-1.8, -2, -1.5] abs=[-1.8, -4, -1.5] rest-rot(deg)=[0, 0, -28]  boxes=1 (cerata_tip_3)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -2, 0] | xRot | display |
| `rhino_left` | [1, -4, -5] | xRot | idle |
| `oral_left` | [1.5, -1.7, -8] | yRot | idle |
| `rhino_right` | [-1, -4, -5] | xRot | idle |
| `oral_right` | [-1.5, -1.7, -8] | yRot | idle |
| `rear` | [0, -2, 0] | yRot | locomotion, turn |
| `tail` | [0, -1, 6] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `oral_left`, `oral_right`, `rear`, `rhino_left`, `rhino_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `rear`, `tail` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 18 ticks at amount 1 (2*pi/(0.05+0.30)) |
| `walk_fast` | `rear`, `tail` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 15 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `rear` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class LanternSlug implements CreatureModel.Animator {
    private final ModelPart rear, tail, head, rhL, rhR, oralL, oralR;
    private final ModelPart[] cerata = new ModelPart[8];

    public LanternSlug(ModelPart root) {
        ModelPart front = root.getChild("front");
        rear = front.getChild("rear");
        tail = rear.getChild("tail");
        head = front.getChild("head");
        rhL = front.getChild("rhino_left");
        rhR = front.getChild("rhino_right");
        oralL = front.getChild("oral_left");
        oralR = front.getChild("oral_right");
        for (int k = 0; k < 8; k++) cerata[k] = (k < 4 ? front : rear).getChild("cerata_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.3f + Math.min(1, amount(e, partial)), b = bend(e, partial);
        rear.yRot += 0.15f * a * Mth.sin(p) + b * 0.2f;
        tail.yRot += 0.25f * a * Mth.sin(p - 0.8f);
        head.xRot += 0.3f * display(e, partial);
        rhL.xRot += 0.1f * Mth.sin(age * 0.13f);
        rhR.xRot += 0.1f * Mth.sin(age * 0.13f + 0.9f);
        oralL.yRot += 0.2f * Mth.sin(age * 0.1f);
        oralR.yRot -= 0.2f * Mth.sin(age * 0.1f + 0.5f);
        for (int k = 0; k < 8; k++) cerata[k].zRot += 0.15f * Mth.sin(age * 0.06f + k);
    }
}
```

<a id="starhaven:deepwing"></a>

### starhaven:deepwing

Deepwing — animator `Deepwing` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Deepwing: slow wingbeats with the tips following, a gentle body rock, the whip tail trailing.

Inputs: idleBeat 0.05, beat 0.12 rad/tick; turn rate 2.5 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -6, 0] abs=[0, -6, 0]  boxes=4 (disc, spine, belly, head)
  horn_left  pivot=[5, 0, -14] abs=[5, -6, -14] rest-rot(deg)=[0, -12, 0]  boxes=1 (horn)
  wing_left  pivot=[7, 0, 0] abs=[7, -6, 0]  boxes=2 (wing_root, wing)
    wing_left_tip  pivot=[19, 0, 0] abs=[26, -6, 0]  boxes=1 (wing_tip)
  horn_right  pivot=[-5, 0, -14] abs=[-5, -6, -14] rest-rot(deg)=[0, 12, 0]  boxes=1 (horn_2)
  wing_right  pivot=[-7, 0, 0] abs=[-7, -6, 0]  boxes=2 (wing_root_2, wing_2)
    wing_right_tip  pivot=[-19, 0, 0] abs=[-26, -6, 0]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 12] abs=[0, -6, 12]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 12] abs=[0, -6, 24]  boxes=1 (whip)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -6, 0] | xRot | locomotion |
| `horn_left` | [5, -6, -14] | yRot | idle |
| `wing_left` | [7, -6, 0] | zRot | locomotion |
| `wing_left_tip` | [26, -6, 0] | zRot | locomotion |
| `horn_right` | [-5, -6, -14] | yRot | idle |
| `wing_right` | [-7, -6, 0] | zRot | locomotion |
| `wing_right_tip` | [-26, -6, 0] | zRot | locomotion |
| `tail_1` | [0, -6, 12] | yRot | locomotion, turn |
| `tail_2` | [0, -6, 24] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `horn_left`, `horn_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `swim` | `body`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `swim_fast` | `body`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail_1` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Deepwing implements CreatureModel.Animator {
    private final ModelPart body, wingL, wingR, tipL, tipR, t1, t2, hornL, hornR;

    public Deepwing(ModelPart root) {
        body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        t1 = body.getChild("tail_1");
        t2 = t1.getChild("tail_2");
        hornL = body.getChild("horn_left");
        hornR = body.getChild("horn_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.18f + 0.12f * Math.min(1, amount(e, partial)), b = bend(e, partial);
        float w = a * Mth.sin(p), tip = 1.4f * a * Mth.sin(p - 0.7f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        body.xRot += 0.03f * Mth.sin(p);
        t1.yRot += 0.15f * Mth.sin(p * 0.5f - 1.0f) + b * 0.2f;
        t2.yRot += 0.3f * Mth.sin(p * 0.5f - 1.8f);
        hornL.yRot += 0.1f * Mth.sin(age * 0.05f);
        hornR.yRot -= 0.1f * Mth.sin(age * 0.05f);
    }
}
```

<a id="starhaven:seep_crab"></a>

### starhaven:seep_crab

Seep Crab — animator `SeepCrab` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Seep Crab: a scuttling leg wave (lift on the swing), twitching eyes; feeding, its claws pick at the seep.

Inputs: idleBeat 0.06, beat 1 rad/tick; turn rate 14 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63, 0.12 rad/tick = 52, 0.3 rad/tick = 21, 0.4 rad/tick = 16.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (carapace, dome, under)
  eye_left  pivot=[1.5, -1, -2.5] abs=[1.5, -4, -2.5]  boxes=2 (stalk, eye)
  eye_right  pivot=[-1.5, -1, -2.5] abs=[-1.5, -4, -2.5]  boxes=2 (stalk_2, eye_2)
  claw_left  pivot=[3.5, 0.2, -3] abs=[3.5, -2.8, -3] rest-rot(deg)=[0, 30, 0]  boxes=1 (arm)
    pincer_left  pivot=[0, 0, -3] abs=[3.5, -2.8, -6]  boxes=1 (palm)
  claw_right  pivot=[-3.5, -0.2, -3] abs=[-3.5, -3.2, -3] rest-rot(deg)=[0, -30, 0]  boxes=1 (arm_2)
    pincer_right  pivot=[0, 0, -3] abs=[-3.5, -3.2, -6]  boxes=1 (palm_2)
  leg_l0  pivot=[4, 0, -1.5] abs=[4, -3, -1.5] rest-rot(deg)=[0, -21, 28]  boxes=1 (leg_upper)
    foot_l0  pivot=[3, 0, 0] abs=[7, -3, -1.5] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower)
  leg_r0  pivot=[-4, 0, -1.5] abs=[-4, -3, -1.5] rest-rot(deg)=[0, 21, -28]  boxes=1 (leg_upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-7, -3, -1.5] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_2)
  leg_l1  pivot=[4, 0, 0] abs=[4, -3, 0] rest-rot(deg)=[0, 0, 28]  boxes=1 (leg_upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[7, -3, 0] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_3)
  leg_r1  pivot=[-4, 0, 0] abs=[-4, -3, 0] rest-rot(deg)=[0, 0, -28]  boxes=1 (leg_upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-7, -3, 0] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_4)
  leg_l2  pivot=[4, 0, 1.5] abs=[4, -3, 1.5] rest-rot(deg)=[0, 21, 28]  boxes=1 (leg_upper_5)
    foot_l2  pivot=[3, 0, 0] abs=[7, -3, 1.5] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_5)
  leg_r2  pivot=[-4, 0, 1.5] abs=[-4, -3, 1.5] rest-rot(deg)=[0, -21, -28]  boxes=1 (leg_upper_6)
    foot_r2  pivot=[-3, 0, 0] abs=[-7, -3, 1.5] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_6)
  leg_l3  pivot=[4, 0, 3] abs=[4, -3, 3] rest-rot(deg)=[0, 42, 28]  boxes=1 (leg_upper_7)
    foot_l3  pivot=[3, 0, 0] abs=[7, -3, 3] rest-rot(deg)=[0, 0, 50]  boxes=1 (leg_lower_7)
  leg_r3  pivot=[-4, 0, 3] abs=[-4, -3, 3] rest-rot(deg)=[0, -42, -28]  boxes=1 (leg_upper_8)
    foot_r3  pivot=[-3, 0, 0] abs=[-7, -3, 3] rest-rot(deg)=[0, 0, -50]  boxes=1 (leg_lower_8)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `eye_left` | [1.5, -4, -2.5] | xRot | idle |
| `eye_right` | [-1.5, -4, -2.5] | xRot | idle |
| `claw_left` | [3.5, -2.8, -3] | xRot | display, idle |
| `pincer_left` | [3.5, -2.8, -6] | xRot | idle |
| `claw_right` | [-3.5, -3.2, -3] | xRot | display, idle |
| `leg_l0` | [4, -3, -1.5] | yRot, zRot | locomotion |
| `leg_r0` | [-4, -3, -1.5] | yRot, zRot | locomotion |
| `leg_l1` | [4, -3, 0] | yRot, zRot | locomotion |
| `leg_r1` | [-4, -3, 0] | yRot, zRot | locomotion |
| `leg_l2` | [4, -3, 1.5] | yRot, zRot | locomotion |
| `leg_r2` | [-4, -3, 1.5] | yRot, zRot | locomotion |
| `leg_l3` | [4, -3, 3] | yRot, zRot | locomotion |
| `leg_r3` | [-4, -3, 3] | yRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `claw_left`, `claw_right`, `eye_left`, `eye_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `pincer_left` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `claw_left`, `claw_right` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `claw_left`, `claw_right` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SeepCrab implements CreatureModel.Animator {
    private final ModelPart clawL, clawR, pincerL, eyeL, eyeR;
    private final ModelPart[] legL = new ModelPart[4], legR = new ModelPart[4];

    public SeepCrab(ModelPart root) {
        ModelPart body = root.getChild("body");
        clawL = body.getChild("claw_left");
        clawR = body.getChild("claw_right");
        pincerL = clawL.getChild("pincer_left");
        eyeL = body.getChild("eye_left");
        eyeR = body.getChild("eye_right");
        for (int i = 0; i < 4; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), pick = display(e, partial);
        clawL.xRot += -0.5f * pick * (0.6f + 0.4f * Mth.sin(age * 0.4f)) + 0.08f * Mth.sin(age * 0.1f);
        clawR.xRot += -0.5f * pick * (0.6f + 0.4f * Mth.sin(age * 0.4f + 2.0f)) + 0.08f * Mth.sin(age * 0.1f + 1);
        pincerL.xRot += 0.15f * Math.max(0, Mth.sin(age * 0.3f));
        eyeL.xRot += 0.1f * Mth.sin(age * 0.12f);
        eyeR.xRot += 0.1f * Mth.sin(age * 0.12f + 0.7f);
        for (int i = 0; i < 4; i++) {
            float qL = p + i * Mth.HALF_PI, qR = qL + Mth.PI;
            legL[i].yRot += 0.35f * a * Mth.sin(qL);
            legL[i].zRot += 0.25f * a * Math.max(0, Mth.cos(qL));
            legR[i].yRot += 0.35f * a * Mth.sin(qR);
            legR[i].zRot -= 0.25f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

<a id="starhaven:cloudbell"></a>

### starhaven:cloudbell

Cloudbell — animator `Cloudbell` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Cloudbell: the float pulses (rudder fins flare, the bladder squeezes), tendrils and ribbons trail.

Inputs: idleBeat 0.05, beat 0.12 rad/tick; turn rate 3 deg/tick; display = unused; rest = unused.
Age-driven sways (period in ticks): 0.04 rad/tick = 157, 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -22, 0] abs=[0, -22, 0]  boxes=7 (bladder, dome, cap, crest, belt, heart, mouth)
  fin_front  pivot=[0, 5, -8] abs=[0, -17, -8]  boxes=1 (fin)
  fin_back  pivot=[0, 5, 8] abs=[0, -17, 8]  boxes=1 (fin_2)
  fin_left  pivot=[8, 5, 0] abs=[8, -17, 0]  boxes=1 (fin_3)
  fin_right  pivot=[-8, 5, 0] abs=[-8, -17, 0]  boxes=1 (fin_4)
  tendril_0  pivot=[5, 7, 0] abs=[5, -15, 0]  boxes=1 (strand)
    tendril_0_2  pivot=[0, 6, 0] abs=[5, -9, 0]  boxes=1 (strand_2)
  tendril_1  pivot=[-5, 7, 0] abs=[-5, -15, 0]  boxes=1 (strand_3)
    tendril_1_2  pivot=[0, 6, 0] abs=[-5, -9, 0]  boxes=1 (strand_4)
  tendril_2  pivot=[2.5, 7, 4.5] abs=[2.5, -15, 4.5]  boxes=1 (strand_5)
    tendril_2_2  pivot=[0, 6, 0] abs=[2.5, -9, 4.5]  boxes=1 (strand_6)
  tendril_3  pivot=[-2.5, 7, 4.5] abs=[-2.5, -15, 4.5]  boxes=1 (strand_7)
    tendril_3_2  pivot=[0, 6, 0] abs=[-2.5, -9, 4.5]  boxes=1 (strand_8)
  tendril_4  pivot=[2.5, 7, -4.5] abs=[2.5, -15, -4.5]  boxes=1 (strand_9)
    tendril_4_2  pivot=[0, 6, 0] abs=[2.5, -9, -4.5]  boxes=1 (strand_10)
  tendril_5  pivot=[-2.5, 7, -4.5] abs=[-2.5, -15, -4.5]  boxes=1 (strand_11)
    tendril_5_2  pivot=[0, 6, 0] abs=[-2.5, -9, -4.5]  boxes=1 (strand_12)
  ribbon_left  pivot=[1.5, 8, 0] abs=[1.5, -14, 0]  boxes=1 (ribbon)
  ribbon_right  pivot=[-1.5, 8, 0] abs=[-1.5, -14, 0]  boxes=1 (ribbon_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -22, 0] | xScale, yScale | locomotion |
| `fin_front` | [0, -17, -8] | xRot | locomotion |
| `fin_back` | [0, -17, 8] | xRot | locomotion |
| `fin_left` | [8, -17, 0] | zRot | locomotion |
| `fin_right` | [-8, -17, 0] | zRot | locomotion |
| `tendril_0` | [5, -15, 0] | xRot, zRot | idle, locomotion |
| `tendril_0_2` | [5, -9, 0] | xRot, zRot | idle, locomotion |
| `tendril_1` | [-5, -15, 0] | xRot, zRot | idle, locomotion |
| `tendril_1_2` | [-5, -9, 0] | xRot, zRot | idle, locomotion |
| `tendril_2` | [2.5, -15, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_2_2` | [2.5, -9, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_3` | [-2.5, -15, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_3_2` | [-2.5, -9, 4.5] | xRot, zRot | idle, locomotion |
| `tendril_4` | [2.5, -15, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_4_2` | [2.5, -9, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_5` | [-2.5, -15, -4.5] | xRot, zRot | idle, locomotion |
| `tendril_5_2` | [-2.5, -9, -4.5] | xRot, zRot | idle, locomotion |
| `ribbon_left` | [1.5, -14, 0] | xRot, zRot | idle |
| `ribbon_right` | [-1.5, -14, 0] | xRot, zRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `ribbon_left`, `ribbon_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `fly` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `fly_fast` | `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Cloudbell implements CreatureModel.Animator {
    private final ModelPart body, front, back, left, right, ribL, ribR;
    private final ModelPart[][] tendrils = new ModelPart[6][2];

    public Cloudbell(ModelPart root) {
        body = root.getChild("body");
        front = body.getChild("fin_front");
        back = body.getChild("fin_back");
        left = body.getChild("fin_left");
        right = body.getChild("fin_right");
        ribL = body.getChild("ribbon_left");
        ribR = body.getChild("ribbon_right");
        for (int k = 0; k < 6; k++) {
            tendrils[k][0] = body.getChild("tendril_" + k);
            tendrils[k][1] = tendrils[k][0].getChild("tendril_" + k + "_2");
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        float flare = 0.2f + 0.35f * pulse;
        front.xRot += flare;
        back.xRot -= flare;
        left.zRot += flare;
        right.zRot -= flare;
        body.xScale = body.zScale = 1 - 0.04f * pulse;
        body.yScale = 1 + 0.03f * pulse;
        ribL.xRot += 0.1f * Mth.sin(age * 0.05f);
        ribL.zRot += 0.05f * Mth.sin(age * 0.04f);
        ribR.xRot += 0.1f * Mth.sin(age * 0.05f + 1.3f);
        ribR.zRot -= 0.05f * Mth.sin(age * 0.04f + 0.5f);
        for (int k = 0; k < 6; k++) {
            float sway = 0.12f * Mth.sin(age * 0.05f + k * 1.1f);
            tendrils[k][0].xRot += sway - 0.08f * pulse;
            tendrils[k][0].zRot += 0.1f * Mth.cos(age * 0.04f + k);
            tendrils[k][1].xRot += sway * 1.5f;
        }
    }
}
```

<a id="starhaven:shardwing"></a>

### starhaven:shardwing

Shardwing — animator `Shardwing` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Shardwing: rapid figure-eight wingbeats, hindwings lagging, the tail vanes steering.

Inputs: idleBeat 0.9, beat 1.4 rad/tick; turn rate 12 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=6 (torso, head, beak, spine, spine_2, spine_3)
  forewing_left  pivot=[1.5, -0.5, -1.5] abs=[1.5, -4.5, -1.5]  boxes=1 (forewing)
  hindwing_left  pivot=[1.5, -0.3, 1] abs=[1.5, -4.3, 1]  boxes=1 (hindwing)
  forewing_right  pivot=[-1.5, -0.5, -1.5] abs=[-1.5, -4.5, -1.5]  boxes=1 (forewing_2)
  hindwing_right  pivot=[-1.5, -0.3, 1] abs=[-1.5, -4.3, 1]  boxes=1 (hindwing_2)
  tail  pivot=[0, 0, 3] abs=[0, -4, 3]  boxes=1 (tail_body)
    tail_vanes  pivot=[0, 0, 4] abs=[0, -4, 7]  boxes=2 (vane_v, vane_h)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `forewing_left` | [1.5, -4.5, -1.5] | yRot, zRot | locomotion |
| `hindwing_left` | [1.5, -4.3, 1] | zRot | locomotion |
| `forewing_right` | [-1.5, -4.5, -1.5] | yRot, zRot | locomotion |
| `hindwing_right` | [-1.5, -4.3, 1] | zRot | locomotion |
| `tail` | [0, -4, 3] | yRot | idle, turn |
| `tail_vanes` | [0, -4, 7] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right`, `tail`, `tail_vanes` | always (no movement); swimPhase advances at idleBeat 0.90 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 7 ticks) |
| `fly` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.90+1.40)) |
| `fly_fast` | `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 2 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | `tail` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Shardwing implements CreatureModel.Animator {
    private final ModelPart foreL, foreR, hindL, hindR, tail, vanes;

    public Shardwing(ModelPart root) {
        ModelPart body = root.getChild("body");
        foreL = body.getChild("forewing_left");
        foreR = body.getChild("forewing_right");
        hindL = body.getChild("hindwing_left");
        hindR = body.getChild("hindwing_right");
        tail = body.getChild("tail");
        vanes = tail.getChild("tail_vanes");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), b = bend(e, partial);
        float fore = -0.15f - 0.9f * Mth.sin(p), hind = -0.1f - 0.75f * Mth.sin(p - 0.8f), sweep = 0.25f * Mth.cos(p);
        foreL.zRot += fore;
        foreR.zRot -= fore;
        foreL.yRot += sweep;
        foreR.yRot -= sweep;
        hindL.zRot += hind;
        hindR.zRot -= hind;
        tail.yRot += 0.15f * Mth.sin(age * 0.1f) + b * 0.3f;
        vanes.yRot += 0.2f * Mth.sin(age * 0.1f - 0.6f);
    }
}
```

<a id="starhaven:cinder_skink"></a>

### starhaven:cinder_skink

Cinder Skink — animator `CinderSkink` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Cinder Skink: a lizard's S-bend walk with diagonal leg pairs; basking, it lifts its head.

Inputs: idleBeat 0.05, beat 0.9 rad/tick; turn rate 15 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=4 (torso, spike, spike_2, spike_3)
  head  pivot=[0, 0, -4] abs=[0, -3, -4]  boxes=2 (skull, snout)
  leg_l0  pivot=[2.5, 0.5, -3] abs=[2.5, -2.5, -3] rest-rot(deg)=[0, -25, 0]  boxes=1 (upper)
    foot_l0  pivot=[3, 0, 0] abs=[5.5, -2.5, -3]  boxes=1 (foot)
  leg_r0  pivot=[-2.5, 0.5, -3] abs=[-2.5, -2.5, -3] rest-rot(deg)=[0, 25, 0]  boxes=1 (upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-5.5, -2.5, -3]  boxes=1 (foot_2)
  leg_l1  pivot=[2.5, 0.5, 3] abs=[2.5, -2.5, 3] rest-rot(deg)=[0, 25, 0]  boxes=1 (upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[5.5, -2.5, 3]  boxes=1 (foot_3)
  leg_r1  pivot=[-2.5, 0.5, 3] abs=[-2.5, -2.5, 3] rest-rot(deg)=[0, -25, 0]  boxes=1 (upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-5.5, -2.5, 3]  boxes=1 (foot_4)
  tail_1  pivot=[0, 0, 4] abs=[0, -3, 4]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 5] abs=[0, -3, 9]  boxes=1 (tail_b)
      tail_3  pivot=[0, 0, 5] abs=[0, -3, 14]  boxes=1 (tail_c)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `head` | [0, -3, -4] | xRot, yRot | display, idle, locomotion |
| `leg_l0` | [2.5, -2.5, -3] | yRot | locomotion |
| `foot_l0` | [5.5, -2.5, -3] | zRot | locomotion |
| `leg_r0` | [-2.5, -2.5, -3] | yRot | locomotion |
| `foot_r0` | [-5.5, -2.5, -3] | zRot | locomotion |
| `leg_l1` | [2.5, -2.5, 3] | yRot | locomotion |
| `foot_l1` | [5.5, -2.5, 3] | zRot | locomotion |
| `leg_r1` | [-2.5, -2.5, 3] | yRot | locomotion |
| `foot_r1` | [-5.5, -2.5, 3] | zRot | locomotion |
| `tail_1` | [0, -3, 4] | yRot | idle, locomotion |
| `tail_2` | [0, -3, 9] | yRot | idle, locomotion |
| `tail_3` | [0, -3, 14] | yRot | idle, locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class CinderSkink implements CreatureModel.Animator {
    private final ModelPart body, head, t1, t2, t3;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], footL = new ModelPart[2], footR = new ModelPart[2];

    public CinderSkink(ModelPart root) {
        body = root.getChild("body");
        head = body.getChild("head");
        t1 = body.getChild("tail_1");
        t2 = t1.getChild("tail_2");
        t3 = t2.getChild("tail_3");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            footL[i] = legL[i].getChild("foot_l" + i);
            footR[i] = legR[i].getChild("foot_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), bask = display(e, partial);
        body.yRot += 0.12f * a * Mth.sin(p);
        head.xRot -= 0.25f * bask;
        head.yRot += -0.15f * a * Mth.sin(p) + 0.08f * Mth.sin(age * 0.05f);
        t1.yRot += -0.2f * a * Mth.sin(p - 0.5f) + 0.1f * Mth.sin(age * 0.06f);
        t2.yRot += -0.3f * a * Mth.sin(p - 1.0f) + 0.15f * Mth.sin(age * 0.06f - 0.5f);
        t3.yRot += -0.3f * a * Mth.sin(p - 1.5f) + 0.2f * Mth.sin(age * 0.06f - 1.0f);
        for (int i = 0; i < 2; i++) {
            float qL = p + (i % 2 == 0 ? 0 : Mth.PI), qR = p + (i % 2 == 0 ? Mth.PI : 0);     // diagonal pairs
            legL[i].yRot += 0.6f * a * Mth.sin(qL);
            legR[i].yRot += 0.6f * a * Mth.sin(qR);
            footL[i].zRot -= 0.3f * a * Math.max(0, Mth.cos(qL));
            footR[i].zRot += 0.3f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

<a id="starhaven:ash_delver"></a>

### starhaven:ash_delver

Ash Delver — animator `AshDelver` (`src/main/java/com/starhaven/client/creature/CreatureAnimations.java`). Ash Delver: spade forelimbs paddle as it moves, the head lifts to sniff, the feelers twitch.

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 8 deg/tick; display = unused; rest = burrow.
Age-driven sways (period in ticks): 0.07 rad/tick = 90, 0.08 rad/tick = 79, 0.3 rad/tick = 21, 0.5 rad/tick = 13.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=5 (trunk, plate, plate_2, plate_3, rump)
  head  pivot=[0, 1, -5] abs=[0, -4, -5]  boxes=2 (shovel, snout)
    feelers  pivot=[0, 1, -9] abs=[0, -3, -14]  boxes=6 (feeler, feeler_2, feeler_3, feeler_4, feeler_5, feeler_6)
  arm_left  pivot=[5, 2, -3] abs=[5, -3, -3] rest-rot(deg)=[0, 0, 20]  boxes=1 (spade)
  hind_left  pivot=[4.5, 2.5, 5] abs=[4.5, -2.5, 5]  boxes=1 (hind_leg)
  arm_right  pivot=[-5, 2, -3] abs=[-5, -3, -3] rest-rot(deg)=[0, 0, -20]  boxes=1 (spade_2)
  hind_right  pivot=[-4.5, 2.5, 5] abs=[-4.5, -2.5, 5]  boxes=1 (hind_leg_2)
  tail  pivot=[0, 1, 9] abs=[0, -4, 9]  boxes=1 (tail_skin)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -4, -5] | xRot | idle, rest |
| `feelers` | [0, -3, -14] | zRot | idle |
| `arm_left` | [5, -3, -3] | xRot | idle, locomotion, rest |
| `hind_left` | [4.5, -2.5, 5] | xRot | locomotion |
| `arm_right` | [-5, -3, -3] | xRot | idle, locomotion, rest |
| `hind_right` | [-4.5, -2.5, 5] | xRot | locomotion |
| `tail` | [0, -4, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_left`, `arm_right`, `feelers`, `head`, `hind_left`, `hind_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `arm_left`, `arm_right`, `hind_left`, `hind_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `arm_left`, `arm_right`, `hind_left`, `hind_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `burrow` | `arm_left`, `arm_right`, `head` | synced REST (2 = buried); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class AshDelver implements CreatureModel.Animator {
    private final ModelPart head, feelers, armL, armR, hindL, hindR, tail;

    public AshDelver(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        feelers = head.getChild("feelers");
        armL = body.getChild("arm_left");
        armR = body.getChild("arm_right");
        hindL = body.getChild("hind_left");
        hindR = body.getChild("hind_right");
        tail = body.getChild("tail");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), rest = rest(e, partial);
        float dig = Math.max(a, rest * 0.6f);                       // it digs itself in, paddling
        armL.xRot += 0.6f * dig * Mth.sin(p + rest * age * 0.3f);
        armR.xRot -= 0.6f * dig * Mth.sin(p + rest * age * 0.3f);
        hindL.xRot -= 0.4f * a * Mth.sin(p);
        hindR.xRot += 0.4f * a * Mth.sin(p);
        head.xRot -= (1 - rest) * 0.12f * Math.max(0, Mth.sin(age * 0.07f));
        feelers.zRot += 0.3f * Mth.sin(age * 0.5f);
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
    }
}
```

## Wildlife: Elysian system (Zephyria, Aurora, Pelagia) — 10 species

<a id="starhaven:windray"></a>

### starhaven:windray

Windray — animator `Windray` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Windray: slow, deep wingbeats rippling out to the tips; the whip tail and head lobes trail.

Inputs: idleBeat 0.06, beat 0.18 rad/tick; turn rate 3 deg/tick; display = unused; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -6, 0] abs=[0, -6, 0]  boxes=2 (torso, head)
  lobe_left  pivot=[3, 0.5, -11] abs=[3, -5.5, -11] rest-rot(deg)=[-15, 0, 0]  boxes=1 (lobe)
  wing_left  pivot=[5, 0, -2] abs=[5, -6, -2]  boxes=1 (wing)
    wing_left_tip  pivot=[10, 0, 0] abs=[15, -6, -2]  boxes=1 (wing_tip)
  lobe_right  pivot=[-3, 0.5, -11] abs=[-3, -5.5, -11] rest-rot(deg)=[-15, 0, 0]  boxes=1 (lobe_2)
  wing_right  pivot=[-5, 0, -2] abs=[-5, -6, -2]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-10, 0, 0] abs=[-15, -6, -2]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 7] abs=[0, -6, 7]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 8] abs=[0, -6, 15]  boxes=1 (tail_end)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `lobe_left` | [3, -5.5, -11] | xRot | idle |
| `wing_left` | [5, -6, -2] | zRot | locomotion |
| `wing_left_tip` | [15, -6, -2] | zRot | locomotion |
| `lobe_right` | [-3, -5.5, -11] | xRot | idle |
| `wing_right` | [-5, -6, -2] | zRot | locomotion |
| `wing_right_tip` | [-15, -6, -2] | zRot | locomotion |
| `tail_1` | [0, -6, 7] | yRot | locomotion |
| `tail_2` | [0, -6, 15] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `lobe_left`, `lobe_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `fly` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Windray implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2, lobeL, lobeR;

    public Windray(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        lobeL = body.getChild("lobe_left");
        lobeR = body.getChild("lobe_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.1f * Math.min(1, amount(e, partial));
        float w = a * Mth.sin(p), tip = 1.3f * a * Mth.sin(p - 0.8f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.2f * Mth.sin(p * 0.5f - 1.0f);
        tail2.yRot += 0.35f * Mth.sin(p * 0.5f - 1.9f);
        lobeL.xRot += 0.15f * Mth.sin(age * 0.06f);
        lobeR.xRot += 0.15f * Mth.sin(age * 0.06f + 1);
    }
}
```

<a id="starhaven:puffkin"></a>

### starhaven:puffkin

Puffkin — animator `Puffkin` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Puffkin: the sac swells and eases with each pulse; feelers fan to steer, the crest flicks.

Inputs: idleBeat 0.15, beat 0.6 rad/tick; turn rate 6 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -5, 0] abs=[0, -5, 0]  boxes=2 (sac, cap)
  crest  pivot=[0, -4.5, 0] abs=[0, -9.5, 0]  boxes=1 (crest_fin)
  feeler_0  pivot=[-1.5, 2.5, -1.5] abs=[-1.5, -2.5, -1.5]  boxes=1 (strand)
  feeler_1  pivot=[1.5, 2.5, -1.5] abs=[1.5, -2.5, -1.5]  boxes=1 (strand_2)
  feeler_2  pivot=[-1.5, 2.5, 1.5] abs=[-1.5, -2.5, 1.5]  boxes=1 (strand_3)
  feeler_3  pivot=[1.5, 2.5, 1.5] abs=[1.5, -2.5, 1.5]  boxes=1 (strand_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -5, 0] | xScale, yScale | locomotion |
| `crest` | [0, -9.5, 0] | yRot | idle |
| `feeler_0` | [-1.5, -2.5, -1.5] | xRot, zRot | locomotion |
| `feeler_1` | [1.5, -2.5, -1.5] | xRot, zRot | locomotion |
| `feeler_2` | [-1.5, -2.5, 1.5] | xRot, zRot | locomotion |
| `feeler_3` | [1.5, -2.5, 1.5] | xRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `crest`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | always (no movement); swimPhase advances at idleBeat 0.15 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 42 ticks) |
| `fly` | `body`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.15+0.60)) |
| `fly_fast` | `body`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Puffkin implements CreatureModel.Animator {
    private final ModelPart body, crest;
    private final ModelPart[] feelers = new ModelPart[4];

    public Puffkin(ModelPart root) {
        body = root.getChild("body");
        crest = body.getChild("crest");
        for (int k = 0; k < 4; k++) feelers[k] = body.getChild("feeler_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float pulse = Mth.sin(p);
        body.xScale = body.zScale = 1 + 0.06f * pulse;
        body.yScale = 1 - 0.04f * pulse;
        crest.yRot += 0.2f * Mth.sin(age * 0.1f);
        for (int k = 0; k < 4; k++) {
            feelers[k].xRot += 0.35f * Mth.sin(p + k * 1.3f);
            feelers[k].zRot += 0.2f * Mth.cos(p * 0.7f + k);
        }
    }
}
```

<a id="starhaven:plumehorn"></a>

### starhaven:plumehorn

Plumehorn — animator `Plumehorn` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Plumehorn: a brisk diagonal gait; grazing drops the neck; ears flick, the tail plume twitches.

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 12 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.13 rad/tick = 48, 0.2 rad/tick = 31.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -12, 0] abs=[0, -12, 0]  boxes=2 (torso, saddle)
  neck  pivot=[0, -2, -6] abs=[0, -14, -6] rest-rot(deg)=[-30, 0, 0]  boxes=1 (neck_wool)
    head  pivot=[0, 0, -5] abs=[0, -14, -11] rest-rot(deg)=[40, 0, 0]  boxes=1 (skull)
      horn_left  pivot=[1.5, -2, -2] abs=[1.5, -16, -13] rest-rot(deg)=[35, 15, 0]  boxes=4 (horn, horn_2, horn_3, plume)
      ear_left  pivot=[2, -1, -1] abs=[2, -15, -12] rest-rot(deg)=[0, 0, 40]  boxes=1 (ear)
      horn_right  pivot=[-1.5, -2, -2] abs=[-1.5, -16, -13] rest-rot(deg)=[35, -15, 0]  boxes=4 (horn_4, horn_5, horn_6, plume_2)
      ear_right  pivot=[-2, -1, -1] abs=[-2, -15, -12] rest-rot(deg)=[0, 0, -40]  boxes=1 (ear_2)
  tail  pivot=[0, -3, 6] abs=[0, -15, 6] rest-rot(deg)=[30, 0, 0]  boxes=1 (tuft)
  leg_fl  pivot=[2, 0, -4] abs=[2, -12, -4]  boxes=1 (thigh)
  leg_fr  pivot=[-2, 0, -4] abs=[-2, -12, -4]  boxes=1 (thigh_2)
  leg_hl  pivot=[2, 0, 4] abs=[2, -12, 4]  boxes=1 (thigh_3)
  leg_hr  pivot=[-2, 0, 4] abs=[-2, -12, 4]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -14, -6] | xRot | display, idle |
| `head` | [0, -14, -11] | xRot | display |
| `ear_left` | [2, -15, -12] | zRot | idle |
| `ear_right` | [-2, -15, -12] | zRot | idle |
| `tail` | [0, -15, 6] | yRot | idle |
| `leg_fl` | [2, -12, -4] | xRot | locomotion |
| `leg_fr` | [-2, -12, -4] | xRot | locomotion |
| `leg_hl` | [2, -12, 4] | xRot | locomotion |
| `leg_hr` | [-2, -12, 4] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `ear_left`, `ear_right`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `tail` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Plumehorn implements CreatureModel.Animator {
    private final ModelPart neck, head, earL, earR, tail, fl, fr, hl, hr;

    public Plumehorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        earL = head.getChild("ear_left");
        earR = head.getChild("ear_right");
        tail = body.getChild("tail");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.8f * graze + 0.04f * Mth.sin(age * 0.05f);
        head.xRot += 0.3f * graze;
        tail.yRot += 0.3f * Mth.sin(age * 0.2f);
        earL.zRot += 0.15f * Mth.sin(age * 0.13f);
        earR.zRot -= 0.15f * Mth.sin(age * 0.13f + 0.7f);
        walk(fl, fr, hl, hr, p, 0.6f * a);
    }
}
```

<a id="starhaven:shimmerhorn"></a>

### starhaven:shimmerhorn

Shimmerhorn — animator `Shimmerhorn` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Shimmerhorn: a long-legged stride (shins fold on the swing); grazing lowers the long neck; antlers sway.

Inputs: idleBeat 0.03, beat 0.5 rad/tick; turn rate 9 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.04 rad/tick = 157, 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -20, 0] abs=[0, -20, 0]  boxes=1 (torso)
  neck  pivot=[0, -2, -8] abs=[0, -22, -8] rest-rot(deg)=[-40, 0, 0]  boxes=1 (neck_hide)
    head  pivot=[0, 0, -9] abs=[0, -22, -17] rest-rot(deg)=[55, 0, 0]  boxes=2 (skull, muzzle)
      antler_left  pivot=[1.5, -2, -2] abs=[1.5, -24, -19] rest-rot(deg)=[20, 20, 25]  boxes=2 (beam, frond)
      antler_right  pivot=[-1.5, -2, -2] abs=[-1.5, -24, -19] rest-rot(deg)=[20, -20, -25]  boxes=2 (beam_2, frond_2)
  tail  pivot=[0, -3, 9] abs=[0, -23, 9] rest-rot(deg)=[-35, 0, 0]  boxes=1 (tail_hide)
  leg_fl  pivot=[2.4, 0, -6.5] abs=[2.4, -20, -6.5]  boxes=1 (thigh)
    shin_fl  pivot=[0, 9, 0] abs=[2.4, -11, -6.5]  boxes=1 (shin)
  leg_fr  pivot=[-2.4, 0, -6.5] abs=[-2.4, -20, -6.5]  boxes=1 (thigh_2)
    shin_fr  pivot=[0, 9, 0] abs=[-2.4, -11, -6.5]  boxes=1 (shin_2)
  leg_hl  pivot=[2.4, 0, 6.5] abs=[2.4, -20, 6.5]  boxes=1 (thigh_3)
    shin_hl  pivot=[0, 9, 0] abs=[2.4, -11, 6.5]  boxes=1 (shin_3)
  leg_hr  pivot=[-2.4, 0, 6.5] abs=[-2.4, -20, 6.5]  boxes=1 (thigh_4)
    shin_hr  pivot=[0, 9, 0] abs=[-2.4, -11, 6.5]  boxes=1 (shin_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -22, -8] | xRot | display, idle |
| `head` | [0, -22, -17] | xRot | display |
| `antler_left` | [1.5, -24, -19] | zRot | idle |
| `antler_right` | [-1.5, -24, -19] | zRot | idle |
| `tail` | [0, -23, 9] | yRot | idle |
| `leg_fl` | [2.4, -20, -6.5] | xRot | locomotion |
| `shin_fl` | [2.4, -11, -6.5] | xRot | locomotion |
| `leg_fr` | [-2.4, -20, -6.5] | xRot | locomotion |
| `shin_fr` | [-2.4, -11, -6.5] | xRot | locomotion |
| `leg_hl` | [2.4, -20, 6.5] | xRot | locomotion |
| `shin_hl` | [2.4, -11, 6.5] | xRot | locomotion |
| `leg_hr` | [-2.4, -20, 6.5] | xRot | locomotion |
| `shin_hr` | [-2.4, -11, 6.5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `antler_left`, `antler_right`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Shimmerhorn implements CreatureModel.Animator {
    private final ModelPart neck, head, antL, antR, tail;
    private final ModelPart[] legs = new ModelPart[4], shins = new ModelPart[4];
    private static final String[] TAGS = {"fl", "fr", "hl", "hr"};
    private static final float[] OFF = {0, Mth.PI, Mth.PI, 0};

    public Shimmerhorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        antL = head.getChild("antler_left");
        antR = head.getChild("antler_right");
        tail = body.getChild("tail");
        for (int i = 0; i < 4; i++) {
            legs[i] = body.getChild("leg_" + TAGS[i]);
            shins[i] = legs[i].getChild("shin_" + TAGS[i]);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.9f * graze + 0.04f * Mth.sin(age * 0.04f);
        head.xRot += 0.35f * graze;
        tail.yRot += 0.2f * Mth.sin(age * 0.08f);
        antL.zRot += 0.04f * Mth.sin(age * 0.03f);
        antR.zRot -= 0.04f * Mth.sin(age * 0.03f);
        for (int i = 0; i < 4; i++) {
            legs[i].xRot += 0.5f * a * Mth.sin(p + OFF[i]);
            shins[i].xRot += 0.4f * a * Math.max(0, -Mth.cos(p + OFF[i]));
        }
    }
}
```

<a id="starhaven:glimmerkit"></a>

### starhaven:glimmerkit

Glimmerkit — animator `Glimmerkit` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Glimmerkit: a quick scamper; the tail curls and wags, ears flick, the head tilts as it looks at you.

Inputs: idleBeat 0.06, beat 1 rad/tick; turn rate 16 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.07 rad/tick = 90, 0.12 rad/tick = 52, 0.15 rad/tick = 42, 0.17 rad/tick = 37, 0.21 rad/tick = 30.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=1 (torso)
  head  pivot=[0, -1.5, -3] abs=[0, -5.5, -3]  boxes=2 (skull, snout)
    ear_left  pivot=[1.8, -2.5, -2] abs=[1.8, -8, -5] rest-rot(deg)=[0, 0, 20]  boxes=1 (ear)
    ear_right  pivot=[-1.8, -2.5, -2] abs=[-1.8, -8, -5] rest-rot(deg)=[0, 0, -20]  boxes=1 (ear_2)
  tail  pivot=[0, -1, 3] abs=[0, -5, 3] rest-rot(deg)=[50, 0, 0]  boxes=1 (tail_fur)
    tail_tip  pivot=[0, 0, 4] abs=[0, -5, 7] rest-rot(deg)=[30, 0, 0]  boxes=1 (tail_glow)
  leg_fl  pivot=[1.2, 0, -2] abs=[1.2, -4, -2]  boxes=1 (thigh)
  leg_fr  pivot=[-1.2, 0, -2] abs=[-1.2, -4, -2]  boxes=1 (thigh_2)
  leg_hl  pivot=[1.2, 0, 2] abs=[1.2, -4, 2]  boxes=1 (thigh_3)
  leg_hr  pivot=[-1.2, 0, 2] abs=[-1.2, -4, 2]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -5.5, -3] | xRot, yRot | idle |
| `ear_left` | [1.8, -8, -5] | zRot | idle |
| `ear_right` | [-1.8, -8, -5] | zRot | idle |
| `tail` | [0, -5, 3] | xRot, yRot | idle |
| `tail_tip` | [0, -5, 7] | yRot | idle |
| `leg_fl` | [1.2, -4, -2] | xRot | locomotion |
| `leg_fr` | [-1.2, -4, -2] | xRot | locomotion |
| `leg_hl` | [1.2, -4, 2] | xRot | locomotion |
| `leg_hr` | [-1.2, -4, 2] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `ear_left`, `ear_right`, `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Glimmerkit implements CreatureModel.Animator {
    private final ModelPart head, earL, earR, tail, tailTip, fl, fr, hl, hr;

    public Glimmerkit(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        earL = head.getChild("ear_left");
        earR = head.getChild("ear_right");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial));
        tail.xRot += 0.1f * Mth.sin(age * 0.15f);
        tail.yRot += 0.35f * Mth.sin(age * 0.12f);
        tailTip.yRot += 0.3f * Mth.sin(age * 0.12f - 0.6f);
        head.xRot += 0.06f * Mth.sin(age * 0.07f);
        head.yRot += 0.15f * Mth.sin(age * 0.03f);
        earL.zRot += 0.2f * Math.max(0, Mth.sin(age * 0.21f));
        earR.zRot -= 0.2f * Math.max(0, Mth.sin(age * 0.17f + 1));
        walk(fl, fr, hl, hr, p, 0.8f * a);
    }
}
```

<a id="starhaven:nightwisp"></a>

### starhaven:nightwisp

Nightwisp — animator `Nightwisp` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Nightwisp: the veils flex as it glides; roosting (hanging by day) it folds them around itself.

Inputs: idleBeat 0.12, beat 0.5 rad/tick; turn rate 10 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.07 rad/tick = 90, 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (torso, head)
  wing_left  pivot=[1, -0.5, -1] abs=[1, -3.5, -1]  boxes=1 (veil)
    wing_left_tip  pivot=[6, 0, 0] abs=[7, -3.5, -1]  boxes=1 (veil_tip)
  wing_right  pivot=[-1, -0.5, -1] abs=[-1, -3.5, -1]  boxes=1 (veil_2)
    wing_right_tip  pivot=[-6, 0, 0] abs=[-7, -3.5, -1]  boxes=1 (veil_tip_2)
  tail_1  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (ribbon)
    tail_2  pivot=[0, 0, 5] abs=[0, -3, 8]  boxes=1 (vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1, -3.5, -1] | zRot | locomotion, rest |
| `wing_left_tip` | [7, -3.5, -1] | zRot | locomotion, rest |
| `wing_right` | [-1, -3.5, -1] | zRot | locomotion, rest |
| `wing_right_tip` | [-7, -3.5, -1] | zRot | locomotion, rest |
| `tail_1` | [0, -3, 3] | xRot, yRot | idle |
| `tail_2` | [0, -3, 8] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Nightwisp implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public Nightwisp(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), rest = rest(e, partial);
        float flex = 0.15f * Mth.sin(p), tip = 0.25f * Mth.sin(p - 0.6f);
        wingL.zRot += flex - 1.3f * rest;
        wingR.zRot += -flex + 1.3f * rest;
        tipL.zRot += tip - 1.0f * rest;
        tipR.zRot += -tip + 1.0f * rest;
        tail1.xRot += 0.1f * Mth.sin(age * 0.09f);
        tail1.yRot += 0.2f * Mth.sin(age * 0.07f);
        tail2.yRot += 0.3f * Mth.sin(age * 0.07f - 0.8f);
    }
}
```

<a id="starhaven:thornmaw"></a>

### starhaven:thornmaw

Thornmaw — animator `Thornmaw` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Thornmaw: a low prowl; warning, it raises its head, gapes and rattles its quills (the whole crest shivers).

Inputs: idleBeat 0.04, beat 0.6 rad/tick; turn rate 10 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.06 rad/tick = 105, 0.5 rad/tick = 13, 0.8 rad/tick = 8, 2.2 rad/tick = 3.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -7, 0] abs=[0, -7, 0]  boxes=1 (torso)
  head  pivot=[0, 0, -8] abs=[0, -7, -8]  boxes=1 (skull)
    jaw  pivot=[0, 1, -1] abs=[0, -6, -9]  boxes=1 (jaw_bone)
  quills  pivot=[0, -3, 0] abs=[0, -10, 0]  boxes=10 (quill, quill_2, quill_3, quill_4, quill_5, quill_6, quill_7, quill_8, quill_9, quill_10)
  tail  pivot=[0, -1, 8] abs=[0, -8, 8] rest-rot(deg)=[-10, 0, 0]  boxes=1 (tail_hide)
    tail_tip  pivot=[0, 0, 6] abs=[0, -8, 14]  boxes=1 (tail_end)
  leg_fl  pivot=[3.5, 0, -5] abs=[3.5, -7, -5]  boxes=1 (thigh)
  leg_fr  pivot=[-3.5, 0, -5] abs=[-3.5, -7, -5]  boxes=1 (thigh_2)
  leg_hl  pivot=[3.5, 0, 5] abs=[3.5, -7, 5]  boxes=1 (thigh_3)
  leg_hr  pivot=[-3.5, 0, 5] abs=[-3.5, -7, 5]  boxes=1 (thigh_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -7, -8] | xRot, yRot | display, locomotion |
| `jaw` | [0, -6, -9] | xRot | display, idle |
| `quills` | [0, -10, 0] | yScale, zRot | display, idle |
| `tail` | [0, -8, 8] | yRot | display, idle |
| `tail_tip` | [0, -8, 14] | yRot | idle |
| `leg_fl` | [3.5, -7, -5] | xRot | locomotion |
| `leg_fr` | [-3.5, -7, -5] | xRot | locomotion |
| `leg_hl` | [3.5, -7, 5] | xRot | locomotion |
| `leg_hr` | [-3.5, -7, 5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `jaw`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `quills`, `tail`, `tail_tip` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | `head`, `jaw`, `quills`, `tail` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `jaw`, `quills`, `tail` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Thornmaw implements CreatureModel.Animator {
    private final ModelPart head, jaw, quills, tail, tailTip, fl, fr, hl, hr;

    public Thornmaw(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        quills = body.getChild("quills");
        tail = body.getChild("tail");
        tailTip = tail.getChild("tail_tip");
        fl = body.getChild("leg_fl");
        fr = body.getChild("leg_fr");
        hl = body.getChild("leg_hl");
        hr = body.getChild("leg_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        jaw.xRot += 0.6f * warn * (0.6f + 0.4f * Mth.sin(age * 0.5f));
        head.xRot -= 0.15f * warn;
        head.yRot += 0.1f * a * Mth.sin(p);
        quills.yScale = 1 + 0.35f * warn;
        quills.zRot += 0.04f * warn * Mth.sin(age * 2.2f);
        tail.yRot += 0.25f * Mth.sin(age * 0.06f) + 0.15f * warn * Mth.sin(age * 0.8f);
        tailTip.yRot += 0.3f * Mth.sin(age * 0.06f - 0.7f);
        walk(fl, fr, hl, hr, p, 0.55f * a);
    }
}
```

<a id="starhaven:pearlback"></a>

### starhaven:pearlback

Pearlback — animator `Pearlback` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Pearlback: long strokes of the front flippers (a turtle's flight), the rear ones steering; the head looks about.

Inputs: idleBeat 0.08, beat 0.3 rad/tick; turn rate 4 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.05 rad/tick = 126.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=4 (plastron, shell, shell_top, shell_crown)
  head  pivot=[0, 1, -6.5] abs=[0, -3, -6.5]  boxes=1 (skull)
  flipper_fl  pivot=[5, 2, -4] abs=[5, -2, -4] rest-rot(deg)=[0, 20, 0]  boxes=1 (flipper)
  flipper_fr  pivot=[-5, 2, -4] abs=[-5, -2, -4] rest-rot(deg)=[0, -20, 0]  boxes=1 (flipper_2)
  flipper_hl  pivot=[5, 2, 4] abs=[5, -2, 4] rest-rot(deg)=[0, -25, 0]  boxes=1 (flipper_3)
  flipper_hr  pivot=[-5, 2, 4] abs=[-5, -2, 4] rest-rot(deg)=[0, 25, 0]  boxes=1 (flipper_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -3, -6.5] | xRot, yRot | idle |
| `flipper_fl` | [5, -2, -4] | yRot, zRot | locomotion |
| `flipper_fr` | [-5, -2, -4] | yRot, zRot | locomotion |
| `flipper_hl` | [5, -2, 4] | yRot | locomotion |
| `flipper_hr` | [-5, -2, 4] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr`, `head` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `swim` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `swim_fast` | `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Pearlback implements CreatureModel.Animator {
    private final ModelPart head, fl, fr, hl, hr;

    public Pearlback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        fl = body.getChild("flipper_fl");
        fr = body.getChild("flipper_fr");
        hl = body.getChild("flipper_hl");
        hr = body.getChild("flipper_hr");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.4f + 0.4f * Math.min(1, amount(e, partial));
        float stroke = a * Mth.sin(p);
        head.xRot += 0.08f * Mth.sin(age * 0.05f);
        head.yRot += 0.12f * Mth.sin(age * 0.03f);
        fl.yRot += 0.3f * stroke;
        fl.zRot += 0.5f * stroke;
        fr.yRot -= 0.3f * stroke;
        fr.zRot -= 0.5f * stroke;
        hl.yRot += 0.25f * Mth.sin(p - 1.2f);
        hr.yRot -= 0.25f * Mth.sin(p - 1.2f);
    }
}
```

<a id="starhaven:sunskipper"></a>

### starhaven:sunskipper

Sunskipper — animator `Sunskipper` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Sunskipper: a quick tail beat; the wing-fins flutter.

Inputs: idleBeat 0.3, beat 1 rad/tick; turn rate 15 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.3 rad/tick = 21.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (torso, head)
  wing_left  pivot=[1, 0, -2] abs=[1, -3, -2] rest-rot(deg)=[0, 0, 10]  boxes=1 (wingfin)
  wing_right  pivot=[-1, 0, -2] abs=[-1, -3, -2] rest-rot(deg)=[0, 0, -10]  boxes=1 (wingfin_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (peduncle)
    tail_fin  pivot=[0, 0, 2] abs=[0, -3, 5]  boxes=1 (caudal)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -3, 0] | yRot | locomotion |
| `wing_left` | [1, -3, -2] | zRot | idle |
| `wing_right` | [-1, -3, -2] | zRot | idle |
| `tail` | [0, -3, 3] | yRot | locomotion |
| `tail_fin` | [0, -3, 5] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `tail`, `tail_fin`, `wing_left`, `wing_right` | always (no movement); swimPhase advances at idleBeat 0.30 rad/tick; age-based sways | loop | 21 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 21 ticks) |
| `swim` | `body`, `tail`, `tail_fin` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.30+1.00)) |
| `swim_fast` | `body`, `tail`, `tail_fin` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 4 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Sunskipper implements CreatureModel.Animator {
    private final ModelPart body, tail, fin, wingL, wingR;

    public Sunskipper(ModelPart root) {
        body = root.getChild("body");
        tail = body.getChild("tail");
        fin = tail.getChild("tail_fin");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.35f + 0.35f * Math.min(1, amount(e, partial));
        body.yRot -= 0.08f * a * Mth.sin(p);
        tail.yRot += a * Mth.sin(p - 0.9f);
        fin.yRot += 0.6f * a * Mth.sin(p - 1.8f);
        wingL.zRot += 0.25f * Mth.sin(age * 0.3f);
        wingR.zRot -= 0.25f * Mth.sin(age * 0.3f);
    }
}
```

<a id="starhaven:shore_strider"></a>

### starhaven:shore_strider

Shore Strider — animator `ShoreStrider` (`src/main/java/com/starhaven/client/creature/ElysianCreatureAnimations.java`). Shore Strider: a stilted stride (shins fold on the swing), the neck bobbing with each step; feeding, it probes.

Inputs: idleBeat 0.05, beat 1 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -13, 0] abs=[0, -13, 0]  boxes=3 (torso, wing_l, wing_r)
  neck  pivot=[0, -1, -4] abs=[0, -14, -4] rest-rot(deg)=[20, 0, 0]  boxes=1 (neck_feather)
    head  pivot=[0, -7, -1] abs=[0, -21, -5] rest-rot(deg)=[-20, 0, 0]  boxes=3 (skull, bill, crest)
  tail  pivot=[0, -1, 4] abs=[0, -14, 4] rest-rot(deg)=[20, 0, 0]  boxes=1 (plumes)
  leg_left  pivot=[1.2, 2, 0.5] abs=[1.2, -11, 0.5]  boxes=1 (thigh)
    shin_left  pivot=[0, 5, 0] abs=[1.2, -6, 0.5]  boxes=2 (shin, foot)
  leg_right  pivot=[-1.2, 2, 0.5] abs=[-1.2, -11, 0.5]  boxes=1 (thigh_2)
    shin_right  pivot=[0, 5, 0] abs=[-1.2, -6, 0.5]  boxes=2 (shin_2, foot_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -14, -4] | xRot | display, locomotion |
| `head` | [0, -21, -5] | xRot | display |
| `tail` | [0, -14, 4] | yRot | idle |
| `leg_left` | [1.2, -11, 0.5] | xRot | locomotion |
| `shin_left` | [1.2, -6, 0.5] | xRot | locomotion |
| `leg_right` | [-1.2, -11, 0.5] | xRot | locomotion |
| `shin_right` | [-1.2, -6, 0.5] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right`, `tail` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.05+1.00)) |
| `run` | `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class ShoreStrider implements CreatureModel.Animator {
    private final ModelPart neck, head, tail, legL, legR, shinL, shinR;

    public ShoreStrider(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        legL = body.getChild("leg_left");
        legR = body.getChild("leg_right");
        shinL = legL.getChild("shin_left");
        shinR = legR.getChild("shin_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.9f * graze + 0.15f * a * Mth.sin(p * 2);
        head.xRot += 0.4f * graze;
        tail.yRot += 0.12f * Mth.sin(age * 0.1f);
        legL.xRot += 0.5f * a * Mth.sin(p);
        legR.xRot -= 0.5f * a * Mth.sin(p);
        shinL.xRot += 0.6f * a * Math.max(0, Mth.sin(p + 1.2f));
        shinR.xRot += 0.6f * a * Math.max(0, -Mth.sin(p + 1.2f));
    }
}
```

## Wildlife: Obsidian system (Ferrus, Tempest, Infernum) — 6 species

<a id="starhaven:ore_grazer"></a>

### starhaven:ore_grazer

Ore Grazer — animator `OreGrazer` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ore Grazer: tripod gait on six stubby legs; the head drops to the lichen while it grazes.

Inputs: idleBeat 0.03, beat 0.45 rad/tick; turn rate 8 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -9, 0] abs=[0, -9, 0]  boxes=10 (torso, plate, plate_2, plate_3, nodule, nodule_2, nodule_3, nodule_4, nodule_5, nodule_6)
  head  pivot=[0, 1, -9] abs=[0, -8, -9]  boxes=3 (skull, brow, muzzle)
  leg_l0  pivot=[5.5, 4, -6] abs=[5.5, -5, -6]  boxes=1 (leg)
  leg_r0  pivot=[-5.5, 4, -6] abs=[-5.5, -5, -6]  boxes=1 (leg_2)
  leg_l1  pivot=[5.5, 4, 0] abs=[5.5, -5, 0]  boxes=1 (leg_3)
  leg_r1  pivot=[-5.5, 4, 0] abs=[-5.5, -5, 0]  boxes=1 (leg_4)
  leg_l2  pivot=[5.5, 4, 6] abs=[5.5, -5, 6]  boxes=1 (leg_5)
  leg_r2  pivot=[-5.5, 4, 6] abs=[-5.5, -5, 6]  boxes=1 (leg_6)
  tail  pivot=[0, 0, 9] abs=[0, -9, 9] rest-rot(deg)=[-20, 0, 0]  boxes=1 (tail_plate)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -9, 0] | zRot | locomotion |
| `head` | [0, -8, -9] | xRot | display, idle |
| `leg_l0` | [5.5, -5, -6] | xRot | locomotion |
| `leg_r0` | [-5.5, -5, -6] | xRot | locomotion |
| `leg_l1` | [5.5, -5, 0] | xRot | locomotion |
| `leg_r1` | [-5.5, -5, 0] | xRot | locomotion |
| `leg_l2` | [5.5, -5, 6] | xRot | locomotion |
| `leg_r2` | [-5.5, -5, 6] | xRot | locomotion |
| `tail` | [0, -9, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `body`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | `body`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class OreGrazer implements CreatureModel.Animator {
    private final ModelPart body, head, tail;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public OreGrazer(ModelPart root) {
        body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        head.xRot += 0.55f * graze + 0.05f * Mth.sin(age * 0.05f);
        tail.yRot += 0.2f * Mth.sin(age * 0.06f);
        body.zRot += 0.025f * a * Mth.sin(p);
        for (int i = 0; i < 3; i++) {
            float offL = (i % 2 == 0) ? 0 : Mth.PI, offR = (i % 2 == 0) ? Mth.PI : 0;
            legL[i].xRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.45f * a * Mth.sin(p + offR);
        }
    }
}
```

<a id="starhaven:ferrowing"></a>

### starhaven:ferrowing

Ferrowing — animator `Ferrowing` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ferrowing: quick wingbeats; perched on a formation it folds its wings up over its back.

Inputs: idleBeat 0.6, beat 1.3 rad/tick; turn rate 12 deg/tick; display = feed; rest = perch.
Age-driven sways (period in ticks): 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (thorax, head, crest)
  wing_left  pivot=[1.5, -0.5, -1] abs=[1.5, -3.5, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[8, 0, 0] abs=[9.5, -3.5, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-1.5, -0.5, -1] abs=[-1.5, -3.5, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-9.5, -3.5, -1]  boxes=1 (wing_tip_2)
  tail  pivot=[0, 0, 3] abs=[0, -3, 3]  boxes=1 (tail_fork)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [1.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_left_tip` | [9.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_right` | [-1.5, -3.5, -1] | zRot | locomotion, rest |
| `wing_right_tip` | [-9.5, -3.5, -1] | zRot | locomotion, rest |
| `tail` | [0, -3, 3] | xRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.60 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 10 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.60+1.30)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Ferrowing implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail;

    public Ferrowing(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), r = rest(e, partial), f = 1 - r;
        float flap = f * (-0.2f - 0.85f * Mth.sin(p)) - 1.2f * r;
        float tip = f * (-0.25f * Mth.sin(p - 0.7f)) - 0.6f * r;
        wingL.zRot += flap;
        wingR.zRot -= flap;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail.xRot += 0.1f * Mth.sin(age * 0.1f);
    }
}
```

<a id="starhaven:storm_skimmer"></a>

### starhaven:storm_skimmer

Storm Skimmer — animator `StormSkimmer` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Storm Skimmer: a glider's slow flex of the wings and a trailing tail with its steering vane.

Inputs: idleBeat 0.25, beat 0.7 rad/tick; turn rate 9 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.09 rad/tick = 70.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=3 (core, nose, sail)
  wing_left  pivot=[2, 0, -1] abs=[2, -3, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[8, 0, 0] abs=[10, -3, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-2, 0, -1] abs=[-2, -3, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-8, 0, 0] abs=[-10, -3, -1]  boxes=1 (wing_tip_2)
  tail  pivot=[0, 0, 6] abs=[0, -3, 6]  boxes=1 (whip)
    tail_fin  pivot=[0, 0, 9] abs=[0, -3, 15]  boxes=1 (vane)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [2, -3, -1] | zRot | locomotion |
| `wing_left_tip` | [10, -3, -1] | zRot | locomotion |
| `wing_right` | [-2, -3, -1] | zRot | locomotion |
| `wing_right_tip` | [-10, -3, -1] | zRot | locomotion |
| `tail` | [0, -3, 6] | yRot | idle |
| `tail_fin` | [0, -3, 15] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail`, `tail_fin`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 70 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.25+0.70)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class StormSkimmer implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail, fin;

    public StormSkimmer(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail = body.getChild("tail");
        fin = tail.getChild("tail_fin");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float flex = 0.1f * Mth.sin(p), tip = 0.22f * Mth.sin(p - 0.6f);
        wingL.zRot += flex;
        wingR.zRot -= flex;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail.yRot += 0.2f * Mth.sin(age * 0.09f);
        fin.yRot += 0.3f * Mth.sin(age * 0.09f - 0.8f);
    }
}
```

<a id="starhaven:coil_snail"></a>

### starhaven:coil_snail

Coil Snail — animator `CoilSnail` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Coil Snail: eye stalks sway; hiding, it pulls head and eyes into the shell.

Inputs: idleBeat 0.03, beat 0.35 rad/tick; turn rate 5 deg/tick; display = feed; rest = curl.
Age-driven sways (period in ticks): 0.07 rad/tick = 90.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -2, 0] abs=[0, -2, 0]  boxes=2 (foot, skirt)
  shell  pivot=[0, -1, 1] abs=[0, -3, 1]  boxes=2 (coil, lip)
  head  pivot=[0, 0, -7] abs=[0, -2, -7]  boxes=1 (face)
    eye_left  pivot=[1.5, -2, -2] abs=[1.5, -4, -9] rest-rot(deg)=[15, 0, 15]  boxes=2 (stalk, eye)
    eye_right  pivot=[-1.5, -2, -2] abs=[-1.5, -4, -9] rest-rot(deg)=[15, 0, -15]  boxes=2 (stalk_2, eye_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `shell` | [0, -3, 1] | zRot | locomotion |
| `head` | [0, -2, -7] | xRot, z | rest |
| `eye_left` | [1.5, -4, -9] | xRot | idle, rest |
| `eye_right` | [-1.5, -4, -9] | xRot | idle, rest |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `eye_left`, `eye_right`, `shell` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `shell` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.03+0.35)) |
| `run` | `shell` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | `eye_left`, `eye_right`, `head` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class CoilSnail implements CreatureModel.Animator {
    private final ModelPart head, shell, eyeL, eyeR;

    public CoilSnail(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        shell = body.getChild("shell");
        eyeL = head.getChild("eye_left");
        eyeR = head.getChild("eye_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), r = rest(e, partial);
        head.xRot += 0.6f * r;
        head.z += 3.0f * r;                                   // drawn back under the shell lip
        shell.zRot += 0.04f * a * Mth.sin(p);
        eyeL.xRot += 0.12f * Mth.sin(age * 0.07f) + 1.5f * r;
        eyeR.xRot += 0.12f * Mth.sin(age * 0.07f + 1.3f) + 1.5f * r;
    }
}
```

<a id="starhaven:slag_beetle"></a>

### starhaven:slag_beetle

Slag Beetle — animator `SlagBeetle` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Slag Beetle: alternating tripods of spiny legs; the head turns now and then.

Inputs: idleBeat 0.05, beat 0.9 rad/tick; turn rate 12 deg/tick; display = warn; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.08 rad/tick = 79, 0.9 rad/tick = 7.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -4, 0] abs=[0, -4, 0]  boxes=2 (elytra, thorax)
  head  pivot=[0, 0, -5] abs=[0, -4, -5]  boxes=3 (skull, mandible, mandible_2)
  leg_l0  pivot=[3, 1, -4.5] abs=[3, -3, -4.5] rest-rot(deg)=[0, -27, 30]  boxes=1 (leg)
  leg_r0  pivot=[-3, 1, -4.5] abs=[-3, -3, -4.5] rest-rot(deg)=[0, 27, -30]  boxes=1 (leg_2)
  leg_l1  pivot=[3, 1, -1.5] abs=[3, -3, -1.5] rest-rot(deg)=[0, -9, 30]  boxes=1 (leg_3)
  leg_r1  pivot=[-3, 1, -1.5] abs=[-3, -3, -1.5] rest-rot(deg)=[0, 9, -30]  boxes=1 (leg_4)
  leg_l2  pivot=[3, 1, 1.5] abs=[3, -3, 1.5] rest-rot(deg)=[0, 9, 30]  boxes=1 (leg_5)
  leg_r2  pivot=[-3, 1, 1.5] abs=[-3, -3, 1.5] rest-rot(deg)=[0, -9, -30]  boxes=1 (leg_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -4, -5] | xRot, yRot | display, idle |
| `leg_l0` | [3, -3, -4.5] | yRot, zRot | locomotion |
| `leg_r0` | [-3, -3, -4.5] | yRot, zRot | locomotion |
| `leg_l1` | [3, -3, -1.5] | yRot, zRot | locomotion |
| `leg_r1` | [-3, -3, -1.5] | yRot, zRot | locomotion |
| `leg_l2` | [3, -3, 1.5] | yRot, zRot | locomotion |
| `leg_r2` | [-3, -3, 1.5] | yRot, zRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class SlagBeetle implements CreatureModel.Animator {
    private final ModelPart head;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public SlagBeetle(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        // Stage 7F: a territorial warning rears the head and works the mandibles (the seam strobes: see the glow)
        head.xRot += 0.05f * Mth.sin(age * 0.08f) - 0.45f * warn + 0.12f * warn * Mth.sin(age * 0.9f);
        head.yRot += 0.1f * Mth.sin(age * 0.05f) * (1 - warn);
        for (int i = 0; i < 3; i++) {
            float qL = p + (i % 2 == 0 ? 0 : Mth.PI), qR = p + (i % 2 == 0 ? Mth.PI : 0);
            legL[i].yRot += 0.5f * a * Mth.sin(qL);
            legR[i].yRot += 0.5f * a * Mth.sin(qR);
            legL[i].zRot += 0.25f * a * Math.max(0, Mth.cos(qL));
            legR[i].zRot -= 0.25f * a * Math.max(0, Mth.cos(qR));
        }
    }
}
```

<a id="starhaven:ember_ray"></a>

### starhaven:ember_ray

Ember Ray — animator `EmberRay` (`src/main/java/com/starhaven/client/obsidian/ObsidianAnimations.java`). Ember Ray: slow, deep wingbeats with the tips trailing; the whip tail follows.

Inputs: idleBeat 0.06, beat 0.18 rad/tick; turn rate 4 deg/tick; display = graze; rest = unused.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=4 (disc, head, horn, horn_2)
  wing_left  pivot=[4, 0, -1] abs=[4, -3, -1]  boxes=1 (wing)
    wing_left_tip  pivot=[11, 0, 0] abs=[15, -3, -1]  boxes=1 (wing_tip)
  wing_right  pivot=[-4, 0, -1] abs=[-4, -3, -1]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-11, 0, 0] abs=[-15, -3, -1]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 7] abs=[0, -3, 7]  boxes=1 (tail)
    tail_2  pivot=[0, 0, 7] abs=[0, -3, 14]  boxes=1 (tail_end)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [4, -3, -1] | zRot | locomotion |
| `wing_left_tip` | [15, -3, -1] | zRot | locomotion |
| `wing_right` | [-4, -3, -1] | zRot | locomotion |
| `wing_right_tip` | [-15, -3, -1] | zRot | locomotion |
| `tail_1` | [0, -3, 7] | yRot | locomotion |
| `tail_2` | [0, -3, 14] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (2*pi/idleBeat) |
| `fly` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class EmberRay implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public EmberRay(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = 0.22f + 0.1f * Math.min(1, amount(e, partial));
        float w = a * Mth.sin(p), tip = 1.3f * a * Mth.sin(p - 0.7f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.15f * Mth.sin(p * 0.5f - 1.0f);
        tail2.yRot += 0.3f * Mth.sin(p * 0.5f - 1.8f);
    }
}
```

## Wildlife: Nyx system (Noctis, Glacius, Umbra) — 7 species

<a id="starhaven:lumenfly"></a>

### starhaven:lumenfly

Lumenfly — animator `Lumenfly` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Lumenfly: a fast wing buzz, a bobbing lantern, twitching antennae.

Inputs: idleBeat 0.25, beat 0.9 rad/tick; turn rate 14 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.2 rad/tick = 31, 0.3 rad/tick = 21, 1.6 rad/tick = 4.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (thorax, head)
  abdomen  pivot=[0, 0, 1.5] abs=[0, -3, 1.5] rest-rot(deg)=[10, 0, 0]  boxes=1 (lantern)
  wing_left  pivot=[1, -1, -0.5] abs=[1, -4, -0.5] rest-rot(deg)=[0, 0, -10]  boxes=1 (wing)
  antenna_left  pivot=[0.4, -0.5, -2.8] abs=[0.4, -3.5, -2.8] rest-rot(deg)=[-40, -20, 0]  boxes=1 (antenna)
  wing_right  pivot=[-1, -1, -0.5] abs=[-1, -4, -0.5] rest-rot(deg)=[0, 0, 10]  boxes=1 (wing_2)
  antenna_right  pivot=[-0.4, -0.5, -2.8] abs=[-0.4, -3.5, -2.8] rest-rot(deg)=[-40, 20, 0]  boxes=1 (antenna_2)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -3, 1.5] | xRot | idle |
| `wing_left` | [1, -4, -0.5] | zRot | idle |
| `antenna_left` | [0.4, -3.5, -2.8] | xRot | idle |
| `wing_right` | [-1, -4, -0.5] | zRot | idle |
| `antenna_right` | [-0.4, -3.5, -2.8] | xRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.90)) |
| `fly_fast` | `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Lumenfly implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, abdomen, antL, antR;

    public Lumenfly(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        abdomen = body.getChild("abdomen");
        antL = body.getChild("antenna_left");
        antR = body.getChild("antenna_right");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float buzz = Mth.sin(age * 1.6f);
        wingL.zRot += 0.7f * buzz;
        wingR.zRot -= 0.7f * buzz;
        abdomen.xRot += 0.12f * Mth.sin(age * 0.2f);
        antL.xRot += 0.1f * Mth.sin(age * 0.3f);
        antR.xRot += 0.1f * Mth.sin(age * 0.3f + 1);
    }
}
```

<a id="starhaven:duskhorn"></a>

### starhaven:duskhorn

Duskhorn — animator `Duskhorn` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Duskhorn: a diagonal walking gait on long legs; the neck drops to graze (display).

Inputs: idleBeat 0.03, beat 0.55 rad/tick; turn rate 10 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -18, 0] abs=[0, -18, 0]  boxes=2 (torso, belly)
  neck  pivot=[0, -2, -7] abs=[0, -20, -7] rest-rot(deg)=[-38, 0, 0]  boxes=1 (neck_skin)
    head  pivot=[0, 0, -8] abs=[0, -20, -15] rest-rot(deg)=[60, 0, 0]  boxes=2 (skull, muzzle)
      horn_left  pivot=[1.5, -2.5, -2] abs=[1.5, -22.5, -17] rest-rot(deg)=[55, 0, -14]  boxes=1 (horn)
      ear_left  pivot=[2.5, -1.5, -1] abs=[2.5, -21.5, -16] rest-rot(deg)=[0, 0, -50]  boxes=1 (ear)
      horn_right  pivot=[-1.5, -2.5, -2] abs=[-1.5, -22.5, -17] rest-rot(deg)=[55, 0, 14]  boxes=1 (horn_2)
      ear_right  pivot=[-2.5, -1.5, -1] abs=[-2.5, -21.5, -16] rest-rot(deg)=[0, 0, 50]  boxes=1 (ear_2)
  leg_l0  pivot=[2.5, 4, -6] abs=[2.5, -14, -6]  boxes=1 (thigh)
    shin_l0  pivot=[0, 7, 0] abs=[2.5, -7, -6]  boxes=1 (shin)
  leg_r0  pivot=[-2.5, 4, -6] abs=[-2.5, -14, -6]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 7, 0] abs=[-2.5, -7, -6]  boxes=1 (shin_2)
  leg_l1  pivot=[2.5, 4, 6] abs=[2.5, -14, 6]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 7, 0] abs=[2.5, -7, 6]  boxes=1 (shin_3)
  leg_r1  pivot=[-2.5, 4, 6] abs=[-2.5, -14, 6]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 7, 0] abs=[-2.5, -7, 6]  boxes=1 (shin_4)
  tail  pivot=[0, -2, 8] abs=[0, -20, 8] rest-rot(deg)=[-30, 0, 0]  boxes=1 (tail_skin)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `neck` | [0, -20, -7] | xRot | display, idle |
| `head` | [0, -20, -15] | xRot | display |
| `leg_l0` | [2.5, -14, -6] | xRot | locomotion |
| `shin_l0` | [2.5, -7, -6] | xRot | locomotion |
| `leg_r0` | [-2.5, -14, -6] | xRot | locomotion |
| `shin_r0` | [-2.5, -7, -6] | xRot | locomotion |
| `leg_l1` | [2.5, -14, 6] | xRot | locomotion |
| `shin_l1` | [2.5, -7, 6] | xRot | locomotion |
| `leg_r1` | [-2.5, -14, 6] | xRot | locomotion |
| `shin_r1` | [-2.5, -7, 6] | xRot | locomotion |
| `tail` | [0, -20, 8] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `neck`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 11 ticks at amount 1 (2*pi/(0.03+0.55)) |
| `run` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head`, `neck` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head`, `neck` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Duskhorn implements CreatureModel.Animator {
    private final ModelPart neck, head, tail;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], shinL = new ModelPart[2], shinR = new ModelPart[2];

    public Duskhorn(ModelPart root) {
        ModelPart body = root.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        neck.xRot += 0.05f * Mth.sin(age * 0.05f) + 0.9f * graze;
        head.xRot += 0.35f * graze;
        tail.yRot += 0.3f * Mth.sin(age * 0.08f);
        for (int i = 0; i < 2; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].xRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.45f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.35f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.35f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

<a id="starhaven:gloomstalker"></a>

### starhaven:gloomstalker

Gloomstalker — animator `Gloomstalker` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Gloomstalker: a splayed tripod gait; the warning (display) raises and spreads the frill and shakes the rattle.

Inputs: idleBeat 0.04, beat 0.7 rad/tick; turn rate 12 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.06 rad/tick = 105, 1.5 rad/tick = 4.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -7, 0] abs=[0, -7, 0]  boxes=5 (torso, plate, plate_2, plate_3, plate_4)
  head  pivot=[0, 0, -7] abs=[0, -7, -7]  boxes=2 (skull, jaw)
  frill  pivot=[0, -2, -5] abs=[0, -9, -5] rest-rot(deg)=[-75, 0, 0]  boxes=1 (frill_fan)
  leg_l0  pivot=[4, 1, -5] abs=[4, -6, -5] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper)
    foot_l0  pivot=[4, 0, 0] abs=[8, -6, -5] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot)
  leg_r0  pivot=[-4, 1, -5] abs=[-4, -6, -5] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_2)
    foot_r0  pivot=[-4, 0, 0] abs=[-8, -6, -5] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_2)
  leg_l1  pivot=[4, 1, 0] abs=[4, -6, 0] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper_3)
    foot_l1  pivot=[4, 0, 0] abs=[8, -6, 0] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot_3)
  leg_r1  pivot=[-4, 1, 0] abs=[-4, -6, 0] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_4)
    foot_r1  pivot=[-4, 0, 0] abs=[-8, -6, 0] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_4)
  leg_l2  pivot=[4, 1, 5] abs=[4, -6, 5] rest-rot(deg)=[0, 0, 30]  boxes=1 (upper_5)
    foot_l2  pivot=[4, 0, 0] abs=[8, -6, 5] rest-rot(deg)=[0, 0, -30]  boxes=1 (foot_5)
  leg_r2  pivot=[-4, 1, 5] abs=[-4, -6, 5] rest-rot(deg)=[0, 0, -30]  boxes=1 (upper_6)
    foot_r2  pivot=[-4, 0, 0] abs=[-8, -6, 5] rest-rot(deg)=[0, 0, 30]  boxes=1 (foot_6)
  tail_1  pivot=[0, 0, 7] abs=[0, -7, 7] rest-rot(deg)=[10, 0, 0]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 6] abs=[0, -7, 13] rest-rot(deg)=[25, 0, 0]  boxes=1 (rattle)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -7, -7] | xRot, yRot | display, idle |
| `frill` | [0, -9, -5] | xRot | display |
| `leg_l0` | [4, -6, -5] | yRot | locomotion |
| `leg_r0` | [-4, -6, -5] | yRot | locomotion |
| `leg_l1` | [4, -6, 0] | yRot | locomotion |
| `leg_r1` | [-4, -6, 0] | yRot | locomotion |
| `leg_l2` | [4, -6, 5] | yRot | locomotion |
| `leg_r2` | [-4, -6, 5] | yRot | locomotion |
| `tail_1` | [0, -7, 7] | xRot, yRot | display, idle |
| `tail_2` | [0, -7, 13] | xRot, yRot | display, idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.04+0.70)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `frill`, `head`, `tail_1`, `tail_2` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `frill`, `head`, `tail_1`, `tail_2` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Gloomstalker implements CreatureModel.Animator {
    private final ModelPart head, frill, tail1, tail2;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public Gloomstalker(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        frill = body.getChild("frill");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), warn = display(e, partial);
        frill.xRot -= 1.25f * warn;
        head.xRot -= 0.2f * warn;
        head.yRot += 0.1f * Mth.sin(age * 0.05f);
        tail1.xRot += 0.3f * warn;
        tail1.yRot += 0.15f * Mth.sin(age * 0.06f);
        tail2.xRot += 0.2f * warn;
        tail2.yRot += 0.25f * warn * Mth.sin(age * 1.5f) + 0.2f * Mth.sin(age * 0.06f - 0.5f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.5f * a * Mth.sin(p + offR);
        }
    }
}
```

<a id="starhaven:nocturne"></a>

### starhaven:nocturne

Nocturne — animator `Nocturne` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Nocturne: the bell pulses (thrust follows the pulse), the veils flare with it, the arms trail and sway.

Inputs: idleBeat 0.03, beat 0.06 rad/tick; turn rate 2 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.03 rad/tick = 209, 0.04 rad/tick = 157.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -32, 0] abs=[0, -32, 0]  boxes=4 (bell, dome, crown, core)
  veil_0  pivot=[0, 5, 15] abs=[0, -27, 15]  boxes=1 (sheet)
  veil_1  pivot=[10.61, 5, 10.61] abs=[10.61, -27, 10.61] rest-rot(deg)=[0, 45, 0]  boxes=1 (sheet_2)
  veil_2  pivot=[15, 5, 0] abs=[15, -27, 0] rest-rot(deg)=[0, 90, 0]  boxes=1 (sheet_3)
  veil_3  pivot=[10.61, 5, -10.61] abs=[10.61, -27, -10.61] rest-rot(deg)=[0, 135, 0]  boxes=1 (sheet_4)
  veil_4  pivot=[0, 5, -15] abs=[0, -27, -15] rest-rot(deg)=[0, 180, 0]  boxes=1 (sheet_5)
  veil_5  pivot=[-10.61, 5, -10.61] abs=[-10.61, -27, -10.61] rest-rot(deg)=[0, 225, 0]  boxes=1 (sheet_6)
  veil_6  pivot=[-15, 5, 0] abs=[-15, -27, 0] rest-rot(deg)=[0, 270, 0]  boxes=1 (sheet_7)
  veil_7  pivot=[-10.61, 5, 10.61] abs=[-10.61, -27, 10.61] rest-rot(deg)=[0, 315, 0]  boxes=1 (sheet_8)
  arm_0  pivot=[4, 5, 4] abs=[4, -27, 4]  boxes=1 (strand)
  arm_1  pivot=[-4, 5, 4] abs=[-4, -27, 4]  boxes=1 (strand_2)
  arm_2  pivot=[4, 5, -4] abs=[4, -27, -4]  boxes=1 (strand_3)
  arm_3  pivot=[-4, 5, -4] abs=[-4, -27, -4]  boxes=1 (strand_4)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `body` | [0, -32, 0] | xScale, yScale | locomotion |
| `arm_0` | [4, -27, 4] | xRot, zRot | idle |
| `arm_1` | [-4, -27, 4] | xRot, zRot | idle |
| `arm_2` | [4, -27, -4] | xRot, zRot | idle |
| `arm_3` | [-4, -27, -4] | xRot, zRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `arm_0`, `arm_1`, `arm_2`, `arm_3`, `body` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `fly` | `body` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 70 ticks at amount 1 (2*pi/(0.03+0.06)) |
| `fly_fast` | `body` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 62 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Nocturne implements CreatureModel.Animator {
    private final ModelPart body;
    private final ModelPart[] veils = new ModelPart[8], arms = new ModelPart[4];

    public Nocturne(ModelPart root) {
        body = root.getChild("body");
        for (int k = 0; k < 8; k++) veils[k] = body.getChild("veil_" + k);
        for (int k = 0; k < 4; k++) arms[k] = body.getChild("arm_" + k);
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float pulse = Mth.sin(phase(e, partial));
        body.xScale = body.zScale = 1 - 0.04f * pulse;
        body.yScale = 1 + 0.03f * pulse;
        for (ModelPart v : veils) v.xRot -= 0.15f + 0.25f * pulse;
        for (int k = 0; k < 4; k++) {
            arms[k].xRot += 0.1f * Mth.sin(age * 0.04f + k);
            arms[k].zRot += 0.08f * Mth.cos(age * 0.03f + k);
        }
    }
}
```

<a id="starhaven:rimeback"></a>

### starhaven:rimeback

Rimeback — animator `Rimeback` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Rimeback: a steady four-legged walk; the head drops to scrape for lichen (display).

Inputs: idleBeat 0.03, beat 0.45 rad/tick; turn rate 9 deg/tick; display = graze; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.1 rad/tick = 63.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -15, 0] abs=[0, -15, 0]  boxes=6 (torso, fringe, spine, spine_2, spine_3, spine_4)
  head  pivot=[0, -1, -9] abs=[0, -16, -9] rest-rot(deg)=[-25, 0, 0]  boxes=3 (skull, muzzle, forelock)
    horn_left  pivot=[3, -2, -3] abs=[3, -18, -12] rest-rot(deg)=[0, 0, 20]  boxes=1 (horn)
    horn_right  pivot=[-3, -2, -3] abs=[-3, -18, -12] rest-rot(deg)=[0, 0, -20]  boxes=1 (horn_2)
  leg_l0  pivot=[3.2, 5, -6] abs=[3.2, -10, -6]  boxes=1 (thigh)
    shin_l0  pivot=[0, 5, 0] abs=[3.2, -5, -6]  boxes=1 (shin)
  leg_r0  pivot=[-3.2, 5, -6] abs=[-3.2, -10, -6]  boxes=1 (thigh_2)
    shin_r0  pivot=[0, 5, 0] abs=[-3.2, -5, -6]  boxes=1 (shin_2)
  leg_l1  pivot=[3.2, 5, 6] abs=[3.2, -10, 6]  boxes=1 (thigh_3)
    shin_l1  pivot=[0, 5, 0] abs=[3.2, -5, 6]  boxes=1 (shin_3)
  leg_r1  pivot=[-3.2, 5, 6] abs=[-3.2, -10, 6]  boxes=1 (thigh_4)
    shin_r1  pivot=[0, 5, 0] abs=[-3.2, -5, 6]  boxes=1 (shin_4)
  tail  pivot=[0, -2, 9] abs=[0, -17, 9] rest-rot(deg)=[-40, 0, 0]  boxes=1 (tail_tuft)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `head` | [0, -16, -9] | xRot | display, idle |
| `leg_l0` | [3.2, -10, -6] | xRot | locomotion |
| `shin_l0` | [3.2, -5, -6] | xRot | locomotion |
| `leg_r0` | [-3.2, -10, -6] | xRot | locomotion |
| `shin_r0` | [-3.2, -5, -6] | xRot | locomotion |
| `leg_l1` | [3.2, -10, 6] | xRot | locomotion |
| `shin_l1` | [3.2, -5, 6] | xRot | locomotion |
| `leg_r1` | [-3.2, -10, 6] | xRot | locomotion |
| `shin_r1` | [-3.2, -5, 6] | xRot | locomotion |
| `tail` | [0, -17, 9] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Rimeback implements CreatureModel.Animator {
    private final ModelPart head, tail;
    private final ModelPart[] legL = new ModelPart[2], legR = new ModelPart[2], shinL = new ModelPart[2], shinR = new ModelPart[2];

    public Rimeback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        tail = body.getChild("tail");
        for (int i = 0; i < 2; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), graze = display(e, partial);
        head.xRot += 0.6f * graze + 0.05f * Mth.sin(age * 0.05f);
        tail.yRot += 0.3f * Mth.sin(age * 0.1f);
        for (int i = 0; i < 2; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].xRot += 0.5f * a * Mth.sin(p + offL);
            legR[i].xRot += 0.5f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.4f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```

<a id="starhaven:icewisp"></a>

### starhaven:icewisp

Icewisp — animator `Icewisp` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Icewisp: fluttering fin-wings, a swaying crest and streamer.

Inputs: idleBeat 0.2, beat 0.8 rad/tick; turn rate 12 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.2 rad/tick = 31, 0.25 rad/tick = 25, 0.3 rad/tick = 21, 0.9 rad/tick = 7.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3.5, 0] abs=[0, -3.5, 0]  boxes=2 (shell, core)
  fin_left  pivot=[2, 0, 0] abs=[2, -3.5, 0]  boxes=1 (fin)
  fin_right  pivot=[-2, 0, 0] abs=[-2, -3.5, 0]  boxes=1 (fin_2)
  fin_top  pivot=[0, -2, 0] abs=[0, -5.5, 0]  boxes=1 (crest)
  streamer  pivot=[0, 0, 2] abs=[0, -3.5, 2]  boxes=1 (tail)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `fin_left` | [2, -3.5, 0] | zRot | idle |
| `fin_right` | [-2, -3.5, 0] | zRot | idle |
| `fin_top` | [0, -5.5, 0] | yRot | idle |
| `streamer` | [0, -3.5, 2] | xRot, yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `fin_left`, `fin_right`, `fin_top`, `streamer` | always (no movement); swimPhase advances at idleBeat 0.20 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 31 ticks) |
| `fly` | `fin_left`, `fin_right`, `fin_top`, `streamer` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.20+0.80)) |
| `fly_fast` | `fin_left`, `fin_right`, `fin_top`, `streamer` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Icewisp implements CreatureModel.Animator {
    private final ModelPart finL, finR, finTop, streamer;

    public Icewisp(ModelPart root) {
        ModelPart body = root.getChild("body");
        finL = body.getChild("fin_left");
        finR = body.getChild("fin_right");
        finTop = body.getChild("fin_top");
        streamer = body.getChild("streamer");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float f = Mth.sin(age * 0.9f);
        finL.zRot += 0.6f * f;
        finR.zRot -= 0.6f * f;
        finTop.yRot += 0.2f * Mth.sin(age * 0.3f);
        streamer.xRot += 0.15f * Mth.sin(age * 0.25f);
        streamer.yRot += 0.25f * Mth.sin(age * 0.2f);
    }
}
```

<a id="starhaven:voidskate"></a>

### starhaven:voidskate

Voidskate — animator `Voidskate` (`src/main/java/com/starhaven/client/nyx/NyxCreatures.java`). Voidskate: slow undulating wingbeats (the tips lag), a whip tail.

Inputs: idleBeat 0.08, beat 0.3 rad/tick; turn rate 6 deg/tick; display = feed; rest = unused.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -3, 0] abs=[0, -3, 0]  boxes=2 (disc, snout)
  wing_left  pivot=[3, 0, 0] abs=[3, -3, 0]  boxes=1 (wing)
    wing_left_tip  pivot=[7, 0, 0] abs=[10, -3, 0]  boxes=1 (wing_tip)
  wing_right  pivot=[-3, 0, 0] abs=[-3, -3, 0]  boxes=1 (wing_2)
    wing_right_tip  pivot=[-7, 0, 0] abs=[-10, -3, 0]  boxes=1 (wing_tip_2)
  tail_1  pivot=[0, 0, 6] abs=[0, -3, 6]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 8] abs=[0, -3, 14]  boxes=1 (tail_b)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `wing_left` | [3, -3, 0] | zRot | locomotion |
| `wing_left_tip` | [10, -3, 0] | zRot | locomotion |
| `wing_right` | [-3, -3, 0] | zRot | locomotion |
| `wing_right_tip` | [-10, -3, 0] | zRot | locomotion |
| `tail_1` | [0, -3, 6] | yRot | idle |
| `tail_2` | [0, -3, 14] | yRot | idle |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `fly_fast` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | (none today: a new pose; choose the groups) | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Voidskate implements CreatureModel.Animator {
    private final ModelPart wingL, wingR, tipL, tipR, tail1, tail2;

    public Voidskate(ModelPart root) {
        ModelPart body = root.getChild("body");
        wingL = body.getChild("wing_left");
        wingR = body.getChild("wing_right");
        tipL = wingL.getChild("wing_left_tip");
        tipR = wingR.getChild("wing_right_tip");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial);
        float w = 0.25f * Mth.sin(p), tip = 0.4f * Mth.sin(p - 0.8f);
        wingL.zRot += w;
        wingR.zRot -= w;
        tipL.zRot += tip;
        tipR.zRot -= tip;
        tail1.yRot += 0.2f * Mth.sin(age * 0.08f);
        tail2.yRot += 0.35f * Mth.sin(age * 0.08f - 0.7f);
    }
}
```

## Wildlife: Stage 7F hunters (Infernum, Umbra) — 2 species

<a id="starhaven:scorchback"></a>

### starhaven:scorchback

Scorchback — animator `Scorchback` (`src/main/java/com/starhaven/client/wildlife/WildlifeCreatures.java`). Scorchback: a tripod gait; hunting raises the crest, drops the jaw on the glowing maw and lowers the head.

Inputs: idleBeat 0.04, beat 0.8 rad/tick; turn rate 12 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.05 rad/tick = 126, 0.07 rad/tick = 90.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -8, 0] abs=[0, -8, 0]  boxes=5 (torso, plate_0, plate_1, plate_2, plate_3)
  crest  pivot=[0, -4, -6] abs=[0, -12, -6] rest-rot(deg)=[-72, 0, 0]  boxes=1 (spines)
  head  pivot=[0, 0, -8] abs=[0, -8, -8]  boxes=2 (skull, snout)
    jaw  pivot=[0, 1.5, -1] abs=[0, -6.5, -9]  boxes=1 (jaw_box)
  leg_l0  pivot=[4.5, 2, -5] abs=[4.5, -6, -5]  boxes=1 (upper)
    foot_l0  pivot=[3, 0, 0] abs=[7.5, -6, -5]  boxes=1 (foot)
  leg_r0  pivot=[-4.5, 2, -5] abs=[-4.5, -6, -5]  boxes=1 (upper_2)
    foot_r0  pivot=[-3, 0, 0] abs=[-7.5, -6, -5]  boxes=1 (foot_2)
  leg_l1  pivot=[4.5, 2, 0] abs=[4.5, -6, 0]  boxes=1 (upper_3)
    foot_l1  pivot=[3, 0, 0] abs=[7.5, -6, 0]  boxes=1 (foot_3)
  leg_r1  pivot=[-4.5, 2, 0] abs=[-4.5, -6, 0]  boxes=1 (upper_4)
    foot_r1  pivot=[-3, 0, 0] abs=[-7.5, -6, 0]  boxes=1 (foot_4)
  leg_l2  pivot=[4.5, 2, 5] abs=[4.5, -6, 5]  boxes=1 (upper_5)
    foot_l2  pivot=[3, 0, 0] abs=[7.5, -6, 5]  boxes=1 (foot_5)
  leg_r2  pivot=[-4.5, 2, 5] abs=[-4.5, -6, 5]  boxes=1 (upper_6)
    foot_r2  pivot=[-3, 0, 0] abs=[-7.5, -6, 5]  boxes=1 (foot_6)
  tail_1  pivot=[0, 0, 8] abs=[0, -8, 8] rest-rot(deg)=[12, 0, 0]  boxes=1 (tail_a)
    tail_2  pivot=[0, 0, 7] abs=[0, -8, 15] rest-rot(deg)=[10, 0, 0]  boxes=1 (tail_b)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `crest` | [0, -12, -6] | xRot | display |
| `head` | [0, -8, -8] | xRot, yRot | display, idle |
| `jaw` | [0, -6.5, -9] | xRot | display, idle |
| `leg_l0` | [4.5, -6, -5] | yRot | locomotion |
| `leg_r0` | [-4.5, -6, -5] | yRot | locomotion |
| `leg_l1` | [4.5, -6, 0] | yRot | locomotion |
| `leg_r1` | [-4.5, -6, 0] | yRot | locomotion |
| `leg_l2` | [4.5, -6, 5] | yRot | locomotion |
| `leg_r2` | [-4.5, -6, 5] | yRot | locomotion |
| `tail_1` | [0, -8, 8] | xRot, yRot | display, locomotion |
| `tail_2` | [0, -8, 15] | yRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `head`, `jaw`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.80)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `crest`, `head`, `jaw`, `tail_1` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `crest`, `head`, `jaw`, `tail_1` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Scorchback implements CreatureModel.Animator {
    private final ModelPart head, jaw, crest, tail1, tail2;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3];

    public Scorchback(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        jaw = head.getChild("jaw");
        crest = body.getChild("crest");
        tail1 = body.getChild("tail_1");
        tail2 = tail1.getChild("tail_2");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), hunt = display(e, partial);
        crest.xRot -= 1.1f * hunt;
        jaw.xRot += 0.55f * hunt + 0.05f * Mth.sin(age * 0.07f);
        head.xRot += 0.15f * hunt;
        head.yRot += 0.08f * Mth.sin(age * 0.05f);
        tail1.xRot += 0.1f * hunt;
        tail1.yRot += 0.2f * Mth.sin(p * 0.5f);
        tail2.yRot += 0.3f * Mth.sin(p * 0.5f - 0.6f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.45f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.45f * a * Mth.sin(p + offR);
        }
    }
}
```

<a id="starhaven:riftcrawler"></a>

### starhaven:riftcrawler

Riftcrawler — animator `Riftcrawler` (`src/main/java/com/starhaven/client/wildlife/WildlifeCreatures.java`). Riftcrawler: long legs swing and lift; to strike it raises its forelimbs and opens the blades.

Inputs: idleBeat 0.04, beat 0.9 rad/tick; turn rate 14 deg/tick; display = hunt; rest = unused.
Age-driven sways (period in ticks): 0.08 rad/tick = 79.

**Part tree** (pivot relative to parent, abs = model space in px; x = left, -y = up, y = 0 feet, -z = forward):

```
body  pivot=[0, -10, 0] abs=[0, -10, 0]  boxes=1 (thorax)
  abdomen  pivot=[0, -0.5, 5] abs=[0, -10.5, 5] rest-rot(deg)=[15, 0, 0]  boxes=1 (abdomen_box)
  head  pivot=[0, 0, -5] abs=[0, -10, -5]  boxes=2 (head_box, mandibles)
  arm_left  pivot=[2.2, 1, -4] abs=[2.2, -9, -4] rest-rot(deg)=[40, 0, 0]  boxes=1 (arm_box)
    blade_left  pivot=[0, 0, -6] abs=[2.2, -9, -10] rest-rot(deg)=[-150, 0, 0]  boxes=1 (blade_box)
  arm_right  pivot=[-2.2, 1, -4] abs=[-2.2, -9, -4] rest-rot(deg)=[40, 0, 0]  boxes=1 (arm_box_2)
    blade_right  pivot=[0, 0, -6] abs=[-2.2, -9, -10] rest-rot(deg)=[-150, 0, 0]  boxes=1 (blade_box_2)
  leg_l0  pivot=[3, 0, -3] abs=[3, -10, -3]  boxes=1 (upper)
    shin_l0  pivot=[6, 0, 0] abs=[9, -10, -3]  boxes=1 (shin)
  leg_r0  pivot=[-3, 0, -3] abs=[-3, -10, -3]  boxes=1 (upper_2)
    shin_r0  pivot=[-6, 0, 0] abs=[-9, -10, -3]  boxes=1 (shin_2)
  leg_l1  pivot=[3, 0, 0.5] abs=[3, -10, 0.5]  boxes=1 (upper_3)
    shin_l1  pivot=[6, 0, 0] abs=[9, -10, 0.5]  boxes=1 (shin_3)
  leg_r1  pivot=[-3, 0, 0.5] abs=[-3, -10, 0.5]  boxes=1 (upper_4)
    shin_r1  pivot=[-6, 0, 0] abs=[-9, -10, 0.5]  boxes=1 (shin_4)
  leg_l2  pivot=[3, 0, 4] abs=[3, -10, 4]  boxes=1 (upper_5)
    shin_l2  pivot=[6, 0, 0] abs=[9, -10, 4]  boxes=1 (shin_5)
  leg_r2  pivot=[-3, 0, 4] abs=[-3, -10, 4]  boxes=1 (upper_6)
    shin_r2  pivot=[-6, 0, 0] abs=[-9, -10, 4]  boxes=1 (shin_6)
```

| Group | Abs pivot (px) | Axes animated | Driven by |
|---|---|---|---|
| `abdomen` | [0, -10.5, 5] | xRot | idle |
| `head` | [0, -10, -5] | xRot | display |
| `arm_left` | [2.2, -9, -4] | xRot | display |
| `blade_left` | [2.2, -9, -10] | xRot | display |
| `arm_right` | [-2.2, -9, -4] | xRot | display |
| `blade_right` | [-2.2, -9, -10] | xRot | display |
| `leg_l0` | [3, -10, -3] | yRot | locomotion |
| `shin_l0` | [9, -10, -3] | xRot | locomotion |
| `leg_r0` | [-3, -10, -3] | yRot | locomotion |
| `shin_r0` | [-9, -10, -3] | xRot | locomotion |
| `leg_l1` | [3, -10, 0.5] | yRot | locomotion |
| `shin_l1` | [9, -10, 0.5] | xRot | locomotion |
| `leg_r1` | [-3, -10, 0.5] | yRot | locomotion |
| `shin_r1` | [-9, -10, 0.5] | xRot | locomotion |
| `leg_l2` | [3, -10, 4] | yRot | locomotion |
| `shin_l2` | [9, -10, 4] | xRot | locomotion |
| `leg_r2` | [-3, -10, 4] | yRot | locomotion |
| `shin_r2` | [-9, -10, 4] | xRot | locomotion |

| Clip | Groups | Trigger | Loop | Duration |
|---|---|---|---|---|
| `idle` | `abdomen`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.90)) |
| `run` | `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | `arm_left`, `arm_right`, `blade_left`, `blade_right`, `head` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | `arm_left`, `arm_right`, `blade_left`, `blade_right`, `head` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | (author's choice) | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | (author's choice) | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

Current formulas (radians added to the rest pose each frame; authoritative):

```java
public static final class Riftcrawler implements CreatureModel.Animator {
    private final ModelPart head, abdomen, armL, armR, bladeL, bladeR;
    private final ModelPart[] legL = new ModelPart[3], legR = new ModelPart[3], shinL = new ModelPart[3], shinR = new ModelPart[3];

    public Riftcrawler(ModelPart root) {
        ModelPart body = root.getChild("body");
        head = body.getChild("head");
        abdomen = body.getChild("abdomen");
        armL = body.getChild("arm_left");
        armR = body.getChild("arm_right");
        bladeL = armL.getChild("blade_left");
        bladeR = armR.getChild("blade_right");
        for (int i = 0; i < 3; i++) {
            legL[i] = body.getChild("leg_l" + i);
            legR[i] = body.getChild("leg_r" + i);
            shinL[i] = legL[i].getChild("shin_l" + i);
            shinR[i] = legR[i].getChild("shin_r" + i);
        }
    }

    @Override
    public void animate(Mob e, float partial, float age) {
        float p = phase(e, partial), a = Math.min(1, amount(e, partial)), strike = display(e, partial);
        armL.xRot -= 0.9f * strike;
        armR.xRot -= 0.9f * strike;
        bladeL.xRot -= 0.9f * strike;
        bladeR.xRot -= 0.9f * strike;
        head.xRot -= 0.15f * strike;
        abdomen.xRot += 0.08f * Mth.sin(age * 0.08f);
        for (int i = 0; i < 3; i++) {
            float offL = i % 2 == 0 ? 0 : Mth.PI, offR = i % 2 == 0 ? Mth.PI : 0;
            legL[i].yRot += 0.4f * a * Mth.sin(p + offL);
            legR[i].yRot += 0.4f * a * Mth.sin(p + offR);
            shinL[i].xRot -= 0.25f * a * Math.max(0, Mth.cos(p + offL));
            shinR[i].xRot -= 0.25f * a * Math.max(0, Mth.cos(p + offR));
        }
    }
}
```
