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

## Not started (by design for Stage 1)

⬜ Walkable interiors · ⬜ additional spacecraft categories · ⬜ station modules beyond the shipyard · ⬜ base machinery
(habitats, greenhouses, atmospheric collectors, heliostat furnace) · ⬜ in-game handbook · ⬜ new solar systems ·
⬜ component wear/maintenance · ⬜ heat/radiation shielding.
