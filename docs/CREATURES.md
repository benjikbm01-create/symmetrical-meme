# Starhaven — wildlife (Stage 5C)

Legend: ✅ implemented · 🛠 planned. Europa is the first world with life: five original species under the ice, built
on a reusable creature architecture that later worlds (Viridia forests, Neridia ocean, Aetheris crystal, Vulkar
volcanic) can extend with new species definitions and models instead of new AI code.

Contact sheet: `docs/art/contact_sheet_creatures.png`; per-species model sheets (views, glow, three swim poses from the
same formulas as the game, scale with a player, atlas): `docs/art/creature_preview_<id>.png`; in-game screenshots:
`docs/screenshots/stage5_creatures/`.

## Species ✅

| Species (id) | Where | Behaviour | Spawning (category, weight, group) | Own cap |
|---|---|---|---|---|
| **Frostglint** (`frostglint`) — finger-long darter, ice-blue back, silver flanks, cyan photophores, glowing brow lure, shard dorsal sail, forked lit tail | Water 1–14 blocks under the ice, ≥ 2 above the floor | Schools behind a leader (formation slots); scatters from swimmers, moving vehicles and Ribbonjaws; curious about submersibles and lamps (circles at 4–5 blocks); flees what hurts it | water ambient, 25, 4–7 | 14 within 16 blocks |
| **Ventshell Grazer** (`ventshell`) — dog-sized armoured grazer: four rust-rimmed basalt plates with sulfur crust, amber heat pits, long feelers, five jointed leg pairs, paddle tail fan | Within 8 blocks over the sea floor near a hydrothermal vent (8 blocks across, 3 up/down from the floor below), under ≥ 4 blocks of water; settles onto the floor when it spawns | Walks to a vent, grazes beside it, moves on; shy of bright lamps (backs away from headlights and helmet lamps); slightly heavier than water so it stays on the floor | the axolotl category (its own small cap of 5: Europa has no axolotls, and sharing the water-creature cap left the Ribbonjaws all the slots), 8, 1–2 | 3 within 24 |
| **Lantern Bell** (`lantern_bell`) — translucent stepped bell with lit ribs and hem, gold core lantern (drawn full-bright inside the bell), four flaring rim flaps, frilled arms, eight beaded tentacles | Water inside the ice shell: ≤ 8 blocks under ice, enclosed by solid blocks on ≥ 2 sides within 6, block light ≤ 6 | Moves in pulses (thrust follows the bell beat); drifts toward lights and keeps 2.5 blocks off | underground water creature, 10, 1–3 | 5 within 24 |
| **Ribbonjaw** (`ribbonjaw`) — 3.3-block violet-black ribbon eel, continuous iridescent fins, flat head with four green eyes, fangs, underslung jaw, magenta chevrons | Mid-water 1–10 blocks above the floor, ≥ 8 below the ice | Territorial around its spawn point; hunts Frostglints (a catch feeds it for 1–1.5 min). **Warning:** a player within 6 blocks is watched — it holds broadside 3.5 blocks off, gapes, strobes its chevrons and rings (faster the longer you stay) and the player gets an action-bar message. Only after ~3.5 s lingering within 4.5 blocks, outside a vehicle, does it dash (≤ 1.5 s) and nip once (the mob attack, 2 damage = 1 heart on Easy/Normal, 3 on Hard); then it backs off for 10 s. Never chases beyond its territory; never bites through a submersible | water creature, 4, 1 | 1 within 64 |
| **Veilwhale** (`veilwhale`) — the rare giant, 6.6 blocks long with 7-block veil fins: stepped whale head with a long mouth line, amber eyes, herringbone spots, violet flank photophores, filter-comb curtain, lit fin hems, crescent fluke | Deep open water: ≥ 16 blocks under the ice, ≥ 6 above the floor, open water 10 blocks in all four directions at two heights | Slow cruise with a vertical body wave; opens its mouth on the glowing combs every 18 s (filter feeding, synced gape); curious about submersibles (circles at ~8 blocks); ignores swimmers; never pushed around | water creature, 2, 1, **and** only in one of three 512×512 regions (fixed by the world seed), only 1 in 40 otherwise-valid attempts, and at most one natural spawn per world every 10 minutes (memory only) | 1 within 192 blocks |

