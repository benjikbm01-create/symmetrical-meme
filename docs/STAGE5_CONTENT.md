# Stage 5 content contract — The Frontier Update

Exact identifiers (namespace `starhaven`) added in Stage 5 (0.5.0-stage5). Same rules as the earlier contracts: these
ids are permanent (never renamed or removed; retired things stay registered). ✅ = registered and covered by a test.

## Retired
| id | what happened |
|---|---|
| emergency_beacon (item) | ✅ Recovery Beacon retired: id kept, hidden from the creative tab, no recipe. Using one salvages it into 4 iron, 2 redstone and 1 ender pearl (`message.starhaven.beacon_retired`). |

## Planetary power and industry (5A) — ✅
| id | kind | where it works |
|---|---|---|
| vent_generator | generator (facing, lit) | in water within 3 blocks of a hydrothermal vent (Europa): 35 E/t per vent, max 2 |
| geothermal_generator | generator | lava 1–4 blocks below (Venus, Vulkar): 25 E/t per lava block, max 3, ×1.4 on hot worlds |
| wind_turbine | generator | open sky + atmosphere: density, height, gusts, storms |
| geyser_tap | generator | on/beside an Enceladus geyser vent: buffers each eruption (~30 E/t per vent) |
| arc_furnace | process machine | 160 E/t: iridium ingot → 3 conductive alloy; 2 impact glass → photovoltaic wafer |
| regolith_processor | process machine + O₂ producer | 40 E/t: regolith → 60 O₂ (+ ilmenite every 8 loads) |
| atmospheric_collector | process machine | Venus/Titan, open sky: advanced polymer (+ sulfur on Venus) |
| cryo_condenser | process machine | frozen worlds (Europa, Titan, Enceladus): 2 alloy → superconductor; ×2 near a geyser |
| conductive_alloy, photovoltaic_wafer, advanced_polymer, superconductor, energy_cell | items | materials |
| upgrade_ion_drive | ship upgrade | journeys take 45 % less time (16 instead of 20 min for the interstellar jump) |

## Journeys, flight, ships, pads (5B) — ✅
| id | kind | notes |
|---|---|---|
| condor | entity (`SkylarkEntity` family) | Condor dropship: pilot + 5 passengers, 3,200 fuel, 18 cargo, 3 upgrade slots, needs a 7-wide pad; blueprint at the Shipyard Console after Vehicle Logistics |
| landing_pad, landing_pad_marking (facing), landing_light | blocks | decorative pad surface (registered pads are still Docking Ports) |
| survey_scanner | process machine | in orbit: one site of the world below per minute at 60 E/t, max 24 finds (discovery ids `survey_<dim>_<x>_<z>`) |
| ship_command | C2S payload | Stage 5: `takeoff` / `land` for local flight (G / L). Stage 7K: `maneuver` (G: ground maneuvering, set down, abort the countdown); local flight retired (DECISIONS 89) |
| elevator_ride | C2S payload | Elevator Pad ride request (server validates) |
| crews (`starhaven_crews`) | SavedData | crews, invitations, founder; shares `research_*` and `survey_*` discoveries |

Ship states appended (ordinals stable): `FLYING`, `DESCENDING`. Ship NBT added: `StateTicks`, `TransitFrom`,
`Departure`. Dock NBT added: owner, owner name, access (`PUBLIC`/`CREW`/`PRIVATE`; absent = public, ownerless).

## Habitat living (5E) — ✅
| id | kind | notes |
|---|---|---|
| habitat_elevator | block | Elevator Pad: jump = up, sneak = down to the next pad in the column (≤ 32 blocks) |
| space_ration | food item | nutrition 10, saturation 0.9, stacks of 16; from wheat, potato, carrot |

## Capstones: the road to Halcyon — ✅
| id | kind | notes |
|---|---|---|
| deep_space_relay | process machine | Saturn orbit only: 10 min at 150 E/t, then the server's relay is online for good (`SpaceData.RelayAligned`) |
| interstellar_nav_array | process machine | any orbit, relay online: 20 min at 200 E/t, teaches `research_interstellar_route` (crew-shared) |
| upgrade_interstellar_drive | ship upgrade (Wayfarer only) | required for the jump; −60 % interstellar fuel |
| advancements `deep_space_relay`, `interstellar_route` | advancements | under `saturn` |

Interstellar rules (`Planets.interstellar`, `Travel.routeProblem`): a Wayfarer with the Interstellar Drive, flown by a
pilot who knows the route; 20 min (16 with an Ion Drive); 40 ly; base transfer 2,400 fuel (Wayfarer with the drive:
1,536 orbit to orbit, so a full tank covers the round trip).

## The Halcyon system (5D) — ✅
Dimensions and sky profiles (`starhaven:<id>`, system `halcyon`): `halcyon_orbit`, `viridia` (breathable), `neridia`,
`aetheris`, `vulkar`. Biomes: `viridia_jungle`, `viridia_spore_hollows`, `viridia_highlands`, `neridia_isles`,
`neridia_reefs`, `neridia_deep`, `aetheris_skyreach`, `aetheris_crystal_drifts`, `vulkar_basalt_plains`,
`vulkar_ash_wastes`, `halcyon_orbit`. Density function types `halcyon_height`, `aetheris_islands`; features
`viridia_growth`, `neridia_growth`, `aetheris_growth`, `vulkar_growth`, `halcyon_probe_site`, `abyssal_nodules_ore`,
`aether_crystal_vein`, `rhenium_vein`; block tag `halcyon_plantable`; creative tab `starhaven:halcyon`; loot tables
`chests/halcyon_probe_<world>`; research `HALCYON_SURVEY` (sample: `survey_probe_log`).

