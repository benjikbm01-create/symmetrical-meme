# Stage 7F — wildlife, farming and cooking

Workstream **7F** (Stage 7 §53–59, §82). ✅ = implemented and tested; 🛠 = planned / not done. Code: package
`com.starhaven.wildlife` (plus the goals in `creature.CreatureGoals`), client `client.wildlife`. Text and data:
`tools/data/generate_stage7_wildlife_data.py` (run after the older generators: it brings the creature PDA texts up to
date); art: `tools/art/generate_textures_stage7_wildlife.py` (items, saplings, Galley, effect icons; sheet
`docs/art/contact_sheet_stage7_wildlife.png`) and `tools/art/generate_creatures_stage7.py` (the two new hunters;
`docs/art/contact_sheet_creatures_stage7.png`, `creature_preview_scorchback.png`, `creature_preview_riftcrawler.png`).
Exclusions kept: no taming, companions or riding, no ecosystem or population simulation (the existing per-species
density caps stay the only population rule), no nutrition or thirst system, vanilla food stays useful, nothing of 7E
(ruins, guardians, bosses) is touched or listed.

## 1. Wildlife audit and temperaments ✅
Audit of all 40 existing species (read from the code: `Species` definitions in `CreatureSpecies`, `HalcyonSpecies`,
`ElysianCreatures`, `ObsidianSpecies`, `NyxSpecies`; goals in `CreatureGoals`; spawning in `CreatureSpawning`): every
species had a model with generated animations, a habitat band, bounded spawn rules and caps, a scan entry and sounds;
**none dropped anything** and only three could hurt anyone (Ribbonjaw, Thornmaw, Gloomstalker — all "warn, then one
nip"). Stage 7F adds a `Species.Temperament` to every species and one shared fight goal:

| temperament | what it does (`CreatureGoals.FightGoal`, `TerritoryGoal`) |
|---|---|
| passive (27) | never fights; flees what hurts it (unchanged behaviour) |
| neutral (9) | leaves you alone until hurt; then it — and up to 8 of its kind within 12 blocks — goes for the attacker (group defence), at most 3 blows each, gives up after 12 s, 20 blocks or leaving its home range; below 30 % health it breaks off and flees |
| territorial (3) | the existing warning (display, sound, action-bar message) and one strike for someone who stays; hurt, it fights back like a neutral animal |
| hostile (3) | goes for a survival player it **sees** within its aggro range (on foot), chases ≤ 15 s and never beyond home range + 10, at most 6 blows; light-shy hunters never approach anyone carrying a light; spawns in the **monster** category (none on Peaceful; hostile wildlife also leaves on Peaceful) |

Bounded AI: the fight goal checks every 5 ticks with one bounded entity box (aggro ≤ 12 blocks, group alert ≤ 12 blocks,
≤ 8 neighbours), steers with the species' own movement (walkers path, swimmers and fliers steer directly) and never
searches the world. Nothing fights on Peaceful. Creative and spectator players are never targeted. **Hushed Step**
(potion) players are not noticed (no fleeing, no warning; hunters notice them only within 3 blocks) unless they hurt one.

Per species (temperament · drops; 42 species after 7F):

| species | world | temperament (7F) | drops |
|---|---|---|---|
| frostglint | Europa | passive | Raw Alien Fillet 0–1, Shimmer Scale (15 %) |
| ventshell | Europa | neutral (pinch 1 ♥) | Raw Shellmeat 1–2 |
| lantern_bell | Europa | passive | Buoyant Gel 0–1, Glow Ink Sacs 0–1 |
| ribbonjaw | Europa | territorial (unchanged) | Raw Alien Fillet 1–2, Predator Fang 1–1 |
| veilwhale | Europa | passive | — (rare giant) |
| mossback | Viridia | neutral, herd defends (1.5 ♥) | Raw Grazer Meat 1–3, Leather 0–2 |
| spore_crawler | Viridia | passive | — |
| parasol_glider | Viridia | passive | — |
| glowmoth | Viridia | passive | Glowstone Dust 0–1 |
| reefdart | Neridia | passive | Raw Alien Fillet 0–1, Shimmer Scale (20 %) |
| lantern_slug | Neridia | passive | Glow Ink Sacs 0–1 |
| deepwing | Neridia | passive | — (rare giant) |
| seep_crab | Neridia | neutral (½ ♥) | Raw Shellmeat 1–1 |
| cloudbell | Aetheris | passive | Buoyant Gel 1–2 |
| shardwing | Aetheris | passive | — |
| cinder_skink | Vulkar | passive | Ember Gland (35 %) |
| ash_delver | Vulkar | passive | Delver Claw 1–1 |
| ore_grazer | Ferrus | neutral, herd (2 ♥) | Raw Grazer Meat 1–2, Iron Nuggets 1–3 |
| ferrowing | Ferrus | passive | Iron Nuggets 0–2 |
| storm_skimmer | Tempest | passive | — |
| coil_snail | Tempest | passive | Raw Shellmeat 1–1 |
| slag_beetle | Infernum | **territorial** (was skittish; 1 ♥, burns 2 s) | Ember Gland (50 %) |
| ember_ray | Infernum | neutral (1 ♥, burns 3 s) | Ember Gland 1–1 |
| windray | Zephyria | passive | — |
| puffkin | Zephyria | passive | Buoyant Gel 0–1 |
| plumehorn | Zephyria | neutral, herd (1 ♥) | Raw Grazer Meat 1–2, Feathers 0–2 |
| shimmerhorn | Aurora | neutral, herd (1.5 ♥) | Raw Grazer Meat 1–3, Leather 0–2 |
| glimmerkit | Aurora | passive | — |
| nightwisp | Aurora | passive | Glowstone Dust 0–1 |
| thornmaw | Aurora | territorial (unchanged) | Predator Fang 1–2 |
| pearlback | Pelagia | passive | Raw Shellmeat 1–2 |
| sunskipper | Pelagia | passive | Raw Alien Fillet 0–1, Shimmer Scale (25 %) |
| shore_strider | Pelagia | passive | Feathers 0–2 |
| lumenfly | Noctis | passive | Glowstone Dust 0–1 |
| duskhorn | Noctis | neutral, herd (1 ♥) | Raw Grazer Meat 1–2, Leather 0–1 |
| gloomstalker | Noctis | **hostile** (was territorial; 1.5 ♥, aggro 10, light keeps it off) | Predator Fang 1–1 |
| nocturne | Noctis | passive | — (rare giant) |
| rimeback | Glacius | neutral, herd (1.5 ♥) | Raw Grazer Meat 1–3, White Wool 0–2 |
| icewisp | Glacius | passive | — |
| voidskate | Umbra | passive | — |
| scorchback | Infernum | **hostile**, new (2 ♥, burns 2 s, aggro 12) | Predator Fang 1–1, Ember Gland (50 %) |
| riftcrawler | Umbra | **hostile**, new (1.5 ♥, aggro 10) | Predator Fang 1–1 |

New species (models from `generate_creatures_stage7.py`, animators `client.wildlife.WildlifeCreatures`):
- **Scorchback** (Infernum fissure fields and ash basins; on basalt/pyroclast near magma fissures; monster category,
  weight 5, groups 1–2, ≤ 2 within 80 blocks): a lean six-legged hunter in basalt plates split by glowing slag seams;
  hunting raises its spine crest, drops its jaw on a glowing maw and brightens the seams.
- **Riftcrawler** (Umbra rift valleys and shadow plains, on Umbra stone/regolith; weight 5, alone, ≤ 1 within 80): a
  spindly long-legged ambusher; to strike it raises its raptorial forelimbs and opens the pale blades.
- **Gloomstalker** (Noctis) became the dark's hunter: it no longer waits for you to linger — it comes for anyone on
  foot it sees within 10 blocks **without a light**; a lamp in hand or a helmet lamp keeps it away entirely and ends a
  chase. Monster category, ≤ 1 within 80.
- Animation work: the Slag Beetle (now territorial) rears its head and works its mandibles while it warns, and its seam
  strobes; the hunters' fight pose and glow follow the synced display value; neutral grazers drop their heads (the
  existing grazing pose) while they charge.

