# Creature specifications — Starhaven wildlife (public)

Asset brief for the 42 wildlife species of Starhaven (Fabric mod for Minecraft Java 1.21.1, mod id `starhaven`). Written for an external asset author who cannot see the code: every number here is read from the code (species builders, generated geometry, animators, renderer). Detailed animation data: `docs/assets/ANIMATION_SPECIFICATIONS.md`. Machine-readable list: `docs/assets/manifest/creatures.json`.

<!-- batch:shared:start scope=creature,wildlife -->
## Conventions every creature section relies on

These apply to all 42 sections below; each section repeats its own numbers so it can be handed over alone.

- **Engine.** Minecraft Java 1.21.1 + Fabric. Creatures are vanilla `ModelPart` trees: axis-aligned boxes (cubes)
  with a per-part pivot and rest rotation (any angle), per-part scale, box UV on one texture atlas. No meshes, no
  bone weights, no per-face UV. A Blockbench **"Modded Entity"** project (Java) maps 1:1 onto this. Per-face UV
  (Blockbench "Generic"/Bedrock per-face) cannot be used.
- **Space.** 16 px = 1 block. Feet stand on y = 0; the model faces **-Z (north)**; +X is the creature's left. (In
  Java model space -Y is up; Blockbench's Modded Entity export handles that.) The renderer adds yaw, the travel pitch
  around the body's middle, per-individual size jitter and the death tip-over; do not bake those in.
- **Textures.** `assets/starhaven/textures/entity/creature/<id>.png` plus `<id>_glow.png` of the same size: glow =
  transparent except the pixels that light up (photophores, seams, eyes, cores), drawn full-bright with additive
  blending at a per-frame brightness given in each section. Power-of-two sheets, 16 px per block of surface, at most
  256 x 256. Original, deliberate pixel art: clean shapes, coloured accents, lit details; no photo or noise textures,
  no recolours, nothing copied.
- **Translucent species** (Lantern Bell, Cloudbell, Nocturne, Icewisp) use the texture's alpha; their "lantern" groups
  are drawn full-bright inside the body and must keep their names.
- **Names are the contract.** The animator finds parts by name (`root.getChild("body").getChild("tail")`). A new model
  must keep every group named in its section (same parent chain), or say which names it changes so the animator can be
  updated with it. New extra groups are welcome (secondary motion), listed with their purpose.
- **Animation.** Today every creature is animated procedurally (formulas in `docs/assets/ANIMATION_SPECIFICATIONS.md`,
  added to the rest pose each frame). Deliver keyframed Blockbench animations named exactly as the clip tables say;
  Claude ports them to the game (keyframes or formulas) and wires them to the inputs below. Times: 20 ticks = 1 s.
- **Delivery format** (`bbmodel_entity`): `<id>/<id>.bbmodel` (model + animations), `<id>/<id>.png`,
  `<id>/<id>_glow.png`. Keep the hitbox; a model may overhang it (culling is inflated per species).

## The shared animation inputs (what can drive a clip)

| Input | Where it comes from | Range / timing |
|---|---|---|
| `swimPhase` (cycle phase) | client, every tick: `+= idleBeat*(1 - 0.8*rest) + beat*min(1.2, swimAmount)` | radians, wraps; per-species beat/idleBeat in each section |
| `swimAmount` (locomotion weight) | client: `+= (clamp(speed/refSpeed, 0, 1.4) - swimAmount)*0.15`; 0 while resting | 0 still, about 1 cruising, up to 1.4 fleeing/chasing |
| `bend` (turn) | client: yaw change / turn rate * 0.2, smoothed | signed, about -1..1 |
| `pitch` | client: clamped to the species' max pitch | applied by the renderer, not the model |
| **`DISPLAY`** | **synced byte 0..100** set by the server goals (meaning differs per species, see each section); client smooths it 30 %/tick | 0..1 on the client |
| **`REST`** | **synced byte** on land/air animals: 0 active, 1 perched/curled, 2 buried; client smooths it 12 %/tick | 0..1 on the client |
| `hurtTime` | vanilla, client-known: 10 -> 0 after each hit | ticks |
| `deathTime` | vanilla, client-known: 0 -> 20 while dying, then removed | ticks |
| `age` | client tick count + partial tick | free-running clock for idle sways |

What drives `DISPLAY` (server goals, `creature.CreatureGoals`):

| Goal | Who | DISPLAY |
|---|---|---|
| Feed | animals with a food block, not territorial, not filter feeders | 100 while browsing at a spot (60-140 ticks), 0 between spots |
| School | followers of a feeding leader (within 1.8 blocks) | copy the leader (100 / 0) |
| Filter feeding | Veilwhale | every 360 ticks: 90 ticks of `100*sin(pi*t/90)` |
| Territory | Ribbonjaw, Thornmaw, Slag Beetle | intruder within 6 blocks: 40 rising to 100 over 70 ticks of lingering within 4.5; strike (30 ticks), cooldown 200 |
| Fight | neutral, territorial and hostile animals with attack > 0 | 100 for the whole fight (up to 240-300 ticks), strike every 25 ticks |
| Hurt | everyone | set to 0 on each hit (and REST to 0) |

**Known gap (needs a small code change, Claude integrates it with the new assets):** a single strike/bite is not
synced. Strike clips in this document are marked *NEW*: they need an entity event (for example event byte 4 = strike)
sent by the fight/territory goals at the moment of the hit. Also, `DISPLAY` is overloaded: a neutral grazer shows its
feeding pose (head down) during a fight. A separate synced fight flag would let a herd animal charge with a distinct
pose; until then, design the feeding pose so it also reads as a lowered-head charge.

Priorities: **high** = the hostile hunters (they attack; players watch them closely), **medium** = territorial,
neutral, herd, mid-size and giant species, **low** = tiny ambient fish and fliers. Every species is
`needs_improvement`: the current models are deliberate but boxy procedural builds from `tools/art` and the brief is
to make them more organic and readable while keeping hitboxes, names and behaviour.
<!-- batch:shared:end -->

## Summary

| Id | Name | World | Medium | Temperament | Hitbox W x H (blocks) | Model W x H x L (blocks) | Texture | Priority |
|---|---|---|---|---|---|---|---|---|
| `starhaven:frostglint` | Frostglint | Europa | water | passive | 0.5 x 0.4 | 0.588 x 0.594 x 0.938 | 128 x 16 | low |
| `starhaven:ventshell` | Ventshell Grazer | Europa | water | neutral | 1 x 0.55 | 1.337 x 0.65 x 2.362 | 128 x 64 | medium |
| `starhaven:lantern_bell` | Lantern Bell | Europa | water | passive | 0.75 x 1.6 | 0.75 x 1.438 x 0.75 | 128 x 32 | medium |
| `starhaven:ribbonjaw` | Ribbonjaw | Europa | water | territorial | 1 x 0.6 | 0.688 x 0.594 x 3.438 | 128 x 64 | medium |
| `starhaven:veilwhale` | Veilwhale | Europa | water | passive | 3 x 2 | 6.838 x 1.7 x 5.625 | 256 x 256 | medium |
| `starhaven:mossback` | Mossback | Viridia | land | neutral | 1.3 x 1.5 | 0.963 x 1.569 x 3.075 | 128 x 128 | medium |
| `starhaven:spore_crawler` | Spore Crawler | Viridia | land | passive | 0.8 x 0.6 | 1.05 x 0.806 x 1 | 128 x 32 | medium |
| `starhaven:parasol_glider` | Parasol Glider | Viridia | air | passive | 0.6 x 0.35 | 1.688 x 0.312 x 1.375 | 128 x 32 | medium |
| `starhaven:glowmoth` | Glowmoth | Viridia | air | passive | 0.45 x 0.35 | 1 x 0.35 x 0.906 | 128 x 16 | low |
| `starhaven:reefdart` | Reefdart | Neridia | water | passive | 0.45 x 0.45 | 0.425 x 0.75 x 0.906 | 128 x 16 | low |
| `starhaven:lantern_slug` | Lantern Slug | Neridia | water | passive | 0.6 x 0.3 | 0.45 x 0.444 x 1.238 | 128 x 16 | medium |
| `starhaven:deepwing` | Deepwing | Neridia | water | passive | 2.4 x 0.8 | 4.5 x 0.562 x 3.562 | 256 x 128 | medium |
| `starhaven:seep_crab` | Seep Crab | Neridia | land | neutral | 0.6 x 0.35 | 0.95 x 0.469 x 0.769 | 128 x 16 | medium |
| `starhaven:cloudbell` | Cloudbell | Aetheris | air | passive | 1.2 x 1.6 | 1.5 x 2.25 x 1.5 | 128 x 64 | medium |
| `starhaven:shardwing` | Shardwing | Aetheris | air | passive | 0.6 x 0.4 | 1.312 x 0.375 x 1.188 | 128 x 16 | medium |
| `starhaven:cinder_skink` | Cinder Skink | Vulkar | land | passive | 0.7 x 0.35 | 0.812 x 0.375 x 1.875 | 128 x 16 | medium |
| `starhaven:ash_delver` | Ash Delver | Vulkar | land | passive | 0.9 x 0.6 | 1.025 x 0.675 x 1.812 | 128 x 32 | medium |
| `starhaven:windray` | Windray | Zephyria | air | passive | 2.2 x 0.7 | 2.875 x 0.25 x 2.45 | 128 x 64 | medium |
| `starhaven:puffkin` | Puffkin | Zephyria | air | passive | 0.5 x 0.5 | 0.375 x 0.812 x 0.375 | 128 x 16 | low |
| `starhaven:plumehorn` | Plumehorn | Zephyria | land | neutral | 0.9 x 1.2 | 0.487 x 1.519 x 1.544 | 128 x 32 | medium |
| `starhaven:shimmerhorn` | Shimmerhorn | Aurora | land | neutral | 1.2 x 1.9 | 0.675 x 2.094 x 2.35 | 128 x 64 | medium |
| `starhaven:glimmerkit` | Glimmerkit | Aurora | land | passive | 0.45 x 0.45 | 0.575 x 0.769 x 0.931 | 128 x 16 | medium |
| `starhaven:nightwisp` | Nightwisp | Aurora | air | passive | 0.7 x 0.35 | 1.375 x 0.125 x 1 | 128 x 16 | medium |
| `starhaven:thornmaw` | Thornmaw | Aurora | land | territorial | 1.1 x 1 | 0.625 x 0.875 x 2.125 | 128 x 32 | medium |
| `starhaven:pearlback` | Pearlback | Pelagia | water | passive | 1 x 0.5 | 1.512 x 0.5 x 1.094 | 128 x 32 | medium |
| `starhaven:sunskipper` | Sunskipper | Pelagia | water | passive | 0.4 x 0.3 | 0.863 x 0.375 x 0.812 | 128 x 16 | low |
| `starhaven:shore_strider` | Shore Strider | Pelagia | land | passive | 0.6 x 1.3 | 0.438 x 1.544 x 1.506 | 128 x 16 | medium |
| `starhaven:ore_grazer` | Ore Grazer | Ferrus | land | neutral | 1.2 x 1 | 1 x 1.031 x 1.938 | 128 x 64 | medium |
| `starhaven:ferrowing` | Ferrowing | Ferrus | air | passive | 0.55 x 0.35 | 1.812 x 0.25 x 0.875 | 128 x 16 | medium |
| `starhaven:storm_skimmer` | Storm Skimmer | Tempest | air | passive | 0.9 x 0.3 | 2 x 0.312 x 1.688 | 128 x 32 | medium |
| `starhaven:coil_snail` | Coil Snail | Tempest | land | passive | 0.8 x 0.8 | 0.537 x 0.812 x 1.238 | 128 x 32 | medium |
| `starhaven:slag_beetle` | Slag Beetle | Infernum | land | territorial | 0.8 x 0.5 | 0.95 x 0.431 x 1.125 | 128 x 32 | medium |
| `starhaven:ember_ray` | Ember Ray | Infernum | air | neutral | 1.4 x 0.4 | 2.625 x 0.188 x 1.938 | 128 x 64 | medium |
| `starhaven:lumenfly` | Lumenfly | Noctis | air | passive | 0.35 x 0.3 | 0.738 x 0.294 x 0.644 | 128 x 8 | low |
| `starhaven:duskhorn` | Duskhorn | Noctis | land | neutral | 0.9 x 1.6 | 0.55 x 1.812 x 2.312 | 128 x 64 | medium |
| `starhaven:gloomstalker` | Gloomstalker | Noctis | land | hostile | 1 x 0.9 | 1.062 x 0.856 x 1.944 | 128 x 32 | high |
| `starhaven:nocturne` | Nocturne | Noctis | air | passive | 2.6 x 2.4 | 2 x 2.562 x 2 | 128 x 128 | medium |
| `starhaven:rimeback` | Rimeback | Glacius | land | neutral | 1.3 x 1.4 | 0.787 x 1.562 x 1.919 | 128 x 64 | medium |
| `starhaven:icewisp` | Icewisp | Glacius | air | passive | 0.4 x 0.4 | 0.75 x 0.438 x 0.625 | 128 x 8 | low |
| `starhaven:voidskate` | Voidskate | Umbra | air | passive | 1.2 x 0.4 | 2 x 0.188 x 1.938 | 128 x 32 | medium |
| `starhaven:scorchback` | Scorchback | Infernum | land | hostile | 1.1 x 0.9 | 1.062 x 0.944 x 2.362 | 128 x 64 | high |
| `starhaven:riftcrawler` | Riftcrawler | Umbra | land | hostile | 1 x 0.8 | 1.25 x 0.988 x 1.562 | 128 x 32 | high |

Counts: 42 species — high 3, medium 32, low 7.

## Europa (Sol system, sub-surface ocean under the ice) — 5 species

<a id="starhaven:frostglint"></a>

### starhaven:frostglint

**Frostglint** — Small schooling fish just under the ice; glowing photophores; flees, but curious about lights.

