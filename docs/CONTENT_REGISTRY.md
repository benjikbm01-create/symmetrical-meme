# Content registry

Every registered object, data file and asset. Namespace `starbound_frontier` unless stated. Status reflects Stage 2 (✅ implemented and tested as described in `TESTING.md`).

## Blocks

| ID | Block entity | Purpose | Recipe | Model / textures | Status |
|---|---|---|---|---|---|
| `fuel_depot` | `FuelDepotBlockEntity` | 64,000 mB rocket-fuel store; auto-refuels grounded rockets within 4.5 blocks (100 mB/t); pipes/buckets; comparator; redstone = hold; keeps contents when broken | `recipe/fuel_depot.json` | `models/block/fuel_depot.json` (skid + tank + cap + feed pipe); `block/fuel_depot_tank_side`, `fuel_depot_top`, `fuel_depot_skid` | ✅ |
| `shipyard_console` | `ShipyardConsoleBlockEntity` | Refits the nearest grounded rocket within 6 blocks; orbital-class parts only in orbit; 100,000 E buffer (input only); keeps energy when broken | `recipe/shipyard_console.json` | `models/block/shipyard_console.json` (desk + display housing + antenna, 4 facings); `block/shipyard_console_screen`, `_keys`, `_front`, `_side`, `_top` | ✅ |

| `docking_clamp` | `DockingClampBlockEntity` | 16×4×16 pad/port for one crewed ship; 60,000 E + 16,000 mB O2 buffers (input only); charges docked ship 600 E/s, 100 mB/s O2; navigation destination for its owner | `recipe/docking_clamp.json` (steel plates, launch pad, fluid pipe + cable ducts, yellow/black dye) | `models/block/docking_clamp.json` (pad + 4 jaws); `block/docking_clamp_top`, `_side`, `_jaw` | ✅ |
| `hull_plating`, `deck_plating`, `hull_window`, `hull_light` | — | interior shell (unbreakable, no drops, no items) | none (generated) | cube_all; window uses cutout | ✅ |
| `navigation_console`, `ship_terminal`, `life_support_unit`, `airlock_hatch` | — (`ShipFixtureBlock`, FACING) | cockpit navigation; hatch panel; life-support status; exit | none (generated) | own textures, 4 facings | ✅ |

## Items

| ID | Class | Stats | Recipe key materials | Texture | Status |
|---|---|---|---|---|---|
| `vacuum_engine` | `SpacecraftComponentItem` | engine, +1 t, vac ×1.35, atm ×0.70, orbital, T2+ | ostrum plates, ostrum engine, ice shard, engine frame | `item/vacuum_engine` | ✅ |
| `heavy_lift_engine` | `SpacecraftComponentItem` | engine, +2.5 t, vac ×0.90, atm ×1.05, ascent −30 %, ground, T2+ | desh plates, 3 desh engines, engine frame | `item/heavy_lift_engine` | ✅ |
| `auxiliary_fuel_tank` | `SpacecraftComponentItem` | module, +1 t, +2,500 mB, ground, T1+ | iron plates, steel rods, steel tank | `item/auxiliary_fuel_tank` | ✅ |
| `orbital_cryotank` | `SpacecraftComponentItem` | module, +3 t, +6,000 mB, orbital, T3+ | calorite plates, ice shards, ostrum tanks, calorite tank | `item/orbital_cryotank` | ✅ |
| `lattice_truss_frame` | `SpacecraftComponentItem` | module, hull mass −15 %, orbital, T2+ | steel rods, desh plates, ostrum plate | `item/lattice_truss_frame` | ✅ |
| `emergency_beacon` | `EmergencyBeaconItem` | 5 s channel; pilot-only return to Overworld respawn; exhaustion | steel plates, redstone, ender pearl, copper block | `item/emergency_beacon` | ✅ |
| `fuel_depot`, `shipyard_console` | `BlockItem` | — | — | block models | ✅ |
| `exploration_shuttle` | `SpacecraftItem` (SHUTTLE) | crewed hull, rating 3, 10 t / 26 t, 5,000 mB, 9 cargo, 12,000 E | **NASA Workbench**: nose cone, 2 glass, 4 desh blocks, 4 fins, 2 desh tanks, engine frame | `item/exploration_shuttle` | ✅ |
| `industrial_freighter` | `SpacecraftItem` (FREIGHTER) | crewed hull, rating 2, 18 t / 70 t, 9,000 mB, 18 cargo, 16,000 E | **NASA Workbench**: nose cone, 4 steel + 2 ostrum blocks, 4 fins, 2 ostrum tanks, engine frame | `item/industrial_freighter` | ✅ |
| `cryogenic_engine` | component | ENGINE 1.5 t, vac ×1.20, atm ×1.00, lift 36 t, Cryo Fuel only, T2 | desh plates, ice shards, steel engine, engine frame | `item/cryogenic_engine` | ✅ |
| `cargo_module` | component | CARGO 1.5 t, +12 slots, crewed only | steel plates, steel rods, chests | `item/cargo_module` | ✅ |
| `battery_bank` | component | POWER 0.8 t, +30,000 E, crewed only | steel plates, steel cable, redstone blocks, etrionic capacitor | `item/battery_bank` | ✅ |
| `solar_array` | component | POWER 0.6 t, +4,000 E, 20 E/s, crewed only | photovoltaic etrium cells, steel rods/cable/plate | `item/solar_array` | ✅ |
| `guidance_computer` | component | SYSTEMS 0.3 t, transfer −12 %, 1,500 E/launch | steel plates, glass pane, redstone, compass, gold | `item/guidance_computer` | ✅ |
| `life_support_module` | component | SYSTEMS 1.2 t, 12,000 mB O2, crewed only | steel plates, fan, vents, oxygen gear, gas tank | `item/life_support_module` | ✅ |
| `ablative_heat_shield` | component | SHIELDING 1.5 t, heat 1, aerobrake ×1.6, T2 | ostrum plates, obsidian, coal block | `item/ablative_heat_shield` | ✅ |
| `radiation_shielding` | component | SHIELDING 2.5 t, radiation 1, T2 | iron blocks, desh plates, ostrum plate | `item/radiation_shielding` | ✅ |
| `landing_gear` | component | STRUCTURE 0.8 t, lands without a clamp, crewed only | iron plates, steel rods, wheels | `item/landing_gear` | ✅ |
| `spare_parts_kit` | `Item` | +25 % to the most worn component | shapeless: steel plate, iron rod, redstone → 2 | `item/spare_parts_kit` | ✅ |
| `fuel_canister` | `FuelCanisterItem` | portable 4,000 mB fuel container (CSL fluid item) | steel plates, bucket | `item/fuel_canister` | ✅ |
| `field_guide` | `FieldGuideItem` | opens the in-game handbook; given once on first join | shapeless: book, iron plate | `item/field_guide` | ✅ |
| `docking_clamp` | `BlockItem` | — | — | block model | ✅ |

