# Decisions

Architecture decision records for Starbound Frontier. Newest last. Each entry states the decision, the evidence and the
trade-offs, so later stages can revisit them deliberately.

---

## D-001 — Foundation: Ad Astra (as a dependency), not Stellaris

**Date:** Stage 1 (2026-11-29) · **Status:** accepted

### What was inspected

| | **Ad Astra** | **Stellaris** |
|---|---|---|
| Version for MC 1.21.1 Fabric | **1.16.26** (released 2026-09-13; branch `1.21.1`, commit `45abf0e`) | 1.4.25 (2026-07-09; branch `1.21`) |
| Maintenance on 1.21.1 | Active: 8 releases Aug–Sep 2026 | 1.21.1 line frozen; development moved to MC 26.1.2 (2.0.x) |
| License | "Terrarium License v1": **code, data, build files = MIT**; textures, models, sounds, lang = All Rights Reserved | **CC BY-NC-SA 4.0 for everything, code included** (non-commercial + share-alike) |
| Loader stack | Fabric + NeoForge via the *cloche* build plugin; libraries Resourceful Lib, Resourceful Config, Common Storage Lib (CSL) | Architectury API + Potentials + Sky Aesthetics |
| Source size | 483 Java files, clean packages, public `api` package | Large; flat `common` package; many hard-coded constants |

### Feature-by-feature comparison

| Area | Ad Astra 1.16.26 | Stellaris 1.4.25 |
|---|---|---|
| Planet registration | Data-driven `data/*/planets/*.json` (`Planet` record: dimension, oxygen, temperature, gravity, solar power, system, orbit, tier, extra launch dims). Synced to clients. | Data-driven `planets` JSON incl. textures and `distanceFromEarth`. |
| Dimension management | Datapack dimensions for 6 planets + 6 orbits; `PlanetApi` (`isSpace`, `getPlanet`, solar power). | Datapack dimensions. |
| Space travel | Launch → fly to y=600 → planet-selection menu → `land()` spawns a lander carrying the rocket item. | Similar, plus a **1-D distance-based fuel check** (`|distA - distB| <= megametres(fuel)`). |
| Rocket entities | `Rocket extends Vehicle`; 4 tiers; tank = CSL `SimpleFluidStorage` (3,000 mB) | `RocketEntity` with upgrade slots (motor, tank, skin, model) hard-wired into the entity. |
| Space stations | Owned per chunk in orbit dims (`SpaceStationHandler` saved data), built from a recipe + structure template; dockable from the planet menu. | Basic station support (WIP branch `space-station`). |
| Gravity / oxygen / temperature | Mature systems with **public APIs and events** (`GravityApi`, `OxygenApi`, `TemperatureApi`, `AdAstraEvents`), oxygen distributor, gravity normalizer, space suits. | Oxygen + temperature, less API surface. |
| Energy / fluids / machinery | CSL energy & fluid storage bridged to **Fabric Transfer API / Team Reborn Energy**; Fuel Refinery, Cryo Freezer, Oxygen Loader/Distributor, Water Pump, Compressor, Etrionic Blast Furnace, Coal Generator, Solar Panel, cables & pipes. | Own capability layer via Architectury/Potentials; comparable machine set. |
| Fuel system | One fuel tag per tier; **flat 3,000 mB per launch regardless of destination** (1,000 for cryo fuel). | Distance check, but linear and hard-coded. |
| Navigation UI | Planet list per solar system; station construction from the same screen. | Similar. |
| Saved spacecraft data | Rocket inventory + fluid via data attachments; fuel moved into the rocket item on landing. | Rocket component stored as item component. |
| Addon capabilities | Public API package, events, data-driven planets/recipes, clean mixin targets. | No stable API; extending upgrades means editing the entity. |

### Decision

Build Starbound Frontier as an **addon that depends on Ad Astra 1.16.26 (Fabric, 1.21.1)**. No fork.

### Reasons

