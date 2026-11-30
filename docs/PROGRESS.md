# Progress

Version **0.2.0-stage2** (Stage 1: 0.1.0-stage1, released). ✅ = implemented and exercised by a test in `TESTING.md`;
🛠 = planned, not in the game.

## Checkpoints
| | Checkpoint | State |
|---|---|---|
| A | Archive Starbound Frontier, clean repo, new Fabric foundation | ✅ |
| B | Visual direction, Fabricator, equipment, habitat components | ✅ |
| C | Skylark shuttle, fuel, navigation, Moon dimension, launch/landing/return | ✅ |
| D | Oxygen, power, habitat modules, airlock, breathable interiors | ✅ |
| E | Integrated loop: recipes, scanning, guidance, persistence | ✅ |
| F | Testing, JAR, documentation | ✅ |

## Content (all obtainable in survival)
**Blocks**: Fabricator (crafting table recipe) · Solar Panel · Battery · Power Cable · Fuel Refinery · Oxygen Generator ·
Lunar Regolith · Lunar Basalt · Lunar Rock · Ilmenite Ore · Lunar Ice. Habitat hull/floor/glass/light/port and airlock
doors are placed only by the Habitat Builder (no items, no drops).

**Items**: PDA (given on first join, also fabricable) · Scanner · Habitat Builder · Spacesuit (4 pieces) · Oxygen Tank ·
High-Capacity Oxygen Tank (after scanning ilmenite) · Circuit Board · Structural Panel (iron, or titanium after
ilmenite) · Fuel Canister · Raw Ilmenite · Titanium Ingot · Lunar Ice Crystal · Rocket Engine · Fuel Tank · Cockpit
Module · Landing Gear · Skylark Kit · Emergency Recovery Beacon (iron + ender pearl, or lunar version after ice).

**Entity**: Skylark shuttle (cockpit seat, 18-slot cargo hold, 1,000 fuel).

## Features
- ✅ Oxygen: suit 45 s, tanks 90 s / 180 s, drained suit-first, refilled in Earth air, the cockpit and pressurised
  habitats; vacuum damage without a suit or air; warnings at 30 s and 10 s; HUD bar with seconds and air source.
- ✅ Moon gravity 0.165 (jump/fall via vanilla attributes), removed again on Earth.
- ✅ Fabricator: 24 blueprints in 6 categories, ingredients shown have/missing, discovery-locked blueprints explained.
- ✅ Scanner (hold right-click 1.5 s) and PDA (Guide, Database, Blueprints, Planets, Status tabs).
- ✅ Power: contact grids, solar (Moon ×1.5), batteries, status line on every power block.
- ✅ Fuel Refinery: coal / charcoal / lunar ice → canisters (100 fuel each).
- ✅ Skylark: kit assembly, boarding, fuel slot, cargo, cockpit screen with destination, cost, fuel after, return
  warning; automatic launch → transit overlay → descent → landing; landing pads remembered; one copy at all times.
- ✅ Moon: dimension with craters, maria/highlands, ores, crater ice, black sky with stars, sun and Earth.
- ✅ Habitat: Room, Corridor, Airlock, Observation Dome; live preview (green/red + reason); port snapping;
  deconstruct with full refund; breach detection + repair; airlock cycling (3 s) and venting; per-module air capacity.
- ✅ Oxygen Generator: fills the habitat it stands in, or a tank placed in its slot.
- ✅ Guidance: 20 first-time hint cards, kept in the PDA.
- ✅ Recovery: Emergency Recovery Beacon (5 s channel → Earth spawn, shuttle stays put).
- ✅ Persistence: player progress, shuttle (fuel, cargo, pads), habitats (modules, links, oxygen), machines.

## Stage 2 (0.2.0-stage2)
| | Checkpoint | State |
|---|---|---|
| 2A | Earth/lunar orbit, station identity, founding, orbital building, travel | ✅ |
| 2B | Docking ports, fuel tanks/depots, charging, station power, shipyard | ✅ |
| 2C | Kestrel, Wayfarer, walkable interior, storage, boarding, upgrades, life support, power | ✅ |
| 2D | Navigation map, fuel calculation, travel presentation, docking, recovery | ✅ |
| 2E | New modules, rotation, furniture, observation/glass, hydroponics, greenhouse | ✅ |
| 2F | Lunar sites, scanning, research, crystallizer, telescope, suit modules, hazards | ✅ |
| 2G | Models, textures, screens, sounds, music, recipes, hints, PDA | ✅ |
| 2H | Verification, JAR | ✅ (see TESTING.md) |

**New blocks**: Docking Port · Fuel Storage Tank · Shipyard Console · Research Station · Orbital Crystallizer ·
Telescope · Advanced Solar Panel · Hydroponic Tray · Bunk · Equipment Locker · Chair · Table · Wall Lamp · Status
Display · Anorthosite · Weathered Hull Panel (and, placed by the world/vessel only: Salvage Debris, Abandoned
Terminal, Deck Plating, Vessel Bulkhead/Deck/Window/Light, Helm, Engineering Console, Airlock Hatch).

**New items**: Orbital Station Kit · Photonic Crystal · Salvaged Components · Probe Data Core · Rover Drive Unit ·
Outpost Research Log · Fuel Pod / Efficient Engine / Cargo Pod / Heat Shield / Battery Pack (upgrades) · Repair Kit ·
Suit Modules: Oxygen Reserve, Thermal Lining, Radiation Shielding, Maneuvering Unit, Helmet Lamp.

**New spacecraft**: Kestrel Exploration Shuttle, Wayfarer Deep-Space Vessel (walkable interior).

**New habitat modules**: Large Room, Glass Corridor, Corner Corridor, T-Junction, Four-Way Junction, Vertical
Connector, Greenhouse, Foundation Deck.

**New controls**: R (rebindable, "Rotate habitat module") while holding the Habitat Builder. Everything else is
right-click, sneak-right-click, jump/sneak (spacewalk up/down) and screen buttons.

## Known limitations
- Sounds in vacuum are not muffled.
- Moon craters follow a fixed layout, identical in every world (not seeded).
- No camera shake or countdown on launch.
- The Moon shares Earth's day/night cycle (solar panels stop at night; batteries carry you through); orbits are
  always sunlit.
- Destinations are the Earth–Moon system only (Earth, Earth orbit, Moon, lunar orbit).
- The Kestrel has no walkable interior (by design); only the Wayfarer does.
- Stations in lunar orbit work the same as in Earth orbit; the telescope's survey is their only unique use so far.
