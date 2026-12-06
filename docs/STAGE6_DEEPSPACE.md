# Stage 6H — Deep Space (workstream Deep Space, checkpoint 6H)

Legend: ✅ implemented and tested (how is said), 🛠 planned / not done. Version `0.6.0-stage6`. Every id below is a
contract (never renamed or removed). No saved meaning changed (`DataVersions.CURRENT` unchanged, no migration): the new
block entities write `StarhavenDataVersion`, everything else is new ids, new dimensions and worldgen of new chunks.

Space itself worth exploring: five places that are not planetary surfaces, each found by a Deep-Space Observatory survey,
each with its own reason to go. Quality over count: three original derelict ships, one abandoned station, one nebula,
one black hole, four distinct anomalies.

## The places ✅
Each is an **orbit place** appended to `Planets.ALL` (`deepspace.DeepSpacePlaces`): zero gravity (EVA), vacuum,
open-space radiation, the suit tether, a valid observatory site; an Odyssey parks there, a shuttle founds an outpost
station with a Station Kit (as in any orbit). It is **listed only once discovered** (navigation, the Odyssey's bridge, the
galaxy map's place lists, the PDA) — see Discovery.

| id (= dimension = sky profile) | where (star, system) | sites | reason to go |
|---|---|---|---|
| `derelict_field` — Outer Belt Graveyard | Sol, own system `outer_belt`, 11 au (an interplanetary journey from Saturn: 979 base fuel, ~6 min) | freighter **Brightwater**, survey ship **Lantern**, the **gravity eddy** | cargo (titanium, iridium, metals), salvage, two **Flight Recorders** (Derelict Salvage) |
| `abandoned_station` — Threshold Station | Halcyon (body Tarrow) | **Threshold Station** (hub, four arms), the **signal** on its mast | the **Station Archive** (Station Archives), stores, reactor salvage; three hazards; the signal |
| `elysian_derelict` — the ark Amaranth | Elysian (body Corvane) | seed ark **Amaranth**, the **strange object** | the seed vault: every crop of Earth + **Ark Seed Core** (Ark Genetics) |
| `ember_nebula` — Ember Nebula | Obsidian | gas-skimming **Cinder Rig** (with an old collector), the **plasma lattice** | **nebular gas** (Nebula Gas Collector, only here); Nebular Chemistry |
| `erebus_black_hole` — Erebus | Nyx (body erebus) | observation post **Erebus Watch** (a Horizon Array, flat batteries) | the long observation → **Singularity Dataset** (Singularity Physics); the tidal zone |

Within a star system each is a short hop (160 base fuel, 45 s). Place layout: the sites stand 60–160 blocks from (0, 100,
0), where the first outpost station is founded (kept free), and below the Odyssey's berth at (0, 140, 60)
(`DeepSpaceSites.ARRIVAL`, used through a one-line hook in `Odysseys.arrive`). Between them drifts the place's scenery
(ice and rock in the belt, ember rock in the nebula, debris elsewhere; one body in some chunks within 512 blocks).
Dimensions use `orbit_void`, a fixed biome and `fixed_time` 6000 (exteriors lit; interiors dark).

**Tether**: a spacewalker within 64 blocks of a site's box is anchored (`DeepSpaceContent.anchored`, one-line hook in
`SurvivalTicker.tooFar`), like a station, a parked Odyssey or one's own ship. Beyond that the usual tether reels to the
nearest station/Odyssey.

## The sites ✅ (`deepspace.Designs`, placed by `DeepSpaceSites` / `SitePlan`)
A site is a **plan** (every block, computed once per world from the site and the seed) placed **chunk by chunk** by the
feature `starhaven:deep_space_site` — so ships can be 70–100 blocks long. Rooms all have a purpose and something in them.
- **Brightwater** (freighter, ~70 blocks, dark plating, faded orange livery): tapered bridge (cracked viewports, helm,
  consoles, a locker), crew deck (bunks, galley, lockers), two cargo holds (concrete containers in the line's colours with
  barrel hatches, a catwalk, burst containers; hold B torn open, three containers drifted out), engineering (a gutted
  reactor stack, pipes, console, a locker), twin scorched engines, radiator fins, antenna. 3 logs.
- **Lantern** (survey ship, grey-white with a teal stripe): bridge, sensor dome (glass, a telescope, lab benches), labs
  (benches, rack, research station, the science locker); broken in two — the stern (probe bay with a probe on its
  cradle, engine) drifts 8 blocks behind. 3 logs.
- **Amaranth** (seed ark, ~100 blocks): bridge, sleeper bay (28 empty cryo pods, frost), three glass garden drums around
  the spine (dead planters; drum 2 shattered; drum 3 still green with a flowering azalea tree), the armoured seed vault,
  engine. 4 logs.
