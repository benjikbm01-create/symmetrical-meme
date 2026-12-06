# Starhaven — wildlife (Stage 5C Europa, Stage 5E Halcyon)

Legend: ✅ implemented · 🛠 planned. Europa was the first world with life: five original species under the ice, built
on a reusable creature architecture. Stage 5E adds twelve species on the four Halcyon worlds (Viridia, Neridia,
Aetheris, Vulkar) on the same architecture, with a walking base and a flying/floating base beside the swimming one:
17 species in all, every one scannable, every one harmless except the Ribbonjaw's single announced nip.

Contact sheet (all 17): `docs/art/contact_sheet_creatures.png`; per-species model sheets (views, glow, three poses from
the same formulas as the game — the third shows the species' state: gape, grazing, curled, perched, digging — scale
with a player, atlas): `docs/art/creature_preview_<id>.png`; in-game screenshots (Europa only):
`docs/screenshots/stage5_creatures/`.

## Stage 7F: temperaments, drops, two hunters ✅ (details: `STAGE7_WILDLIFE_FOOD.md`)
42 species. Every species now has a **temperament** (`Species.Temperament`; the shared `CreatureGoals.FightGoal`):
27 passive (flee when hurt), 9 neutral (fight back when hurt; the herd or group joins in: Ventshell, Mossback, Seep
Crab, Plumehorn, Shimmerhorn, Ore Grazer, Ember Ray, Duskhorn, Rimeback), 3 territorial (warn, then strike: Ribbonjaw,
Thornmaw, **Slag Beetle**), 3 hostile (attack on sight within a short range, monster category, none on Peaceful:
**Gloomstalker** — kept off by any light —, and two new species, the **Scorchback** of Infernum and the
**Riftcrawler** of Umbra). Every species has a loot table (31 drop something; the rare giants nothing). The statements
below that call a species "harmless" or say "no loot" describe Stage 5–6 and are superseded by this section; the PDA
texts were updated by `tools/data/generate_stage7_wildlife_data.py`. Models of the two new hunters:
`tools/art/generate_creatures_stage7.py` (`WildlifeCreatureGeometry`, previews `docs/art/creature_preview_scorchback.png`,
`_riftcrawler.png`); the Slag Beetle's warning (head reared, slag seams strobing) is in `creatures_obsidian.py`. Real
client screenshots (Scorchbacks, Riftcrawler hunting/idle, Gloomstalker, a Mossback herd, Slag Beetles warning):
`docs/screenshots/stage7_wildlife/`.

## Elysian species ✅ (Stage 6E, `elysian.ElysianCreatures`)
Ten more species on the same architecture: Zephyria — Windray, Puffkin, Plumehorn; Aurora — Shimmerhorn, Glimmerkit,
Nightwisp (nocturnal), Thornmaw (territorial: warns, then one nip); Pelagia — Pearlback, Sunskipper, Shore Strider.
Behaviour, spawn rules, caps, models (`tools/art/generate_creatures_elysian.py`, `ElysianCreatureGeometry`,
`ElysianCreatureAnimations`) and the real-server spawn counts: `docs/STAGE6_ELYSIAN.md`. 27 species in all.

## Halcyon species ✅ (Stage 5E, `creature.HalcyonSpecies`)