## 2. Drops ✅
Every entity has a loot table `data/starhaven/loot_table/entities/<id>.json`, generated from the same table as
`wildlife.CreatureDrops` (the GameTest rolls each 200 times and compares). Meat cooks when the animal dies burning;
Looting adds one per level (chance drops get +10 % +5 %/level). **The rare giants (Veilwhale, Deepwing, Nocturne) drop
nothing**, and every brewing ingredient comes from a common species (or a plant). Vanilla-material drops (leather,
feathers, wool, iron nuggets, glowstone dust, glow ink sacs) keep vanilla crafting relevant off Earth.

New items: `raw_grazer_meat`, `grazer_steak`, `raw_alien_fillet`, `seared_fillet`, `raw_shellmeat`,
`steamed_shellmeat`, `buoyant_gel` (2 → slime ball), `ember_gland`, `shimmer_scale`, `delver_claw`,
`predator_fang` (1 → 3 bone meal). Meat and fillets are in `minecraft:meat` / `minecraft:fishes`.

## 3. Alien plants and trees at home ✅
- **Every alien ground plant, flower, fern, moss, hanging pod and reef plant** (47, `AlienFlora.plants()`) grows on
  ordinary dirt/grass (they already accepted `#minecraft:dirt`; the GameTest checks all of them) and **bone meal
  spreads it** to a free spot within 2 blocks (up to two copies; hanging pods grow one block longer, up to 4; reef plants
  spread into free water). Each keeps its character through a *liking*: **sun** (open sky above), **shade** (overall
  light ≤ 9: night, indoors, a cave — Noctis plants, sporebells, glowfronds…), **warm** (lava, magma, fire or a lit
  campfire within 4: Vulkar and Infernum plants, thermal moss), **cold** (snow/ice within 3 or a snowy biome: frostbloom,
  rime lichen), **wet** (water within 3: shore plants), underwater, hanging, any. The plant's tooltip says how it grows
  at home; bone meal that cannot work says why on the action bar (and is not used up). No machine, no special soil.