- **Threshold Station** (weathered station panels): octagonal hub (consoles, displays, 2 logs) under a comms mast with
  the signal source in its cage and a dish; four arms to modules — observatory (glass dome, telescope, the archive; its
  arm broke: cross the gap on a spacewalk), reactor (hazard frames, the leaking core), power room (battery banks, three
  arcing conduits), habitation (bunks, galley, two lockers, the hull breach); two solar wings (one snapped), docking ring.
- **Erebus Watch**: crew module (bunks, galley, lockers, consoles), an observation dome facing the hole, an instrument
  platform with the pre-placed **Horizon Array** (unpowered), a battery and cable, railings, radiators. 3 logs.
- **Cinder Rig**: deck with railing, truss legs, three gas tanks, the intake mast and funnel with a feed line to the old
  **Nebula Gas Collector** (clear of the funnel: it works where it stands), a crew hut (locker, log), ember rock it was
  anchored to. 2 logs.

**Logs** (`ship_log`, 21 records, `log.starhaven.deep.<n>`): right-click shows a title and text in chat — what happened
and often what to look for; nothing is required. Ten read → advancement `deep_space_logs`.

**Loot** (`starhaven:chests/deep_space/<name>`): `derelict_bridge` (Flight Recorder), `derelict_crew`, `derelict_cargo`,
`derelict_engineering`, `derelict_science` (Flight Recorder), `ark_seed_vault` (Ark Seed Core + seeds of every crop),
`ark_stores`, `station_archive` (Station Archive), `station_reactor`, `station_engineering`, `station_stores`,
`erebus_watch` (always 2 Photonic Crystals: the array can start on the first visit), `nebula_rig` (always 4 Sample
Canisters for the collector).

## Hazards ✅ (`deepspace.Hazards`; Threshold Station) — bounded and telegraphed
| hazard | block | acts within | warning first | effect | way out |
|---|---|---|---|---|---|
| hull breach | `hull_breach` | 6 blocks | vapour streams toward it, a hiss every 2 s, action bar from 10 blocks, hint | dragged toward the tear (0.012–0.042 b/t); within 1.5 blocks 1 damage / 2 s | sneak (hold the rails); a Structural Panel seals it for good (→ hull; advancement `deep_space_patch`) |
| radiation leak | `leaking_reactor_core` | 7 blocks | green motes, a hum, action bar from 11 blocks, hint | dose +4/s (+1 with Radiation Shielding) on top of open space's | leave; the dose fades; the core cannot be removed |
| power arcs | `arc_conduit` | 2.5 blocks | every 100 ticks: 30 ticks of sparks, crackle, glow (light 12), action bar from 6 blocks | 3 damage, slowness, knock-back | keep away; a pickaxe takes it apart between arcs (drops 1–3 salvaged components) |
Every hazard spares creative/spectator players and acts only while its chunk is loaded (block entity `deep_space_emitter`).

## Anomalies ✅ (`deepspace.Anomalies`) — each with its own effect and its own way to be observed
| anomaly | where | effect (bounded) | scan (discovery id) | payoff |
|---|---|---|---|---|
| gravity eddy | outer belt | everything loose within 12 blocks slowly circles it; surges (stronger) 100 of every 400 ticks; violet spiral | any time (`anomaly_gravity_eddy`) | blueprint `upgrade_efficient_engine_eddy` |
| plasma lattice | Ember Nebula | discharges 40 of every 240 ticks: flash (light 15), sparks; harmless Glowing within 4 | only mid-discharge (`anomaly_plasma_lattice`) | blueprint `superconductor_plasma` |
| signal source | Threshold mast | bursts 60 of every 300 ticks: three short tones and a long one, a ring of light; suit radio message within 24 | only while transmitting (`anomaly_signal_source`) | makes the **Erebus survey** resolvable |
| strange object | near the ark | awake 120 of every 600 ticks: within 6 blocks slowness + slow falling, dropped items hang still | only while awake (`anomaly_strange_object`) | blueprint `photonic_crystal_object` |
All four scanned → advancement `deep_space_anomalies`. Hint `anomaly` explains cycles.

## Machines ✅
- **Nebula Gas Collector** (`nebula_gas_collector`, block/item/block entity/menu): only in the Ember Nebula, only under
  open space, only with power — 140 E/t, 600 ticks per empty Sample Canister → 1 Nebular Gas. Statuses `idle, working,
  no_power, full, no_input, wrong_place, no_sky`. Pauses when unloaded. Blueprint: Station Archives.