| Field | Value |
|---|---|
| Entity id | `starhaven:frostglint` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Europa (ice moon, sub-surface ocean); biomes all Europa biomes |
| Medium / habitat | water / `UNDER_ICE`; Water 1–14 blocks under the ice, ≥ 2 above the floor |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); skittish (flees players and moving vehicles); curious (approaches submersibles and lamps, circles at a distance) |
| Temperament | passive |
| Spawning | category `water_ambient`, weight 25, group 4-7 |
| Body | health 3, attack 0, speed 0.11, turn rate 14 deg/tick, max pitch 55 deg |
| Hitbox (`sized`) | 0.5 wide x 0.4 tall blocks; eye height 0.24; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 0.588 x 0.594 x 0.938 blocks (W x H x L, 9.4 x 9.5 x 15 px), top at y = 9 px; 10 boxes, 15 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Finger-long darter, ice-blue back, silver flanks, cyan photophores, glowing brow lure, shard dorsal sail, forked lit tail

**Behaviour (as implemented).** Schools behind a leader (formation slots); scatters from swimmers, moving vehicles and Ribbonjaws; curious about submersibles and lamps (circles at 4–5 blocks); flees what hurts it

**Movement style.** Quick darting fish: fast tail beats, sudden scatters, schools in formation slots behind a leader.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:frostglint`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `fin_left`, `fin_right`, `tail`, `tail_fin`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/frostglint.png` (128 x 16 today) and glow layer `frostglint_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.72 + 0.28*sin(age*0.08 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 1; 0 = stays level).
- Shadow radius 0.15 blocks.

**Direction.** Keep it tiny and readable: a cleaner fish silhouette (tapered body, forked tail), crisp photophore dots in the glow layer.

**Deliver** (format `bbmodel_entity`). `frostglint/frostglint.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `frostglint/frostglint.png` + `frostglint/frostglint_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.3 blocks long.

<a id="starhaven:ventshell"></a>

### starhaven:ventshell

**Ventshell Grazer** — Armoured grazer of the vent fields; walks the floor, shy of bright light.

| Field | Value |
|---|---|
| Entity id | `starhaven:ventshell` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Europa (ice moon, sub-surface ocean); biomes all Europa biomes |
| Medium / habitat | water / `VENT_FIELD`; Within 8 blocks over the sea floor near a hydrothermal vent (8 blocks across, 3 up/down from the floor below), under ≥ 4 blocks of water; settles onto the floor when it spawns |
| Traits | vent_dweller (lives at hydrothermal vents); bottom_dweller (stays on the floor); light_repelled (backs away from lights) |
| Temperament | neutral |
| Spawning | category `axolotls`, weight 8, group 1-2 |
| Body | health 14, attack 2, speed 0.035, turn rate 5 deg/tick, max pitch 30 deg |
| Hitbox (`sized`) | 1 wide x 0.55 tall blocks; eye height 0.33; culling box inflated by 0.6 blocks; tracking range 6 chunks |
| Current model size | 1.337 x 0.65 x 2.362 blocks (W x H x L, 21.4 x 10.4 x 37.8 px), top at y = 9 px; 41 boxes, 67 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** Dog-sized armoured grazer: four rust-rimmed basalt plates with sulfur crust, amber heat pits, long feelers, five jointed leg pairs, paddle tail fan

**Behaviour (as implemented).** Walks to a vent, grazes beside it, moves on; shy of bright lamps (backs away from headlights and helmet lamps); slightly heavier than water so it stays on the floor

**Movement style.** Slow bottom walker: a ten-leg walking wave over the sea floor; never swims freely.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ventshell`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 16 ticks at amount 1 (2*pi/(0.04+0.35)) |
| `walk_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `antenna_left`, `antenna_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_l4`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `leg_r4`, `tail_fan`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ventshell.png` (128 x 64 today) and glow layer `ventshell_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.8 + 0.2*sin(age*0.05 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0.6; 0 = stays level).
- Shadow radius 0.45 blocks.

**Direction.** More convincing crustacean: overlapping plates, tapered legs with visible joints, feelers with a bend.

**Deliver** (format `bbmodel_entity`). `ventshell/ventshell.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ventshell/ventshell.png` + `ventshell/ventshell_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.362 blocks long.

<a id="starhaven:lantern_bell"></a>

### starhaven:lantern_bell

**Lantern Bell** — Translucent drifter of the flooded ice caves; drawn to lights.

| Field | Value |
|---|---|
| Entity id | `starhaven:lantern_bell` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Europa (ice moon, sub-surface ocean); biomes all Europa biomes |
| Medium / habitat | water / `ICE_CAVE_WATER`; Water inside the ice shell: ≤ 8 blocks under ice, enclosed by solid blocks on ≥ 2 sides within 6, block light ≤ 6 |
| Traits | drifter (moves in pulses (thrust follows the swim/bell beat)); light_attracted (drawn to lights (lamps, lit items in hand, vehicle headlights)) |
| Temperament | passive |
| Spawning | category `underground_water_creature`, weight 10, group 1-3 |
| Body | health 6, attack 0, speed 0.03, turn rate 3 deg/tick, max pitch 30 deg |
| Hitbox (`sized`) | 0.75 wide x 1.6 tall blocks; eye height 0.96; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 0.75 x 1.438 x 0.75 blocks (W x H x L, 12 x 23 x 12 px), top at y = 28 px; 41 boxes, 78 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** Translucent stepped bell with lit ribs and hem, gold core lantern (drawn full-bright inside the bell), four flaring rim flaps, frilled arms, eight beaded tentacles

**Behaviour (as implemented).** Moves in pulses (thrust follows the bell beat); drifts toward lights and keeps 2.5 blocks off

**Movement style.** Pulse-swimmer: each bell contraction gives a push, then it drifts while tentacles trail.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:lantern_bell`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.07 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 90 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 30 ticks at amount 1 (2*pi/(0.07+0.14)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 26 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `arm_0`, `arm_0_2`, `arm_1`, `arm_1_2`, `arm_2`, `arm_2_2`, `arm_3`, `arm_3_2`, `bell`, `flap_back`, `flap_front`, `flap_left`, `flap_right`, `tentacle_0`, `tentacle_0_2`, `tentacle_0_3`, `tentacle_1`, `tentacle_1_2`, `tentacle_1_3`, `tentacle_2`, `tentacle_2_2`, `tentacle_2_3`, `tentacle_3`, `tentacle_3_2`, `tentacle_3_3`, `tentacle_4`, `tentacle_4_2`, `tentacle_4_3`, `tentacle_5`, `tentacle_5_2`, `tentacle_5_3`, `tentacle_6`, `tentacle_6_2`, `tentacle_6_3`, `tentacle_7`, `tentacle_7_2`, `tentacle_7_3`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/lantern_bell.png` (128 x 32 today) and glow layer `lantern_bell_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.45*(0.5 + 0.5*sin(swimPhase))  (pulses with each bell contraction)` (id = entityId*0.37); fades out over the 20 death ticks.
- Translucent: drawn with `entityTranslucent` — the body texture alpha matters (soft, see-through).
- Full-bright "lantern" groups drawn in the main pass: `bell/core`, `bell/core_stem` (keep these names; they stay lit inside a translucent body).
- Renderer pitches the body with its travel direction around y = 1.375 blocks (factor 0.25; 0 = stays level).
- Shadow radius 0 blocks.

**Direction.** Make the bell feel soft and translucent (alpha gradients), tentacles with more taper; keep the full-bright core.

**Deliver** (format `bbmodel_entity`). `lantern_bell/lantern_bell.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `lantern_bell/lantern_bell.png` + `lantern_bell/lantern_bell_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.75 blocks long.

<a id="starhaven:ribbonjaw"></a>

### starhaven:ribbonjaw

**Ribbonjaw** — Territorial mid-water eel: hunts frostglints, flashes at intruders and nips those who stay.

| Field | Value |
|---|---|
| Entity id | `starhaven:ribbonjaw` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Europa (ice moon, sub-surface ocean); biomes all Europa biomes |
| Medium / habitat | water / `MID_WATER`; Mid-water 1–10 blocks above the floor, ≥ 8 below the ice |
| Traits | territorial (warns intruders near its home, then strikes); hunter (hunts smaller wildlife) |
| Temperament | territorial |
| Spawning | category `water_creature`, weight 4, group 1-1 |
| Body | health 16, attack 2, speed 0.075, turn rate 9 deg/tick, max pitch 40 deg |
| Hitbox (`sized`) | 1 wide x 0.6 tall blocks; eye height 0.36; culling box inflated by 1.6 blocks; tracking range 6 chunks |
| Current model size | 0.688 x 0.594 x 3.438 blocks (W x H x L, 11 x 9.5 x 55 px), top at y = 10 px; 32 boxes, 43 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** 3.3-block violet-black ribbon eel, continuous iridescent fins, flat head with four green eyes, fangs, underslung jaw, magenta chevrons

**Behaviour (as implemented).** Territorial around its spawn point; hunts Frostglints (a catch feeds it for 1–1.5 min). **Warning:** a player within 6 blocks is watched — it holds broadside 3.5 blocks off, gapes, strobes its chevrons and rings (faster the longer you stay) and the player gets an action-bar message. Only after ~3.5 s lingering within 4.5 blocks, outside a vehicle, does it dash (≤ 1.5 s) and nip once (the mob attack, 2 damage = 1 heart on Easy/Normal, 3 on Hard); then it backs off for 10 s. Never chases beyond its territory; never bites through a submersible

**Movement style.** Eel: a full-body travelling wave (6 segments + tip), holds broadside when warning.

**What the synced display value means for this species.** Territorial warning: a player within 6 blocks of its home is watched; DISPLAY = 40 + min(60, linger*60/70) rises from 40 to 100 over 70 ticks while the intruder stays within 4.5 blocks; at 100 it strikes once (30 ticks), then cools down 200 ticks. When provoked (hit) the fight goal holds DISPLAY = 100 for the whole fight (strike every 25 ticks). Cleared to 0 when hurt (one tick) and when the threat leaves.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ribbonjaw`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `warn` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `frill_left`, `frill_right`, `head`, `jaw`, `seg_1`, `seg_2`, `seg_3`, `seg_4`, `seg_5`, `seg_6`, `tail_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ribbonjaw.png` (128 x 64 today) and glow layer `ribbonjaw_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `display<0.05 -> 0.2; else 0.2 + 0.8*display*strobe, strobe = sin(age*(0.5+0.9*display))>0 ? 1 : 0.3` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.312 blocks (factor 1; 0 = stays level).
- Shadow radius 0.3 blocks.

**Direction.** Smoother ribbon taper over the 6 segments and continuous fin edge; the strobing chevrons must read at 10+ blocks.

**Deliver** (format `bbmodel_entity`). `ribbonjaw/ribbonjaw.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ribbonjaw/ribbonjaw.png` + `ribbonjaw/ribbonjaw_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 4.2 blocks long.

<a id="starhaven:veilwhale"></a>

### starhaven:veilwhale

**Veilwhale** — The rare giant: a slow filter feeder of the deep open water. One per large area at most.

| Field | Value |
|---|---|
| Entity id | `starhaven:veilwhale` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Europa (ice moon, sub-surface ocean); biomes all Europa biomes |
| Medium / habitat | water / `DEEP_OPEN_WATER`; Deep open water: ≥ 16 blocks under the ice, ≥ 6 above the floor, open water 10 blocks in all four directions at two heights |
| Traits | filter_feeder (opens its mouth wide now and then to feed); curious (approaches submersibles and lamps, circles at a distance); rare (rare giant (one per large region)) |
| Temperament | passive |
| Spawning | category `water_creature`, weight 2, group 1-1, rarity: 1 in 40 spawn attempts |
| Body | health 120, attack 0, speed 0.05, turn rate 1.6 deg/tick, max pitch 12 deg |
| Hitbox (`sized`) | 3 wide x 2 tall blocks; eye height 1.2; culling box inflated by 4 blocks; tracking range 10 chunks; knockback resistance 1.0 |
| Current model size | 6.838 x 1.7 x 5.625 blocks (W x H x L, 109.4 x 27.2 x 90 px), top at y = 27 px; 34 boxes, 47 parts |
| Per-individual size | x(1 +- 0.05), stable per entity UUID |

**Anatomy and look.** The rare giant, 6.6 blocks long with 7-block veil fins: stepped whale head with a long mouth line, amber eyes, herringbone spots, violet flank photophores, filter-comb curtain, lit fin hems, crescent fluke

**Behaviour (as implemented).** Slow cruise with a vertical body wave; opens its mouth on the glowing combs every 18 s (filter feeding, synced gape); curious about submersibles (circles at ~8 blocks); ignores swimmers; never pushed around

**Movement style.** Very slow cruise with a vertical (up-down) body wave and huge veil fins sculling.

**What the synced display value means for this species.** Filter-feeding gape: every 360 ticks the mouth opens for 90 ticks, DISPLAY = 100*sin(pi*t/90) (a smooth open-close); cleared to 0 when hurt.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:veilwhale`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 157 ticks (2*pi/idleBeat) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 48 ticks at amount 1 (2*pi/(0.04+0.09)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 42 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `gape` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `fin_left`, `fin_left_tip`, `fin_right`, `fin_right_tip`, `flukes`, `head`, `jaw`, `rear_fin_left`, `rear_fin_right`, `tail_1`, `tail_2`, `tail_3`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/veilwhale.png` (256 x 256 today) and glow layer `veilwhale_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.25*sin(age*0.03 + id) + 0.2*display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.938 blocks (factor 0.8; 0 = stays level).
- Shadow radius 1.6 blocks.

**Direction.** The showpiece giant: smoother head-to-fluke taper, layered veil fins with thin glowing hems, readable filter-comb gape.

**Deliver** (format `bbmodel_entity`). `veilwhale/veilwhale.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `veilwhale/veilwhale.png` + `veilwhale/veilwhale_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 11 blocks long.

## Halcyon system (Viridia, Neridia, Aetheris, Vulkar) — 12 species

<a id="starhaven:mossback"></a>

### starhaven:mossback

**Mossback** — Placid six-legged herd grazer of the jungle and highlands; browses the moss of the soil, keeps together.

| Field | Value |
|---|---|
| Entity id | `starhaven:mossback` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Viridia (Halcyon system, jungle world); biomes `viridia_jungle`, `viridia_highlands` |
| Medium / habitat | land / `GROUND`; Viridia jungle and highlands, standing on Viridia soil/loam |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)) |
| Temperament | neutral |
| Spawning | category `creature`, weight 10, group 2-4 |
| Body | health 24, attack 3, speed 0.2, turn rate 10 deg/tick |
| Hitbox (`sized`) | 1.3 wide x 1.5 tall blocks; eye height 0.9; culling box inflated by 0.9 blocks; tracking range 6 chunks |
| Current model size | 0.963 x 1.569 x 3.075 blocks (W x H x L, 15.4 x 25.1 x 49.2 px), top at y = 25.1 px; 32 boxes, 51 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Pony-sized six-legged grazer: teal-grey banded hide, living moss on the back with three soft violet plates, cream belly, long neck, broad spoon muzzle, fan ear frills, lit cyan cheek spots, tufted tail

