# Stage 7G — industry and automation

Workstream **7G** (Stage 7 §60–67). ✅ = implemented and tested, 🛠 = planned / not done. Ids are a contract (never
renamed). Code: `com.starhaven.automation` (server), `com.starhaven.client.automation` (screens, area outline).
Generators: `tools/data/generate_stage7_automation_data.py` (text, loot, tags, advancement, handbook chapter
"Automation"), `tools/art/generate_automation_models.py` (shaped models in the 7B pilot style, collision boxes,
`docs/art/contact_sheet_automation.png`). Tests: `AutomationGameTests` (15), `runAutomationCheck` (dedicated server),
`runAutomationShots` (real client, screenshots + text check). Results: `docs/TESTING.md`, "Stage 7G".

## The idea
Starhaven's machinery is useful in the Overworld too — **moderate local automation that takes repetitive work off
the player's hands after legitimate progression** (titanium means a trip to the Moon; the Excavator needs Lunar
Geology, the Auto-Fabricator Orbital Construction), never unlimited resources and never an industrial mod:
seven machines, no tiers, no cables beyond the existing power cable, no intermediate components of their own.

Rules every machine follows (✅ all, each covered by a GameTest or the server check):
- **Power**: draws from the grid it touches (machines conduct like every Starhaven machine); every E it uses comes out
  of a generator or battery (GameTests compare the battery drain with the machine's own count).
- **Loaded only**: block entities that tick only while their chunk ticks. Nothing is timestamped, so nothing is
  caught up after a reload (dedicated-server check: 2 minutes unloaded → every counter exactly where it stopped).
- **One authoritative inventory**, saved with the block (versioned `StarhavenDataVersion`); breaking a machine drops
  its contents once; nothing is held "in process" (the Auto-Fabricator takes its ingredients at the end of a run in
  one transaction; the furnace's half-smelted item is still the input).
- **Neighbours only**: items move between blocks that touch (Fabric Transfer API, each inventory's own sides), or
  within the machine's visible work area. No remote access, no cross-dimension links, no chunk loading.
- **Server-authoritative**: every button is a menu button the machine checks again (the Auto-Fabricator's blueprint
  against the clicking player's unlocks).
- **Explains itself**: tooltip, a status chip (icon + word) and sentence on its Stage 7 screen and on right-click,
  a handbook chapter, an advancement ("Let the Machines Work").

## The machines

| id | what it does | power | cost (Fabricator, ELECTRONICS) | unlock |
|---|---|---|---|---|
| `crop_harvester` ✅ | watches a **9 × 9 field behind it** (the way you faced when placing it; crops at its height ±1); picks what is ripe and replants from the harvest's own seed; 18 slots, pushes into any inventory touching another side | 2 E/t + 60 E per plant | 4 titanium, 2 circuit boards, iron hoe, shears, hopper | `ilmenite` (Moon) |
| `excavator` ✅ | digs a **square pit (3/5/7/9) behind it**, layer by layer to the bottom of the world; outline drawn in the world; starts only on **Start** | 40 E/t; 4 + 4 × hardness ticks per block (stone 10 ticks = 400 E) | 8 titanium, 4 circuit boards, diamond pickaxe, 4 structural panels, hopper | Lunar Geology |
| `transfer_node` ✅ | takes from the inventory behind it, pushes into the one in front (any of 6 directions), 4 items / 8 ticks (≤ 10/s), 9-item filter (allow/block) | 8 E per batch that moved | (×2) titanium, hopper, circuit board, 2 iron | `ilmenite` |
| `sorting_hub` ✅ | 9-slot buffer; each face **Off / Filter (4 kinds) / The rest**; up to 16 items / 4 ticks into the inventories touching it | 4 E per batch | 4 titanium, 2 hoppers, comparator, 2 circuit boards | `ilmenite` |
| `storage_vault` ✅ | 108 slots, search box, **Sort** (merge + order by kind), automation filter, comparator signal | Sort: 200 E; storing/taking never needs power | 4 titanium, 4 structural panels, 4 chests, circuit board | `ilmenite` |
| `induction_furnace` ✅ | every furnace (smelting) recipe, half the recipe's time (ore: 100 ticks); top/sides in, bottom out; experience kept for whoever takes the result (dropped when broken) | 30 E/t (3,000 E per ore) | 4 titanium, 2 circuit boards, furnace, 6 copper | `ilmenite` |
| `auto_fabricator` ✅ | repeats one Fabricator blueprint **the choosing player has unlocked**, from its 18 input slots and inventories on its top/back/sides; 9 output slots (bottom); oxygen tanks come out empty | 40 E/t, 160 ticks per run (6,400 E) | 6 titanium, 6 circuit boards, 2 structural panels, crafter, hopper | Orbital Construction |

### Crop Harvester — generic crops ✅
`Harvesting.plan` picks, without naming any mod's crop: every `CropBlock` at `isMaxAge` (vanilla, Starhaven's Halcyon/
Elysian/Nyx crops, Stage 7F's and other mods' crops that extend `CropBlock`); any block in `#minecraft:crops` or
`#starhaven:harvestable_aged` with an integer `age` property at its highest value (nether wart, cocoa, modded crops
that are not CropBlocks — 7F can add theirs to the tag); sweet berry bushes at age 3 (back to 1, 2–3 berries as by
hand); glow-berry cave vines; melons/pumpkins (`#starhaven:harvestable_fruit`) **only with an attached stem pointing at
them** (a placed melon is left alone); sugar cane/cactus/bamboo (`#starhaven:harvestable_column`) above the bottom
block. Never stems, double-block plants (pitcher crop), block entities or unripe crops. Drops are the block's own loot
with no tool; one seed of the drops goes back into the ground (no seed in the drops → nothing replanted). It never
makes anything grow (no bone meal, no growth boost): crops ripen at their own pace while loaded. Hydroponic Trays work.
"Optional produce processing" was not added (the Induction Furnace cooks food; 7F owns cooking).

### Excavator — never a player build ✅ (`ExcavationRules`)
A block is dug only if **all** hold:
1. it is natural ground: `#starhaven:excavatable` (vanilla base stones, dirt, sand, gravel, clay, calcite, dripstone,
   tuff/deepslate, nether stones, end stone, snow block, every vanilla ore tag and `#c:ores`, and the 125 Starhaven
   world blocks the world generators place as ground — rock, regolith, soil, sand, ice, ores; never hulls, panels,
   liquids or plants) or ground cover it clears on the way (`#starhaven:excavator_clears`: grass, ferns, flowers,
   snow layers, moss carpet; their drops are kept). **Never** cobblestone, bricks, planks, glass, terracotta,
   sandstone, concrete, machines…;
2. **nobody placed it**: every block placed from an item is recorded in its chunk (`PlacedBlocks`, a versioned chunk
   attachment; the `BlockItem.place` mixin records, breaking by hand forgets) — and **no neighbour was placed or has a
   block entity**, so nothing attached to a build falls off and chests, furnaces and machines keep a wall round them;
3. it has no block entity, can be broken at all (bedrock, barriers, end portal frames stay) and is inside the world
   border;
4. **no fluid touches it** (water and lava stay where they are; the ground round them stays as a wall — the pit never
   floods or drains a lake);
5. no registered protection covers it: `ExcavationRules.protect((level, pos) -> …)` — the hook for Stage 7E's ancient
   ruins and arenas (7E was not merged when this was written: **7E must register its protected areas here**; the
   GameTest proves the hook with a stand-in area).
Drops are a diamond pickaxe's (no Fortune, no Silk Touch, no experience). The ground is **finite**: a pit is dug once;
restarting looks at what was left and digs nothing new (GameTest). If an area chunk is not loaded it waits rather than
skipping. Its 27 slots fill, then it pushes into an inventory on its top or sides (a Storage Vault on top works).
Known limit: blocks placed before Stage 7G were never recorded; natural-looking blocks among them (plain stone, dirt)
are protected only by rule 2's neighbour test and by the natural-ground tag (no cobblestone/bricks/planks). Blocks
moved by pistons or falling sand/gravel are not tracked to their new place.

### Items between machines ✅
Everything goes through the Fabric Transfer API (`ItemPorts`): chests (double chests too), barrels, hoppers, furnaces,
every Starhaven machine and other mods' storage, each through its own sides — a vanilla furnace gives only its result
from below and never its fuel; the Induction Furnace takes input from the top and sides and gives the result from
below; the Auto-Fabricator takes only its blueprint's ingredients and gives only results from below; the Sorting Hub
and the nodes are never emptied by automation. Each move is one transaction: an item is in one place or the other.
Filters hold **ghost items** (clicking a filter slot with an item lists its kind; nothing is taken or given).

### Screens (Stage 7 framework) ✅
All seven screens are `UiMenuScreen`s built with `client/ui` (title strip with status chip, process picture, gauges,
status sentence, inventory), branch on the space they get (compact layouts below 300 GUI px), and pass the text check
(`TextAudit`: overflow, clipping, overlap, contrast, size, narration) at 854×480 … 2560×1440, GUI 1–4, English and
the +40 % pseudo-locale, plus a slot-layout check added for 7G (every shown slot inside the window, on no other slot
and under no text) — `runAutomationShots`, 208 combinations, 0 violations (TESTING.md). The first runs found and fixed
an inventory below the window (Sorting Hub, Transfer Node at 427 × 240), the vault grid drawn over its filter, the
harvester's output grid over the power bar and two texts outside their dark frames. New framework-style widgets in this package:
`SearchField` (a one-line search box whose text goes through the framework's fitted text) and `ScrollSlots` (a slot
grid that shows only the matching slots and scrolls by whole rows; hidden slots are moved out of reach every frame).

### Models ✅
Shaped models built with the pilot's kit (`machinekit.py`, `generate_machine_models.build`), each with one hero part:
the harvester's sensor mast and reel, the excavator's drill tower, the node's nozzle, the hub's six ports, the vault's
drawers, the furnace's copper coils glowing through its window, the fabricator's glass enclosure with print bed and
arm. Emissive lamps/screens only while working (`lit`, set by the server from the real state). Collision boxes are
generated (`AutomationShapeData`); the Transfer Node turns its own for six facings.

## Fluids (§6) — not extended
Water, fuel and oxygen already move locally (water extractors feed processors, fuel tanks/pads, oxygen pipes and
networks). No new fluid block was added: nothing in the farm/quarry/sorting/smelting loops needs one. 🛠 if a later
workstream needs fluid automation it should extend the existing networks, not add a pipe family.

## Balance (§7) — DECISIONS 81, 82; BALANCE.md §9
- ✅ **Fusion pellets** cost a Cryo Condenser step and make one pellet per run (all four pellet blueprints): before,
  3 ice + 1 raw ilmenite (or helium-3) → **2** pellets (8,000,000 E, 2 raw items per pellet); after, 3 ice + 1 raw
  ilmenite (or helium-3) + **1 Superconductor** → **1** pellet (≈ 4⅔ raw items incl. ⅔ iridium ingot, plus a Cryo
  Condenser on a cold world and ~96,000 E of Arc Furnace/Condenser work). Pellet energy (4,000,000 / 10,000,000 E),
  the reactor and every test that pins them are unchanged.
- ✅ **Interstellar fuel cheaper than inner-system fuel**: kept on purpose (decision 82).

## Exploit tests (§67) — `AutomationGameTests` ✅
| test | what it proves |
|---|---|
| `harvesterPicksWhatIsRipeAndReplants` | ripe wheat/carrots picked and replanted (seed taken from the drops), young wheat, a stemless melon and the cane's bottom block left; exact counts (3 wheat, 2 cane, 2–3 berries, 7 plants); nothing spilled |
| `harvesterWithoutPowerOrRoomPicksNothing` | no power → nothing; full → the ripe crop waits, nothing dropped |
| `excavatorDigsOnlyNaturalGroundAndUsesRealPower` | waits for Start; a placed block and its six neighbours, a chest (+contents) and the ground touching it, water and the ground touching it, bedrock, stone bricks and a protected block all stay; one cobblestone per stone dug; battery drain = the excavator's energy count; a restart digs nothing more (finite) |
| `nodeMovesOnlyWhatItsFilterAllows` | 40 iron moved, gold stays; ghost slot holds 1; 10 batches × 8 E exactly |
| `nodesRespectEveryInventorysSides` | a vanilla furnace gives only its result (fuel and input stay); nothing out of the Induction Furnace's side, only its result from below |
| `nodesFeedingEachOtherAndAHopperConserveEveryItem` | a ring of four nodes (endless loop) plus a hopper race: 150 redstone counted 20 times, never more or less |
| `hubSortsByFilterAndHoldsWhatHasNoRoom` | filter faces, "the rest", an item with a full filter face waits (never spills), a hopper under the hub pulls nothing |
| `vaultSortsWithPowerOnlyAndKeepsEveryItem` | no grid → no sort; sort merges and orders, counts kept, a renamed stack stays apart; automation filter refuses dirt, takes iron |
| `twoPlayersTakingTheSameStackGetItOnce` | two players' menus on one vault: 64 diamonds end up 64; ghost slots never give or take |
| `inductionFurnaceSmeltsWithMeasuredPower` | no power → no progress; 4 ingots for exactly 4 × 100 × 30 E; 2.8 XP kept |
| `breakingMachinesMidWorkDropsEverythingOnce` | furnace and fabricator broken mid-run: inputs back once, no half-made results |
| `autoFabricatorMakesOnlyUnlockedBlueprintsAllOrNothing` | locked blueprint refused, unlocked accepted; two tanks (empty) from a chest behind, exactly two runs' parts taken; third run "missing" (nothing taken); sided slots |
| `machinesKeepTheirStateAndNeverCatchUp` | furnace and excavator saved, removed for 120 ticks, loaded: exactly as saved, and the next 10 ticks advance them by at most 10 ticks of work |
| `everyStatusHasAWordAndASentence`, `everyMachineHasACostAPowerDrawAndAScreen` | every status has a chip word and a sentence; every machine costs ≥ 5 items incl. titanium, conducts power, has an item |
Plus the obtainability audit (`ProgressionGameTests`: 0 unobtainable with the seven new items) and `check_lang.py`.

## Not done / limits (honest)
- 🛠 7E's protected ruins must call `ExcavationRules.protect` (hook ready, not wired: 7E not merged here).
- 🛠 No produce processing in the harvester; no fluid automation (see above); no upgrade modules (by design).
- 🛠 Blocks placed before 7G are not in `PlacedBlocks` (see the Excavator's known limit).
- The Excavator gives no ore experience (as a machine, not a player); the Induction Furnace keeps experience like a
  furnace.
- Nothing here was felt by players: rates (harvester sweep ~4 s, excavator ~2 blocks/s, node 10 items/s, hub 80
  items/s) are set from the numbers in TESTING.md, not from play.