1. **Licence.** Ad Astra's code and data are MIT: we can study it, mixin into it and reuse patterns freely. Stellaris'
   CC BY-NC-SA would force the whole expansion to be non-commercial and share-alike, and would make any fork viral.
2. **Maintenance.** Ad Astra's 1.21.1 line is actively maintained; Stellaris' 1.21.1 line stopped in July 2026.
3. **Reusable systems.** Ad Astra already gives us everything Stage 1 must *not* reinvent: planets/dimensions, oxygen,
   temperature, gravity, energy, fluid pipes, fuel refining, cryo freezing, solar power that depends on the planet,
   space-station ownership and construction, landers. Its storage layer (CSL) bridges to the Fabric Transfer API, so our
   blocks interoperate with Ad Astra and other Fabric mods for free.
4. **Stellaris' head start is small.** Its distance-based fuel and upgrade slots are the two things that looked
   attractive, but both are one-dimensional and hard-coded; we needed a much richer model (delta-v legs, mass,
   atmosphere, engine trade-offs, orbital departure) anyway.

### Trade-offs accepted

- **Mixins into another mod.** Ad Astra exposes no hooks for launch cost, tank size or destination choice, so Starbound
  Frontier uses targeted mixins (`RocketMixin`, `RocketItemMixin`, `VehicleItemMixin`, `ModUtilsMixin`). They are pinned
  to `ad_astra >=1.16.26 <1.17` in `fabric.mod.json`; Ad Astra updates must be re-verified with the test suites.
- **No reuse of Ad Astra art.** Its textures/models/sounds/lang are All Rights Reserved; every Starbound Frontier asset is
  original.
- **Ad Astra's planet menu is still used for "generic orbit" arrivals** (dock at / build a station) rather than being
  replaced, to avoid duplicating station construction. The menu is restricted to the filed course.

---

## D-002 — Build stack: Fabric Loom 1.13.6, Gradle 8.14.3, Mojang mappings + Parchment

Loom 1.14+ needs Gradle 9 and 1.18+ needs a Java 25 toolchain to run Gradle; the target environment is Java 21. Loom
1.13.6 runs on Java 21 / Gradle 8.14.3 and fully supports 1.21.1. Ad Astra is developed against Mojang mappings +
Parchment, so we use the same, which keeps mixin targets readable against its source.

Dependencies are resolved through the Modrinth Maven by **version id** (e.g. `R1Zh2VaO` = Ad Astra 1.16.26 Fabric) so the
Fabric artifact is always selected (Ad Astra publishes Fabric and NeoForge files with the same version number).

## D-003 — Jar-in-jar libraries in development

Resourceful Lib and Common Storage Lib ship sub-modules (CSL `resources/lookup/data`, Team Reborn Energy, bytecodecs,
yabn, jlayer) as nested jars. Fabric Loader's development runtime does not load nested jars of dependencies, so these are
declared explicitly for compilation and dev runs. They are **not** bundled into our jar; in production the libraries
provide them.

## D-004 — Spacecraft state lives on Ad Astra's rocket (entity + item), not in a separate registry

The loadout (installed components) is stored as a data component on the rocket item and as NBT + a synchronised
entity-data field on the rocket entity; the flight plan is stored on the entity. There is exactly one authoritative copy
at any moment (the item *or* the entity), so travel, landing, pickup and restarts cannot duplicate a spacecraft or its
parts. A global "fleet registry" is deferred until walkable interiors need it (Stage 2+).

## D-005 — Tank capacity without patching Ad Astra's constructor

Ad Astra hard-codes a 3,000 mB tank. Instead of rewriting its constructor (whose descriptor differs between dev and
production mappings), Starbound Frontier binds a second `SimpleFluidStorage` with a large physical limit to the **same**
Ad Astra data attachment and returns a capacity-limited view from `getFluids()`. Every fuel path in Ad Astra (fuel slot,
fuel loader, pipes, Fabric transfer, our depots) already goes through `getFluids()`. The view commits every change
(`update()`) and delegates snapshots so Fabric transactions roll back correctly.

