# Testing

Three layers, all run against the **real** game with Ad Astra 1.16.26 and its libraries loaded. Nothing is marked
complete just because it compiles.

## 1. GameTests — `./gradlew runGametest`

Dedicated GameTest server (`src/gametest/.../StarboundGameTests.java`). JUnit report: `build/gametest/junit.xml`.

| Test | Verifies |
|---|---|
| `travelModelLimitsRange` | Fuel/range balance: T1 reaches the Moon and back empty but not loaded; T2 cannot round-trip Mars; orbit departure < 60 % of surface; T4 cannot reach Glacio from the ground but can from orbit with vacuum engine + cryo fuel; Heavy-Lift is better on Venus ascent and worse in vacuum. |
| `rocketCapacityFollowsComponents` | Stock T1 tank 4,000 mB; + aux tank 6,500 mB; only 6,500 of 10,000 inserted; bays beyond hull count ignored. |
| `fuelDepotRefuelsRocket` | Depot filled via the CSL/Fabric lookup (as a pipe would); rejects water; rocket topped up to exactly its capacity; depot loses exactly what was delivered; depot appears as a known supply. |
| `fuelDepotKeepsContentsWhenBroken` | Broken depot drops itself with its 5,000 mB of cryo fuel. |
| `fuelDepotAndConsoleSurviveSaveLoad` | Depot fluid and console energy survive an NBT save/load round trip. |
| `launchRequiresAndBurnsPlannedFuel` | No course → no launch; T1 refuses a Mars course; Moon course burns exactly the estimate; cannot launch the same trip twice without refuelling. |
| `spacecraftStatePersistsThroughSave` | Loadout, course, and 16,000 mB (> stock tank) survive entity save/load; breaking the rocket moves (not copies) all fuel and the loadout into one item. |
| `shipyardEnforcesRulesPlanetside` | Console accepts but never gives energy; vacuum engine refused planetside; aux tank installs and costs 5,000 E; locked bays on a T2; one session per rocket; tank removal refused when the fuel would not fit. |
| `adAstraFuelRefineryStillProducesFuel` | Ad Astra's Fuel Refinery turns oil into fuel with the addon installed. |
| `everyStageOneItemHasASurvivalRecipe` | All 8 Stage 1 recipes load, every ingredient resolves to real items, outputs are correct. |

Stage 2 GameTests (`src/gametest/.../Stage2GameTests.java`):

| Test | Verifies |
|---|---|
| `typedBaysEnforceCompatibility` | Cryogenic engine on the shuttle mount; cargo module only in a CARGO bay; battery refused on the engine mount; crewed-only parts refused on basic rockets; Stage 1 tank still fits basic rockets; vacuum engine needs orbit; radiation shielding needs rating 2; missing bays locked; no energy → no install. |
| `massLiftAndStructureLimits` | Shuttle mass/cargo/battery/O2/gear sums; cryogenic shuttle lifts off Earth; a fully fitted shuttle with a full hold exceeds 26 t; a loaded freighter cannot lift off Earth on a cryogenic engine but can with Heavy-Lift; Moon gravity multiplies lift; unfitted crewed hull has no engine; basic hulls keep a stock engine. |
| `wearDegradesAndFailsComponents` | Launch wear (engine −3.5 %), atmospheric landing wear (heat shield −6 %); efficiency loss below 50 %; failed engine → no engine; failed heat shield protects nothing; replacing restores 100 %; stock engine wears. |
| `loadoutCodecIsLenientAndBackwardCompatible` | A Stage 1 saved loadout (4 modules, no condition, one unknown id) loads; unknown parts become empty bays; NBT round trip. |
| `spacecraftRecordPersistsEverything` | Registry save/load round trip: identity, components + condition, cryo fuel, energy, oxygen, cargo + cached mass, docking location, destination, interior index; plots never reused after reload; energy clamps when a battery is removed. |
| `wornPartsKeepTheirWearAndSwapsPayTwice` | A worn part brings its wear when installed; removing it yields an item that still carries its condition (no repair by refitting); a basic hull's stock engine keeps its own wear while another engine is fitted; a swap needs energy for both operations. |
| `refineryRateIsCorrectedOnFabric` | Ad Astra's Fuel Refinery refines 1,000 mB of oil into exactly 1,000 mB of fuel within 320 ticks (before `RefiningRecipeMixin`: 17 mB in 300 ticks — measured). |
| `cryoFreezerRateIsCorrectedOnFabric` | Each ice shard freezes into 25 mB of cryo fuel (before `CryoFreezingRecipeMixin`: 25 droplets ≈ 0.3 mB). |
| `everyStageTwoItemHasASurvivalRecipe` | All 13 Stage 2 crafting recipes and both NASA Workbench hull recipes load with resolvable ingredients and correct outputs (14 parts each). |

**Latest result:** `All 19 required tests passed` (10 Stage 1 + 7 Stage 2 + 2 Ad Astra rate fixes; see `PROGRESS.md` for the date).

