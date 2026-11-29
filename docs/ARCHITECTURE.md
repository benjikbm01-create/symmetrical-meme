# Architecture

Starbound Frontier is a Fabric addon for **Ad Astra 1.16.26** on Minecraft 1.21.1 (Java 21). It reuses Ad Astra's
planets, dimensions, environment systems, machines, rockets, landers and space stations, and adds navigation/fuel,
spacecraft components and infrastructure on top. See `DECISIONS.md` for why.

## Package map (`src/main/java/com/starboundfrontier`)

| Package | Responsibility |
|---|---|
| `StarboundFrontier` | Entrypoint: registries, network, the celestial-body reload listener. |
| `space` | `CelestialBody` (navigation data per body) and `CelestialBodies` (datapack reload listener; maps dimensions → body + surface/orbit; synthesises data for unknown Ad Astra planets). |
| `travel` | `TravelCalculator` (Δv legs → fuel), `TravelEstimate`, `FuelGrade`, `Destination`, `FlightPlan`, `FlightController` (launch burn, travel state, arrival via Ad Astra routines, menu/landing guards), `FuelDepotRegistry` (SavedData of known depots). |
| `spacecraft` | `HullClass`, `ComponentStats`, `SpacecraftComponents`, `SpacecraftComponentItem`, `SpacecraftLoadout` (codec + stream codec), `SpacecraftStats`, `SpacecraftHolder` (duck interface on Ad Astra's `Rocket`), `CapacityLimitedFluidStorage`, `ShipyardRules`. |
| `navigation` | `NavigationData` (everything the screen shows, NBT-encoded), `NavigationService` (build data; validate/set course). |
| `network` | `SBNetwork`: C2S `RequestNavigation`, `SetCourse`; S2C `NavigationPayload`. |
| `block`, `menu`, `item` | Fuel Depot, Shipyard Console (+ menu), Emergency Recovery Beacon; `AttachmentBacked`. |
| `registry` | Blocks, items, block entities, menu, data component, creative tab. |
| `client` | `NavigationScreen`, `ShipyardScreen`, `UiTheme`, keybind, Ad Astra rocket-screen button, rocket tooltips. |
| `mixin` | See below. |

## Mixins (all minimal, all into stable entry points)

| Mixin | Target | Purpose |
|---|---|---|
| `RocketMixin` | Ad Astra `Rocket` | Adds `SpacecraftHolder`: synced loadout, persisted flight plan & transit ticks; capacity-limited tank view from `getFluids`; requires a course for survival launches (`canLaunch`); replaces the flat launch cost (`consumeFuel`); runs the travel state instead of opening Ad Astra's planet menu (`openPlanetsScreen`); puts loadout + name on the dropped item (`getDropStack`). |
| `RocketItemMixin` | Ad Astra `RocketItem.useOn` | Applies loadout + name to the new entity before Ad Astra moves the item's fuel into it. |
| `VehicleItemMixin` | Ad Astra `VehicleItem.getFluids` | Rocket item tank capacity = hull + installed tanks. |
| `ModUtilsMixin` | Ad Astra `ModUtils.canTeleportToPlanet`, `land` | Restricts Ad Astra's planet menu to the filed course; an orbit course may only end in orbit. |
| `EntityMixin` | `Entity.load` (TAIL) | Re-reads the rocket tank after Fabric data attachments are restored. |
| `BlockEntityMixin` | `BlockEntity.loadWithComponents` (TAIL) | Same for the depot / console storages. |

Selectors on Ad Astra methods are **name-only** (`remap = false`) because their descriptors contain Minecraft types
that are intermediary-mapped in production. Overrides of Minecraft methods use `remap = true`.

## Data flow of a flight

```
Navigation screen ──RequestNavigation──▶ NavigationService.build (server)
        ◀──NavigationPayload (NBT)────
Set Course ──SetCourse──▶ NavigationService.setCourse → FlightPlan on Rocket
SPACE / powered pad → Ad Astra Rocket.canLaunch [RocketMixin: course required]
   → initiateLaunchSequence → consumeFuel [RocketMixin → FlightController.consumeFuelForPlan: burn Δv cost]
   → Ad Astra countdown + ascent (client-authoritative movement)
   → y ≥ atmosphereLeave → openPlanetsScreen [RocketMixin → FlightController.tickAboveAtmosphere: travel state]
   → FlightController.arrive → Ad Astra ModUtils.land (lander carries the rocket item with fuel + loadout + name)
```

## Persistence

| State | Where | Notes |
|---|---|---|
| Rocket fuel | Ad Astra's `ad_astra:fluids` data attachment on the entity | Our tank view commits each change (`update()`); re-read after `Entity.load`. |
| Loadout | Entity NBT `StarboundFrontier.Loadout` + synced `SBF_LOADOUT`; item component `starbound_frontier:spacecraft_loadout` | |
| Flight plan / transit | Entity NBT `StarboundFrontier.FlightPlan`, `TransitTicks` | server only |
| Depot fluid, console energy | Ad Astra data attachments on the block entity; copied to the item when broken (`copy_components`) | re-read after `loadWithComponents` |
| Known depots | `starbound_frontier_fuel_depots` SavedData (overworld) | last known stock; updated every 100 ticks while loaded |

## Performance

- Depot: one operation per 10 ticks (staggered by position), one entity AABB query of ~9×7×9 blocks, registry update
  every 100 ticks only when the value changed. No work while unloaded; no chunk loading.
- Console: no ticking at all.
- Rocket: no extra per-tick work except the travel state (only while above the atmosphere with a course).
- Navigation data is computed on request only (≈ a dozen destinations).
- `FuelDepotRegistry` grows only with depots the player builds.

## Duplication safety

- One authoritative spacecraft copy (entity *or* item). Fuel is *moved* into the item on landing/breaking (verified).
- Shipyard menu mirrors the rocket; changes are committed immediately; pickups refused if the mirror diverges; one
  session per rocket; nothing is returned to the player on close.
- Fluid/energy views delegate snapshots so Fabric transfer rollbacks are exact.

## Build & test infrastructure

- `./gradlew build` → `build/libs/starbound-frontier-<version>.jar`.
- `./gradlew runGametest` → GameTests (`src/gametest`), JUnit report `build/gametest/junit.xml`.
- `./gradlew runSelftest1` then `runSelftest2` → end-to-end world test + restart (`build/selftest/report-*.txt`).
- `xvfb-run ./gradlew runClientshots` → real client screenshots (`build/clientrun/screenshots`).
- `python3 tools/art/generate_textures.py` → regenerates all textures and `docs/art/contact_sheet.png`.
