# Progress

Version **0.3.5-stage3.5** (Stage 1: 0.1.0-stage1, Stage 2: 0.2.0-stage2, Stage 3: 0.3.0-stage3). ✅ = implemented and exercised by a test in `TESTING.md`;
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

## Stage 3 (0.3.0-stage3) — Mars, planetary vehicles, exploration
| | Checkpoint | State |
|---|---|---|
| 3A | Cockpit first-person view fixed for every seated vehicle (generated seats, glass, `check_cockpit`) | ✅ |
| 3B | Mars and Mars orbit: terrain, six regions, sky, cold, radiation, dust storms, travel, Heat Shield | ✅ |
| 3C | Pathfinder Rover and Strider Exosuit: driving/walking, battery, cargo, upgrades, charging, packing | ✅ |
| 3D | Exploration: abandoned sites, Survey Beacons, compass + PDA map, Resource Detectors, shelter, jetpack | ✅ |
| 3E | Martian base: water extraction, atmospheric processor (fuel), fuel cell, battery bank, greenhouse water, furniture | ✅ |
| 3F | Research (5 Mars topics), blueprints, Mars orbit stations, refuelling and the way home | ✅ |
| 3G | Art, models, sounds, music, hints, PDA, advancements | ✅ |
| 3H | Verification, JAR | ✅ (see TESTING.md) |

**New blocks**: Martian Regolith · Martian Dust · Martian Rock · Layered Sediment · Martian Basalt · Volcanic Cinder ·
Polar Ice · Subsurface Ice · Hematite Ore · Ferric Clay · Water Extractor · Atmospheric Processor · Fuel Cell
Generator · Battery Bank · Vehicle Charging Pad · Garage Console · Survey Beacon · Lab Bench · Equipment Rack (and,
placed by the shelter only: Shelter Wall, Shelter Core).

**New items**: Raw Hematite · Hematite Concretion · Ceramic Composite · Sample Canister · Atmospheric Sample · Survey
Records · Vehicle Bay Schematics · Exosuit Actuator Data · Water Canister · Pathfinder Rover Kit · Strider Exosuit Kit ·
Packed Pathfinder Rover · Packed Strider Exosuit · rover upgrades (Rover Battery Cell, Cargo Rack, Torque Motors,
Floodlights, Scanner Mast) · exosuit upgrades (Drill Arm, Jump Jets, Storage Pods, Thermal Plating, Exosuit Battery) ·
Resource Detector · Advanced Resource Detector · Emergency Shelter Pack · Jetpack (suit module) · Portable Power Cell.
Lunar Ice Crystal is now called **Ice Crystal** (same id; Moon and Mars ice).

**New vehicles**: Pathfinder Rover (24,000 E, 27 cargo with the rack, 1.05-block step-up, sealed cab) and Strider
Exosuit (30,000 E, 18 storage, walks up blocks, ×5 mining, +1 reach; Drill Arm ×25 and +3 reach, drops into storage).

**New places**: Mars (0.38 g, unbreathable, cold nights and polar cold, radiation, dust storms; plains, canyons,
highlands, polar cap, volcanic fields, dust basin) and Mars orbit (station founding, Mars below).

**Research**: Martian Geology (2 Hematite Concretions), Water Prospecting (Survey Records), Atmospheric Chemistry
(Atmospheric Sample), Vehicle Logistics (Vehicle Bay Schematics, needs Rover Systems), Exosuit Engineering (Exosuit
Actuator Data, needs Rover Systems).

**Advancements** (13, all optional): Starhaven, Workshop, Footprints, A Foothold in Orbit, The Red Planet, Above the
Dust, Wheels, Walking Tall, Somebody Was Here, Areologist, Liquid Assets, Weathered, Home Under a Butterscotch Sky.

**Controls**: rover — W/S drive, A/D steer, Space brake, E vehicle screen, Shift leave. Exosuit — WASD walk (turns
where you look), Space jump (hold for Jump Jets), mine as usual, E screen, Shift leave. Jetpack — hold Space in the
air. Everything else is right-click (beacons: right-click to rename/recolour; Resource Detector: right-click to pulse,
sneak-right-click to pick the target).

## Stage 3.5 (0.3.5-stage3.5) — planetary visuals, sky overhaul, quality
| Area | State |
|---|---|
| Data-driven celestial renderer: lit planet spheres (day/night, terminator, phases, eclipses), clouds, city lights, atmosphere glow, rings, dense starfield, galactic band, nebulae, sun corona, meteors and showers, auroras, Martian high clouds | ✅ |
| Moon sky: big Earth above the horizon with phases and occasional solar eclipses (red ring), galaxy, stars by day | ✅ |
| Mars sky: dusty rose day, cirrus, blue sunrise/sunset glow, Phobos and Deimos (larger than life), stars, galaxy, meteor showers, rare auroras, storm | ✅ |
| Orbits: the planet you orbit as a huge sphere beside and below the station; the Moon, a distant ringed giant (Mars orbit), nebulae | ✅ |
| Sky profiles in `assets/starhaven/skies/*.json` (moon, mars, earth_orbit, lunar_orbit, mars_orbit, transit); `sky_quality` setting | ✅ |
| Mars terrain: irregular canyon terraces, giant impact basins, mesas and buttes, needle spires, great shield volcanoes, raised polar plateau, thick strata on canyon walls, less repetitive sediment and dust textures | ✅ |
| Clear-weather visibility on Mars (haze only in the last quarter of the view distance; storms still close in) | ✅ |
| HUD: one layout for oxygen, hazards, jetpack and vehicle panel at every GUI scale; hint cards top left (clear of toasts); storm messages on the action bar | ✅ |
| Vehicles: rover suspension (body follows the ground) and bounce, exosuit torso sway, headlight beams, continuous motor sound for the driver | ✅ |
| Habitats: rounded hull edges, ribs, wall-panel rhythm, light strips, port collars, framed windows, glass dome, airlock hazard frames (see STAGE3_CONTENT) | ✅ |
| No "experimental settings" warning for worlds whose only experimental content is Starhaven's dimensions | ✅ |
| Sodium compatible (tested); Iris renders the skies in a production client without a shader pack (tested) | ✅ |

## Known limitations
- Sounds in vacuum are not muffled.
- Moon craters follow a fixed layout, identical in every world (not seeded).
- No camera shake or countdown on launch.
- The Moon shares Earth's day/night cycle (solar panels stop at night; batteries carry you through); orbits are
  always sunlit.
- Destinations: Earth, Earth orbit, Moon, lunar orbit, Mars, Mars orbit.
- No Vehicle Bay habitat module (dropped, see DECISIONS 31): the garage is a Garage Console plus Charging Pads.
- Vehicles are driven by the client (like boats); a lagging client can briefly see a vehicle stutter.
- Martian days have the same length as Earth days.
- New Mars terrain applies to newly generated chunks; in a Stage 3 world, old and new ground can meet in a visible seam.
- The Overworld keeps the vanilla sky.
- The Kestrel has no walkable interior (by design); only the Wayfarer does.
- Stations in lunar orbit work the same as in Earth orbit; the telescope's survey is their only unique use so far.