Balance numbers logged by the run:
```
T1 cap 4000 | Earth->Moon 2070 | Moon->Earth 1125 | loaded round trip 4899
T2 cap 6000 | Earth->Mars 4319 | Mars->Earth 2961 | EarthOrbit->Mars 2294
T4 cap 10000 | Earth->Glacio 19613 | EarthOrbit->Glacio (vac+cryo) 7824
T3 Venus ascent stock 3673 heavy 2971 | Venus->Mars orbit transfer stock 2991 heavy 3962
```

## 2. World self-test — `./gradlew runSelftest1` then `./gradlew runSelftest2`

The GameTest server does not create Ad Astra's dimensions, so a normal dedicated-server world is used
(`src/gametest/.../WorldSelfTest.java`). Set-up (once): `build/selftest/eula.txt` with `eula=true` and a
`server.properties` containing `online-mode=false`. Reports: `build/selftest/report-phase1.txt`, `report-phase2.txt`.

**Phase 1** (survival mock pilot):
1. Ad Astra dimensions exist; Moon has no oxygen and is cold; gravity values from Ad Astra.
2. Launch pad + Tier 2 rocket deployed from its item; Fuel Depot; Shipyard Console.
3. Ground refit: aux tank installs (capacity 8,500), vacuum engine refused, energy charged.
4. Depot filled through the transfer API refuels the rocket to exactly 8,500; depot down by exactly 8,500.
5. Owned Earth-orbit station "Gateway" with a deck, an orbital depot (12,000 mB) and an orbital console.
6. Navigation lists the station with its known depot; Venus flagged as beyond Tier 2.
7. **Launch 1** through Ad Astra's own `initiateLaunchSequence`: countdown, ascent to y=600, travel state, docking at
   Gateway (≈756 ticks). Exactly the planned 2,325 mB burned; loadout, name and remaining fuel arrive in the lander.
8. Redeploy at Gateway; orbital depot tops it up; **orbital shipyard installs the vacuum engine** (20,000 E).
9. From the station: no ascent leg; Moon costs 978 mB (vs 3,450 from Earth's surface).
10. **Launch 2** to the Moon surface; fuel and the vacuum engine arrive intact.
11. Emergency beacon returns only the pilot to Earth, exhausted; beacon consumed.
12. Leaves a named, fitted, cryo-fuelled Tier 3 with a course and cargo, a depot (7,777 mB) and a console (33,300 E),
    then saves.

13. **Crewed flight (Stage 2)** on a mock survival pilot:
    - Docking Clamp placed (owner registered), charged with 60,000 E and 16,000 mB oxygen; Fuel Depot; Shipyard Console.
    - Exploration Shuttle item "Odyssey" placed on the clamp: item consumed, exactly one record, one exterior, clamp
      occupied, record remembers the clamp; an unfitted hull has no compatible destination.
    - Console finds the parked shuttle; cargo module refused in a tank bay; vacuum engine refused planetside; six
      components installed; console charged 6 × 5,000 E. Result: 16.8 t, 7,500 mB, 21 slots, 42,000 E, 12,000 mB O2.
    - Depot with Cryo Fuel refuels the parked shuttle to exactly 7,500 mB (depot down by exactly that); clamp charges
      power and oxygen.
    - Boarding builds the interior (cockpit console, beds, terminals, life-support unit, airlock found); life support
      online; the cabin is breathable through Ad Astra's oxygen API.
    - Cockpit course to the Moon surface; launch burns exactly 3,413 mB; clamp released; leaving is refused in transit.
    - Travel state ≈ 570 ticks with the crew aboard; lands on the Moon with landing gear; engine wore.
    - Exit onto the Moon next to the hull; exactly one exterior; cargo mass (0.6 t); Fuel Canister (4,000 mB) emptied
      into the tank through the hatch panel; Spare Parts Kit +25 % to the most worn part, kit consumed; a deleted
      exterior is re-created once, never twice.
    - Return course to the Earth Docking Clamp (1,822 mB); docks on the clamp; cargo carried home; still one record.
14. **Industrial Freighter** "Mule" placed on open ground: own interior plot, delivered with a charged battery; Heavy-Lift
    engine, cargo module, life support, landing gear; a loaded freighter could not lift off Earth with a cryogenic
    engine; refuelled with standard fuel (9,000 mB); flies Earth → Moon (6,914 mB) and lands.

**Phase 2** (after a full server restart): the rocket is reloaded with loadout, fuel and fuel type, capacity, course,
cargo and name, with no duplicate; the depot's fuel, the console's energy and the known-supply registry (including the
unloaded orbital depot) are restored. The crewed shuttle's record is restored (identity, loadout + condition, fuel,
cargo, docked at the clamp, dock registry occupant) and exactly one exterior stands on the clamp.

**Latest result:** phase 1 `RESULT: ALL PASSED`, phase 2 `RESULT: ALL PASSED`.

**Harness limitation:** player-piloted vehicles are client-authoritative in Minecraft, and the mock pilot has no client,
so the harness applies the per-tick movement Ad Astra's flight logic requests (what the pilot's client would do). Ad
Astra forbids leaving a lander above y≈590, so the harness lowers the lander before dismounting, as a landing would.