| Species (id) | World, where | Behaviour | Spawning (category, weight, group) | Own cap |
|---|---|---|---|---|
| **Mossback** (`mossback`) — pony-sized six-legged grazer: teal-grey banded hide, living moss on the back with three soft violet plates, cream belly, long neck, broad spoon muzzle, fan ear frills, lit cyan cheek spots, tufted tail | Viridia jungle and highlands, standing on Viridia soil/loam | Herds behind a leader (formation spaced for its size); the leader browses the moss and the herd drops its heads with it (synced grazing pose); walks home if it strays > 32 blocks; flees only what hurts it | creature, 10, 2–4 | 6 within 32 |
| **Spore Crawler** (`spore_crawler`) — round puffball crawler: stepped mauve shell with five glowing magenta puffballs, cream pleated skirt, four pairs of stubby legs, gold-tipped eye stalks | Viridia spore hollows, on soil within 8 blocks of sporebells | Grazes beside sporebells; a player or moving vehicle within 6 blocks makes it **curl up** (legs and eyes tucked, glow brighter) and puff a harmless spore cloud; it uncurls a few seconds after they leave | axolotls (own small cap), 10, 1–3 | 5 within 24 |
| **Parasol Glider** (`parasol_glider`) — small fawn glider with a four-cornered teal membrane ringed in gold like a parasol cap's gills (rim glows), big teal-shine eyes, tail tuft | Viridia jungle and hollows, in the air within 8 blocks of a parasol cap (2–14 over the ground or right under a cap) | **Hangs upside down under parasol caps** (perch goal; the renderer rolls it over, wings folded), glides to another cap with a whistle; flits around the caps; skittish | underground water creature (own cap of 5), 10, 1–3 | 6 within 24 |
| **Glowmoth** (`glowmoth`) — palm-sized night moth: indigo fur, gold collar and feathered antennae, violet forewings with glowing eyespots, pale tailed hindwings with lit tips, glowing abdomen | Viridia, 0–8 blocks over the ground near glowfronds, **night only** | Flutters around glowfronds and drifts to lamps / torches in hand; by day rests on the ground (wings swept back, dim) | ambient, 12, 2–4 | 10 within 20 |
| **Reefdart** (`reefdart`) — tall coin-shaped reef fish banded coral orange and violet, white-edged black eye stripe, turquoise gill lights, raked violet sail with a glowing lilac edge, lyre tail | Neridia reefs and isles: water 1–16 below the (open) surface, 1–12 over the floor, within 8 blocks of glowcoral / lantern kelp / tide fans / reefstone | Schools behind a leader (who leads it to the reef); scatters from swimmers, circles submersibles | water ambient, 25, 4–8 | 16 within 16 |
| **Lantern Slug** (`lantern_slug`) — forearm-long sea slug: emerald mantle, pale frilled foot, rhinophores and feeding tentacles, two rows of cerata whose tips glow green-gold | Neridia shallows, on the floor (2–18 deep) within 8 blocks of lantern kelp | Crawls the kelp bed and grazes beside the kelp (head lowered); very slow | axolotls (own small cap), 10, 1–2 | 4 within 24 |
| **Deepwing** (`deepwing`) — the rare giant: a 4.5-block trench ray, slate-indigo with pale spots, a chain of teal photophores along the wing margins, filter mouth between curled horns, gold eyes, long whip tail with a lit tip | Neridia deep: water 30–96 below the surface, 2–16 over the floor, open water 6 blocks around | Slow wingbeats; drifts to hydrothermal vents in the trenches; curious about submersibles | water creature, 3, 1, **RARE** (one region in three, 1 in 8 valid attempts, 10-minute cooldown per world, as the Veilwhale) | 1 within 128 |
| **Seep Crab** (`seep_crab`) — hand-span shore crab: frost-white carapace with lilac rims and glowing hydrate-blue spots, black stalked eyes, one big violet-tipped claw | Neridia beaches: on sand within 6 blocks of a methane seep, never in water at spawn | Picks at the seeps (claws working), **scuttles sideways** (the model walks at 90°) away from anyone close; breathes in water; stays within 12 blocks of home | ambient (Neridia has no fliers), 10, 2–4 | 6 within 16 |
| **Cloudbell** (`cloudbell`) — cow-sized translucent gas-bladder jelly: pearly lavender tiers with lit seams, a glowing sail crest, a gold heart drawn full-bright inside, rudder fins, beaded tendrils and two ribbons | Aetheris: 2–14 blocks **under** an island or 3–16 over one, never over open void | Drifts in slow pulses (thrust follows the pulse, gentle bob), within 40 blocks of home | creature, 8, 1–2 | 3 within 40 |
| **Shardwing** (`shardwing`) — crystal-winged flier: pale lilac body, three glowing crystal spines, faceted crystalline wings with lit veins, crystal beak, cross-vaned tail | Aetheris: under an island or 1–10 over one, within 16 blocks of aether crystal | Flocks behind a leader who grazes the crystals; chimes; scatters when approached | ambient, 12, 3–5 | 10 within 24 |
| **Cinder Skink** (`cinder_skink`) — arm-long charcoal lizard crazed with glowing ember seams, obsidian spikes, heat-pit eyes, glowing tail tip | Vulkar: on basalt / ash / obsidian / magma within 6 blocks of lava, **never in lava** | Basks at the lava's edge (glows hotter, head raised), darts away from anyone close; heat-proof but never paths into lava | ambient (Vulkar has no fliers), 10, 1–3 | 6 within 20 |
| **Ash Delver** (`ash_delver`) — dog-sized mole-like burrower: ash-grey shovel head, red heat-pit eyes, six-feeler snout, three dark back plates with glowing amber seams, spade forelimbs | Vulkar ash wastes, on ash only | **Surfaces in a spray of ash to sniff the air, then sinks back** (rests buried 15–40 s, out ≥ 20 s); sinks at once when someone comes within 6 blocks (only into ash; off the ash it runs instead); a buried delver shows only its back plates and is not pushed around | axolotls (own small cap), 8, 1–2 | 3 within 32 |

