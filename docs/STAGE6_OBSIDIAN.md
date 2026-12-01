# Stage 6F — the Obsidian system (Ferrus, Tempest, Infernum)

Workstream **Obsidian** of Stage 6 (`0.6.0-stage6`). Legend: ✅ implemented and covered by a test that ran for real
(numbers below), 🛠 planned / not done. Everything here is new; the only shared code touched is listed under
"Merge notes".

An ember-orange star (`Planets.OBSIDIAN_STAR`, id `obsidian`, ~87 ly from the Sun) with a staging orbit and three
dangerous, industrially valuable worlds. Survival needs preparation (suit modules, shelter discipline, power); permanent
infrastructure pays off (a Deep Drill on a lode, Lightning Harvesters with Storm Capacitors, a Fissure Tap).
Getting there: a Wayfarer with the Interstellar Drive and a pilot who knows `research_route_obsidian`
(`Travel.routeResearch`; how the route is learned is 6D's job — the tests grant nothing, they only check the id).

## Places ✅ (`obsidian.ObsidianPlanets`, listed in `Planets.ALL`)
| id | body | gravity | sunlight | hazards (Planet) | climb / descent fuel | notes |
|---|---|---|---|---|---|---|
| `obsidian_orbit` | ferrus | 0 | 150 | — | — | staging orbit; shares Ferrus' body (a ship that cannot dock comes down on Ferrus) |
| `ferrus` | ferrus | 1.35 g | 80 | COLD | 560 / 210 | heaviest climb outside Venus |
| `tempest` | tempest | 0.85 g | 35 | DARK | 340 / 160 | wind density 1.8 (+storms) |
| `infernum` | infernum | 1.1 g | 150 | HEAT | 400 / 190 | ultrawarm dimension |

In-system distances from the star: Infernum 72 M km, Ferrus 148 M km, Tempest 236 M km. Measured Skylark fuel
(GameTest): Ferrus climb 720 / descent 370, Tempest 500 / 320, Infernum 560 / 350 (orbit ↔ surface, incl. transfer).

## Worlds, biomes and terrain ✅
Terrain: `starhaven:obsidian_height` (2D column height, `ObsidianTerrain`, shapes FERRUS/TEMPEST/INFERNUM, cached per
column) + `starhaven:mars_solid`; caverns are plain JSON density combinators (an interpolated 3D noise bounded in
height). The origin of each world is flat within 20 blocks (landing).

| world | biomes | terrain | blocks |
|---|---|---|---|
| Ferrus | `ferrus_rust_dunes`, `ferrus_iron_mountains`, `ferrus_dark_plains` | iron-red dune seas, dark rocky plains with magnetite formations, massive ridged metal mountains (to ~y 190), deep ore caverns (y −56..66) | `rust_sand`, `ferrus_rock`, `ironstone`, `magnetite`, `ferrite_ore`, `ferrus_lode`, `ferrite_plating` |
| Tempest | `tempest_storm_plains`, `tempest_highlands`, `tempest_valleys` | open plains (~y 72) with conductive spires (10–28 tall), terraced storm highlands (+26..34), sheltered valleys cut to y 44 | `tempest_turf`, `tempest_stone`, `spire_rock`, `fulgurite` |
| Infernum | `infernum_volcanic_peaks`, `infernum_fissure_fields`, `infernum_ash_basins` | basalt lowlands, ash basins, immense ridged massifs with volcanic cones (to ~y 210), glowing fissure lines, basalt/obsidian columns, magma caverns (lava below y −24) | `infernum_basalt`, `pyroclast`, `magma_fissure` (no item, unbreakable, part of the world), `infernite_ore` |
| orbit | `obsidian_orbit` | empty space (`orbit_void`) | — |

Features (global order: ores → `<world>_growth` → `obsidian_salvage_site`): `ferrite_vein`, `infernite_vein`,
`ferrus_growth`, `tempest_growth`, `infernum_growth`, `obsidian_salvage_site`. Music borrowed (no new music):
`music.mars`, `music.mars_storm`, `music.vulkar`, `music.orbit`.

## Plants ✅ (3 per world)
Ferrus: `metal_lichen` (carpet crust on rock; grazer food), `rustcap`, `wireweed`. Tempest: `storm_grass`,
`static_bloom` (sparks while a storm is overhead), `ion_reed` (valleys). Infernum: `pyre_cap` (glows, only beside
fissures), `glass_thorn` (scratches when pushed through), `thermal_bloom` (beside fissures). All on the tag
`obsidian_plantable`.

## Ores ✅ (extended world-ore system; vanilla drops, fortune/silk, vanilla tiers; orbit has none)
| world | ores (block = item = feature id) | host | vein × count, heights |
|---|---|---|---|
| ferrus | `ferrus_iron_ore`, `ferrus_copper_ore`, `ferrus_gold_ore` | ferrus_rock | 10×22 y −60..140; 10×14 y −40..110; 9×6 y −60..30 |
| tempest | `tempest_redstone_ore`, `tempest_copper_ore` | tempest_stone | 8×12 y −60..60; 10×14 y −40..100 |
| infernum | `infernum_gold_ore`, `infernum_diamond_ore`, `infernum_redstone_ore` | infernum_basalt | 9×6 y −60..60; 5×6 y −60..0; 8×7 y −60..30 |

Abundance follows the worlds' identity (Ferrus the richest iron anywhere; Tempest redstone-rich; Infernum gold and
diamonds near the magma). Textures: each ore's original fleck pattern on its host (`generate_textures_ores.py`).
Own resources: `ferrite_ore` → `raw_ferrite` → `ferrite_ingot` (smelt/blast); `infernite_ore` → `raw_infernite` →
`infernite_ingot` (smelt 400 ticks / blast 200); `fulgurite` → 2–4 `fulgurite_shard`; `ferrus_lode` by hand → 2–4 raw
iron (+30 % raw ferrite), never itself (lodes stay where they are).

