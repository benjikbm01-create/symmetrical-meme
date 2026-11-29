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

**Latest result:** `All 10 required tests passed` (see `PROGRESS.md` for the date).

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

**Phase 2** (after a full server restart): the rocket is reloaded with loadout, fuel and fuel type, capacity, course,
cargo and name, with no duplicate; the depot's fuel, the console's energy and the known-supply registry (including the
unloaded orbital depot) are restored.

**Latest result:** phase 1 `RESULT: ALL PASSED`, phase 2 `RESULT: ALL PASSED`.

**Harness limitation:** player-piloted vehicles are client-authoritative in Minecraft, and the mock pilot has no client,
so the harness applies the per-tick movement Ad Astra's flight logic requests (what the pilot's client would do). Ad
Astra forbids leaving a lander above y≈590, so the harness lowers the lander before dismounting, as a landing would.

## 3. Real client — `xvfb-run -a -s "-screen 0 1280x720x24" ./gradlew runClientshots`

Runs the actual game client (Mesa software GL under Xvfb), loads a copy of the self-test world
(`build/clientrun/saves/selftest`), stages a launch site, opens the Navigation Computer through the real network
request, opens the Shipyard Console the way a right-click does, opens the inventory, and saves screenshots to
`build/clientrun/screenshots/` (copies in `docs/art/screenshots/`). Worlds with Ad Astra's datapack dimensions show
Minecraft's standard "experimental settings" prompt; the harness confirms it.

Verified visually: block models and textures render in-world; the console faces correctly; item icons; Navigation
Computer data (fuel costs, Δv legs, return feasibility, roles); Shipyard Console bays, locked bay, live stats, energy.

## 4. Production boot of the release jar

`build/libs/starbound-frontier-0.1.0-stage1.jar` on a **production** Fabric server (fabric-server-launch for 1.21.1,
Loader 0.19.2) with the unmodified Modrinth jars of Fabric API 0.116.18, Ad Astra 1.16.26, Resourceful Lib 3.0.12,
Resourceful Config 3.0.11 and Common Storage Lib 0.0.10. Console script: summon a Tier 2 rocket, place both blocks,
read the rocket's NBT, kill it, save, stop.

**Latest result:** 54 mods loaded, no mixin/remapping errors; `ProdCheck has the following entity data: {Loadout: …,
TransitTicks: -1}` (our `RocketMixin` is active in production); blocks placed; world saved.

## Not covered by automated tests (please test by hand)

- Keyboard flow: `N` keybind and the *Navigation* button on Ad Astra's rocket screen; holding SPACE to launch.
- Real client-side flight (camera, sounds, particles) and the action-bar travel progress.
- Ad Astra's planet menu for a generic *orbit* course (dock at / construct a station) and the "off course" refusal.
- Pipes: Ad Astra fluid pipes from a Fuel Refinery into a depot; cables into the console.
- Buckets on the depot; comparator output; redstone hold.
- Crafting each recipe in a survival crafting table.
- Breaking/replacing the depot and console in survival.
