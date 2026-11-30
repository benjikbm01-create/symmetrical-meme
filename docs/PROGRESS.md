# Progress

Legend: ✅ done and verified by a test listed in `TESTING.md` · ⚠️ done with a noted limitation · ⬜ not started.

## Stage 1 — Project foundation (2026-11-29)

| Item | Status | Evidence / notes |
|---|---|---|
| A. Foundation selection (Ad Astra vs Stellaris) | ✅ | `DECISIONS.md` D-001 |
| B. Fabric project, dependencies, build, docs | ✅ | Loom 1.13.6, Gradle 8.14.3 wrapper; `./gradlew build` produces the jar |
| C. Existing Ad Astra mechanics with the addon installed | ✅ | dimensions, oxygen, temperature, gravity, Fuel Refinery, launch pads, rockets, landers, station ownership, real countdown/ascent — GameTests + WorldSelfTest |
| D. Planetary specialization & resource dependency graph | ✅ (design) | `PLANET_SPECIALIZATION.md`; Stage 1 recipes already depend on Earth, Moon, Mars, Venus materials. Mercury and Glacio have designed (not yet implemented) production roles. |
| E. Fuel / range prototype | ✅ | Δv model, mass, engines, fuel grades, atmosphere, orbital departure; limited tanks cannot reach everything — `travelModelLimitsRange`, WorldSelfTest journeys |
| F. Refuelling prototype (Fuel Depot) | ✅ | real storage + transfer to rockets, pipes/buckets, known-supply registry, keeps contents when broken, survives restart |
| G. Functional orbital facility (Shipyard Console) | ✅ | orbital-class components installable only in orbit; energy cost; verified in Earth orbit |
| H. Spacecraft component system | ✅ | 5 components, engine mount + 4 bays, capacity/mass/efficiency effects, persists through flight/landing/pickup/restart |
| I. Survival recipes for all Stage 1 content | ✅ | 8 recipes using Ad Astra materials across 4 planets — `everyStageOneItemHasASurvivalRecipe` |
| J. Verification: jar, startup, crafting, fuel, upgrades, travel, refuelling, station, persistence | ✅ | see `TESTING.md` |
| Navigation Computer UI | ✅ | real client screenshot |
| Emergency recovery | ✅ | Emergency Recovery Beacon (WorldSelfTest) |
| Art: textures, models, contact sheet | ✅ (awaiting approval) | `docs/art/contact_sheet.png`, `docs/art/screenshots/` |

## Stage 2 — Complete spacecraft overhaul (2026-11-30)

| Item | Status | Evidence / notes |
|---|---|---|
| Three distinct, working spacecraft configurations | ✅ | basic rockets (T1–4), Exploration Shuttle, Industrial Freighter; shuttle and freighter flown in WorldSelfTest |
| Assembly at the existing workstation, interchangeable typed components, compatibility | ✅ | Shipyard Console for any ship; bays, rating, orbital assembly, structural mass, lift vs gravity, fuel type, power, environment — `typedBaysEnforceCompatibility`, `massLiftAndStructureLimits`, WorldSelfTest |
| Persistent identity and data (id, name, category, components, destination, dock/landing location, fuel, power, cargo, condition, interior id, travel state) | ✅ | `spacecraftRecordPersistsEverything`; WorldSelfTest phase 2 after restart |
| Duplication prevention | ✅ | record-authoritative; hull consumed; exterior id check; recovery never duplicates (a transient duplicate found by the self-test was fixed) |
| Exterior models with distinct silhouettes | ✅ | real-client screenshots 06–08; `docs/art/ship_preview_*.png` |
| Walkable persistent interiors (cockpit, cargo, beds, crafting, engineering terminals, life support, locker, airlock), no force-loading | ✅ | WorldSelfTest fixture scan; screenshots 09–11 |
| Destination-based travel with a walkable travel state | ✅ | WorldSelfTest (crew aboard during transit; airlock sealed) |
| Fuel types and balance; refuelling via depots, clamps' neighbours, canisters, orbital depots | ✅ | Cryo-only engine, depot → crewed refuel, canister via hatch panel |
| Multi-stop route planning that trusts only verified fuel | ⚠️ | navigation *suggests* a refuelling stop through known depots; executing a route is still one leg at a time |
| Cargo with mass, no per-tick scans | ✅ | cached hold mass; structural/lift limits include cargo |
| Electrical systems | ✅ | batteries, solar arrays, launch energy, clamp charging, life-support draw with launch reserve |
| Life support integrated with Ad Astra oxygen | ✅ | `OxygenApi.hasOxygen(player)` true inside an online ship (WorldSelfTest) |
| Maintenance and repairs | ✅ | wear per launch/landing, Spare Parts Kit, orbital overhaul — GameTest + WorldSelfTest (kit) |
| Landing and docking | ✅ | Docking Clamps (pads/ports), landing gear landings, divert on impossible arrival |
| Emergency recovery | ✅ | exterior recovery, canisters, launch power reserve, divert-back, Stage 1 beacon |
| Survival recipes for everything | ✅ | `everyStageTwoItemHasASurvivalRecipe` (incl. NASA Workbench hulls) |
| In-game handbook | ✅ | Frontier Field Guide (14 chapters, data-driven), given once on first join; screenshot 14 |
| Audio feedback | ✅ | Ad Astra launch/rocket sounds, door sounds on board/exit, warning tones for life support, landing/dock sounds |
| Tests, docs, jar | ✅ | 16 GameTests, WorldSelfTest phases 1+2, 15 client screenshots; `release/starbound-frontier-0.2.0-stage2.jar` |

Exclusions respected: no crew NPCs, no free piloting, no seamless landings, no moving block ships, no orbital
simulation, no automated cargo, no remote management, no unloaded production, no permanent force-loading, no quests.

## Not started (by design)

⬜ station modules beyond the shipyard · ⬜ base machinery (habitats, greenhouses, atmospheric collectors, heliostat
furnace) · ⬜ new solar systems · ⬜ data-driven components · ⬜ long-range/interstellar crewed hulls · ⬜ executing
multi-stop routes automatically.