## Materials, components and their Stage 6 purpose ✅
| item | from | now (Fabricator, research) | intended Stage 6 use |
|---|---|---|---|
| `ferrite_ingot` | Ferrus ferrite | `ferrite_plating` ×8 (blast res. 1200), `structural_panel` ×6 per ingot, Deep Drill, Storm Capacitor | flagship hulls, construction yards |
| `ferrite_plating` (block) | ferrite + panel | big structural builds | flagship / yard structure |
| `fulgurite_shard` | Tempest fulgurite | Arc Coils, Storm Cells | — |
| `arc_coil` | fulgurite + copper + conductive alloy | Lightning Harvester | high-current ship systems |
| `storm_cell` | fulgurite + Energy Cell + redstone | Storm Capacitor (400,000 E), 2 Battery Banks per cell | flagship energy storage |
| `infernite_ingot` | Infernum infernite | Fissure Tap, Thermal Nozzle, Thermal Shielding | fusion-resistant structures |
| `thermal_nozzle` | infernite + ceramic | 3 Rocket Engines per nozzle | fusion propulsion |
| `suit_radiant_shield` | rhenium + ceramic + gold (**Halcyon Survey**: made before the trip) | Infernum radiant heat | — |

Research (samples in the salvage sites' recorders): `research_ferrus_metallurgy` (Mining Rig Log) → Deep Drill, Ferrite
Plating, panels; `research_storm_electrics` (Storm Station Log) → Arc Coil, Lightning Harvester, Storm Cell, Storm
Capacitor, Battery Banks; `research_thermal_engineering` (Thermal Probe Core) → Fissure Tap, Thermal Nozzle, Rocket
Engines, Thermal Shielding. Nothing from Obsidian is needed for Sol/Halcyon progress.

## Base advantages: the machines ✅
| id | rule | output |
|---|---|---|
| `deep_drill` (menu: ProcessScreen) | over a Ferrus lode (1–6 below, ≤ 2 sideways); 120 E/t; pauses unloaded | raw iron each cycle (200 progress, +1 per lode per tick, max 3 lodes), raw copper every 3rd, raw gold every 7th, raw ferrite every 10th; into a touching container or its 2 slots |
| `lightning_harvester` | a lightning rod / spire-rock / iron-bars / copper column (≤ 16) on top; **only strikes charge it** | +100,000 E per strike, stores 300,000; machines draw on it like a battery; passes charge into the grid's other batteries at ≤ 2,000 E/t while they have room (never charged by the grid; nothing is created) |
| `storm_capacitor` | battery | 400,000 E (charge shown in 4 segments) |
| `fissure_tap` | on/beside a magma fissure (3×3 below + 4 sides) | 90 E/t per fissure block, max 2 = 180 E/t (vs ≤ 105 for the best Geothermal Generator); 0 anywhere else |

Lightning also charges harvesters on any world where real lightning hits the rod (`ServerEntityEvents.ENTITY_LOAD`,
e.g. Earth thunderstorms).

## Hazards ✅
- **Ferrus**: 1.35 g (falls hurt more, short jumps), COLD (Thermal Lining saves oxygen). The gentlest world.
- **Tempest storms** (`TempestStorms`, deterministic from game time — server, clients and PDA agree): a storm every 12
  min, 4 min long, 15 s ramps, a 45 s warning (message + sound), start and all-clear messages. Strikes fall 10–44
  blocks around each player (never in unloaded chunks), seeking the nearest conductor within 10 blocks (rods, spires,
  harvester columns), else open ground (turf may fuse to fulgurite, 1 in 3). **Exposure**: under open sky, not in a
  vehicle/habitat/valley (biome or y < 50), not protected by a conductor taller than you within 12 blocks — every 2 s
  at full storm a 1-in-12 (plains) or 1-in-5 (highlands) chance to start charging: 2.5 s of sparks, crackle and a
  message, then a strike (6 damage, 2 s of fire) unless you got to shelter. **Interference**: the suit HUD shows
  static bands and "storm interference" while you are outdoors in a storm (client, never hides readings). The sky
  darkens to the storm colour, fog closes in to 64 blocks, lightning lights the cloud deck with forked bolts.
- **Infernum**: HEAT (Thermal Lining) + **radiant heat** (`InfernumHeat`): within 4 blocks (3 up/down) of an open
  magma fissure or lava, 2 damage a second unless the **Radiant Heat Shield** suit module is fitted (or you are in a
  habitat/vehicle). Fissures burn underfoot like magma (sneak to cross). Fog 24–150 blocks (smoke).

## Wildlife ✅ (6 species, shared creature architecture, all harmless, no loot)
| id | world | kind | behaviour | spawning (category, weight, group) | cap |
|---|---|---|---|---|---|
| `ore_grazer` | Ferrus, all biomes | LAND | armoured six-legged herd; licks metal lichen (needs lichen within 10) | creature, 8, 2–3 | 6 / 32 |
| `ferrowing` | Ferrus | AIR | iron-fringed flier perching on magnetite formations (needs magnetite within 12), 1–12 over ground | ambient, 10, 2–3 | 8 / 24 |
| `storm_skimmer` | Tempest plains/highlands | AIR | kite-shaped glider flocks, 3–16 over ground; veins flicker brighter in storms | ambient, 10, 3–5 | 10 / 32 |
| `coil_snail` | Tempest valleys/plains | LAND | copper-shelled snail; hides in its shell; needs storm grass/ion reed within 8 | axolotls (own cap), 10, 1–2 | 4 / 24 |
| `slag_beetle` | Infernum fields/basins | LAND, heat-proof | glass-shelled beetle by the fissures (needs a fissure within 8), skittish | axolotls, 10, 1–3 | 6 / 20 |
| `ember_ray` | Infernum | AIR, heat-proof, drifter | soars 3–18 over ground near fissures (within 16) | ambient, 8, 1–2 | 4 / 40 |

Models/animations: `tools/art/creatures_obsidian.py` (appended to `generate_creatures.py`), animators
`client.obsidian.ObsidianAnimations`; previews `docs/art/creature_preview_<id>.png`. Scan discoveries
`creature_<id>`, four PDA lines each.

## Salvage sites ✅ (`ObsidianSites`, one per 320-block cell, one 120 blocks from each origin; orbit 512 / 220)
Ferrus: wrecked mining rig (toppled derrick over a bore hole into a lode, crew hut, ore spill). Tempest: storm station
(scorched mast with rod, fallen mast, fulgurite, instrument hut). Infernum: thermal outpost beside a fissure (lab
cracked open, half-melted probe on an arm). Orbit: ore-freighter section. Each has a supply barrel
(`chests/obsidian_site_<world>`) and a recorder barrel (`chests/obsidian_recorder_<world>`: the research sample).

## Science ✅
Scan targets (PDA, by world): `ferrite_seam`, `magnetite_formation`, `ferrus_lode`; `fulgurite`, `conductive_spire`,
`static_bloom`; `magma_fissure`, `infernite`, `pyre_cap`; + the six creatures.

## Sky ✅ (data; one new renderer effect)
Profiles `skies/obsidian_orbit.json` (Ferrus below, Tempest and Infernum discs, a debris ring), `ferrus.json` (dark
rusty dust sky, stars by day), `tempest.json` (storm deck clouds, storm colour, **lightning**), `infernum.json` (smoky
red, huge ember sun). Textures (high-res, linear): `ferrus`, `tempest` (+`_night` lightning flecks), `infernum`
(+`_night` rift glow), `tempest_clouds`, `obsidian_ring` (`generate_sky_textures_stage6_obsidian.py`, sheet
`docs/art/contact_sheet_sky_obsidian.png`). **New effect**: `SkyProfile.Lightning` (`"lightning": {per_minute, color,
flash, cloud_light, bolts, keep_clouds}`) drawn by `client.sky.celestial.Lightning` — deterministic flash slots, a lit
lobe of the deck, forked bolts, cloud deck lit from inside; active only while the profile's storm condition is > 0.

## PDA, hints, advancements ✅
Chapters: `obsidian_system`, `place_obsidian_orbit`, `place_ferrus`, `place_tempest`, `place_infernum`,
`obsidian_equipment`, `obsidian_materials` (environment, hazards, resources, base advantages, equipment, science, power,
travel). Hints: `arrive_obsidian_orbit`, `arrive_ferrus`, `arrive_tempest`, `arrive_infernum`, `tempest_storm`,
`tempest_lightning`, `infernum_radiant`, `infernum_shielded`. Advancements (branch under `interstellar_route`):
`obsidian_arrival`, `obsidian_ferrus`, `obsidian_ferrite`, `obsidian_deep_drill`, `obsidian_tempest`,
`obsidian_storm`, `obsidian_lightning`, `obsidian_infernum`, `obsidian_radiant_shield`, `obsidian_fissure_tap`.
Creative tab `starhaven:obsidian`.

## Data versions
No saved meaning changed: new block entities write `StarhavenDataVersion` (`DataVersions.write`) with safe defaults
when fields are absent; research enum values only appended; no migration.

TEST_RESULTS_PLACEHOLDER