No loot from any Halcyon species: none had a clear use that the existing food (sunpods) and materials do not cover,
so per "small and polished" nothing half-useful was registered. XP 1 (Deepwing 10).

## Obsidian species ✅ (Stage 6F, `obsidian.ObsidianSpecies`; details in `STAGE6_OBSIDIAN.md`)

| Species (id) | World, where | Behaviour | Spawning (category, weight, group) | Own cap |
|---|---|---|---|---|
| **Ore Grazer** (`ore_grazer`) — squat six-legged armoured grazer: three iron back plates with rusted rims and copper-gold mineral nodules, flat rasping muzzle, amber eyes | Ferrus, on its rock/sand within 10 blocks of metal lichen | Herds behind a leader, drops its head to lick the lichen | creature, 8, 2–3 | 6 within 32 |
| **Ferrowing** (`ferrowing`) — palm-sized gunmetal flier with wings fringed in iron filaments (lit violet) | Ferrus, 1–12 over the ground within 12 of magnetite | Perches on the formations (wings folded up), flits on; skittish | ambient, 10, 2–3 | 8 within 24 |
| **Storm Skimmer** (`storm_skimmer`) — kite-shaped glider, slate body, pale storm-blue delta wings with glowing cyan veins | Tempest plains and highlands, 3–16 over the ground | Flocks riding the wind; veins flicker brighter in storms | ambient, 10, 3–5 | 10 within 32 |
| **Coil Snail** (`coil_snail`) — big snail with a coiled copper shell, verdigris rim and a glowing spiral line | Tempest valleys/plains, on turf within 8 of storm grass | Grazes; pulls into its shell when someone comes close | axolotls (own cap), 10, 1–2 | 4 within 24 |
| **Slag Beetle** (`slag_beetle`) — cat-sized beetle with volcanic-glass wing cases split by a glowing seam | Infernum fissure fields/basins, within 8 of a fissure | Warms itself at the fissures; skittish; heat-proof | axolotls (own cap), 10, 1–3 | 6 within 20 |
| **Ember Ray** (`ember_ray`) — charcoal ray whose wing edges glow like embers, whip tail with a coal tip | Infernum, 3–18 over the ground within 16 of a fissure | Soars in the thermals with slow wingbeats; heat-proof | ambient, 8, 1–2 | 4 within 40 |

Real natural spawning (`runObsidianCheck`, 60–90 s watches at each origin, see `STAGE6_OBSIDIAN.md`): Ferrus 10 Ore
Grazers + 15 Ferrowings, Tempest 16 Storm Skimmers + 5 Coil Snails, Infernum 6 Slag Beetles + 6 Ember Rays; every
flier in its band, every walker on its own ground, none in lava.