**Behaviour (as implemented).** Herds behind a leader (formation spaced for its size); the leader browses the moss and the herd drops its heads with it (synced grazing pose); walks home if it strays > 32 blocks; flees only what hurts it

**Movement style.** Heavy six-legged plod (pony-sized), herd grazer; trots when fleeing.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:mossback`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `frill_left`, `frill_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `neck`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2`, `tail`, `tail_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/mossback.png` (128 x 128 today) and glow layer `mossback_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.25*sin(age*0.04 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.875 blocks (factor 0; 0 = stays level).
- Shadow radius 0.8 blocks.

**Direction.** Organic silhouette (rounded barrel body, tapered neck), moss reading as a layer on the back, gentle face.

**Deliver** (format `bbmodel_entity`). `mossback/mossback.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `mossback/mossback.png` + `mossback/mossback_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 3.1 blocks long.

<a id="starhaven:spore_crawler"></a>

### starhaven:spore_crawler

**Spore Crawler** — Slow puffball crawler of the spore hollows; curls up and puffs spores when someone comes close.

| Field | Value |
|---|---|
| Entity id | `starhaven:spore_crawler` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Viridia (Halcyon system, jungle world); biomes `viridia_spore_hollows` |
| Medium / habitat | land / `GROUND`; Viridia spore hollows, on soil within 8 blocks of sporebells |
| Traits | hides (curls up / withdraws when someone comes close) |
| Temperament | passive |
| Spawning | category `axolotls`, weight 10, group 1-3 |
| Body | health 10, attack 0, speed 0.17, turn rate 8 deg/tick |
| Hitbox (`sized`) | 0.8 wide x 0.6 tall blocks; eye height 0.36; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 1.05 x 0.806 x 1 blocks (W x H x L, 16.8 x 12.9 x 16 px), top at y = 12.5 px; 22 boxes, 34 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Round puffball crawler: stepped mauve shell with five glowing magenta puffballs, cream pleated skirt, four pairs of stubby legs, gold-tipped eye stalks

**Behaviour (as implemented).** Grazes beside sporebells; a player or moving vehicle within 6 blocks makes it **curl up** (legs and eyes tucked, glow brighter) and puff a harmless spore cloud; it uncurls a few seconds after they leave

**Movement style.** Slow multi-legged crawl (four leg pairs); curls up into its shell when threatened.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 (curled up / withdrawn) for 60-120 ticks when someone comes close, or 300-800 ticks of rest.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:spore_crawler`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.05+0.70)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `eye_left`, `eye_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/spore_crawler.png` (128 x 32 today) and glow layer `spore_crawler_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.25*sin(age*0.06 + id) + 0.3*rest  (brighter when curled up)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0; 0 = stays level).
- Shadow radius 0.4 blocks.

**Direction.** Rounder shell, clearer curl-up pose (legs and eyes tucked fully inside).

**Deliver** (format `bbmodel_entity`). `spore_crawler/spore_crawler.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `spore_crawler/spore_crawler.png` + `spore_crawler/spore_crawler_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.6 blocks long.

<a id="starhaven:parasol_glider"></a>

### starhaven:parasol_glider

**Parasol Glider** — Small membrane-winged glider that hangs under parasol caps and glides from cap to cap.

| Field | Value |
|---|---|
| Entity id | `starhaven:parasol_glider` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Viridia (Halcyon system, jungle world); biomes `viridia_jungle`, `viridia_spore_hollows` |
| Medium / habitat | air / `AIRSPACE`; Viridia jungle and hollows, in the air within 8 blocks of a parasol cap (2–14 over the ground or right under a cap) |
| Traits | percher (perches on a block between flights); glider (glides on held wings); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `underground_water_creature`, weight 10, group 1-3 |
| Body | health 6, attack 0, speed 0.12, turn rate 9 deg/tick, max pitch 35 deg |
| Hitbox (`sized`) | 0.6 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 1.688 x 0.312 x 1.375 blocks (W x H x L, 27 x 5 x 22 px), top at y = 7 px; 13 boxes, 20 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** Small fawn glider with a four-cornered teal membrane ringed in gold like a parasol cap's gills (rim glows), big teal-shine eyes, tail tuft

**Behaviour (as implemented).** **Hangs upside down under parasol caps** (perch goal; the renderer rolls it over, wings folded), glides to another cap with a whistle; flits around the caps; skittish

**Movement style.** Glides between parasol caps on outstretched membranes; hangs upside down under caps at rest.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 while perched (PerchGoal); it hangs UNDER the perch block: the renderer rolls the whole model 180 degrees (upside down) by rest.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:parasol_glider`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 19 ticks at amount 1 (2*pi/(0.08+0.25)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 17 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail`, `tail_tip`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/parasol_glider.png` (128 x 32 today) and glow layer `parasol_glider_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.5 + 0.2*sin(age*0.05 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.6; 0 = stays level).
- Hanging rest pose: the renderer rolls the model 180 degrees around its length while REST = 1.
- Shadow radius 0.25 blocks.

**Direction.** Thin membrane wings with gold rim, a cute face; the hanging pose must read upside-down.

**Deliver** (format `bbmodel_entity`). `parasol_glider/parasol_glider.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `parasol_glider/parasol_glider.png` + `parasol_glider/parasol_glider_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.6 blocks long.

<a id="starhaven:glowmoth"></a>

### starhaven:glowmoth

**Glowmoth** — Night moth drawn to glowfronds and lamps; rests on the ground by day.

| Field | Value |
|---|---|
| Entity id | `starhaven:glowmoth` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Viridia (Halcyon system, jungle world); biomes `viridia_jungle`, `viridia_highlands`, `viridia_spore_hollows` |
| Medium / habitat | air / `AIRSPACE`; Viridia, 0–8 blocks over the ground near glowfronds, **night only** |
| Traits | nocturnal (active at night only (rests/perches by day)); light_attracted (drawn to lights (lamps, lit items in hand, vehicle headlights)) |
| Temperament | passive |
| Spawning | category `ambient`, weight 12, group 2-4 |
| Body | health 3, attack 0, speed 0.09, turn rate 16 deg/tick, max pitch 50 deg |
| Hitbox (`sized`) | 0.45 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 1 x 0.35 x 0.906 blocks (W x H x L, 16 x 5.6 x 14.5 px), top at y = 7.1 px; 10 boxes, 18 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** Palm-sized night moth: indigo fur, gold collar and feathered antennae, violet forewings with glowing eyespots, pale tailed hindwings with lit tips, glowing abdomen

**Behaviour (as implemented).** Flutters around glowfronds and drifts to lamps / torches in hand; by day rests on the ground (wings swept back, dim)

