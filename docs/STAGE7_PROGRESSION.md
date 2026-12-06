# Stage 7I — progression and usability (public, spoiler-free)

Checkpoint **7I** of Stage 7 (`STAGE7_PLAN.md`): an audit and fill-in of the player's path through the Stage 7
content. ✅ = implemented and tested, 🛠 = planned / not done. Already done by other workstreams and not redone here:
the searchable, sectioned PDA handbook and the Starhaven settings screen with Mod Menu (7B, `STAGE7_GUI.md`), the 7F
Discovery Log, the 7D equipment recipes taught when the material is picked up.

Generator: `tools/data/generate_stage7_progression_data.py` (recipe-book unlocks, advancements, tags, hint and log
text, one handbook chapter). Code: `guide/ProgressHints`, `ancient/RuinLog`, small hooks named below. Tests:
`ProgressionUsabilityGameTests` (7 GameTests), the GUI text check (`runGuiShots`). Results: `TESTING.md`, "Stage 7I".

## 1. Recipe unlocking ✅
How a player learns each kind of recipe (audited):

| kind | how it is learned | shown where |
|---|---|---|
| crafting, furnace/blast furnace/smoker/campfire, stonecutter (165 recipe files) | **new:** each recipe joins the recipe book the first time one of its ingredients is in the inventory (Starhaven ingredients when it has any — Martian glass by Mars dust, ancient bricks by ancient stone — otherwise any ingredient: the Fabricator by iron, copper, glass, redstone or a crafting table). 7D equipment keeps its own family unlocks (by the material). Crafting by hand never needed the book (vanilla `doLimitedCrafting` stays off) | vanilla recipe book |
| suit sealing (Smithing Table, special recipe) | no book in vanilla; explained by the item's tooltip and the equipment handbook chapter | — |
| Fabricator blueprints (Stage 1–7, incl. 7C, 7G machines, 7H construction blocks, 7K pads) | listed in the Fabricator with a padlock and the reason until their discovery or research is known (unchanged since Stage 1) | Fabricator, PDA Blueprints tab |
| Galley dishes (7F) | none needed: every dish is listed, a tick when you carry everything | Galley screen |
| alien potions (7F) | vanilla brewing; a hint card the first time an alien ingredient is carried | — |
| research, surveys, science projects | unchanged (Research Station, observatory, project console) | PDA |

Before 7I, 130 of the 166 recipe files (everything but the 35 equipment recipes and the special suit sealing) were
never added to any player's recipe book — craftable, but invisible unless known from outside the game. The
generator writes one vanilla-style unlock (`advancement/recipes/unlock/<recipe>.json`, under `minecraft:recipes/root`,
no display) per recipe nothing else teaches; it rewrites that folder on every run, so a new recipe gets its unlock by
rerunning it, and the GameTest fails until it does.

GameTests: `everyRecipeHasAnUnlockPath` (every Starhaven recipe with a book is rewarded by an advancement whose every
requirement group has a reachable, relevant criterion: an inventory criterion must match one of the recipe's own
ingredients), `pickingUpAnIngredientTeachesTheRecipe` (a real player: Mars dust → the Martian glass recipe, an iron
ingot → the Fabricator), `fabricatorBlueprintsCanBeLearned` (every padlock is a discovery, research, survey, project
or observation the game can give). Obtainability of every item from a survival start was already covered by
`ProgressionGameTests.everySurvivalItemIsObtainable` (6J/7D).

## 2. Advancements ✅
Audit of the tree (the 98 advancements with a display before 7I). Every Stage 7 system now has at least one
gentle advancement; none is required and none forces a planet order (parents only arrange the tab).

| system | before 7I | added in 7I (parent) |
|---|---|---|
| 7C planetary purposes | What the Orbit Brings, orbital survey | **Reading the Land** — catalogue five landforms with the Scanner (Moon) |
| 7D equipment | — | **Made Out There** — craft a tool or armour piece from a planetary material (Moon); names no family |
| 7E ancient exploration | discover, puzzle, reliquary, guardian (hidden) | **Below the Dust** — enter a vault; **Adrift Since Before** — set foot on an orbital fragment; **The Same Hands Everywhere** — ruins on five worlds or orbits (all under the discover advancement) |
| 7F wildlife, farming, cooking | — | **A Garden from Elsewhere** — plant an alien plant, seed or sapling on Earth; **Home Cooking** — a Galley dish (both under the interstellar route); **Strange Brew** — an alien potion (under Home Cooking) |
| 7G automation | Let the Machines Work | — |
| 7H habitats | Four Walls and Air, two weather events | **A Room with a Purpose** — a sealed base room with a purpose (under the first sealed habitat) |
| 7K spacecraft movement | pad established, pad trip, orbital repositioning | — |
| 7I | — | **Field Notes** — 25 entries in the Discovery Log (under the PDA root) |