## Europa species ✅ (Stage 5C, `creature.CreatureSpecies`)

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
| `creature.Species` | All of a species as data: world (planet id, dimension, biomes), medium (`WATER`, `LAND`, `AIR`), habitat (Europa: `UNDER_ICE`, `ICE_CAVE_WATER`, `VENT_FIELD`, `MID_WATER`, `DEEP_OPEN_WATER` — all under a solid ceiling; Halcyon: `OPEN_WATER`, `GROUND`, `AIRSPACE`), traits (`SCHOOLING`, `CURIOUS`, `SKITTISH`, `TERRITORIAL`, `NOCTURNAL`, `LIGHT_ATTRACTED`, `LIGHT_REPELLED`, `VENT_DWELLER`, `BOTTOM_DWELLER`, `HUNTER`, `FILTER_FEEDER`, `DRIFTER`, `RARE`, and since 5E `PERCHER`, `GLIDER`, `HIDES`, `BURROWER`, `AMPHIBIOUS`, `HEAT_PROOF`), feed (block predicate + reach, optionally required for spawning), ground blocks (land), perch block (hang under / sit on), roam leash, size, health/attack/speed/turn rate/max pitch, spawn category/weight/group, density cap/radius, band (water: depth under the ceiling or surface / above the floor; air: ground below / overhang above), rarity, beat, sounds. |
| `creature.CreatureSpecies` / `creature.HalcyonSpecies` | The five Europa and twelve Halcyon definitions (`CreatureSpecies.ALL_WORLDS` = all 17). |
| `creature.Wildlife` | The contract the goals use (steer, random spot, can-go, habitat band, home, display value, in-medium, rest state, animation state) — each base implements it with its own movement and gets every goal. |
| `creature.WildCreature` | What land and air animals share (`PathfinderMob`): species, home, synced display value and rest state (0 active, 1 perched/curled, 2 buried), animation state, sounds, heat-proofing, amphibious breathing, no leads, the save rule. |
| `creature.LandCreature` | The walking base: vanilla ground navigation over short paths (a path is not recomputed while it already heads to about the same place; no path = no move, so never straight over a cliff or into lava — lava stays forbidden even for heat-proof species, which only lose the fear of standing beside it); spots stand on the species' ground with free air at its height and no fluid; band = within `roam` of home; vanilla float goal. |
| `creature.FlyingCreature` | The flying/floating base: no gravity, no falling AI, direct steering (`FlightControl`: yaw/pitch at the turn rate, thrust against air drag 0.9; hovers straight in over the last 2.5 blocks; drifters pulse and bob; gliders climb at reduced thrust). Band = ground in the floor band or an overhang in the ceiling band, within `roam` of home. **Void guards:** every 10 ticks a bounded probe marks it "lost" when neither ground nor overhang is near; lost, or more than `floorMax + 8` below home, it may only climb, and the band goal flies it home. Never falls, takes no fall damage. |
| `creature.CreatureAnim` | Client animation state as plain numbers (cycle phase/amount, bend, pitch, display, rest), ticked by every base on the client. |
| `creature.AquaticCreature` | The water base (`WaterAnimal`): direct steering (`SwimControl`: yaw/pitch at the species' turn rate, thrust along the heading, drag 0.9, neutral buoyancy; drifters pulse; bottom dwellers sink slightly), flop when stranded, synced 0–100 display value, filter feeding, sounds, client animation state (swim phase/amount, turn bend, pitch, glow — plain numbers, no client classes). |
| `creature.CreatureGoals` | Shared goals, picked by traits. Priorities: territory 0, hide/flee 1, back to band/home 2, hunt 3, lights / feed 4, school-herd-flock / perch 5, wander 6. The feed goal (was the vent goal) works for any feed predicate (vents, kelp, seeps, lava edges, crystals, glowfronds, moss; schools: only the leader feeds, a herd grazes together); the perch goal (gliders under caps, moths by day); the hide goal (curl up / sink into the ground when someone comes close; burrowers also rest buried on their own);
the leave-fluid goal (a walker that ends up in lava — or water, unless amphibious — scrambles to the nearest standing
spot at once; found by the real-server check, where a skink shouldered off a lava edge stayed in the lava). Every neighbour query is a bounded box (≤ 24 blocks, ≤ 12 neighbours) run every 5–60 ticks; block searches are palette-first and skip unloaded chunks. |
| `creature.CreatureSpawning` | Biome spawners (Fabric biome modification: no world data changed), the placement predicate, bounded column probes, density counts. |
| `creature.Creatures` | Registers one entity type per species (attributes; `IN_WATER`, `ON_GROUND` or `NO_RESTRICTIONS` placement by medium + the species predicate) and maps species ↔ type. Types are fields of `ModEntities`. |
| `creature.CreatureSounds` | Resolves `starhaven:creature.<id>.<event>` if registered, else the vanilla fallback in the definition, else silence. |
| `client.creature.*` | `CreatureGeometry` (generated), `CreatureModel` (rest pose + animator; "lantern" parts drawn full-bright in the main pass), `CreatureRenderer` (any `Wildlife`: pitch around the body's middle, ±size per individual from the UUID, translucent bell/cloudbell, a fixed yaw offset for the sideways crab, a rest roll for the hanging glider, a rest sink for the burrower, glow layer via `RenderType.eyes` with per-species brightness), `CreatureAnimations` (swim, walk, wing and rest formulas), `CreatureRenderers` (registration). |
| `tools/art/generate_creatures.py` | Geometry, texture/glow painting, Java output and previews for all species (`ANIMS` mirrors `CreatureAnimations`). |
| `tools/data/generate_creature_data.py` | Names, PDA entries, warning text (merged into `en_us.json`). |

**Adding a species:** a `Species` definition, an entity type field in `ModEntities` (`Creatures.register` /
`registerLand` / `registerFlying`), a model in `generate_creatures.py`, an animator and a `CreatureRenderers.register`
line, text in `generate_creature_data.py`.

### Halcyon spawning and population ✅
- Spawners are added to the Halcyon biomes by the same Fabric biome modification; caps are vanilla's per world (each
  world has its own mob-cap counts). Per player area: Viridia creature 10 (Mossbacks) + axolotls 5 (Spore Crawlers) +
  underground water creature 5 (Parasol Gliders: the first real-server run put them in the ambient cap, where 15
  gliders left no room for a single Glowmoth at night) + ambient 15 (Glowmoths); Neridia water ambient 20 (Reefdarts) + axolotls 5
  (Lantern Slugs) + water creature 5 (Deepwing) + ambient 15 (Seep Crabs); Aetheris creature 10 (Cloudbells) + ambient
  15 (Shardwings); Vulkar ambient 15 (Cinder Skinks) + axolotls 5 (Ash Delvers). Each can be overshot by one group;
  the species' own density caps (table) keep any one spot sparse.
- Per-world predicates: **Viridia** walkers stand on Viridia soil/loam; the glider needs a parasol cap within 8; moths
  need glowfronds and night. **Neridia** swimmers spawn in open-surface water in their depth band, near their reef or
  kelp; the Deepwing only in deep, open trench water; crabs on sand beside a seep, never in water. **Aetheris** fliers
  only with an island close below (floor band) or above (an underside within the ceiling band) — nothing over the open
  void (a gametest checks five heights out in the void). **Vulkar** walkers stand on solid ground with nothing fluid
  at their body (never in lava) — the skink within 6 of lava, the delver only on ash.
- Mossbacks and Cloudbells use vanilla's persistent creature category: they appear at world generation and are then
  topped up every 20 s (vanilla's cadence for that category), so herds rebuild over a few minutes after a player
  returns; like vanilla animals they do not randomly despawn while their chunk is loaded (a real-server run showed a
  herd of four gone within a minute when they did); everything else is topped up every tick and despawns like fish.
- Same save rule as Europa: nothing is written to disk unless name-tagged; nothing is simulated while unloaded.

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

### Sounds ✅ (the creature kit)
Every species is wired to the audio kit (`docs/AUDIO.md`, "Creature kit") where an event fits, keeping a vanilla
fallback in the definition (used only if the event were missing): 57 sound slots across the 17 species.

| Kit event | Used by |
|---|---|
| `creature.small_fish.bubbles` / `.chirp` | Frostglint, Reefdart (ambient bubbles; the scatter chirp when the school flees) |
| `creature.vent_grazer.click` | Ventshell (ambient), Lantern Slug (rasping, higher), Seep Crab (clicks, higher) |
| `creature.leviathan.call` | Veilwhale (ambient call and the feeding song), Deepwing (ambient, higher) |
| `creature.predator.growl` / `.hiss` | Ribbonjaw (soft ambient growl; the warning hiss while it flashes) |
| `creature.crystal_chime.chime` | Lantern Bell (pulse), Shardwing (ambient chime, alarm chime when the flock scatters) |
| `creature.herd_beast.grunt` | Mossback |
| `creature.forest_critter.chirp` | Spore Crawler (low), Parasol Glider (high) |
| `creature.glider.whistle` | Parasol Glider (taking off from its perch), Cloudbell (low airy hum) |
| `creature.lava_beast.rumble` | Ash Delver (ambient, and when it digs in or surfaces), Cinder Skink (high, soft) |
| `creature.small.hurt` / `.death` | every small species; `creature.large.hurt` / `.death`: Ribbonjaw, Veilwhale, Mossback, Deepwing (Cloudbell death) |

Left as species-specific ids with vanilla fallbacks (no kit event fits): the Ribbonjaw's bite (fox bite), the Spore
Crawler's puff (pufferfish), the Lantern Bell's ambient (glow squid) and the stranded-fish flop (cod flop). The
Glowmoth has no ambient call (moths are silent).

## Testing

### Halcyon natural spawning on a dev dedicated server ✅ (`./gradlew runCreatureCheck`)
A fresh world (`build/creaturecheck`, port 25633); a creative test player waits 60 s at each world's origin (Viridia by
day and at night); nothing is spawned by the harness. Final run, within 128 blocks: **Viridia** day — 10 Mossbacks, 7
Spore Crawlers, 6 Parasol Gliders, 0 Glowmoths; night — 11 / 6 / 6 / 15 Glowmoths; **Neridia** — 24 Reefdarts (y
46..59), 6 Lantern Slugs, 0 Deepwings (1 in two of six runs, at y 30–33), 17 Seep Crabs; **Aetheris** — 10 Cloudbells
(y 66..110), 17 Shardwings (y 65..103), all in their island band; **Vulkar** — 15 Cinder Skinks (y 54, at the lava
level, none in lava), 6 Ash Delvers; every walker on its own ground; 214 checks passed; 3.2–3.8 ms per tick. Six runs
and what each one fixed: `docs/TESTING.md`.

**Stage 7J — Shardwings leaving their band.** A later full run had one Shardwing "outside its island band" (y 92). The
check now also records every Aetheris flier at the moment it spawns (never out of band: 0 of 65, 115 and 106 in three
runs) and every tick a flier is "lost" (no ground or overhang near it), with the goal it was running: 31 of 33 such
episodes were **flock followers** flying to their formation slot beside a leader at an island's edge, over the void.
`SchoolGoal` now only flies to a slot inside the band (else the mirrored slot, else close behind the leader, else it
waits); lost flier-ticks fell from 1,293 of 161,016 (0.80 %) to 360 of 181,558 (0.20 %), episodes 33 → 16, each at
most 70 ticks before the climb guard and the band goal bring it back (the rest: overshoot at very small islands).
Partial runs: `./gradlew runCreatureCheck -PcreatureOnly=aetheris -PcreatureTicks=7200`.

### Halcyon GameTests ✅ (`HalcyonCreatureGameTests`, 8 tests; 82 in all)
- `halcyonSpeciesAreRegistered` — 12 species: ids, attributes, placement by medium, category (never misc/monster),
  creature discovery under its Halcyon world, name + four PDA lines in `en_us.json`, listed in its biomes' spawners,
  the right base class, not saved unless persistent, a home leash for walkers/fliers, hurt/death (and ambient/signal
  where set) resolving to registered kit events; the Europa species' kit wiring; a missing species event still falls
  back to vanilla. Logged: 57 sounds wired to the kit across 17 species.
- `halcyonSpawnRulesPerWorld` — built from blocks: Mossback on soil yes / stone no / mid-air no; Spore Crawler only
  near sporebells; Glider only near a cap (right under it, or 3 over the ground); Glowmoth near glowfronds, not 10
  up, only at night; Reefdart over a reef under the open surface, not without the reef, not in air; Lantern Slug only
  by lantern kelp; Deepwing never in shallow water, yes 31 deep near the floor of a 15×34×15 trench, not 10 under the
  surface, not against a wall; Seep Crab on sand only beside a seep, never under water; Shardwing over and under an
  island near a crystal, not 14 over it; Cloudbell under and over the island; **nothing at five heights out over the
  void, nothing inside the island**; Cinder Skink only near lava, never in lava or standing on it; Ash Delver on ash
  only; and no species spawns naturally outside its own world.
- `halcyonPopulationCapsHold` — 10 Shardwings block an 11th, 9 allow one; one Deepwing keeps others out 90 blocks
  away (rare, alone); 6 Mossbacks fill a herd area; every group fits its category cap.
- `scannerCataloguesALandAnimal` — the scanner aims at a Mossback on land and catalogues `creature_mossback` only.
- `hidersCurlUpAndBurrowersSink` — a survival player 4 blocks away: the Spore Crawler curled up (rest state 1, tick
  21–45) and the Ash Delver sank into its ash (rest state 2, tick 22, not pushable).
- `landAnimalWalksBackIntoItsBand` — a Seep Crab (roam 12) pushed 24.5 blocks along a sand strip walked back into its
  band.
- `aetherisFlierNeverLeavesItsIsland` — a Shardwing blown 25 blocks out from a 9×9 floating island over empty air was
  flagged lost within 11–14 ticks, never sank (lowest y = 1 block over the island top; limit 15 lower) and was back
  over its island, in band, 240–250 ticks into the test.
- `skinkClimbsStraightOutOfLava` — a Cinder Skink dropped into a 3×3 lava pool stood on basalt again after 23–71 ticks,
  unhurt.
- The AI tests keep their area ticking with their own chunk tickets and mark their animals persistent (only so that
  vanilla's despawn-far-from-the-nearest-player rule, which another test's mock player can trigger, does not remove
  them mid-test; the AI is unchanged). Without that, about one run in three lost an animal mid-test.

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
Halcyon (5E):
- Not seen in a real client: no in-game screenshots of the Halcyon animals yet (the contact sheet and preview sheets
  are the Python renderer of the same geometry and textures); the client renderer path compiled and the models load
  through the same generated `CreatureGeometry` as Europa's, but nobody has looked at them in the game.
- The real natural-spawning check (`runCreatureCheck`) used a creative test player who stands still at each world's
  origin; nobody walked among the animals, and the counts are one sample per world (see `docs/TESTING.md`).
- Walkers use vanilla path finding with the default 16-block range: a walker far outside its range only closes the
  distance in partial paths (the band goal retries every 2–3 s). Fliers steer directly (no path finding) and can bump
  into an island's edge on the way (they then pick a new spot).
- Mossbacks and Cloudbells refill slowly after a player returns (vanilla's 20 s cadence for the creature category,
  with only one random height per chunk column); the other ten species refill quickly.
- Walkers spawn on and choose destinations on their own ground, but a vanilla path may cross other blocks (a Spore
  Crawler was seen on a patch of Viridia stone, skinks on ember moss).
- The perch, hide and burrow states are synced, but the Parasol Glider's hanging position is approached by flight and
  can sit a few pixels off the cap; a perch broken by a player ends the rest within a second.
- Spore puffs and ash sprays are particles only (no effect on the player): Viridia's allergenic spores remain the
  biome's own rule.
- Category reuse for caps (axolotls / ambient / creature) is a cap-bucket choice; mob-listing tools show them under
  those vanilla categories.
- No loot from Halcyon animals (no meaningful use yet).

Europa (5C):
- Movement is direct steering, not pathfinding: animals pick reachable points by line-of-sight checks and can bump
  into terrain on the way (they then pick a new point). Big animals in tight places can scrape walls.
- The Veilwhale's hitbox (3×2) is smaller than its model (fins reach ~3.4 blocks out); terrain can clip its fins.
- No loot and no specimen tank yet (no meaningful use for a creature item in 5C).
- (5C note, resolved in 5E: the species now use the creature kit events; see Sounds.)
- Underwater screenshots use night vision + conduit power; in plain darkness only the bioluminescence and vent glow
  show (see `c_9_scene_glow_only`). The Europa sky (stars) is drawn beyond the loaded terrain under water — a
  pre-existing look of the Stage 4 sky, not changed here.
- `NOCTURNAL` is implemented (longer rests by day) but no Europa species uses it (the ocean is always dark).
- The giant's 10-minute cooldown lives in memory: a server restart forgets it (by design nothing about wildlife is
  saved). Rarity was tuned on three 30-s samples; how often players meet a Veilwhale over long dives was not measured.
- Not tested with a real player in a real client swimming among natural spawns (the screenshots stage animals; the
  natural-spawn counts come from the dev server with a joined test player).
- The preview animations in `generate_creatures.py` mirror the Java formulas except a few small terms (the Ash
  Delver's digging paddle while it sinks, the Cloudbell's squeeze, Ventshell
  leg twitch, bell squeeze).
- Ventshells use the axolotl mob category purely for its separate cap; anything that lists mobs by category shows
  them under "axolotls".