Every species is harmless except the Ribbonjaw's single, announced nip. No loot (none had a meaningful use yet; a gland
item would need a recipe first — see limitations). XP: 1 (Veilwhale 10).

## Architecture ✅

| Piece | Role |
|---|---|
| `creature.Species` | All of a species as data: world (planet id, dimension, biomes), medium (`WATER`; `LAND`/`AIR` reserved), habitat (`UNDER_ICE`, `ICE_CAVE_WATER`, `VENT_FIELD`, `MID_WATER`, `DEEP_OPEN_WATER`), traits (`SCHOOLING`, `CURIOUS`, `SKITTISH`, `TERRITORIAL`, `NOCTURNAL`, `LIGHT_ATTRACTED`, `LIGHT_REPELLED`, `VENT_DWELLER`, `BOTTOM_DWELLER`, `HUNTER`, `FILTER_FEEDER`, `DRIFTER`, `RARE`), feeds-on list, size, health/attack/speed/turn rate/max pitch, spawn category/weight/group, density cap/radius, habitat band (water under the ceiling / above the floor), rarity, swim beat, sounds. |
| `creature.CreatureSpecies` | The five Europa definitions. |
| `creature.Wildlife` | The contract the goals use (steer, random spot, can-go, habitat band, home, display value) — a land/air base implements it with its own movement and gets every goal. |
| `creature.AquaticCreature` | The water base (`WaterAnimal`): direct steering (`SwimControl`: yaw/pitch at the species' turn rate, thrust along the heading, drag 0.9, neutral buoyancy; drifters pulse; bottom dwellers sink slightly), flop when stranded, synced 0–100 display value, filter feeding, sounds, client animation state (swim phase/amount, turn bend, pitch, glow — plain numbers, no client classes). |
| `creature.CreatureGoals` | Shared goals, picked by traits. Priorities: territory 0, flee 1, back to band/home 2, hunt 3, lights/vents 4, school 5, wander 6. Every neighbour query is a bounded box (≤ 24 blocks, ≤ 12 neighbours for schools) run every 5–60 ticks. |
| `creature.CreatureSpawning` | Biome spawners (Fabric biome modification: no world data changed), the placement predicate, bounded column probes, density counts. |
| `creature.Creatures` | Registers one entity type per species (attributes, `IN_WATER` placement + predicate) and maps species ↔ type. Types are fields of `ModEntities`. |
| `creature.CreatureSounds` | Resolves `starhaven:creature.<id>.<event>` if registered, else the vanilla fallback in the definition, else silence. |
| `client.creature.*` | `CreatureGeometry` (generated), `CreatureModel` (rest pose + animator; "lantern" parts drawn full-bright in the main pass), `CreatureRenderer` (pitch around the body's middle, ±size per individual from the UUID, translucent bell, glow layer via `RenderType.eyes` with per-species brightness), `CreatureAnimations` (swim formulas), `CreatureRenderers` (registration). |
| `tools/art/generate_creatures.py` | Geometry, texture/glow painting, Java output and previews for all species (`ANIMS` mirrors `CreatureAnimations`). |
| `tools/data/generate_creature_data.py` | Names, PDA entries, warning text (merged into `en_us.json`). |

**Adding a species:** a `Species` definition, an entity type field in `ModEntities` (`Creatures.register`), a model in
`generate_creatures.py`, an animator and a `CreatureRenderers.register` line, text in `generate_creature_data.py`.

### Spawning and population ✅
- Natural spawning is vanilla's, so the per-player category caps apply (20 water ambient, 5 water creatures, 5 cave
  water creatures, 5 in the axolotl category for floor dwellers, per 17×17-chunk area; each can be overshot by one
  spawn group), as do the 24-block minimum distance from players and the despawn distances (ambient 64 / others 128
  blocks; random despawn beyond 32). Worst case per player area: 48 animals.
- The placement predicate (`CreatureSpawning.canSpawn`) refuses: other worlds; any water without a **solid ceiling**
  above it (open surface, leads open to the sky); air; positions outside the species' band; habitat specifics (vent,
  enclosure + darkness, open water); and positions where the species' density cap is reached. Probes are bounded
  (≤ 97 blocks up/down a column, 4 horizontal rays; vent searches check each chunk section's block palette first
  and read blocks only in sections that can hold a vent).