Five of the new ones are data-only vanilla triggers (`location` with a structure tag, `placed_block` with a tool tag
and the Overworld, `inventory_changed`, `brewed_potion`); four are granted by code (`Discoveries.discover`,
`RuinLog.entered`, `HabitatPanels.build`, `ProgressHints.log`) through the existing `Milestones.award`.

GameTest `advancementTreeIsSound`: every advancement file is loaded and placed in the tree (a missing parent drops it),
no parent cycle, everything with a display descends from `starhaven:root` (one tab) and every recipe unlock from
`minecraft:recipes/root`; every `minecraft:impossible` criterion belongs to an id the common source names (literally,
or as a prefix + a named suffix such as `"obsidian_" + id`); every tag a criterion reads exists and is not empty; the
table above is present. `progressionTagsMatchTheGame`: the 7I tags equal the game's own lists (alien plants = the
Discovery Log's plants, the equipment advancement counts every family item, every ruin structure has a tier and a
world and the vault/orbital tags hold exactly those).

## 3. Discovery tracking ✅
The Discovery Log (PDA → Log) gains a sixth page, **Ruins**: the six public tiers (small surface ruins, buried
complexes, sunken temples, vaults, great sites, orbital fragments), each listed once you have walked into one, with
the worlds you found them on ("Found on: Moon, Mars"). The completionist view ("Show missing") lists the missing tiers
as "???" with a general note that ruins are found by looking — **no world, no count per world, no direction**. The
other pages already covered worlds visited, geology (rocks and the 22 landforms), plants, lifeforms and research.

Record: the first time a player stands inside a piece of a ruin structure (the 7E hint check, every 2 s), the
structure's id path (`ruin_<tier>_<world>`) is added to the player's existing discovery list (`RuinLog.entered`). Same
mechanism as 7F's `seen_`/`found_` records: a new id in an existing list, the meaning of saved data unchanged, so no
`StarhavenDataVersion` bump (DECISIONS 95). Players who explored ruins before 7I start the page empty and fill it on
their next visit (there is no record to convert).

GameTest `ruinsAreLoggedWithoutLocations` (recorded once; other structures ignored; the entry names its world; missing
tiers carry no world, icon or planet name; progress counts; five worlds grant the advancement). GUI: the page is in the
`runGuiShots` text check (`discovery_log_ruins`, `discovery_log_ruins_all`, all sizes, scales, pseudo-locale and
accessibility modes; review shots in `docs/screenshots/stage7_progression/`).

## 4. Onboarding hints ✅
Hint cards (once per player, kept in the PDA's Hints tab) added for the Stage 7 systems that had none:

| hint | shown when |
|---|---|
| `landforms` (7C) | the first landform is catalogued |
| `planetary_equipment` (7D) | a family material is in the inventory (names no item) |
| `wild_potions` (7F) | an alien brewing ingredient is in the inventory |
| `automation` (7G) | an automation machine's screen is opened for the first time |
| `excavator`, `auto_fabricator` (7G) | that machine's screen is opened for the first time |

Already present: 7E (ruin, ward, guardian), 7F (galley, temperaments, alien farming, discovery log), 7H (Atmosphere
Controller, room purposes, flare, meteor shower), 7K (countdown, pad trips, repositioning, derelict sighted). Inventory
checks run every 5 s per player and stop once both hints are seen. GameTest `progressHintsAndAdvancementsFire` runs
each hint and the code-granted advancements on a real (mock-connection) player, and plants a sapling for real.

A handbook chapter **Recipes and progress** (Basics) explains the recipe book, Fabricator padlocks, the Galley,
advancements and the Discovery Log.

## Not done / limits
- 🛠 "A Room with a Purpose" is granted when a sealed base room with a purpose is read on its controller or a Science
  Desk; it is not covered by a GameTest of its own (the 7H GameTests build rooms; this hook is one line in
  `HabitatPanels.build`).
- The literal check of code-granted advancements is a source scan, not a proof that the code path runs.
- Vanilla shows a "new recipes" toast when an unlock fires; a player picking up an alien flower sees one, as in vanilla.