- **Crops**: unchanged vanilla farming (farmland, water, light, bone meal); the GameTest grows sunpods, threadleaf and
  vitalis on Overworld farmland by random ticks and by bone meal. Gossamer still wants daylight from the sky and
  sweetglow shade (their identity).
- **Saplings** (new blocks, `AlienSapling`; dropped by the tree's leaves with vanilla sapling odds — 5 %, more with
  Fortune; caps 10 %): `parasol_sprout` (Viridia parasol tree), `cloudwood_sapling` (Zephyria plume tree, wants open
  sky), `glowwood_sapling` (a small glowwood with a duskbloom crown; **four in a 2×2 square grow a giant glowwood**),
  `spiralpalm_sprout` (Pelagia, open sky), `gloomwood_sapling` (Noctis, shade-lover), `lumicap_spore` (giant lumicap,
  in the dark). They grow like vanilla saplings (two stages, 1/7 per random tick, light ≥ 9 or ≤ 9 for shade-lovers;
  bone meal 45 %) using the same tree code as world generation, only where the space is free (the trunk never replaces
  anything solid). Alien woods are now renewable (7C's finding for Aurora etc.).
- **Airless worlds**: every growth path (crops through the existing `CropBlockMixin`, spreading, saplings) needs
  breathable air (`HydroponicTrayBlock.canGrow`): verified for real on the Moon in `runCreatureCheck` (a crop on lit,
  watered farmland stays at age 0 after 600 random ticks; saplings and plants answer "no air").
- Alien plants compost (65 %; saplings 30 %).

## 4. Food ✅
Values sit beside vanilla's (raw meat 3/0.3, steak 8/0.8, cod 5/0.6, rabbit stew 10/0.6, golden carrot 6/1.2):

| food | nutrition / saturation mod. | notes |
|---|---|---|
| Raw Grazer Meat / Grazer Steak | 3 / 0.3 · 8 / 0.8 | like beef |
| Raw Alien Fillet / Seared Fillet | 2 / 0.1 · 5 / 0.6 | like cod |
| Raw Shellmeat / Steamed Shellmeat | 2 / 0.2 · 6 / 0.6 | |
| Grazer Stew (bowl) | 10 / 0.8 | |
| Reef Chowder (bowl) | 9 / 0.8 | |
| Frontier Chili (bowl) | 8 / 0.7 | Fire Resistance 60 s |
| Vitalis Broth (bowl) | 7 / 0.7 | Regeneration I 10 s |
| Sweetglow Tart (×2) | 7 / 0.6 | Night Vision 2 min |
| Stuffed Sunpod | 9 / 0.8 | |
| Trail Ration (×3) | 6 / 0.8, fast, stacks 64 | expedition food |
| Diver's Jerky (×2) | 4 / 0.6, fast, stacks 64 | Dolphin's Grace 30 s |

Cooking the raw catch: furnace, smoker, campfire (vanilla recipes) or the Galley. 14 foods in all.

## 5. The Galley ✅
`starhaven:galley` (crafted: 5 iron ingots, a furnace, 3 copper ingots). Four ingredient slots (any order), a bowl
slot, the dish; when the ingredients make a recipe and the dish slot has room it cooks (3–5 s), no fuel or power; it
pauses when unloaded and keeps one copy of its contents (versioned like every store). 11 recipes in
`GalleyRecipes` (code, so the GameTests, the progression audit and the screen read the same list): the three searing
recipes and the eight meals above. Screen (Stage 7 framework, `GalleyScreen`): ingredients 2×2 + bowl → cooking bar →
dish, the status in a sentence, the inventory; the recipe list with a tick when you carry everything, and the chosen
recipe's ingredients in words. **Odyssey**: the fit-out of a *new* Odyssey puts a Galley where the interior design has
the galley counter's smoker (`OdysseyFitout.GALLEY`, deck 1, port forward); existing Odysseys are not rebuilt (their
fit-out ran once) — a crafted Galley can be placed there.

