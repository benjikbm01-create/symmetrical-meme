# Starhaven — architecture

Fabric 1.21.1, Java 21, Mojang mappings + Parchment. Only dependency: Fabric API. Package `com.starhaven`.

## Entry points
- `Starhaven` (common): registries, networking, ticking hooks (habitats once a second per level, power grids).
- `client.StarhavenClient`: screens, HUD, builder preview, Moon sky, shuttle renderer.
- `src/gametest` (dev only, not in the JAR): `StarhavenGameTests`, `WorldSelfTest` (dedicated-server loop),
  `ClientShots` (real-client screenshots).

## Packages
| Package | Responsibility |
|---|---|
| `world` | `Planet`/`Planets` (Earth, Moon: breathable, gravity, sunlight, fuel costs), `MoonTerrain` (crater density function + `crater_ice` feature). Moon worldgen is data-driven (`data/starhaven/worldgen`, `dimension`, `dimension_type`). |
| `survival` | `PlayerData` (attachment: suit oxygen, discoveries, hints, welcomed), `Oxygen` (suit → tanks drain order, refill), `Breathing` (ATMOSPHERE / HABITAT / COCKPIT / VACUUM), `SurvivalTicker` (once a second: breathe, vacuum damage, gravity attribute modifiers, welcome PDA). |
| `power` | `PowerNode` (block entity contract), `PowerGrid` (BFS over `#starhaven:power_conductors`, generation → consumers → batteries), `PowerGrids` (per-level cache invalidated by a version counter when conductors change). Nodes in unloaded chunks are skipped, so nothing runs while unloaded. |
| `machine` | `PoweredBlockEntity` base + Solar Panel, Battery (charge kept on the item), Fuel Refinery, Oxygen Generator; their menus. |
| `habitat` | `ModuleType` (Room, Corridor, Airlock, Observation: size, ports, air capacity, cost), `ModuleLayout` (pure geometry: local ↔ world for 4 rotations, cells, ports), `HabitatModule`, `HabitatManager` (SavedData per dimension: modules, links, oxygen, airlock cycles, breaches, status), `HabitatBuilder` (pure planning shared by client preview and server; build, deconstruct with refund, repair). |
| `ship` | `SkylarkEntity` (state machine LANDED → LAUNCHING → TRANSIT → ARRIVING → LANDED, fuel, 18-slot cargo, landing sites per planet), `LandingSites`, `CockpitMenu`. |
| `fabricator` | `FabricatorRecipe(s)` (code-defined, categories, discovery unlocks), `Fabrication` (server-validated, all-or-nothing craft from inventory). |
| `discovery` | `Discoveries`: scannable block types and what scanning unlocks. |
| `guide` | `Hints`: first-time contextual hint cards (sent to the HUD, kept in the PDA). |
| `item`, `block`, `registry`, `network` | Items/blocks, registration, payloads (fabricate, launch, select module, open cockpit; environment, hints, habitat sync, transit). |
| `client` | `UiTheme` (programmatic white-panel UI), screens, `hud` (oxygen/air, scanner ring, hint cards, transit overlay, builder HUD), `BuilderPreview` (world-space ghost box), `sky.MoonSky`, `ship` (generated `ShipGeometry`, renderer). |

## Stage 2 packages
| Package | Responsibility |
|---|---|
| `space` | `SpaceData` (world-wide SavedData on the Overworld: stations, docks, vessels), `Station`, `Dock`, `Docks` (pad geometry, connected tanks, docked ships), `Stations` (founding), `ShipClass`/`ShipStats`/`Upgrade`, `Destination`, `Travel` (destination list, costs, arrival with fallbacks), `Shipyard`, `Panels` (server side of the panel screens), `VesselRecord`/`Vessels`/`WayfarerEntity`/`Interiors` (the walkable vessel). |
| `science` | `Research` (sample → unlock), `Observatory` (telescope), `Sites` (deterministic lunar sites + their world-gen feature + terminal looting). |
| `furniture` | `Furniture` (sit, rest, status), `SeatEntity`. |
| `survival` | adds `Suits` (chestplate modules), EVA/radiation/cold/helmet lamp in `SurvivalTicker`. |
| `mixin` | `CropBlockMixin`: crops accept Hydroponic Trays; on airless worlds crops grow only in breathable air. |