| kind | ids |
|---|---|
| terrain/resource blocks | viridia_soil, viridia_loam, viridia_stone, sporewood, halcyon_planks, neridia_sand, neridia_basalt, reefstone, abyssal_nodules, methane_seep, skystone, aether_turf, aether_crystal_ore, vulkar_basalt, vulkar_ash, rhenium_ore |
| plants (19) | parasol_cap, glowfrond, sporebell, spirecane, sunpod_crop, threadleaf_crop · glowcoral, lantern_kelp, tidefan, brinebloom · windreed, skybell, driftvine, aether_moss · emberbloom, cinderbrush, ashcap, ember_moss |
| machine | tidal_generator (`EnvironmentGenerator` kind TIDAL) |
| items | sunpod_seeds, sunpod, threadleaf_seeds, threadleaf_fibre, abyssal_nodule, aether_crystal, raw_rhenium, rhenium_ingot, survey_probe_log |

## Everyday-resource ores (Stage 5 addition) — ✅
Each world has one or two ores of the ordinary kind set in its own host stone; they drop the vanilla item (silk touch
drops the block, fortune and explosion decay as vanilla), give vanilla's experience, need vanilla's pickaxe tier and
smelt like vanilla's ore blocks. Block + item ids (registered by `com.starhaven.world.WorldOres`; data from
`tools/data/vanilla_ores.py`); the placed/configured feature of each ore has the same id. Orbits have none.

| world | ores (block = item = feature id) | host stone | vein size × attempts per chunk, heights |
|---|---|---|---|
| moon | `moon_iron_ore`, `moon_copper_ore` | lunar_rock | 9×12 y −48..64; 10×10 y −32..72 |
| mars | `mars_copper_ore`, `mars_redstone_ore` | mars_rock | 10×12 y −32..96; 8×6 y −60..20 |
| mercury | `mercury_gold_ore`, `mercury_iron_ore` | mercury_rock | 9×3 y −60..32; 9×12 y −40..80 |
| venus | `venus_gold_ore`, `venus_redstone_ore` | venus_basalt | 9×3 y −60..40; 8×5 y −60..24 |
| asteroid_belt | `asteroid_diamond_ore`, `asteroid_gold_ore` | asteroid_rock (diamond), metallic_asteroid (gold) | 5×12, 9×30, y 10..230 (inside the asteroids) |
| europa | `europa_lapis_ore`, `europa_copper_ore` | vent_rock (sea floor, below y 24) | 7×3, 10×12, y −60..22 |
| titan | `titan_coal_ore` | titan_bedrock_ice | 17×10 y −40..100 |
| enceladus | `enceladus_emerald_ore` (rare) | enceladus_ice | 3×5 y −40..90 |
| viridia | `viridia_coal_ore`, `viridia_emerald_ore` (rare) | viridia_stone | 17×10 y −20..128; 3×8 y −16..160 |
| neridia | `neridia_lapis_ore`, `neridia_copper_ore` | neridia_basalt | 7×3 y −60..32; 10×12 y −60..60 |
| aetheris | `aetheris_diamond_ore` (rare) | skystone (inside the islands) | 5×10 y 40..170 |
| vulkar | `vulkar_gold_ore`, `vulkar_redstone_ore` | vulkar_basalt | 9×3 y −60..40; 8×5 y −60..24 |

Drops: iron → raw_iron, copper → raw_copper 2–5, gold → raw_gold, redstone → redstone 4–5, lapis → lapis_lazuli 4–9,
coal → coal, diamond → diamond, emerald → emerald. Tiers: coal any pickaxe; iron/copper/lapis `needs_stone_tool`;
gold/redstone/diamond/emerald `needs_iron_tool`. Tags (block and item): `c:ores`, `c:ores/<mineral>`,
`minecraft:<mineral>_ores`; blocks also `minecraft:mineable/pickaxe`. Recipes `<result>_from_{smelting,blasting}_<mineral>_world_ores`.
Creative tabs: each ore beside its host (Sol worlds in `starhaven:main`, Halcyon in `starhaven:halcyon`). Only newly
generated chunks get the ores; no saved data changed (`DataVersions.CURRENT` stays 4, no migration).

## Wildlife (5C Europa, 5E Halcyon) — ✅ (details `CREATURES.md`)
Entities (17): Europa — `frostglint`, `ventshell`, `lantern_bell`, `ribbonjaw`, `veilwhale`; Viridia — `mossback`,
`spore_crawler`, `parasol_glider`, `glowmoth`; Neridia — `reefdart`, `lantern_slug`, `deepwing`, `seep_crab`; Aetheris —
`cloudbell`, `shardwing`; Vulkar — `cinder_skink`, `ash_delver`. Scan discoveries `creature_<id>`. Sound events
`creature.<kit>.<event>` (the audio kit, `AUDIO.md`).

## Audio (folded-in Stage 4.5) — ✅ (details `AUDIO.md`)
56 new effect events, 10 music pools (`music.<situation>`), one `music.track.<name>` per track (31 tracks).

## Advancements (Stage 5)
`ls_sealed`, `ls_power`, `ls_water`, `ls_generator`, `ls_storage`, `ls_distributor`, `ls_reserve` (first-habitat
guide), `local_flight`, `orbital_survey`, `deep_space_relay`, `interstellar_route` (+ the Halcyon and creature
workstreams' own, listed in their sections).

## Data versions
No saved meaning changed in the parts above: every new NBT field has a safe default when absent, and enum values were
only appended. `DataVersions.CURRENT` stays 4. Older in-flight ships (Stage 4 `TRANSIT` without `TransitFrom`)
finish as an arrival on load, exactly as in Stage 4.