- **Nothing is simulated or tracked while unloaded:** wildlife is not written to disk unless made persistent (name
  tag), so an unloading chunk forgets its animals and natural spawning repopulates when a player returns.

### Scanning and the PDA ✅
- The scanner aims at blocks as before and at animals in view (up to 8 blocks, hitboxes padded 0.3, not through
  blocks). An unscanned animal reads as **"Unknown lifeform"** on the scanner HUD; after 1.5 s it is catalogued as
  `creature_<species>` (discovery message and sound).
- The PDA database lists a species only once scanned (no auto-reveal), under its planet, with behaviour, habitat,
  adaptations and materials (four short lines sized to the pane).

### Sounds ✅ (placeholders)
Each species names `starhaven:creature.<id>.<event>` for `ambient`, `hurt`, `death` and its signal (`scatter`,
`pulse`, `warn`, `bite`, `song`) and a flop (`starhaven:creature.<id>.flop`). Until the audio work registers those
events, subtle vanilla fallbacks play (tropical fish, turtle, glow squid, axolotl, cod, dolphin at low pitch, amethyst
chime/resonate for signals). Registering an event with the same id replaces the fallback with no code change.

## Testing

### GameTests ✅ (`CreatureGameTests`, 6 tests; 45 in all with the existing 39)
- `creatureSpeciesAreRegistered` — ids, attributes, `IN_WATER` placement, category, discovery, listed in the Europa
  biomes' spawners (after the Fabric biome modification), not saved unless persistent.
- `creatureSpawnRulesFollowHabitats` — in a built 3×16×3 tank under Europa ice: Frostglint just under the ice yes / on
  the floor no; Ribbonjaw mid-water yes / under the ice no; Lantern Bell in enclosed dark water yes; Veilwhale never
  in a shaft; Ventshell needs a vent, yes on the floor or a few blocks over it, no high above it; the natural
  predicate refuses the overworld; with the ceiling removed nothing spawns anywhere in the column, and nothing in air.
- `creaturePopulationCapsHold` — 14 Frostglints block a 15th, 13 allow one; one Veilwhale keeps others out 40 blocks
  away; the giant's cap/radius/rarity; about a third of 900 regions are giant regions; the 10-minute cooldown starts.
- `scannerCataloguesACreature` — the scanner aims at a Frostglint in water, shows "Unknown lifeform", 30 use ticks
  catalogue `creature_frostglint` only; a wall blocks scanning.
- `ribbonjawWarnsBeforeItBites` — a survival player 3 blocks from a Ribbonjaw: warned from tick 2, bitten at tick 92
  (≥ 60 ticks of warning), health 20 → 18, one nip (same numbers in every run).
- `frostglintFleesASwimmer` — a Frostglint 2.7 blocks from a survival player darted away (10.3, 7.1 and 6.2 blocks
  after 3 s in three runs).

Results (2026-12-01, dev GameTest server): the first three runs failed `ribbonjawWarnsBeforeItBites` because the
test's player was the GameTest helper's creative mock player, which wildlife rightly ignores (no damage); with a
survival player the six creature tests passed in every run since (4 runs); the final run passed **45/45**. The
pre-existing `marsRegionsAndTerrain` timing check (< 15 ms per chunk, wall clock) failed in 2 of 7 runs while the
4-core machine was shared with other agents' clients/servers (load average 8–11: 22.8 and 33.7 ms; 10.2 ms in the
final run). Nothing in 5C touches Mars terrain.

### Real natural spawning on a dev dedicated server ✅ (selftest phase 7, fresh world, real player)
`Stage4Loop` re-boards the Selkie under Europa's ice after its own checks and waits 30 s; nothing is spawned by the
harness. Counts within 128 blocks of the sub (three fresh-world runs, the last two after the spawn tuning):