### Places and travel
`Planets` has four places: Earth, Earth orbit, the Moon, lunar orbit (orbits are void dimensions `starhaven:earth_orbit` /
`starhaven:lunar_orbit`, zero gravity, always sunlit). A journey goes to a `Destination`: a planet's surface (remembered
landing site), a docking port (any dimension), or "new station" (needs an Orbital Station Kit in a shuttle's hold).
`Travel.options` builds the navigation list for a ship (cost = base route table × class factor × upgrades; same-body
hops are cheap); `Travel.arrive` resolves the landing point at the end of the ascent and never fails (blocked pad →
another dock → open ground; an orbit with no free dock → the planet below).

### Stations and docks
A station is a `Station` record (id, name, orbit, centre) plus ordinary world blocks: its core is a locked FOUNDATION
habitat module with one docking port. Docking ports register a `Dock` (name, dimension, position, facing, station) when
placed and unregister when broken; the `DockingPortBlockEntity` is the live part (connected tanks within 8 blocks,
charging vessels from the power grid, lit while a ship is docked). Ships park on the pad in front of a port, side-on.
Nothing is force-loaded: navigation lists docks from `SpaceData` without loading them.

### The Wayfarer (walkable vessel)
- **`VesselRecord`** in `SpaceData` is the single authoritative state (place, flight state, fuel, battery, hull,
  upgrades, interior cell, current shell UUID). `Vessels.tick` runs every vessel's flight from the record, so it flies
  while the crew walks around inside and nothing outside is loaded.
- **The exterior** is a `WayfarerEntity` shell that only mirrors the record. On departure the old shell is removed if
  loaded, the record's shell UUID changes, and a stale shell that loads later sees it is not current and removes
  itself: there is never more than one vessel.
- **The interior** is a fixed 11×7×23 cell (`x = cell × 128`) in the void dimension `starhaven:vessel_interiors`,
  furnished once (`Interiors`). Walls are unbreakable; anything inside is ordinary blocks/containers and persists like
  any chunk. Breathing there needs the vessel's battery (life support: 1 E/t while anyone is aboard).
- **The hatch** puts you beside the shell wherever the record says the vessel is now (refused while in flight).

### Screens
Inventory screens use menus (cockpit, refinery, oxygen generator, research station, crystallizer). Navigation, docking
port, shipyard and engineering are "panels": the server sends `PanelData(kind, NBT)`, the client sends
`PanelAction(kind, ref, action, arg)`, `Panels` validates distance/seat/aboard and refreshes the open screen.

### Lunar sites
`Sites.siteOf(seed, cell)` gives one site per 320×320 cell (kind and position from the seed); the `starhaven:lunar_site`
feature builds it when its chunk generates. The telescope uses the same function to point at the nearest unvisited
site, so no site registry is needed.

## Single authoritative state
- **Player progress**: one `PlayerData` attachment on the player (persistent, copied on death, synced to its owner).
- **Shuttle**: exactly one `SkylarkEntity`. Travelling creates the copy in the destination dimension and discards the
  original in the same tick; cockpit menus are closed first so no container can duplicate items. A save during flight
  reloads as a landing.
- **Habitats**: one `HabitatManager` SavedData per dimension; hull blocks are unbreakable and drop nothing, so the
  materials exist either as items or as a registered module, never both.
- **Machines**: block entities; they only tick in loaded chunks (no offline production, no chunk loading).
- **Stations/docks/vessels**: one `SpaceData` record each; docks and stations are re-derived from blocks where they
  exist (a port re-registers itself if its record is missing).

## Flight
The cockpit's Launch button sends `Launch(shipId, planet)`; the server validates (seated, fuel, clear sky) and starts
the automatic sequence. At the end of the ascent the shuttle (and seated pilot) move to the destination level, wait out
the transit (client overlay), then descend 90 blocks to a landing site: the remembered pad on that planet if it is
still clear, else the flattest dry 5×5 spot near the same x/z.

## Rendering
The shuttle model is generated by `tools/art/generate_ship_textures.py` (texture atlas + `ShipGeometry.java`). Block and
item textures come from `tools/art/generate_textures.py`. The Moon sky is drawn by `MoonSky` (stars, sun following the
day, Earth fixed in the sky); `DimensionSpecialEffects` disables clouds and weather.