Creative tab: `starbound_frontier:main` ("Starbound Frontier").

## Entities

| ID | Size | Purpose | Renderer | Status |
|---|---|---|---|---|
| `exploration_shuttle` | 3.0 × 2.75 | exterior of a crewed shuttle record (id only) | `client.ship.SpacecraftRenderer`, 67 boxes, `textures/entity/exploration_shuttle{,_lights,_strobe,_thrust}.png` | ✅ |
| `industrial_freighter` | 3.0 × 5.5 | exterior of a crewed freighter record | 86 boxes, `textures/entity/industrial_freighter{,...}.png` | ✅ |

## Data components / entity data

| ID | Type | On | Status |
|---|---|---|---|
| `starbound_frontier:spacecraft_loadout` | `SpacecraftLoadout` (engine + 8 bays + condition; Stage 1 format still loads) | Ad Astra rocket items | ✅ |
| Entity NBT `StarboundFrontier{Loadout, FlightPlan, TransitTicks}` + synced compound | Ad Astra `Rocket` | ✅ |
| Reused: `ad_astra:fluids`, `ad_astra:energy` | Ad Astra data managers on our block entities / rocket | ✅ |

## Menus, packets, keys

| ID | Kind | Status |
|---|---|---|
| `shipyard` | `ExtendedScreenHandlerType<ShipyardMenu, OpenData>` | ✅ |
| `ship_panel` | `ExtendedScreenHandlerType<ShipPanelMenu, OpenData>` (hatch / terminal: fuel + O2 service slots, cargo, repair) | ✅ |
| `request_navigation` (C2S), `set_course` (C2S), `launch` (C2S), `navigation` (S2C) | custom payloads | ✅ |
| `key.starbound_frontier.navigation` (default `N`) | keybind | ✅ |

## Data

| Path | Purpose | Status |
|---|---|---|
| `data/starbound_frontier/starbound/celestial_bodies/{earth,moon,mars,venus,mercury,glacio}.json` | navigation data per Ad Astra planet | ✅ |
| `data/starbound_frontier/recipe/*.json` (8 + 13) | survival recipes for all Stage 1 and Stage 2 items | ✅ |
| `data/starbound_frontier/recipe/nasa_workbench/*.json` (2) | hull recipes (`ad_astra:nasa_workbench`) | ✅ |
| `data/starbound_frontier/tags/block/spacecraft_prohibited.json` | blocks that may not be placed in interiors | ✅ |
| `data/starbound_frontier/dimension/spacecraft_interiors.json`, `dimension_type/spacecraft_interiors.json` | interior dimension (void, fixed time, beds work) | ✅ |
| `data/starbound_frontier/loot_table/blocks/*.json` | self-drops keeping contents | ✅ |
| `data/minecraft/tags/block/mineable/pickaxe.json`, `needs_iron_tool.json` | tool requirements | ✅ |

## Saved data

| Name | Purpose | Status |
|---|---|---|
| `starbound_frontier_fuel_depots` | last known stock of every depot (navigation "known supplies") | ✅ |
| `starbound_frontier_spacecraft` | crewed spacecraft records | ✅ |
| `starbound_frontier_docks` | Docking Clamps: owner, name, occupant | ✅ |

## Assets

- Lang: `assets/starbound_frontier/lang/en_us.json` (283 keys).
- Textures: 20 item + 25 block (all original, generated by `tools/art/generate_textures.py`); 8 entity textures
  (generated by `tools/art/generate_ship_textures.py`, previews in `docs/art/ship_preview_*.png`).
- Field Guide: `assets/starbound_frontier/guide/chapters.json` + 14 chapters (data-driven; later stages add files).
- Icon: `assets/starbound_frontier/icon.png` (128×128, original).
- Contact sheet: `docs/art/contact_sheet.png`.

## Development-only (not in the release jar)

`src/gametest`: `StarboundGameTests` + `Stage2GameTests` (GameTests), `WorldSelfTest` (world end-to-end), `ClientShots` (client
screenshots), separate mod id `starbound_frontier_gametest`.