## D-006 — Survival players must file a flight plan; creative keeps Ad Astra's free menu

Fuel is burned at ignition for the *filed* course only. Creative/spectator players and rockets launched before the mod
was installed keep Ad Astra's original behaviour so no world is ever stuck mid-flight.

## D-007 — Fuel model: linear delta-v, not the rocket equation

`fuel = 25 mB × mass(t) × Σ(leg Δv / engine efficiency) / fuel density`. The real rocket equation is exponential and
hard to reason about in a block game. A linear model is predictable ("twice the cargo costs twice the fuel") while still
making mass, engines, fuel grade, gravity wells and atmospheres matter. See `docs/SPACECRAFT_DESIGN.md`.

## D-008 — Testing: GameTests + real-world self test + real client

The Fabric GameTest server does not create Ad Astra's dimensions, so cross-dimension behaviour (launch, travel,
docking, landing, orbital shipyard, restart persistence) is verified by `WorldSelfTest` on a real dedicated-server world
in two phases separated by a full restart, and visuals by `ClientShots` running the real client under Xvfb.

## D-009 — Two spacecraft families: basic rockets stay Ad Astra rockets; crewed ships are records (Stage 2)

Basic Tier 1–4 rockets keep D-004 (state on the rocket entity/item, Ad Astra's own flight and lander). Crewed ships
(Exploration Shuttle, Industrial Freighter) need state that is reachable while the exterior's chunk is unloaded (the
crew is inside a different dimension), so they are **record-authoritative**: a `SpacecraftRecord` in SavedData holds
everything, and the exterior entity holds only the record id. There is never an item form after placement, so a ship
cannot be duplicated by pick-up/place cycles, and a lost exterior can always be rebuilt from the record. D-004 is not
superseded for basic rockets; it would be impossible to retrofit without breaking Stage 1 worlds.

## D-010 — Interiors are fixed plots in one dimension; travel never moves blocks (Stage 2)

Each crewed ship gets plot `n` at x = n × 1024 in `starbound_frontier:spacecraft_interiors`. Travel changes only the
record (location, transit). The interior is loaded only while someone is inside; nothing is force-loaded. This satisfies
the "no physically moving block ships / no permanent chunk loading" exclusions while letting the crew walk around
during the travel state.

## D-011 — Life support through Ad Astra's oxygen event (Stage 2)

The interior dimension is breathable only when the ship's life support is online, decided in Ad Astra's own
`EntityOxygenEvent`, so suits, oxygen gear and all of Ad Astra's damage logic keep working. Life support never consumes
the launch reserve (one launch's energy) so the crew can always fly to a clamp: no power softlock.

## D-012 — Docking Clamps instead of free landings and generic orbit (Stage 2)

Crewed ships arrive only at concrete places: one of the owner's Docking Clamps (any dimension, including orbit and Ad
Astra stations) or open ground with Landing Gear. Generic "orbit" and Ad Astra station landing decks remain basic-rocket
destinations. This avoids seamless/free landings and keeps arrival deterministic; impossible arrivals divert back.

## D-013 — Typed bays and constraint-first balance (Stage 2)

Bays are typed per hull (ENGINE/TANK/CARGO/POWER/SYSTEMS/SHIELDING/STRUCTURE). Basic rockets use UNIVERSAL bays that
accept the Stage 1 kinds so old loadouts still load. Balance comes from constraints rather than numbers alone: lift vs
departure gravity (the loaded freighter needs a Heavy-Lift engine on Earth), the shuttle's single shielding bay (Venus
or Mercury, not both), Cryo-Fuel-only engines, structural mass with cargo, and wear.

## D-014 — Route suggestions trust only verified fuel (Stage 2)

Navigation suggests an intermediate refuelling stop only through depots the player has *seen* report their stock
(`FuelDepotRegistry`); destinations without known fuel carry an explicit warning. The game never assumes fuel exists.
