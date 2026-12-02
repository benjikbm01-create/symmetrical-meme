# Stage 6E — the Elysian system

Workstream **Elysian** of Stage 6 (0.6.0-stage6). Legend: ✅ implemented and covered by a real test (GameTest,
dev-server world check or real-client screenshot) · 🛠 planned / not done. Ids are a contract: never renamed or removed.

A blue-white star about 85 light years from the Sun (`Planets.ELYSIAN_STAR`, galactic position 58, 62) with a staging
orbit and three living worlds, each with its own complete loop: arrive → understand (hints, PDA, scanner) → find the
world's Pathfinder site → research → build what the world is good for.

| | |
|---|---|
| Package | `com.starhaven.elysian` (common), `com.starhaven.client.elysian` + `client.creature.Elysian*` (client) |
| Generators | `tools/data/generate_stage6_elysian_worlds.py` (datapack), `tools/data/generate_stage6_elysian_data.py` (text, advancements, handbook), `tools/art/generate_textures_stage6_elysian.py` (blocks/items), `tools/art/generate_sky_textures_stage6_elysian.py` (sky bodies, nebulae), `tools/art/generate_creatures_elysian.py` (wildlife models); ores via `tools/data/vanilla_ores.py` + `generate_ore_data.py` + `tools/art/generate_textures_ores.py` |
| Checks | GameTests `ElysianGameTests` (6) + `OreGameTests` (3 new worlds); `./gradlew runElysianCheck` (dev server, `build/elysiancheck`, port 25720); `./gradlew runElysianShots` (real client, `build/elysianshots`, marker `elysian-shots`) |
| Review sheets | `docs/art/contact_sheet_stage6_elysian.png`, `contact_sheet_sky_stage6_elysian.png`, `contact_sheet_creatures_elysian.png`, `creature_preview_<id>.png` |
| Screenshots | `docs/screenshots/stage6_elysian/` |

## Travel ✅
`Planets.ALL` gains `elysian_orbit`, `zephyria`, `aurora`, `pelagia` (system `elysian`). Reaching them is an
interstellar crossing (`Planets.interstellar`): from Sol about 28 min at standard drive and 3,497 base fuel
(GameTest log), and the pilot must know `research_route_elysian` (`Travel.routeResearch`; how it is learned is 6D's
work — a test harness may grant it). `surfaceOf(elysian_orbit)` = Aurora; every Elysian world stages through
Elysian orbit. Within the system: short hops (160 transfer fuel).

| place | gravity | air | sunlight | climb / descent fuel | hazards |
|---|---|---|---|---|---|
| `elysian_orbit` | 0 | — | 140 % | — | vacuum |
| `zephyria` | 0.55 | thin, oxygen-poor (not breathable) | 115 % | 160 / 70 | long drops between the levels |
| `aurora` | 0.85 | **breathable** (its forests make it; justification below) | 75 % | 330 / 100 | the territorial Thornmaw |
| `pelagia` | 0.95 | humid, oxygen-poor (not breathable) | 125 % | 400 / 120 | stinging tideblooms, reef-edge cliffs |

Why Aurora breathes and the others do not: Aurora's continuous forests and glowing understorey keep an oxygen-rich
atmosphere (a living world in balance); Zephyria's air is thin at the altitude people live (landmasses at y 100–175)
and Pelagia's warm ocean air is humid but oxygen-poor. Viridia stays Halcyon's jungle-and-fungus food world; Aurora
differs in geography (deep U-shaped misty vales, caves), organisms (glowing trees, herds, a predator) and function
(medicine and night-sight food, cultivated biolume).

## Zephyria — the layered sky world ✅
**Terrain** (`starhaven:zephyria_layers`, one 3D density): a ground of ridges and deep canyons whose floors hold lakes
(sea level 34), islets in the middle air (y 86–114) and one great floating landmass per 176-block cell (radius
36–70, top y 118–158, a bulging aerolith underside), a broad home landmass at the origin (top y 132). Winding wind
caves (two crossing noise sheets) bore through the ridges and landmasses, never through a surface. Biome choice uses
the noise router's `depth` as a height gradient, so the landmass tops and the valleys get different biomes.

| biome | where |
|---|---|
| `zephyria_highmeadows` | landmass and islet tops (above ~y 96) |
| `zephyria_cascade_vales` | the valleys and canyon shores (dry side) |
| `zephyria_cloudveil` | the valleys under drifting cloud banks (humid side) |

