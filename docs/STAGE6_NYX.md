# Stage 6G — the Nyx system (workstream Nyx)

Legend: ✅ implemented and tested (GameTest and/or the real-server world check / real client), 🛠 planned (a later
workstream). Content contract: every id below is permanent (never renamed or removed). Version `0.6.0-stage6`; no
saved meaning changed (`DataVersions.CURRENT` unchanged, no migration): every new block entity writes
`StarhavenDataVersion`, everything else is new ids and worldgen for newly generated chunks.

Nyx is a dim violet star (`Planets.NYX_STAR`, id `nyx`, ~112 ly from the Sun) with a staging orbit and three dark,
cold worlds. Its route is the research `research_route_nyx` (`Travel.routeResearch`; how it is learned is 6D's job —
GameTests check the id). Crossing: `Planets.interstellarTicks/Fuel` from the star table (longer than Halcyon's).

## Places ✅
| id (dimension = planet = sky profile) | body | g | air | sunlight | hazards | climb / descent fuel | notes |
|---|---|---|---|---|---|---|---|
| `nyx_orbit` | noctis | 0 | – | 40 % | – | 0 / 0 | staging orbit over Noctis; empty space with drifting relay buoys |
| `noctis` | noctis | 0.85 | no | 10 % (0 in practice) | DARK | 340 / 110 | **tidally locked**: dimension type `fixed_time` 13300 — an eternal late dusk (the star never rises, so `Planets.sunlit` is false and solar panels give nothing) |
| `glacius` | glacius | 1.05 | no (thin, cold) | 20 % | COLD | 460 / 160 | heavy world, thin air: expensive to leave and land on |
| `umbra` | umbra | 0.55 | none (vacuum) | 15 % | DARK | 160 / 140 | airless, black sky |

Within the system every hop costs 160 transfer fuel (orbit ↔ Noctis is the same body: 20 s). Wind density
(`EnvironmentGenerator.windDensity`): Noctis 1.1, Glacius 0.5, Umbra 0.

## Terrain and biomes ✅ (`nyx.NyxTerrain`, density function `starhaven:nyx_terrain`)
One Java density function per world (column height cached per thread, cave noises interpolated by the noise chunk;
GameTest cost 0.04–0.3 ms per sampled chunk). Every origin is level, dry ground (flat within 20 blocks).

| world | shape | biomes |
|---|---|---|
| Noctis | dark hills around y 92, winding steep-walled valleys cut down to luminous lakes (water level 46), lake basins, needle spires 18–44 high (one in most 56-block cells, never within 60 of the origin), dry caverns from y 48 to 8 below the surface | `noctis_gloomwood` (dark forest), `noctis_lumen_valley` (the valleys and their glowing lakes), `noctis_fungal_reach` (giant lumicap stands) |
| Glacius | frozen plains near y 78; massive ridged ice mountains (top ~16 blocks glacial ice, deep ice from y 30 up, rock core) to ~y 230; geothermal vales near y 63; ice caves down to bedrock (no sea, nothing floods) | `glacius_frozen_plains`, `glacius_ice_peaks`, `glacius_geothermal_vale` (steaming lava pools) |
| Umbra | dark plains folded into twisted ridges; rift valleys ~60 deep (floor near y 24); no caves; floating rocks and gravity wells are features | `umbra_shadow_plains`, `umbra_rift_valleys`, `umbra_drift_fields` (floating rocks, more wells) |

Features (one global order, `generate_stage6_nyx_worlds.py`): `noctis_growth`, `glacius_growth`, `umbra_growth`,
`umbra_gravity_well`, `nyx_site`, plus the world ores. Music: borrowed pools (`music.europa`, `music.enceladus`,
`music.titan`, `music.orbit`); no new audio.

## Blocks and items ✅ (`nyx.NyxBlocks`, `nyx.NyxItems`; creative tab `starhaven:nyx`)
| world | terrain / resources | plants & fungi | items |
|---|---|---|---|
| Noctis | `noctis_moss`, `noctis_soil`, `noctis_stone`, `gloomwood_log`, `gloomwood_planks`, `gloomwood_canopy` (light 4), `lumicap` (light 12, drops `lumicap_gel` 1–3), `lumicap_stem`, `lumicap_lantern` (light 15) | `duskfern` (7), `shadebloom` (5), `glimmershroom` (9, also on bare stone: the caves glow), `veilgrass`, `lantern_pod` (13, hanging), `starwort` (11, under water: the lakes glow) — 6 | `lumicap_gel`, `photophore_extract`, `biolens`, `noctis_specimen` |
| Glacius | `rime_snow`, `glacial_ice`, `deep_ice` (slightly slippery, pickaxe), `glacius_rock`, `rime_crystal` (light 6, drops `cryo_crystal`, iron pickaxe), `geothermal_rock` (steams, light 3) | `frostbloom` (3), `rime_lichen` (carpet), `thermal_moss` (carpet, 5, by the vents) — 3 | `cryo_crystal`, `cryogenic_core`, `ice_core_sample` |
| Umbra | `umbra_regolith`, `umbra_stone`, `graviton_crystal` (light 9, drops `graviton_shard`, iron pickaxe), `gravity_well_core` (light 15, iron pickaxe, movable) | `voidbloom` (6), `umbral_thistle`, `drift_moss` (carpet, 2) — 3 | `graviton_shard`, `graviton_lattice`, `gravimeter`, `gravimetric_log` |
| machines | `deep_cryo_plant`, `gravimetric_generator` (+ block entities of the same ids, block entity `gravity_well_core`, menu `deep_cryo_plant`) | | |

Crafting: gloomwood planks (4 from a log), `photophore_extract` (2 glimmershrooms + shadebloom + glass bottle),
`lumicap_lantern` (4 gel + glass → 2), dyes from six plants. Tags: `starhaven:nyx_plantable`, power conductors, logs,
planks, ice, snow, tool tiers.

## Ores ✅ (the world-ore system, `tools/data/vanilla_ores.py`, `WorldOres`)
Vanilla drops, fortune/silk touch/explosion decay, vanilla XP and tool tiers, textures from each host stone
(`generate_textures_ores.py`), creative tab Nyx (`nyx` is in `WorldOres.OWN_TABS`, so the generic `tab()` files the Nyx ores there; WorldOres lists each ore beside its host). Orbit: none.

| world | ore (block = item = feature) | host | vein × count, heights | measured (runNyxCheck, 81 chunks, every block) |
|---|---|---|---|---|
| Noctis | `noctis_coal_ore` (abundant: a forest world) | noctis_stone | 17×12, y 0..128 | 167.7 / chunk |
| Noctis | `noctis_lapis_ore` | noctis_stone | 7×3, y −60..50 | 14.6 / chunk |
| Glacius | `glacius_iron_ore` | glacius_rock (below the ice, from y 30 down) | 9×14, y −60..60 | 63.4 / chunk |
| Glacius | `glacius_emerald_ore` (rare) | glacius_rock | 3×6, y −50..30 | 2.4 / chunk |
| Umbra | `umbra_diamond_ore` (rarer than the belt's) | umbra_stone | 5×2, y −60..30 | 6.2 / chunk |
| Umbra | `umbra_redstone_ore` | umbra_stone | 8×5, y −60..40 | 27.8 / chunk |

## Base advantages, power and hazards ✅
- **Noctis**: light everywhere (living light: lumicaps, ferns, pods, starwort, glimmershrooms); optics (biolens).
  Power: **wind** (1.1 — solar gives nothing in the eternal dusk). Hazard: **darkness** — the Helmet Lamp (night vision
  in the dark) and any light in hand also keep the light-shy animals (Duskhorn, Gloomstalker) away.
- **Glacius**: the **Deep Cryo Plant** works only here: at or below y 56, packed in by ≥ 6 glacial/deep ice blocks
  within 2 blocks; 120 E/t, 20 s: 3 Cryo Crystals → 1 Cryogenic Core; 2 Conductive Alloy → 2 Superconductors (the
  Cryo Condenser makes 1; the ordinary condenser also works here, Glacius is COLD). Power: **geothermal** — a
  Geothermal Generator over the vales' lava pools (25 E/t per lava block below, up to 75). Hazard: **cold** (suit air ×2
  without Thermal Lining) and the **deep cold**: in an enclosed spot at or below y 56, without Thermal Lining, a
  vehicle, a habitat or block light ≥ 12, you freeze (frost overlay; after 10 s, 1 damage every 4 s). Hint
  `glacius_deep_cold`.
- **Umbra**: **gravity wells** (`nyx.GravityWells`): the upright cylinder above a `gravity_well_core` — radius 3.5,
  from the core's top up 24 — marked by the core's light and a column of rising violet motes. Inside: Jump Boost III +
  Slow Falling (25-tick effects refreshed every 10 ticks: gone ~1 s after leaving); a jump that carries you upward
  becomes a slow lift (Levitation III) until you sneak or leave the column. Nothing else changes (no block physics, no
  saved data; cores act only while loaded; only Umbra's field makes a core resonate — elsewhere it is inert). Action
  bar text + hint `gravity_well`. Power: the **Gravimetric Generator** inside a well: 45 E/t at the core, −1 per block
  above it, at least 20; nothing outside a well or off Umbra (status says why). The **Gravimeter** reads gravity and
  points to the nearest well within 96 blocks.

## Discovery sites (Deep Survey stations) ✅ (`nyx.NyxSites`, feature `nyx_site`)
One per 320-block cell, one always 96–160 blocks from the landing point (orbit: 512 / 230). Each holds a barrel with
loot `starhaven:chests/nyx_site_<world>` = its research sample + 3–5 supplies.
- Noctis: **bioluminescence observatory** — a 9-wide glass dome (one sector cracked open) over a hull floor, a telescope,
  specimen lamps still glowing, overgrown with duskferns (sample `noctis_specimen`).
- Glacius: **ice-core drill station** — a derrick over a shaft drilled into the ice with the chain hanging into it, a hut,
  a rack of ice cores (sample `ice_core_sample`).
- Umbra: **gravimetric array** — six instrument pylons in a ring around a gravity well with floating rocks, and an
  instrument hut (sample `gravimetric_log`).
- Nyx orbit: a **relay buoy** adrift (one of the three samples).
The Orbital Survey Scanner in Nyx orbit maps the Noctis stations.

## Science ✅
Research (`science.Research`, appended): `research_noctis_ecology` (Noctis Specimen Case), `research_glacial_cryogeology`
(Ice Core Sample), `research_umbra_gravimetry` (Gravimetric Log). Scan targets (`NyxContent.DISCOVERIES`):
`noctis_lumicap`, `noctis_starwort`, `noctis_gloomwood`, `glacius_rime_crystal`, `glacius_deep_ice`,
`glacius_geothermal`, `umbra_graviton`, `umbra_gravity_well`, plus `creature_<id>` for the seven species.

Fabricator blueprints (`NyxContent.fabricatorRecipes`, appended to `FabricatorRecipes`):
| research | blueprints |
|---|---|
| Noctis Ecology | `biolens`, `lumicap_lantern_bulk` (8 lamps), `suit_helmet_lamp_bio`, `telescope_biolens` |
| Glacial Cryogeology | `deep_cryo_plant`, `suit_thermal_lining_cryo`, `habitat_insulation_cryo` (4), `upgrade_interstellar_drive_cryo` |
| Umbra Gravimetry | `gravimeter`, `gravimetric_generator`, `graviton_lattice`, `upgrade_ion_drive_graviton` |

**Intended Stage 6 uses** (🛠, for later workstreams): biolenses → observatory optics (6D star discovery); cryogenic
cores → advanced/interstellar drive cooling and observatory sensor cooling; graviton lattice → advanced interstellar
drive component; graviton shards → exotic-science projects.

## Wildlife ✅ (`nyx.NyxSpecies`, client `client.nyx.NyxCreatures`, models `tools/art/generate_creatures_nyx.py`)
| species | world | behaviour | spawning (category, weight, group) | cap |
|---|---|---|---|---|
| Lumenfly `lumenfly` | Noctis, all biomes | glowing swarms over duskferns/shadeblooms; drawn to lights | ambient, 12, 3–6 | 12 / 20 |
| Duskhorn `duskhorn` | Gloomwood, Lumen Valley | NOCTURNAL herd grazer (always out in the eternal dusk), LIGHT_REPELLED | creature, 10, 2–4 | 6 / 32 |
| Gloomstalker `gloomstalker` | Gloomwood, Fungal Reach | the predator that warns: TERRITORIAL — within 6 blocks it raises and strobes its rose frill and rattles (action-bar warning); only after ~3.5 s within 4.5 blocks, on foot and **without a light**, it nips once (2 damage), then backs off. A light in hand or a helmet lamp keeps it off (LIGHT_REPELLED; it breaks off when a lamp comes out) | axolotls (own cap), 6, 1 | 1 / 48 |
| Nocturne `nocturne` | Lumen Valley, over starwort lakes | the rare giant: a translucent drifting bell with a glowing core; RARE (one region in three, 1 in 8 attempts, 10-min cooldown) | underground water creature, 3, 1 | 1 / 128 |
| Rimeback `rimeback` | Glacius, all biomes | shaggy herd grazer with crystal spines, grazes lichen/frostblooms | creature, 10, 2–4 | 6 / 32 |
| Icewisp `icewisp` | Glacius, all biomes | small glowing fliers around rime crystals, thermal moss, frostblooms; drawn to lights | ambient, 10, 2–4 | 8 / 24 |
| Voidskate `voidskate` | Umbra, all biomes | dark diamond glider with violet seams near graviton crystals/wells; skittish | ambient, 8, 1–3 | 5 / 32 |
Only the Gloomstalker can hurt (one announced nip). No loot. Shared-architecture changes (generic, safe for the other
systems): the territory warning message is now `message.starhaven.creature.<species>_warning` (Ribbonjaw unchanged),
a LIGHT_REPELLED territorial species never challenges a light-carrier, `CreatureRenderers.register/layer` and the
`CreatureAnimations` helpers are public, `CreatureAnimations.EXTRA_GLOW` takes per-species glow formulas.

## Skies ✅ (data: `assets/starhaven/skies/{nyx_orbit,noctis,glacius,umbra}.json`)
Textures (`generate_sky_textures_nyx.py`): `px_noctis` + `px_noctis_night` (glowing valleys on the dark side),
`px_glacius`, `px_umbra`, and the Veil nebula `nebula_nyx` / `nebula_nyx_teal` (512², smooth). Noctis: a violet-rose
afterglow on one horizon, deep indigo overhead, stars, the Veil, a teal aurora almost every night, Glacius, Umbra and
the moon Vesper. Glacius: pale washed blue by day, violet sunsets, Noctis at night. Umbra and orbit: black, dense stars,
the Veil; the orbit has Noctis below. No new render code (Noctis/Glacius use the Haze effects, Umbra/orbit the
black-sky effects).

## Text, PDA, hints, advancements ✅
All text: `tools/data/generate_stage6_nyx_data.py` (merged into en_us.json, new keys appended). PDA Manual chapters
`nyx_system`, `place_nyx_orbit`, `place_noctis`, `place_glacius`, `place_umbra`, `nyx_equipment` (environment, hazards,
resources, base advantages, equipment, science, power, travel; no spoilers). Hints `arrive_nyx_orbit`, `arrive_noctis`,
`arrive_glacius`, `arrive_umbra`, `glacius_deep_cold`, `gravity_well` (also listed in `Hints.ALL`). Advancements (branch
under `interstellar_route`): `nyx`, `noctis`, `glacius`, `umbra`, `nyx_gravity_well`, `nyx_deep_cryo`, `nyx_survey`.

## Tests
See the "Stage 6G Nyx" section of `docs/TESTING.md` for dates and numbers. GameTests: `NyxGameTests` (worlds and
environments, terrain heights/caves/cost, feature order, gravity-well bounds and effects, gravimetric generator, deep
cryo plant rules, deep-cold line + geothermal pool, creature spawn rules, stations, resources and research) and
`OreGameTests` (`oresGenerateNoctis/Glacius/Umbra`, the shared ore table). Real server: `runNyxCheck`. Real client:
`runNyxClientshots` → `docs/screenshots/stage6_nyx/`.

## Merge notes (shared files touched, each in a marked block)
`Planets` (keys, entries, ALL, climb/descent/moon cases), `Starhaven` (one init line), `StarhavenClient` (one line),
`WorldOres` (6 ores after Obsidian's; `"nyx"` added to `OWN_TABS`), `vanilla_ores.py` (Nyx block + `NYX`), `Research` (3 entries after Obsidian's, keep this enum order), `FabricatorRecipes`
(one line), `Discoveries` (icons + `NyxContent.DISCOVERIES`), `CreatureSpecies.ALL_WORLDS`, `CreatureGoals`
(territory message/light), `CreatureRenderers`/`CreatureAnimations` (public hooks), `ProcessScreen.KEYS`/`STATUS_LISTS`
(the Deep Cryo Plant screen registers there from `NyxClient`; `ProcessScreen` itself is untouched), `EnvironmentGenerator.windDensity`, `SurveyScanner` (Nyx sites), `Hints.ALL`,
`OreGameTests`, `ClientShots` (one early return), gametest `fabric.mod.json`, `build.gradle` (`nyxCheck`,
`nyxClientshots`), `CLAUDE.md` commands. Every Nyx entry in a shared list comes after Obsidian's. Run order after a merge (the
`generate_stage6_*_data.py` generators before `generate_ore_data.py`): `generate_stage6_nyx_worlds.py`,
`generate_stage6_nyx_data.py`, `generate_ore_data.py`, `generate_textures_stage6_nyx.py`, `generate_textures_ores.py`,
`generate_creatures_nyx.py`, `generate_sky_textures_nyx.py`.

Ids renamed before release (they clashed with or read like Elysian's; never shipped, so no migration): `biolume_lamp` →
`lumicap_lantern` (recipe `lumicap_lantern_bulk`), `biolume_gel` → `lumicap_gel`, `lumenfern` → `duskfern`.
The branch is merged with `claude/bold-maxwell-qebtye` at 5d79b0d (Elysian, Obsidian, Odyssey, galaxy, journey sky) and
fast-forwards onto it.