| Run | Frostglint | Ventshell | Lantern Bell | Ribbonjaw | Veilwhale | Loaded total | Server |
|---|---|---|---|---|---|---|---|
| 1 (Ventshell shared the creature cap) | 24 (y 21..30) | 0 | 5 (y 37..40) | 4 | 1 (y 20, 90 blocks) | 34 | 20 TPS during the wait |
| 2 (own cap, floor snap) | 20 (y 23..32) | 3 (y −16..−11) | 6 (y 37..43) | 4 | 1 (109 blocks off, a neighbouring giant region) | 34 | 9.2 ms/tick |
| 3 (+ giant cooldown) | 26 (y 23..35) | 3 (y −15) | 5 (y 37..41) | 5 | 0 | 39 | 10.9 ms/tick |

All animals were under the ice (y < 46); Frostglints in the top band under the shell, Lantern Bells in the shell's
cave water, Ventshells and Ribbonjaws near the floor (−16..−1). Server tick time is the average of the last 100 ticks
with ~35 animals loaded, measured while other agents loaded the machine (load average ~8–11); the 30-s wait took 30 s
of wall time (no lag). Phase 7 passed in full each time.

### Production dedicated server ✅
`build/libs/starhaven-0.4.0-stage4.jar` (this branch) + Fabric API 0.116.18 on a plain Fabric 1.21.1 server (`nogui`,
offline): started (Done in 12.6 s), all five species summoned into Europa's ocean from the console and still alive
after 10 s of ticking; clean stop. No client class is touched by the common code (only `client.creature` uses
rendering classes).

### Real client screenshots ✅
`creature-shots` marker in `build/clientrun` → `ClientShots.planCreatures`: a spectator camera with night vision and
conduit power (what the Selkie's floodlights give) at the vent field of Europa's abyssal site, about 4 blocks above
the sea floor. **The harness places each animal for its close-up** (AI off so it stays in frame; it still animates),
then a scene with live AI, the same scene without night vision/conduit (only the animals' light), a school under the
ice, and the PDA after scanning all five. 14 shots, looked at and iterated (fin colours that read as teeth, a gape too
wide, PDA text overflowing its pane, a whale too boxy were all fixed from them); JPEGs in
`docs/screenshots/stage5_creatures/`:
`c_0_vent_field`, `c_1_frostglint`, `c_2_frostglint_side`, `c_3_ventshell`, `c_4_lantern_bell`, `c_5_ribbonjaw`,
`c_6_ribbonjaw_warning`, `c_7_veilwhale`, `c_8_veilwhale_feeding`, `c_9_scene`, `c_9_scene_later`,
`c_9_scene_glow_only`, `c_10_under_the_ice`, `c_11_pda_ribbonjaw`.

## Honest limitations
- Movement is direct steering, not pathfinding: animals pick reachable points by line-of-sight checks and can bump
  into terrain on the way (they then pick a new point). Big animals in tight places can scrape walls.
- The Veilwhale's hitbox (3×2) is smaller than its model (fins reach ~3.4 blocks out); terrain can clip its fins.
- No loot and no specimen tank yet (no meaningful use for a creature item in 5C).
- Sounds are vanilla placeholders until the `creature.*` events exist.
- Underwater screenshots use night vision + conduit power; in plain darkness only the bioluminescence and vent glow
  show (see `c_9_scene_glow_only`). The Europa sky (stars) is drawn beyond the loaded terrain under water — a
  pre-existing look of the Stage 4 sky, not changed here.
- `NOCTURNAL` is implemented (longer rests by day) but no Europa species uses it (the ocean is always dark).
- The giant's 10-minute cooldown lives in memory: a server restart forgets it (by design nothing about wildlife is
  saved). Rarity was tuned on three 30-s samples; how often players meet a Veilwhale over long dives was not measured.
- Not tested with a real player in a real client swimming among natural spawns (the screenshots stage animals; the
  natural-spawn counts come from the dev server with a joined test player).
- The preview animations in `generate_creatures.py` mirror the Java formulas except two tiny idle terms (Ventshell
  leg twitch, bell squeeze).
- Ventshells use the axolotl mob category purely for its separate cap; anything that lists mobs by category shows
  them under "axolotls".