Decoration (`zephyria_growth`): plume trees, meadow plants, wild gossamer patches, windglass spires, **waterfalls**
(a spring on a landmass rim spills over the edge and falls to the valley — they start flowing when the chunk first
ticks), cliffbells hanging under the overhangs, ferns by the lakes, **cloud banks** (`zephyr_cloud`: no collision,
cushions a fall) thick over the cloudveil and drifting among the landmasses.

**Blocks**: `zephyr_stone` (host stone), `aerolith`, `zephyr_turf`, `zephyr_soil`, `cloudwood`, `cloudwood_planks`,
`plume_leaves`, `zephyr_cloud` (no item), `windglass`. **Plants (6)**: `zephyr_grass`, `skyblossom`, `gossamer_puff`,
`cascade_fern`, `cliffbell` (hanging), `gossamer_crop` (crop; needs daylight from an open sky — glass is fine).
**Items**: `gossamer_seeds`, `gossamer_silk`, `windglass_shard`, `aerostat_log` (research sample),
`gossamer_glider`.

**Base value**: lightweight construction (aerolith → 6 Structural Panels from 4 + 2 iron), atmospheric energy
(**Updraft Turbine**, `EnvironmentGenerator.Kind.UPDRAFT`: over 16+ blocks of open air with sky above; up to 60 E/t
on Zephyria by day, a third at night, 0.2 × air density elsewhere — thermals off sunlit ground, a real environmental
source, nothing while unloaded), aerospace parts (windglass shards → 2 Rocket Engines; the glider frame), a unique
biological resource (gossamer silk: string, wool, glider, turbine). **Gossamer Glider**: held while falling, it applies
Slow Falling (server-side, synced) and forgives the fall; sneak folds it; 600 durability, 1 per second open.

**Ores**: `zephyria_coal_ore` (17×14, y −20..170) and `zephyria_copper_ore` (10×16, y −40..160) in zephyr stone,
through the ground and the landmasses alike.

**Wildlife**: Windray, Puffkin, Plumehorn (table below). **Site**: the Pathfinder aerostat mooring station (instrument
hut, lattice mast with anemometer, a weather balloon on a chain) → `aerostat_log` → **Zephyrian Aerology**.