**Movement style.** Fluttering, erratic moth flight; rests on the ground by day with wings swept back.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 while perched (PerchGoal) on top of the perch block (any solid block: rests on the ground by day).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:glowmoth`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.50 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 13 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 4 ticks at amount 1 (2*pi/(0.50+1.10)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `abdomen`, `antenna_left`, `antenna_right`, `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/glowmoth.png` (128 x 16 today) and glow layer `glowmoth_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `(0.75 + 0.25*sin(age*0.12 + id)) * (1 - 0.7*rest)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.5; 0 = stays level).
- Shadow radius 0.15 blocks.

**Direction.** Fluffier body, patterned wings with glowing eyespots; keep it tiny.

**Deliver** (format `bbmodel_entity`). `glowmoth/glowmoth.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `glowmoth/glowmoth.png` + `glowmoth/glowmoth_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.25 blocks long.

<a id="starhaven:reefdart"></a>

### starhaven:reefdart

**Reefdart** — Shoaling reef fish of the shallows: tall, flat, banded; scatters from swimmers, curious about subs.

| Field | Value |
|---|---|
| Entity id | `starhaven:reefdart` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Neridia (Halcyon system, ocean world); biomes `neridia_reefs`, `neridia_isles` |
| Medium / habitat | water / `OPEN_WATER`; Neridia reefs and isles: water 1–16 below the (open) surface, 1–12 over the floor, within 8 blocks of glowcoral / lantern kelp / tide fans / reefstone |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); skittish (flees players and moving vehicles); curious (approaches submersibles and lamps, circles at a distance) |
| Temperament | passive |
| Spawning | category `water_ambient`, weight 25, group 4-8 |
| Body | health 3, attack 0, speed 0.1, turn rate 14 deg/tick, max pitch 50 deg |
| Hitbox (`sized`) | 0.45 wide x 0.45 tall blocks; eye height 0.27; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 0.425 x 0.75 x 0.906 blocks (W x H x L, 6.8 x 12 x 14.5 px), top at y = 12 px; 9 boxes, 14 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Tall coin-shaped reef fish banded coral orange and violet, white-edged black eye stripe, turquoise gill lights, raked violet sail with a glowing lilac edge, lyre tail

**Behaviour (as implemented).** Schools behind a leader (who leads it to the reef); scatters from swimmers, circles submersibles

**Movement style.** Quick darting reef fish (same motion as the Frostglint) on a tall, flat body.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:reefdart`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 18 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.95)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `fin_left`, `fin_right`, `tail`, `tail_fin`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/reefdart.png` (128 x 16 today) and glow layer `reefdart_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.7 + 0.3*sin(age*0.08 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.312 blocks (factor 1; 0 = stays level).
- Shadow radius 0.15 blocks.

**Direction.** Tall coin-shaped reef fish with clean banding; shares the Frostglint animator, so keep the same group names.

**Deliver** (format `bbmodel_entity`). `reefdart/reefdart.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `reefdart/reefdart.png` + `reefdart/reefdart_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.25 blocks long.

<a id="starhaven:lantern_slug"></a>

### starhaven:lantern_slug

**Lantern Slug** — Sea slug grazing the lantern kelp beds; its cerata store the kelp's light.

| Field | Value |
|---|---|
| Entity id | `starhaven:lantern_slug` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Neridia (Halcyon system, ocean world); biomes `neridia_reefs`, `neridia_isles` |
| Medium / habitat | water / `OPEN_WATER`; Neridia shallows, on the floor (2–18 deep) within 8 blocks of lantern kelp |
| Traits | bottom_dweller (stays on the floor) |
| Temperament | passive |
| Spawning | category `axolotls`, weight 10, group 1-2 |
| Body | health 8, attack 0, speed 0.025, turn rate 4 deg/tick, max pitch 20 deg |
| Hitbox (`sized`) | 0.6 wide x 0.3 tall blocks; eye height 0.18; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 0.45 x 0.444 x 1.238 blocks (W x H x L, 7.2 x 7.1 x 19.8 px), top at y = 7.1 px; 18 boxes, 33 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Forearm-long sea slug: emerald mantle, pale frilled foot, rhinophores and feeding tentacles, two rows of cerata whose tips glow green-gold

**Behaviour (as implemented).** Crawls the kelp bed and grazes beside the kelp (head lowered); very slow

**Movement style.** Very slow sea slug crawl on the floor: side-to-side body wave, swaying cerata.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:lantern_slug`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 18 ticks at amount 1 (2*pi/(0.05+0.30)) |
| `walk_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 15 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `oral_left`, `oral_right`, `rear`, `rhino_left`, `rhino_right`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/lantern_slug.png` (128 x 16 today) and glow layer `lantern_slug_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.7 + 0.2*sin(age*0.05 + id) + 0.2*display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.125 blocks (factor 0.4; 0 = stays level).
- Shadow radius 0.3 blocks.

**Direction.** Softer, wetter slug shape; cerata as tapered spikes with glowing tips.

**Deliver** (format `bbmodel_entity`). `lantern_slug/lantern_slug.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `lantern_slug/lantern_slug.png` + `lantern_slug/lantern_slug_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.4 blocks long.

<a id="starhaven:deepwing"></a>

### starhaven:deepwing

**Deepwing** — The rare great ray of the trenches: slow wingbeats, drawn to the vents, curious about submersibles.

| Field | Value |
|---|---|
| Entity id | `starhaven:deepwing` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Neridia (Halcyon system, ocean world); biomes `neridia_deep` |
| Medium / habitat | water / `OPEN_WATER`; Neridia deep: water 30–96 below the surface, 2–16 over the floor, open water 6 blocks around |
| Traits | curious (approaches submersibles and lamps, circles at a distance); rare (rare giant (one per large region)) |
| Temperament | passive |
| Spawning | category `water_creature`, weight 3, group 1-1, rarity: 1 in 8 spawn attempts |
| Body | health 60, attack 0, speed 0.06, turn rate 2.5 deg/tick, max pitch 18 deg |
| Hitbox (`sized`) | 2.4 wide x 0.8 tall blocks; eye height 0.48; culling box inflated by 2.2 blocks; tracking range 10 chunks; knockback resistance 1.0 |
| Current model size | 4.5 x 0.562 x 3.562 blocks (W x H x L, 72 x 9 x 57 px), top at y = 11 px; 14 boxes, 23 parts |
| Per-individual size | x(1 +- 0.06), stable per entity UUID |

**Anatomy and look.** The rare giant: a 4.5-block trench ray, slate-indigo with pale spots, a chain of teal photophores along the wing margins, filter mouth between curled horns, gold eyes, long whip tail with a lit tip

**Behaviour (as implemented).** Slow wingbeats; drifts to hydrothermal vents in the trenches; curious about submersibles

**Movement style.** Slow, majestic wingbeats of a giant ray; long whip tail trailing.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:deepwing`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `horn_left`, `horn_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/deepwing.png` (256 x 128 today) and glow layer `deepwing_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.3*sin(age*0.04 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.375 blocks (factor 0.8; 0 = stays level).
- Shadow radius 1.6 blocks.

**Direction.** Giant ray: thinner wing edges, smooth wing taper to tips, glowing margin photophores; whip tail with lit tip.

**Deliver** (format `bbmodel_entity`). `deepwing/deepwing.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `deepwing/deepwing.png` + `deepwing/deepwing_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 6.8 blocks long.

<a id="starhaven:seep_crab"></a>

### starhaven:seep_crab

**Seep Crab** — Shore crab picking at the methane seeps; scuttles sideways away from anyone who comes close.

| Field | Value |
|---|---|
| Entity id | `starhaven:seep_crab` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Neridia (Halcyon system, ocean world); biomes `neridia_isles`, `neridia_reefs` |
| Medium / habitat | land / `GROUND`; Neridia beaches: on sand within 6 blocks of a methane seep, never in water at spawn |
| Traits | skittish (flees players and moving vehicles); amphibious (breathes in water and air) |
| Temperament | neutral |
| Spawning | category `ambient`, weight 10, group 2-4 |
| Body | health 6, attack 1, speed 0.22, turn rate 14 deg/tick |
| Hitbox (`sized`) | 0.6 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.35 blocks; tracking range 6 chunks |
| Current model size | 0.95 x 0.469 x 0.769 blocks (W x H x L, 15.2 x 7.5 x 12.3 px), top at y = 7 px; 27 boxes, 50 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** Hand-span shore crab: frost-white carapace with lilac rims and glowing hydrate-blue spots, black stalked eyes, one big violet-tipped claw

**Behaviour (as implemented).** Picks at the seeps (claws working), **scuttles sideways** (the model walks at 90°) away from anyone close; breathes in water; stays within 12 blocks of home

**Movement style.** Scuttles sideways (the renderer turns the model 90°): fast leg flicker, claw picking at seeps.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:seep_crab`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `claw_left`, `claw_right`, `eye_left`, `eye_right`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_l3`, `leg_r0`, `leg_r1`, `leg_r2`, `leg_r3`, `pincer_left`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/seep_crab.png` (128 x 16 today) and glow layer `seep_crab_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 (constant)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0; 0 = stays level).
- Model is turned 90 degrees: it walks sideways (crab). Build it facing -Z like the others; the renderer adds the turn.
- Shadow radius 0.35 blocks.

**Direction.** Crab with readable carapace, one big claw; sideways gait (model faces 90°: keep that orientation).

**Deliver** (format `bbmodel_entity`). `seep_crab/seep_crab.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `seep_crab/seep_crab.png` + `seep_crab/seep_crab_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.3 blocks long.

<a id="starhaven:cloudbell"></a>

### starhaven:cloudbell

**Cloudbell** — Pearly gas-bladder jelly drifting around and under the islands, trailing lit tendrils.

| Field | Value |
|---|---|
| Entity id | `starhaven:cloudbell` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aetheris (Halcyon system, floating islands); biomes `aetheris_skyreach`, `aetheris_crystal_drifts` |
| Medium / habitat | air / `AIRSPACE`; Aetheris: 2–14 blocks **under** an island or 3–16 over one, never over open void |
| Traits | drifter (moves in pulses (thrust follows the swim/bell beat)) |
| Temperament | passive |
| Spawning | category `creature`, weight 8, group 1-2 |
| Body | health 20, attack 0, speed 0.035, turn rate 3 deg/tick, max pitch 25 deg |
| Hitbox (`sized`) | 1.2 wide x 1.6 tall blocks; eye height 0.96; culling box inflated by 1.2 blocks; tracking range 6 chunks |
| Current model size | 1.5 x 2.25 x 1.5 blocks (W x H x L, 24 x 36 x 24 px), top at y = 37 px; 25 boxes, 44 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Cow-sized translucent gas-bladder jelly: pearly lavender tiers with lit seams, a glowing sail crest, a gold heart drawn full-bright inside, rudder fins, beaded tendrils and two ribbons

**Behaviour (as implemented).** Drifts in slow pulses (thrust follows the pulse, gentle bob), within 40 blocks of home

**Movement style.** Pulse drift in the air like a jellyfish: bell beats push it, tendrils and ribbons trail.

**What the synced display value means for this species.** Not driven (stays 0): no display clip is needed.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:cloudbell`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 157 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 37 ticks at amount 1 (2*pi/(0.05+0.12)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 32 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `fin_back`, `fin_front`, `fin_left`, `fin_right`, `ribbon_left`, `ribbon_right`, `tendril_0`, `tendril_0_2`, `tendril_1`, `tendril_1_2`, `tendril_2`, `tendril_2_2`, `tendril_3`, `tendril_3_2`, `tendril_4`, `tendril_4_2`, `tendril_5`, `tendril_5_2`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/cloudbell.png` (128 x 64 today) and glow layer `cloudbell_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.45*(0.5 + 0.5*sin(swimPhase))  (pulses with each bell beat)` (id = entityId*0.37); fades out over the 20 death ticks.
- Translucent: drawn with `entityTranslucent` — the body texture alpha matters (soft, see-through).
- Full-bright "lantern" groups drawn in the main pass: `body/heart` (keep these names; they stay lit inside a translucent body).
- Renderer pitches the body with its travel direction around y = 1.375 blocks (factor 0.2; 0 = stays level).
- Shadow radius 0 blocks.

**Direction.** Airy translucent tiers, soft ribbons; keep the full-bright heart.

**Deliver** (format `bbmodel_entity`). `cloudbell/cloudbell.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `cloudbell/cloudbell.png` + `cloudbell/cloudbell_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 3.6 blocks long.

<a id="starhaven:shardwing"></a>

### starhaven:shardwing

**Shardwing** — Crystal-winged flier that grazes the aether crystals in small flocks; chimes as it flies.

| Field | Value |
|---|---|
| Entity id | `starhaven:shardwing` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aetheris (Halcyon system, floating islands); biomes `aetheris_skyreach`, `aetheris_crystal_drifts` |
| Medium / habitat | air / `AIRSPACE`; Aetheris: under an island or 1–10 over one, within 16 blocks of aether crystal |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `ambient`, weight 12, group 3-5 |
| Body | health 5, attack 0, speed 0.13, turn rate 12 deg/tick, max pitch 45 deg |
| Hitbox (`sized`) | 0.6 wide x 0.4 tall blocks; eye height 0.24; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 1.312 x 0.375 x 1.188 blocks (W x H x L, 21 x 6 x 19 px), top at y = 8 px; 13 boxes, 20 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** Crystal-winged flier: pale lilac body, three glowing crystal spines, faceted crystalline wings with lit veins, crystal beak, cross-vaned tail

**Behaviour (as implemented).** Flocks behind a leader who grazes the crystals; chimes; scatters when approached

**Movement style.** Fast flapping flier in flocks; chiming crystal wings.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:shardwing`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.90 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 7 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.90+1.40)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 2 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `turn_bend` | bend = yaw change per tick / turn rate (additive, signed: + left) | additive | continuous |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `forewing_left`, `forewing_right`, `hindwing_left`, `hindwing_right`, `tail`, `tail_vanes`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/shardwing.png` (128 x 16 today) and glow layer `shardwing_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.65 + 0.35*sin(age*0.15 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0.8; 0 = stays level).
- Shadow radius 0.2 blocks.

**Direction.** Crystal wings as faceted planes with lit veins; light body.

**Deliver** (format `bbmodel_entity`). `shardwing/shardwing.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `shardwing/shardwing.png` + `shardwing/shardwing_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.6 blocks long.

<a id="starhaven:cinder_skink"></a>

### starhaven:cinder_skink

**Cinder Skink** — Quick ember-seamed lizard basking at the lava's edge (never in it); darts away from anyone close.

| Field | Value |
|---|---|
| Entity id | `starhaven:cinder_skink` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Vulkar (Halcyon system, volcanic world); biomes `vulkar_basalt_plains`, `vulkar_ash_wastes` |
| Medium / habitat | land / `GROUND`; Vulkar: on basalt / ash / obsidian / magma within 6 blocks of lava, **never in lava** |
| Traits | skittish (flees players and moving vehicles); heat_proof (stands beside lava/fissures unharmed) |
| Temperament | passive |
| Spawning | category `ambient`, weight 10, group 1-3 |
| Body | health 8, attack 0, speed 0.26, turn rate 15 deg/tick |
| Hitbox (`sized`) | 0.7 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 0.812 x 0.375 x 1.875 blocks (W x H x L, 13 x 6 x 30 px), top at y = 6.5 px; 17 boxes, 30 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Arm-long charcoal lizard crazed with glowing ember seams, obsidian spikes, heat-pit eyes, glowing tail tip

**Behaviour (as implemented).** Basks at the lava's edge (glows hotter, head raised), darts away from anyone close; heat-proof but never paths into lava

**Movement style.** Lizard: quick sprawled scurry with body wiggle; basks with head raised.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:cinder_skink`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `foot_l0`, `foot_l1`, `foot_r0`, `foot_r1`, `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `tail_1`, `tail_2`, `tail_3`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/cinder_skink.png` (128 x 16 today) and glow layer `cinder_skink_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.65 + 0.15*sin(age*0.07 + id) + 0.3*display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0; 0 = stays level).
- Shadow radius 0.35 blocks.

**Direction.** Lizard with sprawled legs and a sinuous body; ember seams in the glow layer.

**Deliver** (format `bbmodel_entity`). `cinder_skink/cinder_skink.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `cinder_skink/cinder_skink.png` + `cinder_skink/cinder_skink_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.875 blocks long.

<a id="starhaven:ash_delver"></a>

### starhaven:ash_delver

**Ash Delver** — Mole-like burrower of the ash wastes: surfaces in a spray of ash to sniff the air, then sinks back.

| Field | Value |
|---|---|
| Entity id | `starhaven:ash_delver` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Vulkar (Halcyon system, volcanic world); biomes `vulkar_ash_wastes` |
| Medium / habitat | land / `GROUND`; Vulkar ash wastes, on ash only |
| Traits | hides (curls up / withdraws when someone comes close); burrower (buries itself in the ground); skittish (flees players and moving vehicles); heat_proof (stands beside lava/fissures unharmed) |
| Temperament | passive |
| Spawning | category `axolotls`, weight 8, group 1-2 |
| Body | health 16, attack 0, speed 0.17, turn rate 8 deg/tick |
| Hitbox (`sized`) | 0.9 wide x 0.6 tall blocks; eye height 0.36; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 1.025 x 0.675 x 1.812 blocks (W x H x L, 16.4 x 10.8 x 29 px), top at y = 10 px; 18 boxes, 26 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Dog-sized mole-like burrower: ash-grey shovel head, red heat-pit eyes, six-feeler snout, three dark back plates with glowing amber seams, spade forelimbs

**Behaviour (as implemented).** **Surfaces in a spray of ash to sniff the air, then sinks back** (rests buried 15–40 s, out ≥ 20 s); sinks at once when someone comes within 6 blocks (only into ash; off the ash it runs instead); a buried delver shows only its back plates and is not pushed around

**Movement style.** Mole-like: digs down into ash (sinks) and bursts back out; waddling walk on the surface.

**What the synced display value means for this species.** Not driven (stays 0): no display clip is needed.

**Rest state.** REST = 2 (buried) for 60-120 ticks when threatened, or 300-800 ticks when it decides to rest; the renderer sinks the model 0.45 blocks into the ground by rest; REST = 0 when it surfaces.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ash_delver`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `burrow` | synced REST (2 = buried); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `arm_left`, `arm_right`, `feelers`, `head`, `hind_left`, `hind_right`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ash_delver.png` (128 x 32 today) and glow layer `ash_delver_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `(0.6 + 0.2*sin(age*0.05 + id)) * (1 - 0.7*rest)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.312 blocks (factor 0; 0 = stays level).
- Burrow: the renderer sinks the model 0.45 blocks while REST = 2.
- Shadow radius 0.5 blocks.

**Direction.** Chunky mole/shovel head, spade forelimbs; works buried to the shoulders (renderer sinks it 0.45 blocks).

**Deliver** (format `bbmodel_entity`). `ash_delver/ash_delver.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ash_delver/ash_delver.png` + `ash_delver/ash_delver_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.9 blocks long.

## Elysian system (Zephyria, Aurora, Pelagia) — 10 species

<a id="starhaven:windray"></a>

### starhaven:windray

**Windray** — A great sky manta that sails between the levels on the updrafts, under the landmasses and over the valleys.

| Field | Value |
|---|---|
| Entity id | `starhaven:windray` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Zephyria (Elysian system, sky meadows); biomes all Zephyria biomes |
| Medium / habitat | air / `AIRSPACE` |
| Traits | glider (glides on held wings); curious (approaches submersibles and lamps, circles at a distance) |
| Temperament | passive |
| Spawning | category `creature`, weight 5, group 1-2 |
| Body | health 24, attack 0, speed 0.06, turn rate 3 deg/tick, max pitch 20 deg |
| Hitbox (`sized`) | 2.2 wide x 0.7 tall blocks; eye height 0.42; culling box inflated by 1.8 blocks; tracking range 10 chunks; knockback resistance 1.0 |
| Current model size | 2.875 x 0.25 x 2.45 blocks (W x H x L, 46 x 4 x 39.2 px), top at y = 8 px; 10 boxes, 19 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** A great sky manta about 3.5 blocks across: sky-blue back fading to a pale belly, lilac wing edges with a soft glowing hem, a short broad head with two cephalic lobes, a long thin tail; built to glide, not flap.

**Movement style.** Sky manta: sails on outstretched wings, slow occasional beats, gentle banking.

**What the synced display value means for this species.** Not driven (stays 0): no display clip is needed.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:windray`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `lobe_left`, `lobe_right`, `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/windray.png` (128 x 64 today) and glow layer `windray_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.3*sin(age*0.03 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.375 blocks (factor 0.7; 0 = stays level).
- Shadow radius 1.2 blocks.

**Direction.** Graceful manta silhouette, thin wing tips that flex, glowing lilac hem.

**Deliver** (format `bbmodel_entity`). `windray/windray.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `windray/windray.png` + `windray/windray_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 5.8 blocks long.

<a id="starhaven:puffkin"></a>

### starhaven:puffkin

**Puffkin** — Fist-sized floating gas-sac animals that bob in flocks over the flowers and among the cloud banks.

| Field | Value |
|---|---|
| Entity id | `starhaven:puffkin` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Zephyria (Elysian system, sky meadows); biomes all Zephyria biomes |
| Medium / habitat | air / `AIRSPACE` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); drifter (moves in pulses (thrust follows the swim/bell beat)); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `ambient`, weight 12, group 3-5 |
| Body | health 3, attack 0, speed 0.05, turn rate 6 deg/tick, max pitch 30 deg |
| Hitbox (`sized`) | 0.5 wide x 0.5 tall blocks; eye height 0.3; culling box inflated by 0.4 blocks; tracking range 6 chunks |
| Current model size | 0.375 x 0.812 x 0.375 blocks (W x H x L, 6 x 13 x 6 px), top at y = 11.5 px; 7 boxes, 13 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** A fist-sized floating gas sac: a round pink balloon body with a gold crown of little fronds on top, two dot eyes, a short frilled skirt and a few dangling feelers underneath; the sac pulses as it bobs.

**Movement style.** Bobbing drift in pulses; tiny feelers trail; schools in loose flocks.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:puffkin`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.15 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 42 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.15+0.60)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `crest`, `feeler_0`, `feeler_1`, `feeler_2`, `feeler_3`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/puffkin.png` (128 x 16 today) and glow layer `puffkin_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.4*(0.5 + 0.5*sin(swimPhase))` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.312 blocks (factor 0.2; 0 = stays level).
- Shadow radius 0.15 blocks.

**Direction.** Rounder sac, cute face, little fronds; squash-and-stretch on each pulse.

**Deliver** (format `bbmodel_entity`). `puffkin/puffkin.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `puffkin/puffkin.png` + `puffkin/puffkin_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.3 blocks long.

<a id="starhaven:plumehorn"></a>

### starhaven:plumehorn

**Plumehorn** — Nimble ringed-horn grazer of the high meadows; small herds crop the zephyr grass right to the rim.

| Field | Value |
|---|---|
| Entity id | `starhaven:plumehorn` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Zephyria (Elysian system, sky meadows); biomes `zephyria_highmeadows`, `zephyria_cascade_vales` |
| Medium / habitat | land / `GROUND` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); skittish (flees players and moving vehicles) |
| Temperament | neutral |
| Spawning | category `creature`, weight 10, group 2-4 |
| Body | health 14, attack 2, speed 0.24, turn rate 12 deg/tick |
| Hitbox (`sized`) | 0.9 wide x 1.2 tall blocks; eye height 0.72; culling box inflated by 0.7 blocks; tracking range 6 chunks |
| Current model size | 0.487 x 1.519 x 1.544 blocks (W x H x L, 7.8 x 24.3 x 24.7 px), top at y = 27.3 px; 19 boxes, 31 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** A nimble goat-sized grazer: cream wool coat with a lavender saddle patch, slim legs, a short tail, gold ringed horns that curve back, long ears.

