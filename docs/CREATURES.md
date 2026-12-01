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
| **Ventshell Grazer** (`ventshell`) — dog-sized armoured grazer: four rust-rimmed basalt plates with sulfur crust, amber heat pits, long feelers, five jointed leg pairs, paddle tail fan | Sea floor (≤ 2 blocks above it) within 8 blocks of a hydrothermal vent, under ≥ 4 blocks of water | Walks to a vent, grazes beside it, moves on; shy of bright lamps (backs away from headlights and helmet lamps); slightly heavier than water so it stays on the floor | water creature, 8, 1–2 | 3 within 24 |
| **Lantern Bell** (`lantern_bell`) — translucent stepped bell with lit ribs and hem, gold core lantern (drawn full-bright inside the bell), four flaring rim flaps, frilled arms, eight beaded tentacles | Water inside the ice shell: ≤ 8 blocks under ice, enclosed by solid blocks on ≥ 2 sides within 6, block light ≤ 6 | Moves in pulses (thrust follows the bell beat); drifts toward lights and keeps 2.5 blocks off | underground water creature, 10, 1–3 | 5 within 24 |
| **Ribbonjaw** (`ribbonjaw`) — 3.3-block violet-black ribbon eel, continuous iridescent fins, flat head with four green eyes, fangs, underslung jaw, magenta chevrons | Mid-water 1–10 blocks above the floor, ≥ 8 below the ice | Territorial around its spawn point; hunts Frostglints (a catch feeds it for 1–1.5 min). **Warning:** a player within 6 blocks is watched — it holds broadside 3.5 blocks off, gapes, strobes its chevrons and rings (faster the longer you stay) and the player gets an action-bar message. Only after ~3.5 s lingering within 4.5 blocks, outside a vehicle, does it dash (≤ 1.5 s) and nip once (2 damage on Normal, 1 heart); then it backs off for 10 s. Never chases beyond its territory; never bites through a submersible | water creature, 4, 1 | 1 within 48 |
| **Veilwhale** (`veilwhale`) — the rare giant, 6.6 blocks long with 7-block veil fins: stepped whale head with a long mouth line, amber eyes, herringbone spots, violet flank photophores, filter-comb curtain, lit fin hems, crescent fluke | Deep open water: ≥ 16 blocks under the ice, ≥ 6 above the floor, open water 10 blocks in all four directions at two heights | Slow cruise with a vertical body wave; opens its mouth on the glowing combs every 18 s (filter feeding, synced gape); curious about submersibles (circles at ~8 blocks); ignores swimmers; never pushed around | water creature, 2, 1, **and** only 1 in 6 otherwise-valid attempts | 1 within 192 blocks |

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
  water creatures per 17×17-chunk area), as do the 24-block minimum distance from players and the despawn distances
  (ambient 64 / creatures 128 blocks; random despawn beyond 32).
- The placement predicate (`CreatureSpawning.canSpawn`) refuses: other worlds; any water without a **solid ceiling**
  above it (open surface, leads open to the sky); air; positions outside the species' band; habitat specifics (vent,
  enclosure + darkness, open water); and positions where the species' density cap is reached. Probes are bounded
  (≤ 97 blocks up/down a column, 4 horizontal rays, a 17×9×17 vent box only for Ventshells).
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

### GameTests ✅ (`CreatureGameTests`, 6 tests; 45/45 with the existing 39)
- `creatureSpeciesAreRegistered` — ids, attributes, `IN_WATER` placement, category, discovery, listed in the Europa
  biomes' spawners (after the Fabric biome modification), not saved unless persistent.
- `creatureSpawnRulesFollowHabitats` — in a built 3×16×3 tank under Europa ice: Frostglint just under the ice yes / on
  the floor no; Ribbonjaw mid-water yes / under the ice no; Lantern Bell in enclosed dark water yes; Veilwhale never
  in a shaft; Ventshell needs a vent; the natural predicate refuses the overworld; with the ceiling removed nothing
  spawns anywhere in the column, and nothing in air.
- `creaturePopulationCapsHold` — 14 Frostglints block a 15th, 13 allow one; one Veilwhale keeps others out 40 blocks
  away; the giant's cap/radius/rarity.
- `scannerCataloguesACreature` — the scanner aims at a Frostglint in water, shows "Unknown lifeform", 30 use ticks
  catalogue `creature_frostglint` only; a wall blocks scanning.
- `ribbonjawWarnsBeforeItBites` — a survival player 3 blocks from a Ribbonjaw: warned from tick 2, bitten at tick 92
  (≥ 60 ticks of warning), health 20 → 18, one nip.
- `frostglintFleesASwimmer` — a Frostglint 2.7 blocks from a survival player darted to 10.3 blocks in 3 s.

### Real dedicated-server spawning (selftest phase 7)
See the results section below.

### Real client screenshots ✅
`creature-shots` marker in `build/clientrun` → `ClientShots.planCreatures`: a spectator camera with night vision and
conduit power (what the Selkie's floodlights give) at the vent field of Europa's abyssal site, about 4 blocks above
the sea floor. **The harness places each animal for its close-up** (AI off so it stays in frame; it still animates),
then a scene with live AI, the same scene without night vision/conduit (only the animals' light), a school under the
ice, and the PDA after scanning all five.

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