## 6. Potions ✅ (vanilla Brewing Stand)
Awkward Potion + ingredient; redstone lengthens; gunpowder (from sulfur, 7C) splashes; dragon's breath lingers.

| potion | ingredient (source) | effect | base / long |
|---|---|---|---|
| Skystride | Buoyant Gel (Cloudbells, Puffkins, Lantern Bells) | Jump Boost I + Slow Falling | 1:30 / 4:00 |
| Tidecurrent | Shimmer Scale (Sunskippers, Reefdarts, Frostglints) | Dolphin's Grace | 1:30 / 4:00 |
| Delving | Delver Claw (Ash Delvers) | Haste I (glowstone: Haste II 1:30) | 3:00 / 8:00 |
| Quillguard | Predator Fang (Thornmaws, Ribbonjaws, the hunters) | melee attackers are pricked (2 damage) | 1:30 / 4:00 |
| ~~Radiation Ward~~ (retired, DECISIONS 111) | — (was Vitalis Root) | none: ids kept, carried potions turn back into Awkward Potion + Vitalis Root | — |
| Hushed Step | Shadebloom (Noctis flower) | wildlife does not notice you | 2:00 / 5:00 |
| Fire Resistance (vanilla) | Ember Gland | an alien route to the vanilla potion | 3:00 / 8:00 |

Three new effects (`radiation_ward`, `hushed`, `quillguard`); 13 potion ids, 14 brewing steps. **No oxygen,
water-breathing or suit-module potion**: (Radiation Ward only slowed the dose, and was retired with radiation; shielding and lined habitats did the real
work); Fire Resistance never touches the suit's heater oxygen use.

## 7. Discovery Log ✅
PDA → **Log…** (`DiscoveryLogScreen`, Stage 7 framework; Esc returns to the PDA). Five categories with "found / total":
**Lifeforms** (seen = an animal within 12 blocks in view, recorded quietly as `seen_<species>`; catalogued = scanned,
with its temperament and drops), **Plants** (an alien plant, seed or sapling carried, `found_<item>`, or scanned; with
how it grows at home), **Geology** (the scanner's mineral/rock entries and the **22 Stage 7C landforms**, which the
scanner now recognises where they stand: caverns, spires, arches, fissures, outcrops — `wildlife.Landforms`),
**Worlds** (visited), **Science** (research). "Show missing" is the completionist view: a "???" line per thing not found
yet, with its world. Places not yet learned of (deep space before its survey) are never listed; 7E content (ruins,
guardians, bosses, secrets) is not in the log at all. *(Stage 7I added a sixth page, Ruins: the tiers
walked into and the worlds they were found on, never where — `STAGE7_PROGRESSION.md`, DECISIONS 95.)*

## Testing
Numbers of each run: `docs/TESTING.md` (Stage 7F). In short: `WildlifeGameTests` (15) on the dev server — temperament
mix, a neutral herd defending itself, a territorial warning before the strike, a hunter attacking on sight and kept
off by a light, Hushed Step, Quillguard on a real attacker, every species' loot table against its declared drops,
plants spreading to their liking, alien crops ripening on Overworld farmland, every sapling growing its tree, every
Galley recipe cooked in a real Galley block entity, every brewing step, the discovery log, the Odyssey anchor; the
progression audit (0 unobtainable); `runCreatureCheck` on a fresh world for all 16 world legs with temperament counts
and the Moon/Overworld farming beds; real-client screenshots (`runWildlifeShots`) in
`docs/screenshots/stage7_wildlife/`; the GUI text audit (`runGuiShots -PguiOnly=wildlife`) for the Galley and the log.

## Honest limitations
- Landform recognition is a shape test around the aimed block; a natural cave or cliff of the same rock on the same
  world can pass it too.
- The Odyssey galley is placed only by the fit-out of new Odysseys; existing ones keep their smoker.
- Neutral group defence counts only the same species; mixed herds do not defend each other.
- Hostile hunters use the same steering as other wildlife (walkers: vanilla paths of ≤ 16 blocks); they can be outrun
  and do not climb pillars.
- Population is still only the per-species density caps and vanilla's category caps (by design: no ecosystem).