**Movement style.** Light, nimble four-legged trot; herd grazer with a quick skittish bolt.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:plumehorn`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `ear_left`, `ear_right`, `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/plumehorn.png` (128 x 32 today) and glow layer `plumehorn_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.5 (constant)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.75 blocks (factor 0; 0 = stays level).
- Shadow radius 0.6 blocks.

**Direction.** Woolly volume on the body, slim legs, readable ringed horns.

**Deliver** (format `bbmodel_entity`). `plumehorn/plumehorn.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `plumehorn/plumehorn.png` + `plumehorn/plumehorn_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.3 blocks long.

<a id="starhaven:shimmerhorn"></a>

### starhaven:shimmerhorn

**Shimmerhorn** — Tall, gentle herd grazer with glowing antler-fronds; herds drift across the meadows and down to the rivers.

| Field | Value |
|---|---|
| Entity id | `starhaven:shimmerhorn` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aurora (Elysian system, glowing forests); biomes `aurora_prism_meadows`, `aurora_mistvales` |
| Medium / habitat | land / `GROUND` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)) |
| Temperament | neutral |
| Spawning | category `creature`, weight 10, group 2-4 |
| Body | health 28, attack 3, speed 0.2, turn rate 9 deg/tick |
| Hitbox (`sized`) | 1.2 wide x 1.9 tall blocks; eye height 1.14; culling box inflated by 1 blocks; tracking range 6 chunks |
| Current model size | 0.675 x 2.094 x 2.35 blocks (W x H x L, 10.8 x 33.5 x 37.6 px), top at y = 37.5 px; 17 boxes, 31 parts |
| Per-individual size | x(1 +- 0.07), stable per entity UUID |

**Anatomy and look.** A tall, gentle elk-like grazer (about 2 blocks to the antler tips): dusky-blue hide, a long neck, long legs with folding shins, and wide glowing cyan antler-fronds (the glow layer).

**Movement style.** Long-legged graceful stride (shins fold on the swing); herd grazer.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:shimmerhorn`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 12 ticks at amount 1 (2*pi/(0.03+0.50)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 10 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `antler_left`, `antler_right`, `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `neck`, `shin_fl`, `shin_fr`, `shin_hl`, `shin_hr`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/shimmerhorn.png` (128 x 64 today) and glow layer `shimmerhorn_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.35*sin(age*0.025 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 1.25 blocks (factor 0; 0 = stays level).
- Shadow radius 0.9 blocks.

**Direction.** Elegant long-necked silhouette; branching antler-fronds that glow.

**Deliver** (format `bbmodel_entity`). `shimmerhorn/shimmerhorn.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `shimmerhorn/shimmerhorn.png` + `shimmerhorn/shimmerhorn_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 3.2 blocks long.

<a id="starhaven:glimmerkit"></a>

### starhaven:glimmerkit

**Glimmerkit** — Small, bright-eyed and curious: it comes to sit and look at anyone carrying a light, and scampers off if chased.

| Field | Value |
|---|---|
| Entity id | `starhaven:glimmerkit` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aurora (Elysian system, glowing forests); biomes `aurora_glowwood`, `aurora_prism_meadows` |
| Medium / habitat | land / `GROUND` |
| Traits | light_attracted (drawn to lights (lamps, lit items in hand, vehicle headlights)) |
| Temperament | passive |
| Spawning | category `axolotls`, weight 10, group 1-3 |
| Body | health 6, attack 0, speed 0.27, turn rate 16 deg/tick |
| Hitbox (`sized`) | 0.45 wide x 0.45 tall blocks; eye height 0.27; culling box inflated by 0.35 blocks; tracking range 6 chunks |
| Current model size | 0.575 x 0.769 x 0.931 blocks (W x H x L, 9.2 x 12.3 x 14.9 px), top at y = 12.3 px; 11 boxes, 21 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** A small fox/kitten-like animal: violet-grey fur with a cream face and belly, huge bright eyes, big ears, a curling bushy tail with a glowing tip.

**Movement style.** Quick scampering small mammal; sits and tilts its head to look at lights.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:glimmerkit`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 105 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.06+1.00)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `ear_left`, `ear_right`, `head`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `tail`, `tail_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/glimmerkit.png` (128 x 16 today) and glow layer `glimmerkit_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.75 + 0.25*sin(age*0.09 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0; 0 = stays level).
- Shadow radius 0.3 blocks.

**Direction.** Cute proportions (big head, big eyes, big ears), bushy curling tail.

**Deliver** (format `bbmodel_entity`). `glimmerkit/glimmerkit.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `glimmerkit/glimmerkit.png` + `glimmerkit/glimmerkit_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.15 blocks long.

<a id="starhaven:nightwisp"></a>

### starhaven:nightwisp

**Nightwisp** — A night glider: veil-winged, glowing, it sails from fern to fern after dark and roosts in the canopy by day.

| Field | Value |
|---|---|
| Entity id | `starhaven:nightwisp` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aurora (Elysian system, glowing forests); biomes all Aurora biomes |
| Medium / habitat | air / `AIRSPACE` |
| Traits | nocturnal (active at night only (rests/perches by day)); glider (glides on held wings) |
| Temperament | passive |
| Spawning | category `ambient`, weight 12, group 2-4 |
| Body | health 5, attack 0, speed 0.1, turn rate 10 deg/tick, max pitch 35 deg |
| Hitbox (`sized`) | 0.7 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.6 blocks; tracking range 6 chunks |
| Current model size | 1.375 x 0.125 x 1 blocks (W x H x L, 22 x 2 x 16 px), top at y = 4 px; 8 boxes, 15 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** A palm-to-forearm sized night glider: an indigo body under wide violet veil-wings with glowing edges and trailing tail veils; roosts hanging under glowwood/duskbloom leaves.

**Movement style.** Veil-winged night glider: slow sailing with flowing veils; roosts hanging upside down.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 while perched (PerchGoal); it hangs UNDER the perch block: the renderer rolls the whole model 180 degrees (upside down) by rest.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:nightwisp`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.12 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 52 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.12+0.50)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/nightwisp.png` (128 x 16 today) and glow layer `nightwisp_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `(0.7 + 0.3*sin(age*0.07 + id)) * (1 - 0.6*rest)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.6; 0 = stays level).
- Hanging rest pose: the renderer rolls the model 180 degrees around its length while REST = 1.
- Shadow radius 0.2 blocks.

**Direction.** Flowing veil wings and tail veils (thin planes), glow edges; hanging roost pose.

**Deliver** (format `bbmodel_entity`). `nightwisp/nightwisp.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `nightwisp/nightwisp.png` + `nightwisp/nightwisp_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.9 blocks long.

<a id="starhaven:thornmaw"></a>

### starhaven:thornmaw

**Thornmaw** — Aurora's one predator: a low, quilled stalker of the forest edges and vales. It keeps a territory; come close and it raises and rattles its glowing quills (and you are told); stay, and it lunges once (1 heart), then backs off.

| Field | Value |
|---|---|
| Entity id | `starhaven:thornmaw` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Aurora (Elysian system, glowing forests); biomes `aurora_glowwood`, `aurora_mistvales` |
| Medium / habitat | land / `GROUND` |
| Traits | territorial (warns intruders near its home, then strikes) |
| Temperament | territorial |
| Spawning | category `creature`, weight 3, group 1-1 |
| Body | health 30, attack 2, speed 0.23, turn rate 10 deg/tick |
| Hitbox (`sized`) | 1.1 wide x 1 tall blocks; eye height 0.6; culling box inflated by 0.9 blocks; tracking range 6 chunks |
| Current model size | 0.625 x 0.875 x 2.125 blocks (W x H x L, 10 x 14 x 34 px), top at y = 17 px; 19 boxes, 29 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Aurora's territorial predator: a low, quilled stalker (wolf-sized): dark moss-green hide, a mane and back of bone-white quills with smouldering orange tips (the warning strobe), a long snout with an orange mouth lining, a stiff tail.

**Movement style.** Low, prowling stalk; bristles its quills when warning; a quick lunge-nip.

**What the synced display value means for this species.** Territorial warning: a player within 6 blocks of its home is watched; DISPLAY = 40 + min(60, linger*60/70) rises from 40 to 100 over 70 ticks while the intruder stays within 4.5 blocks; at 100 it strikes once (30 ticks), then cools down 200 ticks. When provoked (hit) the fight goal holds DISPLAY = 100 for the whole fight (strike every 25 ticks). Cleared to 0 when hurt (one tick) and when the threat leaves.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:thornmaw`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 105 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 10 ticks at amount 1 (2*pi/(0.04+0.60)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 8 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `jaw`, `leg_fl`, `leg_fr`, `leg_hl`, `leg_hr`, `quills`, `tail`, `tail_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/thornmaw.png` (128 x 32 today) and glow layer `thornmaw_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `display<0.05 -> 0.25; else 0.25 + 0.75*display*strobe, strobe = sin(age*(0.45+0.8*display))>0 ? 1 : 0.35` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.438 blocks (factor 0; 0 = stays level).
- Shadow radius 0.8 blocks.

**Direction.** Menacing but fair: a clear quill crest that bristles, readable warning strobe; low prowling silhouette.

**Deliver** (format `bbmodel_entity`). `thornmaw/thornmaw.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `thornmaw/thornmaw.png` + `thornmaw/thornmaw_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.9 blocks long.

<a id="starhaven:pearlback"></a>

### starhaven:pearlback

**Pearlback** — A gentle shell-backed grazer of the lagoons and reef flats: cropping seagrape and seagrass, unhurried, curious.

| Field | Value |
|---|---|
| Entity id | `starhaven:pearlback` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Pelagia (Elysian system, island ocean); biomes `pelagia_shallows`, `pelagia_isles` |
| Medium / habitat | water / `OPEN_WATER` |
| Traits | curious (approaches submersibles and lamps, circles at a distance) |
| Temperament | passive |
| Spawning | category `water_creature`, weight 6, group 1-2 |
| Body | health 20, attack 0, speed 0.05, turn rate 4 deg/tick, max pitch 25 deg |
| Hitbox (`sized`) | 1 wide x 0.5 tall blocks; eye height 0.3; culling box inflated by 0.8 blocks; tracking range 6 chunks |
| Current model size | 1.512 x 0.5 x 1.094 blocks (W x H x L, 24.2 x 8 x 17.5 px), top at y = 9 px; 9 boxes, 15 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** A gentle lagoon grazer (turtle-like): a domed pearly, iridescent shell, teal skin, four paddle flippers and a blunt beaked head.