- **Horizon Array** (`horizon_array`): only at Erebus, under open space, outside the tidal zone — 2 Photonic Crystals and
  200 E/t for 15 min × `capstone.time_percent` → 1 Singularity Dataset. Statuses add `tidal`. Pauses when unloaded.

## Erebus' tidal zone ✅ (`deepspace.TidalZone`)
The hole lies toward +X. x ≥ 260: warning band (HUD says how far the line is, light streaks, hint `tidal_zone`, nothing
else). x ≥ 320 (a line of red `tidal_buoy` lights every 32 blocks, z ±512, at y 64/100/136): pushed back 0.35 b/t (the
craft you ride is pushed instead), nausea; on foot after 3 s, 2 damage every 2 s. On foot the suit tether reels you in
long before (the post anchors to x ≈ 200), so the zone mattered to shuttles in Stage 5 local flight (since Stage 7K a
ship there only ground-maneuvers within 24 blocks of where it arrived).

## Discovery ✅ (Deep-Space Observatory anomaly surveys, `SurveyTarget.Kind.ANOMALY`; survey id = place id)
| survey | resolvable when the player knows | calibration (consumed once) | length | teaches |
|---|---|---|---|---|
| `derelict_field` "Transponder echoes" | — (the observatory alone) | 2 Photonic Crystal | 10 min | `research_site_derelict_field` |
| `abandoned_station` "Old beacon" | `research_derelict_salvage` | 1 Flight Recorder | 12 min | `research_site_abandoned_station` |
| `elysian_derelict` "Lost ark" | `research_station_archives` | 1 Station Archive | 12 min | `research_site_elysian_derelict` |
| `ember_nebula` "Emission nebula" | `research_station_archives` | 2 Photonic Crystal + 1 Superconductor | 12 min | `research_site_ember_nebula` |
| `erebus_black_hole` "Gravitational lens" | `anomaly_signal_source` | 2 Nebular Gas | 20 min | `research_site_erebus_black_hole` |
No luck, no circularity; the travel itself still needs each star's route (Halcyon, Elysian, Obsidian, Nyx). The result
ids start with `research_`, so crews share them. Arriving also records the place (and `visited_<place>`). Hook: anomaly
surveys call `DeepSpaceContent.surveyed` from `DeepSpaceObservatory.teach` (advancement `deep_space`, hint
`deep_space_survey`). The observatory now lists 8 targets (max 15).