**Adversarial code review (Stage 2).** Five reviewers (duplication, persistence, softlocks, validation, performance),
each followed by a skeptic that tried to refute every finding: 26 findings, 22 confirmed, all fixed before release —
life support could suffocate a sealed crew in flight (launch reserve now applies only while parked); refitting a worn
part restored it to 100 % (components now carry their condition as an item component); swaps paid for one operation;
crewed ships could be launched or re-routed from outside by a modified client (Launch/Set Course now require being
aboard; spectators rejected); navigation listed the reader's clamps instead of the ship owner's; hulls could be placed in
the Nether/End/inside interiors or beyond the world border; the airlock could drop the crew into the void at orbital
clamps; diverted landings burned the fuel (now refunded); surface landings generated up to 49 chunks synchronously (now
preloaded with a temporary region ticket); Docking Clamps lost their energy/oxygen when broken; stale exteriors could be
boarded/refuelled for a second; the arrival animation started at the world origin on clients; open hatch panels could
fill cargo slots that no longer existed; bunks did nothing (they now set the respawn point aboard, with a guard against
respawning into an unlivable sealed ship); players could leave the hull via chorus fruit/pearls; chest minecarts, chest
boats, hulls and rockets could bypass the hold; a Wither could break the hull.

**Bugs found by this test and fixed:** a crewed exterior could be duplicated for a few seconds when the crew left
during the arrival animation (recovery now searches the descent column and waits for entity loading); a harness
bug skipped the step after a failure.

## 3. Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots`

Runs the actual game client (Mesa software GL under Xvfb), loads a copy of the self-test world
(`build/clientrun/saves/selftest`), stages a launch site, opens the Navigation Computer through the real network
request, opens the Shipyard Console the way a right-click does, opens the inventory, and saves screenshots to
`build/clientrun/screenshots/` (copies in `docs/art/screenshots/`). Worlds with Ad Astra's datapack dimensions show
Minecraft's standard "experimental settings" prompt; the harness confirms it.

Verified visually: block models and textures render in-world; the console faces correctly; item icons; Navigation
Computer data (fuel costs, Δv legs, return feasibility, roles); Shipyard Console bays, locked bay, live stats, energy.
Stage 2 (shots 06–15): shuttle and freighter exteriors by day and night, the shuttle interior (airlock, aft and cockpit
views), cockpit navigation for a crewed ship, the hatch panel with cargo, the Field Guide, and the Shipyard Console with
a crewed hull's typed bays. The run copies `build/selftest/world` after the self-test, so run the self-test first.

## 4. Production boot of the release jar

`build/libs/starbound-frontier-0.1.0-stage1.jar` on a **production** Fabric server (fabric-server-launch for 1.21.1,
Loader 0.19.2) with the unmodified Modrinth jars of Fabric API 0.116.18, Ad Astra 1.16.26, Resourceful Lib 3.0.12,
Resourceful Config 3.0.11 and Common Storage Lib 0.0.10. Console script: summon a Tier 2 rocket, place both blocks,
read the rocket's NBT, kill it, save, stop.

**Latest result:** 54 mods loaded, no mixin/remapping errors; `ProdCheck has the following entity data: {Loadout: …,
TransitTicks: -1}` (our `RocketMixin` is active in production); blocks placed; world saved.

**Stage 2 production check:** `release/starbound-frontier-0.2.0-stage2.jar` on the same production server: 54 mods,
1,846 recipes loaded with no recipe or mixin errors (only Ad Astra's own "No data fixer" lines and the offline
auth-server lookups); a Docking Clamp placed in the Overworld (block entity with energy/fluid attachments), Hull
Plating placed in `starbound_frontier:spacecraft_interiors` (the dimension exists in production), and a summoned Tier
2 rocket carries the Stage 2 loadout format (10 condition entries) — `RocketMixin` active.

## Not covered by automated tests (please test by hand)

Stage 2:
- Right-clicking the hull to board, sneak-right-click for the hatch, clicking the airlock to leave (the self-test calls
  the same server methods directly).
- Using the cockpit console and Launch button with a real client (packets are covered by validation code, the screen
  by a screenshot).
- Crafting the hulls in a real NASA Workbench GUI (recipe content is GameTested).
- Departure/arrival animations and sounds in a real client; the ship model while moving.
- Multiplayer: two players aboard one ship; another player's clamps.
- Long sessions: life support running out, solar recharging over a day.

Stage 1:

- Keyboard flow: `N` keybind and the *Navigation* button on Ad Astra's rocket screen; holding SPACE to launch.
- Real client-side flight (camera, sounds, particles) and the action-bar travel progress.
- Ad Astra's planet menu for a generic *orbit* course (dock at / construct a station) and the "off course" refusal.
- Pipes: Ad Astra fluid pipes from a Fuel Refinery into a depot; cables into the console.
- Buckets on the depot; comparator output; redstone hold.
- Crafting each recipe in a survival crafting table.
- Breaking/replacing the depot and console in survival.