**Movement style.** Slow flipper strokes (sea turtle-like); grazes seagrass.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:pearlback`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `flipper_fl`, `flipper_fr`, `flipper_hl`, `flipper_hr`, `head`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/pearlback.png` (128 x 32 today) and glow layer `pearlback_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.5 (constant)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0.6; 0 = stays level).
- Shadow radius 0.6 blocks.

**Direction.** Domed iridescent shell, flippers with a stroke-friendly pivot.

**Deliver** (format `bbmodel_entity`). `pearlback/pearlback.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `pearlback/pearlback.png` + `pearlback/pearlback_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.6 blocks long.

<a id="starhaven:sunskipper"></a>

### starhaven:sunskipper

**Sunskipper** — Shoaling surface fish of the sunlit reefs: quick, silver-gold, scattering in flashes.

| Field | Value |
|---|---|
| Entity id | `starhaven:sunskipper` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Pelagia (Elysian system, island ocean); biomes `pelagia_shallows`, `pelagia_isles` |
| Medium / habitat | water / `OPEN_WATER` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `water_ambient`, weight 25, group 4-8 |
| Body | health 3, attack 0, speed 0.11, turn rate 15 deg/tick, max pitch 45 deg |
| Hitbox (`sized`) | 0.4 wide x 0.3 tall blocks; eye height 0.18; culling box inflated by 0.35 blocks; tracking range 6 chunks |
| Current model size | 0.863 x 0.375 x 0.812 blocks (W x H x L, 13.8 x 6 x 13 px), top at y = 6 px; 6 boxes, 11 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** A small shoaling surface fish: blue back, silver-gold flanks and gold fins that flash as it turns.

**Movement style.** Quick shoaling fish that flashes as it turns.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:sunskipper`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.30 rad/tick; age-based sways | loop | 21 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 21 ticks) |
| `swim` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.30+1.00)) |
| `swim_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 4 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `tail`, `tail_fin`, `wing_left`, `wing_right`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/sunskipper.png` (128 x 16 today) and glow layer `sunskipper_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.7 + 0.3*sin(age*0.1 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 1; 0 = stays level).
- Shadow radius 0.15 blocks.

**Direction.** Tiny shoaling fish, clean colour bands.

**Deliver** (format `bbmodel_entity`). `sunskipper/sunskipper.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `sunskipper/sunskipper.png` + `sunskipper/sunskipper_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.1 blocks long.

<a id="starhaven:shore_strider"></a>

### starhaven:shore_strider

**Shore Strider** — A stilt-legged wader of the beaches: picks along the water's edge, steps away from anyone who comes close.

| Field | Value |
|---|---|
| Entity id | `starhaven:shore_strider` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Pelagia (Elysian system, island ocean); biomes `pelagia_isles`, `pelagia_shallows` |
| Medium / habitat | land / `GROUND` |
| Traits | skittish (flees players and moving vehicles); amphibious (breathes in water and air) |
| Temperament | passive |
| Spawning | category `ambient`, weight 10, group 1-3 |
| Body | health 8, attack 0, speed 0.25, turn rate 14 deg/tick |
| Hitbox (`sized`) | 0.6 wide x 1.3 tall blocks; eye height 0.78; culling box inflated by 0.6 blocks; tracking range 6 chunks |
| Current model size | 0.438 x 1.544 x 1.506 blocks (W x H x L, 7 x 24.7 x 24.1 px), top at y = 24.7 px; 14 boxes, 22 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** A stilt-legged wader (heron-like): white body, very long thin legs, a long neck and long pointed bill, teal wing coverts and orange accents on the bill and legs.

**Movement style.** Slow, deliberate stilt-legged wading with a bobbing neck; steps away when approached.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:shore_strider`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.05+1.00)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `leg_left`, `leg_right`, `neck`, `shin_left`, `shin_right`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/shore_strider.png` (128 x 16 today) and glow layer `shore_strider_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 (constant)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.812 blocks (factor 0; 0 = stays level).
- Shadow radius 0.4 blocks.

**Direction.** Very long legs with knees bending backwards, long bill.

**Deliver** (format `bbmodel_entity`). `shore_strider/shore_strider.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `shore_strider/shore_strider.png` + `shore_strider/shore_strider_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.8 blocks long.

## Obsidian system (Ferrus, Tempest, Infernum) — 6 species

<a id="starhaven:ore_grazer"></a>

### starhaven:ore_grazer

**Ore Grazer** — Squat armoured herd grazer that licks the metal lichen off the rock; keeps together behind a leader.

| Field | Value |
|---|---|
| Entity id | `starhaven:ore_grazer` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Ferrus (Obsidian system, iron world); biomes `ferrus_dark_plains`, `ferrus_rust_dunes`, `ferrus_iron_mountains` |
| Medium / habitat | land / `GROUND`; Ferrus, on its rock/sand within 10 blocks of metal lichen |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)) |
| Temperament | neutral |
| Spawning | category `creature`, weight 8, group 2-3 |
| Body | health 26, attack 4, speed 0.16, turn rate 8 deg/tick |
| Hitbox (`sized`) | 1.2 wide x 1 tall blocks; eye height 0.6; culling box inflated by 0.8 blocks; tracking range 6 chunks |
| Current model size | 1 x 1.031 x 1.938 blocks (W x H x L, 16 x 16.5 x 31 px), top at y = 16.5 px; 20 boxes, 29 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** Squat six-legged armoured grazer: three iron back plates with rusted rims and copper-gold mineral nodules, flat rasping muzzle, amber eyes

**Behaviour (as implemented).** Herds behind a leader, drops its head to lick the lichen

**Movement style.** Squat six-legged armoured plod; herd grazer.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ore_grazer`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `body`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ore_grazer.png` (128 x 64 today) and glow layer `ore_grazer_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.2*sin(age*0.04 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.5 blocks (factor 0; 0 = stays level).
- Shadow radius 0.7 blocks.

**Direction.** Heavy armoured plates with rusted rims, mineral nodules; low head for licking lichen.

**Deliver** (format `bbmodel_entity`). `ore_grazer/ore_grazer.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ore_grazer/ore_grazer.png` + `ore_grazer/ore_grazer_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.8 blocks long.

<a id="starhaven:ferrowing"></a>

### starhaven:ferrowing

**Ferrowing** — Iron-fringed flier that clings to the magnetite formations and flits between them.

| Field | Value |
|---|---|
| Entity id | `starhaven:ferrowing` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Ferrus (Obsidian system, iron world); biomes `ferrus_dark_plains`, `ferrus_iron_mountains`, `ferrus_rust_dunes` |
| Medium / habitat | air / `AIRSPACE`; Ferrus, 1–12 over the ground within 12 of magnetite |
| Traits | percher (perches on a block between flights); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `ambient`, weight 10, group 2-3 |
| Body | health 5, attack 0, speed 0.12, turn rate 12 deg/tick, max pitch 45 deg |
| Hitbox (`sized`) | 0.55 wide x 0.35 tall blocks; eye height 0.21; culling box inflated by 0.45 blocks; tracking range 6 chunks |
| Current model size | 1.812 x 0.25 x 0.875 blocks (W x H x L, 29 x 4 x 14 px), top at y = 6 px; 8 boxes, 14 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Palm-sized gunmetal flier with wings fringed in iron filaments (lit violet)

**Behaviour (as implemented).** Perches on the formations (wings folded up), flits on; skittish

**Movement style.** Small quick flapping flier that flits between magnetite and clings to it (wings folded up).

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 while perched (PerchGoal) on top of the perch block (magnetite).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ferrowing`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.60 rad/tick; age-based sways | loop | 63 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 10 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 3 ticks at amount 1 (2*pi/(0.60+1.30)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 3 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `perch` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ferrowing.png` (128 x 16 today) and glow layer `ferrowing_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `(0.55 + 0.3*sin(age*0.11 + id)) * (1 - 0.5*rest)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.6; 0 = stays level).
- Shadow radius 0.2 blocks.

**Direction.** Small gunmetal flier with filament-fringed wings (glow), perching pose with wings folded up.

**Deliver** (format `bbmodel_entity`). `ferrowing/ferrowing.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ferrowing/ferrowing.png` + `ferrowing/ferrowing_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.45 blocks long.

<a id="starhaven:storm_skimmer"></a>

### starhaven:storm_skimmer

**Storm Skimmer** — Kite-shaped glider of the storm plains; rides the wind in loose flocks, veins glowing with static.

| Field | Value |
|---|---|
| Entity id | `starhaven:storm_skimmer` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Tempest (Obsidian system, storm world); biomes `tempest_storm_plains`, `tempest_highlands` |
| Medium / habitat | air / `AIRSPACE`; Tempest plains and highlands, 3–16 over the ground |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); glider (glides on held wings); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `ambient`, weight 10, group 3-5 |
| Body | health 6, attack 0, speed 0.14, turn rate 9 deg/tick, max pitch 30 deg |
| Hitbox (`sized`) | 0.9 wide x 0.3 tall blocks; eye height 0.18; culling box inflated by 0.7 blocks; tracking range 6 chunks |
| Current model size | 2 x 0.312 x 1.688 blocks (W x H x L, 32 x 5 x 27 px), top at y = 7 px; 9 boxes, 16 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Kite-shaped glider, slate body, pale storm-blue delta wings with glowing cyan veins

**Behaviour (as implemented).** Flocks riding the wind; veins flicker brighter in storms

**Movement style.** Kite glider riding the wind in loose flocks, occasional wing beats.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:storm_skimmer`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 70 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.25+0.70)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail`, `tail_fin`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/storm_skimmer.png` (128 x 32 today) and glow layer `storm_skimmer_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `min(1, (0.55 + 0.35*storm)*flick + 0.1*sin(age*0.05)); flick = sin(age*(0.3+0.9*storm)+id)>0.6 ? 1 : 0.7; storm = Tempest storm intensity 0..1` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.7; 0 = stays level).
- Shadow radius 0.3 blocks.

**Direction.** Kite/delta silhouette, thin translucent-looking membrane with glowing veins.

**Deliver** (format `bbmodel_entity`). `storm_skimmer/storm_skimmer.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `storm_skimmer/storm_skimmer.png` + `storm_skimmer/storm_skimmer_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.3 blocks long.

<a id="starhaven:coil_snail"></a>

### starhaven:coil_snail

**Coil Snail** — Large snail with a coiled copper-green shell; pulls into it when someone comes close. Grazes storm grass.

| Field | Value |
|---|---|
| Entity id | `starhaven:coil_snail` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Tempest (Obsidian system, storm world); biomes `tempest_valleys`, `tempest_storm_plains` |
| Medium / habitat | land / `GROUND`; Tempest valleys/plains, on turf within 8 of storm grass |
| Traits | hides (curls up / withdraws when someone comes close) |
| Temperament | passive |
| Spawning | category `axolotls`, weight 10, group 1-2 |
| Body | health 14, attack 0, speed 0.06, turn rate 5 deg/tick |
| Hitbox (`sized`) | 0.8 wide x 0.8 tall blocks; eye height 0.48; culling box inflated by 0.6 blocks; tracking range 6 chunks |
| Current model size | 0.537 x 0.812 x 1.238 blocks (W x H x L, 8.6 x 13 x 19.8 px), top at y = 13 px; 9 boxes, 14 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Big snail with a coiled copper shell, verdigris rim and a glowing spiral line

**Behaviour (as implemented).** Grazes; pulls into its shell when someone comes close

**Movement style.** Slow snail glide (foot ripple); withdraws into the shell when someone comes close.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Rest state.** REST = 1 (curled up / withdrawn) for 60-120 ticks when someone comes close, or 300-800 ticks of rest.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:coil_snail`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 90 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.03+0.35)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `curl` | synced REST (1); smoothed client-side 12%/tick | hold while on | about 25 ticks in, holds, about 25 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `eye_left`, `eye_right`, `head`, `shell`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/coil_snail.png` (128 x 32 today) and glow layer `coil_snail_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `(0.6 + 0.3*sin(age*0.03 + id)) * (1 - 0.4*rest)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0; 0 = stays level).
- Shadow radius 0.45 blocks.

**Direction.** Proper spiral shell, soft foot; clear withdraw pose (body hidden in shell).

**Deliver** (format `bbmodel_entity`). `coil_snail/coil_snail.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `coil_snail/coil_snail.png` + `coil_snail/coil_snail_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2 blocks long.

<a id="starhaven:slag_beetle"></a>

### starhaven:slag_beetle

**Slag Beetle** — Black volcanic-glass beetle warming itself at the fissures; heat-proof, skittish.

| Field | Value |
|---|---|
| Entity id | `starhaven:slag_beetle` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Infernum (Obsidian system, lava world); biomes `infernum_fissure_fields`, `infernum_ash_basins` |
| Medium / habitat | land / `GROUND`; Infernum fissure fields/basins, within 8 of a fissure |
| Traits | territorial (warns intruders near its home, then strikes); heat_proof (stands beside lava/fissures unharmed) |
| Temperament | territorial; its hits set the target on fire for 2 s |
| Spawning | category `axolotls`, weight 10, group 1-3 |
| Body | health 12, attack 2, speed 0.2, turn rate 12 deg/tick |
| Hitbox (`sized`) | 0.8 wide x 0.5 tall blocks; eye height 0.3; culling box inflated by 0.5 blocks; tracking range 6 chunks |
| Current model size | 0.95 x 0.431 x 1.125 blocks (W x H x L, 15.2 x 6.9 x 18 px), top at y = 7 px; 11 boxes, 19 parts |
| Per-individual size | x(1 +- 0.12), stable per entity UUID |

**Anatomy and look.** Cat-sized beetle with volcanic-glass wing cases split by a glowing seam

**Behaviour (as implemented).** Warms itself at the fissures; skittish; heat-proof

**Movement style.** Beetle scuttle (six legs); rears up and works its mandibles to warn.

**What the synced display value means for this species.** Territorial warning: a player within 6 blocks of its home is watched; DISPLAY = 40 + min(60, linger*60/70) rises from 40 to 100 over 70 ticks while the intruder stays within 4.5 blocks; at 100 it strikes once (30 ticks), then cools down 200 ticks. When provoked (hit) the fight goal holds DISPLAY = 100 for the whole fight (strike every 25 ticks). Cleared to 0 when hurt (one tick) and when the threat leaves.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:slag_beetle`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.05 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 126 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.05+0.90)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `warn` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/slag_beetle.png` (128 x 32 today) and glow layer `slag_beetle_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.7 + 0.2*sin(age*0.06 + id)*(1-warn) + 0.3*warn*(sin(age*(0.4+0.6*warn))>0 ? 1 : 0); warn = display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.25 blocks (factor 0; 0 = stays level).
- Shadow radius 0.4 blocks.