## Aurora — the glowing forest world ✅
**Terrain** (`elysian_height` shape `aurora`): rolling forested hills and uplands (to ~y 100) cut by wide,
steep-sided misty vales (flat floors ~y 61 with a river 3–4 deep along each), lakes in the lowlands; level ground at
the origin. Caves: a configured carver `starhaven:aurora_cave` (y 50–100, only Aurora's own rock), lined with glowcap
colonies (`aurora_cave_life`).

| biome | where |
|---|---|
| `aurora_glowwood` | the hills, drier side: giant glowwood forest |
| `aurora_prism_meadows` | the hills, humid side: colourful grassland, wild crops |
| `aurora_mistvales` | the vales and lake shores (below ~y 64) |

Decoration (`aurora_growth`): **giant glowwoods** (2×2 trunks 20–30 tall, buttress roots, limbs carrying broad
luminous canopy pads), duskbloom trees, prism grass, aurora lilies, lumen ferns, glowcaps under the canopy, mistreed on
the banks, wild vitalis/sweetglow patches. The sky profile draws the aurora **every night** (chance 1, period 1 day).

**Blocks**: `aurora_stone` (host), `aurora_turf`, `aurora_soil`, `glowwood`, `glowwood_planks`, `glowwood_leaves`,
`duskbloom_leaves`, `biolume_lamp`. **Plants (7)**: `prism_grass`, `aurora_lily`, `lumen_fern`, `mistreed`, `glowcap`
(spreads in shade/darkness: sky light < 8, ≤ 5 per 9×3×9), `vitalis_crop`, `sweetglow_crop` (ripens only at night or
in shade). **Items**: `vitalis_seeds`, `vitalis_root`, `sweetglow_seeds`, `sweetglow_berry` (food 4 + Night Vision
45 s), `biolume`, `vitalis_salve`, `biosurvey_sample`.

**Base value**: breathable air (crops grow outdoors), biotechnology — a renewable medical compound (**Vitalis
Salve**: heals 3 hearts, Regeneration 10 s, clears poison/weakness/nausea/hunger/wither/fatigue; bottle returned),
cultivatable biological material (**biolume** from glowcap colonies farmed in a cave or habitat: lamps, salves, trays),
specialised food (sweetglow), wood.

**Ores**: `aurora_emerald_ore` (rare, 3×8, y −16..140) and `aurora_lapis_ore` (7×4, y −60..48) in aurora stone.

**Wildlife**: Shimmerhorn, Glimmerkit, Nightwisp, Thornmaw. **Site**: the overgrown Pathfinder biosurvey greenhouse
(glass dome, hydroponic trays gone wild) → `biosurvey_sample` → **Aurora Biology**.

## Pelagia — the tropical ocean world ✅
**Terrain** (`elysian_height` shape `pelagia`): an ocean 30–45 deep; in each 112-block cell an **atoll** (a ring of
low sand around a shallow lagoon, cut by channels), a **high volcanic island**, or open sea; both stand on reef
shelves 2–10 deep that end in **steep underwater cliffs**; a high island at the origin. Neridia stays the deep-ocean
and trench world; Pelagia is coasts, lagoons and cultivation.

| biome | where |
|---|---|
| `pelagia_isles` | land above the sea |
| `pelagia_shallows` | lagoons, reef flats and shelves |
| `pelagia_deep` | open ocean beyond the cliffs |

Decoration (`pelagia_growth`): spiral palms and sunfronds on the islands; sunreef coral heads on coralstone,
tideblooms, brightkelp, seagrass and wild seagrape in the shallows.

**Blocks**: `pelagia_tuff` (host), `pelagia_sand`, `pelagia_soil`, `coralstone`, `coralstone_bricks`, `sunreef_coral`,
`spiralpalm`, `spiralpalm_fronds`. **Plants (5)**: `sunfrond`, `tidebloom` (stings bare skin: Poison 3 s, a suit
chestplate protects), `brightkelp` (spreads over the reef floor, ≤ 4 per 7×3×7), `seagrape_crop` (marine crop: grows
under water from a cutting on any solid floor, no air needed), plus vanilla seagrass. **Items**: `seagrape_cutting`,
`seagrape` (quick food 3), `reef_tonic`, `reef_survey_core`.

**Base value**: renewable marine resources and marine cultivation (seagrape, brightkelp), an aquatic medical compound
(**Reef Tonic**: heals 2 hearts, Resistance 90 s, clears poison/nausea/hunger), underwater construction material
(coralstone bricks, blast resistance 9 → 4 Habitat Pressure Plating), marine energy (**Wave Generator**,
`Kind.WAVE`: on the sea surface with open water two or more ways for 24 blocks; ~40 E/t on Pelagia following the
sets of swell, Neridia 0.5×, Earth 0.35× — distinct from the Tidal Generator, which follows the moon's daily tide).

**Ores**: `pelagia_copper_ore` (10×12, y −60..70) and `pelagia_gold_ore` (9×4, y −60..60) in pelagia tuff.

**Wildlife**: Pearlback, Sunskipper, Shore Strider. **Site**: the Pathfinder reef monitoring platform (deck on
coralstone stilts, solar mast, a sampling cage on the floor) → `reef_survey_core` → **Pelagic Ecology**.

## Elysian orbit ✅
Empty space (`orbit_void`), stations allowed as in any orbit; the Survey Scanner lists the Pathfinder sites of the
world below. The Pathfinder relay drifts here (one in a 512-block cell, the first ~230 blocks out); its cache holds
one of the three samples. Sky: Aurora below, Zephyria and Pelagia nearby, two new nebulae (`nebula_elysian_gold`,
`nebula_elysian_azure`), dense stars.

## Research and Fabricator ✅ (appended to `Research`, ordinals of existing entries unchanged)
| research | sample (site) | unlocks |
|---|---|---|
| `research_zephyrian_aerology` | `aerostat_log` | `updraft_turbine`, `gossamer_glider`, `structural_panel_aerolith`, `rocket_engine_windglass` |
| `research_aurora_biology` | `biosurvey_sample` | `vitalis_salve`, `hydroponic_tray_biolume` |
| `research_pelagic_ecology` | `reef_survey_core` | `wave_generator`, `reef_tonic`, `habitat_pressure_plating_coralstone` |

Machines need only Sol/Halcyon metals besides the world's own material (no circular progression). Vanilla recipes:
planks (cloudwood ← cloudwood or spiralpalm; glowwood), coralstone bricks, biolume lamp, string/wool from gossamer,
dyes from ten plants, glass from pelagia sand and windglass shards.

## Scanner discoveries ✅
`zephyria_aerolith`, `zephyria_windglass`, `zephyria_gossamer`, `aurora_glowwood`, `aurora_glowcap`, `aurora_vitalis`,
`pelagia_sunreef`, `pelagia_tidebloom`, `pelagia_seagrape` (filed under their world), plus `creature_<id>` for the ten
species.

## Wildlife ✅ (`ElysianCreatures`, shared creature architecture; models `generate_creatures_elysian.py`)
| species | world, where | behaviour | spawn (category, weight, group) | own cap |
|---|---|---|---|---|
| **Windray** `windray` | Zephyria, 4–30 under a landmass or 8–40 over ground | GLIDER, CURIOUS: sails the updrafts, slow rippling wingbeats | creature 5, 1–2 | 2 / 64 |
| **Puffkin** `puffkin` | Zephyria, near skyblossoms, gossamer or cloud | SCHOOLING, DRIFTER, SKITTISH: floating flocks | ambient 12, 3–5 | 10 / 24 |
| **Plumehorn** `plumehorn` | Zephyria meadows and vales, on turf | herd (SCHOOLING), SKITTISH | creature 10, 2–4 | 6 / 32 |
| **Shimmerhorn** `shimmerhorn` | Aurora meadows and vales | peaceful herd, grazes together | creature 10, 2–4 | 6 / 40 |
| **Glimmerkit** `glimmerkit` | Aurora forest and meadows | small and curious: comes to look at a held light (LIGHT_ATTRACTED) | axolotls 10, 1–3 | 5 / 24 |
| **Nightwisp** `nightwisp` | Aurora, near lumen ferns/lilies, **night only** | NOCTURNAL glider, roosts hanging in the canopy by day | ambient 12, 2–4 | 10 / 24 |
| **Thornmaw** `thornmaw` | Aurora forest and vales | TERRITORIAL predator: rattles its glowing quills and an action-bar warning; only someone who lingers ~3.5 s within 4.5 blocks is nipped once (2 damage), then it backs off | creature 3, 1 | 1 / 64 |
| **Pearlback** `pearlback` | Pelagia lagoons and reef flats | gentle grazer, CURIOUS about subs and lights | water creature 6, 1–2 | 3 / 32 |
| **Sunskipper** `sunskipper` | Pelagia shallows | SCHOOLING, SKITTISH surface shoals | water ambient 25, 4–8 | 16 / 16 |
| **Shore Strider** `shore_strider` | Pelagia beaches at the water's edge | SKITTISH, AMPHIBIOUS wader | ambient 10, 1–3 | 6 / 24 |

Every species is harmless except the Thornmaw's single announced nip; no loot; scannable (`creature_<id>`, four PDA
lines). Sounds use the shared creature kit with vanilla fallbacks (audio pass later). `TerritoryGoal` now reads its
warning key per species (`message.starhaven.creature.<id>_warning`; the Ribbonjaw's key is unchanged).

## Hints, hazards, advancements, PDA ✅
Hints: `arrive_elysian_orbit`, `arrive_zephyria`, `arrive_aurora`, `arrive_pelagia`, `zephyria_drop` (falling more
than 10 blocks on Zephyria without a glider), `pelagia_sting`. Messages: `zephyria_falling`, `tidebloom_sting`,
`creature.thornmaw_warning`. Advancement branch `elysian` (parent `interstellar_route`): `elysian`, `zephyria`,
`aurora`, `pelagia`, `elysian_glider`, `elysian_updraft`, `elysian_medicine`, `elysian_wave`, `elysian_survey`.
PDA handbook chapters: `elysian_system` (travel requirements, worlds), `place_elysian_orbit`, `place_zephyria`,
`place_aurora`, `place_pelagia` (environment, hazards, resources, base advantages, equipment, power, science — the
sites are mentioned, their contents are not), `elysian_power`, `elysian_biotech`. Creative tab `starhaven:elysian`.
Music/ambience: borrowed existing pools per dimension (`MusicDirector`, `Ambience`, biome music) until the audio pass.

## Test results (real numbers, 2026-12-01)
- `./gradlew build runGametest --max-workers=2`: **106/106 GameTests passed** (6 new `ElysianGameTests`, 3 new ore
  worlds in `OreGameTests`). Logged: crossing 28 min / 3,497 fuel; terrain cost 5.4 ms per chunk (half the blocks
  sampled, three shapes averaged); Zephyria 113/400 sample columns with a landmass above y 100; Aurora surface
  55..97; Pelagia deep/shallow/land 230/126/44 of 400.
- `./gradlew runElysianCheck` (dev dedicated server, fresh world, 11×11 chunks per world): **ALL PASSED** (145 checks),
  259.1 s — the final of three runs (each a fresh world with its own seed):
  - Zephyria: surface y 33..150, no empty column; aerolith 100,847; zephyr turf 42,401; water 18,936 (canyon lakes and
    the rim springs of the waterfalls); clouds 9,912; plume trees (cloudwood 346 / leaves 5,354); plants zephyr grass
    1,402, cliffbell 1,155, skyblossom 499, gossamer puff 291, gossamer 70; windglass 90; **coal 112.9 / copper 57.5
    per chunk**; biomes (every 4th column) high meadows 1,013, cascade vales 673 + 1,453 at y 60, cloudveil 250 + 483
    at y 60. Pathfinder site 132 blocks out. 8.6 s to generate 121 chunks.
  - Aurora: surface y 61..124; glowwood 1,505, glowwood leaves 4,251, duskbloom 8,147; prism grass 1,726, **glowcap
    716** (cave colonies), lumen fern 549, lily 411, vitalis 65, sweetglow 34; water 22,864; **emerald 2.3 / lapis
    19.7 per chunk**; biomes prism meadows 1,074, glowwood 858, mistvales 4 (this seed's origin is upland; the earlier
    runs had 637 and 38). Site 104 blocks out.
  - Pelagia: surface y 63..86; water 954,283; sand 32,945, coralstone 2,538, sunreef 253; spiral palms 78; brightkelp 71,
    seagrass 80, tidebloom 66, sunfrond 63, seagrape 19; **copper 72.3 / gold 21.2 per chunk**; biomes deep 1,343,
    shallows 415, isles 178. Site 126 blocks out.
  - Elysian orbit: empty; relay 233 blocks out with its cache.
  - Natural spawning (60 s watches from each origin, creative watcher, nothing spawned by the harness): Zephyria
    windray 5, puffkin 16, plumehorn 4 (4.3 ms/tick); Aurora day shimmerhorn 3, glimmerkit 5, thornmaw 2 (3.2 ms/tick);
    Aurora night shimmerhorn 3, glimmerkit 7, **nightwisp 16**, thornmaw 2 (2.5 ms/tick); Pelagia pearlback 5,
    sunskipper 23, shore strider 14 (2.8 ms/tick). Walkers on their own ground 4/4, 8/8, 11/11, 13/13; 0 fliers lost.
- Real client screenshots (`./gradlew runElysianShots` under Xvfb, the final check world): 27 in
  `docs/screenshots/stage6_elysian/` — `elysian_zephyria_*` (meadow, rim and waterfalls, the valley under a landmass,
  sunset, night, wildlife (posed), aerostat site, updraft turbine), `elysian_aurora_*` (forest, vale, night aurora,
  night forest, glowcap cave, wildlife (posed), nightwisps (posed), greenhouse site), `elysian_pelagia_*` (island,
  lagoon from above, reef under water, sunset, night moon, shore striders (posed), reef platform, wave generator),
  `elysian_orbit_*` (Aurora below, nebulae, relay). Looked at and fixed (TESTING.md lists what). Posed = placed and
  frozen in front of the camera for the picture.

## Not done / honest gaps 🛠
- ✅ since the merge: music and world sounds came with the Stage 6 audio workstream (`AUDIO.md`). No Elysian saplings: tree wood is finite
  (cloudwood planks also come from spiral palms); gossamer/vitalis/sweetglow/seagrape/glowcap/brightkelp are renewable.
- ✅ since the merge: `research_route_elysian` is learned from a Deep-Space Observatory survey (`STAGE6_GALAXY.md`).
- Waterfalls are placed as rim springs at generation and flow when their chunk first ticks; the dev-server check
  generates without ticking those chunks, so it counts 0 flowing water above y 90 — the screenshots show them.
- Under water the far view fades to the bright horizon colour of the Haze effect (a turquoise wall in the reef
  screenshot); acceptable for clear tropical water but not tuned. The nebulae show strongly from orbit and only
  faintly from the surfaces.
- ✅ at the 6J release (`TESTING.md`): the production JAR on a dedicated server, migration copies (the Elysian worlds
  generate on first use in old worlds), the full self-test chain, Sodium/Iris and the shader pack on Aurora. Still not
  tested: several players on these worlds. No migration is needed: no saved data changed (`DataVersions.CURRENT` 4).