## Science ✅ (appended to `science.Research`)
| research | sample | unlocks (Fabricator) |
|---|---|---|
| `research_derelict_salvage` | Flight Recorder | `energy_cell_salvage`, `upgrade_fuel_pod_salvage`, `station_kit_salvage`; the station survey |
| `research_station_archives` | Station Archive | `nebula_gas_collector`, `horizon_array`, `suit_radiation_shielding_archive`; the ark and nebula surveys |
| `research_ark_genetics` | Ark Seed Core | `hydroponic_tray_ark`, `space_ration_ark` |
| `research_nebular_chemistry` | 4 Nebular Gas | `energy_cell_nebular` |
| `research_singularity_physics` (needs Nebular Chemistry) | Singularity Dataset | `upgrade_interstellar_drive_singularity`, `upgrade_ion_drive_singularity` |
**For Propulsion** (🛠, not wired here): `research_singularity_physics` is the intended gate of a late drive upgrade
(the brief's "long observation project for the propulsion progression"); `Upgrade.java` was left to that workstream.

## Ids
Blocks (item = block unless marked): `derelict_hull`, `scorched_hull`, `livery_hull`, `rusted_grating`,
`cracked_viewport`, `emergency_light`, `dead_console`, `broken_machinery`, `cryo_pod`, `weathered_panel`,
`weathered_floor`, `ember_rock`, `nebula_gas_collector`, `horizon_array`; fixtures without item (unbreakable, as station
cores; they belong to their sites): `ship_log`, `tidal_buoy`, `hull_breach`, `leaking_reactor_core`, `gravity_eddy`,
`plasma_lattice`, `signal_source`, `strange_object`; `arc_conduit` (no item; a pickaxe yields salvage). Items:
`flight_recorder`, `station_archive`, `ark_seed_core`, `nebular_gas`, `singularity_dataset`. Block entities:
`deep_space_emitter`, `nebula_gas_collector`, `horizon_array`. Menus: `nebula_gas_collector`, `horizon_array`. Feature
`deep_space_site`. Dimensions/types/biomes: the five place ids. Creative tab `starhaven:deep_space`. Hints:
`deep_space_survey`, `arrive_<place>` ×5, `ship_log`, `hull_breach`, `radiation_leak`, `power_arcs`, `anomaly`,
`tidal_zone`. Advancements (branch under `saturn`): `deep_space`, `deep_space_derelict`, `deep_space_station`,
`deep_space_ark`, `deep_space_nebula`, `deep_space_black_hole`, `deep_space_logs`, `deep_space_patch`, `deep_space_gas`,
`deep_space_anomalies`, `deep_space_horizon`. PDA chapters: `deep_space`, `place_derelict_field`,
`place_abandoned_station`, `place_elysian_derelict`, `place_ember_nebula`, `place_erebus`, `deep_space_science`.

## Skies ✅ (data: `assets/starhaven/skies/<place>.json`)
Belt: Morrow (dark icy dwarf with tholin plains) below, a small hard Sun. Station: Tarrow (banded teal/amber giant with a
storm oval). Ark: Corvane (ice giant with a faint ring), Elysian's nebulae. Nebula: seven large ember/rose/gold nebula
sprites all around, a sparse warm starfield, Obsidian small and orange. Erebus: black shadow, photon ring, an emissive
accretion disk almost edge-on and a lensed halo (the disk's far side over and under the shadow), the Nyx Veil behind.
**Renderer extension (data-driven, small)**: `SkyProfile.Rings.emissive` (additive, unshaded — an accretion disk) and
`SkyProfile.Body.halo` (a camera-facing additive glow around a body: lensing as a texture); old constructors kept.
Textures: `tools/art/generate_sky_textures_stage6_deepspace.py` (`px_morrow`, `px_tarrow`, `px_corvane`(+rings),
`px_ember_nebula`, `px_erebus`, `erebus_disk`, `erebus_lens`, `nebula_ember{,_rose,_gold}`), sheet
`docs/art/contact_sheet_sky_stage6_deepspace.png`. Audio: the Stage 6 sets by keyword (`AudioHooks.DEEP_SPACE_SITE`);
biome music `music.derelict` (belt, station, ark) and `music.deep_space` (nebula, Erebus).

## Generators
`tools/data/generate_stage6_deepspace_worlds.py` (dimensions, biomes, feature, block loot, tags, site loot),
`tools/data/generate_stage6_deepspace_data.py` (all text, logs, advancements, PDA — merged, key order kept),
`tools/art/generate_textures_stage6_deepspace.py` (38 block + 5 item textures, models, blockstates,
`docs/art/contact_sheet_stage6_deepspace.png`), the sky generator above. All idempotent.

## Merge notes (shared files, each edit marked "Stage 6H")
`Planets` (5 entries in `ALL`, star distances), `Travel.options` (1 line: hide undiscovered orbits), `Odysseys` (routes
filter; arrival point), `SurvivalTicker.tooFar` (site anchor), `DeepSpaceObservatory.teach` (anomaly hook),
`Research` (5 entries appended after Nyx — keep order), `Discoveries.ALL`, `Hints.ALL` (after Propulsion's),
`FabricatorRecipes` (1 line), `Starhaven` (init after PropulsionContent), `StarhavenClient`, `PdaScreen` (2 filters),
`GalaxyMapScreen` (place lists filtered by discovery; 2 helpers), `SkyProfile`/`CelestialRenderer` (halo, emissive
rings), `ElysianGameTests` (the Elysian place list excludes the ark), `ClientShots` (one early return), gametest
`fabric.mod.json`, `build.gradle` (`deepSpaceCheck`, `deepspaceClientshots`), `en_us.json`, handbook files, tags
(`mineable/pickaxe`, `needs_stone_tool`, `power_conductors`). After a merge run the two deep-space data generators again.
The outer belt sits at 11 au so that interplanetary journeys stay shorter than the shortest interstellar crossing
(`PropulsionGameTests.durationsGrowWithDistance`).

## Tests (2026-12-02; details in `docs/TESTING.md`, "Stage 6H — Deep Space")
- ✅ GameTests 187/187 on the merged branch (15 in `DeepSpaceGameTests`).
- ✅ `runDeepSpaceCheck` (dev dedicated server, port 25800): 55 PASS, 0 FAIL — every site generated and matched with its
  plan, loot tables, the site machines able to work, scenery, the buoy line, anomalies and conduits cycling, 2.3-9.4 ms/tick.
- ✅ Real client: 34 screenshots in `docs/screenshots/stage6_deepspace/` (`runDeepspaceClientshots`, marker
  `deepspace-shots`, world copied from `build/deepspacecheck/world` to `build/deepspaceclient/saves/deepspace`).
- 🛠 Not tested: production JAR on a dedicated server/production client (lead), a real shuttle trip and outpost founding,
  full-length surveys/observation in real time, the tidal zone on a craft, audio, multiplayer crews.