**Direction.** Glossy volcanic-glass elytra with an ember seam; mandibles that open wide in the warning.

**Deliver** (format `bbmodel_entity`). `slag_beetle/slag_beetle.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `slag_beetle/slag_beetle.png` + `slag_beetle/slag_beetle_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1.8 blocks long.

<a id="starhaven:ember_ray"></a>

### starhaven:ember_ray

**Ember Ray** — Ray-shaped flier soaring in the hot updrafts over the fissures, wings glowing like embers.

| Field | Value |
|---|---|
| Entity id | `starhaven:ember_ray` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Infernum (Obsidian system, lava world); biomes `infernum_fissure_fields`, `infernum_volcanic_peaks`, `infernum_ash_basins` |
| Medium / habitat | air / `AIRSPACE`; Infernum, 3–18 over the ground within 16 of a fissure |
| Traits | drifter (moves in pulses (thrust follows the swim/bell beat)); heat_proof (stands beside lava/fissures unharmed) |
| Temperament | neutral; its hits set the target on fire for 3 s |
| Spawning | category `ambient`, weight 8, group 1-2 |
| Body | health 14, attack 2, speed 0.05, turn rate 4 deg/tick, max pitch 20 deg |
| Hitbox (`sized`) | 1.4 wide x 0.4 tall blocks; eye height 0.24; culling box inflated by 1.1 blocks; tracking range 6 chunks |
| Current model size | 2.625 x 0.188 x 1.938 blocks (W x H x L, 42 x 3 x 31 px), top at y = 4.5 px; 10 boxes, 17 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Charcoal ray whose wing edges glow like embers, whip tail with a coal tip

**Behaviour (as implemented).** Soars in the thermals with slow wingbeats; heat-proof

**Movement style.** Slow soaring ray with occasional wingbeats in the thermals; whip tail.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:ember_ray`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.06 rad/tick; age-based sways | loop | 105 ticks (2*pi/idleBeat) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 26 ticks at amount 1 (2*pi/(0.06+0.18)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 23 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/ember_ray.png` (128 x 64 today) and glow layer `ember_ray_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.7 + 0.3*sin(age*0.05 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.6; 0 = stays level).
- Shadow radius 0.6 blocks.

**Direction.** Thin ray wings with glowing ember edges, whip tail with coal tip.

**Deliver** (format `bbmodel_entity`). `ember_ray/ember_ray.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `ember_ray/ember_ray.png` + `ember_ray/ember_ray_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 3.6 blocks long.

## Nyx system (Noctis, Glacius, Umbra) — 7 species

<a id="starhaven:lumenfly"></a>

### starhaven:lumenfly

**Lumenfly** — Glowing insect analogue: drifting swarms that circle the duskferns and gather at lamps.

| Field | Value |
|---|---|
| Entity id | `starhaven:lumenfly` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Noctis (Nyx system, eternal dusk); biomes all Noctis biomes |
| Medium / habitat | air / `AIRSPACE` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); light_attracted (drawn to lights (lamps, lit items in hand, vehicle headlights)) |
| Temperament | passive |
| Spawning | category `ambient`, weight 12, group 3-6 |
| Body | health 3, attack 0, speed 0.11, turn rate 14 deg/tick, max pitch 40 deg |
| Hitbox (`sized`) | 0.35 wide x 0.3 tall blocks; eye height 0.18; culling box inflated by 0.3 blocks; tracking range 6 chunks |
| Current model size | 0.738 x 0.294 x 0.644 blocks (W x H x L, 11.8 x 4.7 x 10.3 px), top at y = 6.2 px; 7 boxes, 13 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** A small glowing insect analogue: dark chitin body, a yellow-green lantern abdomen (the glow), two pairs of glassy wings.

**Movement style.** Small erratic swarming flight with buzzing wings.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:lumenfly`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.25 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 25 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 5 ticks at amount 1 (2*pi/(0.25+0.90)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `abdomen`, `antenna_left`, `antenna_right`, `wing_left`, `wing_right`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/lumenfly.png` (128 x 8 today) and glow layer `lumenfly_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.75 + 0.25*sin(age*0.21 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.6; 0 = stays level).
- Shadow radius 0.1 blocks.

**Direction.** Tiny insect with a bright lantern abdomen; keep wings as thin planes.

**Deliver** (format `bbmodel_entity`). `lumenfly/lumenfly.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `lumenfly/lumenfly.png` + `lumenfly/lumenfly_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 0.95 blocks long.

<a id="starhaven:duskhorn"></a>

### starhaven:duskhorn

**Duskhorn** — Long-legged nocturnal grazer: comes out at night in small herds, crops the moss, backs away from bright lamps.

| Field | Value |
|---|---|
| Entity id | `starhaven:duskhorn` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Noctis (Nyx system, eternal dusk); biomes `noctis_gloomwood`, `noctis_lumen_valley` |
| Medium / habitat | land / `GROUND` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); nocturnal (active at night only (rests/perches by day)); light_repelled (backs away from lights) |
| Temperament | neutral |
| Spawning | category `creature`, weight 10, group 2-4 |
| Body | health 18, attack 2, speed 0.22, turn rate 10 deg/tick |
| Hitbox (`sized`) | 0.9 wide x 1.6 tall blocks; eye height 0.96; culling box inflated by 0.8 blocks; tracking range 6 chunks |
| Current model size | 0.55 x 1.812 x 2.312 blocks (W x H x L, 8.8 x 29 x 37 px), top at y = 29 px; 18 boxes, 34 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** A long-legged nocturnal grazer (deer/elk-like, about 1.8 blocks with horns): dusk-violet hide, pale belly, swept-back horns, big eyes.

**Movement style.** Long-legged deer-like walk and bound; herd grazer that backs away from light.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:duskhorn`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 11 ticks at amount 1 (2*pi/(0.03+0.55)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 9 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `neck`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/duskhorn.png` (128 x 64 today) and glow layer `duskhorn_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.2*sin(age*0.05 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 1.125 blocks (factor 0; 0 = stays level).
- Shadow radius 0.6 blocks.

**Direction.** Deer-like silhouette, swept horns, long legs.

**Deliver** (format `bbmodel_entity`). `duskhorn/duskhorn.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `duskhorn/duskhorn.png` + `duskhorn/duskhorn_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.5 blocks long.

<a id="starhaven:gloomstalker"></a>

### starhaven:gloomstalker

**Gloomstalker** — The dark's hunter (Stage 7F: hostile; it was territorial): a low six-legged stalker of the forest floor. It goes for anyone on foot it sees within 10 blocks in the dark, frill raised and rattling, and bites (3 damage) — but it is light-shy: a lamp in hand or a helmet lamp keeps it away entirely and ends a chase at once. It never chases beyond its range (home + 26 blocks) or for more than 15 s, and there are none on Peaceful.

| Field | Value |
|---|---|
| Entity id | `starhaven:gloomstalker` (entity type, one per species) |
| Priority / status | high / needs_improvement |
| World / biomes | Noctis (Nyx system, eternal dusk); biomes `noctis_gloomwood`, `noctis_fungal_reach` |
| Medium / habitat | land / `GROUND` |
| Traits | light_repelled (backs away from lights) |
| Temperament | hostile (attacks players on foot it sees within 10 blocks without a light) |
| Spawning | category `monster`, weight 6, group 1-1 |
| Body | health 22, attack 3, speed 0.24, turn rate 12 deg/tick |
| Hitbox (`sized`) | 1 wide x 0.9 tall blocks; eye height 0.54; culling box inflated by 0.7 blocks; tracking range 6 chunks |
| Current model size | 1.062 x 0.856 x 1.944 blocks (W x H x L, 17 x 13.7 x 31.1 px), top at y = 11.7 px; 22 boxes, 39 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** The dark's hunter: a low six-legged stalker the size of a big dog: moss-black hide, a rose-coloured frill around the head that raises and strobes, pale-green eyes, a long body and tail.

**Movement style.** Low six-legged stalk, fast chase; raises and strobes its frill while hunting.

**What the synced display value means for this species.** Hunting/fight pose: DISPLAY = 100 for the whole chase and fight (FightGoal; strike every 25 ticks, reach 0.5 + 0.2*width blocks, up to 6 hits or 300 ticks), 0 otherwise.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:gloomstalker`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 8 ticks at amount 1 (2*pi/(0.04+0.70)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 7 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `frill`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/gloomstalker.png` (128 x 32 today) and glow layer `gloomstalker_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `display<0.05 -> 0.3; else 0.3 + 0.7*display*strobe, strobe = sin(age*(0.5+0.9*display))>0 ? 1 : 0.35` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.438 blocks (factor 0; 0 = stays level).
- Shadow radius 0.5 blocks.

**Direction.** The key predator of the dark: a menacing low silhouette, a big readable frill that raises and strobes, glowing eyes visible in darkness; strong strike and chase poses.

**Deliver** (format `bbmodel_entity`). `gloomstalker/gloomstalker.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `gloomstalker/gloomstalker.png` + `gloomstalker/gloomstalker_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.4 blocks long.

<a id="starhaven:nocturne"></a>

### starhaven:nocturne

**Nocturne** — The rare giant: a translucent drifting organism the size of a house that grazes the light over the lakes.

| Field | Value |
|---|---|
| Entity id | `starhaven:nocturne` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Noctis (Nyx system, eternal dusk); biomes `noctis_lumen_valley` |
| Medium / habitat | air / `AIRSPACE` |
| Traits | drifter (moves in pulses (thrust follows the swim/bell beat)); curious (approaches submersibles and lamps, circles at a distance); rare (rare giant (one per large region)) |
| Temperament | passive |
| Spawning | category `underground_water_creature`, weight 3, group 1-1, rarity: 1 in 8 spawn attempts |
| Body | health 80, attack 0, speed 0.035, turn rate 2 deg/tick, max pitch 15 deg |
| Hitbox (`sized`) | 2.6 wide x 2.4 tall blocks; eye height 1.44; culling box inflated by 3 blocks; tracking range 10 chunks; knockback resistance 1.0 |
| Current model size | 2 x 2.562 x 2 blocks (W x H x L, 32 x 41 x 32 px), top at y = 46 px; 16 boxes, 29 parts |
| Per-individual size | x(1 +- 0.06), stable per entity UUID |

**Anatomy and look.** The rare giant: a translucent violet glass bell the size of a house (about 2.5 blocks tall) with a teal glowing core drawn full-bright inside, rim flaps and long trailing tendrils.

**Movement style.** House-sized pulse drift: slow bell contractions, long tendrils swaying.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:nocturne`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 209 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 70 ticks at amount 1 (2*pi/(0.03+0.06)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 62 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer does not tip giants over (no rotation) and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `arm_0`, `arm_1`, `arm_2`, `arm_3`, `body`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/nocturne.png` (128 x 128 today) and glow layer `nocturne_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.45*(0.5 + 0.5*sin(swimPhase))` (id = entityId*0.37); fades out over the 20 death ticks.
- Translucent: drawn with `entityTranslucent` — the body texture alpha matters (soft, see-through).
- Full-bright "lantern" groups drawn in the main pass: `body/core` (keep these names; they stay lit inside a translucent body).
- Renderer pitches the body with its travel direction around y = 2 blocks (factor 0.2; 0 = stays level).
- Shadow radius 0 blocks.

**Direction.** House-sized translucent bell, layered alpha, very long tendrils; keep the full-bright core.

**Deliver** (format `bbmodel_entity`). `nocturne/nocturne.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `nocturne/nocturne.png` + `nocturne/nocturne_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 8.6 blocks long.

<a id="starhaven:rimeback"></a>

### starhaven:rimeback

**Rimeback** — Shaggy four-legged herd grazer of the snowfields: crystal spines along its back, scrapes the snow for lichen.

| Field | Value |
|---|---|
| Entity id | `starhaven:rimeback` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Glacius (Nyx system, ice world); biomes `glacius_frozen_plains`, `glacius_ice_peaks`, `glacius_geothermal_vale` |
| Medium / habitat | land / `GROUND` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)) |
| Temperament | neutral |
| Spawning | category `creature`, weight 10, group 2-4 |
| Body | health 26, attack 3, speed 0.19, turn rate 9 deg/tick |
| Hitbox (`sized`) | 1.3 wide x 1.4 tall blocks; eye height 0.84; culling box inflated by 0.9 blocks; tracking range 6 chunks |
| Current model size | 0.787 x 1.562 x 1.919 blocks (W x H x L, 12.6 x 25 x 30.7 px), top at y = 25 px; 20 boxes, 33 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** A shaggy four-legged herd grazer (yak-like): white shaggy coat, blue-grey face, a row of pale-blue crystal spines along the back.

**Movement style.** Heavy, shaggy four-legged plod; scrapes snow to graze.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots. NOTE: neutral animals fight back when hit, and the fight goal also sets DISPLAY = 100 for the whole fight, so the same feeding pose currently doubles as the fight pose (head down = charging).

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:rimeback`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.03 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 209 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 13 ticks at amount 1 (2*pi/(0.03+0.45)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 11 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `graze` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `head`, `leg_l0`, `leg_l1`, `leg_r0`, `leg_r1`, `shin_l0`, `shin_l1`, `shin_r0`, `shin_r1`, `tail`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/rimeback.png` (128 x 64 today) and glow layer `rimeback_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.5 + 0.2*sin(age*0.04 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.938 blocks (factor 0; 0 = stays level).
- Shadow radius 0.8 blocks.

**Direction.** Shaggy volume (stepped fur layers), crystal spines that catch light (glow).

**Deliver** (format `bbmodel_entity`). `rimeback/rimeback.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `rimeback/rimeback.png` + `rimeback/rimeback_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 3.1 blocks long.

<a id="starhaven:icewisp"></a>

### starhaven:icewisp

**Icewisp** — Small glowing ice-blue flier that dances around cryo crystals and the warm vents; drawn to lamps.

| Field | Value |
|---|---|
| Entity id | `starhaven:icewisp` (entity type, one per species) |
| Priority / status | low / needs_improvement |
| World / biomes | Glacius (Nyx system, ice world); biomes `glacius_frozen_plains`, `glacius_ice_peaks`, `glacius_geothermal_vale` |
| Medium / habitat | air / `AIRSPACE` |
| Traits | schooling (schools/herds/flocks behind a leader (followers copy the leader's feeding pose)); light_attracted (drawn to lights (lamps, lit items in hand, vehicle headlights)) |
| Temperament | passive |
| Spawning | category `ambient`, weight 10, group 2-4 |
| Body | health 4, attack 0, speed 0.12, turn rate 12 deg/tick, max pitch 40 deg |
| Hitbox (`sized`) | 0.4 wide x 0.4 tall blocks; eye height 0.24; culling box inflated by 0.3 blocks; tracking range 6 chunks |
| Current model size | 0.75 x 0.438 x 0.625 blocks (W x H x L, 12 x 7 x 10 px), top at y = 8.5 px; 6 boxes, 11 parts |
| Per-individual size | x(1 +- 0.15), stable per entity UUID |

**Anatomy and look.** A small glowing ice-blue flier: a frosted, faceted translucent shell around a bright blue core (full-bright), small fluttering wings.

**Movement style.** Small dancing flutter around crystals; drawn to lights.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots; school followers within 1.8 blocks of a feeding leader copy it.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:icewisp`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.20 rad/tick; age-based sways | loop | 31 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 31 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 6 ticks at amount 1 (2*pi/(0.20+0.80)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 5 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `fin_left`, `fin_right`, `fin_top`, `streamer`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/icewisp.png` (128 x 8 today) and glow layer `icewisp_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.75 + 0.25*sin(age*0.15 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Translucent: drawn with `entityTranslucent` — the body texture alpha matters (soft, see-through).
- Full-bright "lantern" groups drawn in the main pass: `body/core` (keep these names; they stay lit inside a translucent body).
- Renderer pitches the body with its travel direction around y = 0.219 blocks (factor 0.5; 0 = stays level).
- Shadow radius 0.1 blocks.

**Direction.** Faceted translucent shell, bright core, tiny wings.

**Deliver** (format `bbmodel_entity`). `icewisp/icewisp.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `icewisp/icewisp.png` + `icewisp/icewisp_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 1 blocks long.

<a id="starhaven:voidskate"></a>

### starhaven:voidskate

**Voidskate** — Dark diamond-shaped glider with glowing violet wing seams; rides the gravity wells' currents, rests under the floating rocks.

| Field | Value |
|---|---|
| Entity id | `starhaven:voidskate` (entity type, one per species) |
| Priority / status | medium / needs_improvement |
| World / biomes | Umbra (Nyx system, dark rogue world); biomes `umbra_drift_fields`, `umbra_rift_valleys`, `umbra_shadow_plains` |
| Medium / habitat | air / `AIRSPACE` |
| Traits | glider (glides on held wings); skittish (flees players and moving vehicles) |
| Temperament | passive |
| Spawning | category `ambient`, weight 8, group 1-3 |
| Body | health 10, attack 0, speed 0.13, turn rate 6 deg/tick, max pitch 30 deg |
| Hitbox (`sized`) | 1.2 wide x 0.4 tall blocks; eye height 0.24; culling box inflated by 0.8 blocks; tracking range 6 chunks |
| Current model size | 2 x 0.188 x 1.938 blocks (W x H x L, 32 x 3 x 31 px), top at y = 4.5 px; 8 boxes, 15 parts |
| Per-individual size | x(1 +- 0.1), stable per entity UUID |

**Anatomy and look.** A dark diamond-shaped glider (ray-like, about 2 blocks wide): near-black body with glowing violet wing seams, a thin tail.

**Movement style.** Gliding diamond ray riding gravity currents; slow undulating wing edges.

**What the synced display value means for this species.** Feeding pose: DISPLAY = 100 while it browses at a food block (60-140 ticks per spot), 0 between spots.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:voidskate`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.08 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 79 ticks) |
| `fly` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 17 ticks at amount 1 (2*pi/(0.08+0.30)) |
| `fly_fast` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 14 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `glide` | flying with low beat: wings held out; blend toward it as swimAmount falls | loop | same cycle as fly, low amplitude |
| `feed` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `tail_1`, `tail_2`, `wing_left`, `wing_left_tip`, `wing_right`, `wing_right_tip`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/voidskate.png` (128 x 32 today) and glow layer `voidskate_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.6 + 0.3*sin(age*0.06 + id)` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.188 blocks (factor 0.7; 0 = stays level).
- Shadow radius 0.3 blocks.

**Direction.** Near-black diamond with crisp violet glowing seams; thin wing tips that undulate.

**Deliver** (format `bbmodel_entity`). `voidskate/voidskate.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `voidskate/voidskate.png` + `voidskate/voidskate_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.8 blocks long.

## Stage 7F hunters (Infernum, Umbra) — 2 species

<a id="starhaven:scorchback"></a>

### starhaven:scorchback

**Scorchback** — Infernum's hunter: comes for anyone it sees within 12 blocks near the fissures; its bite (4) sets them alight.

| Field | Value |
|---|---|
| Entity id | `starhaven:scorchback` (entity type, one per species) |
| Priority / status | high / needs_improvement |
| World / biomes | Infernum (Obsidian system, lava world); biomes `infernum_fissure_fields`, `infernum_ash_basins` |
| Medium / habitat | land / `GROUND` |
| Traits | heat_proof (stands beside lava/fissures unharmed) |
| Temperament | hostile (attacks players on foot it sees within 12 blocks); its hits set the target on fire for 2 s |
| Spawning | category `monster`, weight 5, group 1-2 |
| Body | health 26, attack 4, speed 0.25, turn rate 12 deg/tick |
| Hitbox (`sized`) | 1.1 wide x 0.9 tall blocks; eye height 0.54; culling box inflated by 0.8 blocks; tracking range 6 chunks |
| Current model size | 1.062 x 0.944 x 2.362 blocks (W x H x L, 17 x 15.1 x 37.8 px), top at y = 15.1 px; 23 boxes, 41 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Infernum's hunter: a lean six-legged predator (about 2.4 blocks long) in dark basalt plates split by glowing orange slag seams; a spine crest that rises when hunting, a heavy head whose jaw drops on a glowing maw, a two-segment tail.

**Movement style.** Lean six-legged predator: fast skittering run, low hunting crouch with raised crest.

**What the synced display value means for this species.** Hunting/fight pose: DISPLAY = 100 for the whole chase and fight (FightGoal; strike every 25 ticks, reach 0.5 + 0.2*width blocks, up to 6 hits or 300 ticks), 0 otherwise.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:scorchback`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 126 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.80)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `crest`, `head`, `jaw`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `tail_1`, `tail_2`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/scorchback.png` (128 x 64 today) and glow layer `scorchback_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.55 + 0.15*sin(age*0.09 + entityId) + 0.3*display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.5 blocks (factor 0; 0 = stays level).
- Shadow radius 0.55 blocks.

**Direction.** A clear predator read: plated six-legged body, a crest that rises, a jaw that drops onto a glowing maw, brighter seams when hunting.

**Deliver** (format `bbmodel_entity`). `scorchback/scorchback.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `scorchback/scorchback.png` + `scorchback/scorchback_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.7 blocks long.

<a id="starhaven:riftcrawler"></a>

### starhaven:riftcrawler

**Riftcrawler** — Umbra's ambusher: goes for anyone it sees within 10 blocks in the rift valleys; a raking strike (3).

| Field | Value |
|---|---|
| Entity id | `starhaven:riftcrawler` (entity type, one per species) |
| Priority / status | high / needs_improvement |
| World / biomes | Umbra (Nyx system, dark rogue world); biomes `umbra_rift_valleys`, `umbra_shadow_plains` |
| Medium / habitat | land / `GROUND` |
| Traits | none |
| Temperament | hostile (attacks players on foot it sees within 10 blocks) |
| Spawning | category `monster`, weight 5, group 1-1 |
| Body | health 20, attack 3, speed 0.26, turn rate 14 deg/tick |
| Hitbox (`sized`) | 1 wide x 0.8 tall blocks; eye height 0.48; culling box inflated by 0.9 blocks; tracking range 6 chunks |
| Current model size | 1.25 x 0.988 x 1.562 blocks (W x H x L, 20 x 15.8 x 25 px), top at y = 15 px; 20 boxes, 39 parts |
| Per-individual size | x(1 +- 0.08), stable per entity UUID |

**Anatomy and look.** Umbra's ambusher: a spindly long-legged arthropod (mantis/spider-like): near-black carapace, violet glowing seams and eyes, a segmented abdomen and two raptorial forelimbs ending in pale bone blades.

**Movement style.** Spindly long-legged gait (legs swing and lift high); rears up to strike with blades.

**What the synced display value means for this species.** Hunting/fight pose: DISPLAY = 100 for the whole chase and fight (FightGoal; strike every 25 ticks, reach 0.5 + 0.2*width blocks, up to 6 hits or 300 ticks), 0 otherwise.

**Animations required** (full timing, pivots and the current formulas: `docs/assets/ANIMATION_SPECIFICATIONS.md#starhaven:riftcrawler`):

| Clip | Driven by | Loop | Duration |
|---|---|---|---|
| `idle` | always (no movement); swimPhase advances at idleBeat 0.04 rad/tick; age-based sways | loop | 79 ticks (slowest age sway); the cycle phase also creeps at idleBeat (one cycle per 157 ticks) |
| `walk` | swimAmount 0..1 (speed / reference speed, smoothed 0.15/tick); cycle phase advances idleBeat + beat*amount | loop | 7 ticks at amount 1 (2*pi/(0.04+0.90)) |
| `run` | swimAmount above 1 (up to 1.4; fleeing/chasing); the phase speed caps at amount 1.2 | loop | 6 ticks (2*pi/(idleBeat + 1.2*beat)) |
| `hunt` | synced DISPLAY 0..100 (smoothed client-side +30%/tick toward the target) | hold while on | about 10 ticks in, holds, about 10 ticks out |
| `strike` | One bite/rake per hit (synced since Stage 7J: entity event 4 when it lands, client `anim().strike(partial)`); the server strikes every 25 ticks in a fight (and once after the 70-tick warning for territorial animals). Needs a new entity event to trigger. | once | 8-12 ticks |
| `hurt` | NEW (optional): vanilla hurtTime 10 -> 0 is known on the client with no extra sync; today only the red tint | once | 10 ticks |
| `death` | NEW (optional): vanilla deathTime 0 -> 20; today the renderer tips the body 90 degrees onto its side and the glow fades over 20 ticks | once, hold last frame | 20 ticks |

**Groups the code animates (keep these names and the parent chain):** `abdomen`, `arm_left`, `arm_right`, `blade_left`, `blade_right`, `head`, `leg_l0`, `leg_l1`, `leg_l2`, `leg_r0`, `leg_r1`, `leg_r2`, `shin_l0`, `shin_l1`, `shin_l2`, `shin_r0`, `shin_r1`, `shin_r2`.

**Rendering requirements.**

- Texture `assets/starhaven/textures/entity/creature/riftcrawler.png` (128 x 32 today) and glow layer `riftcrawler_glow.png` (same size, transparent except the glowing pixels; drawn full-bright with additive "eyes" blending).
- Glow brightness per frame: `0.35 + 0.1*sin(age*0.05 + entityId) + 0.55*display` (id = entityId*0.37); fades out over the 20 death ticks.
- Renderer pitches the body with its travel direction around y = 0.625 blocks (factor 0; 0 = stays level).
- Shadow radius 0.5 blocks.

**Direction.** Spindly and alien: very long thin legs, pale bone blades that unfold, violet eyes; a strong rear-up strike pose.

**Deliver** (format `bbmodel_entity`). `riftcrawler/riftcrawler.bbmodel` (Blockbench "Modded Entity", 16 px = 1 block, feet at y = 0, facing -Z / north, box UV), `riftcrawler/riftcrawler.png` + `riftcrawler/riftcrawler_glow.png` (power-of-two sizes, at most 256 x 256), and the clips above as Blockbench animations named exactly as in the table. Keep the hitbox; the model may be up to about 2.8 blocks long.

## Ruin creatures (spoiler specs)

These are specified in a separate spoiler file that the asset author receives directly. They are listed here only so
the count is complete; their looks, attacks and animations are deliberately not described in this public file.

- Ruin creature — see spoiler spec.
- Guardian 1 — see spoiler spec.
- Guardian 2 — see spoiler spec.
- Guardian 3 — see spoiler spec.
- Guardian projectile — see spoiler spec.

Spoiler spec: `docs/spoilers/assets/BOSS_SPECIFICATIONS.md` (hand it over without reading).
